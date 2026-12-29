// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.5 → v0.4.8 → v0.4.9 → v0.5.0 → v0.5.2 → v0.5.3 → v0.5.4 → v0.5.5 → v0.5.6 — 숫자 입력칸의 엄격한 정수 판정·범위 상태·한 칸 증감 규칙 (순수 Java, Android 의존 없음).
// v0.4.7 — 금액 칸 보정 스텝(MoneyInput.step)·입력 초안(NumberInput.Draft)과 같은 상태 상수를 공유한다.
// v0.4.8 — "-0"/"-000"/"+0" 부호 붙은 0 거부 · 초안 draftText 공백 trim 후 길이 상한(교차 패치).
package dev.warage.paycal;

/**
 * PayCal v0.4.5 — 날짜·시간·숫자 입력칸이 <b>조용히 값을 바꿔 저장하지 않도록</b> 하는 순수 Java 규칙.
 *
 * <p>성욱님 지시(2026-12-29): "눌려서 숫자편집도 가능하게 해야 해. 예를 들면 13월이나 32일
 * 이상 눌리면 잘못됐다고 알려줘야 하고." 예전 {@code parseIntOr}는 글자에서 숫자만 뽑아 13월을 13으로
 * 읽고 저장 직전에 1~12로 <i>조용히 잘라</i> 저장했습니다. 이제 범위 밖·비숫자·빈 값은
 * {@link #STATE_RANGE}·{@link #STATE_INVALID}·{@link #STATE_EMPTY}로 알려 주고 화면은
 * {@link #errorText(String, int, int)}·{@link #requiredText(String, int, int)}를 보여 주며 [확인]·[저장]을
 * 막습니다.
 */
public final class NumberInput {
  private NumberInput() {}

  /** 빈 칸. */
  public static final int STATE_EMPTY = 0;
  /** [min, max] 안의 정수 — 적용해도 되는 유일한 상태. */
  public static final int STATE_VALID = 1;
  /** 정수가 아닌 글자(문자·기호·소수점·너무 긴 자리). */
  public static final int STATE_INVALID = 2;
  /** 정수이지만 [min, max] 범위 밖(예: 13월·32일·60분·101%). */
  public static final int STATE_RANGE = 3;

  /** 정수 입력칸이 받는 최대 자릿수 — 2000·1440·100000 같은 값과 터무니없는 큰 입력을 구분한다. */
  public static final int MAX_DIGITS = 9;

  /**
   * 문자열을 <b>엄격하게</b> 정수로 읽는다. 앞뒤 공백은 허용하되 ASCII 0~9만, 선택적 맨 앞 '-'는
   * 범위 밖(음수)으로 분류하기 위해 읽는다. 소수점·전각/아랍어 숫자·기호·빈 문자열·너무 긴 자리는
   * {@code Integer.MIN_VALUE}.
   */
  public static int parse(String raw) {
    if (raw == null) return Integer.MIN_VALUE;
    String s = raw.trim();
    if (s.isEmpty()) return Integer.MIN_VALUE;
    int i = 0;
    boolean neg = false;
    boolean signed = false;
    if (s.charAt(0) == '-') {
      neg = true;
      signed = true;
      i = 1;
      if (s.length() == 1) return Integer.MIN_VALUE;
    } else if (s.charAt(0) == '+') {
      signed = true;
      i = 1;
      if (s.length() == 1) return Integer.MIN_VALUE;
    }
    if (s.length() - i > MAX_DIGITS) return Integer.MIN_VALUE;
    long v = 0;
    for (; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return Integer.MIN_VALUE;
      v = v * 10 + (c - '0');
    }
    // v0.4.8 (PadGuard v0.2.7 교차 패치): "-0" / "-000" / "+0"은 정수가 아니다 — 예전에는 0으로 읽혀
    // 0~600 같은 칸에 유효한 0으로 통과했다(조용한 클램프 없이 INVALID).
    if (signed && v == 0) return Integer.MIN_VALUE;
    if (neg) v = -v;
    if (v > Integer.MAX_VALUE || v < Integer.MIN_VALUE + 1L) return Integer.MIN_VALUE;
    return (int) v;
  }

  /** 원시 글자를 [min, max]와 견줘 EMPTY / VALID / INVALID / RANGE로 분류한다. */
  public static int state(String raw, int min, int max) {
    if (raw == null || raw.trim().isEmpty()) return STATE_EMPTY;
    int v = parse(raw);
    if (v == Integer.MIN_VALUE) return STATE_INVALID;
    if (v < min || v > max) return STATE_RANGE;
    return STATE_VALID;
  }

  /** [min, max] 안의 정수일 때만 true — [확인]·[저장]이 적용해도 되는지. */
  public static boolean isValid(String raw, int min, int max) {
    return state(raw, min, max) == STATE_VALID;
  }

  /** 값을 [min, max]로 자른다(증감 버튼·초기값에만 쓴다 — 범위 밖 입력 글자를 자르는 데 쓰지 않는다). */
  public static int clamp(int value, int min, int max) {
    if (max < min) return min;
    return Math.max(min, Math.min(max, value));
  }

  /** 증감 버튼 한 번: 현재 값에서 delta만큼 옮기고 [min, max] 안으로 맞춘다. */
  public static int step(int current, int delta, int min, int max) {
    return clamp(current + delta, min, max);
  }

  /**
   * 지금 글자에서 증감 버튼 한 번. 글이 정수면(범위 밖이어도, 예: 101%에서 −) 그 정수를 기준으로 삼아
   * 101 → 100으로 고친다. 정수가 아니면 마지막 유효값에서 움직이고 결과는 항상 범위 안이다.
   */
  public static int stepFromText(String raw, int fallback, int delta, int min, int max) {
    int parsed = parse(raw);
    int base = parsed == Integer.MIN_VALUE ? fallback : parsed;
    return step(base, delta, min, max);
  }

  /** 소수점 허용 칸(연차 일수 0.5일 단위) 검사 — [min, max] 안의 소수(점 하나, ASCII 숫자)만 VALID. */
  public static int decimalState(String raw, double min, double max) {
    if (raw == null || raw.trim().isEmpty()) return STATE_EMPTY;
    String s = raw.trim();
    int digits = 0;
    int dots = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '.' || c == ',') {
        dots++;
        if (dots > 1) return STATE_INVALID;
      } else if (c >= '0' && c <= '9') {
        digits++;
      } else {
        return STATE_INVALID;
      }
    }
    if (digits == 0 || s.length() > MAX_DIGITS + 1) return STATE_INVALID;
    try {
      double v = Double.parseDouble(s.replace(',', '.'));
      if (Double.isNaN(v) || Double.isInfinite(v)) return STATE_INVALID;
      if (v < min || v > max) return STATE_RANGE;
      return STATE_VALID;
    } catch (NumberFormatException e) {
      return STATE_INVALID;
    }
  }

  /** 범위 밖·비숫자 입력에 보여 줄 인라인 오류 — "휴게시간(분) 값이 올바르지 않습니다. 0~600 범위로 입력해 주세요". */
  public static String errorText(String label, int min, int max) {
    String name = label == null || label.isEmpty() ? "값" : label;
    return name + " 값이 올바르지 않습니다. " + min + "~" + max + " 범위로 입력해 주세요";
  }

  /** 빈 칸에 보여 줄 안내 — "휴게시간(분) 값을 입력해 주세요 (0~600)". */
  public static String requiredText(String label, int min, int max) {
    String name = label == null || label.isEmpty() ? "값" : label;
    return name + " 값을 입력해 주세요 (" + min + "~" + max + ")";
  }

  /** 소수 칸 오류 — "연간 유급휴가(일) 값이 올바르지 않습니다. 0~365 범위로 입력해 주세요". */
  public static String decimalErrorText(String label, double min, double max) {
    String name = label == null || label.isEmpty() ? "값" : label;
    return name + " 값이 올바르지 않습니다. " + trimNum(min) + "~" + trimNum(max) + " 범위로 입력해 주세요";
  }

  private static String trimNum(double v) {
    if (v == Math.rint(v)) return String.valueOf((long) v);
    return String.valueOf(v);
  }

  // ---------------------------------------------------------------- v0.4.6 입력 초안(Draft)

  /** v0.4.6: 입력 초안 글자 상한 — 자릿수 검증이 거절하는 10자리 이상도 몇 자 더 보관해 오류를 복원한다. */
  public static final int MAX_DRAFT_CHARS = 18;

  /**
   * v0.4.6 (NextStop v0.1.22 NumericInput.Draft·PadCTS v1.3.0 GlassOpacity.Draft 교차 패치):
   * 입력칸에 치던 글자(초안)를 그대로 보관해 onPause·재생성·다시 그리기·언어/테마 전환 뒤에도
   * <b>입력 중 글자와 인라인 오류</b>를 복원하기 위한 값이다. 검증 전 원문(빈 칸·범위 밖·비숫자)을
   * 그대로 두며, 유효한 값이면 {@link #valid}가 true이고 {@link #message}는 빈 문자열이다.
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

    /** 정수 칸의 초안 — 원문을 다듬어 보관하고 검증 결과(상태·문구)를 함께 담는다. */
    public static Draft of(String raw, int min, int max, String label) {
      String r = draftText(raw);
      int st = state(r, min, max);
      String msg = st == STATE_VALID ? ""
          : (st == STATE_EMPTY ? requiredText(label, min, max) : errorText(label, min, max));
      return new Draft(r, st, msg, st == STATE_VALID);
    }

    /** 소수 칸의 초안 — 0.5일 단위 같은 소수 칸도 같은 규칙으로 보관한다. */
    public static Draft ofDecimal(String raw, double min, double max, String label) {
      String r = draftText(raw);
      int st = decimalState(r, min, max);
      String msg = st == STATE_VALID ? ""
          : (st == STATE_EMPTY ? label + " 값을 입력해 주세요" : decimalErrorText(label, min, max));
      return new Draft(r, st, msg, st == STATE_VALID);
    }

    /** 초안이 처음 값(저장된 값)과 달라 아직 저장되지 않았는지. */
    public boolean dirty(int savedValue) {
      if (!valid) return true;
      return !raw.equals(String.valueOf(savedValue));
    }
  }

  /**
   * v0.4.6: 입력 초안으로 보관할 글자를 다듬는다 — 제어 문자(C0·DEL)를 버리고 최대
   * {@value #MAX_DRAFT_CHARS}글자. 검증 전 원문(빈 칸·범위 밖·비숫자)을 그대로 두어 화면을 다시 그린 뒤에도
   * 글자와 오류가 복원되게 한다.
   */
  public static String draftText(String raw) {
    if (raw == null) return "";
    // v0.4.8 (NextStop v0.1.23 교차 패치): 앞뒤 공백을 먼저 지운 뒤 길이 상한을 적용한다 — 예전에는 앞의
    // 공백이 18자 예산을 차지해 뒤의 숫자가 잘렸다("                 42" → ""). 제어 문자는 버리고 결과를 다시 trim한다.
    String s = raw.trim();
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < s.length() && sb.length() < MAX_DRAFT_CHARS * 2; i++) {
      char c = s.charAt(i);
      if (c < 0x20 || c == 0x7f) continue;
      sb.append(c);
    }
    String t = sb.toString().trim();
    return t.length() > MAX_DRAFT_CHARS ? t.substring(0, MAX_DRAFT_CHARS) : t;
  }
}
