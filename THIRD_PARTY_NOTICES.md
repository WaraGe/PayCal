# Third-party notices

PayCal is licensed under **GPL-3.0-only** (see `LICENSE`). It reuses and adapts work from the projects below.

## wolfdate25/ember (GPL-3.0-only)

- Source: <https://github.com/wolfdate25/ember>
- License: GNU General Public License v3.0 only
- What PayCal adapts (through the PadFont/PadCTS/NextStop twin apps' design system):
  - `src/dev/warage/paycal/Views.java`, `ThemePreference.java`, `ThemeMode.java`,
    `res/values*/colors.xml`, `res/values*/styles.xml`, `res/drawable/op_dialog_background.xml` and the
    `op_ic_*` icons layout — semantic `op_*` palette, rounded cards, status pills, callouts, choice cells,
    glass slider styling.
- Changes in PayCal: pure neutral solid backgrounds (`#F5F6F8` light / `#0E1014` dark, no ambient gradient
  or orb layer), Korean-only accessibility strings, the calendar/pay/settings screen composition, and
  calendar-specific accent colours (`cal_*`) used only inside calendar cells.

## PadFont / PadCTS / NextStop (same author, GPL-3.0-only)

- PayCal's Liquid Glass dock and surfaces (`GlassOpacity.java`, `LiquidGlassDrawable.java`, `GlassDock.java`,
  `GlassSliderTrack.java`, `NarrowLayout.java`, `SingleFlight.java`), in-app updater
  (`AppUpdater.java`, `UpdateCenter.java`, `UpdatePopup.java`, `UpdateProvider.java`) and launcher-icon
  switching pattern (`IconChoice.java`, `LauncherIcons.java`) are adapted from the author's PadCTS v1.2.2 /
  PadFont sources and NextStop v0.0.1, with the repository (`WaraGe/PayCal`), package (`dev.warage.paycal`),
  version and naming changed to PayCal.
- `ScanProvider.java` follows the same app-private content-provider pattern as `UpdateProvider.java`.

## Material Design icons (Apache-2.0)

- `res/drawable/op_ic_*.xml` vector paths follow Google Material Design icons
  (<https://fonts.google.com/icons>), licensed under Apache License 2.0. Tinted at runtime.

## Tesseract4Android 4.9.0 (Apache-2.0) — v0.1.1 on-device OCR

- Source: <https://github.com/adaptech-cz/Tesseract4Android> (JitPack `cz.adaptech.tesseract4android:tesseract4android:4.9.0`)
- License: Apache License 2.0
- Bundled in the repository: `libs/tesseract4android/classes.jar` (SHA-256 `5466930812c64924a3bbe02dcc7dbfa4c4ba19eed86dd2ae5ec2a666301ad1a1`) and the JNI libraries
  `libs/tesseract4android/{arm64-v8a,armeabi-v7a}/{libjpeg,libleptonica,libpngx,libtesseract}.so` (taken unchanged from the AAR,
  SHA-256 `bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a`).
- It bundles Tesseract 5.5.1 (Apache-2.0), Leptonica 1.85.0 (BSD-2-Clause), libjpeg v9f (BSD-style) and libpng 1.6.48 (libpng license).
- PayCal calls it from `LocalOcr.java` (TessBaseAPI, `kor+eng`, OEM_LSTM_ONLY) and ships the model files below.

## tessdata_fast models — kor, eng (Apache-2.0)

- Source: <https://github.com/tesseract-ocr/tessdata_fast> (`main`, downloaded 2026-12-26)
- License: Apache License 2.0
- Bundled: `assets/tessdata/kor.traineddata` (1,677,415 B, SHA-256 `6b85e11d9bbf07863b97b3523b1b112844c43e713df8b66418a081fd1060b3b2`),
  `assets/tessdata/eng.traineddata` (4,113,088 B, SHA-256 `7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2`).

## Google Gemini API (optional, user-supplied key) — v0.1.1

- PayCal can call `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent` with an API key the user
  enters themselves in the `OCR` settings card. No API key is included in this repository or in the APK. The call is made only
  after the user saves a key and confirms sending the photo; Google's Gemini API terms apply to that request.

## Korean public data and legal references

- Minimum wage notices (고용노동부고시 제2025-47호, 제2026-60호), 「관공서의 공휴일에 관한 규정」
  (대통령령 제36290호) and KASI/AOS 월력요항 dates are facts published by the Korean government; the
  compiled tables (`PayRules.java`, `Holiday.java`) are part of this GPL-3.0-only project. See
  `docs/SOURCES.md` for the exact sources and verification dates.
