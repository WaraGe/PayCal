// SPDX-License-Identifier: GPL-3.0-only
// PayCal — v0.4.2 LiquidGlassTabBar pure geometry & motion math (no Android imports).
package dev.warage.paycal;

/**
 * Pure-Java geometry and motion math for {@link LiquidGlassTabBar}.
 *
 * <p>The floating capsule bar has outer radius 28dp, inner padding 4dp and a sliding selection
 * pill of radius 24dp ({@link UiTokens#concentric(int, int)}). While the finger drags across the
 * bar the pill follows the finger (<b>position in fractional tab slots</b>), grows by
 * {@link #GRAB_SCALE} (1.07, within 1.06~1.08), neighbouring tabs react elastically
 * ({@link #elasticScale(float, int)}), and releasing snaps to {@link #nearestIndex(float, int)}
 * with a decelerating spring ({@link #snapValue(float, float, float)}).
 */
public final class TabBarMath {
  private TabBarMath() {}

  /** Scale of the sliding pill while grabbed — inside the 1.06~1.08 lens window. */
  public static final float GRAB_SCALE = 1.07f;
  public static final float GRAB_SCALE_MIN = 1.06f;
  public static final float GRAB_SCALE_MAX = 1.08f;
  /** Maximum extra scale of the tab directly under the pill while dragging. */
  public static final float NEIGHBOR_BOOST = 0.08f;
  /** Elastic influence reaches exactly one neighbouring slot. */
  public static final float ELASTIC_RANGE_SLOTS = 1.0f;
  /** Snap animation duration in milliseconds. */
  public static final long SNAP_MS = 260L;
  /** v0.4.6: 드래그 중 탭 경계를 넘을 때 울리는 가벼운 햅틱 사이의 최소 간격(ms). */
  public static final long BOUNDARY_HAPTIC_MIN_MS = 45L;
  /** Grab grow/shrink animation duration in milliseconds. */
  public static final long GRAB_MS = 120L;

  /** Width (px) of one tab slot inside a bar {@code widthPx} wide with {@code paddingPx} ends. */
  public static float slotWidth(int widthPx, int count, int paddingPx) {
    if (count <= 0 || widthPx <= 0) return 0f;
    float usable = Math.max(0f, widthPx - 2f * Math.max(0, paddingPx));
    return usable / (float) count;
  }

  /** Centre x (px) of tab {@code index}. */
  public static float slotCenterX(int index, int widthPx, int count, int paddingPx) {
    float w = slotWidth(widthPx, count, paddingPx);
    return Math.max(0, paddingPx) + (index + 0.5f) * w;
  }

  /** Clamp a fractional pill position to {@code [0, count - 1]}. */
  public static float clampPos(float pos, int count) {
    if (count <= 0) return 0f;
    if (Float.isNaN(pos)) return 0f;
    if (pos < 0f) return 0f;
    float max = count - 1f;
    return pos > max ? max : pos;
  }

  /** Left edge (px) of the selection pill at fractional slot position {@code pos}. */
  public static float pillLeft(float pos, int widthPx, int count, int paddingPx) {
    float w = slotWidth(widthPx, count, paddingPx);
    return Math.max(0, paddingPx) + clampPos(pos, count) * w;
  }

  /** Right edge (px) of the pill: the pill spans one full slot. */
  public static float pillRight(float pos, int widthPx, int count, int paddingPx) {
    float w = slotWidth(widthPx, count, paddingPx);
    return pillLeft(pos, widthPx, count, paddingPx) + w;
  }

  /**
   * Fractional pill position for a finger at {@code x} (px): the pill centre follows the finger
   * and is clamped to the first/last tab (never runs off the bar).
   */
  public static float dragPosition(float x, int widthPx, int count, int paddingPx) {
    float w = slotWidth(widthPx, count, paddingPx);
    if (w <= 0f) return 0f;
    float raw = (x - Math.max(0, paddingPx)) / w - 0.5f;
    return clampPos(raw, count);
  }

  /** Nearest tab index for a fractional position (round, clamped). */
  public static int nearestIndex(float pos, int count) {
    if (count <= 0) return 0;
    int idx = Math.round(clampPos(pos, count));
    return Math.max(0, Math.min(count - 1, idx));
  }

  /** Tab index whose slot contains {@code x} (px). */
  public static int indexAtX(float x, int widthPx, int count, int paddingPx) {
    float w = slotWidth(widthPx, count, paddingPx);
    if (w <= 0f) return 0;
    int idx = (int) Math.floor((x - Math.max(0, paddingPx)) / w);
    return Math.max(0, Math.min(count - 1, idx));
  }

  /** True when horizontal movement from {@code downX} exceeds the touch slop. */
  public static boolean exceedsSlop(float downX, float x, float touchSlopPx) {
    return Math.abs(x - downX) > Math.max(0f, touchSlopPx);
  }

  /**
   * Elastic reaction of tab {@code tabIndex} while the pill is at fractional {@code pillPos}:
   * 1.0 (no boost) at one slot away or farther, up to {@code 1 + boost} directly under the pill,
   * with a smoothstep falloff.
   */
  public static float elasticScale(float pillPos, int tabIndex, float boost) {
    if (Float.isNaN(pillPos)) return 1f; // v0.4.4: 경계 안전 — NaN 위치는 탄성 없음(1.0)
    float d = Math.abs(pillPos - tabIndex);
    if (d >= ELASTIC_RANGE_SLOTS) return 1f;
    float t = 1f - d / ELASTIC_RANGE_SLOTS;
    float eased = t * t * (3f - 2f * t);
    return 1f + Math.max(0f, boost) * eased;
  }

  /** Elastic reaction with the default {@link #NEIGHBOR_BOOST}. */
  public static float elasticScale(float pillPos, int tabIndex) {
    return elasticScale(pillPos, tabIndex, NEIGHBOR_BOOST);
  }

  /** Pill scale: 1.0 idle, {@link #GRAB_SCALE} (1.07) while the finger holds the bar. */
  public static float grabScale(boolean grabbed) {
    return grabbed ? GRAB_SCALE : 1f;
  }

  /** True when {@code scale} is inside the brief's 1.06~1.08 grab window. */
  public static boolean grabScaleInRange(float scale) {
    return scale >= GRAB_SCALE_MIN && scale <= GRAB_SCALE_MAX;
  }

  /** Ease-out cubic 0..1 for simple deceleration. */
  public static float snapFraction(float t) {
    float c = t <= 0f ? 0f : (t >= 1f ? 1f : t);
    float inv = 1f - c;
    return 1f - inv * inv * inv;
  }

  /**
   * Critically-damped spring with a tiny settle overshoot: 0 → 0, 1 → 1, peaks at about 1.06
   * around t = 0.39 and settles to 1.
   */
  public static float springFraction(float t) {
    float c = t <= 0f ? 0f : (t >= 1f ? 1f : t);
    if (c == 0f) return 0f;
    if (c == 1f) return 1f;
    return (float) (1.0 - Math.exp(-7.0 * c) * Math.cos(8.0 * c));
  }

  /** Pill position during the release snap from {@code from} to {@code to}. */
  public static float snapValue(float from, float to, float t) {
    return from + (to - from) * springFraction(t);
  }

  /** Bar width in dp on a phone of {@code screenWidthDp} (screen minus left/right margin). */
  public static int barWidthDp(int screenWidthDp) {
    return Math.max(0, screenWidthDp - 2 * UiTokens.TAB_MARGIN_H_DP);
  }

  /** Slot width in dp for {@code count} tabs at {@code screenWidthDp}. */
  public static float slotWidthDp(int screenWidthDp, int count) {
    if (count <= 0) return 0f;
    return (barWidthDp(screenWidthDp) - 2f * UiTokens.TAB_PADDING_DP) / (float) count;
  }

  /** 360dp 폰에서 4탭 라벨("급여·통계" 포함)이 한 줄에 넉넉히 들어가는지(슬롯 ≥ 72dp). */
  public static boolean labelsFitAt360() {
    return slotWidthDp(360, 4) >= 72f;
  }

  /**
   * v0.4.6 (PadCTS v1.3.0·PadFont v1.3.0 교차 패치): 끌고 있는 선택 알약이 {@code prevPos}에서
   * {@code nextPos}로 움직이며 실제로 넘은 탭 경계 색인 k(슬롯 k−1과 k 사이, 1…count−1)를 돌려준다.
   * 넘지 않았거나 NaN이면 −1.
   *
   * <p>예전 PadCTS·PadFont의 {@code crossedBoundary}는 <b>같은 칸 안에서의 이동</b>(예: 1.1 → 1.9)에도
   * {@code Math.max(floor(prev), floor(next))} = 1을 돌려줘 탭 경계를 넘지 않았는데 CLOCK_TICK 햅틱이
   * 울렸다. 이제 {@code Math.floor(prev) != Math.floor(next)}일 때만 경계를 넘은 것으로 본다.
   */
  public static int crossedBoundary(float prevPos, float nextPos) {
    if (Float.isNaN(prevPos) || Float.isNaN(nextPos) || prevPos == nextPos) return -1;
    if (Float.isInfinite(prevPos) || Float.isInfinite(nextPos)) return -1; // v0.4.8: 무한대 좌표도 경계 아님
    int a = (int) Math.floor(prevPos);
    int b = (int) Math.floor(nextPos);
    if (a == b) return -1;
    int boundary = Math.max(a, b);
    return boundary >= 1 ? boundary : -1;
  }

  /**
   * v0.4.8 (PadGuard v0.2.7·NextStop v0.1.23 교차 패치): 경계 햅틱을 울려도 되는 순간인지 —
   * 제스처의 첫 경계(lastMs 0)이거나 지난 경계 햅틱에서 {@link #BOUNDARY_HAPTIC_MIN_MS}(45ms) 이상
   * 지났을 때만 참. 시계가 뒤로 간 경우(음수 간격)는 허용하지 않는다.
   */
  public static boolean boundaryHapticDue(long lastTickMs, long nowMs) {
    if (lastTickMs <= 0L) return true;
    // v0.4.9 (PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24 교차 패치): 시계를 빼기 전에 먼저 비교한다 —
    // 이벤트 시각이 뒤로 간 경우(now < last, 예: Long.MIN_VALUE면 now - last가 양수로 넘쳐) 절대 울리지 않게.
    if (nowMs < lastTickMs) return false;
    return nowMs - lastTickMs >= BOUNDARY_HAPTIC_MIN_MS;
  }

  /**
   * v0.4.4: 경계 안전 — 단순 탭(드래그 아님)이 탭 바 안에서 터치 슬롭 안에 머물렀는지.
   * 손가락이 바 밖으로 벗어났거나(위·아래로 넘침) 슬롭을 넘겨 움직였으면 탭 전환을 취소한다.
   * 예전에는 ACTION_UP의 x 좌표만 보고 탭을 골라, 바 위를 눌러 아래로 끌다 떼면 다른 탭이 눌렸다.
   */
  public static boolean isTapWithin(
      float downX, float downY, float upX, float upY, int widthPx, int heightPx, float touchSlopPx) {
    if (widthPx <= 0 || heightPx <= 0) return false;
    if (Float.isNaN(downX) || Float.isNaN(downY) || Float.isNaN(upX) || Float.isNaN(upY)) return false;
    if (upX < 0f || upX > widthPx || upY < 0f || upY > heightPx) return false;
    float slop = Math.max(0f, touchSlopPx);
    return Math.abs(upX - downX) <= slop && Math.abs(upY - downY) <= slop;
  }

  /**
   * v0.4.4: 경계 안전 — [left, top, right, bottom] 사각형(rect[0..3])을 중심 기준으로 scale배 키운 뒤
   * 경계 상자 [minLeft, minTop, maxRight, maxBottom] 안으로 자른다. 할당 없이 배열을 제자리에서 바꾼다.
   * (잡아서 1.07배 커진 선택 알약이 넓은 화면에서 캡슐 유리 밖으로 나가지 않게)
   */
  public static void scaleRectInside(
      float[] rect, float scale, float minLeft, float minTop, float maxRight, float maxBottom) {
    if (rect == null || rect.length < 4) return;
    float s = (Float.isNaN(scale) || scale < 1f) ? 1f : scale;
    float cx = (rect[0] + rect[2]) / 2f;
    float cy = (rect[1] + rect[3]) / 2f;
    float hw = Math.max(0f, rect[2] - rect[0]) * s / 2f;
    float hh = Math.max(0f, rect[3] - rect[1]) * s / 2f;
    float l = cx - hw, r = cx + hw, t = cy - hh, b = cy + hh;
    if (l < minLeft) l = minLeft;
    if (r > maxRight) r = maxRight;
    if (t < minTop) t = minTop;
    if (b > maxBottom) b = maxBottom;
    rect[0] = l;
    rect[1] = t;
    rect[2] = Math.max(l, r);
    rect[3] = Math.max(t, b);
  }

  /** Bar height in px including the 4dp shadow room reserved by elevation. */
  public static int barHeightPx(float density) {
    return Math.round(UiTokens.TAB_HEIGHT_DP * Math.max(0f, density));
  }
}
