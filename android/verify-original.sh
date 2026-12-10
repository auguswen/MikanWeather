#!/usr/bin/env bash
set -euo pipefail
if (( $# != 1 )); then
  echo "Usage: $0 ORIGINAL_SIGNED_APK" >&2
  exit 2
fi
original=$(realpath "$1")
expected=3e114d8d9cbf24cb003c5039d7386cf58cae26e83feee748b709f3cd8ac98a1c
printf '%s  %s\n' "$expected" "$original" | sha256sum -c -
src="$(cd -- "$(dirname -- "$0")" && pwd)/app/src/main"
sdk=${ANDROID_SDK_ROOT:-}
bt=${MIKAN_BUILD_TOOLS:-"$sdk/build-tools/35.0.0"}
platform=${MIKAN_ANDROID_JAR:-"$sdk/platforms/android-35/android.jar"}
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work"/{gen,classes,dex}
python3 - "$src/AndroidManifest.xml" "$work/AndroidManifest.xml" <<'PY'
from pathlib import Path
import sys
manifest=Path(sys.argv[1]).read_text().replace('<manifest xmlns:', '<manifest package="tw.mikan.weather" android:versionCode="1" android:versionName="1.0" xmlns:')
manifest=manifest.replace('<uses-permission', '<uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>\n    <uses-permission',1)
Path(sys.argv[2]).write_text(manifest)
PY
"$bt/aapt2" compile --dir "$src/res" -o "$work/resources.zip"
"$bt/aapt2" link -o "$work/app.apk" -I "$platform" --manifest "$work/AndroidManifest.xml" --java "$work/gen" "$work/resources.zip"
mapfile -d '' -t sources < <(find "$src/java" "$work/gen" -name '*.java' -print0)
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$platform" -encoding UTF-8 -d "$work/classes" "${sources[@]}"
java -m jdk.jartool/sun.tools.jar.Main cf "$work/classes.jar" -C "$work/classes" .
"$bt/d8" --release --min-api 26 --lib "$platform" --output "$work/dex" "$work/classes.jar"
(cd "$work/dex" && zip -q -0 "$work/app.apk" classes.dex)
"$bt/apksigner" verify "$original"
python3 - "$original" "$work/app.apk" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as original,zipfile.ZipFile(sys.argv[2]) as rebuilt:
    original_entries=set(original.namelist())-{'META-INF/MANIFEST.MF','META-INF/MIKAN.RSA','META-INF/MIKAN.SF'}
    if original_entries!=set(rebuilt.namelist()): raise SystemExit('APK inventory differs')
    for name in sorted(original_entries):
        if original.read(name)!=rebuilt.read(name): raise SystemExit('Different payload: '+name)
    print(f'Verified {len(original_entries)} identical APK payloads including resources and DEX.')
PY
