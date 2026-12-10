<#
    Compile and run the widget logic tests on a desktop JVM.
    Needs R.java from a previous build; builds once automatically if missing.
#>
param(
    [string]$AndroidDir = "D:\AI\MikanWeather\android",
    [string]$Sdk = "D:\AI\MikanWeather\.tools\android"
)

$ErrorActionPreference = "Stop"

$javaHome = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"
if (-not (Test-Path "$javaHome\bin\javac.exe")) {
    $javaHome = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-*" |
        Select-Object -First 1).FullName
}
$env:JAVA_HOME = $javaHome

$androidJar = Join-Path $Sdk "platforms\android-35\android.jar"
$src = Join-Path $AndroidDir "app\src\main\java\tw\mikan\weather"
$tests = Join-Path $PSScriptRoot "tests"
$work = Join-Path $AndroidDir "build\logic-test"
$rJava = Join-Path $AndroidDir "build\manual\gen\tw\mikan\weather\R.java"

if (-not (Test-Path $rJava)) {
    Write-Host "R.java missing, running one build to generate it..." -ForegroundColor Yellow
    & (Join-Path $PSScriptRoot "build-apk.ps1") -Out (Join-Path $AndroidDir "build\rtmp.apk")
}

if (Test-Path $work) { Remove-Item $work -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$work\out" | Out-Null

$sources = @(
    (Join-Path $src "SolarTerm.java"),
    (Join-Path $src "Lighting.java"),
    (Join-Path $src "WeatherScene.java"),
    (Join-Path $src "CatArt.java"),
    (Join-Path $src "CatRoster.java"),
    (Join-Path $tests "TestLogic.java"),
    (Join-Path $tests "Forecast.java"),
    (Join-Path $tests "Store.java"),
    $rJava
)

& "$javaHome\bin\javac.exe" -encoding UTF-8 -nowarn -cp $androidJar -d "$work\out" @sources
if ($LASTEXITCODE -ne 0) { throw "test compile failed" }

& "$javaHome\bin\java.exe" -cp "$work\out;$androidJar" tw.mikan.weather.TestLogic
exit $LASTEXITCODE
