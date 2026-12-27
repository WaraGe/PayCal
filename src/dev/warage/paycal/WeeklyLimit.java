// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.2 — 주 40시간 / 52시간 누적 근무시간 진행 모델 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 한 주(월~일)의 누적 근무시간과 주 40시간·52시간 한도 진행 상태.
 *
 * <ul>
 *   <li>주 경계는 월요일 00:00 ~ 일요일 24:00. 자정을 넘긴 근무(예: 일요일 22:00~월요일 02:00)는
 *       <b>실제로 일한 날짜별로</b> 나눠 이번 주에 들어가는 시간만 센다.</li>
 *   <li>휴게시간은 근무가 시작된 쪽에서 먼저 뺀다(근무 [시작, 종료) − 휴게 → [시작+휴게, 종료)).
 *       주 전체가 주 안에 있으면 정확히 {@link Shift#workedMinutes()}와 같다.</li>
 *   <li>결근·휴가(연차·반차·무급휴가)와 등록되지 않은 근무지(삭제된 근무지)는 세지 않는다.
 *       보관(archive)한 근무지의 실제 근무 기록은 그대로 센다.</li>
 *   <li>단계: 40시간 이하 OK · 40시간 초과 "연장 주의" · 52시간 4시간 이내(48시간 이상) "52시간 근접" ·
 *       52시간 이상 "52시간 초과"(정확히 52시간이면 "52시간 도달").</li>
 * </ul>
 */
public final class WeeklyLimit {
  /** 주 법정 기준 근로시간(분). */
  public static final int LIMIT_40 = 40 * 60;
  /** 근로기준법 제53조 주 연장근로 한도(40 + 12)(분). */
  public static final int LIMIT_52 = 52 * 60;
  /** 52시간 "근접" 경고를 시작하는 여유(분) — 48시간 이상. */
  public static final int NEAR_MARGIN = 4 * 60;

  public static final int LEVEL_OK = 0;
  public static final int LEVEL_OVER40 = 1;
  public static final int LEVEL_NEAR52 = 2;
  public static final int LEVEL_OVER52 = 3;

  private WeeklyLimit() {}

  /** 한 주의 누적 진행 상태. */
  public static final class WeekProgress {
    /** 이 주의 월요일. */
    public LocalDate weekStart;
    /** 이 주의 일요일(포함). */
    public LocalDate weekEnd;
    /** 이 주에 실제로 일한 시간(분, 휴게 제외). */
    public int minutes;
    /** 이 주에 일한 날짜 수(자정 넘김은 양쪽 날에 걸치면 둘 다). */
    public int workedDays;
    /** 이번 주에 걸친 근무 건수(자정 넘김 포함). */
    public int shiftCount;
    public int level = LEVEL_OK;

    /** "12/21~12/27" */
    public String rangeLabel() {
      if (weekStart == null || weekEnd == null) return "";
      return weekStart.getMonthValue() + "/" + weekStart.getDayOfMonth() + "~"
          + weekEnd.getMonthValue() + "/" + weekEnd.getDayOfMonth();
    }

    /** 40h 초과분(분). */
    public int over40Minutes() {
      return Math.max(0, minutes - LIMIT_40);
    }

    /** 40h까지 남은 시간(분). 이미 넘었으면 0. */
    public int remainingTo40Minutes() {
      return Math.max(0, LIMIT_40 - minutes);
    }

    /** 52h까지 남은 시간(분). 이미 넘었으면 0. */
    public int remainingTo52Minutes() {
      return Math.max(0, LIMIT_52 - minutes);
    }

    /** 52h 초과분(분). */
    public int over52Minutes() {
      return Math.max(0, minutes - LIMIT_52);
    }

    /** 52h 눈금에 대한 막대 채움 비율(0~100). */
    public int percentOf52() {
      if (minutes <= 0) return 0;
      long pct = Math.round(minutes * 100.0 / LIMIT_52);
      return (int) Math.max(0L, Math.min(100L, pct));
    }

    /** 막대 위 40시간 눈금 위치(0~100) — 76.9% → 77. */
    public static int percent40Mark() {
      return (int) Math.round(LIMIT_40 * 100.0 / LIMIT_52);
    }

    /** 막대 옆 짧은 글자 — "36.5h / 52h". */
    public String barLabel() {
      return PayRules.hoursShort(minutes) + " / 52h";
    }

    /** 경고 배지 글자 — 40시간 이하는 빈 문자열. */
    public String badge() {
      switch (level) {
        case LEVEL_OVER52:
          return minutes > LIMIT_52 ? "52시간 초과" : "52시간 도달";
        case LEVEL_NEAR52:
          return "52시간 근접";
        case LEVEL_OVER40:
          return "연장 주의 (40시간 초과)";
        default:
          return "";
      }
    }

    /** 한 줄 요약 — "이번 주 36.5h · 40시간까지 3.5h 남음". */
    public String headline() {
      StringBuilder sb = new StringBuilder();
      sb.append("이번 주 ").append(PayRules.hoursShort(minutes));
      if (minutes <= 0) {
        sb.append(" · 아직 기록 없음");
        return sb.toString();
      }
      if (level == LEVEL_OK) {
        sb.append(" · 40시간까지 ").append(PayRules.hoursShort(remainingTo40Minutes())).append(" 남음");
      } else if (level == LEVEL_OVER40) {
        sb.append(" · 40시간 초과 ").append(PayRules.hoursShort(over40Minutes()))
            .append(" · 52시간까지 ").append(PayRules.hoursShort(remainingTo52Minutes())).append(" 남음");
      } else if (level == LEVEL_NEAR52) {
        sb.append(" · 52시간까지 ").append(PayRules.hoursShort(remainingTo52Minutes())).append(" 남음");
      } else if (minutes > LIMIT_52) {
        sb.append(" · 52시간 초과 ").append(PayRules.hoursShort(over52Minutes())).append(" (주 연장 한도 12시간)");
      } else {
        // v0.3.3: 정확히 52시간일 때 "도달  (주 …"처럼 공백이 두 번 들어가던 것을 고쳤다.
        sb.append(" · 52시간 도달 (주 연장 한도 12시간)");
      }
      return sb.toString();
    }

    /** 화면 읽기용 전체 설명. */
    public String accessibilityLabel() {
      StringBuilder sb = new StringBuilder();
      sb.append("이번 주 ").append(rangeLabel()).append(" 누적 근무 ").append(PayRules.hoursLabel(minutes))
          .append(". ").append(headline());
      if (!badge().isEmpty()) sb.append(". ").append(badge());
      return sb.toString();
    }

    public boolean warning() {
      return level >= LEVEL_NEAR52;
    }
  }

  /**
   * anyDateInWeek가 속한 월~일 주의 누적 근무시간을 계산한다.
   *
   * @param workplaces 근무지 목록(등록되지 않은 근무지의 근무를 거르는 데 쓴다 — null이면 모두 인정)
   * @param filterWorkplaceId null/빈 문자열이면 전체, 지정하면 그 근무지만
   */
  public static WeekProgress of(List<Shift> shifts, List<Workplace> workplaces, LocalDate anyDateInWeek,
      String filterWorkplaceId) {
    WeekProgress p = new WeekProgress();
    LocalDate base = anyDateInWeek == null ? LocalDate.now() : anyDateInWeek;
    p.weekStart = PayCycle.weekStart(base);
    p.weekEnd = p.weekStart.plusDays(6);
    if (shifts == null) return p;
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    long weekStartAbs = p.weekStart.toEpochDay() * 1440L;
    long weekEndAbs = p.weekStart.plusDays(7).toEpochDay() * 1440L;
    Set<LocalDate> days = new HashSet<>();
    for (Shift s : shifts) {
      if (s == null) continue;
      if (filter != null && !filter.equals(s.workplaceId)) continue;
      if (workplaces != null && findWorkplace(workplaces, s.workplaceId) == null) continue;
      if (s.absent || s.isLeave()) continue;
      LocalDate d = s.day();
      if (d == null) continue;
      int span = s.spanMinutes();
      if (span <= 0) continue;
      int br = Math.max(0, Math.min(s.breakMinutes, span));
      long absStart = d.toEpochDay() * 1440L + s.startMin;
      long wa = absStart + br;           // 휴게는 근무가 시작된 쪽에서 먼저 뺀다
      long wb = absStart + span;
      long a = Math.max(wa, weekStartAbs);
      long b = Math.min(wb, weekEndAbs);
      if (b <= a) continue;
      int inWeek = (int) Math.min(Integer.MAX_VALUE, b - a);
      p.minutes += inWeek;
      p.shiftCount++;
      // 이 주 안에서 실제로 일한 날짜 수(자정 넘김은 걸친 날 모두)
      // v0.3.3: 1970년 이전 날짜(epochDay 음수)는 / 연산이 0 쪽으로 버려 날짜가 한 칸 밀렸다 — floorDiv로 내림.
      long day = Math.floorDiv(Math.max(a, weekStartAbs), 1440L);
      long lastDay = Math.floorDiv(b - 1, 1440L);
      for (long ed = day; ed <= lastDay; ed++) {
        LocalDate ld = LocalDate.ofEpochDay(ed);
        if (!ld.isBefore(p.weekStart) && !ld.isAfter(p.weekEnd)) days.add(ld);
      }
    }
    p.workedDays = days.size();
    p.level = levelOf(p.minutes);
    return p;
  }

  /** 누적 분(분)의 단계. */
  public static int levelOf(int minutes) {
    if (minutes >= LIMIT_52) return LEVEL_OVER52;
    if (minutes >= LIMIT_52 - NEAR_MARGIN) return LEVEL_NEAR52;
    if (minutes > LIMIT_40) return LEVEL_OVER40;
    return LEVEL_OK;
  }

  private static Workplace findWorkplace(List<Workplace> workplaces, String id) {
    if (workplaces == null || id == null) return null;
    for (Workplace w : workplaces) {
      if (w != null && id.equals(w.id)) return w;
    }
    return null;
  }
}
