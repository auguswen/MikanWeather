#!/usr/bin/env bash
set -eu
src=/workspace/android/app/src/main
out=/tmp/mikan-apk11
bt=/tmp/mikan-sdk/build-tools_r35_linux/android-15
platform=/tmp/mikan-sdk/platform-35_r02/android-35/android.jar
mkdir -p "$out"/{gen,classes,dex} /workspace/public/downloads /workspace/.android-signing
python - <<'PY'
from pathlib import Path
p=Path('/workspace/android/app/src/main/AndroidManifest.xml').read_text()
p=p.replace('<manifest xmlns:', '<manifest package="tw.mikan.weather" android:versionCode="2" android:versionName="1.1" xmlns:').replace('<uses-permission', '<uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>\n    <uses-permission',1)
Path('/tmp/mikan-apk11/AndroidManifest.xml').write_text(p)
PY
"$bt/aapt2" compile --dir "$src/res" -o "$out/resources.zip"
"$bt/aapt2" link -o "$out/base.apk" -I "$platform" --manifest "$out/AndroidManifest.xml" --java "$out/gen" "$out/resources.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$platform" -encoding UTF-8 -d "$out/classes" $(find "$src/java" "$out/gen" -name '*.java')
java -m jdk.jartool/sun.tools.jar.Main cf "$out/classes.jar" -C "$out/classes" .
"$bt/d8" --release --min-api 26 --lib "$platform" --output "$out/dex" "$out/classes.jar"
cp "$out/base.apk" "$out/app.apk"
(cd "$out/dex" && zip -q -0 "$out/app.apk" classes.dex)
"$bt/zipalign" -f 4 "$out/app.apk" "$out/aligned.apk"
key=/workspace/.android-signing/mikan.jks
if [ ! -f "$key" ]; then
  umask 077
  openssl rand -hex 32 > /workspace/.android-signing/pass
  keytool -genkeypair -noprompt -keystore "$key" -storepass:file /workspace/.android-signing/pass -keypass:file /workspace/.android-signing/pass -alias mikan -dname 'CN=Mikan Weather' -keyalg RSA -keysize 3072 -validity 9125
fi
"$bt/apksigner" sign --v4-signing-enabled false --ks "$key" --ks-pass file:/workspace/.android-signing/pass --out "$out/MikanWeather.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose "$out/MikanWeather.apk"
"$bt/zipalign" -c 4 "$out/MikanWeather.apk"
"$bt/aapt2" dump badging "$out/MikanWeather.apk" | head -22
cp "$out/MikanWeather.apk" /workspace/public/downloads/MikanWeather.apk
