// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.5 — 주별 주휴수당 내역 브레이크다운·누수(기회/미지급) 점검 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 한 정산 기간의 <b>주차별 주휴수당 내역</b>을 근무지별 근로 조건과 함께 풀어 준다.
 *
 * <p>{@link PayCalculator}는 금액과 O/X만 계산한다. 이 클래스는 어느 주가 왜 받았거나 못 받았는지,
 * 15시간까지 몇 분이 부족한지, 지금 더 일하면 얼마를 받을 수 있는지(기회), 결근·설정 때문에
 * 놓친 주휴가 얼마인지(누수)를 사람이 읽는 문장으로 정리한다.
 *
 * <ul>
 *   <li>{@link #STATUS_ELIGIBLE} — 주 15시간 이상·개근으로 주휴수당을 받은 주(근무지 행)</li>
 *   <li>{@link #STATUS_SHORT} — 근무는 있으나 15시간에 못 미친 주(개근·주휴 적용)</li>
 *   <li>{@link #STATUS_ABSENT} — 결근 기록으로 주휴가 빠진 주</li>
 *   <li>{@link #STATUS_DISABLED} — 근무지 설정에서 주휴수당을 꺼 둔 주</li>
 *   <li>{@link #STATUS_NO_WAGE} — 시급이 0원이라 주휴수당이 0원인 주</li>
 *   <li>{@link #STATUS_EMPTY} — 그 주에 근무 기록이 없음</li>
 * </ul>
 *
 * <p>주 단위 기회({@code opportunity})는 한 주에 여러 근무지가 15시간에 못 미쳐도 <b>가장 가까운
 * 근무지 하나</b>의 금액만 센다(같은 주에 두 근무지의 주휴를 동시에 받을 수는 없으므로 합산하지 않는다).
 * 놓친 주휴({@code forfeited})는 결근한 근무지가 15시간 이상을 채웠다면 받았을 금액, 그리고 주휴 제외
 * 설정인 근무지가 15시간 이상을 채웠다면 받았을 금액이다.
 */
public final class WeeklyAudit {
  public static final int STATUS_EMPTY = 0;
  public static final int STATUS_ELIGIBLE = 1;
  public static final int STATUS_SHORT = 2;
  public static final int STATUS_ABSENT = 3;
  public static final int STATUS_DISABLED = 4;
  public static final int STATUS_NO_WAGE = 5;
  /** v0.2.3: 월급제(정규직) — 월 기본급에 주휴가 포함되어 주휴수당을 따로 계산하지 않는다. */
  public static final int STATUS_SALARY = 6;

  private WeeklyAudit() {}

  /** v0.2.3: 월급제 근무지의 주차 사유. */
  public static final String STATUS_SALARY_REASON = "월급제 · 기본급에 주휴 포함";

  /** 한 주 안의 근무지별 판정 한 줄. */
  public static final class Row {
    public String workplaceId = "";
    public String name = "";
    public int minutes;
    public boolean hasShift;
    public boolean metMinimum;
    public boolean fullAttendance;
    public boolean weeklyAllowanceEnabled = true;
    public long hourlyWage;
    public long allowance;
    public int status = STATUS_EMPTY;
    /** 15시간까지 부족한 분(STATUS_SHORT일 때만 0보다 큼). */
    public int shortMinutes;
    /** 지금 더 일하면 받을 수 있는 주휴수당(15시간을 정확히 채웠을 때 금액). */
    public long opportunity;
    /** 결근·주휴 제외 설정 때문에 받지 못한 주휴수당. */
    public long forfeited;
    /** 짧은 사유("15시간까지 6분 부족", "결근 1일로 주휴 제외" 등). */
    public String reason = "";
    /** 행동 안내("'가게'에서 6분 더 일하면 주휴수당 30,960원" 등). 없으면 빈 문자열. */
    public String hint = "";
  }

  /** 주차 하나의 판정·기회·누수. */
  public static final class Week {
    public int index;
    public LocalDate start;
    public LocalDate end;
    public int minutes;
    public long allowance;
    public boolean anyShift;
    /** 주차 대표 상태: 주휴를 받았으면 ELIGIBLE, 아니면 기회 → 결근 → 제외 → 시급 0 → 근무 없음 순. */
    public int status = STATUS_EMPTY;
    /** 그 주에서 더 일하면 받을 수 있는 최대 주휴수당(근무지 하나 기준). */
    public long opportunity;
    /** 그 주에서 결근·제외 설정으로 놓친 주휴수당 합계. */
    public long forfeited;
    /** 대표 사유가 된 근무지 행(없으면 null). */
    public Row primary;
    public final List<Row> rows = new ArrayList<>();

    /** "12/21~12/27" */
    public String label() {
      if (start == null || end == null) return "";
      return start.getMonthValue() + "/" + start.getDayOfMonth() + "~" + end.getMonthValue() + "/" + end.getDayOfMonth();
    }

    /** 대표 사유 한 줄. 주휴를 받은 주는 빈 문자열. 근무 없는 주는 "근무 없음". */
    public String reason() {
      switch (status) {
        case STATUS_ELIGIBLE:
          return "";
        case STATUS_SHORT:
          return primary == null ? "" : primary.reason;
        case STATUS_ABSENT:
          return primary == null ? "결근으로 주휴 제외" : primary.reason;
        case STATUS_DISABLED:
          return "주휴 제외 설정";
        case STATUS_NO_WAGE:
          return "시급 미설정";
        case STATUS_SALARY:
          return STATUS_SALARY_REASON;
        default:
          return "근무 없음";
      }
    }

    /** 대표 사유에 이어지는 행동 안내. 받을 주휴만 있고 누수가 없으면 빈 문자열. */
    public String hint() {
      if (primary != null && primary.hint != null && !primary.hint.isEmpty()) return primary.hint;
      // 주휴를 받은 주라도 다른 근무지에 기회·누수가 있으면 그 안내를 보여 준다.
      // v0.0.6: 비교가 "opportunity만 큰지 또는 forfeited만 큰지"로 따로 보던 탓에 30,000원 기회보다
      // 100원 누수를 더 큰 것으로 골랐다 → 두 금액의 합(기회+누수)으로 비교하고, 같으면 부족 시간이
      // 적은 쪽을 고른다.
      Row best = null;
      for (Row r : rows) {
        if (r.hint == null || r.hint.isEmpty()) continue;
        if (best == null) {
          best = r;
          continue;
        }
        long total = r.opportunity + r.forfeited;
        long bestTotal = best.opportunity + best.forfeited;
        if (total > bestTotal || (total == bestTotal && r.shortMinutes < best.shortMinutes)) best = r;
      }
      return best == null ? "" : best.hint;
    }

    /** 이 주에 설명할 누수(기회·미지급)가 있는지. */
    public boolean hasLeak() {
      return opportunity > 0 || forfeited > 0;
    }

    /** 정산 내역 텍스트·CSV용 한 줄 요약. */
    public String summaryLine() {
      StringBuilder sb = new StringBuilder();
      sb.append(index).append("주차 ").append(label()).append(" · ");
      if (!anyShift) {
        sb.append("근무 없음");
        return sb.toString();
      }
      sb.append(PayRules.hoursLabel(minutes));
      if (status == STATUS_ELIGIBLE) {
        sb.append(" · 주휴 ").append(PayRules.won(allowance)).append("원");
      } else {
        sb.append(" · ").append(reason());
      }
      if (opportunity > 0 && status != STATUS_ELIGIBLE) {
        sb.append(" · 주휴 기회 ").append(PayRules.won(opportunity)).append("원");
      } else if (opportunity > 0) {
        sb.append(" · 다른 근무지 더 일하면 +").append(PayRules.won(opportunity)).append("원");
      }
      if (forfeited > 0) sb.append(" · 놓친 주휴 ").append(PayRules.won(forfeited)).append("원");
      return sb.toString();
    }
  }

  /** 정산 기간 전체의 주별 주휴 점검 요약. */
  public static final class Summary {
    public final List<Week> weeks = new ArrayList<>();
    public int eligibleWeeks;
    public int opportunityWeeks;
    public int absentWeeks;
    public int disabledWeeks;
    public int emptyWeeks;
    public long earned;
    public long opportunity;
    public long forfeited;

    /** 지금 더 일할 기회 또는 결근·설정으로 놓친 주휴가 있는지. */
    public boolean hasLeak() {
      return opportunity > 0 || forfeited > 0;
    }

    /** 한 줄 요약: "주휴 1주 · 41,280원 · 누수 없음" / "… · 15시간 부족 1주(더 일하면 최대 +30,960원) · 놓친 주휴 33,024원". */
    public String headline() {
      if (weeks.isEmpty()) return "주휴 판정 대상 주가 없습니다";
      StringBuilder sb = new StringBuilder();
      if (earned > 0) {
        sb.append("주휴 ").append(eligibleWeeks).append("주 · ").append(PayRules.won(earned)).append("원");
      } else {
        sb.append("주휴 0원");
      }
      if (opportunityWeeks > 0) {
        sb.append(" · 15시간 부족 ").append(opportunityWeeks).append("주(더 일하면 최대 +")
            .append(PayRules.won(opportunity)).append("원)");
      }
      if (forfeited > 0) {
        sb.append(" · 놓친 주휴 ").append(PayRules.won(forfeited)).append("원");
      }
      if (!hasLeak() && earned > 0) sb.append(" · 누수 없음");
      return sb.toString();
    }

    /**
     * v0.0.6: 기간 전체의 주휴수당 합계와 놓친 주휴·더 일하면 받을 주휴를 한 줄 배지로.
     * 예: "받은 주휴 82,560원 · 놓친 주휴 33,024원 · 더 일하면 최대 +30,960원".
     * 판정할 주가 없으면 빈 문자열.
     */
    public String totalsLine() {
      if (weeks.isEmpty()) return "";
      StringBuilder sb = new StringBuilder();
      sb.append("받은 주휴 합계 ").append(PayRules.won(earned)).append("원");
      if (forfeited > 0) sb.append(" · 놓친 주휴 ").append(PayRules.won(forfeited)).append("원");
      if (opportunity > 0) sb.append(" · 더 일하면 최대 +").append(PayRules.won(opportunity)).append("원");
      if (forfeited <= 0 && opportunity <= 0) sb.append(" · 누수 없음");
      return sb.toString();
    }

    /** 요약 + 주별 누수 줄(불릿). 화면 안내 상자(body)와 텍스트 공유에 쓴다. */
    public String detail() {
      StringBuilder sb = new StringBuilder(headline());
      if (weeks.isEmpty()) return sb.toString();
      boolean anyLine = false;
      for (Week w : weeks) {
        if (w.status == STATUS_EMPTY) continue;
        for (Row row : w.rows) {
          if (row.status == STATUS_SHORT && row.opportunity > 0 && !row.hint.isEmpty()) {
            sb.append("\n• ").append(w.label()).append(" · ").append(row.hint);
            anyLine = true;
          } else if ((row.status == STATUS_ABSENT || row.status == STATUS_DISABLED)
              && row.forfeited > 0 && !row.hint.isEmpty()) {
            sb.append("\n• ").append(w.label()).append(" · ").append(row.hint);
            anyLine = true;
          }
        }
      }
      if (!anyLine && !hasLeak() && earned > 0) {
        sb.append("\n모든 주가 15시간 이상·개근이거나 받을 주휴가 없는 주입니다.");
      }
      return sb.toString();
    }
  }

  /** 정산 결과와 근무지 목록에서 주별 주휴 브레이크다운을 만든다. */
  public static Summary of(PayCalculator.Result r, List<Workplace> workplaces) {
    Summary out = new Summary();
    if (r == null) return out;
    for (PayCalculator.WeekSummary ws : r.weeks) {
      Week w = new Week();
      w.index = ws.index;
      w.start = ws.start;
      w.end = ws.end;
      w.minutes = ws.minutes;
      w.allowance = ws.allowance;
      w.anyShift = ws.anyShift;

      boolean anyEligible = false;
      Row bestShort = null;
      Row bestAbsent = null;
      Row bestDisabled = null;
      Row bestNoWage = null;
      Row bestSalary = null;
      for (PayCalculator.WeekWorkplace ww : ws.rows) {
        Workplace wp = find(workplaces, ww.workplaceId);
        Row row = new Row();
        row.workplaceId = ww.workplaceId == null ? "" : ww.workplaceId;
        row.name = ww.name == null ? "" : ww.name;
        row.minutes = ww.minutes;
        row.hasShift = ww.hasShift;
        row.metMinimum = ww.metMinimum;
        row.fullAttendance = ww.fullAttendance;
        row.weeklyAllowanceEnabled = wp == null || wp.weeklyAllowance;
        row.hourlyWage = wp == null ? 0L : Math.max(0L, wp.hourlyWage);
        row.allowance = ww.allowance;

        // v0.2.3: 월급제 근무지는 월 기본급에 주휴가 포함되어 별도 주휴수당·누수 점검 대상이 아니다.
        // v0.2.4: payType이 명시된 시급제(baseSalary가 남아 있어도)는 시급제로 본다(Workplace.isSalaried).
        if (wp != null && wp.isSalaried()) {
          row.weeklyAllowanceEnabled = false;
          row.status = STATUS_SALARY;
          row.reason = STATUS_SALARY_REASON;
          if (ww.hasShift && bestSalary == null) bestSalary = row;
          w.rows.add(row);
          continue;
        }

        if (ww.eligible && ww.allowance > 0) {
          row.status = STATUS_ELIGIBLE;
          row.reason = "15시간 이상 · 개근";
          anyEligible = true;
        } else if (ww.eligible) {
          row.status = STATUS_NO_WAGE;
          row.reason = "시급이 0원이라 주휴수당 0원";
          row.hint = "'" + row.name + "' 시급을 입력하면 주휴수당을 계산합니다";
          if (bestNoWage == null) bestNoWage = row;
        } else if (!ww.hasShift) {
          row.status = STATUS_EMPTY;
        } else if (ww.absentCount > 0) {
          row.status = STATUS_ABSENT;
          // v0.0.6: 결근 건수가 아니라 결근한 날짜 수로 센다(같은 날 스플릿 두 건을 모두 결근 처리해도 1일).
          int absentDays = ww.absentDays > 0 ? ww.absentDays : ww.absentCount;
          if (!row.weeklyAllowanceEnabled) {
            row.reason = "결근 " + absentDays + "일 · 주휴 제외 설정";
          } else if (ww.metMinimum) {
            row.forfeited = PayCalculator.weeklyAllowanceFor(ww.minutes, row.hourlyWage);
            row.reason = "결근 " + absentDays + "일로 주휴 제외";
            if (row.forfeited > 0) {
              row.hint = "'" + row.name + "'은 결근 " + absentDays + "일 때문에 주휴수당 "
                  + PayRules.won(row.forfeited) + "원을 못 받았습니다";
            }
          } else {
            row.reason = "결근 " + absentDays + "일 · 15시간까지 "
                + PayRules.hoursLabel(PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES - ww.minutes) + " 부족";
          }
          if (bestAbsent == null || row.forfeited > bestAbsent.forfeited) bestAbsent = row;
        } else if (!row.weeklyAllowanceEnabled) {
          row.status = STATUS_DISABLED;
          if (ww.metMinimum) {
            row.forfeited = PayCalculator.weeklyAllowanceFor(ww.minutes, row.hourlyWage);
            if (row.forfeited > 0) {
              row.hint = "'" + row.name + "'이 15시간 이상 일했지만 주휴수당이 꺼져 있어 "
                  + PayRules.won(row.forfeited) + "원을 못 받았습니다";
            }
          }
          row.reason = "주휴 제외 설정";
          if (bestDisabled == null || row.forfeited > bestDisabled.forfeited) bestDisabled = row;
        } else {
          row.status = STATUS_SHORT;
          row.shortMinutes = PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES - ww.minutes;
          row.opportunity = PayCalculator.weeklyAllowanceFor(PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES, row.hourlyWage);
          row.reason = "15시간까지 " + PayRules.hoursLabel(row.shortMinutes) + " 부족";
          if (row.opportunity > 0) {
            row.hint = "'" + row.name + "'에서 " + PayRules.hoursLabel(row.shortMinutes)
                + " 더 일하면 주휴수당 " + PayRules.won(row.opportunity) + "원";
          } else {
            row.hint = "시급을 입력하면 주휴수당을 계산할 수 있습니다";
          }
          if (bestShort == null || row.shortMinutes < bestShort.shortMinutes) bestShort = row;
        }
        w.rows.add(row);
        w.forfeited += row.forfeited;
        if (row.opportunity > w.opportunity) w.opportunity = row.opportunity;
      }

      if (anyEligible) {
        w.status = STATUS_ELIGIBLE;
      } else if (bestShort != null) {
        w.status = STATUS_SHORT;
        w.primary = bestShort;
      } else if (bestAbsent != null) {
        w.status = STATUS_ABSENT;
        w.primary = bestAbsent;
      } else if (bestDisabled != null) {
        w.status = STATUS_DISABLED;
        w.primary = bestDisabled;
      } else if (bestNoWage != null) {
        w.status = STATUS_NO_WAGE;
        w.primary = bestNoWage;
      } else if (bestSalary != null) {
        w.status = STATUS_SALARY;
        w.primary = bestSalary;
      } else {
        w.status = STATUS_EMPTY;
      }
      if (anyEligible) {
        // 받은 주라도 다른 근무지의 가장 가까운 기회/누수를 대표 안내로 고른다.
        Row best = null;
        for (Row row : w.rows) {
          if (row.status == STATUS_ELIGIBLE || row.status == STATUS_EMPTY) continue;
          if (best == null
              || (row.opportunity + row.forfeited) > (best.opportunity + best.forfeited)
              || ((row.opportunity + row.forfeited) == (best.opportunity + best.forfeited)
                  && row.shortMinutes < best.shortMinutes)) {
            if (row.hint != null && !row.hint.isEmpty()) best = row;
          }
        }
        w.primary = best;
      }

      out.weeks.add(w);
      out.earned += w.allowance;
      out.opportunity += w.opportunity;
      out.forfeited += w.forfeited;
      if (anyEligible) out.eligibleWeeks++;
      if (w.opportunity > 0) out.opportunityWeeks++;
      if (w.status == STATUS_EMPTY) out.emptyWeeks++;
      if (w.status == STATUS_ABSENT || hasRow(w, STATUS_ABSENT)) out.absentWeeks++;
      if (hasRow(w, STATUS_DISABLED)) out.disabledWeeks++;
    }
    return out;
  }

  private static boolean hasRow(Week w, int status) {
    for (Row r : w.rows) if (r.status == status) return true;
    return false;
  }

  private static Workplace find(List<Workplace> workplaces, String id) {
    if (workplaces == null || id == null) return null;
    for (Workplace w : workplaces) {
      if (w != null && id.equals(w.id)) return w;
    }
    return null;
  }
}
