// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 월급 정산 주기(정산 시작일 1~28일)와 주차(월~일) 구간 계산 (순수 Java).
package dev.warage.paycal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** 정산 기간과 주차 구간. */
public final class PayCycle {
  public static final int MIN_START_DAY = 1;
  public static final int MAX_START_DAY = 28;

  private PayCycle() {}

  public static int normalizeStartDay(int day) {
    if (day < MIN_START_DAY) return MIN_START_DAY;
    return Math.min(day, MAX_START_DAY);
  }

  /** 급여 지급일(1~31, 0/음수는 미설정). 29~31일은 짧은 달의 말일로 당겨 계산한다. */
  public static int normalizePayDay(int day) {
    if (day <= 0) return 0;
    return Math.min(day, 31);
  }

  /**
   * 선택한 정산 월(year, month)의 기간 [from, toExclusive).
   * 정산 시작일이 1일이면 그 달 1일~말일, 25일이면 그 달 25일 ~ 다음 달 24일.
   */
  public static LocalDate[] rangeFor(int year, int month, int payStartDay) {
    int day = normalizeStartDay(payStartDay);
    LocalDate from = LocalDate.of(year, month, day);
    LocalDate toExclusive = from.plusMonths(1);
    return new LocalDate[] {from, toExclusive};
  }

  /** 달력 월 표시용 [월 1일, 다음 달 1일). */
  public static LocalDate[] calendarMonth(int year, int month) {
    LocalDate from = LocalDate.of(year, month, 1);
    return new LocalDate[] {from, from.plusMonths(1)};
  }

  public static final class Week {
    public final int index; // 1부터
    public final LocalDate start; // 월요일(기간 시작에 잘리면 기간 시작일)
    public final LocalDate end;   // 일요일(기간 끝에 잘리면 기간 마지막 날)
    public final boolean clippedAtStart;
    public final boolean clippedAtEnd;

    Week(int index, LocalDate start, LocalDate end, boolean cs, boolean ce) {
      this.index = index;
      this.start = start;
      this.end = end;
      this.clippedAtStart = cs;
      this.clippedAtEnd = ce;
    }

    public String label() {
      return start.getMonthValue() + "/" + start.getDayOfMonth() + "~" + end.getMonthValue() + "/" + end.getDayOfMonth();
    }
  }

  /**
   * [from, toExclusive) 안에 걸치는 월~일 주차 목록. 경계에 걸린 주는 기간 안쪽으로 잘라
   * 표시한다(그 주에 기간 안에서 일한 시간만으로 주휴수당을 판정).
   */
  public static List<Week> weeksIn(LocalDate from, LocalDate toExclusive) {
    List<Week> out = new ArrayList<>();
    if (from == null || toExclusive == null || !toExclusive.isAfter(from)) return out;
    LocalDate last = toExclusive.minusDays(1);
    LocalDate monday = from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    int idx = 1;
    while (!monday.isAfter(last)) {
      LocalDate sunday = monday.plusDays(6);
      LocalDate a = monday.isBefore(from) ? from : monday;
      LocalDate b = sunday.isAfter(last) ? last : sunday;
      out.add(new Week(idx++, a, b, monday.isBefore(from), sunday.isAfter(last)));
      monday = monday.plusWeeks(1);
    }
    return out;
  }

  /**
   * 주휴수당·주 40시간 연장 판정에 쓰는 <b>온전한 월~일 주</b> 목록.
   *
   * <p>정산 시작일이 25일이면 12/21~12/27 같은 주가 두 정산 기간에 걸쳐 잘린다. 잘린 조각만으로
   * 15시간·개근·40시간을 판정하면 같은 주가 양쪽에서 잘못 계산되므로, 각 주의 <b>일요일이 속한
   * 정산 기간</b> 하나에만 온전한 주를 넣는다(시급노트도 같은 기준: 그 주 일요일이 속한 달에 주휴를
   * 넣는다). 기간 시작 전/끝 뒤의 날은 주휴 판정에만 쓰고 기본급 합계에는 넣지 않는다.
   */
  public static List<Week> allowanceWeeksIn(LocalDate from, LocalDate toExclusive) {
    List<Week> out = new ArrayList<>();
    if (from == null || toExclusive == null || !toExclusive.isAfter(from)) return out;
    LocalDate last = toExclusive.minusDays(1);
    LocalDate monday = weekStart(from);
    int idx = 1;
    while (!monday.isAfter(last)) {
      LocalDate sunday = monday.plusDays(6);
      if (sunday.isAfter(last)) break; // 이 주의 일요일은 다음 정산 기간에 속한다
      out.add(new Week(idx++, monday, sunday, false, false));
      monday = monday.plusWeeks(1);
    }
    return out;
  }

  /** 그 날짜가 속한 주의 월요일. */
  public static LocalDate weekStart(LocalDate date) {
    return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
  }

  /** "2026년 12월" 표시. */
  public static String monthTitle(int year, int month) {
    return year + "년 " + month + "월";
  }

  /** "2026-12-01 ~ 2026-12-31" / "2026-12-25 ~ 2027-01-24" 표시(끝 포함). */
  public static String rangeLabel(LocalDate from, LocalDate toExclusive) {
    LocalDate last = toExclusive.minusDays(1);
    return from.toString() + " ~ " + last.toString();
  }
}
