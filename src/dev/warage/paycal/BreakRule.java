// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.3 — 근로기준법 제54조 휴게시간 자동 제안 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 근무 시간(시작~종료, 휴게 포함)에 맞는 법정 최소 휴게시간을 제안한다.
 *
 * <p>근로기준법 제54조: 사용자는 근로시간이 <b>4시간</b>인 경우에는 <b>30분 이상</b>,
 * <b>8시간</b>인 경우에는 <b>1시간 이상</b>의 휴게시간을 근로시간 도중에 주어야 한다.
 * 그래서 이 도우미는 4시간 이상 30분, 8시간 이상 60분을 제안한다(그 미만 0분).
 *
 * <p>법정 최소보다 짧은 휴게를 입력해도 계산을 막지는 않는다(휴게를 유급으로 주는 사업장 등
 * 계약이 다를 수 있어 안내만 한다). 화면은 {@link #warning(int, int)} 문구를 보여 준다.
 */
public final class BreakRule {
  private BreakRule() {}

  /** 휴게 30분 제안 기준: 4시간(분). */
  public static final int SPAN_30_MINUTES = 4 * 60;
  /** 휴게 60분 제안 기준: 8시간(분). */
  public static final int SPAN_60_MINUTES = 8 * 60;

  /** 시작~종료 사이 시간(분)에 대한 권장 휴게시간(분): 4시간 이상 30, 8시간 이상 60, 그 미만 0. */
  public static int suggestBreakMinutes(int spanMinutes) {
    if (spanMinutes >= SPAN_60_MINUTES) return 60;
    if (spanMinutes >= SPAN_30_MINUTES) return 30;
    return 0;
  }

  /** 입력한 휴게가 법정 최소 제안보다 짧은지. */
  public static boolean isBelowMinimum(int spanMinutes, int breakMinutes) {
    int suggested = suggestBreakMinutes(spanMinutes);
    return suggested > 0 && Math.max(0, breakMinutes) < suggested;
  }

  /**
   * v0.0.4: 휴게시간이 총 체류시간(근무+휴게)과 같거나 길면 실제 근무가 0분으로 계산된다.
   * (기존에는 이런 입력을 "기준 충족"으로 안내하던 버그)
   */
  public static boolean breakExceedsSpan(int spanMinutes, int breakMinutes) {
    return spanMinutes > 0 && Math.max(0, breakMinutes) >= spanMinutes;
  }

  /** 휴게가 총 체류시간을 넘길 때의 안내 문구. */
  private static String exceedsMessage(int spanMinutes, int breakMinutes) {
    return "휴게시간(" + Math.max(0, breakMinutes) + "분)이 총 근무 시간(" + PayRules.hoursLabel(spanMinutes)
        + ")과 같거나 길어 실제 근무가 0분으로 계산됩니다.";
  }

  /** 버튼·칩에 쓸 짧은 제안 문구(예: "9시간 → 휴게 60분"), 제안이 없으면 빈 문자열. */
  public static String suggestionLabel(int spanMinutes) {
    int suggested = suggestBreakMinutes(spanMinutes);
    if (suggested <= 0) return "";
    return PayRules.hoursLabel(spanMinutes) + " → 휴게 " + suggested + "분";
  }

  /** 휴게시간 도우미 안내 문구. */
  public static String hint(int spanMinutes, int breakMinutes) {
    int suggested = suggestBreakMinutes(spanMinutes);
    if (spanMinutes <= 0) return "시작·종료 시각을 넣으면 권장 휴게시간을 알려 줍니다.";
    if (breakExceedsSpan(spanMinutes, breakMinutes)) return exceedsMessage(spanMinutes, breakMinutes);
    if (suggested <= 0) return "4시간 미만 근무는 법정 휴게시간 기준이 없습니다.";
    if (isBelowMinimum(spanMinutes, breakMinutes)) {
      return "근무 " + PayRules.hoursLabel(spanMinutes) + "는 근로기준법 제54조상 휴게 " + suggested
          + "분 이상을 주어야 합니다(현재 " + Math.max(0, breakMinutes) + "분).";
    }
    return "근무 " + PayRules.hoursLabel(spanMinutes) + " · 근로기준법 제54조 기준 휴게 " + suggested
        + "분 이상 충족(" + Math.max(0, breakMinutes) + "분).";
  }

  /** 법정 최소보다 짧거나 휴게가 총 근무시간을 넘을 때 경고 문구, 괜찮으면 null. */
  public static String warning(int spanMinutes, int breakMinutes) {
    if (breakExceedsSpan(spanMinutes, breakMinutes)) return exceedsMessage(spanMinutes, breakMinutes);
    if (!isBelowMinimum(spanMinutes, breakMinutes)) return null;
    int suggested = suggestBreakMinutes(spanMinutes);
    return "근무 " + PayRules.hoursLabel(spanMinutes) + " 기준 휴게 " + suggested
        + "분 이상이어야 합니다(현재 " + Math.max(0, breakMinutes) + "분).";
  }
}
