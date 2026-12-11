# 橘日氣象本機接續紀錄｜2026-12-11

工作根目錄為 C:/Users/chaoli/Documents/MikanWeather。使用 improvement/muse-2.5d-20261211，從 2.3.1-gps-test 本機提交 2d7042d 接續。原始碼快照與前版成品在 build/，備份分支為 backup/local-v2.3-20261211。

## 已完成與證據

- 永久工作副本、原版備份、現有前景 GPS 選城、24 小時時間及日期星期分列。時鐘使用台北時區及原生 TextClock。
- 2.3.2-clock-test（versionCode 5）編譯成功。JVM 38/38，涵蓋既有邏輯。時間顯示、跨日及版面仍待在桌面宿主驗證。
- build/MikanWeather-clock-test.apk 通過對齊與 APK v2/v3 驗證。AAB 通過 bundletool 與 jarsigner 完整性檢查，使用既有本機自簽憑證。SHA256SUMS-clock-test 已重新比對。
- 本機 SDK 位於 D:/AI/MikanWeather/.tools/android，使用 JDK 17。既有 APK 指令為 powershell -NoProfile -ExecutionPolicy RemoteSigned -File tools/build-apk.ps1 -AndroidDir <本機工作根>/android -Out <APK路徑> -VersionName <版本> -VersionCode <整數> -Sign。以相同 AndroidDir 執行 tools/run-logic-test.ps1。
- AAB 使用 build/bundletool.jar（1.18.3），先以 aapt2 將 APK 轉為 proto，再用 origin/improvement/art-scene-20261209 的 ci/make-bundle-module.py 轉成 base module，依序 build-bundle、jarsigner、validate。沿用本機金鑰並保管於專案外。

## 缺件與下一階段

1. 指定的 C:/Users/chaoli/Downloads/MikanWeather_Local_Handoff_20261211.zip 尚未出現。取得實檔及預期 SHA-256 後，先比對外部校驗值，檢查 ZIP 項目路徑，再解到獨立目錄並驗證包內清單。保留原 ZIP。
2. 優先盤點 V5 的七貓、透明度、尺寸、影格和場景，依交接規範匯入。V4／V2 僅在 V5 缺件時按規範比對。禁止 3D 建模。執行本次要求期間勿登入 ChatGPT 保存庫。
3. 依既有場景結構補足互動、透明邊框、玻璃雨滴、雪花景深、方向性日光、翻頁及定位點預報。每完成一項功能即測試、提交並同步獨立分支。
4. 恢復 ADB 或接入支援的實機，驗證跨日、七日輪替、定位權限、桌面宿主及耗電。正式整合後再重建 APK/AAB 並核對簽章及 SHA-256。

每週 Codex 餘額無可查詢數據。使用者開工時提供約 24%。
