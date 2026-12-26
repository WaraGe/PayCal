// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.4 — 연봉 환산·퇴직금 간편 계산(위스토어·카피오·월급계산기끝판왕·기그 벤치마크) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 급여·통계 탭의 접을 수 있는 <b>연봉·퇴직금 간편 계산</b> 카드 계산.
 *
 * <ul>
 *   <li>연봉 환산 = 월급 × 12.</li>
 *   <li>예상 퇴직금 = 1일 평균임금 × 30일 × (재직일수 ÷ 365) — 근로자퇴직급여 보장법 제8조의
 *       기본 공식(1일 평균임금 = 평균 월급 ÷ 30으로 단순화). 1년(12개월) 이상일 때 법정 대상.</li>
 * </ul>
 *
 * <p>모두 <b>참고용</b>이다. 실제 퇴직금은 퇴직 전 3개월 임금·상여금 배분·연차수당·법정 상한 등으로 달라진다.
 */
public final class PayEstimate {
  private PayEstimate() {}

  /** v0.2.4: 참고용 고지 문구(화면·텍스트 공용). */
  public static final String NOTE = "참고용 예상 금액입니다. 퇴직금은 1년 이상 근무 시 1일 평균임금 × 30일 × (재직일수 ÷ 365)로 계산하며, "
      + "실제 금액은 퇴직 전 3개월 임금·상여금 배분·법정 상한 등에 따라 달라질 수 있습니다.";

  /** v0.2.4: 1년 미만 안내. */
  public static final String BELOW_YEAR_NOTE = "1년 미만 근무는 법정 퇴직금 대상이 아닙니다(참고치).";

  /** v0.2.4: 연봉 환산 — 월급 × 12. 0 이하면 0, 넘침은 Long.MAX_VALUE. */
  public static long annualSalary(long monthly) {
    if (monthly <= 0) return 0;
    if (monthly > Long.MAX_VALUE / 12L) return Long.MAX_VALUE;
    return monthly * 12L;
  }

  /** v0.2.4: 재직 개월 수 → 재직일수(1개월 = 365 ÷ 12일, 반올림). 0 이하면 0. */
  public static long serviceDays(double months) {
    if (months <= 0 || Double.isNaN(months) || Double.isInfinite(months)) return 0;
    double days = months * 365.0 / 12.0;
    if (days > (double) Long.MAX_VALUE) return Long.MAX_VALUE;
    return Math.round(days);
  }

  /**
   * v0.2.4: 예상 퇴직금 = 1일 평균임금(평균 월급 ÷ 30) × 30 × (재직일수 ÷ 365).
   * 월급이나 재직 개월 수가 0 이하면 0. 12개월 미만도 참고치로 계산해 준다({@link #eligible}로 안내).
   */
  public static long severance(long avgMonthlyWage, double months) {
    if (avgMonthlyWage <= 0) return 0;
    long days = serviceDays(months);
    if (days <= 0) return 0;
    double oneDay = avgMonthlyWage / 30.0;
    double total = oneDay * 30.0 * days / 365.0;
    if (total >= (double) Long.MAX_VALUE) return Long.MAX_VALUE;
    return Math.round(total);
  }

  /** v0.2.4: 법정 퇴직금 대상(1년 이상 계속 근로). */
  public static boolean eligible(double months) {
    return months >= 12.0;
  }

  /** v0.2.4: 카드 한 줄 요약 — "연봉 30,000,000원 · 예상 퇴직금 3,000,000원". */
  public static String summaryLine(long monthlyWage, double months) {
    StringBuilder sb = new StringBuilder();
    sb.append("연봉 ").append(PayRules.won(annualSalary(monthlyWage))).append("원");
    if (months > 0) {
      sb.append(" · 예상 퇴직금 ").append(PayRules.won(severance(monthlyWage, months))).append("원");
    }
    return sb.toString();
  }
}
