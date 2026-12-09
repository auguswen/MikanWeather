#!/usr/bin/env bash
set -euo pipefail
cd "${CM_BUILD_DIR:-$(pwd)}"
mkdir -p out
exec > >(tee out/build-log.txt) 2>&1
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
orig=MikanWeather_original.apk
preview=MikanWeather_1.1_preview.apk
if [[ ! -f "$orig" && -f 'MikanWeather_original(3).apk' ]]; then
  cp -- 'MikanWeather_original(3).apk' "$orig"
fi
shasum -a 256 -c SHA256SUMS
java -version
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
bt="$(python3 - "$sdk" <<'PY'
import pathlib,sys
p=pathlib.Path(sys.argv[1])/'build-tools'
dirs=[d for d in p.glob('*') if all((d/f).is_file() for f in ('apksigner','zipalign','aapt2','aapt','d8'))]
def version(d):
    return tuple(int(s) for s in d.name.split('.') if s.isdigit())
print(max(dirs,key=version) if dirs else '')
PY
)"
if [[ -z "$bt" ]]; then
  "$sdk/cmdline-tools/latest/bin/sdkmanager" 'build-tools;35.0.0'
  bt="$sdk/build-tools/35.0.0"
fi
if [[ -n "${APKTOOL_JAR:-}" ]]; then
  cp -- "$APKTOOL_JAR" "$tmp/apktool.jar"
else
  curl -fL --retry 3 https://github.com/iBotPeaches/Apktool/releases/download/v2.12.1/apktool_2.12.1.jar -o "$tmp/apktool.jar"
fi
printf '%s  %s\n' '66cf4524a4a45a7f56567d08b2c9b6ec237bcdd78cee69fd4a59c8a0243aeafa' "$tmp/apktool.jar" | shasum -a 256 -c -
java -jar "$tmp/apktool.jar" d -f "$orig" -o "$tmp/recovered-original"
tar -czf out/recovered-original.tar.gz -C "$tmp" recovered-original
java -jar "$tmp/apktool.jar" d -f "$preview" -o "$tmp/recovered-preview"
python3 ci/compact-widget.py "$tmp/recovered-preview"
python3 ci/test-package.py "$tmp/recovered-preview"
# Fail closed if the preview code differs from the known original.
diff -rq "$tmp/recovered-original/smali" "$tmp/recovered-preview/smali"
python3 ci/integrate-motion.py "$tmp/recovered-preview" "$tmp/cat-id.txt"
mkdir -p "$tmp/desktop-classes" "$tmp/android-classes" "$tmp/android-src" "$tmp/extra-dex"
javac --release 8 -encoding UTF-8 -d "$tmp/desktop-classes" $(find upgrade/src upgrade/preview upgrade/test -name '*.java')
java -cp "$tmp/desktop-classes" tw.mikan.weather.upgrade.SceneEngineTest | tee out/scene-tests.txt
java -cp "$tmp/desktop-classes" tw.mikan.weather.upgrade.AnimationTest | tee -a out/scene-tests.txt
java -cp "$tmp/desktop-classes" tw.mikan.weather.upgrade.LayeredSceneTest | tee -a out/scene-tests.txt
MIKAN_AI_DIR="${MIKAN_AI_DIR:-$PWD/upgrade/assets/ai}" java -Djava.awt.headless=true -cp "$tmp/desktop-classes" tw.mikan.weather.upgrade.WidgetAssets "$tmp/recovered-preview/res/drawable-nodpi"
# Art production is external to APK compilation; never invoke a GPU generator here.
if [[ "${MIKAN_REQUIRE_FINAL_ART:-0}" == "1" ]]; then
  python3 ci/install-final-art.py "${MIKAN_FINAL_ART_DIR:-$PWD/upgrade/assets/final-art}" "$tmp/recovered-preview/res/drawable-nodpi"
fi
# Emit the hashed asset manifest (drawables already generated above; no master images in CI).
java -cp "$tmp/desktop-classes" tw.mikan.weather.upgrade.WidgetAssets - out/assets | tee -a out/scene-tests.txt
# Android source is kept in Git; generate the exact existing resource name from recovered layout.
cp -R upgrade/android/. "$tmp/android-src/"
python3 - "$tmp/android-src/tw/mikan/weather/upgrade/WidgetMotion.java" "$tmp/cat-id.txt" <<'PYTHON'
import sys,pathlib
p=pathlib.Path(sys.argv[1])
s=p.read_text()
name=pathlib.Path(sys.argv[2]).read_text().strip()
assert name=="cat", f"Expected original cat target, found {name!r}"
marker='clip(context, root, "cat",'
assert s.count(marker)==1, "Cat clip marker missing"
p.write_text(s.replace(marker,'clip(context, root, "'+name+'",'))
PYTHON
jar="$sdk/platforms/android-35/android.jar"
if [[ ! -f "$jar" ]]; then
  "$sdk/cmdline-tools/latest/bin/sdkmanager" 'platforms;android-35'
fi
javac --release 8 -encoding UTF-8 -cp "$jar" -d "$tmp/android-classes" $(find upgrade/src "$tmp/android-src" -name '*.java')
(cd "$tmp/android-classes" && jar cf "$tmp/motion.jar" .)
"$bt/d8" --min-api 26 --lib "$jar" --output "$tmp/extra-dex" "$tmp/motion.jar"
test -s "$tmp/extra-dex/classes.dex"
# Retain actual rebuilt source, resource assets, and the only original smali modification.
python3 - "$tmp" <<'PYTHON'
from pathlib import Path
import sys
t=Path(sys.argv[1]); a=t/'recovered-original/smali'; b=t/'recovered-preview/smali'
files=lambda root:{p.relative_to(root) for p in root.rglob('*.smali')}
assert files(a)==files(b)
changed=[str(p) for p in sorted(files(a)) if (a/p).read_bytes()!=(b/p).read_bytes()]
assert changed==['tw/mikan/weather/CatWidget.smali'],changed
print('Original smali changes restricted to CatWidget hook.')
PYTHON
tar -czf out/recovered-preview.tar.gz -C "$tmp" recovered-preview
diff -ru "$tmp/recovered-original/res/layout" "$tmp/recovered-preview/res/layout" > out/widget-layout.diff || test "$?" -eq 1
java -jar "$tmp/apktool.jar" b --aapt "$bt/aapt2" "$tmp/recovered-preview" -o "$tmp/unsigned.apk"
python3 - "$tmp/unsigned.apk" "$tmp/extra-dex/classes.dex" <<'PYTHON'
import zipfile,sys
with zipfile.ZipFile(sys.argv[1],'a',compression=zipfile.ZIP_DEFLATED) as z:
    assert 'classes2.dex' not in z.namelist()
    z.write(sys.argv[2],'classes2.dex')
PYTHON
"$bt/zipalign" -f -v 4 "$tmp/unsigned.apk" "$tmp/aligned.apk"
# Use a securely supplied stable key when available. Otherwise a temporary test identity.
export SIGNING_PASSWORD="${MIKAN_KEYSTORE_PASSWORD:-}"
alias="${MIKAN_KEY_ALIAS:-mikan-test}"
if [[ -n "${MIKAN_KEYSTORE_BASE64:-}" ]]; then
  : "${SIGNING_PASSWORD:?Missing signing password}"
  python3 - "$tmp/test.p12" <<'PYTHON'
import base64,os,sys
open(sys.argv[1],"wb").write(base64.b64decode(os.environ["MIKAN_KEYSTORE_BASE64"],validate=True))
PYTHON
  echo 'Stable configured key used; upgrade still requires matching installed signature.' > out/signing-note.txt
else
  export SIGNING_PASSWORD="$(openssl rand -hex 24)"
  keytool -genkeypair -keystore "$tmp/test.p12" -storetype PKCS12 -storepass "$SIGNING_PASSWORD" -alias "$alias" -keyalg RSA -keysize 2048 -validity 365 -dname 'CN=MikanWeather Temporary Test'
  echo 'Temporary key. Cannot upgrade separately signed prior builds.' > out/signing-note.txt
fi
export KEY_PASSWORD="${MIKAN_KEY_PASSWORD:-$SIGNING_PASSWORD}"
"$bt/apksigner" sign --ks "$tmp/test.p12" --ks-key-alias "$alias" --ks-pass env:SIGNING_PASSWORD --key-pass env:KEY_PASSWORD --out out/MikanWeather-motion-test.apk "$tmp/aligned.apk"
unset SIGNING_PASSWORD KEY_PASSWORD
"$bt/apksigner" verify --verbose --print-certs out/MikanWeather-motion-test.apk | tee out/signature.txt
"$bt/zipalign" -c -v 4 out/MikanWeather-motion-test.apk > out/zipalign.txt
"$bt/aapt" dump badging out/MikanWeather-motion-test.apk > out/apk-info.txt
grep -q "^package: name='tw.mikan.weather.widgettest'" out/apk-info.txt
grep -q "launchable-activity: name='tw.mikan.weather.WeatherActivity'" out/apk-info.txt
python3 ci/verify-apk.py out/MikanWeather-motion-test.apk | tee out/structural-check.txt
git rev-parse HEAD > out/source-commit.txt
shasum -a 256 out/MikanWeather-motion-test.apk > out/output-sha256.txt
