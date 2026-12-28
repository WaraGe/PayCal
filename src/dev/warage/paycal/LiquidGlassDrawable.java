// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;

/**
 * PayCal v0.4.1 — <b>solid, 0% gradient glass surface</b> for cards, dialogs and the legacy
 * capsule (the floating bottom bar itself is now {@link LiquidGlassTabBar}).
 *
 * <p>v0.4.1 UI/UX overhaul: every gradient shader from the earlier glass releases is removed.
 * Every surface is a single opaque/semi-transparent <b>solid</b> neutral fill plus a 1dp
 * <b>solid</b> hairline:
 * <ul>
 *   <li>light: surface {@code #F5F6F8}, hairline {@code #E8EAED} on the pure {@code #FFFFFF} canvas</li>
 *   <li>dark: surface {@code #141414}, hairline {@code #262626} on the pure {@code #000000} canvas</li>
 *   <li>card radius {@code 24dp}, dialog radius {@code 28dp}, capsule/pill concentric
 *       {@code 28dp − 4dp = 24dp} ({@link UiTokens})</li>
 *   <li>elevation: flat (0dp + hairline) — the only 4dp elevation is the floating tab bar</li>
 * </ul>
 *
 * <p>The transparency sliders ({@link GlassOpacity}) still work: 0% is fully opaque, 100% is a
 * clear glass outline (fill alpha 0, hairline stays). Pop-ups/dialogs are always opaque
 * ({@link GlassOpacity#DIALOG_PERCENT} = 0) and are never slider preview targets.
 *
 * <p>Safe fallback on API 28–35: no RenderEffect / BlurMaskFilter / RenderNode is used here, so it
 * renders identically from Android 9 to Android 15 in dark and light themes.
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  /**
   * Live surfaces so the Settings transparency sliders can repaint every visible glass layer in
   * real time while dragging. Weak references only: a discarded screen's drawables are collected.
   */
  private static final ArrayList<WeakReference<LiquidGlassDrawable>> LIVE = new ArrayList<>();

  private final float density;
  private final int style;
  private final boolean dark;
  private final float borderWidth;
  private final float indicatorPad;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();
  private final Path glassPath = new Path();

  // Solid palette (no gradients, no shader programs).
  private final int fillRgb;
  private final int borderColor;
  private final int indicatorFill;

  private int percent;
  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private ValueAnimator indicatorAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density, int percent) {
    this.density = density;
    this.style = style;
    this.dark = dark;
    this.percent = GlassOpacity.clamp(percent);
    this.borderWidth = Math.max(1f, dp(1f));
    this.indicatorPad = dp(UiTokens.TAB_PADDING_DP);

    fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;
    borderColor = UiTokens.hairline(dark);
    // Single monochrome accent pill: inverted solid ink (black on light, white on dark).
    indicatorFill = dark ? 0xFFF5F6F8 : 0xFF111418;

    fillPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    borderPaint.setColor(borderColor);
    indicatorPaint.setStyle(Paint.Style.FILL);
    indicatorPaint.setColor(indicatorFill);

    indicatorPos = -1f;
    LIVE.add(new WeakReference<>(this));
    if (LIVE.size() > 96) pruneLive();
  }

  /** Card surface: solid neutral surface + 1dp hairline, 24dp corners (card transparency channel). */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_CARD, density(c), currentCardPercent(c));
  }

  /** Floating bottom navigation capsule (legacy API — the v0.4.1 bar is {@link LiquidGlassTabBar}). */
  public static LiquidGlassDrawable capsule(Context c, int initialIndex, int count) {
    LiquidGlassDrawable d =
        new LiquidGlassDrawable(
            ThemePreference.dark(c), STYLE_CAPSULE, density(c), currentDockPercent(c));
    d.indicatorCount = Math.max(0, count);
    d.indicatorIndex = initialIndex;
    d.indicatorPos = initialIndex;
    return d;
  }

  /**
   * Pop-up dialog surface: always a solid opaque high-contrast surface (no gradients), excluded
   * from both transparency sliders — see {@link GlassOpacity#DIALOG_PERCENT}.
   */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT);
  }

  // ---------------------------------------------------------------- transparency preferences

  private static Map<String, ?> uiPrefs(Context c) {
    SharedPreferences p =
        c.getApplicationContext().getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
    return p.getAll();
  }

  private static String text(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static String preset(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v instanceof String ? (String) v : null;
  }

  /** Reads the saved dock transparency 0–100 % (migrating the v1.2 single slider / v1.1 preset). */
  public static int currentDockPercent(Context c) {
    Map<String, ?> all = uiPrefs(c);
    return GlassOpacity.dockFromStored(
        text(all, GlassOpacity.KEY_DOCK),
        text(all, GlassOpacity.LEGACY_KEY),
        preset(all, GlassOpacity.LEGACY_PRESET_KEY));
  }

  /** Reads the saved card transparency 0–100 % (defaults to the readable card value). */
  public static int currentCardPercent(Context c) {
    return GlassOpacity.cardFromStored(text(uiPrefs(c), GlassOpacity.KEY_CARD));
  }

  /** Saves the dock transparency 0–100 % and drops the superseded v1.2 single-slider key. */
  public static void saveDockPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_DOCK, GlassOpacity.clamp(percent))
        .remove(GlassOpacity.LEGACY_KEY)
        .apply();
  }

  /** Saves the card transparency 0–100 %. */
  public static void saveCardPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_CARD, GlassOpacity.clamp(percent))
        .apply();
  }

  /** Repaints only the dock surfaces at {@code percent} immediately while the dock slider is dragged. */
  public static void previewDockTransparency(int percent) {
    previewTransparency(percent, true);
  }

  /** Repaints only the card surfaces at {@code percent} immediately while the card slider is dragged. */
  public static void previewCardTransparency(int percent) {
    previewTransparency(percent, false);
  }

  private static void previewTransparency(int percent, boolean dockChannel) {
    int pct = GlassOpacity.clamp(percent);
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      LiquidGlassDrawable d = LIVE.get(i).get();
      if (d == null || !GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)) continue;
      d.applyPercent(pct);
    }
  }

  /** True when this surface is the floating capsule navigation bar (dock channel). */
  public boolean isCapsule() {
    return style == STYLE_CAPSULE;
  }

  private static void pruneLive() {
    for (int i = LIVE.size() - 1; i >= 0; i--) {
      if (LIVE.get(i).get() == null) LIVE.remove(i);
    }
  }

  /** Current transparency in percent (0..100). */
  public int transparencyPercent() {
    return percent;
  }

  private void applyPercent(int pct) {
    if (!GlassOpacity.followsSlider(style)) return;
    int p = GlassOpacity.clamp(pct);
    if (p == percent) return;
    percent = p;
    applySolidColors();
    invalidateSelf();
  }

  private float dp(float v) {
    return v * density;
  }

  private static float density(Context c) {
    return c.getResources().getDisplayMetrics().density;
  }

  private static int withAlpha(int rgb, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
  }

  private static int scaleAlpha(int color, double scale) {
    int a = (int) Math.round(Color.alpha(color) * scale);
    return (Math.max(0, Math.min(255, a)) << 24) | (color & 0x00FFFFFF);
  }

  // ---------------------------------------------------------------- sliding indicator

  /**
   * Moves the selection indicator to {@code index} of {@code count} slots. With {@code animate}
   * the pill glides from its current position over {@link #INDICATOR_MS} ms (200ms).
   */
  public void setIndicator(int index, int count, boolean animate) {
    if (count <= 0) {
      indicatorCount = 0;
      indicatorPos = -1f;
      return;
    }
    int target = Math.max(0, Math.min(count - 1, index));
    indicatorCount = count;
    indicatorIndex = target;
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    if (!animate || indicatorPos < 0f || indicatorPos == target) {
      indicatorPos = target;
      invalidateSelf();
      return;
    }
    final float from = indicatorPos;
    final float to = target;
    ValueAnimator anim = ValueAnimator.ofFloat(from, to);
    anim.setDuration(INDICATOR_MS);
    anim.setInterpolator(EASE);
    anim.addUpdateListener(
        new ValueAnimator.AnimatorUpdateListener() {
          @Override
          public void onAnimationUpdate(ValueAnimator a) {
            indicatorPos = ((Float) a.getAnimatedValue()).floatValue();
            invalidateSelf();
          }
        });
    indicatorAnim = anim;
    anim.start();
  }

  /** Current indicator slot index (target while animating). */
  public int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation) indicator position in slot units. */
  public float indicatorPosition() {
    return indicatorPos;
  }

  @Override
  protected void onBoundsChange(android.graphics.Rect bounds) {
    super.onBoundsChange(bounds);
    glass.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
    float r;
    if (style == STYLE_CAPSULE) {
      r = glass.height() / 2f;
    } else if (style == STYLE_DIALOG) {
      r = dp(28f);
    } else {
      r = dp(UiTokens.CARD_RADIUS_DP);
    }
    float maxR = Math.min(glass.width(), glass.height()) / 2f;
    if (r > maxR) r = maxR;
    radius = Math.max(0f, r);
    glassPath.reset();
    glassPath.addRoundRect(glass, radius, radius, Path.Direction.CW);
    applySolidColors();
  }

  /** Re-applies the solid fill/border colors for the current transparency (no shaders/gradients). */
  private void applySolidColors() {
    int fillAlpha = GlassOpacity.fillAlpha(style, percent);
    fillPaint.setColor(withAlpha(fillRgb, fillAlpha));
    borderPaint.setColor(borderColor);
    if (style == STYLE_CAPSULE) {
      double ind = GlassOpacity.indicatorFillScale(percent);
      indicatorPaint.setColor(scaleAlpha(indicatorFill, ind));
    } else {
      indicatorPaint.setColor(indicatorFill);
    }
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, RectF and the glass Path is created in the constructor /
  // onBoundsChange / applySolidColors, and the indicator uses the pre-allocated RectF.
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;

    // 1) Solid fill (0% gradient). At 100% transparency the alpha is 0 (clear glass outline).
    canvas.drawRoundRect(glass, radius, radius, fillPaint);

    // 2) 1dp solid hairline border (inset by half a stroke so it stays inside the shape).
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    canvas.drawRoundRect(tmp, Math.max(0f, radius - half), Math.max(0f, radius - half), borderPaint);

    // 3) Sliding selection pill (legacy capsule only): concentric radius 24dp = 28 − 4.
    if (indicatorCount > 1 && indicatorPos >= 0f) {
      float usable = glass.width() - indicatorPad * 2f;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = glass.left + indicatorPad + indicatorPos * slotW;
        float right = glass.left + indicatorPad + (indicatorPos + 1f) * slotW;
        if (right > left) {
          indicator.set(left, glass.top + indicatorPad, right, glass.bottom - indicatorPad);
          float ir =
              Math.min(indicator.height() / 2f, dp(UiTokens.tabPillRadiusDp()));
          canvas.drawRoundRect(indicator, ir, ir, indicatorPaint);
        }
      }
    }
  }

  @Override
  public void setAlpha(int value) {
    alpha = Math.max(0, Math.min(255, value));
    fillPaint.setAlpha(alpha);
    borderPaint.setAlpha(alpha);
    indicatorPaint.setAlpha(alpha);
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return alpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    colorFilter = cf;
    fillPaint.setColorFilter(cf);
    borderPaint.setColorFilter(cf);
    indicatorPaint.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public ColorFilter getColorFilter() {
    return colorFilter;
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
