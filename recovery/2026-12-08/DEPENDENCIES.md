# 回收版本的依賴與工具

| 用途 | 回收環境版本 | 來源或校驗 |
| --- | --- | --- |
| Android 編譯平台 | API 35，platform-35_r02.zip | 官方封包 SHA-256 為 `0988cacad01b38a18a47bac14a0695f246bc76c1b06c0eeb8eb0dc825ab0c8e0`。[Google 封包](https://dl.google.com/android/repository/platform-35_r02.zip) |
| Android Build Tools | 35.0.0，AAPT2、D8、zipalign、apksigner | 官方封包 SHA-256 為 `bd3a4966912eb8b30ed0d00b0cda6b6543b949d5ffe00bea54c04c81e1561d88`。[Google 封包](https://dl.google.com/android/repository/build-tools_r35_linux.zip) |
| Java | OpenJDK 21.0.13，javac source/target 8 | 原建置以 JDK 模組啟動 javac 和 jar，詳見 development/historical-tools。 |
| Android Gradle Plugin | 8.7.3 | app/build.gradle 指定版本。兩份歷史 APK 透過 Android SDK 命令列工具產生；當時的來源樹未包含 Gradle wrapper。 |
| 裝置端網路和 JSON | Android framework (java.net / org.json) | 應用未設定額外 Maven 執行期依賴。 |
| JVM 測試的 org.json | org.json:json:20240303 | [原始 Maven 套件](https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar)，原 JAR 保存於 dependencies/org.json。 |
| 圖像處理 | Pillow 13.0.0、numpy 2.3.5、scipy 1.17.0 | 重製七貓預覽和步態畫格需要；原始腳本保存在 development/historical-tools。 |
| 網頁測試 | Python Playwright 1.62.0、Chromium | 原腳本以 chromium 執行無頭瀏覽測試，測試目的與覆蓋範圍載於 README。 |
| 早期像素字體 | fusion-pixel-font 12px proportional TTF WOFF2，2026.11.10 | 歷史實驗素材完整 ZIP 及內含 OFL 授權保存於 dependencies/archived-prototype，成品沒有載入此字體。[發行紀錄](https://github.com/TakWolf/fusion-pixel-font/releases/tag/2026.11.10) |

SDK 與 JDK 由官方通路供應，安裝時依發行商授權取得。原始下載內容的校驗值供重建環境時比對。正式版的版本、簽章與效能標準以專案正式文件為準。
