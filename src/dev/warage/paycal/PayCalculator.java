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
    public int overtimeMinutes;
    public int nightMinutes;
    public int holidayMinutes;       // 휴일 8시간 이내
    public int holidayOverMinutes;   // 휴일 8시간 초과
    public long basePay;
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
    public Deduction deductions = new Deduction();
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

    public int minutes;
    public int shiftCount;
    public int workedDays;
    public int absentCount;
    public int overtimeMinutes;
    public int nightMinutes;
    public int holidayMinutes;
    public int holidayOverMinutes;
    public long basePay;
    /** v0.2.3: 그중 월급제 월 기본급 몫(기본급 합계 basePay에 포함). */
    public long salaryBasePay;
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
    public final Deduction deductions = new Deduction();

    public DaySummary day(LocalDate d) {
      for (DaySummary s : days) if (s.date.equals(d)) return s;
      return null;
    }

    public WorkplaceTotal workplace(String id) {
      for (WorkplaceTotal w : workplaces) if (w.workplaceId.equals(id)) return w;
      return null;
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
   * 그 시급을, 입력 시급이 0이면 월 기본급 ÷ 209시간 환산 시급({@link PayRules#salaryHourlyRate})을 쓴다.
   */
  public static long effectiveHourlyWage(Workplace w) {
    if (w == null) return 0;
    long wage = Math.max(0, w.hourlyWage);
    if (w.baseSalary > 0 && wage <= 0) return PayRules.salaryHourlyRate(w.baseSalary);
    return wage;
  }

  // ---------------------------------------------------------------- main entry

  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive) {
    return calculate(workplaces, shifts, from, toExclusive, null);
  }

  /**
   * @param filterWorkplaceId null/빈 문자열이면 전체 근무지 합산, 지정하면 그 근무지만 계산(현장 밖 근무지는 주차 표에도 넣지 않음)
   */
  public static Result calculate(List<Workplace> workplaces, List<Shift> shifts, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    Result r = new Result();
    r.from = from;
    r.toExclusive = toExclusive;
    r.filterWorkplaceId = (filterWorkplaceId == null || filterWorkplaceId.isEmpty()) ? null : filterWorkplaceId;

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

    for (Workplace w : wmap.values()) {
      int idx = wIndex.get(w.id);
      WorkplaceTotal t = new WorkplaceTotal();
      t.workplaceId = w.id;
      t.name = w.name;
      t.color = Workplace.Colors.normalize(w.color);
      t.hourlyWage = w.hourlyWage;
      t.taxMode = PayRules.normalizeTaxMode(w.taxMode);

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

      for (LocalDate d : dates) {
        List<Shift> dayShifts = byDay.get(d);
        int worked = 0;
        int absent = 0;
        int nightRaw = 0;
        for (Shift s : dayShifts) {
          if (s.absent) {
            absent++;
            continue;
          }
          int wm = s.workedMinutes();
          worked += wm;
          int rn = s.rawNightMinutes();
          nightRaw += Math.min(rn, wm);
        }
        t.absentCount += absent;
        if (absent > 0) t.absentDays++;
        t.minutes += worked;
        if (worked > 0) t.workedDays++;

        boolean holiday = Holiday.isHoliday(d);
        int dayOT = 0, holBase = 0, holOver = 0;
        if (w.fivePlus) {
          if (holiday) {
            holBase = Math.min(worked, PayRules.DAILY_FULL_MINUTES);
            holOver = Math.max(0, worked - PayRules.DAILY_FULL_MINUTES);
            t.holidayMinutes += holBase;
            t.holidayOverMinutes += holOver;
          } else {
            dayOT = Math.max(0, worked - PayRules.DAILY_FULL_MINUTES);
          }
          t.nightMinutes += nightRaw;
        }
        t.overtimeMinutes += dayOT; // 날짜별 1일 8시간 초과(이 정산 기간 안의 날짜)

        // 그날의 예상 급여(기본+가산, 주휴 제외)
        // v0.2.3: 월급제는 월 기본급을 날짜별로 나누지 않고, 그날의 가산수당만 보여 준다.
        long pay = 0;
        if (worked > 0) {
          long wage = effectiveHourlyWage(w);
          if (w.baseSalary <= 0) pay += Math.round(worked * (double) wage / 60.0);
          if (w.fivePlus) {
            pay += Math.round(dayOT * (double) wage * PayRules.PREMIUM_HALF / 60.0);
            pay += Math.round(nightRaw * (double) wage * PayRules.PREMIUM_HALF / 60.0);
            pay += Math.round(holBase * (double) wage * PayRules.PREMIUM_HALIDAY / 60.0);
            pay += Math.round(holOver * (double) wage * PayRules.PREMIUM_FULL / 60.0);
          }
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
          hasAnyShift = true;
          int workedOnDay = 0;
          int absentOnDay = 0;
          for (Shift s : dayShifts) {
            if (s.absent) absentOnDay++;
            else workedOnDay += s.workedMinutes();
          }
          weekMin[idx][wk] += workedOnDay;
          weekAbsent[idx][wk] += absentOnDay;
          if (absentOnDay > 0) weekAbsentDays[idx][wk]++;
          if (!Holiday.isHoliday(d)) {
            nonHolidayMinutes += workedOnDay;
            if (w.fivePlus) dailyOTInWeek += Math.max(0, workedOnDay - PayRules.DAILY_FULL_MINUTES);
          }
        }
        if (hasAnyShift) weekHas[idx][wk] = true;
        if (w.fivePlus && weekMin[idx][wk] > 0) {
          int weeklyOT = Math.max(0, nonHolidayMinutes - PayRules.WEEK_FULL_MINUTES - dailyOTInWeek);
          t.overtimeMinutes += weeklyOT;
        }
      }

      // v0.2.3: 정규직(월급제) — baseSalary > 0이면 시급제 계산식은 그대로 두고 월급제로 계산한다.
      final boolean salaried = w.baseSalary > 0;
      long wage = effectiveHourlyWage(w);
      t.salaryMode = salaried;
      t.baseSalary = salaried ? w.baseSalary : 0;
      t.monthlyOffDays = salaried ? PayRules.normalizeOffDays(w.monthlyOffDays) : 0;
      if (salaried) t.hourlyWage = wage;
      t.basePay = salaried ? w.baseSalary : Math.round(t.minutes * (double) wage / 60.0);
      t.overtimeExtra = Math.round(t.overtimeMinutes * (double) wage * PayRules.PREMIUM_HALF / 60.0);
      t.nightExtra = Math.round(t.nightMinutes * (double) wage * PayRules.PREMIUM_HALF / 60.0);
      t.holidayExtra = Math.round(t.holidayMinutes * (double) wage * PayRules.PREMIUM_HALIDAY / 60.0)
          + Math.round(t.holidayOverMinutes * (double) wage * PayRules.PREMIUM_FULL / 60.0);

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
      t.mealAllowance = Math.max(0, w.mealAllowance) * mealDays;
      // 결근 차감도 "원/결근일"이라 같은 날 여러 건을 결근 처리해도 날짜당 한 번만 차감한다.
      t.absenceDeduct = Math.max(0, w.absenceDeduct) * t.absentDays;

      t.gross = Math.max(0, t.basePay + t.overtimeExtra + t.nightExtra + t.holidayExtra + t.weeklyAllowance + t.mealAllowance - t.absenceDeduct);
      t.taxable = Math.max(0, t.gross - t.mealAllowance);
      t.deductions = deductionsFor(t.taxMode, t.taxable);
      t.deduction = t.deductions.total;
      t.net = t.gross - t.deduction;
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
      r.basePay += t.basePay;
      r.salaryBasePay += salaried ? t.baseSalary : 0;
      r.weeklyAllowance += t.weeklyAllowance;
      r.overtimeExtra += t.overtimeExtra;
      r.nightExtra += t.nightExtra;
      r.holidayExtra += t.holidayExtra;
      r.mealAllowance += t.mealAllowance;
      r.absenceDeduct += t.absenceDeduct;
      r.gross += t.gross;
      r.taxable += t.taxable;
      r.deduction += t.deduction;
      r.net += t.net;
      r.deductions.add(t.deductions);
    }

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

  /** 주휴수당 포함 기간의 총 예상 수령액(간단 확인용). */
  public static long netOf(Result r) {
    return r == null ? 0 : r.net;
  }
}
