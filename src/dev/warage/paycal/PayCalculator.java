// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 급여·수당·공제 계산 핵심 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 한 정산 기간의 급여를 계산한다.
 *
 * <p>계산 규칙(각주: 모든 가산은 상시 5인 이상 사업장에서만 적용되고, 주휴수당·최저임금은 사업장
 * 규모와 무관하게 적용된다):
 * <ul>
 *   <li><b>기본급</b> = 실제 근무시간(휴게 제외) × 시급.</li>
 *   <li><b>연장 가산</b> = 1일 8시간 초과분과 1주 40시간 초과분(1일 8시간 초과로 이미 센 시간 제외) × 시급 × 0.5.</li>
 *   <li><b>야간 가산</b> = 22:00~06:00에 겹치는 근무시간 × 시급 × 0.5.</li>
 *   <li><b>휴일 가산</b> = 공휴일에 일한 경우 8시간 이내는 × 0.5, 8시간 초과분은 × 1.0(즉 2.0배).</li>
 *   <li><b>주휴수당</b> = 근무지별·주(월~일)별로 1주 근무 15시간 이상이고 결근이 없으면
 *       min(주 근무시간, 40시간) × 시급 ÷ 300 (주 40시간이면 8시간분).</li>
 *   <li><b>식대·수당</b> = 출근일(결근 아님·근무시간 &gt; 0) × 근무지 식대, 공제 대상에서 빼는 비과세로 본다.</li>
 *   <li><b>결근 차감</b> = 결근 1일 × 근무지 차감액.</li>
 *   <li><b>공제</b> = 근무지별 세금 방식에 따라 없음 / 3.3%(소득세 3% + 지방소득세 0.3%) /
 *       4대보험(국민연금 4.75% + 건강보험 3.595% + 장기요양 = 건강보험료×13.14% + 고용보험 0.9%),
 *       각 항목은 10원 미만 버림.</li>
 * </ul>
 */
public final class PayCalculator {
  private PayCalculator() {}

  // ---------------------------------------------------------------- result types

  public static final class Deduction {
    public long incomeTax, localTax, pension, health, longTermCare, employment, total;

    void add(Deduction o) {
      incomeTax += o.incomeTax;
      localTax += o.localTax;
      pension += o.pension;
      health += o.health;
      longTermCare += o.longTermCare;
      employment += o.employment;
      total += o.total;
    }

    public boolean isEmpty() {
      return total == 0;
    }
  }

  public static final class WorkplaceTotal {
    public String workplaceId = "";
    public String name = "";
    public int color;
    public long hourlyWage;
    public String taxMode = PayRules.TAX_NONE;
    public int minutes;
    public int shiftCount;
    public int workedDays;
    public int absentCount;
    /** 결근한 서로 다른 날짜 수(하루에 스플릿 근무 두 건을 모두 결근 처리해도 1일). v0.0.3 */
    public int absentDays;
    /** v0.2.3: 월급제(정규직) 근무지인지 — baseSalary > 0. */
    public boolean salaryMode;
    /** v0.2.3: 월 기본급(원/월, 월급제일 때만 > 0). */
    public long baseSalary;
    /** v0.2.3: 한 달 고정 휴무일 수(회, 월급제일 때만 > 0). */
    public int monthlyOffDays;
    /** v0.2.4: 적용 급여 모드("HOURLY" / "SALARY"). */
    public String payType = PayRules.PAY_HOURLY;
    /** v0.2.4: 월 고정 과세 수당(월급제에서만 > 0). */
    public long fixedAllowance;
    /** v0.2.4: 월 고정 식대(월급제에서만 > 0, 비과세 + 과세 초과 합). */
    public long fixedMealNonTax;
    /** v0.2.4: 월 고정 식대 중 비과세 몫(월 200,000원 한도). */
    public long fixedMealNonTaxFree;
    /** v0.2.4: 월 고정 식대 중 한도 초과로 과세로 돌리는 몫. */
    public long fixedMealTaxable;
    /** v0.2.4: 유급 휴가(연차·반차) 유급 시간(분) — 시급제만 금액이 붙는다. */
    public int paidLeaveMinutes;
    /** v0.2.4: 유급 휴가 급여(시급제: 유급 시간 × 시급, 월급제는 기본급에 포함이므로 0). */
    public long paidLeavePay;
    /** v0.2.4: 휴가(연차·반차·무급휴가) 날짜 수. */
    public int leaveDays;
    /** v0.2.4: 특근으로 표시한 근무 날짜 수. */
    public int specialWorkDays;
    /** v0.2.7: 특근으로 수당이 붙은 근무 시간(분). */
    public int specialWorkMinutes;
    /** v0.2.7: 특근 수당 — 월급제 1.5배, 시급제(5인 이상) 0.5배 가산. */
    public long specialWorkExtra;
    /** v0.2.7: 공휴일에 일한 시간(분, 수당 지급 여부와 무관). */
    public int holidayWorkMinutes;
    /** v0.2.7: 적용한 공휴일 급여 방식("legal" / "extra_15"). */
    public String holidayPayMode = PayRules.HOLIDAY_LEGAL;
    /** v0.2.4: 정산 기간 달력 일수. */
    public int calendarDays;
    /** v0.2.4: 쉰 날(달력 일수 - 근무일수 - 휴가일수) — 월급제 고정 휴무 참고치. */
    public int restDays;
    /** v0.2.4: 고정 휴무일 대비 초과 근무 일수(monthlyOffDays - restDays, 0 미만은 0). */
    public int excessOffDays;
    /** v0.2.4: 이 근무지에 귀속된 추가 지급(과세) 합. */
    public long adjustAddTaxable;
    /** v0.2.4: 이 근무지에 귀속된 추가 지급(비과세) 합. */
    public long adjustAddNonTax;
    /** v0.2.4: 이 근무지에 귀속된 차감(가불·기타 차감) 합. */
    public long adjustDeduct;
    public int overtimeMinutes;
    public int nightMinutes;
    public int holidayMinutes;       // 휴일 8시간 이내
    public int holidayOverMinutes;   // 휴일 8시간 초과
    public long basePay;
    /** v0.2.6: 정직원 기본 시간 창(regularStartMin/regularEndMin)을 적용한 근무지인지. */
    public boolean regularHoursApplied;
    /** v0.2.6: 기본 시간 안 근무(분) — 월 기본급에 포함, 추가 0원. */
    public int regularMinutes;
    public long overtimeExtra;
    public long nightExtra;
    public long holidayExtra;
    public long weeklyAllowance;
    public long mealAllowance;
    public long absenceDeduct;
    public long gross;
    public long taxable;
    public long deduction;
    public long net;
    /** v0.2.4: 항목별 계산식 한 줄(예: "연장 5.0h × 11,962원 × 0.5"). 없으면 빈 문자열. */
    public String baseFormula = "";
    public String weeklyFormula = "";
    public String overtimeFormula = "";
    public String nightFormula = "";
    public String holidayFormula = "";
    public String mealFormula = "";
    public String absenceFormula = "";
    public String fixedAllowanceFormula = "";
    public String fixedMealFormula = "";
    public String paidLeaveFormula = "";
    /** v0.2.7: 특근 수당 계산식 한 줄(예: "특근 6.0h × 9,091원 × 1.5"). */
    public String specialWorkFormula = "";
    public Deduction deductions = new Deduction();

    /** v0.2.4: 이 근무지에 귀속된 당월 추가 지급·차감 한 줄 요약. 없으면 빈 문자열. */
    public String describeAdjust() {
      StringBuilder sb = new StringBuilder();
      long add = adjustAddTaxable + adjustAddNonTax;
      if (add > 0) sb.append("추가 지급 ").append(PayRules.won(add)).append("원");
      if (adjustDeduct > 0) {
        if (sb.length() > 0) sb.append(" · ");
        sb.append("차감 ").append(PayRules.won(adjustDeduct)).append("원");
      }
      return sb.toString();
    }
  }

  /** v0.2.4: 이번 정산에 반영된 추가 지급·차감 항목 한 건(표시용). */
  public static final class AppliedAdjustment {
    public String id = "";
    public String workplaceId = "";
    public String workplaceName = "";
    public String month = "";
    public String label = "";
    public long amount;
    public boolean deduct;
    public boolean taxable;
  }

  public static final class WeekWorkplace {
    public String workplaceId = "";
    public String name = "";
    public int minutes;
    public boolean hasShift;
    public boolean metMinimum;     // 주 15시간 이상
    public boolean fullAttendance; // 결근 없음
    public boolean eligible;       // 주휴수당 지급 대상
    public long allowance;
    public int absentCount;
    /** v0.0.6: 결근한 서로 다른 날짜 수(같은 날 스플릿 두 건을 모두 결근 처리해도 1일). */
    public int absentDays;
  }

  public static final class WeekSummary {
    public int index;
    public LocalDate start;
    public LocalDate end;
    public int minutes;
    /** v0.0.5: 주차 합계 주휴수당. 근무지 여럿·상한 시급(1천만 원)이면 int를 넘어 long으로 둔다. */
    public long allowance;
    /** 그 주에 근무 기록이 하나라도 있는지(없는 주는 "개근 X"가 아니라 "근무 없음"·"—"로 표시). */
    public boolean anyShift;
    public boolean metMinimum;
    public boolean fullAttendance;
    public boolean anyEligible;
    public final List<WeekWorkplace> rows = new ArrayList<>();
  }

  public static final class DaySummary {
    public LocalDate date;
    public int minutes;
    public int shiftCount;
    public int absentCount;
    public long pay; // 그날의 기본급+가산(주휴수당 제외) — 달력 칸·하루 상세용
    public boolean holiday;
    /** v0.2.6: 정직원 기본 시간 안 근무(분) — 월 기본급 포함. */
    public int regularMinutes;
    /** v0.2.6: 정직원 기본 시간 밖 자동 연장(분) — 1.5배. v0.3.7: 시급제 1일 8시간 초과 연장도 그날 연장으로 더한다. */
    public int overtimeMinutes;
    /** v0.3.7: 그날의 야간 시간(분) — 근무지 합계 t.nightMinutes와 같은 규칙. */
    public int nightMinutes;
    /** v0.2.7: 그날의 특근 수당·공휴일 수당(달력·날짜 상세용). */
    public long specialWorkExtra;
    public long holidayExtra;
    public int specialWorkMinutes;
    public int holidayWorkMinutes;
    public boolean specialWork;
  }

  public static final class Result {
    public LocalDate from;
    public LocalDate toExclusive;
    public String filterWorkplaceId;
    public final List<WorkplaceTotal> workplaces = new ArrayList<>();
    public final List<WeekSummary> weeks = new ArrayList<>();
    public final List<DaySummary> days = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();
    /** 정산 기간이 해를 넘길 때 두 해의 최저시급을 함께 알리는 안내(경고 아님, 없으면 null). */
    public String minWageSpanNotice;
    /** v0.2.4: 추가 지급·차감이 귀속되는 정산 월 키(yyyy-MM). */
    public String adjustMonth = "";
    /** v0.2.4: 이번 정산에 반영된 추가 지급 항목 목록. */
    public final List<AppliedAdjustment> appliedAdjustments = new ArrayList<>();

    public int minutes;
    public int shiftCount;
    public int workedDays;
    public int absentCount;
    /** v0.2.6: 정직원 기본 시간 안 근무(분) 합계 — 월 기본급 포함. */
    public int regularMinutes;
    public int overtimeMinutes;
    public int nightMinutes;
    public int holidayMinutes;
    public int holidayOverMinutes;
    public long basePay;
    /** v0.2.3: 그중 월급제 월 기본급 몫(기본급 합계 basePay에 포함). */
    public long salaryBasePay;
    /** v0.2.4: 월 고정 과세 수당 합(월급제). */
    public long fixedAllowance;
    /** v0.2.4: 월 고정 식대 합(월급제, 비과세 + 과세 초과). */
    public long fixedMealNonTax;
    /** v0.2.4: 월 고정 식대 중 비과세 몫. */
    public long fixedMealNonTaxFree;
    /** v0.2.4: 월 고정 식대 중 과세 초과 몫. */
    public long fixedMealTaxable;
    /** v0.2.4: 유급 휴가 급여 합(시급제). */
    public long paidLeavePay;
    /** v0.2.4: 유급 휴가 유급 시간 합(분). */
    public int paidLeaveMinutes;
    /** v0.2.4: 휴가(연차·반차·무급휴가) 날짜 수(근무지 합, 같은 날 두 근무지 휴가도 각각). */
    public int leaveDays;
    /** v0.2.4: 특근으로 표시한 날짜 수(근무지 합). */
    public int specialWorkDays;
    /** v0.2.7: 특근 수당 합계·특근 수당이 붙은 시간(분). */
    public long specialWorkExtra;
    public int specialWorkMinutes;
    /** v0.2.7: 공휴일에 일한 시간(분). */
    public int holidayWorkMinutes;
    /** v0.2.4: 추가 지급(과세) 합 — 근무지 귀속 + 공통. */
    public long adjustAddTaxable;
    /** v0.2.4: 추가 지급(비과세) 합. */
    public long adjustAddNonTax;
    /** v0.2.4: 차감(가불·기타 차감) 합 — 세전에서 빼고 공제 전에 뺀다. */
    public long adjustDeduct;
    public long weeklyAllowance;
    public long overtimeExtra;
    public long nightExtra;
    public long holidayExtra;
    public long mealAllowance;
    public long absenceDeduct;
    public long gross;
    public long taxable;
    public long deduction;
    public long net;
    /** v0.2.4: 합계 항목의 계산식 한 줄(근무지별 수식을 " + "로 이은 것). 없으면 빈 문자열. */
    public String baseFormula = "";
    public String weeklyFormula = "";
    public String overtimeFormula = "";
    public String nightFormula = "";
    public String holidayFormula = "";
    public String mealFormula = "";
    public String absenceFormula = "";
    public String fixedAllowanceFormula = "";
    public String fixedMealFormula = "";
    public String paidLeaveFormula = "";
    /** v0.2.7: 특근 수당 계산식 합계. */
    public String specialWorkFormula = "";
    public final Deduction deductions = new Deduction();

    public DaySummary day(LocalDate d) {
      for (DaySummary s : days) if (s.date.equals(d)) return s;
      return null;
    }

    public WorkplaceTotal workplace(String id) {
      for (WorkplaceTotal w : workplaces) if (w.workplaceId.equals(id)) return w;
      return null;
    }

    /** v0.2.4: 추가 지급·차감이 하나라도 반영됐는지. */
    public boolean hasAdjustments() {
      return !appliedAdjustments.isEmpty();
    }

    /**
     * v0.2.4: 월급제 고정 휴무·특근 한 줄 배지 — 월급제 근무지가 하나이고 고정 휴무일이 있으면
     * "고정 휴무 4일 · 특근 2일", 여럿이면 합계, 없으면 빈 문자열.
     */
    public String salaryOffBadge() {
      int off = 0, special = 0, excess = 0, count = 0;
      for (WorkplaceTotal t : workplaces) {
        if (!t.salaryMode || t.monthlyOffDays <= 0) continue;
        count++;
        off += t.monthlyOffDays;
        special += t.specialWorkDays;
        excess += t.excessOffDays;
      }
      if (count == 0) return "";
      if (count == 1) {
        for (WorkplaceTotal t : workplaces) {
          if (t.salaryMode && t.monthlyOffDays > 0) return PayRules.salaryOffBadge(t.monthlyOffDays, t.specialWorkDays, t.excessOffDays);
        }
      }
      return PayRules.salaryOffBadge(off, special, excess);
    }
  }

  // ---------------------------------------------------------------- number helpers

  /** 원 미만 버림 후 10원 미만 버림(보험료·세금 고지 관행). */
  public static long floor10(long amount) {
    if (amount <= 0) return 0;
    return (amount / 10L) * 10L;
  }

  /** amount × pct(%) 를 10원 미만 버림으로 계산. pct 는 % 단위(4.75 → 47500). */
  public static long pctFloor10(long amount, double pct) {
    if (amount <= 0 || pct <= 0) return 0;
    long bp = Math.round(pct * 10000.0); // 0.01%p = 10000
    long raw = (amount * bp) / 1000000L; // 원 단위 버림
    return floor10(raw);
  }

  /**
   * 1주 주휴수당 = min(분, 40h) × 시급 ÷ 300.
   * 원 · 10원 미만 절사 규정은 법에 없어 PayCal은 기본급과 같이 <b>원 단위 반올림</b>을 쓴다
   * (예: 901분 × 10,700원 = 32,135.67원 → 32,136원). 15시간 미만은 0원.
   */
  public static long weeklyAllowanceFor(int minutes, long hourlyWage) {
    if (minutes < PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES || hourlyWage <= 0) return 0;
    int capped = Math.min(minutes, PayRules.WEEKLY_ALLOWANCE_CAP_MINUTES);
    return Math.round(capped * (double) hourlyWage / 300.0);
  }

  /** 주휴수당이 붙는 최소 주간 시간(분)인지. */
  public static boolean meetsWeeklyMinimum(int minutes) {
    return minutes >= PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES;
  }

  /** 4대보험(근로자 부담, 2026 요율) 공제 계산. */
  public static Deduction deductionsFor(String taxMode, long taxable) {
    Deduction d = new Deduction();
    String mode = PayRules.normalizeTaxMode(taxMode);
    if (taxable <= 0) return d;
    if (PayRules.TAX_FREELANCE.equals(mode)) {
      d.incomeTax = pctFloor10(taxable, PayRules.INCOME_TAX_PCT);
      d.localTax = pctFloor10(taxable, PayRules.LOCAL_TAX_PCT);
      d.total = d.incomeTax + d.localTax;
    } else if (PayRules.TAX_INSURANCE.equals(mode)) {
      d.pension = pctFloor10(taxable, PayRules.PENSION_PCT);
      d.health = pctFloor10(taxable, PayRules.HEALTH_PCT);
      d.longTermCare = pctFloor10(d.health, PayRules.LONG_TERM_CARE_OF_HEALTH_PCT);
      d.employment = pctFloor10(taxable, PayRules.EMPLOYMENT_PCT);
      d.total = d.pension + d.health + d.longTermCare + d.employment;
    }
    return d;
  }

  /**
   * v0.2.3: 가산수당(연장·야간·휴일) 계산에 쓰는 시급. 시급제는 입력 시급, 월급제는 입력 시급이 있으면
   * 그 시급을, 입력 시급이 0이면 (월 기본급 + 월 고정 수당) ÷ 209시간 환산 시급을 쓴다.
   */
  public static long effectiveHourlyWage(Workplace w) {
    if (w == null) return 0;
    long wage = Math.max(0, w.hourlyWage);
    // v1.0.0 감사: 저장·복원·입력 폼과 같은 상한으로 먼저 자른다 — 직접 만든 Workplace의
    // baseSalary·fixedAllowance가 상한을 넘으면 합이 long을 넘어 환산 시급이 0으로 떨어졌다.
    if (w.isSalaried() && wage <= 0) {
      return PayRules.salaryHourlyRate(clampedBaseSalary(w),
          Math.max(0L, Math.min(PayStore.MAX_FIXED_ALLOWANCE, w.fixedAllowance)));
    }
    return wage;
  }

  /** v1.0.0 감사: 월 기본급을 저장 한도(PayStore.MAX_BASE_SALARY, 10억 원)로 자른다. */
  static long clampedBaseSalary(Workplace w) {
    if (w == null) return 0L;
    return Math.max(0L, Math.min(PayStore.MAX_BASE_SALARY, w.baseSalary));
  }

  // ---------------------------------------------------------------- main entry

  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive) {
    return calculate(workplaces, shifts, from, toExclusive, null);
  }

  /**
   * @param filterWorkplaceId null/빈 문자열이면 전체 근무지 합산, 지정하면 그 근무지만 계산(현장 밖 근무지는 주차 표에도 넣지 않음)
   */
  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    return calculate(workplaces, shifts, from, toExclusive, filterWorkplaceId, null, null);
  }

  /** v0.2.4: 추가 지급·차감만 넘기는 간단 호출 — 귀속 월은 정산 기간 시작일(from)의 연·월. */
  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive,
      String filterWorkplaceId, List<PayAdjustment> adjustments) {
    return calculate(workplaces, shifts, from, toExclusive, filterWorkplaceId, adjustments, null);
  }

  /**
   * v0.2.4: 추가 지급·차감을 포함한 정산.
   *
   * @param adjustments 이번 정산에 쓸 추가 지급·차감 목록(없으면 null)
   * @param payMonthKey 귀속 월 키(yyyy-MM). null/빈 값이면 정산 기간 시작일(from)의 연·월을 쓴다.
   *        이 월과 같은 항목만 반영한다.
   */
  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive,
      String filterWorkplaceId, List<PayAdjustment> adjustments, String payMonthKey) {
    Result r = new Result();
    r.from = from;
    r.toExclusive = toExclusive;
    r.filterWorkplaceId = (filterWorkplaceId == null || filterWorkplaceId.isEmpty()) ? null : filterWorkplaceId;
    String monthKey = PayAdjustment.isValidMonth(payMonthKey)
        ? payMonthKey
        : (from == null ? "" : PayAdjustment.monthKey(from.getYear(), from.getMonthValue()));
    r.adjustMonth = monthKey;

    Map<String, Workplace> wmap = new LinkedHashMap<>();
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null || w.id == null) continue;
        if (r.filterWorkplaceId != null && !r.filterWorkplaceId.equals(w.id)) continue;
        wmap.put(w.id, w);
      }
    }
    List<PayCycle.Week> weeks = PayCycle.allowanceWeeksIn(from, toExclusive);
    LocalDate weekFrom = weeks.isEmpty() ? from : weeks.get(0).start;
    LocalDate weekToExclusive = weeks.isEmpty() ? toExclusive : weeks.get(weeks.size() - 1).end.plusDays(1);

    List<Shift> inRange = new ArrayList<>();
    List<Shift> weeklyRelevant = new ArrayList<>();
    if (shifts != null && from != null && toExclusive != null) {
      for (Shift s : shifts) {
        if (s == null) continue;
        LocalDate d = s.day();
        if (d == null) continue;
        if (!wmap.containsKey(s.workplaceId)) continue;
        boolean in = !d.isBefore(from) && d.isBefore(toExclusive);
        if (in) inRange.add(s);
        // 주휴·주 40시간 판정은 정산 기간에 걸친 주도 월~일 전체로 본다(기본급은 inRange만).
        if (!weeks.isEmpty() && !d.isBefore(weekFrom) && d.isBefore(weekToExclusive)) weeklyRelevant.add(s);
      }
    }

    int weekCount = weeks.size();
    WeekWorkplace[][] weekRows = new WeekWorkplace[wmap.size()][weekCount];
    Map<String, Integer> wIndex = new LinkedHashMap<>();
    int wi = 0;
    for (String id : wmap.keySet()) wIndex.put(id, wi++);
    int weekMin[][] = new int[wmap.size()][weekCount];
    int weekAbsent[][] = new int[wmap.size()][weekCount];
    int weekAbsentDays[][] = new int[wmap.size()][weekCount];
    boolean weekHas[][] = new boolean[wmap.size()][weekCount];

    Map<LocalDate, DaySummary> dayMap = new LinkedHashMap<>();
    final int calDays = (from == null || toExclusive == null || !toExclusive.isAfter(from))
        ? 0 : (int) java.time.temporal.ChronoUnit.DAYS.between(from, toExclusive);
    // v0.2.4: 항목별 계산식 한 줄 — 근무지별 수식을 모아 합계 행에 쓴다.
    List<String> fBase = new ArrayList<>(), fWeekly = new ArrayList<>(), fOt = new ArrayList<>(),
        fNight = new ArrayList<>(), fHoliday = new ArrayList<>(), fSpecial = new ArrayList<>(), fMeal = new ArrayList<>(),
        fAbs = new ArrayList<>(), fFixedAllow = new ArrayList<>(), fFixedMeal = new ArrayList<>(),
        fPaidLeave = new ArrayList<>();

    for (Workplace w : wmap.values()) {
      int idx = wIndex.get(w.id);
      WorkplaceTotal t = new WorkplaceTotal();
      t.workplaceId = w.id;
      t.name = w.name;
      t.color = Workplace.Colors.normalize(w.color);
      t.hourlyWage = w.hourlyWage;
      t.taxMode = PayRules.normalizeTaxMode(w.taxMode);
      t.payType = w.effectivePayType();

      List<Shift> mine = new ArrayList<>();
      for (Shift s : inRange) if (s.workplaceId.equals(w.id)) mine.add(s);
      t.shiftCount = mine.size();

      List<Shift> weekMine = new ArrayList<>();
      for (Shift s : weeklyRelevant) if (s.workplaceId.equals(w.id)) weekMine.add(s);

      // 날짜별 묶기
      Map<LocalDate, List<Shift>> byDay = new LinkedHashMap<>();
      for (Shift s : mine) {
        LocalDate d = s.day();
        List<Shift> l = byDay.get(d);
        if (l == null) {
          l = new ArrayList<>();
          byDay.put(d, l);
        }
        l.add(s);
      }
      // 주휴·주 40시간 판정용: 정산 기간 밖이지만 같은 월~일 주에 걸친 근무도 포함
      Map<LocalDate, List<Shift>> byWeekDay = new LinkedHashMap<>();
      for (Shift s : weekMine) {
        LocalDate d = s.day();
        List<Shift> l = byWeekDay.get(d);
        if (l == null) {
          l = new ArrayList<>();
          byWeekDay.put(d, l);
        }
        l.add(s);
      }
      List<LocalDate> weekDates = new ArrayList<>(byWeekDay.keySet());
      Collections.sort(weekDates);
      // 날짜 순으로 정렬
      List<LocalDate> dates = new ArrayList<>(byDay.keySet());
      Collections.sort(dates);

      // v0.2.6: 정직원 기본 시간 창(예: 16:00~22:00)이 설정된 월급제 근무지는 기본 시간 밖 근무만 자동 연장(1.5배)으로 센다.
      final boolean salaried = w.isSalaried();
      final long wage = effectiveHourlyWage(w);
      final boolean regMode = salaried && RegularHours.isSet(w.regularStartMin, w.regularEndMin);
      // v0.2.7: 공휴일 급여 방식 — 법정 기준(기본) / 추가수당형(빨간날 별도 1.5배).
      final String holidayMode = PayRules.normalizeHolidayPayMode(w.holidayPayMode);
      final boolean holidayExtraMode = salaried && PayRules.HOLIDAY_EXTRA_15.equals(holidayMode);
      // v0.3.0: 휴가만 있고 근무가 없는 날 수 — 고정 휴무 참고치(restDays)에서 근무일과 겹치지 않게 센다.
      int leaveOnlyDays = 0;

      for (LocalDate d : dates) {
        List<Shift> dayShifts = byDay.get(d);
        int worked = 0;
        int absent = 0;
        int nightRaw = 0;
        int paidLeaveMin = 0;
        int regInToday = 0, regOutToday = 0, regNightToday = 0;
        int specialMinToday = 0;
        boolean hasLeave = false;
        boolean hasSpecial = false;
        boolean hasSpecialWorking = false;
        for (Shift s : dayShifts) {
          if (s.absent) {
            absent++;
            continue;
          }
          // v0.2.4: 연차(8h)·반차(4h)는 유급 휴가, 무급휴가는 일한 시간 0. 결근 차감 없음.
          if (s.isLeave()) {
            hasLeave = true;
            paidLeaveMin += s.leavePaidMinutes();
            continue;
          }
          int wm = s.workedMinutes();
          worked += wm;
          // v0.2.7: 특근으로 표시한 근무는 휴무일 근무라 기본 시간 창(정직원)에 포함하지 않는다.
          boolean specialThis = s.specialWork && wm > 0;
          if (specialThis) {
            hasSpecial = true;
            hasSpecialWorking = true;
            specialMinToday += wm;
          }
          int rn = s.rawNightMinutes();
          nightRaw += Math.min(rn, wm);
          if (regMode && wm > 0 && !specialThis) {
            RegularHours.Split sp = RegularHours.split(s.startMin, s.endMin, s.breakMinutes,
                w.regularStartMin, w.regularEndMin);
            regInToday += sp.regularMinutes;
            regOutToday += sp.overtimeMinutes;
            regNightToday += sp.nightOvertimeMinutes;
          }
        }
        t.absentCount += absent;
        if (absent > 0) t.absentDays++;
        if (hasLeave) t.leaveDays++;
        // v0.3.0: 같은 날에 유급 휴가와 실제 근무가 함께 있으면 그 날은 '근무한 날'이다 —
        // 고정 휴무 참고치(restDays = 달력일 − 근무일 − 휴가일)에서 두 번 깎지 않도록 휴가만 있는 날만 따로 센다.
        if (hasLeave && worked == 0) leaveOnlyDays++;
        if (hasSpecial) t.specialWorkDays++;
        t.paidLeaveMinutes += paidLeaveMin;
        t.minutes += worked;
        if (worked > 0) t.workedDays++;

        boolean holiday = Holiday.isHoliday(d);
        // 공휴일 수당: 5인 이상이면 법정 기준, 추가수당형(extra_15)은 5인 여부와 무관하게 사용자가 고른 별도 1.5배.
        boolean holidayPayOn = holiday && (w.fivePlus || holidayExtraMode);
        int dayOT = 0, holBase = 0, holOver = 0;
        int specialPaidMinToday = 0;
        long specialPayToday = 0;
        // v0.2.7: 특근 수당 — 월급제는 기본급과 무관하게 통상시급 × 1.5 × 특근 시간.
        // 시급제는 5인 이상일 때만 0.5배 가산(미만이면 특근 표시만 남고 0원).
        if (specialMinToday > 0 && wage > 0) {
          if (salaried) {
            specialPaidMinToday = specialMinToday;
            specialPayToday = Math.round(specialMinToday * (double) wage * PayRules.SPECIAL_WORK_SALARY_RATE / 60.0);
          } else if (w.fivePlus) {
            specialPaidMinToday = specialMinToday;
            specialPayToday = Math.round(specialMinToday * (double) wage * PayRules.SPECIAL_WORK_HOURLY_RATE / 60.0);
          }
        }
        if (holiday && holidayPayOn) {
          if (holidayExtraMode) {
            // 빨간날 별도 1.5배: 공휴일에 일한 모든 시간에 1.5배를 따로 더한다(기본 시간 밖 연장 1.5배와 각각 더함).
            holBase = Math.min(worked, PayRules.DAILY_FULL_MINUTES);
            holOver = Math.max(0, worked - PayRules.DAILY_FULL_MINUTES);
          } else if (regMode) {
            // 법정 기준(월급제 기본 시간 설정): 월 기본급에 공휴일 유급이 포함된 것으로 보고
            // 기본 시간 안 근무에 0.5배 가산. 기본 시간 밖은 연장 1.5배로 이미 세므로 같은 시간을 두 번 넣지 않는다.
            holBase = Math.min(regInToday, PayRules.DAILY_FULL_MINUTES);
            holOver = Math.max(0, regInToday - PayRules.DAILY_FULL_MINUTES);
          } else {
            // 법정 기준(기본 시간 미설정·시급제): 특근으로 따로 센 시간을 뺀 근무에 8h 이내 0.5배·초과 1.0배.
            int holMin = Math.max(0, worked - specialMinToday);
            holBase = Math.min(holMin, PayRules.DAILY_FULL_MINUTES);
            holOver = Math.max(0, holMin - PayRules.DAILY_FULL_MINUTES);
          }
          t.holidayMinutes += holBase;
          t.holidayOverMinutes += holOver;
        }
        if (!regMode && !holiday && w.fivePlus) {
          dayOT = Math.max(0, worked - PayRules.DAILY_FULL_MINUTES);
        }
        if (!regMode && w.fivePlus) t.nightMinutes += w.nightAllowance ? nightRaw : 0;
        t.overtimeMinutes += dayOT; // 날짜별 1일 8시간 초과(이 정산 기간 안의 날짜)
        if (regMode) {
          // v0.2.6: 기본 시간 안 = 기본급 포함(추가 0원), 기본 시간 밖 = 자동 연장 1.5배(+야간 0.5배).
          t.regularHoursApplied = true;
          t.regularMinutes += regInToday;
          t.overtimeMinutes += regOutToday;
          if (w.nightAllowance) t.nightMinutes += regNightToday;
        }
        t.specialWorkMinutes += specialPaidMinToday;
        t.holidayWorkMinutes += holiday ? worked : 0;

        long holidayPayToday = 0;
        if (holiday && holidayPayOn && worked > 0 && wage > 0) {
          if (holidayExtraMode) {
            holidayPayToday = Math.round(holBase * (double) wage * PayRules.HOLIDAY_EXTRA15_RATE / 60.0)
                + Math.round(holOver * (double) wage * PayRules.HOLIDAY_EXTRA15_RATE / 60.0);
          } else {
            holidayPayToday = Math.round(holBase * (double) wage * PayRules.PREMIUM_HALIDAY / 60.0)
                + Math.round(holOver * (double) wage * PayRules.PREMIUM_FULL / 60.0);
          }
        }

        // 그날의 예상 급여(기본+가산, 주휴 제외)
        // v0.2.3: 월급제는 월 기본급을 날짜별로 나누지 않고, 그날의 가산수당만 보여 준다.
        long pay = 0;
        if (worked > 0 || paidLeaveMin > 0) {
          if (!salaried) {
            pay += Math.round(worked * (double) wage / 60.0);
            // v0.2.4: 시급제 유급 휴가(연차·반차)는 소정근로시간(8h·4h) × 시급(가산 없음).
            pay += Math.round(paidLeaveMin * (double) wage / 60.0);
          }
          if (regMode && worked > 0) {
            pay += RegularHours.overtimePay(regOutToday, wage);
            if (w.nightAllowance) pay += RegularHours.nightExtraPay(regNightToday, wage);
          }
          if (!regMode && !holiday && w.fivePlus && worked > 0) {
            pay += Math.round(dayOT * (double) wage * PayRules.PREMIUM_HALF / 60.0);
            if (w.nightAllowance) pay += Math.round(nightRaw * (double) wage * PayRules.PREMIUM_HALF / 60.0);
          }
          if (holiday && holidayPayOn && worked > 0) {
            pay += holidayPayToday;
            if (!regMode && w.fivePlus && w.nightAllowance) pay += Math.round(nightRaw * (double) wage * PayRules.PREMIUM_HALF / 60.0);
          }
          // v0.2.7: 특근 수당은 그날 급여에 포함.
          pay += specialPayToday;
        }

        DaySummary ds = dayMap.get(d);
        if (ds == null) {
          ds = new DaySummary();
          ds.date = d;
          dayMap.put(d, ds);
        }
        ds.minutes += worked;
        ds.shiftCount += dayShifts.size();
        ds.absentCount += absent;
        ds.pay += pay;
        ds.holiday = holiday || ds.holiday;
        ds.holidayExtra += holidayPayToday;
        ds.specialWorkExtra += specialPayToday;
        ds.specialWorkMinutes += specialPaidMinToday;
        ds.holidayWorkMinutes += holiday ? worked : 0;
        if (hasSpecialWorking) ds.specialWork = true;
        ds.regularMinutes += regInToday;
        ds.overtimeMinutes += regOutToday;
        // v0.3.7: 시급제 1일 8시간 초과 연장(dayOT)도 그날 연장으로 더한다(예전에는 정직원 기본 시간 밖 연장만 쌓여
        // 시급제는 r.day(d).overtimeMinutes가 늘 0이었다). 야간은 t.nightMinutes와 같은 규칙으로 그날에 더한다.
        ds.overtimeMinutes += dayOT;
        if (regMode) {
          if (w.nightAllowance) ds.nightMinutes += regNightToday;
        } else if (w.fivePlus && w.nightAllowance) {
          ds.nightMinutes += nightRaw;
        }
      }

      // 주휴 판정용 주차 누적 + 주 40시간 초과 연장(온전한 월~일 주 전체 기준;
      // 1일 8시간 초과로 이미 센 시간은 빼고, 휴일 근무일은 주 40시간에서 제외).
      for (int wk = 0; wk < weekCount; wk++) {
        int nonHolidayMinutes = 0;
        int dailyOTInWeek = 0;
        boolean hasAnyShift = false;
        for (LocalDate d : weekDates) {
          int k = weekIndexOf(weeks, d);
          if (k != wk) continue;
          List<Shift> dayShifts = byWeekDay.get(d);
          if (dayShifts == null || dayShifts.isEmpty()) continue;
          int workedOnDay = 0;
          int realWorkedOnDay = 0;
          int absentOnDay = 0;
          boolean workedOrAbsent = false;
          for (Shift s : dayShifts) {
            if (s.absent) {
              absentOnDay++;
              workedOrAbsent = true;
            } else if (s.isLeave()) {
              // v0.2.4: 연차·반차 유급 시간은 소정근로시간으로 쳐 주 15시간·40시간 판정에 넣는다(무급휴가는 0).
              workedOnDay += s.leavePaidMinutes();
            } else {
              workedOnDay += s.workedMinutes();
              realWorkedOnDay += s.workedMinutes();
              workedOrAbsent = true;
            }
          }
          // 유급 휴가(연차·반차)의 유급 시간은 주 소정근로에 넣는다. 휴가만 있는 날은 근무·결근이 있는 주로 세지 않는다.
          weekMin[idx][wk] += workedOnDay;
          if (workedOrAbsent) {
            hasAnyShift = true;
            weekAbsent[idx][wk] += absentOnDay;
            if (absentOnDay > 0) weekAbsentDays[idx][wk]++;
          }
          if (!Holiday.isHoliday(d)) {
            nonHolidayMinutes += realWorkedOnDay;
            if (!regMode && w.fivePlus) dailyOTInWeek += Math.max(0, realWorkedOnDay - PayRules.DAILY_FULL_MINUTES);
          }
        }
        if (hasAnyShift) weekHas[idx][wk] = true;
        if (!regMode && w.fivePlus && weekMin[idx][wk] > 0) {
          int weeklyOT = Math.max(0, nonHolidayMinutes - PayRules.WEEK_FULL_MINUTES - dailyOTInWeek);
          t.overtimeMinutes += weeklyOT;
        }
      }

      // v0.2.3: 정규직(월급제) — payType이 월급제(또는 예전 데이터처럼 payType이 없고 baseSalary > 0)면 시급제 계산식은 그대로 두고 월급제로 계산한다.
      t.salaryMode = salaried;
      t.payType = w.effectivePayType();
      // v1.0.0 감사: 월 기본급을 저장 한도로 자른다 — 아래 fixedAllowance·fixedMealNonTax와 같은 방어다.
      // (예전에는 직접 만든 Workplace의 baseSalary=Long.MAX_VALUE + 고정수당에서 합이 long을 넘어
      // 세전·실수령이 0원으로 떨어졌다.) PayStore.decode·BackupValidator·입력 폼도 같은 한도를 쓴다.
      t.baseSalary = salaried ? clampedBaseSalary(w) : 0;
      t.monthlyOffDays = salaried ? PayRules.normalizeOffDays(w.monthlyOffDays) : 0;
      // v0.2.4: 월 고정 과세 수당·월 고정 식대(월 200,000원까지 비과세, 초과분은 과세).
      // v0.3.0: 저장 한도(PayStore.MAX_FIXED_ALLOWANCE = 1억 원)로 바로 잘라 극단값(Long.MAX_VALUE)이
      // 합계(gross·taxable)를 long 넘침으로 음수로 돌리지 않게 한다(PayStore.decode·BackupValidator와 같은 한도).
      t.fixedAllowance = salaried ? Math.max(0L, Math.min(PayStore.MAX_FIXED_ALLOWANCE, w.fixedAllowance)) : 0L;
      t.fixedMealNonTax = salaried ? Math.max(0L, Math.min(PayStore.MAX_FIXED_ALLOWANCE, w.fixedMealNonTax)) : 0L;
      t.fixedMealNonTaxFree = PayRules.mealNonTaxFree(t.fixedMealNonTax);
      t.fixedMealTaxable = PayRules.mealTaxableExcess(t.fixedMealNonTax);
      if (salaried) t.hourlyWage = wage;
      t.basePay = salaried ? t.baseSalary : Math.round(t.minutes * (double) wage / 60.0);
      // v0.2.4: 시급제 유급 휴가(연차 8h·반차 4h)는 유급 시간 × 시급. 월급제는 기본급에 포함.
      t.paidLeavePay = salaried ? 0L : Math.round(t.paidLeaveMinutes * (double) wage / 60.0);
      t.overtimeExtra = regMode
          ? RegularHours.overtimePay(t.overtimeMinutes, wage)
          : Math.round(t.overtimeMinutes * (double) wage * PayRules.PREMIUM_HALF / 60.0);
      t.nightExtra = regMode
          ? RegularHours.nightExtraPay(t.nightMinutes, wage)
          : Math.round(t.nightMinutes * (double) wage * PayRules.PREMIUM_HALF / 60.0);
      t.holidayExtra = holidayExtraMode
          ? Math.round(t.holidayMinutes * (double) wage * PayRules.HOLIDAY_EXTRA15_RATE / 60.0)
              + Math.round(t.holidayOverMinutes * (double) wage * PayRules.HOLIDAY_EXTRA15_RATE / 60.0)
          : Math.round(t.holidayMinutes * (double) wage * PayRules.PREMIUM_HALIDAY / 60.0)
              + Math.round(t.holidayOverMinutes * (double) wage * PayRules.PREMIUM_FULL / 60.0);
      // v0.2.7: 시급제·월급제 모두 야간 가산 끄면 0원(월급제 기본 시간 밖 야간 연장 포함).
      if (!w.nightAllowance) t.nightExtra = 0L;
      // v0.2.7: 특근 수당 — 월급제 1.5배, 시급제(5인 이상) 0.5배. 5인 미만 시급제는 0원(표시만).
      t.specialWorkExtra = salaried
          ? Math.round(t.specialWorkMinutes * (double) wage * PayRules.SPECIAL_WORK_SALARY_RATE / 60.0)
          : (w.fivePlus ? Math.round(t.specialWorkMinutes * (double) wage * PayRules.SPECIAL_WORK_HOURLY_RATE / 60.0) : 0L);
      t.holidayPayMode = holidayMode;

      // 주휴수당(근무지별·주별)
      for (int wk = 0; wk < weekCount; wk++) {
        WeekWorkplace ww = new WeekWorkplace();
        ww.workplaceId = w.id;
        ww.name = w.name;
        ww.minutes = weekMin[idx][wk];
        ww.hasShift = weekHas[idx][wk];
        ww.absentCount = weekAbsent[idx][wk];
        ww.absentDays = weekAbsentDays[idx][wk];
        ww.metMinimum = meetsWeeklyMinimum(ww.minutes);
        ww.fullAttendance = ww.absentCount == 0;
        // v0.2.3: 월급제는 월 기본급에 주휴가 포함된 것으로 보고 주휴수당을 따로 더하지 않는다.
        ww.eligible = !salaried && w.weeklyAllowance && ww.hasShift && ww.metMinimum && ww.fullAttendance;
        ww.allowance = ww.eligible ? weeklyAllowanceFor(ww.minutes, wage) : 0;
        weekRows[idx][wk] = ww;
        t.weeklyAllowance += ww.allowance;
      }

      // 식대는 "원/출근일"이므로 같은 날 여러 타임(스플릿 근무)을 일했어도 그날 한 번만 준다.
      // v0.0.3: 근무 건수(mine)가 아니라 실제 출근한 날짜 수(t.workedDays)로 센다.
      int mealDays = t.workedDays;
      // v0.3.2: 메모리 안 값이 저장 한도를 넘어도(장난 백업·극단값) 총액이 long을 넘어 음수가 되지 않게 저장 상한으로 자른다.
      long mealPerDay = Math.max(0L, Math.min(PayStore.MAX_ALLOWANCE, w.mealAllowance));
      long absentPerDay = Math.max(0L, Math.min(PayStore.MAX_ALLOWANCE, w.absenceDeduct));
      t.mealAllowance = mealPerDay * mealDays;
      // 결근 차감도 "원/결근일"이라 같은 날 여러 건을 결근 처리해도 날짜당 한 번만 차감한다.
      t.absenceDeduct = absentPerDay * t.absentDays;

      // v0.2.4: 항목별 계산식 한 줄(예: "연장 5.0h × 11,962원 × 0.5").
      int eligWeeks = 0;
      for (int wk = 0; wk < weekCount; wk++) if (weekRows[idx][wk] != null && weekRows[idx][wk].eligible) eligWeeks++;
      t.baseFormula = salaried ? PayFormula.salaryBase(t.baseSalary) : PayFormula.hourlyBase(t.minutes, wage);
      t.weeklyFormula = PayFormula.weekly(eligWeeks, wage);
      t.overtimeFormula = regMode ? PayFormula.regularOvertime(t.overtimeMinutes, wage) : PayFormula.overtime(t.overtimeMinutes, wage);
      t.nightFormula = regMode ? PayFormula.regularNight(t.nightMinutes, wage) : PayFormula.night(t.nightMinutes, wage);
      t.holidayFormula = holidayExtraMode
          ? PayFormula.holidayExtra15(t.holidayMinutes, t.holidayOverMinutes, wage)
          : PayFormula.holiday(t.holidayMinutes, t.holidayOverMinutes, wage);
      t.specialWorkFormula = PayFormula.specialWork(t.specialWorkMinutes, wage,
          salaried ? PayRules.SPECIAL_WORK_SALARY_RATE : PayRules.SPECIAL_WORK_HOURLY_RATE);
      t.mealFormula = PayFormula.meal(mealPerDay, mealDays);
      t.absenceFormula = PayFormula.absence(t.absentDays, absentPerDay);
      t.fixedAllowanceFormula = PayFormula.fixedAllowance(t.fixedAllowance);
      t.fixedMealFormula = PayFormula.fixedMeal(t.fixedMealNonTax);
      t.paidLeaveFormula = salaried ? "" : PayFormula.paidLeave(t.paidLeaveMinutes, wage, "유급휴가");
      if (t.basePay > 0 && !t.baseFormula.isEmpty()) fBase.add(t.baseFormula);
      if (t.weeklyAllowance > 0 && !t.weeklyFormula.isEmpty()) fWeekly.add(t.weeklyFormula);
      if (t.overtimeExtra > 0 && !t.overtimeFormula.isEmpty()) fOt.add(t.overtimeFormula);
      if (t.nightExtra > 0 && !t.nightFormula.isEmpty()) fNight.add(t.nightFormula);
      if (t.holidayExtra > 0 && !t.holidayFormula.isEmpty()) fHoliday.add(t.holidayFormula);
      if (t.specialWorkExtra > 0 && !t.specialWorkFormula.isEmpty()) fSpecial.add(t.specialWorkFormula);
      if (t.mealAllowance > 0 && !t.mealFormula.isEmpty()) fMeal.add(t.mealFormula);
      if (t.absenceDeduct > 0 && !t.absenceFormula.isEmpty()) fAbs.add(t.absenceFormula);
      if (t.fixedAllowance > 0 && !t.fixedAllowanceFormula.isEmpty()) fFixedAllow.add(t.fixedAllowanceFormula);
      if (t.fixedMealNonTax > 0 && !t.fixedMealFormula.isEmpty()) fFixedMeal.add(t.fixedMealFormula);
      if (t.paidLeavePay > 0 && !t.paidLeaveFormula.isEmpty()) fPaidLeave.add(t.paidLeaveFormula);

      // v0.2.4: 월급제 고정 휴무 참고치 — 달력 일수 - 근무일수 - 휴가일수 = 쉰 날, 고정 휴무일 대비 초과 근무.
      // v0.3.0: 휴가와 근무가 겹친 날은 근무일로만 세고(휴가만 있는 날 leaveOnlyDays) 두 번 빼지 않는다.
      if (salaried) {
        t.calendarDays = calDays;
        t.restDays = Math.max(0, calDays - t.workedDays - leaveOnlyDays);
        t.excessOffDays = t.monthlyOffDays > 0 ? Math.max(0, t.monthlyOffDays - t.restDays) : 0;
      }

      // v0.2.4: 이 근무지에 귀속된 당월 추가 지급·차감.
      if (adjustments != null) {
        for (PayAdjustment a : adjustments) {
          if (a == null || a.workplaceId == null || !a.workplaceId.equals(w.id)) continue;
          if (!monthKey.equals(PayAdjustment.normalizeMonth(a.month))) continue;
          long amt = Math.max(0L, a.amount);
          if (a.deduct) t.adjustDeduct += amt;
          else if (a.taxable) t.adjustAddTaxable += amt;
          else t.adjustAddNonTax += amt;
        }
      }

      t.gross = Math.max(0, t.basePay + t.paidLeavePay + t.overtimeExtra + t.nightExtra + t.holidayExtra
          + t.specialWorkExtra + t.weeklyAllowance + t.mealAllowance + t.fixedAllowance + t.fixedMealNonTax
          + t.adjustAddTaxable + t.adjustAddNonTax - t.absenceDeduct);
      // 비과세: 출근일 식대·월 고정 식대(20만원까지)·비과세 추가 지급.
      t.taxable = Math.max(0, t.gross - t.mealAllowance - t.fixedMealNonTaxFree - t.adjustAddNonTax);
      t.deductions = deductionsFor(t.taxMode, t.taxable);
      t.deduction = t.deductions.total;
      t.net = t.gross - t.deduction - t.adjustDeduct;
      r.workplaces.add(t);

      // 최저임금 경고(실제 근무가 있는 해마다 그 해 최저임금과 비교 — 2026년 10,320원, 2027년 10,700원)
      // v0.2.3: 월급제는 기본급이 월 단위라 시급 최저임금과 직접 비교하지 않는다.
      if (t.shiftCount > 0 && !salaried) {
        if (w.hourlyWage <= 0) {
          r.warnings.add("'" + w.name + "' 근무지의 시급이 설정되지 않았습니다.");
        } else {
          java.util.TreeSet<Integer> years = new java.util.TreeSet<>();
          for (LocalDate d : dates) years.add(d.getYear());
          for (int y : years) {
            String warn = PayRules.minWageWarning(y, w.hourlyWage);
            if (warn != null) r.warnings.add("'" + w.name + "' " + warn);
          }
        }
      }

      // 합계 누적
      r.minutes += t.minutes;
      r.shiftCount += t.shiftCount;
      r.workedDays += 0; // 아래에서 날짜 기준으로 다시 센다
      r.absentCount += t.absentCount;
      r.overtimeMinutes += t.overtimeMinutes;
      r.nightMinutes += t.nightMinutes;
      r.holidayMinutes += t.holidayMinutes;
      r.holidayOverMinutes += t.holidayOverMinutes;
      r.regularMinutes += t.regularMinutes;
      r.basePay += t.basePay;
      r.salaryBasePay += salaried ? t.baseSalary : 0;
      r.fixedAllowance += t.fixedAllowance;
      r.fixedMealNonTax += t.fixedMealNonTax;
      r.fixedMealNonTaxFree += t.fixedMealNonTaxFree;
      r.fixedMealTaxable += t.fixedMealTaxable;
      r.paidLeavePay += t.paidLeavePay;
      r.paidLeaveMinutes += t.paidLeaveMinutes;
      r.leaveDays += t.leaveDays;
      r.specialWorkDays += t.specialWorkDays;
      r.adjustAddTaxable += t.adjustAddTaxable;
      r.adjustAddNonTax += t.adjustAddNonTax;
      r.adjustDeduct += t.adjustDeduct;
      r.weeklyAllowance += t.weeklyAllowance;
      r.overtimeExtra += t.overtimeExtra;
      r.nightExtra += t.nightExtra;
      r.holidayExtra += t.holidayExtra;
      r.specialWorkExtra += t.specialWorkExtra;
      r.specialWorkMinutes += t.specialWorkMinutes;
      r.holidayWorkMinutes += t.holidayWorkMinutes;
      r.mealAllowance += t.mealAllowance;
      r.absenceDeduct += t.absenceDeduct;
      r.gross += t.gross;
      r.taxable += t.taxable;
      r.deduction += t.deduction;
      r.deductions.add(t.deductions);
    }

    // v0.2.4: 공통(workplaceId="") 당월 추가 지급·차감 — 정산 전체에 한 번. 과세 지급의 공제는
    // 이 정산의 첫 근무지(필터가 있으면 그 근무지) 공제 방식으로 뗀다.
    if (adjustments != null) {
      long gTax = 0, gNonTax = 0, gDeduct = 0;
      for (PayAdjustment a : adjustments) {
        if (a == null) continue;
        if (a.workplaceId != null && !a.workplaceId.isEmpty()) continue; // 근무지 귀속은 위에서 셌다
        if (!monthKey.equals(PayAdjustment.normalizeMonth(a.month))) continue;
        long amt = Math.max(0L, a.amount);
        if (a.deduct) gDeduct += amt;
        else if (a.taxable) gTax += amt;
        else gNonTax += amt;
      }
      if (gTax > 0 || gNonTax > 0 || gDeduct > 0) {
        r.gross += gTax + gNonTax;
        r.taxable += gTax;
        r.adjustAddTaxable += gTax;
        r.adjustAddNonTax += gNonTax;
        r.adjustDeduct += gDeduct;
        if (gTax > 0) {
          String primaryTax = PayRules.TAX_NONE;
          for (Workplace pw : wmap.values()) {
            primaryTax = PayRules.normalizeTaxMode(pw.taxMode);
            break;
          }
          Deduction gd = deductionsFor(primaryTax, gTax);
          r.deductions.add(gd);
          r.deduction += gd.total;
        }
      }
      // 이번 정산에 반영된 항목 목록(표시용).
      for (PayAdjustment a : adjustments) {
        if (a == null) continue;
        if (!monthKey.equals(PayAdjustment.normalizeMonth(a.month))) continue;
        String wid = a.workplaceId == null ? "" : a.workplaceId;
        if (r.filterWorkplaceId != null && !wid.isEmpty() && !r.filterWorkplaceId.equals(wid)) continue;
        if (!wid.isEmpty() && !wmap.containsKey(wid)) continue;
        AppliedAdjustment ap = new AppliedAdjustment();
        ap.id = a.id == null ? "" : a.id;
        ap.workplaceId = wid;
        ap.month = monthKey;
        ap.label = a.label == null ? "" : a.label;
        ap.amount = Math.max(0L, a.amount);
        ap.deduct = a.deduct;
        ap.taxable = a.taxable;
        if (wid.isEmpty()) ap.workplaceName = "공통";
        else {
          Workplace aw = dataWorkplace(workplaces, wid);
          ap.workplaceName = aw == null ? wid : aw.name;
        }
        r.appliedAdjustments.add(ap);
      }
    }
    // 실수령액 = 세전 - 공제 - 차감(가불·기타 차감).
    r.net = r.gross - r.deduction - r.adjustDeduct;
    // v0.2.4: 합계 항목 계산식 — 근무지별 수식을 " + "로 잇는다.
    r.baseFormula = joinFormulas(fBase);
    r.weeklyFormula = joinFormulas(fWeekly);
    r.overtimeFormula = joinFormulas(fOt);
    r.nightFormula = joinFormulas(fNight);
    r.holidayFormula = joinFormulas(fHoliday);
    r.specialWorkFormula = joinFormulas(fSpecial);
    r.mealFormula = joinFormulas(fMeal);
    r.absenceFormula = joinFormulas(fAbs);
    r.fixedAllowanceFormula = joinFormulas(fFixedAllow);
    r.fixedMealFormula = joinFormulas(fFixedMeal);
    r.paidLeaveFormula = joinFormulas(fPaidLeave);

    if (r.shiftCount > 0) {
      r.minWageSpanNotice = PayRules.crossYearMinWageNotice(from, toExclusive);
    }

    // 합계 주차 표
    for (int wk = 0; wk < weekCount; wk++) {
      WeekSummary ws = new WeekSummary();
      PayCycle.Week wkc = weeks.get(wk);
      ws.index = wkc.index;
      ws.start = wkc.start;
      ws.end = wkc.end;
      ws.metMinimum = false;
      ws.fullAttendance = true;
      boolean anyShift = false;
      for (int i = 0; i < wmap.size(); i++) {
        WeekWorkplace ww = weekRows[i][wk];
        if (ww == null) continue;
        ws.rows.add(ww);
        ws.minutes += ww.minutes;
        ws.allowance += ww.allowance;
        if (ww.metMinimum) ws.metMinimum = true;
        if (ww.hasShift) anyShift = true;
        if (!ww.fullAttendance) ws.fullAttendance = false;
        if (ww.eligible) ws.anyEligible = true;
      }
      ws.anyShift = anyShift;
      if (!anyShift) ws.fullAttendance = false;
      r.weeks.add(ws);
    }

    // 날짜 목록(달력·하루 상세용)
    List<LocalDate> dkeys = new ArrayList<>(dayMap.keySet());
    Collections.sort(dkeys);
    int workedDaysDistinct = 0;
    for (LocalDate d : dkeys) {
      DaySummary ds = dayMap.get(d);
      r.days.add(ds);
      if (ds.minutes > 0) workedDaysDistinct++;
    }
    r.workedDays = workedDaysDistinct;
    return r;
  }

  /** date 가 속한 주차 인덱스(0부터). 주차가 없으면 -1. */
  public static int weekIndexOf(List<PayCycle.Week> weeks, LocalDate date) {
    for (int i = 0; i < weeks.size(); i++) {
      PayCycle.Week w = weeks.get(i);
      if (!date.isBefore(w.start) && !date.isAfter(w.end)) return i;
    }
    return -1;
  }

  private static Workplace dataWorkplace(List<Workplace> workplaces, String id) {
    if (workplaces == null || id == null) return null;
    for (Workplace w : workplaces) if (w != null && id.equals(w.id)) return w;
    return null;
  }

  /** v0.2.4: 계산식 조각들을 " + "로 잇는다. 모두 비면 빈 문자열. */
  static String joinFormulas(List<String> parts) {
    StringBuilder sb = new StringBuilder();
    if (parts == null) return "";
    for (String p : parts) {
      if (p == null || p.isEmpty()) continue;
      if (sb.length() > 0) sb.append(" + ");
      sb.append(p);
    }
    return sb.toString();
  }

  /** 주휴수당 포함 기간의 총 예상 수령액(간단 확인용). */
  public static long netOf(Result r) {
    return r == null ? 0 : r.net;
  }
}
