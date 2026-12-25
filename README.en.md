# PayCal

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**Work hours · hourly pay · weekly holiday allowance calendar** — a dead-simple pay calculator for shops and part-time jobs (pure-Java Android app, minSdk 28 / targetSdk 35)

<img src="docs/icon.png" width="120" alt="PayCal icon">

PayCal records your shifts on a **monthly calendar as clear as Naver Calendar** and calculates Korea's 2026·2027
minimum wage, statutory public holidays, the Labor Standards Act's weekly holiday allowance (주휴수당) and
overtime / night / holiday premiums, plus 3.3% or four major insurances, down to your estimated take-home pay.

Current version: **v0.0.1** (`versionCode 1`) · package `dev.warage.paycal` · license GPL-3.0-only

## Tabs & sections

| Tab | Sections | What it does |
| --- | --- | --- |
| **캘린더 (Calendar)** | today · monthly summary · month grid · `WEEKS` · `QUICK ADD` | Naver-Calendar-style Sun–Sat grid. **Sundays & public holidays in red**, **Saturdays in blue**, **today in a solid circle**. Holiday names (`삼일절`, `대체·삼일절`, `추석` …) and shift chips with a workplace colour bar (`6h`) + daily estimate (`6.5만`) sit inside each cell. Summary card: this month's estimated net pay, total hours, weekly allowance, work days. Weekly summary chips. Tap a day for an opaque detail dialog (edit/delete shifts, `+ 근무 추가`, and `지금 출근/퇴근` for today). One-tap templates and a clock-in/out timer. |
| **급여·통계 (Pay & stats)** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | Period summary by pay cycle and workplace filter (gross, estimated net, deductions, days/hours), itemised breakdown (base, weekly allowance, overtime, night, holiday, meal allowance, absence deduction, deductions), per-workplace totals, weekly allowance table (15-hour test, full attendance, amount), CSV payslip copy/save, JSON backup copy/save/restore. |
| **근무지·설정 (Workplaces & settings)** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | Document photo attach + paste-text auto-fill (see below), multi-workplace CRUD (colour · wage · break · 5+ employees · weekly allowance · tax mode · pay-cycle start day · meal allowance · absence deduction), shift templates, clock timer, theme (dark/light/auto), two Liquid Glass sliders, 5 app icons, in-app update. |

## Document scan · auto-fill (honest about v0.0.1)

- **There is no OCR of photo text in v0.0.1.** You can attach a photo of a payslip or labor contract with
  `사진 촬영` (camera) / `사진 선택` (gallery) — kept only inside the app, never uploaded — and the app itself says
  "사진 인식(OCR)은 v0.0.2에서 연결됩니다". On-device OCR / Vision engine is planned for v0.0.2.
- **Auto-fill that works right now**: paste text you copied from a payslip/contract (e.g. iPhone Live Text,
  Galaxy text extraction) into `[글자 붙여넣기로 자동 기입]`. A pure-Java Korean parser (`DocumentParser.java`)
  extracts workplace name, hourly wage, monthly wage, base pay, weekly allowance, overtime/night/holiday pay,
  meal allowance, national pension / health / long-term care / employment insurance, income tax / local tax / 3.3%,
  total deductions, net pay, work hours (including overnight), work days, break time, payday, pay-cycle start day and
  the 5+ employees flag into an **opaque preview & confirmation dialog**.
- Values not present in the document are **never guessed**. If only a monthly wage is given, hourly wage is derived as
  `monthly ÷ 209 hours` and the fact is shown. Nothing is saved until you review/edit and press `[반영]`.

## Verified statutory figures (official sources)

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

- If a workplace's hourly wage is below that year's minimum, a notice appears in the workplace list, pay summary and
  shift editor (e.g. 10,320 KRW for a 2027 shift → "380 KRW below the 2027 minimum 10,700 KRW").
- Full source links, the holiday tables and the competitor benchmark (한눈 계산기, 알바몬, 알바천국, 시급노트, WorkersNote …)
  are in [docs/SOURCES.md](docs/SOURCES.md).

## Calculation rules

- **Weekly holiday allowance** (per workplace, per Mon–Sun week, regardless of company size): ≥ 15 h in the week and no absence → `min(week hours, 40 h) ÷ 40 × 8 h × hourly wage`.
  Examples: 14 h 54 m → 0; 15 h → 30,960; 20 h → 41,280; 24 h → 49,536; 22.5 h → 46,440; 45 h → capped at 40 h, 82,560. Multiple workplaces are judged **separately**.
- **Premiums (5+ employees only)**: overtime (over 8 h/day or 40 h/week) ×0.5, night (22:00–06:00) ×0.5, holiday work ×0.5 up to 8 h (1.5×) and ×1.0 beyond (2×). Under 5 employees: base pay only.
- **Deductions**: none / 3.3% / four major insurances (2026 employee rates). Each item truncated to the won then to 10 won. Meal allowance is treated as tax-free.
- **Pay-cycle start day 1–28**: 1 = 1st–end of month; 25 = 25th–24th of the next month.

## Download & install

- Releases: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.1.apk` and `PayCal-0.0.1.apk.sha256`
- Verify SHA-256 before installing. Signature: APK Signature Scheme v3 only (minSdk 28).
- In-app: `[근무지 · 설정] → 앱 업데이트` checks GitHub `WaraGe/PayCal` and verifies SHA-256 before opening the installer.

## Permissions & privacy

- Only **2 permissions**: `INTERNET` (update check) and `REQUEST_INSTALL_PACKAGES` (system install screen for updates).
- No storage, location, contacts or camera permissions. Photos come from the system picker (`ACTION_OPEN_DOCUMENT`) or an app-private capture file (`ScanProvider`, `cache/scans/capture.jpg`); nothing is sent out.
- All records and settings live on the device (`SharedPreferences`). Backup JSON moves only through files/text you export yourself.

## Build & test

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

```bash
./build.sh                 # → paycal-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (488 checks)
```

Signing (v3 only):

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.1.apk paycal-unsigned.apk
```

The release keystore stays outside the repo at `/workspace/paycal-keystore/` (never commit `*.jks` or `keystore.env`).

## Design rules

- **Pure neutral solid backgrounds only**: light `#F5F6F8`, dark `#0E1014`. No gradients, no ambient orbs, no tinted canvases. Workplace colour chips and holiday red / Saturday blue live only inside calendar cells and badges.
- **Liquid Glass frame**: separate dock (`dock_glass_pct`) and card (`card_glass_pct`) sliders (0 % opaque → 100 % truly clear glass), outer shadow clipped outside the glass path.
- **All dialogs are always opaque** (`GlassOpacity.DIALOG_PERCENT = 0`), independent of both sliders.

## Project layout

```
AndroidManifest.xml        package dev.warage.paycal · 5 <activity-alias> launcher icons
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/paycal/
  MainActivity.java        3-tab Liquid Glass UI (calendar · pay/stats · workplaces/settings)
  PayRules.java            2026·2027 minimum wage, insurance/3.3% rates, constants (pure Java)
  Holiday.java             2026·2027 Korean public holiday table (pure Java)
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   models
  PayCycle.java            pay-cycle start day 1–28, Mon–Sun week ranges
  PayCalculator.java       weekly allowance · premiums · deductions · weekly table (pure Java)
  CalendarGrid.java        monthly grid (holidays, today, shift chips)
  Json.java / PayStore.java            JSON backup/restore, storage, CSV payslip
  DocumentParser.java      Korean payslip/contract text parser (pure Java)
  ScanProvider.java        app-private content provider for camera capture
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   shared Liquid Glass frame
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   in-app updater (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java  5 selectable launcher icons
res/                       values(-night) colors/styles, vector icons, 5 mipmap icon sets
tests/                     PayCalTest.java + run-tests.sh (488 checks)
tools/make_icons.py        generates the 5 icon variants (PIL)
docs/SOURCES.md            official sources, holiday tables, benchmark notes
CHANGELOG.md               v0.0.1 change log
```

## Not verified at v0.0.1

- On-device UI rendering and touch behaviour (OPPO Pad Mini OPD2515, emulator) were not verified in this build environment (no KVM). Only the 488-check JVM test suite, build and signing were verified.
- Calendar cell density on narrow phones (≈ 44 dp cells holding date, holiday, shift chips and pay) vs. tablets needs a check on real hardware.
- Photo OCR is not implemented yet (planned for v0.0.2). Camera capture, gallery pick and paste-text parsing are implemented.
- Holidays after 2027 and future minimum wages are not yet gazetted and are not included (wage guidance falls back to the 2027 figure).

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
