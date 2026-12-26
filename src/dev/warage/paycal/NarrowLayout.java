// SPDX-License-Identifier: GPL-3.0-only
// PayCal — narrow-window (multi-window / split-screen) layout rules (v1.1.8). Pure Java (no
// Android imports) so PadCtsTest can verify the 6-language label budget at 360–480 dp on the
// desktop JVM.
package dev.warage.paycal;

/**
 * Layout decisions for narrow windows (v1.1.8).
 *
 * <p>On the tablet in full screen (≥ 600 dp wide) the 5-up launcher icon row, the 3-up language
 * grid and the single-line STATUS checklist rows (label | state pill | refresh cue) have plenty
 * of room. In a multi-window or split-screen window the same screen can be only 360–480 dp wide
 * (card content 288–408 dp):
 *
 * <ul>
 *   <li>5 icon cells are ~54 dp wide at 360 dp (each cell: 2 dp row margin + 2 dp padding per
 *       side), narrower than the widest 12 sp icon label (Thai "ไทเทเนียม" ≈ 96 dp, Russian
 *       "Фиолетовый" ≈ 74 dp, Japanese "バイオレット" ≈ 72 dp) — the single-line label is cut.
 *       Below {@link #ICON_FIVE_MIN_DP} (620 dp: a 5-up cell at 600 dp is still 93.6 dp) the
 *       grid uses {@link #ICON_THREE_COLUMNS} columns
 *       (3 + 2 with a spacer so every cell keeps the same width) and the label may wrap to two
 *       lines.
 *   <li>the 3-up language grid gives each cell ~91 dp at 360 dp (75 dp after the 8 dp padding),
 *       and the selected cell also spends 16 dp + 6 dp on its check badge: "English"/"Русский"
 *       (15 sp ≈ 65 dp) no longer fit and were ellipsized to "Englis…". Below
 *       {@link #LANGUAGE_THREE_MIN_DP} the grid uses {@link #LANGUAGE_TWO_COLUMNS} columns.
 *   <li>a right-hand state pill such as Thai "กำลังเชื่อมต่อใหม่" (~192 dp incl. dot + padding)
 *       leaves the single-line label of a STATUS row only ~58 dp at 360 dp. Below the full-width
 *       tablet threshold ({@link #WIDE_MIN_DP}) the pill moves under the label instead and the
 *       label may wrap onto two lines.
 *   <li>the Liquid Glass dialog puts its two buttons side by side: at 360 dp the dialog is
 *       328 dp wide (272 dp inside the 28 dp padding) and each half-width button has ~92 dp of
 *       text — Russian "Открыть настройки" (154 dp) / Thai (150 dp) wrapped to two lines. Below
 *       600 dp the dialog buttons stack full width; the signature-mismatch dialog's long
 *       "Открыть настройки приложения" (Korean 134 dp, Russian 346 dp) always stacks.
 * </ul>
 */
public final class NarrowLayout {
  private NarrowLayout() {}

  /** Full-width tablet layout threshold, the same 600 dp used by {@code Views.wide()}. */
  public static final int WIDE_MIN_DP = 600;

  /** Narrow (multi-window) range checked by the tests: 360 dp … 480 dp. */
  public static final int NARROW_MIN_DP = 360;
  public static final int NARROW_MAX_DP = 480;

  /**
   * From this screen width up a 5-up icon row leaves each cell ≥ 96 dp of label width (Thai
   * "ไทเทเนียม" 96 dp). At the full-width 600 dp threshold the page uses its 28 dp side padding
   * (card content 508 dp), so a 5-up cell gives (508 − 20) / 5 − 4 = 93.6 dp — 2.4 dp short; the
   * exact fit is 612 dp. 620 dp keeps a small margin. Below that the icon card uses 3 columns.
   */
  public static final int ICON_FIVE_MIN_DP = 620;

  public static final int ICON_FIVE_COLUMNS = 5;
  public static final int ICON_THREE_COLUMNS = 3;

  /**
   * From this screen width up the 3-up language grid leaves ≥ 87 dp for a selected label
   * (check badge 16 + 6 dp, then "English"/"Русский" 15 sp ≈ 65 dp): 410 dp gives 92 − 22 = 70 dp.
   * A 360 dp window uses 2 columns (3 rows of 2).
   */
  public static final int LANGUAGE_THREE_MIN_DP = 410;

  public static final int LANGUAGE_THREE_COLUMNS = 3;
  public static final int LANGUAGE_TWO_COLUMNS = 2;

  /**
   * Below the full-width tablet threshold the STATUS state pill is placed under the label instead
   * of beside it: side by side, a ~192 dp pill leaves the label ~58 dp at 360 dp.
   */
  public static final int STACK_PILL_BELOW_DP = WIDE_MIN_DP;

  /** Horizontal padding of the page body for the given screen width (Views.page: 16 / 28 dp). */
  public static int pageSideDp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? 28 : 16;
  }

  /** Width of a card's inner content area (page side padding + card 20 dp padding on both sides, v1.2). */
  public static float cardContentWidthDp(int screenWidthDp) {
    return screenWidthDp - 2f * pageSideDp(screenWidthDp) - 2f * 20f;
  }

  /**
   * Label width beside the ON/OFF Switch in {@code Views.toggleRow} (v1.2): card content minus the
   * Switch (~52 dp) and its 12 dp left margin. The label may wrap up to 3 lines.
   */
  public static float toggleLabelWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) - 52f - 12f;
  }

  /** Width of one of the two 0 % / 100 % endpoint labels under the transparency slider. */
  public static float glassEndpointWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) / 2f;
  }

  /**
   * Text width of a full-width vertical choice cell (v1.2.2 — LANGUAGE/THEME Auto rows): card
   * content minus cell padding 16 dp, cell margins 6 dp and the selected check badge 16 + 6 dp.
   */
  public static float autoCellTextWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) - 16f - 6f - 22f;
  }

  /** Text width inside a full-width card button (button 20 dp side padding on both sides). */
  public static float cardButtonTextWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) - 40f;
  }

  /** Gap left between the footer text and the top of the floating dock at the end of the scroll. */
  public static int footerToDockGapDp() {
    return PAGE_BOTTOM_DP - (DOCK_HEIGHT_DP + DOCK_MARGIN_DP);
  }

  /** Mirrors of the layout metrics in {@code Views} (kept here so this pure-Java rule is testable). */
  public static final int PAGE_BOTTOM_DP = 136;
  public static final int DOCK_HEIGHT_DP = 64;
  public static final int DOCK_MARGIN_DP = 14;

  /** 5 icon columns on full-width screens, 3 columns in narrow windows. */
  public static int iconColumns(int screenWidthDp) {
    return screenWidthDp >= ICON_FIVE_MIN_DP ? ICON_FIVE_COLUMNS : ICON_THREE_COLUMNS;
  }

  /**
   * Label width inside one icon cell: the row gives every cell an equal weight, each cell has
   * 2 dp left/right margins (iconChoiceCell) and 2 dp left/right padding.
   */
  public static float iconCellContentWidthDp(int screenWidthDp, int columns) {
    if (columns <= 0) return 0f;
    float cell = (cardContentWidthDp(screenWidthDp) - 4f * columns) / columns;
    return cell - 4f;
  }

  /** Number of language cells per row: 3 on the full-width grid, 2 in a 360–409 dp window. */
  public static int languageColumns(int screenWidthDp) {
    return screenWidthDp >= LANGUAGE_THREE_MIN_DP
        ? LANGUAGE_THREE_COLUMNS
        : LANGUAGE_TWO_COLUMNS;
  }

  /**
   * Content width inside one language cell (langChoiceCell: 3 dp margins + 8 dp padding on both
   * sides). A selected cell loses another 22 dp for its 16 dp check badge and 6 dp gap.
   */
  public static float languageCellContentWidthDp(int screenWidthDp, int columns) {
    if (columns <= 0) return 0f;
    return (cardContentWidthDp(screenWidthDp) - 6f * columns) / columns - 16f;
  }

  /** Text width left for a label in a selected language cell (check badge 16 + 6 dp gap). */
  public static float languageSelectedTextWidthDp(int screenWidthDp, int columns) {
    return Math.max(0f, languageCellContentWidthDp(screenWidthDp, columns) - 22f);
  }

  /** True when a STATUS checklist row should put its state pill under the label (narrow window). */
  public static boolean stackCheckPill(int screenWidthDp) {
    return screenWidthDp < STACK_PILL_BELOW_DP;
  }

  /**
   * Label width in a stacked narrow STATUS row: card content − row padding 10 (6 + 4) − words
   * right margin 8 − refresh cue 24 (16 dp icon + 6 + 2 dp margins).
   */
  public static float stackedCheckWordsWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) - 10f - 8f - 24f;
  }

  /**
   * Width inside the Liquid Glass dialog (showGlassDialog): window = min(520, screen − 32),
   * content = window − 2 × 28 dp padding.
   */
  public static float dialogInnerWidthDp(int screenWidthDp) {
    float window = Math.min(520f, screenWidthDp - 32f);
    return Math.max(0f, window - 56f);
  }

  /** Text width left for one button in a horizontal k-up dialog button row (18 dp side padding). */
  public static float dialogButtonTextBudgetDp(int screenWidthDp, int columns) {
    if (columns <= 0) return 0f;
    float inner = dialogInnerWidthDp(screenWidthDp);
    float button = (inner - 8f * columns) / columns;
    return button - 36f;
  }

  /** True when a Liquid Glass dialog should stack its two buttons full width (narrow window). */
  public static boolean stackDialogButtons(int screenWidthDp) {
    return screenWidthDp < WIDE_MIN_DP;
  }

  // ---------------------------------------------------------------- v0.0.6 info boxes / chips

  /**
   * v0.0.6: text width left inside a callout box (the weekly-allowance leak box): card content −
   * box horizontal padding 14×2 − leading icon 20 − icon right margin 12. At 360 dp this is 228 dp,
   * enough to wrap the longest headline ("주휴 1주 · 30,960원 · 15시간 부족 1주(더 일하면 최대 +32,100원)") over lines.
   */
  public static float calloutTextWidthDp(int screenWidthDp) {
    return Math.max(0f, cardContentWidthDp(screenWidthDp) - 2f * 14f - 20f - 12f);
  }

  /**
   * v0.0.6: max width of a calendar weekly-summary chip's reason line: the chip sits in a horizontal
   * scroll row, but its text is capped (200 dp) and must never exceed the card content minus the
   * chip's 12×2 dp padding.
   */
  public static float calendarWeekChipTextWidthDp(int screenWidthDp) {
    return Math.max(0f, Math.min(200f, cardContentWidthDp(screenWidthDp) - 2f * 12f));
  }

  /** Inner width of the date-detail dialog (window min(520, screen−32) − 2×24 dp padding). */
  public static float dayDialogInnerWidthDp(int screenWidthDp) {
    float window = Math.min(520f, screenWidthDp - 32f);
    return Math.max(0f, window - 2f * 24f);
  }

  /** Text width for a template chip in the date-detail card (dialog inner width − chip padding 14×2). */
  public static float dayDialogChipTextWidthDp(int screenWidthDp) {
    return Math.max(0f, dayDialogInnerWidthDp(screenWidthDp) - 2f * 14f);
  }

  /**
   * Width of one cell in the floating Liquid Glass capsule (bottomNav): the capsule is
   * min(520, screen − 40) wide minus its 8 dp row padding, split into the 4 equal cells
   * (v0.1.3: 캘린더 · 급여·통계 · 스캔 · 설정).
   */
  public static float tabCellWidthDp(int screenWidthDp) {
    return (Math.min(520f, screenWidthDp - 40f) - 8f) / 4f;
  }

  /**
   * v0.0.7: 최근 6개월 비교 카드 한 줄에서 가운데 근무시간·실수령 글자 폭.
   * 카드 내용 − 월 라벨 44 − 좌우 여백 14 − 증감 라벨 자리 76.
   */
  public static float recentMonthLineWidthDp(int screenWidthDp) {
    return Math.max(0f, cardContentWidthDp(screenWidthDp) - 44f - 14f - 76f);
  }

  // ---------------------------------------------------------------- calendar grid (v0.0.2)
  // At 360 dp the calendar has 7 columns inside page side padding 16 × 2 and the tight card's
  // horizontal padding. The compact mode below 380 dp trims card padding to 4 dp, cell padding
  // to 1 dp, the day circle to 24 dp and the shift chip font to 8 sp so hour chips never clip.

  /** From this width down the calendar uses the compact cell metrics. */
  public static final int CALENDAR_COMPACT_MAX_DP = 379;

  public static boolean calendarCompact(int screenWidthDp) {
    return screenWidthDp <= CALENDAR_COMPACT_MAX_DP;
  }

  /** Horizontal padding inside the calendar tight card. */
  public static int calendarCardPadDp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return 12;
    return calendarCompact(screenWidthDp) ? 4 : 6;
  }

  /** Horizontal padding inside one date cell. */
  public static float calendarCellPadDp(int screenWidthDp) {
    return calendarCompact(screenWidthDp) ? 1f : 2f;
  }

  /** Width of the today circle behind the date number. */
  public static int calendarDayCircleDp(int screenWidthDp) {
    return calendarCompact(screenWidthDp) ? 24 : 26;
  }

  /** Maximum width of the single-line holiday label inside a cell (never wider than the cell content). */
  public static int calendarHolidayMaxWidthDp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return 80;
    int base = calendarCompact(screenWidthDp) ? 42 : 48;
    // v0.0.3: 380~412dp에서는 칸 내용폭(44~48dp)보다 48dp가 넓어 선언한 상한이 칸을 넘었다.
    return Math.min(base, (int) Math.floor(calendarCellContentWidthDp(screenWidthDp)));
  }

  /** Width of one of the 7 equal calendar columns. */
  public static float calendarCellWidthDp(int screenWidthDp) {
    float pageContent = screenWidthDp - 2f * pageSideDp(screenWidthDp);
    return (pageContent - 2f * calendarCardPadDp(screenWidthDp)) / 7f;
  }

  /** Width left for the date number circle / holiday label inside the cell padding. */
  public static float calendarCellContentWidthDp(int screenWidthDp) {
    return calendarCellWidthDp(screenWidthDp) - 2f * calendarCellPadDp(screenWidthDp);
  }

  /**
   * Width left for the text of a shift chip (e.g. "12.5h" / "결근") in the compact or regular
   * cell: cell content − chip padding (1+2 compact, 2+3 regular) − colour bar (2/3) − text gap.
   */
  public static float calendarChipTextWidthDp(int screenWidthDp) {
    boolean compact = calendarCompact(screenWidthDp) && screenWidthDp < WIDE_MIN_DP;
    float outer = compact ? 3f : 5f;
    float bar = compact ? 2f : 3f;
    float gap = compact ? 2f : 3f;
    return calendarCellContentWidthDp(screenWidthDp) - outer - bar - gap;
  }

  /** Font size (sp) for the shift chip and daily pay text inside a calendar cell. */
  public static float calendarChipTextSp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return 9.5f;
    return calendarCompact(screenWidthDp) ? 8f : 8.5f;
  }
}
