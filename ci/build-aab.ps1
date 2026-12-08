<#
  Build a Google Play App Bundle (.aab) from the signed release APK produced by
  ci/build-android.ps1, then sign it with the same long-term release key and
  verify it (docs/UPGRADE_SPEC.md section 13).

  Path: signed APK -> aapt2 convert --output-format proto -> bundletool module zip
        -> bundletool build-bundle -> bundletool validate -> jarsigner sign/verify.
#>
[CmdletBinding()]
param(
  [string]$Apk,
  [string]$OutDir,
  [string]$Version = "1.1"
)
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
$env:PYTHONUTF8 = "1"

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if (-not $OutDir) { $OutDir = Join-Path $Root "out" }
if (-not $Apk) { $Apk = Join-Path $OutDir "MikanWeather-$Version-release.apk" }
$Work = Join-Path $env:TEMP "opencode\mikan-aab"
$Tools = Join-Path $env:TEMP "opencode\tools"
$Sdk = if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } elseif ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "D:\AI\Tools\SDKs\AndroidSDK" }
$Bt = Join-Path $Sdk "build-tools\35.0.0"
$Aapt2 = Join-Path $Bt "aapt2.exe"
$Bundletool = Join-Path $Tools "bundletool.jar"
$BundletoolSha = "a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29"
$Java = Join-Path $env:JAVA_HOME "bin\java.exe"
$Jarsigner = Join-Path $env:JAVA_HOME "bin\jarsigner.exe"

$ReleaseDir = Join-Path $env:USERPROFILE ".mikan\release"
$Keystore = Join-Path $ReleaseDir "mikan-release.jks"
$PassFile = Join-Path $ReleaseDir "storepass.txt"
$KeyAlias = "mikan-release"

function Die([string]$m) { throw "AAB BUILD FAILED: $m" }
function Need([bool]$c, [string]$m) { if (-not $c) { Die $m } }
function Cap([string]$exe, [string[]]$argv) {
  $prev = $ErrorActionPreference; $ErrorActionPreference = "Continue"
  try { $out = & $exe @argv 2>&1; $code = $LASTEXITCODE } finally { $ErrorActionPreference = $prev }
  return [pscustomobject]@{ Out = @($out); Code = $code }
}

Need (Test-Path $Apk) "signed APK not found: $Apk"
Need (Test-Path $Aapt2) "aapt2 not found"
Need (Test-Path $Keystore) "release keystore not found (run build-android.ps1 first)"
Need (Test-Path $PassFile) "release keystore password file missing"
if (-not (Test-Path $Bundletool)) {
  New-Item -ItemType Directory -Force -Path $Tools | Out-Null
  Invoke-WebRequest -Uri "https://github.com/google/bundletool/releases/download/1.18.3/bundletool-all-1.18.3.jar" -OutFile $Bundletool -UseBasicParsing -TimeoutSec 180
}
$bh = (Get-FileHash $Bundletool -Algorithm SHA256).Hash.ToLower()
Need ($bh -eq $BundletoolSha) "bundletool hash mismatch: $bh"

if (Test-Path $Work) { Remove-Item -Recurse -Force $Work }
New-Item -ItemType Directory -Force -Path $Work, $OutDir | Out-Null

Write-Host "=== Convert APK to proto (aapt2) ===" -ForegroundColor Cyan
$proto = Join-Path $Work "base-proto.apk"
$r = Cap $Aapt2 @("convert", "--output-format", "proto", "-o", $proto, $Apk)
Need ($r.Code -eq 0) "aapt2 convert failed"
Need (Test-Path $proto) "aapt2 produced no proto APK"

Write-Host "=== Build bundletool module zip ===" -ForegroundColor Cyan
$module = Join-Path $Work "base.zip"
$r = Cap "python" @((Join-Path $Root "ci\make-bundle-module.py"), $proto, $module)
$r.Out | Write-Host
Need ($r.Code -eq 0) "module zip build failed"

Write-Host "=== bundletool build-bundle ===" -ForegroundColor Cyan
$unsigned = Join-Path $Work "unsigned.aab"
$r = Cap $Java @("-jar", $Bundletool, "build-bundle", ("--modules=" + $module), ("--output=" + $unsigned))
Need ($r.Code -eq 0) ("bundletool build-bundle failed: " + ($r.Out -join " "))
Need (Test-Path $unsigned) "no AAB produced"

Write-Host "=== bundletool validate ===" -ForegroundColor Cyan
$r = Cap $Java @("-jar", $Bundletool, "validate", ("--bundle=" + $unsigned))
Need ($r.Code -eq 0) "bundletool validate failed"

Write-Host "=== Sign AAB (jarsigner) ===" -ForegroundColor Cyan
$releaseAab = Join-Path $OutDir "MikanWeather-$Version-release.aab"
Copy-Item -LiteralPath $unsigned -Destination $releaseAab -Force
$pw = ([IO.File]::ReadAllText($PassFile)).Trim()
$r = Cap $Jarsigner @("-keystore", $Keystore, "-storepass", $pw, "-keypass", $pw, "-sigalg", "SHA256withRSA", "-digestalg", "SHA-256", $releaseAab, $KeyAlias)
$r.Out | Write-Host
Need ($r.Code -eq 0) "jarsigner sign failed"

Write-Host "=== Verify AAB ===" -ForegroundColor Cyan
$r = Cap $Jarsigner @("-verify", $releaseAab)
$r.Out | Write-Host
Need ($r.Code -eq 0) "jarsigner verify failed"

Write-Host "=== Dump manifest ===" -ForegroundColor Cyan
$r = Cap $Java @("-jar", $Bundletool, "dump", "manifest", ("--bundle=" + $releaseAab))
$r.Out | Set-Content -Encoding UTF8 (Join-Path $OutDir "manifest-full.xml")
Need ($r.Code -eq 0) "manifest dump failed"
$mtxt = $r.Out -join "`n"
Need ($mtxt -match 'package="tw\.mikan\.weather"') "unexpected package"
Need ($mtxt -match 'android:versionCode="3"') "versionCode not 3"
Need ($mtxt -match 'android:versionName="1\.1"') "versionName not 1.1"
Need ($mtxt -match 'targetSdkVersion="35"') "targetSdk not 35"

$sha = (Get-FileHash $releaseAab -Algorithm SHA256).Hash.ToLower()
"$sha  MikanWeather-$Version-release.aab" | Set-Content -Encoding ASCII (Join-Path $OutDir "aab-sha256.txt")
Write-Host "`nAAB BUILD OK" -ForegroundColor Green
Write-Host "AAB: $releaseAab"
Write-Host "SHA256: $sha"
