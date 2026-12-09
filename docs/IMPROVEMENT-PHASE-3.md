# 橘日氣象第三階段開發與驗收

既有改良分支從 `c85b4d1` 接續。修正版測試 APK 使用 `20babbb6eeba88da3cd362b43beea3e36d0ea28e` 的原始碼。回收分支與原始 APK 保持原版本，草稿 PR #1 保持未合併。

## 功能實作率 6／8（75%）

分母是下表八項交付範圍。完成表示雲端能建置或檢查其實作，實機驗收另計。

| 項目 | 結果 |
| --- | --- |
| 桌面每分鐘時間翻頁與跨午夜日期翻頁 | 部分。新增桌面 ViewFlipper 的實際進出場翻頁。既有更新落在分鐘開始 700 ms 內才播放，跨午夜才翻日期。其餘時間由系統 TextClock 顯示準確時間與日期。 |
| 既有七隻平面貓與動作 | 完成程式與素材。七日輪替，42 組核心動作逐組驗證。眨眼取樣保留在兩種播放速度。 |
| 第二套角色 | 待素材。未取得 `MikanWeather_CatAssets_20261209.zip`，保留上一階段的主題切換接口與原有角色。 |
| 氣候、四季、節氣及日照 | 完成程式整合。依原氣象城市的座標推算日出日落，靠近季節交界交叉淡化景觀。24 組節氣保留獨立索引與畫格。晴、雲、陰、雨、雷、霧、雪的氣候色階按觀測條件套用。 |
| 三層視差 | 完成資源與 Launcher 接線。遠景、薄霧中景、植物近景保持獨立，持續循環。 |
| 自適應播放與省電 | 完成程式。正常角色及氣候目標約 6 FPS，熱度中等約 4 FPS，嚴重熱度或省電時選用無自動計時的靜態版面。遠／中／近景維持 4 FPS。 |
| 4×2 版面與縮放 | 完成程式。保留透明三欄，依 Launcher 提供的寬度調整字級；縮放回呼重繪而不觸發氣象請求。 |
| 獨立安裝包與備份 | 完成建置與驗證。測試包 `tw.mikan.weather.widgettest`、原正式包 `tw.mikan.weather`。 |

日出、日落採天文推算，含標準地平線與折射近似。數值代表原氣象城市採樣座標的預估時間，未使用手機定位，亦未以地形遮擋或實際雲層校正。

### Android 14 桌面時鐘相容性

AOSP TextClock 自行在可見時重新排程及處理時區、系統校時。ViewFlipper 支援 RemoteViews 修改指定頁與播放間隔，其宿主有螢幕開關與視窗可見性控制。Android 沒有公開的 RemoteViews 介面能將 TextClock 每次分鐘更新直接連到 ViewFlipper。一般小工具排程也不保證分鐘或午夜邊界。本版沿用原刷新，未新增前景服務、喚醒鎖、精確鬧鐘或分鐘輪詢。若未命中時間窗，原生時間與日期仍會準確顯示。點時鐘可開啟每分鐘即時翻頁的原有即時場景。

- [AOSP Android 14 TextClock](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-14.0.0_r1/core/java/android/widget/TextClock.java)
- [AOSP Android 14 ViewFlipper](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-14.0.0_r1/core/java/android/widget/ViewFlipper.java)
- [AOSP Android 14 ViewAnimator](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-14.0.0_r1/core/java/android/widget/ViewAnimator.java)

## 自動驗證

交付包的驗證證據涵蓋三套 JVM 測試、原 APK Smali 比對、Android 編譯、APK 結構／簽章／套件識別、2,889 張素材的逐檔檢查，以及備份還原。565 張新增或改變的素材已獨立提交，另有 2,324 張與前一階段位元一致。留存程式碼審查發現時鐘和貓咪容器選取衝突，已以原始貓咪 ID 修正並重新建置。Token 用量無可用介面。

## 正式實機驗收 0／5（0%）

目前沒有連線的 Android 14／realme 手機。實機須另驗證以下項目。

1. 正式與測試包並裝、開啟及移除測試包時正式版資料保留。
2. 桌面刷新命中分鐘邊界時的翻頁、跨午夜、時區與手動校時。
3. realme Launcher 的預設 4×2、最小縮放與字型放大時的裁切。
4. 貓咪觸摸反應、眨眼、天候、三層視差和實際畫面流暢度。
5. 裝置鎖定、頁面不可見、嚴重熱度與省電模式下的停播、記憶體及耗電。
