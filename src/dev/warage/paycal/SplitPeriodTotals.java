// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.6 — 근무지마다 정산 기간이 다를 때 근무지별 기간으로 계산한 합계 (순수 Java, 자체 벤치마크 발굴).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 근무지마다 정산 기간(시작일·정산 기간 프리셋)이 다를 때, <b>각 근무지의 기간으로 따로 계산해 합친</b> 이번 정산 월 합계.
 *
 * <p>자체 벤치마크 발굴: 알바 급여·근태 앱(Tica) 리뷰에서 「여러 일을 하다 보면 급여 계산 기간이 조금씩 다른 경우가 있는데
 * 총 급여는 단일 기간으로만 알 수 있어서 제 실제 한 달 급여 계산을 할 수 없다」는 불편이 나왔습니다.
 * PayCal은 근무지마다 정산 시작일({@link Workplace#payStartDay})과 기간 프리셋({@link Workplace#payPeriodMode})을
 * 저장하고 {@link PayPeriod#rangeFor(int, int, Workplace)}가 근무지 기준 기간을 돌려주지만, 「전체」 보기의 정산 요약은
 * 첫 근무지의 기간 하나로 모든 근무지를 계산했습니다. 이 클래스는 근무지마다 자기 기간으로 {@link PayCalculator#calculate}를
 * 불러 합칩니다.
 *
 * <ul>
 *   <li>근무지별 몫: 그 근무지의 기간 + 그 근무지에 귀속된 추가 지급·차감만 반영한다.</li>
 *   <li>공통 추가 지급·차감(workplaceId 빈 값): 기준 근무지(필터가 있으면 그 근무지, 없으면 첫 근무지)의 기간으로 한 번만 반영하고
 *       공제 방식도 첫 근무지의 방식 — {@link PayCalculator}의 공통 추가 지급 규칙과 같다. 별도 <b>공통</b> 줄로 빼서
 *       근무지별 합 + 공통 = 합계가 1원까지 맞는다.</li>
 *   <li>모든 근무지의 기간이 같으면 정산 요약(전체 보기)과 세전·공제·추가 차감·실수령이 1원까지 같다.</li>
 *   <li>{@link #isMixedPeriods()}가 false(기간이 모두 같음)면 화면에서 따로 보여 줄 이유가 없어 카드에 넣지 않는다.</li>
 * </ul>
 */
public final class SplitPeriodTotals {
  public static final String COMMON_NAME = "공통";
  public static final String CAPTION =
      "정산 기간(시작일·프리셋)이 근무지마다 다를 때, 각 근무지의 기간으로 따로 계산해 합친 이번 정산 월 합계입니다. 기간이 같으면 정산 요약과 1원까지 같습니다.";

  private SplitPeriodTotals() {}

  /** 근무지 한 곳(또는 공통)의 몫. */
  public static final class Row {
    public String workplaceId = "";
    public String name = "";
    public boolean common;
    public LocalDate from;
    public LocalDate toExclusive;
    /** "11/16 ~ 12/15" — 그 근무지 기간의 짧은 표시. */
    public String periodLabel = "";
    public int minutes;
    public int workedDays;
    public int shiftCount;
    public long gross;
    public long deduction;
    public long adjustDeduct;
    public long net;

    public boolean hasRecord() {
      return shiftCount > 0 || minutes > 0 || workedDays > 0 || gross != 0L || net != 0L || adjustDeduct > 0L;
    }

    /** 표시 이름 — 근무지 이름, 비었으면 "공통" / "근무지". */
    public String label() {
      if (name != null && !name.isEmpty()) return name;
      return common ? COMMON_NAME : "근무지";
    }

    /**
     * 한 줄 — "카페 · 12/1 ~ 12/31 · 40시간 · 세전 430,360원 · 공제 3,470원 · 실수령 426,890원"
     * (공제·추가 차감이 0원이면 그 칸을 뺀다).
     */
    public String line() {
      StringBuilder sb = new StringBuilder();
      sb.append(label());
      if (periodLabel != null && !periodLabel.isEmpty()) sb.append(" · ").append(periodLabel);
      sb.append(" · ").append(PayRules.hoursLabel(minutes))
          .append(" · 세전 ").append(PayRules.won(gross)).append("원");
      if (deduction > 0L) sb.append(" · 공제 ").append(PayRules.won(deduction)).append("원");
      if (adjustDeduct > 0L) sb.append(" · 추가 차감 ").append(PayRules.won(adjustDeduct)).append("원");
      sb.append(" · 실수령 ").append(PayRules.won(net)).append("원");
      return sb.toString();
    }
  }

  /** 이번 정산 월의 근무지별 기간 합계 한 벌. */
  public static final class Summary {
    public int year;
    public int month;
    /** "전체 근무지" 또는 선택한 근무지 이름. */
    public String scopeLabel = YearSummary.ALL_SCOPE;
    /** 기준 기간(필터 근무지, 없으면 첫 근무지)의 짧은 표시. */
    public String referencePeriodLabel = "";
    /** 기록이 있는 근무지 줄(근무지 순서). */
    public final List<Row> rows = new ArrayList<>();
    /** 공통 추가 지급·차감 줄 — 없으면 null. */
    public Row common;
    public int minutes;
    public long gross;
    public long deduction;
    public long adjustDeduct;
    public long net;
    /** 근무지마다 정산 기간이 다른 곳이 하나라도 있는지. */
    public boolean mixedPeriods;

    public boolean hasRecord() {
      return minutes > 0 || gross != 0L || net != 0L || adjustDeduct > 0L;
    }

    /** "근무지별 정산 기간 합계 · 총 근무 40시간 · 세전 430,360원 · 실수령 426,890원" */
    public String headline() {
      return "근무지별 정산 기간 합계 · 총 근무 " + PayRules.hoursLabel(minutes) + " · 세전 "
          + PayRules.won(gross) + "원 · 실수령 " + PayRules.won(net) + "원";
    }

    /** 기간이 다를 때/같을 때의 안내 한 줄. */
    public String note() {
      if (mixedPeriods) {
        return "정산 기간이 근무지마다 달라 각 근무지의 기간으로 따로 계산했습니다. 기준 기간("
            + referencePeriodLabel + ") 기준 합계는 「정산 요약」 카드에 있습니다.";
      }
      return "모든 근무지의 정산 기간이 같습니다(" + referencePeriodLabel + ").";
    }
  }

  /**
   * 정산 월(year, month)의 근무지별 기간 합계를 만든다.
   * year는 1900~2999, month는 1~12로 보정한다. filterWorkplaceId가 비어 있으면 등록된 모든 근무지를 계산한다.
   */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      int year, int month, String filterWorkplaceId) {
    Summary s = new Summary();
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    s.year = y;
    s.month = m;
    String key = PayAdjustment.monthKey(y, m);
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;

    List<Workplace> scope = new ArrayList<>();
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null || w.id == null) continue;
        if (filter != null && !filter.equals(w.id)) continue;
        scope.add(w);
      }
    }
    Workplace refW = scope.isEmpty() ? null : scope.get(0);
    LocalDate[] refRange = refW != null ? PayPeriod.rangeFor(y, m, refW) : PayPeriod.rangeFor(y, m, 1, PayPeriod.MODE_DEFAULT);
    s.referencePeriodLabel = PayPeriod.compactRange(refRange[0], refRange[1]);
    if (filter == null) {
      s.scopeLabel = YearSummary.ALL_SCOPE;
    } else if (refW == null) {
      s.scopeLabel = "선택 근무지";
    } else {
      s.scopeLabel = refW.name == null || refW.name.isEmpty() ? "선택 근무지" : refW.name;
    }

    for (Workplace w : scope) {
      LocalDate[] range = PayPeriod.rangeFor(y, m, w);
      List<PayAdjustment> own = new ArrayList<>();
      if (adjustments != null) {
        for (PayAdjustment a : adjustments) {
          if (a == null || a.workplaceId == null || !a.workplaceId.equals(w.id)) continue;
          if (!key.equals(PayAdjustment.normalizeMonth(a.month))) continue;
          own.add(a);
        }
      }
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], w.id, own, key);
      Row row = new Row();
      row.workplaceId = w.id;
      row.name = w.name == null ? "" : w.name;
      row.from = range[0];
      row.toExclusive = range[1];
      row.periodLabel = PayPeriod.compactRange(range[0], range[1]);
      row.minutes = Math.max(0, r.minutes);
      row.workedDays = Math.max(0, r.workedDays);
      row.shiftCount = Math.max(0, r.shiftCount);
      row.gross = r.gross;
      row.deduction = Math.max(0L, r.deduction);
      row.adjustDeduct = Math.max(0L, r.adjustDeduct);
      row.net = r.net;
      if (!sameRange(range, refRange)) s.mixedPeriods = true;
      if (row.hasRecord()) {
        s.rows.add(row);
        s.minutes = addInt(s.minutes, row.minutes);
        s.gross = addLong(s.gross, row.gross);
        s.deduction = addLong(s.deduction, row.deduction);
        s.adjustDeduct = addLong(s.adjustDeduct, row.adjustDeduct);
        s.net = addLong(s.net, row.net);
      }
    }

    // 공통 추가 지급·차감(workplaceId 빈 값): 기준 근무지의 기간으로 한 번만, 공제 방식도 기준 근무지 —
    // PayCalculator의 공통 추가 지급 처리(첫 근무지 공제 방식으로 gTax에만 공제)와 같은 식을 그대로 쓴다.
    long gTax = 0L;
    long gNonTax = 0L;
    long gDeduct = 0L;
    if (adjustments != null) {
      for (PayAdjustment a : adjustments) {
        if (a == null) continue;
        if (a.workplaceId != null && !a.workplaceId.isEmpty()) continue;
        if (!key.equals(PayAdjustment.normalizeMonth(a.month))) continue;
        long amt = Math.max(0L, a.amount);
        if (a.deduct) gDeduct = addLong(gDeduct, amt);
        else if (a.taxable) gTax = addLong(gTax, amt);
        else gNonTax = addLong(gNonTax, amt);
      }
    }
    if (gTax > 0L || gNonTax > 0L || gDeduct > 0L) {
      Workplace primary = primaryWorkplace(workplaces, filter);
      String primaryTax = primary == null ? PayRules.TAX_NONE : PayRules.normalizeTaxMode(primary.taxMode);
      long commonDed = gTax > 0L ? PayCalculator.deductionsFor(primaryTax, gTax).total : 0L;
      long commonGross = addLong(gTax, gNonTax);
      Row c = new Row();
      c.common = true;
      c.name = COMMON_NAME;
      c.from = refRange[0];
      c.toExclusive = refRange[1];
      c.periodLabel = s.referencePeriodLabel;
      c.minutes = 0;
      c.gross = commonGross;
      c.deduction = commonDed;
      c.adjustDeduct = gDeduct;
      c.net = subLong(subLong(commonGross, commonDed), gDeduct);
      if (c.gross != 0L || c.deduction != 0L || c.adjustDeduct > 0L || c.net != 0L) {
        s.common = c;
        s.gross = addLong(s.gross, c.gross);
        s.deduction = addLong(s.deduction, c.deduction);
        s.adjustDeduct = addLong(s.adjustDeduct, c.adjustDeduct);
        s.net = addLong(s.net, c.net);
      }
    }
    return s;
  }

  /** 공통 추가 지급의 공제 방식 기준 근무지 — 필터가 있으면 그 근무지(없으면 null), 없으면 첫 근무지. */
  private static Workplace primaryWorkplace(List<Workplace> workplaces, String filter) {
    if (workplaces == null) return null;
    if (filter != null) {
      for (Workplace w : workplaces) {
        if (w != null && filter.equals(w.id)) return w;
      }
      return null;
    }
    for (Workplace w : workplaces) {
      if (w != null && w.id != null) return w;
    }
    return null;
  }

  private static boolean sameRange(LocalDate[] a, LocalDate[] b) {
    if (a == null || b == null || a.length < 2 || b.length < 2) return a == b;
    return a[0].equals(b[0]) && a[1].equals(b[1]);
  }

  private static int addInt(int a, int b) {
    long sum = (long) a + (long) b;
    if (sum > Integer.MAX_VALUE) return Integer.MAX_VALUE;
    if (sum < Integer.MIN_VALUE) return Integer.MIN_VALUE;
    return (int) sum;
  }

  private static long addLong(long a, long b) {
    long sum = a + b;
    if (((a ^ sum) & (b ^ sum)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return sum;
  }

  private static long subLong(long a, long b) {
    long sum = a - b;
    if (((a ^ b) & (a ^ sum)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return sum;
  }
}
