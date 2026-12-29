<div align="center">

# PayCal

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal 图标">

在日历中记录排班，按工作地点估算韩国的工资、津贴、扣款和实发金额。

当前版本：**v0.6.0**（`versionCode 60`）

**v0.6.0 新功能**：记住每个分区 `ⓘ` 帮助的展开状态（重新创建界面、切换标签后仍保持，并清理 `help.*` 白名单）。点击最近下载记录中**失败或已取消的行**会打开详情对话框，显示时间、结果、文件、清理后的完整原因（最多 200 字）和按分类给出的下一步，并提供**[重新下载]**快捷按钮。下载更新时在进度行下方显示**单色横向进度条**（已知总量时 0~100% 确定进度，未知时不确定，取消、完成或失败时隐藏）。迟到的[取消下载]不会再自动打开安装界面，旧工作线程的 `finally` 也不会清除新下载的取消状态。仍无新增权限（共 2 个），纯色 `#FFFFFF`/`#000000` 背景和透明水晶玻璃底栏保持不变。

**v0.6.0 补充**：交叉补丁 — 来自 SmoothOS v0.5.4 · PadCTS v1.3.14 · PadFont v1.3.12 的下载记录详情对话框、横向进度条和迟到取消处理。审计修复 — 结果送达瞬间的迟到取消不再打开安装界面（`CANCEL_TOO_LATE`），旧工作线程的 `finally` 不再清除取消标志（`downloadWorker == Thread.currentThread()`）。

**v0.5.9 新功能**：分区标题旁的纯字符 `?` 帮助切换改为**线性圆形 `ⓘ` 信息图标**（24dp，48dp 触摸，展开时变为关闭 `×` 并强调颜色）。折叠面板标题行**点按标题、空白、箭头及其下方任意位置都能展开/收起**，箭头图像不接收点击、焦点或 TalkBack。更新下载的**进度与重试编号放入不可变 `UpdateCenter` 快照**，画面重建后仍继续显示；最近 **3 条下载结果**（成功·取消·失败 — 时间·文件·原因）会保存并在 UPDATE 卡片和诊断中以 `다운로드 기록 (최근 3건)` 显示，可用 `[다운로드 기록 지우기]` 清除。修复 `Authorization: Bearer ghp_…` 被双重脱敏成 `Bearer ******` 的错误，统一为 `Bearer ***`。无新增权限（仍为 2 个）、纯色 `#FFFFFF`/`#000000` 画布与水晶玻璃标签栏保持不变。

**v0.5.9 补充**：交叉补丁 — 采用 SmoothOS v0.5.3 · PadCTS v1.3.14 · PadFont v1.3.11 的 `ⓘ` 图标、折叠面板整行点击、进度快照、下载记录与 `Bearer ***` 规范化。审计修复 — 进度回调持续送达被 adopt 的新画面（`onDownloadProgress`），`DownloadHistory` 安全拒绝损坏或类型错误的记录并对原因与文件名做令牌脱敏。

**v0.5.8 新功能**：当检查记录有**2 条以上失败**时，每条失败行下方会显示该分类的**下一步**说明（`下一步: …` — 离线、HTTP 403、超时沿用原有指引，其余失败显示 `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`），失败详情对话框也会对所有失败显示下一步。按下**[取消下载]**后，在结果返回前会停止更新进度并保持 **취소하는 중…** 状态，取消耗时（ms）会出现在结果提示与诊断中（`다운로드 취소: 124ms`）。若按下取消时下载与验证已经完成，不再自动打开安装界面，而是保留已下载的 APK。令牌脱敏现在从 1 个字符起遮盖 `AUTH_HEADER` 的值（`X-Api-Key: ab` → `***`），记录为空时也不会清除已记住的筛选。进度节流改用单调时钟；无新增权限（仍为 2 个）、纯色 `#FFFFFF`/`#000000` 画布与水晶玻璃标签栏保持不变。

**v0.5.8 补充**：交叉补丁 — 采用 PadFont v1.3.10 · PadCTS v1.3.13 · SmoothOS v0.5.2 的 `AUTH_HEADER` 最小 1 字符脱敏、空记录筛选保留与 `storeVerifiedApk`/`.part` 清理。审计修复 — 延迟取消不再自动打开安装界面，并加固取消中的 TalkBack 说明、进度冻结、重建恢复与 `[清除记录]` prefs 防护。

**v0.5.7 新功能**：下载重试等待时，进度行会显示 **正在重试 1/2 — 连接中断，正在重新下载…**，并可通过 **[取消下载]** 按钮中断工作线程，立即唤醒 800 ms 的等待并只删除 `.part` 文件（之前验证过的 APK 保留）。主屏幕小组件会在 5 秒撤销窗口结束后自行重绘，把“点按以撤销”提示恢复为状态提示，状态行的触摸区域扩大到 48dp（无新增权限）。**[分享诊断]** 使用标题 `PayCal v0.5.7 진단` 与一行前言（所选筛选 · 最近成功率），没有可分享的应用时提示 `공유 앱이 없어 복사했습니다`。历史与诊断中的失败原因经过**令牌脱敏**（`maskTokens` — GitHub 令牌、Authorization/Bearer、URL 凭据和敏感查询参数 → `***`，幂等），超时显示为 **시간 초과 (16초 예산)**。进度容量也改用十进制 `MB`。数量徽标、最近成功率、**[重试]**、下一步提示、完整日历、小组件、一键记录、未入账确认、分笔入账、每周预计、退职金、OCR、备份、玻璃设置、水晶玻璃标签栏、间距规则、2 个权限、不透明对话框、5 种图标与纯色画布保持不变。

**v0.5.7 补充**：交叉补丁 — 采用 SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9 的分享模板、令牌脱敏与 16 秒预算标签。审计修复 — 剩余预算不足时以 `download timeout` 结束，进度容量改为十进制 MB，小组件过期在时钟回退时不会清除仍有效的撤销。

**v0.5.6 新功能**：更新 APK 的下载更稳定 — APK 先流式写入 `cache/updates/PayCal-<版本>.apk.part`，**最多重试 3 次**（失败后暂停 800 ms → 1,600 ms），**声明的 Content-Length 超过 64 MB 时读取前即拒绝**，**`short read` 会重试**，**存储空间不足（ENOSPC）立即停止**，并设有**整个下载 3 分钟的时间预算**。无论成功或失败都不会留下 `.part`，只有大小、SHA-256 和 APK 结构全部通过后才改名为待安装文件。**[复制诊断]** 与 **[分享诊断]** 的正文新增**检查摘要**（`全部 3 · 成功 2 · 失败 1 · 最近 3 次中成功 2 次 (67%)`），检查耗时（ms）改用单调时钟测量，更改设备时间也不会波动。**数量徽标**、**最近成功率**、**[重试]** 按钮、下一步提示、完整日历、主屏幕小组件、一键记录、未入账确认、分笔入账、每周预计工资、退职金、OCR、备份、玻璃透明度设置、水晶玻璃标签栏、五条间距规则、2 个权限、不透明对话框、5 种图标与纯色 `#FFFFFF`/`#000000` 画布保持不变。

**v0.5.6 补充**：交叉补丁 — `UpdateCheck.remainingMs`/`hopTimeout`/`expired` 安全处理时钟减法溢出和 1 纳秒边界，`openFollowingRedirects` 在所有非返回路径关闭套接字，`downloadAttempt` 遇到未捕获的 `Error` 也会清理 `.part`。审计修复 — 记录的 `ms`/`at` 只读取 JSON 整数，检查耗时用单调时钟（`nanoTime`）测量，待安装 APK 的 prefs 写入失败时不再提示成功，并新增 ENOSPC 提示文案。

## 下载与安装

<div align="left">

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.6.0.apk` 与 `PayCal-0.6.0.apk.sha256`
- 发行说明：[docs/releases/v0.6.0.md](docs/releases/v0.6.0.md)
- 安装前请校验 SHA-256。签名：仅 APK Signature Scheme v3（minSdk 28）。

</div>

## 快速开始

<div align="left">

1. 在设置中添加工作地点，填写时薪、结算起始日、单位规模和扣款方式。
2. 选择日历日期，输入上下班和休息时间。常用班次可保存为模板。
3. 核对基本工资、周休津贴及加班、夜班和节假日补贴。可与上月比较。金额为估算值，请与工资单核对。

</div>

### 扫描工资单或劳动合同

拍照或选择图片。设备端 OCR 可离线识别韩文和英文，保存前请核对单位和金额。只有填写自己的密钥并确认发送后，可选的 Gemini OCR 才会将照片发送给 Google。

## 权限与隐私

<div align="left">

- 仅声明 **2 个权限**：`INTERNET`（更新检查）与 `REQUEST_INSTALL_PACKAGES`（打开更新安装界面）。
- 不申请存储、位置、联系人、相机权限。照片仅通过系统选择器（`ACTION_OPEN_DOCUMENT`）或应用私有临时文件（`ScanProvider`，`cache/scans/capture.jpg`）处理，不会外传（下方可选 Gemini API 模式除外）。
- 所有记录与设置只保存在本机（`SharedPreferences`）；备份 JSON 仅在你自己导出的文件/文字中流转。
- **照片 OCR 与 Gemini API 密钥（可选）**：端侧 OCR 完全离线，不外传照片。只有保存本人的 Gemini API 密钥并点击 `[使用 Gemini API 识别]`（经确认窗口）时照片才会发送到 Google Gemini API，并使用本人密钥的用量和计费。密钥只保存在应用私有 `SharedPreferences`（`paycal_secret`），不进入备份 JSON、应用信息、更新、日志或分享，应用代码/仓库/APK 中没有硬编码密钥。

</div>

<details>
<summary>计算规则</summary>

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

<div align="left">

- 若时薪低于当年最低工资，会在工作单位列表、结算摘要和班次编辑中提示（例如 2027 年班次时薪 10,320 韩元 →
  “比 2027 年最低时薪 10,700 韩元低 380 韩元”）。
- 完整来源链接、公休日表与竞品基准（한눈 계산기、알바몬、알바천국、Sigeup Note、WorkersNote 等）见 [docs/SOURCES.md](docs/SOURCES.md)。

</div>

## 计算规则

<div align="left">

- **周休津贴**（按工作单位、按周一至周日的一周、与用人单位规模无关）：一周满 15 小时且无缺勤 → `min(周工时, 40h) ÷ 40 × 8h × 时薪`（四舍五入到韩元）。
  例：14 小时 54 分 → 0；15h → 30,960；20h → 41,280；24h → 49,536；22.5h → 46,440；45h → 上限 40h，82,560。多个工作单位**分别**判定。
- **完整周规则**：即使结算起始日 25 日等使结算期跨越一周，周休津贴和每周 40 小时加班也按**完整周一至周日**判定，并且只计入**周日所属的结算期（日历月）一次**。期间外的工作日只用于判定，不计入基本工资（与Sigeup Note同标准）。
- **加成（仅常时 5 人以上单位）**：加班（日超 8 小时或周超 40 小时）×0.5、夜间（22:00–06:00）×0.5、休息日 8 小时内 ×0.5（1.5 倍）、超过 8 小时 ×1.0（2 倍）。不足 5 人无加成。休息日+夜间+超 8 小时分别累加，休息日工作不计入每周 40 小时加班。
- **扣除**：无 / 3.3% / 四大保险（2026 年本人费率）。各项先舍去韩元以下再舍去 10 韩元以下。餐补视为免税，不计入扣除对象。
- **结算起始日 1–28**：1 即 1 日至月末；25 即每月 25 日至次月 24 日。跨 2026-12-25–2027-01-24 时会同时提示 2026 年 10,320 韩元和 2027 年 10,700 韩元最低工资。

</div>

</details>

<details>
<summary>构建与测试</summary>

要求：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。无需 Gradle。

<div align="left">

```bash
./build.sh                 # → paycal-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（3,357 项检查）
```

</div>

签名（仅 v3）：

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.6.0.apk paycal-unsigned.apk
```

</div>

发布用密钥库位于仓库外 `/workspace/paycal-keystore/`（切勿提交 `*.jks`、`keystore.env`）。

</details>

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。

[旧版说明](https://github.com/WaraGe/PayCal/blob/2098c16661cecb5aa1aa0608d969ce93923d22e4/README.zh-CN.md)

<details>
<summary>更多链接</summary>

[v0.3.5](docs/releases/v0.3.5.md) · [v0.3.4](docs/releases/v0.3.4.md) · [v0.3.3](docs/releases/v0.3.3.md) · [v0.3.2](docs/releases/v0.3.2.md) · [v0.3.1](docs/releases/v0.3.1.md) · [v0.3.0](docs/releases/v0.3.0.md) · [v0.2.9](docs/releases/v0.2.9.md) · [v0.2.8](docs/releases/v0.2.8.md) · [v0.2.7](docs/releases/v0.2.7.md) · [v0.2.6](docs/releases/v0.2.6.md) · [docs/BENCHMARK.md](docs/BENCHMARK.md) · [docs/OCR_DECISION.md](docs/OCR_DECISION.md)

</details>

</div>
