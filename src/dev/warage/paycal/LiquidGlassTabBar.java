// SPDX-License-Identifier: GPL-3.0-only
// PayCal — v0.4.1 native Android Liquid Glass floating tab bar (pure Android Java, no new deps).
package dev.warage.paycal;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * PayCal v0.4.1 — <b>native Android Liquid Glass floating tab bar</b> (orderly rewrite of the
 * {@code rn-liquid-glass-bottom-tabs} interaction in pure Android Java, zero new dependencies,
 * zero new permissions).
 *
 * <h3>Shape — concentric radius formula</h3>
 * <ul>
 *   <li>Floating capsule: {@code marginHorizontal 18dp}, {@code marginBottom 14dp(+ nav inset)},
 *       height {@code 56dp}, outer radius {@code 28dp}, inner padding {@code 4dp}.</li>
 *   <li>Sliding selection pill: radius {@code 24dp = 28 − 4} ({@link UiTokens#concentric}).</li>
 *   <li>Solid inverted accent pill (black on light, white on dark) — the single accent of the app.</li>
 * </ul>
 *
 * <h3>Drag interaction ({@link #onTouchEvent})</h3>
 * <ul>
 *   <li>Pressing the bar scales the pill to {@link TabBarMath#GRAB_SCALE} (1.05, inside 1.04~1.06).</li>
 *   <li>Dragging left/right moves the pill continuously with the finger
 *       ({@link TabBarMath#dragPosition}); tabs passing under the pill react elastically
 *       ({@link TabBarMath#elasticScale}).</li>
 *   <li>Releasing snaps to the nearest tab with a decelerating spring
 *       ({@link TabBarMath#snapValue}) and selects it; a plain tap switches immediately.</li>
 * </ul>
 *
 * <h3>Glass — 0% gradient, 3-tier fallback</h3>
 * <ul>
 *   <li><b>Tier 2</b> (API 31+, hardware, backdrop): the RenderEffect backdrop blur is supplied by
 *       the {@link GlassDock} wrapper behind this bar; the glass layer is a low-alpha solid fill.</li>
 *   <li><b>Tier 1</b> (hardware, no blur API): low-alpha <b>solid</b> fill + 1dp hairline — never a
 *       shader or gradient.</li>
 *   <li><b>Tier 0</b> (software rendering): opaque solid surface fill + 1dp hairline.</li>
 * </ul>
 * Every tier draws the same 1dp frosted hairline ({@code #E8EAED} light / {@code #262626} dark)
 * over the pure {@code #FFFFFF}/{@code #000000} canvas, and no code path can crash on older APIs
 * ({@link Build.VERSION#SDK_INT} check inside {@link UiTokens#glassTier}).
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
  private final int pillRadiusPx;

  private final PillDrawable pillDrawable = new PillDrawable();
  private final LinearLayout[] cells;
  private final ImageView[] iconViews;
  private final TextView[] labelViews;

  private final int colorSelectedFg;
  private final int colorUnselected;
  private final int colorPill;
  private final int colorHairline;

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
    this.pillRadiusPx = dp(UiTokens.tabPillRadiusDp()); // 28 − 4 = 24dp concentric
    this.colorSelectedFg = c.getColor(R.color.op_on_primary);
    this.colorUnselected = c.getColor(R.color.op_text_muted);
    this.colorPill = c.getColor(R.color.op_primary); // inverted solid ink accent
    this.colorHairline = UiTokens.hairline(dark);
    this.touchSlop = Math.max(1, android.view.ViewConfiguration.get(c).getScaledTouchSlop());

    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_VERTICAL);
    setClipChildren(false);
    setClipToPadding(false);
    setWillNotDraw(false);
    setClickable(true);
    setFocusable(true);
    setFocusableInTouchMode(false);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    setBackground(pillDrawable);
    // Floating bar elevation: the only 4dp elevation in the app (cards stay 0dp + hairline).
    if (Build.VERSION.SDK_INT >= 21) {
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
    }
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

    selectedIndex = count == 0 ? 0 : Math.max(0, Math.min(count - 1, initialIndex));
    pillPos = selectedIndex;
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

  /** Current pill scale (1.0 idle, 1.05 while grabbed). */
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
      updateCellScales();
      pillDrawable.invalidateSelf();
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
    if (changed && listener != null) listener.onTabSelected(target);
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
        animatePillScale(TabBarMath.grabScale(true));
        updateCellScales();
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      case MotionEvent.ACTION_MOVE: {
        float x = ev.getX();
        float dx = x - downX;
        float dy = ev.getY() - downY;
        if (!dragging && TabBarMath.exceedsSlop(downX, x, touchSlop)
            && Math.abs(dx) >= Math.abs(dy)) {
          dragging = true;
          performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
        }
        if (dragging) {
          float next = TabBarMath.dragPosition(x, getWidth(), count, padPx);
          if (next != pillPos) {
            pillPos = next;
            updateCellScales();
            pillDrawable.invalidateSelf();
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
        } else {
          target = TabBarMath.indexAtX(ev.getX(), getWidth(), count, padPx);
        }
        dragging = false;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        boolean changed = target != selectedIndex;
        selectedIndex = target;
        updateColors();
        animateSnapTo(target);
        if (changed && listener != null) listener.onTabSelected(target);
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
      updateCellScales();
      pillDrawable.invalidateSelf();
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
        updateCellScales();
        pillDrawable.invalidateSelf();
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
      pillDrawable.invalidateSelf();
      return;
    }
    scaleAnim = ValueAnimator.ofFloat(from, target);
    scaleAnim.setDuration(TabBarMath.GRAB_MS);
    scaleAnim.setInterpolator(new DecelerateInterpolator());
    scaleAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      @Override
      public void onAnimationUpdate(ValueAnimator a) {
        pillScale = ((Float) a.getAnimatedValue()).floatValue();
        pillDrawable.invalidateSelf();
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

  // ---------------------------------------------------------------- glass + pill drawable

  /**
   * Single-pass drawable behind the tab cells: solid translucent glass capsule (0% gradient) +
   * 1dp hairline + solid inverted sliding pill whose radius is the concentric 24dp and whose
   * scale follows the grab state (1.04~1.06).
   */
  private final class PillDrawable extends Drawable {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hairlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path capsulePath = new Path();
    private final int strokeWidth;

    PillDrawable() {
      fillPaint.setStyle(Paint.Style.FILL);
      hairlinePaint.setStyle(Paint.Style.STROKE);
      strokeWidth = Math.max(1, Math.round(density));
      hairlinePaint.setStrokeWidth(strokeWidth);
      hairlinePaint.setColor(colorHairline);
      pillPaint.setStyle(Paint.Style.FILL);
      pillPaint.setColor(colorPill);
    }

    @Override
    public void draw(Canvas canvas) {
      Rect b = getBounds();
      float w = b.width();
      float h = b.height();
      if (w <= 0f || h <= 0f || count == 0) return;
      float r = Math.min(outerRadiusPx, h / 2f);

      // Glass tier: 2 = RenderEffect backdrop blur (GlassDock), 1 = translucent solid, 0 = opaque solid.
      int tier = UiTokens.glassTier(
          Build.VERSION.SDK_INT, isHardwareAccelerated(), true);
      fillPaint.setColor(UiTokens.glassFillColor(dark, tier));
      rect.set(0f, 0f, w, h);
      canvas.drawRoundRect(rect, r, r, fillPaint);

      // 1dp frosted hairline (single border — no double/triple nested boxes).
      float half = hairlinePaint.getStrokeWidth() / 2f;
      rect.set(half, half, w - half, h - half);
      capsulePath.reset();
      capsulePath.addRoundRect(rect, Math.max(0f, r - half), Math.max(0f, r - half),
          Path.Direction.CW);
      canvas.drawPath(capsulePath, hairlinePaint);

      // Sliding selection pill — concentric radius 24dp (= outer 28 − padding 4).
      float left = TabBarMath.pillLeft(pillPos, (int) w, count, padPx);
      float right = TabBarMath.pillRight(pillPos, (int) w, count, padPx);
      float top = padPx;
      float bottom = h - padPx;
      if (right > left && bottom > top) {
        float cx = (left + right) / 2f;
        float cy = (top + bottom) / 2f;
        float halfW = (right - left) / 2f * pillScale;
        float halfH = (bottom - top) / 2f * pillScale;
        float pr = Math.min(pillRadiusPx * pillScale, Math.min(halfW, halfH));
        rect.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
        canvas.drawRoundRect(rect, pr, pr, pillPaint);
      }
    }

    @Override
    public void setAlpha(int alpha) {
      fillPaint.setAlpha(alpha);
      hairlinePaint.setAlpha(alpha);
      pillPaint.setAlpha(alpha);
      invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      fillPaint.setColorFilter(cf);
      hairlinePaint.setColorFilter(cf);
      pillPaint.setColorFilter(cf);
      invalidateSelf();
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

}
