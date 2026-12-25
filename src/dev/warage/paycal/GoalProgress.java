// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.3 — 목표 월 실수령액 대비 진행률 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.List;

/**
 * 근무지의 월 목표 실수령액({@link Workplace#monthlyGoal})과 이번 정산 기간 예상 실수령액을 비교해
 * 진행률 막대·문구에 필요한 숫자를 만든다.
 *
 * <ul>
 *   <li>목표가 0/음수면 목표 없음(막대를 그리지 않는다).</li>
 *   <li>진행률 = floor(실수령 ÷ 목표 × 100). 막대 폭은 0~100%로 자른다.</li>
 *   <li>전체 보기에서는 목표가 설정된 근무지들의 목표를 합산한다(근무지 필터를 고르면 그 근무지 목표).</li>
 * </ul>
 */
public final class GoalProgress {
  public final long goal;
  public final long net;

  private GoalProgress(long goal, long net) {
    this.goal = Math.max(0L, goal);
    this.net = Math.max(0L, net);
  }

  public static GoalProgress of(long goal, long net) {
    return new GoalProgress(goal, net);
  }

  /**
   * 합계 목표. {@code filterWorkplaceId}가 null/빈 문자열이면 모든 근무지의 목표 합,
   * 지정하면 그 근무지의 목표만 돌려준다.
   */
  public static long totalGoal(List<Workplace> workplaces, String filterWorkplaceId) {
    if (workplaces == null) return 0L;
    boolean filter = filterWorkplaceId != null && !filterWorkplaceId.isEmpty();
    long sum = 0L;
    for (Workplace w : workplaces) {
      if (w == null) continue;
      if (filter && !filterWorkplaceId.equals(w.id)) continue;
      if (w.monthlyGoal > 0) {
        // v0.0.4: 합이 long을 넘으면 Long.MAX_VALUE에서 멈춘다(음수로 돌아가지 않게).
        if (sum > Long.MAX_VALUE - w.monthlyGoal) return Long.MAX_VALUE;
        sum += w.monthlyGoal;
      }
    }
    return sum;
  }

  public boolean hasGoal() {
    return goal > 0L;
  }

  public boolean reached() {
    return goal > 0L && net >= goal;
  }

  /**
   * floor(실수령 ÷ 목표 × 100). 목표가 없으면 0. 100을 넘을 수 있다.
   * v0.0.4: net × 100이 long 범위를 넘어 음수로 돌아가던 버그 → BigInteger로 정확히 계산하고
   * int 범위에서 멈춘다.
   */
  public int percent() {
    if (goal <= 0L || net <= 0L) return 0;
    java.math.BigInteger p = java.math.BigInteger.valueOf(net)
        .multiply(java.math.BigInteger.valueOf(100L))
        .divide(java.math.BigInteger.valueOf(goal));
    java.math.BigInteger max = java.math.BigInteger.valueOf(Integer.MAX_VALUE);
    return p.compareTo(max) > 0 ? Integer.MAX_VALUE : p.intValue();
  }

  /** 막대에 채울 퍼센트(0~100으로 자름). */
  public int barPercent() {
    int p = percent();
    if (p < 0) return 0;
    return Math.min(100, p);
  }

  /** 막대 채움 비율 0.0f~1.0f. */
  public float barFraction() {
    return barPercent() / 100f;
  }

  /** 목표까지 남은 금액(달성하면 0). */
  public long remaining() {
    return Math.max(0L, goal - net);
  }

  /** 목표를 넘긴 금액(미달이면 0). */
  public long exceeded() {
    return Math.max(0L, net - goal);
  }

  /** 요약 카드·접근성용 한 줄 문구. 목표가 없으면 빈 문자열. */
  public String label() {
    if (goal <= 0L) return "";
    if (reached()) {
      return "목표 " + PayRules.won(goal) + "원 달성 (" + percent() + "%) · +" + PayRules.won(exceeded()) + "원";
    }
    return "목표 " + PayRules.won(goal) + "원 중 " + percent() + "% · " + PayRules.won(remaining()) + "원 남음";
  }

  public String accessibilityLabel() {
    if (goal <= 0L) return "";
    return "월 목표 실수령액 " + PayRules.won(goal) + "원 대비 " + percent() + "% 달성";
  }
}
