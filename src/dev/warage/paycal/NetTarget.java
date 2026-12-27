// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.4 — 목표 실수령액 역산(원하는 실수령액 → 필요한 세전 급여) (순수 Java, 자체 벤치마크 발굴).
package dev.warage.paycal;

/**
 * 「원하는 실수령액(목표)을 받으려면 세전으로 얼마여야 하나」를 역산한다.
 *
 * <p>자체 벤치마크 발굴: 알바 급여 앱 리뷰에서 「계산 옵션이 명세서와 안 맞아 대조가 어렵다」, 「세금이 얼마 빠지는지
 * 한눈에 안 보인다」는 불편이 반복됐다. PayCal은 이미 세전 → 실수령을 계산하므로, 그 <b>반대 방향</b>을 같은 공제 식으로
 * 풀어 「목표 실수령 250만 원 → 세전 약 2,690,000원 · 4대보험」처럼 필요한 세전 금액과 통상시급을 보여 준다.
 *
 * <ul>
 *   <li>공제는 {@link PayCalculator#deductionsFor}(taxMode, 과세 대상)을 <b>그대로</b> 불러 계산한다 —
 *       3.3%(소득세 3% + 지방소득세 0.3%)·4대보험(국민연금·건강·장기요양·고용) 모두 PayCalculator와 1원도 다르지 않다.</li>
 *   <li>과세 대상 = 세전 − 비과세(월 고정 식대 중 20만 원까지·출근일 식대·비과세 추가 지급). 생산자는 비과세 합만 넘기면 된다.</li>
 *   <li>실수령 = 세전 − 공제. 공제는 10원 미만 절사라 계단식이므로, 목표 이상을 주는 <b>가장 작은</b> 세전을 이분 탐색으로 찾는다.</li>
 *   <li>세전 상한({@link #MAX_MONTHLY_GROSS}, 10억 원)까지 올려도 목표에 못 미치면 reachable=false로 알린다.</li>
 * </ul>
 */
public final class NetTarget {
  /** 탐색하는 세전 월급 상한(원) — 저장 한도(PayStore.MAX_ADJUSTMENT_AMOUNT)와 같은 1억의 10배. */
  public static final long MAX_MONTHLY_GROSS = 1_000_000_000L;

  /**
   * v0.3.5: 이분 탐색으로 찾은 세전에서 아래로 되짚어 보는 최대 폭(원).
   * 공제는 보험마다 10원 미만 절사(floor10)라 세전 +1원에서 공제가 10~40원 튀어 실수령이 39원까지 내려가는
   * 계단이 있다 — 실수령은 세전에 대해 단조 비감소가 아니어서 이분 탐색 결과가 가장 작은 세전이 아닐 수 있다.
   * 4대보험 합계 요율 9.72% 기준으로 목표를 주는 가장 작은 세전과의 거리는 49원을 넘지 않지만, 여유 있게 128원까지 되짚는다.
   */
  static final long LOOKBACK_STEP = 128L;

  private NetTarget() {}

  /** 역산 결과 한 건. */
  public static final class Quote {
    /** 목표 실수령액(원, 0~1억). */
    public long targetNet;
    /** 목표 이상을 받는 가장 작은 세전 금액(원). reachable=false면 상한. */
    public long gross;
    /** v0.3.5: 이 역산에 쓴 세전 탐색 상한(원). 안내 문구가 실제 상한을 가리키게 한다. */
    public long limitGross;
    /** 과세 대상 = 세전 − 비과세. */
    public long taxable;
    /** 공제 합계(원). */
    public long deduction;
    /** gross로 받는 실수령액(원) — targetNet 이상이면서 가장 가깝다. */
    public long net;
    /** 반영한 비과세 합(원). */
    public long nonTaxable;
    /** 공제 방식(none / freelance / insurance). */
    public String taxMode = PayRules.TAX_NONE;
    /** 목표에 닿았는지. */
    public boolean reachable;
    /** 정확히 일치(net == targetNet)하는지. */
    public boolean exact;

    /** 목표보다 얼마 더 들어오는지(0 이상). */
    public long extra() {
      return Math.max(0L, net - targetNet);
    }

    /** 통상시급 환산 — 세전 ÷ 209시간 반올림(PayRules.salaryHourlyRate와 같은 식). */
    public long hourlyRate() {
      return PayRules.salaryHourlyRate(gross);
    }

    /** 한 줄 요약 — "목표 실수령 2,500,000원 → 세전 2,690,000원 · 공제 190,000원 (4대보험, 비과세 200,000원 반영)". */
    public String line() {
      if (!reachable) {
        // v0.3.5: 예전에는 항상 MAX_MONTHLY_GROSS(10억)를 적어, 더 작은 상한(예: 100만 원)으로 풀어도
        // "세전 10억 원에서도 닿지 않는다"고 잘못 안내했다 — 실제 탐색 상한(limitGross)을 적는다.
        return "목표 실수령 " + PayRules.won(targetNet) + "원은 세전 " + PayRules.won(limitGross)
            + "원에서도 닿지 않습니다 (" + PayRules.taxModeLabel(taxMode) + ")";
      }
      StringBuilder sb = new StringBuilder();
      sb.append("목표 실수령 ").append(PayRules.won(targetNet)).append("원 → 세전 ")
          .append(PayRules.won(gross)).append("원 · 공제 ").append(PayRules.won(deduction)).append("원 (")
          .append(PayRules.taxModeLabel(taxMode));
      if (nonTaxable > 0) sb.append(", 비과세 ").append(PayRules.won(nonTaxable)).append("원 반영");
      sb.append(')');
      if (!exact && extra() > 0) sb.append(" · 목표보다 ").append(PayRules.won(extra())).append("원 더 들어옴");
      return sb.toString();
    }

    /** 보조 한 줄 — "통상시급 약 12,871원 (209시간 기준) · 공제율 7.07%". */
    public String detailLine() {
      if (!reachable || gross <= 0) return "";
      String pct = deduction <= 0 ? "0%" : String.format(java.util.Locale.ROOT, "%.2f%%", deduction * 100.0 / gross);
      return "통상시급 약 " + PayRules.won(hourlyRate()) + "원 (209시간 기준) · 공제 " + pct;
    }

    /** 화면 읽기용 문장. */
    public String accessibilityLabel() {
      String l = line();
      String d = detailLine();
      return d.isEmpty() ? l : l + ". " + d;
    }
  }

  /** 공제 방식을 반영한 실수령액 — 세전 − 공제(과세 대상 = 세전 − 비과세). */
  public static long netOf(long gross, String taxMode, long nonTaxable) {
    long g = Math.max(0L, gross);
    long taxable = Math.max(0L, g - Math.max(0L, nonTaxable));
    return g - PayCalculator.deductionsFor(PayRules.normalizeTaxMode(taxMode), taxable).total;
  }

  /** 기본 상한(10억 원)으로 목표 실수령액을 역산한다. */
  public static Quote solve(long targetNet, String taxMode, long nonTaxable) {
    return solve(targetNet, taxMode, nonTaxable, MAX_MONTHLY_GROSS);
  }

  /**
   * 목표 실수령액 targetNet을 받는 가장 작은 세전 금액을 찾는다.
   *
   * @param taxMode    공제 방식(none / freelance / insurance — 그 밖은 none)
   * @param nonTaxable 비과세 합(출근일 식대 등) — 세전에서 빼고 과세 대상만 공제한다. 0 미만은 0.
   * @param maxGross   탐색 상한(원). 0~{@link #MAX_MONTHLY_GROSS}로 자른다.
   */
  public static Quote solve(long targetNet, String taxMode, long nonTaxable, long maxGross) {
    Quote q = new Quote();
    q.taxMode = PayRules.normalizeTaxMode(taxMode);
    q.targetNet = Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, targetNet));
    q.nonTaxable = Math.max(0L, Math.min(MAX_MONTHLY_GROSS, nonTaxable));
    long hi = Math.max(0L, Math.min(MAX_MONTHLY_GROSS, maxGross));
    q.limitGross = hi;
    if (q.targetNet == 0L) {
      q.reachable = true;
      q.exact = true;
      q.gross = 0L;
      q.taxable = 0L;
      q.deduction = 0L;
      q.net = 0L;
      return q;
    }
    long topNet = netOf(hi, q.taxMode, q.nonTaxable);
    if (topNet < q.targetNet) {
      q.reachable = false;
      q.gross = hi;
      q.taxable = Math.max(0L, hi - q.nonTaxable);
      q.deduction = PayCalculator.deductionsFor(q.taxMode, q.taxable).total;
      q.net = topNet;
      return q;
    }
    // v0.3.5: 공제의 10원 절사 계단 때문에 netOf(gross)는 단조 비감소가 아니다(세전 +1원에서 실수령이 내려가는 구간이 있다).
    // 이분 탐색으로 목표 이상인 gross 하나를 잡은 뒤, 아래로 LOOKBACK_STEP원까지 되짚어 "목표 이상을 주는 가장 작은 세전"을
    // 찾는다. 실수령은 세전보다 클 수 없으므로 targetNet(또는 상한) 아래로는 내려가지 않는다.
    long floor = Math.min(q.targetNet, hi);
    long lo = floor;
    long high = hi;
    while (lo < high) {
      long mid = lo + (high - lo) / 2L;
      if (netOf(mid, q.taxMode, q.nonTaxable) >= q.targetNet) high = mid;
      else lo = mid + 1L;
    }
    long scanFrom = Math.max(floor, lo - LOOKBACK_STEP);
    for (long g = scanFrom; g < lo; g++) {
      if (netOf(g, q.taxMode, q.nonTaxable) >= q.targetNet) {
        lo = g;
        break;
      }
    }
    q.reachable = true;
    q.gross = lo;
    q.taxable = Math.max(0L, lo - q.nonTaxable);
    q.deduction = PayCalculator.deductionsFor(q.taxMode, q.taxable).total;
    q.net = lo - q.deduction;
    q.exact = q.net == q.targetNet;
    return q;
  }

  /**
   * 이번 정산 결과(Result)에서 비과세 합을 뽑는다 — 출근일 식대·월 고정 식대 비과세 몫·비과세 추가 지급.
   * 결과가 null이면 0.
   */
  public static long nonTaxableOf(PayCalculator.Result r) {
    if (r == null) return 0L;
    long a = Math.max(0L, r.mealAllowance);
    long b = Math.max(0L, r.fixedMealNonTaxFree);
    long c = Math.max(0L, r.adjustAddNonTax);
    if (a > Long.MAX_VALUE - b) return Long.MAX_VALUE;
    long ab = a + b;
    if (ab > Long.MAX_VALUE - c) return Long.MAX_VALUE;
    return ab + c;
  }
}
