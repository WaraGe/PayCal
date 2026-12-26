// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 근무 일정 한 건 (순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * 근무 한 건. 날짜(date) + 시작·종료 시각(자정 기준 분). 자정을 넘긴 근무는 endMin ≥ 1440
 * (예: 22:00~02:00 → startMin 1320, endMin 1560)으로 저장하고, 메모리에 잠깐 넣는 값이 아니라
 * date가 근무를 시작한 날이다.
 */
public final class Shift {
  public String id;
  public String workplaceId;
  /** 근무 날짜 ISO(yyyy-MM-dd). */
  public String date;
  /** 시작 시각(0..1439, 자정 기준 분). */
  public int startMin;
  /** 종료 시각(1..2879, 자정 기준 분; 1440 이상이면 다음 날). */
  public int endMin;
  /** 이 근무의 휴게시간(분). 근무지 기본값을 채워 넣는다. */
  public int breakMinutes;
  /** 결근 표시: 일한 시간에 넣지 않고, 그 주 주휴수당(개근)을 깨뜨린다. */
  public boolean absent;
  public String memo;

  public Shift() {
    this.id = "";
    this.workplaceId = "";
    this.date = "";
    this.startMin = 9 * 60;
    this.endMin = 15 * 60;
    this.breakMinutes = 0;
    this.absent = false;
    this.memo = "";
  }

  public Shift(String id, String workplaceId, String date, int startMin, int endMin, int breakMinutes) {
    this();
    this.id = id;
    this.workplaceId = workplaceId;
    this.date = date;
    this.startMin = startMin;
    this.endMin = endMin;
    this.breakMinutes = breakMinutes;
  }

  /**
   * v0.1.8: 날짜는 정확히 10자리 ASCII {@code yyyy-MM-dd}만 인정한다. 예전에는 {@code LocalDate.parse}가
   * 부호 붙은 해({@code -2026-12-10})도 읽어, 백업 검증(10자리만 날짜로 봄)은 '빠진다'고 경고하는데
   * 복원은 기원전 연도 근무로 남기는 불일치가 있었다.
   */
  public static boolean isIsoDate(String s) {
    if (s == null || s.length() != 10) return false;
    for (int i = 0; i < 10; i++) {
      char c = s.charAt(i);
      if (i == 4 || i == 7) {
        if (c != '-') return false;
      } else if (c < '0' || c > '9') {
        return false;
      }
    }
    return true;
  }

  public LocalDate day() {
    if (!isIsoDate(date)) return null;
    try {
      return LocalDate.parse(date);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 자정을 넘겼는지(익일 종료). */
  public boolean overnight() {
    return endMin > 1440 || endMin >= 1440;
  }

  /**
   * 총 체류 시간(휴게 포함, 분). 종료가 시작보다 빠르면 다음 날로 본다.
   * v0.0.4: 시작=종료(0분)는 잘못된 입력이라 0분으로 본다(예전에는 +1440을 더해 24시간으로 처리).
   */
  public int spanMinutes() {
    if (endMin == startMin) return 0;
    int end = endMin;
    if (end < startMin) end += 1440;
    return Math.max(0, end - startMin);
  }

  /** 실제 근무 시간(휴게 제외, 분). 결근이면 0. */
  public int workedMinutes() {
    if (absent) return 0;
    return Math.max(0, spanMinutes() - Math.max(0, breakMinutes));
  }

  /** 휴게 제외 없이 남은 시간(분)에서 야간(22:00~06:00)에 걸치는 분. */
  public int rawNightMinutes() {
    if (absent) return 0;
    int start = startMin;
    int end = endMin;
    if (end == start) return 0;
    if (end < start) end += 1440;
    return nightOverlap(start, end);
  }

  /** [startAbs, endAbs) 구간에서 22:00~06:00 겹침(분). */
  public static int nightOverlap(int startAbs, int endAbs) {
    int total = 0;
    // v0.0.3: 야간 창은 "전날 22:00 ~ 오늘 06:00"이므로 day = -1부터 본다.
    // (day = 0부터 보면 05:00~06:00 / 00:00~06:00 같은 새벽 근무의 야간이 0분으로 빠졌다.)
    for (int day = -1; day <= 2; day++) {
      int nightA = day * 1440 + PayRules.NIGHT_START_MIN; // 22:00
      int nightB = day * 1440 + 1440 + PayRules.NIGHT_END_MIN; // 다음 날 06:00
      int a = Math.max(startAbs, nightA);
      int b = Math.min(endAbs, nightB);
      if (b > a) total += b - a;
    }
    return total;
  }

  public Shift copy() {
    Shift s = new Shift();
    s.id = id;
    s.workplaceId = workplaceId;
    s.date = date;
    s.startMin = startMin;
    s.endMin = endMin;
    s.breakMinutes = breakMinutes;
    s.absent = absent;
    s.memo = memo == null ? "" : memo;
    return s;
  }

  /** "09:00~15:00" / "22:00~익일 02:00" 표시. */
  public String timeLabel() {
    if (endMin >= 1440) {
      return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(endMin);
    }
    if (endMin == startMin) return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(endMin);
    int end = endMin < startMin ? endMin + 1440 : endMin;
    return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(end);
  }
}
