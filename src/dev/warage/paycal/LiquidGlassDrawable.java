// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;

/**
 * PayCal v0.4.2 — <b>solid, 0% gradient glass surface</b> for cards, dialogs and the floating
 * crystal capsule tab bar.
 *
 * <p><b>Cards · dialogs (background layer, 0% gradient):</b> one solid neutral fill
 * ({@code #F5F6F8} light / {@code #141414} dark) plus a 1dp solid hairline
 * ({@code #E8EAED} / {@code #262626}). No shader is ever created for these surfaces. Dialogs are
 * always opaque ({@code DIALOG_PERCENT = 0}).
 *
 * <p><b>Floating tab capsule ({@link #STYLE_CAPSULE}) — v0.4.2 clear crystal glass:</b>
 * <ul>
 *   <li>no {@code RenderEffect} / backdrop blur — content behind the bar stays sharp;</li>
 *   <li>outer capsule: low-alpha clear glass ({@link UiTokens#crystalCapsuleAlpha}) with a
 *       {@code 1.5dp} white <b>specular rim</b> and a top <b>lens highlight</b> — the only place in
 *       the app that uses an alpha {@link LinearGradient}, confined to the rim/lens paints;</li>
 *   <li>sliding selection pill (radius 24dp = outer 28 − padding 4): <b>translucent glass</b>, not
 *       an opaque inverted pill — light = faint ink glass {@code rgba(0,0,0,0.09~0.14)} + white rim,
 *       dark = brighter crystal {@code rgba(255,255,255,0.18~0.26)} + white rim + top lens;</li>
 *   <li>selected tab icon/label ink: light {@code #111111} / dark {@code #FFFFFF}
 *       ({@link UiTokens#selectedTabInk}); unselected labels use the muted text tone;</li>
 *   <li>magnify-on-grab via {@link #setIndicatorScale(float)} (1.07× in 1.06–1.08).</li>
 * </ul>
 *
 * <p>Safe on API 28–35: no RenderEffect / BlurMaskFilter / shadow layer. {@link #onDraw}
 * allocates nothing: Paints, RectFs and Paths are created in the constructor / onBoundsChange.
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  /** Concentric radii — the same values as {@link UiTokens}. */
  public static final int CAPSULE_RADIUS_DP = UiTokens.TAB_OUTER_RADIUS_DP;
  public static final int CAPSULE_PADDING_DP = UiTokens.TAB_PADDING_DP;
  public static final int INNER_PILL_RADIUS_DP = UiTokens.TAB_PILL_RADIUS_DP;

  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  /** Live card/capsule surfaces so the Settings transparency sliders repaint them in real time. */
  private static final ArrayList<WeakReference<LiquidGlassDrawable>> LIVE = new ArrayList<>();

  private final float density;
  private final int style;
  private final boolean dark;
  private final float borderWidth;
  private final float indicatorPad;
  private final float rimWidth;
  private final float pillRimWidth;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  // v0.4.2 clear crystal highlights — capsule only (never cards, dialogs or the background).
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorLensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();
  private final Path glassPath = new Path();
  private final Path pillPath = new Path();
  /** v0.4.4 boundary safety: 재사용 스크래치(1.07배 알약을 캡슐 안으로 자를 때 · onDraw에서 할당 없음). */
  private final float[] pillScratch = new float[4];

  // Flat palette (cards/dialogs use only fillRgb + borderColor; capsule adds specular rim/lens).
  private final int fillRgb;
  private final int borderColor;
  private final int capsuleBorder;
  private final int pillBorder;
  private final int rimTop;
  private final int rimMid;
  private final int rimBottom;
  private final int lensTop;
  private final int pillRimTop;
  private final int pillRimMid;
  private final int pillRimBottom;
  private final int pillLensTop;

  private int percent;
  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private float indicatorScale = 1f;
  private ValueAnimator indicatorAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density, int percent) {
    this.density = density;
    this.style = style;
    this.dark = dark;
    this.percent = GlassOpacity.clamp(percent);
    this.borderWidth = Math.max(1f, dp(1f));
    this.indicatorPad = dp(CAPSULE_PADDING_DP);
    this.rimWidth = Math.max(1f, dp(UiTokens.SPECULAR_RIM_DP));
    this.pillRimWidth = Math.max(1f, dp(UiTokens.PILL_RIM_DP));

    fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;
    borderColor = UiTokens.hairline(dark);

    if (dark) {
      // White glass tint over the pure #000000 canvas; the white rim/lens carry the shape.
      capsuleBorder = 0x59E7EBF0;
      pillBorder = 0xCCFFFFFF;
      rimTop = 0xB3FFFFFF;
      rimMid = 0x1FFFFFFF;
      rimBottom = 0x59FFFFFF;
      lensTop = 0x40FFFFFF;
      pillRimTop = 0xFFFFFFFF;
      pillRimMid = 0x40FFFFFF;
      pillRimBottom = 0xCCFFFFFF;
      pillLensTop = 0x80FFFFFF;
    } else {
      // White glass tint over the pure #FFFFFF canvas; the crisp border + rim + dark glass pill read.
      capsuleBorder = 0x3D14202C;
      pillBorder = 0xB3FFFFFF;
      rimTop = 0xD9FFFFFF;
      rimMid = 0x1AFFFFFF;
      rimBottom = 0x80FFFFFF;
      lensTop = 0x59FFFFFF;
      pillRimTop = 0xCCFFFFFF;
      pillRimMid = 0x22FFFFFF;
      pillRimBottom = 0x99FFFFFF;
      pillLensTop = 0x66FFFFFF;
    }

    fillPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    borderPaint.setColor(borderColor);
    indicatorPaint.setStyle(Paint.Style.FILL);
    indicatorBorderPaint.setStyle(Paint.Style.STROKE);
    indicatorBorderPaint.setStrokeWidth(borderWidth);
    indicatorBorderPaint.setColor(pillBorder);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(rimWidth);
    lensPaint.setStyle(Paint.Style.FILL);
    indicatorRimPaint.setStyle(Paint.Style.STROKE);
    indicatorRimPaint.setStrokeWidth(pillRimWidth);
    indicatorLensPaint.setStyle(Paint.Style.FILL);

    indicatorPos = -1f;
    updateFill();
    applyAlphaColors();
    LIVE.add(new WeakReference<>(this));
    if (LIVE.size() > 96) pruneLive();
  }

  /** Card surface: solid neutral surface + 1dp hairline, 24dp corners (card transparency channel). */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_CARD, density(c), currentCardPercent(c));
  }

  /** Floating bottom tab capsule (28dp radius) with a translucent 24dp crystal selection pill. */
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

  /** Repaints only the dock (capsule) surface immediately while the dock slider moves. */
  public static void previewDockTransparency(int percent) {
    previewTransparency(percent, true);
  }

  /** Repaints only the card surfaces immediately while the card slider moves. */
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

  /** True only for the floating capsule tab bar that carries the specular rim/lens highlights. */
  public boolean hasSpecularHighlights() {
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
    updateFill();
    invalidateSelf();
  }

  /** Selected tab label/icon ink (light #111111 / dark #FFFFFF). */
  public static int selectedTabTextColor(boolean dark) {
    return UiTokens.selectedTabInk(dark);
  }

  /**
   * Recomputes the fill colours for the current transparency — no allocation, no shader here.
   * Cards/dialogs keep the solid GlassOpacity fill; the capsule uses the crystal glass alpha
   * range ({@link UiTokens#crystalCapsuleAlpha}, {@link UiTokens#crystalPillAlpha}).
   */
  private void updateFill() {
    if (style == STYLE_CAPSULE) {
      int capA = UiTokens.crystalCapsuleAlpha(dark, percent);
      int pillA = UiTokens.crystalPillAlpha(dark, percent);
      // v0.4.5 (PadCTS v1.2.8·PadGuard v0.2.5 교차 패치): Drawable 알파는 유리 농도(퍼센트 알파)를
      // 덮어쓰지 않고 배수로만 조절한다 — 예전 setAlpha()는 Paint.setAlpha(alpha)를 모든 페인트에 불러
      // 반투명 유리(0x14~0x34)를 불투명(255)으로 바꿔 버렸다.
      if (alpha < 255) {
        capA = UiTokens.scaleAlpha(capA, alpha);
        pillA = UiTokens.scaleAlpha(pillA, alpha);
      }
      fillPaint.setColor((capA << 24) | UiTokens.crystalCapsuleRgb(dark));
      indicatorPaint.setColor((pillA << 24) | UiTokens.crystalPillRgb(dark));
    } else {
      int fillAlpha = GlassOpacity.fillAlpha(style, percent);
      if (alpha < 255) fillAlpha = UiTokens.scaleAlpha(fillAlpha, alpha);
      fillPaint.setColor(withAlpha(fillRgb, fillAlpha));
      indicatorPaint.setColor(withAlpha(fillRgb, UiTokens.scaleAlpha(255, alpha)));
    }
  }

  /** v0.4.5: 색의 자체 알파에 Drawable 알파(alpha)를 배수로 곱한다. */
  private int scaleColor(int argb) {
    return (UiTokens.scaleAlpha((argb >>> 24) & 0xFF, alpha) << 24) | (argb & 0x00FFFFFF);
  }

  /**
   * v0.4.5: 테두리와 캡슐 스펙큘러 림·렌즈 그라데이션 색을 alpha 배수로 다시 계산한다.
   * setAlpha(255)이면 원래 반투명 유리 색 그대로다.
   */
  private void applyAlphaColors() {
    borderPaint.setColor(scaleColor(style == STYLE_CAPSULE ? capsuleBorder : borderColor));
    indicatorBorderPaint.setColor(scaleColor(pillBorder));
    if (style == STYLE_CAPSULE) buildCapsuleHighlights();
  }

  /**
   * Builds the alpha LinearGradients of the capsule's iPhone UIGlassEffect highlight (specular rim
   * + top lens sheen). Called only for {@link #STYLE_CAPSULE} from onBoundsChange — cards, dialogs
   * and the background never create a shader.
   */
  private void buildCapsuleHighlights() {
    float l = glass.left, t = glass.top, r = glass.right, b = glass.bottom;
    rimPaint.setShader(
        new LinearGradient(
            l, t, r, b,
            new int[] {scaleColor(rimTop), scaleColor(rimMid), scaleColor(rimBottom)},
            new float[] {0f, 0.45f, 1f},
            Shader.TileMode.CLAMP));
    float lensBottom = t + glass.height() * 0.45f;
    lensPaint.setShader(
        new LinearGradient(
            0f, t, 0f, lensBottom,
            new int[] {scaleColor(lensTop), 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
    float pt = t + indicatorPad;
    float pb = b - indicatorPad;
    indicatorRimPaint.setShader(
        new LinearGradient(
            l, pt, r, pb,
            new int[] {scaleColor(pillRimTop), scaleColor(pillRimMid), scaleColor(pillRimBottom)},
            new float[] {0f, 0.45f, 1f},
            Shader.TileMode.CLAMP));
    float pillLensBottom = pt + (pb - pt) * 0.48f;
    indicatorLensPaint.setShader(
        new LinearGradient(
            0f, pt, 0f, pillLensBottom,
            new int[] {scaleColor(pillLensTop), 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
  }

  private float dp(float v) {
    return v * density;
  }

  private static float density(Context c) {
    return c.getResources().getDisplayMetrics().density;
  }

  private static int withAlpha(int rgb, int alphaValue) {
    return (Math.max(0, Math.min(255, alphaValue)) << 24) | (rgb & 0x00FFFFFF);
  }

  // ---------------------------------------------------------------- sliding indicator

  /**
   * Moves the selection pill to {@code index} of {@code count} slots. With {@code animate} the pill
   * glides from its current position over {@link #INDICATOR_MS} ms.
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

  /** Live float pill position (slot units 0 … count−1) while drag-to-select is moving. */
  public void setIndicatorPosition(float position) {
    if (indicatorCount <= 0) return;
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    float clamped = Math.max(0f, Math.min(indicatorCount - 1, position));
    if (clamped == indicatorPos) return;
    indicatorPos = clamped;
    invalidateSelf();
  }

  /** Magnify-on-grab scale of the selection pill (1.0 at rest, 1.06–1.08 while grabbed). */
  public void setIndicatorScale(float scale) {
    float s = Math.max(1f, Math.min(TabBarMath.GRAB_SCALE_MAX, scale));
    if (Math.abs(s - indicatorScale) < 0.0005f) return;
    indicatorScale = s;
    invalidateSelf();
  }

  /** Current scale applied to the selection pill (for tests / callers). */
  public float indicatorScale() {
    return indicatorScale;
  }

  /** Current indicator slot index (target while animating). */
  public int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation or mid-drag) indicator position in slot units. */
  public float indicatorPosition() {
    return indicatorPos;
  }

  @Override
  protected void onBoundsChange(android.graphics.Rect bounds) {
    super.onBoundsChange(bounds);
    glass.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
    float r;
    if (style == STYLE_CAPSULE) {
      r = dp(CAPSULE_RADIUS_DP);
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
    if (style == STYLE_CAPSULE) {
      buildCapsuleHighlights();
    } else {
      // Cards, dialogs and the app background stay 100 % gradient-free.
      rimPaint.setShader(null);
      lensPaint.setShader(null);
      indicatorRimPaint.setShader(null);
      indicatorLensPaint.setShader(null);
    }
    updateFill();
    applyAlphaColors();
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, RectF and Path is created in the constructor /
  // onBoundsChange; fill colours are recomputed in updateFill().
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;
    boolean crystal =
        style == STYLE_CAPSULE
            && UiTokens.crystalTier(canvas.isHardwareAccelerated()) == UiTokens.GLASS_CRYSTAL;

    // 1) Solid fill — card/dialog surface or low-alpha clear capsule glass (no blur).
    canvas.drawRoundRect(glass, radius, radius, fillPaint);

    // 2) 1dp glass hairline border, inset by half a stroke so it stays inside the glass.
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    float br = Math.max(0f, radius - half);
    canvas.drawRoundRect(tmp, br, br, borderPaint);

    // 3) Floating capsule only — iPhone UIGlassEffect: crisp white specular rim around the outer
    //    edge and a subtle top lens highlight inside the glass (alpha gradients confined to the
    //    rim/lens paints of the tab bar; cards, dialogs and the background have none).
    if (crystal) {
      float rh = rimWidth / 2f;
      tmp.set(glass.left + rh, glass.top + rh, glass.right - rh, glass.bottom - rh);
      float rr = Math.max(0f, radius - rh);
      canvas.drawRoundRect(tmp, rr, rr, rimPaint);
      canvas.save();
      canvas.clipPath(glassPath);
      canvas.drawRoundRect(glass, radius, radius, lensPaint);
      canvas.restore();
    }

    // 4) Sliding selection pill (capsule only): translucent crystal glass, never opaque ink.
    //    Inner radius = outer 28 − padding 4 = 24 dp (concentric), scaled around its centre.
    if (indicatorCount > 1 && indicatorPos >= 0f) {
      float usable = glass.width() - indicatorPad * 2f;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = glass.left + indicatorPad + indicatorPos * slotW;
        float right = left + slotW;
        if (right > left) {
          indicator.set(left, glass.top + indicatorPad, right, glass.bottom - indicatorPad);
          if (indicatorScale != 1f) {
            float cx = indicator.centerX();
            float cy = indicator.centerY();
            float hw = indicator.width() * indicatorScale / 2f;
            float hh = indicator.height() * indicatorScale / 2f;
            indicator.set(cx - hw, cy - hh, cx + hw, cy + hh);
            // v0.4.4 boundary safety: the magnified pill never leaves the capsule glass.
            pillScratch[0] = indicator.left;
            pillScratch[1] = indicator.top;
            pillScratch[2] = indicator.right;
            pillScratch[3] = indicator.bottom;
            TabBarMath.scaleRectInside(pillScratch, 1f, glass.left, glass.top, glass.right, glass.bottom);
            indicator.set(pillScratch[0], pillScratch[1], pillScratch[2], pillScratch[3]);
          }
          float ir =
              Math.min(indicator.height() / 2f, dp(INNER_PILL_RADIUS_DP * indicatorScale));
          // Translucent glass pill + 1dp edge + specular rim + top lens highlight.
          canvas.drawRoundRect(indicator, ir, ir, indicatorPaint);
          float ih = indicatorBorderPaint.getStrokeWidth() / 2f;
          tmp.set(
              indicator.left + ih,
              indicator.top + ih,
              indicator.right - ih,
              indicator.bottom - ih);
          canvas.drawRoundRect(
              tmp, Math.max(0f, ir - ih), Math.max(0f, ir - ih), indicatorBorderPaint);
          if (crystal) {
            float prh = pillRimWidth / 2f;
            tmp.set(
                indicator.left + prh,
                indicator.top + prh,
                indicator.right - prh,
                indicator.bottom - prh);
            float prr = Math.max(0f, ir - prh);
            canvas.drawRoundRect(tmp, prr, prr, indicatorRimPaint);
            pillPath.reset();
            pillPath.addRoundRect(indicator, ir, ir, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(pillPath);
            canvas.drawRoundRect(indicator, ir, ir, indicatorLensPaint);
            canvas.restore();
          }
        }
      }
    }
  }

  @Override
  public void setAlpha(int value) {
    int a = Math.max(0, Math.min(255, value));
    if (a == alpha) return;
    alpha = a;
    // v0.4.5: Paint.setAlpha로 덮어쓰지 않고 유리 알파에 배수로 적용한다(255로 되돌리면 원래 반투명).
    updateFill();
    applyAlphaColors();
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
    indicatorBorderPaint.setColorFilter(cf);
    rimPaint.setColorFilter(cf);
    lensPaint.setColorFilter(cf);
    indicatorRimPaint.setColorFilter(cf);
    indicatorLensPaint.setColorFilter(cf);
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
