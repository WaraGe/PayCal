# PayCal

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**工时 · 时薪 · 周休津贴日历** — 面向店铺与兼职的极简工资计算器（纯 Java Android 应用，minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal 图标">

PayCal 像 **Naver 日历一样清晰**的月历上记录班次，并按韩国 2026·2027 年最低工资、法定公休日、《劳动基准法》
的周休津贴（주휴수당）与加班/夜间/休息日加成、3.3% 或四大保险扣除，计算出预计实发工资。

当前版本：**v0.0.1**（`versionCode 1`）· 包名 `dev.warage.paycal` · 许可证 GPL-3.0-only

## 标签页与分区

| 标签 | 分区 | 作用 |
| --- | --- | --- |
| **캘린더（日历）** | 今天 · 本月摘要 · 月历 · `WEEKS` · `QUICK ADD` | 周日至周六的月历格：**周日与公休日为红色日期**，**周六为蓝色**，**今天为实心圆**。格内有公休日名称（`삼일절`、`대체·삼일절`、`추석`…）和带工作单位色条的班次标签（`6h`）与当日预计（`6.5만`）。摘要卡显示本月预计实发、总工时、周休津贴、出勤日。每周摘要。点日期打开不透明详情对话框（修改/删除班次、`+ 근무 추가`，今天则为 `지금 출근/퇴근`）。模板一键登记与打卡计时器。 |
| **급여·통계（工资·统计）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 按结算月与工作单位筛选的结算摘要（税前、预计实发、扣除、天数/工时）、逐项明细（基本工资、周休津贴、加班、夜间、休息日加成、餐补、缺勤扣款、扣除）、按工作单位汇总、每周周休津贴表（是否满 15 小时、是否全勤、金额）、CSV 工资单复制/保存、JSON 备份复制/保存/恢复。 |
| **근무지·설정（工作单位·设置）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 文档照片附加 + 粘贴文本自动填写（见下）、多工作单位管理（颜色·时薪·休息·5 人以上·周休津贴·税扣方式·结算起始日·餐补·缺勤扣款）、班次模板、打卡计时器、主题（深色/浅色/自动）、两个 Liquid Glass 滑块、5 种应用图标、应用内更新。 |

## 文档扫描 · 自动填写（如实说明 v0.0.1 范围）

- **v0.0.1 不包含照片文字识别（OCR）。** 可用 `사진 촬영`（相机）/ `사진 선택`（相册）附加工资单或劳动合同照片
  （仅保存在应用内，不外传），应用内会明确写着“사진 인식(OCR)은 v0.0.2에서 연결됩니다”。端侧 OCR / Vision 引擎计划在 v0.0.2 接入。
- **现在就能用的自动填写**：将 iPhone 实况文本、Galaxy 文本提取等方式复制的工资单/合同文字粘贴到
  `[글자 붙여넣기로 자동 기입]`。纯 Java 韩文解析器（`DocumentParser.java`）会读取单位名称、时薪、月薪、基本工资、
  周休津贴、加班/夜间/休息日津贴、餐补、国民年金/健康保险/长期疗养/雇佣保险、所得税/地方所得税/3.3%、扣除合计、
  实发金额、工作时间（可跨午夜）、工作日、休息时间、发薪日、结算起始日、是否 5 人以上，并填入**不透明的预览·确认对话框**。
- 文档中没有的数值**绝不猜测**。只有月薪时按 `月薪 ÷ 209 小时` 反推时薪，并标明这一事实。必须由你核对/修改后按 `[반영]` 才会保存。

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

- **周休津贴**（按工作单位、按周一至周日的一周、与用人单位规模无关）：一周满 15 小时且无缺勤 → `min(周工时, 40h) ÷ 40 × 8h × 时薪`。
  例：14 小时 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多个工作单位**分别**判定。
- **加成（仅常时 5 人以上单位）**：加班（日超 8 小时或周超 40 小时）×0.5、夜间（22:00–06:00）×0.5、休息日 8 小时内 ×0.5（1.5 倍）、超过 8 小时 ×1.0（2 倍）。不足 5 人无加成。
- **扣除**：无 / 3.3% / 四大保险（2026 年本人费率）。各项先舍去韩元以下再舍去 10 韩元以下。餐补视为免税，不计入扣除对象。
- **结算起始日 1–28**：1 即 1 日至月末；25 即每月 25 日至次月 24 日。

## 下载与安装

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.1.apk` 与 `PayCal-0.0.1.apk.sha256`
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
sh tests/run-tests.sh      # 桌面 JVM 单元测试（488 项检查）
```

签名（仅 v3）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.1.apk paycal-unsigned.apk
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
  PayCalculator.java       周休津贴 · 加成 · 扣除 · 每周表（纯 Java）
  CalendarGrid.java        月历格（公休日、今天、班次标签）
  Json.java / PayStore.java            JSON 备份/恢复、存储、CSV 工资单
  DocumentParser.java      韩文工资单/合同文本解析器（纯 Java）
  ScanProvider.java        相机拍摄用应用私有 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   公共 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   应用内更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 种可选启动图标
res/                       values(-night) colors/styles、矢量图标、5 套 mipmap 图标
tests/                     PayCalTest.java + run-tests.sh（488 项检查）
tools/make_icons.py        生成 5 种图标（PIL）
docs/SOURCES.md            官方来源、公休日表、竞品基准
CHANGELOG.md               v0.0.1 变更记录
```

## v0.0.1 未验证的内容

- 真机（OPPO Pad Mini OPD2515 等）或模拟器的界面渲染与触控行为未在此构建环境验证（无 KVM）。仅验证了 488 项 JVM 单元测试、构建与签名。
- 窄屏手机上的日历格密度（约 44dp 格宽放日期、公休日、班次标签与工资）与平板上的余量需在真机确认。
- 照片 OCR 尚未实现（计划 v0.0.2）。相机拍摄、相册选择与文字粘贴解析已实现。
- 2028 年以后的公休日与最低工资尚未公告，未纳入（最低工资提示沿用 2027 年数值）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
