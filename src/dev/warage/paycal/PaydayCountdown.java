// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 다음 급여 지급일 D-day 계산 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 급여 지급일(1~31일)까지 남은 날을 계산한다. 급여일이 지났으면 다음 달 같은 날(짧은 달은
 * 말일로 당김)을 본다. 오늘이 지급일이면 {@code 지급일!}, 아니면 {@code D-N}.
 */
public final class PaydayCountdown {
  public final String workplaceId;
  public final String workplaceName;
  public final int payDay;
  public final LocalDate today;
  public final LocalDate target;
  public final int daysUntil;

  private PaydayCountdown(String workplaceId, String workplaceName, int payDay, LocalDate today, LocalDate target) {
    this.workplaceId = workplaceId == null ? "" : workplaceId;
    this.workplaceName = workplaceName == null ? "" : workplaceName;
    this.payDay = payDay;
    this.today = today;
    this.target = target;
    this.daysUntil = (int) ChronoUnit.DAYS.between(today, target);
  }

  /** 지급일(1~31)과 오늘 날짜로 다음 지급일을 계산. payDay가 0 이하면 null. */
  public static PaydayCountdown forPayDay(String id, String name, int payDay, LocalDate today) {
    if (today == null) return null;
    int day = PayCycle.normalizePayDay(payDay);
    if (day <= 0) return null;
    return new PaydayCountdown(id, name, day, today, nextPayday(day, today));
  }

  public static PaydayCountdown forWorkplace(Workplace w, LocalDate today) {
    if (w == null) return null;
    return forPayDay(w.id, w.name, w.payDay, today);
  }

  /**
   * 급여일이 설정된 근무지들 중 오늘 기준 가장 가까운 다음 지급일. 없으면 null.
   * v0.6.3: 보관(아카이브)한 옛 근무지는 건너뛴다 — 그만둔 일터의 급여일이 다음 급여일 D-day로
   * 보이지 않게 한다(보관된 근무지가 더 가깝다는 이유로 활성 근무지를 가릴 수 있었음).
   */
  public static PaydayCountdown nearest(List<Workplace> workplaces, LocalDate today) {
    if (workplaces == null || today == null) return null;
    PaydayCountdown best = null;
    for (Workplace w : workplaces) {
      if (w == null || w.archived) continue;
      PaydayCountdown c = forWorkplace(w, today);
      if (c == null) continue;
      if (best == null || c.daysUntil < best.daysUntil) best = c;
    }
    return best;
  }

  /** 다음(오늘 포함) 지급일. 29~31일은 그 달 말일로 당긴다. */
  public static LocalDate nextPayday(int payDay, LocalDate today) {
    int day = PayCycle.normalizePayDay(payDay);
    if (day <= 0) day = 1;
    LocalDate candidate = today.withDayOfMonth(Math.min(day, today.lengthOfMonth()));
    if (candidate.isBefore(today)) {
      LocalDate nextMonth = today.plusMonths(1);
      candidate = nextMonth.withDayOfMonth(Math.min(day, nextMonth.lengthOfMonth()));
    }
    return candidate;
  }

  public String badgeLabel() {
    return daysUntil == 0 ? "지급일!" : "D-" + daysUntil;
  }

  public String caption() {
    String who = workplaceName.isEmpty() ? "급여" : "'" + workplaceName + "' 급여";
    if (daysUntil == 0) return who + " 지급일입니다 · 오늘 " + target;
    return who + " 지급일까지 " + daysUntil + "일 · " + target;
  }

  public String accessibilityLabel() {
    if (daysUntil == 0) return (workplaceName.isEmpty() ? "급여" : workplaceName + " 급여") + " 지급일입니다";
    return (workplaceName.isEmpty() ? "급여" : workplaceName + " 급여") + " 지급일까지 " + daysUntil + "일";
  }
}
