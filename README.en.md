<div align="center">

# PayCal

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal icon">

Record shifts on a calendar to estimate wages, allowances, deductions and take-home pay for each workplace in South Korea.

Current version: **v0.5.2** (`versionCode 52`) · package `dev.warage.paycal` · license GPL-3.0-only

**New in v0.5.2**: The home-screen widget now shows when it was last refreshed (`12/29 18:45 갱신`), and the wide widget (4×2 and similar) adds a one-line comparison with last month (`MonthCompare` — e.g. `전월 +124,500원 (+6.4%)`). The update card gains a [진단 공유] button next to [진단 복사] that sends the same diagnostics through the OS share sheet (falling back to the clipboard if no share screen can be opened, no new permissions) and success/failure filter chips for the check history (all / OK / failed, with counts). Cross-patches: `api.github.com` download paths are now limited to this repository's `releases` endpoints, and every settings read goes through `getAll()` + `instanceof` (`SafePrefs`) so a wrong-typed value can never crash the app (SmoothOS v0.4.6 · PadRemote v0.1.24 · PadCTS v1.3.6 · PadFont v1.3.5). The full main calendar, home-screen widget, one-tap records, undo, no-deposit check, split deposits, weekly estimates, severance, OCR, backup, liquid-glass opacity settings, crystal glass tab bar, five spacing rules, two permissions, opaque dialogs, five icons and the solid `#FFFFFF`/`#000000` canvas are unchanged.

**Also in v0.5.2**: Audit fixes — a widget resize callback whose options bundle lacked the min-width key drew a small widget in the wide layout; the widget read its status prefs twice so the message and its timestamp could come from different writes; `sanitizeStatus` collapsed spaces in O(n²) time (now a single pass); two direct `uiPrefs.getBoolean` reads on the update card could crash with `ClassCastException` on a wrong-typed value (`SafePrefs`); a corrupted check-history timestamp (after 2100 or a huge number) showed a nonsense time; clearing the history left a filter active that could hide the next record.

## Download & install

<div align="left">

- Releases: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.5.2.apk` and `PayCal-0.5.2.apk.sha256`
- Release notes: [docs/releases/v0.5.2.md](docs/releases/v0.5.2.md)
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
  --min-sdk-version 28 --out PayCal-0.5.2.apk paycal-unsigned.apk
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
