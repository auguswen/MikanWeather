<#
    MikanWeather manual APK build (no Gradle, no network).

    aapt2 compile/link -> javac -> d8 -> zip dex -> zipalign -> apksigner

    Usage:
        pwsh tools/build-apk.ps1                    # debug-style build, unsigned output name
        pwsh tools/build-apk.ps1 -Sign              # also sign with the local keystore
#>
param(
    [string]$AndroidDir = "D:\AI\MikanWeather\android",
    [string]$Sdk = "D:\AI\MikanWeather\.tools\android",
    [string]$Out = "",
    [string]$VersionName = "",
    [int]$VersionCode = 0,
    [switch]$Sign
)

$ErrorActionPreference = "Stop"

$bt = Join-Path $Sdk "build-tools\35.0.0"
$androidJar = Join-Path $Sdk "platforms\android-35\android.jar"
$aapt2 = Join-Path $bt "aapt2.exe"
$d8 = Join-Path $bt "d8.bat"
$zipalign = Join-Path $bt "zipalign.exe"
$apksigner = Join-Path $bt "apksigner.bat"

$javaHome = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"
if (-not (Test-Path "$javaHome\bin\javac.exe")) {
    $javaHome = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-*" |
        Select-Object -First 1).FullName
}
$env:JAVA_HOME = $javaHome
$env:PATH = "$javaHome\bin;$env:PATH"

foreach ($tool in @($aapt2, $androidJar, $d8, $zipalign, $apksigner,
                    "$javaHome\bin\javac.exe")) {
    if (-not (Test-Path $tool)) { throw "missing build tool: $tool" }
}

$src = Join-Path $AndroidDir "app\src\main"
$manifestSrc = Join-Path $src "AndroidManifest.xml"
$res = Join-Path $src "res"
$javaRoot = Join-Path $src "java"
$work = Join-Path $AndroidDir "build\manual"

if (Test-Path $work) { Remove-Item $work -Recurse -Force }
New-Item -ItemType Directory -Force -Path $work, "$work\gen", "$work\classes", "$work\dex" | Out-Null

if (-not $Out) { $Out = Join-Path $AndroidDir "build\MikanWeather_v2.3.apk" }
$outDir = Split-Path -Parent $Out
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

Write-Host "[1/7] aapt2 compile" -ForegroundColor Cyan
& $aapt2 compile --dir $res -o "$work\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/7] manifest package injection + aapt2 link" -ForegroundColor Cyan
$manifest = Join-Path $work "AndroidManifest.xml"
$text = Get-Content $manifestSrc -Raw -Encoding UTF8
$text = $text -replace "<manifest\s+xmlns:android",
    '<manifest xmlns:android'
if ($text -notmatch 'package="tw\.mikan\.weather"') {
    $text = $text -replace '(<manifest[^>]*xmlns:android="http://schemas\.android\.com/apk/res/android")',
        '$1 package="tw.mikan.weather"'
}
[System.IO.File]::WriteAllText($manifest, $text, (New-Object System.Text.UTF8Encoding($false)))

$linkArgs = @(
    "link", "-o", "$work\base.apk", "-I", $androidJar,
    "--manifest", $manifest, "--java", "$work\gen",
    "--min-sdk-version", "26", "--target-sdk-version", "35",
    "--auto-add-overlay", "-R", "$work\res.zip"
)
if ($VersionName) { $linkArgs += @("--version-name", $VersionName) }
if ($VersionCode -gt 0) { $linkArgs += @("--version-code", "$VersionCode") }
& $aapt2 @linkArgs
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/7] javac" -ForegroundColor Cyan
$sources = @(Get-ChildItem $javaRoot -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$sources += @(Get-ChildItem "$work\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& "$javaHome\bin\javac.exe" -encoding UTF-8 -nowarn -source 17 -target 17 `
    -classpath $androidJar -d "$work\classes" @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/7] d8" -ForegroundColor Cyan
$classes = @(Get-ChildItem "$work\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName })
& $d8 --release --min-api 26 --lib $androidJar --output "$work\dex" @classes
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/7] package dex into apk" -ForegroundColor Cyan
$stage = "$work\unsigned.apk"
Copy-Item "$work\base.apk" $stage -Force
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($stage, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    $entry = $zip.CreateEntry("classes.dex", [System.IO.Compression.CompressionLevel]::Optimal)
    $stream = $entry.Open()
    try {
        $bytes = [System.IO.File]::ReadAllBytes("$work\dex\classes.dex")
        $stream.Write($bytes, 0, $bytes.Length)
    } finally { $stream.Dispose() }
} finally { $zip.Dispose() }

Write-Host "[6/7] zipalign" -ForegroundColor Cyan
& $zipalign -f 4 $stage "$work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

if ($Sign) {
    Write-Host "[7/7] apksigner" -ForegroundColor Cyan
    $ks = "D:\AI\MikanWeather\.tools\release.jks"
    $pass = "mikanweather"
    if (-not (Test-Path $ks)) {
        & "$javaHome\bin\keytool.exe" -genkeypair -v -keystore $ks -alias mikan `
            -keyalg RSA -keysize 2048 -validity 10000 `
            -storepass $pass -keypass $pass `
            -dname "CN=MikanWeather, OU=Local, O=Mikan, L=Taipei, C=TW"
        if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
    }
    & $apksigner sign --ks $ks --ks-key-alias mikan `
        --ks-pass "pass:$pass" --key-pass "pass:$pass" `
        --v4-signing-enabled false --out $Out "$work\aligned.apk"
    if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }
    & $apksigner verify --print-certs $Out | Select-Object -First 4
} else {
    Copy-Item "$work\aligned.apk" $Out -Force
}

$hash = (Get-FileHash $Out -Algorithm SHA256).Hash
$size = [math]::Round((Get-Item $Out).Length / 1MB, 2)
Write-Host ""
Write-Host "APK   : $Out"
Write-Host "Size  : $size MB"
Write-Host "SHA256: $hash"
