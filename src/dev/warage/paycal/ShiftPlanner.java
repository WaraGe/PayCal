// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 지난주 복사·요일 반복 근무 채우기 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * 반복되는 알바 근무를 빠르게 채운다.
 * <ul>
 *   <li>{@link #copySameWeekdayLastWeek} — 고른 날짜의 7일 전(지난주 같은 요일) 근무를 복사.</li>
 *   <li>{@link #copyDay} — v0.0.5: 한 날의 근무 전부를 다른 날(내일·모레·다음 주 같은 요일 등)로 복사.</li>
 *   <li>{@link #fillTemplate} — 템플릿 하나를 고른 요일들(월~일)에 지정한 주 수만큼 채움.</li>
 * </ul>
 * 같은 날짜·근무지·시작·종료·결근 여부가 이미 있으면 중복 등록하지 않는다.
 */
public final class ShiftPlanner {
  private ShiftPlanner() {}

  /** 날짜의 7일 전 근무들을 그 날짜로 복사한다. 새로 추가한 건수를 돌려준다. */
  public static int copySameWeekdayLastWeek(PayData data, LocalDate date) {
    if (data == null || date == null) return 0;
    return copyDay(data, date.minusDays(7), date);
  }

  /**
   * v0.0.5: {@code source} 날짜의 근무 전부를 {@code target} 날짜로 복사한다(달력 날짜 길게 누르기).
   * 근무지·시작·종료·휴게·결근·메모를 그대로 옮기고 새 id를 준다. 같은 대상 날짜에 같은 근무가
   * 이미 있거나 근무지가 없어진 기록은 건너뛴다. 같은 날짜끼리의 복사는 하지 않는다.
   *
   * @return 새로 추가한 건수
   */
  public static int copyDay(PayData data, LocalDate source, LocalDate target) {
    if (data == null || source == null || target == null || source.equals(target)) return 0;
    String src = source.toString();
    String tgt = target.toString();
    java.util.List<Shift> sources = new java.util.ArrayList<>();
    for (Shift s : data.shifts) {
      if (s != null && src.equals(s.date)) sources.add(s);
    }
    int added = 0;
    for (Shift s : sources) {
      if (data.workplace(s.workplaceId) == null) continue;
      if (hasShift(data, tgt, s.workplaceId, s.startMin, s.endMin, s.absent)) continue;
      Shift copy = s.copy();
      copy.id = PayData.newId("s", data.shiftIds());
      copy.date = tgt;
      data.shifts.add(copy);
      added++;
    }
    return added;
  }

  /**
   * 템플릿을 기준 날짜가 속한 주의 월요일부터 {@code weeks}주 동안, 선택한 요일에 채운다.
   *
   * @param weekdayMonToSun 길이 7, 0=월 … 6=일. null이면 추가하지 않는다.
   * @param fallbackWorkplaceId 템플릿에 근무지가 없을 때 쓸 근무지(없으면 첫 근무지).
   * @return 새로 추가한 건수
   */
  public static int fillTemplate(PayData data, ShiftTemplate template, LocalDate anyDateInWeek,
      boolean[] weekdayMonToSun, int weeks, String fallbackWorkplaceId) {
    if (data == null || template == null || anyDateInWeek == null || weekdayMonToSun == null
        || weekdayMonToSun.length < 7 || data.workplaces.isEmpty()) return 0;
    boolean anyDay = false;
    for (int i = 0; i < 7; i++) if (weekdayMonToSun[i]) anyDay = true;
    if (!anyDay) return 0;

    String wid = template.workplaceId == null ? "" : template.workplaceId;
    if (wid.isEmpty() || data.workplace(wid) == null) {
      wid = fallbackWorkplaceId == null ? "" : fallbackWorkplaceId;
      if (wid.isEmpty() || data.workplace(wid) == null) wid = data.workplaces.get(0).id;
    }
    Workplace w = data.workplace(wid);
    if (w == null) return 0;
    int count = Math.max(1, Math.min(12, weeks));
    LocalDate monday = PayCycle.weekStart(anyDateInWeek);
    int added = 0;
    for (int wk = 0; wk < count; wk++) {
      for (int d = 0; d < 7; d++) {
        if (!weekdayMonToSun[d]) continue;
        LocalDate date = monday.plusWeeks(wk).plusDays(d);
        if (hasShift(data, date.toString(), wid, template.startMin, template.endMin, false)) continue;
        Shift s = template.toShift(PayData.newId("s", data.shiftIds()), date.toString(), wid, w.breakMinutes);
        data.shifts.add(s);
        added++;
      }
    }
    return added;
  }

  /** 같은 날짜·근무지·시각·결근 여부의 근무가 이미 있는지. */
  public static boolean hasShift(PayData data, String date, String workplaceId, int startMin, int endMin, boolean absent) {
    if (data == null || date == null) return false;
    for (Shift s : data.shifts) {
      if (s == null) continue;
      if (date.equals(s.date) && workplaceId != null && workplaceId.equals(s.workplaceId)
          && s.startMin == startMin && s.endMin == endMin && s.absent == absent) return true;
    }
    return false;
  }
}
