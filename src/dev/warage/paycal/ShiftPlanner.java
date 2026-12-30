// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 지난주 복사·요일 반복 근무 채우기·템플릿 원탭 등록 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * 반복되는 알바 근무를 빠르게 채운다.
 * <ul>
 *   <li>{@link #copySameWeekdayLastWeek} — 고른 날짜의 7일 전(지난주 같은 요일) 근무를 복사.</li>
 *   <li>{@link #copyDay} — v0.0.5: 한 날의 근무 전부를 다른 날(내일·모레·다음 주 같은 요일 등)로 복사.</li>
 *   <li>{@link #fillTemplate} — 템플릿 하나를 고른 요일들(월~일)에 지정한 주 수만큼 채움.</li>
 *   <li>{@link #addTemplate} — v0.0.6: 템플릿 하나를 하루(날짜 상세 카드)에 1탭으로 추가(중복이면 건너뜀).</li>
 * </ul>
 * 같은 날짜·근무지·시작·종료·결근 여부가 이미 있으면 중복 등록하지 않는다.
 */
public final class ShiftPlanner {
  private ShiftPlanner() {}

  /** 템플릿 1탭 추가 결과 코드: 새 근무를 추가했다. */
  public static final int ADDED = 1;
  /** 템플릿 1탭 추가 결과 코드: 같은 날·근무지·시각의 근무가 이미 있어 건너뛰었다. */
  public static final int DUPLICATE = 0;
  /** 템플릿 1탭 추가 결과 코드: 추가할 근무지가 없다. */
  public static final int NO_WORKPLACE = -1;
  /** 템플릿 1탭 추가 결과 코드: 입력(데이터·템플릿·날짜)이 없다. */
  public static final int INVALID = -2;

  /** 템플릿 1탭 등록 결과. */
  public static final class TemplateAdd {
    public final int code;
    /** 추가된 근무(중복·실패면 null). */
    public final Shift shift;
    /** 그 근무에 쓰인 근무지(실패면 null). */
    public final Workplace workplace;

    TemplateAdd(int code, Shift shift, Workplace workplace) {
      this.code = code;
      this.shift = shift;
      this.workplace = workplace;
    }

    public boolean added() {
      return code == ADDED;
    }

    public boolean duplicate() {
      return code == DUPLICATE;
    }
  }

  /** 같은 id를 O(1)에 피하는 새 근무 id 생성기(5,000건 이상 대량에서도 O(n²)가 되지 않게). */
  private static final class IdGen {
    private final Set<String> used;
    private int seq = 1;

    IdGen(PayData data) {
      used = new HashSet<>();
      if (data != null) {
        for (Shift s : data.shifts) {
          if (s != null && s.id != null) used.add(s.id);
        }
      }
    }

    String next() {
      String id;
      do {
        id = "s" + (seq++);
      } while (!used.add(id));
      return id;
    }
  }

  /** 날짜의 7일 전 근무들을 그 날짜로 복사한다. 새로 추가한 건수를 돌려준다. */
  public static int copySameWeekdayLastWeek(PayData data, LocalDate date) {
    return copySameWeekdayLastWeekIds(data, date).size();
  }

  /**
   * v0.4.8: {@link #copySameWeekdayLastWeek}와 같은 복사를 하되 새로 추가한 근무 id 목록을 돌려준다 —
   * 홈의 5초 [되돌리기] 막대가 복사한 근무들을 한 번에 되돌릴 수 있게 한다.
   */
  public static java.util.List<String> copySameWeekdayLastWeekIds(PayData data, LocalDate date) {
    if (data == null || date == null) return new java.util.ArrayList<>();
    return copyDayIds(data, date.minusDays(7), date);
  }

  /**
   * v0.0.5: {@code source} 날짜의 근무 전부를 {@code target} 날짜로 복사한다(달력 날짜 길게 누르기).
   * 근무지·시작·종료·휴게·결근·메모를 그대로 옮기고 새 id를 준다. 같은 대상 날짜에 같은 근무가
   * 이미 있거나 근무지가 없어진 기록은 건너뛴다. 같은 날짜끼리의 복사는 하지 않는다.
   *
   * @return 새로 추가한 건수
   */
  public static int copyDay(PayData data, LocalDate source, LocalDate target) {
    return copyDayIds(data, source, target).size();
  }

  /**
   * v0.4.8: {@link #copyDay}와 같은 복사를 하되 새로 추가한 근무 id 목록을 돌려준다(복사 순서).
   * 되돌리기(Undo) 스냅샷을 만들 때 쓴다.
   */
  public static java.util.List<String> copyDayIds(PayData data, LocalDate source, LocalDate target) {
    java.util.List<String> added = new java.util.ArrayList<>();
    if (data == null || source == null || target == null || source.equals(target)) return added;
    String src = source.toString();
    String tgt = target.toString();
    java.util.List<Shift> sources = new java.util.ArrayList<>();
    for (Shift s : data.shifts) {
      if (s != null && src.equals(s.date)) sources.add(s);
    }
    IdGen ids = new IdGen(data);
    for (Shift s : sources) {
      if (data.workplace(s.workplaceId) == null) continue;
      if (hasShift(data, tgt, s.workplaceId, s.startMin, s.endMin, s.absent)) continue;
      Shift copy = s.copy();
      copy.id = ids.next();
      copy.date = tgt;
      data.shifts.add(copy);
      added.add(copy.id);
    }
    return added;
  }

  /** v0.4.9: 홈 요일 반복 복사 칩 라벨(0=월 … 6=일). */
  public static final String[] WEEKDAY_CHIPS_KO = {"월", "화", "수", "목", "금", "토", "일"};

  /** v0.5.0: 「월~금」 한 번에 복사 비트 마스크(0=월 … 4=금). */
  public static final int MON_FRI_MASK = (1 << 0) | (1 << 1) | (1 << 2) | (1 << 3) | (1 << 4);

  /** v0.5.0: 월~금 한 번에 복사 결과 — 복사한 근무 id·채운 날짜·이미 기록이 있어 건너뛴 날짜. */
  public static final class WeekdayCopyResult {
    /** 새로 추가한 근무 id(복사 순서). */
    public final java.util.List<String> addedIds = new java.util.ArrayList<>();
    /** 실제로 근무를 채운 대상 날짜(ISO). */
    public final java.util.List<String> filledDates = new java.util.ArrayList<>();
    /** 이미 근무·휴무 기록이 있어 건너뛴 대상 날짜(ISO) — 덮어쓰지 않는다. */
    public final java.util.List<String> skippedDates = new java.util.ArrayList<>();

    public int copiedShifts() {
      return addedIds.size();
    }

    public int copiedDays() {
      return filledDates.size();
    }

    public int skippedDays() {
      return skippedDates.size();
    }

    public boolean anyCopied() {
      return !addedIds.isEmpty();
    }
  }

  /**
   * v0.4.9: {@code source}가 속한 주(월~일)에서 {@code weekdayMon0}(0=월 … 6=일) 요일의 날짜.
   * 잘못된 요일이거나 이미 같은 날이면 null.
   */
  public static LocalDate weekdayTarget(LocalDate source, int weekdayMon0) {
    if (source == null || weekdayMon0 < 0 || weekdayMon0 > 6) return null;
    int diff = (weekdayMon0 + 1) - source.getDayOfWeek().getValue();
    LocalDate target = source.plusDays(diff);
    return target.equals(source) ? null : target;
  }

  /**
   * v0.4.9 (홈 요일 반복 칩): 선택한 날의 근무 전부를 같은 주의 지정 요일로 복사한다.
   * 기존 복사 규칙(중복·없어진 근무지 건너뜀, 같은 날 제외) 그대로 새로 추가한 id 목록을 돌려준다.
   */
  public static java.util.List<String> copyToWeekdayIds(PayData data, LocalDate source, int weekdayMon0) {
    LocalDate target = weekdayTarget(source, weekdayMon0);
    if (data == null || source == null || target == null) return new java.util.ArrayList<>();
    return copyDayIds(data, source, target);
  }

  /**
   * v0.5.0: 「월~금」 한 번에 복사 — {@code mask}에 켜진 요일(0=월 … 6=일) 중 선택한 날과 같은 요일을
   * 뺀 같은 주의 날짜에 선택한 날 근무를 복사한다. 이미 근무나 휴무·휴가 기록이 있는 날은 덮어쓰지 않고
   * 건너뛰어 {@link WeekdayCopyResult#skippedDates}에 센다. 복사 규칙은 기존 {@link #copyDayIds} 그대로다.
   */
  public static WeekdayCopyResult copyToWeekdaysIds(PayData data, LocalDate source, int mask) {
    WeekdayCopyResult out = new WeekdayCopyResult();
    if (data == null || source == null) return out;
    boolean hasSource = false;
    String srcIso = source.toString();
    for (Shift s : data.shifts) {
      if (s != null && srcIso.equals(s.date)) { hasSource = true; break; }
    }
    if (!hasSource) return out;
    for (int wd = 0; wd < 7; wd++) {
      if ((mask & (1 << wd)) == 0) continue;
      LocalDate target = weekdayTarget(source, wd);
      if (target == null) continue;
      String tgtIso = target.toString();
      if (hasRecordOn(data, tgtIso)) {
        out.skippedDates.add(tgtIso);
        continue;
      }
      java.util.List<String> added = copyDayIds(data, source, target);
      if (!added.isEmpty()) {
        out.addedIds.addAll(added);
        out.filledDates.add(tgtIso);
      }
    }
    return out;
  }

  /** v0.5.0: 그 날짜에 근무·휴무·휴가 기록이 하나라도 있는지 — 「월~금」 복사가 덮어쓰지 않도록 거르는 기준. */
  public static boolean hasRecordOn(PayData data, String dateIso) {
    if (data == null || dateIso == null) return false;
    for (Shift s : data.shifts) {
      if (s != null && dateIso.equals(s.date)) return true;
    }
    for (LeaveEntry e : data.leaves) {
      if (e != null && dateIso.equals(e.date)) return true;
    }
    return false;
  }

  /** v0.5.0: 비트 마스크에서 켜진 요일 수(0=월 … 6=일, 범위 밖 비트는 무시). */
  public static int maskDayCount(int mask) {
    int n = 0;
    for (int wd = 0; wd < 7; wd++) if ((mask & (1 << wd)) != 0) n++;
    return n;
  }

  /**
   * v0.1.4: 근무 한 건을 다른 날짜로 복제한다(날짜 상세의 [복제] 버튼).
   * 근무지·시작·종료·휴게·결근·메모를 그대로 옮기고 새 id를 준다. 원본과 같은 날이거나, 대상 날짜에
   * 같은 근무(근무지·시작·종료·결근)가 이미 있거나, 근무지가 없어진 기록이면 복제하지 않고 null을 돌려준다.
   *
   * @return 새로 추가한 근무(복제하지 않았으면 null)
   */
  public static Shift copyShift(PayData data, Shift source, LocalDate target) {
    if (data == null || source == null || target == null || source.date == null) return null;
    String tgt = target.toString();
    if (tgt.equals(source.date)) return null;
    if (data.workplace(source.workplaceId) == null) return null;
    if (hasShift(data, tgt, source.workplaceId, source.startMin, source.endMin, source.absent)) return null;
    Shift copy = source.copy();
    copy.id = new IdGen(data).next();
    copy.date = tgt;
    data.shifts.add(copy);
    return copy;
  }

  /**
   * v0.6.10 감사(보관 근무지): 대체 근무지로 쓸 보관하지 않은 첫 근무지 id — 없으면 빈 문자열.
   * 템플릿에 근무지가 없거나 그 근무지가 보관됐을 때 보관 근무지에 새 근무를 붙이지 않는다.
   */
  private static String firstOpenWorkplaceId(PayData data) {
    if (data == null) return "";
    for (Workplace w : data.workplaces) {
      if (w == null || w.archived || w.id == null || w.id.isEmpty()) continue;
      return w.id;
    }
    return "";
  }

  /**
   * v0.0.6: 저장된 템플릿 하나를 {@code date} 하루에 1탭으로 추가한다(날짜 상세 카드·빠른 등록).
   *
   * <p>예전 {@code MainActivity.addShiftFromTemplate}는 누를 때마다 무조건 새 근무를 넣어, 같은
   * 템플릿을 두 번 누르면 같은 날 같은 시각의 근무가 두 건 생겼다. 여기서는
   * {@link #hasShift}로 같은 날·근무지·시각의 근무가 이미 있으면 {@link #DUPLICATE}를 돌려주고
   * 추가하지 않는다. 템플릿에 근무지가 없거나 그 근무지가 사라졌으면
   * {@code preferredWorkplaceId}(지금 선택한 근무지), 없으면 첫 근무지를 쓴다. 템플릿 휴게시간이
   * 0이면 근무지 기본 휴게시간을 채운다({@link ShiftTemplate#toShift}).
   */
  public static TemplateAdd addTemplate(
      PayData data, ShiftTemplate template, LocalDate date, String preferredWorkplaceId) {
    if (data == null || template == null || date == null || data.workplaces.isEmpty()) {
      return new TemplateAdd(INVALID, null, null);
    }
    String wid = template.workplaceId == null ? "" : template.workplaceId;
    Workplace tw = wid.isEmpty() ? null : data.workplace(wid);
    if (tw == null || tw.archived) {
      // v0.6.10 감사: 템플릿에 근무지가 없거나 그 근무지가 보관됐으면 선택 근무지(보관 되지 않았을 때만) →
      // 보관하지 않은 첫 근무지 순으로 고른다 — 보관 근무지에 새 근무를 붙이지 않는다.
      String pref = preferredWorkplaceId == null ? "" : preferredWorkplaceId;
      Workplace pw = pref.isEmpty() ? null : data.workplace(pref);
      wid = pw != null && !pw.archived ? pref : firstOpenWorkplaceId(data);
    }
    Workplace w = wid.isEmpty() ? null : data.workplace(wid);
    if (w == null) return new TemplateAdd(NO_WORKPLACE, null, null);
    if (hasShift(data, date.toString(), wid, template.startMin, template.endMin, false)) {
      return new TemplateAdd(DUPLICATE, null, w);
    }
    Shift s = template.toShift(new IdGen(data).next(), date.toString(), wid, w.breakMinutes);
    data.shifts.add(s);
    return new TemplateAdd(ADDED, s, w);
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
    Workplace tw = wid.isEmpty() ? null : data.workplace(wid);
    if (tw == null || tw.archived) {
      // v0.6.10 감사: 대체 근무지도 보관됐으면 쓰지 않고 보관하지 않은 첫 근무지로 고른다.
      String fb = fallbackWorkplaceId == null ? "" : fallbackWorkplaceId;
      Workplace fw = fb.isEmpty() ? null : data.workplace(fb);
      wid = fw != null && !fw.archived ? fb : firstOpenWorkplaceId(data);
    }
    Workplace w = wid.isEmpty() ? null : data.workplace(wid);
    if (w == null) return 0;
    int count = Math.max(1, Math.min(12, weeks));
    LocalDate monday = PayCycle.weekStart(anyDateInWeek);
    IdGen ids = new IdGen(data);
    int added = 0;
    for (int wk = 0; wk < count; wk++) {
      for (int d = 0; d < 7; d++) {
        if (!weekdayMonToSun[d]) continue;
        LocalDate date = monday.plusWeeks(wk).plusDays(d);
        if (hasShift(data, date.toString(), wid, template.startMin, template.endMin, false)) continue;
        Shift s = template.toShift(ids.next(), date.toString(), wid, w.breakMinutes);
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
