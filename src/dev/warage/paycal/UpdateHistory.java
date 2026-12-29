// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.9 → v0.5.3 — 업데이트 확인 결과 이력(성공/실패·시각·소요 시간 ms·사유, 최신 3건) 저장·읽기와
// 업데이트 진단 문구, 성공/실패 필터, 진단 본문 기기 줄 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.4.9/v0.5.1: 업데이트 카드에 보여 줄 <b>마지막 확인 결과 3줄</b>을 만드는 작은 이력 저장소다.
 *
 * <ul>
 *   <li>{@link #append(String, boolean, long, String, long)} — 이전 이력(JSON 배열 문자열) 맨 앞에 새 결과를
 *       넣고 최대 {@link #MAX_RECORDS}(3)건만 남긴다. 새 기록의 시각이 0 이하면 넣지 않는다.
 *       v0.5.1: 확인에 걸린 소요 시간(ms)을 함께 남긴다.</li>
 *   <li>{@link #parse(String)} — 손상·조작된 prefs 값(비배열·4KB 초과·필드 형식 불일치)은 조용히 버리고
 *       읽을 수 있는 기록만 돌려준다. 소요 시간은 0~{@link #MAX_ELAPSED_MS} 밖이면 0(모름)으로 본다.</li>
 *   <li>실패 사유는 {@link AppUpdater#cleanText(String)}로 제어·FORMAT 문자를 걷어 내고 줄바꿈을 공백으로
 *       접은 뒤 {@link #MAX_ERROR_CHARS}(120자, 서로게이트 안전) 안으로 자른다 — 예외 메시지는 원격·기기 글자라
 *       카드·TalkBack에 그대로 흘리지 않는다.</li>
 *   <li>{@link #line(Record, String)} — 카드 한 줄(성공/실패 · 시각 · ms [— 사유]).</li>
 *   <li>{@link #diagnostics} — [진단 복사]가 클립보드에 넣는 여러 줄 요약(앱 버전·마지막 확인·최신 버전·APK
 *       크기·받아 둔 업데이트·설치 서명 키·확인 기록 3줄). 모든 값은 한 줄로 정제하고 총 길이를 제한한다.</li>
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
  /** v0.5.1: 소요 시간으로 인정하는 최대 값(ms, 1시간). 이 밖(음수·거대값)은 0(모름)으로 본다. */
  public static final long MAX_ELAPSED_MS = 3_600_000L;
  /** v0.5.1: 진단 복사 본문 한 줄의 최대 글자 수. */
  public static final int MAX_LINE_CHARS = 200;
  /** v0.5.1: 진단 복사 본문 전체의 최대 글자 수. */
  public static final int MAX_REPORT_CHARS = 2000;
  /** v0.5.2 감사: 확인 기록 시각으로 인정하는 최대 값(ms, 2100-01-01T00:00:00Z). 이보다 먼 미래·무한대는
   * 손상된 값으로 보고 버린다 — 예전에는 {@code "at":1e300}이 Long.MAX_VALUE로 읽혀 카드에 엉뚱한 시각이 찍혔다. */
  public static final long MAX_AT_MS = 4_102_444_800_000L;

  /** v0.5.2: 확인 기록 필터 키 — 전체. */
  public static final String FILTER_ALL = "all";
  /** v0.5.2: 확인 기록 필터 키 — 성공만. */
  public static final String FILTER_OK = "ok";
  /** v0.5.2: 확인 기록 필터 키 — 실패만. */
  public static final String FILTER_FAIL = "fail";
  private static final String[] FILTER_KEYS = {FILTER_ALL, FILTER_OK, FILTER_FAIL};
  private static final String[] FILTER_LABELS = {"전체", "성공", "실패"};

  /** 확인 결과 한 건. */
  public static final class Record {
    public final boolean ok;
    public final long atMs;
    public final String error;
    /** v0.5.1: 확인에 걸린 소요 시간(ms). 모르면 0. */
    public final long elapsedMs;

    Record(boolean ok, long atMs, String error) {
      this(ok, atMs, error, 0L);
    }

    Record(boolean ok, long atMs, String error, long elapsedMs) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
      this.elapsedMs = cleanElapsed(elapsedMs);
    }

    /** 실패했고 사유가 있을 때만 참. */
    public boolean hasError() {
      return !ok && !error.isEmpty();
    }
  }

  /** v0.5.1: CRLF·LF·CR 줄바꿈을 공백으로 접는다 — cleanText로 지우기 전에 단어 경계를 지킨다. */
  private static String foldBreaks(String raw) {
    if (raw.indexOf('\n') < 0 && raw.indexOf('\r') < 0) return raw;
    return raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ');
  }

  /** v0.5.1: 소요 시간 정리 — 0 이상 {@link #MAX_ELAPSED_MS} 이하만 그대로, 나머지는 0(모름). */
  public static long cleanElapsed(long ms) {
    return ms >= 0L && ms <= MAX_ELAPSED_MS ? ms : 0L;
  }

  /**
   * 실패 사유를 카드에 한 줄로 보여 줄 안전한 글자로 정리한다: 제어·양방향/제로폭 문자 제거, 줄바꿈을
   * 공백으로 접고 연속 공백을 하나로, 서로게이트 정리, {@link #MAX_ERROR_CHARS} 상한(…).
   */
  public static String sanitizeError(String raw) {
    if (raw == null) return "";
    // v0.5.1 감사: cleanText가 먼저 지우면 줄바꿈이 사라져 단어가 붙는다("HTTP 403rate limit") —
    // 줄바꿈을 먼저 공백으로 접은 뒤 cleanText로 제어·ANSI·FORMAT 문자를 걷어 낸다.
    String cleaned = AppUpdater.cleanText(foldBreaks(raw));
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

  /** v0.5.1: 진단 문구에 넣는 임의의 한 줄 정리 — 제어·FORMAT 제거, 줄바꿈 공백, 연속 공백 하나, 길이 상한(…). */
  public static String cleanLine(String raw) {
    if (raw == null) return "";
    String cleaned = AppUpdater.cleanText(foldBreaks(raw));
    StringBuilder sb = new StringBuilder(Math.min(cleaned.length(), MAX_LINE_CHARS + 16));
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
    if (s.length() > MAX_LINE_CHARS) {
      int end = MAX_LINE_CHARS - 1;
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
        // v0.5.2 감사: 0 이하·2100년 이후(예: 1e300 → Long.MAX_VALUE)는 손상된 값으로 버린다.
        if (at <= 0L || at > MAX_AT_MS) continue;
        boolean ok = (Boolean) okVal;
        Object errVal = m.get("error");
        String err = errVal instanceof String ? (String) errVal : "";
        // v0.5.1: 소요 시간 — 숫자만, 범위 밖은 0(모름). 옛 기록(ms 없음)도 그대로 읽는다.
        long elapsed = 0L;
        Object msVal = m.get("ms");
        if (msVal instanceof Number) elapsed = ((Number) msVal).longValue();
        out.add(new Record(ok, at, ok ? "" : sanitizeError(err), elapsed));
      }
    } catch (RuntimeException e) {
      return new ArrayList<>();
    }
    return out;
  }

  /** v0.4.9: 새 확인 결과를 맨 앞에 넣어 최신 3건으로 직렬화한다(소요 시간 없음). */
  public static String append(String raw, boolean ok, long atMs, String error) {
    return append(raw, ok, atMs, error, 0L);
  }

  /**
   * v0.5.1: 새 확인 결과(소요 시간 ms 포함)를 맨 앞에 넣어 최신 {@link #MAX_RECORDS}건으로 직렬화한다.
   * 시각이 0 이하인 새 기록은 버리고, 이전 이력이 손상됐으면 빈 이력에서 시작한다.
   */
  public static String append(String raw, boolean ok, long atMs, String error, long elapsedMs) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L && atMs <= MAX_AT_MS) all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error), elapsedMs));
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
      m.put("ms", r.elapsedMs);
      list.add(m);
    }
    return Json.value(list);
  }

  /**
   * v0.5.1: 확인 기록 한 줄 — {@code 성공/실패 · 시각 · 320ms — 사유}. 시각·소요 시간·사유가 없으면 그 부분만 뺀다.
   */
  public static String line(Record rec, String time) {
    if (rec == null) return "";
    StringBuilder sb = new StringBuilder();
    sb.append(rec.ok ? "성공" : "실패");
    String t = cleanLine(time);
    if (!t.isEmpty()) sb.append(" · ").append(t);
    if (rec.elapsedMs > 0L) sb.append(" · ").append(rec.elapsedMs).append("ms");
    if (rec.hasError()) sb.append(" — ").append(rec.error);
    return sb.toString();
  }

  /**
   * v0.5.3: 진단 본문에 넣는 기기 환경 한 줄 — 예: {@code Android 15 · versionCode 53 · ko-KR}.
   * Android 버전·언어는 {@link #cleanLine(String)}로 한 줄 정제하고, versionCode가 0 이하이면 그 항목을 뺀다.
   * 비어 있는 항목은 건너뛰고, 모두 없으면 빈 문자열이다.
   */
  public static String environmentLine(String androidRelease, long versionCode, String language) {
    StringBuilder sb = new StringBuilder();
    String release = cleanLine(androidRelease);
    if (!release.isEmpty()) sb.append("Android ").append(release);
    if (versionCode > 0L) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append("versionCode ").append(versionCode);
    }
    String lang = cleanLine(language);
    if (!lang.isEmpty()) {
      if (sb.length() > 0) sb.append(" · ");
      sb.append(lang);
    }
    return sb.toString();
  }

  /**
   * v0.5.1: [진단 복사] 본문 — 앱 버전·마지막 확인(성공/실패·소요 시간 ms·사유)·최신 버전·APK 크기·받아 둔
   * 업데이트·설치 서명 키·확인 기록 3줄. 빈 값 줄은 빼고, 모든 줄을 {@link #cleanLine(String)}로 정제하며
   * 전체 길이는 {@link #MAX_REPORT_CHARS} 상한(서로게이트 안전)이다.
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines) {
    return diagnostics(appVersion, "", lastLine, latestLine, apkSizeLine, pendingLine, installedFp, historyLines);
  }

  /**
   * v0.5.3: 기기 환경 한 줄({@link #environmentLine})을 앱 버전 바로 밑에 넣는 진단 본문. 빈 환경 줄은 뺀다.
   */
  public static String diagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines) {
    StringBuilder sb = new StringBuilder();
    sb.append("[PayCal 업데이트 진단]");
    appendReportLine(sb, "앱", appVersion);
    appendReportLine(sb, "기기", envLine);
    appendReportLine(sb, "마지막 확인", lastLine);
    appendReportLine(sb, "최신 버전", latestLine);
    appendReportLine(sb, "APK 크기", apkSizeLine);
    appendReportLine(sb, "받아 둔 업데이트", pendingLine);
    appendReportLine(sb, "설치 서명 키", installedFp);
    if (historyLines != null && !historyLines.isEmpty()) {
      int shown = 0;
      StringBuilder hist = new StringBuilder();
      for (String h : historyLines) {
        if (shown >= MAX_RECORDS) break;
        String clean = cleanLine(h);
        if (clean.isEmpty()) continue;
        if (hist.length() > 0) hist.append('\n');
        hist.append("• ").append(clean);
        shown++;
      }
      if (hist.length() > 0) {
        sb.append("\n확인 기록 (최근 ").append(shown).append("건):\n").append(hist);
      }
    }
    return clipReport(sb.toString());
  }

  private static void appendReportLine(StringBuilder sb, String label, String value) {
    String clean = cleanLine(value);
    if (clean.isEmpty()) return;
    sb.append('\n').append(label).append(": ").append(clean);
  }

  // ---------------------------------------------------------------- v0.5.2 확인 기록 필터

  /** v0.5.2: 필터 칩 수(3 — 전체·성공·실패). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v0.5.2: 알려진 필터 키만 인정한다. null·빈 값·모르는 값은 {@link #FILTER_ALL}(전체). */
  public static String normalizeFilter(String raw) {
    if (raw == null) return FILTER_ALL;
    String v = raw.trim();
    for (String k : FILTER_KEYS) if (k.equals(v)) return k;
    return FILTER_ALL;
  }

  /** v0.5.2: 필터 칩 이름 — 전체·성공·실패. 모르는 값은 전체. */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    for (int i = 0; i < FILTER_KEYS.length; i++) if (FILTER_KEYS[i].equals(f)) return FILTER_LABELS[i];
    return FILTER_LABELS[0];
  }

  /**
   * v0.5.2: 확인 기록에서 성공만·실패만 고른다. 순서는 그대로(최신순)이고, 모르는 필터는 전체와 같다.
   * null 목록·null 항목은 안전하게 건너뛴다.
   */
  public static List<Record> filter(List<Record> records, String filter) {
    List<Record> out = new ArrayList<>();
    if (records == null) return out;
    String f = normalizeFilter(filter);
    for (Record r : records) {
      if (r == null) continue;
      if (FILTER_OK.equals(f) && !r.ok) continue;
      if (FILTER_FAIL.equals(f) && r.ok) continue;
      out.add(r);
    }
    return out;
  }

  /** v0.5.2: 필터에 맞는 기록 수(칩 배지 "성공 2" 등에 쓴다). */
  public static int countFilter(List<Record> records, String filter) {
    return filter(records, filter).size();
  }

  /** v0.5.2: [진단 공유]가 OS 공유 시트를 열지 못해 클립보드로 대신할 때의 안내 문장. */
  public static String shareFallbackMessage(boolean copied) {
    return copied
        ? "공유 화면을 열 수 없어 진단 정보를 복사했습니다"
        : "공유 화면을 열 수 없고 진단 정보도 복사하지 못했습니다";
  }

  /** v0.5.1: 진단 본문 길이 상한 — {@link #MAX_REPORT_CHARS}를 넘으면 서로게이트 안전하게 자르고 …를 붙인다. */
  public static String clipReport(String raw) {
    if (raw == null) return "";
    if (raw.length() <= MAX_REPORT_CHARS) return raw;
    int end = MAX_REPORT_CHARS - 1;
    if (end > 0 && Character.isHighSurrogate(raw.charAt(end - 1))) end--;
    return raw.substring(0, end) + "\u2026";
  }
}
