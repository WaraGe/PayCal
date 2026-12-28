// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.0 — 주차별 예상 급여(주급) 요약 (순수 Java, Android 의존 없음, 자체 벤치마크 발굴).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 한 정산 기간의 <b>주차별(주급) 예상 급여</b> — 월~일 주차마다 그 주의 날짜별 예상 급여(기본급·연장·야간·휴일·특근·유급휴가)와
 * 주휴수당을 더해 보여 준다.
 *
 * <ul>
 *   <li>새 계산 규칙을 만들지 않고 {@link PayCalculator.Result}가 이미 가진 주차 목록({@code weeks} — 월~일 온전한 주와
 *       {@code allowance})과 날짜별 요약({@code days} — {@code pay}, {@code minutes}, 연장·야간·특근·공휴일 시간)을
 *       그대로 모읍니다. 날짜별 예상 급여는 달력 칸·하루 상세가 쓰는 값과 같고, 주휴수당은 주별 주휴수당 합계와 같습니다.</li>
 *   <li>정산 기간이 주 중간에 끝나면 그 뒤 날짜(예: 12/28~12/31)는 <b>이월(부분) 주</b> 한 줄로 묶습니다. 이 주의
 *       주휴수당은 그 주의 일요일이 속한 <b>다음 정산 기간</b>에 반영되므로 이 줄에는 주휴수당이 없습니다
 *       ({@link Row#carryOver}). 정산 기간이 온전한 한 주도 담지 못할 만큼 짧으면 그 날짜 전체가 이월 줄 하나가 됩니다.</li>
 *   <li>근무도 급여도 주휴수당도 없는 주는 줄을 만들지 않습니다.</li>
 *   <li>식대·월 고정 수당·추가 지급·차감·결근 차감·공제는 포함하지 않습니다(요약 카드의 식대·세전·실수령과 금액이 다를 수 있음).
 *       월급제 월 기본급은 날짜별로 나누지 않으므로 그 주에는 가산수당만 들어갑니다.</li>
 * </ul>
 */
public final class WeeklyPay {
  private WeeklyPay() {}

  /** 카드 캡션 — 무엇을 포함·제외하는지 정직하게 적는다. */
  public static final String CAPTION = "정산 기간을 월~일 주차로 나눠 그 주의 날짜별 예상 급여(기본급·연장·야간·휴일·특근·유급휴가)와 "
      + "주휴수당을 더한 주급입니다. 식대·월 고정 수당·추가 지급·차감·결근 차감·공제는 빼고 보여 주며, 월급제 월 기본급은 날짜별로 "
      + "나누지 않아 가산수당만 포함됩니다. 주휴수당은 월~일 온전한 주 기준이라 기간 끝의 이어지는 주는 다음 정산 기간에 반영됩니다.";

  /** 접이식 제목. */
  public static final String TITLE = "주차별 예상 급여 (주급) 보기";

  /** 한 주차(또는 이어지는 부분 주)의 예상 급여. */
  public static final class Row {
    /** 주차 번호(PayCycle.Week.index — 정산 기간의 첫 온전한 주가 1). 이어지는 부분 주는 0. */
    public int index;
    public LocalDate start;
    public LocalDate end;
    /** 이 구간에 든 날짜의 근무 분 합(유급 휴가 시간 포함, 주휴 판정의 기간 밖 날짜 제외). */
    public int minutes;
    public int overtimeMinutes;
    public int nightMinutes;
    public int specialWorkMinutes;
    public int holidayWorkMinutes;
    public int workedDays;
    /** 날짜별 예상 급여(기본급·가산·유급휴가, 주휴수당 제외) 합. */
    public long dailyPay;
    /** 그 주의 주휴수당 합(PayCalculator.WeekSummary.allowance). 이월 주는 0. */
    public long weeklyAllowance;
    /** dailyPay + weeklyAllowance. */
    public long total;
    /** 정산 기간 끝에 남아 다음 주로 이어지는 부분 주인지. */
    public boolean carryOver;

    /** 구간 이름 — "12/1 ~ 12/6". */
    public String rangeLabel() {
      if (start == null || end == null) return "";
      return start.getMonthValue() + "/" + start.getDayOfMonth() + " ~ "
          + end.getMonthValue() + "/" + end.getDayOfMonth();
    }

    /** 줄 앞 제목 — "1주차" / "이어지는 부분 주". */
    public String title() {
      return carryOver ? "이어지는 부분 주" : index + "주차";
    }

    /**
     * 한 줄 — "1주차 · 11/30 ~ 12/6 · 18시간 · 연장 2시간 · 주휴 82,560원 · 합계 268,320원".
     * 근무가 없으면 "2주차 · 12/7 ~ 12/13 · 근무 없음". 이월 주에는 "다음 정산 기간에 주휴 반영" 안내를 붙인다.
     */
    public String line() {
      StringBuilder sb = new StringBuilder();
      sb.append(title()).append(" · ").append(rangeLabel());
      if (workedDays <= 0 && dailyPay <= 0L && weeklyAllowance <= 0L) {
        sb.append(" · 근무 없음");
        return sb.toString();
      }
      sb.append(" · ").append(workedDays).append("일 ").append(PayRules.hoursLabel(minutes));
      if (overtimeMinutes > 0) sb.append(" · 연장 ").append(PayRules.hoursLabel(overtimeMinutes));
      if (nightMinutes > 0) sb.append(" · 야간 ").append(PayRules.hoursLabel(nightMinutes));
      if (specialWorkMinutes > 0) sb.append(" · 특근 ").append(PayRules.hoursLabel(specialWorkMinutes));
      if (holidayWorkMinutes > 0) sb.append(" · 공휴일 ").append(PayRules.hoursLabel(holidayWorkMinutes));
      if (carryOver) {
        sb.append(" · 합계 ").append(PayRules.won(total)).append("원 (주휴수당은 다음 정산 기간에 반영)");
        return sb.toString();
      }
      if (weeklyAllowance > 0L) sb.append(" · 주휴 ").append(PayRules.won(weeklyAllowance)).append("원");
      sb.append(" · 합계 ").append(PayRules.won(total)).append("원");
      return sb.toString();
    }
  }

  /** 주차별 예상 급여 한 벌. */
  public static final class Summary {
    public int year;
    public int month;
    public final List<Row> rows = new ArrayList<>();
    /** 정산 기간에 온전히 들어온 주 수(PayCalculator.Result.weeks 크기). */
    public int fullWeeks;
    /** 기간 끝에 다음 주로 이어지는 날짜 수(이월 주가 있으면 > 0). */
    public int carryDays;
    public int minutesTotal;
    public int workedWeeks;
    public long dailyPayTotal;
    public long allowanceTotal;
    public long total;

    /** 보여 줄 주차가 있는지. */
    public boolean hasRecord() {
      return !rows.isEmpty();
    }

    /** "주급 합계 1,284,000원 · 근무 3주 · 주휴수당 82,560원 포함" (+ 이월 안내). */
    public String headline() {
      StringBuilder sb = new StringBuilder();
      sb.append("주급 합계 ").append(PayRules.won(total)).append("원 · 근무 ").append(workedWeeks).append("주");
      if (allowanceTotal > 0L) sb.append(" · 주휴수당 ").append(PayRules.won(allowanceTotal)).append("원 포함");
      if (carryDays > 0) sb.append(" · 기간 끝 ").append(carryDays).append("일은 다음 주로 이어짐");
      return sb.toString();
    }

    /** 포함·제외 안내 한 줄. */
    public String note() {
      return "날짜별 예상 급여 합계 " + PayRules.won(dailyPayTotal) + "원 + 주휴수당 " + PayRules.won(allowanceTotal)
          + "원 = " + PayRules.won(total) + "원 (식대·월 고정 수당·추가 지급·차감·공제 제외)";
    }
  }

  /**
   * 정산 결과 r의 주차별 예상 급여를 만든다. r이 null이거나 기간·기록이 없으면 빈 요약.
   * year·month는 표시용으로만 쓰고 1900~2999·1~12로 보정한다.
   */
  public static Summary of(PayCalculator.Result r, int year, int month) {
    Summary s = new Summary();
    s.year = Math.max(1900, Math.min(2999, year));
    s.month = month < 1 ? 1 : (month > 12 ? 12 : month);
    if (r == null) return s;

    boolean[] usedDay = new boolean[r.days.size()];
    for (PayCalculator.WeekSummary ws : r.weeks) {
      Row row = new Row();
      row.index = ws.index;
      row.start = ws.start;
      row.end = ws.end;
      row.weeklyAllowance = Math.max(0L, ws.allowance);
      addDays(r, row, usedDay);
      row.total = satAdd(row.dailyPay, row.weeklyAllowance);
      s.fullWeeks++;
      if (row.workedDays > 0 || row.dailyPay > 0L || row.weeklyAllowance > 0L) {
        s.rows.add(row);
        if (row.workedDays > 0) s.workedWeeks++;
      }
    }

    // 정산 기간 끝에 남은 날짜(온전한 주의 일요일이 기간 밖인 부분 주) — 한 줄로 묶는다.
    // 기간의 마지막 날(toExclusive−1)과 마지막 온전한 주의 끝을 비교해 남은 달력 날짜 범위를 잡고,
    // 그 안에 근무·급여가 있을 때만 보여 준다. 범위 길이(달력 일수)가 그대로 carryDays이다.
    LocalDate periodLast = r.toExclusive == null ? null : r.toExclusive.minusDays(1);
    Row tail = null;
    if (r.from != null && periodLast != null && !periodLast.isBefore(r.from)) {
      LocalDate tailStart = r.weeks.isEmpty() ? r.from : r.weeks.get(r.weeks.size() - 1).end.plusDays(1);
      if (tailStart.isBefore(r.from)) tailStart = r.from;
      if (!tailStart.isAfter(periodLast)) {
        tail = new Row();
        tail.index = 0;
        tail.carryOver = true;
        tail.start = tailStart;
        tail.end = periodLast;
        int tailDays = (int) Math.min(Integer.MAX_VALUE,
            java.time.temporal.ChronoUnit.DAYS.between(tailStart, periodLast) + 1L);
        addDays(r, tail, usedDay);
        tail.total = satAdd(tail.dailyPay, 0L);
        if (tail.workedDays > 0 || tail.dailyPay > 0L) {
          s.rows.add(tail);
          s.workedWeeks++;
          s.carryDays = tailDays;
        }
      }
    }

    for (Row row : s.rows) {
      s.minutesTotal = satAddInt(s.minutesTotal, row.minutes);
      s.dailyPayTotal = satAdd(s.dailyPayTotal, row.dailyPay);
      s.allowanceTotal = satAdd(s.allowanceTotal, row.weeklyAllowance);
      s.total = satAdd(s.total, row.total);
    }
    return s;
  }

  /** 이 구간 [row.start, row.end]에 든 날짜 요약을 row에 더한다. usedDay로 이미 센 날짜를 표시한다. */
  private static void addDays(PayCalculator.Result r, Row row, boolean[] usedDay) {
    if (r == null || row.start == null || row.end == null) return;
    for (int i = 0; i < r.days.size(); i++) {
      PayCalculator.DaySummary ds = r.days.get(i);
      if (ds == null || ds.date == null) continue;
      if (ds.date.isBefore(row.start) || ds.date.isAfter(row.end)) continue;
      if (usedDay[i]) continue;
      usedDay[i] = true;
      row.minutes = satAddInt(row.minutes, Math.max(0, ds.minutes));
      row.overtimeMinutes = satAddInt(row.overtimeMinutes, Math.max(0, ds.overtimeMinutes));
      row.nightMinutes = satAddInt(row.nightMinutes, Math.max(0, ds.nightMinutes));
      row.specialWorkMinutes = satAddInt(row.specialWorkMinutes, Math.max(0, ds.specialWorkMinutes));
      row.holidayWorkMinutes = satAddInt(row.holidayWorkMinutes, Math.max(0, ds.holidayWorkMinutes));
      row.dailyPay = satAdd(row.dailyPay, Math.max(0L, ds.pay));
      if (ds.minutes > 0 || ds.pay > 0L) row.workedDays++;
    }
  }

  private static long satAdd(long a, long b) {
    if (a <= 0L) return Math.max(0L, b);
    if (b <= 0L) return a;
    if (Long.MAX_VALUE - a < b) return Long.MAX_VALUE;
    return a + b;
  }

  private static int satAddInt(int a, int b) {
    long sum = (long) Math.max(0, a) + (long) Math.max(0, b);
    return sum > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
  }
}
