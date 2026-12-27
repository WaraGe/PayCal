// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 급여명세서·근로계약서 한국어 텍스트 파서 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 급여명세서·근로계약서에서 읽은 <b>한국어 텍스트</b>를 분석해 근무지 설정값으로 바꾼다.
 *
 * <p>이 클래스는 OCR이 아니다. 사용자가 사진 속 글자를 기기 기본 글자 추출(아이폰 라이브 텍스트,
 * 갤럭시 텍스트 추출, Google 렌즈 등)로 복사·공유해 넘겨준 글자만 해석한다. 문서에
 * 적혀 있지 않은 값은 <b>추측해서 채우지 않고</b> null로 둔다(월급만 있고 시급이 없을 때는 월 209시간
 * 기준으로 역산하되 결과에 그 사실을 남긴다).
 */
public final class DocumentParser {
  public static final int DOC_UNKNOWN = 0;
  public static final int DOC_PAYSLIP = 1;
  public static final int DOC_CONTRACT = 2;

  /**
   * v0.0.4: 한 번에 해석하는 문서 글자의 최대 길이(문자). 사진·문서에서 복사한 글자가 수십만 자로
   * 커도 정규식 검색으로 화면이 멈추지 않도록 앞부분만 분석하고 참고 안내를 남긴다.
   */
  public static final int MAX_TEXT_CHARS = 100_000;

  private DocumentParser() {}

  /** 파싱 결과. 값이 없는 항목은 null. */
  public static final class Parsed {
    public int docKind = DOC_UNKNOWN;
    public String workplaceName;
    public Long hourlyWage;
    public boolean hourlyDerivedFromMonthly;
    public Long monthlyWage;
    public Long basePay;
    public Long weeklyAllowancePay;
    public Long overtimePay;
    public Long nightPay;
    public Long holidayPay;
    public Long mealAllowance;
    public Long incomeTax;
    public Long localTax;
    public Long pension;
    public Long health;
    public Long longTermCare;
    public Long employment;
    public Long totalDeduction;
    public Long netPay;
    public Integer startMin;
    public Integer endMin;
    public Integer breakMinutes;
    public int[] workDays; // 월=1 … 일=7 (PayStore.weekdayKo 기준), 없으면 null
    public Integer payDay;        // 급여 지급일(매월 며칠)
    public Integer payStartDay;   // 정산 시작일(매월 며칠)
    public Boolean fivePlus;
    public String taxMode;        // 추정: freelance / insurance / null
    public final List<String> notes = new ArrayList<>();

    public boolean hasAny() {
      return workplaceName != null || hourlyWage != null || monthlyWage != null || basePay != null
          || weeklyAllowancePay != null || overtimePay != null || nightPay != null || holidayPay != null
          || mealAllowance != null || incomeTax != null || localTax != null || pension != null
          || health != null || longTermCare != null || employment != null || totalDeduction != null
          || netPay != null || startMin != null || breakMinutes != null || workDays != null
          || payDay != null || payStartDay != null || fivePlus != null || taxMode != null;
    }

    public int filledCount() {
      int n = 0;
      if (workplaceName != null) n++;
      if (hourlyWage != null) n++;
      if (monthlyWage != null) n++;
      if (basePay != null) n++;
      if (weeklyAllowancePay != null) n++;
      if (overtimePay != null) n++;
      if (nightPay != null) n++;
      if (holidayPay != null) n++;
      if (mealAllowance != null) n++;
      if (incomeTax != null) n++;
      if (localTax != null) n++;
      if (pension != null) n++;
      if (health != null) n++;
      if (longTermCare != null) n++;
      if (employment != null) n++;
      if (totalDeduction != null) n++;
      if (netPay != null) n++;
      if (startMin != null) n++;
      if (breakMinutes != null) n++;
      if (workDays != null) n++;
      if (payDay != null) n++;
      if (payStartDay != null) n++;
      if (fivePlus != null) n++;
      if (taxMode != null) n++;
      return n;
    }

    public String timeLabel() {
      if (startMin == null || endMin == null) return "";
      return PayRules.clockLabel(startMin) + "~" + PayRules.clockLabel(endMin);
    }

    public String daysLabel() {
      if (workDays == null) return "";
      StringBuilder sb = new StringBuilder();
      for (int d : workDays) {
        if (sb.length() > 0) sb.append(',');
        sb.append(PayStore.weekdayKo(d));
      }
      return sb.toString();
    }
  }

  // ---------------------------------------------------------------- patterns

  private static final Pattern DOC_PAYSLIP_WORD = Pattern.compile("급여\\s*명세서|임금\\s*명세서|급여\\s*명세|임금\\s*명세");
  private static final Pattern DOC_CONTRACT_WORD = Pattern.compile("근로\\s*계약서|표준\\s*근로\\s*계약서|계약서");

  // 금액: 1,234,567 또는 1234567 뒤에 원(선택). 퍼센트가 바로 뒤에 오면 금액이 아니다.
  private static final String AMT = "([0-9][0-9,\\.]{0,14})(\\s*원)?(?!\\s*%)";

  // v0.0.4: 라벨 주변 공백은 같은 줄의 수평 공백만 허용한다(줄을 넘어 다음 항목 값을 먹던 오탐 방지).
  // "(근무지) ○○편의점"처럼 라벨이 괄호 안에 있는 형태도 읽는다.
  private static final Pattern P_WORKPLACE_LABEL = Pattern.compile(
      "(?:사업장\\s*명칭|사업장명|사업체\\s*명|상호\\s*명|상호|회사명|근무지\\s*명|근무지)[ \\t\\u00a0]*[)\\]\\uFF09]?[ \\t\\u00a0]*[:：]?[ \\t\\u00a0]*([^\\n]{1,50})");
  private static final Pattern P_WORKPLACE_HEADER = Pattern.compile(
      "^\\s*([^\\n]{2,30}?)\\s+(?:급여\\s*명세서|임금\\s*명세서)");
  private static final Pattern P_HOURLY = Pattern.compile(
      "(?:기본\\s*)?(?:시급|시간급|시간당\\s*시급)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_MONTHLY = Pattern.compile(
      "(?:월\\s*급여(?:\\s*(?:액|총액|합계))?|월급여|월급|소정\\s*월\\s*급여|월\\s*기본급)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_BASE = Pattern.compile(
      "(?:기본급|기본\\s*급여|소정근로\\s*대가|기본급여)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_WEEKLY_PAY = Pattern.compile(
      "주휴\\s*(?:수당)?\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_OVERTIME = Pattern.compile(
      "연장\\s*(?:근로)?\\s*(?:가산\\s*)?(?:수당|가산금|가산)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_NIGHT = Pattern.compile(
      "야간\\s*(?:근로)?\\s*(?:가산\\s*)?(?:수당|가산금|가산)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_HOLIDAY = Pattern.compile(
      "휴일\\s*(?:근로)?\\s*(?:가산\\s*)?(?:수당|가산금|가산)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_MEAL = Pattern.compile(
      "(?:식대|식비|중식대|급식대|식대\\s*보조|기타\\s*수당)\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_PENSION = Pattern.compile(
      "국민\\s*연금\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_HEALTH = Pattern.compile(
      "건강\\s*보험\\s*(?:료)?\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_CARE = Pattern.compile(
      "(?:노인\\s*)?장기\\s*요양\\s*(?:보험\\s*)?(?:료)?\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_EMPLOYMENT = Pattern.compile(
      "고용\\s*보험\\s*(?:료)?\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_INCOME_TAX = Pattern.compile(
      "(?<!지방)(?<!지방 )(?:근로\\s*)?소득세\\s*(?:법)?\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_LOCAL_TAX = Pattern.compile(
      "지방\\s*소득세\\s*(?:은|는|이|가)?\\s*(?:\\([^)]*\\))?\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_TOTAL_DEDUCTION = Pattern.compile(
      "(?:공제\\s*(?:계|합계|총액|액\\s*계)|총\\s*공제\\s*(?:액)?|공제액\\s*계)\\s*[:：]?\\s*" + AMT);
  private static final Pattern P_NET = Pattern.compile(
      "(?:실\\s*수령\\s*(?:액)?|차인\\s*지급\\s*액?|실\\s*지급\\s*(?:액)?|실수령\\s*금액)\\s*[:：]?\\s*" + AMT);

  private static final Pattern P_BREAK = Pattern.compile(
      "휴게\\s*(?:시간)?\\s*(?:은|는|이|가)?\\s*[:：]?\\s*(?:([0-9]{1,2})\\s*시간\\s*(?:([0-9]{1,3})\\s*분)?|([0-9]{1,3})\\s*분)");
  private static final Pattern P_BREAK_PAREN = Pattern.compile(
      "\\(\\s*휴게\\s*([0-9]{1,2})\\s*시간\\s*(?:([0-9]{1,3})\\s*분)?\\s*\\)|\\(\\s*휴게\\s*([0-9]{1,3})\\s*분\\s*\\)");
  private static final Pattern P_TIME_COLON = Pattern.compile(
      "(?<![0-9])([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])\\s*(?:~|-|–|—|∼|부터)\\s*(다음\\s*날\\s*|익일\\s*)?([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])");
  //
  // v0.0.6: "시업 09:00 종업 18:00" · "출근시간 09:00 / 퇴근시간 18:00" · "근무시작 09:00 근무종료 18:00"처럼
  // 시작·종료 라벨을 따로 쓰는 근로계약서 형식. 두 시각이 같은 줄(사이 20자 이내)에 있을 때만 읽는다.
  private static final Pattern P_TIME_PAIR = Pattern.compile(
      "(?:시업|출근|근무\\s*개시|근무\\s*시작|업무\\s*시작|근로\\s*개시|근로\\s*시작)\\s*(?:시각|시간)?\\s*[:：]?\\s*(오전|오후)?\\s*([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])[^\\n]{0,20}?"
          + "(?:종업|퇴근|근무\\s*종료|업무\\s*종료|근로\\s*종료)\\s*(?:시각|시간)?\\s*[:：]?\\s*(오전|오후)?\\s*([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])");
  private static final Pattern P_TIME_KO = Pattern.compile(
      "(오전|오후)?\\s*([0-9]{1,2})\\s*시\\s*(?:([0-9]{1,2})\\s*분)?\\s*(?:부터|~|-)\\s*(오전|오후)?\\s*([0-9]{1,2})\\s*시\\s*(?:([0-9]{1,2})\\s*분)?\\s*(?:까지)?");
  private static final Pattern P_WORKTIME_HINT = Pattern.compile("근무\\s*시간|근로\\s*시간|소정\\s*근로\\s*시간|업무\\s*시간|근무\\s*형태|근무\\s*요일|시업|종업|출근|퇴근");
  private static final Pattern P_PAYDAY = Pattern.compile(
      "(?:급여\\s*지급\\s*일|지급\\s*일|월급\\s*날|급여\\s*일|임금\\s*지급\\s*일)\\s*\\)?\\s*[:：]?\\s*(?:매\\s*월|매달|매월|익\\s*월|다음\\s*달)?\\s*(?:[0-9]{4}\\s*년\\s*)?(?:[0-9]{1,2}\\s*월\\s*)?([0-9]{1,2})\\s*일");
  private static final Pattern P_PAYDAY2 = Pattern.compile(
      "매\\s*월\\s*([0-9]{1,2})\\s*일\\s*(?:에\\s*)?(?:지급|급여)");
  private static final Pattern P_STARTDAY = Pattern.compile(
      "(?:정산\\s*시작\\s*일|급여\\s*정산\\s*시작\\s*일|정산\\s*기간\\s*시작)\\s*[:：]?\\s*(?:매월\\s*)?([0-9]{1,2})\\s*일");
  private static final Pattern P_STARTDAY2 = Pattern.compile(
      "(?:정산\\s*기간|급여\\s*계산\\s*기간|정산\\s*주기)[^\\n]{0,24}?(?:매월\\s*)?([0-9]{1,2})\\s*일\\s*(?:~|-|–|부터)");
  // OCR이 숫자 사이의 O/o·I/l/|를 잘못 읽은 토큰(예: 1O,320 / lO7OO). 실제 숫자가 섞인 토큰만 고친다.
  private static final Pattern OCR_NUM_TOKEN = Pattern.compile(
      "(?<![A-Za-z0-9])[0-9OoIl|][0-9OoIl|,. ]*[0-9OoIl|](?![A-Za-z0-9])");
  private static final Pattern P_FIVEPLUS = Pattern.compile("상시\\s*5\\s*인\\s*이상|5\\s*인\\s*이상\\s*사업장|상시\\s*근로자\\s*(?:수)?\\s*[:：]?\\s*([5-9]|[1-9][0-9]+)\\s*명");
  private static final Pattern P_UNDER_FIVE = Pattern.compile("5\\s*인\\s*미만|상시\\s*근로자\\s*(?:수)?\\s*[:：]?\\s*([1-4])\\s*명");
  private static final Pattern P_DAYS_LABEL = Pattern.compile(
      "(?:근무\\s*요일|근무\\s*일|근무\\s*시간|근무\\s*형태)\\s*\\)?\\s*[:：]?\\s*([^\\n]{1,40})");
  // 라벨 없이 쓰인 요일 범위·목록(v0.0.3): "월~금 09:00~18:00", "(월-금)", "화,목 17:30~23:00"
  // 앞 글자가 숫자·글자면 제외해 "1월~3월" 같은 날짜 범위를 요일로 읽지 않는다.
  private static final Pattern P_DAYS_RANGE_ANY = Pattern.compile(
      "(?<![0-9A-Za-z가-힣])([월화수목금토일])\\s*(?:~|∼|-|–|—|부터)\\s*([월화수목금토일])(?:요일|요)?(?![0-9A-Za-z가-힣])");
  private static final Pattern P_DAYS_LIST_ANY = Pattern.compile(
      "(?<![0-9A-Za-z가-힣])([월화수목금토일])(?:요일|요)?\\s*[,·/、]\\s*([월화수목금토일])(?:요일|요)?(?:\\s*[,·/、]\\s*[월화수목금토일](?:요일|요)?)*(?![0-9A-Za-z가-힣])");
  // "휴게시간은 12:00~13:00" · "점심시간 12:00~13:00" 같은 휴게 시간대(v0.0.3)
  private static final Pattern P_BREAK_RANGE = Pattern.compile(
      "(?:휴게\\s*(?:시간)?|점심\\s*시간|식사\\s*시간)\\s*(?:은|는|이|가)?\\s*[:：]?\\s*(?:[^\\n0-9]{0,8})?([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])\\s*(?:~|-|–|—|∼|부터)\\s*(?:다음\\s*날\\s*|익일\\s*)?([0-2]?[0-9])\\s*[:：]\\s*([0-5][0-9])");
  private static final Pattern P_RATE_3_3 = Pattern.compile("3\\.3\\s*%|3\\.3\\s*프로|소득세\\s*3\\s*%");

  private static final Pattern P_CLEAN_TAIL = Pattern.compile("(\\s{2,}|\\(|\\[|／|/|\\||｜|,|·)");

  // ---------------------------------------------------------------- parse

  /** 탭·NBSP·OCR 숫자 오인(O→0, l/I→1, `10, 320` 콤마 주변 공백)을 정리한다. */
  static String normalizeInput(String rawText) {
    String text = rawText.replace('\u00a0', ' ').replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ');
    // v0.1.5: 붙여넣은 문서 중간에 섞인 UTF-8 BOM(U+FEFF)과 보이지 않는 제로폭 문자는 지운다.
    // 예전에는 라벨과 금액 사이("시급: \uFEFF10,320원")의 BOM이 정규식의 \\s*에 걸리지 않아 금액을
    // 읽지 못했다(문서 맨 앞의 BOM만 지나가는 경우와 달리 값이 통째로 빠짐).
    text = stripInvisible(text);
    Matcher m = OCR_NUM_TOKEN.matcher(text);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String tok = m.group();
      String fixed = tok;
      if (tok.matches(".*[0-9].*")) {
        fixed = tok.replace('O', '0').replace('o', '0')
            .replace('I', '1').replace('l', '1').replace('|', '1');
        fixed = fixed.replaceAll("\\s*,\\s*", ",").replaceAll("\\s*\\.\\s*", ".");
        // "10 320" · "1 000 000"처럼 공백으로 나뉜 천 단위는 이어 붙인다.
        if (fixed.matches("[0-9]{1,3}( [0-9]{3})+")) fixed = fixed.replace(" ", "");
      }
      m.appendReplacement(sb, Matcher.quoteReplacement(fixed));
    }
    m.appendTail(sb);
    return sb.toString().replaceAll("[ \\u3000]+", " ");
  }

  /**
   * v0.1.5: 문서 글자에서 보이지 않는 서식 문자(중간 BOM U+FEFF, 제로폭 공백·조이너 U+200B~200D, 단어 결합자 U+2060)를 지운다.
   * 기기 글자 추출·OCR·PDF 복사에서 라벨과 값 사이에 끼어들어 정규식 매칭을 끊던 글자들이다.
   * 바뀌는 글자가 없으면 원본을 그대로 돌려준다.
   */
  static String stripInvisible(String s) {
    if (s == null || s.isEmpty()) return s == null ? "" : s;
    StringBuilder sb = null;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      boolean invisible = c == '\uFEFF' || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\u2060';
      if (!invisible) {
        if (sb != null) sb.append(c);
        continue;
      }
      if (sb == null) {
        sb = new StringBuilder(s.length());
        sb.append(s, 0, i);
      }
    }
    return sb == null ? s : sb.toString();
  }

  public static Parsed parse(String rawText) {
    Parsed p = new Parsed();
    if (rawText == null) return p;
    String input = truncate(rawText);
    if (input.length() < rawText.length()) {
      p.notes.add("글자가 너무 길어(원래 " + PayRules.won(rawText.length()) + "자) 앞 "
          + PayRules.won(MAX_TEXT_CHARS) + "자까지 분석했습니다.");
    }
    String compact = normalizeInput(input);
    if (DOC_PAYSLIP_WORD.matcher(compact).find()) p.docKind = DOC_PAYSLIP;
    else if (DOC_CONTRACT_WORD.matcher(compact).find()) p.docKind = DOC_CONTRACT;

    // 1) 사업장명
    p.workplaceName = parseWorkplace(compact);

    // 2) 금액 (라벨 + 금액)
    p.hourlyWage = amount(P_HOURLY, compact, 100, 1000000, true);
    p.monthlyWage = amount(P_MONTHLY, compact, 10000, 100000000);
    p.basePay = amount(P_BASE, compact, 1000, 100000000);
    p.weeklyAllowancePay = amount(P_WEEKLY_PAY, compact, 0, 100000000);
    p.overtimePay = amount(P_OVERTIME, compact, 0, 100000000);
    p.nightPay = amount(P_NIGHT, compact, 0, 100000000);
    p.holidayPay = amount(P_HOLIDAY, compact, 0, 100000000);
    p.mealAllowance = amount(P_MEAL, compact, 0, 100000000);

    p.pension = amount(P_PENSION, compact, 100, 100000000);
    p.health = amount(P_HEALTH, compact, 100, 100000000);
    p.longTermCare = amount(P_CARE, compact, 10, 100000000);
    p.employment = amount(P_EMPLOYMENT, compact, 100, 100000000);
    p.incomeTax = amount(P_INCOME_TAX, compact, 10, 100000000);
    p.localTax = amount(P_LOCAL_TAX, compact, 10, 100000000);
    p.totalDeduction = amount(P_TOTAL_DEDUCTION, compact, 10, 100000000);
    p.netPay = amount(P_NET, compact, 100, 100000000);

    // 시급이 없고 월급만 있으면 월 209시간 기준으로 역산한다(사실을 메모에 남김).
    if (p.hourlyWage == null && p.monthlyWage != null && p.monthlyWage > 0) {
      long derived = Math.round(p.monthlyWage / (double) PayRules.MONTHLY_HOURS_209 / 10.0) * 10L;
      if (derived > 0) {
        p.hourlyWage = derived;
        p.hourlyDerivedFromMonthly = true;
        p.notes.add("시급이 없어 월급 ÷ 209시간으로 역산했습니다(" + PayRules.won(derived) + "원). 계약서의 시급을 확인해 주세요.");
      }
    }

    // 3) 공제 방식 추정
    boolean hasInsurance = p.pension != null || p.health != null || p.longTermCare != null || p.employment != null;
    boolean mentions33 = P_RATE_3_3.matcher(compact).find();
    if (hasInsurance) p.taxMode = PayRules.TAX_INSURANCE;
    else if (mentions33) p.taxMode = PayRules.TAX_FREELANCE;

    // 4) 근무 시간 (휴게 시간대는 먼저 지워 "휴게시간 12:00~13:00"을 근무 시간으로 읽지 않는다)
    int[] time = parseTime(maskBreakRanges(compact));
    if (time != null) {
      p.startMin = time[0];
      p.endMin = time[1];
    }

    // 5) 휴게 시간
    p.breakMinutes = parseBreak(compact);

    // 6) 근무 요일
    p.workDays = parseWorkDays(compact);

    // 7) 지급일·정산 시작일
    p.payDay = intOf(P_PAYDAY, compact, 1, 31);
    if (p.payDay == null) p.payDay = intOf(P_PAYDAY2, compact, 1, 31);
    p.payStartDay = intOf(P_STARTDAY, compact, 1, 28);
    if (p.payStartDay == null) p.payStartDay = intOf(P_STARTDAY2, compact, 1, 28);

    // 8) 5인 이상
    if (P_UNDER_FIVE.matcher(compact).find()) p.fivePlus = false;
    else if (P_FIVEPLUS.matcher(compact).find()) p.fivePlus = true;

    if (p.docKind == DOC_UNKNOWN) {
      if (p.workplaceName != null || p.hourlyWage != null || p.netPay != null) p.docKind = DOC_PAYSLIP;
    }
    if (p.workplaceName == null) {
      String guess = guessNameBeforeKeyword(compact);
      if (guess != null) p.workplaceName = guess;
    }
    return p;
  }

  /**
   * v0.0.5: 분석할 앞부분만 남긴다. 자를 경계가 이모지(서로게이트 쌍)의 앞쪽 절반이면 그 이모지를
   * 통째로 버려 반쪽 이모지(깨진 글자)가 결과·정규식에 남지 않게 한다.
   */
  static String truncate(String rawText) {
    if (rawText == null) return "";
    if (rawText.length() <= MAX_TEXT_CHARS) return rawText;
    int cut = MAX_TEXT_CHARS;
    if (cut > 0 && Character.isHighSurrogate(rawText.charAt(cut - 1))) cut--;
    return rawText.substring(0, cut);
  }

  private static String guessNameBeforeKeyword(String text) {
    for (String line : text.split("\n")) {
      String t = line.trim();
      if (t.length() < 3) continue;
      int idx = t.indexOf("급여명세서");
      if (idx < 0) idx = t.indexOf("임금명세서");
      if (idx > 1) {
        String g = t.substring(0, idx).trim();
        if (g.length() >= 2 && g.length() <= 24 && !g.matches(".*[0-9]{4}.*") && !g.contains("근로자")) return g;
      }
    }
    return null;
  }

  /** 라벨 뒤에 붙은 다른 항목 이름(값이 아님)인지 — "근무지 주소: ..." 같은 줄을 근무지 이름으로 오인하지 않는다. */
  private static final Pattern WORKPLACE_FIELD_WORDS = Pattern.compile(
      "^(주소|소재지|위치|근무(?:요일|시간|형태|일|지|처)|연락처|전화(?:번호)?|성명|이름|대표(?:자)?|사업자(?:등록)?번호|직책|부서|담당|업무(?:내용|장소)?|급여(?:일|지급일)?|지급일|입사일|퇴사일|계약(?:기간|일|직종)?|기간|명칭|명|변경|삭제|추가)$");

  private static String parseWorkplace(String text) {
    Matcher m = P_WORKPLACE_LABEL.matcher(text);
    while (m.find()) {
      String v = m.group(1);
      if (v == null) continue;
      v = v.trim();
      // 뒤따르는 다른 항목 라벨/구분자에서 자른다.
      String[] cutters = {"사업주", "대표자", "성명", "주소", "전화", "소재지", "근로자", "연락처", ":", "|", "｜"};
      for (String c : cutters) {
        int i = v.indexOf(c);
        if (i > 0) v = v.substring(0, i).trim();
      }
      Matcher tail = P_CLEAN_TAIL.matcher(v);
      if (tail.find() && tail.start() > 0) v = v.substring(0, tail.start()).trim();
      v = v.replaceAll("^[·•\\-)\\]\\s]+", "").trim();
      v = stripWrapping(v);
      if (v.length() >= 2 && v.length() <= 30 && !v.matches("^[0-9,\\.원\\s]+$")) {
        // "사업장명" 라벨 뒤에 실제 이름이 비어 있어 다음 라벨을 먹은 경우 방지
        if (v.equals("명칭") || v.equals("명") || v.equals("근무지")) continue;
        if (WORKPLACE_FIELD_WORDS.matcher(v).matches()) continue;
        return v;
      }
    }
    Matcher h = P_WORKPLACE_HEADER.matcher(text);
    if (h.find()) {
      String g = h.group(1).trim();
      if (g.length() >= 2 && !g.contains(":") && !g.matches(".*\\d{4}.*")) return g;
    }
    return null;
  }

  /** v0.0.5: 사업장명을 따옴표·괄호로 감싸 붙여넣은 문서("사업장명: '○○카페'", 「○○카페」)에서 양쪽을 덜어낸다. */
  static String stripWrapping(String s) {
    if (s == null) return "";
    String v = s.trim();
    while (v.length() >= 2) {
      char a = v.charAt(0);
      char b = v.charAt(v.length() - 1);
      boolean pair = (a == '"' && b == '"') || (a == '\'' && b == '\'')
          || (a == '“' && b == '”') || (a == '‘' && b == '’')
          || (a == '「' && b == '」') || (a == '『' && b == '』')
          || (a == '(' && b == ')') || (a == '[' && b == ']');
      if (!pair) break;
      v = v.substring(1, v.length() - 1).trim();
    }
    return v;
  }

  private static Long amount(Pattern p, String text, long min, long max) {
    return amount(p, text, min, max, false);
  }

  private static Long amount(Pattern p, String text, long min, long max, boolean skipMinimumWageClause) {
    Matcher m = p.matcher(text);
    while (m.find()) {
      if (skipMinimumWageClause) {
        int from = Math.max(0, m.start() - 5);
        if (text.substring(from, m.start()).contains("최저")) continue; // "2027년 최저시급 10,700원" 안내 문구
      }
      String num = m.group(1);
      if (num == null) continue;
      // "10,320원" 같은 정상 금액. 소수점이 섞인 비율(4.75 등)은 금액 범위에서 걸러진다.
      Long v = toLong(num);
      if (v == null) continue;
      // 원 표시가 없어도 최소값을 넘으면 금액으로 본다(예: "시급 10320").
      if (v >= min && v <= max) return v;
    }
    return null;
  }

  private static Integer intOf(Pattern p, String text, int min, int max) {
    Matcher m = p.matcher(text);
    if (m.find()) {
      try {
        int v = Integer.parseInt(m.group(1).replaceAll("[^0-9]", ""));
        if (v >= min && v <= max) return v;
      } catch (RuntimeException ignored) {
      }
    }
    return null;
  }

  /** v0.1.7: ASCII 0-9만으로 된 문자열인지(전각·아랍어-인도 숫자는 Long/Integer.parseLong이 읽으므로 먼저 거른다). */
  private static boolean isAsciiDigits(String s) {
    if (s == null || s.isEmpty()) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  private static Long toLong(String s) {
    if (s == null) return null;
    String t = s.replace(",", "").trim();
    if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
    if (t.isEmpty()) return null;
    try {
      // "10.32"처럼 소수점이 있는 숫자는 금액(원)이 아니다. v0.1.7: ASCII 0-9만 받는다.
      if (t.indexOf('.') >= 0 || !isAsciiDigits(t)) return null;
      return Long.parseLong(t);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static int[] parseTime(String text) {
    // "근무시간" 같은 힌트 근처의 시간을 먼저 찾는다.
    int[] hintMatch = null;
    Matcher hint = P_WORKTIME_HINT.matcher(text);
    while (hint.find()) {
      int from = hint.start();
      int to = Math.min(text.length(), hint.end() + 80);
      int[] t = firstTimeIn(text.substring(from, to));
      if (t != null) {
        hintMatch = t;
        break;
      }
    }
    if (hintMatch != null) return hintMatch;
    return firstTimeIn(text);
  }

  private static int[] firstTimeIn(String chunk) {
    // v0.0.6: "시업 09:00 종업 18:00" · "출근 09:00 / 퇴근 18:00" 형식
    Matcher pair = P_TIME_PAIR.matcher(chunk);
    if (pair.find()) {
      int sh = Integer.parseInt(pair.group(2)), sm = Integer.parseInt(pair.group(3));
      int eh = Integer.parseInt(pair.group(5)), em = Integer.parseInt(pair.group(6));
      // v0.2.9: 24시는 정각(24:00)만 인정한다 — 24:30이 00:30으로 둔갑하지 않게 한다.
      if (sh <= 24 && eh <= 24 && sm <= 59 && em <= 59 && (sh < 24 || sm == 0) && (eh < 24 || em == 0)) {
        int start = to24(sh, pair.group(1)) * 60 + sm;
        int end = to24(eh, pair.group(4)) * 60 + em;
        if (end <= start) end += 1440;
        if (end > start && end - start <= 24 * 60) return new int[] {start, end};
      }
    }
    Matcher m = P_TIME_COLON.matcher(chunk);
    if (m.find()) {
      int sh = Integer.parseInt(m.group(1)), sm = Integer.parseInt(m.group(2));
      int eh = Integer.parseInt(m.group(4)), em = Integer.parseInt(m.group(5));
      boolean nextDay = m.group(3) != null && !m.group(3).isEmpty();
      if (sh <= 24 && eh <= 24 && sm <= 59 && em <= 59 && (sh < 24 || sm == 0) && (eh < 24 || em == 0)) {
        int start = (sh % 24) * 60 + sm;
        int end = (eh % 24) * 60 + em;
        if (nextDay || end <= start) end += 1440;
        if (end > start && end - start <= 24 * 60) return new int[] {start, end};
      }
    }
    Matcher k = P_TIME_KO.matcher(chunk);
    if (k.find()) {
      String ap1 = k.group(1), ap2 = k.group(4);
      int sh = Integer.parseInt(k.group(2));
      int sm = k.group(3) == null ? 0 : Integer.parseInt(k.group(3));
      int eh = Integer.parseInt(k.group(5));
      int em = k.group(6) == null ? 0 : Integer.parseInt(k.group(6));
      // v0.2.9: 분은 0~59만, 24시는 정각만 인정한다("9시 90분"을 10:30으로 읽지 않게).
      if (sh <= 24 && eh <= 24 && sm <= 59 && em <= 59 && (sh < 24 || sm == 0) && (eh < 24 || em == 0)) {
        int start = to24(sh, ap1) * 60 + sm;
        int end = to24(eh, ap2) * 60 + em;
        if (end <= start) end += 1440;
        if (end > start && end - start <= 24 * 60) return new int[] {start, end};
      }
    }
    return null;
  }

  private static int to24(int hour, String ampm) {
    int h = hour % 24;
    if (ampm == null) {
      if (h >= 1 && h <= 6) return h; // "2시~6시" 같은 표기는 그대로(새벽)
      return h;
    }
    if (ampm.equals("오후") && h < 12) h += 12;
    if (ampm.equals("오전") && h == 12) h = 0;
    return h;
  }

  private static Integer parseBreak(String text) {
    Matcher m = P_BREAK.matcher(text);
    while (m.find()) {
      if (m.group(1) != null) {
        int h = Integer.parseInt(m.group(1));
        int mi = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        int total = h * 60 + mi;
        if (total > 0 && total <= 600) return total;
      } else if (m.group(3) != null) {
        int mi = Integer.parseInt(m.group(3));
        if (mi > 0 && mi <= 600) return mi;
      }
    }
    Matcher p = P_BREAK_PAREN.matcher(text);
    while (p.find()) {
      if (p.group(1) != null) {
        int h = Integer.parseInt(p.group(1));
        int mi = p.group(2) == null ? 0 : Integer.parseInt(p.group(2));
        int total = h * 60 + mi;
        if (total > 0 && total <= 600) return total;
      } else if (p.group(3) != null) {
        int mi = Integer.parseInt(p.group(3));
        if (mi > 0 && mi <= 600) return mi;
      }
    }
    // v0.0.3: "휴게시간은 12:00~13:00" 같은 휴게 시간대는 그 길이를 휴게시간으로 읽는다.
    Matcher r = P_BREAK_RANGE.matcher(text);
    while (r.find()) {
      int a = Integer.parseInt(r.group(1)) * 60 + Integer.parseInt(r.group(2));
      int b = Integer.parseInt(r.group(3)) * 60 + Integer.parseInt(r.group(4));
      if (b <= a) b += 1440;
      int total = b - a;
      if (total > 0 && total <= 600) return total;
    }
    return null;
  }

  /** 휴게 시간대(예: 휴게시간 12:00~13:00)를 같은 길이의 공백으로 지운 글자. */
  static String maskBreakRanges(String text) {
    if (text == null || text.isEmpty()) return text == null ? "" : text;
    Matcher r = P_BREAK_RANGE.matcher(text);
    StringBuilder sb = new StringBuilder(text.length());
    int last = 0;
    while (r.find()) {
      sb.append(text, last, r.start());
      for (int i = r.start(); i < r.end(); i++) sb.append(' ');
      last = r.end();
    }
    sb.append(text, last, text.length());
    return sb.toString();
  }

  private static final String DAY_ORDER = "월화수목금토일";

  private static int[] parseWorkDays(String text) {
    Matcher m = P_DAYS_LABEL.matcher(text);
    while (m.find()) {
      String rest = m.group(1);
      if (rest == null) continue;
      int[] days = parseDayToken(rest);
      if (days != null) return days;
    }
    // 라벨 없이 "월~금" 같은 표현이 문서 어딘가에 있으면 요일 답으로 본다: "월요일~금요일", "월,화,수,목,금"
    Matcher m2 = Pattern.compile("([월화수목금토일])요일\\s*(?:~|-|–|∼|부터)\\s*([월화수목금토일])요일").matcher(text);
    if (m2.find()) return expandRange(m2.group(1).charAt(0), m2.group(2).charAt(0));
    Matcher m3 = Pattern.compile("(?:^|[\\s:：])([월화수목금토일])요?\\s*(?:,|·|/|、)\\s*([월화수목금토일])요?\\s*(?:,|·|/|、)\\s*([월화수목금토일])요?\\s*(?:,|·|/|、)\\s*([월화수목금토일])요?\\s*(?:,|·|/|、)\\s*([월화수목금토일])요?(?:[\\s~]|$|,)").matcher(text);
    if (m3.find()) {
      return new int[] {dnum(m3.group(1).charAt(0)), dnum(m3.group(2).charAt(0)), dnum(m3.group(3).charAt(0)),
          dnum(m3.group(4).charAt(0)), dnum(m3.group(5).charAt(0))};
    }
    // v0.0.3: 라벨 없는 범위·목록 — "월~금 09:00~18:00", "(월-금)", "화,목 17:30~23:00"
    Matcher r = P_DAYS_RANGE_ANY.matcher(text);
    if (r.find()) return expandRange(r.group(1).charAt(0), r.group(2).charAt(0));
    Matcher l = P_DAYS_LIST_ANY.matcher(text);
    if (l.find()) {
      int[] days = parseDayToken(l.group());
      if (days != null) return days;
    }
    return null;
  }

  private static int dnum(char c) {
    int i = DAY_ORDER.indexOf(c);
    return i < 0 ? 0 : i + 1;
  }

  private static int[] expandRange(char a, char b) {
    int ia = DAY_ORDER.indexOf(a), ib = DAY_ORDER.indexOf(b);
    if (ia < 0 || ib < 0) return null;
    List<Integer> out = new ArrayList<>();
    int i = ia;
    for (int guard = 0; guard < 7; guard++) {
      out.add(i + 1);
      if (i == ib) break;
      i = (i + 1) % 7;
    }
    int[] arr = new int[out.size()];
    for (int k = 0; k < arr.length; k++) arr[k] = out.get(k);
    return arr;
  }

  private static int[] parseDayToken(String raw) {
    String s = raw.replaceAll("\\s+", "");
    if (s.isEmpty()) return null;
    // 첫 항목에서 괄호나 숫자 부분(시간 등)은 버린다.
    int cut = s.length();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '(' || c == ')' || c == '[' || c == ']' || c == '（' || c == '）' || c == ':' || c == '：' || (c >= '0' && c <= '9')) {
        cut = i;
        break;
      }
    }
    s = s.substring(0, cut);
    // 꼬리표 제거: "근무" 같은 말
    s = s.replace("요일", "").replace("근무", "");

    Matcher range = Pattern.compile("^([월화수목금토일])(?:[,·/]?([월화수목금토일]))?(?:~|-|–|부터)+([월화수목금토일])$").matcher(s);
    if (range.matches()) {
      return expandRange(range.group(1).charAt(0), range.group(3).charAt(0));
    }
    // "월,화,수,목,금" / "월/화/수/목/금" / "월·화·수"
    String stripped = s.replaceAll("[,·/、\\.]", "");
    if (stripped.isEmpty()) return null;
    Set<Integer> set = new LinkedHashSet<>();
    for (int i = 0; i < stripped.length(); i++) {
      int d = dnum(stripped.charAt(i));
      if (d == 0) return null; // 요일 문자가 아닌 글자가 섞이면 이 토큰은 요일이 아니다
      set.add(d);
    }
    if (set.isEmpty()) return null;
    int[] arr = new int[set.size()];
    int k = 0;
    for (int d : set) arr[k++] = d;
    return arr;
  }

  // ---------------------------------------------------------------- apply

  /**
   * 파싱한 값을 근무지 설정에 반영한다. 문서에 없던(null) 항목은 건드리지 않는다.
   * 반영한 항목 이름 목록을 돌려준다.
   */
  public static List<String> applyToWorkplace(Parsed p, Workplace w) {
    List<String> changed = new ArrayList<>();
    if (p == null || w == null) return changed;
    if (p.workplaceName != null) {
      w.name = p.workplaceName;
      changed.add("근무지 이름");
    }
    if (p.hourlyWage != null) {
      w.hourlyWage = p.hourlyWage;
      changed.add(p.hourlyDerivedFromMonthly ? "시급(역산)" : "시급");
    }
    if (p.fivePlus != null) {
      w.fivePlus = p.fivePlus;
      changed.add("5인 이상 사업장");
    }
    if (p.taxMode != null) {
      w.taxMode = PayRules.normalizeTaxMode(p.taxMode);
      changed.add("세금·공제 방식");
    }
    if (p.payStartDay != null) {
      w.payStartDay = PayCycle.normalizeStartDay(p.payStartDay);
      changed.add("정산 시작일");
    }
    if (p.payDay != null) {
      w.payDay = PayCycle.normalizePayDay(p.payDay);
      changed.add("급여 지급일");
    }
    if (p.breakMinutes != null) {
      w.breakMinutes = p.breakMinutes;
      changed.add("휴게시간");
    }
    if (p.mealAllowance != null) {
      w.mealAllowance = p.mealAllowance;
      changed.add("식대·수당");
    }
    return changed;
  }

  /** 사람이 읽는 요약(미리보기 다이얼로그용). */
  public static String summary(Parsed p) {
    StringBuilder sb = new StringBuilder();
    sb.append("문서 종류: ").append(p.docKind == DOC_PAYSLIP ? "급여명세서" : p.docKind == DOC_CONTRACT ? "근로계약서" : "알 수 없음").append('\n');
    if (p.workplaceName != null) sb.append("사업장명: ").append(p.workplaceName).append('\n');
    if (p.hourlyWage != null) sb.append("시급: ").append(PayRules.won(p.hourlyWage)).append("원").append(p.hourlyDerivedFromMonthly ? " (월급에서 역산)" : "").append('\n');
    if (p.monthlyWage != null) sb.append("월급: ").append(PayRules.won(p.monthlyWage)).append("원\n");
    if (p.basePay != null) sb.append("기본급: ").append(PayRules.won(p.basePay)).append("원\n");
    if (p.weeklyAllowancePay != null) sb.append("주휴수당: ").append(PayRules.won(p.weeklyAllowancePay)).append("원\n");
    if (p.overtimePay != null) sb.append("연장수당: ").append(PayRules.won(p.overtimePay)).append("원\n");
    if (p.nightPay != null) sb.append("야간수당: ").append(PayRules.won(p.nightPay)).append("원\n");
    if (p.holidayPay != null) sb.append("휴일수당: ").append(PayRules.won(p.holidayPay)).append("원\n");
    if (p.mealAllowance != null) sb.append("식대·수당: ").append(PayRules.won(p.mealAllowance)).append("원\n");
    if (p.pension != null) sb.append("국민연금: ").append(PayRules.won(p.pension)).append("원\n");
    if (p.health != null) sb.append("건강보험: ").append(PayRules.won(p.health)).append("원\n");
    if (p.longTermCare != null) sb.append("장기요양: ").append(PayRules.won(p.longTermCare)).append("원\n");
    if (p.employment != null) sb.append("고용보험: ").append(PayRules.won(p.employment)).append("원\n");
    if (p.incomeTax != null) sb.append("소득세: ").append(PayRules.won(p.incomeTax)).append("원\n");
    if (p.localTax != null) sb.append("지방소득세: ").append(PayRules.won(p.localTax)).append("원\n");
    if (p.totalDeduction != null) sb.append("공제 합계: ").append(PayRules.won(p.totalDeduction)).append("원\n");
    if (p.netPay != null) sb.append("실수령액: ").append(PayRules.won(p.netPay)).append("원\n");
    if (p.startMin != null && p.endMin != null) sb.append("근무 시간: ").append(p.timeLabel()).append('\n');
    if (p.workDays != null) sb.append("근무 요일: ").append(p.daysLabel()).append('\n');
    if (p.breakMinutes != null) sb.append("휴게시간: ").append(p.breakMinutes).append("분\n");
    if (p.payDay != null) sb.append("급여 지급일: 매월 ").append(p.payDay).append("일\n");
    if (p.payStartDay != null) sb.append("정산 시작일: 매월 ").append(p.payStartDay).append("일\n");
    if (p.fivePlus != null) sb.append("5인 이상 사업장: ").append(p.fivePlus ? "예" : "아니오").append('\n');
    if (p.taxMode != null) sb.append("세금·공제 추정: ").append(PayRules.taxModeLabel(p.taxMode)).append('\n');
    for (String n : p.notes) sb.append("참고: ").append(n).append('\n');
    return sb.toString().trim();
  }

  /** 붙여넣은 글자에서 "핵심 값"만 뽑아 한 줄로(근무지 이름·시급·시간·공제). */
  public static String shortLine(Parsed p) {
    StringBuilder sb = new StringBuilder();
    if (p.workplaceName != null) sb.append(p.workplaceName);
    if (p.hourlyWage != null) sb.append(sb.length() > 0 ? " · " : "").append("시급 ").append(PayRules.won(p.hourlyWage)).append("원");
    if (p.startMin != null) sb.append(sb.length() > 0 ? " · " : "").append(p.timeLabel());
    if (p.breakMinutes != null) sb.append(sb.length() > 0 ? " · " : "").append("휴게 ").append(p.breakMinutes).append("분");
    if (p.taxMode != null) sb.append(sb.length() > 0 ? " · " : "").append(PayRules.taxModeLabel(p.taxMode));
    return sb.toString();
  }

  /** 디버그/테스트용 문자열 정규화. */
  public static String normalize(String s) {
    return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
  }
}
