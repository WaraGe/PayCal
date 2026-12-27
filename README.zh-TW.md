# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**工時 · 時薪 · 週休津貼日曆** — 為店家與打工族打造的極簡薪資計算器（純 Java Android 應用程式，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 圖示">

PayCal 讓你在 **像 Naver 日曆一樣一目瞭然的月曆**上記錄班表，並依韓國 2026·2027 年最低工資、法定公休日、
《勞動基準法》的週休津貼（주휴수당）與加班/夜間/休假加班加成、3.3% 或四大保險扣除，計算出預估實領金額。

目前版本：**v0.3.7**（`versionCode 37`）· 套件 `dev.warage.paycal` · 授權 GPL-3.0-only

## 分頁與區塊

| 分頁 | 區塊 | 功能 |
| --- | --- | --- |
| **캘린더（日曆）** | 超薄頂列（`< 2026년 12월 >` · `오늘` · `+`） · 一行摘要 · 全螢幕月曆 | 像 Naver 日曆一樣**一頁只放月曆**。**週日與公休日為紅色**、**週六為藍色**、**今天以實心圓標示**、**點選日期帶外框**。格內有公休日名稱、帶工作地點色條的班次標籤（`6h`）與當日預估（`6.5만`）。月曆上方只有一行：本月預估實領·工時·發薪日 D-day。**點日期 → 不透明日期詳情**（各班次 `[수정]`·`[삭제]`、`+ 근무 추가`、範本一鍵加入、星期重複登記、複製上週、今天則上班/下班）。**長按日期 → 快速複製到其他日期**。不捲動即可填滿螢幕高度，平板橫向置中 720dp。 |
| **급여·통계（薪資·統計）** | `SUMMARY` · `SEARCH` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` | 依結算月與工作地點篩選的結算摘要（稅前·預估實領·扣除·發薪日 D-day·目標進度條·統計摘要）、最近6個月比較與年度累計、工時紀錄搜尋（`[수정]` 直接修改）、逐項明細、各地點彙總、每週週休津貼表與週休漏損檢查。 |
| **스캔（掃描）** | `SCAN` | 拍攝或選擇薪資單·勞動契約照片，**EXIF 旋轉校正**後裝置端 OCR（Tesseract 韓文+英文）·可選 Gemini API，在結果視窗用時間選擇器修正工時並儲存範本，剪貼簿·分享文字自動填入。 |
| **설정（設定）** | `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `EXPORT · BACKUP` · `OCR` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` · `ABOUT` | 工作地點管理·範本·出退勤計時·CSV/文字/JSON 匯出與備份/還原·本人 Gemini API 金鑰（OCR 卡）·主題·Liquid Glass·5 種應用圖示·更新·應用資訊。 |

## v0.3.7 新功能

- **與上月比較增減一行摘要 (`MonthCompare`)**：在薪資·統計 `結算摘要` 卡片的「較上月」徽章下方顯示 `지난달 대비 +124,500원 (+6.4%) · 연장 +2시간 · 특근 +1시간 · 근무 +1일`（實收、延長、特勤、出勤天數）。沒有上月紀錄時顯示 `지난달 기록 없음`，全部為 0 時顯示 `지난달과 같음`（360dp 自動換行）。
- **詢問草稿可選按日依據 (`DepositInquiry`)**：入帳差額詢問卡片新增精簡開關 `[날짜 근거 포함]`（預設關閉）。開啟後，將延長·夜間·特勤·公休日的日期依日期最多 5 筆（`12/19 연장 1시간 30분, 12/25 공휴일 특근 7시간`）以 `날짜별 근거: …` 行加進詢問文句。
- **時薪·日薪·週薪·月薪換算 (`PayRate`)** — 自主基準發掘：`EXTRAS` 年薪·退職金卡片新增 `시급·일급·주급·월급 환산` 輸入欄，一行顯示含週休時薪（時薪 × 1.2）、日薪（8 小時）、週薪（40 小時 + 週休 8 小時）、月換算（209 小時），輸入月薪時同時換算標準時薪（月薪 ÷ 209 小時）。
- **安全·解析交叉稽核**：`GeminiOcr.redact` 將引號內密鑰值中轉義的引號（`"password":"abc\"def"`）視為值的一部分，修復其後內容外洩（轉義 JSON 使用另設模式）。`YearSummary.availableYears` 依班次所屬結算月的年份計算範圍，修復「上月 16 日~本月 15 日」預設與自訂起始日下 12 月班次落入下一年度年度檢視的問題。`PayCalculator.DaySummary` 的當日延長·夜間時間在時薪制中也開始累計（按日詢問依據的基礎）。
- **驗證**：JVM 單元測試 __TESTS__ 通過。版本說明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md) · APK `PayCal-0.3.7.apk` / `PayCal-0.3.7.apk.sha256`
- **未在實機驗證**：與上月比較一行換行、`[날짜 근거 포함]` 開關與詢問預覽·複製·分享、時薪換算輸入與輸出未在本建置環境（無 KVM）中執行驗證。

## v0.3.6 新功能

- **年度薪資·稅金累計報告（`YearSummary`）**：薪資·統計的 `PERIOD TOTALS` 卡片新增 **[最近 6 個月 | 年度] 切換**。選擇年度後用 `‹ 2026年 ›` 箭頭切換，彙總所選年份 1~12 月結算月：總工時、加班/夜班/特勤/公休時間、稅前合計、**稅金/四大保險/追加扣除**、實領合計、月均實領、**實際入帳紀錄合計**。摺疊的「查看年度明細（扣除項目·每月明細）」列出 12 個月，「複製年度摘要文字」「複製年度摘要 CSV」可複製保存。
- **依工作地點結算期間合計（`SplitPeriodTotals`）** — 自主基準發掘：各工作地點結算起始日·預設不同時（如咖啡店每月 1 日~月末、便利商店上月 16 日~當月 15 日），用各工作地點自己的期間分別計算後彙總本月結算，可摺疊查看；期間全部相同時與結算摘要 1 元不差。
- **交叉安全·解析器稽核**：`GeminiOcr.redact` 現在也會遮蓋底線·連字號前綴的秘密鍵（`my_password=`、`self_token=`、`x-session-id:`、`access-token=`），分隔空白不再跨越換行吞掉下一行（`token\n= 值` 保持不變）；`AppUpdater.parseReleaseJson` 拒絕正規化後為空版本的標籤（`"v"`、`"V"`）。
- **v0.3.5 程式碼修正**：缺勤扣除的薪資上限改為按工作地點分別套用（無薪資的工作地點不會借用其他地點的薪資，`薪資合計 − 缺勤扣除 = 稅前合計` 始終精確），並修正 `PeriodTotals`·`RecentMonths` 在 1900 年邊界把 1900 年 12 月也重複計出的問題。
- **驗證**：JVM 單元測試 2,576/2,576 通過。版本說明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md) · APK `PayCal-0.3.6.apk` / `PayCal-0.3.6.apk.sha256`
- **未在真機驗證**：[最近 6 個月 | 年度] 切換按鈕·年份箭頭點擊、年度卡片與摺疊明細的 360dp 換行、年度摘要文字/CSV 複製未在此建置環境（無 KVM）中執行驗證。

## v0.3.5 新功能

- **入帳差額確認禮貌詢問草稿（`DepositInquiry`）**：在「預計薪資單」的實際入帳金額比較中，僅在有差額時（差額為 0 或未輸入時隱藏）顯示詢問草稿預覽與精簡按鈕「複製詢問」「分享詢問」，並附記錄中的加班·夜班·特勤·公休日時間摘要與感謝語。
- **最近 6 個月總計·依工作地點累計摘要（`PeriodTotals`）**：薪資·統計新增 `PERIOD TOTALS` 區塊，顯示總工時、加班/夜班/特勤/公休時間、稅前/實領合計與月均實領；可摺疊的「依工作地點查看累計」把各工作地點合計與「共同」追加給付/扣除分開，逐項相加與總計一致。
- **各扣除方式實領比較（`TaxCompare`）** — 自主基準發掘：薪資單卡片內的摺疊比較，並列顯示相同應稅金額在 3.3% 扣除、四大保險、無扣除下的實領金額。
- **交叉安全·解析器稽核**：`AppUpdater.parseReleaseJson` 拒絕非字串 `tag_name`/資源欄位、非布林 `prerelease`/`draft`（`"true"`·`1`）與 `1e999` 等 Infinity 數字；`Json`、`PayStore`、`BackupValidator`、`AppUpdater` 均以回歸測試固定拒絕錯誤逗號語法（`{"a":1 "b":2}`、`{"a":1,}`、`{,}`）。
- **v0.3.4 程式碼修正**：修正 `NetTarget` 因 10 元截斷階梯漏掉最小稅前金額及上限提示寫成 10 億的問題，以及僅有缺勤無薪資時薪資單缺勤扣除合計不一致的問題。
- **驗證**：JVM 單元測試 2,548/2,548 通過。版本說明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md) · APK `PayCal-0.3.5.apk` / `PayCal-0.3.5.apk.sha256`
- **未在真機驗證**：詢問草稿複製·分享與分享面板、累計摘要與依工作地點摺疊的 360dp 換行、扣除方式比較摺疊、依薪資上限截斷的缺勤扣除列在螢幕/PNG 上的渲染未在此建置環境（無 KVM）中執行驗證。

## v0.3.4 新功能

- **即將到來的公共假期預覽 · 固定休息日/年假餘額一行摘要 (`HolidayPreview`)**: 日曆分頁上方新增緊湊卡片，顯示 `고정 휴무 6일 중 4일 사용 (잔여 2일) · 연차 14일 남음 (연 15일)`（固定休息日已用/剩餘、年假剩餘）與 `다가오는 공휴일 · 1/1 신정 · D-5, 2/6 설날 · D-41`（今天起 60 天內最多 3 個公共假期，當天顯示 `오늘`）。跨年、閏年計算準確，360dp 自動換行不截斷。
- **四大輸出物交叉一致（Golden）**: 以同一複雜月份（月薪 190 萬·16:00~22:00·每月 6 次固定休息 + 12/25 公共假期特勤/加班/夜間/半天假 + 追加支付/扣款 + 餐補 + 上月 16 日結算預設 + 封存工作地 + 實際入帳金額）用測試鎖定畫面薪資單文字（`Payslip.text`）、PNG 薪資單（`PayslipImage`）、月度班表文字（`ScheduleShare`）、CSV（`PayStore.exportCsv`）與入帳紀錄（`DepositHistory`）精確到 1 韓元、1 分鐘一致。
- **修正不一致 — 缺勤扣款薪資單**: 計算結果已把缺勤扣款計入稅前合計，但薪資單把它列在扣除區卻未計入扣除合計（收入合計 ≠ 稅前合計，扣除合計 ≠ 扣除小計）→ 三個薪資單檢視都改為稅前合計前的負數收入列，所有合計精確到 1 韓元。
- **目標實領金額反推 (`NetTarget`)** — 自主基準發掘: 在年薪·退職金卡片輸入想要的實領金額，即可算出所需稅前金額、扣除額與標準時薪（209 小時）— `目標實領 2,500,000 → 稅前 2,747,530 · 扣除 247,530（四大保險，反映非課稅餐補 200,000）`。
- **交叉安全·解析稽核**: `AppUpdater.parseReleaseJson` 拒絕根值後帶垃圾字元的回應（`{…} x`、`{…}{…}`、`{…}<html>`）；確認 SemVer 預發布數字比較（`beta.2 < beta.10`）；`GeminiOcr.redact` 也會遮蔽 `access_token=`、`client_secret=`、`Authorization: Bearer …` 等前綴式密鑰的值。
- **v0.3.3 程式碼錯誤修正**: 月薪制特勤不再被 `ShiftSearch.isOvertime` 計為加班；備註換行不再撕裂 `ScheduleShare` 的班表列或繞過 200 列上限；班表預覽截斷不再把表情符號切成兩半。
- **驗證**：JVM 單元測試 2,508/2,508 全部通過。版本說明：[docs/releases/v0.3.4.md](docs/releases/v0.3.4.md)
- **未在實機驗證**：日曆分頁的假期預覽與固定休息日/年假摘要卡片的 360dp 換行與觸控、目標實領金額反推輸入、修正後的缺勤扣款列的畫面/PNG 渲染，未在此建置環境（無 KVM）執行驗證。

## v0.3.3 新功能

- **上班中即時工資（`LivePay`）**：按下「現在上班」後，日曆上方顯示一行徽章 `工作中 · 2小時15分 · 預計約24,500韓元`。時薪制以（經過時間 − 休息）× 時薪計算；月薪制只單獨顯示基本上下班時間之外的加班津貼（1.5 倍 + 夜間 0.5 倍）。跨午夜、休息時間、24 小時上限與 Long 溢位安全皆由測試固定；只在應用可見時每 30 秒更新，並在 `onPause` 停止（不新增權限、無背景服務）。
- **工作紀錄快速篩選晶片（`ShiftSearch`）**：薪資·統計頁的搜尋卡片新增 `全部 / 加班 / 特勤 / 夜間 / 休息·休假 / 備註` 晶片（360dp 可橫向捲動）。不輸入關鍵字也能篩選該期間紀錄，並以一行顯示 `全部 9件 · 32小時 · 稅前預估 206,400韓元 · 5天 · 缺勤 1件 · 休息·休假 2件` 的合計。`休息·休假` 同時包含休假·缺勤班次與休息·休假紀錄，可直接點 [修改]。
- **月工作排班文字分享（`ScheduleShare`）** — 自主標竿改進（參考 Shiftee 等考勤應用的排班表下載）：薪資·統計頁新增卡片，可把結算期間的上班、休息、休假複製或分享為 `[PayCal 排班表] ...` 純文字，包含日期、星期、時間、工作地、工時、加班/夜間/特勤/公休日標註、備註與合計。
- **交叉安全與解析審計**：`AppUpdater.compareNumeric` 以位數比較超出 `int` 範圍的版本號（全形與阿拉伯數字視為 0）；`Json` 與 `AppUpdater` 的 JSON 解析器嚴格執行 RFC 8259 數字語法，拒絕 `01`、`-01`、`1.`、`.5`、`1e`、`+1`；`GeminiOcr.redact` 遮蓋帶引號的機密鍵值（`"password":"…"`、`"token":"…"`、`"cookie":"…"`、`"session_id":"…"`）與 OpenPGP 私鑰區塊；`SettingsGroups.updateSubtitle` 不再把較舊的快取版本提示為新版本。
- **v0.3.2 程式修正**：`PatternFill` 覆寫不再刪除年假·缺勤紀錄的班次並拒絕超出一日的結束時間（25:00）；`ScheduleCheck` 不再報告期間之後 lookahead 兩個班次的重疊，並能發現跨期間的過短休息；`WeeklyLimit` 修正 1970 年以前日期歸屬與 52 小時文案空格；`archived` 只把布林值·1 視為封存；打卡計時晶片不再顯示已封存工作地。
- **驗證**：JVM 單元測試 2,465/2,465 全部通過。發布說明：[docs/releases/v0.3.3.md](docs/releases/v0.3.3.md)
- **未在實機驗證**：日曆即時工資徽章與 30 秒更新、快速篩選晶片橫向捲動與休息·休假紀錄修改、排班文字複製與分享，在本建置環境（無 KVM）中未做實機執行驗證。

## v0.3.2 新功能

- **每週 40 / 52 小時進度列 (`WeeklyLimit`)**：在「薪資·統計」新增 `本週工作時間 · 52 小時進度` 卡片。以 52 小時為 100% 的單色進度列（40 小時處 77% 分成兩段）和 `40시간` | `52시간` 刻度顯示本週（週一至週日）累計工時；超過 40 小時顯示 `연장 주의`，48 小時起 `52시간 근접`，52 小時以上 `52시간 초과` 徽章。跨午夜的班次按日期拆分，只計入落在本週的分鐘數，週界、跨年、閏年都準確；缺勤·休假·已刪除工作地不計，已封存工作地仍計入。
- **封存已離職工作地 (`Workplace.archived`)**：在「設定 → 工作地管理」新增 `[보관]`/`[복구]` 按鈕。過去的班次、薪資單、入帳紀錄與薪資計算完整保留，只在新增班次的工作地選項、新休假/休息紀錄、批次填入與立即上班中隱藏。備份、內容指紋 (`backupSignature`)、`BackupValidator` 與 CSV/JSON 往返維持一致（預設值時不寫 `archived` 鍵）。
- **薪資結算週期預設 (`PayPeriod`)**：`매월 1일~말일`（每月 1 日至月底）/ `전월 16일~당월 15일`（上月 16 日至當月 15 日，12 月 = 11/16~12/15）/ 自訂起始日 1~28（沿用原規則）。在工作地編輯中一鍵選擇並即時預覽，目前週期（`11/16 ~ 12/15`）醒目顯示在「薪資·統計」標題下、預計薪資單與入帳歷史卡片頂部、薪資單文字及 PNG 副標題。
- **批次填入重複班次模式 (`PatternFill`)**：日期詳情的 `반복 패턴 채우기 (요일·기간·휴무)` —— 選擇期間（起訖日，最長 366 天）、星期（週一至週日）、工作地、上下班時間與休息（可用範本填入）或定期休息，一次填入。該工作地已有班次的日期預設跳過；開啟 `기존 기록 덮어쓰기` 時只替換該工作地當天的班次。休息日出勤會標記為特勤。
- **班次重疊 · 休息過短檢查 (`ScheduleCheck`)**（自選基準發掘）：以絕對時間軸（含跨午夜）檢查重疊分鐘數與不足 11 小時的短休息，並在本週卡片下方彙總。
- **稽核修正**：超過 24 小時的下班打卡不再變成幾分鐘（`Shift.endMinForElapsed`）；薪資單 PNG 實收列金額與標籤重疊、超過最大高度畫到頁尾外（`PayslipImage.netLabelMaxWidthDp`、`PayslipRenderer`）；檔名年份範圍（`isSafeFileName`）；餐費·缺勤扣除值溢位（`PayCalculator`）；總扣除符號溢位（`PayslipImage.totalDeduction`）；入帳歷史年份標籤寬度（`26.01`）。
- **驗證**：JVM 單元測試 2,422 項全部通過。發布說明：[docs/releases/v0.3.2.md](docs/releases/v0.3.2.md)
- **未在實機驗證**：52 小時進度列、封存/復原、結算週期預設、批次填入對話框與班次檢查提示在 360dp 手機/平板橫向的實際渲染與觸控，以及上月 16 日~當月 15 日預設的薪資單 PNG 分享·SAF 儲存（本建置環境無 KVM）。

## v0.3.1 新功能

- **預計工資單圖片（PNG）分享·儲存（`PayslipImage`·`PayslipRenderer`·`PayslipProvider`）**：「내 예상 급여명세서」卡片新增 `명세서 이미지 공유` 與 `이미지로 저장` 按鈕。白底純色的工資單（支付項目 → 總額 → 扣除項目（負數）→ 預計實發 → 實際入帳對比）用 `Canvas`/`Bitmap` 繪製並存入應用私有的 `cache/payslips/PayCal-payslip-YYYY-MM.png`，由不對外匯出的唯讀 `PayslipProvider` 以臨時讀取授權（`FLAG_GRANT_READ_URI_PERMISSION`）只把該檔案交給分享面板。儲存使用 SAF（`ACTION_CREATE_DOCUMENT`），不增加儲存權限（仍為 2 個權限）。列、符號、空月、負數扣除、省略號（表情符號邊界）、高度上限與檔名由純 Java 的 `PayslipImage` 決定，並以 JVM 測試鎖定。
- **月度預計 vs 實際入帳歷史（`DepositHistory`）**：在「급여·통계」新增可摺疊的最近 12 個月表格，並列顯示已儲存的實際入帳金額與當月預計實發（與結算頁相同的期間、工作場所篩選、追加支付·扣除）。合計只統計有入帳紀錄的月份：一致 / 少發 / 多發次數、差額總計、預計與實際合計。點一列可跳至該結算月，並與備份 JSON、內容指紋（`backupSignature`）和還原驗證保持一致。
- **稽核修正**：`DateTimeInput.parseTime` 不再把 `24:30`·`2430` 讀成 00:30（24 點只接受整點）；`MoneyInput` 把 19 位以上數字飽和為 `Long.MAX_VALUE`，不再讀成 0 而**清除已儲存的實際入帳金額**。`ShiftSearch` 稅前估算補上平日特勤津貼並修正公休日特勤時段重複加成；`PayStore.exportCsv` 不再列出已刪除工作場所的班次，也不再在期間不完整（`toExclusive` 為 null）時拋出例外。
- **驗證**: JVM 單元測試 2,422 項全部通過。發布說明：[docs/releases/v0.3.1.md](docs/releases/v0.3.1.md)
- **未在實機驗證**: 工資單 PNG 實際渲染、分享面板傳遞、SAF 儲存，以及入帳歷史表在 360dp 手機·橫向平板的排版未在本建置環境（無 KVM）中執行驗證。

## v0.3.0 新功能

- **解析器·安全稽核（從 NextStop · PadGuard · PadRemote 交叉移植）**: `AppUpdater` JSON 解析器依 RFC 8259 拒絕字串內未轉義的控制字元（`U+0000..U+001F`），`\uXXXX` 只接受 4 位 ASCII 十六進位。`AppUpdater.isBlankColumn` 丟棄僅由 NBSP、全形空白、BOM 或零寬字元組成的欄位名；`GeminiOcr.redact` 將 `PRIVATE_KEY_BLOCK`（PEM/PGP 私密金鑰區塊，含被截斷的區塊）遮蔽為 `••••`。摘要與錯誤片段截斷前先移除未配對的代理項（`Json.stripLoneSurrogates`）。
- **更新下載進度（`UpdateProgress` · `AppUpdater.downloadBytes`）**: 依 `Content-Length` 在 UPDATE 卡片顯示 `업데이트 내려받는 중… 42% · 0.9 / 2.1 MB`；百分比計算避免 `done * 100` 溢位，收到的位元組不超過總大小，最後一次 100% 回呼絕不丟棄。
- **平板直排按鈕膠囊（`DialogLayout.verticalButtonWidthSpec` · `Views.styledButton`）**: 寬度 ≥600dp 的螢幕上，直排卡片與對話框按鈕改為 `WRAP_CONTENT` 膠囊，不再橫跨 800dp+。
- **開啟中的對話框字型即時重算（`Views.refitTextSizes` · `MainActivity.refitActiveDialogText`）**: 對話框開啟時變更系統字型縮放或螢幕密度，會在 1.25×/1.2× 上限內重新計算所有對話框文字，並重新整理視窗寬度與高度上限。
- **計算稽核**: 月固定餐費與固定津貼以 1 億韓元上限截斷，`Long.MAX_VALUE` 不會讓合計溢位；同一天既有半天假又有出勤時，`restDays` 不再重複扣除。假日加給只按實際工作時間計算。
- **驗證**: JVM 單元測試 2,422 項全部通過。發布說明：[docs/releases/v0.3.0.md](docs/releases/v0.3.0.md)
- **未在真機驗證**: 平板直排按鈕膠囊、開啟彈窗時變更字型的即時重算、更新下載進度顯示未在此建置環境（無 KVM）執行驗證。

## v0.2.9 新功能

- **系統字型縮放上限（`FontScale`·`Views.textSize`）**：即使裝置字型為 1.5×·2.0×，對話框標題與內文最多 **1.25×**，按鈕·選項標籤·日曆文字·輸入框·選擇器最多 **1.2×**，頁面內文最多 **1.25×**（以 `TypedValue.COMPLEX_UNIT_PX` 直接設定像素，平台 `NumberPicker` 使用 `Views.clampedContext`）。字型不會低於 1.0×。
- **橫向平板按鈕列寬度上限（`NarrowLayout.ACTION_ROW_MAX_DP`·`Views.actions`）**：寬度 ≥600dp 的螢幕上，按鈕列最大 **420dp** 並靠右對齊，不再拉長到 800dp 以上。
- **日曆格子縱向預算（`NarrowLayout.calendarCellFit`）**：日期圓圈 + 公休日名稱 + 休/假標籤 + 班次標籤 + `+N` + 當日工資，依 6 種螢幕尺寸 × 4 種字型縮放（1.0·1.3·1.5·2.0×）檢查；空間不足時依序收起公休日名稱與休/假標籤，不再裁切。
- **更新彈窗摘要（`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`）**：依螢幕寬·高·字型縮放計算行數，摘要為 **手機 ≤320 字 · 平板 ≤480 字**（`UpdatePopup.SUMMARY_CHARS`=320），並清除 Markdown 表格分隔線（`|---|---|`）、水平線（`---`）與引用符（`>`）。
- **邏輯·安全稽核**：修正備份還原 `regularStartMin`/`regularEndMin` long→int 溢位（2^32 變成 00:00）、`PayRules.won(Long.MIN_VALUE)` 逗號錯誤、`ShiftSearch` 在關閉 `nightAllowance` 時仍加夜間加成、`RecentMonths` 非法月份防護、`DocumentParser` 拒絕 24:30/90 分、`AppUpdater` 僅跟隨 http/https 重新導向、旋轉後對話框高度上限、鍵盤（IME）遮擋表單及入帳金額上限顯示與儲存一致。
- **驗證**：JVM 單元測試全部通過。發布說明：[docs/releases/v0.2.9.md](docs/releases/v0.2.9.md)
- **未在實機驗證**：360dp 手機與橫向平板在 1.3~2.0× 字型下的對話框·日曆·按鈕列、鍵盤遮擋表單、旋轉後對話框高度未在本建置環境（無 KVM）中執行驗證。

## v0.2.8 新功能

- **按鈕尺寸整理（`Views.styledButton`·`DialogLayout`）**：動作按鈕改為 14sp、高 40dp、左右 16dp/上下 8dp、按鈕間距 8dp（原 15sp、50dp、20/12dp）。列表裡的 `[수정]`/`[삭제]` 精簡膠囊（13sp、34dp）維持不變。輸入框與日期/時間選擇欄位 14sp，選擇標籤 38dp、12/6dp，設定分組標題 14sp。
- **更新彈窗與所有對話框文字大小（`DialogLayout.TITLE_SP`·`BODY_SP`·`PADDING_DP`）**：標題 20 → 17sp，內文 15 → 14sp，內距 28/24/22 → 20dp，更新彈窗的更新摘要 700 → 560 字（`UpdatePopup.SUMMARY_CHARS`）。在 360×640dp 手機上內文捲動區約 367dp，在 960×540dp 橫向平板上約 330dp，修正文字過大導致彈窗內文被截斷的問題。
- **小型 UI 修正**：日期選擇器的 `[오늘]` 按鈕不再佔滿整列，改為置中的小膠囊。在工作場所編輯中關閉 `기본 출퇴근 시간 사용` 時，標題與起訖時間列也一起隱藏。月薪制工作場所在班次編輯中顯示 `월급제 · 기본급 N원 · 통상시급 N원`，不再顯示 `시급 0원` 與最低工資警告。
- **安全 · 邏輯修正**：`GeminiOcr.recognizeAt` 在傳送 `x-goog-api-key` 前會正規化含 BOM/零寬字元的金鑰，`redact` 也會遮蔽正規化後的金鑰。`AppUpdater.summarizeBody`、`GeminiOcr.snippet` 不再從表情符號（代理對）中間截斷。`SettingsGroups.updateSubtitle` 改為比較版本（`AppUpdater.isNewer`），本機安裝的較新版本或預發版顯示 `최신`。`BackupValidator` 檢查 `leaves`、`deposits` 陣列及其日期、種類、工作場所參照、歸屬月、重複與金額上限，並寫入警告與摘要。`Payslip.ActualDeposit` 立即依備份上限（100,000,000 韓元）截斷。`ScanProvider.query` 使用 `sanitizeProjection`。`UpdateCenter` 也會把意外錯誤記錄為上次檢查失敗，15 分鐘後重試。
- **驗證**：JVM 單元測試全部通過。發布說明：[docs/releases/v0.2.8.md](docs/releases/v0.2.8.md)
- **未在實機驗證**：360dp 與橫向平板上的按鈕高度、彈窗文字與捲動位置，日期選擇器 `[오늘]` 膠囊，以及基本上下班時間開關的隱藏效果未在本建置環境（無 KVM）中執行驗證。

## v0.2.7 新功能

- **精簡的 `[수정]`/`[삭제]` 膠囊按鈕（`compactActionButton`·`actionPair`）**：統一為 13sp、高 34dp、1dp 描邊的膠囊樣式，按鈕間留 8dp 間距，修正圓角重疊觀感；窄列時文字佔滿整列、按鈕位於下方靠右。
- **可收合 5 組 `설정`（`SettingsGroups`）**：`근무지 · 급여 기준` / `스캔 · OCR · AI` / `화면 · 테마 · 언어` / `백업 · 복원 · 내보내기` / `업데이트 · 앱 정보` 在一屏顯示並附即時摘要，一次只展開一組，重繪、切換主題與旋轉後仍保持展開，設定功能無缺漏。
- **薪資·統計 `[기본급·기준 수정]`**：摘要卡與 `내 예상 급여명세서` 卡片可直接開啟工作地點編輯（多個時先選擇）；在 `설정 → 근무지 · 급여 기준` 點擊工作地點列也能開啟。
- **修正正職（設定基本時間）公休日津貼為 0 的缺陷**：預設 `holidayPayMode = "legal"` 基本時間內 8h 加 0.5 倍、超過 1.0 倍（12/25 16:00~22:00 6h = 27,273 元）；工作地點編輯中選擇的 `"extra_15"`（紅日另加 1.5 倍）對全部公休日工時另加 1.5 倍（6h = 81,819 元），並與基本時間外 1.5 倍加班分別相加。5 人以下法定標準為 0 時，日期詳情會顯示原因。
- **特勤（休息日工作）津貼（`specialWorkExtra`·`specialWorkFormula`）**：開啟 `특근` 後金額會改變。月薪為特勤工時 × 普通時薪 × 1.5，作為 `특근수당` 單獨一行（6h = 81,819 元）；時薪制 5 人以上加 0.5 倍、以下僅標示。日期詳情、`BREAKDOWN`、薪資單、CSV、文字中與 `휴일수당` 分開顯示。
- **儲存**：`Workplace.holidayPayMode` 納入 JSON 備份、內容指紋與還原驗證（舊資料/未知值為 `legal`）。
- **驗證**：JVM 單元測試全部通過。發布說明：[docs/releases/v0.2.7.md](docs/releases/v0.2.7.md)
- **未在實機驗證**：360dp 按鈕間距、收合設定的開合與捲動位置、日期詳情公休日/特勤列、基本工資編輯未在本建置環境（無 KVM）中執行驗證。

## v0.2.6 新功能

- **修正橫向彈出視窗文字消失（`CappedScrollView`·`FormDialogBox`）**：包含更新彈出的所有對話框都放入 `FormDialogBox`（螢幕 85% / 視窗高度上限）與 `CappedScrollView`（固定 MATCH_PARENT·WRAP_CONTENT·weight 0，測量時不改 LayoutParams）中捲動，最大高度為 `max(72dp, 預算 − 標題/按鈕/內距)`，在較矮的橫向視窗文字也不會縮成 0px。
- **日曆左右滑動切換月份（`CalendarSwipe`）**：向左滑下個月、向右滑上個月；需 |dx| > |dy|×1.3 且 ≥48dp 或快速橫滑(120dp/s)，點擊、長按複製、垂直捲動仍正常。
- **年·月選擇（`MonthPicker`）**：點「2026년 12월 ▾」開啟年（±10年）·月（1~12）兩個 `NumberPicker` 與 `오늘`、`취소`、`이동`。
- **標題置中·摘要一行（`CalendarSummary`）**：`FrameLayout` + `Gravity.CENTER` 讓月份標題精確位於 50%；空月份顯示 `1월 · 등록된 근무 없음`，有班次顯示 `12월 예상 1,240,000원 · 근무 12일`（單行省略）。
- **正職員工（月薪）基本上下班時間與自動 1.5 倍加班（`RegularHours`）**：工作地點編輯頂部整行 `시급제 (알바)` / `월급제 (정직원)` 切換，月薪欄位依序 `월 기본급 (원)` → `기본 출퇴근 시간 (예: 16:00~22:00)` → `한 달 고정 휴무일 (회)` → `연간 유급휴가`。基本時間內含於月基本工資（額外 0 元），範圍外自動以普通時薪 × 1.5 加班，22:00~06:00 重疊再加 +0.5 倍夜間津貼（可開關）。例如 1,900,000 元、16:00~22:00（普通時薪 9,091 元）：14:00~22:00 加班 2 小時 27,273 元，16:00~24:00 加班 2 小時 + 夜間 2 小時 36,364 元。兩種模式並存時日曆顯示 `전체 / 알바 / 정직원` 小篩選。
- **定期休息·額外休息·帶薪/無薪休假（`LeaveEntry`·`LeaveBalance`）**：點日期後頂部有 `근무` | `정기 휴무` | `추가 휴무` | `유급 휴가` 標籤。定期休息顯示 `X/6일 (남음 M일)`；額外休息有原因預設；帶薪休假含年假(1天)、半天(0.5)、婚喪病假(可選扣減)、無薪休假並顯示 `잔여 연차 Z일`。每筆有 `[수정]`/`[삭제]`，日曆格顯示 `휴무`·`추가휴무`·`연차`·`반차`·`유급`·`무급`，休息日出勤標記 `특근`。薪資頁新增 `휴무 · 유급휴가 현황` 卡片。
- **預計薪資單與實際入帳比較（`Payslip`）**：`내 예상 급여명세서` 卡片列應發（基本工資、固定津貼、免稅餐費、加班 1.5 倍、夜間 0.5 倍、特勤、週休、餐費、帶薪休假、追加）與扣除（稅金、四大保險、缺勤、其他），顯示 `예상 실수령액 (총지급 − 총공제)`，可複製/分享。輸入 `실제 입금된 금액 (원)` 立即顯示 `일치 (0원)` / `덜 들어옴 (-XX,XXX원)` / `더 들어옴 (+XX,XXX원)`，按月儲存並包含在備份中。
- **儲存·備份**：`Workplace.regularStartMin`·`regularEndMin`·`nightAllowance`·`annualPaidLeaveDays` 與 `leaves`、`deposits` 陣列納入 JSON 備份、內容指紋與還原驗證；舊備份以預設值安全讀取。
- **驗證**：JVM 單元測試全部通過。發布說明：[docs/releases/v0.2.6.md](docs/releases/v0.2.6.md)
- **未在實機驗證**：橫向彈出文字、滑動手勢、年月滾輪、360dp 標題/摘要/標籤、基本時間選擇、日期詳情 4 標籤、薪資單卡片渲染未在本建置環境（無 KVM）中執行驗證。

## v0.2.4 新功能

- **時薪制（兼職）／月薪制（正職）模式分離（`Workplace.payType`）**：工作地點編輯視窗最上方新增 `시급제 (알바)`（時薪制）／`월급제 (정규직)`（月薪制）模式選項，僅顯示所選模式的輸入欄位。時薪制：時薪、最低時薪提示、週休津貼、餐費·津貼；月薪制：月基本工資、每月固定休息日、月固定津貼、月免稅餐費、通常時薪（自動 `(基本工資 + 固定津貼) ÷ 209` 或直接輸入）。舊備份沒有 `payType` 時，僅在存在月基本工資時視為月薪制。
- **月固定津貼·月免稅餐費（`fixedAllowance`·`fixedMealNonTax`）**：職責·資格·概括固定津貼等應稅津貼計入通常工資換算。月固定餐費**每月 200,000 韓元以內免稅**，超出部分自動課稅並提示·計算。
- **當月追加給付·扣減（`PayAdjustment`）**：獎金·激勵·交通費·預支·其他扣減預設標籤及直接輸入（項目名·金額·給付/扣減·應稅/免稅·歸屬月 `yyyy-MM`·工作地點 共用/指定）。在薪資·統計分頁的 `ADJUSTMENTS` 卡片一鍵新增·修改·刪除，明細亦逐行顯示。應稅給付計入 3.3%·四大保險扣減基礎，免稅不計入，扣減（預支等）於扣減後之實領金額中扣除。
- **年假·半天假·無薪休假·特勤（`Shift.leaveType`·`specialWork`）**：選擇工作狀態（工作／年假（有薪 8h）／半天假（有薪 4h）／無薪休假）與 `특근`（特勤）。時薪制以有薪時間 × 時薪計算，月薪制含於基本工資（不扣缺勤），無薪休假日無薪、不扣缺勤。月薪制依固定休息日顯示 `고정 휴무 4일 · 특근 2일` 一行徽章。
- **每項計算公式一行（`PayFormula`）**：明細、CSV、文字匯出附上 `연장 2.0h × 11,962원 × 0.5` 等計算方法。
- **年薪·退休金簡易計算（`PayEstimate`）**：薪資·統計分頁的可摺疊卡片，計算月薪 × 12 年薪換算，以及依平均月薪·在職月數的預計退休金（`1일 평균임금 × 30일 × 재직일수 ÷ 365`）參考值（含參考說明·未滿 1 年提示）。
- **標竿**：調查韓國 10 款薪資·排班管理應用，採納與暫緩項目見 [docs/BENCHMARK.md](docs/BENCHMARK.md)。
- **驗證**：JVM 單元測試全部通過 — `payType` 往返·舊備份相容、200,000 韓元免稅餐費拆分、追加給付·扣減計算與備份驗證、年假·半天假·無薪休假·特勤、計算公式·年薪·退休金、版本·文件·6 種語言 README。
- **未於實機驗證**：模式切換時的欄位顯示、工作狀態標籤·特勤開關·日曆標籤、追加給付·扣減編輯視窗、可摺疊卡片的實際渲染未在此建置環境（無 KVM）中執行驗證。

## v0.2.3 新功能

- **表單底部按鈕固定（`FormDialogBox`·`showFormDialog`）**：在新增/編輯工作地、新增/編輯班次、模板編輯等較長表單中，捲動區域曾佔滿整個對話框高度，把 `取消` / `新增` / `儲存修改` 按鈕擠出畫面。現在捲動區域使用 `new LinearLayout.LayoutParams(-1, 0, 1f)`（weight=1），外層由上限為螢幕高度 85% 的自訂 `FormDialogBox` 包裹：內容長時只縮小捲動區，按鈕始終固定在底部（內容短時對話框也只隨內容變高）。
- **自訂月曆（`openDatePicker`）**：移除平台 `DatePickerDialog` 與選擇器樣式，改為應用程式自繪的不透明月曆——`<` `>` 切換月份、`2026年12月` 標題、`日~六` 星期列、國定假日/今天/選取標記、`今天` 按鈕、底部固定的 `取消`/`確認`。在 ColorOS 及任何裝置主題下都顯示相同月曆。
- **只改數字的 24 小時時間選擇器（`openTimePicker`）**：不再彈出圓形時鐘盤，改用兩個 `NumberPicker`（時 00~23 · 分 00~59，兩位數格式、循環捲動、點擊數字可直接用鍵盤輸入），`00`·`15`·`30`·`45` 分鐘快捷按鈕，以及底部固定的 `取消`/`確認`。
- **全職（月薪制）支援（`baseSalary`·`monthlyOffDays`）**：工作地設定新增 **月基本工資（韓元/月，選填）** 與 **每月固定休假日（次，選填）**。填寫月基本工資後該工作地按 月薪制 計算——稅前 = 月基本工資 + （5人以上延長/夜間/假日加班津貼） + 餐費補助 − 缺勤扣除（週休津貼含在基本工資中），3.3%/四大保險仍按扣除餐費（免稅）後的應稅金額計算。留空或 0 則沿用原有時薪計算。列表、薪資摘要與日曆摘要列會顯示 `月薪制 · 基本工資 2,500,000韓元 · 每月固定休假 4日`，JSON 備份/還原與內容指紋也包含新欄位（舊備份讀為 0）。
- **驗證**：JVM 單元測試全部通過——weight=1 與 85% 上限、不使用平台選擇器、`NumberPicker` 契約、自訂月曆、`baseSalary`/`monthlyOffDays` 往返/截斷/舊備份、月薪制計算/扣除/週休 0、時薪向下相容、備份指紋、版本·文件·6 種語言 README。
- **實機未驗證**：640dp 直向手機·橫向·平板上的表單底部按鈕顯示，ColorOS 上自訂月曆與 `NumberPicker` 滾輪/鍵盤輸入，月薪制工作地在日曆摘要中的換行——本建置環境（無 KVM）未執行驗證。

## v0.2.2 新功能

- **收尾剩餘 TOCTOU（`AppUpdater.apkFileIntact` · `ScanProvider.openFile`）**：`apkFileIntact` 不再在 `isSymlink`/`isFile` 檢查後用 `RandomAccessFile` 重開路徑。先以 `isRegularNoFollow` 確認一般檔案，再用 `FileChannel.open(…, READ, LinkOption.NOFOLLOW_LINKS)` **只開一次**（開啟瞬間是連結即失敗），開啟後再確認仍是一般檔案，接著在同一通道做定位讀取（`ch.read(buf, position)`）讀 4 位元組標頭與 EOCD 尾視窗（大小取 `ch.size()`）。`ScanProvider.openFile` 以 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`（寫入模式 `O_WRONLY | O_CREAT | O_TRUNC | O_NOFOLLOW | O_CLOEXEC`, 0600）開啟，`Os.fstat(fd).st_mode` 的 `S_ISREG` 通過後 `ParcelFileDescriptor.dup(fd)`。
- **HTML5 數值字元參考（`AppUpdater.decodeNumericCharRefs`）**：依 HTML5 解析 `rel` 屬性值 —— `canon&#105;cal`·`&#x63;anonical` 也是 canonical。`&#0;`、代理對（`&#xD800;`–`&#xDFFF;`）與 `&#x110000;` 以上（位數再長也一樣）變為 `U+FFFD`；C1（`&#x80;`–`&#x9F;`）依 windows-1252 對應（`&#x80;`→€、`&#x85;`→…、`&#x9F;`→Ÿ，未對應的 0x81·0x8D·0x8F·0x90·0x9D 保持）。只有 `&#9;`·`&#10;`·`&#12;`·`&#13;`·`&#32;` 變為 HTML5 空白，缺分號且後面是 ASCII 英數或 `=` 時不按參考解析。
- **只忽略 ASCII 大小寫（`AppUpdater.asciiEqualsIgnoreCase`）**：整串 `toLowerCase(Locale.ROOT)`/`equalsIgnoreCase` 會把土耳其語 `ı`(U+0131)、`İ`(U+0130)、Kelvin `K`(U+212A) 等非 ASCII 折成 ASCII —— `rel`·`canonical`·hex 比較改為只折 ASCII A–Z（移除 `String.equalsIgnoreCase`）。
- **實用改進 — SHA-256 備份內容指紋（`PayStore.backupSignature` · 5 段 `BackupStamp` · `changeHint`）**：備份戳為 `atMs|件數3個|內容指紋(64 位 hex)`；指紋是僅固定 `exportedAt` 的 `encode` 字串之 SHA-256，與備份時間無關，備註·時薪·時間·名稱等變動即改變。數量相同而指紋不同顯示 `이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.`，相同則 `지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.`（舊的 4 段戳只比數量）。
- **還原摘要指紋（`RestoreDelta`）**：還原完成摘要比較還原前後與上次 JSON 備份的指紋，數量相同時也會提示 `기록 수는 같지만 내용이 달라졌습니다.` / `없음 — 마지막 JSON 백업과 내용이 같습니다.`。360dp 下對話框內寬 272dp 能容下最長詞元並依空白換行；正文 `op_text_secondary`·提示 `op_warning` 對比度亮/暗均 ≥ 4.5:1。
- **驗證**：JVM 單元測試 **2,025/2,025 通過** —— `apkFileIntact` `NOFOLLOW_LINKS`·定位讀取·FIFO，`ScanProvider.openFile` `O_NOFOLLOW`·`S_ISREG`·`dup`，數值參考兩路徑分塊，`asciiEqualsIgnoreCase` ı/İ/K，`backupSignature` 內容變化·5 段 `BackupStamp`·`changeHint`·`RestoreDelta`，360dp 換行·對比度，絕對規則·6 種語言 README。
- **未在真機驗證**：`FileChannel.open(…, NOFOLLOW_LINKS)`·`Os.open(O_NOFOLLOW)`·`Os.fstat`·`ParcelFileDescriptor.dup` 路徑的更新安裝與相機拍攝畫面、360dp 還原對話框新指紋段落換行，在本建置環境（無 KVM）未能實機驗證。

## v0.2.1 新功能

- **含韓文標題的 canonical 標籤預算改為按字元（碼點）計算（`AppUpdater.CANONICAL_WINDOW` · `windowStartCodePoints` · `countCodePoints`）**：串流掃描器曾按位元組（400）計算 canonical 元素視窗，只要 `rel="canonical"` 前有 130 個韓文字（約 390 位元組）就會截斷元素、漏掉 canonical 連結。現在字串與串流兩條路徑都按 **4096 個字元（碼點）** 計算，UTF-8 續位元組（`10xxxxxx`）不算新字元——含 1400 字（4200 位元組）韓文標題的 `<link … rel="canonical" …>` 標籤會讀成 `v0.2.1`，4200 字則被丟棄並回落到第一個連結；視窗邊緣截斷的碎片標籤（`v0.2.`）也會丟棄（`firstTagInCutElement`）。並再次確認 `rel="canonical\u000balternate"`（垂直定位字元 U+000B）不是 canonical。
- **更新 APK 提供者 TOCTOU 防護（`UpdateProvider.openFile` · `AppUpdater.storeVerifiedApk`）**：以 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)` 一次開啟，`Os.fstat` 檢查 `S_ISREG` 後再 `ParcelFileDescriptor.dup` 交出。殘留的 `.part` 先刪除，開啟後再次確認不是連結、是普通檔案（保護被硬連結的 `.part`）。
- **`MAX_AT_MS` 時間上限（`BackupStamp` · `ScanStamp`）**：`253402250399999`（在 UTC+14 也是 9999-12-31 23:59）——拒絕 16–18 位時間（5–8 位年份），`encode`·`label` 會修正。UTC、KST、UTC+14、UTC−12、紐約都是 16 字日期。
- **C1 控制字元（`U+0080`–`U+009F`，U+0085·U+009B）**：`Json.quote` 以 `\uXXXX` 跳逸，`PayStore.cleanText`·`unsafeCharCount` 用 `Character.isISOControl` 清除並計數。
- **實用改進 — JSON 備份還原完成摘要（`RestoreDelta`）**：在設定 `백업 · 복원` 還原完成後，結果框會顯示 `복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개` / `달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)` 以及與上次 JSON 備份（`BackupStamp`）的差異。
- **返回時重繪（`MainActivity.lastRenderedDay`）**：在其他應用程式期間日期改變（午夜）時，`onResume` 會重畫日曆的「今天」標記與發薪日 D-day。
- **驗證**：JVM 單元測試 **1,999/1,999 通過** —— 韓文標題 1400·4200 字、401 種邊界全量、錯誤 UTF-8、`rel` 詞元·垂直定位字元、`O_NOFOLLOW`·`S_ISREG` 契約、硬連結 `.part`、`MAX_AT_MS` 5 個時區、C1、`onResume`、`RestoreDelta`、對比度·360dp 契約·絕對規則、6 種語言 README。
- **未在實機驗證**：`Os.open(O_NOFOLLOW)`·`fstat`·`dup` 更新安裝畫面、午夜返回重繪、還原完成對話框差異段落的換行，在本建置環境（無 KVM）未做執行驗證。

## v0.2.0 新功能

- **串流 HTML 略過修正（`AppUpdater.htmlSkip` · `readHtmlTag`）**：位元組掃描器曾把標籤引號屬性值內的 `<!--` 與 `<![CDATA[` 誤讀為註解/CDATA，吞掉後面的 canonical 連結。對於 `<a title="<!--">…<link rel="canonical" href="…">` 這種正常 HTML，只有串流路徑會退回舊版本連結。`htmlState` 增加 `tagQuote` 一格（長度 6），從 `<` 後第一個字元起視為標籤內（`sub = 5`），只在 `=` 後開啟引號並在引號外的 `>` 關閉標籤，與字串路徑 `attrStep` 規則一致。空宣告 `<!>` 在自己的 `>` 結束，bogus 宣告內的 `<` 不再重新開始宣告。12 種頁面在 `tagFromHtml` 與 `readHtmlTag` 的 1~40、64 位元組分塊邊界均固定為同一 canonical `v0.2.0`。
- **ABOUT 應用資訊卡整理（`AppFacts.versionLine` · `featureSummary`）**：說明行改為 `현재 버전 v0.2.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES`，並新增功能摘要說明 `4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 주휴수당·가산·공제 · 사진 OCR · JSON 백업 · GitHub 업데이트`。
- **實用改進 — 日曆摘要加入工作日數並最多兩行（`MainActivity.monthSummaryLine`）**：日曆上方的細摘要行以工作日數與總工時開頭——`12월 예상 1,234,567원 · 근무 12일 · 96시간 30분 · 급여일 D-3 · 지난달 대비 +50,000원`——並允許換行至多兩行，讓 360dp 螢幕上發薪日 D-day 與環比差額不再被裁掉。`NarrowLayout.CALENDAR_SUMMARY_DP = 40`，`CALENDAR_CHROME_DP` 224（360×640 列高 6 週 62.3dp · 5 週 75.0dp）。
- **全量回歸複查**：AppUpdater `rel` 詞元列表 · 非 ASCII U+FFFD · `attrStep` · 0 位元組 64/65 · `.part` 6 小時邊界 · 連結 `updates` 目錄防護；`PayStore` · `BackupStamp` · `ScanStamp` · `DocumentParser` · `OcrMessages` 邊界；360dp/平板徽章·標記對比度 6 對 ≥ 4.5:1。
- **驗證**：JVM 單元測試 **1,955/1,955 通過** —— 12 種引號屬性註解頁面 × 1~40/64 位元組分塊、空 `<!>` 與 bogus 宣告、0 位元組/`.part`/符號連結、核心邊界、ABOUT 連接、日曆兩行預算與列高、6 對對比度、版本·2 項權限、6 種語言 README·CHANGELOG·版本說明。
- **未在實機驗證**：360dp 日曆摘要兩行與 ABOUT 功能摘要換行及深色對比度，以及真實 GitHub 發佈頁中引號屬性內的 `<!--`，在本建置環境（無 KVM）未做執行驗證。

## v0.1.9 新功能

- **實用改進 — 備份後變更提示（`BackupStamp.changeHint`，設定 `EXPORT · BACKUP` 卡片）**: 在最後 JSON 備份一行下方再顯示一行，比對備份時的數量與目前的 workplaces、shifts、templates。全部相同 → `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.`；有差異 → `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건`，只列出變化的項目（依 workplace → shift → template 順序，千位分隔符），並以警告色（`op_warning`）強調。沒有或損壞的儲存值不顯示提示（null）。
- **HTML `rel` 詞元列表（`AppUpdater.relHasCanonical`）**: 像 HTML5 一樣把 `rel` 讀作以 ASCII 空白分隔的詞元列表，只要有一個詞元正好是 `canonical` 即認可（接受 `rel="canonical alternate"`、`alternate canonical`；拒絕 `canonicalize`、`canonicalx`、`xcanonical`、`data-rel`；NBSP U+00A0 不是分隔符）。
- **位元組掃描器非 ASCII 處理不一致修正（`AppUpdater.canonicalTagOf`）**: 串流掃描器曾把元素字串中的非 ASCII 位元組換成 ASCII 空白，使 `rel="canonical\u00a0alternate"` 只在串流路徑被讀作 canonical；現在改為 U+FFFD，與 `isCanonicalElement` 判定一致。
- **複查標籤內 `<` 與緊貼閉合引號後的屬性**: `rel="canonical"href="…"`、`href="…"rel="canonical"`、單引號變體、`rel="canonical"<href=…`、`<a <link rel="canonical" …>`、`<a x=<y rel="canonical" …>`、`title="<a>"` 等 19 種頁面在 `tagFromHtml` 與 `readHtmlTag` 的 1~40、64 位元組分塊邊界結果一致。
- **連結的 `updates` 目錄防護（`AppUpdater.cleanupStaleApks`）**: 目錄本身是符號連結時不跟隨連結、刪除 0 個。複查孤兒 `.part` 6 小時邊界（正好 6 小時保留、+1 ms 刪除）、`readHtmlTag` 0 位元組 64/65 邊界、`BackupStamp`/`ScanStamp` 16/17 位時間、int 溢位及全形/阿拉伯數字邊界。
- **核心·4 分頁回歸複查**: `PayStore`、`DocumentParser`、`ShiftSearch`、`RecentMonths`、`WeeklyAudit` 回歸樣本與 4 分頁（`TABS`）、`configChanges`、360dp、平板 720dp、對話框寬度契約。
- **驗證**: JVM 單元測試 **1,929/1,929 通過** —— `BackupStamp.changeHint`、`relHasCanonical`、串流 U+FFFD、19 種 HTML × 1~40/64 位元組分塊、0 位元組 64/65、`.part` 6 小時/連結 `updates` 目錄、版本·2 項權限、6 種語言 README·CHANGELOG·版本說明。
- **未在真機驗證**: 360dp 兩行備份提示與警告色、真實 GitHub 版本頁面的多詞元 `rel`/NBSP 在此無 KVM 的建置環境中未執行驗證。

## v0.1.8 新功能

- **HTML canonical `rel` 引號辨識（`AppUpdater.isCanonicalElement`）**：寫在其他屬性值裡的 `rel='canonical'`（例如 `<link title=" rel='canonical'" href="…v9.9.9">`）不再算 canonical。依 HTML5 規則依序讀取標籤名 → 屬性名 → `=` → 屬性值，假元素不會再勝過真正的 canonical 連結（`v0.1.8`）。`data-rel`、`canonicalize`、`href="…?rel=canonical"` 仍被拒絕；雙引號、單引號、無引號值、`=` 前後空格、`href` 之後的 `rel`、大寫、`title="a>b"`、`/>` 仍然認可。
- **HTML5 結構與混合屬性複查**：DOCTYPE 內部子集（在第一個 `>` 結束）、空註解 `<!-->`·`<!--->`、`--!>`·`--!!>`、CDATA `]]>`、`attrStep` 混合屬性共 13 種頁面，在 `tagFromHtml` 與 `readHtmlTag` 的 1~40·64 位元組所有分塊邊界結果一致。
- **備份驗證與還原的日期·id 規則一致（`Shift.isIsoDate`, `BackupValidator`）**：只認可恰好 10 位 ASCII `yyyy-MM-dd`（`-2026-12-10` 與警告一致地在還原時被略過）。帶控制字元的日期·id 以 `cleanText` 後的值判定，重複 id、未知工作地點參照與 `cleanedChars` 警告與實際還原一致。
- **停滯的 0 位元組串流文案統一（`BackupValidator.STALLED_MESSAGE`·`ScanIntake.STALLED_MESSAGE`）**：連續 64 次以上只回傳 0 位元組的儲存串流，備份還原與照片讀取都以 `파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.` 提示。
- **匯出結果只交付一次·儲存失敗清除舊提示（`MainActivity`）**：旋轉與主題設定使用 `configChanges`，主題 `recreate()` 以狀態傳遞，待寫文字只從快取檔讀取一次。新的儲存失敗時清除上一次的成功提示（`exportNotice`）。
- **搜尋詞 80 字邊界（`ShiftSearch.normalizeQuery`）**：在 80 字處截斷若落在表情（代理對）前半，整顆表情一併捨棄，不留孤立代理。
- **實用改進 —— 最近一次文件分析一行（`ScanStamp`，掃描分頁卡片）**：顯示 `최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식` / `… · 실패 · 문서 항목을 찾지 못했습니다` / `… · 실패 · 사진에서 글자를 읽지 못했습니다`（沒有時顯示 `아직 문서를 분석한 적이 없습니다.`）。
- **複查**：三種摘要徽章與時間戳說明在淺色·深色對比 ≥ 4.5:1，`tag()` 之後 `setSingleLine(false)` 換行，`rethemeOpenDialog`→`render`→`updateActiveDialogWidth` 順序與已關閉對話框不改寬度。
- **驗證**：JVM 單元測試 **1,896/1,896 通過** —— canonical 引號辨識、HTML5 結構 13 種 × 1~40·64 位元組分塊、備份日期·id 規則、`STALLED_MESSAGE`、`ShiftSearch` 代理邊界、`ScanStamp`、版本·2 項權限、6 種語言 README·CHANGELOG·版本說明。
- **未在實機驗證**：360dp 徽章換行與 `ScanStamp` 一行顯示、真實 SAF 提供者的 0 位元組停滯提示、主題 `recreate()` 過程中的匯出結果交付，皆未在此建置環境（無 KVM）中實際執行驗證。

## v0.1.7 新功能

- **修正 HTML 屬性引號配對（prevSig 缺陷）(`AppUpdater.attrStep`, `ATTR_DQ/SQ/EQ`, `elementAttrStateAt`)**：依 HTML5 屬性規則，帶引號的值只在 `=` 之後開啟，閉合引號後留在屬性名位置的孤立引號會被忽略。`<a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">` 以前回傳前一個連結的 `v0.1.0`，現在回傳 canonical 的 `v0.0.9`。`tagFromHtml` 與 `readHtmlTag` 共用同一狀態機。
- **拒絕全形·阿拉伯-印度數字的十六進位與數字 (`Json.isAsciiInt`, `DateTimeInput`, `GlassOpacity`, `AppUpdater.leadingInt`, `DocumentParser`)**：`Long.parseLong`/`Integer.parseInt` 原本會讀取的 Unicode 數字（`１２０００`·`١٢٠٠٠`）在備份字串、時間輸入、版本比較、文件金額中被拒絕，只接受 ASCII 0-9。`Json.isHex4` 仍只允許 ASCII 4 位 hex。
- **以 `NOFOLLOW_LINKS` 開啟（防禦 TOCTOU）**：`AppUpdater.fileMatchesSha256`、`MainActivity.readPendingExport`·`restoreScanBitmapFromCache`、`LocalOcr.sha256Hex` 在連結檢查後以 `Files.newInputStream(..., NOFOLLOW_LINKS)` 開啟，防止檢查與開啟之間被替換為連結。
- **僅有 BOM 的檔案按空內容處理·損壞備份文案一致 (`BackupValidator.EMPTY_MESSAGE`·`CORRUPT_PREFIX`)**：只含 `\uFEFF` 的檔案也給出空備份提示，語法損壞的備份統一使用共同前綴加行列號。
- **複查**：`readHtmlTag` 0 位元組串流不傳回截斷標籤、`cleanupStaleApks` 6 小時邊界、摘要徽章 360dp 換行與無障礙說明、`rethemeOpenDialog` 狀態保持、工作地修改·刪除後薪資·統計·最近比較立即刷新。
- **實用改進 — 最後一次 JSON 備份時間·數量 (`BackupStamp`)**：設定 `내보내기 · 백업` 卡片顯示 `마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개` 一行（沒有時顯示 `아직 JSON 백업을 저장한 적이 없습니다.`）。
- **驗證**：JVM 單元測試 **1,866/1,866 通過** —— prevSig 引號配對·分塊邊界、全形/阿拉伯數字拒絕、`NOFOLLOW_LINKS` 符號連結拒絕、僅 BOM 空內容、`BackupStamp`、版本·2 項權限、6 語言 README·CHANGELOG·版本說明。
- **未在真機驗證**：360dp 摘要徽章換行與 `BackupStamp` 行、應用專用快取中符號連結的 `NOFOLLOW_LINKS` 拒絕、真實 GitHub 頁面上的引號配對未能在本建置環境（無 KVM）中執行驗證。

## v0.1.6 新功能

- **孤立 `.part` 的 6 小時邊界清理（`AppUpdater.cleanupStaleApks`）**: 更新目錄中的 `PayCal-*.apk.part` 現在只刪除最後修改時間超過 **6 小時**（`PART_STALE_MS` = 21,600,000ms）的檔案。最近的 `.part`（含恰好 6 小時）以及未來時間戳的檔案會保留；超過 6 小時+1ms 的孤立 `.part`、舊 `.apk`、`.apk.sha256` 和符號連結照舊清理。新增接收基準時間的 `cleanupStaleApks(dir, keepName, nowMs)`，用 JVM 測試鎖定邊界。
- **`Lang.format` 單遍取代（`Lang`）**: 從左到右只掃描一遍 `{0}`·`{1}`·`{2}` 佔位符，參數中的 `{2}` 等不會被再次取代（`format("{0}|{1}|{2}", "a{2}", "b", "c")` → `a{2}|b|c`）。越界、非數字、null 參數與 null 模板皆安全處理；現有 `Lang.f`/`Lang.t` 不變。
- **`.sha256` 換行邊界（`AppUpdater.parseSha256Text`）**: 除 CRLF、LF 外，也按單獨 CR 和 Unicode 換行（U+2028/U+2029）分行。全形空白（U+3000）和 NUL 不作為分隔符；63/65 位 hex 與損壞行繼續拒絕。
- **Unicode 換行 U+2028/U+2029（`Json`·`PayStore`·`BackupValidator`）**: 備份名稱/備註中的 U+2028/U+2029 規範為換行（`\n`）並計入警告與 `cleanedChars`。`Json.quote` 轉義為 `\u2028`/`\u2029`，`PayStore.csv` 為其加引號，公式注入判定也把以它們開頭的儲存格視為危險。JSON 語法錯誤的行/欄計算同樣計入。
- **巢狀 64、0 位元組、中間 BOM 複查（`Json`·`BackupValidator`·`ScanIntake`）**: JSON 巢狀 64 層（陣列、物件、混合 32+32）可通過，65 層不拋 `StackOverflowError` 而以 `ParseException` 拒絕。0 位元組串流、詞元間中間 BOM、`Json.num`/`Json.bool` 字串 BOM、原始控制字元拒絕以及 DEL·U+FFFE·U+FFFF 清理均由回歸測試鎖定。
- **大量/閏年/跨年一致性（`ShiftSearch`·`RecentMonths`·`WeeklyAudit`）**: 用 1,742 筆班次（2028-02，含閏日 2028-02-29）複驗搜尋排序、期間邊界（排除 3/1）、篩選、稅前估算、最近 6/12 個月跨年、起算日 28 日、閏年週（2028-02-28~03-05）的週休津貼歸屬 3 月、跨年週（2026-12-28~2027-01-03）歸屬 2027-01。
- **OCR 記憶體、例外與提示文案統一（`OcrSpec`·`OcrMessages`·`LocalOcr`·`GeminiOcr`）**: 空結果（`EMPTY_TEXT_MESSAGE`）、記憶體不足（`OOM_MESSAGE`）、預設失敗文案（`DEFAULT_FAILURE_MESSAGE`）收進 `OcrSpec` 共享常數，本機 OCR 與 Gemini API 使用同一句話。失敗文案規則放在純 Java `OcrMessages`，`LocalOcr.describeFailure` 委託給它。`LocalOcr.prepare` 在 ARGB 複製·縮放/放大中遇到 `OutOfMemoryError` 時回收中間點陣圖並以原圖繼續，`api.recycle()` 失敗不再掩蓋原例外，Gemini 的 `OutOfMemoryError` 也回傳同一記憶體不足提示。
- **實用改進 — 薪資·統計摘要徽章（`PaySummaryBadges`, `MainActivity.addSummaryBadges`）**: `薪資·統計` 分頁結算摘要卡片顯示距月目標的餘額/超額（`목표까지 123,456원 남음`、`목표 +12,345원 초과`、`목표 달성 · 100%`）以及最低工資是否達標（`최저임금 충족 · 102%` / `최저임금 미달 · 97%`）。文案由 `Lang.format` 生成，每個徽章帶無障礙說明，僅使用現有 `op_success`/`op_warning`/`op_primary_container` 調色盤標記。
- **驗證**: JVM 單元測試 **1,820/1,820 通過** — `.part` 6 小時邊界（5h59m59.999s·恰好 6h·6h+1ms·未來·符號連結）、`Lang.format` 單遍（`{2}` 不二次取代）、`.sha256` CR/U+2028/U+2029、U+2028/U+2029 清理/CSV/轉義、巢狀 64/65、0 位元組/BOM、1,742 筆搜尋/趨勢/週審、OCR 文案/OOM、`PaySummaryBadges`/UI 原始碼契約、版本/2 項權限、6 語言 README·CHANGELOG·版本說明。
- **真機未驗證**: 摘要徽章在 360dp 窄螢幕的換行與深色對比度、OCR OOM 後退回原圖、Android 應用專用 `cache/updates` 的 6 小時邊界 `.part` 清理、真實 SAF DocumentsProvider 的 0 位元組回傳未在此建置環境（無 KVM）執行驗證。

## v0.1.5 新功能

- **符號連結防護（`AppUpdater`·`UpdateProvider`·`ScanProvider`）**：新增 `isSymlink`·`apkFileIntact`（拒絕連結、檢查 ZIP 本機標頭/EOCD 結構），在安裝前攔住 0 位元組·殘缺的待裝 APK 與快取中的連結。`fileMatchesSha256` 遇連結回傳 false，`storeVerifiedApk` 不穿過 `.part`·目標位置的連結寫入（先刪除連結），更新目錄本身是連結時拒絕。`cleanupStaleApks` 只刪除 `PayCal-` 名稱連結自身（含懸空連結與 keep 位置連結，保留目標檔案），其他應用檔案與真實資料夾不動。`UpdateProvider.resolveApk`·`ScanProvider.resolve` 也拒絕連結。
- **0 位元組串流防護（`BackupValidator.readAll`·`ScanIntake.readLimited`）**：文件提供者（DocumentsProvider）在 `read()` 持續回傳 0 位元組時不再空轉或截斷檔案（暫時 0 繼續讀，連續 64 次 0 則以 `IOException` 結束）。備份還原·照片讀取·`AppUpdater.readHtmlTag`/`downloadBytes`/`readText`·`GeminiOcr`·`LocalOcr` 的所有讀取迴圈都適用。
- **文件中間 U+FEFF(BOM)·裸控制字元（`DocumentParser`·`AppUpdater`·`Json`）**：去掉標籤與值之間的 BOM·零寬字元，可讀取 `시급: \uFEFF10,320원` 之類行。`.sha256` 檔案的中間 BOM、字串值中的 BOM（`Json.num`/`Json.bool`）也能讀取；字串內未轉義的控制字元按損壞 JSON 拒絕。
- **4 分頁旋轉·對話框視窗寬度（`NarrowLayout.dialogWindowWidthDp`, `updateActiveDialogWidth`）**：所有對話框視窗寬度統一為 min(520, 螢幕−32)dp，旋轉·多視窗時把開啟的視窗寬度調整為新螢幕。
- **掃描副本殘留清理**：沒有可還原狀態時刪除 `cacheDir/scan_photo.bin`，還原時拒絕連結·0 位元組。相機拍攝副本 `cache/scans/capture.jpg` 在讀取結果後·結束時·新開始時由 `ScanProvider.clearCapture` 刪除。
- **日期詳情 `[複製]`·`[修改]`·`[刪除]` 無障礙與觸控增強**：`[刪除]` 也加上了工作地·時間的無障礙說明，小按鈕最小觸控高度由 44dp 提升到 48dp。
- **驗證**：JVM 單元測試 **1,755/1,755 通過** —— 三類連結清理、`apkFileIntact`、0 位元組串流、文件中間 BOM/控制字元、對話框寬度、掃描副本清理、無障礙，版本與 2 個權限，6 語言 README·CHANGELOG·版本說明。
- **實機未驗證**：旋轉·多視窗對話框寬度重套用、`[刪除]` 無障礙說明與 48dp 觸控、相機拍攝後 `capture.jpg` 清理、真實 SAF 文件提供者的 0 位元組回傳未在本建置環境（無 KVM）中執行驗證。

## v0.1.4 新功能

- **日期詳情 `[복제]`（複製單條班次到另一天，`ShiftPlanner.copyShift`、`openShiftDuplicateDialog`）**：日期詳情的每條班次下方新增 `[복제]` 按鈕，可把該班次（工作地·開始·結束·休息·缺勤·備註）原樣複製到其他日期。日期用按鈕式日曆選擇器或快捷晶片（明天·後天·3 天後·下週同星期·2 週後）選擇；原日期、已有相同班次的日期、工作地已刪除的紀錄會拒絕並提示。按鈕列放在名稱下方，360dp 寬度也不會擠掉工作地名稱。
- **一頁日曆高度預算（`NarrowLayout.calendarRowHeightDp`、`calendarCellFit`）**：6 週月份（2026 年 8 月·2027 年 10 月等）在 360dp 窄螢幕與平板橫向時，依螢幕高度與週數計算週列高度，每格只顯示放得下的班次晶片（至少 1 個，窄螢幕最多 2 個、平板最多 3 個）、`+N` 更多與當日預估薪資列。平板 720dp 置中網格寬度也反映到儲存格寬度計算中。
- **HTML5 空註解·`--!>`·CDATA 掃描修正（`AppUpdater`）**：`<!-->`、`<!--->` 依 HTML5 空註解立即閉合（以前會吞掉文件其餘部分，看不到後面的 canonical 連結）。註解也以 `--!>` 結束（`--!->` 不算），`<![CDATA[ … ]]>` 一路跳過到 `]]>`（大小寫不分，內含 `>` 也一樣）。`tagFromHtml`（字元）與 `readHtmlTag`（逐位元組）遵循相同規則。
- **`SharedPreferences` 型別安全（`SafePrefs`）**：`getInt`/`getLong`/`getString`/`getBoolean` 在儲存型別不同時會拋 `ClassCastException`。新增純 Java `SafePrefs`，用 `instanceof` 檢查 `getAll()` 映射後讀取（`getString`·`getBoolean`·`getInt`·`getLong`）；`UpdateCenter`、`MainActivity`、`OcrPrefs`、`ThemePreference`、`LauncherIcons`、`Views` 的所有讀取都改走它，型別不符時回傳預設值。
- **掃描頁照片快取·對話框調色盤即時重繪**：附件的照片位元組暫存在應用專用 `cacheDir/scan_photo.bin`，主題切換（`recreate`）或行程重建後照片與提示也能恢復（刪除照片、載入失敗、應用結束時清除；旋轉因 `configChanges` 不重建而保留）。掃描確認視窗保留修改中的值為草稿，星期重複、複製說明、Gemini 確認、班次複製視窗也在夜間/日間切換時保留輸入值並立即用新調色盤重繪。
- **驗證**：JVM 單元測試 **1,710/1,710 通過** — HTML5 空註解/`--!>`/CDATA 16 種頁面 × 字元/位元組掃描（1~24·64 位元組分塊）、`SafePrefs` 型別不符·數值範圍、全原始碼直接型別讀取 0 處、6 週月份/360dp/平板儲存格預算、`ShiftPlanner.copyShift`、掃描照片快取、對話框重繪、版本與 2 個權限、6 語言 README·CHANGELOG·版本說明。
- **真機未驗證**：360dp 窄螢幕與平板橫/直向時 6 週月份的實際格子高度與晶片·`+N`·薪資顯示、`[복제]` 按鈕與複製對話框觸控、主題切換後的照片恢復、真實 GitHub HTML 的空註解處理（本建置環境無 KVM）。

## v0.1.3 新功能

- **主分頁（日曆）依 Naver 日曆風格重做為「一頁只放月曆」**：移除了網格上下的本月摘要卡（目標進度·上月比較·統計·最低工資說明）、週別標籤 `WEEKS`、快速登記 `QUICK ADD`、出退勤計時、長提示橫幅與底部版本文字。日曆分頁現在只有**超薄頂列**（`<` `2026년 12월` `>` · `오늘` · `+` 新增班次 · 主題切換）＋**一行細摘要**（`12월 예상 1,234,567원 · 96시간 · 급여일 D-3 · 지난달 …`）＋**填滿螢幕高度的月曆網格**。無需捲動即可一頁看全，平板橫向時網格以 720dp 置中。
- **格子與選取顯示**：7 欄（日至六），週日·公休日為紅色、週六為藍色、今天為實心圓、**點選的日期以主色 2dp 外框**（`selectedDate` 旋轉後保留）。格內顯示公休日名稱、帶工作地點色條的班次標籤（`6h`）與當日預估（`6.5만`）。**點日期 → 不透明日期詳情**（各班次 `[수정]`·`[삭제]`、`+ 근무 추가`、範本一鍵加入、**星期重複登記**、複製上週、今天則上班/下班），**長按 → 快速複製到其他日期** 維持不變。
- **分頁職責分明（3 → 4 個分頁）**：**薪資·統計**分頁集中結算摘要（新增發薪日 D-day 徽章）、目標進度條、統計摘要、最近6個月比較、工時搜尋、逐項明細、各地點彙總、每週週休津貼表。新增的**掃描**分頁集中照片拍攝·選擇、裝置端 OCR·可選 Gemini API、剪貼簿·分享文字自動填入。**設定**分頁放置工作地點、範本、出退勤計時、**匯出·備份**、OCR（Gemini API 金鑰）、主題、Liquid Glass、5 種圖示、更新與應用資訊。分享文字與剪貼簿偵測橫幅現在在掃描分頁開啟。
- **照片 EXIF 旋轉校正 + OOM 防護（`PhotoOrientation`、`decodeScanBitmap`）**：直式拍攝的薪資單照片像素為橫向、僅靠 EXIF Orientation（1~8）站立的，以前會以 90° 倒向進入 OCR。現在先把方向套用到像素再做預覽與 OCR；遇到 `OutOfMemoryError` 時將取樣加倍重試，仍不足則提示照片錯誤而不閃退。
- **OCR 健壯性**：`LocalOcr` 對複製到裝置的 `tessdata` 除大小外也核對 **SHA-256**，損壞檔案會重新複製復原。`GeminiOcr` 會剔除貼上帶來的空白、換行、BOM、零寬字元（`stripKeyNoise`），以韓文說明連線/回應逾時與斷網，並在遮蓋金鑰（`redact`）後附上 401·403·429 的伺服器說明。OCR 結果確認視窗可用**按鈕式時間選擇器直接修正讀取到的工時**並儲存為範本。
- **驗證**：JVM 單元測試 **1,657/1,657 通過** — 一頁日曆原始碼契約（4 分頁·超薄頂列·選取外框·加權網格列·移除的卡片）、各分頁項目遷移、`PhotoOrientation` 全 8 方向旋轉·翻轉、EXIF·OOM 防護、`tessdata` SHA-256 驗證、`GeminiOcr` 金鑰清理·逾時·403 說明、結果視窗時間選擇器、版本與 2 個權限、6 語言 README·CHANGELOG·版本說明。
- **實機未驗證**：360dp 窄螢幕·平板橫向的一頁日曆版面與頂列觸控高度、6 週月的格子內容高度、EXIF 旋轉照片的實際 OCR 準確度、tessdata 重拷復原未在此建置環境（無 KVM）中實機驗證。

## v0.1.2 新功能

- **所有日期、時間輸入改為按鈕式日曆 / 時間滾輪選擇器（`DateTimeInput`、`DatePickerDialog` · `TimePickerDialog`）**：新增/修改班次的**日期、開始、結束**，新增/修改班次樣板的**開始、結束**，長按日曆日期的**快速複製**視窗的**複製日期**，以及**星期重複登記**視窗的**基準日期**，都不再手動輸入，而是顯示目前值的按鈕欄位。日期欄位顯示 `2026-12-26 (토)`（含星期），點擊開啟日曆（`DatePickerDialog`）；時間欄位顯示 `09:00`，點擊開啟 24 小時制時/分滾輪（`TimePickerDialog`，`is24HourView=true`）。日期欄位帶日曆圖示，時間欄位帶時鐘圖示，並沿用隨淺色/深色主題變化的不透明調色盤。
- **儲存格式與舊資料不變**：選擇器以目前值開啟；為空或無效時以今天 / `09:00`·`15:00` 作為預設值。選擇結果按原有格式（`YYYY-MM-DD`、`HH:MM`）寫回，仍可讀取 `2026.12.26`、`9시`、`0900` 等舊輸入以及帶星期的顯示文字。修改班次時更改日期，工作地點、時間、休息、備註與缺勤標記都會保留。
- **任何地方都能直接 [수정]（修改）**：日期詳情中的班次列、**班次紀錄搜尋（`ShiftSearch`）**結果列、**每週週休津貼（`WeeklyAudit`）**表的每一週（醒目的 `이 주 근무 수정` 按鈕，點擊週列或日曆週標籤會列出該週的班次，每筆都有 `[수정]`/`[삭제]`）以及**班次樣板列表**都加上了醒目的 `[수정]` 按鈕；工作地點列表的 `[수정]` 也做了強調。修改視窗的儲存按鈕顯示為 `수정 저장`，樣板可立即修改（缺勤在班次修改視窗的 `결근` 開關中修改，週休除外在工作地點修改視窗中修改）。
- **選擇器生命週期**：同一時間只開啟一個選擇器；開啟其他對話框、切換主題或離開頁面時會關閉已開啟的選擇器，避免視窗洩漏或對話框重疊。
- **驗證**：JVM 單元測試 **1,610/1,610 通過** — `DateTimeInput` 日期/時間轉換（星期顯示、無效值、閏年、`24:00`、跨午夜、預設值）、選擇器原始碼契約（`DatePickerDialog`、24 小時 `TimePickerDialog`、滾輪主題、剩餘直接輸入 0 處、生命週期清理）、各畫面的 `[수정]` 按鈕與 `수정 저장` 標籤、淺色/深色樣式與對比度，以及 6 種語言 README、CHANGELOG、版本說明。
- **未在實機驗證**：實機上的日曆/時間滾輪渲染與觸感、深色主題選擇器配色、360 dp 窄螢幕上的選擇器按鈕配置，在本建置環境（無 KVM）中未做執行驗證。

## v0.1.1 新功能
- **直接在照片裡讀字——裝置端 OCR（`LocalOcr`、`OcrSpec`）**：在 `[근무지 · 설정] → DOCUMENT SCAN` 附加薪資單或勞動契約照片並按下 `[사진 글자 읽기 (기기 안)]`，由 **Tesseract4Android 4.9.0**（Tesseract 5.5.1 · Leptonica 1.85.0）與官方 `tesseract-ocr/tessdata_fast` 的**韓文（`kor`）+ 英文（`eng`）**模型辨識文字。語言資料（1,677,415 + 4,113,088 ≈ 5.5 MB）與 JNI 函式庫（`arm64-v8a`、`armeabi-v7a`）內建於 APK，**第一次即可離線、免費**使用，照片不會離開裝置。APK 由約 0.58 MB 增至約 9.7 MB。
- **可選用的本人 Gemini API 金鑰 OCR（`GeminiOcr`、`OcrPrefs`、設定 `OCR` 卡片）**：預設關閉。在 `OCR` 卡片可用密碼輸入框輸入、儲存、刪除本人的 **Gemini API 金鑰**；只有儲存金鑰後照片辨識畫面才會出現 `[Gemini API로 읽기]`。按下後先顯示「照片將傳送至 Google 伺服器」的確認視窗，再送往 `gemini-2.5-flash`（`generativelanguage.googleapis.com`）——金鑰只透過 `x-goog-api-key` 標頭傳送，不放入 URL 與請求主體——使用量與費用計入你自己的金鑰。
- **金鑰不外露**：金鑰只存在應用程式私有的 `SharedPreferences`（`paycal_secret`），不寫入備份 JSON、還原驗證、應用資訊卡、更新檢查、日誌或分享；畫面只顯示末 4 碼（`••••abcd`），錯誤訊息也會遮除金鑰（`redact`）。應用程式程式碼、倉庫、APK 中沒有任何硬編碼的 API 金鑰。
- **OCR → 預覽 → 套用**：辨識文字整理後（`OcrSpec.sanitizeOcrText`）直接交給 `DocumentParser`，在原有的**不透明預覽·確認對話框**中修改並按下 `[반영]` 才會儲存；解析不到項目時把辨識文字填入貼上編輯框。OCR 結果提示（`ocrStatus`）在旋轉螢幕後仍保留。
- **權限不變**：仍為 **2 個權限** `INTERNET`、`REQUEST_INSTALL_PACKAGES`（裝置端 OCR 不需權限，Gemini 模式沿用 `INTERNET`）。清單僅新增 `android:extractNativeLibs="true"`。
- **驗證**：JVM 單元測試 **1,538/1,538 通過**——內建 `tessdata`/`classes.jar` 的大小與 SHA-256 與官方檔案一致、2 個 ABI × 4 個 `.so`、`build.sh` 打包、`ocrScale`、`sanitizeOcrText`、OCR 文字 → `DocumentParser`、Gemini 金鑰規則/遮蔽/`redact`、請求主體與回應/錯誤解析、本機 HTTP 往返（金鑰僅走標頭、不在 URL/主體、伺服器回顯也會被遮蔽、無金鑰不呼叫）、備份/應用資訊/更新/日誌不引用金鑰、倉庫硬編碼金鑰 0 筆，以及 6 種語言 README、CHANGELOG、版本說明、`docs/OCR_DECISION.md`。
- **真機未驗證**：真機上的 Tesseract 韓文辨識準確度、速度、記憶體、原生崩潰情況，Gemini API 實際呼叫（需要本人金鑰），以及設定 OCR 卡片與進度提示的畫面渲染，未在本建置環境（無 KVM）中執行驗證。

## v0.1.0 新功能

- **設定頁應用資訊卡（`AppFacts`、`buildAppInfoCard`）**：在 `[근무지 · 설정]` 最下方的 `ABOUT` 區塊用一行徽章顯示**版本 `v0.1.0`、權限 2 個與已儲存的工作地點/工時/範本數量**（例：`v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개`，360dp 窄螢幕自動換行），下方說明各權限用途（`INTERNET(GitHub 最新版本檢查) · REQUEST_INSTALL_PACKAGES(更新安裝畫面)`）與裝置內紀錄摘要。`AppFacts.PERMISSIONS` 在測試中與清單宣告順序對照。
- **在 EXPORT 卡片保留 SAF 匯出成功提示（`exportNotice`）**：透過系統檔案選擇器儲存 JSON 備份或 CSV 薪資單後，綠色提示「파일로 저장했습니다」會顯示位元組數 · 工作地點 · 工時 · 範本數量（CSV 為工時件數），旋轉/重建後仍保留，還原備份後自動清除。
- **v0.1.0 綜合回歸稽核（重現 + 回歸測試）**
  - `AppUpdater`：略過 HTML 註解（`<!-- … -->`）、宣告（`<!DOCTYPE …>`）、處理指令（`<?…?>`）；只在引號外尋找元素結束 `>`；以增量方式線性判斷 canonical（1.5MB 標籤長串、2MB 註解、2MB 標記、未閉合引號 `>` 重複均 <2 秒）；掃描預算在標籤中間截斷時絕不返回碎片標籤；`\u` 僅接受 4 位十六進位（拒絕正負號）；`cleanupStaleApks` 只清理 `PayCal-` 前綴檔案（保留其他應用程式的 APK/`.part`/`.sha256`）。
  - `BackupValidator`/`PayStore`：`exportedAt` ISO-8601 位移與小數秒、僅頂層成員、相容舊日期值、巢狀 64/65、孤立代理、DEL、U+FFFE/U+FFFF 與 BOM。
  - 計算邊界：已刪除工作地點、月邊界週（11/30~12/6）與跨年週（12/28~1/3）週休、0 元月、目標飽和、閏年、5 人以上週 45h 與平日 16:00~02:00 疊加加成。介面：`rethemeOpenDialog` 草稿保留、SAF 殘留清理、`onDestroy`、360~599dp、WCAG 文字 4.5:1 30 對/非文字 3:1 7 對。
- **JVM 檢查 1,496 項**（v0.0.9 1,448 項 + v0.1.0 48 項）：AppFacts、應用資訊卡、`exportNotice` 原始碼、註解/DOCTYPE/PI/引號內 `>` 8 種頁面 ×1~24 位元組分塊、所有預算截斷碎片為 0、對抗頁面 <2 秒、嚴格 `\u`、`PayCal-` 前綴清理、exportedAt/代理/BOM、計算邊界、360~599dp、WCAG、6 種語言 README（v0.1.0 節、versionCode 10、`PayCal-0.1.2.apk`）。
- 未在實機驗證：應用資訊卡徽章與權限說明、旋轉後保留且還原時清除的「파일로 저장했습니다」提示、真實 GitHub HTML 處理（註解、引號內 `>`）僅透過 JVM 純 Java 測試與原始碼連接驗證。

## v0.0.9 新功能

- **搜尋結果彙總一行徽章（`ShiftSearch`）**：薪資·統計 `SEARCH` 卡片有結果時，以一行徽章顯示件數·時間·稅前估算額（`검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일`），下方一行參考說明：`세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외 · 최저임금 2026년 10,320원`（跨年時同時顯示 2027 年 10,700 元）。估算只把命中的工時依工作地點·日期分組，使用與 `PayCalculator` 每日金額（基本工資 + 5 人以上加成）相同的公式；工作地點已刪除的記錄以 0 元計。
- **備份 JSON `exportedAt` 中繼資料（`PayStore.exportedAtNow`/`exportedAtLabel`, `BackupValidator`）**：備份的 `exportedAt` 由只有日期改為含時區偏移與秒的 ISO-8601（`2026-12-26T07:45:12+09:00`），還原檢查摘要顯示 `내보낸 시각: 2026-12-26 07:45`。舊 v1 備份（只寫日期或沒有 `exportedAt`）照樣檢查·還原；只讀取最上層 `exportedAt`。
- **最終深度稽核 — 修正**
  - `AppUpdater.tagFromHtml`：`rel="canonical"` 在 `href` 之後時，往前回溯 300 字元會把前面的舊版本連結（v0.0.1 等）當成 canonical → 改為從 canonical `rel` 所在元素的 `<` 讀到 `rel` 後 400 字元。
  - `AppUpdater.parseSha256Text`：以 64 位 hex 開頭但缺少分隔符的行（65 位以上 hex·`0x…`·`hex:檔案`）會被靜默略過並回傳另一有效行的雜湊 → 只要存在損壞的雜湊行就拒絕。
  - `AppUpdater.cleanupStaleApks`：不再刪除符號連結。以測試固定 `SingleFlight` 狀態與 `isDownloadInFlight()` 保護。
  - `Json.quote` · `PayStore.cleanText`/`encode`：XML 1.0 不允許的 U+FFFE·U+FFFF 與 DEL 改為清理/跳脫，`encode` 對所有文字欄位執行 `cleanText`，重新編碼維持冪等。
  - `ShiftSearch.haystack`：搜尋目標被搜尋詞整理限制在前 80 字元，導致 80 字之後的備註·名稱搜不到 → 改用不限長度的 `normalizeText`。
  - `MainActivity`：SAF 只剩類型而返回時（`onResume`）、結束（`isFinishing`）與重建時清理殘留的待匯出檔案（`pending_export.txt`，含薪資資料）；深色/淺色切換時 JSON 貼上·文件貼上·快速複製對話框保留已輸入的文字·日期；編輯草稿的備註限制 64KB；`onDestroy` 先解除對話框關閉監聽。
- **JVM 檢查 1,448 項**（v0.0.8 1,380 項 + v0.0.9 68 項）：搜尋結果稅前估算（休假日·加班·夜間 5 人以上、已刪除工作地點 0 元、跨年最低工資）、haystack 80 字上限移除、exportedAt（新格式·舊 v1·缺少·數字·巢狀）、canonical href 後 rel、`.sha256` 嚴格格式、巢狀 64/65·20,000、符號連結、SingleFlight、U+FFFE/U+FFFF/DEL·12,000 冪等、刪除的工作地點、月邊界週（11/30~12/6）、跨年週（12/28~1/3）、閏年 2028、0 分鐘月、目標 Long.MAX_VALUE、5 人以上重複加成邊界、MainActivity 原始碼、360~599dp、WCAG 30+7 對、6 種語言 README 結構。
- 未在實機驗證：v0.0.9 的搜尋徽章·說明、`exportedAt` 摘要、切換主題時保留對話框草稿與 SAF 殘留清理僅透過 JVM 純 Java 測試與原始碼連接驗證。

## v0.0.8 新功能

- **工時記錄快速搜尋（`ShiftSearch.java`）**：在工資·統計 `SUMMARY`（最近6個月卡片下方）加入 `SEARCH` 卡，可依**工作地點名稱·備註·日期**尋找目前**結算期間（結算月）**的工時。遵循結算畫面的工作地點篩選，排除期間外的工時。支援 Unicode NFC、忽略大小寫、空白分詞 AND（`카페 대타`），可搜尋 `결근`，工作地點已刪除的記錄顯示為 `알 수 없는 근무지`。點選結果列（`12/7 (월) 09:00~15:00 · 6시간 · 대타 근무`）開啟當天詳情，上方顯示 `검색 결과 2건 · 12시간 · 2일` 摘要。搜尋詞在**旋轉·重建後保持**（`shiftQuery`，上限 2,000 字元），輸入時只重繪卡片內結果（含 `검색어 지우기` 按鈕）。
- **備份·結算檔名帶日期時間（`PayStore.backupFileName` / `summaryFileName`）**：JSON 備份 `PayCal-backup-YYYYMMDD-HHmm.json`，CSV 薪資明細 `PayCal-summary-YYYY-MM.csv`。
- **深度審計修正**
  - `BackupValidator` · `Json.stripLeadingBom`：前導空白後帶 BOM（`" \uFEFF{...}"`）的備份 decode 可讀而校驗拒絕的問題已修正（僅空白/BOM 的輸入被拒絕）。備份只讀取**頂層成員**（`{"meta":{"app":"OtherApp","shifts":[…]}}` 不會被誤讀），清理孤立代理項·控制字元，12,000 筆往返逐位元組一致。
  - `AppUpdater`：`.sha256` 換行後 BOM 可接受；canonical 判定支援大小寫·空格·無引號，並排除 `data-rel`·`canonicalize` 誤判。新增 `cleanupStaleApks` 清理舊 APK·`.part`·殘留 `.apk.sha256`（下載中略過），無有效 SHA 記錄的待裝 APK 不再提供安裝而是刪除。
  - `RecentMonths`：已刪除工作地點的工時不再計入年度「記錄 N 個月」，僅含上一年最後一週週休的年份不再顯示「無記錄」（`annualHasRecord`）。`PayStats` 年度加權最低工資排除結果外工作地點的工時。
  - `MainActivity`：夜間/日間切換時不再只關閉已開啟的對話框，而是以相同日期·輸入內容·文案立即依新配色重繪（`rethemeOpenDialog`）。
- **JVM 檢查 1,380 項**（v0.0.7 1,295 項 + v0.0.8 85 項）：ShiftSearch（NFC·大小寫·AND·日期·`결근`·篩選·期間邊界·刪除的工作地點·空搜尋詞·5,000筆效能）、檔名、巢狀 meta 備份、空白後 BOM、孤立代理項、12,000 筆往返、`.sha256` BOM、canonical 大小寫/屬性邊界、1~24 位元組分塊、`cleanupStaleApks`、RecentMonths 年度歸屬·0 元月·12 個月視窗、PayStats 加權、WeeklyAudit 無時薪/關閉/空期間、GoalProgress 0 元目標、PaydayCountdown 月末/閏日、MainActivity 搜尋/主題切換/重建原始碼、360~599dp、WCAG、6 種語言 README 結構。

## v0.0.8 新功能

- v0.0.8 的工時記錄搜尋卡片（輸入·焦點·點選結果）、旋轉後保留搜尋詞、夜間/日間切換時重繪已開啟的對話框、`cache/updates` 清理僅透過 JVM 純 Java 測試與原始碼連接驗證，未在實機畫面執行驗證。


- **最近6個月比較 · 年度累計迷你卡（`RecentMonths.java`）**：在工資·統計 `SUMMARY` 區塊的結算摘要下方以小卡顯示最近6個月（沿用結算開始日·工作地點篩選）的每月工時·實發金額、與上月相比的增減（`+N원`/`-N원`）、月平均·最高月，以及基準年度 1/1~12/31 的年度累計（實發·工時·有紀錄月數）。結算文字加入 `[최근 6개월 추이 · YYYY년 M월~M월]` 區塊，CSV 加入 `최근 6개월 비교` 表與 `YYYY년 누적` 列。
- **工作地點狀態徽章（`Workplace.statusBadges`）**：`BY WORKPLACE` 每列以 `3.3% 공제 · 5인 이상 · 주휴 적용` 形式一行顯示扣款方式·5人以上與否·週休津貼是否適用。
- **深度審計修正**
  - `AppUpdater.readHtmlTag`：以 KMP 尋找重疊前綴（`/releases/releases/tag/…`），把複製整頁 HTML（O(n²)）改為最近 1024 位元組環（線性時間），超過 96 字元的標籤直接丟棄，`rel` 在 `href` 之後的 canonical 也能優先辨識。`parseReleaseJson` 限制巢狀 64 層並防禦 `StackOverflowError`；`parseSha256File("")` 回傳 null。
  - `PayStore.decode`：8,000 筆重複·空 id 也線性解碼（`IdAllocator`），`PayData.newId` 改為以 HashSet 為主的線性查找；`encode` 正規化跨午夜時間，使解碼後再編碼位元組一致。
  - `PayStats`：低於最低工資 1 元（10,319）曾因四捨五入顯示 `100% · -1원`，現改為 `99% · -1원`。
  - `MainActivity`：`onDestroy` 清除 `main` 中所有待處理回呼；無法開啟儲存檔案選擇器或全新啟動時清理殘留的 `cacheDir/pending_export.txt`。
- **JVM 檢查 1,380 項**（v0.0.6 1,237 項 + v0.0.7 58 項）：readHtmlTag 1~48 位元組分塊·重疊前綴·96 字元上限·2MB 密集線性時間，JSON 64/65 層·20萬層，空 sha256 檔案，8,000 重複 id，最大規模自備份（12,000 筆）·2,000,000 字元/4MB 邊界，ShiftPlanner 5,000 筆，閏年 2/29·跨年元旦·拆分缺勤·休息日+夜間疊加·最低工資 10,319/10,320/10,321 邊界，RecentMonths 6個月·年度·篩選，文字/CSV 區塊，狀態徽章，onDestroy/重建保留/SAF 復原原始碼，360~599dp 卡片文字寬度，WCAG 對比，6 種語言 README 結構。
## v0.0.6 新功能

- **範本一鍵新增整理（`ShiftPlanner.addTemplate`）**：日期詳情卡片新增「用範本新增到此日」標籤列，一鍵將儲存的範本新增到所選日期。同一日期·工作地·時間已有記錄時略過（連點不再重複新增）；範本無工作地時使用所選工作地，其次第一項。
- **備份/還原詳細摘要卡（`BackupValidator.Result.summaryText`）**：還原完成後用一張卡顯示工作地·工作·範本數量、略過項（非物件·日期錯誤）、修正項（重複 id·控制字元/半表情·越界時間·數字·BOM）與參考（未知工作地·加入預設值）。
- **月度週休合計徽章（`WeeklyAudit.Summary.totalsLine`）**：在 `WEEKLY ALLOWANCE` 頂部顯示一行徽章，匯出文字 `[주별 주휴]` 下也加入同一行，週標籤同時顯示機會與損失的週休津貼。
- **深度稽核修正**
  - `AppUpdater.readHtmlTag`（新增）：修正 200 HTML 更新回退在 2MB 上限處回傳被截斷標籤（如 `v0.0.`）的問題；按位元組增量掃描，支援任意分塊（1 位元組~8KB）與上限截斷，並優先 `rel="canonical"`。
  - 拒絕 `prerelease:true`·`draft:true` 發佈（改用網頁重新導向回退）；`fallbackRelease` 也拒絕 `-beta` 等預發佈標籤；`pendingState` 再次檢查檔名規則。
  - `WeeklyAudit.Week.hint` 依機會+損失之合比較；同一天兩筆拆分班次缺勤只顯示「缺勤 1 天」。
  - SAF 待儲存文字改存快取檔案而非 Bundle（5,000 筆 JSON 660KB），遺失時明確提示失敗。
  - `DocumentParser`：支援 `시업 09:00 종업 18:00` 等上下班時間格式、工作地名稱後的 `|` 分隔符、`월 급여액:` 標籤。
- **JVM 檢查 1,237 項**（v0.0.5 1,141 項 + v0.0.6 96 項）：readHtmlTag 13 種分塊與上限截斷、prerelease/draft 拒絕（本機 HTTP）、pendingState、閏年 2 月結算、31→28/29 發薪日鉗制、跨年週休津貼邊界、5 人以上重疊加成 7 種、PayStats 跨年加權、5,000 筆往返（≤5 秒·<1MB）、還原摘要計數、合約時間格式·誤報防護·10 萬字元邊界、360~599dp 文字寬度與追加 WCAG 對比。

## v0.0.5 新功能

- **每週週休津貼明細 · 漏損檢查（`WeeklyAudit.java`）**：對結算期間每一週（週一至週日），說明是否領到週休津貼、**距 15 小時還差幾分鐘**、在該工作地點**多做就能領到的週休津貼**（`14 小時 54 分 · 距 15 小時差 6 分 · 週休機會 30,960 韓元`）、**因缺勤損失的週休**（16 小時全勤本應得 33,024 韓元）、**因關閉週休設定損失的週休**（20 小時為 41,280 韓元）、時薪為 0、沒有班次的週次。顯示於薪資·統計 `WEEKLY ALLOWANCE` 頂端的 `주휴 누수 점검` 提示框與每週列下方說明、日曆 `WEEKS` 週次標籤與當月漏損摘要、結算文字的 `[주별 주휴]` 區塊，以及 CSV 每週表的 `판정` 欄。同一週有多個工作地點時，機會金額不累加，取最接近的一處。**沒有班次的週次不再顯示紅色 `개근 X`**，而是 `—`；15 小時達標但週休關閉的週次也會顯示原因。
- **長按日曆日期 → 快速複製到其他日期（`ShiftPlanner.copyDay`）**：長按有班次的日期，把當天全部班次（工作地點·時間·休息·缺勤·備註）用**明天 · 後天 · 3 天後 · 下週同星期 · 2 週後**快捷標籤或日期輸入複製到所選日期；目標日已有相同班次時跳過。
- **深度稽核問題修正**
  - `PayStats`：選擇工作地點篩選時平均時薪·工時·最低工資按篩選計算，**週休津貼占比卻按全部計算**的不一致。
  - `WeekSummary.allowance`：30 個工作地點 × 每週 40 小時 × 時薪上限 1 千萬韓元（每週合計 24 億）溢位 int 變負數 → `long`。
  - `AppUpdater` 預發布 SemVer：`beta.10` 被排在 `beta.2` 之前的字串比較 → 按 SemVer 2.0.0 §11 修正。
  - `.sha256` 嚴格驗證（`parseSha256Text`/`parseSha256File`）：拒絕 63/65 位、兩個不同雜湊、夾在文字中或檔名位置的雜湊；200 HTML 回退優先 canonical 連結，並在超過 512KB（最大 2MB）的頁面中找標籤。
  - 深層巢狀 JSON（`[[[[…`）造成 `StackOverflowError` → 64 層上限拒絕；20,000 項巨大陣列不拋例外只警告。
  - 還原字串去除控制字元·DEL（保留定位字元·換行），孤立代理項 → U+FFFD；重複 id 保留第一項、其餘分配新 id；`endMin < startMin` 按跨午夜 +1440 修正。
  - `MainActivity`：同時只保留一個對話框（`activateDialog`）、自動更新提示等其他視窗關閉後再彈、`onDestroy` 移除計時器並關閉對話框、計時 tick 加 `alive()` 守衛、夜間模式切換時重繪對話框、**畫面重建後恢復所選日期詳情 · 班次編輯輸入框**、清除消失的篩選、數字溢位上限飽和、儲存上限與 `PayStore` 一致。
  - `DocumentParser` · `ScanIntake`：100,000 字邊界與 90 字橫幅裁剪不再切開 emoji；去掉工作地點名兩端引號·括號。
  - WCAG：10 種文字 × 5 種背景（淺色·深色）≥ 4.5:1、9 對色調容器 ≥ 4.5:1、6 對非文字 ≥ 3:1，以及 360~599dp 日曆格預算均由回歸測試固定。
- **JVM 檢查 1,141 項**（v0.0.4 1,009 項 + v0.0.5 132 項）：WeeklyAudit 全部狀態·機會/漏損規則·跨年 5 週·缺勤+遲到·899/900 分邊界、PayStats 篩選、copyDay、JSON 巢狀·控制字元·重複 id·跨午夜·巨大陣列、emoji 安全、SemVer·SHA-256 嚴格驗證·800KB HTML 回退（本機 HTTP 伺服器）、WCAG 100 對、360~599dp 日曆、6 種語言 README。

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

## 文件掃描 · 照片 OCR · 自動填入（v0.1.1）
- **裝置端 OCR（Tesseract 韓文+英文，預設）**：附加照片後按下 `[사진 글자 읽기 (기기 안)]`，APK 內建的 Tesseract4Android 4.9.0（Tesseract 5.5.1 · Leptonica 1.85.0）與官方 `tessdata_fast` 的 `kor`·`eng` 模型（約 5.5 MB）離線辨識文字。支援 ABI 為 `arm64-v8a`·`armeabi-v7a`，照片不會離開裝置。首次使用時把 assets 中的語言資料複製到應用程式私有目錄（`filesDir/ocr/tessdata/`）。（[docs/OCR_DECISION.md](docs/OCR_DECISION.md)）
- **可選用的本人 Gemini API 金鑰 OCR（預設關閉）**：在 `[근무지 · 설정] → OCR` 卡片輸入·儲存·刪除本人的 Gemini API 金鑰。只有儲存金鑰後照片辨識畫面才出現 `[Gemini API로 읽기]`，按下後先確認「照片將傳送到 Google Gemini API（`gemini-2.5-flash`）」。金鑰只存在應用程式私有 `SharedPreferences`（`paycal_secret`），不寫入備份 JSON、應用資訊、更新、日誌或分享，畫面只顯示末 4 碼。應用程式程式碼、倉庫、APK 中沒有硬編碼的 API 金鑰。
- **照片照舊只存在應用程式內**：`사진 촬영`（`ACTION_IMAGE_CAPTURE` + 應用程式私有 `ScanProvider`）/ `사진 선택`（`ACTION_OPEN_DOCUMENT`）只把照片保存在應用程式內；不使用 OCR 的路徑不會外傳。
- **保留裝置文字擷取·剪貼簿·分享輔助路徑**：用裝置內建文字擷取（三星文字擷取、OPPO/ColorOS 智慧文字、Google Lens、iPhone 實況文字）複製的文件文字會被剪貼簿自動偵測，解析器讀到 2 個以上不同項目時顯示摘要橫幅與 `[복사한 글자로 자동 기입]`。從其他應用程式分享文字並選擇 PayCal（`ACTION_SEND text/plain`）會直接開啟貼上視窗，不需額外權限。
- **韓文解析器**（`DocumentParser.java`）：讀取公司名稱、時薪、月薪、基本工資、週休津貼、加班/夜間/假日津貼、餐費、國民年金/健康保險/長期療養/僱用保險、所得稅/地方所得稅/3.3%、扣除合計、實領金額、工作時間（含跨午夜）、工作日、休息時間、發薪日、結算起始日、5 人以上與否。處理 OCR 誤認（`O/o→0`、`I/l/|→1`）、`10, 320` 逗號空格、缺少 `원`、定位字元·換行、2027 年契約措辭、區分 `2027년 최저시급 10,700원` 提示與實際時薪、`정산 기간: 매월 25일~...`、單行 `근무요일: 월~금 09:00~15:00`。
- **確認後再套用**：OCR 結果整理後直接交給 `DocumentParser`，在**不透明預覽·確認對話框**中修改並按下 `[반영]` 才儲存。解析不到值時把辨識文字填入貼上編輯框。文件中沒有的值不猜測；只有月薪時按 `月薪 ÷ 209 小時` 反算並說明。薪資單餐費可能是月合計時會提示。
- **真機未驗證**：真機上的 Tesseract 韓文辨識準確度、速度、記憶體、原生崩潰與 Gemini API 實際呼叫未在本建置環境（無 KVM）驗證；JVM 測試只涵蓋內建檔案雜湊、前處理、請求/回應解析、金鑰不外露與原始碼連接。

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

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.3.7.apk` 與 `PayCal-0.3.7.apk.sha256`
- 版本說明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md)
- 安裝前請驗證 SHA-256。簽章：僅 APK Signature Scheme v3（minSdk 28）。
- 應用程式內 `[근무지 · 설정] → 앱 업데이트` 會檢查 GitHub `WaraGe/PayCal`，驗證 SHA-256 後才開啟安裝畫面。

## 權限與隱私

- 僅宣告 **2 個權限**：`INTERNET`（更新檢查）與 `REQUEST_INSTALL_PACKAGES`（開啟更新安裝畫面）。
- 不要求儲存、定位、聯絡人、相機權限。照片僅透過系統選擇器（`ACTION_OPEN_DOCUMENT`）或應用程式私人暫存檔（`ScanProvider`，`cache/scans/capture.jpg`）處理，不會外傳（下方可選 Gemini API 模式除外）。
- 所有紀錄與設定只存在本機（`SharedPreferences`）；備份 JSON 僅透過你自己匯出的檔案/文字傳遞。
- **照片 OCR 與 Gemini API 金鑰（選用）**：裝置端 OCR 完全離線，不外傳照片。只有儲存本人的 Gemini API 金鑰並按下 `[Gemini API로 읽기]`（經確認視窗）時照片才會傳送到 Google Gemini API，並使用本人金鑰的用量與計費。金鑰只存在應用程式私有 `SharedPreferences`（`paycal_secret`），不寫入備份 JSON、應用資訊、更新、日誌或分享，應用程式程式碼/倉庫/APK 中沒有硬編碼金鑰。

## 建置與測試

需求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。無需 Gradle。

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（2,422 項檢查）
```

簽章（僅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.3.7.apk paycal-unsigned.apk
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
  MainActivity.java         4 分頁 Liquid Glass 介面（日曆 · 薪資/統計 · 掃描 · 設定）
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
  WeeklyAudit.java         每週週休津貼明細·漏損檢查（不足時間·機會·缺勤/關閉損失）（純 Java，v0.0.5）
  RecentMonths.java        近6個月比較與年度累計摘要（平均·最高月·累計）(純 Java, v0.0.7)
  ShiftSearch.java        結算期間工時記錄快速搜尋（工作地點·備註·日期，NFC·AND·稅前估算徽章）(純 Java, v0.0.8/v0.0.9)
  AppFacts.java            應用資訊卡用的版本·權限·已儲存紀錄數摘要 (純 Java, v0.1.0)
  RestoreDelta.java        JSON 備份還原完成摘要 — 與還原前本機·上次 JSON 備份的數量及內容指紋差異 (純 Java, v0.2.1/v0.2.2)
  ShiftPlanner.java        複製上週同星期·複製到其他日期(copyDay)·依星期重複登錄（純 Java）
  ScanIntake.java          剪貼簿文件偵測·摘要（純 Java）
  CalendarGrid.java        月曆格（公休日、今天、班次標籤）
  Json.java / PayStore.java            JSON 備份/還原、儲存、CSV 薪資明細
  DocumentParser.java      韓文薪資單/契約文字解析器（純 Java）
  OcrSpec.java             OCR 規格、內建檔案雜湊、縮放與文字整理（純 Java, v0.1.1）
  LocalOcr.java            裝置端 Tesseract OCR 封裝（複製 assets/tessdata、TessBaseAPI）
  OcrPrefs.java            使用者本人 Gemini API 金鑰的僅應用私有儲存（paycal_secret）
  GeminiOcr.java           可選 Gemini API OCR 請求/回應與金鑰遮蔽（純 Java, v0.1.1）
  DateTimeInput.java       日期·時間選擇器值轉換（星期標籤·ISO·HH:MM·預設值·無效值防護）（純 Java, v0.1.2）
  PhotoOrientation.java    照片 EXIF 方向（1~8）旋轉·翻轉·橫豎互換規則（純 Java, v0.1.3）
  SafePrefs.java           SharedPreferences getAll() 型別安全讀取（純 Java, v0.1.4）
  ScanProvider.java        相機拍攝用應用程式私人 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   應用程式內更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 種可選啟動圖示
res/                       values(-night) colors/styles、向量圖示、5 套 mipmap 圖示
assets/tessdata/           번들 OCR 언어 데이터 kor·eng (tessdata_fast, Apache-2.0)
libs/tesseract4android/   Tesseract4Android 4.9.0 classes.jar + arm64-v8a·armeabi-v7a JNI .so
tests/                     PayCalTest.java + run-tests.sh（2,422 項檢查）
tools/make_icons.py        產生 5 種圖示（PIL）
docs/SOURCES.md            官方來源、公休日表、競品基準
docs/OCR_DECISION.md       OCR 決定：v0.1.1 採用裝置端 Tesseract 的依據、檔案雜湊、可選 Gemini API 金鑰模式
docs/releases/v0.2.2.md    v0.2.2 版本說明（剩餘 TOCTOU·HTML5 數值參考·ASCII 大小寫·SHA-256 備份指紋）
docs/releases/v0.2.1.md    v0.2.1 版本說明（碼點標籤預算·MAX_AT_MS·C1·O_NOFOLLOW·還原摘要）
docs/releases/v0.1.4.md    v0.1.4 版本說明（HTML5 空註解·SafePrefs 型別安全·6 週月份儲存格預算·班次複製）
docs/releases/v0.1.3.md    v0.1.3 版本說明（一頁日曆·4 分頁，EXIF 旋轉校正·OCR 穩健性）
docs/releases/v0.1.2.md    v0.1.2 版本說明（按鈕式日曆·時間滾輪選擇器、全畫面 [수정] 按鈕）
docs/releases/v0.1.1.md    v0.1.1 版本說明（裝置端韓文 OCR、本人 Gemini API 金鑰 OCR）
docs/releases/v0.0.7.md    v0.0.7 版本說明（v0.0.6 → v0.0.6.md, v0.0.5 → v0.0.5.md, v0.0.4 → v0.0.4.md）
docs/releases/v0.0.5.md    v0.0.5 版本說明（v0.0.4 → v0.0.4.md）
CHANGELOG.md               v0.2.1 變更紀錄
```

## v0.0.7 未驗證事項

- v0.0.7 的近6個月比較·年度累計迷你卡、工作地點狀態徽章、KMP/環形 HTML 掃描器、重複 id 線性解碼等變更僅透過 JVM 純 Java 測試與原始碼連接驗證，未在實機畫面執行驗證。


- v0.0.6 的日期詳情範本一鍵標籤、還原摘要卡、週休合計徽章、SAF 儲存時重建/結束復原僅透過 JVM 純 Java 測試、本機 HTTP 伺服器與原始碼連接驗證，未在實機畫面執行驗證。


- v0.0.5 的週休漏損提示框·週次標籤原因、長按日期複製視窗、同時一個對話框·重建時恢復所選日期/編輯輸入框、800KB HTML 回退僅透過 JVM 純 Java 測試、本機 HTTP 伺服器與原始碼連接驗證，未在實機畫面執行驗證。
- v0.0.4 的備份預檢提示（貼上·檔案）、工作地點篩選統計摘要、損壞 APK 刪除、200 HTML 更新回退僅透過 JVM 測試、本機 HTTP 伺服器與原始碼連接驗證，未在實機畫面執行驗證。
- 實機（OPPO Pad Mini OPD2515 等）或模擬器的畫面渲染與觸控行為未在此建置環境驗證（無 KVM）。僅驗證 1237 項 JVM 單元測試、建置與簽章。
- 360dp 日曆壓縮規則以數值（格 45.7dp、標籤文字餘裕 36.7dp）與原始碼檢查，但實際字型渲染與觸控區域需實機確認。較長公休日名稱在格內省略，完整名稱顯示於明細對話框。
- 剪貼簿自動偵測、文字分享 Intent（`ACTION_SEND`）與裝置內建文字擷取應用程式的組合未在實機執行驗證。
- v0.0.3 的目標進度條、休息助手即時更新、分享面板（`ACTION_SEND`）、檔案儲存視窗期間畫面重建的狀態保留僅以 JVM 計算與原始碼連結驗證，未在實機畫面執行驗證。
- 有意不包含應用程式內直接讀取照片的 OCR（採用裝置內建文字擷取複製·分享方式）。
- 2028 年以後的公休日與最低工資尚未公告，未納入（最低工資提示沿用 2027 年數值）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
