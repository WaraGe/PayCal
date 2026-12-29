<div align="center">

# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal 圖示">

在月曆記錄班次，依工作地點估算韓國的薪資、津貼、扣款和實領金額。

目前版本：**v0.4.4**（`versionCode 44`）· 套件名稱 `dev.warage.paycal` · 授權 GPL-3.0-only

**v0.4.4 新功能**：首頁（行事曆）分頁重做成**飽滿鮮活的主行事曆**。緊湊頁首（一行工作地點 + 新增·主題）下方是**本月預計實領金額條**（`2,619,527원 · 工作 18 天 · 加班 50h`，點擊前往薪資·統計），中央全寬簡潔行事曆為每一天加上淡淡的狀態點、簡短標籤（`16-22`·`年假`·`休息`·`請假`·`연+2`·`特勤`）與預計金額（tabular-nums），今天顯示圓環、選中日顯示反色圓與高亮。行事曆正下方是**所選日期摘要 + 一鍵記錄列**（`[正常]` `[加班 +]` `[休息]` `[詳情]`，48dp 高·8dp 間距），不必切換分頁即可記錄和編輯。**清晰水晶玻璃**懸浮分頁列（0% 模糊·高光邊框·頂部鏡片·1.07 倍·彈性·觸覺回饋）、5 大留白公式、2 個權限、不透明對話框、5 種圖示與既有功能（退休金·OCR·分批入帳·週薪/年度·備份·多語言）全部保留。

**v0.4.4 補充**：一鍵記錄後，分頁列上方會出現 5 秒的**[復原]**列，一鍵還原剛新增的班次、加班 2 小時或休息日（進行其他操作後關閉）。左右滑動或切換到上/下個月時保留原本查看的「日」（當月沒有該日則取月底），TalkBack 只在當天有班次時提示長按複製。reference-skills 深度稽核修正了帶引號的鍵＋不帶引號的值（`"password": hunter2`）未遮罩、更新·下載重新導向只限 GitHub HTTPS 主機（拒絕 http 降級）、底部分頁列點擊邊界·多指取消·放大膠囊裁切，以及 0 分鐘班次讓一鍵記錄預設樣板變成 24 小時的問題。

## 下載與安裝

<div align="left">

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.4.4.apk` 與 `PayCal-0.4.4.apk.sha256`
- 版本說明：[docs/releases/v0.4.4.md](docs/releases/v0.4.4.md)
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
sh tests/run-tests.sh      # 桌面 JVM 單元測試（2,763 項檢查）
```

</div>

簽章（僅 v3）：

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.4.4.apk paycal-unsigned.apk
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
