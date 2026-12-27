// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.5 — 공제 방식별 실수령 비교(3.3% · 4대보험 · 공제 없음) (순수 Java, 자체 벤치마크 발굴).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.List;

/**
 * 같은 정산 금액에 <b>공제 방식만 바꾸면 실수령이 얼마인지</b>를 나란히 비교한다 — 3.3% 공제 · 4대보험 · 공제 없음.
 *
 * <p>자체 벤치마크 발굴: 알바 급여 앱 리뷰·비교 글에서 「4대보험과 3.3% 중 하나를 고를 수 있지만 어느 쪽이 얼마 남는지
 * 한눈에 안 보인다」는 점이 반복됐다. PayCal에는 근무지별 공제 방식 설정은 있었지만 현재 과세 대상 금액을
 * 세 방식으로 각각 계산해 나란히 보여 주는 화면이 없어서 추가했다.
 *
 * <ul>
 *   <li>과세 대상 = 정산 결과의 {@code r.taxable}(이미 출근일 식대·월 고정 식대 비과세 몫·비과세 추가 지급을 뺀 금액).</li>
 *   <li>공제는 {@link PayCalculator#deductionsFor}(mode, taxable)를 그대로 불러 세전 → 실수령 계산과 같은 식을 쓴다.</li>
 *   <li>실수령 = 세전 − 공제 − 추가 차감(가불 등, 세 방식에 똑같이 반영).</li>
 *   <li>참고 비교다 — 실제 공제는 근무지마다 설정한 공제 방식·계약 형태에 따라 달라진다({@link #NOTE}).</li>
 * </ul>
 */
public final class TaxCompare {
  private TaxCompare() {}

  /** 카드 아래 안내. */
  public static final String NOTE = "같은 과세 대상 금액에 공제 방식만 바꿔 계산한 참고 비교입니다. 실제 공제는 계약 형태·근무지 설정에 따라 달라집니다.";

  /** 공제 방식 한 가지의 결과. */
  public static final class Option {
    public String mode = PayRules.TAX_NONE;
    /** 이 방식으로 과세 대상에 붙는 공제 합(원). */
    public long deduction;
    /** 세전 − 공제 − 추가 차감. */
    public long net;
    /** 이번 정산에서 쓰는 공제 방식인지. */
    public boolean current;

    /** "3.3% 공제" / "4대보험" / "공제 없음" */
    public String label() {
      return PayRules.taxModeLabel(mode);
    }

    /** "3.3% 공제 · 공제 85,300원 · 실수령 2,500,000원" (+ " · 이번 정산 기준"). 공제 0원이면 공제 칸을 뺀다. */
    public String line() {
      StringBuilder sb = new StringBuilder(label());
      if (deduction != 0L) sb.append(" · 공제 ").append(PayRules.won(deduction)).append("원");
      sb.append(" · 실수령 ").append(PayRules.won(net)).append("원");
      if (current) sb.append(" · 이번 정산 기준");
      return sb.toString();
    }

    /** 화면 읽기용. */
    public String accessibilityLabel() {
      StringBuilder sb = new StringBuilder(label());
      if (deduction != 0L) sb.append(", 공제 ").append(PayRules.won(deduction)).append("원");
      sb.append(", 실수령 ").append(PayRules.won(net)).append("원");
      if (current) sb.append(", 이번 정산 기준");
      return sb.toString();
    }
  }

  /** 세 방식 비교 한 벌. */
  public static final class Comparison {
    public long gross;
    public long taxable;
    public long nonTaxable;
    public long adjustDeduct;
    public String currentMode = PayRules.TAX_NONE;
    public final List<Option> options = new ArrayList<>();

    /** 과세 대상이 없어 모든 공제가 0인지. */
    public boolean noDeduction() {
      if (taxable <= 0L) return true;
      for (Option o : options) if (o.deduction != 0L) return false;
      return true;
    }

    /** 공제 방식의 결과 — 모르는 방식이면 null. */
    public Option option(String mode) {
      String m = PayRules.normalizeTaxMode(mode);
      for (Option o : options) if (o.mode.equals(m)) return o;
      return null;
    }

    /** 실수령이 가장 많은 방식 — 같으면 공제가 적은 쪽(목록 순서). */
    public Option best() {
      Option best = null;
      for (Option o : options) {
        if (best == null || o.net > best.net || (o.net == best.net && o.deduction < best.deduction)) best = o;
      }
      return best;
    }

    /** 이번 정산에서 쓰는 공제 방식의 결과(없으면 null). */
    public Option current() {
      return option(currentMode);
    }

    /** "3.3% 공제와 4대보험 실수령 차이: 4대보험 실수령이 3.3% 공제보다 50,000원 적습니다 · 공제 없음이 가장 많습니다" */
    public String differenceLine() {
      Option free = option(PayRules.TAX_FREELANCE);
      Option ins = option(PayRules.TAX_INSURANCE);
      Option none = option(PayRules.TAX_NONE);
      if (free == null || ins == null || none == null) return "";
      if (free.net == ins.net && ins.net == none.net) {
        return "세 방식 모두 실수령 " + PayRules.won(none.net) + "원으로 같습니다";
      }
      StringBuilder sb = new StringBuilder();
      long d = ins.net - free.net;
      if (d == 0L) {
        sb.append("3.3% 공제와 4대보험 실수령이 같습니다");
      } else if (d > 0L) {
        sb.append("4대보험 실수령이 3.3% 공제보다 ").append(PayRules.won(d)).append("원 많습니다");
      } else if (d == Long.MIN_VALUE) {
        sb.append("4대보험 실수령이 3.3% 공제보다 ").append(PayRules.won(Long.MAX_VALUE)).append("원 적습니다");
      } else {
        sb.append("4대보험 실수령이 3.3% 공제보다 ").append(PayRules.won(-d)).append("원 적습니다");
      }
      Option best = best();
      if (best != null) sb.append(" · ").append(best.label()).append("이 가장 많습니다");
      return sb.toString();
    }

    /** "이번 정산 기준: 4대보험" */
    public String currentLine() {
      return "이번 정산 기준: " + PayRules.taxModeLabel(currentMode);
    }

    /** 화면 읽기용 문장 — 세 방식의 한 줄과 차이 줄을 이어 붙인다. */
    public String accessibilityLabel() {
      StringBuilder sb = new StringBuilder();
      for (Option o : options) {
        if (sb.length() > 0) sb.append(". ");
        sb.append(o.accessibilityLabel());
      }
      String diff = differenceLine();
      if (!diff.isEmpty()) sb.append(". ").append(diff);
      return sb.toString();
    }
  }

  /**
   * 정산 결과와 현재 공제 방식으로 세 방식 비교를 만든다. 결과가 null이면 null.
   * 현재 방식은 {@link PayRules#normalizeTaxMode}(currentMode)로 정리한다.
   */
  public static Comparison of(PayCalculator.Result r, String currentMode) {
    if (r == null) return null;
    Comparison c = new Comparison();
    c.gross = Math.max(0L, r.gross);
    c.taxable = Math.max(0L, Math.min(c.gross, r.taxable));
    c.nonTaxable = Math.max(0L, c.gross - c.taxable);
    c.adjustDeduct = Math.max(0L, r.adjustDeduct);
    c.currentMode = PayRules.normalizeTaxMode(currentMode);
    String[] modes = {PayRules.TAX_FREELANCE, PayRules.TAX_INSURANCE, PayRules.TAX_NONE};
    for (String mode : modes) {
      Option o = new Option();
      o.mode = mode;
      o.deduction = PayCalculator.deductionsFor(mode, c.taxable).total;
      o.net = c.gross - o.deduction - c.adjustDeduct;
      o.current = mode.equals(c.currentMode);
      c.options.add(o);
    }
    return c;
  }
}
