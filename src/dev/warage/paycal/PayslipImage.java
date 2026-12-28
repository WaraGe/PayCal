// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 예상 급여명세서 PNG 이미지의 행·문구·치수·말줄임 규칙 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.List;

/**
 * 「내 예상 급여명세서」를 이미지(PNG)로 그릴 때 쓰는 <b>순수 Java</b> 레이아웃 모델.
 *
 * <p>Android의 {@code Canvas}/{@code Bitmap}은 JVM 단위 테스트에서 돌릴 수 없으므로, 무엇을 어떤 순서·부호로
 * 그리고 얼마나 높게 잡을지, 긴 글자를 어떻게 말줄임할지, 파일 이름이 안전한지는 모두 이 클래스가 정한다.
 * {@code PayslipRenderer}는 여기서 만든 행을 그대로 그리기만 한다.
 *
 * <ul>
 *   <li>지급 항목은 0원이면 줄을 만들지 않고, 공제 항목은 <b>음수(−)</b>로 적는다. 음수 차감은 0으로 보고
 *       줄을 만들지 않는다(계산이 음수를 돌려줘도 지급으로 둔갑하지 않게).</li>
 *   <li>근무·지급이 하나도 없는 빈 달은 안내 줄({@link Row#KIND_NOTE}) 하나를 더해 0원 명세서임을 말한다.</li>
 *   <li>이미지는 항상 흰 종이 단색 배경 위 검은 글씨(그라데이션·장식 없음)이며, 글자는 시스템 글꼴 배율과
 *       무관하게 고정 크기(이미지 자체 좌표계)로 그린다.</li>
 * </ul>
 */
public final class PayslipImage {
  private PayslipImage() {}

  // ---------------------------------------------------------------- geometry (dp = 이미지 좌표계)

  /** 이미지의 논리 폭(dp). 실제 비트맵은 {@link #SCALE}배 = 1080px. */
  public static final int WIDTH_DP = 360;
  /** 비트맵 배율 — 360dp × 3 = 1080px. */
  public static final int SCALE = 3;
  /** 안쪽 여백(dp). */
  public static final int PADDING_DP = 22;
  /** 머리글(제목+정산 기간) 높이(dp). */
  public static final int HEADER_DP = 68;
  /** 꼬리말(안내+출처) 높이(dp). */
  public static final int FOOTER_DP = 42;
  /** 일반 항목 줄 높이(dp). */
  public static final int ROW_DP = 22;
  /** 구역 제목 줄 높이(dp). */
  public static final int SECTION_DP = 28;
  /** 합계 줄 높이(dp). */
  public static final int TOTAL_DP = 30;
  /** 실수령액 줄 높이(dp). */
  public static final int NET_DP = 48;
  /** 안내(빈 달·참고) 줄 높이(dp). */
  public static final int NOTE_DP = 22;
  /** 줄 위 구분선이 차지하는 높이(dp). */
  public static final int DIVIDER_DP = 10;
  /** 가장 작은 이미지 높이(dp). */
  public static final int MIN_HEIGHT_DP = 300;
  /** 가장 큰 이미지 높이(dp) — 비정상적으로 많은 줄에서도 비트맵이 메모리를 넘지 않게(1200dp × 3 = 3600px). */
  public static final int MAX_HEIGHT_DP = 1200;
  /** 오른쪽 금액 칸 폭(dp). */
  public static final int AMOUNT_COLUMN_DP = 124;
  /** 금액 칸과 항목 이름 사이 간격(dp). */
  public static final int LABEL_GAP_DP = 8;
  /** v0.3.2: 실수령 줄 상자 안쪽 좌우 여백(dp) — 라벨은 left+10, 금액은 right-10. */
  public static final float NET_PADDING_DP = 10f;
  /** v0.3.2: 실수령 줄 라벨과 금액 사이 최소 간격(dp). */
  public static final float NET_GAP_DP = 6f;

  // ---------------------------------------------------------------- colors (solid, no gradient)

  /** 종이 배경 — 흰 단색. */
  public static final int COLOR_BG = 0xFFFFFFFF;
  /** 본문 글씨 — 검정에 가까운 단색. */
  public static final int COLOR_INK = 0xFF111111;
  /** 보조 글씨(구역 제목·안내). */
  public static final int COLOR_MUTED = 0xFF5A5E66;
  /** 구분선. */
  public static final int COLOR_LINE = 0xFFD9DCE2;
  /** 실수령액 줄 바탕(연한 회색 단색). */
  public static final int COLOR_NET_BG = 0xFFF1F2F5;

  /** 이미지 파일 이름 접두·접미 — {@code PayCal-payslip-2026-12.png}. */
  public static final String FILE_PREFIX = "PayCal-payslip-";
  public static final String FILE_SUFFIX = ".png";
  /** 말줄임 기호. */
  public static final String ELLIPSIS = "…";

  // ---------------------------------------------------------------- rows

  /** 항목 줄 종류. */
  public static final int KIND_ITEM = 0;    // 이름 + 금액
  public static final int KIND_SECTION = 1; // 구역 제목(금액 없음, 흐린 글씨)
  public static final int KIND_TOTAL = 2;   // 합계(굵게, 위 구분선)
  public static final int KIND_NET = 3;     // 예상 실수령액(큰 글씨·굵게, 연한 바탕)
  public static final int KIND_NOTE = 4;    // 안내 문장(금액 없음)

  /** 이미지 한 줄. */
  public static final class Row {
    public final int kind;
    public final String label;
    public final long amount;

    public Row(int kind, String label, long amount) {
      this.kind = kind;
      this.label = label == null ? "" : label;
      this.amount = amount;
    }

    /** 금액을 적는 줄인지. */
    public boolean hasAmount() {
      return kind == KIND_ITEM || kind == KIND_TOTAL || kind == KIND_NET;
    }

    /** 줄 높이(dp). */
    public int heightDp() {
      switch (kind) {
        case KIND_SECTION: return SECTION_DP;
        case KIND_TOTAL: return TOTAL_DP + DIVIDER_DP;
        case KIND_NET: return NET_DP;
        case KIND_NOTE: return NOTE_DP;
        default: return ROW_DP;
      }
    }

    /** 줄 위에 구분선을 긋는지. */
    public boolean dividerAbove() {
      return kind == KIND_TOTAL || kind == KIND_NET;
    }

    public String amountText() {
      return hasAmount() ? PayslipImage.amountText(amount) : "";
    }
  }

  private static Row item(String label, long amount) {
    return new Row(KIND_ITEM, label, amount);
  }

  private static Row section(String label) {
    return new Row(KIND_SECTION, label, 0L);
  }

  /**
   * 공제(차감) 금액을 음수로 바꾼다. 0 이하(음수·{@code Long.MIN_VALUE}·0)는 0(줄 없음)으로 보아
   * 음수 차감이 지급(+)으로 둔갑하지 않게 한다.
   */
  public static long charge(long v) {
    if (v <= 0L) return 0L;
    return -v;
  }

  /** 금액 표시 — "1,900,000원" / "-57,000원". */
  public static String amountText(long amount) {
    return PayRules.won(amount) + "원";
  }

  /** 머리글 제목 — "2026년 12월 예상 급여명세서". */
  public static String header(int year, int month) {
    int y = Math.max(1900, Math.min(2999, year));
    int m = Math.max(1, Math.min(12, month));
    return y + "년 " + m + "월 예상 급여명세서";
  }

  /** 머리글 아래 한 줄 — "정산 기간 … · 전체 근무지". 비어 있는 조각은 건너뛴다. */
  public static String subtitle(String rangeLabel, String scopeLabel) {
    StringBuilder sb = new StringBuilder();
    if (rangeLabel != null && !rangeLabel.trim().isEmpty()) {
      sb.append("정산 기간 ").append(rangeLabel.trim());
    }
    if (scopeLabel != null && !scopeLabel.trim().isEmpty()) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append(scopeLabel.trim());
    }
    return sb.toString();
  }

  /** 꼬리말 — 예상 금액임을 알린다. */
  public static String footer() {
    return "PayCal · 예상 금액이라 실제 급여명세서와 다를 수 있습니다";
  }

  /**
   * 예상 급여명세서 본문 줄 — 지급 내역 → 총지급(세전) → 공제 내역(음수) → 실수령액.
   *
   * @param r 계산 결과. null이면 빈 달 안내 줄만 있는 목록을 돌려준다.
   */
  public static List<Row> rows(PayCalculator.Result r) {
    List<Row> out = new ArrayList<>();
    if (r == null) {
      out.add(section("지급 내역"));
      out.add(new Row(KIND_NOTE, "이 달에는 근무 기록이 없어 예상 급여가 0원입니다", 0L));
      out.add(new Row(KIND_TOTAL, "총지급 (세전)", 0L));
      out.add(section("공제 내역"));
      out.add(new Row(KIND_TOTAL, "총공제", 0L));
      out.add(new Row(KIND_NET, "예상 실수령액", 0L));
      return out;
    }
    out.add(section("지급 내역"));
    int payRows = 0;
    payRows += addIf(out, "기본급", r.basePay);
    payRows += addIf(out, "고정수당", r.fixedAllowance);
    payRows += addIf(out, "비과세 식대", r.fixedMealNonTax);
    payRows += addIf(out, "연장수당 (1.5배)", r.overtimeExtra);
    payRows += addIf(out, "야간수당 (0.5배)", r.nightExtra);
    payRows += addIf(out, "특근수당", r.specialWorkExtra);
    payRows += addIf(out, "휴일수당", r.holidayExtra);
    payRows += addIf(out, "주휴수당", r.weeklyAllowance);
    payRows += addIf(out, "식대·수당", r.mealAllowance);
    payRows += addIf(out, "유급 휴가", r.paidLeavePay);
    payRows += addIf(out, "추가 지급", r.adjustAddTaxable + r.adjustAddNonTax);
    // v0.3.4: 결근 차감은 PayCalculator가 세전(gross) 안에서 이미 빠지게 계산한다 — 공제 구역에 있으면
    // 지급 줄 합 ≠ 총지급, 공제 줄 합 ≠ 총공제 관계가 깨져 명세서가 스스로 안 맞춘다.
    // 세전 합계 앞에 음수 지급 줄로 두면 지급 합 − 결근 차감 = 총지급, 총지급 − 총공제 = 실수령액이 1원까지 맞는다.
    // v0.3.5: 세전이 0으로 잘리는 달에는 지급분까지만 차감해 보여 주어 합이 계속 맞는다.
    payRows += addIf(out, Payslip.absenceCapped(r) ? "무급휴가·결근 차감(지급분까지)" : "무급휴가·결근 차감",
        charge(Payslip.effectiveAbsenceDeduct(r)));
    out.add(new Row(KIND_TOTAL, "총지급 (세전)", r.gross));

    out.add(section("공제 내역"));
    int dedRows = 0;
    dedRows += addIf(out, "세금 (3.3% 등)", charge(r.deductions.incomeTax + r.deductions.localTax));
    dedRows += addIf(out, "4대보험", charge(r.deductions.pension + r.deductions.health
        + r.deductions.longTermCare + r.deductions.employment));
    dedRows += addIf(out, "추가 차감 (가불 등)", charge(r.adjustDeduct));
    out.add(new Row(KIND_TOTAL, "총공제", totalDeduction(r.deduction, r.adjustDeduct)));

    out.add(new Row(KIND_NET, "예상 실수령액", r.net));

    boolean empty = payRows == 0 && dedRows == 0 && r.gross == 0L && r.net == 0L;
    if (empty) {
      // 지급·공제 항목이 하나도 없는 빈 달: 구역 제목 바로 아래에 안내 줄을 끼운다.
      out.add(1, new Row(KIND_NOTE, "이 달에는 근무 기록이 없어 예상 급여가 0원입니다", 0L));
    }
    return out;
  }

  /**
   * v0.3.2: 총공제(공제 + 추가 차감)의 음수 표시. 둘을 더하다 long을 넘어 지급(+)으로 둔갑하지 않게
   * 넘침을 막아 —{@code Long.MAX_VALUE}로 잘라 돌려준다. 음수·0 입력은 0으로 본다.
   */
  public static long totalDeduction(long deduction, long adjustDeduct) {
    long a = Math.max(0L, deduction);
    long b = Math.max(0L, adjustDeduct);
    if (a > Long.MAX_VALUE - b) return -Long.MAX_VALUE;
    return -(a + b);
  }

  /**
   * v0.3.2: 실수령 줄에서 항목 이름에 쓸 수 있는 최대 폭(dp). 금액 글자가 넓으면(예: 수천만 원)
   * 그 폭만큼 라벨 자리를 줄여 금액과 겹치지 않게 한다. 최소 0.
   */
  public static float netLabelMaxWidthDp(float amountTextWidthDp) {
    float inner = (WIDTH_DP - 2 * PADDING_DP) - 2 * NET_PADDING_DP - NET_GAP_DP;
    float budget = inner - Math.max(0f, amountTextWidthDp);
    return Math.max(0f, Math.min(labelMaxWidthDp(), budget));
  }

  private static int addIf(List<Row> out, String label, long amount) {
    if (amount == 0L) return 0;
    out.add(item(label, amount));
    return 1;
  }

  /**
   * 실제 입금액 비교 줄 — 입금액이 0 이하면 아무 줄도 만들지 않는다.
   * 차이 = 입금액 − 예상 실수령액(양수면 더 들어옴, 음수면 덜 들어옴).
   */
  public static List<Row> actualRows(long expectedNet, long actualDeposit) {
    List<Row> out = new ArrayList<>();
    if (actualDeposit <= 0L) return out;
    long diff = Payslip.diff(expectedNet, actualDeposit);
    out.add(section("실제 입금액 비교"));
    out.add(item("실제 입금액", actualDeposit));
    out.add(item(diffRowLabel(diff), diff));
    return out;
  }

  /** v0.3.9: 차이 줄 이름 — "예상과 차이 (일치)" / "예상과 차이 (덜 들어옴)" / "예상과 차이 (더 들어옴)". */
  public static String diffRowLabel(long diff) {
    if (diff == 0L) return "예상과 차이 (일치)";
    return diff < 0L ? "예상과 차이 (덜 들어옴)" : "예상과 차이 (더 들어옴)";
  }

  /**
   * v0.3.9: 3상태·분할 입금 명세서 이미지 줄.
   * 미입력(UNENTERED)이면 줄 없음(명세서에 차이를 지어내지 않는다) · 입금 없음 확인(0원)이면 0원 확인 줄과 전액 차이 ·
   * 입금 기록이면 건별(입금일) 줄 + 합계 + 차이 줄(1건이고 입금일이 없으면 예전과 같은 3줄).
   */
  public static List<Row> actualRows(DepositLedger.Summary summary) {
    List<Row> out = new ArrayList<>();
    if (summary == null || summary.status == DepositLedger.STATUS_UNENTERED) return out;
    out.add(section("실제 입금액 비교"));
    if (summary.status == DepositLedger.STATUS_ABSENT) {
      out.add(item(Payslip.CONFIRMED_NONE, 0L));
      long diff = summary.diff;
      out.add(item(diffRowLabel(diff), diff));
      return out;
    }
    boolean plainSingle = summary.count == 1 && !(summary.records.size() == 1 && hasDate(summary.records.get(0)));
    if (plainSingle) {
      out.add(item("실제 입금액", summary.total));
    } else {
      for (int i = 0; i < summary.records.size(); i++) {
        Payslip.ActualDeposit d = summary.records.get(i);
        if (d == null) continue;
        out.add(item(DepositLedger.recordRowLabel(d, i, summary.count), d.countedAmount()));
      }
      out.add(item("실제 입금 합계", summary.total));
    }
    out.add(item(diffRowLabel(summary.diff), summary.diff));
    return out;
  }

  private static boolean hasDate(Payslip.ActualDeposit d) {
    return d != null && d.date != null && !d.date.isEmpty();
  }

  // ---------------------------------------------------------------- layout size

  /** 줄 목록 전체의 내용 높이(dp) — 머리글·꼬리말 포함, 최소·최대 안으로 자른다. */
  public static int contentHeightDp(List<Row> rows) {
    int h = HEADER_DP + FOOTER_DP;
    if (rows != null) {
      for (Row row : rows) {
        if (row != null) h += row.heightDp();
      }
    }
    return Math.max(MIN_HEIGHT_DP, Math.min(MAX_HEIGHT_DP, h));
  }

  /** 비트맵 폭(px) — 360dp × 3 = 1080px. */
  public static int bitmapWidthPx() {
    return WIDTH_DP * SCALE;
  }

  /** 비트맵 높이(px) — 내용 높이(dp) × {@link #SCALE}. */
  public static int bitmapHeightPx(List<Row> rows) {
    return contentHeightDp(rows) * SCALE;
  }

  /** 항목 이름에 쓸 수 있는 최대 폭(dp) — 전체 폭 − 좌우 여백 − 금액 칸 − 사이 간격. */
  public static int labelMaxWidthDp() {
    return WIDTH_DP - 2 * PADDING_DP - AMOUNT_COLUMN_DP - LABEL_GAP_DP;
  }

  /** 오른쪽 금액 칸의 최대 폭(dp). */
  public static int amountMaxWidthDp() {
    return AMOUNT_COLUMN_DP;
  }

  /** 줄을 그릴 때 왼쪽 끝 x(dp). */
  public static int leftXdp() {
    return PADDING_DP;
  }

  /** 줄을 그릴 때 오른쪽 끝 x(dp). */
  public static int rightXdp() {
    return WIDTH_DP - PADDING_DP;
  }

  // ---------------------------------------------------------------- text fit / ellipsize

  /** 글자 폭을 재는 함수 — Android에서는 {@code Paint.measureText}, 테스트에서는 가짜 자. */
  public interface Measure {
    float width(String text);
  }

  /**
   * 글자에서 이미지에 그릴 수 없는 문자를 정리한다: 짝 없는 서로게이트는 버리고, 줄바꿈·탭·C0/C1 제어
   * 문자는 공백 하나로 바꾼다. null은 "".
   */
  public static String clean(String text) {
    if (text == null) return "";
    String s = Json.stripLoneSurrogates(text);
    StringBuilder sb = null;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      boolean bad = c < 0x20 || (c >= 0x7F && c <= 0x9F) || c == 0xFFFE || c == 0xFFFF;
      if (!bad) {
        if (sb != null) sb.append(c);
        continue;
      }
      if (sb == null) {
        sb = new StringBuilder(s.length());
        sb.append(s, 0, i);
      }
      sb.append(' ');
    }
    return sb == null ? s : sb.toString().trim();
  }

  /**
   * 한 줄에 들어가도록 뒤를 잘라 {@code …}를 붙인다.
   *
   * <ul>
   *   <li>그대로 들어가면 원문 그대로.</li>
   *   <li>잘라야 하면 코드 포인트 경계(서로게이트 쌍을 반으로 가르지 않음)에서 뒤를 덜어 내며
   *       {@code …}까지 폭 안에 들어오는 가장 긴 앞부분을 찾는다.</li>
   *   <li>폭이 0 이하이거나 {@code …}조차 들어가지 않으면 빈 문자열.</li>
   * </ul>
   */
  public static String ellipsize(String text, float maxWidthPx, Measure measure) {
    String s = clean(text);
    if (s.isEmpty()) return "";
    if (measure == null || maxWidthPx <= 0f) return "";
    if (measure.width(s) <= maxWidthPx) return s;
    if (measure.width(ELLIPSIS) > maxWidthPx) return "";
    int end = s.length();
    while (end > 0) {
      end = prevBoundary(s, end);
      String candidate = s.substring(0, end) + ELLIPSIS;
      if (measure.width(candidate) <= maxWidthPx) return candidate;
    }
    return ELLIPSIS;
  }

  /** {@code end} 바로 앞의 한 코드 포인트를 덜어 낸 새 끝 위치(서로게이트 쌍이면 두 칸). */
  private static int prevBoundary(String s, int end) {
    int e = end - 1;
    if (e > 0 && Character.isLowSurrogate(s.charAt(e)) && Character.isHighSurrogate(s.charAt(e - 1))) e--;
    return e;
  }

  // ---------------------------------------------------------------- file name (PayslipProvider 안전 규칙)

  /** 이미지 파일 이름 — "PayCal-payslip-2026-12.png". 연·월이 범위 밖이면 "". */
  public static String fileName(int year, int month) {
    if (year < 1900 || year > 2999 || month < 1 || month > 12) return "";
    return String.format(java.util.Locale.ROOT, "%s%04d-%02d%s", FILE_PREFIX, year, month, FILE_SUFFIX);
  }

  /**
   * PayslipProvider가 제공해도 되는 이름인지 — {@code PayCal-payslip-YYYY-MM.png}(연 1900~2999, 월 01~12)만.
   * v0.3.2: {@link #fileName}이 만들 수 없는 연도(0000·9999 등)까지 통과시키던 것을 막았다.
   */
  public static boolean isSafeFileName(String name) {
    if (name == null || !name.startsWith(FILE_PREFIX) || !name.endsWith(FILE_SUFFIX)) return false;
    String mid = name.substring(FILE_PREFIX.length(), name.length() - FILE_SUFFIX.length());
    if (mid.length() != 7 || mid.charAt(4) != '-') return false;
    for (int i = 0; i < 7; i++) {
      if (i == 4) continue;
      char c = mid.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    int year = 0;
    for (int i = 0; i < 4; i++) year = year * 10 + (mid.charAt(i) - '0');
    int month = (mid.charAt(5) - '0') * 10 + (mid.charAt(6) - '0');
    return year >= 1900 && year <= 2999 && month >= 1 && month <= 12;
  }
}
