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
