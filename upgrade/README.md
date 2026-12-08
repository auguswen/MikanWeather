# Scene engine development snapshot 0.1

Standalone Java 8-compatible module; not the recovered original Java source or a new APK. Original package tw.mikan.weather includes CatWidget, Forecast, Store, WeatherActivity and WeatherJob. Preserve original forecast and storage.

Windows PowerShell (JDK 17+):
```powershell
$files = Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName
javac --release 8 -d build $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp build tw.mikan.weather.upgrade.SceneEngineTest
```

Local JVM tests passed: weekday rollover, 24 solar terms, 4 seasons, independent weather, motion offsets, bounds, rain reaction and unknown inputs. Solar longitude is approximate; validate boundaries against authoritative data. Fixed local-hour lighting is provisional. Caller must supply WMO normalized codes and wind m/s and Celsius; confirm Forecast mapping. SceneEngine.Frame describes motion state, not actual rendered sprites. All independent cats, complete action art, widget renderer, flip clock, dex integration, Codemagic build and on-device validation remain incomplete. No Android SDK or Apktool available in current environment. No changes to original APK in this increment. Codemagic runs Java regression before APK recovery; this does not imply the module has been injected into the APK.
