# 即夢 Agent 素材交接入口（2026-12-09）
配合 docs/UPGRADE_SPEC.md v2.3 第17–22節。先完成 Comfy Studio 1.1，再接手本專案。
## 已在 GitHub 的原圖
以下檔案已保存在本分支的 recovery/2026-12-08/assets/original/，不是待生成的空清單。原始校驗值見 recovery/2026-12-08/assets/originals.json；取得後核對 SHA-256、來源及授權。
- kitty.png
- mikancats-a.png
- mikancats-b.png
- landscape.png
- seasons.png
- weather-art.png
- weatherphotos.png
用途：角色、美術、季節、氣候參考；實際適用性及視覺品質待審查。不得直接把整張圖鑑當成單隻透明角色。
## 已有程式與工作流
- recovery/2026-12-08/assets/PROVENANCE.md：來源紀錄
- upgrade/assets/：既有資源及素材清單；含 cat-themes/README.md
- ci/art-jobs.json：既有生成設定
- ci/final-art-jobs.json、ci/install-final-art.py：正式場景生成及匯入契約。現行場景板為 1280×640 PNG，bg_四季索引_光影索引（4×5）及 bt_節氣索引_光影索引（24×5），共140張；契約存在不代表圖片已全部生成。
- docs/IMPROVEMENT-PHASE-3.md：歷史 2,889 張影格驗證紀錄；與最新分支資源及畫質另行比對。
- recovery/2026-12-08/development/visual-checks/：歷史視覺檢查圖。
## 即夢操作
先下載上述原圖、讀取原始清單和最新規範；收集同一專案所有現有合法素材並去重，優先保留合格者。使用者另行轉交的圖片包放入參考資源區，記錄原檔及雜湊；不得擅自覆蓋既有執行圖。利用現有圖片積分補齊美術基準及缺件，逐批回傳母圖與生成紀錄。積分耗盡立即提交 ASSET_HANDOFF.md 及 ASSET_REQUESTS.json，由 ChatGPT 接手缺件生成；即夢繼續程式開發。不得自行儲值。
本文件是已存放的素材索引和派工規則，不代表全部素材已視覺驗收，也不代表即夢已下載。
