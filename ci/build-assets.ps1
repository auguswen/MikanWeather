# Build the MikanWeather v2.2 2.5D runtime frames, master scenes and hashed manifest.
# Requires JDK 17+ on PATH. Outputs to upgrade\assets (bulk PNGs are git-ignored).
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$build = Join-Path $env:TEMP 'mikan-assets-build'
Remove-Item -Recurse -Force $build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $build | Out-Null
$files = Get-ChildItem (Join-Path $root 'upgrade\src'), (Join-Path $root 'upgrade\preview') -Recurse -Filter *.java | ForEach-Object FullName
javac --release 8 -encoding UTF-8 -d $build $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $build tw.mikan.weather.upgrade.WidgetAssets (Join-Path $root 'upgrade\assets\drawable') (Join-Path $root 'upgrade\assets\meta') masters
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host 'Assets + manifest written to upgrade\assets.'
