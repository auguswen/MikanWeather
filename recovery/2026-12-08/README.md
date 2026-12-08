# 橘日氣象雲端工作區回收紀錄

本次回收於 2026-12-08 核對 `auguswen/MikanWeather` 的既有分支與目前工作區。開發基準為 `original-android/` 的 Android 1.0。原版 APK 的簽章、檔案雜湊及編譯內容比對都已通過。

| 檔案或分支 | 證據 |
| --- | --- |
| GitHub `main` | `f68aa84c1e188b424132dc74ac192de759e2ffed` |
| GitHub `fix/compact-transparent-widget` | `cf0b5a425e16d13396ad46c8fb3ffeec08555caf`，含正式規範、場景實驗、發行與測試紀錄；備份分支直接繼承這個提交。 |
| GitHub 原 APK | `MikanWeather_original(3).apk`，從 `0b2848340bb8971052a08354fbe69ab17a4c7b93` 加入。SHA-256 與 `apk/MikanWeather-1.0-original.apk` 及舊建置目錄、先前下載取回的檔案完全相同。 |
| GitHub 早期預覽 APK | `MikanWeather_1.1_preview.apk` SHA-256 為 `1a8224a5502359ab3b5818f9fc66d6705992e043a16630873a9e3a2bbaf2ce53`。該分支另外含已發行 APK 與 AAB。 |
| 工作區 1.0 | SHA-256 為 `3e114d8d9cbf24cb003c5039d7386cf58cae26e83feee748b709f3cd8ac98a1c`，575,157 bytes。首次交付原始碼可重建同一組 20 個應用 payload，包含 DEX、全部資源及 Manifest。 |
| 工作區 1.1 | SHA-256 為 `9477eed48d927e74630edf2dca931c6cd3283f509b496c8277db3eeb51cb67fe`，2,943,522 bytes。檔案保留自上一輪的時鐘與七貓實驗。與 GitHub 同號預覽及遠端發行版本分開辨識。 |

## 回收內容

- `original-android/` 包含原版 Java、XML、圖像與 Gradle 設定；內附 `PROVENANCE.md` 與原版重建比對腳本。原版程式取自仍存在的原始檔、原始建立檔案的對話輸入、當時的素材及相關寫檔紀錄。二進位僅用於驗證，初始檔案未保存來源雜湊的註解及排版無法獨立驗證。
- `snapshot-1.1/android/` 為此次正式開發前直接擷取的工作區原生專案。保留 App Widget、系統時鐘、日期、星期輪值、當時的畫格、資料供應器與更新排程。
- `web/` 為之前交付的網頁版、資料代理、降級快取和對應場景。以 Python 啟動 web/server.py，預設在 3000 埠提供網頁。
- `assets/` 保存生成時的七張原圖與檔名雜湊對照。成品及歷史原型的授權或來源見 `assets/PROVENANCE.md`、`DEPENDENCIES.md`。
- `development/` 收有最初保留的測試程式、測試資料、介面檢查截圖、視覺參考、建置檔、編譯結果與 APK 驗證紀錄。`source-locations.json` 記載原路徑。
- `dependencies/` 保存當時使用的 JVM 測試 JAR、以及歷史原型的原發布字體壓縮檔和其中授權。Android SDK、JDK 版本與取得方式見依賴表。
- `SHA256SUMS` 可供整批校驗，在回收資料夾執行 `sha256sum -c SHA256SUMS`。

## 承接方式

1. 核對原 APK 跟 GitHub 既有 APK 的 SHA-256。保留兩個檔案。
2. 準備工具，執行 `original-android/verify-original.sh apk/MikanWeather-1.0-original.apk`。比對在獨立暫存目錄操作。
3. 從已驗證的原版建立改良工作樹，從遠端正式文件整理待驗收項目。當時的其他實驗及不同簽章的發行檔，皆有各自的來源與用途。
4. 歷史腳本含最初執行時工作區的絕對路徑。若要重現當時實驗，先複製到隔離的工作目錄並調整路徑與輸出名。發行應由改良分支的建置入口操作，使用外部保管的簽章金鑰。回收包僅含已簽署 APK 和公開簽章指紋。
5. 本次回收驗證見 `development/RECOVERY-CHECKS.md`。本目錄的歷史結果與後續正式版的真機測試及耗電驗收分開紀錄。
