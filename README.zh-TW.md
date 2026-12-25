# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**工時 · 時薪 · 週休津貼日曆** — 為店家與打工族打造的極簡薪資計算器（純 Java Android 應用程式，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 圖示">

PayCal 讓你在 **像 Naver 日曆一樣一目瞭然的月曆**上記錄班表，並依韓國 2026·2027 年最低工資、法定公休日、
《勞動基準法》的週休津貼（주휴수당）與加班/夜間/休假加班加成、3.3% 或四大保險扣除，計算出預估實領金額。

目前版本：**v0.0.1**（`versionCode 1`）· 套件 `dev.warage.paycal` · 授權 GPL-3.0-only

## 分頁與區塊

| 分頁 | 區塊 | 功能 |
| --- | --- | --- |
| **캘린더（日曆）** | 今天 · 本月摘要 · 月曆 · `WEEKS` · `QUICK ADD` | 週日～週六月曆格：**週日與公休日為紅色日期**、**週六為藍色**、**今天以實心圓標示**。格子內有公休日名稱（`삼일절`、`대체·삼일절`、`추석`…）與帶工作地點色條的班次標籤（`6h`）、當日預估（`6.5만`）。摘要卡顯示本月預估實領、總工時、週休津貼、出勤日。每週摘要。點日期開啟不透明明細對話框（修改/刪除班次、`+ 근무 추가`，今天則有 `지금 출근/퇴근`）。範本一鍵登錄與打卡計時器。 |
| **급여·통계（薪資·統計）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 依結算月與工作地點篩選的結算摘要（稅前、預估實領、扣除、天數/工時）、逐項明細（基本工資、週休津貼、加班、夜間、休假日加成、餐費、缺勤扣款、扣除）、各地點彙總、每週週休津貼表（是否滿 15 小時、全勤、金額）、CSV 薪資明細複製/儲存、JSON 備份複製/儲存/還原。 |
| **근무지·설정（工作地點·設定）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 文件照片附加 + 貼上文字自動填入（見下）、多地點管理（顏色·時薪·休息·5 人以上·週休津貼·課稅方式·結算起始日·餐費·缺勤扣款）、班次範本、打卡計時器、主題（深色/淺色/自動）、兩條 Liquid Glass 滑桿、5 種應用程式圖示、應用程式內更新。 |

## 文件掃描 · 自動填入（如實說明 v0.0.1 範圍）

- **v0.0.1 不含照片文字辨識（OCR）。** 可用 `사진 촬영`（相機）/ `사진 선택`（相簿）附加薪資單或勞動契約照片
  （僅保存在應用程式內、不外傳），應用程式內明確顯示「사진 인식(OCR)은 v0.0.2에서 연결됩니다」。裝置端 OCR / Vision 引擎預計於 v0.0.2 接入。
- **現在即可使用的自動填入**：將 iPhone 實況文字、Galaxy 文字擷取等方式複製的薪資單/契約文字貼到
  `[글자 붙여넣기로 자동 기입]`。純 Java 韓文解析器（`DocumentParser.java`）會辨識公司名稱、時薪、月薪、基本工資、
  週休津貼、加班/夜間/休假日津貼、餐費、國民年金/健康保險/長期療養/僱用保險、所得稅/地方所得稅/3.3%、扣除合計、
  實領金額、工作時間（可跨午夜）、工作日、休息時間、發薪日、結算起始日、是否 5 人以上，並填入**不透明的預覽·確認對話框**。
- 文件中沒有的數值**絕不猜測**。只有月薪時以 `月薪 ÷ 209 小時` 回推時薪，並標示此事實。必須由你檢視/修改後按 `[반영]` 才會儲存。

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

- **週休津貼**（依工作地點、依週一至週日的一週、與事業單位規模無關）：一週滿 15 小時且無缺勤 → `min(週工時, 40h) ÷ 40 × 8h × 時薪`。
  例：14 小時 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多個工作地點**分別**判定。
- **加成（僅常時 5 人以上事業單位）**：加班（日超 8 小時或週超 40 小時）×0.5、夜間（22:00–06:00）×0.5、休假日 8 小時內 ×0.5（1.5 倍）、超過 8 小時 ×1.0（2 倍）。未滿 5 人無加成。
- **扣除**：無 / 3.3% / 四大保險（2026 年本人費率）。各項先捨去韓元以下再捨去 10 韓元以下。餐費視為免稅，不列入扣除。
- **結算起始日 1–28**：1 為 1 日至月末；25 為每月 25 日至次月 24 日。

## 下載與安裝

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.1.apk` 與 `PayCal-0.0.1.apk.sha256`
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
sh tests/run-tests.sh      # 桌面 JVM 單元測試（488 項檢查）
```

簽章（僅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.1.apk paycal-unsigned.apk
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
  PayCalculator.java       週休津貼 · 加成 · 扣除 · 每週表（純 Java）
  CalendarGrid.java        月曆格（公休日、今天、班次標籤）
  Json.java / PayStore.java            JSON 備份/還原、儲存、CSV 薪資明細
  DocumentParser.java      韓文薪資單/契約文字解析器（純 Java）
  ScanProvider.java        相機拍攝用應用程式私人 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   應用程式內更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 種可選啟動圖示
res/                       values(-night) colors/styles、向量圖示、5 套 mipmap 圖示
tests/                     PayCalTest.java + run-tests.sh（488 項檢查）
tools/make_icons.py        產生 5 種圖示（PIL）
docs/SOURCES.md            官方來源、公休日表、競品基準
CHANGELOG.md               v0.0.1 變更紀錄
```

## v0.0.1 未驗證事項

- 實機（OPPO Pad Mini OPD2515 等）或模擬器的畫面渲染與觸控行為未在此建置環境驗證（無 KVM）。僅驗證 488 項 JVM 單元測試、建置與簽章。
- 窄螢幕手機上的日曆格密度（約 44dp 格寬放日期、公休日、班次標籤與薪資）與平板上的餘裕需實機確認。
- 照片 OCR 尚未實作（預計 v0.0.2）。相機拍攝、相簿選擇與文字貼上解析已實作。
- 2028 年以後的公休日與最低工資尚未公告，未納入（最低工資提示沿用 2027 年數值）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
