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
  /**
   * v0.2.4: 휴가·근무 상태 — ""(근무) / "annual"(연차·유급 8h) / "half"(반차·유급 4h) /
   * "unpaid"(무급휴가). 시프티·하우머치의 연차·반차·무급휴무 벤치마크.
   */
  public String leaveType;
  /** v0.2.4: 특근(휴무일·고정 휴무 초과 근무) 표시. 월급제 고정 휴무 대비 특근 집계 배지에 쓴다. */
  public boolean specialWork;
  public String memo;

  /** v0.2.4: 연차(유급 8시간). */
  public static final String LEAVE_ANNUAL = "annual";
  /** v0.2.4: 반차(유급 4시간). */
  public static final String LEAVE_HALF = "half";
  /** v0.2.4: 무급휴가(유급 시간 0, 결근 차감 없음). */
  public static final String LEAVE_UNPAID = "unpaid";
  /** v0.2.4: 유급 연차의 하루 소정근로시간(분). */
  public static final int ANNUAL_PAID_MINUTES = PayRules.DAILY_FULL_MINUTES;
  /** v0.2.4: 유급 반차의 소정근로시간(분). */
  public static final int HALF_PAID_MINUTES = PayRules.DAILY_FULL_MINUTES / 2;

  public Shift() {
    this.id = "";
    this.workplaceId = "";
    this.date = "";
    this.startMin = 9 * 60;
    this.endMin = 15 * 60;
    this.breakMinutes = 0;
    this.absent = false;
    this.leaveType = "";
    this.specialWork = false;
    this.memo = "";
  }

  /** v0.2.4: 알려진 휴가 상태만 인정한다. 그 밖의 값·빈 값은 빈 문자열(일반 근무). */
  public static String normalizeLeave(String raw) {
    if (LEAVE_ANNUAL.equals(raw)) return LEAVE_ANNUAL;
    if (LEAVE_HALF.equals(raw)) return LEAVE_HALF;
    if (LEAVE_UNPAID.equals(raw)) return LEAVE_UNPAID;
    return "";
  }

  /** v0.2.4: 휴가 상태가 있는지(연차·반차·무급휴가). */
  public boolean isLeave() {
    return !normalizeLeave(leaveType).isEmpty();
  }

  /** v0.2.4: 유급 휴가인지(연차·반차). */
  public boolean isPaidLeave() {
    String t = normalizeLeave(leaveType);
    return LEAVE_ANNUAL.equals(t) || LEAVE_HALF.equals(t);
  }

  /** v0.2.4: 유급 휴가의 유급 소정근로시간(분) — 연차 480분(8h), 반차 240분(4h), 그 밖은 0. */
  public int leavePaidMinutes() {
    String t = normalizeLeave(leaveType);
    if (LEAVE_ANNUAL.equals(t)) return ANNUAL_PAID_MINUTES;
    if (LEAVE_HALF.equals(t)) return HALF_PAID_MINUTES;
    return 0;
  }

  /** v0.2.4: 휴가 상태 한글 라벨 — "연차" / "반차" / "무급휴가" / "". */
  public String leaveLabel() {
    String t = normalizeLeave(leaveType);
    if (LEAVE_ANNUAL.equals(t)) return "연차";
    if (LEAVE_HALF.equals(t)) return "반차";
    if (LEAVE_UNPAID.equals(t)) return "무급휴가";
    return "";
  }

  /** v0.2.4: 달력 칩용 짧은 라벨 — "연차" / "반차" / "무급" / "". */
  public String leaveShortLabel() {
    String t = normalizeLeave(leaveType);
    if (LEAVE_ANNUAL.equals(t)) return "연차";
    if (LEAVE_HALF.equals(t)) return "반차";
    if (LEAVE_UNPAID.equals(t)) return "무급";
    return "";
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

  /** 실제 근무 시간(휴게 제외, 분). 결근·휴가(연차·반차·무급휴가)면 0. */
  public int workedMinutes() {
    if (absent || isLeave()) return 0;
    return Math.max(0, spanMinutes() - Math.max(0, breakMinutes));
  }

  /** 휴게 제외 없이 남은 시간(분)에서 야간(22:00~06:00)에 걸치는 분. */
  public int rawNightMinutes() {
    if (absent || isLeave()) return 0;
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

  /** v0.3.2: 한 건의 근무로 기록할 수 있는 최대 길이(분) — 24시간. */
  public static final int MAX_SPAN_MINUTES = 1440;

  /**
   * v0.3.2: 출근 시각과 경과한 분으로 종료 시각(자정 기준 누른 분)을 구한다.
   * 날짜가 바뀌는 장시간 근무(24시간 넘음)를 시각만 비교해 몇 분짜리로 둔갑시키지 않게, 경과 분을
   * 그대로 더하고 1분~24시간 안으로 자른다. 예: 09:00 출근 · 25시간 경과 → 1980(=익일 09:00, 24시간).
   */
  public static int endMinForElapsed(int startMin, long elapsedMinutes) {
    int st = Math.max(0, Math.min(1439, startMin));
    long el = Math.max(1L, Math.min(MAX_SPAN_MINUTES, elapsedMinutes));
    return (int) Math.min(2879L, st + el);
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
    s.leaveType = normalizeLeave(leaveType);
    s.specialWork = specialWork;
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
