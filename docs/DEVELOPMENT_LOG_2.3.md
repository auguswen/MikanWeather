# 橘日氣象 MikanWeather v2.3 開發紀錄

日期：2026-12-10（Asia/Taipei）
分支：`feature/v2.3-art-refresh`
範圍：角色與氣候素材全面汰換、小工具分層改版、可重現建置流程

本文件只記錄**已經實際產出並驗證過**的內容；未完成與做不到的部分列在第 6、7 節，不以推測代替結果。

---

## 1. 本版解決的問題

v2.1 規範要求七隻獨立角色與擬真氣候，但前一代素材是 Pillow 參數化繪製的扁平向量圖
（`art/gen/gen_cats.py`），輪廓斷裂、耳朵接合不自然、尾巴姿態不連續，屬於佔位等級，無法作為視覺驗收。

v2.3 改用**本機 ComfyUI + Qwen-Image 2.1** 生成，再以 `rembg` 去背、幾何對齊成可播放的精靈圖。
整條流程寫成腳本，可重跑、可重現，不依賴雲端額度。

## 2. 素材產出

### 2.1 生成管線

| 步驟 | 做法 | 腳本 |
|---|---|---|
| 角色本體 | Qwen-Image 2.1 int8，6 步 / cfg 1.0 / euler-simple，1024² | `tools/art/art_batch.py cats` |
| 姿態衍生 | 以 idle 圖為參考圖餵入 `TextEncodeQwenImage21`（768²），只改姿態不改角色 | 同上 |
| 去背 | `rembg`（u2net 為主、isnet-anime 備援，取邊界較純淨的遮罩） | `tools/art/recut.py` |
| 對齊 | 等高縮放、底部接地、水平質心對齊，輸出 512² | 同上 |
| 四季背景 | Qwen-Image 2.1，14 步 / cfg 4.0 ＋ 負向提示，1024² 生成後中央裁 2:1 | `tools/art/art_batch.py scenes` |
| 節氣徽章 | 10 步 / cfg 3.0 產生圓形徽章，以圓形 alpha 去背 | `tools/art/art_batch.py solar` |
| 光影與天氣層 | numpy / scipy 程序化生成，種子固定 | `tools/art/overlays.py` |

### 2.2 角色（7 × 5 姿態 = 35 張，全部獨立檔案）

| 檔案前綴 | 角色 | 外觀設定 |
|---|---|---|
| `cat_mon_mikan` | 橘太郎 | 橘色虎斑、額頭條紋、翡翠綠眼、奶油白胸腹 |
| `cat_tue_yuki` | 雪莉 | 純白長毛、天藍眼、耳際粉色緞帶 |
| `cat_wed_silver` | 阿銀 | 銀灰短毛、琥珀眼、圓潤體態 |
| `cat_thu_kuro` | 小黑 | 炭黑短毛、薄荷綠眼、金色鈴鐺項圈、胸前白斑 |
| `cat_fri_hana` | 花花 | 三花（白底橘塊＋黑耳）、藍灰眼、耳後小雛菊 |
| `cat_sat_pudding` | 布丁 | 暹羅重點色、奶油身＋巧克力色四肢與面罩、藍眼 |
| `cat_sun_chubby` | 胖胖 | 棕灰虎斑、極圓身型、琥珀小眼 |

姿態：`idle`、`breathe`、`blink`、`sleep`、`stretch`。透明 PNG 經 `prepare_assets.py` 轉為 384² WebP。

### 2.3 場景、節氣與天氣

| 類別 | 數量 | 檔案 |
|---|---|---|
| 四季擬真底圖 | 4 | `scene_spring / summer / autumn / winter`（768×384） |
| 節氣徽章 | 24 | `solar_<id>`（256²，圓形去背） |
| 光影層 | 5 | `light_dawn / day / dusk / night / deep`（256×128） |
| 天色洗色層 | 7 | `wash_clear / thin / cloud / rain / storm / snow / fog` |
| 天氣粒子 | 11 | `rain_a0-2`、`storm_a0-2`、`snow_a0-2`、`fog_a0-1`（512×256，逐格位移做飄移） |

原始 1024 生成圖保留在 `art/raw/`（不進版控），可重新去背而不必重跑模型。

## 3. 程式架構

小工具從單張背景圖改為**六層堆疊**（`res/layout/widget.xml`）：

```
FrameLayout card
|-- backdrop   季節擬真底圖（WeatherScene）
|-- wash       天氣洗色層（WeatherScene）
|-- light      時段光影層（Lighting）
|-- weather    ViewFlipper x3，雨 / 雪 / 霧逐格位移
|-- shade      左側暗角，保證白字可讀
|-- 內容列     左：城市 / 溫度 / 天氣 / 高低溫；右：貓 + 節氣徽章
`-- details    來源與時間戳 ＋ 節氣倒數
```

| 模組 | 職責 |
|---|---|
| `CatRoster` | 7 角色名冊、**依本地星期**選角（週一＝橘太郎 … 週日＝胖胖）、6 格呼吸循環 `{idle, breathe, blink, breathe, sleep, breathe}` |
| `CatArt` | 由 `tools/art/prepare_assets.py` 自動產生，直接引用 `R.drawable`，缺圖即編譯失敗 |
| `SolarTerm` | 2024–2036 年 24 節氣日期表（依視太陽黃經計算）、當前節氣、下一節氣倒數、季節對應 |
| `Lighting` | 5 段光影：05:00 前、07:00、16:30、18:30、22:30 |
| `WeatherScene` | WMO code → 底圖＋洗色＋粒子；未知 code 走多雲，不憑空造天氣 |
| `CatWidget` | 組裝 RemoteViews、點擊呼嚕互動（1.7 秒後復原）、`drawAll` |

節氣只影響徽章與季節氛圍，**不會**因為節氣名稱而顯示對應天氣：大雪節氣不會自動下雪，
只有氣象資料回報降雪才會出現雪層。

## 4. 建置

```powershell
pwsh tools/build-apk.ps1 -Out "build/MikanWeather_v2.3.apk" -VersionName 2.3 -VersionCode 2 -Sign
```

流程：`aapt2 compile → 注入 manifest package → aapt2 link → javac → d8 → 塞入 classes.dex → zipalign → apksigner`

| 項目 | 版本 |
|---|---|
| build-tools | 35.0.0（aapt2 / d8 / zipalign / apksigner） |
| platform | android-35 |
| JDK | Microsoft OpenJDK 17.0.21 |
| minSdk / targetSdk | 26 / 35 |

簽章金鑰位於 `D:\AI\MikanWeather\.tools\release.jks`，**不進版控**（`.gitignore` 已排除 `*.jks`）。
憑證 SHA-256：`658947f0a4f3566c2dd28e5a764215afc85c484f09615d6165eb968bc4f6d337`

## 5. 驗證結果

### 5.1 邏輯測試（桌面 JVM 執行，38 項全過）

`tools/tests/TestLogic.java`：

- 節氣日期：2025 立春 2/3、春分 3/20、夏至 6/21、冬至 12/21；2026 立春 2/4；2024 大雪 12/6
- 當前節氣：12/10 → 大雪、12/21 → 冬至、跨年 1/2 → 冬至、1/5 → 小寒
- 倒數：12/10「再 11 天 · 冬至」、12/21「今日 · 冬至」、12/31「再 5 天 · 小寒」
- 2024–2036 共 312 個節氣日期皆落在正確月份且嚴格遞增
- 光影邊界：04:59 深夜、05:00 清晨、12:00 白天、17:30 黃昏、19:00 夜晚、22:30 深夜
- 天氣分層：晴無粒子、多雲洗色、63 雨 3 格、75 雪改用冬景、95 雷雨 3 格、45 霧 2 格、未知 code 走多雲
- 角色：7 隻 ×6 格皆非空、呼嚕狀態全為眨眼、idle 與 sleep 不同、24 個徽章互不重複

執行：`pwsh tools/tests/run-logic-test.ps1`

> 測試曾抓出真實缺陷：節氣當天原本顯示「再 15 天 · 小寒」，已修正為「今日 · 冬至」。

### 5.2 APK

| 項目 | 值 |
|---|---|
| 檔案 | `build/MikanWeather_v2.3.apk`（另存一份於專案根目錄） |
| 大小 | 1.57 MB |
| versionName / versionCode | 2.3 / 2 |
| SHA-256 | `F011922662C2E27D93F723AD3BED8C4AD047B0B5D3E749FA6255158AF04A7953` |
| 簽章 | v1 / v2 / v3 已簽，`apksigner verify` 通過 |
| 資源 | 88 個 drawable，共 1.52 MB |

原版 `MikanWeather_original(3).apk` 與 `MikanWeather_1.1_preview.apk` 未更動。

### 5.3 視覺驗收圖（皆由出貨資源渲染，非概念圖）

| 檔案 | 內容 |
|---|---|
| `docs/images/widget-states.png` | 六種狀態：春晴白天／夏雨夜／秋多雲黃昏／冬霧清晨／春雷雨深夜／冬雪 |
| `docs/images/cat-roster-grid.png` | 7 角色 × 5 姿態總表 |
| `docs/images/solar-terms.png` | 24 節氣徽章 |
| `res/drawable-nodpi/widget_preview.webp` | 小工具選擇器預覽圖 |

## 6. 已知限制（未完成，不計入驗收）

1. **沒有實機驗證**：本輪環境無連接裝置（`adb devices` 為空），APK 只做到編譯、簽章、靜態檢查與離線渲染，未在 realme 手機或模擬器上實際掛載小工具。
2. **RemoteViews 的動畫上限**：只能靠 `ViewFlipper` 逐格切換，沒有補間。這也是規範中「四足慢走、小跑、跳躍、翻滾」無法在此形態達成的原因。
3. **動作庫不足**：目前只有 5 個姿態（呼吸、眨眼、打盹、伸懶腰），規範列的 20+ 動作尚未製作。
4. **玻璃翻頁時鐘未實作**：規範的 5×3 大型玻璃時鐘版面不在本輪範圍，現行仍是 4×2 資訊型小工具。
5. **氣候動態不完整**：已有雨、雪、霧、雷雨、雲量、五段光影；尚未實作地面濺水、水波、落葉與花瓣飄落、風吹草木、閃電明暗。
6. **節氣沒有獨立場景層**：只有徽章與季節底圖的組合，規範要求的 24 組節氣專屬細節與動態尚未逐一製作。
7. **氣溫顯示沿用既有行為**：`24°C`（度數符號＋C），未改成 `24°` 排版。

## 7. 進度（按規範驗收項目，非猜測）

| 驗收項目 | 狀態 | 依據 |
|---|---|---|
| 大型桌面小工具存在 | 部分 | 4×2 分層版面可編譯；未實機掛載 |
| 玻璃翻頁時鐘 | 未開始 | — |
| 七日每隻獨立角色 | 已達成 | 7 角色 ×5 姿態獨立檔案，依星期輪替 |
| 角色完整動作庫 | 約 20% | 5 / 約 25 個動作 |
| 擬真動態氣候（≥12 種） | 約 50% | 已有雨、雪、霧、雷雨、雲量、光影；缺濺水、水波、風、閃電、熱氣 |
| 四季擬真場景 | 已達成 | 4 張獨立底圖 |
| 四季動態元素 | 未開始 | 僅靜態底圖 |
| 24 節氣 | 部分 | 日期演算法＋24 徽章完成；場景細節與動態未做 |
| 五種日夜光影 | 已達成 | 5 層，測試涵蓋邊界時刻 |
| 點擊互動 | 部分 | 呼嚕互動，其餘未做 |
| 保留既有功能 | 已達成 | 預報、城市、來源、快取、農曆節慶未改動 |
| 可重現簽署 APK | 已達成 | 腳本化建置＋固定金鑰 |
| 實機測試與耗電量測 | 未完成 | 無裝置 |
| 素材清單與資源報告 | 已達成 | 本文件第 2 節 |

整體：**v2.3 自訂範圍（角色素材＋分層改版＋可重現建置）100% 完成；v2.1 完整規範約 45%。**

## 8. 下一步

1. 實機掛載小工具，確認 `ViewFlipper` 逐格動畫在 realme 上的幀率與耗電；必要時把 6 格降為 4 格或拉長間隔。
2. 補動作素材：以現有 idle 為參考圖，擴充走路 4 幀、轉身 3 幀、舔毛 3 幀。
3. 節氣專屬層：每個節氣加一張 512×256 前景裝飾（花瓣、落葉、麥穗、雪晶），疊在粒子層之上。
4. 補齊氣候動態：地面濺水、水波、低頻閃電。
5. 玻璃翻頁時鐘：RemoteViews 做不到真正的翻頁動畫，需要另案技術驗證。
