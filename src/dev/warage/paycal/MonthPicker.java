// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.5 — 달력 「2026년 12월 ▾」 연도·월 선택 피커의 범위·라벨·적용 규칙(순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;

/** 달력 상단 월 제목을 누르면 뜨는 연도·월 휠 피커의 순수 계산. */
public final class MonthPicker {
  /** 지금 해 기준 앞뒤로 고를 수 있는 연도 수. */
  public static final int YEAR_SPAN = 10;
  public static final int MIN_MONTH = 1;
  public static final int MAX_MONTH = 12;

  private MonthPicker() {}

  /** 고를 수 있는 연도 범위 [최소, 최대] — 지금 해 ±10년(2026년이면 2016~2036). */
  public static int[] yearRange(int currentYear) {
    int y = Math.max(1, currentYear);
    return new int[]{y - YEAR_SPAN, y + YEAR_SPAN};
  }

  /** 연도를 고를 수 있는 범위 안으로 맞춘다. */
  public static int clampYear(int year, int currentYear) {
    int[] r = yearRange(currentYear);
    return Math.max(r[0], Math.min(r[1], year));
  }

  /** 월을 1~12로 맞춘다. */
  public static int clampMonth(int month) {
    return Math.max(MIN_MONTH, Math.min(MAX_MONTH, month));
  }

  /** 피커 제목 「2026년 12월」. */
  public static String title(int year, int month) {
    return year + "년 " + clampMonth(month) + "월";
  }

  /** 연도 휠 표시 글자 「2026년」. */
  public static String yearLabel(int year) {
    return year + "년";
  }

  /** 월 휠 표시 글자 「12월」. */
  public static String monthLabel(int month) {
    return clampMonth(month) + "월";
  }

  /** 피커를 열 때 휠에 채울 [연도, 월] — 보고 있던 달을 범위 안으로 맞춘다. */
  public static int[] selection(int viewedYear, int viewedMonth, int currentYear) {
    return new int[]{clampYear(viewedYear, currentYear), clampMonth(viewedMonth)};
  }

  /** [오늘] 빠른 이동의 [연도, 월]. */
  public static int[] todaySelection(LocalDate today) {
    LocalDate t = today == null ? LocalDate.now() : today;
    return new int[]{t.getYear(), t.getMonthValue()};
  }

  /** [이동]으로 고른 값을 적용한 뒤의 [연도, 월] — 범위 밖은 범위 안으로 맞춘다. */
  public static int[] apply(int selectedYear, int selectedMonth, int currentYear) {
    return new int[]{clampYear(selectedYear, currentYear), clampMonth(selectedMonth)};
  }
}
