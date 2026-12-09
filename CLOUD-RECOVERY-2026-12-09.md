# 橘日氣象雲端資產回收紀錄｜2026-12-09

本輪可存取的雲端環境未掛載上一輪的專案工作樹。封存基礎為 GitHub 既有的 2026-12-08 工作區快照，副本於本輪收到停止 GitHub 下載的補充指示前取得。本次封存未執行建置、安裝、素材生成或原始碼修改。

## 已保存

| 原有分支 | 封存的分支端點 |
| --- | --- |
| main | f68aa84c1e188b424132dc74ac192de759e2ffed |
| fix/compact-transparent-widget | cf0b5a425e16d13396ad46c8fb3ffeec08555caf |
| backup/workspace-20261208 | 8df916fbde347790e4ed33fca62977b75d142a0e |

- 封存提交以 12 月 8 日的備份為父提交，包含全部 42 個原有可達提交。ZIP 內的 `history/MikanWeather.bundle` 保留上述三個原有分支和本輪封存分支。
- 專案目錄包含 Android 1.0 原始碼、歷史 Android 1.1 工作區、網頁版、開發規範、建置設定，以及已提交的歷史測試和建置中間檔。既有歷史溯源與限制見 `recovery/2026-12-08/README.md`。
- 已保存七張生成原圖、七組共 238 格走路動畫、四季及天氣場景和已入庫的節氣樣張。來源見 `recovery/2026-12-08/assets/PROVENANCE.md`。
- 五份 APK 路徑及一份 AAB 路徑均通過 ZIP CRC 檢查。舊版原 APK 以兩個路徑保留相同內容。發行及既有工作區備份校驗清單通過。根目錄的舊清單原有一項沿用 `MikanWeather_original.apk` 名稱，實際檔名為 `MikanWeather_original(3).apk`，雜湊已依實際路徑核對。
- 對 443 個歷史 Git blob 與可讀的巢狀 ZIP 類檔案檢查常見憑證格式和私鑰檔名，未發現匹配。封存僅採用 Git 已追蹤內容及本紀錄，未納入雲端設定、API 金鑰、私人憑證或簽章私鑰。

## 無法從本輪工作區存取

- 前次來源索引 `recovery/2026-12-08/development/source-locations.json` 列出的 335 個原始路徑在本輪環境均無可讀檔案，包含前次 `/workspace/android`、`/workspace/public` 和 `/tmp` 下的素材與建置目錄。已入庫的對應副本仍隨包保存。
- 上次快照後尚未提交的程式碼、設計文件、建置設定、素材原稿、其他動畫或天氣／節氣場景、素材生成的中間產物與 APK/AAB，均無法從本輪環境核對或回收。
- 未保存在現有三個分支可達歷史中的本機分支、stash、未提交變更及已失去參照的歷史，無法核對。GitHub Releases 和 Actions artifacts 查詢均未列出可用項目。
