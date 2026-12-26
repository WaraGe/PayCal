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

  /** CappedScrollView가 실제로 차지하는 높이(px) — 내용과 상한 중 작은 값. 둘 다 > 0이면 항상 > 0. */
  public static int visibleScrollPx(int contentPx, int maxHeightPx) {
    if (contentPx <= 0 || maxHeightPx <= 0) return 0;
    return Math.min(contentPx, maxHeightPx);
  }
}
