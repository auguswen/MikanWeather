# 工作區 Android v1.0 回收證明

本資料夾保存首次交付的工作區 Android 版本。套件名為 `tw.mikan.weather`，versionCode 為 1，versionName 為 1.0。回收基準是本次開發會話原始寫檔命令、現存原始碼及 2026-12-08 的第一次建置輸出。GitHub 分支的身分需另以遠端歷史認定。

## 檔案的來源

- `Forecast.java`、`Store.java`、`WeatherJob.java`、`settings.gradle` 與仍在工作區的相同版本直接複製。
- `WeatherActivity.java` 與 `CatWidget.java` 依留存的原始 Java 寫檔內容及已知的 v1.1 編輯紀錄回復。每個程式的 Java class 都與 v1.0 當次的編譯輸出逐位元相同。
- 依原寫檔紀錄回復小工具 XML、Manifest、原 Gradle 版本、樣式及字串。沿用當時的原始資源檔。小工具選單預覽由當時的原始截圖 `weather-widget.png` 依原來的 WebP quality 91 轉換命令還原。
- 本次編寫的 `verify-original.sh` 可在暫存目錄獨立重建並驗證。歷史 APK、程式邏輯及素材均保留原樣；回收未使用 DEX 或 APK 反編譯。

## 證據

| 項目 | 驗證結果 |
| --- | --- |
| 工作區原版 APK 三份 | 原版保存複本、當時從下載端點取回的複本、當時建置留存 APK 的 SHA-256 均為 `3e114d8d9cbf24cb003c5039d7386cf58cae26e83feee748b709f3cd8ac98a1c` |
| Java class | 獨立建置得到 11 個 class 檔，包含 aapt2 的資源索引。各檔案清單及位元組與原編譯目錄完全相同 |
| DEX | 原檔及獨立編譯檔的 SHA-256 皆為 `efed28800b8a3ab3651a74ceeebaefa612b9af01be77d1aa289dd570305ea73c` |
| Manifest | 合併後的文字檔及封裝的二進位 XML 均與原版本一致 |
| APK 內容 | 20 個應用項目逐位元相同，包括 DEX、resources.arsc、Manifest、版面及全部打包素材。原版 APK 另外包含三個 META-INF 簽章項目及封裝簽章區 |
| 簽章及金鑰 | 唯讀驗證現存原版 APK 的簽章。重跑比對不需要簽章私鑰 |

可驗證的是程式行為對應的二進位內容、原來的資源及寫檔紀錄。對於最初建置未留下來源雜湊的檔案，二進位一致無法證明未參與編譯的每個空白與註解亦相同。本項驗證不含任何真機測試或 GitHub 遠端版本認證。

## 重跑

準備 JDK 21、Python 3、zip、Android SDK Platform 35 及 Build Tools 35.0.0。將 `ANDROID_SDK_ROOT` 設成已安裝的 SDK 路徑後，從本資料夾執行下列指令，最後一個參數請代入保存的原版 APK。若平台檔與工具分別保存，亦可設定 `MIKAN_ANDROID_JAR` 和 `MIKAN_BUILD_TOOLS`。

```sh
./verify-original.sh /path/to/MikanWeather-v1.0-original.apk
```

## 遠端 APK 身分補驗

上列建置比對完成後，另從 GitHub clone 讀取 `MikanWeather_original(3).apk`。它與上述 1.0 原始 APK 的 SHA-256 一致；可辨識其加入提交為 `0b2848340bb8971052a08354fbe69ab17a4c7b93`。回收包 README.md 保存分支及各版本對照。
