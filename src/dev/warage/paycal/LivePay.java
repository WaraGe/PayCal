// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.3 — 출근 중(clock-in)일 때의 실시간 근무시간·예상 수당 계산 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * 「지금 출근」으로 기록 중인 진행 중 근무의 실시간 시간·예상 수당(간판 기능 Overtime Live).
 *
 * <ul>
 *   <li><b>시급제</b>: (경과 분 − 휴게) × 시급으로 예상 금액을 보여 준다 —
 *       {@code 근무 중 · 2시간 15분 · 예상 약 24,500원}. 5인 이상 가산·주휴수당은 최종 기록에서 계산한다.</li>
 *   <li><b>월급제</b>: 월 기본급은 이미 정해져 있으므로 <b>기본 시간(regularStartMin~regularEndMin) 밖</b>으로
 *       나간 연장 시간만 골라 연장수당(1.5배 + 야간 가산이 켜져 있으면 야간 연장 0.5배)을 별도로 보여 준다.
 *       기본 시간 안이면 {@code 기본 시간 내}만 표시하고, 기본 시간이 설정되지 않은 월급제는 금액을 만들지 않는다.</li>
 *   <li><b>24시간 상한</b>: 경과가 24시간(1440분)을 넘으면 24시간에서 자른다(퇴근 기록의
 *       {@link Shift#endMinForElapsed}와 같은 규칙).</li>
 *   <li><b>Long 안전</b>: 출근 시각·지금 시각의 차이가 넘쳐도(overflow) 자르고, 시급이 아주 커도 금액이
 *       음수로 돌지 않게 포화한다.</li>
 * </ul>
 *
 * 이 클래스는 백그라운드 서비스·새 권한 없이 화면이 보일 때만(포그라운드 Handler, {@link #TICK_MS} 주기,
 * onPause에서 중지) 부르는 것을 전제로 한다.
 */
public final class LivePay {
  /** 화면이 보일 때만 도는 갱신 주기(30초). 표시가 분 단위라 1초 타이머가 필요 없다. */
  public static final long TICK_MS = 30_000L;
  /** 한 근무의 최대 경과(분) — 24시간. */
  public static final int MAX_MINUTES = Shift.MAX_SPAN_MINUTES;

  private static final long MS_PER_MINUTE = 60_000L;

  private LivePay() {}

  /** 진행 중 근무 한 건의 실시간 상태. active=false면 출근 기록이 없거나 근무지를 찾을 수 없다. */
  public static final class State {
    public boolean active;
    /** 자정 기준 출근 시각(분). */
    public int startMin;
    /** 출근 + 경과(24시간 상한)로 본 종료 시각(분, 자정 기준; 1440 이상이면 다음 날). */
    public int endMin;
    /** 경과 분(1분 미만은 0, 24시간 상한으로 자름). */
    public int elapsedMinutes;
    /** 휴게로 뺀 분(경과 안에서만). */
    public int breakMinutes;
    /** 실제 근무 분 = 경과 − 휴게(24시간 상한). */
    public int workedMinutes;
    /** 경과가 24시간을 넘어 상한으로 잘렸는지. */
    public boolean capped;
    /** 월급제 여부. */
    public boolean salaried;
    /** 월급제에서 기본 출퇴근 시간 창이 설정돼 있는지. */
    public boolean hasRegularWindow;
    /** 월급제 기본 시간 밖 연장이 진행 중인지. */
    public boolean overtime;
    /** 월급제 연장 시간(분). */
    public int overtimeMinutes;
    /** 월급제 야간 연장 시간(분). */
    public int nightOvertimeMinutes;
    /** 기준 시급(시급제는 시급, 월급제는 통상시급). */
    public long hourlyWage;
    /** 시급제는 전체 예상액, 월급제는 연장수당 예상액(기본 시간 내·미설정이면 0). */
    public long payEstimate;

    /** 달력 탭 배지·타이머 한 줄 — "근무 중 · 2시간 15분 · 예상 약 24,500원". */
    public String compactLine() {
      if (!active) return "";
      StringBuilder sb = new StringBuilder("근무 중 · ").append(PayRules.hoursLabel(workedMinutes));
      if (salaried) {
        if (hasRegularWindow) {
          if (overtime) {
            sb.append(" · 연장수당 약 ").append(PayRules.won(payEstimate)).append("원");
          } else {
            sb.append(" · 기본 시간 내");
          }
        } else {
          sb.append(" · 월급제 (기본급 포함)");
        }
      } else if (hourlyWage <= 0L) {
        sb.append(" · 시급 미설정");
      } else {
        sb.append(" · 예상 약 ").append(PayRules.won(payEstimate)).append("원");
      }
      if (capped) sb.append(" · 24시간 상한");
      return sb.toString();
    }

    /** 기준·제외 안내 한 줄 — "시급 10,320원 기준 · 휴게 60분 제외 · 5인 이상 가산·주휴수당은 최종 기록에서 계산". */
    public String note() {
      if (!active) return "";
      StringBuilder sb = new StringBuilder();
      if (salaried) {
        if (hasRegularWindow) {
          sb.append("통상시급 ").append(PayRules.won(hourlyWage)).append("원 기준 · 기본 시간 밖 연장 1.5배");
          if (overtimeMinutes > 0) sb.append(" · 연장 ").append(PayRules.hoursLabel(overtimeMinutes));
          if (nightOvertimeMinutes > 0) sb.append(" · 야간 연장 ").append(PayRules.hoursLabel(nightOvertimeMinutes));
        } else {
          sb.append("월급제는 기본급이 고정이라 연장수당만 따로 보여 줍니다 — 근무지 설정에서 기본 출퇴근 시간을 넣으면 연장수당이 계산됩니다");
        }
      } else {
        sb.append("시급 ").append(PayRules.won(hourlyWage)).append("원 기준 · 5인 이상 가산·주휴수당은 최종 기록에서 계산");
      }
      if (breakMinutes > 0) sb.append(" · 휴게 ").append(breakMinutes).append("분 제외");
      if (capped) sb.append(" · 24시간 상한");
      return sb.toString();
    }

    /** 화면 읽기용 설명. */
    public String accessibilityLabel() {
      if (!active) return "";
      String line = compactLine();
      String note = note();
      return note.isEmpty() ? line : line + ". " + note;
    }
  }

  /** 시스템 시간대 기준. */
  public static State of(long clockInAtMs, long nowMs, Workplace workplace) {
    return of(clockInAtMs, nowMs, workplace, ZoneId.systemDefault());
  }

  /** 테스트용 — 시간대를 지정해 경과·출근 시각·날짜 넘김을 계산한다. */
  public static State of(long clockInAtMs, long nowMs, Workplace workplace, ZoneId zone) {
    State s = new State();
    if (clockInAtMs <= 0L || workplace == null) return s;
    s.active = true;
    long elapsedMs = elapsedMillis(clockInAtMs, nowMs);
    long rawMinutes = elapsedMs / MS_PER_MINUTE;
    s.capped = rawMinutes > MAX_MINUTES;
    s.elapsedMinutes = (int) Math.min(MAX_MINUTES, Math.max(0L, rawMinutes));

    ZoneId z = zone == null ? ZoneId.systemDefault() : zone;
    ZonedDateTime start = Instant.ofEpochMilli(clockInAtMs).atZone(z);
    s.startMin = start.getHour() * 60 + start.getMinute();
    int span = s.elapsedMinutes;
    s.endMin = span <= 0 ? s.startMin : (int) Math.min(2879L, (long) s.startMin + span);

    int br = Math.max(0, Math.min(workplace.breakMinutes, span));
    s.breakMinutes = br;
    s.workedMinutes = Math.max(0, span - br);

    s.salaried = workplace.isSalaried();
    s.hourlyWage = Math.max(0L, s.salaried ? PayCalculator.effectiveHourlyWage(workplace) : workplace.hourlyWage);

    if (!s.salaried) {
      s.payEstimate = estimate(s.workedMinutes, s.hourlyWage);
      return s;
    }

    s.hasRegularWindow = RegularHours.isSet(workplace.regularStartMin, workplace.regularEndMin);
    if (!s.hasRegularWindow || span <= 0 || s.hourlyWage <= 0L) return s;
    RegularHours.Split split = RegularHours.split(
        s.startMin, s.endMin, workplace.breakMinutes, workplace.regularStartMin, workplace.regularEndMin);
    s.overtimeMinutes = split.overtimeMinutes;
    s.nightOvertimeMinutes = split.nightOvertimeMinutes;
    s.overtime = split.overtimeMinutes > 0;
    long pay = RegularHours.overtimePay(split.overtimeMinutes, s.hourlyWage);
    if (workplace.nightAllowance) {
      pay = saturatingAdd(pay, RegularHours.nightExtraPay(split.nightOvertimeMinutes, s.hourlyWage));
    }
    s.payEstimate = pay;
    return s;
  }

  /**
   * 출근 시각부터 지금까지의 경과(ms) — 음수·0 출근은 0, 시계가 뒤로 간 경우도 0,
   * 뺄셈이 넘치면 Long.MAX_VALUE로 포화한다.
   */
  static long elapsedMillis(long clockInAtMs, long nowMs) {
    if (clockInAtMs <= 0L || nowMs <= clockInAtMs) return 0L;
    long d = nowMs - clockInAtMs;
    return d < 0L ? Long.MAX_VALUE : d;
  }

  /** 분 단위 예상액(원, 반올림) — 시급이 0 이하면 0, 너무 크면 Long.MAX_VALUE로 포화. */
  static long estimate(int minutes, long hourlyWage) {
    if (minutes <= 0 || hourlyWage <= 0L) return 0L;
    double v = minutes * (double) hourlyWage / 60.0;
    if (v >= (double) Long.MAX_VALUE) return Long.MAX_VALUE;
    long r = Math.round(v);
    return r < 0L ? Long.MAX_VALUE : r;
  }

  private static long saturatingAdd(long a, long b) {
    long x = Math.max(0L, a);
    long y = Math.max(0L, b);
    if (x > Long.MAX_VALUE - y) return Long.MAX_VALUE;
    return x + y;
  }
}
