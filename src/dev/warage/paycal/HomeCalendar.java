// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.3 — 홈(달력) 탭의 "꽉 찬 메인 캘린더" 문구·원탭 기록 로직 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * v0.4.3 홈(캘린더) 탭 — 살아 있는 달력 칸의 짧은 태그(예: {@code 16-22} · {@code 연+2} · {@code 휴무})와
 * 달력 아래 「선택한 날 요약 + 원탭 빠른 기록 바」의 문구·동작을 한곳에 모은 순수 Java 로직이다.
 *
 * <p>원탭 기록은 모두 기존 데이터 규칙을 그대로 따른다.
 * <ul>
 *   <li><b>정상</b>: 그 날에 근무가 없으면 정상 근무 한 건을 추가한다. 정직원(월급제)은 기본 출퇴근 시간
 *       창(예: 16:00~22:00)을, 그 밖에는 그 근무지의 가장 최근 근무 시간을 쓰고, 기록이 없으면 09:00~15:00를 쓴다.
 *       휴무 기록이 있는 날에 추가하면 기존 편집 창과 같은 규칙으로 특근({@code specialWork})으로 표시한다.</li>
 *   <li><b>연장 +</b>: 그 날 근무의 종료 시각을 2시간({@link #OVERTIME_STEP_MINUTES}) 뒤로 늘린다.
 *       근무가 없으면 정상 근무를 만든 뒤 2시간 늘린다. 24시간 상한을 넘기면 추가하지 않는다.</li>
 *   <li><b>휴무</b>: 그 날에 정기 휴무({@link LeaveEntry#KIND_REGULAR})를 기록한다. 근무가 있으면 기존 규칙대로
 *       특근으로 표시한다. 이미 휴무·휴가가 있으면 덮어쓰지 않고 안내만 돌려준다.</li>
 * </ul>
 */
public final class HomeCalendar {
  private HomeCalendar() {}

  /** v0.4.3 「연장 +」 원탭 한 번이 늘리는 시간(분) — 2시간. */
  public static final int OVERTIME_STEP_MINUTES = 120;
  /** 정상 근무 기본 시작 시각(09:00). */
  public static final int DEFAULT_START_MIN = 9 * 60;
  /** 정상 근무 기본 종료 시각(15:00). */
  public static final int DEFAULT_END_MIN = 15 * 60;

  // ---------------------------------------------------------------- month band

  /**
   * v0.4.3 상단 컴팩트 월 예상 실수령액 요약 띠 문구 — 예: {@code 2,619,527원 · 근무 18일 · 연장 50h}.
   * 기록이 없으면 {@code 0원 · 아직 근무 기록 없음}.
   */
  public static String payBand(long net, int workedDays, int overtimeMinutes) {
    long amount = Math.max(0L, net);
    StringBuilder sb = new StringBuilder();
    sb.append(PayRules.won(amount)).append("원");
    if (workedDays <= 0 && amount == 0L) return sb.append(" · 아직 근무 기록 없음").toString();
    sb.append(" · 근무 ").append(Math.max(0, workedDays)).append("일");
    if (overtimeMinutes > 0) sb.append(" · 연장 ").append(PayRules.hoursShort(overtimeMinutes));
    return sb.toString();
  }

  /**
   * v0.4.5 홈 월 요약 띠의 1줄 컴팩트 요약 — 기존 계산을 그대로 재사용한다:
   * 전월 대비({@link MonthCompare}), 목표 달성률({@link GoalProgress}), 급여일 D-day({@link PaydayCountdown}).
   *
   * <p>예: {@code 전월 +124,500원 (+6.4%) · 목표 72% · 급여일 D-5}. 직전 달 기록이 없으면 전월 항목을,
   * 목표가 없으면 목표 항목을, 급여일이 설정되지 않았으면 D-day 항목을 빼고, 모두 없으면 빈 문자열이다.
   * 목표를 달성했으면 {@code 목표 103% 달성}, 오늘이 지급일이면 {@code 급여일!}로 적는다.
   */
  public static String monthStrip(PayCalculator.Result previous, PayCalculator.Result current,
      long goal, PaydayCountdown payday) {
    StringBuilder sb = new StringBuilder();
    // v0.5.2: 전월 항목 문구는 MonthCompare.shortLine 한 곳에서 만든다(위젯 전월 대비 한 줄과 같은 규칙).
    MonthCompare.Summary mc = MonthCompare.of(previous, current);
    sb.append(MonthCompare.shortLine(mc));
    GoalProgress gp = GoalProgress.of(goal, current == null ? 0L : current.net);
    if (gp.hasGoal()) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append("목표 ").append(gp.percent()).append('%');
      if (gp.reached()) sb.append(" 달성");
    }
    if (payday != null) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append(payday.daysUntil == 0 ? "급여일!" : "급여일 " + payday.badgeLabel());
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- calendar cell tags

  /** 시각을 달력 칸용 짧은 시 표기로 — 정시는 {@code 16}, 반시각은 {@code 9:30}, 자정 넘김은 0~23시로 접는다. */
  static String shortHour(int minutes) {
    int m = ((minutes % 1440) + 1440) % 1440;
    int h = m / 60;
    int mm = m % 60;
    if (mm == 0) return String.valueOf(h);
    return h + ":" + (mm < 10 ? "0" : "") + mm;
  }

  /** v0.4.3 달력 칸 짧은 시간 태그 — {@code 16-22} · {@code 9-15} · {@code 16-24}(자정) · 반시각 {@code 9:30-18}. */
  public static String timeTag(Shift s) {
    if (s == null) return "";
    if (s.endMin == s.startMin) return "";
    int end = s.endMin;
    if (end < s.startMin) end += 1440;
    String endLabel = end == 1440 ? "24" : shortHour(end);
    return shortHour(s.startMin) + "-" + endLabel;
  }

  /** v0.4.3 달력 칸 연장 태그 — {@code 연+2} · {@code 연+1.5} (30분 단위는 소수 한 자리). */
  public static String overtimeTag(int overtimeMinutes) {
    if (overtimeMinutes <= 0) return "";
    double h = Math.round(overtimeMinutes / 60.0 * 10.0) / 10.0;
    String s = h == Math.rint(h) ? String.valueOf((long) h) : String.valueOf(h);
    return "연+" + s;
  }

  /** v0.4.3 달력 칸 휴무·휴가 짧은 태그 — 휴무 / 휴무+ / 연차 / 반차 / 유급 / 무급. */
  public static String leaveTag(LeaveEntry e) {
    if (e == null) return "";
    String k = LeaveEntry.normalizeKind(e.kind);
    if (LeaveEntry.KIND_REGULAR.equals(k)) return "휴무";
    if (LeaveEntry.KIND_EXTRA.equals(k)) return "휴무+";
    if (LeaveEntry.KIND_ANNUAL.equals(k)) return "연차";
    if (LeaveEntry.KIND_HALF.equals(k)) return "반차";
    if (LeaveEntry.KIND_OTHER.equals(k)) return "유급";
    return "무급";
  }

  /** 달력 칸 첫 번째(주) 태그 — 근무 시간태그 · 휴가 · 결근 · 휴무/휴가 기록 · 공휴일 이름 순. 없으면 "". */
  public static String cellTag(CalendarGrid.Cell cell) {
    if (cell == null || !cell.inMonth) return "";
    Shift work = firstWorkingShift(cell.shifts);
    if (work != null) return timeTag(work);
    Shift leave = firstLeaveShift(cell.shifts);
    if (leave != null) return leave.leaveShortLabel();
    if (cell.absentCount > 0) return "결근";
    if (!cell.leaves.isEmpty()) return leaveTag(cell.leaves.get(0));
    if (cell.holidayName != null && !cell.holidayName.isEmpty()) return cell.holidayName;
    return "";
  }

  /**
   * v0.4.6: 달력 칸 글자 수 맞춤 — 예산 글자 수를 넘으면 뒤를 {@code …}로 줄인다(예: 360dp 좁은 칸의
   * {@code 연+12.5} → {@code 연+1…}). maxChars가 0 이하이면 그대로 둔다.
   */
  public static String fitCellText(String text, int maxChars) {
    if (text == null) return "";
    if (maxChars <= 0 || text.length() <= maxChars) return text;
    if (maxChars == 1) return "…";
    return text.substring(0, maxChars - 1) + "…";
  }

  /**
   * v0.4.6: 달력 칸 예상 금액 표기 — 기본은 {@link PayRules#manwon(long)} 그대로(예: {@code 12.5만}),
   * 360dp 좁은 화면에서 글자 예산·maxChars를 넘으면 소수점을 버리고(예: {@code 12만}), 그래도 길면
   * 억 단위(예: {@code 1.2억}), 마지막으로 {@code …}로 줄인다. maxChars가 0 이하이면 기본 표기다.
   */
  public static String cellPayLabel(long pay, int maxChars) {
    if (pay <= 0L) return "";
    String full = PayRules.manwon(pay);
    if (maxChars <= 0 || full.length() <= maxChars) return full;
    double man = pay / 10000.0;
    long whole = Math.round(man);
    if (whole >= 1L) {
      String s = whole + "만";
      if (s.length() <= maxChars) return s;
    }
    if (pay >= 100_000_000L) {
      java.math.BigDecimal eok = java.math.BigDecimal.valueOf(Math.round(pay / 10_000_000.0)).movePointLeft(1);
      String s = eok.stripTrailingZeros().toPlainString() + "억";
      if (s.length() <= maxChars) return s;
    }
    return fitCellText(full, maxChars);
  }

  /** 달력 칸 두 번째 태그 — 연장 {@code 연+2} 또는 특근 {@code 특근}. 근무가 없으면 "". */
  public static String extraTag(CalendarGrid.Cell cell) {
    if (cell == null || !cell.inMonth) return "";
    if (firstWorkingShift(cell.shifts) == null) return "";
    if (cell.overtimeMinutes > 0) return overtimeTag(cell.overtimeMinutes);
    for (Shift s : cell.shifts) {
      if (s != null && s.specialWork && !s.absent && !s.isLeave()) return "특근";
    }
    return "";
  }

  /** 그날 첫 번째 실제 근무(결근·휴가 아님) — 시작 시각 순. 없으면 null. */
  public static Shift firstWorkingShift(List<Shift> dayShifts) {
    if (dayShifts == null) return null;
    Shift best = null;
    for (Shift s : dayShifts) {
      if (s == null || s.absent || s.isLeave()) continue;
      if (best == null || s.startMin < best.startMin) best = s;
    }
    return best;
  }

  /** 그날 첫 번째 휴가 근무(연차·반차·무급) — 없으면 null. */
  public static Shift firstLeaveShift(List<Shift> dayShifts) {
    if (dayShifts == null) return null;
    for (Shift s : dayShifts) if (s != null && s.isLeave()) return s;
    return null;
  }

  // ---------------------------------------------------------------- selected-day summary

  /** v0.4.3 달력 아래 선택한 날 요약 한 벌 — 제목·설명·금액·접근성 문장. */
  public static final class DayView {
    public String title = "";
    public String detail = "";
    public String amount = "";
    public String a11y = "";
  }

  /** 선택한 날짜의 상태와 예상 금액을 요약한다(목록은 화면에 보이는 근무지·근무 필터 그대로). */
  public static DayView dayView(LocalDate date, List<Workplace> workplaces, List<Shift> shifts,
      List<LeaveEntry> leaves) {
    DayView v = new DayView();
    if (date == null) return v;
    String[] wd = {"월", "화", "수", "목", "금", "토", "일"};
    StringBuilder title = new StringBuilder();
    title.append(date.getMonthValue()).append("월 ").append(date.getDayOfMonth()).append("일 (")
        .append(wd[date.getDayOfWeek().getValue() - 1]).append(")");
    Holiday.Day h = Holiday.find(date);
    if (h != null) title.append(" · ").append(h.shortLabel());
    v.title = title.toString();

    String iso = date.toString();
    List<Shift> dayShifts = new ArrayList<>();
    if (shifts != null) {
      for (Shift s : shifts) if (s != null && iso.equals(s.date)) dayShifts.add(s);
    }
    List<LeaveEntry> dayLeaves = new ArrayList<>();
    if (leaves != null) {
      for (LeaveEntry e : leaves) if (e != null && iso.equals(e.date)) dayLeaves.add(e);
    }

    if (dayShifts.isEmpty() && dayLeaves.isEmpty()) {
      v.detail = "기록 없음 · 아래 버튼으로 바로 기록하세요";
      v.amount = "";
      v.a11y = v.title + ", 기록 없음";
      return v;
    }

    List<Shift> work = new ArrayList<>();
    Shift leaveShift = null;
    int absent = 0;
    int worked = 0;
    boolean special = false;
    for (Shift s : dayShifts) {
      if (s.absent) { absent++; continue; }
      if (s.isLeave()) { if (leaveShift == null) leaveShift = s; continue; }
      work.add(s);
      worked += s.workedMinutes();
      if (s.specialWork) special = true;
    }
    Shift firstWork = firstWorkingShift(work);

    if (firstWork != null) {
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, date, date.plusDays(1), null, null, null);
      PayCalculator.DaySummary ds = r == null ? null : r.day(date);
      int ot = ds == null ? 0 : ds.overtimeMinutes;
      int night = ds == null ? 0 : ds.nightMinutes;
      long pay = ds == null ? 0L : ds.pay;
      Workplace fw = null;
      if (workplaces != null) {
        for (Workplace w : workplaces) {
          if (w != null && w.id != null && w.id.equals(firstWork.workplaceId)) { fw = w; break; }
        }
      }
      StringBuilder d = new StringBuilder();
      if (work.size() == 1) {
        d.append(firstWork.timeLabel()).append(" · ").append(PayRules.hoursLabel(firstWork.workedMinutes()));
      } else {
        d.append("근무 ").append(work.size()).append("건 · ").append(PayRules.hoursLabel(worked))
            .append(" · ").append(firstWork.timeLabel()).append(" 외");
      }
      if (ot > 0) d.append(" · 연장 ").append(PayRules.hoursLabel(ot));
      if (special) d.append(" · 특근");
      if (night > 0) d.append(" · 야간 ").append(PayRules.hoursLabel(night));
      if (h != null) d.append(" · 공휴일");
      v.detail = d.toString();
      boolean salaried = fw != null && fw.isSalaried();
      if (salaried) {
        v.amount = pay > 0 ? "+" + PayRules.won(pay) + "원" : "기본급";
      } else {
        v.amount = pay > 0 ? PayRules.won(pay) + "원" : "";
      }
      v.a11y = v.title + ", " + v.detail
          + (v.amount.isEmpty() ? "" : ", " + ("기본급".equals(v.amount) ? "월 기본급 포함" : v.amount));
      return v;
    }

    if (leaveShift != null) {
      if (leaveShift.isPaidLeave()) {
        v.detail = leaveShift.leaveLabel() + " · 유급 " + PayRules.hoursLabel(leaveShift.leavePaidMinutes());
      } else {
        v.detail = leaveShift.leaveLabel() + " · 무급";
      }
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, date, date.plusDays(1), null, null, null);
      PayCalculator.DaySummary ds = r == null ? null : r.day(date);
      long pay = ds == null ? 0L : ds.pay;
      v.amount = pay > 0 ? PayRules.won(pay) + "원" : "";
      v.a11y = v.title + ", " + v.detail;
      return v;
    }

    if (absent > 0) {
      v.detail = "결근 · 주휴수당 제외";
      v.a11y = v.title + ", " + v.detail;
      return v;
    }

    LeaveEntry le = dayLeaves.get(0);
    StringBuilder d = new StringBuilder(le.kindLabel());
    if (le.reason != null && !le.reason.isEmpty()) d.append(" · ").append(le.reason);
    d.append(" · 근무 없음");
    v.detail = d.toString();
    v.a11y = v.title + ", " + v.detail;
    return v;
  }

  // ---------------------------------------------------------------- one-tap quick record

  /**
   * v0.4.4: 원탭 기록 되돌리기 정보 — 방금 바꾼 것만 정확히 이전 상태로 되돌린다.
   * 추가한 근무·휴무는 지우고, 종료 시각을 늘린 근무는 이전 종료·휴게·특근 표시로 되살린다.
   * (Shifty·CareShiftER·ShiftPay 등 근무 달력 앱의 「두 번 누르기 + 바로 되돌리기」 벤치마크)
   */
  public static final class Undo {
    /** 되돌릴 기록 종류 — "정상 근무 추가" / "연장 +2시간" / "휴무 기록". */
    public String label = "";
    /** v0.4.8: [되돌리기] 뒤 안내 문장을 따로 정할 때(예: "지난주 복사를 되돌렸습니다"). 비면 label로 만든다. */
    public String doneText = "";
    /** 새로 추가한 근무 id — 되돌리면 지운다. */
    public String addedShiftId = "";
    /**
     * v0.4.8: 지난주 복사처럼 한 번에 여러 근무를 추가했을 때의 스냅샷 — 각 근무가 복사 직후 값
     * 그대로일 때만 지운다(그 뒤 편집된 근무는 남긴다).
     */
    public final List<AddedShift> addedShifts = new ArrayList<>();
    /** 새로 추가한 휴무 id — 되돌리면 지운다. */
    public String addedLeaveId = "";
    /** 종료 시각·휴게·특근 표시를 바꾼 기존 근무 id — 되돌리면 아래 이전 값을 되살린다. */
    public String changedShiftId = "";
    public int prevEndMin;
    public int prevBreakMinutes;
    public boolean prevSpecialWork;
    /** addOff가 특근 표시로 바꾼 기존 근무 id — 되돌리면 specialWork만 되돌린다. */
    public final List<String> markedShiftIds = new ArrayList<>();
    /**
     * v0.4.6: 원탭 기록이 만들어 놓은 결과 상태(시작·종료·휴게·특근). [되돌리기]를 누를 때 근무가
     * 그 뒤에 다른 경로로 바뀌었으면(예: 빠른 연속 입력·편집) 엉뚱한 값을 덮어쓰지 않고 거절한다.
     */
    public boolean hasNewState;
    public int newStartMin;
    public int newEndMin;
    public int newBreakMinutes;
    public boolean newSpecialWork;

    /**
     * v0.4.9: 복사 되돌리기 뒤 [다시 복사] 재시도에 쓸 원본 날짜(ISO). 비어 있으면 재시도 버튼을 띄우지 않는다.
     */
    public String retryDate = "";
    /**
     * v0.4.9: 재시도 종류 — {@link #RETRY_LAST_WEEK}이면 「지난주 복사」(같은 요일 7일 전), {@code 0…6}(월…일)이면
     * 선택한 날 근무를 이번 주 그 요일로 복사, {@link #RETRY_WEEKDAYS}이면 이번 주 여러 요일({@link #retryMask})로
     * 한 번에 복사. 범위 밖 값은 재시도 불가로 본다.
     */
    public int retryWeekday = -1;
    /** v0.5.0: {@link #RETRY_WEEKDAYS} 재시도가 복사할 요일 비트 마스크(0=월 … 6=일). */
    public int retryMask = 0;

    /** v0.4.8: 한 번에 추가한(지난주 복사) 근무 하나의 복사 직후 스냅샷. */
    public static final class AddedShift {
      public final String id;
      public final int startMin;
      public final int endMin;
      public final int breakMinutes;
      public final boolean specialWork;
      public final boolean absent;

      AddedShift(Shift s) {
        this.id = s.id == null ? "" : s.id;
        this.startMin = s.startMin;
        this.endMin = s.endMin;
        this.breakMinutes = s.breakMinutes;
        this.specialWork = s.specialWork;
        this.absent = s.absent;
      }
    }

    public boolean canUndo() {
      return !addedShiftId.isEmpty() || !addedLeaveId.isEmpty() || !changedShiftId.isEmpty()
          || !addedShifts.isEmpty();
    }
  }

  /** v0.4.8: 지난주 복사 되돌리기의 기록 이름. */
  public static final String COPY_LAST_WEEK_LABEL = "지난주 복사";
  /** v0.4.9: [다시 복사] 종류 — 지난주 같은 요일 복사. */
  public static final int RETRY_LAST_WEEK = -1;
  /** v0.5.0: [다시 복사] 종류 — 이번 주 여러 요일(월~금 등) 한 번에 복사. */
  public static final int RETRY_WEEKDAYS = -2;

  /**
   * v0.4.8: 지난주 복사가 추가한 근무 id 목록으로 한 번에 되돌릴 Undo 스냅샷을 만든다. 복사 직후의
   * 시작·종료·휴게·특근·결근 값을 그대로 담고, 그 뒤 바뀐 근무는 [되돌리기]가 건드리지 않는다.
   */
  public static Undo copyLastWeekUndo(PayData data, List<String> copiedIds) {
    Undo undo = new Undo();
    undo.label = COPY_LAST_WEEK_LABEL;
    undo.doneText = "지난주 복사를 되돌렸습니다";
    if (data == null || copiedIds == null) return undo;
    for (String id : copiedIds) {
      if (id == null || id.isEmpty()) continue;
      Shift s = data.shift(id);
      if (s != null) undo.addedShifts.add(new Undo.AddedShift(s));
    }
    return undo;
  }

  /**
   * v0.4.9: 지난주 복사 되돌리기 + 되돌린 뒤 [다시 복사] 재시도에 쓸 원본 날짜(ISO)를 함께 담는다.
   */
  public static Undo copyLastWeekUndo(PayData data, List<String> copiedIds, String dateIso) {
    Undo undo = copyLastWeekUndo(data, copiedIds);
    undo.retryDate = dateIso == null ? "" : dateIso.trim();
    undo.retryWeekday = -1;
    return undo;
  }

  /** v0.4.9: 같은 주 다른 요일로 복사한 근무의 되돌리기 + [다시 복사] 재시도 정보. */
  public static Undo copyWeekdayUndo(PayData data, List<String> copiedIds, String sourceDateIso, int weekdayMon0) {
    Undo undo = copyLastWeekUndo(data, copiedIds);
    undo.label = "요일 반복 복사";
    undo.doneText = "요일 복사를 되돌렸습니다";
    String date = sourceDateIso == null ? "" : sourceDateIso.trim();
    LocalDate src = isoDate(date);
    // v0.5.0 감사: 잘못된 요일(-1·7 등)은 재시도를 끈다 — 예전에는 -1이 되어 [다시 복사]가
    // 엉뚱하게 「지난주 복사」를 실행했다.
    // v0.5.1 감사: 원본 날짜가 ISO 날짜가 아니거나 대상 요일이 원본과 같은 요일이면 재시도를 끈다 —
    // 예전에는 [다시 복사]가 떴지만 재시도가 아무 일도 없거나 "같은 요일" 안내로 끝날 뿐이었다.
    if (src != null && weekdayMon0 >= 0 && weekdayMon0 <= 6
        && weekdayMon0 != src.getDayOfWeek().getValue() - 1) {
      undo.retryWeekday = weekdayMon0;
      undo.retryDate = date;
    } else {
      undo.retryWeekday = RETRY_LAST_WEEK;
      undo.retryDate = "";
    }
    return undo;
  }

  /** v0.5.1: source가 속한 주에서 mask와 같은 요일이 아닌 다른 요일이 하나라도 켜져 있는지. */
  public static boolean maskHasOtherWeekday(LocalDate source, int mask) {
    if (source == null) return false;
    int src = source.getDayOfWeek().getValue() - 1;
    for (int wd = 0; wd < 7; wd++) {
      if (wd != src && (mask & (1 << wd)) != 0) return true;
    }
    return false;
  }

  /** v0.5.1: ISO yyyy-MM-dd 문자열을 날짜로 — 형식이 틀리거나 범위 밖(2026-02-30 등)이면 null. */
  private static LocalDate isoDate(String raw) {
    if (raw == null || !Shift.isIsoDate(raw)) return null;
    try {
      return LocalDate.parse(raw);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * v0.5.0: 「월~금」 한 번에 복사한 근무들의 되돌리기 + [다시 복사](같은 요일 비트 마스크로 다시 복사).
   * mask에 유효한 요일이 없거나 원본 날짜가 ISO 날짜가 아니면, 또는 mask에 원본과 다른 요일이
   * 하나도 없으면 재시도 날짜를 비워 [다시 복사]를 띄우지 않는다.
   */
  public static Undo copyWeekdaysUndo(PayData data, List<String> copiedIds, String sourceDateIso, int mask) {
    Undo undo = copyLastWeekUndo(data, copiedIds);
    int cleanMask = mask & 0x7F;
    undo.label = "요일 반복 복사";
    undo.doneText = "요일 복사를 되돌렸습니다";
    undo.retryWeekday = RETRY_WEEKDAYS;
    undo.retryMask = cleanMask;
    String date = sourceDateIso == null ? "" : sourceDateIso.trim();
    LocalDate src = isoDate(date);
    // v0.5.1 감사: 잘못된 날짜·원본 요일만 켜진 mask(예: 화요일 원본에 화요일만)는 재시도를 끈다.
    undo.retryDate = (src != null && maskHasOtherWeekday(src, cleanMask)) ? date : "";
    return undo;
  }

  /**
   * v0.4.9: 되돌리기 뒤 [다시 복사] 재시도가 가능한지 — 원본 날짜가 있고 재시도 종류가 올바를 때만 참.
   * v0.5.1: 재시도 종류(지난주 -1·요일 0..6·여러 요일 -2는 mask 1개 이상)까지 확인해 손상된
   * Undo가 엉뚱한 재시도를 실행하지 않게 한다.
   */
  public static boolean hasCopyRetry(Undo undo) {
    if (undo == null || undo.retryDate == null || undo.retryDate.isEmpty()) return false;
    if (undo.retryWeekday == RETRY_WEEKDAYS) return (undo.retryMask & 0x7F) != 0;
    if (undo.retryWeekday == RETRY_LAST_WEEK) return true;
    return undo.retryWeekday >= 0 && undo.retryWeekday <= 6;
  }

  /** 원탭 기록 결과 — 성공 여부와 토스트 문구, 되돌리기 정보. */
  public static final class QuickResult {
    public final boolean ok;
    public final String message;
    public final Shift shift;
    public final LeaveEntry leave;
    /** v0.4.4: 성공한 원탭 기록만 되돌리기 정보를 가진다(실패는 null). */
    public final Undo undo;

    QuickResult(boolean ok, String message, Shift shift, LeaveEntry leave) {
      this(ok, message, shift, leave, null);
    }

    QuickResult(boolean ok, String message, Shift shift, LeaveEntry leave, Undo undo) {
      this.ok = ok;
      this.message = message == null ? "" : message;
      this.shift = shift;
      this.leave = leave;
      this.undo = ok ? undo : null;
    }
  }

  /**
   * v0.4.4: 방금 원탭 기록한 내용을 되돌린다. 추가한 근무·휴무는 지우고, 바꾼 근무는 이전 종료·휴게·
   * 특근 표시로 되살린다. 되돌릴 기록이 이미 없으면 건드리지 않고 false를 돌려준다.
   */
  public static boolean undo(PayData data, Undo undo) {
    if (data == null || undo == null || !undo.canUndo()) return false;
    // v0.4.9 감사: 경합 보호 검사를 모두 마친 뒤에 하나도 바꾼다 — 예전에는 addedShiftId를 먼저 지운 뒤
    // addedShifts의 경합을 보다가 false를 돌려줘 일부만 되돌아간 상태가 남을 수 있었다(경로가 겹치는
    // 합성 Undo에서 실제로 발생). 하나라도 바뀌었으면 아무것도 건드리지 않고 false.
    if (!undo.addedShiftId.isEmpty() && undo.hasNewState) {
      for (int i = data.shifts.size() - 1; i >= 0; i--) {
        Shift s = data.shifts.get(i);
        // v0.6.4 감사: addedShifts와 같이 특근 표시 변화도 경합으로 봅니다 — [휴무]가 특근 표시를 켠 뒤
        // 위젯 되돌리기가 그 근무를 통째로 지우지 않게 합니다.
        if (s != null && undo.addedShiftId.equals(s.id)
            && (s.startMin != undo.newStartMin || s.endMin != undo.newEndMin
                || s.breakMinutes != undo.newBreakMinutes || s.specialWork != undo.newSpecialWork)) {
          return false;
        }
      }
    }
    if (!undo.addedShifts.isEmpty()) {
      for (int k = 0; k < undo.addedShifts.size(); k++) {
        Undo.AddedShift a = undo.addedShifts.get(k);
        if (a == null || a.id.isEmpty()) continue;
        Shift s = data.shift(a.id);
        if (s == null) continue;
        if (s.startMin != a.startMin || s.endMin != a.endMin || s.breakMinutes != a.breakMinutes
            || s.specialWork != a.specialWork || s.absent != a.absent) {
          return false;
        }
      }
    }
    if (!undo.changedShiftId.isEmpty() && undo.hasNewState) {
      Shift s = data.shift(undo.changedShiftId);
      if (s != null && (s.endMin != undo.newEndMin || s.breakMinutes != undo.newBreakMinutes
          || s.specialWork != undo.newSpecialWork)) {
        return false;
      }
    }
    boolean changed = false;
    if (!undo.addedShiftId.isEmpty()) {
      for (int i = data.shifts.size() - 1; i >= 0; i--) {
        Shift s = data.shifts.get(i);
        if (s != null && undo.addedShiftId.equals(s.id)) {
          data.shifts.remove(i);
          changed = true;
        }
      }
    }
    // v0.4.8: 지난주 복사처럼 한 번에 추가한 근무들 — 하나라도 복사 뒤 다른 입력·편집으로 바뀌었으면
    // 아무것도 지우지 않고 거절한다(경합 보호). 그대로인 근무만 있으면 전부 지운다.
    if (!undo.addedShifts.isEmpty()) {
      for (int k = 0; k < undo.addedShifts.size(); k++) {
        Undo.AddedShift a = undo.addedShifts.get(k);
        if (a == null || a.id.isEmpty()) continue;
        for (int i = data.shifts.size() - 1; i >= 0; i--) {
          Shift s = data.shifts.get(i);
          if (s != null && a.id.equals(s.id)) {
            data.shifts.remove(i);
            changed = true;
          }
        }
      }
    }
    if (!undo.addedLeaveId.isEmpty()) {
      for (int i = data.leaves.size() - 1; i >= 0; i--) {
        LeaveEntry e = data.leaves.get(i);
        if (e != null && undo.addedLeaveId.equals(e.id)) {
          data.leaves.remove(i);
          changed = true;
        }
      }
    }
    if (!undo.changedShiftId.isEmpty()) {
      Shift s = data.shift(undo.changedShiftId);
      if (s != null) {
        // v0.4.6: 원탭 기록이 만든 종료 시각·휴게·특근 그대로일 때만 이전 값으로 되돌린다.
        s.endMin = undo.prevEndMin;
        s.breakMinutes = undo.prevBreakMinutes;
        s.specialWork = undo.prevSpecialWork;
        changed = true;
      }
    } else {
      for (String id : undo.markedShiftIds) {
        Shift s = data.shift(id);
        if (s != null && s.specialWork) {
          s.specialWork = false;
          changed = true;
        }
      }
    }
    return changed;
  }

  /**
   * v0.4.4: 달을 좌우로 밀거나 이전·다음 달로 옮긴 뒤 선택할 날짜(ISO) — 보던 날의 「일」을 새 달에도
   * 유지하고, 새 달에 그 날이 없으면 말일로 맞춘다(예: 1/31 → 2/28). 잘못된 선택일이면 빈 문자열.
   */
  public static String monthDayAfterSwipe(String selectedDate, int newYear, int newMonth) {
    if (selectedDate == null || newMonth < 1 || newMonth > 12) return "";
    LocalDate d;
    try {
      d = LocalDate.parse(selectedDate.trim());
      YearMonth ym = YearMonth.of(newYear, newMonth);
      int day = Math.min(d.getDayOfMonth(), ym.lengthOfMonth());
      return LocalDate.of(newYear, newMonth, day).toString();
    } catch (RuntimeException e) {
      return "";
    }
  }

  /** 한 번에 추가할 정상 근무의 시각·휴게. */
  public static final class ShiftDefaults {
    public final int startMin;
    public final int endMin;
    public final int breakMinutes;

    ShiftDefaults(int startMin, int endMin, int breakMinutes) {
      this.startMin = startMin;
      this.endMin = endMin;
      this.breakMinutes = breakMinutes;
    }
  }

  /** 보관되지 않은 근무지 중 원탭 기록 대상 — 활성 근무지가 보이면 그곳, 아니면 첫 비보관 근무지. */
  public static String quickWorkplaceId(List<Workplace> shown, String preferredId) {
    if (shown == null) return null;
    if (preferredId != null && !preferredId.isEmpty()) {
      for (Workplace w : shown) {
        if (w != null && preferredId.equals(w.id) && !w.archived) return w.id;
      }
    }
    for (Workplace w : shown) if (w != null && !w.archived) return w.id;
    return null;
  }

  /** 정상 근무 기본값 — 정직원 기본 시간 창 → 같은 근무지 최근 근무 → 09:00~15:00. */
  public static ShiftDefaults defaultShift(PayData data, Workplace w, String dateIso) {
    int start = DEFAULT_START_MIN;
    int end = DEFAULT_END_MIN;
    int br = w == null ? 0 : Math.max(0, w.breakMinutes);
    if (w != null && w.isSalaried() && RegularHours.isSet(w.regularStartMin, w.regularEndMin)) {
      start = w.regularStartMin;
      end = w.regularEndMin;
      if (end <= start) end += 1440;
    } else {
      Shift recent = null;
      if (data != null && w != null) {
        for (Shift s : data.shifts) {
          if (s == null || s.absent || s.isLeave()) continue;
          if (w.id == null || !w.id.equals(s.workplaceId)) continue;
          if (!Shift.isIsoDate(s.date)) continue;
          // v0.4.4: 시작=종료인 0분 근무(손상된 옛 기록)를 기본 시간 틀로 쓰면 09:00~익일 09:00(24시간)이
          // 되어 버린다 — 건너뛴다.
          if (s.endMin == s.startMin) continue;
          if (dateIso != null && s.date.compareTo(dateIso) > 0) continue;
          if (recent == null || s.date.compareTo(recent.date) > 0
              || (s.date.equals(recent.date) && s.startMin > recent.startMin)) recent = s;
        }
      }
      if (recent != null) {
        start = recent.startMin;
        end = recent.endMin;
        if (end <= start) end += 1440;
        // v0.4.4: 손상된 기록이 24시간을 넘겨도 한 근무 상한(24시간) 안으로 맞춘다.
        if (end - start > Shift.MAX_SPAN_MINUTES) end = start + Shift.MAX_SPAN_MINUTES;
        br = Math.max(0, recent.breakMinutes);
      }
    }
    int span = Math.max(1, end - start);
    if (br >= span) br = Math.max(0, span - 1);
    return new ShiftDefaults(start, end, br);
  }

  private static List<Shift> shiftsOn(PayData data, String dateIso) {
    List<Shift> out = new ArrayList<>();
    if (data == null || dateIso == null) return out;
    for (Shift s : data.shifts) if (s != null && dateIso.equals(s.date)) out.add(s);
    return out;
  }

  private static boolean hasPaidOrOtherLeave(List<LeaveEntry> dayLeaves) {
    for (LeaveEntry e : dayLeaves) {
      if (e != null && !e.isOffDay()) return true;
    }
    return false;
  }

  /** v0.4.3 「정상」 원탭 — 그 날 정상 근무 한 건을 추가한다. */
  public static QuickResult addNormal(PayData data, String dateIso, String workplaceId) {
    if (data == null || !Shift.isIsoDate(dateIso)) return new QuickResult(false, "날짜를 확인해 주세요", null, null);
    Workplace w = data.workplace(workplaceId);
    if (w == null) return new QuickResult(false, "먼저 근무지를 추가해 주세요", null, null);
    if (w.archived) return new QuickResult(false, "보관된 근무지입니다 · 다른 근무지를 선택해 주세요", null, null);
    List<Shift> day = shiftsOn(data, dateIso);
    for (Shift s : day) {
      if (s.isLeave()) return new QuickResult(false, "이미 휴가로 기록된 날입니다 · [상세]에서 확인하세요", null, null);
      if (s.absent) return new QuickResult(false, "결근으로 기록된 날입니다 · [상세]에서 수정하세요", null, null);
      return new QuickResult(false, "이미 근무가 있습니다 · [상세]에서 수정하세요", null, null);
    }
    if (hasPaidOrOtherLeave(data.leavesOn(dateIso))) {
      return new QuickResult(false, "이미 휴가가 기록된 날입니다 · [상세]에서 확인하세요", null, null);
    }
    ShiftDefaults d = defaultShift(data, w, dateIso);
    Shift s = new Shift(PayData.newId("s", data.shiftIds()), w.id, dateIso, d.startMin, d.endMin, d.breakMinutes);
    boolean off = LeaveBalance.hasOffEntry(data.leaves, dateIso);
    s.specialWork = off;
    data.shifts.add(s);
    String msg = (off ? "휴무일 출근이라 특근으로 추가했습니다 · " : "정상 근무를 추가했습니다 · ") + s.timeLabel();
    Undo undo = new Undo();
    undo.label = off ? "특근 추가" : "정상 근무 추가";
    undo.addedShiftId = s.id;
    undo.hasNewState = true;
    undo.newStartMin = s.startMin;
    undo.newEndMin = s.endMin;
    undo.newBreakMinutes = s.breakMinutes;
    undo.newSpecialWork = s.specialWork;
    return new QuickResult(true, msg, s, null, undo);
  }

  /** v0.4.3 「연장 +」 원탭 — 그 날 근무의 종료 시각을 2시간 늘린다(근무가 없으면 정상 근무 + 2시간). */
  public static QuickResult addOvertime(PayData data, String dateIso, String workplaceId) {
    if (data == null || !Shift.isIsoDate(dateIso)) return new QuickResult(false, "날짜를 확인해 주세요", null, null);
    Workplace w = data.workplace(workplaceId);
    if (w == null) return new QuickResult(false, "먼저 근무지를 추가해 주세요", null, null);
    if (w.archived) return new QuickResult(false, "보관된 근무지입니다 · 다른 근무지를 선택해 주세요", null, null);
    List<Shift> day = shiftsOn(data, dateIso);
    Shift work = null;
    for (Shift s : day) {
      if (s.isLeave()) return new QuickResult(false, "이미 휴가로 기록된 날입니다 · [상세]에서 확인하세요", null, null);
      if (s.absent) return new QuickResult(false, "결근으로 기록된 날입니다 · [상세]에서 수정하세요", null, null);
      if (work == null || s.startMin < work.startMin) work = s;
    }
    if (work == null && hasPaidOrOtherLeave(data.leavesOn(dateIso))) {
      return new QuickResult(false, "이미 휴가가 기록된 날입니다 · [상세]에서 확인하세요", null, null);
    }
    boolean create = work == null;
    int start;
    int end;
    int br;
    if (create) {
      ShiftDefaults d = defaultShift(data, w, dateIso);
      start = d.startMin;
      end = d.endMin;
      br = d.breakMinutes;
    } else {
      start = work.startMin;
      end = work.endMin;
      if (end < start) end += 1440;
      br = work.breakMinutes;
    }
    int newEnd = end + OVERTIME_STEP_MINUTES;
    if (newEnd - start > Shift.MAX_SPAN_MINUTES || newEnd > 2879) {
      return new QuickResult(false, "더 늘릴 수 없습니다 (한 근무 최대 24시간)", null, null);
    }
    int newBreak = br;
    if (newBreak >= newEnd - start) newBreak = Math.max(0, newEnd - start - 1);
    if (create) {
      Shift s = new Shift(PayData.newId("s", data.shiftIds()), w.id, dateIso, start, newEnd, newBreak);
      s.specialWork = LeaveBalance.hasOffEntry(data.leaves, dateIso);
      data.shifts.add(s);
      Undo created = new Undo();
      created.label = "연장 +2시간";
      created.addedShiftId = s.id;
      created.hasNewState = true;
      created.newStartMin = s.startMin;
      created.newEndMin = s.endMin;
      created.newBreakMinutes = s.breakMinutes;
      created.newSpecialWork = s.specialWork;
      return new QuickResult(true, "정상 근무 + 연장 2시간을 추가했습니다 · " + s.timeLabel(), s, null, created);
    }
    // v0.4.4: 되돌리기용 이전 종료·휴게·특근 표시를 바꾸기 전에 남긴다.
    Undo undo = new Undo();
    undo.label = "연장 +2시간";
    undo.changedShiftId = work.id;
    undo.prevEndMin = work.endMin;
    undo.prevBreakMinutes = work.breakMinutes;
    undo.prevSpecialWork = work.specialWork;
    work.endMin = newEnd;
    work.breakMinutes = newBreak;
    if (LeaveBalance.hasOffEntry(data.leaves, dateIso)) work.specialWork = true;
    undo.hasNewState = true;
    undo.newStartMin = work.startMin;
    undo.newEndMin = work.endMin;
    undo.newBreakMinutes = work.breakMinutes;
    undo.newSpecialWork = work.specialWork;
    return new QuickResult(true, "연장 +2시간을 더했습니다 · " + work.timeLabel(), work, null, undo);
  }

  /** v0.4.3 「휴무」 원탭 — 그 날을 정기 휴무로 기록한다(근무가 있으면 특근으로 표시). */
  public static QuickResult addOff(PayData data, String dateIso, String workplaceId) {
    if (data == null || !Shift.isIsoDate(dateIso)) return new QuickResult(false, "날짜를 확인해 주세요", null, null);
    Workplace w = data.workplace(workplaceId);
    if (w == null) return new QuickResult(false, "먼저 근무지를 추가해 주세요", null, null);
    if (w.archived) return new QuickResult(false, "보관된 근무지입니다 · 다른 근무지를 선택해 주세요", null, null);
    if (LeaveBalance.hasOffEntry(data.leaves, dateIso)) {
      return new QuickResult(false, "이미 휴무로 기록되어 있습니다", null, null);
    }
    if (hasPaidOrOtherLeave(data.leavesOn(dateIso))) {
      return new QuickResult(false, "이미 휴가가 기록된 날입니다 · [상세]에서 확인하세요", null, null);
    }
    for (Shift s : shiftsOn(data, dateIso)) {
      if (s.isLeave()) return new QuickResult(false, "이미 휴가로 기록된 날입니다 · [상세]에서 확인하세요", null, null);
      if (s.absent) return new QuickResult(false, "결근으로 기록된 날입니다 · [상세]에서 수정하세요", null, null);
    }
    LeaveEntry e = new LeaveEntry(PayData.newId("lv", data.leaveIds()), w.id, dateIso, LeaveEntry.KIND_REGULAR);
    data.leaves.add(e);
    boolean marked = false;
    Undo undo = new Undo();
    undo.label = "휴무 기록";
    undo.addedLeaveId = e.id;
    for (Shift s : data.shifts) {
      if (s != null && dateIso.equals(s.date) && !s.absent && !s.isLeave()) {
        if (!s.specialWork) undo.markedShiftIds.add(s.id);
        s.specialWork = true;
        marked = true;
      }
    }
    String msg = marked ? "휴무로 기록 · 근무는 특근(특)으로 표시했습니다" : "휴무로 기록했습니다";
    return new QuickResult(true, msg, null, e, undo);
  }
}
