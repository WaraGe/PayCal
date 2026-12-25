// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.8 — 정산 기간 근무 기록 빠른 검색(근무지 이름·메모·날짜) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 정산 기간(정산 월) 안의 근무 기록을 <b>근무지 이름 · 메모 · 날짜</b>로 빠르게 찾는다.
 *
 * <ul>
 *   <li>검색어는 유니코드 NFC로 맞추고(한글을 자모로 풀어 쓴 입력도 같은 글자로 본다), 대소문자를
 *       구분하지 않으며, 공백으로 나눈 모든 낱말이 대상 글에 들어 있으면 맞음으로 본다(AND).</li>
 *   <li>대상 글 = 근무지 이름 + 메모 + 날짜(yyyy-MM-dd) + 결근이면 "결근".</li>
 *   <li>기간은 [from, toExclusive)만 본다. 정산 기간 밖의 근무는 맞지 않는다.</li>
 *   <li>근무지 필터(정산 화면의 근무지 칩)를 넘기면 그 근무지의 근무만 대상으로 한다.</li>
 *   <li>레코드는 날짜 → 시작 시각 → id 순으로 정렬한다.</li>
 *   <li>검색어가 비어 있으면 결과는 빈 목록이고, 화면은 안내 문구를 보여 준다.</li>
 * </ul>
 */
public final class ShiftSearch {
  /** 검색어 최대 길이(글자). 이보다 긴 입력은 앞부분만 쓴다(긴 붙여넣기 방어). */
  public static final int MAX_QUERY_CHARS = 80;

  private ShiftSearch() {}

  /** 검색 결과 한 건. */
  public static final class Hit {
    public final Shift shift;
    public final Workplace workplace;
    public final LocalDate date;

    Hit(Shift shift, Workplace workplace, LocalDate date) {
      this.shift = shift;
      this.workplace = workplace;
      this.date = date;
    }

    /** 근무지 이름(근무지가 사라졌으면 "알 수 없는 근무지"). */
    public String workplaceName() {
      return workplace == null || workplace.name == null ? "알 수 없는 근무지" : workplace.name;
    }

    /** "12/10 (목) 09:00~15:00 · 6시간 · 결근/메모" — 결과 목록 한 줄. */
    public String line() {
      StringBuilder sb = new StringBuilder();
      sb.append(date.getMonthValue()).append('/').append(date.getDayOfMonth())
          .append(" (").append(PayStore.weekdayKo(date.getDayOfWeek().getValue())).append(") ")
          .append(shift.timeLabel()).append(" · ")
          .append(shift.absent ? "결근" : PayRules.hoursLabel(shift.workedMinutes()));
      String memo = shift.memo == null ? "" : shift.memo.trim();
      if (!memo.isEmpty()) sb.append(" · ").append(memo);
      return sb.toString();
    }

    /** "카페 · 12/10 (목) …" — 좁은 화면에서도 읽히는 짧은 한 줄(메모 포함). */
    public String compactLine() {
      String memo = shift.memo == null ? "" : shift.memo.trim();
      String base = date.getMonthValue() + "/" + date.getDayOfMonth() + " "
          + (shift.absent ? "결근" : PayRules.hoursShort(shift.workedMinutes()));
      return memo.isEmpty() ? base : base + " · " + memo;
    }

    /** 접근성 안내 문장. */
    public String accessibilityLabel() {
      return workplaceName() + " " + line();
    }
  }

  /** 검색 결과 묶음. */
  public static final class Result {
    /** 정리된 검색어(비어 있으면 검색하지 않은 상태). */
    public final String query;
    public final List<Hit> hits;
    /** 기간 안의 근무 수(필터 적용 후, 검색 전). */
    public final int periodShifts;
    /** 일치한 근무의 근무 시간 합(분). */
    public final int minutes;
    /** 일치한 근무 중 실제로 일한 서로 다른 날짜 수. */
    public final int workedDays;
    /** 일치한 근무 중 결근 표시 수. */
    public final int absentCount;

    Result(String query, List<Hit> hits, int periodShifts, int minutes, int workedDays, int absentCount) {
      this.query = query;
      this.hits = Collections.unmodifiableList(hits);
      this.periodShifts = periodShifts;
      this.minutes = minutes;
      this.workedDays = workedDays;
      this.absentCount = absentCount;
    }

    public boolean hasQuery() {
      return query != null && !query.isEmpty();
    }

    public boolean hasHits() {
      return !hits.isEmpty();
    }

    /** "검색 결과 2건 · 12시간 · 2일 · 결근 1건"(없으면 "일치하는 근무가 없습니다"). */
    public String summary() {
      if (!hasQuery()) return "";
      if (hits.isEmpty()) return "일치하는 근무가 없습니다";
      StringBuilder sb = new StringBuilder();
      sb.append("검색 결과 ").append(hits.size()).append("건 · ").append(PayRules.hoursLabel(minutes))
          .append(" · ").append(workedDays).append("일");
      if (absentCount > 0) sb.append(" · 결근 ").append(absentCount).append("건");
      return sb.toString();
    }

    /** 결과 카드 위/아래에 붙는 안내 문장. */
    public String message() {
      if (!hasQuery()) return "근무지 이름·메모·날짜로 이 정산 기간의 근무를 찾습니다.";
      if (hits.isEmpty()) {
        return "'" + query + "'와 일치하는 근무가 없습니다. 이 정산 기간에는 근무 " + periodShifts + "건이 있습니다.";
      }
      return summary();
    }
  }

  /**
   * 검색어를 정리한다: NFC · 앞뒤 공백 제거 · 소문자 · 연속 공백 하나로 · 최대 {@link #MAX_QUERY_CHARS}자.
   * null/공백만 있으면 빈 문자열.
   */
  public static String normalizeQuery(String raw) {
    if (raw == null) return "";
    String s = Normalizer.normalize(raw, Normalizer.Form.NFC).trim();
    if (s.length() > MAX_QUERY_CHARS) s = s.substring(0, MAX_QUERY_CHARS).trim();
    s = s.toLowerCase(Locale.ROOT);
    StringBuilder sb = new StringBuilder(s.length());
    boolean space = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isWhitespace(c)) {
        space = sb.length() > 0;
        continue;
      }
      if (space) {
        sb.append(' ');
        space = false;
      }
      sb.append(c);
    }
    return sb.toString();
  }

  /** 근무 하나의 검색 대상 글(근무지 이름 + 메모 + 날짜 + 결근). 정규화된 소문자. */
  public static String haystack(Shift s, Workplace w) {
    if (s == null) return "";
    StringBuilder sb = new StringBuilder();
    if (w != null && w.name != null) sb.append(w.name).append('\n');
    if (s.memo != null && !s.memo.isEmpty()) sb.append(s.memo).append('\n');
    if (s.date != null) sb.append(s.date).append('\n');
    if (s.absent) sb.append("결근");
    return normalizeQuery(sb.toString());
  }

  /** 정리된 검색어의 모든 낱말이 대상 글에 들어 있는지(AND). 검색어가 비면 false. */
  public static boolean matches(Shift s, Workplace w, String normalizedQuery) {
    if (s == null || normalizedQuery == null || normalizedQuery.isEmpty()) return false;
    String hay = haystack(s, w);
    int start = 0;
    int n = normalizedQuery.length();
    while (start < n) {
      int sp = normalizedQuery.indexOf(' ', start);
      String token = sp < 0 ? normalizedQuery.substring(start) : normalizedQuery.substring(start, sp);
      if (!token.isEmpty() && !hay.contains(token)) return false;
      if (sp < 0) break;
      start = sp + 1;
    }
    return true;
  }

  /** 기간·근무지 필터·검색어로 근무 기록을 찾는다. data가 null이거나 기간이 없으면 빈 결과. */
  public static Result search(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId, String rawQuery) {
    String query = normalizeQuery(rawQuery);
    List<Hit> hits = new ArrayList<>();
    if (data == null || from == null || toExclusive == null || !toExclusive.isAfter(from)) {
      return new Result(query, hits, 0, 0, 0, 0);
    }
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    Map<String, Workplace> wmap = new LinkedHashMap<>();
    for (Workplace w : data.workplaces) {
      if (w == null || w.id == null) continue;
      wmap.put(w.id, w);
    }
    int periodShifts = 0;
    int minutes = 0;
    int absent = 0;
    List<LocalDate> workedDates = new ArrayList<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      LocalDate d = s.day();
      if (d == null) continue;
      if (d.isBefore(from) || !d.isBefore(toExclusive)) continue;
      if (filter != null && !filter.equals(s.workplaceId)) continue;
      periodShifts++;
      if (query.isEmpty()) continue;
      Workplace w = wmap.get(s.workplaceId);
      if (!matches(s, w, query)) continue;
      hits.add(new Hit(s, w, d));
      if (s.absent) {
        absent++;
      } else {
        int wm = s.workedMinutes();
        if (wm > 0) {
          minutes += wm;
          if (!workedDates.contains(d)) workedDates.add(d);
        }
      }
    }
    Collections.sort(hits, (a, b) -> {
      int c = a.date.compareTo(b.date);
      if (c != 0) return c;
      c = Integer.compare(a.shift.startMin, b.shift.startMin);
      if (c != 0) return c;
      String ia = a.shift.id == null ? "" : a.shift.id;
      String ib = b.shift.id == null ? "" : b.shift.id;
      return ia.compareTo(ib);
    });
    return new Result(query, hits, periodShifts, minutes, workedDates.size(), absent);
  }

  /** 기간·필터 안의 근무 기록 목록(검색어 없을 때의 안내 문구용 개수). */
  public static int countInPeriod(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    return search(data, from, toExclusive, filterWorkplaceId, "").periodShifts;
  }
}
