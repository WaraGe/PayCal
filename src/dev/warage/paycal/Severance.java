// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.8 — 퇴직금 계산기 풀 업그레이드(입사일·퇴직일 재직일수, 최근 3개월 평균임금, 상여금·연차수당 3/12, 퇴직소득세) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 퇴직금 정밀 계산 — 「급여·통계」 EXTRAS 카드의 <b>연봉·퇴직금 간편 계산</b> 안 퇴직금 파트.
 *
 * <ul>
 *   <li><b>재직일수</b> = {@link ChronoUnit#DAYS#between}(입사일, 퇴직일) + 1 — 입사일과 퇴직일을 모두 1일로 세는
 *       양 끝 포함 기준(예: 2025-01-01 ~ 2025-12-31 = 365일 · 2024 윤년이면 366일). 근로자퇴직급여 보장법의
 *       계속근로기간 1년(365일) 이상이면 법정 퇴직금 대상이며, 1년 미만이면
 *       {@code 퇴직금 지급까지 D-N일 남음 (YYYY-MM-DD)}을 보여 준다.</li>
 *   <li><b>3개월 평균임금</b> — 퇴직일이 속한 달의 직전 3개월(예: 4/1 퇴직 → 1·2·3월, 총 89~92일)의
 *       세전 지급 합계를 {@link PayCalculator#calculate}로 달마다 계산해 합산한다(추가 지급·차감 제외).
 *       고용노동부 표준 공식대로 <b>연간 상여금 × 3/12</b>, <b>연간 연차수당 × 3/12</b>를 3개월 임금 총액에 더하고
 *       그 합계를 3개월 총 일수(89~92일)로 나눠 1일 평균임금을 구한다.</li>
 *   <li><b>예상 퇴직금</b> = 1일 평균임금 × 30일 × (재직일수 ÷ 365) — 근로자퇴직급여 보장법 제8조.
 *       평균임금이 통상임금보다 적으면 통상임금을 적용한다(근로기준법 제2조 제2항)는 안내와 참고 금액을 함께 보여 준다.</li>
 *   <li><b>예상 퇴직소득세</b> — 소득세법 제48조·제55조 제2항·지방세법 제103조의13의 간편 추정식:
 *       근속연수공제(1년 미만 올림) → 환산급여 → 환산급여공제 → 과세표준 → 기본세율(6~45%) → 환산산출세액
 *       ÷ 12 × 근속연수 → 지방소득세 10%. 2026년 시행 세법 기준의 <b>참고용</b>이다.</li>
 *   <li>모든 곱셈·나눗셈은 {@link BigInteger}로 계산해 long 넘침을 막고, 결과는 {@code Long.MAX_VALUE}에서 멈춘다.
 *       입력은 {@link #MAX_WAGE}({@link PayStore#MAX_BASE_SALARY})로 자르고 음수는 0으로 본다.</li>
 * </ul>
 */
public final class Severance {
  private Severance() {}

  /** 법정 퇴직금 대상이 되는 계속근로일수(근로자퇴직급여 보장법 제4조). */
  public static final int ELIGIBLE_DAYS = 365;
  /** 퇴직금 산정의 1년 기준 일수(제8조). */
  public static final int DAYS_PER_YEAR = 365;
  /** 계속근로 1년당 퇴직금 일수(제8조 — 30일분 이상의 평균임금). */
  public static final int BASE_DAYS = 30;
  /** 평균임금 산정 기간(개월) — 퇴직일 전 3개월. */
  public static final int PERIOD_MONTHS = 3;
  /** 퇴직일 전 3개월 총 일수 범위(고용노동부 안내 89~92일). */
  public static final int MIN_PERIOD_DAYS = 89;
  public static final int MAX_PERIOD_DAYS = 92;
  /** 평균 월급·상여금·연차수당·1일 평균임금 입력 상한(원) — PayStore 저장·기존 월급 입력 상한과 같은 10억 원. */
  public static final long MAX_WAGE = PayStore.MAX_BASE_SALARY;
  /** 지방소득세 = 원천징수 소득세의 10%(지방세법 제103조의13). */
  public static final int LOCAL_TAX_PCT = 10;
  /** 퇴직소득세 추정식에 적용한 세법 시행 연도. */
  public static final int TAX_BASE_YEAR = 2026;
  /** 최근 3개월 불러오기 버튼 이름. */
  public static final String LOAD_LABEL = "내 최근 3개월 불러오기";
  /** 계산 결과 복사 버튼 이름. */
  public static final String COPY_LABEL = "퇴직금 계산 결과 복사";

  /** 참고용 고지(화면·복사 문구 공용). */
  public static final String NOTE = "참고용 예상 금액입니다. 실제 퇴직금은 퇴직 전 3개월 임금·상여금 지급 시기·연차수당 발생분·"
      + "평균임금 산정 제외 기간·통상임금·법정 상한 등에 따라 달라질 수 있습니다.";

  /** 퇴직소득세 참고용 고지. */
  public static final String TAX_NOTE = "예상 퇴직소득세는 " + TAX_BASE_YEAR + "년 시행 소득세법(제48조·제55조 제2항)과 "
      + "지방세법(제103조의13) 기준 간편 추정식입니다(근속연수공제 → 환산급여 → 환산급여공제 → 과세표준 → 기본세율 → "
      + "÷ 12 × 근속연수 → 지방소득세 10%, 단계별 원 미만 버림). 연도별 세법 개정·비과세 퇴직소득·퇴직연금 과세이연·"
      + "근속연수 제외 기간 등에 따라 달라질 수 있어 참고용입니다.";

  /** 평균임금 vs 통상임금 원칙 안내. */
  public static final String ORDINARY_WAGE_NOTE = "평균임금이 통상임금보다 적으면 통상임금을 평균임금으로 적용합니다"
      + "(근로기준법 제2조 제2항). 통상임금은 월급 ÷ 209시간 × 8시간으로 어림한 참고치입니다.";

  /** 3개월 불러오기 안내. */
  public static final String RECENT_CAPTION = "퇴직일이 속한 달의 직전 3개월(예: 4월 퇴직 → 1·2·3월, 89~92일)의 근무 기록을 "
      + "달마다 PayCal 계산식으로 합산합니다(추가 지급·차감 제외). 지금 보고 있는 근무지 필터 범위를 따릅니다.";

  /** v0.3.8: 급여소급분·일회성 정산금 제외 칸 이름. */
  public static final String EXCLUDE_LABEL = "제외할 소급·일회성 금액 (원, 선택)";
  /** v0.3.8: 급여소급분·일회성 정산금 제외 주의 안내. */
  public static final String EXCLUDE_NOTE = "과거 근무 소급 정산금·일회성 정산금은 지급 시기만 이번 3개월에 걸렸을 뿐 평균임금 산정 기간의 "
      + "임금이 아니므로 원칙적으로 평균임금(3개월 임금 총액)에서 제외합니다. 명세서에 급여소급분 같은 항목이 있으면 여기에 넣고 "
      + "[내 최근 3개월 불러오기]를 누르세요.";

  /** v0.3.8: 월급 인상 예정액 입력칸 이름. */
  public static final String RAISE_LABEL = "월급 인상 예정액 (+원, 선택)";
  /** v0.3.8: 연장수당 시급 연동 토글 이름. */
  public static final String LINK_TOGGLE_LABEL = "연장수당 시급 연동";
  /** v0.3.8: 연장수당 시급 연동 토글 설명. */
  public static final String LINK_TOGGLE_CAPTION = "켜면 월급 인상분이 기본급 비율대로 연장·야간·휴일·주휴 수당 시급에도 함께 반영되고, "
      + "끄면 기본급만 오릅니다(자동 불러오기로 최근 3개월을 불러온 경우 그 비율을 반영).";
  /** v0.3.8: 퇴직 시점 비교표 제목. */
  public static final String COMPARE_TITLE = "퇴직 시점 비교 (세전 · 퇴직소득세 · 실수령)";
  /** v0.3.8: 다음 근속연수 올림 경계까지 이 일수 안이면 절세 팁을 보여 준다. */
  public static final int BOUNDARY_TIP_DAYS = 31;
  /** v0.3.8: 비교표 행 이름. */
  public static final String ROW_BASE = "입력 퇴직일";
  public static final String ROW_PLUS_3M = "+3개월 뒤";
  public static final String ROW_BOUNDARY = "근속연수 올림 경계";
  /** v0.3.8: 퇴직 시점 비교 가정 안내. */
  public static final String COMPARE_CAPTION = "평균 월급·상여금·연차수당은 세 시점 모두 같다고 가정한 참고 비교입니다. "
      + "월급 인상 예정액을 넣으면 그 금액을 반영합니다.";
  /** v0.3.8: 최근 1년치 급여 기록 안내(상여금·연차수당 입력칸 옆). */
  public static final String ACCURACY_NOTE = "더 정확한 계산을 원하시면 연간 상여금·연차수당·월별 연장 패턴 등 최근 1년치 급여 기록이 필요해요.";

  /** 입력이 없을 때의 안내. */
  public static final String EMPTY_HINT = "입사일·예상 퇴직일을 고르고 평균 월급(또는 1일 평균임금)을 입력하면 "
      + "예상 퇴직금과 퇴직소득세를 계산합니다.";

  // ---------------------------------------------------------------- date / service days

  /**
   * 재직일수 — 입사일·퇴직일을 모두 포함(양 끝 1일)한다: {@code ChronoUnit.DAYS.between(입사일, 퇴직일) + 1}.
   * 잘못된 날짜(null·퇴직일 &lt; 입사일)는 0. 같은 날이면 1일.
   */
  public static long serviceDays(LocalDate join, LocalDate leave) {
    if (join == null || leave == null || leave.isBefore(join)) return 0L;
    long between = ChronoUnit.DAYS.between(join, leave);
    if (between < 0L) return 0L;
    return between == Long.MAX_VALUE ? Long.MAX_VALUE : between + 1L;
  }

  /** 계속근로기간 365일 이상(법정 퇴직금 대상)인지. */
  public static boolean eligible(long serviceDays) {
    return serviceDays >= ELIGIBLE_DAYS;
  }

  /** 계속근로 365일째가 되는 날(입사일 포함 365일째) — 1년 미만 D-day의 기준 날짜. */
  public static LocalDate eligibleDate(LocalDate join) {
    if (join == null) return null;
    try {
      return join.plusDays(ELIGIBLE_DAYS - 1L);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 365일까지 남은 일수(이미 365일 이상이거나 잘못된 날짜면 0). */
  public static long remainingDays(LocalDate join, LocalDate leave) {
    long days = serviceDays(join, leave);
    if (days <= 0L || days >= ELIGIBLE_DAYS) return 0L;
    return ELIGIBLE_DAYS - days;
  }

  /**
   * 1년 미만일 때의 D-day 줄 — {@code "퇴직금 지급까지 D-213일 남음 (2026-12-31)"}.
   * 365일 이상이거나 잘못된 날짜면 빈 문자열.
   */
  public static String dDayLine(LocalDate join, LocalDate leave) {
    long days = serviceDays(join, leave);
    if (days <= 0L || days >= ELIGIBLE_DAYS) return "";
    LocalDate date = eligibleDate(join);
    if (date == null) return "";
    return "퇴직금 지급까지 D-" + (ELIGIBLE_DAYS - days) + "일 남음 (" + date + ")";
  }

  /** 재직일수 + 대상 여부(또는 1년 미만 D-day) 한 줄. 잘못된 날짜면 안내. */
  public static String serviceLine(LocalDate join, LocalDate leave) {
    long days = serviceDays(join, leave);
    if (days <= 0L) return "입사일과 예상 퇴직일을 확인해 주세요 — 퇴직일이 입사일보다 앞설 수 없습니다.";
    String head = "재직 " + PayRules.won(days) + "일 (입사일·퇴직일 포함)";
    if (days >= ELIGIBLE_DAYS) return head + " · 법정 퇴직금 대상(계속근로 365일 이상)";
    return head + " · 1년 미만 — " + dDayLine(join, leave);
  }

  // ---------------------------------------------------------------- 3-month average wage

  /** 퇴직일이 속한 달의 직전 3개월(오래된 달부터). 퇴직일이 null이면 빈 배열. */
  public static YearMonth[] threeMonths(LocalDate leave) {
    if (leave == null) return new YearMonth[0];
    YearMonth lm = YearMonth.from(leave);
    return new YearMonth[] {lm.minusMonths(3), lm.minusMonths(2), lm.minusMonths(1)};
  }

  /** 직전 3개월의 총 달력 일수(89~92일). 퇴직일이 null이면 0. */
  public static int threeMonthDays(LocalDate leave) {
    YearMonth[] months = threeMonths(leave);
    if (months.length == 0) return 0;
    int days = 0;
    for (YearMonth m : months) days += m.lengthOfMonth();
    return days;
  }

  /**
   * 연간 상여금·연차수당의 3/12 가산분(고용노동부 표준 공식) — 원 단위 반올림. 0 이하면 0.
   * 3/12 = 1/4 이며, 4로 나누어떨어지지 않는 금액은 반올림한다(예: 10원 → 3원).
   */
  public static long threeOfTwelve(long annualAmount) {
    if (annualAmount <= 0L) return 0L;
    BigInteger v = BigInteger.valueOf(annualAmount).multiply(BigInteger.valueOf(3));
    return clampLong(v.add(BigInteger.valueOf(6)).divide(BigInteger.valueOf(12)));
  }

  /**
   * 1일 평균임금 = (3개월 임금 총액 + 연간 상여금 × 3/12 + 연간 연차수당 × 3/12) ÷ 3개월 총 일수(원 단위 반올림).
   * 기간 일수가 0 이하면 0. 합계는 BigInteger로 더해 넘침을 막는다.
   */
  public static long dailyAverageWage(long threeMonthWageTotal, long annualBonus, long annualLeaveAllowance, int periodDays) {
    if (periodDays <= 0) return 0L;
    BigInteger total = BigInteger.valueOf(Math.max(0L, threeMonthWageTotal))
        .add(BigInteger.valueOf(threeOfTwelve(annualBonus)))
        .add(BigInteger.valueOf(threeOfTwelve(annualLeaveAllowance)));
    return roundDiv(total, BigInteger.valueOf(periodDays));
  }

  /** 평균 월급(원/월)에서 1일 평균임금을 구한다 — 3개월 임금 총액 = 평균 월급 × 3. 입력은 {@link #MAX_WAGE}로 자른다. */
  public static long dailyAverageFromMonthly(long avgMonthlyWage, long annualBonus, long annualLeaveAllowance, int periodDays) {
    if (periodDays <= 0) return 0L;
    long monthly = clampInput(avgMonthlyWage);
    BigInteger threeMonth = BigInteger.valueOf(monthly).multiply(BigInteger.valueOf(PERIOD_MONTHS));
    return dailyAverageWage(clampLong(threeMonth), annualBonus, annualLeaveAllowance, periodDays);
  }

  // ---------------------------------------------------------------- severance pay

  /**
   * 예상 퇴직금 = 1일 평균임금 × 30일 × (재직일수 ÷ 365), 원 단위 반올림.
   * BigInteger로 곱하고 결과는 {@code Long.MAX_VALUE}에서 멈춘다(0 이하면 0).
   */
  public static long severancePay(long dailyAvgWage, long serviceDays) {
    if (dailyAvgWage <= 0L || serviceDays <= 0L) return 0L;
    BigInteger v = BigInteger.valueOf(dailyAvgWage)
        .multiply(BigInteger.valueOf(BASE_DAYS))
        .multiply(BigInteger.valueOf(serviceDays));
    return roundDiv(v, BigInteger.valueOf(DAYS_PER_YEAR));
  }

  /** 1일 통상임금 참고치 = 월급 ÷ 209시간(반올림) × 8시간 — {@link PayRate#fromMonthly}(월급)과 같은 식. */
  public static long ordinaryDailyWage(long monthlySalary) {
    if (monthlySalary <= 0L) return 0L;
    return PayRate.fromMonthly(monthlySalary).dailyWage;
  }

  // ---------------------------------------------------------------- recent 3 months from PayStore

  /** 최근 3개월 자동 집계 결과. */
  public static final class RecentThreeMonths {
    /** 직전 3개월(오래된 달부터). */
    public YearMonth[] months = new YearMonth[0];
    /** 달별 세전 합계. */
    public long[] grossByMonth = new long[0];
    /** 달별 기록 유무(근무 기록 또는 급여 발생). */
    public boolean[] hasRecord = new boolean[0];
    /** 기록이 있는 달 수(0~3). */
    public int recordedMonths;
    /** 3개월 총 일수(89~92) — 1일 평균임금의 분모. */
    public int periodDays;
    /** 기록 있는 달의 세전 합계(제외액 빼기 전). */
    public long rawTotalGross;
    /** v0.3.8: 급여소급분·일회성 정산금으로 제외한 금액. */
    public long excludedAmount;
    /** 기록 있는 달의 세전 합계(제외액 뺀 값). */
    public long totalGross;
    /** v0.3.8: 기록 있는 달의 시급 연동 수당 합(연장·야간·휴일·특근 가산 + 주휴수당) — 인상 시뮬레이터 비율용. */
    public long linkedGross;
    /** 기록 있는 달 기준 평균 월급(세전 합계 ÷ 기록 있는 달 수, 반올림). */
    public long avgMonthlyWage;

    /** v0.3.8: 월평균 시급 연동 수당(연장·야간·휴일·특근 가산 + 주휴수당). */
    public long linkedMonthlyWage() {
      return recordedMonths > 0 ? Math.round(linkedGross / (double) recordedMonths) : 0L;
    }

    /** 3개월 모두 기록이 있는지. */
    public boolean complete() {
      return months.length > 0 && recordedMonths == months.length;
    }

    /** "2026-01 ~ 2026-03" — 3개월 범위. */
    public String periodLabel() {
      if (months.length == 0) return "";
      return months[0] + " ~ " + months[months.length - 1];
    }

    /** 기록 없는 달 이름들 "2026-03" / "2026-02, 2026-03" — 없으면 빈 문자열. */
    public String missingMonthsLabel() {
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < months.length; i++) {
        if (hasRecord[i]) continue;
        if (sb.length() > 0) sb.append(", ");
        sb.append(months[i]);
      }
      return sb.toString();
    }

    /** 불러오기 결과 안내(완전·부족·기록 없음) — 정직하게 몇 개월치인지, 소급·일회성 제외를 적는다. */
    public String loadLine() {
      if (months.length == 0) return "예상 퇴직일을 먼저 고르세요.";
      if (recordedMonths <= 0) return "최근 3개월(" + periodLabel() + ")에 근무 기록이 없어 불러올 수 없습니다.";
      String excluded = excludedAmount > 0L
          ? " (급여소급분·일회성 " + PayRules.won(excludedAmount) + "원 제외: " + PayRules.won(rawTotalGross)
              + "원 → " + PayRules.won(totalGross) + "원)" : "";
      if (complete()) {
        return "최근 3개월(" + periodLabel() + " · " + periodDays + "일) 3개월치 기록: 세전 합계 "
            + PayRules.won(totalGross) + "원" + excluded + " → 평균 월급 " + PayRules.won(avgMonthlyWage) + "원을 채웠습니다.";
      }
      return "최근 3개월(" + periodLabel() + " · " + periodDays + "일) 중 기록이 있는 " + recordedMonths
          + "개월치만 집계했습니다(" + missingMonthsLabel() + " 기록 없음): 세전 합계 " + PayRules.won(totalGross)
          + "원" + excluded + " → 평균 월급 " + PayRules.won(avgMonthlyWage) + "원을 채웠습니다. 기록 없는 달은 0원으로 보고 3개월 "
          + periodDays + "일로 나눕니다.";
    }
  }

  /**
   * 퇴직일 직전 3개월(퇴직일이 속한 달의 직전 3개월)의 실제 근무 기록을 달마다 {@link PayCalculator#calculate}로
   * 계산해 세전 합계를 집계한다(추가 지급·차감 제외). 근무지 필터가 있으면 그 범위만.
   * 기록은 근무 기록이 있거나 급여가 발생한 달(월급제 고정급 포함)을 센다.
   */
  public static RecentThreeMonths recentThreeMonths(List<Workplace> workplaces, List<Shift> shifts,
      LocalDate leaveDate, String filterWorkplaceId) {
    return recentThreeMonths(workplaces, shifts, leaveDate, filterWorkplaceId, 0L);
  }

  /**
   * v0.3.8: 급여소급분·일회성 정산금 {@code excludeAmount}를 3개월 세전 합계에서 뺀 뒤 평균 월급을 구한다.
   * 소급 정산금은 지급 시기만 이번 3개월에 걸렸을 뿐 평균임금 산정 기간의 임금이 아니므로 원칙적으로 제외한다.
   */
  public static RecentThreeMonths recentThreeMonths(List<Workplace> workplaces, List<Shift> shifts,
      LocalDate leaveDate, String filterWorkplaceId, long excludeAmount) {
    RecentThreeMonths rec = new RecentThreeMonths();
    YearMonth[] months = threeMonths(leaveDate);
    if (months.length == 0) return rec;
    int n = months.length;
    rec.months = months;
    rec.grossByMonth = new long[n];
    rec.hasRecord = new boolean[n];
    int days = 0;
    int recorded = 0;
    long total = 0L;
    long linked = 0L;
    for (int i = 0; i < n; i++) {
      YearMonth ym = months[i];
      days += ym.lengthOfMonth();
      LocalDate from = ym.atDay(1);
      LocalDate toExclusive = ym.plusMonths(1).atDay(1);
      PayCalculator.Result r;
      try {
        r = PayCalculator.calculate(workplaces, shifts, from, toExclusive, filterWorkplaceId, null, null);
      } catch (RuntimeException e) {
        continue;
      }
      long gross = Math.max(0L, r.gross);
      rec.grossByMonth[i] = gross;
      rec.hasRecord[i] = r.shiftCount > 0 || gross > 0L;
      if (rec.hasRecord[i]) {
        recorded++;
        total = satAdd(total, gross);
        long monthLinked = Math.max(0L, r.overtimeExtra) + Math.max(0L, r.nightExtra) + Math.max(0L, r.holidayExtra)
            + Math.max(0L, r.specialWorkExtra) + Math.max(0L, r.weeklyAllowance);
        linked = satAdd(linked, monthLinked);
      }
    }
    rec.periodDays = days;
    rec.recordedMonths = recorded;
    rec.rawTotalGross = total;
    rec.linkedGross = linked;
    long exclude = Math.max(0L, Math.min(total, clampInput(excludeAmount)));
    rec.excludedAmount = exclude;
    rec.totalGross = Math.max(0L, total - exclude);
    rec.avgMonthlyWage = recorded > 0 ? Math.round(rec.totalGross / (double) recorded) : 0L;
    return rec;
  }

  // ---------------------------------------------------------------- severance income tax

  /** 퇴직소득세 계산 결과(참고용). */
  public static final class Tax {
    /** 퇴직급여(퇴직금). */
    public long severancePay;
    /** 근속연수(1년 미만 기간은 1년으로 올림). */
    public int serviceYears;
    /** 근속연수공제. */
    public long serviceDeduction;
    /** 환산급여. */
    public long convertedWage;
    /** 환산급여공제. */
    public long convertedDeduction;
    /** 퇴직소득 과세표준. */
    public long taxBase;
    /** 적용 기본세율(%). */
    public int ratePct;
    /** 환산산출세액. */
    public long convertedTax;
    /** 퇴직소득 산출세액(= 퇴직소득세). */
    public long incomeTax;
    /** 개인지방소득세(소득세의 10%). */
    public long localTax;
    /** 세금 합계. */
    public long totalTax;
    /** 세후 실수령 퇴직금. */
    public long netPay;

    /** "예상 퇴직소득세 1,120,000원 · 지방소득세 112,000원 · 세후 실수령 98,768,000원 (근속 20년 기준, 참고용)". */
    public String line() {
      if (severancePay <= 0L) return "";
      return "예상 퇴직소득세 " + PayRules.won(incomeTax) + "원 · 지방소득세 " + PayRules.won(localTax)
          + "원 · 세후 실수령 " + PayRules.won(netPay) + "원 (근속 " + serviceYears + "년 기준, 참고용)";
    }

    /** 단계별 계산 근거 한 줄 — 복사 문구·결과 줄에 포함. */
    public String detailLine() {
      if (severancePay <= 0L) return "";
      return "퇴직소득세 계산: 근속연수 " + serviceYears + "년 · 근속연수공제 " + PayRules.won(serviceDeduction)
          + "원 → 환산급여 " + PayRules.won(convertedWage) + "원 → 환산급여공제 " + PayRules.won(convertedDeduction)
          + "원 → 과세표준 " + PayRules.won(taxBase) + "원 (기본세율 " + ratePct + "%) → 산출세액 "
          + PayRules.won(incomeTax) + "원 + 지방소득세 " + PayRules.won(localTax) + "원";
    }
  }

  /**
   * 근속연수(소득세법 제48조) — 입사일부터 퇴직일까지의 기간에서 1년 미만의 기간이 있으면 1년으로 올린다
   * (예: 9년 2개월 → 10년, 6개월 → 1년). 잘못된 날짜면 0.
   */
  public static int taxServiceYears(LocalDate join, LocalDate leave) {
    if (join == null || leave == null || leave.isBefore(join)) return 0;
    if (serviceDays(join, leave) <= 0L) return 0;
    try {
      long years = ChronoUnit.YEARS.between(join, leave);
      if (years < 0L) years = 0L;
      if (join.plusYears(years).isBefore(leave)) years += 1L;
      if (years < 1L) years = 1L;
      return years > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) years;
    } catch (RuntimeException e) {
      return 1;
    }
  }

  /**
   * 대한민국 퇴직소득세 간편 추정식(소득세법 제48조·제55조 제2항, 지방세법 제103조의13 — 2026년 시행 기준).
   *
   * <ol>
   *   <li>근속연수공제 — 5년 이하 100만×연수, 10년 이하 500만+200만×(연수−5), 20년 이하 1,500만+250만×(연수−10),
   *       20년 초과 4,000만+300만×(연수−20). 퇴직소득금액을 넘지 않는다.</li>
   *   <li>환산급여 = (퇴직소득금액 − 근속연수공제) × 12 ÷ 근속연수.</li>
   *   <li>환산급여공제 — 800만 이하 전액, 7,000만 이하 800만+(초과×60%), 1억 이하 4,520만+(초과×55%),
   *       3억 이하 6,170만+(초과×45%), 3억 초과 1억 5,170만+(초과×35%).</li>
   *   <li>과세표준 = 환산급여 − 환산급여공제.</li>
   *   <li>기본세율(8단계) — 과세표준×세율 − 누진공제 → 환산산출세액.</li>
   *   <li>퇴직소득 산출세액 = 환산산출세액 ÷ 12 × 근속연수.</li>
   *   <li>지방소득세 = 산출세액 × 10%.</li>
   * </ol>
   *
   * <p>단계별 원 미만 버림(BigInteger 정수 나눗셈). 퇴직급여가 0 이하면 세금 0.
   */
  public static Tax severanceTax(long severancePay, int serviceYears) {
    Tax t = new Tax();
    long pay = Math.max(0L, severancePay);
    int years = Math.max(1, serviceYears);
    t.severancePay = pay;
    t.serviceYears = years;
    if (pay <= 0L) return t;

    BigInteger bPay = BigInteger.valueOf(pay);
    BigInteger bYears = BigInteger.valueOf(years);
    BigInteger b100 = BigInteger.valueOf(100);

    // 1) 근속연수공제
    BigInteger serviceDed;
    if (years <= 5) {
      serviceDed = BigInteger.valueOf(1_000_000L).multiply(bYears);
    } else if (years <= 10) {
      serviceDed = BigInteger.valueOf(5_000_000L)
          .add(BigInteger.valueOf(2_000_000L).multiply(bYears.subtract(BigInteger.valueOf(5))));
    } else if (years <= 20) {
      serviceDed = BigInteger.valueOf(15_000_000L)
          .add(BigInteger.valueOf(2_500_000L).multiply(bYears.subtract(BigInteger.valueOf(10))));
    } else {
      serviceDed = BigInteger.valueOf(40_000_000L)
          .add(BigInteger.valueOf(3_000_000L).multiply(bYears.subtract(BigInteger.valueOf(20))));
    }
    if (serviceDed.compareTo(bPay) > 0) serviceDed = bPay;
    t.serviceDeduction = clampLong(serviceDed);

    // 2) 환산급여 = (퇴직소득금액 − 근속연수공제) × 12 ÷ 근속연수
    BigInteger converted = bPay.subtract(serviceDed).multiply(BigInteger.valueOf(12)).divide(bYears);
    t.convertedWage = clampLong(converted);

    // 3) 환산급여공제
    BigInteger convertedDed;
    BigInteger b8m = BigInteger.valueOf(8_000_000L);
    BigInteger b70m = BigInteger.valueOf(70_000_000L);
    BigInteger b100m = BigInteger.valueOf(100_000_000L);
    BigInteger b300m = BigInteger.valueOf(300_000_000L);
    if (converted.compareTo(b8m) <= 0) {
      convertedDed = converted;
    } else if (converted.compareTo(b70m) <= 0) {
      convertedDed = b8m.add(converted.subtract(b8m).multiply(BigInteger.valueOf(60)).divide(b100));
    } else if (converted.compareTo(b100m) <= 0) {
      convertedDed = BigInteger.valueOf(45_200_000L)
          .add(converted.subtract(b70m).multiply(BigInteger.valueOf(55)).divide(b100));
    } else if (converted.compareTo(b300m) <= 0) {
      convertedDed = BigInteger.valueOf(61_700_000L)
          .add(converted.subtract(b100m).multiply(BigInteger.valueOf(45)).divide(b100));
    } else {
      convertedDed = BigInteger.valueOf(151_700_000L)
          .add(converted.subtract(b300m).multiply(BigInteger.valueOf(35)).divide(b100));
    }
    if (convertedDed.compareTo(converted) > 0) convertedDed = converted;
    t.convertedDeduction = clampLong(convertedDed);

    // 4) 과세표준
    BigInteger taxBase = converted.subtract(convertedDed);
    if (taxBase.signum() < 0) taxBase = BigInteger.ZERO;
    t.taxBase = clampLong(taxBase);

    // 5) 기본세율(소득세법 제55조 제1항) — 과세표준×세율 − 누진공제
    int rate;
    long progressiveDeduction;
    BigInteger b14m = BigInteger.valueOf(14_000_000L);
    BigInteger b50m = BigInteger.valueOf(50_000_000L);
    BigInteger b88m = BigInteger.valueOf(88_000_000L);
    BigInteger b150m = BigInteger.valueOf(150_000_000L);
    BigInteger b500m = BigInteger.valueOf(500_000_000L);
    BigInteger b1000m = BigInteger.valueOf(1_000_000_000L);
    if (taxBase.compareTo(b14m) <= 0) {
      rate = 6; progressiveDeduction = 0L;
    } else if (taxBase.compareTo(b50m) <= 0) {
      rate = 15; progressiveDeduction = 1_260_000L;
    } else if (taxBase.compareTo(b88m) <= 0) {
      rate = 24; progressiveDeduction = 5_760_000L;
    } else if (taxBase.compareTo(b150m) <= 0) {
      rate = 35; progressiveDeduction = 15_440_000L;
    } else if (taxBase.compareTo(b300m) <= 0) {
      rate = 38; progressiveDeduction = 19_940_000L;
    } else if (taxBase.compareTo(b500m) <= 0) {
      rate = 40; progressiveDeduction = 25_940_000L;
    } else if (taxBase.compareTo(b1000m) <= 0) {
      rate = 42; progressiveDeduction = 35_940_000L;
    } else {
      rate = 45; progressiveDeduction = 65_940_000L;
    }
    BigInteger convertedTax = taxBase.multiply(BigInteger.valueOf(rate)).divide(b100)
        .subtract(BigInteger.valueOf(progressiveDeduction));
    if (convertedTax.signum() < 0) convertedTax = BigInteger.ZERO;
    t.ratePct = rate;
    t.convertedTax = clampLong(convertedTax);

    // 6) 퇴직소득 산출세액 = 환산산출세액 ÷ 12 × 근속연수
    BigInteger incomeTax = convertedTax.multiply(bYears).divide(BigInteger.valueOf(12));
    // 7) 지방소득세 = 산출세액 × 10%
    BigInteger localTax = incomeTax.multiply(BigInteger.valueOf(LOCAL_TAX_PCT)).divide(b100);
    BigInteger totalTax = incomeTax.add(localTax);
    t.incomeTax = clampLong(incomeTax);
    t.localTax = clampLong(localTax);
    t.totalTax = clampLong(totalTax);
    t.netPay = clampLong(bPay.subtract(totalTax));
    return t;
  }

  // ---------------------------------------------------------------- v0.3.8: 퇴직 시점 비교 · 월급 인상 시뮬레이터

  /** 비교표 한 줄(퇴직 시점 하나)의 계산 결과. */
  public static final class Scenario {
    /** 행 이름 — 입력 퇴직일 / +3개월 뒤 / 근속연수 올림 경계. */
    public String label = "";
    public LocalDate leaveDate;
    public long serviceDays;
    public int taxServiceYears;
    /** 세전 퇴직금. */
    public long severancePay;
    /** 퇴직소득세(국세). */
    public long incomeTax;
    /** 개인지방소득세. */
    public long localTax;
    /** 세후 실수령. */
    public long netPay;
    /** 근속연수 올림 경계 행인지. */
    public boolean boundary;

    /** "① 2026-12-28 (입력 퇴직일) · 재직 365일 · 근속 1년: 세전 2,500,000원 · 퇴직소득세(지방세 포함) 0원 · 실수령 2,500,000원". */
    public String line(int index) {
      String num = index == 0 ? "①" : (index == 1 ? "②" : "③");
      return num + " " + leaveDate + " (" + label + ") · 재직 " + PayRules.won(serviceDays) + "일 · 근속 "
          + taxServiceYears + "년: 세전 " + PayRules.won(severancePay) + "원 · 퇴직소득세(지방세 포함) "
          + PayRules.won(incomeTax + localTax) + "원 · 실수령 " + PayRules.won(netPay) + "원";
    }

    /** 세금 합계(국세 + 지방소득세). */
    public long totalTax() {
      return incomeTax + localTax;
    }
  }

  /** 퇴직 시점 비교·월급 인상 시뮬레이터 결과. */
  public static final class Comparison {
    /** 비교 행 — ① 입력 퇴직일, ② +3개월 뒤, ③ 근속연수 올림 경계(+ 날짜 유효). */
    public Scenario[] rows = new Scenario[0];
    /** 다음 근속연수 올림 경계일(없으면 null). */
    public LocalDate boundaryDate;
    /** 입력 퇴직일부터 경계일까지 남은 일수. */
    public long daysToBoundary;
    /** 입력 평균 월급. */
    public long avgMonthlyWage;
    /** 인상 반영 후 평균 월급(인상이 없으면 입력값과 같다). */
    public long raisedMonthlyWage;
    public long raise;
    public boolean linkOvertime;
    /** 인상 반영 한 줄(인상이 0이면 빈 문자열). */
    public String raiseLine = "";
    /** 절세 팁 한 줄(경계일이 가깝지 않으면 빈 문자열). */
    public String tipLine = "";

    public boolean hasTip() {
      return tipLine != null && !tipLine.isEmpty();
    }

    /** 비교표 본문(제목·인상 줄·세 행·절세 팁). */
    public String text() {
      StringBuilder sb = new StringBuilder();
      sb.append(COMPARE_TITLE);
      if (raiseLine != null && !raiseLine.isEmpty()) sb.append('\n').append(raiseLine);
      for (int i = 0; i < rows.length; i++) sb.append('\n').append(rows[i].line(i));
      if (rows.length == 0) sb.append('\n').append(EMPTY_HINT);
      if (tipLine != null && !tipLine.isEmpty()) sb.append('\n').append(tipLine);
      return sb.toString();
    }
  }

  /**
   * 월급 인상 예정액(+원)을 반영한 평균 월급.
   *
   * <ul>
   *   <li>{@code linkOvertime=false}(기본급만): 평균 월급 + 인상액.</li>
   *   <li>{@code linkOvertime=true}(연장수당 시급 연동): 기본급 부분 {@code B = 평균 월급 − 시급 연동 수당}이
   *       {@code B + R}이 되면 같은 비율 {@code (B + R) ÷ B}로 연장·야간·휴일·주휴 수당도 함께 올라
   *       새 평균 월급 = 평균 월급 × (B + R) ÷ B (원 단위 반올림). 자동 불러오기로 시급 연동 수당을 모르면
   *       {@code B = 평균 월급}으로 보아 기본급만과 같은 값이 된다.</li>
   * </ul>
   */
  public static long raiseMonthlyWage(long avgMonthlyWage, long linkedMonthlyWage, long raise, boolean linkOvertime) {
    long m = clampInput(avgMonthlyWage);
    long r = clampInput(raise);
    if (m <= 0L || r <= 0L) return m;
    if (!linkOvertime) return Math.min(MAX_WAGE, satAdd(m, r));
    long linked = Math.max(0L, Math.min(m, linkedMonthlyWage));
    long base = m - linked;
    if (base <= 0L) return Math.min(MAX_WAGE, satAdd(m, r));
    BigInteger num = BigInteger.valueOf(m).multiply(BigInteger.valueOf(base).add(BigInteger.valueOf(r)));
    return Math.min(MAX_WAGE, roundDiv(num, BigInteger.valueOf(base)));
  }

  /**
   * 다음 근속연수 올림 경계일 — 그 날 퇴직하면 소득세법 제48조의 근속연수가 1년 올라가는 날(1년 미만 올림).
   * 예: 입사 2023-01-01·퇴직 2026-01-01(근속 3년)이면 경계일은 2026-01-02(근속 3년 1일 → 4년).
   * 날짜가 잘못됐으면 null.
   */
  public static LocalDate nextTaxYearsBoundary(LocalDate join, LocalDate leave) {
    if (join == null || leave == null || leave.isBefore(join)) return null;
    int years = taxServiceYears(join, leave);
    if (years <= 0) return null;
    try {
      LocalDate d = join.plusYears(years).plusDays(1);
      for (int i = 0; i < 4 && !d.isAfter(leave); i++) {
        years++;
        d = join.plusYears(years).plusDays(1);
      }
      return d.isAfter(leave) ? d : null;
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * 퇴직 시점 비교 — ① 입력 퇴직일 ② +3개월 뒤 ③ 다음 근속연수 올림 경계일의 세전·예상 퇴직소득세·실수령.
   * 월급 인상 예정액이 있으면 세 시점 모두 인상 후 평균 월급({@link #raiseMonthlyWage})으로 계산한다.
   * 경계일까지 {@link #BOUNDARY_TIP_DAYS}일 이내이고 근속연수가 실제로 올라가면 절세 팁 한 줄을 채운다.
   */
  public static Comparison compareLeaveDates(LocalDate join, LocalDate leave, long avgMonthlyWage,
      long annualBonus, long annualLeaveAllowance, long raise, boolean linkOvertime, long linkedMonthlyWage) {
    Comparison c = new Comparison();
    long m = clampInput(avgMonthlyWage);
    long r = clampInput(raise);
    c.avgMonthlyWage = m;
    c.raise = r;
    c.linkOvertime = linkOvertime;
    c.raisedMonthlyWage = r > 0L ? raiseMonthlyWage(m, linkedMonthlyWage, r, linkOvertime) : m;
    if (r > 0L) {
      c.raiseLine = "월급 +" + PayRules.won(r) + "원 인상 반영(" + (linkOvertime ? "연장수당 시급 연동" : "기본급만")
          + "): 평균 월급 " + PayRules.won(m) + "원 → " + PayRules.won(c.raisedMonthlyWage) + "원";
    }
    if (join == null || leave == null || leave.isBefore(join) || m <= 0L) return c;
    List<Scenario> list = new ArrayList<>();
    LocalDate plus3 = null;
    try {
      plus3 = leave.plusMonths(3);
    } catch (RuntimeException ignored) {
    }
    LocalDate boundary = nextTaxYearsBoundary(join, leave);
    c.boundaryDate = boundary;
    if (boundary != null) {
      try {
        c.daysToBoundary = Math.max(0L, ChronoUnit.DAYS.between(leave, boundary));
      } catch (RuntimeException ignored) {
      }
    }
    list.add(scenario(join, leave, ROW_BASE, c.raisedMonthlyWage, annualBonus, annualLeaveAllowance, false));
    if (plus3 != null) {
      list.add(scenario(join, plus3, ROW_PLUS_3M, c.raisedMonthlyWage, annualBonus, annualLeaveAllowance, false));
    }
    if (boundary != null) {
      list.add(scenario(join, boundary, ROW_BOUNDARY, c.raisedMonthlyWage, annualBonus, annualLeaveAllowance, true));
    }
    c.rows = list.toArray(new Scenario[0]);
    if (boundary != null && c.daysToBoundary >= 1L && c.daysToBoundary <= BOUNDARY_TIP_DAYS && list.size() >= 3) {
      Scenario nowRow = list.get(0);
      Scenario boundaryRow = list.get(list.size() - 1);
      if (boundaryRow.taxServiceYears > nowRow.taxServiceYears) {
        Tax taxNow = severanceTax(nowRow.severancePay, nowRow.taxServiceYears);
        Tax taxBound = severanceTax(boundaryRow.severancePay, boundaryRow.taxServiceYears);
        long dedDiff = Math.max(0L, taxBound.serviceDeduction - taxNow.serviceDeduction);
        long taxNowTotal = taxNow.totalTax;
        long taxBoundTotal = taxBound.totalTax;
        long savings = taxNowTotal - taxBoundTotal;
        String when = c.daysToBoundary == 1L ? "딱 하루 더 채우면" : c.daysToBoundary + "일 더 채우면";
        String change = "(" + boundary + " 퇴직) 근속연수 " + nowRow.taxServiceYears + "년 → "
            + boundaryRow.taxServiceYears + "년";
        if (dedDiff > 0L && savings > 0L) {
          c.tipLine = "절세 팁: " + when + " " + change + ", 근속연수공제가 " + PayRules.won(dedDiff)
              + "원 늘어 예상 퇴직소득세가 " + PayRules.won(savings) + "원 줄어듭니다.";
        } else if (dedDiff > 0L && taxNowTotal == 0L && taxBoundTotal == 0L) {
          c.tipLine = "절세 팁: " + when + " " + change + ", 근속연수공제가 " + PayRules.won(dedDiff)
              + "원 늘어납니다(두 시점 모두 예상 퇴직소득세 0원).";
        } else if (dedDiff > 0L) {
          c.tipLine = "절세 팁: " + when + " " + change + ", 근속연수공제가 " + PayRules.won(dedDiff)
              + "원 늘어납니다(예상 퇴직소득세 " + PayRules.won(taxNowTotal) + "원 → " + PayRules.won(taxBoundTotal) + "원).";
        }
      }
    }
    return c;
  }

  /** 비교 행 하나 — 같은 평균 월급·상여·연차수당으로 퇴직일만 바꿔 다시 계산한다. */
  private static Scenario scenario(LocalDate join, LocalDate d, String label, long monthly, long bonus,
      long leaveAllowance, boolean boundary) {
    Scenario s = new Scenario();
    s.label = label;
    s.leaveDate = d;
    s.boundary = boundary;
    s.serviceDays = serviceDays(join, d);
    s.taxServiceYears = taxServiceYears(join, d);
    long daily = dailyAverageFromMonthly(monthly, bonus, leaveAllowance, threeMonthDays(d));
    s.severancePay = severancePay(daily, s.serviceDays);
    if (s.severancePay > 0L && s.taxServiceYears > 0) {
      Tax t = severanceTax(s.severancePay, s.taxServiceYears);
      s.incomeTax = t.incomeTax;
      s.localTax = t.localTax;
      s.netPay = t.netPay;
    } else {
      s.netPay = s.severancePay;
    }
    return s;
  }

  // ---------------------------------------------------------------- quote (UI & copy)

  /** 퇴직금 정밀 계산 한 벌 — 화면 줄·복사 문구를 모두 여기서 만든다. */
  public static final class Quote {
    public LocalDate joinDate;
    public LocalDate leaveDate;
    /** 재직일수(입사일·퇴직일 포함). */
    public long serviceDays;
    /** 계속근로 365일 이상(법정 퇴직금 대상). */
    public boolean eligible;
    /** 1년 미만이면 "퇴직금 지급까지 D-N일 남음 (YYYY-MM-DD)", 아니면 빈 문자열. */
    public String dDayLine = "";
    /** 직전 3개월 총 일수(89~92). */
    public int periodDays;
    /** 평균 월급(원/월) 입력·불러오기 값. */
    public long avgMonthlyWage;
    /** 연간 상여금(원/년). */
    public long annualBonus;
    /** 연간 연차수당(원/년). */
    public long annualLeaveAllowance;
    /** 3개월 임금 총액 = 평균 월급 × 3. */
    public long threeMonthWage;
    /** 상여금 3/12 가산분. */
    public long bonusAdd;
    /** 연차수당 3/12 가산분. */
    public long leaveAdd;
    /** 3개월 임금 + 3/12 가산 합계(자동 계산일 때). */
    public long totalWage;
    /** 평균 월급·상여·연차·3개월 일수로 자동 계산한 1일 평균임금. */
    public long derivedDailyWage;
    /** 최종 1일 평균임금(직접 입력이 있으면 그 값). */
    public long dailyAvgWage;
    /** 1일 평균임금을 자동 계산값 대신 직접 입력한 상태인지. */
    public boolean dailyOverridden;
    /** 평균 월급 없이 1일 평균임금만 직접 입력한 상태인지. */
    public boolean directDaily;
    /** 예상 퇴직금. */
    public long severancePay;
    /** 1일 통상임금 참고치(월급 ÷ 209시간 × 8시간). */
    public long ordinaryDailyWage;
    /** 통상임금이 평균임금보다 클 때 통상임금을 적용한 참고 퇴직금. */
    public long ordinarySeverancePay;
    /** 예상 퇴직소득세(퇴직금·근속연수가 있을 때만, 없으면 null). */
    public Tax tax;

    /** 재직일수·대상 여부(또는 1년 미만 D-day) 한 줄. */
    public String serviceLine() {
      return Severance.serviceLine(joinDate, leaveDate);
    }

    /** 1일 평균임금 계산 근거 한 줄. */
    public String basisLine() {
      if (avgMonthlyWage > 0L && !dailyOverridden && periodDays > 0) {
        return "1일 평균임금 " + PayRules.won(dailyAvgWage) + "원 = (3개월 임금 " + PayRules.won(threeMonthWage)
            + "원 + 상여 3/12 " + PayRules.won(bonusAdd) + "원 + 연차수당 3/12 " + PayRules.won(leaveAdd)
            + "원) ÷ " + periodDays + "일";
      }
      if (avgMonthlyWage > 0L && dailyOverridden) {
        return "1일 평균임금 " + PayRules.won(dailyAvgWage) + "원 (직접 입력 · 평균 월급 기준 자동 계산값 "
            + PayRules.won(derivedDailyWage) + "원)";
      }
      if (dailyAvgWage > 0L) return "1일 평균임금 " + PayRules.won(dailyAvgWage) + "원 (직접 입력)";
      return "";
    }

    /** 예상 퇴직금 한 줄(계산식 포함). */
    public String severanceLine() {
      if (dailyAvgWage <= 0L || serviceDays <= 0L) return "";
      String core = "1일 평균임금 " + PayRules.won(dailyAvgWage) + "원 × 30일 × " + PayRules.won(serviceDays) + "일 ÷ 365";
      if (eligible) return "예상 퇴직금 " + PayRules.won(severancePay) + "원 (" + core + ")";
      return "참고 예상 퇴직금 " + PayRules.won(severancePay) + "원 (1년 미만 — 법정 퇴직금 대상 아님 · " + core + ")";
    }

    /** 예상 퇴직소득세·지방소득세·세후 실수령 한 줄. */
    public String taxLine() {
      return tax == null ? "" : tax.line();
    }

    /** 퇴직소득세 단계별 계산 근거 한 줄. */
    public String taxDetailLine() {
      return tax == null ? "" : tax.detailLine();
    }

    /** 평균임금 vs 통상임금 안내(통상임금이 더 크면 통상임금 적용 참고 금액까지). */
    public String ordinaryLine() {
      if (ordinaryDailyWage <= 0L) return "";
      if (dailyAvgWage > 0L && ordinaryDailyWage > dailyAvgWage) {
        return "1일 통상임금 약 " + PayRules.won(ordinaryDailyWage) + "원이 평균임금보다 큽니다 — 통상임금을 적용하면 예상 퇴직금 "
            + PayRules.won(ordinarySeverancePay) + "원 (근로기준법 제2조 제2항)";
      }
      if (dailyAvgWage > 0L) {
        return "1일 통상임금 약 " + PayRules.won(ordinaryDailyWage)
            + "원 (평균임금이 통상임금보다 적으면 통상임금을 적용합니다 — 근로기준법 제2조 제2항)";
      }
      return "";
    }

    /** 화면 결과 줄(재직일수·근거·퇴직금·세금·통상임금). */
    public String uiText() {
      List<String> lines = new ArrayList<>();
      lines.add(serviceLine());
      if (dailyAvgWage <= 0L || serviceDays <= 0L) {
        if (serviceDays > 0L) lines.add(EMPTY_HINT);
      } else {
        addIf(lines, basisLine());
        addIf(lines, severanceLine());
        addIf(lines, taxLine());
        addIf(lines, taxDetailLine());
        addIf(lines, ordinaryLine());
      }
      return joinLines(lines);
    }

    /** [퇴직금 계산 결과 복사] 원탭 문구 — 계산 근거 줄과 참고용 고지 포함. */
    public String summaryText() {
      StringBuilder sb = new StringBuilder();
      sb.append("[PayCal] 퇴직금 계산 결과 (참고용)\n");
      if (joinDate != null) {
        sb.append("입사일: ").append(joinDate).append(" · 예상 퇴직일: ")
            .append(leaveDate == null ? "" : leaveDate).append('\n');
      }
      sb.append(serviceLine()).append('\n');
      if (dailyAvgWage > 0L && serviceDays > 0L) {
        addLine(sb, basisLine());
        addLine(sb, severanceLine());
        addLine(sb, taxLine());
        addLine(sb, taxDetailLine());
        addLine(sb, ordinaryLine());
      } else {
        sb.append(EMPTY_HINT).append('\n');
      }
      sb.append(ORDINARY_WAGE_NOTE).append('\n');
      sb.append(NOTE).append('\n');
      sb.append(TAX_NOTE).append('\n');
      sb.append(ACCURACY_NOTE).append('\n');
      return sb.toString();
    }
  }

  /**
   * 퇴직금 정밀 계산 한 벌.
   *
   * @param avgMonthlyWage 평균 월급(원/월) — 0이하면 1일 평균임금 직접 입력 모드
   * @param avgDailyWage 1일 평균임금 칸 값 — 0이하면 평균 월급에서 자동 계산, 값이 자동 계산값과 다르면 직접 입력으로 본다
   * @param annualBonus 연간 상여금(원/년, 선택)
   * @param annualLeaveAllowance 연간 연차수당(원/년, 선택)
   * @param monthlySalaryForOrdinary 통상임금 참고치 계산용 월급(원/월) — 0이하면 통상임금 비교 안 함
   */
  public static Quote calculate(LocalDate join, LocalDate leave, long avgMonthlyWage, long avgDailyWage,
      long annualBonus, long annualLeaveAllowance, long monthlySalaryForOrdinary) {
    Quote q = new Quote();
    q.joinDate = join;
    q.leaveDate = leave;
    q.serviceDays = serviceDays(join, leave);
    q.eligible = eligible(q.serviceDays);
    q.dDayLine = dDayLine(join, leave);
    q.periodDays = threeMonthDays(leave);
    q.avgMonthlyWage = clampInput(avgMonthlyWage);
    q.annualBonus = clampInput(annualBonus);
    q.annualLeaveAllowance = clampInput(annualLeaveAllowance);
    if (q.avgMonthlyWage > 0L) {
      q.threeMonthWage = clampLong(BigInteger.valueOf(q.avgMonthlyWage).multiply(BigInteger.valueOf(PERIOD_MONTHS)));
      q.bonusAdd = threeOfTwelve(q.annualBonus);
      q.leaveAdd = threeOfTwelve(q.annualLeaveAllowance);
      q.totalWage = satAdd(satAdd(q.threeMonthWage, q.bonusAdd), q.leaveAdd);
      q.derivedDailyWage = dailyAverageFromMonthly(q.avgMonthlyWage, q.annualBonus, q.annualLeaveAllowance, q.periodDays);
    }
    long givenDaily = clampInput(avgDailyWage);
    if (givenDaily > 0L) {
      q.dailyAvgWage = givenDaily;
      q.dailyOverridden = q.avgMonthlyWage > 0L && givenDaily != q.derivedDailyWage;
      q.directDaily = q.avgMonthlyWage <= 0L;
    } else {
      q.dailyAvgWage = q.derivedDailyWage;
    }
    q.severancePay = severancePay(q.dailyAvgWage, q.serviceDays);
    q.ordinaryDailyWage = ordinaryDailyWage(monthlySalaryForOrdinary);
    if (q.ordinaryDailyWage > q.dailyAvgWage && q.serviceDays > 0L) {
      q.ordinarySeverancePay = severancePay(q.ordinaryDailyWage, q.serviceDays);
    }
    int years = taxServiceYears(join, leave);
    if (q.serviceDays > 0L && q.severancePay > 0L && years > 0) {
      q.tax = severanceTax(q.severancePay, years);
    }
    return q;
  }

  // ---------------------------------------------------------------- numeric helpers

  /** 입력 상한 {@link #MAX_WAGE}로 자르고 음수는 0. */
  static long clampInput(long v) {
    if (v <= 0L) return 0L;
    return Math.min(MAX_WAGE, v);
  }

  static long clampLong(BigInteger v) {
    if (v == null || v.signum() <= 0) return 0L;
    BigInteger max = BigInteger.valueOf(Long.MAX_VALUE);
    return v.compareTo(max) > 0 ? Long.MAX_VALUE : v.longValue();
  }

  /** 음이 아닌 정수 나눗셈 반올림(사사오입): (num × 2 + den) ÷ (2 × den). */
  static long roundDiv(BigInteger num, BigInteger den) {
    if (num == null || den == null || num.signum() <= 0 || den.signum() <= 0) return 0L;
    return clampLong(num.shiftLeft(1).add(den).divide(den.shiftLeft(1)));
  }

  /** 포화 덧셈. */
  static long satAdd(long a, long b) {
    if (a <= 0L) return Math.max(0L, b);
    if (b <= 0L) return a;
    if (Long.MAX_VALUE - a < b) return Long.MAX_VALUE;
    return a + b;
  }

  private static void addIf(List<String> lines, String s) {
    if (s != null && !s.isEmpty()) lines.add(s);
  }

  private static void addLine(StringBuilder sb, String s) {
    if (s != null && !s.isEmpty()) sb.append(s).append('\n');
  }

  private static String joinLines(List<String> lines) {
    StringBuilder sb = new StringBuilder();
    for (String s : lines) {
      if (sb.length() > 0) sb.append('\n');
      sb.append(s);
    }
    return sb.toString();
  }
}
