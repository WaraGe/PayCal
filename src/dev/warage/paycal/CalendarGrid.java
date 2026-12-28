// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 월간 달력 격자 모델 (일~토 시작, 공휴일·오늘·근무 칩) (순수 Java).
package dev.warage.paycal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 네이버 캘린더처럼 한눈에 읽히는 월간 격자. */
public final class CalendarGrid {
  private CalendarGrid() {}

  public static final class Cell {
    public LocalDate date;
    public boolean inMonth;
    public boolean sunday;
    public boolean saturday;
    public boolean holiday;
    public boolean substitute;
    public boolean today;
    public String holidayName; // 짧은 표시("삼일절", "대체·삼일절"), 없으면 null
    public String holidayFull; // 규정 이름("대체공휴일" 등)
    public final List<Shift> shifts = new ArrayList<>();
    public final List<LeaveEntry> leaves = new ArrayList<>();
    public int minutes;
    public long pay; // 그날 예상 급여(주휴 제외)
    public int absentCount;
    /** v0.4.3: 그날 연장 시간(분) — 달력 칸 「연+2」 태그에 쓴다. */
    public int overtimeMinutes;
    /** v0.4.3: 그날 특근 표시가 있는지 — 달력 칸 「특근」 태그에 쓴다. */
    public boolean specialWork;
  }

  /** 한 달을 일~토 7칸 주 단위로 나눈 격자(월 시작 전후는 inMonth=false). */
  public static List<List<Cell>> build(
      int year, int month, LocalDate today, List<Workplace> workplaces, List<Shift> shifts) {
    return build(year, month, today, workplaces, shifts, null);
  }

  /** v0.2.6: 휴무·휴가 기록(LeaveEntry)까지 받아 날짜 칸에 태그를 보여 준다. */
  public static List<List<Cell>> build(
      int year, int month, LocalDate today, List<Workplace> workplaces, List<Shift> shifts, List<LeaveEntry> leaves) {
    LocalDate first = LocalDate.of(year, month, 1);
    LocalDate last = first.with(TemporalAdjusters.lastDayOfMonth());
    LocalDate gridStart = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
    LocalDate gridEnd = last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));

    LocalDate[] range = PayCycle.calendarMonth(year, month);
    PayCalculator.Result monthResult = PayCalculator.calculate(workplaces, shifts, range[0], range[1]);

    Map<String, List<Shift>> byDate = new HashMap<>();
    if (shifts != null) {
      for (Shift s : shifts) {
        if (s == null || s.date == null) continue;
        List<Shift> l = byDate.get(s.date);
        if (l == null) {
          l = new ArrayList<>();
          byDate.put(s.date, l);
        }
        l.add(s);
      }
    }
    Map<String, List<LeaveEntry>> leavesByDate = new HashMap<>();
    if (leaves != null) {
      for (LeaveEntry e : leaves) {
        if (e == null || e.date == null) continue;
        List<LeaveEntry> l = leavesByDate.get(e.date);
        if (l == null) {
          l = new ArrayList<>();
          leavesByDate.put(e.date, l);
        }
        l.add(e);
      }
    }

    List<List<Cell>> weeks = new ArrayList<>();
    LocalDate d = gridStart;
    while (!d.isAfter(gridEnd)) {
      List<Cell> row = new ArrayList<>(7);
      for (int i = 0; i < 7; i++) {
        Cell c = new Cell();
        c.date = d;
        c.inMonth = d.getMonthValue() == month && d.getYear() == year;
        c.sunday = d.getDayOfWeek() == DayOfWeek.SUNDAY;
        c.saturday = d.getDayOfWeek() == DayOfWeek.SATURDAY;
        Holiday.Day h = Holiday.find(d);
        c.holiday = h != null;
        c.substitute = h != null && h.isSubstitute();
        c.holidayName = h == null ? null : h.shortLabel();
        c.holidayFull = h == null ? null : h.name;
        c.today = today != null && today.equals(d);
        List<LeaveEntry> dayLeaves = leavesByDate.get(d.toString());
        if (dayLeaves != null) c.leaves.addAll(dayLeaves);
        List<Shift> dayShifts = byDate.get(d.toString());
        if (dayShifts != null) {
          dayShifts.sort((a, b) -> {
            int cmp = Integer.compare(a.startMin, b.startMin);
            return cmp != 0 ? cmp : a.id.compareTo(b.id);
          });
          c.shifts.addAll(dayShifts);
          if (c.inMonth) {
            PayCalculator.DaySummary ds = monthResult.day(d);
            if (ds != null) {
              c.minutes = ds.minutes;
              c.pay = ds.pay;
              c.absentCount = ds.absentCount;
              c.overtimeMinutes = ds.overtimeMinutes;
              c.specialWork = ds.specialWork;
            }
          }
        }
        row.add(c);
        d = d.plusDays(1);
      }
      weeks.add(row);
    }
    return weeks;
  }

  /** 격자에서 차지하는 행 수(보통 5~6주). */
  public static int weekRows(int year, int month) {
    LocalDate first = LocalDate.of(year, month, 1);
    LocalDate last = first.with(TemporalAdjusters.lastDayOfMonth());
    LocalDate gridStart = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
    LocalDate gridEnd = last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
    return (int) ((gridEnd.toEpochDay() - gridStart.toEpochDay() + 1) / 7);
  }

  /** 달력 칸 날짜 숫자 색 종류: 0=평일, 1=일요일/공휴일, 2=토요일. */
  public static int dateTone(Cell c) {
    if (c == null) return 0;
    if (c.sunday || c.holiday) return 1;
    if (c.saturday) return 2;
    return 0;
  }
}
