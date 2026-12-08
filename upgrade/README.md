# MikanWeather incremental 2.5D scene engine (v2.2 development snapshot)

This is a standalone, Java 8-compatible scene module plus desktop asset generator. It is **not** an
Android APK and **not** the recovered original Java source. Original APK inspected:
`tw.mikan.weather.CatWidget`, `Forecast`, `Store`, `WeatherJob`, `WeatherActivity`.
Original APK SHA-256: `3e114d8d9cbf24cb003c5039d7386cf58cae26e83feee748b709f3cd8ac98a1c`.

The original APK, the original preview APK, `SHA256SUMS` and all earlier work are preserved unchanged.

## What this snapshot implements (v2.2 section 12)

The scene is composed as the seven mandated depth layers, far → near, each with its own parallax:

| # | Layer (`DepthLayer`) | Parallax | Content |
|---|---|---|---|
| 1 | `SKY`  | 0.06 | sky gradient, sun/moon, stars, distant clouds |
| 2 | `FAR`  | 0.16 | far mountain ridges + atmospheric haze |
| 3 | `MID`  | 0.32 | mid-ground terrain, season + solar-term scenery, swaying trees |
| 4 | `FOREGROUND` | 0.52 | near ground band and (after the cat) occluding grass/reeds |
| 5 | `CAT`  | 0.64 | one independent cartoon cat + ground contact shadow |
| 6 | `FX`   | 0.86 | realistic weather particles/fog/light, split into back & front sub-passes |
| 7 | `UI`   | 0.00 | transparent glass flip clock + information panel, fixed & never occluded |

Supporting model classes:

- `Camera` – deterministic slow drift; produces depth-scaled parallax offsets. UI never moves.
- `Lighting` – five time-of-day palettes (dawn/day/dusk/night/deep-night) with sky gradient,
  ambient grade, sun/moon placement and shadow strength. The grade is applied to environment and cat
  **before** the UI so information keeps full contrast.
- `SeasonScene` – four season base palettes + 24 solar-term decorative overlays (accent tint + a
  decorative particle kind). Terms are culture/atmosphere only; observed weather is never inferred
  from a term (e.g. the 大雪 term does not fabricate snow).
- `WeatherLayer` – `sample()` keeps the original flat set for regression; `sampleLayered()` returns
  back/front sub-passes and adds splashes, puddle ripples, wind streaks, frost glints, layered mist
  and moon glow. All driven by observed weather/wind/temperature/light.
- `ScenePainter` – composes the layers onto the shared `Surface` (Android `Canvas` and Java2D both
  implement it). Keeps that interface unchanged so existing adapters stay valid.

## Build & test (Windows PowerShell, JDK 17+)

The source files are UTF-8; pass `-encoding UTF-8` (the console default code page is not UTF-8):

```powershell
$files = Get-ChildItem src,preview,test -Recurse -Filter *.java | ForEach-Object FullName
javac --release 8 -encoding UTF-8 -d build $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp build tw.mikan.weather.upgrade.SceneEngineTest
java -cp build tw.mikan.weather.upgrade.AnimationTest
java -cp build tw.mikan.weather.upgrade.LayeredSceneTest
```

## Generate runtime frames + masters + manifest

From the project root:

```powershell
powershell -ExecutionPolicy Bypass -File ci/build-assets.ps1      # Windows
```
```bash
bash ci/build-assets.sh                                           # macOS/Linux/Codemagic
```

This writes runtime drawables to `upgrade/assets/drawable` (cat `mc_`, weather `mw_`, solar-term
`ms_`, flip digits, weekday glyphs, weather icons), master scenes to `upgrade/assets/meta/master`
(20 season×lighting + 24 solar-term, 1920-wide), and a hashed `upgrade/assets/meta/manifest.json`.
Bulk PNGs are git-ignored; the tracked manifest records counts, layer table and SHA-256 hashes so a
regenerated set can be verified.

## Integration boundary (unchanged contract)

Caller provides local time, normalized WMO code, wind in m/s and temperature in Celsius. Confirm the
original `Forecast` normalization before wiring. `Frame` fields describe positions and animation
phases, not pre-rendered sprites. Continuous launcher animation remains a separate feasibility gate:
`AndroidSceneSurface` renders a snapshot onto a `RemoteViews` bitmap; that is not, by itself,
continuous desktop animation. No per-frame Binder updates, overlay permission or wake locks are used.
`WidgetMotion.apply` selects frames from resource flips/battery-saver state only.

## Honest status

- Done and locally verified: seven-layer depth/parallax structure, fixed legible UI, five lighting
  states, four seasons, 24 solar terms, layered weather FX, glass flip-clock drawing, asset + manifest
  generation, and three passing regression suites (including a 160-frame headless render smoke test
  and real-pixel day/night/weather validation).
- Characters are procedurally rendered, animated and depth-correct stand-ins — **not** final
  hand-painted 2.5D art.
- Not yet done here: recovered original Smali has **not** been rebuilt/signed in this environment;
  Android SDK/D8/Apktool, cloud build, real Android 14 launcher playback and phone power/fluency
  measurement are all outstanding and are the remaining acceptance gates. See
  `docs/2.5D_ENGINE.md` and `docs/UPGRADE_SPEC.md`.
