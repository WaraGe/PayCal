<div align="center">

# PayCal

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal icon">

Record shifts on a calendar to estimate wages, allowances, deductions and take-home pay for each workplace in South Korea.

Current version: **v0.4.9** (`versionCode 49`) · package `dev.warage.paycal` · license GPL-3.0-only

**New in v0.4.9**: The update card now keeps the last three check results (success/failure, time, reason) and gains a [체인지로그 보기] button that opens the full release notes in a dialog capped at 85% of the screen. [릴리스 페이지 열기] sits on its own row with [주소 복사] and [공유] on a second row so nothing clips on a 600 dp landscape screen. Next to 「지난주 복사」 on Home, Mon–Sun weekday repeat chips share one scrollable row and copy the selected day's shifts to that weekday in the same week; after the 5-second Undo, a [다시 복사] retry bar appears. Cross patches (PadCTS v1.3.4, PadFont v1.3.2, NextStop v0.1.24) — update download hosts are narrowed to exact `objects.githubusercontent.com` and `release-assets.githubusercontent.com` (`*.githubusercontent.com` removed), `DOWNLOAD_URL_MAX` 2,048, linear release-note marker stripping, tab-bar haptic clock-backwards overflow guard, process-cached installed signer fingerprint, 64-hex pending SHA-256 validation, failure record on check exceptions, and Undo conflict pre-validation. The full main calendar, one-tap recording & Undo, the clear crystal glass tab bar, 5-rule spacing, 2 permissions, opaque dialogs, 5 icons and the pure `#FFFFFF`/`#000000` canvas are unchanged.

**Also in v0.4.9**: Cross patches — exact-host `AppUpdater.isAllowedDownloadUrl`/`isTrustedUpdateHost` (raw/user-images/gist rejected; the real ~945-character 302 signed Location passes), linear `stripLeadingMarker` scanning, `TabBarMath.boundaryHapticDue` now<last pre-check, `UpdateCenter.installedSignerFingerprint` process cache, 64-hex `pendingSha` validation and `startCheck` exception record, `HomeCalendar.undo` conflict pre-validation, pure-Java `UpdateHistory` (3 newest records, corrupt values rejected, 4 KB cap). Existing features, the 2 permissions and the v3-only signature are unchanged.

## Download & install

<div align="left">

- Releases: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.4.9.apk` and `PayCal-0.4.9.apk.sha256`
- Release notes: [docs/releases/v0.4.9.md](docs/releases/v0.4.9.md)
- Verify SHA-256 before installing. Signature: APK Signature Scheme v3 only (minSdk 28).

</div>

## First steps

<div align="left">

1. Add your workplace, hourly rate, pay period start date, business size and deductions in Settings.
2. Choose a calendar date and enter start, finish and break times. Save recurring shifts as templates.
3. Review base pay, weekly holiday allowance and overtime, night and holiday premiums. Compare months and check any difference against your payslip. Amounts are estimates.

</div>

### Scan a payslip or contract

Take or select a photo. On-device OCR reads Korean and English offline. Check the extracted workplace and amounts before saving. Optional Gemini OCR sends the photo to Google only after you supply a key and confirm the transfer.

## Permissions & privacy

<div align="left">

- Only **2 permissions**: `INTERNET` (update check) and `REQUEST_INSTALL_PACKAGES` (system install screen for updates).
- No storage, location, contacts or camera permissions. Photos come from the system picker (`ACTION_OPEN_DOCUMENT`) or an app-private capture file (`ScanProvider`, `cache/scans/capture.jpg`); nothing is sent out (except the opt-in Gemini API mode below).
- All records and settings live on the device (`SharedPreferences`). Backup JSON moves only through files/text you export yourself.
- **Photo OCR and the optional Gemini API key**: on-device OCR is offline and never sends photos out. Only when you save your own Gemini API key and press `[Read with Gemini API]` (after a confirmation dialog) is the photo sent to the Google Gemini API, using your own key's quota and billing. The key is stored only in app-private `SharedPreferences` (`paycal_secret`), is never included in backup JSON, app info, updates, logs or sharing, and no key is hard-coded in the app, repo or APK.

</div>

<details>
<summary>Calculation rules</summary>

| Item | Value | Source |
| --- | --- | --- |
| 2026 minimum wage | **10,320 KRW/hour** · 2,156,880/month (209 h) | MOEL Notice No. 2025-47 (2025-08-05) |
| 2027 minimum wage | **10,700 KRW/hour** · 2,236,300/month (209 h) | MOEL Notice No. 2026-60 (2026-08-05) |
| National pension (employee) | 4.75% (total 9.5%) | NPS / 4insure.or.kr |
| Health insurance (employee) | 3.595% (total 7.19%) | NHIS 2026 premium-rate notice |
| Long-term care | 13.14% of the health premium (0.9448% of wage) | NHIS |
| Employment insurance (employee) | 0.9% (unemployment benefit) | NPS / 4insure.or.kr |
| 3.3% withholding | income tax 3% + local income tax 0.3% | Income Tax Act / Local Tax Act |
| Public holidays | 2026: 22 (4 substitutes) · 2027: 24 (7 substitutes) | Regulations on Public Holidays (Presidential Decree No. 36290, amended 2026-04-30, adding Labor Day & Constitution Day), 2026-06-03 local election, KASI almanac |

<div align="left">

- If a workplace's hourly wage is below that year's minimum, a notice appears in the workplace list, pay summary and
  shift editor (e.g. 10,320 KRW for a 2027 shift → "380 KRW below the 2027 minimum 10,700 KRW").
- Full source links, the holiday tables and the competitor benchmark (Hannun Calculator, Albamon, AlbaCheonguk, Sigeup Note, WorkersNote …)
  are in [docs/SOURCES.md](docs/SOURCES.md).

</div>

## Calculation rules

<div align="left">

- **Weekly holiday allowance** (per workplace, per Mon–Sun week, regardless of company size): ≥ 15 h in the week and no absence → `min(week hours, 40 h) ÷ 40 × 8 h × hourly wage` (rounded to the won).
  Examples: 14 h 54 m → 0; 15 h → 30,960; 20 h → 41,280; 24 h → 49,536; 22.5 h → 46,440; 45 h → capped at 40 h, 82,560. Multiple workplaces are judged **separately**.
- **Complete week rule**: even when a pay cycle (e.g. start day 25) splits a week, weekly allowance and weekly-40 h overtime are judged over the **whole Mon–Sun week**, and counted **once in the pay cycle (calendar month) containing that Sunday**. Days outside the period only affect that test, not base pay (same rule stated by Sigeup Note).
- **Premiums (5+ employees only)**: overtime (over 8 h/day or 40 h/week) ×0.5, night (22:00–06:00) ×0.5, holiday work ×0.5 up to 8 h (1.5×) and ×1.0 beyond (2×). Under 5 employees: base pay only. Holiday/night/over-8 h premiums stack; holiday hours are excluded from weekly 40 h overtime.
- **Deductions**: none / 3.3% / four major insurances (2026 employee rates). Each item truncated to the won then to 10 won. Meal allowance is treated as tax-free.
- **Pay-cycle start day 1–28**: 1 = 1st–end of month; 25 = 25th–24th of the next month. A cycle spanning 2026-12-25–2027-01-24 shows both 2026 (10,320) and 2027 (10,700) minimum-wage notices.

</div>

</details>

<details>
<summary>Build and tests</summary>

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

<div align="left">

```bash
./build.sh                 # → paycal-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (2,763 checks)
```

</div>

Signing (v3 only):

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.4.9.apk paycal-unsigned.apk
```

</div>

The release keystore stays outside the repo at `/workspace/paycal-keystore/` (never commit `*.jks` or `keystore.env`).

</details>

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.

[Previous README](https://github.com/WaraGe/PayCal/blob/2098c16661cecb5aa1aa0608d969ce93923d22e4/README.en.md)

<details>
<summary>More links</summary>

[v0.3.4](docs/releases/v0.3.4.md) · [v0.3.3](docs/releases/v0.3.3.md) · [v0.3.2](docs/releases/v0.3.2.md) · [v0.3.1](docs/releases/v0.3.1.md) · [v0.3.0](docs/releases/v0.3.0.md) · [v0.2.9](docs/releases/v0.2.9.md) · [v0.2.8](docs/releases/v0.2.8.md) · [v0.2.7](docs/releases/v0.2.7.md) · [v0.2.6](docs/releases/v0.2.6.md) · [docs/BENCHMARK.md](docs/BENCHMARK.md) · [docs/OCR_DECISION.md](docs/OCR_DECISION.md)

</details>

</div>
