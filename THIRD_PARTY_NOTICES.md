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

## Korean public data and legal references

- Minimum wage notices (고용노동부고시 제2025-47호, 제2026-60호), 「관공서의 공휴일에 관한 규정」
  (대통령령 제36290호) and KASI/AOS 월력요항 dates are facts published by the Korean government; the
  compiled tables (`PayRules.java`, `Holiday.java`) are part of this GPL-3.0-only project. See
  `docs/SOURCES.md` for the exact sources and verification dates.
