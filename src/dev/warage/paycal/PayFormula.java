// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.4 — 항목별 계산식 한 줄(위스토어·카피오·월급계산기끝판왕 벤치마크) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 급여·통계 탭 항목별 상세와 내보내기 텍스트에 붙이는 <b>계산 방법 한 줄</b>을 만든다.
 * 예: {@code "연장 2.0h × 11,962원 × 0.5"}.
 *
 * <p>금액 계산은 {@link PayCalculator}가 하고, 이 클래스는 이미 계산된 값을 사람이
 * 검산할 수 있게 수식으로 풀어 쓴다. 값이 0인 항목은 빈 문자열을 돌려준다.
 */
public final class PayFormula {
  private PayFormula() {}

  /** 분을 "2.0h"처럼 소수 첫째 자리 시간으로. 0 이하면 "0h". */
  public static String h(int minutes) {
    if (minutes <= 0) return "0h";
    long tenths = Math.round(minutes / 60.0 * 10.0);
    return (tenths / 10) + "." + (tenths % 10) + "h";
  }

  /** 시급제 기본급: "근무 24.0h × 10,320원". */
  public static String hourlyBase(int minutes, long wage) {
    if (minutes <= 0 || wage <= 0) return "";
    return "근무 " + h(minutes) + " × " + PayRules.won(wage) + "원";
  }

  /** 월급제 기본급: "월 기본급 2,500,000원". */
  public static String salaryBase(long baseSalary) {
    if (baseSalary <= 0) return "";
    return "월 기본급 " + PayRules.won(baseSalary) + "원";
  }

  /** 연장 가산: "연장 5.0h × 11,962원 × 0.5". */
  public static String overtime(int minutes, long wage) {
    if (minutes <= 0 || wage <= 0) return "";
    return "연장 " + h(minutes) + " × " + PayRules.won(wage) + "원 × 0.5";
  }

  /** 야간 가산: "야간 2.0h × 11,962원 × 0.5". */
  public static String night(int minutes, long wage) {
    if (minutes <= 0 || wage <= 0) return "";
    return "야간 " + h(minutes) + " × " + PayRules.won(wage) + "원 × 0.5";
  }

  /** v0.2.6: 정직원 기본 시간 밖 자동 연장: "연장 2.0h × 9,091원 × 1.5". */
  public static String regularOvertime(int minutes, long wage) {
    if (minutes <= 0 || wage <= 0) return "";
    return "연장 " + h(minutes) + " × " + PayRules.won(wage) + "원 × 1.5";
  }

  /** v0.2.6: 기본 시간 밖 연장의 야간 겹침 가산: "야간 2.0h × 9,091원 × 0.5". */
  public static String regularNight(int minutes, long wage) {
    if (minutes <= 0 || wage <= 0) return "";
    return "야간 " + h(minutes) + " × " + PayRules.won(wage) + "원 × 0.5";
  }

  /** 휴일 가산: "휴일 8.0h × 11,962원 × 0.5 + 초과 1.0h × 11,962원 × 1.0". */
  public static String holiday(int in8Minutes, int over8Minutes, long wage) {
    if ((in8Minutes <= 0 && over8Minutes <= 0) || wage <= 0) return "";
    StringBuilder sb = new StringBuilder();
    if (in8Minutes > 0) sb.append("휴일 ").append(h(in8Minutes)).append(" × ").append(PayRules.won(wage)).append("원 × 0.5");
    if (over8Minutes > 0) {
      if (sb.length() > 0) sb.append(" + ");
      sb.append("초과 ").append(h(over8Minutes)).append(" × ").append(PayRules.won(wage)).append("원 × 1.0");
    }
    return sb.toString();
  }

  /**
   * v0.2.7: 추가수당형 공휴일 급여(빨간날 별도 1.5배): "공휴일 6.0h × 9,091원 × 1.5".
   * 8시간 초과분도 같은 1.5배를 더한다.
   */
  public static String holidayExtra15(int in8Minutes, int over8Minutes, long wage) {
    if ((in8Minutes <= 0 && over8Minutes <= 0) || wage <= 0) return "";
    int total = Math.max(0, in8Minutes) + Math.max(0, over8Minutes);
    return "공휴일 " + h(total) + " × " + PayRules.won(wage) + "원 × 1.5";
  }

  /**
   * v0.2.7: 특근 수당: "특근 6.0h × 9,091원 × 1.5" (월급제) / "특근 6.0h × 10,320원 × 0.5" (시급제 5인 이상).
   */
  public static String specialWork(int minutes, long wage, double rate) {
    if (minutes <= 0 || wage <= 0 || rate <= 0) return "";
    return "특근 " + h(minutes) + " × " + PayRules.won(wage) + "원 × " + rateLabel(rate);
  }

  /** 배수 표시: 1.5 → "1.5", 0.5 → "0.5", 1.0 → "1.0". */
  public static String rateLabel(double rate) {
    java.math.BigDecimal bd = java.math.BigDecimal.valueOf(rate).setScale(1, java.math.RoundingMode.HALF_UP);
    return bd.toPlainString();
  }

  /** 주휴수당: "주휴 2주 · 주 근무(min 40h) ÷ 40 × 8 × 10,320원". */
  public static String weekly(int eligibleWeeks, long wage) {
    if (eligibleWeeks <= 0 || wage <= 0) return "";
    return "주휴 " + eligibleWeeks + "주 · 주 근무(min 40h) ÷ 40 × 8 × " + PayRules.won(wage) + "원";
  }

  /** 출근일 식대: "식대 5,000원 × 5일". */
  public static String meal(long perDay, int days) {
    if (perDay <= 0 || days <= 0) return "";
    return "식대 " + PayRules.won(perDay) + "원 × " + days + "일";
  }

  /** 결근 차감: "결근 1일 × 100,000원". */
  public static String absence(int absentDays, long perDay) {
    if (absentDays <= 0 || perDay <= 0) return "";
    return "결근 " + absentDays + "일 × " + PayRules.won(perDay) + "원";
  }

  /** 월 고정 수당: "월 고정 수당 200,000원". */
  public static String fixedAllowance(long amount) {
    if (amount <= 0) return "";
    return "월 고정 수당 " + PayRules.won(amount) + "원";
  }

  /** 월 고정 식대(200,000원 한도 자동 안내): "월 고정 식대 250,000원 · 비과세 200,000원 + 과세 50,000원". */
  public static String fixedMeal(long fixedMeal) {
    if (fixedMeal <= 0) return "";
    long free = PayRules.mealNonTaxFree(fixedMeal);
    long taxable = PayRules.mealTaxableExcess(fixedMeal);
    String s = "월 고정 식대 " + PayRules.won(fixedMeal) + "원 · 비과세 " + PayRules.won(free) + "원";
    if (taxable > 0) s += " + 과세 " + PayRules.won(taxable) + "원";
    return s;
  }

  /** 유급 휴가(연차·반차): "연차 8.0h × 10,320원". */
  public static String paidLeave(int minutes, long wage, String label) {
    if (minutes <= 0) return "";
    String name = label == null || label.isEmpty() ? "유급휴가" : label;
    return name + " " + h(minutes) + (wage > 0 ? " × " + PayRules.won(wage) + "원" : "");
  }

  /** 추가 지급·차감: "상여금 500,000원 (지급 · 과세)" / "가불 100,000원 (차감)". */
  public static String adjustment(String label, long amount, boolean deduct, boolean taxable) {
    String name = label == null || label.isEmpty() ? "항목" : label;
    String kind = deduct ? "차감" : (taxable ? "지급 · 과세" : "지급 · 비과세");
    return name + " " + PayRules.won(Math.max(0L, amount)) + "원 (" + kind + ")";
  }

  /** 요율 공제: "과세 2,429,905원 × 3%". */
  public static String pct(long base, double pct) {
    if (base <= 0 || pct <= 0) return "";
    return "과세 " + PayRules.won(base) + "원 × " + pctLabel(pct);
  }

  /** 장기요양: "건강보험료 87,350원 × 13.14%". */
  public static String longTermCare(long health) {
    if (health <= 0) return "";
    return "건강보험료 " + PayRules.won(health) + "원 × " + pctLabel(PayRules.LONG_TERM_CARE_OF_HEALTH_PCT);
  }

  /** 4.75 → "4.75%", 3 → "3%", 0.9 → "0.9%". */
  public static String pctLabel(double pct) {
    java.math.BigDecimal bd = java.math.BigDecimal.valueOf(pct).stripTrailingZeros();
    return bd.toPlainString() + "%";
  }

  /** 주휴수당을 받은(eligible) 주 수를 결과에서 센다. */
  public static int eligibleWeeks(PayCalculator.Result r) {
    if (r == null) return 0;
    int n = 0;
    for (PayCalculator.WeekSummary w : r.weeks) {
      boolean any = false;
      for (PayCalculator.WeekWorkplace ww : w.rows) if (ww.eligible) any = true;
      if (any) n++;
    }
    return n;
  }

  /**
   * v0.2.4: 합계 공제의 계산식 — 과세 대상 근무지가 모두 같은 공제 방식일 때만
   * "과세 2,429,905원 × 3%"를 돌려준다. 공제 방식이 섞여 있으면 빈 문자열.
   */
  public static String pctForResult(PayCalculator.Result r, double pct) {
    if (r == null) return "";
    String mode = null;
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      if (t.taxable <= 0) continue;
      if (mode == null) mode = t.taxMode;
      else if (!mode.equals(t.taxMode)) return "";
    }
    if (mode == null || PayRules.TAX_NONE.equals(mode)) return "";
    return pct(r.taxable, pct);
  }
}
