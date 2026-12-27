// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.7 — 최근 6개월 급여·근무시간 비교와 연간 누적 요약 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 선택한 정산 월을 기준으로 <b>최근 N개월(기본 6개월)</b>의 정산 결과를 나란히 비교하고,
 * 기준 연도의 연간 누적을 요약한다.
 *
 * <ul>
 *   <li>각 달은 {@link PayCycle#rangeFor}(정산 시작일) 그대로의 정산 기간으로 계산하며,
 *       같은 근무지 필터를 적용한다.</li>
 *   <li>월 평균 실수령은 기록이 있는 달만 나눈다(빈 달을 0원으로 끼워 평균을 낮추지 않는다).</li>
 *   <li>연간 누적은 기준 연도의 1/1~12/31 근무분을 같은 필터로 계산하고, 근무 기록이 있는 달 수를 센다.</li>
 * </ul>
 */
public final class RecentMonths {
  public static final int DEFAULT_MONTHS = 6;
  public static final int MIN_MONTHS = 1;
  public static final int MAX_MONTHS = 12;

  private RecentMonths() {}

  /** 한 달치 정산 요약. */
  public static final class Month {
    public int year;
    public int month;
    public LocalDate from;
    public LocalDate toExclusive;
    public int minutes;
    public int workedDays;
    public int shiftCount;
    public long gross;
    public long net;
    public long weeklyAllowance;

    public boolean hasRecord() {
      return shiftCount > 0;
    }

    /** "2026년 12월" */
    public String label() {
      return year + "년 " + month + "월";
    }

    /** 짧은 이름: 기준 연도와 같으면 "12월", 다르면 "26년 12월". */
    public String shortLabel(int anchorYear) {
      if (year == anchorYear) return month + "월";
      return String.format(Locale.ROOT, "%02d년 %d월", year % 100, month);
    }

    /** 넓은 화면용 한 줄: "82시간 · 실수령 850,000원" (기록 없으면 "기록 없음"). */
    public String line() {
      if (!hasRecord()) return "기록 없음";
      return PayRules.hoursLabel(minutes) + " · 실수령 " + PayRules.won(net) + "원";
    }

    /** 좁은 화면용 짧은 한 줄: "82h · 850,000원" (기록 없으면 "기록 없음"). */
    public String compactLine() {
      if (!hasRecord()) return "기록 없음";
      return PayRules.hoursShort(minutes) + " · " + PayRules.won(net) + "원";
    }
  }

  /** 최근 N개월 추이와 연간 누적. */
  public static final class Trend {
    public final List<Month> months = new ArrayList<>();
    public int anchorYear;
    public int anchorMonth;
    public int startDay;
    /** 기준 월(가장 최근 달)의 실수령액. */
    public long currentNet;
    /** 최근 N개월 중 기록이 있는 달 수. */
    public int recordedMonths;
    public long periodNet;
    public long periodGross;
    public int periodMinutes;
    /** 기록 있는 달의 월 평균 실수령. */
    public long averageNet;
    /** 최근 N개월 중 실수령이 가장 큰 달(기록이 없으면 null). */
    public Month bestMonth;
    /** 연간 누적(기준 연도 1/1~12/31 근무분, 같은 필터). */
    public int annualYear;
    public int annualMonths;
    public int annualMinutes;
    public int annualShiftCount;
    public long annualGross;
    public long annualNet;

    public boolean hasRecord() {
      return recordedMonths > 0;
    }

    /** "최근 6개월 추이 · 2026년 7월~12월" */
    public String title() {
      if (months.isEmpty()) return "최근 " + DEFAULT_MONTHS + "개월 추이";
      Month first = months.get(0);
      Month last = months.get(months.size() - 1);
      String span = first.year == last.year
          ? last.year + "년 " + first.month + "월~" + last.month + "월"
          : first.year + "년 " + first.month + "월~" + last.year + "년 " + last.month + "월";
      return "최근 " + months.size() + "개월 추이 · " + span;
    }

    /**
     * v0.0.8: 연간 누적에 보여 줄 것이 있는지. 그 해 날짜의 근무가 하나도 없어도 12월 마지막 주
     * (월~일)의 주휴수당은 일요일이 속한 다음 해 1월 정산에 붙으므로 금액이 남을 수 있다.
     */
    public boolean annualHasRecord() {
      return annualMonths > 0 || annualShiftCount > 0 || annualGross > 0 || annualNet > 0;
    }

    /** "2026년 누적 실수령 3,240,000원 · 근무 312시간 · 기록 5개월" (기록 없으면 "2026년 누적 기록 없음"). */
    public String annualLine() {
      if (!annualHasRecord()) return annualYear + "년 누적 기록 없음";
      StringBuilder sb = new StringBuilder();
      sb.append(annualYear).append("년 누적 실수령 ").append(PayRules.won(annualNet)).append("원 · 근무 ")
          .append(PayRules.hoursLabel(annualMinutes));
      // v0.0.8: 해 넘김 주(12월 마지막 주 → 1월 정산)만 있으면 기록 0개월이 아니라 이유를 적는다.
      if (annualMonths > 0) sb.append(" · 기록 ").append(annualMonths).append("개월");
      else sb.append(" · 지난해 마지막 주 주휴 포함");
      return sb.toString();
    }

    /** "최근 6개월 평균 실수령 648,000원 · 최고 12월 850,000원" */
    public String averageLine() {
      if (!hasRecord()) return "최근 " + months.size() + "개월 기록 없음";
      StringBuilder sb = new StringBuilder();
      sb.append("최근 ").append(recordedMonths).append("개월 평균 실수령 ")
          .append(PayRules.won(averageNet)).append("원");
      if (bestMonth != null) {
        sb.append(" · 최고 ").append(bestMonth.shortLabel(anchorYear)).append(' ')
            .append(PayRules.won(bestMonth.net)).append("원");
      }
      return sb.toString();
    }

    /** 기준 달과 직전 달 비교("지난달 대비 +N원" / "지난달 기록 없음" / "지난달과 같음"). */
    public String currentDeltaLabel() {
      if (months.size() < 2) return "";
      return deltaLabel(months.get(months.size() - 2), months.get(months.size() - 1));
    }

    /** 기준 달 증감 짧은 표시("+120,000원" / "-120,000원" / "0원" / "—"). */
    public String currentDeltaCompact() {
      if (months.size() < 2) return "—";
      return deltaCompact(months.get(months.size() - 2), months.get(months.size() - 1));
    }

    /** 정산 텍스트·공유용 여러 줄 블록. */
    public String textLines() {
      StringBuilder sb = new StringBuilder();
      sb.append("- ").append(averageLine()).append('\n');
      sb.append("- ").append(annualLine());
      for (int i = 0; i < months.size(); i++) {
        Month m = months.get(i);
        sb.append('\n').append("- ").append(m.label()).append(": ");
        if (!m.hasRecord()) {
          sb.append("기록 없음");
          continue;
        }
        sb.append(PayRules.hoursLabel(m.minutes)).append(" · 실수령 ").append(PayRules.won(m.net)).append("원");
        if (i > 0 && months.get(i - 1).hasRecord()) {
          sb.append(" · 지난달 대비 ").append(deltaCompact(months.get(i - 1), m));
        } else if (i > 0) {
          sb.append(" · 지난달 기록 없음");
        }
      }
      return sb.toString();
    }
  }

  /** 직전 달과의 실수령 변화(긴 문구). 직전 달에 기록이 없으면 "지난달 기록 없음". */
  public static String deltaLabel(Month prev, Month cur) {
    if (prev == null || cur == null) return "";
    return MonthComparison.label(prev.net, prev.shiftCount, cur.net);
  }

  /** 직전 달과의 실수령 변화(짧은 문구). 어느 쪽이든 기록이 없으면 "—". */
  public static String deltaCompact(Month prev, Month cur) {
    if (prev == null || cur == null || !prev.hasRecord() || !cur.hasRecord()) return "—";
    long delta = cur.net - prev.net;
    if (delta > 0) return "+" + PayRules.won(delta) + "원";
    if (delta < 0) return "-" + PayRules.won(-delta) + "원";
    return "0원";
  }

  /**
   * 기준 정산 월(anchorYear, anchorMonth)과 정산 시작일·근무지 필터로 최근 monthsCount개월 추이를 만든다.
   * monthsCount가 0 이하면 6, 범위 밖이면 1~12로 자른다.
   */
  public static Trend of(List<Workplace> workplaces, List<Shift> shifts, int startDay,
      String filterWorkplaceId, int anchorYear, int anchorMonth, int monthsCount) {
    return of(workplaces, shifts, startDay, PayPeriod.MODE_DEFAULT, filterWorkplaceId, anchorYear, anchorMonth, monthsCount);
  }

  /** v0.3.2: 정산 기간 프리셋({@code periodMode})을 반영한 최근 monthsCount개월 추이. */
  public static Trend of(List<Workplace> workplaces, List<Shift> shifts, int startDay, String periodMode,
      String filterWorkplaceId, int anchorYear, int anchorMonth, int monthsCount) {
    Trend t = new Trend();
    int n = monthsCount <= 0 ? DEFAULT_MONTHS : Math.max(MIN_MONTHS, Math.min(MAX_MONTHS, monthsCount));
    // v0.2.9: 잘못된 월(0·13 등)·연도로 LocalDate.of가 예외를 던져 급여 탭 전체가 죽지 않게 먼저 보정한다.
    int ay = Math.max(1900, Math.min(2999, anchorYear));
    int am = Math.max(1, Math.min(12, anchorMonth));
    t.anchorYear = ay;
    t.anchorMonth = am;
    t.startDay = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    LocalDate anchor = LocalDate.of(ay, am, 1);
    for (int i = n - 1; i >= 0; i--) {
      LocalDate d = anchor.minusMonths(i);
      Month m = new Month();
      m.year = d.getYear();
      m.month = d.getMonthValue();
      // v0.3.6: 1899년으로 거슬러 간 달은 PayPeriod.rangeFor가 연도를 1900으로 잘라 1900년의 같은 달을 두 번 세게 되므로
      // 빈 달로 둔다(PeriodTotals와 같은 규칙). 기준 연도가 1900년 가까울 때만 생긴다.
      if (m.year < 1900) {
        t.months.add(m);
        continue;
      }
      LocalDate[] range = PayPeriod.rangeFor(m.year, m.month, t.startDay, mode);
      m.from = range[0];
      m.toExclusive = range[1];
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], filter);
      m.minutes = r.minutes;
      m.workedDays = r.workedDays;
      m.shiftCount = r.shiftCount;
      m.gross = r.gross;
      m.net = r.net;
      m.weeklyAllowance = r.weeklyAllowance;
      t.months.add(m);
      if (m.hasRecord()) {
        t.recordedMonths++;
        t.periodNet += m.net;
        t.periodGross += m.gross;
        t.periodMinutes += m.minutes;
        if (t.bestMonth == null || m.net > t.bestMonth.net) t.bestMonth = m;
      }
    }
    if (!t.months.isEmpty()) {
      t.currentNet = t.months.get(t.months.size() - 1).net;
    }
    if (t.recordedMonths > 0) {
      t.averageNet = Math.round(t.periodNet / (double) t.recordedMonths);
    }

    // 연간 누적(기준 연도 1/1~12/31 근무분) — 정산 월 기준 추이와 별도로 달력 연도 합계를 보여 준다.
    t.annualYear = ay;
    LocalDate yFrom = LocalDate.of(ay, 1, 1);
    LocalDate yTo = LocalDate.of(ay + 1, 1, 1);
    PayCalculator.Result annual = PayCalculator.calculate(workplaces, shifts, yFrom, yTo, filter);
    t.annualMinutes = annual.minutes;
    t.annualShiftCount = annual.shiftCount;
    t.annualGross = annual.gross;
    t.annualNet = annual.net;
    boolean[] monthSeen = new boolean[13];
    // v0.0.8: 연간 '기록 N개월'도 정산 계산과 같은 근무지만 센다(등록된 근무지·필터, 결근 포함).
    // 예전에는 삭제된 근무지의 근무까지 세어 실수령 0원인 달이 기록 달로 잡혔다.
    Set<String> known = new HashSet<>();
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null || w.id == null) continue;
        if (filter != null && !filter.equals(w.id)) continue;
        known.add(w.id);
      }
    }
    if (shifts != null) {
      for (Shift s : shifts) {
        if (s == null || s.workplaceId == null || !known.contains(s.workplaceId)) continue;
        LocalDate d = s.day();
        if (d == null || d.getYear() != ay) continue;
        monthSeen[d.getMonthValue()] = true;
      }
    }
    for (int mo = 1; mo <= 12; mo++) {
      if (monthSeen[mo]) t.annualMonths++;
    }
    return t;
  }
}
