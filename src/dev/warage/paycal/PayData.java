// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 앱 데이터 전체(근무지·근무·템플릿) (순수 Java).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.List;

/** PayCal이 기기에 저장하는 전체 데이터. */
public final class PayData {
  public static final String SCHEMA = "paycal.v1";

  public final List<Workplace> workplaces = new ArrayList<>();
  public final List<Shift> shifts = new ArrayList<>();
  public final List<ShiftTemplate> templates = new ArrayList<>();
  /** v0.2.4: 당월 추가 지급·차감 항목(상여금·인센티브·교통비·가불·기타 차감). */
  public final List<PayAdjustment> adjustments = new ArrayList<>();
  /** v0.2.6: 정기 휴무·추가 휴무·유급/무급 휴가 기록. */
  public final List<LeaveEntry> leaves = new ArrayList<>();
  /** v0.2.6: 월별 실제 입금액(예상 급여명세서와 비교). */
  public final List<Payslip.ActualDeposit> deposits = new ArrayList<>();

  public static PayData defaults() {
    PayData d = new PayData();
    Workplace w = new Workplace("w1", "알바 가게", 5, PayRules.MIN_WAGE_2026);
    w.breakMinutes = 0;
    w.fivePlus = false;
    w.weeklyAllowance = true;
    w.taxMode = PayRules.TAX_NONE;
    w.payStartDay = 1;
    d.workplaces.add(w);
    d.templates.addAll(ShiftTemplate.defaults());
    return d;
  }

  public Workplace workplace(String id) {
    for (Workplace w : workplaces) if (w != null && w.id != null && w.id.equals(id)) return w;
    return null;
  }

  public Shift shift(String id) {
    for (Shift s : shifts) if (s != null && s.id != null && s.id.equals(id)) return s;
    return null;
  }

  public ShiftTemplate template(String id) {
    for (ShiftTemplate t : templates) if (t != null && t.id != null && t.id.equals(id)) return t;
    return null;
  }

  /** v0.2.4: id로 추가 지급·차감 항목을 찾는다. 없으면 null. */
  public PayAdjustment adjustment(String id) {
    for (PayAdjustment a : adjustments) if (a != null && a.id != null && a.id.equals(id)) return a;
    return null;
  }

  /** v0.2.6: id로 휴무·휴가 기록을 찾는다. 없으면 null. */
  public LeaveEntry leave(String id) {
    for (LeaveEntry e : leaves) if (e != null && e.id != null && e.id.equals(id)) return e;
    return null;
  }

  /** v0.2.6: 그 날짜(ISO)의 휴무·휴가 기록 목록. */
  public List<LeaveEntry> leavesOn(String dateIso) {
    List<LeaveEntry> out = new ArrayList<>();
    if (dateIso == null) return out;
    for (LeaveEntry e : leaves) if (e != null && dateIso.equals(e.date)) out.add(e);
    return out;
  }

  /** v0.3.9: 겹치지 않는 입금 기록 id(dep1, dep2…). */
  public String newDepositId() {
    java.util.Set<String> used = new java.util.HashSet<>();
    for (Payslip.ActualDeposit d : deposits) if (d != null && d.id != null && !d.id.isEmpty()) used.add(d.id);
    return newId(DepositLedger.ID_PREFIX, used);
  }

  /** v0.2.6: 그 달(yyyy-MM)의 첫 실제 입금 기록. 없으면 null. (v0.3.9 화면·대조는 DepositLedger.summarize 사용) */
  public Payslip.ActualDeposit deposit(String monthKey) {
    String m = PayAdjustment.normalizeMonth(monthKey);
    if (m.isEmpty()) return null;
    for (Payslip.ActualDeposit d : deposits) if (d != null && m.equals(PayAdjustment.normalizeMonth(d.month))) return d;
    return null;
  }

  public PayData copy() {
    PayData d = new PayData();
    for (Workplace w : workplaces) d.workplaces.add(w.copy());
    for (Shift s : shifts) d.shifts.add(s.copy());
    for (ShiftTemplate t : templates) d.templates.add(t.copy());
    for (PayAdjustment a : adjustments) d.adjustments.add(a.copy());
    for (LeaveEntry e : leaves) d.leaves.add(e.copy());
    for (Payslip.ActualDeposit dep : deposits) d.deposits.add(dep.copy());
    return d;
  }

  /**
   * 겹치지 않는 새 id. v0.0.7: 기존 id 목록을 HashSet으로 한 번만 보고 조회한다
   * (예전에는 후보마다 목록 전체를 훑어 s1..s5000처럼 붙어 있는 id에서 O(n²)였다).
   */
  public static String newId(String prefix, java.util.Collection<String> existing) {
    java.util.Set<String> used;
    if (existing instanceof java.util.Set) {
      @SuppressWarnings("unchecked")
      java.util.Set<String> cast = (java.util.Set<String>) existing;
      used = cast;
    } else {
      used = new java.util.HashSet<>();
      if (existing != null) used.addAll(existing);
    }
    int n = 1;
    while (used.contains(prefix + n)) n++;
    return prefix + n;
  }

  public List<String> shiftIds() {
    List<String> out = new ArrayList<>();
    for (Shift s : shifts) out.add(s.id);
    return out;
  }

  public List<String> workplaceIds() {
    List<String> out = new ArrayList<>();
    for (Workplace w : workplaces) out.add(w.id);
    return out;
  }

  public List<String> templateIds() {
    List<String> out = new ArrayList<>();
    for (ShiftTemplate t : templates) out.add(t.id);
    return out;
  }

  /** v0.2.4: 추가 지급·차감 항목 id 목록. */
  public List<String> adjustmentIds() {
    List<String> out = new ArrayList<>();
    for (PayAdjustment a : adjustments) out.add(a.id);
    return out;
  }

  /** v0.2.6: 휴무·휴가 기록 id 목록. */
  public List<String> leaveIds() {
    List<String> out = new ArrayList<>();
    for (LeaveEntry e : leaves) out.add(e.id);
    return out;
  }
}
