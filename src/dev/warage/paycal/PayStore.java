// SPDX-License-Identifier: GPL-3.0-only
// PayCal — JSON 백업/복원, 저장소 인터페이스, CSV 급여명세서 (순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 기기 저장(SharedPreferences 문자열 한 칸)과 JSON 백업·CSV 내보내기. */
public final class PayStore {
  public static final String KEY_DATA = "paycal_data_v1";
  /** v0.5.0: 앱 데이터 prefs 파일 이름 — MainActivity와 홈 화면 위젯(WidgetActionReceiver)이 함께 쓴다. */
  public static final String PREFS_APP = "paycal";
  public static final String APP_ID = "PayCal";
  /** v0.0.8: JSON 백업 파일 제안 이름 접두·접미. */
  public static final String BACKUP_FILE_PREFIX = "PayCal-backup-";
  /** v0.0.8: CSV 정산 내역 파일 제안 이름 접두. */
  public static final String SUMMARY_FILE_PREFIX = "PayCal-summary-";

  /**
   * v0.2.2: 백업 내용 지문(SHA-256)을 계산할 때 쓰는 고정 exportedAt. 지문은 <b>내용</b>만의 요약이라
   * 백업 시각(exportedAt)이 달라도 같은 기록이면 같은 지문이 나와야 하므로 시각 부분을 고정값으로 끼워 hash한다.
   */
  static final String SIGNATURE_EXPORTED_AT = "2000-01-01T00:00:00+00:00";

  /**
   * v0.2.2: 지금 데이터의 <b>내용 지문</b> — {@link #encode(PayData, String)} 결과에서 exportedAt만
   * 고정값으로 바꾼 문자열의 SHA-256(소문자 64자 hex).
   *
   * <p>근무지·근무·템플릿의 <b>건수</b>가 같아도 메모·시급·시간·이름 같은 내용이 바뀌면 지문이 달라져,
   * {@link BackupStamp#changeHint(String, int, int, int, String)}와 복원 요약이 “이후 변경됨 — 다시 백업하세요”를
   * 감지할 수 있다. encode와 같은 정리·정규화 규칙을 그대로 타므로 저장·백업 문자열과 항상 일치한다.
   * 데이터가 null이거나 해시를 만들지 못하면 빈 문자열(지문 없음).
   */
  public static String backupSignature(PayData data) {
    if (data == null) return "";
    try {
      byte[] text = encode(data, SIGNATURE_EXPORTED_AT).getBytes(java.nio.charset.StandardCharsets.UTF_8);
      java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(text);
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  /**
   * v0.0.8: 백업 파일 제안 이름 — {@code PayCal-backup-YYYYMMDD-HHmm.json}.
   * 같은 날 여러 번 저장해도 파일이 서로 겹치지 않도록 분 단위 시각까지 넣는다. null이면 지금 시각.
   */
  public static String backupFileName(LocalDateTime at) {
    LocalDateTime t = at == null ? LocalDateTime.now() : at;
    return String.format(java.util.Locale.ROOT, "%s%04d%02d%02d-%02d%02d.json", BACKUP_FILE_PREFIX,
        t.getYear(), t.getMonthValue(), t.getDayOfMonth(), t.getHour(), t.getMinute());
  }

  /** v0.0.8: 정산 CSV 파일 제안 이름 — {@code PayCal-summary-YYYY-MM.csv} (정산 월 기준). */
  public static String summaryFileName(int year, int month) {
    return String.format(java.util.Locale.ROOT, "%s%04d-%02d.csv", SUMMARY_FILE_PREFIX, year, month);
  }

  /**
   * v0.0.4: 복원 시 허용하는 값의 상한. 손상되거나 악의적인 백업의 비정상 숫자(Long.MAX_VALUE 등)가
   * 계산을 넘치게 하지 않도록 여기서 자르고, BackupValidator가 경고로 알린다.
   */
  public static final long MAX_HOURLY_WAGE = 10_000_000L;
  public static final long MAX_ALLOWANCE = 100_000_000L;
  public static final long MAX_MONTHLY_GOAL = 1_000_000_000L;
  /** v0.2.3: 월 기본급 상한(원/월). 비정상적으로 큰 백업 숫자가 계산을 넘치게 하지 않게 자른다. */
  public static final long MAX_BASE_SALARY = 1_000_000_000L;
  /** v0.2.3: 한 달 고정 휴무일 상한(회). */
  public static final int MAX_MONTHLY_OFF_DAYS = PayRules.MAX_OFF_DAYS;
  /** v0.2.4: 월 고정 수당·월 고정 식대 상한(원/월). */
  public static final long MAX_FIXED_ALLOWANCE = 100_000_000L;
  /** v0.2.4: 추가 지급·차감 항목 금액 상한(원/월). */
  public static final long MAX_ADJUSTMENT_AMOUNT = 100_000_000L;

  static long clamp(long v, long min, long max) {
    if (v < min) return min;
    return Math.min(v, max);
  }

  /**
   * v0.0.5: 저장·복원해도 안전한 글자로 정리한다. 탭(\t)·줄바꿈(\n)만 남기고 C0 제어문자와 DEL을
   * 지우며, 짝이 없는 서로게이트(반쪽 이모지)는 U+FFFD로 바꾼다.
   *
   * <p>이유: SharedPreferences는 문자열을 XML로 저장하는데 NUL·제어문자가 들어가면 XML이 깨져
   * 다시 읽을 때 전체 데이터가 기본값으로 초기화될 수 있다. 백업 복원으로 들어온 제어문자도 같은
   * 위험을 막기 위해 여기서 정리한다.
   *
   * <p>v0.0.9: XML 1.0이 허용하지 않는 U+FFFE·U+FFFF도 제어문자처럼 지운다(이 두 글자가 이름·메모에
   * 들어오면 SharedPreferences XML 쓰기가 실패해 전체 근무 기록을 잃을 수 있다).
   *
   * <p>v0.1.6: 유니코드 줄바꿈 U+2028·U+2029는 줄바꿈({@code \n})으로 바꾼다. 한 줄 배지·CSV 셀·TextView에서
   * 보이지 않는 줄바꿈으로 남거나 내보낼 때 문제를 일으키지 않고, 줄 의미는 그대로 지킨다.
   *
   * <p>v0.2.1: C1 제어 문자(U+0080–U+009F — U+0085 NEL·U+009B CSI 등)도 제어 문자로 보고 지운다.
   * 예전에는 C0와 DEL(0x7F)만 걸러 C1이 이름·메모·배지 한 줄에 그대로 남았다.
   */
  public static String cleanText(String s) {
    if (s == null) return "";
    StringBuilder sb = null;
    int n = s.length();
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c) && i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
        if (sb != null) sb.append(c).append(s.charAt(i + 1));
        i++;
        continue;
      }
      boolean changed;
      char out = c;
      if ((Character.isISOControl(c) && c != '\n' && c != '\t') || c == 0xFFFE || c == 0xFFFF) {
        // v0.2.1: isISOControl은 C0(0x00–0x1F)·DEL(0x7F)·C1(0x80–0x9F)을 모두 포함한다.
        changed = true;
        out = 0;
      } else if (c == '\u2028' || c == '\u2029') {
        // v0.1.6: 유니코드 줄바꿈은 일반 줄바꿈으로 정리한다.
        changed = true;
        out = '\n';
      } else if (Character.isHighSurrogate(c) || Character.isLowSurrogate(c)) {
        changed = true;
        out = '\uFFFD';
      } else {
        changed = false;
      }
      if (!changed) {
        if (sb != null) sb.append(c);
        continue;
      }
      if (sb == null) {
        sb = new StringBuilder(n);
        sb.append(s, 0, i);
      }
      if (out != 0) sb.append(out);
    }
    return sb == null ? s : sb.toString();
  }

  /** cleanText가 바꿀 글자 수(제어문자·DEL·C1·U+FFFE·U+FFFF·U+2028/U+2029·짝 없는 서로게이트). BackupValidator 경고용. */
  public static int unsafeCharCount(String s) {
    if (s == null) return 0;
    int count = 0;
    int n = s.length();
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
          i++;
          continue;
        }
        count++;
      } else if (Character.isLowSurrogate(c)) {
        count++;
      } else if (c == '\u2028' || c == '\u2029' || c == 0xFFFE || c == 0xFFFF
          || (Character.isISOControl(c) && c != '\n' && c != '\t')) {
        count++;
      }
    }
    return count;
  }

  /**
   * v0.0.9: 백업 JSON 최상위 {@code exportedAt} 값 — ISO-8601 오프셋 포함·초 단위
   * (예: {@code 2026-12-26T07:45:12+09:00}). 예전 v1 백업의 날짜만 적힌 {@code 2026-12-26}도 그대로 읽는다.
   */
  public static String exportedAtNow() {
    return java.time.OffsetDateTime.now()
        .truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
        .format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  }

  /**
   * v0.0.9: exportedAt 값 표시(백업 복원 검증 요약용). 새 형식(오프셋 ISO-8601)은 "2026-12-26 07:45",
   * 예전 v1 백업의 날짜만 적힌 값("2026-12-26")은 그대로 보여 준다. 해석할 수 없으면 "".
   */
  public static String exportedAtLabel(String raw) {
    if (raw == null) return "";
    String s = cleanText(raw).trim();
    if (s.isEmpty() || s.length() > 64) return "";
    try {
      java.time.OffsetDateTime odt = java.time.OffsetDateTime.parse(s);
      return String.format(java.util.Locale.ROOT, "%04d-%02d-%02d %02d:%02d",
          odt.getYear(), odt.getMonthValue(), odt.getDayOfMonth(), odt.getHour(), odt.getMinute());
    } catch (RuntimeException ignored) {
    }
    try {
      java.time.LocalDateTime ldt = java.time.LocalDateTime.parse(s);
      return String.format(java.util.Locale.ROOT, "%04d-%02d-%02d %02d:%02d",
          ldt.getYear(), ldt.getMonthValue(), ldt.getDayOfMonth(), ldt.getHour(), ldt.getMinute());
    } catch (RuntimeException ignored) {
    }
    try {
      if (s.length() == 10) {
        java.time.LocalDate d = java.time.LocalDate.parse(s);
        return d.toString();
      }
    } catch (RuntimeException ignored) {
    }
    return "";
  }

  /** v0.2.9: 기본 출퇴근 시각 저장값을 int로 옮기기 전에 -1(미설정)부터 1439 안으로 자른다(캐스트 넘침 방지). */
  static int clampClockLong(long raw) {
    if (raw == RegularHours.UNSET) return RegularHours.UNSET;
    if (raw < 0L) return RegularHours.UNSET;
    if (raw > 1439L) return 1440; // normalizeClock이 UNSET으로 보정
    return (int) raw;
  }

  /** v0.0.9: 시작 시각을 0..1439로 정리한다(범위 밖은 끝값으로 자름). */
  static int normalizeStartMin(long raw) {
    return (int) Math.max(0L, Math.min(1439L, raw));
  }

  /**
   * v0.0.5: 종료 시각 정리. 종료가 시작보다 작으면 자정을 넘긴 근무(예: 22:00~02:00 → 1320, 120)로
   * 보고 +1440을 더한다. 0 이하면 기본 종료(15:00), 같으면 최소 1분으로 보정한다.
   */
  static int normalizeEndMin(int startMin, long rawEnd) {
    long e = rawEnd <= 0L ? 900L : Math.min(1439L + 1440L, rawEnd);
    if (e < startMin) e += 1440L;
    if (e <= startMin) e = Math.min(1439L + 1440L, startMin + 1L);
    return (int) e;
  }

  private PayStore() {}

  /** 플랫폼 저장소 추상화(테스트에서는 Map 기반). */
  public interface Storage {
    String get(String key);

    void put(String key, String value);
  }

  public static PayData load(Storage storage) {
    try {
      String raw = storage == null ? null : storage.get(KEY_DATA);
      if (raw == null || raw.trim().isEmpty()) return PayData.defaults();
      return decode(raw);
    } catch (RuntimeException e) {
      return PayData.defaults();
    }
  }

  public static void save(Storage storage, PayData data) {
    if (storage == null || data == null) return;
    storage.put(KEY_DATA, encode(data));
  }

  // ---------------------------------------------------------------- encode / decode

  public static String encode(PayData data) {
    return encode(data, exportedAtNow());
  }

  /**
   * v0.0.9: exportedAt 값을 지정해 인코딩한다(테스트·재현용). null/빈 값이면 지금 시각.
   * 모든 글자 항목은 cleanText로 정리해 U+FFFE·U+FFFF·DEL·짝 없는 서로게이트가 JSON·SharedPreferences
   * XML에 남지 않아 다시 인코딩해도 같은 바이트가 나온다(왕복 멱등).
   */
  public static String encode(PayData data, String exportedAt) {
    String at = exportedAt == null || exportedAt.trim().isEmpty()
        ? exportedAtNow() : cleanText(exportedAt.trim());
    StringBuilder sb = new StringBuilder();
    sb.append('{');
    sb.append("\"schema\":").append(Json.quote(PayData.SCHEMA)).append(',');
    sb.append("\"app\":").append(Json.quote(APP_ID)).append(',');
    sb.append("\"exportedAt\":").append(Json.quote(at)).append(',');
    sb.append("\"workplaces\":[");
    for (int i = 0; i < data.workplaces.size(); i++) {
      Workplace w = data.workplaces.get(i);
      if (i > 0) sb.append(',');
      long baseOut = clamp(w.baseSalary, 0, MAX_BASE_SALARY);
      boolean regOut = RegularHours.isSet(w.regularStartMin, w.regularEndMin);
      int regStartOut = regOut ? RegularHours.normalizeClock(w.regularStartMin) : RegularHours.UNSET;
      int regEndOut = regOut ? RegularHours.normalizeClock(w.regularEndMin) : RegularHours.UNSET;
      StringBuilder wo = new StringBuilder(Json.obj(
          "id", cleanText(w.id),
          "name", cleanText(w.name),
          "color", w.color,
          "hourlyWage", w.hourlyWage,
          "breakMinutes", w.breakMinutes,
          "fivePlus", w.fivePlus,
          "weeklyAllowance", w.weeklyAllowance,
          "taxMode", PayRules.normalizeTaxMode(w.taxMode),
          "payStartDay", PayCycle.normalizeStartDay(w.payStartDay),
          "payDay", PayCycle.normalizePayDay(w.payDay),
          "mealAllowance", w.mealAllowance,
          "absenceDeduct", w.absenceDeduct,
          "monthlyGoal", w.monthlyGoal,
          "baseSalary", baseOut,
          "monthlyOffDays", PayRules.normalizeOffDays(w.monthlyOffDays),
          // v0.2.4: 시급제·월급제 모드와 월 고정 수당·월 비과세 식대.
          "payType", PayRules.resolvePayType(w.payType, baseOut),
          "fixedAllowance", clamp(w.fixedAllowance, 0, MAX_FIXED_ALLOWANCE),
          "fixedMealNonTax", clamp(w.fixedMealNonTax, 0, MAX_FIXED_ALLOWANCE),
          // v0.2.6: 정직원 기본 출퇴근 시간(-1 = 미설정) · 야간 가산 · 연간 유급휴가 일수.
          "regularStartMin", regStartOut,
          "regularEndMin", regEndOut,
          "nightAllowance", w.nightAllowance,
          "holidayPayMode", PayRules.normalizeHolidayPayMode(w.holidayPayMode),
          "annualPaidLeaveDays", LeaveBalance.normalizeAnnualDays(w.annualPaidLeaveDays),
          "memo", cleanText(w.memo)));
      // v0.3.2: 보관(archived) · 정산 기간 프리셋(payPeriodMode) — 기본값이면 키를 생략해 예전 백업·지문을 그대로 둔다.
      String periodModeOut = PayPeriod.normalizeMode(w.payPeriodMode);
      if (w.archived || !periodModeOut.isEmpty()) {
        wo.setLength(wo.length() - 1);
        if (w.archived) wo.append(",\"archived\":true");
        if (!periodModeOut.isEmpty()) wo.append(",\"payPeriodMode\":").append(Json.quote(periodModeOut));
        wo.append('}');
      }
      sb.append(wo);
    }
    sb.append("],\"shifts\":[");
    for (int i = 0; i < data.shifts.size(); i++) {
      Shift s = data.shifts.get(i);
      if (i > 0) sb.append(',');
      int sStart = normalizeStartMin(s.startMin);
      int sEnd = normalizeEndMin(sStart, s.endMin);
      StringBuilder so = new StringBuilder(Json.obj(
          "id", cleanText(s.id),
          "workplaceId", cleanText(s.workplaceId),
          "date", cleanText(s.date),
          "startMin", sStart,
          "endMin", sEnd,
          "breakMinutes", s.breakMinutes,
          "absent", s.absent,
          "memo", cleanText(s.memo)));
      // v0.2.4: 연차·반차·무급휴가 상태와 특근 표시. 기본값(일반 근무)은 키를 생략해 백업을 크게 하지 않는다.
      String leaveOut = Shift.normalizeLeave(s.leaveType);
      if (!leaveOut.isEmpty() || s.specialWork) {
        so.setLength(so.length() - 1);
        if (!leaveOut.isEmpty()) so.append(",\"leaveType\":").append(Json.quote(leaveOut));
        if (s.specialWork) so.append(",\"specialWork\":true");
        so.append('}');
      }
      sb.append(so);
    }
    sb.append("],\"templates\":[");
    for (int i = 0; i < data.templates.size(); i++) {
      ShiftTemplate t = data.templates.get(i);
      if (i > 0) sb.append(',');
      int tStart = normalizeStartMin(t.startMin);
      int tEnd = normalizeEndMin(tStart, t.endMin);
      sb.append(Json.obj(
          "id", cleanText(t.id),
          "name", cleanText(t.name),
          "workplaceId", cleanText(t.workplaceId),
          "startMin", tStart,
          "endMin", tEnd,
          "breakMinutes", t.breakMinutes));
    }
    // v0.2.4: 당월 추가 지급·차감 항목.
    sb.append("],\"adjustments\":[");
    for (int i = 0; i < data.adjustments.size(); i++) {
      PayAdjustment a = data.adjustments.get(i);
      if (i > 0) sb.append(',');
      sb.append(Json.obj(
          "id", cleanText(a.id),
          "workplaceId", cleanText(a.workplaceId),
          "month", PayAdjustment.normalizeMonth(a.month),
          "label", cleanText(a.label),
          "amount", clamp(a.amount, 0, MAX_ADJUSTMENT_AMOUNT),
          "deduct", a.deduct,
          "taxable", a.taxable));
    }
    // v0.2.6: 정기/추가 휴무 · 유급/무급 휴가 기록.
    sb.append("],\"leaves\":[");
    for (int i = 0; i < data.leaves.size(); i++) {
      LeaveEntry e = data.leaves.get(i);
      if (i > 0) sb.append(',');
      sb.append(Json.obj(
          "id", cleanText(e.id),
          "workplaceId", cleanText(e.workplaceId),
          "date", cleanText(e.date),
          "kind", LeaveEntry.normalizeKind(e.kind),
          "deductPaidLeave", e.deductPaidLeave,
          "reason", cleanText(e.reason),
          "memo", cleanText(e.memo)));
    }
    // v0.2.6: 월별 실제 입금액. v0.3.9: 근무지·정산 기간·입금일·"입금 없음 확인" 기록은 범위 필드를 함께 적는다.
    sb.append("],\"deposits\":[");
    for (int i = 0; i < data.deposits.size(); i++) {
      Payslip.ActualDeposit dep = data.deposits.get(i);
      if (dep == null) continue;
      if (sb.charAt(sb.length() - 1) != '[') sb.append(',');
      if (dep.legacyScope() && !dep.noDeposit && (dep.id == null || dep.id.isEmpty())
          && (dep.date == null || dep.date.isEmpty())) {
        // 옛 버전 월별 기록은 같은 모양(month·amount)으로 적어 예전 백업·내용 지문과 호환한다.
        sb.append(Json.obj(
            "month", PayAdjustment.normalizeMonth(dep.month),
            "amount", clamp(dep.amount, 0, MAX_ADJUSTMENT_AMOUNT)));
      } else {
        sb.append(Json.obj(
            "id", cleanText(dep.id == null ? "" : dep.id),
            "month", PayAdjustment.normalizeMonth(dep.month),
            "date", Payslip.cleanDate(dep.date),
            "amount", dep.noDeposit ? 0L : clamp(dep.countedAmount(), 0, MAX_ADJUSTMENT_AMOUNT),
            "workplaceId", cleanText(dep.workplaceId == null ? "" : dep.workplaceId),
            "periodStartDay", PayCycle.normalizeStartDay(dep.periodStartDay),
            "periodMode", PayPeriod.normalizeMode(dep.periodMode),
            "noDeposit", dep.noDeposit));
      }
    }
    sb.append("]}");
    return sb.toString();
  }

  /**
   * v0.0.7: 빈 id·중복 id에 새 id를 발급하는 선형 할당기.
   * 예전에는 중복 근무 id 수천 건에서 PayData.newId가 목록을 매번 처음부터 훑어 O(n²)(2,000건 2.6초,
   * 8,000건 3분 넘음)였다. 이제 사용된 id를 HashSet으로 유지하고 번호를 이어서 발급한다.
   */
  private static final class IdAllocator {
    final Set<String> used = new LinkedHashSet<>();
    private final String prefix;
    private int seq = 1;

    IdAllocator(String prefix) {
      this.prefix = prefix;
    }

    /** 정리된 id가 비었거나 이미 쓰였으면 새 id를, 아니면 그 id를 그대로 점유해 돌려준다. */
    String claimOrNext(String rawId) {
      if (rawId != null && !rawId.isEmpty() && used.add(rawId)) return rawId;
      String id;
      do {
        id = prefix + (seq++);
      } while (!used.add(id));
      return id;
    }
  }

  public static PayData decode(String json) {
    // v0.0.4: 앞의 UTF-8 BOM은 JSON 공백이 아니라 파서가 숫자로 오인하던 문제 → 먼저 제거한다.
    Map<String, Object> root = Json.parseObject(Json.stripBom(json));
    if (root == null) throw new IllegalArgumentException("백업 내용이 비어 있습니다");
    PayData data = new PayData();
    IdAllocator idsW = new IdAllocator("w");
    IdAllocator idsS = new IdAllocator("s");
    IdAllocator idsT = new IdAllocator("tpl");
    IdAllocator idsA = new IdAllocator("adj");
    IdAllocator idsL = new IdAllocator("lv");
    for (Object o : Json.list(root, "workplaces")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      Workplace w = new Workplace();
      // v0.0.5: 빈 id·중복 id는 새 id로 바꿔 모든 근무지 id가 서로 다르게 한다(왕복 무결성).
      w.id = idsW.claimOrNext(cleanText(Json.str(m, "id", "")));
      w.name = cleanText(Json.str(m, "name", "근무지"));
      w.color = Workplace.Colors.normalize((int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Json.num(m, "color", 0))));
      w.hourlyWage = clamp(Json.num(m, "hourlyWage", PayRules.MIN_WAGE_2026), 0, MAX_HOURLY_WAGE);
      w.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      w.fivePlus = Json.bool(m, "fivePlus", false);
      w.weeklyAllowance = Json.bool(m, "weeklyAllowance", true);
      w.taxMode = PayRules.normalizeTaxMode(Json.str(m, "taxMode", PayRules.TAX_NONE));
      w.payStartDay = PayCycle.normalizeStartDay((int) Math.max(0, Math.min(99, Json.num(m, "payStartDay", 1))));
      // v0.3.2: 보관 여부·정산 기간 프리셋 — 예전 백업에는 없어 기본값(false · 기본 모드)으로 읽는다.
      // v0.3.3: archived는 true/false·1만 보관으로 읽는다(BackupValidator 안내와 같은 규칙 — 숫자 2·-1·문자열 "TRUE"는 보관 아님).
      w.archived = Json.archivedFlag(m.get("archived"));
      w.payPeriodMode = PayPeriod.normalizeMode(cleanText(Json.str(m, "payPeriodMode", "")));
      w.payDay = PayCycle.normalizePayDay((int) Math.max(0, Math.min(99, Json.num(m, "payDay", 0))));
      w.mealAllowance = clamp(Json.num(m, "mealAllowance", 0), 0, MAX_ALLOWANCE);
      w.absenceDeduct = clamp(Json.num(m, "absenceDeduct", 0), 0, MAX_ALLOWANCE);
      w.monthlyGoal = clamp(Json.num(m, "monthlyGoal", 0), 0, MAX_MONTHLY_GOAL);
      // v0.2.3: 정규직(월급제) — 예전 백업에는 없는 필드라 없으면 0(시급제)으로 읽는다.
      w.baseSalary = clamp(Json.num(m, "baseSalary", 0), 0, MAX_BASE_SALARY);
      w.monthlyOffDays = (int) Math.max(0, Math.min(MAX_MONTHLY_OFF_DAYS, Json.num(m, "monthlyOffDays", 0)));
      // v0.2.4: payType이 없는 구버전 백업은 baseSalary > 0이면 월급제, 아니면 시급제로 읽는다.
      // 알 수 없는 값도 같은 기준으로 풀어 안전하게 읽는다.
      w.payType = PayRules.resolvePayType(cleanText(Json.str(m, "payType", "")), w.baseSalary);
      w.fixedAllowance = clamp(Json.num(m, "fixedAllowance", 0), 0, MAX_FIXED_ALLOWANCE);
      w.fixedMealNonTax = clamp(Json.num(m, "fixedMealNonTax", 0), 0, MAX_FIXED_ALLOWANCE);
      // v0.2.6: 정직원 기본 출퇴근 시간·야간 가산·연간 유급휴가 — 예전 백업에는 없어 기본값(미설정·켜짐·15일).
      // v0.2.9: long → int 캐스트 전에 범위로 자른다. 예전에는 4294967296(2^32)이 (int) 캐스트로 0이 되어
      // 00:00 기본 출근으로 둔갑했다(BackupValidator는 범위 밖으로 경고하는데 복원은 유효한 시각으로 읽는 불일치).
      w.regularStartMin = RegularHours.normalizeClock(clampClockLong(Json.num(m, "regularStartMin", RegularHours.UNSET)));
      w.regularEndMin = RegularHours.normalizeClock(clampClockLong(Json.num(m, "regularEndMin", RegularHours.UNSET)));
      if (!RegularHours.isSet(w.regularStartMin, w.regularEndMin)) {
        w.regularStartMin = RegularHours.UNSET;
        w.regularEndMin = RegularHours.UNSET;
      }
      w.nightAllowance = Json.bool(m, "nightAllowance", true);
      // v0.2.7: 공휴일 급여 방식 — 예전 백업에는 없어 법정 기준(legal)으로 읽는다.
      w.holidayPayMode = PayRules.normalizeHolidayPayMode(cleanText(Json.str(m, "holidayPayMode", PayRules.HOLIDAY_LEGAL)));
      w.annualPaidLeaveDays = LeaveBalance.normalizeAnnualDays(
          Json.numDecimal(m, "annualPaidLeaveDays", LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS));
      w.memo = cleanText(Json.str(m, "memo", ""));
      data.workplaces.add(w);
    }
    for (Object o : Json.list(root, "shifts")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      Shift s = new Shift();
      s.id = idsS.claimOrNext(cleanText(Json.str(m, "id", "")));
      s.workplaceId = cleanText(Json.str(m, "workplaceId", ""));
      s.date = cleanText(Json.str(m, "date", ""));
      if (s.day() == null) continue;
      s.startMin = normalizeStartMin(Json.num(m, "startMin", 540));
      s.endMin = normalizeEndMin(s.startMin, Json.num(m, "endMin", 900));
      s.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      s.absent = Json.bool(m, "absent", false);
      // v0.2.4: 연차·반차·무급휴가 상태와 특근 표시 — 예전 백업에는 없어 안전하게 기본값.
      s.leaveType = Shift.normalizeLeave(cleanText(Json.str(m, "leaveType", "")));
      s.specialWork = Json.bool(m, "specialWork", false);
      s.memo = cleanText(Json.str(m, "memo", ""));
      data.shifts.add(s);
    }
    for (Object o : Json.list(root, "templates")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      ShiftTemplate t = new ShiftTemplate();
      t.id = idsT.claimOrNext(cleanText(Json.str(m, "id", "")));
      t.name = cleanText(Json.str(m, "name", "근무"));
      t.workplaceId = cleanText(Json.str(m, "workplaceId", ""));
      t.startMin = normalizeStartMin(Json.num(m, "startMin", 540));
      t.endMin = normalizeEndMin(t.startMin, Json.num(m, "endMin", 900));
      t.breakMinutes = (int) Math.max(0, Math.min(600, Json.num(m, "breakMinutes", 0)));
      data.templates.add(t);
    }
    // v0.2.4: 당월 추가 지급·차감 항목 — 귀속 월이 없거나 잘못된 항목은 버린다.
    for (Object o : Json.list(root, "adjustments")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      PayAdjustment a = new PayAdjustment();
      a.month = PayAdjustment.normalizeMonth(cleanText(Json.str(m, "month", "")));
      if (a.month.isEmpty()) continue;
      a.id = idsA.claimOrNext(cleanText(Json.str(m, "id", "")));
      a.workplaceId = cleanText(Json.str(m, "workplaceId", ""));
      a.label = cleanText(Json.str(m, "label", ""));
      if (a.label.isEmpty()) a.label = "항목";
      a.amount = clamp(Json.num(m, "amount", 0), 0, MAX_ADJUSTMENT_AMOUNT);
      a.deduct = Json.bool(m, "deduct", false);
      a.taxable = Json.bool(m, "taxable", true);
      data.adjustments.add(a);
    }
    // v0.2.6: 휴무·휴가 기록 — 날짜가 잘못된 항목은 버린다. 모르는 종류는 정기 휴무로 읽는다.
    for (Object o : Json.list(root, "leaves")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      LeaveEntry e = new LeaveEntry();
      e.date = cleanText(Json.str(m, "date", ""));
      if (e.day() == null) continue;
      e.id = idsL.claimOrNext(cleanText(Json.str(m, "id", "")));
      e.workplaceId = cleanText(Json.str(m, "workplaceId", ""));
      e.kind = LeaveEntry.normalizeKind(cleanText(Json.str(m, "kind", LeaveEntry.KIND_REGULAR)));
      e.deductPaidLeave = Json.bool(m, "deductPaidLeave", false);
      e.reason = cleanText(Json.str(m, "reason", ""));
      e.memo = cleanText(Json.str(m, "memo", ""));
      data.leaves.add(e);
    }
    // v0.2.6: 월별 실제 입금액 — 귀속 월이 잘못된 항목은 버린다.
    // v0.3.9: 옛 형식(month·amount만)은 같은 달 첫 기록만 남기고(하위 호환), 새 형식은 근무지·정산 기간·
    // 입금일·"입금 없음 확인"을 그대로 읽어 분할 입금 여러 건을 유지한다.
    IdAllocator idsD = new IdAllocator(DepositLedger.ID_PREFIX);
    for (Object o : Json.list(root, "deposits")) {
      if (!(o instanceof Map)) continue;
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      String month = PayAdjustment.normalizeMonth(cleanText(Json.str(m, "month", "")));
      if (month.isEmpty()) continue;
      boolean hasScopeKeys = m.containsKey("workplaceId") || m.containsKey("periodStartDay") || m.containsKey("periodMode");
      // v0.4.0: 옛 형식(month·amount만) 판정은 값이 아니라 '키가 있는지'로 한다 — BackupValidator의 scoped 판정과 같은 기준이다.
      // 예전에는 date 키가 잘못된 날짜라 정리된 뒤 비거나 noDeposit 값이 false이면 새 형식 기록을 옛 형식으로 내려
      // 검증기는 '날짜 없음으로 읽습니다'라고 하는데 복원은 그 달의 다른 옛 기록을 같은 달 중복으로 버리는 불일치가 났다.
      boolean scopedFormat = hasScopeKeys || m.containsKey("id") || m.containsKey("noDeposit") || m.containsKey("date");
      boolean noDeposit = Json.bool(m, "noDeposit", false);
      String date = Payslip.cleanDate(cleanText(Json.str(m, "date", "")));
      if (!scopedFormat) {
        boolean dup = false;
        for (Payslip.ActualDeposit prev : data.deposits) {
          if (prev != null && prev.legacyScope() && month.equals(PayAdjustment.normalizeMonth(prev.month))) {
            dup = true;
            break;
          }
        }
        if (dup) continue;
        data.deposits.add(new Payslip.ActualDeposit(month, clamp(Json.num(m, "amount", 0), 0, MAX_ADJUSTMENT_AMOUNT)));
        continue;
      }
      // v0.4.0: 근무지·정산 기간 키가 없는 새 형식(id·date·noDeposit만 있는 기록)은 전체 근무지·기본 정산 기간으로 읽는다.
      String wid = hasScopeKeys ? cleanText(Json.str(m, "workplaceId", "")) : "";
      int pday = hasScopeKeys ? (int) Math.max(1L, Math.min(28L, Json.num(m, "periodStartDay", 1))) : 1;
      String pmode = hasScopeKeys ? PayPeriod.normalizeMode(cleanText(Json.str(m, "periodMode", ""))) : PayPeriod.MODE_DEFAULT;
      String id = idsD.claimOrNext(cleanText(Json.str(m, "id", "")));
      long amount = clamp(Json.num(m, "amount", 0), 0, MAX_ADJUSTMENT_AMOUNT);
      data.deposits.add(new Payslip.ActualDeposit(id, month, date, noDeposit ? 0L : amount, wid, pday, pmode, noDeposit));
    }
    if (data.workplaces.isEmpty()) {
      // 백업에 근무지가 없으면 기본 근무지를 만들어 최소한 기록은 남길 수 있게 한다.
      data.workplaces.add(PayData.defaults().workplaces.get(0));
    }
    if (data.templates.isEmpty()) data.templates.addAll(ShiftTemplate.defaults());
    return data;
  }

  // ---------------------------------------------------------------- CSV

  /**
   * v0.0.4: 스프레드시트 수식 주입 방지 판정. 값이 =,+,-,@, 탭, CR/LF로 시작하거나
   * 앞쪽 공백·탭을 건너뛴 첫 글자가 =,+,-,@면 위험으로 본다.
   */
  public static boolean startsLikeFormula(String v) {
    if (v == null || v.isEmpty()) return false;
    char first = v.charAt(0);
    // v0.1.6: 유니코드 줄바꿈(U+2028·U+2029)도 줄바꿈으로 본다.
    if (first == '\t' || first == '\r' || first == '\n' || first == '\u2028' || first == '\u2029') return true;
    for (int i = 0; i < v.length(); i++) {
      char c = v.charAt(i);
      if (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == '\u2028' || c == '\u2029') continue;
      return c == '=' || c == '+' || c == '-' || c == '@';
    }
    return false;
  }

  public static String csv(String v) {
    if (v == null) return "";
    // v0.0.4: 줄바꿈을 공백으로 뭉개지 않고 RFC 4180대로 따옴표 안에 그대로 보존한다(아래에서 따옴표 처리).
    String s = v;
    // v0.0.3: 스프레드시트 수식 주입 방지 — 위험한 글자로 시작하는 셀은 앞에 ' 를 붙여 일반 문자열로 만든다.
    if (startsLikeFormula(s)) s = "'" + s;
    if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0
        || s.indexOf('\u2028') >= 0 || s.indexOf('\u2029') >= 0) {
      return "\"" + s.replace("\"", "\"\"") + "\"";
    }
    return s;
  }

  private static void row(StringBuilder sb, Object... cells) {
    for (int i = 0; i < cells.length; i++) {
      if (i > 0) sb.append(',');
      Object c = cells[i];
      if (c instanceof Number || c instanceof Boolean) sb.append(c);
      else sb.append(csv(String.valueOf(c)));
    }
    sb.append("\r\n");
  }

  /**
   * 사람이 읽기 쉬운 CSV 급여명세서. 앞부분에 명세 요약, 가운데 근무 기록, 끝에 항목별 상세.
   * BOM은 넣지 않는다(파일로 저장할 때 호출부에서 붙임).
   */
  public static String exportCsv(PayData data, PayCalculator.Result r, String title) {
    return exportCsv(data, r, title, null);
  }

  /**
   * v0.3.9: 실제 입금 비교(미입력 / 입금 없음 확인(0원) / 입금일·금액 분할 입금 합계와 차이)를 끝에 덧붙인 CSV.
   * {@code deposit}이 null이면 v0.3.8과 같은 CSV다.
   */
  public static String exportCsv(PayData data, PayCalculator.Result r, String title, DepositLedger.Summary deposit) {
    StringBuilder sb = new StringBuilder();
    row(sb, "PayCal 급여명세서", title == null ? "" : title);
    row(sb, "기간", r.from == null ? "" : r.from.toString(), r.toExclusive == null ? "" : r.toExclusive.minusDays(1).toString());
    row(sb);
    row(sb, "근무기록");
    row(sb, "날짜", "요일", "근무지", "시작", "종료", "휴게(분)", "근무시간", "결근", "상태", "메모");
    // v0.3.1: 급여 계산(PayCalculator)과 같은 대상만 적는다 — 등록되지 않은 근무지(삭제된 근무지)를 가리키는
    // 근무는 위 합계에서 빠지는데 근무기록 표에만 남아 합계·근무일수와 어긋났다. 기간이 없으면(한쪽 null)
    // 표를 비운다(예전에는 toExclusive가 null이면 여기서 NullPointerException).
    if (r.from != null && r.toExclusive != null && data != null) {
      List<Shift> list = new ArrayList<>();
      for (Shift s : data.shifts) {
        if (s == null) continue;
        LocalDate d = s.day();
        if (d == null) continue;
        if (d.isBefore(r.from) || !d.isBefore(r.toExclusive)) continue;
        if (r.filterWorkplaceId != null && !r.filterWorkplaceId.equals(s.workplaceId)) continue;
        if (data.workplace(s.workplaceId) == null) continue;
        list.add(s);
      }
      list.sort((a, b) -> {
        int c = a.date.compareTo(b.date);
        return c != 0 ? c : Integer.compare(a.startMin, b.startMin);
      });
      for (Shift s : list) {
        Workplace w = data.workplace(s.workplaceId);
        LocalDate d = s.day();
        String status = s.isLeave() ? s.leaveLabel() : "";
        if (s.specialWork) status = status.isEmpty() ? "특근" : status + " · 특근";
        row(sb, s.date, weekdayKo(d.getDayOfWeek().getValue()), w.name,
            PayRules.clockLabel(s.startMin), PayRules.clockLabel(s.endMin >= 1440 ? s.endMin : (s.endMin <= s.startMin ? s.endMin + 1440 : s.endMin)),
            s.breakMinutes, PayRules.hoursLabel(s.workedMinutes()), s.absent ? "결근" : "", status, s.memo == null ? "" : s.memo);
      }
    }
    row(sb);
    row(sb, "항목별 상세");
    // v0.2.4: 항목별 계산 방법 한 줄(예: 연장 2.0h × 11,962원 × 0.5)을 함께 내보낸다.
    row(sb, "항목", "금액(원)", "계산 방법");
    row(sb, "총 근무시간", PayRules.hoursLabel(r.minutes));
    row(sb, "근무일수", r.workedDays);
    row(sb, "기본급", r.basePay, r.baseFormula);
    row(sb, "주휴수당", r.weeklyAllowance, r.weeklyFormula);
    row(sb, "연장근로 가산", r.overtimeExtra, r.overtimeFormula);
    row(sb, "야간근로 가산", r.nightExtra, r.nightFormula);
    row(sb, "휴일근로 가산", r.holidayExtra, r.holidayFormula);
    row(sb, "특근수당", r.specialWorkExtra, r.specialWorkFormula);
    row(sb, "식대·수당", r.mealAllowance, r.mealFormula);
    row(sb, "월 고정 수당", r.fixedAllowance, r.fixedAllowanceFormula);
    row(sb, "월 고정 식대", r.fixedMealNonTax, r.fixedMealFormula);
    row(sb, "유급 휴가", r.paidLeavePay, r.paidLeaveFormula);
    row(sb, "결근 차감", -r.absenceDeduct, r.absenceFormula);
    for (PayCalculator.AppliedAdjustment a : r.appliedAdjustments) {
      row(sb, a.label, a.deduct ? -a.amount : a.amount,
          PayFormula.adjustment(a.label, a.amount, a.deduct, a.taxable));
    }
    if (r.adjustAddTaxable > 0) row(sb, "추가 지급(과세) 합계", r.adjustAddTaxable);
    if (r.adjustAddNonTax > 0) row(sb, "추가 지급(비과세) 합계", r.adjustAddNonTax);
    row(sb, "세전 합계", r.gross);
    row(sb, "소득세", r.deductions.incomeTax, PayFormula.pctForResult(r, PayRules.INCOME_TAX_PCT));
    row(sb, "지방소득세", r.deductions.localTax, PayFormula.pctForResult(r, PayRules.LOCAL_TAX_PCT));
    row(sb, "국민연금", r.deductions.pension, PayFormula.pctForResult(r, PayRules.PENSION_PCT));
    row(sb, "건강보험", r.deductions.health, PayFormula.pctForResult(r, PayRules.HEALTH_PCT));
    row(sb, "장기요양보험", r.deductions.longTermCare, PayFormula.longTermCare(r.deductions.health));
    row(sb, "고용보험", r.deductions.employment, PayFormula.pctForResult(r, PayRules.EMPLOYMENT_PCT));
    row(sb, "공제 합계", r.deduction);
    if (r.adjustDeduct > 0) row(sb, "차감 합계(가불 등)", -r.adjustDeduct);
    row(sb, "예상 실수령액", r.net);
    if (r.paidLeaveMinutes > 0) row(sb, "유급 휴가 시간", PayRules.hoursLabel(r.paidLeaveMinutes));
    if (r.specialWorkDays > 0) row(sb, "특근 일수", r.specialWorkDays);
    String offBadge = r.salaryOffBadge();
    if (!offBadge.isEmpty()) row(sb, "휴무·특근", offBadge);
    row(sb);
    row(sb, "근무지별 집계");
    row(sb, "근무지", "시급", "근무시간", "기본급", "주휴수당", "가산 합계", "식대·수당", "결근 차감", "세전", "공제", "실수령");
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      row(sb, t.name, t.hourlyWage, PayRules.hoursLabel(t.minutes), t.basePay, t.weeklyAllowance,
          t.overtimeExtra + t.nightExtra + t.holidayExtra + t.specialWorkExtra, t.mealAllowance, -t.absenceDeduct, t.gross, t.deduction, t.net);
    }
    row(sb);
    row(sb, "주차별 주휴수당");
    row(sb, "주차", "기간", "근무시간", "15시간 충족", "개근", "주휴수당(원)", "판정");
    WeeklyAudit.Summary audit = WeeklyAudit.of(r, data == null ? null : data.workplaces);
    for (int i = 0; i < r.weeks.size(); i++) {
      PayCalculator.WeekSummary w = r.weeks.get(i);
      String verdict = i < audit.weeks.size() ? audit.weeks.get(i).reason() : "";
      if (verdict.isEmpty() && i < audit.weeks.size() && audit.weeks.get(i).status == WeeklyAudit.STATUS_ELIGIBLE) {
        verdict = "주휴 지급";
      }
      row(sb, w.index + "주차", w.start + "~" + w.end, PayRules.hoursLabel(w.minutes),
          w.metMinimum ? "O" : "X", w.fullAttendance ? "O" : "X", w.allowance, verdict);
    }
    row(sb, "공제 계산", "항목별 원 단위 버림 후 10원 미만 절사");
    // v0.0.7: 최근 6개월 비교·연간 누적 블록(CSV)
    RecentMonths.Trend trend = recentTrend(data, r);
    if (trend != null) {
      row(sb);
      row(sb, "최근 " + trend.months.size() + "개월 비교", trend.title().replace("최근 ", ""));
      row(sb, "정산 월", "근무시간", "근무일", "세전(원)", "주휴수당(원)", "실수령(원)", "지난달 대비");
      for (int i = 0; i < trend.months.size(); i++) {
        RecentMonths.Month m = trend.months.get(i);
        String d = i == 0 ? "" : RecentMonths.deltaCompact(trend.months.get(i - 1), m);
        row(sb, m.label(), m.hasRecord() ? PayRules.hoursLabel(m.minutes) : "", m.workedDays, m.gross,
            m.weeklyAllowance, m.net, d);
      }
      row(sb, trend.annualYear + "년 누적", PayRules.hoursLabel(trend.annualMinutes), trend.annualMonths + "개월",
          trend.annualGross, "", trend.annualNet, "");
    }
    if (r.minWageSpanNotice != null) row(sb, "안내", r.minWageSpanNotice);
    for (String warn : r.warnings) row(sb, "안내", warn);
    if (deposit != null) {
      row(sb);
      row(sb, "실제 입금 비교", deposit.stateLabel());
      row(sb, "범위", DepositLedger.scopeLabel(deposit.workplaceId, data == null ? null : data.workplaces),
          "정산 시작일 " + deposit.startDay + "일");
      if (deposit.status == DepositLedger.STATUS_RECORDED) {
        row(sb, "입금일", "금액(원)", "구분");
        for (int i = 0; i < deposit.records.size(); i++) {
          Payslip.ActualDeposit d = deposit.records.get(i);
          row(sb, d.date == null ? "" : d.date, d.countedAmount(), "입금 " + (i + 1));
        }
        row(sb, "실제 입금 합계", deposit.total, deposit.count + "건");
        row(sb, "예상 실수령액", deposit.expectedNet);
        row(sb, "차이", deposit.diff, Payslip.diffText(deposit.expectedNet, deposit.total));
      } else if (deposit.status == DepositLedger.STATUS_ABSENT) {
        row(sb, "입금일", "금액(원)", "구분");
        Payslip.ActualDeposit d = deposit.records.isEmpty() ? null : deposit.records.get(0);
        row(sb, d == null || d.date == null ? "" : d.date, 0L, Payslip.CONFIRMED_NONE);
        row(sb, "실제 입금 합계", 0L, Payslip.CONFIRMED_NONE);
        row(sb, "예상 실수령액", deposit.expectedNet);
        row(sb, "차이", deposit.diff, Payslip.diffText(deposit.expectedNet, 0L));
      } else {
        row(sb, "상태", DepositLedger.STATE_UNENTERED, Payslip.UNENTERED_HINT);
      }
    }
    return sb.toString();
  }

  /** v0.0.7: 정산 결과 r의 정산 월·정산 시작일·근무지 필터로 최근 6개월 추이를 만든다. r.from이 없으면 null. */
  private static RecentMonths.Trend recentTrend(PayData data, PayCalculator.Result r) {
    if (data == null || r == null || r.from == null) return null;
    return RecentMonths.of(data.workplaces, data.shifts, r.from.getDayOfMonth(),
        r.filterWorkplaceId, r.from.getYear(), r.from.getMonthValue(), RecentMonths.DEFAULT_MONTHS);
  }

  /**
   * 월별 정산 내역을 사람이 읽는 일반 텍스트로 만든다(v0.0.3). 메신저·메모앱 공유나 복사에 쓴다.
   * CSV와 달리 쉼표 구분 없이 줄 단위 요약이라 길게 붙여넣어 읽기 좋다.
   */
  public static String exportSummaryText(PayData data, PayCalculator.Result r, String title) {
    return exportSummaryText(data, r, title, null);
  }

  /** v0.3.9: "[실제 입금 비교]" 절(미입력 / 입금 없음 확인(0원) / 분할 입금 내역·합계·차이)을 덧붙인 정산 내역 텍스트. */
  public static String exportSummaryText(PayData data, PayCalculator.Result r, String title, DepositLedger.Summary deposit) {
    if (r == null) return "";
    StringBuilder sb = new StringBuilder();
    sb.append("[PayCal] ").append(title == null || title.isEmpty() ? "정산 내역" : title).append('\n');
    if (r.from != null && r.toExclusive != null) {
      sb.append("정산 기간: ").append(PayCycle.rangeLabel(r.from, r.toExclusive)).append('\n');
    }
    sb.append("총 근무 ").append(PayRules.hoursLabel(r.minutes)).append(" · ").append(r.workedDays).append("일");
    if (r.absentCount > 0) sb.append(" · 결근 ").append(r.absentCount).append("건");
    sb.append('\n');
    sb.append("세전 ").append(PayRules.won(r.gross)).append("원 · 공제 ").append(PayRules.won(r.deduction))
        .append("원 · 실수령 ").append(PayRules.won(r.net)).append("원\n");
    sb.append("\n[항목별]\n");
    // v0.2.4: 항목마다 계산 방법 한 줄을 함께 적는다.
    line2(sb, "기본급", r.basePay, r.baseFormula);
    line2(sb, "주휴수당", r.weeklyAllowance, r.weeklyFormula);
    line2(sb, "연장근로 가산", r.overtimeExtra, r.overtimeFormula);
    line2(sb, "야간근로 가산", r.nightExtra, r.nightFormula);
    line2(sb, "휴일근로 가산", r.holidayExtra, r.holidayFormula);
    line2(sb, "특근수당", r.specialWorkExtra, r.specialWorkFormula);
    line2(sb, "식대·수당", r.mealAllowance, r.mealFormula);
    line2(sb, "월 고정 수당", r.fixedAllowance, r.fixedAllowanceFormula);
    line2(sb, "월 고정 식대", r.fixedMealNonTax, r.fixedMealFormula);
    line2(sb, "유급 휴가", r.paidLeavePay, r.paidLeaveFormula);
    line2(sb, "결근 차감", -r.absenceDeduct, r.absenceFormula);
    for (PayCalculator.AppliedAdjustment a : r.appliedAdjustments) {
      line2(sb, a.label, a.deduct ? -a.amount : a.amount,
          PayFormula.adjustment(a.label, a.amount, a.deduct, a.taxable));
    }
    if (r.deductions.incomeTax > 0) line2(sb, "소득세(3%)", -r.deductions.incomeTax, PayFormula.pctForResult(r, PayRules.INCOME_TAX_PCT));
    if (r.deductions.localTax > 0) line2(sb, "지방소득세(0.3%)", -r.deductions.localTax, PayFormula.pctForResult(r, PayRules.LOCAL_TAX_PCT));
    if (r.deductions.pension > 0) line2(sb, "국민연금(4.75%)", -r.deductions.pension, PayFormula.pctForResult(r, PayRules.PENSION_PCT));
    if (r.deductions.health > 0) line2(sb, "건강보험(3.595%)", -r.deductions.health, PayFormula.pctForResult(r, PayRules.HEALTH_PCT));
    if (r.deductions.longTermCare > 0) line2(sb, "장기요양", -r.deductions.longTermCare, PayFormula.longTermCare(r.deductions.health));
    if (r.deductions.employment > 0) line2(sb, "고용보험(0.9%)", -r.deductions.employment, PayFormula.pctForResult(r, PayRules.EMPLOYMENT_PCT));
    if (r.adjustDeduct > 0) line(sb, "차감 합계(가불 등)", -r.adjustDeduct);
    String offBadgeText = r.salaryOffBadge();
    if (!offBadgeText.isEmpty()) sb.append("- 휴무·특근: ").append(offBadgeText).append('\n');
    // v0.0.4: 근무지 필터별 통계 요약(평균 시급·주휴수당 비중·최저임금 대비).
    PayStats stats = PayStats.of(r, data == null ? null : data.shifts, r.filterWorkplaceId);
    if (stats.hasRecord()) {
      sb.append("\n[통계] ").append(stats.summaryLine()).append('\n');
      sb.append(stats.minWageSentence()).append('\n');
    }
    if (!r.workplaces.isEmpty()) {
      sb.append("\n[근무지별]\n");
      for (PayCalculator.WorkplaceTotal t : r.workplaces) {
        sb.append("- ").append(t.name).append(": ").append(PayRules.hoursLabel(t.minutes)).append(" · ")
            .append(t.workedDays).append("일 · 세전 ").append(PayRules.won(t.gross)).append("원 · 실수령 ")
            .append(PayRules.won(t.net)).append("원\n");
      }
    }
    long goal = GoalProgress.totalGoal(data == null ? null : data.workplaces, r.filterWorkplaceId);
    if (goal > 0) {
      sb.append("\n[목표] ").append(GoalProgress.of(goal, r.net).label()).append('\n');
    }
    // v0.0.5: 주별 주휴 브레이크다운·누수 점검(어느 주가 몇 시간 부족한지, 결근·제외로 무엇을 못 받았는지).
    WeeklyAudit.Summary audit = WeeklyAudit.of(r, data == null ? null : data.workplaces);
    if (!audit.weeks.isEmpty()) {
      sb.append("\n[주별 주휴] ").append(audit.headline()).append('\n');
      // v0.0.6: 기간 전체 주휴수당 합계 vs 놓친 주휴·더 일하면 받을 주휴 한 줄 배지
      sb.append("- ").append(audit.totalsLine()).append('\n');
      for (WeeklyAudit.Week w : audit.weeks) {
        sb.append("- ").append(w.summaryLine()).append('\n');
      }
    }
    // v0.0.7: 최근 6개월 비교·연간 누적
    RecentMonths.Trend trend = recentTrend(data, r);
    if (trend != null && trend.hasRecord()) {
      sb.append("\n[").append(trend.title()).append("]\n").append(trend.textLines()).append('\n');
    }
    if (r.minWageSpanNotice != null) sb.append("\n안내: ").append(r.minWageSpanNotice).append('\n');
    for (String warn : r.warnings) sb.append("안내: ").append(warn).append('\n');
    if (deposit != null) sb.append('\n').append(deposit.textLines());
    sb.append("\n공제는 항목별 원 단위 버림 후 10원 미만 절사 기준입니다. 참고용 예상 금액입니다.");
    return sb.toString();
  }

  private static void line(StringBuilder sb, String label, long amount) {
    sb.append("- ").append(label).append(": ").append(PayRules.won(amount)).append("원\n");
  }

  /** v0.2.4: 금액 + (계산 방법) 한 줄. 계산식이 비면 금액만. */
  private static void line2(StringBuilder sb, String label, long amount, String formula) {
    sb.append("- ").append(label).append(": ").append(PayRules.won(amount)).append("원");
    if (formula != null && !formula.isEmpty()) sb.append(" (").append(formula).append(')');
    sb.append('\n');
  }

  public static String weekdayKo(int isoMon1) {
    switch (isoMon1) {
      case 1: return "월";
      case 2: return "화";
      case 3: return "수";
      case 4: return "목";
      case 5: return "금";
      case 6: return "토";
      default: return "일";
    }
  }
}
