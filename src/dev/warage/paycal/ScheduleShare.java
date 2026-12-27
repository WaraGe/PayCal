// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.3 — 이번 정산 기간의 월간 근무표를 한 장 텍스트로 요약·공유 (순수 Java, 자체 벤치마크 발굴).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 정산 기간의 근무·휴무·휴가를 사람이 읽는 <b>월간 근무표 텍스트</b>로 만든다.
 *
 * <p>벤치마크 발굴: 시프티 등 근태 앱의 "근무표 다운로드"처럼, 급여 계산기가 아니라 가게·알바에서
 * 메신저로 바로 보낼 수 있는 근무표 글이 없어서 추가했다. 근무지는 색·설정을 모르는 상대도 읽을 수 있게
 * 이름만 쓰고, 공휴일 이름·특근·야간·연장·결근·휴가를 짧은 표시로 붙인다.
 *
 * <ul>
 *   <li>기간은 [from, toExclusive) — 정산 기간(PayPeriod.rangeFor)을 그대로 쓴다.</li>
 *   <li>근무지 필터를 넘기면 그 근무지만 담는다(급여·통계 탭의 근무지 필터와 같은 값).</li>
 *   <li>줄은 최대 {@link #MAX_LINES}개까지 담고 넘치면 "… 외 N건"으로 줄인다(거대한 공유 글 방어).</li>
 * </ul>
 */
public final class ScheduleShare {
  /** 공유 글에 담는 최대 내역 줄 수. */
  public static final int MAX_LINES = 200;

  private ScheduleShare() {}

  /** 근무표 합계 — 건수와 시간. */
  public static final class Summary {
    /** 실제로 일한(결근·휴가 제외) 날짜 수. */
    public int shiftDays;
    /** 실제 근무 건수(결근·휴가 제외). */
    public int shiftCount;
    /** 실제 근무 시간 합(분, 휴게 제외). */
    public int workedMinutes;
    /** 연장이 있는 날짜 수(시급제 1일 8시간 초과 · 월급제 기본 시간 밖). */
    public int overtimeDays;
    /** 야간(22:00~06:00)이 겹친 날짜 수. */
    public int nightDays;
    /** 특근 표시 날짜 수. */
    public int specialDays;
    /** 결근 표시 건수. */
    public int absentCount;
    /** 휴무·휴가 날짜 수(휴무·휴가 기록 + 연차·반차·무급휴가 근무). */
    public int leaveDays;

    /** "근무 12일 · 72시간 · 연장 2일 · 야간 3일 · 특근 1일 · 결근 1일 · 휴무·휴가 5일". */
    public String line() {
      StringBuilder sb = new StringBuilder();
      sb.append("근무 ").append(shiftDays).append("일 · ").append(PayRules.hoursLabel(workedMinutes));
      if (overtimeDays > 0) sb.append(" · 연장 ").append(overtimeDays).append("일");
      if (nightDays > 0) sb.append(" · 야간 ").append(nightDays).append("일");
      if (specialDays > 0) sb.append(" · 특근 ").append(specialDays).append("일");
      if (absentCount > 0) sb.append(" · 결근 ").append(absentCount).append("건");
      if (leaveDays > 0) sb.append(" · 휴무·휴가 ").append(leaveDays).append("일");
      return sb.toString();
    }
  }

  /** 기간·근무지 필터의 근무표 합계. data가 null이거나 기간이 없으면 빈 합계. */
  public static Summary summarize(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    Summary sum = new Summary();
    if (data == null || from == null || toExclusive == null || !toExclusive.isAfter(from)) return sum;
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    Set<LocalDate> workedDates = new HashSet<>();
    Set<LocalDate> overtimeDates = new HashSet<>();
    Set<LocalDate> nightDates = new HashSet<>();
    Set<LocalDate> specialDates = new HashSet<>();
    Set<LocalDate> leaveDates = new HashSet<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      LocalDate d = s.day();
      if (d == null || d.isBefore(from) || !d.isBefore(toExclusive)) continue;
      if (filter != null && !filter.equals(s.workplaceId)) continue;
      if (s.absent) {
        sum.absentCount++;
        continue;
      }
      if (s.isLeave()) {
        leaveDates.add(d);
        continue;
      }
      Workplace w = data.workplace(s.workplaceId);
      int wm = s.workedMinutes();
      if (wm <= 0) continue;
      sum.shiftCount++;
      sum.workedMinutes += wm;
      workedDates.add(d);
      if (ShiftSearch.isOvertime(s, w)) overtimeDates.add(d);
      if (s.rawNightMinutes() > 0) nightDates.add(d);
      if (s.specialWork) specialDates.add(d);
    }
    for (LeaveEntry e : data.leaves) {
      if (e == null) continue;
      LocalDate d = e.day();
      if (d == null || d.isBefore(from) || !d.isBefore(toExclusive)) continue;
      if (filter != null && !filter.equals(e.workplaceId)) continue;
      leaveDates.add(d);
    }
    sum.shiftDays = workedDates.size();
    sum.overtimeDays = overtimeDates.size();
    sum.nightDays = nightDates.size();
    sum.specialDays = specialDates.size();
    sum.leaveDays = leaveDates.size();
    return sum;
  }

  /** 기간·근무지 필터의 월간 근무표 텍스트(여러 줄). */
  public static String text(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    StringBuilder sb = new StringBuilder();
    String header = "[PayCal 근무표] " + PayCycle.rangeLabel(from, toExclusive);
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    if (data != null && filter != null) {
      Workplace fw = data.workplace(filter);
      if (fw != null && fw.name != null && !fw.name.isEmpty()) header += " · " + fw.name;
    }
    sb.append(header);
    if (data == null || from == null || toExclusive == null || !toExclusive.isAfter(from)) {
      return sb.toString();
    }

    List<Shift> shifts = new ArrayList<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      LocalDate d = s.day();
      if (d == null || d.isBefore(from) || !d.isBefore(toExclusive)) continue;
      if (filter != null && !filter.equals(s.workplaceId)) continue;
      shifts.add(s);
    }
    Collections.sort(shifts, (a, b) -> {
      int c = a.date.compareTo(b.date);
      if (c != 0) return c;
      c = Integer.compare(a.startMin, b.startMin);
      if (c != 0) return c;
      String ia = a.id == null ? "" : a.id;
      String ib = b.id == null ? "" : b.id;
      return ia.compareTo(ib);
    });
    List<LeaveEntry> leaves = new ArrayList<>();
    for (LeaveEntry e : data.leaves) {
      if (e == null) continue;
      LocalDate d = e.day();
      if (d == null || d.isBefore(from) || !d.isBefore(toExclusive)) continue;
      if (filter != null && !filter.equals(e.workplaceId)) continue;
      leaves.add(e);
    }
    Collections.sort(leaves, (a, b) -> {
      int c = a.date.compareTo(b.date);
      if (c != 0) return c;
      String ia = a.id == null ? "" : a.id;
      String ib = b.id == null ? "" : b.id;
      return ia.compareTo(ib);
    });

    int shown = 0;
    int total = shifts.size() + leaves.size();
    StringBuilder lines = new StringBuilder();
    for (Shift s : shifts) {
      if (shown >= MAX_LINES) break;
      lines.append('\n').append(shiftLine(s, data.workplace(s.workplaceId)));
      shown++;
    }
    if (!leaves.isEmpty() && shown < MAX_LINES) {
      lines.append("\n— 휴무·휴가 —");
      for (LeaveEntry e : leaves) {
        if (shown >= MAX_LINES) break;
        lines.append('\n').append(leaveLine(e, data.workplace(e.workplaceId)));
        shown++;
      }
    }
    sb.append(lines);
    int omitted = total - shown;
    if (omitted > 0) sb.append("\n… 외 ").append(omitted).append("건");
    sb.append("\n합계: ").append(summarize(data, from, toExclusive, filterWorkplaceId).line());
    return sb.toString();
  }

  /** 근무 한 줄 — "12/01 (화) 09:00~15:00 카페 · 6시간 · 연장 · 야간 · 특근 · 공휴일(성탄절) · 메모". */
  public static String shiftLine(Shift s, Workplace w) {
    if (s == null) return "";
    LocalDate d = s.day();
    if (d == null) return "";
    String name = w == null || w.name == null || w.name.isEmpty() ? "알 수 없는 근무지" : w.name;
    StringBuilder sb = new StringBuilder();
    sb.append(d.getMonthValue()).append('/').append(d.getDayOfMonth())
        .append(" (").append(PayStore.weekdayKo(d.getDayOfWeek().getValue())).append(") ")
        .append(s.timeLabel()).append(' ').append(name);
    if (s.absent) {
      sb.append(" · 결근");
    } else if (s.isLeave()) {
      sb.append(" · ").append(s.leaveLabel());
    } else {
      sb.append(" · ").append(PayRules.hoursLabel(s.workedMinutes()));
      if (ShiftSearch.isOvertime(s, w)) sb.append(" · 연장");
      if (s.rawNightMinutes() > 0) sb.append(" · 야간");
      if (s.specialWork) sb.append(" · 특근");
      Holiday.Day h = Holiday.find(d);
      if (h != null) sb.append(" · 공휴일(").append(h.shortLabel()).append(')');
    }
    String memo = s.memo == null ? "" : s.memo.trim();
    if (!memo.isEmpty()) sb.append(" · 메모: ").append(memo);
    return sb.toString();
  }

  /** 휴무·휴가 기록 한 줄 — "12/25 (금) 카페 · 정기 휴무 · 메모". */
  public static String leaveLine(LeaveEntry e, Workplace w) {
    if (e == null) return "";
    LocalDate d = e.day();
    if (d == null) return "";
    String name = w == null || w.name == null || w.name.isEmpty() ? "알 수 없는 근무지" : w.name;
    StringBuilder sb = new StringBuilder();
    sb.append(d.getMonthValue()).append('/').append(d.getDayOfMonth())
        .append(" (").append(PayStore.weekdayKo(d.getDayOfWeek().getValue())).append(") ")
        .append(name).append(" · ").append(e.describe());
    return sb.toString();
  }
}
