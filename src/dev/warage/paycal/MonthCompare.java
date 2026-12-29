// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.7 → v0.5.3 — 전월 대비 증감 한 줄 요약 (순수 Java, Android 의존 없음).
// v0.5.2: 위젯·홈 월 띠용 짧은 한 줄(shortLine·widgetLine)과 홈 월 띠(HomeCalendar.monthStrip) 공유.
// v0.5.3: 증감 방향(direction) — 위젯 전월 대비 한 줄의 양수·음수 단색 강조용.
package dev.warage.paycal;

import java.util.Locale;

/**
 * 직전 정산 월과 이번 정산 월의 {@link PayCalculator.Result}를 비교해
 * <b>실수령·연장·특근·근무일 증감</b>을 한 줄로 요약한다.
 *
 * <ul>
 *   <li>문구 예: {@code 지난달 대비 +124,500원 (+6.4%) · 연장 +2시간 · 특근 +1시간 · 근무 +1일}.
 *       전월 실수령이 0원 이하면 증감률(%)은 적지 않고 금액만 적는다.</li>
 *   <li>0이 아닌 항목만 덧붙이고, 모든 증감이 0이면 {@code 지난달과 같음}.</li>
 *   <li>직전 달에 근무·지급·차감 기록이 없으면(같은 {@link PeriodTotals}의 기록 판정) {@code 지난달 기록 없음}.
 *       v0.0.7 {@link MonthComparison}은 근무 건수만 봤는데, 추가 지급·차감만 있는 달도 기록으로 본다.</li>
 *   <li>360dp에서 줄바꿈되는 것을 전제로 문장만 만든다.</li>
 * </ul>
 */
public final class MonthCompare {
  /** 직전 달에 기록이 없을 때의 문구. */
  public static final String NO_RECORD = "지난달 기록 없음";
  /** 두 달의 실수령·연장·특근·근무일이 모두 같을 때의 문구. */
  public static final String SAME = "지난달과 같음";
  /** v0.5.2: 위젯·홈 띠용 짧은 한 줄에서 두 달의 증감이 모두 0일 때의 문구. */
  public static final String SHORT_SAME = "전월과 같음";

  private MonthCompare() {}

  /** 두 정산 결과의 증감 한 벌. */
  public static final class Summary {
    /** 직전 달에 근무·지급·차감 기록이 있는지. */
    public boolean hasPrevious;
    /** 이번 달에 근무·지급·차감 기록이 있는지. */
    public boolean hasCurrent;
    public long previousNet;
    public long currentNet;
    /** 이번 달 실수령 − 직전 달 실수령. */
    public long netDelta;
    /** 증감률(%) — 직전 달 실수령이 0원 이하면 0. */
    public double netPercent;
    public int previousOvertimeMinutes;
    public int currentOvertimeMinutes;
    public int overtimeDelta;
    public int previousSpecialWorkMinutes;
    public int currentSpecialWorkMinutes;
    public int specialWorkDelta;
    public int previousWorkedDays;
    public int currentWorkedDays;
    public int workedDaysDelta;

    public boolean hasAnyDelta() {
      return netDelta != 0L || overtimeDelta != 0 || specialWorkDelta != 0 || workedDaysDelta != 0;
    }

    /**
     * v0.5.3: 증감 방향 — +1(늘음) / -1(줄음) / 0(같음·기록 없음). 실수령 증감이 있으면 그 부호를,
     * 실수령은 같고 연장·특근·근무일만 바뀌었으면 처음 다른 항목의 부호를 쓴다(위젯 색 강조용).
     */
    public int direction() {
      if (!hasPrevious || !hasAnyDelta()) return 0;
      if (netDelta > 0L) return 1;
      if (netDelta < 0L) return -1;
      if (overtimeDelta != 0) return overtimeDelta > 0 ? 1 : -1;
      if (specialWorkDelta != 0) return specialWorkDelta > 0 ? 1 : -1;
      if (workedDaysDelta != 0) return workedDaysDelta > 0 ? 1 : -1;
      return 0;
    }

    /** "지난달 대비 +124,500원 (+6.4%) · 연장 +2시간 · 근무 +1일" / "지난달 기록 없음" / "지난달과 같음". */
    public String line() {
      if (!hasPrevious) return NO_RECORD;
      if (!hasAnyDelta()) return SAME;
      StringBuilder sb = new StringBuilder();
      sb.append("지난달 대비 ").append(signedWon(netDelta));
      if (netDelta != 0L && previousNet > 0L) sb.append(' ').append(percentLabel());
      if (overtimeDelta != 0) sb.append(" · 연장 ").append(signedHours(overtimeDelta));
      if (specialWorkDelta != 0) sb.append(" · 특근 ").append(signedHours(specialWorkDelta));
      if (workedDaysDelta != 0) sb.append(" · 근무 ").append(signedDays(workedDaysDelta));
      return sb.toString();
    }

    /** "(+6.4%)" / "(-3.1%)". */
    public String percentLabel() {
      if (previousNet <= 0L || netDelta == 0L) return "";
      double abs = Math.abs(netPercent);
      String sign = netDelta < 0L ? "-" : "+";
      String num = String.format(Locale.ROOT, "%.1f", abs);
      if (num.equals("0.0")) return "(0.0%)";
      return "(" + sign + num + "%)";
    }
  }

  /** 근무·지급·차감 기록이 있는 달인지 — {@link PeriodTotals}·{@link YearSummary}와 같은 판정. */
  public static boolean hasRecord(PayCalculator.Result r) {
    if (r == null) return false;
    return r.shiftCount > 0 || r.gross != 0L || r.net != 0L || r.adjustDeduct > 0L
        || !r.appliedAdjustments.isEmpty() || r.workedDays > 0 || r.minutes > 0;
  }

  /** 직전 달(previous)과 이번 달(current)을 비교한 증감. 어느 쪽이 null이어도 안전하다. */
  public static Summary of(PayCalculator.Result previous, PayCalculator.Result current) {
    Summary s = new Summary();
    s.hasPrevious = hasRecord(previous);
    s.hasCurrent = hasRecord(current);
    if (previous != null) {
      s.previousNet = previous.net;
      s.previousOvertimeMinutes = Math.max(0, previous.overtimeMinutes);
      s.previousSpecialWorkMinutes = Math.max(0, previous.specialWorkMinutes);
      s.previousWorkedDays = Math.max(0, previous.workedDays);
    }
    if (current != null) {
      s.currentNet = current.net;
      s.currentOvertimeMinutes = Math.max(0, current.overtimeMinutes);
      s.currentSpecialWorkMinutes = Math.max(0, current.specialWorkMinutes);
      s.currentWorkedDays = Math.max(0, current.workedDays);
    }
    s.netDelta = subLong(s.currentNet, s.previousNet);
    s.overtimeDelta = subInt(s.currentOvertimeMinutes, s.previousOvertimeMinutes);
    s.specialWorkDelta = subInt(s.currentSpecialWorkMinutes, s.previousSpecialWorkMinutes);
    s.workedDaysDelta = subInt(s.currentWorkedDays, s.previousWorkedDays);
    // 증감률: long 곱셈 넘침을 피하려고 BigDecimal이 아니라 double 나눗셈을 쓴다(표시는 소수 첫째 자리).
    s.netPercent = s.previousNet > 0L ? (s.netDelta * 100.0 / (double) s.previousNet) : 0.0;
    return s;
  }

  /** 한 줄 요약 — {@code of(previous, current).line()}. */
  public static String line(PayCalculator.Result previous, PayCalculator.Result current) {
    return of(previous, current).line();
  }

  /**
   * v0.5.2: 위젯·홈 월 띠용 짧은 전월 한 줄 — 위젯 한 줄 폭(220~250dp, 1.15× 글꼴)에 들어가는
   * 실수령 증감과 증감률만 적는다.
   *
   * <ul>
   *   <li>직전 달 기록이 없으면 빈 문자열(홈 월 띠는 전월 항목을 빼고 이어 쓴다).</li>
   *   <li>모든 증감이 0이면 {@code 전월과 같음}.</li>
   *   <li>실수령이 바뀌었으면 {@code 전월 +124,500원 (+6.4%)} (전월 실수령이 0원 이하면 증감률 생략).</li>
   *   <li>실수령은 같고 연장·특근·근무일만 바뀌었으면 {@code 전월 실수령 같음 · 연장 +2시간}처럼
   *       첫 번째로 바뀐 항목 하나만 덧붙인다(넓은 위젯 한 줄에서 잘리지 않게).</li>
   * </ul>
   */
  public static String shortLine(Summary s) {
    if (s == null || !s.hasPrevious) return "";
    if (!s.hasAnyDelta()) return SHORT_SAME;
    StringBuilder sb = new StringBuilder();
    if (s.netDelta != 0L) {
      sb.append("전월 ").append(signedWon(s.netDelta));
      if (s.previousNet > 0L) sb.append(' ').append(s.percentLabel());
      return sb.toString();
    }
    sb.append("전월 실수령 같음");
    if (s.overtimeDelta != 0) sb.append(" · 연장 ").append(signedHours(s.overtimeDelta));
    else if (s.specialWorkDelta != 0) sb.append(" · 특근 ").append(signedHours(s.specialWorkDelta));
    else if (s.workedDaysDelta != 0) sb.append(" · 근무 ").append(signedDays(s.workedDaysDelta));
    return sb.toString();
  }

  /** v0.5.2: 위젯 전월 대비 한 줄 — 직전 기록이 없으면 {@link #NO_RECORD}(지난달 기록 없음), 그 밖에는 {@link #shortLine}.
   * 홈 화면 위젯의 넓은 레이아웃(4×2)이 이 문장을 한 줄로 보여 준다. */
  public static String widgetLine(Summary s) {
    String shortLine = shortLine(s);
    return shortLine.isEmpty() ? NO_RECORD : shortLine;
  }

  /** v0.5.2: 위젯 전월 대비 한 줄 — {@code widgetLine(of(previous, current))}. */
  public static String widgetLine(PayCalculator.Result previous, PayCalculator.Result current) {
    return widgetLine(of(previous, current));
  }

  /** "+124,500원" / "-50,000원" / "0원". */
  public static String signedWon(long diff) {
    return YearSummary.signedWon(diff);
  }

  /** "+2시간" / "-1시간 30분" / "+30분". 0이면 "0분". */
  public static String signedHours(int minutes) {
    if (minutes == 0) return "0분";
    long abs = Math.abs((long) minutes);
    String label = PayRules.hoursLabel((int) Math.min(Integer.MAX_VALUE, abs));
    return (minutes > 0 ? "+" : "-") + label;
  }

  /** "+1일" / "-2일" / "0일". */
  public static String signedDays(int days) {
    if (days == 0) return "0일";
    return (days > 0 ? "+" : "-") + (days == Integer.MIN_VALUE ? "2147483648" : String.valueOf(Math.abs((long) days))) + "일";
  }

  private static long subLong(long a, long b) {
    long r = a - b;
    if (((a ^ b) & (a ^ r)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return r;
  }

  private static int subInt(int a, int b) {
    long r = (long) a - (long) b;
    if (r > Integer.MAX_VALUE) return Integer.MAX_VALUE;
    if (r < Integer.MIN_VALUE) return Integer.MIN_VALUE;
    return (int) r;
  }
}
