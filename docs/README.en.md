<div align="center">

# PayCal

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PayCal icon">

**An app that records your work days on a calendar and estimates your pay and take-home amount per workplace**

[**⬇ Download the latest release (PayCal-1.0.0.apk)**](https://github.com/WaraGe/PayCal/releases/latest) · [Changelog (Releases)](https://github.com/WaraGe/PayCal/releases)

Current version **1.0.0** (versionCode 72) · package `dev.warage.paycal`

</div>

---

## Features

- **Record shifts on a calendar** — tap a date and enter start/end times and break time. Repeating shifts as templates, copy last week or weekdays, one-tap record (normal · overtime+ · day off), leave balance and a 40/52-hour weekly progress bar.
- **Estimated pay** — base pay, weekly holiday allowance, overtime (1.5×), night and holiday premiums, annual leave allowance, severance pay, 3.3% or four-insurance deductions and extra additions/deductions give an estimated take-home amount. Warns when the hourly rate is below minimum wage.
- **Pay & statistics** — month-over-month comparison, weekly estimated pay, last 6 months and yearly totals, monthly net-pay goal progress, payday D-day, estimated payslip compared with actual deposits (no-deposit check, split deposits, a draft message about differences).
- **Scan payslips and contracts** — take or pick a photo and read it with **on-device OCR** (Tesseract Korean/English, offline). Optionally register your own Gemini API key for Gemini OCR.
- **Keep and share** — JSON backup/restore, CSV payslip and estimated payslip PNG export/share, home-screen widget (this month's net estimate, payday D-day, one-tap normal/day-off for today).
- **In-app updates** — check GitHub Releases → verify SHA-256 → install. Themes (auto/light/dark), six languages (한국어·English·简体中文·繁體中文·日本語·ไทย) and five app icons.

## Requirements

| Item | Details |
|---|---|
| Android | Android 9.0 or later (minSdk 28) |
| Permissions | 2 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) — no storage, location, contacts or camera permission |
| Internet | Only for update checks and the optional Gemini OCR |
| Storage | All records and settings stay on the device; backups move only as files or text you export |

## Install and use

1. Download `PayCal-1.0.0.apk` from [Releases](https://github.com/WaraGe/PayCal/releases/latest) and install it. Check integrity with `.sha256`.
2. In **Workplace · Settings** add a workplace and set the hourly (or monthly) pay, pay-cycle start day, business size (5 employees or more) and deduction type (none/3.3%/four insurances).
3. On the **Calendar** tap a worked day and enter start/end times and break time (save repeating shifts as templates). Date, time and money fields accept direct input or up/down steps, and out-of-range values are rejected with an error and not saved.
4. In **Pay · Statistics** check base pay, weekly allowance, overtime/night/holiday pay and deductions, compare with last month or see the difference from actual deposits.

<details>
<summary><b>Rates and calculation rules</b></summary>

| Item | Value |
|---|---|
| 2026 minimum wage | **10,320 KRW/hour** · 2,156,880 KRW per month (209 h) |
| 2027 minimum wage | **10,700 KRW/hour** · 2,236,300 KRW per month (209 h) |
| National pension (employee) | 4.75% |
| Health insurance (employee) | 3.595% |
| Long-term care | 13.14% of the health premium |
| Employment insurance (employee) | 0.9% |
| 3.3% deduction | 3% income tax + 0.3% local income tax |
| Holidays | 22 in 2026 (4 substitute) · 24 in 2027 (7 substitute) |

- **Weekly holiday allowance** (per workplace, Mon–Sun week): 15 h or more in a week and no absence → `min(weekly hours, 40h) ÷ 40 × 8h × hourly rate`. Even across pay-cycle boundaries the full Mon–Sun week decides, and it is counted once in the pay period that contains that Sunday.
- **Premiums (workplaces with 5 or more employees only)**: overtime (over 8 h/day or 40 h/week) ×0.5, night (22:00–06:00) ×0.5, holiday up to 8 h ×0.5 (1.5×) and over 8 h ×1.0 (2×). No premium under 5 employees.
- **Deductions**: none / 3.3% / four insurances (2026 employee rates). Each item truncated to the won, then to 10 won. Meal allowance and allowances are treated as non-taxable and excluded from deductions.
- **Pay-cycle start 1–28**: 1 means 1st to month end; 25 means the 25th to the 24th of the next month. Minimum wage and holidays after 2028 are not included.
- Sources: [SOURCES.md](SOURCES.md) · OCR approach: [OCR_DECISION.md](OCR_DECISION.md).

</details>

<details>
<summary><b>Permissions and privacy</b></summary>

- Only **two permissions** — `INTERNET` (update checks, optional Gemini OCR) and `REQUEST_INSTALL_PACKAGES` (open the installer). No storage, location, contacts or camera permission is requested.
- Photos are handled only through the system picker (`ACTION_OPEN_DOCUMENT`) or an app-private temp file and never sent out (except the optional Gemini API mode).
- All records and settings are stored on the device (`SharedPreferences`); backup JSON/CSV move only as files or text you export.
- **On-device OCR** is offline and never sends the photo out. Only when you save your own Gemini API key and press `[Read with Gemini API]` does the photo go to the Google Gemini API after a confirmation dialog, billed to your key. The key stays in app-private storage and is excluded from backups, diagnostics, shares and logs.
- The results are **estimates** from the conditions you enter; check them against your payslip.

</details>

<details>
<summary><b>FAQ</b></summary>

- **Is a payslip photo read accurately?** Compare the recognised workplace and amounts with the original before applying. Accuracy varies with photo quality.
- **What about future minimum-wage rises?** Only 2026 and 2027 minimum wages and holidays are included; 2028 and later need an update.
- **Can I use several workplaces?** Yes — register several, and the weekly allowance and pay are calculated per workplace. You can **archive** a former workplace and keep only its history.
- **An update fails.** The app shows the cause (HTTP 403, HTTP 5xx, timeout, offline, checksum mismatch and so on) and the download history can retry it.

</details>

<details>
<summary><b>Development · License</b></summary>

- Build: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`./build.sh`); tests: `sh tests/run-tests.sh`
- License: **GPL-3.0-only** ([LICENSE](../LICENSE)) · third-party software [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

</details>

## Changelog

The full changelog is on **[GitHub Releases](https://github.com/WaraGe/PayCal/releases)**.
