// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.6 — "내 예상 급여명세서" 텍스트와 실제 입금액 비교(순수 Java).
package dev.warage.paycal;

/**
 * 급여명세서를 받기 전에 미리 보는 예상 급여명세서 문구와, 실제 입금액과의 차이.
 * 월급날 전에 점장이 명세서를 아직 주지 않아도 어느 정도 받는지 가늠할 수 있게 한다.
 */
public final class Payslip {
  private Payslip() {}

  /** 카드 아래 한 줄 안내. */
  public static final String CAPTION = "급여명세서 받기 전 예상 금액을 미리 확인하고 입금액과 비교할 수 있어요.";

  /**
   * 실제 입금 기록 한 건(예상 실수령액과 비교).
   *
   * <p>v0.3.9: 입금일·근무지·정산 기간별 분할 입금과 "입금 없음 확인(0원)"을 구분한다.
   * <ul>
   *   <li>{@code workplaceId == null && periodStartDay == 0 && periodMode == null}이면 <b>옛 버전의 월별 기록</b>이다
   *       ({@link #ActualDeposit(String, long)}). 옛 기록은 그 달에 새 형식 기록이 하나도 없을 때만 그대로 보여 준다(하위 호환).</li>
   *   <li>새 기록은 {@code workplaceId}("" = 전체 근무지, 그 밖 = 근무지 id)·{@code periodStartDay}(1~28)·{@code periodMode}를
   *       함께 저장해 다른 근무지·다른 정산 기간 기록과 섞이지 않게 한다.</li>
   *   <li>{@code noDeposit == true}는 사용자가 [입금 없음 확인 (0원)]을 명시적으로 누른 기록이다. 옛 버전에서 저장된
   *       {@code amount == 0} 값은 {@code noDeposit == false}라 사용자가 확인하기 전까지 미입력으로 본다.</li>
   * </ul>
   */
  public static final class ActualDeposit {
    /** 귀속 월 키 yyyy-MM. */
    public String month = "";
    public long amount = 0L;
    /** v0.3.9: 기록 id(예: dep1). 옛 기록은 "". */
    public String id = "";
    /** v0.3.9: 입금일 ISO yyyy-MM-dd. 비었으면 "". */
    public String date = "";
    /** v0.3.9: 근무지 범위 — null = 옛 기록(구분 없음), "" = 전체 근무지, 그 밖 = 근무지 id. */
    public String workplaceId = null;
    /** v0.3.9: 정산 시작일 1~28. 0 = 옛 기록(구분 없음). */
    public int periodStartDay = 0;
    /** v0.3.9: 정산 기간 프리셋(""=기본, "prev16"). null = 옛 기록(구분 없음). */
    public String periodMode = null;
    /** v0.3.9: 사용자가 명시적으로 "입금 없음 확인(0원)"을 누른 기록인지. */
    public boolean noDeposit = false;

    public ActualDeposit() {}

    /** 옛 버전의 월별 기록 — 근무지·정산 기간 구분 없음(하위 호환). */
    public ActualDeposit(String month, long amount) {
      this.month = PayAdjustment.normalizeMonth(month);
      // v0.2.8: 백업 저장 때 잘리는 상한(PayStore.MAX_ADJUSTMENT_AMOUNT)과 같은 값으로 바로 맞춰
      // 기기 안 값과 백업·재시동 뒤 값이 어긋나지 않게 한다.
      this.amount = Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, amount));
    }

    /** v0.3.9: 근무지·정산 기간이 붙은 입금 기록 한 건. {@code noDeposit}이면 금액은 0이다. */
    public ActualDeposit(String id, String month, String date, long amount, String workplaceId,
        int periodStartDay, String periodMode, boolean noDeposit) {
      this.id = id == null ? "" : id;
      this.month = PayAdjustment.normalizeMonth(month);
      this.date = cleanDate(date);
      this.workplaceId = workplaceId == null ? "" : workplaceId;
      this.periodStartDay = PayCycle.normalizeStartDay(periodStartDay);
      this.periodMode = PayPeriod.normalizeMode(periodMode);
      this.noDeposit = noDeposit;
      this.amount = noDeposit ? 0L : Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, amount));
    }

    public ActualDeposit copy() {
      ActualDeposit d = new ActualDeposit();
      d.month = month;
      d.amount = amount;
      d.id = id == null ? "" : id;
      d.date = date == null ? "" : date;
      d.workplaceId = workplaceId;
      d.periodStartDay = periodStartDay;
      d.periodMode = periodMode;
      d.noDeposit = noDeposit;
      return d;
    }

    /** v0.3.9: 옛 버전의 월별 기록(근무지·정산 기간 구분 없음)인지. */
    public boolean legacyScope() {
      return workplaceId == null && periodStartDay == 0 && periodMode == null;
    }

    /** v0.3.9: 이 기록이 차지하는 금액 — "입금 없음 확인"은 0원. */
    public long countedAmount() {
      if (noDeposit) return 0L;
      return Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, amount));
    }

    /** v0.3.9: 화면 한 줄 이름 — "2026-12-10 · 600,000원" / "날짜 없음 · 600,000원" / "입금 없음 확인(0원)". */
    public String recordLabel() {
      if (noDeposit) return "입금 없음 확인(0원)";
      String when = date == null || date.isEmpty() ? "날짜 없음" : date;
      return when + " · " + PayRules.won(countedAmount()) + "원";
    }
  }

  /** v0.3.9: 미입력 상태의 안내 문구(차이를 지어내지 않는다). */
  public static final String UNENTERED_HINT = "실제 입금액을 입력하면 차이를 보여 줍니다";
  /** v0.3.9: 사용자가 명시적으로 확인한 "입금 없음(0원)" 상태의 이름. */
  public static final String CONFIRMED_NONE = "입금 없음 확인(0원)";

  /** 실제 입금액 − 예상 실수령액. 음수면 덜 들어옴, 양수면 더 들어옴. */
  public static long diff(long expectedNet, long actualDeposit) {
    return actualDeposit - expectedNet;
  }

  /**
   * v0.3.9: 차이 한 줄 — "일치 (0원)" / "덜 들어옴 (-XX,XXX원)" / "더 들어옴 (+XX,XXX원)".
   * 입금액이 0이어도 <b>입금 기록</b>으로서의 차이를 그대로 적는다(미입력·입금 없음 확인 판정은 호출부/DepositLedger).
   */
  public static String diffText(long expectedNet, long actualDeposit) {
    long d = diff(expectedNet, actualDeposit);
    if (d == 0L) return "일치 (0원)";
    if (d < 0L) return "덜 들어옴 (-" + PayRules.won(d == Long.MIN_VALUE ? Long.MAX_VALUE : -d) + "원)";
    return "더 들어옴 (+" + PayRules.won(d) + "원)";
  }

  /**
   * 차이 한 줄 — "일치 (0원)" / "덜 들어옴 (-XX,XXX원)" / "더 들어옴 (+XX,XXX원)".
   * 입금액 0 이하면 안내(미입력).
   */
  public static String deltaLabel(long expectedNet, long actualDeposit) {
    return deltaLabel(expectedNet, actualDeposit, false);
  }

  /**
   * v0.3.9: 미입력 / 입금 없음 확인(0원) / 입금 기록 3상태를 구분하는 차이 한 줄.
   * {@code confirmedNoDeposit}이 true이고 입금액이 0 이하면 "입금 없음 확인(0원) · 덜 들어옴 (-전액)"으로 적고,
   * 아니면 입금액이 0 이하일 때 안내만 보여 준다(예상 차이를 미지급 확정으로 표현하지 않는다).
   */
  public static String deltaLabel(long expectedNet, long actualDeposit, boolean confirmedNoDeposit) {
    if (actualDeposit <= 0L) {
      if (confirmedNoDeposit) return CONFIRMED_NONE + " · " + diffText(expectedNet, 0L);
      return UNENTERED_HINT;
    }
    return diffText(expectedNet, actualDeposit);
  }

  /** 상태 색 구분용: 0=입력 전, 1=일치, 2=덜 들어옴(경고), 3=더 들어옴. */
  public static int deltaTone(long expectedNet, long actualDeposit) {
    return deltaTone(expectedNet, actualDeposit, false);
  }

  /** v0.3.9: 3상태 색 구분 — 입금 없음 확인(0원)은 차이(전액 부족)로 본다. */
  public static int deltaTone(long expectedNet, long actualDeposit, boolean confirmedNoDeposit) {
    if (actualDeposit <= 0L && !confirmedNoDeposit) return 0;
    long d = diff(expectedNet, actualDeposit);
    if (d == 0L) return 1;
    return d < 0L ? 2 : 3;
  }

  /** v0.3.9: 입금일 ISO yyyy-MM-dd 정리 — 잘못된 날짜는 ""(1900~2999만). */
  public static String cleanDate(String raw) {
    if (raw == null) return "";
    String s = raw.trim();
    if (s.length() != 10 || s.charAt(4) != '-' || s.charAt(7) != '-') return "";
    for (int i = 0; i < 10; i++) {
      if (i == 4 || i == 7) continue;
      char c = s.charAt(i);
      if (c < '0' || c > '9') return "";
    }
    try {
      int y = Integer.parseInt(s.substring(0, 4));
      int m = Integer.parseInt(s.substring(5, 7));
      int d = Integer.parseInt(s.substring(8, 10));
      if (y < 1900 || y > 2999) return "";
      java.time.LocalDate.of(y, m, d);
      return s;
    } catch (RuntimeException e) {
      return "";
    }
  }

  /**
   * v0.3.5: 결근 차감 전 지급 합 — PayCalculator가 세전을 계산할 때 더하는 지급 항목 그대로다.
   * (기본급·유급휴가·연장·야간·휴일·특근·주휴·식대·월 고정 수당·월 고정 식대(비과세)·추가 지급)
   */
  public static long payBeforeAbsence(PayCalculator.Result r) {
    if (r == null) return 0L;
    return payBeforeAbsence(r.basePay, r.paidLeavePay, r.overtimeExtra, r.nightExtra, r.holidayExtra,
        r.specialWorkExtra, r.weeklyAllowance, r.mealAllowance, r.fixedAllowance, r.fixedMealNonTax,
        r.adjustAddTaxable, r.adjustAddNonTax);
  }

  /** v0.3.6: 근무지 한 곳의 결근 차감 전 지급 합 — PayCalculator의 t.gross 식과 같은 항목이다. */
  public static long payBeforeAbsence(PayCalculator.WorkplaceTotal t) {
    if (t == null) return 0L;
    return payBeforeAbsence(t.basePay, t.paidLeavePay, t.overtimeExtra, t.nightExtra, t.holidayExtra,
        t.specialWorkExtra, t.weeklyAllowance, t.mealAllowance, t.fixedAllowance, t.fixedMealNonTax,
        t.adjustAddTaxable, t.adjustAddNonTax);
  }

  private static long payBeforeAbsence(long basePay, long paidLeavePay, long overtimeExtra, long nightExtra,
      long holidayExtra, long specialWorkExtra, long weeklyAllowance, long mealAllowance, long fixedAllowance,
      long fixedMealNonTax, long adjustAddTaxable, long adjustAddNonTax) {
    long sum = 0L;
    sum = addSaturated(sum, basePay);
    sum = addSaturated(sum, paidLeavePay);
    sum = addSaturated(sum, overtimeExtra);
    sum = addSaturated(sum, nightExtra);
    sum = addSaturated(sum, holidayExtra);
    sum = addSaturated(sum, specialWorkExtra);
    sum = addSaturated(sum, weeklyAllowance);
    sum = addSaturated(sum, mealAllowance);
    sum = addSaturated(sum, fixedAllowance);
    sum = addSaturated(sum, fixedMealNonTax);
    sum = addSaturated(sum, adjustAddTaxable);
    sum = addSaturated(sum, adjustAddNonTax);
    return sum;
  }

  /**
   * v0.3.5: 명세서에 보여 줄 결근 차감액. PayCalculator는 세전(gross)을 0 미만으로 내리지 않으므로
   * (예: 결근만 있고 지급이 없는 달) 차감이 지급분보다 크면 지급분까지만 반영한다.
   * 이렇게 해야 "지급 합 − 결근 차감 = 세전 합계"가 어떤 달에도 1원까지 맞는다(0이면 명세서 줄을 그리지 않는다).
   * v0.3.6: 한도는 <b>근무지마다</b> 따로 적용한다 — PayCalculator가 t.gross를 근무지별로 0에서 자르므로,
   * 전체 합끼리 비교하면(예: A는 지급 82,560·결근 0, B는 지급 0·결근 50,000 → 세전 82,560) B의 결근 차감이
   * A의 지급으로 되살아나 "지급 합 − 결근 차감 = 세전 합계"가 깨졌다.
   */
  public static long effectiveAbsenceDeduct(PayCalculator.Result r) {
    if (r == null) return 0L;
    if (r.workplaces == null || r.workplaces.isEmpty()) {
      long d = Math.max(0L, r.absenceDeduct);
      if (d <= 0L) return 0L;
      return Math.min(d, payBeforeAbsence(r));
    }
    long sum = 0L;
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      long e = effectiveAbsenceDeduct(t);
      if (e > 0L) sum = addSaturated(sum, e);
    }
    return sum;
  }

  /** v0.3.6: 근무지 한 곳의 결근 차감 한도 — 그 근무지 지급 합까지만. */
  public static long effectiveAbsenceDeduct(PayCalculator.WorkplaceTotal t) {
    if (t == null) return 0L;
    long d = Math.max(0L, t.absenceDeduct);
    if (d <= 0L) return 0L;
    return Math.min(d, payBeforeAbsence(t));
  }

  /** v0.3.5: 결근 차감이 지급분 한도에 걸려 명세서 금액을 깎았는지. */
  public static boolean absenceCapped(PayCalculator.Result r) {
    if (r == null) return false;
    long d = Math.max(0L, r.absenceDeduct);
    return d > 0L && effectiveAbsenceDeduct(r) < d;
  }

  private static long addSaturated(long a, long b) {
    long x = Math.max(0L, a);
    long y = Math.max(0L, b);
    if (x > Long.MAX_VALUE - y) return Long.MAX_VALUE;
    return x + y;
  }

  /**
   * 명세서 텍스트 복사용 본문 — 예상 금액이라도 항목별 합계를 한눈에 보여 준다.
   * 예: "2026년 12월 예상 급여명세서\n[지급] 기본급 …\n[공제] …\n[실수령] …".
   */
  public static String text(int year, int month, PayCalculator.Result r) {
    return text(year, month, r, null);
  }

  /**
   * v0.3.9: 실제 입금 비교(미입력 / 입금 없음 확인(0원) / 분할 입금 합계·차이)를 덧붙인 명세서 텍스트.
   * {@code deposit}이 null이면 v0.3.8과 같은 명세서(실제 입금 절 없음)다.
   */
  public static String text(int year, int month, PayCalculator.Result r, DepositLedger.Summary deposit) {
    StringBuilder sb = new StringBuilder();
    sb.append(year).append("년 ").append(month).append("월 예상 급여명세서\n");
    if (r == null) return sb.toString();
    // v0.3.2: 적용 정산 기간을 명세서 맨 위에 적는다(예: "정산 기간: 2026-11-16 ~ 2026-12-15").
    if (r.from != null && r.toExclusive != null && r.toExclusive.isAfter(r.from)) {
      sb.append("정산 기간: ").append(PayCycle.rangeLabel(r.from, r.toExclusive)).append('\n');
    }
    sb.append("[지급]\n");
    line(sb, "기본급", r.basePay);
    line(sb, "월 고정 수당", r.fixedAllowance);
    line(sb, "월 비과세 식대", r.fixedMealNonTax);
    line(sb, "연장수당 (1.5배)", r.overtimeExtra);
    line(sb, "야간수당 (0.5배)", r.nightExtra);
    line(sb, "특근수당", r.specialWorkExtra);
    line(sb, "휴일수당", r.holidayExtra);
    line(sb, "주휴수당", r.weeklyAllowance);
    line(sb, "식대·수당", r.mealAllowance);
    line(sb, "유급 휴가", r.paidLeavePay);
    line(sb, "추가 지급", r.adjustAddTaxable + r.adjustAddNonTax);
    // v0.3.4: 결근 차감은 계산 결과(PayCalculator)에서 세전(gross) 안에서 이미 빠져 있다 —
    // 공제 내역에 두면 지급 항목 합 ≠ 세전 합계, 공제 합계 ≠ 공제 합계가 되어 명세서가 스스로 안 맞는다.
    // 세전 합계 앞에 음수 지급 줄로 놓으면 지급 합 − 결근 차감 = 세전 합계, 세전 − 공제 합계 = 실수령액이 1원까지 맞는다.
    // v0.3.5: 세전이 0으로 잘리는 달(결근만 있고 지급이 없음)에는 차감을 지급분까지만 보여 주어 합이 계속 맞는다.
    line(sb, absenceCapped(r) ? "결근 차감(지급분까지)" : "결근 차감", -effectiveAbsenceDeduct(r));
    line(sb, "세전 합계", r.gross);
    sb.append("[공제]\n");
    line(sb, "세금 (3.3% 등)", r.deductions.incomeTax + r.deductions.localTax);
    line(sb, "4대보험", r.deductions.pension + r.deductions.health + r.deductions.longTermCare + r.deductions.employment);
    line(sb, "추가 차감 (가불 등)", r.adjustDeduct);
    line(sb, "공제 합계", r.deduction + r.adjustDeduct);
    sb.append("[예상 실수령액] ").append(PayRules.won(r.net)).append("원\n");
    if (deposit != null) {
      sb.append(deposit.textLines());
    }
    return sb.toString();
  }

  private static void line(StringBuilder sb, String label, long amount) {
    if (amount == 0L) return;
    sb.append("- ").append(label).append(" ").append(PayRules.won(amount)).append("원\n");
  }
}
