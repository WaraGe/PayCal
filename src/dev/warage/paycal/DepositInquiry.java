// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.5 — 입금 차액 확인용 정중한 급여 문의 초안 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 「내 예상 급여명세서」에서 실제 입금액을 입력했는데 <b>예상 실수령액과 차액이 있을 때</b>(특히 덜 들어왔을 때)
 * 사장님·점장에게 보낼 <b>정중한 급여 확인 문의 문구</b>를 만든다.
 *
 * <ul>
 *   <li>입금액을 입력하지 않았거나(0 이하) 차액이 0원이면 문구를 만들지 않는다({@link #needed}·{@link #draft} → 빈 문자열) —
 *       카드에서도 차액이 있을 때만 미리보기와 [문의 문구 복사]·[문의 문구 공유] 버튼을 보여 준다.</li>
 *   <li>본문은 짧고 정중하게: 인사 → 예상 금액·실제 입금액·차액 → 명세서 확인 부탁 → (선택) 연장·야간·특근·공휴일 시간 요약 → 감사 인사.</li>
 *   <li>시간 요약은 {@link PayCalculator.Result}의 기록값으로만 만든다 — 연장({@code overtimeMinutes}), 야간({@code nightMinutes}),
 *       특근({@code specialWorkMinutes}/{@code specialWorkDays}), 공휴일({@code holidayMinutes + holidayOverMinutes}, 특근 제외).
 *       0인 항목은 빼고, 모두 0이면 요약 줄 자체를 넣지 않는다.</li>
 *   <li>문구는 기기 안에서만 만들며 복사·공유는 사용자가 버튼을 누를 때만 일어난다(새 권한·자동 전송 없음).</li>
 * </ul>
 */
public final class DepositInquiry {
  /** 공유 시트 제목 접두 — 뒤에 "2026년 12월"이 붙는다. */
  public static final String TITLE_PREFIX = "PayCal 급여 확인 문의 ";

  /** 카드에 붙는 한 줄 안내. */
  public static final String CARD_CAPTION = "입금액이 예상과 다를 때만 정중한 문의 문구를 보여 줍니다. 복사해 사장님·점장님께 보내 보세요.";

  private DepositInquiry() {}

  /** 차액이 있어 문의 문구가 필요한지 — 입금액이 입력됐고(> 0) 예상 실수령액과 다를 때만 true. */
  public static boolean needed(long expectedNet, long actualDeposit) {
    if (actualDeposit <= 0L) return false;
    return actualDeposit != expectedNet;
  }

  /** 덜 들어왔는지(입력된 입금액 < 예상 실수령액). */
  public static boolean underpaid(long expectedNet, long actualDeposit) {
    return actualDeposit > 0L && actualDeposit < expectedNet;
  }

  /** 차액의 절댓값(원) — Long.MIN_VALUE도 넘치지 않는다. */
  public static long difference(long expectedNet, long actualDeposit) {
    long d = Payslip.diff(expectedNet, actualDeposit);
    if (d == Long.MIN_VALUE) return Long.MAX_VALUE;
    return Math.abs(d);
  }

  /** 공유 제목 — "PayCal 급여 확인 문의 2026년 12월". */
  public static String title(int year, int month) {
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    return TITLE_PREFIX + y + "년 " + m + "월";
  }

  /**
   * 기록상 연장·야간·특근·공휴일 시간 요약 — 없으면 빈 문자열.
   * 예: "연장 1시간 30분, 야간 1시간 30분, 특근 7시간 (1일), 공휴일 5시간 30분".
   * 공휴일 시간은 공휴일 수당이 붙는 시간({@code holidayMinutes + holidayOverMinutes})이라 특근으로 따로 센 시간과 겹치지 않는다.
   */
  public static String hoursSummary(PayCalculator.Result r) {
    if (r == null) return "";
    StringBuilder sb = new StringBuilder();
    if (r.overtimeMinutes > 0) appendPart(sb, "연장 " + PayRules.hoursLabel(r.overtimeMinutes));
    if (r.nightMinutes > 0) appendPart(sb, "야간 " + PayRules.hoursLabel(r.nightMinutes));
    if (r.specialWorkMinutes > 0 || r.specialWorkDays > 0) {
      if (r.specialWorkMinutes > 0 && r.specialWorkDays > 0) {
        appendPart(sb, "특근 " + PayRules.hoursLabel(r.specialWorkMinutes) + " (" + r.specialWorkDays + "일)");
      } else if (r.specialWorkMinutes > 0) {
        appendPart(sb, "특근 " + PayRules.hoursLabel(r.specialWorkMinutes));
      } else {
        appendPart(sb, "특근 " + r.specialWorkDays + "일");
      }
    }
    int holiday = r.holidayMinutes + r.holidayOverMinutes;
    if (holiday > 0) appendPart(sb, "공휴일 " + PayRules.hoursLabel(holiday));
    return sb.toString();
  }

  private static void appendPart(StringBuilder sb, String part) {
    if (sb.length() > 0) sb.append(", ");
    sb.append(part);
  }

  /** 문의 문구 초안 — 기록 요약(연장·야간·특근·공휴일) 포함. 차액이 없거나 입금액 미입력이면 빈 문자열. */
  public static String draft(int year, int month, PayCalculator.Result r, long actualDeposit) {
    return draft(year, month, r, actualDeposit, true);
  }

  /** 문의 문구 초안 — {@code includeHours}가 false면 시간 요약 줄을 뺀다. */
  public static String draft(int year, int month, PayCalculator.Result r, long actualDeposit, boolean includeHours) {
    if (r == null || !needed(r.net, actualDeposit)) return "";
    return draft(year, month, r.net, actualDeposit, includeHours ? hoursSummary(r) : "");
  }

  /** 금액만으로 만드는 문의 문구 초안 — 차액이 없거나 입금액 미입력이면 빈 문자열. */
  public static String draft(int year, int month, long expectedNet, long actualDeposit, String hours) {
    if (!needed(expectedNet, actualDeposit)) return "";
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    StringBuilder sb = new StringBuilder();
    sb.append("안녕하세요, ").append(y).append("년 ").append(m).append("월 급여 입금 내역 확인 부탁드립니다. ")
        .append("기록 기준 예상 금액은 ").append(PayRules.won(expectedNet)).append("원, 실제 입금액은 ")
        .append(PayRules.won(actualDeposit)).append("원으로 ")
        .append(PayRules.won(difference(expectedNet, actualDeposit)))
        .append("원 차이가 있어 명세서 확인 가능할까요?");
    if (hours != null && !hours.isEmpty()) {
      sb.append('\n').append("참고로 기록상 ").append(hours).append("입니다.");
    }
    sb.append('\n').append("확인 후 회신 부탁드립니다. 감사합니다.");
    return sb.toString();
  }
}
