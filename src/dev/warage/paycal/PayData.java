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

  public PayData copy() {
    PayData d = new PayData();
    for (Workplace w : workplaces) d.workplaces.add(w.copy());
    for (Shift s : shifts) d.shifts.add(s.copy());
    for (ShiftTemplate t : templates) d.templates.add(t.copy());
    return d;
  }

  /** 겹치지 않는 새 id. */
  public static String newId(String prefix, java.util.Collection<String> existing) {
    int n = 1;
    while (true) {
      String id = prefix + n;
      boolean clash = false;
      if (existing != null) for (String e : existing) if (id.equals(e)) { clash = true; break; }
      if (!clash) return id;
      n++;
    }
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
}
