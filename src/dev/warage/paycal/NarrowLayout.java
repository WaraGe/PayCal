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

  /** Maximum readable content width (dp) — mirrors {@code Views.READABLE_WIDTH} (960). */
  public static final int READABLE_WIDTH_DP = 960;

  /**
   * v0.4.5 (PadCTS v1.2.8·PadGuard v0.2.5 교차 패치): 넓은/가로 화면에서 960dp로 묶여 가운데 정렬된
   * 페이지(그리고 같은 폭으로 묶은 상단 바)의 내용이 시작하는 왼쪽 x(dp). 1280dp 가로 태블릿은
   * (1280−960)/2 + 24 = 184dp, 800dp는 24dp, 360dp는 16dp다.
   */
  public static float contentLeftDp(int screenWidthDp) {
    float pageWidth = Math.min(READABLE_WIDTH_DP, Math.max(0, screenWidthDp));
    return (screenWidthDp - pageWidth) / 2f + pageSideDp(screenWidthDp);
  }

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

  /**
   * v0.4.3: 플로팅 독·페이지 아래 여백의 단일 진실 공급원 — {@code Views.NAV_BAR_*}와 같은
   * {@link UiTokens} 상수를 직접 참조한다(예전에는 64/14로 실제 56/16과 어긋나 있었다).
   */
  public static final int PAGE_BOTTOM_DP = UiTokens.PAGE_BOTTOM_DP;
  public static final int DOCK_HEIGHT_DP = UiTokens.TAB_HEIGHT_DP;
  public static final int DOCK_MARGIN_DP = UiTokens.TAB_MARGIN_BOTTOM_DP;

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
   * v0.4.6: 달력 칸 한 줄에 들어가는 글자 수 예산 — 칸 내용 폭을 글자 폭(보수적으로 0.65×sp×배율)으로
   * 나눈 값이다(최소 3자). 360dp（내용 폭 약 44.86dp）· 8sp · 1.0배 → 8자, 1.2배 → 7자.
   * 360dp 좁은 칸에서 예상 금액({@code 1234.5만})·연장 태그({@code 연+12.5})가 잘리지 않게 줄이는 데 씄는다.
   */
  public static int calendarCellTextMaxChars(int screenWidthDp, float systemFontScale, float textSp) {
    float scale = FontScale.clamped(systemFontScale, FontScale.CONTROL_MAX);
    float sp = Math.max(4f, textSp) * scale;
    float charW = sp * 0.65f;
    if (charW <= 0f) return 0;
    int n = (int) Math.floor(calendarCellContentWidthDp(screenWidthDp) / charW);
    return Math.max(3, n);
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

  // ---------------------------------------------------------------- calendar vertical fit (v0.1.4 → v0.4.3)
  // v0.4.3 홈(달력) 탭은 상단 월 요약 띠·컴팩트 헤더·선택한 날 원탭 기록 바가 생겨 고정 높이가 달라졌다.
  // 이 상수들은 MainActivity가 실제로 그리는 높이와 같은 토큰을 쓴다(ponytail — 단일 진실 공급원).

  /** v0.4.3 달력 상단바(월 이동·오늘) 높이(dp). */
  public static final int CALENDAR_TOP_BAR_DP = 48;
  /** v0.4.3 컴팩트 헤더(근무지 1줄 + 추가·테마 아이콘 48dp) 높이(dp). */
  public static final int CALENDAR_HEADER_DP = 48;
  /** v0.4.3 월 예상 실수령액 요약 띠 높이(dp) — 48dp 터치 영역. */
  public static final int CALENDAR_SUMMARY_BAND_DP = 48;
  /**
   * v0.4.3 선택한 날 요약 + 원탭 기록 바 높이(dp) — 위아래 패딩 8+8 + 요약 두 줄 34
   * + 간격 8 + 버튼 48 = 106dp.
   */
  public static final int CALENDAR_QUICK_BAR_DP = 106;
  /** v0.4.3 달력과 원탭 기록 바 사이 간격 8dp. */
  public static final int CALENDAR_QUICK_BAR_GAP_DP = 8;
  /** v0.4.3 시스템 상태 표시줄·여유 48dp. */
  public static final int CALENDAR_SYSTEM_DP = 48;
  /** v0.4.3 페이지 위 여백 8dp(calendarPage paddingTop). */
  public static final int CALENDAR_PAGE_TOP_DP = UiTokens.SPACE_8_DP;
  /** v0.4.3 컴팩트 헤더 아래 간격 8dp. */
  public static final int CALENDAR_HEADER_GAP_DP = UiTokens.SPACE_8_DP;
  /** v0.4.3 월 요약 띠 아래 간격 8dp. */
  public static final int CALENDAR_BAND_GAP_DP = UiTokens.SPACE_8_DP;
  /**
   * v0.4.3 달력 탭 고정 높이 예산 = 시스템 48 + 상단바 48 + 페이지 위 8 + 헤더 48+8
   * + 요약 띠 48+8 + 원탭 기록 바 간격 8+106 + 하단 독(56+16+8 = 80) = 410dp.
   * (MainActivity가 실제로 넣는 모든 고정 여백을 그대로 포함한다.)
   */
  public static final int CALENDAR_CHROME_DP = CALENDAR_SYSTEM_DP + CALENDAR_TOP_BAR_DP + CALENDAR_PAGE_TOP_DP
      + CALENDAR_HEADER_DP + CALENDAR_HEADER_GAP_DP
      + CALENDAR_SUMMARY_BAND_DP + CALENDAR_BAND_GAP_DP
      + CALENDAR_QUICK_BAR_GAP_DP + CALENDAR_QUICK_BAR_DP
      + (DOCK_HEIGHT_DP + DOCK_MARGIN_DP + 8);
  /** v0.4.3 달력 카드 위·아래 패딩 0dp(카드 박스·격자선 없음). */
  public static final int CALENDAR_CARD_VPAD_DP = 0;
  /** 주 행 사이 구분선 1dp(예산용 — 실제 선은 그리지 않는다). */
  public static final int CALENDAR_ROW_DIVIDER_DP = 1;
  /**
   * v0.4.3: 아주 짧은 화면(가로 태블릿 등)에서 한 화면에 다 못 들어가도 달력이 찌그러지지 않도록
   * 그리드가 보장하는 최소 주 행 높이(dp). 페이지가 대신 스크롤된다.
   */
  public static final int CALENDAR_MIN_ROW_DP = 44;

  /** 요일 머리글 줄 높이 — 좁은 화면(11sp) 20dp, 태블릿(13sp) 24dp. */
  public static int calendarWeekdayHeaderDp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? 24 : 20;
  }

  /** v0.4.3: 달력 그리드가 보장하는 최소 높이(dp) — 요일 머리글 + 8dp + 주 행 × 최소 높이. */
  public static int calendarMinGridHeightDp(int screenWidthDp, int weekRows) {
    int rows = Math.max(1, weekRows);
    return calendarWeekdayHeaderDp(screenWidthDp) + 8 + rows * CALENDAR_MIN_ROW_DP;
  }

  /**
   * v0.4.3: 달력에서 한 주(행)가 차지하는 높이(dp). 화면이 아주 짧으면 최소 행 높이
   * {@link #CALENDAR_MIN_ROW_DP}로 바닥을 두고(그리드 최소 높이와 같은 규칙) 페이지가 스크롤된다.
   */
  public static float calendarRowHeightDp(int screenWidthDp, int screenHeightDp, int weekRows) {
    if (weekRows <= 0) return 0f;
    float h = (float) screenHeightDp - CALENDAR_CHROME_DP - CALENDAR_CARD_VPAD_DP
        - (calendarWeekdayHeaderDp(screenWidthDp) + 8) - weekRows * CALENDAR_ROW_DIVIDER_DP;
    return Math.max(CALENDAR_MIN_ROW_DP, h / weekRows);
  }

  /**
   * v0.4.3: 달력 아래 원탭 기록 바 버튼 한 칸의 폭(dp) — 페이지 내용 폭에서 패널 좌우 패딩 16×2와
   * 버튼 간격 8×3을 뺀 나머지를 4등분한다. 360dp에서 68dp.
   */
  public static float quickButtonWidthDp(int screenWidthDp) {
    float pageContent = screenWidthDp - 2f * pageSideDp(screenWidthDp);
    float inner = pageContent - 2f * UiTokens.CARD_PAD_H_DP - 3f * UiTokens.CONTROL_GAP_DP;
    return Math.max(0f, inner / 4f);
  }

  /**
   * v0.4.3: 달력 칸 하나에 그릴 줄 — 주 태그(16-22·휴무·연차·공휴일), 연장/특근 태그(연+2),
   * 예상 금액 숫자(12.5만). 이전 버전의 근무 칩 나열을 대신한다.
   */
  public static final class CalendarCellFit {
    /** 주 태그 줄(시간·휴무·휴가·공휴일)을 그리는지. */
    public final boolean showTag;
    /** v0.4.3: 연장·특근 태그 줄({@code 연+2}·{@code 특근})을 그리는지. */
    public final boolean showOvertime;
    /** v0.4.3: 예상 일당/수당 숫자 줄({@code 12.5만})을 그리는지. */
    public final boolean showPay;
    public final float rowHeightDp;
    /** 그리기로 정한 줄들의 높이 합(dp) — rowHeightDp 안에 들어가야 한다. */
    public final float neededHeightDp;
    /** 날짜 원 + 표시 줄들이 주 행 높이 안에 들어가는지. */
    public final boolean fits;
    /** 예산에 적용한 글꼴 배율([1.0, 1.2]). */
    public final float fontScale;
    /** 이 칸에 쓸 날짜 원 지름(dp) — 짧은 화면·큰 글꼴에서 단계적으로 작아진다. */
    public final int dayCircleDp;
    /** 이 칸의 날짜 숫자 글자 크기(sp, 배율 전). */
    public final float dayTextSp;
    /** 이 칸의 짧은 태그·금액 글자 크기(sp, 배율 전) — 짧은 화면에서는 6.5sp까지 작아진다. */
    public final float chipTextSp;
    /** 태그를 더 작게 그릴지(T2·T3 단계). */
    public final boolean compactChip;
    /** 세로 예산 단계(0 보통 · 1 날짜 원 20dp · 2 날짜 원 18dp·7.5sp · 3 날짜 원 14dp·6.5sp). */
    public final int heightTier;

    CalendarCellFit(boolean showTag, boolean showOvertime, boolean showPay, float rowHeightDp,
        float neededHeightDp, boolean fits, float fontScale, int dayCircleDp, float dayTextSp,
        float chipTextSp, boolean compactChip, int heightTier) {
      this.showTag = showTag;
      this.showOvertime = showOvertime;
      this.showPay = showPay;
      this.rowHeightDp = rowHeightDp;
      this.neededHeightDp = neededHeightDp;
      this.fits = fits;
      this.fontScale = fontScale;
      this.dayCircleDp = dayCircleDp;
      this.dayTextSp = dayTextSp;
      this.chipTextSp = chipTextSp;
      this.compactChip = compactChip;
      this.heightTier = heightTier;
    }
  }

  /** v0.4.3: 한 줄(태그·금액) 높이 예산(dp) — includeFontPadding=false 본문 높이(≈1.17×)에 맞춘 보수치 + 1dp 숨. */
  private static float calendarLineHeightDp(float sp, float scale) {
    return (float) Math.ceil(sp * scale * 1.1f) + 1f;
  }

  /**
   * v0.4.3: 달력 칸 하나의 세로 예산(연장 태그 없음).
   * 우선순위: 주 태그 줄 → 예상 금액 줄 → 연장·특근 태그 줄.
   */
  public static CalendarCellFit calendarCellFit(
      int screenWidthDp, int screenHeightDp, int weekRows, boolean hasHoliday, int shiftCount) {
    return calendarCellFit(screenWidthDp, screenHeightDp, weekRows, hasHoliday, false, shiftCount, false, 1f);
  }

  /** v0.4.3: 휴무·휴가 태그까지 넣은 달력 칸 세로 예산(연장 태그 없음). */
  public static CalendarCellFit calendarCellFit(
      int screenWidthDp, int screenHeightDp, int weekRows, boolean hasHoliday, boolean hasLeaveTag,
      int shiftCount, float systemFontScale) {
    return calendarCellFit(screenWidthDp, screenHeightDp, weekRows, hasHoliday, hasLeaveTag, shiftCount, false, systemFontScale);
  }

  /**
   * v0.4.3: 달력 칸 하나의 세로 예산을 계산한다(글꼴 배율은 1.2× 상한).
   *
   * <p>날짜 원 + 위아래 여백 6dp 위에 주 태그 줄(근무 시간 {@code 16-22} · 휴무/휴가 · 공휴일 이름)을 먼저 놓고,
   * 자리가 있으면 예상 금액 줄({@code 12.5만}), 그다음 연장·특근 태그 줄({@code 연+2}·{@code 특근})을 더한다.
   * 주 태그가 들어가지 않으면 날짜 원을 한 단계씩 줄이며, 그래도 모자라면 최소 단계(14dp 원)로 보여 준다.
   * 실제 그릴 줄의 높이 합이 주 행 높이를 넘지 않으면 {@link CalendarCellFit#fits}가 true다.
   */
  public static CalendarCellFit calendarCellFit(
      int screenWidthDp, int screenHeightDp, int weekRows, boolean hasHoliday, boolean hasLeaveTag,
      int shiftCount, boolean hasOvertime, float systemFontScale) {
    float row = calendarRowHeightDp(screenWidthDp, screenHeightDp, weekRows);
    float scale = FontScale.clamped(systemFontScale, FontScale.CONTROL_MAX);
    float baseTagSp = calendarChipTextSp(screenWidthDp);

    int[] circles = {calendarDayCircleDp(screenWidthDp), 20, 18, 14};
    float[] daySps = {calendarDayTextSp(screenWidthDp), 12f, 11f, 8.5f};
    float[] tagCaps = {baseTagSp, baseTagSp, Math.min(baseTagSp, 7.5f), Math.min(baseTagSp, 6.5f)};

    boolean hasPrimary = shiftCount > 0 || hasLeaveTag || hasHoliday;
    boolean hasExtra = shiftCount > 0 && hasOvertime;

    int tier = 3;
    float circleDp = circles[3];
    float dayTextSp = daySps[3];
    float tagSp = tagCaps[3];
    float tagLine = calendarLineHeightDp(tagSp, scale);
    for (int i = 0; i < 4; i++) {
      float c = circles[i];
      float l = calendarLineHeightDp(tagCaps[i], scale);
      if (!hasPrimary ? c + 6f <= row + 0.01f : c + 6f + l <= row + 0.01f) {
        tier = i; circleDp = c; dayTextSp = daySps[i]; tagSp = tagCaps[i]; tagLine = l;
        break;
      }
    }
    float base = circleDp + 6f; // 날짜 원 + 위 3·아래 2·원 아래 여백 1dp
    boolean showTag = hasPrimary && base + tagLine <= row + 0.01f;
    float paySp = Math.min(tagSp, 9f);
    float payLine = calendarLineHeightDp(paySp, scale);
    float otLine = calendarLineHeightDp(tagSp, scale);
    boolean showPay = showTag && shiftCount > 0 && base + tagLine + payLine <= row + 0.01f;
    boolean showOvertime = showTag && hasExtra
        && base + tagLine + (showPay ? payLine : 0f) + otLine <= row + 0.01f;
    float needed = base + (showTag ? tagLine : 0f) + (showPay ? payLine : 0f) + (showOvertime ? otLine : 0f);
    boolean fits = needed <= row + 0.01f;
    return new CalendarCellFit(showTag, showOvertime, showPay, row, needed, fits, scale,
        Math.round(circleDp), dayTextSp, tagSp, tier >= 2, tier);
  }
}
