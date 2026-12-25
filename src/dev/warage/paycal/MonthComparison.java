// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 지난달 대비 실수령액 변화 문구 (순수 Java).
package dev.warage.paycal;

/** 달력·정산 요약의 "지난달 대비 +N원 / -N원" 배지 문구. */
public final class MonthComparison {
  private MonthComparison() {}

  public static String label(long previousNet, int previousShiftCount, long currentNet) {
    if (previousShiftCount <= 0) return "지난달 기록 없음";
    long delta = currentNet - previousNet;
    if (delta > 0) return "지난달 대비 +" + PayRules.won(delta) + "원";
    if (delta < 0) return "지난달 대비 -" + PayRules.won(-delta) + "원";
    return "지난달과 같음";
  }

  public static boolean hasDelta(int previousShiftCount) {
    return previousShiftCount > 0;
  }
}
