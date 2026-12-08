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
dirs=[d for d in p.glob('*') if all((d/f).is_file() for f in ('apksigner','zipalign','aapt2','aapt'))]
def version(d):
    return tuple(int(s) for s in d.name.split('.') if s.isdigit())
print(max(dirs,key=version) if dirs else '')
PY
)"
if [[ -z "$bt" ]]; then
  "$sdk/cmdline-tools/latest/bin/sdkmanager" 'build-tools;35.0.0'
  bt="$sdk/build-tools/35.0.0"
fi
curl -fL --retry 3 https://github.com/iBotPeaches/Apktool/releases/download/v2.12.1/apktool_2.12.1.jar -o "$tmp/apktool.jar"
printf '%s  %s\n' '66cf4524a4a45a7f56567d08b2c9b6ec237bcdd78cee69fd4a59c8a0243aeafa' "$tmp/apktool.jar" | shasum -a 256 -c -
java -jar "$tmp/apktool.jar" d -f "$orig" -o "$tmp/recovered-original"
tar -czf out/recovered-original.tar.gz -C "$tmp" recovered-original
java -jar "$tmp/apktool.jar" d -f -s "$preview" -o "$tmp/recovered-preview"
python3 ci/compact-widget.py "$tmp/recovered-preview"
tar -czf out/recovered-preview.tar.gz -C "$tmp" recovered-preview
diff -ru "$tmp/recovered-original/res/layout" "$tmp/recovered-preview/res/layout" > out/widget-layout.diff || test "$?" -eq 1
java -jar "$tmp/apktool.jar" b --aapt "$bt/aapt2" "$tmp/recovered-preview" -o "$tmp/unsigned.apk"
"$bt/zipalign" -f -v 4 "$tmp/unsigned.apk" "$tmp/aligned.apk"
# Temporary test identity only. Never publish this key.
export SIGNING_PASSWORD="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$tmp/test.p12" -storetype PKCS12 -storepass "$SIGNING_PASSWORD" -alias mikan-test -keyalg RSA -keysize 2048 -validity 365 -dname 'CN=MikanWeather Temporary Test'
"$bt/apksigner" sign --ks "$tmp/test.p12" --ks-key-alias mikan-test --ks-pass env:SIGNING_PASSWORD --key-pass env:SIGNING_PASSWORD --out out/MikanWeather-cloud-test.apk "$tmp/aligned.apk"
unset SIGNING_PASSWORD
"$bt/apksigner" verify --verbose --print-certs out/MikanWeather-cloud-test.apk | tee out/signature.txt
"$bt/zipalign" -c -v 4 out/MikanWeather-cloud-test.apk > out/zipalign.txt
"$bt/aapt" dump badging out/MikanWeather-cloud-test.apk > out/apk-info.txt
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('MikanWeather_original.apk') as a, zipfile.ZipFile('out/MikanWeather-cloud-test.apk') as b:
    assert b.testzip() is None
    def dex(z): return {n for n in z.namelist() if n.startswith('classes') and n.endswith('.dex')}
    assert dex(a) and dex(a)==dex(b)
    for n in dex(a):
        assert a.read(n)==b.read(n), n
print('Original DEX bytes unchanged.')
PY
shasum -a 256 out/MikanWeather-cloud-test.apk > out/output-sha256.txt
echo 'Temporary signature. Cannot upgrade original or other independently signed builds.' > out/signing-note.txt
