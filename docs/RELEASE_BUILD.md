# MikanWeather — Release Build, Signing & Store Readiness

Windows-native, reproducible pipeline for the 2.5D upgrade of `tw.mikan.weather`.
Covers the Android SDK/D8/Apktool toolchain, formal release signing, the signed
APK, the signed Google Play App Bundle (AAB), and the store compatibility /
privacy / permission audit. Companion to `docs/UPGRADE_SPEC.md` section 13.

## 1. Toolchain

Tools are discovered (not on `PATH`); the scripts resolve them explicitly.

| Tool | Path | Notes |
|------|------|-------|
| Android SDK | `D:\AI\Tools\SDKs\AndroidSDK` | override with `ANDROID_SDK_ROOT` / `ANDROID_HOME` |
| build-tools | `...\build-tools\35.0.0` | `aapt2.exe`, `apksigner.bat`, `zipalign.exe`, `lib\d8.jar` |
| platform | `...\platforms\android-35\android.jar` | compileSdk 35 |
| JDK | `%JAVA_HOME%` → Microsoft OpenJDK 17.0.21 | `java`, `keytool`, `jarsigner`, `jar` |
| apktool | `%TEMP%\opencode\tools\apktool-2.12.1.jar` | SHA-256 `66cf45…3aeafa` (pinned) |
| bundletool | `%TEMP%\opencode\tools\bundletool.jar` | 1.18.3, SHA-256 `a099cf…028e29` (pinned) |
| python | `python` (3.12) | `$env:PYTHONUTF8=1` required |

> The jars are downloaded on first use by the scripts to `%TEMP%\opencode\tools`
> and hash-verified. `ANDROID_SDK_ROOT`/`ANDROID_HOME` and `JAVA_HOME` must be set
> or defaulted as above. PowerShell 5.1 is supported.

## 2. Build the signed APK

```powershell
pwsh -File ci\build-android.ps1            # or powershell.exe -File ...
pwsh -File ci\build-android.ps1 -WithAab   # also build + sign the AAB
```

Pipeline: verify `SHA256SUMS` → apktool decode original + preview (never overwritten)
→ compact 4x2 widget patch → smali-equality assert → motion DEX integration
(single changed file `CatWidget.smali`) → desktop tests (3 suites) → regenerate
`res/drawable-nodpi` runtime assets + `out\assets\manifest.json` → compile Android
adapter against `android.jar` → `d8` → inject `classes2.dex` → bump version to
3 / 1.1 → apktool build (aapt2) → `zipalign -p 4` → generate/reuse release key →
`apksigner` sign (v2+v3) → verify signature, alignment, badging, dex separation and
frame counts (`mc_`=2128, `mw_`=160, `ms_`=384).

## 3. Build the signed AAB (Google Play)

Runs automatically with `-WithAab`, or standalone against an existing signed APK:

```powershell
pwsh -File ci\build-aab.ps1 -Apk out\MikanWeather-1.1-release.apk -Version 1.1
```

Pipeline: signed APK → `aapt2 convert --output-format proto` → `ci\make-bundle-module.py`
(AAB module layout: `manifest/`, `dex/`, `res/`, `resources.pb`, `native/`, `root/`;
`META-INF/` dropped) → `bundletool build-bundle` → `bundletool validate` →
`jarsigner` sign with the release key → `jarsigner -verify` → `bundletool dump manifest`
(asserts package `tw.mikan.weather`, versionCode 3, versionName 1.1, targetSdk 35).

## 4. Signing policy (spec section 13)

- The original APK's key is unavailable, so a **dedicated long-term release key** is
  used. It is **not** a debug/test key.
- Keystore + password files live **outside the repository** at
  `%USERPROFILE%\.mikan\release\` (`mikan-release.jks`, `storepass.txt`,
  `keypass.txt`), ACL-restricted. They are never printed, logged, or committed.
- Cert DN `CN=Mikan Weather Release, O=MikanWeather, C=TW`, RSA 3072, validity ~27y.
- Release APK cert SHA-256: `718ea9d3694c888162aecf907cc9828e5677720c90114740898e7e1368a8726b`.
- Back up the keystore + passwords securely. Losing them blocks future updates
  (unless Play App Signing upload key is reset).

## 5. Deliverables (`out\`, git-ignored; rebuilt by the scripts)

| File | Content |
|------|---------|
| `MikanWeather-1.1-release.apk` | signed APK (v2+v3) |
| `MikanWeather-1.1-release.aab` | signed App Bundle for Play |
| `output-sha256.txt` / `aab-sha256.txt` | artifact SHA-256 |
| `signature.txt` / `zipalign.txt` / `apk-info.txt` | apksigner, alignment, badging |
| `manifest-full.xml` | dumped AAB manifest (permission audit) |
| `release-record.txt` | package/version/cert summary |
| `scene-tests.txt` | desktop scene test results |

## 6. Store compatibility & permission audit

- `compileSdk` / `targetSdk` **35**, `minSdk` **26** — current Play target requirement.
- No native libraries → no ABI/64-bit concern.
- `android:debuggable` and `android:testOnly` absent (default false).
- `allowBackup="false"`, `usesCleartextTraffic="false"`.
- Permissions: **only** `INTERNET`, `ACCESS_NETWORK_STATE` — both normal,
  non-dangerous, no runtime prompt, nothing sensitive. No location, storage,
  camera, ads-ID, or tracking SDKs.
- Components: launcher `WeatherActivity` (exported, MAIN), widget receiver
  `CatWidget` (exported=false, APPWIDGET_UPDATE), `WeatherJob` (exported=true but
  guarded by `android.permission.BIND_JOB_SERVICE`).
- Data Safety: no user data collected/shared by the app; weather fetched over
  HTTPS. Confirm the declaration in the Play console before upload.

## 7. Honest remaining gates (not automated here)

- Physical-device install, launcher widget playback, and power/FPS profiling.
- Google Play upload (needs the publisher account and an upload-key/App Signing setup).
- Character art: the centerpiece cat sprite (`mc_`, 7 cats × 19 actions × 16 frames)
  remains a fully-articulated procedural 2.5D render. Refining *that* to painted art
  while keeping all 2128 articulated frames is not solved here (AI T2I cannot produce
  frame-consistent articulation); it is not faked.
- Repackaging note: this build layers onto the preserved APK; ensure distribution
  rights before publishing to Play.

## 8. Local AI art (ComfyUI, no paid services)

Refined seasonal backdrops are generated locally on the RTX 5060 Ti 16 GB via ComfyUI
(0.46.0, torch 2.14.1+cu130) — no cloud/paid image service.

- Models already on disk (`E:\AI_Data\AI_Models`): `z_image_turbo_bf16` (Lumina2, 16-ch
  `ae` VAE, encoder `qwen_3_4b`) and `qwen_image_2.1_*`. ComfyUI exposes them via
  `extra_model_paths.yaml`.
- Start the local server once: `D:\AI\ComfyUI\.venv\Scripts\python.exe main.py`.
- Generate the four tracked plates (`upgrade/assets/ai/season_0..3.png`, 1280×640,
  fixed seeds 1001–1004) with `ci/comfy_gen.py --jobs ci/art-jobs.json --out upgrade/assets/ai`,
  or let the build do it: `ci\build-android.ps1 -GenArt`.
- `WidgetAssets` bakes day/night graded copies (`bg_<season>_<0|1>.png`, 1000×500)
  into `res/drawable-nodpi`; the build asserts `bg_=8`.
- Runtime: `integrate-motion.py` inserts a bottom `scene_bg` ImageView behind the
  original text and the animated `mc_/mw_/ms_` sprite layers; `WidgetMotion` picks
  `bg_<season>_<day|night>` per term/light. All original features, click targets and
  every animation are preserved.
- This turns the earlier fully-transparent widget into a scenic widget. To revert to
  the transparent look, omit the plates from `upgrade/assets/ai/` (build then bakes
  no `bg_`, and `scene_bg` stays empty/transparent).
