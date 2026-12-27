// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.2 — 반복 근무 패턴 한 번에 채우기: 요일 + 기간(시작~종료일) + 기본 출퇴근/휴무 + 덮어쓰기 (순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 반복되는 근무·휴무 패턴을 기간(시작일~종료일, 둘 다 포함) 안의 고른 요일에 한 번에 채운다.
 *
 * <p>기존 {@link ShiftPlanner#fillTemplate}은 저장된 템플릿 하나를 "기준 주의 월요일부터 N주" 동안
 * 채우는 고정 방식이었다. 여기서는
 * <ul>
 *   <li>기간을 달력 날짜로 직접 고르고(시작일~종료일, 최대 {@value #MAX_DAYS}일),</li>
 *   <li>요일(월~일)을 고르고,</li>
 *   <li>근무 시간(시작·종료·휴게) 또는 <b>정기 휴무</b>를 채우며,</li>
 *   <li>그 날에 이미 그 근무지 근무가 있으면 <b>건너뛰거나(기본)</b>, 덮어쓰기를 켜면 기존 근무를 지우고
 *       패턴 근무 하나로 바꾼다(다른 근무지 근무·휴가 기록은 건드리지 않는다).
 *       v0.3.3: 휴가(연차·반차·무급휴가)·결근 표시가 있는 근무는 덮어쓰기에서도 지우지 않고 건너뛴다.</li>
 * </ul>
 * 휴무일(정기·추가 휴무)에 근무를 넣으면 근무 편집 창과 같은 규칙으로 특근({@code specialWork})이 된다.
 */
public final class PatternFill {
  /** 한 번에 채울 수 있는 최대 기간(일) — 잘못된 큰 기간으로 멈추지 않게. */
  public static final int MAX_DAYS = 366;

  private PatternFill() {}

  /** 채우기 계획. */
  public static final class Plan {
    public String workplaceId = "";
    /** 길이 7, [0]=월요일 … [6]=일요일. */
    public boolean[] weekdays = new boolean[7];
    /** 기간 시작일(포함). */
    public LocalDate from;
    /** 기간 종료일(포함). */
    public LocalDate toInclusive;
    /** true면 근무 대신 정기 휴무(LeaveEntry.KIND_REGULAR)를 기록한다. */
    public boolean offDay;
    /** 시작 시각(0..1439). */
    public int startMin = 9 * 60;
    /** 종료 시각(1..1439; 시작보다 작으면 자정 넘김). */
    public int endMin = 15 * 60;
    public int breakMinutes = 0;
    /** 이미 그 근무지 근무가 있는 날을 덮어쓸지. */
    public boolean overwrite = false;
    public String memo = "";
  }

  /** 채우기 결과. */
  public static final class Outcome {
    /** 새로 추가한 근무(또는 정기 휴무) 건수. */
    public int added;
    /** 덮어쓰기로 기존 근무를 지우고 새 근무로 바꾼 날짜 수. */
    public int replaced;
    /** 이미 기록이 있어 건너뛴 날짜 수. */
    public int skipped;
    /** 잘못된 입력·근무지 없음 등으로 아무것도 못 했으면 1 이상. */
    public int invalid;

    public boolean ok() {
      return invalid == 0 && (added > 0 || replaced > 0 || skipped > 0);
    }

    public int total() {
      return added + replaced + skipped;
    }

    /** "근무 12건 추가 · 덮어씀 2건 · 건너뜀 5건" */
    public String summary(boolean offDay) {
      if (invalid > 0) return "채울 수 없습니다 — 입력값을 확인해 주세요";
      StringBuilder sb = new StringBuilder();
      sb.append(offDay ? "정기 휴무 " : "근무 ").append(added).append(offDay ? "일 기록" : "건 추가");
      if (replaced > 0) sb.append(" · 덮어씀 ").append(replaced).append(offDay ? "일" : "건");
      if (skipped > 0) sb.append(" · 건너뜀 ").append(skipped).append(offDay ? "일" : "건");
      if (added == 0 && replaced == 0) sb.append(" (새로 채운 날 없음)");
      return sb.toString();
    }
  }

  private static final class IdGen {
    private final Set<String> used = new HashSet<>();
    private final String prefix;
    private int seq = 1;

    IdGen(String prefix, List<String> existing) {
      this.prefix = prefix;
      if (existing != null) for (String id : existing) if (id != null) used.add(id);
    }

    String next() {
      String id;
      do {
        id = prefix + (seq++);
      } while (!used.add(id));
      return id;
    }
  }

  /**
   * 계획을 하나 검증하고 실제로 데이터를 바꾼다.
   * 기간이 {@link #MAX_DAYS}일을 넘으면 시작일부터 MAX_DAYS일까지만 채운다.
   */
  public static Outcome apply(PayData data, Plan p) {
    Outcome out = new Outcome();
    if (data == null || p == null || p.from == null || p.toInclusive == null) {
      out.invalid = 1;
      return out;
    }
    LocalDate to = p.toInclusive;
    if (to.isBefore(p.from)) {
      out.invalid = 1;
      return out;
    }
    LocalDate cap = p.from.plusDays(MAX_DAYS - 1);
    if (to.isAfter(cap)) to = cap;
    if (p.weekdays == null || p.weekdays.length < 7) {
      out.invalid = 1;
      return out;
    }
    boolean anyDay = false;
    for (int i = 0; i < 7; i++) if (p.weekdays[i]) anyDay = true;
    if (!anyDay) {
      out.invalid = 1;
      return out;
    }
    Workplace w = data.workplace(p.workplaceId);
    if (w == null) {
      out.invalid = 1;
      return out;
    }
    int st = 0, en = 0, br = 0;
    if (!p.offDay) {
      st = Math.max(0, Math.min(1439, p.startMin));
      en = p.endMin;
      // v0.3.3: Plan의 종료 시각은 1..1439(하루 안의 분)만 받는다. 예전에는 2879까지 받아
      // 0시 출근·2879 종료처럼 24시간을 넘는(최대 47시간 59분) 근무를 만들 수 있었다.
      if (en < 1 || en > 1439) {
        out.invalid = 1;
        return out;
      }
      if (en == st) {
        out.invalid = 1;
        return out;
      }
      if (en < st) en += 1440; // 자정 넘김(예: 22:00~02:00)
      if (en > 2879) {
        out.invalid = 1;
        return out;
      }
      int span = en - st;
      if (span > Shift.MAX_SPAN_MINUTES) {
        out.invalid = 1;
        return out;
      }
      br = Math.max(0, Math.min(600, p.breakMinutes));
      if (br >= span) {
        out.invalid = 1;
        return out;
      }
    }
    String memo = p.memo == null ? "" : p.memo.trim();

    IdGen shiftIds = new IdGen("s", data.shiftIds());
    IdGen leaveIds = new IdGen("lv", data.leaveIds());
    for (LocalDate d = p.from; !d.isAfter(to); d = d.plusDays(1)) {
      int weekday = d.getDayOfWeek().getValue() - 1; // 월=0 … 일=6
      if (!p.weekdays[weekday]) continue;
      String iso = d.toString();
      if (p.offDay) {
        if (hasRegularOff(data, p.workplaceId, iso)) {
          out.skipped++;
          continue;
        }
        LeaveEntry e = new LeaveEntry(leaveIds.next(), p.workplaceId, iso, LeaveEntry.KIND_REGULAR);
        if (!memo.isEmpty()) e.memo = memo;
        data.leaves.add(e);
        out.added++;
        continue;
      }
      List<Shift> existing = shiftsOn(data, p.workplaceId, iso);
      if (!existing.isEmpty()) {
        // v0.3.3: 휴가·결근 표시 근무는 휴가 기록이므로 덮어쓰기로도 지우지 않고 건너뛴다.
        if (!p.overwrite || hasProtectedShift(existing)) {
          out.skipped++;
          continue;
        }
        data.shifts.removeAll(existing);
        Shift s = new Shift(shiftIds.next(), p.workplaceId, iso, st, en, br);
        s.specialWork = LeaveBalance.hasOffEntry(data.leaves, iso);
        s.memo = memo;
        data.shifts.add(s);
        out.replaced++;
        continue;
      }
      Shift s = new Shift(shiftIds.next(), p.workplaceId, iso, st, en, br);
      s.specialWork = LeaveBalance.hasOffEntry(data.leaves, iso);
      s.memo = memo;
      data.shifts.add(s);
      out.added++;
    }
    return out;
  }

  /** 계획 기간 안에서 고른 요일에 해당하는 날짜 수(최대 MAX_DAYS일 기준). */
  public static int countDays(Plan p) {
    if (p == null || p.from == null || p.toInclusive == null || p.toInclusive.isBefore(p.from)
        || p.weekdays == null || p.weekdays.length < 7) return 0;
    LocalDate cap = p.from.plusDays(MAX_DAYS - 1);
    LocalDate to = p.toInclusive.isAfter(cap) ? cap : p.toInclusive;
    int n = 0;
    for (LocalDate d = p.from; !d.isAfter(to); d = d.plusDays(1)) {
      int weekday = d.getDayOfWeek().getValue() - 1;
      if (p.weekdays[weekday]) n++;
    }
    return n;
  }

  private static boolean hasRegularOff(PayData data, String workplaceId, String iso) {
    for (LeaveEntry e : data.leaves) {
      if (e == null || !e.isRegularOff()) continue;
      if (workplaceId != null && workplaceId.equals(e.workplaceId) && iso.equals(e.date)) return true;
    }
    return false;
  }

  /** v0.3.3: 덮어쓰면 안 되는 근무(결근·휴가 표시)가 섞여 있는지. */
  private static boolean hasProtectedShift(List<Shift> existing) {
    if (existing == null) return false;
    for (Shift s : existing) {
      if (s != null && (s.absent || s.isLeave())) return true;
    }
    return false;
  }

  private static List<Shift> shiftsOn(PayData data, String workplaceId, String iso) {
    List<Shift> out = new ArrayList<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      if (workplaceId != null && workplaceId.equals(s.workplaceId) && iso.equals(s.date)) out.add(s);
    }
    return out;
  }
}
