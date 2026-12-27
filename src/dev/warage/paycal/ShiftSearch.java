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
 *   <li>v0.3.3: 빠른 필터 칩 — 전체(all) / 연장(overtime) / 특근(special) / 야간(night) /
 *       휴무·휴가(off) / 메모(memo). 필터를 넘기면 검색어 없이도 그 기간의 내역을 거르고 합계(건수·시간·
 *       세전 추정액)를 한 줄로 보여 준다. 휴무·휴가 필터는 휴가·결근 표시 근무와 휴무·휴가 기록(LeaveEntry)을
 *       함께 담는다.</li>
 * </ul>
 */
public final class ShiftSearch {
  /** 검색어 최대 길이(글자). 이보다 긴 입력은 앞부분만 쓴다(긴 붙여넣기 방어). */
  public static final int MAX_QUERY_CHARS = 80;

  /** v0.3.3: 빠른 필터 키 — 전체. */
  public static final String FILTER_ALL = "all";
  /** v0.3.3: 빠른 필터 키 — 연장(시급제 1일 8시간 초과, 월급제 기본 시간 밖). */
  public static final String FILTER_OVERTIME = "overtime";
  /** v0.3.3: 빠른 필터 키 — 특근. */
  public static final String FILTER_SPECIAL = "special";
  /** v0.3.3: 빠른 필터 키 — 야간(22:00~06:00). */
  public static final String FILTER_NIGHT = "night";
  /** v0.3.3: 빠른 필터 키 — 휴무·휴가. */
  public static final String FILTER_OFF = "off";
  /** v0.3.3: 빠른 필터 키 — 메모. */
  public static final String FILTER_MEMO = "memo";

  private static final String[] FILTER_KEYS = {
      FILTER_ALL, FILTER_OVERTIME, FILTER_SPECIAL, FILTER_NIGHT, FILTER_OFF, FILTER_MEMO
  };
  private static final String[] FILTER_LABELS = {"전체", "연장", "특근", "야간", "휴무·휴가", "메모"};

  private ShiftSearch() {}

  /** 빠른 필터 칩 수(6). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  public static String filterLabelAt(int index) {
    return index < 0 || index >= FILTER_LABELS.length ? "" : FILTER_LABELS[index];
  }

  /** 알려진 필터 키만 인정한다. null·빈 값·모르는 값은 ""(예전 검색 모드 — 검색어가 있어야 결과). */
  public static String normalizeFilter(String raw) {
    if (raw == null) return "";
    String v = raw.trim();
    for (String k : FILTER_KEYS) if (k.equals(v)) return k;
    return "";
  }

  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    for (int i = 0; i < FILTER_KEYS.length; i++) if (FILTER_KEYS[i].equals(f)) return FILTER_LABELS[i];
    return "";
  }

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
          .append(shift.absent ? "결근" : (shift.isLeave() ? shift.leaveLabel() : PayRules.hoursLabel(shift.workedMinutes())));
      String memo = shift.memo == null ? "" : shift.memo.trim();
      if (!memo.isEmpty()) sb.append(" · ").append(memo);
      return sb.toString();
    }

    /** "카페 · 12/10 (목) …" — 좁은 화면에서도 읽히는 짧은 한 줄(메모 포함). */
    public String compactLine() {
      String memo = shift.memo == null ? "" : shift.memo.trim();
      String base = date.getMonthValue() + "/" + date.getDayOfMonth() + " "
          + (shift.absent ? "결근" : (shift.isLeave() ? shift.leaveShortLabel() : PayRules.hoursShort(shift.workedMinutes())));
      return memo.isEmpty() ? base : base + " · " + memo;
    }

    /** 접근성 안내 문장. */
    public String accessibilityLabel() {
      return workplaceName() + " " + line();
    }
  }

  /** v0.3.3: 휴무·휴가 기록(LeaveEntry) 한 건 — 빠른 필터 '전체'·'휴무·휴가' 결과에 함께 보여 준다. */
  public static final class LeaveHit {
    public final LeaveEntry leave;
    public final Workplace workplace;
    public final LocalDate date;

    LeaveHit(LeaveEntry leave, Workplace workplace, LocalDate date) {
      this.leave = leave;
      this.workplace = workplace;
      this.date = date;
    }

    public String workplaceName() {
      return workplace == null || workplace.name == null ? "알 수 없는 근무지" : workplace.name;
    }

    /** "12/25 (금) 정기 휴무 · 메모" */
    public String line() {
      StringBuilder sb = new StringBuilder();
      sb.append(date.getMonthValue()).append('/').append(date.getDayOfMonth())
          .append(" (").append(PayStore.weekdayKo(date.getDayOfWeek().getValue())).append(") ")
          .append(leave.describe());
      return sb.toString();
    }

    /** "12/25 정기 휴무 · 메모" */
    public String compactLine() {
      return date.getMonthValue() + "/" + date.getDayOfMonth() + " " + leave.describe();
    }

    public String accessibilityLabel() {
      return workplaceName() + " " + line();
    }
  }

  /** 검색 결과 묶음. */
  public static final class Result {
    /** 정리된 검색어(비어 있으면 검색하지 않은 상태). */
    public final String query;
    /** v0.3.3: 정리된 빠른 필터 키(빈 문자열이면 예전 검색 모드 — 검색어가 있어야 결과). */
    public final String filter;
    public final List<Hit> hits;
    /** v0.3.3: 빠른 필터 '전체'·'휴무·휴가'에서 모은 휴무·휴가 기록. */
    public final List<LeaveHit> leaveHits;
    /** 기간 안의 근무 수(근무지 필터 적용 후, 검색·빠른 필터 전). */
    public final int periodShifts;
    /** 일치한 근무의 근무 시간 합(분). */
    public final int minutes;
    /** 일치한 근무 중 실제로 일한 서로 다른 날짜 수. */
    public final int workedDays;
    /** 일치한 근무 중 결근 표시 수. */
    public final int absentCount;
    /**
     * v0.0.9: 일치한 근무의 세전 추정액(원). 일치한 근무만 근무지·날짜로 묶어 기본급과 5인 이상 가산
     * (1일 8시간 초과 연장·야간·휴일)을 PayCalculator와 같은 식으로 계산한다. 주휴수당·식대·결근 차감은
     * 빠지고, 근무지가 사라진 기록(시급 없음)은 0원으로 본다.
     */
    public final long estimatedGross;

    Result(String query, String filter, List<Hit> hits, List<LeaveHit> leaveHits, int periodShifts,
        int minutes, int workedDays, int absentCount, long estimatedGross) {
      this.query = query;
      this.filter = filter == null ? "" : filter;
      this.hits = Collections.unmodifiableList(hits);
      this.leaveHits = Collections.unmodifiableList(leaveHits);
      this.periodShifts = periodShifts;
      this.minutes = minutes;
      this.workedDays = workedDays;
      this.absentCount = absentCount;
      this.estimatedGross = estimatedGross;
    }

    public boolean hasQuery() {
      return query != null && !query.isEmpty();
    }

    /** v0.3.3: 빠른 필터가 걸려 있는지(전체 포함). */
    public boolean hasFilter() {
      return filter != null && !filter.isEmpty();
    }

    /** v0.3.3: 검색어 또는 빠른 필터 중 하나라도 있어 결과를 보여 주는 상태인지. */
    public boolean isActive() {
      return hasQuery() || hasFilter();
    }

    public boolean hasHits() {
      return !hits.isEmpty() || !leaveHits.isEmpty();
    }

    /** v0.3.3: 결과 전체 건수(근무 + 휴무·휴가 기록). */
    public int totalCount() {
      return hits.size() + leaveHits.size();
    }

    /**
     * "검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일 · 결근 1건"(없으면 "일치하는 근무가 없습니다").
     * v0.3.3: 빠른 필터만 걸었을 때는 "연장 2건 · …"처럼 필터 이름을 앞에 둔다.
     */
    public String summary() {
      if (!isActive()) return "";
      if (!hasHits()) return "일치하는 근무가 없습니다";
      StringBuilder sb = new StringBuilder();
      if (hasFilter()) {
        sb.append(filterLabel(filter));
        if (hasQuery()) sb.append(" 검색");
        sb.append(' ').append(totalCount()).append("건 · ");
      } else {
        sb.append("검색 결과 ").append(hits.size()).append("건 · ");
      }
      sb.append(PayRules.hoursLabel(minutes))
          .append(" · 세전 추정 ").append(PayRules.won(estimatedGross)).append("원 · ")
          .append(workedDays).append("일");
      if (absentCount > 0) sb.append(" · 결근 ").append(absentCount).append("건");
      if (!leaveHits.isEmpty() && !FILTER_OFF.equals(filter)) {
        sb.append(" · 휴무·휴가 ").append(leaveHits.size()).append("건");
      }
      return sb.toString();
    }

    /** v0.0.9: 세전 추정액 기준 설명 한 줄(결과 카드 아래 캡션). */
    public String estimateNote() {
      return "세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외";
    }

    /** v0.0.9: 일치한 근무가 속한 해의 최저임금 한 줄 참고(결과가 없으면 ""). */
    public String minWageNote() {
      if (hits.isEmpty()) return "";
      java.util.TreeSet<Integer> years = new java.util.TreeSet<>();
      for (Hit h : hits) years.add(h.date.getYear());
      StringBuilder sb = new StringBuilder("최저임금 ");
      int lastBasis = Integer.MIN_VALUE;
      for (int y : years) {
        int basis = PayRules.minWageBasisYear(y);
        if (basis == lastBasis) continue;
        lastBasis = basis;
        if (sb.length() > "최저임금 ".length()) sb.append(" · ");
        sb.append(basis).append("년 ").append(PayRules.won(PayRules.minWageForYear(y))).append("원");
      }
      return sb.toString();
    }

    /** 결과 카드 위/아래에 붙는 안내 문장. */
    public String message() {
      if (!isActive()) return "근무지 이름·메모·날짜로 이 정산 기간의 근무를 찾습니다.";
      if (!hasHits()) {
        if (hasQuery()) {
          return "'" + query + "'와 일치하는 근무가 없습니다. 이 정산 기간에는 근무 " + periodShifts + "건이 있습니다.";
        }
        return "'" + filterLabel(filter) + "' 내역이 없습니다. 이 정산 기간에는 근무 " + periodShifts + "건이 있습니다.";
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
    if (s.length() > MAX_QUERY_CHARS) {
      // v0.1.8: 자를 위치가 이모지(서로게이트 쌍)의 앞쪽 절반이면 그 이모지를 통째로 버려
      // 반쪽 이모지(짝 없는 서로게이트)가 검색어·안내에 남지 않게 한다(DocumentParser.truncate와 같은 규칙).
      int cut = MAX_QUERY_CHARS;
      if (cut > 0 && Character.isHighSurrogate(s.charAt(cut - 1))) cut--;
      s = s.substring(0, cut).trim();
    }
    return normalizeText(s);
  }

  /**
   * v0.0.9: 검색 대상 글(근무지 이름·메모) 정규화 — NFC · 소문자 · 연속 공백 하나.
   * 검색어와 달리 길이를 자르지 않는다. 예전에는 haystack도 normalizeQuery를 거쳐 앞 80자 뒤의
   * 메모·이름이 검색되지 않았다.
   */
  private static String normalizeText(String raw) {
    if (raw == null) return "";
    String s = Normalizer.normalize(raw, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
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

  /** 근무 하나의 검색 대상 글(근무지 이름 + 메모 + 날짜 + 결근). 정규화된 소문자, 길이 제한 없음. */
  public static String haystack(Shift s, Workplace w) {
    if (s == null) return "";
    StringBuilder sb = new StringBuilder();
    if (w != null && w.name != null) sb.append(w.name).append('\n');
    if (s.memo != null && !s.memo.isEmpty()) sb.append(s.memo).append('\n');
    if (s.date != null) sb.append(s.date).append('\n');
    if (s.absent) sb.append("결근");
    if (s.isLeave()) sb.append(s.leaveLabel());
    return normalizeText(sb.toString());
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

  /**
   * v0.3.3: 연장 근무인지 — 월급제는 기본 출퇴근 시간 밖(RegularHours), 시급제는 1일 8시간 초과 근무.
   * 결근·휴가는 연장이 아니다. (시급제 5인 미만이라 가산이 없더라도 "8시간 초과 근무"는 연장 필터에 넣는다.)
   */
  public static boolean isOvertime(Shift s, Workplace w) {
    if (s == null || w == null || s.absent || s.isLeave()) return false;
    if (w.isSalaried()) {
      // v0.3.4: 특근(휴무일 근무)으로 표시한 근무는 PayCalculator가 기본 시간 창 대신 특근 수당(1.5배)으로 따로 센다 —
      // 기본 시간 밖이라 한 시간을 '연장'으로도 세면 근무표·연장 필터가 정산 금액과 어긋난다.
      if (s.specialWork) return false;
      if (!RegularHours.isSet(w.regularStartMin, w.regularEndMin)) return false;
      RegularHours.Split sp = RegularHours.split(s.startMin, s.endMin, s.breakMinutes,
          w.regularStartMin, w.regularEndMin);
      return sp.overtimeMinutes > 0;
    }
    return s.workedMinutes() > PayRules.DAILY_FULL_MINUTES;
  }

  /** v0.3.3: 빠른 필터 하나에 근무가 맞는지. filter는 normalizeFilter를 거친 값. */
  public static boolean matchesFilter(Shift s, Workplace w, String filter) {
    if (s == null) return false;
    if (FILTER_OVERTIME.equals(filter)) return isOvertime(s, w);
    if (FILTER_SPECIAL.equals(filter)) return s.specialWork;
    if (FILTER_NIGHT.equals(filter)) return s.rawNightMinutes() > 0;
    if (FILTER_OFF.equals(filter)) return s.absent || s.isLeave();
    if (FILTER_MEMO.equals(filter)) return s.memo != null && !s.memo.trim().isEmpty();
    return true; // FILTER_ALL·빈 값
  }

  /** v0.3.3: 휴무·휴가 기록의 검색 대상 글(근무지 이름 + 날짜 + 종류 + 사유 + 메모). */
  public static String leaveHaystack(LeaveEntry e, Workplace w) {
    if (e == null) return "";
    StringBuilder sb = new StringBuilder();
    if (w != null && w.name != null) sb.append(w.name).append('\n');
    if (e.date != null) sb.append(e.date).append('\n');
    sb.append(e.kindLabel()).append('\n');
    if (e.reason != null && !e.reason.isEmpty()) sb.append(e.reason).append('\n');
    if (e.memo != null && !e.memo.isEmpty()) sb.append(e.memo).append('\n');
    sb.append(e.cellTag());
    return normalizeText(sb.toString());
  }

  /** v0.3.3: 휴무·휴가 기록이 정리된 검색어와 맞는지(근무 검색과 같은 AND 규칙). */
  public static boolean matchesLeave(LeaveEntry e, Workplace w, String normalizedQuery) {
    if (e == null || normalizedQuery == null || normalizedQuery.isEmpty()) return false;
    String hay = leaveHaystack(e, w);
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

  /** 기간·근무지 필터·검색어로 근무 기록을 찾는다(예전 검색 모드). data가 null이거나 기간이 없으면 빈 결과. */
  public static Result search(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId, String rawQuery) {
    return search(data, from, toExclusive, filterWorkplaceId, rawQuery, null);
  }

  /**
   * v0.3.3: 기간·근무지 필터·검색어·빠른 필터로 근무 기록을 찾는다.
   * rawFilter가 null/빈 값이면 예전처럼 검색어가 있을 때만 결과가 있고(호환), 알려진 필터 키면
   * 검색어 없이도 그 기간의 내역을 거른다. '전체'·'휴무·휴가'는 휴무·휴가 기록(LeaveEntry)도 함께 담는다.
   */
  public static Result search(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId,
      String rawQuery, String rawFilter) {
    String query = normalizeQuery(rawQuery);
    String quick = normalizeFilter(rawFilter);
    boolean legacy = quick.isEmpty();
    boolean active = !legacy || !query.isEmpty();
    List<Hit> hits = new ArrayList<>();
    List<LeaveHit> leaveHits = new ArrayList<>();
    if (data == null || from == null || toExclusive == null || !toExclusive.isAfter(from)) {
      return new Result(query, quick, hits, leaveHits, 0, 0, 0, 0, 0L);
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
      if (!active) continue;
      Workplace w = wmap.get(s.workplaceId);
      if (!query.isEmpty() && !matches(s, w, query)) continue;
      if (!legacy && !matchesFilter(s, w, quick)) continue;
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
    // v0.3.3: '전체'·'휴무·휴가' 필터에서는 휴무·휴가 기록(LeaveEntry)도 같은 기간·근무지·검색어 조건으로 모은다.
    if (active && (FILTER_ALL.equals(quick) || FILTER_OFF.equals(quick))) {
      for (LeaveEntry e : data.leaves) {
        if (e == null) continue;
        LocalDate d = e.day();
        if (d == null || d.isBefore(from) || !d.isBefore(toExclusive)) continue;
        if (filter != null && !filter.equals(e.workplaceId)) continue;
        Workplace w = wmap.get(e.workplaceId);
        if (!query.isEmpty() && !matchesLeave(e, w, query)) continue;
        leaveHits.add(new LeaveHit(e, w, d));
      }
      Collections.sort(leaveHits, (a, b) -> {
        int c = a.date.compareTo(b.date);
        if (c != 0) return c;
        String ia = a.leave.id == null ? "" : a.leave.id;
        String ib = b.leave.id == null ? "" : b.leave.id;
        return ia.compareTo(ib);
      });
    }
    // v0.0.9: 세전 추정액 — 일치한 근무를 근무지·날짜로 묶어 PayCalculator의 하루 금액(기본급 + 5인 이상
    // 가산)과 같은 식으로 더한다. 주휴수당·식대·결근 차감은 빠진다.
    Map<String, List<Hit>> byDay = new LinkedHashMap<>();
    for (Hit h : hits) {
      if (h.shift.absent) continue;
      String key = (h.shift.workplaceId == null ? "" : h.shift.workplaceId) + '\u0000' + h.date;
      List<Hit> l = byDay.get(key);
      if (l == null) {
        l = new ArrayList<>();
        byDay.put(key, l);
      }
      l.add(h);
    }
    long estimatedGross = 0L;
    for (List<Hit> dayHits : byDay.values()) estimatedGross += estimateDayGross(dayHits);
    return new Result(query, quick, hits, leaveHits, periodShifts, minutes, workedDates.size(), absent, estimatedGross);
  }

  /**
   * v0.0.9: 같은 근무지·같은 날짜의 일치 근무 묶음의 세전 추정액(기본급 + 5인 이상 가산).
   * PayCalculator의 날짜별 금액과 같은 반올림·가산 식을 쓴다(시급 0원·삭제된 근무지는 0원).
   * v0.2.9: 야간 가산은 근무지의 nightAllowance가 켜져 있을 때만 더한다(월급제·기본 시간 창은 이 추정 범위 밖).
   * v0.3.1: 특근({@code specialWork}) 표시 근무도 PayCalculator와 같게 센다 — 시급제 5인 이상은 특근 수당
   * 0.5배를 더하고, 공휴일에는 특근 시간을 공휴일 가산에서 뺀다(예전에는 평일 특근 수당을 빠뜨리고
   * 공휴일 특근 시간에 공휴일 가산을 잘못 붙여 PayCalculator의 하루 급여와 어긋났다).
   */
  private static long estimateDayGross(List<Hit> dayHits) {
    if (dayHits == null || dayHits.isEmpty()) return 0L;
    Workplace w = dayHits.get(0).workplace;
    if (w == null) return 0L;
    int worked = 0;
    int night = 0;
    int special = 0;
    for (Hit h : dayHits) {
      int wm = h.shift.workedMinutes();
      if (wm <= 0) continue;
      worked += wm;
      if (h.shift.specialWork) special += wm;
      int rn = h.shift.rawNightMinutes();
      night += Math.min(rn, wm);
    }
    if (worked <= 0) return 0L;
    long wage = Math.max(0L, w.hourlyWage);
    if (wage <= 0) return 0L;
    boolean holiday = Holiday.isHoliday(dayHits.get(0).date);
    long pay = Math.round(worked * (double) wage / 60.0);
    if (w.fivePlus) {
      if (holiday) {
        // 공휴일 가산은 특근 시간을 뺀 근무에만(시급제 법정 기준 — PayCalculator와 같은 식).
        int holMin = Math.max(0, worked - special);
        int holBase = Math.min(holMin, PayRules.DAILY_FULL_MINUTES);
        int holOver = Math.max(0, holMin - PayRules.DAILY_FULL_MINUTES);
        pay += Math.round(holBase * (double) wage * PayRules.PREMIUM_HALIDAY / 60.0);
        pay += Math.round(holOver * (double) wage * PayRules.PREMIUM_FULL / 60.0);
      } else {
        int dayOT = Math.max(0, worked - PayRules.DAILY_FULL_MINUTES);
        pay += Math.round(dayOT * (double) wage * PayRules.PREMIUM_HALF / 60.0);
      }
      // v0.3.1: 특근 수당 — 시급제 5인 이상만 0.5배 가산(5인 미만·월급제는 이 추정 범위 밖).
      if (!w.isSalaried() && special > 0) {
        pay += Math.round(special * (double) wage * PayRules.SPECIAL_WORK_HOURLY_RATE / 60.0);
      }
      // v0.2.9: PayCalculator와 같이 근무지의 야간 가산(nightAllowance)이 꺼져 있으면 야간 가산을 더하지 않는다.
      if (w.nightAllowance) pay += Math.round(night * (double) wage * PayRules.PREMIUM_HALF / 60.0);
    }
    return pay;
  }

  /** 기간·필터 안의 근무 기록 목록(검색어 없을 때의 안내 문구용 개수). */
  public static int countInPeriod(PayData data, LocalDate from, LocalDate toExclusive, String filterWorkplaceId) {
    return search(data, from, toExclusive, filterWorkplaceId, "").periodShifts;
  }
}
