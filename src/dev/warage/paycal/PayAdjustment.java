// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.4 — 당월 추가 지급·차감 항목(상여금·인센티브·교통비·가불·기타 차감) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 한 정산 월에만 더해지거나 빠지는 항목 한 건.
 *
 * <p>TICA·하우머치·스텝노트 벤치마크: 상여금·인센티브 같은 추가 지급(과세/비과세)과
 * 가불·기타 차감을 월별로 기록한다. 귀속 월({@code yyyy-MM})과 근무지({@code workplaceId},
 * 빈 문자열이면 공통)로 어느 정산에 들어갈지 정한다.
 */
public final class PayAdjustment {
  public String id = "";
  /** 적용 근무지 id. 빈 문자열이면 공통(정산 전체에 한 번). */
  public String workplaceId = "";
  /** 귀속 월(yyyy-MM). 잘못된 값이면 저장·복원에서 빠진다. */
  public String month = "";
  /** 항목명 — 예: 상여금, 인센티브, 교통비, 가불, 기타 차감. */
  public String label = "";
  /** 금액(원, 0 이상). 차감이어도 양수로 저장하고 {@link #deduct}로 방향을 정한다. */
  public long amount = 0;
  /** true = 차감(가불·기타 차감), false = 지급(상여금·인센티브·교통비). */
  public boolean deduct = false;
  /** 지급 항목이 과세 대상인지(소득·4대보험 공제 대상에 포함). 차감 항목에는 쓰지 않는다. */
  public boolean taxable = true;

  /** v0.2.4: 화면 1탭 프리셋 칩 이름. */
  public static final String[] PRESETS = {"상여금", "인센티브", "교통비", "가불", "기타 차감"};

  /** v0.2.4: 프리셋 이름으로 기본값(구분·과세)이 채워진 새 항목을 만든다. */
  public static PayAdjustment preset(String label) {
    PayAdjustment a = new PayAdjustment();
    a.label = label == null ? "" : label;
    if ("가불".equals(a.label) || "기타 차감".equals(a.label)) {
      a.deduct = true;
      a.taxable = false;
    } else if ("교통비".equals(a.label)) {
      a.deduct = false;
      a.taxable = false;
    } else {
      a.deduct = false;
      a.taxable = true;
    }
    return a;
  }

  /** v0.2.4: "2026년 12월" 정산의 귀속 월 키(yyyy-MM). */
  public static String monthKey(int year, int month) {
    return String.format(java.util.Locale.ROOT, "%04d-%02d", year, month);
  }

  /**
   * v0.2.4: 귀속 월 입력을 yyyy-MM으로 정리한다. "2026-12"·"2026.12"·"2026/12"·"2026-12-01"·
   * "202612"을 읽고, 월이 1~12 밖이거나 읽을 수 없으면 빈 문자열.
   */
  public static String normalizeMonth(String raw) {
    if (raw == null) return "";
    StringBuilder digits = new StringBuilder();
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c >= '0' && c <= '9') digits.append(c);
      else if (c != '-' && c != '.' && c != '/' && c != ' ') return "";
    }
    String d = digits.toString();
    if (d.length() != 6 && d.length() != 8) return "";
    int year = Integer.parseInt(d.substring(0, 4));
    int month = Integer.parseInt(d.substring(4, 6));
    if (year < 1900 || year > 2999) return "";
    if (month < 1 || month > 12) return "";
    return String.format(java.util.Locale.ROOT, "%04d-%02d", year, month);
  }

  /** v0.2.4: 저장된 귀속 월 키가 yyyy-MM 형식으로 유효한지. */
  public static boolean isValidMonth(String key) {
    if (key == null || key.length() != 7 || key.charAt(4) != '-') return false;
    return key.equals(normalizeMonth(key));
  }

  /** v0.2.4: "2026-12" → "2026년 12월". 잘못된 값이면 빈 문자열. */
  public static String monthLabel(String key) {
    String k = normalizeMonth(key);
    if (k.isEmpty()) return "";
    int year = Integer.parseInt(k.substring(0, 4));
    int month = Integer.parseInt(k.substring(5, 7));
    return year + "년 " + month + "월";
  }

  /** v0.2.4: 부호가 붙은 금액 — 지급은 +, 차감은 -. */
  public long signedAmount() {
    long v = Math.max(0L, amount);
    return deduct ? -v : v;
  }

  /** v0.2.4: 구분 라벨("지급" / "차감")과 과세 라벨("과세" / "비과세")을 합친 한 줄. */
  public String kindLabel() {
    if (deduct) return "차감";
    return taxable ? "지급 · 과세" : "지급 · 비과세";
  }

  public PayAdjustment copy() {
    PayAdjustment a = new PayAdjustment();
    a.id = id == null ? "" : id;
    a.workplaceId = workplaceId == null ? "" : workplaceId;
    a.month = normalizeMonth(month);
    a.label = label == null ? "" : label;
    a.amount = Math.max(0L, amount);
    a.deduct = deduct;
    a.taxable = taxable;
    return a;
  }
}
