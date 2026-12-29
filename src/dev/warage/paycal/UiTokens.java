// SPDX-License-Identifier: GPL-3.0-only
// PayCal — v0.4.2 UI/UX design tokens (pure Java, no Android imports).
package dev.warage.paycal;

/**
 * PayCal v0.4.2 — 모노크롬 핀테크 디자인 토큰(순수 Java).
 *
 * <p>순수 {@code #FFFFFF}/{@code #000000} 단색 캔버스 위에 <b>미세한 단색 표면 단차</b>만 쓴다.
 * <ul>
 *   <li>라이트: 캔버스 {@code #FFFFFF} · 표면 {@code #F5F6F8} · 헤어라인 {@code #E8EAED}</li>
 *   <li>다크: 캔버스 {@code #000000} · 표면 {@code #141414} · 헤어라인 {@code #262626}</li>
 * </ul>
 * 앱 배경·카드·다이얼로그는 그라데이션 0%다. 모든 중첩 모서리는 <b>동심원 공식</b>
 * {@code 안쪽 = 바깥 − 패딩}을 따른다(예: 플로팅 탭 바 바깥 28dp − 패딩 4dp = 선택 알약 24dp,
 * 세그먼트 20dp − 4dp = 16dp, 카드 24dp − 12dp = 12dp, 버튼 16dp − 4dp = 12dp).
 *
 * <p><b>v0.4.2 여백 5대 공식</b>:
 * <ol>
 *   <li>여백은 {@code 8 · 16 · 24dp}만 쓴다({@link #isSpacingScale}).</li>
 *   <li>같은 묶음 안은 {@code 8dp}, 묶음·섹션 사이는 {@code 24dp}.</li>
 *   <li>왼쪽 시작선은 {@link #PAGE_SIDE_DP}(넓은 화면 {@link #WIDE_PAGE_SIDE_DP}) 하나로 통일.</li>
 *   <li>버튼 터치 영역은 최소 {@code 48 × 48dp}({@link #MIN_TOUCH_DP}).</li>
 *   <li>인접 버튼 사이는 최소 {@code 8dp}({@link #CONTROL_GAP_DP}).</li>
 * </ol>
 *
 * <p><b>v0.4.2 선명한 크리스탈 유리</b>: 서리 블러({@code RenderEffect})는 쓰지 않는다.
 * 플로팅 탭 바만 아이폰 {@code UIGlassEffect} 감각의 <b>스펙큘러 림 + 상단 렌즈 하이라이트</b>를
 * 갖고, 바깥 캡슐과 선택 알약 모두 <b>반투명 유리</b>다(불투명 반전 알약 없음).
 * 배경·카드·다이얼로그는 지금처럼 단색이며 그라데이션이 없다.
 *
 * <p>Android 의존이 없어 데스크톱 JVM 테스트에서 동심원·토큰·여백 스케일·크리스탈 알파를 검증한다.
 */
public final class UiTokens {
  private UiTokens() {}

  // ---------------------------------------------------------------- canvas / surface / hairline
  /** 순수 라이트 캔버스 — #FFFFFF. */
  public static final int LIGHT_CANVAS = 0xFFFFFFFF;
  /** 순수 다크 캔버스 — #000000. */
  public static final int DARK_CANVAS = 0xFF000000;
  /** 라이트 표면 단차 — 캔버스 위에 얹는 미세한 단색면. */
  public static final int LIGHT_SURFACE = 0xFFF5F6F8;
  /** 다크 표면 단차. */
  public static final int DARK_SURFACE = 0xFF141414;
  /** 라이트 1dp 헤어라인. */
  public static final int LIGHT_HAIRLINE = 0xFFE8EAED;
  /** 다크 1dp 헤어라인. */
  public static final int DARK_HAIRLINE = 0xFF262626;

  // ---------------------------------------------------------------- v0.4.2 spacing scale (8 / 16 / 24 only)
  /** v0.4.2 여백 스케일의 기본 단위 — 여백은 8 · 16 · 24dp만 쓴다. */
  public static final int GRID_DP = 8;
  /** 같은 묶음 안 기본 간격 8dp. */
  public static final int SPACE_8_DP = 8;
  /** 묶음 안 여백·카드 안쪽 여백 16dp. */
  public static final int SPACE_16_DP = 16;
  /** 묶음·섹션 사이 간격 24dp. */
  public static final int SPACE_24_DP = 24;
  /** 화면 좌우 여백 16dp (왼쪽 시작선). */
  public static final int PAGE_SIDE_DP = SPACE_16_DP;
  /** 넓은 화면(≥600dp) 좌우 여백 24dp. */
  public static final int WIDE_PAGE_SIDE_DP = SPACE_24_DP;
  /** 카드 안쪽 좌우 여백 16dp. */
  public static final int CARD_PAD_H_DP = SPACE_16_DP;
  /** 카드 안쪽 위아래 여백 16dp. */
  public static final int CARD_PAD_V_DP = SPACE_16_DP;
  /** 섹션(카드) 사이 간격 24dp. */
  public static final int SECTION_GAP_DP = SPACE_24_DP;
  /** 항목 사이 기본 간격 8dp. */
  public static final int ITEM_GAP_DP = SPACE_8_DP;
  /** 버튼·터치 영역 최소 크기 48dp (48 × 48dp). */
  public static final int MIN_TOUCH_DP = 48;
  /** 인접 버튼 사이 최소 간격 8dp. */
  public static final int CONTROL_GAP_DP = SPACE_8_DP;

  /** 여백 스케일(8 · 16 · 24dp)에 정확히 들어가는 값인지. 0은 여백 없음으로 허용한다. */
  public static boolean isSpacingScale(int dp) {
    return dp == 0 || dp == SPACE_8_DP || dp == SPACE_16_DP || dp == SPACE_24_DP;
  }

  /** 터치 영역이 최소 48 × 48dp를 만족하는지. */
  public static boolean meetsTouchTarget(int widthDp, int heightDp) {
    return widthDp >= MIN_TOUCH_DP && heightDp >= MIN_TOUCH_DP;
  }

  // ---------------------------------------------------------------- concentric radii (dp)
  /** 카드 바깥 모서리 반지름. */
  public static final int CARD_RADIUS_DP = 24;
  /** 카드 안쪽 요소가 가장자리에서 들어오는 동심원 인셋. */
  public static final int CARD_INSET_DP = 12;
  /** 카드 안쪽 요소 반지름 = 24 − 12 = 12. */
  public static final int CARD_INNER_RADIUS_DP = 12;
  /** 버튼 바깥 모서리 반지름. */
  public static final int BUTTON_RADIUS_DP = 16;
  /** 버튼 리플(안쪽) 인셋. */
  public static final int BUTTON_INSET_DP = 4;
  /** 버튼 안쪽 반지름 = 16 − 4 = 12. */
  public static final int BUTTON_INNER_RADIUS_DP = 12;
  /** 세그먼트 컨트롤 바깥 반지름. */
  public static final int SEGMENT_RADIUS_DP = 20;
  /** 세그먼트 안쪽 패딩. */
  public static final int SEGMENT_INSET_DP = 4;
  /** 세그먼트 선택 알약 반지름 = 20 − 4 = 16. */
  public static final int SEGMENT_PILL_RADIUS_DP = 16;
  /** 플로팅 리퀴드 글래스 탭 바 바깥 반지름. */
  public static final int TAB_OUTER_RADIUS_DP = 28;
  /** 탭 바 안쪽 패딩(동심원 공식용 4dp). */
  public static final int TAB_PADDING_DP = 4;
  /** 탭 바 선택 알약 반지름 = 28 − 4 = 24 (동심원 공식). */
  public static final int TAB_PILL_RADIUS_DP = 24;
  /** 탭 바 높이(48dp 알약 + 위아래 4dp 패딩 = 56dp). */
  public static final int TAB_HEIGHT_DP = 56;
  /** 탭 바 좌우 여백 — v0.4.2 여백 스케일 16dp(기존 18dp). */
  public static final int TAB_MARGIN_H_DP = SPACE_16_DP;
  /** 탭 바 아래 여백 — v0.4.2 여백 스케일 16dp(기존 14dp, 시스템 내비게이션 인셋은 별도로 더한다). */
  public static final int TAB_MARGIN_BOTTOM_DP = SPACE_16_DP;
  /** 입력칸·작은 칩 모서리 반지름(카드 안쪽 12dp와 같은 톤). */
  public static final int FIELD_RADIUS_DP = 12;
  /** 탭 페이지 아래 여백 — 플로팅 탭 바(56) + 아래 여백(16) + 그림자·여유. */
  public static final int PAGE_BOTTOM_DP = 136;

  // ---------------------------------------------------------------- typography
  /** v0.4.2 히어로 숫자(예상 실수령액) 크기 38sp — 토스/애플 금융 앱 수준의 초대형 볼드(36~40sp 범위). */
  public static final float HERO_SP = 38f;
  public static final float HERO_MIN_SP = 36f;
  public static final float HERO_MAX_SP = 40f;
  /** 히어로 숫자 자간 −0.02em. */
  public static final float HERO_LETTER_SPACING = -0.02f;
  /** 금액·숫자 고정폭(tabular-nums) 폰트 피처. */
  public static final String TABULAR_FEATURES = "tnum";
  /** 보조 라벨 크기 12~13sp. */
  public static final float META_LABEL_SP = 12f;
  public static final float META_CAPTION_SP = 13f;

  // ---------------------------------------------------------------- elevation (dp)
  /** 플랫 카드·리스트: 그림자 0dp + 1dp 헤어라인. */
  public static final int ELEVATION_FLAT_DP = 0;
  /** 플로팅 탭 바만 4dp(2~4dp) 엘리베이션. */
  public static final int ELEVATION_FLOATING_DP = 4;

  // ---------------------------------------------------------------- v0.4.2 clear crystal glass (no blur)
  /** 하드웨어 가속 — 선명한 반투명 크리스탈 유리(스펙큘러 림 + 렌즈). */
  public static final int GLASS_CRYSTAL = 1;
  /** 하드웨어 가속이 없을 때의 불투명 단색 폴백. */
  public static final int GLASS_OPAQUE_FALLBACK = 0;

  /** 바깥 캡슐 스펙큘러 림 두께 1.5dp. */
  public static final float SPECULAR_RIM_DP = 1.5f;
  /** 선택 알약 스펙큘러 림 두께 1.25dp. */
  public static final float PILL_RIM_DP = 1.25f;
  /** 라이트 바깥 캡슐 흰빛 유리 알파(0..255): 0.22~0.35. */
  public static final int CAPSULE_LIGHT_ALPHA_MIN = 56; // 0.22
  public static final int CAPSULE_LIGHT_ALPHA_MAX = 89; // 0.35
  /** 다크 바깥 캡슐 흰빛 유리 알파: 0.08~0.14. */
  public static final int CAPSULE_DARK_ALPHA_MIN = 20; // 0.08
  public static final int CAPSULE_DARK_ALPHA_MAX = 36; // 0.14
  /** 라이트 선택 알약 검은빛 유리 알파: 0.09~0.14. */
  public static final int PILL_LIGHT_ALPHA_MIN = 23; // 0.09
  public static final int PILL_LIGHT_ALPHA_MAX = 36; // 0.14
  /** 다크 선택 알약 흰빛 유리 알파: 0.18~0.26. */
  public static final int PILL_DARK_ALPHA_MIN = 46; // 0.18
  public static final int PILL_DARK_ALPHA_MAX = 66; // 0.26
  /** 선택 탭 아이콘·글자 잉크: 라이트 #111111 / 다크 #FFFFFF. */
  public static final int SELECTED_INK_LIGHT = 0xFF111111;
  public static final int SELECTED_INK_DARK = 0xFFFFFFFF;

  /**
   * 동심원 모서리 공식: {@code 안쪽 반지름 = max(0, 바깥 반지름 − 패딩)}.
   * 안팎에 같은 반지름을 쓰지 않는다.
   */
  public static int concentric(int outerDp, int paddingDp) {
    if (outerDp <= 0) return 0;
    int pad = Math.max(0, paddingDp);
    return Math.max(0, outerDp - pad);
  }

  /** {@code innerDp}가 바깥·패딩과 동심원인지(outer − padding == inner). */
  public static boolean isConcentric(int outerDp, int paddingDp, int innerDp) {
    return outerDp >= 0 && paddingDp >= 0 && innerDp == concentric(outerDp, paddingDp);
  }

  /** 탭 바 선택 알약 반지름(동심원 28 − 4 = 24). */
  public static int tabPillRadiusDp() {
    return concentric(TAB_OUTER_RADIUS_DP, TAB_PADDING_DP);
  }

  /** 세그먼트 선택 알약 반지름(동심원 20 − 4 = 16). */
  public static int segmentPillRadiusDp() {
    return concentric(SEGMENT_RADIUS_DP, SEGMENT_INSET_DP);
  }

  /** 하드웨어 가속 여부에 따른 유리 단계(블러 없음 — 크리스탈 또는 불투명 폴백). */
  public static int crystalTier(boolean hardwareAccelerated) {
    return hardwareAccelerated ? GLASS_CRYSTAL : GLASS_OPAQUE_FALLBACK;
  }

  /**
   * v0.4.2 바깥 캡슐 반투명 유리 알파(0..255). 투명도 0%에서 최대, 100%에서 최소.
   * 라이트 = 흰빛 0.22~0.35, 다크 = 흰빛 0.08~0.14.
   */
  public static int crystalCapsuleAlpha(boolean dark, int percent) {
    int p = GlassOpacity.clamp(percent);
    int max = dark ? CAPSULE_DARK_ALPHA_MAX : CAPSULE_LIGHT_ALPHA_MAX;
    int min = dark ? CAPSULE_DARK_ALPHA_MIN : CAPSULE_LIGHT_ALPHA_MIN;
    return min + (int) Math.round((max - min) * (1.0 - p / 100.0));
  }

  /**
   * v0.4.2 선택 알약 반투명 유리 알파(0..255). 불투명 반전 알약이 아니라 캡슐보다 한 단계
   * 진하거나 밝은 유리 알약이다. 라이트 = 검은빛 0.09~0.14, 다크 = 흰빛 0.18~0.26.
   */
  public static int crystalPillAlpha(boolean dark, int percent) {
    int p = GlassOpacity.clamp(percent);
    int max = dark ? PILL_DARK_ALPHA_MAX : PILL_LIGHT_ALPHA_MAX;
    int min = dark ? PILL_DARK_ALPHA_MIN : PILL_LIGHT_ALPHA_MIN;
    return min + (int) Math.round((max - min) * (1.0 - p / 100.0));
  }

  /** 바깥 캡슐 유리 색 — 양 테마 모두 흰빛 유리 틴트(알파로 농도 조절). */
  public static int crystalCapsuleRgb(boolean dark) {
    return 0x00FFFFFF;
  }

  /** 선택 알약 유리 색 — 라이트 검은빛 / 다크 흰빛. */
  public static int crystalPillRgb(boolean dark) {
    return dark ? 0x00FFFFFF : 0x00000000;
  }

  /** 선택 탭 아이콘·글자 잉크(라이트 #111111 / 다크 #FFFFFF). */
  public static int selectedTabInk(boolean dark) {
    return dark ? SELECTED_INK_DARK : SELECTED_INK_LIGHT;
  }

  /**
   * v0.4.5 (PadCTS v1.2.8·PadGuard v0.2.5 교차 패치): 8비트 알파에 그리기 가능(Drawable) 알파
   * 배수를 반올림해 곱한다(0~255). {@code LiquidGlassDrawable.setAlpha}가 반투명 유리의 알파를
   * 덮어써 불투명하게 만들지 않고 배수로만 조절하게 한다.
   */
  public static int scaleAlpha(int baseAlpha, int drawableAlpha) {
    int a = Math.max(0, Math.min(255, baseAlpha));
    int f = Math.max(0, Math.min(255, drawableAlpha));
    return (a * f + 127) / 255;
  }

  /** 반투명 색을 불투명 배경 위에 합성한 불투명 RGB (대비 검증용, 순수 Java). */
  public static int compositeOver(int rgbWithAlpha, int opaqueBg) {
    int a = (rgbWithAlpha >>> 24) & 0xFF;
    int fg = rgbWithAlpha & 0x00FFFFFF;
    int bg = opaqueBg & 0x00FFFFFF;
    int r = (((fg >>> 16) & 0xFF) * a + ((bg >>> 16) & 0xFF) * (255 - a)) / 255;
    int g = (((fg >>> 8) & 0xFF) * a + ((bg >>> 8) & 0xFF) * (255 - a)) / 255;
    int b = ((fg & 0xFF) * a + (bg & 0xFF) * (255 - a)) / 255;
    return 0xFF000000 | (r << 16) | (g << 8) | b;
  }

  /** 유리 캡슐 1dp 헤어라인 색. */
  public static int hairline(boolean dark) {
    return dark ? DARK_HAIRLINE : LIGHT_HAIRLINE;
  }

  /** 표면 단차 색(카드·시트). */
  public static int surface(boolean dark) {
    return dark ? DARK_SURFACE : LIGHT_SURFACE;
  }

  /** 캔버스 색. */
  public static int canvas(boolean dark) {
    return dark ? DARK_CANVAS : LIGHT_CANVAS;
  }
}
