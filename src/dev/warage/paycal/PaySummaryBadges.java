// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.6 — 급여·통계 탭 요약 배지(월 목표 잔여/초과 · 최저임금 충족 여부) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.6: 급여·통계 탭 정산 요약 카드 맨 위에 한눈에 보여 주는 요약 배지 두 가지를 만든다.
 *
 * <ul>
 *   <li><b>월 목표 배지</b>({@link #goal(long, long)}) — 정산 기간 예상 실수령액이 월 목표에
 *       못 미치면 {@code "목표까지 123,456원 남음"}, 넘기면 {@code "목표 +12,345원 초과"},
 *       정확히 100%면 {@code "목표 달성 · 100%"}. 목표가 0/음수면 배지가 없다(null).</li>
 *   <li><b>최저임금 배지</b>({@link #minWage(PayStats)}) — 평균 시급이 최저시급 이상이면
 *       {@code "최저임금 충족 · 102%"}(초록), 1원이라도 낮으면 {@code "최저임금 미달 · 97%"}(주황).
 *       기록이 없거나 평균 시급이 0원이면 배지가 없다(null).</li>
 * </ul>
 *
 * <p>문구는 {@link Lang#format(String, Object...)}의 {@code {0}} 자리표시자로 만든다(단일 패스 치환).
 */
public final class PaySummaryBadges {
  private PaySummaryBadges() {}

  /** 배지 색조 — 화면은 각 색조에 맞는 라이트/다크 팔레트 색을 고른다. */
  public static final int TONE_NEUTRAL = 0;
  public static final int TONE_SUCCESS = 1;
  public static final int TONE_WARNING = 2;
  public static final int TONE_PRIMARY = 3;

  /** 요약 배지 하나. */
  public static final class Badge {
    /** 화면에 보여 줄 짧은 문구(예: "목표까지 123,456원 남음"). */
    public final String text;
    /** 접근성 안내 문장(예: "월 목표 2,000,000원 대비 90% 달성, 목표까지 123,456원 남음"). */
    public final String a11y;
    /** {@link #TONE_NEUTRAL}·{@link #TONE_SUCCESS}·{@link #TONE_WARNING}·{@link #TONE_PRIMARY}. */
    public final int tone;

    Badge(String text, String a11y, int tone) {
      this.text = text == null ? "" : text;
      this.a11y = a11y == null ? "" : a11y;
      this.tone = tone;
    }
  }

  /** 월 목표 대비 잔여/초과 배지. 목표가 0/음수면 null. */
  public static Badge goal(long goal, long net) {
    if (goal <= 0L) return null;
    GoalProgress g = GoalProgress.of(goal, net);
    int pct = g.percent();
    if (g.reached()) {
      long over = g.exceeded();
      if (over > 0L) {
        return new Badge(
            Lang.format("목표 +{0}원 초과", PayRules.won(over)),
            Lang.format("월 목표 {0}원 대비 {1}% 달성, {2}원 초과", PayRules.won(goal), pct, PayRules.won(over)),
            TONE_SUCCESS);
      }
      return new Badge(
          Lang.format("목표 달성 · {0}%", pct),
          Lang.format("월 목표 {0}원 달성 ({1}%)", PayRules.won(goal), pct),
          TONE_SUCCESS);
    }
    long remaining = g.remaining();
    return new Badge(
        Lang.format("목표까지 {0}원 남음", PayRules.won(remaining)),
        Lang.format("월 목표 {0}원 대비 {1}% 달성, 목표까지 {2}원 남음", PayRules.won(goal), pct, PayRules.won(remaining)),
        TONE_PRIMARY);
  }

  /** 최저임금 충족 여부 배지. 기록이 없거나 평균 시급이 0원이면 null. */
  public static Badge minWage(PayStats st) {
    if (st == null || !st.hasRecord() || st.averageHourlyWage <= 0L) return null;
    if (st.minWageGap < 0L) {
      return new Badge(
          Lang.format("최저임금 미달 · {0}%", st.minWageRatioPercent),
          st.minWageSentence(),
          TONE_WARNING);
    }
    return new Badge(
        Lang.format("최저임금 충족 · {0}%", st.minWageRatioPercent),
        st.minWageSentence(),
        TONE_SUCCESS);
  }

  /** 정산 요약 카드에 순서대로 그릴 배지 목록(목표 → 최저임금). 없으면 빈 목록. */
  public static List<Badge> of(long goal, long net, PayStats st) {
    List<Badge> out = new ArrayList<>();
    Badge g = goal(goal, net);
    if (g != null) out.add(g);
    Badge m = minWage(st);
    if (m != null) out.add(m);
    return out;
  }
}
