// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.5 — 달력 좌우 밀기(스와이프) 판정과 달 이동 계산(순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * 달력 격자의 좌우 스와이프를 판정한다.
 * 가로 이동이 세로 이동보다 충분히 크고(1.3배 초과), 터치 슬롭을 넘으며,
 * 48dp 이상 끌었거나 빠른 가로 플링(120dp/s 이상 · 16dp 이상)일 때만 달을 바꾼다.
 * 짧은 탭·세로 스크롤·느린 손가락 흔들림은 밀기로 보지 않는다.
 */
public final class CalendarSwipe {
  /** 가로 이동이 세로 이동의 이 배수를 넘어야 좌우 밀기로 본다. */
  public static final float HORIZONTAL_RATIO = 1.3f;
  /** 충분히 끈 것으로 보는 최소 가로 거리(dp). */
  public static final int MIN_SWIPE_DP = 48;
  /** 짧은 빠른 튕김(플링)을 밀기로 보는 최소 속도(dp/s). */
  public static final float MIN_FLING_DP_PER_SEC = 120f;
  /** 플링으로 보는 최소 가로 거리(dp · 터치 슬롭의 2배 중 큰 값). */
  public static final int MIN_FLING_DISTANCE_DP = 16;

  /** 밀기 없음. */
  public static final int NONE = 0;
  /** 손가락을 오른쪽으로 밀었다 → 이전 달. */
  public static final int PREV_MONTH = 1;
  /** 손가락을 왼쪽으로 밀었다 → 다음 달. */
  public static final int NEXT_MONTH = -1;

  private CalendarSwipe() {}

  /** dx·dy가 (dx: 오른쪽 양수) 가로 우세인지 — |dx| > |dy| × 1.3. */
  public static boolean isHorizontal(float dx, float dy) {
    return Math.abs(dx) > Math.abs(dy) * HORIZONTAL_RATIO;
  }

  /**
   * 누른 뒤 움직임이 달을 바꾸는 스와이프인지 판정한다.
   *
   * @param dx           누른 지점에서의 가로 이동(px, 오른쪽 양수)
   * @param dy           누른 지점에서의 세로 이동(px, 아래쪽 양수)
   * @param durationMs   누른 뒤 지난 시간(ms)
   * @param touchSlopPx  ViewConfiguration.getScaledTouchSlop()
   * @param density      화면 밀도(dp → px)
   */
  public static boolean isSwipe(float dx, float dy, long durationMs, int touchSlopPx, float density) {
    float d = density > 0f ? density : 1f;
    float adx = Math.abs(dx);
    int slop = Math.max(0, touchSlopPx);
    if (adx <= slop) return false;
    if (!isHorizontal(dx, dy)) return false;
    if (adx >= MIN_SWIPE_DP * d) return true;
    if (durationMs <= 0L) return false;
    float velocityDpPerSec = (adx / d) / (durationMs / 1000f);
    float minFlingPx = Math.max(slop * 2f, MIN_FLING_DISTANCE_DP * d);
    return adx >= minFlingPx && velocityDpPerSec >= MIN_FLING_DP_PER_SEC;
  }

  /** 가로 이동 부호로 이동 방향을 정한다 — 왼쪽(음수)이면 다음 달, 오른쪽(양수)이면 이전 달. */
  public static int directionFor(float dx) {
    if (dx < 0f) return NEXT_MONTH;
    if (dx > 0f) return PREV_MONTH;
    return NONE;
  }

  /** (year, month)에서 delta개월 옮긴 [연도, 월] — 12월+1→다음 해 1월, 1월-1→전 해 12월. */
  public static int[] addMonths(int year, int month, int delta) {
    LocalDate d = LocalDate.of(year, Math.max(1, Math.min(12, month)), 1).plusMonths(delta);
    return new int[]{d.getYear(), d.getMonthValue()};
  }
}
