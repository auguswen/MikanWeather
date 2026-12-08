# MikanWeather incremental scene engine (development snapshot)

This is a standalone Java 8-compatible scene-control module, not an Android APK or the recovered original Java source. Original APK inspected: `tw.mikan.weather.CatWidget`, `Forecast`, `Store`, `WeatherJob`, `WeatherActivity`. Original APK SHA-256: `3e114d8d9cbf24cb003c5039d7386cf58cae26e83feee748b709f3cd8ac98a1c`.

## Local test
Windows PowerShell with JDK 17 or newer:

```powershell
$files = Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName
javac --release 8 -d build $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp build tw.mikan.weather.upgrade.SceneEngineTest
```

## Integration boundary
Caller provides local time, normalized WMO code, wind in m/s and temperature in Celsius. Confirm original `Forecast` normalization before wiring. Frame fields describe positions and animation phases, not rendered sprite frames. The solar longitude is an approximation, requiring comparison against authoritative solar term times before release, especially near boundaries. Lighting currently uses fixed hour bands. Rain and snow are controlled by weather data independently of the solar term. No Android SDK or Apktool is installed in the current environment; no DEX or APK was modified in this increment. Android widget integration, real animated assets, glass flip clock, full action repertoire, launcher performance, cloud build and device validation remain open. No claim of continuous animation on RemoteViews.

## Snapshot 0.2: articulated animation and shared rendering
`MotionRig` provides seven distinct procedural geometry profiles and joint poses for the existing action enum. `WeatherLayer` produces moving particle coordinates from normalized weather/time; `FlipClock` describes real minute/date transitions. `ScenePainter` draws the prototype with a common surface API. The Java2D harness renders 168 frames (24 per cat) from original APK scenery. The Android Canvas adapter is source only, not installed or Android-compiled, and its RemoteViews bridge can render snapshots only. Continuous launcher animation remains a separate unresolved feasibility gate. The procedural characters are temporary rig-validation art, not final 2.5D character assets. The preview weather/time is explicitly synthetic test data. No original APK changed.

Run both unit suites using JDK 17+ (from project directory):
```
javac --release 8 -d build $(find src test preview -name '*.java')
java -cp build tw.mikan.weather.upgrade.SceneEngineTest
java -cp build tw.mikan.weather.upgrade.AnimationTest
```
For the desktop harness, convert original `res/drawable-nodpi-v4/overcast.webp` to PNG, then:
```
java -Djava.awt.headless=true -cp build tw.mikan.weather.upgrade.Preview background.png frames
```
Android compile check requires SDK 35 or later and the Android Java compiler classpath. The adapter uses Android Canvas; integration needs actual original Smali, SDK/D8, a supported widget animation mechanism, and a signed build. Do not claim integration or working widget animation based on the desktop demo. The actual 24 solar-term artwork and exact term boundary validation remain outstanding.
