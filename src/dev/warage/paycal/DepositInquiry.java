// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.5 — 입금 차액 확인용 정중한 급여 문의 초안 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
 *   <li>v0.3.7: 선택형 <b>날짜별 근거</b>({@link #evidence}·{@link #evidenceLine}) — 연장·야간·특근·공휴일이
 *       있는 날을 날짜 순으로 최대 {@link #MAX_EVIDENCE}건({@code 12/19 연장 1시간 30분}, {@code 12/25 공휴일 특근 7시간})
 *       덧붙인다. 기본 OFF이며 사용자가 토글을 켤 때만 문의 문구에 {@code 날짜별 근거: …} 줄이 들어간다.</li>
 * </ul>
 */
public final class DepositInquiry {
  /** 공유 시트 제목 접두 — 뒤에 "2026년 12월"이 붙는다. */
  public static final String TITLE_PREFIX = "PayCal 급여 확인 문의 ";

  /** 카드에 붙는 한 줄 안내. */
  public static final String CARD_CAPTION = "입금액이 예상과 다를 때만 정중한 문의 문구를 보여 줍니다. 복사해 사장님·점장님께 보내 보세요.";

  /** v0.3.7: 문의 문구에 덧붙이는 날짜별 근거 최대 건수. */
  public static final int MAX_EVIDENCE = 5;
  /** v0.3.7: 날짜 근거 토글 칩 이름(기본 OFF). */
  public static final String EVIDENCE_TOGGLE_LABEL = "날짜 근거 포함";
  /** v0.3.7: 문의 문구에서 날짜별 근거를 시작하는 말. */
  public static final String EVIDENCE_PREFIX = "날짜별 근거: ";
  /** v0.3.7: 날짜 근거 토글 아래 한 줄 안내. */
  public static final String EVIDENCE_HINT = "연장·야간·특근·공휴일이 있는 날을 날짜 순으로 최대 5건(날짜 · 시간) 덧붙입니다. 기본은 꺼짐입니다.";

  private DepositInquiry() {}

  /** v0.3.7: 한 날짜의 연장·야간·특근·공휴일 근거 — {@link PayCalculator.DaySummary}의 그날 기록에서 만든다. */
  public static final class Evidence {
    public LocalDate date;
    public int overtimeMinutes;
    public int nightMinutes;
    public int specialWorkMinutes;
    public int holidayWorkMinutes;
    public boolean holiday;
    public boolean specialWork;

    /** "12/19 연장 1시간 30분" / "12/25 공휴일 특근 7시간" / "12/25 공휴일 특근 7시간 · 연장 1시간 30분 · 야간 2시간". */
    public String label() {
      if (date == null) return "";
      StringBuilder parts = new StringBuilder();
      if (holiday && specialWorkMinutes > 0) {
        appendEvidence(parts, "공휴일 특근 " + PayRules.hoursLabel(specialWorkMinutes));
      } else if (holiday && holidayWorkMinutes > 0) {
        appendEvidence(parts, "공휴일 " + PayRules.hoursLabel(holidayWorkMinutes));
      } else if (specialWorkMinutes > 0) {
        appendEvidence(parts, "특근 " + PayRules.hoursLabel(specialWorkMinutes));
      }
      if (overtimeMinutes > 0) appendEvidence(parts, "연장 " + PayRules.hoursLabel(overtimeMinutes));
      if (nightMinutes > 0) appendEvidence(parts, "야간 " + PayRules.hoursLabel(nightMinutes));
      if (parts.length() == 0) return "";
      return date.getMonthValue() + "/" + date.getDayOfMonth() + " " + parts;
    }

    private static void appendEvidence(StringBuilder sb, String part) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append(part);
    }
  }

  /**
   * v0.3.7: 정산 결과(r)의 날짜별(일자 오름차순) 연장·야간·특근·공휴일 근거 목록.
   * 네 항목 중 하나도 없는 날은 뺀다. 문의 문구에는 {@link #evidenceLine(List)}이 앞 {@link #MAX_EVIDENCE}건만 덧붙인다.
   */
  public static List<Evidence> evidence(PayCalculator.Result r) {
    List<Evidence> out = new ArrayList<>();
    if (r == null || r.days == null) return out;
    List<PayCalculator.DaySummary> days = new ArrayList<>(r.days);
    Collections.sort(days, (a, b) -> {
      if (a == null || a.date == null) return (b == null || b.date == null) ? 0 : -1;
      if (b == null || b.date == null) return 1;
      return a.date.compareTo(b.date);
    });
    for (PayCalculator.DaySummary d : days) {
      if (d == null || d.date == null) continue;
      int ot = Math.max(0, d.overtimeMinutes);
      int night = Math.max(0, d.nightMinutes);
      int sp = Math.max(0, d.specialWorkMinutes);
      int hol = Math.max(0, d.holidayWorkMinutes);
      boolean holidayWork = d.holiday && hol > 0;
      if (ot <= 0 && night <= 0 && sp <= 0 && !holidayWork) continue;
      Evidence e = new Evidence();
      e.date = d.date;
      e.overtimeMinutes = ot;
      e.nightMinutes = night;
      e.specialWorkMinutes = sp;
      e.holidayWorkMinutes = hol;
      e.holiday = d.holiday;
      e.specialWork = d.specialWork;
      out.add(e);
    }
    return out;
  }

  /**
   * v0.3.7: 날짜별 근거 한 줄 — "12/19 연장 1시간 30분, 12/25 공휴일 특근 7시간".
   * 날짜 사이는 쉼표, 한 날짜 안의 여러 항목(특근·연장·야간)은 " · "로 잇는다.
   * 최대 {@link #MAX_EVIDENCE}건만 적고 남은 날이 있으면 끝에 " 외 N일"을 붙인다. 없으면 빈 문자열.
   */
  public static String evidenceLine(List<Evidence> list) {
    if (list == null || list.isEmpty()) return "";
    List<String> labels = new ArrayList<>();
    for (Evidence e : list) {
      if (e == null) continue;
      String label = e.label();
      if (!label.isEmpty()) labels.add(label);
    }
    if (labels.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    int shown = Math.min(MAX_EVIDENCE, labels.size());
    for (int i = 0; i < shown; i++) {
      if (i > 0) sb.append(", ");
      sb.append(labels.get(i));
    }
    if (labels.size() > shown) sb.append(" 외 ").append(labels.size() - shown).append("일");
    return sb.toString();
  }

  /** 차액이 있어 문의 문구가 필요한지 — 입금액이 입력됐고(> 0) 예상 실수령액과 다를 때만 true. */
  public static boolean needed(long expectedNet, long actualDeposit) {
    if (actualDeposit <= 0L) return false;
    return actualDeposit != expectedNet;
  }

  /**
   * v0.3.9: 3상태 입금 대조 요약으로 문의 문구가 필요한지.
   * 미입력은 false(안내만), 입금 기록은 합계가 예상과 다를 때, 입금 없음 확인(0원)은 예상액이 0원이 아닐 때 true.
   */
  public static boolean needed(DepositLedger.Summary s) {
    if (s == null) return false;
    if (s.status == DepositLedger.STATUS_RECORDED) return s.total != s.expectedNet;
    if (s.status == DepositLedger.STATUS_ABSENT) return s.expectedNet != 0L;
    return false;
  }

  /** 덜 들어왔는지(입력된 입금액 < 예상 실수령액). */
  public static boolean underpaid(long expectedNet, long actualDeposit) {
    return actualDeposit > 0L && actualDeposit < expectedNet;
  }

  /** v0.3.9: 3상태 입금 대조 요약에서 덜 들어왔는지 — 입금 없음 확인(0원)도 덜 들어온 것으로 본다. */
  public static boolean underpaid(DepositLedger.Summary s) {
    if (s == null) return false;
    if (s.status == DepositLedger.STATUS_RECORDED) return s.total < s.expectedNet;
    if (s.status == DepositLedger.STATUS_ABSENT) return s.expectedNet > 0L;
    return false;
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

  /** 문의 문구 초안 — 기록 요약(연장·야간·특근·공휴일) 포함, 날짜 근거는 뺀다. 차액이 없거나 입금액 미입력이면 빈 문자열. */
  public static String draft(int year, int month, PayCalculator.Result r, long actualDeposit) {
    return draft(year, month, r, actualDeposit, true, false);
  }

  /** 문의 문구 초안 — {@code includeHours}가 false면 시간 요약 줄을 뺀다. 날짜 근거는 뺀다. */
  public static String draft(int year, int month, PayCalculator.Result r, long actualDeposit, boolean includeHours) {
    return draft(year, month, r, actualDeposit, includeHours, false);
  }

  /**
   * v0.3.7: 문의 문구 초안 — {@code includeEvidence}가 true면 기록에 연장·야간·특근·공휴일이 있는 날을
   * 날짜 순으로 최대 {@link #MAX_EVIDENCE}건 날짜별 근거로 덧붙인다(기본 OFF).
   */
  public static String draft(int year, int month, PayCalculator.Result r, long actualDeposit,
      boolean includeHours, boolean includeEvidence) {
    if (r == null || !needed(r.net, actualDeposit)) return "";
    return draft(year, month, r.net, actualDeposit, includeHours ? hoursSummary(r) : "",
        includeEvidence ? evidenceLine(evidence(r)) : "");
  }

  /** 금액만으로 만드는 문의 문구 초안 — 차액이 없거나 입금액 미입력이면 빈 문자열. */
  public static String draft(int year, int month, long expectedNet, long actualDeposit, String hours) {
    return draft(year, month, expectedNet, actualDeposit, hours, "");
  }

  /**
   * v0.3.7: 금액·시간 요약·날짜별 근거로 만드는 문의 문구 초안.
   * 시간 요약과 날짜별 근거는 비어 있으면 그 줄을 넣지 않는다. 날짜별 근거는 "날짜별 근거: …" 줄로 따로 적는다.
   */
  public static String draft(int year, int month, long expectedNet, long actualDeposit, String hours, String evidence) {
    if (!needed(expectedNet, actualDeposit)) return "";
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    StringBuilder sb = new StringBuilder();
    sb.append("안녕하세요, ").append(y).append("년 ").append(m).append("월 급여 입금 내역 확인 부탁드립니다. ")
        .append("기록 기준 예상 금액은 ").append(PayRules.won(expectedNet)).append("원, 실제 입금액은 ")
        .append(PayRules.won(actualDeposit)).append("원으로 ")
        .append(PayRules.won(difference(expectedNet, actualDeposit)))
        .append("원 차이가 있어 명세서 확인 가능할까요?");
    appendClosing(sb, hours, evidence);
    return sb.toString();
  }

  /**
   * v0.3.9: 3상태 입금 대조 요약(분할 입금 합계·입금 없음 확인(0원))으로 만드는 문의 문구 초안.
   * 미입력이거나 차액이 없으면 빈 문자열. 여러 건이거나 입금일이 있으면 "입금 내역: …" 줄로 건별 내역을 적는다.
   */
  public static String draft(int year, int month, PayCalculator.Result r, DepositLedger.Summary s,
      boolean includeHours, boolean includeEvidence) {
    if (r == null || !needed(s)) return "";
    return draft(year, month, s, includeHours ? hoursSummary(r) : "", includeEvidence ? evidenceLine(evidence(r)) : "");
  }

  /** v0.3.9: 시간 요약·날짜별 근거 없이 요약만으로 만드는 문의 문구 초안. */
  public static String draft(int year, int month, DepositLedger.Summary s) {
    return draft(year, month, s, "", "");
  }

  /** v0.3.9: 3상태 입금 대조 요약·시간 요약·날짜별 근거로 만드는 문의 문구 초안. */
  public static String draft(int year, int month, DepositLedger.Summary s, String hours, String evidence) {
    if (!needed(s)) return "";
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    StringBuilder sb = new StringBuilder();
    sb.append("안녕하세요, ").append(y).append("년 ").append(m).append("월 급여 입금 내역 확인 부탁드립니다. ");
    if (s.status == DepositLedger.STATUS_ABSENT) {
      sb.append("기록 기준 예상 금액은 ").append(PayRules.won(s.expectedNet))
          .append("원인데 이번 달 입금 내역이 확인되지 않아(").append(Payslip.CONFIRMED_NONE).append(") ")
          .append(PayRules.won(difference(s.expectedNet, 0L)))
          .append("원 차이가 있습니다. 혹시 입금 일정이나 명세서를 확인해 주실 수 있을까요?");
    } else {
      boolean detailed = s.count > 1 || hasDate(s);
      sb.append("기록 기준 예상 금액은 ").append(PayRules.won(s.expectedNet)).append("원, ")
          .append(detailed ? "실제 입금액 합계는 " : "실제 입금액은 ")
          .append(PayRules.won(s.total)).append("원으로 ")
          .append(PayRules.won(difference(s.expectedNet, s.total)))
          .append("원 차이가 있어 명세서 확인 가능할까요?");
      if (detailed) {
        sb.append('\n').append("입금 내역: ").append(s.breakdownLine());
      }
    }
    appendClosing(sb, hours, evidence);
    return sb.toString();
  }

  private static boolean hasDate(DepositLedger.Summary s) {
    if (s == null) return false;
    for (Payslip.ActualDeposit d : s.records) {
      if (d != null && d.date != null && !d.date.isEmpty()) return true;
    }
    return false;
  }

  private static void appendClosing(StringBuilder sb, String hours, String evidence) {
    if (hours != null && !hours.isEmpty()) {
      sb.append('\n').append("참고로 기록상 ").append(hours).append("입니다.");
    }
    if (evidence != null && !evidence.isEmpty()) {
      sb.append('\n').append(EVIDENCE_PREFIX).append(evidence);
    }
    sb.append('\n').append("확인 후 회신 부탁드립니다. 감사합니다.");
  }
}
