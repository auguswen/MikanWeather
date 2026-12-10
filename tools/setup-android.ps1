<#
Reproducible Android SDK bootstrap for MikanWeather.
Installs command-line tools, platform 35 and build-tools 35.0.0 into .tools/android.
No Android Studio required. Safe to re-run: existing components are skipped.
#>
param(
    [string]$SdkRoot = '',
    [string]$CommandLineToolsUrl = 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip'
)
$ErrorActionPreference = 'Stop'
$Project = (Resolve-Path "$PSScriptRoot/..").Path
if (!$SdkRoot) { $SdkRoot = "$Project/.tools/android" }
$SdkRoot = [IO.Path]::GetFullPath($SdkRoot)
$Download = "$Project/.tools/downloads"
New-Item -ItemType Directory -Force -Path $SdkRoot, $Download | Out-Null

$Manager = "$SdkRoot/cmdline-tools/latest/bin/sdkmanager.bat"
if (!(Test-Path -LiteralPath $Manager)) {
    $zip = "$Download/cmdline-tools.zip"
    if (!(Test-Path -LiteralPath $zip)) {
        Write-Output "Downloading command-line tools..."
        Invoke-WebRequest -UseBasicParsing -Uri $CommandLineToolsUrl -OutFile $zip -TimeoutSec 600
    }
    Write-Output ("cmdline-tools sha256: " + (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash)
    $stage = "$SdkRoot/cmdline-tools-extract"
    if (Test-Path -LiteralPath $stage) { Remove-Item -Recurse -Force $stage }
    New-Item -ItemType Directory -Force -Path $stage | Out-Null
    Expand-Archive -LiteralPath $zip -DestinationPath $stage -Force
    New-Item -ItemType Directory -Force -Path "$SdkRoot/cmdline-tools" | Out-Null
    Move-Item -LiteralPath "$stage/cmdline-tools" -Destination "$SdkRoot/cmdline-tools/latest" -Force
    Remove-Item -Recurse -Force $stage
}

$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
$env:JAVA_HOME = (Split-Path (Split-Path (Get-Command java.exe).Source))
Write-Output "SDK root: $SdkRoot"

# Licenses are accepted non-interactively; this is required for local SDK installs.
$yes = ("y`n" * 20)
$yes | & $Manager --sdk_root=$SdkRoot --licenses | Out-Null

& $Manager --sdk_root=$SdkRoot "platform-tools" "platforms;android-35" "build-tools;35.0.0"
if ($LASTEXITCODE) { throw "sdkmanager failed: $LASTEXITCODE" }

$aapt2 = "$SdkRoot/build-tools/35.0.0/aapt2.exe"
$jar = "$SdkRoot/platforms/android-35/android.jar"
foreach ($required in $aapt2, $jar, "$SdkRoot/build-tools/35.0.0/zipalign.exe",
    "$SdkRoot/build-tools/35.0.0/apksigner.bat", "$SdkRoot/build-tools/35.0.0/d8.bat") {
    if (!(Test-Path -LiteralPath $required)) { throw "Missing SDK component: $required" }
}
Write-Output "PASS: Android SDK ready at $SdkRoot"
