// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.5 — 달력 탭 상단 한 줄 요약 문구(순수 Java).
package dev.warage.paycal;

/**
 * 달력 위 한 줄 요약.
 * 근무 기록이 없는 빈 달은 「1월 · 등록된 근무 없음」처럼 담백하게,
 * 근무가 있는 달은 「12월 예상 1,240,000원 · 근무 12일」처럼 한 줄로 짧게 보여 준다.
 * 숫자와 단위 사이에는 항상 공백을 두고, 끝에 군더더기(· ~ 등)를 붙이지 않는다.
 */
public final class CalendarSummary {
  private CalendarSummary() {}

  public static String line(int month, long net, int workedDays, int shiftCount) {
    int m = Math.max(1, Math.min(12, month));
    long amount = Math.max(0L, net);
    if (shiftCount <= 0 && amount == 0L) return m + "월 · 등록된 근무 없음";
    StringBuilder sb = new StringBuilder();
    sb.append(m).append("월 예상 ").append(PayRules.won(amount)).append("원");
    if (workedDays > 0) sb.append(" · 근무 ").append(workedDays).append("일");
    else if (shiftCount > 0) sb.append(" · 기록 ").append(shiftCount).append("건");
    return sb.toString();
  }
}
