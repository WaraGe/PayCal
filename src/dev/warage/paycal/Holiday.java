// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 대한민국 법정공휴일·대체공휴일 표 (2026·2027, 순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2026·2027년 대한민국 공휴일.
 *
 * <p>근거: 「관공서의 공휴일에 관한 규정」(대통령령 제36290호, 2026-04-30 일부개정 — 2026년부터
 * 노동절(5-01)·제헌절(7-17)이 공휴일, 대체공휴일 대상에도 포함), 「공직선거법」 제34조 선거일
 * (2026-06-03 제9회 전국동시지방선거). 음력 명절·부처님오신날 양력 날짜는 우주항공청 「2026·2027년
 * 월력요항」(한국천문연구원 달력자료) 기준.
 *
 * <p>임시공휴일은 정부가 수시로 지정하므로 이 표에 넣지 않는다. 2028년 이후는 아직 공휴일 규정으로
 * 확정 계산할 음력 자료를 넣지 않았고, {@link #holidayName(int, int, int)}가 null을 돌려준다.
 */
public final class Holiday {
  public static final String KIND_PUBLIC = "public";
  public static final String KIND_SUBSTITUTE = "substitute";
  public static final String KIND_ELECTION = "election";

  public static final class Day {
    public final LocalDate date;
    public final String name;
    public final String basis; // 대체공휴일의 원래 공휴일(없으면 빈 문자열)
    public final String kind;

    Day(int year, int month, int day, String name, String basis, String kind) {
      this.date = LocalDate.of(year, month, day);
      this.name = name;
      this.basis = basis == null ? "" : basis;
      this.kind = kind;
    }

    public boolean isSubstitute() {
      return KIND_SUBSTITUTE.equals(kind);
    }

    /** 상시 5인 이상 사업장에서 휴일근로 가산(8시간 이내 1.5배, 초과 2배)이 적용되는 공휴일인지. */
    public boolean isOvertimeSubject() {
      return true;
    }

    /** 달력 칸에 들어가는 짧은 이름. */
    public String shortLabel() {
      if (isSubstitute() && !basis.isEmpty()) {
        String b = "기독탄신일".equals(basis) ? "성탄절" : basis;
        return "대체·" + b;
      }
      if ("기독탄신일".equals(name)) return "성탄절";
      if ("1월 1일".equals(name)) return "신정";
      if ("설날 전날".equals(name) || "설날 다음 날".equals(name)) return "설날";
      if ("추석 전날".equals(name) || "추석 다음 날".equals(name)) return "추석";
      if ("전국동시지방선거일".equals(name)) return "지방선거";
      return name;
    }
  }

  private static final Day[] ALL = {
      // ---- 2026 ----
      new Day(2026, 1, 1, "1월 1일", "", KIND_PUBLIC),
      new Day(2026, 2, 16, "설날 전날", "", KIND_PUBLIC),
      new Day(2026, 2, 17, "설날", "", KIND_PUBLIC),
      new Day(2026, 2, 18, "설날 다음 날", "", KIND_PUBLIC),
      new Day(2026, 3, 1, "삼일절", "", KIND_PUBLIC),
      new Day(2026, 3, 2, "대체공휴일", "삼일절", KIND_SUBSTITUTE),
      new Day(2026, 5, 1, "노동절", "", KIND_PUBLIC),
      new Day(2026, 5, 5, "어린이날", "", KIND_PUBLIC),
      new Day(2026, 5, 24, "부처님오신날", "", KIND_PUBLIC),
      new Day(2026, 5, 25, "대체공휴일", "부처님오신날", KIND_SUBSTITUTE),
      new Day(2026, 6, 3, "전국동시지방선거일", "", KIND_ELECTION),
      new Day(2026, 6, 6, "현충일", "", KIND_PUBLIC),
      new Day(2026, 7, 17, "제헌절", "", KIND_PUBLIC),
      new Day(2026, 8, 15, "광복절", "", KIND_PUBLIC),
      new Day(2026, 8, 17, "대체공휴일", "광복절", KIND_SUBSTITUTE),
      new Day(2026, 9, 24, "추석 전날", "", KIND_PUBLIC),
      new Day(2026, 9, 25, "추석", "", KIND_PUBLIC),
      new Day(2026, 9, 26, "추석 다음 날", "", KIND_PUBLIC),
      new Day(2026, 10, 3, "개천절", "", KIND_PUBLIC),
      new Day(2026, 10, 5, "대체공휴일", "개천절", KIND_SUBSTITUTE),
      new Day(2026, 10, 9, "한글날", "", KIND_PUBLIC),
      new Day(2026, 12, 25, "기독탄신일", "", KIND_PUBLIC),
      // ---- 2027 ----
      new Day(2027, 1, 1, "1월 1일", "", KIND_PUBLIC),
      new Day(2027, 2, 6, "설날 전날", "", KIND_PUBLIC),
      new Day(2027, 2, 7, "설날", "", KIND_PUBLIC),
      new Day(2027, 2, 8, "설날 다음 날", "", KIND_PUBLIC),
      new Day(2027, 2, 9, "대체공휴일", "설날", KIND_SUBSTITUTE),
      new Day(2027, 3, 1, "삼일절", "", KIND_PUBLIC),
      new Day(2027, 5, 1, "노동절", "", KIND_PUBLIC),
      new Day(2027, 5, 3, "대체공휴일", "노동절", KIND_SUBSTITUTE),
      new Day(2027, 5, 5, "어린이날", "", KIND_PUBLIC),
      new Day(2027, 5, 13, "부처님오신날", "", KIND_PUBLIC),
      new Day(2027, 6, 6, "현충일", "", KIND_PUBLIC),
      new Day(2027, 7, 17, "제헌절", "", KIND_PUBLIC),
      new Day(2027, 7, 19, "대체공휴일", "제헌절", KIND_SUBSTITUTE),
      new Day(2027, 8, 15, "광복절", "", KIND_PUBLIC),
      new Day(2027, 8, 16, "대체공휴일", "광복절", KIND_SUBSTITUTE),
      new Day(2027, 9, 14, "추석 전날", "", KIND_PUBLIC),
      new Day(2027, 9, 15, "추석", "", KIND_PUBLIC),
      new Day(2027, 9, 16, "추석 다음 날", "", KIND_PUBLIC),
      new Day(2027, 10, 3, "개천절", "", KIND_PUBLIC),
      new Day(2027, 10, 4, "대체공휴일", "개천절", KIND_SUBSTITUTE),
      new Day(2027, 10, 9, "한글날", "", KIND_PUBLIC),
      new Day(2027, 10, 11, "대체공휴일", "한글날", KIND_SUBSTITUTE),
      new Day(2027, 12, 25, "기독탄신일", "", KIND_PUBLIC),
      new Day(2027, 12, 27, "대체공휴일", "기독탄신일", KIND_SUBSTITUTE),
  };

  private static final Map<String, Day> INDEX = new LinkedHashMap<>();

  static {
    for (Day d : ALL) INDEX.put(d.date.toString(), d);
  }

  private Holiday() {}

  /** 표에 수록된 연도인지(2026·2027). */
  public static boolean covers(int year) {
    return year == 2026 || year == 2027;
  }

  public static List<Day> all(int year) {
    List<Day> out = new ArrayList<>();
    for (Day d : ALL) if (d.date.getYear() == year) out.add(d);
    return Collections.unmodifiableList(out);
  }

  public static Day find(LocalDate date) {
    if (date == null) return null;
    return INDEX.get(date.toString());
  }

  public static Day find(int year, int month, int day) {
    return INDEX.get(LocalDate.of(year, month, day).toString());
  }

  /** 공휴일 이름(짧은 표시) 또는 공휴일이 아니면 null. */
  public static String holidayName(int year, int month, int day) {
    Day d = find(year, month, day);
    return d == null ? null : d.shortLabel();
  }

  public static boolean isHoliday(LocalDate date) {
    return find(date) != null;
  }

  public static int count(int year) {
    int n = 0;
    for (Day d : ALL) if (d.date.getYear() == year) n++;
    return n;
  }
}
