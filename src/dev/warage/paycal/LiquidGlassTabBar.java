// SPDX-License-Identifier: GPL-3.0-only
// PayCal — v0.4.2 native Android clear-crystal floating tab bar (pure Android Java, no new deps).
package dev.warage.paycal;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * PayCal v0.4.2 — <b>native Android clear-crystal floating tab bar</b> (pure Android Java, zero new
 * dependencies, zero new permissions).
 *
 * <h3>Shape — concentric radius formula</h3>
 * <ul>
 *   <li>Floating capsule: {@code marginHorizontal 16dp}, {@code marginBottom 16dp(+ nav inset)},
 *       height {@code 56dp}, outer radius {@code 28dp}, inner padding {@code 4dp}.</li>
 *   <li>Sliding selection pill: radius {@code 24dp = 28 − 4} ({@link UiTokens#concentric}).</li>
 *   <li><b>Translucent crystal pill</b> (v0.4.2 steering): no opaque inverted pill — the pill is a
 *       clear glass tint slightly denser/brighter than the capsule, with its own specular rim and
 *       top lens highlight, and the selected tab uses solid ink (light #111111 / dark #FFFFFF).</li>
 * </ul>
 *
 * <h3>Drag interaction ({@link #onTouchEvent})</h3>
 * <ul>
 *   <li>Pressing the bar scales the pill to {@link TabBarMath#GRAB_SCALE} (1.07, inside 1.06~1.08)
 *       with a haptic tick.</li>
 *   <li>Dragging left/right moves the pill continuously with the finger
 *       ({@link TabBarMath#dragPosition}); tabs passing under the pill react elastically
 *       ({@link TabBarMath#elasticScale}).</li>
 *   <li>Releasing snaps to the nearest tab with a damped spring ({@link TabBarMath#snapValue}) and
 *       selects it with a haptic click; a plain tap switches immediately.</li>
 * </ul>
 *
 * <h3>Glass — no blur, clear crystal + specular rim/lens</h3>
 * <ul>
 *   <li>The old 12dp {@code RenderEffect} backdrop blur is gone (removed from {@link GlassDock}), so
 *       content behind the bar stays sharp.</li>
 *   <li>The capsule background is a {@link LiquidGlassDrawable} in {@link LiquidGlassDrawable#STYLE_CAPSULE}:
 *       low-alpha clear glass, 1dp hairline, {@code 1.5dp} white specular rim and a top lens sheen —
 *       alpha gradients confined to the tab bar highlight paints (app background/cards stay 0%).</li>
 *   <li>Software rendering falls back to a solid opaque capsule ({@link UiTokens#GLASS_OPAQUE_FALLBACK}).</li>
 * </ul>
 */
public final class LiquidGlassTabBar extends LinearLayout {

  /** Called when the user selects a tab by tap or drag-release. */
  public interface OnTabSelectedListener {
    void onTabSelected(int index);
  }

  private final String[] tabIds;
  private final String[] labels;
  private final int[] icons;
  private final int count;
  private final boolean dark;
  private final float density;
  private final int padPx;
  private final int outerRadiusPx;
  private final LiquidGlassDrawable glass;

  private final LinearLayout[] cells;
  private final ImageView[] iconViews;
  private final TextView[] labelViews;

  private final int colorSelectedFg;
  private final int colorUnselected;

  private OnTabSelectedListener listener;
  private int selectedIndex;
  private float pillPos;
  private float pillScale = 1f;
  private boolean grabbed;
  private boolean dragging;
  private float downX;
  private float downY;
  private final int touchSlop;
  private ValueAnimator snapAnim;
  private ValueAnimator scaleAnim;
  /** v0.4.6: 마지막으로 탭 경계 햅틱을 울린 시각(uptimeMillis, 0=아직 없음). */
  private long lastBoundaryTickMs;

  public LiquidGlassTabBar(
      Context c,
      String[] tabIds,
      String[] labels,
      int[] icons,
      int initialIndex,
      OnTabSelectedListener listener) {
    super(c);
    if (c == null) throw new IllegalArgumentException("context == null");
    this.tabIds = tabIds == null ? new String[0] : tabIds;
    this.labels = labels == null ? new String[0] : labels;
    this.icons = icons == null ? new int[0] : icons;
    int n = Math.min(this.labels.length, this.icons.length);
    if (this.tabIds.length > 0) n = Math.min(n, this.tabIds.length);
    this.count = Math.max(0, n);
    this.listener = listener;

    this.dark = ThemePreference.dark(c);
    this.density = c.getResources().getDisplayMetrics().density;
    this.padPx = dp(UiTokens.TAB_PADDING_DP);
    this.outerRadiusPx = dp(UiTokens.TAB_OUTER_RADIUS_DP);
    this.colorSelectedFg = LiquidGlassDrawable.selectedTabTextColor(dark);
    this.colorUnselected = c.getColor(R.color.op_text_muted);
    this.touchSlop = Math.max(1, android.view.ViewConfiguration.get(c).getScaledTouchSlop());

    selectedIndex = count == 0 ? 0 : Math.max(0, Math.min(count - 1, initialIndex));
    pillPos = selectedIndex;
    glass = LiquidGlassDrawable.capsule(c, selectedIndex, count);
    setBackground(glass);

    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_VERTICAL);
    setClipChildren(false);
    setClipToPadding(false);
    setWillNotDraw(false);
    setClickable(true);
    setFocusable(true);
    setFocusableInTouchMode(false);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    // Floating bar elevation: the only 4dp elevation in the app (cards stay 0dp + hairline).
    setElevation(dp(UiTokens.ELEVATION_FLOATING_DP));
    setOutlineProvider(new ViewOutlineProvider() {
      @Override
      public void getOutline(View view, android.graphics.Outline outline) {
        int w = Math.max(0, view.getWidth());
        int h = Math.max(0, view.getHeight());
        if (w > 0 && h > 0) {
          outline.setRoundRect(0, 0, w, h, Math.min(outerRadiusPx, h / 2f));
        }
      }
    });
    setContentDescription("하단 탭 이동 — 좌우로 끌거나 눌러서 탭 전환");

    setPadding(padPx, padPx, padPx, padPx);
    cells = new LinearLayout[count];
    iconViews = new ImageView[count];
    labelViews = new TextView[count];

    for (int i = 0; i < count; i++) {
      final int index = i;
      LinearLayout cell = new LinearLayout(c);
      cell.setOrientation(VERTICAL);
      cell.setGravity(Gravity.CENTER);
      cell.setClickable(true);
      cell.setFocusable(true);
      cell.setClipChildren(false);
      cell.setClipToPadding(false);

      ImageView icon = new ImageView(c);
      icon.setImageResource(icons[i]);
      icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(22), dp(22));
      cell.addView(icon, ilp);

      TextView label = new TextView(c);
      label.setText(labels[i]);
      Views.controlText(label, 11);
      label.setTypeface(Views.medium());
      label.setSingleLine(true);
      label.setEllipsize(TextUtils.TruncateAt.END);
      label.setGravity(Gravity.CENTER);
      label.setIncludeFontPadding(false);
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
      tlp.setMargins(0, dp(2), 0, 0);
      cell.addView(label, tlp);

      // Accessibility click path (TalkBack): normal touch is handled by onTouchEvent below.
      cell.setOnClickListener(v -> selectFromUser(index));

      LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -1, 1f);
      addView(cell, clp);
      cells[i] = cell;
      iconViews[i] = icon;
      labelViews[i] = label;
    }

    updateColors();
    updateCellScales();
  }

  /** dp → px. */
  private int dp(float v) {
    return Math.round(v * density);
  }

  /** The currently selected tab index. */
  public int getSelectedIndex() {
    return selectedIndex;
  }

  /** Current fractional pill position (may be mid-drag or mid-snap). */
  public float pillPosition() {
    return pillPos;
  }

  /** Current pill scale (1.0 idle, 1.07 while grabbed). */
  public float pillScale() {
    return pillScale;
  }

  /** Tab id at {@code index} or "" when out of range. */
  public String tabIdAt(int index) {
    return index >= 0 && index < tabIds.length ? tabIds[index] : "";
  }

  /**
   * External selection sync (called after a programmatic tab change / re-render). Does not invoke
   * the listener.
   */
  public void setSelectedIndex(int index, boolean animate) {
    if (count == 0) return;
    int target = Math.max(0, Math.min(count - 1, index));
    selectedIndex = target;
    updateColors();
    if (!animate) {
      cancelSnap();
      pillPos = target;
      glass.setIndicator(target, count, false);
      updateCellScales();
    } else {
      animateSnapTo(target);
    }
  }

  private void selectFromUser(int index) {
    if (count == 0) return;
    int target = Math.max(0, Math.min(count - 1, index));
    boolean changed = target != selectedIndex;
    selectedIndex = target;
    updateColors();
    animateSnapTo(target);
    if (changed) {
      performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
      if (listener != null) listener.onTabSelected(target);
    }
  }

  // ---------------------------------------------------------------- touch / drag

  @Override
  public boolean onInterceptTouchEvent(MotionEvent ev) {
    // The bar owns all gestures on itself so a drag never turns into a child click.
    return true;
  }

  @Override
  public boolean onTouchEvent(MotionEvent ev) {
    if (count == 0) return super.onTouchEvent(ev);
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downX = ev.getX();
        downY = ev.getY();
        dragging = false;
        grabbed = true;
        cancelSnap();
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        animatePillScale(TabBarMath.grabScale(true));
        updateCellScales();
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      case MotionEvent.ACTION_MOVE: {
        float x = ev.getX();
        // v0.4.6 경계 안전: NaN 터치 좌표는 알약을 첫 탭으로 끌어당기지 않는다(dragPosition의 clampPos 0f 회피).
        // v0.4.8: 무한대 좌표도 무시한다.
        if (Float.isNaN(x) || Float.isNaN(ev.getY()) || Float.isInfinite(x) || Float.isInfinite(ev.getY())) return true;
        float dx = x - downX;
        float dy = ev.getY() - downY;
        boolean wasDragging = dragging;
        if (!dragging && TabBarMath.exceedsSlop(downX, x, touchSlop)
            && Math.abs(dx) >= Math.abs(dy)) {
          dragging = true;
          performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        if (dragging) {
          float next = TabBarMath.dragPosition(x, getWidth(), count, padPx);
          if (next != pillPos) {
            // v0.4.6 (PadCTS v1.3.0·PadFont v1.3.0 교차 패치): 실제로 탭 경계를 넘을 때만(같은 칸 안 이동은
            // 제외 — crossedBoundary가 floor 변경 시에만 경계를 돌려준다) 가벼운 CLOCK_TICK 햅틱.
            // v0.4.8 (PadGuard v0.2.7·NextStop v0.1.23 교차 패치): 드래그를 시작한 바로 그 동작은 이미
            // CLOCK_TICK을 한 번 울렸으므로(wasDragging) 경계 햅틱을 겹쳐 울리지 않는다(이중 햅틱 방지).
            if (wasDragging) {
              int crossed = TabBarMath.crossedBoundary(pillPos, next);
              long now = android.os.SystemClock.uptimeMillis();
              if (crossed >= 1 && TabBarMath.boundaryHapticDue(lastBoundaryTickMs, now)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                lastBoundaryTickMs = now;
              }
            }
            pillPos = next;
            glass.setIndicatorPosition(pillPos);
            updateCellScales();
          }
        }
        return true;
      }
      case MotionEvent.ACTION_UP: {
        grabbed = false;
        animatePillScale(TabBarMath.grabScale(false));
        int target;
        if (dragging) {
          target = TabBarMath.nearestIndex(pillPos, count);
        } else if (TabBarMath.isTapWithin(downX, downY, ev.getX(), ev.getY(), getWidth(), getHeight(), touchSlop)) {
          // v0.4.4 경계 안전: 바 안에서 터치 슬롭 안에 머문 탭만 선택한다(바 밖으로 끌다 떼면 취소).
          target = TabBarMath.indexAtX(ev.getX(), getWidth(), count, padPx);
        } else {
          target = selectedIndex;
        }
        dragging = false;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        boolean changed = target != selectedIndex;
        selectedIndex = target;
        updateColors();
        animateSnapTo(target);
        if (changed) {
          performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
          if (listener != null) listener.onTabSelected(target);
        }
        performClick();
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        grabbed = false;
        dragging = false;
        animatePillScale(TabBarMath.grabScale(false));
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        animateSnapTo(selectedIndex);
        return true;
      }
      case MotionEvent.ACTION_POINTER_UP: {
        // v0.4.4 경계 안전: 두 번째 손가락이 떨어질 때 남은 손가락 좌표로 탭이 바뀌지 않게 제스처를 취소한다.
        grabbed = false;
        dragging = false;
        animatePillScale(TabBarMath.grabScale(false));
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        animateSnapTo(selectedIndex);
        return true;
      }
      default:
        return true;
    }
  }

  @Override
  public boolean performClick() {
    super.performClick();
    return true;
  }

  // ---------------------------------------------------------------- animations

  private void cancelSnap() {
    if (snapAnim != null) {
      snapAnim.cancel();
      snapAnim = null;
    }
  }

  private void animateSnapTo(final int target) {
    cancelSnap();
    final float from = pillPos;
    final float to = target;
    if (Math.abs(from - to) < 0.001f) {
      pillPos = to;
      glass.setIndicator(target, count, false);
      updateCellScales();
      return;
    }
    snapAnim = ValueAnimator.ofFloat(0f, 1f);
    snapAnim.setDuration(TabBarMath.SNAP_MS);
    snapAnim.setInterpolator(new DecelerateInterpolator());
    snapAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      @Override
      public void onAnimationUpdate(ValueAnimator a) {
        float t = ((Float) a.getAnimatedValue()).floatValue();
        pillPos = TabBarMath.snapValue(from, to, t);
        glass.setIndicatorPosition(pillPos);
        updateCellScales();
      }
    });
    snapAnim.start();
  }

  private void animatePillScale(final float target) {
    if (scaleAnim != null) {
      scaleAnim.cancel();
      scaleAnim = null;
    }
    final float from = pillScale;
    if (Math.abs(from - target) < 0.001f) {
      pillScale = target;
      glass.setIndicatorScale(target);
      return;
    }
    scaleAnim = ValueAnimator.ofFloat(from, target);
    scaleAnim.setDuration(TabBarMath.GRAB_MS);
    scaleAnim.setInterpolator(new DecelerateInterpolator());
    scaleAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      @Override
      public void onAnimationUpdate(ValueAnimator a) {
        pillScale = ((Float) a.getAnimatedValue()).floatValue();
        glass.setIndicatorScale(pillScale);
      }
    });
    scaleAnim.start();
  }

  @Override
  protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    cancelSnap();
    if (scaleAnim != null) {
      scaleAnim.cancel();
      scaleAnim = null;
    }
  }

  // ---------------------------------------------------------------- state → views

  private void updateColors() {
    for (int i = 0; i < count; i++) {
      boolean selected = i == selectedIndex;
      int tint = selected ? colorSelectedFg : colorUnselected;
      iconViews[i].setImageTintList(ColorStateList.valueOf(tint));
      labelViews[i].setTextColor(tint);
      labelViews[i].setTypeface(Views.medium());
      cells[i].setContentDescription(labels[i] + (selected ? " 탭 (선택됨)" : " 탭"));
      cells[i].setSelected(selected);
    }
    invalidate();
  }

  private void updateCellScales() {
    for (int i = 0; i < count; i++) {
      float s = dragging ? TabBarMath.elasticScale(pillPos, i) : 1f;
      cells[i].setScaleX(s);
      cells[i].setScaleY(s);
    }
  }
}
