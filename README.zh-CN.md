# PayCal

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**工时 · 时薪 · 周休津贴日历** — 面向店铺与兼职的极简工资计算器（纯 Java Android 应用，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 图标">

PayCal 像 **Naver 日历一样清晰**的月历上记录班次，并按韩国 2026·2027 年最低工资、法定公休日、《劳动基准法》
的周休津贴（주휴수당）与加班/夜间/休息日加成、3.3% 或四大保险扣除，计算出预计实发工资。

当前版本：**v0.3.7**（`versionCode 37`）· 包名 `dev.warage.paycal` · 许可证 GPL-3.0-only

## 标签页与分区

| 标签 | 分区 | 作用 |
| --- | --- | --- |
| **캘린더（日历）** | 超薄顶栏（`< 2026년 12월 >` · `오늘` · `+`） · 一行摘要 · 全屏月历 | 像 Naver 日历一样**一屏只放月历**。**周日与公休日为红色**、**周六为蓝色**、**今天为实心圆**、**点选的日期带边框**。格内有公休日名称、带工作单位色条的班次标签（`6h`）与当日预计（`6.5만`）。月历上方只有一行：本月预计实发·工时·发薪日 D-day。**点日期 → 不透明日期详情**（每个班次 `[수정]`·`[삭제]`、`+ 근무 추가`、模板一键添加、星期重复登记、复制上周、今天则上班/下班）。**长按日期 → 快速复制到其他日期**。不滚动即可填满屏幕高度，平板横屏居中 720dp。 |
| **급여·통계（工资·统计）** | `SUMMARY` · `SEARCH` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` | 按结算月与工作单位筛选的结算摘要（税前·预计实发·扣除·发薪日 D-day·目标进度条·统计摘要）、最近6个月比较与年度累计、工时记录搜索（`[수정]` 直接修改）、逐项明细、按工作单位汇总、每周周休津贴表与周休漏损检查。 |
| **스캔（扫描）** | `SCAN` | 拍摄或选择工资单·劳动合同照片，**EXIF 旋转校正**后端侧 OCR（Tesseract 韩文+英文）·可选 Gemini API，在结果窗口用时间选择器修正工时并保存模板，剪贴板·分享文字自动填写。 |
| **설정（设置）** | `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `EXPORT · BACKUP` · `OCR` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` · `ABOUT` | 工作单位管理·模板·出退勤计时·CSV/文本/JSON 导出与备份/还原·本人 Gemini API 密钥（OCR 卡）·主题·Liquid Glass·5 种应用图标·更新·应用信息。 |

## v0.3.7 新功能

- **环比增减一行摘要 (`MonthCompare`)**：在工资·统计 `结算摘要` 卡片的“较上月”徽章下方显示 `지난달 대비 +124,500원 (+6.4%) · 연장 +2시간 · 특근 +1시간 · 근무 +1일`（实收、延長、特勤、出勤天数）。没有上月记录时显示 `지난달 기록 없음`，全部为 0 时显示 `지난달과 같음`（360dp 自动换行）。
- **问询草稿可选按日依据 (`DepositInquiry`)**：入账差额问询卡片新增紧凑开关 `[날짜 근거 포함]`（默认关闭）。开启后，将延長·夜间·特勤·公休日对应的日期按日最多 5 条（`12/19 연장 1시간 30분, 12/25 공휴일 특근 7시간`）以 `날짜별 근거: …` 行追加到问询文句中。
- **时薪·日薪·周薪·月薪换算 (`PayRate`)** — 自主基准发掘：`EXTRAS` 年薪·退职金卡片新增 `시급·일급·주급·월급 환산` 输入框，一行显示含周休时薪（时薪 × 1.2）、日薪（8 小时）、周薪（40 小时 + 周休 8 小时）、月换算（209 小时），输入月薪时同时换算标准时薪（月薪 ÷ 209 小时）。
- **安全·解析交叉审计**：`GeminiOcr.redact` 将引号内密钥值中转义的引号（`"password":"abc\"def"`）视为值的一部分，修复了其后内容泄露（转义 JSON 使用单独模式）。`YearSummary.availableYears` 按班次所属结算月的年份计算范围，修复了“上月 16 日~本月 15 日”预设与自定义起始日下 12 月班次落入下一年度年度视图的问题。`PayCalculator.DaySummary` 的当日延長·夜间时间在时薪制中也开始累计（按日问询依据的基础）。
- **验证**：JVM 单元测试 __TESTS__ 通过。发布说明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md) · APK `PayCal-0.3.7.apk` / `PayCal-0.3.7.apk.sha256`
- **未在实机验证**：环比一行换行、`[날짜 근거 포함]` 开关与问询预览·复制·分享、时薪换算输入与输出未在本构建环境（无 KVM）中执行验证。

## v0.3.6 新功能

- **年度工资·税金累计报告（`YearSummary`）**：工资·统计的 `PERIOD TOTALS` 卡片新增 **[最近 6 个月 | 年度] 切换**。选择年度后用 `‹ 2026年 ›` 箭头切换，汇总所选年份 1~12 月结算月：总工时、加班/夜班/特勤/公休时间、税前合计、**税金/四大保险/追加扣除**、实发合计、月均实发、**实际入账记录合计**。折叠的「查看年度明细（扣除项目·每月明细）」列出 12 个月，「复制年度摘要文本」「复制年度摘要 CSV」可复制保存。
- **按工作地点结算期间合计（`SplitPeriodTotals`）** — 自主基准发掘：各工作地点结算起始日·预设不同时（如咖啡店每月 1 日~月末、便利店上月 16 日~当月 15 日），用各工作地点自己的期间分别计算后汇总本月结算，可折叠查看；期间全部相同时与结算摘要 1 元不差。
- **交叉安全·解析器审计**：`GeminiOcr.redact` 现在也会遮盖下划线·连字符前缀的秘密键（`my_password=`、`self_token=`、`x-session-id:`、`access-token=`），分隔空白不再跨越换行吞掉下一行（`token\n= 值` 保持不变）；`AppUpdater.parseReleaseJson` 拒绝规范化后为空版本的标签（`"v"`、`"V"`）。
- **v0.3.5 代码修复**：缺勤扣除的工资上限改为按工作地点分别适用（无工资的工作地点不会借用其他地点的工资，`工资合计 − 缺勤扣除 = 税前合计` 始终精确），并修正 `PeriodTotals`·`RecentMonths` 在 1900 年边界把 1900 年 12 月也重复计出的问题。
- **验证**：JVM 单元测试 2,576/2,576 通过。发布说明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md) · APK `PayCal-0.3.6.apk` / `PayCal-0.3.6.apk.sha256`
- **未在真机验证**：[最近 6 个月 | 年度] 切换按钮·年份箭头点击、年度卡片与折叠明细的 360dp 换行、年度摘要文本/CSV 复制未在此构建环境（无 KVM）中运行验证。

## v0.3.5 新功能

- **入账差额确认礼貌问询草稿（`DepositInquiry`）**：在「预计工资单」的实际入账金额比较中，仅当有差额时（差额为 0 或未输入时隐藏）显示问询草稿预览和紧凑按钮「复制问询」「分享问询」，并附记录中的加班·夜班·特勤·公休日时间摘要与感谢语。
- **最近 6 个月总计·按工作地点累计摘要（`PeriodTotals`）**：工资·统计新增 `PERIOD TOTALS` 板块，显示总工时、加班/夜班/特勤/公休时间、税前/实发合计与月均实发；可折叠的「按工作地点查看累计」把各工作地点合计与「共同」追加支付/扣除分开，逐项相加与总计一致。
- **各扣除方式实发比较（`TaxCompare`）** — 自主基准发掘：工资单卡片内的折叠比较，并列显示同一应税金额在 3.3% 扣除、四大保险、无扣除下的实发金额。
- **交叉安全·解析器审计**：`AppUpdater.parseReleaseJson` 拒绝非字符串 `tag_name`/资源字段、非布尔 `prerelease`/`draft`（`"true"`·`1`）和 `1e999` 等 Infinity 数字；`Json`、`PayStore`、`BackupValidator`、`AppUpdater` 均以回归测试固定拒绝错误逗号语法（`{"a":1 "b":2}`、`{"a":1,}`、`{,}`）。
- **v0.3.4 代码修复**：修正 `NetTarget` 因 10 元截断阶梯漏掉最小税前金额及上限提示写成 10 亿的问题，以及仅有缺勤无工资时工资单缺勤扣除合计不一致的问题。
- **验证**：JVM 单元测试 2,548/2,548 通过。发布说明：[docs/releases/v0.3.5.md](docs/releases/v0.3.5.md) · APK `PayCal-0.3.5.apk` / `PayCal-0.3.5.apk.sha256`
- **未在真机验证**：问询草稿复制·分享与分享面板、累计摘要与按工作地点折叠的 360dp 换行、扣除方式比较折叠、按工资上限截断的缺勤扣除行在屏幕/PNG 上的渲染未在此构建环境（无 KVM）中运行验证。

## v0.3.4 新功能

- **即将到来的公共假期预览 · 固定休息日/年假余额一行摘要 (`HolidayPreview`)**: 日历标签上方新增紧凑卡片，显示 `고정 휴무 6일 중 4일 사용 (잔여 2일) · 연차 14일 남음 (연 15일)`（固定休息日已用/剩余、年假剩余）与 `다가오는 공휴일 · 1/1 신정 · D-5, 2/6 설날 · D-41`（今天起 60 天内最多 3 个公共假期，当天显示 `오늘`）。跨年、闰年计算准确，360dp 自动换行不截断。
- **四大输出物交叉一致（Golden）**: 以同一复杂月份（月薪 190 万·16:00~22:00·每月 6 次固定休息 + 12/25 公共假期特勤/加班/夜间/半天假 + 追加支付/扣款 + 餐补 + 上月 16 日结算预设 + 归档工作地 + 实际到账金额）用测试固定画面工资单文本（`Payslip.text`）、PNG 工资单（`PayslipImage`）、月度排班文本（`ScheduleShare`）、CSV（`PayStore.exportCsv`）与到账记录（`DepositHistory`）精确到 1 韩元、1 分钟一致。
- **修正不一致 — 缺勤扣款工资单**: 计算结果已把缺勤扣款计入税前合计，但工资单把它列在扣除区却未计入扣除合计（收入合计 ≠ 税前合计，扣除合计 ≠ 扣除小计）→ 三个工资单视图都改为税前合计前的负数收入行，所有合计精确到 1 韩元。
- **目标实收额反推 (`NetTarget`)** — 自主基准发掘: 在年薪·退职金卡片输入想要的实收金额，即可算出所需税前金额、扣除额与标准时薪（209 小时）— `目标实收 2,500,000 → 税前 2,747,530 · 扣除 247,530（四大保险，反映非课税餐补 200,000）`。
- **交叉安全·解析审计**: `AppUpdater.parseReleaseJson` 拒绝根值后带垃圾字符的响应（`{…} x`、`{…}{…}`、`{…}<html>`）；确认 SemVer 预发布数字比较（`beta.2 < beta.10`）；`GeminiOcr.redact` 也会遮蔽 `access_token=`、`client_secret=`、`Authorization: Bearer …` 等前缀式密钥的值。
- **v0.3.3 代码缺陷修复**: 月薪制特勤不再被 `ShiftSearch.isOvertime` 计为加班；备注换行不再撕裂 `ScheduleShare` 的排班行或绕过 200 行上限；排班预览截断不再把表情符号切成两半。
- **验证**：JVM 单元测试 2,508/2,508 全部通过。发布说明：[docs/releases/v0.3.4.md](docs/releases/v0.3.4.md)
- **未在真机验证**：日历标签的假期预览与固定休息日/年假摘要卡片的 360dp 换行与触控、目标实收额反推输入、修正后的缺勤扣款行的画面/PNG 渲染，未在此构建环境（无 KVM）运行验证。

## v0.3.3 新功能

- **上班中实时工资（`LivePay`）**：点击「现在上班」后，日历上方显示一行徽章 `工作中 · 2小时15分 · 预计约24,500韩元`。时薪制按（经过时间 − 休息）× 时薪计算；月薪制只单独显示基本上下班时间之外的加班津贴（1.5 倍 + 夜间 0.5 倍）。跨午夜、休息时间、24 小时上限与 Long 溢出安全均由测试固定；只在应用可见时每 30 秒刷新，并在 `onPause` 停止（不新增权限、无后台服务）。
- **工作记录快速筛选芯片（`ShiftSearch`）**：工资·统计页的搜索卡片新增 `全部 / 加班 / 特勤 / 夜间 / 休息·休假 / 备注` 芯片（360dp 可横向滚动）。不输入关键词也能筛选该期间记录，并用一行显示 `全部 9件 · 32小时 · 税前预计 206,400韩元 · 5天 · 缺勤 1件 · 休息·休假 2件` 的合计。`休息·休假` 同时包含休假·缺勤班次与休息·休假记录，可直接点 [修改]。
- **月工作排班文本分享（`ScheduleShare`）** — 自主对标改进（参考 Shiftee 等考勤应用的排班表下载）：工资·统计页新增卡片，可把结算期间的上班、休息、休假复制或分享为 `[PayCal 排班表] ...` 纯文本，包含日期、星期、时间、工作地、工时、加班/夜间/特勤/公休日标注、备注与合计。
- **交叉安全与解析审计**：`AppUpdater.compareNumeric` 按位数比较超出 `int` 范围的版本号（全角与阿拉伯数字视为 0）；`Json` 与 `AppUpdater` 的 JSON 解析器严格执行 RFC 8259 数字语法，拒绝 `01`、`-01`、`1.`、`.5`、`1e`、`+1`；`GeminiOcr.redact` 遮盖带引号的机密键值（`"password":"…"`、`"token":"…"`、`"cookie":"…"`、`"session_id":"…"`）与 OpenPGP 私钥块；`SettingsGroups.updateSubtitle` 不再把较旧的缓存版本提示为新版本。
- **v0.3.2 代码修复**：`PatternFill` 覆盖不再删除年假·缺勤记录的班次并拒绝超出一天的结束时间（25:00）；`ScheduleCheck` 不再报告期间之后 lookahead 两个班次的重复，并能发现跨期间的过短休息；`WeeklyLimit` 修正 1970 年以前日期归属与 52 小时文案空格；`archived` 只把布尔值·1 视为归档；上班计时芯片不再显示已归档工作地。
- **验证**：JVM 单元测试 2,465/2,465 全部通过。发布说明：[docs/releases/v0.3.3.md](docs/releases/v0.3.3.md)
- **未在真机验证**：日历实时工资徽章与 30 秒刷新、快速筛选芯片横向滚动与休息·休假记录修改、排班文本复制与分享，在本构建环境（无 KVM）中未做实机运行验证。

## v0.3.2 新功能

- **每周 40 / 52 小时进度条 (`WeeklyLimit`)**：在「工资·统计」新增 `本周工作时间 · 52 小时进度` 卡片。以 52 小时为 100% 的纯色进度条（40 小时处 77% 分成两段）和 `40시간` | `52시간` 刻度显示本周（周一至周日）累计工时；超过 40 小时显示 `연장 주의`，48 小时起 `52시간 근접`，52 小时及以上 `52시간 초과` 徽标。跨午夜的班次按日期拆分，只计算落在本周内的分钟数，周界、跨年、闰年都准确；缺勤·休假·已删除工作地不计，已归档工作地仍计入。
- **归档已离职工作地 (`Workplace.archived`)**：在「设置 → 工作地管理」新增 `[보관]`/`[복구]` 按钮。过去的班次、工资单、入账记录与工资计算完整保留，只在新建班次的工作地选项、新休假/休息记录、批量填充和立即上班中隐藏。备份、内容指纹 (`backupSignature`)、`BackupValidator` 与 CSV/JSON 往返保持一致（默认值时不写 `archived` 键）。
- **工资结算周期预设 (`PayPeriod`)**：`매월 1일~말일`（每月 1 日至月末）/ `전월 16일~당월 15일`（上月 16 日至当月 15 日，12 月 = 11/16~12/15）/ 自定义起始日 1~28（沿用原规则）。在工作地编辑中一键选择并实时预览，当前周期（`11/16 ~ 12/15`）醒目显示在「工资·统计」标题下、预计工资单与入账历史卡片顶部、工资单文本及 PNG 副标题。
- **批量填充重复班次模式 (`PatternFill`)**：日期详情的 `반복 패턴 채우기 (요일·기간·휴무)` —— 选择期间（起止日，最长 366 天）、星期（周一至周日）、工作地、上下班时间与休息（可用模板填充）或定期休息，一次填入。该工作地已有班次的日期默认跳过；开启 `기존 기록 덮어쓰기` 时只替换该工作地当天的班次。休息日出勤会标记为特勤。
- **班次重叠 · 休息过短检查 (`ScheduleCheck`)**（自选基准发掘）：按绝对时间轴（含跨午夜）检查重叠分钟数与不足 11 小时的短休息，并在本周卡片下方汇总。
- **审计修复**：超过 24 小时的下班打卡不再变成几分钟（`Shift.endMinForElapsed`）；工资单 PNG 实收行金额与标签重叠、超过最大高度画到页脚外（`PayslipImage.netLabelMaxWidthDp`、`PayslipRenderer`）；文件名年份范围（`isSafeFileName`）；餐补·缺勤扣除值溢出（`PayCalculator`）；总扣除符号溢出（`PayslipImage.totalDeduction`）；入账历史年份标签宽度（`26.01`）。
- **验证**：JVM 单元测试 2,422 项全部通过。发布说明：[docs/releases/v0.3.2.md](docs/releases/v0.3.2.md)
- **未在真机验证**：52 小时进度条、归档/恢复、结算周期预设、批量填充对话框与班次检查提示在 360dp 手机/平板横屏的实际渲染与触控，以及上月 16 日~当月 15 日预设的工资单 PNG 分享·SAF 保存（本构建环境无 KVM）。

## v0.3.1 新功能

- **预计工资单图片（PNG）分享·保存（`PayslipImage`·`PayslipRenderer`·`PayslipProvider`）**：「내 예상 급여명세서」卡片新增 `명세서 이미지 공유` 与 `이미지로 저장` 按钮。白底纯色的工资单（支付项目 → 总额 → 扣除项目（负数）→ 预计实发 → 实际到账对比）用 `Canvas`/`Bitmap` 绘制并存入应用私有的 `cache/payslips/PayCal-payslip-YYYY-MM.png`，由不对外导出的只读 `PayslipProvider` 以临时读取授权（`FLAG_GRANT_READ_URI_PERMISSION`）只把该文件交给分享面板。保存使用 SAF（`ACTION_CREATE_DOCUMENT`），不增加存储权限（仍为 2 个权限）。行、符号、空月、负数扣除、省略号（表情符号边界）、高度上限与文件名由纯 Java 的 `PayslipImage` 决定，并用 JVM 测试锁定。
- **月度预计 vs 实际到账历史（`DepositHistory`）**：在「급여·통계」新增可折叠的最近 12 个月表格，并排显示已保存的实际到账金额与当月预计实发（与结算页相同的期间、工作单位筛选、追加支付·扣除）。合计只统计有到账记录的月份：一致 / 少发 / 多发次数、差额总计、预计与实际合计。点击一行可跳转到该结算月，并与备份 JSON、内容指纹（`backupSignature`）和恢复校验保持一致。
- **审计修复**：`DateTimeInput.parseTime` 不再把 `24:30`·`2430` 读成 00:30（24 点只接受整点）；`MoneyInput` 把 19 位以上数字饱和为 `Long.MAX_VALUE`，不再读成 0 而**清除已保存的实际到账金额**。`ShiftSearch` 税前估算补上平日特勤津贴并修正公休日特勤时段重复加成；`PayStore.exportCsv` 不再列出已删除工作单位的班次，也不再在期间不完整（`toExclusive` 为 null）时抛异常。
- **验证**: JVM 单元测试 2,422 项全部通过。发布说明：[docs/releases/v0.3.1.md](docs/releases/v0.3.1.md)
- **未在真机验证**: 工资单 PNG 实际渲染、分享面板传递、SAF 保存，以及入账历史表在 360dp 手机·横屏平板上的排版未在本构建环境（无 KVM）中运行验证。

## v0.3.0 新功能

- **解析器·安全审计（从 NextStop · PadGuard · PadRemote 交叉移植）**: `AppUpdater` JSON 解析器按 RFC 8259 拒绝字符串内未转义的控制字符（`U+0000..U+001F`），`\uXXXX` 只接受 4 位 ASCII 十六进制。`AppUpdater.isBlankColumn` 丢弃仅由 NBSP、全角空格、BOM 或零宽字符组成的列名；`GeminiOcr.redact` 将 `PRIVATE_KEY_BLOCK`（PEM/PGP 私钥块，含被截断的块）遮蔽为 `••••`。摘要与错误片段截断前先移除未配对的代理项（`Json.stripLoneSurrogates`）。
- **更新下载进度（`UpdateProgress` · `AppUpdater.downloadBytes`）**: 根据 `Content-Length` 在 UPDATE 卡片显示 `업데이트 내려받는 중… 42% · 0.9 / 2.1 MB`；百分比计算避免 `done * 100` 溢出，收到的字节不超过总大小，最后一次 100% 回调绝不丢弃。
- **平板竖排按钮胶囊（`DialogLayout.verticalButtonWidthSpec` · `Views.styledButton`）**: 宽度 ≥600dp 的屏幕上，竖排卡片与对话框按钮改为 `WRAP_CONTENT` 胶囊，不再横跨 800dp+。
- **打开中的对话框字体实时重算（`Views.refitTextSizes` · `MainActivity.refitActiveDialogText`）**: 对话框打开时更改系统字体缩放或屏幕密度，会在 1.25×/1.2× 上限内重新计算所有对话框文字，并刷新窗口宽度与高度上限。
- **计算审计**: 月固定餐补与固定津贴按 1 亿韩元上限截断，`Long.MAX_VALUE` 不会让合计溢出；同一天既有半天假又有出勤时，`restDays` 不再重复扣除。节假日补贴只按实际工作时间计算。
- **验证**: JVM 单元测试 2,422 项全部通过。发布说明：[docs/releases/v0.3.0.md](docs/releases/v0.3.0.md)
- **未在真机验证**: 平板竖排按钮胶囊、弹窗打开时更改字体的实时重算、更新下载进度显示未在此构建环境（无 KVM）运行验证。

## v0.2.9 新功能

- **系统字体缩放上限（`FontScale`·`Views.textSize`）**：即使设备字体为 1.5×·2.0×，对话框标题与正文最多 **1.25×**，按钮·选项标签·日历文字·输入框·选择器最多 **1.2×**，页面正文最多 **1.25×**（通过 `TypedValue.COMPLEX_UNIT_PX` 直接设置像素，平台 `NumberPicker` 使用 `Views.clampedContext`）。字体不会低于 1.0×。
- **横屏平板按钮行宽度上限（`NarrowLayout.ACTION_ROW_MAX_DP`·`Views.actions`）**：宽度 ≥600dp 的屏幕上，按钮行最大 **420dp** 并右对齐，不再拉长到 800dp 以上。
- **日历格子纵向预算（`NarrowLayout.calendarCellFit`）**：日期圆圈 + 公休日名称 + 休/假标签 + 班次标签 + `+N` + 当日工资，按 6 种屏幕尺寸 × 4 种字体缩放（1.0·1.3·1.5·2.0×）检查；空间不足时依次折叠公休日名称和休/假标签，不再裁切。
- **更新弹窗摘要（`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`）**：按屏幕宽·高·字体缩放计算行数，摘要为 **手机 ≤320 字 · 平板 ≤480 字**（`UpdatePopup.SUMMARY_CHARS`=320），并清除 Markdown 表格分隔线（`|---|---|`）、水平线（`---`）和引用符（`>`）。
- **逻辑·安全审计**：修复备份恢复 `regularStartMin`/`regularEndMin` long→int 溢出（2^32 变成 00:00）、`PayRules.won(Long.MIN_VALUE)` 逗号错误、`ShiftSearch` 在关闭 `nightAllowance` 时仍加夜间加成、`RecentMonths` 非法月份防护、`DocumentParser` 拒绝 24:30/90 分、`AppUpdater` 仅跟随 http/https 重定向、旋转后对话框高度上限、键盘（IME）遮挡表单及入账金额上限显示与保存一致。
- **验证**：JVM 单元测试全部通过。发布说明：[docs/releases/v0.2.9.md](docs/releases/v0.2.9.md)
- **未在真机验证**：360dp 手机与横屏平板在 1.3~2.0× 字体下的对话框·日历·按钮行、键盘遮挡表单、旋转后对话框高度未在本构建环境（无 KVM）中运行验证。

## v0.2.8 新功能

- **按钮尺寸整理（`Views.styledButton`·`DialogLayout`）**：操作按钮改为 14sp、高 40dp、左右 16dp/上下 8dp、按钮间距 8dp（原 15sp、50dp、20/12dp）。列表里的 `[수정]`/`[삭제]` 紧凑胶囊（13sp、34dp）保持不变。输入框与日期/时间选择字段 14sp，选择标签 38dp、12/6dp，设置分组标题 14sp。
- **更新弹窗与所有对话框文字大小（`DialogLayout.TITLE_SP`·`BODY_SP`·`PADDING_DP`）**：标题 20 → 17sp，正文 15 → 14sp，内边距 28/24/22 → 20dp，更新弹窗的更新摘要 700 → 560 字（`UpdatePopup.SUMMARY_CHARS`）。在 360×640dp 手机上正文滚动区约 367dp，在 960×540dp 横屏平板上约 330dp，修复了文字过大导致弹窗正文被截断的问题。
- **小型 UI 修复**：日期选择器的 `[오늘]` 按钮不再占满整行，而是居中的小胶囊。在工作场所编辑中关闭 `기본 출퇴근 시간 사용` 时，标题和起止时间行也一起隐藏。月薪制工作场所在班次编辑中显示 `월급제 · 기본급 N원 · 통상시급 N원`，不再显示 `시급 0원` 和最低工资警告。
- **安全 · 逻辑修复**：`GeminiOcr.recognizeAt` 在发送 `x-goog-api-key` 前会规范化含 BOM/零宽字符的密钥，`redact` 也会遮蔽规范化后的密钥。`AppUpdater.summarizeBody`、`GeminiOcr.snippet` 不再从表情符号（代理对）中间截断。`SettingsGroups.updateSubtitle` 改为比较版本（`AppUpdater.isNewer`），本机安装的更高版本或预发布版显示 `최신`。`BackupValidator` 检查 `leaves`、`deposits` 数组及其日期、种类、工作场所引用、归属月、重复和金额上限，并写入警告与摘要。`Payslip.ActualDeposit` 立即按备份上限（100,000,000 韩元）截断。`ScanProvider.query` 使用 `sanitizeProjection`。`UpdateCenter` 也会把意外错误记录为上次检查失败，15 分钟后重试。
- **验证**：JVM 单元测试全部通过。发布说明：[docs/releases/v0.2.8.md](docs/releases/v0.2.8.md)
- **未在真机验证**：360dp 与横屏平板上的按钮高度、弹窗文字与滚动位置，日期选择器 `[오늘]` 胶囊，以及基本上下班时间开关的隐藏效果未在本构建环境（无 KVM）中运行验证。

## v0.2.7 新功能

- **紧凑的 `[수정]`/`[삭제]` 胶囊按钮（`compactActionButton`·`actionPair`）**：统一为 13sp、高 34dp、1dp 描边的胶囊样式，按钮间留 8dp 间距，修复圆角看起来重叠的问题；窄行中文字占满整行、按钮在下方右对齐。
- **可折叠 5 组 `설정`（`SettingsGroups`）**：`근무지 · 급여 기준` / `스캔 · OCR · AI` / `화면 · 테마 · 언어` / `백업 · 복원 · 내보내기` / `업데이트 · 앱 정보` 在一屏内显示并带实时摘要（`2곳 · 정직원 포함`、`온디바이스 · Gemini OFF` 等），一次只展开一组，重绘、切换主题和旋转后仍保持展开状态，设置功能无缺失。
- **工资·统计 `[기본급·기준 수정]`**：汇总卡和 `내 예상 급여명세서` 卡片直接打开工作地点编辑（多个时先选择）；在 `설정 → 근무지 · 급여 기준` 点击工作地点行也能打开。
- **修复正职（设置基本时间）公休日津贴为 0 的缺陷**：默认 `holidayPayMode = "legal"` 在基本时间内 8h 加 0.5 倍、超过 1.0 倍（12/25 16:00~22:00 6h = 27,273 元）；在工作地点编辑中选择的 `"extra_15"`（红日另加 1.5 倍）对全部公休日工时另加 1.5 倍（6h = 81,819 元），并与基本时间外 1.5 倍加班分别相加。5 人以下按法定标准为 0 时，日期详情会显示原因。
- **特勤（休息日工作）津贴（`specialWorkExtra`·`specialWorkFormula`）**：开启 `특근` 后金额会变化。月薪为特勤工时 × 普通时薪 × 1.5，作为 `특근수당` 单独一行（6h = 81,819 元）；时薪制 5 人以上加 0.5 倍、以下仅显示。日期详情、`BREAKDOWN`、工资单、CSV、文本中与 `휴일수당` 分开显示。
- **保存**：`Workplace.holidayPayMode` 纳入 JSON 备份、内容指纹与恢复校验（旧数据/未知值为 `legal`）。
- **验证**：JVM 单元测试全部通过。发布说明：[docs/releases/v0.2.7.md](docs/releases/v0.2.7.md)
- **未在真机验证**：360dp 按钮间距、折叠设置的开合与滚动位置、日期详情公休日/特勤行、基本工资编辑未在本构建环境（无 KVM）中运行验证。

## v0.2.6 新功能

- **修复横屏弹窗文字消失（`CappedScrollView`·`FormDialogBox`）**：包括更新弹窗在内的所有弹窗都放在 `FormDialogBox`（屏幕 85% / 窗口高度上限）和 `CappedScrollView`（始终 MATCH_PARENT·WRAP_CONTENT·weight 0，测量期间不修改 LayoutParams）中滚动，最大高度为 `max(72dp, 预算 − 标题/按钮/内边距)`，在较矮的横屏窗口里文字也不会缩成 0px。
- **日历左右滑动切换月份（`CalendarSwipe`）**：向左滑下个月，向右滑上个月；需 |dx| > |dy|×1.3 且 ≥48dp 或快速横滑(120dp/s)，点击、长按复制、纵向滚动仍正常。
- **年·月选择（`MonthPicker`）**：点击「2026년 12월 ▾」打开年（±10年）·月（1~12）两个 `NumberPicker` 与 `오늘`（今天）`취소`（取消）`이동`（跳转）。
- **标题居中·摘要一行（`CalendarSummary`）**：`FrameLayout` + `Gravity.CENTER` 让月份标题精确位于 50%；空月份显示 `1월 · 등록된 근무 없음`，有班次显示 `12월 예상 1,240,000원 · 근무 12일`（单行省略）。
- **正式员工（月薪）基本上下班时间与自动 1.5 倍加班（`RegularHours`）**：工作地点编辑顶部整行 `시급제 (알바)` / `월급제 (정직원)` 切换，月薪字段依次为 `월 기본급 (원)` → `기본 출퇴근 시간 (예: 16:00~22:00)` → `한 달 고정 휴무일 (회)` → `연간 유급휴가`。基本时间内包含在月基本工资中（额外 0 元），范围外自动按普通时薪 × 1.5 计算加班，22:00~06:00 重叠再加 +0.5 倍夜间津贴（可开关）。例如 1,900,000 元、16:00~22:00（普通时薪 9,091 元）：14:00~22:00 加班 2 小时 27,273 元，16:00~24:00 加班 2 小时 + 夜间 2 小时 36,364 元。两种模式并存时日历显示 `전체 / 알바 / 정직원` 小筛选。
- **定期休息·额外休息·带薪/无薪休假（`LeaveEntry`·`LeaveBalance`）**：点击日期后顶部有 `근무` | `정기 휴무` | `추가 휴무` | `유급 휴가` 标签。定期休息显示 `X/6일 (남음 M일)`；额外休息有原因预设；带薪休假含年假(1天)、半天(0.5)、红白事/病假(可选择扣减)、无薪休假并显示 `잔여 연차 Z일`。每条记录有 `[수정]`/`[삭제]`，日历格显示标签 `휴무`·`추가휴무`·`연차`·`반차`·`유급`·`무급`，休息日出勤标记 `특근`。工资页新增 `휴무 · 유급휴가 현황` 卡片。
- **预计工资单与实际到账比较（`Payslip`）**：`내 예상 급여명세서` 卡片列出发放（基本工资、固定津贴、免税餐费、加班 1.5 倍、夜间 0.5 倍、特勤、周休、餐费、带薪休假、追加）与扣除（税金、四大保险、缺勤、其他），显示 `예상 실수령액 (총지급 − 총공제)`，可复制/分享。输入 `실제 입금된 금액 (원)` 立即显示 `일치 (0원)` / `덜 들어옴 (-XX,XXX원)` / `더 들어옴 (+XX,XXX원)`，按月保存并包含在备份中。
- **保存·备份**：`Workplace.regularStartMin`·`regularEndMin`·`nightAllowance`·`annualPaidLeaveDays` 及 `leaves`、`deposits` 数组纳入 JSON 备份、内容指纹与恢复校验；旧备份以默认值安全读取。
- **验证**：JVM 单元测试全部通过。发布说明：[docs/releases/v0.2.6.md](docs/releases/v0.2.6.md)
- **未在真机验证**：横屏弹窗文字、滑动手感、年月滚轮、360dp 标题/摘要/标签、基本时间选择、日期详情 4 标签、工资单卡片渲染未在本构建环境（无 KVM）中运行验证。

## v0.2.4 新功能

- **时薪制（兼职）／月薪制（正式员工）模式分离（`Workplace.payType`）**：工作地点编辑窗口顶部新增 `시급제 (알바)`（时薪制）／`월급제 (정규직)`（月薪制）模式选项，只显示所选模式的输入项。时薪制：时薪、最低时薪提示、周休津贴、餐费·津贴；月薪制：月基本工资、每月固定休息日、月固定津贴、月非课税餐费、通常时薪（自动 `(基本工资 + 固定津贴) ÷ 209` 或直接输入）。旧备份没有 `payType` 时，仅在存在月基本工资时按原文薪制读取。
- **月固定津贴·月非课税餐费（`fixedAllowance`·`fixedMealNonTax`）**：职级·资格·包括固定津贴等应税津贴计入通常工资换算。月固定餐费**每月 200,000 韩元以内非课税**，超出部分自动课税并提示·计算。
- **当月追加发放·扣减（`PayAdjustment`）**：奖金·激励·交通费·预支·其他扣减预设标签，以及直接输入（项目名·金额·发放/扣减·课税/非课税·归属月 `yyyy-MM`·工作地点 公共/指定）。在工资·统计选项卡的 `ADJUSTMENTS` 卡片中一键添加·修改·删除，明细也会逐行显示。应税发放计入 3.3%·四大保险扣减基数，非课税不计入，扣减（预支等）在扣减之后的实收额中扣除。
- **年假·半天假·无薪休假·特勤（`Shift.leaveType`·`specialWork`）**：选择工作状态（工作／年假（带薪 8h）／半天假（带薪 4h）／无薪休假）和 `특근`（特勤）。时薪制按带薪时间 × 时薪，月薪制包含在基本工资中（不扣缺勤），无薪休假无工资、不扣缺勤。月薪制按固定休息日显示 `고정 휴무 4일 · 특근 2일` 一行徽章。
- **每项计算公式一行（`PayFormula`）**：明细、CSV、文本导出中附带 `연장 2.0h × 11,962원 × 0.5` 等计算方法。
- **年薪·退职金简易计算（`PayEstimate`）**：工资·统计选项卡的可折叠卡片，计算月薪 × 12 的年薪换算，以及按月薪·在职月数得出的预计退职金（`1일 평균임금 × 30일 × 재직일수 ÷ 365`）参考值（含参考说明·不足 1 年提示）。
- **对标**：调查了韩国 10 款工资·排班管理应用，采纳与暂缓项见 [docs/BENCHMARK.md](docs/BENCHMARK.md)。
- **验证**：JVM 单元测试全部通过 — `payType` 往返·旧备份兼容、200,000 韩元非课税餐费拆分、追加发放·扣减计算与备份验证、年假·半天假·无薪休假·特勤、计算公式·年薪·退职金、版本·文档·6 种语言 README。
- **未在真机验证**：模式切换时的输入项显示、工作状态标签·特勤开关·日历标签、追加发放·扣减编辑窗口、可折叠卡片的实际渲染未在此构建环境（无 KVM）中运行验证。

## v0.2.3 新功能

- **表单底部按钮固定（`FormDialogBox`·`showFormDialog`）**：在添加/编辑工作地、添加/编辑班次、模板编辑等较长表单中，滚动区域曾占满整个对话框高度，把 `取消` / `添加` / `保存修改` 按钮挤出屏幕。现在滚动区域使用 `new LinearLayout.LayoutParams(-1, 0, 1f)`（weight=1），外层由上限为屏幕高度 85% 的自定义 `FormDialogBox` 包裹：内容长时只缩小滚动区，按钮始终固定在底部（内容短时对话框也只随内容变高）。
- **自定义月历（`openDatePicker`）**：移除了平台 `DatePickerDialog` 与选择器样式，改为应用自绘的不透明月历——`<` `>` 切换月份、`2026年12月` 标题、`日~六` 星期行、节假日/今天/选中标记、`今天` 按钮、底部固定的 `取消`/`确认`。在 ColorOS 及任何设备主题下都显示相同月历。
- **只改数字的 24 小时时间选择器（`openTimePicker`）**：不再弹圆形时钟盘，改用两个 `NumberPicker`（时 00~23 · 分 00~59，两位数字格式、循环滚动、点击数字可直接用键盘输入），`00`·`15`·`30`·`45` 分钟快捷按钮，以及底部固定的 `取消`/`确认`。
- **全职（月薪制）支持（`baseSalary`·`monthlyOffDays`）**：工作地设置新增 **月基本工资（韩元/月，可选）** 与 **每月固定休息日（次，可选）**。填写月基本工资后该工作地按 月薪制 计算——税前 = 月基本工资 + （5人以上延长/夜间/节假日加班津贴） + 餐补 − 缺勤扣除（周休津贴含在基本工资中），3.3%/四大保险仍按扣除餐补（免税）后的应税金额计算。留空或 0 则沿用原有小时工资计算。列表、工资摘要与日历摘要行会显示 `月薪制 · 基本工资 2,500,000韩元 · 每月固定休息 4日`，JSON 备份/恢复与内容指纹也包含新字段（旧备份读为 0）。
- **验证**：JVM 单元测试全部通过——weight=1 与 85% 上限、不使用平台选择器、`NumberPicker` 约定、自定义月历、`baseSalary`/`monthlyOffDays` 往返/截断/旧备份、月薪制计算/扣除/周休 0、小时工资向下兼容、备份指纹、版本·文档·6 种语言 README。
- **真机未验证**：640dp 竖屏手机·横屏·平板上的表单底部按钮显示，ColorOS 上自定义月历与 `NumberPicker` 滚轮/键盘输入，月薪制工作地在日历摘要中的换行——本构建环境（无 KVM）未执行验证。

## v0.2.2 新功能

- **收尾剩余 TOCTOU（`AppUpdater.apkFileIntact` · `ScanProvider.openFile`）**：`apkFileIntact` 不再在 `isSymlink`/`isFile` 检查后用 `RandomAccessFile` 重新打开路径。先用 `isRegularNoFollow` 确认普通文件，再用 `FileChannel.open(…, READ, LinkOption.NOFOLLOW_LINKS)` **只打开一次**（打开瞬间是链接即失败），打开后再确认仍是普通文件，然后在同一通道做定位读取（`ch.read(buf, position)`）读取 4 字节头和 EOCD 尾窗口（大小取 `ch.size()`）。`ScanProvider.openFile` 用 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`（写模式 `O_WRONLY | O_CREAT | O_TRUNC | O_NOFOLLOW | O_CLOEXEC`, 0600）打开，`Os.fstat(fd).st_mode` 的 `S_ISREG` 通过后 `ParcelFileDescriptor.dup(fd)`。
- **HTML5 数字字符引用（`AppUpdater.decodeNumericCharRefs`）**：按 HTML5 解析 `rel` 属性值 —— `canon&#105;cal`·`&#x63;anonical` 也是 canonical。`&#0;`、代理项（`&#xD800;`–`&#xDFFF;`）和 `&#x110000;` 以上（位数再长也一样）变为 `U+FFFD`；C1（`&#x80;`–`&#x9F;`）按 windows-1252 映射（`&#x80;`→€、`&#x85;`→…、`&#x9F;`→Ÿ，未映射的 0x81·0x8D·0x8F·0x90·0x9D 保持）。只有 `&#9;`·`&#10;`·`&#12;`·`&#13;`·`&#32;` 变为 HTML5 空白，缺分号且后面是 ASCII 字母数字或 `=` 时不按引用解析。
- **只忽略 ASCII 大小写（`AppUpdater.asciiEqualsIgnoreCase`）**：整串 `toLowerCase(Locale.ROOT)`/`equalsIgnoreCase` 会把土耳其语 `ı`(U+0131)、`İ`(U+0130)、Kelvin `K`(U+212A) 等非 ASCII 折成 ASCII —— `rel`·`canonical`·hex 比较改为只折 ASCII A–Z（移除 `String.equalsIgnoreCase`）。
- **实用改进 — SHA-256 备份内容指纹（`PayStore.backupSignature` · 5 段 `BackupStamp` · `changeHint`）**：备份戳为 `atMs|件数3个|内容指纹(64位 hex)`；指纹是仅固定 `exportedAt` 的 `encode` 字符串的 SHA-256，与备份时间无关，备注·时薪·时间·名称等变化即变。数量相同而指纹不同显示 `이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.`，相同则 `지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.`（旧的 4 段戳只比数量）。
- **恢复摘要指纹（`RestoreDelta`）**：恢复完成摘要比较恢复前后和上次 JSON 备份的指纹，数量相同时也会提示 `기록 수는 같지만 내용이 달라졌습니다.` / `없음 — 마지막 JSON 백업과 내용이 같습니다.`。360dp 下弹窗内宽 272dp 能容下最长词元并按空格换行；正文 `op_text_secondary`·提示 `op_warning` 对比度亮/暗均 ≥ 4.5:1。
- **验证**：JVM 单元测试 **2,025/2,025 通过** —— `apkFileIntact` `NOFOLLOW_LINKS`·定位读取·FIFO，`ScanProvider.openFile` `O_NOFOLLOW`·`S_ISREG`·`dup`，数字引用两路径分块，`asciiEqualsIgnoreCase` ı/İ/K，`backupSignature` 内容变化·5 段 `BackupStamp`·`changeHint`·`RestoreDelta`，360dp 换行·对比度，绝对规则·6 种语言 README。
- **未在真机验证**：`FileChannel.open(…, NOFOLLOW_LINKS)`·`Os.open(O_NOFOLLOW)`·`Os.fstat`·`ParcelFileDescriptor.dup` 路径的更新安装与相机拍摄画面、360dp 恢复对话框新指纹段落换行，在本构建环境（无 KVM）未能实机验证。

## v0.2.1 新功能

- **含韩文标题的 canonical 标签预算改为按字符（码点）计算（`AppUpdater.CANONICAL_WINDOW` · `windowStartCodePoints` · `countCodePoints`）**：流式扫描器曾按字节（400）计算 canonical 元素窗口，只要 `rel="canonical"` 前有 130 个韩文字（约 390 字节）就会截断元素、漏掉 canonical 链接。现在字符串与流两条路径都按 **4096 个字符（码点）** 计算，UTF-8 续字节（`10xxxxxx`）不算新字符——含 1400 字（4200 字节）韩文标题的 `<link … rel="canonical" …>` 标签会读成 `v0.2.1`，4200 字则被丢弃并回落到第一个链接；窗口边缘截断的碎片标签（`v0.2.`）也会丢弃（`firstTagInCutElement`）。并再次确认 `rel="canonical\u000balternate"`（垂直制表符 U+000B）不是 canonical。
- **更新 APK 提供程序 TOCTOU 防护（`UpdateProvider.openFile` · `AppUpdater.storeVerifiedApk`）**：用 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)` 一次打开，`Os.fstat` 检查 `S_ISREG` 后再 `ParcelFileDescriptor.dup` 交出。残留的 `.part` 先删除，打开后再次确认不是链接、是普通文件（保护被硬链接的 `.part`）。
- **`MAX_AT_MS` 时间上限（`BackupStamp` · `ScanStamp`）**：`253402250399999`（在 UTC+14 也是 9999-12-31 23:59）——拒绝 16–18 位时间（5–8 位年份），`encode`·`label` 会修正。UTC、KST、UTC+14、UTC−12、纽约都是 16 字日期。
- **C1 控制字符（`U+0080`–`U+009F`，U+0085·U+009B）**：`Json.quote` 以 `\uXXXX` 转义，`PayStore.cleanText`·`unsafeCharCount` 用 `Character.isISOControl` 清除并计数。
- **实用改进 — JSON 备份恢复完成摘要（`RestoreDelta`）**：在设置 `백업 · 복원` 恢复完成后，结果框会显示 `복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개` / `달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)` 以及与上次 JSON 备份（`BackupStamp`）的差异。
- **返回时重绘（`MainActivity.lastRenderedDay`）**：在其他应用中期间日期变化（午夜）时，`onResume` 会重画日历的“今天”标记与发薪日 D-day。
- **验证**：JVM 单元测试 **1,999/1,999 通过** —— 韩文标题 1400·4200 字、401 种边界全量、错误 UTF-8、`rel` 词元·垂直制表符、`O_NOFOLLOW`·`S_ISREG` 契约、硬链接 `.part`、`MAX_AT_MS` 5 个时区、C1、`onResume`、`RestoreDelta`、对比度·360dp 契约·绝对规则、6 种语言 README。
- **未在真机验证**：`Os.open(O_NOFOLLOW)`·`fstat`·`dup` 更新安装界面、午夜返回重绘、恢复完成对话框差异段落的换行，在本构建环境（无 KVM）未做运行验证。

## v0.2.0 新功能

- **流式 HTML 跳过修复（`AppUpdater.htmlSkip` · `readHtmlTag`）**：字节扫描器曾把标签引号属性值内的 `<!--` 与 `<![CDATA[` 误读为注释/CDATA，从而吞掉后面的 canonical 链接。对于 `<a title="<!--">…<link rel="canonical" href="…">` 这样的正常 HTML，只有流路径会退回旧版本链接。`htmlState` 增加 `tagQuote` 一栏（长度 6），从 `<` 后的第一个字符起视为标签内（`sub = 5`），只在 `=` 后开启引号并在引号外的 `>` 关闭标签，与字符串路径 `attrStep` 规则一致。空声明 `<!>` 在自己的 `>` 处结束，bogus 声明内的 `<` 不再重新开始声明。12 种页面在 `tagFromHtml` 与 `readHtmlTag` 的 1~40、64 字节分块边界均固定为同一 canonical `v0.2.0`。
- **ABOUT 应用信息卡整理（`AppFacts.versionLine` · `featureSummary`）**：说明行改为 `현재 버전 v0.2.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES`，并新增功能摘要说明 `4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 주휴수당·가산·공제 · 사진 OCR · JSON 백업 · GitHub 업데이트`。
- **实用改进 — 日历摘要加入工作日数并最多两行（`MainActivity.monthSummaryLine`）**：日历上方的细摘要行以工作日数和总工时开头——`12월 예상 1,234,567원 · 근무 12일 · 96시간 30분 · 급여일 D-3 · 지난달 대비 +50,000원`——并允许换行至多两行，使 360dp 屏幕上发薪日 D-day 与环比差额不再被裁掉。`NarrowLayout.CALENDAR_SUMMARY_DP = 40`，`CALENDAR_CHROME_DP` 224（360×640 行高 6 周 62.3dp · 5 周 75.0dp）。
- **全量回归复查**：AppUpdater `rel` 词元列表 · 非 ASCII U+FFFD · `attrStep` · 0 字节 64/65 · `.part` 6 小时边界 · 链接 `updates` 目录防护；`PayStore` · `BackupStamp` · `ScanStamp` · `DocumentParser` · `OcrMessages` 边界；360dp/平板徽章·标记对比度 6 对 ≥ 4.5:1。
- **验证**：JVM 单元测试 **1,955/1,955 通过** —— 12 种引号属性注释页面 × 1~40/64 字节分块、空 `<!>` 与 bogus 声明、0 字节/`.part`/符号链接、核心边界、ABOUT 连接、日历两行预算与行高、6 对对比度、版本·2 项权限、6 种语言 README·CHANGELOG·发行说明。
- **未在真机验证**：360dp 日历摘要两行与 ABOUT 功能摘要换行及深色对比度，以及真实 GitHub 发布页中引号属性内的 `<!--`，在本构建环境（无 KVM）未做运行验证。

## v0.1.9 新功能

- **实用改进 — 备份后变更提示（`BackupStamp.changeHint`，设置 `EXPORT · BACKUP` 卡片）**: 在最后 JSON 备份一行下方再显示一行，对比备份时的数量与当前的 workplaces、shifts、templates。全部相同 → `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.`；有差异 → `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건`，只列出变化的项目（按 workplace → shift → template 顺序，千位分隔符），并用警告色（`op_warning`）强调。没有或损坏的存储值不显示提示（null）。
- **HTML `rel` 词元列表（`AppUpdater.relHasCanonical`）**: 像 HTML5 一样把 `rel` 读作以 ASCII 空格分隔的词元列表，只要有一个词元正好是 `canonical` 即认可（接受 `rel="canonical alternate"`、`alternate canonical`；拒绝 `canonicalize`、`canonicalx`、`xcanonical`、`data-rel`；NBSP U+00A0 不是分隔符）。
- **字节扫描器非 ASCII 处理不一致修复（`AppUpdater.canonicalTagOf`）**: 流式扫描器曾把元素字符串中的非 ASCII 字节换成 ASCII 空格，使 `rel="canonical\u00a0alternate"` 只在流路径被读作 canonical；现在改为 U+FFFD，与 `isCanonicalElement` 判定一致。
- **复查标签内 `<` 与紧贴闭合引号后的属性**: `rel="canonical"href="…"`、`href="…"rel="canonical"`、单引号变体、`rel="canonical"<href=…`、`<a <link rel="canonical" …>`、`<a x=<y rel="canonical" …>`、`title="<a>"` 等 19 种页面在 `tagFromHtml` 与 `readHtmlTag` 的 1~40、64 字节分块边界结果一致。
- **链接的 `updates` 目录防护（`AppUpdater.cleanupStaleApks`）**: 目录本身是符号链接时不跟随链接、删除 0 个。复查孤儿 `.part` 6 小时边界（正好 6 小时保留、+1 ms 删除）、`readHtmlTag` 0 字节 64/65 边界、`BackupStamp`/`ScanStamp` 16/17 位时间、int 溢出及全角/阿拉伯数字边界。
- **核心·4 标签页回归复查**: `PayStore`、`DocumentParser`、`ShiftSearch`、`RecentMonths`、`WeeklyAudit` 回归样本与 4 标签页（`TABS`）、`configChanges`、360dp、平板 720dp、对话框宽度契约。
- **验证**: JVM 单元测试 **1,929/1,929 通过** —— `BackupStamp.changeHint`、`relHasCanonical`、流 U+FFFD、19 种 HTML × 1~40/64 字节分块、0 字节 64/65、`.part` 6 小时/链接 `updates` 目录、版本·2 项权限、6 种语言 README·CHANGELOG·发行说明。
- **未在真机验证**: 360dp 两行备份提示与警告色、真实 GitHub 发行页面的多词元 `rel`/NBSP 在此无 KVM 的构建环境中未运行验证。

## v0.1.8 新功能

- **HTML canonical `rel` 引号识别（`AppUpdater.isCanonicalElement`）**：写在其他属性值中的 `rel='canonical'`（如 `<link title=" rel='canonical'" href="…v9.9.9">`）不再被视为 canonical。按 HTML5 规则依次读取标签名 → 属性名 → `=` → 属性值，假元素不会再胜过真正的 canonical 链接（`v0.1.8`）。继续拒绝 `data-rel`、`canonicalize`、`href="…?rel=canonical"`；双引号、单引号、无引号值、`=` 前后空格、`href` 之后的 `rel`、大写、`title="a>b"`、`/>` 仍然认可。
- **HTML5 结构与混合属性复查**：DOCTYPE 内部子集（在第一个 `>` 结束）、空注释 `<!-->`·`<!--->`、`--!>`·`--!!>`、CDATA `]]>`、`attrStep` 混合属性共 13 种页面，在 `tagFromHtml` 与 `readHtmlTag` 的 1~40·64 字节所有分块边界结果一致。
- **备份校验与恢复的日期·id 规则一致（`Shift.isIsoDate`, `BackupValidator`）**：只认可恰好 10 位 ASCII `yyyy-MM-dd`（`-2026-12-10` 与警告一致地在恢复时被跳过）。带控制字符的日期·id 按 `cleanText` 后的值判断，重复 id、未知工作地点引用与 `cleanedChars` 警告与实际恢复一致。
- **停滞的 0 字节流文案统一（`BackupValidator.STALLED_MESSAGE`·`ScanIntake.STALLED_MESSAGE`）**：连续 64 次以上返回 0 字节的存储流，备份恢复与照片读取都用 `파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.` 提示。
- **导出结果只交付一次·保存失败清除旧提示（`MainActivity`）**：旋转与主题设置使用 `configChanges`，主题 `recreate()` 通过状态传递，待写文本只从缓存文件读取一次。新的保存失败时清除上次的成功提示（`exportNotice`）。
- **搜索词 80 字边界（`ShiftSearch.normalizeQuery`）**：在 80 字处截断若落在表情（代理对）前半，则整颗表情丢弃，不留孤立代理。
- **实用改进 —— 最近一次文档分析一行（`ScanStamp`，扫描标签卡片）**：显示 `최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식` / `… · 실패 · 문서 항목을 찾지 못했습니다` / `… · 실패 · 사진에서 글자를 읽지 못했습니다`（没有则显示 `아직 문서를 분석한 적이 없습니다.`）。
- **复查**：三种摘要徽章与时间戳说明文字在浅色·深色对比度 ≥ 4.5:1，`tag()` 之后 `setSingleLine(false)` 换行，`rethemeOpenDialog`→`render`→`updateActiveDialogWidth` 顺序与已关闭对话框不改变宽度。
- **验证**：JVM 单元测试 **1,896/1,896 通过** —— canonical 引号识别、HTML5 结构 13 种 × 1~40·64 字节分块、备份日期·id 规则、`STALLED_MESSAGE`、`ShiftSearch` 代理边界、`ScanStamp`、版本·2 项权限、6 种语言 README·CHANGELOG·发行说明。
- **未在真机验证**：360dp 徽章换行与 `ScanStamp` 一行显示、真实 SAF 提供程序的 0 字节停滞提示、主题 `recreate()` 过程中的导出结果交付均未在此构建环境（无 KVM）中实际运行验证。

## v0.1.7 新功能

- **修复 HTML 属性引号配对（prevSig 缺陷）(`AppUpdater.attrStep`, `ATTR_DQ/SQ/EQ`, `elementAttrStateAt`)**：按 HTML5 属性规则，带引号的值只在 `=` 之后打开，闭合引号后留在属性名位置的孤立引号会被忽略。`<a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">` 以前返回前一个链接的 `v0.1.0`，现在返回 canonical 的 `v0.0.9`。`tagFromHtml` 与 `readHtmlTag` 共用同一状态机。
- **拒绝全角·阿拉伯-印度数字的十六进制与数字 (`Json.isAsciiInt`, `DateTimeInput`, `GlassOpacity`, `AppUpdater.leadingInt`, `DocumentParser`)**：`Long.parseLong`/`Integer.parseInt` 原本会读取的 Unicode 数字（`１２０００`·`١٢٠٠٠`）在备份字符串、时间输入、版本比较、文档金额中被拒绝，只接受 ASCII 0-9。`Json.isHex4` 仍只允许 ASCII 4 位 hex。
- **以 `NOFOLLOW_LINKS` 打开（防御 TOCTOU）**：`AppUpdater.fileMatchesSha256`、`MainActivity.readPendingExport`·`restoreScanBitmapFromCache`、`LocalOcr.sha256Hex` 在链接检查后用 `Files.newInputStream(..., NOFOLLOW_LINKS)` 打开，防止检查与打开之间被替换为链接。
- **仅有 BOM 的文件按空内容处理·损坏备份文案一致 (`BackupValidator.EMPTY_MESSAGE`·`CORRUPT_PREFIX`)**：只含 `\uFEFF` 的文件也给出空备份提示，语法损坏的备份统一使用公共前缀加行列号。
- **复查**：`readHtmlTag` 0 字节流不返回截断标签、`cleanupStaleApks` 6 小时边界、摘要徽章 360dp 换行与无障碍说明、`rethemeOpenDialog` 状态保持、工作地修改·删除后薪资·统计·最近比较立即刷新。
- **实用改进 — 最后一次 JSON 备份时间·数量 (`BackupStamp`)**：设置 `내보내기 · 백업` 卡片显示 `마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개` 一行（没有时显示 `아직 JSON 백업을 저장한 적이 없습니다.`）。
- **验证**：JVM 单元测试 **1,866/1,866 通过** —— prevSig 引号配对·分块边界、全角/阿拉伯数字拒绝、`NOFOLLOW_LINKS` 符号链接拒绝、仅 BOM 空内容、`BackupStamp`、版本·2 项权限、6 语言 README·CHANGELOG·发行说明。
- **未在真机验证**：360dp 摘要徽章换行与 `BackupStamp` 行、应用专用缓存中符号链接的 `NOFOLLOW_LINKS` 拒绝、真实 GitHub 页面上的引号配对未能在本构建环境（无 KVM）中执行验证。

## v0.1.6 新功能

- **孤立 `.part` 的 6 小时边界清理（`AppUpdater.cleanupStaleApks`）**: 更新目录中的 `PayCal-*.apk.part` 现在只删除最后修改时间超过 **6 小时**（`PART_STALE_MS` = 21,600,000ms）的文件。最近的 `.part`（含恰好 6 小时）以及未来时间戳的文件会保留；超过 6 小时+1ms 的孤立 `.part`、旧 `.apk`、`.apk.sha256` 和符号链接照旧清理。新增接收基准时间的 `cleanupStaleApks(dir, keepName, nowMs)`，用 JVM 测试锁定边界。
- **`Lang.format` 单遍替换（`Lang`）**: 从左到右只扫描一遍 `{0}`·`{1}`·`{2}` 占位符，参数中的 `{2}` 等不会被再次替换（`format("{0}|{1}|{2}", "a{2}", "b", "c")` → `a{2}|b|c`）。越界、非数字、null 参数与 null 模板均安全处理；现有 `Lang.f`/`Lang.t` 不变。
- **`.sha256` 换行边界（`AppUpdater.parseSha256Text`）**: 除 CRLF、LF 外，还按单独 CR 和 Unicode 换行（U+2028/U+2029）分行。全角空格（U+3000）和 NUL 不作为分隔符；63/65 位 hex 与损坏行继续拒绝。
- **Unicode 换行 U+2028/U+2029（`Json`·`PayStore`·`BackupValidator`）**: 备份名称/备注中的 U+2028/U+2029 规范为换行（`\n`）并计入警告与 `cleanedChars`。`Json.quote` 转义为 `\u2028`/`\u2029`，`PayStore.csv` 对其加引号，公式注入判定也把以它们开头的单元格视为危险。JSON 语法错误的行/列计算同样计入。
- **嵌套 64、0 字节、中间 BOM 复查（`Json`·`BackupValidator`·`ScanIntake`）**: JSON 嵌套 64 层（数组、对象、混合 32+32）可通过，65 层不抛 `StackOverflowError` 而以 `ParseException` 拒绝。0 字节流、词元间中间 BOM、`Json.num`/`Json.bool` 字符串 BOM、原始控制字符拒绝以及 DEL·U+FFFE·U+FFFF 清理均由回归测试锁定。
- **大量/闰年/跨年一致性（`ShiftSearch`·`RecentMonths`·`WeeklyAudit`）**: 用 1,742 条班次（2028-02，含闰日 2028-02-29）复验搜索排序、期间边界（排除 3/1）、筛选、税前估算、最近 6/12 个月跨年、起算日 28 日、闰年周（2028-02-28~03-05）的周休津贴归属 3 月、跨年周（2026-12-28~2027-01-03）归属 2027-01。
- **OCR 内存、异常与提示文案统一（`OcrSpec`·`OcrMessages`·`LocalOcr`·`GeminiOcr`）**: 空结果（`EMPTY_TEXT_MESSAGE`）、内存不足（`OOM_MESSAGE`）、默认失败文案（`DEFAULT_FAILURE_MESSAGE`）收进 `OcrSpec` 共享常量，本地 OCR 与 Gemini API 使用同一句话。失败文案规则放在纯 Java `OcrMessages`，`LocalOcr.describeFailure` 委托给它。`LocalOcr.prepare` 在 ARGB 复制·缩放/放大中遇到 `OutOfMemoryError` 时回收中间位图并以原图继续，`api.recycle()` 失败不再掩盖原异常，Gemini 的 `OutOfMemoryError` 也返回同一内存不足提示。
- **实用改进 — 工资·统计摘要徽章（`PaySummaryBadges`, `MainActivity.addSummaryBadges`）**: `工资·统计` 标签页结算摘要卡片展示距月目标的余额/超额（`목표까지 123,456원 남음`、`목표 +12,345원 초과`、`목표 달성 · 100%`）以及最低工资是否达标（`최저임금 충족 · 102%` / `최저임금 미달 · 97%`）。文案由 `Lang.format` 生成，每个徽章带无障碍说明，仅使用现有 `op_success`/`op_warning`/`op_primary_container` 调色板标记。
- **验证**: JVM 单元测试 **1,820/1,820 通过** — `.part` 6 小时边界（5h59m59.999s·恰好 6h·6h+1ms·未来·符号链接）、`Lang.format` 单遍（`{2}` 不二次替换）、`.sha256` CR/U+2028/U+2029、U+2028/U+2029 清理/CSV/转义、嵌套 64/65、0 字节/BOM、1,742 条搜索/趋势/周审、OCR 文案/OOM、`PaySummaryBadges`/UI 源码契约、版本/2 项权限、6 语言 README·CHANGELOG·发行说明。
- **真机未验证**: 摘要徽章在 360dp 窄屏的换行与深色对比度、OCR OOM 后回退原图、Android 应用专用 `cache/updates` 的 6 小时边界 `.part` 清理、真实 SAF DocumentsProvider 的 0 字节返回未在本构建环境（无 KVM）执行验证。

## v0.1.5 新功能

- **符号链接防护（`AppUpdater`·`UpdateProvider`·`ScanProvider`）**：新增 `isSymlink`·`apkFileIntact`（拒绝链接、检查 ZIP 本地头/EOCD 结构），在安装前拦住 0 字节·残缺的待装 APK 与缓存中的链接。`fileMatchesSha256` 遇链接返回 false，`storeVerifiedApk` 不穿过 `.part`·目标位置的链接写入（先删除链接），更新目录本身是链接时拒绝。`cleanupStaleApks` 只删除 `PayCal-` 名称链接自身（含悬空链接与 keep 位置链接，保留目标文件），其他应用文件与真实文件夹不动。`UpdateProvider.resolveApk`·`ScanProvider.resolve` 也拒绝链接。
- **0 字节流防护（`BackupValidator.readAll`·`ScanIntake.readLimited`）**：文档提供者（DocumentsProvider）在 `read()` 持续返回 0 字节时不再空转或截断文件（暂时 0 继续读，连续 64 次 0 则以 `IOException` 结束）。备份恢复·照片读取·`AppUpdater.readHtmlTag`/`downloadBytes`/`readText`·`GeminiOcr`·`LocalOcr` 的所有读取循环都适用。
- **文档中间 U+FEFF(BOM)·裸控制字符（`DocumentParser`·`AppUpdater`·`Json`）**：去掉标签与值之间的 BOM·零宽字符，可读取 `시급: \uFEFF10,320원` 之类行。`.sha256` 文件的中间 BOM、字符串值中的 BOM（`Json.num`/`Json.bool`）也能读取；字符串内未转义的控制字符按损坏 JSON 拒绝。
- **4 标签旋转·对话框窗口宽度（`NarrowLayout.dialogWindowWidthDp`, `updateActiveDialogWidth`）**：所有对话框窗口宽度统一为 min(520, 屏幕−32)dp，旋转·多窗口时把打开的窗口宽度调整为新屏幕。
- **扫描副本残留清理**：没有可恢复状态时删除 `cacheDir/scan_photo.bin`，恢复时拒绝链接·0 字节。相机拍摄副本 `cache/scans/capture.jpg` 在读取结果后·结束时·新开始时由 `ScanProvider.clearCapture` 删除。
- **日期详情 `[复制]`·`[修改]`·`[删除]` 无障碍与触控增强**：`[删除]` 也加上了工作地·时间的无障碍说明，小按钮最小触控高度由 44dp 提升到 48dp。
- **验证**：JVM 单元测试 **1,755/1,755 通过** —— 三类链接清理、`apkFileIntact`、0 字节流、文档中间 BOM/控制字符、对话框宽度、扫描副本清理、无障碍，版本与 2 个权限，6 语言 README·CHANGELOG·发行说明。
- **实机未验证**：旋转·多窗口对话框宽度重应用、`[删除]` 无障碍说明与 48dp 触控、相机拍摄后 `capture.jpg` 清理、真实 SAF 文档提供者的 0 字节返回未在本构建环境（无 KVM）中执行验证。

## v0.1.4 新功能

- **日期详情 `[복제]`（复制单条班次到另一天，`ShiftPlanner.copyShift`、`openShiftDuplicateDialog`）**：日期详情的每条班次下方新增 `[복제]` 按钮，可把该班次（工作地·开始·结束·休息·缺勤·备注）原样复制到其他日期。日期用按钮式日历选择器或快捷芯片（明天·后天·3 天后·下周同星期·2 周后）选择；原日期、已有相同班次的日期、工作地已删除的记录会拒绝并提示。按钮行放在名称下方，360dp 屏宽也不会挤掉工作地名称。
- **一屏日历高度预算（`NarrowLayout.calendarRowHeightDp`、`calendarCellFit`）**：6 周月份（2026 年 8 月·2027 年 10 月等）在 360dp 窄屏与平板横屏下，按屏幕高度和周数计算周行高度，每格只显示放得下的班次芯片（至少 1 个，窄屏最多 2 个、平板最多 3 个）、`+N` 更多与当日预计工资行。平板 720dp 居中网格宽度也反映到单元格宽度计算中。
- **HTML5 空注释·`--!>`·CDATA 扫描修正（`AppUpdater`）**：`<!-->`、`<!--->` 按 HTML5 空注释立即闭合（以前会吞掉文档其余部分，看不到后面的 canonical 链接）。注释也以 `--!>` 结束（`--!->` 不算），`<![CDATA[ … ]]>` 一直跳过到 `]]>`（大小写不敏感，含 `>` 也一样）。`tagFromHtml`（字符）与 `readHtmlTag`（逐字节）遵循同一规则。
- **`SharedPreferences` 类型安全（`SafePrefs`）**：`getInt`/`getLong`/`getString`/`getBoolean` 在保存类型不同时会抛 `ClassCastException`。新增纯 Java `SafePrefs`，用 `instanceof` 检查 `getAll()` 映射后读取（`getString`·`getBoolean`·`getInt`·`getLong`）；`UpdateCenter`、`MainActivity`、`OcrPrefs`、`ThemePreference`、`LauncherIcons`、`Views` 的所有读取都改走它，类型不符时返回默认值。
- **扫描页照片缓存·对话框调色板即时重绘**：附件的照片字节暂存在应用专用 `cacheDir/scan_photo.bin`，主题切换（`recreate`）或进程重建后照片与提示也能恢复（删除照片、加载失败、应用结束时清除；旋转因 `configChanges` 不重建而保留）。扫描确认窗口保留修改中的值为草稿，星期重复、复制说明、Gemini 确认、班次复制窗口也在夜间/日间切换时保留输入值并立即用新调色板重绘。
- **验证**：JVM 单元测试 **1,710/1,710 通过** — HTML5 空注释/`--!>`/CDATA 16 种页面 × 字符/字节扫描（1~24·64 字节分块）、`SafePrefs` 类型不符·数值范围、全源码直接类型读取 0 处、6 周月份/360dp/平板单元格预算、`ShiftPlanner.copyShift`、扫描照片缓存、对话框重绘、版本与 2 个权限、6 语言 README·CHANGELOG·发行说明。
- **真机未验证**：360dp 窄屏与平板横/竖屏下 6 周月份的实际格子高度与芯片·`+N`·工资显示、`[복제]` 按钮与复制对话框触摸、主题切换后的照片恢复、真实 GitHub HTML 的空注释处理（本构建环境无 KVM）。

## v0.1.3 新功能

- **主标签页（日历）按 Naver 日历风格重做为「一屏只放月历」**：撤掉了网格上下的本月摘要卡（目标进度·上月对比·统计·最低工资说明）、周别标签 `WEEKS`、快速登记 `QUICK ADD`、出退勤计时、长提示横幅和底部版本文字。日历标签现在只有**超薄顶栏**（`<` `2026년 12월` `>` · `오늘` · `+` 添加班次 · 主题切换）＋**一行细摘要**（`12월 예상 1,234,567원 · 96시간 · 급여일 D-3 · 지난달 …`）＋**填满屏幕高度的月历网格**。无需滚动即可一屏看全，平板横屏时网格以 720dp 居中。
- **格子与选中显示**：7 列（日至六），周日·公休日为红色、周六为蓝色、今天为实心圆、**点选的日期用主色 2dp 边框**（`selectedDate` 旋转后保留）。格内显示公休日名称、带工作单位色条的班次标签（`6h`）和当日预计（`6.5만`）。**点日期 → 不透明日期详情**（每个班次 `[수정]`·`[삭제]`、`+ 근무 추가`、模板一键添加、**星期重复登记**、复制上周、今天则上班/下班），**长按 → 快速复制到其他日期** 保持不变。
- **标签职责分明（3 → 4 个标签）**：**工资·统计**标签集中了结算摘要（新增发薪日 D-day 徽章）、目标进度条、统计摘要、最近6个月比较、工时搜索、逐项明细、按工作单位汇总、每周周休津贴表。新增的**扫描**标签集中了照片拍摄·选择、端侧 OCR·可选 Gemini API、剪贴板·分享文字自动填写。**设置**标签放置工作单位、模板、出退勤计时、**导出·备份**、OCR（Gemini API 密钥）、主题、Liquid Glass、5 种图标、更新与应用信息。分享文字与剪贴板检测横幅现在在扫描标签打开。
- **照片 EXIF 旋转校正 + OOM 防护（`PhotoOrientation`、`decodeScanBitmap`）**：竖向拍摄的工资单照片像素为横向、仅靠 EXIF Orientation（1~8）站立的，以前会以 90° 倒向进入 OCR。现在先把方向写入像素再做预览和 OCR；遇到 `OutOfMemoryError` 时把采样加倍重试，仍不足则提示照片错误而不崩溃。
- **OCR 健壮性**：`LocalOcr` 对复制到设备的 `tessdata` 除大小外还核对 **SHA-256**，损坏文件会重新复制恢复。`GeminiOcr` 会剔除粘贴带来的空白、换行、BOM、零宽字符（`stripKeyNoise`），以韩文说明连接/响应超时与断网，并在抹掉密钥（`redact`）后附上 401·403·429 的服务器说明。OCR 结果确认窗口可用**按钮式时间选择器直接修正读取到的工时**并保存为模板。
- **验证**：JVM 单元测试 **1,657/1,657 通过** — 一屏日历源码契约（4 标签·超薄顶栏·选中边框·加权网格行·移除的卡片）、各标签项目迁移、`PhotoOrientation` 全 8 方向旋转·翻转、EXIF·OOM 防护、`tessdata` SHA-256 校验、`GeminiOcr` 密钥清理·超时·403 说明、结果窗口时间选择器、版本与 2 个权限、6 语言 README·CHANGELOG·发行说明。
- **实机未验证**：360dp 窄屏·平板横屏的一屏日历布局与顶栏触控高度、6 周月的格子内容高度、EXIF 旋转照片的实际 OCR 准确度、tessdata 重拷恢复未在此构建环境（无 KVM）中实机验证。

## v0.1.2 新功能

- **所有日期、时间输入改为按钮式日历 / 时间滚轮选择器（`DateTimeInput`、`DatePickerDialog` · `TimePickerDialog`）**：添加/修改班次窗口的**日期、开始、结束**，添加/修改班次模板窗口的**开始、结束**，长按日历日期的**快速复制**窗口的**复制日期**，以及**星期重复登记**窗口的**基准日期**，都不再手动输入，而是显示当前值的按钮字段。日期字段显示 `2026-12-26 (토)`（含星期），点击打开日历（`DatePickerDialog`）；时间字段显示 `09:00`，点击打开 24 小时制时/分滚轮（`TimePickerDialog`，`is24HourView=true`）。日期字段带日历图标，时间字段带时钟图标，并沿用随浅色/深色主题变化的不透明调色板。
- **保存格式与旧数据不变**：选择器以当前值打开；为空或无效时以今天 / `09:00`·`15:00` 作为默认值。选择结果按原有格式（`YYYY-MM-DD`、`HH:MM`）写回，仍可读取 `2026.12.26`、`9시`、`0900` 等旧输入以及带星期的显示文字。修改班次时更改日期，工作地点、时间、休息、备注和缺勤标记都会保留。
- **任何地方都能直接 [수정]（修改）**：日期详情中的班次行、**班次记录搜索（`ShiftSearch`）**结果行、**每周周休津贴（`WeeklyAudit`）**表的每一周（醒目的 `이 주 근무 수정` 按钮，点击周行或日历周标签会列出该周的班次，每条都有 `[수정]`/`[삭제]`）以及**班次模板列表**都加上了醒目的 `[수정]` 按钮；工作地点列表的 `[수정]` 也做了强调。修改窗口的保存按钮显示为 `수정 저장`，模板可立即修改（缺勤在班次修改窗口的 `결근` 开关中修改，周休除外在工作地点修改窗口中修改）。
- **选择器生命周期**：同一时间只打开一个选择器；打开其他对话框、切换主题或离开页面时会关闭已打开的选择器，避免窗口泄漏或对话框重叠。
- **验证**：JVM 单元测试 **1,610/1,610 通过** — `DateTimeInput` 日期/时间转换（星期显示、无效值、闰年、`24:00`、跨午夜、默认值）、选择器源码契约（`DatePickerDialog`、24 小时 `TimePickerDialog`、滚轮主题、剩余直接输入 0 处、生命周期清理）、各页面的 `[수정]` 按钮与 `수정 저장` 标签、浅色/深色样式与对比度，以及 6 种语言 README、CHANGELOG、发行说明。
- **未在真机验证**：真机上的日历/时间滚轮渲染与触感、深色主题选择器配色、360 dp 窄屏上的选择器按钮布局，在本构建环境（无 KVM）中未做运行验证。

## v0.1.1 新功能
- **直接在照片里读字——端侧 OCR（`LocalOcr`、`OcrSpec`）**：在 `[근무지 · 설정] → DOCUMENT SCAN` 附加工资单或劳动合同照片并点击 `[사진 글자 읽기 (기기 안)]`，由 **Tesseract4Android 4.9.0**（Tesseract 5.5.1 · Leptonica 1.85.0）与官方 `tesseract-ocr/tessdata_fast` 的**韩语（`kor`）+ 英语（`eng`）**模型识别文字。语言数据（1,677,415 + 4,113,088 ≈ 5.5 MB）与 JNI 库（`arm64-v8a`、`armeabi-v7a`）内置于 APK，**首次即可离线、免费**使用，照片不会离开设备。APK 由约 0.58 MB 增至约 9.7 MB。
- **可选的本人的 Gemini API 密钥 OCR（`GeminiOcr`、`OcrPrefs`、设置 `OCR` 卡片）**：默认关闭。在 `OCR` 卡片中可用密码输入框输入、保存、删除本人的 **Gemini API 密钥**；只有保存了密钥，照片识别画面才会出现 `[Gemini API로 읽기]`。点击后先弹出「照片将发送到 Google 服务器」的确认窗口，再发送至 `gemini-2.5-flash`（`generativelanguage.googleapis.com`）——密钥只通过 `x-goog-api-key` 请求头发送，不进入 URL 和请求体——使用量与费用计入你自己的密钥。
- **密钥不暴露**：密钥只保存在应用私有的 `SharedPreferences`（`paycal_secret`），不写入备份 JSON、恢复校验、应用信息卡、更新检查、日志或分享；界面只显示末 4 位（`••••abcd`），错误信息也会擦除密钥（`redact`）。应用代码、仓库、APK 中没有任何硬编码的 API 密钥。
- **OCR → 预览 → 应用**：识别文字经整理（`OcrSpec.sanitizeOcrText`）后直接交给 `DocumentParser`，在原有的**不透明预览·确认对话框**中修改并点击 `[반영]` 才会保存；解析不到项目时把识别文字填入粘贴编辑框。OCR 结果提示（`ocrStatus`）在旋转屏幕后仍保留。
- **权限不变**：仍为 **2 个权限** `INTERNET`、`REQUEST_INSTALL_PACKAGES`（端侧 OCR 不需要权限，Gemini 模式复用 `INTERNET`）。清单仅新增 `android:extractNativeLibs="true"`。
- **验证**：JVM 单元测试 **1,538/1,538 通过**——内置 `tessdata`/`classes.jar` 的大小与 SHA-256 与官方文件一致、2 个 ABI × 4 个 `.so`、`build.sh` 打包、`ocrScale`、`sanitizeOcrText`、OCR 文字 → `DocumentParser`、Gemini 密钥规则/遮蔽/`redact`、请求体与响应/错误解析、本地 HTTP 往返（密钥仅走请求头、不在 URL/请求体、服务器回显也会被遮蔽、无密钥不调用）、备份/应用信息/更新/日志不引用密钥、仓库硬编码密钥 0 处，以及 6 种语言 README、CHANGELOG、发行说明、`docs/OCR_DECISION.md`。
- **真机未验证**：真机上的 Tesseract 韩语识别准确度、速度、内存、原生崩溃情况，Gemini API 实际调用（需要本人密钥），以及设置 OCR 卡片和进度提示的界面渲染，未在本构建环境（无 KVM）中运行验证。

## v0.1.0 新功能

- **设置页应用信息卡（`AppFacts`、`buildAppInfoCard`）**：在 `[근무지 · 설정]` 最下方的 `ABOUT` 区块用一行徽章显示**版本 `v0.1.0`、权限 2 个和已保存的工作地点/工时/模板数量**（例：`v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개`，360dp 窄屏自动换行），下方说明各权限用途（`INTERNET(GitHub 最新版本检查) · REQUEST_INSTALL_PACKAGES(更新安装界面)`）与设备内记录摘要。`AppFacts.PERMISSIONS` 在测试中与清单声明顺序对照。
- **在 EXPORT 卡片保留 SAF 导出成功提示（`exportNotice`）**：通过系统文件选择器保存 JSON 备份或 CSV 工资单后，绿色提示「파일로 저장했습니다」会显示字节数 · 工作地点 · 工时 · 模板数量（CSV 为工时件数），旋转/重建后仍保留，恢复备份后自动清除。
- **v0.1.0 综合回归审计（复现 + 回归测试）**
  - `AppUpdater`：跳过 HTML 注释（`<!-- … -->`）、声明（`<!DOCTYPE …>`）、处理指令（`<?…?>`）；只在引号外寻找元素结束 `>`；以增量方式线性判断 canonical（1.5MB 标签长串、2MB 注释、2MB 标记、未闭合引号 `>` 重复均 <2 秒）；扫描预算在标签中间截断时绝不返回碎片标签；`\u` 仅接受 4 位十六进制（拒绝正负号）；`cleanupStaleApks` 只清理 `PayCal-` 前缀文件（保留其他应用的 APK/`.part`/`.sha256`）。
  - `BackupValidator`/`PayStore`：`exportedAt` ISO-8601 偏移与小数秒、仅顶层成员、兼容旧日期值、嵌套 64/65、孤立代理、DEL、U+FFFE/U+FFFF 与 BOM。
  - 计算边界：已删除工作地点、月边界周（11/30~12/6）与跨年周（12/28~1/3）周休、0 元月、目标饱和、闰年、5 人以上周 45h 与平日 16:00~02:00 叠加加成。界面：`rethemeOpenDialog` 草稿保留、SAF 残留清理、`onDestroy`、360~599dp、WCAG 文本 4.5:1 30 对/非文本 3:1 7 对。
- **JVM 检查 1,496 项**（v0.0.9 1,448 项 + v0.1.0 48 项）：AppFacts、应用信息卡、`exportNotice` 源码、注释/DOCTYPE/PI/引号内 `>` 8 种页面 ×1~24 字节分块、所有预算截断碎片为 0、对抗页面 <2 秒、严格 `\u`、`PayCal-` 前缀清理、exportedAt/代理/BOM、计算边界、360~599dp、WCAG、6 种语言 README（v0.1.0 节、versionCode 10、`PayCal-0.1.2.apk`）。
- 未在真机验证：应用信息卡徽章与权限说明、旋转后保留且恢复时清除的「파일로 저장했습니다」提示、真实 GitHub HTML 处理（注释、引号内 `>`）仅通过 JVM 纯 Java 测试与源码连接验证。

## v0.0.9 新功能

- **搜索结果汇总一行徽章（`ShiftSearch`）**：工资·统计 `SEARCH` 卡片有结果时，用一行徽章显示件数·时间·税前估算额（`검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일`），下方一行参考说明：`세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외 · 최저임금 2026년 10,320원`（跨年时同时显示 2027 年 10,700 元）。估算只把命中的工时按工作地点·日期分组，使用与 `PayCalculator` 每日金额（基本工资 + 5 人以上加成）相同的公式；工作地点已删除的记录按 0 元计。
- **备份 JSON `exportedAt` 元数据（`PayStore.exportedAtNow`/`exportedAtLabel`, `BackupValidator`）**：备份的 `exportedAt` 改为带时区偏移和秒的 ISO-8601（`2026-12-26T07:45:12+09:00`），恢复校验摘要显示 `내보낸 시각: 2026-12-26 07:45`。旧 v1 备份（只写日期或没有 `exportedAt`）照样校验·恢复；只读取最顶层 `exportedAt`。
- **最终深度审计 — 修复**
  - `AppUpdater.tagFromHtml`：`rel="canonical"` 在 `href` 之后时，向前回溯 300 字符会把前面的旧版本链接（v0.0.1 等）当成 canonical → 改为从 canonical `rel` 所在元素的 `<` 读到 `rel` 后 400 字符。
  - `AppUpdater.parseSha256Text`：以 64 位 hex 开头但缺少分隔符的行（65 位以上 hex·`0x…`·`hex:文件`）会被静默跳过并返回另一有效行的哈希 → 只要存在损坏的哈希行就拒绝。
  - `AppUpdater.cleanupStaleApks`：不再删除符号链接。用测试固定 `SingleFlight` 状态与 `isDownloadInFlight()` 保护。
  - `Json.quote` · `PayStore.cleanText`/`encode`：XML 1.0 不允许的 U+FFFE·U+FFFF 与 DEL 改为清理/转义，`encode` 对所有文字字段执行 `cleanText`，重新编码保持幂等。
  - `ShiftSearch.haystack`：搜索对象被搜索词整理限制在前 80 字符，导致 80 字之后的备注·名称搜不到 → 改用不限长度的 `normalizeText`。
  - `MainActivity`：SAF 只剩类型而返回时（`onResume`）、结束（`isFinishing`）与重建时清理残留的待导出文件（`pending_export.txt`，含工资数据）；深色/浅色切换时 JSON 粘贴·文档粘贴·快速复制对话框保留已输入的文字·日期；编辑草稿的备注限制 64KB；`onDestroy` 先解除对话框关闭监听。
- **JVM 检查 1,448 项**（v0.0.8 1,380 项 + v0.0.9 68 项）：搜索结果税前估算（休息日·加班·夜间 5 人以上、已删除工作地点 0 元、跨年最低工资）、haystack 80 字上限移除、exportedAt（新格式·旧 v1·缺失·数字·嵌套）、canonical href 后 rel、`.sha256` 严格格式、嵌套 64/65·20,000、符号链接、SingleFlight、U+FFFE/U+FFFF/DEL·12,000 幂等、删除的工作地点、月边界周（11/30~12/6）、跨年周（12/28~1/3）、闰年 2028、0 分钟月、目标 Long.MAX_VALUE、5 人以上重复加成边界、MainActivity 源码、360~599dp、WCAG 30+7 对、6 种语言 README 结构。
- 未在真机验证：v0.0.9 的搜索徽章·说明、`exportedAt` 摘要、切换主题时保留对话框草稿与 SAF 残留清理仅通过 JVM 纯 Java 测试与源码连接验证。

## v0.0.8 新功能

- **工时记录快速搜索（`ShiftSearch.java`）**：在工资·统计 `SUMMARY`（最近6个月卡片下方）加入 `SEARCH` 卡，可按**工作地点名称·备注·日期**查找当前**结算期间（结算月）**的工时。遵循结算画面的工作地点筛选，排除期间外的工时。支持 Unicode NFC、忽略大小写、空格分词 AND（`카페 대타`），可搜索 `결근`，工作地点已删除的记录显示为 `알 수 없는 근무지`。点击结果行（`12/7 (월) 09:00~15:00 · 6시간 · 대타 근무`）打开当天详情，上方显示 `검색 결과 2건 · 12시간 · 2일` 摘要。搜索词在**旋转·重建后保持**（`shiftQuery`，上限 2,000 字符），输入时只重绘卡片内结果（含 `검색어 지우기` 按钮）。
- **备份·结算文件名带日期时间（`PayStore.backupFileName` / `summaryFileName`）**：JSON 备份 `PayCal-backup-YYYYMMDD-HHmm.json`，CSV 工资单 `PayCal-summary-YYYY-MM.csv`。
- **深度审计修复**
  - `BackupValidator` · `Json.stripLeadingBom`：前导空白后带 BOM（`" \uFEFF{...}"`）的备份 decode 可读而校验拒绝的问题已修复（仅空白/BOM 的输入被拒绝）。备份只读取**顶层成员**（`{"meta":{"app":"OtherApp","shifts":[…]}}` 不会被误读），清理孤立代理项·控制字符，12,000 条往返逐字节一致。
  - `AppUpdater`：`.sha256` 换行后 BOM 可接受；canonical 判定支持大小写·空格·无引号，并排除 `data-rel`·`canonicalize` 误判。新增 `cleanupStaleApks` 清理旧 APK·`.part`·残留 `.apk.sha256`（下载中跳过），无有效 SHA 记录的待装 APK 不再提供安装而是删除。
  - `RecentMonths`：已删除工作地点的工时不再计入年度“记录 N 个月”，仅含上一年最后一周周休的年份不再显示“无记录”（`annualHasRecord`）。`PayStats` 年度加权最低工资排除结果外工作地点的工时。
  - `MainActivity`：夜间/日间切换时不再只关闭已打开的对话框，而是以相同日期·输入内容·文案立即按新配色重绘（`rethemeOpenDialog`）。
- **JVM 检查 1,380 项**（v0.0.7 1,295 项 + v0.0.8 85 项）：ShiftSearch（NFC·大小写·AND·日期·`결근`·筛选·期间边界·删除的工作地点·空搜索词·5,000条性能）、文件名、嵌套 meta 备份、空白后 BOM、孤立代理项、12,000 条往返、`.sha256` BOM、canonical 大小写/属性边界、1~24 字节分块、`cleanupStaleApks`、RecentMonths 年度归属·0 元月·12 个月窗口、PayStats 加权、WeeklyAudit 无时薪/关闭/空期间、GoalProgress 0 元目标、PaydayCountdown 月末/闰日、MainActivity 搜索/主题切换/重建源码、360~599dp、WCAG、6 种语言 README 结构。

## v0.0.8 新功能

- v0.0.8 的工时记录搜索卡片（输入·焦点·点击结果）、旋转后保持搜索词、夜间/日间切换时重绘已打开的对话框、`cache/updates` 清理仅通过 JVM 纯 Java 测试与源码连接验证，未在真机画面运行验证。


- **最近6个月对比 · 年度累计迷你卡（`RecentMonths.java`）**：在工资·统计 `SUMMARY` 分区的结算摘要下方用小卡片显示最近6个月（沿用结算开始日·工作地点筛选）的每月工作·实发金额、与上月相比的增减（`+N원`/`-N원`）、月平均·最高月，以及基准年度 1/1~12/31 的年度累计（实发·工时·有记录月数）。结算文本加入 `[최근 6개월 추이 · YYYY년 M월~M월]` 区块，CSV 加入 `최근 6개월 비교` 表与 `YYYY년 누적` 行。
- **工作地点状态徽章（`Workplace.statusBadges`）**：`BY WORKPLACE` 每行以 `3.3% 공제 · 5인 이상 · 주휴 적용` 形式一行显示扣款方式·5人以上与否·周休津贴是否适用。
- **深度审计修复**
  - `AppUpdater.readHtmlTag`：用 KMP 识别重叠前缀（`/releases/releases/tag/…`），将复制整页 HTML（O(n²)）改为最近 1024 字节环（线性时间），超过 96 字符的标签直接丢弃，`rel` 在 `href` 之后的 canonical 也能优先识别。`parseReleaseJson` 限制嵌套 64 层并防御 `StackOverflowError`；`parseSha256File("")` 返回 null。
  - `PayStore.decode`：8,000 条重复·空 id 也线性解码（`IdAllocator`），`PayData.newId` 改为基于 HashSet 的线性查找；`encode` 规范化跨午夜时间，使解码后再编码字节一致。
  - `PayStats`：低于最低工资 1 元（10,319）曾因四舍五入显示 `100% · -1원`，现改为 `99% · -1원`。
  - `MainActivity`：`onDestroy` 清除 `main` 中所有待处理回调；无法打开保存文件选择器或全新启动时清理残留的 `cacheDir/pending_export.txt`。
- **JVM 检查 1,380 项**（v0.0.6 1,237 项 + v0.0.7 58 项）：readHtmlTag 1~48 字节分块·重叠前缀·96 字符上限·2MB 密集线性时间，JSON 64/65 层·20万层，空 sha256 文件，8,000 重复 id，最大规模自备份（12,000 条）·2,000,000 字符/4MB 边界，ShiftPlanner 5,000 条，闰年 2/29·跨年元旦·拆分缺勤·休息日+夜间叠加·最低工资 10,319/10,320/10,321 边界，RecentMonths 6个月·年度·筛选，文本/CSV 区块，状态徽章，onDestroy/重建保留/SAF 恢复源码，360~599dp 卡片文字宽度，WCAG 对比，6 种语言 README 结构。
## v0.0.6 新功能

- **模板一键添加整理（`ShiftPlanner.addTemplate`）**：日期详情卡片新增「用模板添加到此日」标签行，一键将保存的模板添加到所选日期。同一日期·工作地·时间已有记录时跳过（连点不再重复添加）；模板无工作地时使用所选工作地，其次第一项。
- **备份/恢复详细摘要卡（`BackupValidator.Result.summaryText`）**：恢复完成后用一张卡显示工作地·工作·模板数量、跳过项（非对象·日期错误）、修正项（重复 id·控制字符/半表情·越界时间·数字·BOM）与参考（未知工作地·添加默认值）。
- **月度周休合计徽章（`WeeklyAudit.Summary.totalsLine`）**：在 `WEEKLY ALLOWANCE` 顶部显示一行徽章，导出文本 `[주별 주휴]` 下也加入同一行，周标签同时显示机会与损失的周休津贴。
- **深度审计修复**
  - `AppUpdater.readHtmlTag`（新增）：修复 200 HTML 更新回退在 2MB 上限处返回被截断标签（如 `v0.0.`）的问题；按字节增量扫描，支持任意分块（1 字节~8KB）与上限截断，并优先 `rel="canonical"`。
  - 拒绝 `prerelease:true`·`draft:true` 发布（改用网页重定向回退）；`fallbackRelease` 也拒绝 `-beta` 等预发布标签；`pendingState` 再次校验文件名规则。
  - `WeeklyAudit.Week.hint` 按机会+损失之合比较；同一天两条拆分班次缺勤只显示「缺勤 1 天」。
  - SAF 待保存文本改存缓存文件而非 Bundle（5,000 条 JSON 660KB），丢失时明确提示失败。
  - `DocumentParser`：支持 `시업 09:00 종업 18:00` 等上下班时间格式、工作地名称后的 `|` 分隔符、`월 급여액:` 标签。
- **JVM 检查 1,237 项**（v0.0.5 1,141 项 + v0.0.6 96 项）：readHtmlTag 13 种分块与上限截断、prerelease/draft 拒绝（本地 HTTP）、pendingState、闰年 2 月结算、31→28/29 发薪日钳制、跨年周休津贴边界、5 人以上重叠加成 7 种、PayStats 跨年加权、5,000 条往返（≤5 秒·<1MB）、恢复摘要计数、合同时间格式·误报防护·10 万字符边界、360~599dp 文字宽度与追加 WCAG 对比。

## v0.0.5 新功能

- **每周周休津贴明细 · 漏损检查（`WeeklyAudit.java`）**：对结算期间每一个周一至周日的周次，说明是否拿到周休津贴、**距 15 小时还差几分钟**、在该工作单位**多干就能拿到的周休津贴**（`14 小时 54 分 · 距 15 小时差 6 分 · 周休机会 30,960 韩元`）、**因缺勤损失的周休**（16 小时全勤本应得 33,024 韩元）、**因关闭周休设置损失的周休**（20 小时为 41,280 韩元）、时薪为 0、没有班次的周次。显示在工资·统计 `WEEKLY ALLOWANCE` 顶部的 `주휴 누수 점검` 提示框和每周行下方的说明、日历 `WEEKS` 周次标签与当月漏损摘要、结算文本的 `[주별 주휴]` 块，以及 CSV 每周表的 `판정` 列。同一周有多个工作单位时，机会金额不累加，取最接近的一处。**没有班次的周次不再显示红色 `개근 X`**，而是 `—`；15 小时达标但周休关闭的周次也会显示原因。
- **长按日历日期 → 快速复制到其他日期（`ShiftPlanner.copyDay`）**：长按有班次的日期，把当天全部班次（工作单位·时间·休息·缺勤·备注）用**明天 · 后天 · 3 天后 · 下周同星期 · 2 周后**快捷标签或日期输入复制到所选日期；目标日已有相同班次时跳过。
- **深度审计问题修复**
  - `PayStats`：选择工作单位筛选时平均时薪·工时·最低工资按筛选计算，**周休津贴占比却按全部计算**的不一致。
  - `WeekSummary.allowance`：30 个工作单位 × 每周 40 小时 × 时薪上限 1 千万韩元（每周合计 24 亿）溢出 int 变负数 → `long`。
  - `AppUpdater` 预发布 SemVer：`beta.10` 被排在 `beta.2` 之前的字符串比较 → 按 SemVer 2.0.0 §11 修正。
  - `.sha256` 严格校验（`parseSha256Text`/`parseSha256File`）：拒绝 63/65 位、两个不同哈希、夹在文字中或文件名位置的哈希；200 HTML 回退优先 canonical 链接，并在超过 512KB（最大 2MB）的页面中找标签。
  - 深层嵌套 JSON（`[[[[…`）导致 `StackOverflowError` → 64 层上限拒绝；20,000 项巨大数组不抛异常只警告。
  - 恢复字符串去除控制字符·DEL（保留制表符·换行），孤立代理项 → U+FFFD；重复 id 保留第一项、其余分配新 id；`endMin < startMin` 按跨午夜 +1440 修正。
  - `MainActivity`：同时只保留一个对话框（`activateDialog`）、自动更新提示等其他窗口关闭后再弹、`onDestroy` 移除定时器并关闭对话框、定时 tick 加 `alive()` 守卫、夜间模式切换时重绘对话框、**画面重建后恢复所选日期详情 · 班次编辑输入框**、清除消失的筛选、数字溢出上限饱和、保存上限与 `PayStore` 一致。
  - `DocumentParser` · `ScanIntake`：100,000 字边界与 90 字横幅裁剪不再切开 emoji；去掉工作单位名两端引号·括号。
  - WCAG：10 种文字 × 5 种背景（浅色·深色）≥ 4.5:1、9 对色调容器 ≥ 4.5:1、6 对非文本 ≥ 3:1，以及 360~599dp 日历格预算均由回归测试固定。
- **JVM 检查 1,141 项**（v0.0.4 1,009 项 + v0.0.5 132 项）：WeeklyAudit 全部状态·机会/漏损规则·跨年 5 周·缺勤+迟到·899/900 分边界、PayStats 筛选、copyDay、JSON 嵌套·控制字符·重复 id·跨午夜·巨大数组、emoji 安全、SemVer·SHA-256 严格校验·800KB HTML 回退（本地 HTTP 服务器）、WCAG 100 对、360~599dp 日历、6 种语言 README。

## v0.0.4 新功能

- **JSON 备份恢复前校验**：覆盖当前数据前，`BackupValidator` 先检查 BOM、schema（`paycal.v1`）、损坏的行（给出行·列）和过大的文件（200 万字符 / 4MB），并显示详细的拒绝原因。带 UTF-8 BOM 的备份也能读取；无法识别的条目、错误日期、不存在的工作单位与超出范围的数字（如时薪 1,000 万韩元）会先警告再修正。
- **按工作单位筛选的统计摘要**：工资·统计的结算摘要显示**平均时薪**（按工时加权）、**周休津贴占比**（占税前）、**相对最低工资**（按各年度工时加权）和**总工时**，结算文本导出也增加 `[통계]` 行。全部视图与工作单位筛选分别计算。
- **深度审计修复**
  - 目标进度因实发×100 溢出显示 `-100%`，以及目标合计溢出。
  - CSV 公式注入：以 `\r`/`\n` 开头或前导空格后为 `=` 的单元格也加 `'`；换行按 RFC 4180 保留在引号内。
  - 带 UTF-8 BOM 的 JSON 备份恢复失败（解析器停在 BOM）已修复；JSON 语法错误给出第几行第几列。
  - 200 HTML 更新回退因 HTML 引号失败已修复；缓存更新 APK 的 SHA-256 不一致时删除损坏文件。
  - 休息时间等于或超过总工时时误报“满足标准”（改为警告）；开始=结束的班次被算成 24 小时（改为 0 分）。
  - 文档解析器把 `근무지 주소` 误当名称 `주소`、`(근무지) ○○편의점` 处理不当，以及超长文档上限（前 100,000 字并提示）。
  - WCAG 非文本对比度 3:1：深色选择标签边框（2.90→3.40）、浅色/深色滑块轨道（2.42/2.69→3.53/3.51）、浅色周日红（`#C62828`，surface_high 4.88）。
- **JVM 检查 1,009 项**（v0.0.3 823 项 + v0.0.4 186 项）。

## 文档扫描 · 照片 OCR · 自动填写（v0.1.1）
- **端侧 OCR（Tesseract 韩语+英语，默认）**：附加照片后点击 `[사진 글자 읽기 (기기 안)]`，APK 内置的 Tesseract4Android 4.9.0（Tesseract 5.5.1 · Leptonica 1.85.0）和官方 `tessdata_fast` 的 `kor`·`eng` 模型（约 5.5 MB）离线识别文字。支持 ABI 为 `arm64-v8a`·`armeabi-v7a`，照片不会离开设备。首次使用时把 assets 中的语言数据复制到应用私有目录（`filesDir/ocr/tessdata/`）。（[docs/OCR_DECISION.md](docs/OCR_DECISION.md)）
- **可选本人的 Gemini API 密钥 OCR（默认关闭）**：在 `[근무지 · 설정] → OCR` 卡片中输入·保存·删除本人的 Gemini API 密钥。只有保存密钥后照片识别画面才出现 `[Gemini API로 읽기]`，点击后先确认「照片将发送到 Google Gemini API（`gemini-2.5-flash`）」。密钥只保存在应用私有 `SharedPreferences`（`paycal_secret`），不进入备份 JSON、应用信息、更新、日志或分享，界面只显示末 4 位。应用代码、仓库、APK 中没有硬编码的 API 密钥。
- **照片照旧只存在应用内**：`사진 촬영`（`ACTION_IMAGE_CAPTURE` + 应用私有 `ScanProvider`）/ `사진 선택`（`ACTION_OPEN_DOCUMENT`）只把照片保存在应用内；不使用 OCR 的路径不会外传。
- **保留设备文字提取·剪贴板·分享辅助路径**：用设备自带文字提取（三星文字提取、OPPO/ColorOS 智能文字、Google Lens、iPhone 实况文本）复制的文档文字会被剪贴板自动检测，解析器读到 2 个以上不同项目时显示摘要横幅与 `[복사한 글자로 자동 기입]`。从其他应用分享文字并选择 PayCal（`ACTION_SEND text/plain`）会直接打开粘贴窗口，无需额外权限。
- **韩文解析器**（`DocumentParser.java`）：读取单位名称、时薪、月薪、基本工资、周休津贴、加班/夜间/节假日津贴、餐补、国民年金/健康保险/长期疗养/雇用保险、所得税/地方所得税/3.3%、扣除合计、实领金额、工作时间（含跨午夜）、工作日、休息时间、发薪日、结算起始日、5 人以上与否。处理 OCR 误认（`O/o→0`、`I/l/|→1`）、`10, 320` 逗号空格、缺少 `원`、制表符·换行、2027 年合同措辞、区分 `2027년 최저시급 10,700원` 提示与实际时薪、`정산 기간: 매월 25일~...`、单行 `근무요일: 월~금 09:00~15:00`。
- **确认后再应用**：OCR 结果整理后直接交给 `DocumentParser`，在**不透明预览·确认对话框**中修改并点击 `[반영]` 才保存。解析不到值时把识别文字填入粘贴编辑框。文档中没有的值不猜测；只有月薪时按 `月薪 ÷ 209 小时` 反算并说明。工资单餐补可能是月合计时会提示。
- **真机未验证**：真机上的 Tesseract 韩语识别准确度、速度、内存、原生崩溃与 Gemini API 实际调用未在本构建环境（无 KVM）验证；JVM 测试只覆盖内置文件哈希、预处理、请求/响应解析、密钥不暴露与源码连接。

## 已核实的法定数值（官方来源）

| 项目 | 数值 | 来源 |
| --- | --- | --- |
| 2026 年最低工资 | **10,320 韩元/小时** · 月换算 2,156,880 韩元（209 小时） | 雇用劳动部公告第 2025-47 号（2025-08-05） |
| 2027 年最低工资 | **10,700 韩元/小时** · 月换算 2,236,300 韩元（209 小时） | 雇用劳动部公告第 2026-60 号（2026-08-05） |
| 国民年金（本人） | 4.75%（合计 9.5%） | 国民年金公团 / 4insure.or.kr |
| 健康保险（本人） | 3.595%（合计 7.19%） | 国民健康保险公团 2026 年费率通知 |
| 长期疗养保险 | 健康保险费的 13.14%（工资的 0.9448%） | 国民健康保险公团 |
| 雇佣保险（本人） | 0.9%（失业给付） | 国民年金公团 / 4insure.or.kr |
| 3.3% 扣除 | 所得税 3% + 地方所得税 0.3% | 所得税法 / 地方税法 |
| 公休日 | 2026 年 22 天（补休 4）· 2027 年 24 天（补休 7） | 《官公署公休日规定》总统令第 36290 号（2026-04-30 修订，新增劳动节·制宪节）、2026-06-03 地方选举日、历书 |

- 若时薪低于当年最低工资，会在工作单位列表、结算摘要和班次编辑中提示（例如 2027 年班次时薪 10,320 韩元 →
  “比 2027 年最低时薪 10,700 韩元低 380 韩元”）。
- 完整来源链接、公休日表与竞品基准（한눈 계산기、알바몬、알바천국、시급노트、WorkersNote 等）见 [docs/SOURCES.md](docs/SOURCES.md)。

## 计算规则

- **周休津贴**（按工作单位、按周一至周日的一周、与用人单位规模无关）：一周满 15 小时且无缺勤 → `min(周工时, 40h) ÷ 40 × 8h × 时薪`（四舍五入到韩元）。
  例：14 小时 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多个工作单位**分别**判定。
- **完整周规则**：即使结算起始日 25 日等使结算期跨越一周，周休津贴和每周 40 小时加班也按**完整周一至周日**判定，并且只计入**周日所属的结算期（日历月）一次**。期间外的工作日只用于判定，不计入基本工资（与시급노트同标准）。
- **加成（仅常时 5 人以上单位）**：加班（日超 8 小时或周超 40 小时）×0.5、夜间（22:00–06:00）×0.5、休息日 8 小时内 ×0.5（1.5 倍）、超过 8 小时 ×1.0（2 倍）。不足 5 人无加成。休息日+夜间+超 8 小时分别累加，休息日工作不计入每周 40 小时加班。
- **扣除**：无 / 3.3% / 四大保险（2026 年本人费率）。各项先舍去韩元以下再舍去 10 韩元以下。餐补视为免税，不计入扣除对象。
- **结算起始日 1–28**：1 即 1 日至月末；25 即每月 25 日至次月 24 日。跨 2026-12-25–2027-01-24 时会同时提示 2026 年 10,320 韩元和 2027 年 10,700 韩元最低工资。

## 下载与安装

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.3.7.apk` 与 `PayCal-0.3.7.apk.sha256`
- 发行说明：[docs/releases/v0.3.7.md](docs/releases/v0.3.7.md)
- 安装前请校验 SHA-256。签名：仅 APK Signature Scheme v3（minSdk 28）。
- 应用内 `[근무지 · 설정] → 앱 업데이트` 检查 GitHub `WaraGe/PayCal`，校验 SHA-256 后才打开安装界面。

## 权限与隐私

- 仅声明 **2 个权限**：`INTERNET`（更新检查）与 `REQUEST_INSTALL_PACKAGES`（打开更新安装界面）。
- 不申请存储、位置、联系人、相机权限。照片仅通过系统选择器（`ACTION_OPEN_DOCUMENT`）或应用私有临时文件（`ScanProvider`，`cache/scans/capture.jpg`）处理，不会外传（下方可选 Gemini API 模式除外）。
- 所有记录与设置只保存在本机（`SharedPreferences`）；备份 JSON 仅在你自己导出的文件/文字中流转。
- **照片 OCR 与 Gemini API 密钥（可选）**：端侧 OCR 完全离线，不外传照片。只有保存本人的 Gemini API 密钥并点击 `[Gemini API로 읽기]`（经确认窗口）时照片才会发送到 Google Gemini API，并使用本人密钥的用量和计费。密钥只保存在应用私有 `SharedPreferences`（`paycal_secret`），不进入备份 JSON、应用信息、更新、日志或分享，应用代码/仓库/APK 中没有硬编码密钥。

## 构建与测试

要求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。无需 Gradle。

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（2,422 项检查）
```

签名（仅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.3.7.apk paycal-unsigned.apk
```

发布用密钥库位于仓库外 `/workspace/paycal-keystore/`（切勿提交 `*.jks`、`keystore.env`）。

## 设计规则

- **仅纯中性单色背景**：浅色 `#F5F6F8`，深色 `#0E1014`。无渐变、无光球、无着色底。工作单位颜色标签与公休日红/周六蓝只出现在日历格和徽章内。
- **Liquid Glass 框架**：底部坞 `dock_glass_pct` 与卡片 `card_glass_pct` 两个独立滑块（0% 不透明 → 100% 完全透明），外阴影裁剪在玻璃路径之外。
- **所有对话框始终不透明**（`GlassOpacity.DIALOG_PERCENT = 0`），与两个滑块无关。

## 项目结构

```
AndroidManifest.xml        package dev.warage.paycal · 5 个 <activity-alias> 启动图标
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/paycal/
  MainActivity.java         4 标签 Liquid Glass 界面（日历 · 工资/统计 · 扫描 · 设置）
  PayRules.java            2026·2027 最低工资、保险/3.3% 费率、常量（纯 Java）
  Holiday.java             2026·2027 韩国公休日表（纯 Java）
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   模型
  PayCycle.java            结算起始日 1–28、周一至周日周区间
  PayCalculator.java       周休津贴 · 加成 · 扣除 · 每周表（纯 Java，完整周规则）
  PaydayCountdown.java / MonthComparison.java   发薪日 D-day·较上月徽章（纯 Java）
  GoalProgress.java        月目标实领额进度条（纯 Java，v0.0.3）
  BreakRule.java           劳动基准法第54条休息时间自动建议（纯 Java，v0.0.3）
  BackupValidator.java     JSON 备份恢复前校验（详细拒绝原因·警告）（纯 Java，v0.0.4）
  PayStats.java            按工作单位筛选的统计摘要（平均时薪·周休占比·最低工资对比）（纯 Java，v0.0.4）
  WeeklyAudit.java         每周周休津贴明细·漏损检查（不足时间·机会·缺勤/关闭损失）（纯 Java，v0.0.5）
  RecentMonths.java        近6个月对比与年度累计摘要（平均·最高月·累计）(纯 Java, v0.0.7)
  ShiftSearch.java        结算期间工时记录快速搜索（工作地点·备注·日期，NFC·AND·税前估算徽章）(纯 Java, v0.0.8/v0.0.9)
  AppFacts.java            应用信息卡用的版本·权限·已保存记录数摘要 (纯 Java, v0.1.0)
  RestoreDelta.java        JSON 备份恢复完成摘要 — 与恢复前本机·上次 JSON 备份的数量及内容指纹差异 (纯 Java, v0.2.1/v0.2.2)
  ShiftPlanner.java        复制上周同星期·复制到其他日期(copyDay)·按星期重复登记（纯 Java）
  ScanIntake.java          剪贴板文档检测·摘要（纯 Java）
  CalendarGrid.java        月历格（公休日、今天、班次标签）
  Json.java / PayStore.java            JSON 备份/恢复、存储、CSV 工资单
  DocumentParser.java      韩文工资单/合同文本解析器（纯 Java）
  OcrSpec.java             OCR 规格、内置文件哈希、缩放与文字整理（纯 Java, v0.1.1）
  LocalOcr.java            端侧 Tesseract OCR 封装（复制 assets/tessdata、TessBaseAPI）
  OcrPrefs.java            用户本人 Gemini API 密钥的仅应用私有存储（paycal_secret）
  GeminiOcr.java           可选 Gemini API OCR 请求/响应与密钥遮蔽（纯 Java, v0.1.1）
  DateTimeInput.java       日期·时间选择器值转换（星期标签·ISO·HH:MM·默认值·无效值防护）（纯 Java, v0.1.2）
  PhotoOrientation.java    照片 EXIF 方向（1~8）旋转·翻转·横竖互换规则（纯 Java, v0.1.3）
  SafePrefs.java           SharedPreferences getAll() 类型安全读取（纯 Java, v0.1.4）
  ScanProvider.java        相机拍摄用应用私有 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   公共 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   应用内更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 种可选启动图标
res/                       values(-night) colors/styles、矢量图标、5 套 mipmap 图标
assets/tessdata/           번들 OCR 언어 데이터 kor·eng (tessdata_fast, Apache-2.0)
libs/tesseract4android/   Tesseract4Android 4.9.0 classes.jar + arm64-v8a·armeabi-v7a JNI .so
tests/                     PayCalTest.java + run-tests.sh（2,422 项检查）
tools/make_icons.py        生成 5 种图标（PIL）
docs/SOURCES.md            官方来源、公休日表、竞品基准
docs/OCR_DECISION.md       OCR 决定：v0.1.1 采用端侧 Tesseract 的依据、文件哈希、可选 Gemini API 密钥模式
docs/releases/v0.2.2.md    v0.2.2 发行说明（剩余 TOCTOU·HTML5 数字引用·ASCII 大小写·SHA-256 备份指纹）
docs/releases/v0.2.1.md    v0.2.1 发行说明（码点标签预算·MAX_AT_MS·C1·O_NOFOLLOW·恢复摘要）
docs/releases/v0.1.4.md    v0.1.4 发行说明（HTML5 空注释·SafePrefs 类型安全·6 周月份格子预算·班次复制）
docs/releases/v0.1.3.md    v0.1.3 发行说明（一屏日历·4 标签，EXIF 旋转校正·OCR 稳健性）
docs/releases/v0.1.2.md    v0.1.2 发行说明（按钮式日历·时间滚轮选择器、全画面 [수정] 按钮）
docs/releases/v0.1.1.md    v0.1.1 发行说明（端侧韩语 OCR、本人 Gemini API 密钥 OCR）
docs/releases/v0.0.7.md    v0.0.7 发行说明（v0.0.6 → v0.0.6.md, v0.0.5 → v0.0.5.md, v0.0.4 → v0.0.4.md）
docs/releases/v0.0.5.md    v0.0.5 发行说明（v0.0.4 → v0.0.4.md）
CHANGELOG.md               v0.2.1 变更记录
```

## v0.0.7 未验证的内容

- v0.0.7 的近6个月对比·年度累计迷你卡、工作地点状态徽章、KMP/环形 HTML 扫描器、重复 id 线性解码等改动仅通过 JVM 纯 Java 测试与源码连接验证，未在真机画面运行验证。


- v0.0.6 的日期详情模板一键标签、恢复摘要卡、周休合计徽章、SAF 保存时重建/结束恢复仅通过 JVM 纯 Java 测试、本地 HTTP 服务器与源码连接验证，未在真机画面运行验证。


- v0.0.5 的周休漏损提示框·周次标签原因、长按日期复制窗口、同时一个对话框·重建时恢复所选日期/编辑输入框、800KB HTML 回退仅通过 JVM 纯 Java 测试、本地 HTTP 服务器与源码连接验证，未在真机画面运行验证。
- v0.0.4 的备份预校验提示（粘贴·文件）、工作单位筛选统计摘要、损坏 APK 删除、200 HTML 更新回退仅通过 JVM 测试、本地 HTTP 服务器与源码连接验证，未在真机画面运行验证。
- 真机（OPPO Pad Mini OPD2515 等）或模拟器的界面渲染与触控行为未在此构建环境验证（无 KVM）。仅验证了 1496 项 JVM 单元测试、构建与签名。
- 360dp 日历压缩规则通过数值（格子 45.7dp、标签文字余量 36.7dp）和源码检查，但实际字体渲染与触控区域需真机确认。较长公休日名称在格内省略，完整名称显示在详情对话框。
- 剪贴板自动检测、文字分享 Intent（`ACTION_SEND`）和设备自带文字提取应用的组合未在真机运行验证。
- v0.0.3 的目标进度条、休息助手实时更新、分享面板（`ACTION_SEND`）、文件保存窗口期间画面重建的状态保留仅通过 JVM 计算与源码连接验证，未在真机画面运行验证。
- 有意不包含应用内直接读取照片的 OCR（采用设备自带文字提取复制·分享方式）。
- 2028 年以后的公休日与最低工资尚未公告，未纳入（最低工资提示沿用 2027 年数值）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
