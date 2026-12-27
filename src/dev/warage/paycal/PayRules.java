// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 2026·2027 최저임금, 4대보험·3.3% 공제 요율, 근로기준법 수당 기준 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * PayCal의 법정 숫자와 기준값.
 *
 * <p>모든 요금/요율은 공식 출처에서 확인한 값만 둔다.
 * <ul>
 *   <li>2026년 적용 최저임금: 시간급 10,320원, 월 환산 2,156,880원 (고용노동부고시 제2025-47호, 2025-08-05, 209시간 기준)</li>
 *   <li>2027년 적용 최저임금: 시간급 10,700원, 월 환산 2,236,300원 (고용노동부고시 제2026-60호, 2026-08-05, 209시간 기준)</li>
 *   <li>2026년 4대보험 <b>근로자 부담</b>: 국민연금 4.75%(전체 9.5%), 건강보험 3.595%(전체 7.19%),
 *       장기요양보험료 = 건강보험료의 13.14%(보수월액의 0.9448%), 고용보험(실업급여) 0.9%.</li>
 *   <li>3.3% = 소득세 3% + 지방소득세 0.3%.</li>
 * </ul>
 */
public final class PayRules {
  private PayRules() {}

  /** 2026년 최저시급(원/시간). */
  public static final long MIN_WAGE_2026 = 10320L;
  /** 2027년 최저시급(원/시간). */
  public static final long MIN_WAGE_2027 = 10700L;
  /** 월 환산 기준시간 수(주 40시간 + 주휴 8시간 × 4.345 ≈ 209시간). */
  public static final int MONTHLY_HOURS_209 = 209;

  public static final long MONTHLY_WAGE_2026 = MIN_WAGE_2026 * MONTHLY_HOURS_209; // 2,156,880
  public static final long MONTHLY_WAGE_2027 = MIN_WAGE_2027 * MONTHLY_HOURS_209; // 2,236,300

  public static final int MIN_WAGE_YEAR = 2026;
  public static final int LATEST_MIN_WAGE_YEAR = 2027;

  // ---- 2026 근로자(본인) 부담 요율 (%) ----
  public static final double PENSION_PCT = 4.75;            // 국민연금 (전체 9.5%)
  public static final double HEALTH_PCT = 3.595;            // 건강보험 (전체 7.19%)
  public static final double LONG_TERM_CARE_OF_HEALTH_PCT = 13.14; // 장기요양보험료 = 건강보험료 × 13.14% (보수월액의 0.9448%)
  public static final double EMPLOYMENT_PCT = 0.9;          // 고용보험 실업급여 (근로자 부담)
  public static final double INCOME_TAX_PCT = 3.0;          // 3.3% 중 소득세
  public static final double LOCAL_TAX_PCT = 0.3;           // 3.3% 중 지방소득세

  // ---- 근로기준법 수당 기준 ----
  /** 하루 소정근로 8시간(분). */
  public static final int DAILY_FULL_MINUTES = 8 * 60;
  /** 한 주 소정근로 40시간(분). */
  public static final int WEEK_FULL_MINUTES = 40 * 60;
  /** 주휴수당 최저 기준: 1주 15시간(분). */
  public static final int WEEKLY_ALLOWANCE_MIN_MINUTES = 15 * 60;
  /** 주휴수당 상한: 40시간(분). */
  public static final int WEEKLY_ALLOWANCE_CAP_MINUTES = 40 * 60;
  /** 야간근로: 22:00 ~ 다음 날 06:00. */
  public static final int NIGHT_START_MIN = 22 * 60;
  public static final int NIGHT_END_MIN = 6 * 60;

  /** 연장·야간·휴일 가산율(5인 이상): 0.5 = 50% 가산. */
  public static final double PREMIUM_HALF = 0.5;
  /** 휴일근로 8시간 초과 가산: 2.0배 = 기본 1.0 + 1.0 가산. */
  public static final double PREMIUM_FULL = 1.0;
  /** 휴일근로 8시간 이내: 1.5배 = 기본 1.0 + 0.5 가산. */
  public static final double PREMIUM_HALIDAY = 0.5;

  // ---- v0.2.7 공휴일 급여 방식·특근 수당 ----
  /** v0.2.7: 법정 기준(기본) — 월급제 기본급에 공휴일 유급이 포함된 것으로 보고 8h 이내 0.5배, 8h 초과 1.0배 가산. */
  public static final String HOLIDAY_LEGAL = "legal";
  /** v0.2.7: 추가수당형 — 공휴일에 일한 모든 시간에 1.5배를 별도로 더한다(사용자가 직접 고른 경우만). */
  public static final String HOLIDAY_EXTRA_15 = "extra_15";
  /** v0.2.7: 추가수당형 공휴일 급여 배수(별도 1.5배). */
  public static final double HOLIDAY_EXTRA15_RATE = 1.5;
  /** v0.2.7: 월급제 특근 수당 배수 — 통상시급 × 1.5 × 특근 시간. */
  public static final double SPECIAL_WORK_SALARY_RATE = 1.5;
  /** v0.2.7: 시급제(5인 이상) 특근 가산 배수 — 통상시급 × 0.5 × 특근 시간. */
  public static final double SPECIAL_WORK_HOURLY_RATE = 0.5;

  /** v0.2.7: 공휴일 급여 방식 값 정리 — 알 수 없거나 빈 값은 법정 기준. */
  public static String normalizeHolidayPayMode(String raw) {
    return HOLIDAY_EXTRA_15.equals(raw) ? HOLIDAY_EXTRA_15 : HOLIDAY_LEGAL;
  }

  /** v0.2.7: 공휴일 급여 방식이 저장할 수 있는 알려진 값인지. */
  public static boolean isKnownHolidayPayMode(String raw) {
    return HOLIDAY_LEGAL.equals(raw) || HOLIDAY_EXTRA_15.equals(raw);
  }

  /** v0.2.7: 공휴일 급여 방식 한 줄 설명. */
  public static String holidayPayModeLabel(String mode) {
    return HOLIDAY_EXTRA_15.equals(normalizeHolidayPayMode(mode))
        ? "추가수당형 · 빨간날 별도 1.5배 (연장 1.5배와 각각 더함)"
        : "법정 기준 · 5인 이상 공휴일 8h 이내 0.5배·초과 1.0배 가산";
  }

  // ---- v0.2.3 정규직(월급제) ----
  /** v0.2.3: 월급제 기본급에서 가산수당을 계산할 때 쓰는 환산 기준시간(주 40시간 기준 월 소정근로 209시간). */
  public static final int SALARY_MONTHLY_HOURS = MONTHLY_HOURS_209;
  /** v0.2.3: 한 달 고정 휴무일 상한(회). */
  public static final int MAX_OFF_DAYS = 31;

  /** v0.2.3: 한 달 고정 휴무일을 0~31 범위로 정리한다. */
  public static int normalizeOffDays(int days) {
    return Math.max(0, Math.min(MAX_OFF_DAYS, days));
  }

  /** v0.2.3: 월 기본급(원) → 시급 환산(원/시간, 월 209시간 기준, 반올림). 0 이하면 0. */
  public static long salaryHourlyRate(long baseSalary) {
    if (baseSalary <= 0) return 0;
    return Math.round(baseSalary / (double) MONTHLY_HOURS_209);
  }

  // ---- v0.2.4 시급제·월급제 모드 분리·월 고정수당·비과세 식대 ----
  /** v0.2.4: 시급제(알바) 모드. */
  public static final String PAY_HOURLY = "HOURLY";
  /** v0.2.4: 월급제(정규직) 모드. */
  public static final String PAY_SALARY = "SALARY";
  /** v0.2.4: 월 고정 비과세 식대 한도(월 200,000원). 이 금액까지 비과세, 초과분은 과세. */
  public static final long MEAL_NONTAX_MONTHLY_LIMIT = 200_000L;

  /** v0.2.4: 알려진 payType 문자열만 인정한다(HOURLY/SALARY). 그 밖의 값·빈 값은 빈 문자열. */
  public static String normalizePayType(String raw) {
    if (PAY_SALARY.equals(raw)) return PAY_SALARY;
    if (PAY_HOURLY.equals(raw)) return PAY_HOURLY;
    return "";
  }

  /**
   * v0.2.4: 실제 적용 모드. payType이 명시돼 있으면(시급제/월급제) 그대로 따르고,
   * 예전 데이터·구버전 백업처럼 비어 있으면 월 기본급이 있을 때만 월급제로 본다.
   */
  public static String resolvePayType(String payType, long baseSalary) {
    String p = normalizePayType(payType);
    if (!p.isEmpty()) return p;
    return baseSalary > 0 ? PAY_SALARY : PAY_HOURLY;
  }

  /** v0.2.4: payType 값이 저장할 수 있는 알려진 값인지. */
  public static boolean isKnownPayType(String raw) {
    return PAY_HOURLY.equals(raw) || PAY_SALARY.equals(raw);
  }

  /** v0.2.4: 모드 칩 라벨 — "시급제 (알바)" / "월급제 (정규직)". */
  public static String payTypeLabel(String payType, long baseSalary) {
    return PAY_SALARY.equals(resolvePayType(payType, baseSalary)) ? "월급제 (정규직)" : "시급제 (알바)";
  }

  /**
   * v0.2.4: 통상시급 환산 — (월 기본급 + 월 고정 수당) ÷ 209시간 반올림.
   * 월 고정 수당(직책·자격·포괄고정 수당)은 통상임금에 포함해 환산한다.
   */
  public static long salaryHourlyRate(long baseSalary, long fixedAllowance) {
    long total = Math.max(0L, baseSalary) + Math.max(0L, fixedAllowance);
    if (total <= 0) return 0;
    return Math.round(total / (double) MONTHLY_HOURS_209);
  }

  /** v0.2.4: 월 고정 식대 중 비과세로 보는 금액(월 200,000원 한도). */
  public static long mealNonTaxFree(long fixedMealNonTax) {
    if (fixedMealNonTax <= 0) return 0;
    return Math.min(fixedMealNonTax, MEAL_NONTAX_MONTHLY_LIMIT);
  }

  /** v0.2.4: 월 고정 식대 중 한도(200,000원)를 넘어 과세로 돌리는 금액. */
  public static long mealTaxableExcess(long fixedMealNonTax) {
    if (fixedMealNonTax <= MEAL_NONTAX_MONTHLY_LIMIT) return 0;
    return fixedMealNonTax - MEAL_NONTAX_MONTHLY_LIMIT;
  }

  /**
   * v0.2.3: 월급제(정규직) 한 줄 배지 — 예: "월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일".
   * 월 기본급이 0 이하(시급제)면 빈 문자열.
   */
  public static String salaryLabel(long baseSalary, int monthlyOffDays) {
    if (baseSalary <= 0) return "";
    int off = normalizeOffDays(monthlyOffDays);
    return "월급제 · 기본급 " + won(baseSalary) + "원" + (off > 0 ? " · 월 고정 휴무 " + off + "일" : "");
  }

  /**
   * v0.2.4: 월 고정 수당·월 비과세 식대까지 붙인 월급제 배지. 둘 다 0이면 v0.2.3 배지와 같다.
   * 예: "월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일 · 고정수당 200,000원 · 식대 200,000원".
   */
  public static String salaryLabel(long baseSalary, int monthlyOffDays, long fixedAllowance, long fixedMealNonTax) {
    String base = salaryLabel(baseSalary, monthlyOffDays);
    if (base.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(base);
    if (fixedAllowance > 0) sb.append(" · 고정수당 ").append(won(fixedAllowance)).append("원");
    if (fixedMealNonTax > 0) sb.append(" · 식대 ").append(won(fixedMealNonTax)).append("원");
    return sb.toString();
  }

  /**
   * v0.2.4: 월급제 고정 휴무·특근 한 줄 배지 — "고정 휴무 4일 · 특근 2일".
   * 특근 = 사용자가 특근으로 표시한 근무일 수와 고정 휴무일 대비 초과 근무일 수 중 큰 값.
   */
  public static String salaryOffBadge(int monthlyOffDays, int specialWorkDays, int excessOffDays) {
    int off = normalizeOffDays(monthlyOffDays);
    int special = Math.max(0, Math.max(specialWorkDays, excessOffDays));
    if (off <= 0 && special <= 0) return "";
    if (off <= 0) return "특근 " + special + "일";
    return "고정 휴무 " + off + "일 · 특근 " + special + "일";
  }

  /**
   * v0.2.3: 근무지 목록·달력 요약용 월급제 요약 — 월급제 근무지가 없으면 빈 문자열.
   * 하나면 그 근무지 배지, 여럿이면 합계와 근무지별 고정 휴무일을 보여 준다.
   */
  public static String salarySummary(java.util.List<Workplace> workplaces) {
    if (workplaces == null) return "";
    int count = 0;
    long sum = 0;
    String single = "";
    StringBuilder offs = new StringBuilder();
    for (Workplace w : workplaces) {
      if (w == null || !w.isSalaried()) continue;
      count++;
      sum += w.baseSalary;
      single = salaryLabel(w.baseSalary, w.monthlyOffDays, w.fixedAllowance, w.fixedMealNonTax);
      int off = normalizeOffDays(w.monthlyOffDays);
      if (off > 0) {
        if (offs.length() > 0) offs.append('·');
        offs.append(off);
      }
    }
    if (count == 0) return "";
    if (count == 1) return single;
    return "월급제 " + count + "곳 · 기본급 합계 " + won(sum) + "원"
        + (offs.length() > 0 ? " · 월 고정 휴무 " + offs + "일" : "");
  }

  /** 세금/공제 방식. */
  public static final String TAX_NONE = "none";
  public static final String TAX_FREELANCE = "freelance"; // 3.3%
  public static final String TAX_INSURANCE = "insurance"; // 4대보험

  public static String normalizeTaxMode(String mode) {
    if (TAX_FREELANCE.equals(mode)) return TAX_FREELANCE;
    if (TAX_INSURANCE.equals(mode)) return TAX_INSURANCE;
    return TAX_NONE;
  }

  public static String taxModeLabel(String mode) {
    switch (normalizeTaxMode(mode)) {
      case TAX_FREELANCE:
        return "3.3% 공제";
      case TAX_INSURANCE:
        return "4대보험";
      default:
        return "공제 없음";
    }
  }

  /** 해당 연도에 적용되는 최저시급. 알려진 고시(2026·2027) 밖의 연도는 가장 최근 고시값을 쓴다. */
  public static long minWageForYear(int year) {
    if (year >= 2027) return MIN_WAGE_2027;
    return MIN_WAGE_2026;
  }

  /** 최저시급 고시의 적용 연도(2027년 이후는 2027년 기준값). */
  public static int minWageBasisYear(int year) {
    return year >= 2027 ? 2027 : 2026;
  }

  public static long monthlyMinWageForYear(int year) {
    return minWageForYear(year) * MONTHLY_HOURS_209;
  }

  /**
   * 시급이 해당 연도 최저임금보다 낮으면 안내 문구를, 충족하면 null을 돌려준다.
   * 예: "2027년 최저시급 10,700원보다 300원 낮습니다".
   */
  public static String minWageWarning(int year, long hourlyWage) {
    if (hourlyWage <= 0) return null;
    long min = minWageForYear(year);
    if (hourlyWage >= min) return null;
    return minWageBasisYear(year) + "년 최저시급 " + won(min) + "원보다 " + won(min - hourlyWage) + "원 낮습니다";
  }

  /**
   * 정산 기간이 해를 넘어가면(예: 2026-12-25 ~ 2027-01-24) 두 해의 최저시급을 함께 안내한다.
   * 같은 기간이라도 근무일의 연도에 따라 2026년 10,320원·2027년 10,700원이 각각 적용된다.
   */
  public static String crossYearMinWageNotice(LocalDate from, LocalDate toExclusive) {
    if (from == null || toExclusive == null || !toExclusive.isAfter(from)) return null;
    int firstYear = from.getYear();
    int lastYear = toExclusive.minusDays(1).getYear();
    if (firstYear == lastYear) return null;
    StringBuilder years = new StringBuilder();
    StringBuilder wages = new StringBuilder();
    int lastWarnedYear = Integer.MIN_VALUE;
    for (int y = firstYear; y <= lastYear; y++) {
      int basis = minWageBasisYear(y);
      if (basis == lastWarnedYear) continue; // 고시가 없는 이후 연도는 같은 기준값을 반복하지 않는다
      lastWarnedYear = basis;
      if (years.length() > 0) {
        years.append("·");
        wages.append(" · ");
      }
      years.append(basis).append("년");
      wages.append(basis).append("년 최저시급 ").append(won(minWageForYear(y))).append("원");
    }
    return "정산 기간이 " + firstYear + "·" + lastYear + "년에 걸쳐 있습니다(" + years
        + " 기준). " + wages + "을 각 근무일의 연도 기준으로 확인합니다.";
  }

  /** 1000 단위 콤마가 들어간 원 표시(예: 1,234,500). */
  public static String won(long amount) {
    boolean neg = amount < 0;
    // v0.2.9: Long.MIN_VALUE는 Math.abs가 음수 그대로라 콤마가 어긋난 문자열이 나왔다 — 절댓값을 직접 쓴다.
    String digits = amount == Long.MIN_VALUE ? "9223372036854775808" : Long.toString(Math.abs(amount));
    StringBuilder sb = new StringBuilder();
    int first = digits.length() % 3;
    if (first == 0) first = 3;
    sb.append(digits, 0, first);
    for (int i = first; i < digits.length(); i += 3) {
      sb.append(',');
      sb.append(digits, i, i + 3);
    }
    return (neg ? "-" : "") + sb;
  }

  /** 만원 단위 짧은 표시(예: 65,000 → "6.5만", 120,000 → "12만"). */
  public static String manwon(long amount) {
    double man = amount / 10000.0;
    java.math.BigDecimal bd = java.math.BigDecimal.valueOf(Math.round(man * 10)).movePointLeft(1);
    String s = bd.stripTrailingZeros().toPlainString();
    return s + "만";
  }

  /** 분을 "6시간 30분" / "6시간" / "30분" 처럼 표시. */
  public static String hoursLabel(int minutes) {
    if (minutes <= 0) return "0분";
    int h = minutes / 60;
    int m = minutes % 60;
    if (h == 0) return m + "분";
    if (m == 0) return h + "시간";
    return h + "시간 " + m + "분";
  }

  /** 분을 "6.5h" 처럼 짧게 표시(달력 칸용). */
  public static String hoursShort(int minutes) {
    if (minutes <= 0) return "0h";
    double h = minutes / 60.0;
    java.math.BigDecimal bd = java.math.BigDecimal.valueOf(Math.round(h * 10)).movePointLeft(1);
    return bd.stripTrailingZeros().toPlainString() + "h";
  }

  /** 분을 "HH:MM" 표시. 1440 이상은 다음 날(예: 26:00 → "익일 02:00"). */
  public static String clockLabel(int minutesFromMidnight) {
    int m = ((minutesFromMidnight % 1440) + 1440) % 1440;
    String s = String.format(java.util.Locale.ROOT, "%02d:%02d", m / 60, m % 60);
    return minutesFromMidnight >= 1440 ? "익일 " + s : s;
  }
}
