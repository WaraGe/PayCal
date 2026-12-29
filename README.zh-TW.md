<div align="center">

# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal 圖示">

在月曆記錄班次，依工作地點估算韓國的薪資、津貼、扣款和實領金額。

目前版本：**v0.6.0**（`versionCode 60`）

**v0.6.0 新功能**：記住每個分區 `ⓘ` 說明的展開狀態（重新建立畫面、切換分頁後仍保持，並清理 `help.*` 允許清單）。點按最近下載紀錄中**失敗或已取消的列**會開啟詳情對話框，顯示時間、結果、檔案、清理後的完整原因（最多 200 字）與依分類的下一步，並提供**[重新下載]**捷徑。下載更新時在進度列下方顯示**單色橫向進度條**（已知總量時 0~100% 確定進度，未知時不確定，取消、完成或失敗時隱藏）。延遲的[取消下載]不再自動開啟安裝畫面，舊工作執行緒的 `finally` 也不會清除新下載的取消狀態。仍無新增權限（共 2 個），純色 `#FFFFFF`/`#000000` 背景與透明水晶玻璃底列維持不變。

**v0.6.0 補充**：交叉補丁 — 來自 SmoothOS v0.5.4 · PadCTS v1.3.14 · PadFont v1.3.12 的下載紀錄詳情對話框、橫向進度條與延遲取消處理。稽核修正 — 結果送達瞬間的延遲取消不再開啟安裝畫面（`CANCEL_TOO_LATE`），舊工作執行緒的 `finally` 不再清除取消旗標（`downloadWorker == Thread.currentThread()`）。

**v0.5.9 新功能**：分區標題旁的純字元 `?` 說明切換改為**線性圓形 `ⓘ` 資訊圖示**（24dp，48dp 觸控，展開時變成關閉 `×` 並強調顏色）。摺疊面板標題列**點按標題、空白、箭頭及其下方任意位置皆可展開／收合**，箭頭圖像不接受點按、焦點或 TalkBack。更新下載的**進度與重試編號放入不可變 `UpdateCenter` 快照**，畫面重建後仍繼續顯示；最近 **3 筆下載結果**（成功·取消·失敗 — 時間·檔案·原因）會儲存並在 UPDATE 卡片與診斷中以 `다운로드 기록 (최근 3건)` 顯示，可用 `[다운로드 기록 지우기]` 清除。修正 `Authorization: Bearer ghp_…` 被二次遮罩成 `Bearer ******` 的錯誤，統一為 `Bearer ***`。無新增權限（仍為 2 個）、純色 `#FFFFFF`/`#000000` 畫布與水晶玻璃標籤列維持不變。

**v0.5.9 補充**：交叉補丁 — 採用 SmoothOS v0.5.3 · PadCTS v1.3.14 · PadFont v1.3.11 的 `ⓘ` 圖示、摺疊面板整列點按、進度快照、下載紀錄與 `Bearer ***` 正規化。稽核修正 — 進度回呼持續送達被 adopt 的新畫面（`onDownloadProgress`），`DownloadHistory` 安全拒絕損壞或型別錯誤的記錄並對原因與檔案名做權杖遮罩。

**v0.5.8 新功能**：當檢查記錄有**2 筆以上失敗**時，每條失敗列下方會顯示該分類的**下一步**說明（`下一步: …` — 離線、HTTP 403、逾時沿用原有指引，其餘失敗顯示 `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`），失敗詳情對話框也會對所有失敗顯示下一步。按下**[取消下載]**後，在結果返回前會停止更新進度並保持 **취소하는 중…** 狀態，取消耗時（ms）會出現在結果提示與診斷中（`다운로드 취소: 124ms`）。若按下取消時下載與驗證已經完成，不再自動開啟安裝畫面，而是保留已下載的 APK。權杖遮罩現在從 1 個字元起遮蓋 `AUTH_HEADER` 的值（`X-Api-Key: ab` → `***`），記錄為空時也不會清除已記住的篩選。進度節流改用單調時鐘；無新增權限（仍為 2 個）、純色 `#FFFFFF`/`#000000` 畫布與水晶玻璃標籤列維持不變。

**v0.5.8 補充**：交叉補丁 — 採用 PadFont v1.3.10 · PadCTS v1.3.13 · SmoothOS v0.5.2 的 `AUTH_HEADER` 最小 1 字元遮罩、空記錄篩選保留與 `storeVerifiedApk`/`.part` 清理。稽核修正 — 延遲取消不再自動開啟安裝畫面，並強化取消中的 TalkBack 說明、進度凍結、重建還原與 `[清除記錄]` prefs 防護。

**v0.5.7 新功能**：下載重試等待時，進度列會顯示 **正在重試 1/2 — 連線中斷，正在重新下載…**，並可用 **[取消下載]** 按鈕中斷工作執行緒，立即喚醒 800 ms 的等待並只刪除 `.part` 檔案（先前驗證過的 APK 保留）。主畫面小工具會在 5 秒復原視窗結束後自行重繪，把「點按以復原」提示恢復為狀態提示，狀態列的觸控區域擴大到 48dp（無新增權限）。**[分享診斷]** 使用標題 `PayCal v0.5.7 진단` 與一行前言（所選篩選 · 最近成功率），沒有可分享的應用程式時提示 `공유 앱이 없어 복사했습니다`。歷史與診斷中的失敗原因經過**權杖遮罩**（`maskTokens` — GitHub 權杖、Authorization/Bearer、URL 憑證與敏感查詢參數 → `***`，冪等），逾時顯示為 **시간 초과 (16초 예산)**。進度容量也改用十進位 `MB`。數量徽標、最近成功率、**[重試]**、下一步提示、完整行事曆、小工具、一鍵記錄、未入帳確認、分筆入帳、每週預計、退職金、OCR、備份、玻璃設定、水晶玻璃標籤列、間距規則、2 個權限、不透明對話框、5 種圖示與純色畫布維持不變。

**v0.5.7 補充**：交叉補丁 — 採用 SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9 的分享模板、權杖遮罩與 16 秒預算標籤。稽核修正 — 剩餘預算不足時以 `download timeout` 結束，進度容量改為十進位 MB，小工具過期在時鐘倒退時不會清除仍有效的復原。

**v0.5.6 新功能**：更新 APK 的下載更穩定 — APK 先串流寫入 `cache/updates/PayCal-<版本>.apk.part`，**最多重試 3 次**（失敗後暫停 800 ms → 1,600 ms），**宣告的 Content-Length 超過 64 MB 時讀取前即拒絕**，**`short read` 會重試**，**儲存空間不足（ENOSPC）立即停止**，並設有**整個下載 3 分鐘的時間預算**。無論成功或失敗都不會留下 `.part`，只有大小、SHA-256 與 APK 結構全部通過後才改名為待安裝檔案。**[複製診斷]** 與 **[分享診斷]** 的內文新增**檢查摘要**（`全部 3 · 成功 2 · 失敗 1 · 最近 3 次中成功 2 次 (67%)`），檢查耗時（ms）改用單調時鐘測量，更改裝置時間也不會波動。**數量徽標**、**最近成功率**、**[重試]** 按鈕、下一步提示、完整行事曆、主畫面小工具、一鍵記錄、未入帳確認、分筆入帳、每週預計工資、退職金、OCR、備份、玻璃透明度設定、水晶玻璃標籤列、五項間距規則、2 個權限、不透明對話框、5 種圖示與純色 `#FFFFFF`/`#000000` 畫布維持不變。

**v0.5.6 補充**：交叉補丁 — `UpdateCheck.remainingMs`/`hopTimeout`/`expired` 安全處理時鐘減法溢位與 1 奈秒邊界，`openFollowingRedirects` 在所有非回傳路徑關閉通訊端，`downloadAttempt` 遇到未攔截的 `Error` 也會清理 `.part`。稽核修正 — 記錄的 `ms`/`at` 只讀取 JSON 整數，檢查耗時以單調時鐘（`nanoTime`）測量，待安裝 APK 的 prefs 寫入失敗不再回報成功，並新增 ENOSPC 提示文案。

## 下載與安裝

<div align="left">

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.6.0.apk` 與 `PayCal-0.6.0.apk.sha256`
- 版本說明：[docs/releases/v0.6.0.md](docs/releases/v0.6.0.md)
- 安裝前請驗證 SHA-256。簽章：僅 APK Signature Scheme v3（minSdk 28）。

</div>

## 快速入門

<div align="left">

1. 在設定中新增工作地點，填寫時薪、結算起始日、事業單位規模與扣款方式。
2. 選擇月曆日期，輸入上下班和休息時間。常用班次可存為範本。
3. 查看底薪、週休津貼及加班、夜班和假日加給。可與上月比較。金額為估算值，請與薪資單核對。

</div>

### 掃描薪資單或勞動契約

拍照或選取相片。裝置端 OCR 可離線辨識韓文和英文，儲存前請確認工作地點及金額。選用 Gemini OCR 時，只有在輸入自己的金鑰並確認傳送後，才會將相片傳給 Google。

## 權限與隱私

<div align="left">

- 僅宣告 **2 個權限**：`INTERNET`（更新檢查）與 `REQUEST_INSTALL_PACKAGES`（開啟更新安裝畫面）。
- 不要求儲存、定位、聯絡人、相機權限。照片僅透過系統選擇器（`ACTION_OPEN_DOCUMENT`）或應用程式私人暫存檔（`ScanProvider`，`cache/scans/capture.jpg`）處理，不會外傳（下方可選 Gemini API 模式除外）。
- 所有紀錄與設定只存在本機（`SharedPreferences`）；備份 JSON 僅透過你自己匯出的檔案/文字傳遞。
- **照片 OCR 與 Gemini API 金鑰（選用）**：裝置端 OCR 完全離線，不外傳照片。只有儲存本人的 Gemini API 金鑰並按下 `[使用 Gemini API 辨識]`（經確認視窗）時照片才會傳送到 Google Gemini API，並使用本人金鑰的用量與計費。金鑰只存在應用程式私有 `SharedPreferences`（`paycal_secret`），不寫入備份 JSON、應用資訊、更新、日誌或分享，應用程式程式碼/倉庫/APK 中沒有硬編碼金鑰。

</div>

<details>
<summary>計算規則</summary>

| 項目 | 數值 | 來源 |
| --- | --- | --- |
| 2026 年最低工資 | **10,320 韓元/小時** · 月換算 2,156,880 韓元（209 小時） | 僱用勞動部公告第 2025-47 號（2025-08-05） |
| 2027 年最低工資 | **10,700 韓元/小時** · 月換算 2,236,300 韓元（209 小時） | 僱用勞動部公告第 2026-60 號（2026-08-05） |
| 國民年金（本人） | 4.75%（合計 9.5%） | 國民年金公團 / 4insure.or.kr |
| 健康保險（本人） | 3.595%（合計 7.19%） | 國民健康保險公團 2026 年費率通知 |
| 長期療養保險 | 健康保險費的 13.14%（薪資的 0.9448%） | 國民健康保險公團 |
| 僱用保險（本人） | 0.9%（失業給付） | 國民年金公團 / 4insure.or.kr |
| 3.3% 扣除 | 所得稅 3% + 地方所得稅 0.3% | 所得稅法 / 地方稅法 |
| 公休日 | 2026 年 22 天（補假 4）· 2027 年 24 天（補假 7） | 《官公署公休日規定》總統令第 36290 號（2026-04-30 修訂，新增勞動節·制憲節）、2026-06-03 地方選舉日、曆書 |

<div align="left">

- 時薪低於該年度最低工資時，會在工作地點清單、結算摘要與班次編輯中提示（例：2027 年班次時薪 10,320 韓元 →
  「比 2027 年最低時薪 10,700 韓元低 380 韓元」）。
- 完整來源連結、公休日表與競品基準（한눈 계산기、알바몬、알바천국、Sigeup Note、WorkersNote 等）見 [docs/SOURCES.md](docs/SOURCES.md)。

</div>

## 計算規則

<div align="left">

- **週休津貼**（依工作地點、依週一至週日的一週、與事業單位規模無關）：一週滿 15 小時且無缺勤 → `min(週工時, 40h) ÷ 40 × 8h × 時薪`（四捨五入到韓元）。
  例：14 小時 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多個工作地點**分別**判定。
- **完整週規則**：即使結算起始日 25 日等讓結算期跨週，週休津貼與每週 40 小時加班也以**完整週一至週日**判定，且只計入**週日所屬的結算期（日曆月）一次**。期間外的工作日只用於判定，不計入基本工資（與Sigeup Note相同標準）。
- **加成（僅常時 5 人以上事業單位）**：加班（日超 8 小時或週超 40 小時）×0.5、夜間（22:00–06:00）×0.5、休假日 8 小時內 ×0.5（1.5 倍）、超過 8 小時 ×1.0（2 倍）。未滿 5 人無加成。休假日+夜間+超 8 小時分別累加，休假日工作不計入每週 40 小時加班。
- **扣除**：無 / 3.3% / 四大保險（2026 年本人費率）。各項先捨去韓元以下再捨去 10 韓元以下。餐費視為免稅，不列入扣除。
- **結算起始日 1–28**：1 為 1 日至月末；25 為每月 25 日至次月 24 日。跨 2026-12-25–2027-01-24 時會同時提示 2026 年 10,320 韓元與 2027 年 10,700 韓元最低工資。

</div>

</details>

<details>
<summary>建置與測試</summary>

需求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。無需 Gradle。

<div align="left">

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（3,357 項檢查）
```

</div>

簽章（僅 v3）：

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.6.0.apk paycal-unsigned.apk
```

</div>

發布用金鑰庫位於儲存庫外 `/workspace/paycal-keystore/`（切勿提交 `*.jks`、`keystore.env`）。

</details>

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。

[舊版說明](https://github.com/WaraGe/PayCal/blob/2098c16661cecb5aa1aa0608d969ce93923d22e4/README.zh-TW.md)

<details>
<summary>其他連結</summary>

[v0.3.4](docs/releases/v0.3.4.md) · [v0.3.3](docs/releases/v0.3.3.md) · [v0.3.2](docs/releases/v0.3.2.md) · [v0.3.1](docs/releases/v0.3.1.md) · [v0.3.0](docs/releases/v0.3.0.md) · [v0.2.9](docs/releases/v0.2.9.md) · [v0.2.8](docs/releases/v0.2.8.md) · [v0.2.7](docs/releases/v0.2.7.md) · [v0.2.6](docs/releases/v0.2.6.md) · [docs/BENCHMARK.md](docs/BENCHMARK.md) · [docs/OCR_DECISION.md](docs/OCR_DECISION.md)

</details>

</div>
