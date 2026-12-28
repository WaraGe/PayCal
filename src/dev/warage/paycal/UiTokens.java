// SPDX-License-Identifier: GPL-3.0-only
// PayCal — v0.4.1 UI/UX design tokens (pure Java, no Android imports).
package dev.warage.paycal;

/**
 * PayCal v0.4.1 — 모노크롬 핀테크 디자인 토큰(순수 Java).
 *
 * <p>순수 {@code #FFFFFF}/{@code #000000} 단색 캔버스 위에 <b>미세한 단색 표면 단차</b>만 쓴다.
 * <ul>
 *   <li>라이트: 캔버스 {@code #FFFFFF} · 표면 {@code #F5F6F8} · 헤어라인 {@code #E8EAED}</li>
 *   <li>다크: 캔버스 {@code #000000} · 표면 {@code #141414} · 헤어라인 {@code #262626}</li>
 * </ul>
 * 그라데이션은 0%다. 모든 중첩 모서리는 <b>동심원 공식</b> {@code 안쪽 = 바깥 − 패딩}을 따른다
 * (예: 플로팅 탭 바 바깥 28dp − 패딩 4dp = 선택 알약 24dp, 세그먼트 20dp − 4dp = 16dp,
 * 카드 24dp − 12dp = 12dp, 버튼 16dp − 4dp = 12dp).
 *
 * <p>공간은 4dp 그리드(화면 좌우 20dp · 카드 내부 20/18dp · 섹션 간격 18dp), 히어로 숫자는
 * 32sp Bold + 자간 −0.02em + {@code tnum}(고정폭 숫자)이다. 그림자는 0dp(플랫+헤어라인)와
 * 4dp(플로팅 바) 두 단계만 쓴다.
 *
 * <p>Android 의존이 없어 데스크톱 JVM 테스트에서 동심원·토큰·유리 3단계 폴백을 검증한다.
 */
public final class UiTokens {
  private UiTokens() {}

  // ---------------------------------------------------------------- canvas / surface / hairline
  /** 순수 라이트 캔버스 — v0.4.1부터 #FFFFFF. */
  public static final int LIGHT_CANVAS = 0xFFFFFFFF;
  /** 순수 다크 캔버스 — v0.4.1부터 #000000. */
  public static final int DARK_CANVAS = 0xFF000000;
  /** 라이트 표면 단차 — 캔버스 위에 얹는 미세한 단색면. */
  public static final int LIGHT_SURFACE = 0xFFF5F6F8;
  /** 다크 표면 단차. */
  public static final int DARK_SURFACE = 0xFF141414;
  /** 라이트 1dp 헤어라인. */
  public static final int LIGHT_HAIRLINE = 0xFFE8EAED;
  /** 다크 1dp 헤어라인. */
  public static final int DARK_HAIRLINE = 0xFF262626;

  // ---------------------------------------------------------------- 4dp spacing grid
  public static final int GRID_DP = 4;
  /** 화면 좌우 여백 20dp (18~20dp). */
  public static final int PAGE_SIDE_DP = 20;
  /** 카드 안쪽 좌우 여백 20dp. */
  public static final int CARD_PAD_H_DP = 20;
  /** 카드 안쪽 위아래 여백 20dp (18~20dp, 4dp 그리드). */
  public static final int CARD_PAD_V_DP = 20;
  /** 섹션 사이 간격 20dp (16~20dp, 4dp 그리드). */
  public static final int SECTION_GAP_DP = 20;
  /** 항목 사이 기본 간격 8dp. */
  public static final int ITEM_GAP_DP = 8;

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
  /** 탭 바 안쪽 패딩. */
  public static final int TAB_PADDING_DP = 4;
  /** 탭 바 선택 알약 반지름 = 28 − 4 = 24 (동심원 공식). */
  public static final int TAB_PILL_RADIUS_DP = 24;
  /** 탭 바 높이(48dp 알약 + 위아래 4dp 패딩 = 56dp). */
  public static final int TAB_HEIGHT_DP = 56;
  /** 탭 바 좌우 여백. */
  public static final int TAB_MARGIN_H_DP = 18;
  /** 탭 바 아래 여백(시스템 내비게이션 인셋은 별도로 더한다). */
  public static final int TAB_MARGIN_BOTTOM_DP = 14;
  /** 입력칸·작은 칩 모서리 반지름(카드 안쪽 12dp와 같은 톤). */
  public static final int FIELD_RADIUS_DP = 12;
  /** 탭 페이지 아래 여백 — 플로팅 탭 바(56) + 아래 여백(14) + 그림자·여유. */
  public static final int PAGE_BOTTOM_DP = 136;

  // ---------------------------------------------------------------- typography
  /** 히어로 숫자(예상 실수령액) 크기 32sp (30~34sp 범위). */
  public static final float HERO_SP = 32f;
  public static final float HERO_MIN_SP = 30f;
  public static final float HERO_MAX_SP = 34f;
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

  // ---------------------------------------------------------------- glass 3-tier fallback
  /** API 31+ RenderEffect 배경 블러. */
  public static final int GLASS_BLUR = 2;
  /** 반투명 단색 유리 레이어(블러 없음). */
  public static final int GLASS_TRANSLUCENT = 1;
  /** 하드웨어 가속이 없을 때의 불투명 단색 폴백. */
  public static final int GLASS_OPAQUE_FALLBACK = 0;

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

  /** RenderEffect 블러를 쓸 수 있는 API인지(API 31+). */
  public static boolean supportsRenderEffectBlur(int sdkInt) {
    return sdkInt >= 31;
  }

  /**
   * 유리 3단계 폴백 선택.
   * <ul>
   *   <li>{@link #GLASS_BLUR}: API 31+ · 하드웨어 가속 · 배경 스냅샷 가능 → RenderEffect 블러</li>
   *   <li>{@link #GLASS_TRANSLUCENT}: 하드웨어 가속이지만 블러를 못 씀 → 낮은 알파 단색 레이어 + 헤어라인</li>
   *   <li>{@link #GLASS_OPAQUE_FALLBACK}: 소프트웨어 렌더링 → 표면색 불투명 단색 + 헤어라인</li>
   * </ul>
   */
  public static int glassTier(int sdkInt, boolean hardwareAccelerated, boolean backdropAvailable) {
    if (supportsRenderEffectBlur(sdkInt) && hardwareAccelerated && backdropAvailable) return GLASS_BLUR;
    if (hardwareAccelerated) return GLASS_TRANSLUCENT;
    return GLASS_OPAQUE_FALLBACK;
  }

  /** 유리 캡슐 채움 알파(0..255) — 블러 단계에서는 더 투명하게, 폴백에서는 불투명. */
  public static int glassFillAlpha(int tier) {
    switch (tier) {
      case GLASS_BLUR:
        return 0x99;
      case GLASS_TRANSLUCENT:
        return 0xCC;
      default:
        return 0xFF;
    }
  }

  /** 유리 캡슐 채움색(단색, 그라데이션 없음) — 라이트/다크. */
  public static int glassFillColor(boolean dark, int tier) {
    int rgb = dark ? (tier == GLASS_OPAQUE_FALLBACK ? DARK_SURFACE : 0x000000)
        : (tier == GLASS_OPAQUE_FALLBACK ? LIGHT_SURFACE : 0xFFFFFF);
    return (glassFillAlpha(tier) << 24) | (rgb & 0x00FFFFFF);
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
