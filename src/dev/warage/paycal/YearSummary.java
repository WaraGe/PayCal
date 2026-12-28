// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.6 — 연간 급여·세금 누적 리포트 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 선택한 해의 <b>12개 정산 월(1월~12월)</b>을 같은 정산 기간·근무지 필터로 계산해 한 해의 급여·세금 누적을 모은다.
 *
 * <ul>
 *   <li>각 달은 {@link PayPeriod#rangeFor}(정산 시작일·정산 기간 프리셋) 기간으로 계산하고,
 *       같은 근무지 필터와 당월 추가 지급·차감({@link PayAdjustment}, 달별 귀속 월 키)을 반영한다 —
 *       정산 카드·{@link PeriodTotals}·{@link DepositHistory}와 같은 {@link PayCalculator#calculate} 식이다.</li>
 *   <li>합계 항목: 총 근무시간·근무일수·연장/야간/특근/공휴일 시간, 세전 합계, 과세 대상·비과세,
 *       세금(소득세+지방소득세)·4대보험(국민연금·건강·장기요양·고용)·추가 차감(가불 등), 실수령 합계,
 *       실제 입금 기록 합계(그 해 정산 월 키로 저장된 입금액 — 첫 유효 기록 우선, {@link DepositHistory}와 같은 규칙).</li>
 *   <li><b>기록 없는 해/달 안전 처리</b>: 근무·지급 기록이 없는 달은 {@code hasRecord=false}로 두고 합계·개월 수에 넣지 않는다.
 *       입금 기록만 있는 달은 입금 합계에만 들어간다. null 목록·범위 밖 연도(1900~2999로 보정)도 예외 없이 처리한다.</li>
 *   <li>금액·시간 문구는 {@link PeriodTotals.Bucket}의 기존 문구를 재사용하고, CSV는 {@link PayStore#csv(String)}로
 *       이스케이프·수식 주입 방지를 그대로 따른다.</li>
 * </ul>
 */
public final class YearSummary {
  public static final int MIN_YEAR = 1900;
  public static final int MAX_YEAR = 2999;
  public static final String ALL_SCOPE = "전체 근무지";

  public static final String EMPTY_HINT =
      "선택한 해에 근무 기록이 없습니다. 근무를 기록하면 1월~12월 총 근무시간·연장/야간/특근 시간·세전 합계·"
          + "세금/4대보험/추가 차감·실수령 합계·실제 입금 기록 합계를 보여 줍니다.";

  public static final String CAPTION =
      "1월~12월 정산 월을 같은 정산 기간·근무지 필터로 계산한 연간 합계입니다. 실제 입금 합계는 그 해 정산 월에 저장된 입금액만 더합니다.";

  private YearSummary() {}

  /** 한 달치 연간 내역. */
  public static final class Month {
    public int year;
    public int month;
    /** 귀속 월 키 yyyy-MM. */
    public String monthKey = "";
    public LocalDate from;
    public LocalDate toExclusive;
    /** 그 달에 근무·지급 기록이 있는지(빈 달은 합계·개월 수에 넣지 않는다). */
    public boolean hasRecord;
    public int minutes;
    public int workedDays;
    public int shiftCount;
    public int overtimeMinutes;
    public int nightMinutes;
    public int specialWorkMinutes;
    public int specialWorkDays;
    public int holidayMinutes;
    public long gross;
    public long tax;
    public long insurance;
    public long adjustDeduct;
    public long net;
    /** 그 달에 실제 입금 기록(> 0)이 있는지. */
    public boolean hasDeposit;
    /** v0.3.9: 사용자가 "입금 없음 확인(0원)"으로 표시한 달. */
    public boolean confirmedAbsent;
    /** v0.3.9: 입금 기록 건수(분할 입금이면 2 이상). */
    public int depositCount;
    /** v0.3.9: DepositLedger 상태(0=미입력, 1=입금 없음 확인(0원), 2=입금 기록). */
    public int depositStatus;
    public long actual;
    /** 입금 기록·입금 없음 확인이 있을 때만 유효한 차이(입금액 − 예상 실수령액). */
    public long depositDiff;

    /** "2026년 2월" */
    public String label() {
      return year + "년 " + month + "월";
    }

    /** v0.4.0: 월별 CSV '입금 상태' 칸 — "입금 기록 (2건)" / "입금 없음 확인(0원)" / "미입력". */
    public String depositStateCell() {
      if (hasDeposit) return "입금 기록" + (depositCount > 1 ? " (" + depositCount + "건)" : "");
      if (confirmedAbsent) return Payslip.CONFIRMED_NONE;
      return DepositLedger.STATE_UNENTERED;
    }

    /**
     * 한 줄 요약 — "2026년 2월: 총 근무 32시간 30분 · 세전 430,360원 · 세금 0원 · 4대보험 3,470원 · 실수령 426,890원 · 실제 입금 426,890원".
     * 근무 기록이 없으면 "2026년 1월: 기록 없음" (입금 기록만 있으면 "근무 기록 없음 · 실제 입금 …원").
     */
    public String line() {
      if (!hasRecord) {
        if (hasDeposit) {
          return label() + ": 근무 기록 없음 · 실제 입금 " + PayRules.won(actual) + "원";
        }
        if (confirmedAbsent) return label() + ": 근무 기록 없음 · " + Payslip.CONFIRMED_NONE;
        return label() + ": 기록 없음";
      }
      StringBuilder sb = new StringBuilder();
      sb.append(label()).append(": 총 근무 ").append(PayRules.hoursLabel(minutes))
          .append(" · 세전 ").append(PayRules.won(gross)).append("원")
          .append(" · 세금 ").append(PayRules.won(tax)).append("원")
          .append(" · 4대보험 ").append(PayRules.won(insurance)).append("원");
      if (adjustDeduct > 0L) sb.append(" · 추가 차감 ").append(PayRules.won(adjustDeduct)).append("원");
      sb.append(" · 실수령 ").append(PayRules.won(net)).append("원");
      if (hasDeposit) {
        sb.append(" · 실제 입금 ").append(PayRules.won(actual)).append("원");
        if (depositCount > 1) sb.append(" (입금 ").append(depositCount).append("건)");
      } else if (confirmedAbsent) {
        sb.append(" · ").append(Payslip.CONFIRMED_NONE);
      }
      return sb.toString();
    }
  }

  /** 한 해 연간 누적 한 벌. */
  public static final class Summary {
    public int year;
    public int startDay = 1;
    public String periodMode = PayPeriod.MODE_DEFAULT;
    public String filterWorkplaceId = "";
    /** "전체 근무지" 또는 선택한 근무지 이름. */
    public String scopeLabel = ALL_SCOPE;
    /** 근무·지급 기록이 있는 정산 월 수(1~12). */
    public int months;
    public int minutes;
    public int workedDays;
    public int shiftCount;
    public int overtimeMinutes;
    public int nightMinutes;
    public int specialWorkMinutes;
    public int specialWorkDays;
    public int holidayMinutes;
    public long gross;
    public long taxable;
    public long nonTaxable;
    public long incomeTax;
    public long localTax;
    /** 세금 합계 = 소득세 + 지방소득세. */
    public long tax;
    public long pension;
    public long health;
    public long longTermCare;
    public long employment;
    /** 4대보험 합계 = 국민연금 + 건강 + 장기요양 + 고용. */
    public long insurance;
    /** 공제 합계 = 세금 + 4대보험(PayCalculator.Result.deduction). */
    public long deduction;
    /** 추가 차감(가불 등, PayCalculator.Result.adjustDeduct). */
    public long adjustDeduct;
    public long net;
    public long weeklyAllowance;
    public long mealAllowance;
    /** 실제 입금 기록이 있는 달 수. */
    public int depositMonths;
    public int depositMatched;
    public int depositUnder;
    public int depositOver;
    /** v0.3.9: 그중 "입금 없음 확인(0원)"으로 표시한 달 수. */
    public int depositAbsent;
    /** 실제 입금 기록 합계(원). */
    public long actualDeposit;
    /** 입금 기록이 있는 달의 예상 실수령 합계(원). */
    public long depositExpectedNet;
    /** 실제 입금 합계 − 입금 기록이 있는 달의 예상 실수령 합계. */
    public long depositDiff;
    /** 1월~12월 내역(기록 없는 달 포함 12개). */
    public final List<Month> monthRows = new ArrayList<>();

    /** 근무·지급 기록이 있는 달이 하나라도 있는지. */
    public boolean hasRecord() {
      return months > 0;
    }

    /** 실제 입금 기록이 있는 달이 하나라도 있는지. */
    public boolean hasDepositRecord() {
      return depositMonths > 0;
    }

    /** 월평균 실수령 — 기록이 있는 달만 나눈 반올림 값. 기록이 없으면 0. */
    public long averageNet() {
      if (months <= 0) return 0L;
      return Math.round(net / (double) months);
    }

    /** 월평균 세전. */
    public long averageGross() {
      if (months <= 0) return 0L;
      return Math.round(gross / (double) months);
    }

    /** "2026년 연간 누적 · 전체 근무지 · 기록 3개월" */
    public String headline() {
      return year + "년 연간 누적 · " + scopeLabel + " · 기록 " + months + "개월";
    }

    /** "2026년 1월~12월 · 정산 기간 기준 (매월 1일~말일)" */
    public String rangeLabel() {
      return year + "년 1월~12월 · 정산 기간 기준 (" + PayPeriod.describe(startDay, periodMode) + ")";
    }

    /** "기록 3개월 · 전체 근무지" */
    public String scopeLine() {
      return "기록 " + months + "개월 · " + scopeLabel;
    }

    /** 연간 합계를 {@link PeriodTotals.Bucket}으로 옮겨 같은 시간·금액 문구를 재사용한다. */
    public PeriodTotals.Bucket toBucket() {
      PeriodTotals.Bucket b = new PeriodTotals.Bucket();
      b.name = scopeLabel;
      b.months = months;
      b.minutes = minutes;
      b.overtimeMinutes = overtimeMinutes;
      b.nightMinutes = nightMinutes;
      b.specialWorkMinutes = specialWorkMinutes;
      b.specialWorkDays = specialWorkDays;
      b.holidayMinutes = holidayMinutes;
      b.gross = gross;
      b.deduction = deduction;
      b.net = net;
      b.workedDays = workedDays;
      b.shiftCount = shiftCount;
      return b;
    }

    /** "총 근무 32시간 30분 · 연장 2시간 · 야간 1시간 · 특근 4시간 (1일) · 공휴일 5시간" */
    public String hoursHeadline() {
      PeriodTotals.Bucket b = toBucket();
      return b.hoursLine() + " · " + b.extraHoursLine();
    }

    /** "세전 430,360원 · 실수령 426,890원 · 월평균 실수령 142,297원" */
    public String moneyHeadline() {
      return toBucket().moneyLine();
    }

    /** "세금 0원 · 4대보험 3,470원 · 추가 차감 0원" */
    public String deductionLine() {
      return "세금 " + PayRules.won(tax) + "원 · 4대보험 " + PayRules.won(insurance) + "원 · 추가 차감 "
          + PayRules.won(adjustDeduct) + "원";
    }

    /** "소득세 0원 · 지방소득세 0원 · 국민연금 0원 · 건강보험 3,470원 · 장기요양 0원 · 고용보험 0원" */
    public String deductionDetailLine() {
      return "소득세 " + PayRules.won(incomeTax) + "원 · 지방소득세 " + PayRules.won(localTax) + "원 · 국민연금 "
          + PayRules.won(pension) + "원 · 건강보험 " + PayRules.won(health) + "원 · 장기요양 "
          + PayRules.won(longTermCare) + "원 · 고용보험 " + PayRules.won(employment) + "원";
    }

    /**
     * 실제 입금 기록 한 줄.
     * 입금 기록이 없으면 안내 문구, 있으면
     * "실제 입금 기록 1개월 · 합계 426,890원 · 예상 실수령 합계 426,890원 대비 0원 (일치 1 · 덜 들어옴 0 · 더 들어옴 0)".
     */
    public String depositLine() {
      if (depositMonths <= 0) {
        return "실제 입금 기록 없음 — 「내 예상 급여명세서」에서 입금액을 저장하면 연간 합계로 비교합니다.";
      }
      return "실제 입금 기록 " + depositMonths + "개월 · 합계 " + PayRules.won(actualDeposit)
          + "원 · 예상 실수령 합계 " + PayRules.won(depositExpectedNet) + "원 대비 "
          + signedWon(depositDiff) + " (일치 " + depositMatched + " · 덜 들어옴 " + depositUnder
          + " · 더 들어옴 " + depositOver + ")"
          + (depositAbsent > 0 ? " · 입금 없음 확인 " + depositAbsent + "개월" : "");
    }

    /** 복사·공유용 여러 줄 텍스트. */
    public String text() {
      StringBuilder sb = new StringBuilder();
      sb.append("PayCal ").append(year).append("년 연간 급여·세금 누적 요약\n");
      sb.append("범위: ").append(scopeLabel).append(" · ").append(rangeLabel()).append('\n');
      if (!hasRecord() && !hasDepositRecord()) {
        sb.append("- 기록 없음");
        return sb.toString();
      }
      sb.append("- ").append(hoursHeadline()).append('\n');
      sb.append("- ").append(moneyHeadline()).append('\n');
      sb.append("- ").append(deductionLine()).append('\n');
      sb.append("- ").append(deductionDetailLine()).append('\n');
      sb.append("- ").append(depositLine()).append('\n');
      sb.append("[월별 내역]\n");
      for (Month m : monthRows) {
        sb.append("- ").append(m.line()).append('\n');
      }
      // 마지막 줄바꿈은 떼고 돌려준다.
      if (sb.length() > 0 && sb.charAt(sb.length() - 1) == '\n') sb.setLength(sb.length() - 1);
      return sb.toString();
    }

    /**
     * CSV 연간 요약 — 요약 항목 → (빈 줄) → 월별 내역 12행. 셀은 {@link PayStore#csv(String)}로 이스케이프하고
     * 수식 주입 방지(' 접두)를 그대로 따른다. BOM은 넣지 않는다(호출부에서 붙임).
     */
    public String csv() {
      StringBuilder sb = new StringBuilder();
      row(sb, "PayCal 연간 급여·세금 요약", year + "년");
      row(sb, "범위", scopeLabel);
      row(sb, "정산 기간", rangeLabel());
      row(sb, "기록 개월", months);
      row(sb, "총 근무시간", PayRules.hoursLabel(minutes));
      row(sb, "총 근무(분)", minutes);
      row(sb, "근무일수", workedDays);
      row(sb, "근무 건수", shiftCount);
      row(sb, "연장(분)", overtimeMinutes);
      row(sb, "야간(분)", nightMinutes);
      row(sb, "특근(분)", specialWorkMinutes);
      row(sb, "특근(일)", specialWorkDays);
      row(sb, "공휴일(분)", holidayMinutes);
      row(sb, "세전 합계(원)", gross);
      row(sb, "과세 대상(원)", taxable);
      row(sb, "비과세(원)", nonTaxable);
      row(sb, "소득세(원)", incomeTax);
      row(sb, "지방소득세(원)", localTax);
      row(sb, "세금 합계(원)", tax);
      row(sb, "국민연금(원)", pension);
      row(sb, "건강보험(원)", health);
      row(sb, "장기요양(원)", longTermCare);
      row(sb, "고용보험(원)", employment);
      row(sb, "4대보험 합계(원)", insurance);
      row(sb, "공제 합계(원)", deduction);
      row(sb, "추가 차감(원)", adjustDeduct);
      row(sb, "실수령 합계(원)", net);
      row(sb, "월평균 실수령(원)", averageNet());
      row(sb, "주휴수당(원)", weeklyAllowance);
      row(sb, "식대(원)", mealAllowance);
      row(sb, "실제 입금 기록 개월", depositMonths);
      row(sb, "실제 입금 합계(원)", actualDeposit);
      row(sb, "입금 기록 있는 달 예상 실수령 합계(원)", depositExpectedNet);
      row(sb, "입금 차이(원)", depositDiff);
      row(sb, "일치(개월)", depositMatched);
      row(sb, "덜 들어옴(개월)", depositUnder);
      row(sb, "더 들어옴(개월)", depositOver);
      if (depositAbsent > 0) row(sb, "입금 없음 확인(0원)(개월)", depositAbsent);
      row(sb);
      row(sb, "월별 내역");
      row(sb, "월", "정산 시작일", "정산 끝일", "기록", "총 근무(분)", "연장(분)", "야간(분)", "특근(분)",
          "특근(일)", "공휴일(분)", "세전(원)", "세금(원)", "4대보험(원)", "추가 차감(원)", "실수령(원)",
          "실제 입금(원)", "차이(원)", "입금 상태");
      for (Month m : monthRows) {
        // v0.4.0: "입금 없음 확인(0원)" 달도 실제 입금 0원·차이 −예상으로 적고 입금 상태 칸으로 구분한다(예전에는 빈 칸이라
        // 위 요약의 입금 개월·차이 합계와 월별 줄이 서로 맞지 않았다).
        boolean depCounted = m.hasDeposit || m.confirmedAbsent;
        row(sb, m.year + "-" + twoDigits(m.month),
            m.from == null ? "" : m.from.toString(),
            m.toExclusive == null ? "" : m.toExclusive.minusDays(1).toString(),
            m.hasRecord ? "있음" : "없음",
            m.minutes, m.overtimeMinutes, m.nightMinutes, m.specialWorkMinutes, m.specialWorkDays,
            m.holidayMinutes, m.hasRecord ? m.gross : "", m.hasRecord ? m.tax : "",
            m.hasRecord ? m.insurance : "", m.hasRecord ? m.adjustDeduct : "",
            m.hasRecord ? m.net : "",
            depCounted ? m.actual : "", depCounted ? m.depositDiff : "", m.depositStateCell());
      }
      return sb.toString();
    }
  }

  /** 연도를 1900~2999로 보정한다. */
  public static int normalizeYear(int year) {
    return Math.max(MIN_YEAR, Math.min(MAX_YEAR, year));
  }

  /** 기본 정산 기간 모드(매월 시작일 기준)로 연간 요약을 만든다. */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, int startDay, String filterWorkplaceId, int year) {
    return of(workplaces, shifts, adjustments, deposits, startDay, PayPeriod.MODE_DEFAULT, filterWorkplaceId, year);
  }

  /**
   * 정산 기간 프리셋({@code periodMode})과 정산 시작일({@code startDay})을 반영해
   * 선택한 해(year)의 1월~12월 정산 월을 합산한 연간 요약을 만든다.
   * year는 1900~2999로 보정하고, 알 수 없는 periodMode·startDay도 기존 규칙대로 정리한다.
   */
  public static Summary of(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, int startDay, String periodMode, String filterWorkplaceId, int year) {
    Summary s = new Summary();
    s.year = normalizeYear(year);
    s.startDay = PayCycle.normalizeStartDay(startDay);
    s.periodMode = PayPeriod.normalizeMode(periodMode);
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    s.filterWorkplaceId = filter == null ? "" : filter;
    Workplace fw = null;
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w != null && w.id != null && w.id.equals(filter)) {
          fw = w;
          break;
        }
      }
    }
    if (fw == null) s.scopeLabel = ALL_SCOPE;
    else s.scopeLabel = fw.name == null || fw.name.isEmpty() ? "선택 근무지" : fw.name;

    for (int m = 1; m <= 12; m++) {
      LocalDate[] range = PayPeriod.rangeFor(s.year, m, s.startDay, s.periodMode);
      String key = PayAdjustment.monthKey(s.year, m);
      PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], filter,
          adjustments, key);
      Month row = new Month();
      row.year = s.year;
      row.month = m;
      row.monthKey = key;
      row.from = range[0];
      row.toExclusive = range[1];
      row.minutes = Math.max(0, r.minutes);
      row.workedDays = Math.max(0, r.workedDays);
      row.shiftCount = Math.max(0, r.shiftCount);
      row.overtimeMinutes = Math.max(0, r.overtimeMinutes);
      row.nightMinutes = Math.max(0, r.nightMinutes);
      row.specialWorkMinutes = Math.max(0, r.specialWorkMinutes);
      row.specialWorkDays = Math.max(0, r.specialWorkDays);
      row.holidayMinutes = addInt(Math.max(0, r.holidayMinutes), Math.max(0, r.holidayOverMinutes));
      row.gross = r.gross;
      row.net = r.net;
      row.adjustDeduct = Math.max(0L, r.adjustDeduct);
      row.tax = addLong(Math.max(0L, r.deductions.incomeTax), Math.max(0L, r.deductions.localTax));
      row.insurance = addLong(addLong(Math.max(0L, r.deductions.pension), Math.max(0L, r.deductions.health)),
          addLong(Math.max(0L, r.deductions.longTermCare), Math.max(0L, r.deductions.employment)));
      // PeriodTotals와 같은 기록 판정: 근무·지급·차감이 있는 달만 합계에 넣는다.
      row.hasRecord = r.shiftCount > 0 || r.gross != 0L || r.net != 0L || r.adjustDeduct > 0L
          || !r.appliedAdjustments.isEmpty() || r.workedDays > 0 || r.minutes > 0;

      if (row.hasRecord) {
        s.months++;
        s.minutes = addInt(s.minutes, row.minutes);
        s.workedDays = addInt(s.workedDays, row.workedDays);
        s.shiftCount = addInt(s.shiftCount, row.shiftCount);
        s.overtimeMinutes = addInt(s.overtimeMinutes, row.overtimeMinutes);
        s.nightMinutes = addInt(s.nightMinutes, row.nightMinutes);
        s.specialWorkMinutes = addInt(s.specialWorkMinutes, row.specialWorkMinutes);
        s.specialWorkDays = addInt(s.specialWorkDays, row.specialWorkDays);
        s.holidayMinutes = addInt(s.holidayMinutes, row.holidayMinutes);
        s.gross = addLong(s.gross, row.gross);
        s.taxable = addLong(s.taxable, Math.max(0L, r.taxable));
        s.nonTaxable = addLong(s.nonTaxable, Math.max(0L, r.gross - Math.max(0L, r.taxable)));
        s.incomeTax = addLong(s.incomeTax, Math.max(0L, r.deductions.incomeTax));
        s.localTax = addLong(s.localTax, Math.max(0L, r.deductions.localTax));
        s.tax = addLong(s.tax, row.tax);
        s.pension = addLong(s.pension, Math.max(0L, r.deductions.pension));
        s.health = addLong(s.health, Math.max(0L, r.deductions.health));
        s.longTermCare = addLong(s.longTermCare, Math.max(0L, r.deductions.longTermCare));
        s.employment = addLong(s.employment, Math.max(0L, r.deductions.employment));
        s.insurance = addLong(s.insurance, row.insurance);
        s.deduction = addLong(s.deduction, Math.max(0L, r.deduction));
        s.adjustDeduct = addLong(s.adjustDeduct, row.adjustDeduct);
        s.net = addLong(s.net, row.net);
        s.weeklyAllowance = addLong(s.weeklyAllowance, Math.max(0L, r.weeklyAllowance));
        s.mealAllowance = addLong(s.mealAllowance, Math.max(0L, r.mealAllowance));
      }

      // v0.3.9: 근무지·정산 기간별 분할 입금 합계와 "입금 없음 확인(0원)"을 DepositLedger로 대조한다.
      DepositLedger.Summary ds = DepositLedger.summarize(deposits, key, r.net, filter, s.startDay, s.periodMode);
      row.depositStatus = ds.status;
      row.depositCount = ds.count;
      if (ds.status == DepositLedger.STATUS_RECORDED) {
        row.hasDeposit = true;
        row.actual = ds.total;
        row.depositDiff = ds.diff;
        s.depositMonths++;
        s.actualDeposit = addLong(s.actualDeposit, ds.total);
        s.depositExpectedNet = addLong(s.depositExpectedNet, r.net);
        s.depositDiff = addLong(s.depositDiff, row.depositDiff);
        if (row.depositDiff == 0L) s.depositMatched++;
        else if (row.depositDiff < 0L) s.depositUnder++;
        else s.depositOver++;
      } else if (ds.status == DepositLedger.STATUS_ABSENT) {
        row.confirmedAbsent = true;
        row.actual = 0L;
        row.depositDiff = ds.diff;
        s.depositMonths++;
        s.depositAbsent++;
        s.depositExpectedNet = addLong(s.depositExpectedNet, r.net);
        s.depositDiff = addLong(s.depositDiff, row.depositDiff);
        // v0.4.0: 입금 없음 확인도 차이 부호로 분류한다 — 예상 실수령액이 0원인 달(차이 0원)은 '일치'로 센다(DepositHistory.tone과 같은 규칙).
        if (row.depositDiff == 0L) s.depositMatched++;
        else if (row.depositDiff < 0L) s.depositUnder++;
        else s.depositOver++;
      }
      s.monthRows.add(row);
    }
    return s;
  }

  /**
   * 연간 요약에서 고를 수 있는 해의 범위 {@code [가장 이른 해, 가장 늦은 해]} — 기준 연도(정산 월의 해)와
   * 자료가 있는 해(등록된 근무지의 근무·추가 지급/차감·실제 입금, 같은 근무지 필터)를 모두 포함한다. 자료가 없으면 기준 연도 하나.
   * 기본 정산 기간(매월 1일~말일) 기준이라 근무 날짜의 해가 그대로 정산 월의 해다.
   */
  public static int[] availableYears(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, String filterWorkplaceId, int anchorYear) {
    return availableYears(workplaces, shifts, adjustments, deposits, filterWorkplaceId, anchorYear, 1,
        PayPeriod.MODE_DEFAULT);
  }

  /**
   * v0.3.7: 정산 시작일·정산 기간 프리셋을 반영해 고를 수 있는 해 범위를 구한다 — 근무 날짜가 속한
   * <b>정산 월</b>의 해를 쓴다. 예: 전월 16일~당월 15일 프리셋에서 2026-12-20 근무는 2027-01 정산 월이라
   * 2027년 연간 보기에 들어가는데, 날짜의 해(2026)만 보면 범위가 [2026, 2026]이 되어 2027년으로 넘어갈 수 없고
   * 2026년 보기에는 기록이 없어 보였습니다.
   */
  public static int[] availableYears(List<Workplace> workplaces, List<Shift> shifts, List<PayAdjustment> adjustments,
      List<Payslip.ActualDeposit> deposits, String filterWorkplaceId, int anchorYear, int startDay,
      String periodMode) {
    int anchor = normalizeYear(anchorYear);
    int day = PayCycle.normalizeStartDay(startDay);
    String mode = PayPeriod.normalizeMode(periodMode);
    int min = anchor;
    int max = anchor;
    String filter = filterWorkplaceId == null || filterWorkplaceId.isEmpty() ? null : filterWorkplaceId;
    Set<String> known = new HashSet<>();
    if (workplaces != null) {
      for (Workplace w : workplaces) {
        if (w == null || w.id == null) continue;
        if (filter != null && !filter.equals(w.id)) continue;
        known.add(w.id);
      }
    }
    if (shifts != null) {
      for (Shift s : shifts) {
        if (s == null || s.workplaceId == null || !known.contains(s.workplaceId)) continue;
        LocalDate d = s.day();
        if (d == null) continue;
        int y = payMonthYear(d, day, mode);
        if (y < MIN_YEAR || y > MAX_YEAR) continue;
        if (y < min) min = y;
        if (y > max) max = y;
      }
    }
    if (adjustments != null) {
      for (PayAdjustment a : adjustments) {
        if (a == null) continue;
        String wid = a.workplaceId == null ? "" : a.workplaceId;
        if (filter != null && !wid.isEmpty() && !filter.equals(wid)) continue;
        if (!wid.isEmpty() && !known.contains(wid)) continue;
        int y = yearOfMonth(a.month);
        if (y < 0) continue;
        if (y < min) min = y;
        if (y > max) max = y;
      }
    }
    if (deposits != null) {
      String filterScope = filter == null ? "" : filter;
      for (Payslip.ActualDeposit dep : deposits) {
        if (dep == null) continue;
        // v0.3.9: 입금 기록(금액>0)과 "입금 없음 확인(0원)" 둘 다 자료가 있는 해로 본다(옛 0원 미입력은 제외).
        if (dep.countedAmount() <= 0L && !dep.noDeposit) continue;
        // v0.4.0: 지금 보고 있는 근무지 필터의 범위에 드는 입금 기록만 해 범위에 넣는다 — 다른 근무지·전체 근무지 범위 기록이
        // 필터의 연도 선택 범위를 늘려 기록 없는 해로 넘어가게 하지 않는다(옛 기록은 그 달에 새 기록이 없으면 어느 범위에나 보이므로 포함).
        if (!dep.legacyScope()) {
          String wid = dep.workplaceId == null ? "" : dep.workplaceId;
          if (!filterScope.equals(wid)) continue;
        }
        int y = yearOfMonth(dep.month);
        if (y < 0) continue;
        if (y < min) min = y;
        if (y > max) max = y;
      }
    }
    return new int[] {min, max};
  }

  /**
   * v0.3.7: 날짜 d가 속한 정산 월의 해 — {@link PayPeriod#rangeFor}(year, month, startDay, mode) 기간이
   * d를 포함하는 그 정산 월의 연도다.
   * 기본 모드(정산 월 = 기간이 시작하는 달)는 d의 일이 시작일보다 앞이면 전 달, 전월 16일~당월 15일은
   * d의 일이 16일 이상이면 다음 달의 해가 된다. d가 null이면 -1.
   */
  public static int payMonthYear(LocalDate d, int startDay, String periodMode) {
    if (d == null) return -1;
    if (PayPeriod.isPrev16(periodMode)) {
      return d.getDayOfMonth() >= PayPeriod.PREV16_START_DAY ? d.plusMonths(1).getYear() : d.getYear();
    }
    int s = PayCycle.normalizeStartDay(startDay);
    return d.getDayOfMonth() < s ? d.minusMonths(1).getYear() : d.getYear();
  }

  /** 정규화한 월 키(yyyy-MM)에서 연도를 읽는다. 잘못된 값이면 -1. */
  static int yearOfMonth(String monthKey) {
    String k = PayAdjustment.normalizeMonth(monthKey);
    if (k.length() < 4) return -1;
    for (int i = 0; i < 4; i++) {
      char c = k.charAt(i);
      if (c < '0' || c > '9') return -1;
    }
    int y = Integer.parseInt(k.substring(0, 4));
    if (y < MIN_YEAR || y > MAX_YEAR) return -1;
    return y;
  }

  /** "0원" / "+12,000원" / "-50,000원" (PayRules.won은 음수에 '-'를 붙인다). */
  public static String signedWon(long diff) {
    if (diff == 0L) return "0원";
    if (diff > 0L) return "+" + PayRules.won(diff) + "원";
    if (diff == Long.MIN_VALUE) return "-" + PayRules.won(Long.MAX_VALUE) + "원";
    return "-" + PayRules.won(-diff) + "원";
  }

  private static String twoDigits(int n) {
    return n < 10 ? "0" + n : String.valueOf(n);
  }

  private static void row(StringBuilder sb, Object... cells) {
    for (int i = 0; i < cells.length; i++) {
      if (i > 0) sb.append(',');
      Object c = cells[i];
      if (c instanceof Number || c instanceof Boolean) sb.append(c);
      else sb.append(PayStore.csv(String.valueOf(c)));
    }
    sb.append("\r\n");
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
}
