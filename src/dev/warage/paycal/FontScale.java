// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.9 — 시스템 글꼴 배율(fontScale) 상한 계산(순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 시스템 설정의 글꼴 배율(Android {@code Configuration.fontScale})을 앱의 화면 예산 안으로 자른다.
 *
 * <p>v0.2.9: 지금까지 PayCal의 모든 {@code TextView.setTextSize(sp)}는 Android의 scaledDensity를 통해
 * 시스템 글꼴 배율을 그대로 곱했다. 기기 글꼴을 1.5×·2.0×로 키운 사용자는 다이얼로그 제목 17sp가
 * 34sp로 커져 업데이트 팝업·폼 본문이 화면 밖으로 잘리고 버튼·달력 칸이 넘쳤다.
 *
 * <p>이제 {@code Views.text(...)}가 sp 대신 {@code TypedValue.COMPLEX_UNIT_PX}로 픽셀을 직접 지정하며,
 * 시스템 배율은 아래 상한 안으로 자른다.
 *
 * <ul>
 *   <li>{@link #DIALOG_MAX} 1.25× — 다이얼로그 제목·본문</li>
 *   <li>{@link #CONTROL_MAX} 1.2× — 동작 버튼·선택 칩·달력 글자·입력칸·피커</li>
 *   <li>{@link #PAGE_MAX} 1.25× — 페이지·카드 본문</li>
 * </ul>
 *
 * <p>사용자가 글꼴을 기본보다 작게(0.85× 등) 설정해도 1.0× 밑으로 줄이지 않는다. 잘못된 값(NaN·0 이하)은
 * 1.0×로 본다. 순수 Java라 6개 화면 크기 × 4개 글꼴 배율 예산을 데스크톱 JVM 테스트로 검사한다.
 */
public final class FontScale {
  /** 최소 배율 — 글꼴을 줄여도 기본 크기(1.0×) 밑으로 내려가지 않는다. */
  public static final float MIN_SCALE = 1.0f;
  /** 다이얼로그 제목·본문 글꼴 배율 상한(1.25×). */
  public static final float DIALOG_MAX = 1.25f;
  /** 버튼·칩·달력 글자·입력칸·피커 글꼴 배율 상한(1.2×). */
  public static final float CONTROL_MAX = 1.2f;
  /** 페이지·카드 본문 글꼴 배율 상한(1.25×). */
  public static final float PAGE_MAX = 1.25f;

  private FontScale() {}

  /**
   * 시스템 글꼴 배율을 [{@link #MIN_SCALE}, maxScale] 안으로 자른다.
   * NaN·0 이하의 잘못된 값은 1.0×, maxScale이 1.0 미만이거나 NaN이면 {@link #DIALOG_MAX}를 상한으로 쓴다.
   */
  public static float clamped(float systemFontScale, float maxScale) {
    float max = (maxScale >= MIN_SCALE && !Float.isNaN(maxScale)) ? maxScale : DIALOG_MAX;
    float s = (Float.isNaN(systemFontScale) || systemFontScale <= 0f) ? MIN_SCALE : systemFontScale;
    if (s < MIN_SCALE) s = MIN_SCALE;
    return Math.min(s, max);
  }

  /**
   * sp·화면 밀도(px/dp)·시스템 배율·상한으로 {@code TextView}에 넣을 실제 픽셀 크기를 계산한다
   * ({@code setTextSize(TypedValue.COMPLEX_UNIT_PX, ...)}용). 잘못된 밀도는 1.0, sp 0 이하는 0.
   */
  public static float px(float sp, float density, float systemFontScale, float maxScale) {
    float d = (density > 0f && !Float.isNaN(density) && !Float.isInfinite(density)) ? density : 1f;
    float size = (Float.isNaN(sp) || sp <= 0f) ? 0f : sp;
    return size * d * clamped(systemFontScale, maxScale);
  }

  /** 상한 안으로 자른 실제 글자 크기(sp 등가) — 예산 계산·테스트용. */
  public static float effectiveSp(float sp, float systemFontScale, float maxScale) {
    if (Float.isNaN(sp) || sp <= 0f) return 0f;
    return sp * clamped(systemFontScale, maxScale);
  }

  /** 화면에 적용되는 배율이 상한 때문에 잘렸는지(사용자에게 안내할 필요 판단용). */
  public static boolean wasClamped(float systemFontScale, float maxScale) {
    if (Float.isNaN(systemFontScale) || systemFontScale <= 0f) return false;
    return systemFontScale > clamped(systemFontScale, maxScale) + 1e-6f;
  }
}
