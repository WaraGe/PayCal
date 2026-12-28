// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 순수 무채색 배경 팔레트 규칙(순수 Java) + res/values 색과의 일치 검증용 상수.
package dev.warage.paycal;

/**
 * PayCal v0.4.1의 배경 원칙: 라이트/다크 모두 <b>순수 단색 무채색 캔버스</b>만 쓴다(그라데이션·오브·색조 배경 금지).
 *
 * <ul>
 *   <li>라이트 캔버스: {@code #FFFFFF}, 표면 {@code #F5F6F8}, 헤어라인 {@code #E8EAED}
 *   <li>다크 캔버스: {@code #000000}, 표면 {@code #141414}, 헤어라인 {@code #262626}
 * </ul>
 *
 * 값은 res/values/colors.xml, res/values-night/colors.xml의 op_background·op_surface·op_outline과 같아야 하며,
 * JVM 테스트가 UiTokens·리소스와 함께 검사한다.
 */
public final class Palette {
  private Palette() {}

  public static final int LIGHT_BG = 0xFFFFFFFF;
  public static final int DARK_BG = 0xFF000000;
  public static final int LIGHT_SURFACE = 0xFFF5F6F8;
  public static final int DARK_SURFACE = 0xFF141414;
  public static final int LIGHT_HAIRLINE = 0xFFE8EAED;
  public static final int DARK_HAIRLINE = 0xFF262626;

  /** 배경으로 허용하는 최대 채널 편차(무채색 판정). #F5F6F8은 편차 3, #0E1014는 편차 6. */
  public static final int MAX_NEUTRAL_SPREAD = 8;

  public static boolean isOpaque(int argb) {
    return ((argb >>> 24) & 0xff) == 0xff;
  }

  public static int spread(int argb) {
    int r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
    int max = Math.max(r, Math.max(g, b));
    int min = Math.min(r, Math.min(g, b));
    return max - min;
  }

  /** 단색(알파 255)이면서 무채색에 가까운 배경인지. */
  public static boolean isNeutralBackground(int argb) {
    return isOpaque(argb) && spread(argb) <= MAX_NEUTRAL_SPREAD;
  }

  public static String toHex(int argb) {
    return String.format(java.util.Locale.ROOT, "#%08X", argb);
  }

  // ---------------------------------------------------------------- WCAG contrast (v0.0.3)

  private static double channel(int v) {
    double s = v / 255.0;
    return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
  }

  /** WCAG 2.x 상대 휘도(0=검정, 1=흰색). 색의 알파는 무시한다. */
  public static double relativeLuminance(int argb) {
    int r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
    return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
  }

  /** WCAG 2.x 명도 대비 비율(1.0 ~ 21.0). 보통 본문 글자 AA 기준은 4.5:1 이상이다. */
  public static double contrastRatio(int a, int b) {
    double la = relativeLuminance(a);
    double lb = relativeLuminance(b);
    double hi = Math.max(la, lb);
    double lo = Math.min(la, lb);
    return (hi + 0.05) / (lo + 0.05);
  }
}
