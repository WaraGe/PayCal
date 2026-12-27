// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.7 — 시급·일급·주급·월급 환산과 주휴 포함 시급 (순수 Java, Android 의존 없음, 자체 벤치마크 발굴).
package dev.warage.paycal;

/**
 * 시급 하나로 <b>주휴 포함 시급 · 일급 · 주급(+주휴수당) · 월 환산</b>을 구하고, 거꾸로 월급에서 통상시급을 환산한다.
 *
 * <p>자체 벤치마크 발굴: 2026-12-27 `web_search`로 본 알바 급여 앱 리뷰에서
 * 「한 달을 무조건 4주(28일)로 계산하니 실제 월급과 오차가 큽니다 — 한 달 평균치인 4.34주나 4.5주 옵션」,
 * 「시급·주휴수당·연장수당 계산이 헷갈린다」는 불편과 「일급 × 근무한 날 수, 주 15시간 이상은 주휴수당을 따로 적는다」는
 * 앱 업데이트 안내가 눈에 띄었습니다(`docs/SOURCES.md` 34절). PayCal은 시급·월급만 입력받고 연장·야간·휴일 가산은
 * 계산하지만, 「주휴를 포함하면 시급이 얼마인지 · 일급/주급/월 환산이 얼마인지」를 한 줄로 보여 주지는 않았습니다.
 *
 * <ul>
 *   <li><b>주휴 포함 시급</b> = 시급 × 1.2 — 주 40시간 기준 {@link PayCalculator#weeklyAllowanceFor}(40시간, 시급)이
 *       시급 × 8시간(40시간의 1/5)이므로 시급 + 주휴 1/5.</li>
 *   <li><b>일급</b> = 시급 × 8시간, <b>주급</b> = 시급 × 40시간, <b>주휴수당</b> = 시급 × 8시간(주 40시간·개근),
 *       <b>주급 합계</b> = 시급 × 48시간.</li>
 *   <li><b>월 환산</b> = 시급 × 209시간 — 주 40시간 + 주휴 8시간을 한 달 평균 4.345주로 환산한 209시간
 *       ({@link PayRules#MONTHLY_HOURS_209}, 고용노동부 최저임금 월 환산 기준과 같은 209시간).</li>
 *   <li><b>월급 → 통상시급</b> = 월급 ÷ 209시간 반올림 — {@link PayRules#salaryHourlyRate}(월 기본급)과 같은 식.</li>
 *   <li>모든 곱셈은 long 넘침을 막아 Long.MAX_VALUE에서 멈추고, 음수는 0으로 본다. 시급은 {@link PayStore#MAX_HOURLY_WAGE},
 *       월급은 {@link PayStore#MAX_BASE_SALARY}로 자른다(저장·복원 한도와 같은 값).</li>
 * </ul>
 */
public final class PayRate {
  /** 일급 기준 시간(시간). */
  public static final int DAILY_HOURS = 8;
  /** 주급 기준 시간(시간). */
  public static final int WEEKLY_HOURS = 40;
  /** 주 40시간 개근 때 주휴수당 시간(시간). */
  public static final int WEEKLY_ALLOWANCE_HOURS = 8;
  /** 월 환산 기준 시간(주 40시간 + 주휴 8시간 × 4.345주 = 209시간). */
  public static final int MONTHLY_HOURS = PayRules.MONTHLY_HOURS_209;

  /** 설명 한 줄 — 화면 캡션용. */
  public static final String CAPTION =
      "주 40시간·개근 기준입니다. 월 환산 209시간 = (주 40시간 + 주휴 8시간) × 4.345주 — 최저임금 월 환산 기준과 같습니다.";

  /** 입력이 없을 때의 안내. */
  public static final String EMPTY_HINT = "시급을 입력하면 주휴 포함 시급·일급·주급·월 환산을 계산합니다.";

  private PayRate() {}

  /** 한 시급의 환산 한 벌. */
  public static final class Quote {
    /** 기준 시급(원/시간). */
    public long hourlyWage;
    /** 주휴 포함 시급 = 시급 × 1.2 (주 40시간 기준). */
    public long hourlyWithWeekly;
    /** 일급 = 시급 × 8시간. */
    public long dailyWage;
    /** 주급 = 시급 × 40시간. */
    public long weeklyWage;
    /** 주 40시간 개근 때 주휴수당 = 시급 × 8시간. */
    public long weeklyAllowance;
    /** 주급 + 주휴수당 = 시급 × 48시간. */
    public long weeklyTotal;
    /** 월 환산 = 시급 × 209시간 (주휴 포함). */
    public long monthlyWage;
    /** 월급에서 환산했을 때의 입력 월급(원/월) — 시급에서 시작했으면 0. */
    public long monthlySalary;

    /**
     * 시급 기준 한 줄 —
     * "주휴 포함 시급 12,384원 · 일급(8시간) 82,560원 · 주급(40시간) 412,800원 + 주휴 82,560원 = 495,360원 · 월 환산(209시간) 2,156,880원".
     * 시급이 0 이하면 {@link PayRate#EMPTY_HINT}.
     */
    public String hourlyLine() {
      if (hourlyWage <= 0L) return EMPTY_HINT;
      return "주휴 포함 시급 " + PayRules.won(hourlyWithWeekly) + "원 · 일급(" + DAILY_HOURS + "시간) "
          + PayRules.won(dailyWage) + "원 · 주급(" + WEEKLY_HOURS + "시간) " + PayRules.won(weeklyWage)
          + "원 + 주휴 " + PayRules.won(weeklyAllowance) + "원 = " + PayRules.won(weeklyTotal)
          + "원 · 월 환산(" + MONTHLY_HOURS + "시간) " + PayRules.won(monthlyWage) + "원";
    }

    /**
     * 월급 기준 한 줄 — "월급 2,200,000원 → 통상시급 10,526원 (209시간 기준) · 주휴 포함 시급 12,631원 · 일급(8시간) 84,208원 · 주급(48시간) 505,248원".
     * 월급이 0 이하면 빈 문자열.
     */
    public String monthlyLine() {
      if (monthlySalary <= 0L) return "";
      return "월급 " + PayRules.won(monthlySalary) + "원 → 통상시급 " + PayRules.won(hourlyWage)
          + "원 (" + MONTHLY_HOURS + "시간 기준) · 주휴 포함 시급 " + PayRules.won(hourlyWithWeekly)
          + "원 · 일급(" + DAILY_HOURS + "시간) " + PayRules.won(dailyWage) + "원 · 주급("
          + (WEEKLY_HOURS + WEEKLY_ALLOWANCE_HOURS) + "시간) " + PayRules.won(weeklyTotal) + "원";
    }
  }

  /** 시급(원/시간) → 환산 한 벌. 0 이하·null 없음(primitive)·상한 {@link PayStore#MAX_HOURLY_WAGE}. */
  public static Quote of(long hourlyWage) {
    long h = Math.max(0L, Math.min(PayStore.MAX_HOURLY_WAGE, hourlyWage));
    Quote q = new Quote();
    q.hourlyWage = h;
    q.hourlyWithWeekly = h <= 0L ? 0L : Math.round(h * 1.2);
    q.dailyWage = mul(h, DAILY_HOURS);
    q.weeklyWage = mul(h, WEEKLY_HOURS);
    q.weeklyAllowance = mul(h, WEEKLY_ALLOWANCE_HOURS);
    q.weeklyTotal = mul(h, WEEKLY_HOURS + WEEKLY_ALLOWANCE_HOURS);
    q.monthlyWage = mul(h, MONTHLY_HOURS);
    return q;
  }

  /** 월급(원/월) → 통상시급(월급 ÷ 209시간 반올림)과 그 시급의 환산 한 벌. 음수는 0, 상한 {@link PayStore#MAX_BASE_SALARY}. */
  public static Quote fromMonthly(long monthlySalary) {
    long m = Math.max(0L, Math.min(PayStore.MAX_BASE_SALARY, monthlySalary));
    long h = m <= 0L ? 0L : Math.round(m / (double) MONTHLY_HOURS);
    Quote q = of(h);
    q.monthlySalary = m;
    return q;
  }

  private static long mul(long a, int b) {
    if (a <= 0L || b <= 0) return 0L;
    if (a > Long.MAX_VALUE / b) return Long.MAX_VALUE;
    return a * b;
  }
}
