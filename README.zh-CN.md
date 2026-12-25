# PayCal

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**工时 · 时薪 · 周休津贴日历** — 面向店铺与兼职的极简工资计算器（纯 Java Android 应用，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 图标">

PayCal 像 **Naver 日历一样清晰**的月历上记录班次，并按韩国 2026·2027 年最低工资、法定公休日、《劳动基准法》
的周休津贴（주휴수당）与加班/夜间/休息日加成、3.3% 或四大保险扣除，计算出预计实发工资。

当前版本：**v0.0.4**（`versionCode 4`）· 包名 `dev.warage.paycal` · 许可证 GPL-3.0-only

## 标签页与分区

| 标签 | 分区 | 作用 |
| --- | --- | --- |
| **캘린더（日历）** | 今天 · 本月摘要 · 月历 · `WEEKS` · `QUICK ADD` | 周日至周六的月历格：**周日与公休日为红色日期**，**周六为蓝色**，**今天为实心圆**。格内有公休日名称（`삼일절`、`대체·삼일절`、`추석`…）和带工作单位色条的班次标签（`6h`）与当日预计（`6.5만`）。摘要卡显示本月预计实发、总工时、周休津贴、出勤日、**较上月 ±韩元 徽章**、**下个发薪日 `D-N` / `지급일!` 徽章**。每周摘要（完整周一至周日）。点日期打开不透明详情对话框（修改/删除班次、`+ 근무 추가`、**复制上周同星期**，今天则为 `지금 출근/퇴근`）。模板一键登记、**按星期批量重复登记（周一至周五等，1·2·4·8 周）**、打卡计时器。 |
| **급여·통계（工资·统计）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 按结算月与工作单位筛选的结算摘要（税前、预计实发、扣除、天数/工时）、逐项明细（基本工资、周休津贴、加班、夜间、休息日加成、餐补、缺勤扣款、扣除）、按工作单位汇总、每周周休津贴表（是否满 15 小时、是否全勤、金额）、CSV 工资单复制/保存、JSON 备份复制/保存/恢复。 |
| **근무지·설정（工作单位·设置）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 照片附加 + 设备自带文字提取复制后的剪贴板自动检测·文字分享·解析自动填写（见下）、多工作单位管理（颜色·时薪·休息·5 人以上·周休津贴·税扣方式·结算起始日·**发薪日**·餐补·缺勤扣款）、班次模板、打卡计时器、主题（深色/浅色/自动）、两个 Liquid Glass 滑块、5 种应用图标、应用内更新。 |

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

## 文档扫描 · 自动填写（如实说明 v0.0.2 范围）

- **v0.0.2 仍没有在应用内直接读取照片文字的 OCR 引擎。** 我们评估了 ML Kit 韩语捆绑包（传递依赖 98 个、AndroidX/Play Services/Firebase，无 Play Services 的设备受限）和 Tesseract4Android（AAR 12.8 MB + 韩语模型 1.7 MB fast / 12.5 MB best，真机准确度未验证），为了保持纯 `javac/d8` 构建、最小权限和离线运行而未采用（[docs/OCR_DECISION.md](docs/OCR_DECISION.md)）。
- **照片照常附加**：用 `사진 촬영` / `사진 선택` 把工资单或劳动合同照片仅保存在应用内（不外传）。应用内的 **[사진에서 글자 복사하는 방법]** 提供用设备自带文字提取（Galaxy 文本提取、OPPO/ColorOS 智能文本、Google 镜头、iPhone 实况文本）复制的 4 个步骤。
- **剪贴板自动检测**：用设备文字提取复制后回到 PayCal，应用会读取剪贴板；若解析器能读出 2 个以上不同项目，就显示摘要横幅和 `[복사한 글자로 자동 기입]`。问候语或仅一个项目不会提示。从其他应用**分享**文字并选择 PayCal（`ACTION_SEND text/plain`）会直接打开发挥粘贴窗口——不增加权限。
- **韩文解析器增强**（`DocumentParser.java`）：单位名称、时薪、月薪、基本工资、周休津贴、加班/夜间/休息日津贴、餐补、国民年金/健康保险/长期疗养/雇佣保险、所得税/地方所得税/3.3%、扣除合计、实发金额、工作时间（跨午夜）、工作日、休息时间、发薪日、结算起始日、是否 5 人以上。v0.0.2 支持 OCR 误认（`O/o→0`、`I/l/|→1`）、逗号空格（`10, 320`）、缺少 `원`、制表符和换行、2027 年合同措辞，避免把 `2027년 최저시급 10,700원` 说明当作实际时薪，并解析 `정산 기간: 매월 25일~...` 和一行的 `근무요일: 월~금 09:00~15:00`。
- 文档中没有的数值**绝不猜测**。只有月薪时按 `月薪 ÷ 209 小时` 反推并标明事实。必须在**不透明的预览·确认对话框**中核对/修改后按 `[반영]` 才会保存；提示工资单餐补可能是月合计。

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

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.4.apk` 与 `PayCal-0.0.4.apk.sha256`
- 安装前请校验 SHA-256。签名：仅 APK Signature Scheme v3（minSdk 28）。
- 应用内 `[근무지 · 설정] → 앱 업데이트` 检查 GitHub `WaraGe/PayCal`，校验 SHA-256 后才打开安装界面。

## 权限与隐私

- 仅声明 **2 个权限**：`INTERNET`（更新检查）与 `REQUEST_INSTALL_PACKAGES`（打开更新安装界面）。
- 不申请存储、位置、联系人、相机权限。照片仅通过系统选择器（`ACTION_OPEN_DOCUMENT`）或应用私有临时文件（`ScanProvider`，`cache/scans/capture.jpg`）处理，不会外传。
- 所有记录与设置只保存在本机（`SharedPreferences`）；备份 JSON 仅在你自己导出的文件/文字中流转。

## 构建与测试

要求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。无需 Gradle。

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（1009 项检查）
```

签名（仅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.4.apk paycal-unsigned.apk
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
  MainActivity.java        3 标签 Liquid Glass 界面（日历 · 工资/统计 · 工作单位/设置）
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
  ShiftPlanner.java        复制上周同星期·按星期重复登记（纯 Java）
  ScanIntake.java          剪贴板文档检测·摘要（纯 Java）
  CalendarGrid.java        月历格（公休日、今天、班次标签）
  Json.java / PayStore.java            JSON 备份/恢复、存储、CSV 工资单
  DocumentParser.java      韩文工资单/合同文本解析器（纯 Java）
  ScanProvider.java        相机拍摄用应用私有 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   公共 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   应用内更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 种可选启动图标
res/                       values(-night) colors/styles、矢量图标、5 套 mipmap 图标
tests/                     PayCalTest.java + run-tests.sh（1009 项检查）
tools/make_icons.py        生成 5 种图标（PIL）
docs/SOURCES.md            官方来源、公休日表、竞品基准
docs/OCR_DECISION.md       OCR 评估结果与设备文字提取联动
docs/releases/v0.0.4.md    v0.0.4 发行说明
CHANGELOG.md               v0.0.4 变更记录
```

## v0.0.4 未验证的内容

- v0.0.4 的备份预校验提示（粘贴·文件）、工作单位筛选统计摘要、损坏 APK 删除、200 HTML 更新回退仅通过 JVM 测试、本地 HTTP 服务器与源码连接验证，未在真机画面运行验证。
- 真机（OPPO Pad Mini OPD2515 等）或模拟器的界面渲染与触控行为未在此构建环境验证（无 KVM）。仅验证了 1009 项 JVM 单元测试、构建与签名。
- 360dp 日历压缩规则通过数值（格子 45.7dp、标签文字余量 36.7dp）和源码检查，但实际字体渲染与触控区域需真机确认。较长公休日名称在格内省略，完整名称显示在详情对话框。
- 剪贴板自动检测、文字分享 Intent（`ACTION_SEND`）和设备自带文字提取应用的组合未在真机运行验证。
- v0.0.3 的目标进度条、休息助手实时更新、分享面板（`ACTION_SEND`）、文件保存窗口期间画面重建的状态保留仅通过 JVM 计算与源码连接验证，未在真机画面运行验证。
- 有意不包含应用内直接读取照片的 OCR（采用设备自带文字提取复制·分享方式）。
- 2028 年以后的公休日与最低工资尚未公告，未纳入（最低工资提示沿用 2027 年数值）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
