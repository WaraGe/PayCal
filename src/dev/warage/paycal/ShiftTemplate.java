// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 자주 쓰는 근무 템플릿(원탭 등록) (순수 Java).
package dev.warage.paycal;

/** 자주 쓰는 근무 시간대(예: 오픈 09:00~15:00, 마감 17:00~23:00). */
public final class ShiftTemplate {
  public String id;
  public String name;
  /** null/빈 문자열이면 모든 근무지에 쓸 수 있고, 지정되면 그 근무지에만 보인다. */
  public String workplaceId;
  public int startMin;
  public int endMin;
  public int breakMinutes;

  public ShiftTemplate() {
    this.id = "";
    this.name = "";
    this.workplaceId = "";
    this.startMin = 9 * 60;
    this.endMin = 15 * 60;
    this.breakMinutes = 0;
  }

  public ShiftTemplate(String id, String name, String workplaceId, int startMin, int endMin, int breakMinutes) {
    this();
    this.id = id;
    this.name = name;
    this.workplaceId = workplaceId == null ? "" : workplaceId;
    this.startMin = startMin;
    this.endMin = endMin;
    this.breakMinutes = breakMinutes;
  }

  public ShiftTemplate copy() {
    return new ShiftTemplate(id, name, workplaceId, startMin, endMin, breakMinutes);
  }

  public String timeLabel() {
    int end = endMin >= 1440 ? endMin : (endMin <= startMin ? endMin + 1440 : endMin);
    return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(end);
  }

  public Shift toShift(String shiftId, String date, String workplaceIdOverride, int defaultBreak) {
    Shift s = new Shift(shiftId, workplaceIdOverride != null && !workplaceIdOverride.isEmpty() ? workplaceIdOverride : workplaceId,
        date, startMin, endMin, breakMinutes > 0 ? breakMinutes : defaultBreak);
    return s;
  }

  /** 처음 설치할 때 들어 있는 기본 템플릿. */
  public static java.util.List<ShiftTemplate> defaults() {
    java.util.ArrayList<ShiftTemplate> out = new java.util.ArrayList<>();
    out.add(new ShiftTemplate("tpl-open", "오픈 09:00~15:00", "", 9 * 60, 15 * 60, 0));
    out.add(new ShiftTemplate("tpl-close", "마감 17:00~23:00", "", 17 * 60, 23 * 60, 0));
    return out;
  }
}
