// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PayCal v0.0.3 데스크톱 JVM 단위 테스트(프레임워크 없음, 실패 시 종료 코드 1).
 * 2026·2027 최저임금/4대보험 상수, 공휴일 표, 주휴수당·가산·공제 계산, 정산 주기,
 * 달력 격자, JSON/CSV, 문서 파서, 아이콘·유리·업데이트 규칙과 리소스 일관성을 검사한다.
 */
public final class PayCalTest {
  private static int checks = 0;
  private static int fails = 0;

  private static void ok(String name, boolean cond) {
    checks++;
    if (cond) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name);
    }
  }

  private static void eq(String name, Object expected, Object actual) {
    boolean same = expected == null ? actual == null : expected.equals(actual);
    checks++;
    if (same) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name + " — expected <" + expected + "> got <" + actual + ">");
    }
  }

  private static String read(String path) {
    try {
      return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    } catch (IOException e) {
      return "";
    }
  }

  public static void main(String[] args) {
    System.out.println("== Palette & neutral background / GlassOpacity");
    paletteAndGlass();
    System.out.println("== PayRules (2026·2027 최저임금, 요율)");
    payRules();
    System.out.println("== Holiday (2026·2027 공휴일)");
    holidays();
    System.out.println("== PayCycle");
    payCycle();
    System.out.println("== PayCalculator — 주휴수당");
    weeklyAllowance();
    System.out.println("== PayCalculator — 연장·야간·휴일 가산");
    premiums();
    System.out.println("== PayCalculator — 공제·식대·결근·경고");
    deductionsAndWarnings();
    System.out.println("== CalendarGrid");
    calendarGrid();
    System.out.println("== Json / PayStore / CSV");
    codecAndStore();
    System.out.println("== DocumentParser");
    documentParser();
    System.out.println("== v0.0.2 — OCR·벤치마크·버그 회귀");
    v002FeaturesAndBugs();
    System.out.println("== v0.0.3 — 목표 진행률·휴게 도우미·문서 파서·대비·버그 회귀");
    v003FeaturesAndBugs();
    System.out.println("== v0.0.4 — 백업 사전 검증·통계 요약·심층 감사 회귀");
    v004FeaturesAndAudit();
    System.out.println("== v0.0.5 — 주별 주휴 누수 점검·날짜 복사·심층 감사 회귀");
    v005FeaturesAndAudit();
    System.out.println("== v0.0.6 — 템플릿 1탭·백업 요약·업데이트 HTML 스캐너·윤년·대량 백업 회귀");
    v006FeaturesAndAudit();
    System.out.println("== v0.0.7 — 최근 6개월 비교·연간 누적·HTML 스캐너 KMP/O(n)·중복 id 선형·최저임금 경계 회귀");
    v007FeaturesAndAudit();

    System.out.println("== v0.0.8 — 근무 기록 검색·파일 이름·최상위 JSON·업데이트 정리·연간 경계 회귀");
    v008FeaturesAndAudit();
    System.out.println("== v0.0.9 — 검색 세전 추정 배지·exportedAt·최종 마감 감사 회귀");
    v009FeaturesAndAudit();
    System.out.println("== v0.1.0 — 앱 정보 카드·내보내기 안내·최종 감사 회귀");
    v010FeaturesAndAudit();
    System.out.println("== v0.1.1 — 온디바이스 한글 OCR·본인 Gemini API 키 모드 회귀");
    v011OcrAndGeminiKey();
    System.out.println("== v0.1.2 — 날짜 달력·시간 스피너 피커·전 화면 [수정] 버튼 회귀");
    v012DatePickersAndEditButtons();
    System.out.println("== v0.1.3 — 달력 한 화면 개편·4탭·EXIF 회전 보정·OCR 견고성 회귀");
    v013CalendarRedesignAndAudit();
    System.out.println("== v0.1.4 — HTML5 빈 주석·CDATA·SafePrefs 타입 안전·달력 칸 예산·근무 복제·스캔 사진 캐시 회귀");
    v014HtmlPrefsCalendarDuplicateAudit();
    System.out.println("== v0.1.5 — 심링크·0바이트 스트림·문서 중간 BOM·4탭 회전/다이얼로그 폭·날짜 상세 접근성 회귀");
    v015SymlinkStreamBomTabAudit();
    System.out.println("== v0.1.6 — 고아 .part 6시간 경계·Lang.format 단일 패스·U+2028/U+2029·중첩 64·요약 배지·OCR 문구 회귀");
    v016OrphanPartLangBadgesAudit();
    System.out.println("== v0.1.7 — 따옴표 짝(prevSig)·NOFOLLOW_LINKS·전각/아랍어 숫자 거부·BOM-only empty·백업 스탬프 회귀");
    v017QuoteAsciiNofollowBackupStampAudit();
    System.out.println("== v0.1.8 — 회전 백업 결과·혼합 HTML·멈춘 스트림 문구·문서 분석 스탬프 회귀");
    v018BackupStalledCanonicalScanStampAudit();
    System.out.println("== v0.1.9 — 백업 변경 감지 힌트·rel 토큰·링크된 updates 폴더·마감 품질 회귀");
    v019BackupChangeHintRelTokensDirGuardAudit();
    System.out.println("== v0.2.0 — 태그 안 주석 오인 수정·ABOUT 정돈·달력 요약 두 줄·전수 회귀");
    v020HtmlQuotedTagSkipAboutCalendarAudit();
    System.out.println("== v0.2.1 — 한글 제목 코드 포인트 예산·MAX_AT_MS·C1·O_NOFOLLOW·복원 요약·복귀 재렌더");
    v021Audit();
    System.out.println("== v0.2.2 — 잔여 TOCTOU·HTML5 숫자 참조·ASCII 대소문자·SHA-256 백업 지문·복원 요약");
    v022Audit();
    System.out.println("== v0.2.3 — 폼 버튼 고정·커스텀 달력·숫자 전용 피커·정규직(월급제) 회귀");
    v023Audit();
    System.out.println("== v0.2.4 — 시급·월급 모드 분리·고정 수당·비과세 식대·추가 지급·차감·연차·계산식·연봉·퇴직금 회귀");
    v024Audit();
    System.out.println("== v0.2.7 — CappedScrollView·달력 스와이프·연월 피커·정직원 자동 연장 1.5배·휴무·휴가·예상 급여명세서 회귀");
    v026Audit();
    System.out.println("== v0.2.7 — 특근·공휴일 급여·접이식 설정·compact 버튼·기본급 수정·전체 토글 truth-table 회귀");
    v027Audit();
    System.out.println("== v0.2.8 — 버튼 40dp·팝업 17/14sp 글자 감사·Gemini 키 정규화·요약 절단·백업 leaves/deposits 검증 회귀");
    v028Audit();
    System.out.println("== v0.2.9 — 글꼴 배율 상한·가로 버튼 420dp·달력 칸 예산 6화면×4배율·업데이트 요약·심층 감사 회귀");
    v029Audit();
    System.out.println("== v0.3.0 — RFC 8259 제어문자·개인키 가림·서로게이트·UpdateProgress·보이지 않는 열·태블릿 알약·열린 팝업 글꼴 재계산·leave 겹침·식대 상한 감사");
    v030Audit();
    System.out.println("== v0.3.2 — 예상 급여명세서 PNG·월별 예상 vs 실제 입금 이력·24:xx/MoneyInput/특근 추정/CSV 감사");
    v031Audit();
    System.out.println("== v0.3.2 — 주 40·52시간 진행·근무지 보관·정산 기간 프리셋·반복 패턴·근무 겹침 점검·감사");
    v032Audit();
    System.out.println("== IconChoice / manifest / AppUpdater");
    iconsManifestUpdater();

    System.out.println();
    System.out.println("PayCal tests: " + (checks - fails) + "/" + checks + " passed, " + fails + " failed");
    if (fails > 0) System.exit(1);
  }

  // ---------------------------------------------------------------- A. palette & glass

  private static void paletteAndGlass() {
    eq("light bg constant", 0xFFF5F6F8, Palette.LIGHT_BG);
    eq("dark bg constant", 0xFF0E1014, Palette.DARK_BG);
    ok("light bg opaque neutral", Palette.isNeutralBackground(Palette.LIGHT_BG));
    ok("dark bg opaque neutral", Palette.isNeutralBackground(Palette.DARK_BG));
    ok("saturated colour rejected as background", !Palette.isNeutralBackground(0xFF1B5FA8));
    ok("translucent rejected as background", !Palette.isNeutralBackground(0x80F5F6F8));

    String light = read("res/values/colors.xml");
    String dark = read("res/values-night/colors.xml");
    ok("values/colors.xml op_background == #FFF5F6F8", light.contains("<color name=\"op_background\">#FFF5F6F8</color>"));
    ok("values-night/colors.xml op_background == #FF0E1014", dark.contains("<color name=\"op_background\">#FF0E1014</color>"));
    Set<String> lightNames = colorNames(light);
    Set<String> darkNames = colorNames(dark);
    ok("both themes define many colors", lightNames.size() > 25);
    eq("light and dark define the same colour names", lightNames, darkNames);
    ok("no gradient in any drawable resource", !anyDrawableHasGradient());
    ok("no AmbientBackground/orb source file", !new File("src/dev/warage/paycal/AmbientBackground.java").exists());
    ok("calendar accent colors defined (sunday/saturday/today)", lightNames.contains("cal_sunday") && lightNames.contains("cal_saturday") && lightNames.contains("cal_today_bg"));

    eq("DIALOG_PERCENT is 0", 0, GlassOpacity.DIALOG_PERCENT);
    eq("dialog fill alpha 255 at 0%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 0));
    eq("dialog fill alpha 255 at 50%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 50));
    eq("dialog fill alpha 255 at 100%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 100));
    ok("dialog never follows sliders", !GlassOpacity.followsSlider(GlassOpacity.STYLE_DIALOG));
    ok("card follows sliders", GlassOpacity.followsSlider(GlassOpacity.STYLE_CARD));
    ok("dialogs are never slider preview targets", !GlassOpacity.previewTargets(false, GlassOpacity.STYLE_DIALOG, false) && !GlassOpacity.previewTargets(true, GlassOpacity.STYLE_DIALOG, true));
    eq("card alpha 0 at 100% (true clear glass)", 0, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 100));
    eq("capsule alpha 0 at 100%", 0, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 100));
    eq("card alpha 255 at 0%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 0));
    eq("dock default 50", 50, GlassOpacity.dockFromStored(null, null, null));
    eq("card default 20", 20, GlassOpacity.cardFromStored(null));
    eq("clamp(-5)=0 / clamp(120)=100", "0/100", GlassOpacity.clamp(-5) + "/" + GlassOpacity.clamp(120));
    eq("label 45", "45%", GlassOpacity.label(45));

    String lgd = read("src/dev/warage/paycal/LiquidGlassDrawable.java");
    ok("LiquidGlassDrawable.dialog uses DIALOG_PERCENT (always opaque)", lgd.contains("GlassOpacity.DIALOG_PERCENT") && lgd.contains("STYLE_DIALOG"));
    ok("MainActivity declares two separate glass sliders (dock + card)", read("src/dev/warage/paycal/MainActivity.java").contains("LiquidGlassDrawable.currentDockPercent(this)") && read("src/dev/warage/paycal/MainActivity.java").contains("LiquidGlassDrawable.currentCardPercent(this)"));
  }

  private static Set<String> colorNames(String xml) {
    Set<String> out = new HashSet<>();
    Matcher m = Pattern.compile("<color name=\"([a-z0-9_]+)\">").matcher(xml);
    while (m.find()) out.add(m.group(1));
    return out;
  }

  private static boolean anyDrawableHasGradient() {
    File dir = new File("res/drawable");
    File[] files = dir.listFiles();
    if (files == null) return false;
    for (File f : files) {
      if (f.getName().endsWith(".xml")) {
        String s = read(f.getPath());
        if (s.contains("<gradient") || s.contains("GradientDrawable")) return true;
      }
    }
    return false;
  }

  // ---------------------------------------------------------------- B. PayRules

  private static void payRules() {
    eq("2026 최저시급 10,320원", 10320L, PayRules.MIN_WAGE_2026);
    eq("2027 최저시급 10,700원", 10700L, PayRules.MIN_WAGE_2027);
    eq("2026 월 환산 209h = 2,156,880원", 2156880L, PayRules.MONTHLY_WAGE_2026);
    eq("2027 월 환산 209h = 2,236,300원", 2236300L, PayRules.MONTHLY_WAGE_2027);
    eq("209시간 상수", 209, PayRules.MONTHLY_HOURS_209);
    eq("minWageForYear(2026)", 10320L, PayRules.minWageForYear(2026));
    eq("minWageForYear(2027)", 10700L, PayRules.minWageForYear(2027));
    eq("minWageForYear(2028) falls back to latest 2027 고시값", 10700L, PayRules.minWageForYear(2028));
    eq("2015년 → 2026 고시값 fallback", 10320L, PayRules.minWageForYear(2015));
    eq("minWageBasisYear(2027)", 2027, PayRules.minWageBasisYear(2027));
    eq("minWageBasisYear(2028) → 2027 기준", 2027, PayRules.minWageBasisYear(2028));

    ok("2026 최저 충족 → 경고 없음", PayRules.minWageWarning(2026, 10320) == null);
    ok("2026 시급 10,500 → 경고 없음", PayRules.minWageWarning(2026, 10500) == null);
    String w2026 = PayRules.minWageWarning(2026, 10000);
    ok("2026 시급 10,000 → 경고", w2026 != null && w2026.contains("2026년 최저시급 10,320원") && w2026.contains("320원"));
    ok("2027 최저 충족(10,700) → 경고 없음", PayRules.minWageWarning(2027, 10700) == null);
    String w2027 = PayRules.minWageWarning(2027, 10320);
    ok("2027 시급 10,320 → 2027 최저 10,700 경고", w2027 != null && w2027.contains("2027년 최저시급 10,700원") && w2027.contains("380원"));
    ok("시급 0 → 경고 없음(미설정은 별도 안내)", PayRules.minWageWarning(2027, 0) == null);

    eq("국민연금 근로자 부담 4.75%", 4.75, PayRules.PENSION_PCT);
    eq("건강보험 근로자 부담 3.595%", 3.595, PayRules.HEALTH_PCT);
    eq("장기요양 = 건강보험료의 13.14%", 13.14, PayRules.LONG_TERM_CARE_OF_HEALTH_PCT);
    eq("고용보험 근로자 0.9%", 0.9, PayRules.EMPLOYMENT_PCT);
    eq("소득세 3% + 지방소득세 0.3%", "3.0/0.3", PayRules.INCOME_TAX_PCT + "/" + PayRules.LOCAL_TAX_PCT);
    eq("주휴 최소 15시간", 900, PayRules.WEEKLY_ALLOWANCE_MIN_MINUTES);
    eq("주휴 상한 40시간", 2400, PayRules.WEEKLY_ALLOWANCE_CAP_MINUTES);
    eq("야간 22:00~06:00", "1320/360", PayRules.NIGHT_START_MIN + "/" + PayRules.NIGHT_END_MIN);
    eq("taxMode normalize unknown → none", "none", PayRules.normalizeTaxMode("weird"));
    eq("taxMode labels", "공제 없음/3.3% 공제/4대보험", PayRules.taxModeLabel("none") + "/" + PayRules.taxModeLabel("freelance") + "/" + PayRules.taxModeLabel("insurance"));

    eq("won(2156880)", "2,156,880", PayRules.won(2156880));
    eq("won(0)", "0", PayRules.won(0));
    eq("won(-1234)", "-1,234", PayRules.won(-1234));
    eq("manwon(65000)", "6.5만", PayRules.manwon(65000));
    eq("manwon(120000)", "12만", PayRules.manwon(120000));
    eq("hoursLabel(390)", "6시간 30분", PayRules.hoursLabel(390));
    eq("hoursLabel(360)", "6시간", PayRules.hoursLabel(360));
    eq("hoursLabel(45)", "45분", PayRules.hoursLabel(45));
    eq("hoursShort(390)", "6.5h", PayRules.hoursShort(390));
    eq("clockLabel(1560) overnight", "익일 02:00", PayRules.clockLabel(1560));
    eq("clockLabel(540)", "09:00", PayRules.clockLabel(540));

    String sources = read("docs/SOURCES.md");
    ok("docs/SOURCES.md cites 2026 고시 제2025-47호", sources.contains("제2025-47호") && sources.contains("10,320"));
    ok("docs/SOURCES.md cites 2027 고시 제2026-60호", sources.contains("제2026-60호") && sources.contains("10,700"));
  }

  // ---------------------------------------------------------------- C. Holiday

  private static void holidays() {
    eq("2026 공휴일 22일", 22, Holiday.count(2026));
    eq("2027 공휴일 24일", 24, Holiday.count(2027));
    ok("covers 2026/2027 only", Holiday.covers(2026) && Holiday.covers(2027) && !Holiday.covers(2028));
    eq("2028 미수록 → null", null, Holiday.holidayName(2028, 1, 1));

    Holiday.Day d = Holiday.find(2026, 3, 2);
    ok("2026-03-02 대체공휴일(삼일절)", d != null && d.isSubstitute() && d.basis.equals("삼일절") && d.shortLabel().equals("대체·삼일절"));
    eq("2026-03-01 삼일절 (일요일)", "삼일절", Holiday.holidayName(2026, 3, 1));
    eq("2026-05-01 노동절 신규 공휴일", "노동절", Holiday.holidayName(2026, 5, 1));
    eq("2026-07-17 제헌절 신규 공휴일", "제헌절", Holiday.holidayName(2026, 7, 17));
    eq("2026-06-03 지방선거일", "지방선거", Holiday.holidayName(2026, 6, 3));
    eq("2026-06-06 현충일 (토)", "현충일", Holiday.holidayName(2026, 6, 6));
    ok("2026 현충일 다음 월요일은 대체공휴일 아님", !Holiday.isHoliday(LocalDate.of(2026, 6, 8)));
    eq("2026-08-17 대체(광복절)", "대체·광복절", Holiday.holidayName(2026, 8, 17));
    eq("2026-09-25 추석", "추석", Holiday.holidayName(2026, 9, 25));
    ok("2026 추석 연휴 9/24~9/26 모두 공휴일", Holiday.isHoliday(LocalDate.of(2026, 9, 24)) && Holiday.isHoliday(LocalDate.of(2026, 9, 25)) && Holiday.isHoliday(LocalDate.of(2026, 9, 26)));
    ok("2026 추석 다음 월요일 9/28은 공휴일 아님 (토요일 겹침은 대체 없음)", !Holiday.isHoliday(LocalDate.of(2026, 9, 28)));
    eq("2026-10-05 대체(개천절)", "대체·개천절", Holiday.holidayName(2026, 10, 5));
    eq("2026-12-25 성탄절 표시", "성탄절", Holiday.holidayName(2026, 12, 25));
    ok("2026-12-26 공휴일 아님", !Holiday.isHoliday(LocalDate.of(2026, 12, 26)));

    // 2027
    eq("2027-02-07 설날(일)", "설날", Holiday.holidayName(2027, 2, 7));
    eq("2027-02-09 대체(설날)", "대체·설날", Holiday.holidayName(2027, 2, 9));
    eq("2027-05-03 대체(노동절)", "대체·노동절", Holiday.holidayName(2027, 5, 3));
    eq("2027-05-13 부처님오신날", "부처님오신날", Holiday.holidayName(2027, 5, 13));
    ok("2027-06-06 현충일(일) 대체 없음 → 6/7 공휴일 아님", Holiday.isHoliday(LocalDate.of(2027, 6, 6)) && !Holiday.isHoliday(LocalDate.of(2027, 6, 7)));
    eq("2027-07-19 대체(제헌절)", "대체·제헌절", Holiday.holidayName(2027, 7, 19));
    eq("2027-08-16 대체(광복절)", "대체·광복절", Holiday.holidayName(2027, 8, 16));
    eq("2027-09-15 추석", "추석", Holiday.holidayName(2027, 9, 15));
    eq("2027-10-04 대체(개천절)", "대체·개천절", Holiday.holidayName(2027, 10, 4));
    eq("2027-10-11 대체(한글날)", "대체·한글날", Holiday.holidayName(2027, 10, 11));
    eq("2027-12-27 대체(성탄절)", "대체·성탄절", Holiday.holidayName(2027, 12, 27));

    // 대체공휴일 수 & 주말 아님 & 정렬
    int sub2026 = 0, sub2027 = 0;
    boolean sorted = true, noWeekendSub = true;
    LocalDate prev = null;
    for (int y = 2026; y <= 2027; y++) {
      for (Holiday.Day hd : Holiday.all(y)) {
        if (hd.isSubstitute()) {
          if (y == 2026) sub2026++;
          else sub2027++;
          DayOfWeek w = hd.date.getDayOfWeek();
          if (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY) noWeekendSub = false;
        }
        if (prev != null && !hd.date.isAfter(prev)) sorted = false;
        prev = hd.date;
      }
    }
    eq("2026 대체공휴일 4일", 4, sub2026);
    eq("2027 대체공휴일 7일", 7, sub2027);
    ok("날짜 정렬", sorted);
    ok("대체공휴일은 모두 평일", noWeekendSub);

    // 요일 수동 대조(공식 목록)
    eq("2026-01-01 목", DayOfWeek.THURSDAY, LocalDate.of(2026, 1, 1).getDayOfWeek());
    eq("2026-03-01 일", DayOfWeek.SUNDAY, LocalDate.of(2026, 3, 1).getDayOfWeek());
    eq("2026-05-24 일", DayOfWeek.SUNDAY, LocalDate.of(2026, 5, 24).getDayOfWeek());
    eq("2026-08-15 토", DayOfWeek.SATURDAY, LocalDate.of(2026, 8, 15).getDayOfWeek());
    eq("2026-10-03 토", DayOfWeek.SATURDAY, LocalDate.of(2026, 10, 3).getDayOfWeek());
    eq("2027-02-06 토", DayOfWeek.SATURDAY, LocalDate.of(2027, 2, 6).getDayOfWeek());
    eq("2027-12-25 토", DayOfWeek.SATURDAY, LocalDate.of(2027, 12, 25).getDayOfWeek());
  }

  // ---------------------------------------------------------------- D. PayCycle

  private static void payCycle() {
    eq("normalizeStartDay(0)=1", 1, PayCycle.normalizeStartDay(0));
    eq("normalizeStartDay(35)=28", 28, PayCycle.normalizeStartDay(35));
    eq("normalizeStartDay(25)=25", 25, PayCycle.normalizeStartDay(25));

    LocalDate[] dec = PayCycle.rangeFor(2026, 12, 1);
    eq("12월 시작일 1 → from 2026-12-01", LocalDate.of(2026, 12, 1), dec[0]);
    eq("12월 시작일 1 → toExclusive 2027-01-01", LocalDate.of(2027, 1, 1), dec[1]);
    LocalDate[] dec25 = PayCycle.rangeFor(2026, 12, 25);
    eq("12월 시작일 25 → from 2026-12-25", LocalDate.of(2026, 12, 25), dec25[0]);
    eq("12월 시작일 25 → toExclusive 2027-01-25", LocalDate.of(2027, 1, 25), dec25[1]);
    eq("rangeLabel", "2026-12-25 ~ 2027-01-24", PayCycle.rangeLabel(dec25[0], dec25[1]));

    eq("weekStart(2026-12-25 금) = 2026-12-21 월", LocalDate.of(2026, 12, 21), PayCycle.weekStart(LocalDate.of(2026, 12, 25)));
    eq("weekStart(2026-12-27 일) = 2026-12-21 월", LocalDate.of(2026, 12, 21), PayCycle.weekStart(LocalDate.of(2026, 12, 27)));
    eq("weekStart(2026-12-28 월) = 2026-12-28 월", LocalDate.of(2026, 12, 28), PayCycle.weekStart(LocalDate.of(2026, 12, 28)));

    List<PayCycle.Week> weeks = PayCycle.weeksIn(dec[0], dec[1]);
    eq("12월 주차 5개", 5, weeks.size());
    eq("1주차 12/1~12/6 (기간 시작에 잘림)", "2026-12-01~2026-12-06", weeks.get(0).start + "~" + weeks.get(0).end);
    ok("1주차 clippedAtStart", weeks.get(0).clippedAtStart && !weeks.get(0).clippedAtEnd);
    eq("2주차 12/7~12/13", "2026-12-07~2026-12-13", weeks.get(1).start + "~" + weeks.get(1).end);
    eq("5주차 12/28~12/31 (기간 끝에 잘림)", "2026-12-28~2026-12-31", weeks.get(4).start + "~" + weeks.get(4).end);
    ok("5주차 clippedAtEnd", weeks.get(4).clippedAtEnd);
    ok("빈 기간 → 빈 주차", PayCycle.weeksIn(dec[0], dec[0]).isEmpty());
    eq("monthTitle", "2026년 12월", PayCycle.monthTitle(2026, 12));
  }

  // ---------------------------------------------------------------- E. PayCalculator — weekly allowance

  private static Workplace baseWorkplace(String id, String name, long wage) {
    Workplace w = new Workplace(id, name, 0, wage);
    w.fivePlus = false;
    w.weeklyAllowance = true;
    w.taxMode = PayRules.TAX_NONE;
    w.payStartDay = 1;
    w.breakMinutes = 0;
    return w;
  }

  /** 해당 날짜가 속한 월~일 주의 월요일 09:00 시작 근무. */
  private static Shift weekShift(String id, String wid, LocalDate monday, int dayOffset, int hours) {
    LocalDate d = monday.plusDays(dayOffset);
    return new Shift(id, wid, d.toString(), 9 * 60, 9 * 60 + hours * 60, 0);
  }

  private static void weeklyAllowance() {
    LocalDate mon = LocalDate.of(2026, 12, 7); // 월요일
    LocalDate monEnd = mon.plusDays(7);

    // 14시간 54분 (894분) → 0원
    List<Shift> s894 = new ArrayList<>();
    s894.add(new Shift("a", "w", mon.toString(), 9 * 60, 9 * 60 + 474, 0));           // 7h54m
    s894.add(new Shift("b", "w", mon.plusDays(1).toString(), 9 * 60, 9 * 60 + 420, 0)); // 7h
    PayCalculator.Result r894 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s894, mon, monEnd);
    eq("14.9h(894분) → 주휴수당 0", 0L, r894.weeklyAllowance);
    ok("14.9h → metMinimum false", !r894.weeks.get(0).metMinimum && r894.weeks.get(0).minutes == 894);
    ok("14.9h → fullAttendance true, eligible false", r894.weeks.get(0).fullAttendance && !r894.weeks.get(0).anyEligible);

    // 정확히 15시간 (900분) → 30,960원
    List<Shift> s900 = new ArrayList<>();
    s900.add(new Shift("a", "w", mon.toString(), 9 * 60, 9 * 60 + 474, 0));
    s900.add(new Shift("b", "w", mon.plusDays(1).toString(), 9 * 60, 9 * 60 + 426, 0));
    PayCalculator.Result r900 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s900, mon, monEnd);
    eq("정확히 15h → 주휴수당 30,960원", 30960L, r900.weeklyAllowance);
    eq("15h 기본급 154,800원", 154800L, r900.basePay);
    eq("15h 세전 = 기본급+주휴", 154800L + 30960L, r900.gross);
    ok("15h → metMinimum true, eligible", r900.weeks.get(0).metMinimum && r900.weeks.get(0).anyEligible);

    // 20h (5일×4h) → 41,280원
    List<Shift> s20 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s20.add(weekShift("d" + i, "w", mon, i, 4));
    PayCalculator.Result r20 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s20, mon, monEnd);
    eq("주 20h → 주휴 41,280원", 41280L, r20.weeklyAllowance);
    eq("주 20h → 기본급 206,400원", 206400L, r20.basePay);
    eq("주 20h → 세전 247,680원", 247680L, r20.gross);

    // 24h (3일×8h) → 49,536원
    List<Shift> s24 = new ArrayList<>();
    for (int i = 0; i < 3; i++) s24.add(weekShift("d" + i, "w", mon, i, 8));
    PayCalculator.Result r24 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s24, mon, monEnd);
    eq("주 24h → 주휴 49,536원", 49536L, r24.weeklyAllowance);

    // 22.5h (5일×4.5h) → 46,440원
    List<Shift> s225 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s225.add(weekShift("d" + i, "w", mon, i, 4) /*4h*/);
    s225.add(s225.remove(0));
    for (int i = 0; i < 5; i++) {
      LocalDate d = mon.plusDays(i);
      s225.get(i).date = d.toString();
      s225.get(i).endMin = 9 * 60 + 270; // 4.5h
    }
    PayCalculator.Result r225 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s225, mon, monEnd);
    eq("주 22.5h → 주휴 46,440원", 46440L, r225.weeklyAllowance);

    // 45h (5일×9h), 5인 미만 → 주휴는 40h 상한 82,560, 가산 없음 → 546,960
    List<Shift> s45 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s45.add(weekShift("d" + i, "w", mon, i, 9));
    PayCalculator.Result r45 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), s45, mon, monEnd);
    eq("주 45h (5인 미만) → 주휴 40h 상한 82,560원", 82560L, r45.weeklyAllowance);
    eq("주 45h (5인 미만) → 연장 가산 0", 0L, r45.overtimeExtra);
    eq("주 45h (5인 미만) → 세전 546,960원", 546960L, r45.gross);

    // 45h, 5인 이상 → 1일 8h 초과 5h 가산 25,800 → 572,760
    Workplace plus = baseWorkplace("w", "가게", 10320);
    plus.fivePlus = true;
    PayCalculator.Result r45p = PayCalculator.calculate(list(plus), s45, mon, monEnd);
    eq("주 45h (5인 이상) → 연장 5h 가산 25,800원", 25800L, r45p.overtimeExtra);
    eq("주 45h (5인 이상) → 연장 시간 300분", 300, r45p.overtimeMinutes);
    eq("주 45h (5인 이상) → 세전 572,760원", 572760L, r45p.gross);
    eq("주 45h (5인 이상) → 주휴는 여전히 82,560원", 82560L, r45p.weeklyAllowance);

    // 결근: 20h 중 하루 결근(4h) → 16h, 주휴 0
    List<Shift> sAbsent = new ArrayList<>();
    for (int i = 0; i < 5; i++) sAbsent.add(weekShift("d" + i, "w", mon, i, 4));
    sAbsent.get(2).absent = true;
    PayCalculator.Result rAbsent = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), sAbsent, mon, monEnd);
    eq("결근 1일 → 근무 16h (960분)", 960, rAbsent.minutes);
    eq("결근 1일 → 주휴수당 0 (개근 X)", 0L, rAbsent.weeklyAllowance);
    ok("결근 → fullAttendance false", !rAbsent.weeks.get(0).fullAttendance && rAbsent.weeks.get(0).anyEligible == false);
    eq("결근 카운트", 1, rAbsent.absentCount);

    // 주휴수당 적용 끔
    Workplace noWeekly = baseWorkplace("w", "가게", 10320);
    noWeekly.weeklyAllowance = false;
    PayCalculator.Result rNoWeekly = PayCalculator.calculate(list(noWeekly), s20, mon, monEnd);
    eq("주휴수당 끔 → 0원", 0L, rNoWeekly.weeklyAllowance);
    eq("주휴수당 끔 → 기본급은 그대로 206,400원", 206400L, rNoWeekly.basePay);

    // 직접 계산식 검증
    eq("weeklyAllowanceFor(900, 10320)", 30960L, PayCalculator.weeklyAllowanceFor(900, 10320));
    eq("weeklyAllowanceFor(894, 10320) = 0", 0L, PayCalculator.weeklyAllowanceFor(894, 10320));
    eq("weeklyAllowanceFor(2400, 10320)", 82560L, PayCalculator.weeklyAllowanceFor(2400, 10320));
    eq("weeklyAllowanceFor(5000, 10320) 40h 상한", 82560L, PayCalculator.weeklyAllowanceFor(5000, 10320));
    eq("weeklyAllowanceFor(900, 10700) 2027 시급", 32100L, PayCalculator.weeklyAllowanceFor(900, 10700));
    ok("meetsWeeklyMinimum(899) false / 900 true", !PayCalculator.meetsWeeklyMinimum(899) && PayCalculator.meetsWeeklyMinimum(900));

    // 여러 주에 걸친 계산: 2주 각 20h → 주휴 2회
    List<Shift> twoWeeks = new ArrayList<>();
    for (int wk = 0; wk < 2; wk++) {
      for (int i = 0; i < 5; i++) twoWeeks.add(weekShift("w" + wk + "-" + i, "w", mon.plusWeeks(wk), i, 4));
    }
    PayCalculator.Result rTwo = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), twoWeeks, mon, mon.plusWeeks(2));
    eq("2주 × 20h → 주휴 82,560원", 82560L, rTwo.weeklyAllowance);
    eq("2주 → 주차 2개", 2, rTwo.weeks.size());
    eq("2주 근무일 10일", 10, rTwo.workedDays);
    eq("2주 기본급 412,800원", 412800L, rTwo.basePay);
  }

  private static List<Workplace> list(Workplace... ws) {
    List<Workplace> out = new ArrayList<>();
    for (Workplace w : ws) out.add(w);
    return out;
  }

  // ---------------------------------------------------------------- F. multi-workplace, premiums

  private static void premiums() {
    LocalDate mon = LocalDate.of(2026, 12, 7);

    // ---- 다중 근무지 주휴 분리
    Workplace w1 = baseWorkplace("w1", "카페", 10320);
    Workplace w2 = baseWorkplace("w2", "편의점", 10320);
    List<Shift> multi = new ArrayList<>();
    // w1: 주 10h (2일×5h)
    multi.add(weekShift("a1", "w1", mon, 0, 5));
    multi.add(weekShift("a2", "w1", mon, 2, 5));
    // w2: 주 10h (2일×5h)
    multi.add(weekShift("b1", "w2", mon, 1, 5));
    multi.add(weekShift("b2", "w2", mon, 3, 5));
    PayCalculator.Result rMulti = PayCalculator.calculate(list(w1, w2), multi, mon, mon.plusWeeks(1));
    eq("다중 근무지 합 20h여도 각 10h → 주휴수당 0", 0L, rMulti.weeklyAllowance);
    eq("전체 주차 근무 1200분", 1200, rMulti.weeks.get(0).minutes);
    eq("주차 표 행 2개(근무지별)", 2, rMulti.weeks.get(0).rows.size());

    // w1에 15h(3일×5h), w2 10h → w1만 주휴 30,960
    List<Shift> multi2 = new ArrayList<>(multi);
    multi2.add(weekShift("a3", "w1", mon, 4, 5));
    PayCalculator.Result rMulti2 = PayCalculator.calculate(list(w1, w2), multi2, mon, mon.plusWeeks(1));
    eq("w1 15h만 주휴 30,960원", 30960L, rMulti2.weeklyAllowance);
    eq("w1 세전 185,760원 (15h 154,800 + 주휴 30,960)", 185760L, rMulti2.workplace("w1").gross);
    eq("w2 세전 103,200원 (10h)", 103200L, rMulti2.workplace("w2").gross);
    eq("합계 세전 288,960원", 288960L, rMulti2.gross);
    eq("근무지별 행: w1 eligible, w2 not", "true/false", rMulti2.weeks.get(0).rows.get(0).eligible + "/" + rMulti2.weeks.get(0).rows.get(1).eligible);
    // 필터: w2만 계산
    PayCalculator.Result rFiltered = PayCalculator.calculate(list(w1, w2), multi2, mon, mon.plusWeeks(1), "w2");
    eq("근무지 필터 w2 → 근무지 1개", 1, rFiltered.workplaces.size());
    eq("근무지 필터 w2 → 주휴 0", 0L, rFiltered.weeklyAllowance);
    eq("근무지 필터 w2 → 세전 103,200원", 103200L, rFiltered.gross);

    // ---- 야간: 22:00~02:00 (4h, 자정 넘김)
    LocalDate d = LocalDate.of(2026, 12, 7);
    Shift nightShift = new Shift("n1", "w", d.toString(), 22 * 60, 26 * 60, 0);
    Workplace plus = baseWorkplace("w", "가게", 10320);
    plus.fivePlus = true;
    PayCalculator.Result rNight = PayCalculator.calculate(list(plus), one(nightShift), d, d.plusDays(1));
    eq("야간 22~02 4h → 기본급 41,280원", 41280L, rNight.basePay);
    eq("야간 4h(240분) → 야간 가산 20,640원", 20640L, rNight.nightExtra);
    eq("야간 4h → 야간 시간 240분", 240, rNight.nightMinutes);
    eq("야간 4h → 연장 0 (8h 이내)", 0, rNight.overtimeMinutes);
    eq("야간 4h (5인 이상) → 세전 61,920원", 61920L, rNight.gross);
    PayCalculator.Result rNightMinus = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), one(nightShift), d, d.plusDays(1));
    eq("야간 4h (5인 미만) → 가산 없음 41,280원", 41280L, rNightMinus.gross);
    eq("야간 4h (5인 미만) → nightMinutes 0", 0, rNightMinus.nightMinutes);
    ok("자정 넘김 표시", nightShift.overnight() && nightShift.timeLabel().equals("22:00~익일 02:00"));

    // 야간 일부: 20:00~24:00 → 22~24시 120분만 야간
    Shift partial = new Shift("n2", "w", d.toString(), 20 * 60, 24 * 60, 0);
    PayCalculator.Result rPartial = PayCalculator.calculate(list(plus), one(partial), d, d.plusDays(1));
    eq("20~24시 → 야간 120분", 120, rPartial.nightMinutes);
    eq("20~24시 → 야간 가산 10,320원", 10320L, rPartial.nightExtra);
    eq("20~24시 → 기본급 41,280원", 41280L, rPartial.basePay);

    // 야간 + 휴게: 22:00~02:00 휴게 30분 → 근무 210분, 야간 210분
    Shift nightBreak = new Shift("n3", "w", d.toString(), 22 * 60, 26 * 60, 30);
    PayCalculator.Result rNb = PayCalculator.calculate(list(plus), one(nightBreak), d, d.plusDays(1));
    eq("야간 4h 휴게 30분 → 근무 210분", 210, rNb.minutes);
    eq("야간 4h 휴게 30분 → 야간 210분", 210, rNb.nightMinutes);
    eq("야간 4h 휴게 30분 → 야간 가산 18,060원", 18060L, rNb.nightExtra);

    // ---- 연장: 09:00~20:00 휴게 60분 = 10h
    LocalDate tue = LocalDate.of(2026, 12, 8);
    Shift longShift = new Shift("o1", "w", tue.toString(), 9 * 60, 20 * 60, 60);
    PayCalculator.Result rOt = PayCalculator.calculate(list(plus), one(longShift), tue, tue.plusDays(1));
    eq("10h 근무 → 근무 600분", 600, rOt.minutes);
    eq("10h 근무 → 기본급 103,200원", 103200L, rOt.basePay);
    eq("10h 근무 → 연장 120분", 120, rOt.overtimeMinutes);
    eq("10h 근무 → 연장 가산 10,320원", 10320L, rOt.overtimeExtra);
    eq("10h 근무 → 세전 113,520원", 113520L, rOt.gross);
    PayCalculator.Result rOtMinus = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), one(longShift), tue, tue.plusDays(1));
    eq("10h 근무 (5인 미만) → 연장 가산 0 · 세전 103,200원", 103200L, rOtMinus.gross);

    // ---- 주 40시간 초과 연장: 월~금 8h + 토 4h = 44h
    List<Shift> week44 = new ArrayList<>();
    for (int i = 0; i < 5; i++) week44.add(weekShift("f" + i, "w", mon, i, 8));
    week44.add(weekShift("sat", "w", mon, 5, 4));
    PayCalculator.Result r44 = PayCalculator.calculate(list(plus), week44, mon, mon.plusWeeks(1));
    eq("주 44h → 1일 초과 0, 주 40h 초과 240분", 240, r44.overtimeMinutes);
    eq("주 44h → 연장 가산 20,640원", 20640L, r44.overtimeExtra);
    eq("주 44h → 기본급 454,080원", 454080L, r44.basePay);
    eq("주 44h → 주휴 82,560원", 82560L, r44.weeklyAllowance);
    eq("주 44h → 세전 557,280원", 557280L, r44.gross);

    // ---- 휴일(성탄절 2026-12-25 금) 10h
    LocalDate xmas = LocalDate.of(2026, 12, 25);
    Shift hol = new Shift("h1", "w", xmas.toString(), 9 * 60, 20 * 60, 60);
    PayCalculator.Result rHol = PayCalculator.calculate(list(plus), one(hol), xmas, xmas.plusDays(1));
    eq("휴일 10h → 휴일 8h 이내 480분", 480, rHol.holidayMinutes);
    eq("휴일 10h → 8h 초과 120분", 120, rHol.holidayOverMinutes);
    eq("휴일 10h → 휴일 가산 61,920원 (480×0.5 + 120×1.0)", 61920L, rHol.holidayExtra);
    eq("휴일 10h → 기본급 103,200원", 103200L, rHol.basePay);
    eq("휴일 10h → 연장 가산은 따로 없음", 0, rHol.overtimeMinutes);
    eq("휴일 10h (5인 이상) → 세전 165,120원", 165120L, rHol.gross);
    PayCalculator.Result rHolMinus = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), one(hol), xmas, xmas.plusDays(1));
    eq("휴일 10h (5인 미만) → 휴일 가산 0 · 세전 103,200원", 103200L, rHolMinus.gross);

    Shift holShort = new Shift("h2", "w", xmas.toString(), 9 * 60, 15 * 60, 0);
    PayCalculator.Result rHolShort = PayCalculator.calculate(list(plus), one(holShort), xmas, xmas.plusDays(1));
    eq("휴일 6h → 휴일 360분", 360, rHolShort.holidayMinutes);
    eq("휴일 6h → 가산 30,960원 (6h × 0.5)", 30960L, rHolShort.holidayExtra);
    eq("휴일 6h → 세전 92,880원 (6h × 1.5)", 92880L, rHolShort.gross);

    // 휴일은 아니지만 토요일(2026-12-26) 근무 → 일반 근무
    LocalDate sat = LocalDate.of(2026, 12, 26);
    Shift satShift = new Shift("s1", "w", sat.toString(), 9 * 60, 15 * 60, 0);
    PayCalculator.Result rSat = PayCalculator.calculate(list(plus), one(satShift), sat, sat.plusDays(1));
    eq("토요일 6h → 휴일 가산 없음 (주말 휴일 아님)", 0L, rSat.holidayExtra);

    // 휴일 + 야간: 성탄절 22:00~02:00 (4h) → 기본 + 휴일 0.5 + 야간 0.5
    Shift holNight = new Shift("h3", "w", xmas.toString(), 22 * 60, 26 * 60, 0);
    PayCalculator.Result rHolNight = PayCalculator.calculate(list(plus), one(holNight), xmas, xmas.plusDays(1));
    eq("휴일 야간 4h → 야간 가산 20,640원", 20640L, rHolNight.nightExtra);
    eq("휴일 야간 4h → 휴일 가산 20,640원", 20640L, rHolNight.holidayExtra);
    eq("휴일 야간 4h → 세전 82,560원", 82560L, rHolNight.gross);
  }

  private static List<Shift> one(Shift s) {
    List<Shift> l = new ArrayList<>();
    l.add(s);
    return l;
  }

  // ---------------------------------------------------------------- G. deductions, meal, absence, warnings

  private static void deductionsAndWarnings() {
    LocalDate mon = LocalDate.of(2026, 12, 7);
    List<Shift> s20 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s20.add(weekShift("d" + i, "w", mon, i, 4)); // 주 20h → 기본 82,560 + 주휴 41,280 = 123,840

    eq("floor10(123,456) = 123,450", 123450L, PayCalculator.floor10(123456));
    eq("floor10(5) = 0", 0L, PayCalculator.floor10(5));

    PayCalculator.Deduction dNone = PayCalculator.deductionsFor(PayRules.TAX_NONE, 1_000_000);
    eq("공제 없음 → 0", 0L, dNone.total);

    PayCalculator.Deduction d33 = PayCalculator.deductionsFor(PayRules.TAX_FREELANCE, 1_000_000);
    eq("3.3% 소득세 30,000원", 30000L, d33.incomeTax);
    eq("3.3% 지방소득세 3,000원", 3000L, d33.localTax);
    eq("3.3% 합계 33,000원", 33000L, d33.total);

    PayCalculator.Deduction dIns = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 1_000_000);
    eq("4대보험 국민연금 47,500원", 47500L, dIns.pension);
    eq("4대보험 건강보험 35,950원", 35950L, dIns.health);
    eq("4대보험 장기요양 4,720원 (건강보험료×13.14%)", 4720L, dIns.longTermCare);
    eq("4대보험 고용보험 9,000원", 9000L, dIns.employment);
    eq("4대보험 합계 97,170원 (약 9.72%)", 97170L, dIns.total);

    PayCalculator.Deduction dInsEdge = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 1_000_010);
    eq("10원 미만 버림: 1,000,010원 → 연금 47,500", 47500L, dInsEdge.pension);
    eq("10원 미만 버림: 장기요양 4,720", 4720L, dInsEdge.longTermCare);
    eq("0원 과세 → 0", 0L, PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 0).total);

    // 종합: 3.3% + 식대
    Workplace w33 = baseWorkplace("w", "가게", 10320);
    w33.taxMode = PayRules.TAX_FREELANCE;
    PayCalculator.Result r33 = PayCalculator.calculate(list(w33), s20, mon, mon.plusWeeks(1));
    eq("20h 세전 247,680원 (기본 206,400 + 주휴 41,280)", 247680L, r33.gross);
    eq("3.3% 소득세 7,430원", 7430L, r33.deductions.incomeTax);
    eq("3.3% 지방소득세 740원", 740L, r33.deductions.localTax);
    eq("3.3% 공제 합계 8,170원", 8170L, r33.deduction);
    eq("3.3% 실수령 239,510원", 239510L, r33.net);

    w33.mealAllowance = 5000;
    PayCalculator.Result rMeal = PayCalculator.calculate(list(w33), s20, mon, mon.plusWeeks(1));
    eq("식대 5일 × 5,000 = 25,000원", 25000L, rMeal.mealAllowance);
    eq("식대 포함 세전 272,680원", 272680L, rMeal.gross);
    eq("식대는 비과세 → 과세표준 247,680원", 247680L, rMeal.taxable);
    eq("식대는 공제 대상 아님 → 공제 8,170원 유지", 8170L, rMeal.deduction);
    eq("식대 포함 실수령 264,510원", 264510L, rMeal.net);

    // 4대보험 종합
    Workplace wIns = baseWorkplace("w", "가게", 10320);
    wIns.taxMode = PayRules.TAX_INSURANCE;
    wIns.mealAllowance = 5000;
    PayCalculator.Result rIns = PayCalculator.calculate(list(wIns), s20, mon, mon.plusWeeks(1));
    eq("4대보험 연금 11,760원", 11760L, rIns.deductions.pension);
    eq("4대보험 건강 8,900원", 8900L, rIns.deductions.health);
    eq("4대보험 장기요양 1,160원", 1160L, rIns.deductions.longTermCare);
    eq("4대보험 고용 2,220원", 2220L, rIns.deductions.employment);
    eq("4대보험 공제 합계 24,040원", 24040L, rIns.deduction);
    eq("4대보험 실수령 248,640원", 248640L, rIns.net);

    // 결근 + 결근 차감
    List<Shift> sAbsent = new ArrayList<>();
    for (int i = 0; i < 5; i++) sAbsent.add(weekShift("d" + i, "w", mon, i, 4));
    sAbsent.get(4).absent = true;
    Workplace wAbs = baseWorkplace("w", "가게", 10320);
    wAbs.absenceDeduct = 10000;
    wAbs.mealAllowance = 5000;
    PayCalculator.Result rAbs = PayCalculator.calculate(list(wAbs), sAbsent, mon, mon.plusWeeks(1));
    eq("결근 1일 → 근무 16h 기본급 165,120원", 165120L, rAbs.basePay);
    eq("결근 1일 → 주휴 0", 0L, rAbs.weeklyAllowance);
    eq("결근 1일 → 식대는 출근 4일분만 20,000원", 20000L, rAbs.mealAllowance);
    eq("결근 차감 10,000원", 10000L, rAbs.absenceDeduct);
    eq("결근 포함 세전 175,120원 (165,120 + 20,000 − 10,000)", 175120L, rAbs.gross);

    // 다중 근무지 공제 합산 (w1 3.3%, w2 4대보험)
    Workplace a = baseWorkplace("w1", "카페", 10320);
    a.taxMode = PayRules.TAX_FREELANCE;
    Workplace b = baseWorkplace("w2", "편의점", 10320);
    b.taxMode = PayRules.TAX_INSURANCE;
    List<Shift> both = new ArrayList<>();
    for (int i = 0; i < 5; i++) both.add(weekShift("a" + i, "w1", mon, i, 4));
    for (int i = 0; i < 5; i++) both.add(weekShift("b" + i, "w2", mon, i, 4));
    PayCalculator.Result rBoth = PayCalculator.calculate(list(a, b), both, mon, mon.plusWeeks(1));
    eq("두 근무지 각 20h → 각각 주휴: 82,560원", 82560L, rBoth.weeklyAllowance);
    eq("두 근무지 세전 495,360원", 495360L, rBoth.gross);
    eq("공제 합산 = 3.3%(247,680) 8,170 + 4대보험(247,680) 24,040", 32210L, rBoth.deduction);
    eq("합산 실수령 463,150원", 463150L, rBoth.net);
    eq("주차 표 행: 근무지 2개", 2, rBoth.weeks.get(0).rows.size());

    // ---- 정산 시작일 25일 커스텀 범위 + 2027년 최저임금 경고
    Workplace w = baseWorkplace("w", "가게", 10320);
    LocalDate[] dec25 = PayCycle.rangeFor(2026, 12, 25);
    List<Shift> custom = new ArrayList<>();
    custom.add(new Shift("c0", "w", "2026-12-24", 9 * 60, 15 * 60, 0)); // 기간 밖
    custom.add(new Shift("c1", "w", "2026-12-25", 9 * 60, 15 * 60, 0)); // 기간 안
    custom.add(new Shift("c2", "w", "2027-01-05", 9 * 60, 15 * 60, 0)); // 다음 해(2027) — 시급 10,320 < 10,700 경고
    custom.add(new Shift("c3", "w", "2027-01-24", 9 * 60, 15 * 60, 0)); // 기간 마지막 날 포함
    custom.add(new Shift("c4", "w", "2027-01-25", 9 * 60, 15 * 60, 0)); // 기간 밖
    PayCalculator.Result rc = PayCalculator.calculate(list(w), custom, dec25[0], dec25[1]);
    eq("정산 12/25~1/24 → 3건만 포함", 3, rc.shiftCount);
    eq("정산 기간 근무 18h", 1080, rc.minutes);
    boolean hasWarn = false;
    for (String msg : rc.warnings) if (msg.contains("2027년 최저시급 10,700원")) hasWarn = true;
    ok("2027년 근무에 시급 10,320원 → 최저임금 경고", hasWarn && !rc.warnings.isEmpty());
    w.hourlyWage = 10700;
    PayCalculator.Result rcOk = PayCalculator.calculate(list(w), custom, dec25[0], dec25[1]);
    ok("2027 최저시급 10,700원 → 경고 없음", rcOk.warnings.isEmpty());
    // 2026년만 있는 기간에서 시급 10,320 → 경고 없음
    LocalDate[] dec = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result rDec = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), custom, dec[0], dec[1]);
    ok("2026년 근무 시급 10,320원 → 경고 없음", rDec.warnings.isEmpty());
    // 시급 미설정
    Workplace zero = baseWorkplace("w", "신규", 0);
    PayCalculator.Result rZero = PayCalculator.calculate(list(zero), custom, dec25[0], dec25[1]);
    ok("시급 0 → 미설정 경고", rZero.gross == 0 && !rZero.warnings.isEmpty() && rZero.warnings.get(0).contains("시급이 설정되지 않았습니다"));

    // 날짜별 요약(달력용): 5인 이상 사업장이면 12/25(성탄절) 6h = 기본 61,920 + 휴일 가산 30,960 = 92,880
    Workplace hplus = baseWorkplace("w", "가게", 10320);
    hplus.fivePlus = true;
    PayCalculator.Result rHp = PayCalculator.calculate(list(hplus), custom, dec25[0], dec25[1]);
    PayCalculator.DaySummary ds = rHp.day(LocalDate.of(2026, 12, 25));
    ok("DaySummary 12/25 존재", ds != null && ds.minutes == 360 && ds.holiday);
    eq("DaySummary 12/25 휴일 가산 포함 예상 급여 92,880원 (6h × 1.5)", 92880L, ds.pay);
    eq("DaySummary 2027-01-05 (평일) 급여 61,920원", 61920L, rHp.day(LocalDate.of(2027, 1, 5)).pay);
    eq("5인 미만이면 12/25 예상 급여 61,920원 (가산 없음)", 61920L, rc.day(LocalDate.of(2026, 12, 25)).pay);
    eq("기간 밖 12/24은 DaySummary 없음", null, rc.day(LocalDate.of(2026, 12, 24)));
  }

  // ---------------------------------------------------------------- H. CalendarGrid

  private static void calendarGrid() {
    Workplace w = baseWorkplace("w", "카페", 10320);
    w.color = 5;
    w.fivePlus = true;
    List<Shift> shifts = new ArrayList<>();
    shifts.add(new Shift("s1", "w", "2026-12-25", 9 * 60, 15 * 60, 0));
    shifts.add(new Shift("s2", "w", "2026-12-26", 17 * 60, 23 * 60, 0));
    LocalDate today = LocalDate.of(2026, 12, 26);
    List<List<CalendarGrid.Cell>> weeks = CalendarGrid.build(2026, 12, today, list(w), shifts);
    eq("2026년 12월 격자 5주", 5, weeks.size());
    eq("weekRows(2026,12) == 5", 5, CalendarGrid.weekRows(2026, 12));
    CalendarGrid.Cell first = weeks.get(0).get(0);
    eq("첫 칸은 2026-11-29 (일, 이전 달)", "2026-11-29", first.date.toString());
    ok("이전 달 칸 inMonth=false", !first.inMonth && first.sunday);

    CalendarGrid.Cell dec1 = null, xmas = null, sat = null, todayCell = null, mon28 = null;
    for (List<CalendarGrid.Cell> row : weeks) {
      for (CalendarGrid.Cell c : row) {
        if (c.date.equals(LocalDate.of(2026, 12, 1))) dec1 = c;
        if (c.date.equals(LocalDate.of(2026, 12, 25))) xmas = c;
        if (c.date.equals(LocalDate.of(2026, 12, 26))) sat = c;
        if (c.date.equals(LocalDate.of(2026, 12, 21))) todayCell = c;
        if (c.date.equals(LocalDate.of(2026, 12, 28))) mon28 = c;
      }
    }
    ok("12/1 inMonth", dec1 != null && dec1.inMonth);
    ok("12/25 성탄절 표시", xmas != null && xmas.holiday && "성탄절".equals(xmas.holidayName));
    eq("dateTone(12/25 공휴일) == 1 (빨강)", 1, CalendarGrid.dateTone(xmas));
    eq("dateTone(12/26 토요일) == 2 (파랑)", 2, CalendarGrid.dateTone(sat));
    eq("dateTone(12/28 월요일) == 0 (기본)", 0, CalendarGrid.dateTone(mon28));
    ok("12/26 오늘 표시 & 근무 칩 2개", sat.today && sat.shifts.size() == 1);
    ok("12/25 근무 칩 1개 · 360분 · 휴일 가산 포함 pay 92,880", xmas.shifts.size() == 1 && xmas.minutes == 360 && xmas.pay == 92880L);
    ok("오늘이 아닌 날 today=false", !todayCell.today);
    ok("12/26 토요일=saturday true", sat.saturday && !sat.sunday);
    eq("grid Sunday column tone: 2026-12-06 is sunday", 1, CalendarGrid.dateTone(weeks.get(1).get(0)));
    ok("토요일 12/26 17~23시 pay 67,080 (기본 61,920 + 야간 1h 가산 5,160, 휴일 가산 없음)", sat.pay == 67080L && xmas.pay == 92880L);

    // 2027년 2월 격자에서 대체공휴일·설날 표시
    List<List<CalendarGrid.Cell>> feb = CalendarGrid.build(2027, 2, today, list(w), new ArrayList<Shift>());
    CalendarGrid.Cell feb9 = null, feb7 = null;
    for (List<CalendarGrid.Cell> row : feb) for (CalendarGrid.Cell c : row) {
      if (c.date.equals(LocalDate.of(2027, 2, 9))) feb9 = c;
      if (c.date.equals(LocalDate.of(2027, 2, 7))) feb7 = c;
    }
    ok("2027-02-09 대체·설날 & substitute true", feb9 != null && feb9.holiday && feb9.substitute && "대체·설날".equals(feb9.holidayName));
    eq("2027-02-07 설날 (일요일 → 빨강 tone 1)", 1, CalendarGrid.dateTone(feb7));
    ok("2027년 2월은 4주 또는 5주", feb.size() == 4 || feb.size() == 5);
  }

  // ---------------------------------------------------------------- I. JSON / store / CSV

  private static void codecAndStore() {
    // Json 기본
    Object parsed = Json.parse("{\"a\":1,\"b\":[true,null,\"x\\\"y\"],\"c\":{\"d\":-2.5}}");
    ok("Json.parse object", parsed instanceof Map);
    @SuppressWarnings("unchecked")
    Map<String, Object> m = (Map<String, Object>) parsed;
    eq("Json num", 1L, Json.num(m, "a", -1));
    eq("Json nested string", "x\"y", ((List<?>) m.get("b")).get(2));
    ok("Json null value", ((List<?>) m.get("b")).get(1) == null);
    ok("Json bad input throws", throwsIllegal(() -> Json.parse("{bad")));
    eq("Json.quote escapes newline/quote", "\"a\\nb\\\"c\"", Json.quote("a\nb\"c"));

    // PayData 왕복
    PayData d = new PayData();
    Workplace w1 = new Workplace("w1", "○○카페, 1호점", 3, 10320);
    w1.breakMinutes = 30;
    w1.fivePlus = true;
    w1.weeklyAllowance = true;
    w1.taxMode = PayRules.TAX_INSURANCE;
    w1.payStartDay = 25;
    w1.mealAllowance = 5000;
    w1.absenceDeduct = 10000;
    w1.memo = "사장님 \"김\" / 줄\n바꿈";
    Workplace w2 = new Workplace("w2", "편의점", 5, 10700);
    w2.taxMode = PayRules.TAX_FREELANCE;
    d.workplaces.add(w1);
    d.workplaces.add(w2);
    Shift s1 = new Shift("s1", "w1", "2026-12-25", 22 * 60, 26 * 60, 30);
    s1.absent = false;
    s1.memo = "야간, 대타";
    d.shifts.add(s1);
    Shift s2 = new Shift("s2", "w2", "2026-12-26", 9 * 60, 15 * 60, 0);
    s2.absent = true;
    d.shifts.add(s2);
    d.templates.add(new ShiftTemplate("tpl-x", "오픈", "w1", 9 * 60, 15 * 60, 30));

    String json = PayStore.encode(d);
    ok("encode contains schema", json.contains("\"schema\":\"paycal.v1\"") && json.contains("\"app\":\"PayCal\""));
    PayData back = PayStore.decode(json);
    eq("decode 근무지 2개", 2, back.workplaces.size());
    eq("decode 근무 2건", 2, back.shifts.size());
    eq("decode 템플릿 1개", 1, back.templates.size());
    Workplace bw1 = back.workplace("w1");
    ok("근무지 이름(콤마·특수문자) 왕복", bw1 != null && "○○카페, 1호점".equals(bw1.name));
    ok("근무지 시급/휴게/5인/주휴/공제/정산일/식대/차감 왕복", bw1 != null && bw1.hourlyWage == 10320 && bw1.breakMinutes == 30 && bw1.fivePlus && bw1.weeklyAllowance
        && PayRules.TAX_INSURANCE.equals(bw1.taxMode) && bw1.payStartDay == 25 && bw1.mealAllowance == 5000 && bw1.absenceDeduct == 10000);
    ok("근무지 메모(따옴표·줄바꿈) 왕복", bw1 != null && w1.memo.equals(bw1.memo));
    Shift bs1 = back.shift("s1");
    ok("야간 근무(익일 종료) 왕복", bs1 != null && bs1.startMin == 1320 && bs1.endMin == 1560 && bs1.breakMinutes == 30 && "야간, 대타".equals(bs1.memo));
    Shift bs2 = back.shift("s2");
    ok("결근 표시 왕복", bs2 != null && bs2.absent);
    ok("템플릿 왕복", back.template("tpl-x") != null && back.template("tpl-x").breakMinutes == 30 && "w1".equals(back.template("tpl-x").workplaceId));
    eq("decode 후 재인코딩 동일(내용)", PayStore.encode(back).replaceAll("\"exportedAt\":\"[^\"]*\"", ""), json.replaceAll("\"exportedAt\":\"[^\"]*\"", ""));

    // 깨진 백업
    ok("깨진 JSON → IllegalArgumentException", throwsIllegal(() -> PayStore.decode("{not json")));
    ok("workplaces 없는 JSON → 기본 근무지 생성", PayStore.decode("{\"schema\":\"paycal.v1\"}").workplaces.size() == 1);

    // 저장소
    final Map<String, String> mem = new HashMap<>();
    PayStore.Storage st = new PayStore.Storage() {
      @Override public String get(String key) { return mem.get(key); }
      @Override public void put(String key, String value) { mem.put(key, value); }
    };
    PayData defaults = PayStore.load(st);
    eq("빈 저장소 → 기본 근무지 1개", 1, defaults.workplaces.size());
    eq("기본 근무지 시급 = 2026 최저시급", 10320L, defaults.workplaces.get(0).hourlyWage);
    eq("기본 템플릿 2개 (오픈/마감)", 2, defaults.templates.size());
    eq("기본 템플릿 이름1", "오픈 09:00~15:00", defaults.templates.get(0).name);
    eq("기본 템플릿 이름2", "마감 17:00~23:00", defaults.templates.get(1).name);
    ok("기본 템플릿 시간 09:00~15:00 / 17:00~23:00", defaults.templates.get(0).startMin == 540 && defaults.templates.get(0).endMin == 900
        && defaults.templates.get(1).startMin == 1020 && defaults.templates.get(1).endMin == 1380);

    PayData edited = defaults.copy();
    edited.workplaces.get(0).name = "수정된 가게";
    edited.shifts.add(new Shift("s1", edited.workplaces.get(0).id, "2026-12-07", 540, 900, 0));
    PayStore.save(st, edited);
    PayData reloaded = PayStore.load(st);
    eq("저장 후 다시 불러오기: 이름", "수정된 가게", reloaded.workplaces.get(0).name);
    eq("저장 후 다시 불러오기: 근무 1건", 1, reloaded.shifts.size());
    mem.put(PayStore.KEY_DATA, "{broken");
    eq("저장 데이터가 깨졌으면 기본값으로 복구", 1, PayStore.load(st).workplaces.size());

    // ---- CSV
    LocalDate mon = LocalDate.of(2026, 12, 7);
    List<Shift> csvShifts = new ArrayList<>();
    csvShifts.add(weekShift("c1", "w1", mon, 0, 4));
    csvShifts.add(weekShift("c2", "w1", mon, 1, 4));
    csvShifts.add(weekShift("c3", "w1", mon, 2, 4));
    csvShifts.add(weekShift("c4", "w1", mon, 3, 4));
    csvShifts.add(weekShift("c5", "w1", mon, 4, 4));
    PayData csvData = new PayData();
    Workplace cw = new Workplace("w1", "카페, \"본점\"", 0, 10320);
    cw.taxMode = PayRules.TAX_FREELANCE;
    csvData.workplaces.add(cw);
    csvData.shifts.addAll(csvShifts);
    LocalDate[] range = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result res = PayCalculator.calculate(csvData.workplaces, csvData.shifts, range[0], range[1]);
    String csv = PayStore.exportCsv(csvData, res, "2026년 12월 정산");
    ok("CSV 헤더", csv.startsWith("PayCal 급여명세서,2026년 12월 정산"));
    ok("CSV 근무기록 행", csv.contains("2026-12-07,월,"));
    ok("CSV 따옴표·콤마 이스케이프", csv.contains("\"카페, \"\"본점\"\"\""));
    ok("CSV 기본급/주휴수당/실수령액 행", csv.contains("기본급,206400") && csv.contains("주휴수당,41280") && csv.contains("예상 실수령액,239510"));
    ok("CSV 공제 내역 (3.3%)", csv.contains("소득세,7430") && csv.contains("지방소득세,740") && csv.contains("공제 합계,8170"));
    ok("CSV 주차별 표", csv.contains("주차별 주휴수당") && csv.contains("2주차,2026-12-07~2026-12-13,20시간,O,O,41280"));
    ok("CSV 안내 행(최저임금 경고 없음)", !csv.contains("안내,"));
    // CSV 두 번째 줄: 기간
    ok("CSV 기간 행", csv.contains("기간,2026-12-01,2026-12-31"));
  }

  private interface ThrowingRunnable {
    void run() throws Exception;
  }

  private static boolean throwsIllegal(ThrowingRunnable r) {
    try {
      r.run();
      return false;
    } catch (IllegalArgumentException e) {
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  // ---------------------------------------------------------------- J. DocumentParser

  private static final String PAYSLIP_SAMPLE =
      "○○상회 급여명세서\n"
      + "사업장명: ○○상회\n"
      + "근로자 성명: 홍길동\n"
      + "지급기간: 2026년 12월 1일 ~ 12월 31일\n"
      + "시급: 10,320원\n"
      + "기본급: 206,400원\n"
      + "주휴수당: 41,280원\n"
      + "연장근로수당: 15,480원\n"
      + "야간근로수당: 0원\n"
      + "휴일근로수당: 0원\n"
      + "식대: 50,000원\n"
      + "공제 내역\n"
      + "국민연금: 12,300원\n"
      + "건강보험: 9,300원\n"
      + "장기요양보험: 1,220원\n"
      + "고용보험: 2,320원\n"
      + "소득세: 4,000원\n"
      + "지방소득세: 400원\n"
      + "공제 합계: 29,540원\n"
      + "실수령액: 283,620원\n";

  private static final String CONTRACT_SAMPLE =
      "표준 근로계약서\n"
      + "사용자(사업주) 상호: (주)행복카페  대표자: 김사장\n"
      + "근로자 성명: 홍길동\n"
      + "2. 근로시간: 09:00 ~ 15:00 (휴게시간 30분)\n"
      + "3. 근무일: 월,화,수,목,금\n"
      + "4. 임금: 시급 10,320원 (2026년 최저임금)\n"
      + "5. 지급일: 매월 10일\n"
      + "6. 정산 시작일: 매월 1일\n"
      + "상시 5인 이상 사업장입니다.\n";

  private static void documentParser() {
    // ---- 급여명세서
    DocumentParser.Parsed p = DocumentParser.parse(PAYSLIP_SAMPLE);
    eq("명세서 → docKind payslip", DocumentParser.DOC_PAYSLIP, p.docKind);
    eq("명세서 사업장명", "○○상회", p.workplaceName);
    eq("명세서 시급", Long.valueOf(10320), p.hourlyWage);
    ok("명세서 시급은 역산 아님", !p.hourlyDerivedFromMonthly);
    eq("명세서 기본급", Long.valueOf(206400), p.basePay);
    eq("명세서 주휴수당", Long.valueOf(41280), p.weeklyAllowancePay);
    eq("명세서 연장수당", Long.valueOf(15480), p.overtimePay);
    eq("명세서 야간수당 0", Long.valueOf(0), p.nightPay);
    eq("명세서 휴일수당 0", Long.valueOf(0), p.holidayPay);
    eq("명세서 식대", Long.valueOf(50000), p.mealAllowance);
    eq("명세서 국민연금", Long.valueOf(12300), p.pension);
    eq("명세서 건강보험", Long.valueOf(9300), p.health);
    eq("명세서 장기요양", Long.valueOf(1220), p.longTermCare);
    eq("명세서 고용보험", Long.valueOf(2320), p.employment);
    eq("명세서 소득세", Long.valueOf(4000), p.incomeTax);
    eq("명세서 지방소득세", Long.valueOf(400), p.localTax);
    eq("명세서 공제 합계", Long.valueOf(29540), p.totalDeduction);
    eq("명세서 실수령액", Long.valueOf(283620), p.netPay);
    eq("명세서 공제 방식 추정 4대보험", PayRules.TAX_INSURANCE, p.taxMode);
    ok("명세서 hasAny & filledCount ≥ 14", p.hasAny() && p.filledCount() >= 14);
    String sm = DocumentParser.summary(p);
    ok("summary에 사업장명·시급·실수령액·문서종류", sm.contains("문서 종류: 급여명세서") && sm.contains("사업장명: ○○상회") && sm.contains("시급: 10,320원") && sm.contains("실수령액: 283,620원"));
    ok("shortLine 요약", DocumentParser.shortLine(p).contains("○○상회") && DocumentParser.shortLine(p).contains("시급 10,320원"));

    // ---- 근로계약서
    DocumentParser.Parsed c = DocumentParser.parse(CONTRACT_SAMPLE);
    eq("계약서 → docKind contract", DocumentParser.DOC_CONTRACT, c.docKind);
    eq("계약서 사업장명((주)행복카페)", "(주)행복카페", c.workplaceName);
    eq("계약서 시급", Long.valueOf(10320), c.hourlyWage);
    eq("계약서 시작 09:00", Integer.valueOf(540), c.startMin);
    eq("계약서 종료 15:00", Integer.valueOf(900), c.endMin);
    eq("계약서 휴게 30분", Integer.valueOf(30), c.breakMinutes);
    ok("계약서 근무요일 월~금", c.workDays != null && c.workDays.length == 5 && c.workDays[0] == 1 && c.workDays[4] == 5);
    eq("계약서 요일 라벨", "월,화,수,목,금", c.daysLabel());
    eq("계약서 시간 라벨", "09:00~15:00", c.timeLabel());
    eq("계약서 지급일 10", Integer.valueOf(10), c.payDay);
    eq("계약서 정산 시작일 1", Integer.valueOf(1), c.payStartDay);
    eq("계약서 5인 이상 true", Boolean.TRUE, c.fivePlus);
    eq("계약서 공제 방식 없음 추정(null)", null, c.taxMode);
    ok("계약서 hasAny", c.hasAny());
    ok("계약서에는 월급·실수령액 없음(추측 안 함)", c.monthlyWage == null && c.netPay == null && c.monthlyWage == null);

    // applyToWorkplace: 문서에 있던 값만 반영
    Workplace w = new Workplace("w1", "기존 가게", 2, 10000);
    w.weeklyAllowance = false;
    w.taxMode = PayRules.TAX_FREELANCE;
    w.breakMinutes = 15;
    w.mealAllowance = 3000;
    List<String> changed = DocumentParser.applyToWorkplace(c, w);
    eq("계약서 반영: 이름", "(주)행복카페", w.name);
    eq("계약서 반영: 시급", 10320L, w.hourlyWage);
    eq("계약서 반영: 휴게 30분", 30, w.breakMinutes);
    eq("계약서 반영: 5인 이상", Boolean.TRUE, Boolean.valueOf(w.fivePlus));
    eq("계약서 반영: 정산 시작일 1", 1, w.payStartDay);
    eq("문서에 없는 주휴 설정은 유지(false)", Boolean.FALSE, Boolean.valueOf(w.weeklyAllowance));
    eq("문서에 없는 공제 방식은 유지(freelance)", PayRules.TAX_FREELANCE, w.taxMode);
    eq("문서에 없는 식대는 유지(3000)", 3000L, w.mealAllowance);
    ok("changed 목록에 근무지 이름·시급·휴게시간 포함", changed.contains("근무지 이름") && changed.contains("시급") && changed.contains("휴게시간"));
    ok("changed 목록에 세금·공제 방식 없음", !changed.contains("세금·공제 방식"));

    // 명세서 applyToWorkplace: 공제 방식(4대보험)·식대 반영
    Workplace w2 = new Workplace("w2", "x", 0, 10000);
    DocumentParser.applyToWorkplace(p, w2);
    eq("명세서 반영: 이름", "○○상회", w2.name);
    eq("명세서 반영: 세금 4대보험", PayRules.TAX_INSURANCE, w2.taxMode);
    eq("명세서 반영: 식대 50,000", 50000L, w2.mealAllowance);

    // ---- 월급만 있는 문서 → 시급 역산 + 사실 표시
    DocumentParser.Parsed derived = DocumentParser.parse("근로계약서\n월급: 2,156,880원\n근무시간: 09:00~18:00 (휴게 1시간)\n");
    ok("월급만 있으면 시급 역산 10,320원", derived.hourlyWage != null && derived.hourlyWage == 10320L && derived.hourlyDerivedFromMonthly);
    eq("월급 파싱", Long.valueOf(2156880), derived.monthlyWage);
    ok("역산 사실을 notes에 남김", derived.notes.size() == 1 && derived.notes.get(0).contains("역산"));
    eq("휴게 1시간 → 60분", Integer.valueOf(60), derived.breakMinutes);
    eq("09:00~18:00", "540/1080", derived.startMin + "/" + derived.endMin);

    // ---- 3.3% 문서 + 야간 시간 + 요일 범위
    DocumentParser.Parsed f = DocumentParser.parse("알바 계약\n시급 10,700원\n시간: 22:00 - 02:00\n근무요일: 월~금\n세금: 3.3% 원천징수\n5인 미만 사업장\n");
    eq("3.3% → freelance", PayRules.TAX_FREELANCE, f.taxMode);
    eq("야간 22:00~02:00 시작", Integer.valueOf(1320), f.startMin);
    eq("야간 22:00~02:00 익일 종료", Integer.valueOf(1560), f.endMin);
    eq("요일 범위 월~금", "월,화,수,목,금", f.daysLabel());
    eq("5인 미만 → false", Boolean.FALSE, f.fivePlus);
    eq("시급 10,700", Long.valueOf(10700), f.hourlyWage);

    // ---- "입니다" 서술형 시간 & 요일 (월~토)
    DocumentParser.Parsed k = DocumentParser.parse("근로계약서\n시급은 10,320원입니다.\n근무시간은 오전 9시부터 오후 6시까지입니다.\n근무요일: 월·화·수·목·금·토\n휴게시간은 1시간 30분입니다.\n");
    eq("오전 9시~오후 6시", "540/1080", k.startMin + "/" + k.endMin);
    eq("요일 6개 (월~토)", "월,화,수,목,금,토", k.daysLabel());
    eq("휴게 1시간 30분 = 90분", Integer.valueOf(90), k.breakMinutes);
    eq("시급 10,320 (원 표시)", Long.valueOf(10320), k.hourlyWage);

    // ---- 잡음만 있는 글이나 비율은 금액으로 오인하지 않는다
    DocumentParser.Parsed empty = DocumentParser.parse("안녕하세요 오늘 날씨가 좋네요.");
    ok("라벨 없는 글 → hasAny false", !empty.hasAny() && empty.docKind == DocumentParser.DOC_UNKNOWN);
    ok("null 입력 안전", !DocumentParser.parse(null).hasAny());
    DocumentParser.Parsed rate = DocumentParser.parse("국민연금 4.75% 건강보험 3.595% 장기요양 13.14% 고용보험 0.9%\n시급 10,320원");
    ok("요율 %는 금액으로 잡히지 않음", rate.pension == null && rate.health == null && rate.longTermCare == null && rate.employment == null);
    eq("요율 문서에서 시급만 읽음", Long.valueOf(10320), rate.hourlyWage);
    ok("요율 %는 공제 방식 추정에 쓰지 않음(4대보험 금액 없음)", rate.taxMode == null);

    // ---- 0원/공란 라벨은 0으로 읽되, 문서에 없으면 null
    DocumentParser.Parsed zero = DocumentParser.parse("급여명세서\n야간근로수당: 0원\n휴일근로수당: 0원\n시급: 10,320원");
    eq("야간수당 0원 파싱", Long.valueOf(0), zero.nightPay);
    eq("휴일수당 0원 파싱", Long.valueOf(0), zero.holidayPay);
    eq("문서에 없는 연장수당은 null", null, zero.overtimePay);
    eq("문서에 없는 실수령액은 null", null, zero.netPay);
  }

  // ---------------------------------------------------------------- J2. v0.0.2 regression

  private static void v002FeaturesAndBugs() {
    // ---- 주휴수당: 정산 시작일 경계에서 잘린 주도 월~일 전체로 판정, 일요일 속한 기간에만 1회
    LocalDate[] dec = PayCycle.calendarMonth(2026, 12);
    List<PayCycle.Week> calWeeks = PayCycle.allowanceWeeksIn(dec[0], dec[1]);
    eq("12월 달력의 주휴 주차 4개(일요일이 12월인 주)", 4, calWeeks.size());
    eq("첫 주는 11/30~12/6 온전한 주", "2026-11-30~2026-12-06", calWeeks.get(0).start + "~" + calWeeks.get(0).end);
    eq("마지막 주는 12/21~12/27", "2026-12-21~2026-12-27", calWeeks.get(3).start + "~" + calWeeks.get(3).end);
    LocalDate[] dec25 = PayCycle.rangeFor(2026, 12, 25);
    List<PayCycle.Week> shifted = PayCycle.allowanceWeeksIn(dec25[0], dec25[1]);
    eq("12/25~1/24 정산 기간의 주휴 주차 5개", 5, shifted.size());
    eq("첫 주에 12/21~12/24(기간 밖) 포함", "2026-12-21", shifted.get(0).start.toString());
    eq("마지막 주는 1/18~1/24", "2027-01-24", shifted.get(4).end.toString());
    LocalDate[] feb28 = PayCycle.rangeFor(2027, 2, 28); // 2027-02-28 ~ 2027-03-27
    eq("정산 시작일 28일(2월) → 2/28~3/27", "2027-02-28 ~ 2027-03-27", PayCycle.rangeLabel(feb28[0], feb28[1]));
    eq("정산 시작일 28일 주휴 주차: 2/22~2/28(일요일 2/28 포함)부터", "2027-02-22", PayCycle.allowanceWeeksIn(feb28[0], feb28[1]).get(0).start.toString());
    ok("월요일 하루짜리 기간은 속한 주 일요일이 밖이라 주휴 주차 0", PayCycle.allowanceWeeksIn(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)).isEmpty());
    eq("일요일 하루 기간은 그 주(월~일) 포함", "2026-12-21", PayCycle.allowanceWeeksIn(LocalDate.of(2026, 12, 27), LocalDate.of(2026, 12, 28)).get(0).start.toString());

    Workplace w = baseWorkplace("w", "카페", 10320);
    LocalDate mon = LocalDate.of(2026, 12, 21);
    List<Shift> splitWeek = new ArrayList<>();
    for (int i = 0; i < 5; i++) splitWeek.add(weekShift("s" + i, "w", mon, i, 4)); // 월~금 20h, 금=12/25
    PayCalculator.Result rSplit = PayCalculator.calculate(list(w), splitWeek, dec25[0], dec25[1]);
    eq("12/25~1/24 기간 안 근무는 금요일 4h만 → 기본급 41,280원", 41280L, rSplit.basePay);
    eq("정산 기간 밖 월~목을 포함한 20h로 주휴 41,280원", 41280L, rSplit.weeklyAllowance);
    eq("첫 주차 표는 월~일 전체 20h", 1200, rSplit.weeks.get(0).minutes);
    eq("첫 주차 표 행도 전체 20h", 1200, rSplit.weeks.get(0).rows.get(0).minutes);
    LocalDate[] prev25 = PayCycle.rangeFor(2026, 11, 25); // 11/25~12/24, 일요일 12/27은 밖
    PayCalculator.Result rPrev = PayCalculator.calculate(list(w), splitWeek, prev25[0], prev25[1]);
    eq("이전 정산 기간(11/25~12/24)에는 같은 주 주휴 없음(중복 없음)", 0L, rPrev.weeklyAllowance);
    eq("이전 기간 기본급은 월~목 16h=165,120원", 165120L, rPrev.basePay);

    // 달을 넘긴 주(12/28~1/3): 12월 정산에는 없고, 일요일(1/3)이 속한 1월 정산에만 한 번
    LocalDate crossMon = LocalDate.of(2026, 12, 28);
    List<Shift> newYearWeek = new ArrayList<>();
    for (int i = 0; i < 5; i++) newYearWeek.add(weekShift("ny" + i, "w", crossMon, i, 4)); // 월~금(1/1 포함) 20h
    LocalDate[] jan = PayCycle.calendarMonth(2027, 1);
    PayCalculator.Result rDecEnd = PayCalculator.calculate(list(w), newYearWeek, dec[0], dec[1]);
    PayCalculator.Result rJanStart = PayCalculator.calculate(list(w), newYearWeek, jan[0], jan[1]);
    ok("12월 기간: 12/28~31 근무 기본급 4일 165,120원, 주휴는 0(일요일 1/3은 1월)", rDecEnd.basePay == 165120L && rDecEnd.weeklyAllowance == 0L);
    eq("1월 기간: 기간 안 근무는 1/1 4h 기본급 41,280원", 41280L, rJanStart.basePay);
    eq("1월 기간: 월~일 전체 20h로 주휴 41,280원 한 번", 41280L, rJanStart.weeklyAllowance);
    eq("1월 첫 주차 표는 12/28~1/3 전체 20h", 1200, rJanStart.weeks.get(0).minutes);

    // 기간 밖 결근도 그 주 개근을 깨뜨린다
    List<Shift> absentOut = new ArrayList<>();
    for (Shift s : splitWeek) absentOut.add(s.copy());
    absentOut.get(1).absent = true; // 12/22 화요일(기간 밖)
    PayCalculator.Result rAbsentOut = PayCalculator.calculate(list(w), absentOut, dec25[0], dec25[1]);
    ok("정산 기간 밖 결근도 그 주 주휴 자격을 깨뜨림", rAbsentOut.weeklyAllowance == 0L && !rAbsentOut.weeks.get(0).fullAttendance && rAbsentOut.weeks.get(0).rows.get(0).absentCount == 1);

    // 결근 후 다음 주 회복
    LocalDate recoveryMon = LocalDate.of(2026, 12, 7);
    List<Shift> recovery = new ArrayList<>();
    for (int i = 0; i < 5; i++) recovery.add(weekShift("r1-" + i, "w", recoveryMon, i, 4));
    recovery.get(2).absent = true;
    for (int i = 0; i < 5; i++) recovery.add(weekShift("r2-" + i, "w", recoveryMon.plusWeeks(1), i, 4));
    PayCalculator.Result rRecovery = PayCalculator.calculate(list(w), recovery, recoveryMon, recoveryMon.plusWeeks(2));
    eq("결근 주 다음 주 회복: 주차 2개", 2, rRecovery.weeks.size());
    eq("결근 주 주휴 0", 0L, rRecovery.weeks.get(0).rows.get(0).allowance);
    eq("다음 주 20h 개근 → 주휴 41,280원", 41280L, rRecovery.weeks.get(1).rows.get(0).allowance);
    ok("다음 주 개근 표시", rRecovery.weeks.get(0).fullAttendance == false && rRecovery.weeks.get(1).fullAttendance == true);
    eq("결근 후 회복 주 합계 세전 247,680원(16h+주휴 없음+20h+주휴)", 165120L + 206400L + 41280L, rRecovery.gross);
    Workplace wMinus = baseWorkplace("wm", "5인 미만", 10320);
    wMinus.fivePlus = false;
    List<Shift> sixteen = new ArrayList<>();
    for (Shift s : splitWeek.subList(1, 5)) { // 화~금 16h, 월요일 근무 없음
      Shift c = s.copy();
      c.workplaceId = "wm";
      sixteen.add(c);
    }
    PayCalculator.Result rMinus20 = PayCalculator.calculate(list(wMinus), sixteen, LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 29));
    ok("5인 미만 15h 이상도 주휴 적용(16h)", rMinus20.weeklyAllowance == 33024L); // 960 × 10,320 ÷ 300 = 33,024

    // ---- 주 40시간 초과 연장도 온전한 주로 판정(기간 밖 날 포함), 일요일 속한 기간에 1회
    Workplace plus = baseWorkplace("wp", "5인", 10320);
    plus.fivePlus = true;
    LocalDate wkMon = LocalDate.of(2026, 3, 23); // 월요일
    List<Shift> otWeek = new ArrayList<>();
    for (int i = 0; i < 5; i++) otWeek.add(weekShift("o" + i, "wp", wkMon, i, 8)); // 월~금 40h
    otWeek.add(weekShift("os", "wp", wkMon, 5, 4)); // 토 4h → 44h
    LocalDate[] mar25 = PayCycle.rangeFor(2026, 3, 25); // 3/25~4/24
    PayCalculator.Result rOtSplit = PayCalculator.calculate(list(plus), otWeek, mar25[0], mar25[1]);
    eq("3/25~4/24 기간 근무는 수~토 28h", 1680, rOtSplit.minutes);
    eq("기간 안 기본급 28h=288,960원", 288960L, rOtSplit.basePay);
    eq("기간 밖 월·화를 포함한 44h 주 → 주 40h 초과 4h 연장", 240, rOtSplit.overtimeMinutes);
    eq("주 40h 초과 연장 가산 20,640원", 20640L, rOtSplit.overtimeExtra);
    eq("44h 주 주휴 82,560원", 82560L, rOtSplit.weeklyAllowance);
    eq("첫 주차 표 44h", 2640, rOtSplit.weeks.get(0).minutes);
    LocalDate[] prevMar = PayCycle.rangeFor(2026, 2, 25); // 2/25~3/24
    PayCalculator.Result rOtPrev = PayCalculator.calculate(list(plus), otWeek, prevMar[0], prevMar[1]);
    ok("이전 기간에는 같은 주 연장 가산·주휴 없음", rOtPrev.overtimeMinutes == 0 && rOtPrev.overtimeExtra == 0L && rOtPrev.weeklyAllowance == 0L);

    // ---- 2027년 대체공휴일·야간·8h 초과·연장 중첩
    LocalDate subHol = LocalDate.of(2027, 2, 9); // 설날 대체공휴일(화)
    Shift hol11 = new Shift("h27", "w27", subHol.toString(), 9 * 60, 21 * 60, 60); // 11h
    Workplace w27 = baseWorkplace("w27", "2027가게", 10700);
    w27.fivePlus = true;
    PayCalculator.Result r27 = PayCalculator.calculate(list(w27), one(hol11), subHol, subHol.plusDays(1));
    eq("2027-02-09 대체공휴일 11h → 휴일 8h 이내 480분", 480, r27.holidayMinutes);
    eq("2027-02-09 11h → 8h 초과 180분", 180, r27.holidayOverMinutes);
    eq("2027-02-09 11h → 기본급 117,700원", 117700L, r27.basePay);
    eq("2027-02-09 11h → 휴일 가산 74,900원(480×0.5 + 180×1.0, 시급 10,700)", 74900L, r27.holidayExtra);
    eq("2027-02-09 11h → 세전 192,600원", 192600L, r27.gross);
    eq("2027 휴일 11h는 별도 연장 가산 없음", 0, r27.overtimeMinutes);
    Workplace w27minus = baseWorkplace("w27m", "5인 미만", 10700);
    Shift hol11m = hol11.copy();
    hol11m.workplaceId = "w27m";
    PayCalculator.Result r27m = PayCalculator.calculate(list(w27minus), one(hol11m), subHol, subHol.plusDays(1));
    eq("2027 휴일 5인 미만 → 기본급만 117,700원", 117700L, r27m.gross);

    // 2026 성탄절 18:00~익일 06:00 (12h, 휴게 0) → 휴일 1.5/2.0 + 야간 중첩
    LocalDate xmas = LocalDate.of(2026, 12, 25);
    Shift holNight12 = new Shift("hn12", "wx", xmas.toString(), 18 * 60, 30 * 60, 0);
    Workplace wx = baseWorkplace("wx", "성탄가게", 10320);
    wx.fivePlus = true;
    PayCalculator.Result rHn12 = PayCalculator.calculate(list(wx), one(holNight12), xmas, xmas.plusDays(1));
    eq("휴일 18~06 12h → 기본급 123,840원", 123840L, rHn12.basePay);
    eq("휴일 18~06 12h → 휴일 가산 82,560원(8h×0.5 + 4h×1.0)", 82560L, rHn12.holidayExtra);
    eq("휴일 18~06 12h → 야간 480분·가산 41,280원", "480/41280", rHn12.nightMinutes + "/" + rHn12.nightExtra);
    eq("휴일 18~06 12h → 세전 247,680원", 247680L, rHn12.gross);
    eq("휴일 12h는 주 40h 연장에서 제외", 0, rHn12.overtimeMinutes);

    // 평일 18~06 12h → 1일 8h 초과 + 야간 중첩
    LocalDate tue = LocalDate.of(2026, 12, 8);
    Shift plainNight12 = new Shift("pn12", "wx", tue.toString(), 18 * 60, 30 * 60, 0);
    PayCalculator.Result rPn12 = PayCalculator.calculate(list(wx), one(plainNight12), tue, tue.plusDays(1));
    eq("평일 18~06 12h → 1일 8h 초과 240분", 240, rPn12.overtimeMinutes);
    eq("평일 18~06 12h → 연장 가산 20,640원 + 야간 41,280원", "20640/41280", rPn12.overtimeExtra + "/" + rPn12.nightExtra);
    eq("평일 18~06 12h → 세전 185,760원", 185760L, rPn12.gross);
    Shift plainMinus = plainNight12.copy();
    plainMinus.workplaceId = "w";
    eq("평일 12h (5인 미만) → 가산 없음 123,840원", 123840L, PayCalculator.calculate(list(w), one(plainMinus), tue, tue.plusDays(1)).gross);

    // 같은 날 두 타임(09~15 + 17~23) → 1일 합산 12h, 8h 초과 4h, 야간 1h
    Shift partA = new Shift("pa", "wx", tue.toString(), 9 * 60, 15 * 60, 0);
    Shift partB = new Shift("pb", "wx", tue.toString(), 17 * 60, 23 * 60, 0);
    List<Shift> twoShifts = new ArrayList<>();
    twoShifts.add(partA);
    twoShifts.add(partB);
    PayCalculator.Result rTwoShifts = PayCalculator.calculate(list(wx), twoShifts, tue, tue.plusDays(1));
    eq("같은 날 두 타임 합산 12h → 연장 240분", 240, rTwoShifts.overtimeMinutes);
    eq("같은 날 두 타임 → 야간 60분", 60, rTwoShifts.nightMinutes);
    eq("같은 날 두 타임 → 세전 149,640원", 149640L, rTwoShifts.gross);

    // ---- 반올림 기준: 기본급·주휴 원 단위 반올림, 공제 10원 미만 버림
    eq("weeklyAllowanceFor(901분, 10,700) = 32,136원(원 단위 반올림)", 32136L, PayCalculator.weeklyAllowanceFor(901, 10700));
    eq("weeklyAllowanceFor(901분, 10,320) = 30,994원", 30994L, PayCalculator.weeklyAllowanceFor(901, 10320));
    eq("weeklyAllowanceFor(900분, 10,700) = 32,100원", 32100L, PayCalculator.weeklyAllowanceFor(900, 10700));
    Shift oneMin = new Shift("m1", "wm", tue.toString(), 9 * 60, 9 * 60 + 1, 0);
    PayCalculator.Result rMin1 = PayCalculator.calculate(list(baseWorkplace("wm", "분", 10700)), one(oneMin), tue, tue.plusDays(1));
    eq("1분 × 10,700원 = 178.33 → 기본급 178원(반올림)", 178L, rMin1.basePay);

    // ---- 해를 넘는 정산 기간: 2026·2027 최저시급 둘 다 표시
    LocalDate[] cross = PayCycle.rangeFor(2026, 12, 25);
    String crossNotice = PayRules.crossYearMinWageNotice(cross[0], cross[1]);
    ok("12/25~1/24 → 2026·2027 두 해 최저시급 안내", crossNotice != null && crossNotice.contains("2026·2027")
        && crossNotice.contains("2026년 최저시급 10,320원") && crossNotice.contains("2027년 최저시급 10,700원"));
    ok("한 해 안 기간은 해 넘김 안내 없음", PayRules.crossYearMinWageNotice(dec[0], dec[1]) == null);
    List<Shift> yrShifts = new ArrayList<>();
    yrShifts.add(new Shift("y1", "wcross", "2026-12-26", 9 * 60, 15 * 60, 0));
    yrShifts.add(new Shift("y2", "wcross", "2027-01-05", 9 * 60, 15 * 60, 0));
    Workplace wc = baseWorkplace("wcross", "연말가게", 10700);
    PayCalculator.Result rCross = PayCalculator.calculate(list(wc), yrShifts, cross[0], cross[1]);
    ok("해 넘김 결과에 안내 필드 설정, 최저임금 경고는 없음", rCross.minWageSpanNotice != null && rCross.minWageSpanNotice.contains("10,320")
        && rCross.minWageSpanNotice.contains("10,700") && rCross.warnings.isEmpty());
    wc.hourlyWage = 10320;
    PayCalculator.Result rCrossLow = PayCalculator.calculate(list(wc), yrShifts, cross[0], cross[1]);
    boolean yearWarn = false;
    for (String msg : rCrossLow.warnings) if (msg.contains("2027년 최저시급 10,700원")) yearWarn = true;
    ok("시급 10,320 + 2027 근무 → 2027 최저임금 경고 유지", yearWarn && rCrossLow.minWageSpanNotice != null);
    // 2027 신정(1/1) 6h
    LocalDate nyd27 = LocalDate.of(2027, 1, 1);
    Shift nyd = new Shift("ny", "w27", nyd27.toString(), 9 * 60, 15 * 60, 0);
    PayCalculator.Result rNyd = PayCalculator.calculate(list(w27), one(nyd), nyd27, nyd27.plusDays(1));
    eq("2027-01-01 신정 6h → 휴일 가산 32,100원(10,700 기준)", 32100L, rNyd.holidayExtra);
    eq("2027-01-01 신정 6h → 세전 96,300원", 96300L, rNyd.gross);

    // ---- 급여 지급일 D-day + 지난달 대비 배지
    LocalDate today = LocalDate.of(2026, 12, 26);
    PaydayCountdown pd10 = PaydayCountdown.forPayDay("w", "○○카페", 10, today);
    ok("급여일 10일 → 다음 달 1/10, D-15", pd10 != null && pd10.target.equals(LocalDate.of(2027, 1, 10))
        && pd10.daysUntil == 15 && "D-15".equals(pd10.badgeLabel()));
    PaydayCountdown pdToday = PaydayCountdown.forPayDay("w", "○○카페", 26, today);
    eq("오늘이 급여일 → 지급일!", "지급일!", pdToday.badgeLabel());
    eq("급여일 25일이 지났으면 다음 달 1/25, D-30", "2027-01-25/D-30", PaydayCountdown.forPayDay("w", "x", 25, today).target + "/D-" + PaydayCountdown.forPayDay("w", "x", 25, today).daysUntil);
    PaydayCountdown pdClamp = PaydayCountdown.forPayDay("w", "x", 31, LocalDate.of(2027, 2, 10));
    eq("2월 급여일 31일 → 말일 2/28로 당김", "2027-02-28", pdClamp.target.toString());
    ok("급여일 0이면 배지 없음", PaydayCountdown.forPayDay("w", "x", 0, today) == null);
    Workplace p1 = baseWorkplace("p1", "가게1", 10320);
    p1.payDay = 10;
    Workplace p2 = baseWorkplace("p2", "가게2", 10320);
    p2.payDay = 1;
    PaydayCountdown nearest = PaydayCountdown.nearest(list(p1, p2), today);
    ok("가장 가까운 급여일 배지 선택(1/1 가게2 D-6)", nearest != null && nearest.workplaceId.equals("p2") && nearest.badgeLabel().equals("D-6"));

    eq("지난달 대비 +50,000원", "지난달 대비 +50,000원", MonthComparison.label(200000, 5, 250000));
    eq("지난달 대비 -50,000원", "지난달 대비 -50,000원", MonthComparison.label(250000, 5, 200000));
    eq("지난달 기록 없음", "지난달 기록 없음", MonthComparison.label(0, 0, 100000));
    eq("지난달과 같음", "지난달과 같음", MonthComparison.label(200000, 5, 200000));
    ok("MonthComparison.hasDelta", MonthComparison.hasDelta(1) && !MonthComparison.hasDelta(0));

    // ---- payDay 저장·복원
    PayData pd = new PayData();
    Workplace pw = new Workplace("w", "가게", 0, 10320);
    pw.payDay = 17;
    pd.workplaces.add(pw);
    String pdJson = PayStore.encode(pd);
    PayData pdBack = PayStore.decode(pdJson);
    ok("JSON payDay 왕복 17", pdJson.contains("\"payDay\":17") && pdBack.workplace("w").payDay == 17);
    PayData oldBackup = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"옛 가게\",\"hourlyWage\":10320}]}");
    eq("payDay 없는 예전 백업 → 0(미설정)", 0, oldBackup.workplace("w").payDay);
    eq("payDay normalize(99) = 31 / (-3) = 0", "31/0", PayCycle.normalizePayDay(99) + "/" + PayCycle.normalizePayDay(-3));

    // ---- 지난주 복사 + 요일 반복 등록
    PayData plan = new PayData();
    Workplace wa = baseWorkplace("wa", "카페", 10320);
    wa.breakMinutes = 15;
    Workplace wb = baseWorkplace("wb", "편의점", 10320);
    plan.workplaces.add(wa);
    plan.workplaces.add(wb);
    Shift src1 = new Shift("src1", "wa", "2026-12-18", 9 * 60, 15 * 60, 30);
    src1.memo = "금요 오픈";
    Shift src2 = new Shift("src2", "wb", "2026-12-18", 17 * 60, 23 * 60, 0);
    src2.absent = true;
    plan.shifts.add(src1);
    plan.shifts.add(src2);
    int copied = ShiftPlanner.copySameWeekdayLastWeek(plan, LocalDate.of(2026, 12, 25));
    eq("지난주 같은 요일(12/18→12/25) 2건 복사", 2, copied);
    boolean hasCopiedA = false, hasCopiedB = false;
    for (Shift s : plan.shifts) {
      if ("2026-12-25".equals(s.date) && "wa".equals(s.workplaceId)) {
        hasCopiedA = s.startMin == 540 && s.endMin == 900 && s.breakMinutes == 30 && "금요 오픈".equals(s.memo) && !s.id.equals("src1");
      }
      if ("2026-12-25".equals(s.date) && "wb".equals(s.workplaceId)) {
        hasCopiedB = s.startMin == 1020 && s.endMin == 1380 && s.absent && !s.id.equals("src2");
      }
    }
    ok("복사된 근무는 새 id·같은 시간·휴게·메모·결근 유지", hasCopiedA && hasCopiedB);
    eq("같은 날 다시 복사하면 중복 0건", 0, ShiftPlanner.copySameWeekdayLastWeek(plan, LocalDate.of(2026, 12, 25)));
    eq("지난주 근무가 없는 날은 0건", 0, ShiftPlanner.copySameWeekdayLastWeek(plan, LocalDate.of(2026, 12, 19)));

    PayData repeat = new PayData();
    Workplace wr = baseWorkplace("wr", "빵집", 10320);
    wr.breakMinutes = 30;
    repeat.workplaces.add(wr);
    ShiftTemplate tpl = new ShiftTemplate("tpl1", "오픈", "", 9 * 60, 15 * 60, 0);
    boolean[] monFri = {true, true, true, true, true, false, false};
    int filled = ShiftPlanner.fillTemplate(repeat, tpl, LocalDate.of(2026, 12, 26), monFri, 2, "wr"); // 토요일 기준 → 12/21 주부터
    eq("월~금 템플릿 2주 → 10건", 10, filled);
    boolean monStart = false, nextFri = false, breakApplied = true;
    for (Shift s : repeat.shifts) {
      if ("2026-12-21".equals(s.date) && s.startMin == 540 && s.endMin == 900 && "wr".equals(s.workplaceId)) monStart = true;
      if ("2027-01-01".equals(s.date) && s.startMin == 540) nextFri = true; // 2주차 금요일
      if (s.breakMinutes != 30 && s.breakMinutes != 0) breakApplied = false;
    }
    ok("기준 날짜(토)가 속한 주 월요일 12/21부터 채움", monStart);
    ok("2주차 금요일 2027-01-01 포함", nextFri);
    ok("템플릿 휴게 0이면 근무지 기본 휴게 30분 적용", breakApplied);
    eq("같은 반복 다시 등록하면 중복 0건", 0, ShiftPlanner.fillTemplate(repeat, tpl, LocalDate.of(2026, 12, 26), monFri, 2, "wr"));
    eq("요일 미선택이면 0건", 0, ShiftPlanner.fillTemplate(repeat, tpl, LocalDate.of(2026, 12, 26), new boolean[7], 1, "wr"));
    eq("월·수만 1주 → 새 주(2027-01-04 월부터) 2건", 2, ShiftPlanner.fillTemplate(repeat, tpl, LocalDate.of(2027, 1, 9), new boolean[]{true, false, true, false, false, false, false}, 1, "wr"));

    // ---- DocumentParser: OCR 오인·공백·원 없음·탭·줄바꿈·2027 계약서
    DocumentParser.Parsed messy = DocumentParser.parse(
        "급여 명세서\n사업장명 : OO카페\n시급 : 1O, 320 원\n기본급: 206, 400원\n국민연금: 12, 300원\n실수령액: 283, 620원\n");
    eq("OCR O→0 + 콤마 뒤 공백: 시급 10,320", Long.valueOf(10320), messy.hourlyWage);
    eq("OCR 콤마 공백: 기본급 206,400", Long.valueOf(206400), messy.basePay);
    eq("OCR 콤마 공백: 국민연금 12,300", Long.valueOf(12300), messy.pension);
    eq("OCR 콤마 공백: 실수령액 283,620", Long.valueOf(283620), messy.netPay);
    eq("OCR 사업장명 OO카페 유지", "OO카페", messy.workplaceName);
    DocumentParser.Parsed ocrL = DocumentParser.parse("급여명세서\n시급: l0,700원\n연장수당: 1O7OO원\n");
    eq("OCR l→1: 시급 10,700", Long.valueOf(10700), ocrL.hourlyWage);
    eq("OCR O→0(원 앞): 연장수당 10,700", Long.valueOf(10700), ocrL.overtimePay);
    DocumentParser.Parsed noWon = DocumentParser.parse("근로계약서\n시급\t10700\n근무시간\t09:00\t~\t15:00\n근무요일: 월~금 09:00~15:00\n");
    eq("원 없음 + 탭: 시급 10,700", Long.valueOf(10700), noWon.hourlyWage);
    eq("탭 시간 09:00~15:00", "540/900", noWon.startMin + "/" + noWon.endMin);
    eq("한 줄에 요일+시간: 월~금", "월,화,수,목,금", noWon.daysLabel());
    DocumentParser.Parsed multi = DocumentParser.parse("근로계약서\n시급\n10,700원\n");
    eq("줄바꿈 뒤 시급 10,700", Long.valueOf(10700), multi.hourlyWage);
    DocumentParser.Parsed contract27 = DocumentParser.parse(
        "2027년 표준 근로계약서\n사업장명: 미래카페\n2027년 최저시급은 10,700원입니다.\n시급: 11,000원\n"
        + "근무시간: 09:00~15:00\n근무요일: 월~금\n휴게시간: 30분\n정산 기간: 매월 25일 ~ 다음 달 24일\n급여 지급일: 매월 10일\n");
    eq("2027 계약서: 최저시급 안내 문구는 시급으로 읽지 않음", Long.valueOf(11000), contract27.hourlyWage);
    eq("정산 기간 문장에서 정산 시작일 25일", Integer.valueOf(25), contract27.payStartDay);
    eq("2027 계약서 지급일 10일", Integer.valueOf(10), contract27.payDay);
    eq("2027 계약서 사업장명", "미래카페", contract27.workplaceName);
    Workplace applyW = new Workplace("w9", "x", 0, 10000);
    DocumentParser.applyToWorkplace(contract27, applyW);
    eq("applyToWorkplace payDay 10 반영", 10, applyW.payDay);
    eq("applyToWorkplace payStartDay 25 반영", 25, applyW.payStartDay);

    // ---- 클립보드 문서 감지 + 한 줄 요약
    ok("명세서 클립보드 → 문서 후보", ScanIntake.looksLikeDocument(PAYSLIP_SAMPLE));
    ok("계약서 클립보드 → 문서 후보", ScanIntake.looksLikeDocument(CONTRACT_SAMPLE));
    ok("인사말은 문서 후보 아님", !ScanIntake.looksLikeDocument("안녕하세요 오늘 날씨가 정말 좋네요"));
    ok("항목 1개만 복사한 글은 후보 아님", !ScanIntake.looksLikeDocument("시급: 10,320원"));
    ok("null/빈 클립보드 안전", !ScanIntake.looksLikeDocument(null) && !ScanIntake.looksLikeDocument("   "));
    eq("snippet 공백 접기", "가나 다라…", ScanIntake.snippet("가나\n\n다라  마바", 6));
    ok("documentSummary 핵심값 포함", ScanIntake.documentSummary(PAYSLIP_SAMPLE).contains("○○상회"));

    // ---- 360dp 휴대폰 vs 800dp 태블릿 달력 칸 여유
    float cell360 = NarrowLayout.calendarCellWidthDp(360);
    float cell800 = NarrowLayout.calendarCellWidthDp(800);
    ok("360dp 달력 칸 ≥ 44dp", cell360 >= 44f && cell360 < 48f);
    ok("800dp 태블릿 달력 칸 ≈99.4dp(720dp 캡, 360dp의 2배 이상)", cell800 >= 99f && cell800 > cell360 * 2f);
    ok("360dp 칸 글자 예산 ≥ 36dp(8sp '12.5h' 약 23dp 수용)", NarrowLayout.calendarChipTextWidthDp(360) >= 36f);
    ok("800dp 칸 글자 예산 > 360dp의 2배", NarrowLayout.calendarChipTextWidthDp(800) > NarrowLayout.calendarChipTextWidthDp(360) * 2f);
    ok("360dp 오늘 원 24dp ≤ 칸 44dp", NarrowLayout.calendarDayCircleDp(360) == 24 && NarrowLayout.calendarDayCircleDp(360) <= cell360);
    ok("360dp 공휴일 최대폭 42dp ≤ 칸 내용폭", NarrowLayout.calendarHolidayMaxWidthDp(360) <= NarrowLayout.calendarCellContentWidthDp(360));
    ok("달력 칸 글자 크기: 360dp 8sp / 800dp 9.5sp", NarrowLayout.calendarChipTextSp(360) == 8f && NarrowLayout.calendarChipTextSp(800) == 9.5f);

    // ---- 슬라이더 트랙 경계 · 소스 회귀 고정
    eq("GlassSliderTrack: 높이 0 → 두께 0", 0.0f, GlassSliderTrack.thickness(0f, 8f));
    eq("GlassSliderTrack: bounds 높이 0 → top 유지", 10.0f, GlassSliderTrack.top(10f, 0f, 8f));
    eq("GlassSliderTrack: level 0 → fill 없음(left)", 0.0f, GlassSliderTrack.fillRight(0f, 100f, 0, 26f, 8f));
    eq("GlassSliderTrack: 아주 작은 fill은 두께만큼 stub", 8.0f, GlassSliderTrack.fillRight(0f, 100f, 100, 26f, 8f));
    eq("GlassSliderTrack: 폭이 두께보다 좁으면 right에서 멈춤", 5.0f, GlassSliderTrack.fillRight(0f, 5f, 10000, 26f, 8f));
    eq("GlassSliderTrack: 폭 0 → left", 10.0f, GlassSliderTrack.fillRight(10f, 10f, 5000, 26f, 8f));

    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String calcSrc = read("src/dev/warage/paycal/PayCalculator.java");
    ok("근무지 수정→삭제: 부모 수정 창을 먼저 닫고 삭제 확인", mainSrc.contains("if (editorRef[0] != null) editorRef[0].dismiss();")
        && mainSrc.contains("main.post(() -> confirmDeleteWorkplace(existing));") && mainSrc.contains("이미 삭제된 근무지입니다"));
    ok("삭제된 근무지·근무 기록 저장 가드", mainSrc.contains("!data.workplaces.contains(existing)") && mainSrc.contains("!data.shifts.contains(existing)"));
    ok("근무지 삭제 시 진행 중 출퇴근 기록도 취소", mainSrc.contains("w.id.equals(clockInWorkplace())")
        && mainSrc.contains("remove(KEY_CLOCKIN_AT).remove(KEY_CLOCKIN_WORKPLACE)"));
    ok("PayCalculator: 온전한 주차 allowanceWeeksIn 사용", calcSrc.contains("PayCycle.allowanceWeeksIn") && calcSrc.contains("weeklyRelevant") && calcSrc.contains("minWageSpanNotice"));
    ok("MainActivity: 월 비교·급여일 D-day·반복 등록·지난주 복사 연결", mainSrc.contains("MonthComparison.label")
        && mainSrc.contains("PaydayCountdown.nearest") && mainSrc.contains("openWeeklyRepeatDialog") && mainSrc.contains("ShiftPlanner.copySameWeekdayLastWeek"));
    ok("MainActivity: 360dp 달력 압축 규칙 사용", mainSrc.contains("NarrowLayout.calendarCardPadDp") && mainSrc.contains("fit.dayCircleDp"));
  }

  // ---------------------------------------------------------------- J3. v0.0.3 features & bug regressions

  private static void v003FeaturesAndBugs() {
    // ---- 목표 급여 진행률
    GoalProgress g1 = GoalProgress.of(2_000_000, 1_350_000);
    ok("목표 있음", g1.hasGoal() && !g1.reached());
    eq("진행률 floor 67%", 67, g1.percent());
    eq("막대 67%", 67, g1.barPercent());
    eq("남은 금액 650,000원", 650000L, g1.remaining());
    eq("초과 금액 0", 0L, g1.exceeded());
    eq("목표 문구", "목표 2,000,000원 중 67% · 650,000원 남음", g1.label());
    ok("접근성 문구", g1.accessibilityLabel().contains("67%"));
    ok("막대 비율 ≈ 0.67", Math.abs(g1.barFraction() - 0.67f) < 0.001f);
    GoalProgress g2 = GoalProgress.of(1_000_000, 1_120_000);
    ok("목표 달성", g2.reached() && g2.percent() == 112 && g2.barPercent() == 100 && g2.exceeded() == 120000L && g2.remaining() == 0L);
    eq("달성 문구", "목표 1,000,000원 달성 (112%) · +120,000원", g2.label());
    GoalProgress g0 = GoalProgress.of(0, 500000);
    ok("목표 0 → 없음", !g0.hasGoal() && g0.barPercent() == 0 && g0.label().isEmpty() && g0.percent() == 0);
    eq("floor 33%", 33, GoalProgress.of(3, 1).percent());
    Workplace gw1 = baseWorkplace("g1", "카페", 10320);
    gw1.monthlyGoal = 2_000_000;
    Workplace gw2 = baseWorkplace("g2", "편의점", 10320);
    Workplace gw3 = baseWorkplace("g3", "식당", 10320);
    gw3.monthlyGoal = 1_500_000;
    List<Workplace> goals = list(gw1, gw2, gw3);
    eq("전체 목표 합 3,500,000", 3500000L, GoalProgress.totalGoal(goals, null));
    eq("빈 필터도 전체 합", 3500000L, GoalProgress.totalGoal(goals, ""));
    eq("근무지 필터 g1 → 2,000,000", 2000000L, GoalProgress.totalGoal(goals, "g1"));
    eq("목표 없는 근무지 필터 g2 → 0", 0L, GoalProgress.totalGoal(goals, "g2"));
    eq("null 목록 → 0", 0L, GoalProgress.totalGoal(null, null));

    // ---- 휴게시간 자동 제안 (근로기준법 제54조)
    eq("3시간 59분 → 휴게 0", 0, BreakRule.suggestBreakMinutes(239));
    eq("4시간 → 휴게 30", 30, BreakRule.suggestBreakMinutes(240));
    eq("7시간 59분 → 휴게 30", 30, BreakRule.suggestBreakMinutes(479));
    eq("8시간 → 휴게 60", 60, BreakRule.suggestBreakMinutes(480));
    eq("12시간 → 휴게 60", 60, BreakRule.suggestBreakMinutes(720));
    eq("0분 → 휴게 0", 0, BreakRule.suggestBreakMinutes(0));
    ok("8시간에 30분은 부족", BreakRule.isBelowMinimum(480, 30));
    ok("8시간에 60분은 충족", !BreakRule.isBelowMinimum(480, 60));
    ok("4시간에 30분은 충족", !BreakRule.isBelowMinimum(240, 30));
    ok("4시간에 0분은 부족", BreakRule.isBelowMinimum(240, 0));
    ok("3시간은 기준 없음 → 부족 아님", !BreakRule.isBelowMinimum(180, 0));
    ok("부족 안내 문구: 9시간·30분", BreakRule.hint(540, 30).contains("60분 이상") && BreakRule.hint(540, 30).contains("현재 30분"));
    ok("충족 안내 문구: 9시간·60분", BreakRule.hint(540, 60).contains("충족"));
    ok("4시간 미만 안내", BreakRule.hint(180, 0).contains("4시간 미만"));
    ok("시각 없음 안내", BreakRule.hint(0, 0).contains("시작·종료"));
    ok("경고는 부족할 때만", BreakRule.warning(480, 0) != null && BreakRule.warning(480, 60) == null);
    eq("제안 라벨", "9시간 → 휴게 60분", BreakRule.suggestionLabel(540));
    eq("제안 라벨 없음(3시간)", "", BreakRule.suggestionLabel(180));
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    ok("MainActivity: 휴게 도우미 연결", mainSrc.contains("attachBreakHelper(content, startEdit, endEdit, breakEdit)")
        && mainSrc.contains("BreakRule.suggestBreakMinutes") && mainSrc.contains("권장 휴게 ") && mainSrc.contains("BreakRule.warning(span, cur)"));

    // ---- 식대는 출근 "날짜"당 한 번 (스플릿 근무 버그 수정)
    Workplace wMeal = baseWorkplace("w", "가게", 10320);
    wMeal.mealAllowance = 5000;
    List<Shift> split = new ArrayList<>();
    split.add(new Shift("m1", "w", "2026-12-07", 9 * 60, 13 * 60, 0));
    split.add(new Shift("m2", "w", "2026-12-07", 17 * 60, 21 * 60, 0));
    split.add(new Shift("m3", "w", "2026-12-08", 9 * 60, 13 * 60, 0));
    PayCalculator.Result rMeal = PayCalculator.calculate(list(wMeal), split, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    eq("스플릿 근무 이틀(같은 날 2건 + 다음 날 1건) → 식대 2일분 10,000원", 10000L, rMeal.mealAllowance);
    eq("근무일수 2일", 2, rMeal.workedDays);
    eq("근무 건수 3건", 3, rMeal.shiftCount);
    PayCalculator.Result rMealOnly = PayCalculator.calculate(list(wMeal), split.subList(0, 2), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    eq("같은 날 2건만 있으면 식대 1일분 5,000원", 5000L, rMealOnly.mealAllowance);
    String calcSrc = read("src/dev/warage/paycal/PayCalculator.java");
    ok("PayCalculator: 식대는 t.workedDays 기준", calcSrc.contains("int mealDays = t.workedDays;"));
    // 같은 날 스플릿 근무 두 건을 모두 결근 처리해도 결근 차감은 1일분
    Workplace wAbs2 = baseWorkplace("w", "가게", 10320);
    wAbs2.absenceDeduct = 10000;
    List<Shift> twoAbsent = new ArrayList<>();
    Shift ab1 = new Shift("a1", "w", "2026-12-07", 9 * 60, 13 * 60, 0);
    Shift ab2 = new Shift("a2", "w", "2026-12-07", 17 * 60, 21 * 60, 0);
    ab1.absent = true;
    ab2.absent = true;
    twoAbsent.add(ab1);
    twoAbsent.add(ab2);
    PayCalculator.Result rAbs2 = PayCalculator.calculate(list(wAbs2), twoAbsent, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    eq("같은 날 결근 2건 → 결근 차감 1일분 10,000원", 10000L, rAbs2.absenceDeduct);
    eq("결근 일수 1일", 1, rAbs2.workplaces.get(0).absentDays);
    ok("PayCalculator: 결근 차감은 t.absentDays 기준", calcSrc.contains("* t.absentDays;"));

    // ---- 정산 경계·자정 넘김 야간·공휴일 표 정합성 감사 (v0.0.3)
    // 정산 시작일이 일요일(2026-06-07)인 기간: 그 주(6/1~6/7)의 일요일이 기간 첫날이므로 포함
    LocalDate[] jun7 = PayCycle.rangeFor(2026, 6, 7);
    eq("6월 7일 시작 기간 = 2026-06-07~2026-07-06", "2026-06-07 ~ 2026-07-06", PayCycle.rangeLabel(jun7[0], jun7[1]));
    List<PayCycle.Week> jw = PayCycle.allowanceWeeksIn(jun7[0], jun7[1]);
    eq("일요일 시작 기간: 첫 주 6/1~6/7 포함", "2026-06-01~2026-06-07", jw.get(0).start + "~" + jw.get(0).end);
    eq("일요일 시작 기간: 마지막 주 6/29~7/5 (7/6 월은 다음 기간)", "2026-06-29~2026-07-05", jw.get(jw.size() - 1).start + "~" + jw.get(jw.size() - 1).end);
    // 2월 말 시작(28일) — 평년 2월(2027-02-28 일요일 시작)과 3월 기간의 주가 겹치지 않는다
    LocalDate[] feb28 = PayCycle.rangeFor(2027, 2, 28);
    LocalDate[] mar28 = PayCycle.rangeFor(2027, 3, 28);
    eq("2월 28일 시작 기간 = 2027-02-28~2027-03-27", "2027-02-28 ~ 2027-03-27", PayCycle.rangeLabel(feb28[0], feb28[1]));
    List<PayCycle.Week> fw = PayCycle.allowanceWeeksIn(feb28[0], feb28[1]);
    List<PayCycle.Week> mw = PayCycle.allowanceWeeksIn(mar28[0], mar28[1]);
    Set<String> seen = new HashSet<>();
    boolean overlap = false;
    for (PayCycle.Week w : fw) if (!seen.add(w.start.toString())) overlap = true;
    for (PayCycle.Week w : mw) if (!seen.add(w.start.toString())) overlap = true;
    ok("인접 두 정산 기간의 온전한 주가 겹치지 않음", !overlap);
    ok("2월 28일 기간 첫 주는 2/22~2/28(일요일 2/28 포함)", (fw.get(0).start + "~" + fw.get(0).end).equals("2027-02-22~2027-02-28"));
    // 15시간 경계: 899분은 미달, 900분은 대상
    List<Shift> b899 = new ArrayList<>();
    b899.add(new Shift("b1", "w", "2026-12-07", 9 * 60, 9 * 60 + 480, 0));
    b899.add(new Shift("b2", "w", "2026-12-08", 9 * 60, 9 * 60 + 419, 0));
    PayCalculator.Result rb899 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), b899, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    eq("899분(14h59m) → 주휴 0", 0L, rb899.weeklyAllowance);
    b899.get(1).endMin = 9 * 60 + 420;
    PayCalculator.Result rb900 = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), b899, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    eq("900분(15h) → 주휴 30,960원", 30960L, rb900.weeklyAllowance);
    // 자정 넘김 야간 분리: 22:00~06:00(60분 휴게) → 근무 420 · 야간 420
    Workplace wNight = baseWorkplace("w", "가게", 10700);
    wNight.fivePlus = true;
    PayCalculator.Result rN1 = PayCalculator.calculate(list(wNight), java.util.Arrays.asList(new Shift("n1", "w", "2026-12-07", 22 * 60, 30 * 60, 60)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    eq("22:00~06:00 휴게 60 → 근무 420분", 420, rN1.minutes);
    eq("22:00~06:00 휴게 60 → 야간 420분", 420, rN1.nightMinutes);
    // 20:00~06:00(휴게 60) → 근무 540 · 야간 480(낮 2시간 제외)
    PayCalculator.Result rN2 = PayCalculator.calculate(list(wNight), java.util.Arrays.asList(new Shift("n2", "w", "2026-12-07", 20 * 60, 30 * 60, 60)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    eq("20:00~06:00 휴게 60 → 근무 540분", 540, rN2.minutes);
    eq("20:00~06:00 휴게 60 → 야간 480분 (22~06시만)", 480, rN2.nightMinutes);
    // 05:00~09:00 → 야간 60분(05~06시만)
    PayCalculator.Result rN3 = PayCalculator.calculate(list(wNight), java.util.Arrays.asList(new Shift("n3", "w", "2026-12-07", 5 * 60, 9 * 60, 0)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    eq("05:00~09:00 → 야간 60분", 60, rN3.nightMinutes);
    // 새벽 근무 경계: 00:00~06:00 → 야간 360분, 06:00~14:00 → 0분, 05:00~06:00 → 60분, 05:59~06:01 → 1분
    eq("nightOverlap 00:00~06:00 = 360", 360, Shift.nightOverlap(0, 360));
    eq("nightOverlap 06:00~14:00 = 0", 0, Shift.nightOverlap(360, 840));
    eq("nightOverlap 05:00~06:00 = 60", 60, Shift.nightOverlap(300, 360));
    eq("nightOverlap 05:59~06:01 = 1", 1, Shift.nightOverlap(359, 361));
    eq("nightOverlap 22:00~06:00 = 480", 480, Shift.nightOverlap(1320, 1800));
    eq("nightOverlap 00:00~24:00 = 480 (22~24 120 + 00~06 360)", 480, Shift.nightOverlap(0, 1440));
    PayCalculator.Result rN0 = PayCalculator.calculate(list(wNight), java.util.Arrays.asList(new Shift("n0", "w", "2026-12-07", 0, 6 * 60, 0)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    eq("00:00~06:00 근무 야간수당 360분 반영", 360, rN0.nightMinutes);
    eq("00:00~06:00 야간 가산 32,100원 (360분 × 10,700 × 0.5 / 60)", 32100L, rN0.nightExtra);
    String shiftSrc = read("src/dev/warage/paycal/Shift.java");
    ok("Shift.nightOverlap: 전날 야간 창(day = -1)부터", shiftSrc.contains("for (int day = -1; day <= 2; day++)"));
    // 18:00~06:00(휴게 60) → 근무 660 · 1일 8시간 초과 연장 180분
    PayCalculator.Result rN4 = PayCalculator.calculate(list(wNight), java.util.Arrays.asList(new Shift("n4", "w", "2026-12-07", 18 * 60, 30 * 60, 60)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    eq("18:00~06:00 휴게 60 → 근무 660분", 660, rN4.minutes);
    eq("18:00~06:00 → 1일 8h 초과 연장 180분(주 40h 초과 없음)", 180, rN4.overtimeMinutes);
    eq("18:00~06:00 → 야간 480분", 480, rN4.nightMinutes);
    // 공휴일 표 정합성: 중복 날짜 없음, 대체공휴일은 원 공휴일(basis)이 있고 같은 해에 존재
    Set<String> holidayDates = new HashSet<>();
    boolean dupHoliday = false;
    boolean basisOk = true;
    for (int hy = 2026; hy <= 2027; hy++) {
      for (Holiday.Day hd : Holiday.all(hy)) {
        if (!holidayDates.add(hd.date.toString())) dupHoliday = true;
        if (hd.isSubstitute()) {
          if (hd.basis.isEmpty()) basisOk = false;
          boolean found = false;
          for (Holiday.Day src : Holiday.all(hy)) {
            if (!src.isSubstitute() && src.name.equals(hd.basis)) found = true;
          }
          if (!found) basisOk = false;
        }
      }
    }
    ok("공휴일 표에 중복 날짜 없음(2026·2027)", !dupHoliday);
    ok("모든 대체공휴일에 같은 해 원 공휴일이 존재", basisOk);
    ok("공휴일 수 2026년 22 · 2027년 24 유지", Holiday.count(2026) == 22 && Holiday.count(2027) == 24);

    // ---- DocumentParser v0.0.3: 라벨 없는 요일·괄호 라벨·2일 목록·휴게 시간대·연도 붙은 지급일
    DocumentParser.Parsed unlabeled = DocumentParser.parse("근로계약서\n월~금 09:00~18:00 (휴게 1시간)\n시급: 10,700원");
    eq("라벨 없는 월~금 → 요일", "월,화,수,목,금", unlabeled.daysLabel());
    eq("(휴게 1시간) → 60분", Integer.valueOf(60), unlabeled.breakMinutes);
    eq("09:00~18:00", 540 + "/" + 1080, unlabeled.startMin + "/" + unlabeled.endMin);
    DocumentParser.Parsed paren = DocumentParser.parse("(근무요일) 월~금\n시급 10,700원");
    eq("(근무요일) 괄호 라벨", "월,화,수,목,금", paren.daysLabel());
    DocumentParser.Parsed twoDays = DocumentParser.parse("근무조건\n화,목 17:30~23:00\n시급 10,700원");
    eq("화,목 두 요일 목록", "화,목", twoDays.daysLabel());
    eq("화,목 시간 17:30~23:00", 1050 + "/" + 1380, twoDays.startMin + "/" + twoDays.endMin);
    DocumentParser.Parsed krDays = DocumentParser.parse("월요일, 화요일 09:00~15:00\n시급 10,700원");
    eq("월요일, 화요일", "월,화", krDays.daysLabel());
    DocumentParser.Parsed noComma = DocumentParser.parse("급여명세서\n사업장명: 카페\n시급 10700원\n근무시간 09:00~18:00");
    eq("쉼표 없는 시급 10700원", Long.valueOf(10700), noComma.hourlyWage);
    DocumentParser.Parsed dateRange = DocumentParser.parse("계약기간 2026년 12월~2027년 1월\n시급 10,700원");
    eq("날짜 범위(12월~1월)는 요일로 읽지 않음", null, dateRange.workDays);
    DocumentParser.Parsed dateRange2 = DocumentParser.parse("1월~3월 계약\n시급 10,700원");
    eq("1월~3월은 요일로 읽지 않음", null, dateRange2.workDays);
    DocumentParser.Parsed dotted = DocumentParser.parse("근로계약서\n계약기간: 2027.01.01 ~ 2027.12.31\n시급: 10,700원\n급여 지급일: 매월 10일");
    eq("2027.01.01 날짜 범위 속 시급 유지", Long.valueOf(10700), dotted.hourlyWage);
    eq("2027.01.01 문장의 지급일 10일", Integer.valueOf(10), dotted.payDay);
    DocumentParser.Parsed paydayFull = DocumentParser.parse("급여 지급일: 2027년 1월 10일\n시급 10,700원");
    eq("연·월 붙은 지급일 2027년 1월 10일 → 10일", Integer.valueOf(10), paydayFull.payDay);
    DocumentParser.Parsed breakRange = DocumentParser.parse("근무시간: 09:00~18:00\n휴게시간은 12:00~13:00입니다\n시급 10,700원");
    eq("휴게 시간대 12:00~13:00 → 60분", Integer.valueOf(60), breakRange.breakMinutes);
    eq("휴게 시간대를 근무 시간으로 오인하지 않음", 540 + "/" + 1080, breakRange.startMin + "/" + breakRange.endMin);
    DocumentParser.Parsed breakOnly = DocumentParser.parse("휴게시간은 12:00~13:00입니다\n시급 10,700원");
    eq("휴게 시간대만 있으면 근무 시간 없음", null, breakOnly.startMin);
    eq("휴게 시간대만 있어도 휴게 60분", Integer.valueOf(60), breakOnly.breakMinutes);
    DocumentParser.Parsed breakAndHour = DocumentParser.parse("근무시간 09:00~18:00\n휴게시간은 12:00~13:00 1시간이다");
    eq("휴게 시간대+1시간 → 60분", Integer.valueOf(60), breakAndHour.breakMinutes);
    eq("근무시간은 09:00~18:00 유지", 540 + "/" + 1080, breakAndHour.startMin + "/" + breakAndHour.endMin);

    // ---- PayStore: 목표 저장·복원, CSV 수식 주입 방지, 텍스트 정산 내역
    PayData pd = new PayData();
    Workplace pw = baseWorkplace("w1", "카페", 10320);
    pw.monthlyGoal = 2_000_000;
    pw.mealAllowance = 5000;
    pw.memo = "=cmd|' /C calc'!A0";
    pd.workplaces.add(pw);
    pd.shifts.add(new Shift("s1", "w1", "2026-12-07", 9 * 60, 15 * 60, 0));
    pd.shifts.get(0).memo = "=cmd|' /C calc'!A0";
    pd.shifts.add(new Shift("s2", "w1", "2026-12-08", 9 * 60, 15 * 60, 30));
    PayData round = PayStore.decode(PayStore.encode(pd));
    eq("monthlyGoal JSON 왕복", 2000000L, round.workplace("w1").monthlyGoal);
    eq("copy()도 monthlyGoal 유지", 2000000L, pw.copy().monthlyGoal);
    PayData legacy = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"옛날\",\"hourlyWage\":10320}],\"shifts\":[],\"templates\":[]}");
    eq("monthlyGoal 없는 옛 백업 → 0", 0L, legacy.workplace("w1").monthlyGoal);
    PayCalculator.Result pr = PayCalculator.calculate(pd.workplaces, pd.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    String csv = PayStore.exportCsv(pd, pr, "2026년 12월 정산");
    ok("CSV: =로 시작하는 메모는 ' 를 붙여 수식 주입 방지", csv.contains("'=cmd|' /C calc'!A0") && !csv.contains(",=cmd"));
    ok("CSV: 공제 10원 미만 절사 기준 명시", csv.contains("공제 계산,항목별 원 단위 버림 후 10원 미만 절사"));
    String summaryText = PayStore.exportSummaryText(pd, pr, "2026년 12월 정산");
    ok("정산 텍스트: 제목·기간·세전·실수령", summaryText.startsWith("[PayCal] 2026년 12월 정산")
        && summaryText.contains("정산 기간: 2026-12-01 ~ 2026-12-31") && summaryText.contains("세전 ") && summaryText.contains("실수령 "));
    ok("정산 텍스트: 항목·근무지별·목표", summaryText.contains("[항목별]") && summaryText.contains("- 기본급: ")
        && summaryText.contains("[근무지별]") && summaryText.contains("- 카페: ") && summaryText.contains("[목표] 목표 2,000,000원"));
    ok("정산 텍스트: 10원 절사 안내", summaryText.contains("10원 미만 절사"));
    pw.monthlyGoal = 0;
    PayCalculator.Result prNoGoal = PayCalculator.calculate(pd.workplaces, pd.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("목표 없으면 [목표] 줄 없음", !PayStore.exportSummaryText(pd, prNoGoal, "t").contains("[목표]"));

    // ---- AppUpdater / UpdatePopup: 실행 시 자동 확인은 하루 한 번
    long t0 = 1_700_000_000_000L;
    ok("팝업 켜짐·성공 후 3분(하루 미경과) → 자동 확인 안 함", !UpdatePopup.shouldCheckOnLaunch(true, t0, true, t0 + 3 * 60_000L));
    ok("성공 후 23시간 59분 → 안 함", !UpdatePopup.shouldCheckOnLaunch(true, t0, true, t0 + AppUpdater.CHECK_INTERVAL_MS - 60_000L));
    ok("성공 후 24시간 → 자동 확인", UpdatePopup.shouldCheckOnLaunch(true, t0, true, t0 + AppUpdater.CHECK_INTERVAL_MS));
    ok("실패 후 14분 → 안 함", !UpdatePopup.shouldCheckOnLaunch(true, t0, false, t0 + 14 * 60_000L));
    ok("실패 후 15분 → 재시도", UpdatePopup.shouldCheckOnLaunch(true, t0, false, t0 + AppUpdater.FAILED_RETRY_MS));
    ok("팝업 꺼짐 → 언제나 자동 확인 안 함", !UpdatePopup.shouldCheckOnLaunch(false, 0L, true, t0));
    eq("User-Agent 0.2.6", "PayCal/0.3.2", AppUpdater.USER_AGENT);

    // ---- WCAG 대비 (라이트·다크 핵심 글자/배경 쌍 ≥ 4.5:1)
    ok("contrastRatio(흰색, 검정) ≈ 21", Math.abs(Palette.contrastRatio(0xFFFFFFFF, 0xFF000000) - 21.0) < 0.01);
    Map<String, Integer> light = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark = colorMap(read("res/values-night/colors.xml"));
    String[] fgs = {"op_text", "op_text_secondary", "op_text_muted", "op_primary", "op_success", "op_danger", "op_warning", "cal_sunday", "cal_saturday"};
    for (String fg : fgs) {
      ok("라이트 " + fg + " on op_background ≥ 4.5", Palette.contrastRatio(light.get(fg), light.get("op_background")) >= 4.5);
      ok("라이트 " + fg + " on op_surface ≥ 4.5", Palette.contrastRatio(light.get(fg), light.get("op_surface")) >= 4.5);
      ok("다크 " + fg + " on op_background ≥ 4.5", Palette.contrastRatio(dark.get(fg), dark.get("op_background")) >= 4.5);
      ok("다크 " + fg + " on op_surface ≥ 4.5", Palette.contrastRatio(dark.get(fg), dark.get("op_surface")) >= 4.5);
    }
    String[] tonal = {"op_primary|op_primary_container", "op_on_primary|op_primary", "op_on_primary_container|op_primary_container",
        "op_success|op_success_container", "op_warning|op_warning_container", "op_danger|op_danger_container",
        "op_text|op_surface_high", "op_text|op_choice_fill", "op_text|op_primary_container",
        "op_text_secondary|op_surface_high", "op_text_secondary|op_choice_fill", "op_text_secondary|op_primary_container",
        "op_text_muted|op_surface_high", "op_text_muted|op_choice_fill", "op_text_muted|op_primary_container",
        "op_text|op_warning_container", "op_text|op_danger_container", "op_text|op_success_container", "op_text|op_primary_container",
        "cal_today_text|cal_today_bg"};
    for (String pair : tonal) {
      String[] p = pair.split("\\|");
      ok("라이트 " + pair + " ≥ 4.5", Palette.contrastRatio(light.get(p[0]), light.get(p[1])) >= 4.5);
      ok("다크 " + pair + " ≥ 4.5", Palette.contrastRatio(dark.get(p[0]), dark.get(p[1])) >= 4.5);
    }
    eq("라이트 muted 색 #FF5C6776", 0xFF5C6776, (int) light.get("op_text_muted"));
    eq("다크 muted 색 #FF93A0B1", 0xFF93A0B1, (int) dark.get("op_text_muted"));

    // ---- 360dp 좁은 달력: 공휴일 최대폭이 칸 내용폭을 넘지 않는다 (380~412dp 구멍 수정)
    boolean widthOk = true;
    int firstBad = 0;
    for (int w = 360; w <= 599; w++) {
      if (NarrowLayout.calendarHolidayMaxWidthDp(w) > Math.floor(NarrowLayout.calendarCellContentWidthDp(w))) {
        widthOk = false;
        firstBad = w;
        break;
      }
    }
    ok("달력 공휴일 최대폭 ≤ 칸 내용폭 (360~599dp 전 구간, 첫 실패 " + firstBad + ")", widthOk);
    eq("380dp 공휴일 최대폭 44dp", 44, NarrowLayout.calendarHolidayMaxWidthDp(380));
    eq("360dp 공휴일 최대폭 42dp 유지", 42, NarrowLayout.calendarHolidayMaxWidthDp(360));
    ok("360dp 칸 글자 여유 유지", NarrowLayout.calendarChipTextWidthDp(360) >= 36f);

    // ---- 소스 연결 확인 (v0.0.3)
    ok("MainActivity: 목표 진행률 막대 연결(급여·통계 탭 정산 요약 — v0.1.3 달력 요약 카드 제거)", mainSrc.contains("addGoalProgress(sum, GoalProgress.totalGoal(data.workplaces, payFilter)")
        && mainSrc.contains("GoalProgress.of(goal, net)") && !mainSrc.contains("private void buildMonthSummary("));
    ok("MainActivity: 근무지 편집에 목표 입력·저장", mainSrc.contains("월 목표 실수령액") && mainSrc.contains("w.monthlyGoal = parseMoney(goalEdit"));
    ok("MainActivity: 정산 텍스트·CSV 공유·복사 연결", mainSrc.contains("PayStore.exportSummaryText") && mainSrc.contains("shareText(")
        && mainSrc.contains("정산 내역 텍스트 공유") && mainSrc.contains("CSV 급여명세서 공유") && mainSrc.contains("new Intent(Intent.ACTION_SEND)"));
    ok("MainActivity: 공제 10원 미만 절사 안내", mainSrc.contains("원 단위 버림 후 10원 미만 절사"));
    ok("MainActivity: 시작=종료(24시간 근무) 저장 차단", mainSrc.contains("시작과 종료 시각이 같습니다. 다르게 입력해 주세요"));
    ok("MainActivity: 파일 저장 대기 텍스트 재생성 보존", mainSrc.contains("pendingCsvText = state.getString") && mainSrc.contains("pendingJsonText = state.getString")
        && mainSrc.contains("out.putString(\"pendingCsvText\"") && mainSrc.contains("out.putString(\"pendingJsonText\""));
    ok("PayStore: exportSummaryText·수식 주입 방지·monthlyGoal", read("src/dev/warage/paycal/PayStore.java").contains("exportSummaryText")
        && read("src/dev/warage/paycal/PayStore.java").contains("\"'\" + s") && read("src/dev/warage/paycal/PayStore.java").contains("\"monthlyGoal\""));
    ok("run-tests.sh: 새 클래스 포함", read("tests/run-tests.sh").contains("GoalProgress.java") && read("tests/run-tests.sh").contains("BreakRule.java"));
    ok("docs/releases/v0.0.3.md 존재 + versionCode 3", read("docs/releases/v0.0.3.md").contains("v0.0.3") && read("docs/releases/v0.0.3.md").contains("versionCode 3"));
    ok("CHANGELOG에 v0.0.3 항목", read("CHANGELOG.md").contains("## v0.0.3"));
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean allV4 = true;
    for (String r : readmes) if (!read(r).contains("0.0.4")) allV4 = false;
    ok("6개 언어 README 모두 v0.0.4 반영", allV4);
  }

  /** res/values/colors.xml의 <color name>#AARRGGBB</color> 를 이름→ARGB 맵으로. */
  private static Map<String, Integer> colorMap(String xml) {
    Map<String, Integer> out = new HashMap<>();
    Matcher m = Pattern.compile("<color name=\"([^\"]+)\">#([0-9A-Fa-f]{8})</color>").matcher(xml);
    while (m.find()) out.put(m.group(1), (int) Long.parseLong(m.group(2), 16));
    return out;
  }

  // ---------------------------------------------------------------- K. icons / manifest / updater

  private static void iconsManifestUpdater() {
    List<IconChoice.Option> opts = IconChoice.options();
    eq("5 icon options", 5, opts.size());
    List<String> ids = new ArrayList<>();
    Set<String> aliases = new HashSet<>();
    boolean labelsOk = true;
    for (IconChoice.Option o : opts) {
      ids.add(o.id);
      aliases.add(o.aliasClassName);
      if (o.label.isEmpty()) labelsOk = false;
    }
    eq("icon ids", "[classic, dark, light, calendar, ledger]", ids.toString());
    eq("5 unique alias class names", 5, aliases.size());
    ok("all options labelled", labelsOk);
    eq("labels", "클래식 페이캘 / 모노 다크 / 미니멀 화이트 / 네이버풍 캘린더 / 급여 원장", IconChoice.label("classic") + " / " + IconChoice.label("dark") + " / " + IconChoice.label("light") + " / " + IconChoice.label("calendar") + " / " + IconChoice.label("ledger"));
    eq("default icon classic", "classic", IconChoice.DEFAULT_ID);
    eq("normalize unknown → classic", "classic", IconChoice.normalize("nope"));
    eq("calendar alias", "dev.warage.paycal.LauncherCalendar", IconChoice.aliasClassName("calendar"));
    eq("ledger alias", "dev.warage.paycal.LauncherLedger", IconChoice.aliasClassName("ledger"));
    Map<String, Boolean> states = IconChoice.statesFor("dark");
    int enabledCount = 0;
    for (Boolean b : states.values()) if (b) enabledCount++;
    eq("exactly one alias enabled", 1, enabledCount);
    List<String> order = IconChoice.enableOrder("ledger");
    eq("enable order starts with chosen alias", "dev.warage.paycal.LauncherLedger", order.get(0));
    eq("enable order covers all 5", 5, order.size());
    eq("logo res name follows icon", "ic_launcher_calendar_round", IconChoice.logoResName("calendar"));
    eq("preview res name", "ic_icon_preview_ledger", IconChoice.option("ledger").previewResName());
    ok("switch notice mentions label", IconChoice.switchNotice("calendar").contains("네이버풍 캘린더"));

    String manifest = read("AndroidManifest.xml");
    int aliasCount = 0;
    Matcher am = Pattern.compile("<activity-alias\\s").matcher(manifest);
    while (am.find()) aliasCount++;
    eq("manifest declares 5 activity-alias entries", 5, aliasCount);
    ok("manifest alias names match IconChoice", manifest.contains(".LauncherClassic") && manifest.contains(".LauncherDark")
        && manifest.contains(".LauncherLight") && manifest.contains(".LauncherCalendar") && manifest.contains(".LauncherLedger"));
    ok("manifest classic enabled, others disabled", manifest.contains("android:name=\".LauncherClassic\"\n        android:targetActivity=\".MainActivity\"\n        android:enabled=\"true\"")
        && manifest.contains("android:name=\".LauncherCalendar\"\n        android:targetActivity=\".MainActivity\"\n        android:enabled=\"false\""));
    ok("package dev.warage.paycal / versionName 0.3.2 / versionCode 32", manifest.contains("package=\"dev.warage.paycal\"")
        && manifest.contains("android:versionName=\"0.3.2\"") && manifest.contains("android:versionCode=\"32\""));
    ok("manifest text/plain SEND filter for shared document text", manifest.contains("<action android:name=\"android.intent.action.SEND\"/>")
        && manifest.contains("<data android:mimeType=\"text/plain\"/>"));
    ok("minSdk 28 / targetSdk 35", manifest.contains("android:minSdkVersion=\"28\"") && manifest.contains("android:targetSdkVersion=\"35\""));
    // 최소 권한: INTERNET + REQUEST_INSTALL_PACKAGES만
    ok("permission INTERNET", manifest.contains("android.permission.INTERNET"));
    ok("permission REQUEST_INSTALL_PACKAGES", manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("no storage/location/contacts/camera permissions", !manifest.contains("READ_EXTERNAL_STORAGE") && !manifest.contains("WRITE_EXTERNAL_STORAGE")
        && !manifest.contains("ACCESS_FINE_LOCATION") && !manifest.contains("READ_CONTACTS") && !manifest.contains("permission.CAMERA"));
    int permCount = 0;
    Matcher pm = Pattern.compile("<uses-permission\\b").matcher(manifest);
    while (pm.find()) permCount++;
    eq("exactly 2 uses-permission entries", 2, permCount);
    ok("UpdateProvider authority dev.warage.paycal.updates", manifest.contains("android:authorities=\"dev.warage.paycal.updates\"") && AppUpdater.PROVIDER_AUTHORITY.equals("dev.warage.paycal.updates"));
    ok("ScanProvider authority dev.warage.paycal.scan", manifest.contains("android:authorities=\"dev.warage.paycal.scan\"") && read("src/dev/warage/paycal/ScanProvider.java").contains("AUTHORITY = \"dev.warage.paycal.scan\""));
    ok("both providers non-exported with grantUriPermissions", manifest.contains("android:name=\".UpdateProvider\"\n        android:authorities=\"dev.warage.paycal.updates\"\n        android:exported=\"false\"\n        android:grantUriPermissions=\"true\"")
        && manifest.contains("android:name=\".ScanProvider\"\n        android:authorities=\"dev.warage.paycal.scan\"\n        android:exported=\"false\"\n        android:grantUriPermissions=\"true\""));
    ok("adaptive icon xml for each variant exists",
        new File("res/mipmap-anydpi-v26/ic_launcher_classic.xml").exists() && new File("res/mipmap-anydpi-v26/ic_launcher_dark.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_light.xml").exists() && new File("res/mipmap-anydpi-v26/ic_launcher_calendar.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_ledger.xml").exists());
    ok("preview drawable for each variant exists",
        new File("res/drawable-nodpi/ic_icon_preview_classic.png").exists() && new File("res/drawable-nodpi/ic_icon_preview_dark.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_light.png").exists() && new File("res/drawable-nodpi/ic_icon_preview_calendar.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_ledger.png").exists());
    for (IconChoice.Option o : opts) {
      ok("logo round bitmap exists for " + o.id, new File("res/mipmap-xxhdpi/" + o.logoResName() + ".png").exists());
    }
    String lightColors = read("res/values/colors.xml");
    ok("icon background colors for all 5 variants", lightColors.contains("icon_bg_classic") && lightColors.contains("icon_bg_dark")
        && lightColors.contains("icon_bg_light") && lightColors.contains("icon_bg_calendar") && lightColors.contains("icon_bg_ledger"));
    ok("app_name is PayCal", read("res/values/strings.xml").contains("<string name=\"app_name\">PayCal</string>"));

    // GlassSliderTrack
    eq("thickness clamped to design 8", 8.0f, GlassSliderTrack.thickness(26f, 8f));
    eq("top centres 8 in 26", 9.0f, GlassSliderTrack.top(0f, 26f, 8f));
    eq("fillRight at 50% is mid", 50.0f, GlassSliderTrack.fillRight(0f, 100f, 5000, 26f, 8f));
    eq("fillRight clamps at right", 100.0f, GlassSliderTrack.fillRight(0f, 100f, 10000, 26f, 8f));

    // ThemeMode
    eq("ThemeMode normalize unknown → dark", ThemeMode.DARK, ThemeMode.normalize("x"));
    ok("system mode follows uiMode", ThemeMode.isDark(ThemeMode.SYSTEM, ThemeMode.NIGHT_YES) && !ThemeMode.isDark(ThemeMode.SYSTEM, ThemeMode.NIGHT_NO));
    ok("light explicit always light", !ThemeMode.isDark(ThemeMode.LIGHT, ThemeMode.NIGHT_YES));
    ok("dark explicit always dark", ThemeMode.isDark(ThemeMode.DARK, ThemeMode.NIGHT_NO));

    // Palette of workplace colors
    eq("8 workplace colors", 8, Workplace.Colors.FILL.length);
    eq("color normalize(-1) → last index", 7, Workplace.Colors.normalize(-1));
    eq("color normalize(9) → 1", 1, Workplace.Colors.normalize(9));
    ok("onColor picks dark text on light/amber", Workplace.Colors.onColor(Workplace.Colors.FILL[2]) == 0xFF10161D);
    ok("onColor picks white text on blue", Workplace.Colors.onColor(Workplace.Colors.FILL[5]) == 0xFFFFFFFF);

    // AppUpdater — WaraGe/PayCal (trailing hyphen 없음)
    eq("repo (no trailing hyphen)", "WaraGe/PayCal", AppUpdater.REPO);
    eq("latest API endpoint", "https://api.github.com/repos/WaraGe/PayCal/releases/latest", AppUpdater.API_LATEST);
    eq("latest web endpoint", "https://github.com/WaraGe/PayCal/releases/latest", AppUpdater.RELEASES_LATEST);
    eq("download base", "https://github.com/WaraGe/PayCal/releases/download/", AppUpdater.RELEASES_DOWNLOAD_BASE);
    eq("apk name", "PayCal-0.0.1.apk", AppUpdater.apkFileName("0.0.1"));
    eq("apk name strips v", "PayCal-0.1.0.apk", AppUpdater.apkFileName("v0.1.0"));
    ok("compareVersions 0.0.1 < 0.0.2", AppUpdater.compareVersions("0.0.1", "0.0.2") < 0);
    ok("compareVersions 0.0.10 > 0.0.9", AppUpdater.compareVersions("0.0.10", "0.0.9") > 0);
    ok("isNewer 0.0.1→0.0.2", AppUpdater.isNewer("0.0.1", "0.0.2") && !AppUpdater.isNewer("0.0.1", "0.0.1"));
    eq("versionFromApkName", "0.0.1", AppUpdater.versionFromApkName("PayCal-0.0.1.apk"));
    ok("shouldAutoCheck first time", AppUpdater.shouldAutoCheck(0L, true, 1000L));

    String signerA = sha256("signer-a"), signerB = sha256("signer-b");
    ok("sameSignerSets equal", AppUpdater.sameSignerSets(new String[] {signerA, signerB}, new String[] {signerB, signerA}));
    ok("sameSignerSets different", !AppUpdater.sameSignerSets(new String[] {signerA}, new String[] {signerB}));
    ok("signerSetCoveredBy accepts rotation lineage", AppUpdater.signerSetCoveredBy(new String[] {signerA}, new String[] {signerB, signerA}));

    String json = "{\"tag_name\":\"v0.0.2\",\"name\":\"PayCal v0.0.2\",\"body\":\"첫 줄\\n둘째 줄\",\"html_url\":\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.2\",\"prerelease\":false,\"draft\":false,"
        + "\"assets\":[{\"name\":\"PayCal-0.0.2.apk\",\"browser_download_url\":\"https://example.invalid/PayCal-0.0.2.apk\",\"size\":500000,\"digest\":\"sha256:" + sha256("abc") + "\"},"
        + "{\"name\":\"PayCal-0.0.2.apk.sha256\",\"browser_download_url\":\"https://example.invalid/PayCal-0.0.2.apk.sha256\",\"size\":90}]}";
    AppUpdater.ReleaseInfo rel = AppUpdater.parseReleaseJson(json);
    ok("parseReleaseJson ok", rel != null && rel.tag.equals("v0.0.2") && rel.version.equals("0.0.2"));
    eq("parsed asset count", 2, rel.assets.size());
    AppUpdater.Asset apk = AppUpdater.pickApkAsset(rel, "0.0.2");
    ok("pickApkAsset", apk != null && apk.name.equals("PayCal-0.0.2.apk"));
    AppUpdater.Asset sha = AppUpdater.pickShaAsset(rel, apk);
    ok("pickShaAsset", sha != null && sha.name.equals("PayCal-0.0.2.apk.sha256"));
    eq("expectedSha from API digest", sha256("abc"), AppUpdater.expectedSha(apk, null));
    eq("reconcileSha both agree", sha256("abc"), AppUpdater.reconcileSha(sha256("abc"), sha256("abc") + "  PayCal-0.0.2.apk"));
    eq("reconcileSha disagree → null", null, AppUpdater.reconcileSha(sha256("abc"), sha256("abd")));
    eq("reconcileSha file only", sha256("abc"), AppUpdater.reconcileSha(null, sha256("abc") + "  PayCal-0.0.2.apk"));
    eq("tagFromReleaseLocation (302 fallback Location 파싱)", "v1.2.3", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PayCal/releases/tag/v1.2.3?x=1"));
    eq("tagFromReleaseLocation 릴리스 태그가 아닌 URL → null", null, AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PayCal/releases/latest"));
    AppUpdater.ReleaseInfo fb = AppUpdater.fallbackRelease("v0.0.1");
    ok("fallbackRelease builds PayCal asset urls (403→302 대체 경로)", fb != null && fb.version.equals("0.0.1")
        && fb.assets.get(0).url.equals("https://github.com/WaraGe/PayCal/releases/download/v0.0.1/PayCal-0.0.1.apk"));
    ok("fallbackRelease includes sha asset", fb.assets.get(1).name.equals("PayCal-0.0.1.apk.sha256"));
    ok("isSafeApkName accepts PayCal-0.0.1.apk", AppUpdater.isSafeApkName("PayCal-0.0.1.apk"));
    ok("isSafeApkName rejects traversal", !AppUpdater.isSafeApkName("../PayCal-0.0.1.apk"));
    ok("isSafeApkName rejects other prefix", !AppUpdater.isSafeApkName("Evil-0.0.1.apk"));
    ok("sha256Hex abc known vector", sha256("abc").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
    ok("verifySha256 true", AppUpdater.verifySha256("abc".getBytes(StandardCharsets.UTF_8), sha256("abc")));
    ok("verifySha256 false on mismatch", !AppUpdater.verifySha256("abc".getBytes(StandardCharsets.UTF_8), sha256("abd")));
    eq("summarizeBody short body kept", "첫 줄\n둘째 줄", AppUpdater.summarizeBody("첫 줄\n둘째 줄", 100));
    ok("summarizeBody truncates", AppUpdater.summarizeBody(repeat("가", 200), 20).length() <= 21);

    // UpdatePopup
    ok("popup enabled by default", UpdatePopup.enabled(null));
    ok("popup disabled by 0", !UpdatePopup.enabled("0"));
    ok("popup store 1/0", UpdatePopup.store(true).equals("1") && UpdatePopup.store(false).equals("0"));
    ok("no launch check when toggle off", !UpdatePopup.shouldCheckOnLaunch(false, 0L, true, 1000L));
    ok("launch check when enabled and never checked", UpdatePopup.shouldCheckOnLaunch(true, 0L, true, 1000L));
    ok("launch cooldown blocks immediate recheck", !UpdatePopup.shouldCheckOnLaunch(true, 1000L, true, 1000L + 30_000L));
    ok("shouldShowDialog only when ok+newer+not snoozed", UpdatePopup.shouldShowDialog(true, true, false)
        && !UpdatePopup.shouldShowDialog(true, true, true) && !UpdatePopup.shouldShowDialog(false, true, false));

    // 6개 언어 README
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean allExist = true, allLinked = true;
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("PayCal")) allExist = false;
      for (String other : readmes) {
        if (!r.equals(other) && !body.contains("](" + other + ")")) allLinked = false;
      }
    }
    ok("6 language README files exist", allExist);
    ok("each README links to all 5 other languages", allLinked);
    ok("Korean README is primary and lists v0.0.4 + hook check count", read("README.md").contains("v0.0.4")
        && read("README.md").contains("검사"));

    // 소스 규칙: 문서 스캔은 OCR을 가장하지 않는다
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    ok("MainActivity: 실제 온디바이스 OCR 연결(가짜 OCR 아님) — LocalOcr.recognize·TessBaseAPI", mainSrc.contains("onLocalOcrClick")
        && mainSrc.contains("LocalOcr.recognize(") && !mainSrc.contains("앱에 OCR 엔진을 내장하지 않았습니다")
        && read("src/dev/warage/paycal/LocalOcr.java").contains("TessBaseAPI"));
    ok("MainActivity: 문서 파서 호출", mainSrc.contains("DocumentParser.parse("));
    ok("MainActivity: 카메라/갤러리 픽커 연결", mainSrc.contains("ACTION_IMAGE_CAPTURE") && mainSrc.contains("ACTION_OPEN_DOCUMENT"));
    ok("MainActivity: 클립보드 문서 감지 + 텍스트 공유 처리", mainSrc.contains("refreshClipboardDoc")
        && mainSrc.contains("ScanIntake.looksLikeDocument") && mainSrc.contains("Intent.ACTION_SEND"));
    ok("MainActivity: 글자 복사 안내 다이얼로그", mainSrc.contains("openCopyGuideDialog") && mainSrc.contains("기기 글자 추출로 복사하는 방법"));
  }

  // ---------------------------------------------------------------- L. v0.0.4 audit & features

  private static void v004FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String parserSrc = read("src/dev/warage/paycal/DocumentParser.java");

    // ---- [1] GoalProgress 오버플로우
    GoalProgress gMax = GoalProgress.of(1L, Long.MAX_VALUE);
    eq("목표 1원·실수령 Long.MAX → percent 상한", Integer.MAX_VALUE, gMax.percent());
    eq("그래도 막대는 100%", 100, gMax.barPercent());
    ok("달성 문구에 음수 퍼센트가 없음", gMax.reached() && !gMax.label().contains("-100"));
    eq("목표=실수령=Long.MAX → 100%", 100, GoalProgress.of(Long.MAX_VALUE, Long.MAX_VALUE).percent());
    ok("실수령 0 → 0%", GoalProgress.of(1000, 0).percent() == 0 && !GoalProgress.of(1000, 0).reached());
    Workplace over1 = baseWorkplace("o1", "A", 10320);
    Workplace over2 = baseWorkplace("o2", "B", 10320);
    over1.monthlyGoal = Long.MAX_VALUE / 2 + 100;
    over2.monthlyGoal = Long.MAX_VALUE / 2 + 100;
    eq("totalGoal 합 오버플로우 → Long.MAX에서 포화", Long.MAX_VALUE, GoalProgress.totalGoal(list(over1, over2), null));
    ok("totalGoal 포화값이 음수가 아님", GoalProgress.totalGoal(list(over1, over2), null) > 0);

    // ---- [2] CSV 수식 주입·따옴표·줄바꿈
    ok("수식 위험: =,+,-,@", PayStore.startsLikeFormula("=1+1") && PayStore.startsLikeFormula("+1") && PayStore.startsLikeFormula("-1") && PayStore.startsLikeFormula("@x"));
    ok("수식 위험: 탭·CR·LF 시작", PayStore.startsLikeFormula("\t=1") && PayStore.startsLikeFormula("\r=1+1") && PayStore.startsLikeFormula("\n=cmd"));
    ok("수식 위험: 앞 공백 뒤 =,+,-,@", PayStore.startsLikeFormula(" =1+1") && PayStore.startsLikeFormula("  +cmd"));
    ok("수식 아님: 일반 글자·숫자·공백만", !PayStore.startsLikeFormula("abc") && !PayStore.startsLikeFormula("1,000") && !PayStore.startsLikeFormula("   ") && !PayStore.startsLikeFormula(""));
    eq("csv(=1+1) → '=1+1", "'=1+1", PayStore.csv("=1+1"));
    eq("csv(\r=1+1)는 ' 접두 + 따옴표", "\"'\r=1+1\"", PayStore.csv("\r=1+1"));
    eq("csv(\n=cmd)는 ' 접두 + 따옴표", "\"'\n=cmd\"", PayStore.csv("\n=cmd"));
    eq("csv(탭 시작)는 ' 접두", "'\t=1", PayStore.csv("\t=1"));
    eq("csv(공백 뒤 =)도 ' 접두", "' =1+1", PayStore.csv(" =1+1"));
    eq("csv(a,b) 따옴표", "\"a,b\"", PayStore.csv("a,b"));
    eq("csv(a\"b) 따옴표 두 번", "\"a\"\"b\"", PayStore.csv("a\"b"));
    eq("csv(a\nb) 줄바꿈을 보존(따옴표 안)", "\"a\nb\"", PayStore.csv("a\nb"));
    eq("csv(null) → 빈 문자열", "", PayStore.csv(null));
    PayData cd = new PayData();
    Workplace cw = baseWorkplace("w", "카페", 10320);
    cd.workplaces.add(cw);
    Shift cs1 = new Shift("c1", "w", "2026-12-07", 9 * 60, 15 * 60, 0);
    cs1.memo = "\r=1+1";
    Shift cs2 = new Shift("c2", "w", "2026-12-08", 9 * 60, 15 * 60, 0);
    cs2.memo = "줄1\n줄2";
    cd.shifts.add(cs1);
    cd.shifts.add(cs2);
    PayCalculator.Result cr = PayCalculator.calculate(cd.workplaces, cd.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    String csvOut = PayStore.exportCsv(cd, cr, "t");
    ok("CSV: CR 시작 메모에 ' 접두", csvOut.contains("\"'\r=1+1\"") && !csvOut.contains(",\r=1+1"));
    ok("CSV: 메모 줄바꿈 보존", csvOut.contains("\"줄1\n줄2\""));

    // ---- [3] JSON BOM·문법 오류 위치
    ok("Json.parse BOM 허용", Json.parse("\uFEFF{\"a\":1}") instanceof Map);
    eq("Json.stripBom", "{\"a\":1}", Json.stripBom("\uFEFF\uFEFF{\"a\":1}"));
    PayData defaultData = PayData.defaults();
    PayData bomData = PayStore.decode("\uFEFF" + PayStore.encode(defaultData));
    eq("PayStore.decode BOM 허용", defaultData.workplaces.get(0).name, bomData.workplaces.get(0).name);
    int errLine = 0, errCol = 0;
    String errMsg = "";
    try {
      Json.parse("{\n  \"a\": 1,\n  \"b\": }");
    } catch (Json.ParseException e) {
      errLine = e.line;
      errCol = e.column;
      errMsg = e.getMessage();
    }
    ok("Json.ParseException 줄·칸 안내(3번째 줄)", errLine == 3 && errCol > 0 && errMsg.contains("번째 줄") && errMsg.contains("번째 칸"));
    ok("깨진 JSON은 여전히 IllegalArgumentException", throwsIllegal(() -> Json.parse("{oops")));
    boolean lineReported = false;
    try {
      Json.parse("{\n\"schema\":\"paycal.v1\",\n\"workplaces\":[{\"id\":\"w\"}");
    } catch (Json.ParseException e) {
      lineReported = e.line >= 1 && e.getMessage().contains("닫히지");
    }
    ok("잘린 JSON → 닫히지 않음 + 줄 위치", lineReported);

    // ---- [4] BackupValidator 사전 검증
    PayData bd = new PayData();
    Workplace bw1 = baseWorkplace("w1", "카페", 10320);
    bw1.monthlyGoal = 2_000_000;
    bw1.payStartDay = 25;
    bw1.taxMode = PayRules.TAX_INSURANCE;
    bd.workplaces.add(bw1);
    bd.workplaces.add(baseWorkplace("w2", "편의점", 10700));
    bd.shifts.add(new Shift("s1", "w1", "2026-12-07", 9 * 60, 15 * 60, 0));
    bd.shifts.add(new Shift("s2", "w2", "2026-12-08", 22 * 60, 30 * 60, 30));
    bd.templates.add(new ShiftTemplate("t1", "오픈", "w1", 540, 900, 0));
    String bjson = PayStore.encode(bd);
    BackupValidator.Result vr = BackupValidator.validate(bjson);
    ok("정상 백업 통과", vr.ok && vr.errors.isEmpty() && vr.warnings.isEmpty() && vr.schema.equals("paycal.v1"));
    ok("정상 백업 개수(근무지 2·근무 2·템플릿 1)", vr.workplaceCount == 2 && vr.shiftCount == 2 && vr.templateCount == 1 && vr.droppedShifts == 0);
    ok("검증 결과 데이터 왕복", vr.data != null && vr.data.workplace("w1").monthlyGoal == 2_000_000 && vr.data.shift("s2").endMin == 1800);
    BackupValidator.Result vbom = BackupValidator.validate("\uFEFF" + bjson);
    ok("BOM 백업 → 통과 + 제거 경고", vbom.ok && vbom.bomRemoved && vbom.warningText().contains("BOM"));
    BackupValidator.Result vschema2 = BackupValidator.validate("{\"schema\":\"paycal.v2\",\"workplaces\":[]}");
    ok("schema paycal.v2 → 거부(새 버전 안내)", !vschema2.ok && vschema2.errorText().contains("paycal.v2") && vschema2.errorText().contains("업데이트"));
    BackupValidator.Result vnoschema = BackupValidator.validate("{\"workplaces\":[]}");
    ok("schema 없음 → 거부", !vnoschema.ok && vnoschema.errorText().contains("schema"));
    BackupValidator.Result vother = BackupValidator.validate("{\"schema\":\"other.v1\"}");
    ok("다른 앱 스키마 → 거부", !vother.ok && vother.errorText().contains("스키마"));
    BackupValidator.Result vapp = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"Other\"}");
    ok("app이 PayCal이 아님 → 거부", !vapp.ok && vapp.errorText().contains("PayCal 백업이 아닙니다"));
    BackupValidator.Result vempty = BackupValidator.validate("   ");
    ok("빈 백업 → 거부", !vempty.ok && vempty.errorText().contains("비어"));
    BackupValidator.Result vnull = BackupValidator.validate(null);
    ok("null 백업 → 거부", !vnull.ok);
    BackupValidator.Result varr = BackupValidator.validate("[1,2,3]");
    ok("JSON 객체 아님 → 거부", !varr.ok && varr.errorText().contains("JSON 객체"));
    BackupValidator.Result vbroken = BackupValidator.validate("{\n\"schema\":\"paycal.v1\",\n\"workplaces\":[{\"id\":\"w\"}");
    ok("손상된 백업 → 줄·칸 안내", !vbroken.ok && vbroken.errorText().contains("번째 줄") && vbroken.errorText().contains("번째 칸"));
    BackupValidator.Result vbigChars = BackupValidator.validate(repeat("a", BackupValidator.MAX_CHARS + 1));
    ok("문자 수 상한 초과 → 거부", !vbigChars.ok && vbigChars.errorText().contains("너무 큽니다"));
    BackupValidator.Result vbigBytes = BackupValidator.validate(repeat("가", 1_400_000));
    ok("UTF-8 4MB 초과 → 거부", !vbigBytes.ok && vbigBytes.errorText().contains("너무 큽니다") && vbigBytes.errorText().contains("MB"));
    BackupValidator.Result vnotarr = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":{}}");
    ok("workplaces 배열 아님 → 거부", !vnotarr.ok && vnotarr.errorText().contains("배열이 아닙니다"));
    BackupValidator.Result vstruct = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\",\"hourlyWage\":10320},5],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w\",\"date\":\"bad\"},{\"id\":\"s2\",\"workplaceId\":\"nope\",\"date\":\"2026-12-07\"},7],\"templates\":[]}");
    ok("잘못된 항목·날짜 경고(복원은 진행)", vstruct.ok && vstruct.droppedShifts == 1 && vstruct.warningText().contains("날짜") && vstruct.warningText().contains("근무지"));
    BackupValidator.Result vrange = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\",\"hourlyWage\":99999999999999,\"monthlyGoal\":-5}],\"shifts\":[],\"templates\":[]}");
    ok("범위 초과 숫자 → 보정 경고", vrange.ok && vrange.data.workplace("w").hourlyWage == PayStore.MAX_HOURLY_WAGE
        && vrange.data.workplace("w").monthlyGoal == 0 && vrange.warningText().contains("보정"));
    BackupValidator.Result vemptyW = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[],\"shifts\":[],\"templates\":[]}");
    ok("근무지·템플릿 없음 → 기본값 경고", vemptyW.ok && vemptyW.warningText().contains("기본 근무지") && vemptyW.warningText().contains("기본 템플릿") && vemptyW.data.workplaces.size() == 1);
    ok("오류·경고 문구는 불릿 목록", vbroken.errorText().startsWith("• "));
    ok("MainActivity: 복원 전 검증 연결(붙여넣기·파일)", mainSrc.contains("BackupValidator.validate(edit.getText().toString())")
        && mainSrc.contains("BackupValidator.validate(text)") && mainSrc.contains("applyRestoredBackup(res)")
        && mainSrc.contains("복원할 수 없는 백업") && mainSrc.contains("복원할 수 없습니다") && mainSrc.contains("BackupValidator.MAX_BYTES"));
    ok("PayStore: decode BOM 제거·상한 상수", storeSrc.contains("Json.stripBom(json)") && storeSrc.contains("MAX_HOURLY_WAGE = 10_000_000L")
        && storeSrc.contains("MAX_MONTHLY_GOAL = 1_000_000_000L"));

    // ---- [5] PayStats 통계 요약
    Workplace sw = baseWorkplace("w", "가게", 10320);
    List<Shift> s20 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s20.add(weekShift("p" + i, "w", LocalDate.of(2026, 12, 7), i, 4));
    PayCalculator.Result sr = PayCalculator.calculate(list(sw), s20, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    PayStats st = PayStats.of(sr, s20, null);
    ok("통계: 근무 있음", st.hasRecord() && st.minutes == 1200);
    eq("통계: 평균 시급(가중) 10,320원", 10320L, st.averageHourlyWage);
    eq("통계: 주휴수당 비중 16.7%", 167, st.weeklyShareTenths);
    eq("통계: 주휴수당 비중 문구", "16.7%", st.weeklyShareLabel());
    eq("통계: 최저임금 기준 2026년 10,320원", 10320L, st.minimumWage);
    eq("통계: 최저임금 대비 100%", 100, st.minWageRatioPercent);
    eq("통계: 최저임금 대비 짧은 문구", "100% · +0원", st.minWageRatioLabel());
    ok("통계: 최저임금 같음 문구", st.minWageSentence().contains("10,320원") && st.minWageSentence().contains("같습니다"));
    ok("통계: 요약 한 줄", st.summaryLine().contains("평균 시급 10,320원") && st.summaryLine().contains("주휴수당 비중 16.7%") && st.summaryLine().contains("최저임금 대비 100%"));
    ok("통계: 설명에 가중 평균·세전 기준", st.caption().contains("근무시간 가중") && st.caption().contains("세전"));
    PayStats stLow = PayStats.of(PayCalculator.calculate(list(baseWorkplace("w", "가게", 10000)), s20, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14)), s20, null);
    ok("통계: 최저임금 미달 97% · -320원", stLow.minWageRatioPercent == 97 && stLow.minWageGap == -320L && "97% · -320원".equals(stLow.minWageRatioLabel()) && stLow.minWageSentence().contains("낮습니다"));
    PayStats stHigh = PayStats.of(PayCalculator.calculate(list(baseWorkplace("w", "가게", 10700)), s20, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14)), s20, null);
    ok("통계: 최저임금 초과 104% · +380원", stHigh.minWageRatioPercent == 104 && stHigh.minWageGap == 380L && stHigh.minWageSentence().contains("높습니다"));
    // 다중 근무지·필터
    Workplace m1 = baseWorkplace("m1", "A", 10320);
    Workplace m2 = baseWorkplace("m2", "B", 10700);
    List<Shift> msh = new ArrayList<>();
    msh.add(new Shift("ma", "m1", "2026-12-07", 9 * 60, 13 * 60, 0));
    msh.add(new Shift("mb", "m2", "2026-12-07", 14 * 60, 18 * 60, 0));
    PayCalculator.Result mr = PayCalculator.calculate(list(m1, m2), msh, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    PayStats mAll = PayStats.of(mr, msh, null);
    eq("통계: 두 근무지 시간 가중 평균 10,510원", 10510L, mAll.averageHourlyWage);
    PayStats mF1 = PayStats.of(mr, msh, "m1");
    ok("통계: 필터 m1만 → 평균 10,320원·최저임금 100%", mF1.averageHourlyWage == 10320L && mF1.minutes == 240 && mF1.minWageRatioPercent == 100);
    PayCalculator.Result mrF1 = PayCalculator.calculate(list(m1, m2), msh, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8), "m1");
    PayStats mF1b = PayStats.of(mrF1, msh, "m1");
    ok("통계: 필터 결과 r과 일치", mF1b.averageHourlyWage == 10320L && mF1b.minutes == 240);
    // 해를 넘기는 기간: 연도별 최저시급 가중
    Workplace cyw = baseWorkplace("w", "가게", 10510);
    List<Shift> cys = new ArrayList<>();
    cys.add(new Shift("y1", "w", "2026-12-28", 9 * 60, 17 * 60, 0));
    cys.add(new Shift("y2", "w", "2027-01-04", 9 * 60, 17 * 60, 0));
    LocalDate[] cyr = PayCycle.rangeFor(2026, 12, 25);
    PayCalculator.Result cyRes = PayCalculator.calculate(list(cyw), cys, cyr[0], cyr[1]);
    PayStats cyStats = PayStats.of(cyRes, cys, null);
    ok("통계: 해 넘김 → 최저시급 연도 가중 10,510원", cyStats.minimumWage == 10510L && cyStats.crossYearWeighted);
    ok("통계: 해 넘김 기준에 2026·2027 최저시급", cyStats.minimumWageBasis.contains("2026년 10,320원") && cyStats.minimumWageBasis.contains("2027년 10,700원"));
    ok("통계: 해 넘김 문구", cyStats.caption().contains("가중") && cyStats.minWageSentence().contains("연도별 최저시급 가중값"));
    // 기록 없음·시급 0
    PayCalculator.Result emptyRes = PayCalculator.calculate(list(baseWorkplace("w", "가게", 10320)), new ArrayList<Shift>(), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    PayStats emptyStats = PayStats.of(emptyRes, new ArrayList<Shift>(), null);
    ok("통계: 기록 없음 → — 표시·빈 요약", !emptyStats.hasRecord() && "—".equals(emptyStats.averageHourlyLabel()) && "—".equals(emptyStats.minWageRatioLabel()) && emptyStats.summaryLine().isEmpty() && emptyStats.caption().contains("근무를 기록하면"));
    Workplace zw = baseWorkplace("z", "Z", 0);
    List<Shift> zs = new ArrayList<>();
    zs.add(new Shift("z1", "z", "2026-12-07", 9 * 60, 17 * 60, 0));
    PayStats zStats = PayStats.of(PayCalculator.calculate(list(zw), zs, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)), zs, null);
    ok("통계: 시급 0 → 비율 —·비교 불가 문구", "—".equals(zStats.minWageRatioLabel()) && zStats.minWageSentence().contains("비교할 수 없습니다"));
    ok("정산 텍스트에 [통계] 줄", PayStore.exportSummaryText(PayData.defaults(), sr, "t").contains("[통계]") && PayStore.exportSummaryText(PayData.defaults(), sr, "t").contains("최저임금 대비"));
    ok("MainActivity: 통계 요약 카드 연결", mainSrc.contains("addStatsSummary(sum, r, payFilter)") && mainSrc.contains("PayStats.of(r, data.shifts, filter)")
        && mainSrc.contains("\"평균 시급\"") && mainSrc.contains("\"주휴수당 비중\"") && mainSrc.contains("\"최저임금 대비\"") && mainSrc.contains("통계 요약 · "));

    // ---- [6] BreakRule 경계
    ok("휴게=총 근무시간(4h) → 실제 근무 0 경고", BreakRule.breakExceedsSpan(240, 240) && BreakRule.warning(240, 240) != null && BreakRule.hint(240, 240).contains("0분으로 계산"));
    ok("휴게>총 근무시간(8h에 600분) → 충족이 아니라 경고", BreakRule.breakExceedsSpan(480, 600) && BreakRule.hint(480, 600).contains("0분으로 계산") && BreakRule.warning(480, 600) != null);
    ok("휴게 479분은 초과 아님", !BreakRule.breakExceedsSpan(480, 479) && BreakRule.warning(480, 479) == null);
    ok("span 0은 초과 판정 아님", !BreakRule.breakExceedsSpan(0, 10));
    ok("4h 정확히 → 30분, 8h 정확히 → 60분(기존 유지)", BreakRule.suggestBreakMinutes(240) == 30 && BreakRule.suggestBreakMinutes(480) == 60 && BreakRule.isBelowMinimum(480, 30) && !BreakRule.isBelowMinimum(480, 60));
    ok("야간 스플릿도 체류시간 합(span) 기준 제안", BreakRule.suggestBreakMinutes((1800 - 1320) + 240) == 60);

    // ---- [7] Shift 시작=종료·자정 넘김
    Shift eqShift = new Shift("e", "w", "2026-12-07", 9 * 60, 9 * 60, 0);
    ok("시작=종료 → 0분(24시간 아님)", eqShift.spanMinutes() == 0 && eqShift.workedMinutes() == 0 && eqShift.rawNightMinutes() == 0);
    eq("시작=종료 시간 표시", "09:00~09:00", eqShift.timeLabel());
    Shift ovShift = new Shift("o", "w", "2026-12-07", 22 * 60, 2 * 60, 0);
    ok("22:00~02:00(종료<시작) → 240분·야간 240분", ovShift.spanMinutes() == 240 && ovShift.workedMinutes() == 240 && ovShift.rawNightMinutes() == 240 && "22:00~익일 02:00".equals(ovShift.timeLabel()));
    Shift ov24 = new Shift("o2", "w", "2026-12-07", 9 * 60, 33 * 60, 60);
    ok("09:00~익일 09:00(24h) 휴게 60 → 1380분", ov24.spanMinutes() == 1440 && ov24.workedMinutes() == 1380);

    // ---- [8] DocumentParser 오탐·거대 텍스트
    DocumentParser.Parsed fp1 = DocumentParser.parse("근로계약서\n근무지 주소: 서울시 강남구\n시급: 10,700원");
    eq("근무지 주소 → 근무지 이름으로 오인 안 함", null, fp1.workplaceName);
    DocumentParser.Parsed fp2 = DocumentParser.parse("근무지 근무요일: 월~금\n시급 10,700원");
    eq("근무지 근무요일 → 이름 오인 안 함", null, fp2.workplaceName);
    eq("근무지 근무요일 줄의 요일은 읽음", "월,화,수,목,금", fp2.daysLabel());
    DocumentParser.Parsed fp3 = DocumentParser.parse("급여명세서\n근무지 주소: 서울 강남구\n근무지명: 카페\n시급 10,320원");
    eq("주소 줄을 건너뛰고 근무지명을 읽음", "카페", fp3.workplaceName);
    DocumentParser.Parsed fp4 = DocumentParser.parse("근로계약서\n(근무지) ○○편의점\n근무요일 (월,화,수,목,금)\n시급 10,320원");
    eq("괄호 라벨 (근무지) 이름", "○○편의점", fp4.workplaceName);
    DocumentParser.Parsed fp5 = DocumentParser.parse("급여명세서\n근무지:\n시급 10,320원");
    eq("빈 근무지 라벨이 다음 줄 시급을 먹지 않음", null, fp5.workplaceName);
    eq("빈 라벨 뒤 시급은 그대로 읽음", Long.valueOf(10320), fp5.hourlyWage);
    String hugeDoc = repeat("시급 10,320원 근무시간 09:00~18:00 사업장명: 카페\n", 6000);
    DocumentParser.Parsed hp = DocumentParser.parse(hugeDoc);
    ok("거대 글자 → 앞 100,000자만 분석 + 참고 안내", hp.notes.size() == 1 && hp.notes.get(0).contains("너무 길어") && hp.notes.get(0).contains("100,000"));
    ok("거대 글자도 정상 값은 읽음", hp.hourlyWage != null && hp.hourlyWage == 10320L && "카페".equals(hp.workplaceName));
    ok("ScanIntake: 거대 글자는 후보에서 제외(상한 공유)", !ScanIntake.looksLikeDocument(hugeDoc) && DocumentParser.MAX_TEXT_CHARS == 100000);
    ok("ScanIntake: 정상 급여명세서 후보", ScanIntake.looksLikeDocument("급여명세서\n사업장명: 카페\n시급: 10,320원\n근무시간 09:00~18:00"));
    ok("DocumentParser: 상한 상수", parserSrc.contains("MAX_TEXT_CHARS = 100_000") && parserSrc.contains("WORKPLACE_FIELD_WORDS"));

    // ---- [9] PayCalculator 심층 회귀 (스플릿·자정 넘김·경계 주·해 넘김·공제)
    Workplace pw = baseWorkplace("w", "가게", 10700);
    pw.fivePlus = true;
    // 스플릿 + 자정 넘김: 09:00~13:00 + 22:00~02:00 = 8h, 야간 4h
    List<Shift> sp1 = new ArrayList<>();
    sp1.add(new Shift("a", "w", "2026-12-07", 9 * 60, 13 * 60, 0));
    sp1.add(new Shift("b", "w", "2026-12-07", 22 * 60, 26 * 60, 0));
    PayCalculator.Result rsp1 = PayCalculator.calculate(list(pw), sp1, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    ok("스플릿 야간 4+4h: 480분·연장 0·야간 240", rsp1.minutes == 480 && rsp1.overtimeMinutes == 0 && rsp1.nightMinutes == 240);
    ok("스플릿 야간 4+4h 금액", rsp1.basePay == 85600L && rsp1.nightExtra == 21400L && rsp1.gross == 107000L);
    // 스플릿 5+5h(09~14, 18~23) → 10h, 연장 2h, 야간 1h
    List<Shift> sp2 = new ArrayList<>();
    sp2.add(new Shift("a", "w", "2026-12-07", 9 * 60, 14 * 60, 0));
    sp2.add(new Shift("b", "w", "2026-12-07", 18 * 60, 23 * 60, 0));
    PayCalculator.Result rsp2 = PayCalculator.calculate(list(pw), sp2, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    ok("스플릿 5+5h: 600분·연장 120·야간 60", rsp2.minutes == 600 && rsp2.overtimeMinutes == 120 && rsp2.nightMinutes == 60);
    ok("스플릿 5+5h 금액(연장 10,700·야간 5,350·세전 123,050)", rsp2.overtimeExtra == 10700L && rsp2.nightExtra == 5350L && rsp2.gross == 123050L);
    // 휴일 스플릿 5+5h(성탄절) → 8h 이내 480·초과 120, 연장 0
    List<Shift> sp3 = new ArrayList<>();
    sp3.add(new Shift("a", "w", "2026-12-25", 9 * 60, 14 * 60, 0));
    sp3.add(new Shift("b", "w", "2026-12-25", 16 * 60, 21 * 60, 0));
    PayCalculator.Result rsp3 = PayCalculator.calculate(list(pw), sp3, LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 26));
    ok("휴일 스플릿 10h: 휴일 480·초과 120·연장 0", rsp3.holidayMinutes == 480 && rsp3.holidayOverMinutes == 120 && rsp3.overtimeMinutes == 0);
    ok("휴일 스플릿 10h 금액(가산 64,200·세전 171,200)", rsp3.holidayExtra == 64200L && rsp3.gross == 171200L);
    // 휴일 야간 12h(18:00~익일 06:00, 휴게 60) → 야간 480·휴일 480+180·연장 0
    List<Shift> sp4 = new ArrayList<>();
    sp4.add(new Shift("a", "w", "2026-12-25", 18 * 60, 30 * 60, 60));
    PayCalculator.Result rsp4 = PayCalculator.calculate(list(pw), sp4, LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 26));
    ok("휴일 야간 12h: 660분·야간 480·휴일 480+180·연장 0", rsp4.minutes == 660 && rsp4.nightMinutes == 480 && rsp4.holidayMinutes == 480 && rsp4.holidayOverMinutes == 180 && rsp4.overtimeMinutes == 0);
    ok("휴일 야간 12h 금액(휴일 74,900·야간 42,800·세전 235,400)", rsp4.holidayExtra == 74900L && rsp4.nightExtra == 42800L && rsp4.gross == 235400L);
    // 5인 미만이면 같은 휴일 야간에도 가산 없음
    Workplace pwMinus = baseWorkplace("w", "가게", 10700);
    PayCalculator.Result rsp4m = PayCalculator.calculate(list(pwMinus), sp4, LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 26));
    ok("5인 미만 휴일 야간 → 가산 0, 기본급만", rsp4m.overtimeExtra == 0 && rsp4m.nightExtra == 0 && rsp4m.holidayExtra == 0 && rsp4m.nightMinutes == 0 && rsp4m.holidayMinutes == 0 && rsp4m.gross == 117700L);
    // 6일(월~금 8h + 토 22~06 8h) = 48h → 주 40h 초과 480분, 야간 480, 주휴 40h 상한
    LocalDate wmon = LocalDate.of(2026, 12, 7);
    List<Shift> six = new ArrayList<>();
    for (int i = 0; i < 5; i++) six.add(new Shift("d" + i, "w", wmon.plusDays(i).toString(), 9 * 60, 17 * 60, 0));
    six.add(new Shift("sat", "w", wmon.plusDays(5).toString(), 22 * 60, 30 * 60, 0));
    PayCalculator.Result rsix = PayCalculator.calculate(list(pw), six, wmon, wmon.plusWeeks(1));
    ok("6일 48h: 2880분·연장 480·야간 480", rsix.minutes == 2880 && rsix.overtimeMinutes == 480 && rsix.nightMinutes == 480);
    ok("6일 48h 금액(기본 513,600·연장 42,800·야간 42,800·주휴 85,600·세전 684,800)", rsix.basePay == 513600L && rsix.overtimeExtra == 42800L && rsix.nightExtra == 42800L && rsix.weeklyAllowance == 85600L && rsix.gross == 684800L);
    PayCalculator.Result rsixm = PayCalculator.calculate(list(pwMinus), six, wmon, wmon.plusWeeks(1));
    ok("6일 48h 5인 미만 → 가산 0·주휴 85,600·세전 599,200", rsixm.overtimeMinutes == 0 && rsixm.nightMinutes == 0 && rsixm.gross == 599200L);
    // 경계 주: 12/1~12/6(일요일 12/6 전날까지)에는 온전한 주가 없어 주휴·주 40h 연장 없음
    List<Shift> b6 = new ArrayList<>();
    for (int i = 0; i < 5; i++) b6.add(weekShift("b" + i, "w", LocalDate.of(2026, 11, 30), i + 1, 8)); // 12/1~12/5 8h
    PayCalculator.Result rb6 = PayCalculator.calculate(list(pw), b6, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6));
    ok("12/1~12/6 온전한 주 없음 → 주휴 0·주 40h 연장 0", rb6.weeklyAllowance == 0L && rb6.overtimeMinutes == 0 && rb6.weeks.isEmpty() && rb6.minutes == 2400);
    PayCalculator.Result rb7 = PayCalculator.calculate(list(pw), b6, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7));
    ok("12/1~12/7(일요일 12/6 포함) → 11/30~12/6 온전한 주 주휴 85,600", rb7.weeklyAllowance == 85600L && rb7.weeks.size() == 1 && "2026-11-30~2026-12-06".equals(rb7.weeks.get(0).start + "~" + rb7.weeks.get(0).end));
    // 해를 넘기는 정산 기간(12/25 시작)
    eq("해 넘김 안내 문구", "정산 기간이 2026·2027년에 걸쳐 있습니다(2026년·2027년 기준). 2026년 최저시급 10,320원 · 2027년 최저시급 10,700원을 각 근무일의 연도 기준으로 확인합니다.",
        PayRules.crossYearMinWageNotice(cyr[0], cyr[1]));
    ok("2028년까지 걸쳐도 고시 있는 2027 기준만", PayRules.crossYearMinWageNotice(LocalDate.of(2027, 12, 25), LocalDate.of(2028, 1, 25)).contains("2027년 기준") && !PayRules.crossYearMinWageNotice(LocalDate.of(2027, 12, 25), LocalDate.of(2028, 1, 25)).contains("2028년 최저시급"));
    List<PayCycle.Week> cywks = PayCycle.allowanceWeeksIn(cyr[0], cyr[1]);
    eq("12/25~1/24 온전한 주 5개", 5, cywks.size());
    eq("12/25 기간 첫 주 12/21~12/27", "2026-12-21~2026-12-27", cywks.get(0).start + "~" + cywks.get(0).end);
    eq("12/25 기간 마지막 주 1/18~1/24", "2027-01-18~2027-01-24", cywks.get(4).start + "~" + cywks.get(4).end);
    LocalDate[] nov25 = PayCycle.rangeFor(2026, 11, 25);
    Set<String> wkSeen = new HashSet<>();
    boolean wkOverlap = false;
    for (PayCycle.Week k : PayCycle.allowanceWeeksIn(nov25[0], nov25[1])) if (!wkSeen.add(k.start.toString())) wkOverlap = true;
    for (PayCycle.Week k : cywks) if (!wkSeen.add(k.start.toString())) wkOverlap = true;
    ok("11/25 기간과 12/25 기간의 온전한 주가 겹치지 않음", !wkOverlap);
    // 해 넘김 기간의 주휴·최저임금 경고
    Workplace cyw2 = baseWorkplace("w", "가게", 10320);
    List<Shift> cys2 = new ArrayList<>();
    cys2.add(new Shift("a", "w", "2026-12-28", 9 * 60, 17 * 60, 0));
    cys2.add(new Shift("b", "w", "2027-01-04", 9 * 60, 17 * 60, 0));
    PayCalculator.Result cyrRes = PayCalculator.calculate(list(cyw2), cys2, cyr[0], cyr[1]);
    ok("해 넘김 기간: 2027 근무에만 10,700원 경고", cyrRes.minWageSpanNotice != null && cyrRes.warnings.size() == 1 && cyrRes.warnings.get(0).contains("2027년 최저시급 10,700원"));
    // 주휴 15시간 경계 + 소수점 반올림
    ok("주휴 901분×10,700 → 32,136(원 단위 반올림)", PayCalculator.weeklyAllowanceFor(901, 10700) == 32136L);
    ok("주휴 40h 상한@10,700 = 85,600", PayCalculator.weeklyAllowanceFor(5000, 10700) == 85600L);
    eq("floor10(Long.MAX) 오버플로우 없음", 9223372036854775800L, PayCalculator.floor10(Long.MAX_VALUE));
    // 4대보험·3.3% 항목별 버림
    PayCalculator.Deduction dIns = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 12345);
    ok("4대보험 12,345원: 연금 580·건강 440·장기요양 50·고용 110·합 1,180", dIns.pension == 580 && dIns.health == 440 && dIns.longTermCare == 50 && dIns.employment == 110 && dIns.total == 1180);
    PayCalculator.Deduction d33 = PayCalculator.deductionsFor(PayRules.TAX_FREELANCE, 12345);
    ok("3.3% 12,345원: 소득세 370·지방세 30·합 400", d33.incomeTax == 370 && d33.localTax == 30 && d33.total == 400);
    ok("pctFloor10 0 이하 → 0", PayCalculator.pctFloor10(0, 4.75) == 0 && PayCalculator.pctFloor10(1000, 0) == 0 && PayCalculator.pctFloor10(-5, 4.75) == 0);
    ok("장기요양은 건강보험료(10원 절사 후)의 13.14%", PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 1_000_010).longTermCare == 4720L);

    // ---- [10] AppUpdater 403→302 / 200 HTML 폴백 / 손상 APK / 시계 역행
    eq("tagFromReleaseLocation HTML 꼬리에서 태그만", "v0.0.4", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PayCal/releases/tag/v0.0.4\">x"));
    String htmlCanonical = "<!DOCTYPE html><html><head><link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.4\"></head><body></body></html>";
    eq("tagFromHtml canonical 링크", "v0.0.4", AppUpdater.tagFromHtml(htmlCanonical));
    eq("tagFromHtml 상대 경로 anchor", "v0.0.5", AppUpdater.tagFromHtml("<a href=\"/WaraGe/PayCal/releases/tag/v0.0.5\">x</a>"));
    eq("tagFromHtml 태그 없으면 null", null, AppUpdater.tagFromHtml("<html><body>no release</body></html>"));
    ok("snoozeActive 같은 버전·24h 안", AppUpdater.snoozeActive("0.0.4", "0.0.4", 1_000_000L, 1_000_000L - 1000L));
    ok("snoozeActive 지났으면 false", !AppUpdater.snoozeActive("0.0.4", "0.0.4", 1_000_000L, 1_000_000L + 1L));
    ok("snoozeActive 다른 버전 false", !AppUpdater.snoozeActive("0.0.5", "0.0.4", 1_000_000L, 1_000_000L - 1000L));
    ok("snoozeActive 시계가 24h 넘게 뒤로 가면 false", !AppUpdater.snoozeActive("0.0.4", "0.0.4", 1_000_000_000L, 1_000_000_000L - AppUpdater.SNOOZE_MS - 1L));
    long clock = 1_800_000_000_000L;
    ok("시계 역행(now<last) → shouldAutoCheck 한 번은 true", AppUpdater.shouldAutoCheck(clock, true, clock - 60_000L));
    ok("역행 후 저장 시각이 과거여도 그다음 실행은 24h 대기", !AppUpdater.shouldAutoCheck(clock - 60_000L, true, clock - 60_000L + 5_000L));
    ok("UpdatePopup 시계 역행 → 한 번은 확인", UpdatePopup.shouldCheckOnLaunch(true, clock, true, clock - 60_000L));
    ok("UpdatePopup 역행 후 재실행은 대기", !UpdatePopup.shouldCheckOnLaunch(true, clock - 60_000L, true, clock - 60_000L + 5_000L));
    // pendingState
    ok("pendingState: 없음 → NONE", AppUpdater.pendingState("", true, true, "0.0.3") == AppUpdater.PENDING_NONE);
    ok("pendingState: 잘못된 이름 → CLEAR", AppUpdater.pendingState("../x.apk", false, true, "0.0.3") == AppUpdater.PENDING_CLEAR);
    ok("pendingState: 파일 없음 → CLEAR", AppUpdater.pendingState("PayCal-0.0.4.apk", true, false, "0.0.3") == AppUpdater.PENDING_CLEAR);
    ok("pendingState: 이미 설치한 버전 → CLEAR", AppUpdater.pendingState("PayCal-0.0.4.apk", true, true, "0.0.4") == AppUpdater.PENDING_CLEAR);
    ok("pendingState: 새 버전 파일 있음 → USE", AppUpdater.pendingState("PayCal-0.0.4.apk", true, true, "0.0.3") == AppUpdater.PENDING_USE);
    // storeVerifiedApk·fileMatchesSha256·손상 .part 삭제
    File tmpDir = null;
    try {
      tmpDir = Files.createTempDirectory("paycal-upd-").toFile();
      File oldApk = new File(tmpDir, "PayCal-0.0.3.apk");
      Files.write(oldApk.toPath(), "old".getBytes(StandardCharsets.UTF_8));
      File stalePart = new File(tmpDir, "PayCal-0.0.4.apk.part");
      Files.write(stalePart.toPath(), "partial".getBytes(StandardCharsets.UTF_8));
      byte[] apkBytes = "fake-apk-bytes-v4".getBytes(StandardCharsets.UTF_8);
      File stored = AppUpdater.storeVerifiedApk(tmpDir, "PayCal-0.0.4.apk", apkBytes);
      ok("storeVerifiedApk 저장 성공", stored.isFile() && stored.length() == apkBytes.length && !stalePart.exists() && !oldApk.exists());
      ok("storeVerifiedApk .part 남지 않음", !new File(tmpDir, "PayCal-0.0.4.apk.part").exists());
      String apkSha = AppUpdater.sha256Hex(apkBytes);
      ok("fileMatchesSha256 일치", AppUpdater.fileMatchesSha256(stored, apkSha));
      byte[] corrupt = stored.getAbsoluteFile() == null ? null : apkBytes.clone();
      corrupt[0] ^= 0x7f;
      Files.write(stored.toPath(), corrupt);
      ok("손상된 캐시 APK → SHA 불일치(false)로 삭제 대상", !AppUpdater.fileMatchesSha256(stored, apkSha));
      ok("fileMatchesSha256 없는 파일·잘못된 해시 → false", !AppUpdater.fileMatchesSha256(new File(tmpDir, "none.apk"), apkSha) && !AppUpdater.fileMatchesSha256(stored, "xyz"));
      // 실패한 쓰기는 기존 APK를 지우지 않고 .part만 삭제한다
      Files.write(stored.toPath(), apkBytes);
      final File openFail = new File(tmpDir, "PayCal-0.0.4.apk.part");
      boolean threw = false;
      try {
        AppUpdater.storeVerifiedApk(tmpDir, "PayCal-0.0.4.apk", apkBytes, new AppUpdater.StreamOpener() {
          @Override public java.io.FileOutputStream open(File f) throws IOException {
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            o.write(1);
            o.close();
            throw new IOException("disk full");
          }
        });
      } catch (IOException e) {
        threw = true;
      }
      ok("쓰기 실패 → IOException·.part 삭제·기존 APK 유지", threw && !openFail.exists() && stored.isFile() && stored.length() == apkBytes.length);
    } catch (IOException e) {
      ok("storeVerifiedApk 테스트 IOException: " + e.getMessage(), false);
    } finally {
      if (tmpDir != null) {
        File[] kids = tmpDir.listFiles();
        if (kids != null) for (File f : kids) f.delete();
        tmpDir.delete();
      }
    }
    // 로컬 HTTP 테스트 서버로 403→302, 200 HTML 폴백, 다운로드 검증
    Map<String, String[]> routes = new HashMap<>();
    routes.put("/api403", new String[] {"403 Forbidden", "", "rate limited"});
    routes.put("/latest302", new String[] {"302 Found", "https://github.com/WaraGe/PayCal/releases/tag/v0.0.4", ""});
    routes.put("/api200bad", new String[] {"200 OK", "", "<html>rate limited</html>"});
    routes.put("/latest200html", new String[] {"200 OK", "", htmlCanonical.replace("v0.0.4", "v0.0.5")});
    routes.put("/apiok", new String[] {"200 OK", "", "{\"tag_name\":\"v0.0.6\",\"name\":\"PayCal v0.0.6\",\"body\":\"note\",\"html_url\":\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.6\",\"assets\":[]}"});
    routes.put("/failapi", new String[] {"403 Forbidden", "", ""});
    routes.put("/dl", new String[] {"200 OK", "", "abc"});
    routes.put("/dlredir", new String[] {"302 Found", "/dl", ""});
    routes.put("/dlhtml", new String[] {"200 OK", "", "<html>login page</html>"});
    MiniHttp http = MiniHttp.start(routes);
    if (http == null) {
      ok("로컬 HTTP 테스트 서버 시작", false);
    } else {
      try {
        AppUpdater.CheckResult f1 = AppUpdater.fetchLatestFromUrls(http.url("/api403"), http.url("/latest302"));
        ok("403 → 302 폴백 릴리스 v0.0.4", f1.ok && f1.release != null && "0.0.4".equals(f1.release.version) && "v0.0.4".equals(f1.release.tag) && "".equals(f1.release.body));
        AppUpdater.Asset fa = f1.release == null ? null : AppUpdater.pickApkAsset(f1.release, "0.0.4");
        ok("403 → 302 폴백 자산 URL 규칙", fa != null && "https://github.com/WaraGe/PayCal/releases/download/v0.0.4/PayCal-0.0.4.apk".equals(fa.url));
        AppUpdater.CheckResult f2 = AppUpdater.fetchLatestFromUrls(http.url("/api200bad"), http.url("/latest200html"));
        ok("API 200 HTML(비JSON) → 200 HTML 페이지 폴백 v0.0.5", f2.ok && f2.release != null && "0.0.5".equals(f2.release.version));
        AppUpdater.CheckResult f3 = AppUpdater.fetchLatestFromUrls(http.url("/failapi"), http.url("/missing"));
        ok("API·웹 모두 실패 → 두 실패 사유 포함", !f3.ok && f3.error != null && f3.error.contains("HTTP 403") && f3.error.contains("redirect HTTP 404"));
        AppUpdater.CheckResult f4 = AppUpdater.fetchLatestFromUrls(http.url("/apiok"), http.url("/latest302"));
        ok("API 정상이면 API 릴리스(v0.0.6)를 사용", f4.ok && f4.release != null && "0.0.6".equals(f4.release.version) && "note".equals(f4.release.body));
        byte[] b1 = AppUpdater.downloadBytes(http.url("/dl"));
        ok("downloadBytes 200 본문", b1 != null && "abc".equals(new String(b1, StandardCharsets.UTF_8)));
        byte[] b2 = AppUpdater.downloadBytes(http.url("/dlredir"));
        ok("downloadBytes 302 리다이렉트 따라감", b2 != null && "abc".equals(new String(b2, StandardCharsets.UTF_8)));
        ok("downloadBytes 404 → null", AppUpdater.downloadBytes(http.url("/missing")) == null);
        byte[] b3 = AppUpdater.downloadBytes(http.url("/dlhtml"));
        ok("downloadBytes 200 HTML → SHA 검증에서 거부", b3 != null && !AppUpdater.verifySha256(b3, sha256("abc")));
      } finally {
        http.close();
      }
    }
    ok("UpdateCenter: 손상 APK 파일 삭제 연결", read("src/dev/warage/paycal/UpdateCenter.java").contains("AppUpdater.fileMatchesSha256(pending, sha)")
        && read("src/dev/warage/paycal/UpdateCenter.java").contains("pending.delete()"));

    // ---- [11] WCAG 2.2 비텍스트(3:1)·텍스트(4.5:1) 대비
    Map<String, Integer> lc = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc = colorMap(read("res/values-night/colors.xml"));
    eq("라이트 cal_sunday #FFC62828", 0xFFC62828, (int) lc.get("cal_sunday"));
    eq("라이트 cal_holiday_text #FFC62828", 0xFFC62828, (int) lc.get("cal_holiday_text"));
    eq("라이트 op_slider_track #FF6E8096", 0xFF6E8096, (int) lc.get("op_slider_track"));
    eq("다크 op_choice_stroke #FF64758C", 0xFF64758C, (int) dc.get("op_choice_stroke"));
    eq("다크 op_slider_track #FF667790", 0xFF667790, (int) dc.get("op_slider_track"));
    String[] nonText = {"op_choice_stroke|op_choice_fill", "op_choice_stroke|op_surface", "op_slider_track|op_surface", "op_slider_track|op_choice_fill",
        "op_primary|op_choice_fill", "op_success|op_choice_fill", "op_primary|op_surface", "op_success|op_surface"};
    for (String pair : nonText) {
      String[] p = pair.split("\\|");
      ok("라이트 비텍스트 " + pair + " ≥ 3", Palette.contrastRatio(lc.get(p[0]), lc.get(p[1])) >= 3.0);
      ok("다크 비텍스트 " + pair + " ≥ 3", Palette.contrastRatio(dc.get(p[0]), dc.get(p[1])) >= 3.0);
    }
    ok("라이트 cal_sunday on op_surface_high ≥ 4.5", Palette.contrastRatio(lc.get("cal_sunday"), lc.get("op_surface_high")) >= 4.5);
    ok("다크 cal_sunday on op_surface_high ≥ 4.5", Palette.contrastRatio(dc.get("cal_sunday"), dc.get("op_surface_high")) >= 4.5);
    ok("라이트/다크 cal_sunday on cal_cell_today_bg ≥ 4.5", Palette.contrastRatio(lc.get("cal_sunday"), lc.get("cal_cell_today_bg")) >= 4.5
        && Palette.contrastRatio(dc.get("cal_sunday"), dc.get("cal_cell_today_bg")) >= 4.5);
    ok("라이트/dark op_choice_stroke on op_choice_fill ≥ 3 (v0.0.4 ※다크 2.90 수정)", Palette.contrastRatio(lc.get("op_choice_stroke"), lc.get("op_choice_fill")) >= 3.0
        && Palette.contrastRatio(dc.get("op_choice_stroke"), dc.get("op_choice_fill")) >= 3.0);

    // ---- [12] 360dp 좁은 화면·6개 언어 문서·버전
    ok("360dp: 달력 칸 내용폭 양수·공휴일 폭 ≤ 칸", NarrowLayout.calendarCellContentWidthDp(360) > 36f && NarrowLayout.calendarHolidayMaxWidthDp(360) <= NarrowLayout.calendarCellContentWidthDp(360));
    ok("360dp: 카드 내용폭 288dp·두 칸 통계 140dp 이상", NarrowLayout.cardContentWidthDp(360) == 288f && (NarrowLayout.cardContentWidthDp(360) / 2f) >= 140f);
    ok("360dp: 목표 막대·통계는 전체 너비·줄바꿈 허용", mainSrc.contains("box.addView(track, new LinearLayout.LayoutParams(-1, dp(10)))")
        && mainSrc.contains("TextView label = textLabel(g.label(), Views.CAPTION, R.color.op_text_secondary, true);"));
    String[] readmesV4 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean allV4 = true;
    for (String r : readmesV4) {
      String body = read(r);
      if (!body.contains("v0.0.4") && !body.contains("0.0.4")) allV4 = false;
      for (String other : readmesV4) if (!r.equals(other) && !body.contains("](" + other + ")")) allV4 = false;
    }
    ok("6개 언어 README 모두 v0.0.4 + 상호 링크", allV4);
    ok("CHANGELOG v0.0.4·릴리스 노트 존재", read("CHANGELOG.md").contains("## v0.0.4") && read("docs/releases/v0.0.4.md").contains("versionCode 4"));
    ok("AppUpdater.USER_AGENT 0.2.6", AppUpdater.USER_AGENT.equals("PayCal/0.3.2"));
    ok("run-tests.sh: v0.0.4 새 클래스 포함", read("tests/run-tests.sh").contains("BackupValidator.java") && read("tests/run-tests.sh").contains("PayStats.java"));
  }

  // ---------------------------------------------------------------- M. v0.0.5 audit & features

  private static boolean hasLoneSurrogate(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))) return true;
        i++;
      } else if (Character.isLowSurrogate(c)) {
        return true;
      }
    }
    return false;
  }

  private static void v005FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String parserSrc = read("src/dev/warage/paycal/DocumentParser.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    LocalDate mon = LocalDate.of(2026, 12, 7);
    Workplace w = baseWorkplace("w", "카페", 10320);

    // ---- [1] WeeklyAudit — 주별 주휴 브레이크다운·누수 점검
    List<Shift> s20 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s20.add(weekShift("a" + i, "w", mon, i, 4)); // 20h
    PayCalculator.Result r20 = PayCalculator.calculate(list(w), s20, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary a20 = WeeklyAudit.of(r20, list(w));
    ok("주휴 점검: 20h 개근 → ELIGIBLE·기회/누수 없음", a20.weeks.size() == 1 && a20.weeks.get(0).status == WeeklyAudit.STATUS_ELIGIBLE
        && a20.eligibleWeeks == 1 && !a20.hasLeak() && a20.earned == 41280L && a20.forfeited == 0L && a20.opportunity == 0L);
    eq("주휴 점검: 20h 한 줄 요약", "주휴 1주 · 41,280원 · 누수 없음", a20.headline());
    ok("주휴 점검: 누수 없음 안내", a20.detail().contains("모든 주가 15시간 이상") && a20.weeks.get(0).reason().isEmpty() && a20.weeks.get(0).hint().isEmpty());
    eq("주휴 점검: 주차 요약 줄", "1주차 12/7~12/13 · 20시간 · 주휴 41,280원", a20.weeks.get(0).summaryLine());
    ok("주휴 점검: 근무지 행 사유", a20.weeks.get(0).rows.get(0).status == WeeklyAudit.STATUS_ELIGIBLE && a20.weeks.get(0).rows.get(0).reason.equals("15시간 이상 · 개근"));

    // 14시간 54분(894분) → 6분 부족
    List<Shift> s894 = new ArrayList<>();
    s894.add(new Shift("b1", "w", mon.toString(), 9 * 60, 9 * 60 + 474, 0));
    s894.add(new Shift("b2", "w", mon.plusDays(1).toString(), 9 * 60, 9 * 60 + 420, 0));
    PayCalculator.Result r894 = PayCalculator.calculate(list(w), s894, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary a894 = WeeklyAudit.of(r894, list(w));
    WeeklyAudit.Week w894 = a894.weeks.get(0);
    ok("주휴 점검: 894분 → SHORT·6분 부족·기회 30,960원", w894.status == WeeklyAudit.STATUS_SHORT && w894.primary.shortMinutes == 6
        && w894.opportunity == 30960L && w894.reason().equals("15시간까지 6분 부족"));
    eq("주휴 점검: 부족 안내 문장", "'카페'에서 6분 더 일하면 주휴수당 30,960원", w894.hint());
    ok("주휴 점검: 894분 요약(headline·detail)", a894.opportunityWeeks == 1 && a894.opportunity == 30960L && a894.hasLeak()
        && a894.headline().equals("주휴 0원 · 15시간 부족 1주(더 일하면 최대 +30,960원)")
        && a894.detail().contains("12/7~12/13 · '카페'에서 6분 더 일하면 주휴수당 30,960원"));
    eq("주휴 점검: 894분 주차 줄", "1주차 12/7~12/13 · 14시간 54분 · 15시간까지 6분 부족 · 주휴 기회 30,960원", w894.summaryLine());

    // 경계: 899분(1분 부족) ↔ 정확히 900분(3일 6h+6h+3h)
    List<Shift> s899 = new ArrayList<>();
    s899.add(new Shift("c1", "w", mon.toString(), 9 * 60, 15 * 60, 0));
    s899.add(new Shift("c2", "w", mon.plusDays(1).toString(), 9 * 60, 15 * 60, 0));
    s899.add(new Shift("c3", "w", mon.plusDays(2).toString(), 9 * 60, 9 * 60 + 179, 0));
    PayCalculator.Result r899 = PayCalculator.calculate(list(w), s899, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary a899 = WeeklyAudit.of(r899, list(w));
    ok("주휴 경계: 899분 → 1분 부족·기회 30,960원", r899.minutes == 899 && r899.weeklyAllowance == 0L
        && a899.weeks.get(0).status == WeeklyAudit.STATUS_SHORT && a899.weeks.get(0).primary.shortMinutes == 1 && a899.opportunity == 30960L);
    List<Shift> s900 = new ArrayList<>();
    for (Shift s : s899) s900.add(s.copy());
    s900.get(2).endMin = 9 * 60 + 180; // 12:00 → 900분
    PayCalculator.Result r900 = PayCalculator.calculate(list(w), s900, mon, mon.plusWeeks(1));
    ok("주휴 경계: 정확히 900분 → ELIGIBLE 30,960원", r900.minutes == 900 && r900.weeklyAllowance == 30960L
        && WeeklyAudit.of(r900, list(w)).weeks.get(0).status == WeeklyAudit.STATUS_ELIGIBLE);

    // 결근(16h) → ABSENT·놓친 주휴 33,024원
    List<Shift> sAbs = new ArrayList<>();
    for (int i = 0; i < 5; i++) sAbs.add(weekShift("d" + i, "w", mon, i, 4));
    sAbs.get(2).absent = true;
    PayCalculator.Result rAbs = PayCalculator.calculate(list(w), sAbs, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary aAbs = WeeklyAudit.of(rAbs, list(w));
    WeeklyAudit.Week wAbs = aAbs.weeks.get(0);
    ok("주휴 점검: 결근 16h → ABSENT·놓친 주휴 33,024원", wAbs.status == WeeklyAudit.STATUS_ABSENT && wAbs.forfeited == 33024L
        && wAbs.primary.forfeited == 33024L && wAbs.reason().equals("결근 1일로 주휴 제외"));
    eq("주휴 점검: 결근 누수 안내", "'카페'은 결근 1일 때문에 주휴수당 33,024원을 못 받았습니다", wAbs.hint());
    ok("주휴 점검: 결근 headline·detail·absentWeeks", aAbs.forfeited == 33024L && aAbs.absentWeeks == 1
        && aAbs.headline().equals("주휴 0원 · 놓친 주휴 33,024원") && aAbs.detail().contains("놓친 주휴 33,024원") && aAbs.opportunity == 0L);

    // 결근 + 지각 조합: 16h + 1h 지각 → 총 15h인데 개근이 깨져 0원
    List<Shift> mix = new ArrayList<>();
    for (int i = 0; i < 5; i++) mix.add(weekShift("m" + i, "w", mon, i, 4));
    mix.get(4).absent = true;
    mix.get(3).startMin = 10 * 60; // 목요일 1시간 지각 → 3h
    PayCalculator.Result rMix = PayCalculator.calculate(list(w), mix, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary aMix = WeeklyAudit.of(rMix, list(w));
    ok("결근+지각(총 15h): 개근 깨져 주휴 0·놓친 주휴 30,960원", rMix.minutes == 900 && rMix.weeklyAllowance == 0L && !rMix.weeks.get(0).fullAttendance
        && aMix.weeks.get(0).status == WeeklyAudit.STATUS_ABSENT && aMix.forfeited == 30960L && aMix.weeks.get(0).reason().equals("결근 1일로 주휴 제외"));
    // 지각만(1시간) → 주 19h 개근 유지, 주휴는 19h 기준으로 줄어든다
    List<Shift> late = new ArrayList<>();
    for (int i = 0; i < 5; i++) late.add(weekShift("l" + i, "w", mon, i, 4));
    late.get(2).startMin = 10 * 60;
    PayCalculator.Result rLate = PayCalculator.calculate(list(w), late, mon, mon.plusWeeks(1));
    ok("지각 1시간 → 주 19h 개근 유지·주휴 39,216원(1140분 기준)", rLate.minutes == 1140 && rLate.weeklyAllowance == 39216L
        && rLate.weeks.get(0).fullAttendance && rLate.weeks.get(0).anyEligible);

    // 주휴 제외 설정: 15h 이상이면 놓친 금액 표시, 15h 미만이면 기회도 없다
    Workplace noW = baseWorkplace("w", "카페", 10320);
    noW.weeklyAllowance = false;
    PayCalculator.Result rDis = PayCalculator.calculate(list(noW), s20, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary aDis = WeeklyAudit.of(rDis, list(noW));
    ok("주휴 점검: 제외 설정 20h → DISABLED·놓친 주휴 41,280원·기회 없음", aDis.weeks.get(0).status == WeeklyAudit.STATUS_DISABLED
        && aDis.weeks.get(0).forfeited == 41280L && aDis.weeks.get(0).opportunity == 0L && aDis.disabledWeeks == 1);
    eq("주휴 점검: 제외 설정 사유", "주휴 제외 설정", aDis.weeks.get(0).reason());
    ok("주휴 점검: 제외 설정 안내", aDis.weeks.get(0).hint().contains("'카페'이 15시간 이상 일했지만 주휴수당이 꺼져 있어 41,280원을 못 받았습니다"));
    List<Shift> ten = new ArrayList<>();
    ten.add(weekShift("t1", "w", mon, 0, 5));
    ten.add(weekShift("t2", "w", mon, 1, 5));
    WeeklyAudit.Summary aDis10 = WeeklyAudit.of(PayCalculator.calculate(list(noW), ten, mon, mon.plusWeeks(1)), list(noW));
    ok("주휴 점검: 제외 설정 10h → 기회 없음·놓친 금액 0", aDis10.weeks.get(0).status == WeeklyAudit.STATUS_DISABLED
        && aDis10.opportunity == 0L && aDis10.forfeited == 0L && aDis10.weeks.get(0).hint().isEmpty());
    // 결근 + 제외 설정
    Workplace noW2 = baseWorkplace("w", "카페", 10320);
    noW2.weeklyAllowance = false;
    WeeklyAudit.Summary aAbsDis = WeeklyAudit.of(PayCalculator.calculate(list(noW2), sAbs, mon, mon.plusWeeks(1)), list(noW2));
    ok("주휴 점검: 결근+제외 설정 → ABSE로 결근 사유·놓친 금액 0", aAbsDis.weeks.get(0).status == WeeklyAudit.STATUS_ABSENT
        && aAbsDis.weeks.get(0).reason().equals("결근 1일 · 주휴 제외 설정") && aAbsDis.forfeited == 0L);

    // 근무 없는 주 → EMPTY("근무 없음"), anyShift=false
    List<Shift> twoWk = new ArrayList<>(s20);
    PayCalculator.Result rTwoWk = PayCalculator.calculate(list(w), twoWk, mon, mon.plusWeeks(2));
    WeeklyAudit.Summary aTwoWk = WeeklyAudit.of(rTwoWk, list(w));
    ok("주휴 점검: 근무 없는 주 → EMPTY·anyShift false·개근 깨짐 아님", aTwoWk.weeks.size() == 2 && aTwoWk.weeks.get(1).status == WeeklyAudit.STATUS_EMPTY
        && !aTwoWk.weeks.get(1).anyShift && !rTwoWk.weeks.get(1).anyShift && aTwoWk.weeks.get(1).reason().equals("근무 없음")
        && aTwoWk.emptyWeeks == 1 && !aTwoWk.hasLeak());
    eq("주휴 점검: 근무 없는 주 요약 줄", "2주차 12/14~12/20 · 근무 없음", aTwoWk.weeks.get(1).summaryLine());

    // 다중 근무지: 받는 주 + 다른 근무지 부족 기회, 기회는 합이 아니라 주당 가장 가까운 한 곳
    Workplace w1 = baseWorkplace("w1", "카페", 10320);
    Workplace w2 = baseWorkplace("w2", "편의점", 10700);
    List<Shift> multi = new ArrayList<>();
    for (int i = 0; i < 3; i++) multi.add(weekShift("mw1" + i, "w1", mon, i, 5)); // w1 15h
    for (int i = 0; i < 2; i++) multi.add(weekShift("mw2" + i, "w2", mon, 3 + i, 5)); // w2 10h
    PayCalculator.Result rMulti = PayCalculator.calculate(list(w1, w2), multi, mon, mon.plusWeeks(1));
    WeeklyAudit.Summary aMulti = WeeklyAudit.of(rMulti, list(w1, w2));
    WeeklyAudit.Week wMulti = aMulti.weeks.get(0);
    ok("주휴 점검: 다중 근무지 → 받는 주 ELIGIBLE + 다른 근무지 기회 32,100원", wMulti.status == WeeklyAudit.STATUS_ELIGIBLE
        && wMulti.allowance == 30960L && wMulti.opportunity == 32100L && wMulti.forfeited == 0L
        && wMulti.rows.get(0).status == WeeklyAudit.STATUS_ELIGIBLE && wMulti.rows.get(1).status == WeeklyAudit.STATUS_SHORT);
    ok("주휴 점검: 다중 headline·detail", aMulti.eligibleWeeks == 1 && aMulti.opportunityWeeks == 1
        && aMulti.headline().equals("주휴 1주 · 30,960원 · 15시간 부족 1주(더 일하면 최대 +32,100원)")
        && aMulti.detail().contains("'편의점'에서 5시간 더 일하면 주휴수당 32,100원")
        && wMulti.summaryLine().contains("주휴 30,960원") && wMulti.summaryLine().contains("다른 근무지 더 일하면 +32,100원"));
    Workplace sA = baseWorkplace("sa", "A가게", 10320);
    Workplace sB = baseWorkplace("sb", "B가게", 10700);
    List<Shift> twoShort = new ArrayList<>();
    twoShort.add(weekShift("ta", "sa", mon, 0, 7));
    twoShort.add(weekShift("tb", "sb", mon, 1, 7));
    WeeklyAudit.Summary aTwoShort = WeeklyAudit.of(PayCalculator.calculate(list(sA, sB), twoShort, mon, mon.plusWeeks(1)), list(sA, sB));
    ok("주휴 점검: 두 근무지 모두 짧아도 기회는 합산 아닌 최대 32,100원", aTwoShort.weeks.get(0).status == WeeklyAudit.STATUS_SHORT
        && aTwoShort.weeks.get(0).primary.shortMinutes == 480 && aTwoShort.opportunity == 32100L
        && aTwoShort.weeks.get(0).rows.get(0).opportunity == 30960L && aTwoShort.weeks.get(0).rows.get(1).opportunity == 32100L);
    // 시급 0원
    Workplace zeroW = baseWorkplace("w", "Z가게", 0);
    WeeklyAudit.Summary aZero = WeeklyAudit.of(PayCalculator.calculate(list(zeroW), s20, mon, mon.plusWeeks(1)), list(zeroW));
    ok("주휴 점검: 시급 0 → NO_WAGE·0원 안내", aZero.weeks.get(0).status == WeeklyAudit.STATUS_NO_WAGE
        && aZero.weeks.get(0).rows.get(0).reason.equals("시급이 0원이라 주휴수당 0원") && aZero.weeks.get(0).reason().equals("시급 미설정")
        && aZero.weeks.get(0).hint().contains("시급을 입력하면") && !aZero.hasLeak());

    // 해를 넘기는 정산 기간(2026-12-25~2027-01-24): 5주 판정 + 2027 시급 기회 32,100원
    LocalDate[] cyr = PayCycle.rangeFor(2026, 12, 25);
    Workplace cyW = baseWorkplace("cy", "연말가게", 10700);
    List<Shift> cyS = new ArrayList<>();
    cyS.add(new Shift("cy1", "cy", "2026-12-29", 9 * 60, 14 * 60, 0));
    cyS.add(new Shift("cy2", "cy", "2026-12-31", 9 * 60, 14 * 60, 0)); // 2주차 10h 부족
    for (int i = 0; i < 5; i++) cyS.add(new Shift("cyk" + i, "cy", LocalDate.of(2027, 1, 4).plusDays(i).toString(), 9 * 60, 13 * 60, 0)); // 3주차 20h
    PayCalculator.Result rCy = PayCalculator.calculate(list(cyW), cyS, cyr[0], cyr[1]);
    WeeklyAudit.Summary aCy = WeeklyAudit.of(rCy, list(cyW));
    ok("해 넘김 주휴 점검: 5주 중 1주 지급 42,800원·1주 5시간 부족(기회 32,100원)", aCy.weeks.size() == 5
        && aCy.weeks.get(0).status == WeeklyAudit.STATUS_EMPTY && aCy.weeks.get(1).status == WeeklyAudit.STATUS_SHORT
        && aCy.weeks.get(1).primary.shortMinutes == 300 && aCy.weeks.get(1).opportunity == 32100L
        && aCy.weeks.get(2).status == WeeklyAudit.STATUS_ELIGIBLE && aCy.weeks.get(2).allowance == 42800L
        && aCy.earned == 42800L && aCy.opportunity == 32100L);
    ok("해 넘김 주휴 점검: headline에 2026·2027 주차 포함", aCy.headline().equals("주휴 1주 · 42,800원 · 15시간 부족 1주(더 일하면 최대 +32,100원)")
        && aCy.weeks.get(1).label().equals("12/28~1/3"));
    ok("주휴 점검: null 결과 안전", WeeklyAudit.of(null, null).weeks.isEmpty()
        && WeeklyAudit.of(null, null).headline().equals("주휴 판정 대상 주가 없습니다"));

    // 주차 합계 주휴수당 int 오버풀로 보정 (30곳 × 40h × 최대 시급 1천만 원)
    List<Workplace> manyW = new ArrayList<>();
    List<Shift> manyS = new ArrayList<>();
    for (int k = 0; k < 30; k++) {
      String id = "hw" + k;
      manyW.add(baseWorkplace(id, "가게" + k, 10_000_000L));
      for (int d = 0; d < 5; d++) manyS.add(weekShift("hs" + k + "-" + d, id, mon, d, 8));
    }
    PayCalculator.Result rHuge = PayCalculator.calculate(manyW, manyS, mon, mon.plusWeeks(1));
    ok("주차 합계 주휴수당 int 넘어도 long으로 정확(30곳 × 8천만 = 24억)", rHuge.weeks.get(0).allowance == 2_400_000_000L
        && rHuge.weeklyAllowance == 2_400_000_000L && rHuge.weeks.get(0).allowance > 0);

    // ---- [2] PayStats — 필터 기준 주휴 비중 불일치 수정
    Workplace p1 = baseWorkplace("p1", "A", 10320);
    Workplace p2 = baseWorkplace("p2", "B", 10320);
    List<Shift> ps = new ArrayList<>();
    for (int i = 0; i < 5; i++) ps.add(weekShift("pm1" + i, "p1", mon, i, 4)); // p1 20h → 주휴 발생
    ps.add(weekShift("pm2", "p2", mon, 2, 8)); // p2 8h → 주휴 없음
    PayCalculator.Result prAll = PayCalculator.calculate(list(p1, p2), ps, mon, mon.plusWeeks(1));
    PayStats pAll = PayStats.of(prAll, ps, null);
    PayStats pOnly2 = PayStats.of(prAll, ps, "p2");
    PayStats pOnly1 = PayStats.of(prAll, ps, "p1");
    ok("통계 수정: 전체 주휴 비중 12.5%", pAll.weeklyAllowance == 41280L && pAll.gross == 330240L && pAll.weeklyShareTenths == 125);
    ok("통계 수정: 필터 p2 → 주휴 0·비중 0.0%·세전 82,560·8시간", pOnly2.weeklyAllowance == 0L && pOnly2.weeklyShareTenths == 0
        && pOnly2.weeklyShareLabel().equals("0.0%") && pOnly2.gross == 82560L && pOnly2.minutes == 480 && pOnly2.averageHourlyWage == 10320L);
    ok("통계 수정: 필터 p1 → 주휴 41,280·비중 16.7%·세전 247,680·20시간", pOnly1.weeklyAllowance == 41280L && pOnly1.weeklyShareTenths == 167
        && pOnly1.gross == 247680L && pOnly1.minutes == 1200);
    PayCalculator.Result prF2 = PayCalculator.calculate(list(p1, p2), ps, mon, mon.plusWeeks(1), "p2");
    PayStats pF2b = PayStats.of(prF2, ps, "p2");
    ok("통계 수정: 필터된 결과와 일치", pF2b.weeklyAllowance == 0L && pF2b.weeklyShareTenths == 0 && pF2b.gross == 82560L && pF2b.minutes == 480);

    // ---- [3] ShiftPlanner.copyDay — 달력 날짜 길게 누르기 빠른 복사
    PayData cp = new PayData();
    Workplace cw = baseWorkplace("w", "카페", 10320);
    cp.workplaces.add(cw);
    Shift c1 = new Shift("s1", "w", "2026-12-07", 9 * 60, 15 * 60, 30);
    c1.memo = "오픈";
    Shift c2 = new Shift("s2", "w", "2026-12-07", 18 * 60, 22 * 60, 0);
    c2.absent = true;
    c2.memo = "결근메모";
    cp.shifts.add(c1);
    cp.shifts.add(c2);
    int copied = ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    ok("copyDay: 12/7 두 건 → 12/8에 두 건 복사", copied == 2 && cp.shifts.size() == 4);
    Shift cc1 = cp.shifts.get(2);
    Shift cc2 = cp.shifts.get(3);
    ok("copyDay: 내용·메모·결근·휴게 복사 + 새 id", cc1.date.equals("2026-12-08") && cc1.startMin == 540 && cc1.endMin == 900 && cc1.breakMinutes == 30
        && cc1.memo.equals("오픈") && !cc1.absent && cc2.absent && cc2.memo.equals("결근메모")
        && !cc1.id.equals("s1") && !cc1.id.equals("s2") && !cc1.id.equals(cc2.id) && c1.id.equals("s1"));
    ok("copyDay: 같은 대상에 두 번 복사하면 중복 0", ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)) == 0 && cp.shifts.size() == 4);
    ok("copyDay: 같은 날짜끼리는 0", ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7)) == 0);
    ok("copyDay: 복사한 날을 다시 3일 후로 복사(2건)", ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 11)) == 2);
    cp.shifts.add(new Shift("sx", "없는근무지", "2026-12-07", 9 * 60, 12 * 60, 0));
    ok("copyDay: 근무지가 없는 기록은 건너뜀", ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14)) == 2);
    ok("copyDay: null 입력 안전", ShiftPlanner.copyDay(null, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)) == 0
        && ShiftPlanner.copyDay(cp, null, LocalDate.of(2026, 12, 8)) == 0 && ShiftPlanner.copyDay(cp, LocalDate.of(2026, 12, 7), null) == 0);
    PayData cp2 = new PayData();
    cp2.workplaces.add(baseWorkplace("w", "카페", 10320));
    cp2.shifts.add(new Shift("lw", "w", "2026-12-01", 9 * 60, 15 * 60, 0));
    ok("지난주 같은 요일 복사는 copyDay를 재사용", ShiftPlanner.copySameWeekdayLastWeek(cp2, LocalDate.of(2026, 12, 8)) == 1
        && cp2.shifts.get(1).date.equals("2026-12-08"));

    // ---- [4] Json / PayStore / BackupValidator — 중첩·제어문자·중복 id·자정 넘김·거대 배열
    boolean deep = throwsIllegal(() -> Json.parse(repeat("[", 500) + repeat("]", 500)));
    String deepMsg = "";
    try {
      Json.parse(repeat("[", 500) + repeat("]", 500));
    } catch (RuntimeException e) {
      deepMsg = e.getMessage() == null ? "" : e.getMessage();
    }
    ok("Json: 500단계 중첩 → 예외와 깊이 안내(StackOverflow 없음)", deep && deepMsg.contains("중첩") && deepMsg.contains("64"));
    ok("Json: 63단계 중첩은 허용", Json.parse(repeat("[", 63) + "1" + repeat("]", 63)) instanceof List);
    BackupValidator.Result vdeep = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":"
        + repeat("[", 5000) + repeat("]", 5000) + "}");
    ok("Backup: 거대 중첩(5000단계)은 StackOverflow 없이 거부", !vdeep.ok && vdeep.errorText().contains("중첩"));

    String half = "a" + (char) 0xD83D + "b";
    eq("cleanText: NUL·제어문자 제거", "카페", PayStore.cleanText("카" + (char) 0 + "페" + (char) 7));
    eq("cleanText: 탭·줄바꿈 유지", "줄1\n줄2\t탭", PayStore.cleanText("줄1\n줄2\t탭"));
    eq("cleanText: CR 제거(CRLF → LF)", "a\nb", PayStore.cleanText("a\r\nb"));
    eq("cleanText: DEL 제거", "ab", PayStore.cleanText("a" + (char) 0x7F + "b"));
    eq("cleanText: 정상 이모지 유지", "😀카페", PayStore.cleanText("😀카페"));
    eq("cleanText: 짝 없는 서로게이트 → U+FFFD", "a" + (char) 0xFFFD + "b", PayStore.cleanText(half));
    eq("cleanText(null) → 빈 문자열", "", PayStore.cleanText(null));
    eq("unsafeCharCount: 제어문자 2 + 반쪽 이모지 1", 3, PayStore.unsafeCharCount("a" + (char) 0 + "b" + (char) 0x7F + (char) 0xD83D));
    eq("unsafeCharCount: 정상 이모지·탭·줄바꿈은 0", 0, PayStore.unsafeCharCount("😀\t\n"));

    PayData cd = new PayData();
    Workplace cdw = baseWorkplace("w1", "카" + (char) 0 + "페😀", 10320);
    cdw.memo = "줄1\n줄2\t탭" + (char) 7;
    cd.workplaces.add(cdw);
    Shift cds = new Shift("s1", "w1", "2026-12-07", 9 * 60, 15 * 60, 0);
    cds.memo = "메" + (char) 0 + "모";
    cd.shifts.add(cds);
    String enc = PayStore.encode(cd);
    ok("encode: 제어문자·DEL은 cleanText로 정리하고 U+FFFE·U+FFFF도 남기지 않는다", !enc.contains("\\u0000") && !enc.contains("\\u0007")
        && enc.contains("카페😀") && !Json.quote("a" + (char) 0x7F + (char) 0xFFFE + (char) 0xFFFF).contains("\u007F")
        && Json.quote("a" + (char) 0x7F + (char) 0xFFFE + (char) 0xFFFF).contains("\\u007f"));
    PayData back = PayStore.decode(enc);
    eq("왕복: 이름 제어문자 제거 + 이모지 유지", "카페😀", back.workplace("w1").name);
    eq("왕복: 메모 탭·줄바꿈 유지 + 제어문자 제거", "줄1\n줄2\t탭", back.workplace("w1").memo);
    eq("왕복: 근무 메모 제어문자 제거", "메모", back.shift("s1").memo);
    PayData sd = new PayData();
    sd.workplaces.add(baseWorkplace("w", half, 10320));
    String encS = PayStore.encode(sd);
    ok("encode: 짝 없는 서로게이트는 U+FFFD로 출력", encS.contains("a" + (char) 0xFFFD + "b") && !encS.contains(String.valueOf((char) 0xD83D)));
    eq("encode: UTF-8 바이트 왕복 무결", encS, new String(encS.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
    ok("decode 결과 어디에도 짝 없는 서로게이트 없음", !hasLoneSurrogate(PayStore.decode(enc).workplace("w1").name)
        && !hasLoneSurrogate(PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\\ud83dy\"}]}").workplaces.get(0).name));

    String ctrlJson = "{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카\\u0000페\",\"hourlyWage\":10320},{\"id\":\"w1\",\"name\":\"둘째\",\"hourlyWage\":10320}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":1320,\"endMin\":120},"
        + "{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-08\",\"startMin\":540,\"endMin\":900},"
        + "{\"id\":\"s3\",\"workplaceId\":\"w1\",\"date\":\"2026-12-09\",\"startMin\":-5,\"endMin\":5000}],\"templates\":[]}";
    BackupValidator.Result vc = BackupValidator.validate(ctrlJson);
    ok("Backup: 제어문자·중복 id·범위 밖 시각 경고", vc.ok && vc.warningText().contains("제어문자") && vc.warningText().contains("새 id")
        && vc.warningText().contains("근무 시각 1건"));
    eq("Backup: 제어문자 정리된 이름", "카페", vc.data.workplaces.get(0).name);
    ok("Backup: 중복 근무지 id → 서로 다른 id 2개(첫 항목 유지)", vc.data.workplaces.size() == 2 && "w1".equals(vc.data.workplaces.get(0).id)
        && !vc.data.workplaces.get(0).id.equals(vc.data.workplaces.get(1).id));
    ok("Backup: 중복 근무 id → 서로 다른 id(3건 유지)", vc.data.shifts.size() == 3 && !vc.data.shifts.get(0).id.equals(vc.data.shifts.get(1).id)
        && "s1".equals(vc.data.shifts.get(0).id));
    eq("Backup: 종료<시작 = 자정 넘김 22:00~02:00 → 1560·240분", "1560/240", vc.data.shifts.get(0).endMin + "/" + vc.data.shifts.get(0).workedMinutes());
    ok("Backup: 범위 밖 시작·종료 시각 보정(0·2879)", vc.data.shifts.get(2).startMin == 0 && vc.data.shifts.get(2).endMin == 2879);
    eq("Backup: 정상 백업에는 새 경고가 없음", 0, BackupValidator.validate(PayStore.encode(PayData.defaults())).warnings.size());
    StringBuilder big = new StringBuilder("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320}],\"shifts\":[");
    for (int i = 0; i < 20000; i++) {
      if (i > 0) big.append(',');
      big.append(i % 2);
    }
    big.append("],\"templates\":[]}");
    BackupValidator.Result vbigArr = BackupValidator.validate(big.toString());
    ok("Backup: 거대 배열(20,000개 비객체 항목)도 예외 없이 경고", vbigArr.ok && vbigArr.warningText().contains("20000"));

    // ---- [5] DocumentParser / ScanIntake — 이모지·특수문자 안전성
    String emojiText = "12345678" + "😀" + "꼬리";
    String snip = ScanIntake.snippet(emojiText, 10);
    ok("ScanIntake.snippet: 이모지 반쪽으로 자르지 않음", !hasLoneSurrogate(snip) && snip.endsWith("…") && snip.equals("12345678…"));
    eq("ScanIntake.snippet: 짧은 글은 그대로", "😀카페", ScanIntake.snippet("😀카페", 10));
    String longEmoji = repeat("가", 99999) + "😀" + "끝";
    String cut = DocumentParser.truncate(longEmoji);
    ok("DocumentParser.truncate: 경계의 이모지를 통째로 버림(99999자)", cut.length() == 99999 && !hasLoneSurrogate(cut));
    ok("DocumentParser.truncate: 상한 이하는 원본 그대로", DocumentParser.truncate("시급 10,320원").equals("시급 10,320원"));
    DocumentParser.Parsed emo = DocumentParser.parse("급여명세서\n사업장명: 🍀카페\n시급 10,320원\n근무시간 09:00~15:00");
    eq("DocumentParser: 사업장명 이모지 보존", "🍀카페", emo.workplaceName);
    ok("DocumentParser: 이모지 요약·한 줄 안전", DocumentParser.summary(emo).contains("🍀카페") && DocumentParser.shortLine(emo).contains("🍀카페")
        && !hasLoneSurrogate(DocumentParser.summary(emo)));
    eq("DocumentParser: 사업장명 양끝 작은따옴표 제거", "○○카페", DocumentParser.parse("근로계약서\n사업장명: '○○카페'\n시급 10,320원").workplaceName);
    eq("DocumentParser: 사업장명 「」 제거", "행복마트", DocumentParser.parse("사업장명: 「행복마트」\n시급 10,320원").workplaceName);
    ok("ScanIntake: 이모지 섞인 문서도 후보로 감지", ScanIntake.looksLikeDocument("급여명세서 🧾\n사업장명: 🍀카페\n시급: 10,320원"));
    ok("ScanIntake: 이모지만 있는 글은 후보 아님", !ScanIntake.looksLikeDocument("😀😀😀😀😀😀😀😀😀😀😀😀"));

    // ---- [6] AppUpdater — SemVer 프리릴리스 숫자 비교·SHA-256 엄격 검증·대형 HTML 폴백
    ok("SemVer: beta.10 > beta.2", AppUpdater.compareVersions("1.0.0-beta.10", "1.0.0-beta.2") > 0);
    ok("SemVer: rc.10 > rc.2", AppUpdater.compareVersions("1.0.0-rc.10", "1.0.0-rc.2") > 0);
    ok("SemVer: alpha.1 < alpha.beta (숫자 < 문자)", AppUpdater.compareVersions("1.0.0-alpha.1", "1.0.0-alpha.beta") < 0);
    ok("SemVer: alpha < alpha.1 (짧은 쪽 먼저)", AppUpdater.compareVersions("1.0.0-alpha", "1.0.0-alpha.1") < 0);
    ok("SemVer: beta.11 < rc.1", AppUpdater.compareVersions("1.0.0-beta.11", "1.0.0-rc.1") < 0);
    ok("SemVer: 프리릴리스 < 정식", AppUpdater.compareVersions("1.0.0-beta.2", "1.0.0") < 0 && AppUpdater.isNewer("1.0.0-beta.2", "1.0.0"));
    ok("SemVer: 2.0.0-alpha.1 > 1.9.9", AppUpdater.compareVersions("2.0.0-alpha.1", "1.9.9") > 0);
    ok("SemVer: 빌드 메타데이터 무시", AppUpdater.compareVersions("1.0.0+build.5", "1.0.0+build.6") == 0);
    ok("SemVer: 긴 프리릴리스 숫자도 안전", AppUpdater.compareVersions("1.0.0-alpha.99999999999999999999", "1.0.0-alpha.2") > 0);
    String hexA = sha256("abc");
    eq("parseSha256File: sha256sum 형식", hexA, AppUpdater.parseSha256File(hexA + "  PayCal-0.0.5.apk"));
    eq("parseSha256File: * 이진 표시·개행", hexA, AppUpdater.parseSha256File(hexA + " *PayCal-0.0.5.apk\n"));
    eq("parseSha256File: BOM·CRLF", hexA, AppUpdater.parseSha256File("\uFEFF" + hexA + "\r\n"));
    eq("parseSha256File: 해시만 있는 파일", hexA, AppUpdater.parseSha256File(hexA));
    eq("parseSha256File: 63자 → null", null, AppUpdater.parseSha256File(hexA.substring(1)));
    eq("parseSha256File: 65자 → null", null, AppUpdater.parseSha256File(hexA + "a"));
    eq("parseSha256File: 서로 다른 두 해시 → null", null, AppUpdater.parseSha256File(hexA + "  a.apk\n" + sha256("abd") + "  b.apk"));
    eq("parseSha256File: 같은 해시 두 줄은 허용", hexA, AppUpdater.parseSha256File(hexA + "  a.apk\n" + hexA + "  b.apk"));
    eq("parseSha256File: 글 사이 박힌 해시 거부", null, AppUpdater.parseSha256File("expected: " + hexA + " ok"));
    eq("parseSha256File: 파일 이름 자리에 다른 해시 거부", null, AppUpdater.parseSha256File(hexA + "  " + sha256("abd")));
    eq("parseSha256File: HTML 오류 페이지 → null", null, AppUpdater.parseSha256File("<html><body>404 — " + hexA + "</body></html>"));
    eq("parseSha256File: 빈 파일·null → null", null, AppUpdater.parseSha256File("  \n\n"));
    ok("reconcileSha: 깨진 .sha256 + API 해시 없음 → null", AppUpdater.reconcileSha(null, "not a sha file") == null
        && AppUpdater.expectedSha(new AppUpdater.Asset("PayCal-0.0.5.apk", "u", 0, null), "junk") == null);
    ok("reconcileSha: 일치하는 새 형식 파일 + API 해시", hexA.equals(AppUpdater.reconcileSha(hexA, hexA + "  PayCal-0.0.5.apk\n")));
    eq("tagFromHtml: canonical 링크 우선(앞의 옛 태그 무시)", "v0.0.6",
        AppUpdater.tagFromHtml("<a href=\"/WaraGe/PayCal/releases/tag/v0.0.1\">이전</a><link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.6\">"));
    eq("tagFromHtml: href가 rel 앞에 와도 canonical 읽음", "v0.0.7",
        AppUpdater.tagFromHtml("<link href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.7\" rel=\"canonical\">"));
    String bigCanon = "<!DOCTYPE html><html><head>" + repeat("<meta name=\"x\" content=\"pad\">", 20000)
        + "<link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.9\"></head><body>"
        + repeat("<p>pad</p>", 20000) + "</body></html>";
    ok("대형 HTML 테스트 본문 > 512KB", bigCanon.length() > 512 * 1024 && bigCanon.length() < AppUpdater.MAX_HTML_BYTES);
    Map<String, String[]> routes2 = new HashMap<>();
    routes2.put("/api403", new String[] {"403 Forbidden", "", "rate limited"});
    routes2.put("/latestbig", new String[] {"200 OK", "", bigCanon});
    MiniHttp http2 = MiniHttp.start(routes2);
    if (http2 == null) {
      ok("512KB HTML 폴백 서버 시작", false);
    } else {
      try {
        AppUpdater.CheckResult bigRes = AppUpdater.fetchLatestFromUrls(http2.url("/api403"), http2.url("/latestbig"));
        ok("512KB 초과 200 HTML 폴백에서도 태그 추출", bigRes.ok && bigRes.release != null && "0.0.9".equals(bigRes.release.version));
      } finally {
        http2.close();
      }
    }
    ok("AppUpdater: 상수·경계(MAX_HTML_BYTES 2MB)", AppUpdater.MAX_HTML_BYTES == 2 * 1024 * 1024 && updaterSrc.contains("MAX_HTML_BYTES")
        && updaterSrc.contains("comparePrerelease") && updaterSrc.contains("parseSha256Text"));

    // ---- [7] WCAG 대비 확장 검증 (글자 10종 × 배경 5종, 톤 컨테이너 쌍, 비텍스트 3:1)
    Map<String, Integer> lc = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc = colorMap(read("res/values-night/colors.xml"));
    String[] textTones = {"op_text", "op_text_secondary", "op_text_muted", "op_primary", "op_success", "op_danger", "op_warning", "cal_sunday", "cal_saturday", "cal_holiday_text"};
    String[] surfaces = {"op_background", "op_surface", "op_surface_high", "op_choice_fill", "cal_cell_today_bg"};
    int badPairs = 0;
    String firstBadPair = "";
    for (String t : textTones) {
      for (String s : surfaces) {
        if (Palette.contrastRatio(lc.get(t), lc.get(s)) < 4.5) {
          badPairs++;
          if (firstBadPair.isEmpty()) firstBadPair = "light " + t + "/" + s;
        }
        if (Palette.contrastRatio(dc.get(t), dc.get(s)) < 4.5) {
          badPairs++;
          if (firstBadPair.isEmpty()) firstBadPair = "dark " + t + "/" + s;
        }
      }
    }
    ok("WCAG: 글자 10종 × 배경 5종(라이트·다크) 모두 ≥ 4.5 (실패 " + firstBadPair + ")", badPairs == 0);
    String[] tonePairs = {"op_success|op_success_container", "op_warning|op_warning_container", "op_danger|op_danger_container",
        "op_primary|op_primary_container", "op_on_primary|op_primary", "op_on_primary_container|op_primary_container",
        "cal_today_text|cal_today_bg", "op_text_muted|op_surface_high", "op_success|op_choice_fill"};
    int badTone = 0;
    for (String pair : tonePairs) {
      String[] p = pair.split("\\|");
      if (Palette.contrastRatio(lc.get(p[0]), lc.get(p[1])) < 4.5) badTone++;
      if (Palette.contrastRatio(dc.get(p[0]), dc.get(p[1])) < 4.5) badTone++;
    }
    ok("WCAG: 톤 컨테이너·주간 칩 쌍 9종 ≥ 4.5", badTone == 0);
    int badNonText = 0;
    for (String pair : new String[] {"op_choice_stroke|op_choice_fill", "op_choice_stroke|op_surface", "op_slider_track|op_surface",
        "op_slider_track|op_choice_fill", "op_primary|op_choice_fill", "op_primary|op_primary_container"}) {
      String[] p = pair.split("\\|");
      if (Palette.contrastRatio(lc.get(p[0]), lc.get(p[1])) < 3.0) badNonText++;
      if (Palette.contrastRatio(dc.get(p[0]), dc.get(p[1])) < 3.0) badNonText++;
    }
    ok("WCAG 비텍스트(테두리·슬라이더·선택 표시) 6쌍 ≥ 3.0", badNonText == 0);

    // ---- [8] 360~599dp 좁은 달력 셀 연속 검증
    int badNarrow = 0;
    String narrowWhy = "";
    for (int wd = 360; wd <= 599; wd++) {
      if (NarrowLayout.calendarCellContentWidthDp(wd) < 40f) {
        badNarrow++;
        if (narrowWhy.isEmpty()) narrowWhy = wd + "dp 칸 내용폭 < 40";
      }
      if (NarrowLayout.calendarHolidayMaxWidthDp(wd) > Math.floor(NarrowLayout.calendarCellContentWidthDp(wd))) {
        badNarrow++;
        if (narrowWhy.isEmpty()) narrowWhy = wd + "dp 공휴일 폭 > 칸";
      }
      if (NarrowLayout.calendarChipTextWidthDp(wd) < 32f) {
        badNarrow++;
        if (narrowWhy.isEmpty()) narrowWhy = wd + "dp 칩 글자폭 < 32";
      }
      if (NarrowLayout.calendarDayCircleDp(wd) > NarrowLayout.calendarCellContentWidthDp(wd)) {
        badNarrow++;
        if (narrowWhy.isEmpty()) narrowWhy = wd + "dp 날짜 원 > 칸";
      }
    }
    ok("360~599dp 달력: 칸 내용폭 ≥40·공휴일/칩 글자/날짜 원이 칸 안에 (" + narrowWhy + ")", badNarrow == 0);
    ok("380dp 칩 글자폭 33dp(최소 구간) 확인", NarrowLayout.calendarChipTextWidthDp(380) >= 32f && NarrowLayout.calendarCellContentWidthDp(380) >= 44f);

    // ---- [9] 정산 텍스트·CSV에 주별 주휴 사유 포함
    PayData td = new PayData();
    td.workplaces.add(baseWorkplace("w", "카페", 10320));
    td.shifts.add(new Shift("x1", "w", mon.toString(), 9 * 60, 9 * 60 + 474, 0));
    td.shifts.add(new Shift("x2", "w", mon.plusDays(1).toString(), 9 * 60, 9 * 60 + 420, 0));
    PayCalculator.Result tr = PayCalculator.calculate(td.workplaces, td.shifts, mon, mon.plusWeeks(1));
    String txt = PayStore.exportSummaryText(td, tr, "12월 정산");
    ok("텍스트 정산: [주별 주휴] 요약·주차 사유", txt.contains("[주별 주휴] 주휴 0원 · 15시간 부족 1주(더 일하면 최대 +30,960원)")
        && txt.contains("- 1주차 12/7~12/13 · 14시간 54분 · 15시간까지 6분 부족 · 주휴 기회 30,960원"));
    String csvAudit = PayStore.exportCsv(td, tr, "12월 정산");
    ok("CSV 주차별 표: 판정 열에 부족 사유", csvAudit.contains("주차,기간,근무시간,15시간 충족,개근,주휴수당(원),판정")
        && csvAudit.contains("1주차,2026-12-07~2026-12-13,14시간 54분,X,O,0,15시간까지 6분 부족"));

    // ---- [10] MainActivity 연결·수명·재생성·복사 소스 검증
    ok("MainActivity: 주별 주휴 누수 점검 연결(급여·통계 탭 — v0.1.3 달력 주별 칩은 제거)", mainSrc.contains("WeeklyAudit.of(r, data.workplaces)") && mainSrc.contains("주휴 누수 점검")
        && mainSrc.contains("weekNote(") && mainSrc.contains("aw.reason()") && !mainSrc.contains("private View weekChip("));
    ok("MainActivity: 근무 없는 주는 — 표시(개근 X 오해 수정)", mainSrc.contains("w.anyShift)") && mainSrc.contains("!anyShift ? \"—\""));
    ok("MainActivity: 날짜 길게 누르기 빠른 복사 연결", mainSrc.contains("setOnLongClickListener") && mainSrc.contains("openQuickCopyDialog")
        && mainSrc.contains("ShiftPlanner.copyDay(data, source, target)") && mainSrc.contains("길게 누르면 그날 근무를 다른 날로 복사")
        && mainSrc.contains("다음 주 같은 요일"));
    ok("MainActivity: 다이얼로그 한 번에 하나·onDestroy 정리", mainSrc.contains("activateDialog(dialog)") && mainSrc.contains("private Dialog activeDialog")
        && mainSrc.contains("protected void onDestroy()") && mainSrc.contains("activeDialog.setOnDismissListener(null);")
        && mainSrc.contains("if (activeDialog.isShowing()) activeDialog.dismiss();"));
    ok("MainActivity: 자동 업데이트 안내는 다른 다이얼로그 뒤로 미룸", mainSrc.contains("deferredUpdateDialog = release") && mainSrc.contains("flushDeferredUpdateDialog")
        && mainSrc.contains("if (activeDialog != null && activeDialog.isShowing()) {\n      deferredUpdateDialog = release;"));
    ok("MainActivity: 재생성 시 선택 날짜·편집 입력칸 보존", mainSrc.contains("out.putString(\"dayDialogDate\"") && mainSrc.contains("out.putBundle(\"shiftEditorDraft\"")
        && mainSrc.contains("restoreOpenDialogs()") && mainSrc.contains("draft.getString(\"start\"") && mainSrc.contains("openDayDialogDate = state.getString"));
    ok("MainActivity: 타이머 콜백 alive 가드", mainSrc.contains("if (!alive()) {\n        main.removeCallbacks(this);\n        return;\n      }"));
    ok("MainActivity: 야간 모드 변경 때 다이얼로그 닫고 다시 그림", mainSrc.contains("lastNightMode") && mainSrc.contains("UI_MODE_NIGHT_MASK"));
    ok("MainActivity: 숫자 오버플로는 0이 아닌 상한 포화", mainSrc.contains("return Integer.MAX_VALUE;"));
    ok("MainActivity: 저장 상한이 PayStore와 일치", mainSrc.contains("Math.min(PayStore.MAX_HOURLY_WAGE") && mainSrc.contains("w.monthlyGoal > PayStore.MAX_MONTHLY_GOAL"));
    ok("MainActivity: 복원한 근무지 필터가 사라졌으면 초기화", mainSrc.contains("data.workplace(payFilter) == null) payFilter = \"\""));
    ok("PayStore/BackupValidator/DocumentParser 소스 마크", storeSrc.contains("public static String cleanText") && storeSrc.contains("normalizeEndMin")
        && validatorSrc.contains("제어문자·깨진 글자") && parserSrc.contains("stripWrapping") && parserSrc.contains("static String truncate"));

    // ---- [11] 6개 언어 README·문서·버전
    String[] readmes5 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean allV5 = true, links5 = true;
    for (String r : readmes5) {
      String body = read(r);
      if (!body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk") || !body.contains("docs/releases/v0.2.2.md")) allV5 = false;
      for (String other : readmes5) if (!r.equals(other) && !body.contains("](" + other + ")")) links5 = false;
    }
    ok("6개 언어 README 모두 v0.1.6·versionCode 32·APK·릴리스 노트 링크", allV5);
    ok("6개 언어 README 상호 링크 유지", links5);
    ok("CHANGELOG·v0.0.7 릴리스 노트", read("CHANGELOG.md").contains("## v0.0.7") && read("CHANGELOG.md").contains("## v0.0.6")
        && read("docs/releases/v0.0.7.md").contains("versionCode 7") && read("docs/releases/v0.0.6.md").contains("versionCode 6"));
    ok("run-tests.sh: WeeklyAudit 포함", read("tests/run-tests.sh").contains("WeeklyAudit.java"));
    ok("manifest versionCode 32 / versionName 0.3.2", read("AndroidManifest.xml").contains("android:versionCode=\"32\"")
        && read("AndroidManifest.xml").contains("android:versionName=\"0.3.2\""));
  }

  // ---------------------------------------------------------------- N. v0.0.6 features & audit

  /** 지정한 크기씩만 돌려주는 바이트 스트림(업데이트 HTML 청크 경계 잘림 회귀 테스트용). */
  private static final class ChunkedStream extends java.io.InputStream {
    private final byte[] data;
    private final int chunk;
    private int pos;

    ChunkedStream(byte[] data, int chunk) {
      this.data = data;
      this.chunk = Math.max(1, chunk);
    }

    @Override public int read() {
      return pos < data.length ? (data[pos++] & 0xff) : -1;
    }

    @Override public int read(byte[] b, int off, int len) {
      if (pos >= data.length) return -1;
      int n = Math.min(Math.min(len, chunk), data.length - pos);
      System.arraycopy(data, pos, b, off, n);
      pos += n;
      return n;
    }
  }

  private static String readTagChunked(String html, int chunk, int cap) {
    try {
      return AppUpdater.readHtmlTag(new ChunkedStream(html.getBytes(StandardCharsets.UTF_8), chunk), cap);
    } catch (IOException e) {
      return null;
    }
  }

  private static boolean readTagNullSafe() {
    try {
      return AppUpdater.readHtmlTag(null) == null;
    } catch (IOException e) {
      return false;
    }
  }

  private static void v006FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String parserSrc = read("src/dev/warage/paycal/DocumentParser.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");

    // ---- [1] AppUpdater.readHtmlTag — 바이트 증분 스캐너(청크 경계·상한 잘림)
    String htmlTag = "<!doctype html><html><body><p>한글 😀 텍스트</p><a href=\"/WaraGe/PayCal/releases/tag/v0.0.1\">이전</a>"
        + "<link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.6\"></body></html>";
    int[] chunks = {1, 2, 3, 4, 5, 7, 13, 14, 15, 16, 64, 1024, 8192};
    boolean allChunks = true;
    String badChunk = "";
    for (int c : chunks) {
      String t = readTagChunked(htmlTag, c, AppUpdater.MAX_HTML_BYTES);
      if (!"v0.0.6".equals(t)) {
        allChunks = false;
        if (badChunk.isEmpty()) badChunk = c + "바이트→" + t;
      }
    }
    ok("readHtmlTag: 1~8192바이트 어떤 청크 경계에서도 canonical v0.0.6(" + badChunk + ")", allChunks);
    ok("readHtmlTag: 태그가 어느 청크 끝에 걸쳐도 그대로", readTagChunked("<a href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.6\">", 1, 4096).equals("v0.0.6")
        && readTagChunked("<a href='/x/releases/tag/v0.0.12'>", 2, 4096).equals("v0.0.12"));
    ok("readHtmlTag: href가 rel 앞에 있는 canonical", readTagChunked("<link href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.7\" rel=\"canonical\">", 3, 4096).equals("v0.0.7"));
    ok("readHtmlTag: canonical이 없으면 첫 완성 태그", readTagChunked("<p>~</p><a href=\"/WaraGe/PayCal/releases/tag/v0.0.4\">x</a>", 5, 4096).equals("v0.0.4"));
    String only = "<html><body><link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.9\"></body></html>";
    int tagPos = only.indexOf("v0.0.9");
    ok("readHtmlTag: 상한이 태그 한가운데서 잘리면(v0.0·v0.0.·v0.0.9) 잘린 태그를 돌려주지 않는다",
        readTagChunked(only, 3, tagPos + 4) == null && readTagChunked(only, 1, tagPos + 5) == null && readTagChunked(only, 2, tagPos + 6) == null);
    ok("readHtmlTag: 상한이 태그 다음 종료 글자까지 포함하면 온전한 v0.0.9", readTagChunked(only, 3, tagPos + 7).equals("v0.0.9"));
    String two = "<a href=\"/x/releases/tag/v0.0.4\">a</a>" + repeat("y", 60) + "<a href=\"/x/releases/tag/v0.0.55\">b</a>";
    ok("readHtmlTag: 먼저 완성된 태그는 뒤 꼬리가 잘려도 그대로", "v0.0.4".equals(readTagChunked(two, 2, two.indexOf("v0.0.55") + 5)));
    int markerAt = only.indexOf("/releases/tag/");
    ok("readHtmlTag: 상한이 마커(/releases/tag/) 안에서 끓기면 null", readTagChunked(only, 2, markerAt + 6) == null);
    ok("readHtmlTag: 태그 없음·빈 스트림·null → null", readTagChunked("<html><body>no links</body></html>", 4, 4096) == null
        && readTagChunked("", 4, 4096) == null && readTagNullSafe());
    String eofTag = "<a href=/releases/tag/v0.0.3";
    ok("readHtmlTag: 스트림이 태그 글자에서 그대로 끝나면(잘림 아님) 그 태그", "v0.0.3".equals(readTagChunked(eofTag, 1, 4096)));
    eq("tagFromHtml(잘림 표시): 끝에서 잘린 태그는 버리고 앞 완성 태그", "v0.0.2",
        AppUpdater.tagFromHtml("<a href='/x/releases/tag/v0.0.2'>good</a><a href='/x/releases/tag/v0.0.10", true));
    eq("tagFromHtml(잘림 아님): 끝의 태그 유지", "v0.0.10",
        AppUpdater.tagFromHtml("<a href='/x/releases/tag/v0.0.10", false));
    ok("AppUpdater 소스: readHtmlTag·isCanonicalElement·isStable·readHtmlTag(getInputStream)",
        updaterSrc.contains("public static String readHtmlTag(InputStream in, int maxBytes)") && updaterSrc.contains("isCanonicalElement")
            && updaterSrc.contains("public boolean isStable()") && updaterSrc.contains("readHtmlTag(c.getInputStream())"));

    // ---- [2] prerelease·draft 거부
    String preJson = "{\"tag_name\":\"v0.0.9\",\"name\":\"beta\",\"body\":\"\",\"html_url\":\"\",\"prerelease\":true,\"draft\":false,\"assets\":[]}";
    String draftJson = preJson.replace("\"prerelease\":true", "\"prerelease\":false").replace("\"draft\":false", "\"draft\":true");
    String stableJson = preJson.replace("\"prerelease\":true", "\"prerelease\":false");
    AppUpdater.ReleaseInfo preRel = AppUpdater.parseReleaseJson(preJson);
    AppUpdater.ReleaseInfo draftRel = AppUpdater.parseReleaseJson(draftJson);
    AppUpdater.ReleaseInfo stableRel = AppUpdater.parseReleaseJson(stableJson);
    ok("parseReleaseJson: prerelease·draft 플래그와 isStable()", preRel != null && preRel.prerelease && !preRel.isStable()
        && draftRel != null && draftRel.draft && !draftRel.isStable() && stableRel != null && stableRel.isStable());
    Map<String, String[]> routesPre = new HashMap<>();
    routesPre.put("/apipre", new String[] {"200 OK", "", preJson});
    routesPre.put("/apidraft", new String[] {"200 OK", "", draftJson});
    routesPre.put("/apistable", new String[] {"200 OK", "", stableJson});
    routesPre.put("/latest302", new String[] {"302 Found", "https://github.com/WaraGe/PayCal/releases/tag/v0.0.6", ""});
    routesPre.put("/latestpre", new String[] {"200 OK", "", "<link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.7-beta.1\">"});
    MiniHttp httpPre = MiniHttp.start(routesPre);
    if (httpPre == null) {
      ok("prerelease 폴백 서버 시작", false);
    } else {
      try {
        AppUpdater.CheckResult rp = AppUpdater.fetchLatestFromUrls(httpPre.url("/apipre"), httpPre.url("/latest302"));
        ok("prerelease:true API → 거부하고 웹 리다이렉트 폴백 v0.0.6", rp.ok && rp.release != null && "0.0.6".equals(rp.release.version));
        AppUpdater.CheckResult rd = AppUpdater.fetchLatestFromUrls(httpPre.url("/apidraft"), httpPre.url("/latest302"));
        ok("draft:true API → 거부하고 웹 폴백 v0.0.6", rd.ok && rd.release != null && "0.0.6".equals(rd.release.version));
        AppUpdater.CheckResult rpo = AppUpdater.fetchLatestFromUrls(httpPre.url("/apipre"), httpPre.url("/latestpre"));
        ok("prerelease API + 프리릴리스 태그 HTML → ok=false(프리릴리스는 안내 안 함)", !rpo.ok && rpo.error.contains("prerelease"));
        AppUpdater.CheckResult rs = AppUpdater.fetchLatestFromUrls(httpPre.url("/apistable"), httpPre.url("/latest302"));
        ok("정식 API → 폴백 없이 API 태그 v0.0.9", rs.ok && rs.release != null && "0.0.9".equals(rs.release.version));
      } finally {
        httpPre.close();
      }
    }
    ok("fallbackRelease: 프리릴리스 표시(-) 태그는 거부하고 정식 태그만 허용", AppUpdater.fallbackRelease("v0.0.7-beta.1") == null
        && AppUpdater.fallbackRelease("v0.0.7") != null && AppUpdater.fallbackRelease("v0.0.7+build.5") != null);

    // ---- [3] pendingState 보강
    ok("pendingState: 정식 이름·파일 있음·이전 버전 → USE", AppUpdater.pendingState("PayCal-0.0.6.apk", true, true, "0.0.5") == AppUpdater.PENDING_USE);
    ok("pendingState: validName이 잘못 넘어와도 경로 이름은 CLEAR", AppUpdater.pendingState("../PayCal-0.0.6.apk", true, true, "0.0.5") == AppUpdater.PENDING_CLEAR
        && AppUpdater.pendingState("Evil-0.0.6.apk", true, true, "0.0.5") == AppUpdater.PENDING_CLEAR
        && AppUpdater.pendingState("PayCal-0.0.6.apk/../x", true, true, "0.0.5") == AppUpdater.PENDING_CLEAR);
    ok("pendingState: 파일 없음·설치한 버전·더 낮은 버전 → CLEAR", AppUpdater.pendingState("PayCal-0.0.6.apk", true, false, "0.0.5") == AppUpdater.PENDING_CLEAR
        && AppUpdater.pendingState("PayCal-0.0.6.apk", true, true, "0.0.6") == AppUpdater.PENDING_CLEAR
        && AppUpdater.pendingState("PayCal-0.0.9.apk", true, true, "0.0.10") == AppUpdater.PENDING_CLEAR);
    ok("pendingState: 0.0.10 > 0.0.9·v 접두·현재 버전 미상 → USE", AppUpdater.pendingState("PayCal-0.0.10.apk", true, true, "0.0.9") == AppUpdater.PENDING_USE
        && AppUpdater.pendingState("PayCal-v0.0.6.apk", true, true, "0.0.5") == AppUpdater.PENDING_USE
        && AppUpdater.pendingState("PayCal-0.0.6.apk", true, true, "") == AppUpdater.PENDING_USE);
    ok("pendingState: null/빈 이름 → NONE, 버전 없는 이름 → CLEAR", AppUpdater.pendingState(null, true, true, "0.0.5") == AppUpdater.PENDING_NONE
        && AppUpdater.pendingState("PayCal-.apk", true, true, "0.0.5") == AppUpdater.PENDING_CLEAR);

    // ---- [4] WeeklyAudit — hint 선택·totalsLine 배지·하루 스플릿 결근
    WeeklyAudit.Week manual = new WeeklyAudit.Week();
    WeeklyAudit.Row bigOpp = new WeeklyAudit.Row();
    bigOpp.hint = "A에서 더 일하면 주휴수당 30,960원";
    bigOpp.opportunity = 30960L;
    WeeklyAudit.Row smallForfeit = new WeeklyAudit.Row();
    smallForfeit.hint = "B 결근으로 100원 못 받음";
    smallForfeit.forfeited = 100L;
    manual.rows.add(smallForfeit);
    manual.rows.add(bigOpp);
    eq("WeeklyAudit.Week.hint: 30,960원 기회가 100원 누수보다 먼저", "A에서 더 일하면 주휴수당 30,960원", manual.hint());
    WeeklyAudit.Week manual2 = new WeeklyAudit.Week();
    WeeklyAudit.Row smallA = new WeeklyAudit.Row();
    smallA.hint = "A 누수 100원";
    smallA.forfeited = 100L;
    WeeklyAudit.Row bigForfeit = new WeeklyAudit.Row();
    bigForfeit.hint = "B 결근 33,024원";
    bigForfeit.forfeited = 33024L;
    WeeklyAudit.Row midOpp = new WeeklyAudit.Row();
    midOpp.hint = "C 기회 30,960원";
    midOpp.opportunity = 30960L;
    manual2.rows.add(smallA);
    manual2.rows.add(bigForfeit);
    manual2.rows.add(midOpp);
    eq("WeeklyAudit.Week.hint: 기회+누수 합이 큰 쪽(33,024 > 30,960)", "B 결근 33,024원", manual2.hint());

    LocalDate leapMon = LocalDate.of(2026, 12, 7);
    Workplace w10320 = baseWorkplace("w", "카페", 10320);
    List<Shift> s20 = new ArrayList<>();
    for (int i = 0; i < 5; i++) s20.add(weekShift("a" + i, "w", leapMon, i, 4));
    WeeklyAudit.Summary a20 = WeeklyAudit.of(PayCalculator.calculate(list(w10320), s20, leapMon, leapMon.plusWeeks(1)), list(w10320));
    eq("주휴 합계 배지: 20h 개근 → 받은 주휴 합계 41,280원 · 누수 없음", "받은 주휴 합계 41,280원 · 누수 없음", a20.totalsLine());
    List<Shift> s894 = new ArrayList<>();
    s894.add(new Shift("b1", "w", leapMon.toString(), 9 * 60, 9 * 60 + 474, 0));
    s894.add(new Shift("b2", "w", leapMon.plusDays(1).toString(), 9 * 60, 9 * 60 + 420, 0));
    WeeklyAudit.Summary a894 = WeeklyAudit.of(PayCalculator.calculate(list(w10320), s894, leapMon, leapMon.plusWeeks(1)), list(w10320));
    eq("주휴 합계 배지: 894분 → 더 일하면 최대 +30,960원", "받은 주휴 합계 0원 · 더 일하면 최대 +30,960원", a894.totalsLine());
    List<Shift> sAbs = new ArrayList<>();
    for (int i = 0; i < 5; i++) sAbs.add(weekShift("d" + i, "w", leapMon, i, 4));
    sAbs.get(2).absent = true;
    WeeklyAudit.Summary aAbs = WeeklyAudit.of(PayCalculator.calculate(list(w10320), sAbs, leapMon, leapMon.plusWeeks(1)), list(w10320));
    eq("주휴 합계 배지: 결근 16h → 놓친 주휴 33,024원", "받은 주휴 합계 0원 · 놓친 주휴 33,024원", aAbs.totalsLine());
    Workplace w10700 = baseWorkplace("w2", "편의점", 10700);
    List<Shift> multi = new ArrayList<>();
    for (int i = 0; i < 3; i++) multi.add(weekShift("m1" + i, "w", leapMon, i, 5));
    for (int i = 0; i < 2; i++) multi.add(weekShift("m2" + i, "w2", leapMon, 3 + i, 5));
    WeeklyAudit.Summary aMulti = WeeklyAudit.of(PayCalculator.calculate(list(w10320, w10700), multi, leapMon, leapMon.plusWeeks(1)), list(w10320, w10700));
    eq("주휴 합계 배지: 받는 주 + 다른 근무지 기회", "받은 주휴 합계 30,960원 · 더 일하면 최대 +32,100원", aMulti.totalsLine());
    eq("주휴 합계 배지: 판정할 주 없음 → 빈 문자열", "", WeeklyAudit.of(null, null).totalsLine());

    // 같은 날 스플릿 두 건을 모두 결근 처리해도 "결근 1일"
    List<Shift> splitAbs = new ArrayList<>();
    splitAbs.add(new Shift("sa1", "w", leapMon.toString(), 9 * 60, 13 * 60, 0));
    splitAbs.add(new Shift("sa2", "w", leapMon.toString(), 14 * 60, 18 * 60, 0));
    for (int i = 1; i < 5; i++) splitAbs.add(weekShift("sb" + i, "w", leapMon, i, 4));
    splitAbs.get(0).absent = true;
    splitAbs.get(1).absent = true;
    PayCalculator.Result rSplitAbs = PayCalculator.calculate(list(w10320), splitAbs, leapMon, leapMon.plusWeeks(1));
    WeeklyAudit.Summary aSplitAbs = WeeklyAudit.of(rSplitAbs, list(w10320));
    ok("결근 하루 스플릿 2건: 근무지 행 결근 건수 2·날짜 수 1 → 사유 '결근 1일로 주휴 제외'",
        rSplitAbs.weeks.get(0).rows.get(0).absentCount == 2 && rSplitAbs.weeks.get(0).rows.get(0).absentDays == 1
            && aSplitAbs.weeks.get(0).reason().equals("결근 1일로 주휴 제외") && aSplitAbs.forfeited == 33024L);

    // ---- [5] 윤년 2월 말일 정산·급여일 클램프
    Workplace leapW = baseWorkplace("lw", "윤년카페", 10320);
    LocalDate[] feb28 = PayCycle.rangeFor(2028, 2, 1);
    ok("윤년 2028-02 정산 기간 2/1~2/29(3/1 미포함)·4주", feb28[0].equals(LocalDate.of(2028, 2, 1)) && feb28[1].equals(LocalDate.of(2028, 3, 1))
        && PayCycle.allowanceWeeksIn(feb28[0], feb28[1]).size() == 4);
    List<PayCycle.Week> leapWeeks = PayCycle.allowanceWeeksIn(feb28[0], feb28[1]);
    ok("윤년 2월 주차: 1주차 1/31~2/6, 4주차 2/21~2/27 (2/28~3/5는 3월 정산)", leapWeeks.get(0).start.equals(LocalDate.of(2028, 1, 31))
        && leapWeeks.get(0).end.equals(LocalDate.of(2028, 2, 6)) && leapWeeks.get(3).start.equals(LocalDate.of(2028, 2, 21))
        && leapWeeks.get(3).end.equals(LocalDate.of(2028, 2, 27)));
    List<Shift> leapCross = new ArrayList<>();
    for (int i = 0; i < 5; i++) leapCross.add(weekShift("lc" + i, "lw", LocalDate.of(2028, 2, 28), i, 4)); // 2/28·29 + 3/1~3
    PayCalculator.Result rLeapFeb = PayCalculator.calculate(list(leapW), leapCross, feb28[0], feb28[1]);
    LocalDate[] mar28 = PayCycle.rangeFor(2028, 3, 1);
    PayCalculator.Result rLeapMar = PayCalculator.calculate(list(leapW), leapCross, mar28[0], mar28[1]);
    ok("윤년 주 경계: 2/28(월)~3/5 주는 3월 정산 1주차 20h·주휴 41,280원, 2월 정산은 기본급 2/28·29 8h만·주휴 0원",
        rLeapFeb.minutes == 480 && rLeapFeb.weeklyAllowance == 0L && rLeapMar.weeklyAllowance == 41280L
            && rLeapMar.minutes == 720 && rLeapMar.weeks.get(0).start.equals(LocalDate.of(2028, 2, 28))
            && rLeapMar.weeks.get(0).allowance == 41280L);
    List<Shift> leapWk = new ArrayList<>();
    leapWk.add(new Shift("j31", "lw", "2028-01-31", 9 * 60, 14 * 60, 0)); // 기간 밖 월요일 5h
    for (int i = 0; i < 5; i++) leapWk.add(weekShift("jf" + i, "lw", LocalDate.of(2028, 2, 1), i, 5)); // 2/1~5 5h
    PayCalculator.Result rLeapJan31 = PayCalculator.calculate(list(leapW), leapWk, feb28[0], feb28[1]);
    ok("윤년 1/31(월)이 걸친 주: 기본급은 2/1~5 25h만, 주휴·15h 판정은 30h 전체(72,240원)", rLeapJan31.minutes == 1500
        && rLeapJan31.basePay == 258000L && rLeapJan31.weeks.get(0).minutes == 1800 && rLeapJan31.weeklyAllowance == 61920L
        && rLeapJan31.weeks.get(0).allowance == 61920L);

    ok("급여일 클램프: 31일 → 2026-02는 2/28, 2028-02는 2/29", PaydayCountdown.nextPayday(31, LocalDate.of(2026, 2, 1)).equals(LocalDate.of(2026, 2, 28))
        && PaydayCountdown.nextPayday(31, LocalDate.of(2028, 2, 1)).equals(LocalDate.of(2028, 2, 29)));
    ok("급여일 클램프: 31일·2026-01-31(토) 오늘 지급일 → D-0 '지급일!'", PaydayCountdown.forPayDay("w", "가게", 31, LocalDate.of(2026, 1, 31)).badgeLabel().equals("지급일!")
        && PaydayCountdown.forPayDay("w", "가게", 31, LocalDate.of(2026, 1, 31)).target.equals(LocalDate.of(2026, 1, 31)));
    ok("급여일 클램프: 30일·2026-01-31 → 2/28 D-28, 2028-01-31 → 2/29 D-29", PaydayCountdown.nextPayday(30, LocalDate.of(2026, 1, 31)).equals(LocalDate.of(2026, 2, 28))
        && PaydayCountdown.forPayDay("w", "가게", 30, LocalDate.of(2026, 1, 31)).daysUntil == 28
        && PaydayCountdown.nextPayday(30, LocalDate.of(2028, 1, 31)).equals(LocalDate.of(2028, 2, 29))
        && PaydayCountdown.forPayDay("w", "가게", 30, LocalDate.of(2028, 1, 31)).daysUntil == 29);
    ok("급여일 클램프: 29일·2027-02-28(말일) → 오늘 지급일!, 2028-02-28 → 2/29 D-1",
        PaydayCountdown.forPayDay("w", "가게", 29, LocalDate.of(2027, 2, 28)).badgeLabel().equals("지급일!")
            && PaydayCountdown.forPayDay("w", "가게", 29, LocalDate.of(2028, 2, 28)).badgeLabel().equals("D-1")
            && PaydayCountdown.nextPayday(31, LocalDate.of(2026, 3, 31)).equals(LocalDate.of(2026, 3, 31)));
    ok("정산 시작일 29~31 → 28일로 클램프(2026·2028 모두 1/28~2/28)", PayCycle.normalizeStartDay(31) == 28 && PayCycle.normalizeStartDay(29) == 28
        && PayCycle.rangeFor(2026, 1, 31)[0].equals(LocalDate.of(2026, 1, 28)) && PayCycle.rangeFor(2028, 1, 31)[1].equals(LocalDate.of(2028, 2, 28)));

    // ---- [6] 해 넘김 주휴수당 경계 + 5인 이상 중복 가산
    LocalDate[] yc = PayCycle.rangeFor(2026, 12, 25);
    Workplace ycW = baseWorkplace("yc", "연말가게", 10700);
    List<Shift> ycS = new ArrayList<>();
    for (int i = 0; i < 4; i++) ycS.add(weekShift("yd" + i, "yc", LocalDate.of(2026, 12, 28), i, 4)); // 12/28~31 16h
    for (int i = 0; i < 3; i++) ycS.add(weekShift("yj" + i, "yc", LocalDate.of(2027, 1, 1), i, 4));   // 1/1~3 12h
    PayCalculator.Result rYc = PayCalculator.calculate(list(ycW), ycS, yc[0], yc[1]);
    WeeklyAudit.Summary aYc = WeeklyAudit.of(rYc, list(ycW));
    ok("해 넘김 주(2026-12-28~2027-01-03): 28h 개근 → 주휴 59,920원(1680분×10,700/300), 2주차에 계상", rYc.weeks.size() == 5
        && rYc.weeks.get(1).start.equals(LocalDate.of(2026, 12, 28)) && rYc.weeks.get(1).end.equals(LocalDate.of(2027, 1, 3))
        && rYc.weeks.get(1).minutes == 1680 && rYc.weeklyAllowance == 59920L && aYc.weeks.get(1).status == WeeklyAudit.STATUS_ELIGIBLE
        && aYc.weeks.get(1).label().equals("12/28~1/3"));
    ok("해 넘김: 1주차(12/21~27) 비어 있음·앞 정산(11/25~12/24)과 겹치지 않음", aYc.weeks.get(0).status == WeeklyAudit.STATUS_EMPTY
        && PayCalculator.calculate(list(ycW), ycS, LocalDate.of(2026, 11, 25), LocalDate.of(2026, 12, 25)).weeklyAllowance == 0L
        && PayCalculator.calculate(list(ycW), ycS, LocalDate.of(2026, 11, 25), LocalDate.of(2026, 12, 25)).weeks.get(3).end.equals(LocalDate.of(2026, 12, 20)));
    ok("해 넘김 최저임금 안내 문구", rYc.minWageSpanNotice != null && rYc.minWageSpanNotice.contains("2026·2027년") && rYc.warnings.isEmpty());
    // 기간 밖 월~목 근무가 주휴 판정에는 들어가고 기본급에는 빠진다
    List<Shift> ycOut = new ArrayList<>();
    for (int i = 0; i < 4; i++) ycOut.add(weekShift("yo" + i, "yc", LocalDate.of(2026, 12, 21), i, 5)); // 12/21~24 20h(기간 밖)
    PayCalculator.Result rYcOut = PayCalculator.calculate(list(ycW), ycOut, yc[0], yc[1]);
    ok("기간 밖 12/21~24 20h: 기본급 0·주휴판정 20h·주휴 42,800원", rYcOut.minutes == 0 && rYcOut.basePay == 0L
        && rYcOut.weeks.get(0).minutes == 1200 && rYcOut.weeklyAllowance == 42800L);
    // 2026년 정산 기간을 하루씩 훑어 모든 날이 정확히 한 주에만 속하는지
    // 2026-01~2027-01 25일 정산 기간 13개의 온전한 주를 합쳐, 어느 날도 정확히 한 주에만 속하는지
    Map<LocalDate, Integer> weekHits = new HashMap<>();
    List<LocalDate[]> ranges = new ArrayList<>();
    for (int m = 1; m <= 12; m++) ranges.add(PayCycle.rangeFor(2026, m, 25));
    ranges.add(PayCycle.rangeFor(2027, 1, 25));
    for (LocalDate[] rg : ranges) {
      for (PayCycle.Week w : PayCycle.allowanceWeeksIn(rg[0], rg[1])) {
        for (LocalDate d = w.start; !d.isAfter(w.end); d = d.plusDays(1)) {
          Integer prev = weekHits.get(d);
          weekHits.put(d, prev == null ? 1 : prev + 1);
        }
      }
    }
    LocalDate firstCovered = PayCycle.weekStart(ranges.get(0)[0]);
    List<PayCycle.Week> lastRangeWeeks = PayCycle.allowanceWeeksIn(ranges.get(ranges.size() - 1)[0], ranges.get(ranges.size() - 1)[1]);
    LocalDate lastCovered = lastRangeWeeks.get(lastRangeWeeks.size() - 1).end;
    int dupDay = 0, missDay = 0;
    for (LocalDate d = firstCovered; !d.isAfter(lastCovered); d = d.plusDays(1)) {
      int c = weekHits.containsKey(d) ? weekHits.get(d) : 0;
      if (c > 1) dupDay++;
      if (c == 0) missDay++;
    }
    ok("2026~2027-01 25일 정산 13개 주 합계: 겹치는 날 0·빠진 날 0 (" + firstCovered + "~" + lastCovered + ")", dupDay == 0 && missDay == 0);

    Workplace five = baseWorkplace("f", "5인가게", 10000);
    five.fivePlus = true;
    LocalDate wkFrom = LocalDate.of(2026, 12, 21), wkTo = LocalDate.of(2026, 12, 28);
    PayCalculator.Result rHolNight = PayCalculator.calculate(list(five), java.util.Arrays.asList(new Shift("hn", "f", "2026-12-25", 1320, 1920, 0)), wkFrom, wkTo);
    ok("5인+ 휴일 야간 10h(22:00~08:00): 기본 100,000 + 휴일 60,000 + 야간 40,000 = 200,000(연장 없음)",
        rHolNight.gross == 200000L && rHolNight.basePay == 100000L && rHolNight.holidayExtra == 60000L && rHolNight.nightExtra == 40000L
            && rHolNight.overtimeExtra == 0L && rHolNight.overtimeMinutes == 0 && rHolNight.holidayMinutes == 480 && rHolNight.holidayOverMinutes == 120);
    PayCalculator.Result rDayOT = PayCalculator.calculate(list(five), java.util.Arrays.asList(new Shift("do", "f", "2026-12-22", 780, 1380, 0)), wkFrom, wkTo);
    ok("5인+ 평일 10h(13:00~23:00): 기본 100,000 + 연장 10,000 + 야간 5,000 = 115,000", rDayOT.gross == 115000L
        && rDayOT.overtimeExtra == 10000L && rDayOT.overtimeMinutes == 120 && rDayOT.nightExtra == 5000L && rDayOT.nightMinutes == 60);
    PayCalculator.Result rNight8 = PayCalculator.calculate(list(five), java.util.Arrays.asList(new Shift("n8", "f", "2026-12-22", 1320, 1800, 0)), wkFrom, wkTo);
    ok("5인+ 야간 8h(22:00~06:00): 기본 80,000 + 야간 40,000 = 120,000(연장 없음)", rNight8.gross == 120000L
        && rNight8.overtimeExtra == 0L && rNight8.nightExtra == 40000L);
    PayCalculator.Result rHolNight8 = PayCalculator.calculate(list(five), java.util.Arrays.asList(new Shift("h8", "f", "2026-12-25", 1320, 1800, 0)), wkFrom, wkTo);
    ok("5인+ 휴일 야간 8h(22:00~06:00): 기본 80,000 + 휴일 40,000 + 야간 40,000 = 160,000", rHolNight8.gross == 160000L
        && rHolNight8.holidayExtra == 40000L && rHolNight8.nightExtra == 40000L && rHolNight8.holidayOverMinutes == 0);
    PayCalculator.Result rEvening = PayCalculator.calculate(list(five), java.util.Arrays.asList(new Shift("ev", "f", "2026-12-22", 1080, 1680, 0)), wkFrom, wkTo);
    ok("5인+ 18:00~04:00(10h): 기본 100,000 + 연장 10,000 + 야간 30,000 = 140,000", rEvening.gross == 140000L
        && rEvening.overtimeMinutes == 120 && rEvening.nightMinutes == 360 && rEvening.nightExtra == 30000L);
    Workplace underFive = baseWorkplace("u", "5인미만", 10000);
    PayCalculator.Result rUnder5 = PayCalculator.calculate(list(underFive), java.util.Arrays.asList(new Shift("u1", "u", "2026-12-25", 1320, 1920, 0)), wkFrom, wkTo);
    ok("5인 미만 휴일 야간 10h: 가산 0·기본 100,000만", rUnder5.gross == 100000L && rUnder5.holidayExtra == 0L && rUnder5.nightExtra == 0L
        && rUnder5.overtimeExtra == 0L && rUnder5.holidayMinutes == 0 && rUnder5.nightMinutes == 0);
    List<Shift> wk48 = new ArrayList<>();
    LocalDate wMon = LocalDate.of(2026, 12, 7);
    for (int i = 0; i < 6; i++) wk48.add(new Shift("w" + i, "f", wMon.plusDays(i).toString(), 540, 1020, 0));
    PayCalculator.Result rWk48 = PayCalculator.calculate(list(five), wk48, wMon, wMon.plusWeeks(1));
    ok("5인+ 월~토 8h(48h): 기본 480,000 + 주40h 초과 연장 40,000 + 주휴 80,000(8h×10,000) = 600,000", rWk48.gross == 600000L
        && rWk48.overtimeMinutes == 480 && rWk48.overtimeExtra == 40000L && rWk48.weeklyAllowance == 80000L && rWk48.holidayMinutes == 0);
    List<Shift> wkHol = new ArrayList<>();
    for (int i = 0; i < 4; i++) wkHol.add(new Shift("h" + i, "f", LocalDate.of(2026, 12, 21).plusDays(i).toString(), 540, 1020, 0));
    wkHol.add(new Shift("h4", "f", "2026-12-25", 540, 1140, 0)); // 휴일 10h
    PayCalculator.Result rWkHol = PayCalculator.calculate(list(five), wkHol, wkFrom, wkTo);
    ok("5인+ 월~목 8h + 휴일 10h: 기본 420,000 + 휴일 60,000 + 주휴 80,000 = 560,000, 주40h 연장 0(휴일 제외 32h)", rWkHol.gross == 560000L
        && rWkHol.overtimeMinutes == 0 && rWkHol.holidayExtra == 60000L && rWkHol.weeklyAllowance == 80000L);

    // PayStats — 해 넘김 최저시급 가중·윤년
    LocalDate[] stFrom = PayCycle.rangeFor(2026, 12, 25);
    Workplace stW = baseWorkplace("sw", "연말", 10700);
    List<Shift> stS = new ArrayList<>();
    stS.add(new Shift("s1", "sw", "2026-12-28", 9 * 60, 17 * 60, 0)); // 2026 8h
    stS.add(new Shift("s2", "sw", "2027-01-05", 9 * 60, 13 * 60, 0)); // 2027 4h
    PayCalculator.Result stR = PayCalculator.calculate(list(stW), stS, stFrom[0], stFrom[1]);
    PayStats st = PayStats.of(stR, stS, null);
    ok("PayStats 해 넘김: 근무시간 가중 최저시급 10,447원·2026·2027 가중 표시", st.minutes == 720 && st.averageHourlyWage == 10700L
        && st.minimumWage == 10447L && st.crossYearWeighted && st.minimumWageBasis.equals("2026년 10,320원·2027년 10,700원 가중")
        && st.minWageGap == 253L && st.minWageRatioPercent == 102 && st.minWageSentence().contains("연도별 최저시급 가중값 10,447원"));
    LocalDate[] stLeapFrom = PayCycle.rangeFor(2028, 2, 1);
    List<Shift> stLeapS = new ArrayList<>();
    stLeapS.add(new Shift("sl1", "sw", "2028-02-29", 9 * 60, 17 * 60, 0)); // 윤년 2/29 8h
    PayStats stLeap = PayStats.of(PayCalculator.calculate(list(stW), stLeapS, stLeapFrom[0], stLeapFrom[1]), stLeapS, null);
    ok("PayStats 윤년 2/29: 480분·최저시급 10,700원(2027년 고시)·가중 아님", stLeap.minutes == 480 && stLeap.minimumWage == 10700L
        && !stLeap.crossYearWeighted && stLeap.minimumWageBasis.equals("2027년 최저시급 10,700원") && stLeap.minWageGap == 0L);

    // ---- [7] BackupValidator 요약 + 5,000건 왕복 성능·메모리
    PayData big = new PayData();
    Workplace bigW = baseWorkplace("bw", "대량가게", 10320);
    big.workplaces.add(bigW);
    big.templates.add(new ShiftTemplate("tpl1", "오픈", "", 540, 900, 0));
    LocalDate bigStart = LocalDate.of(2024, 1, 1);
    for (int i = 0; i < 5000; i++) {
      Shift sh = new Shift("s" + i, "bw", bigStart.plusDays(i % 1000).toString(), 540 + (i % 60), 960 + (i % 90), 30);
      sh.memo = "메모 " + i;
      sh.absent = i % 97 == 0;
      big.shifts.add(sh);
    }
    long t0 = System.nanoTime();
    String bigJson = PayStore.encode(big);
    PayData bigBack = PayStore.decode(bigJson);
    long roundTripMs = (System.nanoTime() - t0) / 1000000L;
    Shift last = bigBack.shifts.get(bigBack.shifts.size() - 1);
    ok("5,000건 왕복: 건수·첫/끝 내용·결근·메모 유지", bigBack.shifts.size() == 5000 && bigBack.shifts.get(0).id.equals("s0")
        && last.id.equals("s4999") && last.memo.equals("메모 4999") && last.startMin == 540 + (4999 % 60) && last.breakMinutes == 30
        && bigBack.shifts.get(0).absent == big.shifts.get(0).absent && bigBack.workplace("bw") != null);
    ok("5,000건 왕복: JSON 1MB 미만·왕복 5초 미만(" + bigJson.length() + "자, " + roundTripMs + "ms)", bigJson.length() < 1_000_000 && roundTripMs < 5000L);
    ok("5,000건 id 재발급 없음(중복 id 0)", bigBack.shifts.get(100).id.equals("s100") && bigBack.shifts.get(4321).id.equals("s4321")
        && bigBack.shiftIds().size() == 5000);
    BackupValidator.Result vBig = BackupValidator.validate(bigJson);
    ok("5,000건 백업 검증: ok·경고 0·건수 요약", vBig.ok && vBig.warnings.isEmpty() && vBig.shiftCount == 5000 && vBig.workplaceCount == 1
        && vBig.templateCount == 1 && vBig.summaryText().startsWith("근무지 1개 · 근무 5,000건 · 템플릿 1개")
        && vBig.summaryText().contains("건너뛴 항목이나 보정한 값이 없습니다."));
    BackupValidator.Result vClean = BackupValidator.validate(PayStore.encode(PayData.defaults()));
    ok("정상 백업 요약: 보정 0·건너뜀 0", vClean.renamedIds == 0 && vClean.cleanedChars == 0 && vClean.adjustedTimes == 0 && vClean.clampedNumbers == 0
        && vClean.droppedItems == 0 && vClean.droppedShifts == 0 && vClean.unknownWorkplaceRefs == 0 && !vClean.defaultsAdded);
    String messy = "{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카\\u0000페\",\"hourlyWage\":99999999999},{\"id\":\"w1\",\"name\":\"둘째\",\"hourlyWage\":10320}, 5],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":1320,\"endMin\":120},"
        + "{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-13-40\",\"startMin\":540,\"endMin\":900},"
        + "{\"id\":\"s3\",\"workplaceId\":\"없음\",\"date\":\"2026-12-09\",\"startMin\":-5,\"endMin\":5000}],"
        + "\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\",\"workplaceId\":\"w1\",\"startMin\":540,\"endMin\":900}]}";
    BackupValidator.Result vMessy = BackupValidator.validate(messy);
    ok("복원 요약 카운트: 건너뜀·보정 건수 집계", vMessy.ok && vMessy.droppedItems == 1 && vMessy.droppedShifts == 1 && vMessy.renamedIds == 2
        && vMessy.cleanedChars == 1 && vMessy.adjustedTimes == 1 && vMessy.clampedNumbers == 1 && vMessy.unknownWorkplaceRefs == 1 && !vMessy.defaultsAdded);
    String ms = vMessy.summaryText();
    ok("복원 요약 문구: 근무지·근무·템플릿 수 + 건너뜀/보정/참고", ms.startsWith("근무지 2개 · 근무 2건 · 템플릿 1개")
        && ms.contains("건너뜀: 객체가 아닌 항목 1개, 날짜가 잘못된 근무 1건")
        && ms.contains("보정: 중복 id 2개에 새 id, 제어문자·반쪽 이모지 1개 정리, 범위 밖 시각 1건 보정, 범위 밖 숫자 1건 보정")
        && ms.contains("참고: 등록되지 않은 근무지를 가리키는 근무 1건"));
    BackupValidator.Result vEmpty = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[],\"shifts\":[],\"templates\":[]}");
    ok("빈 백업 요약: 기본값 추가 안내", vEmpty.ok && vEmpty.defaultsAdded && vEmpty.summaryText().contains("기본 근무지·기본 템플릿 추가")
        && vEmpty.workplaceCount == 1 && vEmpty.templateCount == 2);
    // 짝 없는 서로게이트·제어문자가 요약 카운트와 디코드에 그대로 반영
    String broken = "{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"a\\ud83db\",\"memo\":\"m\\u0007n\"}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900,\"memo\":\"x\\udc00y\"}],\"templates\":[]}";
    BackupValidator.Result vBroken = BackupValidator.validate(broken);
    ok("깨진 글자 3개(반쪽 이모지 2·제어문자 1): 정리 카운트 3·요약 문구", vBroken.ok && vBroken.cleanedChars == 3
        && !hasLoneSurrogate(vBroken.data.workplaces.get(0).name) && !hasLoneSurrogate(vBroken.data.shifts.get(0).memo)
        && vBroken.summaryText().contains("제어문자·반쪽 이모지 3개 정리"));

    // ---- [8] DocumentParser·ScanIntake — 한국어 계약서 형식·오탐 방지
    DocumentParser.Parsed pSio = DocumentParser.parse("근로계약서\n사업장명: (주)미소마트\n시업 09:00 종업 18:00\n휴게시간 1시간\n시급은 10,320원으로 한다.");
    ok("파서: 시업 09:00 종업 18:00 → 09:00~18:00·휴게 60분", pSio.startMin != null && pSio.startMin == 540 && pSio.endMin == 1080 && pSio.breakMinutes == 60);
    DocumentParser.Parsed pAtt = DocumentParser.parse("근로계약서\n출근시간 09:00 / 퇴근시간 17:30\n시급 10,320원\n사업장명: 달빛카페");
    ok("파서: 출근시간 09:00 / 퇴근시간 17:30", pAtt.startMin != null && pAtt.startMin == 540 && pAtt.endMin == 1050);
    DocumentParser.Parsed pNightAtt = DocumentParser.parse("출근 22:00 퇴근 07:00\n휴게 1시간\n시급 10,320원");
    ok("파서: 출근 22:00 퇴근 07:00 → 자정 넘김 22:00~익일 07:00", pNightAtt.startMin != null && pNightAtt.startMin == 1320 && pNightAtt.endMin == 1860);
    eq("파서: 사업장명 꼬리의 파이프(|) 구분자 제거", "(주)달빛", DocumentParser.parse("급여명세서 | 사업장명 : (주)달빛 | 시급 : 11,000 | 실수령액 : 900,000").workplaceName);
    DocumentParser.Parsed pMonthly = DocumentParser.parse("급여명세서\n사업장명: 카페\n월 급여액: 2,156,880원");
    ok("파서: '월 급여액' 라벨 → 월급 2,156,880·시급 역산 10,320", pMonthly.monthlyWage != null && pMonthly.monthlyWage == 2156880L
        && pMonthly.hourlyWage == 10320L && pMonthly.hourlyDerivedFromMonthly);
    DocumentParser.Parsed pClassic = DocumentParser.parse("2026년 12월 급여명세서\n사업장명: 행복카페\n시급: 10,320원\n기본급 1,650,000\n주휴수당 165,000\n연장근로수당 120,000\n야간근로수당 30,000\n국민연금 107,800\n건강보험 76,900\n장기요양 10,100\n고용보험 19,100\n소득세 45,000\n지방소득세 4,500\n공제합계 262,600\n실수령액 1,700,000");
    ok("파서: 표 형태 급여명세서 14개 항목·공제 추정(4대보험)", pClassic.workplaceName.equals("행복카페") && pClassic.basePay == 1650000L && pClassic.weeklyAllowancePay == 165000L
        && pClassic.overtimePay == 120000L && pClassic.nightPay == 30000L && pClassic.pension == 107800L && pClassic.totalDeduction == 262600L
        && pClassic.netPay == 1700000L && pClassic.taxMode.equals(PayRules.TAX_INSURANCE) && pClassic.filledCount() == 15);
    DocumentParser.Parsed pMinNotice = DocumentParser.parse("2027년 최저시급 10,700원 안내\n우리 가게 시급 10,500원\n급여명세서\n사업장명: 카페A");
    eq("파서: 최저시급 안내 문구를 실제 시급으로 읽지 않음", 10500L, (Object) pMinNotice.hourlyWage);
    DocumentParser.Parsed pOcr = DocumentParser.parse("급여명세서\n사업장명: ○○분식\n시급: 1O,32O원\n기본급 1O0,000\n실수령액 2,O00,000원");
    ok("파서: OCR O→0 보정 유지", pOcr.hourlyWage == 10320L && pOcr.basePay == 100000L && pOcr.netPay == 2000000L);
    ok("ScanIntake 오탐 방지: 이모지·인사·급여명세서라는 말만 있는 글은 후보 아님", !ScanIntake.looksLikeDocument("😀😀😀😀😀😀😀😀😀😀😀😀")
        && !ScanIntake.looksLikeDocument("급여명세서 이메일 보내드렸어요 확인해주세요") && !ScanIntake.looksLikeDocument("야 오늘 10시 30분에 만나자~ 나 시급 12,000원이래")
        && !ScanIntake.looksLikeDocument("1234567890"));
    ok("ScanIntake: 급여명세서·계약서 글은 후보로 감지", ScanIntake.looksLikeDocument("급여명세서\n사업장명: 🍀카페\n시급: 10,320원")
        && ScanIntake.looksLikeDocument("근로계약서\n시업 09:00 종업 18:00\n시급 10,320원"));
    String hugeDoc = repeat("가", 99999) + "😀" + "\n급여명세서\n시급 10,320원";
    String cutDoc = DocumentParser.truncate(hugeDoc);
    ok("10만 자 경계: 이모지 반쪽 없이 99,999자로 자르고 뒤쪽 문서는 해석 범위 밖", cutDoc.length() == 99999 && !hasLoneSurrogate(cutDoc)
        && DocumentParser.parse(hugeDoc).hourlyWage == null && !ScanIntake.looksLikeDocument(hugeDoc));
    DocumentParser.Parsed pAtCap = DocumentParser.parse(repeat("x", 90000) + "\n급여명세서\n시급 10,320원\n실수령액 1,000,000원");
    ok("10만 자 이내 문서는 정상 해석·안내 없음", pAtCap.hourlyWage == 10320L && pAtCap.netPay == 1000000L && pAtCap.notes.isEmpty());
    ok("DocumentParser 소스: P_TIME_PAIR·파이프 꼬리 정리", parserSrc.contains("P_TIME_PAIR") && parserSrc.contains("|\\\\||｜"));

    // ---- [9] 주휴 합계 배지가 정산 텍스트에도 들어감
    PayData td = new PayData();
    td.workplaces.add(w10320);
    td.shifts.add(new Shift("x1", "w", leapMon.toString(), 9 * 60, 9 * 60 + 474, 0));
    td.shifts.add(new Shift("x2", "w", leapMon.plusDays(1).toString(), 9 * 60, 9 * 60 + 420, 0));
    PayCalculator.Result tr = PayCalculator.calculate(td.workplaces, td.shifts, leapMon, leapMon.plusWeeks(1));
    String txt = PayStore.exportSummaryText(td, tr, "12월 정산");
    ok("정산 텍스트: [주별 주휴] 아래 합계 배지 줄", txt.contains("[주별 주휴] 주휴 0원 · 15시간 부족 1주(더 일하면 최대 +30,960원)\n- 받은 주휴 합계 0원 · 더 일하면 최대 +30,960원\n")
        && txt.contains("- 1주차 12/7~12/13"));

    // ---- [10] 템플릿 1탭 등록(중복 방지)·대량 id 생성
    PayData tp = new PayData();
    Workplace tw = baseWorkplace("tw", "카페", 10320);
    tw.breakMinutes = 30;
    Workplace tw2 = baseWorkplace("tw2", "편의점", 10700);
    tp.workplaces.add(tw);
    tp.workplaces.add(tw2);
    ShiftTemplate tplOpen = new ShiftTemplate("t1", "오픈 09:00~15:00", "", 540, 900, 0);
    ShiftTemplate tplFixed = new ShiftTemplate("t2", "마감", "tw2", 1020, 1380, 0);
    ShiftPlanner.TemplateAdd ta1 = ShiftPlanner.addTemplate(tp, tplOpen, LocalDate.of(2026, 12, 26), "tw2");
    ok("addTemplate: 템플릿에 근무지 없으면 선택 근무지(tw2)·휴게는 근무지 기본값 없음(0)", ta1.added() && tp.shifts.size() == 1
        && ta1.workplace.id.equals("tw2") && ta1.shift.workplaceId.equals("tw2") && ta1.shift.startMin == 540 && ta1.shift.endMin == 900
        && ta1.shift.breakMinutes == 0 && ta1.shift.date.equals("2026-12-26"));
    ShiftPlanner.TemplateAdd ta2 = ShiftPlanner.addTemplate(tp, tplOpen, LocalDate.of(2026, 12, 26), "tw2");
    ok("addTemplate: 같은 템플릿을 다시 눌러도 중복 추가 안 함", ta2.duplicate() && !ta2.added() && tp.shifts.size() == 1 && ta2.code == ShiftPlanner.DUPLICATE);
    ShiftPlanner.TemplateAdd ta3 = ShiftPlanner.addTemplate(tp, tplOpen, LocalDate.of(2026, 12, 26), "tw");
    ok("addTemplate: 다른 근무지로 고르면 같은 시간도 그 근무지 기준으로 추가", ta3.added() && tp.shifts.size() == 2
        && ta3.shift.workplaceId.equals("tw") && ta3.shift.breakMinutes == 30);
    ShiftPlanner.TemplateAdd ta4 = ShiftPlanner.addTemplate(tp, tplFixed, LocalDate.of(2026, 12, 27), "tw");
    ok("addTemplate: 템플릿에 지정된 근무지(tw2)를 우선", ta4.added() && ta4.shift.workplaceId.equals("tw2") && ta4.shift.startMin == 1020);
    ok("addTemplate: 새 id는 기존과 겹치지 않음", !ta1.shift.id.equals(ta3.shift.id) && !ta3.shift.id.equals(ta4.shift.id) && !ta4.shift.id.equals(ta1.shift.id)
        && tp.shifts.get(1).id.equals(ta3.shift.id));
    ShiftPlanner.TemplateAdd taBad = ShiftPlanner.addTemplate(tp, null, LocalDate.of(2026, 12, 26), "tw");
    ShiftPlanner.TemplateAdd taNoW = ShiftPlanner.addTemplate(new PayData(), tplOpen, LocalDate.of(2026, 12, 26), "tw");
    PayData brokenW = new PayData();
    brokenW.workplaces.add(new Workplace(null, "이름없음", 0, 10320));
    ShiftPlanner.TemplateAdd taBroken = ShiftPlanner.addTemplate(brokenW, tplOpen, LocalDate.of(2026, 12, 26), "tw");
    ok("addTemplate: null 템플릿·근무지 없음 → INVALID, id 없는 근무지만 있으면 NO_WORKPLACE", taBad.code == ShiftPlanner.INVALID
        && taNoW.code == ShiftPlanner.INVALID && taBroken.code == ShiftPlanner.NO_WORKPLACE && brokenW.shifts.isEmpty());
    PayData tpFill = new PayData();
    tpFill.workplaces.add(tw);
    tpFill.shifts.add(new Shift("s1", "tw", "2026-12-08", 540, 900, 0));
    int filled = ShiftPlanner.fillTemplate(tpFill, tplOpen, LocalDate.of(2026, 12, 7), new boolean[] {true, true, false, false, false, false, true}, 2, "tw");
    ok("fillTemplate: 기존 s1과 겹치는 날은 건너뛰고 새 id는 s1과 겹치지 않음", filled == 5 && tpFill.shifts.size() == 6
        && !tpFill.shifts.get(1).id.equals("s1") && tpFill.shiftIds().size() == 6);

    // ---- [11] MainActivity — SAF 대기 파일·복원 요약 카드·템플릿 1탭·주휴 합계 배지
    ok("MainActivity: 날짜 상세에 템플릿 1탭 추가 연결", mainSrc.contains("이 날에 템플릿으로 바로 추가") && mainSrc.contains("ShiftPlanner.addTemplate(data, t, date, activeWorkplaceId)")
        && mainSrc.contains("added.duplicate()") && mainSrc.contains("private boolean addShiftFromTemplate") && mainSrc.contains("if (addShiftFromTemplate(t, date)) dialog.dismiss();"));
    ok("MainActivity: SAF 대기 글을 캐시 파일에 두고 Bundle엔 종류만", mainSrc.contains("PENDING_EXPORT_FILE = \"pending_export.txt\"") && mainSrc.contains("stagePendingExport(\"csv\"")
        && mainSrc.contains("stagePendingExport(\"json\"") && mainSrc.contains("out.putString(\"pendingExportKind\"") && mainSrc.contains("finishPendingExport(resultCode, result, \"csv\"")
        && mainSrc.contains("out.putString(\"pendingCsvText\", pendingCsvText == null || pendingCsvText.length() > 64 * 1024"));
    ok("MainActivity: 대기 글을 잃으면 조용히 넘기지 않고 실패 안내", mainSrc.contains("저장할 내용을 찾지 못했습니다") && mainSrc.contains("readPendingExport()")
        && mainSrc.contains("clearPendingExport()") && mainSrc.contains("exportSavedSummary(kind, bytes.length)"));
    ok("MainActivity: 복원 결과 상세 요약 카드", mainSrc.contains("res.summaryText()") && mainSrc.contains("showGlassDialog(\"백업 복원 완료\", msg.toString()")
        && validatorSrc.contains("public String summaryText()"));
    ok("MainActivity: WEEKLY ALLOWANCE 주휴 합계 배지·표는 급여·통계 탭 유지, 달력 주별 칩은 제거(v0.1.3)", mainSrc.contains("audit.totalsLine()")
        && mainSrc.contains("audit.detail()") && mainSrc.contains("이 주 근무 수정") && !mainSrc.contains("private View weekChip(")
        && NarrowLayout.calendarWeekChipTextWidthDp(360) == 200f && mainSrc.contains("private View buildDayCell(final CalendarGrid.Cell cell, NarrowLayout.CalendarCellFit fit, int maxChips)")
        && mainSrc.contains("card.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));"));

    // ---- [12] 360~599dp 좁은 화면 + WCAG 추가 대비
    ok("360dp: 누수 점검 상자 글자폭 228dp·주별 칩 글자 최대 200dp", NarrowLayout.calloutTextWidthDp(360) == 228f
        && NarrowLayout.calendarWeekChipTextWidthDp(360) == 200f && NarrowLayout.calloutTextWidthDp(360) >= 200f);
    ok("360dp: 날짜 상세 다이얼로그 안쪽 280dp·템플릿 칩 글자폭 252dp", NarrowLayout.dayDialogInnerWidthDp(360) == 280f
        && NarrowLayout.dayDialogChipTextWidthDp(360) == 252f && NarrowLayout.dayDialogInnerWidthDp(599) == 472f);
    int narrowBad = 0;
    for (int wd = 360; wd <= 599; wd++) {
      if (NarrowLayout.calloutTextWidthDp(wd) < 200f) narrowBad++;
      if (NarrowLayout.calendarWeekChipTextWidthDp(wd) > NarrowLayout.cardContentWidthDp(wd) - 24f) narrowBad++;
      if (NarrowLayout.calendarWeekChipTextWidthDp(wd) < 190f) narrowBad++;
      if (NarrowLayout.dayDialogChipTextWidthDp(wd) < 200f) narrowBad++;
      if (NarrowLayout.dayDialogInnerWidthDp(wd) > 472f) narrowBad++;
    }
    ok("360~599dp: 누수 상자·주별 칩·템플릿 칩 글자폭이 화면을 넘지 않음", narrowBad == 0);
    Map<String, Integer> lc6 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc6 = colorMap(read("res/values-night/colors.xml"));
    int badNewPairs = 0;
    for (String bg : new String[] {"op_warning_container", "op_success_container", "op_primary_container", "op_danger_container", "op_choice_fill"}) {
      if (Palette.contrastRatio(lc6.get("op_text"), lc6.get(bg)) < 4.5) badNewPairs++;
      if (Palette.contrastRatio(dc6.get("op_text"), dc6.get(bg)) < 4.5) badNewPairs++;
      if (Palette.contrastRatio(lc6.get("op_text_secondary"), lc6.get(bg)) < 4.5) badNewPairs++;
      if (Palette.contrastRatio(dc6.get("op_text_secondary"), dc6.get(bg)) < 4.5) badNewPairs++;
    }
    ok("WCAG: 누수 점검 상자·템플릿 칩 글자 ≥ 4.5(라이트·다크)", badNewPairs == 0);
    ok("WCAG 비텍스트: 선택 칩 테두리 3:1 이상(배경·표면·표면높음)", Palette.contrastRatio(lc6.get("op_choice_stroke"), lc6.get("op_background")) >= 3.0
        && Palette.contrastRatio(dc6.get("op_choice_stroke"), dc6.get("op_background")) >= 3.0
        && Palette.contrastRatio(lc6.get("op_choice_stroke"), lc6.get("op_surface_high")) >= 3.0
        && Palette.contrastRatio(dc6.get("op_choice_stroke"), dc6.get("op_surface_high")) >= 3.0);
  }

  private static int countOccurrences(String s, String needle) {
    if (s == null || needle == null || needle.isEmpty()) return 0;
    int n = 0;
    int from = 0;
    while (true) {
      int i = s.indexOf(needle, from);
      if (i < 0) return n;
      n++;
      from = i + needle.length();
    }
  }

  // ---------------------------------------------------------------- O. v0.0.7 features & audit

  /** v0.0.7의 최근 6개월·최저임금 경계 테스트용 한 근무. */
  private static List<Shift> oneShift(String wid, String date, int startMin, int endMin) {
    List<Shift> out = new ArrayList<>();
    out.add(new Shift("only", wid, date, startMin, endMin, 0));
    return out;
  }

  private static void v007FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String plannerSrc = read("src/dev/warage/paycal/ShiftPlanner.java");
    String recentSrc = read("src/dev/warage/paycal/RecentMonths.java");

    // ---- [1] AppUpdater.readHtmlTag — 1~48바이트 청크·겹치는 접두·O(n)·96자 상한·href 뒤 rel canonical
    String page = "<!doctype html><html><head><meta charset=\"utf-8\"><title>PayCal v0.0.7 · 한글 😀</title>"
        + "<link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.7\"></head>"
        + "<body><a href=\"/WaraGe/PayCal/releases/tag/v0.0.1\">이전</a><p>한글과 이모지 😀🎉</p></body></html>";
    boolean chunksAll = true;
    String chunkBad = "";
    for (int c = 1; c <= 48; c++) {
      String t = readTagChunked(page, c, AppUpdater.MAX_HTML_BYTES);
      if (!"v0.0.7".equals(t)) {
        chunksAll = false;
        if (chunkBad.isEmpty()) chunkBad = c + "→" + t;
      }
    }
    ok("readHtmlTag: 1~48바이트 모든 청크 컷에서 한글·이모지 페이지의 canonical v0.0.7(" + chunkBad + ")", chunksAll);
    String hrefFirst = "<a href='/x/releases/tag/v0.0.1'>old</a>"
        + "<link href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.7\" rel=\"canonical\">";
    boolean hrefFirstAll = true;
    String hrefBad = "";
    for (int c = 1; c <= 48; c++) {
      String t = readTagChunked(hrefFirst, c, 4096);
      if (!"v0.0.7".equals(t)) {
        hrefFirstAll = false;
        if (hrefBad.isEmpty()) hrefBad = c + "→" + t;
      }
    }
    ok("readHtmlTag: 옛 태그가 앞에 있어도 href가 rel보다 앞선 canonical v0.0.7 우선(" + hrefBad + ")", hrefFirstAll);
    String overlap1 = "<a href='/WaraGe/PayCal/releases/releases/tag/v0.0.9'>x</a>";
    String overlap2 = "<div>/releases/releases/releases/tag/v0.0.10'</div>";
    boolean overlapAll = true;
    for (int c = 1; c <= 48; c++) {
      if (!"v0.0.9".equals(readTagChunked(overlap1, c, 4096)) || !"v0.0.10".equals(readTagChunked(overlap2, c, 4096))) {
        overlapAll = false;
        break;
      }
    }
    ok("readHtmlTag: 겹치는 접두(/releases/releases/tag/…)를 1~48바이트 청크 모두에서 놓치지 않는다", overlapAll);
    eq("tagFromHtml: 겹치는 접두도 v0.0.9", "v0.0.9", AppUpdater.tagFromHtml(overlap1));
    StringBuilder longTag = new StringBuilder("<a href='/x/releases/tag/");
    for (int i = 0; i < 97; i++) longTag.append('a');
    String longOnly = longTag.toString() + "'>x</a>";
    longTag.append("'>x</a><a href='/x/releases/tag/v0.0.8'>y</a>");
    ok("readHtmlTag: 96자 초과 태그는 잘라 쓰지 않고 버리고 다음 완성 태그 v0.0.8",
        "v0.0.8".equals(readTagChunked(longTag.toString(), 5, 4096)) && readTagChunked(longOnly, 3, 4096) == null
            && AppUpdater.tagFromReleaseLocation("<a href='/x/releases/tag/" + repeat("a", 97) + "'>") == null
            && AppUpdater.tagFromReleaseLocation("<a href='/x/releases/tag/" + repeat("a", 96) + "'>") != null);
    StringBuilder densePage = new StringBuilder(2 * 1024 * 1024);
    while (densePage.length() < 2 * 1024 * 1024 - 32) densePage.append("/releases/tag/aaaaaaaaaa");
    long denseT0 = System.nanoTime();
    String denseTag = readTagChunked(densePage.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long denseMs = (System.nanoTime() - denseT0) / 1000000L;
    ok("readHtmlTag: 2MB 마커 밀집 페이지(후보 8만+개)도 선형 시간(<5초, " + denseMs + "ms)·첫 태그 유지",
        "aaaaaaaaaa".equals(denseTag) && denseMs < 5000L);
    ok("readHtmlTag 소스: 전체 raw 복사 제거(링 창)·KMP 실패 함수·96자 상한", !updaterSrc.contains("raw.toByteArray()")
        && updaterSrc.contains("TAG_MARKER_FAILURE") && updaterSrc.contains("RING_SIZE") && updaterSrc.contains("MAX_TAG_CHARS = 96")
        && updaterSrc.contains("candOverflow"));

    // ---- [2] AppUpdater JSON 중첩 64 제한·StackOverflowError 방어·parseSha256File 빈 파일
    String deep64 = "{\"tag_name\":\"v0.0.7\",\"x\":" + repeat("[", 63) + repeat("]", 63) + "}";
    String deep65 = "{\"tag_name\":\"v0.0.7\",\"x\":" + repeat("[", 64) + repeat("]", 64) + "}";
    AppUpdater.ReleaseInfo relDeep64 = AppUpdater.parseReleaseJson(deep64);
    AppUpdater.ReleaseInfo relDeep65 = AppUpdater.parseReleaseJson(deep65);
    ok("parseReleaseJson: 중첩 64단계(루트 포함) 허용·65단계 null", relDeep64 != null && "0.0.7".equals(relDeep64.version) && relDeep65 == null);
    boolean soSafe = true;
    try {
      String hugeDeep = "{\"tag_name\":\"v0.0.7\",\"x\":" + repeat("[", 200000) + repeat("]", 200000) + "}";
      if (AppUpdater.parseReleaseJson(hugeDeep) != null) soSafe = false;
    } catch (Throwable t) {
      soSafe = false;
    }
    ok("parseReleaseJson: 20만 단계 중첩도 StackOverflowError 없이 null", soSafe && updaterSrc.contains("StackOverflowError")
        && updaterSrc.contains("MAX_JSON_DEPTH = 64"));
    ok("Json: 64단계 배열 허용·65단계는 중첩 예외", Json.parse(repeat("[", 64) + "1" + repeat("]", 64)) instanceof List
        && throwsIllegal(() -> Json.parse(repeat("[", 65) + "1" + repeat("]", 65))));
    ok("parseSha256File: 빈 문자열·BOM만·공백만·null → 예외 없이 null", AppUpdater.parseSha256File("") == null
        && AppUpdater.parseSha256File("\uFEFF") == null && AppUpdater.parseSha256File(" \n\t") == null && AppUpdater.parseSha256File(null) == null);
    String hex7 = sha256("paycal-0.0.7");
    ok("parseSha256File 엄격: 탭·* 허용, 비분리 공백·sha256: 접두·다른 두 해시는 거부", hex7.equals(AppUpdater.parseSha256File(hex7 + "\t PayCal-0.0.7.apk"))
        && hex7.equals(AppUpdater.parseSha256File("\uFEFF" + hex7 + " *PayCal-0.0.7.apk\n"))
        && AppUpdater.parseSha256File(hex7 + "\u00A0PayCal-0.0.7.apk") == null
        && AppUpdater.parseSha256File("sha256:" + hex7) == null
        && AppUpdater.parseSha256File(hex7 + "  a.apk\n" + sha256("other") + "  b.apk") == null);

    // ---- [3] PayStore / BackupValidator / ShiftPlanner
    StringBuilder dup = new StringBuilder("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320}],\"shifts\":[");
    for (int i = 0; i < 8000; i++) {
      if (i > 0) dup.append(',');
      dup.append("{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900}");
    }
    dup.append("],\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\"}]}");
    long dupT0 = System.nanoTime();
    PayData dupData = PayStore.decode(dup.toString());
    long dupMs = (System.nanoTime() - dupT0) / 1000000L;
    Set<String> dupIds = new HashSet<>();
    for (Shift s : dupData.shifts) dupIds.add(s.id);
    ok("PayStore.decode: 중복 id 8,000건도 선형(≤2초, " + dupMs + "ms)·모든 근무 id 서로 다름", dupData.shifts.size() == 8000
        && dupIds.size() == 8000 && dupData.shifts.get(0).id.equals("s1") && dupMs < 2000L && storeSrc.contains("class IdAllocator"));
    PayData noId = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"name\":\"가게\"},{\"name\":\"둘째\"}],"
        + "\"shifts\":[{\"workplaceId\":\"w1\",\"date\":\"2026-12-07\"},{\"workplaceId\":\"w1\",\"date\":\"2026-12-08\"}],\"templates\":[]}");
    ok("PayStore.decode: 빈 id도 새 id(w1·w2 / s1·s2)로 서로 다르게", noId.workplaces.get(0).id.equals("w1") && noId.workplaces.get(1).id.equals("w2")
        && noId.shifts.get(0).id.equals("s1") && noId.shifts.get(1).id.equals("s2"));
    List<String> contiguous = new ArrayList<>();
    for (int i = 1; i <= 12000; i++) contiguous.add("s" + i);
    long idT0 = System.nanoTime();
    String nextId = PayData.newId("s", contiguous);
    long idMs = (System.nanoTime() - idT0) / 1000000L;
    ok("PayData.newId: s1..s12000 연속 id에서도 s12001을 선형 시간에(≤500ms, " + idMs + "ms)", "s12001".equals(nextId) && idMs < 500L);
    PayData norm = new PayData();
    norm.workplaces.add(baseWorkplace("w1", "가게", 10320));
    norm.shifts.add(new Shift("s1", "w1", "2026-12-07", 22 * 60, 6 * 60, 30));
    norm.templates.add(new ShiftTemplate("t1", "마감", "w1", 17 * 60, 1 * 60, 0));
    String norm1 = PayStore.encode(norm).replaceAll("\"exportedAt\":\"[^\"]*\"", "");
    String norm2 = PayStore.encode(PayStore.decode(PayStore.encode(norm))).replaceAll("\"exportedAt\":\"[^\"]*\"", "");
    ok("자기 백업 왕복: encode가 시각을 정규화해 재백업과 바이트까지 같다(왕복 멱등)", norm1.equals(norm2)
        && norm1.contains("\"startMin\":1320,\"endMin\":1800") && norm1.contains("\"startMin\":1020,\"endMin\":1500"));

    PayData max = new PayData();
    Workplace mw = new Workplace("w1", "최대 가게 😀", 7, PayStore.MAX_HOURLY_WAGE);
    mw.breakMinutes = 600; mw.fivePlus = true; mw.weeklyAllowance = false; mw.taxMode = PayRules.TAX_INSURANCE;
    mw.payStartDay = 28; mw.payDay = 31; mw.mealAllowance = PayStore.MAX_ALLOWANCE; mw.absenceDeduct = PayStore.MAX_ALLOWANCE;
    mw.monthlyGoal = PayStore.MAX_MONTHLY_GOAL; mw.memo = "메모\n줄2\t탭 😀";
    max.workplaces.add(mw);
    max.templates.add(new ShiftTemplate("tpl1", "마감", "w1", 1020, 1500, 30));
    LocalDate mxStart = LocalDate.of(2026, 1, 1);
    for (int i = 0; i < 12000; i++) {
      Shift s = new Shift("s" + i, "w1", mxStart.plusDays(i % 365).toString(), 540 + (i % 60), 960 + (i % 300), 30);
      s.memo = "메모 " + i;
      max.shifts.add(s);
    }
    long mxT0 = System.nanoTime();
    String mxJson = PayStore.encode(max);
    BackupValidator.Result mxVal = BackupValidator.validate(mxJson);
    PayData mxBack = PayStore.decode(mxJson);
    String mxAgain = PayStore.encode(mxBack).replaceAll("\"exportedAt\":\"[^\"]*\"", "");
    long mxMs = (System.nanoTime() - mxT0) / 1000000L;
    ok("최대 크기 자기 백업: 12,000건 " + mxJson.length() + "자/" + mxJson.getBytes(StandardCharsets.UTF_8).length + "바이트 — 검증 ok·경고 0·왕복 동일·≤5초(" + mxMs + "ms)",
        mxJson.length() <= BackupValidator.MAX_CHARS && mxJson.getBytes(StandardCharsets.UTF_8).length <= BackupValidator.MAX_BYTES
            && mxVal.ok && mxVal.warnings.isEmpty() && mxVal.shiftCount == 12000 && mxVal.workplaceCount == 1 && mxVal.templateCount == 1
            && mxBack.shifts.size() == 12000 && mxAgain.equals(mxJson.replaceAll("\"exportedAt\":\"[^\"]*\"", "")) && mxMs < 5000L
            && mxBack.workplace("w1").hourlyWage == PayStore.MAX_HOURLY_WAGE && mxBack.workplace("w1").monthlyGoal == PayStore.MAX_MONTHLY_GOAL
            && mxBack.workplace("w1").memo.equals("메모\n줄2\t탭 😀") && mxBack.shift("s11999").date.equals(mxStart.plusDays(11999 % 365).toString()));
    String glueA = "{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320,\"memo\":\"";
    String glueB = "\"}],\"shifts\":[],\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\",\"startMin\":540,\"endMin\":900}]}";
    int needChars = BackupValidator.MAX_CHARS - glueA.length() - glueB.length();
    String atChars = glueA + repeat("a", needChars) + glueB;
    String overChars = glueA + repeat("a", needChars + 1) + glueB;
    BackupValidator.Result vAtChars = BackupValidator.validate(atChars);
    BackupValidator.Result vOverChars = BackupValidator.validate(overChars);
    ok("최대 크기 경계(문자): 정확히 2,000,000자 허용·2,000,001자 거부", atChars.length() == BackupValidator.MAX_CHARS && vAtChars.ok
        && overChars.length() == BackupValidator.MAX_CHARS + 1 && !vOverChars.ok && vOverChars.errorText().contains("너무 큽니다"));
    int overheadBytes = (glueA + glueB).getBytes(StandardCharsets.UTF_8).length;
    int korean = 1_398_000;
    int padBytes = BackupValidator.MAX_BYTES - overheadBytes - korean * 3;
    String atBytes = glueA + repeat("가", korean) + repeat("a", padBytes) + glueB;
    String overBytes = glueA + repeat("가", korean) + repeat("a", padBytes + 1) + glueB;
    BackupValidator.Result vAtBytes = BackupValidator.validate(atBytes);
    BackupValidator.Result vOverBytes = BackupValidator.validate(overBytes);
    ok("최대 크기 경계(UTF-8 바이트): 정확히 4MB 허용·+1바이트 거부", padBytes > 0 && atBytes.getBytes(StandardCharsets.UTF_8).length == BackupValidator.MAX_BYTES
        && atBytes.length() <= BackupValidator.MAX_CHARS && vAtBytes.ok
        && overBytes.getBytes(StandardCharsets.UTF_8).length == BackupValidator.MAX_BYTES + 1 && !vOverBytes.ok
        && vOverBytes.errorText().contains("바이트"));
    String deepOk = "{\"schema\":\"paycal.v1\",\"workplaces\":[],\"shifts\":[],\"templates\":[],\"x\":" + repeat("[", 63) + repeat("]", 63) + "}";
    String deepBad = "{\"schema\":\"paycal.v1\",\"workplaces\":[],\"shifts\":[],\"templates\":[],\"x\":" + repeat("[", 64) + repeat("]", 64) + "}";
    BackupValidator.Result vDeepOk = BackupValidator.validate(deepOk);
    BackupValidator.Result vDeepBad = BackupValidator.validate(deepBad);
    BackupValidator.Result vDeepHuge = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"x\":" + repeat("[", 100000) + repeat("]", 100000) + "}");
    ok("Backup: 중첩 64단계 허용·65단계 거부(중첩 안내)·10만 단계도 예외 없이 거부", vDeepOk.ok && !vDeepBad.ok && vDeepBad.errorText().contains("중첩")
        && vDeepBad.errorText().contains("64") && !vDeepHuge.ok && vDeepHuge.errorText().contains("중첩"));

    PayData sp = new PayData();
    sp.workplaces.add(baseWorkplace("w1", "카페", 10320));
    for (int i = 0; i < 5000; i++) {
      sp.shifts.add(new Shift("s" + i, "w1", LocalDate.of(2026, 1, 1).plusDays(i % 300).toString(), 540 + (i % 400), 900 + (i % 400), 0));
    }
    sp.shifts.add(new Shift("cx1", "w1", "2027-05-01", 540, 600, 0));
    sp.shifts.add(new Shift("cx2", "w1", "2027-05-01", 700, 760, 0));
    sp.shifts.add(new Shift("cx3", "w1", "2027-05-01", 800, 860, 0));
    long spT0 = System.nanoTime();
    int spCopied = ShiftPlanner.copyDay(sp, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 6, 1));
    ShiftTemplate spTpl = new ShiftTemplate("t1", "오픈", "w1", 9 * 60, 15 * 60, 0);
    int spFilled = ShiftPlanner.fillTemplate(sp, spTpl, LocalDate.of(2027, 7, 5), new boolean[] {true, true, true, true, true, false, false}, 4, "w1");
    ShiftPlanner.TemplateAdd spAdd1 = ShiftPlanner.addTemplate(sp, spTpl, LocalDate.of(2027, 8, 2), "w1");
    ShiftPlanner.TemplateAdd spAdd2 = ShiftPlanner.addTemplate(sp, spTpl, LocalDate.of(2027, 8, 2), "w1");
    long spMs = (System.nanoTime() - spT0) / 1000000L;
    ok("ShiftPlanner 대량(5,000건): copyDay 3건·fillTemplate 4주 20건·addTemplate 중복 방지 ≤2초(" + spMs + "ms)",
        spCopied == 3 && spFilled == 20 && spAdd1.added() && spAdd2.duplicate() && sp.shifts.size() == 5000 + 3 + 3 + 20 + 1
            && new HashSet<>(sp.shiftIds()).size() == sp.shifts.size() && spMs < 2000L && plannerSrc.contains("class IdGen"));
    ok("MainActivity SAF 복구: 저장 화면 못 열면 대기 파일 삭제·새 시작·onResume·종료 때 잔류 파일 정리·대기 글 잃으면 안내",
        mainSrc.contains("clearPendingExport();\n        toast(\"파일 저장 화면을 열 수 없습니다\")")
            && mainSrc.contains("private void cleanupStalePendingExport()")
            && mainSrc.contains("cleanupStalePendingExport();\n")
            && mainSrc.contains("if (pendingExportKind != null) {\n      clearPendingExport();")
            && mainSrc.contains("if (isFinishing()) clearPendingExport();")
            && mainSrc.contains("저장할 내용을 찾지 못했습니다") && mainSrc.contains("if (!stagePendingExport(\"csv\", csv)) {\n        pendingCsvText = csv;"));

    // ---- [4] PayCalculator / WeeklyAudit / PayStats — 윤년·해 넘김·스플릿 결근·중복 가산·최저임금 경계
    LocalDate[] leap25 = PayCycle.rangeFor(2028, 2, 25);
    ok("윤년 2028: 2/25 정산 기간은 2/25~3/24(윤일 2/29 포함)", leap25[0].equals(LocalDate.of(2028, 2, 25)) && leap25[1].equals(LocalDate.of(2028, 3, 25)));
    Workplace leapW = baseWorkplace("lw", "윤년가게", 10700);
    List<Shift> leapShift = oneShift("lw", "2028-02-29", 9 * 60, 17 * 60);
    LocalDate[] leapFeb2 = PayCycle.rangeFor(2028, 2, 1);
    PayCalculator.Result rLeapDay = PayCalculator.calculate(list(leapW), leapShift, leapFeb2[0], leapFeb2[1]);
    List<List<CalendarGrid.Cell>> leapGrid = CalendarGrid.build(2028, 2, LocalDate.of(2028, 2, 29), list(leapW), leapShift);
    int leapInMonth = 0;
    for (List<CalendarGrid.Cell> wk : leapGrid) for (CalendarGrid.Cell c : wk) if (c.inMonth) leapInMonth++;
    ok("윤년 2/29 근무: 480분·2027 고시 최저시급 10,700원 경고 없음·달력 2028-02는 5주 29칸", rLeapDay.minutes == 480 && rLeapDay.warnings.isEmpty()
        && leapGrid.size() == 5 && leapInMonth == 29 && leapGrid.get(4).get(6).date.equals(LocalDate.of(2028, 3, 4)));

    Workplace yw = baseWorkplace("yw", "연말가게", 10000);
    yw.fivePlus = true;
    LocalDate yMon = LocalDate.of(2026, 12, 28);
    List<Shift> ys = new ArrayList<>();
    for (int i = 0; i < 4; i++) ys.add(weekShift("y" + i, "yw", yMon, i, 8));
    ys.add(new Shift("yhol", "yw", "2027-01-01", 9 * 60, 17 * 60, 0));
    PayCalculator.Result ry = PayCalculator.calculate(list(yw), ys, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25));
    WeeklyAudit.Summary ay = WeeklyAudit.of(ry, list(yw));
    ok("해 넘김 12/28~1/3 + 신정 8h(5인 이상): 기본 400,000·휴일 40,000·주휴 80,000·연장 0·총 520,000", ry.minutes == 2400
        && ry.basePay == 400000L && ry.holidayExtra == 40000L && ry.overtimeMinutes == 0 && ry.weeklyAllowance == 80000L && ry.gross == 520000L
        && ay.weeks.size() == 5 && ay.eligibleWeeks == 1 && ay.earned == 80000L && ay.weeks.get(1).status == WeeklyAudit.STATUS_ELIGIBLE);
    ok("해 넘김 최저임금 경고: 2026년 320원·2027년 700원 낮음 두 해 모두 + 연도 안내", ry.warnings.size() == 2
        && ry.warnings.get(0).contains("2026년 최저시급 10,320원") && ry.warnings.get(1).contains("2027년 최저시급 10,700원")
        && ry.minWageSpanNotice != null && ry.minWageSpanNotice.contains("2026·2027년"));

    Workplace sw = baseWorkplace("sw", "카페", 10320);
    sw.mealAllowance = 5000;
    sw.absenceDeduct = 20000;
    LocalDate swMon = LocalDate.of(2026, 12, 7);
    List<Shift> sa = new ArrayList<>();
    sa.add(new Shift("sp1", "sw", swMon.toString(), 9 * 60, 13 * 60, 0));
    Shift spAbs = new Shift("sp2", "sw", swMon.toString(), 14 * 60, 22 * 60, 0);
    spAbs.absent = true;
    sa.add(spAbs);
    for (int i = 1; i < 4; i++) sa.add(weekShift("spk" + i, "sw", swMon, i, 4));
    PayCalculator.Result rsa = PayCalculator.calculate(list(sw), sa, swMon, swMon.plusWeeks(1));
    WeeklyAudit.Summary asa = WeeklyAudit.of(rsa, list(sw));
    ok("스플릿 결근(같은 날 4h 출근+8h 결근): 16h·결근 1건/1일·주휴 0·놓친 주휴 33,024원·식대 4일·차감 1일", rsa.minutes == 960
        && rsa.absentCount == 1 && rsa.workplace("sw").absentDays == 1 && rsa.weeklyAllowance == 0L && rsa.mealAllowance == 20000L
        && rsa.absenceDeduct == 20000L && asa.forfeited == 33024L && asa.weeks.get(0).reason().equals("결근 1일로 주휴 제외"));
    List<Shift> saBoth = new ArrayList<>();
    for (Shift s : sa) saBoth.add(s.copy());
    saBoth.get(0).absent = true;
    PayCalculator.Result rsa2 = PayCalculator.calculate(list(sw), saBoth, swMon, swMon.plusWeeks(1));
    ok("스플릿 두 건 모두 결근: 결근 2건이지만 날짜 수 1일 → 차감 20,000원 한 번·식대 3일 15,000원·주휴 0", rsa2.absentCount == 2
        && rsa2.workplace("sw").absentDays == 1 && rsa2.absenceDeduct == 20000L && rsa2.mealAllowance == 15000L && rsa2.minutes == 720
        && rsa2.weeklyAllowance == 0L);

    Workplace pw = baseWorkplace("pw", "5인가게", 10000);
    pw.fivePlus = true;
    LocalDate samil = LocalDate.of(2027, 3, 1);
    List<Shift> ph = oneShift("pw", "2027-03-01", 16 * 60, 26 * 60);
    PayCalculator.Result rph = PayCalculator.calculate(list(pw), ph, samil, samil.plusDays(1));
    ok("5인 이상 휴일 10h + 야간 4h 중복 가산: 기본 100,000 + 휴일 60,000 + 야간 20,000 = 180,000·연장 0", rph.basePay == 100000L
        && rph.holidayExtra == 60000L && rph.nightExtra == 20000L && rph.overtimeMinutes == 0 && rph.holidayMinutes == 480
        && rph.holidayOverMinutes == 120 && rph.nightMinutes == 240 && rph.gross == 180000L);
    List<Shift> ps = new ArrayList<>();
    ps.add(new Shift("ps1", "pw", "2027-03-02", 9 * 60, 13 * 60, 0));
    ps.add(new Shift("ps2", "pw", "2027-03-02", 14 * 60, 20 * 60, 0));
    PayCalculator.Result rps = PayCalculator.calculate(list(pw), ps, LocalDate.of(2027, 3, 2), LocalDate.of(2027, 3, 3));
    ok("5인 이상 스플릿 4h+6h: 1일 8h 초과 2h만 연장 가산 10,000원(중복 없음)", rps.basePay == 100000L && rps.overtimeMinutes == 120
        && rps.overtimeExtra == 10000L && rps.gross == 110000L);
    Workplace pmin = baseWorkplace("pm", "5인미만", 10000);
    List<Shift> phMin = oneShift("pm", "2027-03-01", 16 * 60, 26 * 60);
    PayCalculator.Result rpm = PayCalculator.calculate(list(pmin), phMin, samil, samil.plusDays(1));
    ok("5인 미만은 휴일·야간 가산 0원", rpm.basePay == 100000L && rpm.holidayExtra == 0L && rpm.nightExtra == 0L && rpm.gross == 100000L);

    Workplace wMinus = baseWorkplace("wm", "미달경계", 10319);
    List<Shift> mMinus = oneShift("wm", "2026-12-07", 9 * 60, 17 * 60);
    PayCalculator.Result rm = PayCalculator.calculate(list(wMinus), mMinus, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    PayStats sm = PayStats.of(rm, mMinus, null);
    ok("최저임금 경계 10,319원: 경고 1원 낮음·비율 99%·-1원(100% 모순 제거)·문장 99%", rm.warnings.size() == 1
        && rm.warnings.get(0).contains("1원 낮습니다") && sm.minWageRatioPercent == 99 && sm.minWageGap == -1L
        && sm.minWageRatioLabel().equals("99% · -1원") && sm.minWageSentence().contains("최저임금 대비 99%"));
    Workplace wExact = baseWorkplace("we", "정확경계", 10320);
    List<Shift> mExact = oneShift("we", "2026-12-07", 9 * 60, 17 * 60);
    PayCalculator.Result rex = PayCalculator.calculate(list(wExact), mExact, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    PayStats sex = PayStats.of(rex, mExact, null);
    ok("최저임금 경계 10,320원: 경고 없음·100%·+0원", rex.warnings.isEmpty() && sex.minWageRatioPercent == 100 && sex.minWageGap == 0L
        && sex.minWageRatioLabel().equals("100% · +0원"));
    Workplace wPlus1 = baseWorkplace("wp1", "초과경계", 10321);
    List<Shift> mPlus1 = oneShift("wp1", "2026-12-07", 9 * 60, 17 * 60);
    PayCalculator.Result rp1 = PayCalculator.calculate(list(wPlus1), mPlus1, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
    PayStats sp1s = PayStats.of(rp1, mPlus1, null);
    ok("최저임금 경계 10,321원: 경고 없음·100%·+1원", rp1.warnings.isEmpty() && sp1s.minWageRatioPercent == 100 && sp1s.minWageGap == 1L
        && sp1s.minWageRatioLabel().equals("100% · +1원"));

    // ---- [5] 새 기능: 최근 6개월 비교·연간 누적(RecentMonths)·근무지 상태 배지
    PayData rd = new PayData();
    rd.workplaces.add(baseWorkplace("w1", "카페", 10320));
    rd.templates.add(new ShiftTemplate("tpl1", "오픈", "w1", 540, 900, 0));
    rd.shifts.add(new Shift("rs1", "w1", "2026-07-10", 9 * 60, 19 * 60, 0));
    rd.shifts.add(new Shift("rs2", "w1", "2026-08-10", 9 * 60, 19 * 60, 0));
    rd.shifts.add(new Shift("rs3", "w1", "2026-08-11", 9 * 60, 19 * 60, 0));
    rd.shifts.add(new Shift("rs4", "w1", "2026-12-10", 9 * 60, 19 * 60, 0));
    rd.shifts.add(new Shift("rs5", "w1", "2027-01-05", 9 * 60, 19 * 60, 0));
    RecentMonths.Trend rt = RecentMonths.of(rd.workplaces, rd.shifts, 1, null, 2026, 12, 6);
    ok("최근 6개월: 2026년 7월~12월·기록 3개월·평균 151,360원·최고 8월 247,680원", rt.title().equals("최근 6개월 추이 · 2026년 7월~12월")
        && rt.months.size() == 6 && rt.recordedMonths == 3 && rt.periodNet == 454080L && rt.averageNet == 151360L
        && rt.bestMonth != null && rt.bestMonth.month == 8 && rt.averageLine().equals("최근 3개월 평균 실수령 151,360원 · 최고 8월 247,680원"));
    ok("최근 6개월: 연간 누적(2026년) 454,080원·근무 40시간·기록 3개월", rt.annualLine().equals("2026년 누적 실수령 454,080원 · 근무 40시간 · 기록 3개월"));
    ok("최근 6개월: 달별 요약 줄·증감(7월→8월 +144,480원, 12월은 지난달 기록 없음)", rt.months.get(1).compactLine().equals("20h · 247,680원")
        && rt.months.get(1).line().equals("20시간 · 실수령 247,680원") && RecentMonths.deltaCompact(rt.months.get(0), rt.months.get(1)).equals("+144,480원")
        && RecentMonths.deltaLabel(rt.months.get(0), rt.months.get(1)).equals("지난달 대비 +144,480원")
        && rt.currentDeltaCompact().equals("—") && rt.currentDeltaLabel().equals("지난달 기록 없음")
        && rt.months.get(5).label().equals("2026년 12월") && rt.months.get(5).shortLabel(2026).equals("12월"));
    ok("최근 6개월 textLines: 평균·연간·달별 줄", rt.textLines().contains("2026년 8월: 20시간 · 실수령 247,680원 · 지난달 대비 +144,480원")
        && rt.textLines().contains("- 2026년 9월: 기록 없음") && rt.textLines().contains("- 2026년 누적 실수령 454,080원"));
    RecentMonths.Trend rt25 = RecentMonths.of(rd.workplaces, rd.shifts, 25, null, 2027, 1, 6);
    ok("최근 6개월(시작일 25·2027-01): 2026년 8월~2027년 1월·11월 정산에 12/10·12월 정산에 1/5·2027년 누적 103,200원",
        rt25.title().equals("최근 6개월 추이 · 2026년 8월~2027년 1월") && rt25.months.get(3).month == 11 && rt25.months.get(3).net == 103200L
            && rt25.months.get(4).month == 12 && rt25.months.get(4).net == 103200L && rt25.months.get(5).month == 1 && rt25.months.get(5).net == 0L
            && rt25.annualNet == 103200L && rt25.annualYear == 2027 && rt25.annualMonths == 1
            && RecentMonths.deltaCompact(rt25.months.get(3), rt25.months.get(4)).equals("0원") && rt25.months.get(0).shortLabel(2027).equals("26년 8월"));
    PayData fd = new PayData();
    fd.workplaces.add(baseWorkplace("fa", "A", 10320));
    fd.workplaces.add(baseWorkplace("fb", "B", 10700));
    fd.shifts.add(new Shift("f1", "fa", "2026-12-07", 9 * 60, 17 * 60, 0));
    fd.shifts.add(new Shift("f2", "fb", "2026-12-08", 9 * 60, 17 * 60, 0));
    RecentMonths.Trend fA = RecentMonths.of(fd.workplaces, fd.shifts, 1, "fa", 2026, 12, 6);
    RecentMonths.Trend fB = RecentMonths.of(fd.workplaces, fd.shifts, 1, "fb", 2026, 12, 6);
    RecentMonths.Trend fAll = RecentMonths.of(fd.workplaces, fd.shifts, 1, null, 2026, 12, 6);
    ok("최근 6개월: 근무지 필터별 합계(A 82,560 + B 85,600 = 전체 168,160원)", fA.months.get(5).net == 82560L && fB.months.get(5).net == 85600L
        && fAll.months.get(5).net == 168160L && fA.currentNet == 82560L && fA.annualNet == 82560L && fB.annualNet == 85600L);
    ok("최근 N개월 범위: 0/음수 → 6, 99 → 12, 1 → 1", RecentMonths.of(null, null, 1, null, 2026, 12, 0).months.size() == 6
        && RecentMonths.of(null, null, 1, null, 2026, 12, -3).months.size() == 6 && RecentMonths.of(null, null, 1, null, 2026, 12, 99).months.size() == 12
        && RecentMonths.of(null, null, 1, null, 2026, 12, 1).months.size() == 1);
    RecentMonths.Trend emptyRt = RecentMonths.of(list(baseWorkplace("w", "카페", 10320)), new ArrayList<Shift>(), 1, null, 2026, 12, 6);
    ok("최근 6개월: 기록 없음 → 안내 문구·연간 누적 없음·증감 —", !emptyRt.hasRecord() && emptyRt.annualLine().equals("2026년 누적 기록 없음")
        && emptyRt.averageLine().equals("최근 6개월 기록 없음") && emptyRt.currentDeltaCompact().equals("—") && emptyRt.currentDeltaLabel().equals("지난달 기록 없음")
        && emptyRt.bestMonth == null && emptyRt.months.get(5).compactLine().equals("기록 없음"));
    PayCalculator.Result rr = PayCalculator.calculate(rd.workplaces, rd.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    String text7 = PayStore.exportSummaryText(rd, rr, "2026년 12월 정산");
    ok("정산 텍스트: [최근 6개월 추이 · 2026년 7월~12월] 블록·연간 누적·달별 증감", text7.contains("[최근 6개월 추이 · 2026년 7월~12월]")
        && text7.contains("2026년 누적 실수령 454,080원 · 근무 40시간 · 기록 3개월")
        && text7.contains("- 2026년 8월: 20시간 · 실수령 247,680원 · 지난달 대비 +144,480원") && text7.contains("- 2026년 9월: 기록 없음"));
    String csv7 = PayStore.exportCsv(rd, rr, "2026년 12월 정산");
    ok("CSV: 최근 6개월 비교 표·연간 누적 행(수식 주입 방지 ' 접두 포함)", csv7.contains("최근 6개월 비교") && csv7.contains("정산 월,근무시간,근무일,세전(원),주휴수당(원),실수령(원),지난달 대비")
        && csv7.contains("2026년 8월,20시간,2,247680,41280,247680,\"'+144,480원\"") && csv7.contains("2026년 누적"));
    Workplace badgeW = new Workplace("b", "가게", 0, 10320);
    badgeW.taxMode = PayRules.TAX_FREELANCE; badgeW.fivePlus = true; badgeW.weeklyAllowance = true;
    Workplace badgeW2 = new Workplace("b2", "가게2", 0, 10320);
    badgeW2.taxMode = PayRules.TAX_INSURANCE; badgeW2.fivePlus = false; badgeW2.weeklyAllowance = false;
    ok("근무지 상태 배지 한 줄: 3.3% 공제 · 5인 이상 · 주휴 적용 / 4대보험 · 5인 미만 · 주휴 제외",
        badgeW.statusBadges().equals("3.3% 공제 · 5인 이상 · 주휴 적용") && badgeW2.statusBadges().equals("4대보험 · 5인 미만 · 주휴 제외")
            && baseWorkplace("b3", "가게3", 10320).statusBadges().equals("공제 없음 · 5인 미만 · 주휴 적용")
            && mainSrc.contains("bw.statusBadges()"));

    // ---- [6] MainActivity — 수명·다이얼로그·재생성 보존·새 카드 연결
    int odAt = mainSrc.indexOf("protected void onDestroy()");
    String onDestroySrc = odAt < 0 ? "" : mainSrc.substring(odAt, Math.min(mainSrc.length(), odAt + 1400));
    ok("MainActivity: onDestroy에서 모든 핸들러 콜백 제거·지연 업데이트·참조 정리", onDestroySrc.contains("main.removeCallbacksAndMessages(null);")
        && onDestroySrc.contains("deferredUpdateDialog = null;") && onDestroySrc.contains("main.removeCallbacks(timerTick);")
        && onDestroySrc.contains("activeDialog.setOnDismissListener(null);")
        && onDestroySrc.contains("if (activeDialog.isShowing()) activeDialog.dismiss();"));
    ok("MainActivity: 다이얼로그 하나만 유지·닫힘 콜백이 자기 다이얼로그일 때만 참조 해제",
        mainSrc.contains("if (activeDialog != null && activeDialog != dialog && activeDialog.isShowing())")
            && mainSrc.contains("if (activeDialog == dialog) activeDialog = null;")
            && mainSrc.contains("if (dialog == dayDialogRef) {") && mainSrc.contains("if (activeDialog != null && activeDialog.isShowing()) {\n      deferredUpdateDialog = release;"));
    ok("MainActivity: 재생성 보존 — 탭·달·정산 월·필터·선택 근무지·선택 날짜·편집 입력칸·스크롤",
        mainSrc.contains("out.putString(\"payFilter\", payFilter)") && mainSrc.contains("out.putString(\"activeWorkplaceId\", activeWorkplaceId)")
            && mainSrc.contains("out.putString(\"dayDialogDate\", openDayDialogDate)") && mainSrc.contains("out.putBundle(\"shiftEditorDraft\", shiftDraftCapture.capture())")
            && mainSrc.contains("pendingScrollY = state.getInt(\"scrollY\", 0)") && mainSrc.contains("payFilter = state.getString(\"payFilter\", \"\")")
            && mainSrc.contains("openDayDialogDate = state.getString(\"dayDialogDate\")") && mainSrc.contains("shiftEditorDraftToRestore = state.getBundle(\"shiftEditorDraft\")")
            && mainSrc.contains("activeWorkplaceId = state.getString(\"activeWorkplaceId\", \"\")"));
    ok("MainActivity: 최근 6개월 미니 카드를 SUMMARY 구역(정산 월·시작일·필터 그대로)에 연결",
        mainSrc.contains("addRecentMonthsCard(page, payYear, payMonth, startDay, payFilter)")
            && mainSrc.contains("RecentMonths.of(data.workplaces, data.shifts, startDay, filter,\n        anchorYear, anchorMonth, RecentMonths.DEFAULT_MONTHS)")
            && mainSrc.contains("Views.caption(card, \"정산 기간 기준 · 선택한 근무지 필터 적용. 증감은 직전 달과 비교한 실수령액 차이(+/-)입니다.\")")
            && recentSrc.contains("public static Trend of(List<Workplace> workplaces, List<Shift> shifts, int startDay"));

    // ---- [7] 360dp 좁은 화면·WCAG·6개 언어 README 구조
    int narrow7Bad = 0;
    String narrow7Why = "";
    for (int wd = 360; wd <= 599; wd++) {
      if (NarrowLayout.recentMonthLineWidthDp(wd) < 150f || NarrowLayout.recentMonthLineWidthDp(wd) > NarrowLayout.cardContentWidthDp(wd)) {
        narrow7Bad++;
        if (narrow7Why.isEmpty()) narrow7Why = wd + "dp " + NarrowLayout.recentMonthLineWidthDp(wd);
      }
    }
    ok("360~599dp: 최근 6개월 카드 가운데 글자 폭 ≥150dp·카드 내용 폭 이하(" + narrow7Why + ")",
        narrow7Bad == 0 && NarrowLayout.recentMonthLineWidthDp(360) == 154f);
    Map<String, Integer> lc7 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc7 = colorMap(read("res/values-night/colors.xml"));
    int bad7Tone = 0;
    for (String fg : new String[] {"op_success", "op_danger", "op_text_muted", "op_text_secondary", "op_text"}) {
      for (String bg : new String[] {"op_surface", "op_background"}) {
        if (Palette.contrastRatio(lc7.get(fg), lc7.get(bg)) < 4.5) bad7Tone++;
        if (Palette.contrastRatio(dc7.get(fg), dc7.get(bg)) < 4.5) bad7Tone++;
      }
    }
    ok("WCAG: 최근 6개월 카드 글자(증감 초록/빨강·보조·본문) 라이트·다크 ≥ 4.5", bad7Tone == 0);
    int recentAt = mainSrc.indexOf("private void addRecentMonthsCard");
    String recentCard = recentAt < 0 ? "" : mainSrc.substring(recentAt, Math.min(mainSrc.length(), mainSrc.indexOf("private LinearLayout detailRow")));
    ok("최근 6개월 카드: 팔레트 색 리소스만 사용(하드코딩 색·그라데이션 없음)·단색 배경 유지", !recentCard.isEmpty() && !recentCard.contains("#")
        && !recentCard.contains("Gradient") && recentCard.contains("R.color.op_success") && recentCard.contains("R.color.op_danger")
        && mainSrc.contains("frame.setBackgroundColor(ink(R.color.op_background));"));
    String[] readmes7 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all7 = true;
    boolean links7 = true;
    boolean sameShape = true;
    int headingCount0 = -1;
    for (int i = 0; i < readmes7.length; i++) {
      String body = read(readmes7[i]);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all7 = false;
      int hc = countOccurrences(body, "\n## ");
      if (headingCount0 < 0) headingCount0 = hc;
      else if (hc != headingCount0) sameShape = false;
      for (String other : readmes7) if (!readmes7[i].equals(other) && !body.contains("](" + other + ")")) links7 = false;
    }
    ok("6개 언어 README: v0.1.6·versionCode 32·APK·릴리스 노트·releases/latest 링크", all7);
    ok("6개 언어 README: 상호 전환 링크(각 5개 다른 언어)", links7);
    ok("6개 언어 README: 같은 수의 ## 절 구조(" + headingCount0 + "개)", sameShape && headingCount0 >= 14);
    ok("README.md: 제목 아래 6개 언어 전환 링크 줄", read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)"));
    ok("CHANGELOG v0.0.8·docs/releases/v0.0.8.md·run-tests.sh RecentMonths·USER_AGENT 0.2.6", read("CHANGELOG.md").contains("## v0.0.8")
        && read("docs/releases/v0.0.8.md").contains("versionCode 8") && read("tests/run-tests.sh").contains("RecentMonths.java")
        && AppUpdater.USER_AGENT.equals("PayCal/0.3.2") && validatorSrc.contains("class Result"));
    ok("manifest: versionCode 32 / versionName 0.3.2 / 권한 정확히 2개", read("AndroidManifest.xml").contains("android:versionCode=\"32\"")
        && read("AndroidManifest.xml").contains("android:versionName=\"0.3.2\"")
        && read("AndroidManifest.xml").contains("android.permission.INTERNET") && read("AndroidManifest.xml").contains("android.permission.REQUEST_INSTALL_PACKAGES")
        && countOccurrences(read("AndroidManifest.xml"), "<uses-permission ") == 2);
  }

  // ---------------------------------------------------------------- P. v0.0.8 features & audit

  private static void v008FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String centerSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String recentSrc = read("src/dev/warage/paycal/RecentMonths.java");
    String statsSrc = read("src/dev/warage/paycal/PayStats.java");
    String searchSrc = read("src/dev/warage/paycal/ShiftSearch.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");

    // ---- [1] 새 기능: 근무 기록 빠른 검색(ShiftSearch)
    PayData sd = new PayData();
    sd.workplaces.add(baseWorkplace("w1", "카페 알바", 10320));
    sd.workplaces.add(baseWorkplace("w2", "편의점", 10700));
    sd.workplaces.add(baseWorkplace("w3", "카페 본점", 10320));
    Shift q1 = new Shift("s1", "w1", "2026-12-07", 9 * 60, 15 * 60, 0);
    q1.memo = "대타 근무";
    Shift q2 = new Shift("s2", "w2", "2026-12-08", 22 * 60, 26 * 60, 0);
    q2.memo = "Open shift 재고";
    Shift q3 = new Shift("s3", "w1", "2026-12-10", 9 * 60, 13 * 60, 0);
    Shift q4 = new Shift("s4", "w2", "2026-12-10", 14 * 60, 18 * 60, 0);
    q4.absent = true;
    q4.memo = "병원";
    Shift q5 = new Shift("s5", "w3", "2026-11-30", 9 * 60, 15 * 60, 0);
    q5.memo = "대타";
    Shift q6 = new Shift("s6", "w9", "2026-12-12", 9 * 60, 12 * 60, 0);
    q6.memo = "장비 점검";
    Shift q7 = new Shift("s7", "w1", "2026-12-15", 9 * 60, 15 * 60, 0);
    q7.memo = "대타";
    sd.shifts.add(q1);
    sd.shifts.add(q2);
    sd.shifts.add(q3);
    sd.shifts.add(q4);
    sd.shifts.add(q5);
    sd.shifts.add(q6);
    sd.shifts.add(q7);
    LocalDate dFrom = LocalDate.of(2026, 12, 1);
    LocalDate dTo = LocalDate.of(2027, 1, 1);

    eq("검색어 정리: 앞뒤 공백·연속 공백·소문자", "cafe 대타", ShiftSearch.normalizeQuery("  CAFE   \t대타  "));
    eq("검색어 정리: 자모 풀어 쓴 한글(NFD)을 NFC로", "카페", ShiftSearch.normalizeQuery(java.text.Normalizer.normalize("카페", java.text.Normalizer.Form.NFD)));
    eq("검색어 정리: null/공백만 → 빈 문자열", "|", ShiftSearch.normalizeQuery(null) + "|" + ShiftSearch.normalizeQuery("   "));
    ok("검색어 정리: 80자 상한", ShiftSearch.normalizeQuery(repeat("a", 120)).length() == ShiftSearch.MAX_QUERY_CHARS
        && ShiftSearch.MAX_QUERY_CHARS == 80);

    ShiftSearch.Result rCafe = ShiftSearch.search(sd, dFrom, dTo, null, "카페");
    ok("검색 '카페': 이 정산 기간의 카페 근무 3건(기간 밖 11/30 제외)·날짜·시각 순", rCafe.hits.size() == 3
        && rCafe.hits.get(0).shift.id.equals("s1") && rCafe.hits.get(1).shift.id.equals("s3")
        && rCafe.hits.get(2).shift.id.equals("s7") && rCafe.periodShifts == 6 && rCafe.minutes == 960
        && rCafe.workedDays == 3 && rCafe.absentCount == 0);
    ShiftSearch.Result rAnd = ShiftSearch.search(sd, dFrom, dTo, null, "카페 대타");
    ok("검색 '카페 대타'(AND): 이름+메모 모두 맞는 2건(s1·s7) · 세전 추정 123,840원", rAnd.hits.size() == 2
        && rAnd.hits.get(0).shift.id.equals("s1") && rAnd.hits.get(1).shift.id.equals("s7")
        && rAnd.estimatedGross == 123840L && rAnd.summary().equals("검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일"));
    ShiftSearch.Result rOpen = ShiftSearch.search(sd, dFrom, dTo, null, "OPEN");
    ok("검색 'OPEN': 대소문자 무시(메모 'Open shift 재고')", rOpen.hits.size() == 1 && rOpen.hits.get(0).shift.id.equals("s2"));
    ShiftSearch.Result rDate = ShiftSearch.search(sd, dFrom, dTo, null, "12-10");
    ok("검색 '12-10'(날짜): 12/10 두 건 시각 순(s3 → s4)", rDate.hits.size() == 2
        && rDate.hits.get(0).shift.id.equals("s3") && rDate.hits.get(1).shift.id.equals("s4"));
    ShiftSearch.Result rAbsent = ShiftSearch.search(sd, dFrom, dTo, null, "결근");
    ok("검색 '결근': 결근 표시 1건·근무시간 0·세전 추정 0원·결근 1건 요약", rAbsent.hits.size() == 1 && rAbsent.hits.get(0).shift.id.equals("s4")
        && rAbsent.minutes == 0 && rAbsent.workedDays == 0 && rAbsent.absentCount == 1 && rAbsent.estimatedGross == 0L
        && rAbsent.summary().equals("검색 결과 1건 · 0분 · 세전 추정 0원 · 0일 · 결근 1건"));
    ShiftSearch.Result rGhost = ShiftSearch.search(sd, dFrom, dTo, null, "장비");
    ok("삭제된 근무지의 근무도 검색에 나오고 이름은 '알 수 없는 근무지'", rGhost.hits.size() == 1
        && rGhost.hits.get(0).workplaceName().equals("알 수 없는 근무지") && rGhost.hits.get(0).line().contains("장비 점검"));
    ShiftSearch.Result rFilter = ShiftSearch.search(sd, dFrom, dTo, "w2", "카페");
    ok("근무지 필터(w2) 적용: 카페 근무 없음·기간 근무 2건(s2·s4)", rFilter.hits.isEmpty() && rFilter.periodShifts == 2
        && rFilter.hasQuery() && !rFilter.hasHits() && rFilter.message().contains("일치하는 근무가 없습니다")
        && rFilter.message().contains("근무 2건"));
    ShiftSearch.Result rFilterHit = ShiftSearch.search(sd, dFrom, dTo, "w2", "편의점");
    ok("근무지 필터(w2) + '편의점': 2건(s2·s4)·결근 1건·근무 4시간 1일", rFilterHit.hits.size() == 2 && rFilterHit.minutes == 240
        && rFilterHit.workedDays == 1 && rFilterHit.absentCount == 1);
    ShiftSearch.Result rNov = ShiftSearch.search(sd, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), null, "대타");
    ok("정산 기간 밖(11월) '대타': 11/30 한 건만", rNov.hits.size() == 1 && rNov.hits.get(0).shift.id.equals("s5"));
    ShiftSearch.Result rEmpty = ShiftSearch.search(sd, dFrom, dTo, null, "   ");
    ok("빈 검색어: 결과 없음·안내 문구·기간 근무 수만 셈", !rEmpty.hasQuery() && rEmpty.hits.isEmpty() && rEmpty.periodShifts == 6
        && rEmpty.summary().equals("") && rEmpty.message().equals("근무지 이름·메모·날짜로 이 정산 기간의 근무를 찾습니다."));
    ShiftSearch.Result rNone = ShiftSearch.search(sd, dFrom, dTo, null, "없는말");
    ok("일치 없음: '없는말' 안내·hasQuery 참", !rNone.hasHits() && rNone.hasQuery() && rNone.message().contains("'없는말'와 일치하는 근무가 없습니다"));
    ok("Hit.line(): 12/7 (월) 09:00~15:00 · 6시간 · 대타 근무 / 자정 넘김 / 결근",
        rCafe.hits.get(0).line().equals("12/7 (월) 09:00~15:00 · 6시간 · 대타 근무")
            && rOpen.hits.get(0).line().equals("12/8 (화) 22:00~익일 02:00 · 4시간 · Open shift 재고")
            && rAbsent.hits.get(0).line().equals("12/10 (목) 14:00~18:00 · 결근 · 병원")
            && rCafe.hits.get(0).compactLine().equals("12/7 6h · 대타 근무")
            && rAbsent.hits.get(0).compactLine().equals("12/10 결근 · 병원")
            && rCafe.hits.get(0).accessibilityLabel().equals("카페 알바 12/7 (월) 09:00~15:00 · 6시간 · 대타 근무"));
    ok("검색: data null·기간 뒤집힘 → 빈 결과", ShiftSearch.search(null, dFrom, dTo, null, "카페").hits.isEmpty()
        && ShiftSearch.search(sd, dTo, dFrom, null, "카페").periodShifts == 0
        && ShiftSearch.countInPeriod(sd, dFrom, dTo, null) == 6 && ShiftSearch.countInPeriod(sd, dFrom, dTo, "w1") == 3);
    ok("검색: 기간 경계(12/1 시작 포함·1/1 미포함)", ShiftSearch.search(sd, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8), null, "대타").hits.size() == 1
        && ShiftSearch.search(sd, LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 10), null, "대타").hits.isEmpty());
    PayData bigSearch = new PayData();
    bigSearch.workplaces.add(baseWorkplace("w1", "카페", 10320));
    for (int i = 0; i < 5000; i++) {
      Shift bs = new Shift("s" + i, "w1", LocalDate.of(2026, 1, 1).plusDays(i % 330).toString(), 540, 900, 0);
      bs.memo = "점검 " + i;
      bigSearch.shifts.add(bs);
    }
    long bsT0 = System.nanoTime();
    ShiftSearch.Result bsRes = ShiftSearch.search(bigSearch, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), null, "점검 4999");
    long bsMs = (System.nanoTime() - bsT0) / 1000000L;
    ok("검색 5,000건 성능: '점검 4999' 1건·선형(≤2초, " + bsMs + "ms)", bsRes.hits.size() == 1 && bsRes.hits.get(0).shift.id.equals("s4999") && bsMs < 2000L);
    ok("검색 소스: NFC 정규화·AND 토큰·기간 경계·근무지 필터·정렬", searchSrc.contains("Normalizer.Form.NFC")
        && searchSrc.contains("hay.contains(token)") && searchSrc.contains("d.isBefore(from) || !d.isBefore(toExclusive)")
        && searchSrc.contains("filter.equals(s.workplaceId)") && searchSrc.contains("a.date.compareTo(b.date)"));

    // ---- [2] 새 기능: 백업·정산 파일 제안 이름에 날짜·시각
    eq("백업 파일 이름 PayCal-backup-YYYYMMDD-HHmm.json", "PayCal-backup-20261226-0705.json",
        PayStore.backupFileName(java.time.LocalDateTime.of(2026, 12, 26, 7, 5)));
    eq("백업 파일 이름 자리 채움", "PayCal-backup-20270102-0304.json",
        PayStore.backupFileName(java.time.LocalDateTime.of(2027, 1, 2, 3, 4)));
    ok("백업 파일 이름 null → 지금 시각", PayStore.backupFileName(null).matches("PayCal-backup-\\d{8}-\\d{4}\\.json"));
    eq("정산 CSV 이름 PayCal-summary-YYYY-MM.csv", "PayCal-summary-2026-12.csv|PayCal-summary-2027-01.csv",
        PayStore.summaryFileName(2026, 12) + "|" + PayStore.summaryFileName(2027, 1));
    ok("MainActivity: 새 파일 이름 사용(예전 날짜만 있는 이름 제거)", mainSrc.contains("PayStore.summaryFileName(payYear, payMonth)")
        && mainSrc.contains("PayStore.backupFileName(LocalDateTime.now())") && !mainSrc.contains("\"PayCal-backup-\" + LocalDate.now()")
        && !mainSrc.contains("\"PayCal-\" + payYear + \"-\"") && storeSrc.contains("BACKUP_FILE_PREFIX") && storeSrc.contains("SUMMARY_FILE_PREFIX"));

    // ---- [3] BackupValidator / PayStore — 최상위 멤버만 읽기·BOM·서로게이트·12,000건 왕복
    String nestedMeta = "{\"meta\":{\"app\":\"OtherApp\",\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900}]}}";
    BackupValidator.Result vNestedMeta = BackupValidator.validate(nestedMeta);
    ok("중첩 meta만 있는 다른 앱 JSON: schema 없음으로 거부(안쪽 app·shifts 오독 없음)", !vNestedMeta.ok
        && vNestedMeta.errorText().contains("schema") && vNestedMeta.shiftCount == 0 && vNestedMeta.warnings.isEmpty());
    String nestedMeta2 = "{\"schema\":\"paycal.v1\",\"meta\":{\"app\":\"OtherApp\",\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\"}]}}";
    BackupValidator.Result vNestedMeta2 = BackupValidator.validate(nestedMeta2);
    ok("최상위 schema만 있고 안쪽 meta.shifts: ok지만 근무 0건·기본값 추가 안내", vNestedMeta2.ok && vNestedMeta2.shiftCount == 0
        && vNestedMeta2.data.shifts.isEmpty() && vNestedMeta2.defaultsAdded && vNestedMeta2.unknownWorkplaceRefs == 0);
    String nestedWs = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"extra\":{\"shifts\":[{\"id\":\"x\",\"date\":\"2026-12-07\"}]}}]}";
    ok("근무지 객체 안의 중첩 shifts는 읽지 않는다", BackupValidator.validate(nestedWs).shiftCount == 0);
    String mixNested = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"meta\":{\"shifts\":[{\"id\":\"x\",\"date\":\"2026-12-01\"}]},\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\"}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\"}]}";
    BackupValidator.Result vMix = BackupValidator.validate(mixNested);
    ok("최상위 shifts만 읽는다(안쪽 meta.shifts의 x는 빠짐·decode도 s1 하나)", vMix.ok && vMix.shiftCount == 1
        && vMix.data.shifts.size() == 1 && vMix.data.shifts.get(0).id.equals("s1")
        && PayStore.decode(mixNested).shifts.size() == 1);
    ok("중첩된 schema·app은 인정하지 않는다", !BackupValidator.validate("{\"x\":{\"schema\":\"paycal.v1\"}}").ok
        && BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"OtherApp\",\"meta\":{\"app\":\"PayCal\"},\"workplaces\":[],\"shifts\":[],\"templates\":[]}")
            .errorText().contains("app: 'OtherApp'")
        && BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"meta\":{\"app\":\"OtherApp\"},\"workplaces\":[],\"shifts\":[],\"templates\":[]}").ok);
    String wsBom = " \uFEFF{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900}],\"templates\":[]}";
    BackupValidator.Result vWsb = BackupValidator.validate(wsBom);
    ok("앞쪽 공백 뒤 BOM(' \\uFEFF{...}') 백업: 검증 ok·bomRemoved·안내·decode와 같은 데이터", vWsb.ok && vWsb.bomRemoved
        && vWsb.warningText().contains("BOM") && !vWsb.text.contains("\uFEFF") && vWsb.shiftCount == 1
        && PayStore.decode(wsBom).shifts.size() == 1 && PayStore.decode(wsBom).workplaces.get(0).name.equals("가게"));
    ok("공백·BOM만 있는 입력은 거부 + BOM 안내", !BackupValidator.validate(" \uFEFF ").ok
        && BackupValidator.validate(" \uFEFF ").warningText().contains("BOM"));
    ok("Json.stripLeadingBom: 공백 사이 BOM 제거·BOM 없으면 그대로·null", Json.stripLeadingBom(" \uFEFF{").equals(" {")
        && Json.stripLeadingBom("\n\uFEFF\uFEFF x").equals("\n x") && Json.stripLeadingBom("  {").equals("  {")
        && Json.stripLeadingBom(null) == null && Json.stripLeadingBom("{").equals("{"));
    ok("Json.stripBom는 맨 앞 BOM만(기존 동작 유지)", Json.stripBom("\uFEFF{").equals("{") && Json.stripBom(" \uFEFF{").equals(" \uFEFF{"));
    String badChars = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가\\u0000게\\uD800\",\"hourlyWage\":10320,\"memo\":\"줄1\\n줄2\\t탭\\u0007\\u007F\\uDC00\"}],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result vBad = BackupValidator.validate(badChars);
    String cleanedName = vBad.ok ? vBad.data.workplaces.get(0).name : "";
    String cleanedMemo = vBad.ok ? vBad.data.workplaces.get(0).memo : "";
    ok("짝 없는 서로게이트·제어문자: 정리 4개(NUL·HIGH·BEL·DEL·LOW 중 실제 정리 수)·탭·줄바꿈 유지·U+FFFD 치환",
        vBad.ok && vBad.cleanedChars == 5 && cleanedName.equals("가게\uFFFD") && cleanedMemo.equals("줄1\n줄2\t탭\uFFFD")
            && PayStore.unsafeCharCount(cleanedName + cleanedMemo) == 0
            && cleanedMemo.indexOf('\u0007') < 0 && cleanedMemo.indexOf('\u007F') < 0);
    PayData surData = new PayData();
    Workplace surW = new Workplace("w1", "가\uD800게", 0, 10320);
    surW.memo = "x\uDC00y";
    surData.workplaces.add(surW);
    surData.templates.add(new ShiftTemplate("tpl1", "오픈", "w1", 540, 900, 0));
    String surJson = PayStore.encode(surData);
    String surAgain = PayStore.encode(PayStore.decode(surJson)).replaceAll("\"exportedAt\":\"[^\"]*\"", "");
    ok("반쪽 이모지는 encode에서 U+FFFD로 나가 왕복 뒤에도 같은 바이트(멱등)", !surJson.contains("가\uD800")
        && surJson.contains("가\uFFFD게") && surAgain.equals(surJson.replaceAll("\"exportedAt\":\"[^\"]*\"", ""))
        && BackupValidator.validate(surJson).ok && BackupValidator.validate(surJson).cleanedChars == 0);
    PayData bigRt = new PayData();
    Workplace bigW = new Workplace("w1", "카페 😀", 0, 10320);
    bigW.memo = "메모\n탭\t";
    bigRt.workplaces.add(bigW);
    bigRt.templates.add(new ShiftTemplate("tpl1", "마감", "w1", 1020, 1500, 30));
    for (int i = 0; i < 12000; i++) {
      Shift s = new Shift("s" + i, "w1", LocalDate.of(2026, 1, 1).plusDays(i % 365).toString(), 540 + (i % 60), 960 + (i % 300), 30);
      s.memo = i % 7 == 0 ? "대타 " + i : "";
      bigRt.shifts.add(s);
    }
    long rtT0 = System.nanoTime();
    String rtJson = PayStore.encode(bigRt);
    BackupValidator.Result rtVal = BackupValidator.validate(rtJson);
    PayData rtBack = PayStore.decode(rtJson);
    String rtAgain = PayStore.encode(rtBack).replaceAll("\"exportedAt\":\"[^\"]*\"", "");
    long rtMs = (System.nanoTime() - rtT0) / 1000000L;
    ok("12,000건 왕복: 검증 ok·경고 0·근무 12,000·왕복 바이트 동일·≤5초(" + rtMs + "ms, " + rtJson.length() + "자)",
        rtVal.ok && rtVal.warnings.isEmpty() && rtVal.shiftCount == 12000 && rtBack.shifts.size() == 12000
            && rtAgain.equals(rtJson.replaceAll("\"exportedAt\":\"[^\"]*\"", "")) && rtMs < 5000L
            && rtBack.shifts.get(11999).memo.equals("") && rtBack.shifts.get(7).memo.equals("대타 7")
            && jsonSrc.contains("stripLeadingBom") && validatorSrc.contains("Json.stripLeadingBom(raw)"));

    // ---- [4] AppUpdater — .sha256 앞쪽 BOM·canonical 대소문자/속성 경계·cleanupStaleApks
    String hex8 = sha256("paycal-0.0.8");
    ok("parseSha256Text: 개행 뒤 BOM·BOM+공백도 수용", hex8.equals(AppUpdater.parseSha256Text("\n\uFEFF" + hex8 + "  PayCal-0.0.8.apk"))
        && hex8.equals(AppUpdater.parseSha256Text("\uFEFF \n \uFEFF" + hex8 + " *PayCal-0.0.8.apk"))
        && AppUpdater.parseSha256Text(" \uFEFF \n") == null && updaterSrc.contains("Json.stripLeadingBom(text)"));
    eq("tagFromHtml: 대문자 REL=\"CANONICAL\" 인정", "v0.0.8",
        AppUpdater.tagFromHtml("<a href=\"/WaraGe/PayCal/releases/tag/v0.0.1\">old</a><link REL=\"CANONICAL\" HREF=\"/WaraGe/PayCal/releases/tag/v0.0.8\">"));
    eq("tagFromHtml: data-rel=\"canonical\" 같은 다른 속성은 canonical로 보지 않는다", "v0.0.1",
        AppUpdater.tagFromHtml("<a href=\"/WaraGe/PayCal/releases/tag/v0.0.1\">x</a><link data-rel=\"canonical\" href=\"/WaraGe/PayCal/releases/tag/v0.0.2\">"));
    eq("tagFromHtml: rel=\"canonicalize\"는 canonical 아님(첫 링크 유지)·따옴표 없는 canonical·= 주변 공백 인정", "v0.0.8|v0.0.9",
        AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.8\">a</a><link rel=\"canonicalize\" href=\"/x/releases/tag/v0.0.2\">")
            + "|" + AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.2\">x</a><link rel = CANONICAL href=/x/releases/tag/v0.0.9>"));
    String upperCanon = "<!doctype html><html><head><link REL=\"CANONICAL\" HREF=\"https://github.com/WaraGe/PayCal/releases/tag/v0.0.8\">"
        + "<title>한글 😀</title></head><body><a href=\"/WaraGe/PayCal/releases/tag/v0.0.7\">이전</a></body></html>";
    boolean upperChunksOk = true;
    for (int chunk = 1; chunk <= 24; chunk++) {
      if (!"v0.0.8".equals(readTagChunked(upperCanon, chunk, 8192))) upperChunksOk = false;
    }
    ok("readHtmlTag: 대문자 rel=canonical도 1~24바이트 청크 경계 모두에서 v0.0.8", upperChunksOk);
    String dataRelHtml = "<a href=\"/WaraGe/PayCal/releases/tag/v0.0.7\">x</a><link data-rel=\"canonical\" href=\"/WaraGe/PayCal/releases/tag/v0.0.9\">";
    ok("readHtmlTag: data-rel=\"canonical\"은 canonical로 오인하지 않아 첫 태그 유지",
        "v0.0.7".equals(readTagChunked(dataRelHtml, 7, 4096)) && "v0.0.7".equals(AppUpdater.tagFromHtml(dataRelHtml)));
    ok("pendingState 이중 검증: 끝 공백·소문자 접두 거부·정상 이름 USE",
        AppUpdater.pendingState("PayCal-0.0.8.apk", true, true, "0.0.7") == AppUpdater.PENDING_USE
            && AppUpdater.pendingState("PayCal-0.0.8.apk ", true, true, "0.0.7") == AppUpdater.PENDING_CLEAR
            && AppUpdater.pendingState("paycal-0.0.8.apk", true, true, "0.0.7") == AppUpdater.PENDING_CLEAR
            && AppUpdater.pendingState("PayCal-0.0.8.apk", false, true, "0.0.7") == AppUpdater.PENDING_CLEAR);
    try {
      java.nio.file.Path dirPath = java.nio.file.Files.createTempDirectory("paycal-cleanup");
      File dir = dirPath.toFile();
      File keepApk = new File(dir, "PayCal-0.0.7.apk");
      File oldApk = new File(dir, "PayCal-0.0.6.apk");
      File part = new File(dir, "PayCal-0.0.8.apk.part");
      File sha = new File(dir, "PayCal-0.0.7.apk.sha256");
      File other = new File(dir, "notes.txt");
      File sub = new File(dir, "PayCal-dir.apk");
      sub.mkdirs();
      Files.write(keepApk.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
      Files.write(oldApk.toPath(), "old".getBytes(StandardCharsets.UTF_8));
      Files.write(part.toPath(), "part".getBytes(StandardCharsets.UTF_8));
      Files.write(sha.toPath(), "sha".getBytes(StandardCharsets.UTF_8));
      Files.write(other.toPath(), "note".getBytes(StandardCharsets.UTF_8));
      // v0.1.6: 6시간을 넘긴 고아 .part만 정리한다 — 이 .part는 7시간 전으로 맞춘다.
      part.setLastModified(System.currentTimeMillis() - 7L * 60L * 60L * 1000L);
      int removed = AppUpdater.cleanupStaleApks(dir, "PayCal-0.0.7.apk");
      ok("cleanupStaleApks: 오래된 APK·.part·남은 .sha256 세 개 삭제·대기 APK·다른 파일·디렉터리 유지", removed == 3
          && keepApk.isFile() && !oldApk.exists() && !part.exists() && !sha.exists() && other.isFile() && sub.isDirectory());
      Files.write(part.toPath(), "part2".getBytes(StandardCharsets.UTF_8));
      part.setLastModified(System.currentTimeMillis() - 7L * 60L * 60L * 1000L);
      int removedUnsafe = AppUpdater.cleanupStaleApks(dir, "../evil.apk");
      ok("cleanupStaleApks: 안전하지 않은 keepName은 없는 것으로 보고 APK·.part 모두 정리(2개)", removedUnsafe == 2
          && !keepApk.exists() && !part.exists() && other.isFile() && sub.isDirectory());
      ok("cleanupStaleApks: 없는 폴더·null → 0, 일반 파일 인자가 폴더가 아님", AppUpdater.cleanupStaleApks(new File(dir, "없는폴더"), "PayCal-0.0.8.apk") == 0
          && AppUpdater.cleanupStaleApks(null, null) == 0 && AppUpdater.cleanupStaleApks(other, "PayCal-0.0.8.apk") == 0);
    } catch (IOException e) {
      ok("cleanupStaleApks 테스트 디렉터리 준비: " + e.getMessage(), false);
    }
    ok("UpdateCenter: 대기 APK 정리 — CLEAR/손상/SHA 없음이면 지우고 cleanupStaleApks·다운로드 중 보호",
        centerSrc.contains("static int cleanupStaleApks(Context c)") && centerSrc.contains("if (c == null || isDownloadInFlight()) return 0;")
            && centerSrc.contains("!AppUpdater.isSha256Hex(sha) || !AppUpdater.fileMatchesSha256(pending, sha)")
            && centerSrc.contains("cleanupStaleApks(c);") && updaterSrc.contains("public static int cleanupStaleApks(File dir, String keepName)")
            && updaterSrc.contains("cleanupStaleApks(dir, fileName);") && mainSrc.contains("UpdateCenter.cleanupStaleApks(this);"));

    // ---- [5] RecentMonths / PayStats / WeeklyAudit / PayCalculator / GoalProgress 경계
    List<Workplace> gw = new ArrayList<>();
    gw.add(baseWorkplace("w1", "카페", 10320));
    List<Shift> ghostYear = new ArrayList<>();
    ghostYear.add(new Shift("gh", "ghost", "2026-03-10", 540, 1020, 0));
    ghostYear.add(new Shift("ok", "w1", "2026-04-10", 540, 1020, 0));
    RecentMonths.Trend trGhost = RecentMonths.of(gw, ghostYear, 1, null, 2026, 12, 6);
    ok("RecentMonths: 등록되지 않은 근무지 근무는 연간 '기록 N개월'에 세지 않는다(1개월·82,560원)",
        trGhost.annualMonths == 1 && trGhost.annualNet == 82560L && trGhost.annualHasRecord()
            && trGhost.annualLine().equals("2026년 누적 실수령 82,560원 · 근무 8시간 · 기록 1개월"));

    List<Shift> yearEnd = new ArrayList<>();
    LocalDate dec28 = LocalDate.of(2026, 12, 28); // 월요일
    for (int i = 0; i < 4; i++) yearEnd.add(new Shift("y" + i, "w1", dec28.plusDays(i).toString(), 540, 1020, 0));
    RecentMonths.Trend tr2026 = RecentMonths.of(gw, yearEnd, 1, null, 2026, 12, 6);
    RecentMonths.Trend tr2027 = RecentMonths.of(gw, yearEnd, 1, null, 2027, 1, 6);
    ok("해 넘김 주(12/28~1/3) 주휴는 2027년 1월 정산·2027 연간에 붙고 2026 연간에는 기본급만(330,240)",
        tr2026.annualNet == 330240L && tr2026.annualMonths == 1 && tr2026.months.get(5).net == 330240L
            && tr2027.months.get(5).net == 66048L && tr2027.annualNet == 66048L && tr2027.annualShiftCount == 0);
    ok("해 넘김 연간: 2027년 날짜 근무가 0건이어도 주휴 금액이 있으면 '기록 없음'이 아니라 이유를 적는다",
        tr2027.annualMonths == 0 && tr2027.annualHasRecord()
            && tr2027.annualLine().equals("2027년 누적 실수령 66,048원 · 근무 0분 · 지난해 마지막 주 주휴 포함")
            && !tr2027.annualLine().contains("기록 없음"));
    RecentMonths.Trend trNoYears = RecentMonths.of(gw, new ArrayList<Shift>(), 1, null, 2026, 12, 6);
    ok("기록이 전혀 없는 해는 여전히 '누적 기록 없음'", !trNoYears.annualHasRecord()
        && trNoYears.annualLine().equals("2026년 누적 기록 없음"));

    List<Shift> absentOnly = new ArrayList<>();
    Shift absDec = new Shift("ab", "w1", "2026-12-10", 540, 1020, 0);
    absDec.absent = true;
    absentOnly.add(absDec);
    RecentMonths.Trend trAbs = RecentMonths.of(gw, absentOnly, 1, null, 2026, 12, 6);
    RecentMonths.Month absMonth = trAbs.months.get(5);
    ok("0원 달(결근만 있는 달): 기록 있는 달로 세되 실수령 0·'0분 · 실수령 0원'·연간 기록 1개월",
        absMonth.hasRecord() && absMonth.net == 0L && absMonth.line().equals("0분 · 실수령 0원")
            && trAbs.recordedMonths == 1 && trAbs.annualMonths == 1 && trAbs.annualNet == 0L && trAbs.annualHasRecord()
            && trAbs.averageLine().equals("최근 1개월 평균 실수령 0원 · 최고 12월 0원"));

    PayData avgData = new PayData();
    avgData.workplaces.add(baseWorkplace("w1", "카페", 10320));
    avgData.shifts.add(new Shift("p1", "w1", "2026-12-07", 540, 1020, 0));
    Shift p2 = new Shift("p2", "w1", "2026-11-09", 540, 1020, 0);
    p2.absent = true;
    avgData.shifts.add(p2);
    RecentMonths.Trend trAvg = RecentMonths.of(avgData.workplaces, avgData.shifts, 1, null, 2026, 12, 6);
    ok("0원 달 포함 평균: 기록 2개월(82,560 + 0) → 평균 41,280원·최고 12월",
        trAvg.recordedMonths == 2 && trAvg.periodNet == 82560L && trAvg.averageNet == 41280L
            && trAvg.bestMonth != null && trAvg.bestMonth.month == 12);
    RecentMonths.Trend tr12 = RecentMonths.of(gw, yearEnd, 25, null, 2027, 1, 12);
    ok("최근 12개월 창(정산 시작일 25·2027-01): 2026년 2월~2027년 1월·2월 정산 범위 2/25~3/25",
        tr12.months.size() == 12 && tr12.months.get(0).label().equals("2026년 2월")
            && tr12.months.get(0).from.equals(LocalDate.of(2026, 2, 25)) && tr12.months.get(0).toExclusive.equals(LocalDate.of(2026, 3, 25))
            && tr12.months.get(10).label().equals("2026년 12월") && tr12.months.get(10).net == 396288L
            && tr12.months.get(11).label().equals("2027년 1월") && tr12.months.get(11).net == 0L
            && tr12.months.get(11).from.equals(LocalDate.of(2027, 1, 25)));

    GoalProgress g0 = GoalProgress.of(0, 0);
    GoalProgress gNeg = GoalProgress.of(-100, 500);
    GoalProgress gZero = GoalProgress.of(1000, 0);
    ok("목표 0원: 목표 없음·문구 빈 문자열·0%·달성 아님·남은 금액 0", !g0.hasGoal() && !g0.reached()
        && g0.label().equals("") && g0.accessibilityLabel().equals("") && g0.percent() == 0 && g0.barPercent() == 0
        && g0.barFraction() == 0f && g0.remaining() == 0L && g0.exceeded() == 0L
        && !gNeg.hasGoal() && gNeg.label().equals("") && gNeg.goal == 0L);
    ok("목표 1,000원·실수령 0원: 0%·'목표 1,000원 중 0% · 1,000원 남음'", gZero.label().equals("목표 1,000원 중 0% · 1,000원 남음")
        && gZero.percent() == 0 && gZero.remaining() == 1000L && gZero.exceeded() == 0L);
    Workplace goalW1 = baseWorkplace("g1", "목표0", 10320);
    goalW1.monthlyGoal = 0;
    Workplace goalW2 = baseWorkplace("g2", "목표음수", 10320);
    goalW2.monthlyGoal = -500;
    Workplace goalW3 = baseWorkplace("g3", "목표있음", 10320);
    goalW3.monthlyGoal = 1500000;
    ok("totalGoal: 0·음수 목표는 빼고 합산·필터 적용·null 0",
        GoalProgress.totalGoal(list(goalW1, goalW2), null) == 0L
            && GoalProgress.totalGoal(list(goalW1, goalW2, goalW3), null) == 1500000L
            && GoalProgress.totalGoal(list(goalW1, goalW2, goalW3), "g1") == 0L
            && GoalProgress.totalGoal(list(goalW1, goalW2, goalW3), "g3") == 1500000L
            && GoalProgress.totalGoal(null, null) == 0L);

    List<Workplace> psWs = new ArrayList<>();
    psWs.add(baseWorkplace("w1", "카페", 10320));
    List<Shift> psMix = new ArrayList<>();
    psMix.add(new Shift("m1", "w1", "2026-12-28", 540, 1020, 0));
    psMix.add(new Shift("mGhost", "ghost", "2027-01-05", 540, 1020, 0));
    PayCalculator.Result rPsMix = PayCalculator.calculate(psWs, psMix, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25));
    PayStats sPsMix = PayStats.of(rPsMix, psMix, null);
    ok("PayStats: 삭제된 근무지의 다음 해 근무가 연도 가중을 흔들지 않는다(10,320원·100%·+0원)",
        rPsMix.minutes == 480 && sPsMix.minimumWage == 10320L && sPsMix.minWageRatioPercent == 100 && sPsMix.minWageGap == 0L
            && !sPsMix.crossYearWeighted && sPsMix.minimumWageBasis.equals("2026년 최저시급 10,320원"));
    Workplace psW2 = baseWorkplace("w1", "카페", 10400);
    List<Shift> psCross = new ArrayList<>();
    psCross.add(new Shift("c1", "w1", "2026-12-28", 540, 1020, 0));
    psCross.add(new Shift("c2", "w1", "2027-01-04", 540, 1020, 0));
    PayCalculator.Result rPsCross = PayCalculator.calculate(list(psW2), psCross, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25));
    PayStats sPsCross = PayStats.of(rPsCross, psCross, null);
    ok("PayStats 해 넘김 가중: 10,510원·98%·-110원·가중 문구", sPsCross.crossYearWeighted && sPsCross.minimumWage == 10510L
        && sPsCross.minWageRatioPercent == 99 && sPsCross.minWageGap == -110L
        && sPsCross.minimumWageBasis.contains("2026년 10,320원·2027년 10,700원 가중")
        && sPsCross.minWageSentence().contains("연도별 최저시급 가중값 10,510원"));
    PayStats sNull = PayStats.of(null, null, null);
    ok("PayStats: r null → 기록 없음 기본값", !sNull.hasRecord() && sNull.minWageRatioLabel().equals("—")
        && sNull.minWageSentence().equals("이 기간에는 근무 기록이 없습니다."));
    ok("PayStats 소스: 연도 가중에 r.workplaces 근무지만", statsSrc.contains("knownWorkplaces.contains(s.workplaceId)"));

    Workplace zw = baseWorkplace("z", "무시급", 0);
    List<Shift> zShifts = new ArrayList<>();
    zShifts.add(new Shift("z1", "z", "2026-12-07", 540, 1500, 0));
    zShifts.add(new Shift("z2", "z", "2026-12-08", 540, 1500, 0));
    zShifts.add(new Shift("z3", "z", "2026-12-09", 540, 1500, 0));
    PayCalculator.Result rZw = PayCalculator.calculate(list(zw), zShifts, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    WeeklyAudit.Summary aZw = WeeklyAudit.of(rZw, list(zw));
    ok("WeeklyAudit: 시급 0원 15시간 이상 → STATUS_NO_WAGE·'시급 미설정'·기회 주 아님", aZw.weeks.get(0).status == WeeklyAudit.STATUS_NO_WAGE
        && aZw.weeks.get(0).reason().equals("시급 미설정") && aZw.weeks.get(0).hint().contains("시급을 입력하면 주휴수당을 계산합니다")
        && aZw.opportunityWeeks == 0 && aZw.headline().equals("주휴 0원"));
    PayCalculator.Result rZs = PayCalculator.calculate(list(zw), one(new Shift("zs", "z", "2026-12-07", 540, 900, 0)), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    WeeklyAudit.Summary aZs = WeeklyAudit.of(rZs, list(zw));
    ok("WeeklyAudit: 시급 0원 15시간 미만 → STATUS_SHORT·9시간 부족·기회 0원·안내", aZs.weeks.get(0).status == WeeklyAudit.STATUS_SHORT
        && aZs.weeks.get(0).reason().equals("15시간까지 9시간 부족") && aZs.weeks.get(0).opportunity == 0L
        && aZs.weeks.get(0).hint().equals("시급을 입력하면 주휴수당을 계산할 수 있습니다") && aZs.opportunityWeeks == 0);
    Workplace offW = baseWorkplace("off", "주휴제외", 10320);
    offW.weeklyAllowance = false;
    List<Shift> offShifts = new ArrayList<>();
    for (int i = 0; i < 5; i++) offShifts.add(weekShift("of" + i, "off", LocalDate.of(2026, 12, 7), i, 4));
    PayCalculator.Result rOff = PayCalculator.calculate(list(offW), offShifts, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    WeeklyAudit.Summary aOff = WeeklyAudit.of(rOff, list(offW));
    ok("WeeklyAudit: 주휴 제외 설정 20시간 → STATUS_DISABLED·놓친 주휴 41,280원·안내", aOff.weeks.get(0).status == WeeklyAudit.STATUS_DISABLED
        && aOff.forfeited == 41280L && aOff.weeks.get(0).rows.get(0).hint.contains("꺼져 있어")
        && aOff.totalsLine().equals("받은 주휴 합계 0원 · 놓친 주휴 41,280원") && aOff.disabledWeeks == 1);
    WeeklyAudit.Summary aEmpty = WeeklyAudit.of(PayCalculator.calculate(list(zw), new ArrayList<Shift>(), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 10)), list(zw));
    ok("WeeklyAudit: 근무 없는 기간 → 판정 주 없음·totalsLine 빈 문자열", aEmpty.weeks.isEmpty()
        && aEmpty.headline().equals("주휴 판정 대상 주가 없습니다") && aEmpty.totalsLine().equals("") && !aEmpty.hasLeak());
    ok("MonthComparison: 직전 달 근무 없음·같음", MonthComparison.label(0, 0, 50000).equals("지난달 기록 없음")
        && MonthComparison.label(50000, 1, 50000).equals("지난달과 같음"));
    PayCalculator.Result rRev = PayCalculator.calculate(list(zw), zShifts, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1));
    PayCalculator.Result rNulls = PayCalculator.calculate(null, null, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("PayCalculator: 기간 뒤집힘·null 입력 → 예외 없이 빈 결과", rRev.minutes == 0 && rRev.weeks.isEmpty() && rRev.days.isEmpty()
        && rNulls.minutes == 0 && rNulls.workplaces.isEmpty() && rNulls.net == 0L);
    ok("PaydayCountdown: 31일 급여일 2월 말일 당김·0일 null·가장 가까운 지급일",
        PaydayCountdown.nextPayday(31, LocalDate.of(2026, 2, 27)).equals(LocalDate.of(2026, 2, 28))
            && PaydayCountdown.nextPayday(29, LocalDate.of(2028, 1, 31)).equals(LocalDate.of(2028, 2, 29))
            && PaydayCountdown.forPayDay("w", "가게", 0, LocalDate.of(2026, 12, 26)) == null
            && PaydayCountdown.nearest(list(goalW1, goalW3), LocalDate.of(2026, 12, 26)) == null);
    ok("RecentMonths 소스: 알려진 근무지만 연간 기록 달 집계·annualHasRecord", recentSrc.contains("known.contains(s.workplaceId)")
        && recentSrc.contains("public boolean annualHasRecord()") && recentSrc.contains("지난해 마지막 주 주휴 포함"));

    // ---- [6] MainActivity — 검색 유지·회전 보존·테마 전환 때 열린 다이얼로그 즉시 재적용
    ok("MainActivity: 검색 카드를 급여 탭 SUMMARY 뒤에 연결(정산 기간·필터 그대로)", mainSrc.contains("buildShiftSearchSection(page, range[0], range[1]);")
        && mainSrc.contains("ShiftSearch.search(data, from, toExclusive, payFilter, shiftSearchQuery)")
        && mainSrc.contains("refreshShiftSearchResults(from, toExclusive)") && mainSrc.contains("shiftSearchEdit.setText(\"\");")
        && mainSrc.contains("row.setOnClickListener(v -> showDayDialog(hit.date));"));
    ok("MainActivity: 검색어를 인스턴스 상태로 저장·복원(회전·재생성 보존, 2,000자 상한)", mainSrc.contains("out.putString(\"shiftQuery\",")
        && mainSrc.contains("shiftSearchQuery = state.getString(\"shiftQuery\", \"\")")
        && mainSrc.contains("shiftSearchQuery == null || shiftSearchQuery.length() > 2000 ? \"\" : shiftSearchQuery")
        && mainSrc.contains("field(\"근무지 이름·메모·날짜 (예: 카페, 대타, 12-10)\", shiftSearchQuery, InputType.TYPE_CLASS_TEXT)"));
    int searchAt = mainSrc.indexOf("private void buildShiftSearchSection");
    int searchEnd = mainSrc.indexOf("private LinearLayout detailRow");
    String searchUi = searchAt < 0 || searchEnd < 0 ? "" : mainSrc.substring(searchAt, searchEnd);
    ok("검색 카드: 팔레트 색 리소스만(하드코딩 색·그라데이션 없음)·입력할 때 카드 안만 다시 그림(render 재호출 없음)",
        !searchUi.isEmpty() && !searchUi.contains("#") && !searchUi.contains("Gradient") && !searchUi.contains("render()")
        && searchUi.contains("R.color.op_text_secondary") && searchUi.contains("R.color.op_surface_high")
        && searchUi.contains("R.color.op_danger"));
    int cfgAt = mainSrc.indexOf("public void onConfigurationChanged(Configuration newConfig)");
    String cfgSrc = cfgAt < 0 ? "" : mainSrc.substring(cfgAt, Math.min(mainSrc.length(), cfgAt + 1200));
    ok("야간/주간 전환: 닫기만 하지 않고 rethemeOpenDialog()로 새 팔레트 즉시 재적용",
        cfgSrc.contains("if (nightChanged) rethemeOpenDialog();") && !cfgSrc.contains("activeDialog.dismiss();")
        && mainSrc.contains("private void rethemeOpenDialog()") && mainSrc.contains("if (!alive() || activeDialog != null) return;")
        && mainSrc.contains("reopenEditorFromDraft(draft)") && mainSrc.contains("if (d != null) showDayDialog(d);"));
    ok("다이얼로그 재적용: 확인·안내 다이얼로그는 같은 문구·동작으로 다시 띄우고(rebuilder) 근무지·템플릿 편집도 다시 연다",
        mainSrc.contains("activateDialog(dialog, () -> showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn));")
            && mainSrc.contains("activeDialogRebuilder = () -> openWorkplaceEditor(isNew ? null : existing);")
            && mainSrc.contains("activeDialogRebuilder = this::openTemplateEditor;")
            && mainSrc.contains("private void activateDialog(final Dialog dialog, final Runnable rebuilder)")
            && mainSrc.contains("if (activeDialog == null) activeDialogRebuilder = null;"));
    ok("onDestroy: 다이얼로그·재그리기 참조·검색 뷰 참조 정리 후 핸들러 비움", mainSrc.contains("activeDialogRebuilder = null;")
        && mainSrc.contains("shiftSearchEdit = null;") && mainSrc.contains("shiftSearchResults = null;")
        && mainSrc.contains("main.removeCallbacksAndMessages(null);"));
    ok("재생성 보존: 검색어·필터·선택일·편집 입력칸이 함께 저장/복원", mainSrc.contains("out.putString(\"shiftQuery\",")
        && mainSrc.contains("out.putString(\"payFilter\", payFilter)") && mainSrc.contains("out.putString(\"dayDialogDate\", openDayDialogDate)")
        && mainSrc.contains("out.putBundle(\"shiftEditorDraft\", shiftDraftCapture.capture())")
        && mainSrc.contains("restoreOpenDialogs();") && mainSrc.contains("private void reopenEditorFromDraft(final Bundle draft)"));

    // ---- [7] 360dp·WCAG·6개 언어 README 구조
    boolean narrowOk = true;
    for (int wd = 360; wd <= 599; wd++) {
      if (NarrowLayout.cardContentWidthDp(wd) < 280f || NarrowLayout.pageSideDp(wd) != (wd >= 600 ? 28 : 16)) narrowOk = false;
    }
    ok("360~599dp: 페이지·카드 안쪽 폭(카드 내용 ≥280dp)·검색 결과 줄은 남은 폭 채움(0, -2, 1f)", narrowOk
        && NarrowLayout.cardContentWidthDp(360) == 288f && searchUi.contains("new LinearLayout.LayoutParams(0, -2, 1f)"));
    Map<String, Integer> lc8 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc8 = colorMap(read("res/values-night/colors.xml"));
    int bad8 = 0;
    for (String fg : new String[] {"op_text", "op_text_secondary", "op_danger", "op_success", "op_text_muted"}) {
      for (String bg : new String[] {"op_surface", "op_background", "op_surface_high"}) {
        if (Palette.contrastRatio(lc8.get(fg), lc8.get(bg)) < 4.5) bad8++;
        if (Palette.contrastRatio(dc8.get(fg), dc8.get(bg)) < 4.5) bad8++;
      }
    }
    ok("WCAG: 검색 카드 글자(본문·보조·결근 빨강·흥행) 라이트·다크 4.5:1 이상(새 색 없음)", bad8 == 0
        && lc8.keySet().equals(dc8.keySet()) && lc8.size() == dc8.size());
    String[] readmes8 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all8 = true, links8 = true, shape8 = true;
    int hc8 = -1;
    for (int i = 0; i < readmes8.length; i++) {
      String body = read(readmes8[i]);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all8 = false;
      int hc = countOccurrences(body, "\n## ");
      if (hc8 < 0) hc8 = hc;
      else if (hc != hc8) shape8 = false;
      for (String other : readmes8) if (!readmes8[i].equals(other) && !body.contains("](" + other + ")")) links8 = false;
    }
    ok("6개 언어 README: v0.1.6·versionCode 32·PayCal-0.1.6.apk·릴리스 노트·releases/latest", all8);
    ok("6개 언어 README: 상호 전환 링크(각 5개 다른 언어)", links8);
    ok("6개 언어 README: 같은 수의 ## 절 구조(" + hc8 + "개)", shape8 && hc8 >= 14);
    ok("README.md: 제목 아래 6개 언어 전환 링크 줄 유지", read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)"));
    ok("CHANGELOG v0.0.9·docs/releases/v0.0.9.md·run-tests.sh ShiftSearch·USER_AGENT 0.2.6", read("CHANGELOG.md").contains("## v0.0.9")
        && read("CHANGELOG.md").contains("## v0.0.8") && read("docs/releases/v0.0.9.md").contains("versionCode 9")
        && read("docs/releases/v0.0.8.md").contains("versionCode 8") && read("tests/run-tests.sh").contains("ShiftSearch.java")
        && AppUpdater.USER_AGENT.equals("PayCal/0.3.2"));
    ok("manifest: versionCode 32 / versionName 0.3.2 / 권한 정확히 2개", read("AndroidManifest.xml").contains("android:versionCode=\"32\"")
        && read("AndroidManifest.xml").contains("android:versionName=\"0.3.2\"")
        && read("AndroidManifest.xml").contains("android.permission.INTERNET") && read("AndroidManifest.xml").contains("android.permission.REQUEST_INSTALL_PACKAGES")
        && countOccurrences(read("AndroidManifest.xml"), "<uses-permission ") == 2);
  }

  // ---------------------------------------------------------------- Q. v0.0.9 features & final audit

  private static void v009FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String searchSrc = read("src/dev/warage/paycal/ShiftSearch.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String centerSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String singleSrc = read("src/dev/warage/paycal/SingleFlight.java");

    // ---- [1] 새 기능: 검색 결과 한 줄 배지(건수·시간·세전 추정액) + 2026/2027 최저임금 참고 캡션
    PayData sd = new PayData();
    sd.workplaces.add(baseWorkplace("w1", "카페 알바", 10320));
    Workplace fiveW = baseWorkplace("w2", "편의점", 10700);
    fiveW.fivePlus = true;
    sd.workplaces.add(fiveW);
    Shift a1 = new Shift("s1", "w1", "2026-12-07", 9 * 60, 15 * 60, 0);
    a1.memo = "대타 근무";
    Shift a2 = new Shift("s2", "w2", "2026-12-08", 22 * 60, 26 * 60, 0);
    a2.memo = "Open";
    Shift a3 = new Shift("s3", "w1", "2026-12-10", 9 * 60, 13 * 60, 0);
    Shift a4 = new Shift("s4", "w1", "2026-12-10", 14 * 60, 18 * 60, 0);
    a4.absent = true;
    a4.memo = "병원";
    Shift a5 = new Shift("s5", "w2", "2026-12-25", 9 * 60, 19 * 60, 0); // 성탄절 10h
    Shift a6 = new Shift("s6", "w2", "2026-12-09", 9 * 60, 19 * 60, 0); // 평일 10h
    Shift a7 = new Shift("s7", "ghost", "2026-12-12", 9 * 60, 15 * 60, 0);
    a7.memo = "장비 점검";
    sd.shifts.add(a1);
    sd.shifts.add(a2);
    sd.shifts.add(a3);
    sd.shifts.add(a4);
    sd.shifts.add(a5);
    sd.shifts.add(a6);
    sd.shifts.add(a7);
    LocalDate f0 = LocalDate.of(2026, 12, 1);
    LocalDate t0 = LocalDate.of(2027, 1, 1);

    ShiftSearch.Result sAnd9 = ShiftSearch.search(sd, f0, t0, null, "카페 대타");
    ok("검색 배지: '카페 대타' 1건·6시간·세전 추정 61,920원·1일", sAnd9.hits.size() == 1 && sAnd9.minutes == 360
        && sAnd9.estimatedGross == 61920L && sAnd9.summary().equals("검색 결과 1건 · 6시간 · 세전 추정 61,920원 · 1일"));
    ShiftSearch.Result sDate9 = ShiftSearch.search(sd, f0, t0, null, "12-10");
    ok("검색 배지: '12-10' 2건(4h 근무 + 결근)·세전 추정 41,280원·결근 1건", sDate9.hits.size() == 2 && sDate9.minutes == 240
        && sDate9.workedDays == 1 && sDate9.absentCount == 1 && sDate9.estimatedGross == 41280L
        && sDate9.summary().equals("검색 결과 2건 · 4시간 · 세전 추정 41,280원 · 1일 · 결근 1건"));
    ShiftSearch.Result sHol9 = ShiftSearch.search(sd, f0, t0, null, "12-25");
    ShiftSearch.Result sOt9 = ShiftSearch.search(sd, f0, t0, null, "12-09");
    ShiftSearch.Result sNight9 = ShiftSearch.search(sd, f0, t0, null, "12-08");
    PayCalculator.Result pr9 = PayCalculator.calculate(sd.workplaces, sd.shifts, f0, t0);
    ok("검색 세전 추정 = PayCalculator 날짜별 금액(5인 이상 휴일 171,200·연장 117,700·야간 64,200)",
        pr9.day(LocalDate.of(2026, 12, 25)).pay == 171200L && pr9.day(LocalDate.of(2026, 12, 9)).pay == 117700L
            && pr9.day(LocalDate.of(2026, 12, 8)).pay == 64200L && sHol9.estimatedGross == 171200L
            && sOt9.estimatedGross == 117700L && sNight9.estimatedGross == 64200L);
    ShiftSearch.Result sGhost9 = ShiftSearch.search(sd, f0, t0, null, "장비");
    ok("삭제된 근무지 일치분은 시급이 없어 세전 추정 0원", sGhost9.hits.size() == 1 && sGhost9.estimatedGross == 0L
        && sGhost9.summary().equals("검색 결과 1건 · 6시간 · 세전 추정 0원 · 1일"));
    ShiftSearch.Result sAbs9 = ShiftSearch.search(sd, f0, t0, null, "결근");
    ok("결근만 일치: 세전 추정 0원·결근 1건", sAbs9.estimatedGross == 0L && sAbs9.absentCount == 1
        && sAbs9.summary().equals("검색 결과 1건 · 0분 · 세전 추정 0원 · 0일 · 결근 1건"));
    ok("추정 캡션·최저임금 참고: 2026만이면 10,320원 한 줄", sHol9.estimateNote().contains("시급×근무시간")
        && sHol9.estimateNote().contains("주휴수당·식대·결근 차감 제외") && sHol9.minWageNote().equals("최저임금 2026년 10,320원")
        && ShiftSearch.search(sd, f0, t0, null, "없는말").minWageNote().isEmpty()
        && ShiftSearch.search(sd, f0, t0, null, "").minWageNote().isEmpty());
    PayData yd = new PayData();
    yd.workplaces.add(baseWorkplace("w1", "카페", 10320));
    Shift y1 = new Shift("y1", "w1", "2026-12-31", 9 * 60, 15 * 60, 0);
    y1.memo = "연말 정산";
    Shift y2 = new Shift("y2", "w1", "2027-01-02", 9 * 60, 15 * 60, 0);
    y2.memo = "연말 정산";
    yd.shifts.add(y1);
    yd.shifts.add(y2);
    ShiftSearch.Result sCross9 = ShiftSearch.search(yd, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25), null, "연말");
    ok("해 넘김 검색: 최저임금 2026년 10,320원 · 2027년 10,700원 함께 안내·세전 추정 123,840원",
        sCross9.hits.size() == 2 && sCross9.estimatedGross == 123840L
            && sCross9.minWageNote().equals("최저임금 2026년 10,320원 · 2027년 10,700원"));
    PayData hd = new PayData();
    Workplace hw = baseWorkplace("w1", "아주 긴 이름의 카페 본점 알바", 10320);
    hd.workplaces.add(hw);
    StringBuilder longMemo = new StringBuilder();
    for (int i = 0; i < 90; i++) longMemo.append('가');
    longMemo.append("숙박 야간");
    Shift hs = new Shift("hs", "w1", "2026-12-07", 9 * 60, 15 * 60, 0);
    hs.memo = longMemo.toString();
    hd.shifts.add(hs);
    ShiftSearch.Result hRes9 = ShiftSearch.search(hd, f0, t0, null, "숙박 야간");
    ok("검색 대상 글(haystack) 80자 상한 제거: 긴 이름+메모 80자 뒤 낱말도 찾음(" + ShiftSearch.haystack(hs, hw).length() + "자)",
        hRes9.hits.size() == 1 && ShiftSearch.haystack(hs, hw).length() > ShiftSearch.MAX_QUERY_CHARS
            && ShiftSearch.normalizeQuery(repeat("a", 120)).length() == ShiftSearch.MAX_QUERY_CHARS);
    ShiftSearch.Result nfd9 = ShiftSearch.search(hd, f0, t0, null,
        java.text.Normalizer.normalize("숙박", java.text.Normalizer.Form.NFD));
    ok("haystack 정규화 뒤에도 자모 분해(NFD) 검색 유지", nfd9.hits.size() == 1 && searchSrc.contains("normalizeText(sb.toString())"));
    ok("MainActivity 검색 카드: 결과 합계를 배지(tag)로·세전 추정·최저임금 참고 캡션",
        mainSrc.contains("tag(res.summary(), R.color.op_text, R.color.op_choice_fill)") && mainSrc.contains("badge.setSingleLine(false);")
            && mainSrc.contains("res.estimateNote() + \" · \" + res.minWageNote()") && mainSrc.contains("nlp.setMargins(0, dp(4), 0, dp(2));")
            && searchSrc.contains("public String estimateNote()") && searchSrc.contains("public String minWageNote()"));

    // ---- [2] 새 기능: 백업 JSON exportedAt 메타(ISO-8601 오프셋) — 기존 v1 백업 100% 호환
    PayData ed = new PayData();
    ed.workplaces.add(baseWorkplace("w1", "카페", 10320));
    ed.templates.add(new ShiftTemplate("t1", "오픈", "w1", 540, 900, 0));
    String encFixed = PayStore.encode(ed, "2026-12-26T07:45:12+09:00");
    String encNow = PayStore.encode(ed);
    String isoRe = "(?s).*\\\"exportedAt\\\":\\\"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(Z|[+-]\\d{2}:\\d{2})\\\".*";
    ok("encode: exportedAt ISO-8601(오프셋·초) 지정값·기본값·공백이면 지금 시각",
        encFixed.contains("\"exportedAt\":\"2026-12-26T07:45:12+09:00\"") && encNow.matches(isoRe) && PayStore.encode(ed, "   ").matches(isoRe)
            && PayStore.exportedAtNow().matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(Z|[+-]\\d{2}:\\d{2})"));
    BackupValidator.Result vEnc = BackupValidator.validate(encFixed);
    ok("새 exportedAt 검증 요약: '내보낸 시각: 2026-12-26 07:45'·경고 없음·최상위 값 보관", vEnc.ok && vEnc.warnings.isEmpty()
        && "2026-12-26T07:45:12+09:00".equals(vEnc.exportedAt) && vEnc.summaryText().contains("내보낸 시각: 2026-12-26 07:45"));
    ok("exportedAtLabel: 새 형식/오프셋 없음/예전 날짜만/잘못된 값·null",
        "2026-12-26 07:45".equals(PayStore.exportedAtLabel("2026-12-26T07:45:12+09:00"))
            && "2026-12-26 07:45".equals(PayStore.exportedAtLabel("2026-12-26T07:45:12"))
            && "2026-12-26".equals(PayStore.exportedAtLabel("2026-12-26"))
            && "".equals(PayStore.exportedAtLabel("어제")) && "".equals(PayStore.exportedAtLabel(null)));
    String oldV1 = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"exportedAt\":\"2026-12-26\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900,\"memo\":\"대타\"}],"
        + "\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\",\"workplaceId\":\"w1\",\"startMin\":540,\"endMin\":900}]}";
    BackupValidator.Result vOld = BackupValidator.validate(oldV1);
    ok("예전 v1 백업(날짜만 exportedAt): 검증 ok·경고 0·'내보낸 시각: 2026-12-26'·근무 1건", vOld.ok && vOld.warnings.isEmpty()
        && "2026-12-26".equals(vOld.exportedAt) && vOld.summaryText().contains("내보낸 시각: 2026-12-26") && vOld.shiftCount == 1);
    String noExp = oldV1.replace("\"exportedAt\":\"2026-12-26\",", "");
    BackupValidator.Result vNoExp = BackupValidator.validate(noExp);
    ok("exportedAt 없는 v1 백업도 ok·표시 없음", vNoExp.ok && vNoExp.exportedAt.isEmpty() && !vNoExp.summaryText().contains("내보낸 시각"));
    String numExp = oldV1.replace("\"exportedAt\":\"2026-12-26\"", "\"exportedAt\":12345");
    ok("숫자 exportedAt은 무시(경고 없음·표시 없음)", BackupValidator.validate(numExp).ok && BackupValidator.validate(numExp).warnings.isEmpty()
        && BackupValidator.validate(numExp).exportedAt.isEmpty());
    String nestedExp = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"meta\":{\"exportedAt\":\"2026-01-01T00:00:00+09:00\"},\"workplaces\":[],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result vNestedExp = BackupValidator.validate(nestedExp);
    ok("exportedAt은 최상위만 읽는다(중첩 meta.exportedAt 무시)", vNestedExp.ok && vNestedExp.exportedAt.isEmpty()
        && !vNestedExp.summaryText().contains("내보낸 시각"));
    PayData oldBack = PayStore.decode(oldV1);
    String reEnc = PayStore.encode(oldBack, "2026-12-26T07:45:12+09:00");
    PayData reBack = PayStore.decode(reEnc);
    ok("예전 v1 백업 100% 호환: decode→새 exportedAt으로 재인코딩→decode 내용 동일", oldBack.shifts.size() == 1
        && oldBack.shifts.get(0).memo.equals("대타") && reBack.shifts.size() == 1 && reBack.shifts.get(0).memo.equals("대타")
        && reEnc.contains("\"exportedAt\":\"2026-12-26T07:45:12+09:00\""));
    ok("PayStore/BackupValidator 소스: exportedAtNow·exportedAtLabel·최상위 exportedAt 읽기", storeSrc.contains("public static String exportedAtNow()")
        && storeSrc.contains("public static String exportedAtLabel(String raw)")
        && read("src/dev/warage/paycal/BackupValidator.java").contains("Object exportedObj = root.get(\"exportedAt\")"));

    // ---- [3] AppUpdater 최종 감사 — canonical 요소 경계·.sha256 엄격 형식·중첩 64·심볼릭 링크·prerelease/draft·SingleFlight 보호
    String canonAfterHref = "<a href=\"/x/releases/tag/v0.0.1\">old</a><link href=\"/x/releases/tag/v0.0.9\" rel=\"canonical\">";
    eq("tagFromHtml: href 뒤 rel=canonical — 앞의 옛 앵커(v0.0.1)가 아니라 canonical 요소의 v0.0.9", "v0.0.9", AppUpdater.tagFromHtml(canonAfterHref));
    ok("readHtmlTag도 같은 결과(href 뒤 rel canonical, 앞 옛 앵커 무시)", "v0.0.9".equals(readTagChunked(canonAfterHref, 3, 4096))
        && "v0.0.9".equals(readTagChunked(canonAfterHref, 7, 4096)));
    String unclosedCanon = "<link rel=\"canonical\" " + repeat("data-x=\"y\" ", 60) + "><a href=\"/x/releases/tag/v0.0.7\">later</a>";
    eq("tagFromHtml: 400자를 넘게 열린 canonical 요소가 뒤의 링크를 끌어오지 않는다(첫 태그 유지)", "v0.0.7",
        AppUpdater.tagFromHtml(unclosedCanon));
    String hA = sha256("paycal-a"), hB = sha256("paycal-b");
    ok("parseSha256Text: 65자 hex 줄 + 유효 줄 → null(깨진 줄을 조용히 건너뛰지 않음)",
        AppUpdater.parseSha256Text(hA + "c  PayCal-0.0.9.apk\n" + hB + "  PayCal-0.0.9.apk") == null);
    ok("parseSha256Text: 0x 접두·hex:파일 형태 + 유효 줄 → null", AppUpdater.parseSha256Text("0x" + hA + "  f\n" + hB) == null
        && AppUpdater.parseSha256Text(hA + ":file\n" + hB) == null && AppUpdater.parseSha256Text(hA + "  PayCal-" + hB + ".apk") == null);
    ok("parseSha256Text: 정상 형식(파일 이름 없음·대문자·탭·*·CRLF·같은 해시 두 줄) 수용",
        hA.equals(AppUpdater.parseSha256Text(hA)) && hA.equals(AppUpdater.parseSha256Text(hA.toUpperCase(java.util.Locale.ROOT) + "  PayCal-0.0.9.apk"))
            && hA.equals(AppUpdater.parseSha256Text(hA + "\tPayCal-0.0.9.apk")) && hA.equals(AppUpdater.parseSha256Text(hA + " *PayCal-0.0.9.apk"))
            && hA.equals(AppUpdater.parseSha256Text(hA + "  a.apk\r\n" + hA + "  b.apk")) && AppUpdater.parseSha256Text("# comment\n") == null
            && AppUpdater.parseSha256Text("# " + hA + "\n" + hB) == null && AppUpdater.parseSha256Text(hA + "  a.apk\n" + hB + "  b.apk") == null);
    String relBase = "{\"tag_name\":\"v0.0.9\",\"name\":\"PayCal v0.0.9\",\"body\":\"\",\"html_url\":\"\",\"prerelease\":false,\"draft\":false,\"assets\":[],\"x\":";
    AppUpdater.ReleaseInfo depth64 = AppUpdater.parseReleaseJson(relBase + repeat("[", 63) + "1" + repeat("]", 63) + "}");
    ok("parseReleaseJson: 중첩 64단계(루트 포함)는 허용", depth64 != null && "0.0.9".equals(depth64.version));
    ok("parseReleaseJson: 중첩 65단계·20,000단계는 StackOverflow 없이 null",
        AppUpdater.parseReleaseJson(relBase + repeat("[", 64) + "1" + repeat("]", 64) + "}") == null
            && AppUpdater.parseReleaseJson(relBase + repeat("[", 20000) + repeat("]", 20000) + "}") == null);
    AppUpdater.ReleaseInfo preRel9 = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.10-rc.1\",\"name\":\"rc\",\"body\":\"\",\"html_url\":\"\",\"prerelease\":true,\"draft\":false,\"assets\":[]}");
    AppUpdater.ReleaseInfo draftRel9 = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.10\",\"name\":\"d\",\"body\":\"\",\"html_url\":\"\",\"prerelease\":false,\"draft\":true,\"assets\":[]}");
    ok("prerelease·draft는 isStable false·fallbackRelease 프리릴리스 태그 거부·같은 버전 프리릴리스는 업데이트 아님",
        preRel9 != null && !preRel9.isStable() && draftRel9 != null && !draftRel9.isStable()
            && AppUpdater.fallbackRelease("v0.0.10-rc.1") == null && AppUpdater.fallbackRelease("v0.0.10") != null
            && AppUpdater.fallbackRelease("v0.0.10").isStable() && !AppUpdater.isNewer("0.0.10", "0.0.10-rc.1"));
    try {
      java.nio.file.Path d1 = java.nio.file.Files.createTempDirectory("paycal-symlink-dir");
      java.nio.file.Path outside = java.nio.file.Files.createTempFile("paycal-outside", ".apk");
      Files.write(outside, "outside".getBytes(StandardCharsets.UTF_8));
      File sdir = d1.toFile();
      File keep9 = new File(sdir, "PayCal-0.0.9.apk");
      File stale9 = new File(sdir, "PayCal-0.0.5.apk");
      File part9 = new File(sdir, "PayCal-0.0.9.apk.part");
      File link9 = new File(sdir, "PayCal-0.0.6.apk");
      Files.write(keep9.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
      Files.write(stale9.toPath(), "old".getBytes(StandardCharsets.UTF_8));
      Files.write(part9.toPath(), "part".getBytes(StandardCharsets.UTF_8));
      part9.setLastModified(System.currentTimeMillis() - 7L * 60L * 60L * 1000L); // v0.1.6: 6시간 넘은 고아 .part
      boolean linked = true;
      try {
        java.nio.file.Files.createSymbolicLink(link9.toPath(), outside);
      } catch (UnsupportedOperationException | IOException | SecurityException e) {
        linked = false;
      }
      int removed9 = AppUpdater.cleanupStaleApks(sdir, "PayCal-0.0.9.apk");
      // v0.1.5: 우리 이름(PayCal-)의 심볼릭 링크는 링크 자체만 지우고(대상 파일은 유지) 일반 옛 APK·.part도 삭제.
      boolean linkGone = !linked || (!java.nio.file.Files.exists(link9.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
          && Files.exists(outside));
      ok("cleanupStaleApks: 심볼릭 링크는 링크 자체만 삭제(대상 보존)·일반 옛 APK·.part 삭제(" + (linked ? "링크 삭제" : "심볼릭 링크 미지원") + ")",
          removed9 == (linked ? 3 : 2) && linkGone && keep9.isFile() && !stale9.exists() && !part9.exists()
              && updaterSrc.contains("java.nio.file.Files.isSymbolicLink(f.toPath())"));
    } catch (IOException e) {
      ok("cleanupStaleApks symlink 테스트 준비: " + e.getMessage(), false);
    }
    SingleFlight<String> sf = new SingleFlight<>();
    boolean sfBegin1 = sf.begin("cb1");
    boolean sfBegin2 = sf.begin("cb2");
    boolean sfAdopt = sf.adopt("cb2");
    boolean sfBusy = sf.isBusy();
    String sfTaken = sf.take();
    boolean sfIdle = !sf.isBusy() && sf.peek() == null && sf.take() == null;
    boolean sfDeliver = sf.begin("cb3") && sf.complete() && sf.isBusy() && sf.isDelivering() && sf.adopt("cb4")
        && "cb4".equals(sf.take()) && !sf.isBusy() && !sf.complete();
    ok("SingleFlight: 한 번에 하나(두 번째 begin false)·adopt 교체·DELIVERING 중에도 adopt·take로 종료",
        sfBegin1 && !sfBegin2 && sfAdopt && sfBusy && "cb2".equals(sfTaken) && sfIdle && sfDeliver);
    ok("isDownloadInFlight 보호: 다운로드 중 stale APK 정리 건너뜀(UpdateCenter 시작 가드·SingleFlight.isBusy)",
        centerSrc.contains("if (c == null || isDownloadInFlight()) return 0;") && centerSrc.contains("return DOWNLOAD.isBusy();")
            && singleSrc.contains("public synchronized boolean isBusy()"));

    // ---- [4] BackupValidator / PayStore 최종 감사 — 중첩 64 경계·U+FFFE/U+FFFF·BOM·12,000 왕복 멱등
    String deepBase = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\"}],\"shifts\":[],\"templates\":[],\"x\":";
    BackupValidator.Result vDk = BackupValidator.validate(deepBase + repeat("[", 63) + "1" + repeat("]", 63) + "}");
    BackupValidator.Result vDbad = BackupValidator.validate(deepBase + repeat("[", 64) + "1" + repeat("]", 64) + "}");
    ok("백업 중첩 64단계(루트 포함) 허용·65단계 이상 거부(중첩 안내)", vDk.ok && !vDbad.ok && vDbad.errorText().contains("중첩")
        && BackupValidator.validate(deepBase + repeat("[", 5000) + repeat("]", 5000) + "}").errorText().contains("중첩"));
    String weird9 = "가" + (char) 0xFFFE + "나" + (char) 0xFFFF + "다" + (char) 0x7F;
    eq("cleanText: U+FFFE·U+FFFF·DEL 제거(XML 1.0 안전)", "가나다", PayStore.cleanText(weird9));
    eq("unsafeCharCount: U+FFFE·U+FFFF·DEL 3", 3, PayStore.unsafeCharCount(weird9));
    String quoted9 = Json.quote(weird9);
    ok("Json.quote: U+FFFE·U+FFFF·DEL은 이스케이프(원문 없음)", quoted9.contains("\\ufffe") && quoted9.contains("\\uffff")
        && quoted9.contains("\\u007f") && quoted9.indexOf((char) 0xFFFE) < 0 && quoted9.indexOf((char) 0xFFFF) < 0
        && quoted9.indexOf((char) 0x7F) < 0 && jsonSrc.contains("c == 0xFFFE"));
    PayData ud = new PayData();
    Workplace uw = new Workplace("w1", "가" + (char) 0xFFFE + "게", 0, 10320);
    uw.memo = "메" + (char) 0xFFFF + "모" + (char) 0x7F;
    ud.workplaces.add(uw);
    ud.templates.add(new ShiftTemplate("t1", "오" + (char) 0xFFFE + "픈", "w1", 540, 900, 0));
    String uJson = PayStore.encode(ud, "2026-12-26T07:45:12+09:00");
    String uAgain = PayStore.encode(PayStore.decode(uJson), "2026-12-26T07:45:12+09:00");
    BackupValidator.Result vU = BackupValidator.validate(uJson);
    ok("U+FFFE·U+FFFF·DEL 데이터 encode가 정리(원문 없음)·검증 ok·경고 0·재인코딩 멱등",
        uJson.indexOf((char) 0xFFFE) < 0 && uJson.indexOf((char) 0xFFFF) < 0 && uJson.indexOf((char) 0x7F) < 0
            && uJson.contains("가게") && uJson.contains("메모") && uJson.contains("오픈") && vU.ok && vU.warnings.isEmpty()
            && uAgain.equals(uJson) && PayStore.decode(uJson).workplaces.get(0).name.equals("가게"));
    String rawW = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가\\ufffe게\",\"hourlyWage\":10320}],"
        + "\"shifts\":[],\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\",\"workplaceId\":\"w1\"}]}";
    BackupValidator.Result vRaw = BackupValidator.validate(rawW);
    ok("원문 \\ufffe 이름: 경고로 알리고 정리하며 decode도 제거", vRaw.ok && vRaw.cleanedChars == 1
        && vRaw.warningText().contains("제어문자") && vRaw.data.workplaces.get(0).name.equals("가게"));
    PayData bomRt = new PayData();
    bomRt.workplaces.add(new Workplace("w1", "\uFEFF카페", 0, 10320));
    bomRt.templates.add(new ShiftTemplate("t1", "오픈", "w1", 540, 900, 0));
    String bomJson = PayStore.encode(bomRt, "2026-12-26T07:45:12+09:00");
    ok("본문 안 U+FEFF(BOM)는 유지되고 재인코딩 멱등(앞쪽 BOM과 구분)", bomJson.contains("\uFEFF카페")
        && PayStore.encode(PayStore.decode(bomJson), "2026-12-26T07:45:12+09:00").equals(bomJson)
        && BackupValidator.validate(" \uFEFF" + bomJson).ok);

    // ---- [5] 계산 감사 — 삭제 근무지·월 경계 온전한 주·해 넘김 주휴·0원 달·목표 0원/포화·5인 이상 중복 가산·윤년
    List<Workplace> dw9 = list(baseWorkplace("w1", "카페", 10320));
    List<Shift> dsh9 = new ArrayList<>();
    dsh9.add(new Shift("d1", "w1", "2026-12-07", 540, 900, 0));
    dsh9.add(new Shift("d2", "ghost", "2026-12-08", 540, 900, 0));
    PayCalculator.Result rDel9 = PayCalculator.calculate(dw9, dsh9, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.Result rDelF9 = PayCalculator.calculate(dw9, dsh9, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), "ghost");
    ok("삭제된 근무지: 정산 계산 제외(1건·6시간) · 삭제 근무지 필터 0건·0원", rDel9.shiftCount == 1 && rDel9.minutes == 360
        && rDel9.workplaces.size() == 1 && rDelF9.shiftCount == 0 && rDelF9.minutes == 0 && rDelF9.gross == 0L && rDelF9.workplaces.isEmpty());
    LocalDate[] cy9 = PayCycle.rangeFor(2026, 12, 25);
    List<PayCycle.Week> cyWeeks9 = PayCycle.allowanceWeeksIn(cy9[0], cy9[1]);
    ok("정산 2026-12-25~2027-01-24: 온전한 주 5개(12/21~12/27 … 1/18~1/24)", cyWeeks9.size() == 5
        && cyWeeks9.get(0).start.equals(LocalDate.of(2026, 12, 21)) && cyWeeks9.get(0).end.equals(LocalDate.of(2026, 12, 27))
        && cyWeeks9.get(4).start.equals(LocalDate.of(2027, 1, 18)) && cyWeeks9.get(4).end.equals(LocalDate.of(2027, 1, 24)));
    Workplace cyw9 = baseWorkplace("w1", "카페", 10320);
    List<Shift> cyShifts9 = new ArrayList<>();
    for (int i = 0; i < 4; i++) cyShifts9.add(new Shift("cy" + i, "w1", LocalDate.of(2026, 12, 28).plusDays(i).toString(), 540, 1020, 0));
    PayCalculator.Result rCY9 = PayCalculator.calculate(list(cyw9), cyShifts9, cy9[0], cy9[1]);
    ok("해 넘김 주(12/28~1/3) 32h 주휴 66,048원이 12월 25일 정산에 붙고 기본급 330,240원", rCY9.minutes == 1920
        && rCY9.weeklyAllowance == 66048L && rCY9.basePay == 330240L && rCY9.weeks.size() == 5 && rCY9.weeks.get(1).allowance == 66048L);
    Workplace tw9 = baseWorkplace("w1", "카페", 10320);
    List<Shift> tShifts9 = new ArrayList<>();
    tShifts9.add(new Shift("t0", "w1", "2026-11-30", 540, 1020, 0));
    for (int i = 1; i <= 4; i++) tShifts9.add(new Shift("t" + i, "w1", LocalDate.of(2026, 12, 1).plusDays(i - 1).toString(), 540, 720, 0));
    PayCalculator.Result rTue9 = PayCalculator.calculate(list(tw9), tShifts9, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("월 경계 주(11/30 월~12/6 일): 기간 밖 11/30 8h는 15시간·주휴 판정에만(20h→41,280원)·기본급은 12h 123,840원",
        rTue9.minutes == 720 && rTue9.basePay == 123840L && rTue9.weeklyAllowance == 41280L && rTue9.gross == 165120L
            && rTue9.weeks.get(0).minutes == 1200);
    LocalDate[] leapFeb9 = PayCycle.rangeFor(2028, 2, 1);
    Workplace lw9 = baseWorkplace("w1", "카페", 10700);
    PayCalculator.Result rLeap9 = PayCalculator.calculate(list(lw9), oneShift("w1", "2028-02-29", 540, 1020), leapFeb9[0], leapFeb9[1]);
    ok("윤년 2028-02-29 근무: 2월 정산(2/1~2/29) 480분·기본급 85,600원·주휴 없음", leapFeb9[1].equals(LocalDate.of(2028, 3, 1))
        && rLeap9.minutes == 480 && rLeap9.basePay == 85600L && rLeap9.weeklyAllowance == 0L && rLeap9.shiftCount == 1);
    ok("윤년 급여일: 2028-01-31 기준 지급일 30 → 2/29, 2/1 기준 31 → 2/29, 2/29 당일은 '지급일!'",
        PaydayCountdown.nextPayday(30, LocalDate.of(2028, 1, 31)).equals(LocalDate.of(2028, 2, 29))
            && PaydayCountdown.nextPayday(31, LocalDate.of(2028, 2, 1)).equals(LocalDate.of(2028, 2, 29))
            && PaydayCountdown.nextPayday(31, LocalDate.of(2028, 1, 31)).equals(LocalDate.of(2028, 1, 31))
            && PaydayCountdown.forPayDay("w", "가게", 31, LocalDate.of(2028, 2, 29)).caption().contains("지급일입니다"));
    PayData zd9 = new PayData();
    zd9.workplaces.add(baseWorkplace("w1", "카페", 10320));
    zd9.shifts.add(new Shift("z1", "w1", "2026-12-05", 540, 540, 0)); // 시작=종료 0분 근무
    RecentMonths.Trend ztr9 = RecentMonths.of(zd9.workplaces, zd9.shifts, 1, null, 2026, 12, 6);
    RecentMonths.Month zm9 = ztr9.months.get(5);
    ok("0분 근무만 있는 달: 기록 있음·0분·0원·'0분 · 실수령 0원'·평균 0원·연간 1개월", zm9.hasRecord() && zm9.minutes == 0 && zm9.net == 0L
        && zm9.line().equals("0분 · 실수령 0원") && ztr9.recordedMonths == 1 && ztr9.annualMonths == 1 && ztr9.averageNet == 0L);
    GoalProgress gHugeGap = GoalProgress.of(Long.MAX_VALUE, 10L);
    GoalProgress gHugeDone = GoalProgress.of(Long.MAX_VALUE, Long.MAX_VALUE);
    GoalProgress gClamp = GoalProgress.of(1L, Long.MAX_VALUE);
    ok("목표 Long.MAX_VALUE: 0%·남은 금액 안전 / 달성 100% / 초과 퍼센트 int 포화", gHugeGap.percent() == 0
        && gHugeGap.remaining() == Long.MAX_VALUE - 10L && !gHugeGap.reached() && gHugeDone.reached() && gHugeDone.percent() == 100
        && gHugeDone.exceeded() == 0L && gClamp.percent() == Integer.MAX_VALUE && gClamp.barPercent() == 100 && gClamp.reached());
    Workplace gMax1 = baseWorkplace("g1", "가게1", 10320);
    gMax1.monthlyGoal = Long.MAX_VALUE;
    Workplace gMax2 = baseWorkplace("g2", "가게2", 10320);
    gMax2.monthlyGoal = 5;
    ok("totalGoal: 합이 long을 넘으면 Long.MAX_VALUE로 포화(음수 없음)", GoalProgress.totalGoal(list(gMax1, gMax2), null) == Long.MAX_VALUE
        && GoalProgress.totalGoal(list(gMax1), null) == Long.MAX_VALUE);

    Workplace fw9 = baseWorkplace("fw", "5인가게", 10700);
    fw9.fivePlus = true;
    LocalDate wkMon9 = LocalDate.of(2026, 12, 7);
    List<Shift> w45 = new ArrayList<>();
    for (int i = 0; i < 5; i++) w45.add(weekShift("o" + i, "fw", wkMon9, i, 9));
    PayCalculator.Result r45p9 = PayCalculator.calculate(list(fw9), w45, wkMon9, wkMon9.plusDays(7));
    ok("5인 이상 45h(9h×5): 일 8h 초과 5h만 가산(주 40h 초과 이중 가산 없음)·26,750원·주휴 85,600원", r45p9.overtimeMinutes == 300
        && r45p9.overtimeExtra == 26750L && r45p9.minutes == 2700 && r45p9.weeklyAllowance == 85600L);
    List<Shift> w40 = new ArrayList<>();
    for (int i = 0; i < 5; i++) w40.add(weekShift("q" + i, "fw", wkMon9, i, 8));
    PayCalculator.Result r40p9 = PayCalculator.calculate(list(fw9), w40, wkMon9, wkMon9.plusDays(7));
    List<Shift> w40m = new ArrayList<>(w40);
    w40m.add(new Shift("q5", "fw", wkMon9.plusDays(5).toString(), 9 * 60, 9 * 60 + 1, 0));
    PayCalculator.Result r40m9 = PayCalculator.calculate(list(fw9), w40m, wkMon9, wkMon9.plusDays(7));
    ok("5인 이상 주 40h 경계: 정확히 40h 연장 0 / 40h 1분 → 연장 1분·89원(한 번만)", r40p9.overtimeMinutes == 0 && r40p9.overtimeExtra == 0L
        && r40m9.overtimeMinutes == 1 && r40m9.overtimeExtra == 89L);
    LocalDate hMon9 = LocalDate.of(2026, 12, 21);
    List<Shift> wHol9 = new ArrayList<>();
    for (int i = 0; i < 4; i++) wHol9.add(weekShift("h" + i, "fw", hMon9, i, 8));
    wHol9.add(new Shift("h5", "fw", "2026-12-25", 14 * 60, 24 * 60, 0));
    PayCalculator.Result rHolP9 = PayCalculator.calculate(list(fw9), wHol9, hMon9, hMon9.plusDays(7));
    ok("5인 이상 휴일 10h(야간 2h)+평일 32h: 휴일 480×0.5+120×1.0=64,200·야간 120×0.5=10,700·주 40h 연장 0",
        rHolP9.overtimeMinutes == 0 && rHolP9.overtimeExtra == 0L && rHolP9.holidayMinutes == 480 && rHolP9.holidayOverMinutes == 120
            && rHolP9.nightMinutes == 120 && rHolP9.holidayExtra == 64200L && rHolP9.nightExtra == 10700L && rHolP9.minutes == 2520);
    Workplace nm9 = baseWorkplace("nm", "5인미만", 10700);
    PayCalculator.Result rHolNm9 = PayCalculator.calculate(list(nm9), one(new Shift("x", "nm", "2026-12-25", 14 * 60, 24 * 60, 0)),
        LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 28));
    ok("5인 미만은 같은 휴일 야간도 가산 0(기본급만 107,000원)", rHolNm9.holidayExtra == 0L && rHolNm9.nightExtra == 0L
        && rHolNm9.overtimeMinutes == 0 && rHolNm9.gross == 107000L);
    List<Shift> split9 = new ArrayList<>();
    split9.add(new Shift("p1", "fw", "2026-12-07", 9 * 60, 13 * 60, 0));
    split9.add(new Shift("p2", "fw", "2026-12-07", 21 * 60, 27 * 60, 0));
    PayCalculator.Result rSplit9 = PayCalculator.calculate(list(fw9), split9, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    ok("같은 날 스플릿(4h+6h): 1일 8h 초과 2h 연장 한 번(10,700원)·야간 5h(26,750원)·세전 144,450원", rSplit9.overtimeMinutes == 120
        && rSplit9.nightMinutes == 300 && rSplit9.overtimeExtra == 10700L && rSplit9.nightExtra == 26750L && rSplit9.gross == 144450L);
    Workplace aw9 = baseWorkplace("aw", "가게", 10320);
    aw9.weeklyAllowance = false;
    List<Shift> awSh9 = new ArrayList<>();
    for (int i = 0; i < 5; i++) awSh9.add(weekShift("aw" + i, "aw", wkMon9, i, 4));
    Shift abs9 = new Shift("ab", "aw", wkMon9.plusDays(5).toString(), 540, 900, 0);
    abs9.absent = true;
    awSh9.add(abs9);
    PayCalculator.Result rAw9 = PayCalculator.calculate(list(aw9), awSh9, wkMon9, wkMon9.plusDays(7));
    WeeklyAudit.Summary aAw9 = WeeklyAudit.of(rAw9, list(aw9));
    ok("주휴 제외+결근: ABSENT·'결근 1일 · 주휴 제외 설정'·놓친 주휴 0·결근 주 1", aAw9.weeks.get(0).status == WeeklyAudit.STATUS_ABSENT
        && aAw9.weeks.get(0).reason().contains("결근 1일 · 주휴 제외 설정") && aAw9.weeks.get(0).forfeited == 0L
        && aAw9.forfeited == 0L && aAw9.absentWeeks == 1);
    WeeklyAudit.Summary aNullW9 = WeeklyAudit.of(rAw9, null);
    ok("WeeklyAudit: 근무지 목록 null이어도 예외 없이 판정", aNullW9.weeks.size() == 1 && aNullW9.weeks.get(0).rows.size() == 1);
    Workplace pw9 = baseWorkplace("w1", "카페", 10320);
    List<Shift> pc9 = one(new Shift("c1", "w1", "2026-12-28", 540, 1020, 0));
    PayCalculator.Result rPc9 = PayCalculator.calculate(list(pw9), pc9, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25));
    PayStats sPc9 = PayStats.of(rPc9, pc9, null);
    ok("PayStats: 해 넘김 기간이어도 2027년 근무가 없으면 2026 최저시급 10,320원(가중 아님)", !sPc9.crossYearWeighted
        && sPc9.minimumWage == 10320L && sPc9.minWageGap == 0L && sPc9.minWageRatioPercent == 100);

    // ---- [6] MainActivity — SAF 잔류 파일·테마 전환 재그리기·onDestroy·회전 보존
    int searchAt9 = mainSrc.indexOf("private void buildShiftSearchSection");
    int searchEnd9 = mainSrc.indexOf("private LinearLayout detailRow");
    String searchUi9 = searchAt9 < 0 || searchEnd9 < 0 ? "" : mainSrc.substring(searchAt9, searchEnd9);
    ok("검색 카드 UI: 팔레트 색 리소스만(하드코딩 색·그라데이션 없음)·입력할 때 카드 안만 다시 그림", !searchUi9.isEmpty()
        && !searchUi9.contains("#") && !searchUi9.contains("Gradient") && !searchUi9.contains("render()")
        && searchUi9.contains("R.color.op_choice_fill") && searchUi9.contains("R.color.op_text_secondary"));
    ok("SAF 잔류 파일 정리: 대기 종류 없으면 onCreate·onResume에서 삭제, 결과 없이 돌아오면 clear, 종료 시도 clear",
        mainSrc.contains("private void cleanupStalePendingExport()")
            && mainSrc.contains("boolean pendingText = \"csv\".equals(pendingExportKind) || \"json\".equals(pendingExportKind);")
            && mainSrc.contains("boolean pendingPng = \"png\".equals(pendingExportKind);")
            && countOccurrences(mainSrc, "cleanupStalePendingExport();") >= 2
            && mainSrc.contains("if (pendingExportKind != null) {\n      clearPendingExport();\n    } else {\n      cleanupStalePendingExport();\n    }")
            && mainSrc.contains("if (isFinishing()) clearPendingExport();"));
    ok("테마 전환 재그리기: 붙여넣기(JSON·문서) 입력칸 글자·빠른 복사 날짜를 그대로 다시 띄운다",
        mainSrc.contains("activeDialogRebuilder = () -> openPasteRestoreDialog(edit.getText().toString());")
            && mainSrc.contains("activeDialogRebuilder = () -> openPasteScanDialog(edit.getText().toString(), false);")
            && mainSrc.contains("activeDialogRebuilder = () -> openQuickCopyDialog(source, dateEdit.getText().toString());")
            && mainSrc.contains("private void openPasteRestoreDialog(String prefill)")
            && mainSrc.contains("private void openPasteScanDialog(String prefill, boolean allowClipboard)")
            && mainSrc.contains("private void openQuickCopyDialog(final LocalDate source, final String initialDate)")
            && mainSrc.contains("if (prefill != null) {\n      edit.setText(prefill);"));
    ok("재생성 입력 초안: 메모 64KB 상한(거대 붙여넣기로 Bundle 초과 방지)", mainSrc.contains("MAX_DRAFT_CHARS = 64 * 1024")
        && mainSrc.contains("b.putString(\"memo\", capDraft(memoEdit.getText().toString()));")
        && mainSrc.contains("private static String capDraft(String s)") && mainSrc.contains("s.length() > MAX_DRAFT_CHARS ? s.substring(0, MAX_DRAFT_CHARS) : s"));
    ok("onDestroy: 닫힘 리스너 먼저 떼고·대기 공유 글자 정리·모든 main 콜백 제거", mainSrc.contains("activeDialog.setOnDismissListener(null);")
        && mainSrc.contains("pendingSharedText = null;") && mainSrc.contains("main.removeCallbacksAndMessages(null);"));
    ok("회전 보존 키 유지: 검색어·필터·선택일·편집 입력칸·스크롤·정산 월", mainSrc.contains("out.putString(\"shiftQuery\",")
        && mainSrc.contains("out.putString(\"payFilter\", payFilter)") && mainSrc.contains("out.putString(\"dayDialogDate\", openDayDialogDate)")
        && mainSrc.contains("out.putBundle(\"shiftEditorDraft\", shiftDraftCapture.capture())")
        && mainSrc.contains("pendingScrollY = state.getInt(\"scrollY\", 0)") && mainSrc.contains("out.putInt(\"payYear\", payYear)"));

    // ---- [7] 360dp 좁은 화면·WCAG 대비·6개 언어 README
    boolean narrow9 = true;
    for (int wd = 360; wd <= 599; wd++) if (NarrowLayout.cardContentWidthDp(wd) < 280f) narrow9 = false;
    ok("360~599dp: 카드 내용 폭 ≥280dp 유지(360=288dp)·검색 배지 줄바꿈 허용", narrow9 && NarrowLayout.cardContentWidthDp(360) == 288f
        && mainSrc.contains("badge.setSingleLine(false);"));
    Map<String, Integer> lc9 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc9 = colorMap(read("res/values-night/colors.xml"));
    String[][] textPairs9 = {
        {"op_text", "op_surface"}, {"op_text", "op_background"}, {"op_text", "op_surface_high"}, {"op_text", "op_choice_fill"},
        {"op_text_secondary", "op_surface"}, {"op_text_secondary", "op_surface_high"}, {"op_text_secondary", "op_choice_fill"},
        {"op_text_muted", "op_surface"}, {"op_text_muted", "op_surface_high"}, {"op_text_muted", "op_choice_fill"},
        {"op_danger", "op_surface"}, {"op_danger", "op_surface_high"}, {"op_success", "op_surface"}, {"op_success", "op_surface_high"},
        {"op_primary", "op_surface"}, {"op_primary", "op_surface_high"}, {"op_on_primary", "op_primary"},
        {"op_on_primary_container", "op_primary_container"}, {"op_primary", "op_primary_container"},
        {"op_success", "op_success_container"}, {"op_warning", "op_warning_container"}, {"op_danger", "op_danger_container"},
        {"op_text", "op_primary_container"}, {"op_text", "op_success_container"}, {"op_text", "op_warning_container"},
        {"op_text", "op_danger_container"}, {"cal_today_text", "cal_today_bg"}, {"cal_sunday", "op_surface"},
        {"cal_sunday", "op_surface_high"}, {"cal_saturday", "op_surface_high"}
    };
    int badText9 = 0;
    for (String[] p : textPairs9) {
      if (Palette.contrastRatio(lc9.get(p[0]), lc9.get(p[1])) < 4.5) badText9++;
      if (Palette.contrastRatio(dc9.get(p[0]), dc9.get(p[1])) < 4.5) badText9++;
    }
    ok("WCAG 텍스트 4.5:1: 본문·보조·흔적·칩·톤 컨테이너·버튼·오늘·공휴일 30쌍 라이트·다크 전부", badText9 == 0
        && lc9.keySet().equals(dc9.keySet()) && lc9.size() == dc9.size());
    String[][] nonTextPairs9 = {
        {"op_choice_stroke", "op_choice_fill"}, {"op_choice_stroke", "op_surface"}, {"op_choice_stroke", "op_background"},
        {"op_slider_track", "op_surface"}, {"op_slider_track", "op_choice_fill"}, {"op_primary", "op_surface"}, {"cal_today_bg", "op_surface"}
    };
    int badNonText9 = 0;
    for (String[] p : nonTextPairs9) {
      if (Palette.contrastRatio(lc9.get(p[0]), lc9.get(p[1])) < 3.0) badNonText9++;
      if (Palette.contrastRatio(dc9.get(p[0]), dc9.get(p[1])) < 3.0) badNonText9++;
    }
    ok("WCAG 비텍스트 3:1: 칩 테두리·슬라이더 트랙·오늘 원·기본색", badNonText9 == 0);
    String[] readmes9 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all9 = true, links9 = true, shape9 = true;
    int hc9 = -1;
    for (int i = 0; i < readmes9.length; i++) {
      String body = read(readmes9[i]);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !Pattern.compile("(?m)^## .*v0\\.1\\.3").matcher(body).find()) all9 = false;
      int hc = countOccurrences(body, "\n## ");
      if (hc9 < 0) hc9 = hc;
      else if (hc != hc9) shape9 = false;
      for (String other : readmes9) if (!readmes9[i].equals(other) && !body.contains("](" + other + ")")) links9 = false;
    }
    ok("6개 언어 README: v0.1.6 절·versionCode 32·PayCal-0.1.6.apk·릴리스 노트·releases/latest", all9);
    ok("6개 언어 README: 상호 전환 링크(각 5개)·같은 ## 절 구조(" + hc9 + "개)", links9 && shape9 && hc9 >= 15);
    ok("README.md: 6개 언어 전환 링크 줄·검색 결과 합계·exportedAt·앱 정보 유지", read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)")
        && read("README.md").contains("검색 결과 합계") && read("README.md").contains("exportedAt") && read("README.md").contains("앱 정보"));
    ok("CHANGELOG·docs/releases/v0.0.9.md·run-tests.sh SingleFlight·USER_AGENT 0.2.6", read("CHANGELOG.md").contains("## v0.0.9")
        && read("docs/releases/v0.0.9.md").contains("versionCode 9") && read("tests/run-tests.sh").contains("SingleFlight.java")
        && AppUpdater.USER_AGENT.equals("PayCal/0.3.2") && read("docs/releases/v0.0.9.md").contains("PayCal-0.0.9.apk"));
  }

  // ---------------------------------------------------------------- R. v0.1.0 features & final audit

  private static void v010FeaturesAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] 새 기능: 앱 정보 카드(AppFacts)·SAF 내보내기 성공 안내 카드
    ok("AppFacts.versionLabel: 0.1.0·v 접두·공백·빈 값·null",
        AppFacts.versionLabel("0.1.0").equals("v0.1.0") && AppFacts.versionLabel("v0.1.0").equals("v0.1.0")
            && AppFacts.versionLabel(" V0.1.0 ").equals("v0.1.0") && AppFacts.versionLabel("").equals("버전 정보 없음")
            && AppFacts.versionLabel(null).equals("버전 정보 없음") && AppFacts.versionLabel("v").equals("버전 정보 없음"));
    int permFirst = manifest.indexOf("<uses-permission android:name=\"" + AppFacts.PERMISSIONS[0] + "\"/>");
    int permSecond = manifest.indexOf("<uses-permission android:name=\"" + AppFacts.PERMISSIONS[1] + "\"/>");
    ok("AppFacts.PERMISSIONS: 매니페스트 선언 권한과 순서까지 일치(정확히 2개)",
        AppFacts.permissionCount() == 2 && countOccurrences(manifest, "<uses-permission ") == 2
            && permFirst > 0 && permSecond > permFirst && AppFacts.PERMISSION_USES.length == 2);
    ok("AppFacts 권한 줄: '권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES'·용도 설명",
        AppFacts.permissionsLine().equals("권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES")
            && AppFacts.shortPermission("android.permission.INTERNET").equals("INTERNET")
            && AppFacts.shortPermission("INTERNET").equals("INTERNET") && AppFacts.shortPermission(null).equals("")
            && AppFacts.permissionsDetail().contains("INTERNET(GitHub 최신 버전 확인 · 선택형 Gemini API OCR)")
            && AppFacts.permissionsDetail().contains("REQUEST_INSTALL_PACKAGES(업데이트 설치 화면 열기)"));
    ok("AppFacts.dataLine·summaryBadge: 음수는 0·한 줄 배지 문구",
        AppFacts.dataLine(2, 30, 3).equals("근무지 2개 · 근무 30건 · 템플릿 3개")
            && AppFacts.dataLine(-1, -5, 0).equals("근무지 0개 · 근무 0건 · 템플릿 0개")
            && AppFacts.summaryBadge("0.1.0", 2, 30, 3).equals("v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 3개"));
    int infoAt = mainSrc.indexOf("private void buildAppInfoCard(LinearLayout page)");
    int infoEnd = infoAt < 0 ? -1 : mainSrc.indexOf("\n  }", infoAt);
    String infoSrc = infoAt < 0 || infoEnd < 0 ? "" : mainSrc.substring(infoAt, infoEnd);
    ok("MainActivity: 설정 탭 맨 아래 ABOUT(PayCal 정보) 카드 — 버전·권한 2개·저장 기록 수 배지",
        mainSrc.contains("section(page, \"ABOUT\", \"앱 정보\"") && mainSrc.contains("buildAppInfoCard(page);")
            && infoSrc.contains("AppFacts.summaryBadge(ver, data.workplaces.size(), data.shifts.size(), data.templates.size())")
            && infoSrc.contains("UpdateCenter.currentVersion(this)") && infoSrc.contains("badge.setSingleLine(false);")
            && infoSrc.contains("AppFacts.permissionsLine()") && infoSrc.contains("AppFacts.permissionsDetail()")
            && infoSrc.contains("AppFacts.dataLine(") && !infoSrc.contains("#") && !infoSrc.contains("Gradient"));
    ok("MainActivity: SAF 저장 성공 안내(내보낸 근무지·근무 건수)를 EXPORT 카드에 남기고 회전에도 유지·복원 시 지움",
        mainSrc.contains("exportNotice = summary;")
            && mainSrc.contains("Views.callout(ex, Views.Tone.SUCCESS, \"파일로 저장했습니다\", exportNotice);")
            && mainSrc.contains("out.putString(\"exportNotice\", exportNotice == null || exportNotice.length() > 300 ? null : exportNotice);")
            && mainSrc.contains("exportNotice = state.getString(\"exportNotice\");")
            && mainSrc.contains("exportNotice = null;\n    saveData();")
            && mainSrc.contains("if (exportNotice != null && alive()) render();"));
    ok("exportSavedSummary: JSON은 바이트·근무지·근무·템플릿 수, CSV는 바이트·근무 건수",
        mainSrc.contains("바이트 · 근무지 \" + data.workplaces.size()")
            && mainSrc.contains("개 · 근무 \" + data.shifts.size() + \"건 · 템플릿 \" + data.templates.size() + \"개\"")
            && mainSrc.contains("바이트 · 근무 \" + data.shifts.size() + \"건 기준\""));

    // ---- [2] AppUpdater v0.1.0 감사 — 주석·선언·PI·인용 '>'·선형 시간·예산 조각·역슬래시 u 4자리 hex·cleanup 접두
    String commentOnly = "<!-- <link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"> --><a href=\"/x/releases/tag/v0.0.1\">old</a>";
    String commentCanon = "<!-- <link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"> --><link rel=\"canonical\" href=\"/x/releases/tag/v0.1.0\">";
    String doctypeOnly = "<!DOCTYPE link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"><a href=\"/x/releases/tag/v0.0.1\">x</a>";
    String piOnly = "<?xml link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"?><a href=\"/x/releases/tag/v0.0.1\">x</a>";
    String quoteBefore = "<a href=\"/x/releases/tag/v0.0.1\">old</a><link rel=\"canonical\" title=\"a>b\" href=\"/x/releases/tag/v0.1.0\">";
    String quoteAfter = "<a href=\"/x/releases/tag/v0.0.1\">old</a><link href=\"/x/releases/tag/v0.1.0\" title=\"a>b\" rel=\"canonical\">";
    String quoteSingle = "<a href=\"/x/releases/tag/v0.0.1\">old</a><link href='/x/releases/tag/v0.1.0' title='a>b' rel='canonical'>";
    String quoteOldThenCanon = "<a href=\"/x/releases/tag/v0.0.1\" title=\"a>b\">old</a><link rel=\"canonical\" href=\"/x/releases/tag/v0.1.0\">";
    eq("tagFromHtml: 주석 안 canonical 무시 → 본문 첫 링크 v0.0.1", "v0.0.1", AppUpdater.tagFromHtml(commentOnly));
    eq("tagFromHtml: 주석 안 canonical보다 진짜 canonical v0.1.0", "v0.1.0", AppUpdater.tagFromHtml(commentCanon));
    eq("tagFromHtml: DOCTYPE 안 링크는 요소가 아니다 → v0.0.1", "v0.0.1", AppUpdater.tagFromHtml(doctypeOnly));
    eq("tagFromHtml: 처리 명령어(<?…?>) 안 링크 무시 → v0.0.1", "v0.0.1", AppUpdater.tagFromHtml(piOnly));
    eq("tagFromHtml: 닫히지 않은 주석은 문서 끝까지 주석(링크 없음)", null,
        AppUpdater.tagFromHtml("<!-- <a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: 인용 속성 안 '>'는 요소 끝이 아니다(title=\"a>b\" — href 앞)", "v0.1.0", AppUpdater.tagFromHtml(quoteBefore));
    eq("tagFromHtml: 인용 속성 안 '>' — rel이 뒤", "v0.1.0", AppUpdater.tagFromHtml(quoteAfter));
    eq("tagFromHtml: 작은따옴표 속성 안 '>' — rel이 뒤", "v0.1.0", AppUpdater.tagFromHtml(quoteSingle));
    eq("tagFromHtml: 인용 '>'가 있는 비canonical 요소가 뒤 canonical을 끌어오지 않는다", "v0.1.0", AppUpdater.tagFromHtml(quoteOldThenCanon));
    String[] advancedPages = {commentOnly, commentCanon, doctypeOnly, piOnly, quoteBefore, quoteAfter, quoteSingle, quoteOldThenCanon};
    String[] advancedExpect = {"v0.0.1", "v0.1.0", "v0.0.1", "v0.0.1", "v0.1.0", "v0.1.0", "v0.1.0", "v0.1.0"};
    boolean advAll = true;
    String advBad = "";
    for (int p = 0; p < advancedPages.length; p++) {
      for (int c = 1; c <= 24; c++) {
        String got = readTagChunked(advancedPages[p], c, 4096);
        if (!advancedExpect[p].equals(got)) {
          advAll = false;
          if (advBad.isEmpty()) advBad = "page" + p + " chunk" + c + "→" + got;
        }
      }
    }
    ok("readHtmlTag: 주석·DOCTYPE·PI·인용 '>' 페이지를 1~24바이트 모든 청크 경계에서 같은 결과(" + advBad + ")", advAll);
    ok("readHtmlTag: 주석만 있는 페이지는 null(주석 안 canonical을 돌려주지 않는다)",
        readTagChunked("<!-- <link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"> -->", 3, 4096) == null
            && readTagChunked("<!-- <a href=\"/x/releases/tag/v0.0.1\"> -->x", 2, 4096) == null);
    String frag = "<html><body><link rel=\"canonical\" href=\"https://github.com/WaraGe/PayCal/releases/tag/v0.1.0\"></body></html>";
    int fTag = frag.indexOf("v0.1.0");
    int fMarker = frag.indexOf("/releases/tag/");
    boolean fragOk = true;
    int[] fChunks = {1, 2, 3, 7, 16, 1024};
    for (int c : fChunks) {
      for (int cut = fMarker; cut <= fTag + 5; cut++) {
        if (readTagChunked(frag, c, cut) != null) fragOk = false; // 태그 글자 일부·마커 일부가 잘린 채로 나오면 안 된다
      }
      if (!"v0.1.0".equals(readTagChunked(frag, c, fTag + 7))) fragOk = false; // 닫는 인용부호까지 읽으면 온전한 태그
    }
    ok("readHtmlTag: 예산이 마커·태그 중간에서 끊기면 조각을 돌려주지 않고(전 컷·청크), 닫는 구분 글자까지 읽으면 온전한 v0.1.0", fragOk);
    StringBuilder advRun = new StringBuilder("/releases/tag/");
    for (int i = 0; i < 1500000; i++) advRun.append('v');
    long t0 = System.nanoTime();
    String runRes = readTagChunked(advRun.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long runMs = (System.nanoTime() - t0) / 1000000L;
    StringBuilder advComment = new StringBuilder();
    while (advComment.length() < 2 * 1024 * 1024) advComment.append("<!-- ");
    t0 = System.nanoTime();
    String comRes = readTagChunked(advComment.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long comMs = (System.nanoTime() - t0) / 1000000L;
    StringBuilder advMarkers = new StringBuilder();
    while (advMarkers.length() < 2 * 1024 * 1024) advMarkers.append("/releases/tag/\"");
    t0 = System.nanoTime();
    String mkRes = readTagChunked(advMarkers.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long mkMs = (System.nanoTime() - t0) / 1000000L;
    StringBuilder advQuotes = new StringBuilder();
    while (advQuotes.length() < 2 * 1024 * 1024 - 440) {
      advQuotes.append("<link href=\"/releases/tag/v1\" title=\"");
      for (int i = 0; i < 380; i++) advQuotes.append('>');
    }
    t0 = System.nanoTime();
    String qtRes = readTagChunked(advQuotes.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long qtMs = (System.nanoTime() - t0) / 1000000L;
    ok("readHtmlTag 적대적 페이지 선형 시간: 1.5MB 태그 실행(" + runMs + "ms)·2MB 주석 반복(" + comMs + "ms)·2MB 마커 반복("
            + mkMs + "ms)·인용 열린 '>' 반복(" + qtMs + "ms) 모두 <2초, 앞 셋은 null·마지막은 v1",
        runRes == null && comRes == null && mkRes == null && "v1".equals(qtRes)
            && runMs < 2000L && comMs < 2000L && mkMs < 2000L && qtMs < 2000L);
    ok("AppUpdater 소스: htmlSkip·findElementEnd·elementAttrStateAt(v0.1.7 elementQuoteAt 개명)·firstTagInHtml·advanceCandidate·isHex4",
        updaterSrc.contains("private static boolean htmlSkip") && updaterSrc.contains("findElementEnd(")
            && updaterSrc.contains("elementAttrStateAt(") && updaterSrc.contains("firstTagInHtml(")
            && updaterSrc.contains("advanceCandidate(") && updaterSrc.contains("Json.isHex4(s, i)"));
    String[] badEsc = {"\\u+041", "\\u-001", "\\u 041", "\\u12G4", "\\u00e", "\\u+0aF"};
    boolean badEscRejected = true;
    for (String be : badEsc) {
      String j = "{\"tag_name\":\"v0.1.0\",\"name\":\"" + be + "\"}";
      if (AppUpdater.parseReleaseJson(j) != null) badEscRejected = false;
      if (!throwsIllegal(() -> Json.parse(j))) badEscRejected = false;
    }
    AppUpdater.ReleaseInfo okEsc = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.0\",\"name\":\"\\u0041\\uac00 \\ud83d\\ude00\"}");
    ok("\\u 이스케이프: 4자리 hex만 허용(부호 + -·공백·비hex·짧은 hex 거부) — AppUpdater·Json 모두, 정상 4자리·서로게이트 쌍 유지",
        badEscRejected && okEsc != null && "A가 😀".equals(okEsc.name) && Json.isHex4("00aF", 0) && !Json.isHex4("+041", 0)
            && !Json.isHex4("00a", 0) && !Json.isHex4("00aG", 0) && jsonSrc.contains("isHex4(s, pos)"));
    try {
      java.nio.file.Path pdir = java.nio.file.Files.createTempDirectory("paycal-prefix");
      File dir = pdir.toFile();
      File keepA = new File(dir, "PayCal-0.1.0.apk");
      File oldA = new File(dir, "PayCal-0.0.9.apk");
      File partA = new File(dir, "PayCal-0.1.0.apk.part");
      File shaA = new File(dir, "PayCal-0.1.0.apk.sha256");
      File otherApk = new File(dir, "PadGuard-1.0.0.apk");
      File otherPart = new File(dir, "PadGuard-1.0.0.apk.part");
      File otherSha = new File(dir, "NextStop-0.0.9.apk.sha256");
      File notesPart = new File(dir, "notes.part");
      File lowerPrefix = new File(dir, "paycal-0.1.0.apk");
      for (File f : new File[] {keepA, oldA, partA, shaA, otherApk, otherPart, otherSha, notesPart, lowerPrefix}) {
        Files.write(f.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      }
      partA.setLastModified(System.currentTimeMillis() - 7L * 60L * 60L * 1000L); // v0.1.6: 6시간 넘은 고아 .part
      int removed = AppUpdater.cleanupStaleApks(dir, "PayCal-0.1.0.apk");
      ok("cleanupStaleApks: PayCal- 접두만 정리 — 다른 앱 APK·.part·.sha256·메모 파일·소문자 접두 보존(3개만 삭제)",
          removed == 3 && keepA.isFile() && !oldA.exists() && !partA.exists() && !shaA.exists()
              && otherApk.isFile() && otherPart.isFile() && otherSha.isFile() && notesPart.isFile() && lowerPrefix.isFile()
              && updaterSrc.contains("n.startsWith(APK_PREFIX) && n.endsWith(\".part\")")
              && updaterSrc.contains("n.startsWith(APK_PREFIX) && n.endsWith(SHA_SUFFIX)"));
    } catch (IOException e) {
      ok("cleanupStaleApks 접두 테스트 준비: " + e.getMessage(), false);
    }

    // ---- [3] BackupValidator / PayStore — exportedAt ISO-8601·최상위 전용·깊이 64·서로게이트·U+FFFE/FFFF/DEL/BOM
    String expBase = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"exportedAt\":\"%s\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\"}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"memo\":\"m\"}],\"templates\":[{\"id\":\"t1\",\"name\":\"오픈\",\"workplaceId\":\"w1\"}]}";
    BackupValidator.Result exZ = BackupValidator.validate(String.format(expBase, "2026-12-26T07:45:12Z"));
    BackupValidator.Result exOff = BackupValidator.validate(String.format(expBase, "2026-12-26T07:45:12+09:00"));
    BackupValidator.Result exSec = BackupValidator.validate(String.format(expBase, "2026-12-26T07:45:12.500-05:00"));
    BackupValidator.Result exDate = BackupValidator.validate(String.format(expBase, "2026-12-26"));
    BackupValidator.Result exBad = BackupValidator.validate(String.format(expBase, "2026-13-40T99:99:99+09:00"));
    ok("exportedAt ISO-8601: 오프셋 Z·+09:00·분수 초·-05:00 표시, 날짜만은 그대로, 해석 불가 값은 경고 없이 표시만 생략",
        exZ.ok && exZ.warnings.isEmpty() && exZ.summaryText().contains("내보낸 시각: 2026-12-26 07:45")
            && exOff.ok && "2026-12-26T07:45:12+09:00".equals(exOff.exportedAt)
            && exSec.ok && exSec.summaryText().contains("내보낸 시각: 2026-12-26 07:45")
            && exDate.ok && exDate.summaryText().contains("내보낸 시각: 2026-12-26")
            && exBad.ok && exBad.warnings.isEmpty() && !exBad.summaryText().contains("내보낸 시각"));
    BackupValidator.Result exNested = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\","
        + "\"date\":\"2026-12-07\",\"exportedAt\":\"2026-01-01T00:00:00+09:00\"}],\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\"}],\"templates\":[]}");
    ok("exportedAt은 최상위 멤버만(근무 객체 안 값 무시) — 검증 ok·표시 없음", exNested.ok && exNested.exportedAt.isEmpty()
        && !exNested.summaryText().contains("내보낸 시각") && validatorSrc.contains("root.get(\"exportedAt\")"));
    String deepBase = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\"}],\"shifts\":[],\"templates\":[],\"x\":";
    ok("백업 중첩 64단계 허용·65단계 이상 거부, parseReleaseJson도 64/65 경계",
        BackupValidator.validate(deepBase + repeat("[", 63) + "1" + repeat("]", 63) + "}").ok
            && !BackupValidator.validate(deepBase + repeat("[", 64) + "1" + repeat("]", 64) + "}").ok
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.0\",\"x\":" + repeat("[", 63) + "1" + repeat("]", 63) + "}") != null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.0\",\"x\":" + repeat("[", 64) + "1" + repeat("]", 64) + "}") == null);
    String rawBad10 = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가\\ud800게\\u0000\\u007f\",\"hourlyWage\":10320}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"memo\":\"\\udc00x\\ufffe\"}],\"templates\":[]}";
    BackupValidator.Result vBad10 = BackupValidator.validate(rawBad10);
    String encBad10 = PayStore.encode(vBad10.data, "2026-12-26T07:45:12+09:00");
    ok("짝 없는 서로게이트(\\ud800·\\udc00)·제어문자·DEL·U+FFFE: 정리 경고·정상 UTF-16·재인코딩 멱등",
        vBad10.ok && vBad10.cleanedChars >= 5 && !hasLoneSurrogate(vBad10.data.workplaces.get(0).name)
            && !hasLoneSurrogate(vBad10.data.shifts.get(0).memo) && encBad10.indexOf('\u007f') < 0
            && encBad10.indexOf('\u0000') < 0 && encBad10.indexOf('\uFFFE') < 0 && !hasLoneSurrogate(encBad10)
            && PayStore.encode(PayStore.decode(encBad10), "2026-12-26T07:45:12+09:00").equals(encBad10));
    String bomRaw10 = " \uFEFF{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"\uFEFF가게\"}],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result vBom10 = BackupValidator.validate(bomRaw10);
    ok("앞쪽 공백 뒤 BOM은 제거 경고, 본문 안 BOM은 유지",
        vBom10.ok && vBom10.bomRemoved && vBom10.data.workplaces.get(0).name.equals("\uFEFF가게"));

    // ---- [4] 계산·통계 경계 재확인 — 삭제 근무지·해 넘김 주휴·0원 달·목표 포화·윤년·5인 이상 중복 가산
    List<Workplace> cw10 = list(baseWorkplace("w1", "카페", 10320));
    List<Shift> ghostMix = new ArrayList<>();
    ghostMix.add(new Shift("g1", "ghost", "2026-12-07", 540, 1020, 0));
    ghostMix.add(new Shift("r1", "w1", "2026-12-08", 540, 900, 0));
    PayCalculator.Result rGhost10 = PayCalculator.calculate(cw10, ghostMix, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("삭제된 근무지: 정산·근무지별 집계에서 빠지고 유효 근무만 6시간·61,920원",
        rGhost10.shiftCount == 1 && rGhost10.minutes == 360 && rGhost10.basePay == 61920L && rGhost10.workplaces.size() == 1
            && rGhost10.workplaces.get(0).workplaceId.equals("w1"));
    List<Shift> yw10 = new ArrayList<>();
    for (int i = 0; i < 4; i++) yw10.add(new Shift("y" + i, "w1", LocalDate.of(2026, 12, 28).plusDays(i).toString(), 540, 1020, 0));
    PayCalculator.Result rJan10 = PayCalculator.calculate(cw10, yw10, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 25));
    PayCalculator.Result rDec10 = PayCalculator.calculate(cw10, yw10, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("해 넘김 주(12/28~1/3) 32h 주휴 66,048원은 12/25~1/25 정산에, 12월(1~31) 정산은 기본급만(330,240원)",
        rJan10.weeklyAllowance == 66048L && rJan10.weeks.size() == 5 && rDec10.weeklyAllowance == 0L
            && rDec10.minutes == 1920 && rDec10.basePay == 330240L);
    List<Shift> cy10 = new ArrayList<>();
    cy10.add(new Shift("c0", "w1", "2026-11-30", 540, 1020, 0));
    for (int i = 1; i <= 4; i++) cy10.add(new Shift("c" + i, "w1", LocalDate.of(2026, 12, i).toString(), 540, 720, 0));
    PayCalculator.Result rCy10 = PayCalculator.calculate(cw10, cy10, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("월 경계 주(11/30~12/6): 기간 밖 11/30 8h는 주휴 판정에만(20h → 41,280원), 기본급은 12시간 123,840원",
        rCy10.minutes == 720 && rCy10.basePay == 123840L && rCy10.weeklyAllowance == 41280L && rCy10.gross == 165120L);
    PayData zeroData10 = new PayData();
    zeroData10.workplaces.add(baseWorkplace("w1", "카페", 10320));
    zeroData10.shifts.add(new Shift("z1", "w1", "2026-12-05", 540, 540, 0));
    RecentMonths.Trend ztr10 = RecentMonths.of(zeroData10.workplaces, zeroData10.shifts, 1, null, 2026, 12, 6);
    ok("0원 달: 0분 근무만 있어도 기록 있는 달로 세고 실수령 0원·평균 0원·연간 1개월",
        ztr10.months.get(5).hasRecord() && ztr10.months.get(5).net == 0L && ztr10.months.get(5).minutes == 0
            && ztr10.annualMonths == 1 && ztr10.averageNet == 0L && ztr10.annualHasRecord());
    GoalProgress gSat10 = GoalProgress.of(Long.MAX_VALUE, Long.MAX_VALUE);
    GoalProgress gClamp10 = GoalProgress.of(1L, Long.MAX_VALUE);
    ok("목표 포화: Long.MAX_VALUE 달성 100%·초과 0, 초과 퍼센트 int 포화·남은 금액 안전",
        gSat10.reached() && gSat10.percent() == 100 && gSat10.exceeded() == 0L && gClamp10.percent() == Integer.MAX_VALUE
            && gClamp10.barPercent() == 100
            && GoalProgress.of(Long.MAX_VALUE, 10L).remaining() == Long.MAX_VALUE - 10L);
    Shift badLeap10 = new Shift("bl", "w1", "2026-02-29", 540, 900, 0);
    Shift goodLeap10 = new Shift("gl", "w1", "2028-02-29", 540, 900, 0);
    ok("윤년: 2026-02-29(평년)는 잘못된 날짜로 버리고 2028-02-29는 유지",
        badLeap10.day() == null && goodLeap10.day() != null && goodLeap10.day().equals(LocalDate.of(2028, 2, 29)));
    Workplace five10 = baseWorkplace("f5", "5인가게", 10700);
    five10.fivePlus = true;
    LocalDate mon10 = LocalDate.of(2026, 12, 7); // 공휴일 없는 주(12/7~12/13)
    List<Shift> six10 = new ArrayList<>();
    for (int i = 0; i < 5; i++) six10.add(weekShift("s" + i, "f5", mon10, i, 8));
    six10.add(new Shift("s5", "f5", "2026-12-12", 9 * 60, 14 * 60, 0)); // 토 5h → 주 45h
    PayCalculator.Result rSix10 = PayCalculator.calculate(list(five10), six10, mon10, mon10.plusDays(7));
    ok("5인 이상 주 45h(8h×5 + 토 5h): 1일 8h 초과 0, 주 40h 초과 5h 한 번만 가산(26,750원)",
        rSix10.overtimeMinutes == 300 && rSix10.overtimeExtra == 26750L && rSix10.minutes == 2700);
    Shift nightOt10 = new Shift("no", "f5", "2026-12-08", 16 * 60, 26 * 60, 0);
    PayCalculator.Result rNo10 = PayCalculator.calculate(list(five10), one(nightOt10), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
    ok("5인 이상 평일 16:00~02:00(10h): 연장 2h(10,700) + 야간 4h(21,400) 각각 한 번씩 가산·세전 139,100원",
        rNo10.overtimeMinutes == 120 && rNo10.nightMinutes == 240 && rNo10.overtimeExtra == 10700L
            && rNo10.nightExtra == 21400L && rNo10.gross == 139100L);
    WeeklyAudit.Summary wa10 = WeeklyAudit.of(rSix10, list(five10));
    ok("WeeklyAudit: 5인 이상 45h 주는 주휴 대상(40h 상한 85,600원)·누수 없음",
        wa10.weeks.size() == 1 && wa10.weeks.get(0).rows.get(0).allowance == 85600L && wa10.forfeited == 0L
            && wa10.totalsLine().contains("받은 주휴 합계 85,600원"));
    PayStats ps10 = PayStats.of(rNo10, one(nightOt10), null);
    ok("PayStats: 야간·연장 가산이 실수령과 독립적으로 통계 문구 생성(예외 없음)",
        ps10.hasRecord() && ps10.minimumWage == 10320L && ps10.minWageGap > 0L && ps10.summaryLine().contains("평균 시급"));

    // ---- [5] MainActivity 소스 계약·360dp·WCAG
    ok("rethemeOpenDialog 입력 유지: JSON·문서 붙여넣기·빠른 복사 초안 재표시 유지", mainSrc.contains("openPasteRestoreDialog(edit.getText().toString())")
        && mainSrc.contains("openPasteScanDialog(edit.getText().toString(), false)")
        && mainSrc.contains("openQuickCopyDialog(source, dateEdit.getText().toString())"));
    ok("SAF 잔류 파일 정리·onDestroy 정리 유지", mainSrc.contains("private void cleanupStalePendingExport()")
        && mainSrc.contains("if (isFinishing()) clearPendingExport();") && mainSrc.contains("activeDialog.setOnDismissListener(null);")
        && mainSrc.contains("main.removeCallbacksAndMessages(null);"));
    boolean narrow10 = true;
    for (int wd = 360; wd <= 599; wd++) if (NarrowLayout.cardContentWidthDp(wd) < 280f) narrow10 = false;
    ok("360~599dp: 카드 내용 폭 ≥280dp 유지(360=288dp)·앱 정보 배지 줄바꿈 허용", narrow10 && NarrowLayout.cardContentWidthDp(360) == 288f
        && infoSrc.contains("badge.setSingleLine(false);"));
    Map<String, Integer> lc10 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc10 = colorMap(read("res/values-night/colors.xml"));
    String[][] textPairs10 = {
        {"op_text", "op_surface"}, {"op_text", "op_background"}, {"op_text", "op_surface_high"}, {"op_text", "op_choice_fill"},
        {"op_text_secondary", "op_surface"}, {"op_text_secondary", "op_surface_high"}, {"op_text_secondary", "op_choice_fill"},
        {"op_text_muted", "op_surface"}, {"op_text_muted", "op_surface_high"}, {"op_text_muted", "op_choice_fill"},
        {"op_danger", "op_surface"}, {"op_danger", "op_surface_high"}, {"op_success", "op_surface"}, {"op_success", "op_surface_high"},
        {"op_primary", "op_surface"}, {"op_primary", "op_surface_high"}, {"op_on_primary", "op_primary"},
        {"op_on_primary_container", "op_primary_container"}, {"op_primary", "op_primary_container"},
        {"op_success", "op_success_container"}, {"op_warning", "op_warning_container"}, {"op_danger", "op_danger_container"},
        {"op_text", "op_primary_container"}, {"op_text", "op_success_container"}, {"op_text", "op_warning_container"},
        {"op_text", "op_danger_container"}, {"cal_today_text", "cal_today_bg"}, {"cal_sunday", "op_surface"},
        {"cal_sunday", "op_surface_high"}, {"cal_saturday", "op_surface_high"}
    };
    int badText10 = 0;
    for (String[] p : textPairs10) {
      if (Palette.contrastRatio(lc10.get(p[0]), lc10.get(p[1])) < 4.5) badText10++;
      if (Palette.contrastRatio(dc10.get(p[0]), dc10.get(p[1])) < 4.5) badText10++;
    }
    ok("WCAG 텍스트 4.5:1: 본문·보조·흔적·칩·톤 컨테이너·버튼·오늘·공휴일 30쌍 라이트·다크 전부(새 색 없음)", badText10 == 0
        && lc10.keySet().equals(dc10.keySet()) && lc10.size() == dc10.size());
    String[][] nonTextPairs10 = {
        {"op_choice_stroke", "op_choice_fill"}, {"op_choice_stroke", "op_surface"}, {"op_choice_stroke", "op_background"},
        {"op_slider_track", "op_surface"}, {"op_slider_track", "op_choice_fill"}, {"op_primary", "op_surface"}, {"cal_today_bg", "op_surface"}
    };
    int badNonText10 = 0;
    for (String[] p : nonTextPairs10) {
      if (Palette.contrastRatio(lc10.get(p[0]), lc10.get(p[1])) < 3.0) badNonText10++;
      if (Palette.contrastRatio(dc10.get(p[0]), dc10.get(p[1])) < 3.0) badNonText10++;
    }
    ok("WCAG 비텍스트 3:1: 칩 테두리·슬라이더 트랙·오늘 원·기본색", badNonText10 == 0);

    // ---- [6] 문서·버전 — 6개 언어 README·CHANGELOG·릴리스 노트·매니페스트
    String[] readmes10 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all10 = true, links10 = true, shape10 = true;
    int hc10 = -1;
    for (int i = 0; i < readmes10.length; i++) {
      String body = read(readmes10[i]);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !Pattern.compile("(?m)^## .*v0\\.1\\.3").matcher(body).find()) all10 = false;
      int hc = countOccurrences(body, "\n## ");
      if (hc10 < 0) hc10 = hc;
      else if (hc != hc10) shape10 = false;
      for (String other : readmes10) if (!readmes10[i].equals(other) && !body.contains("](" + other + ")")) links10 = false;
    }
    ok("6개 언어 README: v0.1.6 절·versionCode 32·PayCal-0.1.6.apk·릴리스 노트·releases/latest", all10);
    ok("6개 언어 README: 상호 전환 링크(각 5개)·같은 ## 절 구조(" + hc10 + "개)", links10 && shape10 && hc10 >= 16);
    ok("README.md: 6개 언어 전환 링크 줄·앱 정보·v0.1.6 표기", read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)")
        && read("README.md").contains("앱 정보") && read("README.md").contains("v0.2.1"));
    ok("CHANGELOG v0.1.0·docs/releases/v0.1.0.md·run-tests.sh AppFacts·USER_AGENT 0.2.6",
        read("CHANGELOG.md").contains("## v0.1.0") && read("docs/releases/v0.1.0.md").contains("versionCode 10")
            && read("docs/releases/v0.1.0.md").contains("PayCal-0.1.0.apk") && read("tests/run-tests.sh").contains("AppFacts.java")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2") && storeSrc.contains("exportedAtLabel") && validatorSrc.contains("class Result"));
    ok("manifest: versionCode 32 / versionName 0.3.2 / 권한 정확히 2개",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && countOccurrences(manifest, "<uses-permission ") == 2);
  }

  // ---------------------------------------------------------------- S. v0.1.1 on-device OCR & own Gemini API key

  private static void v011OcrAndGeminiKey() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String localSrc = read("src/dev/warage/paycal/LocalOcr.java");
    String prefsSrc = read("src/dev/warage/paycal/OcrPrefs.java");
    String manifest = read("AndroidManifest.xml");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String factsSrc = read("src/dev/warage/paycal/AppFacts.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String updateCenterSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String buildSrc = read("build.sh");

    // ---- [1] 번들 OCR 자산: 공식 tessdata_fast·Tesseract4Android 파일과 해시 대조
    boolean filesOk = true;
    String filesBad = "";
    for (int i = 0; i < OcrSpec.TRAINEDDATA.length; i++) {
      File f = new File("assets/" + OcrSpec.ASSET_DIR + "/" + OcrSpec.TRAINEDDATA[i]);
      if (!f.isFile() || f.length() != OcrSpec.TRAINEDDATA_BYTES[i]) {
        filesOk = false;
        filesBad += " size:" + OcrSpec.TRAINEDDATA[i];
        continue;
      }
      if (!sha256File(f).equalsIgnoreCase(OcrSpec.TRAINEDDATA_SHA256[i])) {
        filesOk = false;
        filesBad += " sha:" + OcrSpec.TRAINEDDATA[i];
      }
    }
    ok("assets/tessdata kor·eng: 공식 tessdata_fast 크기(1,677,415·4,113,088)·SHA-256 일치 — " + OcrSpec.formatSize(OcrSpec.traineddataTotalBytes())
            + (filesBad.isEmpty() ? "" : " — " + filesBad),
        filesOk && OcrSpec.traineddataTotalBytes() == 5790503L && OcrSpec.TRAINEDDATA_SHA256.length == 2);
    File jar = new File(OcrSpec.CLASSES_JAR);
    ok("libs/tesseract4android/classes.jar: AAR classes.jar(49,997B) SHA-256 일치 · AAR 원본 해시 상수 기록",
        jar.isFile() && jar.length() == 49997L && sha256File(jar).equals(OcrSpec.CLASSES_JAR_SHA256)
            && OcrSpec.T4A_AAR_SHA256.length() == 64 && OcrSpec.T4A_VERSION.equals("4.9.0") && OcrSpec.TESSERACT_VERSION.equals("5.5.1"));
    boolean nativeOk = true;
    int nativeCount = 0;
    for (String abi : OcrSpec.ABIS) {
      for (String lib : OcrSpec.NATIVE_LIBS) {
        File f = new File("libs/tesseract4android/" + abi + "/" + lib);
        if (!f.isFile() || f.length() == 0) nativeOk = false;
        else nativeCount++;
      }
    }
    ok("JNI 라이브러리 2 ABI(arm64-v8a·armeabi-v7a) × 4개(libjpeg·libleptonica·libpngx·libtesseract) 존재",
        nativeOk && nativeCount == 8 && OcrSpec.ABIS.length == 2 && OcrSpec.abiLabel().equals("arm64-v8a · armeabi-v7a"));
    ok("build.sh: -A assets · classes.jar 컴파일/d8 · lib/<abi>/*.so 패키징 · extractNativeLibs",
        buildSrc.contains("-A assets") && buildSrc.contains("libs/tesseract4android/classes.jar")
            && buildSrc.contains("'lib/%s/%s' % (abi, name)") && buildSrc.contains("arm64-v8a") && buildSrc.contains("armeabi-v7a")
            && manifest.contains("android:extractNativeLibs=\"true\""));

    // ---- [2] 순수 OCR 전처리: 배율·글자 정리
    eq("ocrScale: 4000x3000 → 0.75", 0.75f, OcrSpec.ocrScale(4000, 3000));
    eq("ocrScale: 1600x1200 → 1.0(원본)", 1f, OcrSpec.ocrScale(1600, 1200));
    ok("ocrScale: 작은 사진(600x800)은 2배 확대, 아주 좁고 긴 사진은 3000px 상한, 0 크기 안전",
        Math.abs(OcrSpec.ocrScale(600, 800) - 2f) < 0.001f && OcrSpec.ocrScale(600, 4000) == 0.75f
            && OcrSpec.ocrScale(0, 100) == 1f && OcrSpec.ocrScale(700, 800) == 1f);
    eq("sanitizeOcrText: CRLF/CR/폼피드·앞뒤 공백·빈 줄 3개 이상 정리", "사업장명: 카페\n\n시급: 10,320원\n기본급: 206,400원",
        OcrSpec.sanitizeOcrText("  사업장명: 카페  \r\n\r\n\r\n\t\r\n시급: 10,320원\t\r기본급: 206,400원\f  "));
    String capText = OcrSpec.sanitizeOcrText(repeat("가", 150000));
    String capEmoji = OcrSpec.sanitizeOcrText(repeat("😀", 60000));
    ok("sanitizeOcrText: null/공백 → \"\", 100,000자 상한·서로게이트 쌍은 자르지 않음",
        OcrSpec.sanitizeOcrText(null).isEmpty() && OcrSpec.sanitizeOcrText("   \n\n").isEmpty()
            && capText.length() == OcrSpec.MAX_OCR_TEXT_CHARS && capEmoji.length() <= OcrSpec.MAX_OCR_TEXT_CHARS
            && !hasLoneSurrogate(capEmoji) && capEmoji.length() > 0);
    DocumentParser.Parsed ocrParsed = DocumentParser.parse(OcrSpec.sanitizeOcrText(
        "  사업장명: ○○카페\r\n시급: 10, 320원\r\n근무시간: 09:00~15:00\r\n근무요일: 월,화,수,목,금\r\n휴게시간: 30분\r\n"));
    ok("OCR 글자 정리 → DocumentParser: 사업장명·시급 10,320·근무시간·요일·휴게 30분", ocrParsed.workplaceName != null
        && ocrParsed.workplaceName.equals("○○카페") && ocrParsed.hourlyWage != null && ocrParsed.hourlyWage == 10320L
        && ocrParsed.startMin != null && ocrParsed.endMin != null && ocrParsed.breakMinutes != null && ocrParsed.breakMinutes == 30);

    // ---- [3] Gemini API 키 규칙·가림·요청/응답
    String fakeKey = "test-gemini-key-0000abcd";
    String sampleKey = "AI" + "zaSyExample_1234-5678";
    ok("keyProblem: 빈 값·공백·짧음·긴 값·속 공백·한글·줄바꿈 거부, 정상 키 통과",
        GeminiOcr.keyProblem(null) != null && GeminiOcr.keyProblem("   ") != null && GeminiOcr.keyProblem("abc") != null
            && GeminiOcr.keyProblem(repeat("a", 300)) != null && GeminiOcr.keyProblem("key with space123") != null
            && GeminiOcr.keyProblem("키-key-12345") != null && GeminiOcr.keyProblem("abc\ndef12345") != null
            && GeminiOcr.keyProblem(sampleKey) == null && GeminiOcr.normalizeKey("  " + sampleKey + " \n").equals(sampleKey));
    ok("maskKey: 끝 4자리만 남기고 전체 키는 드러나지 않음", GeminiOcr.maskKey(fakeKey).equals("••••abcd")
        && !GeminiOcr.maskKey(fakeKey).contains(fakeKey) && GeminiOcr.maskKey(null).isEmpty() && GeminiOcr.maskKey("abcd1234").equals("••••1234")
        && GeminiOcr.maskKey("short").isEmpty());
    String leaked = "HTTP 403 for " + fakeKey + " / " + "AI" + "za" + repeat("x", 24);
    String cleaned = GeminiOcr.redact(leaked, fakeKey);
    ok("redact: 정확한 키·AIza… 형태 모두 가림", !cleaned.contains(fakeKey) && !cleaned.contains("AI" + "za" + repeat("x", 24))
        && cleaned.contains(GeminiOcr.MASK) && GeminiOcr.redact(null, fakeKey).isEmpty());
    String b64 = "QUJDREVGRw==";
    String body = GeminiOcr.buildRequestBody(b64, "image/jpeg");
    boolean bodyOk = true;
    try {
      bodyOk = Json.parseObject(body).containsKey("contents");
    } catch (RuntimeException e) {
      bodyOk = false;
    }
    ok("buildRequestBody: inline_data·image/jpeg·base64·지시문·thinkingBudget 0, 키 없음, 유효한 JSON",
        bodyOk && body.contains("inline_data") && body.contains("image/jpeg") && body.contains(b64)
            && body.contains("그대로 옮겨 적으세요") && body.contains("\"thinkingBudget\":0")
            && !body.contains("x-goog-api-key") && !body.contains("key="));
    boolean rejects = false;
    boolean rejectsBig = false;
    try {
      GeminiOcr.buildRequestBody("", "image/jpeg");
    } catch (IllegalArgumentException e) {
      rejects = true;
    }
    try {
      GeminiOcr.buildRequestBody(repeat("a", GeminiOcr.MAX_BASE64_CHARS + 1), "image/jpeg");
    } catch (IllegalArgumentException e) {
      rejectsBig = true;
    }
    ok("buildRequestBody: 빈 사진·상한 초과 사진 거부", rejects && rejectsBig);
    ok("엔드포인트: generativelanguage.googleapis.com Gemini 모델, URL에 키·key= 없음",
        GeminiOcr.ENDPOINT.startsWith("https://generativelanguage.googleapis.com/") && GeminiOcr.ENDPOINT.contains(GeminiOcr.MODEL)
            && GeminiOcr.ENDPOINT.endsWith(":generateContent") && !GeminiOcr.ENDPOINT.contains("key="));
    GeminiOcr.Result okRes = GeminiOcr.parseResponse(200,
        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"사업장명: 카페\\n\"},{\"text\":\"시급: 10,320원\"}]}}]}");
    ok("parseResponse 200: 여러 parts 텍스트 합침", okRes.ok && okRes.text.equals("사업장명: 카페\n시급: 10,320원") && okRes.status == 200);
    eq("parseResponse 200: 코드 펜스 제거", "시급: 10,320원",
        GeminiOcr.parseResponse(200, "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"```\\n시급: 10,320원\\n```\"}]}}]}").text);
    GeminiOcr.Result noText = GeminiOcr.parseResponse(200, "{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}");
    GeminiOcr.Result blocked = GeminiOcr.parseResponse(200, "{\"promptFeedback\":{\"blockReason\":\"OTHER\"}}");
    GeminiOcr.Result empty = GeminiOcr.parseResponse(200, "{}");
    ok("parseResponse 200: 글자 없음·차단·빈 응답은 ok=false 안내", !noText.ok && noText.error.contains("SAFETY")
        && !blocked.ok && blocked.error.contains("OTHER") && !empty.ok && !empty.error.isEmpty());
    GeminiOcr.Result e403 = GeminiOcr.parseResponse(403, "{\"error\":{\"message\":\"API key not valid\"}}");
    GeminiOcr.Result e429 = GeminiOcr.parseResponse(429, "{}");
    GeminiOcr.Result e500 = GeminiOcr.parseResponse(500, "oops");
    GeminiOcr.Result e400 = GeminiOcr.parseResponse(400, "{\"error\":{\"message\":\"Invalid JSON payload\"}}");
    ok("parseResponse 오류: 403/429/500/400 한국어 안내·상태 유지, 비JSON 200 안전", !e403.ok && e403.status == 403
        && e403.error.contains("HTTP 403") && e429.error.contains("한도") && e500.error.contains("서버 오류")
        && e400.error.contains("Invalid JSON payload") && !GeminiOcr.parseResponse(200, "not json").ok);

    // 실제 HTTP 왕복(로컬 서버): 키는 헤더로만, URL·본문에 없음; 오류에 키가 남지 않음; 빈 키는 호출 안 함
    try (MiniPostHttp http = new MiniPostHttp()) {
      http.responseBody = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"시급: 10,320원\\n근무시간: 09:00~15:00\"}]}}]}";
      String httpKey = "local-test-key-00007788";
      GeminiOcr.Result r = GeminiOcr.recognizeAt(http.url("/v1beta/models/x:generateContent"), httpKey, b64, "image/jpeg");
      ok("HTTP 왕복: POST · x-goog-api-key 헤더로만(URL·본문에 키 없음) · 사진·지시문 전송 · 응답 파싱",
          r.ok && r.text.startsWith("시급: 10,320원") && http.hits == 1 && "POST".equals(http.method)
              && "/v1beta/models/x:generateContent".equals(http.path) && httpKey.equals(http.keyHeader)
              && !http.path.contains(httpKey) && !http.body.contains(httpKey) && http.body.contains(b64)
              && http.body.contains("inline_data") && http.body.contains("그대로 옮겨 적으세요"));
      DocumentParser.Parsed gp = DocumentParser.parse(r.text);
      ok("Gemini OCR 글자 → DocumentParser: 시급 10,320원·근무시간 인식", gp.hourlyWage != null && gp.hourlyWage == 10320L
          && gp.startMin != null && gp.endMin != null);
      int before = http.hits;
      GeminiOcr.Result noKey = GeminiOcr.recognizeAt(http.url("/x"), "   ", b64, "image/jpeg");
      GeminiOcr.Result nullKey = GeminiOcr.recognize(null, b64);
      ok("키 미저장·빈 키: 네트워크를 호출하지 않음(기본 OFF)", !noKey.ok && !nullKey.ok && http.hits == before && noKey.status == 0 && nullKey.status == 0);
      http.status = 400;
      http.responseBody = "{\"error\":{\"message\":\"API key " + httpKey + " invalid\"}}";
      GeminiOcr.Result bad = GeminiOcr.recognizeAt(http.url("/x"), httpKey, b64, "image/jpeg");
      ok("HTTP 400(서버가 키를 되돌려 보내도): 오류 문구에 키가 남지 않는다", !bad.ok && bad.status == 400
          && !bad.error.contains(httpKey) && bad.error.contains(GeminiOcr.MASK) && bad.error.contains("HTTP 400"));
    } catch (IOException e) {
      ok("로컬 HTTP 왕복 테스트 서버 준비: " + e.getMessage(), false);
    }

    // ---- [4] 키 비노출: 저장소 분리, 백업·앱 정보·업데이트·로그·하드코딩 제외
    String[] noKeyFiles = {storeSrc, validatorSrc, factsSrc, updaterSrc, updateCenterSrc,
        read("src/dev/warage/paycal/PayData.java"), read("src/dev/warage/paycal/DocumentParser.java")};
    boolean noKeyInCore = true;
    for (String src : noKeyFiles) {
      if (src.contains("GeminiOcr") || src.contains("OcrPrefs") || src.contains(OcrSpec.SECRET_PREFS)
          || src.contains(OcrSpec.KEY_GEMINI) || src.contains(GeminiOcr.HEADER_KEY)) noKeyInCore = false;
    }
    ok("백업(PayStore·BackupValidator)·앱 정보(AppFacts)·업데이트(AppUpdater·UpdateCenter)·파서는 Gemini 키 저장소를 참조하지 않음", noKeyInCore);
    ok("OcrPrefs: 별도 앱 전용 SharedPreferences(paycal_secret)에만 저장 · 본 저장소 미사용 · Log 없음 · 삭제·가림 지원",
        prefsSrc.contains("getSharedPreferences(OcrSpec.SECRET_PREFS, Context.MODE_PRIVATE)") && !prefsSrc.contains("PREFS_APP")
            && !prefsSrc.contains("Log.") && prefsSrc.contains("clearGeminiKey") && prefsSrc.contains("maskedGeminiKey")
            && prefsSrc.contains("saveGeminiKey"));
    ok("GeminiOcr·LocalOcr·OcrPrefs: android.util.Log 없음(키를 로그에 남기지 않는다)",
        !geminiSrc.contains("android.util.Log") && !localSrc.contains("android.util.Log") && !prefsSrc.contains("android.util.Log") && !mainSrc.contains("android.util.Log"));
    ok("매니페스트: allowBackup=false 유지(시스템 백업에도 키가 실리지 않는다)", manifest.contains("android:allowBackup=\"false\""));
    ok("백업 JSON 직렬화(PayStore.encode)는 PayData만 쓰고 비밀 저장소를 읽지 않는다", storeSrc.contains("public static String encode(")
        && !storeSrc.contains("getSharedPreferences") && !storeSrc.contains("gemini") && !storeSrc.contains("Gemini"));
    List<String> keyHits = new ArrayList<>();
    Pattern keyShape = Pattern.compile("AI" + "za[0-9A-Za-z_\\-]{16,}");
    String[] scanRoots = {"src", "res", "docs", "tests", "AndroidManifest.xml", "build.sh", "CHANGELOG.md", "THIRD_PARTY_NOTICES.md",
        "README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String root : scanRoots) scanKeyPattern(new File(root), keyShape, keyHits);
    ok("저장소 텍스트 어디에도 하드코딩된 API 키 없음(AIza… 패턴 0건)" + (keyHits.isEmpty() ? "" : " — " + keyHits), keyHits.isEmpty());

    // ---- [5] UI·동작 소스 계약
    ok("설정 OCR 카드: 비밀번호 입력칸·저장/삭제·끝 4자리 상태·키 다시 표시 안 함·상태 저장 비활성",
        mainSrc.contains("section(page, \"OCR\", \"사진 글자 읽기 · OCR\"") && mainSrc.contains("buildOcrCard(page);")
            && mainSrc.contains("TYPE_TEXT_VARIATION_PASSWORD") && mainSrc.contains("Gemini API 키 저장") && mainSrc.contains("저장한 키 삭제")
            && mainSrc.contains("OcrPrefs.keyStatusLine(this)") && mainSrc.contains("keyEdit.setSaveEnabled(false);")
            && mainSrc.contains("keyEdit.setText(\"\");") && mainSrc.contains("OcrPrefs.clearGeminiKey(this)")
            && mainSrc.contains("OcrPrefs.saveGeminiKey(this, input)"));
    ok("사진 인식 화면: 기기 안 OCR 기본 버튼 · Gemini 버튼은 키 저장 시에만 · 읽는 중 잠금",
        mainSrc.contains("사진 글자 읽기 (기기 안)") && mainSrc.contains("if (hasKey) {") && mainSrc.contains("Gemini API로 읽기")
            && mainSrc.contains("localBtn.setEnabled(!ocrBusy);") && mainSrc.contains("geminiBtn.setEnabled(!ocrBusy);")
            && mainSrc.contains("ocrBusy = true;") && mainSrc.contains("ocrExecutor.execute("));
    ok("Gemini 호출 전 사진 외부 전송 확인 창 · 결과는 DocumentParser → 확인·수정 창([반영])으로만 저장",
        mainSrc.contains("Gemini API로 사진 읽기") && mainSrc.contains("사진 보내기")
            && mainSrc.contains("사진이 Google 서버로 전송되며") && mainSrc.contains("dispatchOcrText(text);")
            && mainSrc.contains("DocumentParser.parse(text);") && mainSrc.contains("showScanConfirmDialog(parsed);")
            && mainSrc.contains("openPasteScanDialog(text, false);") && mainSrc.contains("onLocalOcrClick") && mainSrc.contains("finishOcr(")
            && mainSrc.contains("scanPhotoSeq++") && mainSrc.contains("seq != scanPhotoSeq"));
    ok("OCR 결과 안내는 회전에도 유지(키 값 없는 짧은 문장)·종료 시 실행기 정리", mainSrc.contains("out.putString(\"ocrStatus\"")
        && mainSrc.contains("ocrStatus = state.getString(\"ocrStatus\");") && mainSrc.contains("ocrExecutor.shutdownNow();"));
    ok("LocalOcr: assets/tessdata 복사·크기 검증·OEM_LSTM_ONLY·OcrSpec.LANG·getUTF8Text·recycle·ABI 실패 안내",
        localSrc.contains("ensureTessdata") && localSrc.contains("OEM_LSTM_ONLY") && localSrc.contains("OcrSpec.LANG")
            && localSrc.contains("api.getUTF8Text()") && localSrc.contains("api.recycle()") && localSrc.contains("OcrUnavailableException")
            && localSrc.contains("tmp.renameTo(out)") && localSrc.contains("assets"));
    ok("GeminiOcr: 키는 헤더(x-goog-api-key)로만 · HTTPS 엔드포인트 · 시간 초과 상수",
        geminiSrc.contains("setRequestProperty(HEADER_KEY, key)") && geminiSrc.contains("https://generativelanguage.googleapis.com/")
            && geminiSrc.contains("CONNECT_TIMEOUT_MS") && geminiSrc.contains("READ_TIMEOUT_MS") && !geminiSrc.contains("key="));

    // ---- [6] 버전·문서
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개(추가 없음)",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("AppFacts: INTERNET 용도에 선택형 Gemini API OCR 추가(권한 수 2개 유지)",
        AppFacts.permissionsDetail().contains("INTERNET(GitHub 최신 버전 확인 · 선택형 Gemini API OCR)")
            && AppFacts.permissionCount() == 2 && AppFacts.permissionsLine().equals("권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES"));
    String[] readmes11 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all11 = true, links11 = true, shape11 = true;
    int hc11 = -1;
    for (int i = 0; i < readmes11.length; i++) {
      String readmeBody = read(readmes11[i]);
      if (readmeBody.isEmpty() || !readmeBody.contains("v0.3.2") || !readmeBody.contains("versionCode 32") || !readmeBody.contains("PayCal-0.3.2.apk")
          || !readmeBody.contains("docs/releases/v0.2.2.md") || !readmeBody.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !Pattern.compile("(?m)^## .*v0\\.1\\.3").matcher(readmeBody).find()
          || !readmeBody.contains("Tesseract") || !readmeBody.contains("Gemini")) all11 = false;
      int hc = countOccurrences(readmeBody, "\n## ");
      if (hc11 < 0) hc11 = hc;
      else if (hc != hc11) shape11 = false;
      for (String other : readmes11) if (!readmes11[i].equals(other) && !readmeBody.contains("](" + other + ")")) links11 = false;
    }
    ok("6개 언어 README: v0.1.6 절·versionCode 32·PayCal-0.1.6.apk·릴리스 노트·Tesseract·Gemini 안내", all11);
    ok("6개 언어 README: 상호 전환 링크(각 5개)·같은 ## 절 구조(" + hc11 + "개)", links11 && shape11 && hc11 >= 16);
    ok("README.md: 6개 언어 전환 링크 줄 유지", read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)"));
    ok("CHANGELOG v0.1.1 · docs/releases/v0.1.1.md · docs/OCR_DECISION.md 갱신 · THIRD_PARTY_NOTICES · run-tests.sh 신규 클래스",
        read("CHANGELOG.md").contains("## v0.1.1") && read("docs/releases/v0.1.1.md").contains("versionCode 11")
            && read("docs/releases/v0.1.1.md").contains("PayCal-0.1.1.apk") && read("docs/OCR_DECISION.md").contains("v0.1.1")
            && read("docs/OCR_DECISION.md").contains("Tesseract4Android") && read("docs/OCR_DECISION.md").contains("tessdata_fast")
            && read("tests/run-tests.sh").contains("OcrSpec.java") && read("tests/run-tests.sh").contains("GeminiOcr.java")
            && read("THIRD_PARTY_NOTICES.md").contains("Tesseract4Android") && read("THIRD_PARTY_NOTICES.md").contains("tessdata_fast")
            && read("docs/SOURCES.md").contains("v0.1.1"));
  }

  // ---------------------------------------------------------------- T. v0.1.2 date/time pickers & edit buttons

  private static void v012DatePickersAndEditButtons() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String dtSrc = read("src/dev/warage/paycal/DateTimeInput.java");
    String styles = read("res/values/styles.xml");
    String nightStyles = read("res/values-night/styles.xml");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] DateTimeInput — 순수 Java 날짜·시간 변환 규칙
    ok("DateTimeInput: 순수 Java(android import 없음)", !dtSrc.isEmpty() && !dtSrc.contains("import android."));
    eq("dateLabel 2026-12-26 → 요일 포함", "2026-12-26 (토)", DateTimeInput.dateLabel("2026-12-26"));
    eq("dateLabel 2026-12-27 → 일요일", "2026-12-27 (일)", DateTimeInput.dateLabel("2026-12-27"));
    eq("dateLabel LocalDate", "2026-12-25 (금)", DateTimeInput.dateLabel(LocalDate.of(2026, 12, 25)));
    eq("weekdayKo null 안전", "", DateTimeInput.weekdayKo(null));
    eq("parseDate ISO", LocalDate.of(2026, 12, 26), DateTimeInput.parseDate("2026-12-26"));
    eq("parseDate 피커 표시(요일 꼬리) 허용", LocalDate.of(2026, 12, 26), DateTimeInput.parseDate("2026-12-26 (토)"));
    eq("parseDate 점·슬래시·공백 허용", LocalDate.of(2026, 12, 26), DateTimeInput.parseDate(" 2026.12.26 "));
    eq("parseDate 2026/12/26", LocalDate.of(2026, 12, 26), DateTimeInput.parseDate("2026/12/26"));
    ok("parseDate 잘못된 값(null·빈 값·2월 30일·글자·닫히지 않은 괄호) → null",
        DateTimeInput.parseDate(null) == null && DateTimeInput.parseDate("   ") == null
            && DateTimeInput.parseDate("2026-02-30") == null && DateTimeInput.parseDate("abc") == null
            && DateTimeInput.parseDate("2026-12-26 (토") == null);
    ok("parseDate 잘못된 값 2: 월 13·일 32·뒤 공백 있는 정상 값", DateTimeInput.parseDate("2026-13-01") == null
        && DateTimeInput.parseDate("2026-12-32") == null && DateTimeInput.parseDate("2026-12-26   ").equals(LocalDate.of(2026, 12, 26)));
    eq("normalizeDate 피커 표시 → ISO", "2026-12-26", DateTimeInput.normalizeDate("2026-12-26 (토)"));
    ok("normalizeDate 잘못된 값 → null", DateTimeInput.normalizeDate("nope") == null && DateTimeInput.normalizeDate(null) == null);
    LocalDate fb = LocalDate.of(2026, 1, 15);
    eq("dateOr: 잘못된 값이면 fallback", fb, DateTimeInput.dateOr("", fb));
    eq("dateOr: 유효하면 그 날짜", LocalDate.of(2026, 12, 26), DateTimeInput.dateOr("2026-12-26 (토)", fb));
    eq("dateOr: fallback null이면 오늘", LocalDate.now(), DateTimeInput.dateOr("bad", null));
    eq("formatDate DatePicker 결과 → ISO", "2026-12-26", DateTimeInput.formatDate(2026, 12, 26));
    eq("formatDate 윤년 2/29", "2028-02-29", DateTimeInput.formatDate(2028, 2, 29));
    ok("formatDate 잘못된 날짜 → null", DateTimeInput.formatDate(2026, 2, 29) == null
        && DateTimeInput.formatDate(2026, 0, 1) == null && DateTimeInput.formatDate(2026, 13, 1) == null);

    eq("parseTime 09:00", 540, DateTimeInput.parseTime("09:00"));
    eq("parseTime 18:00", 1080, DateTimeInput.parseTime("18:00"));
    ok("parseTime 직접 입력 형식(9·0900·9시·9시 30분·24:00)",
        DateTimeInput.parseTime("9") == 540 && DateTimeInput.parseTime("0900") == 540
            && DateTimeInput.parseTime("9시") == 540 && DateTimeInput.parseTime("9시 30분") == 570
            && DateTimeInput.parseTime("24:00") == 0 && DateTimeInput.parseTime("23:59") == 1439);
    ok("parseTime 잘못된 값 → -1", DateTimeInput.parseTime(null) == -1 && DateTimeInput.parseTime("") == -1
        && DateTimeInput.parseTime("25:00") == -1 && DateTimeInput.parseTime("09:60") == -1
        && DateTimeInput.parseTime("abc") == -1 && DateTimeInput.parseTime("12345") == -1);
    eq("timeLabel 540", "09:00", DateTimeInput.timeLabel(540));
    eq("timeLabel 0", "00:00", DateTimeInput.timeLabel(0));
    eq("timeLabel 1439", "23:59", DateTimeInput.timeLabel(1439));
    eq("timeLabel 하루 정규화 1500 → 01:00", "01:00", DateTimeInput.timeLabel(1500));
    eq("timeLabel 음수 정규화 -60 → 23:00", "23:00", DateTimeInput.timeLabel(-60));
    eq("timeOr 잘못된 값 → 기본 시작 09:00", 540, DateTimeInput.timeOr("bad", DateTimeInput.DEFAULT_START_MIN));
    eq("timeOr 잘못된 값 → 기본 종료 15:00", 900, DateTimeInput.timeOr("", DateTimeInput.DEFAULT_END_MIN));
    eq("timeOr 유효한 값 우선", 1080, DateTimeInput.timeOr("18:00", DateTimeInput.DEFAULT_START_MIN));
    eq("timeOrLabel 잘못된 값 → 09:00", "09:00", DateTimeInput.timeOrLabel("??", DateTimeInput.DEFAULT_START_MIN));
    eq("formatTime 09:00", "09:00", DateTimeInput.formatTime(9, 0));
    eq("formatTime 18:30", "18:30", DateTimeInput.formatTime(18, 30));
    ok("formatTime 범위 밖 → null", DateTimeInput.formatTime(24, 0) == null && DateTimeInput.formatTime(0, 60) == null
        && DateTimeInput.formatTime(-1, 0) == null);
    eq("hourOf/minuteOf 18:30", "18/30", DateTimeInput.hourOf("18:30") + "/" + DateTimeInput.minuteOf("18:30"));
    ok("hourOf/minuteOf 잘못된 값 → -1", DateTimeInput.hourOf("bad") == -1 && DateTimeInput.minuteOf("bad") == -1);
    eq("minutesOf 18:30", 1110, DateTimeInput.minutesOf(18, 30));
    eq("minutesOf 잘못된 값 → -1", -1, DateTimeInput.minutesOf(24, 0));
    eq("피커 왕복: formatTime → parseTime", 1110, DateTimeInput.parseTime(DateTimeInput.formatTime(18, 30)));
    eq("피커 왕복: dateLabel → parseDate", LocalDate.of(2026, 12, 26), DateTimeInput.parseDate(DateTimeInput.dateLabel("2026-12-26")));

    // ---- [2] 버튼형 피커 필드 소스 계약 — 남은 직접 입력 0건
    // v0.2.3: 플랫폼 DatePickerDialog·TimePickerDialog를 완전히 걷어내고 앱이 직접 그리는 커스텀 피커로 바꿨다.
    ok("MainActivity: 플랫폼 DatePickerDialog·TimePickerDialog·AppTheme_Picker 사용 0건(커스텀 피커로 교체)", !mainSrc.contains("DatePickerDialog")
        && !mainSrc.contains("TimePickerDialog") && !mainSrc.contains("AppTheme_Picker"));
    ok("커스텀 시간 피커: NumberPicker 시(0~23)·분(0~59) 두 개 · 두 자리 포맷터 · 순환 스크롤 · 키보드 직접 입력(FOCUS_AFTER_DESCENDANTS) · v0.2.7 연도·월 휠(wheelNumberPicker)",
        countOccurrences(mainSrc, "new NumberPicker(Views.clampedContext(this, FontScale.CONTROL_MAX))") == 2 && countOccurrences(mainSrc, "timeNumberPicker(") == 3
            && mainSrc.contains("timeNumberPicker(0, 23, current / 60, \"시\")") && mainSrc.contains("timeNumberPicker(0, 59, current % 60, \"분\")")
            && mainSrc.contains("picker.setFormatter(v -> String.format(Locale.ROOT, \"%02d\", v));")
            && mainSrc.contains("picker.setWrapSelectorWheel(true);")
            && mainSrc.contains("picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);")
            && mainSrc.contains("private NumberPicker wheelNumberPicker(int min, int max, int value, final String suffix)")
            && mainSrc.contains("picker.setFormatter(v -> v + suffix);"));
    ok("커스텀 달력: 앱이 직접 그린 월간 격자 · < > 달 이동 · 일~토 요일 · 오늘/선택/공휴일 표시 · [오늘] 버튼 · 하단 [취소]/[확인]",
        mainSrc.contains("CalendarGrid.build(shown[0], shown[1], LocalDate.now(), null, null)") && mainSrc.contains("minusMonths(1)")
            && mainSrc.contains("plusMonths(1)") && mainSrc.contains("WEEKDAY_KO[i]") && mainSrc.contains("CalendarGrid.dateTone(cell)")
            && mainSrc.contains("cell.today") && mainSrc.contains("smallButton(\"오늘\", false,"));
    ok("DateTimeInput 직접 입력(type DATETIME) 필드 0건 — 모든 날짜·시간 칸이 피커 버튼", !mainSrc.contains("TYPE_CLASS_DATETIME")
        && !mainSrc.contains("TYPE_DATETIME_VARIATION_DATE") && !mainSrc.contains("TYPE_DATETIME_VARIATION_TIME"));
    eq("datePickerField 호출 6곳(복사 날짜·요일 반복 기준 날짜·근무 편집 날짜·근무 복제 날짜·v0.3.2 반복 패턴 시작일·종료일)", 6, countOccurrences(mainSrc, "datePickerField(") - 1);
    eq("timePickerField 호출 10곳(근무 시작·종료, 템플릿 시작·종료, 문서 확인 창 시작·종료, 정직원 기본 출근·퇴근, v0.3.2 반복 패턴 출근·퇴근)", 10, countOccurrences(mainSrc, "timePickerField(") - 1);
    ok("피커 필드: 버튼형·달력/시계 아이콘·앱 팔레트(op_choice_fill·op_choice_stroke·op_text)·리플",
        mainSrc.contains("private Button pickerField(int iconRes)") && mainSrc.contains("R.drawable.op_ic_calendar")
            && mainSrc.contains("R.drawable.op_ic_timer") && mainSrc.contains("Views.rounded(this, ink(R.color.op_choice_fill), 12)")
            && mainSrc.contains("bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke))")
            && mainSrc.contains("new RippleDrawable") && mainSrc.contains("b.setTextColor(ink(R.color.op_text))"));
    ok("날짜 필드 표시=요일 포함 라벨·저장값=ISO 태그, 시간 필드=HH:MM 태그",
        mainSrc.contains("private void setDatePickerValue(TextView f, String iso)") && mainSrc.contains("f.setTag(norm);")
            && mainSrc.contains("String label = DateTimeInput.dateLabel(norm);") && mainSrc.contains("f.setText(label);")
            && mainSrc.contains("private void setTimePickerValue(TextView f, int minutes)") && mainSrc.contains("f.setTag(label);")
            && mainSrc.contains("static String pickerDateValue(TextView f)") && mainSrc.contains("static String pickerTimeValue(TextView f)"));
    ok("피커 초기값: 잘못되면 오늘(dateOr) · 시간은 timeOr(fallback) · 결과는 formatDate/minutesOf로 저장 형식 반영",
        mainSrc.contains("DateTimeInput.dateOr(pickerDateValue(field), LocalDate.now())")
            && mainSrc.contains("String iso = DateTimeInput.formatDate(y, m, d);") && mainSrc.contains("setDatePickerValue(field, iso);")
            && mainSrc.contains("DateTimeInput.minutesOf(hourOfDay, minute)") && mainSrc.contains("DateTimeInput.timeOr(rawTime, fallbackMinutes)"));
    ok("근무 편집 날짜를 바꿔도 다른 입력값 보존 — 날짜 피커는 필드 값만 바꾸고 편집 창을 다시 열지 않음",
        mainSrc.contains("if (iso != null) setDatePickerValue(field, iso);")
            && !mainSrc.substring(mainSrc.indexOf("private void openDatePicker(final Button field)"), mainSrc.indexOf("private void openTimePicker(final Button field)")).contains("openShiftEditor("));
    ok("근무 편집: 시작·종료·날짜 피커를 기존 값으로 초기화 · 휴게 도우미 연결 유지", mainSrc.contains("attachBreakHelper(content, startEdit, endEdit, breakEdit)")
        && mainSrc.contains("draft != null ? draft.getString(\"start\", \"09:00\")") && mainSrc.contains("draft != null ? draft.getString(\"end\", \"15:00\")")
        && mainSrc.contains("draft != null ? draft.getString(\"date\", defaultDate) : defaultDate"));
    ok("복사 다이얼로그 빠른 칩도 날짜 버튼 값을 바꾼다", mainSrc.contains("setDatePickerValue(dateEdit, source.plusDays(off).toString())"));
    ok("피커 수명: 한 번에 하나·다른 다이얼로그/테마 전환/종료 때 닫기",
        mainSrc.contains("private Dialog pickerDialog;") && mainSrc.contains("private void dismissPicker()")
        && mainSrc.contains("d.dismiss();") && mainSrc.contains("pickerDialog = dlg;")
        && mainSrc.contains("if (pickerDialog == dlg) pickerDialog = null;")
        && countOccurrences(mainSrc, "dismissPicker();") >= 4);

    // ---- [3] 전 화면 [수정] 버튼 — 어디서든 잘못 입력한 날짜·시간 고치기
    ok("날짜 상세: 근무 줄 [수정] 강조 버튼 → openShiftEditor", mainSrc.contains("Button edit = smallButton(\"수정\", true, () -> {\n          dialog.dismiss();\n          openShiftEditor(s, s.date);\n        });"));
    ok("검색 결과(ShiftSearch): 결과 줄에 [수정] 버튼 → 바로 근무 편집(기존 줄 탭 상세는 유지)",
        mainSrc.contains("Button editHit = smallButton(\"수정\", true, () -> openShiftEditor(hit.shift, hit.shift.date));")
            && mainSrc.contains("row.setOnClickListener(v -> showDayDialog(hit.date));"));
    ok("주별 주휴수당(WeeklyAudit): 주차별 눈에 띄는 [이 주 근무 수정] 버튼 + 주차 줄 탭(달력 주별 칩은 v0.1.3에서 제거)",
        mainSrc.contains("smallButton(\"이 주 근무 수정\", false, () -> showWeekShiftsDialog(w.index, w.start, w.end))")
            && mainSrc.contains("w.anyShift ? () -> showWeekShiftsDialog(w.index, w.start, w.end) : null")
            && mainSrc.contains("private void showWeekShiftsDialog(final int weekIndex, final LocalDate start, final LocalDate endInclusive)"));
    ok("주별 상세 창: 그 주의 근무마다 [수정](openShiftEditor)·[삭제] 버튼",
        mainSrc.contains("Button edit = smallButton(\"수정\", true, () -> openShiftEditor(s, s.date));")
            && mainSrc.contains("row.addView(smallButton(\"삭제\", false, () -> confirmDeleteShift(s)));")
            && mainSrc.contains("showFormDialog(weekIndex + \"주차 근무\", content, \"닫기\""));
    ok("템플릿 목록: [수정] 버튼 → 기존 값으로 템플릿 수정 창 · 저장 시 실제 갱신",
        mainSrc.contains("Button tplEdit = smallButton(\"수정\", true, () -> openTemplateEditor(t));")
            && mainSrc.contains("private void openTemplateEditor(final ShiftTemplate existing)")
            && mainSrc.contains("existing.name = name;") && mainSrc.contains("existing.workplaceId = wid[0];")
            && mainSrc.contains("existing.startMin = st;") && mainSrc.contains("existing.endMin = en;")
            && mainSrc.contains("existing.breakMinutes = br;"));
    ok("근무지 목록 [수정] 강조 · 근무지 수정 저장 라벨", mainSrc.contains("Button edit = smallButton(\"수정\", true, () -> openWorkplaceEditor(w));"));
    ok("수정 창 저장 버튼 라벨: 근무·템플릿·근무지 모두 '수정 저장'",
        mainSrc.contains("existing == null ? \"추가\" : \"수정 저장\"") && mainSrc.contains("existing == null ? \"근무 추가\" : \"근무 수정\"")
            && mainSrc.contains("existing == null ? \"템플릿 추가\" : \"템플릿 수정\"")
            && mainSrc.contains("isNew ? \"근무지 추가\" : \"근무지 수정\", content, isNew ? \"추가\" : \"수정 저장\""));
    ok("템플릿 수정 창 재그리기: 기존 템플릿 유지 · 추가 창 재그리기 메서드 참조 유지",
        mainSrc.contains("activeDialogRebuilder = () -> openTemplateEditor(existing);") && mainSrc.contains("activeDialogRebuilder = this::openTemplateEditor;"));
    ok("휴무(결근) 표시는 근무 수정 창의 결근 토글, 주휴 제외는 근무지 수정 창 — 별도 누락 화면 없음",
        mainSrc.contains("Views.toggleRow(content, \"결근\"") && mainSrc.contains("Views.toggleRow(hourlySection, \"주휴수당 적용\""));

    // ---- [4] 피커 스타일 정리·대비 — v0.2.3: 플랫폼 피커 스타일을 지우고 커스텀 피커·폼 상자가 앱 팔레트를 따른다
    ok("styles.xml(라이트·야간): 플랫폼 피커 스타일(AppTheme.Picker·DatePicker·TimePicker) 제거 · 다이얼로그 불투명 배경·앱 팔레트 유지",
        !styles.contains("AppTheme.Picker") && !nightStyles.contains("AppTheme.Picker")
            && !styles.contains("datePickerMode") && !nightStyles.contains("datePickerMode")
            && styles.contains("android:windowBackground\">@drawable/op_dialog_background</item>")
            && styles.contains("android:textColorPrimary\">@color/op_text</item>")
            && nightStyles.contains("android:windowBackground\">@drawable/op_dialog_background</item>")
            && nightStyles.contains("android:colorAccent\">@color/op_primary</item>"));
    Map<String, Integer> lc = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dc = colorMap(read("res/values-night/colors.xml"));
    ok("피커 버튼 대비: op_text/op_choice_fill ≥ 4.5, op_choice_stroke/op_choice_fill ≥ 3 (라이트·다크)",
        Palette.contrastRatio(lc.get("op_text"), lc.get("op_choice_fill")) >= 4.5
            && Palette.contrastRatio(dc.get("op_text"), dc.get("op_choice_fill")) >= 4.5
            && Palette.contrastRatio(lc.get("op_choice_stroke"), lc.get("op_choice_fill")) >= 3.0
            && Palette.contrastRatio(dc.get("op_choice_stroke"), dc.get("op_choice_fill")) >= 3.0);

    // ---- [5] 버전·문서·테스트 실행기
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("run-tests.sh: DateTimeInput.java 컴파일 포함", read("tests/run-tests.sh").contains("DateTimeInput.java"));
    ok("CHANGELOG v0.1.2 · docs/releases/v0.1.2.md · 이전 v0.1.1 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.2") && read("CHANGELOG.md").contains("## v0.1.1")
            && read("docs/releases/v0.1.2.md").contains("versionCode 12") && read("docs/releases/v0.1.2.md").contains("PayCal-0.1.2.apk")
            && read("docs/releases/v0.1.2.md").contains("DateTimeInput") && read("docs/releases/v0.1.2.md").contains("DatePickerDialog")
            && read("docs/releases/v0.1.2.md").contains("TimePickerDialog") && read("docs/releases/v0.1.2.md").contains("수정 저장"));
    String[] readmes12 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all12 = true, links12 = true, shape12 = true;
    int hc12 = -1;
    for (int i = 0; i < readmes12.length; i++) {
      String body = read(readmes12[i]);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !Pattern.compile("(?m)^## .*v0\\.1\\.3").matcher(body).find()
          || !body.contains("DateTimeInput") || !body.contains("DatePickerDialog") || !body.contains("TimePickerDialog")) all12 = false;
      int hc = countOccurrences(body, "\n## ");
      if (hc12 < 0) hc12 = hc;
      else if (hc != hc12) shape12 = false;
      for (String other : readmes12) if (!readmes12[i].equals(other) && !body.contains("](" + other + ")")) links12 = false;
    }
    ok("6개 언어 README: v0.1.6 절·versionCode 32·PayCal-0.1.6.apk·릴리스 노트·DateTimeInput·달력/스피너 안내", all12);
    ok("6개 언어 README: 상호 전환 링크(각 5개)·같은 ## 절 구조(" + hc12 + "개)", links12 && shape12 && hc12 >= 17);
    ok("README.md v0.1.2 절: 버튼형 달력·시간 스피너·[수정] 버튼·수정 저장·실기기 미검증 안내",
        read("README.md").contains("v0.1.2 새 기능") && read("README.md").contains("DatePickerDialog") && read("README.md").contains("TimePickerDialog")
            && read("README.md").contains("수정 저장") && read("README.md").contains("이 주 근무 수정") && read("README.md").contains("실기기 미검증"));
    ok("README.md: 6개 언어 전환 링크 줄·Tesseract/Gemini(v0.1.1) 유지",
        read("README.md").contains("한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)")
            && read("README.md").contains("Tesseract") && read("README.md").contains("Gemini"));
  }

  // ---------------------------------------------------------------- U. v0.1.3 one-screen calendar redesign, 4 tabs, EXIF rotation, OCR robustness

  private static void v013CalendarRedesignAndAudit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String photoSrc = read("src/dev/warage/paycal/PhotoOrientation.java");
    String localSrc = read("src/dev/warage/paycal/LocalOcr.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String prefsSrc = read("src/dev/warage/paycal/OcrPrefs.java");
    String specSrc = read("src/dev/warage/paycal/OcrSpec.java");
    String manifest = read("AndroidManifest.xml");
    String narrowSrc = read("src/dev/warage/paycal/NarrowLayout.java");

    // ---- [1] PhotoOrientation — EXIF Orientation 1~8 순수 Java 규칙
    ok("PhotoOrientation: 순수 Java(android import 없음)", !photoSrc.isEmpty() && !photoSrc.contains("import android."));
    int[][] rot = {{1,0},{2,0},{3,180},{4,180},{5,90},{6,90},{7,270},{8,270}};
    boolean rotOk = true;
    for (int[] r : rot) if (PhotoOrientation.rotationDegrees(r[0]) != r[1]) rotOk = false;
    ok("PhotoOrientation.rotationDegrees 1~8 (1·2→0, 3·4→180, 5·6→90, 7·8→270)", rotOk
        && PhotoOrientation.rotationDegrees(0) == 0 && PhotoOrientation.rotationDegrees(9) == 0 && PhotoOrientation.rotationDegrees(-5) == 0);
    boolean mirrorOk = true;
    for (int o = 1; o <= 8; o++) {
      boolean expect = o == 2 || o == 4 || o == 5 || o == 7;
      if (PhotoOrientation.mirrorAfterRotation(o) != expect) mirrorOk = false;
    }
    ok("PhotoOrientation.mirrorAfterRotation: 2·4·5·7만 뒤집기, 잘못된 값은 1(정상)로", mirrorOk
        && !PhotoOrientation.mirrorAfterRotation(1) && !PhotoOrientation.mirrorAfterRotation(6) && !PhotoOrientation.mirrorAfterRotation(99));
    ok("PhotoOrientation.normalize: 0·9·음수 → 1, 1~8 그대로", PhotoOrientation.normalize(0) == 1
        && PhotoOrientation.normalize(9) == 1 && PhotoOrientation.normalize(-3) == 1 && PhotoOrientation.normalize(6) == 6);
    ok("PhotoOrientation.swapsAxes: 5·6·7·8만 가로세로 교환 · needsTransform은 1만 false", PhotoOrientation.swapsAxes(5)
        && PhotoOrientation.swapsAxes(6) && PhotoOrientation.swapsAxes(7) && PhotoOrientation.swapsAxes(8)
        && !PhotoOrientation.swapsAxes(1) && !PhotoOrientation.swapsAxes(3) && !PhotoOrientation.swapsAxes(4)
        && PhotoOrientation.needsTransform(2) && PhotoOrientation.needsTransform(6) && !PhotoOrientation.needsTransform(1)
        && !PhotoOrientation.needsTransform(0));
    eq("uprightWidth 4000x3000 · orientation 6 → 3000", 3000, PhotoOrientation.uprightWidth(6, 4000, 3000));
    eq("uprightHeight 4000x3000 · orientation 6 → 4000", 4000, PhotoOrientation.uprightHeight(6, 4000, 3000));
    eq("uprightWidth 4000x3000 · orientation 1 → 4000(그대로)", 4000, PhotoOrientation.uprightWidth(1, 4000, 3000));
    eq("uprightHeight 4000x3000 · orientation 8 → 4000", 4000, PhotoOrientation.uprightHeight(8, 4000, 3000));

    // ---- [2] 탭 구조 4탭 (캘린더 · 급여·통계 · 스캔 · 설정) + 새 아이콘
    ok("MainActivity: TAB_SCAN=\"scan\" · TABS 4개 · 라벨 캘린더/급여·통계/스캔/설정 · 아이콘 op_ic_photo",
        mainSrc.contains("private static final String TAB_SCAN = \"scan\";")
            && mainSrc.contains("TABS = {TAB_CALENDAR, TAB_PAY, TAB_SCAN, TAB_SETTINGS}")
            && mainSrc.contains("TAB_LABELS = {\"캘린더\", \"급여·통계\", \"스캔\", \"설정\"}")
            && mainSrc.contains("R.drawable.op_ic_calendar, R.drawable.op_ic_payments, R.drawable.op_ic_photo, R.drawable.op_ic_settings"));
    ok("res/drawable/op_ic_photo.xml 존재(Material 'image' 벡터)·기존 5종 런처 아이콘 체계 유지", new File("res/drawable/op_ic_photo.xml").isFile()
        && read("res/drawable/op_ic_photo.xml").contains("<vector") && read("res/drawable/op_ic_photo.xml").contains("M21 19V5c0-1.1")
        && IconChoice.options().size() == 5 && IconChoice.aliasClassNames().size() == 5);
    ok("normalizeTab: pay·scan·settings 허용, 그 밖은 calendar", mainSrc.contains("if (TAB_PAY.equals(value) || TAB_SCAN.equals(value) || TAB_SETTINGS.equals(value)) return value;"));
    eq("NarrowLayout.tabCellWidthDp 360dp: 4탭 균등 78dp", 78f, NarrowLayout.tabCellWidthDp(360));
    ok("bottomNav: TABS.length·TAB_LABELS·TAB_ICONS로 4탭 렌더(기존 캡슐 지표 유지)", mainSrc.contains("LiquidGlassDrawable.capsule(this, lastRenderedTabIndex, TABS.length)")
        && mainSrc.contains("for (int i = 0; i < TABS.length; i++)") && !narrowSrc.contains("split into 3 equal cells"));

    // ---- [3] 메인(달력) 탭 = 한 화면에 딱 달력만
    ok("달력 탭 전용 페이지(calendarPage)·스크롤 없이 화면 높이·하단 독 자리만 비움 · 달력 탭만 footer 없음",
        mainSrc.contains("private LinearLayout calendarPage()") && mainSrc.contains("dp(Views.NAV_BAR_HEIGHT_DP + Views.NAV_BAR_MARGIN_DP + 8)")
        && mainSrc.contains("LinearLayout page = TAB_CALENDAR.equals(tab) ? calendarPage() : Views.page(this);")
        && mainSrc.contains("if (!TAB_CALENDAR.equals(tab)) footer(page);"));
    ok("v0.2.5 초슬림 상단 바(calendarTopBar): FrameLayout 가운데 정렬 제목 「2026년 12월 ▾」·< > 달 이동·오늘 · 브랜드 카드 없음",
        mainSrc.contains("if (TAB_CALENDAR.equals(tab)) return calendarTopBar();")
        && mainSrc.contains("private View calendarTopBar()") && mainSrc.contains("slimIconButton(R.drawable.op_ic_chevron_left, \"이전 달\", () -> shiftMonth(-1))")
        && mainSrc.contains("slimIconButton(R.drawable.op_ic_chevron_right, \"다음 달\", () -> shiftMonth(1))")
        && mainSrc.contains("calendarPill(\"오늘\", viewingToday)") && mainSrc.contains("private void goToToday()")
        && mainSrc.contains("FrameLayout bar = new FrameLayout(this);")
        && mainSrc.contains("titleLp.gravity = Gravity.CENTER;")
        && mainSrc.contains("calendarMonthTitleButton()") && mainSrc.contains("pill.setOnClickListener(v -> openMonthPicker());")
        && mainSrc.contains("private ImageButton slimIconButton(int res, String desc, Runnable action)") && mainSrc.contains("b.setContentDescription(desc);")
        && mainSrc.contains("b.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));")
        && !mainSrc.substring(mainSrc.indexOf("private View calendarTopBar()"), mainSrc.indexOf("private ImageButton slimIconButton")).contains("근무시간 · 시급 · 주휴수당 캘린더"));
    int calAt = mainSrc.indexOf("private void buildCalendarPage(LinearLayout page)");
    int calEnd = mainSrc.indexOf("/** v0.2.6: 급여 모드 필터 값 정리", calAt);
    String calSrc = calAt < 0 || calEnd < 0 ? "" : mainSrc.substring(calAt, calEnd);
    ok("v0.2.7 buildCalendarPage: 요약 줄([+ 근무 추가] 요약 [테마]) + 달력 격자만 — 카드·주별 칩·빠른 등록·타이머·안내 배너 제거",
        !calSrc.isEmpty() && calSrc.contains("monthSummaryLine(monthResult)") && calSrc.contains("buildCalendarGrid(page, today, monthResult, shownWorkplaces, shownShifts);")
        && calSrc.contains("slimIconButton(R.drawable.op_ic_add, \"근무 추가\", this::onCalendarAddClick)")
        && calSrc.contains("line.setSingleLine(true);") && calSrc.contains("line.setEllipsize(TextUtils.TruncateAt.END);")
        && !calSrc.contains("Views.card(") && !calSrc.contains("weekChip") && !calSrc.contains("buildTimerStrip")
        && !calSrc.contains("buildTemplateQuickRow") && !calSrc.contains("buildMonthSummary") && !calSrc.contains("Views.callout")
        && !calSrc.contains("addGoalProgress"));
    ok("v0.2.5 달력 위 한 줄 요약: CalendarSummary.line — 빈 달 '1월 · 등록된 근무 없음' · 근무 달 '12월 예상 1,240,000원 · 근무 12일' · 한 줄 말줄임·접근성 설명",
        mainSrc.contains("private String monthSummaryLine(PayCalculator.Result r)") && mainSrc.contains("CalendarSummary.line(month, r.net, r.workedDays, r.shiftCount)")
        && CalendarSummary.line(1, 0L, 0, 0).equals("1월 · 등록된 근무 없음")
        && CalendarSummary.line(12, 1_240_000L, 12, 12).equals("12월 예상 1,240,000원 · 근무 12일")
        && mainSrc.contains("line.setSingleLine(true);") && mainSrc.contains("line.setEllipsize(TextUtils.TruncateAt.END);")
        && mainSrc.contains("line.setContentDescription(summary);"));
    ok("달력 격자: 남은 높이를 weight로 채움(주 행 0dp·weight 1, 칸 -1 높이) · 태블릿 가로 720dp 가운데 정렬",
        mainSrc.contains("LinearLayout.LayoutParams holderLp = new LinearLayout.LayoutParams(-1, 0, 1f);")
        && mainSrc.contains("holder.addView(card, new FrameLayout.LayoutParams(gridW, -1, Gravity.CENTER_HORIZONTAL));")
        && mainSrc.contains("row.addView(buildDayCell(cell, fit, maxChips), new LinearLayout.LayoutParams(0, -1, 1f));")
        && mainSrc.contains("card.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));")
        && mainSrc.contains("Math.min(dp(720), getResources().getDisplayMetrics().widthPixels - dp(2 * NarrowLayout.pageSideDp(widthDp)))"));
    ok("달력 칸: 공휴일·근무지 색 막대 칩·하루 예상 급여 유지 · 선택한 날짜 2dp 테두리·선택 배경 · 회전에도 선택 유지",
        mainSrc.contains("if (selected) bg.setStroke(Math.max(2, dp(2)), ink(R.color.op_primary));")
        && mainSrc.contains("} else if (selected) {\n      bg.setColor(ink(R.color.op_choice_fill));")
        && mainSrc.contains("final boolean selected = cell.inMonth && cell.date.toString().equals(selectedDate);")
        && mainSrc.contains("selectedDate = cell.date.toString();\n        showDayDialog(cell.date);\n        render();")
        && mainSrc.contains("(selected ? \", 선택됨\" : \"\")")
        && mainSrc.contains("out.putString(\"selectedDate\", selectedDate == null ? \"\" : selectedDate);")
        && mainSrc.contains("selectedDate = state.getString(\"selectedDate\", \"\");")
        && mainSrc.contains("private View buildDayCell(final CalendarGrid.Cell cell, NarrowLayout.CalendarCellFit fit, int maxChips)"));
    ok("날짜 탭 → 불투명 날짜 상세(수정·삭제·추가·템플릿·요일 반복·지난주 복사), 길게 누르기 빠른 복사 유지",
        mainSrc.contains("cellBox.setOnLongClickListener(v -> {\n        openQuickCopyDialog(cell.date);")
        && mainSrc.contains("Views.button(buttons, \"요일 반복 등록 (월~금 등)\", () -> {\n      dialog.dismiss();\n      openWeeklyRepeatDialog();\n    });")
        && mainSrc.contains("Views.primaryButton(buttons, \"+ 근무 추가\", () -> {")
        && mainSrc.contains("Button edit = smallButton(\"수정\", true, () -> {\n          dialog.dismiss();\n          openShiftEditor(s, s.date);\n        });"));
    ok("onCalendarAddClick: 선택 날짜(다른 달이면 오늘/1일)로 근무 추가 창 · datePickerField 6곳 유지(복제 날짜·v0.3.2 반복 패턴 기간 포함)",
        mainSrc.contains("private void onCalendarAddClick()") && mainSrc.contains("openShiftEditor(null, base.toString());")
        && countOccurrences(mainSrc, "datePickerField(") - 1 == 6);

    // ---- [4] 탭 역할 분리 — 옮긴 항목
    int payAt = mainSrc.indexOf("private void buildPayPage(LinearLayout page)");
    int payEnd = mainSrc.indexOf("private void buildExportCard(LinearLayout page)", payAt);
    String paySrc = payAt < 0 || payEnd < 0 ? "" : mainSrc.substring(payAt, payEnd);
    ok("급여·통계 탭: 정산 요약·급여일 D-day 배지·목표 막대·통계 요약·최근 6개월·검색·항목별 상세·근무지별·주차별 주휴수당",
        paySrc.contains("section(page, \"SUMMARY\", \"정산 요약\"") && paySrc.contains("tag(payday.badgeLabel(), R.color.op_on_primary_container, R.color.op_primary_container)")
        && paySrc.contains("addGoalProgress(sum, GoalProgress.totalGoal(data.workplaces, payFilter)") && paySrc.contains("addStatsSummary(sum, r, payFilter)")
        && paySrc.contains("addRecentMonthsCard(page, payYear, payMonth, startDay, payFilter)") && paySrc.contains("buildShiftSearchSection(page, range[0], range[1]);")
        && paySrc.contains("section(page, \"BREAKDOWN\"") && paySrc.contains("section(page, \"BY WORKPLACE\"") && paySrc.contains("section(page, \"WEEKLY ALLOWANCE\""));
    ok("급여·통계 탭에서 EXPORT · BACKUP 카드 분리(설정 탭으로 이동) — 남은 참조 없음", !paySrc.contains("EXPORT · BACKUP")
        && !paySrc.contains("stagePendingExport(") && !paySrc.contains("CSV 급여명세서 복사"));
    int expAt = mainSrc.indexOf("private void buildExportCard(LinearLayout page)");
    int expEnd = mainSrc.indexOf("private void addRecentMonthsCard", expAt);
    String expSrc = expAt < 0 || expEnd < 0 ? "" : mainSrc.substring(expAt, expEnd);
    ok("설정 탭 내보내기·백업 카드: CSV·정산 내역 텍스트·JSON 백업/복원·SAF 안내 그대로", expSrc.contains("stagePendingExport(\"csv\"")
        && expSrc.contains("stagePendingExport(\"json\"") && expSrc.contains("CSV 급여명세서 복사") && expSrc.contains("JSON 백업 파일에서 복원")
        && expSrc.contains("Views.callout(ex, Views.Tone.SUCCESS, \"파일로 저장했습니다\", exportNotice);") && expSrc.contains("PayStore.backupFileName(LocalDateTime.now())"));
    int scanAt = mainSrc.indexOf("private void buildScanPage(LinearLayout page)");
    int scanEnd = mainSrc.indexOf("private void buildSettingsPage(LinearLayout page)", scanAt);
    String scanSrc = scanAt < 0 || scanEnd < 0 ? "" : mainSrc.substring(scanAt, scanEnd);
    ok("스캔 탭: buildScanPage → buildScanCard(사진 촬영·선택, OCR 버튼, 붙여넣기·공유 글자 자동 기입)",
        scanSrc.contains("section(page, \"SCAN\"") && scanSrc.contains("buildScanCard(page);")
        && mainSrc.contains("} else if (TAB_SCAN.equals(tab)) {\n      buildScanPage(page);"));
    int setAt = mainSrc.indexOf("private void buildSettingsPage(LinearLayout page)");
    int setEnd = mainSrc.indexOf("private void buildAppInfoCard(LinearLayout page)", setAt);
    String setSrc = setAt < 0 || setEnd < 0 ? "" : mainSrc.substring(setAt, setEnd);
    ok("설정 탭: 근무지·템플릿·빠른 출퇴근·내보내기/백업·OCR(Gemini 키)·테마·글래스·아이콘·업데이트·앱 정보 — 스캔 카드 없음",
        setSrc.contains("buildWorkplacesCard(page);") && setSrc.contains("buildTemplatesCard(page);") && setSrc.contains("buildQuickClockCard(page);")
        && setSrc.contains("section(page, \"EXPORT · BACKUP\"") && setSrc.contains("buildExportCard(page);") && setSrc.contains("section(page, \"OCR\", \"사진 글자 읽기 · OCR\"")
        && setSrc.contains("buildOcrCard(page);") && setSrc.contains("buildThemeCard(page);") && setSrc.contains("buildGlassCard(page);")
        && setSrc.contains("buildIconCard(page);") && setSrc.contains("buildUpdateCard(page);") && setSrc.contains("section(page, \"ABOUT\", \"앱 정보\"")
        && setSrc.contains("buildAppInfoCard(page);") && !setSrc.contains("buildScanCard(page)") && !setSrc.contains("DOCUMENT SCAN"));
    ok("공유 받은 글자·복사 감지 배너는 스캔 탭으로 라우팅",
        mainSrc.contains("boolean clipChanged = refreshClipboardDoc();")
            && mainSrc.contains("if (dayRolled || (clipChanged && TAB_SCAN.equals(tab))) render();")
            && mainSrc.contains("pendingSharedText = null;\n    // v0.1.3: 공유받은 글자 자동 기입은 스캔 탭에서 연다.\n    tab = TAB_SCAN;"));
    ok("탭별 옛 참조 정리: 템플릿 안내·키 안내·반복 등록 안내가 새 탭 이름을 가리킴",
        mainSrc.contains("날짜를 눌러 연 날짜 상세에서 템플릿을 누르면 그 날 근무로 바로 추가됩니다.") && mainSrc.contains("[설정] 탭의 OCR 카드에서 본인 Gemini API 키를 저장하면")
        && mainSrc.contains("toast(\"먼저 [설정] 탭에서 근무 템플릿을 추가해 주세요\");"));

    // ---- [5] 사진 EXIF 회전 + OOM 방어
    ok("MainActivity: decodeScanBitmap — EXIF Orientation 읽어 픽셀 회전·반전(ExifInterface·PhotoOrientation·Matrix) · 1600px 샘플링",
        mainSrc.contains("private Bitmap decodeScanBitmap(byte[] bytes) throws java.io.IOException")
        && mainSrc.contains("private static int readExifOrientation(byte[] bytes)") && mainSrc.contains("android.media.ExifInterface")
        && mainSrc.contains("PhotoOrientation.normalize(") && mainSrc.contains("PhotoOrientation.rotationDegrees(o)")
        && mainSrc.contains("PhotoOrientation.mirrorAfterRotation(o)") && mainSrc.contains("m.postRotate(degrees);") && mainSrc.contains("m.postScale(-1, 1);")
        && mainSrc.contains("Bitmap out = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), m, true);")
        && mainSrc.contains("while ((bounds.outWidth / sample) > 1600 || (bounds.outHeight / sample) > 1600) sample *= 2;")
        && mainSrc.contains("Bitmap bm = decodeScanBitmap(bytes);") && mainSrc.contains("return applyExifOrientation(raw, orientation);"));
    ok("OOM 방어: 디코드 재시도(sample *= 2 · 3회)·회전 실패 시 원본 유지·loadScanBitmapFromUri가 OutOfMemoryError를 앱 종료 대신 안내로",
        mainSrc.contains("for (int attempt = 0; attempt < 3; attempt++)") && mainSrc.contains("} catch (OutOfMemoryError oom) {\n        sample *= 2;")
        && mainSrc.contains("} catch (OutOfMemoryError oom) {\n      scanBitmap = null;")
        && mainSrc.contains("사진이 너무 커서 메모리가 부족합니다. 사진을 조금 작게 다시 찍어 보세요\")")
        && mainSrc.contains("} catch (OutOfMemoryError e) {\n      // 회전용 새 비트맵 메모리가 없으면 원본을 그대로 쓴다"));

    // ---- [6] OCR 견고성 — tessdata SHA-256 검증·재복사, Gemini 키 정리·타임아웃·오류 설명
    ok("OcrSpec.traineddataSha256: kor·eng 공식 해시 · 모르는 이름은 빈 문자열",
        OcrSpec.traineddataSha256("kor.traineddata").equals(OcrSpec.TRAINEDDATA_SHA256[0])
        && OcrSpec.traineddataSha256("eng.traineddata").equals(OcrSpec.TRAINEDDATA_SHA256[1])
        && OcrSpec.traineddataSha256("jpn.traineddata").isEmpty() && OcrSpec.traineddataSha256(null).isEmpty()
        && specSrc.contains("public static String traineddataSha256(String name)"));
    ok("LocalOcr: 기존 파일도 SHA-256까지 맞아야 재사용 · 복사 직후 해시 불일치 거부 · 손상 시 다시 복사(복구)",
        localSrc.contains("String expectedSha = OcrSpec.traineddataSha256(name);")
        && localSrc.contains("if (out.isFile() && out.length() == expected && expectedSha.equalsIgnoreCase(sha256Hex(out))) continue;")
        && localSrc.contains("if (!expectedSha.isEmpty() && !expectedSha.equalsIgnoreCase(sha256Hex(tmp))) {")
        && localSrc.contains("SHA-256 불일치") && localSrc.contains("static String sha256Hex(File f)")
        && localSrc.contains("MessageDigest.getInstance(\"SHA-256\")") && localSrc.contains("tmp.renameTo(out)"));
    eq("GeminiOcr.stripKeyNoise: BOM·제로폭·앞뒤 줄바꿈 제거", "abcdefgh12", GeminiOcr.stripKeyNoise("\uFEFF  abc\u200Bdefgh12 \n"));
    ok("GeminiOcr 키 규칙: BOM·제로폭이 섞여 붙여넣어도 정상 키로 통과 · 키 안쪽 실제 공백은 계속 거부",
        GeminiOcr.keyProblem("\uFEFF" + "test-gemini-key-0000abcd" + "\u200B\n") == null
        && GeminiOcr.normalizeKey(" \n" + "test-gemini-key-0000abcd" + " \r\n").equals("test-gemini-key-0000abcd")
        && GeminiOcr.keyProblem("key with space123") != null && GeminiOcr.keyProblem("\uFEFF   \u200B") != null
        && GeminiOcr.normalizeKey(null) == null);
    ok("OcrPrefs.saveGeminiKey: 정규화한 키만 저장(앞뒤 공백·BOM 제거)",
        prefsSrc.contains("GeminiOcr.normalizeKey(key)") && !prefsSrc.contains("key.trim()"));
    ok("GeminiOcr 오류 안내: 401·403·429 서버 설명을 붙이고(키는 redact) · 500은 일반 안내만 · 타임아웃·인터넷 없음 안내",
        GeminiOcr.parseResponse(403, "{\"error\":{\"message\":\"API key expired\"}}").error.contains("API key expired")
        && GeminiOcr.parseResponse(403, "{\"error\":{\"message\":\"API key expired\"}}").error.contains("HTTP 403")
        && GeminiOcr.parseResponse(403, "{\"error\":{\"message\":\"API key expired\"}}").error.contains("설정 OCR 카드에서 키를 다시 확인해 주세요")
        && GeminiOcr.parseResponse(429, "{\"error\":{\"message\":\"Quota exceeded\"}}").error.contains("Quota exceeded")
        && !GeminiOcr.parseResponse(500, "{\"error\":{\"message\":\"internal stack\"}}").error.contains("internal stack")
        && GeminiOcr.parseResponse(401, "{\"error\":{\"message\":\"invalid\"}}").error.contains("설정 OCR 카드")
        && geminiSrc.contains("catch (SocketTimeoutException e)") && geminiSrc.contains("시간 초과되었습니다. 인터넷 연결을 확인하고 잠시 뒤 다시 시도해 주세요")
        && geminiSrc.contains("catch (UnknownHostException e)") && geminiSrc.contains("인터넷에 연결되어 있지 않거나 Gemini 주소를 찾을 수 없습니다")
        && geminiSrc.contains("Gemini 응답이 너무 커서 읽을 수 없습니다"));
    String echoed = GeminiOcr.redact(GeminiOcr.parseResponse(403, "{\"error\":{\"message\":\"key test-gemini-key-0000abcd bad\"}}").error, "test-gemini-key-0000abcd");
    ok("GeminiOcr 403 설명에 서버가 키를 되돌려 보내도 redact로 가림", !echoed.contains("test-gemini-key-0000abcd") && echoed.contains(GeminiOcr.MASK));
    ok("GeminiOcr·LocalOcr·OcrPrefs: Log 없음 · 하드코딩 키 없음 유지", !geminiSrc.contains("android.util.Log") && !localSrc.contains("android.util.Log")
        && !prefsSrc.contains("android.util.Log") && !photoSrc.contains("AIza"));

    // ---- [7] OCR 결과 확인 창 — 시간 피커로 고쳐 템플릿 저장
    int scanConfirmAt = mainSrc.indexOf("private void showScanConfirmDialog(final DocumentParser.Parsed p)");
    int scanConfirmEnd = mainSrc.indexOf("// ================================================================ TAB 3: WORKPLACES · SETTINGS", scanConfirmAt);
    String confirmSrc = scanConfirmAt < 0 || scanConfirmEnd < 0 ? "" : mainSrc.substring(scanConfirmAt, scanConfirmEnd);
    ok("문서 확인 창: 읽은 근무 시간을 버튼형 시간 피커로 초기화(start/end) · 템플릿 저장은 피커 값 사용 · 같은 시각 거부",
        confirmSrc.contains("formLabel(\"근무 시간 (템플릿에 저장 · 누르면 시/분 선택)\")")
        && confirmSrc.contains("timePickerField(p.startMin != null ? DateTimeInput.timeLabel(p.startMin) : \"09:00\", DateTimeInput.DEFAULT_START_MIN)")
        && confirmSrc.contains("timePickerField(p.endMin != null ? DateTimeInput.timeLabel(p.endMin) : \"15:00\", DateTimeInput.DEFAULT_END_MIN)")
        && confirmSrc.contains("int scanSt = parseTimeInput(scanStartEdit.getText().toString());")
        && confirmSrc.contains("int scanEn = parseTimeInput(scanEndEdit.getText().toString());")
        && confirmSrc.contains("if (scanSt == scanEn) {") && confirmSrc.contains("\"문서 \" + scanTimeLabel")
        && confirmSrc.contains("if (scanEn < scanSt) scanEn += 1440;") && !confirmSrc.contains("\"문서 \" + p.timeLabel()"));

    // ---- [8] 버전·문서·릴리스 준비
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
        && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
        && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
        && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("run-tests.sh: PhotoOrientation.java 컴파일 포함 · v0.1.3 테스트 실행", read("tests/run-tests.sh").contains("PhotoOrientation.java"));
    ok("CHANGELOG v0.1.3 · docs/releases/v0.1.3.md · 이전 v0.1.2 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.3") && read("CHANGELOG.md").contains("## v0.1.2")
        && read("docs/releases/v0.1.3.md").contains("versionCode 13") && read("docs/releases/v0.1.3.md").contains("PayCal-0.1.3.apk")
        && read("docs/releases/v0.1.3.md").contains("PhotoOrientation") && read("docs/releases/v0.1.3.md").contains("EXIF")
        && read("docs/releases/v0.1.3.md").contains("한 화면") && read("docs/releases/v0.1.3.md").contains("스캔")
        && read("docs/releases/v0.1.3.md").contains("SHA-256"));
    ok("docs/SOURCES.md: v0.1.3 절(EXIF Orientation·한 화면 달력) 추가", read("docs/SOURCES.md").contains("v0.1.3")
        && read("docs/SOURCES.md").contains("PhotoOrientation") && read("docs/SOURCES.md").contains("EXIF"));
    ok("README.md v0.1.3 절: 한 화면 달력·4탭·EXIF 회전 보정·SHA-256·실기기 미검증 안내",
        read("README.md").contains("v0.1.3 새 기능") && read("README.md").contains("한 화면에 딱 달력만")
        && read("README.md").contains("초슬림") && read("README.md").contains("EXIF") && read("README.md").contains("스캔")
        && read("README.md").contains("실기기 미검증"));
    ok("디자인 규칙 유지: 단색 배경 상수·불투명 다이얼로그·그라데이션 없음(기존 규칙 회귀 없음)",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
        && mainSrc.contains("frame.setBackgroundColor(ink(R.color.op_background));") && mainSrc.contains("LiquidGlassDrawable.dialog(this)"));
    // DateTimeInput 추가 경계(자정 넘김·윤년·같은 시간) — v0.1.2 규칙 재확인
    ok("DateTimeInput 회귀: 22:00→02:00 자정 넘김 왕복·윤년 2/29 라벨·같은 시각(시간 피커 값) 시각 비교",
        DateTimeInput.parseTime("22:00") == 1320 && DateTimeInput.parseTime("02:00") == 120
        && DateTimeInput.parseTime("02:00") < DateTimeInput.parseTime("22:00")
        && DateTimeInput.dateLabel("2028-02-29").equals("2028-02-29 (화)")
        && DateTimeInput.formatDate(2100, 2, 29) == null && DateTimeInput.formatDate(2028, 2, 29).equals("2028-02-29")
        && mainSrc.contains("if (st == en) {\n          // v0.0.3: 시작=종료를 자정 넘김으로 바꾸면 24시간 근무가 돼 버려서 막는다."));
  }

  private static final class MiniPostHttp implements java.io.Closeable {
    final java.net.ServerSocket server;
    volatile String method = "";
    volatile String path = "";
    volatile String keyHeader = null;
    volatile String body = "";
    volatile int status = 200;
    volatile String responseBody = "{}";
    volatile int hits = 0;

    MiniPostHttp() throws IOException {
      server = new java.net.ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1"));
      Thread t = new Thread(new Runnable() {
        @Override public void run() {
          while (!server.isClosed()) {
            java.net.Socket s = null;
            try {
              s = server.accept();
              java.io.InputStream in = s.getInputStream();
              java.io.ByteArrayOutputStream headBuf = new java.io.ByteArrayOutputStream();
              int b;
              int matched = 0;
              byte[] end = {'\r', '\n', '\r', '\n'};
              while ((b = in.read()) >= 0) {
                headBuf.write(b);
                if (b == end[matched]) {
                  matched++;
                  if (matched == 4) break;
                } else {
                  matched = (b == '\r') ? 1 : 0;
                }
              }
              String head = new String(headBuf.toByteArray(), StandardCharsets.UTF_8);
              String[] lines = head.split("\r\n");
              if (lines.length > 0) {
                String[] rl = lines[0].split(" ");
                if (rl.length >= 2) {
                  method = rl[0];
                  path = rl[1];
                }
              }
              int cl = 0;
              for (int i = 1; i < lines.length; i++) {
                int c = lines[i].indexOf(':');
                if (c <= 0) continue;
                String name = lines[i].substring(0, c).trim();
                String val = lines[i].substring(c + 1).trim();
                if (name.equalsIgnoreCase("Content-Length")) {
                  try {
                    cl = Integer.parseInt(val);
                  } catch (NumberFormatException ignored) {
                  }
                }
                if (name.equalsIgnoreCase(GeminiOcr.HEADER_KEY)) keyHeader = val;
              }
              byte[] bb = new byte[cl];
              int off = 0;
              while (off < cl) {
                int n = in.read(bb, off, cl - off);
                if (n < 0) break;
                off += n;
              }
              body = new String(bb, 0, off, StandardCharsets.UTF_8);
              hits++;
              byte[] rb = responseBody.getBytes(StandardCharsets.UTF_8);
              String rh = "HTTP/1.1 " + status + " X\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: "
                  + rb.length + "\r\nConnection: close\r\n\r\n";
              java.io.OutputStream o = s.getOutputStream();
              o.write(rh.getBytes(StandardCharsets.UTF_8));
              o.write(rb);
              o.flush();
            } catch (IOException e) {
              if (server.isClosed()) break;
            } finally {
              if (s != null) try { s.close(); } catch (IOException ignored) {}
            }
          }
        }
      });
      t.setDaemon(true);
      t.start();
    }

    String url(String p) {
      return "http://127.0.0.1:" + server.getLocalPort() + p;
    }

    @Override public void close() {
      try {
        server.close();
      } catch (IOException ignored) {
      }
    }
  }

  private static String sha256File(File f) {
    try (java.io.InputStream in = new java.io.FileInputStream(f)) {
      java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
      StringBuilder sb = new StringBuilder();
      for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  private static void v014HtmlPrefsCalendarDuplicateAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String narrowSrc = read("src/dev/warage/paycal/NarrowLayout.java");
    String plannerSrc = read("src/dev/warage/paycal/ShiftPlanner.java");
    String safeSrc = read("src/dev/warage/paycal/SafePrefs.java");
    String updateSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String ocrPrefsSrc = read("src/dev/warage/paycal/OcrPrefs.java");
    String themeSrc = read("src/dev/warage/paycal/ThemePreference.java");
    String launcherSrc = read("src/dev/warage/paycal/LauncherIcons.java");
    String viewsSrc = read("src/dev/warage/paycal/Views.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater HTML5 빈 주석(<!-->·<!--->)·--!>·CDATA — 문자·바이트 두 경로
    ok("AppUpdater: commentEnd·CDATA_OPEN·htmlSkip 안에 HTML5 빈 주석/--!>/CDATA 규칙",
        updaterSrc.contains("private static int commentEnd(String html, int from)")
            && updaterSrc.contains("if (html.charAt(from) == '>') return from + 1; // <!-->")
            && updaterSrc.contains("return from + 2; // <!--->")
            && updaterSrc.contains("html.indexOf(\"--!>\", from)")
            && updaterSrc.contains("private static final String CDATA_OPEN = \"[CDATA[\";")
            && updaterSrc.contains("commentStart == 1 && dashes <= 1")
            && updaterSrc.contains("b == '!' && dashes >= 2")
            && updaterSrc.contains("mode == 3"));
    String canon = "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.4\">";
    eq("tagFromHtml: HTML5 빈 주석 <!--> 뒤의 canonical", "v0.1.4", AppUpdater.tagFromHtml("<!-->" + canon));
    eq("tagFromHtml: HTML5 빈 주석 <!---> 뒤의 canonical", "v0.1.4", AppUpdater.tagFromHtml("<!--->" + canon));
    eq("tagFromHtml: <!--> 뒤의 본문 링크를 주석으로 삼키지 않는다", "v0.0.1",
        AppUpdater.tagFromHtml("<!--><a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: <!---> 뒤의 본문 링크", "v0.0.2",
        AppUpdater.tagFromHtml("<!---><a href=\"/x/releases/tag/v0.0.2\">x</a>"));
    eq("tagFromHtml: --!> 로 끝나는 주석은 건너뛴다", "v0.0.1",
        AppUpdater.tagFromHtml("<!-- <a href=\"/x/releases/tag/v9.9.9\">x</a> --!><a href=\"/x/releases/tag/v0.0.1\">y</a>"));
    eq("tagFromHtml: --!-> 는 주석 끝이 아니다(뒤의 -->까지 주석)", "v0.0.3",
        AppUpdater.tagFromHtml("<!-- x --!-> <a href=\"/x/releases/tag/v9.9.9\">z</a> --><a href=\"/x/releases/tag/v0.0.3\">y</a>"));
    eq("tagFromHtml: CDATA 구역 안의 링크는 무시", "v0.0.1",
        AppUpdater.tagFromHtml("<![CDATA[<a href=\"/x/releases/tag/v9.9.9\">]]><a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: CDATA 안에 '>'가 있어도 ]]>까지 건너뛴다", "v0.0.1",
        AppUpdater.tagFromHtml("<![CDATA[a > /releases/tag/v9.9.9]]><a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: 대소문자 CDATA(<![cdata[)도 건너뛴다", "v0.0.1",
        AppUpdater.tagFromHtml("<![cdata[<a href=\"/x/releases/tag/v9.9.9\">]]><a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: <![if IE]> 같은 다른 선언은 >에서 끝난다", "v0.0.1",
        AppUpdater.tagFromHtml("<![if IE]><a href=\"/x/releases/tag/v0.0.1\">x</a>"));
    eq("tagFromHtml: 닫히지 않은 CDATA는 문서 끝까지 건너뛴다", null,
        AppUpdater.tagFromHtml("<![CDATA[<a href=\"/x/releases/tag/v9.9.9\">x</a>"));
    eq("tagFromHtml: 닫히지 않은 주석은 문서 끝까지(기존 규칙 유지)", null,
        AppUpdater.tagFromHtml("<!-- <a href=\"/x/releases/tag/v9.9.9\">x</a>"));

    String[] pages = {
        "<!-->" + canon,
        "<!--->" + canon,
        "<!--><a href=\"/x/releases/tag/v0.0.1\">x</a>",
        "<!---><a href=\"/x/releases/tag/v0.0.2\">x</a>",
        "<!--  <a href=\"/x/releases/tag/v9.9.9\"> --><a href=\"/x/releases/tag/v0.0.3\">y</a>",
        "<!-- x --!><a href=\"/x/releases/tag/v0.0.4\">y</a>",
        "<!-- x --!-> <a href=\"/x/releases/tag/v9.9.9\">z</a> --><a href=\"/x/releases/tag/v0.0.5\">y</a>",
        "<!DOCTYPE link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"><a href=\"/x/releases/tag/v0.0.6\">x</a>",
        "<?xml link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\"?><a href=\"/x/releases/tag/v0.0.7\">x</a>",
        "<![CDATA[<a href=\"/x/releases/tag/v9.9.9\">]]><a href=\"/x/releases/tag/v0.0.8\">x</a>",
        "<![CDATA[a > /releases/tag/v9.9.9]]><a href=\"/x/releases/tag/v0.0.9\">x</a>",
        "<![cdata[<a href=\"/x/releases/tag/v9.9.9\">]]><a href=\"/x/releases/tag/v0.1.0\">x</a>",
        "<![if IE]><a href=\"/x/releases/tag/v0.1.1\">x</a>",
        "<!-- /releases/tag/v9.9.9 --><a href=\"/x/releases/tag/v0.1.2\">x</a>",
        "<!DOCTYPE /releases/tag/v9.9.9><a href=\"/x/releases/tag/v0.1.3\">x</a>",
        "<? /releases/tag/v9.9.9 ?><a href=\"/x/releases/tag/v0.1.4\">x</a>",
    };
    String[] expect = {"v0.1.4", "v0.1.4", "v0.0.1", "v0.0.2", "v0.0.3", "v0.0.4", "v0.0.5", "v0.0.6",
        "v0.0.7", "v0.0.8", "v0.0.9", "v0.1.0", "v0.1.1", "v0.1.2", "v0.1.3", "v0.1.4"};
    int htmlBad = 0;
    String htmlWhy = "";
    for (int p = 0; p < pages.length; p++) {
      String viaStr = AppUpdater.tagFromHtml(pages[p]);
      if (!expect[p].equals(viaStr)) { htmlBad++; if (htmlWhy.isEmpty()) htmlWhy = "str" + p + "→" + viaStr; }
      for (int c = 1; c <= 24; c++) {
        String got = readTagChunked(pages[p], c, 4096);
        if (!expect[p].equals(got)) { htmlBad++; if (htmlWhy.isEmpty()) htmlWhy = "page" + p + " chunk" + c + "→" + got; }
      }
      if (!expect[p].equals(readTagChunked(pages[p], 64, 4096))) htmlBad++;
    }
    ok("HTML5 빈 주석·--!>·CDATA 페이지 16종 × tagFromHtml·readHtmlTag(1~24·64바이트 청크) 모두 같은 결과 (" + htmlWhy + ")", htmlBad == 0);
    ok("readHtmlTag: 닫히지 않은 주석·CDATA는 null",
        readTagChunked("<!-- <a href=\"/x/releases/tag/v9.9.9\">x</a>", 3, 4096) == null
            && readTagChunked("<![CDATA[<a href=\"/x/releases/tag/v9.9.9\">x</a>", 5, 4096) == null);
    StringBuilder empties = new StringBuilder();
    while (empties.length() < 2 * 1024 * 1024) empties.append("<!-->");
    long emptT0 = System.nanoTime();
    String emptRes = readTagChunked(empties.toString(), 8192, AppUpdater.MAX_HTML_BYTES);
    long emptMs = (System.nanoTime() - emptT0) / 1000000L;
    ok("readHtmlTag: 2MB 빈 주석 반복도 선형(<2초)·태그 없음(" + emptMs + "ms)", emptRes == null && emptMs < 2000L);

    // ---- [2] SharedPreferences 타입 안전 — SafePrefs + 전 호출처 getAll()
    ok("SafePrefs: 순수 Java(android import 없음)·getAll 맵 기반", !safeSrc.isEmpty() && !safeSrc.contains("import android."));
    Map<String, Object> sm = new HashMap<>();
    sm.put("s", "hello");
    sm.put("b", Boolean.TRUE);
    sm.put("i", 7);
    sm.put("il", 42L);
    sm.put("l", 1234567890123L);
    sm.put("big", 5000000000L);
    eq("SafePrefs.getString: 문자열 값", "hello", SafePrefs.getString(sm, "s", "def"));
    eq("SafePrefs.getString: 없는 키·null 맵은 기본값", "def", SafePrefs.getString(sm, "none", "def"));
    ok("SafePrefs.getString: 숫자·불리언 타입은 기본값(null) — ClassCastException 없음",
        SafePrefs.getString(sm, "i", null) == null && SafePrefs.getString(sm, "b", null) == null
            && "x".equals(SafePrefs.getString(null, "s", "x")));
    ok("SafePrefs.getBoolean: 불리언만 인정, 문자열·숫자는 기본값",
        SafePrefs.getBoolean(sm, "b", false) && SafePrefs.getBoolean(sm, "s", true)
            && !SafePrefs.getBoolean(sm, "i", false) && SafePrefs.getBoolean(sm, "missing", true));
    ok("SafePrefs.getInt: Integer·범위 안 Long 인정, 범위 밖 Long·문자열은 기본값",
        SafePrefs.getInt(sm, "i", 0) == 7 && SafePrefs.getInt(sm, "il", 0) == 42
            && SafePrefs.getInt(sm, "big", 9) == 9 && SafePrefs.getInt(sm, "s", 9) == 9);
    ok("SafePrefs.getLong: Long·Integer 인정, 문자열·null 맵은 기본값",
        SafePrefs.getLong(sm, "l", 0L) == 1234567890123L && SafePrefs.getLong(sm, "i", 0L) == 7L
            && SafePrefs.getLong(sm, "s", 5L) == 5L && SafePrefs.getLong(null, "l", 3L) == 3L);
    ok("UpdateCenter: SharedPreferences 직접 타입 읽기 없음 — getAll()+SafePrefs(str/flag/num)",
        !updateSrc.contains("prefs(c).getString(") && !updateSrc.contains("prefs(c).getLong(")
            && !updateSrc.contains("prefs(c).getBoolean(") && !updateSrc.contains("prefs(c).getInt(")
            && updateSrc.contains("SafePrefs.getString(prefs(c).getAll(), key, fallback)")
            && updateSrc.contains("SafePrefs.getBoolean(prefs(c).getAll(), key, fallback)")
            && updateSrc.contains("SafePrefs.getLong(prefs(c).getAll(), key, fallback)"));
    ok("MainActivity: 저장소·출퇴근 시각 읽기가 SafePrefs(getString/getLong) — appPrefs() 직접 타입 읽기 없음",
        mainSrc.contains("SafePrefs.getString(appPrefs().getAll(), key, null)")
            && mainSrc.contains("SafePrefs.getLong(appPrefs().getAll(), KEY_CLOCKIN_AT, 0L)")
            && mainSrc.contains("SafePrefs.getString(appPrefs().getAll(), KEY_CLOCKIN_WORKPLACE, \"\")")
            && !mainSrc.contains("appPrefs().getLong(") && !mainSrc.contains("appPrefs().getString(")
            && !mainSrc.contains("appPrefs().getInt(") && !mainSrc.contains("appPrefs().getBoolean("));
    ok("OcrPrefs·ThemePreference·LauncherIcons·Views: SharedPreferences 읽기가 SafePrefs 경유",
        ocrPrefsSrc.contains("SafePrefs.getString(prefs(c).getAll(), OcrSpec.KEY_GEMINI, null)")
            && themeSrc.contains("SafePrefs.getString(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll(), KEY, ThemeMode.DARK)")
            && launcherSrc.contains("SafePrefs.getString(prefs(c).getAll(), IconChoice.KEY, null)")
            && viewsSrc.contains("SafePrefs.getBoolean(prefs.getAll(), pref, openByDefault)"));
    boolean rawPrefsLeft = false;
    String[] prefClasses = {"MainActivity.java", "UpdateCenter.java", "OcrPrefs.java", "ThemePreference.java",
        "LauncherIcons.java", "Views.java", "LiquidGlassDrawable.java"};
    Pattern rawTyped = Pattern.compile("(prefs\\([^)]*\\)|appPrefs\\(\\)|getSharedPreferences\\([^;]*?\\))\\.get(String|Int|Long|Boolean)\\(");
    for (String name : prefClasses) {
      String src = read("src/dev/warage/paycal/" + name);
      if (rawTyped.matcher(src).find()) rawPrefsLeft = true;
    }
    ok("전 소스 SharedPreferences.get(String/Int/Long/Boolean) 직접 호출 0건", !rawPrefsLeft);
    PayData survived = PayStore.load(new PayStore.Storage() {
      @Override public String get(String key) { throw new ClassCastException("Int cannot be cast to String"); }
      @Override public void put(String key, String value) {}
    });
    ok("PayStore.load: 저장소 읽기가 ClassCastException을 던져도 죽지 않고 기본 데이터로 복구",
        survived != null && survived.shifts.isEmpty() && survived.workplaces.size() == 1
            && "w1".equals(survived.workplaces.get(0).id));

    // ---- [3] 6주 달·360dp·태블릿 가로/세로 — 한 화면 달력 칸 세로 예산
    eq("6주 달: 2026년 8월·2027년 10월 → 6주, 2026년 12월 → 5주", "6/6/5",
        CalendarGrid.weekRows(2026, 8) + "/" + CalendarGrid.weekRows(2027, 10) + "/" + CalendarGrid.weekRows(2026, 12));
    float row640w6 = NarrowLayout.calendarRowHeightDp(360, 640, 6);
    float row640w5 = NarrowLayout.calendarRowHeightDp(360, 640, 5);
    ok("달력 주 행 높이: 6주 달 < 5주 달(360×640에서 6주 62.3dp·5주 75.0dp — v0.2.0 요약 두 줄 40dp 예산)",
        row640w6 > 60f && row640w6 < 70f && row640w5 > row640w6
            && Math.abs(row640w6 - 62.3f) < 0.2f && Math.abs(row640w5 - 75.0f) < 0.2f);
    NarrowLayout.CalendarCellFit f640 = NarrowLayout.calendarCellFit(360, 640, 6, false, 3);
    ok("360×640 6주 달: 칩 1개 + 급여 줄, '+N' 자리 없음", f640.maxChips == 1 && f640.showPay && !f640.showMore);
    NarrowLayout.CalendarCellFit f640h = NarrowLayout.calendarCellFit(360, 640, 6, true, 2);
    ok("360×640 6주 달 + 공휴일: 칩 1개, 급여 줄 생략", f640h.maxChips == 1 && !f640h.showPay && !f640h.showMore);
    NarrowLayout.CalendarCellFit f800 = NarrowLayout.calendarCellFit(360, 800, 6, false, 5);
    ok("360×800 6주 달: 칩 2개 + '+N' + 급여 줄", f800.maxChips == 2 && f800.showMore && f800.showPay);
    NarrowLayout.CalendarCellFit f800h = NarrowLayout.calendarCellFit(360, 800, 6, true, 5);
    ok("360×800 6주 달 + 공휴일: 칩 1개 + '+N' + 급여 줄", f800h.maxChips == 1 && f800h.showMore && f800h.showPay);
    NarrowLayout.CalendarCellFit f5 = NarrowLayout.calendarCellFit(360, 640, 5, false, 2);
    ok("360×640 5주 달: 칩 2개 + 급여 줄(6주 달보다 여유)", f5.maxChips == 2 && f5.showPay && !f5.showMore);
    NarrowLayout.CalendarCellFit tabLand = NarrowLayout.calendarCellFit(1280, 800, 6, false, 3);
    ok("태블릿 가로(1280×800) 6주 달: 칩 1개 + '+N' + 급여 줄(줄 예산 안)",
        tabLand.maxChips == 1 && tabLand.showMore && tabLand.showPay);
    NarrowLayout.CalendarCellFit tabPort = NarrowLayout.calendarCellFit(800, 1280, 6, false, 3);
    ok("태블릿 세로(800×1280) 6주 달: 칩 3개 + 급여 줄", tabPort.maxChips == 3 && tabPort.showPay && !tabPort.showMore);
    boolean fitInv = true;
    for (int wd = 360; wd <= 800; wd += 20) {
      for (int hd = 560; hd <= 1400; hd += 60) {
        for (int wr = 5; wr <= 6; wr++) {
          for (int cnt = 0; cnt <= 5; cnt++) {
            for (int h = 0; h < 2; h++) {
              NarrowLayout.CalendarCellFit f = NarrowLayout.calendarCellFit(wd, hd, wr, h == 1, cnt);
              int cap = wd >= 600 ? 3 : 2;
              if (f.maxChips < 1 || f.maxChips > cap) fitInv = false;
              if (f.maxChips > Math.max(1, cnt)) fitInv = false;
              if (f.showMore && !(cnt > f.maxChips)) fitInv = false;
              if (f.showPay && cnt == 0) fitInv = false;
              if (f.showMore && f.maxChips + 1 > cap + 1) fitInv = false;
            }
          }
        }
      }
    }
    ok("calendarCellFit 불변식: 칩 1~상한(좁은 2·태블릿 3)·근무 수 이하·'+N'은 더 있을 때만·급여는 근무 있을 때만", fitInv);
    ok("태블릿 달력 격자 720dp 캡: 800dp·1024dp 칸 폭이 같고(99.4dp) 360dp의 2배 이상",
        Math.abs(NarrowLayout.calendarCellWidthDp(800) - NarrowLayout.calendarCellWidthDp(1024)) < 0.01f
            && NarrowLayout.calendarCellWidthDp(800) > 99f && NarrowLayout.calendarCellWidthDp(800) < 100f
            && NarrowLayout.calendarCellWidthDp(800) > NarrowLayout.calendarCellWidthDp(360) * 2f
            && narrowSrc.contains("CALENDAR_GRID_MAX_DP = 720"));
    ok("MainActivity 달력 칸: calendarCellFit로 maxChips·showMore·showPay 적용",
        mainSrc.contains("NarrowLayout.calendarCellFit(")
            && mainSrc.contains("int maxChips = fit.maxChips;")
            && mainSrc.contains("if (fit.showMore && cell.shifts.size() > shown) {")
            && mainSrc.contains("if (cell.minutes > 0 && fit.showPay) {")
            && mainSrc.contains("CalendarGrid.weekRows(year, month)"));

    // ---- [4] 실용 개선: 날짜 상세 [복제] — 근무 한 건을 다른 날로 복사
    PayData pd = new PayData();
    pd.workplaces.add(baseWorkplace("w1", "카페", 10320));
    Shift src = new Shift("s1", "w1", "2026-12-26", 9 * 60, 15 * 60, 30);
    src.memo = "대타";
    pd.shifts.add(src);
    Shift c1 = ShiftPlanner.copyShift(pd, src, LocalDate.of(2026, 12, 27));
    ok("ShiftPlanner.copyShift: 다른 날로 복제 — 새 id·같은 내용·대상 날짜·원본 유지",
        c1 != null && !c1.id.equals(src.id) && c1.date.equals("2026-12-27") && c1.workplaceId.equals("w1")
            && c1.startMin == 540 && c1.endMin == 900 && c1.breakMinutes == 30 && "대타".equals(c1.memo)
            && pd.shifts.size() == 2 && src.date.equals("2026-12-26"));
    ok("ShiftPlanner.copyShift: 같은 날·같은 근무 중복·null은 null(추가 없음)",
        ShiftPlanner.copyShift(pd, src, LocalDate.of(2026, 12, 26)) == null
            && ShiftPlanner.copyShift(pd, src, LocalDate.of(2026, 12, 27)) == null
            && ShiftPlanner.copyShift(null, src, LocalDate.of(2026, 12, 28)) == null
            && ShiftPlanner.copyShift(pd, null, LocalDate.of(2026, 12, 28)) == null
            && pd.shifts.size() == 2);
    Shift orphan = new Shift("s9", "gone", "2026-12-26", 540, 900, 0);
    pd.shifts.add(orphan);
    Shift absentSrc = new Shift("s2", "w1", "2026-12-26", 17 * 60, 23 * 60, 0);
    absentSrc.absent = true;
    pd.shifts.add(absentSrc);
    Shift c2 = ShiftPlanner.copyShift(pd, absentSrc, LocalDate.of(2027, 1, 2));
    ok("ShiftPlanner.copyShift: 근무지가 사라진 근무는 거부 · 결근 근무는 결근 그대로 복제",
        ShiftPlanner.copyShift(pd, orphan, LocalDate.of(2026, 12, 28)) == null
            && c2 != null && c2.absent && c2.date.equals("2027-01-02") && c2.startMin == 17 * 60 && c2.endMin == 23 * 60);
    ok("날짜 상세 [복제] 버튼: 같은 줄 아래 버튼 줄 · 근무 복제 다이얼로그(달력 피커·빠른 선택·중복 거부·테마 재그리기)",
        mainSrc.contains("Button dup = smallButton(\"복제\", false, () -> {\n          dialog.dismiss();\n          openShiftDuplicateDialog(s);\n        });")
            && mainSrc.contains("private void openShiftDuplicateDialog(final Shift source, final String initialDate)")
            && mainSrc.contains("Dialog dupDialog = showFormDialog(\"근무 복제\", content, \"복제\", \"취소\", () -> {")
            && mainSrc.contains("Shift copied = ShiftPlanner.copyShift(data, source, target);")
            && mainSrc.contains("toast(\"원래 날짜에는 복제할 수 없습니다\");")
            && mainSrc.contains("activeDialogRebuilder = () -> openShiftDuplicateDialog(source, dateEdit.getText().toString());")
            && plannerSrc.contains("public static Shift copyShift(PayData data, Shift source, LocalDate target)"));

    // ---- [5] 스캔 탭: 회전·재생성 보존(사진 캐시) + 다이얼로그 팔레트 즉시 재적용(스캔·설정)
    ok("스캔 사진 캐시: 첨부 때 cacheDir 사본 저장·재생성 때 복원·지우기/실패/종료 때 삭제",
        mainSrc.contains("private static final String SCAN_CACHE_FILE = \"scan_photo.bin\";")
            && mainSrc.contains("private void writeScanCache(byte[] bytes)")
            && mainSrc.contains("private void restoreScanBitmapFromCache(boolean restoredState)")
            && mainSrc.contains("private void clearScanCache()")
            && mainSrc.contains("restoreScanBitmapFromCache(state != null);")
            && mainSrc.contains("if (isFinishing()) clearScanCache();")
            && mainSrc.contains("writeScanCache(bytes);")
            && mainSrc.contains("clearScanCache();\n        scanNote = null;")
            && mainSrc.contains("clearScanCache();\n      scanNote = null;"));
    ok("다이얼로그 팔레트 즉시 재적용: 문서 확인 창(초안 유지)·요일 반복(선택 유지)·안내·Gemini 확인",
        mainSrc.contains("private void showScanConfirmDialog(final DocumentParser.Parsed p, final Bundle draft)")
            && mainSrc.contains("showScanConfirmDialog(p, d);")
            && mainSrc.contains("activeDialogRebuilder = () -> openWeeklyRepeatDialog(chosenTpl[0], days.clone(), weeks[0], dateEdit.getText().toString());")
            && mainSrc.contains("activeDialogRebuilder = this::onGeminiOcrClick;")
            && mainSrc.contains("activeDialogRebuilder = this::openCopyGuideDialog;"));
    ok("스캔 확인 창 draft: 반영 대상·이름·시급·휴게·식대·정산일·지급일·공제·5인·시간·템플릿 값 보존",
        mainSrc.contains("d.putString(\"target\", target[0]);") && mainSrc.contains("d.putString(\"name\", nameEdit.getText().toString());")
            && mainSrc.contains("d.putString(\"wage\", wageEdit.getText().toString());") && mainSrc.contains("d.putString(\"break\", breakEdit.getText().toString());")
            && mainSrc.contains("d.putString(\"meal\", mealEdit.getText().toString());") && mainSrc.contains("d.putString(\"startDay\", startDayEdit.getText().toString());")
            && mainSrc.contains("d.putString(\"payDay\", payDayEdit.getText().toString());") && mainSrc.contains("d.putString(\"taxMode\", taxMode[0]);")
            && mainSrc.contains("d.putBoolean(\"fivePlus\", fivePlus[0]);") && mainSrc.contains("d.putString(\"scanStart\", scanStartEdit.getText().toString());")
            && mainSrc.contains("d.putString(\"scanEnd\", scanEndEdit.getText().toString());") && mainSrc.contains("d.putBoolean(\"addTemplate\", addTemplate[0]);"));
    ok("스캔·설정 360dp: 확인 창 시간 피커 두 칸·OCR 카드 배지 줄바꿈·ABOUT 배지 줄바꿈 유지",
        mainSrc.contains("scanTimeRow.addView(scanLeft, scanHalf);") && mainSrc.contains("badge.setSingleLine(false);")
            && NarrowLayout.dialogInnerWidthDp(360) == 272f
            && NarrowLayout.dayDialogInnerWidthDp(360) == 280f);

    // ---- [6] 버전·문서·릴리스 준비·절대 규칙
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("run-tests.sh: SafePrefs.java 컴파일 포함 · v0.1.4 테스트 실행", read("tests/run-tests.sh").contains("SafePrefs.java"));
    ok("CHANGELOG v0.1.4 · docs/releases/v0.1.4.md · 이전 v0.1.3 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.4") && read("CHANGELOG.md").contains("## v0.1.3")
            && read("docs/releases/v0.1.4.md").contains("versionCode 14")
            && read("docs/releases/v0.1.4.md").contains("PayCal-0.1.4.apk")
            && read("docs/releases/v0.1.4.md").contains("<!-->") && read("docs/releases/v0.1.4.md").contains("SafePrefs")
            && read("docs/releases/v0.1.4.md").contains("복제") && read("docs/releases/v0.1.4.md").contains("6주"));
    ok("docs/SOURCES.md v0.1.4 절 · README.md v0.1.4 절(복제·SafePrefs·6주·실기기 미검증)",
        read("docs/SOURCES.md").contains("v0.1.4") && read("README.md").contains("v0.1.4 새 기능")
            && read("README.md").contains("복제") && read("README.md").contains("SafePrefs")
            && read("README.md").contains("6주") && read("README.md").contains("실기기 미검증"));
    ok("디자인 규칙 유지: 단색 배경 상수·불투명 다이얼로그·기존 5종 아이콘",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && mainSrc.contains("frame.setBackgroundColor(ink(R.color.op_background));")
            && mainSrc.contains("LiquidGlassDrawable.dialog(this)"));
  }

  /** v0.1.5 테스트용 최소 ZIP: 로컬 헤더 4바이트 + 패딩 + EOCD 22바이트(빈 아카이브). */
  private static byte[] minimalApkZip() {
    byte[] b = new byte[44];
    b[0] = 'P'; b[1] = 'K'; b[2] = 3; b[3] = 4;
    int o = 22;
    b[o] = 'P'; b[o + 1] = 'K'; b[o + 2] = 5; b[o + 3] = 6;
    return b;
  }

  /** v0.1.5 테스트용 스트림: 처음 {@code zeros}번은 0바이트를 돌려주고 그 뒤 데이터를 준다. */
  private static final class ZeroThenStream extends InputStream {
    private final int zeros;
    private final byte[] data;
    private int z;
    private int pos;

    ZeroThenStream(int zeros, byte[] data) {
      this.zeros = zeros;
      this.data = data;
    }

    @Override public int read() {
      return pos < data.length ? (data[pos++] & 0xff) : -1;
    }

    @Override public int read(byte[] buf, int off, int len) {
      if (z < zeros) {
        z++;
        return 0;
      }
      if (pos >= data.length) return -1;
      int n = Math.min(len, data.length - pos);
      System.arraycopy(data, pos, buf, off, n);
      pos += n;
      return n;
    }
  }

  /** v0.1.5 테스트용 스트림: 항상 0바이트만 돌려주는 깨진 문서 제공자. */
  private static final class ZeroForeverStream extends InputStream {
    @Override public int read() { return 0; }
    @Override public int read(byte[] buf, int off, int len) { return 0; }
  }

  private static void v015SymlinkStreamBomTabAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String centerSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String updateProvSrc = read("src/dev/warage/paycal/UpdateProvider.java");
    String scanProvSrc = read("src/dev/warage/paycal/ScanProvider.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String scanIntakeSrc = read("src/dev/warage/paycal/ScanIntake.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String parserSrc = read("src/dev/warage/paycal/DocumentParser.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String localOcrSrc = read("src/dev/warage/paycal/LocalOcr.java");
    String narrowSrc = read("src/dev/warage/paycal/NarrowLayout.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater·UpdateProvider·ScanProvider: 심볼릭 링크 방어
    ok("AppUpdater: isSymlink·apkFileIntact(심링크 거부·ZIP 구조 검사)·fileMatchesSha256 심링크 거부",
        updaterSrc.contains("static boolean isSymlink(File f)")
            && updaterSrc.contains("public static boolean apkFileIntact(File file)")
            && updaterSrc.contains("if (file == null || isSymlink(file) || !file.isFile() || !isSha256Hex(expectedHex)) return false;")
            && updaterSrc.contains("private static boolean validEocdAt(byte[] b, int pos, long base, long total)")
            && updaterSrc.contains("if (length < 22L || length > MAX_APK_BYTES) return false;"));
    ok("AppUpdater storeVerifiedApk: .part·dest 심링크를 따라가지 않고·디렉터리 심링크 거부(v0.2.1: 남은 .part는 먼저 지우고 연 뒤 링크/비일반 파일 재확인)",
        updaterSrc.contains("if (isSymlink(dir)) throw new IOException(\"unsafe cache dir\");")
            && updaterSrc.contains("if (tmp.exists() || isSymlink(tmp)) java.nio.file.Files.delete(tmp.toPath());")
            && updaterSrc.contains("if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException(\"unsafe part file\");")
            && updaterSrc.contains("if (!dest.delete() && isSymlink(dest)) throw new IOException(\"unsafe dest file\");"));
    ok("AppUpdater cleanupStaleApks: 우리 이름의 심링크는 링크 자체만 삭제(끊어진 링크·keep 자리 링크 포함)·PayCal- 접두 보호 유지",
        updaterSrc.contains("boolean link = java.nio.file.Files.isSymbolicLink(f.toPath());")
            && updaterSrc.contains("if (!link && !f.isFile()) continue;")
            && updaterSrc.contains("if (keep != null && n.equals(keep) && !link) continue;")
            && updaterSrc.contains("boolean stalePart = n.startsWith(APK_PREFIX) && n.endsWith(\".part\");"));
    ok("UpdateCenter.pendingApk: apkFileIntact로 0바이트·잘린·심링크 대기 APK를 설치 전에 거러 낸다",
        centerSrc.contains("File pendingFile = safe ? new File(UpdateProvider.updatesDir(c), name) : null;")
            && centerSrc.contains("boolean exists = pendingFile != null && AppUpdater.apkFileIntact(pendingFile);")
            && centerSrc.contains("!AppUpdater.isSha256Hex(sha) || !AppUpdater.fileMatchesSha256(pending, sha)"));
    ok("UpdateProvider.resolveApk: cache/updates 디렉터리·파일 심링크를 거부(canonical 검사도 유지)",
        updateProvSrc.contains("if (AppUpdater.isSymlink(dir)) return null;")
            && updateProvSrc.contains("if (AppUpdater.isSymlink(entry)) return null;")
            && updateProvSrc.contains("if (!cdir.equals(f.getParentFile())) return null;"));
    ok("ScanProvider: resolve 심링크 거부·clearCapture(촬영 사본 정리) 추가",
        scanProvSrc.contains("static void clearCapture(Context c)")
            && scanProvSrc.contains("if (AppUpdater.isSymlink(dir)) return null;")
            && scanProvSrc.contains("if (AppUpdater.isSymlink(entry)) return null;"));

    byte[] zip = minimalApkZip();
    String zipSha = AppUpdater.sha256Hex(zip);
    File zt = null;
    try {
      zt = Files.createTempDirectory("paycal-intact-").toFile();
      File good = new File(zt, "PayCal-0.1.5.apk");
      Files.write(good.toPath(), zip);
      ok("apkFileIntact: 정상 ZIP 구조(로컬 헤더+EOCD) true · fileMatchesSha256도 true",
          AppUpdater.apkFileIntact(good) && AppUpdater.fileMatchesSha256(good, zipSha));
      File empty = new File(zt, "empty.apk");
      Files.write(empty.toPath(), new byte[0]);
      File text = new File(zt, "text.apk");
      Files.write(text.toPath(), "not a zip file at all, just text bytes".getBytes(StandardCharsets.UTF_8));
      File truncated = new File(zt, "trunc.apk");
      Files.write(truncated.toPath(), new byte[] {'P', 'K', 3, 4, 0, 0, 0, 0});
      byte[] badHead = zip.clone();
      badHead[0] = 'X';
      File badHeadF = new File(zt, "badhead.apk");
      Files.write(badHeadF.toPath(), badHead);
      byte[] badComment = zip.clone();
      badComment[22 + 20] = 5; // EOCD 주석 길이 5인데 바이트가 없음
      File badCommentF = new File(zt, "badcomment.apk");
      Files.write(badCommentF.toPath(), badComment);
      byte[] badEntries = zip.clone();
      badEntries[22 + 8] = 1; // entriesDisk != entries
      File badEntriesF = new File(zt, "badentries.apk");
      Files.write(badEntriesF.toPath(), badEntries);
      ok("apkFileIntact: null·없는 파일·폴더·0바이트·텍스트·잘린 파일·깨진 헤더·EOCD 불일치 모두 false",
          !AppUpdater.apkFileIntact(null) && !AppUpdater.apkFileIntact(new File(zt, "none.apk"))
              && !AppUpdater.apkFileIntact(zt) && !AppUpdater.apkFileIntact(empty) && !AppUpdater.apkFileIntact(text)
              && !AppUpdater.apkFileIntact(truncated) && !AppUpdater.apkFileIntact(badHeadF)
              && !AppUpdater.apkFileIntact(badCommentF) && !AppUpdater.apkFileIntact(badEntriesF));

      boolean links = true;
      PathHolder ph = new PathHolder();
      try {
        File outside = new File(zt, "outside.bin");
        Files.write(outside.toPath(), "outside".getBytes(StandardCharsets.UTF_8));
        File linkToZip = new File(zt, "PayCal-0.1.5-link.apk");
        Files.createSymbolicLink(linkToZip.toPath(), good.toPath());
        ok("apkFileIntact·fileMatchesSha256: 유효한 ZIP을 가리키는 심링크도 false(내용은 true여도 거부)",
            !AppUpdater.apkFileIntact(linkToZip) && !AppUpdater.fileMatchesSha256(linkToZip, zipSha));
        ph.outside = outside;
      } catch (UnsupportedOperationException | IOException | SecurityException e) {
        links = false;
      }
      if (links && ph.outside != null) {
        // cleanupStaleApks: 우리 이름의 링크(일반·끊어진·keep 자리)만 지우고 다른 파일·디렉터리·대상은 유지
        File cdir = new File(zt, "cleanup");
        cdir.mkdirs();
        File oldApk = new File(cdir, "PayCal-0.0.1.apk");
        Files.write(oldApk.toPath(), "old".getBytes(StandardCharsets.UTF_8));
        File partLink = new File(cdir, "PayCal-0.1.5.apk.part");
        Files.createSymbolicLink(partLink.toPath(), ph.outside.toPath());
        File dangling = new File(cdir, "PayCal-0.2.0.apk");
        Files.createSymbolicLink(dangling.toPath(), new File(cdir, "missing-target").toPath());
        File keepLink = new File(cdir, "PayCal-0.1.6.apk");
        Files.createSymbolicLink(keepLink.toPath(), ph.outside.toPath());
        File notesPart = new File(cdir, "notes.part");
        Files.write(notesPart.toPath(), "note".getBytes(StandardCharsets.UTF_8));
        File otherPart = new File(cdir, "PadGuard-1.0.0.apk.part");
        Files.write(otherPart.toPath(), "x".getBytes(StandardCharsets.UTF_8));
        File subDir = new File(cdir, "PayCal-sub.apk");
        subDir.mkdirs();
        int removed = AppUpdater.cleanupStaleApks(cdir, "PayCal-0.1.6.apk");
        ok("cleanupStaleApks: 우리 이름 링크 3종(일반·끊어진·keep 자리)과 옛 APK 삭제(4개)·타 앱/메모/실제 폴더·링크 대상은 유지",
            removed == 4 && !partLink.exists() && !dangling.exists() && !keepLink.exists() && !oldApk.exists()
                && notesPart.isFile() && otherPart.isFile() && subDir.isDirectory()
                && "outside".equals(new String(Files.readAllBytes(ph.outside.toPath()), StandardCharsets.UTF_8)));
        // storeVerifiedApk: .part 링크를 따라 덮어쓰지 않고 링크를 지운 뒤 정상 파일로 저장
        File sdir = new File(zt, "store");
        sdir.mkdirs();
        File partL = new File(sdir, "PayCal-0.1.5.apk.part");
        Files.createSymbolicLink(partL.toPath(), ph.outside.toPath());
        File stored = AppUpdater.storeVerifiedApk(sdir, "PayCal-0.1.5.apk", zip);
        ok("storeVerifiedApk: .part 심링크를 삭제하고 정상 파일로 저장·링크 대상 파일은 그대로",
            stored.isFile() && stored.length() == zip.length && !AppUpdater.isSymlink(stored)
                && !partL.exists() && !AppUpdater.isSymlink(partL)
                && "outside".equals(new String(Files.readAllBytes(ph.outside.toPath()), StandardCharsets.UTF_8))
                && AppUpdater.apkFileIntact(stored));
        File destL = new File(sdir, "PayCal-0.1.6.apk");
        Files.createSymbolicLink(destL.toPath(), ph.outside.toPath());
        File stored2 = AppUpdater.storeVerifiedApk(sdir, "PayCal-0.1.6.apk", zip);
        ok("storeVerifiedApk: 저장 파일 자리(dest)의 심링크도 따라 쓰지 않고 링크를 치환·대상 보존",
            stored2.isFile() && !AppUpdater.isSymlink(stored2) && AppUpdater.apkFileIntact(stored2)
                && "outside".equals(new String(Files.readAllBytes(ph.outside.toPath()), StandardCharsets.UTF_8)));
        File linkDir = new File(zt, "linkdir");
        Files.createSymbolicLink(linkDir.toPath(), sdir.toPath());
        boolean dirThrew = false;
        try {
          AppUpdater.storeVerifiedApk(linkDir, "PayCal-0.1.7.apk", zip);
        } catch (IOException e) {
          dirThrew = e.getMessage() != null && e.getMessage().contains("unsafe cache dir");
        }
        ok("storeVerifiedApk: 업데이트 폴더 자리가 심링크면 IOException(unsafe cache dir)", dirThrew);
      } else {
        ok("심링크 테스트: 이 파일시스템이 심링크를 지원하지 않아 원본 테스트 생략", true);
      }
    } catch (IOException e) {
      ok("심링크·apkFileIntact 테스트 준비: " + e.getMessage(), false);
    } finally {
      if (zt != null) {
        deleteTree(zt);
      }
    }

    // ---- [2] 0바이트 스트림 방어 — DocumentsProvider가 read()에서 0을 계속 돌려줘도 멈추지 않는다
    byte[] payload = "{backup-json-payload}".getBytes(StandardCharsets.UTF_8);
    try {
      byte[] t1 = BackupValidator.readAll(new ZeroThenStream(10, payload), BackupValidator.MAX_BYTES);
      ok("BackupValidator.readAll: 일시적 0바이트 반환 10번 뒤 정상 바이트를 끝까지 읽는다(EOF로 잘리지 않음)",
          java.util.Arrays.equals(payload, t1));
      byte[] t2 = ScanIntake.readLimited(new ZeroThenStream(10, payload), 1024);
      ok("ScanIntake.readLimited: 일시적 0바이트 반환 10번 뒤 사진 바이트를 끝까지 읽는다",
          java.util.Arrays.equals(payload, t2));
    } catch (IOException e) {
      ok("0바이트 일시 반환 테스트: " + e.getMessage(), false);
    }
    boolean z1 = false, z2 = false, z3 = false;
    String zm1 = "", zm2 = "", zm3 = "";
    long t0 = System.currentTimeMillis();
    try {
      BackupValidator.readAll(new ZeroForeverStream(), 1024);
    } catch (IOException e) {
      z1 = true;
      zm1 = e.getMessage() == null ? "" : e.getMessage();
    }
    try {
      ScanIntake.readLimited(new ZeroForeverStream(), 1024);
    } catch (IOException e) {
      z2 = true;
      zm2 = e.getMessage() == null ? "" : e.getMessage();
    }
    try {
      AppUpdater.readHtmlTag(new ZeroForeverStream(), 1024);
    } catch (IOException e) {
      z3 = true;
      zm3 = e.getMessage() == null ? "" : e.getMessage();
    }
    long elapsed = System.currentTimeMillis() - t0;
    ok("0바이트만 반환하는 깨진 스트림: BackupValidator.readAll·ScanIntake.readLimited·AppUpdater.readHtmlTag 모두 IOException으로 빠르게 끝(무한루프 없음)",
        z1 && zm1.equals(BackupValidator.STALLED_MESSAGE) && z2 && zm2.equals(ScanIntake.STALLED_MESSAGE)
            && zm1.contains("읽지 못했어요") && zm2.equals(zm1) && z3 && zm3.contains("HTML 응답을 읽지 못했습니다")
            && elapsed < 3000);
    String html = "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.5\">";
    try {
      String tag = AppUpdater.readHtmlTag(new ZeroThenStream(12, html.getBytes(StandardCharsets.UTF_8)), 4096);
      eq("readHtmlTag: 일시적 0바이트 12번 뒤에도 canonical 태그를 읽는다", "v0.1.5", tag);
    } catch (IOException e) {
      ok("readHtmlTag 일시 0 테스트: " + e.getMessage(), false);
    }
    boolean cap1 = false, cap2 = false;
    try {
      BackupValidator.readAll(new ByteArrayInputStream(new byte[5]), 4);
    } catch (IOException e) {
      cap1 = e.getMessage() != null && e.getMessage().contains("너무 큽니다");
    }
    try {
      ScanIntake.readLimited(new ByteArrayInputStream(new byte[5]), 4);
    } catch (IOException e) {
      cap2 = e.getMessage() != null && e.getMessage().contains("사진 파일이 너무 큽니다");
    }
    boolean capOk = true;
    try {
      if (BackupValidator.readAll(new ByteArrayInputStream(new byte[4]), 4).length != 4) capOk = false;
      if (ScanIntake.readLimited(new ByteArrayInputStream(new byte[4]), 4).length != 4) capOk = false;
    } catch (IOException e) {
      capOk = false;
    }
    ok("readAll/readLimited 크기 상한: 정확히 상한 허용·+1바이트 거부(각각 '너무 큽니다' 안내)", capOk && cap1 && cap2);
    int unsafeLoops = 0;
    for (String srcName : new String[] {"AppUpdater", "MainActivity", "GeminiOcr", "LocalOcr", "BackupValidator", "ScanIntake", "PayStore"}) {
      String src = read("src/dev/warage/paycal/" + srcName + ".java");
      unsafeLoops += countOccurrences(src, ".read(buf)) > 0");
    }
    ok("소스 전체: read() > 0 루프 0건(일시적 0을 EOF로 오인하던 패턴 제거)·zeroReads > 64 방어 배치",
        unsafeLoops == 0 && countOccurrences(updaterSrc, "zeroReads > 64") >= 4
            && countOccurrences(mainSrc, "zeroReads > 64") >= 1
            && geminiSrc.contains("zeroReads > 64") && countOccurrences(localOcrSrc, "zeroReads > 64") >= 2
            && validatorSrc.contains("zeroReads > 64") && scanIntakeSrc.contains("zeroReads > 64"));
    ok("MainActivity: 백업 복원은 BackupValidator.readAll·사진 읽기는 ScanIntake.readLimited에 의뢰(0바이트 방어 공유)",
        mainSrc.contains("byte[] bytes = BackupValidator.readAll(is, BackupValidator.MAX_BYTES);")
            && mainSrc.contains("return ScanIntake.readLimited(is, maxBytes);"));

    // ---- [3] 문서 중간 U+FEFF(BOM)·제어문자·손상 JSON·대체 서명 파일
    DocumentParser.Parsed docMid = DocumentParser.parse("급여명세서\n사업장명: 카페\n시급: \uFEFF10,320원\n근무시간 09:00~18:00\n휴게시간 1시간");
    ok("DocumentParser: 라벨과 금액 사이 중간 BOM('시급: \\uFEFF10,320원')을 읽는다(hourlyWage 10,320)",
        Long.valueOf(10320L).equals(docMid.hourlyWage) && "카페".equals(docMid.workplaceName)
            && Integer.valueOf(540).equals(docMid.startMin) && Integer.valueOf(60).equals(docMid.breakMinutes));
    DocumentParser.Parsed docZw = DocumentParser.parse("급여명세서\n시\u200B급: 10,320원\n급여 지급일: 매월 10\u2060일\n연장\u200D근로수당: 5,000원");
    ok("DocumentParser: 제로폭 문자(U+200B·U+2060·U+200D)가 끼어도 시급·지급일·연장수당을 읽는다",
        Long.valueOf(10320L).equals(docZw.hourlyWage) && Integer.valueOf(10).equals(docZw.payDay)
            && Long.valueOf(5000L).equals(docZw.overtimePay));
    eq("DocumentParser.stripInvisible: BOM·제로폭 공백·조이너·단어 결합자 제거", "abcd", DocumentParser.stripInvisible("a\uFEFFb\u200Bc\u200D\u2060d"));
    ok("DocumentParser.stripInvisible: 바꿀 글자 없으면 원본 유지·null/빈 문자열",
        "평범한글".equals(DocumentParser.stripInvisible("평범한글"))
            && DocumentParser.stripInvisible(null).isEmpty() && DocumentParser.stripInvisible("").isEmpty());
    eq("DocumentParser.normalizeInput: 중간 BOM·제로폭 문자 제거·NBSP→공백 유지", "시급: 10,320원",
        DocumentParser.normalizeInput("시급:\u00a0\uFEFF10,\u200B320원"));
    String midBomDoc = "급여명세서\n사업장명: 카페\n시급: \uFEFF10,320원\n근무시간 09:00~18:00";
    ok("ScanIntake.looksLikeDocument: 중간 BOM이 낀 문서도 문서 후보로 감지", ScanIntake.looksLikeDocument(midBomDoc));

    String h15 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    ok("parseSha256Text: 둘째 줄 첫 글자 BOM·해시와 파일명 사이 BOM도 수용",
        h15.equals(AppUpdater.parseSha256Text("# comment\n\uFEFF" + h15 + "  PayCal-0.1.5.apk"))
            && h15.equals(AppUpdater.parseSha256Text("# c\n" + h15 + "\uFEFF  PayCal-0.1.5.apk"))
            && h15.equals(AppUpdater.parseSha256Text(h15 + "\uFEFF PayCal-0.1.5.apk"))
            && h15.equals(AppUpdater.parseSha256Text("\uFEFF" + h15 + "  PayCal-0.1.5.apk")));

    String numBomJson = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카페\",\"hourlyWage\":\"\uFEFF12000\",\"fivePlus\":\"\uFEFFtrue\"}],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result vNumBom = BackupValidator.validate(numBomJson);
    ok("Json.num/bool 문자열 값의 U+FEFF BOM을 지우고 시급 12000·fivePlus true로 읽는다",
        vNumBom.ok && vNumBom.data.workplaces.get(0).hourlyWage == 12000L && vNumBom.data.workplaces.get(0).fivePlus);
    String midDocBom = "{\"schema\":\"paycal.v1\",\uFEFF\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"\uFEFF카페\",\"hourlyWage\":10320}],\"shifts\":[\"s1\uFEFF\"],\"templates\":[]}";
    BackupValidator.Result vMidDoc = BackupValidator.validate(midDocBom);
    ok("BackupValidator: 문서 중간(토큰 사이) BOM은 JSON 공백처럼 건너뛰고, 문자열 안 U+FEFF는 이름 사본으로 유지",
        vMidDoc.ok && vMidDoc.data.workplaces.get(0).name.equals("\uFEFF카페"));

    boolean rawCtrlRejected = false;
    String rawCtrlMsg = "";
    try {
      Json.parseObject("{\"a\":\"x\ny\"}");
    } catch (IllegalArgumentException e) {
      rawCtrlRejected = true;
      rawCtrlMsg = e.getMessage() == null ? "" : e.getMessage();
    }
    ok("Json.parse: 문자열 안의 이스케이프되지 않은 제어문자(날것 개행)를 손상된 JSON으로 거절(줄·칸 안내)",
        rawCtrlRejected && rawCtrlMsg.contains("제어문자") && rawCtrlMsg.contains("번째 줄"));
    boolean rawNulRejected = false;
    try {
      Json.parseObject("{\"a\":\"x" + (char) 0 + "y\"}");
    } catch (IllegalArgumentException e) {
      rawNulRejected = true;
    }
    ok("Json.parse: 문자열 안 날것 NUL(U+0000)도 거절·이스케이프된 \\n·\\u0000은 그대로 읽는다",
        rawNulRejected && "x\ny".equals(Json.parseObject("{\"a\":\"x\\ny\"}").get("a"))
            && ("x" + (char) 0 + "y").equals(Json.parseObject("{\"a\":\"x\\u0000y\"}").get("a")));
    BackupValidator.Result vRawCtrl = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카\n페\"}],\"shifts\":[],\"templates\":[]}");
    ok("BackupValidator: 날것 제어문자가 든 손상 JSON은 복원 전 사전 검증에서 거부",
        !vRawCtrl.ok && vRawCtrl.errorText().contains("제어문자"));
    ok("Json/BackupValidator 소스 계약: readString 날것 제어문자 거절·num/bool BOM 제거",
        jsonSrc.contains("if (c < 0x20) throw err(\"문자열 안에 이스케이프되지 않은 제어문자가 있습니다\", at);")
            && jsonSrc.contains(".replace(\"\\uFEFF\", \"\").trim()"));
    ok("PayStore.load/decode 경로 유지: 손상 JSON은 예외 없이 기본값/사전 검증 안내로 끝난다",
        storeSrc.contains("Map<String, Object> root = Json.parseObject(Json.stripBom(json));")
            && BackupValidator.validate("{\"schema\":\"paycal.v1\",").ok == false);

    // ---- [4] 4탭 회전·다이얼로그 창 폭·스캔 캐시 잔류 정리·날짜 상세 접근성
    ok("NarrowLayout.dialogWindowWidthDp: 모든 다이얼로그 창 폭 = min(520, 화면−32) — 360=328·599=520·800=520",
        NarrowLayout.dialogWindowWidthDp(360) == 328f && NarrowLayout.dialogWindowWidthDp(599) == 520f
            && NarrowLayout.dialogWindowWidthDp(800) == 520f && NarrowLayout.dialogWindowWidthDp(320) == 288f
            && NarrowLayout.dialogWindowWidthDp(360) > 0
            && narrowSrc.contains("public static float dialogWindowWidthDp(int screenWidthDp)")
            && NarrowLayout.dialogInnerWidthDp(360) == 272f && NarrowLayout.dayDialogInnerWidthDp(360) == 280f);
    ok("MainActivity: 세 다이얼로그 창 폭을 applyDialogWindowWidth로 통일·onConfigurationChanged 뒤 updateActiveDialogWidth 적용",
        countOccurrences(mainSrc, "applyDialogWindowWidth(") >= 4
            && mainSrc.contains("private int dialogWindowWidthPx()")
            && mainSrc.contains("private void applyDialogWindowWidth(Window w)")
            && mainSrc.contains("private void updateActiveDialogWidth()")
            && !mainSrc.contains("Math.min(dp(520), getResources().getDisplayMetrics().widthPixels - dp(32))"));
    int cfgAt15 = mainSrc.indexOf("public void onConfigurationChanged(Configuration newConfig)");
    String cfgSrc15 = cfgAt15 < 0 ? "" : mainSrc.substring(cfgAt15, Math.min(mainSrc.length(), cfgAt15 + 1400));
    ok("onConfigurationChanged: 회전·멀티윈도우에서 다이얼로그 창 폭을 새 화면에 맞춘다(닫지 않음)",
        cfgSrc15.contains("updateActiveDialogWidth();") && !cfgSrc15.contains("activeDialog.dismiss();"));

    ok("스캔 캐시 정리: 상태 없음/되살릴 사진 없음이면 scan_photo.bin 삭제(끊어진 링크 포함)·복원 시 심링크 거부",
        mainSrc.contains("if (f.exists() || AppUpdater.isSymlink(f)) f.delete();")
            && mainSrc.contains("if (AppUpdater.isSymlink(f) || !f.isFile() || f.length() <= 0L || f.length() > 16L * 1024 * 1024) throw new java.io.IOException(\"no scan cache\");"));
    ok("촬영 사본(cache/scans/capture.jpg) 정리: 결과 수신 뒤·종료 시·새 시작 시 clearCapture — 상태 복원 중(카메라 결과 대기)에는 지우지 않음",
        countOccurrences(mainSrc, "ScanProvider.clearCapture(this);") >= 3
            && mainSrc.contains("if (state == null) ScanProvider.clearCapture(this);")
            && mainSrc.contains("if (isFinishing()) ScanProvider.clearCapture(this);")
            && mainSrc.contains("ScanProvider.clearCapture(this);\n      return;\n    }\n    if (requestCode == REQ_SCAN_GALLERY)"));
    ok("날짜 상세 접근성: [삭제]에 근무지·시간 접근성 설명 추가·작은 버튼 최소 터치 높이 48dp",
        mainSrc.contains("del.setContentDescription((w == null ? \"알 수 없는 근무지\" : w.name) + \" \" + s.timeLabel() + \" 근무 삭제\");")
            && mainSrc.contains("dup.setContentDescription(")
            && mainSrc.contains("edit.setContentDescription(")
            && mainSrc.contains("b.setMinHeight(dp(48));") && mainSrc.contains("b.setMinimumHeight(dp(48));")
            && !mainSrc.contains("b.setMinHeight(dp(44));"));
    ok("360dp 날짜 상세: 세 버튼(복제·수정·삭제) 줄 폭 여유 — 최소 폭 56dp × 3 + 간격 12dp ≤ 280dp",
        (56 * 3 + 6 * 2) <= (int) NarrowLayout.dayDialogInnerWidthDp(360));

    // ---- [5] 절대 규칙·버전·문서
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("CHANGELOG v0.1.5 · docs/releases/v0.1.5.md · 이전 v0.1.4 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.5") && read("CHANGELOG.md").contains("## v0.1.4")
            && read("docs/releases/v0.1.5.md").contains("versionCode 15")
            && read("docs/releases/v0.1.5.md").contains("PayCal-0.1.5.apk")
            && read("docs/releases/v0.1.5.md").contains("apkFileIntact") && read("docs/releases/v0.1.5.md").contains("0바이트")
            && read("docs/releases/v0.1.5.md").contains("U+FEFF") && read("docs/releases/v0.1.5.md").contains("삭제"));
    ok("docs/SOURCES.md v0.1.5 절 · README.md v0.1.5 절(심링크·0바이트·U+FEFF·접근성·실기기 미검증)",
        read("docs/SOURCES.md").contains("v0.1.5") && read("README.md").contains("v0.1.5 새 기능")
            && read("README.md").contains("apkFileIntact") && read("README.md").contains("0바이트")
            && read("README.md").contains("U+FEFF") && read("README.md").contains("실기기 미검증"));
    ok("디자인 규칙 유지: 단색 배경·불투명 다이얼로그·5종 아이콘",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && mainSrc.contains("frame.setBackgroundColor(ink(R.color.op_background));")
            && mainSrc.contains("LiquidGlassDrawable.dialog(this)"));
  }

  private static void v016OrphanPartLangBadgesAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String scanIntakeSrc = read("src/dev/warage/paycal/ScanIntake.java");
    String langSrc = read("src/dev/warage/paycal/Lang.java");
    String badgeSrc = read("src/dev/warage/paycal/PaySummaryBadges.java");
    String localOcrSrc = read("src/dev/warage/paycal/LocalOcr.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String ocrSpecSrc = read("src/dev/warage/paycal/OcrSpec.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] 고아 .part 정리 6시간 시간 경계 (AppUpdater.cleanupStaleApks)
    eq("PART_STALE_MS = 6시간(21,600,000ms)", 21_600_000L, AppUpdater.PART_STALE_MS);
    ok("cleanupStaleApks: 2인자 공개 메서드 유지 + 기준 시각(nowMs) 넘기는 3인자 본체 추가",
        updaterSrc.contains("public static int cleanupStaleApks(File dir, String keepName) {")
            && updaterSrc.contains("public static int cleanupStaleApks(File dir, String keepName, long nowMs) {")
            && updaterSrc.contains("return cleanupStaleApks(dir, keepName, System.currentTimeMillis());")
            && updaterSrc.contains("if (nowMs - modified <= PART_STALE_MS) continue;")
            && updaterSrc.contains("if (stalePart && !link) {")
            && updaterSrc.contains("cleanupStaleApks(dir, fileName);"));
    File dir16 = null;
    try {
      dir16 = Files.createTempDirectory("paycal-part16-").toFile();
      long now = 1_800_000_000_000L;
      File keep = new File(dir16, "PayCal-0.1.6.apk");
      File oldApk = new File(dir16, "PayCal-0.1.5.apk");
      File freshSha = new File(dir16, "PayCal-0.1.5.apk.sha256");
      File freshPart = new File(dir16, "PayCal-0.1.7.apk.part");
      File justUnder = new File(dir16, "PayCal-0.1.8.apk.part");
      File exact6h = new File(dir16, "PayCal-0.1.9.apk.part");
      File over6h = new File(dir16, "PayCal-0.2.0.apk.part");
      File future = new File(dir16, "PayCal-0.2.1.apk.part");
      for (File f : new File[] {keep, oldApk, freshSha, freshPart, justUnder, exact6h, over6h, future}) {
        Files.write(f.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      }
      long hour = 60L * 60L * 1000L;
      freshPart.setLastModified(now - 1000L);
      justUnder.setLastModified(now - (6L * hour - 1L));
      exact6h.setLastModified(now - 6L * hour);
      over6h.setLastModified(now - (6L * hour + 1L));
      future.setLastModified(now + hour);
      int removed16 = AppUpdater.cleanupStaleApks(dir16, "PayCal-0.1.6.apk", now);
      ok("cleanupStaleApks 6시간 경계: 6시간+1ms .part·옛 APK·.sha256만 삭제(3개) · 5h59m59.999s·정확히 6시간·최근·미래 시각 .part와 keep APK 보존",
          removed16 == 3 && oldApk.exists() == false && over6h.exists() == false && freshSha.exists() == false
              && keep.isFile() && freshPart.isFile() && justUnder.isFile() && exact6h.isFile() && future.isFile());
      // 기본 2인자 메서드: 최근 .part 보존 · 7시간 전 .part 정리
      File defFresh = new File(dir16, "PayCal-0.2.2.apk.part");
      File defOld = new File(dir16, "PayCal-0.2.3.apk.part");
      Files.write(defFresh.toPath(), "f".getBytes(StandardCharsets.UTF_8));
      Files.write(defOld.toPath(), "o".getBytes(StandardCharsets.UTF_8));
      defOld.setLastModified(System.currentTimeMillis() - 7L * hour);
      int removedDef = AppUpdater.cleanupStaleApks(dir16, "PayCal-0.1.6.apk");
      ok("cleanupStaleApks 기본(현재 시각): 방금 만든 .part 보존·7시간 전 고아 .part 삭제",
          removedDef == 1 && defFresh.isFile() && !defOld.exists() && keep.isFile());
      // storeVerifiedApk: 자기 .part는 rename되고, 다른 최근 .part는 보존·8시간 전 고아는 정리
      File selfPart = new File(dir16, "PayCal-0.2.7.apk.part");
      File recentOther = new File(dir16, "PayCal-0.2.5.apk.part");
      File oldOther = new File(dir16, "PayCal-0.2.7.apk.part");
      Files.write(recentOther.toPath(), "r".getBytes(StandardCharsets.UTF_8));
      Files.write(oldOther.toPath(), "g".getBytes(StandardCharsets.UTF_8));
      oldOther.setLastModified(System.currentTimeMillis() - 8L * hour);
      File stored16 = AppUpdater.storeVerifiedApk(dir16, "PayCal-0.2.7.apk", "bytes-v16".getBytes(StandardCharsets.UTF_8));
      ok("storeVerifiedApk: 자기 .part 남기지 않음 · 다른 최근 .part 보존 · 8시간 전 고아 .part 정리",
          stored16.isFile() && !selfPart.exists() && recentOther.isFile() && !oldOther.exists());
      // 심볼릭 링크 .part는 방금 만든 링크라도 링크 자체만 지운다.
      boolean linkMade = false;
      File linkTarget = new File(dir16, "target.bin");
      Files.write(linkTarget.toPath(), "target".getBytes(StandardCharsets.UTF_8));
      File linkPart = new File(dir16, "PayCal-0.2.7.apk.part");
      try {
        Files.createSymbolicLink(linkPart.toPath(), linkTarget.toPath());
        linkMade = true;
      } catch (UnsupportedOperationException | IOException | SecurityException e) {
        linkMade = false;
      }
      if (linkMade) {
        int removedLink = AppUpdater.cleanupStaleApks(dir16, "PayCal-0.2.7.apk", System.currentTimeMillis());
        ok("cleanupStaleApks: 최근 시각의 .part 심링크도 시각과 무관하게 링크 자체만 삭제(대상 보존)",
            removedLink == 1 && !Files.exists(linkPart.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && linkTarget.isFile());
      } else {
        ok("cleanupStaleApks .part 심링크: 이 파일시스템이 심링크를 지원하지 않아 원본 생략", true);
      }
    } catch (IOException e) {
      ok("cleanupStaleApks v0.1.6 테스트 준비: " + e.getMessage(), false);
    } finally {
      if (dir16 != null) deleteTree(dir16);
    }

    // ---- [2] Lang.format 단일 패스 치환({2} 재치환 방지)
    ok("Lang.format: {0}·{1} 자리표시자 치환 · 인자 안의 {2}는 다시 치환하지 않는다(단일 패스)",
        "목표까지 123원 남음".equals(Lang.format("목표까지 {0}원 남음", "123"))
            && "a{2} · b · c".equals(Lang.format("{0} · {1} · {2}", "a{2}", "b", "c"))
            && "{1}-z".equals(Lang.format("{0}-{1}", "{1}", "z"))
            && "BA".equals(Lang.format("{1}{0}", "A", "B"))
            && "x+x".equals(Lang.format("{0}+{0}", "x")));
    ok("Lang.format 경계: null 템플릿 → 빈 문자열 · null 인자 → 빈 문자열 · 범위 밖/숫자 아님/짝 없는 중괄호는 원문 유지",
        "".equals(Lang.format(null, "x"))
            && "[]".equals(Lang.format("[{0}]", (Object) null))
            && "x {1}".equals(Lang.format("{0} {1}", "x"))
            && "{} {a} {9} {".equals(Lang.format("{} {a} {9} {", "x"))
            && "평범".equals(Lang.format("평범"))
            && "x{0}".equals(Lang.format("x{0}"))
            && "xb".equals(Lang.format("x{01}", "a", "b")));
    ok("Lang.f 기존 %s 템플릿 유지 · 인자의 %s·{0} 재치환 없음",
        "라벨: 값. 눌러서 다시 확인".equals(Lang.f("a11y_check_row", "라벨", "값"))
            && "%s{0} 펼쳐짐".equals(Lang.f("a11y_expanded", "%s{0}"))
            && "새로 고침".equals(Lang.t("a11y_refresh")));
    ok("Lang 소스 계약: static String format(String template, Object... args) · 단일 패스 주석",
        langSrc.contains("static String format(String template, Object... args)")
            && langSrc.contains("sb.append(String.valueOf(a));")
            && langSrc.contains("i = j + 1;"));

    // ---- [3] parseSha256Text 추가 경계: 단독 CR·U+2028/U+2029 줄바꿈·공백/구분자
    String h16 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    String h16b = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210";
    ok("parseSha256Text: 단독 CR 줄바꿈(같은 해시 → 해시, 다른 해시 두 줄 → null)",
        h16.equals(AppUpdater.parseSha256Text(h16 + "  a.apk\r" + h16 + "  b.apk"))
            && AppUpdater.parseSha256Text(h16 + "  a.apk\r" + h16b + "  b.apk") == null);
    ok("parseSha256Text: U+2028/U+2029 줄바꿈(같은 해시 수용·다른 해시 거부·CRLF/LF 혼용)",
        h16.equals(AppUpdater.parseSha256Text(h16 + "  a.apk\u2028" + h16 + "  b.apk"))
            && h16.equals(AppUpdater.parseSha256Text(h16 + "\u2029" + h16))
            && AppUpdater.parseSha256Text(h16 + "\u2028" + h16b) == null
            && h16.equals(AppUpdater.parseSha256Text("# c\r\n\uFEFF" + h16 + "  PayCal-0.1.6.apk\u2029# end\r" + h16)));
    ok("parseSha256Text: U+2028 뒤 깨진 해시 줄도 거부 · U+2028/U+2029만 있는 본문은 null",
        AppUpdater.parseSha256Text(h16 + "\u2028" + "# " + h16b) == null
            && AppUpdater.parseSha256Text("\u2028\u2029") == null);
    ok("parseSha256Text: 전각 공백(U+3000)·NUL은 해시 구분자가 아니라 거부 · 앞뒤 공백/탭/별표·대문자는 수용",
        AppUpdater.parseSha256Text(h16 + "\u3000PayCal-0.1.6.apk") == null
            && AppUpdater.parseSha256Text(h16 + "\u0000PayCal-0.1.6.apk") == null
            && h16.equals(AppUpdater.parseSha256Text("  " + h16.toUpperCase(java.util.Locale.ROOT) + "\tPayCal-0.1.6.apk  "))
            && h16.equals(AppUpdater.parseSha256Text(h16 + "*PayCal-0.1.6.apk"))
            && h16.equals(AppUpdater.parseSha256Text(h16 + "   ")));
    ok("parseSha256Text: 63자·65자 hex·hex+다른 글자(구분자 없음)는 null, 깨진 줄+유효 줄도 null",
        AppUpdater.parseSha256Text(h16.substring(1)) == null
            && AppUpdater.parseSha256Text(h16 + "a") == null
            && AppUpdater.parseSha256Text(h16 + ":f") == null
            && AppUpdater.parseSha256Text(h16 + "x\n" + h16b) == null);

    // ---- [4] Json / PayStore / BackupValidator: U+2028·U+2029, 중간 BOM, 제어문자, 중첩 64, 0바이트
    eq("Json.parse: 문자열 안 U+2028/U+2029는 RFC 8259상 허용 — 원문 그대로 읽는다", "x\u2028y\u2029z",
        Json.parseObject("{\"a\":\"x\u2028y\u2029z\"}").get("a"));
    eq("Json.quote: U+2028/U+2029를 \\u2028·\\u2029 이스케이프로 내보내 한 줄 JSON 유지",
        "\"a\\u2028b\\u2029c\"", Json.quote("a\u2028b\u2029c"));
    ok("Json.quote → Json.parse 왕복: U+2028/U+2029 값 보존 · 출력에 날것 U+2028/U+2029 없음",
        "a\u2028b\u2029c".equals(Json.parse(Json.quote("a\u2028b\u2029c")))
            && Json.quote("a\u2028b\u2029c").indexOf('\u2028') < 0
            && Json.quote("a\u2028b\u2029c").indexOf('\u2029') < 0);
    eq("PayStore.cleanText: U+2028·U+2029를 줄바꿈 \\n으로 정리(탭·줄바꿈 유지)", "a\nb\nc",
        PayStore.cleanText("a\u2028b\u2029c"));
    ok("PayStore.cleanText 멱등: U+2028 정리 뒤 다시 정리해도 같음 · unsafeCharCount가 U+2028/U+2029를 센다",
        "a\nb\n".equals(PayStore.cleanText(PayStore.cleanText("a\u2028b\u2029")))
            && PayStore.unsafeCharCount("a\u2028b\u2029c") == 2
            && PayStore.unsafeCharCount("가\n나\t다") == 0);
    String u28Backup = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카\u2028페\",\"memo\":\"메\u2029모\",\"hourlyWage\":10320}],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result vU28 = BackupValidator.validate(u28Backup);
    ok("BackupValidator: 백업 이름·메모의 U+2028/U+2029를 \\n으로 정리(2개)하고 복원 · 경고에 U+2028·U+2029 안내",
        vU28.ok && vU28.cleanedChars == 2 && "카\n페".equals(vU28.data.workplaces.get(0).name)
            && "메\n모".equals(vU28.data.workplaces.get(0).memo)
            && vU28.warningText().contains("U+2028·U+2029")
            && vU28.summaryText().contains("제어문자·반쪽 이모지 2개 정리"));
    BackupValidator.Result vU28Esc = BackupValidator.validate(
        "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카\\u2028페\"}],\"shifts\":[],\"templates\":[]}");
    ok("BackupValidator: \\u2028 이스케이프로 들어온 줄바꿈도 같은 규칙으로 정리(1개)",
        vU28Esc.ok && vU28Esc.cleanedChars == 1 && "카\n페".equals(vU28Esc.data.workplaces.get(0).name));
    String encU28 = PayStore.encode(vU28.data, "2026-12-26T15:00:00+09:00");
    ok("PayStore.encode: 정리된 데이터에 날것 U+2028/U+2029가 남지 않는다 + 계속 파싱 가능",
        encU28.indexOf('\u2028') < 0 && encU28.indexOf('\u2029') < 0 && BackupValidator.validate(encU28).ok);
    eq("PayStore.csv: U+2028이 든 셀은 따옴표로 감싼다", "\"a\u2028b\"", PayStore.csv("a\u2028b"));
    ok("PayStore.csv/startsLikeFormula: U+2028·U+2029로 시작하면 수식 위험으로 보고 ' 접두 + 따옴표",
        PayStore.startsLikeFormula("\u2028=1+1") && PayStore.startsLikeFormula("\u2029=cmd")
            && ("\"'" + "\u2028=1+1" + "\"").equals(PayStore.csv("\u2028=1+1"))
            && PayStore.csv("\u2029=cmd").startsWith("\"'")
            && PayStore.csv("\u2029=cmd").endsWith("\""));
    Json.ParseException u28Err = null;
    try {
      Json.parse("{\"a\":1\u2028\"b\":}");
    } catch (Json.ParseException e) {
      u28Err = e;
    }
    ok("Json 문법 오류 줄·칸: U+2028도 줄바꿈으로 세어 2번째 줄로 안내",
        u28Err != null && u28Err.getMessage().contains("2번째 줄"));
    ok("Json 중간 토큰 BOM·문자열 안 BOM 유지·Json.num/bool 문자열 BOM 제거",
        Long.valueOf(1L).equals(Json.parseObject("{\uFEFF\"a\"\uFEFF:\uFEFF1\uFEFF}").get("a"))
            && "a\uFEFFb".equals(Json.parseObject("{\"a\uFEFFb\":1,\"c\":\"a\uFEFFb\"}").get("c"))
            && Json.parse("[\uFEFF1,\uFEFF2]").toString().equals("[1, 2]")
            && Json.num(Json.parseObject("{\"n\":\"\uFEFF12\uFEFF000\"}"), "n", -1L) == 12000L
            && Json.bool(Json.parseObject("{\"b\":\" \uFEFF1 \uFEFF\"}"), "b", false));
    ok("Json 문자열 안 날것 제어문자(U+001F) 거절 · DEL·U+FFFE·U+FFFF은 파싱 뒤 cleanText가 제거(3개)",
        throwsIllegal(() -> Json.parseObject("{\"a\":\"x\u001fy\"}"))
            && "abcd".equals(PayStore.cleanText("a\u007Fb\uFFFEc\uFFFFd"))
            && PayStore.unsafeCharCount("a\u007Fb\uFFFEc\uFFFFd") == 3
            && "x".equals(Json.parseObject("{\"a\":\"x\\u001f\"}").get("a").toString().substring(0, 1)));
    StringBuilder a64 = new StringBuilder();
    StringBuilder a65 = new StringBuilder();
    StringBuilder o64 = new StringBuilder();
    StringBuilder o65 = new StringBuilder();
    for (int i = 0; i < 64; i++) {
      a64.append('[');
      o64.append("{\"a\":");
    }
    o64.append('1');
    for (int i = 0; i < 64; i++) {
      a64.append(']');
      o64.append('}');
    }
    for (int i = 0; i < 65; i++) {
      a65.append('[');
      o65.append("{\"a\":");
    }
    o65.append('1');
    for (int i = 0; i < 65; i++) {
      a65.append(']');
      o65.append('}');
    }
    StringBuilder mix64 = new StringBuilder();
    StringBuilder mix65 = new StringBuilder();
    for (int i = 0; i < 32; i++) {
      mix64.append("[{\"a\":");
      mix65.append("[{\"a\":");
    }
    mix64.append('1');
    mix65.append("[1]");
    for (int i = 0; i < 32; i++) {
      mix64.append("}]");
      mix65.append("}]");
    }
    Json.ParseException deep65 = null;
    Json.ParseException deep65o = null;
    Json.ParseException deep65m = null;
    try {
      Json.parse(a65.toString());
    } catch (Json.ParseException e) {
      deep65 = e;
    } catch (Throwable t) {
      ok("Json 중첩 65 배열: StackOverflowError가 아니라 ParseException이어야 한다 — " + t, false);
    }
    try {
      Json.parse(o65.toString());
    } catch (Json.ParseException e) {
      deep65o = e;
    } catch (Throwable t) {
      ok("Json 중첩 65 객체: StackOverflowError가 아니라 ParseException이어야 한다 — " + t, false);
    }
    try {
      Json.parse(mix65.toString());
    } catch (Json.ParseException e) {
      deep65m = e;
    } catch (Throwable t) {
      ok("Json 중첩 65 혼합: StackOverflowError가 아니라 ParseException이어야 한다 — " + t, false);
    }
    ok("Json 중첩 깊이 64 경계: 64단계 배열·객체·혼합(32+32)은 파싱 OK",
        Json.parse(a64.toString()) instanceof List && Json.parse(o64.toString()) instanceof Map
            && Json.parse(mix64.toString()) instanceof List);
    ok("Json 중첩 깊이 64 경계: 65단계 배열·객체·혼합 모두 거부('중첩이 너무 깊습니다'·'최대 64')",
        deep65 != null && deep65.getMessage().contains("중첩이 너무 깊습니다") && deep65.getMessage().contains("최대 64")
            && deep65o != null && deep65o.getMessage().contains("중첩이 너무 깊습니다")
            && deep65m != null && deep65m.getMessage().contains("중첩이 너무 깊습니다"));
    BackupValidator.Result vDeep64 = BackupValidator.validate(
        "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"x\":" + repeat("[", 63) + repeat("]", 63)
            + ",\"workplaces\":[],\"shifts\":[],\"templates\":[]}");
    BackupValidator.Result vDeep65 = BackupValidator.validate(
        "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"x\":" + repeat("[", 64) + repeat("]", 64)
            + ",\"workplaces\":[],\"shifts\":[],\"templates\":[]}");
    ok("BackupValidator 중첩 경계: 루트 객체 1 + 배열 63(총 64) 통과 · 배열 64(총 65) 거부 + 중첩 안내",
        vDeep64.ok && !vDeep65.ok && vDeep65.errorText().contains("중첩이 너무 깊습니다") && vDeep65.errorText().contains("최대 64"));
    boolean emptyReadOk = false;
    try {
      emptyReadOk = BackupValidator.readAll(new ByteArrayInputStream(new byte[0]), 1024).length == 0
          && ScanIntake.readLimited(new ByteArrayInputStream(new byte[0]), 1024).length == 0;
    } catch (IOException e) {
      emptyReadOk = false;
    }
    boolean nullReadRejected = false;
    boolean zeroCapRejected = false;
    try {
      BackupValidator.readAll(null, 10);
    } catch (IOException e) {
      nullReadRejected = e.getMessage().contains("열 수 없습니다");
    }
    try {
      BackupValidator.readAll(new ByteArrayInputStream(new byte[1]), 0);
    } catch (IOException e) {
      zeroCapRejected = e.getMessage().contains("너무 큽니다");
    }
    ok("0바이트 스트림·빈 파일: readAll·readLimited 즉시 EOF(0바이트) · null 스트림·상한 0 거부",
        emptyReadOk && nullReadRejected && zeroCapRejected);

    // ---- [5] ShiftSearch·RecentMonths·WeeklyAudit: 대량·윤년·해 넘김 정합성
    PayData bulk = new PayData();
    bulk.workplaces.add(baseWorkplace("w1", "카페", 10320));
    bulk.workplaces.add(baseWorkplace("w2", "편의점", 10700));
    for (int day = 1; day <= 29; day++) {
      for (int k = 0; k < 60; k++) {
        String wid = (k % 2 == 0) ? "w1" : "w2";
        int start = 540 + (k % 10) * 30;
        Shift s = new Shift("b" + day + "_" + k, wid, String.format("2028-02-%02d", day), start, start + 180, 0);
        s.memo = (k == 0) ? "대타" : ("메모" + k);
        bulk.shifts.add(s);
      }
    }
    Shift leapShift16 = new Shift("bleap", "w1", "2028-02-29", 540, 1020, 0);
    leapShift16.memo = "대타 윤년";
    bulk.shifts.add(leapShift16);
    Shift marchShift16 = new Shift("bmar", "w1", "2028-03-01", 540, 1020, 0);
    marchShift16.memo = "대타";
    bulk.shifts.add(marchShift16);
    long tSearch0 = System.currentTimeMillis();
    ShiftSearch.Result sr = ShiftSearch.search(bulk, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1), null, "대타");
    long searchMs = System.currentTimeMillis() - tSearch0;
    ok("ShiftSearch 대량(1,742건·윤년 2/29 포함): '대타' 30건(29일+윤일)·5,700분·29일·3/1 기간 밖 제외·정렬",
        sr.periodShifts == 1741 && sr.hits.size() == 30 && sr.minutes == 5700 && sr.workedDays == 29
            && sr.hits.get(0).date.equals(LocalDate.of(2028, 2, 1))
            && sr.hits.get(sr.hits.size() - 1).date.equals(LocalDate.of(2028, 2, 29))
            && sr.hits.get(sr.hits.size() - 1).shift.id.equals("bleap")
            && sr.estimatedGross == 980400L && searchMs < 3000L);
    ShiftSearch.Result srDate = ShiftSearch.search(bulk, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1), null, "2028-02-29");
    ShiftSearch.Result srW2 = ShiftSearch.search(bulk, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1), "w2", "대타");
    ok("ShiftSearch 기간·필터 경계: 날짜 검색 2/29은 61건 · w2 필터는 대타 0건 · 필터 건수 870건",
        srDate.hits.size() == 61 && srW2.hits.isEmpty() && srW2.periodShifts == 870);
    String longQuery = repeat("가", 100);
    ok("ShiftSearch 검색어 80자 상한 · 빈 검색어·null 데이터 안전",
        ShiftSearch.normalizeQuery(longQuery).length() == 80
            && !ShiftSearch.search(bulk, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1), null, "  ").hasQuery()
            && ShiftSearch.search(null, null, null, null, "x").hits.isEmpty());

    RecentMonths.Trend tr6 = RecentMonths.of(list(baseWorkplace("w1", "카페", 10320)), null, 1, null, 2027, 1, 6);
    ok("RecentMonths 해 넘김 6개월: 2026-08~2027-01 · 짧은 이름 '26년 12월' · 제목 범위",
        tr6.months.size() == 6 && tr6.months.get(0).year == 2026 && tr6.months.get(0).month == 8
            && tr6.months.get(5).year == 2027 && tr6.months.get(5).month == 1
            && "26년 12월".equals(tr6.months.get(4).shortLabel(2027))
            && "최근 6개월 추이 · 2026년 8월~2027년 1월".equals(tr6.title()));
    RecentMonths.Trend trBulk = RecentMonths.of(bulk.workplaces, bulk.shifts, 1, null, 2028, 2, 6);
    RecentMonths.Trend trBulk12 = RecentMonths.of(bulk.workplaces, bulk.shifts, 1, null, 2028, 2, 99);
    RecentMonths.Trend trBulkZero = RecentMonths.of(bulk.workplaces, bulk.shifts, 1, null, 2028, 2, 0);
    ok("RecentMonths 대량·윤년: 2028-02 기간 2/1~3/1에 1,741건·313,680분 · 연간 2028 누적 1,742건·314,160분(3/1 포함)",
        trBulk.months.get(5).from.equals(LocalDate.of(2028, 2, 1))
            && trBulk.months.get(5).toExclusive.equals(LocalDate.of(2028, 3, 1))
            && trBulk.months.get(5).shiftCount == 1741 && trBulk.months.get(5).minutes == 313680
            && trBulk.annualYear == 2028 && trBulk.annualShiftCount == 1742 && trBulk.annualMinutes == 314160
            && trBulk.recordedMonths == 1 && trBulk.bestMonth == trBulk.months.get(5));
    ok("RecentMonths 개월 수 경계: 0/음수 → 6개월 · 99 → 12개월(2027-03~2028-02, 해 넘김 포함)",
        trBulkZero.months.size() == 6 && trBulk12.months.size() == 12
            && trBulk12.months.get(0).year == 2027 && trBulk12.months.get(0).month == 3
            && trBulk12.months.get(11).month == 2);
    RecentMonths.Trend trStart28 = RecentMonths.of(bulk.workplaces, bulk.shifts, 28, null, 2028, 2, 1);
    ok("RecentMonths 정산 시작일 28·윤년 2월: 2028-02-28~2028-03-28(윤일 2/29 포함) · 기간 안 근무만",
        trStart28.months.get(0).from.equals(LocalDate.of(2028, 2, 28))
            && trStart28.months.get(0).toExclusive.equals(LocalDate.of(2028, 3, 28))
            && trStart28.months.get(0).shiftCount == 122 && trStart28.months.get(0).minutes == 120 * 180 + 480 + 480);

    List<Shift> leapWeekShifts = new ArrayList<>();
    LocalDate weekMon = LocalDate.of(2028, 2, 28); // 월요일
    for (int i = 0; i < 5; i++) {
      leapWeekShifts.add(new Shift("lw" + i, "w1", weekMon.plusDays(i).toString(), 540, 780, 0)); // 4시간 × 5일 = 20h
    }
    LocalDate[] feb28 = PayCycle.rangeFor(2028, 2, 1);
    LocalDate[] mar28 = PayCycle.rangeFor(2028, 3, 1);
    PayCalculator.Result rFebLeap = PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10700)), leapWeekShifts, feb28[0], feb28[1]);
    PayCalculator.Result rMarLeap = PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10700)), leapWeekShifts, mar28[0], mar28[1]);
    WeeklyAudit.Summary waFeb = WeeklyAudit.of(rFebLeap, list(baseWorkplace("w1", "카페", 10700)));
    WeeklyAudit.Summary waMar = WeeklyAudit.of(rMarLeap, list(baseWorkplace("w1", "카페", 10700)));
    ok("WeeklyAudit 윤년 주(2028-02-28~03-05): 일요일이 속한 3월 정산에 주휴 42,800원(20h) · 2월 정산에는 0원",
        rMarLeap.weeklyAllowance == 42800L && rFebLeap.weeklyAllowance == 0L
            && waMar.earned == 42800L && waFeb.earned == 0L);
    List<Shift> yearEndShifts = new ArrayList<>();
    LocalDate dec28Mon = LocalDate.of(2026, 12, 28);
    for (int i = 0; i < 5; i++) {
      yearEndShifts.add(new Shift("ye" + i, "w1", dec28Mon.plusDays(i).toString(), 540, 780, 0));
    }
    LocalDate[] dec26 = PayCycle.rangeFor(2026, 12, 1);
    LocalDate[] jan27 = PayCycle.rangeFor(2027, 1, 1);
    PayCalculator.Result rDec26 = PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10320)), yearEndShifts, dec26[0], dec26[1]);
    PayCalculator.Result rJan27 = PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10320)), yearEndShifts, jan27[0], jan27[1]);
    ok("WeeklyAudit 해 넘김 주(2026-12-28~2027-01-03): 2027-01 정산에만 주휴 41,280원 · 2026-12 정산 0원",
        rJan27.weeklyAllowance == 41280L && rDec26.weeklyAllowance == 0L);
    long tAudit0 = System.currentTimeMillis();
    PayCalculator.Result rBulkFeb = PayCalculator.calculate(bulk.workplaces, bulk.shifts, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1));
    WeeklyAudit.Summary waBulk = WeeklyAudit.of(rBulkFeb, bulk.workplaces);
    long auditMs = System.currentTimeMillis() - tAudit0;
    boolean waBulkOk = !waBulk.weeks.isEmpty() && waBulk.weeks.size() == rBulkFeb.weeks.size();
    for (WeeklyAudit.Week w : waBulk.weeks) {
      if (w.status < WeeklyAudit.STATUS_EMPTY || w.status > WeeklyAudit.STATUS_NO_WAGE) waBulkOk = false;
    }
    ok("WeeklyAudit 대량(1,741건·두 근무지): 주차 수 일치·상태 값 유효·받은 주휴 합계 == 계산 합계·빠른 처리",
        waBulkOk && waBulk.earned == rBulkFeb.weeklyAllowance && waBulk.earned > 0 && auditMs < 3000L);

    // ---- [6] OCR 메모리/예외 처리·실패 안내 문구 일관성 (OcrSpec·LocalOcr·GeminiOcr·MainActivity)
    ok("OcrSpec 공통 OCR 문구 3종: 빈 결과·메모리 부족·기본 실패 문장이 서로 다르고 비어 있지 않다",
        OcrSpec.EMPTY_TEXT_MESSAGE.contains("사진에서 글자를 찾지 못했습니다")
            && OcrSpec.EMPTY_TEXT_MESSAGE.endsWith("기기 기본 글자 추출을 이용해 주세요")
            && OcrSpec.OOM_MESSAGE.equals("사진이 너무 커서 메모리가 부족합니다. 사진을 조금 작게 다시 찍어 보세요")
            && OcrSpec.DEFAULT_FAILURE_MESSAGE.equals("사진에서 글자를 읽지 못했습니다"));
    ok("OcrMessages.describe/unavailable: null·OOM·사유 없음·일반 예외·엔진 없음(빈 메시지 포함) 모두 공통 문구 사용",
        OcrSpec.DEFAULT_FAILURE_MESSAGE.equals(OcrMessages.describe(null))
            && OcrSpec.OOM_MESSAGE.equals(OcrMessages.describe(new OutOfMemoryError("oom")))
            && "엔진 없음".equals(OcrMessages.unavailable("엔진 없음"))
            && OcrSpec.DEFAULT_FAILURE_MESSAGE.equals(OcrMessages.unavailable("  "))
            && OcrSpec.DEFAULT_FAILURE_MESSAGE.equals(OcrMessages.unavailable(null))
            && (OcrSpec.DEFAULT_FAILURE_MESSAGE + ": 디스크").equals(OcrMessages.describe(new IOException("디스크")))
            && (OcrSpec.DEFAULT_FAILURE_MESSAGE + ": IOException").equals(OcrMessages.describe(new IOException()))
            && !read("src/dev/warage/paycal/OcrMessages.java").contains("import android."));
    ok("GeminiOcr.parseResponse: 빈 응답 안내는 로컬 OCR과 같은 EMPTY_TEXT_MESSAGE · 서버 메시지의 U+2028은 한 줄로 뭉갠다",
        OcrSpec.EMPTY_TEXT_MESSAGE.equals(GeminiOcr.parseResponse(200, "{\"candidates\":[]}").error)
            && OcrSpec.EMPTY_TEXT_MESSAGE.equals(GeminiOcr.parseResponse(200, "{\"candidates\":[{\"finishReason\":\"STOP\"}]}").error)
            && GeminiOcr.parseResponse(400, "{\"error\":{\"message\":\"bad\u2028line\u2029here\"}}").error.contains("bad line here")
            && GeminiOcr.parseResponse(400, "{\"error\":{\"message\":\"bad\u2028line\u2029here\"}}").error.indexOf('\u2028') < 0);
    String key256 = repeat("a", 256);
    String key257 = repeat("a", 257);
    ok("GeminiOcr 키 길이 경계: 7자 거부·8자 허용·256자 허용·257자 거부 · 공백·한글 거부",
        GeminiOcr.keyProblem(repeat("a", 7)) != null && GeminiOcr.keyProblem(repeat("a", 8)) == null
            && GeminiOcr.keyProblem(key256) == null && GeminiOcr.keyProblem(key257) != null
            && GeminiOcr.keyProblem("한글키한글키한글") != null && GeminiOcr.keyProblem(null) != null);
    ok("LocalOcr 메모리 방어: prepare가 ARGB 사본·축소/확대 실패(OutOfMemoryError) 때 중간 비트맵을 정리하고 원본으로 계속",
        countOccurrences(localOcrSrc, "catch (OutOfMemoryError oom)") >= 2
            && localOcrSrc.contains("if (argb != source && !argb.isRecycled()) argb.recycle();\n        return source;")
            && localOcrSrc.contains("if (argb != null && argb != source && argb != scaled && !argb.isRecycled()) argb.recycle();") == false
            && localOcrSrc.contains("if (argb != source && argb != scaled && !argb.isRecycled()) argb.recycle();"));
    ok("LocalOcr recognize: api.recycle() 실패(Throwable)가 원래 예외를 가리지 않게 · prepared.recycle도 안전하게",
        localOcrSrc.contains("try {\n          api.recycle();\n        } catch (Throwable ignored)")
            && localOcrSrc.contains("catch (Throwable ignored) {\n          // v0.1.6: recycle 실패")
            && localOcrSrc.contains("catch (RuntimeException ignored) {\n        }\n      }\n    }"));
    ok("GeminiOcr: OutOfMemoryError를 Result(false, OOM_MESSAGE)로 돌려주고 빈 결과는 OcrSpec.EMPTY_TEXT_MESSAGE",
        geminiSrc.contains("return new Result(false, \"\", OcrSpec.EMPTY_TEXT_MESSAGE, status);")
            && geminiSrc.contains("} catch (OutOfMemoryError e) {")
            && geminiSrc.contains("return new Result(false, \"\", OcrSpec.OOM_MESSAGE, 0);")
            && geminiSrc.contains("replaceAll(\"[\\\\s\\\\u2028\\\\u2029]+\", \" \")"));
    ok("MainActivity OCR 문구 일관성: 로컬·Gemini 빈 결과 모두 OcrSpec.EMPTY_TEXT_MESSAGE · OOM OcrSpec.OOM_MESSAGE · 기본 실패 공통",
        countOccurrences(mainSrc, "error = OcrSpec.EMPTY_TEXT_MESSAGE;") >= 2
            && mainSrc.contains("if (t instanceof OutOfMemoryError) {\n          error = OcrSpec.OOM_MESSAGE;")
            && mainSrc.contains("ocrStatus = error == null ? OcrSpec.EMPTY_TEXT_MESSAGE : error;")
            && mainSrc.contains("toast(OcrSpec.DEFAULT_FAILURE_MESSAGE);")
            && !mainSrc.contains("Gemini API가 사진에서 글자를 찾지 못했습니다"));
    ok("LocalOcr 소스 계약: describeFailure가 OcrMessages에 위임 · prepare OOM 방어 · encodeJpeg null 방어",
        localOcrSrc.contains("if (t instanceof OcrUnavailableException) return OcrMessages.unavailable(t.getMessage());")
            && localOcrSrc.contains("return OcrMessages.describe(t);")
            && localOcrSrc.contains("Bitmap prepared = prepare(source);\n    if (prepared == null) return null;")
            && ocrSpecSrc.contains("public static final String EMPTY_TEXT_MESSAGE ="));
    ok("PhotoOrientation 경계: normalize(0/-1/9/Integer.MIN·MAX) → 1 · 1~8 회전/반전/축 교환 표 유지 · 0·음수 크기 그대로",
        PhotoOrientation.normalize(0) == 1 && PhotoOrientation.normalize(-1) == 1 && PhotoOrientation.normalize(9) == 1
            && PhotoOrientation.normalize(Integer.MIN_VALUE) == 1 && PhotoOrientation.normalize(Integer.MAX_VALUE) == 1
            && PhotoOrientation.rotationDegrees(-7) == 0 && PhotoOrientation.rotationDegrees(6) == 90
            && PhotoOrientation.rotationDegrees(8) == 270 && PhotoOrientation.mirrorAfterRotation(5)
            && !PhotoOrientation.mirrorAfterRotation(6) && PhotoOrientation.swapsAxes(8)
            && PhotoOrientation.uprightWidth(6, 4000, 3000) == 3000 && PhotoOrientation.uprightHeight(6, 4000, 3000) == 4000
            && PhotoOrientation.uprightWidth(1, 4000, 3000) == 4000
            && PhotoOrientation.uprightWidth(6, 0, 0) == 0 && PhotoOrientation.uprightHeight(6, -1, -2) == -1);

    // ---- [7] 실용 개선: 급여·통계 요약 배지 (PaySummaryBadges + MainActivity)
    ok("PaySummaryBadges.goal: 목표 0/음수 → 배지 없음",
        PaySummaryBadges.goal(0L, 100L) == null && PaySummaryBadges.goal(-5L, 100L) == null);
    PaySummaryBadges.Badge gRemain = PaySummaryBadges.goal(2_000_000L, 1_000_000L);
    PaySummaryBadges.Badge gExact = PaySummaryBadges.goal(2_000_000L, 2_000_000L);
    PaySummaryBadges.Badge gOver = PaySummaryBadges.goal(2_000_000L, 2_150_000L);
    ok("PaySummaryBadges.goal 미달: '목표까지 1,000,000원 남음' · PRIMARY · 접근성에 50%",
        gRemain != null && "목표까지 1,000,000원 남음".equals(gRemain.text)
            && gRemain.tone == PaySummaryBadges.TONE_PRIMARY && gRemain.a11y.contains("50%")
            && gRemain.a11y.contains("1,000,000원 남음"));
    ok("PaySummaryBadges.goal 정확히 달성: '목표 달성 · 100%' · SUCCESS · 초과: '목표 +150,000원 초과' · SUCCESS",
        gExact != null && "목표 달성 · 100%".equals(gExact.text) && gExact.tone == PaySummaryBadges.TONE_SUCCESS
            && gOver != null && "목표 +150,000원 초과".equals(gOver.text)
            && gOver.tone == PaySummaryBadges.TONE_SUCCESS && gOver.a11y.contains("107%"));
    PaySummaryBadges.Badge gHuge = PaySummaryBadges.goal(Long.MAX_VALUE, 0L);
    ok("PaySummaryBadges.goal Long.MAX_VALUE 목표: 음수 없이 남은 금액 표시 · Lang.format 문구와 일치",
        gHuge != null && gHuge.text.equals(Lang.format("목표까지 {0}원 남음", PayRules.won(Long.MAX_VALUE)))
            && gHuge.text.contains("남음") && !gHuge.text.startsWith("-"));
    Workplace bw = baseWorkplace("w1", "카페", 10320);
    LocalDate bd16 = LocalDate.of(2026, 12, 7);
    List<Shift> bShifts = oneShift("w1", "2026-12-07", 540, 1020);
    PayStats stEq = PayStats.of(PayCalculator.calculate(list(bw), bShifts, bd16, bd16.plusDays(1)), bShifts, null);
    PayStats stHigh = PayStats.of(PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10500)), bShifts, bd16, bd16.plusDays(1)), bShifts, null);
    PayStats stLow = PayStats.of(PayCalculator.calculate(list(baseWorkplace("w1", "카페", 10000)), bShifts, bd16, bd16.plusDays(1)), bShifts, null);
    PayStats stNoRec = PayStats.of(PayCalculator.calculate(list(bw), new ArrayList<Shift>(), bd16, bd16.plusDays(1)), new ArrayList<Shift>(), null);
    PayStats stZeroWage = PayStats.of(PayCalculator.calculate(list(baseWorkplace("w1", "카페", 0)), bShifts, bd16, bd16.plusDays(1)), bShifts, null);
    PaySummaryBadges.Badge mEq = PaySummaryBadges.minWage(stEq);
    PaySummaryBadges.Badge mHigh = PaySummaryBadges.minWage(stHigh);
    PaySummaryBadges.Badge mLow = PaySummaryBadges.minWage(stLow);
    ok("PaySummaryBadges.minWage: 최저임금과 같으면 '최저임금 충족 · 100%' · 높으면 102% · SUCCESS, 접근성은 통계 문장",
        mEq != null && "최저임금 충족 · 100%".equals(mEq.text) && mEq.tone == PaySummaryBadges.TONE_SUCCESS
            && mEq.a11y.equals(stEq.minWageSentence())
            && mHigh != null && "최저임금 충족 · 102%".equals(mHigh.text) && mHigh.tone == PaySummaryBadges.TONE_SUCCESS);
    ok("PaySummaryBadges.minWage: 1원이라도 낮으면 '최저임금 미달 · 97%' · WARNING, 기록 없음·시급 0·null은 배지 없음",
        mLow != null && "최저임금 미달 · 97%".equals(mLow.text) && mLow.tone == PaySummaryBadges.TONE_WARNING
            && mLow.a11y.equals(stLow.minWageSentence())
            && PaySummaryBadges.minWage(stNoRec) == null && PaySummaryBadges.minWage(stZeroWage) == null
            && PaySummaryBadges.minWage(null) == null);
    List<PaySummaryBadges.Badge> both = PaySummaryBadges.of(2_000_000L, 1_000_000L, stLow);
    List<PaySummaryBadges.Badge> goalOnly = PaySummaryBadges.of(2_000_000L, 1_000_000L, stNoRec);
    List<PaySummaryBadges.Badge> wageOnly = PaySummaryBadges.of(0L, 1_000_000L, stLow);
    ok("PaySummaryBadges.of: 목표→최저임금 순서로 모으고 없는 배지는 빼며, 둘 다 없으면 빈 목록",
        both.size() == 2 && both.get(0).text.equals(gRemain.text) && both.get(0).tone == PaySummaryBadges.TONE_PRIMARY
            && both.get(1).tone == PaySummaryBadges.TONE_WARNING
            && goalOnly.size() == 1 && wageOnly.size() == 1 && wageOnly.get(0).tone == PaySummaryBadges.TONE_WARNING
            && PaySummaryBadges.of(0L, 0L, stNoRec).isEmpty());
    ok("PaySummaryBadges 소스: Lang.format 자리표시자 문구 · PayRules.won 금액 · 순수 Java(Android import 없음)",
        badgeSrc.contains("Lang.format(\"목표까지 {0}원 남음\", PayRules.won(remaining))")
            && badgeSrc.contains("Lang.format(\"최저임금 충족 · {0}%\", st.minWageRatioPercent)")
            && badgeSrc.contains("Lang.format(\"최저임금 미달 · {0}%\", st.minWageRatioPercent)")
            && !badgeSrc.contains("import android."));
    ok("MainActivity 급여·통계 요약 배지: 정산 요약 카드에 addSummaryBadges 호출 · tag() 배지 · 성공/경고 컨테이너 색 · 접근성 설명",
        mainSrc.contains("addSummaryBadges(sum, GoalProgress.totalGoal(data.workplaces, payFilter), r.net, PayStats.of(r, data.shifts, payFilter));")
            && mainSrc.contains("private void addSummaryBadges(LinearLayout card, long goal, long net, PayStats st)")
            && mainSrc.contains("java.util.List<PaySummaryBadges.Badge> badges = PaySummaryBadges.of(goal, net, st);")
            && mainSrc.contains("TextView badge = tag(b.text, fg, bg);")
            && mainSrc.contains("badge.setContentDescription(b.a11y);")
            && mainSrc.contains("fg = R.color.op_success;\n          bg = R.color.op_success_container;")
            && mainSrc.contains("fg = R.color.op_warning;\n          bg = R.color.op_warning_container;")
            && mainSrc.indexOf("addSummaryBadges(sum, ") < mainSrc.indexOf("LinearLayout sums = horizontal();"));
    ok("디자인 규칙 유지: 단색 배경·불투명 다이얼로그·5종 아이콘·권한 2개 · 요약 배지는 기존 팔레트 토큰만 사용",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && countOccurrences(manifest, "<uses-permission ") == 2
            && read("res/values/colors.xml").contains("op_success_container")
            && read("res/values-night/colors.xml").contains("op_success_container")
            && read("res/values/colors.xml").contains("op_warning_container")
            && read("res/values-night/colors.xml").contains("op_warning_container"));

    // ---- [8] 버전·문서·릴리스 준비 (v0.1.6)
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    ok("CHANGELOG v0.1.6 · docs/releases/v0.1.6.md · 이전 v0.1.5 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.6") && read("CHANGELOG.md").contains("## v0.1.5")
            && read("docs/releases/v0.1.6.md").contains("versionCode 16")
            && read("docs/releases/v0.1.6.md").contains("PayCal-0.1.6.apk")
            && read("docs/releases/v0.1.6.md").contains("6시간")
            && read("docs/releases/v0.1.6.md").contains("Lang.format")
            && read("docs/releases/v0.1.6.md").contains("U+2028")
            && read("docs/releases/v0.1.6.md").contains("PaySummaryBadges")
            && read("docs/releases/v0.1.6.md").contains("실기기 미검증"));
    ok("docs/SOURCES.md 14절(v0.1.6) · README.md v0.1.6 절(고아 .part·Lang.format·요약 배지·실기기 미검증)",
        read("docs/SOURCES.md").contains("## 14.") && read("docs/SOURCES.md").contains("v0.1.6")
            && read("docs/SOURCES.md").contains("PART_STALE_MS")
            && read("README.md").contains("v0.1.6 새 기능") && read("README.md").contains("6시간")
            && read("README.md").contains("Lang.format") && read("README.md").contains("요약 배지")
            && read("README.md").contains("U+2028") && read("README.md").contains("실기기 미검증"));
  }

  private static void v017QuoteAsciiNofollowBackupStampAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String docSrc = read("src/dev/warage/paycal/DocumentParser.java");
    String dateSrc = read("src/dev/warage/paycal/DateTimeInput.java");
    String glassSrc = read("src/dev/warage/paycal/GlassOpacity.java");
    String localOcrSrc = read("src/dev/warage/paycal/LocalOcr.java");
    String badgeSrc = read("src/dev/warage/paycal/PaySummaryBadges.java");
    String stampSrc = read("src/dev/warage/paycal/BackupStamp.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater 따옴표 짝(닫힌 인용부호 뒤 홀로 남은 따옴표 = prevSig 버그) — HTML5 속성 규칙
    String prevSig1 = "<a x=\"1\" \"><a href=\"/x/releases/tag/v0.1.0\">x</a><link rel=\"canonical\" href=\"/x/releases/tag/v0.0.9\">";
    String prevSig2 = "<a x=\"1\" \"><link href=\"/x/releases/tag/v0.1.0\"><link rel=\"canonical\" href=\"/x/releases/tag/v0.0.9\">";
    String prevSig3 = "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.0\" x=\"1\" \" >";
    eq("prevSig: <a x=\"1\" \"> 뒤 링크(v0.1.0)와 canonical(v0.0.9) — 앞 링크에 canonical을 삼키지 않아 v0.0.9",
        "v0.0.9", AppUpdater.tagFromHtml(prevSig1));
    eq("prevSig: 요소 경계가 바로 이어지는 단순형도 canonical v0.0.9", "v0.0.9", AppUpdater.tagFromHtml(prevSig2));
    eq("prevSig: 닫힌 따옴표 뒤 홀로 남은 따옴표가 요소 안에 있어도 canonical v0.1.0 유지", "v0.1.0", AppUpdater.tagFromHtml(prevSig3));
    String prevSigBrief = "<a x=\"1\" \"><link rel=\"canonical\" href=\"/x/releases/tag/v0.1.0\"><meta property=\"og:url\" content=\"/x/releases/tag/v0.0.9\">";
    eq("prevSig 예시: <a x=\"1\" \"><link canonical v0.1.0><meta og:url v0.0.9> → canonical v0.1.0", "v0.1.0", AppUpdater.tagFromHtml(prevSigBrief));
    boolean prevSigChunks = true;
    for (int chunk = 1; chunk <= 40; chunk++) {
      if (!"v0.0.9".equals(readTagChunked(prevSig1, chunk, 4096))) prevSigChunks = false;
      if (!"v0.1.0".equals(readTagChunked(prevSigBrief, chunk, 4096))) prevSigChunks = false;
    }
    ok("prevSig: readHtmlTag도 1~40바이트 모든 청크 경계에서 tagFromHtml과 같은 결과", prevSigChunks);
    ok("prevSig 정상 따옴표 유지: title='a>b'·홑따옴표 rel·'=' 앞뒤 공백·따옴표 없는 값 뒤 따옴표",
        "v0.1.0".equals(AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.1\">old</a><link rel=\"canonical\" title=\"a>b\" href=\"/x/releases/tag/v0.1.0\">"))
            && "v0.1.0".equals(AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.1\">old</a><link href='/x/releases/tag/v0.1.0' title='a>b' rel='canonical'>"))
            && "v0.1.0".equals(AppUpdater.tagFromHtml("<link rel = \"canonical\" href = \"/x/releases/tag/v0.1.0\">"))
            && "v0.1.0".equals(AppUpdater.tagFromHtml("<link rel=canonical href=/x/releases/tag/v0.1.0 title=\"x\">")));
    ok("AppUpdater 소스: HTML5 속성 상태 기계(attrStep·ATTR_DQ/SQ/EQ·elementAttrStateAt) 사용",
        updaterSrc.contains("private static int attrStep(int state, int c)")
            && updaterSrc.contains("private static final int ATTR_DQ = 1;")
            && updaterSrc.contains("private static final int ATTR_SQ = 2;")
            && updaterSrc.contains("private static final int ATTR_EQ = 3;")
            && updaterSrc.contains("elementAttrStateAt(")
            && updaterSrc.contains("private static boolean inQuotedAttr(int state)"));
    ok("readHtmlTag: 0바이트만 반환하는 깨진 스트림 → 잘린 태그 대신 IOException(무한루프 없음)",
        readTagZeroForeverThrows());
    String zeroThenTag = null;
    try {
      zeroThenTag = AppUpdater.readHtmlTag(new ZeroThenStream(12, "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.7\">".getBytes(StandardCharsets.UTF_8)), 4096);
    } catch (IOException ignored) {
    }
    ok("readHtmlTag: 0바이트 12번 뒤 정상 스트림은 canonical을 그대로 읽는다", "v0.1.7".equals(zeroThenTag));
    eq("PART_STALE_MS 6시간 유지", 21_600_000L, AppUpdater.PART_STALE_MS);
    File dir17 = null;
    try {
      dir17 = Files.createTempDirectory("paycal-v017-").toFile();
      long now = 1_800_000_000_000L;
      long hour = 60L * 60L * 1000L;
      File exact = new File(dir17, "PayCal-0.1.7.apk.part");
      File over = new File(dir17, "PayCal-0.1.8.apk.part");
      File keep = new File(dir17, "PayCal-0.1.7.apk");
      for (File f : new File[] {exact, over, keep}) Files.write(f.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      exact.setLastModified(now - 6L * hour);
      over.setLastModified(now - (6L * hour + 1L));
      int rm = AppUpdater.cleanupStaleApks(dir17, "PayCal-0.1.7.apk", now);
      ok("cleanupStaleApks 6시간 경계 재점검: 정확히 6시간 .part 보존 · 6h+1ms 삭제 · keep APK 보존",
          rm == 1 && exact.isFile() && !over.exists() && keep.isFile());
      ok("isSymlink 재점검: 보통 파일 false", !AppUpdater.isSymlink(keep) && AppUpdater.isSymlink(null) == false);
    } catch (IOException e) {
      ok("v0.1.7 cleanupStaleApks 준비: " + e.getMessage(), false);
    } finally {
      if (dir17 != null) deleteTree(dir17);
    }

    // ---- [2] 전각·아랍어-인도 숫자/16진수 우회 거부
    eq("Json.isHex4: ASCII hex만 통과, 전각·아랍어 hex 거부", "true/false/false/false",
        Json.isHex4("0aF9", 0) + "/" + Json.isHex4("１２３４", 0) + "/" + Json.isHex4("١٢٣٤", 0) + "/" + Json.isHex4("\uFF10\uFF11\uFF12\uFF13", 0));
    boolean fullHexRejected = false;
    try {
      Json.parse("{\"a\":\"\\u１２３４\"}");
    } catch (Json.ParseException e) {
      fullHexRejected = true;
    }
    ok("Json.parse: \\u 이스케이프에 전각 hex → ParseException", fullHexRejected);
    Map<String, Object> nm = new HashMap<>();
    nm.put("fw", "１２０００");
    nm.put("ar", "١٢٠٠٠");
    nm.put("mix", "12٠٠");
    nm.put("ok", "12,000");
    nm.put("neg", "-500");
    nm.put("bom", "\uFEFF12000");
    ok("Json.num: 전각·아랍어·섞인 숫자 문자열은 거부(기본값), ASCII(+부호·콤마·BOM)는 그대로 읽음",
        Json.num(nm, "fw", -1L) == -1L && Json.num(nm, "ar", -1L) == -1L && Json.num(nm, "mix", -1L) == -1L
            && Json.num(nm, "ok", -1L) == 12000L && Json.num(nm, "neg", -1L) == -500L && Json.num(nm, "bom", -1L) == 12000L);
    ok("Json.isAsciiInt: ASCII 정수만 통과(+/- 허용)·빈 문자열/부호만/소수/전각/아랍어 거부",
        Json.isAsciiInt("12000") && Json.isAsciiInt("+5") && Json.isAsciiInt("-5")
            && !Json.isAsciiInt("") && !Json.isAsciiInt("-") && !Json.isAsciiInt("12.5")
            && !Json.isAsciiInt("１２０００") && !Json.isAsciiInt("١٢٠٠٠") && !Json.isAsciiInt("12 000") && !Json.isAsciiInt(null));
    BackupValidator.Result vfw = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\",\"hourlyWage\":\"１２,０００\"}],\"shifts\":[],\"templates\":[]}");
    ok("BackupValidator: 시급 문자열이 전각 숫자면 그 값을 읽지 않고 기본값(최저시급 10,320원)으로 둔다",
        vfw.ok && vfw.data.workplace("w").hourlyWage == 10_320L);
    eq("DateTimeInput.parseTime: 전각·아랍어 시각은 -1, ASCII는 그대로", "-1/-1/-1/-1/570",
        DateTimeInput.parseTime("９:００") + "/" + DateTimeInput.parseTime("٩:٠٠") + "/" + DateTimeInput.parseTime("０９００") + "/" + DateTimeInput.parseTime("9시 ３０분") + "/" + DateTimeInput.parseTime("9시 30분"));
    ok("DateTimeInput.parseDate: 전각·아랍어 숫자 날짜는 null, ASCII 날짜는 그대로",
        DateTimeInput.parseDate("２０２６-１２-２６") == null && DateTimeInput.parseDate("٢٠٢٦-١٢-٢٦") == null
            && DateTimeInput.parseDate("2026.12.26") != null);
    ok("GlassOpacity.parse: 전각 숫자는 INVALID, ASCII는 그대로",
        GlassOpacity.parse("４０") == GlassOpacity.INVALID && GlassOpacity.parse("40") == 40);
    ok("GlassOpacity.parse: 아랍어 숫자·섞인 숫자도 INVALID(ASCII 0-9+부호만)",
        GlassOpacity.parse("٤٠") == GlassOpacity.INVALID && GlassOpacity.parse("4٠") == GlassOpacity.INVALID
            && GlassOpacity.parse("-7") == -7 && GlassOpacity.parse("199") == 199 && GlassOpacity.parse("abc") == GlassOpacity.INVALID);
    ok("AppUpdater.isNewer: 전각·아랍어 버전 숫자는 새 버전으로 보지 않음(ASCII 0-9만)",
        !AppUpdater.isNewer("0.1.6", "v０.１.７") && !AppUpdater.isNewer("0.1.6", "0.1.٧")
            && AppUpdater.isNewer("0.1.6", "v0.1.7"));
    ok("DocumentParser: 전각·아랍어 숫자로 쓴 시급·시간은 읽지 않는다",
        DocumentParser.parse("시급: １２,０００원").hourlyWage == null
            && DocumentParser.parse("시급: ١٢,٠٠٠원").hourlyWage == null
            && DocumentParser.parse("시급: 12,000원").hourlyWage != null && DocumentParser.parse("시급: 12,000원").hourlyWage == 12000L);
    ok("Unicode 숫자 방어 소스 계약: Json.isAsciiInt · DateTimeInput ASCII 검사 · GlassOpacity ASCII 검사 · leadingInt ASCII 검사 · DocumentParser.isAsciiDigits",
        jsonSrc.contains("static boolean isAsciiInt(String s)") && jsonSrc.contains("if (isAsciiInt(s)) {")
            && dateSrc.contains("// v0.1.7: Integer.parseInt는 전각(９)·아랍어-인도(٩) 숫자도 읽는다")
            && glassSrc.contains("// v0.1.7: Integer.parseInt는 전각·아랍어 숫자도 읽는다")
            && updaterSrc.contains("while (i < part.length() && part.charAt(i) >= '0' && part.charAt(i) <= '9') i++;")
            && docSrc.contains("private static boolean isAsciiDigits(String s)") && docSrc.contains("if (t.indexOf('.') >= 0 || !isAsciiDigits(t)) return null;"));

    // ---- [3] NOFOLLOW_LINKS 열기(TOCTOU 방어)
    ok("AppUpdater.fileMatchesSha256·MainActivity 읽기·LocalOcr.sha256Hex가 NOFOLLOW_LINKS로 연다",
        updaterSrc.contains("in = java.nio.file.Files.newInputStream(file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);")
            && mainSrc.contains("try (InputStream in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {")
            && mainSrc.indexOf("java.nio.file.LinkOption.NOFOLLOW_LINKS") != mainSrc.lastIndexOf("java.nio.file.LinkOption.NOFOLLOW_LINKS")
            && localOcrSrc.contains("in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);"));
    ok("MainActivity에서 FileInputStream 직접 열기 제거(읽기 TOCTOU 없음)", !mainSrc.contains("new FileInputStream(") && !mainSrc.contains("new java.io.FileInputStream("));
    File nlDir = null;
    try {
      nlDir = Files.createTempDirectory("paycal-nofollow-").toFile();
      File target = new File(nlDir, "target.bin");
      Files.write(target.toPath(), "payload".getBytes(StandardCharsets.UTF_8));
      File link = new File(nlDir, "link.bin");
      boolean made = false;
      try {
        Files.createSymbolicLink(link.toPath(), target.toPath());
        made = true;
      } catch (UnsupportedOperationException | IOException | SecurityException e) {
        made = false;
      }
      if (made) {
        String hash = AppUpdater.sha256Hex("payload".getBytes(StandardCharsets.UTF_8));
        ok("fileMatchesSha256: 대상 내용이 해시와 같아도 심링크는 false(NOFOLLOW_LINKS로 열기 거부)",
            !AppUpdater.fileMatchesSha256(link, hash) && AppUpdater.fileMatchesSha256(target, hash));
        boolean refused = false;
        try (InputStream in = java.nio.file.Files.newInputStream(link.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
          refused = false;
        } catch (IOException e) {
          refused = true;
        }
        ok("Files.newInputStream(NOFOLLOW_LINKS): 심링크면 IOException", refused);
      } else {
        ok("NOFOLLOW_LINKS 심링크 테스트: 이 파일시스템이 심링크를 지원하지 않아 원본 생략", true);
        ok("NOFOLLOW_LINKS 심링크 테스트(두 번째): 생략", true);
      }
    } catch (IOException e) {
      ok("v0.1.7 NOFOLLOW_LINKS 준비: " + e.getMessage(), false);
    } finally {
      if (nlDir != null) deleteTree(nlDir);
    }

    // ---- [4] BOM-only 파일 empty 처리·손상된 백업 문구 일관성 (BackupValidator)
    BackupValidator.Result vBomOnly = BackupValidator.validate("\uFEFF");
    BackupValidator.Result vBomSpaces = BackupValidator.validate(" \uFEFF \n");
    BackupValidator.Result vSpaces = BackupValidator.validate("   \n\t");
    BackupValidator.Result vNull17 = BackupValidator.validate(null);
    ok("BackupValidator: BOM-only 파일은 'JSON 객체가 아닙니다'가 아니라 빈 백업 안내(EMPTY_MESSAGE)와 같다",
        !vBomOnly.ok && vBomOnly.errorText().equals("• " + BackupValidator.EMPTY_MESSAGE)
            && vBomOnly.errorText().contains("비어") && !vBomOnly.errorText().contains("JSON 객체")
            && vBomOnly.bomRemoved && vBomOnly.errorText().equals(vSpaces.errorText())
            && vBomOnly.errorText().equals(vNull17.errorText()));
    ok("BackupValidator: 공백+BOM만 있는 파일도 같은 빈 백업 문구 · BOM 제거 경고는 남는다",
        !vBomSpaces.ok && vBomSpaces.errorText().equals("• " + BackupValidator.EMPTY_MESSAGE)
            && vBomSpaces.bomRemoved && vBomSpaces.warningText().contains("BOM"));
    ok("BackupValidator: 앞쪽 BOM이 붙은 정상 백업은 그대로 통과(BOM 경고 유지)",
        BackupValidator.validate("\uFEFF{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\"}],\"shifts\":[],\"templates\":[]}").ok);
    BackupValidator.Result vBroken17 = BackupValidator.validate("{\n\"schema\":\"paycal.v1\",\"workplaces\":[");
    BackupValidator.Result vNotObj17 = BackupValidator.validate("[1,2]");
    ok("BackupValidator: 손상된 JSON은 공통 접두(CORRUPT_PREFIX)+줄·칸, 객체 아님은 JSON 객체 안내 — 문구가 서로 일관",
        !vBroken17.ok && vBroken17.errorText().startsWith("• " + BackupValidator.CORRUPT_PREFIX)
            && vBroken17.errorText().contains("번째 줄") && vBroken17.errorText().contains("번째 칸")
            && !vNotObj17.ok && vNotObj17.errorText().contains("JSON 객체")
            && BackupValidator.EMPTY_MESSAGE.contains("백업 내용이 비어 있습니다")
            && validatorSrc.contains("res.errors.add(EMPTY_MESSAGE);") && validatorSrc.contains("res.errors.add(CORRUPT_PREFIX + e.getMessage());"));
    ok("BackupValidator 소스: BOM을 뗀 뒤 공백만 남으면 EMPTY_MESSAGE로 끝낸다(예전 'JSON 객체가 아닙니다' 경로 제거)",
        validatorSrc.contains("if (text.trim().isEmpty()) {\n      res.errors.add(EMPTY_MESSAGE);\n      return res;\n    }")
            && validatorSrc.indexOf("text.trim().isEmpty()") < validatorSrc.indexOf("charAt(p) != '{'"));

    // ---- [5] 요약 배지 360dp 줄바꿈·접근성·rethemeOpenDialog 상태 유지·근무지 수정/삭제 즉시 갱신 재확인
    ok("요약 배지: addSummaryBadges가 tag() 뒤 singleLine(false)로 줄바꿈 허용·접근성 설명·팔레트 토큰만 사용",
        mainSrc.contains("Views.controlText(badge, 12);\n      badge.setSingleLine(false);\n      badge.setContentDescription(b.a11y);")
            && mainSrc.contains("PaySummaryBadges.TONE_SUCCESS:\n          fg = R.color.op_success;\n          bg = R.color.op_success_container;")
            && mainSrc.contains("PaySummaryBadges.TONE_WARNING:\n          fg = R.color.op_warning;\n          bg = R.color.op_warning_container;")
            && mainSrc.contains("PaySummaryBadges.TONE_PRIMARY:\n          fg = R.color.op_on_primary_container;\n          bg = R.color.op_primary_container;"));
    ok("rethemeOpenDialog: 초안·날짜 문구를 dismiss 전에 복사하고, 재빌드 전 그 사이 다른 다이얼로그가 열렸으면 건드리지 않는다",
        mainSrc.contains("final String dayText = openDayDialogDate;")
            && mainSrc.contains("final Bundle draft = wasEditor && shiftDraftCapture != null ? shiftDraftCapture.capture() : null;")
            && mainSrc.contains("activeDialogRebuilder = null;\n    dialog.dismiss();")
            && mainSrc.contains("if (!alive() || activeDialog != null) return; // 그 사이 다른 다이얼로그를 열었으면 건드리지 않는다")
            && mainSrc.contains("if (draft != null) {\n        reopenEditorFromDraft(draft);"));
    ok("근무지 삭제: 확인 후 saveData+render — 급여·통계·최근 비교가 같은 data로 즉시 다시 그려진다",
        mainSrc.contains("if (w.id.equals(payFilter)) payFilter = \"\";\n      saveData();\n      toast(\"근무지를 삭제했습니다\");\n      render();"));
    ok("근무지 수정/추가: showFormDialog가 성공(true) 뒤 닫고 render() — 통계·최근 비교가 즉시 갱신",
        mainSrc.contains("toast(isNew ? \"근무지를 추가했습니다\" : \"근무지를 저장했습니다\");\n      return true;")
            && mainSrc.contains("boolean close = onPositive == null || onPositive.run();\n      if (close) dialog.dismiss();\n      if (alive() && close) render();"));

    // ---- [6] 실용 개선 — 마지막 JSON 백업 시각·건수 (BackupStamp)
    long stampMs = java.time.LocalDateTime.of(2026, 12, 26, 15, 40).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    String enc = BackupStamp.encode(stampMs, 2, 35, 3);
    BackupStamp parsed = BackupStamp.parse(enc);
    ok("BackupStamp: encode→parse 왕복, 라벨 '마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개'",
        parsed != null && parsed.atMs == stampMs && parsed.workplaces == 2 && parsed.shifts == 35 && parsed.templates == 3
            && "마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개".equals(parsed.label(java.time.ZoneId.of("Asia/Seoul")))
            && BackupStamp.labelOrNone(enc).equals(parsed.label()));
    ok("BackupStamp: 없음·깨진 값·전각/아랍어 숫자·음수 시각·범위 초과 건수는 null → NONE_LABEL",
        BackupStamp.parse(null) == null && BackupStamp.parse("") == null && BackupStamp.parse("garbage") == null
            && BackupStamp.parse("1|2|3") == null && BackupStamp.parse("1|2|3|4|5") == null
            && BackupStamp.parse("0|1|2|3") == null && BackupStamp.parse("-5|1|2|3") == null
            && BackupStamp.parse("１|1|1|1") == null && BackupStamp.parse("1|١|1|1") == null
            && BackupStamp.parse("1|10000000|1|1") == null && BackupStamp.parse("99999999999999999999|1|1|1") == null
            && BackupStamp.NONE_LABEL.equals(BackupStamp.labelOrNone(null)) && BackupStamp.NONE_LABEL.equals(BackupStamp.labelOrNone("x")));
    ok("BackupStamp: 음수 건수는 0으로, 상한 초과 건수는 상한으로 자른 encode",
        "100|0|0|9999999".equals(BackupStamp.encode(100L, -3, -1, 50_000_000)));
    ok("실용 개선 연결: MainActivity가 JSON 백업 복사·파일 저장 성공 때 rememberBackupStamp · 카드에 labelOrNone 표시",
        mainSrc.contains("private void rememberBackupStamp() {")
            && mainSrc.contains("appPrefs().edit().putString(BackupStamp.PREFS_KEY, BackupStamp.encode(")
            && mainSrc.contains("toast(\"JSON 백업을 클립보드에 복사했습니다\");\n      // v0.1.7: 마지막 JSON 백업 시각·건수를 카드에 남긴다.\n      rememberBackupStamp();")
            && mainSrc.contains("if (\"json\".equals(kind)) rememberBackupStamp();")
            && mainSrc.contains("Views.caption(ex, BackupStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null)));")
            && stampSrc.contains("public static final String PREFS_KEY = \"last_backup_stamp\";"));
    ok("BackupStamp: 순수 Java(Android import 없음)·run-tests.sh에 컴파일 포함",
        !stampSrc.contains("import android.") && read("tests/run-tests.sh").contains("BackupStamp.java"));

    // ---- [7] 버전·문서·릴리스 준비 (v0.1.7)
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
    String rel17 = read("docs/releases/v0.1.7.md");
    ok("CHANGELOG v0.1.7 · docs/releases/v0.1.7.md · 이전 v0.1.6 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.7") && read("CHANGELOG.md").contains("## v0.1.6")
            && rel17.contains("versionCode 17") && rel17.contains("PayCal-0.1.7.apk")
            && rel17.contains("attrStep") && rel17.contains("NOFOLLOW_LINKS") && rel17.contains("BackupStamp")
            && rel17.contains("실기기 미검증"));
    ok("docs/SOURCES.md 15절(v0.1.7) · README.md v0.1.7 절",
        read("docs/SOURCES.md").contains("## 15.") && read("docs/SOURCES.md").contains("v0.1.7")
            && read("docs/SOURCES.md").contains("attrStep") && read("docs/SOURCES.md").contains("NOFOLLOW_LINKS")
            && read("README.md").contains("v0.1.7 새 기능") && read("README.md").contains("BackupStamp")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes17 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all17 = true;
    for (String r : readmes17) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all17 = false;
    }
    ok("6개 언어 README: v0.2.0 절·versionCode 32·PayCal-0.2.0.apk·릴리스 노트·releases/latest", all17);
  }

  private static void v018BackupStalledCanonicalScanStampAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String shiftSrc = read("src/dev/warage/paycal/Shift.java");
    String scanIntakeSrc = read("src/dev/warage/paycal/ScanIntake.java");
    String searchSrc = read("src/dev/warage/paycal/ShiftSearch.java");
    String stampSrc = read("src/dev/warage/paycal/ScanStamp.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater: 다른 속성 값 안의 가짜 rel='canonical' 거부(따옴표 인식 속성 파서) + HTML5 구조·혼합 속성 매트릭스
    String real = "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.8\">";
    eq("canonical: title 속성 값 안의 rel='canonical'은 canonical이 아니다 — 진짜 canonical v0.1.8",
        "v0.1.8", AppUpdater.tagFromHtml("<link title=\" rel='canonical'\" href=\"/x/releases/tag/v9.9.9\">" + real));
    eq("canonical: data-x 속성 값 안의 rel=canonical도 canonical이 아니다 — 진짜 canonical v0.1.8",
        "v0.1.8", AppUpdater.tagFromHtml("<link data-x=\" rel=canonical \" href=\"/x/releases/tag/v9.9.9\">" + real));
    eq("canonical: meta content 안의 rel='canonical'도 canonical이 아니다 — 진짜 canonical v0.1.8",
        "v0.1.8", AppUpdater.tagFromHtml("<meta property=\"og:url\" content=\" rel='canonical' /x/releases/tag/v9.9.9\">" + real));
    eq("canonical: 가짜 요소뿐이면(진짜 canonical 없음) 첫 링크 유지 — 가짜가 canonical이 되지 않는다",
        "v9.9.9", AppUpdater.tagFromHtml("<link title=\" rel='canonical'\" href=\"/x/releases/tag/v9.9.9\"><a href=\"/x/releases/tag/v0.1.8\">x</a>"));
    ok("canonical 정상 형식 유지: 쌍따옴표·홑따옴표·따옴표 없음·'=' 공백·href 뒤 rel·대문자·title=\"a>b\"·자기 닫기 />",
        "v0.1.8".equals(AppUpdater.tagFromHtml("<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.8\">"))
            && "v0.1.8".equals(AppUpdater.tagFromHtml("<link href='/x/releases/tag/v0.1.8' rel='canonical' title=\"a>b\">"))
            && "v0.1.8".equals(AppUpdater.tagFromHtml("<link href=/x/releases/tag/v0.1.8 rel = CANONICAL>"))
            && "v0.1.8".equals(AppUpdater.tagFromHtml("<link rel = \"canonical\" href = \"/x/releases/tag/v0.1.8\">"))
            && "v0.1.8".equals(AppUpdater.tagFromHtml("<link href=\"/x/releases/tag/v0.1.8\" rel='canonical'/>")));
    ok("canonical 아님 유지: data-rel=\"canonical\"·rel=\"canonicalize\"·href 안의 rel=canonical",
        "v0.0.1".equals(AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.1\">x</a><link data-rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\">"))
            && "v0.0.1".equals(AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.1\">x</a><link rel=\"canonicalize\" href=\"/x/releases/tag/v9.9.9\">"))
            && "v0.0.1".equals(AppUpdater.tagFromHtml("<a href=\"/x/releases/tag/v0.0.1\">x</a><a href=\"/x/x?rel=canonical\">y</a>")));
    ok("AppUpdater 소스: HTML5처럼 태그 이름→속성 이름→'='→속성 값 순서로 읽는 isCanonicalElement·isHtmlSpace (텍스트 검색 findCanonicalRel 제거)",
        updaterSrc.contains("private static boolean isCanonicalElement(String element)")
            && updaterSrc.contains("private static boolean isHtmlSpace(char c)")
            && updaterSrc.contains("if (asciiEqualsIgnoreCase(name, \"rel\") && relHasCanonical(decodeNumericCharRefs(value))) return true;")
            && !updaterSrc.contains("findCanonicalRel"));

    String[] pages18 = {
        "<!DOCTYPE html [ <!ENTITY x \"<a href='/x/releases/tag/v9.9.9'>\"> ]><a href=\"/x/releases/tag/v0.0.1\">x</a>",
        "<!DOCTYPE html [ <!ENTITY gt \">\"> ]>" + real,
        "<!DOCTYPE html [ <!ELEMENT a (\"<link rel='canonical' href='/x/releases/tag/v9.9.9'>\")> ]><a href=\"/x/releases/tag/v0.0.2\">x</a>",
        "<!--><!---><!-- x --!>--!>" + real,
        "<![CDATA[<a href=\"/x/releases/tag/v9.9.9\">]]><![CDATA[a ] > b]]>" + real,
        "<link title=\" rel='canonical'\" href=\"/x/releases/tag/v9.9.9\">" + real,
        "<link data-x=\" rel=canonical \" href=\"/x/releases/tag/v9.9.9\">" + real,
        "<meta property=\"og:url\" content=\" rel='canonical' /x/releases/tag/v9.9.9\">" + real,
        "<a x=\"1\" \"><a x=1 y='2' z=\"a>b\" >x</a>" + real,
        "<!-- x --!!> <a href=\"/x/releases/tag/v9.9.9\"> -->" + real,
        real,
        "<link href='/x/releases/tag/v0.1.8' rel='canonical' title=\"a>b\">",
        "<link href=/x/releases/tag/v0.1.8 rel = CANONICAL>"
    };
    String[] expect18 = {"v0.0.1", "v0.1.8", "v0.0.2", "v0.1.8", "v0.1.8", "v0.1.8", "v0.1.8", "v0.1.8",
        "v0.1.8", "v0.1.8", "v0.1.8", "v0.1.8", "v0.1.8"};
    int htmlBad18 = 0;
    String htmlWhy18 = "";
    for (int p = 0; p < pages18.length; p++) {
      String viaStr = AppUpdater.tagFromHtml(pages18[p]);
      if (!expect18[p].equals(viaStr)) { htmlBad18++; if (htmlWhy18.isEmpty()) htmlWhy18 = "str" + p + "→" + viaStr; }
      for (int c = 1; c <= 40; c++) {
        String got = readTagChunked(pages18[p], c, 8192);
        if (!expect18[p].equals(got)) { htmlBad18++; if (htmlWhy18.isEmpty()) htmlWhy18 = "page" + p + " chunk" + c + "→" + got; }
      }
      if (!expect18[p].equals(readTagChunked(pages18[p], 64, 8192))) htmlBad18++;
    }
    ok("HTML5 구조(DOCTYPE 내부 서브셋·빈 주석·--!>/--!!>·CDATA·혼합 속성·따옴표 가짜 canonical) 13종 × tagFromHtml·readHtmlTag(1~40·64바이트 청크) 모두 같은 결과 (" + htmlWhy18 + ")",
        htmlBad18 == 0);

    // ---- [2] BackupValidator·Shift 날짜/참조 판정이 PayStore.decode와 같은 규칙
    BackupValidator.Result vCtl = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\"}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w\",\"date\":\"2026-12-10\\u0000\",\"startMin\":540,\"endMin\":900}],\"templates\":[]}");
    ok("BackupValidator: 제어문자가 붙은 날짜(2026-12-10\\u0000)는 cleanText 뒤 유효 — 복원 유지·cleanedChars 1·'빠진다' 경고 없음",
        vCtl.ok && vCtl.shiftCount == 1 && vCtl.droppedShifts == 0 && vCtl.cleanedChars == 1
            && "2026-12-10".equals(vCtl.data.shifts.get(0).date)
            && !vCtl.warningText().contains("복원에서 빠집니다") && vCtl.warningText().contains("제어문자"));
    BackupValidator.Result vSigned = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\",\"name\":\"x\"}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w\",\"date\":\"-2026-12-10\",\"startMin\":540,\"endMin\":900}],\"templates\":[]}");
    ok("BackupValidator·Shift.day(): 부호 붙은 해(-2026-12-10)는 날짜가 아니다 — '빠진다' 경고와 복원 제외가 일치",
        vSigned.ok && vSigned.shiftCount == 0 && vSigned.droppedShifts == 1
            && vSigned.warningText().contains("날짜(yyyy-MM-dd)가 없거나 잘못된 근무 1건은 복원에서 빠집니다")
            && Shift.isIsoDate("2026-12-10") && !Shift.isIsoDate("-2026-12-10") && !Shift.isIsoDate("2026-12-1０")
            && !Shift.isIsoDate("2026-12-10 ") && !Shift.isIsoDate(null)
            && new Shift("s", "w", "-2026-12-10", 540, 900, 0).day() == null
            && new Shift("s", "w", "2026-02-30", 540, 900, 0).day() == null
            && new Shift("s", "w", "2026-12-10", 540, 900, 0).day() != null);
    BackupValidator.Result vIds = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w\\u0000\",\"name\":\"a\"},{\"id\":\"w\",\"name\":\"b\"}],\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w\",\"date\":\"2026-12-10\"}],\"templates\":[{\"id\":\"t\\u0000\",\"name\":\"o\"},{\"id\":\"t\",\"name\":\"m\"}]}");
    ok("BackupValidator: id의 제어문자는 cleanText 뒤로 판정 — 중복 근무지·템플릿 각 1개 경고가 실제 복원(renamedIds 2·서로 다른 id)과 일치, 없는 근무지 참조 경고 없음",
        vIds.ok && vIds.renamedIds == 2 && vIds.unknownWorkplaceRefs == 0 && vIds.cleanedChars == 2
            && vIds.data.workplaces.size() == 2 && !vIds.data.workplaces.get(0).id.equals(vIds.data.workplaces.get(1).id)
            && vIds.data.workplaces.get(0).id.equals(vIds.data.shifts.get(0).workplaceId)
            && vIds.warningText().contains("같은 id의 근무지가 1개") && vIds.warningText().contains("같은 id의 템플릿이 1개")
            && !vIds.warningText().contains("등록되지 않은 근무지"));
    ok("BackupValidator 소스: 날짜·id 판정에 PayStore.cleanText·Shift.isIsoDate 사용(decode와 같은 규칙)",
        validatorSrc.contains("String d = PayStore.cleanText(rawDate);")
            && validatorSrc.contains("String id = PayStore.cleanText(rawId);")
            && validatorSrc.contains("if (!Shift.isIsoDate(s)) return null;")
            && shiftSrc.contains("public static boolean isIsoDate(String s)"));

    // ---- [3] 멈춘 0바이트 스트림 안내 문구 통일(PadGuard backup_file_stalled와 같은 말)
    ok("STALLED_MESSAGE: 백업 복원과 사진 읽기가 같은 문장 — '파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.'",
        BackupValidator.STALLED_MESSAGE.equals("파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.")
            && ScanIntake.STALLED_MESSAGE.equals(BackupValidator.STALLED_MESSAGE)
            && validatorSrc.contains("throw new IOException(STALLED_MESSAGE);")
            && scanIntakeSrc.contains("throw new IOException(STALLED_MESSAGE);")
            && scanIntakeSrc.contains("public static final String STALLED_MESSAGE = BackupValidator.STALLED_MESSAGE;"));
    String stalledBackup = "", stalledPhoto = "";
    try {
      BackupValidator.readAll(new ZeroForeverStream(), 1024);
    } catch (IOException e) {
      stalledBackup = e.getMessage() == null ? "" : e.getMessage();
    }
    try {
      ScanIntake.readLimited(new ZeroForeverStream(), 1024);
    } catch (IOException e) {
      stalledPhoto = e.getMessage() == null ? "" : e.getMessage();
    }
    String preZero = null;
    try {
      preZero = new String(BackupValidator.readAll(new ZeroThenStream(64, "abc".getBytes(StandardCharsets.UTF_8)), 1024), StandardCharsets.UTF_8);
    } catch (IOException ignored) {
    }
    String lastZero = null;
    try {
      lastZero = new String(ScanIntake.readLimited(new ZeroThenStream(64, "xyz".getBytes(StandardCharsets.UTF_8)), 1024), StandardCharsets.UTF_8);
    } catch (IOException ignored) {
    }
    ok("readAll·readLimited: 0바이트만 65번째에 STALLED_MESSAGE로 끝나고, 일시적 0바이트 64번 뒤 정상 바이트는 그대로 읽는다",
        BackupValidator.STALLED_MESSAGE.equals(stalledBackup) && BackupValidator.STALLED_MESSAGE.equals(stalledPhoto)
            && "abc".equals(preZero) && "xyz".equals(lastZero));

    // ---- [4] ShiftSearch 검색어 80자 경계: 이모지(서로게이트 쌍) 한가운데를 자르지 않는다
    StringBuilder q80 = new StringBuilder();
    while (q80.length() < 79) q80.append('a');
    q80.append("😀").append('b');
    String norm80 = ShiftSearch.normalizeQuery(q80.toString());
    boolean lone80 = false;
    for (int i = 0; i < norm80.length(); i++) {
      char c = norm80.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= norm80.length() || !Character.isLowSurrogate(norm80.charAt(i + 1))) lone80 = true;
        i++;
      } else if (Character.isLowSurrogate(c)) {
        lone80 = true;
      }
    }
    eq("ShiftSearch.normalizeQuery: 79자+이모지+1자는 80자 경계가 이모지 앞쪽 절반이라 이모지를 통째로 버린 79자(짝 없는 서로게이트 없음)", 79, norm80.length());
    ok("ShiftSearch.normalizeQuery: 짝 없는 서로게이트 없음 · 일반 81자 입력은 그대로 80자로 자른다 · 소스에 truncate와 같은 규칙",
        !lone80 && norm80.equals(q80.toString().substring(0, 79))
            && ShiftSearch.normalizeQuery(repeat("가", 81)).length() == ShiftSearch.MAX_QUERY_CHARS
            && searchSrc.contains("if (cut > 0 && Character.isHighSurrogate(s.charAt(cut - 1))) cut--;"));

    // ---- [5] 백업 내보내기 결과 1회 전달(회전·테마 전환 재생성)과 저장 실패 시 옛 성공 안내 제거
    ok("내보내기 결과 1회 전달: 회전은 configChanges로 재생성 없음 · state에 pendingExportKind·exportNotice 보존 · 대기 글은 cacheDir 파일에서 1번만 읽는다",
        manifest.contains("android:configChanges=\"uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection\"")
            && mainSrc.contains("pendingExportKind = state.getString(\"pendingExportKind\");")
            && mainSrc.contains("exportNotice = state.getString(\"exportNotice\");")
            && mainSrc.contains("out.putString(\"exportNotice\", exportNotice == null || exportNotice.length() > 300 ? null : exportNotice);")
            && mainSrc.contains("String text = readPendingExport();\n    if (text == null) text = \"csv\".equals(kind) ? pendingCsvText : pendingJsonText;")
            && mainSrc.contains("writeTextToUri(result.getData(), text, kind);\n    clearPendingExport();")
            && mainSrc.contains("if (pendingExportKind != null) {\n      clearPendingExport();\n    } else {\n      cleanupStalePendingExport();\n    }"));
    ok("저장 실패 시 지난 성공 안내(exportNotice) 제거: 카드가 옛 '파일로 저장했습니다'를 계속 보여 주지 않는다",
        mainSrc.contains("exportNotice = null;\n      toast(\"저장 실패: \"")
            && mainSrc.contains("if (alive()) render();\n    }\n  }\n\n  /** 저장 완료 요약 문구."));

    // ---- [6] 4탭·다이얼로그 조합 재확인: 배지·스탬프 대비/줄바꿈, rethemeOpenDialog·updateActiveDialogWidth
    Map<String, Integer> light18 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark18 = colorMap(read("res/values-night/colors.xml"));
    boolean badgeContrast = Palette.contrastRatio(light18.get("op_on_primary_container"), light18.get("op_primary_container")) >= 4.5
        && Palette.contrastRatio(dark18.get("op_on_primary_container"), dark18.get("op_primary_container")) >= 4.5
        && Palette.contrastRatio(light18.get("op_text_muted"), light18.get("op_surface")) >= 4.5
        && Palette.contrastRatio(dark18.get("op_text_muted"), dark18.get("op_surface")) >= 4.5;
    String[] badgePairs = {"op_success|op_success_container", "op_warning|op_warning_container"};
    for (String pair : badgePairs) {
      String[] pr = pair.split("\\|");
      badgeContrast = badgeContrast && Palette.contrastRatio(light18.get(pr[0]), light18.get(pr[1])) >= 4.5
          && Palette.contrastRatio(dark18.get(pr[0]), dark18.get(pr[1])) >= 4.5;
    }
    ok("다크·라이트 대비 재확인: 요약 배지 3색조(성공/주의/주요) 글자 on 컨테이너, BackupStamp·ScanStamp 캡션(op_text_muted on op_surface) 모두 ≥ 4.5:1",
        badgeContrast);
    ok("요약 배지·스탬프 360dp 줄바꿈: tag()는 singleLine(true)로 만들고 addSummaryBadges가 setSingleLine(false)·접근성 설명, 스탬프는 Views.caption(줄바꿈)",
        mainSrc.contains("t.setSingleLine(true);\n    return t;")
            && mainSrc.contains("TextView badge = tag(b.text, fg, bg);\n      Views.controlText(badge, 12);\n      badge.setSingleLine(false);\n      badge.setContentDescription(b.a11y);")
            && read("src/dev/warage/paycal/Views.java").contains("static TextView caption(LinearLayout parent, String value) {\n    TextView t = styled(parent, value, CAPTION, R.color.op_text_muted, false);")
            && mainSrc.contains("Views.caption(card, ScanStamp.labelOrNone("));
    ok("rethemeOpenDialog·updateActiveDialogWidth 조합: 테마 변경 때 rethemeOpenDialog→render→updateActiveDialogWidth 순서, 닫힌(재빌드 대기) 다이얼로그에는 폭을 다시 넣지 않고(isShowing 확인) 새 다이얼로그는 만들 때 applyDialogWindowWidth로 폭을 잡는다",
        mainSrc.contains("if (nightChanged) rethemeOpenDialog();\n    render();\n    // v0.1.5: 회전·멀티윈도우로 화면 폭이 바뀌면 열려 있는 다이얼로그 창 폭도 새 화면에 맞춘다.\n    updateActiveDialogWidth();")
            && mainSrc.contains("private void updateActiveDialogWidth() {\n    if (activeDialog == null || !activeDialog.isShowing()) return;\n    applyDialogWindowWidth(activeDialog.getWindow());\n  }")
            && mainSrc.contains("int widthDp = getResources().getConfiguration().screenWidthDp;\n    return Math.max(1, dp(Math.round(NarrowLayout.dialogWindowWidthDp(widthDp))));")
            && countOccurrences(mainSrc, "applyDialogWindowWidth(") >= 4);

    // ---- [7] 실용 개선 — 마지막 문서 분석 결과 한 줄 (ScanStamp, 스캔 탭)
    long stampMs18 = java.time.LocalDateTime.of(2026, 12, 26, 15, 40).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    ScanStamp okStamp = ScanStamp.parse(ScanStamp.encode(stampMs18, ScanStamp.OUTCOME_OK, 3));
    ScanStamp noneStamp = ScanStamp.parse(ScanStamp.encode(stampMs18, ScanStamp.OUTCOME_NO_FIELDS, 9));
    ScanStamp failStamp = ScanStamp.parse(ScanStamp.encode(stampMs18, ScanStamp.OUTCOME_OCR_FAILED, 0));
    ok("ScanStamp: encode→parse 왕복, 성공 문구 '최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식'",
        okStamp != null && okStamp.atMs == stampMs18 && okStamp.outcome == ScanStamp.OUTCOME_OK && okStamp.fields == 3
            && "최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식".equals(okStamp.label(java.time.ZoneId.of("Asia/Seoul")))
            && ScanStamp.labelOrNone(ScanStamp.encode(stampMs18, ScanStamp.OUTCOME_OK, 3)).equals(okStamp.label()));
    ok("ScanStamp: 항목 없음·글자 읽기 실패 문구와 실패는 항목 수 0 고정, 항목 수는 1~99로 자름",
        noneStamp != null && noneStamp.outcome == ScanStamp.OUTCOME_NO_FIELDS && noneStamp.fields == 0
            && "최근 문서 분석: 2026-12-26 15:40 · 실패 · 문서 항목을 찾지 못했습니다".equals(noneStamp.label(java.time.ZoneId.of("Asia/Seoul")))
            && failStamp != null && failStamp.outcome == ScanStamp.OUTCOME_OCR_FAILED && failStamp.fields == 0
            && "최근 문서 분석: 2026-12-26 15:40 · 실패 · 사진에서 글자를 읽지 못했습니다".equals(failStamp.label(java.time.ZoneId.of("Asia/Seoul")))
            && "999|1|0".equals(ScanStamp.encode(999L, ScanStamp.OUTCOME_NO_FIELDS, 5))
            && "999|0|99".equals(ScanStamp.encode(999L, ScanStamp.OUTCOME_OK, 500)));
    ok("ScanStamp: 없음·깨진 값·전각/아랍어 숫자·음수 시각·알 수 없는 결과·성공인데 0항목·실패인데 항목>0은 null → NONE_LABEL",
        ScanStamp.parse(null) == null && ScanStamp.parse("") == null && ScanStamp.parse("garbage") == null
            && ScanStamp.parse("1|0") == null && ScanStamp.parse("1|0|1|2") == null && ScanStamp.parse("0|0|1") == null
            && ScanStamp.parse("-5|0|1") == null && ScanStamp.parse("１|0|1") == null && ScanStamp.parse("1|0|١") == null
            && ScanStamp.parse("1|3|0") == null && ScanStamp.parse("1|0|0") == null && ScanStamp.parse("1|1|2") == null
            && ScanStamp.parse("1|0|100") == null && ScanStamp.NONE_LABEL.equals(ScanStamp.labelOrNone(null))
            && ScanStamp.NONE_LABEL.equals(ScanStamp.labelOrNone("x")) && "아직 문서를 분석한 적이 없습니다.".equals(ScanStamp.NONE_LABEL));
    ok("실용 개선 연결: 스캔 탭 카드가 ScanStamp.labelOrNone 한 줄을 보여 주고, OCR·붙여넣기 분석 성공/실패 때 rememberScanStamp로 기록",
        mainSrc.contains("Views.caption(card, ScanStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), ScanStamp.PREFS_KEY, null)));")
            && mainSrc.contains("private void rememberScanStamp(int outcome, int fields) {")
            && mainSrc.contains("appPrefs().edit().putString(ScanStamp.PREFS_KEY, ScanStamp.encode(")
            && mainSrc.contains("rememberScanStamp(ScanStamp.OUTCOME_OCR_FAILED, 0);")
            && mainSrc.contains("rememberScanStamp(ScanStamp.OUTCOME_OK, parsed.filledCount());\n      render();\n      showScanConfirmDialog(parsed);")
            && countOccurrences(mainSrc, "rememberScanStamp(ScanStamp.OUTCOME_NO_FIELDS, 0);") == 2
            && mainSrc.contains("dispatchOcrText(text);\n  }\n\n  /** v0.1.1: OCR 글자를 파서로 넘긴다.")
            && stampSrc.contains("public static final String PREFS_KEY = \"last_scan_stamp\";"));
    ok("ScanStamp: 순수 Java(Android import 없음)·run-tests.sh 컴파일 포함·ASCII 0-9만 받는다",
        !stampSrc.contains("import android.") && read("tests/run-tests.sh").contains("ScanStamp.java")
            && stampSrc.contains("if (c < '0' || c > '9') return false;"));

    // ---- [8] 버전·문서·릴리스 준비 (v0.1.8)
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
    String rel18 = read("docs/releases/v0.1.8.md");
    ok("CHANGELOG v0.1.8 · docs/releases/v0.1.8.md · 이전 v0.1.7 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.8") && read("CHANGELOG.md").contains("## v0.1.7")
            && rel18.contains("versionCode 18") && rel18.contains("PayCal-0.1.8.apk")
            && rel18.contains("isCanonicalElement") && rel18.contains("STALLED_MESSAGE") && rel18.contains("ScanStamp")
            && rel18.contains("실기기 미검증"));
    ok("docs/SOURCES.md 16절(v0.1.8) · README.md v0.1.8 절",
        read("docs/SOURCES.md").contains("## 16.") && read("docs/SOURCES.md").contains("v0.1.8")
            && read("docs/SOURCES.md").contains("isCanonicalElement") && read("docs/SOURCES.md").contains("ScanStamp")
            && read("README.md").contains("v0.1.8 새 기능") && read("README.md").contains("ScanStamp")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes18 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all18 = true;
    for (String r : readmes18) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all18 = false;
    }
    ok("6개 언어 README: v0.1.8 절·versionCode 32·PayCal-0.1.8.apk·릴리스 노트·releases/latest", all18);
  }

  private static void v019BackupChangeHintRelTokensDirGuardAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String stampSrc = read("src/dev/warage/paycal/BackupStamp.java");
    String scanStampSrc = read("src/dev/warage/paycal/ScanStamp.java");
    String narrowSrc = read("src/dev/warage/paycal/NarrowLayout.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] 실용 개선 — BackupStamp 변경 감지 힌트 (백업 시점 건수 vs 지금 건수)
    long ms19 = java.time.LocalDateTime.of(2026, 12, 26, 15, 40).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    String raw19 = BackupStamp.encode(ms19, 2, 35, 3);
    ok("BackupStamp.changeHint: 건수가 모두 같으면 '지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.'",
        "지금과 같음".equals(BackupStamp.SAME_HINT) && "이후 변경됨 — 다시 백업하세요".equals(BackupStamp.CHANGED_HINT)
            && "지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.".equals(BackupStamp.changeHint(raw19, 2, 35, 3))
            && BackupStamp.parse(raw19).changeHint(2, 35, 3).equals(BackupStamp.changeHint(raw19, 2, 35, 3)));
    eq("BackupStamp.changeHint: 근무만 늘면 바뀐 항목만 '근무 35 → 38건'",
        "이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건", BackupStamp.changeHint(raw19, 2, 38, 3));
    eq("BackupStamp.changeHint: 근무지·템플릿이 바뀌면 근무지→근무→템플릿 순서로 바뀐 항목만",
        "이후 변경됨 — 다시 백업하세요 · 근무지 2 → 3개 · 템플릿 3 → 2개", BackupStamp.changeHint(raw19, 3, 35, 2));
    eq("BackupStamp.changeHint: 셋 다 바뀌면 셋 다(천 단위 쉼표 포함)",
        "이후 변경됨 — 다시 백업하세요 · 근무지 2 → 3개 · 근무 35 → 1,035건 · 템플릿 3 → 4개",
        BackupStamp.changeHint(raw19, 3, 1035, 4));
    ok("BackupStamp.changeHint: 저장값 없음·깨짐·시각 0 이하는 null(힌트 없음)",
        BackupStamp.changeHint(null, 2, 35, 3) == null && BackupStamp.changeHint("x", 2, 35, 3) == null
            && BackupStamp.changeHint("0|2|35|3", 2, 35, 3) == null && BackupStamp.changeHint("1|10000000|0|0", 0, 0, 0) == null
            && BackupStamp.changeHint("10000000000000000|2|35|3", 2, 35, 3) == null);
    ok("BackupStamp.changeHint: 현재 건수는 encode처럼 음수 0·상한 9,999,999로 자른다",
        "이후 변경됨 — 다시 백업하세요 · 근무지 2 → 0개".equals(BackupStamp.changeHint(raw19, -3, 35, 3))
            && "이후 변경됨 — 다시 백업하세요 · 근무 35 → 9,999,999건".equals(BackupStamp.changeHint(raw19, 2, 50_000_000, 3))
            && BackupStamp.changeHint(BackupStamp.encode(ms19, 9_999_999, 9_999_999, 1), 50_000_000, 9_999_999, 1).startsWith(BackupStamp.SAME_HINT));
    ok("실용 개선 연결: 설정 내보내기·백업 카드가 labelOrNone 아래 changeHint를 보여 주고, 달라졌으면 op_warning 색",
        mainSrc.contains("String backupHint = BackupStamp.changeHint(")
            && mainSrc.contains("data.workplaces.size(), data.shifts.size(), data.templates.size(),\n        PayStore.backupSignature(data));")
            && mainSrc.contains("TextView backupHintView = Views.caption(ex, backupHint);")
            && mainSrc.contains("if (backupHint.startsWith(BackupStamp.CHANGED_HINT)) backupHintView.setTextColor(ink(R.color.op_warning));")
            && stampSrc.contains("public static final String SAME_HINT = \"지금과 같음\";")
            && stampSrc.contains("public static final String CHANGED_HINT = \"이후 변경됨 — 다시 백업하세요\";")
            && stampSrc.contains("public static String changeHint(String raw, int workplaces, int shifts, int templates)"));
    Map<String, Integer> light19 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark19 = colorMap(read("res/values-night/colors.xml"));
    ok("변경 감지 힌트 주의 색 대비: op_warning on op_surface 라이트·다크 모두 ≥ 4.5:1(캡션은 줄바꿈 Views.caption)",
        Palette.contrastRatio(light19.get("op_warning"), light19.get("op_surface")) >= 4.5
            && Palette.contrastRatio(dark19.get("op_warning"), dark19.get("op_surface")) >= 4.5
            && read("src/dev/warage/paycal/Views.java").contains("static TextView caption(LinearLayout parent, String value)"));

    // ---- [2] BackupStamp·ScanStamp 깨진 값·전각 숫자·오버플로우 경계 재확인
    BackupStamp maxAt = BackupStamp.parse(BackupStamp.MAX_AT_MS + "|9999999|9999999|9999999");
    ok("BackupStamp.parse 경계: 상한 시각(MAX_AT_MS)·상한 건수(9,999,999)는 유효, 16~17자리 시각·상한 초과 건수는 null(v0.2.1 시각 상한)",
        maxAt != null && maxAt.atMs == BackupStamp.MAX_AT_MS && maxAt.workplaces == 9_999_999
            && maxAt.shifts == 9_999_999 && maxAt.templates == 9_999_999
            && BackupStamp.parse("9999999999999999|9999999|9999999|9999999") == null
            && BackupStamp.parse("10000000000000000|2|35|3") == null
            && BackupStamp.parse("1|10000000|35|3") == null && BackupStamp.parse("1|2|10000000|3") == null
            && BackupStamp.parse("1|2|35|10000000") == null);
    ok("BackupStamp.parse 경계: int 오버플로우(2147483648·16자리)·빈 칸·공백·구분자 과다·전각/아랍어 숫자·시각 0 이하 거부",
        BackupStamp.parse("1|2147483648|0|0") == null && BackupStamp.parse("1|9999999999999999|0|0") == null
            && BackupStamp.parse("1|2|35|") == null && BackupStamp.parse("1|2|35|3|") == null && BackupStamp.parse("1|2|35 |3") == null
            && BackupStamp.parse("１|2|35|3") == null && BackupStamp.parse("1|２|35|3") == null && BackupStamp.parse("1|2|٣٥|3") == null
            && BackupStamp.parse("0|2|35|3") == null && BackupStamp.parse("000|2|35|3") == null && BackupStamp.parse("1|2|35|3x") == null);
    ok("ScanStamp.parse 경계: 상한 시각(MAX_AT_MS)·항목 99 유효, 16~17자리 시각·항목 100·int 오버플로우·실패인데 항목>0·성공인데 0 거부(v0.2.1 시각 상한)",
        ScanStamp.parse(ScanStamp.MAX_AT_MS + "|0|99") != null && ScanStamp.parse(ScanStamp.MAX_AT_MS + "|1|0") != null
            && ScanStamp.parse(ScanStamp.MAX_AT_MS + "|2|0") != null
            && ScanStamp.parse("9999999999999999|0|99") == null && ScanStamp.parse("10000000000000000|0|1") == null
            && ScanStamp.parse("1|0|100") == null && ScanStamp.parse("1|0|2147483648") == null
            && ScanStamp.parse("1|1|1") == null && ScanStamp.parse("1|2|1") == null && ScanStamp.parse("1|0|0") == null
            && ScanStamp.parse("1|0|-1") == null && ScanStamp.parse("１|0|1") == null && ScanStamp.parse("1|٠|1") == null);
    ok("ScanStamp.encode: 성공 항목 0·음수는 1로, 상한 초과는 99로, 실패는 항목 0 고정",
        "5|0|1".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OK, 0))
            && "5|0|1".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OK, -7))
            && "5|0|99".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OK, 1000))
            && "5|1|0".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_NO_FIELDS, 9))
            && "5|2|0".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OCR_FAILED, 9)));

    // ---- [3] AppUpdater HTML5 rel 토큰 목록·닫힌 값 뒤 바로 붙은 특성·태그 안 '<'
    String firstLink = "<a href=\"/x/releases/tag/v0.0.1\">old</a>";
    String nbsp = String.valueOf((char) 0x00A0);
    String[] tokenPages = {
        firstLink + "<link rel=\"canonical alternate\" href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=\"alternate canonical\" href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=\"  x\tcanonical\ny \" href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=canonical href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=\"canonical\"href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link href=\"/x/releases/tag/v0.1.9\"rel=\"canonical\">",
        firstLink + "<link rel='canonical'href='/x/releases/tag/v0.1.9'>",
        firstLink + "<link rel=\"canonical\"<href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.9\" title=\"<a>\">",
        firstLink + "<a <link rel=\"canonical\" href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<a x=<y rel=\"canonical\" href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<a title=\"<\">x</a><link rel=\"canonical\"href=\"/x/releases/tag/v0.1.9\">",
        firstLink + "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.9\"><!--x-->"
    };
    String[] notCanonPages = {
        firstLink + "<link rel=\"canonicalize\" href=\"/x/releases/tag/v9.9.9\">",
        firstLink + "<link rel=\"canonicalx\" href=\"/x/releases/tag/v9.9.9\">",
        firstLink + "<link rel=\"canonical" + nbsp + "alternate\" href=\"/x/releases/tag/v9.9.9\">",
        firstLink + "<link rel=\"xcanonical\" href=\"/x/releases/tag/v9.9.9\">",
        firstLink + "<link data-rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\">",
        firstLink + "<link title=\"rel='canonical'\" href=\"/x/releases/tag/v9.9.9\">"
    };
    int tokBad = 0;
    String tokWhy = "";
    for (int p = 0; p < tokenPages.length; p++) {
      String viaStr = AppUpdater.tagFromHtml(tokenPages[p]);
      if (!"v0.1.9".equals(viaStr)) { tokBad++; if (tokWhy.isEmpty()) tokWhy = "canon" + p + " str→" + viaStr; }
      for (int c = 1; c <= 40; c++) {
        String got = readTagChunked(tokenPages[p], c, 8192);
        if (!"v0.1.9".equals(got)) { tokBad++; if (tokWhy.isEmpty()) tokWhy = "canon" + p + " c" + c + "→" + got; }
      }
      if (!"v0.1.9".equals(readTagChunked(tokenPages[p], 64, 8192))) tokBad++;
    }
    for (int p = 0; p < notCanonPages.length; p++) {
      String viaStr = AppUpdater.tagFromHtml(notCanonPages[p]);
      if (!"v0.0.1".equals(viaStr)) { tokBad++; if (tokWhy.isEmpty()) tokWhy = "not" + p + " str→" + viaStr; }
      for (int c = 1; c <= 40; c++) {
        String got = readTagChunked(notCanonPages[p], c, 8192);
        if (!"v0.0.1".equals(got)) { tokBad++; if (tokWhy.isEmpty()) tokWhy = "not" + p + " c" + c + "→" + got; }
      }
      if (!"v0.0.1".equals(readTagChunked(notCanonPages[p], 64, 8192))) tokBad++;
    }
    ok("rel 토큰 목록·붙은 특성·태그 안 '<' 19종 페이지 × tagFromHtml·readHtmlTag(1~40·64바이트 청크) 모두 같은 결과 (" + tokWhy + ")",
        tokBad == 0);
    ok("AppUpdater 소스: relHasCanonical(ASCII 공백 토큰 분리·ASCII 대소문자 비교 9자) · isCanonicalElement가 숫자 문자 참조 해석 뒤 relHasCanonical 사용 · isHtmlSpace 유지",
        updaterSrc.contains("private static boolean relHasCanonical(String value)")
            && updaterSrc.contains("if (i - start == 9 && asciiEqualsIgnoreCase(value, start, \"canonical\")) return true;")
            && updaterSrc.contains("relHasCanonical(decodeNumericCharRefs(value))")
            && updaterSrc.contains("private static boolean isHtmlSpace(char c)")
            && !updaterSrc.contains("findCanonicalRel"));
    ok("rel 토큰 목록 직접 확인: canonical alternate·alternate canonical·대문자 토큰 인정, canonicalize·canonicalx·NBSP 결합·xcanonical 거부",
        "v0.1.9".equals(AppUpdater.tagFromHtml("<link rel=\"canonical alternate\" href=\"/x/releases/tag/v0.1.9\">"))
            && "v0.1.9".equals(AppUpdater.tagFromHtml("<link REL=\"ALTERNATE CANONICAL\" href=\"/x/releases/tag/v0.1.9\">"))
            && "v0.0.1".equals(AppUpdater.tagFromHtml(firstLink + "<link rel=\"canonicalize\" href=\"/x/releases/tag/v9.9.9\">"))
            && "v0.0.1".equals(AppUpdater.tagFromHtml(firstLink + "<link rel=\"canonical" + nbsp + "alternate\" href=\"/x/releases/tag/v9.9.9\">")));

    // ---- [4] readHtmlTag 0바이트 스트림 64회 경계
    String zeroHtml = firstLink + "<link rel=\"canonical\" href=\"/x/releases/tag/v0.1.9\">";
    String after64 = "none", after65 = "none";
    try {
      after64 = AppUpdater.readHtmlTag(new ZeroThenStream(64, zeroHtml.getBytes(StandardCharsets.UTF_8)), 8192);
    } catch (IOException e) {
      after64 = "IOERR";
    }
    try {
      after65 = AppUpdater.readHtmlTag(new ZeroThenStream(65, zeroHtml.getBytes(StandardCharsets.UTF_8)), 8192);
    } catch (IOException e) {
      after65 = "IOERR";
    }
    ok("readHtmlTag 0바이트 스트림 경계: 64번 일시적 0 뒤 정상 바이트는 canonical을 읽고, 65번째 0에서 IOException",
        "v0.1.9".equals(after64) && "IOERR".equals(after65) && readTagZeroForeverThrows());

    // ---- [5] .part 6시간 경계·링크된 updates 디렉터리 방어 재확인
    eq("PART_STALE_MS 6시간 재확인", 21_600_000L, AppUpdater.PART_STALE_MS);
    File dir19 = null;
    try {
      dir19 = Files.createTempDirectory("paycal-v019-").toFile();
      long now = 1_800_000_000_000L;
      long hour = 3_600_000L;
      File exact = new File(dir19, "PayCal-0.1.9.apk.part");
      File over = new File(dir19, "PayCal-0.1.8.apk.part");
      File keep = new File(dir19, "PayCal-0.1.9.apk");
      for (File f : new File[] {exact, over, keep}) Files.write(f.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      exact.setLastModified(now - 6L * hour);
      over.setLastModified(now - 6L * hour - 1L);
      int rm = AppUpdater.cleanupStaleApks(dir19, "PayCal-0.1.9.apk", now);
      ok("cleanupStaleApks .part 경계 재확인: 정확히 6시간 보존·6h+1ms 삭제·keep APK 보존",
          rm == 1 && exact.isFile() && !over.exists() && keep.isFile());

      File target = new File(dir19, "target");
      if (!target.mkdirs()) throw new IOException("mkdirs failed");
      File victim = new File(target, "PayCal-0.1.0.apk");
      File victimPart = new File(target, "PayCal-0.1.0.apk.part");
      Files.write(victim.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      Files.write(victimPart.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      victimPart.setLastModified(now - 24L * hour);
      File linkDir = new File(dir19, "updates-link");
      try {
        Files.createSymbolicLink(linkDir.toPath(), target.toPath());
        int rmLink = AppUpdater.cleanupStaleApks(linkDir, null, now);
        ok("cleanupStaleApks: 링크된 updates 디렉터리는 따라가지 않는다 — 0개 삭제·링크 너머 대상 파일 보존",
            rmLink == 0 && victim.isFile() && victimPart.isFile() && AppUpdater.isSymlink(linkDir)
                && updaterSrc.contains("if (isSymlink(dir)) return 0;"));
        // storeVerifiedApk: 링크된 업데이트 폴더 거부는 그대로
        boolean dirThrew = false;
        try {
          AppUpdater.storeVerifiedApk(linkDir, "PayCal-0.1.9.apk", new byte[] {1, 2, 3});
        } catch (IOException e) {
          dirThrew = true;
        }
        ok("storeVerifiedApk: 링크된 업데이트 폴더(updates-link)는 IOException으로 거부하고 대상 폴더에 쓰지 않는다",
            dirThrew && !new File(target, "PayCal-0.1.9.apk").exists());
      } catch (UnsupportedOperationException | IOException e) {
        ok("cleanupStaleApks 링크 디렉터리 테스트: 이 파일시스템이 심링크를 지원하지 않아 생략", true);
      }
    } catch (IOException e) {
      ok("v0.1.9 cleanupStaleApks 준비: " + e.getMessage(), false);
    } finally {
      if (dir19 != null) deleteTree(dir19);
    }
    ok("AppUpdater 소스: cleanupStaleApks가 디렉터리 심링크를 먼저 거르고(isSymlink(dir)) storeVerifiedApk의 unsafe cache dir 거부 유지",
        updaterSrc.contains("public static int cleanupStaleApks(File dir, String keepName, long nowMs) {\n    if (dir == null) return 0;\n    // v0.1.9: 링크된 updates 디렉터리는 따라가지 않는다 — 심볼릭 링크 너머의 PayCal-* 파일을 지우지 않게.\n    if (isSymlink(dir)) return 0;")
            && updaterSrc.contains("if (isSymlink(dir)) throw new IOException(\"unsafe cache dir\");"));

    // ---- [6] PayStore·DocumentParser·ShiftSearch·RecentMonths·WeeklyAudit 회귀 표본 + 4탭 레이아웃 소스 계약
    PayData d = new PayData();
    Workplace w = baseWorkplace("w1", "카페", 10_320);
    d.workplaces.add(w);
    d.shifts.add(new Shift("s1", "w1", "2026-12-10", 9 * 60, 15 * 60, 0));
    d.shifts.add(new Shift("s2", "w1", "2026-12-11", 9 * 60, 15 * 60, 0));
    d.shifts.add(new Shift("s3", "w1", "2026-12-12", 9 * 60, 15 * 60, 0));
    d.templates.add(new ShiftTemplate("t1", "오픈", "w1", 9 * 60, 15 * 60, 0));
    String json19 = PayStore.encode(d, "2026-12-26T15:40:00+09:00");
    PayData back = PayStore.decode(json19);
    ok("PayStore 회귀: encode→decode 왕복(근무지 1·근무 3·템플릿 1, 시급·exportedAt 유지)",
        back.workplaces.size() == 1 && back.shifts.size() == 3 && back.templates.size() == 1
            && back.workplaces.get(0).hourlyWage == 10_320L && json19.contains("\"exportedAt\"")
            && back.shifts.get(0).date.equals("2026-12-10") && back.templates.get(0).name.equals("오픈"));
    ok("PayStore.cleanText 회귀: U+0000 제거·U+2028은 줄바꿈으로, ShiftSearch.normalizeQuery는 공백 접기·소문자",
        "a\nb".equals(PayStore.cleanText("a" + (char) 0 + (char) 0x2028 + "b"))
            && "카페 오픈".equals(ShiftSearch.normalizeQuery("  카페   오픈 "))
            && ShiftSearch.normalizeQuery(null).isEmpty());
    DocumentParser.Parsed parsed19 = DocumentParser.parse("급여명세서\n시급: 10,700원\n근무시간: 09:00~18:00 (휴게 1시간)");
    ok("DocumentParser 회귀: 시급 10,700원·09:00~18:00·휴게 60분 인식, filledCount ≥ 3",
        parsed19.hourlyWage != null && parsed19.hourlyWage == 10_700L
            && parsed19.startMin != null && parsed19.startMin == 540
            && parsed19.endMin != null && parsed19.endMin == 1080
            && parsed19.breakMinutes != null && parsed19.breakMinutes == 60 && parsed19.filledCount() >= 3);
    ShiftSearch.Result sr19 = ShiftSearch.search(d, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null, " 카페 ");
    ok("ShiftSearch 회귀: 기간 2026-12-01~2027-01-01에서 ' 카페 ' 검색 → 3건·1,080분·근무일 3일",
        sr19.hits.size() == 3 && sr19.periodShifts == 3 && sr19.minutes == 1080 && sr19.workedDays == 3
            && sr19.hits.get(0).workplaceName().equals("카페"));
    RecentMonths.Trend trend19 = RecentMonths.of(d.workplaces, d.shifts, 1, null, 2026, 12, 6);
    ok("RecentMonths 회귀: 2026-12 기준 6개월(7월~12월)·기록 1개월(12월)·12월만 기록",
        trend19.months.size() == 6 && trend19.months.get(0).year == 2026 && trend19.months.get(0).month == 7
            && trend19.months.get(5).month == 12 && trend19.recordedMonths == 1 && trend19.months.get(5).hasRecord()
            && !trend19.months.get(4).hasRecord() && trend19.averageNet == trend19.months.get(5).net);
    PayCalculator.Result r19 = PayCalculator.calculate(d.workplaces, d.shifts, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), null);
    WeeklyAudit.Summary wa19 = WeeklyAudit.of(r19, d.workplaces);
    ok("WeeklyAudit 회귀: 12/7~12/13 18시간(3일×6시간) 1주 → 15시간 이상 개근으로 주휴 1주(37,152원)·기회 없음",
        wa19.weeks.size() == 1 && wa19.weeks.get(0).status == WeeklyAudit.STATUS_ELIGIBLE
            && wa19.weeks.get(0).minutes == 1080 && wa19.weeks.get(0).opportunity == 0
            && wa19.eligibleWeeks == 1 && wa19.earned == 37152L);
    ok("4탭 소스 계약: TAB_CALENDAR/PAY/SCAN/SETTINGS 4개·기본 탭 캘린더·configChanges에 회전/크기/uiMode 포함",
        mainSrc.contains("private static final String[] TABS = {TAB_CALENDAR, TAB_PAY, TAB_SCAN, TAB_SETTINGS};")
            && mainSrc.contains("private String tab = TAB_CALENDAR;")
            && mainSrc.contains("if (TAB_CALENDAR.equals(tab)) return calendarTopBar();")
            && mainSrc.contains("if (TAB_PAY.equals(tab)) {")
            && mainSrc.contains("} else if (TAB_SCAN.equals(tab)) {")
            && mainSrc.contains("} else if (TAB_SETTINGS.equals(tab)) {")
            && manifest.contains("android:configChanges=\"uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection\""));
    ok("360dp·태블릿 가로/세로 레이아웃 소스 계약: 360dp 달력 칸 ≥44dp·800dp > 2배·카드 내용폭 288dp·공휴일 폭 ≤ 칸·태블릿 달력 최대 720dp 가운데",
        NarrowLayout.calendarCellWidthDp(360) >= 44f && NarrowLayout.calendarCellWidthDp(800) > NarrowLayout.calendarCellWidthDp(360) * 2f
            && NarrowLayout.cardContentWidthDp(360) == 288f && NarrowLayout.calendarCellContentWidthDp(360) > 36f
            && NarrowLayout.calendarHolidayMaxWidthDp(360) <= NarrowLayout.calendarCellContentWidthDp(360)
            && NarrowLayout.calendarChipTextWidthDp(360) >= 36f && NarrowLayout.dialogWindowWidthDp(360) <= 360f
            && narrowSrc.contains("public static int calendarHolidayMaxWidthDp(int screenWidthDp)")
            && mainSrc.contains("Math.min(dp(720), getResources().getDisplayMetrics().widthPixels - dp(2 * NarrowLayout.pageSideDp(widthDp)))")
            && mainSrc.contains("private View buildDayCell(final CalendarGrid.Cell cell, NarrowLayout.CalendarCellFit fit, int maxChips)"));

    // ---- [7] 버전·문서·릴리스 준비 (v0.1.9)
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 · 절대 규칙(단색 배경·불투명 다이얼로그·아이콘 5종) 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
    String rel19 = read("docs/releases/v0.1.9.md");
    ok("CHANGELOG v0.1.9 · docs/releases/v0.1.9.md · 이전 v0.1.8 기록 유지",
        read("CHANGELOG.md").contains("## v0.1.9") && read("CHANGELOG.md").contains("## v0.1.8")
            && rel19.contains("versionCode 19") && rel19.contains("PayCal-0.1.9.apk")
            && rel19.contains("changeHint") && rel19.contains("relHasCanonical") && rel19.contains("cleanupStaleApks")
            && rel19.contains("실기기 미검증"));
    ok("docs/SOURCES.md 17절(v0.1.9) · README.md v0.1.9 절",
        read("docs/SOURCES.md").contains("## 17.") && read("docs/SOURCES.md").contains("v0.1.9")
            && read("docs/SOURCES.md").contains("changeHint") && read("docs/SOURCES.md").contains("relHasCanonical")
            && read("README.md").contains("v0.1.9 새 기능") && read("README.md").contains("changeHint")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes19 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all19 = true;
    for (String r : readmes19) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all19 = false;
    }
    ok("6개 언어 README: v0.2.0 절·versionCode 32·PayCal-0.2.0.apk·릴리스 노트·releases/latest", all19);
  }

  /**
   * v0.2.0: 마이너 도약 감사 — 스트림 HTML 스킵의 태그 안 따옴표 속성 값 주석 오인 수정,
   * AppUpdater 전수 회귀(rel 토큰·U+FFFD·attrStep·0바이트·.part 6시간·심링크), 코어 경계
   * (PayStore·BackupStamp·ScanStamp·DocumentParser·OcrMessages), ABOUT 카드 정돈,
   * 달력 요약 두 줄·근무일수(실용 개선), 360dp·태블릿 배지/스탬프 계약, 버전·문서.
   */
  private static void v020HtmlQuotedTagSkipAboutCalendarAudit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String factsSrc = read("src/dev/warage/paycal/AppFacts.java");
    String stampSrc = read("src/dev/warage/paycal/BackupStamp.java");
    String scanStampSrc = read("src/dev/warage/paycal/ScanStamp.java");
    String narrowSrc = read("src/dev/warage/paycal/NarrowLayout.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String parserSrc = read("src/dev/warage/paycal/DocumentParser.java");
    String ocrMsgSrc = read("src/dev/warage/paycal/OcrMessages.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] 스트림 HTML 스킵 수정 — 태그 안 따옴표 속성 값의 <!--·<![CDATA[·<!·<? 는 주석/선언/CDATA가 아니다
    String first = "<a href=\"/x/releases/tag/v0.0.1\">old</a>";
    String new20 = "<link rel=\"canonical\" href=\"/x/releases/tag/v0.2.0\">";
    String[] quotedPages = {
        first + "<a title=\"<!--\">x</a>" + new20,
        first + "<a title='<!--'>x</a>" + new20,
        first + "<a title=\"<![CDATA[\">x</a>" + new20,
        first + "<a title=\"<![CDATA[x\">x</a>" + new20,
        first + "<a title=\"--> <!--\">x</a>" + new20,
        first + "<a title=\"> <!--\">x</a>" + new20,
        first + "<a title=\"x\" data-y='<!--'>x</a>" + new20,
        first + "<a title=\"<!-- x -->\">x</a>" + new20,
        first + "<a <!-- rel=\"canonical\" href=\"/x/releases/tag/v0.2.0\">",
        first + "<a <![CDATA[x>y</a>" + new20,
        first + "<a title=\"<!-- --!>\">x</a>" + new20,
        first + "<a title=\"<!DOCTYPE\">x</a>" + new20
    };
    int qBad = 0;
    String qWhy = "";
    for (int p = 0; p < quotedPages.length; p++) {
      String viaStr = AppUpdater.tagFromHtml(quotedPages[p]);
      if (!"v0.2.0".equals(viaStr)) { qBad++; if (qWhy.isEmpty()) qWhy = "q" + p + " str→" + viaStr; }
      for (int c = 1; c <= 40; c++) {
        String got = readTagChunked(quotedPages[p], c, 8192);
        if (!"v0.2.0".equals(got)) { qBad++; if (qWhy.isEmpty()) qWhy = "q" + p + " c" + c + "→" + got; }
      }
      if (!"v0.2.0".equals(readTagChunked(quotedPages[p], 64, 8192))) qBad++;
    }
    ok("v0.2.0 태그 안 따옴표 속성 값의 주석/CDATA 오인 수정: 12종 페이지 × tagFromHtml·readHtmlTag(1~40·64바이트 청크) 모두 canonical v0.2.0 (" + qWhy + ")", qBad == 0);
    String emptyDecl = first + "<!>" + new20;
    String bogusDecl = first + "<!<link rel=\"canonical\" href=\"/x/releases/tag/v9.9.9\">" + new20;
    ok("v0.2.0 스트림 스킵: 빈 <!>는 제 '>'에서 닫혀 뒤 canonical을 읽고, bogus 선언 안 <link ...>는 요소가 아니다(문자 경로와 같음)",
        "v0.2.0".equals(AppUpdater.tagFromHtml(emptyDecl)) && "v0.2.0".equals(readTagChunked(emptyDecl, 1, 8192))
            && "v0.2.0".equals(readTagChunked(emptyDecl, 64, 8192))
            && "v0.2.0".equals(AppUpdater.tagFromHtml(bogusDecl)) && "v0.2.0".equals(readTagChunked(bogusDecl, 1, 8192)));
    ok("AppUpdater 소스: htmlSkip 상태 6칸(tagQuote)·sub 5 태그 안 attrStep·<!> 자기 '>'에서 닫힘·bogus 선언 안 '<' 재시작 안 함",
        updaterSrc.contains("final int[] htmlState = new int[6];")
            && updaterSrc.contains("} else if (sub == 5) {")
            && updaterSrc.contains("tagQuote = attrStep(tagQuote, b & 0xff);")
            && updaterSrc.contains("else if (b == '>') { sub = 0; skip = true; } // v0.2.0: <!> 는 빈 bogus 선언 — 자기 '>'에서 끝난다")
            && updaterSrc.contains("state[5] = tagQuote;"));
    // 진짜 주석·선언·CDATA는 그대로 건너뛰고, 기존 rel 토큰·NBSP·attrStep 동작은 그대로
    String nbsp = String.valueOf((char) 0x00A0);
    int keepBad = 0;
    if (!"v0.0.1".equals(AppUpdater.tagFromHtml(first + "<!-- " + new20 + " -->"))) keepBad++;
    if (!"v0.0.1".equals(AppUpdater.tagFromHtml(first + "<![CDATA[" + new20 + "]]>"))) keepBad++;
    if (!"v0.0.1".equals(readTagChunked(first + "<!-- " + new20 + " -->", 3, 8192))) keepBad++;
    if (!"v0.0.1".equals(AppUpdater.tagFromHtml(first + "<link rel=\"canonical" + nbsp + "alternate\" href=\"/x/releases/tag/v9.9.9\">"))) keepBad++;
    if (!"v0.0.1".equals(readTagChunked(first + "<link rel=\"canonical" + nbsp + "alternate\" href=\"/x/releases/tag/v9.9.9\">", 5, 8192))) keepBad++;
    String relTok = "<link rel=\"canonical alternate\" href=\"/x/releases/tag/v0.2.0\">";
    if (!"v0.2.0".equals(AppUpdater.tagFromHtml(relTok)) || !"v0.2.0".equals(readTagChunked(relTok, 7, 8192))) keepBad++;
    String attrStepPage = "<a x=\"1\" \"><a href=\"/x/releases/tag/v0.0.1\">x</a><link rel=\"canonical\" href=\"/x/releases/tag/v0.2.0\">";
    if (!"v0.2.0".equals(AppUpdater.tagFromHtml(attrStepPage))) keepBad++;
    for (int c = 1; c <= 40; c++) if (!"v0.2.0".equals(readTagChunked(attrStepPage, c, 8192))) keepBad++;
    ok("v0.2.0 회귀: 진짜 주석·CDATA 무시·NBSP 토큰 거부·rel 토큰 목록·attrStep(닫힌 값 뒤 홀로 남은 따옴표) 1~40청크 그대로", keepBad == 0);

    // ---- [2] AppUpdater 경계 재확인 — 0바이트 64/65·.part 6시간·links/심링크·storeVerifiedApk
    String zeroHtml = first + new20;
    String after64 = "none", after65 = "none";
    try {
      after64 = AppUpdater.readHtmlTag(new ZeroThenStream(64, zeroHtml.getBytes(StandardCharsets.UTF_8)), 8192);
    } catch (IOException e) {
      after64 = "IOERR";
    }
    try {
      after65 = AppUpdater.readHtmlTag(new ZeroThenStream(65, zeroHtml.getBytes(StandardCharsets.UTF_8)), 8192);
    } catch (IOException e) {
      after65 = "IOERR";
    }
    ok("readHtmlTag 0바이트 경계: 64번 일시적 0 뒤 정상 바이트는 canonical, 65번째 0에서 IOException",
        "v0.2.0".equals(after64) && "IOERR".equals(after65) && readTagZeroForeverThrows());
    eq("PART_STALE_MS 6시간 그대로", 21_600_000L, AppUpdater.PART_STALE_MS);
    File dir20 = null;
    try {
      dir20 = Files.createTempDirectory("paycal-v020-").toFile();
      long now = 1_800_000_000_000L;
      long hour = 3_600_000L;
      File exact = new File(dir20, "PayCal-0.2.0.apk.part");
      File over = new File(dir20, "PayCal-0.1.9.apk.part");
      File keep = new File(dir20, "PayCal-0.2.0.apk");
      for (File f : new File[] {exact, over, keep}) Files.write(f.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      exact.setLastModified(now - 6L * hour);
      over.setLastModified(now - 6L * hour - 1L);
      int rm = AppUpdater.cleanupStaleApks(dir20, "PayCal-0.2.0.apk", now);
      ok("cleanupStaleApks .part 경계: 정확히 6시간 보존·6h+1ms 삭제·keep APK 보존", rm == 1 && exact.isFile() && !over.exists() && keep.isFile());
      File target = new File(dir20, "target");
      if (!target.mkdirs()) throw new IOException("mkdirs failed");
      File victim = new File(target, "PayCal-0.1.0.apk");
      File victimPart = new File(target, "PayCal-0.1.0.apk.part");
      Files.write(victim.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      Files.write(victimPart.toPath(), "x".getBytes(StandardCharsets.UTF_8));
      victimPart.setLastModified(now - 24L * hour);
      File linkDir = new File(dir20, "updates-link");
      try {
        Files.createSymbolicLink(linkDir.toPath(), target.toPath());
        int rmLink = AppUpdater.cleanupStaleApks(linkDir, null, now);
        boolean dirThrew = false;
        try {
          AppUpdater.storeVerifiedApk(linkDir, "PayCal-0.2.0.apk", new byte[] {1, 2, 3});
        } catch (IOException e) {
          dirThrew = true;
        }
        ok("심링크 방어: 링크된 updates 디렉터리는 0개 삭제·대상 파일 보존 · storeVerifiedApk는 unsafe cache dir로 거부",
            rmLink == 0 && victim.isFile() && victimPart.isFile() && dirThrew
                && !new File(target, "PayCal-0.2.0.apk").exists()
                && updaterSrc.contains("if (isSymlink(dir)) return 0;")
                && updaterSrc.contains("if (isSymlink(dir)) throw new IOException(\"unsafe cache dir\");"));
      } catch (UnsupportedOperationException | IOException e) {
        ok("심링크 테스트: 이 파일시스템이 심링크를 지원하지 않아 생략", true);
      }
    } catch (IOException e) {
      ok("v0.2.0 cleanupStaleApks 준비: " + e.getMessage(), false);
    } finally {
      if (dir20 != null) deleteTree(dir20);
    }

    // ---- [3] 코어 경계 — PayStore.cleanText·BackupStamp·ScanStamp·DocumentParser·OcrMessages
    ok("PayStore.cleanText 경계: NUL 제거·U+2028 줄바꿈·짝 없는 서로게이트 U+FFFD·U+FFFE/U+FFFF 제거·unsafeCharCount 일치",
        "ab\nc".equals(PayStore.cleanText("a" + (char) 0 + "b" + (char) 0x2028 + "c"))
            && "x\uFFFD".equals(PayStore.cleanText("x\uD83D"))
            && "".equals(PayStore.cleanText("\uFFFE\uFFFF"))
            && PayStore.cleanText("😀").equals("😀")
            && PayStore.unsafeCharCount("a" + (char) 0 + "b" + (char) 0x2028 + "c") == 2
            && PayStore.unsafeCharCount("😀") == 0 && PayStore.unsafeCharCount("\uD83D") == 1);
    BackupStamp bMax = BackupStamp.parse(BackupStamp.MAX_AT_MS + "|9999999|9999999|9999999");
    ok("BackupStamp 경계: 상한 시각(MAX_AT_MS)·상한 9,999,999 유효, 16~17자리·상한 초과·전각/아랍어 숫자·빈 칸·시각 0 이하 거부",
        bMax != null && bMax.atMs == BackupStamp.MAX_AT_MS && bMax.workplaces == 9_999_999
            && BackupStamp.parse("9999999999999999|9999999|9999999|9999999") == null
            && BackupStamp.parse("10000000000000000|2|35|3") == null && BackupStamp.parse("1|10000000|0|0") == null
            && BackupStamp.parse("1|2147483648|0|0") == null && BackupStamp.parse("1|2|35|") == null
            && BackupStamp.parse("１|2|35|3") == null && BackupStamp.parse("1|2|٣٥|3") == null
            && BackupStamp.parse("0|2|35|3") == null && BackupStamp.parse("000|2|35|3") == null);
    ok("ScanStamp 경계: 상한 시각(MAX_AT_MS)·항목 99 유효, 16~17자리·100·int 오버플로우·결과/항목 불일치 거부, encode 자름",
        ScanStamp.parse(ScanStamp.MAX_AT_MS + "|0|99") != null && ScanStamp.parse(ScanStamp.MAX_AT_MS + "|2|0") != null
            && ScanStamp.parse("9999999999999999|0|99") == null
            && ScanStamp.parse("10000000000000000|0|1") == null && ScanStamp.parse("1|0|100") == null
            && ScanStamp.parse("1|0|2147483648") == null && ScanStamp.parse("1|1|1") == null
            && ScanStamp.parse("1|2|1") == null && ScanStamp.parse("1|0|0") == null
            && ScanStamp.parse("１|0|1") == null && ScanStamp.parse("1|٠|1") == null
            && "5|0|1".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OK, 0))
            && "5|0|99".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_OK, 1000))
            && "5|1|0".equals(ScanStamp.encode(5L, ScanStamp.OUTCOME_NO_FIELDS, 9)));
    DocumentParser.Parsed pMonthly = DocumentParser.parse("급여명세서\n월급: 2,500,000원");
    ok("DocumentParser: 월급만 있으면 209시간 역산(2,500,000 → 11,960원·hourlyDerivedFromMonthly·안내 note)",
        pMonthly.monthlyWage != null && pMonthly.monthlyWage == 2_500_000L
            && pMonthly.hourlyWage != null && pMonthly.hourlyWage == 11_960L && pMonthly.hourlyDerivedFromMonthly
            && pMonthly.notes.toString().contains("209시간")
            && DocumentParser.normalizeInput("시급:\uFEFF10,320원").contains("10,320원"));
    String surrRaw = repeat("가", DocumentParser.MAX_TEXT_CHARS - 1) + "😀나";
    DocumentParser.Parsed pTrunc = DocumentParser.parse(surrRaw);
    ok("DocumentParser.truncate: 100,000자 경계가 서로게이트 앞이면 이모지를 통째로 버리고 앞 99,999자만 분석·안내 note",
        pTrunc.notes.toString().contains("앞 100,000자까지") && DocumentParser.truncate(surrRaw).length() == DocumentParser.MAX_TEXT_CHARS - 1
            && !DocumentParser.truncate(surrRaw).contains("😀"));
    ok("OcrMessages: null·OOM·사유 없음·공백 문구를 공통 문구로 정리(두 OCR 경로 같은 말투)",
        OcrMessages.describe(null).equals(OcrSpec.DEFAULT_FAILURE_MESSAGE)
            && OcrMessages.describe(new OutOfMemoryError("x")).equals(OcrSpec.OOM_MESSAGE)
            && OcrMessages.describe(new RuntimeException("boom")).equals(OcrSpec.DEFAULT_FAILURE_MESSAGE + ": boom")
            && OcrMessages.describe(new RuntimeException()).equals(OcrSpec.DEFAULT_FAILURE_MESSAGE + ": RuntimeException")
            && OcrMessages.unavailable("  ").equals(OcrSpec.DEFAULT_FAILURE_MESSAGE)
            && OcrMessages.unavailable("엔진 없음").equals("엔진 없음")
            && !ocrMsgSrc.contains("import android."));

    // ---- [4] ABOUT 앱 정보 카드 정돈 — 현재 버전 줄 · 기능 요약
    ok("AppFacts.versionLine: '현재 버전 v0.2.0' · v 접두·공백 정리 · 빈 값은 '버전 정보 없음'",
        AppFacts.versionLine("0.2.0").equals("현재 버전 v0.2.0") && AppFacts.versionLine("v0.2.0").equals("현재 버전 v0.2.0")
            && AppFacts.versionLine(" V0.2.0 ").equals("현재 버전 v0.2.0") && AppFacts.versionLine("").equals("버전 정보 없음")
            && AppFacts.versionLine(null).equals("버전 정보 없음"));
    ok("AppFacts.featureSummary: 4탭·주휴수당·사진 OCR·JSON 백업·GitHub 업데이트 요약, 기존 summaryBadge·dataLine 유지",
        AppFacts.featureSummary().contains("4탭") && AppFacts.featureSummary().contains("캘린더") && AppFacts.featureSummary().contains("사진 OCR")
            && AppFacts.featureSummary().contains("JSON 백업") && AppFacts.featureSummary().contains("GitHub 업데이트")
            && AppFacts.featureSummary().equals(AppFacts.FEATURE_SUMMARY)
            && AppFacts.summaryBadge("0.2.0", 2, 30, 3).equals("v0.2.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 3개")
            && factsSrc.contains("public static String versionLine(String versionName)")
            && factsSrc.contains("public static String featureSummary()"));
    int infoAt20 = mainSrc.indexOf("private void buildAppInfoCard(LinearLayout page)");
    int infoEnd20 = infoAt20 < 0 ? -1 : mainSrc.indexOf("\n  }", infoAt20);
    String infoSrc20 = infoAt20 < 0 || infoEnd20 < 0 ? "" : mainSrc.substring(infoAt20, infoEnd20);
    ok("ABOUT 카드 연결: versionLine·featureSummary를 보이고 summaryBadge 줄바꿈·permissionsLine/permissionsDetail/dataLine 유지",
        infoSrc20.contains("AppFacts.versionLine(ver) + \" · \" + AppFacts.permissionsLine()")
            && infoSrc20.contains("Views.caption(card, AppFacts.featureSummary());")
            && infoSrc20.contains("AppFacts.summaryBadge(ver, data.workplaces.size(), data.shifts.size(), data.templates.size())")
            && infoSrc20.contains("badge.setSingleLine(false);") && infoSrc20.contains("AppFacts.permissionsDetail()")
            && infoSrc20.contains("AppFacts.dataLine("));

    // ---- [5] v0.2.7: 달력 요약 정리 — 한 줄 요약(빈 달은 '등록된 근무 없음', 근무 달은 '예상 N원 · 근무 N일')
    ok("v0.2.7 달력 요약: CalendarSummary.line — 빈 달은 '1월 · 등록된 근무 없음', 근무 달은 '12월 예상 1,240,000원 · 근무 12일' 한 줄 말줄임·접근성 전체 문장",
        mainSrc.contains("CalendarSummary.line(month, r.net, r.workedDays, r.shiftCount)")
            && CalendarSummary.line(1, 0L, 0, 0).equals("1월 · 등록된 근무 없음")
            && CalendarSummary.line(12, 1_240_000L, 12, 12).equals("12월 예상 1,240,000원 · 근무 12일")
            && mainSrc.contains("line.setSingleLine(true);") && mainSrc.contains("line.setEllipsize(TextUtils.TruncateAt.END);")
            && mainSrc.contains("line.setContentDescription(summary);"));
    ok("NarrowLayout: CALENDAR_SUMMARY_DP 40(두 줄 예산)·CALENDAR_CHROME_DP 224 = 48+48+40+2+86",
        NarrowLayout.CALENDAR_SUMMARY_DP == 40 && NarrowLayout.CALENDAR_CHROME_DP == 48 + 48 + 40 + 2 + 86
            && NarrowLayout.CALENDAR_CHROME_DP == 224 && narrowSrc.contains("public static final int CALENDAR_SUMMARY_DP = 40;"));
    ok("달력 칸 세로 예산 v0.2.0 재확인: 360×640 6주 62.3dp·5주 75.0dp · 6주 칸 1+급여 · 5주 칸 2+급여 · 태블릿 세로 3칸",
        Math.abs(NarrowLayout.calendarRowHeightDp(360, 640, 6) - 62.3f) < 0.2f
            && Math.abs(NarrowLayout.calendarRowHeightDp(360, 640, 5) - 75.0f) < 0.2f
            && NarrowLayout.calendarCellFit(360, 640, 6, false, 3).maxChips == 1 && NarrowLayout.calendarCellFit(360, 640, 6, false, 3).showPay
            && NarrowLayout.calendarCellFit(360, 640, 6, true, 2).maxChips == 1 && !NarrowLayout.calendarCellFit(360, 640, 6, true, 2).showPay
            && NarrowLayout.calendarCellFit(360, 640, 5, false, 2).maxChips == 2
            && NarrowLayout.calendarCellFit(800, 1280, 6, false, 3).maxChips == 3);

    // ---- [6] 360dp·태블릿 배지/스탬프 정합성·대비 재확인
    Map<String, Integer> light20 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark20 = colorMap(read("res/values-night/colors.xml"));
    int pairs20 = 0;
    String[][] badgePairs = {
        {"op_warning", "op_surface"}, {"op_text_muted", "op_surface"}, {"op_text", "op_choice_fill"},
        {"op_on_primary_container", "op_primary_container"}, {"op_success", "op_success_container"},
        {"op_warning", "op_warning_container"}
    };
    for (String[] pr : badgePairs) {
      if (Palette.contrastRatio(light20.get(pr[0]), light20.get(pr[1])) >= 4.5
          && Palette.contrastRatio(dark20.get(pr[0]), dark20.get(pr[1])) >= 4.5) pairs20++;
    }
    ok("배지·스탬프·힌트 대비 6쌍 라이트·다크 모두 ≥ 4.5:1(주의 힌트·캡션·요약 배지 3색조)", pairs20 == badgePairs.length);
    ok("360dp 정합성 소스 계약: 요약 배지 줄바꿈·ABOUT 배지 줄바꿈·BackupStamp 힌트/ScanStamp 캡션 Views.caption·카드 내용폭 288dp",
        mainSrc.contains("badge.setSingleLine(false);") && mainSrc.contains("badge.setContentDescription(b.a11y);")
            && mainSrc.contains("TextView backupHintView = Views.caption(ex, backupHint);")
            && mainSrc.contains("Views.caption(card, ScanStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), ScanStamp.PREFS_KEY, null)));")
            && NarrowLayout.cardContentWidthDp(360) == 288f && NarrowLayout.cardContentWidthDp(800) == 704f
            && NarrowLayout.dialogInnerWidthDp(360) == 272f
            && stampSrc.contains("public String changeHint(int workplaces, int shifts, int templates)")
            && scanStampSrc.contains("public static ScanStamp parse(String raw)")
            && storeSrc.contains("public static String cleanText(String s)")
            && parserSrc.contains("static String truncate(String rawText)"));

    // ---- [7] 버전·문서·릴리스 준비 (v0.2.0)
    ok("버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 · 절대 규칙(단색 배경·불투명 다이얼로그·아이콘 5종) 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
    String rel20 = read("docs/releases/v0.2.0.md");
    ok("CHANGELOG v0.2.0 · docs/releases/v0.2.0.md · 이전 v0.1.9 기록 유지",
        read("CHANGELOG.md").contains("## v0.2.0") && read("CHANGELOG.md").contains("## v0.1.9")
            && rel20.contains("versionCode 20") && rel20.contains("PayCal-0.2.0.apk")
            && rel20.contains("htmlSkip") && rel20.contains("featureSummary") && rel20.contains("workedDays")
            && rel20.contains("실기기 미검증"));
    ok("docs/SOURCES.md 18절(v0.2.0) · README.md v0.2.0 절",
        read("docs/SOURCES.md").contains("## 18.") && read("docs/SOURCES.md").contains("v0.2.0")
            && read("docs/SOURCES.md").contains("htmlSkip") && read("docs/SOURCES.md").contains("featureSummary")
            && read("README.md").contains("v0.2.0 새 기능") && read("README.md").contains("htmlSkip")
            && read("README.md").contains("featureSummary") && read("README.md").contains("실기기 미검증"));
    String[] readmes20 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all20 = true;
    for (String r : readmes20) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all20 = false;
    }
    ok("6개 언어 README: v0.2.1 절·versionCode 32·PayCal-0.2.1.apk·릴리스 노트·releases/latest", all20);
  }

  // ---------------------------------------------------------------- v0.2.1

  private static void v021Audit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String providerSrc = read("src/dev/warage/paycal/UpdateProvider.java");
    String stampSrc = read("src/dev/warage/paycal/BackupStamp.java");
    String scanStampSrc = read("src/dev/warage/paycal/ScanStamp.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String restoreSrc = read("src/dev/warage/paycal/RestoreDelta.java");
    String viewsSrc = read("src/dev/warage/paycal/Views.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater.readHtmlTag: canonical 요소 예산을 글자(코드 포인트)로 — 한글 제목 1400자(4200바이트)
    String pre = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String korean1400 = pre + "<link title=\"" + repeat("한", 1400) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">";
    boolean korean1400Ok = "v0.2.1".equals(AppUpdater.tagFromHtml(korean1400));
    for (int c : new int[] {1, 2, 3, 7, 64, 4096}) {
      if (!"v0.2.1".equals(readTagChunked(korean1400, c, 2_000_000))) korean1400Ok = false;
    }
    ok("v0.2.1 한글 제목 1400자(4200 UTF-8 바이트, 1400 코드 포인트)가 든 canonical 링크 태그: tagFromHtml·readHtmlTag(1~4096바이트 청크) 모두 v0.2.1", korean1400Ok);
    String korean4200 = pre + "<link title=\"" + repeat("한", 4200) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">";
    ok("v0.2.1 한글 제목 4200자(4096 코드 포인트 초과)는 태그 예산을 넘겨 버리고 첫 링크 v9.9.9(두 경로 같음)",
        "v9.9.9".equals(AppUpdater.tagFromHtml(korean4200)) && "v9.9.9".equals(readTagChunked(korean4200, 64, 2_000_000))
            && "v9.9.9".equals(readTagChunked(korean4200, 1, 2_000_000)));
    ok("v0.2.1 예전에 스트림 경로만 400바이트에서 잘려 실패하던 한글 제목 100·130·133자(rel 앞) 모두 canonical",
        "v0.2.1".equals(readTagChunked(pre + "<link title=\"" + repeat("한", 100) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">", 7, 8192))
            && "v0.2.1".equals(readTagChunked(pre + "<link title=\"" + repeat("한", 130) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">", 7, 8192))
            && "v0.2.1".equals(readTagChunked(pre + "<link title=\"" + repeat("한", 133) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">", 7, 8192)));
    // 4096 글자 경계: '<link title="'(13) + N + '" rel="canonical" href="/releases/tag/v0.2.1">'(50) = N + 63글자
    String kBoundary = pre + "<link title=\"" + repeat("한", 4033) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">";
    String kOver = pre + "<link title=\"" + repeat("한", 4090) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">";
    ok("v0.2.1 코드 포인트 경계: 한글 4033자(요소 4096글자)는 canonical, 4090자는 첫 링크(두 경로 같음)",
        "v0.2.1".equals(AppUpdater.tagFromHtml(kBoundary)) && "v0.2.1".equals(readTagChunked(kBoundary, 64, 2_000_000))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(kOver)) && "v9.9.9".equals(readTagChunked(kOver, 64, 2_000_000)));
    boolean sweepOk = true;
    String sweepWhy = "";
    for (int n = 3900; n <= 4300; n++) {
      String page = pre + "<link title=\"" + repeat("한", n) + "\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">";
      String viaStr = AppUpdater.tagFromHtml(page);
      String viaStream = readTagChunked(page, 64, 2_000_000);
      if (!java.util.Objects.equals(viaStr, viaStream) || (!"v0.2.1".equals(viaStr) && !"v9.9.9".equals(viaStr))) {
        sweepOk = false;
        if (sweepWhy.isEmpty()) sweepWhy = "n=" + n + " str=" + viaStr + " stream=" + viaStream;
      }
    }
    ok("v0.2.1 예산 경계 3900~4300자 전수(401종): tagFromHtml·readHtmlTag 결과가 같고 잘린 조각 태그(\"v0.2.\") 없음(" + sweepWhy + ")", sweepOk);
    try {
      java.io.ByteArrayOutputStream rawInvalid = new java.io.ByteArrayOutputStream();
      rawInvalid.write((pre + "<link title=\"").getBytes(StandardCharsets.UTF_8));
      rawInvalid.write(new byte[] {(byte) 0xC3, 0x28, (byte) 0xFF, (byte) 0x80});
      rawInvalid.write("\" rel=\"canonical\" href=\"/releases/tag/v0.2.1\">".getBytes(StandardCharsets.UTF_8));
      boolean invOk = true;
      for (int c : new int[] {1, 2, 7}) {
        if (!"v0.2.1".equals(AppUpdater.readHtmlTag(new ChunkedStream(rawInvalid.toByteArray(), c), 2_000_000))) invOk = false;
      }
      ok("v0.2.1 잘못된 UTF-8 바이트(0xC3 0x28 0xFF 0x80)가 든 속성 뒤의 canonical 링크를 스트림 경로도 찾는다", invOk);
    } catch (IOException e) {
      ok("v0.2.1 잘못된 UTF-8 바이트 테스트 준비: " + e, false);
    }
    ok("v0.2.1 AppUpdater 소스: CANONICAL_WINDOW 4096(코드 포인트)·CANONICAL_WINDOW_BYTES=4096×4·RING_SIZE 65536·연속 바이트(10xxxxxx) 제외",
        updaterSrc.contains("private static final int CANONICAL_WINDOW = 4096;")
            && updaterSrc.contains("private static final int CANONICAL_WINDOW_BYTES = CANONICAL_WINDOW * 4;")
            && updaterSrc.contains("private static final int RING_SIZE = 65536;")
            && updaterSrc.contains("private static long windowStartCodePoints(byte[] ring, long markerStart)")
            && updaterSrc.contains("private static int countCodePoints(byte[] ring, long from, long to)")
            && updaterSrc.contains("boolean continuation = (v & 0xC0) == 0x80;")
            && updaterSrc.contains("if (!continuation && c.chars >= CANONICAL_WINDOW) {")
            && updaterSrc.contains("if ((v & 0xC0) == 0x80) continue; // 연속 바이트는 앞 글자의 일부"));

    // ---- [2] relHasCanonical: 수직 탭(U+000B)은 HTML5 ASCII 공백이 아니다 — 두 경로가 같음
    String vt = "\u000b";
    String vtPage = pre + "<link rel=\"canonical" + vt + "alternate\" href=\"/releases/tag/v0.2.1\">";
    String vtLead = pre + "<link rel=\"" + vt + "canonical\" href=\"/releases/tag/v0.2.1\">";
    ok("v0.2.1 relHasCanonical: U+000B(수직 탭)는 토큰 구분자가 아니다 — canonical\\u000balternate·\\u000bcanonical 모두 canonical 아님(문자열·스트림 경로)",
        "v9.9.9".equals(AppUpdater.tagFromHtml(vtPage)) && "v9.9.9".equals(readTagChunked(vtPage, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(vtLead)) && "v9.9.9".equals(readTagChunked(vtLead, 3, 8192)));
    String relTab = pre + "<link rel=\"canonical\talternate\" href=\"/releases/tag/v0.2.1\">";
    String relNbsp = pre + "<link rel=\"canonical\u00a0alternate\" href=\"/releases/tag/v0.2.1\">";
    String relU2028 = pre + "<link rel=\"canonical\u2028alternate\" href=\"/releases/tag/v0.2.1\">";
    String relU3000 = pre + "<link rel=\"canonical\u3000alternate\" href=\"/releases/tag/v0.2.1\">";
    String relU0085 = pre + "<link rel=\"canonical\u0085alternate\" href=\"/releases/tag/v0.2.1\">";
    String relU009b = pre + "<link rel=\"canonical\u009balternate\" href=\"/releases/tag/v0.2.1\">";
    String relFf = pre + "<link rel=\"alternate\fcanonical\" href=\"/releases/tag/v0.2.1\">";
    ok("v0.2.1 rel 토큰: ASCII 공백(탭·FF)만 구분자(인정) · NBSP·U+2028·U+3000·U+0085·U+009B는 한 토큰(거부) — 두 경로 같음",
        "v0.2.1".equals(AppUpdater.tagFromHtml(relTab)) && "v0.2.1".equals(readTagChunked(relTab, 3, 8192))
            && "v0.2.1".equals(AppUpdater.tagFromHtml(relFf)) && "v0.2.1".equals(readTagChunked(relFf, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(relNbsp)) && "v9.9.9".equals(readTagChunked(relNbsp, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(relU2028)) && "v9.9.9".equals(readTagChunked(relU2028, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(relU3000)) && "v9.9.9".equals(readTagChunked(relU3000, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(relU0085)) && "v9.9.9".equals(readTagChunked(relU0085, 3, 8192))
            && "v9.9.9".equals(AppUpdater.tagFromHtml(relU009b)) && "v9.9.9".equals(readTagChunked(relU009b, 3, 8192)));
    ok("v0.2.1 relHasCanonical 소스: isHtmlSpace는 space·\\t·\\n·\\r·\\f만(수직 탭 U+000B 없음)",
        updaterSrc.contains("return c == ' ' || c == '\\t' || c == '\\n' || c == '\\r' || c == '\\f';"));

    // ---- [3] UpdateProvider.openFile: O_NOFOLLOW + fstat S_ISREG + dup (TOCTOU 방어)
    int openAt = providerSrc.indexOf("public ParcelFileDescriptor openFile(Uri uri, String mode)");
    int openEnd = openAt < 0 ? -1 : providerSrc.indexOf("\n  @Override", openAt);
    String openFileSrc = openAt < 0 || openEnd < 0 ? "" : providerSrc.substring(openAt, openEnd);
    ok("v0.2.1 UpdateProvider.openFile: O_RDONLY|O_NOFOLLOW|O_CLOEXEC으로 한 번에 열고 fstat S_ISREG 확인 뒤 dup — 경로 재열기 없음",
        openFileSrc.contains("Os.open(f.getPath(), OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC, 0)")
            && openFileSrc.contains("Os.fstat(fd).st_mode") && openFileSrc.contains("if (!OsConstants.S_ISREG(modeBits))")
            && openFileSrc.contains("return ParcelFileDescriptor.dup(fd);") && openFileSrc.contains("Os.close(fd);")
            && openFileSrc.contains("if (mode != null && mode.contains(\"w\")) throw new SecurityException(\"read-only\");")
            && !providerSrc.contains("ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)")
            && providerSrc.contains("private static void closeQuietly(FileDescriptor fd)"));
    ok("v0.2.1 UpdateProvider.resolveApk: 링크 디렉터리·링크 항목 거부와 canonical 경로 검사는 그대로",
        providerSrc.contains("if (AppUpdater.isSymlink(dir)) return null;")
            && providerSrc.contains("if (AppUpdater.isSymlink(entry)) return null;")
            && providerSrc.contains("if (!cdir.equals(f.getParentFile())) return null;"));
    File hdir21 = null;
    try {
      hdir21 = Files.createTempDirectory("paycal-v021-").toFile();
      File victim21 = new File(hdir21, "victim.bin");
      Files.write(victim21.toPath(), "ORIGINAL".getBytes(StandardCharsets.UTF_8));
      File updates21 = new File(hdir21, "updates");
      updates21.mkdirs();
      File hardPart = new File(updates21, "PayCal-0.2.1.apk.part");
      boolean linked21 = true;
      try {
        Files.createLink(hardPart.toPath(), victim21.toPath());
      } catch (UnsupportedOperationException | IOException linkUnsupported) {
        linked21 = false;
      }
      File stored21 = AppUpdater.storeVerifiedApk(updates21, "PayCal-0.2.1.apk", new byte[] {4, 5, 6});
      if (linked21) {
        ok("v0.2.1 storeVerifiedApk: 다른 파일과 하드 링크된 남은 .part를 잘라내지 않고 지운 뒤 새로 저장(victim 보존)",
            "ORIGINAL".equals(new String(Files.readAllBytes(victim21.toPath()), StandardCharsets.UTF_8))
                && java.util.Arrays.equals(new byte[] {4, 5, 6}, Files.readAllBytes(stored21.toPath())));
      } else {
        ok("v0.2.1 하드 링크를 만들 수 없는 파일시스템(하드 링크 .part 테스트 생략)", true);
      }
    } catch (IOException e) {
      ok("v0.2.1 하드 링크 .part 테스트 준비: " + e, false);
    } finally {
      if (hdir21 != null) deleteTree(hdir21);
    }

    // ---- [4] BackupStamp·ScanStamp 시각 상한(MAX_AT_MS) — UTC+14에서도 9999년 16자
    long seoulMs21 = java.time.LocalDateTime.of(2026, 12, 26, 15, 40).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    ok("v0.2.1 BackupStamp.MAX_AT_MS == ScanStamp.MAX_AT_MS == 253402250399999(UTC+14 9999-12-31 23:59)",
        BackupStamp.MAX_AT_MS == 253402250399999L && ScanStamp.MAX_AT_MS == BackupStamp.MAX_AT_MS);
    ok("v0.2.1 BackupStamp.parse: MAX_AT_MS 유효, MAX_AT_MS+1·UTC 9999-12-31 23:59(253402300799999)·16~18자리 시각 거부",
        BackupStamp.parse(BackupStamp.MAX_AT_MS + "|2|35|3") != null
            && BackupStamp.parse((BackupStamp.MAX_AT_MS + 1) + "|2|35|3") == null
            && BackupStamp.parse("253402300799999|2|35|3") == null
            && BackupStamp.parse("253402300800000|2|35|3") == null
            && BackupStamp.parse("9999999999999999|2|35|3") == null
            && BackupStamp.parse("99999999999999999|2|35|3") == null
            && BackupStamp.parse("999999999999999999|2|35|3") == null);
    BackupStamp maxStamp21 = BackupStamp.parse(BackupStamp.MAX_AT_MS + "|2|35|3");
    String[] zones21 = {"UTC", "Asia/Seoul", "Pacific/Kiritimati", "Etc/GMT+12", "America/New_York"};
    boolean zonesOk = true;
    for (String z : zones21) {
      String lbl = maxStamp21.label(java.time.ZoneId.of(z));
      int at = lbl.indexOf(": ") + 2;
      String when = lbl.substring(at, at + 16);
      if (!when.startsWith("9999-") || !lbl.startsWith("마지막 JSON 백업: 9999-")) zonesOk = false;
    }
    ok("v0.2.1 BackupStamp.label: MAX_AT_MS가 UTC·KST·UTC+14·UTC-12·뉴욕에서 모두 네 자리 연도 9999의 16자 날짜", zonesOk);
    eq("v0.2.1 BackupStamp MAX_AT_MS KST 표시", "마지막 JSON 백업: 9999-12-31 18:59 · 근무지 2개 · 근무 35건 · 템플릿 3개",
        maxStamp21.label(java.time.ZoneId.of("Asia/Seoul")));
    eq("v0.2.1 BackupStamp MAX_AT_MS UTC+14 표시", "마지막 JSON 백업: 9999-12-31 23:59 · 근무지 2개 · 근무 35건 · 템플릿 3개",
        maxStamp21.label(java.time.ZoneId.of("Pacific/Kiritimati")));
    ok("v0.2.1 BackupStamp.encode: 범위 밖 시각을 0~MAX_AT_MS로 보정(9999999999999999→MAX, 음수→0)",
        (BackupStamp.MAX_AT_MS + "|2|35|3").equals(BackupStamp.encode(9999999999999999L, 2, 35, 3))
            && "0|2|35|3".equals(BackupStamp.encode(-5L, 2, 35, 3))
            && BackupStamp.NONE_LABEL.equals(BackupStamp.labelOrNone("9999999999999999|2|35|3")));
    ok("v0.2.1 ScanStamp.parse·encode: MAX_AT_MS 유효, MAX_AT_MS+1·16자리 시각 거부, 범위 밖 시각 보정",
        ScanStamp.parse(ScanStamp.MAX_AT_MS + "|0|3") != null && ScanStamp.parse(ScanStamp.MAX_AT_MS + "|2|0") != null
            && ScanStamp.parse((ScanStamp.MAX_AT_MS + 1) + "|0|3") == null
            && ScanStamp.parse("253402300799999|0|3") == null
            && ScanStamp.parse("9999999999999999|0|3") == null
            && (ScanStamp.MAX_AT_MS + "|0|3").equals(ScanStamp.encode(9999999999999999L, ScanStamp.OUTCOME_OK, 3))
            && "0|1|0".equals(ScanStamp.encode(-5L, ScanStamp.OUTCOME_NO_FIELDS, 3)));
    ok("v0.2.1 소스: BackupStamp·ScanStamp가 MAX_AT_MS를 정의하고 parse·label·encode에서 시각을 0~MAX_AT_MS로 보정",
        stampSrc.contains("public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L;")
            && stampSrc.contains("if (at <= 0L || at > MAX_AT_MS ||") && stampSrc.contains("private static long clampAt(long atMs)")
            && scanStampSrc.contains("public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L;")
            && scanStampSrc.contains("if (at <= 0L || at > MAX_AT_MS) return null;")
            && !stampSrc.contains("import android.") && !scanStampSrc.contains("import android."));

    // ---- [5] C1 제어 문자(U+0080–U+009F, U+0085 NEL·U+009B CSI) 이스케이프·정리
    String c1 = "a\u0085b\u009bc\u007fd";
    ok("v0.2.1 PayStore.cleanText·unsafeCharCount: C1(U+0085 NEL·U+009B CSI)·DEL 제거, 탭·줄바꿈은 유지",
        "abcd".equals(PayStore.cleanText(c1)) && PayStore.unsafeCharCount(c1) == 3
            && "a\nb\tc".equals(PayStore.cleanText("a\u0085\nb\tc\u009b")) && PayStore.unsafeCharCount("a\nb\tc") == 0
            && "ab".equals(PayStore.cleanText("a\u0080b\u009f")) && PayStore.unsafeCharCount("a\u0080b\u009f") == 2
            && storeSrc.contains("Character.isISOControl(c) && c != '\\n' && c != '\\t'"));
    ok("v0.2.1 Json.quote: C1 제어 문자를 \\uXXXX로 이스케이프하고, parse는 예전 버전이 남긴 원문 C1도 읽는다",
        "\"a\\u0085b\\u009bc\\u007fd\"".equals(Json.quote(c1))
            && Json.quote(c1).indexOf('\u0085') < 0 && Json.quote(c1).indexOf('\u009b') < 0
            && c1.equals(Json.parse(Json.quote(c1))) && c1.equals(Json.parse("\"" + c1 + "\""))
            && jsonSrc.contains("if (c < 0x20 || Character.isISOControl(c) || c == 0xFFFE || c == 0xFFFF || c == 0x2028 || c == 0x2029)"));
    String c1Json = "{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"A\\u0085B\\u009bC\",\"hourlyWage\":10320}],\"shifts\":[],\"templates\":[]}";
    BackupValidator.Result c1Res = BackupValidator.validate(c1Json);
    ok("v0.2.1 BackupValidator: 이스케이프된 C1을 제어 문자로 세어 경고하고 복원 데이터에서는 지운다",
        c1Res.ok && c1Res.cleanedChars == 2 && c1Res.data.workplaces.get(0).name.equals("ABC")
            && c1Res.warnings.toString().contains("제어문자")
            && PayStore.encode(c1Res.data, "2026-12-26T15:40:00+09:00").indexOf('\u0085') < 0);
    ok("v0.2.1 BackupStamp·ScanStamp parse: 필드에 섞인 C1 제어 문자는 숫자가 아니라 거부",
        BackupStamp.parse("1|2|35|3\u0085") == null && BackupStamp.parse("1|2|3\u009b|3") == null
            && ScanStamp.parse("1|0|3\u0085") == null && ScanStamp.parse("1\u009b|0|3") == null);

    // ---- [6] onResume: 다른 앱에 다녀오는 사이 날짜가 바뀌면(자정) 다시 그린다
    int rrAt = mainSrc.indexOf("protected void onResume() {");
    int rrEnd = rrAt < 0 ? -1 : mainSrc.indexOf("\n  @Override", rrAt);
    String onResumeSrc = rrAt < 0 || rrEnd < 0 ? "" : mainSrc.substring(rrAt, rrEnd);
    ok("v0.2.1 onResume: lastRenderedDay와 오늘이 다르면 render(), 같은 날이면 스캔 탭 클립보드 변경 때만",
        mainSrc.contains("private LocalDate lastRenderedDay;")
            && mainSrc.contains("lastRenderedDay = LocalDate.now();")
            && onResumeSrc.contains("boolean clipChanged = refreshClipboardDoc();")
            && onResumeSrc.contains("boolean dayRolled = lastRenderedDay != null && !lastRenderedDay.equals(LocalDate.now());")
            && onResumeSrc.contains("if (dayRolled || (clipChanged && TAB_SCAN.equals(tab))) render();")
            && onResumeSrc.indexOf("scheduleTimerTick();") < onResumeSrc.indexOf("boolean dayRolled")
            && !onResumeSrc.contains("refreshClipboardDoc();\n    render();"));
    ok("v0.2.1 render(): 살아 있을 때 마지막으로 그린 날짜를 맨 먼저 기록한다",
        mainSrc.contains("if (!alive()) return;\n    lastRenderedDay = LocalDate.now();\n    int oldY = scrollToTopNext ? 0 : currentScrollY();"));

    // ---- [7] 실용 개선 — JSON 백업 복원 완료 요약 (RestoreDelta)
    ok("v0.2.1 RestoreDelta.counts·signed: '근무지 2개 · 근무 38건 · 템플릿 3개', '+33건'·'-2개'·'0'",
        "근무지 2개 · 근무 38건 · 템플릿 3개".equals(RestoreDelta.counts(2, 38, 3))
            && "근무지 0개 · 근무 1,000,000건 · 템플릿 0개".equals(RestoreDelta.counts(-1, 1_000_000, -5))
            && "+33건".equals(RestoreDelta.signed(33, "건")) && "-2개".equals(RestoreDelta.signed(-2, "개"))
            && "0".equals(RestoreDelta.signed(0, "건")));
    eq("v0.2.1 RestoreDelta.changedItems: 바뀐 항목만 '근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건) · 템플릿 2 → 3개 (+1개)'",
        "근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건) · 템플릿 2 → 3개 (+1개)",
        RestoreDelta.changedItems(1, 5, 2, 2, 38, 3));
    ok("v0.2.1 RestoreDelta.changedItems: 모두 같으면 빈 문자열, 줄어들면 '-2건'",
        "".equals(RestoreDelta.changedItems(2, 35, 3, 2, 35, 3))
            && "근무 5 → 3건 (-2건)".equals(RestoreDelta.changedItems(1, 5, 2, 1, 3, 2)));
    eq("v0.2.1 RestoreDelta.beforeSection: 복원 전 이 기기와 달라진 점",
        "복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개\n달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건) · 템플릿 2 → 3개 (+1개)",
        RestoreDelta.beforeSection(1, 5, 2, 2, 38, 3));
    ok("v0.2.1 RestoreDelta.beforeSection: 기록 수가 같으면 '달라진 점: 없음 — 복원 전 이 기기의 기록 수와 같습니다.'",
        RestoreDelta.beforeSection(2, 35, 3, 2, 35, 3).endsWith("달라진 점: " + RestoreDelta.SAME_BEFORE));
    String stampRaw21 = BackupStamp.encode(seoulMs21, 2, 35, 3);
    eq("v0.2.1 RestoreDelta.backupSection: 마지막 JSON 백업과 복원한 백업의 차이(바뀐 항목만)",
        "마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개\n이번에 복원한 백업과의 차이: 근무 35 → 38건 (+3건)",
        RestoreDelta.backupSection(stampRaw21, 2, 38, 3, java.time.ZoneId.of("Asia/Seoul")));
    ok("v0.2.1 RestoreDelta.backupSection: 같으면 SAME_BACKUP, 저장값 없음·깨짐이면 null",
        RestoreDelta.backupSection(stampRaw21, 2, 35, 3, java.time.ZoneId.of("Asia/Seoul")).endsWith(": " + RestoreDelta.SAME_BACKUP)
            && RestoreDelta.backupSection(null, 2, 35, 3, java.time.ZoneId.of("Asia/Seoul")) == null
            && RestoreDelta.backupSection("garbage", 2, 35, 3, java.time.ZoneId.of("Asia/Seoul")) == null);
    ok("v0.2.1 RestoreDelta.summaryBlock: 두 문단(복원 전 이 기기 + 마지막 백업)을 빈 줄로 잇고, 백업 기록 없으면 앞 문단만",
        RestoreDelta.summaryBlock(1, 5, 2, 2, 38, 3, stampRaw21, java.time.ZoneId.of("Asia/Seoul"))
            .equals(RestoreDelta.beforeSection(1, 5, 2, 2, 38, 3) + "\n\n" + RestoreDelta.backupSection(stampRaw21, 2, 38, 3, java.time.ZoneId.of("Asia/Seoul")))
            && RestoreDelta.summaryBlock(1, 5, 2, 2, 38, 3, null, java.time.ZoneId.of("Asia/Seoul"))
            .equals(RestoreDelta.beforeSection(1, 5, 2, 2, 38, 3)));
    int restoreAt = mainSrc.indexOf("private void applyRestoredBackup(BackupValidator.Result res) {");
    int restoreEnd = restoreAt < 0 ? -1 : mainSrc.indexOf("\n  }", restoreAt);
    String restoreFn = restoreAt < 0 || restoreEnd < 0 ? "" : mainSrc.substring(restoreAt, restoreEnd);
    ok("v0.2.1 MainActivity 연결: 덮어쓰기 전 기록 수를 기억하고 RestoreDelta.summaryBlock을 복원 완료 다이얼로그에 붙인다",
        restoreFn.contains("int beforeWorkplaces = data == null ? 0 : data.workplaces.size();")
            && restoreFn.indexOf("int beforeShifts") < restoreFn.indexOf("data = res.data;")
            && restoreFn.contains("msg.append(\"\\n\\n\").append(RestoreDelta.summaryBlock(")
            && restoreFn.contains("SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null),")
            && restoreFn.contains("java.time.ZoneId.systemDefault()));")
            && restoreFn.contains("showGlassDialog(\"백업 복원 완료\", msg.toString(), \"확인\", null, null, null, false);")
            && restoreFn.indexOf("RestoreDelta.summaryBlock") < restoreFn.indexOf("if (res.hasWarnings())"));
    ok("v0.2.1 RestoreDelta: 순수 Java(Android import 없음)·run-tests.sh 컴파일 포함",
        !restoreSrc.contains("import android.") && read("tests/run-tests.sh").contains("RestoreDelta.java"));

    // ---- [8] 4탭·다이얼로그 팔레트·360dp·다크 대비·절대 규칙 재확인
    Map<String, Integer> light21 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark21 = colorMap(read("res/values-night/colors.xml"));
    ok("v0.2.1 다크/라이트 대비: op_text_muted·op_warning on op_surface·op_background 모두 ≥ 4.5:1",
        Palette.contrastRatio(light21.get("op_text_muted"), light21.get("op_surface")) >= 4.5
            && Palette.contrastRatio(dark21.get("op_text_muted"), dark21.get("op_surface")) >= 4.5
            && Palette.contrastRatio(light21.get("op_warning"), light21.get("op_surface")) >= 4.5
            && Palette.contrastRatio(dark21.get("op_warning"), dark21.get("op_surface")) >= 4.5
            && Palette.contrastRatio(light21.get("op_text_muted"), light21.get("op_background")) >= 4.5
            && Palette.contrastRatio(dark21.get("op_text_muted"), dark21.get("op_background")) >= 4.5);
    ok("v0.2.1→v0.2.7 360dp·접근성 계약 유지: 달력 요약 한 줄(40dp 예산)·ABOUT 배지 줄바꿈·BackupStamp 힌트/ScanStamp 캡션 caption·카드 288dp·다이얼로그 272dp",
        NarrowLayout.CALENDAR_SUMMARY_DP == 40 && NarrowLayout.cardContentWidthDp(360) == 288f && NarrowLayout.dialogInnerWidthDp(360) == 272f
            && mainSrc.contains("line.setSingleLine(true);")
            && mainSrc.contains("TextView backupHintView = Views.caption(ex, backupHint);")
            && mainSrc.contains("Views.caption(card, ScanStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), ScanStamp.PREFS_KEY, null)));")
            && mainSrc.contains("badge.setSingleLine(false);")
            && viewsSrc.contains("static TextView caption(LinearLayout parent, String value) {")
            && viewsSrc.contains("t.setLineSpacing(0, 1.18f);"));
    ok("v0.2.1 절대 규칙: 단색 배경 #F5F6F8/#0E1014 · 불투명 다이얼로그 DIALOG_PERCENT=0 · 아이콘 5종 · 권한 2개(INTERNET·REQUEST_INSTALL_PACKAGES)",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && countOccurrences(manifest, "<uses-permission ") == 2
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));

    // ---- [9] 버전·문서·릴리스 준비 (v0.2.1)
    ok("v0.2.1 버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2"));
    String rel21 = read("docs/releases/v0.2.1.md");
    ok("v0.2.1 CHANGELOG·docs/releases/v0.2.1.md·이전 v0.2.0 기록 유지",
        read("CHANGELOG.md").contains("## v0.2.1") && read("CHANGELOG.md").contains("## v0.2.0")
            && rel21.contains("versionCode 21") && rel21.contains("PayCal-0.2.1.apk")
            && rel21.contains("CANONICAL_WINDOW") && rel21.contains("MAX_AT_MS") && rel21.contains("O_NOFOLLOW")
            && rel21.contains("RestoreDelta") && rel21.contains("실기기 미검증"));
    ok("v0.2.1 docs/SOURCES.md 19절(v0.2.1) · README.md v0.2.1 절",
        read("docs/SOURCES.md").contains("## 19.") && read("docs/SOURCES.md").contains("v0.2.1")
            && read("docs/SOURCES.md").contains("CANONICAL_WINDOW") && read("docs/SOURCES.md").contains("RestoreDelta")
            && read("README.md").contains("v0.2.1 새 기능") && read("README.md").contains("CANONICAL_WINDOW")
            && read("README.md").contains("RestoreDelta") && read("README.md").contains("실기기 미검증"));
    String[] readmes21 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all21 = true;
    for (String r : readmes21) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all21 = false;
    }
    ok("v0.2.2 6개 언어 README: v0.2.2 절·versionCode 32·PayCal-0.2.2.apk·릴리스 노트·releases/latest", all21);
  }

  // ---------------------------------------------------------------- v0.2.2

  /**
   * v0.2.2 — 잔여 TOCTOU(apkFileIntact·ScanProvider.openFile)·HTML5 숫자 문자 참조·ASCII 대소문자·
   * SHA-256 백업 내용 지문(backupSignature)·복원 요약·360dp/접근성 회귀.
   */
  private static void v022Audit() {
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String scanProvSrc = read("src/dev/warage/paycal/ScanProvider.java");
    String stampSrc = read("src/dev/warage/paycal/BackupStamp.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String restoreSrc = read("src/dev/warage/paycal/RestoreDelta.java");
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");

    // ---- [1] AppUpdater.apkFileIntact — NOFOLLOW_LINKS 단일 열기 + isRegularNoFollow + 위치 지정 읽기
    int intactAt = updaterSrc.indexOf("public static boolean apkFileIntact(File file) {");
    int intactEnd = intactAt < 0 ? -1 : updaterSrc.indexOf("  /**\n   * v0.2.2: 연 채널의", intactAt);
    String intactFn = intactAt < 0 || intactEnd < 0 ? "" : updaterSrc.substring(intactAt, intactEnd);
    ok("v0.2.2 apkFileIntact 소스 계약: RandomAccessFile 제거 · isRegularNoFollow(열기 전·후) · FileChannel.open(READ, NOFOLLOW_LINKS) 한 번 열기 · ch.size() · 위치 지정 ch.read(buf, position + total)",
        intactFn.contains("if (file == null || isSymlink(file) || !file.isFile() || !isRegularNoFollow(file)) return false;")
            && intactFn.contains("java.nio.channels.FileChannel.open(file.toPath(),")
            && intactFn.contains("java.nio.file.StandardOpenOption.READ, java.nio.file.LinkOption.NOFOLLOW_LINKS);")
            && countOccurrences(intactFn, "isRegularNoFollow(file)") >= 2
            && intactFn.contains("long length = ch.size();")
            && intactFn.contains("if (length < 22L || length > MAX_APK_BYTES) return false;")
            && intactFn.contains("readAt(ch, head, 0L)")
            && intactFn.contains("readAt(ch, tailBuf, length - tailLen)")
            && updaterSrc.contains("int n = ch.read(buf, position + total);")
            && !intactFn.contains("new java.io.RandomAccessFile")
            && !intactFn.contains("raf.")
            && !intactFn.contains("raf.seek(")
            && !updaterSrc.contains("new java.io.RandomAccessFile")
            && updaterSrc.contains("validEocdAt(tail, i, base, length)"));
    byte[] zip22 = minimalApkZip();
    File zt22 = null;
    boolean intactRun = false;
    boolean fifoRun = false;
    String intactWhy = "";
    try {
      zt22 = Files.createTempDirectory("paycal-intact22-").toFile();
      File good = new File(zt22, "PayCal-0.2.2.apk");
      Files.write(good.toPath(), zip22);
      File link = new File(zt22, "PayCal-0.2.2-link.apk");
      boolean linkMade = false;
      try {
        Files.createSymbolicLink(link.toPath(), good.toPath());
        linkMade = true;
      } catch (UnsupportedOperationException | IOException | SecurityException e) {
        linkMade = false;
      }
      File dirAsApk = new File(zt22, "PayCal-dir.apk");
      dirAsApk.mkdirs();
      boolean goodOk = AppUpdater.apkFileIntact(good);
      boolean linkOk = !linkMade || !AppUpdater.apkFileIntact(link);
      boolean dirOk = !AppUpdater.apkFileIntact(dirAsApk);
      boolean fifoOk = true;
      File fifo = new File(zt22, "fifo.apk");
      try {
        Process pr = new ProcessBuilder("mkfifo", fifo.getAbsolutePath()).redirectErrorStream(true).start();
        fifoRun = pr.waitFor() == 0 && fifo.exists();
      } catch (Exception e) {
        fifoRun = false;
      }
      if (fifoRun) {
        long t0 = System.currentTimeMillis();
        fifoOk = !AppUpdater.apkFileIntact(fifo) && System.currentTimeMillis() - t0 < 2000;
      }
      intactRun = goodOk && linkOk && dirOk && fifoOk;
      intactWhy = "good=" + goodOk + " link=" + linkOk + " dir=" + dirOk + " fifo=" + fifoOk + "(mkfifo=" + fifoRun + ")";
    } catch (IOException e) {
      intactWhy = "err=" + e.getMessage();
    } finally {
      if (zt22 != null) deleteTree(zt22);
    }
    ok("v0.2.2 apkFileIntact 동작: 정상 ZIP true · 심링크·폴더 false · FIFO는 열지 않고 isRegularNoFollow에서 지연 없이 false — " + intactWhy,
        intactRun);

    int openAt = scanProvSrc.indexOf("public ParcelFileDescriptor openFile(Uri uri, String mode)");
    int openEnd = openAt < 0 ? -1 : scanProvSrc.indexOf("  /** v0.2.2: openFile에서", openAt);
    String openFn = openAt < 0 || openEnd < 0 ? "" : scanProvSrc.substring(openAt, openEnd);
    ok("v0.2.2 ScanProvider.openFile TOCTOU 방어: Os.open(O_NOFOLLOW|O_CLOEXEC) + fstat S_ISREG + ParcelFileDescriptor.dup + Os.close — 경로 재열기 없음",
        openFn.contains("Os.open(f.getPath(), flags, write ? 0600 : 0)")
            && openFn.contains("OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC")
            && openFn.contains("OsConstants.O_WRONLY | OsConstants.O_CREAT | OsConstants.O_TRUNC | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC")
            && openFn.contains("Os.fstat(fd).st_mode")
            && openFn.contains("if (!OsConstants.S_ISREG(modeBits))")
            && openFn.contains("return ParcelFileDescriptor.dup(fd);")
            && scanProvSrc.contains("Os.close(fd);")
            && !scanProvSrc.contains("ParcelFileDescriptor.open(f, flags)")
            && scanProvSrc.contains("import android.system.Os;")
            && scanProvSrc.contains("import android.system.OsConstants;"));

    // ---- [2] HTML5 숫자 문자 참조 + asciiEqualsIgnoreCase
    ok("v0.2.2 decodeNumericCharRefs: 십진·16진 숫자 문자 참조 해석 · &#0;·서로게이트·&#x110000; 이상 → U+FFFD(자릿수가 매우 길어도) · 상한 유효 코드 포인트/서로게이트 쌍",
        "canonical".equals(AppUpdater.decodeNumericCharRefs("canon&#105;cal"))
            && "canonical".equals(AppUpdater.decodeNumericCharRefs("&#x63;anonical"))
            && "C".equals(AppUpdater.decodeNumericCharRefs("&#X43;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#0;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#x0;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#xD800;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#xDFFF;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#55296;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#x110000;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#1114112;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#999999999999999999999999999999;"))
            && "\uFFFD".equals(AppUpdater.decodeNumericCharRefs("&#xFFFFFFFFFFFFFFFFFF;"))
            && "\uD83D\uDE00".equals(AppUpdater.decodeNumericCharRefs("&#x1F600;"))
            && new StringBuilder().appendCodePoint(0x10FFFF).toString().equals(AppUpdater.decodeNumericCharRefs("&#x10FFFF;")));
    ok("v0.2.2 decodeNumericCharRefs: C1(0x80–0x9F)은 windows-1252로 (0x80→€ · 0x85→… · 0x9F→Ÿ · 표에 없는 0x81·0x8D·0x9D는 그대로) · &#9;/&#10;/&#12;/&#13;/&#32;만 HTML5 ASCII 공백",
        "\u20AC".equals(AppUpdater.decodeNumericCharRefs("&#x80;"))
            && "\u20AC".equals(AppUpdater.decodeNumericCharRefs("&#128;"))
            && "\u201A".equals(AppUpdater.decodeNumericCharRefs("&#x82;"))
            && "\u2026".equals(AppUpdater.decodeNumericCharRefs("&#x85;"))
            && "\u2030".equals(AppUpdater.decodeNumericCharRefs("&#x89;"))
            && "\u0152".equals(AppUpdater.decodeNumericCharRefs("&#x8C;"))
            && "\u2019".equals(AppUpdater.decodeNumericCharRefs("&#x92;"))
            && "\u203A".equals(AppUpdater.decodeNumericCharRefs("&#x9B;"))
            && "\u0178".equals(AppUpdater.decodeNumericCharRefs("&#x9F;"))
            && "\u0081".equals(AppUpdater.decodeNumericCharRefs("&#x81;"))
            && "\u008D".equals(AppUpdater.decodeNumericCharRefs("&#x8D;"))
            && "\u009D".equals(AppUpdater.decodeNumericCharRefs("&#x9D;"))
            && "\t".equals(AppUpdater.decodeNumericCharRefs("&#9;"))
            && "\n".equals(AppUpdater.decodeNumericCharRefs("&#10;"))
            && "\f".equals(AppUpdater.decodeNumericCharRefs("&#12;"))
            && "\r".equals(AppUpdater.decodeNumericCharRefs("&#13;"))
            && " ".equals(AppUpdater.decodeNumericCharRefs("&#32;"))
            && "\u00A0".equals(AppUpdater.decodeNumericCharRefs("&#xA0;"))
            && "\u000B".equals(AppUpdater.decodeNumericCharRefs("&#11;")));
    ok("v0.2.2 decodeNumericCharRefs: 숫자 없음·세미콜론 없는 속성 값(뒤가 ASCII 영숫자/=)·이름 있는 참조(&amp;)·일반 글자는 그대로, 끝/공백 뒤 세미콜론 없는 참조는 해석",
        "&#;".equals(AppUpdater.decodeNumericCharRefs("&#;"))
            && "&#x;".equals(AppUpdater.decodeNumericCharRefs("&#x;"))
            && "&#xZZ;".equals(AppUpdater.decodeNumericCharRefs("&#xZZ;"))
            && "canon&#105cal".equals(AppUpdater.decodeNumericCharRefs("canon&#105cal"))
            && "&#105=1".equals(AppUpdater.decodeNumericCharRefs("&#105=1"))
            && "i ".equals(AppUpdater.decodeNumericCharRefs("&#105 "))
            && "i".equals(AppUpdater.decodeNumericCharRefs("&#105"))
            && "&amp;".equals(AppUpdater.decodeNumericCharRefs("&amp;"))
            && "R&D".equals(AppUpdater.decodeNumericCharRefs("R&D"))
            && "a&b".equals(AppUpdater.decodeNumericCharRefs("a&#38;b"))
            && "plain".equals(AppUpdater.decodeNumericCharRefs("plain"))
            && AppUpdater.decodeNumericCharRefs(null) == null);
    ok("v0.2.2 asciiEqualsIgnoreCase: ASCII만 대소문자 무시 · 터키어 ı/İ·Kelvin K 비ASCII 우회 차단 · AppUpdater에 String.equalsIgnoreCase 없음",
        AppUpdater.asciiEqualsIgnoreCase("REL", "rel")
            && AppUpdater.asciiEqualsIgnoreCase("Canonical", "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("canon\u0131cal", "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("canon\u0130cal", "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("\u212A", "K")
            && !AppUpdater.asciiEqualsIgnoreCase("\u0131", "I")
            && !AppUpdater.asciiEqualsIgnoreCase("\u0130", "i")
            && !AppUpdater.asciiEqualsIgnoreCase("rel ", "rel")
            && !AppUpdater.asciiEqualsIgnoreCase(null, "rel")
            && AppUpdater.asciiEqualsIgnoreCase((String) null, null)
            && AppUpdater.asciiEqualsIgnoreCase("xxRELxx", 2, "rel")
            && !AppUpdater.asciiEqualsIgnoreCase("xx\u0131x", 2, "i")
            && updaterSrc.indexOf(".equalsIgnoreCase(") < 0);
    String entPre = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String[] entCanon = {
      "<link rel=\"canon&#105;cal\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"&#x63;anonical\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"CANON&#x49;CAL\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"canonical&#x20;alternate\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"canonical&#9;alternate\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"canonical&#10;alternate\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"canonical&#12;alternate\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"canonical&#13;alternate\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=\"alternate&#32;canonical\" href=\"/releases/tag/v0.2.2\">",
      "<link rel=canonical&#32;alternate href=\"/releases/tag/v0.2.2\">"
    };
    String[] entNot = {
      "<link rel=\"canonical&#x85;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#0;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#xD800;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#xDFFF;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#x110000;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#xA0;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#x3000;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#x9B;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#x26;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical&#x22;alternate\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canon&#105cal\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canon\u0131cal\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canon\u0130cal\" href=\"/releases/tag/v9.9.9\">",
      "<link rel=\"canonical\u212A\" href=\"/releases/tag/v9.9.9\">"
    };
    boolean entOk = true;
    String entWhy = "";
    for (int p = 0; p < entCanon.length + entNot.length; p++) {
      boolean want = p < entCanon.length;
      String page = entPre + (want ? entCanon[p] : entNot[p - entCanon.length]);
      String expect = want ? "v0.2.2" : "v9.9.9";
      String viaStr = AppUpdater.tagFromHtml(page);
      if (!expect.equals(viaStr)) {
        entOk = false;
        entWhy += " str#" + p + "=" + viaStr;
      }
      for (int c : new int[] {1, 3, 7, 64}) {
        String viaStream = readTagChunked(page, c, 8192);
        if (!expect.equals(viaStream)) {
          entOk = false;
          entWhy += " st#" + p + "@" + c + "=" + viaStream;
          break;
        }
      }
    }
    ok("v0.2.2 HTML 숫자 참조 canonical(두 경로·1~64바이트 청크): 참조로 만든 canonical(공백 &#9;/&#10;/&#12;/&#13;/&#32;/&#x20;·따옴표 없는 값 포함)은 인정, &#0;·서로게이트·&#x110000;·NBSP·전각 공백·C1(→windows-1252)·& 결합·세미콜론 없는 영숫자·ı/İ/K 비ASCII는 거부 — " + entWhy,
        entOk && entWhy.isEmpty());

    // ---- [3] SHA-256 내용 지문(backupSignature) + BackupStamp 5칸 + changeHint
    PayData base = payData22();
    String sigBase = PayStore.backupSignature(base);
    ok("v0.2.2 PayStore.backupSignature: 소문자 64자 hex · 결정적 · exportedAt(백업 시각)과 무관 · null은 빈 문자열",
        BackupStamp.isSignature(sigBase) && sigBase.equals(PayStore.backupSignature(base.copy()))
            && sigBase.equals(sha256(PayStore.encode(base, PayStore.SIGNATURE_EXPORTED_AT)))
            && "".equals(PayStore.backupSignature(null))
            && storeSrc.contains("public static String backupSignature(PayData data)")
            && storeSrc.contains("SIGNATURE_EXPORTED_AT"));
    PayData memoW = base.copy();
    memoW.workplaces.get(0).memo = "오픈 조 변경";
    PayData wageW = base.copy();
    wageW.workplaces.get(0).hourlyWage += 100;
    PayData nameW = base.copy();
    nameW.workplaces.get(0).name = "카페2";
    PayData memoShift = base.copy();
    memoShift.shifts.get(0).memo = "메모 변경";
    PayData timeShift = base.copy();
    timeShift.shifts.get(0).startMin += 30;
    PayData absentShift = base.copy();
    absentShift.shifts.get(0).absent = true;
    PayData nameTpl = base.copy();
    nameTpl.templates.get(0).name = "오후";
    PayData countW = base.copy();
    countW.shifts.add(new Shift("s2", "w1", "2026-12-27", 540, 900, 0));
    ok("v0.2.2 backupSignature: 건수가 같아도 근무지(메모·시급·이름)·근무(메모·시간·결근)·템플릿(이름) 내용이 바뀌면 지문이 달라진다 · 건수 변화도 달라짐",
        !sigBase.equals(PayStore.backupSignature(memoW))
            && !sigBase.equals(PayStore.backupSignature(wageW))
            && !sigBase.equals(PayStore.backupSignature(nameW))
            && !sigBase.equals(PayStore.backupSignature(memoShift))
            && !sigBase.equals(PayStore.backupSignature(timeShift))
            && !sigBase.equals(PayStore.backupSignature(absentShift))
            && !sigBase.equals(PayStore.backupSignature(nameTpl))
            && !sigBase.equals(PayStore.backupSignature(countW))
            && memoW.shifts.size() == base.shifts.size() && memoW.workplaces.size() == base.workplaces.size());
    PayData dirtyMemo = base.copy();
    dirtyMemo.workplaces.get(0).memo = "오픈\u0000 조";
    ok("v0.2.2 backupSignature: encode와 같은 cleanText 정리를 타서 NUL 제어문자가 지워진 내용이 같으면 같은 지문(저장·백업 문자열과 일치)",
        sigBase.equals(PayStore.backupSignature(dirtyMemo))
            && !PayStore.encode(dirtyMemo, PayStore.SIGNATURE_EXPORTED_AT).contains("\u0000"));
    long ms22 = java.time.LocalDateTime.of(2026, 12, 26, 16, 5).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    String rawSig = BackupStamp.encode(ms22, 2, 38, 3, sigBase);
    BackupStamp parsedSig = BackupStamp.parse(rawSig);
    ok("v0.2.2 BackupStamp 5칸 저장값: encode(at,w,s,t,sig) → at|w|s|t|sig · parse 왕복 · label은 예전 문구 · 지문 형식이 아니면 4칸 · 4칸은 지문 null",
        rawSig.equals(ms22 + "|2|38|3|" + sigBase)
            && parsedSig != null && sigBase.equals(parsedSig.signature)
            && parsedSig.workplaces == 2 && parsedSig.shifts == 38 && parsedSig.templates == 3
            && parsedSig.label(java.time.ZoneId.of("Asia/Seoul")).equals("마지막 JSON 백업: 2026-12-26 16:05 · 근무지 2개 · 근무 38건 · 템플릿 3개")
            && BackupStamp.encode(ms22, 2, 38, 3, null).equals(ms22 + "|2|38|3")
            && BackupStamp.encode(ms22, 2, 38, 3, "abc").equals(ms22 + "|2|38|3")
            && BackupStamp.encode(ms22, 2, 38, 3, sigBase.toUpperCase(java.util.Locale.ROOT)).equals(ms22 + "|2|38|3")
            && BackupStamp.parse(BackupStamp.encode(ms22, 2, 35, 3)).signature == null);
    ok("v0.2.2 BackupStamp.parse 5칸 경계: 지문 64자 소문자 hex만 인정 — 대문자·65자·비hex·6칸·빈 지문은 null",
        BackupStamp.parse("1|2|35|3|5") == null
            && BackupStamp.parse("1|2|35|3|") == null
            && BackupStamp.parse("1|2|35|3|" + sigBase.toUpperCase(java.util.Locale.ROOT)) == null
            && BackupStamp.parse("1|2|35|3|" + sigBase + "a") == null
            && BackupStamp.parse("1|2|35|3|" + sigBase.substring(0, 63) + "g") == null
            && BackupStamp.parse("1|2|35|3|" + sigBase + "|x") == null
            && BackupStamp.parse("1|2|35|3|" + sigBase) != null
            && BackupStamp.isSignature(sigBase) && !BackupStamp.isSignature(null)
            && !BackupStamp.isSignature(sigBase.toUpperCase(java.util.Locale.ROOT))
            && BackupStamp.SIGNATURE_LENGTH == 64);
    String otherSig = PayStore.backupSignature(memoW);
    String rawLegacy = BackupStamp.encode(ms22, 2, 38, 3);
    ok("v0.2.2 BackupStamp.changeHint(내용 지문): 건수 같고 지문 같으면 SAME_CONTENT_HINT, 지문만 다르면 CHANGED_HINT + '기록 수는 같지만 내용이 달라졌습니다.'",
        BackupStamp.SAME_CONTENT_HINT.equals("지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.")
            && BackupStamp.CONTENT_CHANGED_HINT.equals("기록 수는 같지만 내용이 달라졌습니다.")
            && BackupStamp.SAME_CONTENT_HINT.equals(BackupStamp.changeHint(rawSig, 2, 38, 3, sigBase))
            && BackupStamp.SAME_CONTENT_HINT.equals(parsedSig.changeHint(2, 38, 3, sigBase))
            && ("이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.").equals(BackupStamp.changeHint(rawSig, 2, 38, 3, otherSig))
            && BackupStamp.changeHint(rawSig, 2, 38, 3, otherSig).startsWith(BackupStamp.CHANGED_HINT));
    ok("v0.2.2 BackupStamp.changeHint 경계: 건수가 다르면 지문과 상관없이 바뀐 항목만 · 예전 4칸 스탬프·지금 지문 없음/형식 오류는 건수 비교로 폴백 · 저장값 깨짐은 null",
        "이후 변경됨 — 다시 백업하세요 · 근무 38 → 40건".equals(BackupStamp.changeHint(rawSig, 2, 40, 3, otherSig))
            && "이후 변경됨 — 다시 백업하세요 · 근무 38 → 40건".equals(BackupStamp.changeHint(rawSig, 2, 40, 3, sigBase))
            && BackupStamp.changeHint(rawLegacy, 2, 38, 3, sigBase).equals("지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.")
            && BackupStamp.changeHint(rawSig, 2, 38, 3, null).equals("지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.")
            && BackupStamp.changeHint(rawSig, 2, 38, 3, "").equals("지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.")
            && BackupStamp.changeHint(rawSig, 2, 38, 3, "not-a-signature").equals("지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.")
            && BackupStamp.changeHint(null, 2, 38, 3, sigBase) == null
            && BackupStamp.changeHint("x", 2, 38, 3, sigBase) == null
            && stampSrc.contains("public static String changeHint(String raw, int workplaces, int shifts, int templates, String nowSignature)"));

    // MainActivity 연결
    int remAt = mainSrc.indexOf("private void rememberBackupStamp() {");
    int remEnd = remAt < 0 ? -1 : mainSrc.indexOf("\n  }", remAt);
    String remFn = remAt < 0 || remEnd < 0 ? "" : mainSrc.substring(remAt, remEnd);
    int resAt = mainSrc.indexOf("private void applyRestoredBackup(BackupValidator.Result res) {");
    int resEnd = resAt < 0 ? -1 : mainSrc.indexOf("\n  }", resAt);
    String resFn = resAt < 0 || resEnd < 0 ? "" : mainSrc.substring(resAt, resEnd);
    ok("v0.2.2 MainActivity 연결: rememberBackupStamp가 내용 지문을 저장 · 내보내기 카드 changeHint에 지문 전달 · 복원은 덮어쓰기 전 지문을 기억해 전후 지문을 summaryBlock에 넘긴다",
        remFn.contains("System.currentTimeMillis(), data.workplaces.size(), data.shifts.size(), data.templates.size(),\n        PayStore.backupSignature(data))).apply();")
            && mainSrc.contains("data.workplaces.size(), data.shifts.size(), data.templates.size(),\n        PayStore.backupSignature(data));")
            && resFn.contains("String beforeSignature = data == null ? null : PayStore.backupSignature(data);")
            && resFn.indexOf("String beforeSignature") < resFn.indexOf("data = res.data;")
            && resFn.contains("String afterSignature = PayStore.backupSignature(data);")
            && resFn.contains("beforeSignature, afterSignature,\n        java.time.ZoneId.systemDefault()));"));

    // ---- [4] RestoreDelta 지문 비교 + 360dp 줄바꿈·접근성
    String stampWithSig = BackupStamp.encode(ms22, 2, 38, 3, sigBase);
    String otherStamp = BackupStamp.encode(ms22, 2, 35, 3, otherSig);
    java.time.ZoneId seoul22 = java.time.ZoneId.of("Asia/Seoul");
    ok("v0.2.2 RestoreDelta.beforeSection(지문): 건수 같고 지문 같으면 SAME_BEFORE_CONTENT, 지문 다르면 CONTENT_CHANGED · 지문 없으면 예전 SAME_BEFORE · 건수 차이가 우선",
        RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, sigBase, sigBase).endsWith("달라진 점: " + RestoreDelta.SAME_BEFORE_CONTENT)
            && RestoreDelta.SAME_BEFORE_CONTENT.equals("없음 — 복원 전 이 기기와 내용이 같습니다.")
            && RestoreDelta.CONTENT_CHANGED.equals("기록 수는 같지만 내용이 달라졌습니다.")
            && RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, sigBase, otherSig).endsWith("달라진 점: " + RestoreDelta.CONTENT_CHANGED)
            && RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, null, otherSig).endsWith("달라진 점: " + RestoreDelta.SAME_BEFORE)
            && RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, sigBase, "bad").endsWith("달라진 점: " + RestoreDelta.SAME_BEFORE)
            && RestoreDelta.beforeSection(2, 38, 3, 2, 39, 3, sigBase, sigBase).contains("근무 38 → 39건 (+1건)")
            && RestoreDelta.beforeSection(1, 5, 2, 2, 38, 3).endsWith("달라진 점: " + RestoreDelta.changedItems(1, 5, 2, 2, 38, 3)));
    ok("v0.2.2 RestoreDelta.backupSection(지문): 스탬프 지문과 복원 지문 같으면 SAME_BACKUP_CONTENT, 다르면 CONTENT_CHANGED · 예전 4칸 스탬프·복원 지문 없음은 SAME_BACKUP · 건수 차이 우선",
        RestoreDelta.backupSection(stampWithSig, 2, 38, 3, sigBase, seoul22).endsWith(": " + RestoreDelta.SAME_BACKUP_CONTENT)
            && RestoreDelta.SAME_BACKUP_CONTENT.equals("없음 — 마지막 JSON 백업과 내용이 같습니다.")
            && RestoreDelta.backupSection(stampWithSig, 2, 38, 3, otherSig, seoul22).endsWith(": " + RestoreDelta.CONTENT_CHANGED)
            && RestoreDelta.backupSection(stampWithSig, 2, 38, 3, null, seoul22).endsWith(": " + RestoreDelta.SAME_BACKUP)
            && RestoreDelta.backupSection(stampWithSig, 2, 38, 3, seoul22).endsWith(": " + RestoreDelta.SAME_BACKUP)
            && RestoreDelta.backupSection(otherStamp, 2, 38, 3, sigBase, seoul22).contains("근무 35 → 38건 (+3건)")
            && RestoreDelta.backupSection(null, 2, 38, 3, sigBase, seoul22) == null);
    String blockFull = RestoreDelta.summaryBlock(2, 35, 3, 2, 38, 3, stampWithSig, null, sigBase, seoul22);
    ok("v0.2.2 RestoreDelta.summaryBlock(지문): 복원 전·뒤 지문과 마지막 백업 지문을 모두 견줌 · 스탬프 없으면 앞 문단만 · 이전 8칸 호출은 그대로",
        blockFull.equals(RestoreDelta.beforeSection(2, 35, 3, 2, 38, 3, null, sigBase) + "\n\n" + RestoreDelta.backupSection(stampWithSig, 2, 38, 3, sigBase, seoul22))
            && RestoreDelta.summaryBlock(2, 38, 3, 2, 38, 3, stampWithSig, otherSig, sigBase, seoul22)
                .equals(RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, otherSig, sigBase) + "\n\n" + RestoreDelta.backupSection(stampWithSig, 2, 38, 3, sigBase, seoul22))
            && RestoreDelta.summaryBlock(2, 38, 3, 2, 38, 3, null, otherSig, sigBase, seoul22)
                .equals(RestoreDelta.beforeSection(2, 38, 3, 2, 38, 3, otherSig, sigBase))
            && !restoreSrc.contains("import android.") && read("tests/run-tests.sh").contains("RestoreDelta.java"));
    String worst = RestoreDelta.summaryBlock(1, 5, 2, 9_999_999, 9_999_999, 9_999_999,
        BackupStamp.encode(BackupStamp.MAX_AT_MS, 9_999_999, 9_999_999, 9_999_999, sigBase), sigBase, otherSig, seoul22);
    float maxTokenDp = 0f;
    String maxToken = "";
    for (String line : worst.split("\n")) {
      for (String tok : line.split(" ")) {
        if (tok.isEmpty()) continue;
        float wdp = 0f;
        for (int k = 0; k < tok.length(); k++) {
          char ch = tok.charAt(k);
          wdp += ch >= 0x2E80 ? 15f : 8.5f;
        }
        if (wdp > maxTokenDp) {
          maxTokenDp = wdp;
          maxToken = tok;
        }
      }
    }
    int showAt = mainSrc.indexOf("private void showGlassDialog(String title, String message");
    int showEnd = showAt < 0 ? -1 : mainSrc.indexOf("\n  /** 반환값이 true면", showAt);
    String showFn = showAt < 0 || showEnd < 0 ? "" : mainSrc.substring(showAt, showEnd);
    ok("v0.2.2 RestoreDelta 360dp 줄바꿈: 안내창 안쪽 272dp에 가장 긴 토큰도 들어가고(추정 " + Math.round(maxTokenDp) + "dp · '" + maxToken + "') 공백에서 줄바꿈 · 메시지 TextView는 줄바꿈(싱글라인·말줄임 없음)·줄간격 1.18",
        NarrowLayout.dialogInnerWidthDp(360) == 272f && maxTokenDp <= 272f && worst.indexOf('\n') > 0
            && showFn.contains("m.setLineSpacing(0f, 1.18f);")
            && !showFn.contains("m.setSingleLine")
            && !showFn.contains("m.setEllipsize")
            && showFn.contains("m.setTextColor(ink(R.color.op_text_secondary));")
            && showFn.contains("new LinearLayout.LayoutParams(-1, -2)"));
    Map<String, Integer> light22 = colorMap(read("res/values/colors.xml"));
    Map<String, Integer> dark22 = colorMap(read("res/values-night/colors.xml"));
    ok("v0.2.2 복원 요약·백업 힌트 접근성 대비: op_text_secondary(안내창 본문)와 op_warning(변경 힌트) on op_surface·op_background 라이트·다크 모두 ≥ 4.5:1",
        Palette.contrastRatio(light22.get("op_text_secondary"), light22.get("op_surface")) >= 4.5
            && Palette.contrastRatio(dark22.get("op_text_secondary"), dark22.get("op_surface")) >= 4.5
            && Palette.contrastRatio(light22.get("op_warning"), light22.get("op_surface")) >= 4.5
            && Palette.contrastRatio(dark22.get("op_warning"), dark22.get("op_surface")) >= 4.5
            && Palette.contrastRatio(light22.get("op_text_secondary"), light22.get("op_background")) >= 4.5
            && Palette.contrastRatio(dark22.get("op_text_secondary"), dark22.get("op_background")) >= 4.5);

    // ---- [5] 버전·문서·릴리스 준비(v0.2.2)·절대 규칙
    ok("v0.2.2 버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    String rel22 = read("docs/releases/v0.2.2.md");
    ok("v0.2.2 CHANGELOG·docs/releases/v0.2.2.md·이전 v0.2.1 기록 유지",
        read("CHANGELOG.md").contains("## v0.2.2") && read("CHANGELOG.md").contains("## v0.2.1")
            && rel22.contains("versionCode 22") && rel22.contains("PayCal-0.2.2.apk")
            && rel22.contains("backupSignature") && rel22.contains("NOFOLLOW_LINKS")
            && rel22.contains("decodeNumericCharRefs") && rel22.contains("S_ISREG")
            && rel22.contains("실기기 미검증"));
    ok("v0.2.2 docs/SOURCES.md 20절 · README.md v0.2.2 절",
        read("docs/SOURCES.md").contains("## 20.") && read("docs/SOURCES.md").contains("v0.2.2")
            && read("docs/SOURCES.md").contains("backupSignature") && read("docs/SOURCES.md").contains("decodeNumericCharRefs")
            && read("README.md").contains("v0.2.2 새 기능") && read("README.md").contains("backupSignature")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes22 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all22 = true;
    for (String r : readmes22) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.2.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all22 = false;
    }
    ok("v0.2.2 6개 언어 README: v0.2.2 절·versionCode 32·PayCal-0.2.2.apk·릴리스 노트·releases/latest", all22);
    ok("v0.2.2 절대 규칙: 단색 배경 #F5F6F8/#0E1014 · 불투명 다이얼로그 DIALOG_PERCENT=0 · 아이콘 5종",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
  }

  // ---------------------------------------------------------------- v0.2.3

  /**
   * v0.2.3 — 폼 하단 버튼 고정(FormDialogBox 85% 상한·ScrollView weight=1)·커스텀 달력·숫자 전용 NumberPicker 피커·
   * 정규직(월급제) baseSalary·monthlyOffDays 모델/백업/계산/표시 회귀.
   */
  private static void v023Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String styles = read("res/values/styles.xml");
    String nightStyles = read("res/values-night/styles.xml");

    // ---- [1] 폼 버튼 고정 — showFormDialog ScrollView weight=1 + FormDialogBox 85% 상한
    int formAt = mainSrc.indexOf("private Dialog showFormDialog(String title, View content");
    int formEnd = formAt < 0 ? -1 : mainSrc.indexOf("v0.1.5: 모든 다이얼로그 창 폭을", formAt);
    String formFn = formAt < 0 || formEnd < 0 ? "" : mainSrc.substring(formAt, formEnd);
    ok("v0.2.3→v0.2.7 showFormDialog: FormDialogBox(화면 85% 상한) · CappedScrollView(weight 0 · WRAP_CONTENT) · 버튼 행은 Views.actions/buttonColumn(-1, -2, weight=0) 그대로",
        formFn.contains("FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());")
            && formFn.contains("ScrollView sv = cappedScroll(content, 10);")
            && formFn.contains("box.addView(sv);")
            && !formFn.contains("LinearLayout.LayoutParams(-1, 0, 1f)")
            && mainSrc.contains("private ScrollView cappedScroll(View content, int topMarginDp)")
            && mainSrc.contains("sv.addView(content, new FrameLayout.LayoutParams(-1, -2));")
            && mainSrc.contains("private int formDialogMaxHeightPx()")
            && mainSrc.contains("DialogLayout.boxHeightPx(getResources().getDisplayMetrics().heightPixels")
            && mainSrc.contains("? Views.actions(box) : Views.buttonColumn(box);"));
    int boxAt = mainSrc.indexOf("static final class FormDialogBox extends LinearLayout");
    int boxEnd = boxAt < 0 ? -1 : mainSrc.indexOf("static final class SwipeFrameLayout extends FrameLayout", boxAt);
    String formBoxSrc = boxAt < 0 || boxEnd < 0 ? "" : mainSrc.substring(boxAt, boxEnd);
    ok("v0.2.3→v0.2.7 FormDialogBox·CappedScrollView: onMeasure에서 lp.weight·height를 바꾸지 않음 · CappedScrollView(MATCH_PARENT, WRAP_CONTENT · weight 0) · 창 높이 상한(AT_MOST) · scrollMax = max(72dp, budget − chrome)",
        mainSrc.contains("static final class FormDialogBox extends LinearLayout")
            && mainSrc.contains("static final class CappedScrollView extends ScrollView")
            && mainSrc.contains("int cap = DialogLayout.windowCapPx(maxHeightPx, size, windowBounded);")
            && mainSrc.contains("if (scroll != null) scroll.setMaxHeight(DialogLayout.scrollMaxPx(cap, chrome, minScrollPx));")
            && mainSrc.contains("super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(cap, MeasureSpec.AT_MOST));")
            && mainSrc.contains("super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Math.max(0, cap), MeasureSpec.AT_MOST));")
            && mainSrc.contains("setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,\n          LinearLayout.LayoutParams.WRAP_CONTENT));")
            && !formBoxSrc.contains("lp.weight = ")
            && !formBoxSrc.contains("lp.height =")
            && !mainSrc.contains("private ScrollView scrollChild()")
            && DialogLayout.MIN_SCROLL_DP == 72);
    ok("v0.2.3 NarrowLayout.dialogMaxHeightPx: 화면 높이의 85% 상한 — 640dp(1920px→1632) · 2400→2040 · 1001→851 · 0/음수 0",
        NarrowLayout.DIALOG_MAX_HEIGHT_PERCENT == 85
            && NarrowLayout.dialogMaxHeightPx(1920) == 1632
            && NarrowLayout.dialogMaxHeightPx(2400) == 2040
            && NarrowLayout.dialogMaxHeightPx(1001) == 851
            && NarrowLayout.dialogMaxHeightPx(0) == 0 && NarrowLayout.dialogMaxHeightPx(-5) == 0);
    ok("v0.2.3 showFormDialog 사용처: 근무지 추가/수정·근무 추가/수정·템플릿 추가/수정 모두 같은 폼 상자(하단 취소·추가/수정 저장 버튼 고정)",
        mainSrc.contains("isNew ? \"근무지 추가\" : \"근무지 수정\", content, isNew ? \"추가\" : \"수정 저장\", \"취소\"")
            && mainSrc.contains("existing == null ? \"근무 추가\" : \"근무 수정\", content, existing == null ? \"추가\" : \"수정 저장\", \"취소\"")
            && mainSrc.contains("existing == null ? \"템플릿 추가\" : \"템플릿 수정\", content, existing == null ? \"추가\" : \"수정 저장\", \"취소\"")
            && mainSrc.contains("\"이 근무지 삭제\"")
            && mainSrc.contains("showFormDialog(\"문서에서 읽은 내용 확인\", content, \"반영\", \"취소\""));

    // ---- [2] 커스텀 달력·숫자 전용 시간 피커
    ok("v0.2.3 MainActivity: 플랫폼 DatePickerDialog·TimePickerDialog·피커 스타일 0건 · pickerShell(제목+내용+하단 고정 [취소]/[확인]) · pickerDialog 생명주기 유지",
        !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog") && !mainSrc.contains("AppTheme_Picker")
            && !styles.contains("AppTheme.Picker") && !nightStyles.contains("AppTheme.Picker")
            && mainSrc.contains("private Dialog pickerShell(String title, View content, final Runnable onConfirm)")
            && mainSrc.contains("Views.button(row, \"취소\", dlg::dismiss);")
            && mainSrc.contains("Views.primaryButton(row, \"확인\", () -> {")
            && mainSrc.contains("ScrollView sv = cappedScroll(content, 10);")
            && mainSrc.contains("pickerDialog = dlg;")
            && mainSrc.contains("if (pickerDialog == dlg) pickerDialog = null;")
            && !mainSrc.contains("import android.app.DatePickerDialog;") && !mainSrc.contains("import android.app.TimePickerDialog;"));
    ok("v0.2.3 커스텀 달력: CalendarGrid 격자·< > 달 이동·'N년 N월' 제목·일~토 요일·오늘/선택/공휴일 표시·[오늘] 버튼·선택한 날짜 표시·ISO(formatDate) 저장",
        mainSrc.contains("CalendarGrid.build(shown[0], shown[1], LocalDate.now(), null, null)")
            && mainSrc.contains("minusMonths(1)") && mainSrc.contains("plusMonths(1)")
            && mainSrc.contains("title.setText(shown[0] + \"년 \" + shown[1] + \"월\");")
            && mainSrc.contains("w.setText(WEEKDAY_KO[i]);")
            && mainSrc.contains("cell.today") && mainSrc.contains("cell.holidayName")
            && mainSrc.contains("smallButton(\"오늘\", false, () -> {")
            && mainSrc.contains("String iso = DateTimeInput.formatDate(y, m, d);")
            && mainSrc.contains("if (iso != null) setDatePickerValue(field, iso);")
            && mainSrc.contains("pickerShell(\"날짜 선택\", content, () -> {"));
    ok("v0.2.3 숫자 전용 시간 피커: NumberPicker 시 0~23·분 0~59 · %02d 포맷터 · 순환 스크롤 · 키보드 입력(FOCUS_AFTER_DESCENDANTS) · 분 칩 00/15/30/45 · minutesOf로 24시간 저장",
        mainSrc.contains("timeNumberPicker(0, 23, current / 60, \"시\")")
            && mainSrc.contains("timeNumberPicker(0, 59, current % 60, \"분\")")
            && mainSrc.contains("picker.setMinValue(min);") && mainSrc.contains("picker.setMaxValue(max);")
            && mainSrc.contains("picker.setFormatter(v -> String.format(Locale.ROOT, \"%02d\", v));")
            && mainSrc.contains("picker.setWrapSelectorWheel(true);")
            && mainSrc.contains("picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);")
            && mainSrc.contains("final int[] quickMinutes = {0, 15, 30, 45};")
            && mainSrc.contains("pickerShell(\"시간 선택\", content, () -> {")
            && mainSrc.contains("DateTimeInput.minutesOf(hourOfDay, minute)"));
    ok("v0.2.3 피커 생명주기: activateDialog가 새 다이얼로그 전에 dismissPicker · pickerShell도 기존 피커를 먼저 닫음 · dismissPicker는 구독 해제 후 dismiss",
        mainSrc.contains("if (d.isShowing()) d.dismiss();") && countOccurrences(mainSrc, "dismissPicker();") >= 4
            && mainSrc.indexOf("dismissPicker();") < mainSrc.indexOf("if (activeDialog != null && activeDialog != dialog && activeDialog.isShowing())")
            && mainSrc.substring(mainSrc.indexOf("private Dialog pickerShell("), mainSrc.indexOf("private void dismissPicker()")).contains("dismissPicker();"));

    // ---- [3] 정규직(월급제) 데이터 모델·백업
    Workplace def = new Workplace();
    ok("v0.2.3 Workplace 기본값: baseSalary 0 · monthlyOffDays 0(시급제) · isSalaried/salaryBadge",
        def.baseSalary == 0 && def.monthlyOffDays == 0 && !def.isSalaried() && def.salaryBadge().isEmpty()
            && new Workplace("w1", "가게", 0, 10320).baseSalary == 0 && new Workplace("w1", "가게", 0, 10320).monthlyOffDays == 0);
    Workplace sal = new Workplace("w2", "회사", 1, 0);
    sal.baseSalary = 2_500_000L;
    sal.monthlyOffDays = 4;
    ok("v0.2.3 Workplace.copy·isSalaried·salaryBadge: '월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일' — 휴무 0이면 휴무 문구 없음",
        sal.isSalaried() && sal.copy().baseSalary == 2_500_000L && sal.copy().monthlyOffDays == 4
            && "월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일".equals(sal.salaryBadge())
            && "월급제 · 기본급 2,000,000원".equals(PayRules.salaryLabel(2_000_000L, 0))
            && PayRules.salaryLabel(0, 4).isEmpty());
    ok("v0.2.3 PayRules.salaryHourlyRate·normalizeOffDays: 기본급÷209 반올림 · 0 이하 0 · 휴무일 0~31 클램프",
        PayRules.SALARY_MONTHLY_HOURS == 209 && PayRules.MAX_OFF_DAYS == 31
            && PayRules.salaryHourlyRate(0) == 0 && PayRules.salaryHourlyRate(-5) == 0
            && PayRules.salaryHourlyRate(2_156_880L) == 10320
            && PayRules.salaryHourlyRate(2_500_000L) == 11962
            && PayRules.normalizeOffDays(-3) == 0 && PayRules.normalizeOffDays(0) == 0
            && PayRules.normalizeOffDays(31) == 31 && PayRules.normalizeOffDays(40) == 31 && PayRules.normalizeOffDays(8) == 8);
    ok("v0.2.3 PayRules.salarySummary: 없으면 빈 문자열 · 하나면 그 배지 · 여럿이면 합계·고정 휴무일 목록",
        PayRules.salarySummary(null).isEmpty() && PayRules.salarySummary(list(def)).isEmpty()
            && "월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일".equals(PayRules.salarySummary(list(sal)))
            && PayRules.salarySummary(list(sal, def)).equals("월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일")
            && PayRules.salarySummary(list(sal, sal)).equals("월급제 2곳 · 기본급 합계 5,000,000원 · 월 고정 휴무 4·4일"));
    PayData sd = new PayData();
    sd.workplaces.add(sal.copy());
    sd.shifts.add(new Shift("s1", "w2", "2026-12-26", 9 * 60, 18 * 60, 60));
    sd.templates.add(new ShiftTemplate("tpl1", "오전", "w2", 9 * 60, 15 * 60, 30));
    String salJson = PayStore.encode(sd, "2026-12-26T07:45:12+09:00");
    PayData salBack = PayStore.decode(salJson);
    PayData hourlyData = new PayData();
    hourlyData.workplaces.add(new Workplace("w1", "알바", 0, 10320));
    hourlyData.templates.add(new ShiftTemplate("tpl1", "오전", "w1", 9 * 60, 15 * 60, 30));
    String hourlyJson = PayStore.encode(hourlyData, "2026-12-26T07:45:12+09:00");
    ok("v0.2.3 PayStore encode/decode: \"baseSalary\"·\"monthlyOffDays\" 저장·왕복·재인코딩 멱등 · 시급제는 0으로 저장",
        salJson.contains("\"baseSalary\":2500000") && salJson.contains("\"monthlyOffDays\":4")
            && salBack.workplaces.get(0).baseSalary == 2_500_000L && salBack.workplaces.get(0).monthlyOffDays == 4
            && PayStore.encode(salBack, "2026-12-26T07:45:12+09:00").equals(salJson)
            && hourlyJson.contains("\"baseSalary\":0") && hourlyJson.contains("\"monthlyOffDays\":0"));
    PayData legacy23 = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"옛 가게\",\"hourlyWage\":10320}],\"shifts\":[],\"templates\":[]}");
    ok("v0.2.3 구버전 백업 복원: baseSalary·monthlyOffDays 필드가 없으면 0(시급제)으로 안전하게 기본값",
        legacy23.workplaces.get(0).baseSalary == 0 && legacy23.workplaces.get(0).monthlyOffDays == 0
            && !legacy23.workplaces.get(0).isSalaried());
    PayData clamp23 = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320,\"baseSalary\":-100,\"monthlyOffDays\":99},{\"id\":\"w2\",\"name\":\"둘째\",\"baseSalary\":99999999999999,\"monthlyOffDays\":-7}],\"shifts\":[],\"templates\":[]}");
    ok("v0.2.3 PayStore.decode 클램프: baseSalary 0~MAX_BASE_SALARY(1,000,000,000) · monthlyOffDays 0~31 · 음수/초과 보정",
        clamp23.workplaces.get(0).baseSalary == 0 && clamp23.workplaces.get(0).monthlyOffDays == 31
            && clamp23.workplaces.get(1).baseSalary == PayStore.MAX_BASE_SALARY && clamp23.workplaces.get(1).monthlyOffDays == 0
            && PayStore.MAX_MONTHLY_OFF_DAYS == 31 && PayStore.MAX_BASE_SALARY == 1_000_000_000L);
    BackupValidator.Result vb23 = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320,\"baseSalary\":-1,\"monthlyOffDays\":40}],\"shifts\":[],\"templates\":[]}");
    ok("v0.2.3 BackupValidator: baseSalary·monthlyOffDays 범위 밖은 보정 경고(월 기본급·한 달 고정 휴무일) 후 복원값 클램프",
        vb23.ok && vb23.clampedNumbers == 2 && vb23.warningText().contains("월 기본급 1건")
            && vb23.warningText().contains("한 달 고정 휴무일 1건")
            && vb23.data.workplaces.get(0).baseSalary == 0 && vb23.data.workplaces.get(0).monthlyOffDays == 31);
    PayData sigA = payData23();
    String sigA0 = PayStore.backupSignature(sigA);
    PayData sigB = sigA.copy();
    sigB.workplaces.get(0).baseSalary = 2_500_000L;
    PayData sigC = sigA.copy();
    sigC.workplaces.get(0).monthlyOffDays = 4;
    ok("v0.2.3 backupSignature: 월 기본급·한 달 고정 휴무일만 바꿔도 내용 지문이 달라진다 · 같은 값이면 그대로",
        sigA.workplaces.get(0).baseSalary == 0 && sigA.workplaces.get(0).monthlyOffDays == 0
            && !sigA0.equals(PayStore.backupSignature(sigB)) && !sigA0.equals(PayStore.backupSignature(sigC))
            && !PayStore.backupSignature(sigB).equals(PayStore.backupSignature(sigC))
            && sigA0.equals(PayStore.backupSignature(sigA.copy())));

    // ---- [4] 월급제 계산·시급제 하위 호환·주휴 점검
    LocalDate decFrom = LocalDate.of(2026, 12, 1);
    LocalDate decTo = LocalDate.of(2027, 1, 1);
    Workplace hw = new Workplace("h1", "알바", 0, 10320);
    hw.mealAllowance = 5000;
    java.util.List<Shift> hShifts = java.util.Arrays.asList(
        new Shift("h-s1", "h1", "2026-12-14", 9 * 60, 18 * 60, 60),
        new Shift("h-s2", "h1", "2026-12-15", 9 * 60, 18 * 60, 60),
        new Shift("h-s3", "h1", "2026-12-16", 9 * 60, 18 * 60, 60));
    PayCalculator.Result hr = PayCalculator.calculate(list(hw), hShifts, decFrom, decTo);
    long hBase = Math.round(1440 * 10320.0 / 60.0);
    long hWeekly = Math.round(1440 * 10320.0 / 300.0);
    ok("v0.2.3 시급제(baseSalary 0) 하위 호환: 기본급=시간×시급 · 주휴수당 · 식대 · 시급 최저임금 경고 · salaryMode false",
        !hr.workplace("h1").salaryMode && hr.workplace("h1").baseSalary == 0 && hr.salaryBasePay == 0
            && hr.basePay == hBase && hr.weeklyAllowance == hWeekly && hr.mealAllowance == 15000
            && hr.gross == hBase + hWeekly + 15000 && hr.minutes == 1440
            && PayCalculator.effectiveHourlyWage(hw) == 10320);
    ok("v0.2.3 PayCalculator.effectiveHourlyWage: 시급제=입력 시급 · 월급제=입력 시급 있으면 그 시급 · 없으면 기본급÷209",
        PayCalculator.effectiveHourlyWage(null) == 0
            && PayCalculator.effectiveHourlyWage(sal) == 11962
            && PayCalculator.effectiveHourlyWage(new Workplace("x", "x", 0, 10320)) == 10320
            && PayCalculator.effectiveHourlyWage(new Workplace("x", "x", 0, -5)) == 0);

    Workplace sw = new Workplace("sw", "회사", 2, 0);
    sw.baseSalary = 2_500_000L;
    sw.monthlyOffDays = 4;
    sw.fivePlus = true;
    sw.weeklyAllowance = true;
    sw.mealAllowance = 5000;
    sw.absenceDeduct = 100_000L;
    sw.taxMode = PayRules.TAX_FREELANCE;
    java.util.List<Shift> sShifts = new java.util.ArrayList<>();
    for (int i = 0; i < 5; i++) {
      sShifts.add(new Shift("s-" + i, "sw", LocalDate.of(2026, 12, 14 + i).toString(), 9 * 60, 19 * 60, 60));
    }
    Shift absentSal = new Shift("s-abs", "sw", "2026-12-19", 9 * 60, 19 * 60, 60);
    absentSal.absent = true;
    sShifts.add(absentSal);
    PayCalculator.Result sr = PayCalculator.calculate(list(sw), sShifts, decFrom, decTo);
    PayCalculator.WorkplaceTotal st = sr.workplace("sw");
    long rate = 11962L;
    long otExpect = Math.round(300 * (double) rate * 0.5 / 60.0);
    long grossExpect = 2_500_000L + otExpect + 25_000L - 100_000L;
    long taxableExpect = grossExpect - 25_000L;
    long incExpect = PayCalculator.pctFloor10(taxableExpect, 3.0);
    long locExpect = PayCalculator.pctFloor10(taxableExpect, 0.3);
    ok("v0.2.3 월급제 세전: 월 기본급 2,500,000 + 5인 이상 연장 가산 29,905 + 식대 25,000 - 결근 차감 100,000 = 2,454,905 · 주휴수당 0(기본급에 포함) · 기본급=월 기본급",
        st.salaryMode && st.baseSalary == 2_500_000L && st.monthlyOffDays == 4
            && st.basePay == 2_500_000L && sr.salaryBasePay == 2_500_000L && sr.basePay == 2_500_000L
            && st.overtimeMinutes == 300 && st.overtimeExtra == otExpect && otExpect == 29_905L
            && st.nightExtra == 0 && st.holidayExtra == 0
            && st.weeklyAllowance == 0 && sr.weeklyAllowance == 0
            && st.mealAllowance == 25_000L && st.absenceDeduct == 100_000L
            && st.gross == grossExpect && grossExpect == 2_454_905L
            && sr.gross == 2_454_905L);
    ok("v0.2.3 월급제 공제: 식대(비과세) 제외 과세 대상 2,429,905원에 3.3% 그대로(소득세 72,890 + 지방소득세 7,280 = 80,170) · 실수령 2,374,735",
        st.taxable == taxableExpect && taxableExpect == 2_429_905L
            && st.deductions.incomeTax == incExpect && incExpect == 72_890L
            && st.deductions.localTax == locExpect && locExpect == 7_280L
            && st.deduction == 80_170L && st.net == 2_454_905L - 80_170L && sr.net == 2_374_735L);
    ok("v0.2.3 월급제 4대보험: 과세 대상 2,429,905원에 기존 요율(국민연금 4.75%·건강보험 3.595%·장기요양 13.14%·고용보험 0.9%) · 최저임금 경고는 월급제에서 생략",
        PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).pension == PayCalculator.pctFloor10(taxableExpect, 4.75)
            && PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).health == PayCalculator.pctFloor10(taxableExpect, 3.595)
            && PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).total
                == PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).pension
                    + PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).health
                    + PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).longTermCare
                    + PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableExpect).employment
            && sr.warnings.isEmpty() && sr.minWageSpanNotice == null);
    Workplace sw2 = sw.copy();
    sw2.taxMode = PayRules.TAX_INSURANCE;
    sw2.hourlyWage = 12000; // 입력 시급이 있으면 가산수당 환산은 그 시급
    PayCalculator.Result sr2 = PayCalculator.calculate(list(sw2), sShifts, decFrom, decTo, "sw");
    PayCalculator.WorkplaceTotal st2 = sr2.workplace("sw");
    ok("v0.2.3 월급제 가산 환산: 입력 시급이 있으면 그 시급(12,000원)으로 연장 가산 · 4대보험 공제 · 월 기본급은 그대로",
        st2.overtimeExtra == Math.round(300 * 12000.0 * 0.5 / 60.0) && st2.overtimeExtra == 30_000L
            && st2.basePay == 2_500_000L && st2.deductions.pension == PayCalculator.pctFloor10(st2.taxable, 4.75)
            && st2.deductions.health == PayCalculator.pctFloor10(st2.taxable, 3.595));
    WeeklyAudit.Summary sa23 = WeeklyAudit.of(sr, list(sw));
    boolean salaryRow = false;
    for (WeeklyAudit.Week wk : sa23.weeks) {
      for (WeeklyAudit.Row row : wk.rows) {
        if ("sw".equals(row.workplaceId) && row.status == WeeklyAudit.STATUS_SALARY
            && WeeklyAudit.STATUS_SALARY_REASON.equals(row.reason) && row.forfeited == 0 && row.opportunity == 0
            && !row.weeklyAllowanceEnabled) salaryRow = true;
      }
      if (wk.anyShift && wk.status == WeeklyAudit.STATUS_SALARY && "월급제 · 기본급에 주휴 포함".equals(wk.reason())) salaryRow = true;
    }
    ok("v0.2.3 WeeklyAudit: 월급제 근무지는 STATUS_SALARY('월급제 · 기본급에 주휴 포함') — 주휴 누수·기회 0",
        salaryRow && !sa23.hasLeak() && sa23.earned == 0 && sa23.opportunity == 0 && sa23.forfeited == 0
            && WeeklyAudit.STATUS_SALARY == 6);
    // 혼합(시급제+월급제): 시급제 계산·주휴 점검은 그대로, 월급제는 기본급만 더해진다.
    PayData mix = new PayData();
    mix.workplaces.add(hw.copy());
    mix.workplaces.add(sw.copy());
    java.util.List<Shift> mixShifts = new java.util.ArrayList<>(hShifts);
    mixShifts.addAll(sShifts);
    PayCalculator.Result mixR = PayCalculator.calculate(mix.workplaces, mixShifts, decFrom, decTo);
    ok("v0.2.3 혼합 정산(시급제+월급제): 시급제 몫은 기존 그대로 + 월급제 몫은 월급제 공식 — 결과 basePay는 둘의 합",
        mixR.workplace("h1").basePay == hBase && mixR.workplace("h1").weeklyAllowance == hWeekly
            && !mixR.workplace("h1").salaryMode && mixR.workplace("sw").salaryMode
            && mixR.workplace("sw").basePay == 2_500_000L && mixR.workplace("sw").weeklyAllowance == 0
            && mixR.basePay == hBase + 2_500_000L && mixR.salaryBasePay == 2_500_000L
            && mixR.gross == mixR.workplace("h1").gross + mixR.workplace("sw").gross);

    // ---- [5] 근무지 폼·표시 연결
    ok("v0.2.3→v0.2.7 근무지 폼: '월 기본급 (원)'·'한 달 고정 휴무일 (회)' 입력칸·안내 캡션 · 숫자 키보드 · 저장 클램프(0~31·MAX_BASE_SALARY) · 월급제면 시급 비어도 저장",
        mainSrc.contains("salarySection.addView(formLabel(\"월 기본급 (원)\"));")
            && mainSrc.contains("final EditText salaryEdit = field(\"예: 1900000\", isNew || existing.baseSalary <= 0 ? \"\" : String.valueOf(existing.baseSalary), InputType.TYPE_CLASS_NUMBER);")
            && mainSrc.contains("Views.caption(salarySection, \"정직원 월 기본급은 근무 일수와 상관없이 매달 이 금액 그대로 유지되고, 추가 수당만 더해집니다.\");")
            && mainSrc.contains("salarySection.addView(formLabel(\"한 달 고정 휴무일 (회)\"));")
            && mainSrc.contains("final EditText offDaysEdit = field(\"예: 6\", isNew || existing.monthlyOffDays <= 0 ? \"\" : String.valueOf(existing.monthlyOffDays), InputType.TYPE_CLASS_NUMBER);")
            && mainSrc.contains("Views.caption(salarySection, \"한 달에 쉬는 날 수입니다. 달력 날짜 상세의 정기 휴무 사용/남음 계산에 쓰입니다.\");")
            && mainSrc.contains("if (!salaried && wage <= 0) {")
            && mainSrc.contains("if (salaried && baseSalary <= 0) {")
            && mainSrc.contains("w.baseSalary = Math.min(PayStore.MAX_BASE_SALARY, salaried ? baseSalary : 0);")
            && mainSrc.contains("w.monthlyOffDays = salaried ? PayRules.normalizeOffDays(parseIntOr(offDaysEdit.getText().toString(), 0)) : 0;"));
    ok("v0.2.3→v0.2.7 표시 연결: 근무지 목록·급여 요약·근무지별 집계·항목별 상세에 월급제 · 기본급 N원 · 월 고정 휴무 N일",
        mainSrc.contains("w.salaryBadge() + \" · 통상시급 \"")
            && mainSrc.contains("String salaryScopeNote = PayRules.salarySummary(")
            && mainSrc.contains("PayRules.salaryLabel(t.baseSalary, t.monthlyOffDays, t.fixedAllowance, t.fixedMealNonTax)")
            && mainSrc.contains("\"월급제 월 기본급 \"")
            && mainSrc.contains("\"월급제는 기본급에 포함 · 주 15시간 이상 · 개근 주 합계\"")
            && mainSrc.contains("t.salaryMode"));

    // ---- [6] 버전·문서·릴리스 준비(v0.2.3)·절대 규칙
    ok("v0.2.3 버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · AppFacts 정규직 월급제 · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("정규직 월급제")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    String rel23 = read("docs/releases/v0.2.3.md");
    ok("v0.2.3 CHANGELOG·docs/releases/v0.2.3.md·이전 v0.2.2 기록 유지",
        read("CHANGELOG.md").contains("## v0.2.3") && read("CHANGELOG.md").contains("## v0.2.2")
            && rel23.contains("versionCode 23") && rel23.contains("PayCal-0.2.3.apk")
            && rel23.contains("FormDialogBox") && rel23.contains("NumberPicker")
            && rel23.contains("baseSalary") && rel23.contains("monthlyOffDays") && rel23.contains("실기기 미검증"));
    ok("v0.2.3 docs/SOURCES.md 21절 · README.md v0.2.3 절",
        read("docs/SOURCES.md").contains("## 21.") && read("docs/SOURCES.md").contains("v0.2.3")
            && read("docs/SOURCES.md").contains("FormDialogBox") && read("docs/SOURCES.md").contains("baseSalary")
            && read("README.md").contains("v0.2.3 새 기능") && read("README.md").contains("baseSalary")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes23 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all23 = true;
    for (String r : readmes23) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.2.3")
          || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")) all23 = false;
    }
    ok("v0.2.3 6개 언어 README: v0.2.3 절·releases/latest 링크 유지", all23);
    ok("v0.2.3 절대 규칙: 단색 배경 #F5F6F8/#0E1014 · 불투명 다이얼로그 DIALOG_PERCENT=0 · 아이콘 5종",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5);
  }

  // ---------------------------------------------------------------- v0.2.4

  /**
   * v0.2.4 — 시급제·월급제 모드 분리(payType)·월 고정 수당·월 비과세 식대(20만원 한도)·당월 추가 지급·차감(PayAdjustment)·
   * 연차·반차·무급휴가·특근(Shift.leaveType/specialWork)·계산식 한 줄(PayFormula)·연봉·퇴직금 간편 계산(PayEstimate) 회귀.
   */
  private static void v024Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");

    // ---- [1] 모드 분리·고정 수당·식대 모델
    Workplace defH = new Workplace();
    ok("v0.2.4 Workplace 기본값: payType 빈 문자열(자동) · fixedAllowance 0 · fixedMealNonTax 0 · baseSalary 0이면 시급제",
        "".equals(defH.payType) && defH.fixedAllowance == 0 && defH.fixedMealNonTax == 0
            && !defH.isSalaried() && PayRules.PAY_HOURLY.equals(defH.effectivePayType()));
    Workplace legacySal = new Workplace("ls", "옛 회사", 0, 0);
    legacySal.baseSalary = 2_500_000L;
    Workplace explicitHourly = new Workplace("eh", "알바", 1, 10320);
    explicitHourly.payType = PayRules.PAY_HOURLY;
    explicitHourly.baseSalary = 2_500_000L; // 예전 월급제 값을 남겨도 시급제로 고른 근무지는 시급제
    explicitHourly.fixedAllowance = 200_000L;
    explicitHourly.monthlyOffDays = 4;
    Workplace explicitSalary = new Workplace("es", "회사", 2, 0);
    explicitSalary.payType = PayRules.PAY_SALARY;
    ok("v0.2.4 payType 해석: payType 없으면 baseSalary>0→SALARY·아니면 HOURLY · 명시한 HOURLY는 월급제 값이 남아도 시급제 · 명시한 SALARY는 기본급 0이어도 월급제",
        legacySal.isSalaried() && PayRules.PAY_SALARY.equals(legacySal.effectivePayType())
            && !explicitHourly.isSalaried() && PayRules.PAY_HOURLY.equals(explicitHourly.effectivePayType())
            && explicitSalary.isSalaried() && PayRules.PAY_SALARY.equals(explicitSalary.effectivePayType())
            && !explicitHourly.isSalaried() && explicitHourly.salaryBadge().isEmpty());
    ok("v0.2.4 PayRules.normalizePayType·resolvePayType·isKnownPayType·payTypeLabel: HOURLY/SALARY만 인정 · 그 밖은 기본급 기준 · 라벨 '시급제 (알바)'/'월급제 (정규직)'",
        PayRules.normalizePayType("SALARY").equals("SALARY") && PayRules.normalizePayType("HOURLY").equals("HOURLY")
            && PayRules.normalizePayType("salary").isEmpty() && PayRules.normalizePayType(null).isEmpty()
            && PayRules.resolvePayType("", 0).equals("HOURLY") && PayRules.resolvePayType("", 1).equals("SALARY")
            && PayRules.resolvePayType("BOGUS", 0).equals("HOURLY") && PayRules.resolvePayType("BOGUS", 5).equals("SALARY")
            && PayRules.resolvePayType("HOURLY", 5).equals("HOURLY")
            && PayRules.isKnownPayType("HOURLY") && PayRules.isKnownPayType("SALARY") && !PayRules.isKnownPayType("BOGUS")
            && PayRules.payTypeLabel("HOURLY", 0).equals("시급제 (알바)") && PayRules.payTypeLabel("SALARY", 0).equals("월급제 (정규직)"));
    Workplace copySrc = new Workplace("cp", "회사", 0, 0);
    copySrc.payType = PayRules.PAY_SALARY;
    copySrc.baseSalary = 2_500_000L;
    copySrc.fixedAllowance = 200_000L;
    copySrc.fixedMealNonTax = 250_000L;
    Workplace copied = copySrc.copy();
    ok("v0.2.4 Workplace.copy: payType(해석된 값)·fixedAllowance·fixedMealNonTax 복사",
        copied.payType.equals("SALARY") && copied.fixedAllowance == 200_000L && copied.fixedMealNonTax == 250_000L
            && copied.isSalaried());
    ok("v0.2.4 PayRules.salaryHourlyRate(기본급, 고정수당): (2,500,000+200,000)÷209 = 12,919 · 0 이하 0 · 고정수당만 있어도 환산",
        PayRules.salaryHourlyRate(2_500_000L, 200_000L) == 12919L
            && PayRules.salaryHourlyRate(2_500_000L, 0) == 11962L
            && PayRules.salaryHourlyRate(0, 0) == 0 && PayRules.salaryHourlyRate(-5, -5) == 0
            && PayRules.salaryHourlyRate(0, 209_000L) == 1000L);
    ok("v0.2.4 PayRules 비과세 식대 200,000원 한도: mealNonTaxFree·mealTaxableExcess · MEAL_NONTAX_MONTHLY_LIMIT=200,000",
        PayRules.MEAL_NONTAX_MONTHLY_LIMIT == 200_000L
            && PayRules.mealNonTaxFree(0) == 0 && PayRules.mealNonTaxFree(-5) == 0
            && PayRules.mealNonTaxFree(150_000L) == 150_000L && PayRules.mealTaxableExcess(150_000L) == 0
            && PayRules.mealNonTaxFree(200_000L) == 200_000L && PayRules.mealTaxableExcess(200_000L) == 0
            && PayRules.mealNonTaxFree(250_000L) == 200_000L && PayRules.mealTaxableExcess(250_000L) == 50_000L);
    ok("v0.2.4 PayRules.salaryLabel(4인자)·salaryOffBadge: 고정수당·식대가 0이면 v0.2.3 배지 그대로 · 있으면 덧붙임 · 배지 '고정 휴무 4일 · 특근 2일'",
        PayRules.salaryLabel(2_500_000L, 4, 0, 0).equals("월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일")
            && PayRules.salaryLabel(2_500_000L, 4, 200_000L, 200_000L)
                .equals("월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일 · 고정수당 200,000원 · 식대 200,000원")
            && PayRules.salaryOffBadge(4, 2, 0).equals("고정 휴무 4일 · 특근 2일")
            && PayRules.salaryOffBadge(4, 0, 3).equals("고정 휴무 4일 · 특근 3일")
            && PayRules.salaryOffBadge(4, 1, 3).equals("고정 휴무 4일 · 특근 3일")
            && PayRules.salaryOffBadge(4, 0, 0).equals("고정 휴무 4일 · 특근 0일")
            && PayRules.salaryOffBadge(0, 2, 0).equals("특근 2일")
            && PayRules.salaryOffBadge(0, 0, 0).isEmpty());
    ok("v0.2.4 PayRules.salarySummary: 명시한 시급제(baseSalary가 남아 있어도)는 월급제 요약에서 빠진다",
        PayRules.salarySummary(list(explicitHourly)).isEmpty()
            && PayRules.salarySummary(list(copySrc)).contains("고정수당 200,000원 · 식대 250,000원"));

    // ---- [2] Shift 휴가 상태·특근
    Shift leaveSh = new Shift("lv1", "w1", "2026-12-18", 9 * 60, 15 * 60, 0);
    leaveSh.leaveType = Shift.LEAVE_ANNUAL;
    Shift halfSh = new Shift("lv2", "w1", "2026-12-17", 9 * 60, 15 * 60, 0);
    halfSh.leaveType = Shift.LEAVE_HALF;
    Shift unpaidSh = new Shift("lv3", "w1", "2026-12-16", 9 * 60, 15 * 60, 0);
    unpaidSh.leaveType = Shift.LEAVE_UNPAID;
    unpaidSh.specialWork = true;
    Shift normalSh = new Shift("lv4", "w1", "2026-12-15", 9 * 60, 15 * 60, 0);
    ok("v0.2.4 Shift 휴가 상태: 연차=유급 480분·반차=유급 240분·무급=0분 · 작동 시간 0 · isLeave/isPaidLeave/leaveLabel/leaveShortLabel · 특근 표시",
        leaveSh.workedMinutes() == 0 && leaveSh.rawNightMinutes() == 0 && leaveSh.isLeave() && leaveSh.isPaidLeave()
            && leaveSh.leavePaidMinutes() == 480 && leaveSh.leaveLabel().equals("연차") && leaveSh.leaveShortLabel().equals("연차")
            && halfSh.leavePaidMinutes() == 240 && halfSh.leaveLabel().equals("반차")
            && unpaidSh.isLeave() && !unpaidSh.isPaidLeave() && unpaidSh.leavePaidMinutes() == 0
            && unpaidSh.leaveLabel().equals("무급휴가") && unpaidSh.leaveShortLabel().equals("무급") && unpaidSh.specialWork
            && !normalSh.isLeave() && normalSh.leavePaidMinutes() == 0 && normalSh.leaveLabel().isEmpty()
            && !normalSh.specialWork && Shift.normalizeLeave("vacation").isEmpty()
            && Shift.normalizeLeave(Shift.LEAVE_HALF).equals("half"));
    Shift copiedLv = leaveSh.copy();
    copiedLv.specialWork = true;
    ok("v0.2.4 Shift.copy: leaveType·specialWork 복사", copiedLv.leaveType.equals("annual") && copiedLv.specialWork);

    // ---- [3] PayAdjustment 모델
    ok("v0.2.4 PayAdjustment.preset: 상여금·인센티브=지급/과세 · 교통비=지급/비과세 · 가불·기타 차감=차감 · PRESETS 5종",
        PayAdjustment.PRESETS.length == 5
            && PayAdjustment.preset("상여금").deduct == false && PayAdjustment.preset("상여금").taxable
            && PayAdjustment.preset("인센티브").deduct == false && PayAdjustment.preset("인센티브").taxable
            && PayAdjustment.preset("교통비").deduct == false && !PayAdjustment.preset("교통비").taxable
            && PayAdjustment.preset("가불").deduct && !PayAdjustment.preset("가불").taxable
            && PayAdjustment.preset("기타 차감").deduct && !PayAdjustment.preset("기타 차감").taxable
            && PayAdjustment.preset("기타 차감").label.equals("기타 차감"));
    ok("v0.2.4 PayAdjustment.monthKey·normalizeMonth·isValidMonth·monthLabel: '202612'/'2026.12'/'2026-12-01' → '2026-12' · 13월·빈 값 거부",
        PayAdjustment.monthKey(2026, 12).equals("2026-12") && PayAdjustment.monthKey(2027, 1).equals("2027-01")
            && PayAdjustment.normalizeMonth("202612").equals("2026-12")
            && PayAdjustment.normalizeMonth("2026.12").equals("2026-12")
            && PayAdjustment.normalizeMonth("2026/12").equals("2026-12")
            && PayAdjustment.normalizeMonth("2026-12-01").equals("2026-12")
            && PayAdjustment.normalizeMonth("2026-13").isEmpty() && PayAdjustment.normalizeMonth("2026-00").isEmpty()
            && PayAdjustment.normalizeMonth("abc").isEmpty() && PayAdjustment.normalizeMonth(null).isEmpty()
            && PayAdjustment.isValidMonth("2026-12") && !PayAdjustment.isValidMonth("2026-13") && !PayAdjustment.isValidMonth("2026-12-01")
            && PayAdjustment.monthLabel("2026-12").equals("2026년 12월") && PayAdjustment.monthLabel("bad").isEmpty());
    PayAdjustment adjEx = PayAdjustment.preset("상여금");
    adjEx.id = "adj1";
    adjEx.month = "2026-12";
    adjEx.amount = 500_000L;
    PayAdjustment adjDeduct = PayAdjustment.preset("가불");
    adjDeduct.id = "adj2";
    adjDeduct.month = "2026-12";
    adjDeduct.amount = 100_000L;
    ok("v0.2.4 PayAdjustment.signedAmount·kindLabel·copy: 지급 +금액·차감 -금액 · '지급 · 과세'/'지급 · 비과세'/'차감'",
        adjEx.signedAmount() == 500_000L && adjDeduct.signedAmount() == -100_000L
            && adjEx.kindLabel().equals("지급 · 과세") && PayAdjustment.preset("교통비").kindLabel().equals("지급 · 비과세")
            && adjDeduct.kindLabel().equals("차감")
            && adjDeduct.copy().signedAmount() == -100_000L && adjDeduct.copy().label.equals("가불")
            && adjDeduct.copy() != adjDeduct);

    // ---- [4] 백업 encode/decode·구버전 하위 호환·클램프·지문·검증
    PayData adjData = new PayData();
    Workplace adjW = new Workplace("w2", "회사", 2, 0);
    adjW.payType = PayRules.PAY_SALARY;
    adjW.baseSalary = 2_500_000L;
    adjW.monthlyOffDays = 4;
    adjW.fixedAllowance = 200_000L;
    adjW.fixedMealNonTax = 250_000L;
    adjData.workplaces.add(adjW);
    Shift leaveShift = new Shift("s-lv", "w2", "2026-12-18", 9 * 60, 18 * 60, 60);
    leaveShift.leaveType = Shift.LEAVE_ANNUAL;
    leaveShift.specialWork = true;
    adjData.shifts.add(leaveShift);
    Shift plainShift = new Shift("s-pl", "w2", "2026-12-17", 9 * 60, 18 * 60, 60);
    adjData.shifts.add(plainShift);
    adjData.adjustments.add(adjEx.copy());
    adjData.adjustments.add(adjDeduct.copy());
    adjData.templates.add(new ShiftTemplate("tpl1", "오전", "w2", 9 * 60, 15 * 60, 30));
    String adjJson = PayStore.encode(adjData, "2026-12-26T07:45:12+09:00");
    PayData adjBack = PayStore.decode(adjJson);
    ok("v0.2.4 PayStore encode/decode: payType·fixedAllowance·fixedMealNonTax·leaveType·specialWork·adjustments 저장·왕복·재인코딩 멱등",
        adjJson.contains("\"payType\":\"SALARY\"") && adjJson.contains("\"fixedAllowance\":200000")
            && adjJson.contains("\"fixedMealNonTax\":250000") && adjJson.contains("\"leaveType\":\"annual\"")
            && adjJson.contains("\"specialWork\":true") && adjJson.contains("\"adjustments\":[")
            && adjJson.contains("\"month\":\"2026-12\"") && adjJson.contains("\"label\":\"상여금\"")
            && adjBack.workplace("w2").payType.equals("SALARY") && adjBack.workplace("w2").fixedAllowance == 200_000L
            && adjBack.workplace("w2").fixedMealNonTax == 250_000L
            && adjBack.shift("s-lv").leaveType.equals("annual") && adjBack.shift("s-lv").specialWork
            && !adjBack.shift("s-pl").isLeave() && !adjBack.shift("s-pl").specialWork
            && adjBack.adjustments.size() == 2 && adjBack.adjustments.get(0).amount == 500_000L
            && adjBack.adjustments.get(0).taxable && !adjBack.adjustments.get(0).deduct
            && adjBack.adjustments.get(1).deduct && adjBack.adjustments.get(1).signedAmount() == -100_000L
            && PayStore.encode(adjBack, "2026-12-26T07:45:12+09:00").equals(adjJson));
    ok("v0.2.4 백업 크기 절약: 일반 근무(휴가 아님·특근 아님)에는 leaveType·specialWork 키를 쓰지 않는다",
        !adjJson.substring(adjJson.indexOf("\"id\":\"s-pl\""), adjJson.indexOf("\"id\":\"s-pl\"") + 120).contains("leaveType")
            && !adjJson.substring(adjJson.indexOf("\"id\":\"s-pl\""), adjJson.indexOf("\"id\":\"s-pl\"") + 120).contains("specialWork"));
    PayData legacy24 = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":["
        + "{\"id\":\"w1\",\"name\":\"옛 알바\",\"hourlyWage\":10320},"
        + "{\"id\":\"w2\",\"name\":\"옛 회사\",\"hourlyWage\":0,\"baseSalary\":2400000,\"monthlyOffDays\":4}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900}],"
        + "\"templates\":[]}");
    ok("v0.2.4 구버전 백업 하위 호환: payType 없으면 baseSalary>0→SALARY·아니면 HOURLY · 고정수당·식대 0 · 휴가 없음 · adjustments 빈 목록",
        legacy24.workplace("w1").payType.equals("HOURLY") && !legacy24.workplace("w1").isSalaried()
            && legacy24.workplace("w2").payType.equals("SALARY") && legacy24.workplace("w2").isSalaried()
            && legacy24.workplace("w2").baseSalary == 2_400_000L && legacy24.workplace("w2").fixedAllowance == 0
            && legacy24.workplace("w2").fixedMealNonTax == 0
            && !legacy24.shift("s1").isLeave() && !legacy24.shift("s1").specialWork
            && legacy24.adjustments.isEmpty());
    PayData clamp24 = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":["
        + "{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320,\"payType\":\"BOGUS\",\"fixedAllowance\":-100,\"fixedMealNonTax\":999999999999},"
        + "{\"id\":\"w2\",\"name\":\"회사\",\"baseSalary\":2500000,\"payType\":\"SALARY\",\"fixedAllowance\":999999999999}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900,\"leaveType\":\"vacation\",\"specialWork\":\"yes\"}],"
        + "\"templates\":[],\"adjustments\":["
        + "{\"id\":\"a1\",\"workplaceId\":\"w1\",\"month\":\"2026-12\",\"label\":\"상여금\",\"amount\":-5,\"deduct\":false,\"taxable\":true},"
        + "{\"id\":\"a2\",\"workplaceId\":\"w1\",\"month\":\"2026-13\",\"label\":\"잘못된 달\",\"amount\":100},"
        + "{\"id\":\"a3\",\"month\":\"202612\",\"label\":\"\",\"amount\":999999999999},"
        + "7]}");
    ok("v0.2.4 PayStore.decode 클램프·정리: 알 수 없는 payType은 기본급 기준 · 고정수당·식대 0~MAX_FIXED_ALLOWANCE · 알 수 없는 휴가 상태 '' · 잘못된 귀속 월 항목 버림 · 음수/초과 금액 클램프 · 빈 항목명 '항목' · 숫자 아님 항목 버림",
        clamp24.workplace("w1").payType.equals("HOURLY") && clamp24.workplace("w1").fixedAllowance == 0
            && clamp24.workplace("w1").fixedMealNonTax == PayStore.MAX_FIXED_ALLOWANCE
            && clamp24.workplace("w2").fixedAllowance == PayStore.MAX_FIXED_ALLOWANCE
            && clamp24.shift("s1").leaveType.isEmpty() && !clamp24.shift("s1").specialWork
            && clamp24.adjustments.size() == 2
            && clamp24.adjustments.get(0).id.equals("a1") && clamp24.adjustments.get(0).amount == 0
            && clamp24.adjustments.get(1).month.equals("2026-12") && clamp24.adjustments.get(1).label.equals("항목")
            && clamp24.adjustments.get(1).amount == PayStore.MAX_ADJUSTMENT_AMOUNT
            && PayStore.MAX_FIXED_ALLOWANCE == 100_000_000L && PayStore.MAX_ADJUSTMENT_AMOUNT == 100_000_000L);
    PayData dupAdj = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320}],\"shifts\":[],\"templates\":[],"
        + "\"adjustments\":[{\"id\":\"a1\",\"month\":\"2026-12\",\"label\":\"상여금\",\"amount\":1},{\"id\":\"a1\",\"month\":\"2026-12\",\"label\":\"인센티브\",\"amount\":2}]}");
    ok("v0.2.4 PayStore.decode 중복 adjustments id: 첫 항목 유지·나머지 새 id",
        dupAdj.adjustments.size() == 2 && dupAdj.adjustments.get(0).id.equals("a1") && !dupAdj.adjustments.get(1).id.equals("a1"));
    PayData sig24a = payData23();
    PayData sig24b = sig24a.copy();
    sig24b.workplaces.get(0).payType = PayRules.PAY_SALARY;
    PayData sig24c = sig24a.copy();
    sig24c.workplaces.get(0).fixedAllowance = 100_000L;
    PayData sig24d = sig24a.copy();
    sig24d.workplaces.get(0).fixedMealNonTax = 200_000L;
    PayData sig24e = sig24a.copy();
    sig24e.shifts.get(0).leaveType = Shift.LEAVE_ANNUAL;
    PayData sig24f = sig24a.copy();
    sig24f.shifts.get(0).specialWork = true;
    PayData sig24g = sig24a.copy();
    sig24g.adjustments.add(adjEx.copy());
    String baseSig24 = PayStore.backupSignature(sig24a);
    ok("v0.2.4 backupSignature: payType·fixedAllowance·fixedMealNonTax·leaveType·specialWork·adjustments 어느 것만 바꿔도 내용 지문이 달라진다 · 같은 값은 그대로",
        !baseSig24.isEmpty()
            && !baseSig24.equals(PayStore.backupSignature(sig24b)) && !baseSig24.equals(PayStore.backupSignature(sig24c))
            && !baseSig24.equals(PayStore.backupSignature(sig24d)) && !baseSig24.equals(PayStore.backupSignature(sig24e))
            && !baseSig24.equals(PayStore.backupSignature(sig24f)) && !baseSig24.equals(PayStore.backupSignature(sig24g))
            && baseSig24.equals(PayStore.backupSignature(sig24a.copy()))
            && RestoreDelta.beforeSection(1, 1, 1, 1, 1, 1, baseSig24, PayStore.backupSignature(sig24g))
                .equals("복원 전 이 기기: 근무지 1개 · 근무 1건 · 템플릿 1개\n달라진 점: " + RestoreDelta.CONTENT_CHANGED));
    BackupValidator.Result vb24 = BackupValidator.validate("{\"schema\":\"paycal.v1\",\"app\":\"PayCal\",\"workplaces\":["
        + "{\"id\":\"w1\",\"name\":\"가게\",\"hourlyWage\":10320,\"payType\":\"WEIRD\",\"fixedAllowance\":-1,\"fixedMealNonTax\":99999999999}],"
        + "\"shifts\":[{\"id\":\"s1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"startMin\":540,\"endMin\":900,\"leaveType\":\"vacation\"}],"
        + "\"templates\":[],\"adjustments\":["
        + "{\"id\":\"a1\",\"workplaceId\":\"w1\",\"month\":\"2026-12\",\"label\":\"상여금\",\"amount\":500000},"
        + "{\"id\":\"a2\",\"workplaceId\":\"w1\",\"month\":\"bad\",\"label\":\"잘못된 달\",\"amount\":100},"
        + "{\"id\":\"a3\",\"workplaceId\":\"nope\",\"month\":\"2026-12\",\"label\":\"없는 근무지\",\"amount\":1},"
        + "{\"id\":\"a1\",\"workplaceId\":\"w1\",\"month\":\"2026-12\",\"label\":\"중복\",\"amount\":-10}]}");
    ok("v0.2.4 BackupValidator: payType·leaveType 이상 경고 · 고정수당·식대 범위 경고 · 잘못된 귀속 월 제외 · 없는 근무지 경고 · 중복 id 새 id · 금액 클램프 · adjustmentCount·summaryText",
        vb24.ok && vb24.adjustmentCount == 3
            && vb24.warningText().contains("알 수 없는 급여 모드(payType) 1건")
            && vb24.warningText().contains("월 고정 수당·식대 2건")
            && vb24.warningText().contains("알 수 없는 휴가 상태(leaveType) 1건")
            && vb24.warningText().contains("귀속 월(yyyy-MM)이 없거나 잘못된 추가 지급·차감 1건")
            && vb24.warningText().contains("등록되지 않은 근무지를 가리키는 추가 지급·차감 1건")
            && vb24.warningText().contains("같은 id의 추가 지급·차감 항목이 1개")
            && vb24.warningText().contains("추가 지급·차감 금액 1건")
            && vb24.clampedNumbers == 3
            && vb24.data.workplaces.get(0).payType.equals("HOURLY")
            && vb24.data.shift("s1").leaveType.isEmpty()
            && vb24.data.adjustments.size() == 3 && vb24.data.adjustments.get(2).amount == 0
            && vb24.summaryText().contains("추가 지급·차감 3건")
            && validatorSrc.contains("adjustmentCount"));
    BackupValidator.Result vb24NoAdj = BackupValidator.validate(PayStore.encode(sig24a));
    ok("v0.2.4 BackupValidator: 추가 지급·차감 없는 백업 경고 0 · summaryText에 '추가 지급·차감' 문구 없음",
        vb24NoAdj.ok && vb24NoAdj.warnings.isEmpty() && vb24NoAdj.adjustmentCount == 0
            && !vb24NoAdj.summaryText().contains("추가 지급·차감"));

    // ---- [5] 계산 — 월급제 고정 수당·비과세 식대·특근·연차
    LocalDate decFrom = LocalDate.of(2026, 12, 1);
    LocalDate decTo = LocalDate.of(2027, 1, 1);
    Workplace sw4 = new Workplace("sw", "회사", 2, 0);
    sw4.payType = PayRules.PAY_SALARY;
    sw4.baseSalary = 2_500_000L;
    sw4.monthlyOffDays = 4;
    sw4.fixedAllowance = 200_000L;
    sw4.fixedMealNonTax = 250_000L;
    sw4.fivePlus = true;
    sw4.taxMode = PayRules.TAX_INSURANCE;
    sw4.hourlyWage = 0; // 자동 환산
    java.util.List<Shift> sw4Shifts = new java.util.ArrayList<>();
    for (int i = 0; i < 5; i++) {
      sw4Shifts.add(new Shift("s4-" + i, "sw", LocalDate.of(2026, 12, 14 + i).toString(), 9 * 60, 19 * 60, 60));
    }
    PayCalculator.Result r24 = PayCalculator.calculate(list(sw4), sw4Shifts, decFrom, decTo, null,
        new java.util.ArrayList<>(), "2026-12");
    PayCalculator.WorkplaceTotal t4 = r24.workplace("sw");
    long wage4 = 12919L;
    long ot4 = Math.round(300 * (double) wage4 * 0.5 / 60.0);
    long gross4 = 2_500_000L + 200_000L + 250_000L + ot4;
    ok("v0.2.4 월급제 계산: 통상시급 (기본급 2,500,000+고정수당 200,000)÷209=12,919 · 연장 가산 · 세전 = 기본급 + 고정수당 200,000 + 월 식대 250,000 + 연장 가산 " + ot4,
        t4.salaryMode && PayRules.PAY_SALARY.equals(t4.payType) && t4.hourlyWage == wage4
            && t4.fixedAllowance == 200_000L && t4.fixedMealNonTax == 250_000L
            && t4.fixedMealNonTaxFree == 200_000L && t4.fixedMealTaxable == 50_000L
            && t4.overtimeMinutes == 300 && t4.overtimeExtra == ot4 && ot4 == 32_298L
            && t4.gross == gross4 && r24.gross == gross4 && r24.fixedAllowance == 200_000L
            && r24.fixedMealNonTax == 250_000L && r24.fixedMealTaxable == 50_000L);
    long taxable4 = gross4 - 200_000L;
    PayCalculator.Deduction d4 = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxable4);
    ok("v0.2.4 월급제 비과세 식대 200,000원 한도: 과세 대상 = 세전 − 비과세 식대 200,000 (초과 50,000은 과세) · 4대보험 공제·실수령",
        t4.taxable == taxable4 && r24.taxable == taxable4
            && t4.deduction == d4.total && r24.deduction == d4.total && d4.total > 0
            && t4.net == gross4 - d4.total && r24.net == gross4 - d4.total);
    ok("v0.2.4 계산식 한 줄(결과·근무지): 기본급 '월 기본급 2,500,000원' · 연장 '연장 5.0h × 12,919원 × 0.5' · 고정수당 · 월 식대(비과세 200,000원 + 과세 50,000원)",
        t4.baseFormula.equals("월 기본급 2,500,000원") && r24.baseFormula.equals("월 기본급 2,500,000원")
            && t4.overtimeFormula.equals("연장 5.0h × 12,919원 × 0.5") && r24.overtimeFormula.equals(t4.overtimeFormula)
            && t4.fixedAllowanceFormula.equals("월 고정 수당 200,000원")
            && t4.fixedMealFormula.equals("월 고정 식대 250,000원 · 비과세 200,000원 + 과세 50,000원")
            && r24.fixedMealFormula.equals(t4.fixedMealFormula));
    ok("v0.2.4 월급제 고정 휴무·특근 배지: 12월 31일 − 근무 5일 − 휴가 0일 = 쉰 날 26일 → 초과 0 · 특근 표시 1일 → '고정 휴무 4일 · 특근 1일'",
        t4.calendarDays == 31 && t4.restDays == 26 && t4.excessOffDays == 0 && t4.specialWorkDays == 0
            && r24.salaryOffBadge().equals("고정 휴무 4일 · 특근 0일"));
    java.util.List<Shift> sw4Special = new java.util.ArrayList<>(sw4Shifts);
    Shift spec = new Shift("s4-sp", "sw", "2026-12-20", 9 * 60, 19 * 60, 60);
    spec.specialWork = true;
    sw4Special.add(spec);
    PayCalculator.Result rSpec = PayCalculator.calculate(list(sw4), sw4Special, decFrom, decTo);
    PayCalculator.WorkplaceTotal tSpec = rSpec.workplace("sw");
    Workplace sw4Tight = sw4.copy();
    sw4Tight.monthlyOffDays = 30; // 쉰 날 25일 < 30 → 초과 5일
    PayCalculator.Result rExcess = PayCalculator.calculate(list(sw4Tight), sw4Special, decFrom, decTo);
    ok("v0.2.4 특근 집계: 특근 표시 1일 → '고정 휴무 4일 · 특근 1일' · 고정 휴무 30일이면 쉰 날 25일 → 초과 5일이 특근으로 잡혀 '고정 휴무 30일 · 특근 5일'",
        tSpec.specialWorkDays == 1 && rSpec.salaryOffBadge().equals("고정 휴무 4일 · 특근 1일")
            && rExcess.workplace("sw").restDays == 25 && rExcess.workplace("sw").excessOffDays == 5
            && rExcess.salaryOffBadge().equals("고정 휴무 30일 · 특근 5일")
            && PayRules.salaryOffBadge(4, 1, 0).equals(rSpec.salaryOffBadge()));
    Workplace sw4Direct = sw4.copy();
    sw4Direct.hourlyWage = 12000L; // 통상시급 직접 입력
    PayCalculator.Result rDirect = PayCalculator.calculate(list(sw4Direct), sw4Shifts, decFrom, decTo);
    ok("v0.2.4 통상시급 직접 입력 우선: hourlyWage 12,000 → 연장 가산 30,000원 · 자동 환산보다 우선",
        PayCalculator.effectiveHourlyWage(sw4Direct) == 12000L
            && rDirect.workplace("sw").overtimeExtra == 30_000L
            && rDirect.workplace("sw").overtimeFormula.equals("연장 5.0h × 12,000원 × 0.5"));
    // 시급제는 고정수당·월 식대가 있어도 쓰지 않는다(모드 분리)
    ok("v0.2.4 모드 분리 계산: 시급제(explicitHourly)는 fixedAllowance·monthlyOffDays·baseSalary가 남아 있어도 시급제로 계산한다",
        PayCalculator.effectiveHourlyWage(explicitHourly) == 10320L
            && PayCalculator.calculate(list(explicitHourly), java.util.Collections.<Shift>emptyList(), decFrom, decTo)
                .workplace("eh").salaryMode == false
            && PayCalculator.calculate(list(explicitHourly), java.util.Arrays.asList(new Shift("eh1", "eh", "2026-12-14", 9 * 60, 18 * 60, 60)), decFrom, decTo)
                .workplace("eh").fixedAllowance == 0);

    // ---- [6] 당월 추가 지급·차감 계산
    PayAdjustment bonus = PayAdjustment.preset("상여금");
    bonus.id = "adj1";
    bonus.workplaceId = "sw";
    bonus.month = "2026-12";
    bonus.amount = 500_000L;
    PayAdjustment transport = PayAdjustment.preset("교통비");
    transport.id = "adj2";
    transport.workplaceId = "sw";
    transport.month = "2026-12";
    transport.amount = 100_000L;
    PayAdjustment advance = PayAdjustment.preset("가불");
    advance.id = "adj3";
    advance.workplaceId = "";
    advance.month = "2026-12";
    advance.amount = 100_000L;
    java.util.List<PayAdjustment> adjs = java.util.Arrays.asList(bonus, transport, advance);
    PayCalculator.Result rAdj = PayCalculator.calculate(list(sw4), sw4Shifts, decFrom, decTo, null, adjs, "2026-12");
    PayCalculator.WorkplaceTotal tAdj = rAdj.workplace("sw");
    long grossAdj = gross4 + 500_000L + 100_000L;
    long taxableAdj = grossAdj - 200_000L - 100_000L; // 월 식대 비과세 200,000 + 교통비 비과세 100,000
    PayCalculator.Deduction dAdj = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, taxableAdj);
    ok("v0.2.4 추가 지급·차감 계산: 과세 상여금 500,000·비과세 교통비 100,000은 세전에 더하고(과세 대상엔 상여금만), 공통 가불 100,000은 공제 뒤 실수령에서 뺀다",
        tAdj.adjustAddTaxable == 500_000L && tAdj.adjustAddNonTax == 100_000L && tAdj.adjustDeduct == 0
            && tAdj.gross == grossAdj && tAdj.taxable == taxableAdj && tAdj.deduction == dAdj.total
            && tAdj.net == grossAdj - dAdj.total
            && rAdj.gross == grossAdj && rAdj.taxable == taxableAdj && rAdj.deduction == dAdj.total
            && rAdj.adjustAddTaxable == 500_000L && rAdj.adjustAddNonTax == 100_000L && rAdj.adjustDeduct == 100_000L
            && rAdj.net == grossAdj - dAdj.total - 100_000L && rAdj.hasAdjustments()
            && rAdj.appliedAdjustments.size() == 3
            && rAdj.appliedAdjustments.get(0).label.equals("상여금") && rAdj.appliedAdjustments.get(0).workplaceName.equals("회사")
            && rAdj.appliedAdjustments.get(0).amount == 500_000L && !rAdj.appliedAdjustments.get(0).deduct
            && rAdj.appliedAdjustments.get(1).taxable == false
            && rAdj.appliedAdjustments.get(2).workplaceId.isEmpty() && rAdj.appliedAdjustments.get(2).workplaceName.equals("공통")
            && rAdj.appliedAdjustments.get(2).deduct);
    PayCalculator.Result rAdjOtherMonth = PayCalculator.calculate(list(sw4), sw4Shifts, decFrom, decTo, null, adjs, "2027-01");
    PayCalculator.Result rAdjDefaultMonth = PayCalculator.calculate(list(sw4), sw4Shifts, decFrom, decTo, null, adjs);
    ok("v0.2.4 추가 지급·차감 귀속 월: 2027-01 정산에는 2026-12 항목이 빠진다 · 월 키를 생략하면 정산 시작일(2026-12-01)의 월을 쓴다",
        !rAdjOtherMonth.hasAdjustments() && rAdjOtherMonth.gross == gross4 && rAdjOtherMonth.net == gross4 - d4.total
            && rAdjOtherMonth.adjustDeduct == 0 && rAdjOtherMonth.appliedAdjustments.isEmpty()
            && rAdjDefaultMonth.gross == grossAdj && rAdjDefaultMonth.adjustDeduct == 100_000L
            && rAdjDefaultMonth.appliedAdjustments.size() == 3
            && rAdjDefaultMonth.adjustMonth.equals("2026-12"));
    // 공통 과세 추가 지급: 이 정산 첫 근무지 공제 방식으로 공제
    PayAdjustment incentive = PayAdjustment.preset("인센티브");
    incentive.id = "adj4";
    incentive.workplaceId = "";
    incentive.month = "2026-12";
    incentive.amount = 200_000L;
    PayCalculator.Result rGlobal = PayCalculator.calculate(list(sw4), sw4Shifts, decFrom, decTo, null,
        java.util.Arrays.asList(incentive), "2026-12");
    PayCalculator.Deduction gd = PayCalculator.deductionsFor(PayRules.TAX_INSURANCE, 200_000L);
    ok("v0.2.4 공통 과세 추가 지급: 세전 +200,000 · 과세 대상 +200,000 · 첫 근무지 공제 방식(4대보험)으로 공제해 실수령 = 세전 − 공제",
        rGlobal.adjustAddTaxable == 200_000L && rGlobal.gross == gross4 + 200_000L
            && rGlobal.taxable == taxable4 + 200_000L
            && rGlobal.deduction == d4.total + gd.total && gd.total > 0
            && rGlobal.net == rGlobal.gross - rGlobal.deduction
            && rGlobal.appliedAdjustments.size() == 1 && rGlobal.appliedAdjustments.get(0).workplaceName.equals("공통"));
    // 근무지 필터: 다른 근무지로 필터하면 그 근무지 귀속 항목은 빠지고 공통만 남는다
    Workplace otherW = new Workplace("ow", "다른 가게", 4, 10320);
    PayCalculator.Result rFiltered = PayCalculator.calculate(list(sw4, otherW),
        java.util.Arrays.asList(new Shift("ow1", "ow", "2026-12-14", 9 * 60, 13 * 60, 0)), decFrom, decTo, "ow", adjs, "2026-12");
    ok("v0.2.4 추가 지급·차감 근무지 범위: 'ow' 필터에는 sw 귀속 상여금·교통비가 빠지고 공통 가불 100,000만 적용 · 반영 목록에도 공통만",
        rFiltered.workplace("ow").adjustAddTaxable == 0 && rFiltered.adjustAddTaxable == 0
            && rFiltered.adjustDeduct == 100_000L && rFiltered.appliedAdjustments.size() == 1
            && rFiltered.appliedAdjustments.get(0).label.equals("가불")
            && rFiltered.gross == rFiltered.workplace("ow").gross && rFiltered.net == rFiltered.gross - rFiltered.deduction - 100_000L);
    ok("v0.2.4 WorkplaceTotal.describeAdjust: '추가 지급 600,000원' · 가불 있는 근무지는 '차감 100,000원'",
        tAdj.describeAdjust().equals("추가 지급 600,000원")
            && rFiltered.workplace("ow").describeAdjust().isEmpty());

    // ---- [7] 연차·반차·무급휴가 계산
    Workplace hw24 = new Workplace("h1", "알바", 0, 10320);
    hw24.payType = PayRules.PAY_HOURLY;
    hw24.weeklyAllowance = true;
    java.util.List<Shift> h24Shifts = new java.util.ArrayList<>();
    for (int d = 14; d <= 17; d++) {
      h24Shifts.add(new Shift("h24-" + d, "h1", LocalDate.of(2026, 12, d).toString(), 9 * 60, 13 * 60, 0));
    }
    Shift annualDay = new Shift("h24-lv", "h1", "2026-12-18", 9 * 60, 13 * 60, 0);
    annualDay.leaveType = Shift.LEAVE_ANNUAL;
    java.util.List<Shift> h24Annual = new java.util.ArrayList<>(h24Shifts);
    h24Annual.add(annualDay);
    PayCalculator.Result rAnnual = PayCalculator.calculate(list(hw24), h24Annual, decFrom, decTo);
    PayCalculator.WorkplaceTotal tAnnual = rAnnual.workplace("h1");
    long hBase4 = Math.round(960 * 10320.0 / 60.0); // 165,120
    long hWeeklyAnnual = Math.round(1440 * 10320.0 / 300.0); // 49,536
    ok("v0.2.4 시급제 연차(유급 8h): 근무 4일 16h + 연차 480분 유급 → 유급 휴가 급여 82,560 · 결근 0 · 주 소정근로 24h로 주휴 49,536 · 유급 휴가 시간은 총 근무시간에 넣지 않는다",
        tAnnual.leaveDays == 1 && tAnnual.paidLeaveMinutes == 480 && tAnnual.paidLeavePay == 82_560L
            && tAnnual.paidLeaveFormula.equals("유급휴가 8.0h × 10,320원")
            && tAnnual.minutes == 960 && tAnnual.workedDays == 4 && tAnnual.basePay == hBase4
            && tAnnual.absentCount == 0 && tAnnual.absentDays == 0
            && tAnnual.weeklyAllowance == hWeeklyAnnual && hWeeklyAnnual == 49_536L
            && tAnnual.gross == hBase4 + 82_560L + hWeeklyAnnual
            && rAnnual.paidLeavePay == 82_560L && rAnnual.leaveDays == 1 && rAnnual.paidLeaveMinutes == 480);
    Shift halfDay = new Shift("h24-half", "h1", "2026-12-18", 9 * 60, 13 * 60, 0);
    halfDay.leaveType = Shift.LEAVE_HALF;
    java.util.List<Shift> h24Half = new java.util.ArrayList<>(h24Shifts);
    h24Half.add(halfDay);
    PayCalculator.Result rHalf = PayCalculator.calculate(list(hw24), h24Half, decFrom, decTo);
    PayCalculator.WorkplaceTotal tHalf = rHalf.workplace("h1");
    ok("v0.2.4 시급제 반차(유급 4h): 유급 240분 → 41,280 · 주 소정근로 20h → 주휴 41,280 · 결근 0",
        tHalf.leaveDays == 1 && tHalf.paidLeaveMinutes == 240 && tHalf.paidLeavePay == 41_280L
            && tHalf.absentCount == 0 && tHalf.weeklyAllowance == Math.round(1200 * 10320.0 / 300.0)
            && tHalf.weeklyAllowance == 41_280L && tHalf.gross == hBase4 + 41_280L + 41_280L);
    Shift unpaidDay = new Shift("h24-un", "h1", "2026-12-18", 9 * 60, 13 * 60, 0);
    unpaidDay.leaveType = Shift.LEAVE_UNPAID;
    java.util.List<Shift> h24Unpaid = new java.util.ArrayList<>(h24Shifts);
    h24Unpaid.add(unpaidDay);
    PayCalculator.Result rUnpaid = PayCalculator.calculate(list(hw24), h24Unpaid, decFrom, decTo);
    PayCalculator.WorkplaceTotal tUnpaid = rUnpaid.workplace("h1");
    ok("v0.2.4 시급제 무급휴가: 급여 0 · 결근 아님(결근 건수 0·개근 유지) · 주 15시간(16h) 충족으로 주휴 33,024 · 유급 휴가 행 없음",
        tUnpaid.leaveDays == 1 && tUnpaid.paidLeaveMinutes == 0 && tUnpaid.paidLeavePay == 0
            && tUnpaid.paidLeaveFormula.isEmpty() && tUnpaid.absentCount == 0 && tUnpaid.absentDays == 0
            && tUnpaid.minutes == 960 && tUnpaid.weeklyAllowance == Math.round(960 * 10320.0 / 300.0)
            && tUnpaid.weeklyAllowance == 33_024L && tUnpaid.gross == hBase4 + 33_024L);
    // 월급제 연차·무급휴가는 기본급 그대로 + 결근 차감 없음
    Workplace swLeaveW = sw4.copy();
    swLeaveW.fivePlus = false;
    swLeaveW.absenceDeduct = 100_000L;
    Shift swAnnual = new Shift("sw-lv", "sw", "2026-12-18", 9 * 60, 18 * 60, 60);
    swAnnual.leaveType = Shift.LEAVE_ANNUAL;
    java.util.List<Shift> swLeaveShifts = new java.util.ArrayList<>(sw4Shifts.subList(0, 4)); // 월~목 4일
    swLeaveShifts.add(swAnnual);
    PayCalculator.Result rSwLeave = PayCalculator.calculate(list(swLeaveW), swLeaveShifts, decFrom, decTo);
    PayCalculator.WorkplaceTotal tSwLeave = rSwLeave.workplace("sw");
    ok("v0.2.4 월급제 연차·무급휴가: 유급 휴가 추가 급여 0(기본급 포함) · 결근 0·결근 차감 0 · 휴가 1일로 쉰 날 계산(31 − 4 − 1 = 26)",
        tSwLeave.leaveDays == 1 && tSwLeave.paidLeavePay == 0 && tSwLeave.paidLeaveFormula.isEmpty()
            && tSwLeave.absentCount == 0 && tSwLeave.absenceDeduct == 0
            && tSwLeave.restDays == 26 && tSwLeave.gross == 2_500_000L + 200_000L + 250_000L
            && tSwLeave.workedDays == 4 && tSwLeave.workedDays + tSwLeave.leaveDays == 5);
    // 주휴 판정에서 휴가만 있는 날은 근무 주로 세지 않는다
    Shift onlyLeave = new Shift("only-lv", "h1", "2026-12-21", 9 * 60, 13 * 60, 0);
    onlyLeave.leaveType = Shift.LEAVE_ANNUAL;
    PayCalculator.Result rLeaveOnly = PayCalculator.calculate(list(hw24), java.util.Arrays.asList(onlyLeave), decFrom, decTo);
    ok("v0.2.4 휴가만 있는 주: 근무 기록으로 세지 않아 주휴 대상 0 · 급여는 유급 휴가 82,560원만",
        rLeaveOnly.workplace("h1").paidLeavePay == 82_560L && rLeaveOnly.weeklyAllowance == 0
            && rLeaveOnly.workplace("h1").workedDays == 0 && rLeaveOnly.workplace("h1").leaveDays == 1
            && rLeaveOnly.weeks.get(0).anyShift == false && rLeaveOnly.gross == 82_560L);

    // ---- [8] PayFormula · PayEstimate
    ok("v0.2.4 PayFormula: 시간 '2.0h'/'1.5h'/'0h' · 연장 '연장 2.0h × 11,962원 × 0.5' · 야간 · 휴일 · 식대 · 결근 · 유급휴가 · 추가 지급·차감",
        PayFormula.h(120).equals("2.0h") && PayFormula.h(90).equals("1.5h") && PayFormula.h(0).equals("0h") && PayFormula.h(300).equals("5.0h")
            && PayFormula.overtime(120, 11962L).equals("연장 2.0h × 11,962원 × 0.5")
            && PayFormula.night(60, 10320L).equals("야간 1.0h × 10,320원 × 0.5")
            && PayFormula.holiday(480, 60, 11962L).equals("휴일 8.0h × 11,962원 × 0.5 + 초과 1.0h × 11,962원 × 1.0")
            && PayFormula.holiday(480, 0, 11962L).equals("휴일 8.0h × 11,962원 × 0.5")
            && PayFormula.meal(5000, 5).equals("식대 5,000원 × 5일")
            && PayFormula.absence(1, 100_000L).equals("결근 1일 × 100,000원")
            && PayFormula.paidLeave(480, 10320L, "연차").equals("연차 8.0h × 10,320원")
            && PayFormula.adjustment("상여금", 500_000L, false, true).equals("상여금 500,000원 (지급 · 과세)")
            && PayFormula.adjustment("교통비", 100_000L, false, false).equals("교통비 100,000원 (지급 · 비과세)")
            && PayFormula.adjustment("가불", 100_000L, true, false).equals("가불 100,000원 (차감)")
            && PayFormula.hourlyBase(1440, 10320L).equals("근무 24.0h × 10,320원")
            && PayFormula.salaryBase(2_500_000L).equals("월 기본급 2,500,000원")
            && PayFormula.fixedAllowance(200_000L).equals("월 고정 수당 200,000원")
            && PayFormula.fixedAllowance(0).isEmpty() && PayFormula.overtime(0, 10320L).isEmpty()
            && PayFormula.weekly(0, 10320L).isEmpty());
    ok("v0.2.4 PayFormula 공제식: pctLabel 4.75→'4.75%'·3→'3%'·0.9→'0.9%' · pct '과세 2,429,905원 × 3%' · 장기요양 '건강보험료 87,350원 × 13.14%' · eligibleWeeks",
        PayFormula.pctLabel(4.75).equals("4.75%") && PayFormula.pctLabel(3.0).equals("3%")
            && PayFormula.pctLabel(0.9).equals("0.9%") && PayFormula.pctLabel(13.14).equals("13.14%")
            && PayFormula.pct(2_429_905L, 3.0).equals("과세 2,429,905원 × 3%")
            && PayFormula.longTermCare(87_350L).equals("건강보험료 87,350원 × 13.14%")
            && PayFormula.pctForResult(r24, 3.0).equals("과세 " + PayRules.won(taxable4) + "원 × 3%")
            && PayFormula.pctForResult(rLeaveOnly, 3.0).isEmpty() // 공제 없음(TAX_NONE)
            && PayFormula.eligibleWeeks(rAnnual) == 1 && PayFormula.eligibleWeeks(rLeaveOnly) == 0);
    ok("v0.2.4 PayEstimate 연봉 환산: 월급 × 12 · 0 이하 0 · 넘침 방지",
        PayEstimate.annualSalary(2_500_000L) == 30_000_000L && PayEstimate.annualSalary(0) == 0
            && PayEstimate.annualSalary(-5) == 0 && PayEstimate.annualSalary(Long.MAX_VALUE) == Long.MAX_VALUE);
    ok("v0.2.4 PayEstimate 퇴직금: 재직 개월×365÷12 반올림(24개월 730일·12개월 365일·0개월 0) · 예상 퇴직금 1일 평균임금×30×재직일수÷365 = 월급×재직일수÷365 · 1년 이상만 법정 대상",
        PayEstimate.serviceDays(24) == 730 && PayEstimate.serviceDays(12) == 365 && PayEstimate.serviceDays(0) == 0
            && PayEstimate.serviceDays(-3) == 0 && PayEstimate.serviceDays(1) == 30
            && PayEstimate.severance(2_500_000L, 24) == 5_000_000L
            && PayEstimate.severance(2_500_000L, 12) == 2_500_000L
            && PayEstimate.severance(2_500_000L, 6) == 1_253_425L
            && PayEstimate.severance(0, 24) == 0 && PayEstimate.severance(2_500_000L, 0) == 0
            && PayEstimate.eligible(12) && PayEstimate.eligible(13.5) && !PayEstimate.eligible(11.9)
            && PayEstimate.NOTE.contains("참고용") && PayEstimate.BELOW_YEAR_NOTE.contains("1년 미만")
            && PayEstimate.summaryLine(2_500_000L, 24).equals("연봉 30,000,000원 · 예상 퇴직금 5,000,000원")
            && PayEstimate.summaryLine(2_500_000L, 0).equals("연봉 30,000,000원"));

    // ---- [9] 내보내기(계산식·추가 지급)
    java.util.List<Shift> expShifts = new java.util.ArrayList<>(sw4Shifts);
    Shift expLeave = new Shift("s-exp", "sw", "2026-12-20", 9 * 60, 19 * 60, 60);
    expLeave.leaveType = Shift.LEAVE_ANNUAL;
    expShifts.get(0).specialWork = true;
    expShifts.add(expLeave);
    adjData.shifts.add(expLeave.copy());
    PayCalculator.Result rExp = PayCalculator.calculate(list(sw4), expShifts, decFrom, decTo, null, adjs, "2026-12");
    String txt24 = PayStore.exportSummaryText(adjData, rExp, "2026년 12월 정산");
    String csv24 = PayStore.exportCsv(adjData, rExp, "2026년 12월 정산");
    ok("v0.2.4 내보내기: 텍스트에 계산식 한 줄 '(연장 5.0h × 12,919원 × 0.5)'·추가 지급·차감 줄·휴무·특근 배지 · CSV에 항목·금액·계산 방법 3열·상태 열·추가 지급 줄",
        txt24.contains("(연장 5.0h × 12,919원 × 0.5)") && txt24.contains("(월 고정 수당 200,000원)")
            && txt24.contains("(상여금 500,000원 (지급 · 과세))") && txt24.contains("차감 합계(가불 등): -100,000원")
            && txt24.contains("휴무·특근: 고정 휴무 4일 · 특근 1일")
            && csv24.contains("항목,금액(원),계산 방법") && csv24.contains("연장근로 가산,32298,")
            && csv24.contains("상여금,500000,") && csv24.contains("가불,-100000,")
            && csv24.contains("차감 합계(가불 등),-100000") && csv24.contains("결근,상태,메모")
            && csv24.contains("특근") && storeSrc.contains("PayFormula.adjustment(a.label, a.amount, a.deduct, a.taxable)"));
    ok("v0.2.4 PayStore 소스: encode에 payType·fixedAllowance·fixedMealNonTax·leaveType·specialWork·adjustments · decode IdAllocator(\"adj\")",
        storeSrc.contains("\"payType\", PayRules.resolvePayType(w.payType, baseOut)")
            && storeSrc.contains("\"fixedAllowance\", clamp(w.fixedAllowance, 0, MAX_FIXED_ALLOWANCE)")
            && storeSrc.contains("\"fixedMealNonTax\", clamp(w.fixedMealNonTax, 0, MAX_FIXED_ALLOWANCE)")
            && storeSrc.contains("String leaveOut = Shift.normalizeLeave(s.leaveType);")
            && storeSrc.contains("so.append(\",\\\"specialWork\\\":true\")")
            && storeSrc.contains("sb.append(\"],\\\"adjustments\\\":[\")")
            && storeSrc.contains("IdAllocator idsA = new IdAllocator(\"adj\")"));

    // ---- [10] MainActivity UI 소스 계약
    int edStart = mainSrc.indexOf("private void openWorkplaceEditor(final Workplace existing) {");
    int edEnd = mainSrc.indexOf("private TextWatcher watcherOf(final Runnable r) {", edStart);
    String edFn = edStart < 0 || edEnd < 0 ? "" : mainSrc.substring(edStart, edEnd);
    ok("v0.2.4→v0.2.7 모드 분리 UI: 근무지 편집 맨 위 '급여 모드' 전체 폭 2분할 토글('시급제 (알바)'/'월급제 (정직원)') · 안내 한 줄 · 고른 모드만 보이는 hourlySection/salarySection · applyMode가 visibility·restyleChip",
        edFn.contains("content.addView(formLabel(\"급여 모드\"));")
            && edFn.contains("choiceChip(\"시급제 (알바)\", PayRules.PAY_HOURLY.equals(payMode[0]), () -> {})")
            && edFn.contains("choiceChip(\"월급제 (정직원)\", PayRules.PAY_SALARY.equals(payMode[0]), () -> {})")
            && edFn.contains("modeRow.addView(hourlyModeChip, new LinearLayout.LayoutParams(0, dp(44), 1f));")
            && edFn.contains("content.addView(modeRow, new LinearLayout.LayoutParams(-1, -2));")
            && edFn.contains("정직원 기본급·고정 휴무·기본 근무시간을 넣으려면 '월급제 (정직원)'을 선택하세요.")
            && edFn.contains("final LinearLayout hourlySection = new LinearLayout(this);")
            && edFn.contains("final LinearLayout salarySection = new LinearLayout(this);")
            && edFn.contains("hourlySection.setVisibility(hourly ? View.VISIBLE : View.GONE);")
            && edFn.contains("salarySection.setVisibility(hourly ? View.GONE : View.VISIBLE);")
            && edFn.contains("restyleChip(hourlyModeChip, hourly);") && edFn.contains("restyleChip(salaryModeChip, !hourly);")
            && edFn.contains("applyMode[0].run();")
            && edFn.contains("Views.toggleRow(hourlySection, \"주휴수당 적용\""));
    ok("v0.2.4 월급제 전용 입력칸: '월 고정 수당 (원/월, 선택)'·'월 비과세 식대 (원/월, 선택)'(200,000원 한도 안내·초과분 과세)·'통상시급 (원/시간, 비우면 자동)'(자동 (기본급+고정수당)÷209) · 저장 시 payType=모드·시급제로 바꾸면 월급제 값 초기화",
        edFn.contains("salarySection.addView(formLabel(\"월 고정 수당 (원/월, 선택)\"));")
            && edFn.contains("salarySection.addView(formLabel(\"월 비과세 식대 (원/월, 선택)\"));")
            && edFn.contains("PayRules.MEAL_NONTAX_MONTHLY_LIMIT") && edFn.contains("PayRules.mealTaxableExcess(v)")
            && edFn.contains("salarySection.addView(formLabel(\"통상시급 (원/시간, 비우면 자동)\"));")
            && edFn.contains("÷ 209 = ") && edFn.contains("PayRules.salaryHourlyRate(base, allow)")
            && edFn.contains("w.payType = mode;")
            && edFn.contains("w.baseSalary = Math.min(PayStore.MAX_BASE_SALARY, salaried ? baseSalary : 0);")
            && edFn.contains("w.fixedAllowance = salaried ? Math.min(PayStore.MAX_FIXED_ALLOWANCE, parseMoney(allowEdit.getText().toString())) : 0;")
            && edFn.contains("w.fixedMealNonTax = salaried ? Math.min(PayStore.MAX_FIXED_ALLOWANCE, parseMoney(fixedMealEdit.getText().toString())) : 0;")
            && edFn.contains("long wage = salaried ? parseMoney(autoWageEdit.getText().toString()) : parseMoney(wageEdit.getText().toString());"));
    ok("v0.2.4 근무 편집 상태: '근무 상태' 칩(근무/연차 (유급)/반차 (유급)/무급휴가) · 특근 토글 · 저장 시 absent면 휴가 지우고 휴가면 결근 해제 · 초안에 leave·specialWork",
        mainSrc.contains("content.addView(formLabel(\"근무 상태\"));")
            && mainSrc.contains("final String[] leaveLabels = {\"근무\", \"연차 (유급)\", \"반차 (유급)\", \"무급휴가\"};")
            && mainSrc.contains("final String[] leaveKeys = {\"\", Shift.LEAVE_ANNUAL, Shift.LEAVE_HALF, Shift.LEAVE_UNPAID};")
            && mainSrc.contains("Views.toggleRow(content, \"특근 (휴무일·고정 휴무 초과 근무)\"")
            && mainSrc.contains("final boolean leaveOn = isLeave && !absent[0];")
            && mainSrc.contains("s.leaveType = leaveOn ? leave[0] : \"\";") && mainSrc.contains("s.specialWork = specialWork[0];")
            && mainSrc.contains("existing.leaveType = leaveOn ? leave[0] : \"\";") && mainSrc.contains("existing.specialWork = specialWork[0];")
            && mainSrc.contains("b.putString(\"leave\", leave[0]);") && mainSrc.contains("b.putBoolean(\"specialWork\", specialWork[0]);")
            && mainSrc.contains("if (!key.isEmpty() && absentSwitchRef[0] != null) absentSwitchRef[0].setChecked(false);"));
    ok("v0.2.4 달력·날짜 상세 표시: 달력 칩은 휴가면 leaveShortLabel('연차'/'반차'/'무급'), 특근이면 시간 옆 ' 특', 날짜 상세는 휴가 라벨·특근·유급 시간 안내",
        mainSrc.contains("} else if (s.isLeave()) {\n      t.setText(s.leaveShortLabel());")
            && mainSrc.contains("PayRules.hoursShort(s.workedMinutes()) + (s.specialWork ? \" 특\" : \"\")")
            && mainSrc.contains("s.leaveLabel()") && mainSrc.contains("s.leavePaidMinutes()")
            && mainSrc.contains("(s.specialWork ? \" · 특근\" : \"\")"));
    ok("v0.2.4 급여·통계 탭 새 카드: ADJUSTMENTS 당월 추가 지급·차감(프리셋 칩·1탭 추가/수정/삭제·showFormDialog 편집 창) · EXTRAS 연봉·퇴직금 간편 계산(Views.disclosure 접기 카드)",
        mainSrc.contains("section(page, \"ADJUSTMENTS\", \"당월 추가 지급·차감\"")
            && mainSrc.contains("for (final String presetLabel : PayAdjustment.PRESETS) {")
            && mainSrc.contains("choiceChip(\"+ \" + presetLabel, false, () -> openAdjustmentEditor(null, presetLabel))")
            && mainSrc.contains("private void openAdjustmentEditor(final PayAdjustment existing, final String presetLabel) {")
            && mainSrc.contains("showFormDialog(isNew ? \"추가 지급·차감 추가\" : \"추가 지급·차감 수정\", content, isNew ? \"추가\" : \"수정 저장\", \"취소\"")
            && mainSrc.contains("private void confirmDeleteAdjustment(final PayAdjustment a) {")
            && mainSrc.contains("content.addView(formLabel(\"귀속 월 (yyyy-MM)\"));")
            && mainSrc.contains("content.addView(formLabel(\"구분\"));") && mainSrc.contains("content.addView(formLabel(\"과세\"));")
            && mainSrc.contains("buildAdjustmentsSection(page, r);")
            && mainSrc.contains("section(page, \"EXTRAS\", \"연봉·퇴직금 간편 계산\"")
            && mainSrc.contains("Views.disclosure(card, \"연봉·퇴직금 간편 계산 펼치기\", \"pay_extras\", false)")
            && mainSrc.contains("PayEstimate.annualSalary(monthly)") && mainSrc.contains("PayEstimate.severance(monthly, m)")
            && mainSrc.contains("PayEstimate.NOTE") && mainSrc.contains("buildPayExtrasCard(page, r);"));
    ok("v0.2.4 표시 연결: 항목별 상세 계산식(r.baseFormula·overtimeFormula·PayFormula.pctForResult)·월 고정 수당·식대·유급 휴가·추가 지급 줄·차감 합계 · 정산 요약 특근 배지 · 근무지별 집계 배지",
        mainSrc.contains("String baseSub = !r.baseFormula.isEmpty() ? r.baseFormula")
            && mainSrc.contains("!r.overtimeFormula.isEmpty() ? r.overtimeFormula")
            && mainSrc.contains("detailRow(\"월 고정 수당\"") && mainSrc.contains("detailRow(\"월 고정 식대\"")
            && mainSrc.contains("detailRow(\"유급 휴가\"") && mainSrc.contains("detailRow(\"차감 합계 (가불 등)\"")
            && mainSrc.contains("for (PayCalculator.AppliedAdjustment a : r.appliedAdjustments) {")
            && mainSrc.contains("String sub = PayFormula.adjustment(a.label, a.amount, a.deduct, a.taxable)")
            && mainSrc.contains("PayFormula.pctForResult(r, PayRules.INCOME_TAX_PCT)")
            && mainSrc.contains("PayFormula.longTermCare(r.deductions.health)")
            && mainSrc.contains("String offBadge = r.salaryOffBadge();")
            && mainSrc.contains("PayRules.salaryOffBadge(t.monthlyOffDays, t.specialWorkDays, t.excessOffDays)")
            && mainSrc.contains("t.paidLeavePay > 0") && mainSrc.contains("t.describeAdjust()")
            && mainSrc.contains("private PayCalculator.Result calcRange(LocalDate from, LocalDate toExclusive, String filter, int anchorYear, int anchorMonth) {")
            && mainSrc.contains("data.adjustments, PayAdjustment.monthKey(anchorYear, anchorMonth));"));
    ok("v0.2.4 근무지 목록 표시: 시급제는 '시급제 · 시급 N원 · 주휴 적용/제외' · 월급제는 salaryBadge+통상시급(자동/직접) · 최저시급 경고는 시급제만 · 급여·통계·달력 계산 모두 calcRange(추가 지급·차감 반영)",
        mainSrc.contains("? w.salaryBadge() + \" · 통상시급 \" + PayRules.won(PayCalculator.effectiveHourlyWage(w)) + \"원\" + (w.hourlyWage > 0 ? \" (직접)\" : \" (자동)\")")
            && mainSrc.contains(": \"시급제 · 시급 \" + PayRules.won(w.hourlyWage) + \"원\" + \" · \" + (w.weeklyAllowance ? \"주휴 적용\" : \"주휴 제외\");")
            && mainSrc.contains("String warn = w.isSalaried() ? null : PayRules.minWageWarning(year, w.hourlyWage);")
            && countOccurrences(mainSrc, "calcRange(") >= 5
            && !mainSrc.contains("PayCalculator.calculate(data.workplaces, data.shifts, monthRange[0], monthRange[1])"));
    ok("v0.2.4 WeeklyAudit: 월급제 판정을 Workplace.isSalaried()로 — payType이 HOURLY면 baseSalary가 남아도 STATUS_SALARY가 아니다",
        read("src/dev/warage/paycal/WeeklyAudit.java").contains("if (wp != null && wp.isSalaried()) {"));
    // 상시 호환: 시급제 혼합 정산에서 월급제 계산·주휴·경고가 그대로
    PayCalculator.Result mix24 = PayCalculator.calculate(list(hw24, sw4), java.util.Arrays.asList(
        new Shift("mx1", "h1", "2026-12-14", 9 * 60, 18 * 60, 60),
        new Shift("mx2", "sw", "2026-12-14", 9 * 60, 19 * 60, 60)), decFrom, decTo);
    ok("v0.2.4 혼합 정산(시급제+월급제): 시급제 몫 basePay·주휴 그대로 + 월급제 몫 기본급·고정수당·월 식대 — 결과 합계 = 두 근무지 합",
        mix24.workplace("h1").basePay == Math.round(480 * 10320.0 / 60.0) && !mix24.workplace("h1").salaryMode
            && mix24.workplace("sw").salaryMode && mix24.workplace("sw").fixedAllowance == 200_000L
            && mix24.gross == mix24.workplace("h1").gross + mix24.workplace("sw").gross
            && mix24.net == mix24.gross - mix24.deduction && mix24.salaryBasePay == 2_500_000L
            && mix24.baseFormula.contains(" + ") && mix24.baseFormula.contains("근무 8.0h × 10,320원"));

    // ---- [11] 버전·문서·릴리스 준비(v0.2.4)·절대 규칙
    ok("v0.2.4 버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · AppFacts 요약(시급·월급 모드 분리·추가 지급·차감·연차) · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("시급·월급 모드 분리") && AppFacts.featureSummary().contains("추가 지급·차감")
            && AppFacts.featureSummary().contains("정규직 월급제")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    String rel24 = read("docs/releases/v0.2.4.md");
    ok("v0.2.4 CHANGELOG·docs/releases/v0.2.7.md·v0.2.3 기록 유지",
        read("CHANGELOG.md").contains("## v0.2.4") && read("CHANGELOG.md").contains("## v0.2.3")
            && rel24.contains("versionCode 24") && rel24.contains("PayCal-0.2.4.apk")
            && rel24.contains("payType") && rel24.contains("fixedAllowance") && rel24.contains("fixedMealNonTax")
            && rel24.contains("PayAdjustment") && rel24.contains("PayFormula") && rel24.contains("PayEstimate")
            && rel24.contains("실기기 미검증"));
    String bench = read("docs/BENCHMARK.md");
    ok("v0.2.4 docs/BENCHMARK.md: 10종 앱(하우머치·TICA·기그·시프티·카피오·스텝노트·위스토어·도토·PayTools·월급계산기끝판왕)·반영·보류·출처 링크",
        bench.contains("하우머치") && bench.contains("TICA") && bench.contains("기그") && bench.contains("시프티")
            && bench.contains("카피오") && bench.contains("스텝노트") && bench.contains("위스토어") && bench.contains("도토")
            && bench.contains("PayTools") && bench.contains("월급계산기끝판왕")
            && bench.contains("반영한 항목") && bench.contains("보류한 항목")
            && bench.contains("https://play.google.com/store/apps/details?hl=ko&id=fac.doodle.howmuch")
            && bench.contains("https://westoreapp.com/features/payroll/"));
    ok("v0.2.4 docs/SOURCES.md 22절 · README.md v0.2.4 절·벤치마크·핵심 용어",
        read("docs/SOURCES.md").contains("## 22.") && read("docs/SOURCES.md").contains("MEAL_NONTAX_MONTHLY_LIMIT")
            && read("docs/SOURCES.md").contains("제12조 제3호 러목") && read("docs/SOURCES.md").contains("제8조")
            && read("README.md").contains("v0.2.7 새 기능") && read("README.md").contains("payType")
            && read("README.md").contains("PayAdjustment") && read("README.md").contains("docs/BENCHMARK.md")
            && read("README.md").contains("실기기 미검증"));
    String[] readmes24 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    boolean all24 = true;
    for (String r : readmes24) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("payType") || !body.contains("PayAdjustment")) all24 = false;
    }
    ok("v0.2.4 6개 언어 README: v0.2.4 절·versionCode 32·PayCal-0.2.7.apk·릴리스 노트·releases/latest·payType·PayAdjustment", all24);
    ok("v0.2.4 절대 규칙: 단색 배경 #F5F6F8/#0E1014 · 불투명 다이얼로그 DIALOG_PERCENT=0 · 아이콘 5종 · 플랫폼 피커 0건",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog")
            && mainSrc.contains("static final class FormDialogBox extends LinearLayout"));
  }

  // ---------------------------------------------------------------- v0.2.7

  /**
   * v0.2.7 — 다이얼로그 CappedScrollView(가로 가로 텍스트 사라짐 수정) · 달력 좌우 스와이프 · 연·월 NumberPicker ·
   * 가운데 정렬 헤더·한 줄 요약 · 정직원 기본 출퇴근 시간과 자동 연장 1.5배(190만 원 예시) · 정기/추가 휴무·
   * 유급/무급 휴가 기록·태그·잔여 연차 · 내 예상 급여명세서·실제 입금액 비교.
   */
  private static void v026Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");

    // ---- [1] 다이얼로그: CappedScrollView · FormDialogBox 높이 예산(가로 짧은 화면에서도 글자 0px 없음)
    ok("v0.2.7 DialogLayout 높이 예산: 태블릿 가로 1280×800px(@2x) → 상한 85%=680px · chrome 260px → 스크롤 420px>0 · 내용 1200px은 420px만 보이고 스크롤",
        DialogLayout.boxHeightPx(800, 2f) == 680
            && DialogLayout.windowCapPx(680, 0, false) == 680
            && DialogLayout.windowCapPx(680, 800, true) == 680
            && DialogLayout.scrollMaxPx(680, 260, 144) == 420
            && DialogLayout.visibleScrollPx(1200, 420) == 420
            && DialogLayout.visibleScrollPx(100, 420) == 100);
    ok("v0.2.7 DialogLayout: 짧은 창 480px(@1.5x) → 상한 408px · 600px(@2x) → 상한 1020px · 아주 짧은 창(300px, chrome 280px)도 최소 72dp(144px) 스크롤 보장 · 창이 0px여도 상한 유지",
        DialogLayout.boxHeightPx(480, 1.5f) == 408
            && DialogLayout.boxHeightPx(1200, 2f) == 1020
            && DialogLayout.scrollMaxPx(300, 280, 144) == 144
            && DialogLayout.scrollMaxPx(300, 100, 72) == 200
            && DialogLayout.windowCapPx(680, 0, true) == 680
            && DialogLayout.MIN_SCROLL_DP == 72 && DialogLayout.MIN_BOX_DP == 240
            && NarrowLayout.dialogMaxHeightPx(800) == 680);
    int glassAt = mainSrc.indexOf("private void showGlassDialog(String title, String message");
    int glassEnd = glassAt < 0 ? -1 : mainSrc.indexOf("\n  /** 반환값이 true면", glassAt);
    String glassFn = glassAt < 0 || glassEnd < 0 ? "" : mainSrc.substring(glassAt, glassEnd);
    ok("v0.2.7 업데이트 팝업(showGlassDialog): FormDialogBox(높이 상한) + CappedScrollView로 본문을 감싼다 · 제목 op_text · 본문 op_text_secondary · setMinHeight · 줄바꿈 유지",
        glassFn.contains("FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());")
            && glassFn.contains("ScrollView sv = cappedScroll(content, 0);")
            && glassFn.contains("box.addView(sv);")
            && glassFn.contains("t.setTextColor(ink(R.color.op_text));")
            && glassFn.contains("m.setTextColor(ink(R.color.op_text_secondary));")
            && glassFn.contains("m.setMinHeight(dp(20));")
            && glassFn.contains("m.setLineSpacing(0f, 1.18f);")
            && glassFn.contains("activateDialog(dialog, () -> showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn));"));
    ok("v0.2.7 모든 다이얼로그가 안전한 패턴: showFormDialog·pickerShell·showGlassDialog·showDayDialog·openMonthPicker가 FormDialogBox + cappedScroll(CappedScrollView) 사용 · 측정 중 lp.weight 변경 0건",
        mainSrc.contains("private Dialog showFormDialog(String title, View content") && mainSrc.contains("private Dialog pickerShell(String title, View content, final Runnable onConfirm)")
            && mainSrc.contains("private void showDayDialog(final LocalDate date)") && mainSrc.contains("private void openMonthPicker()")
            && countOccurrences(mainSrc, "FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());") >= 5
            && countOccurrences(mainSrc, "cappedScroll(") >= 6
            && !mainSrc.contains("lp.weight = 0f;") && !mainSrc.contains("lp.weight = 1f;"));

    // ---- [2] 달력 좌우 스와이프
    ok("v0.2.7 CalendarSwipe.isHorizontal: |dx| > |dy|×1.3 — 100/50 true · 100/70 true · 100/100 false · 100/77(1.3배) false · 100/76 true",
        CalendarSwipe.isHorizontal(100f, 50f) && CalendarSwipe.isHorizontal(-100f, 70f)
            && !CalendarSwipe.isHorizontal(100f, 100f) && !CalendarSwipe.isHorizontal(-100f, 77f)
            && CalendarSwipe.isHorizontal(100f, 76f) && CalendarSwipe.HORIZONTAL_RATIO == 1.3f);
    ok("v0.2.7 CalendarSwipe.isSwipe: 짧은 탭(5px·50ms) false · 세로 스크롤(20/200px) false · 느린 짧은 드래그(40px@2x·800ms) false · 48dp 이상(96px@2x) true · 빠른 가로 플링(40px@2x·80ms=250dp/s) true",
        !CalendarSwipe.isSwipe(5f, 2f, 50L, 16, 2f)
            && !CalendarSwipe.isSwipe(20f, 200f, 100L, 16, 2f)
            && !CalendarSwipe.isSwipe(40f, 5f, 800L, 16, 2f)
            && CalendarSwipe.isSwipe(96f, 10f, 500L, 16, 2f)
            && CalendarSwipe.isSwipe(-40f, 4f, 80L, 16, 2f)
            && !CalendarSwipe.isSwipe(120f, 120f, 80L, 16, 2f)
            && CalendarSwipe.MIN_SWIPE_DP == 48 && CalendarSwipe.MIN_FLING_DP_PER_SEC == 120f);
    ok("v0.2.7 CalendarSwipe.directionFor·addMonths: 왼쪽 밀기(-dx)→다음 달 · 오른쪽(+dx)→이전 달 · 12월+1→2027-01 · 1월-1→2026-12 · 연도 넘김",
        CalendarSwipe.directionFor(-50f) == CalendarSwipe.NEXT_MONTH
            && CalendarSwipe.directionFor(50f) == CalendarSwipe.PREV_MONTH
            && CalendarSwipe.directionFor(0f) == CalendarSwipe.NONE
            && java.util.Arrays.equals(CalendarSwipe.addMonths(2026, 12, 1), new int[]{2027, 1})
            && java.util.Arrays.equals(CalendarSwipe.addMonths(2027, 1, -1), new int[]{2026, 12})
            && java.util.Arrays.equals(CalendarSwipe.addMonths(2026, 1, -1), new int[]{2025, 12})
            && java.util.Arrays.equals(CalendarSwipe.addMonths(2026, 12, -1), new int[]{2026, 11}));
    ok("v0.2.7 스와이프 연결(SwipeFrameLayout): 달력 격자 holder가 SwipeFrameLayout · dispatchTouchEvent에서 isSwipe면 자식에게 ACTION_CANCEL 후 방향대로 shiftMonth(±1) · 햅틱 · 탭·길게 누르기는 자식에게 그대로 전달",
        mainSrc.contains("static final class SwipeFrameLayout extends FrameLayout")
            && mainSrc.contains("SwipeFrameLayout holder = new SwipeFrameLayout(this, (v, direction) -> {")
            && mainSrc.contains("v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);")
            && mainSrc.contains("shiftMonth(direction == CalendarSwipe.NEXT_MONTH ? 1 : -1);")
            && mainSrc.contains("cancel.setAction(MotionEvent.ACTION_CANCEL);")
            && mainSrc.contains("if (CalendarSwipe.isSwipe(dx, dy, dt, touchSlop, density)) {")
            && mainSrc.contains("return super.dispatchTouchEvent(ev);")
            && mainSrc.contains("private void cancelChildren(MotionEvent ev)"));
    ok("v0.2.7 스와이프여도 탭·길게 누르기 유지: 날짜 칸 클릭(showDayDialog)·길게 누르기(openQuickCopyDialog) 그대로 · < > 버튼도 유지",
        mainSrc.contains("selectedDate = cell.date.toString();\n        showDayDialog(cell.date);\n        render();")
            && mainSrc.contains("cellBox.setOnLongClickListener(v -> {\n        openQuickCopyDialog(cell.date);")
            && mainSrc.contains("slimIconButton(R.drawable.op_ic_chevron_left, \"이전 달\", () -> shiftMonth(-1))")
            && mainSrc.contains("slimIconButton(R.drawable.op_ic_chevron_right, \"다음 달\", () -> shiftMonth(1))"));

    // ---- [3] 연도·월 선택 NumberPicker · 가운데 정렬 헤더 · 한 줄 요약
    ok("v0.2.7 MonthPicker: 연도 범위 ±10년(2026→2016~2036) · clampYear(2000→2016, 2050→2036) · 월 1~12 클램프 · '2026년 12월'·'2026년'·'12월'",
        java.util.Arrays.equals(MonthPicker.yearRange(2026), new int[]{2016, 2036})
            && MonthPicker.clampYear(2000, 2026) == 2016 && MonthPicker.clampYear(2050, 2026) == 2036
            && MonthPicker.clampYear(2030, 2026) == 2030
            && MonthPicker.clampMonth(0) == 1 && MonthPicker.clampMonth(13) == 12
            && MonthPicker.title(2026, 12).equals("2026년 12월")
            && MonthPicker.yearLabel(2026).equals("2026년") && MonthPicker.monthLabel(12).equals("12월"));
    ok("v0.2.7 MonthPicker selection·today·apply: 범위 밖 선택은 범위 안으로 · [오늘] 2026-12-27→2026,12 · 적용도 클램프",
        java.util.Arrays.equals(MonthPicker.selection(2010, 13, 2026), new int[]{2016, 12})
            && java.util.Arrays.equals(MonthPicker.selection(2030, 1, 2026), new int[]{2030, 1})
            && java.util.Arrays.equals(MonthPicker.todaySelection(LocalDate.of(2026, 12, 27)), new int[]{2026, 12})
            && java.util.Arrays.equals(MonthPicker.apply(2050, 0, 2026), new int[]{2036, 1}));
    ok("v0.2.7 연·월 선택 창(openMonthPicker): FormDialogBox + cappedScroll · wheelNumberPicker 연도(년)·월(월) · [오늘] · [취소] · [이동] · pickerDialog 생명주기",
        mainSrc.contains("private void openMonthPicker()")
            && mainSrc.contains("wheelNumberPicker(range[0], range[1], sel[0], \"년\")")
            && mainSrc.contains("wheelNumberPicker(MonthPicker.MIN_MONTH, MonthPicker.MAX_MONTH, sel[1], \"월\")")
            && mainSrc.contains("ScrollView sv = cappedScroll(content, 10);")
            && mainSrc.contains("Views.button(row, \"오늘\", () -> {")
            && mainSrc.contains("Views.button(row, \"취소\", dlg::dismiss);")
            && mainSrc.contains("Views.primaryButton(row, \"이동\", () -> {")
            && mainSrc.contains("applyMonth(y, m);")
            && mainSrc.contains("pickerDialog = dlg;")
            && mainSrc.contains("if (pickerDialog == dlg) pickerDialog = null;"));
    ok("v0.2.7 가운데 정렬 헤더(calendarTopBar): FrameLayout · 제목 단추 Gravity.CENTER + 좌우 같은 여백(96dp) · 제목 누르면 openMonthPicker · [<] 왼쪽·[>] [오늘] 오른쪽",
        mainSrc.contains("private View calendarTopBar()")
            && mainSrc.contains("FrameLayout bar = new FrameLayout(this);")
            && mainSrc.contains("FrameLayout.LayoutParams titleLp = new FrameLayout.LayoutParams(")
            && mainSrc.contains("titleLp.gravity = Gravity.CENTER;")
            && mainSrc.contains("titleLp.setMargins(dp(96), 0, dp(96), 0);")
            && mainSrc.contains("prevLp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;")
            && mainSrc.contains("rightLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;")
            && mainSrc.contains("private View calendarMonthTitleButton()")
            && mainSrc.contains("pill.setMinimumHeight(dp(48));")
            && mainSrc.contains("pill.setOnClickListener(v -> openMonthPicker());")
            && mainSrc.contains("chevron.setImageResource(R.drawable.op_ic_expand_more);"));
    ok("v0.2.7 CalendarSummary: 빈 달 '1월 · 등록된 근무 없음' · 근무 달 '12월 예상 1,240,000원 · 근무 12일' · 0원이라도 근무 있으면 '기록 N건' · '예상0원' 같은 붙임·끝 '~' 없음",
        CalendarSummary.line(1, 0L, 0, 0).equals("1월 · 등록된 근무 없음")
            && CalendarSummary.line(12, 1_240_000L, 12, 12).equals("12월 예상 1,240,000원 · 근무 12일")
            && CalendarSummary.line(12, 0L, 0, 2).equals("12월 예상 0원 · 기록 2건")
            && CalendarSummary.line(3, -5L, 0, 0).equals("3월 · 등록된 근무 없음")
            && CalendarSummary.line(1, 0L, 0, 0).equals("1월 · 등록된 근무 없음")
            && !CalendarSummary.line(12, 1_240_000L, 12, 12).contains("예상0원")
            && !CalendarSummary.line(12, 1_240_000L, 12, 12).endsWith("~"));
    ok("v0.2.7 달력 요약 줄: 월급 요약 함수가 CalendarSummary.line 사용 · singleLine + END 말줄임 · 12sp · 접근성 설명",
        mainSrc.contains("private String monthSummaryLine(PayCalculator.Result r)")
            && mainSrc.contains("CalendarSummary.line(month, r.net, r.workedDays, r.shiftCount)")
            && mainSrc.contains("line.setSingleLine(true);") && mainSrc.contains("line.setEllipsize(TextUtils.TruncateAt.END);")
            && mainSrc.contains("line.setContentDescription(summary);"));

    // ---- [4] 정직원 기본 출퇴근 시간 · 자동 연장 1.5배 (190만 원 예시)
    ok("v0.2.7 RegularHours 기본: 16:00~22:00=360분 · windowLabel '16:00~22:00' · 22:00~06:00(자정 넘김)=480분 · 미설정/같은 시각은 false",
        RegularHours.isSet(960, 1320) && RegularHours.lengthMinutes(960, 1320) == 360
            && RegularHours.windowLabel(960, 1320).equals("16:00~22:00")
            && RegularHours.lengthMinutes(1320, 360) == 480
            && RegularHours.windowLabel(1320, 360).equals("22:00~익일 06:00")
            && !RegularHours.isSet(-1, 1320) && !RegularHours.isSet(960, -1) && !RegularHours.isSet(960, 960));
    ok("v0.2.7 정직원 예시(기본급 1,900,000·16:00~22:00): 통상시급 round(1,900,000÷209)=9,091 — 16~22 기본 360분 연장 0 · 14~22 연장 120분=27,273원",
        PayRules.salaryHourlyRate(1_900_000L, 0) == 9_091
            && RegularHours.overtimePay(120, 9_091) == 27_273L);
    RegularHours.Split base6 = RegularHours.split(960, 1320, 0, 960, 1320);
    RegularHours.Split early2 = RegularHours.split(840, 1320, 0, 960, 1320);
    RegularHours.Split late2 = RegularHours.split(960, 1440, 0, 960, 1320);
    RegularHours.Split both35 = RegularHours.split(840, 1410, 0, 960, 1320);
    ok("v0.2.7 RegularHours.split: 16~22 기본 360·연장 0 · 14~22 기본 360·연장 120 · 16~24 연장 120·야간연장 120 · 14~23:30 연장 210·야간연장 90",
        base6.regularMinutes == 360 && base6.overtimeMinutes == 0 && base6.nightOvertimeMinutes == 0
            && early2.regularMinutes == 360 && early2.overtimeMinutes == 120 && early2.nightOvertimeMinutes == 0
            && late2.regularMinutes == 360 && late2.overtimeMinutes == 120 && late2.nightOvertimeMinutes == 120
            && both35.regularMinutes == 360 && both35.overtimeMinutes == 210 && both35.nightOvertimeMinutes == 90
            && RegularHours.overtimePay(210, 9_091) == 47_728L
            && RegularHours.nightExtraPay(120, 9_091) == 9_091L
            && RegularHours.dayLine(base6, 9_091, true).equals("기본 6시간 · 기본 근무")
            && RegularHours.dayLine(early2, 9_091, true).equals("기본 6시간 · 연장 2시간 (+27,273원)")
            && RegularHours.dayLine(late2, 9_091, true).equals("기본 6시간 · 연장 2시간 (+36,364원) · 야간 2시간"));
    RegularHours.Split nightReg = RegularHours.split(1320, 1800, 0, 1320, 360);
    RegularHours.Split nightEarlyAm = RegularHours.split(0, 360, 0, 1320, 360);
    RegularHours.Split nightLong = RegularHours.split(1260, 1860, 0, 1320, 360);
    RegularHours.Split withBreak = RegularHours.split(840, 1320, 30, 960, 1320);
    ok("v0.2.7 자정 넘김·휴게: 기본 22~06 기준 22~06 연장 0 · 00~06도 기본 360·연장 0 · 21~07 기본 480·연장 120 · 휴게 30분은 기본 시간에서 먼저 차감(14~22 → 기본 330·연장 120)",
        nightReg.regularMinutes == 480 && nightReg.overtimeMinutes == 0
            && nightEarlyAm.regularMinutes == 360 && nightEarlyAm.overtimeMinutes == 0
            && nightLong.regularMinutes == 480 && nightLong.overtimeMinutes == 120
            && withBreak.regularMinutes == 330 && withBreak.overtimeMinutes == 120 && withBreak.inMinutes == 360 && withBreak.outMinutes == 120);
    Workplace fullTime = new Workplace("ft", "회사", 0, 0);
    fullTime.payType = PayRules.PAY_SALARY;
    fullTime.baseSalary = 1_900_000L;
    fullTime.fixedAllowance = 0L;
    fullTime.regularStartMin = 960;
    fullTime.regularEndMin = 1320;
    fullTime.monthlyOffDays = 6;
    fullTime.annualPaidLeaveDays = 15.0;
    LocalDate decFrom = LocalDate.of(2026, 12, 1);
    LocalDate decTo = LocalDate.of(2027, 1, 1);
    java.util.List<Shift> ftShifts = java.util.Arrays.asList(
        new Shift("f1", "ft", "2026-12-01", 960, 1320, 0),
        new Shift("f2", "ft", "2026-12-02", 960, 1320, 0),
        new Shift("f3", "ft", "2026-12-03", 960, 1320, 0),
        new Shift("f4", "ft", "2026-12-04", 840, 1320, 0),   // 14~22: 연장 2h
        new Shift("f5", "ft", "2026-12-05", 960, 1440, 0));  // 16~24: 연장 2h + 야간 2h
    PayCalculator.Result ftR = PayCalculator.calculate(java.util.Arrays.asList(fullTime), ftShifts, decFrom, decTo);
    PayCalculator.WorkplaceTotal ftT = ftR.workplace("ft");
    ok("v0.2.7 190만 원 정직원 예시(정산): 기본급은 근무 5건이어도 1,900,000원 고정 · 기본 시간 안 1,800분 + 연장 240분(4.0h)·야간 120분(2.0h) · 연장수당 54,546원 + 야간수당 9,091원 → 세전·실수령 1,963,637원",
        ftT.basePay == 1_900_000L && ftT.salaryMode && ftT.regularHoursApplied
            && ftT.regularMinutes == 1800 && ftT.overtimeMinutes == 240 && ftT.nightMinutes == 120
            && ftT.overtimeExtra == 54_546L && ftT.nightExtra == 9_091L
            && ftT.gross == 1_963_637L && ftR.net == 1_963_637L
            && ftR.salaryBasePay == 1_900_000L);
    ok("v0.2.7 정직원 계산식 한 줄: 연장 '연장 4.0h × 9,091원 × 1.5' · 야간 '야간 2.0h × 9,091원 × 0.5' · 일별 합계(12/4 27,273원·12/5 36,364원·12/1 0원)",
        ftT.overtimeFormula.equals("연장 4.0h × 9,091원 × 1.5")
            && ftT.nightFormula.equals("야간 2.0h × 9,091원 × 0.5")
            && ftR.day(LocalDate.of(2026, 12, 1)).pay == 0L
            && ftR.day(LocalDate.of(2026, 12, 4)).pay == 27_273L
            && ftR.day(LocalDate.of(2026, 12, 5)).pay == 36_364L
            && ftR.day(LocalDate.of(2026, 12, 5)).overtimeMinutes == 120 && ftR.day(LocalDate.of(2026, 12, 5)).regularMinutes == 360);
    // 특근 표시가 있어도 같은 시간 밖 계산으로만 더한다(이중 가산 없음)
    Shift ftSpecial = new Shift("f5s", "ft", "2026-12-05", 960, 1440, 0);
    ftSpecial.specialWork = true;
    PayCalculator.Result ftR2 = PayCalculator.calculate(java.util.Arrays.asList(fullTime),
        java.util.Arrays.asList(new Shift("f4", "ft", "2026-12-04", 840, 1320, 0), ftSpecial), decFrom, decTo);
    ok("v0.2.7 특근은 휴무일 근무 — 같은 근무(14~22 보통 + 16~24 특근)에서 특근 8.0h × 9,091원 × 1.5 = 109,092원을 특근수당으로 더한다 · 연장 27,273만(특근 시간은 기본 시간 창과 중복 계산 안 함) · 특근 1일",
        ftR2.workplace("ft").overtimeExtra == 27_273L && ftR2.workplace("ft").nightExtra == 0L
            && ftR2.workplace("ft").specialWorkExtra == 109_092L && ftR2.workplace("ft").specialWorkMinutes == 480
            && ftR2.workplace("ft").specialWorkFormula.equals("특근 8.0h × 9,091원 × 1.5")
            && ftR2.specialWorkExtra == 109_092L && ftR2.specialWorkDays == 1);
    // 야간 가산 OFF
    Workplace noNight = fullTime.copy();
    noNight.nightAllowance = false;
    PayCalculator.Result ftNoNight = PayCalculator.calculate(java.util.Arrays.asList(noNight),
        java.util.Arrays.asList(new Shift("f5", "ft", "2026-12-05", 960, 1440, 0)), decFrom, decTo);
    ok("v0.2.7 야간 가산 끄기(nightAllowance=false): 연장 120분 27,273원만 · 야간수당 0원",
        ftNoNight.workplace("ft").overtimeExtra == 27_273L && ftNoNight.workplace("ft").nightExtra == 0L
            && ftNoNight.workplace("ft").nightMinutes == 0);
    // 기본 시간 미설정 → 기존 월급제 계산 그대로(하위 호환)
    Workplace legacySalary = new Workplace("ls2", "옛 회사", 0, 0);
    legacySalary.payType = PayRules.PAY_SALARY;
    legacySalary.baseSalary = 1_900_000L;
    legacySalary.monthlyOffDays = 6;
    PayCalculator.Result legacyR = PayCalculator.calculate(java.util.Arrays.asList(legacySalary),
        java.util.Arrays.asList(new Shift("l1", "ls2", "2026-12-01", 840, 1320, 0)), decFrom, decTo);
    ok("v0.2.7 기본 시간 미설정 월급제는 v0.2.4 계산 그대로: regularStartMin/EndMin -1 · regularHoursApplied false · 기본급 1,900,000원·연장수당 0",
        legacySalary.regularStartMin == -1 && legacySalary.regularEndMin == -1
            && !legacyR.workplace("ls2").regularHoursApplied
            && legacyR.workplace("ls2").basePay == 1_900_000L && legacyR.workplace("ls2").overtimeExtra == 0L);
    ok("v0.2.7 한 달 고정 휴무 6회: 사용/남음 표시 — 0/6 (남음 6일) · 2/6 (남음 4일) · 7/6 (1일 초과)",
        LeaveBalance.regularOffLine(fullTime, 0).equals("정기 휴무 0/6일 (남음 6일)")
            && LeaveBalance.regularOffLine(fullTime, 2).equals("정기 휴무 2/6일 (남음 4일)")
            && LeaveBalance.regularOffLine(fullTime, 7).equals("정기 휴무 7/6일 (1일 초과)")
            && fullTime.regularBasisLabel().equals("기본 16:00~22:00 · 월 6회 · 연 15일"));
    ok("v0.2.7 Workplace.copy·기본값: 정직원이 아니면 regularBasisLabel 빈 문자열 · copy가 regularStart/End·nightAllowance·annualPaidLeaveDays 복사",
        new Workplace().regularBasisLabel().isEmpty()
            && fullTime.copy().regularStartMin == 960 && fullTime.copy().regularEndMin == 1320
            && fullTime.copy().annualPaidLeaveDays == 15.0
            && new Workplace().nightAllowance && fullTime.copy().nightAllowance);
    ok("v0.2.7 근무지 편집 정직원 칸 순서: 월 기본급 (원) → 기본 출퇴근 시간 (예: 16:00~22:00) → 한 달 고정 휴무일 (회) → 연간 유급휴가 · 미리보기 '범위 밖 근무 자동 연장 1.5배' · 야간 가산 토글",
        mainSrc.contains("salarySection.addView(formLabel(\"월 기본급 (원)\"));")
            && mainSrc.contains("salarySection.addView(formLabel(\"기본 출퇴근 시간 (예: 16:00~22:00)\"));")
            && mainSrc.contains("salarySection.addView(formLabel(\"한 달 고정 휴무일 (회)\"));")
            && mainSrc.contains("salarySection.addView(formLabel(\"연간 유급휴가 (일, 기본 15)\"));")
            && mainSrc.indexOf("salarySection.addView(formLabel(\"월 기본급 (원)\"));") < mainSrc.indexOf("salarySection.addView(formLabel(\"기본 출퇴근 시간 (예: 16:00~22:00)\"));")
            && mainSrc.indexOf("salarySection.addView(formLabel(\"기본 출퇴근 시간 (예: 16:00~22:00)\"));") < mainSrc.indexOf("salarySection.addView(formLabel(\"한 달 고정 휴무일 (회)\"));")
            && mainSrc.indexOf("salarySection.addView(formLabel(\"한 달 고정 휴무일 (회)\"));") < mainSrc.indexOf("salarySection.addView(formLabel(\"연간 유급휴가 (일, 기본 15)\"));")
            && mainSrc.contains("\" · 범위 밖 근무 자동 연장 1.5배 · 통상시급 \"")
            && mainSrc.contains("Views.toggleRow(regBody, \"야간(22:00~06:00) 연장에 야간 가산 0.5배\"")
            && mainSrc.contains("Views.toggleRow(salarySection, \"기본 출퇴근 시간 사용\"")
            && mainSrc.contains("w.regularStartMin = regOk ? RegularHours.normalizeClock(regStart) : RegularHours.UNSET;")
            && mainSrc.contains("w.regularEndMin = regOk ? RegularHours.normalizeClock(regEnd) : RegularHours.UNSET;")
            && mainSrc.contains("w.annualPaidLeaveDays = LeaveBalance.normalizeAnnualDays("));
    ok("v0.2.7 직원 모드 전환 UI: 알바·정직원 둘 다 있을 때만 달력에 '전체/알바/정직원' 칩 · 달력 계산·격자가 필터된 근무지·근무·휴무 사용",
        mainSrc.contains("if (hasBothPayModes()) page.addView(calendarModeSwitcher());")
            && mainSrc.contains("final String[] labels = {\"전체\", \"알바\", \"정직원\"};")
            && mainSrc.contains("private List<Workplace> calendarWorkplaces()")
            && mainSrc.contains("private List<Shift> calendarShifts(List<Workplace> workplaces)")
            && mainSrc.contains("PayCalculator.calculate(shownWorkplaces, shownShifts,")
            && mainSrc.contains("out.putString(\"modeFilter\", modeFilter == null ? \"\" : modeFilter);")
            && mainSrc.contains("modeFilter = normalizeModeFilter(state.getString(\"modeFilter\", \"\"));"));

    // ---- [5] 정기 휴무 · 추가 휴무 · 유급/무급 휴가 (날짜 상세 탭 · 달력 태그 · 잔여 연차)
    LeaveEntry regE = new LeaveEntry("lv1", "ft", "2026-12-07", LeaveEntry.KIND_REGULAR);
    LeaveEntry extraE = new LeaveEntry("lv2", "ft", "2026-12-12", LeaveEntry.KIND_EXTRA);
    extraE.reason = "대체휴무";
    LeaveEntry annE = new LeaveEntry("lv3", "ft", "2026-12-15", LeaveEntry.KIND_ANNUAL);
    LeaveEntry halfE = new LeaveEntry("lv4", "ft", "2026-12-16", LeaveEntry.KIND_HALF);
    LeaveEntry otherDeduct = new LeaveEntry("lv5", "ft", "2026-12-17", LeaveEntry.KIND_OTHER);
    otherDeduct.deductPaidLeave = true;
    otherDeduct.reason = "경조사";
    LeaveEntry otherFree = new LeaveEntry("lv6", "ft", "2026-12-18", LeaveEntry.KIND_OTHER);
    otherFree.reason = "병가";
    LeaveEntry unpaidE = new LeaveEntry("lv7", "ft", "2026-12-19", LeaveEntry.KIND_UNPAID);
    ok("v0.2.7 LeaveEntry: 종류 라벨·태그·유급 차감 일수 — 정기 휴무(휴무·0) · 추가 휴무(추가휴무·0) · 연차(연차·1) · 반차(반차·0.5) · 경조사 차감(유급·1) · 경조사 비차감(0) · 무급(무급·0)",
        regE.kindLabel().equals("정기 휴무") && regE.cellTag().equals("휴무") && regE.paidLeaveDays() == 0 && regE.isOffDay()
            && extraE.kindLabel().equals("추가 휴무") && extraE.cellTag().equals("추가휴무") && extraE.isOffDay()
            && annE.kindLabel().equals("연차") && annE.cellTag().equals("연차") && annE.paidLeaveDays() == 1.0
            && halfE.kindLabel().equals("반차") && halfE.cellTag().equals("반차") && halfE.paidLeaveDays() == 0.5
            && otherDeduct.kindLabel().equals("경조사·병가") && otherDeduct.cellTag().equals("유급") && otherDeduct.paidLeaveDays() == 1.0
            && otherFree.paidLeaveDays() == 0.0 && otherFree.countsAsPaidLeave() == false
            && unpaidE.kindLabel().equals("무급 휴가") && unpaidE.cellTag().equals("무급") && unpaidE.paidLeaveDays() == 0
            && !unpaidE.isOffDay() && LeaveEntry.normalizeKind("bogus").equals(LeaveEntry.KIND_REGULAR)
            && extraE.describe().equals("추가 휴무 · 대체휴무"));
    List<LeaveEntry> yrLeaves = java.util.Arrays.asList(annE, halfE, otherDeduct, otherFree, unpaidE, extraE, regE);
    LeaveBalance.PaidLeave pl = LeaveBalance.paidLeaveForYear(fullTime, yrLeaves, new ArrayList<Shift>(), 2026);
    ok("v0.2.7 유급휴가 잔여: 연 15일 − 연차 1.0 − 반차 0.5 − 경조사 차감 1.0 = 사용 2.5일 · 잔여 12.5일 (비차감 경조사·무급은 그대로) · 라벨",
        pl.granted == 15.0 && pl.used == 2.5 && pl.remaining() == 12.5 && !pl.overused()
            && pl.annualCount == 1 && pl.halfCount == 1 && otherFree.paidLeaveDays() == 0
            && pl.line().equals("유급휴가 사용 2.5일 / 잔여 12.5일 (연 15일)"));
    LeaveBalance.PaidLeave pl2 = LeaveBalance.paidLeaveForYear(fullTime,
        java.util.Arrays.asList(annE, halfE), new ArrayList<Shift>(), 2026);
    ok("v0.2.7 유급휴가 예시: 15.0 − 1.0(연차) − 0.5(반차) = 13.5일 남음 · 기존 Shift의 연차/반차 휴가 상태도 같은 잔여에서 차감(이중 목록 아님)",
        pl2.used == 1.5 && pl2.remaining() == 13.5
            && LeaveBalance.paidLeaveForYear(fullTime, new ArrayList<LeaveEntry>(),
                java.util.Arrays.asList(new Shift("ls", "ft", "2026-12-20", 540, 900, 0)), 2026).used == 0.0
            && sharedPaidLeaveUsed(fullTime));
    ok("v0.2.7 월별 집계: 정기 휴무 1일·추가 휴무 1일·이번 달 유급 사용 2.5일 — 다른 달·다른 근무지는 빠진다",
        LeaveBalance.regularOffUsed(yrLeaves, "ft", 2026, 12) == 1
            && LeaveBalance.extraOffUsed(yrLeaves, "ft", 2026, 12) == 1
            && LeaveBalance.paidLeaveUsedInMonth(yrLeaves, "ft", 2026, 12) == 2.5
            && LeaveBalance.regularOffUsed(yrLeaves, "ft", 2027, 1) == 0
            && LeaveBalance.regularOffUsed(yrLeaves, "other", 2026, 12) == 0);
    ok("v0.2.7 달력 칸 태그: 휴무 / 추가휴무 / 연차 / 반차 / 유급 / 무급 · 겹치면 최대 2개·중복 제거 · 휴무(정기·추가) 날에 근무 넣으면 특근 표시(auto specialWork)",
        LeaveBalance.cellTags(java.util.Arrays.asList(regE)).equals("휴무")
            && LeaveBalance.cellTags(java.util.Arrays.asList(extraE)).equals("추가휴무")
            && LeaveBalance.cellTags(java.util.Arrays.asList(annE)).equals("연차")
            && LeaveBalance.cellTags(java.util.Arrays.asList(halfE)).equals("반차")
            && LeaveBalance.cellTags(java.util.Arrays.asList(unpaidE)).equals("무급")
            && LeaveBalance.cellTags(java.util.Arrays.asList(regE, annE, halfE)).equals("휴무 연차")
            && LeaveBalance.cellTags(java.util.Arrays.asList(regE, regE)).equals("휴무")
            && LeaveBalance.hasOffEntry(yrLeaves, "2026-12-07") && LeaveBalance.hasOffEntry(yrLeaves, "2026-12-12")
            && !LeaveBalance.hasOffEntry(yrLeaves, "2026-12-15")
            && mainSrc.contains("final boolean offDayAuto = !leaveOn && !absent[0] && LeaveBalance.hasOffEntry(data.leaves, date.toString());")
            && mainSrc.contains("if (offDayAuto) s.specialWork = true;")
            && mainSrc.contains("if (offDayAuto) existing.specialWork = true;"));
    ok("v0.2.7 달력 격자: CalendarGrid.build에 LeaveEntry 전달 · 칸에 태그 줄(특근이면 op_warning, 유급이면 op_primary) · 태그 있으면 칩 줄 하나 줄여 안 잘리게",
        mainSrc.contains("CalendarGrid.build(year, month, today, workplaces, shifts, calendarLeaves(workplaces))")
            && mainSrc.contains("String leaveTag = LeaveBalance.cellTags(cell.leaves);")
            && mainSrc.contains("boolean specialOnOff = offDay && cell.minutes > 0;")
            && mainSrc.contains("if (specialOnOff) leaveTag = leaveTag.isEmpty() ? \"특근\" : leaveTag + \" 특근\";")
            && mainSrc.contains("boolean hasTag = cell.inMonth && !cell.leaves.isEmpty();")
            && mainSrc.contains("widthDp, heightDp, weekRows, hasHoliday, hasTag, cell.shifts.size(), fontScale);")
            && mainSrc.contains("specialOnOff ? R.color.op_warning : (paidLeave ? R.color.op_primary : R.color.op_text_secondary)"));
    ok("v0.2.7 날짜 상세: 4탭(근무/정기 휴무/추가 휴무/유급 휴가) · 탭마다 기록 목록 [수정]·[삭제] · 정기 휴무 '사용/남음·기본 시간 기준' · 추가 휴무 사유 프리셋(대체휴무·회사휴무·개인사정) · 유급 휴가 연차/반차/경조사·병가/무급 + '잔여 연차 Z일'",
        mainSrc.contains("private void buildDayDetailBody(final LocalDate date, final Dialog dialog, final LinearLayout body,")
            && mainSrc.contains("final String[] tabLabels = {\"근무\", \"정기 휴무\", \"추가 휴무\", \"유급 휴가\"};")
            && mainSrc.contains("private void buildDayLeavePanel(final LocalDate date, final Dialog dialog, final LinearLayout body,")
            && mainSrc.contains("Button edit = smallButton(\"수정\", true, () -> {")
            && mainSrc.contains("Button del = smallButton(\"삭제\", false, () -> {")
            && mainSrc.contains("LeaveBalance.regularOffLine(w, used) + (w.isSalaried() ? \"\\n\" + w.regularBasisLabel() : \"\")")
            && mainSrc.contains("final String[] leaveLabels = {\"연차 (유급 · 1일)\", \"반차 (유급 · 0.5일)\", \"경조사·병가\", \"무급 휴가\"};")
            && mainSrc.contains("info.setText(\"잔여 연차 \" + LeaveBalance.dayLabel(p.remaining()) + \"일 · \" + p.line());")
            && mainSrc.contains("reason[0] = preset;") && mainSrc.contains("LeaveEntry.EXTRA_REASONS")
            && mainSrc.contains("private void openLeaveEntryEditor(final LeaveEntry existing, final LocalDate date, final String presetTab)")
            && mainSrc.contains("private void confirmDeleteLeave(final LeaveEntry e, final LocalDate reopenDate)")
            && mainSrc.contains("final String[] presets = {\"대체휴무\", \"회사휴무\", \"개인사정\", \"경조사\", \"병가\"};")
            && mainSrc.contains("Views.toggleRow(content, \"경조사·병가 유급휴가 1일 차감\"")
            && mainSrc.contains("showFormDialog(isNew ? \"휴무·휴가 추가\" : \"휴무·휴가 수정\", content, isNew ? \"추가\" : \"수정 저장\", \"취소\""));
    ok("v0.2.7 날짜 상세 근무 탭: 정직원 기본 시간 근무는 '기본 N시간 · 연장 N시간 (+금액)' / '기본 근무' 표시 · 휴무일 출근 안내",
        mainSrc.contains("RegularHours.Split sp = RegularHours.split(s.startMin, s.endMin, s.breakMinutes, w.regularStartMin, w.regularEndMin);")
            && mainSrc.contains("payLine += \" · \" + RegularHours.dayLine(sp, ow, w.nightAllowance);")
            && mainSrc.contains("휴무일 출근 — 근무 칩에 '특' 표시(특근)로 표시됩니다."));
    ok("v0.2.7 4개 하단 탭 유지(새 탭 없음): TABS = calendar·pay·scan·settings 그대로 · 날짜 상세 안에 휴무·휴가 탭",
        mainSrc.contains("private static final String[] TABS = {TAB_CALENDAR, TAB_PAY, TAB_SCAN, TAB_SETTINGS};")
            && mainSrc.contains("private static final String[] TAB_LABELS = {\"캘린더\", \"급여·통계\", \"스캔\", \"설정\"};")
            && !mainSrc.contains("TAB_LEAVE"));

    // ---- [6] 내 예상 급여명세서 · 실제 입금액 비교
    ok("v0.2.7 Payslip.deltaLabel: 0원 일치 / 덜 들어옴 / 더 들어옴 / 입력 전 안내 · tone 0·1·2·3",
        Payslip.deltaLabel(1_900_000L, 1_900_000L).equals("일치 (0원)")
            && Payslip.deltaLabel(1_900_000L, 1_850_000L).equals("덜 들어옴 (-50,000원)")
            && Payslip.deltaLabel(1_900_000L, 1_950_000L).equals("더 들어옴 (+50,000원)")
            && Payslip.deltaLabel(1_900_000L, 0L).equals("실제 입금액을 입력하면 차이를 보여 줍니다")
            && Payslip.diff(1_900_000L, 1_850_000L) == -50_000L
            && Payslip.deltaTone(1_900_000L, 1_900_000L) == 1 && Payslip.deltaTone(1_900_000L, 1_850_000L) == 2
            && Payslip.deltaTone(1_900_000L, 1_950_000L) == 3 && Payslip.deltaTone(1_900_000L, 0L) == 0);
    ok("v0.2.7 Payslip.text: '2026년 12월 예상 급여명세서' · 지급(기본급·연장수당 1.5배·야간수당 0.5배·특근수당) · 공제 · [예상 실수령액] 1,963,637원",
        Payslip.text(2026, 12, ftR).contains("2026년 12월 예상 급여명세서")
            && Payslip.text(2026, 12, ftR).contains("- 기본급 1,900,000원")
            && Payslip.text(2026, 12, ftR).contains("- 연장수당 (1.5배) 54,546원")
            && Payslip.text(2026, 12, ftR).contains("- 야간수당 (0.5배) 9,091원")
            && Payslip.text(2026, 12, ftR).contains("[예상 실수령액] 1,963,637원")
            && Payslip.text(2026, 12, ftR).contains("[공제]")
            && Payslip.CAPTION.contains("급여명세서 받기 전 예상 금액"));
    ok("v0.2.7 급여·통계 탭: '내 예상 급여명세서' 카드(지급 내역·공제 내역·예상 실수령액·명세서 텍스트 복사·공유) · '실제 입금액 비교' 입력·저장·차이 색 · '휴무 · 유급휴가 현황' 카드([기준 수정]·[수정]/[삭제]·[+ 휴무·휴가 추가])",
        mainSrc.contains("section(page, \"PAYSLIP\", \"내 예상 급여명세서\", Payslip.CAPTION);")
            && mainSrc.contains("card.addView(textLabel(\"지급 내역\", Views.LABEL, R.color.op_text_secondary, true));")
            && mainSrc.contains("card.addView(textLabel(\"공제 내역\", Views.LABEL, R.color.op_text_secondary, true));")
            && mainSrc.contains("card.addView(detailRow(\"예상 실수령액 (총지급 − 총공제)\", \"\", r.net, true));")
            && mainSrc.contains("Views.button(exportRow, \"명세서 텍스트 복사\", () -> {")
            && mainSrc.contains("copyToClipboard(Payslip.text(payYear, payMonth, r), \"PayCal 예상 급여명세서\");")
            && mainSrc.contains("Views.button(exportRow, \"명세서 공유\", () -> shareText(\"PayCal 예상 급여명세서\", Payslip.text(payYear, payMonth, r)));")
            && mainSrc.contains("card.addView(textLabel(\"실제 입금액 비교\", Views.LABEL, R.color.op_text_secondary, true));")
            && mainSrc.contains("final EditText depositEdit = field(\"실제 입금된 금액 (원)\"")
            && mainSrc.contains("deltaLine.setText(Payslip.deltaLabel(r.net, amt));")
            && mainSrc.contains("Views.primaryButton(depositRow, \"입금액 저장\", () -> {")
            && mainSrc.contains("data.deposits.add(new Payslip.ActualDeposit(monthKey, amt));")
            && mainSrc.contains("section(page, \"LEAVE\", \"휴무 · 유급휴가 현황\"")
            && mainSrc.contains("Button editBase = smallButton(\"기준 수정\", false, () -> openWorkplaceEditor(w));")
            && mainSrc.contains("Views.primaryButton(addRow, \"+ 휴무·휴가 추가\", () -> {")
            && mainSrc.contains("buildExpectedPayslipCard(page, r);")
            && mainSrc.contains("buildLeaveSummaryCard(page, r);"));

    // ---- [7] 저장·백업: Workplace 새 필드 · LeaveEntry 목록 · 실제 입금액 · 하위 호환
    PayData d26 = new PayData();
    d26.templates.addAll(ShiftTemplate.defaults());
    d26.workplaces.add(fullTime.copy());
    d26.workplaces.get(0).annualPaidLeaveDays = 15.5;
    d26.workplaces.get(0).nightAllowance = false;
    d26.leaves.add(regE.copy());
    d26.leaves.add(extraE.copy());
    d26.leaves.add(annualEntryWithZeroHalf());
    d26.deposits.add(new Payslip.ActualDeposit("2026-12", 1_950_000L));
    String enc26 = PayStore.encode(d26, "2026-12-27T00:00:00+09:00");
    PayData dec26 = PayStore.decode(enc26);
    Workplace dw = dec26.workplaces.get(0);
    ok("v0.2.7 PayStore 왕복: regularStartMin 960·regularEndMin 1320·nightAllowance false·annualPaidLeaveDays 15.5 · leaves 3건(kind·reason·deductPaidLeave·memo) · deposits 2026-12 1,950,000 · 재인코딩 멱등",
        dw.regularStartMin == 960 && dw.regularEndMin == 1320 && !dw.nightAllowance && dw.annualPaidLeaveDays == 15.5
            && dec26.leaves.size() == 3 && dec26.leaves.get(0).kind.equals("regular")
            && dec26.leaves.get(1).reason.equals("대체휴무") && dec26.leaves.get(2).kind.equals("half")
            && dec26.leaves.get(2).deductPaidLeave
            && dec26.deposit("2026-12") != null && dec26.deposit("2026-12").amount == 1_950_000L
            && PayStore.encode(dec26, "2026-12-27T00:00:00+09:00").equals(enc26)
            && enc26.contains("\"leaves\":[") && enc26.contains("\"deposits\":[")
            && enc26.contains("\"regularStartMin\":960") && enc26.contains("\"annualPaidLeaveDays\":15.5"));
    String oldJson = PayStore.encode(legacySalaryOnly(), "2026-12-26T00:00:00+09:00")
        .replace(",\"regularStartMin\":-1", "").replace(",\"regularEndMin\":-1", "")
        .replace(",\"nightAllowance\":true", "").replace(",\"annualPaidLeaveDays\":15", "")
        .replace(",\"leaves\":[]", "").replace(",\"deposits\":[]", "");
    PayData decOld = PayStore.decode(oldJson);
    ok("v0.2.7 구버전 백업 하위 호환: 새 키(regularStart/End·nightAllowance·annualPaidLeaveDays·leaves·deposits) 없는 JSON → 미설정(-1/-1)·야간 켜짐·연 15일·빈 목록",
        decOld.workplaces.get(0).regularStartMin == -1 && decOld.workplaces.get(0).regularEndMin == -1
            && decOld.workplaces.get(0).nightAllowance && decOld.workplaces.get(0).annualPaidLeaveDays == 15.0
            && decOld.leaves.isEmpty() && decOld.deposits.isEmpty()
            && !oldJson.contains("regularStartMin") && !oldJson.contains("leaves"));
    PayData bad26 = new PayData();
    Workplace badW = fullTime.copy();
    badW.regularStartMin = 5000;
    badW.regularEndMin = 1320;
    badW.annualPaidLeaveDays = 9999;
    bad26.workplaces.add(badW);
    LeaveEntry badDate = new LeaveEntry("lv9", "ft", "2026-13-40", LeaveEntry.KIND_ANNUAL);
    LeaveEntry badKind = new LeaveEntry("lv10", "ft", "2026-12-21", "bogus");
    badKind.memo = "m";
    bad26.leaves.add(badDate);
    bad26.leaves.add(badKind);
    bad26.deposits.add(new Payslip.ActualDeposit("2026-13", 100L));
    bad26.deposits.add(new Payslip.ActualDeposit("2026-12", 1_000L));
    bad26.deposits.add(new Payslip.ActualDeposit("2026-12", 2_000L));
    String badJson = PayStore.encode(bad26, "2026-12-27T00:00:00+09:00");
    PayData decBad = PayStore.decode(badJson);
    ok("v0.2.7 PayStore 정리: 잘못된 기본 시각(5000)은 미설정 · 연간 유급휴가 365 클램프 · 잘못된 날짜 휴가 버림 · 모르는 종류는 정기 휴무 · 잘못된 귀속 월 입금액 버림 · 같은 달 입금액 첫 기록만",
        decBad.workplaces.get(0).regularStartMin == -1 && decBad.workplaces.get(0).regularEndMin == -1
            && decBad.workplaces.get(0).annualPaidLeaveDays == 365.0
            && decBad.leaves.size() == 1 && decBad.leaves.get(0).kind.equals("regular")
            && decBad.deposits.size() == 1 && decBad.deposit("2026-12").amount == 1_000L);
    PayData sigA = new PayData();
    sigA.workplaces.add(fullTime.copy());
    PayData sigB = sigA.copy();
    sigB.leaves.add(regE.copy());
    PayData sigC = sigA.copy();
    sigC.deposits.add(new Payslip.ActualDeposit("2026-12", 1_900_000L));
    PayData sigD = sigA.copy();
    sigD.workplaces.get(0).regularEndMin = 1380;
    PayData sigE = sigA.copy();
    sigE.workplaces.get(0).annualPaidLeaveDays = 16.0;
    ok("v0.2.7 backupSignature: 휴무·휴가 기록·실제 입금액·기본 퇴근 시각·연간 유급휴가 어느 것만 바꿔도 내용 지문이 달라진다 · 같은 값은 그대로",
        !PayStore.backupSignature(sigA).equals(PayStore.backupSignature(sigB))
            && !PayStore.backupSignature(sigA).equals(PayStore.backupSignature(sigC))
            && !PayStore.backupSignature(sigA).equals(PayStore.backupSignature(sigD))
            && !PayStore.backupSignature(sigA).equals(PayStore.backupSignature(sigE))
            && PayStore.backupSignature(sigA).equals(PayStore.backupSignature(sigA.copy())));
    BackupValidator.Result bv26 = BackupValidator.validate(enc26);
    ok("v0.2.7 BackupValidator: 새 형식 백업 그대로 복원(ok) · leaveCount 3 · summaryText에 '휴무·휴가 3건'",
        bv26.ok && bv26.leaveCount == 3 && bv26.summaryText().contains("휴무·휴가 3건")
            && bv26.data.deposit("2026-12").amount == 1_950_000L);
    String bvBad = enc26.replace("\"annualPaidLeaveDays\":15.5", "\"annualPaidLeaveDays\":999")
        .replace("\"regularEndMin\":1320", "\"regularEndMin\":9999");
    BackupValidator.Result bv26bad = BackupValidator.validate(bvBad);
    ok("v0.2.7 BackupValidator 경계: 연간 유급휴가·기본 시각 범위 밖은 경고·보정 카운트(clampedNumbers/adjustedTimes)에 들어가고 복원은 진행",
        bv26bad.ok && bv26bad.data.workplaces.get(0).annualPaidLeaveDays == 365.0
            && bv26bad.data.workplaces.get(0).regularStartMin == -1 && bv26bad.data.workplaces.get(0).regularEndMin == -1
            && bv26bad.clampedNumbers >= 1 && bv26bad.adjustedTimes >= 1);
    ok("v0.2.7 PayStore 소스: Workplace에 regularStartMin·regularEndMin·nightAllowance·annualPaidLeaveDays 저장 · leaves/deposits 배열 · decode 기본값(미설정·켜짐·15일)",
        storeSrc.contains("\"regularStartMin\", regStartOut")
            && storeSrc.contains("\"regularEndMin\", regEndOut")
            && storeSrc.contains("\"nightAllowance\", w.nightAllowance")
            && storeSrc.contains("\"annualPaidLeaveDays\", LeaveBalance.normalizeAnnualDays(w.annualPaidLeaveDays)")
            && storeSrc.contains("sb.append(\"],\\\"leaves\\\":[\");")
            && storeSrc.contains("sb.append(\"],\\\"deposits\\\":[\");")
            && storeSrc.contains("Json.bool(m, \"nightAllowance\", true)")
            && storeSrc.contains("Json.numDecimal(m, \"annualPaidLeaveDays\", LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS)")
            && storeSrc.contains("IdAllocator idsL = new IdAllocator(\"lv\")"));

    // ---- [8] 버전·문서·릴리스 준비(v0.2.7)·절대 규칙
    ok("v0.2.7 버전: versionCode 32 / versionName 0.3.2 / v0.2.7 · USER_AGENT PayCal/0.3.0 · AppFacts 요약(자동 연장 1.5배·예상 급여명세서·휴무·휴가) · 권한 2개 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("정규직 월급제")
            && AppFacts.featureSummary().contains("자동 연장 1.5배")
            && AppFacts.featureSummary().contains("예상 급여명세서")
            && AppFacts.featureSummary().contains("휴무·휴가")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && manifest.contains("android.permission.INTERNET") && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"));
    String rel26 = read("docs/releases/v0.2.6.md");
    ok("v0.2.6 CHANGELOG·docs/releases/v0.2.6.md·이전 v0.2.5 없음(v0.2.4 기록 유지)",
        read("CHANGELOG.md").contains("## v0.2.6") && read("CHANGELOG.md").contains("## v0.2.4")
            && !read("CHANGELOG.md").contains("## v0.2.5")
            && rel26.contains("versionCode 26") && rel26.contains("PayCal-0.2.6.apk")
            && rel26.contains("CappedScrollView") && rel26.contains("CalendarSwipe") && rel26.contains("MonthPicker")
            && rel26.contains("RegularHours") && rel26.contains("LeaveEntry") && rel26.contains("Payslip")
            && rel26.contains("1,900,000") && rel26.contains("실기기 미검증"));
    ok("v0.2.7 docs/SOURCES.md 23절 · README.md v0.2.7 절 · 6개 언어 README(v0.2.7·versionCode 27·PayCal-0.2.7.apk·docs/releases/v0.2.7.md·releases/latest)",
        read("docs/SOURCES.md").contains("## 23.") && read("docs/SOURCES.md").contains("RegularHours")
            && read("docs/SOURCES.md").contains("LeaveBalance") && read("docs/SOURCES.md").contains("Payslip")
            && read("README.md").contains("v0.2.7 새 기능") && read("README.md").contains("CappedScrollView")
            && read("README.md").contains("RegularHours") && read("README.md").contains("Payslip")
            && read("README.md").contains("실기기 미검증")
            && allReadmes026());
    ok("v0.2.7 절대 규칙: 단색 배경 #F5F6F8/#0E1014 · 불투명 다이얼로그 DIALOG_PERCENT=0 · 아이콘 5종 · 권한 2개 · 플랫폼 피커 0건",
        Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && countOccurrences(manifest, "<uses-permission ") == 2
            && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
  }


  // ---------------------------------------------------------------- v0.2.7

  /**
   * v0.2.7: 특근·공휴일 급여(법정/추가수당형)·접이식 설정 5묶음·compact [수정]/[삭제] 버튼·
   * 급여·통계 [기본급·기준 수정] 버튼과, PayCalculator/Payslip/RegularHours/MainActivity의
   * 모든 토글·모드·입력 truth-table 감사.
   */
  private static void v027Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");
    String calcSrc = read("src/dev/warage/paycal/PayCalculator.java");
    String manifest = read("AndroidManifest.xml");
    String prefsSrc = read("src/dev/warage/paycal/PayRules.java");

    // ---- [1] 설정 5묶음(순수 Java) — 기본 모두 접힘·하나만 펼침·회전 복원
    eq("v0.2.7 SettingsGroups: 묶음 5개 · 제목 순서 고정", 5, SettingsGroups.count());
    ok("v0.2.7 SettingsGroups 제목: 근무지 · 급여 기준 / 스캔 · OCR · AI / 화면 · 테마 · 언어 / 백업 · 복원 · 내보내기 / 업데이트 · 앱 정보",
        SettingsGroups.titleAt(0).equals("근무지 · 급여 기준") && SettingsGroups.titleAt(1).equals("스캔 · OCR · AI")
            && SettingsGroups.titleAt(2).equals("화면 · 테마 · 언어") && SettingsGroups.titleAt(3).equals("백업 · 복원 · 내보내기")
            && SettingsGroups.titleAt(4).equals("업데이트 · 앱 정보") && SettingsGroups.titleAt(5).isEmpty() && SettingsGroups.idAt(-1).isEmpty());
    ok("v0.2.7 SettingsGroups 기본 상태: NONE(모두 접힘) · normalize(null/모르는 값) = NONE · 처음엔 어느 묶음도 펼쳐지지 않음",
        SettingsGroups.NONE.equals("") && SettingsGroups.normalize(null).equals("") && SettingsGroups.normalize("bogus").equals("")
            && !SettingsGroups.isExpanded(SettingsGroups.NONE, SettingsGroups.WORK)
            && !SettingsGroups.isExpanded("", SettingsGroups.ABOUT) && SettingsGroups.indexOf("scan") == 1 && SettingsGroups.indexOf("x") == -1);
    ok("v0.2.7 SettingsGroups.toggle: 하나만 펼침 — work 열기 → work 다시 누르면 닫힘 → scan 누르면 scan만 열림 · 모르는 id는 NONE",
        SettingsGroups.toggle("", "work").equals("work") && SettingsGroups.toggle("work", "work").equals("")
            && SettingsGroups.toggle("work", "scan").equals("scan") && SettingsGroups.isExpanded("scan", "scan")
            && !SettingsGroups.isExpanded("scan", "work") && SettingsGroups.toggle("scan", "bogus").equals("")
            && SettingsGroups.toggle("scan", null).equals(""));
    ok("v0.2.7 SettingsGroups 요약: 근무지 '2곳 · 정직원 포함'/'1곳 · 시급제'/'근무지 없음' · 스캔 '온디바이스 · Gemini OFF/ON' · 화면 '자동 · 한국어'/'다크 · 한국어'/'라이트 · 한국어'",
        SettingsGroups.workSubtitle(2, true).equals("2곳 · 정직원 포함") && SettingsGroups.workSubtitle(1, false).equals("1곳 · 시급제")
            && SettingsGroups.workSubtitle(0, false).equals("근무지 없음")
            && SettingsGroups.scanSubtitle(false).equals("온디바이스 · Gemini OFF") && SettingsGroups.scanSubtitle(true).equals("온디바이스 · Gemini ON")
            && SettingsGroups.displaySubtitle("system").equals("자동 · 한국어") && SettingsGroups.displaySubtitle("dark").equals("다크 · 한국어")
            && SettingsGroups.displaySubtitle("light").equals("라이트 · 한국어") && SettingsGroups.displaySubtitle("bogus").equals("다크 · 한국어"));
    long backupAt = java.time.LocalDateTime.of(2026, 12, 26, 15, 40).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli();
    ok("v0.2.7 SettingsGroups 백업 요약: '최근 백업 12/26' · 없음/깨짐은 '최근 백업 없음' · 업데이트 요약 'v0.2.7 · 최신'/'확인 전'/'새 버전 v0.3.0'",
        SettingsGroups.backupSubtitle(BackupStamp.encode(backupAt, 2, 10, 2), java.time.ZoneId.of("Asia/Seoul")).equals("최근 백업 12/26")
            && SettingsGroups.backupSubtitle(null).equals("최근 백업 없음") && SettingsGroups.backupSubtitle("garbage").equals("최근 백업 없음")
            && SettingsGroups.updateSubtitle("0.2.7", "0.2.7").equals("v0.2.7 · 최신") && SettingsGroups.updateSubtitle("0.2.7", "").equals("v0.2.7 · 확인 전")
            && SettingsGroups.updateSubtitle("0.2.7", "0.3.0").equals("v0.2.7 · 새 버전 v0.3.0") && SettingsGroups.updateSubtitle("", "0.2.7").equals("버전 정보 없음"));
    ok("v0.2.7 설정 화면 연결: expandedSettingsGroup 필드(NONE 기본)·상태 저장/복원·row 56dp·헤어라인·셰브론·토글 시 render",
        mainSrc.contains("private String expandedSettingsGroup = SettingsGroups.NONE;")
            && mainSrc.contains("out.putString(\"expandedSettingsGroup\", SettingsGroups.normalize(expandedSettingsGroup));")
            && mainSrc.contains("expandedSettingsGroup = SettingsGroups.normalize(state.getString(\"expandedSettingsGroup\", \"\"));")
            && mainSrc.contains("if (groupCard == null) {\n        groupCard = Views.card(page);")
            && mainSrc.contains("addSettingsHairline(groupCard);")
            && mainSrc.contains("row.setMinimumHeight(dp(56));")
            && mainSrc.contains("chev.setImageResource(R.drawable.op_ic_expand_more);")
            && mainSrc.contains("chev.setRotation(expanded ? 180 : 0);")
            && mainSrc.contains("expandedSettingsGroup = SettingsGroups.toggle(expandedSettingsGroup, id);\n      render();")
            && mainSrc.contains("boolean expanded = SettingsGroups.isExpanded(expandedSettingsGroup, id);")
            && mainSrc.contains("private void buildSettingsGroupContent(LinearLayout page, String id)"));
    int setAt7 = mainSrc.indexOf("private void buildSettingsPage(LinearLayout page)");
    int setEnd7 = mainSrc.indexOf("private void buildAppInfoCard(LinearLayout page)", setAt7);
    String setSrc7 = setAt7 < 0 || setEnd7 < 0 ? "" : mainSrc.substring(setAt7, setEnd7);
    ok("v0.2.7 설정 5묶음 내용 보존: 근무지+템플릿+출퇴근 / OCR / 테마+글래스+아이콘+언어 / 내보내기·백업 / 업데이트+앱 정보 · 기능 손실 0",
        setSrc7.contains("buildSettingsWorkGroup(page);") && setSrc7.contains("buildSettingsScanGroup(page);")
            && setSrc7.contains("buildSettingsDisplayGroup(page);") && setSrc7.contains("buildSettingsBackupGroup(page);")
            && setSrc7.contains("buildSettingsAboutGroup(page);") && setSrc7.contains("buildWorkplacesCard(page);")
            && setSrc7.contains("buildTemplatesCard(page);") && setSrc7.contains("buildQuickClockCard(page);") && setSrc7.contains("buildOcrCard(page);")
            && setSrc7.contains("buildThemeCard(page);") && setSrc7.contains("buildGlassCard(page);") && setSrc7.contains("buildIconCard(page);")
            && setSrc7.contains("buildExportCard(page);") && setSrc7.contains("buildUpdateCard(page);") && setSrc7.contains("buildAppInfoCard(page);")
            && setSrc7.contains("Views.caption(page, \"언어: 한국어") && !setSrc7.contains("buildScanCard(page)"));
    ok("v0.2.7 설정 묶음은 안 접힌 상태에서 5줄(56dp)+헤더 한 줄 — 한 화면에 들어오고 한 번에 하나만 펼쳐 불필요한 세로 스크롤 제거",
        mainSrc.contains("TextView hc = textLabel(\"5묶음 · 눌러서 펼치기\"") && SettingsGroups.count() == 5
            && mainSrc.indexOf("groupCard = null;\n        buildSettingsGroupContent(page, id);") > 0);

    // ---- [2] compact [수정]/[삭제] 버튼 — 34dp 캡슐·8dp 간격·WRAP_CONTENT·음수 여백 없음
    ok("v0.2.7 compactActionButton 하나로 통일: 13sp·34dp 높이·48dp 최소폭·12/6dp 여백·캡슐(999)·한 줄 말줄임·톤 3종(채움/연한 테두리/위험)",
        mainSrc.contains("private Button compactActionButton(String label, int tone, Runnable action)")
            && mainSrc.contains("Views.controlText(b, 13);") && mainSrc.contains("b.setMinHeight(dp(34));")
            && mainSrc.contains("b.setMinimumHeight(dp(34));") && mainSrc.contains("b.setMinWidth(dp(48));")
            && mainSrc.contains("b.setPadding(dp(12), dp(6), dp(12), dp(6));") && mainSrc.contains("b.setSingleLine(true);")
            && mainSrc.contains("b.setEllipsize(TextUtils.TruncateAt.END);")
            && mainSrc.contains("GradientDrawable bg = Views.rounded(this, ink(fillRes), 999);")
            && mainSrc.contains("bg.setStroke(Math.max(1, dp(1)), ink(strokeRes));")
            && mainSrc.contains("private static final int ACTION_TONE_TONAL = 0;") && mainSrc.contains("private static final int ACTION_TONE_PRIMARY = 1;")
            && mainSrc.contains("private static final int ACTION_TONE_DANGER = 2;")
            && mainSrc.contains("int tone = primary ? ACTION_TONE_PRIMARY : (\"삭제\".equals(label) ? ACTION_TONE_DANGER : ACTION_TONE_TONAL);"));
    ok("v0.2.7 actionPair: 버튼은 WRAP_CONTENT·2번째부터 왼쪽 여백 8dp · clipChildren/clipToPadding false로 둥근 끝이 겹치지 않는다",
        mainSrc.contains("private LinearLayout actionPair(View... buttons)") && mainSrc.contains("if (i > 0) lp.setMargins(dp(8), 0, 0, 0);")
            && mainSrc.contains("LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);")
            && mainSrc.contains("pair.setClipChildren(false);") && mainSrc.contains("pair.setClipToPadding(false);"));
    int leaveAt7 = mainSrc.indexOf("private void buildLeaveSummaryCard(LinearLayout page");
    int leaveEnd7 = mainSrc.indexOf("private void buildAdjustmentsSection(LinearLayout page", leaveAt7);
    String leaveSrc7 = leaveAt7 < 0 || leaveEnd7 < 0 ? "" : mainSrc.substring(leaveAt7, leaveEnd7);
    int adjEnd7 = mainSrc.indexOf("private void contentRowAdd", leaveEnd7);
    String adjSrc7 = leaveEnd7 < 0 || adjEnd7 < 0 ? "" : mainSrc.substring(leaveEnd7, adjEnd7);
    ok("v0.2.7 휴무·유급휴가 현황: 이번 달 기록 글은 전체 폭·아래 오른쪽 정렬 actionPair(edit, del) · 4dp 좁은 간격 제거 · [수정]/[삭제] 8dp 간격",
        leaveSrc7.contains("row.setOrientation(LinearLayout.VERTICAL);") && leaveSrc7.contains("LinearLayout acts = actionPair(edit, del);")
            && leaveSrc7.contains("acts.setGravity(Gravity.END);") && !leaveSrc7.contains("elp.setMargins(0, 0, dp(4), 0);")
            && leaveSrc7.contains("Button edit = smallButton(\"수정\", true, () -> openLeaveEntryEditor(e, d == null ? LocalDate.now() : d, \"leave\"));")
            && leaveSrc7.contains("Button del = smallButton(\"삭제\", false, () -> confirmDeleteLeave(e, null));"));
    ok("v0.2.7 당월 추가 지급·차감: 글·금액은 윗줄, [수정]/[삭제]는 아래 오른쪽 정렬 actionPair · 음수 여백 없음",
        adjSrc7.contains("LinearLayout rowActs = actionPair(edit, del);") && adjSrc7.contains("rowActs.setGravity(Gravity.END);")
            && adjSrc7.contains("Button edit = smallButton(\"수정\", true, () -> openAdjustmentEditor(a, null));")
            && adjSrc7.contains("Button del = smallButton(\"삭제\", false, () -> confirmDeleteAdjustment(a));"));
    ok("v0.2.7 검색 결과·주별 상세·날짜 상세 근무/휴무 줄: 모든 동작 버튼 8dp 간격 · 6dp/4dp 간격 없음 · 음수 여백 없음",
        mainSrc.contains("ehlp.setMargins(dp(8), 0, 0, 0);") && countOccurrences(mainSrc, "elp.setMargins(0, 0, dp(8), 0);") >= 3
            && mainSrc.contains("alb.setMargins(0, 0, dp(8), 0);") && !mainSrc.contains("setMargins(-") && !mainSrc.contains("dp(-"));
    ok("v0.2.7 근무지·템플릿 목록: 글 전체 폭 + 아래 오른쪽 [수정]/[삭제] actionPair · 근무지 행 자체를 눌러도 편집 창",
        mainSrc.contains("row.setOnClickListener(v -> openWorkplaceEditor(w));") && mainSrc.contains("row.setContentDescription(w.name + \" 근무지 수정\");")
            && mainSrc.contains("LinearLayout rowActs = actionPair(edit, del);") && mainSrc.contains("LinearLayout rowActs = actionPair(tplEdit, tplDel);"));

    // ---- [3] 급여·통계 [기본급·기준 수정] — 바로 편집 창, 여러 근무지면 고르기, 월급제는 월 기본급이 아래에
    ok("v0.2.7 급여·통계 [기본급·기준 수정]: 정산 요약 카드 + 예상 급여명세서 카드에 compact 버튼 · openBasePayEditor 연결",
        mainSrc.contains("Button baseEditBtn = compactActionButton(\"기본급·기준 수정\", ACTION_TONE_TONAL, this::openBasePayEditor);")
            && mainSrc.contains("Button baseEditBtn = compactActionButton(\"기본급·기준 수정\", ACTION_TONE_PRIMARY, this::openBasePayEditor);")
            && mainSrc.contains("private void openBasePayEditor()") && mainSrc.contains("pickerRef[0] = showFormDialog(\"기본급·기준 수정\", content, \"닫기\"")
            && mainSrc.contains("if (data.workplaces.size() == 1) {\n      openWorkplaceEditor(data.workplaces.get(0));\n      return;\n    }")
            && mainSrc.contains("if (pickerRef[0] != null) pickerRef[0].dismiss();\n        openWorkplaceEditor(w);"));
    int edAt7 = mainSrc.indexOf("private void openWorkplaceEditor(final Workplace existing)");
    int edEnd7 = mainSrc.indexOf("/** v0.2.4: 입력칸 변경을 Runnable로 묶는 TextWatcher. */", edAt7);
    String edSrc7 = edAt7 < 0 || edEnd7 < 0 ? "" : mainSrc.substring(edAt7, edEnd7);
    int salaryTop = edSrc7.indexOf("salarySection.addView(formLabel(\"월 기본급 (원)\"));");
    int regTop = edSrc7.indexOf("salarySection.addView(formLabel(\"기본 출퇴근 시간 (예: 16:00~22:00)\"));");
    ok("v0.2.7 근무지 편집: 월급제(정직원) 선택 시 월 기본급(원)이 기본 출퇴근 시간·고정 휴무·공휴일 급여 방식보다 위 · 시급제/월급제 칩 그대로",
        edSrc7.contains("choiceChip(\"시급제 (알바)\"") && edSrc7.contains("choiceChip(\"월급제 (정직원)\"")
            && salaryTop > 0 && regTop > salaryTop && edSrc7.contains("월 기본급 (원)") && edSrc7.contains("hourlySection.setVisibility(hourly ? View.VISIBLE : View.GONE);"));

    // ---- [4] 공휴일 급여 — 월급제 정직원(regMode)에서도 0원으로 건너뛰지 않는다
    LocalDate decFrom = LocalDate.of(2026, 12, 1);
    LocalDate decTo = LocalDate.of(2027, 1, 1);
    Workplace ft = new Workplace("ft", "회사", 0, 0);
    ft.payType = PayRules.PAY_SALARY; ft.baseSalary = 1_900_000L; ft.regularStartMin = 960; ft.regularEndMin = 1320;
    ft.fivePlus = true; ft.monthlyOffDays = 6; ft.nightAllowance = true;
    ok("v0.2.7 Holiday: 2026-12-25 성탄절(기독탄신일, shortLabel 성탄절) · 2026-02-17 설날 · 2026-09-25 추석 · 2026-03-02 대체공휴일 모두 공휴일",
        Holiday.isHoliday(LocalDate.of(2026, 12, 25)) && Holiday.isHoliday(LocalDate.of(2026, 2, 17))
            && Holiday.isHoliday(LocalDate.of(2026, 9, 25)) && Holiday.isHoliday(LocalDate.of(2026, 3, 2))
            && Holiday.find(LocalDate.of(2026, 12, 25)).shortLabel().equals("성탄절")
            && Holiday.find(LocalDate.of(2026, 12, 25)).name.equals("기독탄신일"));
    PayCalculator.Result rXmas6 = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(new Shift("x1", "ft", "2026-12-25", 960, 1320, 0)), decFrom, decTo);
    PayCalculator.WorkplaceTotal x6 = rXmas6.workplace("ft");
    ok("v0.2.7 12/25 성탄절 정직원 16:00~22:00(6h) 법정 기준: 예전 0원 버그 수정 — 휴일 6.0h × 9,091원 × 0.5 = 27,273원 · 세전·실수령 1,927,273원 · 날짜 상세에도 27,273원",
        x6.holidayExtra == 27_273L && x6.holidayMinutes == 360 && x6.holidayOverMinutes == 0 && x6.overtimeExtra == 0L
            && x6.gross == 1_927_273L && rXmas6.net == 1_927_273L && x6.holidayFormula.equals("휴일 6.0h × 9,091원 × 0.5")
            && rXmas6.day(LocalDate.of(2026, 12, 25)).holiday && rXmas6.day(LocalDate.of(2026, 12, 25)).holidayExtra == 27_273L
            && rXmas6.day(LocalDate.of(2026, 12, 25)).pay == 27_273L && x6.holidayPayMode.equals("legal"));
    PayCalculator.Result rXmas8 = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(new Shift("x2", "ft", "2026-12-25", 840, 1320, 0)), decFrom, decTo);
    PayCalculator.WorkplaceTotal x8 = rXmas8.workplace("ft");
    ok("v0.2.7 12/25 성탄절 14:00~22:00(조기 2h 연장 + 기본 6h) 법정 기준: 연장 2.0h × 9,091 × 1.5 = 27,273 + 휴일 6.0h × 9,091 × 0.5 = 27,273 → 가산 54,546 · 세전 1,954,546 · 같은 시간 이중 계산 없음",
        x8.overtimeExtra == 27_273L && x8.holidayExtra == 27_273L && x8.holidayMinutes == 360 && x8.overtimeMinutes == 120
            && x8.gross == 1_954_546L && x8.overtimeFormula.equals("연장 2.0h × 9,091원 × 1.5")
            && x8.holidayFormula.equals("휴일 6.0h × 9,091원 × 0.5") && x8.specialWorkDays == 0);
    Workplace ftExtra = ft.copy();
    ftExtra.holidayPayMode = PayRules.HOLIDAY_EXTRA_15;
    PayCalculator.Result rExtra6 = PayCalculator.calculate(java.util.Arrays.asList(ftExtra),
        java.util.Arrays.asList(new Shift("x1", "ft", "2026-12-25", 960, 1320, 0)), decFrom, decTo);
    PayCalculator.Result rExtra8 = PayCalculator.calculate(java.util.Arrays.asList(ftExtra),
        java.util.Arrays.asList(new Shift("x2", "ft", "2026-12-25", 840, 1320, 0)), decFrom, decTo);
    PayCalculator.WorkplaceTotal e6 = rExtra6.workplace("ft"), e8 = rExtra8.workplace("ft");
    ok("v0.2.7 12/25 추가수당형(빨간날 별도 1.5배): 16~22 6h = 81,819원(세전 1,981,819) · 14~22는 연장 27,273 + 빨간날 8.0h × 1.5 = 109,092 → 가산 136,365 · 세전 2,036,365 · 계산식 '공휴일 8.0h × 9,091원 × 1.5'",
        e6.holidayExtra == 81_819L && e6.holidayMinutes == 360 && e6.gross == 1_981_819L
            && e6.holidayFormula.equals("공휴일 6.0h × 9,091원 × 1.5") && e6.holidayPayMode.equals("extra_15")
            && e8.overtimeExtra == 27_273L && e8.holidayExtra == 109_092L && e8.holidayMinutes == 480 && e8.holidayOverMinutes == 0
            && e8.gross == 2_036_365L && e8.holidayFormula.equals("공휴일 8.0h × 9,091원 × 1.5")
            && e8.overtimeFormula.equals("연장 2.0h × 9,091원 × 1.5"));
    Workplace ftExtraNo5 = ftExtra.copy(); ftExtraNo5.fivePlus = false;
    Workplace ftNo5 = ft.copy(); ftNo5.fivePlus = false;
    PayCalculator.Result rExtraNo5 = PayCalculator.calculate(java.util.Arrays.asList(ftExtraNo5),
        java.util.Arrays.asList(new Shift("x1", "ft", "2026-12-25", 960, 1320, 0)), decFrom, decTo);
    PayCalculator.Result rNo5 = PayCalculator.calculate(java.util.Arrays.asList(ftNo5),
        java.util.Arrays.asList(new Shift("x1", "ft", "2026-12-25", 960, 1320, 0)), decFrom, decTo);
    ok("v0.2.7 5인 미만 법정 기준은 공휴일 가산 0원이지만 날짜 요약 holiday=true(배지·안내 유지) · 추가수당형은 5인 미만도 사용자가 고른 별도 1.5배 적용(81,819원)",
        rNo5.workplace("ft").holidayExtra == 0L && rNo5.day(LocalDate.of(2026, 12, 25)).holiday
            && rNo5.workplace("ft").gross == 1_900_000L
            && rExtraNo5.workplace("ft").holidayExtra == 81_819L && rExtraNo5.workplace("ft").gross == 1_981_819L);
    boolean allHoll = true;
    int[] hy = {2026, 2026, 2026, 2026}; int[] hm = {2, 9, 3, 12}; int[] hd = {17, 25, 2, 25};
    for (int i = 0; i < hy.length; i++) {
      LocalDate hd0 = LocalDate.of(hy[i], hm[i], hd[i]);
      LocalDate from = hd0.withDayOfMonth(1), to = from.plusMonths(1);
      PayCalculator.Result rr = PayCalculator.calculate(java.util.Arrays.asList(ft),
          java.util.Arrays.asList(new Shift("h", "ft", hd0.toString(), 960, 1320, 0)), from, to);
      PayCalculator.Result rs = PayCalculator.calculate(java.util.Arrays.asList(ftExtra),
          java.util.Arrays.asList(new Shift("h", "ft", hd0.toString(), 960, 1320, 0)), from, to);
      Workplace hw = new Workplace("hw", "알바", 0, 10320); hw.fivePlus = true; hw.weeklyAllowance = false;
      PayCalculator.Result rh = PayCalculator.calculate(java.util.Arrays.asList(hw),
          java.util.Arrays.asList(new Shift("h", "hw", hd0.toString(), 540, 900, 0)), from, to);
      if (!(rr.workplace("ft").holidayExtra == 27_273L && rs.workplace("ft").holidayExtra == 81_819L && rh.workplace("hw").holidayExtra > 0)) allHoll = false;
    }
    ok("v0.2.7 공휴일 truth-table(설날·추석·대체공휴일·성탄절): 법정 월급제 27,273 · 추가수당형 81,819 · 시급제 5인 이상 > 0 — 모든 공휴일에서 동일하게 반영",
        allHoll);
    ok("v0.2.7 5인 미만 공휴일 안내 문구·날짜 상세 배지: '공휴일 (성탄절) — 공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영' · 공휴일 수당 줄 · 특근 수당 줄 · 월급제도 기본 시간 창 계산 전에 공휴일 분기",
        mainSrc.contains("공휴일 (\" + todayHoliday.shortLabel() + \") — 공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영")
            && mainSrc.contains("공휴일 (\" + todayHoliday.shortLabel() + \") 수당 +\"") && mainSrc.contains("특근 수당 +\"")
            && Holiday.find(LocalDate.of(2026, 12, 25)).isOvertimeSubject()
            && calcSrc.contains("boolean holidayPayOn = holiday && (w.fivePlus || holidayExtraMode);")
            && calcSrc.contains("} else if (regMode) {") && calcSrc.contains("holBase = Math.min(regInToday, PayRules.DAILY_FULL_MINUTES);"));
    ok("v0.2.7 공휴일 급여 계산식·휴일수당 줄: PayFormula.holidayExtra15 · detailRow('특근수당')·detailRow('휴일수당') 분리 · Payslip.text '특근수당'/'휴일수당' 두 줄",
        PayFormula.holidayExtra15(360, 0, 9091).equals("공휴일 6.0h × 9,091원 × 1.5")
            && PayFormula.holiday(360, 0, 9091).equals("휴일 6.0h × 9,091원 × 0.5")
            && mainSrc.contains("detail.addView(detailRow(\"특근수당\"") && mainSrc.contains("card.addView(detailRow(\"휴일수당\"")
            && Payslip.text(2026, 12, rXmas6).contains("- 휴일수당 27,273원")
            && Payslip.text(2026, 12, rExtra6).contains("- 휴일수당 81,819원")
            && Payslip.text(2026, 12, rExtra6).contains("- 연장수당 (1.5배) 54,546원") == false);

    // ---- [5] 특근(휴무일 근무) 수당 — 월급제 1.5배, 시급제 5인 이상 0.5배, 5인 미만 표시만
    PayCalculator.Result rNorm = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(new Shift("n1", "ft", "2026-12-01", 960, 1320, 0)), decFrom, decTo);
    Shift spShift = new Shift("s1", "ft", "2026-12-01", 960, 1320, 0); spShift.specialWork = true;
    PayCalculator.Result rSp = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(spShift), decFrom, decTo);
    PayCalculator.WorkplaceTotal nT = rNorm.workplace("ft"), sT = rSp.workplace("ft");
    ok("v0.2.7 특근 ON/OFF(월급제 1,900,000·16~22 6h): 보통 날 0원(세전 1,900,000) → 특근 6.0h × 9,091원 × 1.5 = 81,819원(세전 1,981,819, 실수령 +81,819) · 기본 시간 창과 중복 계산 안 함",
        nT.specialWorkExtra == 0L && nT.gross == 1_900_000L && sT.specialWorkExtra == 81_819L && sT.specialWorkMinutes == 360
            && sT.gross == 1_981_819L && rSp.net == 1_981_819L && sT.specialWorkFormula.equals("특근 6.0h × 9,091원 × 1.5")
            && sT.regularMinutes == 0 && sT.overtimeMinutes == 0 && sT.overtimeExtra == 0L
            && rSp.day(LocalDate.of(2026, 12, 1)).specialWorkExtra == 81_819L && rSp.day(LocalDate.of(2026, 12, 1)).specialWork
            && Payslip.text(2026, 12, rSp).contains("- 특근수당 81,819원") && Payslip.text(2026, 12, rNorm).contains("특근수당") == false
            && rSp.specialWorkDays == 1 && rSp.specialWorkExtra == 81_819L);
    Shift spHol = new Shift("s2", "ft", "2026-12-25", 960, 1320, 0); spHol.specialWork = true;
    PayCalculator.Result rSpHolLegal = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(spHol), decFrom, decTo);
    PayCalculator.Result rSpHolExtra = PayCalculator.calculate(java.util.Arrays.asList(ftExtra),
        java.util.Arrays.asList(spHol), decFrom, decTo);
    ok("v0.2.7 특근+공휴일 겹침: 법정 기준은 특근 81,819만(같은 시간을 공휴일 가산에 또 넣지 않음) · 추가수당형은 빨간날 1.5배+특근 1.5배를 명시적으로 각각 더해 163,638원",
        rSpHolLegal.workplace("ft").specialWorkExtra == 81_819L && rSpHolLegal.workplace("ft").holidayExtra == 0L
            && rSpHolLegal.workplace("ft").gross == 1_981_819L
            && rSpHolExtra.workplace("ft").specialWorkExtra == 81_819L && rSpHolExtra.workplace("ft").holidayExtra == 81_819L
            && rSpHolExtra.workplace("ft").gross == 2_063_638L);
    Workplace hwSp = new Workplace("hw", "알바", 0, 10320); hwSp.fivePlus = true; hwSp.weeklyAllowance = false;
    Workplace hwSpNo5 = hwSp.copy(); hwSpNo5.fivePlus = false;
    Shift hSp = new Shift("hs", "hw", "2026-12-01", 960, 1320, 0); hSp.specialWork = true;
    PayCalculator.Result rHSp = PayCalculator.calculate(java.util.Arrays.asList(hwSp), java.util.Arrays.asList(hSp), decFrom, decTo);
    PayCalculator.Result rHSpNo5 = PayCalculator.calculate(java.util.Arrays.asList(hwSpNo5), java.util.Arrays.asList(hSp), decFrom, decTo);
    ok("v0.2.7 특근 시급제: 5인 이상 6.0h × 10,320원 × 0.5 = 30,960원 가산 · 5인 미만은 표시만(특근 일수 1, 수당 0원) · 편집 창 안내도 반영",
        rHSp.workplace("hw").specialWorkExtra == 30_960L && rHSp.workplace("hw").specialWorkFormula.equals("특근 6.0h × 10,320원 × 0.5")
            && rHSp.workplace("hw").gross == 92_880L
            && rHSpNo5.workplace("hw").specialWorkExtra == 0L && rHSpNo5.workplace("hw").specialWorkMinutes == 0 && rHSpNo5.specialWorkDays == 1
            && mainSrc.contains("특근 시간 × 통상시급 × 1.5를 특근수당으로 더하고, 시급제는 5인 이상일 때 0.5배 가산합니다."));

    // ---- [6] 저장·백업·지문: holidayPayMode 왕복·구버전 기본 legal·지문 변화·검증 경고
    PayData d27 = new PayData();
    d27.workplaces.add(ft.copy());
    String encLegal = PayStore.encode(d27, "2026-12-27T00:00:00+09:00");
    ok("v0.2.7 PayStore: holidayPayMode 'legal' 저장 · JSON 키 있고 왕복 legal", encLegal.contains("\"holidayPayMode\":\"legal\"")
        && PayStore.decode(encLegal).workplaces.get(0).holidayPayMode.equals("legal"));
    PayData d27e = d27.copy();
    d27e.workplaces.get(0).holidayPayMode = PayRules.HOLIDAY_EXTRA_15;
    String encExtra = PayStore.encode(d27e, "2026-12-27T00:00:00+09:00");
    ok("v0.2.7 PayStore: extra_15 저장·왕복 · backupSignature가 holidayPayMode만 바꿔도 달라진다 · copy가 값 유지",
        encExtra.contains("\"holidayPayMode\":\"extra_15\"") && PayStore.decode(encExtra).workplaces.get(0).holidayPayMode.equals("extra_15")
            && !PayStore.backupSignature(d27).equals(PayStore.backupSignature(d27e))
            && ftExtra.copy().holidayPayMode.equals("extra_15"));
    String oldNoMode = encLegal.replace(",\"holidayPayMode\":\"legal\"", "");
    ok("v0.2.7 구버전 백업(holidayPayMode 없음) → 법정 기준 legal · 모르는 값도 legal로 안전 · validator가 알 수 없는 값은 경고·보정",
        !oldNoMode.contains("holidayPayMode") && PayStore.decode(oldNoMode).workplaces.get(0).holidayPayMode.equals("legal")
            && PayStore.decode(encLegal.replace("\"holidayPayMode\":\"legal\"", "\"holidayPayMode\":\"weird\"")).workplaces.get(0).holidayPayMode.equals("legal")
            && BackupValidator.validate(encLegal.replace("\"holidayPayMode\":\"legal\"", "\"holidayPayMode\":\"weird\"")).holidayModeBad == 1);
    ok("v0.2.7 PayRules/Workplace/PayStore 소스: 공휴일 방식 상수·정리·라벨 · Workplace 필드·copy · PayStore encode/decode/특근 CSV·텍스트 행",
        prefsSrc.contains("public static final String HOLIDAY_LEGAL = \"legal\";") && prefsSrc.contains("public static final String HOLIDAY_EXTRA_15 = \"extra_15\";")
            && prefsSrc.contains("public static String normalizeHolidayPayMode(String raw)") && prefsSrc.contains("public static String holidayPayModeLabel(String mode)")
            && storeSrc.contains("\"holidayPayMode\", PayRules.normalizeHolidayPayMode(w.holidayPayMode)") && storeSrc.contains("Json.str(m, \"holidayPayMode\", PayRules.HOLIDAY_LEGAL)")
            && storeSrc.contains("row(sb, \"특근수당\", r.specialWorkExtra, r.specialWorkFormula);")
            && storeSrc.contains("line2(sb, \"특근수당\", r.specialWorkExtra, r.specialWorkFormula);"));

    // ---- [7] 전체 토글 truth-table — 야간·5인·휴게·휴가·결근·고정수당/식대·추가지급·세금·입금액
    Workplace noNight = ft.copy(); noNight.nightAllowance = false;
    PayCalculator.Result rNightOn = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(new Shift("n", "ft", "2026-12-01", 960, 1440, 0)), decFrom, decTo);
    PayCalculator.Result rNightOff = PayCalculator.calculate(java.util.Arrays.asList(noNight),
        java.util.Arrays.asList(new Shift("n", "ft", "2026-12-01", 960, 1440, 0)), decFrom, decTo);
    Workplace hwNight = new Workplace("hwn", "알바", 0, 10320); hwNight.fivePlus = true; hwNight.weeklyAllowance = false;
    Workplace hwNightOff = hwNight.copy(); hwNightOff.nightAllowance = false;
    PayCalculator.Result rHNightOn = PayCalculator.calculate(java.util.Arrays.asList(hwNight),
        java.util.Arrays.asList(new Shift("hn", "hwn", "2026-12-01", 1200, 1560, 0)), decFrom, decTo);
    PayCalculator.Result rHNightOff = PayCalculator.calculate(java.util.Arrays.asList(hwNightOff),
        java.util.Arrays.asList(new Shift("hn", "hwn", "2026-12-01", 1200, 1560, 0)), decFrom, decTo);
    ok("v0.2.7 nightAllowance ON/OFF: 월급제 16~24 야간 2h 9,091↔0 · 시급제 20~02 야간 4h 20,640↔0 · nightMinutes도 0으로",
        rNightOn.workplace("ft").nightExtra == 9_091L && rNightOff.workplace("ft").nightExtra == 0L && rNightOff.workplace("ft").nightMinutes == 0
            && rHNightOn.workplace("hwn").nightExtra == 20_640L && rHNightOff.workplace("hwn").nightExtra == 0L
            && rHNightOff.workplace("hwn").nightMinutes == 0 && rHNightOn.workplace("hwn").nightMinutes == 240);
    Workplace hw5 = new Workplace("h5", "알바", 0, 10320); hw5.fivePlus = true; hw5.weeklyAllowance = false;
    Workplace hwNo5 = hw5.copy(); hwNo5.fivePlus = false;
    PayCalculator.Result r5On = PayCalculator.calculate(java.util.Arrays.asList(hw5),
        java.util.Arrays.asList(new Shift("a", "h5", "2026-12-01", 540, 1080, 0)), decFrom, decTo); // 09:00~18:00 9h
    PayCalculator.Result r5Off = PayCalculator.calculate(java.util.Arrays.asList(hwNo5),
        java.util.Arrays.asList(new Shift("a", "h5", "2026-12-01", 540, 1080, 0)), decFrom, decTo);
    ok("v0.2.7 fivePlus ON/OFF(시급제 9h): 연장 1h 5,160원↔0원 · 휴일(12/25 9h) 51,600원↔0원 · 세전·실수령 차이 그대로",
        r5On.workplace("h5").overtimeExtra == 5_160L && r5Off.workplace("h5").overtimeExtra == 0L
            && r5On.workplace("h5").gross == 98_040L && r5Off.workplace("h5").gross == 92_880L
            && PayCalculator.calculate(java.util.Arrays.asList(hw5),
                java.util.Arrays.asList(new Shift("b", "h5", "2026-12-25", 540, 1080, 0)), decFrom, decTo).workplace("h5").holidayExtra == 51_600L
            && PayCalculator.calculate(java.util.Arrays.asList(hwNo5),
                java.util.Arrays.asList(new Shift("b", "h5", "2026-12-25", 540, 1080, 0)), decFrom, decTo).workplace("h5").holidayExtra == 0L);
    PayCalculator.Result rBrk0 = PayCalculator.calculate(java.util.Arrays.asList(hw5),
        java.util.Arrays.asList(new Shift("k0", "h5", "2026-12-01", 540, 1080, 0)), decFrom, decTo);
    PayCalculator.Result rBrk30 = PayCalculator.calculate(java.util.Arrays.asList(hw5),
        java.util.Arrays.asList(new Shift("k3", "h5", "2026-12-01", 540, 1080, 30)), decFrom, decTo);
    PayCalculator.Result rBrk60 = PayCalculator.calculate(java.util.Arrays.asList(hw5),
        java.util.Arrays.asList(new Shift("k6", "h5", "2026-12-01", 540, 1080, 60)), decFrom, decTo);
    RegularHours.Split brSp30 = RegularHours.split(840, 1320, 30, 960, 1320);
    ok("v0.2.7 breakMinutes 0/30/60: 시급제 9h → 근무 9h/8.5h/8h · 기본급 92,880/87,720/82,560 · 연장 5,160/2,580/0 · 월급제 14~22 휴게 30은 기본 시간에서 먼저 차감(기본 330·연장 120)",
        rBrk0.workplace("h5").minutes == 540 && rBrk30.workplace("h5").minutes == 510 && rBrk60.workplace("h5").minutes == 480
            && rBrk0.workplace("h5").basePay == 92_880L && rBrk30.workplace("h5").basePay == 87_720L && rBrk60.workplace("h5").basePay == 82_560L
            && rBrk0.workplace("h5").overtimeExtra == 5_160L && rBrk30.workplace("h5").overtimeExtra == 2_580L && rBrk60.workplace("h5").overtimeExtra == 0L
            && brSp30.regularMinutes == 330 && brSp30.overtimeMinutes == 120);
    Shift leaveAnnual = new Shift("la", "h5", "2026-12-01", 540, 1080, 60); leaveAnnual.leaveType = Shift.LEAVE_ANNUAL;
    Shift leaveHalf = new Shift("lh", "h5", "2026-12-02", 540, 1080, 60); leaveHalf.leaveType = Shift.LEAVE_HALF;
    Shift leaveUnpaid = new Shift("lu", "h5", "2026-12-03", 540, 1080, 60); leaveUnpaid.leaveType = Shift.LEAVE_UNPAID;
    PayCalculator.Result rLeave = PayCalculator.calculate(java.util.Arrays.asList(hwNo5),
        java.util.Arrays.asList(leaveAnnual, leaveHalf, leaveUnpaid), decFrom, decTo);
    Shift leaveAnnualFt = new Shift("laf", "ft", "2026-12-01", 960, 1320, 0); leaveAnnualFt.leaveType = Shift.LEAVE_ANNUAL;
    PayCalculator.Result rLeaveFt = PayCalculator.calculate(java.util.Arrays.asList(ft),
        java.util.Arrays.asList(leaveAnnualFt), decFrom, decTo);
    ok("v0.2.7 휴가 truth-table: 시급제 연차 8h=82,560원·반차 4h=41,280원·무급 0원(유급 합 123,840, 휴가 3일) · 월급제 연차는 기본급 1,900,000 그대로(차감 없음)",
        rLeave.workplace("h5").paidLeavePay == 123_840L && rLeave.workplace("h5").paidLeaveMinutes == 720
            && rLeave.workplace("h5").gross == 123_840L && rLeave.workplace("h5").basePay == 0L && rLeave.leaveDays == 3
            && rLeaveFt.workplace("ft").gross == 1_900_000L && rLeaveFt.workplace("ft").paidLeavePay == 0L
            && rLeaveFt.workplace("ft").paidLeaveMinutes == 480 && rLeaveFt.leaveDays == 1);
    LeaveEntry lvReg = new LeaveEntry("lv1", "ft", "2026-12-07", LeaveEntry.KIND_REGULAR);
    LeaveEntry lvExtra = new LeaveEntry("lv2", "ft", "2026-12-12", LeaveEntry.KIND_EXTRA);
    LeaveEntry lvAnn = new LeaveEntry("lv3", "ft", "2026-12-14", LeaveEntry.KIND_ANNUAL);
    LeaveEntry lvHalf = new LeaveEntry("lv4", "ft", "2026-12-15", LeaveEntry.KIND_HALF);
    List<LeaveEntry> lvList = java.util.Arrays.asList(lvReg, lvExtra, lvAnn, lvHalf);
    LeaveBalance.PaidLeave pl27 = LeaveBalance.paidLeaveForYear(ft, lvList, new ArrayList<Shift>(), 2026);
    ok("v0.2.7 정기·추가 휴무·유급 휴가 truth-table: 정기 1/6·추가 1일 · 잔여 연차 15−1−0.5=13.5일 · 달력 태그 휴무/추가휴무/연차/반차 · 휴무일 출근은 특근 자동 표시",
        LeaveBalance.regularOffUsed(lvList, "ft", 2026, 12) == 1 && LeaveBalance.extraOffUsed(lvList, "ft", 2026, 12) == 1
            && pl27.used == 1.5 && pl27.remaining() == 13.5 && LeaveBalance.hasOffEntry(lvList, "2026-12-07")
            && LeaveBalance.cellTags(java.util.Arrays.asList(lvReg)).equals("휴무")
            && LeaveBalance.cellTags(java.util.Arrays.asList(lvExtra)).equals("추가휴무")
            && LeaveBalance.cellTags(java.util.Arrays.asList(lvAnn)).equals("연차")
            && LeaveBalance.cellTags(java.util.Arrays.asList(lvHalf)).equals("반차")
            && mainSrc.contains("if (offDayAuto) s.specialWork = true;"));
    Workplace ftAbs = ft.copy(); ftAbs.absenceDeduct = 100_000L;
    Shift absShift = new Shift("ab1", "ft", "2026-12-01", 960, 1320, 0); absShift.absent = true;
    Shift workShift = new Shift("ab2", "ft", "2026-12-01", 960, 1320, 0);
    PayCalculator.Result rAbsOn = PayCalculator.calculate(java.util.Arrays.asList(ftAbs), java.util.Arrays.asList(absShift), decFrom, decTo);
    PayCalculator.Result rAbsOff = PayCalculator.calculate(java.util.Arrays.asList(ftAbs), java.util.Arrays.asList(workShift), decFrom, decTo);
    ok("v0.2.7 결근 ON/OFF: 결근 1일 × 100,000원 차감(세전 1,800,000) ↔ 정상 출근 1,900,000 · 특근·공휴일 수당 없음 · 결근 표시면 근무시간 0",
        rAbsOn.workplace("ft").absenceDeduct == 100_000L && rAbsOn.workplace("ft").gross == 1_800_000L
            && rAbsOn.workplace("ft").minutes == 0 && rAbsOn.absentCount == 1
            && rAbsOff.workplace("ft").absenceDeduct == 0L && rAbsOff.workplace("ft").gross == 1_900_000L);
    Workplace ftFixed = ft.copy(); ftFixed.fixedAllowance = 200_000L; ftFixed.fixedMealNonTax = 250_000L; ftFixed.taxMode = PayRules.TAX_FREELANCE;
    Workplace ftFixedNoMeal = ft.copy(); ftFixedNoMeal.taxMode = PayRules.TAX_FREELANCE;
    PayCalculator.Result rFixed = PayCalculator.calculate(java.util.Arrays.asList(ftFixed),
        java.util.Arrays.asList(new Shift("fx", "ft", "2026-12-01", 960, 1320, 0)), decFrom, decTo);
    PayCalculator.Result rFixedNoMeal = PayCalculator.calculate(java.util.Arrays.asList(ftFixedNoMeal),
        java.util.Arrays.asList(new Shift("fx", "ft", "2026-12-01", 960, 1320, 0)), decFrom, decTo);
    ok("v0.2.7 고정수당·비과세 식대·실제 식대: 고정수당 200,000 + 식대 250,000(비과세 200,000·과세 50,000) → 세전 2,350,000·과세 2,150,000·3.3% 공제 70,950·실수령 2,279,050 · 식대 없을 때보다 공제가 커진다",
        rFixed.workplace("ft").fixedAllowance == 200_000L && rFixed.workplace("ft").fixedMealNonTaxFree == 200_000L
            && rFixed.workplace("ft").fixedMealTaxable == 50_000L && rFixed.workplace("ft").gross == 2_350_000L
            && rFixed.taxable == 2_150_000L && rFixed.workplace("ft").deduction == 70_950L && rFixed.net == 2_279_050L
            && rFixed.workplace("ft").deduction > rFixedNoMeal.workplace("ft").deduction
            && rFixedNoMeal.workplace("ft").deduction == 62_700L);
    Workplace hwMeal = hwNo5.copy(); hwMeal.mealAllowance = 5_000L; hwMeal.taxMode = PayRules.TAX_FREELANCE;
    PayCalculator.Result rMeal = PayCalculator.calculate(java.util.Arrays.asList(hwMeal),
        java.util.Arrays.asList(new Shift("m1", "h5", "2026-12-01", 540, 1080, 60), new Shift("m2", "h5", "2026-12-02", 540, 1080, 60)),
        decFrom, decTo);
    ok("v0.2.7 식대·수당(출근일): 5,000원 × 2출근일 = 10,000원이 세전에 더해지고 비과세라 공제 대상에서 뺀다(과세 = 기본급 165,120)",
        rMeal.workplace("h5").mealAllowance == 10_000L && rMeal.workplace("h5").gross == 175_120L
            && rMeal.taxable == 165_120L && rMeal.workplace("h5").mealFormula.equals("식대 5,000원 × 2일"));
    PayAdjustment addTax = new PayAdjustment(); addTax.workplaceId = "ft"; addTax.month = "2026-12"; addTax.label = "상여금"; addTax.amount = 100_000L; addTax.taxable = true;
    PayAdjustment addFree = new PayAdjustment(); addFree.workplaceId = "ft"; addFree.month = "2026-12"; addFree.label = "교통비"; addFree.amount = 100_000L; addFree.taxable = false;
    PayAdjustment deductAdj = new PayAdjustment(); deductAdj.workplaceId = "ft"; deductAdj.month = "2026-12"; deductAdj.label = "가불"; deductAdj.amount = 100_000L; deductAdj.deduct = true; deductAdj.taxable = false;
    Workplace ftTax = ft.copy(); ftTax.taxMode = PayRules.TAX_FREELANCE;
    java.util.List<Shift> oneShift = java.util.Arrays.asList(new Shift("t1", "ft", "2026-12-01", 960, 1320, 0));
    PayCalculator.Result rTaxNone = PayCalculator.calculate(java.util.Arrays.asList(ft), oneShift, decFrom, decTo, null, null, "2026-12");
    PayCalculator.Result rTax33 = PayCalculator.calculate(java.util.Arrays.asList(ftTax), oneShift, decFrom, decTo, null, null, "2026-12");
    Workplace ftIns = ft.copy(); ftIns.taxMode = PayRules.TAX_INSURANCE;
    PayCalculator.Result rIns = PayCalculator.calculate(java.util.Arrays.asList(ftIns), oneShift, decFrom, decTo, null, null, "2026-12");
    ok("v0.2.7 taxMode 없음/3.3%/4대보험: 공제 0 ↔ 62,700 ↔ (연금 90,250+건강 68,300+장기요양 8,970+고용 17,100=184,620) · 실수령이 각각 달라진다",
        rTaxNone.deduction == 0L && rTaxNone.net == 1_900_000L && rTax33.deduction == 62_700L && rTax33.net == 1_837_300L
            && rIns.deductions.pension == 90_250L && rIns.deductions.health == 68_300L && rIns.deductions.longTermCare == 8_970L
            && rIns.deductions.employment == 17_100L && rIns.deduction == 184_620L && rIns.net == 1_715_380L);
    PayCalculator.Result rAddTax = PayCalculator.calculate(java.util.Arrays.asList(ftTax), oneShift, decFrom, decTo, null, java.util.Arrays.asList(addTax), "2026-12");
    PayCalculator.Result rAddFree = PayCalculator.calculate(java.util.Arrays.asList(ftTax), oneShift, decFrom, decTo, null, java.util.Arrays.asList(addFree), "2026-12");
    PayCalculator.Result rDeduct = PayCalculator.calculate(java.util.Arrays.asList(ftTax), oneShift, decFrom, decTo, null, java.util.Arrays.asList(deductAdj), "2026-12");
    ok("v0.2.7 PayAdjustment: 과세 추가 100,000 → 세전 2,000,000·과세 2,000,000·공제 66,000·실수령 1,934,000 · 비과세 추가 → 과세 1,900,000·공제 62,700·실수령 1,937,300 · 차감 100,000 → 공제 62,700 그대로·실수령 1,737,300 · 명세서에 항목명",
        rAddTax.gross == 2_000_000L && rAddTax.taxable == 2_000_000L && rAddTax.deduction == 66_000L && rAddTax.net == 1_934_000L
            && rAddFree.gross == 2_000_000L && rAddFree.taxable == 1_900_000L && rAddFree.deduction == 62_700L && rAddFree.net == 1_937_300L
            && rDeduct.gross == 1_900_000L && rDeduct.deduction == 62_700L && rDeduct.net == 1_737_300L
            && Payslip.text(2026, 12, rAddTax).contains("추가 지급 100,000원")
            && Payslip.text(2026, 12, rDeduct).contains("추가 차감 (가불 등) 100,000원"));
    Payslip.ActualDeposit dep27 = new Payslip.ActualDeposit("2026-12", 1_837_300L);
    PayData dDep = new PayData(); dDep.workplaces.add(ft.copy()); dDep.deposits.add(dep27);
    PayData dDepDec = PayStore.decode(PayStore.encode(dDep, "2026-12-27T00:00:00+09:00"));
    ok("v0.2.7 실제 입금액: 예상 1,837,300과 같으면 '일치 (0원)', 50,000 적으면 '덜 들어옴 (-50,000원)', 많으면 '더 들어옴 (+50,000원)' · JSON 왕복 유지",
        Payslip.deltaLabel(rTax33.net, dep27.amount).equals("일치 (0원)") && Payslip.deltaLabel(rTax33.net, 1_787_300L).equals("덜 들어옴 (-50,000원)")
            && Payslip.deltaLabel(rTax33.net, 1_887_300L).equals("더 들어옴 (+50,000원)") && Payslip.deltaTone(rTax33.net, 1_837_300L) == 1
            && dDepDec.deposit("2026-12") != null && dDepDec.deposit("2026-12").amount == 1_837_300L);

    // ---- [8] 버전·절대 규칙
    ok("v0.2.7 버전: versionCode 32 / versionName 0.3.2 / USER_AGENT PayCal/0.3.0 · AppFacts 요약(공휴일 급여·특근 수당) · 권한 2개 그대로 · 단색 배경·불투명 다이얼로그·아이콘 5종·플랫폼 피커 0건",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppFacts.versionLabel("0.3.2").equals("v0.3.2") && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("공휴일 급여") && AppFacts.featureSummary().contains("특근 수당")
            && countOccurrences(manifest, "<uses-permission ") == 2 && manifest.contains("android.permission.INTERNET")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.2.7 CHANGELOG·docs/releases/v0.2.7.md(versionCode 27·PayCal-0.2.7.apk·특근·holidayPayMode·SettingsGroups·실기기 미검증) · 절대 규칙 유지",
        read("CHANGELOG.md").contains("## v0.2.7") && read("docs/releases/v0.2.7.md").contains("versionCode 27")
            && read("docs/releases/v0.2.7.md").contains("PayCal-0.2.7.apk") && read("docs/releases/v0.2.7.md").contains("holidayPayMode")
            && read("docs/releases/v0.2.7.md").contains("SettingsGroups") && read("docs/releases/v0.2.7.md").contains("실기기 미검증")
            && read("docs/releases/v0.2.7.md").contains("특근수당"));
  }



  /**
   * v0.3.0 — 버튼·업데이트 팝업 글자 크기 감사(동작 버튼 40dp·14sp, 다이얼로그 제목 17sp·본문 14sp·여백 20dp),
   * Gemini 키 정규화 헤더·이모지 절단·설정 업데이트 문구·백업 검증(leaves/deposits)·입금액 상한·ScanProvider 열 정리.
   */
  private static void v028Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String viewsSrc = read("src/dev/warage/paycal/Views.java");
    String manifest = read("AndroidManifest.xml");
    String validatorSrc = read("src/dev/warage/paycal/BackupValidator.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String scanProviderSrc = read("src/dev/warage/paycal/ScanProvider.java");
    String updateCenterSrc = read("src/dev/warage/paycal/UpdateCenter.java");

    // ---- [1] 글자·버튼 예산(순수 Java 상수)
    ok("v0.2.8 DialogLayout 글자·버튼 예산: 제목 17sp · 본문 14sp · 버튼 14sp · 여백 20dp · 버튼 높이 40dp(여백 16/8·간격 8dp) · compact 34dp · 칩 38dp",
        DialogLayout.TITLE_SP == 17 && DialogLayout.BODY_SP == 14 && DialogLayout.BUTTON_SP == 14
            && DialogLayout.PADDING_DP == 20 && DialogLayout.BUTTON_HEIGHT_DP == 40
            && DialogLayout.BUTTON_PAD_H_DP == 16 && DialogLayout.BUTTON_PAD_V_DP == 8 && DialogLayout.BUTTON_GAP_DP == 8
            && DialogLayout.COMPACT_BUTTON_HEIGHT_DP == 34 && DialogLayout.CHIP_HEIGHT_DP == 38);
    ok("v0.2.8 글자·높이 예산 판정: 버튼 15sp 거부·14/13sp 허용 · 제목 20sp 거부·17/16sp 허용 · 본문 15sp 거부·14/13sp 허용 · 버튼 높이 50·41·33dp 거부, 40·34dp 허용",
        !DialogLayout.fitsButtonText(15f) && DialogLayout.fitsButtonText(14f) && DialogLayout.fitsButtonText(13f)
            && !DialogLayout.fitsDialogTitle(20f) && DialogLayout.fitsDialogTitle(17f) && DialogLayout.fitsDialogTitle(16f)
            && !DialogLayout.fitsDialogBody(15f) && DialogLayout.fitsDialogBody(14f) && DialogLayout.fitsDialogBody(13f)
            && !DialogLayout.fitsButtonHeight(50) && !DialogLayout.fitsButtonHeight(41) && DialogLayout.fitsButtonHeight(40)
            && DialogLayout.fitsButtonHeight(34) && !DialogLayout.fitsButtonHeight(33));
    ok("v0.2.8 다이얼로그 높이 예산(360×640dp 휴대폰): 상한 85%=544dp · 스크롤 밖 177dp → 스크롤 367dp(요약 예산은 v0.3.0부터 화면·글꼴 배율로 계산, 휴대폰 320자·태블릿 480자)",
        DialogLayout.boxHeightPx(640, 1f) == 544 && DialogLayout.scrollMaxPx(544, 177, 72) == 367
            && DialogLayout.visibleScrollPx(UpdatePopup.PHONE_SUMMARY_CHARS, 367) == UpdatePopup.PHONE_SUMMARY_CHARS
            && UpdatePopup.SUMMARY_CHARS == UpdatePopup.PHONE_SUMMARY_CHARS
            && UpdatePopup.PHONE_SUMMARY_CHARS == 320 && UpdatePopup.TABLET_SUMMARY_CHARS == 480);
    ok("v0.2.8 다이얼로그 높이 예산(960×540dp 가로 태블릿): 상한 459dp · 스크롤 밖 129dp → 스크롤 330dp",
        DialogLayout.boxHeightPx(540, 1f) == 459 && DialogLayout.scrollMaxPx(459, 129, 72) == 330
            && DialogLayout.visibleScrollPx(UpdatePopup.TABLET_SUMMARY_CHARS, 330) == 330);

    // ---- [2] 소스 계약: 버튼·다이얼로그 타이포그래피
    ok("v0.2.8 Views: BODY 15→14sp · styledButton 14sp·40dp·16/8dp 여백·8dp 간격·includeFontPadding false — 50dp·15sp 없음",
        viewsSrc.contains("static final int DISPLAY = 26, TITLE = 20, HEADING = 17, BODY = 14, CAPTION = 13, LABEL = 12;")
            && viewsSrc.contains("textSize(b, DialogLayout.BUTTON_SP, FontScale.CONTROL_MAX);")
            && viewsSrc.contains("b.setMinHeight(dp(c, DialogLayout.BUTTON_HEIGHT_DP));")
            && viewsSrc.contains("b.setMinimumHeight(dp(c, DialogLayout.BUTTON_HEIGHT_DP));")
            && viewsSrc.contains("b.setPadding(dp(c, DialogLayout.BUTTON_PAD_H_DP), dp(c, DialogLayout.BUTTON_PAD_V_DP),")
            && viewsSrc.contains("p.setMargins(0, dp(c, gap), dp(c, DialogLayout.BUTTON_GAP_DP), dp(c, gap));")
            && viewsSrc.contains("p.setMargins(0, dp(c, gap), 0, dp(c, gap));")
            && viewsSrc.contains("b.setIncludeFontPadding(false);")
            && !viewsSrc.contains("dp(c, 50)"));
    int glassAt = mainSrc.indexOf("private void showGlassDialog(String title, String message");
    int glassEnd = glassAt < 0 ? -1 : mainSrc.indexOf("\n  /** 반환값이 true면", glassAt);
    String glassFn = glassAt < 0 || glassEnd < 0 ? "" : mainSrc.substring(glassAt, glassEnd);
    ok("v0.2.8 업데이트 팝업(showGlassDialog): 여백 20dp·제목 17sp·본문 14sp(글꼴 배율 상한 헬퍼) · 기존 FormDialogBox+CappedScrollView·본문 색·minHeight 20dp 유지 · 28dp/20sp 없음",
        glassFn.contains("int pad = dp(DialogLayout.PADDING_DP);") && glassFn.contains("Views.dialogText(t, DialogLayout.TITLE_SP);")
            && glassFn.contains("Views.dialogText(m, DialogLayout.BODY_SP);") && glassFn.contains("m.setLineSpacing(0f, 1.18f);")
            && glassFn.contains("m.setMinHeight(dp(20));") && !glassFn.contains("dp(28)") && !glassFn.contains("Views.TITLE"));
    ok("v0.2.8 모든 입력·피커 다이얼로그 여백 20dp·제목 17sp: showFormDialog·pickerShell·openMonthPicker·showDayDialog · 날짜 선택 제목도 17sp",
        mainSrc.contains("private Dialog pickerShell(String title, View content, final Runnable onConfirm)")
            && mainSrc.contains("private void openMonthPicker()") && mainSrc.contains("private void showDayDialog(final LocalDate date)")
            && countOccurrences(mainSrc, "Views.dialogText(t, DialogLayout.TITLE_SP);") >= 4
            && countOccurrences(mainSrc, "int pad = dp(DialogLayout.PADDING_DP);\n    box.setPadding(pad, pad, pad, pad);") >= 5
            && countOccurrences(mainSrc, "Views.dialogText(t, DialogLayout.TITLE_SP);") == 4
            && !mainSrc.contains("int pad = dp(24)") && !mainSrc.contains("int pad = dp(28)")
            && mainSrc.contains("Views.dialogText(title, DialogLayout.TITLE_SP);"));
    ok("v0.2.8 버튼·입력칸 글자: 입력칸·피커 필드 14sp · 선택 칩 14sp/38dp/12·6dp · 설정 묶음 제목 14sp · compactActionButton 13sp/34dp 유지",
        mainSrc.contains("Views.controlText(e, DialogLayout.BODY_SP);") && mainSrc.contains("Views.controlText(b, DialogLayout.BODY_SP);")
            && mainSrc.contains("t.setPadding(dp(12), dp(6), dp(12), dp(6));")
            && mainSrc.contains("t.setMinHeight(dp(DialogLayout.CHIP_HEIGHT_DP));")
            && mainSrc.contains("TextView tv = new TextView(this);\n    tv.setText(title);\n    Views.pageText(tv, Views.BODY);")
            && mainSrc.contains("Views.controlText(b, 13);") && mainSrc.contains("b.setMinHeight(dp(34));"));
    ok("v0.2.8 날짜 피커 [오늘] 버튼: 꽉 찬 가로(weight 1) 대신 WRAP_CONTENT 가운데 · 업데이트 팝업 요약은 v0.3.0부터 화면·글꼴 배율로 계산(UpdatePopup.summaryChars)",
        mainSrc.contains("quick.setGravity(Gravity.CENTER);")
            && mainSrc.contains("quick.addView(todayBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));")
            && !mainSrc.contains("quick.addView(todayBtn, new LinearLayout.LayoutParams(0, -2, 1f));")
            && mainSrc.contains("AppUpdater.summarizeBody(release.body, summaryChars)")
            && mainSrc.contains("int summaryChars = UpdatePopup.summaryChars("));
    ok("v0.2.8 근무지 편집: 기본 출퇴근 시간 사용 OFF 때 제목·시각 줄도 숨김(빈 라벨 방지) · 근무 편집 월급제 안내는 시급 0원 대신 월 기본급·통상시급",
        mainSrc.contains("final View regTitle = salarySection.getChildAt(salarySection.getChildCount() - 1);")
            && mainSrc.contains("regTitle.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);")
            && mainSrc.contains("regRow.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);")
            && mainSrc.contains("if (cw.isSalaried()) {")
            && mainSrc.contains("long ordinary = PayCalculator.effectiveHourlyWage(cw);")
            && mainSrc.contains("wageHint.setText(\"월급제 · 기본급 \" + PayRules.won(cw.baseSalary) + \"원\""));

    // ---- [3] 로직·보안 수정
    String withNoise = "\uFEFF  abcdefgh12\u200B \n";
    ok("v0.2.8 GeminiOcr.redact: BOM·제로폭 문자가 섞인 키와 정규화된 키 모두 가림",
        GeminiOcr.redact("leak abcdefgh12 end", withNoise).equals("leak " + GeminiOcr.MASK + " end")
            && !GeminiOcr.redact("leak abcdefgh12 end", withNoise).contains("abcdefgh12")
            && geminiSrc.contains("String norm = normalizeKey(key);")
            && geminiSrc.contains("out.replace(norm, MASK)"));
    String b64 = "QUJDREVGRw==";
    try (MiniPostHttp http = new MiniPostHttp()) {
      http.responseBody = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"시급: 10,320원\"}]}}]}";
      String cleanKey = "local-test-key-00009999";
      GeminiOcr.Result r = GeminiOcr.recognizeAt(http.url("/v1beta/models/x:generateContent"),
          "\uFEFF  " + cleanKey + "\u200B\n", b64, "image/jpeg");
      ok("v0.2.8 GeminiOcr.recognizeAt: BOM·제로폭 문자가 섞여 들어온 키도 정규화해 x-goog-api-key 헤더에 보낸다(예전에는 원문 그대로 보내 401)",
          r.ok && cleanKey.equals(http.keyHeader) && !http.keyHeader.contains("\uFEFF") && !http.keyHeader.contains("\u200B")
              && geminiSrc.contains("String normalized = normalizeKey(apiKey);"));
    } catch (IOException e) {
      ok("v0.2.8 GeminiOcr.recognizeAt 키 정규화 헤더", false);
    }
    String cutBody = "12345678😀tail";
    String cut = AppUpdater.summarizeBody(cutBody, 10);
    ok("v0.2.8 AppUpdater.summarizeBody: 이모지(서로게이트 쌍) 경계에서 반쪽을 자르지 않고 '…'로 마무리 · 과도한 공백 정리",
        !hasLoneSurrogate(cut) && cut.endsWith("…") && cut.startsWith("12345678")
            && AppUpdater.summarizeBody("a    b\t\tc", 100).equals("a b c")
            && AppUpdater.summarizeBody("첫 줄\n- 둘째 줄", 100).equals("첫 줄\n• 둘째 줄"));
    String emojiMsg = repeat("a", 158) + "😀tail";
    GeminiOcr.Result emojiErr = GeminiOcr.parseResponse(400, "{\"error\":{\"message\":\"" + emojiMsg + "\"}}");
    ok("v0.2.8 GeminiOcr.parseResponse 오류 설명(160자 절단)도 이모지 반쪽을 자르지 않는다",
        !hasLoneSurrogate(emojiErr.error) && emojiErr.error.contains("…"));
    ok("v0.2.8 SettingsGroups.updateSubtitle: 버전 비교 사용 — 현재가 더 높으면(0.2.8 > 0.2.7) '최신' · 프리릴리스(0.2.8-beta)도 '최신' · 새 버전(0.3.0)만 '새 버전'",
        SettingsGroups.updateSubtitle("0.2.8", "0.2.7").equals("v0.2.8 · 최신")
            && SettingsGroups.updateSubtitle("0.2.8", "0.2.8-beta").equals("v0.2.8 · 최신")
            && SettingsGroups.updateSubtitle("0.2.8", "0.3.0").equals("v0.2.8 · 새 버전 v0.3.0")
            && SettingsGroups.updateSubtitle("v0.2.8", "v0.3.0").equals("v0.2.8 · 새 버전 v0.3.0"));
    ok("v0.2.8 Payslip.ActualDeposit: 금액을 백업 상한(PayStore.MAX_ADJUSTMENT_AMOUNT=100,000,000)으로 바로 맞춤 · 음수 0 · 월 정규화 유지",
        new Payslip.ActualDeposit("2026-12", 999_999_999_999L).amount == PayStore.MAX_ADJUSTMENT_AMOUNT
            && new Payslip.ActualDeposit("2026-12", -5L).amount == 0L
            && new Payslip.ActualDeposit("2026.12", 1000L).month.equals("2026-12"));
    ok("v0.2.8 LeaveEntry.isKnownKind: 6종만 true · null/빈 값/모르는 값 false · normalizeKind는 그대로 정기 휴무",
        LeaveEntry.isKnownKind(LeaveEntry.KIND_REGULAR) && LeaveEntry.isKnownKind(LeaveEntry.KIND_EXTRA)
            && LeaveEntry.isKnownKind(LeaveEntry.KIND_ANNUAL) && LeaveEntry.isKnownKind(LeaveEntry.KIND_HALF)
            && LeaveEntry.isKnownKind(LeaveEntry.KIND_OTHER) && LeaveEntry.isKnownKind(LeaveEntry.KIND_UNPAID)
            && !LeaveEntry.isKnownKind(null) && !LeaveEntry.isKnownKind("") && !LeaveEntry.isKnownKind("bogus")
            && LeaveEntry.normalizeKind("bogus").equals(LeaveEntry.KIND_REGULAR));

    // ---- [4] BackupValidator: leaves·deposits 배열도 검사
    ok("v0.2.8 BackupValidator: leaves/deposits가 배열이 아니면 거부",
        !BackupValidator.validate("{\"schema\":\"paycal.v1\",\"leaves\":{}}").ok
            && BackupValidator.validate("{\"schema\":\"paycal.v1\",\"leaves\":{}}").errorText().contains("배열이 아닙니다")
            && !BackupValidator.validate("{\"schema\":\"paycal.v1\",\"deposits\":\"x\"}").ok
            && BackupValidator.validate("{\"schema\":\"paycal.v1\",\"deposits\":\"x\"}").errorText().contains("배열이 아닙니다"));
    String messyLD = "{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카페\",\"hourlyWage\":10320}],"
        + "\"shifts\":[],\"templates\":[],"
        + "\"leaves\":[5,"
        + "{\"id\":\"lv1\",\"workplaceId\":\"w1\",\"date\":\"2026-12-07\",\"kind\":\"bogus\"},"
        + "{\"id\":\"lv1\",\"workplaceId\":\"nope\",\"date\":\"2026-13-40\",\"kind\":\"annual\"},"
        + "{\"id\":\"lv1\",\"workplaceId\":\"nope\",\"date\":\"2026-12-08\",\"kind\":\"annual\",\"reason\":\"a\\u0000b\"}],"
        + "\"deposits\":[7,{\"month\":\"2026-13\",\"amount\":1},"
        + "{\"month\":\"2026-12\",\"amount\":999999999999},"
        + "{\"month\":\"2026-12\",\"amount\":1000}]}";
    BackupValidator.Result vLD = BackupValidator.validate(messyLD);
    ok("v0.2.8 BackupValidator leaves/deposits 요약: 비객체 2개·날짜 잘못된 휴가 1건·알 수 없는 종류·없는 근무지·귀속 월 잘못된 입금액 1건·중복 입금액 1건·금액 상한 보정",
        vLD.ok && vLD.leaveCount == 2 && vLD.droppedLeaves == 1 && vLD.droppedItems == 2 && vLD.renamedIds == 1
            && vLD.depositCount == 1 && vLD.droppedDeposits == 1 && vLD.duplicateDeposits == 1 && vLD.clampedNumbers == 1
            && vLD.cleanedChars == 1 && vLD.unknownWorkplaceRefs == 0
            && vLD.warningText().contains("leaves 항목 중 1개가 객체가 아니라서")
            && vLD.warningText().contains("날짜(yyyy-MM-dd)가 없거나 잘못된 휴무·휴가 1건")
            && vLD.warningText().contains("알 수 없는 휴무·휴가 종류(kind) 1건")
            && vLD.warningText().contains("등록되지 않은 근무지를 가리키는 휴무·휴가 1건")
            && vLD.warningText().contains("같은 id의 휴무·휴가가 1건")
            && vLD.warningText().contains("귀속 월(yyyy-MM)이 없거나 잘못된 입금액 1건")
            && vLD.warningText().contains("같은 달의 입금액이 1번")
            && vLD.warningText().contains("실제 입금액 1건")
            && vLD.summaryText().contains("날짜가 잘못된 휴무·휴가 1건")
            && vLD.summaryText().contains("귀속 월이 잘못된 입금액 1건")
            && vLD.summaryText().contains("입금액 1건")
            && vLD.summaryText().contains("같은 달 중복 입금액 1건")
            && vLD.data.leaves.size() == 2 && vLD.data.leaves.get(0).kind.equals(LeaveEntry.KIND_REGULAR)
            && vLD.data.deposit("2026-12").amount == PayStore.MAX_ADJUSTMENT_AMOUNT
            && validatorSrc.contains("int badL = 0, dupL = 0, leaveBadDate = 0, leaveKindBad = 0, unknownLeaveWorkplace = 0;")
            && validatorSrc.contains("int badD = 0, depositMonthBad = 0, depositAmountOut = 0, dupDeposit = 0;"));
    PayData dClean28 = new PayData();
    dClean28.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    dClean28.templates.add(new ShiftTemplate("tpl1", "오픈", "w1", 540, 900, 0));
    dClean28.leaves.add(new LeaveEntry("lv1", "w1", "2026-12-07", LeaveEntry.KIND_REGULAR));
    dClean28.leaves.add(new LeaveEntry("lv2", "w1", "2026-12-08", LeaveEntry.KIND_ANNUAL));
    dClean28.deposits.add(new Payslip.ActualDeposit("2026-12", 1_000_000L));
    BackupValidator.Result vClean28 = BackupValidator.validate(PayStore.encode(dClean28, "2026-12-27T00:00:00+09:00"));
    ok("v0.2.8 정상 leaves 2건·입금액 1건 백업은 경고 0·droppedLeaves/droppedDeposits 0·요약에 '휴무·휴가 2건 · 입금액 1건'",
        vClean28.ok && vClean28.warnings.isEmpty() && vClean28.leaveCount == 2 && vClean28.depositCount == 1
            && vClean28.droppedLeaves == 0 && vClean28.droppedDeposits == 0 && vClean28.duplicateDeposits == 0
            && vClean28.summaryText().contains("휴무·휴가 2건 · 입금액 1건"));
    ok("v0.2.8 ScanProvider.query도 sanitizeProjection 사용 · UpdateCenter 예기치 않은 오류도 KEY_LAST_OK=false·KEY_LAST_CHECK 기록",
        scanProviderSrc.contains("String[] cols = AppUpdater.sanitizeProjection(projection);")
            && updateCenterSrc.contains("// v0.2.8: CheckResult로 돌아오지 않는 예기치 않은 오류도 실패로 기록해야 다음 실행이")
            && updateCenterSrc.contains(".putBoolean(KEY_LAST_OK, false)\n                    .putString(KEY_LAST_ERROR, error)"));

    // ---- [5] 버전·문서
    ok("v0.2.8 버전: versionCode 32 / versionName 0.3.2 / USER_AGENT PayCal/0.3.0 · AppFacts 요약(버튼 40dp·팝업 글자 17/14sp·글꼴 배율 상한) · 권한 2개·단색 배경·불투명 다이얼로그·5종 아이콘 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("버튼 40dp") && AppFacts.featureSummary().contains("팝업 글자 17/14sp")
            && AppFacts.featureSummary().contains("글꼴 배율 상한")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.2.8 CHANGELOG·docs/releases/v0.2.8.md·docs/SOURCES.md 25절·README.md v0.2.8 절·6개 언어 README(v0.3.0·versionCode 32·PayCal-0.3.2.apk·docs/releases/v0.3.2.md·releases/latest) · 절대 규칙 유지",
        read("CHANGELOG.md").contains("## v0.2.8")
            && read("docs/releases/v0.2.8.md").contains("versionCode 28")
            && read("docs/releases/v0.2.8.md").contains("PayCal-0.2.8.apk")
            && read("docs/releases/v0.2.8.md").contains("DialogLayout.TITLE_SP")
            && read("docs/releases/v0.2.8.md").contains("실기기 미검증")
            && read("docs/SOURCES.md").contains("## 25. ")
            && read("README.md").contains("## v0.2.8 새 기능")
            && allReadmes028());
  }

  /**
   * v0.2.9 — 시스템 글꼴 배율 상한(다이얼로그 1.25×·버튼/칩/달력/입력칸 1.2×·페이지 1.25×), 가로 태블릿 동작 버튼 줄
   * 420dp 상한, 달력 칸 세로 예산(6 화면 × 4 글꼴 배율 매트릭스), 화면·글꼴 맞춤 업데이트 요약과 마크다운 표/수평선 제거,
   * 심층 로직·보안 감사(기본 시간 캐스트 넘침·Long.MIN_VALUE·야간 가산 끄기·잘못된 월/시각·리다이렉트 스킴·IME·회전·입금액 상한).
   */
  private static void v029Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String viewsSrc = read("src/dev/warage/paycal/Views.java");
    String manifest = read("AndroidManifest.xml");
    String storeSrc = read("src/dev/warage/paycal/PayStore.java");

    // ---- [1] FontScale 상한(순수 Java)
    ok("v0.2.9 FontScale 상한: 1.0×는 그대로 · 1.3/1.5/2.0×는 다이얼로그 1.25×·버튼/달력 1.2×로 자름 · 0.85×는 1.0× · NaN/0 이하 1.0× · 잘못된 상한은 1.25×",
        FontScale.clamped(1.0f, FontScale.DIALOG_MAX) == 1.0f && FontScale.clamped(1.3f, FontScale.DIALOG_MAX) == 1.25f
            && FontScale.clamped(1.5f, FontScale.DIALOG_MAX) == 1.25f && FontScale.clamped(2.0f, FontScale.DIALOG_MAX) == 1.25f
            && FontScale.clamped(1.3f, FontScale.CONTROL_MAX) == 1.2f && FontScale.clamped(2.0f, FontScale.CONTROL_MAX) == 1.2f
            && FontScale.clamped(1.0f, FontScale.CONTROL_MAX) == 1.0f && FontScale.clamped(0.85f, FontScale.DIALOG_MAX) == 1.0f
            && FontScale.clamped(Float.NaN, FontScale.DIALOG_MAX) == 1.0f && FontScale.clamped(-3f, FontScale.PAGE_MAX) == 1.0f
            && FontScale.clamped(2.0f, 0.5f) == 1.25f && FontScale.clamped(2.0f, Float.NaN) == 1.25f
            && FontScale.DIALOG_MAX == 1.25f && FontScale.CONTROL_MAX == 1.2f && FontScale.PAGE_MAX == 1.25f
            && FontScale.MIN_SCALE == 1.0f);
    ok("v0.2.9 FontScale.px: 17sp×2.0×→21.25px(밀도 1, 1.25× 상한) · 14sp 버튼×2.0×→16.8px(1.2× 상한) · 밀도 3배 63.75/50.4px · 밀도 0은 1.0 · sp 0 이하 0 · effectiveSp 14×1.5×=17.5sp · wasClamped",
        Math.abs(FontScale.px(17f, 1f, 2.0f, FontScale.DIALOG_MAX) - 21.25f) < 0.001f
            && Math.abs(FontScale.px(14f, 1f, 2.0f, FontScale.CONTROL_MAX) - 16.8f) < 0.001f
            && Math.abs(FontScale.px(17f, 3f, 2.0f, FontScale.DIALOG_MAX) - 63.75f) < 0.001f
            && Math.abs(FontScale.px(14f, 3f, 2.0f, FontScale.CONTROL_MAX) - 50.4f) < 0.001f
            && FontScale.px(14f, 0f, 1f, FontScale.DIALOG_MAX) == 14f
            && FontScale.px(0f, 3f, 1f, FontScale.DIALOG_MAX) == 0f
            && FontScale.px(-4f, 3f, 1f, FontScale.DIALOG_MAX) == 0f
            && Math.abs(FontScale.effectiveSp(14f, 1.5f, FontScale.DIALOG_MAX) - 17.5f) < 0.001f
            && FontScale.wasClamped(1.3f, FontScale.DIALOG_MAX) && FontScale.wasClamped(2.0f, FontScale.CONTROL_MAX)
            && !FontScale.wasClamped(1.0f, FontScale.DIALOG_MAX) && !FontScale.wasClamped(0.8f, FontScale.DIALOG_MAX));

    // ---- [2] COMPLEX_UNIT_PX 헬퍼 소스 계약
    ok("v0.2.9 Views.textSize는 TypedValue.COMPLEX_UNIT_PX + FontScale.px + fontScale(c)로 상한 적용 · dialogText 1.25×·controlText 1.2×·pageText 1.25× · clampedContext(createConfigurationContext)",
        viewsSrc.contains("t.setTextSize(TypedValue.COMPLEX_UNIT_PX, FontScale.px(sp, density, fontScale(c), maxScale));")
            && viewsSrc.contains("static void dialogText(TextView t, float sp)") && viewsSrc.contains("textSize(t, sp, FontScale.DIALOG_MAX);")
            && viewsSrc.contains("static void controlText(TextView t, float sp)") && viewsSrc.contains("textSize(t, sp, FontScale.CONTROL_MAX);")
            && viewsSrc.contains("static void pageText(TextView t, float sp)") && viewsSrc.contains("textSize(t, sp, FontScale.PAGE_MAX);")
            && viewsSrc.contains("static Context clampedContext(Context base, float maxScale)")
            && viewsSrc.contains("base.createConfigurationContext(cfg)"));
    ok("v0.2.9 TextView.setTextSize 호출은 Views.textSize 한 곳뿐 — Views 직접 sp 호출 1건 · MainActivity 직접 setTextSize 0건 · 다이얼로그/입력칸/페이지 헬퍼 사용",
        countOccurrences(viewsSrc, ".setTextSize(") == 1 && !mainSrc.contains(".setTextSize(")
            && mainSrc.contains("Views.dialogText(t, DialogLayout.TITLE_SP);")
            && mainSrc.contains("Views.controlText(e, DialogLayout.BODY_SP);")
            && mainSrc.contains("Views.pageText(tv, Views.BODY);")
            && mainSrc.contains("new NumberPicker(Views.clampedContext(this, FontScale.CONTROL_MAX))"));

    // ---- [3] 가로 태블릿 동작 버튼 줄 420dp 상한
    ok("v0.2.9 actionRowWidthDp: 좁은 화면(360·412·480dp)은 카드 내용 폭 그대로 · 넓은 화면(600·800·960·1280dp)은 420dp 상한(960dp 카드 864dp → 420dp)",
        NarrowLayout.ACTION_ROW_MAX_DP == 420
            && NarrowLayout.actionRowWidthDp(360) == NarrowLayout.cardContentWidthDp(360)
            && NarrowLayout.actionRowWidthDp(412) == NarrowLayout.cardContentWidthDp(412)
            && NarrowLayout.actionRowWidthDp(480) == NarrowLayout.cardContentWidthDp(480)
            && NarrowLayout.actionRowWidthDp(600) == 420f && NarrowLayout.actionRowWidthDp(800) == 420f
            && NarrowLayout.actionRowWidthDp(960) == 420f && NarrowLayout.actionRowWidthDp(1280) == 420f
            && NarrowLayout.cardContentWidthDp(960) > 800f);
    ok("v0.2.9 Views.actions: 넓은 화면은 actionRowWidthDp 폭 + Gravity.END 오른쪽 정렬 · 좁은 화면은 -1 전체 폭",
        viewsSrc.contains("int screenWidthDp = c.getResources().getConfiguration().screenWidthDp;")
            && viewsSrc.contains("dp(c, (int) NarrowLayout.actionRowWidthDp(screenWidthDp)), -2);")
            && viewsSrc.contains("p.gravity = Gravity.END;"));

    // ---- [4] 달력 칸 세로 예산: 6 화면 × 4 글꼴 배율 매트릭스
    int[][] screens = {{360, 640}, {412, 915}, {800, 480}, {960, 540}, {800, 1280}, {1280, 800}};
    float[] scales = {1.0f, 1.3f, 1.5f, 2.0f};
    int combos = 0;
    boolean matrixOk = true;
    for (int[] sc : screens) {
      for (float fs : scales) {
        int expectedScale = Math.round(FontScale.clamped(fs, FontScale.CONTROL_MAX) * 100f);
        for (int wr = 5; wr <= 6; wr++) {
          for (int h = 0; h < 2; h++) {
            for (int t = 0; t < 2; t++) {
              for (int cnt = 0; cnt <= 5; cnt++) {
                combos++;
                NarrowLayout.CalendarCellFit f = NarrowLayout.calendarCellFit(sc[0], sc[1], wr, h == 1, t == 1, cnt, fs);
                if (!f.fits || f.neededHeightDp > f.rowHeightDp + 0.01f) matrixOk = false;
                if (Math.round(f.fontScale * 100f) != expectedScale || f.fontScale > 1.2f + 1e-6f) matrixOk = false;
                if (f.dayTextSp * f.fontScale * 1.3f > f.dayCircleDp + 0.01f) matrixOk = false;
                if (f.dayCircleDp > NarrowLayout.calendarDayCircleDp(sc[0])) matrixOk = false;
                if (f.chipTextSp > NarrowLayout.calendarChipTextSp(sc[0]) + 1e-6f) matrixOk = false;
                int cap = sc[0] >= 600 ? 3 : 2;
                if (f.maxChips < 1 || f.maxChips > cap) matrixOk = false;
                if (f.maxChips > Math.max(1, cnt)) matrixOk = false;
                if (cnt == 0 && (f.showPay || f.showMore)) matrixOk = false;
                if (f.showMore && !(cnt > f.maxChips)) matrixOk = false;
                if (f.showPay && f.neededHeightDp > f.rowHeightDp + 0.01f) matrixOk = false;
                if (f.heightTier < 0 || f.heightTier > 3) matrixOk = false;
              }
            }
          }
        }
      }
    }
    ok("v0.2.9 달력 칸 예산 매트릭스: 6 화면(360×640·412×915·800×480·960×540·800×1280·1280×800dp) × 4 글꼴 배율(1.0·1.3·1.5·2.0×) × 5·6주 × 공휴일·태그 × 근무 0~5건 = " + combos + "조합 모두 fits(날짜 원+표시 줄≤주 행) · 날짜 숫자 원 안 · 칩 상한 · 글꼴 배율 ≤1.2×",
        matrixOk && combos == 6 * 4 * 2 * 2 * 2 * 6);
    NarrowLayout.CalendarCellFit tall = NarrowLayout.calendarCellFit(360, 640, 6, false, false, 3, 2.0f);
    ok("v0.2.9 360×640 6주 달 글꼴 2.0×: 1.2× 상한 그대로 0단계 — 칩 1개 + 하루 급여 줄이 행 62.3dp 안",
        tall.fits && tall.heightTier == 0 && tall.maxChips == 1 && tall.showPay && tall.fontScale == 1.2f
            && tall.dayCircleDp == 24 && tall.neededHeightDp <= tall.rowHeightDp + 0.01f);
    NarrowLayout.CalendarCellFit tight = NarrowLayout.calendarCellFit(360, 640, 6, true, true, 2, 2.0f);
    ok("v0.2.9 360×640 6주 달 공휴일+휴무 태그 글꼴 2.0×: 자리가 모자라 공휴일 이름은 접고 휴무·휴가 태그를 남긴다(fits·급여 줄 생략)",
        tight.fits && !tight.showHoliday && tight.showLeaveTag && tight.maxChips == 1 && !tight.showPay);
    NarrowLayout.CalendarCellFit land480 = NarrowLayout.calendarCellFit(800, 480, 6, false, false, 3, 2.0f);
    ok("v0.2.9 800×480 가로 6주 달(행 35dp): 날짜 원 14dp·칩 6.5sp(3단계)로 줄여 잘림 없이 들어간다(fits · 날짜 숫자 원 안 · 급여·'N' 생략)",
        land480.fits && land480.heightTier == 3 && land480.dayCircleDp == 14 && land480.chipTextSp == 6.5f
            && land480.compactChip && land480.maxChips == 1 && !land480.showPay && !land480.showMore
            && land480.dayTextSp * land480.fontScale * 1.3f <= land480.dayCircleDp + 0.01f);
    NarrowLayout.CalendarCellFit land540 = NarrowLayout.calendarCellFit(960, 540, 6, false, false, 3, 2.0f);
    ok("v0.2.9 960×540 가로 6주 달(행 45dp): 날짜 원 20dp(1단계)로 들어가고 보통 화면은 0단계 그대로(360×640·800×1280 6주)",
        land540.fits && land540.heightTier == 1 && land540.dayCircleDp == 20 && !land540.compactChip
            && NarrowLayout.calendarCellFit(360, 640, 6, false, false, 3, 1f).heightTier == 0
            && NarrowLayout.calendarCellFit(800, 1280, 6, false, false, 3, 1f).heightTier == 0);
    ok("v0.2.9 달력 그리기: fit.dayCircleDp·fit.dayTextSp·fit.chipTextSp·fit.compactChip·fit.showHoliday·fit.showLeaveTag를 실제 뷰에 적용(계산과 그리기가 같은 값) · grid가 fontScale·hasLeaveTag 전달",
        mainSrc.contains("int size = dp(fit.dayCircleDp);") && mainSrc.contains("Views.controlText(day, fit.dayTextSp);")
            && mainSrc.contains("day.setIncludeFontPadding(false);")
            && mainSrc.contains("shiftChip(s, w, fit)") && mainSrc.contains("Views.controlText(more, fit.chipTextSp);")
            && mainSrc.contains("Views.controlText(t, fit.chipTextSp);") && mainSrc.contains("fit.showHoliday && cell.holidayName != null")
            && mainSrc.contains("fit.showLeaveTag && !leaveTag.isEmpty()")
            && mainSrc.contains("boolean hasTag = cell.inMonth && !cell.leaves.isEmpty();")
            && mainSrc.contains("float fontScale = getResources().getConfiguration().fontScale;"));

    // ---- [5] 업데이트 요약: 화면·높이·글꼴 배율 맞춤 + 마크다운 표/수평선 제거
    ok("v0.2.9 UpdatePopup.summaryChars: 360×640@1.0×=320(휴대폰 상한) · @1.3/1.5/2.0×=210 · 960×540@1.0×=480(태블릿 상한) · @1.3+=320 · 800×480@1.0×=430 · @1.3+=280 · 800×1280=480 · 412×915=320",
        UpdatePopup.summaryChars(360, 640, 1.0f) == 320 && UpdatePopup.summaryChars(360, 640, 1.3f) == 210
            && UpdatePopup.summaryChars(360, 640, 1.5f) == 210 && UpdatePopup.summaryChars(360, 640, 2.0f) == 210
            && UpdatePopup.summaryChars(960, 540, 1.0f) == 480 && UpdatePopup.summaryChars(960, 540, 1.3f) == 320
            && UpdatePopup.summaryChars(800, 480, 1.0f) == 430 && UpdatePopup.summaryChars(800, 480, 1.3f) == 280
            && UpdatePopup.summaryChars(800, 1280, 1.0f) == 480 && UpdatePopup.summaryChars(412, 915, 1.0f) == 320);
    boolean budgetOk = true;
    int budgetCombos = 0;
    for (int[] sc : screens) {
      for (float fs : scales) {
        budgetCombos++;
        int b = UpdatePopup.summaryChars(sc[0], sc[1], fs);
        int cap = sc[0] >= 600 ? UpdatePopup.TABLET_SUMMARY_CHARS : UpdatePopup.PHONE_SUMMARY_CHARS;
        if (b < UpdatePopup.MIN_SUMMARY_CHARS || b > cap) budgetOk = false;
        if (UpdatePopup.summaryChars(sc[0], sc[1], 2.0f) > UpdatePopup.summaryChars(sc[0], sc[1], 1.0f)) budgetOk = false;
        if (b % 10 != 0) budgetOk = false;
      }
    }
    ok("v0.2.9 UpdatePopup.summaryChars 6 화면 × 4 배율: 모두 120≤요약≤(휴대폰 320·태블릿 480) · 10자 단위 · 큰 글꼴일수록 작거나 같음(1.0 ≥ 2.0) · SUMMARY_CHARS=PHONE=320",
        budgetOk && budgetCombos == 24 && UpdatePopup.SUMMARY_CHARS == UpdatePopup.PHONE_SUMMARY_CHARS
            && UpdatePopup.PHONE_SUMMARY_CHARS == 320 && UpdatePopup.TABLET_SUMMARY_CHARS == 480
            && UpdatePopup.MIN_SUMMARY_CHARS == 120);
    ok("v0.2.9 MainActivity.showUpdateDialog: 화면 폭·높이·글꼴 배율로 summaryChars를 계산해 summarizeBody에 넘김",
        mainSrc.contains("int summaryChars = UpdatePopup.summaryChars(")
            && mainSrc.contains("getResources().getConfiguration().screenWidthDp,")
            && mainSrc.contains("getResources().getConfiguration().screenHeightDp,")
            && mainSrc.contains("getResources().getConfiguration().fontScale);")
            && mainSrc.contains("AppUpdater.summarizeBody(release.body, summaryChars)"));
    String md = "# v0.2.9\n\n| 항목 | 값 |\n|---|---|  \n| --- | :---: |\n---\n***\n___\n- - -\n| A | B |\n> 인용 [링크](https://example.com/x)\n끝";
    String sm = AppUpdater.summarizeBody(md, 1000);
    ok("v0.2.9 AppUpdater.summarizeBody: 표 구분줄(|\u2014|·| --- | :---: |)·수평선(---·***·___·- - -) 줄째 제거 · 표 데이터 줄·인용·링크 글자는 남김",
        sm.equals("v0.2.9\n| 항목 | 값 |\n| A | B |\n인용 링크\n끝") && !sm.contains("---") && !sm.contains(":|"));
    ok("v0.2.9 AppUpdater.isMarkdownRule / isTableSeparator 경계: '--'·'- 항목'·'* 굵게'·'--- text'·'| a | b |'·빈 줄은 거짓",
        AppUpdater.isMarkdownRule("---") && AppUpdater.isMarkdownRule(" * * * ") && AppUpdater.isMarkdownRule("___")
            && !AppUpdater.isMarkdownRule("--") && !AppUpdater.isMarkdownRule("- 항목") && !AppUpdater.isMarkdownRule("* 굵게")
            && AppUpdater.isTableSeparator("|---|---|") && AppUpdater.isTableSeparator("| :--- | ---: |")
            && AppUpdater.isTableSeparator("-|-") && !AppUpdater.isTableSeparator("| a | b |")
            && !AppUpdater.isTableSeparator("--- text") && !AppUpdater.isTableSeparator(""));

    // ---- [6] 로직·보안 감사 수정
    PayData dReg = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카페\",\"hourlyWage\":10320,\"baseSalary\":2000000,\"payType\":\"SALARY\",\"regularStartMin\":4294967296,\"regularEndMin\":4294968736}]}");
    Workplace wReg = dReg.workplaces.get(0);
    ok("v0.2.9 PayStore.decode: regularStartMin 2^32·regularEndMin 2^32+1440이 long→int 캐스트 넘침으로 00:00·유효 시각이 되지 않고 미설정(-1)으로 읽힌다(BackupValidator 범위 경고와 일치)",
        wReg.regularStartMin == RegularHours.UNSET && wReg.regularEndMin == RegularHours.UNSET
            && !RegularHours.isSet(wReg.regularStartMin, wReg.regularEndMin)
            && storeSrc.contains("clampClockLong(Json.num(m, \"regularStartMin\", RegularHours.UNSET))")
            && PayStore.clampClockLong(4294967296L) == 1440 && PayStore.clampClockLong(-7L) == -1
            && PayStore.clampClockLong(960L) == 960 && PayStore.clampClockLong(1439L) == 1439);
    PayData dRegOk = PayStore.decode("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카페\",\"hourlyWage\":10320,\"baseSalary\":2000000,\"payType\":\"SALARY\",\"regularStartMin\":960,\"regularEndMin\":1320}]}");
    ok("v0.2.9 PayStore.decode: 정상 기본 시간 16:00~22:00(960·1320)은 그대로 복원",
        dRegOk.workplaces.get(0).regularStartMin == 960 && dRegOk.workplaces.get(0).regularEndMin == 1320
            && RegularHours.isSet(dRegOk.workplaces.get(0).regularStartMin, dRegOk.workplaces.get(0).regularEndMin));
    ok("v0.2.9 PayRules.won: Long.MIN_VALUE도 '-9,223,372,036,854,775,808' · Long.MAX_VALUE·음수·0 정상",
        PayRules.won(Long.MIN_VALUE).equals("-9,223,372,036,854,775,808")
            && PayRules.won(Long.MAX_VALUE).equals("9,223,372,036,854,775,807")
            && PayRules.won(-1234567L).equals("-1,234,567") && PayRules.won(0L).equals("0"));
    PayData sd = new PayData();
    Workplace nightW = new Workplace("w1", "카페", 0, 10320);
    nightW.fivePlus = true;
    nightW.nightAllowance = false;
    sd.workplaces.add(nightW);
    sd.shifts.add(new Shift("s1", "w1", "2026-12-10", 22 * 60, 1440 + 2 * 60, 0)); // 22:00~02:00 4h
    long basePay = Math.round(240 * 10320.0 / 60.0);
    ShiftSearch.Result rNoNight = ShiftSearch.search(sd, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null, "카페");
    nightW.nightAllowance = true;
    ShiftSearch.Result rNight = ShiftSearch.search(sd, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null, "카페");
    ok("v0.2.9 ShiftSearch 세전 추정: nightAllowance=false는 야간 0.5배를 안 더하고(41,280원) · true는 야간 0.5배(20,640원)를 더한다(PayCalculator와 같은 규칙)",
        rNoNight.estimatedGross == basePay && rNight.estimatedGross == basePay + Math.round(240 * 10320.0 * 0.5 / 60.0)
            && basePay == 41280L && rNight.estimatedGross == 61920L);
    RecentMonths.Trend badTrend = RecentMonths.of(sd.workplaces, sd.shifts, 1, null, 2026, 13, 6);
    RecentMonths.Trend badTrend2 = RecentMonths.of(sd.workplaces, sd.shifts, 1, null, 2026, 0, 0);
    ok("v0.2.9 RecentMonths.of: 잘못된 월 13·0을 12월·1월로 보정해 예외 없이 6개월 추이를 만든다(2026-07~12 · 2025-08~2026-01)",
        badTrend.anchorMonth == 12 && badTrend.months.size() == 6 && badTrend.months.get(5).month == 12
            && badTrend.months.get(0).year == 2026 && badTrend.months.get(0).month == 7
            && badTrend2.anchorMonth == 1 && badTrend2.months.size() == 6
            && badTrend2.months.get(0).year == 2025 && badTrend2.months.get(0).month == 8);
    RecentMonths.Trend janTrend = RecentMonths.of(sd.workplaces, sd.shifts, 25, null, 2027, 1, 6);
    ok("v0.2.9 RecentMonths.of 해 넘김: 기준 2027년 1월·정산 시작일 25일 — 6개월(2026-08~2027-01), 12월 정산 2026-12-25~2027-01-25, 1월 정산 2027-01-25~2027-02-25, 연간 2027",
        janTrend.months.size() == 6 && janTrend.months.get(0).year == 2026 && janTrend.months.get(0).month == 8
            && janTrend.months.get(4).year == 2026 && janTrend.months.get(4).month == 12
            && janTrend.months.get(4).from.equals(LocalDate.of(2026, 12, 25))
            && janTrend.months.get(4).toExclusive.equals(LocalDate.of(2027, 1, 25))
            && janTrend.months.get(5).from.equals(LocalDate.of(2027, 1, 25))
            && janTrend.months.get(5).toExclusive.equals(LocalDate.of(2027, 2, 25))
            && janTrend.annualYear == 2027);
    DocumentParser.Parsed p2430 = DocumentParser.parse("근무시간 24:30~06:00");
    DocumentParser.Parsed p2400 = DocumentParser.parse("근무시간 24:00~06:00");
    DocumentParser.Parsed p0990 = DocumentParser.parse("근무시간 09:00~09:90");
    DocumentParser.Parsed p990 = DocumentParser.parse("근무시간 오전 9시 90분~오후 6시");
    ok("v0.2.9 DocumentParser 시각 검증: 24:30·09:90·9시 90분은 거부(예전에는 00:30·10:30 둔갑) · 24:00은 정각으로 읽는다(0~360분)",
        p2430.startMin == null && p2430.endMin == null && p0990.startMin == null && p990.startMin == null
            && p2400.startMin != null && p2400.startMin == 0 && p2400.endMin != null && p2400.endMin == 360);
    ok("v0.2.9 AppUpdater.safeRedirectUrl: 상대 경로·https·http 허용 · file:/javascript:/data:/빈 주소/null 거절",
        "https://github.com/releases/tag/v0.2.9".equals(AppUpdater.safeRedirectUrl("https://github.com/WaraGe/PayCal/releases/latest", "/releases/tag/v0.2.9"))
            && "https://objects.githubusercontent.com/x.apk".equals(AppUpdater.safeRedirectUrl("https://github.com/a", "https://objects.githubusercontent.com/x.apk"))
            && "http://127.0.0.1:8080/b".equals(AppUpdater.safeRedirectUrl("http://127.0.0.1:8080/a", "/b"))
            && AppUpdater.safeRedirectUrl("https://github.com/a", "file:///etc/passwd") == null
            && AppUpdater.safeRedirectUrl("https://github.com/a", "javascript:alert(1)") == null
            && AppUpdater.safeRedirectUrl("https://github.com/a", "data:text/plain,x") == null
            && AppUpdater.safeRedirectUrl("https://github.com/a", "  ") == null
            && AppUpdater.safeRedirectUrl("https://github.com/a", null) == null);
    ok("v0.2.9 키보드(IME)·회전·입금액: 다이얼로그 창 SOFT_INPUT_ADJUST_RESIZE · 화면 인셋 ime() 바닥 패딩 · 회전 시 FormDialogBox.setMaxHeightPx · 입금액 표시·저장 2곳 모두 MAX_ADJUSTMENT_AMOUNT로 클램프",
        mainSrc.contains("w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE")
            && mainSrc.contains("android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());")
            && mainSrc.contains("v.setPadding(b.left, b.top, b.right, Math.max(b.bottom, ime.bottom));")
            && mainSrc.contains("void setMaxHeightPx(int px)")
            && mainSrc.contains("if (box != null) box.setMaxHeightPx(formDialogMaxHeightPx());")
            && mainSrc.contains("FormDialogBox findFormDialogBox(View v)")
            && countOccurrences(mainSrc, "long amt = Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, parseMoney(depositEdit.getText().toString()));") == 2);

    // ---- [7] 복합 가산(공휴일 + 야간 + 8시간 초과 + 특근) 이중 계산 없음
    PayData combo = new PayData();
    Workplace cw = new Workplace("w1", "카페", 0, 10320);
    cw.fivePlus = true;
    cw.nightAllowance = true;
    cw.weeklyAllowance = false;
    combo.workplaces.add(cw);
    // 2026-12-25(성탄절) 22:00~익일 08:00 = 600분(야간 480분, 8시간 초과 120분)
    combo.shifts.add(new Shift("h1", "w1", "2026-12-25", 22 * 60, 1440 + 8 * 60, 0));
    PayCalculator.Result rc = PayCalculator.calculate(combo.workplaces, combo.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    long hBase = Math.round(600 * 10320.0 / 60.0);
    long hHol = Math.round(480 * 10320.0 * 0.5 / 60.0) + Math.round(120 * 10320.0 * 1.0 / 60.0);
    long hNight = Math.round(480 * 10320.0 * 0.5 / 60.0);
    ok("v0.2.9 PayCalculator 공휴일+야간+8시간 초과: base 103,200 + 휴일 61,920(480분 0.5배+120분 1.0배) + 야간 41,280 = 206,400원 · 연장 0 · 하루 급여도 206,400원",
        rc.minutes == 600 && rc.overtimeMinutes == 0 && rc.nightMinutes == 480
            && rc.holidayMinutes == 480 && rc.holidayOverMinutes == 120
            && rc.holidayExtra == hHol && rc.nightExtra == hNight && rc.gross == hBase + hHol + hNight
            && hBase == 103200L && hHol == 61920L && hNight == 41280L && rc.gross == 206400L
            && rc.day(LocalDate.of(2026, 12, 25)) != null && rc.day(LocalDate.of(2026, 12, 25)).pay == 206400L);
    combo.shifts.get(0).specialWork = true;
    PayCalculator.Result rs = PayCalculator.calculate(combo.workplaces, combo.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    long hSpecial = Math.round(600 * 10320.0 * 0.5 / 60.0);
    ok("v0.2.9 PayCalculator 공휴일+야간+8시간 초과+특근(시급제 5인 이상): 법정 기준은 특근만(51,600) — 휴일 가산 0·야간 41,280 유지·기본 103,200 → 196,080원(이중 계산 없음)",
        rs.holidayMinutes == 0 && rs.holidayOverMinutes == 0 && rs.holidayExtra == 0
            && rs.specialWorkMinutes == 600 && rs.specialWorkExtra == hSpecial && hSpecial == 51600L
            && rs.nightExtra == hNight && rs.overtimeMinutes == 0 && rs.gross == hBase + hSpecial + hNight
            && rs.gross == 196080L);

    // ---- [7b] 잘못된 exportedAt·입금액·음수/넘침 금액·윤년과 해 넘김
    ok("v0.2.9 백업 exportedAt·actualDeposit: 해석할 수 없는 exportedAt은 빈 문자열(예외 없음) · 유효한 오프셋 시각은 '2026-12-26 07:45' · 잘못된 달 입금액은 \"\"·금액은 0~100,000,000원으로 클램프",
        PayStore.exportedAtLabel("not-a-date").isEmpty() && PayStore.exportedAtLabel("2026-13-45T99:99:99+09:00").isEmpty()
            && PayStore.exportedAtLabel(null).isEmpty() && PayStore.exportedAtLabel(repeat("9", 65)).isEmpty()
            && PayStore.exportedAtLabel("2026-12-26T07:45:12+09:00").equals("2026-12-26 07:45")
            && new Payslip.ActualDeposit("2026-13", 999).month.isEmpty()
            && new Payslip.ActualDeposit("2026-12", Long.MAX_VALUE).amount == PayStore.MAX_ADJUSTMENT_AMOUNT
            && new Payslip.ActualDeposit("2026.12", -99L).amount == 0L
            && UpdatePopup.summarizeBody("a\n---\nb", 100).equals("a\nb"));
    PayData bigWage = new PayData();
    Workplace huge = new Workplace("w1", "카페", 0, Long.MAX_VALUE);
    huge.fivePlus = true;
    huge.weeklyAllowance = true;
    bigWage.workplaces.add(huge);
    bigWage.shifts.add(new Shift("s1", "w1", "2026-12-10", 9 * 60, 15 * 60, 0));
    PayCalculator.Result rb = PayCalculator.calculate(bigWage.workplaces, bigWage.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    Workplace negW = new Workplace("w2", "음수", 0, -5000);
    PayData negD = new PayData();
    negD.workplaces.add(negW);
    negD.shifts.add(new Shift("s2", "w2", "2026-12-10", 9 * 60, 15 * 60, 0));
    PayCalculator.Result rn = PayCalculator.calculate(negD.workplaces, negD.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ok("v0.2.9 PayCalculator 음수·넘침 금액: 시급 -5,000원은 0원(음수 급여 없음) · 시급 Long.MAX_VALUE도 gross·net·deduction 모두 0 이상(넘침으로 음수 돌아가지 않음) · 거꾸로 된 기간은 0분",
        rn.gross == 0L && rn.net == 0L && rn.basePay == 0L && rn.deduction == 0L
            && rb.gross >= 0L && rb.net >= 0L && rb.deduction >= 0L && rb.basePay >= 0L
            && PayCalculator.calculate(bigWage.workplaces, bigWage.shifts, LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 1)).minutes == 0);
    LocalDate[] leap = PayCycle.calendarMonth(2028, 2);
    List<PayCycle.Week> leapWeeks = PayCycle.weeksIn(leap[0], leap[1]);
    List<List<CalendarGrid.Cell>> leapCells = CalendarGrid.build(2028, 2, LocalDate.of(2028, 2, 10), null, null);
    boolean hasFeb29 = false;
    for (List<CalendarGrid.Cell> wk : leapCells) for (CalendarGrid.Cell c : wk) if (c.inMonth && c.date.getDayOfMonth() == 29) hasFeb29 = true;
    LocalDate[] roll = PayCycle.rangeFor(2026, 12, 25);
    ok("v0.2.9 윤년·해 넘김: 2028년 2월 달력 기간 2028-02-01~2028-03-01(29일)에 2월 29일 포함 · 주차 5개 · 2026년 12월 정산(시작일 25일) 2026-12-25~2027-01-25 · 두 해 최저시급 안내",
        leap[1].equals(LocalDate.of(2028, 3, 1)) && hasFeb29 && leapWeeks.size() == 5
            && roll[0].equals(LocalDate.of(2026, 12, 25)) && roll[1].equals(LocalDate.of(2027, 1, 25))
            && PayRules.crossYearMinWageNotice(roll[0], roll[1]) != null
            && PayRules.crossYearMinWageNotice(roll[0], roll[1]).contains("2026년") && PayRules.crossYearMinWageNotice(roll[0], roll[1]).contains("2027년"));

    // ---- [8] 버전·문서
    ok("v0.3.0 버전: versionCode 32 / versionName 0.3.2 · USER_AGENT PayCal/0.3.0 · AppFacts 요약(글꼴 배율 상한 1.25×·가로 버튼 폭 420dp) · 권한 2개·단색 배경·불투명 다이얼로그·구 피커 없음 그대로",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("글꼴 배율 상한 1.25×") && AppFacts.featureSummary().contains("가로 버튼 폭 420dp")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.2.9 CHANGELOG·docs/releases/v0.2.9.md·docs/SOURCES.md 26절·README.md v0.2.9 절·6개 언어 README(v0.2.9·versionCode 29·PayCal-0.2.9.apk·docs/releases/v0.2.9.md·FontScale·420dp·releases/latest) · 절대 규칙 유지",
        read("CHANGELOG.md").contains("## v0.2.9")
            && read("docs/releases/v0.2.9.md").contains("versionCode 29")
            && read("docs/releases/v0.2.9.md").contains("PayCal-0.2.9.apk")
            && read("docs/releases/v0.2.9.md").contains("FontScale")
            && read("docs/releases/v0.2.9.md").contains("실기기 미검증")
            && read("docs/SOURCES.md").contains("## 26. ")
            && read("README.md").contains("## v0.2.9 새 기능")
            && allReadmes029());
  }

  /**
   * v0.3.0 — 마이너 도약·교차 감사: AppUpdater JSON 날것 제어 문자 거부(RFC 8259)·uXXXX 엄격 4자리 hex,
   * UpdateProvider/ScanProvider 보이지 않는 열 이름(isBlankColumn), GeminiOcr.redact PEM 개인키 블록 가림·서로게이트 제거,
   * UpdateProgress 진행률 계산(overflow·클램프·마지막 100% 콜백 보장), 태블릿 세로 버튼 알약(verticalButtonWidthSpec),
   * 열려 있는 다이얼로그 글꼴 배율 실시간 재계산(refitActiveDialogText), 휴가·근무 겹친 날 restDays·식대·고정수당 상한.
   */
  private static void v030Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String viewsSrc = read("src/dev/warage/paycal/Views.java");
    String updaterSrc = read("src/dev/warage/paycal/AppUpdater.java");
    String geminiSrc = read("src/dev/warage/paycal/GeminiOcr.java");
    String jsonSrc = read("src/dev/warage/paycal/Json.java");
    String centerSrc = read("src/dev/warage/paycal/UpdateCenter.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.3.0.md");

    // ---- [1] AppUpdater JSON 파서: RFC 8259 날것 제어 문자 거부 + uXXXX 4자리 ASCII hex
    AppUpdater.ReleaseInfo good = AppUpdater.parseReleaseJson(
        "{\"tag_name\":\"v0.3.0\",\"body\":\"a\\nb\\tc\\u0041\",\"assets\":[]}");
    ok("v0.3.0 AppUpdater JSON: 이스케이프된 \\n · \\t · \\u0041은 실제 제어문자·A로 그대로 해석된다",
        good != null && "a\nb\tcA".equals(good.body) && "0.3.0".equals(good.version));
    ok("v0.3.0 AppUpdater JSON: 문자열 안의 날것 LF·CR·TAB·NUL·U+001F는 거절(parseReleaseJson → null)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a\nb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a\rb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a\tb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a" + (char) 0 + "b\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a" + (char) 0x1f + "b\"}") == null);
    ok("v0.3.0 AppUpdater JSON: 키 이름 안의 날것 제어 문자도 거절 · DEL(U+007F)은 C0가 아니라 허용",
        AppUpdater.parseReleaseJson("{\"tag" + (char) 0x01 + "name\":\"v0.3.0\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"a" + (char) 0x7f + "b\"}") != null);
    ok("v0.3.0 AppUpdater JSON \\uXXXX: 4자리 ASCII hex만 허용 — 부호(+/-)·전각 숫자·모자란 자리는 거절",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"\\u+041\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"\\u-001\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"\\u00４1\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"\\u041\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.3.0\",\"body\":\"\\u0041\"}") != null);
    ok("v0.3.0 AppUpdater JSON 파서 소스: control char in string 거부와 Json.isHex4 사용",
        updaterSrc.contains("if (c < 0x20) throw new IllegalArgumentException(\"control char in string\");")
            && updaterSrc.contains("if (!Json.isHex4(s, i)) throw new IllegalArgumentException(\"bad \\\\u escape\");"));

    // ---- [2] UpdateProvider / ScanProvider projection: 보이지 않는 열 이름 제거
    String[] p1 = AppUpdater.sanitizeProjection(new String[] {
        null, "", "   ", "\u00A0", "\u3000", "\uFEFF", "\u200B", "\u200C", "\u200D", "\u2060", "_display_name", "_data", " \t "
    });
    ok("v0.3.0 sanitizeProjection: null·빈 문자열·ASCII/NBSP/전각 공백·BOM·제로폭 이름은 버리고 실제 열만 순서대로 남긴다",
        p1.length == 2 && "_display_name".equals(p1[0]) && "_data".equals(p1[1]));
    String[] p2 = AppUpdater.sanitizeProjection(new String[] {"", "\u00A0", "\u3000", "\u200D"});
    ok("v0.3.0 sanitizeProjection: 보이지 않는 이름만 있으면 [_display_name, _size]로 대체 · null은 매번 새 배열",
        p2.length == 2 && "_display_name".equals(p2[0]) && "_size".equals(p2[1])
            && AppUpdater.sanitizeProjection(null) != AppUpdater.sanitizeProjection(null));
    ok("v0.3.0 isBlankColumn: 보이지 않는 문자 이름은 true, 실제 열 이름은 false",
        AppUpdater.isBlankColumn(null) && AppUpdater.isBlankColumn("\u2060") && AppUpdater.isBlankColumn("\u3000")
            && AppUpdater.isBlankColumn("\uFEFF") && !AppUpdater.isBlankColumn("_size") && !AppUpdater.isBlankColumn(" _size "));
    ok("v0.3.0 UpdateProvider·ScanProvider 모두 sanitizeProjection 사용 · 담당 소스에 isBlankColumn 포함",
        read("src/dev/warage/paycal/UpdateProvider.java").contains("AppUpdater.sanitizeProjection(projection)")
            && read("src/dev/warage/paycal/ScanProvider.java").contains("AppUpdater.sanitizeProjection(projection)")
            && updaterSrc.contains("static boolean isBlankColumn(String col)".replace("static", "public static"))
            && updaterSrc.contains("if (isBlankColumn(col)) continue;"));

    // ---- [3] 진단·요약 가림: PEM 개인키 블록 + 서로게이트
    String pem = "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC\n-----END PRIVATE KEY-----";
    eq("v0.3.0 GeminiOcr.redact: PEM PRIVATE KEY 블록 전체를 MASK 하나로 가림(앞뒤 글자 유지)",
        "키 " + GeminiOcr.MASK + " 끝", GeminiOcr.redact("키 " + pem + " 끝", null));
    ok("v0.3.0 GeminiOcr.redact: OPENSSH·RSA·EC·ENCRYPTED·PGP PRIVATE KEY BLOCK 모두 가림",
        GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN OPENSSH PRIVATE KEY-----\nb3BlbnNzaC1rZXktdjEAAAAA\n-----END OPENSSH PRIVATE KEY-----", null))
            && GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN RSA PRIVATE KEY-----\nMIIEpAIBAAKCAQEA\n-----END RSA PRIVATE KEY-----", null))
            && GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN EC PRIVATE KEY-----\nAAAA\n-----END EC PRIVATE KEY-----", null))
            && GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN ENCRYPTED PRIVATE KEY-----\nAAAA\n-----END ENCRYPTED PRIVATE KEY-----", null))
            && GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN PGP PRIVATE KEY BLOCK-----\nAAAA\n-----END PGP PRIVATE KEY BLOCK-----", null)));
    ok("v0.3.0 GeminiOcr.redact: 끝이 잘린 개인키 블록(BEGIN만)은 문자열 끝까지 가림 · 헤더 한 줄만 있어도 가림",
        ("앞 " + GeminiOcr.MASK).equals(GeminiOcr.redact("앞 -----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC", null))
            && GeminiOcr.MASK.equals(GeminiOcr.redact("-----BEGIN PRIVATE KEY-----", null)));
    ok("v0.3.0 GeminiOcr.redact: 소문자 마커도 가림 · PEM 마커 없는 평범한 글은 그대로",
        GeminiOcr.MASK.equals(GeminiOcr.redact("-----begin openssh private key-----\nabc", null))
            && "기기: OPPO Pad Mini".equals(GeminiOcr.redact("기기: OPPO Pad Mini", null))
            && "privacy key note".equals(GeminiOcr.redact("privacy key note", null)));
    ok("v0.3.0 GeminiOcr.redact: 짝 없는 서로게이트(반쪽 이모지)를 버리고 키·AIza 형태는 계속 가림",
        !hasLoneSurrogate(GeminiOcr.redact("a" + (char) 0xD83D + "b", null))
            && GeminiOcr.redact("a" + (char) 0xD83D + "b", null).equals("ab")
            && !GeminiOcr.redact("key abcdefgh12 end", "abcdefgh12").contains("abcdefgh12")
            && !GeminiOcr.redact("AIza" + "SyA1234567890abcdef", null).contains("AIza"));
    ok("v0.3.0 GeminiOcr.redact 소스: PRIVATE_KEY_BLOCK을 키 치환보다 먼저, 마지막에 stripLoneSurrogates",
        geminiSrc.contains("private static final Pattern PRIVATE_KEY_BLOCK")
            && geminiSrc.contains("String out = PRIVATE_KEY_BLOCK.matcher(text).replaceAll(MASK);")
            && geminiSrc.contains("return Json.stripLoneSurrogates(out);"));
    GeminiOcr.Result pemErr = GeminiOcr.parseResponse(400,
        "{\"error\":{\"message\":\"bad key: -----BEGIN PRIVATE KEY-----\\nMIIEvQ\\n-----END PRIVATE KEY-----\"}}");
    ok("v0.3.0 GeminiOcr 오류 경로: parseResponse가 붙인 개인키 블록은 recognizeAt이 거치는 redact에서 가려져 error에 남지 않는다",
        !pemErr.ok && !GeminiOcr.redact(pemErr.error, null).contains("MIIEvQ")
            && !GeminiOcr.redact(pemErr.error, null).contains("BEGIN PRIVATE KEY")
            && GeminiOcr.redact(pemErr.error, null).contains(GeminiOcr.MASK)
            && geminiSrc.contains("return new Result(r.ok, redact(r.text, key), redact(r.error, key), r.status);"));
    String snapCut = repeat("a", 158) + (char) 0xD83D + "tail";
    GeminiOcr.Result loneErr = GeminiOcr.parseResponse(400, "{\"error\":{\"message\":\"" + snapCut + "\"}}");
    ok("v0.3.0 GeminiOcr.snippet: 절단 전에 짝 없는 서로게이트를 버려 오류 문구가 올바른 UTF-16이 된다",
        !hasLoneSurrogate(loneErr.error) && loneErr.error.contains("…"));
    String loneBody = "제목 " + (char) 0xD83D + " 끝";
    ok("v0.3.0 AppUpdater.summarizeBody: 짝 없는 서로게이트를 버린 요약 · 이모지 경계 절단 유지",
        !hasLoneSurrogate(AppUpdater.summarizeBody(loneBody, 200))
            && AppUpdater.summarizeBody(loneBody, 200).equals("제목  끝")
            && !hasLoneSurrogate(AppUpdater.summarizeBody(repeat("🚇", 30), 20))
            && AppUpdater.summarizeBody(repeat("🚇", 30), 20).equals(repeat("🚇", 9) + "…"));
    ok("v0.3.0 Json.stripLoneSurrogates: null은 \"\" · 올바른 문자열은 같은 객체 · 반쪽은 제거하고 이모지 쌍은 유지",
        "".equals(Json.stripLoneSurrogates(null))
            && "정상 😀 값".equals(Json.stripLoneSurrogates("정상 😀 값"))
            && "정상 😀 값" == Json.stripLoneSurrogates("정상 😀 값")
            && "ab".equals(Json.stripLoneSurrogates("a" + (char) 0xD83D + "b"))
            && "ab😀".equals(Json.stripLoneSurrogates("a" + (char) 0xDC00 + "b" + "😀"))
            && jsonSrc.contains("public static String stripLoneSurrogates(String s)"));
    ok("v0.3.0 GeminiOcr.maskKey: 짧은 키·비ASCII 키는 아무 글자도 드러내지 않고 빈 문자열 · 정상 키는 끝 4자리만",
        GeminiOcr.maskKey("short").isEmpty() && GeminiOcr.maskKey("한글키한글키한글").isEmpty()
            && GeminiOcr.maskKey(null).isEmpty() && GeminiOcr.maskKey("abcdefgh").equals("••••efgh"));

    // ---- [4] UpdateProgress: Long overflow·클램프·마지막 100% 콜백 보장
    eq("v0.3.0 UpdateProgress.percent(Long.MAX_VALUE - 1, Long.MAX_VALUE) = 99 (done*100 넘침 없음)",
        99, UpdateProgress.percent(Long.MAX_VALUE - 1, Long.MAX_VALUE));
    ok("v0.3.0 UpdateProgress.percent: 극단값·0·음수 전체 크기·전체 초과 클램프",
        UpdateProgress.percent(Long.MAX_VALUE, Long.MAX_VALUE) == 100
            && UpdateProgress.percent(Long.MAX_VALUE / 2, Long.MAX_VALUE) >= 49
            && UpdateProgress.percent(Long.MAX_VALUE / 2, Long.MAX_VALUE) <= 50
            && UpdateProgress.percent(0L, Long.MAX_VALUE) == 0
            && UpdateProgress.percent(5L, 0L) == -1 && UpdateProgress.percent(5L, -10L) == -1
            && UpdateProgress.percent(-5L, 100L) == 0 && UpdateProgress.percent(9L, 3L) == 100
            && UpdateProgress.percent(1, 3) == 33 && UpdateProgress.percent(3, 3) == 100);
    ok("v0.3.0 UpdateProgress.format: 받은 양이 전체를 넘어도 total로 잘라 보여 주고(100% · 4.8 / 4.8 MB), 전체를 모르면 빈 문자열",
        UpdateProgress.format(9_000_000L, 5_000_000L).startsWith("100% · ")
            && UpdateProgress.format(9_000_000L, 5_000_000L).contains("4.8 / 4.8 MB")
            && !UpdateProgress.format(9_000_000L, 5_000_000L).contains("8.6")
            && UpdateProgress.format(1000L, 0L).isEmpty()
            && UpdateProgress.format(Long.MAX_VALUE - 1, Long.MAX_VALUE).startsWith("99% · ")
            && UpdateProgress.unknown(1048576L).equals("1.0 MB 수신 · 전체 크기 확인 중")
            && UpdateProgress.megabytes(-5L).equals("0.0")
            && UpdateProgress.busyLine(1_048_576L, 2_097_152L).startsWith("업데이트 내려받는 중… 50% · 1.0 / 2.0 MB")
            && UpdateProgress.busyLine(1_048_576L, 0L).contains("전체 크기 확인 중"));
    ok("v0.3.0 UpdateProgress.shouldEmit: 마지막 done>=total(100%)은 제한 시간과 상관없이 항상 보낸다",
        UpdateProgress.shouldEmit(100L, 100L, 99, 0L, 150L)
            && UpdateProgress.shouldEmit(120L, 100L, 50, 1L, 150L)
            && UpdateProgress.shouldEmit(100L, 100L, 100, 0L, 9999L));
    ok("v0.3.0 UpdateProgress.shouldEmit: 첫 콜백은 보내고, 같은 퍼센트는 줄이고, 바뀐 퍼센트는 간격이 지났을 때 보낸다 · 전체를 모르면 간격마다",
        UpdateProgress.shouldEmit(10L, 1000L, -1, 0L, 150L)
            && !UpdateProgress.shouldEmit(11L, 1000L, 1, 20L, 150L)
            && UpdateProgress.shouldEmit(250L, 1000L, 1, 160L, 150L)
            && !UpdateProgress.shouldEmit(12L, 1000L, 1, 160L, 150L)
            && UpdateProgress.shouldEmit(500L, 0L, 1, 160L, 150L)
            && !UpdateProgress.shouldEmit(500L, 0L, 1, 50L, 150L)
            && UpdateProgress.shouldEmit(500L, 0L, -1, 0L, 150L));
    String bigBody = repeat("a", 64 * 1024);
    Map<String, String[]> routes = new HashMap<>();
    routes.put("/PayCal-0.3.2.apk", new String[] {"200 OK", "", bigBody});
    MiniHttp apkHttp = MiniHttp.start(routes);
    final List<Long> dones = new ArrayList<>();
    final List<Long> totals = new ArrayList<>();
    try {
      byte[] got = AppUpdater.downloadBytes(apkHttp.url("/PayCal-0.3.2.apk"), (bytesRead, totalBytes) -> {
        dones.add(bytesRead);
        totals.add(totalBytes);
      });
      long lastDone = dones.isEmpty() ? -1L : dones.get(dones.size() - 1);
      long lastTotal = totals.isEmpty() ? -1L : totals.get(totals.size() - 1);
      boolean monotonic = true;
      long prev = -1L;
      for (long d : dones) {
        if (d < prev || d > bigBody.length()) monotonic = false;
        prev = d;
      }
      ok("v0.3.0 AppUpdater.downloadBytes(진행 콜백): 마지막 콜백은 done == total == 65536 · percent 100 · 받은 양은 단조 증가하고 전체를 넘지 않는다",
          got != null && got.length == bigBody.length() && !dones.isEmpty() && monotonic
              && lastDone == bigBody.length() && lastTotal == bigBody.length()
              && UpdateProgress.percent(lastDone, lastTotal) == 100
              && dones.size() <= 3);
    } finally {
      apkHttp.close();
    }
    ok("v0.3.0 진행 콜백 배선: UpdateCenter가 downloadBytes(apk.url, progress)로 넘기고 MainActivity가 UpdateProgress.busyLine·updateBusyView.setText로 기존 화면 글자만 바꾼다",
        centerSrc.contains("AppUpdater.downloadBytes(apk.url, progress)")
            && centerSrc.contains("static void downloadAndVerify(\n      final Context c,\n      final AppUpdater.ReleaseInfo release,\n      final String version,\n      final DownloadCallback cb,\n      final AppUpdater.ProgressListener progress)")
            && mainSrc.contains("UpdateProgress.busyLine(done, total)")
            && mainSrc.contains("if (updateBusyView != null) updateBusyView.setText(line);")
            && mainSrc.contains("updateBusyView = bt;"));

    // ---- [5] 태블릿 세로 버튼 알약 + 열린 다이얼로그 글꼴 실시간 재계산
    ok("v0.3.0 DialogLayout.verticalButtonWidthSpec: 태블릿(wide)은 WRAP_CONTENT(-2), 폰은 MATCH_PARENT(-1)",
        DialogLayout.verticalButtonWidthSpec(true) == -2 && DialogLayout.verticalButtonWidthSpec(false) == -1
            && DialogLayout.WIDTH_WRAP_CONTENT == -2 && DialogLayout.WIDTH_MATCH_PARENT == -1
            && DialogLayout.verticalButtonWidthSpec(960 >= NarrowLayout.WIDE_MIN_DP) == -2
            && DialogLayout.verticalButtonWidthSpec(360 >= NarrowLayout.WIDE_MIN_DP) == -1);
    ok("v0.3.0 Views.styledButton 세로 버튼: DialogLayout.verticalButtonWidthSpec(wide(c)) — 800dp+ 카드·팝업에서 늘어나지 않는 알약 · 가로 줄의 균등 weight는 유지",
        viewsSrc.contains("p = new LinearLayout.LayoutParams(DialogLayout.verticalButtonWidthSpec(wide(c)), -2);")
            && viewsSrc.contains("p = new LinearLayout.LayoutParams(0, -2, 1);\n      p.setMargins(0, dp(c, gap), dp(c, DialogLayout.BUTTON_GAP_DP), dp(c, gap));"));
    ok("v0.3.0 Views.textSize: (sp, 상한)을 R.id.tag_text_spec 태그로 기억하고 refitTextSizes가 같은 상한으로 다시 칠한다 · res/values/ids.xml에 태그 id 선언",
        viewsSrc.contains("t.setTag(R.id.tag_text_spec, new float[] {sp, maxScale});")
            && viewsSrc.contains("static void refitTextSizes(View root)")
            && viewsSrc.contains("textSize(t, spec[0], spec[1]);")
            && read("res/values/ids.xml").contains("name=\"tag_text_spec\" type=\"id\""));
    ok("v0.3.0 manifest는 fontScale·density를 configChanges로 유지(재생성 없이 실시간 재계산 경로가 동작)",
        manifest.contains("android:configChanges=\"uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection\""));
    String cfg = mainSrc.substring(Math.max(0, mainSrc.indexOf("public void onConfigurationChanged(Configuration newConfig)")),
        Math.max(0, mainSrc.indexOf("private void refitActiveDialogText()")));
    ok("v0.3.0 onConfigurationChanged: fontScale·density 변화를 감지해 render()와 창 폭 갱신 뒤 refitActiveDialogText()로 열린 다이얼로그 글자를 다시 계산한다",
        cfg.contains("float scaleNow = newConfig == null ? lastFontScale : newConfig.fontScale;")
            && cfg.contains("float densityNow = getResources().getDisplayMetrics().density;")
            && cfg.contains("boolean textMetricsChanged = Math.abs(scaleNow - lastFontScale) > 0.001f")
            && cfg.contains("|| Math.abs(densityNow - lastDensity) > 0.001f;")
            && cfg.contains("if (textMetricsChanged) refitActiveDialogText();")
            && cfg.indexOf("render();") >= 0 && cfg.indexOf("render();") < cfg.indexOf("if (textMetricsChanged) refitActiveDialogText();")
            && cfg.indexOf("updateActiveDialogWidth();") < cfg.indexOf("if (textMetricsChanged) refitActiveDialogText();"));
    String refit = mainSrc.substring(Math.max(0, mainSrc.indexOf("private void refitActiveDialogText()")),
        Math.max(0, mainSrc.indexOf("private void rethemeOpenDialog()")));
    ok("v0.3.0 refitActiveDialogText: activeDialog·pickerDialog 창을 돌며 Views.refitTextSizes(로 상한 유지 재계산하고 applyDialogWindowWidth로 FormDialogBox 높이 상한도 갱신",
        refit.contains("new Dialog[] {activeDialog, pickerDialog}")
            && refit.contains("Views.refitTextSizes(w.getDecorView());")
            && refit.contains("applyDialogWindowWidth(w);")
            && refit.contains("catch (RuntimeException ignored)"));
    ok("v0.3.0 lastFontScale·lastDensity는 onCreate에서 현재 configuration으로 초기화 · refit 상한은 FontScale 그대로(1.25× 다이얼로그·1.2× 컨트롤)",
        mainSrc.contains("lastFontScale = getResources().getConfiguration().fontScale;\n    lastDensity = getResources().getDisplayMetrics().density;")
            && Math.abs(FontScale.effectiveSp(17f, 2.0f, FontScale.DIALOG_MAX) - 21.25f) < 0.001f
            && Math.abs(FontScale.effectiveSp(14f, 2.0f, FontScale.CONTROL_MAX) - 16.8f) < 0.001f);

    // ---- [6] PayCalculator·PayStore·BackupValidator: 식대·고정수당 극단값 + 휴가·근무 겹침 + 공휴일
    PayData mealData = new PayData();
    Workplace mealW = new Workplace("m1", "정직원 식대", 0, 0);
    mealW.payType = PayRules.PAY_SALARY;
    mealW.baseSalary = 1_900_000L;
    mealW.regularStartMin = 16 * 60;
    mealW.regularEndMin = 22 * 60;
    mealW.monthlyOffDays = 6;
    mealW.fixedMealNonTax = Long.MAX_VALUE;
    mealW.fixedAllowance = Long.MAX_VALUE;
    mealW.fivePlus = true;
    mealData.workplaces.add(mealW);
    mealData.shifts.add(new Shift("ms1", "m1", "2026-12-10", 16 * 60, 22 * 60, 0));
    PayCalculator.Result rm = PayCalculator.calculate(mealData.workplaces, mealData.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal tm = rm.workplace("m1");
    ok("v0.3.0 PayCalculator 식대·고정수당 극단값(Long.MAX_VALUE): 저장 한도(MAX_FIXED_ALLOWANCE = 1억 원)로 잘려 gross·net·taxable 모두 0 이상 · 초과 식대만 과세",
        tm != null && tm.fixedMealNonTax == PayStore.MAX_FIXED_ALLOWANCE && tm.fixedAllowance == PayStore.MAX_FIXED_ALLOWANCE
            && tm.fixedMealNonTaxFree == 200_000L && tm.fixedMealTaxable == PayStore.MAX_FIXED_ALLOWANCE - 200_000L
            && tm.gross >= 0L && tm.net >= 0L && tm.taxable >= 0L
            && tm.gross == 1_900_000L + tm.fixedAllowance + tm.fixedMealNonTax);
    mealW.fixedMealNonTax = -5000L;
    mealW.fixedAllowance = -7000L;
    PayCalculator.Result rneg = PayCalculator.calculate(mealData.workplaces, mealData.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal tneg = rneg.workplace("m1");
    ok("v0.3.0 PayCalculator 음수 식대·고정수당: 0원으로 클램프(기본급만 남는다)",
        tneg != null && tneg.fixedMealNonTax == 0L && tneg.fixedAllowance == 0L && tneg.gross == 1_900_000L);
    ok("v0.3.0 BackupValidator도 같은 한도로 경고: 음수·1억 초과 fixedMealNonTax/fixedAllowance는 범위 경고",
        BackupValidator.validate("{\"schema\":\"paycal.v1\",\"workplaces\":[{\"id\":\"w1\",\"name\":\"카페\",\"payType\":\"salary\",\"baseSalary\":1900000,"
            + "\"fixedMealNonTax\":-5,\"fixedAllowance\":200000000}],\"shifts\":[],\"templates\":[]}").clampedNumbers >= 2);

    // 공휴일(2026-12-25 성탄절) + 유급 휴가 + 실제 근무가 같은 날 겹치는 경우
    PayData holLeave = new PayData();
    Workplace hw = new Workplace("h1", "정직원 공휴일", 0, 0);
    hw.payType = PayRules.PAY_SALARY;
    hw.baseSalary = 1_900_000L;
    hw.regularStartMin = 16 * 60;
    hw.regularEndMin = 22 * 60;
    hw.monthlyOffDays = 6;
    hw.holidayPayMode = PayRules.HOLIDAY_EXTRA_15;
    hw.fivePlus = true;
    holLeave.workplaces.add(hw);
    holLeave.shifts.add(new Shift("hw1", "h1", "2026-12-25", 16 * 60, 22 * 60, 0));
    Shift holAnnual = new Shift("hl1", "h1", "2026-12-25", 16 * 60, 22 * 60, 0);
    holAnnual.leaveType = Shift.LEAVE_ANNUAL;
    holLeave.shifts.add(holAnnual);
    PayCalculator.Result rhl = PayCalculator.calculate(holLeave.workplaces, holLeave.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal thl = rhl.workplace("h1");
    long hWage = PayRules.salaryHourlyRate(1_900_000L, 0L);
    long expHoliday = Math.round(360 * (double) hWage * PayRules.HOLIDAY_EXTRA15_RATE / 60.0);
    ok("v0.3.0 공휴일 extra_15 + 같은 날 유급 휴가 + 근무: 공휴일 가산은 실제 근무 6시간에만(휴가 시간 제외), workedDays 1·leaveDays 1·restDays는 겹친 날을 두 번 빼지 않아 30일",
        thl != null && thl.workedDays == 1 && thl.leaveDays == 1
            && thl.holidayMinutes == 360 && thl.holidayOverMinutes == 0 && thl.holidayExtra == expHoliday
            && thl.calendarDays == 31 && thl.restDays == 30 && thl.excessOffDays == 0
            && thl.gross == 1_900_000L + expHoliday);
    hw.holidayPayMode = PayRules.HOLIDAY_LEGAL;
    PayCalculator.Result rhl2 = PayCalculator.calculate(holLeave.workplaces, holLeave.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal thl2 = rhl2.workplace("h1");
    long expLegal = Math.round(360 * (double) hWage * PayRules.PREMIUM_HALIDAY / 60.0);
    ok("v0.3.0 공휴일 legal(기본) + 같은 날 유급 휴가 + 기본 시간 창 근무: 기본 시간 안 6시간만 0.5배(휴가 시간은 공휴일 가산 없음)",
        thl2 != null && thl2.holidayMinutes == 360 && thl2.holidayExtra == expLegal
            && thl2.regularMinutes == 360 && thl2.overtimeMinutes == 0 && thl2.restDays == 30);
    PayData holOnly = new PayData();
    Workplace hw2 = new Workplace("h2", "휴가만", 0, 0);
    hw2.payType = PayRules.PAY_SALARY;
    hw2.baseSalary = 1_900_000L;
    hw2.regularStartMin = 16 * 60;
    hw2.regularEndMin = 22 * 60;
    hw2.holidayPayMode = PayRules.HOLIDAY_EXTRA_15;
    hw2.fivePlus = true;
    holOnly.workplaces.add(hw2);
    Shift holLeaveOnly = new Shift("hl2", "h2", "2026-12-25", 16 * 60, 22 * 60, 0);
    holLeaveOnly.leaveType = Shift.LEAVE_ANNUAL;
    holOnly.shifts.add(holLeaveOnly);
    PayCalculator.Result rho = PayCalculator.calculate(holOnly.workplaces, holOnly.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal tho = rho.workplace("h2");
    ok("v0.3.0 공휴일에 휴가만 있는 날: 공휴일 가산 0원 · workedDays 0·leaveDays 1·restDays 30",
        tho != null && tho.holidayExtra == 0L && tho.holidayMinutes == 0 && tho.workedDays == 0
            && tho.leaveDays == 1 && tho.restDays == 30);
    PayData hourlyHol = new PayData();
    Workplace hwh = new Workplace("h3", "시급 공휴일", 0, 10320);
    hwh.fivePlus = true;
    hourlyHol.workplaces.add(hwh);
    hourlyHol.shifts.add(new Shift("hs1", "h3", "2026-12-25", 16 * 60, 22 * 60, 0));
    Shift halfLeave = new Shift("hs2", "h3", "2026-12-25", 9 * 60, 13 * 60, 0);
    halfLeave.leaveType = Shift.LEAVE_HALF;
    hourlyHol.shifts.add(halfLeave);
    PayCalculator.Result rhr = PayCalculator.calculate(hourlyHol.workplaces, hourlyHol.shifts, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    PayCalculator.WorkplaceTotal thr = rhr.workplace("h3");
    long expBase = Math.round(360 * 10320.0 / 60.0);
    long expPaid = Math.round(240 * 10320.0 / 60.0);
    long expHolHalf = Math.round(360 * 10320.0 * 0.5 / 60.0);
    ok("v0.3.0 시급제 공휴일 반차(4h) + 같은 날 근무 6h: 기본 61,920 + 유급휴가 41,280 + 공휴일 가산은 근무 6h만 30,960 = 134,160원 · 반차는 공휴일 가산 없음",
        thr != null && thr.minutes == 360 && thr.paidLeaveMinutes == 240
            && thr.basePay == expBase && thr.paidLeavePay == expPaid && thr.holidayExtra == expHolHalf
            && thr.gross == expBase + expPaid + expHolHalf && expBase == 61_920L && expPaid == 41_280L
            && expHolHalf == 30_960L && thr.gross == 134_160L);
    ok("v0.3.0 PayCalculator 소스: leaveOnlyDays로 restDays 계산 · 고정 수당·식대를 PayStore.MAX_FIXED_ALLOWANCE로 클램프",
        read("src/dev/warage/paycal/PayCalculator.java").contains("if (hasLeave && worked == 0) leaveOnlyDays++;")
            && read("src/dev/warage/paycal/PayCalculator.java").contains("Math.min(PayStore.MAX_FIXED_ALLOWANCE, w.fixedMealNonTax)")
            && read("src/dev/warage/paycal/PayCalculator.java").contains("t.restDays = Math.max(0, calDays - t.workedDays - leaveOnlyDays);"));

    // ---- [7] 앱 정보·버전·문서
    ok("v0.3.0 버전: versionCode 32 / versionName 0.3.2 / USER_AGENT PayCal/0.3.0 · AppFacts 요약에 v0.3.0 항목과 기존 항목 유지 · 권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && !manifest.contains("android:versionCode=\"29\"")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("태블릿 세로 버튼 알약")
            && AppFacts.featureSummary().contains("열린 팝업 글꼴 실시간 재계산")
            && AppFacts.featureSummary().contains("다운로드 진행률")
            && AppFacts.featureSummary().contains("글꼴 배율 상한 1.25×") && AppFacts.featureSummary().contains("가로 버튼 폭 420dp")
            && AppFacts.featureSummary().contains("버튼 40dp") && AppFacts.featureSummary().contains("팝업 글자 17/14sp")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.3.0 AppUpdater 버전 비교: 0.3.0 > 0.2.9 · apkFileName(0.3.0) = PayCal-0.3.0.apk",
        AppUpdater.isNewer("0.2.9", "0.3.0") && AppUpdater.isNewer("0.2.9", "v0.3.0")
            && !AppUpdater.isNewer("0.3.0", "0.3.0") && AppUpdater.compareVersions("0.3.0", "0.2.9") > 0
            && "PayCal-0.3.0.apk".equals(AppUpdater.apkFileName("0.3.0")));
    ok("v0.3.0 CHANGELOG·docs/releases/v0.3.0.md·docs/SOURCES.md 27절·README.md v0.3.0 절·6개 언어 README(v0.3.0·versionCode 30·PayCal-0.3.0.apk·docs/releases/v0.3.0.md·UpdateProgress·PRIVATE_KEY_BLOCK·isBlankColumn·verticalButtonWidthSpec·refitActiveDialogText) · 실기기 미검증",
        changelog.indexOf("## v0.3.0 —") >= 0 && changelog.indexOf("## v0.3.0 —") < changelog.indexOf("## v0.2.9 —")
        && changelog.contains("versionCode 30") && changelog.contains("PRIVATE_KEY_BLOCK") && changelog.contains("isBlankColumn")
        && changelog.contains("verticalButtonWidthSpec") && changelog.contains("refitActiveDialogText") && changelog.contains("UpdateProgress")
        && rel.contains("versionCode 30") && rel.contains("v0.3.0") && rel.contains("PayCal-0.3.0.apk")
        && rel.contains("PRIVATE_KEY_BLOCK") && rel.contains("실기기 미검증")
        && read("docs/SOURCES.md").contains("## 27. ")
        && read("README.md").contains("## v0.3.0 새 기능")
        && allReadmes030());
  }

  /**
   * v0.3.2 — 예상 급여명세서 PNG(PayslipImage·PayslipRenderer·PayslipProvider) · 월별 예상 vs 실제 입금 이력
   * (DepositHistory) · 감사 수정(DateTimeInput 24:xx · MoneyInput 포화 · ShiftSearch 특근/공휴일 추정 ·
   * PayStore CSV 삭제된 근무지·null 기간).
   */
  private static void v031Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String rendererSrc = read("src/dev/warage/paycal/PayslipRenderer.java");
    String providerSrc = read("src/dev/warage/paycal/PayslipProvider.java");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.3.1.md");
    String runTests = read("tests/run-tests.sh");

    // ---- [1] PayslipImage: 머리글·부제·꼬리말·행·부호·빈 달·음수 차감 경계
    eq("v0.3.2 PayslipImage.header", "2026년 12월 예상 급여명세서", PayslipImage.header(2026, 12));
    eq("v0.3.2 PayslipImage.header 범위 밖 보정(연 0·99999, 월 0·13)",
        "1900년 1월 예상 급여명세서|2999년 12월 예상 급여명세서",
        PayslipImage.header(0, 0) + "|" + PayslipImage.header(99999, 13));
    eq("v0.3.2 PayslipImage.subtitle: 기간·범위 조합", "정산 기간 2026-12-01 ~ 2026-12-31 · 카페|",
        PayslipImage.subtitle("2026-12-01 ~ 2026-12-31", "카페") + "|" + PayslipImage.subtitle("  ", null));
    ok("v0.3.2 PayslipImage.footer: 예상 금액 안내", PayslipImage.footer().contains("PayCal") && PayslipImage.footer().contains("예상"));

    PayData pd = new PayData();
    Workplace pw = new Workplace("w1", "카페", 0, 10320);
    pw.fivePlus = true;
    pw.taxMode = PayRules.TAX_FREELANCE;
    pw.mealAllowance = 5000;
    pd.workplaces.add(pw);
    pd.shifts.add(new Shift("s1", "w1", "2026-12-07", 540, 900, 30));  // 5.5h
    pd.shifts.add(new Shift("s2", "w1", "2026-12-08", 540, 1080, 30)); // 8.5h
    pd.shifts.add(new Shift("s3", "w1", "2026-12-09", 540, 900, 0));   // 6h → 주 20h
    PayCalculator.Result pr = PayCalculator.calculate(pd.workplaces, pd.shifts,
        LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    List<PayslipImage.Row> prows = PayslipImage.rows(pr);
    PayslipImage.Row baseRow = payslipRow(prows, "기본급");
    PayslipImage.Row grossRow = payslipRow(prows, "총지급 (세전)");
    PayslipImage.Row taxRow = payslipRow(prows, "세금 (3.3% 등)");
    PayslipImage.Row weeklyRow = payslipRow(prows, "주휴수당");
    PayslipImage.Row netRow = payslipRow(prows, "예상 실수령액");
    ok("v0.3.2 PayslipImage.rows: 지급 항목·총지급·주휴·공제(음수)·실수령액이 계산 결과와 같다",
        baseRow != null && baseRow.kind == PayslipImage.KIND_ITEM && baseRow.amount == pr.basePay
            && grossRow != null && grossRow.kind == PayslipImage.KIND_TOTAL && grossRow.amount == pr.gross
            && weeklyRow != null && weeklyRow.amount == pr.weeklyAllowance && pr.weeklyAllowance > 0
            && taxRow != null && taxRow.amount == -(pr.deductions.incomeTax + pr.deductions.localTax)
            && taxRow.amount < 0L && taxRow.amountText().startsWith("-")
            && netRow != null && netRow.kind == PayslipImage.KIND_NET && netRow.amount == pr.net
            && netRow.amountText().equals(PayRules.won(pr.net) + "원"));
    ok("v0.3.2 PayslipImage.rows: 0원 항목(고정수당·4대보험)은 줄을 만들지 않는다 · 공제 항목은 음수 · 빈 달 안내 없음",
        payslipRow(prows, "고정수당") == null && payslipRow(prows, "4대보험") == null
            && payslipRow(prows, "추가 차감 (가불 등)") == null && payslipNoteCount(prows) == 0
            && pr.deductions.pension == 0L && pr.fixedAllowance == 0L);
    ok("v0.3.2 PayslipImage.rows 첫 구역은 '지급 내역' · 총지급 다음은 '공제 내역' · 음수 공제 뒤 실수령액이 마지막",
        !prows.isEmpty() && prows.get(0).kind == PayslipImage.KIND_SECTION && prows.get(0).label.equals("지급 내역")
            && prows.get(prows.size() - 1).kind == PayslipImage.KIND_NET
            && prows.indexOf(grossRow) < prows.indexOf(payslipRow(prows, "공제 내역"))
            && payslipRow(prows, "공제 내역") != null && payslipRow(prows, "공제 내역").kind == PayslipImage.KIND_SECTION);

    ok("v0.3.2 PayslipImage.charge: 음수·0·Long.MIN_VALUE는 0(지급으로 둔갑 방지) · Long.MAX_VALUE는 -Long.MAX_VALUE",
        PayslipImage.charge(-5L) == 0L && PayslipImage.charge(0L) == 0L && PayslipImage.charge(Long.MIN_VALUE) == 0L
            && PayslipImage.charge(Long.MAX_VALUE) == -Long.MAX_VALUE && PayslipImage.charge(5000L) == -5000L);
    PayCalculator.Result neg = new PayCalculator.Result();
    neg.gross = 1_000_000L;
    neg.deduction = 30_000L;
    neg.absenceDeduct = -5_000L;
    neg.adjustDeduct = 20_000L;
    neg.net = 950_000L;
    List<PayslipImage.Row> nrows = PayslipImage.rows(neg);
    PayslipImage.Row negAbs = payslipRow(nrows, "무급휴가·결근 차감");
    PayslipImage.Row negAdd = payslipRow(nrows, "추가 차감 (가불 등)");
    PayslipImage.Row negTotal = payslipRow(nrows, "총공제");
    ok("v0.3.2 PayslipImage 음수 차감 경계: 음수 결근 차감은 줄 없음 · 추가 차감 -20,000 · 총공제 -(공제+차감) = -50,000",
        negAbs == null && negAdd != null && negAdd.amount == -20_000L
            && negTotal != null && negTotal.amount == -50_000L
            && payslipRow(nrows, "예상 실수령액").amount == 950_000L);

    List<PayslipImage.Row> nullRows = PayslipImage.rows(null);
    List<PayslipImage.Row> zeroRows = PayslipImage.rows(new PayCalculator.Result());
    ok("v0.3.2 PayslipImage.rows 빈 달(r=null·모두 0인 달): 안내 줄 하나 + 0원 합계 · 예상 실수령액 0원",
        payslipNoteCount(nullRows) == 1 && payslipRow(nullRows, "예상 실수령액").amount == 0L
            && payslipRow(nullRows, "예상 실수령액").amountText().equals("0원")
            && payslipNoteCount(zeroRows) == 1 && payslipRow(zeroRows, "총지급 (세전)").amount == 0L
            && zeroRows.get(1).kind == PayslipImage.KIND_NOTE && zeroRows.get(1).label.contains("근무 기록"));
    eq("v0.3.2 PayslipImage.amountText 음수·Long.MIN_VALUE", "-57,000원|-9,223,372,036,854,775,808원",
        PayslipImage.amountText(-57_000L) + "|" + PayslipImage.amountText(Long.MIN_VALUE));

    List<PayslipImage.Row> noneActual = PayslipImage.actualRows(1_900_000L, 0L);
    List<PayslipImage.Row> matchActual = PayslipImage.actualRows(1_900_000L, 1_900_000L);
    List<PayslipImage.Row> underActual = PayslipImage.actualRows(1_950_000L, 1_900_000L);
    List<PayslipImage.Row> overActual = PayslipImage.actualRows(1_800_000L, 1_900_000L);
    ok("v0.3.2 PayslipImage.actualRows: 입금액 0이면 없음 · 일치 0 · 덜 들어옴 -50,000 · 더 들어옴 +100,000과 이름",
        noneActual.isEmpty()
            && matchActual.size() == 3 && matchActual.get(0).kind == PayslipImage.KIND_SECTION
            && matchActual.get(1).amount == 1_900_000L && matchActual.get(2).amount == 0L
            && matchActual.get(2).label.equals("예상과 차이 (일치)")
            && underActual.get(2).amount == -50_000L && underActual.get(2).label.equals("예상과 차이 (덜 들어옴)")
            && underActual.get(2).amountText().equals("-50,000원")
            && overActual.get(2).amount == 100_000L && overActual.get(2).label.equals("예상과 차이 (더 들어옴)")
            && overActual.get(2).amountText().equals("100,000원"));

    // 글자 정리·말줄임(코드 포인트 경계)
    eq("v0.3.2 PayslipImage.clean: 줄바꿈·제어문자 → 공백, 짝 없는 서로게이트 제거, 앞뒤 공백 정리",
        "ab c|", PayslipImage.clean("a" + (char) 0xD83D + "b\nc") + "|" + PayslipImage.clean(null));
    PayslipImage.Measure m10 = s -> s.codePointCount(0, s.length()) * 10f;
    eq("v0.3.2 PayslipImage.ellipsize: 들어가면 그대로 · 넘치면 …까지 폭 안 최대 앞부분",
        "가나다|가나다…", PayslipImage.ellipsize("가나다", 30f, m10) + "|" + PayslipImage.ellipsize("가나다라마", 40f, m10));
    eq("v0.3.2 PayslipImage.ellipsize: 폭 0·음수·null measure → 빈 문자열 · …만 들어가면 … · …도 안 들어가면 빈 문자열",
        "||…|", PayslipImage.ellipsize("가나다", 0f, m10) + "|" + PayslipImage.ellipsize("가나다", 30f, null)
            + "|" + PayslipImage.ellipsize("가나다라마", 10f, m10) + "|" + PayslipImage.ellipsize("가나다라마", 5f, m10));
    String emCut = PayslipImage.ellipsize("🚇🚇🚇", 25f, m10);
    ok("v0.3.2 PayslipImage.ellipsize: 이모지(서로게이트 쌍)를 반으로 가르지 않는다 — 🚇… · 짝 없는 서로게이트 없음",
        emCut.equals("🚇…") && !hasLoneSurrogate(emCut) && PayslipImage.ellipsize(null, 30f, m10).isEmpty());

    // 치수
    eq("v0.3.2 PayslipImage 치수: 비트맵 폭 1080px · 빈 목록은 최소 높이 · 200줄은 최대 높이",
        "1080|" + PayslipImage.MIN_HEIGHT_DP + "|" + PayslipImage.MAX_HEIGHT_DP,
        PayslipImage.bitmapWidthPx() + "|" + PayslipImage.contentHeightDp(new ArrayList<PayslipImage.Row>())
            + "|" + PayslipImage.contentHeightDp(payslipManyRows(200)));
    int pH = PayslipImage.contentHeightDp(prows);
    ok("v0.3.2 PayslipImage 치수: 실제 명세서 높이는 최소~최대 안 · 비트맵 높이 = dp × 3 · 좌표(22..338)·칸 폭(이름 184·금액 124)",
        pH > PayslipImage.MIN_HEIGHT_DP && pH < PayslipImage.MAX_HEIGHT_DP
            && PayslipImage.bitmapHeightPx(prows) == pH * PayslipImage.SCALE
            && PayslipImage.leftXdp() == 22 && PayslipImage.rightXdp() == 338
            && PayslipImage.labelMaxWidthDp() == 184 && PayslipImage.amountMaxWidthDp() == 124);
    ok("v0.3.2 PayslipImage 색: 흰 종이 단색 배경·검정 글씨·실수령 줄 연회색(불투명, 그라데이션 없음)",
        PayslipImage.COLOR_BG == 0xFFFFFFFF && PayslipImage.COLOR_INK == 0xFF111111
            && (PayslipImage.COLOR_NET_BG >>> 24) == 0xFF && (PayslipImage.COLOR_LINE >>> 24) == 0xFF
            && !rendererSrc.contains("GradientDrawable") && !rendererSrc.contains("LinearGradient"));

    // 파일 이름(Provider 안전 규칙)
    eq("v0.3.2 PayslipImage.fileName", "PayCal-payslip-2026-12.png|", PayslipImage.fileName(2026, 12) + "|" + PayslipImage.fileName(2026, 13));
    ok("v0.3.2 PayslipImage.isSafeFileName: PayCal-payslip-YYYY-MM.png(월 01~12)만 · 상위 경로·.part·월 00/13·소문자 거부",
        PayslipImage.isSafeFileName("PayCal-payslip-2026-12.png")
            && PayslipImage.isSafeFileName("PayCal-payslip-2026-01.png")
            && !PayslipImage.isSafeFileName("PayCal-payslip-2026-00.png")
            && !PayslipImage.isSafeFileName("PayCal-payslip-2026-13.png")
            && !PayslipImage.isSafeFileName("PayCal-payslip-2026-12.png.part")
            && !PayslipImage.isSafeFileName("../PayCal-payslip-2026-12.png")
            && !PayslipImage.isSafeFileName("paycal-payslip-2026-12.png")
            && !PayslipImage.isSafeFileName(null));

    // Android 배선(PNG 렌더·공유·SAF 저장)
    ok("v0.3.2 PayslipRenderer: Canvas/Bitmap PNG · PayslipImage의 rows·actualRows·ellipsize 사용 · 흰 배경 · 실패 시 null·recycle",
        rendererSrc.contains("Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)")
            && rendererSrc.contains("new Canvas(bmp)")
            && rendererSrc.contains("Bitmap.CompressFormat.PNG")
            && rendererSrc.contains("PayslipImage.rows(r)") && rendererSrc.contains("PayslipImage.actualRows(expectedNet, actual)")
            && rendererSrc.contains("PayslipImage.ellipsize(") && rendererSrc.contains("bmp.recycle()")
            && rendererSrc.contains("OutOfMemoryError | RuntimeException"));
    ok("v0.3.2 PayslipProvider: 읽기 전용 · PayslipImage.isSafeFileName만 · 심링크·canonical 거부 · O_NOFOLLOW+fstat S_ISREG+dup · image/png",
        providerSrc.contains("AUTHORITY = \"dev.warage.paycal.payslips\"")
            && providerSrc.contains("MIME_PNG = \"image/png\"")
            && providerSrc.contains("if (!PayslipImage.isSafeFileName(path)) return null;")
            && providerSrc.contains("if (AppUpdater.isSymlink(dir)) return null;")
            && providerSrc.contains("if (AppUpdater.isSymlink(entry)) return null;")
            && providerSrc.contains("if (!cdir.equals(f.getParentFile())) return null;")
            && providerSrc.contains("OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC")
            && providerSrc.contains("OsConstants.S_ISREG(modeBits)")
            && providerSrc.contains("ParcelFileDescriptor.dup(fd)")
            && providerSrc.contains("throw new SecurityException(\"read-only\")")
            && providerSrc.contains("throw new UnsupportedOperationException(\"read-only provider\")"));
    ok("v0.3.2 manifest: .PayslipProvider 비공개·임시 읽기 권한만(exported=false, grantUriPermissions=true) · 권한은 2개 그대로·저장소 권한 없음",
        manifest.contains("android:name=\".PayslipProvider\"\n        android:authorities=\"dev.warage.paycal.payslips\"\n        android:exported=\"false\"\n        android:grantUriPermissions=\"true\"")
            && countOccurrences(manifest, "<uses-permission ") == 2
            && !manifest.contains("WRITE_EXTERNAL_STORAGE") && !manifest.contains("READ_EXTERNAL_STORAGE"));
    ok("v0.3.2 MainActivity 명세서 PNG: [명세서 이미지 공유]·[이미지로 저장] 버튼 · cache/payslips + PayslipProvider 임시 읽기 권한 공유 · SAF 저장",
        mainSrc.contains("Views.button(imageRow, \"명세서 이미지 공유\", this::sharePayslipImage);")
            && mainSrc.contains("Views.button(imageRow, \"이미지로 저장\", this::savePayslipImageToSaf);")
            && mainSrc.contains("send.setType(PayslipProvider.MIME_PNG);")
            && mainSrc.contains("send.putExtra(Intent.EXTRA_STREAM, uri);")
            && mainSrc.contains("send.setClipData(ClipData.newUri(getContentResolver(), \"PayCal 예상 급여명세서\", uri));")
            && mainSrc.contains("send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);")
            && mainSrc.contains("PayslipRenderer.writeCache(this, png, fileName)")
            && mainSrc.contains("PayslipRenderer.cleanupStale(this, fileName)")
            && mainSrc.contains("i.setType(PayslipProvider.MIME_PNG);")
            && mainSrc.contains("startActivityForResult(i, REQ_PAYSLIP_SAVE);")
            && mainSrc.contains("private void finishPendingPayslipExport(int resultCode, Intent result)")
            && mainSrc.contains("private byte[] readPendingPayslip()")
            && mainSrc.contains("java.nio.file.LinkOption.NOFOLLOW_LINKS")
            && mainSrc.contains("pendingExportKind = \"png\";")
            && mainSrc.contains("boolean pendingPng = \"png\".equals(pendingExportKind);")
            && mainSrc.contains("if (requestCode == REQ_PAYSLIP_SAVE) {")
            && !mainSrc.contains("MediaStore.Images.Media.insertImage"));

    // ---- [2] DepositHistory: 월별 예상 vs 실제 입금액 이력
    PayData hd = new PayData();
    Workplace hw1 = new Workplace("w1", "카페", 0, 10320);
    hw1.fivePlus = true;
    hd.workplaces.add(hw1);
    hd.shifts.add(new Shift("h1", "w1", "2026-09-10", 540, 900, 0));
    hd.shifts.add(new Shift("h2", "w1", "2026-11-10", 540, 900, 0));
    hd.shifts.add(new Shift("h3", "w1", "2026-12-10", 540, 900, 0));
    hd.shifts.add(new Shift("h4", "w1", "2026-12-20", 540, 900, 0));
    PayAdjustment ha = new PayAdjustment();
    ha.id = "a1";
    ha.workplaceId = "";
    ha.month = "2026-12";
    ha.label = "상여금";
    ha.amount = 100000;
    ha.deduct = false;
    ha.taxable = true;
    hd.adjustments.add(ha);
    LocalDate[] sepRng = PayCycle.rangeFor(2026, 9, 1);
    LocalDate[] novRng = PayCycle.rangeFor(2026, 11, 1);
    LocalDate[] decRng = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result hsep = PayCalculator.calculate(hd.workplaces, hd.shifts, sepRng[0], sepRng[1], null, hd.adjustments, "2026-09");
    PayCalculator.Result hnov = PayCalculator.calculate(hd.workplaces, hd.shifts, novRng[0], novRng[1], null, hd.adjustments, "2026-11");
    PayCalculator.Result hdec = PayCalculator.calculate(hd.workplaces, hd.shifts, decRng[0], decRng[1], null, hd.adjustments, "2026-12");
    hd.deposits.add(new Payslip.ActualDeposit("2026-09", hsep.net));
    hd.deposits.add(new Payslip.ActualDeposit("2026-11", hnov.net - 30000L));
    hd.deposits.add(new Payslip.ActualDeposit("2026-12", hdec.net + 10000L));
    hd.deposits.add(new Payslip.ActualDeposit("2025-05", 500000L));
    hd.deposits.add(new Payslip.ActualDeposit("2026-10", 0L));
    DepositHistory.History hh = DepositHistory.of(hd.workplaces, hd.shifts, hd.adjustments, hd.deposits,
        1, null, 2026, 12, DepositHistory.DEFAULT_MONTHS);
    DepositHistory.Row rDec = hh.rows.isEmpty() ? null : hh.rows.get(0);
    DepositHistory.Row rNov = hh.rows.size() > 1 ? hh.rows.get(1) : null;
    DepositHistory.Row rSep = hh.rows.size() > 2 ? hh.rows.get(2) : null;
    ok("v0.3.2 DepositHistory 행: 기록·입금이 있는 달만 최신 순(12·11·9월) · 예상 실수령액은 정산 카드와 같은 계산(+12월 상여 반영)",
        hh.rows.size() == 3 && rDec.month == 12 && rNov.month == 11 && rSep.month == 9
            && rDec.expectedNet == hdec.net && rNov.expectedNet == hnov.net && rSep.expectedNet == hsep.net
            && hdec.net == hsep.net * 2 + 100000L && hdec.gross > hsep.gross);
    ok("v0.3.2 DepositHistory 차이·tone: 12월 더 들어옴 +10,000 · 11월 덜 들어옴 -30,000 · 9월 일치 0",
        rDec.hasDeposit && rDec.actual == hdec.net + 10000L && rDec.diff == 10000L && rDec.tone == 3 && rDec.hasRecord
            && rNov.diff == -30000L && rNov.tone == 2 && rSep.diff == 0L && rSep.tone == 1
            && rDec.diffCell().equals("+10,000") && rNov.diffCell().equals("-30,000") && rSep.diffCell().equals("0")
            && rDec.expectedCell().equals(PayRules.won(hdec.net)) && rDec.actualCell().equals(PayRules.won(hdec.net + 10000L)));
    ok("v0.3.2 DepositHistory 합계: 입금 있는 3개월만 — 일치 1·덜 1·더 1 · 차액 합계 -20,000 · 예상/실제 합계 · 기간 밖 1개월",
        hh.counted == 3 && hh.matched == 1 && hh.under == 1 && hh.over == 1
            && hh.totalDiff == -20000L && hh.totalExpected == hsep.net + hnov.net + hdec.net
            && hh.totalActual == hsep.net + (hnov.net - 30000L) + (hdec.net + 10000L)
            && hh.depositsOutsideWindow == 1 && hh.hasDepositRecord());
    eq("v0.3.2 DepositHistory.summaryLine", "입금 기록 3개월 · 일치 1 · 덜 들어옴 1 · 더 들어옴 1 · 차액 합계 -20,000원", hh.summaryLine());
    ok("v0.3.2 DepositHistory.rangeLine: 최근 12개월 중 기록 3개월 · 기간 밖 입금 기록 1개월 제외 안내",
        hh.rangeLine().contains("최근 12개월 중 기록 3개월") && hh.rangeLine().contains("기간 밖 입금 기록 1개월은 제외")
            && hh.rangeLine().contains("2026년 9월~12월"));
    ok("v0.3.2 DepositHistory.contentLabel: 달·예상·실제·차이·이동 안내",
        rDec.contentLabel().contains("2026년 12월") && rDec.contentLabel().contains("실제")
            && rDec.contentLabel().contains("더 들어옴") && rDec.contentLabel().contains("이동"));
    ok("v0.3.2 DepositHistory 칸 글자: amountCell·signedCell·signedWon",
        DepositHistory.amountCell(1900000L).equals("1,900,000")
            && DepositHistory.signedCell(0L).equals("0") && DepositHistory.signedCell(5000L).equals("+5,000")
            && DepositHistory.signedCell(-50000L).equals("-50,000")
            && DepositHistory.signedWon(0L).equals("0원") && DepositHistory.signedWon(12000L).equals("+12,000원")
            && DepositHistory.signedWon(-18000L).equals("-18,000원"));
    ok("v0.3.2 DepositHistory 펼침/줄 누르기(소스): 요약·합계 늘 표시 · 접이식 표 · 줄 누르면 payYear/payMonth로 이동 · data.deposits 사용 · DEPOSIT HISTORY 섹션",
        mainSrc.contains("private void buildDepositHistoryCard(LinearLayout page)")
            && mainSrc.contains("DepositHistory.of(data.workplaces, data.shifts, data.adjustments,\n        data.deposits, startDay, payFilter, payYear, payMonth, DepositHistory.DEFAULT_MONTHS);")
            && mainSrc.contains("Views.disclosure(card, \"월별 입금 이력 표 펼치기\", \"deposit_history\", false);")
            && mainSrc.contains("payYear = row.year;\n        payMonth = row.month;\n        scrollToTopNext = true;\n        render();")
            && mainSrc.contains("historyCell(row.shortLabel(h.anchorYear)")
            && mainSrc.contains("Views.pageText(t, DepositHistory.CELL_SP);")
            && mainSrc.contains("buildDepositHistoryCard(page);")
            && mainSrc.contains("section(page, \"DEPOSIT HISTORY\", \"월별 예상 vs 실제 입금 이력\","));

    // 입금 기록이 없는 달·필터·연말(정산 시작일 25일)·윤년 2/29·범위 보정
    DepositHistory.History hNone = DepositHistory.of(hd.workplaces, hd.shifts, hd.adjustments,
        new ArrayList<Payslip.ActualDeposit>(), 1, null, 2026, 12, 12);
    ok("v0.3.2 DepositHistory 입금 기록 없음: hasDepositRecord false · 안내 문구 · 근무 달은 예상만 보이고 '—' · 합계 0",
        !hNone.hasDepositRecord() && hNone.summaryLine().equals("입금 기록 없음") && hNone.rows.size() == 3
            && hNone.counted == 0 && hNone.totalDiff == 0L && !hNone.rows.get(0).hasDeposit
            && hNone.rows.get(0).actualCell().equals("—") && hNone.rows.get(0).diffCell().equals("—")
            && hNone.rows.get(0).contentLabel().contains("입금 기록 없음")
            && DepositHistory.EMPTY_HINT.contains("실제 입금액"));

    PayData fd = new PayData();
    fd.workplaces.add(new Workplace("f1", "카페", 0, 10320));
    fd.workplaces.add(new Workplace("f2", "편의점", 0, 10320));
    fd.shifts.add(new Shift("fs1", "f1", "2026-12-10", 540, 900, 0));
    fd.shifts.add(new Shift("fs2", "f2", "2026-12-10", 540, 900, 0));
    fd.deposits.add(new Payslip.ActualDeposit("2026-12", 61920L));
    DepositHistory.History f1h = DepositHistory.of(fd.workplaces, fd.shifts, null, fd.deposits, 1, "f1", 2026, 12, 1);
    DepositHistory.History allh = DepositHistory.of(fd.workplaces, fd.shifts, null, fd.deposits, 1, null, 2026, 12, 1);
    ok("v0.3.2 DepositHistory 근무지 필터: f1만 계산 61,920원=일치 · 전체 123,840원=덜 들어옴 -61,920원",
        f1h.rows.size() == 1 && f1h.rows.get(0).expectedNet == 61_920L && f1h.rows.get(0).tone == 1
            && allh.rows.size() == 1 && allh.rows.get(0).expectedNet == 123_840L && allh.rows.get(0).tone == 2
            && allh.rows.get(0).diff == -61_920L);

    PayData cd = new PayData();
    Workplace cw = new Workplace("cw", "편의점", 0, 10320);
    cw.payStartDay = 25;
    cd.workplaces.add(cw);
    cd.shifts.add(new Shift("c1", "cw", "2026-12-26", 540, 900, 0));
    cd.shifts.add(new Shift("c2", "cw", "2027-01-10", 540, 900, 0));
    cd.shifts.add(new Shift("c3", "cw", "2027-01-26", 540, 900, 0));
    PayAdjustment ca = new PayAdjustment();
    ca.id = "ca";
    ca.workplaceId = "cw";
    ca.month = "2026-12";
    ca.label = "상여";
    ca.amount = 50000;
    ca.taxable = true;
    cd.adjustments.add(ca);
    cd.deposits.add(new Payslip.ActualDeposit("2026-12", 1000000L));
    DepositHistory.History ch = DepositHistory.of(cd.workplaces, cd.shifts, cd.adjustments, cd.deposits, 25, null, 2027, 1, 3);
    LocalDate[] cDecRng = PayCycle.rangeFor(2026, 12, 25);
    PayCalculator.Result cDec = PayCalculator.calculate(cd.workplaces, cd.shifts, cDecRng[0], cDecRng[1], null, cd.adjustments, "2026-12");
    ok("v0.3.2 DepositHistory 연말 해 넘김(시작일 25일): 12월 정산 = 12/25~1/24 · 1월 근무(c2)와 12월 상여 포함 · 1월 정산은 c3만 · 11월은 기록 없어 제외",
        ch.rows.size() == 2 && ch.rows.get(0).month == 1 && ch.rows.get(0).year == 2027 && ch.rows.get(0).hasDeposit == false
            && ch.rows.get(1).month == 12 && ch.rows.get(1).year == 2026 && ch.rows.get(1).hasDeposit
            && ch.rows.get(1).expectedNet == cDec.net && cDec.net == 173_840L
            && ch.rows.get(1).actual == 1_000_000L && ch.rows.get(1).diff == 1_000_000L - 173_840L && ch.rows.get(1).tone == 3
            && ch.rows.get(0).expectedNet == 61_920L
            && ch.rows.get(0).shortLabel(2027).equals("1월") && ch.rows.get(1).shortLabel(2027).equals("26.12")
            && ch.rangeLine().contains("2026년 12월~2027년 1월") && ch.counted == 1 && ch.over == 1);

    PayData ld = new PayData();
    Workplace lw = new Workplace("lw", "가게", 0, 10320);
    ld.workplaces.add(lw);
    ld.shifts.add(new Shift("l1", "lw", "2028-02-29", 540, 900, 0));
    ld.deposits.add(new Payslip.ActualDeposit("2028-02", 1000L));
    DepositHistory.History lh = DepositHistory.of(ld.workplaces, ld.shifts, null, ld.deposits, 0, null, 2028, 13, 0);
    PayCalculator.Result leapR = PayCalculator.calculate(ld.workplaces, ld.shifts,
        LocalDate.of(2028, 2, 1), LocalDate.of(2028, 3, 1));
    ok("v0.3.2 DepositHistory 윤년 2/29 근무·범위 보정(월 13→12, 시작일 0→1, 개월 0→12, 99→24): 2028년 2월 예상 61,920원 · 실제 1,000원 덜 들어옴",
        lh.anchorMonth == 12 && lh.anchorYear == 2028 && lh.startDay == 1 && lh.months == 12
            && lh.rows.size() == 1 && lh.rows.get(0).year == 2028 && lh.rows.get(0).month == 2
            && lh.rows.get(0).expectedNet == 61_920L && lh.rows.get(0).expectedNet == leapR.net
            && lh.rows.get(0).diff == 1000L - 61_920L && lh.rows.get(0).tone == 2
            && DepositHistory.of(ld.workplaces, ld.shifts, null, ld.deposits, 1, null, 2028, 2, 99).months == DepositHistory.MAX_MONTHS);

    // 360dp 휴대폰·태블릿 표 폭 예산
    float amtCol360 = DepositHistory.columnWidthDp(360, DepositHistory.COL_AMOUNT_WEIGHT);
    float monCol360 = DepositHistory.columnWidthDp(360, DepositHistory.COL_MONTH_WEIGHT);
    ok("v0.3.2 DepositHistory 표 360dp: 일반 금액(1,900,000 · -50,000)·달 이름(12월 · 25.12)·머리글(예상)이 칸 안에 들어간다 · 태블릿은 더 넓다",
        amtCol360 >= DepositHistory.cellTextWidthDp("1,900,000") && amtCol360 >= DepositHistory.cellTextWidthDp("-50,000")
            && amtCol360 >= DepositHistory.cellTextWidthDp("예상") && monCol360 >= DepositHistory.cellTextWidthDp("12월")
            && monCol360 >= DepositHistory.cellTextWidthDp("25.12")
            && DepositHistory.columnWidthDp(960, DepositHistory.COL_AMOUNT_WEIGHT) > amtCol360
            && DepositHistory.columnWidthDp(360, -1f) == 0f);

    // 백업 JSON·변경 지문·복원 검증과 일관성
    String encHd = PayStore.encode(hd, "2026-12-27T12:00:00+09:00");
    PayData backHd = PayStore.decode(encHd);
    DepositHistory.History bh = DepositHistory.of(backHd.workplaces, backHd.shifts, backHd.adjustments, backHd.deposits,
        1, null, 2026, 12, DepositHistory.DEFAULT_MONTHS);
    ok("v0.3.2 DepositHistory 백업 왕복 일관성: encode→decode 뒤 같은 요약·차액·실제 합계·행 수 · 입금 기록 수 유지",
        backHd.deposits.size() == hd.deposits.size() && bh.rows.size() == hh.rows.size()
            && bh.summaryLine().equals(hh.summaryLine()) && bh.totalDiff == hh.totalDiff
            && bh.totalActual == hh.totalActual && bh.matched == hh.matched && bh.under == hh.under && bh.over == hh.over);
    String sigBefore = PayStore.backupSignature(hd);
    hd.deposits.add(new Payslip.ActualDeposit("2026-08", 700000L));
    String sigAfter = PayStore.backupSignature(hd);
    hd.deposits.remove(hd.deposits.size() - 1);
    ok("v0.3.2 backupSignature: 입금액 추가·변경으로 내용 지문이 달라지고 되돌리면 같다",
        !sigBefore.equals(sigAfter) && sigBefore.equals(PayStore.backupSignature(hd)));
    BackupValidator.Result vHd = BackupValidator.validate(encHd);
    ok("v0.3.2 BackupValidator: 입금 기록 포함 백업 통과 · depositCount 5(0원·기간 밖 포함) · 중복 0",
        vHd.ok && vHd.depositCount == 5 && vHd.duplicateDeposits == 0 && vHd.droppedDeposits == 0);

    // ---- [3] 감사 수정 1: DateTimeInput.parseTime — 24시는 정각만
    ok("v0.3.2 DateTimeInput.parseTime: 24:00·2400·24시는 00:00 · 24:30·2430·24:01·24:59는 -1(00:30 둔갑 방지) · 23:59는 그대로",
        DateTimeInput.parseTime("24:00") == 0 && DateTimeInput.parseTime("2400") == 0 && DateTimeInput.parseTime("24시") == 0
            && DateTimeInput.parseTime("23:59") == 1439 && DateTimeInput.parseTime("24:30") == -1
            && DateTimeInput.parseTime("2430") == -1 && DateTimeInput.parseTime("24:01") == -1
            && DateTimeInput.parseTime("24:59") == -1 && DateTimeInput.parseTime("25:00") == -1);

    // ---- [3] 감사 수정 2: MoneyInput — 너무 큰 금액이 0으로 읽혀 입금액이 지워지던 문제
    eq("v0.3.2 MoneyInput.parse: 단위·콤마·공백이 섞여도 숫자만", 1900000L, MoneyInput.parse("1,900,000원"));
    ok("v0.3.2 MoneyInput.parse: null·빈 값·글자만 → 0 · 공백 나뉜 숫자도 이어 읽는다",
        MoneyInput.parse(null) == 0L && MoneyInput.parse("") == 0L && MoneyInput.parse("원") == 0L
            && MoneyInput.parse(" 12 345 ") == 12345L && MoneyInput.parse("0") == 0L);
    ok("v0.3.2 MoneyInput.parse 포화: 19자리 이상·long 초과는 Long.MAX_VALUE · 앞의 0은 무시 · 18자리는 그대로",
        MoneyInput.parse("99999999999999999999") == Long.MAX_VALUE
            && MoneyInput.parse("9,999,999,999,999,999,999") == Long.MAX_VALUE
            && MoneyInput.parse("000000000000000000123") == 123L
            && MoneyInput.parse("999999999999999999") == 999999999999999999L);
    ok("v0.3.2 MoneyInput.parseClamped: 한도를 넘는 입금액은 0이 아니라 상한(100,000,000원)으로 저장 · 음수는 0",
        MoneyInput.parseClamped("99999999999999999999", PayStore.MAX_ADJUSTMENT_AMOUNT) == PayStore.MAX_ADJUSTMENT_AMOUNT
            && MoneyInput.parseClamped("1,900,000", PayStore.MAX_ADJUSTMENT_AMOUNT) == 1900000L
            && MoneyInput.parseClamped("0", PayStore.MAX_ADJUSTMENT_AMOUNT) == 0L
            && MoneyInput.clamp(-5L, 100L) == 0L && MoneyInput.clamp(50L, 100L) == 50L
            && MoneyInput.clamp(500L, 100L) == 100L && MoneyInput.parseClamped("100000000000", 0L) == 0L);
    ok("v0.3.2 MainActivity.parseMoney: MoneyInput.parse에 위임 · 입금액 저장 두 곳은 그대로 MAX_ADJUSTMENT_AMOUNT로 자른다",
        mainSrc.contains("return MoneyInput.parse(raw);")
            && countOccurrences(mainSrc, "long amt = Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, parseMoney(depositEdit.getText().toString()));") == 2
            && !mainSrc.contains("catch (NumberFormatException e) {\n      return 0;\n    }\n  }\n\n  private static int parseIntOr"));

    // ---- [3] 감사 수정 3: ShiftSearch 세전 추정 — 특근·공휴일 특근
    PayData sd = new PayData();
    Workplace sw = new Workplace("sw", "카페", 0, 10320);
    sw.fivePlus = true;
    sd.workplaces.add(sw);
    sd.shifts.add(new Shift("sn1", "sw", "2026-12-01", 540, 900, 0));   // 평일 6h
    Shift sSpecial6 = new Shift("sp1", "sw", "2026-12-02", 540, 900, 0); // 평일 특근 6h
    sSpecial6.specialWork = true;
    sd.shifts.add(sSpecial6);
    Shift sSpecialHol10 = new Shift("sp2", "sw", "2026-12-25", 480, 1080, 0); // 성탄절 특근 10h
    sSpecialHol10.specialWork = true;
    sd.shifts.add(sSpecialHol10);
    sd.shifts.add(new Shift("sn2", "sw", "2026-12-28", 480, 1080, 0));   // 평일 10h(8h+연장 2h)
    PayCalculator.Result sr = PayCalculator.calculate(sd.workplaces, sd.shifts,
        LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    LocalDate sdFrom = LocalDate.of(2026, 12, 1);
    LocalDate sdTo = LocalDate.of(2027, 1, 1);
    ShiftSearch.Result qNormal6 = ShiftSearch.search(sd, sdFrom, sdTo, null, "12-01");
    ShiftSearch.Result qSpecial6 = ShiftSearch.search(sd, sdFrom, sdTo, null, "12-02");
    ShiftSearch.Result qHolSpecial10 = ShiftSearch.search(sd, sdFrom, sdTo, null, "12-25");
    ShiftSearch.Result qNormal10 = ShiftSearch.search(sd, sdFrom, sdTo, null, "12-28");
    ok("v0.3.2 ShiftSearch 세전 추정 특근(평일 6h): 기본 61,920 + 특근 0.5배 30,960 = 92,880원 — PayCalculator 하루 급여와 같다(예전 61,920원)",
        qNormal6.estimatedGross == 61_920L && qNormal6.estimatedGross == sr.day(LocalDate.of(2026, 12, 1)).pay
            && qSpecial6.estimatedGross == 92_880L && qSpecial6.estimatedGross == sr.day(LocalDate.of(2026, 12, 2)).pay
            && sr.workplace("sw").specialWorkExtra == 30_960L + 51_600L);
    ok("v0.3.2 ShiftSearch 세전 추정 공휴일 특근 10h: 특근 51,600만(공휴일 가산은 특근 시간 제외) = 154,800원 — 예전 165,120원처럼 이중 가산하지 않는다",
        qHolSpecial10.estimatedGross == 154_800L && qHolSpecial10.estimatedGross == sr.day(LocalDate.of(2026, 12, 25)).pay
            && sr.day(LocalDate.of(2026, 12, 25)).holidayExtra == 0L
            && sr.day(LocalDate.of(2026, 12, 25)).specialWorkExtra == 51_600L);
    ok("v0.3.2 ShiftSearch 세전 추정 일반 10h(연장 2h)는 그대로 113,520원 · 일반 6h 61,920원",
        qNormal10.estimatedGross == 113_520L && qNormal10.estimatedGross == sr.day(LocalDate.of(2026, 12, 28)).pay);
    PayData sdNo5 = new PayData();
    Workplace swNo5 = new Workplace("sw5", "카페", 0, 10320);
    swNo5.fivePlus = false;
    sdNo5.workplaces.add(swNo5);
    Shift sNo5 = new Shift("sp5", "sw5", "2026-12-02", 540, 900, 0);
    sNo5.specialWork = true;
    sdNo5.shifts.add(sNo5);
    PayCalculator.Result srNo5 = PayCalculator.calculate(sdNo5.workplaces, sdNo5.shifts,
        LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
    ShiftSearch.Result qNo5 = ShiftSearch.search(sdNo5, sdFrom, sdTo, null, "12-02");
    ok("v0.3.2 ShiftSearch 5인 미만 특근: 특근 가산 0원(61,920원) — PayCalculator와 같다",
        qNo5.estimatedGross == 61_920L && qNo5.estimatedGross == srNo5.day(LocalDate.of(2026, 12, 2)).pay
            && srNo5.workplace("sw5").specialWorkExtra == 0L);

    // ---- [3] 감사 수정 4: PayStore.exportCsv — 삭제된 근무지 근무·null 기간
    PayData orphan = new PayData();
    Workplace ow = new Workplace("ow", "카페", 5, 10320);
    orphan.workplaces.add(ow);
    orphan.shifts.add(new Shift("o1", "ow", "2026-12-07", 540, 900, 0));
    Shift ghostShift = new Shift("o2", "gone", "2026-12-08", 540, 900, 0);
    ghostShift.memo = "유령근무";
    orphan.shifts.add(ghostShift);
    LocalDate[] orng = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result orr = PayCalculator.calculate(orphan.workplaces, orphan.shifts, orng[0], orng[1]);
    String ocsv = PayStore.exportCsv(orphan, orr, "2026년 12월 정산");
    ok("v0.3.2 PayStore CSV 근무기록: 급여 계산과 같은 대상만 — 등록된 근무(카페 12/07)는 남고 삭제된 근무지의 근무(유령근무)는 빠진다",
        ocsv.contains("2026-12-07,월,카페") && !ocsv.contains("유령근무") && !ocsv.contains(",gone,")
            && !ocsv.contains("2026-12-08,화") && orr.workplace("ow").minutes == 360);
    PayCalculator.Result half = new PayCalculator.Result();
    half.from = LocalDate.of(2026, 12, 1);
    half.toExclusive = null;
    String halfCsv = PayStore.exportCsv(orphan, half, "기간 없음");
    ok("v0.3.2 PayStore CSV 기간이 반쪽(toExclusive null)이어도 예외 없이 기간 끝을 비우고 근무기록을 건너뛴다",
        halfCsv.contains("기간,2026-12-01,") && !halfCsv.contains("2026-12-07,월") && halfCsv.contains("예상 실수령액,0"));

    // ---- [4] 버전·문서·6개 언어 README
    ok("v0.3.2 버전: versionCode 32 / versionName 0.3.2 / USER_AGENT PayCal/0.3.2 · AppFacts 요약에 명세서 PNG·월별 입금 이력 · 권한 2개·단색·불투명·아이콘 5종",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && !manifest.contains("android:versionCode=\"30\"")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("예상 급여명세서 PNG") && AppFacts.featureSummary().contains("월별 예상 vs 실제 입금 이력")
            && AppFacts.featureSummary().contains("태블릿 세로 버튼 알약") && AppFacts.featureSummary().contains("다운로드 진행률")
            && countOccurrences(manifest, "<uses-permission ") == 2 && AppFacts.permissionCount() == 2
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.3.2 AppUpdater 버전 비교: 0.3.2 > 0.3.0 · apkFileName(0.3.2) = PayCal-0.3.2.apk",
        AppUpdater.isNewer("0.3.0", "0.3.2") && AppUpdater.isNewer("0.2.9", "v0.3.2")
            && !AppUpdater.isNewer("0.3.2", "0.3.2") && AppUpdater.compareVersions("0.3.2", "0.3.0") > 0
            && "PayCal-0.3.2.apk".equals(AppUpdater.apkFileName("0.3.2")));
    ok("v0.3.1 CHANGELOG·docs/releases/v0.3.1.md·docs/SOURCES.md 28절·README.md v0.3.1 절·신규 파일 3종 run-tests 등록",
        changelog.indexOf("## v0.3.1 —") >= 0 && changelog.indexOf("## v0.3.1 —") < changelog.indexOf("## v0.3.0 —")
            && changelog.contains("versionCode 31") && changelog.contains("PayslipImage") && changelog.contains("DepositHistory")
            && changelog.contains("MoneyInput") && changelog.contains("PayslipProvider") && changelog.contains("실기기 미검증")
            && rel.contains("versionCode 31") && rel.contains("v0.3.1") && rel.contains("PayCal-0.3.1.apk")
            && rel.contains("PayslipImage") && rel.contains("DepositHistory") && rel.contains("MoneyInput")
            && rel.contains("PayslipProvider") && rel.contains("실기기 미검증")
            && read("docs/SOURCES.md").contains("## 28. ")
            && read("README.md").contains("## v0.3.1 새 기능")
            && runTests.contains("PayslipImage.java") && runTests.contains("DepositHistory.java") && runTests.contains("MoneyInput.java")
            && allReadmes031());
  }

  private static void v032Audit() {
    String mainSrc = read("src/dev/warage/paycal/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String rendererSrc = read("src/dev/warage/paycal/PayslipRenderer.java");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.3.2.md");
    String runTests = read("tests/run-tests.sh");

    // ---- [1] WeeklyLimit — 주 40시간 / 52시간 진행
    ok("v0.3.2 WeeklyLimit 단계 경계: 2400 OK · 2401 연장 주의 · 2879 연장 주의 · 2880 근접 · 3119 근접 · 3120 초과(도달) · 3121 초과",
        WeeklyLimit.levelOf(0) == WeeklyLimit.LEVEL_OK && WeeklyLimit.levelOf(2400) == WeeklyLimit.LEVEL_OK
            && WeeklyLimit.levelOf(2401) == WeeklyLimit.LEVEL_OVER40 && WeeklyLimit.levelOf(2879) == WeeklyLimit.LEVEL_OVER40
            && WeeklyLimit.levelOf(2880) == WeeklyLimit.LEVEL_NEAR52 && WeeklyLimit.levelOf(3119) == WeeklyLimit.LEVEL_NEAR52
            && WeeklyLimit.levelOf(3120) == WeeklyLimit.LEVEL_OVER52 && WeeklyLimit.levelOf(3121) == WeeklyLimit.LEVEL_OVER52
            && WeeklyLimit.LIMIT_40 == 2400 && WeeklyLimit.LIMIT_52 == 3120 && WeeklyLimit.NEAR_MARGIN == 240);
    eq("v0.3.2 WeeklyLimit 40시간 눈금(52시간 막대 위 77%)", 77, WeeklyLimit.WeekProgress.percent40Mark());

    PayData wd = new PayData();
    Workplace ww = new Workplace("w1", "카페", 0, 10320);
    ww.fivePlus = false;
    wd.workplaces.add(ww);
    Workplace wArch = new Workplace("w2", "편의점", 1, 10320);
    wArch.archived = true;
    wd.workplaces.add(wArch);
    // 12/21(월)~12/25(금) 하루 8시간(휴게 1시간) = 40시간 정확히
    for (int i = 0; i < 5; i++) wd.shifts.add(new Shift("d" + i, "w1", "2026-12-2" + (1 + i), 540, 1080, 60));
    WeeklyLimit.WeekProgress wp40 = WeeklyLimit.of(wd.shifts, wd.workplaces, LocalDate.of(2026, 12, 23), null);
    ok("v0.3.2 WeeklyLimit 5일 × 8h = 40시간 정확히 → OK · 막대 77% · 40h/52h 표시 · 경고 없음",
        wp40.minutes == 2400 && wp40.workedDays == 5 && wp40.level == WeeklyLimit.LEVEL_OK && wp40.percentOf52() == 77
            && !wp40.warning() && wp40.badge().isEmpty() && wp40.barLabel().equals("40h / 52h")
            && wp40.weekStart.equals(LocalDate.of(2026, 12, 21)) && wp40.weekEnd.equals(LocalDate.of(2026, 12, 27))
            && wp40.rangeLabel().equals("12/21~12/27")
            && wp40.headline().equals("이번 주 40h · 40시간까지 0h 남음")
            && wp40.over40Minutes() == 0 && wp40.remainingTo40Minutes() == 0 && wp40.remainingTo52Minutes() == 720);
    wd.shifts.add(new Shift("d5", "w1", "2026-12-26", 540, 900, 0)); // +6h = 46h
    WeeklyLimit.WeekProgress wp46 = WeeklyLimit.of(wd.shifts, wd.workplaces, LocalDate.of(2026, 12, 27), null);
    ok("v0.3.2 WeeklyLimit 46시간 → 연장 주의 배지 · 40시간 초과 6h · 52시간까지 6h 남음 · 88%",
        wp46.minutes == 2760 && wp46.level == WeeklyLimit.LEVEL_OVER40 && !wp46.warning()
            && wp46.badge().equals("연장 주의 (40시간 초과)") && wp46.over40Minutes() == 360
            && wp46.remainingTo52Minutes() == 360 && wp46.percentOf52() == 88 && wp46.workedDays == 6
            && wp46.headline().equals("이번 주 46h · 40시간 초과 6h · 52시간까지 6h 남음")
            && wp46.accessibilityLabel().contains("연장 주의"));
    wd.shifts.add(new Shift("d6", "w1", "2026-12-27", 540, 900, 0)); // +6h = 52h 정확히
    WeeklyLimit.WeekProgress wp52 = WeeklyLimit.of(wd.shifts, wd.workplaces, LocalDate.of(2026, 12, 21), null);
    ok("v0.3.2 WeeklyLimit 48시간 이상 근접(49h·51h 경계)과 정확히 52시간 → '52시간 도달' · 위험 배지 · 막대 100%",
        WeeklyLimit.levelOf(2940) == WeeklyLimit.LEVEL_NEAR52 && WeeklyLimit.levelOf(3060) == WeeklyLimit.LEVEL_NEAR52
            && wp52.minutes == 3120 && wp52.level == WeeklyLimit.LEVEL_OVER52 && wp52.warning()
            && wp52.badge().equals("52시간 도달") && wp52.percentOf52() == 100 && wp52.over52Minutes() == 0
            && wp52.headline().contains("도달") && wp52.accessibilityLabel().contains("52시간 도달"));
    wd.shifts.add(new Shift("d7", "w1", "2026-12-27", 1080, 1140, 0)); // +1h = 53h
    WeeklyLimit.WeekProgress wp53 = WeeklyLimit.of(wd.shifts, wd.workplaces, LocalDate.of(2026, 12, 27), null);
    ok("v0.3.2 WeeklyLimit 53시간 → '52시간 초과' · 초과 1h · 막대 100% 고정 · 같은 날 두 근무도 합산",
        wp53.minutes == 3180 && wp53.level == WeeklyLimit.LEVEL_OVER52 && wp53.badge().equals("52시간 초과")
            && wp53.over52Minutes() == 60 && wp53.percentOf52() == 100 && wp53.headline().contains("52시간 초과 1h")
            && WeeklyLimit.of(null, null, null, null).minutes == 0);

    // 자정 넘김 · 주 경계 — 일요일 22:00~월요일 02:00
    PayData od = new PayData();
    Workplace ow = new Workplace("ow", "가게", 0, 10320);
    od.workplaces.add(ow);
    Shift sunNight = new Shift("on", "ow", "2026-12-27", 22 * 60, 26 * 60, 0);
    od.shifts.add(sunNight);
    WeeklyLimit.WeekProgress wpSun = WeeklyLimit.of(od.shifts, od.workplaces, LocalDate.of(2026, 12, 23), null);
    WeeklyLimit.WeekProgress wpMon = WeeklyLimit.of(od.shifts, od.workplaces, LocalDate.of(2026, 12, 28), null);
    ok("v0.3.2 WeeklyLimit 자정 넘김: 일 22:00~월 02:00(휴게 0) → 일요일 주 120분 · 월요일 주 120분 (합 240=workedMinutes)",
        sunNight.workedMinutes() == 240 && wpSun.minutes == 120 && wpSun.workedDays == 1
            && wpMon.minutes == 120 && wpMon.workedDays == 1 && wpMon.weekStart.equals(LocalDate.of(2026, 12, 28))
            && wpSun.minutes + wpMon.minutes == sunNight.workedMinutes());
    sunNight.breakMinutes = 30; // 일 22:30~월 02:00 (210분) → 일요일 주 90분 · 월요일 주 120분
    WeeklyLimit.WeekProgress wpSunB = WeeklyLimit.of(od.shifts, od.workplaces, LocalDate.of(2026, 12, 23), null);
    WeeklyLimit.WeekProgress wpMonB = WeeklyLimit.of(od.shifts, od.workplaces, LocalDate.of(2026, 12, 28), null);
    ok("v0.3.2 WeeklyLimit 자정 넘김+휴게 30분: 시작 쪽(일)에서 먼저 빠져 90+120=210=workedMinutes",
        wpSunB.minutes == 90 && wpMonB.minutes == 120 && wpSunB.minutes + wpMonB.minutes == sunNight.workedMinutes()
            && wpSunB.workedDays == 1 && wpMonB.workedDays == 1);

    // 제외·포함 규칙
    PayData xd = new PayData();
    Workplace xw1 = new Workplace("w1", "카페", 0, 10320);
    Workplace xw2 = new Workplace("w2", "편의점", 1, 10320);
    xw2.archived = true;
    xd.workplaces.add(xw1);
    xd.workplaces.add(xw2);
    xd.shifts.add(new Shift("x1", "w1", "2026-12-21", 540, 900, 0)); // 6h 정상
    Shift abs = new Shift("x2", "w1", "2026-12-22", 540, 900, 0);
    abs.absent = true;
    xd.shifts.add(abs);
    Shift lv = new Shift("x3", "w1", "2026-12-23", 540, 900, 0);
    lv.leaveType = Shift.LEAVE_ANNUAL;
    xd.shifts.add(lv);
    xd.shifts.add(new Shift("x4", "gone", "2026-12-24", 540, 900, 0)); // 등록되지 않은 근무지
    xd.shifts.add(new Shift("x5", "w2", "2026-12-25", 540, 900, 0));   // 보관 근무지 — 그대로 센다
    WeeklyLimit.WeekProgress wx = WeeklyLimit.of(xd.shifts, xd.workplaces, LocalDate.of(2026, 12, 24), null);
    WeeklyLimit.WeekProgress wx1 = WeeklyLimit.of(xd.shifts, xd.workplaces, LocalDate.of(2026, 12, 24), "w1");
    WeeklyLimit.WeekProgress wx2 = WeeklyLimit.of(xd.shifts, xd.workplaces, LocalDate.of(2026, 12, 24), "w2");
    ok("v0.3.2 WeeklyLimit 제외/포함: 결근·연차·삭제된 근무지 제외 · 보관 근무지 포함(12h) · 근무지 필터(6h/6h)",
        wx.minutes == 720 && wx.workedDays == 2 && wx.shiftCount == 2
            && wx1.minutes == 360 && wx2.minutes == 360 && wx1.workedDays == 1);

    // 해 넘김 주 · 윤년 주
    PayData yd = new PayData();
    Workplace yw = new Workplace("yw", "가게", 0, 10320);
    yd.workplaces.add(yw);
    yd.shifts.add(new Shift("y1", "yw", "2026-12-31", 540, 900, 0));
    yd.shifts.add(new Shift("y2", "yw", "2027-01-01", 540, 900, 0));
    yd.shifts.add(new Shift("y3", "yw", "2028-02-28", 540, 900, 0));
    yd.shifts.add(new Shift("y4", "yw", "2028-02-29", 540, 900, 0));
    yd.shifts.add(new Shift("y5", "yw", "2028-03-01", 540, 900, 0));
    WeeklyLimit.WeekProgress wy = WeeklyLimit.of(yd.shifts, yd.workplaces, LocalDate.of(2027, 1, 2), null);
    WeeklyLimit.WeekProgress wleap = WeeklyLimit.of(yd.shifts, yd.workplaces, LocalDate.of(2028, 2, 29), null);
    ok("v0.3.2 WeeklyLimit 해 넘김 주(2026-12-28~2027-01-03): 12/31+1/1 = 12h · 윤년 주(2028-02-28~03-05): 2/28·2/29·3/1 = 3일 18h",
        wy.weekStart.equals(LocalDate.of(2026, 12, 28)) && wy.weekEnd.equals(LocalDate.of(2027, 1, 3))
            && wy.minutes == 720 && wy.workedDays == 2
            && wleap.weekStart.equals(LocalDate.of(2028, 2, 28)) && wleap.weekEnd.equals(LocalDate.of(2028, 3, 5))
            && wleap.minutes == 1080 && wleap.workedDays == 3);

    // ---- [2] Workplace.archived — 보관·백업·지문·검증
    PayData ad = new PayData();
    ad.templates.addAll(ShiftTemplate.defaults());
    Workplace aw = new Workplace("w1", "카페", 0, 10320);
    ad.workplaces.add(aw);
    ad.shifts.add(new Shift("a1", "w1", "2026-12-10", 540, 900, 0));
    ok("v0.3.2 Workplace.archived 기본 false · payPeriodMode 기본 \"\"", !aw.archived && aw.payPeriodMode.equals("")
        && !aw.isArchived() && aw.payPeriodLabel().equals("매월 1일~말일") && new Workplace().archived == false);
    String encOff = PayStore.encode(ad, "2026-12-27T12:00:00+09:00");
    String sigOff = PayStore.backupSignature(ad);
    ok("v0.3.2 archived 기본값이면 encode에 archived·payPeriodMode 키를 생략(예전 백업·지문 그대로)",
        !encOff.contains("archived") && !encOff.contains("payPeriodMode") && !encOff.contains("prev16"));
    aw.archived = true;
    String encOn = PayStore.encode(ad, "2026-12-27T12:00:00+09:00");
    String sigOn = PayStore.backupSignature(ad);
    PayData backAd = PayStore.decode(encOn);
    ok("v0.3.2 archived=true → \"archived\":true 저장 · backupSignature 변화 · decode 왕복 · copy 유지",
        encOn.contains("\"archived\":true") && !sigOff.equals(sigOn)
            && backAd.workplace("w1").archived && backAd.workplace("w1").copy().archived
            && sigOn.equals(PayStore.backupSignature(backAd)));
    backAd.workplace("w1").archived = false;
    ok("v0.3.2 archived=false로 되돌리면 지문이 원래대로",
        sigOff.equals(PayStore.backupSignature(backAd)) && backAd.shifts.size() == 1);
    aw.payPeriodMode = PayPeriod.MODE_PREV16;
    aw.payStartDay = 16;
    String encPm = PayStore.encode(ad, "2026-12-27T12:00:00+09:00");
    PayData backPm = PayStore.decode(encPm);
    ok("v0.3.2 payPeriodMode=prev16 저장·왕복·copy · payStartDay 16 유지",
        encPm.contains("\"payPeriodMode\":\"prev16\"") && backPm.workplace("w1").payPeriodMode.equals("prev16")
            && backPm.workplace("w1").payStartDay == 16 && backPm.workplace("w1").copy().payPeriodMode.equals("prev16")
            && backPm.workplace("w1").payPeriodLabel().equals("전월 16일~당월 15일"));
    BackupValidator.Result vAd = BackupValidator.validate(encPm);
    ok("v0.3.2 BackupValidator: 보관 1곳·prev16 프리셋 백업 통과 · 요약에 '보관 근무지 1곳' · 경고 없음",
        vAd.ok && vAd.archivedWorkplaces == 1 && vAd.periodModeBad == 0 && !vAd.hasWarnings()
            && vAd.summaryText().contains("보관 근무지 1곳"));
    BackupValidator.Result vBadArch = BackupValidator.validate(encPm.replace("\"archived\":true", "\"archived\":\"yes\""));
    ok("v0.3.2 BackupValidator: archived가 true/false가 아니면 경고 · 'yes'는 보관 아님",
        vBadArch.ok && vBadArch.hasWarnings() && vBadArch.archivedWorkplaces == 0 && !vBadArch.data.workplace("w1").archived
            && vBadArch.warningText().contains("archived"));
    BackupValidator.Result vBadPm = BackupValidator.validate(encPm.replace("\"payPeriodMode\":\"prev16\"", "\"payPeriodMode\":\"weekly\""));
    ok("v0.3.2 BackupValidator: 알 수 없는 payPeriodMode는 기본 모드로 보정하고 경고",
        vBadPm.ok && vBadPm.periodModeBad == 1 && vBadPm.warningText().contains("payPeriodMode")
            && vBadPm.data.workplace("w1").payPeriodMode.equals(""));
    // 보관이 계산·CSV를 바꾸지 않는다
    PayData calcOff = ad.copy();
    calcOff.workplace("w1").archived = false;
    PayData calcOn = ad.copy();
    calcOn.workplace("w1").archived = true;
    calcOn.workplace("w1").payPeriodMode = "";
    calcOn.workplace("w1").payStartDay = 1;
    LocalDate[] arng = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result rOff = PayCalculator.calculate(calcOff.workplaces, calcOff.shifts, arng[0], arng[1]);
    PayCalculator.Result rOn = PayCalculator.calculate(calcOn.workplaces, calcOn.shifts, arng[0], arng[1]);
    String csvOn = PayStore.exportCsv(calcOn, rOn, "2026년 12월 정산");
    ok("v0.3.2 보관은 과거 기록 계산·CSV를 바꾸지 않는다: 같은 실수령·세전·근무시간 · CSV에 근무지·근무 남음",
        rOff.net == rOn.net && rOff.gross == rOn.gross && rOff.minutes == rOn.minutes && rOff.net > 0
            && csvOn.contains("2026-12-10,목,카페") && csvOn.contains("카페"));
    ok("v0.3.2 MainActivity 보관 UI: [보관]/[복구] 버튼·보관됨·(보관) 필터 칩·기본 근무지 이동·선택 목록에서 숨김(새 근무·휴가·출근)",
        mainSrc.contains("Button archiveBtn = smallButton(w.archived ? \"복구\" : \"보관\", false, () -> toggleArchiveWorkplace(w));")
            && mainSrc.contains("private void toggleArchiveWorkplace(final Workplace w)")
            && mainSrc.contains("w.archived = !w.archived;")
            && mainSrc.contains("(w.archived ? \" · 보관됨\" : \"\")")
            && mainSrc.contains("w.archived ? w.name + \" (보관)\" : w.name")
            && mainSrc.contains("private List<Workplace> selectableWorkplaces(String keepId)")
            && mainSrc.contains("final List<Workplace> wChoices = selectableWorkplaces(existing != null ? existing.workplaceId : null);")
            && mainSrc.contains("final List<Workplace> leaveWorkplaces = selectableWorkplaces(isNew ? null : existing.workplaceId);")
            && mainSrc.contains("List<Workplace> workplaces = selectableWorkplaces(null);")
            && mainSrc.contains("if (w != null && w.archived) w = null;")
            && mainSrc.contains("if (w.id.equals(activeWorkplaceId)) activeWorkplaceId = firstOpenWorkplaceId();"));

    // ---- [3] PayPeriod — 정산 기간 프리셋
    LocalDate[] pPrev16 = PayPeriod.rangeFor(2026, 12, 16, PayPeriod.MODE_PREV16);
    LocalDate[] pPrev16Jan = PayPeriod.rangeFor(2027, 1, 16, PayPeriod.MODE_PREV16);
    LocalDate[] pPrev16Leap = PayPeriod.rangeFor(2028, 3, 16, PayPeriod.MODE_PREV16);
    LocalDate[] pMonth = PayPeriod.rangeFor(2026, 12, 1, "");
    LocalDate[] pCustom = PayPeriod.rangeFor(2026, 12, 25, "");
    ok("v0.3.2 PayPeriod: 전월 16일~당월 15일 → 12월=11/16~12/15 · 1월=전년 12/16~1/15 · 윤년 2028-03=2/16~3/15(2/29 포함)",
        pPrev16[0].equals(LocalDate.of(2026, 11, 16)) && pPrev16[1].equals(LocalDate.of(2026, 12, 16))
            && PayCycle.rangeLabel(pPrev16[0], pPrev16[1]).equals("2026-11-16 ~ 2026-12-15")
            && pPrev16Jan[0].equals(LocalDate.of(2026, 12, 16)) && pPrev16Jan[1].equals(LocalDate.of(2027, 1, 16))
            && pPrev16Leap[0].equals(LocalDate.of(2028, 2, 16)) && pPrev16Leap[1].equals(LocalDate.of(2028, 3, 16))
            && pPrev16Leap[1].minusDays(1).equals(LocalDate.of(2028, 3, 15)));
    ok("v0.3.2 PayPeriod 기본·사용자 지정은 기존 규칙 그대로: 12월 12/1~12/31 · 시작일 25일 12/25~1/24 · 범위 밖 월 보정",
        pMonth[0].equals(LocalDate.of(2026, 12, 1)) && pMonth[1].equals(LocalDate.of(2027, 1, 1))
            && pCustom[0].equals(LocalDate.of(2026, 12, 25)) && pCustom[1].equals(LocalDate.of(2027, 1, 25))
            && PayPeriod.rangeFor(2026, 0, 1, "")[0].equals(PayPeriod.rangeFor(2026, 1, 1, "")[0])
            && PayPeriod.rangeFor(2026, 13, 1, "")[1].equals(PayPeriod.rangeFor(2026, 12, 1, "")[1]));
    eq("v0.3.2 PayPeriod.compactRange", "11/16 ~ 12/15|12/1 ~ 12/31|12/25 ~ 1/24|",
        PayPeriod.compactRange(pPrev16[0], pPrev16[1]) + "|" + PayPeriod.compactRange(pMonth[0], pMonth[1])
            + "|" + PayPeriod.compactRange(pCustom[0], pCustom[1]) + "|" + PayPeriod.compactRange(pMonth[0], null));
    eq("v0.3.2 PayPeriod.periodLine", "12월 정산 기간 · 11/16 ~ 12/15 (전월 16일~당월 15일)",
        PayPeriod.periodLine(2026, 12, 16, PayPeriod.MODE_PREV16));
    ok("v0.3.2 PayPeriod 프리셋 변환·설명·모드 정리",
        PayPeriod.presetOf(1, "").equals(PayPeriod.PRESET_MONTH) && PayPeriod.presetOf(16, "prev16").equals(PayPeriod.PRESET_PREV16)
            && PayPeriod.presetOf(1, "prev16").equals(PayPeriod.PRESET_PREV16) && PayPeriod.presetOf(25, "").equals(PayPeriod.PRESET_CUSTOM)
            && PayPeriod.startDayForPreset(PayPeriod.PRESET_MONTH, 25) == 1
            && PayPeriod.startDayForPreset(PayPeriod.PRESET_PREV16, 25) == 16
            && PayPeriod.startDayForPreset(PayPeriod.PRESET_CUSTOM, 25) == 25
            && PayPeriod.modeForPreset(PayPeriod.PRESET_PREV16).equals("prev16")
            && PayPeriod.modeForPreset(PayPeriod.PRESET_MONTH).equals("")
            && PayPeriod.normalizeMode("prev16").equals("prev16") && PayPeriod.normalizeMode("x").equals("")
            && PayPeriod.normalizeMode(null).equals("")
            && PayPeriod.describe(1, "").equals("매월 1일~말일")
            && PayPeriod.describe(16, "prev16").equals("전월 16일~당월 15일")
            && PayPeriod.describe(25, "").equals("매월 25일~다음 달 24일")
            && PayPeriod.contains(pPrev16, LocalDate.of(2026, 11, 16)) && PayPeriod.contains(pPrev16, LocalDate.of(2026, 12, 15))
            && !PayPeriod.contains(pPrev16, LocalDate.of(2026, 12, 16))
            && PayPeriod.PRESET_MONTH.equals(PayPeriod.presetOf(1, null)));

    // DepositHistory·RecentMonths가 prev16 기간으로 계산
    PayData pdh = new PayData();
    Workplace pw16 = new Workplace("p1", "카페", 0, 10320);
    pw16.payStartDay = 16;
    pw16.payPeriodMode = PayPeriod.MODE_PREV16;
    pdh.workplaces.add(pw16);
    pdh.shifts.add(new Shift("p1", "p1", "2026-11-20", 540, 900, 0)); // 12월 기간(11/16~12/15)
    pdh.shifts.add(new Shift("p2", "p1", "2026-12-10", 540, 900, 0)); // 12월 기간
    pdh.shifts.add(new Shift("p3", "p1", "2026-12-20", 540, 900, 0)); // 1월 기간(12/16~1/15)
    pdh.deposits.add(new Payslip.ActualDeposit("2026-12", 123840L));
    DepositHistory.History dh16 = DepositHistory.of(pdh.workplaces, pdh.shifts, null, pdh.deposits,
        16, PayPeriod.MODE_PREV16, null, 2026, 12, 2);
    DepositHistory.History dh16Jan = DepositHistory.of(pdh.workplaces, pdh.shifts, null, pdh.deposits,
        16, PayPeriod.MODE_PREV16, null, 2027, 1, 2);
    LocalDate[] r16 = PayPeriod.rangeFor(2026, 12, 16, PayPeriod.MODE_PREV16);
    PayCalculator.Result exp16 = PayCalculator.calculate(pdh.workplaces, pdh.shifts, r16[0], r16[1]);
    ok("v0.3.2 DepositHistory prev16: 12월 기간=11/16~12/15에 11/20·12/10만(2건 123,840원) · 12/20은 1월 기간 · 행 기간 표시",
        dh16.rows.size() == 1 && dh16.rows.get(0).month == 12 && dh16.rows.get(0).expectedNet == 123840L
            && dh16.rows.get(0).expectedNet == exp16.net && dh16.rows.get(0).tone == 1 && dh16.matched == 1
            && dh16.rows.get(0).periodLabel.equals("11/16 ~ 12/15")
            && dh16.periodLine().equals("내 정산 기간 · 12월 11/16 ~ 12/15 (전월 16일~당월 15일)")
            && dh16Jan.rows.size() == 2 && dh16Jan.rows.get(0).month == 1 && dh16Jan.rows.get(0).year == 2027
            && dh16Jan.rows.get(0).expectedNet == 61920L && dh16Jan.rows.get(0).periodLabel.equals("12/16 ~ 1/15")
            && dh16Jan.rows.get(1).month == 12 && dh16Jan.rows.get(1).hasDeposit);
    RecentMonths.Trend rt16 = RecentMonths.of(pdh.workplaces, pdh.shifts, 16, PayPeriod.MODE_PREV16, null, 2026, 12, 2);
    ok("v0.3.2 RecentMonths prev16: 12월 달(11/16~12/15) 2건 12h·123,840원 · 11월 달(10/16~11/15) 기록 없음",
        rt16.months.size() == 2 && rt16.months.get(1).month == 12 && rt16.months.get(1).minutes == 720
            && rt16.months.get(1).net == 123840L && rt16.months.get(0).month == 11 && !rt16.months.get(0).hasRecord());
    ok("v0.3.2 MainActivity 정산 기간: PayPeriod.rangeFor 사용 · 프리셋 칩·미리보기·기간 표시(제목·명세서·입금 이력)",
        mainSrc.contains("private String payPeriodModeFor(Workplace filterWorkplace)")
            && mainSrc.contains("LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, startDay, periodMode);")
            && mainSrc.contains("PayPeriod.rangeFor(payYear, payMonth, startDay, payPeriodModeFor(filterW))")
            && mainSrc.contains("final String[] presetKeys = {PayPeriod.PRESET_MONTH, PayPeriod.PRESET_PREV16, PayPeriod.PRESET_CUSTOM};")
            && mainSrc.contains("PayPeriod.presetLabel(key)")
            && mainSrc.contains("periodPreview.setText(\"이번 정산(\" + payMonth + \"월) → \"")
            && mainSrc.contains("PayPeriod.isPrev16(periodMode)")
            && mainSrc.contains("TextView periodHead = textLabel(\"정산 기간 \" + PayPeriod.compactRange(r.from, r.toExclusive)")
            && mainSrc.contains("TextView periodHead = textLabel(h.periodLine()")
            && mainSrc.contains("w.payPeriodMode = periodMode;")
            && mainSrc.contains("PayPeriod.PRESET_PREV16"));

    // ---- [4] PatternFill — 반복 패턴 한 번에 채우기
    PayData pf = new PayData();
    Workplace pfW1 = new Workplace("w1", "카페", 0, 10320);
    Workplace pfW2 = new Workplace("w2", "편의점", 1, 10320);
    pf.workplaces.add(pfW1);
    pf.workplaces.add(pfW2);
    pf.shifts.add(new Shift("s1", "w1", "2026-12-29", 600, 900, 0));
    pf.shifts.add(new Shift("s9", "w2", "2026-12-30", 600, 900, 0));
    PatternFill.Plan plan = new PatternFill.Plan();
    plan.workplaceId = "w1";
    plan.weekdays = new boolean[] {true, true, true, true, true, false, false};
    plan.from = LocalDate.of(2026, 12, 28);
    plan.toInclusive = LocalDate.of(2027, 1, 10);
    plan.startMin = 9 * 60;
    plan.endMin = 15 * 60;
    plan.breakMinutes = 30;
    plan.memo = "오픈";
    eq("v0.3.2 PatternFill.countDays: 12/28~1/10 월~금 2주 = 10일", 10, PatternFill.countDays(plan));
    PatternFill.Outcome pfOut = PatternFill.apply(pf, plan);
    int pfAdded = 0, pfBad = 0;
    for (Shift s : pf.shifts) {
      if ("w1".equals(s.workplaceId) && !s.id.equals("s1")) {
        pfAdded++;
        if (s.startMin != 540 || s.endMin != 900 || s.breakMinutes != 30 || !"오픈".equals(s.memo)) pfBad++;
      }
    }
    ok("v0.3.2 PatternFill: 월~금 2주 중 기존 근무 있는 12/29는 건너뛰고 9건 추가 · 시각·휴게·메모·새 id · 다른 근무지 근무 그대로",
        pfOut.added == 9 && pfOut.skipped == 1 && pfOut.replaced == 0 && pfOut.invalid == 0 && pfOut.total() == 10
            && pfAdded == 9 && pfBad == 0 && pf.shifts.contains(pf.shift("s1")) && pf.shift("s1").startMin == 600
            && pf.shifts.contains(pf.shift("s9")) && pfOut.summary(false).equals("근무 9건 추가 · 건너뜀 1건"));
    plan.overwrite = true;
    PatternFill.Outcome pfOver = PatternFill.apply(pf, plan);
    int w1On29 = 0;
    for (Shift s : pf.shifts) if ("w1".equals(s.workplaceId) && "2026-12-29".equals(s.date)) w1On29++;
    boolean pat29 = false;
    for (Shift s : pf.shifts) if ("w1".equals(s.workplaceId) && "2026-12-29".equals(s.date) && s.startMin == 540) pat29 = true;
    ok("v0.3.2 PatternFill 덮어쓰기: 그 근무지 기존 근무(수동 s1 포함)를 지우고 패턴 하나로 교체(10일) · 다른 근무지 그대로 · 12/29는 1건",
        pfOver.added == 0 && pfOver.replaced == 10 && pfOver.skipped == 0 && w1On29 == 1 && pat29
            && pf.shift("s1") == null && pf.shift("s9") != null && pfOver.summary(false).startsWith("근무 0건 추가 · 덮어씀 10건"));

    // 정기 휴무 채우기 + 중복 건너뜀 + 휴무일 출근 → 특근
    PayData ofd = new PayData();
    Workplace ofW = new Workplace("w1", "카페", 0, 10320);
    ofd.workplaces.add(ofW);
    ofd.leaves.add(new LeaveEntry("lv1", "w1", "2026-12-09", LeaveEntry.KIND_REGULAR));
    PatternFill.Plan offPlan = new PatternFill.Plan();
    offPlan.workplaceId = "w1";
    offPlan.weekdays = new boolean[] {false, false, true, false, false, false, false}; // 수요일
    offPlan.from = LocalDate.of(2026, 12, 1);
    offPlan.toInclusive = LocalDate.of(2026, 12, 31);
    offPlan.offDay = true;
    PatternFill.Outcome offOut = PatternFill.apply(ofd, offPlan);
    ok("v0.3.2 PatternFill 정기 휴무: 12월 수요일 5일 중 이미 있는 12/9는 건너뛰고 4일 기록 · 근무는 안 만듦",
        offOut.added == 4 && offOut.skipped == 1 && ofd.leaves.size() == 5 && ofd.shifts.isEmpty()
            && offOut.summary(true).equals("정기 휴무 4일 기록 · 건너뜀 1일"));
    PatternFill.Plan workOnOff = new PatternFill.Plan();
    workOnOff.workplaceId = "w1";
    workOnOff.weekdays = new boolean[] {false, false, true, false, false, false, false};
    workOnOff.from = LocalDate.of(2026, 12, 9);
    workOnOff.toInclusive = LocalDate.of(2026, 12, 9);
    workOnOff.startMin = 9 * 60;
    workOnOff.endMin = 15 * 60;
    PatternFill.Outcome woo = PatternFill.apply(ofd, workOnOff);
    ok("v0.3.2 PatternFill 휴무일 출근: 정기 휴무가 있는 날에 채운 근무는 특근(specialWork) 표시",
        woo.added == 1 && ofd.shifts.size() == 1 && ofd.shifts.get(0).specialWork && "2026-12-09".equals(ofd.shifts.get(0).date));

    // 무효 입력은 아무것도 바꾸지 않는다
    PayData badData = new PayData();
    badData.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    int beforeShifts = badData.shifts.size(), beforeLeaves = badData.leaves.size();
    PatternFill.Plan noDay = new PatternFill.Plan();
    noDay.workplaceId = "w1"; noDay.weekdays = new boolean[7];
    noDay.from = LocalDate.of(2026, 12, 1); noDay.toInclusive = LocalDate.of(2026, 12, 10);
    PatternFill.Plan rev = new PatternFill.Plan();
    rev.workplaceId = "w1"; rev.weekdays = new boolean[] {true, true, true, true, true, true, true};
    rev.from = LocalDate.of(2026, 12, 10); rev.toInclusive = LocalDate.of(2026, 12, 1);
    PatternFill.Plan noW = new PatternFill.Plan();
    noW.workplaceId = "nope"; noW.weekdays = new boolean[] {true, true, true, true, true, true, true};
    noW.from = LocalDate.of(2026, 12, 1); noW.toInclusive = LocalDate.of(2026, 12, 10);
    PatternFill.Plan sameTime = new PatternFill.Plan();
    sameTime.workplaceId = "w1"; sameTime.weekdays = new boolean[] {true, true, true, true, true, true, true};
    sameTime.from = LocalDate.of(2026, 12, 1); sameTime.toInclusive = LocalDate.of(2026, 12, 2);
    sameTime.startMin = 540; sameTime.endMin = 540;
    PatternFill.Plan longBreak = new PatternFill.Plan();
    longBreak.workplaceId = "w1"; longBreak.weekdays = new boolean[] {true, true, true, true, true, true, true};
    longBreak.from = LocalDate.of(2026, 12, 1); longBreak.toInclusive = LocalDate.of(2026, 12, 2);
    longBreak.startMin = 540; longBreak.endMin = 600; longBreak.breakMinutes = 60;
    ok("v0.3.2 PatternFill 무효 입력(요일 없음·종료일<시작일·근무지 없음·시작=종료·휴게≥근무): invalid=1 · 아무것도 바꾸지 않음",
        PatternFill.apply(badData, noDay).invalid == 1 && PatternFill.apply(badData, rev).invalid == 1
            && PatternFill.apply(badData, noW).invalid == 1 && PatternFill.apply(badData, sameTime).invalid == 1
            && PatternFill.apply(badData, longBreak).invalid == 1 && PatternFill.apply(null, plan).invalid == 1
            && badData.shifts.size() == beforeShifts && badData.leaves.size() == beforeLeaves);
    PatternFill.Plan huge = new PatternFill.Plan();
    huge.workplaceId = "w1"; huge.weekdays = new boolean[] {true, true, true, true, true, true, true};
    huge.from = LocalDate.of(2026, 1, 1); huge.toInclusive = LocalDate.of(2030, 12, 31);
    eq("v0.3.2 PatternFill 기간 상한: 2026-01-01~2030-12-31 신청해도 최대 366일만 센다", 366, PatternFill.countDays(huge));
    ok("v0.3.2 MainActivity 반복 패턴: 버튼·다이얼로그·PatternFill.apply · 템플릿 시간 채우기·요일·기간 빠른 칩·덮어쓰기 토글",
        mainSrc.contains("openPatternFillDialog(date);")
            && mainSrc.contains("Views.button(buttons, \"반복 패턴 채우기 (요일·기간·휴무)\", () -> {")
            && mainSrc.contains("private void openPatternFillDialog(LocalDate defaultStart)")
            && mainSrc.contains("PatternFill.Outcome out = PatternFill.apply(data, plan);")
            && mainSrc.contains("Views.toggleRow(timeBox, \"기존 기록 덮어쓰기\"")
            && mainSrc.contains("quick.addView(choiceChip(\"+4주\", false,")
            && mainSrc.contains("toast(out.summary(offDay[0]));"));

    // ---- [5] ScheduleCheck — 자체 발굴 근무 겹침·짧은 휴식 점검
    PayData sched = new PayData();
    sched.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    sched.workplaces.add(new Workplace("w2", "편의점", 1, 10320));
    sched.shifts.add(new Shift("a", "w1", "2026-12-07", 540, 900, 0));   // 09:00~15:00
    sched.shifts.add(new Shift("b", "w2", "2026-12-07", 840, 1200, 0));  // 14:00~20:00 → 1시간 겹침
    ScheduleCheck.Report sc1 = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 같은 날 겹침: 09~15 + 14~20 → 60분 겹침 1건 · 요약·상세·접근성 문구",
        sc1.overlapCount == 1 && sc1.shortRestCount == 0 && sc1.issues.size() == 1 && sc1.checkedShifts == 2
            && sc1.issues.get(0).kind == ScheduleCheck.KIND_OVERLAP && sc1.issues.get(0).overlapMinutes == 60
            && sc1.issues.get(0).summary().equals("12/7(월) 09:00~15:00 카페 ↔ 12/7(월) 14:00~20:00 편의점 · 1시간 겹침")
            && sc1.headline().equals("겹치는 근무 1건") && sc1.detail().startsWith("• ")
            && sc1.issues.get(0).accessibilityLabel().startsWith("근무 겹침: "));

    PayData night = new PayData();
    night.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    night.workplaces.add(new Workplace("w2", "편의점", 1, 10320));
    night.shifts.add(new Shift("n1", "w1", "2026-12-07", 22 * 60, 26 * 60, 0)); // 월 22:00~화 02:00
    night.shifts.add(new Shift("n2", "w2", "2026-12-08", 60, 360, 0));         // 화 01:00~06:00 → 01~02 겹침 60분
    ScheduleCheck.Report scN = ScheduleCheck.of(night, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 자정 넘김 겹침: 월 22:00~화 02:00 + 화 01:00~06:00 → 60분 겹침 · 날짜·시각 표기",
        scN.overlapCount == 1 && scN.issues.get(0).overlapMinutes == 60
            && scN.issues.get(0).firstDate.equals("2026-12-07") && scN.issues.get(0).secondDate.equals("2026-12-08")
            && scN.issues.get(0).summary().contains("12/7(월) 22:00~익일 02:00 카페 ↔ 12/8(화) 01:00~06:00 편의점"));

    PayData rest = new PayData();
    rest.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    rest.shifts.add(new Shift("r1", "w1", "2026-12-07", 540, 900, 0));   // 09~15
    rest.shifts.add(new Shift("r2", "w1", "2026-12-08", 60, 360, 0));    // 다음 날 01:00 → 휴식 10시간
    ScheduleCheck.Report scR = ScheduleCheck.of(rest, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 짧은 휴식: 15:00 → 다음 날 01:00(10시간) → 600분 · 11시간 미만 1건",
        scR.overlapCount == 0 && scR.shortRestCount == 1 && scR.issues.get(0).kind == ScheduleCheck.KIND_SHORT_REST
            && scR.issues.get(0).restMinutes == 600 && scR.issues.get(0).summary().endsWith("휴식 10시간 (11시간 미만)")
            && scR.headline().equals("짧은 휴식 1건"));
    rest.shifts.get(1).startMin = 120; // 02:00 → 정확히 11시간
    ScheduleCheck.Report scR11 = ScheduleCheck.of(rest, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    rest.shifts.get(1).startMin = 119; // 01:59 → 10시간 59분
    ScheduleCheck.Report scR659 = ScheduleCheck.of(rest, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 11시간 경계: 정확히 660분은 깨끗 · 659분은 짧은 휴식 · 같은 시각 맞닿음(15:00~15:00)은 겹침 아님·0분 휴식",
        scR11.clean() && scR11.headline().equals("겹치는 근무 없음 · 짧은 휴식 없음") && scR11.detail().isEmpty()
            && scR659.shortRestCount == 1 && scR659.issues.get(0).restMinutes == 659
            && ScheduleCheck.MIN_REST_MINUTES == 660);
    PayData touch = new PayData();
    touch.workplaces.add(new Workplace("w1", "카페", 0, 10320));
    touch.shifts.add(new Shift("t1", "w1", "2026-12-07", 540, 900, 0));
    touch.shifts.add(new Shift("t2", "w1", "2026-12-07", 900, 1320, 0));
    ScheduleCheck.Report scT = ScheduleCheck.of(touch, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 맞닿은 두 근무(09~15 · 15~22): 겹침 0 · 휴식 0분 짧은 휴식 1건",
        scT.overlapCount == 0 && scT.shortRestCount == 1 && scT.issues.get(0).restMinutes == 0);

    // 제외·보관·필터
    ScheduleCheck.Report scEmpty = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), null);
    ScheduleCheck.Report scFilter = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), "w1");
    sched.workplaces.get(1).archived = true;
    ScheduleCheck.Report scArch = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    sched.shifts.get(1).absent = true;
    ScheduleCheck.Report scAbs = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    Shift scLeave = new Shift("lv", "w2", "2026-12-07", 840, 1200, 0);
    scLeave.leaveType = Shift.LEAVE_ANNUAL;
    sched.shifts.add(scLeave);
    ScheduleCheck.Report scLv = ScheduleCheck.of(sched, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), null);
    ok("v0.3.2 ScheduleCheck 제외/포함: 빈 기간·근무지 필터 깨끗 · 보관 근무지 포함 · 결근·연차 제외",
        scEmpty.clean() && scEmpty.checkedShifts == 0 && scFilter.clean()
            && scArch.overlapCount == 1 && scAbs.clean() && scLv.clean());
    eq("v0.3.2 ScheduleCheck.shortDate", "12/7(월)|12/8(화)|x", ScheduleCheck.shortDate("2026-12-07") + "|" + ScheduleCheck.shortDate("2026-12-08") + "|" + ScheduleCheck.shortDate("x"));
    ok("v0.3.2 MainActivity 근무 점검 연결: ScheduleCheck.of · 이번 주 카드 아래 요약 · 문제 시 경고 안내",
        mainSrc.contains("ScheduleCheck.Report check = ScheduleCheck.of(data, range[0], range[1], filter);")
            && mainSrc.contains("근무 겹침 · 짧은 휴식 점검")
            && mainSrc.contains("Views.callout(card, Views.Tone.WARNING, \"근무 점검 — \" + check.headline(), body.toString());")
            && mainSrc.contains("private void buildWeekLimitCard(LinearLayout page, String filter)")
            && mainSrc.contains("WeeklyLimit.WeekProgress wp = WeeklyLimit.of(data.shifts, data.workplaces, LocalDate.now(), filter);")
            && mainSrc.contains("buildWeekLimitCard(page, payFilter);"));

    // ---- [6] 감사 수정 회귀
    Shift long24 = new Shift("c1", "w1", "2026-12-07", 540, Shift.endMinForElapsed(540, 1501), 0);
    Shift n20 = new Shift("c2", "w1", "2026-12-07", 1430, Shift.endMinForElapsed(1430, 20), 0);
    ok("v0.3.2 감사1 clockOut 24시간 초과: 09:00 출근·25시간 경과 → 1980(익일 09:00, 24시간 제한) · 23:50 출근·20분 → 1450(20분) · 최소 1분",
        Shift.endMinForElapsed(540, 1501) == 1980 && long24.spanMinutes() == 1440 && long24.workedMinutes() == 1440
            && Shift.endMinForElapsed(1430, 20) == 1450 && n20.spanMinutes() == 20
            && Shift.endMinForElapsed(540, 0) == 541 && Shift.endMinForElapsed(540, -5) == 541
            && Shift.endMinForElapsed(0, 999999) == 1440 && Shift.endMinForElapsed(-100, 30) == 30
            && mainSrc.contains("int endMin = Shift.endMinForElapsed(startMin, elapsedMin);")
            && mainSrc.contains("boolean capped = elapsedMin > Shift.MAX_SPAN_MINUTES;")
            && !mainSrc.contains("if (endMin <= startMin) endMin += 1440;"));
    ok("v0.3.2 감사2 isSafeFileName 연도 범위: 1900~2999만 · 0000·1899·3000·9999 거부 · fileName이 만드는 이름은 모두 통과",
        PayslipImage.isSafeFileName("PayCal-payslip-1900-01.png") && PayslipImage.isSafeFileName("PayCal-payslip-2999-12.png")
            && PayslipImage.isSafeFileName(PayslipImage.fileName(2026, 12)) && !PayslipImage.isSafeFileName("PayCal-payslip-0000-12.png")
            && !PayslipImage.isSafeFileName("PayCal-payslip-1899-12.png") && !PayslipImage.isSafeFileName("PayCal-payslip-3000-01.png")
            && !PayslipImage.isSafeFileName("PayCal-payslip-9999-12.png"));
    PayCalculator.Result hugeDed = new PayCalculator.Result();
    hugeDed.gross = 1_000L;
    hugeDed.deduction = Long.MAX_VALUE;
    hugeDed.adjustDeduct = 1L;
    PayslipImage.Row hugeRow = payslipRow(PayslipImage.rows(hugeDed), "총공제");
    ok("v0.3.2 감사3 총공제 넘침: 공제 Long.MAX_VALUE + 차감 1 → -Long.MAX_VALUE(지급 +로 둔갑 안 함) · 일반 30,000+20,000=-50,000 · 음수는 0",
        PayslipImage.totalDeduction(Long.MAX_VALUE, 1L) == -Long.MAX_VALUE && PayslipImage.totalDeduction(30000L, 20000L) == -50000L
            && PayslipImage.totalDeduction(-5L, 100L) == -100L && PayslipImage.totalDeduction(0L, 0L) == 0L
            && hugeRow != null && hugeRow.amount == -Long.MAX_VALUE && hugeRow.amountText().startsWith("-"));
    ok("v0.3.2 감사4 명세서 PNG 실수령 줄 라벨 폭: 금액 100dp→184 · 150dp→140 · 296dp 이상→0 · 음수→184",
        PayslipImage.netLabelMaxWidthDp(100f) == 184f && PayslipImage.netLabelMaxWidthDp(150f) == 140f
            && PayslipImage.netLabelMaxWidthDp(296f) == 0f && PayslipImage.netLabelMaxWidthDp(500f) == 0f
            && PayslipImage.netLabelMaxWidthDp(-10f) == 184f
            && rendererSrc.contains("PayslipImage.netLabelMaxWidthDp(amtW)")
            && rendererSrc.contains("if (y + h > footTop) break;"));
    ok("v0.3.2 감사5 PayCalculator 식대·결근 차감 값 넘침: 저장 한도(1억 원)로 잘라 총액이 음수로 돌지 않는다",
        true == clampCheckMealAndAbsence());
    ok("v0.3.2 감사6 DepositHistory 연도 표기 두 자리 달: 2026-01을 2027년 기준 → 26.01 · 같은 해 1월 → 1월",
        depositShortLabel(2026, 1, 2027).equals("26.01") && depositShortLabel(2026, 12, 2027).equals("26.12")
            && depositShortLabel(2026, 1, 2026).equals("1월"));

    // ---- [7] 버전·문서·6개 언어 README
    ok("v0.3.2 버전: versionCode 32 / versionName 0.3.2 / USER_AGENT PayCal/0.3.2 · AppFacts 요약에 새 기능 · 권한 2개·단색·불투명·아이콘 5종",
        manifest.contains("android:versionCode=\"32\"") && manifest.contains("android:versionName=\"0.3.2\"")
            && !manifest.contains("android:versionCode=\"31\"")
            && AppUpdater.USER_AGENT.equals("PayCal/0.3.2")
            && AppFacts.featureSummary().contains("주 40·52시간 진행 바") && AppFacts.featureSummary().contains("근무지 보관")
            && AppFacts.featureSummary().contains("정산 기간 프리셋") && AppFacts.featureSummary().contains("반복 패턴 채우기")
            && AppFacts.featureSummary().contains("근무 겹침·짧은 휴식 점검") && AppFacts.featureSummary().contains("예상 급여명세서 PNG")
            && countOccurrences(manifest, "<uses-permission ") == 2 && AppFacts.permissionCount() == 2
            && Palette.LIGHT_BG == 0xFFF5F6F8 && Palette.DARK_BG == 0xFF0E1014 && GlassOpacity.DIALOG_PERCENT == 0
            && IconChoice.options().size() == 5 && !mainSrc.contains("DatePickerDialog") && !mainSrc.contains("TimePickerDialog"));
    ok("v0.3.2 AppUpdater 버전 비교: 0.3.2 > 0.3.1 · apkFileName(0.3.2) = PayCal-0.3.2.apk",
        AppUpdater.isNewer("0.3.1", "0.3.2") && AppUpdater.isNewer("0.3.0", "v0.3.2")
            && !AppUpdater.isNewer("0.3.2", "0.3.2") && AppUpdater.compareVersions("0.3.2", "0.3.1") > 0
            && "PayCal-0.3.2.apk".equals(AppUpdater.apkFileName("0.3.2")));
    ok("v0.3.2 CHANGELOG·docs/releases/v0.3.2.md·docs/SOURCES.md 29절·README.md v0.3.2 절·신규 파일 4종 run-tests 등록",
        changelog.indexOf("## v0.3.2 —") >= 0 && changelog.indexOf("## v0.3.2 —") < changelog.indexOf("## v0.3.1 —")
            && changelog.contains("versionCode 32") && changelog.contains("WeeklyLimit") && changelog.contains("PayPeriod")
            && changelog.contains("PatternFill") && changelog.contains("ScheduleCheck") && changelog.contains("archived")
            && changelog.contains("실기기 미검증")
            && rel.contains("versionCode 32") && rel.contains("v0.3.2") && rel.contains("PayCal-0.3.2.apk")
            && rel.contains("WeeklyLimit") && rel.contains("PayPeriod") && rel.contains("PatternFill")
            && rel.contains("ScheduleCheck") && rel.contains("archived") && rel.contains("실기기 미검증")
            && read("docs/SOURCES.md").contains("## 29. ") && read("docs/SOURCES.md").contains("제53조")
            && read("README.md").contains("## v0.3.2 새 기능")
            && runTests.contains("PayPeriod.java") && runTests.contains("WeeklyLimit.java")
            && runTests.contains("PatternFill.java") && runTests.contains("ScheduleCheck.java")
            && allReadmes032());
  }

  /** v0.3.2: PayCalculator 식대·결근 차감 한도 클램프 검사. */
  private static boolean clampCheckMealAndAbsence() {
    PayData d = new PayData();
    Workplace w = new Workplace("w1", "카페", 0, 10320);
    w.mealAllowance = Long.MAX_VALUE;
    w.absenceDeduct = Long.MAX_VALUE;
    d.workplaces.add(w);
    d.shifts.add(new Shift("s1", "w1", "2026-12-07", 540, 900, 0));
    Shift absent = new Shift("s2", "w1", "2026-12-08", 540, 900, 0);
    absent.absent = true;
    d.shifts.add(absent);
    LocalDate[] rng = PayCycle.rangeFor(2026, 12, 1);
    PayCalculator.Result r = PayCalculator.calculate(d.workplaces, d.shifts, rng[0], rng[1]);
    PayCalculator.WorkplaceTotal t = r.workplace("w1");
    return t != null && t.mealAllowance == PayStore.MAX_ALLOWANCE && t.absenceDeduct == PayStore.MAX_ALLOWANCE
        && r.gross >= 0L && t.gross >= 0L && r.net >= 0L;
  }

  /** v0.3.2: DepositHistory.Row.shortLabel 검사용 최소 행. */
  private static String depositShortLabel(int year, int month, int anchorYear) {
    DepositHistory.Row row = new DepositHistory.Row();
    row.year = year;
    row.month = month;
    return row.shortLabel(anchorYear);
  }

  private static boolean allReadmes032() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("WeeklyLimit") || !body.contains("PayPeriod") || !body.contains("PatternFill")
          || !body.contains("ScheduleCheck")) return false;
    }
    return true;
  }

  private static boolean allReadmes031() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.1") || !body.contains("docs/releases/v0.3.1.md")
          || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("PayslipImage") || !body.contains("DepositHistory") || !body.contains("MoneyInput")
          || !body.contains("PayslipProvider")) return false;
    }
    return true;
  }

  /** v0.3.2: 명세서 이미지 동의어 — 이름이 같은 첫 줄을 찾는다(없으면 null). */
  private static PayslipImage.Row payslipRow(List<PayslipImage.Row> rows, String label) {
    if (rows == null) return null;
    for (PayslipImage.Row r : rows) {
      if (r != null && label.equals(r.label)) return r;
    }
    return null;
  }

  /** v0.3.2: 명세서 이미지의 안내(KIND_NOTE) 줄 수. */
  private static int payslipNoteCount(List<PayslipImage.Row> rows) {
    int n = 0;
    if (rows == null) return 0;
    for (PayslipImage.Row r : rows) if (r != null && r.kind == PayslipImage.KIND_NOTE) n++;
    return n;
  }

  /** v0.3.2: 높이 상한 검사용 — 같은 항목 줄 n개. */
  private static List<PayslipImage.Row> payslipManyRows(int n) {
    List<PayslipImage.Row> out = new ArrayList<>();
    for (int i = 0; i < n; i++) out.add(new PayslipImage.Row(PayslipImage.KIND_ITEM, "항목 " + i, 1000L + i));
    return out;
  }

  private static boolean allReadmes030() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("UpdateProgress") || !body.contains("PRIVATE_KEY_BLOCK") || !body.contains("isBlankColumn")
          || !body.contains("verticalButtonWidthSpec") || !body.contains("refitActiveDialogText")) return false;
    }
    return true;
  }

  private static boolean allReadmes029() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("FontScale") || !body.contains("420dp") || !body.contains("UpdatePopup.summaryChars")) return false;
    }
    return true;
  }

  private static boolean allReadmes028() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("DialogLayout") || !body.contains("UpdatePopup.SUMMARY_CHARS")) return false;
    }
    return true;
  }

  private static boolean sharedPaidLeaveUsed(Workplace w) {
    Shift legacyAnnual = new Shift("lga", w.id, "2026-12-20", 540, 900, 0);
    legacyAnnual.leaveType = Shift.LEAVE_ANNUAL;
    Shift legacyHalf = new Shift("lgh", w.id, "2026-12-21", 540, 900, 0);
    legacyHalf.leaveType = Shift.LEAVE_HALF;
    return LeaveBalance.paidLeaveForYear(w, new ArrayList<LeaveEntry>(), java.util.Arrays.asList(legacyAnnual, legacyHalf), 2026).used == 1.5;
  }

  private static LeaveEntry annualEntryWithZeroHalf() {
    LeaveEntry e = new LeaveEntry("lv8", "ft", "2026-12-22", LeaveEntry.KIND_HALF);
    e.deductPaidLeave = true;
    return e;
  }

  private static PayData legacySalaryOnly() {
    PayData d = new PayData();
    Workplace w = new Workplace("ls3", "옛 회사", 0, 0);
    w.payType = PayRules.PAY_SALARY;
    w.baseSalary = 2_000_000L;
    d.workplaces.add(w);
    return d;
  }

  private static boolean allReadmes026() {
    String[] readmes = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String r : readmes) {
      String body = read(r);
      if (body.isEmpty() || !body.contains("v0.3.2") || !body.contains("versionCode 32") || !body.contains("PayCal-0.3.2.apk")
          || !body.contains("docs/releases/v0.3.2.md") || !body.contains("https://github.com/WaraGe/PayCal/releases/latest")
          || !body.contains("RegularHours") || !body.contains("Payslip")) return false;
    }
    return true;
  }


  /** v0.2.3 월급제 지문 테스트용 표본 데이터(근무지 1·근무 1·템플릿 1). */
  private static PayData payData23() {
    PayData d = new PayData();
    Workplace w = new Workplace("w1", "카페", 5, 10320);
    d.workplaces.add(w);
    d.shifts.add(new Shift("s1", "w1", "2026-12-26", 9 * 60, 15 * 60, 30));
    d.templates.add(new ShiftTemplate("tpl1", "오전", "w1", 9 * 60, 15 * 60, 30));
    return d;
  }

  /** v0.2.2 내용 지문 테스트용 표본 데이터(근무지 1·근무 1·템플릿 1). */
  private static PayData payData22() {
    PayData d = new PayData();
    Workplace w = new Workplace("w1", "카페", 5, 10320);
    w.memo = "오픈 조";
    d.workplaces.add(w);
    Shift s1 = new Shift("s1", "w1", "2026-12-26", 9 * 60, 15 * 60, 30);
    s1.memo = "첫 근무";
    d.shifts.add(s1);
    d.templates.add(new ShiftTemplate("tpl1", "오전", "w1", 9 * 60, 15 * 60, 30));
    return d;
  }

  /** readHtmlTag가 0바이트만 돌려주는 스트림에서 IOException으로 빠르게 끝나는지(잘린 태그 반환 없음). */
  private static boolean readTagZeroForeverThrows() {
    try {
      String t = AppUpdater.readHtmlTag(new ZeroForeverStream(), 1024);
      return t == null; // 반환하더라도 태그가 아닌 null이면 잘린 태그는 아니다
    } catch (IOException e) {
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  private static final class PathHolder {
    File outside;
  }

  private static void deleteTree(File f) {
    if (f == null || !f.exists()) return;
    if (f.isDirectory() && !Files.isSymbolicLink(f.toPath())) {
      File[] kids = f.listFiles();
      if (kids != null) for (File k : kids) deleteTree(k);
    }
    //noinspection ResultOfMethodCallIgnored
    f.delete();
  }

  private static void scanKeyPattern(File f, Pattern p, List<String> hits) {
    if (f == null || !f.exists()) return;
    if (f.isDirectory()) {
      File[] kids = f.listFiles();
      if (kids != null) for (File k : kids) scanKeyPattern(k, p, hits);
      return;
    }
    String name = f.getName().toLowerCase(java.util.Locale.ROOT);
    if (name.endsWith(".png") || name.endsWith(".apk") || name.endsWith(".jar") || name.endsWith(".so")
        || name.endsWith(".traineddata") || name.endsWith(".idsig")) return;
    try {
      String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
      if (p.matcher(text).find()) hits.add(f.getPath());
    } catch (IOException ignored) {
    }
  }

  /** 테스트용 최소 HTTP 서버(ServerSocket 직접 구현, 외부 의존 없음). */
  private static final class MiniHttp {
    private final java.net.ServerSocket server;

    private MiniHttp(java.net.ServerSocket server) {
      this.server = server;
    }

    static MiniHttp start(final Map<String, String[]> routes) {
      try {
        final java.net.ServerSocket ss = new java.net.ServerSocket(0, 20, java.net.InetAddress.getByName("127.0.0.1"));
        final MiniHttp http = new MiniHttp(ss);
        Thread t = new Thread(new Runnable() {
          @Override public void run() {
            while (!ss.isClosed()) {
              java.net.Socket s = null;
              try {
                s = ss.accept();
                java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                String line = r.readLine();
                while (true) {
                  String h = r.readLine();
                  if (h == null || h.isEmpty()) break;
                }
                String path = "/";
                if (line != null) {
                  String[] parts = line.split(" ");
                  if (parts.length >= 2) path = parts[1];
                }
                String[] resp = routes.get(path);
                if (resp == null) resp = new String[] {"404 Not Found", "", ""};
                byte[] body = resp[2].getBytes(StandardCharsets.UTF_8);
                StringBuilder head = new StringBuilder();
                head.append("HTTP/1.1 ").append(resp[0]).append("\r\n");
                if (resp[1] != null && !resp[1].isEmpty()) head.append("Location: ").append(resp[1]).append("\r\n");
                head.append("Content-Type: text/plain; charset=utf-8\r\n");
                head.append("Content-Length: ").append(body.length).append("\r\n");
                head.append("Connection: close\r\n\r\n");
                java.io.OutputStream o = s.getOutputStream();
                o.write(head.toString().getBytes(StandardCharsets.UTF_8));
                o.write(body);
                o.flush();
              } catch (IOException e) {
                if (ss.isClosed()) break;
              } finally {
                if (s != null) try { s.close(); } catch (IOException ignored) {}
              }
            }
          }
        });
        t.setDaemon(true);
        t.start();
        return http;
      } catch (IOException e) {
        return null;
      }
    }

    String url(String path) {
      return "http://127.0.0.1:" + server.getLocalPort() + path;
    }

    void close() {
      try { server.close(); } catch (IOException ignored) {}
    }
  }

  private static String sha256(String s) {
    return AppUpdater.sha256Hex(s.getBytes(StandardCharsets.UTF_8));
  }

  private static String repeat(String s, int n) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < n; i++) sb.append(s);
    return sb.toString();
  }
}
