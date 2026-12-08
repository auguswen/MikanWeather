# 回收驗證與歷史測試邊界

| 驗證項目 | 執行證據或限制 |
| --- | --- |
| 版本身分 | 對工作區檔、已取回的副本、建置輸出與 GitHub 原 APK 計算 SHA-256。四者相同。 |
| v1.0 原始碼 | 以與歷史建置一致的 JDK / SDK 獨立編譯並比對，全部 11 個 class、DEX、20 個封裝 payload 一致。可重跑腳本置於 original-android。 |
| APK 結構 | 對 1.0 與工作區 1.1 實際執行 Android Build Tools 35.0.0 的 apksigner verify、zipalign -c 4、aapt2 dump badging；另檢查 Zip CRC 及 DEX 與各版獨立建置產物一致。兩者皆通過 v2/v3 簽章且具有相同公開簽章指紋。詳見 build-evidence/apk-verification.json。 |
| 原始素材 | 7 個 ImageGen 原始檔逐位元吻合暫存目錄保存的具名圖檔。保留轉換腳本與輸出 WebP；1.1 保存 7 組、每組 34 個場景內步態畫格。 |
| 網頁歷史結果 | verify_mikan.py 曾驗證手機版佈局、翻頁、點觸角色、選擇氣象來源、溫度單位、換季、地點與狀態保留；check_mikan_dates.py 曾驗證 320px、農曆年節及夜間降雨。現存截圖及測試程式隨包保存。 |
| Android 資料解析與輪值 | TestMikanData.java、TestMikanRotation.java 與兩家天氣提供者實際回應快照隨包保存。資料測試使用當時時刻做有效期篩選，日後重播可傳入快照的時刻以測得相同時間範圍。 |
| 先前模擬器紀錄 | 原工作區開發紀錄顯示早先曾因模擬器資料分區需求超出可用空間，未完成安裝與覆蓋測試。原版簽章與載入資料檢查無法取代 OEM 桌面與長時耗電實測。 |
| 真機、資源與官方場景標準 | 本回收過程未在實體手機執行，未量測電池耗能、CPU/GPU、24 節氣時間精度、Launcher 縮放及 OEM 暫停動畫行為。歷史測試工具與輸出屬開發留存資料，正式驗收另行執行。 |
