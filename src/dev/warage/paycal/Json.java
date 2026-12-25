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

  /** JSON 문자열 리터럴(따옴표 포함). */
  public static String quote(String s) {
    if (s == null) return "\"\"";
    StringBuilder sb = new StringBuilder(s.length() + 2);
    sb.append('"');
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '"': sb.append("\\\""); break;
        case '\\': sb.append("\\\\"); break;
        case '\n': sb.append("\\n"); break;
        case '\r': sb.append("\\r"); break;
        case '\t': sb.append("\\t"); break;
        case '\b': sb.append("\\b"); break;
        case '\f': sb.append("\\f"); break;
        default:
          if (c < 0x20) sb.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) c));
          else sb.append(c);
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

  public static Object parse(String text) {
    if (text == null) throw new IllegalArgumentException("JSON이 비어 있습니다");
    Parser p = new Parser(text);
    p.skipWs();
    Object v = p.readValue();
    p.skipWs();
    if (p.pos < p.s.length()) throw new IllegalArgumentException("JSON 끝에 불필요한 글자가 있습니다 (" + p.pos + ")");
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

  public static long num(Map<String, Object> m, String key, long fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v instanceof Number) return ((Number) v).longValue();
    if (v instanceof String) {
      try {
        return Long.parseLong(((String) v).replace(",", "").trim());
      } catch (RuntimeException ignored) {
      }
    }
    return fallback;
  }

  public static boolean bool(Map<String, Object> m, String key, boolean fallback) {
    if (m == null) return fallback;
    Object v = m.get(key);
    if (v instanceof Boolean) return (Boolean) v;
    if (v instanceof String) return "true".equalsIgnoreCase((String) v) || "1".equals(v);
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
    final String s;
    int pos;

    Parser(String s) {
      this.s = s;
    }

    void skipWs() {
      while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
    }

    Object readValue() {
      skipWs();
      if (pos >= s.length()) throw new IllegalArgumentException("JSON이 예상보다 빨리 끝났습니다");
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
        throw new IllegalArgumentException("알 수 없는 값 (" + pos + ")");
      }
      return readNumber();
    }

    Map<String, Object> readObject() {
      Map<String, Object> m = new LinkedHashMap<>();
      pos++; // {
      skipWs();
      if (pos < s.length() && s.charAt(pos) == '}') {
        pos++;
        return m;
      }
      while (true) {
        skipWs();
        if (pos >= s.length() || s.charAt(pos) != '"') throw new IllegalArgumentException("객체 키가 문자열이 아닙니다 (" + pos + ")");
        String k = readString();
        skipWs();
        if (pos >= s.length() || s.charAt(pos) != ':') throw new IllegalArgumentException("':'가 없습니다 (" + pos + ")");
        pos++;
        m.put(k, readValue());
        skipWs();
        if (pos >= s.length()) throw new IllegalArgumentException("객체가 닫히지 않았습니다");
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == '}') {
          pos++;
          return m;
        }
        throw new IllegalArgumentException("객체 구분자가 잘못됐습니다 (" + pos + ")");
      }
    }

    List<Object> readArray() {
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
        if (pos >= s.length()) throw new IllegalArgumentException("배열이 닫히지 않았습니다");
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == ']') {
          pos++;
          return l;
        }
        throw new IllegalArgumentException("배열 구분자가 잘못됐습니다 (" + pos + ")");
      }
    }

    String readString() {
      pos++; // opening quote
      StringBuilder sb = new StringBuilder();
      while (pos < s.length()) {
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
                try {
                  sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                } catch (NumberFormatException ex) {
                  throw new IllegalArgumentException("잘못된 \\u 이스케이프");
                }
                pos += 4;
              }
              break;
            default: sb.append(e);
          }
        } else {
          sb.append(c);
        }
      }
      throw new IllegalArgumentException("문자열이 닫히지 않았습니다");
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
      throw new IllegalArgumentException("불리언이 아닙니다 (" + pos + ")");
    }

    Object readNumber() {
      int start = pos;
      if (pos < s.length() && (s.charAt(pos) == '-' || s.charAt(pos) == '+')) pos++;
      while (pos < s.length()) {
        char c = s.charAt(pos);
        if ((c >= '0' && c <= '9') || c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') pos++;
        else break;
      }
      if (start == pos) throw new IllegalArgumentException("숫자가 아닙니다 (" + pos + ")");
      String num = s.substring(start, pos);
      try {
        if (num.indexOf('.') < 0 && num.indexOf('e') < 0 && num.indexOf('E') < 0) return Long.parseLong(num);
        return Double.parseDouble(num);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("잘못된 숫자: " + num);
      }
    }
  }
}
