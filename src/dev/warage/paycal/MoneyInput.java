// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 금액 입력칸 글자 → long (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * 금액 입력칸의 글자(예: "1,900,000원")를 원(long)으로 읽는다.
 *
 * <p>v0.3.1: 예전 {@code MainActivity.parseMoney}는 19자리 이상 입력에서 {@code Long.parseLong}이
 * 예외를 던지면 0을 돌려줬다. 그러면 "실제 입금액" 칸에 한도를 넘는 큰 숫자를 넣고 [입금액 저장]을
 * 눌렀을 때 0원으로 읽혀 <b>저장된 입금액이 지워졌다</b>(“실제 입금액을 지웠습니다”).
 * 이제 너무 큰 숫자는 {@link Long#MAX_VALUE}로 포화시켜 호출부가 저장 한도
 * ({@link PayStore#MAX_ADJUSTMENT_AMOUNT} 등)로 자르게 한다 — 저장 한도값으로 저장되고 지워지지 않는다.
 * {@code MainActivity.parseIntOr}이 정수에서 쓰는 것과 같은 규칙이다.
 */
public final class MoneyInput {
  private MoneyInput() {}

  /**
   * 글자에서 숫자(ASCII 0-9)만 남겨 long으로 읽는다. 숫자가 없으면 0, 19자리 이상(값이 long을 넘을 수
   * 있음)은 {@link Long#MAX_VALUE}. 18자리 이하라도 long을 넘으면 {@link Long#MAX_VALUE}.
   */
  public static long parse(String raw) {
    if (raw == null) return 0L;
    StringBuilder digits = new StringBuilder(raw.length());
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c >= '0' && c <= '9') digits.append(c);
    }
    int start = 0;
    while (start < digits.length() - 1 && digits.charAt(start) == '0') start++;
    int len = digits.length() - start;
    if (len <= 0) return 0L;
    if (len > 18) return Long.MAX_VALUE;
    try {
      return Long.parseLong(digits.substring(start));
    } catch (NumberFormatException e) {
      return Long.MAX_VALUE;
    }
  }

  /** 읽은 금액을 0~max 안으로 자른다(음수·0은 0). */
  public static long clamp(long value, long max) {
    if (value <= 0L) return 0L;
    return Math.min(value, Math.max(0L, max));
  }

  /** 입력 글자 → 0~max 안의 금액. {@code parse} 뒤 {@code clamp}를 한 번에. */
  public static long parseClamped(String raw, long max) {
    return clamp(parse(raw), max);
  }
}
