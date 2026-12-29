// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 금액 입력칸 글자 → long (순수 Java, Android 의존 없음).
// v0.4.6 — 상한 초과·음수·비숫자 금액을 조용히 자르지 않고 상태·오류 문장·초안(Draft)으로 알린다.
package dev.warage.paycal;

/**
 * 금액 입력칸의 글자(예: "1,900,000원")를 원(long)으로 읽는다.
 *
 * <p>v0.3.1: 예전 {@code MainActivity.parseMoney}는 19자리 이상 입력에서 {@code Long.parseLong}이
 * 예외를 던지면 0을 돌려줬다. 그러면 "실제 입금액" 칸에 한도를 넘는 큰 숫자를 넣고 [입금액 저장]을
 * 눌렀을 때 0원으로 읽혀 <b>저장된 입금액이 지워졌다</b>(“실제 입금액을 지웠습니다”).
 * {@link #parse(String)}는 너무 큰 숫자를 {@link Long#MAX_VALUE}로 포화시켜 호출부가 저장 한도
 * ({@link PayStore#MAX_ADJUSTMENT_AMOUNT} 등)로 자르게 한다 — 저장 한도값으로 저장되고 지워지지 않는다.
 * {@code MainActivity.parseIntOr}이 정수에서 쓰는 것과 같은 규칙이다.
 *
 * <p>v0.4.6 (금액 입력칸 상한 초과 인라인 오류 + 저장 차단): 금액 칸이 상한({@link PayStore#MAX_*})을
 * 넘으면 {@code Math.min(max, parseMoney(...))}로 <b>조용히 상한값으로 바꿔 저장</b>하던 것을 막는다.
 * {@link #state(String, long, long)}·{@link #errorText(String, String, long, long)}·{@link Draft}가
 * 범위 밖(예: 최대 100,000,000원 초과)·음수·비숫자·빈 칸을 구분해 알려 주고 화면은 인라인 오류 + 토스트로
 * 안내하며 저장을 막는다. 기존 {@link #parse(String)}·{@link #clamp(long, long)}는 백업·옛 경로 호환용으로 남긴다.
 */
public final class MoneyInput {
  private MoneyInput() {}

  /** 빈 칸. */
  public static final int STATE_EMPTY = NumberInput.STATE_EMPTY;
  /** [min, max] 안의 금액 — 적용해도 되는 유일한 상태. */
  public static final int STATE_VALID = NumberInput.STATE_VALID;
  /** 숫자가 아닌 글자(문자·소수점·전각/아랍어 숫자 등). */
  public static final int STATE_INVALID = NumberInput.STATE_INVALID;
  /** 금액이지만 범위 밖(음수·상한 초과·하한 미만·자릿수 초과). */
  public static final int STATE_RANGE = NumberInput.STATE_RANGE;

  /** v0.4.6: 입력 초안으로 보관할 글자 상한 — 상한을 넘긴 큰 금액도 몇 자 더 보관해 오류를 복원한다. */
  public static final int MAX_DRAFT_CHARS = 21;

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

  // ---------------------------------------------------------------- v0.4.6 엄격한 금액 판정

  /** 엄격하게 읽은 금액 한 벌 — 상태와 값, 그리고 실패 이유(음수·하한 미만·상한 초과). */
  private static final class Scan {
    int state = STATE_EMPTY;
    long value = 0L;
    boolean negative = false;
    boolean aboveMax = false;
    boolean belowMin = false;
  }

  /**
   * 입력 글자를 엄격하게 판정한다. 앞뒤 공백은 허용하고, 숫자 사이의 쉼표(천 단위 구분)와 끝의 「원」은
   * 받아 준다. 그 밖의 글자(문자·소수점·전각/아랍어 숫자·기호)는 {@link #STATE_INVALID}, 음수·상한 초과·
   * 하한 미만·18자리 초과는 {@link #STATE_RANGE}다.
   */
  private static Scan scan(String raw, long min, long max) {
    Scan out = new Scan();
    if (raw == null) return out;
    String s = raw.trim();
    if (s.isEmpty()) return out;
    if (s.endsWith("원")) s = s.substring(0, s.length() - 1).trim();
    if (s.isEmpty()) {
      out.state = STATE_INVALID;
      return out;
    }
    int i = 0;
    boolean neg = false;
    char first = s.charAt(0);
    if (first == '-' || first == '+') {
      neg = first == '-';
      i = 1;
    }
    long v = 0L;
    int digits = 0;
    boolean overflow = false;
    for (; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == ',') continue;
      if (c < '0' || c > '9') {
        out.state = STATE_INVALID;
        return out;
      }
      digits++;
      if (digits > 18 || (!overflow && v > (Long.MAX_VALUE - (c - '0')) / 10L)) {
        overflow = true;
        continue;
      }
      v = v * 10L + (c - '0');
    }
    if (digits == 0) {
      out.state = STATE_INVALID;
      return out;
    }
    if (overflow) {
      out.state = STATE_RANGE;
      out.aboveMax = !neg;
      out.belowMin = neg;
      out.negative = neg;
      out.value = neg ? Long.MIN_VALUE : Long.MAX_VALUE;
      return out;
    }
    if (neg) v = -v;
    out.value = v;
    out.negative = v < 0L;
    if (v < min) {
      out.state = STATE_RANGE;
      if (v < 0L) out.negative = true;
      out.belowMin = true;
      return out;
    }
    if (v > max) {
      out.state = STATE_RANGE;
      out.aboveMax = true;
      return out;
    }
    out.state = STATE_VALID;
    return out;
  }

  /** 원시 글자를 [min, max]와 견줘 EMPTY / VALID / INVALID / RANGE로 분류한다. */
  public static int state(String raw, long min, long max) {
    return scan(raw, min, max).state;
  }

  /** [min, max] 안의 금액일 때만 true — [저장]·[추가]·[반영]이 적용해도 되는지. */
  public static boolean isValid(String raw, long min, long max) {
    return state(raw, min, max) == STATE_VALID;
  }

  /** 유효한 글자의 금액. 잘못된 글자면 0 (호출부는 먼저 {@link #isValid}로 확인한다). */
  public static long value(String raw) {
    Scan s = scan(raw, 0L, Long.MAX_VALUE);
    return s.state == STATE_VALID ? s.value : 0L;
  }

  /** 비숫자 입력 안내 — "금액 값은 숫자로 입력해 주세요". */
  public static String invalidText(String label) {
    return name(label, "금액") + " 값은 숫자로 입력해 주세요";
  }

  /** 빈 칸 안내 — "금액 값을 입력해 주세요". */
  public static String requiredText(String label) {
    return name(label, "금액") + " 값을 입력해 주세요";
  }

  /** 음수 안내 — "금액 값은 0원보다 작을 수 없습니다". */
  public static String negativeText(String label) {
    return name(label, "금액") + " 값은 0원보다 작을 수 없습니다";
  }

  /**
   * 상한 초과 안내 — "최대 100,000,000원까지 입력할 수 있습니다". 하한이 1원 이상인 칸(예: 시급)은
   * 허용 범위를 함께 적는다.
   */
  public static String rangeText(String label, long min, long max) {
    if (min <= 1L) return "최대 " + won(max) + "원까지 입력할 수 있습니다";
    return name(label, "금액") + " 값은 " + won(min) + "원 이상 " + won(max) + "원 이하로 입력해 주세요";
  }

  /** 하한 미만 안내 — "시급 값은 최소 1원 이상이어야 합니다". */
  public static String belowMinText(String label, long min) {
    return name(label, "금액") + " 값은 최소 " + won(min) + "원 이상이어야 합니다";
  }

  /** 칸의 원시 글자에 맞는 인라인 오류 문장. 유효하면 null. */
  public static String errorText(String raw, String label, long min, long max) {
    Scan s = scan(raw, min, max);
    if (s.state == STATE_VALID) return null;
    if (s.state == STATE_EMPTY) return requiredText(label);
    if (s.state == STATE_INVALID) return invalidText(label);
    if (s.negative) return negativeText(label);
    if (s.aboveMax) return rangeText(label, min, max);
    if (s.belowMin) return belowMinText(label, min);
    return rangeText(label, min, max);
  }

  private static String name(String label, String fallback) {
    return label == null || label.isEmpty() ? fallback : label;
  }

  private static String won(long v) {
    return PayRules.won(v);
  }

  // ---------------------------------------------------------------- v0.4.6 입력 초안(Draft)

  /**
   * v0.4.6: 금액 칸의 입력 초안 — onPause·재생성·다시 그리기·테마/언어 전환 뒤에도 입력 중 글자와
   * 인라인 오류를 복원하기 위해 원문과 검증 결과(상태·문구)를 함께 담는다. 저장 전에는 절대 값으로
   * 적용하지 않는다.
   */
  public static final class Draft {
    public final String raw;
    public final int state;
    public final String message;
    public final boolean valid;

    private Draft(String raw, int state, String message, boolean valid) {
      this.raw = raw == null ? "" : raw;
      this.state = state;
      this.message = message == null ? "" : message;
      this.valid = valid;
    }

    /** 원문 글자로 금액 초안을 만든다(검증 규칙은 {@link MoneyInput#state}와 같다). */
    public static Draft of(String raw, long min, long max, String label) {
      String r = draftText(raw);
      int st = state(r, min, max);
      String msg;
      if (st == STATE_VALID) msg = "";
      else if (st == STATE_EMPTY) msg = requiredText(label);
      else msg = errorText(r, label, min, max);
      return new Draft(r, st, msg == null ? "" : msg, st == STATE_VALID);
    }

    /** 초안이 지금 저장된 값과 달라 아직 적용되지 않았는지. */
    public boolean dirty(long savedValue) {
      return !valid || value(raw) != savedValue;
    }
  }

  /** 입력 초안으로 보관할 글자를 다듬는다 — C0/DEL 제어 문자를 버리고 최대 {@value #MAX_DRAFT_CHARS}글자. */
  public static String draftText(String raw) {
    if (raw == null) return "";
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < raw.length() && sb.length() < MAX_DRAFT_CHARS; i++) {
      char c = raw.charAt(i);
      if (c < 0x20 || c == 0x7f) continue;
      sb.append(c);
    }
    return sb.toString();
  }
}
