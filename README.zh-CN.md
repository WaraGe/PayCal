<div align="center">

# PayCal

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal 图标">

在日历中记录排班，按工作地点估算韩国的工资、津贴、扣款和实发金额。

当前版本：**v0.4.9**（`versionCode 49`）· 包名 `dev.warage.paycal` · 许可证 GPL-3.0-only

**v0.4.9 新功能**：更新卡片显示最近 3 条检查结果（成功/失败·时间·原因），并新增 [체인지로그 보기] 按钮，在高度上限 85% 的对话框中打开完整更新说明。[릴리스 페이지 열기] 独占一行，[주소 복사]·[공유] 放在第二行，在 600 dp 横向屏幕上也不会被截断。首页「지난주 복사」旁新增周一至周日星期重复芯片（单行横向滚动），可把所选日期的班次复制到同一周的那一天；5 秒 [되돌리기] 之后会出现 [다시 복사] 重试条。交叉补丁（PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24）— 更新下载主机精确限定为 `objects.githubusercontent.com`·`release-assets.githubusercontent.com`（移除 `*.githubusercontent.com`），`DOWNLOAD_URL_MAX` 2,048，更新说明标记线性清理，底栏震动时钟回退溢出防护，已安装签名指纹进程缓存，待安装 SHA-256 64 位十六进制校验，检查异常失败记录，重叠 Undo 冲突预先校验。清晰水晶玻璃底栏·5 大留白公式·2 个权限·不透明对话框·5 种图标·纯 `#FFFFFF`/`#000000` 画布保持不变。

**v0.4.9 补充**：交叉补丁 — `AppUpdater.isAllowedDownloadUrl`·`isTrustedUpdateHost` 精确主机匹配（拒绝 raw/user-images/gist 等，实际约 945 字符的 302 签名 Location 通过）、`stripLeadingMarker` 线性扫描、`TabBarMath.boundaryHapticDue` 先比较 now<last、`UpdateCenter.installedSignerFingerprint` 进程缓存·`pendingSha` 64 位十六进制校验·`startCheck` 异常记录、`HomeCalendar.undo` 冲突预检、纯 Java `UpdateHistory`（最近 3 条、拒绝损坏值、4 KB 上限）。现有功能、2 个权限与 v3 专用签名保持不变。

## 下载与安装

<div align="left">

- Releases：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.4.9.apk` 与 `PayCal-0.4.9.apk.sha256`
- 发行说明：[docs/releases/v0.4.9.md](docs/releases/v0.4.9.md)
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
sh tests/run-tests.sh      # 桌面 JVM 单元测试（2,763 项检查）
```

</div>

签名（仅 v3）：

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.4.9.apk paycal-unsigned.apk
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
