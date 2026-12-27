// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.5 — 최근 6개월 전체·근무지별 누적 요약 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 기준 정산 월부터 거꾸로 최근 N개월(기본 6개월)의 정산 결과를 <b>합계</b>로 모은 누적 요약.
 *
 * <p>기존 「최근 6개월 추이」({@link RecentMonths})가 달마다의 실수령·증감을 보여 주고,
 * 「월별 예상 vs 실제 입금 이력」({@link DepositHistory})이 실제 입금액과의 차이를 보여 주는 것과 달리,
 * 이 클래스는 기간 전체의 <b>총 근무시간·총 연장/야간/특근/공휴일 시간·세전 합계·실수령 합계·월평균</b>을
 * 한눈에 보여 준다.
 *
 * <ul>
 *   <li>각 달은 {@link PayPeriod#rangeFor}(정산 시작일·정산 기간 프리셋) 기간으로 계산하고,
 *       같은 근무지 필터와 당월 추가 지급·차감({@link PayAdjustment}, 달별 귀속 월 키)을 반영한다 —
 *       정산 카드·명세서·입금 이력과 같은 {@link PayCalculator#calculate} 식이다.</li>
 *   <li><b>월평균</b> = 합계 ÷ 기록이 있는 달 수(근무·지급 기록이 있는 달만 센다 — 빈 달로 평균을 낮추지 않는다).</li>
 *   <li><b>근무지별</b> 줄은 그 달의 {@link PayCalculator.WorkplaceTotal}을 근무지별로 더한다.
 *       정산 전체에 한 번 붙는 공통 추가 지급·차감은 근무지 줄에 넣지 않고 별도 <b>공통</b> 줄로 빼서
 *       근무지별 합 + 공통 = 전체 합이 1원까지 맞는다.</li>
 *   <li>공휴일 시간은 공휴일 수당이 붙는 시간({@code holidayMinutes + holidayOverMinutes})이라 특근으로 따로 센 시간과 겹치지 않는다.</li>
 *   <li>글은 360dp에서 줄바꿈되는 것을 전제로 하고, 이 클래스는 문장만 만든다.</li>
 * </ul>
 */
public final class PeriodTotals {
  public static final int DEFAULT_MONTHS = 6;
  public static final int MIN_MONTHS = 1;
  public static final int MAX_MONTHS = 12;
  public static final String EMPTY_HINT = "최근 6개월에 근무 기록이 없습니다. 근무를 기록하면 기간 전체 근무시간·연장/야간/특근 시간·세전/실수령 합계와 월평균을 보여 줍니다.";
  public static final String CAPTION = "최근 6개월 정산 기간의 합계입니다. 월평균은 기록이 있는 달만 나눕니다. 근무지별 합에 공통 추가 지급·차감을 더하면 전체 합이 됩니다.";

  private PeriodTotals() {}

  /** 전체 또는 한 근무지(공통 포함)의 기간 합계. */
  public static final class Bucket {
    public String id = "";
    public String name = "";
    /** 기록이 있는 달 수(합계에 들어간 달). */
    public int months;
    public int minutes;
    public int overtimeMinutes;
    public int nightMinutes;
    public int specialWorkMinutes;
    public int specialWorkDays;
    public int holidayMinutes;
    public long gross;
    public long deduction;
    public long net;
    public int workedDays;
    public int shiftCount;
    /** 공통 추가 지급·차감 줄인지. */
    public boolean common;

    public boolean hasRecord() {
      return months > 0;
    }

    /** 월평균 실수령 — 기록이 있는 달만 나눈 반올림 값. */
    public long averageNet() {
      if (months <= 0) return 0L;
      return Math.round(net / (double) months);
    }

    /** 월평균 세전. */
    public long averageGross() {
      if (months <= 0) return 0L;
      return Math.round(gross / (double) months);
    }

    /** 표시 이름 — 근무지 이름, 비었으면 "공통" / "근무지". */
    public String label() {
      if (name != null && !name.isEmpty()) return name;
      return common ? "공통" : "근무지";
    }

    /** "총 근무 48시간" */
    public String hoursLine() {
      return "총 근무 " + PayRules.hoursLabel(minutes);
    }

    /** "연장 1시간 30분 · 야간 1시간 30분 · 특근 7시간 (1일) · 공휴일 5시간 30분" / 모두 0이면 "연장·야간·특근·공휴일 없음". */
    public String extraHoursLine() {
      StringBuilder sb = new StringBuilder();
      if (overtimeMinutes > 0) appendPart(sb, "연장 " + PayRules.hoursLabel(overtimeMinutes));
      if (nightMinutes > 0) appendPart(sb, "야간 " + PayRules.hoursLabel(nightMinutes));
      if (specialWorkMinutes > 0 || specialWorkDays > 0) {
        if (specialWorkMinutes > 0 && specialWorkDays > 0) {
          appendPart(sb, "특근 " + PayRules.hoursLabel(specialWorkMinutes) + " (" + specialWorkDays + "일)");
        } else if (specialWorkMinutes > 0) {
          appendPart(sb, "특근 " + PayRules.hoursLabel(specialWorkMinutes));
        } else {
          appendPart(sb, "특근 " + specialWorkDays + "일");
        }
      }
      if (holidayMinutes > 0) appendPart(sb, "공휴일 " + PayRules.hoursLabel(holidayMinutes));
      return sb.length() == 0 ? "연장·야간·특근·공휴일 없음" : sb.toString();
    }

    /** "세전 2,585,454원 · 실수령 2,320,374원 · 월평균 실수령 2,320,374원" */
    public String moneyLine() {
      return "세전 " + PayRules.won(gross) + "원 · 실수령 " + PayRules.won(net) + "원 · 월평균 실수령 "
          + PayRules.won(averageNet()) + "원";
    }

    /** 근무지별 한 줄 — "가게 · 총 근무 48시간 · 세전 … · 실수령 … · 월평균 실수령 … (기록 1개월)". */
    public String line() {
      return label() + " · " + hoursLine() + " · " + moneyLine() + " (기록 " + months + "개월)";
    }

    /** 시간 가산까지 포함한 긴 한 줄(공유·테스트용). */
    public String summaryLine() {
      return label() + " · " + hoursLine() + " · " + extraHoursLine() + " · " + moneyLine()
          + " (기록 " + months + "개월)";
    }
  }

  /** 최근 N개월 누적 요약 한 벌. */
  public static final class Summary {
    public int anchorYear;
    public int anchorMonth;
    public int startDay;
    public int months;
    public String periodMode = PayPeriod.MODE_DEFAULT;
    public String filterWorkplaceId = "";
    /** "전체 근무지" 또는 선택한 근무지 이름. */
    public String scopeLabel = "전체 근무지";
    /** 전체(선택한 필터 기준) 합계. */
    public final Bucket total = new Bucket();
    /** 기록이 있는 근무지별 합계(근무지 순서). */
    public final List<Bucket> workplaces = new ArrayList<>();
    /** 공통 추가 지급·차감 줄 — 없으면 null. */
    public Bucket common;

    public boolean hasRecord() {
      return total.hasRecord();
    }

    /** "최근 6개월 (2026년 7월~12월)" — 기준 연도가 다르면 양쪽 연도를 적는다. */
    public String rangeLabel() {
      if (months <= 0) return "";
      LocalDate newest = LocalDate.of(anchorYear, anchorMonth, 1);
      LocalDate oldest = newest.minusMonths(Math.max(0, months - 1));
      String span = oldest.getYear() == newest.getYear()
          ? newest.getYear() + "년 " + oldest.getMonthValue() + "월~" + newest.getMonthValue() + "월"
          : oldest.getYear() + "년 " + oldest.getMonthValue() + "월~" + newest.getYear() + "년 " + newest.getMonthValue() + "월";
      return "최근 " + months + "개월 (" + span + ") · 정산 기간 기준";
    }

    /** "총 근무 48시간 · 연장 1시간 30분 · 야간 1시간 30분 · 특근 7시간 (1일) · 공휴일 5시간 30분" */
    public String hoursHeadline() {
      return total.hoursLine() + " · " + total.extraHoursLine();
    }

    /** "세전 2,585,454원 · 실수령 2,320,374원 · 월평균 실수령 2,320,374원" */
    public String moneyHeadline() {
      return total.moneyLine();
    }

    /** "기록 1개월 · 전체 근무지" */
    public String scopeLine() {
      return "기록 " + total.months + "개월 · " + scopeLabel;
    }
  }

  private static void appendPart(StringBuilder sb, String part) {
    if (sb.length() > 0) sb.append(" · ");
    sb.append(part);
  }

  /** 기본 정산 기간 모드·추가 지급 없이 최근 monthsCount개월 누적 요약을 만든다. */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, int startDay,
      String filterWorkplaceId, int anchorYear, int anchorMonth, int monthsCount) {
    return of(workplaces, shifts, null, startDay, PayPeriod.MODE_DEFAULT, filterWorkplaceId,
        anchorYear, anchorMonth, monthsCount);
  }

  /**
   * 최근 monthsCount개월(기준 연·월 포함 거꾸로)의 누적 요약을 만든다.
   * monthsCount가 0 이하면 6, 범위 밖이면 1~12로 자른다.
   */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      int startDay, String filterWorkplaceId, int anchorYear, int anchorMonth, int monthsCount) {
    return of(workplaces, shifts, adjustments, startDay, PayPeriod.MODE_DEFAULT, filterWorkplaceId,
        anchorYear, anchorMonth, monthsCount);
  }

  /** v0.3.5: 정산 기간 프리셋({@code periodMode})을 반영한 최근 monthsCount개월 누적 요약. */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      int startDay, String periodMode, String filterWorkplaceId, int anchorYear, int anchorMonth, int monthsCount) {
    Summary s = new Summary();
    int n = monthsCount <= 0 ? DEFAULT_MONTHS : Math.max(MIN_MONTHS, Math.min(MAX_MONTHS, monthsCount));
    int ay = Math.max(1900, Math.min(2999, anchorYear));
    int am = Math.max(1, Math.min(12, anchorMonth));
    s.anchorYear = ay;
    s.anchorMonth = am;
    s.months = n;
    s.startDay = PayCycle.normalizeStartDay(startDay);
    s.periodMode = PayPeriod.normalizeMode(periodMode);
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    s.filterWorkplaceId = filter == null ? "" : filter;
    Workplace fw = null;
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w != null && w.id != null && w.id.equals(filter)) {
          fw = w;
          break;
        }
      }
    }
    if (fw == null) s.scopeLabel = "전체 근무지";
    else s.scopeLabel = fw.name == null || fw.name.isEmpty() ? "선택 근무지" : fw.name;
    s.total.id = "";
    s.total.name = s.scopeLabel;

    Map<String, Bucket> byId = new LinkedHashMap<>();
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null || w.id == null) continue;
        if (filter != null && !filter.equals(w.id)) continue;
        Bucket b = new Bucket();
        b.id = w.id;
        b.name = w.name == null ? "" : w.name;
        byId.put(w.id, b);
      }
    }

    LocalDate anchor = LocalDate.of(ay, am, 1);
    Bucket common = null;
    for (int i = 0; i < n; i++) {
      LocalDate d = anchor.minusMonths(i);
      // v0.3.6: 기준 연도가 1900년 가까우면 거슬러 간 달이 1899년이 된다 — PayPeriod.rangeFor는 연도를 1900으로
      // 자르므로 그대로 계산하면 1900년의 같은 달을 두 번 세게 된다(예: 1900-02 기준 12개월에서 1900-12 근무가 잡힘).
      // 1900년 이전 달은 빈 달로 본다.
      if (d.getYear() < 1900) continue;
      LocalDate[] range = PayPeriod.rangeFor(d.getYear(), d.getMonthValue(), s.startDay, s.periodMode);
      String monthKey = PayAdjustment.monthKey(d.getYear(), d.getMonthValue());
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], filter,
          adjustments, monthKey);
      boolean monthRecord = r.shiftCount > 0 || r.gross != 0L || r.net != 0L || r.adjustDeduct > 0L
          || !r.appliedAdjustments.isEmpty() || r.workedDays > 0 || r.minutes > 0;
      if (monthRecord) {
        s.total.months++;
        s.total.minutes = addInt(s.total.minutes, r.minutes);
        s.total.overtimeMinutes = addInt(s.total.overtimeMinutes, r.overtimeMinutes);
        s.total.nightMinutes = addInt(s.total.nightMinutes, r.nightMinutes);
        s.total.specialWorkMinutes = addInt(s.total.specialWorkMinutes, r.specialWorkMinutes);
        s.total.specialWorkDays = addInt(s.total.specialWorkDays, r.specialWorkDays);
        s.total.holidayMinutes = addInt(s.total.holidayMinutes, addInt(r.holidayMinutes, r.holidayOverMinutes));
        s.total.gross = addLong(s.total.gross, r.gross);
        s.total.deduction = addLong(s.total.deduction, r.deduction);
        s.total.net = addLong(s.total.net, r.net);
        s.total.workedDays = addInt(s.total.workedDays, r.workedDays);
        s.total.shiftCount = addInt(s.total.shiftCount, r.shiftCount);
      }

      long sumGross = 0L;
      long sumDeduction = 0L;
      long sumNet = 0L;
      for (PayCalculator.WorkplaceTotal t : r.workplaces) {
        if (t == null || t.workplaceId == null) continue;
        Bucket b = byId.get(t.workplaceId);
        if (b == null) continue;
        boolean wRecord = t.minutes > 0 || t.shiftCount > 0 || t.gross != 0L || t.net != 0L || t.workedDays > 0
            || t.adjustDeduct > 0L || t.adjustAddTaxable > 0L || t.adjustAddNonTax > 0L;
        if (wRecord) {
          b.months++;
          b.minutes = addInt(b.minutes, t.minutes);
          b.overtimeMinutes = addInt(b.overtimeMinutes, t.overtimeMinutes);
          b.nightMinutes = addInt(b.nightMinutes, t.nightMinutes);
          b.specialWorkMinutes = addInt(b.specialWorkMinutes, t.specialWorkMinutes);
          b.specialWorkDays = addInt(b.specialWorkDays, t.specialWorkDays);
          b.holidayMinutes = addInt(b.holidayMinutes, addInt(t.holidayMinutes, t.holidayOverMinutes));
          b.gross = addLong(b.gross, t.gross);
          b.deduction = addLong(b.deduction, t.deduction);
          b.net = addLong(b.net, t.net);
          b.workedDays = addInt(b.workedDays, t.workedDays);
          b.shiftCount = addInt(b.shiftCount, t.shiftCount);
        }
        if (wRecord) {
          sumGross = addLong(sumGross, t.gross);
          sumDeduction = addLong(sumDeduction, t.deduction);
          sumNet = addLong(sumNet, t.net);
        }
      }
      // 정산 전체에 한 번 붙는 공통(workplaceId "") 추가 지급·차감 몫 = 전체 − 근무지별 합.
      long cGross = r.gross - sumGross;
      long cDeduction = r.deduction - sumDeduction;
      long cNet = r.net - sumNet;
      if (cGross != 0L || cDeduction != 0L || cNet != 0L) {
        if (common == null) {
          common = new Bucket();
          common.id = "";
          common.name = "공통";
          common.common = true;
        }
        common.months++;
        common.gross = addLong(common.gross, cGross);
        common.deduction = addLong(common.deduction, cDeduction);
        common.net = addLong(common.net, cNet);
      }
    }
    for (Bucket b : byId.values()) {
      if (b.hasRecord()) s.workplaces.add(b);
    }
    if (common != null && common.hasRecord()) s.common = common;
    return s;
  }

  private static int addInt(int a, int b) {
    long sum = (long) a + (long) b;
    if (sum > Integer.MAX_VALUE) return Integer.MAX_VALUE;
    if (sum < Integer.MIN_VALUE) return Integer.MIN_VALUE;
    return (int) sum;
  }

  private static long addLong(long a, long b) {
    long sum = a + b;
    if (((a ^ sum) & (b ^ sum)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return sum;
  }
}
