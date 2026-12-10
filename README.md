# 橘日氣象 MikanWeather

台灣在地天氣的 Android 桌面小工具：左側即時氣溫與預報，右側一隻會呼吸的貓。
七隻貓依星期輪替，背景是四季擬真場景，並依實際氣象資料疊上雨、雪、霧或雷雨。

## 目前版本

`2.3`（versionCode 2）— 角色與氣候素材全面汰換、小工具分層改版

- APK：`build/MikanWeather_v2.3.apk`
- 開發紀錄與已知限制：[docs/DEVELOPMENT_LOG_2.3.md](docs/DEVELOPMENT_LOG_2.3.md)
- 規範：[docs/UPGRADE_SPEC.md](docs/UPGRADE_SPEC.md)

## 專案結構

```
android/                純 Java Android 專案（無外部依賴）
  app/src/main/
    java/tw/mikan/weather/
      CatWidget.java      小工具（RemoteViews 六層組裝）
      CatRoster.java      七隻貓的名冊與輪替
      CatArt.java         由腳本產生，角色 → drawable
      SolarTerm.java      24 節氣日期表與倒數
      Lighting.java       五段日夜光影
      WeatherScene.java   天氣碼 → 底圖 / 洗色 / 粒子
      Forecast / Store / WeatherActivity / WeatherJob
    res/drawable-nodpi/   全部美術素材（WebP）
art/
  cats/                 7 角色 x 5 姿態（512² 透明 PNG）
  scenes/               四季底圖
  solar/                24 節氣徽章
  overlays/             光影、洗色、天氣粒子
  gen/gen_cats.py       v2 舊版程序化繪製（已淘汰，保留對照）
tools/
  build-apk.ps1         手動建置＋簽署（aapt2 / javac / d8 / zipalign / apksigner）
  art/                  素材生成、去背、轉檔、預覽渲染腳本
  tests/                可在桌面 JVM 執行的邏輯測試
docs/                   規範、開發紀錄、驗收圖
```

## 建置

需要 Android SDK build-tools 35.0.0（`tools/setup-android.ps1` 可自動安裝到 `.tools/android`）與 JDK 17。

```powershell
pwsh tools/build-apk.ps1 -Out "build/MikanWeather_v2.3.apk" -VersionName 2.3 -VersionCode 2 -Sign
pwsh tools/tests/run-logic-test.ps1
```

簽章金鑰放在 `.tools/release.jks`，不進版控。

## 重新產生美術素材

需要本機 ComfyUI（`127.0.0.1:8188`）與 Qwen-Image 2.1 權重，以及 `pip install rembg onnxruntime numpy scipy`。

```powershell
python tools/art/art_batch.py cats      # 7 x 5 姿態
python tools/art/art_batch.py scenes    # 四季底圖
python tools/art/art_batch.py solar     # 24 節氣徽章
python tools/art/recut.py               # 重新去背與對齊（不耗 GPU）
python tools/art/overlays.py art/overlays
python tools/art/prepare_assets.py art/overlays
```

素材的生成提示、種子與流程都寫在腳本裡，可完整重現。
