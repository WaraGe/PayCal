// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.9 — 실제 입금 3상태(미입력·입금 없음 확인(0원)·입금 기록)와 근무지·정산 기간별 분할 입금 대조 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 실제 입금 기록({@link Payslip.ActualDeposit})을 <b>근무지·정산 기간(정산 시작일·프리셋)</b>별로 골라
 * 합계와 차이를 계산한다.
 *
 * <ul>
 *   <li><b>3상태</b>: {@link #STATUS_UNENTERED} 미입력(안내만, 차이를 지어내지 않음) ·
 *       {@link #STATUS_ABSENT} 입금 없음 확인(0원)(예상액 전액 차이) · {@link #STATUS_RECORDED} 입금 기록(합계 − 예상).</li>
 *   <li>옛 버전에서 저장된 {@code amount == 0} 값({@code noDeposit == false})은 사용자가 [입금 없음 확인 (0원)]을
 *       누르기 전까지 미입력으로 본다.</li>
 *   <li><b>분리 저장·조회</b>: 새 기록은 ({@code month}, {@code workplaceId}, {@code periodStartDay}, {@code periodMode})가
 *       모두 같을 때만 그 범위에 든다. 다른 근무지·다른 정산 기간 기록과 합치지 않는다.</li>
 *   <li><b>옛 기록 하위 호환</b>: 근무지·정산 기간 구분이 없는 옛 기록({@code legacyScope()})은 그 달에 새 형식 기록이
 *       하나도 없을 때만 그대로 보여 준다. 새 기록을 처음 저장하면 그 달의 옛 기록은 새 기록으로 옮겨진다.</li>
 * </ul>
 */
public final class DepositLedger {
  private DepositLedger() {}

  /** v0.3.9: 입금 기록 없음(미입력) — 안내만 보여 준다. */
  public static final int STATUS_UNENTERED = 0;
  /** v0.3.9: 사용자가 확인한 "입금 없음(0원)" — 예상액 전액이 차이다. */
  public static final int STATUS_ABSENT = 1;
  /** v0.3.9: 입금 기록(1건 이상) — 합계와 예상액의 차이를 계산한다. */
  public static final int STATUS_RECORDED = 2;

  public static final String STATE_UNENTERED = "미입력";
  public static final String STATE_ABSENT = Payslip.CONFIRMED_NONE;
  public static final String STATE_RECORDED = "입금 기록";

  /** id 접두 — dep1, dep2… */
  public static final String ID_PREFIX = "dep";

  /** 한 정산 월·범위의 입금 대조 요약. */
  public static final class Summary {
    public String monthKey = "";
    /** "" = 전체 근무지, 그 밖 = 근무지 id. */
    public String workplaceId = "";
    public int startDay = 1;
    public String periodMode = PayPeriod.MODE_DEFAULT;
    public long expectedNet;
    /** STATUS_UNENTERED / STATUS_ABSENT / STATUS_RECORDED. */
    public int status = STATUS_UNENTERED;
    /** 이 상태에 값을 보태는 기록(입금 기록이면 금액>0 기록, 입금 없음 확인이면 확인 기록, 미입력이면 빈 목록). */
    public final List<Payslip.ActualDeposit> records = new ArrayList<>();
    /** 입금 기록 건수(금액>0). */
    public int count;
    /** 입금 합계(원). 입금 없음 확인·미입력은 0. */
    public long total;
    /** 입금 합계 − 예상 실수령액. 미입력이면 0(차이를 확정하지 않는다). */
    public long diff;
    /** 0=미입력, 1=일치, 2=덜 들어옴, 3=더 들어옴. */
    public int tone;
    /** 옛 버전의 월별 기록(하위 호환)을 그대로 읽은 경우 true. */
    public boolean legacyFallback;

    public boolean confirmedAbsent() {
      return status == STATUS_ABSENT;
    }

    public boolean hasRecord() {
      return status == STATUS_RECORDED;
    }

    public boolean hasStatus() {
      return status != STATUS_UNENTERED;
    }

    /** "미입력" / "입금 없음 확인(0원)" / "입금 기록". */
    public String stateLabel() {
      if (status == STATUS_ABSENT) return STATE_ABSENT;
      if (status == STATUS_RECORDED) return STATE_RECORDED;
      return STATE_UNENTERED;
    }

    /**
     * 차이 한 줄 — 미입력은 안내만, 입금 없음 확인은 "입금 없음 확인(0원) · 덜 들어옴 (-전액)",
     * 입금 기록은 "일치 (0원)" / "덜 들어옴 (-…)" / "더 들어옴 (+…)"(여러 건이면 "입금 N건 합계 …원 · " 접두).
     */
    public String deltaLabel() {
      if (status == STATUS_ABSENT) return Payslip.deltaLabel(expectedNet, 0L, true);
      if (status == STATUS_RECORDED) {
        String base = Payslip.diffText(expectedNet, total);
        if (count > 1) return "입금 " + count + "건 합계 " + PayRules.won(total) + "원 · " + base;
        return base;
      }
      return STATE_UNENTERED + " · " + Payslip.UNENTERED_HINT;
    }

    /** 입금 기록 내역 — "2026-12-10 600,000원 + 2026-12-15 400,000원 (2건 합계 1,000,000원)". 기록이 없으면 "". */
    public String breakdownLine() {
      if (status != STATUS_RECORDED || records.isEmpty()) return "";
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < records.size(); i++) {
        Payslip.ActualDeposit d = records.get(i);
        if (i > 0) sb.append(" + ");
        if (d.date != null && !d.date.isEmpty()) sb.append(d.date).append(' ');
        sb.append(PayRules.won(d.countedAmount())).append('원');
      }
      sb.append(" (").append(count).append("건 합계 ").append(PayRules.won(total)).append("원)");
      return sb.toString();
    }

    /** 화면 보조 설명 — "예상 1,000,000원 · 입금 2건 합계 1,000,000원 · 일치 (0원)". */
    public String contentLabel() {
      StringBuilder sb = new StringBuilder("예상 ");
      sb.append(PayRules.won(expectedNet)).append("원 · ");
      if (status == STATUS_RECORDED) {
        sb.append("입금 ").append(count).append("건 합계 ").append(PayRules.won(total)).append("원 · ")
            .append(Payslip.diffText(expectedNet, total));
      } else if (status == STATUS_ABSENT) {
        sb.append(STATE_ABSENT).append(" · ").append(Payslip.diffText(expectedNet, 0L));
      } else {
        sb.append(STATE_UNENTERED);
      }
      return sb.toString();
    }

    /** 명세서 텍스트·내보내기에 붙는 "[실제 입금 비교]" 절. */
    public String textLines() {
      StringBuilder sb = new StringBuilder("[실제 입금 비교]\n");
      if (status == STATUS_RECORDED) {
        for (int i = 0; i < records.size(); i++) {
          Payslip.ActualDeposit d = records.get(i);
          String when = d.date != null && !d.date.isEmpty() ? " (" + d.date + ")" : "";
          sb.append("- 입금 ").append(i + 1).append(when).append(' ')
              .append(PayRules.won(d.countedAmount())).append("원\n");
        }
        sb.append("- 실제 입금 합계 ").append(PayRules.won(total)).append("원 (").append(count).append("건)\n");
        sb.append("- 예상 실수령액 ").append(PayRules.won(expectedNet)).append("원과 차이: ")
            .append(Payslip.diffText(expectedNet, total)).append('\n');
      } else if (status == STATUS_ABSENT) {
        sb.append("- ").append(STATE_ABSENT).append('\n');
        sb.append("- 예상 실수령액 ").append(PayRules.won(expectedNet)).append("원과 차이: ")
            .append(Payslip.diffText(expectedNet, 0L)).append('\n');
      } else {
        sb.append("- ").append(STATE_UNENTERED).append(" — ").append(Payslip.UNENTERED_HINT).append('\n');
      }
      return sb.toString();
    }

    /** 한 줄 요약 — "입금 2건 합계 1,000,000원 · 일치 (0원)" / "입금 없음 확인(0원) · 덜 들어옴 (-…)" / "미입력". */
    public String summaryLine() {
      if (status == STATUS_RECORDED) {
        return "입금 " + count + "건 합계 " + PayRules.won(total) + "원 · " + Payslip.diffText(expectedNet, total);
      }
      if (status == STATUS_ABSENT) return STATE_ABSENT + " · " + Payslip.diffText(expectedNet, 0L);
      return STATE_UNENTERED;
    }
  }

  /** 실제 입금 기록 정리 — recordId는 dep1, dep2… */
  public static String normalizeDate(String raw) {
    return Payslip.cleanDate(raw);
  }

  /** 범위 표시 — "전체 근무지" 또는 근무지 이름. */
  public static String scopeLabel(String filterWorkplaceId, List<Workplace> workplaces) {
    String filter = filterWorkplaceId == null ? "" : filterWorkplaceId;
    if (filter.isEmpty()) return "전체 근무지";
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w != null && w.id != null && w.id.equals(filter)) {
          return w.name == null || w.name.isEmpty() ? "선택 근무지" : w.name;
        }
      }
    }
    return "선택 근무지";
  }

  /** 요약에 쓸 범위 정리 — null/빈 값은 전체(""). */
  public static String scopeId(String filterWorkplaceId) {
    return filterWorkplaceId == null ? "" : filterWorkplaceId;
  }

  /**
   * 이 달·이 범위(근무지·정산 시작일·프리셋)에 들어가는 기록을 고른다.
   * 새 형식 기록이 하나라도 있으면 그 범위에 정확히 맞는 것만, 없으면서 그 달에 새 형식 기록이 전혀 없으면
   * 옛 버전의 월별 기록을 그대로 돌려준다(하위 호환).
   */
  public static List<Payslip.ActualDeposit> matching(List<Payslip.ActualDeposit> deposits, String monthKey,
      String filterWorkplaceId, int startDay, String periodMode) {
    List<Payslip.ActualDeposit> out = new ArrayList<>();
    String key = PayAdjustment.normalizeMonth(monthKey);
    if (deposits == null || key.isEmpty()) return out;
    String filter = scopeId(filterWorkplaceId);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    boolean monthHasScoped = false;
    for (Payslip.ActualDeposit d : deposits) {
      if (d == null) continue;
      if (!key.equals(PayAdjustment.normalizeMonth(d.month))) continue;
      if (!d.legacyScope()) monthHasScoped = true;
      if (d.legacyScope()) continue;
      if (!scopeMatches(d, filter, day, mode)) continue;
      out.add(d);
    }
    if (!out.isEmpty() || monthHasScoped) return out;
    // 옛 버전 월별 기록은 같은 달 첫 기록만 쓴다(v0.2.6~v0.3.8의 첫 기록 우선 규칙 그대로).
    for (Payslip.ActualDeposit d : deposits) {
      if (d == null || !d.legacyScope()) continue;
      if (key.equals(PayAdjustment.normalizeMonth(d.month))) {
        out.add(d);
        break;
      }
    }
    return out;
  }

  /** 기록이 이 범위(근무지·정산 시작일·프리셋)에 맞는지. 옛 기록은 항상 false. */
  public static boolean scopeMatches(Payslip.ActualDeposit d, String filterWorkplaceId, int startDay, String periodMode) {
    if (d == null || d.legacyScope()) return false;
    String wid = d.workplaceId == null ? "" : d.workplaceId;
    if (!scopeId(filterWorkplaceId).equals(wid)) return false;
    if (d.periodStartDay != PayCycle.normalizeStartDay(startDay)) return false;
    return PayPeriod.normalizeMode(d.periodMode).equals(PayPeriod.normalizeMode(periodMode));
  }

  /** 한 달·한 범위의 입금 대조 요약을 만든다. */
  public static Summary summarize(List<Payslip.ActualDeposit> deposits, String monthKey, long expectedNet,
      String filterWorkplaceId, int startDay, String periodMode) {
    Summary s = new Summary();
    s.monthKey = PayAdjustment.normalizeMonth(monthKey);
    s.workplaceId = scopeId(filterWorkplaceId);
    s.startDay = PayCycle.normalizeStartDay(startDay);
    s.periodMode = PayPeriod.normalizeMode(periodMode);
    s.expectedNet = Math.max(0L, expectedNet);
    List<Payslip.ActualDeposit> selected = matching(deposits, s.monthKey, s.workplaceId, s.startDay, s.periodMode);
    if (selected.isEmpty()) return s;
    boolean anyLegacy = false;
    boolean anyNone = false;
    List<Payslip.ActualDeposit> positives = new ArrayList<>();
    List<Payslip.ActualDeposit> nones = new ArrayList<>();
    for (Payslip.ActualDeposit d : selected) {
      if (d == null) continue;
      if (d.legacyScope()) anyLegacy = true;
      if (d.noDeposit) {
        anyNone = true;
        nones.add(d);
      } else if (d.countedAmount() > 0L) {
        positives.add(d);
      }
    }
    sortRecords(positives);
    long sum = 0L;
    for (Payslip.ActualDeposit d : positives) {
      long a = d.countedAmount();
      sum = sum > Long.MAX_VALUE - a ? Long.MAX_VALUE : sum + a;
    }
    s.legacyFallback = anyLegacy;
    if (!positives.isEmpty()) {
      s.status = STATUS_RECORDED;
      s.count = positives.size();
      s.total = sum;
      s.records.addAll(positives);
      s.diff = safeDiff(sum, s.expectedNet);
      s.tone = Payslip.deltaTone(s.expectedNet, sum, false);
    } else if (anyNone) {
      s.status = STATUS_ABSENT;
      s.count = 0;
      s.total = 0L;
      s.records.addAll(nones);
      s.diff = safeDiff(0L, s.expectedNet);
      s.tone = Payslip.deltaTone(s.expectedNet, 0L, true);
    }
    return s;
  }

  private static long safeDiff(long actual, long expected) {
    // v0.4.0: actual·expected 모두 0 이상이면 actual − expected는 long 범위를 넘지 않는다(양수 쪽은 그대로, 음수 쪽은 −(expected−actual)).
    // 예전에는 actual > Long.MAX_VALUE − expected일 때 Long.MAX_VALUE로 자르는 틀린 검사를 두어 expected·actual이 큰 값에서
    // 차이가 0이어도 Long.MAX_VALUE가 되는 구간이 있었다.
    if (expected >= 0L && actual < expected) {
      long gap = expected - actual;
      return gap < 0L ? Long.MIN_VALUE : -gap;
    }
    return actual - expected;
  }

  /** 입금일 오름차순, 날짜 없는 기록은 뒤로. 같은 날짜·둘 다 없음이면 원래 순서(Collections.sort는 안정 정렬). */
  private static void sortRecords(List<Payslip.ActualDeposit> list) {
    Collections.sort(list, (a, b) -> {
      String da = a == null || a.date == null ? "" : a.date;
      String db = b == null || b.date == null ? "" : b.date;
      if (da.isEmpty() && db.isEmpty()) return 0;
      if (da.isEmpty()) return 1;
      if (db.isEmpty()) return -1;
      return da.compareTo(db);
    });
  }

  /** 그 달·범위의 "입금 없음 확인(0원)" 기록을 지운다(새 입금 기록을 추가할 때). */
  public static void clearConfirmedNone(PayData data, String monthKey, String filterWorkplaceId, int startDay, String periodMode) {
    if (data == null) return;
    String key = PayAdjustment.normalizeMonth(monthKey);
    String filter = scopeId(filterWorkplaceId);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    for (int i = data.deposits.size() - 1; i >= 0; i--) {
      Payslip.ActualDeposit d = data.deposits.get(i);
      if (d == null || d.legacyScope() || !d.noDeposit) continue;
      if (!key.equals(PayAdjustment.normalizeMonth(d.month))) continue;
      if (!scopeMatches(d, filter, day, mode)) continue;
      data.deposits.remove(i);
    }
  }

  /** 그 달의 옛 버전 월별 기록(근무지·정산 기간 구분 없음)을 새 형식 기록으로 옮길 때 지운다. */
  public static void purgeLegacyForMonth(PayData data, String monthKey) {
    if (data == null) return;
    String key = PayAdjustment.normalizeMonth(monthKey);
    if (key.isEmpty()) return;
    for (int i = data.deposits.size() - 1; i >= 0; i--) {
      Payslip.ActualDeposit d = data.deposits.get(i);
      if (d != null && d.legacyScope() && key.equals(PayAdjustment.normalizeMonth(d.month))) data.deposits.remove(i);
    }
  }

  /**
   * 입금일·금액 한 건을 이 범위에 추가한다. 같은 범위의 "입금 없음 확인"은 풀고,
   * 그 달의 옛 버전 월별 기록은 새 기록으로 옮긴다. 금액 0 이하·잘못된 월이면 아무것도 하지 않고 null.
   */
  public static Payslip.ActualDeposit addRecord(PayData data, String monthKey, String date, long amount,
      String filterWorkplaceId, int startDay, String periodMode) {
    if (data == null) return null;
    String key = PayAdjustment.normalizeMonth(monthKey);
    long amt = Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, amount));
    if (key.isEmpty() || amt <= 0L) return null;
    String filter = scopeId(filterWorkplaceId);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    purgeLegacyForMonth(data, key);
    clearConfirmedNone(data, key, filter, day, mode);
    Payslip.ActualDeposit rec = new Payslip.ActualDeposit(data.newDepositId(), key, date, amt, filter, day, mode, false);
    data.deposits.add(rec);
    return rec;
  }

  /**
   * 이 범위의 입금 기록을 모두 지우고 "입금 없음 확인(0원)"으로 표시한다.
   * 옛 버전 월별 기록도 함께 옮긴다. 사용자가 버튼을 눌러 명시적으로 확인할 때만 부른다.
   */
  public static Payslip.ActualDeposit confirmNone(PayData data, String monthKey, String date,
      String filterWorkplaceId, int startDay, String periodMode) {
    if (data == null) return null;
    String key = PayAdjustment.normalizeMonth(monthKey);
    if (key.isEmpty()) return null;
    String filter = scopeId(filterWorkplaceId);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    purgeLegacyForMonth(data, key);
    for (int i = data.deposits.size() - 1; i >= 0; i--) {
      Payslip.ActualDeposit d = data.deposits.get(i);
      if (d == null || d.legacyScope()) continue;
      if (!key.equals(PayAdjustment.normalizeMonth(d.month)) || !scopeMatches(d, filter, day, mode)) continue;
      data.deposits.remove(i);
    }
    Payslip.ActualDeposit rec = new Payslip.ActualDeposit(data.newDepositId(), key, date, 0L, filter, day, mode, true);
    data.deposits.add(rec);
    return rec;
  }

  /** 이 범위(과 옛 월별 기록)의 입금 상태를 모두 지워 미입력으로 되돌린다. 지운 기록 수를 돌려준다. */
  public static int clearScope(PayData data, String monthKey, String filterWorkplaceId, int startDay, String periodMode) {
    if (data == null) return 0;
    String key = PayAdjustment.normalizeMonth(monthKey);
    if (key.isEmpty()) return 0;
    String filter = scopeId(filterWorkplaceId);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    int removed = 0;
    for (int i = data.deposits.size() - 1; i >= 0; i--) {
      Payslip.ActualDeposit d = data.deposits.get(i);
      if (d == null) continue;
      if (!key.equals(PayAdjustment.normalizeMonth(d.month))) continue;
      if (d.legacyScope() || scopeMatches(d, filter, day, mode)) {
        data.deposits.remove(i);
        removed++;
      }
    }
    return removed;
  }

  /** 입금 기록 한 건을 지운다(같은 객체). 지웠으면 true. */
  public static boolean removeRecord(PayData data, Payslip.ActualDeposit rec) {
    if (data == null || rec == null) return false;
    for (int i = 0; i < data.deposits.size(); i++) {
      if (data.deposits.get(i) == rec) {
        data.deposits.remove(i);
        return true;
      }
    }
    return false;
  }

  /** 그 달에 옛 버전의 0원 기록(미입력으로 보는 값)이 남아 있는지 — 화면 안내용. */
  public static boolean hasLegacyZero(List<Payslip.ActualDeposit> deposits, String monthKey) {
    if (deposits == null) return false;
    String key = PayAdjustment.normalizeMonth(monthKey);
    for (Payslip.ActualDeposit d : deposits) {
      if (d == null || !d.legacyScope()) continue;
      if (key.equals(PayAdjustment.normalizeMonth(d.month)) && d.countedAmount() <= 0L && !d.noDeposit) return true;
    }
    return false;
  }

  /** 명세서 이미지 줄 이름 — "실제 입금액 (12-10)" / "입금 1 (12-10)" / "입금 1". */
  public static String recordRowLabel(Payslip.ActualDeposit d, int index, int count) {
    // v0.4.0: 손상된 기록의 날짜가 10자 ISO 형식이 아니면(예: "2026") substring(5)가 StringIndexOutOfBoundsException을 내
    // 명세서 이미지 전체가 실패했다. 표시할 수 있는 정상 날짜만 (MM-DD)로 붙이고 아니면 날짜를 빼고 이름만 돌려준다.
    String dt = d == null ? "" : Payslip.cleanDate(d.date);
    String when = dt.isEmpty() ? "" : " (" + dt.substring(5) + ")";
    if (count == 1) return "실제 입금액" + when;
    return "입금 " + (index + 1) + when;
  }
}
