// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 근무지 모델 (순수 Java).
package dev.warage.paycal;

/** 근무지 하나의 근로 조건. */
public final class Workplace {
  public String id;
  public String name;
  /** 근무지 색 칩 인덱스(WorkplaceColors 0..7). */
  public int color;
  /** 시급(원/시간). 함수 시급이 아니면 비워 두고 저장하지 않는다(0이면 미설정). */
  public long hourlyWage;
  /**
   * v0.2.3: 월 기본급(원/월, 정규직·월급제). 0이면 기존 시급제(시급 × 근무시간 + 주휴 + 가산 …),
   * 0보다 크면 월급제(월 기본급 + 가산/추가 수당 + 식대 - 결근 차감)로 계산한다.
   */
  public long baseSalary;
  /** v0.2.3: 한 달 고정 휴무일 수(0~31, 예: 주 1회=4, 주 2회=8). 참고·요약 표시용. */
  public int monthlyOffDays;
  /**
   * v0.2.4: 급여 모드 — "HOURLY"(시급제·알바) / "SALARY"(월급제·정규직).
   * 빈 문자열(예전 데이터·구버전 백업)이면 {@link #isSalaried()}가 baseSalary &gt; 0 여부로 판단한다.
   */
  public String payType;
  /** v0.2.4: 월 고정 과세 수당(원/월 — 직책·자격·포괄고정 수당, 통상임금 포함). 월급제에서만 쓴다. */
  public long fixedAllowance;
  /**
   * v0.2.6: 정직원(월급제) 기본 출근 시각(0..1439, 자정 기준 분). -1이면 미설정 — 기존 월급제 계산 그대로.
   * 예: 16:00 → 960.
   */
  public int regularStartMin = -1;
  /** v0.2.6: 정직원(월급제) 기본 퇴근 시각(0..1439). -1이면 미설정. 종료가 시작보다 작으면 자정 넘김(22:00~06:00). */
  public int regularEndMin = -1;
  /** v0.2.6: 기본 시간 밖 연장 중 야간(22:00~06:00)에 겹치면 야간 가산 0.5배를 더한다(기본 켜짐). */
  public boolean nightAllowance = true;
  /**
   * v0.2.7: 공휴일 급여 방식 — "legal"(법정 기준, 기본) / "extra_15"(빨간날 별도 1.5배 추가수당형).
   * 예전 데이터·백업에는 없어 기본값은 법정 기준이다.
   */
  public String holidayPayMode = PayRules.HOLIDAY_LEGAL;
  /** v0.2.6: 연간 유급휴가 일수(0.5일 단위, 기본 15일). 유급 휴가 잔여 계산에 쓴다. */
  public double annualPaidLeaveDays = LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS;
  /**
   * v0.2.4: 월 고정 식대(원/월). 월 200,000원까지 비과세, 초과분은 과세로 돌린다
   * ({@link PayRules#mealNonTaxFree}/{@link PayRules#mealTaxableExcess}). 월급제에서만 쓴다.
   */
  public long fixedMealNonTax;
  /** 기본 휴게시간(분). 새 근무 추가 시 기본값으로 채워진다. */
  public int breakMinutes;
  /** 상시 5인 이상 사업장 — 연장·야간·휴일 가산(50%) 적용 여부. */
  public boolean fivePlus;
  /** 주휴수당 적용 여부(주 15시간 이상·개근 시). 근무지별로 따로 계산한다. */
  public boolean weeklyAllowance;
  /** 세금/공제 방식: none / freelance(3.3%) / insurance(4대보험). */
  public String taxMode;
  /** 월급 정산 시작일(1~28). 1이면 달력형(1일~말일). */
  public int payStartDay;
  /**
   * v0.3.2: 정산 기간 프리셋 모드 — 빈 문자열(기본: 정산 월 = 기간 시작 달, 기존 규칙) /
   * {@link PayPeriod#MODE_PREV16}(전월 16일~당월 15일, 정산 월 = 기간 끝 달).
   */
  public String payPeriodMode = PayPeriod.MODE_DEFAULT;
  /**
   * v0.3.2: 보관(archive) 여부. 기본 false. 그만둔 근무지의 이름·설정만 잠시 숨겨 새 근무 입력·선택
   * 목록에서 빠지게 하고, 과거 근무 기록·명세서·입금 이력·정산 계산은 그대로 보존한다.
   */
  public boolean archived = false;
  /** 급여 지급일(1~31, 0이면 미설정). 달력 요약의 지급일 D-day 배지에 쓴다. */
  public int payDay;
  /** 식대·수당(원/출근일, 비과세로 보고 공제 대상에서 뺀다). 0이면 없음. */
  public long mealAllowance;
  /** 결근 차감(원/결근일). 0이면 없음. */
  public long absenceDeduct;
  /** 월 목표 실수령액(원). 0이면 목표 없음. 달력·급여 요약의 진행률 막대에 쓴다(v0.0.3). */
  public long monthlyGoal;
  public String memo;

  public Workplace() {
    this.id = "";
    this.name = "";
    this.color = 0;
    this.hourlyWage = PayRules.MIN_WAGE_2026;
    this.baseSalary = 0;
    this.monthlyOffDays = 0;
    this.payType = "";
    this.fixedAllowance = 0;
    this.fixedMealNonTax = 0;
    this.regularStartMin = RegularHours.UNSET;
    this.regularEndMin = RegularHours.UNSET;
    this.nightAllowance = true;
    this.holidayPayMode = PayRules.HOLIDAY_LEGAL;
    this.annualPaidLeaveDays = LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS;
    this.breakMinutes = 0;
    this.fivePlus = false;
    this.weeklyAllowance = true;
    this.taxMode = PayRules.TAX_NONE;
    this.payStartDay = 1;
    this.payPeriodMode = PayPeriod.MODE_DEFAULT;
    this.archived = false;
    this.payDay = 0;
    this.mealAllowance = 0;
    this.absenceDeduct = 0;
    this.monthlyGoal = 0;
    this.memo = "";
  }

  public Workplace(String id, String name, int color, long hourlyWage) {
    this();
    this.id = id;
    this.name = name;
    this.color = color;
    this.hourlyWage = hourlyWage;
  }

  public Workplace copy() {
    Workplace w = new Workplace();
    w.id = id;
    w.name = name;
    w.color = color;
    w.hourlyWage = hourlyWage;
    w.baseSalary = Math.max(0, baseSalary);
    w.monthlyOffDays = PayRules.normalizeOffDays(monthlyOffDays);
    w.payType = PayRules.resolvePayType(payType, w.baseSalary);
    w.fixedAllowance = Math.max(0, fixedAllowance);
    w.fixedMealNonTax = Math.max(0, fixedMealNonTax);
    // v0.2.6: 기본 출퇴근 시간(둘 다 유효할 때만 유지) · 야간 가산 · 연간 유급휴가.
    w.regularStartMin = RegularHours.normalizeClock(regularStartMin);
    w.regularEndMin = RegularHours.normalizeClock(regularEndMin);
    if (!RegularHours.isSet(w.regularStartMin, w.regularEndMin)) {
      w.regularStartMin = RegularHours.UNSET;
      w.regularEndMin = RegularHours.UNSET;
    }
    w.nightAllowance = nightAllowance;
    w.holidayPayMode = PayRules.normalizeHolidayPayMode(holidayPayMode);
    w.annualPaidLeaveDays = LeaveBalance.normalizeAnnualDays(annualPaidLeaveDays);
    w.breakMinutes = breakMinutes;
    w.fivePlus = fivePlus;
    w.weeklyAllowance = weeklyAllowance;
    w.taxMode = PayRules.normalizeTaxMode(taxMode);
    w.payStartDay = PayCycle.normalizeStartDay(payStartDay);
    w.payPeriodMode = PayPeriod.normalizeMode(payPeriodMode);
    w.archived = archived;
    w.payDay = PayCycle.normalizePayDay(payDay);
    w.mealAllowance = mealAllowance;
    w.absenceDeduct = absenceDeduct;
    w.monthlyGoal = monthlyGoal;
    w.memo = memo == null ? "" : memo;
    return w;
  }

  /**
   * v0.0.7: 근무지 설정 한 줄 요약 배지 — 공제 방식·5인 이상 여부·주휴수당 적용 여부.
   * 예: "3.3% 공제 · 5인 미만 · 주휴 적용" / "4대보험 · 5인 이상 · 주휴 제외".
   */
  public String statusBadges() {
    return PayRules.taxModeLabel(taxMode) + " · " + (fivePlus ? "5인 이상" : "5인 미만")
        + " · " + (weeklyAllowance ? "주휴 적용" : "주휴 제외");
  }

  /** v0.3.2: 보관(archive)한 근무지인지. */
  public boolean isArchived() {
    return archived;
  }

  /** v0.3.2: 정산 기간 한 줄 설명 — "매월 1일~말일" / "전월 16일~당월 15일" / "매월 25일~다음 달 24일". */
  public String payPeriodLabel() {
    return PayPeriod.describe(payStartDay, payPeriodMode);
  }

  /** v0.2.3: 월급제(정규직) 근무지인지 — payType이 월급제이거나, 예전 데이터처럼 payType이 비어 있고 월 기본급이 0보다 크면 월급제. */
  public boolean isSalaried() {
    return PayRules.PAY_SALARY.equals(PayRules.resolvePayType(payType, baseSalary));
  }

  /** v0.2.4: 실제 적용 급여 모드 문자열("HOURLY" / "SALARY"). */
  public String effectivePayType() {
    return PayRules.resolvePayType(payType, baseSalary);
  }

  /** v0.2.3: 근무지 한 줄 배지 — 월급제면 "월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일"(+ 고정수당·식대), 시급제면 "". */
  public String salaryBadge() {
    return isSalaried() ? PayRules.salaryLabel(baseSalary, monthlyOffDays, fixedAllowance, fixedMealNonTax) : "";
  }

  /** v0.2.6: 정직원 기준 한 줄 — "기본 16:00~22:00 · 월 4회 · 연 15일" (미설정 시간은 생략). */
  public String regularBasisLabel() {
    if (!isSalaried()) return "";
    StringBuilder sb = new StringBuilder();
    String win = RegularHours.windowLabel(regularStartMin, regularEndMin);
    if (!win.isEmpty()) sb.append("기본 ").append(win);
    if (sb.length() > 0) sb.append(" · ");
    sb.append("월 ").append(PayRules.normalizeOffDays(monthlyOffDays)).append("회");
    sb.append(" · 연 ").append(LeaveBalance.dayLabel(LeaveBalance.normalizeAnnualDays(annualPaidLeaveDays))).append("일");
    return sb.toString();
  }

  /** 근무지 색 칩 팔레트(달력 칸·범례·근무지별 집계에 쓰는 8색). */
  public static final class Colors {
    private Colors() {}

    public static final int[] FILL = {
        0xFFE5484D, 0xFFF76B15, 0xFFF5A524, 0xFF30A46C,
        0xFF0EA5E9, 0xFF3E63DD, 0xFF8E4EC6, 0xFFD6409F
    };
    public static final String[] NAMES = {
        "레드", "오렌지", "앰버", "그린", "스카이", "블루", "퍼플", "핑크"
    };

    public static int colorOf(int index) {
      return FILL[normalize(index)];
    }

    public static String nameOf(int index) {
      return NAMES[normalize(index)];
    }

    public static int normalize(int index) {
      return ((index % FILL.length) + FILL.length) % FILL.length;
    }

    /** 색 칩 위에 올릴 글자색(흰색/진한색 중 대비가 큰 쪽). */
    public static int onColor(int argb) {
      int r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
      double lum = (0.299 * r + 0.587 * g + 0.114 * b);
      return lum > 165 ? 0xFF10161D : 0xFFFFFFFF;
    }

    /** 달력 칸 안의 옅은 칩 배경(같은 색 22% + 투명). */
    public static int softFill(int argb) {
      return (argb & 0x00FFFFFF) | 0x38000000;
    }
  }
}
