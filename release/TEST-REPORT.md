> **已淘汰／不得發行（2026-12-10）**：本報告僅為歷史紀錄。2026-12-08 程式化 2.5D 貓咪版本的 APK 與 AAB 已自本分支最新工作樹移除；其雜湊與 Git 歷史保留供追溯。不得用本報告冒充新版驗收。

# MikanWeather 1.1 — Release Test Report

Package `tw.mikan.weather` · versionCode **3** / versionName **1.1** ·
minSdk **26** · targetSdk **35** · compileSdk **35**.
Source commit for this release tree: `9b3e74f` (artifacts added in the release commit).

## Artifacts (in this folder)

| File | Size | SHA-256 |
|------|------|---------|
| `MikanWeather-1.1-release.apk` | 32.50 MB | `ed453137287bf10ff587d47f5bc80a3f8dd15b234bbc515b7b3dab0e6cf5f481` |
| `MikanWeather-1.1-release.aab` | 32.14 MB | `19a265e87b7e17eb34a0d70eeb51da44263489ac242248c3aa0231943db01309` |

Inputs: original APK `3e114d8d…8ac98a1c`, preview APK `1a8224a5…bbaf2ce53` (see `SHA256SUMS`).

## APK verification (apksigner / zipalign / aapt2)

- APK Signature Scheme **v2: true**, **v3: true**, v1: false, 1 signer.
- Signer cert SHA-256 `718ea9d3694c888162aecf907cc9828e5677720c90114740898e7e1368a8726b`
  (RSA 3072, `CN=Mikan Weather Release`).
- `zipalign -c -v 4`: **Verification successful**.
- Badging: `versionCode='3' versionName='1.1'`, `minSdk 26`, `targetSdk 35`.
- Contents: `classes.dex` + `classes2.dex` (contains `WidgetMotion`); frame counts
  `mc_`=2128 (7 cats × 19 actions × 16), `mw_`=160 (10 × 16), `ms_`=384 (24 × 16);
  AI scene backdrops `bg_`=8.
- Raw logs: `verify/signature.txt`, `verify/zipalign.txt`, `verify/apk-info.txt`,
  `verify/output-sha256.txt`, `verify/release-record.txt`.

## AAB verification (bundletool / jarsigner)

- `bundletool build-bundle` exit 0; `bundletool validate` exit 0.
- `jarsigner` signed and `-verify` OK (self-signed release cert, no timestamp — expected).
- Manifest: `package="tw.mikan.weather"`, versionCode 3, versionName 1.1,
  minSdk 26, targetSdk 35.
- Raw: `verify/aab-sha256.txt`, `verify/manifest-full.xml`.

## Automated scene tests (desktop)

All three suites PASS (`verify/scene-tests.txt`, `verify/test-results.txt`):

1. Weekday rollover, 24 solar terms, 4 seasons, independent weather, motion offsets,
   bounds, rain reaction, unknown-input handling.
2. 7 independent rig profiles, all pose states finite, articulated walking, moving
   weather particles, lightning gating, midnight/date/weekday flip.
3. 7 layers, depth-ordered parallax, fixed UI, 5 lighting states, 4 seasons, 24
   unique solar terms, layered weather back/front FX, observed-data gating, 160
   composed headless frames, safe null handling.

## Store compatibility / privacy / permissions

- Permissions: **only** `INTERNET`, `ACCESS_NETWORK_STATE` (normal, non-dangerous,
  no runtime prompt). No location/storage/camera/ads-ID.
- `allowBackup="false"`, `usesCleartextTraffic="false"`, no `debuggable`/`testOnly`.
- No native libraries (no ABI/64-bit concern). Launcher activity exported; widget
  receiver non-exported; `WeatherJob` guarded by `BIND_JOB_SERVICE`.

## Local AI art (no paid services)

Four seasonal painterly plates generated locally with ComfyUI 0.46.0 (Z-Image Turbo)
on an RTX 5060 Ti 16 GB; tracked at `upgrade/assets/ai/season_0..3.png`, baked to
day/night `bg_*` drawables and shown behind the animated sprite layers. Character
sprite remains the fully-articulated procedural 2.5D render.

## Signing material

The release keystore and password files live **outside the repository**
(`%USERPROFILE%\.mikan\release\`) and are **not** included in any commit, per
spec §13. Original signing key is unavailable; a dedicated long-term release key is
used.

## Honest remaining gates

- Physical-device install, launcher widget playback, and power/FPS profiling.
- Google Play upload (publisher account + upload-key/App Signing).
- Repackaging distribution rights must be confirmed before publishing.
