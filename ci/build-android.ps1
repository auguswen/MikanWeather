<#
  Windows-native reproduction of ci/recover-apk.sh plus persistent release signing
  (docs/UPGRADE_SPEC.md section 13). Decodes the preserved original + preview APKs,
  applies the compact 4x2 transparent widget patch, integrates the motion DEX,
  regenerates all runtime drawables, packages with apktool+aapt2, zipaligns, and
  signs with a dedicated long-term release key. Then verifies signature, alignment,
  contents and frame counts. It never overwrites the preserved original APKs.
#>
[CmdletBinding()]
param(
  [switch]$SkipAssets,
  [switch]$KeepWork,
  [switch]$WithAab,
  [switch]$GenArt,
  [string]$OutDir
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
$env:PYTHONUTF8 = "1"

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if (-not $OutDir) { $OutDir = Join-Path $Root "out" }
$Work = Join-Path $env:TEMP "opencode\mikan-build"
$Tools = Join-Path $env:TEMP "opencode\tools"
$Sdk = if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } elseif ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "D:\AI\Tools\SDKs\AndroidSDK" }
$Java = Join-Path $env:JAVA_HOME "bin\java.exe"
$Javac = Join-Path $env:JAVA_HOME "bin\javac.exe"
$Jar = Join-Path $env:JAVA_HOME "bin\jar.exe"
$Bt = Join-Path $Sdk "build-tools\35.0.0"
$Aapt2 = Join-Path $Bt "aapt2.exe"
$Zipalign = Join-Path $Bt "zipalign.exe"
$Apksigner = Join-Path $Bt "apksigner.bat"
$AndroidJar = Join-Path $Sdk "platforms\android-35\android.jar"
$Apktool = Join-Path $Tools "apktool-2.12.1.jar"
$ApktoolSha = "66cf4524a4a45a7f56567d08b2c9b6ec237bcdd78cee69fd4a59c8a0243aeafa"

$ReleaseDir = Join-Path $env:USERPROFILE ".mikan\release"
$Keystore = Join-Path $ReleaseDir "mikan-release.jks"
$PassFile = Join-Path $ReleaseDir "storepass.txt"
$KeyPassFile = Join-Path $ReleaseDir "keypass.txt"
$KeyAlias = "mikan-release"

function Step([string]$m) { Write-Host "`n=== $m ===" -ForegroundColor Cyan }
function Die([string]$m) { throw "BUILD FAILED: $m" }
function Need([bool]$c, [string]$m) { if (-not $c) { Die $m } }
function Run([string]$exe, [string[]]$argv, [string]$what) {
  & $exe @argv
  if ($LASTEXITCODE -ne 0) { Die "$what (exit $LASTEXITCODE)" }
}
# Capture a native command's combined output without letting PS 5.1 turn
# native stderr into a terminating error when $ErrorActionPreference=Stop.
function Cap([string]$exe, [string[]]$argv) {
  $prev = $ErrorActionPreference
  $ErrorActionPreference = "Continue"
  try { $out = & $exe @argv 2>&1; $code = $LASTEXITCODE }
  finally { $ErrorActionPreference = $prev }
  return [pscustomobject]@{ Out = @($out); Code = $code }
}

function SmaliDiff([string]$a, [string]$b) {
  $fa = @(Get-ChildItem -LiteralPath $a -Recurse -Filter *.smali -File | ForEach-Object { $_.FullName.Substring($a.Length+1) } | Sort-Object)
  $fb = @(Get-ChildItem -LiteralPath $b -Recurse -Filter *.smali -File | ForEach-Object { $_.FullName.Substring($b.Length+1) } | Sort-Object)
  Need ((($fa -join "|") -eq ($fb -join "|"))) "smali file set differs between original and preview"
  $changed = @()
  foreach ($rel in $fa) {
    $ha = (Get-FileHash (Join-Path $a $rel) -Algorithm SHA256).Hash
    $hb = (Get-FileHash (Join-Path $b $rel) -Algorithm SHA256).Hash
    if ($ha -ne $hb) { $changed += ($rel -replace '\\','/') }
  }
  return @($changed)
}

function Get-FileList([string[]]$dirs, [string]$filter) {
  $list = @()
  foreach ($d in $dirs) { $list += (Get-ChildItem -LiteralPath $d -Recurse -Filter $filter -File | ForEach-Object { $_.FullName }) }
  return @($list)
}

# ---------------------------------------------------------------- prerequisites
Step "Check toolchain"
Need (Test-Path $Aapt2)     "aapt2 not found: $Aapt2"
Need (Test-Path $Zipalign)  "zipalign not found: $Zipalign"
Need (Test-Path $Apksigner) "apksigner not found: $Apksigner"
Need (Test-Path $AndroidJar) "android.jar not found: $AndroidJar"
Need (Test-Path (Join-Path $Bt "d8.bat")) "d8 not found"
if (-not (Test-Path $Apktool)) {
  New-Item -ItemType Directory -Force -Path $Tools | Out-Null
  Invoke-WebRequest -Uri "https://github.com/iBotPeaches/Apktool/releases/download/v2.12.1/apktool_2.12.1.jar" -OutFile $Apktool -UseBasicParsing -TimeoutSec 120
}
$ah = (Get-FileHash $Apktool -Algorithm SHA256).Hash.ToLower()
Need ($ah -eq $ApktoolSha) "apktool hash mismatch: $ah"
Write-Host "apktool 2.12.1 verified; SDK=$Sdk"

# ---------------------------------------------------------------- input integrity
Step "Verify preserved inputs against SHA256SUMS"
$origSrc = Join-Path $Root "MikanWeather_original(3).apk"
$origCanon = Join-Path $Root "MikanWeather_original.apk"
$preview = Join-Path $Root "MikanWeather_1.1_preview.apk"
Need (Test-Path $origSrc) "missing MikanWeather_original(3).apk"
Need (Test-Path $preview) "missing MikanWeather_1.1_preview.apk"
if (-not (Test-Path $origCanon)) { Copy-Item -LiteralPath $origSrc -Destination $origCanon }
$sums = @{}
Get-Content (Join-Path $Root "SHA256SUMS") | ForEach-Object {
  if ($_ -match '^\s*([0-9a-fA-F]{64})\s+\*?(.+?)\s*$') { $sums[$Matches[2].Trim()] = $Matches[1].ToLower() }
}
foreach ($name in $sums.Keys) {
  $p = Join-Path $Root $name
  Need (Test-Path $p) "checksum target missing: $name"
  $h = (Get-FileHash $p -Algorithm SHA256).Hash.ToLower()
  Need ($h -eq $sums[$name]) "checksum mismatch: $name ($h)"
}
Write-Host "Inputs match SHA256SUMS (original + preview preserved unchanged)."

# ---------------------------------------------------------------- fresh work tree
Step "Prepare work directory"
if (Test-Path $Work) { Remove-Item -Recurse -Force $Work }
New-Item -ItemType Directory -Force -Path $Work, $OutDir | Out-Null
Copy-Item -LiteralPath $origCanon -Destination (Join-Path $Work "MikanWeather_original.apk")

# ---------------------------------------------------------------- decode
Step "Decode APKs (apktool)"
Run $Java @("-jar", $Apktool, "d", "-f", (Join-Path $Work "MikanWeather_original.apk"), "-o", (Join-Path $Work "recovered-original")) "decode original"
Run $Java @("-jar", $Apktool, "d", "-f", $preview, "-o", (Join-Path $Work "recovered-preview")) "decode preview"

# ---------------------------------------------------------------- resource patch
Step "Apply compact 4x2 transparent widget patch"
Run "python" @((Join-Path $Root "ci\compact-widget.py"), (Join-Path $Work "recovered-preview")) "compact-widget"

$pre = @(SmaliDiff (Join-Path $Work "recovered-original\smali") (Join-Path $Work "recovered-preview\smali"))
Need ($pre.Count -eq 0) ("preview smali must match original before integration, found: " + ($pre -join ", "))

# ---------------------------------------------------------------- motion hook
Step "Integrate motion hook into CatWidget"
$CatId = Join-Path $Work "cat-id.txt"
Run "python" @((Join-Path $Root "ci\integrate-motion.py"), (Join-Path $Work "recovered-preview"), $CatId) "integrate-motion"

# ---------------------------------------------------------------- desktop build
Step "Compile desktop engine and run tests"
$desktop = Join-Path $Work "desktop-classes"
New-Item -ItemType Directory -Force -Path $desktop | Out-Null
$desktopSrc = @(Get-FileList @((Join-Path $Root "upgrade\src"), (Join-Path $Root "upgrade\preview"), (Join-Path $Root "upgrade\test")) "*.java")
$javacArgs = @("--release", "8", "-encoding", "UTF-8", "-d", $desktop) + $desktopSrc
Run $Javac $javacArgs "javac desktop"

$log = Join-Path $OutDir "scene-tests.txt"
"$(Get-Date -Format o) local Windows build" | Set-Content -Encoding UTF8 $log
foreach ($t in "SceneEngineTest", "AnimationTest", "LayeredSceneTest") {
  Write-Host "  -> $t"
  $r = Cap $Java @("-cp", $desktop, ("tw.mikan.weather.upgrade." + $t))
  $r.Out | Tee-Object -FilePath $log -Append | Write-Host
  Need ($r.Code -eq 0) "$t failed"
}

# ---------------------------------------------------------------- drawables
if (-not $SkipAssets) {
  if ($GenArt) {
    Step "Generate AI scene plates (local ComfyUI)"
    Run "python" @((Join-Path $Root "ci\comfy_gen.py"), "--jobs", (Join-Path $Root "ci\art-jobs.json"), "--out", (Join-Path $Root "upgrade\assets\ai")) "comfy_gen"
  }
  Step "Generate runtime drawables (mc_/mw_/ms_/digit_/weekday_/wicon_)"
  $drawable = Join-Path $Work "recovered-preview\res\drawable-nodpi"
  $aiDir = Join-Path $Root "upgrade\assets\ai"
  if (Test-Path $aiDir) { $env:MIKAN_AI_DIR = $aiDir } else { Remove-Item Env:\MIKAN_AI_DIR -ErrorAction SilentlyContinue }
  Run $Java @("-cp", $desktop, "tw.mikan.weather.upgrade.WidgetAssets", $drawable) "WidgetAssets drawables"
  if ($env:MIKAN_REQUIRE_FINAL_ART -eq "1") {
    $finalArt = Join-Path $Root "upgrade\assets\final-art"
    if ($GenArt) {
      Run "python" @((Join-Path $Root "ci\comfy_gen.py"), "--jobs", (Join-Path $Root "ci\final-art-jobs.json"), "--out", $finalArt, "--timeout", "86400") "final-art generation"
    }
    Run "python" @((Join-Path $Root "ci\install-final-art.py"), $finalArt, $drawable) "final-art install"
  }
  $png = (Get-ChildItem $drawable -Filter *.png -File).Count
  Write-Host "  drawable PNGs in drawable-nodpi: $png"
  if (Test-Path $aiDir) {
    $bg = (Get-ChildItem $drawable -Filter "bg_*.png" -File).Count
    Write-Host "  AI scene backgrounds baked: $bg"
    Need ($bg -ge 4) "expected AI background drawables (bg_*) from $aiDir"
  }
}
Step "Emit asset manifest"
Run $Java @("-cp", $desktop, "tw.mikan.weather.upgrade.WidgetAssets", "-", (Join-Path $OutDir "assets")) "WidgetAssets manifest"

# ---------------------------------------------------------------- android dex
Step "Compile Android adapter and build motion DEX"
$androidSrcDir = Join-Path $Work "android-src"
New-Item -ItemType Directory -Force -Path $androidSrcDir | Out-Null
Copy-Item -Recurse -Force (Join-Path $Root "upgrade\android\*") $androidSrcDir
$catName = (Get-Content $CatId -Raw).Trim()
Need ($catName -match '^[A-Za-z_][A-Za-z0-9_]*$') "unexpected cat resource id: $catName"
$wm = Join-Path $androidSrcDir "tw\mikan\weather\upgrade\WidgetMotion.java"
$txt = [IO.File]::ReadAllText($wm)
Need ($txt.Contains('clip(context, root, "cat",')) "WidgetMotion hook marker not found"
$txt = $txt.Replace('clip(context, root, "cat",', ('clip(context, root, "' + $catName + '",'))
[IO.File]::WriteAllText($wm, $txt, (New-Object System.Text.UTF8Encoding($false)))

$androidClasses = Join-Path $Work "android-classes"
$extraDex = Join-Path $Work "extra-dex"
New-Item -ItemType Directory -Force -Path $androidClasses, $extraDex | Out-Null
$androidSrc = @(Get-FileList @((Join-Path $Root "upgrade\src"), $androidSrcDir) "*.java")
$acArgs = @("--release", "8", "-encoding", "UTF-8", "-cp", $AndroidJar, "-d", $androidClasses) + $androidSrc
Run $Javac $acArgs "javac android adapter"

$motionJar = Join-Path $Work "motion.jar"
Run $Jar @("cf", $motionJar, "-C", $androidClasses, ".") "jar motion"
Run (Join-Path $Bt "d8.bat") @("--min-api", "26", "--lib", $AndroidJar, "--output", $extraDex, $motionJar) "d8"
Need (Test-Path (Join-Path $extraDex "classes.dex")) "d8 produced no classes.dex"
Need ((Get-Item (Join-Path $extraDex "classes.dex")).Length -gt 0) "d8 produced empty dex"

# ---------------------------------------------------------------- smali confinement
Step "Verify original smali change is confined to CatWidget"
$post = @(SmaliDiff (Join-Path $Work "recovered-original\smali") (Join-Path $Work "recovered-preview\smali"))
Need ($post.Count -eq 1 -and $post[0] -eq "tw/mikan/weather/CatWidget.smali") ("unexpected smali edits: " + ($post -join ", "))
Write-Host "Only CatWidget.smali changed (motion hook)."

# ---------------------------------------------------------------- version bump
Step "Set release version (versionCode 3 / versionName 1.1)"
$ymlPath = Join-Path $Work "recovered-preview\apktool.yml"
$yml = [IO.File]::ReadAllText($ymlPath)
$yml = [regex]::Replace($yml, '(?m)^(\s*)versionCode:.*$', '${1}versionCode: 3')
$yml = [regex]::Replace($yml, '(?m)^(\s*)versionName:.*$', '${1}versionName: 1.1')
[IO.File]::WriteAllText($ymlPath, $yml, (New-Object System.Text.UTF8Encoding($false)))

# ---------------------------------------------------------------- package
Step "Rebuild unsigned APK (apktool + aapt2)"
$unsigned = Join-Path $Work "unsigned.apk"
Run $Java @("-jar", $Apktool, "b", "--aapt", $Aapt2, (Join-Path $Work "recovered-preview"), "-o", $unsigned) "apktool build"

Step "Inject motion classes as classes2.dex"
Run "python" @((Join-Path $Root "ci\inject-dex.py"), $unsigned, (Join-Path $extraDex "classes.dex")) "inject classes2.dex"

Step "zipalign (4-byte)"
$aligned = Join-Path $Work "aligned.apk"
Run $Zipalign @("-f", "-p", "4", $unsigned, $aligned) "zipalign"

# ---------------------------------------------------------------- release signing
Step "Prepare dedicated long-term release key (section 13)"
if (-not (Test-Path $ReleaseDir)) { New-Item -ItemType Directory -Force -Path $ReleaseDir | Out-Null }
try {
  & icacls $ReleaseDir /inheritance:r /grant:r "$($env:USERNAME):(OI)(CI)F" | Out-Null
} catch { Write-Host "  (icacls ACL restriction skipped)" }
if (-not (Test-Path $Keystore)) {
  $bytes = New-Object byte[] 24
  $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($bytes); $rng.Dispose()
  $pw = -join ($bytes | ForEach-Object { $_.ToString("x2") })
  [IO.File]::WriteAllText($PassFile, ($pw + "`n"), (New-Object System.Text.UTF8Encoding($false)))
  [IO.File]::WriteAllText($KeyPassFile, ($pw + "`n"), (New-Object System.Text.UTF8Encoding($false)))
  $kt = Cap (Join-Path $env:JAVA_HOME "bin\keytool.exe") @(
    "-genkeypair", "-keystore", $Keystore, "-storetype", "PKCS12",
    "-storepass", $pw, "-keypass", $pw, "-alias", $KeyAlias,
    "-keyalg", "RSA", "-keysize", "3072", "-validity", "10000",
    "-dname", "CN=Mikan Weather Release, O=MikanWeather, C=TW")
  Need ($kt.Code -eq 0) "keytool failed to create release keystore"
  Write-Host "  New persistent release keystore created (password stored protected; not shown)."
} else {
  Write-Host "  Reusing existing persistent release keystore."
}
Need (Test-Path $PassFile) "release keystore has no stored password"
# apksigner's file: password reader requires a line terminator; normalize without changing bytes.
$pwTrim = ([IO.File]::ReadAllText($PassFile)).Trim()
[IO.File]::WriteAllText($PassFile, ($pwTrim + "`n"), (New-Object System.Text.UTF8Encoding($false)))
[IO.File]::WriteAllText($KeyPassFile, ($pwTrim + "`n"), (New-Object System.Text.UTF8Encoding($false)))

$releaseApk = Join-Path $OutDir "MikanWeather-1.1-release.apk"
Run $Apksigner @("sign", "--ks", $Keystore, "--ks-key-alias", $KeyAlias, "--ks-pass", ("file:" + $PassFile), "--key-pass", ("file:" + $KeyPassFile), "--out", $releaseApk, $aligned) "apksigner sign"

# ---------------------------------------------------------------- verification
Step "Verify release APK"
$sigR = Cap $Apksigner @("verify", "--verbose", "--print-certs", $releaseApk)
$sig = $sigR.Out
$sig | Tee-Object -FilePath (Join-Path $OutDir "signature.txt")
Need ($sigR.Code -eq 0) "apksigner verify failed"
$sigText = ($sig -join "`n")
Need ($sigText -match "Verified using v2 scheme \(APK Signature Scheme v2\): true") "missing v2 signature"
Need ($sigText -match "Verified using v3 scheme \(APK Signature Scheme v3\): true") "missing v3 signature"

$alignR = Cap $Zipalign @("-c", "-v", "4", $releaseApk)
$alignR.Out | Set-Content -Encoding UTF8 (Join-Path $OutDir "zipalign.txt")
Need ($alignR.Code -eq 0) "zipalign check failed"

$badR = Cap $Aapt2 @("dump", "badging", $releaseApk)
$badR.Out | Set-Content -Encoding UTF8 (Join-Path $OutDir "apk-info.txt")
$badging = $badR.Out
Need (($badging -join "`n") -match "versionCode='3'") "versionCode not 3"
Need (($badging -join "`n") -match "versionName='1.1'") "versionName not 1.1"
Need (($badging -join "`n") -match "targetSdkVersion:'35'") "targetSdk 35 missing"

Step "Verify contents, dex separation and frame counts"
Run "python" @((Join-Path $Root "ci\verify-apk.py"), $releaseApk) "verify-apk"

Step "Write checksums and signing record"
$sha = (Get-FileHash $releaseApk -Algorithm SHA256).Hash.ToLower()
"$sha  MikanWeather-1.1-release.apk" | Set-Content -Encoding ASCII (Join-Path $OutDir "output-sha256.txt")
$certSha = ($sig | Select-String -Pattern "certificate SHA-256 digest:" | Select-Object -First 1).Line.Trim()
$record = @(
  "APK: MikanWeather-1.1-release.apk",
  "package: tw.mikan.weather",
  "versionCode: 3",
  "versionName: 1.1",
  "minSdk: 26",
  "targetSdk: 35",
  "apkSha256: $sha",
  $certSha,
  "keystore: $Keystore (not in repository)",
  "note: release key is dedicated/long-term per spec section 13; original signing key unavailable."
)
$record | Set-Content -Encoding UTF8 (Join-Path $OutDir "release-record.txt")

if ($WithAab) {
  Step "Build Google Play App Bundle (AAB)"
  & (Join-Path $Root "ci\build-aab.ps1") -Apk $releaseApk -OutDir $OutDir -Version "1.1"
}

if (-not $KeepWork) { Remove-Item -Recurse -Force $Work -ErrorAction SilentlyContinue }

Write-Host "`nBUILD OK" -ForegroundColor Green
Write-Host "APK: $releaseApk"
Write-Host "SHA256: $sha"

