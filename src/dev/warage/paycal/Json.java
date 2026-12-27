// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 작은 JSON 읽기/쓰기 도우미 (순수 Java, 백업·복원용).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 외부 라이브러리 없이 쓰는 최소 JSON 파서·이스케이프. */
public final class Json {
  private Json() {}

  /**
   * JSON 문자열 리터럴(따옴표 포함).
   * v0.0.5: 짝이 없는 서로게이트(깨진 UTF-8에서 읽은 U+FFFD 대신 남은 반쪽 이모지 등)는
   * U+FFFD로 바꿔 출력이 언제나 올바른 UTF-8이 되게 한다. 정상 이모지(서로게이트 쌍)는 그대로 둔다.
   */
  public static String quote(String s) {
    if (s == null) return "\"\"";
    StringBuilder sb = new StringBuilder(s.length() + 2);
    sb.append('"');
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          sb.append(c).append(s.charAt(i + 1));
          i++;
        } else {
          sb.append('\uFFFD');
        }
        continue;
      }
      if (Character.isLowSurrogate(c)) {
        sb.append('\uFFFD');
        continue;
      }
      switch (c) {
        case '"': sb.append("\\\""); break;
        case '\\': sb.append("\\\\"); break;
        case '\n': sb.append("\\n"); break;
        case '\r': sb.append("\\r"); break;
        case '\t': sb.append("\\t"); break;
        case '\b': sb.append("\\b"); break;
        case '\f': sb.append("\\f"); break;
        default:
          // v0.0.9: DEL·U+FFFE·U+FFFF는 XML 1.0(SharedPreferences 저장)에서 쓸 수 없는 글자라
          // JSON 유니코드 이스케이프로만 내보낸다(JSON 값은 그대로 읽고, SharedPreferences XML은 안전).
          // v0.1.6: 유니코드 줄바꿈(U+2028·U+2029)도 JSON 유니코드 이스케이프로 내보내 한 줄 JSON·안전한 임베드를 유지한다.
          // v0.2.1: C1 제어 문자(U+0080–U+009F — U+0085 NEL·U+009B CSI 등)도 \\uXXXX로 이스케이프한다.
          // 예전에는 0x20 미만과 DEL만 이스케이프해 저장된 C1이 내보내기 JSON에 원문으로 나왔다.
          if (c < 0x20 || Character.isISOControl(c) || c == 0xFFFE || c == 0xFFFF || c == 0x2028 || c == 0x2029) {
            sb.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) c));
          } else {
            sb.append(c);
          }
      }
    }
    sb.append('"');
    return sb.toString();
  }

  /** 키-값 쌍을 JSON 객체로. 값은 String, Number, Boolean, null, Map, List 모두 가능. */
  public static String obj(Object... kv) {
    StringBuilder sb = new StringBuilder("{");
    for (int i = 0; i + 1 < kv.length; i += 2) {
      if (i > 0) sb.append(',');
      sb.append(quote(String.valueOf(kv[i]))).append(':').append(value(kv[i + 1]));
    }
    return sb.append('}').toString();
  }

  public static String value(Object v) {
    if (v == null) return "null";
    if (v instanceof String) return quote((String) v);
    if (v instanceof Boolean) return ((Boolean) v) ? "true" : "false";
    if (v instanceof Number) {
      if (v instanceof Double || v instanceof Float) {
        double d = ((Number) v).doubleValue();
        if (d == Math.rint(d) && !Double.isInfinite(d)) return Long.toString((long) d);
        return java.math.BigDecimal.valueOf(d).toPlainString();
      }
      return String.valueOf(((Number) v).longValue());
    }
    if (v instanceof Map) {
      StringBuilder sb = new StringBuilder("{");
      boolean first = true;
      for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
        if (!first) sb.append(',');
        first = false;
        sb.append(quote(String.valueOf(e.getKey()))).append(':').append(value(e.getValue()));
      }
      return sb.append('}').toString();
    }
    if (v instanceof List) {
      StringBuilder sb = new StringBuilder("[");
      boolean first = true;
      for (Object o : (List<?>) v) {
        if (!first) sb.append(',');
        first = false;
        sb.append(value(o));
      }
      return sb.append(']').toString();
    }
    return quote(String.valueOf(v));
  }

  // ---------------------------------------------------------------- parse

  /** v0.1.0: {@code s[at..at+4)} 정확히 4자리 hex(0-9a-fA-F)인지. 부호(+/-)·공백·전각 문자는 거부한다. */
  static boolean isHex4(String s, int at) {
    if (s == null || at < 0 || at + 4 > s.length()) return false;
    for (int i = 0; i < 4; i++) {
      char c = s.charAt(at + i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
      if (!hex) return false;
    }
    return true;
  }

  /**
   * v0.3.0: 짝 없는 서로게이트(반쪽 이모지 — 예: 잘린 {@code \\uD83D} 이스케이프)를 버린다.
   * 정상적인 서로게이트 쌍(이모지)은 그대로 둔다. 요약·안내 문구를 자르기 전에 불러
   * 깨진 글자가 화면·공유 글에 남지 않게 한다. 문자열이 이미 올바르면 같은 객체를 돌려준다.
   */
  public static String stripLoneSurrogates(String s) {
    if (s == null) return "";
    boolean clean = true;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          i++;
          continue;
        }
        clean = false;
        break;
      }
      if (Character.isLowSurrogate(c)) {
        clean = false;
        break;
      }
    }
    if (clean) return s;
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); ) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          sb.append(c).append(s.charAt(i + 1));
          i += 2;
        } else {
          i++;
        }
        continue;
      }
      if (Character.isLowSurrogate(c)) {
        i++;
        continue;
      }
      sb.append(c);
      i++;
    }
    return sb.toString();
  }


  /**
   * v0.0.4: JSON 문법 오류. 몇 번째 줄·칸에서 무엇이 잘못됐는지 함께 담는다(백업 복원 사전 검증 안내용).
   */
  public static final class ParseException extends IllegalArgumentException {
    public final int position;
    public final int line;
    public final int column;

    ParseException(String message, int position, int line, int column) {
      super(message + " (" + line + "번째 줄 " + column + "번째 칸)");
      this.position = position;
      this.line = line;
      this.column = column;
    }
  }

  /** 앞쪽의 UTF-8 BOM(U+FEFF)을 제거한 문자열. BOM은 JSON 문법의 공백이 아니다. */
  public static String stripBom(String text) {
    if (text == null) return null;
    int i = 0;
    while (i < text.length() && text.charAt(i) == '\uFEFF') i++;
    return i == 0 ? text : text.substring(i);
  }

  /**
   * v0.0.8: 맨 앞뿐 아니라 <b>앞쪽 공백 사이에 섞인</b> BOM(U+FEFF)도 함께 제거한다.
   * 예: {@code " \uFEFF{...}"} 같은 파일(공백·줄바꿈 뒤에 BOM)이 백업 검증과 .sha256 해석에서
   * 서로 다르게 취급되던 문제 → 이제 양쪽이 같은 규칙을 쓴다. BOM이 앞쪽에 없으면 원본을 그대로 돌려준다.
   */
  public static String stripLeadingBom(String text) {
    if (text == null) return null;
    int i = 0;
    boolean bom = false;
    while (i < text.length() && (Character.isWhitespace(text.charAt(i)) || text.charAt(i) == '\uFEFF')) {
      if (text.charAt(i) == '\uFEFF') bom = true;
      i++;
    }
    if (!bom) return text;
    StringBuilder sb = new StringBuilder(text.length());
    for (int k = 0; k < i; k++) {
      char c = text.charAt(k);
      if (c != '\uFEFF') sb.append(c);
    }
    return sb.append(text, i, text.length()).toString();
  }

  public static Object parse(String text) {
    if (text == null) throw new IllegalArgumentException("JSON이 비어 있습니다");
    Parser p = new Parser(text);
    p.skipWs();
    Object v = p.readValue();
    p.skipWs();
    if (p.pos < p.s.length()) throw p.err("JSON 끝에 불필요한 글자가 있습니다", p.pos);
    return v;
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> parseObject(String text) {
    Object o = parse(text);
    if (!(o instanceof Map)) throw new IllegalArgumentException("JSON 객체가 아닙니다");
    return (Map<String, Object>) o;
  }

  public static String str(Map<String, Object> m, String key, String fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v == null) return fallback;
    return String.valueOf(v);
  }

  /**
   * v0.2.6: 소수 숫자(예: 연간 유급휴가 15.5일) — 숫자면 double 값, ASCII 소수 문자열이면 파싱, 아니면 fallback.
   */
  public static double numDecimal(Map<String, Object> m, String key, double fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v instanceof Number) {
      double d = ((Number) v).doubleValue();
      return Double.isNaN(d) || Double.isInfinite(d) ? fallback : d;
    }
    if (v instanceof String) {
      String s = ((String) v).replace(",", "").replace("\uFEFF", "").trim();
      if (isAsciiDecimal(s)) {
        try {
          double d = Double.parseDouble(s);
          return Double.isNaN(d) || Double.isInfinite(d) ? fallback : d;
        } catch (RuntimeException ignored) {
        }
      }
    }
    return fallback;
  }

  /** 부호(선택) + ASCII 0-9 + 소수점 하나 — 최소 한 자리 숫자. */
  static boolean isAsciiDecimal(String s) {
    if (s == null || s.isEmpty()) return false;
    int i = 0;
    if (s.charAt(0) == '+' || s.charAt(0) == '-') i = 1;
    boolean digit = false;
    boolean dot = false;
    for (; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c >= '0' && c <= '9') {
        digit = true;
      } else if (c == '.' && !dot) {
        dot = true;
      } else {
        return false;
      }
    }
    return digit;
  }

  public static long num(Map<String, Object> m, String key, long fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v instanceof Number) return ((Number) v).longValue();
    if (v instanceof String) {
      // v0.1.5: 문자열로 적힌 숫자에 중간·앞에 섞인 U+FEFF BOM은 보고, 지워서 읽는다.
      // 예전에는 "\uFEFF12000"이 Long.parseLong에서 실패해 기본값(시급 10,320원)으로 바뀌었다.
      // v0.1.7: Long.parseLong은 전각·아랍어 숫자(１２３·١٢٣)도 숫자로 읽는다 — ASCII 0-9(+부호)만 받는다.
      String s = ((String) v).replace(",", "").replace("\uFEFF", "").trim();
      if (isAsciiInt(s)) {
        try {
          return Long.parseLong(s);
        } catch (RuntimeException ignored) {
        }
      }
    }
    return fallback;
  }

  /**
   * v0.1.7: 부호(선택) + ASCII 0-9만으로 된 정수 문자열인지. 전각(FULLWIDTH)·아랍어-인도 숫자,
   * 공백·구분자·소수점은 거부한다(Long.parseLong/Integer.parseInt는 Character.digit을 써서
   * 유니코드 숫자를 그대로 받으므로 파싱 전에 ASCII만 받는다).
   */
  static boolean isAsciiInt(String s) {
    if (s == null || s.isEmpty()) return false;
    int i = (s.charAt(0) == '+' || s.charAt(0) == '-') ? 1 : 0;
    if (i >= s.length()) return false;
    for (; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /**
   * v0.3.3: 보관(archived) 표시를 읽는 엄격한 규칙 — true/false(불리언), 숫자 1(또는 0), 문자열 "true"/"1"(대소문자 무시)만
   * true로 본다. 예전에는 숫자 2·-1이나 문자열 "TRUE"도 Json.bool에서 true가 되어 BackupValidator의
   * "true·1만 보관으로 읽습니다" 안내와 복원 결과가 어긋났다.
   */
  public static boolean archivedFlag(Object v) {
    if (v instanceof Boolean) return (Boolean) v;
    if (v instanceof Number) return ((Number) v).longValue() == 1L;
    if (v instanceof String) {
      String s = ((String) v).replace("\uFEFF", "").trim();
      return "true".equalsIgnoreCase(s) || "1".equals(s);
    }
    return false;
  }

  public static boolean bool(Map<String, Object> m, String key, boolean fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v instanceof Boolean) return (Boolean) v;
    if (v instanceof String) {
      String s = ((String) v).replace("\uFEFF", "").trim();
      return "true".equalsIgnoreCase(s) || "1".equals(s);
    }
    if (v instanceof Number) return ((Number) v).longValue() != 0;
    return fallback;
  }

  @SuppressWarnings("unchecked")
  public static List<Object> list(Map<String, Object> m, String key) {
    if (m == null) return new ArrayList<>();
    Object v = m.get(key);
    if (v instanceof List) return (List<Object>) v;
    return new ArrayList<>();
  }

  private static final class Parser {
    /** v0.0.5: 거대하게 중첩된 배열([[[…])로 인한 StackOverflowError를 막는 깊이 상한. */
    static final int MAX_DEPTH = 64;
    final String s;
    int pos;
    int depth;

    Parser(String s) {
      this.s = s;
    }

    /** 문법 오류 위치를 줄·칸으로 바꿔 ParseException을 만든다. */
    ParseException err(String message, int at) {
      int p = Math.max(0, Math.min(at, s.length()));
      int line = 1;
      int col = 1;
      for (int i = 0; i < p; i++) {
        char ch = s.charAt(i);
        if (ch == '\n' || ch == '\u2028' || ch == '\u2029') {
          line++;
          col = 1;
        } else {
          col++;
        }
      }
      return new ParseException(message, p, line, col);
    }

    void skipWs() {
      // v0.0.4: UTF-8 BOM(U+FEFF)도 공백처럼 건너뛴다(파일로 저장한 백업에 BOM이 붙어 있어도 읽는다).
      while (pos < s.length()
          && (Character.isWhitespace(s.charAt(pos)) || s.charAt(pos) == '\uFEFF')) pos++;
    }

    Object readValue() {
      skipWs();
      if (pos >= s.length()) throw err("JSON이 예상보다 빨리 끝났습니다", pos);
      char c = s.charAt(pos);
      if (c == '{') return readObject();
      if (c == '[') return readArray();
      if (c == '"') return readString();
      if (c == 't' || c == 'f') return readBool();
      if (c == 'n') {
        if (s.startsWith("null", pos)) {
          pos += 4;
          return null;
        }
        throw err("알 수 없는 값", pos);
      }
      return readNumber();
    }

    Map<String, Object> readObject() {
      if (++depth > MAX_DEPTH) throw err("JSON 중첩이 너무 깊습니다(최대 " + MAX_DEPTH + "단계)", pos);
      try {
        return readObjectBody();
      } finally {
        depth--;
      }
    }

    private Map<String, Object> readObjectBody() {
      Map<String, Object> m = new LinkedHashMap<>();
      pos++; // {
      skipWs();
      if (pos < s.length() && s.charAt(pos) == '}') {
        pos++;
        return m;
      }
      while (true) {
        skipWs();
        if (pos >= s.length() || s.charAt(pos) != '"') throw err("객체 키가 문자열이 아닙니다", pos);
        String k = readString();
        skipWs();
        if (pos >= s.length() || s.charAt(pos) != ':') throw err("':'가 없습니다", pos);
        pos++;
        m.put(k, readValue());
        skipWs();
        if (pos >= s.length()) throw err("객체가 닫히지 않았습니다", pos);
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == '}') {
          pos++;
          return m;
        }
        throw err("객체 구분자가 잘못됐습니다", pos);
      }
    }

    List<Object> readArray() {
      if (++depth > MAX_DEPTH) throw err("JSON 중첩이 너무 깊습니다(최대 " + MAX_DEPTH + "단계)", pos);
      try {
        return readArrayBody();
      } finally {
        depth--;
      }
    }

    private List<Object> readArrayBody() {
      List<Object> l = new ArrayList<>();
      pos++; // [
      skipWs();
      if (pos < s.length() && s.charAt(pos) == ']') {
        pos++;
        return l;
      }
      while (true) {
        l.add(readValue());
        skipWs();
        if (pos >= s.length()) throw err("배열이 닫히지 않았습니다", pos);
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == ']') {
          pos++;
          return l;
        }
        throw err("배열 구분자가 잘못됐습니다", pos);
      }
    }

    String readString() {
      pos++; // opening quote
      StringBuilder sb = new StringBuilder();
      while (pos < s.length()) {
        int at = pos;
        char c = s.charAt(pos++);
        if (c == '"') return sb.toString();
        if (c == '\\') {
          if (pos >= s.length()) break;
          char e = s.charAt(pos++);
          switch (e) {
            case 'n': sb.append('\n'); break;
            case 'r': sb.append('\r'); break;
            case 't': sb.append('\t'); break;
            case 'b': sb.append('\b'); break;
            case 'f': sb.append('\f'); break;
            case 'u':
              if (pos + 4 <= s.length()) {
                // v0.1.0: 4자리 hex만 허용한다(Integer.parseInt는 부호 '+'/'-'도 받아 \\u-001이 깨진 글자가 됐다).
                if (!isHex4(s, pos)) throw err("잘못된 \\u 이스케이프", pos);
                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                pos += 4;
              } else {
                throw err("\\u 이스케이프가 잘렸습니다", pos);
              }
              break;
            default: sb.append(e);
          }
        } else {
          // v0.1.5: JSON 문자열 안의 날것 제어문자(U+0000~U+001F)는 RFC 8259가 금지한다 — 손상된 JSON으로 거절한다.
          // (\\n·\\u0000처럼 이스케이프된 제어문자는 그대로 읽어 PayStore.cleanText가 정리·경고한다.)
          // v0.1.6: U+2028·U+2029는 RFC 8259 문자열에서 허용되므로 그대로 읽고, 복원 때 PayStore.cleanText가
          // 줄바꿈(\n)으로 정리한다(내보낼 때는 quote가 \\u2028·\\u2029로 이스케이프).
          // v0.2.1: C1 제어 문자(U+0080–U+009F)도 RFC 8259가 허용하므로 그대로 읽고, 복원 때 cleanText가 지운다
          // (예전 버전이 원문으로 내보낸 C1도 있는 백업을 읽을 수 있게).
          if (c < 0x20) throw err("문자열 안에 이스케이프되지 않은 제어문자가 있습니다", at);
          sb.append(c);
        }
      }
      throw err("문자열이 닫히지 않았습니다", s.length());
    }

    Boolean readBool() {
      if (s.startsWith("true", pos)) {
        pos += 4;
        return Boolean.TRUE;
      }
      if (s.startsWith("false", pos)) {
        pos += 5;
        return Boolean.FALSE;
      }
      throw err("불리언이 아닙니다", pos);
    }

    /**
     * v0.3.3: RFC 8259 숫자 문법을 엄격히 검사한다 — [ '-' ] ( '0' | 1-9 *DIGIT ) [ '.' 1*DIGIT ] [ e/E [+/-] 1*DIGIT ].
     * 예전에는 숫자처럼 보이는 글자를 최대한 모아 Double/Long.parseLong에 넘겨, 앞 0(01·-01), 끝 점(1.),
     * 앞 점(.5), 숫자 없는 지수(1e·1e+), 앞 부호(+1)를 받아들였다.
     */
    Object readNumber() {
      int start = pos;
      if (pos < s.length() && s.charAt(pos) == '-') pos++;
      if (pos >= s.length()) throw err("숫자가 아닙니다", start);
      char c = s.charAt(pos);
      if (c == '0') {
        pos++;
        if (pos < s.length() && isAsciiDigit(s.charAt(pos))) throw err("숫자 앞에 0이 올 수 없습니다", start);
      } else if (c >= '1' && c <= '9') {
        pos++;
        while (pos < s.length() && isAsciiDigit(s.charAt(pos))) pos++;
      } else {
        throw err("숫자가 아닙니다", start);
      }
      boolean floating = false;
      if (pos < s.length() && s.charAt(pos) == '.') {
        floating = true;
        pos++;
        if (pos >= s.length() || !isAsciiDigit(s.charAt(pos))) throw err("소수점 뒤에 숫자가 필요합니다", start);
        while (pos < s.length() && isAsciiDigit(s.charAt(pos))) pos++;
      }
      if (pos < s.length() && (s.charAt(pos) == 'e' || s.charAt(pos) == 'E')) {
        floating = true;
        pos++;
        if (pos < s.length() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) pos++;
        if (pos >= s.length() || !isAsciiDigit(s.charAt(pos))) throw err("지수에 숫자가 필요합니다", start);
        while (pos < s.length() && isAsciiDigit(s.charAt(pos))) pos++;
      }
      String num = s.substring(start, pos);
      try {
        if (!floating) return Long.parseLong(num);
        double d = Double.parseDouble(num);
        // v0.3.5: 1e999·-1e999는 Infinity로 파싱돼 예외 없이 통과했다 — 유한한 숫자만 받는다(NaN/Infinity 거부).
        if (Double.isNaN(d) || Double.isInfinite(d)) throw err("표현할 수 없는 숫자: " + num, start);
        return d;
      } catch (NumberFormatException e) {
        throw err("잘못된 숫자: " + num, start);
      }
    }

    private static boolean isAsciiDigit(char c) {
      return c >= '0' && c <= '9';
    }
  }
}
