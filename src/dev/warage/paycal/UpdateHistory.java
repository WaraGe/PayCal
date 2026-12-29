// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.9 — 업데이트 확인 결과 이력(성공/실패·시각·사유, 최신 3건) 저장·읽기 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.4.9: 업데이트 카드에 보여 줄 <b>마지막 확인 결과 3줄</b>을 만드는 작은 이력 저장소다.
 *
 * <ul>
 *   <li>{@link #append(String, boolean, long, String)} — 이전 이력(JSON 배열 문자열) 맨 앞에 새 결과를
 *       넣고 최대 {@link #MAX_RECORDS}(3)건만 남긴다. 새 기록의 시각이 0 이하면 넣지 않는다.</li>
 *   <li>{@link #parse(String)} — 손상·조작된 prefs 값(비배열·4KB 초과·필드 형식 불일치)은 조용히 버리고
 *       읽을 수 있는 기록만 돌려준다.</li>
 *   <li>실패 사유는 {@link AppUpdater#cleanText(String)}로 제어·FORMAT 문자를 걷어 내고 줄바꿈을 공백으로
 *       접은 뒤 {@link #MAX_ERROR_CHARS}(120자, 서로게이트 안전) 안으로 자른다 — 예외 메시지는 원격·기기 글자라
 *       카드·TalkBack에 그대로 흘리지 않는다.</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /** 카드에 남기는 최대 기록 수(3줄). */
  public static final int MAX_RECORDS = 3;
  /** 실패 사유 한 줄의 최대 글자 수(서로게이트 안전, 자르면 말줄임 …). */
  public static final int MAX_ERROR_CHARS = 120;
  /** 저장된 이력 문자열의 최대 길이 — 이보다 길면 손상된 값으로 보고 읽지 않는다. */
  public static final int MAX_RAW_CHARS = 4096;

  /** 확인 결과 한 건. */
  public static final class Record {
    public final boolean ok;
    public final long atMs;
    public final String error;

    Record(boolean ok, long atMs, String error) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
    }

    /** 실패했고 사유가 있을 때만 참. */
    public boolean hasError() {
      return !ok && !error.isEmpty();
    }
  }

  /**
   * 실패 사유를 카드에 한 줄로 보여 줄 안전한 글자로 정리한다: 제어·양방향/제로폭 문자 제거, 줄바꿈을
   * 공백으로 접고 연속 공백을 하나로, 서로게이트 정리, {@link #MAX_ERROR_CHARS} 상한(…).
   */
  public static String sanitizeError(String raw) {
    if (raw == null) return "";
    String cleaned = AppUpdater.cleanText(raw);
    StringBuilder sb = new StringBuilder(Math.min(cleaned.length(), MAX_ERROR_CHARS + 16));
    boolean lastSpace = false;
    for (int i = 0; i < cleaned.length(); i++) {
      char c = cleaned.charAt(i);
      if (c == '\n' || c == '\r' || c == ' ' || c == '\t') {
        if (!lastSpace && sb.length() > 0) sb.append(' ');
        lastSpace = true;
      } else {
        sb.append(c);
        lastSpace = false;
      }
    }
    String s = Json.stripLoneSurrogates(sb.toString().trim());
    if (s.length() > MAX_ERROR_CHARS) {
      int end = MAX_ERROR_CHARS - 1;
      if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
      s = s.substring(0, end).trim() + "\u2026";
    }
    return s;
  }

  /** 저장된 이력 문자열을 최신 순 목록으로 읽는다. 손상된 값은 빈 목록. */
  public static List<Record> parse(String raw) {
    List<Record> out = new ArrayList<>();
    if (raw == null) return out;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > MAX_RAW_CHARS) return out;
    try {
      Object root = Json.parse(text);
      if (!(root instanceof List)) return out;
      for (Object o : (List<?>) root) {
        if (out.size() >= MAX_RECORDS) break;
        if (!(o instanceof Map)) continue;
        Map<?, ?> m = (Map<?, ?>) o;
        Object okVal = m.get("ok");
        Object atVal = m.get("at");
        if (!(okVal instanceof Boolean) || !(atVal instanceof Number)) continue;
        long at = ((Number) atVal).longValue();
        if (at <= 0L) continue;
        boolean ok = (Boolean) okVal;
        Object errVal = m.get("error");
        String err = errVal instanceof String ? (String) errVal : "";
        out.add(new Record(ok, at, ok ? "" : sanitizeError(err)));
      }
    } catch (RuntimeException e) {
      return new ArrayList<>();
    }
    return out;
  }

  /**
   * 새 확인 결과를 맨 앞에 넣어 최신 {@link #MAX_RECORDS}건으로 직렬화한다. 시각이 0 이하인 새 기록은
   * 버리고, 이전 이력이 손상됐으면 빈 이력에서 시작한다.
   */
  public static String append(String raw, boolean ok, long atMs, String error) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L) all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error)));
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    List<Map<String, Object>> list = new ArrayList<>(all.size());
    for (Record r : all) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("ok", r.ok);
      m.put("at", r.atMs);
      m.put("error", r.error);
      list.add(m);
    }
    return Json.value(list);
  }
}
