// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.6 — 정직원(월급제) 기본 근무시간 창과 자동 연장(1.5배)·야간 가산(0.5배) 계산(순수 Java).
package dev.warage.paycal;

/**
 * 정직원(월급제)이 정한 기본 출퇴근 시간(예: 16:00~22:00)을 기준으로
 * 근무 한 건을 "기본 시간 안(월 기본급에 포함 → 추가 0원)"과 "기본 시간 밖(자동 연장 × 1.5)"으로 나눈다.
 *
 * <ul>
 *   <li>기본 시간 밖 = 일찍 출근한 시간 + 늦게까지 남은 시간 모두. 자정을 넘기는 근무·기본 시간도 분 단위로 맞춘다.</li>
 *   <li>휴게시간은 기본 시간 안에서 먼저 빠지고, 남으면 기본 시간 밖에서 뺀다.</li>
 *   <li>기본 시간 밖 연장 중 22:00~06:00(야간)에 걸친 분은 따로 세어 +0.5배를 더한다(근무지 nightAllowance가 켜져 있을 때).</li>
 *   <li>기본 시간을 설정하지 않았으면(UNSET) 이 계산을 쓰지 않고 기존 v0.2.4 월급제 계산 그대로다.</li>
 * </ul>
 */
public final class RegularHours {
  /** 설정 안 함. */
  public static final int UNSET = -1;
  /** 기본 시간 밖 근무의 연장 배수(1.5배). */
  public static final double OVERTIME_RATE = 1.5;
  /** 연장 중 야간(22:00~06:00)에 더하는 가산 배수(0.5배). */
  public static final double NIGHT_EXTRA_RATE = 0.5;

  private RegularHours() {}

  /** 0..1439(하루 안의 분)이면 유효한 시각. */
  public static boolean isValidClock(int minutes) {
    return minutes >= 0 && minutes <= 1439;
  }

  /** 유효한 시각이 아니면 UNSET(-1). */
  public static int normalizeClock(int minutes) {
    return isValidClock(minutes) ? minutes : UNSET;
  }

  /** 시작·종료가 모두 유효하고 서로 다르면 기본 시간 창이 설정된 것. */
  public static boolean isSet(int startMin, int endMin) {
    return isValidClock(startMin) && isValidClock(endMin) && startMin != endMin;
  }

  /** 기본 시간 창의 길이(분) — 종료가 시작보다 작으면 자정을 넘긴 것(예: 22:00~06:00 = 480분). */
  public static int lengthMinutes(int startMin, int endMin) {
    if (!isSet(startMin, endMin)) return 0;
    int end = endMin > startMin ? endMin : endMin + 1440;
    return end - startMin;
  }

  /** 기본 시간 창 표시 — "16:00~22:00" / "22:00~익일 06:00". 미설정이면 "". */
  public static String windowLabel(int startMin, int endMin) {
    if (!isSet(startMin, endMin)) return "";
    int end = endMin > startMin ? endMin : endMin + 1440;
    return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(end);
  }

  /** 근무 한 건을 기본 시간 안/밖/야간 연장으로 나눈 결과(분). */
  public static final class Split {
    /** 휴게 포함 체류 시간(분). */
    public int span;
    /** 기본 시간 창과 겹친 시간(휴게 차감 전). */
    public int inMinutes;
    /** 기본 시간 밖 시간(휴게 차감 전). */
    public int outMinutes;
    /** 기본 시간 안 실제 근무(휴게 차감 후) — 월 기본급에 포함, 추가 0원. */
    public int regularMinutes;
    /** 기본 시간 밖 실제 근무(휴게 차감 후) — 자동 연장 1.5배. */
    public int overtimeMinutes;
    /** 연장 중 야간(22:00~06:00)에 걸친 분 — +0.5배 가산. */
    public int nightOvertimeMinutes;
  }

  /**
   * 근무 [startMin, endMin](endMin &lt; startMin이면 자정 넘김)을 기본 시간 창과 비교한다.
   * 근무가 기본 시간보다 길거나, 기본 시간이 자정을 넘기거나, 근무가 자정을 넘겨도 분 단위로 맞춘다.
   */
  public static Split split(int startMin, int endMin, int breakMinutes, int regStart, int regEnd) {
    Split s = new Split();
    // 근무 종료는 자정(1440)이나 익일(1441..2879)까지 올 수 있다(Shift.endMin 규약).
    if (!isValidClock(startMin) || endMin < 0 || endMin > 2879 || endMin == startMin) return s;
    int endAbs = endMin > startMin ? endMin : endMin + 1440;
    int total = endAbs - startMin;
    s.span = total;
    int br = Math.max(0, Math.min(breakMinutes, total));
    if (!isSet(regStart, regEnd)) {
      s.regularMinutes = Math.max(0, total - br);
      return s;
    }
    int regLen = lengthMinutes(regStart, regEnd);
    int in = 0;
    int nightInside = 0;
    // 하루(1440분) 안의 근무가 자정을 넘겨 최대 다음 날까지 이어지므로 기본 창을 하루 단위로 겹쳐 본다.
    for (int k = -2; k <= 3; k++) {
      int a = regStart + k * 1440;
      int b = a + regLen;
      int ovA = Math.max(startMin, a);
      int ovB = Math.min(endAbs, b);
      if (ovB > ovA) {
        in += ovB - ovA;
        nightInside += Shift.nightOverlap(ovA, ovB);
      }
    }
    s.inMinutes = in;
    s.outMinutes = Math.max(0, total - in);
    int brIn = Math.min(br, s.inMinutes);
    s.regularMinutes = s.inMinutes - brIn;
    int brLeft = br - brIn;
    s.overtimeMinutes = Math.max(0, s.outMinutes - Math.min(brLeft, s.outMinutes));
    int nightTotal = Shift.nightOverlap(startMin, endAbs);
    int nightOutRaw = Math.max(0, nightTotal - nightInside);
    s.nightOvertimeMinutes = Math.max(0, nightOutRaw - Math.min(brLeft, nightOutRaw));
    return s;
  }

  /** 연장 수당(원) — 기본 시간 밖 분 × 통상시급 × 1.5. */
  public static long overtimePay(int overtimeMinutes, long ordinaryHourlyWage) {
    if (overtimeMinutes <= 0 || ordinaryHourlyWage <= 0) return 0L;
    return Math.round(overtimeMinutes * (double) ordinaryHourlyWage * OVERTIME_RATE / 60.0);
  }

  /** 야간 가산(원) — 야간 연장 분 × 통상시급 × 0.5. */
  public static long nightExtraPay(int nightOvertimeMinutes, long ordinaryHourlyWage) {
    if (nightOvertimeMinutes <= 0 || ordinaryHourlyWage <= 0) return 0L;
    return Math.round(nightOvertimeMinutes * (double) ordinaryHourlyWage * NIGHT_EXTRA_RATE / 60.0);
  }

  /**
   * 하루 근무 한 건의 표시 줄 — 정직원 기본 시간이 설정된 근무지에서만 쓴다.
   * 예: "기본 6시간 · 연장 2시간 (+27,273원)" / "기본 6시간 · 기본 근무".
   */
  public static String dayLine(Split sp, long ordinaryHourlyWage, boolean nightAllowance) {
    if (sp == null) return "";
    String base = "기본 " + PayRules.hoursLabel(sp.regularMinutes);
    if (sp.overtimeMinutes <= 0) return base + " · 기본 근무";
    long pay = overtimePay(sp.overtimeMinutes, ordinaryHourlyWage)
        + (nightAllowance ? nightExtraPay(sp.nightOvertimeMinutes, ordinaryHourlyWage) : 0L);
    String line = base + " · 연장 " + PayRules.hoursLabel(sp.overtimeMinutes) + " (+" + PayRules.won(pay) + "원)";
    if (nightAllowance && sp.nightOvertimeMinutes > 0) {
      line += " · 야간 " + PayRules.hoursLabel(sp.nightOvertimeMinutes);
    }
    return line;
  }
}
