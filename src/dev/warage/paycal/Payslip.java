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

  /** 월별 실제 입금액 기록(예상 실수령액과 비교). */
  public static final class ActualDeposit {
    /** 귀속 월 키 yyyy-MM. */
    public String month = "";
    public long amount = 0L;

    public ActualDeposit() {}

    public ActualDeposit(String month, long amount) {
      this.month = PayAdjustment.normalizeMonth(month);
      // v0.2.8: 백업 저장 때 잘리는 상한(PayStore.MAX_ADJUSTMENT_AMOUNT)과 같은 값으로 바로 맞춰
      // 기기 안 값과 백업·재시동 뒤 값이 어긋나지 않게 한다.
      this.amount = Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, amount));
    }

    public ActualDeposit copy() {
      return new ActualDeposit(month, amount);
    }
  }

  /** 실제 입금액 − 예상 실수령액. 음수면 덜 들어옴, 양수면 더 들어옴. */
  public static long diff(long expectedNet, long actualDeposit) {
    return actualDeposit - expectedNet;
  }

  /** 차이 한 줄 — "일치 (0원)" / "덜 들어옴 (-XX,XXX원)" / "더 들어옴 (+XX,XXX원)". 입금액 0이면 안내. */
  public static String deltaLabel(long expectedNet, long actualDeposit) {
    if (actualDeposit <= 0L) return "실제 입금액을 입력하면 차이를 보여 줍니다";
    long d = diff(expectedNet, actualDeposit);
    if (d == 0L) return "일치 (0원)";
    if (d < 0L) return "덜 들어옴 (-" + PayRules.won(-d) + "원)";
    return "더 들어옴 (+" + PayRules.won(d) + "원)";
  }

  /** 상태 색 구분용: 0=입력 전, 1=일치, 2=덜 들어옴(경고), 3=더 들어옴. */
  public static int deltaTone(long expectedNet, long actualDeposit) {
    if (actualDeposit <= 0L) return 0;
    long d = diff(expectedNet, actualDeposit);
    if (d == 0L) return 1;
    return d < 0L ? 2 : 3;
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
    return sb.toString();
  }

  private static void line(StringBuilder sb, String label, long amount) {
    if (amount == 0L) return;
    sb.append("- ").append(label).append(" ").append(PayRules.won(amount)).append("원\n");
  }
}
