// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.4 — 다가오는 공휴일 미리보기 · 고정 휴무/연차 잔여 한 줄 요약 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 달력 탭 위 한 줄 컴팩트 카드에 쓰는 <b>다가오는 공휴일 미리보기</b>와 <b>고정 휴무·연차 잔여 요약</b>.
 *
 * <ul>
 *   <li>다가오는 공휴일: 오늘부터 {@link #WINDOW_DAYS}일(60일) 안의 공휴일을 날짜 순으로 최대 {@link #MAX_ITEMS}건(3건)
 *       보여 준다 — 예: {@code 1/1 신정 · D-5}. 12월→1월 해 넘김은 {@link LocalDate#plusDays}로 정확히 세고,
 *       표에 수록된 해가 바뀌어도(2026→2027) 두 해를 이어서 찾는다. 윤년(2월 29일)도 날짜 계산 그대로다.
 *       표에 없는 해(2028년 이후)는 공휴일이 나오지 않는다({@link Holiday#covers}).</li>
 *   <li>고정 휴무: 근무지의 월 고정 휴무일(예: 월 6회) 중 그 달(달력에서 보고 있는 연·월)에 정기 휴무로 기록한
 *       일수를 {@link LeaveBalance#regularOffSummary}로 \"고정 휴무 6일 중 2일 사용 (잔여 4일)\"처럼 적는다.</li>
 *   <li>연차: 그 해의 유급휴가 사용/잔여를 {@link LeaveBalance#paidLeaveSummary}로 \"연차 14.5일 남음 (연 15일)\"처럼 적는다.</li>
 *   <li>글은 전부 한 줄에 담되 카드의 TextView는 줄바꿈을 허용한다(360dp에서 길면 다음 줄로 넘어가고 잘리지 않는다).</li>
 * </ul>
 */
public final class HolidayPreview {
  /** 다가오는 공휴일을 찾는 기간(오늘 포함, 일). */
  public static final int WINDOW_DAYS = 60;
  /** 보여 주는 공휴일 최대 건수. */
  public static final int MAX_ITEMS = 3;
  /** 카드 둘째 줄의 머리말. */
  public static final String HOLIDAY_TITLE = "다가오는 공휴일";

  private HolidayPreview() {}

  /** 다가오는 공휴일 한 건. */
  public static final class Item {
    public final LocalDate date;
    /** 달력·요약에 쓰는 짧은 이름(\"신정\"·\"설날\"·\"성탄절\"·\"대체·성탄절\" …). */
    public final String name;
    /** 오늘부터 며칠 뒤인지(오늘이면 0). */
    public final int daysUntil;

    Item(LocalDate date, String name, int daysUntil) {
      this.date = date;
      this.name = name == null ? "" : name;
      this.daysUntil = daysUntil;
    }

    /** \"1/1\" — 월/일. */
    public String shortDate() {
      return date.getMonthValue() + "/" + date.getDayOfMonth();
    }

    /** \"D-5\" — 오늘이면 \"오늘\". */
    public String dLabel() {
      return daysUntil <= 0 ? "오늘" : "D-" + daysUntil;
    }

    /** \"1/1 신정 · D-5\". */
    public String label() {
      return shortDate() + " " + name + " · " + dLabel();
    }

    /** 화면 읽기용 — \"1월 1일 신정, 5일 남음\". */
    public String accessibilityLabel() {
      String s = date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 " + name;
      return daysUntil <= 0 ? s + ", 오늘" : s + ", " + daysUntil + "일 남음";
    }
  }

  /** [today, today+days]의 끝 날(포함). days가 음수면 오늘. */
  public static LocalDate windowEnd(LocalDate today, int days) {
    if (today == null) return null;
    return today.plusDays(Math.max(0, days));
  }

  /**
   * 오늘(today)부터 windowDays일 안(양 끝 포함) 공휴일을 날짜 순으로 최대 maxItems개.
   * today가 null이거나 maxItems가 0 이하면 빈 목록. windowDays는 0~3660일로 자른다.
   */
  public static List<Item> upcoming(LocalDate today, int windowDays, int maxItems) {
    List<Item> out = new ArrayList<>();
    if (today == null || maxItems <= 0) return out;
    int win = Math.max(0, Math.min(windowDays, 3660));
    LocalDate end = today.plusDays(win);
    for (int y = today.getYear(); y <= end.getYear(); y++) {
      for (Holiday.Day d : Holiday.all(y)) {
        if (d.date.isBefore(today) || d.date.isAfter(end)) continue;
        int until = (int) ChronoUnit.DAYS.between(today, d.date);
        out.add(new Item(d.date, d.shortLabel(), until));
      }
    }
    Collections.sort(out, (a, b) -> a.date.compareTo(b.date));
    if (out.size() > maxItems) return new ArrayList<>(out.subList(0, maxItems));
    return out;
  }

  /** 기본 기간(60일)·기본 최대 건수(3건)의 다가오는 공휴일. */
  public static List<Item> upcoming(LocalDate today) {
    return upcoming(today, WINDOW_DAYS, MAX_ITEMS);
  }

  /** \"다가오는 공휴일 · 1/1 신정 · D-5, 2/6 설날 · D-41\" — 없으면 빈 문자열. */
  public static String holidayLine(LocalDate today, int windowDays, int maxItems) {
    List<Item> items = upcoming(today, windowDays, maxItems);
    if (items.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(HOLIDAY_TITLE).append(" · ");
    for (int i = 0; i < items.size(); i++) {
      if (i > 0) sb.append(", ");
      sb.append(items.get(i).label());
    }
    return sb.toString();
  }

  /** 기본 기간·건수의 한 줄 — 없으면 빈 문자열. */
  public static String holidayLine(LocalDate today) {
    return holidayLine(today, WINDOW_DAYS, MAX_ITEMS);
  }

  /** 달력 탭 한 줄 컴팩트 카드의 두 줄(고정 휴무·연차 잔여 / 다가오는 공휴일). */
  public static final class Strip {
    /** \"고정 휴무 6일 중 2일 사용 (잔여 4일) · 연차 14.5일 남음 (연 15일)\" — 없으면 빈 문자열. */
    public String offLine = "";
    /** \"다가오는 공휴일 · 1/1 신정 · D-5…\" — 없으면 빈 문자열. */
    public String holidayLine = "";

    public boolean hasOffLine() {
      return offLine != null && !offLine.isEmpty();
    }

    public boolean hasHolidayLine() {
      return holidayLine != null && !holidayLine.isEmpty();
    }

    /** 둘 다 비어 카드를 그리지 않아도 되는지. */
    public boolean isEmpty() {
      return !hasOffLine() && !hasHolidayLine();
    }

    /** 화면 읽기용 설명. */
    public String accessibilityLabel() {
      if (hasOffLine() && hasHolidayLine()) return offLine + ". " + holidayLine;
      if (hasOffLine()) return offLine;
      return hasHolidayLine() ? holidayLine : "";
    }
  }

  /**
   * 달력 탭 요약 — workplaces(화면에 보이는 근무지)의 고정 휴무 사용(calendarYear·calendarMonth 달력 기준)과
   * 연간 유급휴가 잔여(calendarYear 기준)를 합쳐 한 줄로, 다가오는 공휴일은 today 기준으로 담는다.
   */
  public static Strip strip(List<Workplace> workplaces, List<LeaveEntry> entries, List<Shift> shifts,
      LocalDate today, int calendarYear, int calendarMonth) {
    Strip s = new Strip();
    s.holidayLine = holidayLine(today);
    int quota = 0;
    int used = 0;
    double granted = 0.0;
    double usedPaid = 0.0;
    boolean anyPaid = false;
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null) continue;
        int m = PayRules.normalizeOffDays(w.monthlyOffDays);
        if (m > 0) {
          quota += m;
          used += Math.max(0, LeaveBalance.regularOffUsed(entries, w.id, calendarYear, calendarMonth));
        }
        LeaveBalance.PaidLeave p = LeaveBalance.paidLeaveForYear(w, entries, shifts, calendarYear);
        if (p.granted > 0) {
          anyPaid = true;
          granted += p.granted;
          usedPaid += p.used;
        }
      }
    }
    StringBuilder sb = new StringBuilder();
    if (quota > 0) {
      int left = quota - used;
      sb.append("고정 휴무 ").append(quota).append("일 중 ").append(used).append("일 사용 (")
          .append(left < 0 ? (-left) + "일 초과" : "잔여 " + left + "일").append(')');
    }
    if (anyPaid) {
      if (sb.length() > 0) sb.append(" · ");
      double rem = Math.round((granted - usedPaid) * 2.0) / 2.0;
      if (rem < 0) {
        sb.append("연차 ").append(LeaveBalance.dayLabel(-rem)).append("일 초과 사용 (연 ")
            .append(LeaveBalance.dayLabel(granted)).append("일)");
      } else {
        sb.append("연차 ").append(LeaveBalance.dayLabel(rem)).append("일 남음 (연 ")
            .append(LeaveBalance.dayLabel(granted)).append("일)");
      }
    }
    s.offLine = sb.toString();
    return s;
  }

  /**
   * 360dp 휴대폰 카드 안쪽(좌우 여백 14dp × 2를 뺀 288dp)에 글자가 몇 줄로 넘어가는지 어림한다.
   * 테스트에서 "줄바꿈이 2줄을 넘지 않는다"를 확인하는 용도 — ASCII·기호 0.62em, 한글 1.0em.
   */
  public static int estimatedLines(String text, float sp, float maxWidthDp) {
    if (text == null || text.isEmpty() || maxWidthDp <= 0f || sp <= 0f) return 0;
    float w = 0f;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      w += (c < 0x80 ? 0.62f : 1.0f) * sp;
    }
    return (int) Math.ceil(w / maxWidthDp);
  }
}
