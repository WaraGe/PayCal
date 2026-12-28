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

  /**
   * Horizontal padding of the page body — v0.4.2 single source of truth: the same
   * {@link UiTokens} tokens that Views.page and MainActivity.calendarPage use (16dp phone /
   * 24dp wide, both on the 8·16·24 scale).
   */
  public static int pageSideDp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? UiTokens.WIDE_PAGE_SIDE_DP : UiTokens.PAGE_SIDE_DP;
  }

  /** Width of a card's inner content area — page side padding + the UiTokens card padding (v0.4.2: 16dp). */
  public static float cardContentWidthDp(int screenWidthDp) {
    return screenWidthDp - 2f * pageSideDp(screenWidthDp) - 2f * UiTokens.CARD_PAD_H_DP;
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

  /** Text width inside a full-width card button (button 16dp side padding on both sides, v0.4.2). */
  public static float cardButtonTextWidthDp(int screenWidthDp) {
    return cardContentWidthDp(screenWidthDp) - 2f * DialogLayout.BUTTON_PAD_H_DP;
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
    return cardContentWidthDp(screenWidthDp) - 16f - 8f - 24f;
  }

  /**
   * v0.1.5: 모든 다이얼로그 창의 폭(dp) — 창 폭 = min(520, 화면 − 32). 세 다이얼로그(날짜 상세 24dp 패딩,
   * 확인·안내 28dp 패딩, 입력 폼 22dp 패딩)가 모두 이 규칙을 쓴다.
   */
  public static float dialogWindowWidthDp(int screenWidthDp) {
    return Math.max(0f, Math.min(520f, screenWidthDp - 32f));
  }

  /**
   * Width inside the Liquid Glass dialog (showGlassDialog): window = min(520, screen − 32),
   * content = window − 2 × {@link DialogLayout#PADDING_DP} (v0.4.2: 24dp — the one constant the
   * dialog actually uses, so the width budget can never drift from it again).
   */
  public static float dialogInnerWidthDp(int screenWidthDp) {
    return Math.max(0f, dialogWindowWidthDp(screenWidthDp) - 2f * DialogLayout.PADDING_DP);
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

  // ---------------------------------------------------------------- v0.2.9 action row width cap

  /**
   * v0.2.9: 넓은 화면에서 동작 버튼 줄(Views.actions)의 최대 폭(dp).
   * 가로 태블릿(800~960dp)의 카드 안에서 버튼 한 줄·두 버튼이 800dp+로 늘어나지 않게 420dp로 자르고
   * 카드 오른쪽에 붙여 정렬한다. 좁은 화면에서는 카드 내용 폭 전체를 그대로 쓴다.
   */
  public static final int ACTION_ROW_MAX_DP = 420;

  /** v0.2.9: 동작 버튼 줄의 폭(dp) — 폭 600dp 이상은 420dp, 그 밖은 카드 내용 폭. */
  public static float actionRowWidthDp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return ACTION_ROW_MAX_DP;
    return Math.max(0f, cardContentWidthDp(screenWidthDp));
  }

  // ---------------------------------------------------------------- v0.2.3 form dialog height cap

  /** v0.2.3: 폼·피커 다이얼로그 상자의 최대 높이 비율(%) — 화면 높이의 85%. */
  public static final int DIALOG_MAX_HEIGHT_PERCENT = 85;

  /**
   * v0.2.3: 폼 다이얼로그 상자(FormDialogBox)의 최대 높이(px) — 화면 높이의 85%.
   * 이 상한 안에서 제목·스크롤 영역(weight=1)·하단 버튼이 차례로 들어가므로, 근무지 추가처럼 항목이 많은
   * 폼에서도 하단 [취소]/[추가]/[수정 저장] 버튼이 항상 화면 안에 남는다.
   */
  public static int dialogMaxHeightPx(int screenHeightPx) {
    if (screenHeightPx <= 0) return 0;
    return (int) Math.round(screenHeightPx * (DIALOG_MAX_HEIGHT_PERCENT / 100.0));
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
    return Math.max(0f, dialogWindowWidthDp(screenWidthDp) - 2f * 24f);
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
    return (Math.min(520f, screenWidthDp - 2f * UiTokens.TAB_MARGIN_H_DP) - 8f) / 4f;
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

  /** v0.1.4: 태블릿(≥600dp)에서 달력 격자 카드의 최대 폭. MainActivity.buildCalendarGrid의 720dp 중앙 정렬과 같다. */
  public static final int CALENDAR_GRID_MAX_DP = 720;

  /** Width of one of the 7 equal calendar columns. */
  public static float calendarCellWidthDp(int screenWidthDp) {
    float pageContent = screenWidthDp - 2f * pageSideDp(screenWidthDp);
    // v0.1.4: 태블릿에서는 격자 카드가 720dp로 가운데 정렬되므로 그 폭을 넘기지 않는다.
    if (screenWidthDp >= WIDE_MIN_DP) pageContent = Math.min(CALENDAR_GRID_MAX_DP, pageContent);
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

  /** v0.2.9: 달력 칸의 날짜 숫자 글자 크기(sp) — 좁은 화면 14sp, 태블릿 15sp. */
  public static float calendarDayTextSp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? 15f : 14f;
  }

  /** v0.2.9: 달력 칸의 휴무·휴가 태그(휴무/추가휴무/연차/반차/유급/무급/특근) 글자 크기(sp). */
  public static float calendarLeaveTagTextSp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return 9.5f;
    return screenWidthDp < 380 ? 7.5f : 8f;
  }

  /** v0.2.9: 달력 칸의 공휴일 이름 글자 크기(sp). */
  public static float calendarHolidayTextSp(int screenWidthDp) {
    if (screenWidthDp >= WIDE_MIN_DP) return 10f;
    return screenWidthDp < 380 ? 8f : 8.5f;
  }

  /** v0.2.9: 달력 칸의 하루 예상 급여 글자 크기(sp) — 태블릿 10sp, 좁은 화면은 칩과 같은 크기. */
  public static float calendarPayTextSp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? 10f : calendarChipTextSp(screenWidthDp);
  }

  /**
   * v0.2.9: 글꼴 배율 상한(1.2×) 안에서 달력 날짜 숫자가 오늘 원(24/26dp) 안에 들어가는지.
   * 글자 높이를 글자 크기의 1.3배로 보고 원 지름과 비교한다(예: 360dp 14sp × 1.2 = 16.8sp → 21.8dp ≤ 24dp).
   */
  public static boolean calendarDayFits(int screenWidthDp, float systemFontScale) {
    float scale = FontScale.clamped(systemFontScale, FontScale.CONTROL_MAX);
    float sp = calendarDayTextSp(screenWidthDp) * scale;
    return sp * 1.3f <= calendarDayCircleDp(screenWidthDp) + 0.01f;
  }

  // ---------------------------------------------------------------- calendar one-screen vertical fit (v0.1.4)
  // 한 화면 달력(가중치 주 행)에서 6주 달(2026년 8월·2027년 10월 등)은 주 행 하나가 5주 달보다
  // 낮다. 360dp 좁은 화면·태블릿 가로에서 칸 내용(날짜 원 + 공휴일 + 근무 칩 + "+N" + 하루 급여)이
  // 칸 높이를 넘어 잘리지 않도록, 화면 높이와 주 수로 칸에 들어갈 줄 수를 계산한다.

  /**
   * v0.2.0: 달력 위 요약 줄의 최대 높이(dp). 12sp 글자가 좁은 화면에서 두 줄로 줄바꿈해도
   * 잘리지 않도록 두 줄(12sp × 1.15 × 2 ≈ 40dp)을 예산으로 잡는다. 한 줄로 들어가면 그대로 한 줄이다.
   */
  public static final int CALENDAR_SUMMARY_DP = 40;
  /** 달력 탭 고정 여백: 상태 표시줄·내비게이션 바 여유 48 + 초슬림 상단 바 48 + 요약 줄 40(최대 두 줄) + 페이지 위 2 + 아래 독 86. */
  public static final int CALENDAR_CHROME_DP = 48 + 48 + CALENDAR_SUMMARY_DP + 2 + (DOCK_HEIGHT_DP + DOCK_MARGIN_DP + 8);
  /** 달력 카드 위·아래 패딩 8+8. */
  public static final int CALENDAR_CARD_VPAD_DP = 16;
  /** 주 행 사이 구분선 1dp. */
  public static final int CALENDAR_ROW_DIVIDER_DP = 1;

  /** 요일 머리글 줄 높이 — 좁은 화면(11sp) 20dp, 태블릿(13sp) 24dp. */
  public static int calendarWeekdayHeaderDp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? 24 : 20;
  }

  /** v0.1.4: 달력에서 한 주(행)가 차지하는 높이(dp). 6주 달이면 5주 달보다 낮아진다. */
  public static float calendarRowHeightDp(int screenWidthDp, int screenHeightDp, int weekRows) {
    if (weekRows <= 0) return 0f;
    float h = (float) screenHeightDp - CALENDAR_CHROME_DP - CALENDAR_CARD_VPAD_DP
        - calendarWeekdayHeaderDp(screenWidthDp) - weekRows * CALENDAR_ROW_DIVIDER_DP;
    return Math.max(0f, h / weekRows);
  }

  /** v0.1.4: 달력 칸 하나에 넣을 내용 — 보여 줄 근무 칩 수, "+N" 더보기, 하루 예상 급여 줄. */
  public static final class CalendarCellFit {
    public final int maxChips;
    public final boolean showMore;
    public final boolean showPay;
    public final float rowHeightDp;
    /** v0.2.9: 그리기로 정한 줄들의 높이 합(dp) — rowHeightDp 안에 들어가야 한다. */
    public final float neededHeightDp;
    /** v0.2.9: 날짜 원 + 표시 줄들이 주 행 높이 안에 들어가는지. */
    public final boolean fits;
    /** v0.2.9: 공휴일 이름 줄을 보여 줄지(자리가 부족하면 휴무·휴가 태그를 남기고 이 줄을 접는다). */
    public final boolean showHoliday;
    /** v0.2.9: 휴무·휴가 태그 줄을 보여 줄지(공휴일 이름보다 사용자가 적은 기록을 우선한다). */
    public final boolean showLeaveTag;
    /** v0.2.9: 예산에 적용한 글꼴 배율([1.0, 1.2]). */
    public final float fontScale;
    /** v0.2.9: 이 칸에 쓸 날짜 원 지름(dp) — 짧은 화면(800×480·960×540 6주 달)에서는 단계적으로 작아진다. */
    public final int dayCircleDp;
    /** v0.2.9: 이 칸의 날짜 숫자 글자 크기(sp, 배율 전). */
    public final float dayTextSp;
    /** v0.2.9: 이 칸의 근무 칩 글자 크기(sp, 배율 전) — 짧은 화면에서는 7sp·6.5sp까지 작아진다. */
    public final float chipTextSp;
    /** v0.2.9: 칩을 더 작게 그릴지(T2·T3 단계: 색 막대 2dp·여백 1/2dp·작은 글자). */
    public final boolean compactChip;
    /** v0.2.9: 세로 예산 단계(0 보통 · 1 날짜 원 20dp · 2 날짜 원 18dp·칩 7sp · 3 날짜 원 14dp·칩 6.5sp). */
    public final int heightTier;

    CalendarCellFit(int maxChips, boolean showMore, boolean showPay, float rowHeightDp,
        float neededHeightDp, boolean fits, boolean showHoliday, boolean showLeaveTag, float fontScale,
        int dayCircleDp, float dayTextSp, float chipTextSp, boolean compactChip, int heightTier) {
      this.maxChips = maxChips;
      this.showMore = showMore;
      this.showPay = showPay;
      this.rowHeightDp = rowHeightDp;
      this.neededHeightDp = neededHeightDp;
      this.fits = fits;
      this.showHoliday = showHoliday;
      this.showLeaveTag = showLeaveTag;
      this.fontScale = fontScale;
      this.dayCircleDp = dayCircleDp;
      this.dayTextSp = dayTextSp;
      this.chipTextSp = chipTextSp;
      this.compactChip = compactChip;
      this.heightTier = heightTier;
    }
  }

  /**
   * v0.1.4: 달력 칸 하나의 세로 예산을 계산한다(글꼴 배율 1.0×·휴무/휴가 태그 없음 기준).
   *
   * <p>날짜 원({@link #calendarDayCircleDp}) + 위아래 여백 6dp, 공휴일 이름(있으면), 근무 칩 줄
   * (글자 크기 × 1.35 + 패딩 3dp), 하루 예상 급여 줄을 줄 단위로 세어 들어갈 만큼만 보여 준다.
   * 칩은 최소 1개, 최대 3개(좁은 화면 2개)이며, 칸에 들어간 칸 수보다 근무가 많을 때 "+N"을
   * 표시할 자리가 있으면 칩 수를 줄여 "+N"을 보존한다. 급여 줄은 칩 + 급여가 모두 들어갈 때만.
   */
  public static CalendarCellFit calendarCellFit(
      int screenWidthDp, int screenHeightDp, int weekRows, boolean hasHoliday, int shiftCount) {
    return calendarCellFit(screenWidthDp, screenHeightDp, weekRows, hasHoliday, false, shiftCount, 1f);
  }

  /**
   * v0.2.9: 글꼴 배율·휴무/휴가 태그 줄까지 넣어 달력 칸의 세로 예산을 계산한다.
   *
   * <p>시스템 글꼴 배율은 달력 글자 상한({@link FontScale#CONTROL_MAX} 1.2×)으로 자른 뒤
   * 칩·공휴일·태그·급여 줄 높이에 곱한다. 날짜 원 + 최소 칩 1줄이 들어가지 않으면 공휴일 이름을 먼저 접고,
   * 그래도 부족하면 휴무·휴가 태그를 접는다(사용자가 적은 태그를 우선). 실제 그릴 줄의 높이 합이
   * 주 행 높이를 넘지 않으면 {@link CalendarCellFit#fits}가 true다.
   */
  public static CalendarCellFit calendarCellFit(
      int screenWidthDp, int screenHeightDp, int weekRows, boolean hasHoliday, boolean hasLeaveTag,
      int shiftCount, float systemFontScale) {
    float row = calendarRowHeightDp(screenWidthDp, screenHeightDp, weekRows);
    float scale = FontScale.clamped(systemFontScale, FontScale.CONTROL_MAX);
    float baseChipSp = calendarChipTextSp(screenWidthDp);

    // v0.2.9: 세로 단계 — 날짜 원 + 칩 1줄이 들어가는 첫 단계를 고른다.
    // 800×480·960×540dp 가로 6주 달은 주 행이 35~45dp밖에 안 되어 보통 크기(원 24/26dp + 칩 16~19dp)로는
    // 칸 밖으로 넘쳤다. 자리가 모자라면 날짜 원과 칩 글자를 단계적으로 줄여 잘림 없이 들어가게 한다.
    int[] circles = {calendarDayCircleDp(screenWidthDp), 20, 18, 14};
    float[] daySps = {calendarDayTextSp(screenWidthDp), 12f, 11f, 8.5f};
    float[] chipCaps = {baseChipSp, baseChipSp, Math.min(baseChipSp, 7f), Math.min(baseChipSp, 6.5f)};
    float[] chipPads = {3f, 3f, 2f, 1f};
    int tier = 3;
    float circleDp = circles[3];
    float dayTextSp = daySps[3];
    float chipTextSp = chipCaps[3];
    float chipPad = chipPads[3];
    float chipLine = (float) Math.ceil(chipTextSp * scale * 1.35f) + chipPad;
    for (int i = 0; i < 4; i++) {
      float cir = circles[i];
      float line = (float) Math.ceil(chipCaps[i] * scale * 1.35f) + chipPads[i];
      if (cir + 6f + line <= row + 0.01f) {
        tier = i; circleDp = cir; dayTextSp = daySps[i]; chipTextSp = chipCaps[i]; chipPad = chipPads[i]; chipLine = line;
        break;
      }
    }
    float base = circleDp + 6f; // 날짜 원 + 칸 위아래 여백 3+2 + 원 아래 1dp
    float holidaySp = calendarHolidayTextSp(screenWidthDp) * scale;
    float tagSp = calendarLeaveTagTextSp(screenWidthDp) * scale;
    float paySp = calendarPayTextSp(screenWidthDp) * scale;
    float payLine = (float) Math.ceil(paySp * 1.35f) + 2f;

    boolean showHoliday = hasHoliday;
    boolean showLeaveTag = hasLeaveTag;
    float holidayLine = showHoliday ? (float) Math.ceil(holidaySp * 1.35f) + 3f : 0f;
    float tagLine = showLeaveTag ? (float) Math.ceil(tagSp * 1.35f) + 1f : 0f;
    // 날짜 원 + 칩 1줄이 들어갈 자리를 먼저 확보한다 — 부족하면 공휴일 이름 → 휴무·휴가 태그 순으로 접는다.
    if (showHoliday && base + holidayLine + tagLine + chipLine > row + 0.01f) {
      showHoliday = false;
      holidayLine = 0f;
    }
    if (showLeaveTag && base + holidayLine + tagLine + chipLine > row + 0.01f) {
      showLeaveTag = false;
      tagLine = 0f;
    }

    int cap = screenWidthDp >= WIDE_MIN_DP ? 3 : 2;
    int count = Math.max(0, shiftCount);
    int lines = (int) Math.floor((row - base - holidayLine - tagLine) / chipLine);
    if (lines < 1) lines = 1;
    boolean showPay = count > 0 && lines >= 2;
    int chipLines = showPay ? lines - 1 : lines;
    int chips = Math.min(count, cap);
    while (chips > 1 && chips + (count > chips ? 1 : 0) > chipLines) chips--;
    if (chips < 1) chips = 1;
    boolean showMore = count > chips && chips + 1 <= chipLines;
    int drawnChipLines = (count > 0 ? chips : 0) + (showMore ? 1 : 0) + (showPay ? 1 : 0);
    float needed = base + holidayLine + tagLine + drawnChipLines * chipLine;
    boolean fits = needed <= row + 0.01f;
    return new CalendarCellFit(chips, showMore, showPay, row, needed, fits, showHoliday, showLeaveTag, scale,
        Math.round(circleDp), dayTextSp, chipTextSp, tier >= 2, tier);
  }
}
