// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.2 — 급여 정산 기간(Pay Period) 프리셋: 매월 1일~말일 · 전월 16일~당월 15일 · 사용자 지정 (순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * 정산 기간 프리셋과 표시 문구.
 *
 * <p>기존 {@link PayCycle#rangeFor}(year, month, startDay)는 "정산 월 = 기간이 <b>시작하는</b> 달" 규칙이다
 * (예: 시작일 25일 → 12월 정산 = 12/25~1/24). 기존 데이터·백업은 그 규칙을 그대로 쓰고, v0.3.2에서 추가한
 * 프리셋 "전월 16일~당월 15일"({@link #MODE_PREV16})만 "정산 월 = 기간이 <b>끝나는</b> 달" 규칙을 쓴다
 * (예: 12월 정산 = 11/16~12/15 — 한국 급여 실무의 "12월 급여는 11/16~12/15 근무분").
 *
 * <ul>
 *   <li>{@link #PRESET_MONTH} — 매월 1일~말일 ({@code startDay=1}, 기본 모드)</li>
 *   <li>{@link #PRESET_PREV16} — 전월 16일~당월 15일 ({@code startDay=16}, {@link #MODE_PREV16})</li>
 *   <li>{@link #PRESET_CUSTOM} — 사용자 지정 시작일 1~28일 (기본 모드, 기존 규칙)</li>
 * </ul>
 */
public final class PayPeriod {
  /** 기존 규칙(정산 월 = 기간 시작 달). 빈 문자열이 기본값이다. */
  public static final String MODE_DEFAULT = "";
  /** 전월 16일~당월 15일(정산 월 = 기간 끝 달). */
  public static final String MODE_PREV16 = "prev16";

  public static final String PRESET_MONTH = "month";
  public static final String PRESET_PREV16 = "prev16";
  public static final String PRESET_CUSTOM = "custom";

  /** 전월 16일~당월 15일 프리셋의 시작일. */
  public static final int PREV16_START_DAY = 16;
  public static final int PREV16_END_DAY = 15;

  private PayPeriod() {}

  /** 알려진 모드만 인정한다. 그 밖(빈 값·null·모르는 값)은 기본 모드. */
  public static String normalizeMode(String raw) {
    if (raw == null) return MODE_DEFAULT;
    return MODE_PREV16.equals(raw.trim()) ? MODE_PREV16 : MODE_DEFAULT;
  }

  public static boolean isPrev16(String mode) {
    return MODE_PREV16.equals(normalizeMode(mode));
  }

  /**
   * 정산 월(year, month)의 기간 [from, toExclusive).
   * 기본 모드는 {@link PayCycle#rangeFor} 그대로, {@link #MODE_PREV16}은 그 달 15일까지(전월 16일 시작).
   */
  public static LocalDate[] rangeFor(int year, int month, int startDay, String mode) {
    int y = Math.max(1900, Math.min(2999, year));
    int m = month < 1 ? 1 : (month > 12 ? 12 : month);
    if (isPrev16(mode)) {
      LocalDate first = LocalDate.of(y, m, 1);
      LocalDate from = first.minusMonths(1).withDayOfMonth(PREV16_START_DAY); // 전월 16일
      LocalDate toExclusive = first.withDayOfMonth(PREV16_END_DAY + 1);      // 당월 16일 = 당월 15일까지
      return new LocalDate[] {from, toExclusive};
    }
    return PayCycle.rangeFor(y, m, PayCycle.normalizeStartDay(startDay));
  }

  /** 근무지 기준 정산 기간. 근무지가 null이면 1일~말일. */
  public static LocalDate[] rangeFor(int year, int month, Workplace w) {
    if (w == null) return rangeFor(year, month, 1, MODE_DEFAULT);
    return rangeFor(year, month, w.payStartDay, w.payPeriodMode);
  }

  /** 저장된 (시작일, 모드)가 어느 프리셋인지. */
  public static String presetOf(int startDay, String mode) {
    if (isPrev16(mode)) return PRESET_PREV16;
    return PayCycle.normalizeStartDay(startDay) == 1 ? PRESET_MONTH : PRESET_CUSTOM;
  }

  /** 프리셋을 고르면 저장할 모드. */
  public static String modeForPreset(String preset) {
    return PRESET_PREV16.equals(preset) ? MODE_PREV16 : MODE_DEFAULT;
  }

  /** 프리셋을 고르면 저장할 시작일(currentStartDay는 사용자 지정일 때 유지). */
  public static int startDayForPreset(String preset, int currentStartDay) {
    if (PRESET_MONTH.equals(preset)) return 1;
    if (PRESET_PREV16.equals(preset)) return PREV16_START_DAY;
    return PayCycle.normalizeStartDay(currentStartDay);
  }

  /** 프리셋 칩 이름. */
  public static String presetLabel(String preset) {
    if (PRESET_MONTH.equals(preset)) return "매월 1일~말일";
    if (PRESET_PREV16.equals(preset)) return "전월 16일~당월 15일";
    return "사용자 지정 시작일 (1~28일)";
  }

  /** 저장된 (시작일, 모드)의 한 줄 설명 — "매월 1일~말일" / "전월 16일~당월 15일" / "매월 25일~다음 달 24일". */
  public static String describe(int startDay, String mode) {
    if (isPrev16(mode)) return "전월 16일~당월 15일";
    int d = PayCycle.normalizeStartDay(startDay);
    if (d == 1) return "매월 1일~말일";
    return "매월 " + d + "일~다음 달 " + (d - 1) + "일";
  }

  /** 짧은 기간 표시 — "11/16 ~ 12/15" (끝 날 포함). 잘못된 기간이면 "". */
  public static String compactRange(LocalDate from, LocalDate toExclusive) {
    if (from == null || toExclusive == null || !toExclusive.isAfter(from)) return "";
    LocalDate last = toExclusive.minusDays(1);
    return from.getMonthValue() + "/" + from.getDayOfMonth() + " ~ " + last.getMonthValue() + "/" + last.getDayOfMonth();
  }

  /** 정산 월의 기간 한 줄 — 예: "12월 정산 기간 · 11/16 ~ 12/15 (전월 16일~당월 15일)". */
  public static String periodLine(int year, int month, int startDay, String mode) {
    LocalDate[] r = rangeFor(year, month, startDay, mode);
    return month + "월 정산 기간 · " + compactRange(r[0], r[1]) + " (" + describe(startDay, mode) + ")";
  }

  /** range [from, toExclusive)에 date가 들어가는지. */
  public static boolean contains(LocalDate[] range, LocalDate date) {
    if (range == null || range.length < 2 || range[0] == null || range[1] == null || date == null) return false;
    return !date.isBefore(range[0]) && date.isBefore(range[1]);
  }
}
