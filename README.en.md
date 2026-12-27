# PayCal

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**Work hours · hourly pay · weekly holiday allowance calendar** — a dead-simple pay calculator for shops and part-time jobs (pure-Java Android app, minSdk 28 / targetSdk 35)

<img src="docs/icon.png" width="120" alt="PayCal icon">

PayCal records your shifts on a **monthly calendar as clear as Naver Calendar** and calculates Korea's 2026·2027
minimum wage, statutory public holidays, the Labor Standards Act's weekly holiday allowance (주휴수당) and
overtime / night / holiday premiums, plus 3.3% or four major insurances, down to your estimated take-home pay.

Current version: **v0.3.0** (`versionCode 30`) · package `dev.warage.paycal` · license GPL-3.0-only

## Tabs & sections

| Tab | Sections | What it does |
| --- | --- | --- |
| **캘린더 (Calendar)** | slim top bar (`< 2026년 12월 >` · `오늘` · `+`) · one-line summary · full-screen month grid | Just the month calendar on one screen, Naver-Calendar style. **Sundays & public holidays red**, **Saturdays blue**, **today in a solid circle**, **the tapped day outlined**. Cells show holiday names, workplace colour-bar shift chips (`6h`) and the day's estimate (`6.5만`). Above the grid only one thin line: this month's estimated net pay, hours and payday D-day. **Tap a day → opaque day sheet** (per-shift `[수정]` · `[삭제]`, `+ 근무 추가`, one-tap templates, weekly repeat, copy last week, clock in/out for today). **Long-press a day → quick copy to another date**. The grid fills the screen height without scrolling and is centred at 720 dp on wide tablets. |
| **급여·통계 (Pay & stats)** | `SUMMARY` · `SEARCH` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` | Period summary by pay cycle & workplace filter (gross, net, deductions, payday D-day, goal progress bar, stats summary), recent 6-month comparison & yearly totals, shift search (fix straight from `[수정]`), itemised breakdown, per-workplace totals, weekly allowance table & weekly-allowance leak check. |
| **스캔 (Scan)** | `SCAN` | Capture or pick a payslip/contract photo, **EXIF rotation correction**, on-device OCR (Tesseract Korean+English) / optional Gemini API, fix the work time in the result dialog with time pickers and save a template, clipboard / shared-text auto-fill. |
| **설정 (Settings)** | `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `EXPORT · BACKUP` · `OCR` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` · `ABOUT` | Workplaces (colour · wage · break · 5+ employees · weekly allowance · tax · pay-cycle start · payday · meal · monthly goal), templates, clock-in timer, CSV/text/JSON export & backup/restore, own Gemini API key (OCR card), theme, Liquid Glass, 5 app icons, update, app info. |

## What's new in v0.3.0

- **Parser · security audit (cross-pollinated from NextStop · PadGuard · PadRemote)**: the `AppUpdater` JSON parser now rejects raw unescaped control characters (`U+0000..U+001F`) inside strings per RFC 8259 and accepts only four ASCII hex digits in `\uXXXX`. `AppUpdater.isBlankColumn` drops column names made only of NBSP, full-width space, BOM or zero-width characters; `GeminiOcr.redact` masks `PRIVATE_KEY_BLOCK` (PEM/PGP private-key blocks, including truncated ones) as `••••`. Unpaired surrogates are dropped before summaries and error snippets are cut (`Json.stripLoneSurrogates`).
- **Update download progress (`UpdateProgress` · `AppUpdater.downloadBytes`)**: the UPDATE card shows `업데이트 내려받는 중… 42% · 0.9 / 2.1 MB` from `Content-Length`; the percentage math avoids `done * 100` overflow, clamps received bytes to the total, and never drops the final 100% callback.
- **Tablet vertical button pills (`DialogLayout.verticalButtonWidthSpec` · `Views.styledButton`)**: on 600dp+ screens, vertical card and dialog buttons become `WRAP_CONTENT` pills instead of stretching across 800dp+.
- **Live dialog font refit (`Views.refitTextSizes` · `MainActivity.refitActiveDialogText`)**: changing the system font scale or density while a dialog is open re-applies every dialog text size within the same 1.25×/1.2× caps and refreshes the window width and height cap.
- **Calculation audit**: monthly fixed meal allowance and fixed allowance are clamped to the 100,000,000 KRW cap so `Long.MAX_VALUE` cannot overflow totals, and a day with both a half-day leave and work is no longer subtracted twice in `restDays`. Holiday premiums apply only to hours actually worked.
- **Verification**: all 2,313 JVM unit checks pass. Release notes: [docs/releases/v0.3.0.md](docs/releases/v0.3.0.md)
- **Not verified on a device**: tablet vertical button pills, the live font refit while a popup is open, and the download progress line were not run on a device (no KVM in this build environment).

## What's new in v0.2.9

- **System font-scale clamp (`FontScale`·`Views.textSize`)**: even with the device font at 1.5× or 2.0×, dialog titles and body text stay within **1.25×**, buttons, chips, calendar labels, inputs and pickers within **1.2×**, and page text within **1.25×** (pixels set directly via `TypedValue.COMPLEX_UNIT_PX`; platform `NumberPicker` wheels use `Views.clampedContext`). Font sizes never drop below 1.0×.
- **Action-row width cap on landscape tablets (`NarrowLayout.ACTION_ROW_MAX_DP`·`Views.actions`)**: on screens 600dp or wider, button rows are capped at **420dp** and right-aligned so single or paired buttons never stretch 800dp+.
- **Calendar cell vertical budget (`NarrowLayout.calendarCellFit`)**: day circle + holiday name + off/leave tag + shift chips + `+N` + daily pay are checked across 6 screen sizes (360×640, 412×915, 800×480, 960×540, 800×1280, 1280×800dp) × 4 font scales (1.0, 1.3, 1.5, 2.0×). When space is short, the holiday name and then the leave tag fold so nothing clips.
- **Update popup summary (`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`)**: the summary length is computed from screen width, height and font scale — **≤320 chars on phones, ≤480 on tablets** (`UpdatePopup.SUMMARY_CHARS`=320). Markdown table separators (`|---|---|`), horizontal rules (`---`) and blockquote markers (`>`) are stripped cleanly.
- **Logic · security audit**: fixed a long→int cast overflow in restored `regularStartMin`/`regularEndMin` (2^32 becoming 00:00), `PayRules.won(Long.MIN_VALUE)` comma bug, `ShiftSearch` estimated gross adding night premium when `nightAllowance` was off, invalid month guard in `RecentMonths`, invalid 24:30 / 90-minute times in `DocumentParser`, http/https-only redirects in `AppUpdater`, dialog height cap refresh on rotation, IME overlap on forms and the deposit cap shown/saved consistently.
- **Verification**: all JVM unit tests pass. Release notes: [docs/releases/v0.2.9.md](docs/releases/v0.2.9.md)
- **Not verified on a device**: dialog, calendar and button rows at 1.3–2.0× font on a 360dp phone and landscape tablet, keyboard-over-form, and dialog height after rotation were not run in this build environment (no KVM).

## What's new in v0.2.8

- **Button sizing (`Views.styledButton`·`DialogLayout`)**: action buttons are now 14sp, 40dp tall, 16dp/8dp padding with an 8dp gap (was 15sp, 50dp, 20/12dp). List `[수정]`/`[삭제]` compact capsules (13sp, 34dp) stay as they were. Text fields and date/time picker fields are 14sp, choice chips 38dp/12·6dp, settings group titles 14sp.
- **Update popup & all dialogs typography (`DialogLayout.TITLE_SP`·`BODY_SP`·`PADDING_DP`)**: titles 20 → 17sp, body 15 → 14sp, inner padding 28/24/22 → 20dp, and the release summary in the update popup 700 → 560 characters (`UpdatePopup.SUMMARY_CHARS`). The scrollable body now gets about 367dp on a 360×640dp phone and about 330dp on a 960×540dp landscape tablet, fixing the oversized text that clipped the popup body.
- **Small UI fixes**: the date picker `[오늘]` button is a centred compact pill instead of a full-width bar. Turning off `기본 출퇴근 시간 사용` in the workplace editor now hides the label and the start/end time row too. In the shift editor a salaried workplace shows `월급제 · 기본급 N원 · 통상시급 N원` instead of `시급 0원` with the minimum-wage warning.
- **Security · logic fixes**: `GeminiOcr.recognizeAt` normalizes keys containing BOM/zero-width characters before sending `x-goog-api-key`; `redact` also masks the normalized key. `AppUpdater.summarizeBody` and `GeminiOcr.snippet` never cut an emoji (surrogate pair) in half. `SettingsGroups.updateSubtitle` compares versions (`AppUpdater.isNewer`) instead of strings, so a side-loaded newer version or a pre-release shows `최신`. `BackupValidator` now checks the `leaves` and `deposits` arrays, their dates, kinds, workplace references, months, duplicates and amount cap, and adds them to warnings and the summary. `Payslip.ActualDeposit` clamps immediately to the backup cap (100,000,000 KRW). `ScanProvider.query` uses `sanitizeProjection`. `UpdateCenter` also records an unexpected error as the last failed check so it retries in 15 minutes.
- **Verification**: all JVM unit tests pass. Release notes: [docs/releases/v0.2.8.md](docs/releases/v0.2.8.md)
- **Not verified on a device**: button heights, popup text and scroll position at 360dp and on a landscape tablet, the date-picker `[오늘]` pill, and the base-hours toggle hiding were not run on a device (no KVM in this build environment).

## What's new in v0.2.7

- **Compact `[수정]`/`[삭제]` capsule buttons (`compactActionButton`·`actionPair`)**: one 13sp, 34dp-tall capsule style with a 1dp outline and an 8dp gap between buttons across the leave summary, adjustments, search hits, week dialog, day detail, workplaces and templates, fixing the rounded corners that looked overlapped. On narrow rows the text takes the full width and the action pair sits right-aligned underneath.
- **Collapsible 5-group `설정` (`SettingsGroups`)**: `근무지 · 급여 기준` / `스캔 · OCR · AI` / `화면 · 테마 · 언어` / `백업 · 복원 · 내보내기` / `업데이트 · 앱 정보` appear in one screen with live subtitles (`2곳 · 정직원 포함`, `온디바이스 · Gemini OFF`, `자동 · 한국어`, `최근 백업 12/26`, `v0.2.7 · 최신`); one group opens at a time and stays open across re-render, theme changes and rotation. No setting was removed.
- **`[기본급·기준 수정]` in Pay & stats**: a compact button in the period summary and `내 예상 급여명세서` cards opens the workplace editor directly (workplace picker first when there are several); tapping a workplace row in `설정 → 근무지 · 급여 기준` also opens it.
- **Public holiday pay fix for salaried regular-hours mode**: 2026-12-25 (Christmas) and other public holidays no longer silently add 0. Default `holidayPayMode = "legal"` adds 0.5× for the regular-window 8h (1.0× beyond) on top of the monthly base covering the paid holiday — 12/25 16:00–22:00 (6h) = 27,273 KRW. The optional `"extra_15"` mode (chosen in the workplace editor: 빨간날 별도 1.5배) adds 1.5× of all holiday hours separately (6h = 81,819 KRW) and stacks with the 1.5× outside-window overtime. Under 5 employees with legal mode, the day sheet still shows a clear holiday badge and why it is 0.
- **Special-work pay (`specialWorkExtra`·`specialWorkFormula`)**: toggling `특근` now changes pay. Salaried: special-work hours × ordinary hourly × 1.5 (6h = 81,819 KRW) as its own `특근수당` line (no double counting with the regular window); hourly: 0.5× surcharge when 5+ employees, badge only below 5. Shown separately from `휴일수당` in day detail, `BREAKDOWN`, payslip, CSV and text.
- **Storage**: `Workplace.holidayPayMode` is saved in JSON backups, content signature and restore validation (old backups and unknown values default to `legal`).
- **Verification**: all JVM unit tests pass — special work and public holidays (Christmas, Seollal, Chuseok, substitute holidays) in all four combinations, a toggle truth table (special work, holiday, night, 5+ employees, regular hours, breaks, leave, absence, fixed allowance/meal, adjustments, tax modes, actual deposit), collapsible settings groups, compact button contract. Release notes: [docs/releases/v0.2.7.md](docs/releases/v0.2.7.md)
- **Not verified on a device**: capsule button spacing at 360dp, collapsing/expanding settings and scroll position, holiday/special-work lines in the day sheet and the base-pay editor were not run on a device (no KVM in this build environment).

## What's new in v0.2.6

- **Landscape popup text fix (`CappedScrollView`·`FormDialogBox`)**: every dialog, including the update popup, now scrolls inside `FormDialogBox` (85% screen / window height cap) + `CappedScrollView` (always MATCH_PARENT·WRAP_CONTENT·weight 0; LayoutParams never mutated while measuring). Max scroll height is `max(72dp, budget − chrome)`, so text never collapses to 0 px on short landscape windows.
- **Calendar swipe month change (`CalendarSwipe`)**: swipe left on the month grid for next month, right for previous. Requires |dx| > |dy|×1.3 and either ≥48dp or a fast horizontal fling (120dp/s); taps, long-press copy and vertical scrolling still work.
- **Year & month picker (`MonthPicker`)**: tap 「2026년 12월 ▾」 for two `NumberPicker` wheels (year ±10 years, month 1–12) with `오늘` (today), `취소` (cancel), `이동` (go).
- **Centered header & one-line summary (`CalendarSummary`)**: `FrameLayout` + `Gravity.CENTER` keeps the month title at exactly 50% of the header width. Empty month shows `1월 · 등록된 근무 없음`; active month shows `12월 예상 1,240,000원 · 근무 12일` (single line, ellipsized).
- **Salaried regular hours + automatic 1.5× overtime (`RegularHours`)**: full-width `시급제 (알바)` / `월급제 (정직원)` toggle at the top of the workplace editor; salaried fields start with `월 기본급 (원)` → `기본 출퇴근 시간 (예: 16:00~22:00)` → `한 달 고정 휴무일 (회)` → `연간 유급휴가`. Time inside the regular window is covered by the monthly base salary (0 extra); time outside is paid at ordinary hourly × 1.5 automatically, with an optional +0.5× night surcharge for 22:00–06:00 overlap. With 1,900,000 KRW and 16:00–22:00 (ordinary 9,091 KRW/h): 14:00–22:00 adds 27,273 KRW, 16:00–24:00 adds 36,364 KRW. A compact `전체 / 알바 / 정직원` calendar filter appears only when both modes exist.
- **Regular off-days, extra off-days, paid/unpaid leave (`LeaveEntry`·`LeaveBalance`)**: tap a date → tabs `근무` | `정기 휴무` | `추가 휴무` | `유급 휴가`. Regular off-day shows `X/6일 (남음 M일)`; extra off-day has reason presets; paid leave offers annual (1 day), half-day (0.5), family/medical (deduction optional) and unpaid leave with `잔여 연차 Z일`. Every record has `[수정]`/`[삭제]`; calendar cells show tags `휴무`·`추가휴무`·`연차`·`반차`·`유급`·`무급`, and a work shift on an off-day is flagged `특근`. The pay tab adds a `휴무 · 유급휴가 현황` card.
- **Expected payslip & actual deposit comparison (`Payslip`)**: `내 예상 급여명세서` card lists earnings (base, fixed allowance, tax-free meal, overtime 1.5×, night 0.5×, holiday/special, weekly allowance, meal, paid leave, adjustments), deductions (tax, insurance, absence, extra deductions) and `예상 실수령액 (총지급 − 총공제)`, with copy & share buttons. Enter `실제 입금된 금액 (원)` to see `일치 (0원)` / `덜 들어옴 (-XX,XXX원)` / `더 들어옴 (+XX,XXX원)` immediately; saved per month in backups.
- **Storage & backup**: `Workplace.regularStartMin`·`regularEndMin`·`nightAllowance`·`annualPaidLeaveDays`, plus `leaves` and `deposits` arrays, are included in JSON backup, content signature and restore validation; old backups decode with safe defaults.
- **Verification**: all JVM unit tests pass. Release notes: [docs/releases/v0.2.6.md](docs/releases/v0.2.6.md)
- **Not verified on a device**: landscape popup text, swipe feel, year/month wheels, 360dp header/summary/tags, regular-time picker, 4-tab date detail and payslip card rendering were not run on a device (no KVM in this build environment).

## What's new in v0.2.4

- **Separate hourly (part-time) / salaried (full-time) modes (`Workplace.payType`)**: the workplace editor starts with two mode chips — `시급제 (알바)` (hourly) and `월급제 (정규직)` (salaried). Only the fields for the chosen mode are shown: hourly shows wage, minimum-wage hint, weekly allowance, daily meal allowance; salaried shows monthly base salary, fixed off days per month, fixed monthly allowance, monthly non-taxable meal allowance, and ordinary hourly rate (auto `(base + fixed allowance) ÷ 209` or manual). Old backups without `payType` are read as salaried only when a monthly base salary exists.
- **Fixed monthly allowance and non-taxable meal allowance (`fixedAllowance`, `fixedMealNonTax`)**: fixed taxable monthly allowances (position, qualification, inclusive allowance) are included in the ordinary wage rate. The monthly meal allowance is **non-taxable up to 200,000 KRW**; any excess is automatically taxed and shown in a caption.
- **Monthly additions / deductions (`PayAdjustment`)**: preset chips for bonus, incentive, transport, advance (가불) and other deductions, plus manual entry (name, amount, pay/deduct, taxable/non-taxable, month `yyyy-MM`, shared or specific workplace). Add, edit and delete with one tap in the `ADJUSTMENTS` card of the Pay & Stats tab; each line also appears in the breakdown. Taxable additions join the 3.3% / 4-insurance base, non-taxable ones do not, and deductions (advances) come off after deductions.
- **Annual leave, half-day, unpaid leave and special work (`Shift.leaveType`, `specialWork`)**: choose a shift status (work / annual paid / half-day paid / unpaid leave) and mark `특근` (special work). For hourly jobs, annual leave pays 8 h and half-day 4 h at the hourly wage; for salaried jobs they are included in the base salary (no absence deduction); unpaid leave has no pay and no absence deduction. Salaried workplaces show a `고정 휴무 4일 · 특근 2일` badge against the fixed off days.
- **One-line calculation formula per item (`PayFormula`)**: the breakdown, CSV and text export include a formula such as `연장 2.0h × 11,962원 × 0.5`, `식대 5,000원 × 5일`, `과세 2,429,905원 × 3%`.
- **Quick annual salary / severance calculator (`PayEstimate`)**: a collapsible card in the Pay & Stats tab — monthly salary × 12, and an estimated severance (`1일 평균임금 × 30일 × 재직일수 ÷ 365`) from average monthly wage and months of service, with a reference-only notice and a note for less than one year.
- **Benchmark**: 10 Korean payroll/shift apps (하우머치, TICA, 기그, 시프티, 카피오, 스텝노트, 위스토어, 도토, PayTools, 월급계산기끝판왕) were reviewed; what was adopted or deferred is recorded in [docs/BENCHMARK.md](docs/BENCHMARK.md).
- **Verification**: full JVM unit test suite passes — `payType` round trip and legacy compatibility, 200,000 KRW meal allowance split, adjustment calculations and backup validation, leave/special-work, formulas, annual salary/severance, version, docs and 6-language READMEs.
- **Not verified on device**: mode chip field switching, shift status chips and calendar chip labels, the adjustment editor, and the collapsible extras card were not run on a real device in this build environment (no KVM).

## What's new in v0.2.3

- **Pinned form buttons (`FormDialogBox`·`showFormDialog`)**: In long forms such as add/edit workplace, add/edit shift and template editing, the scrolling area used to take the whole dialog height and push the `Cancel` / `Add` / `Save changes` buttons off screen. The `ScrollView` now gets `new LinearLayout.LayoutParams(-1, 0, 1f)` (weight=1) inside a custom `FormDialogBox` capped at 85% of the screen height, so the content scrolls while the buttons always stay pinned at the bottom (short forms still wrap to their content).
- **Custom monthly calendar (`openDatePicker`)**: The platform `DatePickerDialog` and picker styles are gone; the app draws its own opaque calendar — `<` `>` month navigation, `December 2026` title, `Sun–Sat` weekday row, holiday/today/selected markers, a `Today` button and pinned `Cancel` / `OK`. It looks the same on ColorOS and any device theme.
- **Numeric-only 24-hour time picker (`openTimePicker`)**: Instead of the round clock dial, two `NumberPicker`s (hour 00–23 · minute 00–59, two-digit formatter, wrap-around, tap the number to type with the keyboard), quick minute chips `00` · `15` · `30` · `45`, and pinned `Cancel` / `OK`.
- **Full-time monthly salary (`baseSalary`·`monthlyOffDays`)**: Workplace settings now have **Monthly base salary (KRW/month, optional)** and **Fixed days off per month (optional)**. Entering a base salary switches that workplace to monthly mode — gross = monthly base salary + 5+ employee overtime/night/holiday premiums + meal allowance − absence deduction (weekly holiday pay is included in the base salary); 3.3% / four major insurances apply to the taxable amount excluding meal allowance. Empty or 0 keeps the existing hourly calculation unchanged. Lists, pay summary and the calendar summary line show `Monthly salary · Base 2,500,000 KRW · 4 days off/month`, and JSON backup/restore and the content fingerprint include the new fields (older backups read as 0).
- **Verification**: Full JVM unit test suite passes — weight=1 and 85% cap, no platform picker usage, `NumberPicker` contract, custom calendar grid, `baseSalary`/`monthlyOffDays` round-trip/clamp/legacy backup, monthly calculation/deductions/weekly pay 0, hourly backward compatibility, backup fingerprint, version, docs and 6-language README.
- **Not verified on device**: Pinned form buttons on a 640dp portrait phone, landscape and tablet; the custom calendar and `NumberPicker` wheel/keyboard input on ColorOS; monthly-salary line wrapping in the calendar summary — not executed in this build environment (no KVM).

## What's new in v0.2.2

- **Remaining TOCTOU closed (`AppUpdater.apkFileIntact` · `ScanProvider.openFile`)**: `apkFileIntact` no longer re-opens the path with `RandomAccessFile` after the `isSymlink`/`isFile` check. It checks `isRegularNoFollow`, opens **once** with `FileChannel.open(…, READ, LinkOption.NOFOLLOW_LINKS)` (fails on a link at open time), re-checks that it is still a regular file, then does positional reads (`ch.read(buf, position)`) on the same channel for the 4-byte header and the EOCD tail window (size from `ch.size()`). `ScanProvider.openFile` opens with `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)` (write mode `O_WRONLY | O_CREAT | O_TRUNC | O_NOFOLLOW | O_CLOEXEC`, 0600), checks `Os.fstat(fd).st_mode` with `S_ISREG`, then returns `ParcelFileDescriptor.dup(fd)`.
- **HTML5 numeric character references (`AppUpdater.decodeNumericCharRefs`)**: `rel` attribute values are decoded like HTML5 — `canon&#105;cal` and `&#x63;anonical` are canonical. `&#0;`, surrogates (`&#xD800;`–`&#xDFFF;`) and `&#x110000;`+ (however many digits) become `U+FFFD`; C1 (`&#x80;`–`&#x9F;`) maps through windows-1252 (`&#x80;`→€, `&#x85;`→…, `&#x9F;`→Ÿ; unmapped 0x81·0x8D·0x8F·0x90·0x9D stay). Only `&#9;`·`&#10;`·`&#12;`·`&#13;`·`&#32;` become HTML5 whitespace, and a reference without `;` followed by an ASCII alphanumeric or `=` is not decoded.
- **ASCII-only case folding (`AppUpdater.asciiEqualsIgnoreCase`)**: `toLowerCase(Locale.ROOT)`/`equalsIgnoreCase` fold Turkish `ı` (U+0131), `İ` (U+0130) and Kelvin `K` (U+212A) onto ASCII — `rel`, `canonical` and hex comparisons now fold only ASCII A–Z (no `String.equalsIgnoreCase` left in AppUpdater).
- **Practical improvement — SHA-256 backup content fingerprint (`PayStore.backupSignature` · 5-field `BackupStamp` · `changeHint`)**: the backup stamp is `atMs|workplaces|shifts|templates|signature(64 hex)`, where the signature is the SHA-256 of the `encode` text with only `exportedAt` fixed, so it ignores backup time and changes when memos, wages, times, names etc. change. Same counts but a different fingerprint shows `이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.`; identical shows `지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.` (legacy 4-field stamps compare counts only).
- **Restore summary fingerprints (`RestoreDelta`)**: the restore summary compares fingerprints before/after restore and of the last JSON backup (`기록 수는 같지만 내용이 달라졌습니다.` / `없음 — 마지막 JSON 백업과 내용이 같습니다.`). At 360dp the dialog's 272dp inner width fits the longest token and wraps on spaces; `op_text_secondary` body and `op_warning` hint contrast ≥ 4.5:1 in light and dark.
- **Verification**: JVM unit tests **2,025/2,025 passed** — `apkFileIntact` `NOFOLLOW_LINKS`/positional read/FIFO, `ScanProvider.openFile` `O_NOFOLLOW`/`S_ISREG`/`dup`, numeric references both paths across chunks, `asciiEqualsIgnoreCase` ı/İ/K, `backupSignature` content changes, 5-field `BackupStamp`/`changeHint`/`RestoreDelta`, 360dp wrap/contrast, absolute rules, six-language READMEs.
- **Not verified on a device**: update install and camera capture screens through `FileChannel.open(…, NOFOLLOW_LINKS)` · `Os.open(O_NOFOLLOW)` · `Os.fstat` · `ParcelFileDescriptor.dup`, and the restore dialog's new fingerprint lines at 360dp, were not run in this build environment (no KVM).

## What's new in v0.2.1

- **Canonical tag budget in characters (code points) for Korean titles (`AppUpdater.CANONICAL_WINDOW` · `windowStartCodePoints` · `countCodePoints`)**: the streaming scanner counted the canonical element window in bytes (400), so a Korean title of 130 chars (≈390 bytes) before `rel="canonical"` cut the element and missed the canonical link. Both paths (string and stream) now count **4096 characters (code points)** and UTF-8 continuation bytes (`10xxxxxx`) are not new characters — a `<link … rel="canonical" …>` tag with a 1400-char (4200-byte) Korean title now reads `v0.2.1`, while 4200 chars are dropped to the first link. Fragments cut at the window edge (`v0.2.`) are discarded too (`firstTagInCutElement`). Re-confirmed that `rel="canonical\u000balternate"` (vertical tab U+000B) is not canonical.
- **Update APK provider TOCTOU defence (`UpdateProvider.openFile` · `AppUpdater.storeVerifiedApk`)**: opens once with `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`, checks `S_ISREG` via `Os.fstat` and hands over `ParcelFileDescriptor.dup`. A leftover `.part` is deleted before writing and re-checked (no link / regular file only), so a hard-linked `.part` can no longer be truncated through.
- **`MAX_AT_MS` time cap (`BackupStamp` · `ScanStamp`)**: `253402250399999` (9999-12-31 23:59 even at UTC+14) — 16–18 digit times (5–8 digit years) are rejected and `encode`/`label` clamp. All of UTC, KST, UTC+14, UTC−12 and New York show a 16-char date.
- **C1 control characters (`U+0080`–`U+009F`, U+0085, U+009B)**: `Json.quote` escapes them as `\uXXXX`, and `PayStore.cleanText`/`unsafeCharCount` remove and count them via `Character.isISOControl`.
- **Practical improvement — JSON backup restore summary (`RestoreDelta`)**: after restoring in Settings `백업 · 복원`, the result dialog shows `복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개` / `달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)` and the difference from the last JSON backup (`BackupStamp`).
- **Re-render on return (`MainActivity.lastRenderedDay`)**: when the date changes while the app is in the background (midnight), `onResume` redraws the calendar's today mark and payday D-day.
- **Verification**: JVM unit tests **1,999/1,999 passed** — Korean titles 1400/4200 chars, 401 boundary sizes, invalid UTF-8, `rel` tokens · vertical tab, `O_NOFOLLOW`/`S_ISREG` contract, hard-linked `.part`, `MAX_AT_MS` across 5 zones, C1, `onResume`, `RestoreDelta`, contrast · 360dp contract · absolute rules, six-language READMEs.
- **Not verified on a device**: the `Os.open(O_NOFOLLOW)` · `fstat` · `dup` update install screen, midnight re-render on return, and the line wrapping of the restore summary dialog were not run in this build environment (no KVM).

## What's new in v0.2.0

- **Streaming HTML skip fix (`AppUpdater.htmlSkip` · `readHtmlTag`)**: the byte scanner misread `<!--` and `<![CDATA[` inside a quoted attribute value of a tag as a comment/CDATA and swallowed the following canonical link. On valid HTML like `<a title="<!--">…<link rel="canonical" href="…">`, only the stream path fell back to an older release link. `htmlState` gains a `tagQuote` slot (length 6) and tracks being inside a tag (`sub = 5`) from the first character after `<`, opening quotes only after `=` and closing the tag at an unquoted `>` with the same `attrStep` rule as the string path. An empty declaration `<!>` now closes at its own `>`, and `<` inside a bogus declaration no longer restarts it. 12 page variants give the same canonical `v0.2.0` through `tagFromHtml` and `readHtmlTag` at every 1–40 and 64-byte chunk boundary.
- **ABOUT app info card tidy-up (`AppFacts.versionLine` · `featureSummary`)**: the description line now reads `현재 버전 v0.2.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES` and a feature caption `4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 주휴수당·가산·공제 · 사진 OCR · JSON 백업 · GitHub 업데이트` is added.
- **Practical improvement — workday count + up to two lines in the calendar summary (`MainActivity.monthSummaryLine`)**: the thin summary line above the calendar now leads with workdays and total time — `12월 예상 1,234,567원 · 근무 12일 · 96시간 30분 · 급여일 D-3 · 지난달 대비 +50,000원` — and wraps to at most two lines so the payday D-day and month-over-month delta are not cut on 360dp screens. `NarrowLayout.CALENDAR_SUMMARY_DP = 40`, `CALENDAR_CHROME_DP` 224 (360×640 row height 6-week 62.3dp · 5-week 75.0dp).
- **Full regression re-check**: AppUpdater `rel` token list · non-ASCII U+FFFD · `attrStep` · 0-byte 64/65 · `.part` 6-hour boundary · linked `updates` directory guard; `PayStore` · `BackupStamp` · `ScanStamp` · `DocumentParser` · `OcrMessages` boundaries; 360dp/tablet badges and stamps contrast 6 pairs ≥ 4.5:1.
- **Verification**: JVM unit tests **1,955/1,955 passed** — 12 quoted-attribute comment pages × 1–40/64-byte chunks, empty `<!>` and bogus declaration, 0-byte/`.part`/symlink, core boundaries, ABOUT wiring, calendar two-line budget and row heights, 6 contrast pairs, version/2 permissions, six-language READMEs·CHANGELOG·release notes.
- **Not verified on a device**: the two-line calendar summary and ABOUT feature caption wrapping and dark contrast at 360dp, and a real GitHub release page with `<!--` inside a quoted attribute, were not run-verified in this build environment (no KVM).

## What's new in v0.1.9

- **Practical improvement — backup change hint (`BackupStamp.changeHint`, Settings `EXPORT · BACKUP` card)**: below the last JSON backup line, one more line compares the backup-time counts with the current workplaces, shifts and templates. All equal → `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.`; any difference → `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건` listing only the changed items (workplace → shift → template order, thousands separators) and highlighted in the warning colour (`op_warning`). Missing or broken stored values show no hint (null).
- **HTML `rel` token list (`AppUpdater.relHasCanonical`)**: `rel` is read as an ASCII-space-separated token list like HTML5, so a token that is exactly `canonical` counts (`rel="canonical alternate"` and `alternate canonical` accepted; `canonicalize`, `canonicalx`, `xcanonical`, `data-rel` refused; NBSP U+00A0 is not a separator).
- **Byte-scanner non-ASCII mismatch fix (`AppUpdater.canonicalTagOf`)**: the streaming scanner turned non-ASCII bytes of the element string into ASCII spaces, so `rel="canonical\u00a0alternate"` was read as canonical only on the stream path; non-ASCII bytes now become U+FFFD so both paths agree with `isCanonicalElement`.
- **Re-checked `<` inside tags and attributes glued right after a closed value**: `rel="canonical"href="…"`, `href="…"rel="canonical"`, single-quote variants, `rel="canonical"<href=…`, `<a <link rel="canonical" …>`, `<a x=<y rel="canonical" …>`, `title="<a>"` — 19 pages give the same result through `tagFromHtml` and `readHtmlTag` at every 1–40 and 64-byte chunk boundary.
- **Linked `updates` directory guard (`AppUpdater.cleanupStaleApks`)**: if the directory itself is a symbolic link, nothing is deleted and it returns 0. Re-checked the orphan `.part` 6-hour boundary (exactly 6 h kept, +1 ms removed), `readHtmlTag` 0-byte 64/65 boundary, and `BackupStamp`/`ScanStamp` 16/17-digit time, int overflow and full-width/Arabic digit boundaries.
- **Core and 4-tab regression re-check**: `PayStore`, `DocumentParser`, `ShiftSearch`, `RecentMonths`, `WeeklyAudit` samples and the 4-tab (`TABS`), `configChanges`, 360dp, tablet 720dp and dialog-width contracts.
- **Verification**: JVM unit tests **1,929/1,929 passed** — `BackupStamp.changeHint`, `relHasCanonical`, stream U+FFFD, 19 HTML pages × 1–40/64-byte chunks, 0-byte 64/65, `.part` 6 h / linked `updates` dir, stamp boundaries, core regressions, version/2 permissions, six-language READMEs·CHANGELOG·release notes.
- **Not verified on a device**: the two-line backup hint and warning colour at 360dp, and a real GitHub release page with a multi-token `rel`/NBSP, were not run-verified in this build environment (no KVM).

## What's new in v0.1.8

- **Quote-aware HTML canonical `rel` (`AppUpdater.isCanonicalElement`)**: `rel='canonical'` written inside another attribute's value (e.g. `<link title=" rel='canonical'" href="…v9.9.9">`) is no longer canonical. The element is read like HTML5 — tag name → attribute name → `=` → attribute value — so a decoy no longer beats the real canonical link (`v0.1.8`). `data-rel`, `canonicalize` and `href="…?rel=canonical"` are refused; double quotes, single quotes, unquoted values, spaces around `=`, `rel` after `href`, upper case, `title="a>b"` and `/>` still work.
- **HTML5 structures and mixed attributes re-verified**: DOCTYPE internal subset (ends at the first `>`), empty comments `<!-->`·`<!--->`, `--!>`·`--!!>`, CDATA `]]>` and the `attrStep` mixed-attribute matrix (13 pages) give the same result from `tagFromHtml` and `readHtmlTag` across every 1–40 and 64-byte chunk boundary.
- **Backup validation matches restore for dates and ids (`Shift.isIsoDate`, `BackupValidator`)**: only exact 10-character ASCII `yyyy-MM-dd` is a date (`-2026-12-10` is dropped on restore as the warning says). Dates and ids with control characters are judged after `cleanText`, so duplicate-id, unknown-workplace and `cleanedChars` warnings match the actual restore.
- **Stalled 0-byte stream wording unified (`BackupValidator.STALLED_MESSAGE`·`ScanIntake.STALLED_MESSAGE`)**: a storage stream that keeps returning 0 bytes more than 64 times now reads `파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.` for both backup restore and photo loading.
- **Export result delivered once · failed save clears the old notice (`MainActivity`)**: rotation and theme settings use `configChanges`; the theme `recreate()` passes state; the pending text is read from the cache file once. A failed new save clears the earlier success notice (`exportNotice`).
- **Search query 80-char boundary (`ShiftSearch.normalizeQuery`)**: if the cut at 80 falls inside an emoji (surrogate pair), the whole emoji is dropped instead of leaving a lone surrogate.
- **Practical improvement — last document analysis in one line (`ScanStamp`, Scan tab card)**: `최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식` / `… · 실패 · 문서 항목을 찾지 못했습니다` / `… · 실패 · 사진에서 글자를 읽지 못했습니다` (or `아직 문서를 분석한 적이 없습니다.` when none exists).
- **Re-verified**: light/dark contrast ≥ 4.5:1 for the three badge tones and stamp captions, `setSingleLine(false)` wrapping after `tag()`, `rethemeOpenDialog` → `render` → `updateActiveDialogWidth` order and no width change for a closed dialog.
- **Verification**: JVM unit tests **1,896/1,896 passed** — canonical quote awareness, HTML5 structures × 1–40/64-byte chunks, backup date/id rules, `STALLED_MESSAGE`, `ShiftSearch` surrogate boundary, `ScanStamp`, version/2 permissions, six-language READMEs·CHANGELOG·release notes.
- **Not verified on a device**: 360dp badge wrapping and the `ScanStamp` line, the stalled-stream message from a real SAF provider, and the export result across a theme `recreate()` were not executed on a device in this build environment (no KVM).

## What's new in v0.1.7

- **HTML attribute quote pairing (prevSig bug) fixed (`AppUpdater.attrStep`, `ATTR_DQ/SQ/EQ`, `elementAttrStateAt`)**: a value quote now opens only after `=` per HTML5 attribute rules, and a lone quote left in attribute-name position after a closed quote is ignored. `<a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">` used to return the earlier link's `v0.1.0` and now returns the canonical `v0.0.9`. `tagFromHtml` and `readHtmlTag` share the same state machine.
- **Full-width / Arabic-Indic hex digits and numbers rejected (`Json.isAsciiInt`, `DateTimeInput`, `GlassOpacity`, `AppUpdater.leadingInt`, `DocumentParser`)**: Unicode digits (`１２０００`, `١٢٠٠٠`) that `Long.parseLong`/`Integer.parseInt` would read are refused in backup string values, time/date input, version comparison and parsed document amounts; only ASCII 0-9 is accepted. `Json.isHex4` still allows only ASCII 4-digit hex.
- **`NOFOLLOW_LINKS` opens (TOCTOU defence)**: `AppUpdater.fileMatchesSha256`, `MainActivity.readPendingExport`/`restoreScanBitmapFromCache` and `LocalOcr.sha256Hex` open with `Files.newInputStream(..., NOFOLLOW_LINKS)` after the link check so a link swapped in between check and open fails.
- **BOM-only file as empty · consistent corrupt-backup message (`BackupValidator.EMPTY_MESSAGE`, `CORRUPT_PREFIX`)**: a file containing only `\uFEFF` now gets the empty-backup message, and syntax-broken backups use a shared prefix plus line/column.
- **Re-verified**: no truncated tag from a 0-byte `readHtmlTag` stream, 6-hour `cleanupStaleApks` boundary for orphan `.part`, 360dp wrapping and accessibility on summary badges, `rethemeOpenDialog` state preservation, immediate refresh of pay/stats/recent comparison after workplace edit/delete.
- **Practical improvement — last JSON backup time/count (`BackupStamp`)**: the Settings `내보내기 · 백업` card shows `마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개` (or `아직 JSON 백업을 저장한 적이 없습니다.` when none exists).
- **Verification**: JVM unit tests **1,866/1,866 passed** — prevSig quote pairing/chunk boundaries, full-width/Arabic digit rejection, `NOFOLLOW_LINKS` symlink refusal, BOM-only empty, `BackupStamp`, version/2 permissions, six-language READMEs·CHANGELOG·release notes.
- **Not verified on a device**: 360dp badge wrapping and the `BackupStamp` line, `NOFOLLOW_LINKS` refusal for a link planted in app-private cache, and the quote pairing on a real GitHub page were not executed on a device in this build environment (no KVM).

## What's new in v0.1.6

- **Orphan `.part` cleanup with a 6-hour boundary (`AppUpdater.cleanupStaleApks`)**: `PayCal-*.apk.part` files in the update cache are now removed only when they are **older than 6 hours** (`PART_STALE_MS` = 21,600,000ms). Recent `.part` files (including exactly 6 hours) and files with a future timestamp are kept as a possibly in-progress download; orphan `.part` files past 6h+1ms, old `.apk`/`.apk.sha256` files and symbolic links are cleaned as before. A `cleanupStaleApks(dir, keepName, nowMs)` overload pins the boundary in JVM tests.
- **Single-pass `Lang.format` (`Lang`)**: `{0}`·`{1}`·`{2}` placeholders are replaced in one left-to-right pass, so a `{2}` inside an argument is never substituted again (`format("{0}|{1}|{2}", "a{2}", "b", "c")` → `a{2}|b|c`). Out-of-range/non-numeric placeholders, null arguments and null templates are handled safely; existing `Lang.f`/`Lang.t` stay unchanged.
- **`.sha256` line-break boundaries (`AppUpdater.parseSha256Text`)**: hashes are read across CRLF, LF, lone CR and Unicode line separators (U+2028/U+2029). Full-width space (U+3000) and NUL are not delimiters; 63/65-char hex and malformed lines are still rejected.
- **Unicode line separators U+2028/U+2029 (`Json`·`PayStore`·`BackupValidator`)**: backup names/memos normalize U+2028/U+2029 to `\n` and count them in warnings/`cleanedChars`. `Json.quote` escapes them as `\u2028`/`\u2029`, `PayStore.csv` quotes cells containing them, and formula-injection detection treats cells starting with them as risky. JSON error line/column counting also counts them.
- **Nesting 64, 0-byte streams, mid-BOM recheck (`Json`·`BackupValidator`·`ScanIntake`)**: JSON nesting up to 64 levels (arrays, objects, mixed 32+32) parses; 65 levels throw `ParseException` without `StackOverflowError`. 0-byte streams, mid-token BOM, `Json.num`/`Json.bool` BOM, raw control-char rejection and DEL/U+FFFE/U+FFFF cleanup are locked in by regression tests.
- **Bulk/leap/year-boundary consistency (`ShiftSearch`·`RecentMonths`·`WeeklyAudit`)**: re-verified with 1,742 shifts (Feb 2028, leap day 2028-02-29): search order, period boundary (3/1 excluded), filters, gross estimate, 6/12-month year rollover, start day 28, leap-week weekly allowance attributed to March, and year-end week allowance attributed to 2027-01.
- **OCR memory, exceptions and consistent messages (`OcrSpec`·`OcrMessages`·`LocalOcr`·`GeminiOcr`)**: shared constants for empty-result (`EMPTY_TEXT_MESSAGE`), out-of-memory (`OOM_MESSAGE`) and default failure (`DEFAULT_FAILURE_MESSAGE`) are used by both on-device OCR and Gemini API. Failure wording rules live in pure-Java `OcrMessages` and `LocalOcr.describeFailure` delegates to them. `LocalOcr.prepare` recycles intermediate bitmaps on `OutOfMemoryError` and falls back to the original, `api.recycle()` failures no longer mask the original exception, and Gemini `OutOfMemoryError` returns the same memory message.
- **Practical improvement — pay/statistics summary badges (`PaySummaryBadges`, `MainActivity.addSummaryBadges`)**: the `Pay` tab summary card now shows badges for the amount remaining to / exceeding the monthly goal (`목표까지 123,456원 남음`, `목표 +12,345원 초과`, `목표 달성 · 100%`) and whether the average wage meets minimum wage (`최저임금 충족 · 102%` / `최저임금 미달 · 97%`). Text is built with `Lang.format`, each badge has an accessibility description, and only existing `op_success`/`op_warning`/`op_primary_container` palette tokens are used so the solid light/dark background rule stays intact.
- **Verification**: JVM unit tests **1,820/1,820 passed** — `.part` 6-hour boundary (5h59m59.999s, exactly 6h, 6h+1ms, future, symlink), single-pass `Lang.format` (`{2}` not re-substituted), `.sha256` CR/U+2028/U+2029, U+2028/U+2029 cleanup/CSV/escaping, nesting 64/65, 0-byte/BOM, 1,742-shift search/trend/weekly audit, OCR messages/OOM, `PaySummaryBadges`/UI source contract, version/2 permissions, six-language READMEs·CHANGELOG·release notes.
- **Not verified on a device**: narrow-screen (360dp) wrapping/contrast of the summary badges, original-bitmap fallback after OCR OOM, 6-hour `.part` cleanup in the Android app-private `cache/updates`, and 0-byte returns from a real SAF DocumentsProvider were not executed on a device in this build environment (no KVM).

## What's new in v0.1.5

- **Symbolic-link defenses (`AppUpdater` · `UpdateProvider` · `ScanProvider`)**: added `isSymlink` and `apkFileIntact` (rejects links, checks the ZIP local header and EOCD) so a 0-byte/truncated pending APK or a link planted in the update cache is never offered to the installer. `fileMatchesSha256` returns false for links; `storeVerifiedApk` never writes through a link at the `.part` or destination path (it unlinks it first) and refuses a linked update directory. `cleanupStaleApks` unlinks only `PayCal-` named links themselves (including dangling links and a link at the keep name, leaving the target intact) and leaves other apps' files and real folders alone. `UpdateProvider.resolveApk` and `ScanProvider.resolve` also refuse links.
- **Zero-byte stream defense (`BackupValidator.readAll` · `ScanIntake.readLimited`)**: a DocumentsProvider that keeps returning 0 bytes from `read()` can no longer truncate a backup/photo or spin forever (transient zeros are retried; 64 consecutive zeros end in `IOException`). The same rule is applied to every read loop: backup restore, photo reading, `AppUpdater.readHtmlTag`/`downloadBytes`/`readText`, `GeminiOcr`, and `LocalOcr`.
- **Mid-document U+FEFF (BOM) and raw control characters (`DocumentParser` · `AppUpdater` · `Json`)**: BOMs and zero-width characters between a label and its value are stripped so `시급: \uFEFF10,320원` is parsed. Mid-file BOMs in `.sha256` files and BOMs inside string values (`Json.num`/`Json.bool`) are read; unescaped control characters inside JSON strings are rejected as damaged JSON.
- **4-tab rotation and dialog window width (`NarrowLayout.dialogWindowWidthDp`, `updateActiveDialogWidth`)**: every dialog window uses `min(520, screen−32)` dp and an open dialog is resized to the new screen after rotation or multi-window changes.
- **Scan copy cleanup**: `cacheDir/scan_photo.bin` is deleted when there is no state to restore and symlinks/0-byte files are refused on restore. The camera capture copy `cache/scans/capture.jpg` is removed after the result is read, on finish, and on a fresh start via `ScanProvider.clearCapture`.
- **Date-detail `[Duplicate]` · `[Edit]` · `[Delete]` accessibility and touch size**: `[Delete]` now has a workplace+time accessibility description, and small buttons have a 48 dp minimum touch height (was 44 dp).
- **Verified**: **1,755/1,755 JVM checks pass** — three kinds of link cleanup, `apkFileIntact`, zero-byte streams, mid-document BOM/control characters, dialog width, scan copy cleanup, accessibility, version & 2 permissions, 6-language READMEs/CHANGELOG/release notes.
- **Not device-tested**: dialog width re-apply on rotation/multi-window, `[Delete]` accessibility description and 48 dp touch, `capture.jpg` cleanup after camera capture, and a real SAF DocumentsProvider returning zero bytes were not executed in this build environment (no KVM).

## What's new in v0.1.4

- **`[복제]` (Duplicate) in the day detail — copy one shift to another day (`ShiftPlanner.copyShift`, `openShiftDuplicateDialog`)**: each shift row in the day detail now has a `[복제]` button below the name. It copies that shift (workplace, start, end, break, absence, memo) to another date chosen with the button date picker or quick chips (tomorrow, in 2 days, in 3 days, same weekday next week, in 2 weeks). The original date, a date that already has the same shift, and a shift whose workplace is gone are refused with a message. The button row sits below the name row so workplace names stay readable at 360 dp.
- **One-screen calendar height budget (`NarrowLayout.calendarRowHeightDp`, `calendarCellFit`)**: for 6-week months (August 2026, October 2027, …) on 360 dp phones and tablets in landscape, the week-row height is derived from the screen height and week count, and each cell shows only as many shift chips (at least 1, at most 2 on narrow screens, 3 on tablets), `+N` overflow and daily pay lines as fit. The tablet's 720 dp centered grid width is now reflected in the cell width model too.
- **HTML5 empty comments · `--!>` · CDATA scanner fix (`AppUpdater`)**: `<!-->` and `<!--->` now close immediately as HTML5 empty comments (they used to swallow the rest of the document and hide the following canonical link). Comments also end at `--!>` (`--!->` does not close), and `<![CDATA[ … ]]>` is skipped up to `]]>` (case-insensitive, even with `>` inside). Both `tagFromHtml` (chars) and `readHtmlTag` (byte-incremental) follow the same rules.
- **Type-safe `SharedPreferences` (`SafePrefs`)**: `getInt`/`getLong`/`getString`/`getBoolean` throw `ClassCastException` when a key holds another type. The new pure-Java `SafePrefs` reads the `getAll()` map with `instanceof` checks (`getString`, `getBoolean`, `getInt`, `getLong`); every read in `UpdateCenter`, `MainActivity`, `OcrPrefs`, `ThemePreference`, `LauncherIcons` and `Views` now goes through it, returning the default on a type mismatch.
- **Scan tab photo cache · immediate dialog palette re-apply**: the attached photo bytes are kept in the app-private `cacheDir/scan_photo.bin` so a theme switch (`recreate`) or process recreation restores the photo and its notes (cleared when the photo is removed, loading fails, or the app finishes; rotation keeps the bitmap because of `configChanges`). The scan confirm dialog keeps edited values as a draft, and the weekly repeat, copy-guide, Gemini confirm and shift duplicate dialogs re-draw immediately with the new palette when night/day mode changes.
- **Verified**: **1,710/1,710 JVM checks pass** — HTML5 empty-comment/`--!>`/CDATA pages read by both scanners across 1–24/64-byte chunks, `SafePrefs` type mismatches and numeric ranges, zero direct typed `SharedPreferences` reads, 6-week/360 dp/tablet cell budgets, `ShiftPlanner.copyShift`, scan photo cache, dialog re-theme, version & 2 permissions, 6-language READMEs/CHANGELOG/release notes.
- **Not verified on a device**: real 6-week cell heights and chip/`+N`/pay rendering at 360 dp and on tablets, the `[복제]` touch flow, photo restore after a theme switch, and HTML5 empty-comment handling on real GitHub HTML were checked only with JVM tests (no KVM here).

## What's new in v0.1.3

- **Main tab (Calendar) rebuilt as "just the month calendar on one screen", Naver-Calendar style**: the stacked cards above and below the grid (month summary with goal bar / last-month delta / stats / minimum-wage notices, weekly chips `WEEKS`, quick add `QUICK ADD`, clock-in timer, long banners, footer) are gone. The Calendar tab now shows only a **slim top bar** (`<` `2026년 12월` `>` · `오늘` · `+` add shift · theme toggle), **one thin summary line** (`12월 예상 1,234,567원 · 96시간 · 급여일 D-3 · 지난달 …`) and a **month grid that fills the screen height**. No scrolling is needed; on wide tablets the grid is centred at 720 dp.
- **Cells & selection**: 7 columns (Sun–Sat), Sundays/holidays red, Saturdays blue, today in a solid circle, and **the tapped day outlined with a 2 dp primary border** (`selectedDate` survives rotation). Cells show holiday names, workplace colour-bar chips (`6h`) and the daily estimate (`6.5만`). **Tap a day → opaque day sheet** (per-shift `[수정]` · `[삭제]`, `+ 근무 추가`, one-tap templates, **weekly repeat registration**, copy last week, clock in/out for today) and **long-press → quick copy** are unchanged.
- **Clear tab roles (3 → 4 tabs)**: **Pay & stats** holds the period summary (now with the payday D-day badge), goal bar, stats summary, recent 6 months, shift search, itemised breakdown, per-workplace totals and weekly allowance table. A new **Scan** tab gathers photo capture/pick, on-device OCR / optional Gemini API and clipboard/shared-text auto-fill. **Settings** holds workplaces, templates, clock-in timer, **export & backup**, OCR (Gemini API key), theme, Liquid Glass, 5 icons, update and app info. Shared text and the clipboard banner now open on the Scan tab.
- **Photo EXIF rotation + OOM defence (`PhotoOrientation`, `decodeScanBitmap`)**: portrait payslip photos whose pixels are landscape with only an EXIF Orientation tag (1–8) used to reach OCR rotated 90°. The orientation is now applied to the pixels before preview and OCR; on `OutOfMemoryError` decoding retries at double the sample size and finally reports a photo error instead of crashing.
- **OCR robustness**: `LocalOcr` verifies the copied `tessdata` by **SHA-256** as well as size and re-copies corrupted files (and rejects a fresh copy whose hash mismatches). `GeminiOcr` strips pasted whitespace, newlines, BOM and zero-width characters (`stripKeyNoise`), explains connection/read timeouts and missing internet in Korean, and appends the server's explanation for 401/403/429 after redacting the key (`redact`). The OCR result dialog now lets you fix the parsed **work time with button time pickers** and save it as a template.
- **Verified**: **1,657/1,657 JVM checks pass** — source contract of the one-screen calendar (4 tabs, slim bar, selected border, weighted grid rows, removed cards), per-tab moves, `PhotoOrientation` rules for all 8 orientations, EXIF/OOM defence, `tessdata` SHA-256 verification, `GeminiOcr` key cleanup/timeouts/403 detail, result-dialog time pickers, version & 2 permissions, 6-language READMEs, CHANGELOG and release notes.
- **Not verified on device**: one-screen calendar layout and top-bar touch height at 360 dp / tablet landscape, cell content height on 6-week months, real OCR accuracy for EXIF-rotated photos, and tessdata re-copy recovery were not run on a device in this build environment (no KVM).

## What's new in v0.1.2

- **Every date and time input is now a button-style calendar / time-spinner picker (`DateTimeInput`, `DatePickerDialog` · `TimePickerDialog`)**: the **date, start and end** in the add/edit-shift dialog, **start and end** in the add/edit-template dialog, the **copy-to date** in the long-press quick-copy dialog and the **base date** in the weekday-repeat dialog are no longer typed by hand — each is a button field showing the current value. A date field shows `2026-12-26 (토)` with the weekday and opens a calendar (`DatePickerDialog`) when tapped; a time field shows `09:00` and opens a 24-hour hour/minute wheel spinner (`TimePickerDialog`, `is24HourView=true`). Date fields carry a calendar icon and time fields a clock icon, with an opaque palette that follows the light/dark theme.
- **Same stored formats and data**: pickers open at the current value; empty or invalid values fall back to today / `09:00`·`15:00`. Results are written back in the existing formats (`YYYY-MM-DD`, `HH:MM`), and legacy typed forms (`2026.12.26`, `9시`, `0900`) plus the weekday label are still parsed. Changing the date while editing a shift keeps workplace, times, break, memo and absence.
- **A visible [수정] (edit) button everywhere**: shift rows in the day detail, **shift search (`ShiftSearch`)** result rows, each week in the **weekly holiday-allowance (`WeeklyAudit`)** table (a visible `이 주 근무 수정` button, plus tapping a week row or calendar week chip lists that week's shifts with `[수정]`/`[삭제]`), and the **shift template list** now have a prominent `[수정]` button. The workplace `[수정]` button is emphasised too. Edit dialogs label the save button `수정 저장`, and templates can be fixed right away (absence is the `결근` toggle inside the shift editor; weekly-allowance off is in the workplace editor).
- **Picker lifecycle**: only one picker at a time; opening another dialog, switching theme or leaving the screen dismisses an open picker so no window leaks or dialogs stack.
- **Verified**: **1,610/1,610 JVM checks pass** — `DateTimeInput` date/time conversion (weekday label, invalid values, leap years, `24:00`, past-midnight, defaults), picker source contract (`DatePickerDialog`, 24-hour `TimePickerDialog`, spinner theme, zero remaining direct date/time text inputs, lifecycle cleanup), the `[수정]` buttons and `수정 저장` labels on every screen, light/dark styles and contrast, and the 6-language READMEs, CHANGELOG and release notes.
- **Not verified on a device**: real-device calendar/time-wheel rendering and touch feel, dark-theme picker colours, and the picker button layout on a narrow 360 dp screen were not run in this build environment (no KVM).

## What's new in v0.1.1
- **Read text straight from a photo — on-device OCR (`LocalOcr`, `OcrSpec`)**: in `[근무지 · 설정] → DOCUMENT SCAN`, attach a payslip or contract photo and press `[사진 글자 읽기 (기기 안)]`. **Tesseract4Android 4.9.0** (Tesseract 5.5.1 · Leptonica 1.85.0) with the official `tesseract-ocr/tessdata_fast` **Korean (`kor`) + English (`eng`)** models reads the text. The language data (1,677,415 + 4,113,088 ≈ 5.5 MB) and JNI libraries (`arm64-v8a`, `armeabi-v7a`) are bundled in the APK, so it works **offline and free from the first run** and photos never leave the device. The APK grew from about 0.58 MB to about 9.7 MB.
- **Optional own Gemini API key OCR (`GeminiOcr`, `OcrPrefs`, settings `OCR` card)**: OFF by default. In the `OCR` card you can enter, save and delete your own **Gemini API key** in a password field; only after a key is saved does `[Gemini API로 읽기]` appear on the photo screen. Pressing it shows a confirmation that the photo will be sent to Google, then sends it to `gemini-2.5-flash` (`generativelanguage.googleapis.com`) — the key travels only in the `x-goog-api-key` header, never in the URL or body — using your own key's quota and billing.
- **Key never exposed**: the key is stored only in app-private `SharedPreferences` (`paycal_secret`), never in backup JSON, restore validation, the app info card, update check, logs or sharing. The UI shows only the last 4 characters (`••••abcd`) and error messages redact the key (`redact`). No API key or secret is hard-coded in the app, repo or APK.
- **OCR → preview → apply**: cleaned text (`OcrSpec.sanitizeOcrText`) goes straight to `DocumentParser`, then into the existing **opaque preview & confirmation dialog**; nothing is saved until you edit it and press `[반영]`. If the parser finds nothing, the read text fills the paste editor. The OCR status note (`ocrStatus`) survives rotation.
- **No permission change**: still exactly **2 permissions**, `INTERNET` and `REQUEST_INSTALL_PACKAGES` (on-device OCR needs none; the Gemini mode reuses `INTERNET`). The manifest only adds `android:extractNativeLibs="true"`.
- **Verified**: **1,538/1,538 JVM checks pass** — bundled `tessdata`/`classes.jar` sizes and SHA-256 match the official files, 2 ABIs × 4 `.so` files exist, `build.sh` packaging, `ocrScale`, `sanitizeOcrText`, OCR text → `DocumentParser`, Gemini key rules/masking/`redact`, request body and response/error parsing, a local HTTP round-trip (key header only, never in URL/body, redacted even when the server echoes it, no call without a key), backup/app-info/update/log non-reference, zero hard-coded keys in the repo, and the 6-language READMEs, CHANGELOG, release notes and `docs/OCR_DECISION.md`.
- **Not verified on a device**: real-device Tesseract Korean accuracy, speed, memory and native-crash behaviour, a live Gemini API call (needs your own key), and the rendering of the OCR card/progress UI were not run in this build environment (no KVM).

## What's new in v0.1.0

- **App info card in Settings (`AppFacts`, `buildAppInfoCard`)**: at the bottom of `[근무지 · 설정]`, the `ABOUT` section shows a one-line badge — version `v0.1.0`, 2 permissions, and the saved workplace/shift/template counts (e.g. `v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개`; wraps on narrow 360 dp screens), followed by each permission's purpose (`INTERNET(GitHub latest version check) · REQUEST_INSTALL_PACKAGES(update install screen)`) and the on-device record summary. `AppFacts.PERMISSIONS` is checked against the manifest declaration order in tests.
- **SAF export success notice kept in the EXPORT card (`exportNotice`)**: after saving a JSON backup or CSV payslip through the system file picker, a green callout `파일로 저장했습니다` shows the bytes · workplaces · shifts · templates (CSV: shift count) and stays across rotation/recreation; restoring a backup clears it.
- **v0.1.0 final audit (reproduced + regression tests)**
  - `AppUpdater`: skips HTML comments (`<!-- … -->`), declarations (`<!DOCTYPE …>`) and processing instructions (`<?…?>`); looks for the element end `>` only outside quoted attributes; judges canonical elements incrementally in linear time (1.5 MB tag run, 2 MB comments, 2 MB markers, open-quote `>` repeats all under 2 s); never returns a fragment tag cut at the scan budget; accepts only 4-hex `\u` escapes (signs rejected); `cleanupStaleApks` deletes only `PayCal-`-prefixed files (other apps' APK/`.part`/`.sha256` preserved).
  - `BackupValidator`/`PayStore`: `exportedAt` ISO-8601 offsets and fractional seconds, top-level member only, legacy date-only values still accepted, nesting 64/65, lone surrogates, DEL, U+FFFE/U+FFFF and BOM.
  - Calculation boundaries: deleted workplace, month-boundary (11/30–12/6) and year-crossing (12/28–1/3) weekly allowance, zero-won month, goal saturation, leap year, 5+ weekly 45 h and weekday 16:00–02:00 stacked premiums. UI: `rethemeOpenDialog` drafts, SAF leftover cleanup, `onDestroy`, 360–599 dp, WCAG 30 text (4.5:1) + 7 non-text (3:1) pairs.
- **1,496 JVM checks** (1,448 from v0.0.9 + 48 for v0.1.0): AppFacts, app info card, `exportNotice` source, comment/DOCTYPE/PI/quoted `>` pages across 1–24-byte chunks, every budget cut, adversarial pages under 2 s, strict `\u`, `PayCal-` prefix cleanup, exportedAt/surrogates/BOM, calculation boundaries, 360–599 dp, WCAG, 6-language README (v0.1.0 section, versionCode 10, `PayCal-0.1.0.apk`).
- Not verified on a device: the app info card badge and permission captions, the `파일로 저장했습니다` callout persisting across rotation and clearing on restore, and real GitHub HTML handling were verified with JVM pure-Java tests and source checks only.

## What's new in v0.0.9

- **Search result summary badge (`ShiftSearch`)**: when the pay/stats `SEARCH` card finds matches it shows a one-line badge with count, hours and estimated gross pay (`검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일`), followed by a one-line note: `세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외 · 최저임금 2026년 10,320원` (both years for cross-year hits). The estimate groups only matched shifts by workplace·date and uses the same formula as `PayCalculator`'s daily amount (base + 5+ employee premiums); shifts whose workplace was deleted contribute 0.
- **Backup JSON `exportedAt` metadata (`PayStore.exportedAtNow`/`exportedAtLabel`, `BackupValidator`)**: backups now record an ISO-8601 offset timestamp with seconds (`2026-12-26T07:45:12+09:00`) and the restore check summary shows `내보낸 시각: 2026-12-26 07:45`. Old v1 backups (date-only or no `exportedAt`) still validate and restore; only the top-level `exportedAt` is read.
- **Final deep audit — bugs fixed**
  - `AppUpdater.tagFromHtml`: when `rel="canonical"` came after `href`, the 300-char back-scan picked an earlier release link (e.g. v0.0.1) as canonical; it now reads from the element's `<` up to 400 chars after `rel`.
  - `AppUpdater.parseSha256Text`: a line starting with 64 hex chars but lacking a separator (65+ hex, `0x…`, `hex:file`) was silently skipped and another valid line's hash returned; any malformed hash line now rejects the file.
  - `AppUpdater.cleanupStaleApks`: no longer deletes symbolic links. `SingleFlight` state (one at a time, adopt, adopt while DELIVERING, take) and the `isDownloadInFlight()` guard are covered by tests.
  - `Json.quote` · `PayStore.cleanText`/`encode`: U+FFFE · U+FFFF (not allowed in XML 1.0) and DEL are cleaned/escaped, and `encode` runs every text field through `cleanText` so re-encoding stays idempotent.
  - `ShiftSearch.haystack`: the search target was capped at 80 chars by query normalisation, hiding memos/names past 80 chars; it now uses an uncapped `normalizeText`.
  - `MainActivity`: a leftover SAF staging file (`pending_export.txt`, contains wage data) is cleaned in `onResume` (kind left without result), on `isFinishing()` and on recreate without a pending export; on night/day change the JSON paste, document paste and quick-copy dialogs reopen with the typed text/date; the shift-editor memo draft is capped at 64 KB and `onDestroy` detaches the dialog dismiss listener first.
- **1,448 JVM checks** (1,380 from v0.0.8 + 68 for v0.0.9): search gross estimate (holiday/overtime/night with 5+, deleted workplace, cross-year minimum wage), haystack cap removed, exportedAt (new, old v1, missing, numeric, nested), canonical rel after href, strict `.sha256`, nesting 64/65 and 20,000, symlink cleanup, SingleFlight, U+FFFE/U+FFFF/DEL and 12,000 idempotence, deleted workplace, month-boundary week (11/30–12/6), cross-year week (12/28–1/3), leap 2028, zero-minute month, Long.MAX_VALUE goal, 5+ premium boundaries (45h, 40h/40h+1m, holiday+night, split shifts), MainActivity source, 360–599 dp, 30+7 WCAG pairs, 6-language README structure.
- Not verified on a device: the v0.0.9 search badge/caption, `exportedAt` summary, dialog drafts kept across theme change and SAF leftover cleanup were verified only with JVM pure-Java tests and source checks.

## What's new in v0.0.8

- **Shift record quick search (`ShiftSearch.java`)**: a `SEARCH` card under the pay/stats `SUMMARY` (below the 6-month card) finds this pay period's shifts by **workplace name, memo and date**. It follows the pay-screen workplace filter and ignores shifts outside the period. Unicode NFC, case-insensitive, AND across space-separated words (`카페 대타`), `결근` is searchable, and a shift whose workplace is gone shows as `알 수 없는 근무지`. Tapping a result line (`12/7 (월) 09:00~15:00 · 6시간 · 대타 근무`) opens that day's detail, with a `검색 결과 2건 · 12시간 · 2일` summary above. The query is **kept across rotation and recreation** (`shiftQuery`, 2,000-char cap) and only the card's result list is redrawn while typing (`검색어 지우기` button included).
- **Dated export file names (`PayStore.backupFileName` / `summaryFileName`)**: JSON backup suggests `PayCal-backup-YYYYMMDD-HHmm.json`, the CSV payslip suggests `PayCal-summary-YYYY-MM.csv`.
- **Deep-audit fixes**
  - `BackupValidator` · `Json.stripLeadingBom`: a backup whose BOM sat after leading whitespace (`" \uFEFF{...}"`) was readable by `PayStore.decode` yet rejected by the validator; both now share one BOM rule (whitespace/BOM-only input is rejected). Backups are read from **top-level members only** (`{"meta":{"app":"OtherApp","shifts":[…]}}` is not misread); lone surrogates/control characters are cleaned and a 12,000-shift round trip is byte-identical.
  - `AppUpdater`: accepts a BOM after a newline in `.sha256`; canonical detection accepts upper case, spaces and unquoted values and no longer mistakes `data-rel` or `canonicalize` for canonical. New `cleanupStaleApks` removes old APKs, `.part` files and left-over `.apk.sha256` (skipped while a download is in flight), and a pending APK without a valid recorded SHA is deleted instead of being offered for install.
  - `RecentMonths`: deleted-workplace shifts no longer count in the annual "recorded N months", and a year with only the previous year's last-week weekly allowance no longer reads "no record" (`annualHasRecord`). `PayStats` year-weighted minimum wage ignores shifts of workplaces outside the result.
  - `MainActivity`: on a night/day change the open dialog is re-rendered in the new palette immediately with the same date, inputs and wording (`rethemeOpenDialog`) instead of just being closed.
- **1,380 JVM checks** (1,295 from v0.0.7 + 85 for v0.0.8): ShiftSearch (NFC, case, AND, date, `결근`, filter, period boundary, deleted workplace, empty query, 5,000-shift performance), file names, top-level-only backup, BOM after whitespace, lone surrogates, 12,000 round trip, `.sha256` BOM, canonical case/attribute boundaries, 1–24 byte chunks, `cleanupStaleApks`, RecentMonths annual attribution, zero-won month and 12-month window, PayStats weighting, WeeklyAudit no-wage/disabled/empty, GoalProgress zero goal, PaydayCountdown month-end/leap day, MainActivity search/theme/recreation source checks, 360–599 dp, WCAG, 6-language README structure.

## What's new in v0.0.8

- The v0.0.8 shift search card (typing, focus, tapping a result), keeping the query across rotation, re-rendering the open dialog on night/day change and `cache/updates` cleanup were verified by JVM pure-Java tests and source checks only, not on a real device screen.


- **6-month comparison · annual totals mini card (`RecentMonths.java`)**: in the pay/stats `SUMMARY` section a small card under the settlement summary shows the last 6 months (same pay-cycle start day and workplace filter): hours and take-home per month, change vs. the previous month (`+N` / `-N` won), monthly average and best month, and the calendar-year total (take-home, hours, months with records). The settlement text gets a `[최근 6개월 추이 · YYYY년 M월~M월]` block and the CSV gets a `최근 6개월 비교` table plus a `YYYY년 누적` row.
- **Workplace status badge (`Workplace.statusBadges`)**: each `BY WORKPLACE` row shows a one-line badge such as `3.3% 공제 · 5인 이상 · 주휴 적용` (tax mode, 5+ employees, weekly allowance on/off).
- **Deep-audit fixes**
  - `AppUpdater.readHtmlTag`: overlapping prefixes (`/releases/releases/tag/…`) now found with KMP, the full-HTML copy (O(n²)) replaced by a 1024-byte ring (linear time), tags over 96 chars rejected, and canonical links recognised even when `rel` comes after `href`. `parseReleaseJson` limits nesting to 64 and defends against `StackOverflowError`; `parseSha256File("")` returns null.
  - `PayStore.decode`: 8,000 duplicate/empty ids now decode linearly (`IdAllocator`), and `PayData.newId` uses a HashSet. `encode` normalises overnight times so re-encoding a decode is byte-identical.
  - `PayStats`: one won below minimum wage (10,319) used to round to `100% · -1원`; it now shows `99% · -1원`.
  - `MainActivity`: `onDestroy` clears every pending `main` callback; stale `cacheDir/pending_export.txt` is removed when the save picker cannot open or on a fresh start.
- **1,380 JVM checks** (1,237 from v0.0.6 + 58 for v0.0.7): readHtmlTag 1–48 byte chunks, overlapping prefixes, 96-char cap, 2 MB dense linear time, JSON 64/65 and 200k nesting, empty sha256 file, 8,000 duplicate ids, max-size self-backup (12,000 shifts) and 2,000,000-char / 4 MB boundaries, ShiftPlanner 5,000, leap day 2/29, New Year crossing, split absence, holiday+night stacking, minimum-wage 10,319/10,320/10,321 boundaries, RecentMonths 6 months/annual/filter, text/CSV blocks, status badges, onDestroy/recreation/SAF recovery source checks, 360–599 dp card widths, WCAG pairs, 6-language README structure.
## What's new in v0.0.6

- **One-tap template add tidy-up (`ShiftPlanner.addTemplate`)**: the date detail card now has an `이 날에 템플릿으로 바로 추가` chip row that adds a saved template to the chosen day in one tap. A shift with the same date·workplace·time is skipped (no more double entries from repeated taps); a template without a workplace uses the selected workplace, then the first one.
- **Backup/restore detail summary card (`BackupValidator.Result.summaryText`)**: after a restore, one card shows workplace/shift/template counts, skipped items (non-object, bad dates), fixes (duplicate ids, control chars/half emoji, out-of-range times/numbers, BOM) and notes (unknown workplaces, defaults added).
- **Monthly weekly-allowance total badge (`WeeklyAudit.Summary.totalsLine`)**: a one-line badge at the top of `WEEKLY ALLOWANCE` (`received 82,560 · lost 33,024 · up to +30,960 if you work more`), the same line under `[주별 주휴]` in the exported text, and weekly chips that show both opportunity and lost allowance.
- **Deep-audit bug fixes**
  - `AppUpdater.readHtmlTag` (new): the 200-HTML update fallback no longer returns a tag cut at the 2 MB cap (e.g. `v0.0.`); a byte-incremental scanner handles every read chunk (1 byte–8 KB) and cap truncation, preferring `rel="canonical"`.
  - `prerelease:true` / `draft:true` releases are rejected for update prompts (web redirect fallback); `fallbackRelease` also rejects `-beta`-style prerelease tags; `pendingState` re-checks the safe-name rule.
  - `WeeklyAudit.Week.hint` compares opportunity + forfeited together; two split shifts absent on one day now read `1 day absent` (`WeekWorkplace.absentDays`).
  - SAF pending export text lives in a cache file instead of the state Bundle (a 5,000-shift JSON is 660 KB), and a lost pending export reports failure instead of silently doing nothing.
  - `DocumentParser`: `시업 09:00 종업 18:00` / start-end clock labels, `|` separators after a workplace name, and the `월 급여액:` label.
- **1,237 JVM checks** (1,141 from v0.0.5 + 96 for v0.0.6): readHtmlTag across 13 chunk sizes and cap cuts, prerelease/draft rejection (local HTTP), pendingState, leap-year February, 31→28/29 payday clamp, year-crossing weekly allowance, seven 5+ employee overlap premiums, PayStats cross-year weighting, 5,000-shift round trip (≤5 s, <1 MB), restore summary counts, contract time formats, false-positive guards, 100k-char boundary, 360–599 dp text widths and extra WCAG pairs.

## What's new in v0.0.5

- **Weekly holiday-allowance breakdown · leak check (`WeeklyAudit.java`)**: for each Mon–Sun week of the pay period it explains whether the weekly allowance was paid, **how many minutes are short of 15 h**, the **allowance you would earn by working more at that workplace** (`14 h 54 min · 6 min short of 15 h · allowance chance 30,960 KRW`), **allowance lost to an absence** (33,024 KRW for 16 h with full attendance), **allowance lost to the allowance-off setting** (41,280 KRW for 20 h), a 0 KRW wage, and weeks with no work. It appears in the `주휴 누수 점검` callout at the top of `WEEKLY ALLOWANCE` and a note under each week row, in the calendar `WEEKS` chips and monthly leak line, in the `[주별 주휴]` block of the settlement text and in the `판정` column of the CSV weekly table. With several workplaces in one week, the opportunity is the **single closest workplace**, not the sum. Weeks with no work now show `—` instead of a red `개근 X`, and weeks that met 15 h with the allowance switched off show the reason.
- **Calendar long-press → copy a day to another date (`ShiftPlanner.copyDay`)**: long-press a date with shifts to copy all of them (workplace, times, break, absence, memo) to tomorrow, the day after, 3 days later, the same weekday next week, 2 weeks later, or any typed date. New ids are assigned and an identical shift already on the target date is skipped.
- **Deep-audit bug fixes**
  - `PayStats`: with a workplace filter, average wage/hours/minimum wage used the filter but the **weekly-allowance share used the unfiltered total**.
  - `WeekSummary.allowance`: 30 workplaces × 40 h/week × the 10,000,000 KRW wage cap (2.4 billion per week) overflowed int to a negative number → `long`.
  - `AppUpdater` pre-release SemVer: `beta.10` compared below `beta.2` (string order) → SemVer 2.0.0 §11 (numeric identifiers numerically, numeric before alphanumeric, shorter list first).
  - Strict `.sha256` parsing (`parseSha256Text`/`parseSha256File`): rejects 63/65-char digests, two different digests, or a digest buried in prose or in the file-name slot. The 200-HTML fallback prefers the canonical link and finds the tag in pages over 512 KB (up to 2 MB).
  - Deeply nested JSON (`[[[[…`) caused `StackOverflowError` → rejected at a 64-level depth cap; a huge 20,000-entry array is warned about without an exception.
  - Restored strings drop control characters and DEL (tab/newline kept) and turn lone surrogates into U+FFFD; duplicate ids keep the first item and get fresh ids for the rest; `endMin < startMin` is normalised as an overnight shift (+1440).
  - `MainActivity`: one dialog at a time (`activateDialog`), the automatic update prompt waits until other dialogs close, timers are removed and dialogs closed in `onDestroy`, timer ticks check `alive()`, a night-mode change re-themes dialogs, **the day dialog and the shift-editor inputs are restored after recreation**, a vanished workplace filter is reset, numeric overflow saturates instead of falling back to 0, and save caps match `PayStore`.
  - `DocumentParser` · `ScanIntake`: the 100,000-char cut and the 90-char banner trim no longer split an emoji; surrounding quotes/brackets are stripped from workplace names.
  - WCAG: 10 text tones × 5 backgrounds (light & dark) ≥ 4.5:1, 9 tonal-container pairs ≥ 4.5:1, 6 non-text pairs ≥ 3:1, and 360–599 dp calendar cell budgets are pinned by regression tests.
- **1,141 JVM checks** (1,009 from v0.0.4 + 132 for v0.0.5): every WeeklyAudit status, opportunity/leak aggregation, a cross-year 5-week cycle, absence + lateness, the 899/900-minute boundary, PayStats filter, copyDay, JSON depth/control chars/duplicate ids/overnight/huge array, emoji safety, SemVer · strict SHA-256 · 800 KB HTML fallback (local HTTP server), 100 WCAG pairs, 360–599 dp calendar, six-language READMEs.

## What's new in v0.0.4

- **JSON backup restore pre-check**: before overwriting, `BackupValidator` checks the BOM, schema (`paycal.v1`), broken lines (with line·column) and oversized files (2,000,000 chars / 4 MB) and shows detailed rejection reasons. Backups with a leading UTF-8 BOM are accepted; malformed entries, bad dates, unknown workplaces and out-of-range numbers (e.g. a 10,000,000 KRW hourly wage) are warned about and clamped.
- **Per-workplace-filter stats summary**: the pay summary now shows **average hourly wage** (time-weighted), **weekly-allowance share** (of gross), **vs. minimum wage** (weighted by worked minutes per year) and **total hours**, and the settlement text adds a `[통계]` line. It recalculates for the all-workplaces view or the selected workplace filter chip.
- **Deep-audit bug fixes**
  - Goal progress showing `-100%` when `net × 100` overflowed, and goal-sum overflow.
  - CSV formula injection: cells starting with `\r`/`\n` or `=` after leading spaces now get a leading `'`; newlines are preserved inside quoted fields (RFC 4180).
  - Restoring a JSON backup with a leading UTF-8 BOM failed (the parser stopped at the BOM); JSON syntax errors now report line and column.
  - The 200-HTML update fallback failed on HTML quotes; a corrupted cached update APK is now deleted when its SHA-256 no longer matches.
  - A break equal to or longer than the total span was reported as "meets minimum" (now warned); a start = end shift was counted as 24 h (now 0 min).
  - Parser false positives for workplace names (`근무지 주소` → `주소`, `(근무지) ○○편의점`) and a length cap for huge documents (first 100,000 chars with a note).
  - WCAG non-text contrast 3:1: dark choice-chip stroke (2.90→3.40), light/dark slider tracks (2.42/2.69→3.53/3.51), light Sunday red (`#C62828`, 4.88 on surface_high).
- **1,009 JVM checks** (823 from v0.0.3 + 186 for v0.0.4): split/overnight/holiday stacking, boundary weeks and cross-year cycles, item-wise deduction truncation, document parser, CSV/BOM/backup validation, update 403→302 · 200 HTML · corrupt APK · clock rollback, WCAG contrast, 360 dp narrow layout, six-language READMEs.

## Document scan · photo OCR · auto-fill (v0.1.1)
- **On-device OCR (Tesseract Korean + English, default)**: attach a photo and press `[사진 글자 읽기 (기기 안)]`; Tesseract4Android 4.9.0 (Tesseract 5.5.1 · Leptonica 1.85.0) with the official `tessdata_fast` `kor` and `eng` models (about 5.5 MB) is bundled inside the APK and reads it offline. Supported ABIs are `arm64-v8a` and `armeabi-v7a`; photos never leave the device. On first use the language data is copied from assets to app-private storage (`filesDir/ocr/tessdata/`). ([docs/OCR_DECISION.md](docs/OCR_DECISION.md))
- **Optional own Gemini API key OCR (OFF by default)**: enter, save or delete your own Gemini API key in `[근무지 · 설정] → OCR`. Only with a saved key does the photo screen show `[Gemini API로 읽기]`; pressing it asks for confirmation that the photo will be sent to the Google Gemini API (`gemini-2.5-flash`). The key lives only in app-private `SharedPreferences` (`paycal_secret`), never in backup JSON, app info, updates, logs or sharing, and only its last 4 characters are shown. No API key is hard-coded in the app, repo or APK.
- **Photos still attach as before**: `사진 촬영` (`ACTION_IMAGE_CAPTURE` + app-private `ScanProvider`) / `사진 선택` (`ACTION_OPEN_DOCUMENT`) keep a payslip or contract photo only inside the app. Paths that do not use OCR send nothing out.
- **Device text extraction, clipboard and share remain as helpers**: text copied with the device's built-in text extraction (Galaxy text extraction, OPPO/ColorOS Smart Text, Google Lens, iPhone Live Text) is auto-detected on the clipboard and shown as a summary banner with `[복사한 글자로 자동 기입]` when the parser reads 2 or more distinct fields. Sharing text from another app and choosing PayCal (`ACTION_SEND text/plain`) opens the paste dialog directly — no extra permission.
- **Korean parser** (`DocumentParser.java`): workplace name, hourly/monthly/base pay, weekly allowance, overtime/night/holiday pay, meal allowance, national pension/health/long-term care/employment insurance, income/local tax/3.3%, total deductions, net pay, work hours (including overnight), work days, break time, payday, pay-cycle start day and the 5+ employees flag. Handles OCR confusions (`O/o→0`, `I/l/|→1`), comma spacing (`10, 320`), missing `원`, tabs/newlines, 2027 contract wording, distinguishing `2027년 최저시급 10,700원` guidance from the actual wage, `정산 기간: 매월 25일~...` and one-line `근무요일: 월~금 09:00~15:00`.
- **Review before saving**: OCR text is cleaned and handed straight to `DocumentParser`; nothing is saved until you edit the **opaque preview & confirmation dialog** and press `[반영]`. If no field is found, the read text fills the paste editor. Values not present in the document are never guessed; if only a monthly wage is given, hourly wage is derived as `monthly ÷ 209 hours` and the fact is shown. A warning notes that a payslip meal allowance may be a monthly total.
- **Not verified on a device**: Tesseract Korean accuracy, speed, memory and native-crash behaviour on real hardware and a live Gemini API call were not run in this build environment (no KVM); JVM tests cover bundled-file hashes, preprocessing, request/response parsing, key non-exposure and source wiring only.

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

- **Weekly holiday allowance** (per workplace, per Mon–Sun week, regardless of company size): ≥ 15 h in the week and no absence → `min(week hours, 40 h) ÷ 40 × 8 h × hourly wage` (rounded to the won).
  Examples: 14 h 54 m → 0; 15 h → 30,960; 20 h → 41,280; 24 h → 49,536; 22.5 h → 46,440; 45 h → capped at 40 h, 82,560. Multiple workplaces are judged **separately**.
- **Complete week rule**: even when a pay cycle (e.g. start day 25) splits a week, weekly allowance and weekly-40 h overtime are judged over the **whole Mon–Sun week**, and counted **once in the pay cycle (calendar month) containing that Sunday**. Days outside the period only affect that test, not base pay (same rule stated by 시급노트).
- **Premiums (5+ employees only)**: overtime (over 8 h/day or 40 h/week) ×0.5, night (22:00–06:00) ×0.5, holiday work ×0.5 up to 8 h (1.5×) and ×1.0 beyond (2×). Under 5 employees: base pay only. Holiday/night/over-8 h premiums stack; holiday hours are excluded from weekly 40 h overtime.
- **Deductions**: none / 3.3% / four major insurances (2026 employee rates). Each item truncated to the won then to 10 won. Meal allowance is treated as tax-free.
- **Pay-cycle start day 1–28**: 1 = 1st–end of month; 25 = 25th–24th of the next month. A cycle spanning 2026-12-25–2027-01-24 shows both 2026 (10,320) and 2027 (10,700) minimum-wage notices.

## Download & install

- Releases: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.3.0.apk` and `PayCal-0.3.0.apk.sha256`
- Release notes: [docs/releases/v0.3.0.md](docs/releases/v0.3.0.md)
- Verify SHA-256 before installing. Signature: APK Signature Scheme v3 only (minSdk 28).
- In-app: `[근무지 · 설정] → 앱 업데이트` checks GitHub `WaraGe/PayCal` and verifies SHA-256 before opening the installer.

## Permissions & privacy

- Only **2 permissions**: `INTERNET` (update check) and `REQUEST_INSTALL_PACKAGES` (system install screen for updates).
- No storage, location, contacts or camera permissions. Photos come from the system picker (`ACTION_OPEN_DOCUMENT`) or an app-private capture file (`ScanProvider`, `cache/scans/capture.jpg`); nothing is sent out (except the opt-in Gemini API mode below).
- All records and settings live on the device (`SharedPreferences`). Backup JSON moves only through files/text you export yourself.
- **Photo OCR and the optional Gemini API key**: on-device OCR is offline and never sends photos out. Only when you save your own Gemini API key and press `[Gemini API로 읽기]` (after a confirmation dialog) is the photo sent to the Google Gemini API, using your own key's quota and billing. The key is stored only in app-private `SharedPreferences` (`paycal_secret`), is never included in backup JSON, app info, updates, logs or sharing, and no key is hard-coded in the app, repo or APK.

## Build & test

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

```bash
./build.sh                 # → paycal-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (2,313 checks)
```

Signing (v3 only):

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.3.0.apk paycal-unsigned.apk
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
  MainActivity.java         4-tab Liquid Glass UI (calendar · pay/stats · scan · settings)
  PayRules.java            2026·2027 minimum wage, insurance/3.3% rates, constants (pure Java)
  Holiday.java             2026·2027 Korean public holiday table (pure Java)
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   models
  PayCycle.java            pay-cycle start day 1–28, Mon–Sun week ranges
  PayCalculator.java       weekly allowance · premiums · deductions · weekly table (pure Java, complete-week rule)
  PaydayCountdown.java / MonthComparison.java   payday D-day and month-over-month badge (pure Java)
  GoalProgress.java        monthly goal progress bar (pure Java, v0.0.3)
  BreakRule.java           Labor Standards Act Art. 54 break-time helper (pure Java, v0.0.3)
  BackupValidator.java     JSON backup restore pre-check (detailed reasons · warnings) (pure Java, v0.0.4)
  PayStats.java            per-filter stats summary (average wage · weekly share · vs. minimum wage) (pure Java, v0.0.4)
  WeeklyAudit.java         weekly allowance breakdown & leak check (shortfall · opportunity · lost allowance) (pure Java, v0.0.5)
  RecentMonths.java       6-month comparison and annual totals summary (average, best month, year-to-date) (pure Java, v0.0.7)
  ShiftSearch.java        quick search of pay-period shifts by workplace name, memo and date (NFC, AND, estimated gross badge) (pure Java, v0.0.8/v0.0.9)
  AppFacts.java            version · permission · saved-record summary for the app info card (pure Java, v0.1.0)
  RestoreDelta.java        JSON backup restore summary — count and content-fingerprint differences vs before · last JSON backup (pure Java, v0.2.1/v0.2.2)
  ShiftPlanner.java        copy same weekday last week, copy a day to another date, weekday repeat fill (pure Java)
  ScanIntake.java          clipboard document detection and summary (pure Java)
  CalendarGrid.java        monthly grid (holidays, today, shift chips)
  Json.java / PayStore.java            JSON backup/restore, storage, CSV payslip
  DocumentParser.java      Korean payslip/contract text parser (pure Java)
  OcrSpec.java             OCR spec, bundled-file hashes, scaling and text cleanup (pure Java, v0.1.1)
  LocalOcr.java            on-device Tesseract OCR wrapper (assets/tessdata copy, TessBaseAPI)
  OcrPrefs.java            app-private store for the user's own Gemini API key (paycal_secret)
  GeminiOcr.java           optional Gemini API OCR request/response and key redaction (pure Java, v0.1.1)
  DateTimeInput.java       date/time picker value rules (weekday label, ISO, HH:MM, defaults, invalid input) (pure Java, v0.1.2)
  PhotoOrientation.java    photo EXIF orientation (1–8) rotation / mirror / axis-swap rules (pure Java, v0.1.3)
  SafePrefs.java           type-safe SharedPreferences getAll() reader (pure Java, v0.1.4)
  ScanProvider.java        app-private content provider for camera capture
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   shared Liquid Glass frame
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   in-app updater (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java  5 selectable launcher icons
res/                       values(-night) colors/styles, vector icons, 5 mipmap icon sets
assets/tessdata/           번들 OCR 언어 데이터 kor·eng (tessdata_fast, Apache-2.0)
libs/tesseract4android/   Tesseract4Android 4.9.0 classes.jar + arm64-v8a·armeabi-v7a JNI .so
tests/                     PayCalTest.java + run-tests.sh (2,313 checks)
tools/make_icons.py        generates the 5 icon variants (PIL)
docs/SOURCES.md            official sources, holiday tables, benchmark notes
docs/OCR_DECISION.md       OCR decision: why v0.1.1 adopts on-device Tesseract, file hashes, optional Gemini API key mode
docs/releases/v0.2.2.md    v0.2.2 release notes (remaining TOCTOU · HTML5 numeric refs · ASCII case folding · SHA-256 backup fingerprint)
docs/releases/v0.2.1.md    v0.2.1 release notes (code-point tag budget · MAX_AT_MS · C1 · O_NOFOLLOW · restore summary)
docs/releases/v0.1.4.md    v0.1.4 release notes (HTML5 empty comments · SafePrefs · 6-week cell budget · shift duplicate)
docs/releases/v0.1.3.md    v0.1.3 release notes (one-screen calendar · 4 tabs, EXIF rotation · OCR robustness)
docs/releases/v0.1.2.md    v0.1.2 release notes (button calendar · time spinner pickers, [수정] button everywhere)
docs/releases/v0.1.1.md    v0.1.1 release notes (on-device Korean OCR, own Gemini API key OCR)
docs/releases/v0.0.7.md    v0.0.7 release notes (v0.0.6 → v0.0.6.md, v0.0.5 → v0.0.5.md, v0.0.4 → v0.0.4.md, v0.0.3 → v0.0.3.md, v0.0.2 → v0.0.2.md)
docs/releases/v0.0.5.md    v0.0.5 release notes (v0.0.4 → v0.0.4.md, v0.0.3 → v0.0.3.md, v0.0.2 → v0.0.2.md)
CHANGELOG.md               v0.2.1 change log
```

## Not verified at v0.0.7

- The v0.0.7 six-month comparison/annual mini card, workplace status badges, KMP/ring HTML scanner, linear duplicate-id decode and behaviour changes were verified by JVM pure-Java tests and source checks only, not on a real device screen.


- The v0.0.6 one-tap template chips in the date detail card, the restore summary card, the weekly-allowance total badge and SAF save recovery across recreation/process death were verified by JVM tests, a local HTTP test server and source checks only, not on a real device screen.


- The v0.0.5 allowance leak callout and weekly chip reasons, the long-press copy dialog, the one-dialog-at-a-time / recreation restore behaviour and the 800 KB HTML fallback were verified by JVM tests, a local HTTP test server and source checks only, not on a real device screen.
- The v0.0.4 backup pre-check dialogs (paste and file), stats summary, corrupt-APK deletion and 200-HTML update fallback were verified by JVM tests, a local HTTP test server and source checks only, not on a real device screen.
- On-device UI rendering and touch behaviour (OPPO Pad Mini OPD2515, emulator) were not verified in this build environment (no KVM). Only the 1,496-check JVM test suite, build and signing were verified.
- The 360 dp compact calendar rules were checked numerically (45.7 dp cell, 36.7 dp chip text budget) and in source, but actual font rendering and touch targets need real-device confirmation. Long holiday names ellipsize in the cell; the full name appears in the day dialog.
- Clipboard auto-detection, the text share intent (`ACTION_SEND`) and device text-extraction app combinations were not runtime-verified on a device.
- The v0.0.3 goal progress bar, break helper live updates, share sheet (`ACTION_SEND`) and state preservation across recreation during the file picker were verified only by JVM logic and source checks, not on a real device screen.
- In-app photo OCR is intentionally not included (use the device's built-in text extraction and copy/share).
- Holidays after 2027 and future minimum wages are not yet gazetted and are not included (wage guidance falls back to the 2027 figure).

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
