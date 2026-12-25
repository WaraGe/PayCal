// SPDX-License-Identifier: GPL-3.0-only
// PayCal — JSON 백업/복원, 저장소 인터페이스, CSV 급여명세서 (순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 기기 저장(SharedPreferences 문자열 한 칸)과 JSON 백업·CSV 내보내기. */
public final class PayStore {
  public static final String KEY_DATA = "paycal_data_v1";
  public static final String APP_ID = "PayCal";

  /**
   * v0.0.4: 복원 시 허용하는 값의 상한. 손상되거나 악의적인 백업의 비정상 숫자(Long.MAX_VALUE 등)가
   * 계산을 넘치게 하지 않도록 여기서 자르고, BackupValidator가 경고로 알린다.
   */
  public static final long MAX_HOURLY_WAGE = 10_000_000L;
  public static final long MAX_ALLOWANCE = 100_000_000L;
  public static final long MAX_MONTHLY_GOAL = 1_000_000_000L;

  static long clamp(long v, long min, long max) {
    if (v < min) return min;
    return Math.min(v, max);
  }

  private PayStore() {}

  /** 플랫폼 저장소 추상화(테스트에서는 Map 기반). */
  public interface Storage {
    String get(String key);

    void put(String key, String value);
  }

  public static PayData load(Storage storage) {
    try {
      String raw = storage == null ? null : storage.get(KEY_DATA);
      if (raw == null || raw.trim().isEmpty()) return PayData.defaults();
      return decode(raw);
    } catch (RuntimeException e) {
      return PayData.defaults();
    }
  }

  public static void save(Storage storage, PayData data) {
    if (storage == null || data == null) return;
    storage.put(KEY_DATA, encode(data));
  }

  // ---------------------------------------------------------------- encode / decode

  public static String encode(PayData data) {
    StringBuilder sb = new StringBuilder();
    sb.append('{');
    sb.append("\"schema\":").append(Json.quote(PayData.SCHEMA)).append(',');
    sb.append("\"app\":").append(Json.quote(APP_ID)).append(',');
    sb.append("\"exportedAt\":").append(Json.quote(LocalDate.now().toString())).append(',');
    sb.append("\"workplaces\":[");
    for (int i = 0; i < data.workplaces.size(); i++) {
      Workplace w = data.workplaces.get(i);
      if (i > 0) sb.append(',');
      sb.append(Json.obj(
          "id", w.id,
          "name", w.name,
          "color", w.color,
          "hourlyWage", w.hourlyWage,
          "breakMinutes", w.breakMinutes,
          "fivePlus", w.fivePlus,
          "weeklyAllowance", w.weeklyAllowance,
          "taxMode", PayRules.normalizeTaxMode(w.taxMode),
          "payStartDay", PayCycle.normalizeStartDay(w.payStartDay),
          "payDay", PayCycle.normalizePayDay(w.payDay),
          "mealAllowance", w.mealAllowance,
          "absenceDeduct", w.absenceDeduct,
          "monthlyGoal", w.monthlyGoal,
          "memo", w.memo == null ? "" : w.memo));
    }
    sb.append("],\"shifts\":[");
    for (int i = 0; i < data.shifts.size(); i++) {
      Shift s = data.shifts.get(i);
      if (i > 0) sb.append(',');
      sb.append(Json.obj(
          "id", s.id,
          "workplaceId", s.workplaceId,
          "date", s.date,
          "startMin", s.startMin,
          "endMin", s.endMin,
          "breakMinutes", s.breakMinutes,
          "absent", s.absent,
          "memo", s.memo == null ? "" : s.memo));
    }
    sb.append("],\"templates\":[");
    for (int i = 0; i < data.templates.size(); i++) {
      ShiftTemplate t = data.templates.get(i);
      if (i > 0) sb.append(',');
      sb.append(Json.obj(
          "id", t.id,
          "name", t.name,
          "workplaceId", t.workplaceId == null ? "" : t.workplaceId,
          "startMin", t.startMin,
          "endMin", t.endMin,
          "breakMinutes", t.breakMinutes));
    }
    sb.append("]}");
    return sb.toString();
  }

  public static PayData decode(String json) {
    // v0.0.4: 앞의 UTF-8 BOM은 JSON 공백이 아니라 파서가 숫자로 오인하던 문제 → 먼저 제거한다.
    Map<String, Object> root = Json.parseObject(Json.stripBom(json));
    if (root == null) throw new IllegalArgumentException("백업 내용이 비어 있습니다");
    PayData data = new PayData();
    for (Object o : Json.list(root, "workplaces")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      Workplace w = new Workplace();
      w.id = Json.str(m, "id", "");
      if (w.id.isEmpty()) w.id = PayData.newId("w", data.workplaceIds());
      w.name = Json.str(m, "name", "근무지");
      w.color = Workplace.Colors.normalize((int) Json.num(m, "color", 0));
      w.hourlyWage = clamp(Json.num(m, "hourlyWage", PayRules.MIN_WAGE_2026), 0, MAX_HOURLY_WAGE);
      w.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      w.fivePlus = Json.bool(m, "fivePlus", false);
      w.weeklyAllowance = Json.bool(m, "weeklyAllowance", true);
      w.taxMode = PayRules.normalizeTaxMode(Json.str(m, "taxMode", PayRules.TAX_NONE));
      w.payStartDay = PayCycle.normalizeStartDay((int) Math.max(0, Math.min(99, Json.num(m, "payStartDay", 1))));
      w.payDay = PayCycle.normalizePayDay((int) Math.max(0, Math.min(99, Json.num(m, "payDay", 0))));
      w.mealAllowance = clamp(Json.num(m, "mealAllowance", 0), 0, MAX_ALLOWANCE);
      w.absenceDeduct = clamp(Json.num(m, "absenceDeduct", 0), 0, MAX_ALLOWANCE);
      w.monthlyGoal = clamp(Json.num(m, "monthlyGoal", 0), 0, MAX_MONTHLY_GOAL);
      w.memo = Json.str(m, "memo", "");
      data.workplaces.add(w);
    }
    for (Object o : Json.list(root, "shifts")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      Shift s = new Shift();
      s.id = Json.str(m, "id", "");
      if (s.id.isEmpty()) s.id = PayData.newId("s", data.shiftIds());
      s.workplaceId = Json.str(m, "workplaceId", "");
      s.date = Json.str(m, "date", "");
      if (s.day() == null) continue;
      s.startMin = (int) Math.max(0, Math.min(1439, Json.num(m, "startMin", 540)));
      int end = (int) Json.num(m, "endMin", 900);
      s.endMin = Math.max(s.startMin + 1, Math.min(1439 + 1440, end));
      s.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      s.absent = Json.bool(m, "absent", false);
      s.memo = Json.str(m, "memo", "");
      data.shifts.add(s);
    }
    for (Object o : Json.list(root, "templates")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      ShiftTemplate t = new ShiftTemplate();
      t.id = Json.str(m, "id", "");
      if (t.id.isEmpty()) t.id = PayData.newId("tpl", data.templateIds());
      t.name = Json.str(m, "name", "근무");
      t.workplaceId = Json.str(m, "workplaceId", "");
      t.startMin = (int) Math.max(0, Math.min(1439, Json.num(m, "startMin", 540)));
      int end = (int) Json.num(m, "endMin", 900);
      t.endMin = Math.max(t.startMin + 1, Math.min(1439 + 1440, end));
      t.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      data.templates.add(t);
    }
    if (data.workplaces.isEmpty()) {
      // 백업에 근무지가 없으면 기본 근무지를 만들어 최소한 기록은 남길 수 있게 한다.
      data.workplaces.add(PayData.defaults().workplaces.get(0));
    }
    if (data.templates.isEmpty()) data.templates.addAll(ShiftTemplate.defaults());
    return data;
  }

  // ---------------------------------------------------------------- CSV

  /**
   * v0.0.4: 스프레드시트 수식 주입 방지 판정. 값이 =,+,-,@, 탭, CR/LF로 시작하거나
   * 앞쪽 공백·탭을 건너뛴 첫 글자가 =,+,-,@면 위험으로 본다.
   */
  public static boolean startsLikeFormula(String v) {
    if (v == null || v.isEmpty()) return false;
    char first = v.charAt(0);
    if (first == '\t' || first == '\r' || first == '\n') return true;
    for (int i = 0; i < v.length(); i++) {
      char c = v.charAt(i);
      if (c == ' ' || c == '\t' || c == '\r' || c == '\n') continue;
      return c == '=' || c == '+' || c == '-' || c == '@';
    }
    return false;
  }

  public static String csv(String v) {
    if (v == null) return "";
    // v0.0.4: 줄바꿈을 공백으로 뭉개지 않고 RFC 4180대로 따옴표 안에 그대로 보존한다(아래에서 따옴표 처리).
    String s = v;
    // v0.0.3: 스프레드시트 수식 주입 방지 — 위험한 글자로 시작하는 셀은 앞에 ' 를 붙여 일반 문자열로 만든다.
    if (startsLikeFormula(s)) s = "'" + s;
    if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
      return "\"" + s.replace("\"", "\"\"") + "\"";
    }
    return s;
  }

  private static void row(StringBuilder sb, Object... cells) {
    for (int i = 0; i < cells.length; i++) {
      if (i > 0) sb.append(',');
      Object c = cells[i];
      if (c instanceof Number || c instanceof Boolean) sb.append(c);
      else sb.append(csv(String.valueOf(c)));
    }
    sb.append("\r\n");
  }

  /**
   * 사람이 읽기 쉬운 CSV 급여명세서. 앞부분에 명세 요약, 가운데 근무 기록, 끝에 항목별 상세.
   * BOM은 넣지 않는다(파일로 저장할 때 호출부에서 붙임).
   */
  public static String exportCsv(PayData data, PayCalculator.Result r, String title) {
    StringBuilder sb = new StringBuilder();
    row(sb, "PayCal 급여명세서", title == null ? "" : title);
    row(sb, "기간", r.from == null ? "" : r.from.toString(), r.toExclusive == null ? "" : r.toExclusive.minusDays(1).toString());
    row(sb);
    row(sb, "근무기록");
    row(sb, "날짜", "요일", "근무지", "시작", "종료", "휴게(분)", "근무시간", "결근", "메모");
    if (r.from != null && data != null) {
      List<Shift> list = new ArrayList<>();
      for (Shift s : data.shifts) {
        LocalDate d = s.day();
        if (d == null) continue;
        if (d.isBefore(r.from) || !d.isBefore(r.toExclusive)) continue;
        if (r.filterWorkplaceId != null && !r.filterWorkplaceId.equals(s.workplaceId)) continue;
        list.add(s);
      }
      list.sort((a, b) -> {
        int c = a.date.compareTo(b.date);
        return c != 0 ? c : Integer.compare(a.startMin, b.startMin);
      });
      for (Shift s : list) {
        Workplace w = data.workplace(s.workplaceId);
        LocalDate d = s.day();
        row(sb, s.date, weekdayKo(d.getDayOfWeek().getValue()), w == null ? s.workplaceId : w.name,
            PayRules.clockLabel(s.startMin), PayRules.clockLabel(s.endMin >= 1440 ? s.endMin : (s.endMin <= s.startMin ? s.endMin + 1440 : s.endMin)),
            s.breakMinutes, PayRules.hoursLabel(s.workedMinutes()), s.absent ? "결근" : "", s.memo == null ? "" : s.memo);
      }
    }
    row(sb);
    row(sb, "항목별 상세");
    row(sb, "항목", "금액(원)");
    row(sb, "총 근무시간", PayRules.hoursLabel(r.minutes));
    row(sb, "근무일수", r.workedDays);
    row(sb, "기본급", r.basePay);
    row(sb, "주휴수당", r.weeklyAllowance);
    row(sb, "연장근로 가산", r.overtimeExtra);
    row(sb, "야간근로 가산", r.nightExtra);
    row(sb, "휴일근로 가산", r.holidayExtra);
    row(sb, "식대·수당", r.mealAllowance);
    row(sb, "결근 차감", -r.absenceDeduct);
    row(sb, "세전 합계", r.gross);
    row(sb, "소득세", r.deductions.incomeTax);
    row(sb, "지방소득세", r.deductions.localTax);
    row(sb, "국민연금", r.deductions.pension);
    row(sb, "건강보험", r.deductions.health);
    row(sb, "장기요양보험", r.deductions.longTermCare);
    row(sb, "고용보험", r.deductions.employment);
    row(sb, "공제 합계", r.deduction);
    row(sb, "예상 실수령액", r.net);
    row(sb);
    row(sb, "근무지별 집계");
    row(sb, "근무지", "시급", "근무시간", "기본급", "주휴수당", "가산 합계", "식대·수당", "결근 차감", "세전", "공제", "실수령");
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      row(sb, t.name, t.hourlyWage, PayRules.hoursLabel(t.minutes), t.basePay, t.weeklyAllowance,
          t.overtimeExtra + t.nightExtra + t.holidayExtra, t.mealAllowance, -t.absenceDeduct, t.gross, t.deduction, t.net);
    }
    row(sb);
    row(sb, "주차별 주휴수당");
    row(sb, "주차", "기간", "근무시간", "15시간 충족", "개근", "주휴수당(원)");
    for (PayCalculator.WeekSummary w : r.weeks) {
      row(sb, w.index + "주차", w.start + "~" + w.end, PayRules.hoursLabel(w.minutes),
          w.metMinimum ? "O" : "X", w.fullAttendance ? "O" : "X", w.allowance);
    }
    row(sb, "공제 계산", "항목별 원 단위 버림 후 10원 미만 절사");
    if (r.minWageSpanNotice != null) row(sb, "안내", r.minWageSpanNotice);
    for (String warn : r.warnings) row(sb, "안내", warn);
    return sb.toString();
  }

  /**
   * 월별 정산 내역을 사람이 읽는 일반 텍스트로 만든다(v0.0.3). 메신저·메모앱 공유나 복사에 쓴다.
   * CSV와 달리 쉼표 구분 없이 줄 단위 요약이라 길게 붙여넣어 읽기 좋다.
   */
  public static String exportSummaryText(PayData data, PayCalculator.Result r, String title) {
    if (r == null) return "";
    StringBuilder sb = new StringBuilder();
    sb.append("[PayCal] ").append(title == null || title.isEmpty() ? "정산 내역" : title).append('\n');
    if (r.from != null && r.toExclusive != null) {
      sb.append("정산 기간: ").append(PayCycle.rangeLabel(r.from, r.toExclusive)).append('\n');
    }
    sb.append("총 근무 ").append(PayRules.hoursLabel(r.minutes)).append(" · ").append(r.workedDays).append("일");
    if (r.absentCount > 0) sb.append(" · 결근 ").append(r.absentCount).append("건");
    sb.append('\n');
    sb.append("세전 ").append(PayRules.won(r.gross)).append("원 · 공제 ").append(PayRules.won(r.deduction))
        .append("원 · 실수령 ").append(PayRules.won(r.net)).append("원\n");
    sb.append("\n[항목별]\n");
    line(sb, "기본급", r.basePay);
    line(sb, "주휴수당", r.weeklyAllowance);
    line(sb, "연장근로 가산", r.overtimeExtra);
    line(sb, "야간근로 가산", r.nightExtra);
    line(sb, "휴일근로 가산", r.holidayExtra);
    line(sb, "식대·수당", r.mealAllowance);
    line(sb, "결근 차감", -r.absenceDeduct);
    if (r.deductions.incomeTax > 0) line(sb, "소득세(3%)", -r.deductions.incomeTax);
    if (r.deductions.localTax > 0) line(sb, "지방소득세(0.3%)", -r.deductions.localTax);
    if (r.deductions.pension > 0) line(sb, "국민연금(4.75%)", -r.deductions.pension);
    if (r.deductions.health > 0) line(sb, "건강보험(3.595%)", -r.deductions.health);
    if (r.deductions.longTermCare > 0) line(sb, "장기요양", -r.deductions.longTermCare);
    if (r.deductions.employment > 0) line(sb, "고용보험(0.9%)", -r.deductions.employment);
    // v0.0.4: 근무지 필터별 통계 요약(평균 시급·주휴수당 비중·최저임금 대비).
    PayStats stats = PayStats.of(r, data == null ? null : data.shifts, r.filterWorkplaceId);
    if (stats.hasRecord()) {
      sb.append("\n[통계] ").append(stats.summaryLine()).append('\n');
      sb.append(stats.minWageSentence()).append('\n');
    }
    if (!r.workplaces.isEmpty()) {
      sb.append("\n[근무지별]\n");
      for (PayCalculator.WorkplaceTotal t : r.workplaces) {
        sb.append("- ").append(t.name).append(": ").append(PayRules.hoursLabel(t.minutes)).append(" · ")
            .append(t.workedDays).append("일 · 세전 ").append(PayRules.won(t.gross)).append("원 · 실수령 ")
            .append(PayRules.won(t.net)).append("원\n");
      }
    }
    long goal = GoalProgress.totalGoal(data == null ? null : data.workplaces, r.filterWorkplaceId);
    if (goal > 0) {
      sb.append("\n[목표] ").append(GoalProgress.of(goal, r.net).label()).append('\n');
    }
    if (r.minWageSpanNotice != null) sb.append("\n안내: ").append(r.minWageSpanNotice).append('\n');
    for (String warn : r.warnings) sb.append("안내: ").append(warn).append('\n');
    sb.append("\n공제는 항목별 원 단위 버림 후 10원 미만 절사 기준입니다. 참고용 예상 금액입니다.");
    return sb.toString();
  }

  private static void line(StringBuilder sb, String label, long amount) {
    sb.append("- ").append(label).append(": ").append(PayRules.won(amount)).append("원\n");
  }

  public static String weekdayKo(int isoMon1) {
    switch (isoMon1) {
      case 1: return "월";
      case 2: return "화";
      case 3: return "수";
      case 4: return "목";
      case 5: return "금";
      case 6: return "토";
      default: return "일";
    }
  }
}
