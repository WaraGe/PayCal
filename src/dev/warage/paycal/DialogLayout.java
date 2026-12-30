// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.5 — 다이얼로그 높이 예산 계산(순수 Java). FormDialogBox·CappedScrollView가 쓰는 값과 같은 계산.
package dev.warage.paycal;

/**
 * 다이얼로그 상자(FormDialogBox)와 스크롤 영역(CappedScrollView)의 높이 예산.
 * 스크롤 영역은 항상 (MATCH_PARENT, WRAP_CONTENT, weight 0)로 두고,
 * 상자 높이 예산에서 스크롤 밖(제목·버튼·패딩)을 뺀 만큼만 최대로 차지한다.
 * 측정 중 LayoutParams를 바꾸지 않으므로 짧은 가로 화면에서도 0px로 찌그러지지 않는다.
 */
public final class DialogLayout {
  /** 스크롤 영역에 최소한 남기는 높이(dp). */
  public static final int MIN_SCROLL_DP = 72;
  /** 다이얼로그 상자의 최소 높이(dp). */
  public static final int MIN_BOX_DP = 240;

  // ---------------------------------------------------------------- v0.2.8 typography / button budget
  // 모든 다이얼로그(업데이트 팝업 포함)와 동작 버튼의 글자·높이 예산. 360dp 좁은 화면과
  // 960×540dp 짧은 가로 태블릿에서도 본문이 화면 밖으로 밀리거나 잘리지 않게 작게 유지한다.

  /** 다이얼로그 제목 글자(sp) — 기존 20sp(View.TITLE)에서 17sp로. */
  public static final int TITLE_SP = 17;
  /** 다이얼로그 본문 글자(sp) — 14sp. */
  public static final int BODY_SP = 14;
  /** 동작 버튼·다이얼로그 버튼 글자(sp) — 14sp. */
  public static final int BUTTON_SP = 14;
  /** 다이얼로그 안쪽 여백(dp) — v0.4.2 여백 스케일 24dp(8·16·24). */
  public static final int PADDING_DP = UiTokens.SPACE_24_DP;
  /** 기본 동작 버튼(Views.button/primaryButton/dangerButton)의 최소 높이(dp) — v0.4.2 터치 영역 48dp. */
  public static final int BUTTON_HEIGHT_DP = UiTokens.MIN_TOUCH_DP;
  /** 기본 동작 버튼 좌우/위아래 여백(dp). */
  public static final int BUTTON_PAD_H_DP = 16;
  public static final int BUTTON_PAD_V_DP = 8;
  /** 나란히·세로로 놓인 동작 버튼 사이의 간격(dp). */
  public static final int BUTTON_GAP_DP = 8;
  /** 목록 동작 버튼(compactActionButton) 높이(dp) — v0.4.2 터치 영역 48dp. */
  public static final int COMPACT_BUTTON_HEIGHT_DP = UiTokens.MIN_TOUCH_DP;
  /** 선택 칩(choiceChip) 최소 높이(dp) — v0.4.2 터치 영역 48dp. */
  public static final int CHIP_HEIGHT_DP = UiTokens.MIN_TOUCH_DP;

  /** 버튼 글자(sp)가 동작 버튼 예산(13~14sp) 안인지. */
  public static boolean fitsButtonText(float sp) {
    return sp >= 12f && sp <= BUTTON_SP;
  }

  // ---------------------------------------------------------------- v0.3.0 tablet pill width

  /** ViewGroup.LayoutParams.WRAP_CONTENT(-2) — 태블릿의 세로 카드·다이얼로그 버튼은 내용 폭 알약. */
  public static final int WIDTH_WRAP_CONTENT = -2;
  /** ViewGroup.LayoutParams.MATCH_PARENT(-1) — 폰의 세로 버튼은 누르기 좋은 전체 폭. */
  public static final int WIDTH_MATCH_PARENT = -1;

  /**
   * v0.3.0: 세로 카드·다이얼로그에 놓는 기본 버튼({@code Views.styledButton})의 LayoutParams.width.
   * 넓은 화면(≥{@link NarrowLayout#WIDE_MIN_DP}dp, 태블릿)은 컴팩트 알약(WRAP_CONTENT)으로 묶어
   * 버튼 하나가 카드·다이얼로그 폭(800dp+)을 가로지르지 않게 하고, 폰에서는 전체 폭을 유지한다.
   */
  public static int verticalButtonWidthSpec(boolean wide) {
    return wide ? WIDTH_WRAP_CONTENT : WIDTH_MATCH_PARENT;
  }

  /** 다이얼로그 제목(sp)이 예산(16~17sp) 안인지. */
  public static boolean fitsDialogTitle(float sp) {
    return sp >= 15f && sp <= TITLE_SP;
  }

  /** 다이얼로그 본문(sp)이 예산(13~14sp) 안인지. */
  public static boolean fitsDialogBody(float sp) {
    return sp >= 12f && sp <= BODY_SP;
  }

  /** 동작 버튼 높이(dp)가 48dp 터치 영역 예산 안인지. */
  public static boolean fitsButtonHeight(int dp) {
    return dp >= COMPACT_BUTTON_HEIGHT_DP && dp <= BUTTON_HEIGHT_DP;
  }

  private DialogLayout() {}

  /** 화면 높이(px)의 85% 상한과 최소 240dp 중 큰 값(px) — FormDialogBox에 넘기는 maxHeightPx. */
  public static int boxHeightPx(int displayHeightPx, float density) {
    float d = density > 0f ? density : 1f;
    int minPx = Math.round(d * MIN_BOX_DP);
    return Math.max(minPx, NarrowLayout.dialogMaxHeightPx(displayHeightPx));
  }

  /**
   * 창이 준 높이 제한(AT_MOST/EXACTLY)과 상자의 상한 중 작은 값(px).
   * 창 높이가 UNSPECIFIED(0)거나 알 수 없으면 상한 그대로 쓴다 — 0px로 만들지 않는다.
   */
  public static int windowCapPx(int maxHeightPx, int windowHeightPx, boolean windowBounded) {
    int cap = Math.max(0, maxHeightPx);
    if (windowBounded && windowHeightPx > 0) cap = Math.min(cap, windowHeightPx);
    return cap;
  }

  /** 스크롤 영역의 최대 높이(px) — 예산 − 스크롤 밖 높이, 다만 최소 minScrollPx는 보장. */
  public static int scrollMaxPx(int budgetPx, int chromePx, int minScrollPx) {
    int budget = Math.max(0, budgetPx);
    int chrome = Math.max(0, chromePx);
    return Math.max(Math.max(0, minScrollPx), budget - chrome);
  }

  /**
   * v0.6.7 (NextStop v0.1.39 패리티): 다이얼로그 상자의 실제 높이 상한(px). 버튼이 6개 이상 세로로 쌓인
   * [기록 요약]처럼 고정 영역 + 최소 스크롤 높이가 85% 예산을 넘으면 예산에서 상자를 자르면 하단 버튼이
   * 화면 밖으로 밀린다 — 그때만 고정 영역 + 스크롤 상한까지 늘려 버튼을 지킨다. 내용이 짧으면 AT_MOST라
   * 상자는 자연 높이까지만 커진다.
   */
  public static int boxCapPx(int measureCapPx, int chromePx, int scrollMaxPx) {
    long need = (long) Math.max(0, chromePx) + Math.max(0, scrollMaxPx);
    long cap = Math.max(0, measureCapPx);
    return (int) Math.min(Integer.MAX_VALUE, Math.max(cap, need));
  }

  /** CappedScrollView가 실제로 차지하는 높이(px) — 내용과 상한 중 작은 값. 둘 다 > 0이면 항상 > 0. */
  public static int visibleScrollPx(int contentPx, int maxHeightPx) {
    if (contentPx <= 0 || maxHeightPx <= 0) return 0;
    return Math.min(contentPx, maxHeightPx);
  }
}
