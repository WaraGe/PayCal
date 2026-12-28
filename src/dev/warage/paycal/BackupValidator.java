// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.4 — JSON 백업 복원 사전 검증(상세 거부 사유·경고) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 복원하기 <b>전에</b> 백업 JSON을 검사해, 덮어쓰기 전에 사용자가 결과를 알 수 있게 한다.
 *
 * <p>거부(오류) 사유는 그대로 복원하지 않는다:
 * <ul>
 *   <li>비어 있는 내용 / JSON 객체가 아님</li>
 *   <li>파일이 너무 큼(문자 2,000,000자 또는 UTF-8 4MB 초과)</li>
 *   <li>JSON 문법이 깨짐 — {@link Json.ParseException}이 알려 주는 <b>줄·칸</b>을 함께 안내</li>
 *   <li>schema 없음 / {@code paycal.v1}이 아님(다른 앱이거나 더 새로운 버전) / app이 PayCal이 아님</li>
 *   <li>workplaces·shifts·templates 항목이 배열이 아님</li>
 * </ul>
 *
 * <p>경상(복원은 진행) 사유:
 * <ul>
 *   <li>앞쪽 UTF-8 BOM을 제거하고 읽음</li>
 *   <li>배열 안의 객체가 아닌 항목, 날짜가 잘못된 근무(복원에서 빠짐), 없는 근무지를 가리키는 근무</li>
 *   <li>중복 id(v0.0.5: 첫 항목만 id를 유지하고 나머지는 새 id로 바꿈)</li>
 *   <li>v0.0.5: 제어문자·DEL·짝 없는 서로게이트(반쪽 이모지)는 정리하고 알림</li>
 *   <li>v0.0.5: 범위를 벗어난 근무 시각(시작 0~1439분, 종료 1~2879분)은 보정</li>
 *   <li>근무지가 없어 기본 근무지가 만들어짐</li>
 *   <li>허용 범위를 벗어난 숫자(시급·식대·목표 등은 {@link PayStore}가 상한으로 자름)</li>
 * </ul>
 *
 * <p>v0.0.8: 백업은 <b>최상위 멤버만</b> 읽는다(schema·app·workplaces·shifts·templates).
 * {"meta":{"app":"OtherApp","shifts":[…]}} 처럼 다른 객체 안에 들어 있는 값은 앱 이름·스키마 확인에도,
 * 근무 목록에도 쓰지 않는다(PayStore.decode도 최상위만 읽는다).
 */
public final class BackupValidator {
  /** UTF-8 바이트 최대 크기. MainActivity의 파일 읽기 제한과 같다. */
  public static final int MAX_BYTES = 4 * 1024 * 1024;
  /** 문자열 길이 최대(문자). 이보다 길면 JSON 파싱 전에 거부한다. */
  public static final int MAX_CHARS = 2_000_000;
  /** 이 버전이 읽을 수 있는 백업 스키마. */
  public static final String SUPPORTED_SCHEMA = PayData.SCHEMA;
  public static final String EXPECTED_APP = PayStore.APP_ID;

  /** v0.1.7: 빈 백업·BOM만 있는 파일·공백만 있는 입력에 모두 쓰는 공통 문구. */
  public static final String EMPTY_MESSAGE = "백업 내용이 비어 있습니다. JSON 백업 파일이나 복사한 글자를 넣어 주세요.";
  /** v0.1.7: 문법이 깨진 백업에 붙는 공통 접두(뒤에 Json.ParseException의 줄·칸 안내가 붙는다). */
  public static final String CORRUPT_PREFIX = "JSON이 손상되었거나 형식이 올바르지 않습니다: ";
  /**
   * v0.1.8: 문서 제공자가 read()에서 0바이트만 64번 넘게 돌려주며 멈춘 스트림에 보여 줄 공통 문구.
   * PadGuard의 backup_file_stalled 안내와 같은 말로, 백업 복원과 사진 읽기가 같은 문장을 씁니다.
   */
  public static final String STALLED_MESSAGE = "파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.";

  private BackupValidator() {}

  public static final class Result {
    public boolean ok;
    /** BOM을 제거한 정규화 JSON. */
    public String text = "";
    public String schema;
    /** v0.0.9: 백업 최상위 exportedAt 원문(문자열일 때만, 없으면 빈 문자열). */
    public String exportedAt = "";
    public boolean bomRemoved;
    public PayData data;
    public int workplaceCount;
    public int shiftCount;
    public int templateCount;
    /** v0.2.4: 복원된 추가 지급·차감 항목 수. */
    public int adjustmentCount;
    /** v0.2.6: 복원된 휴무·휴가 기록 수. */
    public int leaveCount;
    /** v0.2.8: 복원된 월별 실제 입금액 기록 수. */
    public int depositCount;
    /** v0.2.8: 날짜가 잘못되어 복원에서 빠진 휴무·휴가 수. */
    public int droppedLeaves;
    /** v0.2.8: 귀속 월이 잘못되어 복원에서 빠진 입금액 수. */
    public int droppedDeposits;
    /** v0.2.8: 같은 달이 중복되어 첫 기록만 남긴 입금액 수. */
    public int duplicateDeposits;
    public int droppedShifts;
    /** v0.0.6: 배열 안에 객체가 아니어서 건너뜈 항목 수. */
    public int droppedItems;
    /** v0.0.6: 중복 id라 새 id를 받은 항목 수. */
    public int renamedIds;
    /** v0.0.6: 제어문자·DEL·짝 없는 서로게이트를 정리한 글자 수. */
    public int cleanedChars;
    /** v0.0.6: 범위를 벗어나 보정한 시각 수(근무+템플릿). */
    public int adjustedTimes;
    /** v0.0.6: 허용 범위를 벗어나 보정한 숫자 수. */
    public int clampedNumbers;
    /** v0.2.7: 알 수 없는 공휴일 급여 방식(holidayPayMode)을 법정 기준으로 보정한 수. */
    public int holidayModeBad;
    /** v0.3.2: 보관(archived)한 근무지 수. */
    public int archivedWorkplaces;
    /** v0.3.2: 알 수 없는 정산 기간 프리셋(payPeriodMode)을 기본 모드로 보정한 수. */
    public int periodModeBad;
    /** v0.0.6: 등록되지 않은 근무지를 가리키는 근무 수. */
    public int unknownWorkplaceRefs;
    /** v0.0.6: 근무지·템플릿이 비어 있어 기본값을 넣었는지. */
    public boolean defaultsAdded;
    public final List<String> errors = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();

    /**
     * v0.0.6: 복원 결과를 한눈에 보는 상세 요약(근무지·근무·템플릿 수, 건너뜜·보정 건수).
     * 복원 직후 요약 카드에 그대로 보여 준다.
     */
    public String summaryText() {
      StringBuilder sb = new StringBuilder();
      sb.append("근무지 ").append(PayRules.won(workplaceCount)).append("개 · 근무 ").append(PayRules.won(shiftCount))
          .append("건 · 템플릿 ").append(PayRules.won(templateCount)).append("개");
      if (adjustmentCount > 0) sb.append(" · 추가 지급·차감 ").append(PayRules.won(adjustmentCount)).append("건");
      if (leaveCount > 0) sb.append(" · 휴무·휴가 ").append(PayRules.won(leaveCount)).append("건");
      if (depositCount > 0) sb.append(" · 입금액 ").append(PayRules.won(depositCount)).append("건");
      if (archivedWorkplaces > 0) sb.append(" · 보관 근무지 ").append(PayRules.won(archivedWorkplaces)).append("곳");
      // v0.0.9: 최상위 exportedAt(있으면)을 읽기 쉬운 시각으로 보여 준다. 예전 v1 백업(날짜만·없음)도 그대로 동작한다.
      String exportedLabel = PayStore.exportedAtLabel(exportedAt);
      if (!exportedLabel.isEmpty()) sb.append("\n내보낸 시각: ").append(exportedLabel);
      List<String> skipped = new ArrayList<>();
      if (droppedItems > 0) skipped.add("객체가 아닌 항목 " + PayRules.won(droppedItems) + "개");
      if (droppedShifts > 0) skipped.add("날짜가 잘못된 근무 " + PayRules.won(droppedShifts) + "건");
      if (droppedLeaves > 0) skipped.add("날짜가 잘못된 휴무·휴가 " + PayRules.won(droppedLeaves) + "건");
      if (droppedDeposits > 0) skipped.add("귀속 월이 잘못된 입금액 " + PayRules.won(droppedDeposits) + "건");
      if (!skipped.isEmpty()) sb.append("\n건너뜀: ").append(join(skipped, ", "));
      List<String> fixed = new ArrayList<>();
      if (bomRemoved) fixed.add("앞쪽 UTF-8 BOM 제거");
      if (renamedIds > 0) fixed.add("중복 id " + PayRules.won(renamedIds) + "개에 새 id");
      if (cleanedChars > 0) fixed.add("제어문자·반쪽 이모지 " + PayRules.won(cleanedChars) + "개 정리");
      if (adjustedTimes > 0) fixed.add("범위 밖 시각 " + PayRules.won(adjustedTimes) + "건 보정");
      if (clampedNumbers > 0) fixed.add("범위 밖 숫자 " + PayRules.won(clampedNumbers) + "건 보정");
      if (!fixed.isEmpty()) sb.append("\n보정: ").append(join(fixed, ", "));
      List<String> notes = new ArrayList<>();
      if (unknownWorkplaceRefs > 0) notes.add("등록되지 않은 근무지를 가리키는 근무 " + PayRules.won(unknownWorkplaceRefs) + "건");
      if (duplicateDeposits > 0) notes.add("같은 달 중복 입금액 " + PayRules.won(duplicateDeposits) + "건은 첫 기록만 유지");
      if (defaultsAdded) notes.add("기본 근무지·기본 템플릿 추가");
      if (!notes.isEmpty()) sb.append("\n참고: ").append(join(notes, ", "));
      if (skipped.isEmpty() && fixed.isEmpty() && notes.isEmpty()) sb.append("\n건너뛴 항목이나 보정한 값이 없습니다.");
      return sb.toString();
    }

    public boolean hasWarnings() {
      return !warnings.isEmpty();
    }

    /** 오류를 한 줄씩 "• " 목록으로. 없으면 빈 문자열. */
    public String errorText() {
      return bullets(errors);
    }

    public String warningText() {
      return bullets(warnings);
    }
  }

  private static String bullets(List<String> lines) {
    StringBuilder sb = new StringBuilder();
    for (String s : lines) {
      if (sb.length() > 0) sb.append('\n');
      sb.append("• ").append(s);
    }
    return sb.toString();
  }

  public static Result validate(String raw) {
    Result res = new Result();
    if (raw == null) {
      res.errors.add(EMPTY_MESSAGE);
      return res;
    }
    // v0.0.8: 앞쪽 공백 뒤에 붙은 BOM(" \uFEFF{...}")도 제거한다. 예전에는 text.charAt(0)만 봐서
    // PayStore.decode는 읽는 백업을 검증만 'JSON 객체가 아닙니다'로 거부했다.
    // v0.1.7: BOM만 있는 파일(\uFEFF·공백\uFEFF\n)도 BOM을 떼고 나면 빈 백업이다 — 예전에는
    // 'JSON 객체({ ... })가 아닙니다'로 안내해 빈 파일 안내와 달랐다.
    String text = Json.stripLeadingBom(raw);
    if (text.length() != raw.length()) {
      res.bomRemoved = true;
      res.warnings.add("앞쪽의 UTF-8 BOM을 제거하고 읽었습니다.");
    }
    res.text = text;
    if (text.trim().isEmpty()) {
      res.errors.add(EMPTY_MESSAGE);
      return res;
    }

    // 거대 입력 방어: 문자 수를 먼저 보고, 통과하면 UTF-8 바이트 수를 본다.
    if (text.length() > MAX_CHARS) {
      res.errors.add("백업이 너무 큽니다(최대 " + MB(MAX_BYTES) + ", 현재 " + PayRules.won(text.length())
          + "자). PayCal 백업 JSON인지 확인해 주세요.");
      return res;
    }
    long bytes = text.getBytes(StandardCharsets.UTF_8).length;
    if (bytes > MAX_BYTES) {
      res.errors.add("백업 파일이 너무 큽니다(최대 " + MB(MAX_BYTES) + ", 현재 " + PayRules.won(bytes)
          + "바이트 " + oneDecimal(bytes / (1024.0 * 1024.0)) + "MB). PayCal 백업 JSON인지 확인해 주세요.");
      return res;
    }

    int p = 0;
    while (p < text.length() && Character.isWhitespace(text.charAt(p))) p++;
    if (p >= text.length() || text.charAt(p) != '{') {
      res.errors.add("JSON 객체({ ... })가 아닙니다. PayCal 백업 JSON을 넣어 주세요.");
      return res;
    }

    Map<String, Object> root;
    try {
      root = Json.parseObject(text);
    } catch (Json.ParseException e) {
      res.errors.add(CORRUPT_PREFIX + e.getMessage());
      return res;
    } catch (IllegalArgumentException e) {
      res.errors.add("JSON을 읽을 수 없습니다: " + e.getMessage());
      return res;
    }

    // ---- 스키마·앱 확인
    Object schemaObj = root.get("schema");
    if (schemaObj == null) {
      res.errors.add("PayCal 백업이 아닙니다: schema 항목이 없습니다. PayCal에서 내보낸 JSON 백업을 사용해 주세요.");
      return res;
    }
    String schema = String.valueOf(schemaObj);
    res.schema = schema;
    if (!SUPPORTED_SCHEMA.equals(schema)) {
      if (schema.startsWith("paycal.")) {
        res.errors.add("이 백업의 schema는 '" + schema + "'입니다. 이 버전(PayCal " + AppUpdater.USER_AGENT.replace("PayCal/", "")
            + ")이 읽을 수 있는 schema는 '" + SUPPORTED_SCHEMA + "'뿐입니다. 더 새로운 버전에서 만든 백업이면 앱을 업데이트한 뒤 복원해 주세요.");
      } else {
        res.errors.add("PayCal 백업 스키마가 아닙니다(schema: '" + schema + "').");
      }
      return res;
    }
    Object appObj = root.get("app");
    if (appObj != null && !EXPECTED_APP.equals(String.valueOf(appObj))) {
      res.errors.add("PayCal 백업이 아닙니다(app: '" + appObj + "').");
      return res;
    }
    // v0.0.9: 최상위 exportedAt만 읽는다(다른 객체 안의 exportedAt은 보지 않는다). 해석할 수 없는 값은
    // 경고하지 않고 표시만 생략한다 — 예전·다른 형식의 v1 백업도 그대로 복원된다.
    Object exportedObj = root.get("exportedAt");
    if (exportedObj instanceof String) res.exportedAt = ((String) exportedObj).trim();

    // ---- 배열 종류 확인
    for (String key : new String[] {"workplaces", "shifts", "templates", "adjustments", "leaves", "deposits"}) {
      if (root.containsKey(key) && !(root.get(key) instanceof List)) {
        res.errors.add("'" + key + "' 항목이 배열이 아닙니다. 백업 파일이 손상되었습니다.");
        return res;
      }
    }

    List<Object> wl = Json.list(root, "workplaces");
    List<Object> sl = Json.list(root, "shifts");
    List<Object> tl = Json.list(root, "templates");
    List<Object> al = Json.list(root, "adjustments");
    List<Object> ll = Json.list(root, "leaves");
    List<Object> dl = Json.list(root, "deposits");

    // ---- 구조·참조·중복·범위 경고
    int badW = 0;
    int badS = 0;
    int badT = 0;
    int badA = 0;
    int badDates = 0;
    int unknownWorkplace = 0;
    int dupW = 0, dupS = 0, dupT = 0, dupA = 0;
    int wageOut = 0, breakOut = 0, startDayOut = 0, payDayOut = 0, allowOut = 0, goalOut = 0, salaryOut = 0, offDaysOut = 0;
    int fixedOut = 0, adjustAmountOut = 0, adjustMonthBad = 0, unknownAdjustWorkplace = 0, leaveBad = 0, payTypeBad = 0;
    int regTimeOut = 0, leaveDaysOut = 0, holidayModeBad = 0, periodModeBad = 0, archivedBad = 0;
    int archivedCount = 0;
    int unsafeChars = 0;
    int shiftTimeOut = 0, templateTimeOut = 0;

    Set<String> workplaceIds = new LinkedHashSet<>();
    for (Object o : wl) {
      if (!(o instanceof Map)) {
        badW++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      // v0.1.8: id 중복·참조 판정을 PayStore.decode와 같이 cleanText 뒤 값으로 한다 — 제어문자가 섞인
      // id가 복원 뒤에는 정리되어 같아지는 경우, 예전 검증은 중복·없는 근무지로 잘못 경고했다.
      String rawId = str(m.get("id"));
      String rawName = str(m.get("name"));
      String rawMemo = str(m.get("memo"));
      String id = PayStore.cleanText(rawId);
      if (!id.isEmpty()) workplaceIds.add(id);
      unsafeChars += PayStore.unsafeCharCount(rawId) + PayStore.unsafeCharCount(rawName)
          + PayStore.unsafeCharCount(rawMemo);
      if (outOfRange(Json.num(asMap(m), "hourlyWage", PayRules.MIN_WAGE_2026), 0, PayStore.MAX_HOURLY_WAGE)) wageOut++;
      if (outOfRange(Json.num(asMap(m), "breakMinutes", 0), 0, 600)) breakOut++;
      if (outOfRange(Json.num(asMap(m), "payStartDay", 1), 1, 28)) startDayOut++;
      // v0.3.2: 보관(archived)은 true/false만 — 문자열·숫자는 Json.bool이 읽기는 하지만 경고로 알린다.
      Object archivedObj = m.get("archived");
      if (archivedObj != null && !(archivedObj instanceof Boolean)) archivedBad++;
      if (Json.archivedFlag(archivedObj)) archivedCount++;
      Object periodModeObj = m.get("payPeriodMode");
      if (periodModeObj != null) {
        String pms = PayStore.cleanText(str(periodModeObj));
        if (!pms.isEmpty() && !PayPeriod.MODE_PREV16.equals(pms)) periodModeBad++;
        unsafeChars += PayStore.unsafeCharCount(str(periodModeObj));
      }
      if (outOfRange(Json.num(asMap(m), "payDay", 0), 0, 31)) payDayOut++;
      if (outOfRange(Json.num(asMap(m), "mealAllowance", 0), 0, PayStore.MAX_ALLOWANCE)
          || outOfRange(Json.num(asMap(m), "absenceDeduct", 0), 0, PayStore.MAX_ALLOWANCE)) allowOut++;
      if (outOfRange(Json.num(asMap(m), "monthlyGoal", 0), 0, PayStore.MAX_MONTHLY_GOAL)) goalOut++;
      // v0.2.3: 정규직(월급제) 월 기본급·한 달 고정 휴무일.
      if (outOfRange(Json.num(asMap(m), "baseSalary", 0), 0, PayStore.MAX_BASE_SALARY)) salaryOut++;
      if (outOfRange(Json.num(asMap(m), "monthlyOffDays", 0), 0, PayStore.MAX_MONTHLY_OFF_DAYS)) offDaysOut++;
      // v0.2.4: 급여 모드(payType)·월 고정 수당·월 비과세 식대.
      Object payTypeObj = m.get("payType");
      if (payTypeObj != null) {
        String pt = PayStore.cleanText(str(payTypeObj));
        if (!PayRules.isKnownPayType(pt)) payTypeBad++;
        unsafeChars += PayStore.unsafeCharCount(str(payTypeObj));
      }
      if (outOfRange(Json.num(asMap(m), "fixedAllowance", 0), 0, PayStore.MAX_FIXED_ALLOWANCE)) fixedOut++;
      if (outOfRange(Json.num(asMap(m), "fixedMealNonTax", 0), 0, PayStore.MAX_FIXED_ALLOWANCE)) fixedOut++;
      // v0.2.6: 정직원 기본 출퇴근 시각(-1 또는 0~1439) · 연간 유급휴가(0~365).
      long regS = Json.num(asMap(m), "regularStartMin", -1);
      long regE = Json.num(asMap(m), "regularEndMin", -1);
      if (regS != -1 && outOfRange(regS, 0, 1439)) regTimeOut++;
      if (regE != -1 && outOfRange(regE, 0, 1439)) regTimeOut++;
      double annDays = Json.numDecimal(asMap(m), "annualPaidLeaveDays", LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS);
      if (annDays < 0 || annDays > LeaveBalance.MAX_ANNUAL_PAID_DAYS) leaveDaysOut++;
      Object hpm = m.get("holidayPayMode");
      if (hpm != null) {
        String hpms = PayStore.cleanText(str(hpm));
        if (!PayRules.isKnownHolidayPayMode(hpms)) holidayModeBad++;
        unsafeChars += PayStore.unsafeCharCount(str(hpm));
      }
    }
    Set<String> seenW = new HashSet<>();
    for (Object o : wl) {
      if (!(o instanceof Map)) continue;
      String id = PayStore.cleanText(str(((Map<?, ?>) o).get("id")));
      if (!id.isEmpty() && !seenW.add(id)) dupW++;
    }

    Set<String> seenS = new HashSet<>();
    for (Object o : sl) {
      if (!(o instanceof Map)) {
        badS++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      String rawId = str(m.get("id"));
      String rawWid = str(m.get("workplaceId"));
      String rawMemo = str(m.get("memo"));
      String rawDate = str(m.get("date"));
      String id = PayStore.cleanText(rawId);
      if (!id.isEmpty() && !seenS.add(id)) dupS++;
      unsafeChars += PayStore.unsafeCharCount(rawId) + PayStore.unsafeCharCount(rawWid)
          + PayStore.unsafeCharCount(rawMemo) + PayStore.unsafeCharCount(rawDate);
      if (timeOutOfRange(asMap(m))) shiftTimeOut++;
      // v0.2.4: 휴가 상태(leaveType) — 알 수 없는 값은 일반 근무로 읽는다.
      String rawLeave = str(m.get("leaveType"));
      String leave = PayStore.cleanText(rawLeave);
      if (!leave.isEmpty() && Shift.normalizeLeave(leave).isEmpty()) leaveBad++;
      unsafeChars += PayStore.unsafeCharCount(rawLeave);
      // v0.1.8: PayStore.decode는 날짜도 cleanText 뒤 LocalDate로 읽는다(제어문자가 붙은 날짜는 정리되어
      // 유효해진다). 검증에서도 같은 값으로 판정해 경고와 실제 복원 결과가 어긋나지 않게 한다.
      String d = PayStore.cleanText(rawDate);
      if (parseDate(d) == null) {
        badDates++;
        continue;
      }
      String wid = PayStore.cleanText(rawWid);
      if (wid.isEmpty() || !workplaceIds.contains(wid)) unknownWorkplace++;
    }

    Set<String> seenT = new HashSet<>();
    for (Object o : tl) {
      if (!(o instanceof Map)) {
        badT++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      String rawId = str(m.get("id"));
      String rawName = str(m.get("name"));
      String rawWid = str(m.get("workplaceId"));
      String id = PayStore.cleanText(rawId);
      if (!id.isEmpty() && !seenT.add(id)) dupT++;
      unsafeChars += PayStore.unsafeCharCount(rawId) + PayStore.unsafeCharCount(rawName)
          + PayStore.unsafeCharCount(rawWid);
      if (timeOutOfRange(asMap(m))) templateTimeOut++;
    }

    // v0.2.4: 추가 지급·차감 항목 점검.
    Set<String> seenA = new HashSet<>();
    for (Object o : al) {
      if (!(o instanceof Map)) {
        badA++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      String rawId = str(m.get("id"));
      String rawLabel = str(m.get("label"));
      String rawWid = str(m.get("workplaceId"));
      String rawMonth = str(m.get("month"));
      String id = PayStore.cleanText(rawId);
      if (!id.isEmpty() && !seenA.add(id)) dupA++;
      unsafeChars += PayStore.unsafeCharCount(rawId) + PayStore.unsafeCharCount(rawLabel)
          + PayStore.unsafeCharCount(rawWid) + PayStore.unsafeCharCount(rawMonth);
      String month = PayAdjustment.normalizeMonth(PayStore.cleanText(rawMonth));
      if (month.isEmpty()) {
        adjustMonthBad++;
        continue;
      }
      if (outOfRange(Json.num(asMap(m), "amount", 0), 0, PayStore.MAX_ADJUSTMENT_AMOUNT)) adjustAmountOut++;
      String wid = PayStore.cleanText(rawWid);
      if (!wid.isEmpty() && !workplaceIds.contains(wid)) unknownAdjustWorkplace++;
    }

    // v0.2.8: 휴무·휴가 기록(leaves) 점검 — PayStore.decode와 같은 규칙(cleanText 뒤 날짜·종류·근무지).
    Set<String> seenL = new HashSet<>();
    int badL = 0, dupL = 0, leaveBadDate = 0, leaveKindBad = 0, unknownLeaveWorkplace = 0;
    for (Object o : ll) {
      if (!(o instanceof Map)) {
        badL++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      String rawId = str(m.get("id"));
      String rawWid = str(m.get("workplaceId"));
      String rawDate = str(m.get("date"));
      String rawKind = str(m.get("kind"));
      String rawReason = str(m.get("reason"));
      String rawMemo = str(m.get("memo"));
      String id = PayStore.cleanText(rawId);
      unsafeChars += PayStore.unsafeCharCount(rawId) + PayStore.unsafeCharCount(rawWid)
          + PayStore.unsafeCharCount(rawDate) + PayStore.unsafeCharCount(rawKind)
          + PayStore.unsafeCharCount(rawReason) + PayStore.unsafeCharCount(rawMemo);
      String kind = PayStore.cleanText(rawKind);
      if (!kind.isEmpty() && !LeaveEntry.isKnownKind(kind)) leaveKindBad++;
      String d = PayStore.cleanText(rawDate);
      if (parseDate(d) == null) {
        leaveBadDate++;
        continue;
      }
      // 날짜가 잘못돼 버리는 항목은 PayStore.decode처럼 id를 소비하지 않는다.
      if (!id.isEmpty() && !seenL.add(id)) dupL++;
      String wid = PayStore.cleanText(rawWid);
      if (!wid.isEmpty() && !workplaceIds.contains(wid)) unknownLeaveWorkplace++;
    }

    // v0.2.8: 월별 실제 입금액(deposits) 점검 — 잘못된 귀속 월은 빠진다.
    // v0.3.9: 옛 형식(month·amount만)은 같은 달 첫 기록만 남기고, 새 형식은 id 중복만 경고하며
    // 입금일·근무지·정산 시작일·금액 범위를 점검한다.
    Set<String> seenDep = new HashSet<>();
    Set<String> seenDepIds = new HashSet<>();
    int badD = 0, depositMonthBad = 0, depositAmountOut = 0, dupDeposit = 0;
    int dupLegacyDeposit = 0, dupDepositId = 0, depositDateBad = 0, depositStartOut = 0, unknownDepositWorkplace = 0;
    for (Object o : dl) {
      if (!(o instanceof Map)) {
        badD++;
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      String rawMonth = str(m.get("month"));
      unsafeChars += PayStore.unsafeCharCount(rawMonth);
      String month = PayAdjustment.normalizeMonth(PayStore.cleanText(rawMonth));
      if (month.isEmpty()) {
        depositMonthBad++;
        continue;
      }
      boolean scoped = m.containsKey("workplaceId") || m.containsKey("periodStartDay") || m.containsKey("periodMode")
          || m.containsKey("id") || m.containsKey("noDeposit") || m.containsKey("date");
      if (scoped) {
        String rawId = str(m.get("id"));
        unsafeChars += PayStore.unsafeCharCount(rawId);
        String id = PayStore.cleanText(rawId);
        if (!id.isEmpty() && !seenDepIds.add(id)) dupDepositId++;
        String rawDate = str(m.get("date"));
        unsafeChars += PayStore.unsafeCharCount(rawDate);
        String cleanedDate = PayStore.cleanText(rawDate);
        if (!cleanedDate.isEmpty() && Payslip.cleanDate(cleanedDate).isEmpty()) depositDateBad++;
        String rawWid = str(m.get("workplaceId"));
        unsafeChars += PayStore.unsafeCharCount(rawWid);
        String wid = PayStore.cleanText(rawWid);
        if (!wid.isEmpty() && !workplaceIds.contains(wid)) unknownDepositWorkplace++;
        if (m.containsKey("periodStartDay") && outOfRange(Json.num(asMap(m), "periodStartDay", 1), 1, 28)) depositStartOut++;
      } else if (!seenDep.add(month)) {
        dupLegacyDeposit++;
      }
      if (outOfRange(Json.num(asMap(m), "amount", 0), 0, PayStore.MAX_ADJUSTMENT_AMOUNT)) depositAmountOut++;
    }
    dupDeposit = dupLegacyDeposit + dupDepositId;

    if (badW > 0) res.warnings.add("workplaces 항목 중 " + badW + "개가 객체가 아니라서 건너뜁니다.");
    if (badS > 0) res.warnings.add("shifts 항목 중 " + badS + "개가 객체가 아니라서 건너뜁니다.");
    if (badT > 0) res.warnings.add("templates 항목 중 " + badT + "개가 객체가 아니라서 건너뜁니다.");
    if (badA > 0) res.warnings.add("adjustments 항목 중 " + badA + "개가 객체가 아니라서 건너뜁니다.");
    if (badL > 0) res.warnings.add("leaves 항목 중 " + badL + "개가 객체가 아니라서 건너뜁니다.");
    if (badD > 0) res.warnings.add("deposits 항목 중 " + badD + "개가 객체가 아니라서 건너뜁니다.");
    if (leaveBadDate > 0) res.warnings.add("날짜(yyyy-MM-dd)가 없거나 잘못된 휴무·휴가 " + leaveBadDate + "건은 복원에서 빠집니다.");
    if (leaveKindBad > 0) res.warnings.add("알 수 없는 휴무·휴가 종류(kind) " + leaveKindBad + "건은 정기 휴무로 읽습니다.");
    if (unknownLeaveWorkplace > 0) res.warnings.add("등록되지 않은 근무지를 가리키는 휴무·휴가 " + unknownLeaveWorkplace + "건은 어느 근무지에도 반영되지 않습니다.");
    if (dupL > 0) res.warnings.add("같은 id의 휴무·휴가가 " + dupL + "건 있습니다. 첫 기록만 id를 유지하고 나머지는 새 id로 바꿉니다.");
    if (depositMonthBad > 0) res.warnings.add("귀속 월(yyyy-MM)이 없거나 잘못된 입금액 " + depositMonthBad + "건은 복원에서 빠집니다.");
    if (dupLegacyDeposit > 0) res.warnings.add("같은 달의 입금액이 " + dupLegacyDeposit + "번 있습니다. 첫 기록만 남깁니다.");
    if (dupDepositId > 0) res.warnings.add("같은 id의 입금 기록이 " + dupDepositId + "건 있습니다. 뒤 기록은 새 id로 바꿉니다.");
    if (depositDateBad > 0) res.warnings.add("입금일(yyyy-MM-dd)이 잘못된 입금 기록 " + depositDateBad + "건은 날짜 없음으로 읽습니다.");
    if (unknownDepositWorkplace > 0) res.warnings.add("등록되지 않은 근무지를 가리키는 입금 기록 " + unknownDepositWorkplace
        + "건은 그 근무지 범위에서 보이지 않습니다.");
    if (adjustMonthBad > 0) res.warnings.add("귀속 월(yyyy-MM)이 없거나 잘못된 추가 지급·차감 " + adjustMonthBad + "건은 복원에서 빠집니다.");
    if (unknownAdjustWorkplace > 0) res.warnings.add("등록되지 않은 근무지를 가리키는 추가 지급·차감 " + unknownAdjustWorkplace
        + "건은 어느 정산에도 반영되지 않습니다.");
    if (leaveBad > 0) res.warnings.add("알 수 없는 휴가 상태(leaveType) " + leaveBad + "건은 일반 근무로 읽습니다.");
    if (payTypeBad > 0) res.warnings.add("알 수 없는 급여 모드(payType) " + payTypeBad + "건은 월 기본급 기준(시급제·월급제)으로 보정합니다.");
    if (holidayModeBad > 0) res.warnings.add("알 수 없는 공휴일 급여 방식(holidayPayMode) " + holidayModeBad + "건은 법정 기준(legal)으로 보정합니다.");
    if (archivedBad > 0) res.warnings.add("보관 여부(archived) " + archivedBad + "건은 true/false가 아니어서 true·1만 보관으로 읽습니다.");
    if (periodModeBad > 0) res.warnings.add("알 수 없는 정산 기간 프리셋(payPeriodMode) " + periodModeBad + "건은 기본 모드로 보정합니다.");
    if (dupA > 0) res.warnings.add("같은 id의 추가 지급·차감 항목이 " + dupA + "개 있습니다. 첫 항목만 id를 유지하고 나머지는 새 id로 바꿉니다.");
    if (badDates > 0) res.warnings.add("날짜(yyyy-MM-dd)가 없거나 잘못된 근무 " + badDates + "건은 복원에서 빠집니다.");
    if (unknownWorkplace > 0) res.warnings.add("등록되지 않은 근무지를 가리키는 근무 " + unknownWorkplace
        + "건은 남아 있지만 정산 계산에는 들어가지 않습니다.");
    if (dupW > 0) res.warnings.add("같은 id의 근무지가 " + dupW + "개 있습니다. 첫 항목만 id를 유지하고 나머지는 새 id로 바꿉니다.");
    if (dupS > 0) res.warnings.add("같은 id의 근무가 " + dupS + "건 있습니다. 첫 기록만 id를 유지하고 나머지는 새 id로 바꿉니다.");
    if (dupT > 0) res.warnings.add("같은 id의 템플릿이 " + dupT + "개 있습니다. 첫 항목만 id를 유지하고 나머지는 새 id로 바꿉니다.");
    if (unsafeChars > 0) res.warnings.add("제어문자·깨진 글자·유니코드 줄바꿈(U+2028·U+2029) " + unsafeChars + "개를 정리했습니다(데이터 손실을 막기 위해 탭·줄바꿈만 남깁니다).");
    if (shiftTimeOut > 0) res.warnings.add("범위를 벗어난 근무 시각 " + shiftTimeOut + "건을 보정했습니다(시작 0~1439분, 종료 1~2879분).");
    if (templateTimeOut > 0) res.warnings.add("범위를 벗어난 템플릿 시각 " + templateTimeOut + "건을 보정했습니다(시작 0~1439분, 종료 1~2879분).");

    List<String> rangeNotes = new ArrayList<>();
    if (wageOut > 0) rangeNotes.add("시급 " + wageOut + "건(0~" + PayRules.won(PayStore.MAX_HOURLY_WAGE) + "원)");
    if (breakOut > 0) rangeNotes.add("휴게시간 " + breakOut + "건(0~600분)");
    if (startDayOut > 0) rangeNotes.add("정산 시작일 " + startDayOut + "건(1~28일)");
    if (payDayOut > 0) rangeNotes.add("급여 지급일 " + payDayOut + "건(0~31일)");
    if (allowOut > 0) rangeNotes.add("식대·결근 차감 " + allowOut + "건(최대 " + PayRules.won(PayStore.MAX_ALLOWANCE) + "원)");
    if (goalOut > 0) rangeNotes.add("월 목표 " + goalOut + "건(최대 " + PayRules.won(PayStore.MAX_MONTHLY_GOAL) + "원)");
    if (salaryOut > 0) rangeNotes.add("월 기본급 " + salaryOut + "건(0~" + PayRules.won(PayStore.MAX_BASE_SALARY) + "원)");
    if (offDaysOut > 0) rangeNotes.add("한 달 고정 휴무일 " + offDaysOut + "건(0~" + PayStore.MAX_MONTHLY_OFF_DAYS + "일)");
    if (fixedOut > 0) rangeNotes.add("월 고정 수당·식대 " + fixedOut + "건(최대 " + PayRules.won(PayStore.MAX_FIXED_ALLOWANCE) + "원)");
    if (adjustAmountOut > 0) rangeNotes.add("추가 지급·차감 금액 " + adjustAmountOut + "건(최대 " + PayRules.won(PayStore.MAX_ADJUSTMENT_AMOUNT) + "원)");
    if (depositAmountOut > 0) rangeNotes.add("실제 입금액 " + depositAmountOut + "건(최대 " + PayRules.won(PayStore.MAX_ADJUSTMENT_AMOUNT) + "원)");
    if (depositStartOut > 0) rangeNotes.add("입금 정산 시작일 " + depositStartOut + "건(1~28일)");
    if (!rangeNotes.isEmpty()) {
      res.warnings.add("허용 범위를 벗어난 숫자를 보정합니다: " + join(rangeNotes, ", ") + ".");
    }
    if (wl.isEmpty()) {
      res.warnings.add("근무지가 없는 백업입니다. 복원하면 기본 근무지 '알바 가게'가 만들어집니다.");
    }
    if (tl.isEmpty()) {
      res.warnings.add("템플릿이 없는 백업입니다. 기본 템플릿 2개(오픈·마감)가 들어갑니다.");
    }

    // ---- 실제 복원 데이터
    try {
      res.data = PayStore.decode(text);
    } catch (RuntimeException e) {
      res.errors.add(CORRUPT_PREFIX + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
      return res;
    }
    res.workplaceCount = res.data.workplaces.size();
    res.shiftCount = res.data.shifts.size();
    res.templateCount = res.data.templates.size();
    res.adjustmentCount = res.data.adjustments.size();
    res.leaveCount = res.data.leaves.size();
    res.depositCount = res.data.deposits.size();
    res.droppedShifts = badDates;
    res.droppedLeaves = leaveBadDate;
    res.droppedDeposits = depositMonthBad;
    res.duplicateDeposits = dupDeposit;
    res.droppedItems = badW + badS + badT + badA + badL + badD;
    res.renamedIds = dupW + dupS + dupT + dupA + dupL;
    res.cleanedChars = unsafeChars;
    res.adjustedTimes = shiftTimeOut + templateTimeOut + regTimeOut;
    res.holidayModeBad = holidayModeBad;
    res.periodModeBad = periodModeBad;
    res.archivedWorkplaces = archivedCount;
    res.clampedNumbers = wageOut + breakOut + startDayOut + payDayOut + allowOut + goalOut + salaryOut + offDaysOut
        + fixedOut + adjustAmountOut + leaveDaysOut + depositAmountOut + depositStartOut;
    res.unknownWorkplaceRefs = unknownWorkplace;
    res.defaultsAdded = wl.isEmpty() || tl.isEmpty();
    res.ok = res.errors.isEmpty();
    return res;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(Map<?, ?> m) {
    return (Map<String, Object>) m;
  }

  private static boolean outOfRange(long v, long min, long max) {
    return v < min || v > max;
  }

  /** 시작(min 0~1439)·종료(min 1~2879) 시각이 있어서 허용 범위를 벗어났는지. 값이 없으면 위가 아니다. */
  private static boolean timeOutOfRange(Map<String, Object> m) {
    if (m.containsKey("startMin") && outOfRange(Json.num(m, "startMin", 0), 0, 1439)) return true;
    return m.containsKey("endMin") && outOfRange(Json.num(m, "endMin", 900), 1, 2879);
  }

  private static String str(Object o) {
    return o == null ? "" : String.valueOf(o);
  }

  private static String join(List<String> parts, String sep) {
    StringBuilder sb = new StringBuilder();
    for (String s : parts) {
      if (sb.length() > 0) sb.append(sep);
      sb.append(s);
    }
    return sb.toString();
  }

  private static String MB(int bytes) {
    return (bytes / (1024 * 1024)) + "MB";
  }

  /**
   * v0.1.5: 백업 스트림을 최대 {@code maxBytes}까지 읽어 바이트로 돌려준다(스트림은 닫지 않는다 —
   * 호출자의 try-with-resources가 닫는다).
   *
   * <p>문서 제공자(DocumentsProvider)가 {@code read()}에서 0바이트를 돌려주는 경우를 방어한다:
   * <ul>
   *   <li>일시적인 0바이트 반환은 EOF로 오인하지 않고 이어 읽는다(예전 {@code while (read > 0)}
   *       루프는 일시적 0에서 백업을 잘라 JSON이 손상된 것처럼 보였습니다).</li>
   *   <li>0바이트만 64번 넘게 계속 돌려주는 깨진 스트림은 무한히 맴돌지 않고 IOException으로 끝낸다.</li>
   *   <li>상한을 넘는 바이트는 더 읽지 않고 즉시 IOException("파일이 너무 큽니다")으로 거절한다.</li>
   * </ul>
   */
  public static byte[] readAll(InputStream in, int maxBytes) throws IOException {
    if (in == null) throw new IOException("입력 스트림을 열 수 없습니다");
    if (maxBytes <= 0) throw new IOException("파일이 너무 큽니다");
    ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(64 * 1024, maxBytes));
    byte[] buf = new byte[8 * 1024];
    int zeroReads = 0;
    int n;
    while ((n = in.read(buf)) != -1) {
      if (n == 0) {
        if (++zeroReads > 64) {
          throw new IOException(STALLED_MESSAGE);
        }
        continue;
      }
      zeroReads = 0;
      if ((long) out.size() + (long) n > (long) maxBytes) {
        throw new IOException("파일이 너무 큽니다(최대 " + MB(maxBytes) + ")");
      }
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  private static String oneDecimal(double v) {
    return String.format(java.util.Locale.ROOT, "%.1f", v);
  }

  private static java.time.LocalDate parseDate(String s) {
    // v0.1.8: Shift.day()와 같은 규칙 — 정확히 10자리 ASCII yyyy-MM-dd만 날짜로 본다.
    if (!Shift.isIsoDate(s)) return null;
    try {
      return java.time.LocalDate.parse(s);
    } catch (RuntimeException e) {
      return null;
    }
  }
}
