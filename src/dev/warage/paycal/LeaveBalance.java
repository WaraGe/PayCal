// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.6 — 정기 휴무 · 추가 휴무 · 유급 휴가 잔여 계산(순수 Java).
package dev.warage.paycal;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 근무지의 연간 유급휴가(기본 15일)·월 고정 휴무일과 기록(LeaveEntry·기존 Shift 휴가)을 맞춰 사용/남음 일수를 계산한다. */
public final class LeaveBalance {
  /** v0.2.6: 연간 유급휴가 기본 일수. */
  public static final double DEFAULT_ANNUAL_PAID_DAYS = 15.0;
  public static final double MAX_ANNUAL_PAID_DAYS = 365.0;

  private LeaveBalance() {}

  /** 연간 유급휴가 일수 정리 — 0~365, 0.5일 단위 반올림. */
  public static double normalizeAnnualDays(double days) {
    if (Double.isNaN(days) || days <= 0) return 0.0;
    double capped = Math.min(MAX_ANNUAL_PAID_DAYS, days);
    return Math.round(capped * 2.0) / 2.0;
  }

  /** 소수 일수 표시 — 15 → "15", 13.5 → "13.5", 0.5 → "0.5". */
  public static String dayLabel(double days) {
    double r = Math.round(days * 2.0) / 2.0;
    if (Math.abs(r - Math.rint(r)) < 1e-9) return String.valueOf((long) Math.rint(r));
    return BigDecimal.valueOf(r).stripTrailingZeros().toPlainString();
  }

  public static final class PaidLeave {
    public double granted;
    public double used;
    public int annualCount;
    public int halfCount;
    public int otherCount;
    public int legacyShiftCount;

    public double remaining() {
      return Math.round((granted - used) * 2.0) / 2.0;
    }

    public boolean overused() {
      return used > granted + 1e-9;
    }

    /** "유급휴가 사용 1.5일 / 잔여 13.5일 (연 15일)". */
    public String line() {
      String s = "유급휴가 사용 " + dayLabel(used) + "일 / 잔여 " + dayLabel(remaining()) + "일 (연 " + dayLabel(granted) + "일)";
      if (overused()) s += " · " + dayLabel(used - granted) + "일 초과";
      return s;
    }
  }

  /** 한 해의 유급휴가 사용 — LeaveEntry(연차·반차·경조사 차감) + 기존 Shift의 연차/반차 휴가 상태를 함께 센다. */
  public static PaidLeave paidLeaveForYear(Workplace w, List<LeaveEntry> entries, List<Shift> shifts, int year) {
    PaidLeave p = new PaidLeave();
    p.granted = w == null ? normalizeAnnualDays(DEFAULT_ANNUAL_PAID_DAYS)
        : normalizeAnnualDays(w.annualPaidLeaveDays);
    String wid = w == null || w.id == null ? "" : w.id;
    if (entries != null) {
      for (LeaveEntry e : entries) {
        if (e == null || !wid.equals(e.workplaceId == null ? "" : e.workplaceId)) continue;
        if (!inYear(e.day(), year)) continue;
        String k = LeaveEntry.normalizeKind(e.kind);
        double d = e.paidLeaveDays();
        if (d > 0) p.used += d;
        if (LeaveEntry.KIND_ANNUAL.equals(k)) p.annualCount++;
        else if (LeaveEntry.KIND_HALF.equals(k)) p.halfCount++;
        else if (LeaveEntry.KIND_OTHER.equals(k) && e.deductPaidLeave) p.otherCount++;
      }
    }
    if (shifts != null) {
      for (Shift s : shifts) {
        if (s == null || !wid.equals(s.workplaceId == null ? "" : s.workplaceId)) continue;
        if (!inYear(s.day(), year)) continue;
        String lt = Shift.normalizeLeave(s.leaveType);
        if (Shift.LEAVE_ANNUAL.equals(lt)) {
          p.used += 1.0;
          p.legacyShiftCount++;
        } else if (Shift.LEAVE_HALF.equals(lt)) {
          p.used += 0.5;
          p.legacyShiftCount++;
        }
      }
    }
    p.used = Math.round(p.used * 2.0) / 2.0;
    return p;
  }

  /** 그 달에 쓴 정기 휴무 일수(근무지 지정 시 그 근무지만). */
  public static int regularOffUsed(List<LeaveEntry> entries, String workplaceId, int year, int month) {
    return countKind(entries, workplaceId, year, month, LeaveEntry.KIND_REGULAR);
  }

  /** 그 달에 쓴 추가 휴무 일수(근무지 지정 시 그 근무지만). */
  public static int extraOffUsed(List<LeaveEntry> entries, String workplaceId, int year, int month) {
    return countKind(entries, workplaceId, year, month, LeaveEntry.KIND_EXTRA);
  }

  /** 그 달에 쓴 유급 휴가 일수(연차 1 + 반차 0.5 + 경조사·병가 차감 1). */
  public static double paidLeaveUsedInMonth(List<LeaveEntry> entries, String workplaceId, int year, int month) {
    double used = 0;
    if (entries == null) return 0;
    for (LeaveEntry e : entries) {
      if (e == null) continue;
      if (workplaceId != null && !workplaceId.isEmpty()
          && !workplaceId.equals(e.workplaceId == null ? "" : e.workplaceId)) continue;
      if (!inMonth(e.day(), year, month)) continue;
      used += e.paidLeaveDays();
    }
    return Math.round(used * 2.0) / 2.0;
  }

  private static int countKind(List<LeaveEntry> entries, String workplaceId, int year, int month, String kind) {
    if (entries == null) return 0;
    int n = 0;
    for (LeaveEntry e : entries) {
      if (e == null) continue;
      if (workplaceId != null && !workplaceId.isEmpty()
          && !workplaceId.equals(e.workplaceId == null ? "" : e.workplaceId)) continue;
      if (!kind.equals(LeaveEntry.normalizeKind(e.kind))) continue;
      if (inMonth(e.day(), year, month)) n++;
    }
    return n;
  }

  /**
   * v0.3.4: 달력 탭 한 줄 요약용 — "고정 휴무 6일 중 2일 사용 (잔여 4일)" / "고정 휴무 6일 중 7일 사용 (1일 초과)".
   * 고정 휴무일이 0인 근무지(시급제 등)는 빈 문자열.
   */
  public static String regularOffSummary(Workplace w, int used) {
    int monthly = w == null ? 0 : PayRules.normalizeOffDays(w.monthlyOffDays);
    if (monthly <= 0) return "";
    int u = Math.max(0, used);
    int left = monthly - u;
    String tail = left < 0 ? (-left) + "일 초과" : "잔여 " + left + "일";
    return "고정 휴무 " + monthly + "일 중 " + u + "일 사용 (" + tail + ")";
  }

  /**
   * v0.3.4: 달력 탭 한 줄 요약용 연차 잔여 — "연차 14.5일 남음 (연 15일)" /
   * "연차 1.5일 초과 사용 (연 15일)". 유급휴가가 0일이면 빈 문자열.
   */
  public static String paidLeaveSummary(PaidLeave p) {
    if (p == null || p.granted <= 0) return "";
    double rem = p.remaining();
    if (rem < 0) return "연차 " + dayLabel(-rem) + "일 초과 사용 (연 " + dayLabel(p.granted) + "일)";
    return "연차 " + dayLabel(rem) + "일 남음 (연 " + dayLabel(p.granted) + "일)";
  }

  /** "정기 휴무 1/4일 (남음 3일)" — 한 달 고정 휴무가 0이면 "정기 휴무 1일". 넘기면 "· 2일 초과" 경고. */
  public static String regularOffLine(Workplace w, int used) {
    int monthly = w == null ? 0 : PayRules.normalizeOffDays(w.monthlyOffDays);
    int u = Math.max(0, used);
    if (monthly <= 0) return "정기 휴무 " + u + "일";
    int left = monthly - u;
    if (left < 0) return "정기 휴무 " + u + "/" + monthly + "일 (" + (-left) + "일 초과)";
    return "정기 휴무 " + u + "/" + monthly + "일 (남음 " + left + "일)";
  }

  /** 날짜 하루의 휴무·휴가 태그 — 겹치면 최대 2개, 같은 태그는 한 번만. */
  public static String cellTags(List<LeaveEntry> dayEntries) {
    if (dayEntries == null || dayEntries.isEmpty()) return "";
    List<String> tags = new ArrayList<>();
    for (LeaveEntry e : dayEntries) {
      if (e == null) continue;
      String t = e.cellTag();
      if (!tags.contains(t)) tags.add(t);
      if (tags.size() >= 2) break;
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < tags.size(); i++) {
      if (i > 0) sb.append(' ');
      sb.append(tags.get(i));
    }
    return sb.toString();
  }

  /** 휴무(정기·추가) 기록이 있는 날인지 — 근무를 넣으면 특근으로 표시한다. */
  public static boolean hasOffEntry(List<LeaveEntry> entries, String dateIso) {
    if (entries == null || dateIso == null) return false;
    for (LeaveEntry e : entries) {
      if (e != null && e.isOffDay() && dateIso.equals(e.date)) return true;
    }
    return false;
  }

  private static boolean inYear(java.time.LocalDate d, int year) {
    return d != null && d.getYear() == year;
  }

  private static boolean inMonth(java.time.LocalDate d, int year, int month) {
    return d != null && d.getYear() == year && d.getMonthValue() == month;
  }
}
