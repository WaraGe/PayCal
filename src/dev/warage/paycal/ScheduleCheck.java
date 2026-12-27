// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.2 — 근무 겹침·짧은 휴식 점검 (자체 벤치마크 발굴 기능, 순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 한 정산 기간의 근무들이 서로 <b>겹치는지</b>, 다음 근무까지 <b>휴식이 너무 짧은지</b> 점검한다.
 *
 * <ul>
 *   <li>자정을 넘긴 근무(22:00~02:00)는 절대 분(minute) 좌표로 펼쳐 실제 시각대로 겹침을 본다.
 *       예: 월 22:00~화 02:00 근무와 화 01:00~06:00 근무는 1시간(60분) 겹침.</li>
 *   <li>겹침: 앞 근무가 끝나기 전에 다음 근무가 시작되면 {@link #KIND_OVERLAP}.</li>
 *   <li>짧은 휴식: 겹치지 않지만 다음 근무까지 휴식이 {@link #MIN_REST_MINUTES}(11시간)보다 짧으면
 *       {@link #KIND_SHORT_REST}. (근로기준법 제59조·고용노동부 11시간 연속 휴식 권고 기준)</li>
 *   <li>결근·휴가 기록, 등록되지 않은 근무지는 제외한다. 보관(archive)한 근무지의 근무는 포함한다.</li>
 * </ul>
 */
public final class ScheduleCheck {
  public static final int KIND_OVERLAP = 1;
  public static final int KIND_SHORT_REST = 2;
  /** 짧은 휴식 기준(분) — 11시간. */
  public static final int MIN_REST_MINUTES = 11 * 60;
  /** 한 보고서에 담는 최대 문제 수(비정상 데이터에서 메모리·화면 폭주 방지). */
  public static final int MAX_ISSUES = 50;

  private ScheduleCheck() {}

  /** 점검에서 찾은 문제 한 건. */
  public static final class Issue {
    public int kind;
    /** 앞 근무의 날짜(ISO). */
    public String firstDate = "";
    /** 다음 근무의 날짜(ISO). */
    public String secondDate = "";
    /** 앞 근무 시작 시각(분, 자정 기준). */
    public int firstStartMin;
    /** 다음 근무 시작 시각(분, 자정 기준). */
    public int secondStartMin;
    public String firstLabel = "";
    public String secondLabel = "";
    /** 겹친 분(겹침일 때만 > 0). */
    public int overlapMinutes;
    /** 두 근무 사이 휴식(분, 짧은 휴식일 때만 >= 0). */
    public int restMinutes;

    /** 예: "12/7(월) 09:00~15:00 카페 ↔ 12/7(월) 14:00~20:00 편의점 · 1시간 겹침". */
    public String summary() {
      StringBuilder sb = new StringBuilder();
      sb.append(shortDate(firstDate)).append(' ').append(firstLabel)
          .append(" ↔ ").append(shortDate(secondDate)).append(' ').append(secondLabel).append(" · ");
      if (kind == KIND_OVERLAP) {
        sb.append(PayRules.hoursLabel(overlapMinutes)).append(" 겹침");
      } else {
        sb.append("휴식 ").append(PayRules.hoursLabel(restMinutes)).append(" (11시간 미만)");
      }
      return sb.toString();
    }

    public String accessibilityLabel() {
      return (kind == KIND_OVERLAP ? "근무 겹침: " : "짧은 휴식: ") + summary();
    }
  }

  /** 점검 결과. */
  public static final class Report {
    public final List<Issue> issues = new ArrayList<>();
    public int overlapCount;
    public int shortRestCount;
    /** 점검한 실제 근무 건수. */
    public int checkedShifts;

    public boolean clean() {
      return issues.isEmpty();
    }

    /** "겹치는 근무 없음 · 짧은 휴식 없음" / "겹치는 근무 1건 · 짧은 휴식 2건". */
    public String headline() {
      if (issues.isEmpty()) return "겹치는 근무 없음 · 짧은 휴식 없음";
      StringBuilder sb = new StringBuilder();
      if (overlapCount > 0) sb.append("겹치는 근무 ").append(overlapCount).append("건");
      if (shortRestCount > 0) {
        if (sb.length() > 0) sb.append(" · ");
        sb.append("짧은 휴식 ").append(shortRestCount).append("건");
      }
      return sb.toString();
    }

    /** 문제를 줄 단위로 이은 글(최대 MAX_ISSUES). 없으면 빈 문자열. */
    public String detail() {
      StringBuilder sb = new StringBuilder();
      for (Issue i : issues) {
        if (sb.length() > 0) sb.append('\n');
        sb.append("• ").append(i.summary());
      }
      return sb.toString();
    }
  }

  private static final class Span {
    long startAbs;
    long endAbs;
    Shift shift;
    String label;
  }

  /**
   * [from, toExclusive) 기간에 <b>시작하는</b> 근무를 점검한다. 기간 밖으로 이어지는 다음 근무와의
   * 겹침·휴식도 보려면 toExclusive 뒤 {@link #REST_LOOKAHEAD_DAYS}일까지의 근무도 함께 본다.
   */
  public static Report of(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    Report r = new Report();
    if (data == null || from == null || toExclusive == null || !toExclusive.isAfter(from)) return r;
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    LocalDate lookTo = toExclusive.plusDays(2);
    List<Span> spans = new ArrayList<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      if (filter != null && !filter.equals(s.workplaceId)) continue;
      if (data.workplace(s.workplaceId) == null) continue;
      if (s.absent || s.isLeave()) continue;
      LocalDate d = s.day();
      if (d == null) continue;
      if (d.isBefore(from) || !d.isBefore(lookTo)) continue;
      int span = s.spanMinutes();
      if (span <= 0) continue;
      int br = Math.max(0, Math.min(s.breakMinutes, span));
      if (span - br <= 0) continue;
      Span sp = new Span();
      sp.shift = s;
      sp.startAbs = d.toEpochDay() * 1440L + s.startMin + br;
      sp.endAbs = d.toEpochDay() * 1440L + s.startMin + span;
      Workplace w = data.workplace(s.workplaceId);
      sp.label = PayRules.clockLabel(s.startMin) + "~" + PayRules.clockLabel(s.endMin) + (w == null ? "" : " " + w.name);
      spans.add(sp);
    }
    Collections.sort(spans, new Comparator<Span>() {
      @Override public int compare(Span a, Span b) {
        int c = Long.compare(a.startAbs, b.startAbs);
        if (c != 0) return c;
        return Long.compare(a.endAbs, b.endAbs);
      }
    });
    for (Span sp : spans) {
      LocalDate sd = sp.shift.day();
      if (sd != null && sd.isBefore(toExclusive)) r.checkedShifts++;
    }
    // 겹침·짧은 휴식 판정: 정렬 순서에서 바로 앞선(가장 늦게 끝나는) 근무와 비교하고, 겹치는 동안에는
    // 계속 이어서 비교한다. 이전 근무가 아주 짧고 앞의 것이 길면 앞의 긴 근무와도 겹칠 수 있으므로
    // 지금까지의 "가장 늦게 끝난 근무"를 기준으로 본다.
    Span maxEnd = null;
    for (Span cur : spans) {
      if (r.issues.size() >= MAX_ISSUES) break;
      // v0.3.3: 이 정산 기간에 시작하는 근무가 원인인 겹침·짧은 휴식만 보고한다.
      // 예전에는 기간 뒤 lookahead(2일) 안의 두 근무끼리 겹쳐도 기간 보고서에 들어왔고,
      // 기간 마지막 날 근무 → 다음 날 첫 근무의 짧은 휴식은 양쪽이 기간 안일 때만 봐서 빠졌다.
      boolean prevInPeriod = maxEnd != null && maxEnd.shift.day() != null
          && !maxEnd.shift.day().isBefore(from) && maxEnd.shift.day().isBefore(toExclusive);
      if (maxEnd != null && maxEnd.endAbs > cur.startAbs) {
        if (prevInPeriod) {
          Issue i = new Issue();
          i.kind = KIND_OVERLAP;
          i.firstDate = maxEnd.shift.date;
          i.secondDate = cur.shift.date;
          i.firstStartMin = maxEnd.shift.startMin;
          i.secondStartMin = cur.shift.startMin;
          i.firstLabel = maxEnd.label;
          i.secondLabel = cur.label;
          i.overlapMinutes = (int) Math.min(Integer.MAX_VALUE, maxEnd.endAbs - cur.startAbs);
          r.issues.add(i);
          r.overlapCount++;
        }
      } else if (maxEnd != null) {
        long rest = cur.startAbs - maxEnd.endAbs;
        if (prevInPeriod && rest < MIN_REST_MINUTES) {
          Issue i = new Issue();
          i.kind = KIND_SHORT_REST;
          i.firstDate = maxEnd.shift.date;
          i.secondDate = cur.shift.date;
          i.firstStartMin = maxEnd.shift.startMin;
          i.secondStartMin = cur.shift.startMin;
          i.firstLabel = maxEnd.label;
          i.secondLabel = cur.label;
          i.restMinutes = (int) Math.max(0L, rest);
          r.issues.add(i);
          r.shortRestCount++;
        }
      }
      if (maxEnd == null || cur.endAbs > maxEnd.endAbs) maxEnd = cur;
    }
    return r;
  }

  /** "12/7(월)" — ISO 날짜의 짧은 표시. 잘못된 값이면 원문. */
  static String shortDate(String iso) {
    if (iso == null) return "";
    try {
      LocalDate d = LocalDate.parse(iso);
      String[] wd = {"월", "화", "수", "목", "금", "토", "일"};
      return d.getMonthValue() + "/" + d.getDayOfMonth() + "(" + wd[d.getDayOfWeek().getValue() - 1] + ")";
    } catch (RuntimeException e) {
      return iso;
    }
  }
}
