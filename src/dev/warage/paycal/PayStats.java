// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.4 — 근무지 필터별 통계 요약(평균 시급·주휴수당 비중·최저임금 대비) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;

/**
 * 한 정산 기간·근무지 필터의 통계 요약을 만든다.
 *
 * <ul>
 *   <li><b>평균 시급</b> = 실제 근무시간으로 가중한 평균 시급(원 단위 반올림).
 *       근무지가 여러 곳이면 시간이 많은 근무지의 시급이 더 크게 반영된다.</li>
 *   <li><b>주휴수당 비중</b> = 주휴수당 ÷ 세전 합계 × 100 (소수 첫째 자리, 0.1% 단위 정수로 보관).</li>
 *   <li><b>최저임금 대비</b> = 평균 시급 ÷ 기간의 연도별 최저시급(근무시간 가중) × 100.
 *       해를 넘기는 기간이면 2026년 근무 분은 10,320원, 2027년 근무 분은 10,700원으로 가중한다.</li>
 * </ul>
 *
 * <p>근무 기록이 없으면(분=0) 나눗셈을 하지 않고 0/빈 문구를 돌려준다.
 */
public final class PayStats {
  public final int minutes;
  public final long averageHourlyWage;
  public final long weeklyAllowance;
  public final long gross;
  /** 주휴수당 비중 × 10 (0.1% 단위, 0..1000). 예: 16.7% → 167. */
  public final int weeklyShareTenths;
  /** 기간의 최저시급(근무시간 가중, 원). 기록이 없으면 기간 시작 연도의 최저시급. */
  public final long minimumWage;
  /** 평균 시급 ÷ 최저시급 × 100 (반올림). 기록이 없으면 0. */
  public final int minWageRatioPercent;
  /** 평균 시급 − 최저시급(원). 음수면 최저임금 미달. */
  public final long minWageGap;
  /** 기간이 여러 해에 걸쳐 최저시급을 연도별로 가중했는지. */
  public final boolean crossYearWeighted;
  /** 최저임금 기준 설명(예: "2026년 최저시급 10,320원" / "2026년 10,320원·2027년 10,700원 가중"). */
  public final String minimumWageBasis;

  private PayStats(int minutes, long averageHourlyWage, long weeklyAllowance, long gross,
      int weeklyShareTenths, long minimumWage, int minWageRatioPercent, long minWageGap,
      boolean crossYearWeighted, String minimumWageBasis) {
    this.minutes = minutes;
    this.averageHourlyWage = averageHourlyWage;
    this.weeklyAllowance = weeklyAllowance;
    this.gross = gross;
    this.weeklyShareTenths = weeklyShareTenths;
    this.minimumWage = minimumWage;
    this.minWageRatioPercent = minWageRatioPercent;
    this.minWageGap = minWageGap;
    this.crossYearWeighted = crossYearWeighted;
    this.minimumWageBasis = minimumWageBasis;
  }

  /** 정산 결과와 전체 근무 목록에서 통계를 만든다. filterWorkplaceId은 r.filterWorkplaceId와 같아야 한다. */
  public static PayStats of(PayCalculator.Result r, List<Shift> shifts, String filterWorkplaceId) {
    if (r == null) {
      return new PayStats(0, 0, 0, 0, 0, PayRules.MIN_WAGE_2026, 0, 0, false,
          "2026년 최저시급 " + PayRules.won(PayRules.MIN_WAGE_2026) + "원");
    }
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;

    // ---- 시간 가중 평균 시급 · 세전 · 주휴수당 (모두 같은 필터 기준으로 합산)
    // v0.0.5: 주휴수당 비중이 r 전체의 gross/weeklyAllowance를 쓰던 문제 — 필터를 넘기면
    // 평균 시급·분은 필터로 걸렀는데 비중만 전체 기준으로 계산됐다. 이제 모든 값이 같은 필터 기준이다.
    long weighted = 0L;
    long totalMin = 0L;
    long filteredGross = 0L;
    long filteredWeekly = 0L;
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      if (filter != null && !filter.equals(t.workplaceId)) continue;
      filteredGross += Math.max(0L, t.gross);
      filteredWeekly += Math.max(0L, t.weeklyAllowance);
      if (t.minutes <= 0) continue;
      weighted += t.hourlyWage * (long) t.minutes;
      totalMin += t.minutes;
    }
    long avg = totalMin > 0 ? Math.round(weighted / (double) totalMin) : 0L;

    // ---- 주휴수당 비중(세전 대비, 0.1% 단위)
    int share = 0;
    if (filteredGross > 0 && filteredWeekly > 0) {
      double pct = filteredWeekly * 100.0 / filteredGross;
      long tenths = Math.round(pct * 10.0);
      share = (int) Math.max(0, Math.min(1000, tenths));
    }

    // ---- 연도별 근무시간으로 가중한 최저시급
    TreeMap<Integer, Long> yearMinutes = new TreeMap<>();
    // v0.0.8: 정산 결과(r.workplaces)에 없는 근무지(삭제되었거나 필터 밖)의 근무는 연도 가중에서도 뺀다.
    // 예전에는 삭제된 근무지의 다음 해 근무까지 가중되어 평균 시급이 최저임금보다 낮은 것으로 보였다.
    java.util.Set<String> knownWorkplaces = new java.util.HashSet<>();
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      if (t != null && t.workplaceId != null) knownWorkplaces.add(t.workplaceId);
    }
    if (shifts != null && r.from != null && r.toExclusive != null) {
      for (Shift s : shifts) {
        if (s == null || s.absent) continue;
        LocalDate d = s.day();
        if (d == null) continue;
        if (d.isBefore(r.from) || !d.isBefore(r.toExclusive)) continue;
        if (filter != null && !filter.equals(s.workplaceId)) continue;
        if (!knownWorkplaces.contains(s.workplaceId)) continue;
        int wm = s.workedMinutes();
        if (wm <= 0) continue;
        Long prev = yearMinutes.get(d.getYear());
        yearMinutes.put(d.getYear(), (prev == null ? 0L : prev) + wm);
      }
    }
    long minNum = 0L;
    long minDen = 0L;
    StringBuilder basis = new StringBuilder();
    int lastBasisYear = Integer.MIN_VALUE;
    int distinctBasisYears = 0;
    for (java.util.Map.Entry<Integer, Long> e : yearMinutes.entrySet()) {
      int y = e.getKey();
      long mins = e.getValue();
      minNum += PayRules.minWageForYear(y) * mins;
      minDen += mins;
      int basisYear = PayRules.minWageBasisYear(y);
      if (basisYear == lastBasisYear) continue; // 2027·2028처럼 같은 고시값을 두 번 쓰지 않는다
      lastBasisYear = basisYear;
      distinctBasisYears++;
      if (basis.length() > 0) basis.append("·");
      basis.append(basisYear).append("년 ")
          .append(PayRules.won(PayRules.minWageForYear(y))).append("원");
    }
    boolean weightedYears = distinctBasisYears > 1;
    int baseYear = r.from != null ? r.from.getYear() : PayRules.MIN_WAGE_YEAR;
    long minWage;
    if (minDen > 0) {
      minWage = Math.round(minNum / (double) minDen);
      if (weightedYears) basis.append(" 가중");
    } else {
      minWage = PayRules.minWageForYear(baseYear);
      basis.append(PayRules.minWageBasisYear(baseYear)).append("년 최저시급");
    }
    String basisText = basis.toString();
    if (!weightedYears) {
      basisText = (minDen > 0 ? basisText.replace("년 ", "년 최저시급 ") : basisText + " " + PayRules.won(minWage) + "원");
    }

    int ratio = 0;
    long gap = -minWage;
    if (avg > 0 && minWage > 0) {
      ratio = (int) Math.round(avg * 100.0 / minWage);
      gap = avg - minWage;
      // v0.0.7: 최저임금보다 1원이라도 낮으면 반올림이 100%로 보이던 경계 수정
      // (10,320원 중 10,319원 → 99.99% → 반올림 100% · -1원으로 모순 표시). 1원 미달은 99%로 막는다.
      if (gap < 0 && ratio >= 100) ratio = 99;
    }

    return new PayStats(
        (int) Math.min(Integer.MAX_VALUE, Math.max(0L, totalMin)),
        avg,
        filteredWeekly,
        filteredGross,
        share,
        minWage,
        ratio,
        gap,
        weightedYears,
        basisText);
  }

  public boolean hasRecord() {
    return minutes > 0;
  }

  /** 평균 시급 표시("10,500원", 기록 없으면 "—"). */
  public String averageHourlyLabel() {
    return !hasRecord() ? "—" : PayRules.won(averageHourlyWage) + "원";
  }

  /** 주휴수당 비중 표시("16.7%", 세전이 0이면 "—"). */
  public String weeklyShareLabel() {
    if (gross <= 0) return "—";
    return (weeklyShareTenths / 10) + "." + (weeklyShareTenths % 10) + "%";
  }

  /** 최저임금 대비 짧은 값("102% · +180원" / "97% · -320원", 기록 없거나 시급 0이면 "—"). */
  public String minWageRatioLabel() {
    if (!hasRecord() || averageHourlyWage <= 0) return "—";
    String gapText = minWageGap >= 0 ? "+" + PayRules.won(minWageGap) + "원" : "-" + PayRules.won(-minWageGap) + "원";
    return minWageRatioPercent + "% · " + gapText;
  }

  /** 최저임금 대비 긴 안내("평균 시급이 2026년 최저시급 10,320원보다 180원 높습니다" 등). */
  public String minWageSentence() {
    if (!hasRecord()) return "이 기간에는 근무 기록이 없습니다.";
    if (averageHourlyWage <= 0) return "근무는 있지만 시급이 0원이라 최저임금과 비교할 수 없습니다.";
    String basis = crossYearWeighted
        ? "연도별 최저시급 가중값 " + PayRules.won(minimumWage) + "원(" + minimumWageBasis + ")"
        : minimumWageBasis;
    if (minWageGap == 0) {
      return "평균 시급이 " + basis + "과 같습니다(최저임금 대비 " + minWageRatioPercent + "%).";
    }
    if (minWageGap > 0) {
      return "평균 시급이 " + basis + "보다 " + PayRules.won(minWageGap) + "원 높습니다(최저임금 대비 "
          + minWageRatioPercent + "%).";
    }
    return "평균 시급이 " + basis + "보다 " + PayRules.won(-minWageGap) + "원 낮습니다(최저임금 대비 "
        + minWageRatioPercent + "%).";
  }

  /** 요약 카드 아래 설명 줄. */
  public String caption() {
    StringBuilder sb = new StringBuilder();
    sb.append("평균 시급은 근무시간 가중 평균, 주휴수당 비중은 세전 합계 대비입니다. 최저임금 기준: ")
        .append(minimumWageBasis);
    if (crossYearWeighted) sb.append(" → ").append(PayRules.won(minimumWage)).append("원");
    if (!hasRecord()) sb.append(". 근무를 기록하면 통계가 채워집니다.");
    else sb.append(".");
    return sb.toString();
  }

  /** 정산 내역 텍스트 한 줄(기록이 없으면 빈 문자열). */
  public String summaryLine() {
    if (!hasRecord()) return "";
    return "총 근무 " + PayRules.hoursLabel(minutes) + " · 평균 시급 " + averageHourlyLabel()
        + " · 주휴수당 비중 " + weeklyShareLabel() + " · 최저임금 대비 " + minWageRatioPercent + "%";
  }
}
