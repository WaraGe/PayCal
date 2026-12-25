# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**工時 · 時薪 · 週休津貼日曆** — 為店家與打工族打造的極簡薪資計算器（純 Java Android 應用程式，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 圖示">

PayCal 讓你在 **像 Naver 日曆一樣一目瞭然的月曆**上記錄班表，並依韓國 2026·2027 年最低工資、法定公休日、
《勞動基準法》的週休津貼（주휴수당）與加班/夜間/休假加班加成、3.3% 或四大保險扣除，計算出預估實領金額。

目前版本：**v0.0.4**（`versionCode 4`）· 套件 `dev.warage.paycal` · 授權 GPL-3.0-only

## 分頁與區塊

| 分頁 | 區塊 | 功能 |
| --- | --- | --- |
| **캘린더（日曆）** | 今天 · 本月摘要 · 月曆 · `WEEKS` · `QUICK ADD` | 週日～週六月曆格：**週日與公休日為紅色日期**、**週六為藍色**、**今天以實心圓標示**。格子內有公休日名稱（`삼일절`、`대체·삼일절`、`추석`…）與帶工作地點色條的班次標籤（`6h`）、當日預估（`6.5만`）。摘要卡顯示本月預估實領、總工時、週休津貼、出勤日、**較上月 ±韓元 徽章**、**下個發薪日 `D-N` / `지급일!` 徽章**。每週摘要（完整週一至週日）。點日期開啟不透明明細對話框（修改/刪除班次、`+ 근무 추가`、**複製上週同星期**，今天則有 `지금 출근/퇴근`）。範本一鍵登錄、**依星期批次重複登錄（週一至週五等，1·2·4·8 週）**、打卡計時器。 |
| **급여·통계（薪資·統計）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 依結算月與工作地點篩選的結算摘要（稅前、預估實領、扣除、天數/工時）、逐項明細（基本工資、週休津貼、加班、夜間、休假日加成、餐費、缺勤扣款、扣除）、各地點彙總、每週週休津貼表（是否滿 15 小時、全勤、金額）、CSV 薪資明細複製/儲存、JSON 備份複製/儲存/還原。 |
| **근무지·설정（工作地點·設定）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 照片附加 + 裝置內建文字擷取複製後的剪貼簿自動偵測·文字分享·解析器自動填入（見下）、多地點管理（顏色·時薪·休息·5 人以上·週休津貼·課稅方式·結算起始日·**發薪日**·餐費·缺勤扣款）、班次範本、打卡計時器、主題（深色/淺色/自動）、兩條 Liquid Glass 滑桿、5 種應用程式圖示、應用程式內更新。 |

## v0.0.4 新功能

- **JSON 備份還原前檢查**：覆寫目前資料前，`BackupValidator` 先檢查 BOM、schema（`paycal.v1`）、損壞的行（給出行·列）與過大的檔案（200 萬字元 / 4MB），並顯示詳細的拒絕原因。帶 UTF-8 BOM 的備份也能讀取；無法辨識的項目、錯誤日期、不存在的工作地點與超出範圍的數字（如時薪 1,000 萬韓元）會先警告再修正。
- **依工作地點篩選的統計摘要**：薪資·統計的結算摘要顯示**平均時薪**（依工時加權）、**週休津貼占比**（占稅前）、**相對最低工資**（依各年度工時加權）與**總工時**，結算文字匯出也加上 `[통계]` 列。全部檢視與工作地點篩選分別計算。
- **深度稽核修正**
  - 目標進度因實領×100 溢位顯示 `-100%`，以及目標合計溢位。
  - CSV 公式注入：以 `\r`/`\n` 開頭或前導空白後為 `=` 的儲存格也加 `'`；換行依 RFC 4180 保留在引號內。
  - 帶 UTF-8 BOM 的 JSON 備份還原失敗（解析器停在 BOM）已修正；JSON 語法錯誤給出第幾行第幾列。
  - 200 HTML 更新回退因 HTML 引號失敗已修正；快取更新 APK 的 SHA-256 不一致時刪除損壞檔案。
  - 休息時間等於或超過總工時時誤報「符合標準」（改為警告）；開始=結束的班次被算成 24 小時（改為 0 分）。
  - 文件解析器把 `근무지 주소` 誤當名稱 `주소`、`(근무지) ○○편의점` 處理不當，以及超長文件上限（前 100,000 字並提示）。
  - WCAG 非文字對比度 3:1：深色選擇標籤邊框（2.90→3.40）、淺色/深色滑桿軌道（2.42/2.69→3.53/3.51）、淺色週日紅（`#C62828`，surface_high 4.88）。
- **JVM 檢查 1,009 項**（v0.0.3 823 項 + v0.0.4 186 項）。

## 文件掃描 · 自動填入（如實說明 v0.0.2 範圍）

- **v0.0.2 仍沒有在應用程式內直接讀取照片文字的 OCR 引擎。** 我們評估了 ML Kit 韓文套件（傳遞相依 98 個、AndroidX/Play Services/Firebase，無 Play Services 的裝置受限）與 Tesseract4Android（AAR 12.8 MB + 韓文模型 1.7 MB fast / 12.5 MB best，實機準確度未驗證），為維持純 `javac/d8` 建置、最小權限與離線運作而未採用（[docs/OCR_DECISION.md](docs/OCR_DECISION.md)）。
- **照片照常附加**：以 `사진 촬영` / `사진 선택` 將薪資單或勞動契約照片只保存在應用程式內（不外傳）。應用程式內的 **[사진에서 글자 복사하는 방법]** 說明用裝置內建文字擷取（Galaxy 文字擷取、OPPO/ColorOS 智慧文字、Google 鏡頭、iPhone 實況文字）複製的 4 個步驟。
- **剪貼簿自動偵測**：用裝置文字擷取複製後回到 PayCal，應用程式會讀取剪貼簿；若解析器讀出 2 個以上不同項目，就顯示摘要橫幅與 `[복사한 글자로 자동 기입]`。問候語或僅一個項目不會提示。從其他應用程式**分享**文字並選擇 PayCal（`ACTION_SEND text/plain`）會直接開啟貼上視窗——不增加權限。
- **韓文解析器強化**（`DocumentParser.java`）：公司名稱、時薪、月薪、基本工資、週休津貼、加班/夜間/休假日津貼、餐費、國民年金/健康保險/長期療養/僱用保險、所得稅/地方所得稅/3.3%、扣除合計、實領金額、工作時間（跨午夜）、工作日、休息時間、發薪日、結算起始日、是否 5 人以上。v0.0.2 支援 OCR 誤認（`O/o→0`、`I/l/|→1`）、逗號空格（`10, 320`）、缺少 `원`、定位字元與換行、2027 年契約措辭，避免把 `2027년 최저시급 10,700원` 說明當成實際時薪，並解析 `정산 기간: 매월 25일~...` 與單行的 `근무요일: 월~금 09:00~15:00`。
- 文件中沒有的數值**絕不猜測**。只有月薪時以 `月薪 ÷ 209 小時` 回推並標示此事實。必須在**不透明的預覽·確認對話框**檢視/修改後按 `[반영]` 才會儲存；並提示薪資單餐費可能是月合計。

## 已核實的法定數值（官方來源）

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

- 時薪低於該年度最低工資時，會在工作地點清單、結算摘要與班次編輯中提示（例：2027 年班次時薪 10,320 韓元 →
  「比 2027 年最低時薪 10,700 韓元低 380 韓元」）。
- 完整來源連結、公休日表與競品基準（한눈 계산기、알바몬、알바천국、시급노트、WorkersNote 等）見 [docs/SOURCES.md](docs/SOURCES.md)。

## 計算規則

- **週休津貼**（依工作地點、依週一至週日的一週、與事業單位規模無關）：一週滿 15 小時且無缺勤 → `min(週工時, 40h) ÷ 40 × 8h × 時薪`（四捨五入到韓元）。
  例：14 小時 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多個工作地點**分別**判定。
- **完整週規則**：即使結算起始日 25 日等讓結算期跨週，週休津貼與每週 40 小時加班也以**完整週一至週日**判定，且只計入**週日所屬的結算期（日曆月）一次**。期間外的工作日只用於判定，不計入基本工資（與시급노트相同標準）。
- **加成（僅常時 5 人以上事業單位）**：加班（日超 8 小時或週超 40 小時）×0.5、夜間（22:00–06:00）×0.5、休假日 8 小時內 ×0.5（1.5 倍）、超過 8 小時 ×1.0（2 倍）。未滿 5 人無加成。休假日+夜間+超 8 小時分別累加，休假日工作不計入每週 40 小時加班。
- **扣除**：無 / 3.3% / 四大保險（2026 年本人費率）。各項先捨去韓元以下再捨去 10 韓元以下。餐費視為免稅，不列入扣除。
- **結算起始日 1–28**：1 為 1 日至月末；25 為每月 25 日至次月 24 日。跨 2026-12-25–2027-01-24 時會同時提示 2026 年 10,320 韓元與 2027 年 10,700 韓元最低工資。

## 下載與安裝

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.4.apk` 與 `PayCal-0.0.4.apk.sha256`
- 安裝前請驗證 SHA-256。簽章：僅 APK Signature Scheme v3（minSdk 28）。
- 應用程式內 `[근무지 · 설정] → 앱 업데이트` 會檢查 GitHub `WaraGe/PayCal`，驗證 SHA-256 後才開啟安裝畫面。

## 權限與隱私

- 僅宣告 **2 個權限**：`INTERNET`（更新檢查）與 `REQUEST_INSTALL_PACKAGES`（開啟更新安裝畫面）。
- 不要求儲存、定位、聯絡人、相機權限。照片僅透過系統選擇器（`ACTION_OPEN_DOCUMENT`）或應用程式私人暫存檔（`ScanProvider`，`cache/scans/capture.jpg`）處理，不會外傳。
- 所有紀錄與設定只存在本機（`SharedPreferences`）；備份 JSON 僅透過你自己匯出的檔案/文字傳遞。

## 建置與測試

需求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。無需 Gradle。

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（1009 項檢查）
```

簽章（僅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.4.apk paycal-unsigned.apk
```

發布用金鑰庫位於儲存庫外 `/workspace/paycal-keystore/`（切勿提交 `*.jks`、`keystore.env`）。

## 設計規則

- **僅純中性單色背景**：淺色 `#F5F6F8`，深色 `#0E1014`。無漸層、無光球、無著色底。工作地點色標與公休日紅/週六藍只出現在日曆格與徽章內。
- **Liquid Glass 框架**：底部 Dock `dock_glass_pct` 與卡片 `card_glass_pct` 兩條獨立滑桿（0% 不透明 → 100% 完全透明），外陰影裁切於玻璃路徑之外。
- **所有對話框一律不透明**（`GlassOpacity.DIALOG_PERCENT = 0`），與兩條滑桿無關。

## 專案結構

```
AndroidManifest.xml        package dev.warage.paycal · 5 個 <activity-alias> 啟動圖示
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/paycal/
  MainActivity.java        3 分頁 Liquid Glass 介面（日曆 · 薪資/統計 · 工作地點/設定）
  PayRules.java            2026·2027 最低工資、保險/3.3% 費率、常數（純 Java）
  Holiday.java             2026·2027 韓國公休日表（純 Java）
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   模型
  PayCycle.java            結算起始日 1–28、週一至週日週區間
  PayCalculator.java       週休津貼 · 加成 · 扣除 · 每週表（純 Java，完整週規則）
  PaydayCountdown.java / MonthComparison.java   發薪日 D-day·較上月徽章（純 Java）
  GoalProgress.java        月目標實領額進度條（純 Java，v0.0.3）
  BreakRule.java           勞動基準法第54條休息時間自動建議（純 Java，v0.0.3）
  BackupValidator.java     JSON 備份還原前檢查（詳細拒絕原因·警告）（純 Java，v0.0.4）
  PayStats.java            依工作地點篩選的統計摘要（平均時薪·週休占比·最低工資對比）（純 Java，v0.0.4）
  ShiftPlanner.java        複製上週同星期·依星期重複登錄（純 Java）
  ScanIntake.java          剪貼簿文件偵測·摘要（純 Java）
  CalendarGrid.java        月曆格（公休日、今天、班次標籤）
  Json.java / PayStore.java            JSON 備份/還原、儲存、CSV 薪資明細
  DocumentParser.java      韓文薪資單/契約文字解析器（純 Java）
  ScanProvider.java        相機拍攝用應用程式私人 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   應用程式內更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 種可選啟動圖示
res/                       values(-night) colors/styles、向量圖示、5 套 mipmap 圖示
tests/                     PayCalTest.java + run-tests.sh（1009 項檢查）
tools/make_icons.py        產生 5 種圖示（PIL）
docs/SOURCES.md            官方來源、公休日表、競品基準
docs/OCR_DECISION.md       OCR 評估結果與裝置文字擷取連動
docs/releases/v0.0.4.md    v0.0.4 版本說明
CHANGELOG.md               v0.0.4 變更紀錄
```

## v0.0.4 未驗證事項

- v0.0.4 的備份預檢提示（貼上·檔案）、工作地點篩選統計摘要、損壞 APK 刪除、200 HTML 更新回退僅透過 JVM 測試、本機 HTTP 伺服器與原始碼連接驗證，未在實機畫面執行驗證。
- 實機（OPPO Pad Mini OPD2515 等）或模擬器的畫面渲染與觸控行為未在此建置環境驗證（無 KVM）。僅驗證 1009 項 JVM 單元測試、建置與簽章。
- 360dp 日曆壓縮規則以數值（格 45.7dp、標籤文字餘裕 36.7dp）與原始碼檢查，但實際字型渲染與觸控區域需實機確認。較長公休日名稱在格內省略，完整名稱顯示於明細對話框。
- 剪貼簿自動偵測、文字分享 Intent（`ACTION_SEND`）與裝置內建文字擷取應用程式的組合未在實機執行驗證。
- v0.0.3 的目標進度條、休息助手即時更新、分享面板（`ACTION_SEND`）、檔案儲存視窗期間畫面重建的狀態保留僅以 JVM 計算與原始碼連結驗證，未在實機畫面執行驗證。
- 有意不包含應用程式內直接讀取照片的 OCR（採用裝置內建文字擷取複製·分享方式）。
- 2028 年以後的公休日與最低工資尚未公告，未納入（最低工資提示沿用 2027 年數值）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
