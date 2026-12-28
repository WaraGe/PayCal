// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 월별 예상 실수령액 vs 실제 입금액 이력 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 최근 N개월(기본 12개월)의 <b>월별 예상 실수령액</b>과 이미 저장된 <b>실제 입금액</b>
 * ({@link PayData#deposits})을 나란히 비교하는 이력 모델.
 *
 * <ul>
 *   <li>예상 실수령액은 「급여·통계」 탭의 정산 카드와 <b>똑같은 식</b>으로 계산한다:
 *       {@link PayCycle#rangeFor}(정산 시작일) 기간 + 같은 근무지 필터 + 그 정산 월에 귀속된 추가 지급·차감
 *       ({@link PayCalculator#calculate}(…, adjustments, monthKey)).</li>
 *   <li>표에는 입금 기록이 있거나 근무·지급 기록이 있는 달만 최신 달부터 보여 준다.</li>
 *   <li>합계(일치/덜 들어옴/더 들어옴 횟수·차액 총합·예상 합계·실제 합계)는 <b>실제 입금액이 있는 달만</b>
 *       더한다(입금 전인 이번 달이 합계를 흔들지 않는다).</li>
 *   <li>차이 = 실제 입금액 − 예상 실수령액. 음수면 덜 들어옴, 양수면 더 들어옴, 0이면 일치.</li>
 *   <li>저장·백업 구조는 그대로 {@code deposits} 배열({@code month, amount})을 읽기만 한다 — 백업 JSON·변경
 *       지문({@link PayStore#backupSignature})·복원 검증과 100% 같은 값을 본다.</li>
 * </ul>
 */
public final class DepositHistory {
  /** 기본으로 보여 주는 개월 수. */
  public static final int DEFAULT_MONTHS = 12;
  public static final int MIN_MONTHS = 1;
  public static final int MAX_MONTHS = 24;

  /** 합계에 넣은 입금 기록이 없을 때의 안내. */
  public static final String EMPTY_HINT = "실제 입금액을 「내 예상 급여명세서」 카드에 저장하면 지난 12개월 예상 급여와 나란히 비교합니다.";

  // ---------------------------------------------------------------- table columns (360dp 휴대폰 ~ 태블릿)

  /** 표 왼쪽 '월' 칸 weight. */
  public static final float COL_MONTH_WEIGHT = 0.7f;
  /** '예상'·'실제'·'차이' 금액 칸 weight(세 칸 같음). */
  public static final float COL_AMOUNT_WEIGHT = 1.1f;
  /** 표 글자 크기(sp) — MainActivity.historyCell이 Views.pageText(11)로 그린다. */
  public static final float CELL_SP = 11f;

  /** 한 칸의 폭(dp) — 카드 내용 폭을 weight 비율로 나눈다. */
  public static float columnWidthDp(int screenWidthDp, float weight) {
    float total = COL_MONTH_WEIGHT + 3f * COL_AMOUNT_WEIGHT;
    if (total <= 0f || weight <= 0f) return 0f;
    return NarrowLayout.cardContentWidthDp(screenWidthDp) * weight / total;
  }

  /**
   * 11sp 표 글자(시스템 글꼴 1.25× 상한 포함)의 대략 폭(dp) — ASCII 숫자·기호는 0.62em, 한글은 1.0em.
   * 360dp 휴대폰에서도 일반 금액(예: "1,900,000"·"-50,000")이 칸 안에 들어가는지 테스트로 잠근다.
   */
  public static float cellTextWidthDp(String text) {
    if (text == null) return 0f;
    float em = CELL_SP * FontScale.PAGE_MAX;
    float w = 0f;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      w += (c < 0x80 ? 0.62f : 1.0f) * em;
    }
    return w;
  }

  private DepositHistory() {}

  /** 한 달치 비교 줄. */
  public static final class Row {
    public int year;
    public int month;
    /** 귀속 월 키 yyyy-MM. */
    public String monthKey = "";
    /** 같은 조건으로 계산한 예상 실수령액. */
    public long expectedNet;
    /** 저장된 실제 입금액(없으면 0). 입금 없음 확인(0원)이면 0. */
    public long actual;
    /** 입금 기록(금액>0 합계)이 있는 달. */
    public boolean hasDeposit;
    /** v0.3.9: 사용자가 "입금 없음 확인(0원)"으로 표시한 달(예상액 전액 차이). */
    public boolean confirmedAbsent;
    /** v0.3.9: 입금 기록 건수(분할 입금이면 2 이상). */
    public int depositCount;
    /** v0.3.9: DepositLedger 상태(0=미입력, 1=입금 없음 확인(0원), 2=입금 기록). */
    public int status;
    /** 입금 기록·입금 없음 확인이 있는 달만 유효한 차이(입금액 − 예상). */
    public long diff;
    /** 0=입금 전, 1=일치, 2=덜 들어옴, 3=더 들어옴 ({@link Payslip#deltaTone}). */
    public int tone;
    /** 그 달에 근무·지급 기록이 있는지(입금 기록이 없어도 표에 남기는 기준). */
    public boolean hasRecord;
    /** v0.3.2: 그 달 정산 기간의 짧은 표시 — "11/16 ~ 12/15". */
    public String periodLabel = "";

    /** 짧은 달 이름 — 기준 연도와 같으면 "12월", 다르면 "25.12". */
    public String shortLabel(int anchorYear) {
      if (year == anchorYear) return month + "월";
      return String.format(java.util.Locale.ROOT, "%02d.%02d", Math.floorMod(year, 100), month);
    }

    /** "2026년 12월" */
    public String label() {
      return year + "년 " + month + "월";
    }

    /** 예상 칸 글자 — "1,900,000". */
    public String expectedCell() {
      return DepositHistory.amountCell(expectedNet);
    }

    /** v0.3.9: 입금 기록 또는 입금 없음 확인(0원)이 있는 달인지. */
    public boolean hasStatus() {
      return hasDeposit || confirmedAbsent;
    }

    /** 실제 칸 글자 — 입금 상태 기록이 없으면 "—", 입금 없음 확인이면 "0". */
    public String actualCell() {
      return hasStatus() ? DepositHistory.amountCell(actual) : "—";
    }

    /** 차이 칸 글자 — 입금 상태 기록이 없으면 "—", 있으면 "0" / "+12,000" / "-50,000". */
    public String diffCell() {
      return hasStatus() ? DepositHistory.signedCell(diff) : "—";
    }

    /** 화면 읽기용 한 줄 설명. */
    public String contentLabel() {
      StringBuilder sb = new StringBuilder(label());
      sb.append(" · 예상 ").append(PayRules.won(expectedNet)).append("원");
      if (hasDeposit) {
        sb.append(" · 실제 ").append(PayRules.won(actual)).append("원");
        if (depositCount > 1) sb.append(" (입금 ").append(depositCount).append("건)");
        sb.append(" · ").append(Payslip.deltaLabel(expectedNet, actual));
      } else if (confirmedAbsent) {
        sb.append(" · ").append(Payslip.CONFIRMED_NONE).append(" · ").append(Payslip.diffText(expectedNet, 0L));
      } else {
        sb.append(" · 입금 기록 없음");
      }
      sb.append(" · 눌러서 이 달로 이동");
      return sb.toString();
    }
  }

  /** 최근 N개월 이력과 합계. */
  public static final class History {
    /** 최신 달이 맨 앞. */
    public final List<Row> rows = new ArrayList<>();
    public int anchorYear;
    public int anchorMonth;
    public int startDay;
    /** v0.3.2: 정산 기간 프리셋 모드({@link PayPeriod}). */
    public String periodMode = PayPeriod.MODE_DEFAULT;
    public int months;
    /** 실제 입금액이 있는 달 수(합계에 들어간 달 — 입금 없음 확인(0원) 포함). */
    public int counted;
    public int matched;
    public int under;
    public int over;
    /** v0.3.9: 그중 "입금 없음 확인(0원)"으로 표시한 달 수. */
    public int absent;
    /** 입금 기록이 있는 달의 차이 합계. */
    public long totalDiff;
    /** 입금 기록이 있는 달의 예상 실수령액 합계. */
    public long totalExpected;
    /** 입금 기록이 있는 달의 실제 입금액 합계. */
    public long totalActual;
    /** 최근 N개월 밖에 있어 표·합계에서 빠진 입금 기록 수(안내용). */
    public int depositsOutsideWindow;

    public boolean hasDepositRecord() {
      return counted > 0;
    }

    /**
     * v0.3.2: 지금 보고 있는 정산 월의 기간 한 줄 — 예: "내 정산 기간 · 12월 11/16 ~ 12/15 (전월 16일~당월 15일)".
     * 입금 기록이 없어도 누구나 보인다.
     */
    public String periodLine() {
      return "내 정산 기간 · " + anchorMonth + "월 " + PayPeriod.compactRange(
          PayPeriod.rangeFor(anchorYear, anchorMonth, startDay, periodMode)[0],
          PayPeriod.rangeFor(anchorYear, anchorMonth, startDay, periodMode)[1])
          + " (" + PayPeriod.describe(startDay, periodMode) + ")";
    }

    /** "입금 기록 3개월 · 일치 1 · 덜 들어옴 2 · 더 들어옴 0 · 차액 합계 -18,000원" (입금 없음 확인이 있으면 덧붙임) */
    public String summaryLine() {
      if (counted == 0) return "입금 기록 없음";
      return "입금 기록 " + counted + "개월 · 일치 " + matched + " · 덜 들어옴 " + under + " · 더 들어옴 " + over
          + " · 차액 합계 " + signedWon(totalDiff)
          + (absent > 0 ? " · 입금 없음 확인 " + absent + "개월" : "");
    }

    /** "최근 12개월(2026년 1월~2026년 12월) · 실제 입금액이 있는 달만 합계에 포함" */
    public String rangeLine() {
      if (rows.isEmpty()) {
        return "최근 " + months + "개월에 근무·입금 기록이 없습니다";
      }
      Row oldest = rows.get(rows.size() - 1);
      Row newest = rows.get(0);
      String span = oldest.year == newest.year
          ? newest.year + "년 " + oldest.month + "월~" + newest.month + "월"
          : oldest.year + "년 " + oldest.month + "월~" + newest.year + "년 " + newest.month + "월";
      String line = "최근 " + months + "개월 중 기록 " + rows.size() + "개월 (" + span + ") · 실제 입금액이 있는 달만 합계";
      if (depositsOutsideWindow > 0) line += " · 기간 밖 입금 기록 " + depositsOutsideWindow + "개월은 제외";
      return line;
    }
  }

  /** 월 키(yyyy-MM) 정리 — 잘못된 값이면 "". */
  public static String monthKey(int year, int month) {
    if (month < 1 || month > 12) return "";
    return PayAdjustment.monthKey(year, month);
  }

  /** 금액 칸 글자 — 콤마만, 단위 없음("1,900,000"). */
  public static String amountCell(long amount) {
    return PayRules.won(amount);
  }

  /** 차이 칸 글자 — "0" / "+12,000" / "-50,000". */
  public static String signedCell(long diff) {
    if (diff == 0L) return "0";
    if (diff > 0L) return "+" + PayRules.won(diff);
    if (diff == Long.MIN_VALUE) return "-" + PayRules.won(Long.MAX_VALUE);
    return "-" + PayRules.won(-diff);
  }

  /** 부호가 붙은 원 표시 — "0원" / "+12,000원" / "-50,000원". */
  public static String signedWon(long diff) {
    if (diff == 0L) return "0원";
    if (diff > 0L) return "+" + PayRules.won(diff) + "원";
    return PayRules.won(diff) + "원"; // PayRules.won은 음수에 '-'를 붙인다
  }

  /**
   * 최근 monthsCount개월(기준 연·월 포함 거꾸로)의 예상 vs 실제 입금액 이력을 만든다.
   * monthsCount가 0 이하면 12, 범위 밖이면 1~24로 자른다.
   */
  public static History of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, int startDay, String filterWorkplaceId,
      int anchorYear, int anchorMonth, int monthsCount) {
    return of(workplaces, shifts, adjustments, deposits, startDay, PayPeriod.MODE_DEFAULT, filterWorkplaceId,
        anchorYear, anchorMonth, monthsCount);
  }

  /**
   * v0.3.2: 정산 기간 프리셋({@code periodMode})을 반영해 최근 monthsCount개월의 예상 vs 실제 입금액 이력을 만든다.
   * 기본 모드는 기존과 같고, {@link PayPeriod#MODE_PREV16}이면 각 달이 전월 16일~당월 15일 기간으로 계산된다.
   */
  public static History of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, int startDay, String periodMode, String filterWorkplaceId,
      int anchorYear, int anchorMonth, int monthsCount) {
    History h = new History();
    int n = monthsCount <= 0 ? DEFAULT_MONTHS : Math.max(MIN_MONTHS, Math.min(MAX_MONTHS, monthsCount));
    int ay = Math.max(1900, Math.min(2999, anchorYear));
    int am = Math.max(1, Math.min(12, anchorMonth));
    h.anchorYear = ay;
    h.anchorMonth = am;
    h.startDay = PayCycle.normalizeStartDay(startDay);
    h.periodMode = PayPeriod.normalizeMode(periodMode);
    h.months = n;
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    LocalDate anchor = LocalDate.of(ay, am, 1);
    java.util.Set<String> windowKeys = new java.util.HashSet<>();
    for (int i = 0; i < n; i++) {
      LocalDate d = anchor.minusMonths(i);
      // v0.4.0: 1900년 경계 — 1900-01보다 앞선 달은 표시하지 않는다. 예전에는 PayPeriod.rangeFor가 연도를 1900으로
      // 보정해 1899-12 행이 1900-12의 근무·예상 급여를 그대로 보여 주었다(PeriodTotals·RecentMonths의 v0.3.6 수정과 같은 규칙).
      if (d.getYear() < 1900 || d.getYear() > 2999) continue;
      String key = PayAdjustment.monthKey(d.getYear(), d.getMonthValue());
      windowKeys.add(key);
      LocalDate[] range = PayPeriod.rangeFor(d.getYear(), d.getMonthValue(), h.startDay, h.periodMode);
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], filter,
          adjustments, key);
      Row row = new Row();
      row.year = d.getYear();
      row.month = d.getMonthValue();
      row.monthKey = key;
      row.periodLabel = PayPeriod.compactRange(range[0], range[1]);
      row.expectedNet = r.net;
      row.hasRecord = r.shiftCount > 0 || r.gross != 0L || r.net != 0L || r.adjustDeduct > 0L
          || r.appliedAdjustments.size() > 0 || r.workedDays > 0;
      // v0.3.9: 근무지·정산 기간별 분할 입금 합계와 "입금 없음 확인(0원)"을 DepositLedger로 대조한다.
      DepositLedger.Summary ds = DepositLedger.summarize(deposits, key, r.net, filter, h.startDay, h.periodMode);
      row.status = ds.status;
      row.depositCount = ds.count;
      if (ds.status == DepositLedger.STATUS_RECORDED) {
        row.hasDeposit = true;
        row.actual = ds.total;
        row.diff = ds.diff;
        row.tone = ds.tone;
      } else if (ds.status == DepositLedger.STATUS_ABSENT) {
        row.confirmedAbsent = true;
        row.actual = 0L;
        row.diff = ds.diff;
        row.tone = ds.tone;
      }
      if (row.hasStatus()) {
        h.counted++;
        if (row.tone == 1) h.matched++;
        else if (row.tone == 2) h.under++;
        else if (row.tone == 3) h.over++;
        if (row.confirmedAbsent) h.absent++;
        h.totalDiff += row.diff;
        h.totalExpected += r.net;
        h.totalActual += row.actual;
      }
      if (row.hasStatus() || row.hasRecord) h.rows.add(row);
    }
    if (deposits != null) {
      java.util.Set<String> seen = new java.util.HashSet<>();
      for (Payslip.ActualDeposit dep : deposits) {
        if (dep == null) continue;
        String key = PayAdjustment.normalizeMonth(dep.month);
        if (key.isEmpty() || !seen.add(key)) continue;
        if (dep.countedAmount() <= 0L && !dep.noDeposit) continue;
        if (!windowKeys.contains(key)) h.depositsOutsideWindow++;
      }
    }
    return h;
  }
}
