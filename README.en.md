<div align="center">

# PayCal

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal icon">

Record shifts on a calendar to estimate wages, allowances, deductions and take-home pay for each workplace in South Korea.

Current version: **v1.0.0** (`versionCode 72`)

**v1.0.0 final stabilization**: the final major release — no new features, just one last careful audit of the whole code, UI and logic plus documentation cleanup. The audit found and fixed two real bugs — money fields accepted signed zero (`+0`) as a valid 0 won (now rejected as invalid with an inline error and blocked save, the same rule as number fields), and `PayCalculator` added the monthly base salary straight without clamping it to the stored limit (`MAX_BASE_SALARY`, 1 billion won), so extreme values overflowed the long sum and dropped gross/net pay to 0 won. Pay, overtime (1.5×), night, holiday, leave allowance and severance calculators, workplace archive/restore, the home widget 5-second undo race, backup/restore, the 10-record update history, filter chips (including `TLS`), undo, diagnostics, storage cleanup (`UpdateStorage`), waiting-APK blocking/deletion and caches were re-checked for boundaries, NULLs and races. Pure white/black solid backgrounds, crisp crystal glass, 8·16·24dp spacing, 48dp touch targets, the round `ⓘ` icon, direct date/time/number editing and error blocking stay the same. No new permissions (still 2), the same v3-only signature, and all six READMEs with the release notes are now v1.0.0.

**New in v0.6.11**: The waiting APK's info is now **one short line** that no longer wraps at 360dp / 1.15× fonts — the card shows `APK: v0.6.11 · code 71 · SDK 28` (`pendingMetaInfoLine`, 470dp → 279dp of the 296dp card budget) and the size stays on the release `APK size` line, the `[Delete file]` confirmation and the download detail. **Storage cleanup** (`UpdateStorage`) — the downloaded update file and leftover `.idsig`/`.part` files in `cache/updates` are shown as one decimal `KB`/`MB` line (`Storage cleanup · downloaded update file 10.00 MB · old .idsig/.part 2 files 3.15 KB`) with a one-tap **[Clean old files]** button that appears only when leftovers exist (the waiting APK's companions, `.part` files younger than 6 hours and real directories stay; a symlink is unlinked alone, NOFOLLOW). A blocked waiting APK now offers a **[Delete file]** shortcut in the update popup that closes the popup and opens the same confirmation as the card (name · decimal size · SHA-256 prefix). The **[Records summary]** shortcuts now pick the more recent failure side first when one slot is left and alternate check → download → check with two or more (`summaryFilterShortcuts`), and the failure-class line lists only classes with at least one record (`summaryCategoryLine`, zero counts hidden — the [Share diagnostics] line keeps its zero counts). The download history card also shows the per-outcome counts line (`countsLine` — `success 1 · canceled 1 · failed 1 · HTTP 5xx ×1`). Audit fix — the `install permission needed / [Open settings]` callout no longer appears before the blocked state of an APK that cannot be installed. No new permissions (still 2), pure `#FFFFFF`/`#000000` backgrounds, the same crystal-glass tab bar and the same v3-only signature.

**New in v0.6.10**: The waiting APK's manifest metadata (`minSdk`, `versionCode`) now decides installability before the installer opens — when the APK's `minSdk` is higher than this device's API or its `versionCode` equals the installed app, the card shows an advance notice (`pendingCompatNotice`); when anything blocks the install (signer mismatch, older version, package mismatch, `minsdk`, `same`) the card points to `[Delete file]` and turns the main button into a dimmed, disabled **`[Can't install]`** (`pendingInstallBlock`, `pendingInstallBlockNotice`, `pendingDeleteHint`). `launchPendingInstall` applies the same decision to block `minsdk` and `same`. Tapping a selected failure-class chip **again clears it back to All** (`toggleSelection`), and focus and scroll move to the `[All]` or the class chip (`focusChip`). The `[Records summary]` shortcuts get the TalkBack description `Apply filter: …` and expand the block's 5-row fold too. Audit fixes — `filterShortcutLabel` no longer names non-class filters, templates no longer add shifts to an archived workplace (`ShiftPlanner`, `ensureActiveWorkplaceOpen`), and `currentVersionCode` is cached instead of querying `PackageManager` on every card render. Version follows the PadFont v1.3.10+ rule as `v0.6.10`.

**New in v0.6.9**: TLS (secure connection) failures now have their own failure-class chip **`TLS`** (`FILTER_TLS`) — the 6th class for check history and the 7th for download history — and are counted separately from "other failures" in chips, `[Records summary]` and `[Diagnostics share]`. The remaining "other failures" (unexpected response format, blocked, 4xx other than 403, unclassified) get a dedicated next step (`NEXT_OTHER`), `nextAction` returns the same sentence for failures without a reason, and `categoryNextAction` is applied first when a failure-class filter is selected. The `[Undo]` confirmation shown right after clearing records survives screen recreation (theme change `recreate()`, system recreation) via `undoDialogKind` · `canUndo` · `undoable*HistoryCount`, and `dialogDismissHook` clears it on any dismissal. Check-history row labels classify from the stored 400-char detail first (`classifySource`), and download aggregates (`validCount` · `failureCount` · `recordsSummary` · `countsLine` · `statsLine` · `newestFailure` · `collapsible` · `visibleRecords`) skip unknown result codes on the same 10-record window, with a new per-outcome `countsLine`.

**New in v0.6.8**: The check-history filter (`update_history_filter`) and download-history filter (`download_history_filter`) are saved in ui prefs, so the selected chip survives reopening the app; on start, damaged, unknown or padded values are cleaned up or migrated once (`migrateStoredFilter`). `[기록 비우기]` resets the filter to `전체`. Failure classification now inspects the 400-character stored detail (`classifyText`) instead of the 120-character card label, and records classify from their stored detail first (`classifySource`), so an `HTTP 503`, `timed out` or TLS cue past 120 characters still gets its chip, dedicated next action and detail title. TLS failures get their own `보안 연결 실패` class (`KIND_TLS`) and `NEXT_TLS` next action, titled `확인 실패 상세 · 보안 연결 실패` / `다운로드 실패 상세 · 보안 연결 실패`, and HTTP 5xx failures are titled with the `HTTP 5xx` class name. Check history with 6 or more filtered entries now folds to the newest 5 with `[자세히 보기]`/`[접기]` up to 10 (`open.update_history`).

**Also in v0.6.8**: Audit fixes — the `open.update_dl_history` expanded pref left behind after clearing download history is now removed, and an `effectiveFilter` fallback plus `[기록 요약]` shortcut selections are saved to prefs too.

**New in v0.6.7**: Download failure rows now show `HTTP 5xx` instead of the raw status code, and `[다시 받기]` appears only on the newest failed record (older failures stay read-only with `[복사]`·`[닫기]`; canceled records keep it). Every check failure class (HTTP 403 · HTTP 5xx · timeout · offline · other) now gets its own next-action guidance (`categoryNextAction`), and `[기록 요약]` shows the selected filter state (`필터 선택: HTTP 5xx 1`) plus up to two category shortcut buttons (`확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1`) that jump straight to the card filter. Download history with 6 or more entries folds to the newest 5 with `[자세히 보기]`/`[접기]` (`open.update_dl_history`). The pre-install compatibility check reuses the single archive read (`InstallArchiveCache`) and explains package mismatch · downgrade · signer mismatch before the system installer opens (`InstallCheck`).

**Also in v0.6.7**: Audit fixes — the share header now reports the effective filter (`effectiveFilter`), unknown result codes no longer count toward stats/fold/newest-failure window, and dialogs with 6+ stacked buttons grow by `boxCapPx` so the bottom buttons are not clipped on short landscape screens.

**New in v0.6.6**: HTTP 5xx failures now get their own label (`실패 · HTTP 5xx`) and their own next action (`NEXT_HTTP_5XX`). Check records gain failure-class filter chips (**HTTP 403 · HTTP 5xx · timeout · offline · other**, with count badges) and `effectiveFilter`. The **[진단 공유]** header and **[기록 요약]** add a line of check failure-class counts. Clearing a history can be undone once with **[되돌리기]**. The download remaining time is estimated from the last 4 seconds (`EtaWindow`) and reflects stalls; the waiting APK's manifest metadata is cached by path · size · modified time (`PendingMetaCache`) and shares one archive read with the signer cache. The **[기록 요약]** dialog caps its body height and scrolls even with five or more stacked buttons and large fonts.

**Also in v0.6.6**: Audit fixes — `visibleCategoryFilters` no longer forces a zero-count selected class into the chip list (no orphan chips), the 10-record window (`MAX_RECORDS`) now bounds `summaryLine`, `filter`, `failureCount`, `newestFailure` and `filterStateLine`, and the dialog height budget (`FormDialogBox`) now counts the scroll area's own top and bottom margins.

**New in v0.6.5**: The download and check history limits grow from **3 to 10 records**, and the success-rate trend now uses the latest 10 (`성공률 추세 · 이전 9건 100% → 최신 1건 0% (하락)`). The **[기록 요약]** shortcuts and the card's **[확인 기록 지우기]·[다운로드 기록 지우기]** now ask first with a count confirmation dialog (`업데이트 확인 기록 10건을 지울까요?`). The **[진단 공유]** header adds a second line with download failure-class counts (HTTP 403 · HTTP 5xx · timeout · checksum · low storage · other) and the success-rate trend. Download records gain **HTTP 5xx** and **other** filter chips so every failure falls in exactly one chip (zero-count classes are hidden), and `effectiveFilter` keeps the success chip (even with 0 records) and a restored filter while there are no records, returning only a vanished failure class to 전체.

**Also in v0.6.5**: Audit fixes — clearing the check history while a check was in flight could bring the cleared records back (`CHECK_HISTORY_LOCK`); and a 10-record check history whose stored JSON exceeded the old 4,096-char cap would have been dropped entirely (`MAX_RAW_CHARS` 4096 → 16384, oldest dropped when over).

**New in v0.6.4**: The download history gains **failure-class filter chips** — **HTTP 403 · timeout · checksum · low storage** with count badges, shown in two rows only when a failure exists, so you can filter to just that class. The **[기록 요약]** dialog now shows the **success-rate trend** within the current record limit (last 3): `성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`, plus **[확인 기록 지우기] · [다운로드 기록 지우기]** shortcuts. The waiting APK's signing-key fingerprint and match state are cached by path · size · mtime so card redraws skip repeated PackageManager archive queries (cleared on a new pending APK or [파일 지우기]). No new permissions (still 2) · pure `#FFFFFF`/`#000000` backgrounds · crystal-glass tab bar unchanged.

**Also in v0.6.4**: Audit fixes — in the leave editor, workplace chips could select the wrong or archived workplace and highlight another chip when an archived workplace came first; the day dialog's new leave/off record could pick an archived active workplace; and the clock-in strip fell back to an archived workplace when the recorded workplace id was missing. Opening the install screen now also checks the pending APK with NOFOLLOW (regular file). Night · overtime · weekly-allowance · severance boundary calculations and monthly estimate comparisons were re-audited.

**New in v0.6.3**: A damaged `.sha256` checksum asset now names its cause (65-char hex, hash inside a file name, two different hashes, empty file, format error) under its own **`체크섬 파일 손상 · 원인: …`** label. When both the check history and the download history hold 3 or more records, the card folds them into one line — **`확인 N건(성공률 P%) · 다운로드 N건(성공률 P%)`** — with **[기록 펼치기]**. The download history gains **All / Success / Failure filter chips** with counts, a **[기록 요약]** dialog gathers check/download success rates, average ms and the latest failure class with **[복사]·[공유]**, **[파일 지우기]** now asks for confirmation (file name, decimal size, SHA-256 prefix), and a success detail shows the **waiting APK signing key** summary. Pending APK SHA-256 checks are cached (no re-hash on every render, stronger NOFOLLOW guards). No new permissions (still 2) · pure `#FFFFFF`/`#000000` backgrounds unchanged.

**Also in v0.6.3**: Cross patches — SmoothOS v0.5.7 · PadFont v1.3.15 · PadGuard v0.3.9 (damaged checksum asset label, 3-record compression line, pending APK SHA-256 cache). Audit fixes — an archived workplace's payday no longer appears as the next D-day, clearing the download history now resets its filter, and symlink guards cover pending-file metadata and signer reads.

**New in v0.6.2**: The pending update block gains a **[파일 지우기]** (delete file) button to clean up the waiting APK right there and clear the SHA-256 collapsible and install summary state with it. While an update downloads, the progress row adds an average-speed **`남은 시간 약 N초`** (about N seconds left) estimate (monotonic clock, only when the total size is known, omitted while retrying). A chunked response without Content-Length shows the received size in decimal `KB`/`MB` instead of `0%`, and TalkBack reads progress only when the 10% / 1 MB bucket changes. A mismatch between the API digest and the `.sha256` checksum file now uses its own **`API 다이제스트 … · 체크섬 …`** label and `API 다이제스트 불일치` title/next step, separate from the file SHA-256 mismatch (`SHA 기대 … · 실제 …`). No new permissions (still 2) · pure `#FFFFFF`/`#000000` backgrounds · clear crystal-glass tab bar unchanged.

**Also in v0.6.2**: Cross patches — chunked decimal KB/MB progress, TalkBack announcement buckets, the digest-disagree label, `wholeElapsed` strict JSON integer check and the empty-time line guard from SmoothOS v0.5.6 · PadCTS v1.3.17 · PadGuard v0.3.8. Audit fixes — a single card render hashed the 10 MB pending APK up to three times (now one read via `verifiedPendingSha`), an empty time produced a time-less history line, chunked progress showed `0.0 MB` for small transfers, and TalkBack had no download progress announcements.

**New in v0.6.1**: A **success rate · average duration** line (`최근 3건 중 성공 1건 (33%) · 평균 447 ms`) now sits under the recent download history, and the same statistic is included as the `다운로드 통계:` line in the `[진단 복사]` / `[진단 공유]` report. The failure detail dialog and download history rows gain **[복사]** (long-pressing a row copies the same body), and SHA-256 mismatch failures show a masked **`SHA 기대 01234567… · 실제 fedcba98…`** prefix summary. When a pending APK is waiting, tapping a success row shows its **name · size · SHA-256 summary** and offers **[파일 지우기]**. The Settings tab gains **[도움말 모두 접기]** to collapse all 25 open `help.*` help panels at once and clean orphan keys. No new permissions (still 2) · pure `#FFFFFF`/`#000000` backgrounds · clear crystal-glass tab bar unchanged.

**Also in v0.6.1**: Cross patches — the download stats line, failure-detail copy and SHA prefix summary from PadCTS v1.3.16 · SmoothOS v0.5.5, plus `CANCEL_LOCK` / `DOWNLOAD_HISTORY_LOCK` / a single `finishedAt` timestamp. Audit fixes — a cancel request wiped by the flag reset right after a download starts, a concurrent record append resurrecting cleared download history, and a SHA-256 mismatch losing its expected/actual digests.

**New in v0.6.0**: The open state of a section's `ⓘ` help is remembered across screen recreation and tab changes (with a `help.*` allow-list cleanup). Tapping a **failed or canceled row in the recent download history** opens a dialog with the time, result, file, the full cleaned reason (up to 200 characters) and a per-class next step, plus a **[Download again]** shortcut. While an update downloads, a **solid horizontal progress bar** appears under the progress row (determinate 0–100%, indeterminate while the total is unknown, hidden on cancel, completion or failure). A late [Cancel download] no longer opens the install screen by itself, and a stale worker's `finally` can no longer clear a newer download's cancel state. Still zero new permissions (2 total), pure `#FFFFFF`/`#000000` backgrounds and the clear crystal-glass bottom bar.

**Also in v0.6.0**: Cross patches — download-history detail dialog, horizontal progress bar and late-cancel handling from SmoothOS v0.5.4 · PadCTS v1.3.14 · PadFont v1.3.12. Audit fixes — a late cancel during result delivery no longer opens the install screen (`CANCEL_TOO_LATE`), a stale worker `finally` can no longer clear the cancel flags (`downloadWorker == Thread.currentThread()`), and damaged download history and cancel reasons are handled cleanly.

**New in v0.5.9**: The bare `?` help toggle beside section titles is now a **clean outlined circular `ⓘ` info icon** (24dp, 48dp touch, turning into a close `×` with an emphasis colour while open). An accordion header row toggles when you tap **anywhere — the title, empty space, or the chevron and the area below it**; the chevron image is never clickable, focusable or read by TalkBack. Update download **progress and retry number now live in an immutable `UpdateCenter` snapshot**, so they carry over a screen recreation, and the last **three download outcomes** (success · cancel · failure — time, file, reason) are stored as `다운로드 기록 (최근 3건)` on the UPDATE card and in diagnostics, with `[다운로드 기록 지우기]`. A masked `Authorization: Bearer ghp_…` header no longer double-masks to `Bearer ******` — it normalises to `Bearer ***`. Zero new permissions (two kept), solid `#FFFFFF`/`#000000` canvas and the crystal glass tab bar stay the same.

**Also in v0.5.9**: Cross patches — `ⓘ` icon, whole accordion header tap, progress snapshot, download history and `Bearer ***` normalisation from SmoothOS v0.5.3 · PadCTS v1.3.14 · PadFont v1.3.11. Audit fixes — progress callbacks keep reaching the adopted screen (`onDownloadProgress`), and `DownloadHistory` safely rejects damaged or wrong-typed records and token-masks reasons and file names.

**New in v0.5.8**: When the check history has **two or more failures**, each failure row shows a per-class **Next step** caption (`Next step: …` — offline, HTTP 403 and timeout keep their existing guidance; other failures say `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`), and the failure detail dialog gives a next step for every failure. After **[Cancel download]**, progress pauses and the card keeps **취소하는 중…** until the result arrives; the cancel elapsed time (ms) appears in the result notice and diagnostics (`다운로드 취소: 124ms`). If cancel arrives after the download and verification already finished, the install screen is not opened automatically and the verified APK stays. Token masking now covers `AUTH_HEADER` values from 1 character (`X-Api-Key: ab` → `***`), and an empty-history render keeps the remembered filter. Progress throttling now uses a monotonic clock; zero new permissions (two kept), solid `#FFFFFF`/`#000000` canvas and the crystal glass tab bar stay the same.

**Also in v0.5.8**: Cross patches — `AUTH_HEADER` masking from 1 character, keeping the remembered filter on an empty history, and `storeVerifiedApk`/`.part` cleanup parity with PadFont v1.3.10 · PadCTS v1.3.13 · SmoothOS v0.5.2. Audit fixes — a late cancel no longer opens the install screen, and the in-cancel TalkBack description, progress freeze, recreation restore and `[Clear history]` prefs guard were tightened.

**New in v0.5.7**: While a download retry waits, the progress line shows **Retry 1/2 — connection dropped, downloading again…**, and the **[Cancel download]** button interrupts the worker thread to wake the 800 ms pause at once and remove only its `.part` file (an earlier verified APK stays). The home-screen widget redraws itself when the 5-second undo window ends, turning the "tap to undo" hint back into the status guidance, and the status line now has a 48dp touch target (no new permissions). **[Share diagnostics]** sends the subject `PayCal v0.5.7 진단` and a header line (selected filter · recent success rate), and when no app can share it says `공유 앱이 없어 복사했습니다`. Failure reasons in the history and diagnostics are token-masked (`maskTokens` — GitHub tokens, Authorization/Bearer, URL credentials and secret query parameters only → `***`, idempotent), and a timeout shows **시간 초과 (16초 예산)**. Progress sizes now use decimal `MB` too. The count badge, success rate, one-tap **[Retry]**, next-action guidance, full calendar, widget, one-tap record, deposit-none check, split deposits, weekly estimates, severance, OCR, backup, liquid-glass settings, crystal glass tab bar, spacing rules, two permissions, opaque dialogs, five icons and the solid `#FFFFFF`/`#000000` canvas are unchanged.

**Also in v0.5.7**: Cross patches — share template, token masking and 16-second budget label from SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9. Audit fixes — a short remaining budget ends as `download timeout` instead of the last error, progress sizes moved from 1024×1024 MB to decimal MB, and widget expiry no longer clears a valid undo while the clock moves backwards.

**New in v0.5.6**: Update APK downloads are sturdier — the APK streams into `cache/updates/PayCal-<version>.apk.part` with up to **3 tries** (800 ms → 1,600 ms pause after a failure), a **declared Content-Length over 64 MB is refused before reading**, **`short read` bodies are retried**, **a full volume (ENOSPC) stops at once**, and one download has a **3-minute overall time budget**. No `.part` remains after success or failure, and the file is renamed to the pending APK only after size, SHA-256 and APK structure all pass. The **[Copy diagnostics]** and **[Share diagnostics]** body now carries the **history summary** (`All 3 · OK 2 · Failed 1 · 2 of the last 3 succeeded (67%)`), and check elapsed time (ms) is measured with a monotonic clock. The **count badge**, **success rate** line, **[Retry]** button, next-action guidance, full calendar, home-screen widget, one-tap record, Undo, deposit-none check, split deposits, weekly estimates, severance, OCR, backup, liquid-glass opacity settings, crystal glass tab bar, five spacing rules, two permissions, opaque dialogs, five icons and the solid `#FFFFFF`/`#000000` canvas are unchanged.

**Also in v0.5.6**: Cross patches — `UpdateCheck.remainingMs`/`hopTimeout`/`expired` handle clock-subtraction overflow and the 1 ns boundary, `openFollowingRedirects` closes the socket on every non-return path, and `downloadAttempt` removes `.part` even after an unchecked `Error`. Audit fixes — history `ms`/`at` accept only JSON integers, check elapsed time uses the monotonic clock (`nanoTime`), a failed pending-APK prefs write is reported as a failure, and an ENOSPC message is shown for a full volume.

## Download & install

<div align="left">

- Releases: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-1.0.0.apk` and `PayCal-1.0.0.apk.sha256`
- Release notes: [docs/releases/v1.0.0.md](docs/releases/v1.0.0.md)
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
sh tests/run-tests.sh      # desktop JVM unit tests (3,607 checks)
```

</div>

Signing (v3 only):

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-1.0.0.apk paycal-unsigned.apk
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
