// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.4.9 → v0.5.5 — 업데이트 확인 결과 이력(성공/실패·시각·소요 시간 ms·사유·사유 전문, 최신 3건) 저장·읽기와
// 업데이트 진단 문구, 성공/실패 필터·건수 배지·최근 성공률, 진단 본문 기기 줄, 접이식 표시, 실패 분류·다음 행동 안내 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 *   <li>v0.5.5: {@link #count} · {@link #chipLabel} · {@link #chipDesc} — 필터 칩에 건수를 붙인다
 *       ({@code 전체 3} · {@code 성공 2} · {@code 실패 1}) + TalkBack 선택 상태. {@link #summaryLine} — 최근 3건의
 *       성공률을 한 줄로 요약한다({@code 최근 3건 중 성공 2건 (67%)}). {@link #newestFailure} — 보이는 필터 결과에서
 *       가장 최근 실패 기록을 찾아 [다시 확인]·[다음 행동] 안내에 쓴다.</li>
 *   <li>v0.5.5 교차 패치(SmoothOS v0.4.9 · PadCTS v1.3.10 · NextStop v0.1.29): {@link #httpStatus(String)}은 단어
 *       경계의 {@code HTTP 400~599}만 읽고({@code myhttp 500} 거부), 실패 분류는 HTTP를 오프라인·시간 초과보다
 *       먼저 본다({@code HTTP 500 / timed out} → 그 밖). 호스트 이름만 남은 DNS 실패({@code api.github.com})는
 *       GitHub 호스트가 실제로 있을 때만 오프라인으로 본다(구분자만 있는 문자열은 오프라인이 아니다).</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /** v0.6.5: 카드에 남기는 최대 기록 수(10줄 — v0.6.4까지 3줄). */
  public static final int MAX_RECORDS = 10;
  /** 실패 사유 한 줄의 최대 글자 수(서로게이트 안전, 자르면 말줄임 …). */
  public static final int MAX_ERROR_CHARS = 120;
  /** v0.6.5: 저장된 이력 문자열의 최대 길이(10건이 최악 크기로도 들어가는 크기, 4096 → 16384). 이보다 길면 손상된 값으로 보고 읽지 않는다. */
  public static final int MAX_RAW_CHARS = 16384;
  /** v0.5.1: 소요 시간으로 인정하는 최대 값(ms, 1시간). 이 밖(음수·거대값)은 0(모름)으로 본다. */
  public static final long MAX_ELAPSED_MS = 3_600_000L;
  /** v0.5.1: 진단 복사 본문 한 줄의 최대 글자 수. */
  public static final int MAX_LINE_CHARS = 200;
  /** v0.6.5: 진단 복사 본문 전체의 최대 글자 수(확인·다운로드 기록 각각 최대 10줄이 들어가게 2000 → 4096). */
  public static final int MAX_REPORT_CHARS = 4096;
  /** v0.5.2 감사: 확인 기록 시각으로 인정하는 최대 값(ms, 2100-01-01T00:00:00Z). 이보다 먼 미래·무한대는
   * 손상된 값으로 보고 버린다 — 예전에는 {@code "at":1e300}이 Long.MAX_VALUE로 읽혀 카드에 엉뚱한 시각이 찍혔다. */
  public static final long MAX_AT_MS = 4_102_444_800_000L;
  /** v0.5.4: 상세 다이얼로그에 보여 줄 오류 사유 <b>전문</b>의 최대 글자 수(서로게이트 안전, 넘치면 …). */
  public static final int MAX_DETAIL_CHARS = 400;
  /** v0.5.4: 확인 기록 접이식 펼침 상태 pref 키 — ui prefs의 {@code open.update_history}. */
  public static final String PREF_KEY = "update_history";
  /** v0.6.8 (PadFont v1.3.20 · PadGuard v0.3.13 감사 패리티): 실패 분류가 검사하는 최대 글자 수 — 카드 라벨(120자)이 아니라 저장 상세 상한(400자)까지 본다. */
  public static final int MAX_CLASSIFY_CHARS = 400;
  /** v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티): 선택한 확인 기록 필터를 기억하는 ui prefs 키. */
  public static final String PREF_FILTER = "update_history_filter";
  /** v0.6.8: 저장된 확인 기록 필터 값으로 인정하는 최대 글자 수(가장 긴 실제 키는 "timeout" = 7). */
  public static final int MAX_FILTER_CHARS = 16;
  /** v0.6.8 (SmoothOS v0.6.2 패리티): 확인 기록 접힘 시 기본으로 보여 줄 최신 건수. */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;
  /** v0.6.8 (SmoothOS v0.6.2 패리티): 확인 기록 접기를 시작하는 최소 건수(6건 이상이면 최신 5건만 접어 보여 준다). */
  public static final int MIN_COLLAPSE_RECORDS = 6;

  /** v0.5.4: 실패 분류 — 그 밖(또는 성공). */
  public static final int KIND_OTHER = 0;
  /** v0.5.4: 실패 분류 — 오프라인(DNS·연결 실패). */
  public static final int KIND_OFFLINE = 1;
  /** v0.5.4: 실패 분류 — HTTP 403(요청 한도·접근 거부). */
  public static final int KIND_HTTP_403 = 2;
  /** v0.5.4: 실패 분류 — 시간 초과. */
  public static final int KIND_TIMEOUT = 3;
  /** v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 · PadGuard v0.3.13 패리티): 실패 분류 — 보안 연결(TLS) 실패. */
  public static final int KIND_TLS = 4;
  /** v0.5.4: 오프라인 다음 행동 안내. */
  public static final String NEXT_OFFLINE = "인터넷 연결을 확인한 뒤 [업데이트 확인]을 다시 눌러 주세요.";
  /** v0.5.4: HTTP 403 다음 행동 안내. */
  public static final String NEXT_HTTP_403 = "GitHub 요청 한도일 수 있어요. 15분 뒤 다시 확인하거나 [릴리스 페이지 열기]로 직접 받아 주세요.";
  /** v0.5.4: 시간 초과 다음 행동 안내. */
  public static final String NEXT_TIMEOUT = "네트워크가 느려요. 연결을 확인한 뒤 [업데이트 확인]을 다시 눌러 주세요.";
  /**
   * v0.5.8: 그 밖의 실패의 다음 행동 안내 — 인라인 caption·상세 다이얼로그에 쓴다.
   * v0.6.9 (PadGuard v0.3.14 패리티): HTTP 5xx·TLS가 각 전용 문장을 쓰게 되면서 남은 그 밖의 실패
   * (응답 형식·차단·미분류) 전용 문구로 정리한다.
   */
  public static final String NEXT_OTHER = "응답 형식·차단 같은 다른 원인 때문에 확인하지 못했어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주거나 릴리스 페이지에서 직접 받아 주세요.";
  /**
   * v0.6.6 (v0.6.5 후보 1): 서버 오류(HTTP 500~599) 전용 다음 행동 — 그 밖의 실패({@link #NEXT_OTHER})와 나눈다.
   */
  public static final String NEXT_HTTP_5XX = "서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.";
  /** v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 · PadGuard v0.3.13 패리티): 보안 연결(TLS) 실패 전용 다음 행동. */
  public static final String NEXT_TLS = "보안 연결(TLS)을 확인하지 못했어요. Wi-Fi나 모바일 네트워크를 바꿔 다시 확인해 주세요.";

  /** v0.6.6 (v0.6.5 후보 2): 확인 기록 실패 분류 필터 키 — HTTP 403. */
  public static final String FILTER_HTTP_403 = "403";
  /** v0.6.6: 확인 기록 실패 분류 필터 키 — HTTP 5xx(500~599). */
  public static final String FILTER_HTTP_5XX = "5xx";
  /** v0.6.6: 확인 기록 실패 분류 필터 키 — 시간 초과. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v0.6.9 (v0.6.8 후보 3): 확인 기록 실패 분류 필터 키 — 보안 연결(TLS) 실패. */
  public static final String FILTER_TLS = "tls";
  /** v0.6.6: 확인 기록 실패 분류 필터 키 — 오프라인. */
  public static final String FILTER_OFFLINE = "offline";
  /** v0.6.6: 확인 기록 실패 분류 필터 키 — 그 밖의 실패(위 분류 밖의 모든 실패). */
  public static final String FILTER_OTHER = "other";
  private static final String[] CATEGORY_FILTER_KEYS = {
    FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_OFFLINE, FILTER_TLS, FILTER_OTHER
  };
  private static final String[] CATEGORY_LABELS = {
    "HTTP 403", "HTTP 5xx", "시간 초과", "오프라인", "TLS", "그 밖의 실패"
  };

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
    /** v0.5.4: 상세 다이얼로그에 보여 줄 오류 사유 전문(최대 {@link #MAX_DETAIL_CHARS}). 모르면 error와 같다. */
    public final String detail;

    Record(boolean ok, long atMs, String error) {
      this(ok, atMs, error, 0L);
    }

    Record(boolean ok, long atMs, String error, long elapsedMs) {
      this(ok, atMs, error, elapsedMs, null);
    }

    Record(boolean ok, long atMs, String error, long elapsedMs, String detail) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
      this.elapsedMs = cleanElapsed(elapsedMs);
      String d = detail == null ? "" : detail;
      // v0.5.4: 옛 기록(detail 없음)·직접 만든 레코드는 카드용 error에서 전문을 채운다.
      this.detail = d.isEmpty() ? this.error : d;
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
   * v0.5.6: 단조 시계({@link System#nanoTime()}) 두 값 사이의 경과 시간(ms) — 벽시계를 뒤로 돌리는 사용자
   * 변경·NTP 보정에 흔들리지 않는다. 끝이 시작보다 앞서거나(시계 역행·넘침) 1시간을 넘으면 0(모름).
   */
  public static long elapsedSince(long startNanos, long endNanos) {
    final long diff = endNanos - startNanos;
    if (diff <= 0L) return 0L;
    return cleanElapsed(diff / 1_000_000L);
  }

  /**
   * 실패 사유를 카드에 한 줄로 보여 줄 안전한 글자로 정리한다: 제어·양방향/제로폭 문자 제거, 줄바꿈을
   * 공백으로 접고 연속 공백을 하나로, 서로게이트 정리, {@link #MAX_ERROR_CHARS} 상한(…).
   */
  public static String sanitizeError(String raw) {
    // v0.5.1 감사: cleanText가 먼저 지우면 줄바꿈이 사라져 단어가 붙는다("HTTP 403rate limit") —
    // 줄바꿈을 먼저 공백으로 접은 뒤 cleanText로 제어·ANSI·FORMAT 문자를 걷어 낸다.
    return cleanAndClip(raw, MAX_ERROR_CHARS);
  }

  /**
   * v0.5.4: 상세 다이얼로그에 보여 줄 오류 사유 <b>전문</b> — {@link #sanitizeError(String)}와 같은 정리
   * (줄바꿈 공백·제어/FORMAT 제거·연속 공백 하나·서로게이트 정리)를 하되 상한만 {@link #MAX_DETAIL_CHARS}다.
   */
  public static String sanitizeDetail(String raw) {
    return cleanAndClip(raw, MAX_DETAIL_CHARS);
  }

  /**
   * v0.6.8 (PadFont v1.3.20 · PadGuard v0.3.13 감사 패리티): 실패 분류 전용 문자열 — 정제·토큰 마스킹을 거친
   * 실패 문구를 저장 상세 상한 {@link #MAX_CLASSIFY_CHARS}(400자)까지 남긴다. 카드 라벨
   * ({@link #sanitizeError(String)})은 120자 그대로다.
   */
  public static String classifyText(String rawError) {
    return cleanAndClip(rawError, MAX_CLASSIFY_CHARS);
  }

  /**
   * v0.6.8 (PadCTS v1.3.23 패리티): 기록을 분류할 때 보는 실패 문구 — 저장된 상세(최대 400자)가 있으면
   * 그것을 먼저 보고, 없으면 카드용 error를 본다. 성공·null 기록은 빈 문자열.
   */
  public static String classifySource(Record rec) {
    if (rec == null || rec.ok) return "";
    String detail = rec.detail == null ? "" : rec.detail.trim();
    return detail.isEmpty() ? rec.error : detail;
  }

  /** v0.5.1: 진단 문구에 넣는 임의의 한 줄 정리 — 제어·FORMAT 제거, 줄바꿈 공백, 연속 공백 하나, 길이 상한(…). */
  public static String cleanLine(String raw) {
    return cleanAndClip(raw, MAX_LINE_CHARS);
  }

  /**
   * v0.5.7: 한 줄 정리 공통부 — 줄바꿈 접기 → cleanText → 토큰 마스킹({@link #maskTokens}) → 공백 접기 →
   * 서로게이트 정리 → 상한(…). 마스킹을 정리 안에 넣어 카드·진단·상세 어느 경로로도 자격 증명이 나가지 않는다.
   */
  private static String cleanAndClip(String raw, int maxChars) {
    if (raw == null) return "";
    String cleaned = maskTokens(AppUpdater.cleanText(foldBreaks(raw)));
    StringBuilder sb = new StringBuilder(Math.min(cleaned.length(), maxChars + 16));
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
    if (s.length() > maxChars) {
      int end = maxChars - 1;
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
        if (!(okVal instanceof Boolean) || !(atVal instanceof Long)) continue;
        long at = (Long) atVal;
        // v0.5.2 감사: 0 이하·2100년 이후(예: 1e300 → Long.MAX_VALUE)는 손상된 값으로 버린다.
        if (at <= 0L || at > MAX_AT_MS) continue;
        boolean ok = (Boolean) okVal;
        Object errVal = m.get("error");
        String err = errVal instanceof String ? (String) errVal : "";
        // v0.5.1: 소요 시간 — 정수(JSON 정수 = Long)만, 범위 밖·소수·지수(Double)는 0(모름). 옛 기록(ms 없음)도 그대로 읽는다.
        // v0.5.6 감사(NextStop v0.1.30 패리티): 예전에는 어떤 Number든 longValue()로 잘라 Double 1.9를 1ms로 읽었다.
        long elapsed = 0L;
        Object msVal = m.get("ms");
        if (msVal instanceof Long) elapsed = cleanElapsed((Long) msVal);
        // v0.5.4: 오류 사유 전문(detail) — 문자열만, 없으면(옛 기록) 카드용 error에서 채운다.
        Object detailVal = m.get("detail");
        String detail = detailVal instanceof String ? sanitizeDetail((String) detailVal) : "";
        out.add(new Record(ok, at, ok ? "" : sanitizeError(err), elapsed, ok ? "" : detail));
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
   * v0.6.5: 정제 덕분에 10건은 {@link #MAX_RAW_CHARS} 안에 들어가지만, 예외적으로 넘치면
   * {@link #parse}가 통째로 거부하지 않도록 오래된 기록부터 떨어뜨린다({@link DownloadHistory#append}와 같다).
   */
  public static String append(String raw, boolean ok, long atMs, String error, long elapsedMs) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L && atMs <= MAX_AT_MS) {
      all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error), elapsedMs, ok ? "" : sanitizeDetail(error)));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    String json = toJson(all);
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = toJson(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v0.6.5: 기록 목록을 저장용 JSON 배열로 바꾸는 한 곳 — 모든 필드를 여기서만 직렬화한다. */
  private static String toJson(List<Record> all) {
    List<Map<String, Object>> list = new ArrayList<>(all.size());
    for (Record r : all) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("ok", r.ok);
      m.put("at", r.atMs);
      m.put("error", r.error);
      m.put("ms", r.elapsedMs);
      m.put("detail", r.detail);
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
    // v0.5.7: 시간 초과 기록은 원인 예산을 함께 보여 주고(시간 초과 (16초 예산)), 나머지는 정제·토큰 가린 사유.
    // v0.6.9 감사(PadCTS v1.3.24 패리티): 120자 카드 라벨(error)이 아니라 저장 상세(최대 400자)를 먼저 본다
    // — 앞 120자 뒤에 HTTP 503·timed out 단서가 있는 실패도 줄 라벨이 제 분류를 받고, 상세만 남은 실패도 사유가 붙는다.
    String raw = classifySource(rec);
    if (!raw.isEmpty()) {
      String reason = raw.length() > MAX_ERROR_CHARS ? classLabelForLine(raw) : reasonLabel(raw);
      sb.append(" — ").append(reason);
    }
    return sb.toString();
  }

  /**
   * v0.6.9 감사: 카드 라벨 상한(120자)을 넘는 긴 실패 문구용 줄 라벨 — 저장 상세(400자)에서 분류해
   * HTTP 코드·오프라인·시간 초과·TLS를 이름으로 줄이고, 그 밖은 정제한 사유(최대 120자)를 그대로 보여 준다.
   */
  private static String classLabelForLine(String rawError) {
    int status = httpStatus(rawError);
    if (status >= 400 && status <= 599) return "HTTP " + status;
    int kind = failureKind(rawError);
    if (kind == KIND_OFFLINE) return "오프라인";
    if (kind == KIND_TIMEOUT) return timeoutBudgetLabel();
    if (kind == KIND_TLS) return "보안 연결 실패";
    return sanitizeError(rawError);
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
    return diagnostics(appVersion, envLine, lastLine, latestLine, apkSizeLine, pendingLine, installedFp,
        historyLines, "");
  }

  /**
   * v0.5.6: 확인 기록 요약 한 줄({@link #historySummary(List)})을 "확인 요약" 줄로 넣는 진단 본문 —
   * 건수 배지(전체 N · 성공 N · 실패 N)와 최근 성공률 요약이 [진단 복사]·[진단 공유] 본문에 함께 들어간다.
   * 빈 요약은 줄을 넣지 않는다(기존 8인자 진단 본문과 같다).
   */
  public static String diagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String historySummary) {
    return diagnostics(appVersion, envLine, lastLine, latestLine, apkSizeLine, pendingLine, installedFp,
        historyLines, historySummary, "");
  }

  /**
   * v0.5.8: 마지막 다운로드 취소 소요 시간({@link #cancelElapsedText(long)})을 "다운로드 취소" 줄로
   * 넣는 진단 본문 — 빈 값은 줄을 넣지 않는다(기존 9인자 진단 본문과 같다).
   */
  public static String diagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String historySummary,
      String cancelElapsed) {
    return buildDiagnostics(appVersion, envLine, lastLine, latestLine, apkSizeLine, pendingLine,
        installedFp, historyLines, historySummary, cancelElapsed, null, "");
  }

  /**
   * v0.5.9: 최근 구조화 다운로드 기록({@link DownloadHistory}, 최대 3줄)을 {@code 다운로드 기록 (최근 N건):}
   * 제목으로 넣는 진단 본문 — {@code 다운로드 취소} 줄 뒤·{@code 설치 서명 키} 앞에 둔다. 각 줄은 정제·토큰
   * 마스킹·200자 상한이고 전체 보고서는 {@link #MAX_REPORT_CHARS} 상한. null·빈 목록은 아무것도 넣지 않는다
   * (10인자 결과와 같다).
   */
  public static String diagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String historySummary,
      String cancelElapsed,
      List<String> downloadLines) {
    return buildDiagnostics(appVersion, envLine, lastLine, latestLine, apkSizeLine, pendingLine,
        installedFp, historyLines, historySummary, cancelElapsed, downloadLines, "");
  }

  /**
   * v0.6.1 (PadCTS v1.3.16 parity): 최근 다운로드 통계 한 줄({@link DownloadHistory#statsLine(List)})을
   * {@code 다운로드 통계:} 줄로 넣는 진단 본문 — {@code 다운로드 기록 (최근 N건):} 블록 바로 뒤·
   * {@code 설치 서명 키} 앞에 둔다. 빈 값은 줄을 넣지 않는다(11인자 결과와 같다).
   */
  public static String diagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String historySummary,
      String cancelElapsed,
      List<String> downloadLines,
      String downloadStats) {
    return buildDiagnostics(appVersion, envLine, lastLine, latestLine, apkSizeLine, pendingLine,
        installedFp, historyLines, historySummary, cancelElapsed, downloadLines, downloadStats);
  }

  private static String buildDiagnostics(
      String appVersion,
      String envLine,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String historySummary,
      String cancelElapsed,
      List<String> downloadLines,
      String downloadStats) {
    StringBuilder sb = new StringBuilder();
    sb.append("[PayCal 업데이트 진단]");
    appendReportLine(sb, "앱", appVersion);
    appendReportLine(sb, "기기", envLine);
    appendReportLine(sb, "마지막 확인", lastLine);
    appendReportLine(sb, "최신 버전", latestLine);
    appendReportLine(sb, "APK 크기", apkSizeLine);
    appendReportLine(sb, "받아 둔 업데이트", pendingLine);
    appendReportLine(sb, "다운로드 취소", cancelElapsed);
    appendDownloadLines(sb, downloadLines);
    appendReportLine(sb, "다운로드 통계", downloadStats);
    appendReportLine(sb, "설치 서명 키", installedFp);
    appendReportLine(sb, "확인 요약", historySummary);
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

  /** v0.5.9: 최근 다운로드 기록 줄을 제목 아래 최대 3줄(정제·토큰 마스킹)로 붙인다. */
  private static void appendDownloadLines(StringBuilder sb, List<String> downloadLines) {
    if (downloadLines == null || downloadLines.isEmpty()) return;
    int shown = 0;
    StringBuilder dl = new StringBuilder();
    for (String h : downloadLines) {
      if (shown >= DownloadHistory.MAX_RECORDS) break;
      String clean = cleanLine(h);
      if (clean.isEmpty()) continue;
      if (dl.length() > 0) dl.append('\n');
      dl.append("\u2022 ").append(clean);
      shown++;
    }
    if (shown > 0) {
      sb.append('\n').append("다운로드 기록 (최근 ").append(shown).append("건):\n").append(dl);
    }
  }

  private static void appendReportLine(StringBuilder sb, String label, String value) {
    String clean = cleanLine(value);
    if (clean.isEmpty()) return;
    sb.append('\n').append(label).append(": ").append(clean);
  }

  // ---------------------------------------------------------------- v0.5.7 토큰 마스킹 (PadCTS v1.3.11 패리티)

  /** GitHub 토큰(ghp_/gho_/ghu_/ghs_/ghr_/github_pat_) — 접두사 뒤 토큰 전체를 가린다. */
  private static final Pattern GITHUB_TOKEN =
      Pattern.compile("(?i)\\b(gh[pousr]_|github_pat_)[A-Za-z0-9_]{8,}");
  /**
   * "Authorization: Bearer x" / "authorization=token x" / "X-Api-Key: x" 헤더 값.
   * v0.5.8 교차 패치(PadFont v1.3.10): 값의 최소 길이는 1자({1,}) — 예전에는 4자 미만 값을 건너뛰어
   * {@code X-Api-Key: ab}·{@code X-Auth-Token: z}가 그대로 노출됐다. 이미 가린 {@code ***}도 같은 모양으로
   * 다시 가려 멱등성을 지킨다.
   * v0.5.9 교차 패치(PadCTS v1.3.14 · PadFont v1.3.11): GitHub 토큰 규칙이 먼저 {@code ghp_***}로 가린
   * 헤더 값({@code Authorization: Bearer ghp_…})을, 이 규칙이 {@code ghp_}까지만 값으로 보고 이어서
   * 별표를 또 가려 {@code Bearer ******}로 이중 마스킹했다. 이제 접두어+별표({@code ghp_***})나 여러 개의
   * 별표({@code ******})를 값 하나로 삼켜 정규형 {@code Bearer ***} 하나로 모은다.
   */
  private static final Pattern AUTH_HEADER =
      Pattern.compile(
          "(?i)\\b((?:proxy-)?authorization\\s*[:=]\\s*|(?:x-api-key|x-auth-token)\\s*[:=]\\s*)"
              + "(?:(bearer|token|basic)\\s+)?"
              + "(?:[A-Za-z0-9._~+/=-]+\\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\\*{3,})");
  /**
   * 홀로 나온 "Bearer <토큰>" (이미 가린 "Bearer ***"는 그대로).
   * v0.5.9: 접두어+별표({@code ghp_***})와 이전 버전이 남긴 여러 별표({@code ******})도 {@code Bearer ***}로 모은다.
   */
  private static final Pattern BEARER =
      Pattern.compile(
          "(?i)\\b(bearer)\\s+"
              + "(?:[A-Za-z0-9._~+/=-]{8,}\\*{3,}|[A-Za-z0-9._~+/=-]{8,}"
              + "|[A-Za-z0-9._~+/=-]+\\*{3,}|\\*{3,})");
  /** URL 자격 증명: https://user:pass@host → https://***@host. */
  private static final Pattern URL_USERINFO =
      Pattern.compile("(?i)\\b(https?://)[^/\\s:@]+:[^/\\s@]+@");
  /** 쿼리·폼 파라미터 name=value (비밀스러운 이름의 값만 가린다). */
  private static final Pattern QUERY_PARAM =
      Pattern.compile("(?i)([?&;,\\s]|^)([A-Za-z0-9_.-]+)=([^&#\\s\"'<>]+)");

  /** v0.5.7: 비밀을 담는 파라미터 이름인지 — token·signature·key·credential… */
  static boolean sensitiveParamName(String name) {
    if (name == null) return false;
    String n = name.toLowerCase(Locale.ROOT);
    if (n.equals("key") || n.equals("sig") || n.equals("pwd") || n.equals("sas") || n.equals("sid")) {
      return true;
    }
    return n.contains("token")
        || n.contains("secret")
        || n.contains("signature")
        || n.contains("credential")
        || n.contains("password")
        || n.contains("passwd")
        || n.contains("auth")
        || n.contains("apikey")
        || n.contains("api_key")
        || n.endsWith("_key")
        || n.endsWith("_sig");
  }

  /**
   * v0.5.7 (SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9 교차 패치): 실패 사유·진단 본문에 섞일 수
   * 있는 자격 증명을 가린다 — GitHub 토큰, Authorization/X-Api-Key 헤더 값, 홀로 나온 Bearer 토큰, URL
   * {@code user:pass@}, 그리고 이름이 비밀스러운 쿼리·폼 파라미터 값(token·sig·signature·X-Amz-Signature·
   * X-Amz-Credential·key·api_key·password…)만 {@code ***}로 바꾼다. {@code sp}·{@code sv}·{@code se}·
   * {@code per_page} 같은 비밀 아닌 파라미터는 그대로 읽힌다. <b>멱등</b>이라 이미 가린 값을 다시 다듬어도
   * 같은 결과를 돌려준다. 절대 던지지 않고 null은 빈 문자열.
   */
  public static String maskTokens(String raw) {
    if (raw == null || raw.isEmpty()) return "";
    String s = raw;
    s = GITHUB_TOKEN.matcher(s).replaceAll("$1***");
    s = replaceAuthHeader(s);
    s = BEARER.matcher(s).replaceAll("$1 ***");
    s = URL_USERINFO.matcher(s).replaceAll("$1***@");
    s = maskQueryParams(s);
    return s;
  }

  private static String replaceAuthHeader(String s) {
    Matcher m = AUTH_HEADER.matcher(s);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String scheme = m.group(2);
      String masked = m.group(1) + (scheme == null ? "" : scheme + " ") + "***";
      m.appendReplacement(sb, Matcher.quoteReplacement(masked));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  private static String maskQueryParams(String s) {
    Matcher m = QUERY_PARAM.matcher(s);
    StringBuffer sb = new StringBuffer();
    boolean changed = false;
    while (m.find()) {
      String name = m.group(2);
      if (sensitiveParamName(name)) {
        m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + name + "=***"));
        changed = true;
      }
    }
    if (!changed) return s;
    m.appendTail(sb);
    return sb.toString();
  }

  // ---------------------------------------------------------------- v0.5.2 확인 기록 필터

  /** v0.5.2: 필터 칩 수(3 — 전체·성공·실패). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /**
   * v0.5.2: 알려진 필터 키만 인정한다. null·빈 값·모르는 값은 {@link #FILTER_ALL}(전체).
   * v0.6.6 (v0.6.5 후보 2): 실패 분류 키(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패)도 인정한다.
   */
  public static String normalizeFilter(String raw) {
    if (raw == null) return FILTER_ALL;
    String v = raw.trim();
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTER_KEYS) if (k.equals(v)) return k;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return k;
    return FILTER_ALL;
  }

  /**
   * v0.6.8 (PadCTS v1.3.23 패리티): {@code raw}가 확인 기록 필터 키(전체·성공·실패 기본 3키 + 실패 분류 5키)에
   * 정확히 해당하고 길이 상한 안이면 참. 앞뒤 공백·대문자·미지 값·긴 값은 거짓.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) if (k.equals(raw)) return true;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(raw)) return true;
    return false;
  }

  /** v0.6.8: prefs에서 읽은 확인 필터 값 — 유효한 키는 그대로, 손상·미지·길이 초과는 빈 문자열(호출자가 지운다). */
  public static String sanitizeStoredFilter(String raw) {
    return isValidFilter(raw) ? raw : "";
  }

  /**
   * v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티): 시작 시 1회 정리용
   * 결정 함수 — 정확한 유효 키는 그대로, 앞뒤 공백이 붙은 유효 키({@code " 5xx "})는 한 번만 정확한 키로 이전,
   * 문자열이 아니거나 미지·길이 초과는 빈 문자열을 돌려줘 지운다.
   */
  public static String migrateStoredFilter(Object raw) {
    if (!(raw instanceof String)) return "";
    String text = (String) raw;
    if (isValidFilter(text)) return text;
    String trimmed = text.trim();
    return isValidFilter(trimmed) ? trimmed : "";
  }

  /** v0.5.2: 필터 칩 이름 — 전체·성공·실패. v0.6.6: 실패 분류 이름(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패). */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    for (int i = 0; i < FILTER_KEYS.length; i++) if (FILTER_KEYS[i].equals(f)) return FILTER_LABELS[i];
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      if (CATEGORY_FILTER_KEYS[i].equals(f)) return CATEGORY_LABELS[i];
    }
    return FILTER_LABELS[0];
  }


  /**
   * v0.5.2: 확인 기록에서 성공만·실패만 고른다. 순서는 그대로(최신순)이고, 모르는 필터는 전체와 같다.
   * null 목록·null 항목은 안전하게 건너뛴다.
   * v0.6.6: 최신 {@link #MAX_RECORDS}건(10건) 창 안의 기록만 본다 — 칩 건수·통계·요약이 같은 10건 창을
   * 쓰도록 했고, 실패 분류 키면 그 분류의 실패 기록만 남긴다(성공 기록은 어느 분류에도 들지 않는다).
   */
  public static List<Record> filter(List<Record> records, String filter) {
    List<Record> out = new ArrayList<>();
    if (records == null) return out;
    String f = normalizeFilter(filter);
    boolean category = isCategoryFilter(f);
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (FILTER_OK.equals(f) && !r.ok) continue;
      if (FILTER_FAIL.equals(f) && r.ok) continue;
      if (category && !f.equals(failureCategory(r))) continue;
      out.add(r);
    }
    return out;
  }

  /** v0.5.2: 필터에 맞는 기록 수(칩 배지 "성공 2" 등에 쓴다). */
  public static int countFilter(List<Record> records, String filter) {
    return filter(records, filter).size();
  }

  // ---------------------------------------------------------------- v0.5.5 건수 배지 · 최근 성공률 · 보이는 실패

  /** v0.5.5: 필터(전체·성공·실패)에 맞는 기록 수 — null 목록·null 기록은 세지 않는다. 알 수 없는 필터는 전체. */
  public static int count(List<Record> records, String filter) {
    return countFilter(records, filter);
  }

  /** v0.5.5: 필터 칩 글자에 건수를 붙인다 — {@code 전체 3} · {@code 성공 2} · {@code 실패 1}. */
  public static String chipLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + count(records, f);
  }

  /**
   * v0.5.5: 필터 칩 TalkBack 설명 — 건수 배지 글자에 "필터"를 붙이고 선택 상태를 알린다.
   * 예: {@code 전체 3 필터, 선택됨} · {@code 성공 2 필터}. 칩은 {@code setSelected(selected)}도 함께 세운다.
   */
  public static String chipDesc(String filter, List<Record> records, boolean selected) {
    return chipLabel(filter, records) + " 필터" + (selected ? ", 선택됨" : "");
  }

  /** v0.6.6 (v0.6.5 후보 2): 확인 기록 실패 분류 필터 칩 수(5 — HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패). */
  public static int categoryFilterCount() {
    return CATEGORY_FILTER_KEYS.length;
  }

  /** v0.6.6: 확인 기록 실패 분류 필터 칩 키(순서: 403·5xx·timeout·offline·other). 범위 밖은 빈 문자열. */
  public static String categoryFilterKeyAt(int index) {
    return index < 0 || index >= CATEGORY_FILTER_KEYS.length ? "" : CATEGORY_FILTER_KEYS[index];
  }

  /** v0.6.6: 실패 분류 필터 키인지(전체·성공·실패 3개 기본 필터는 거짓). */
  public static boolean isCategoryFilter(String filter) {
    if (filter == null) return false;
    String v = filter.trim();
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return true;
    return false;
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 패리티): 분류 칩 다시 탭 시 전체 해제 —
   * 이미 선택된 실패 분류 칩을 다시 누르면 {@link #FILTER_ALL}(전체)로 풀리고, 다른 칩을 누르면 그 칩을
   * 그대로 켠다. 기본 칩(전체·성공·실패)은 자기 자신을 다시 눌러도 그대로다.
   */
  public static String toggleSelection(String current, String tapped) {
    String cur = normalizeFilter(current);
    String t = normalizeFilter(tapped);
    if (isCategoryFilter(t) && t.equals(cur)) return FILTER_ALL;
    return t;
  }

  /**
   * v0.6.6 (v0.6.5 후보 1): 실패 사유가 HTTP 5xx(500~599)인지 — {@code HTTP 500 / timed out}도 첫 원인이 HTTP라
   * 5xx다. 단어 경계 밖의 "myhttp 500"이나 4xx는 거짓({@link #httpStatus} 규칙 그대로).
   */
  public static boolean isHttp5xx(String rawError) {
    int code = httpStatus(rawError);
    return code >= 500 && code <= 599;
  }

  /**
   * v0.6.6 (v0.6.5 후보 2): 실패 사유의 실패 분류 필터 키 — HTTP 403·HTTP 5xx·시간 초과·보안 연결 실패·오프라인·
   * 그 밖의 실패. 모든 실패가 정확히 한 분류에 든다(빈 사유도 그 밖의 실패).
   * v0.6.9 (v0.6.8 후보 3): TLS 실패를 그 밖의 실패에서 분리해 자기 칩·건수를 쓴다.
   */
  public static String failureCategory(String rawError) {
    int kind = failureKind(rawError);
    if (kind == KIND_HTTP_403) return FILTER_HTTP_403;
    if (isHttp5xx(rawError)) return FILTER_HTTP_5XX;
    if (kind == KIND_TIMEOUT) return FILTER_TIMEOUT;
    if (kind == KIND_TLS) return FILTER_TLS;
    if (kind == KIND_OFFLINE) return FILTER_OFFLINE;
    return FILTER_OTHER;
  }

  /** v0.6.6: 확인 기록 한 건의 실패 분류 키 — 성공 기록·null은 빈 문자열. v0.6.8: 저장 상세(최대 400자)를 먼저 본다. */
  public static String failureCategory(Record rec) {
    if (rec == null || rec.ok) return "";
    // v0.6.8 감사(PadCTS v1.3.23 · PadGuard v0.3.13 패리티): 카드 오류(120자)가 아니라 저장 상세를 먼저 분류한다.
    return failureCategory(classifySource(rec));
  }

  /** v0.6.6: 실패 분류 키의 칩 이름 — HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패. 모르는 키는 빈 문자열. */
  public static String categoryLabel(String category) {
    if (category == null) return "";
    String v = category.trim();
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      if (CATEGORY_FILTER_KEYS[i].equals(v)) return CATEGORY_LABELS[i];
    }
    return "";
  }

  /**
   * v0.6.7 (v0.6.6 후보 2): 실패 분류별 다음 행동 한 문장 — 모든 분류에 문장이 있다. HTTP 403 →
   * {@link #NEXT_HTTP_403}, HTTP 5xx → {@link #NEXT_HTTP_5XX}, 시간 초과 → {@link #NEXT_TIMEOUT},
   * 보안 연결 실패 → {@link #NEXT_TLS}, 오프라인 → {@link #NEXT_OFFLINE}, 그 밖의 실패 → {@link #NEXT_OTHER}.
   * 모르는 키·null·기본 필터는 빈 문자열.
   */
  public static String categoryNextAction(String category) {
    if (category == null) return "";
    String c = category.trim();
    if (FILTER_HTTP_403.equals(c)) return NEXT_HTTP_403;
    if (FILTER_HTTP_5XX.equals(c)) return NEXT_HTTP_5XX;
    if (FILTER_TIMEOUT.equals(c)) return NEXT_TIMEOUT;
    if (FILTER_TLS.equals(c)) return NEXT_TLS;
    if (FILTER_OFFLINE.equals(c)) return NEXT_OFFLINE;
    if (FILTER_OTHER.equals(c)) return NEXT_OTHER;
    return "";
  }

  /**
   * v0.6.7 (v0.6.6 후보 2): [기록 요약] 다이얼로그의 분류 건수 바로가기 버튼 이름 —
   * {@code 확인 · HTTP 5xx 1}. 확인 기록 칩과 같은 분류 이름·건수 배지를 쓴다.
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    // v0.6.10 감사(PadFont v1.3.22 패리티): 분류 키가 아닌 필터(전체·성공·실패·미지 값)에는 바로가기
    // 라벨을 만들지 않는다 — 예전에는 "확인 · 전체 5" 같은 분류가 아닌 바로가기 이름을 돌려줬다.
    if (!isCategoryFilter(f)) return "";
    return "확인 · " + chipLabel(f, records);
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 · PadFont v1.3.22 패리티): [기록 요약] 분류 바로가기 버튼의 TalkBack 설명 —
   * 화면 글자(건수 배지 포함)에 "필터 적용: "을 붙인다. 예: {@code 필터 적용: 확인 · HTTP 5xx 1}.
   */
  public static String filterShortcutA11y(String shortcutLabel) {
    String label = shortcutLabel == null ? "" : cleanLine(shortcutLabel);
    return label.isEmpty() ? "" : "필터 적용: " + label;
  }

  // ------------------------------------------------ v0.6.10 대기 APK 설치 사전 안내·차단 (SmoothOS v0.6.4 · PadRemote v0.1.41 패리티)

  /**
   * v0.6.10 (SmoothOS v0.6.3 · PadRemote v0.1.41 · PadCTS v1.3.23 패리티): 대기 APK의 매니페스트 메타가
   * 이 기기에서 설치할 수 없거나 설치해도 달라지지 않는다고 말할 때의 사전 안내 — APK의 minSdk가 기기 API보다
   * 높으면 "이 APK는 Android API N 이상이 필요해 이 기기(API M)에는 설치할 수 없어요.", versionCode가 설치본과
   * 같으면 "이미 설치된 버전과 versionCode가 같아요(N). 설치해도 버전이 바뀌지 않아요."를 돌려준다. 둘 다면
   * minSdk 안내가 먼저고, 모르는 값(0)은 거짓 경고를 내지 않는다(빈 문자열).
   */
  public static String pendingCompatNotice(int minSdk, long versionCode, int deviceSdk, long installedVersionCode) {
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) {
      return "이 APK는 Android API " + Math.min(minSdk, 999) + " 이상이 필요해 이 기기(API "
          + Math.min(deviceSdk, 999) + ")에는 설치할 수 없어요.";
    }
    if (versionCode > 0L && installedVersionCode > 0L && versionCode == installedVersionCode) {
      return "이미 설치된 버전과 versionCode가 같아요(" + Math.min(versionCode, 9_999_999_999L)
          + "). 설치해도 버전이 바뀌지 않아요.";
    }
    return "";
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 패리티): 대기 APK를 설치할 수 없는 이유를 설치 창 전에 하나로 판정한다 —
   * 막는 {@link InstallCheck} 사유(서명 불일치·다운그레이드·패키지 불일치)는 그대로, minSdk가 기기 API보다
   * 높으면 {@code "minsdk"}, versionCode가 설치본과 같으면 {@code "same"}, 아니면 {@code ""}. 모르는 값(0)은
   * 거짓 차단을 내지 않으며 minSdk를 같은 versionCode보다 먼저 본다. 카드의 대기 줄·설치 버튼·설치 직전
   * 검사가 이 한 결정을 함께 쓴다.
   */
  public static String pendingInstallBlock(String blockReason, int minSdk, long archiveVersionCode, int deviceSdk,
      long installedVersionCode) {
    if (InstallCheck.SIGNER_MISMATCH.equals(blockReason) || InstallCheck.DOWNGRADE.equals(blockReason)
        || InstallCheck.PACKAGE_MISMATCH.equals(blockReason)) return blockReason;
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) return "minsdk";
    if (archiveVersionCode > 0L && installedVersionCode > 0L && archiveVersionCode == installedVersionCode) return "same";
    return "";
  }

  /**
   * v0.6.10: 차단된 InstallCheck 사유를 이름 붙이는 대기 줄 — "이 파일은 설치할 수 없어요 · 서명 불일치."
   * {@code minsdk}·{@code same}·빈 값은 {@link #pendingCompatNotice}가 이미 이름을 붙이므로 빈 문자열.
   */
  public static String pendingInstallBlockNotice(String blockReason) {
    String label = InstallCheck.shortLabel(blockReason);
    return label.isEmpty() ? "" : "이 파일은 설치할 수 없어요 · " + label + ".";
  }

  /** v0.6.10: 설치할 수 없거나 설치해도 바뀌지 않는 대기 APK 옆의 [파일 지우기] 안내. */
  public static String pendingDeleteHint() {
    return "[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.";
  }

  /** v0.6.10: 차단된 대기 APK의 설치 버튼을 비활성으로 바꿀 때 쓰는 이름. */
  public static final String PENDING_BLOCKED_BUTTON = "설치할 수 없어요";

  /**
   * v0.6.11 (v0.6.10 후보 3 — 360dp·1.15× 폭 예산): 대기 APK 정보 한 줄 —
   * {@code 대기 APK: v0.6.11 · 코드 71 · SDK 28}. 예전 카드 줄
   * ({@code 대기 APK 정보: v… · 버전 코드 … · 최소 SDK … · 크기})은 360dp·1.15× 캡션 폭(카드 안쪽 296dp)에
   * 470dp로 넘쳐 두 줄로 접혔는데, 짧은 이름(대기 APK·코드·SDK)으로 279dp(예산의 94%)에 맞춥니다.
   * 크기는 릴리스의 {@code APK 크기} 줄·[파일 지우기] 확인 창·다운로드 상세에 그대로 보입니다.
   * 모르는 값(0·빈 이름)은 {@code ?}(버전 자리는 {@code ?}만), 값은 이름 16자·999·999,999로 다듬습니다(줄바꿈·토큰은 cleanLine).
   */
  public static String pendingMetaInfoLine(String versionName, long versionCode, int minSdk) {
    String v = cleanLine(versionName == null ? "" : versionName);
    if (v.length() > 16) {
      String cut = v.substring(0, 16);
      if (Character.isHighSurrogate(cut.charAt(15))) cut = cut.substring(0, 15);
      v = cut.trim() + "\u2026";
    }
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1).trim();
    String vText = v.isEmpty() ? "?" : "v" + v;
    String code = versionCode > 0L ? String.valueOf(Math.min(versionCode, 999_999L)) : "?";
    String sdk = minSdk > 0 ? String.valueOf(Math.min(minSdk, 999)) : "?";
    return "대기 APK: " + vText + " \u00b7 코드 " + code + " \u00b7 SDK " + sdk;
  }

  /**
   * v0.6.6: 확인 기록의 실패 분류별 건수 한 줄 —
   * {@code HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 오프라인 0 · 그 밖의 실패 0}. 유효 기록이 없으면 빈 문자열,
   * 실패가 없으면 {@code 실패 없음}. 칩과 같은 분류 순서·같은 이름을 쓰고 최근 {@link #MAX_RECORDS}건만 센다.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (validCheckCount(records) == 0) return "";
    if (failureCount(records) == 0) return "실패 없음";
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      if (i > 0) sb.append(" \u00b7 ");
      sb.append(CATEGORY_LABELS[i]).append(' ').append(countFilter(records, CATEGORY_FILTER_KEYS[i]));
    }
    return sb.toString();
  }

  /**
   * v0.6.11 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 · SmoothOS v0.6.5
   * 패리티): [기록 요약]용 짧은 확인 실패 분류 줄 — 1건 이상인 분류만 칩 순서대로
   * {@code HTTP 5xx 1 · 시간 초과 2}처럼 적는다(360dp · 1.15× 예산). 실패가 없으면 "".
   * 0건까지 적는 {@link #categoryCountsLine}는 [진단 공유]·진단 머리말을 위해 그대로 둔다.
   */
  public static String summaryCategoryLine(List<Record> records) {
    if (failureCount(records) == 0) return "";
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      int n = countFilter(records, CATEGORY_FILTER_KEYS[i]);
      if (n <= 0) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(CATEGORY_LABELS[i]).append(' ').append(n);
    }
    return sb.toString();
  }

  /**
   * v0.6.11 (PadGuard v0.3.15 패리티): [기록 요약] 실패 분류 바로가기 한 건 — 확인 기록({@code downloads=false})
   * 또는 다운로드 기록({@code downloads=true})의 분류 필터 키.
   */
  public static final class SummaryShortcut {
    public final boolean downloads;
    public final String filter;

    public SummaryShortcut(boolean downloads, String filter) {
      this.downloads = downloads;
      this.filter = filter;
    }
  }

  /**
   * v0.6.11 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 · SmoothOS v0.6.5
   * 패리티): [기록 요약] 실패 분류 바로가기 버튼(남은 버튼 수 {@code max}개 안). 최근 10건 창에서
   * 1건 이상 있는 분류만 칩 순서로 제안한다. 남은 자리가 1개뿐이고 양쪽 모두 실패 분류가 있으면
   * 가장 최근 실패가 더 새로운 쪽이 먼저 나오고(같은 시각이면 확인 우선), 자리가 2개 이상이면
   * 확인 → 다운로드 → 확인 … 순으로 교대 배분해 다운로드 바로가기가 굶지 않는다.
   * 기록이 없거나 {@code max <= 0}이면 빈 목록.
   */
  public static List<SummaryShortcut> summaryFilterShortcuts(List<Record> checks,
      List<DownloadHistory.Record> downloads, String checkFilter, String downloadFilter, int max) {
    List<SummaryShortcut> out = new ArrayList<>();
    if (max <= 0) return out;
    List<String> c = new ArrayList<>();
    for (String k : visibleCategoryFilters(checks, checkFilter)) {
      if (isCategoryFilter(k) && countFilter(checks, k) > 0) c.add(k);
    }
    List<String> d = new ArrayList<>();
    for (String k : DownloadHistory.visibleCategoryFilters(downloads, downloadFilter)) {
      if (DownloadHistory.isCategoryFilter(k) && DownloadHistory.countFilter(downloads, k) > 0) d.add(k);
    }
    boolean dlFirst = !c.isEmpty() && !d.isEmpty() && max == 1
        && newestDownloadFailureAt(downloads) > newestCheckFailureAt(checks);
    int ci = 0;
    int di = 0;
    while (out.size() < max && (ci < c.size() || di < d.size())) {
      if (dlFirst) {
        if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
        else if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
      } else {
        if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
        else if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
      }
      dlFirst = !dlFirst;
    }
    return out;
  }

  /** v0.6.11: 가장 최근의 실패한 확인 기록 시각, 없으면 0. */
  private static long newestCheckFailureAt(List<Record> checks) {
    Record r = newestFailure(checks);
    return r == null ? 0L : r.atMs;
  }

  /** v0.6.11: 가장 최근의 실패한(취소 제외) 다운로드 기록 시각, 없으면 0. */
  private static long newestDownloadFailureAt(List<DownloadHistory.Record> downloads) {
    DownloadHistory.Record r = DownloadHistory.newestFailure(downloads);
    return r == null ? 0L : r.atMs;
  }

  /**
   * v0.6.6: [진단 공유] 머리말의 확인 기록 실패 분류 한 줄 — {@code 확인 실패 분류: HTTP 403 0 · HTTP 5xx 1 · …}.
   * 확인 기록이 없으면 빈 문자열.
   */
  public static String diagShareCheckLine(List<Record> records) {
    String counts = categoryCountsLine(records);
    if (counts.isEmpty()) return "";
    return "확인 실패 분류: " + counts;
  }

  /**
   * v0.6.6 (PadCTS v1.3.20 · PadFont v1.3.17 effectiveFilter 패리티): 화면에 실제로 쓰는 확인 기록 필터 —
   * 전체·성공·실패 기본 칩은 사용자가 고른 대로 유지하고, 유효 기록이 없으면 복원한 필터를 그대로 둔다.
   * 실패 분류 칩만, 그 분류 기록이 최근 {@link #MAX_RECORDS}건 안에서 사라졌으면 {@link #FILTER_ALL}로 되돌린다.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f) || FILTER_FAIL.equals(f)) return f;
    if (validCheckCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v0.6.6: 카드에 그릴 확인 기록 실패 분류 칩 키 — 실패가 하나라도 있을 때만, 최근 {@link #MAX_RECORDS}건 안에서
   * 1건 이상 있는 분류만 칩 순서대로 돌려준다. 0건 분류는 숨긴다(고른 분류가 사라졌으면 effectiveFilter가 이미
   * 전체로 되돌렸으므로 고아 칩이 생기지 않는다). 실패가 없으면 빈 목록.
   */
  public static List<String> visibleCategoryFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    if (failureCount(records) == 0) return out;
    for (String k : CATEGORY_FILTER_KEYS) {
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v0.5.5: 최근 기록(최신 순, 최대 {@link #MAX_RECORDS}건)의 성공률 한 줄 —
   * {@code 최근 3건 중 성공 2건 (67%)}. 기록이 없으면 빈 문자열(null 기록은 건너뜀).
   * 퍼센트는 반올림한 정수({@code 1/3 → 33%}, {@code 2/3 → 67%}).
   */
  public static String summaryLine(List<Record> history) {
    if (history == null) return "";
    int total = 0;
    int ok = 0;
    for (Record r : history) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok) ok++;
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return "최근 " + total + "건 중 성공 " + ok + "건 (" + pct + "%)";
  }

  /** v0.5.5: 목록에서 가장 최근(앞쪽)의 실패 기록 — 없으면 null. null 목록·null 항목은 건너뛰고 최근 MAX_RECORDS건만 본다. */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (!r.ok) return r;
    }
    return null;
  }

  /**
   * v0.5.6 (PadCTS v1.3.10 패리티): [진단 복사]·[진단 공유] 본문에 넣는 확인 기록 요약 한 줄 —
   * 건수 배지와 최근 성공률을 합친다: {@code 전체 3 · 성공 2 · 실패 1 · 최근 3건 중 성공 2건 (67%)}.
   * 기록이 없으면(또는 null 항목뿐이면) 빈 문자열. 최대 {@link #MAX_RECORDS}건만 센다.
   */
  public static String historySummary(List<Record> records) {
    if (records == null) return "";
    // v0.5.6: 건수 배지와 성공률이 같은 범위(최신 MAX_RECORDS건)를 세도록 앞의 3건만 추린다.
    List<Record> top = new ArrayList<>();
    for (Record r : records) {
      if (r == null) continue;
      top.add(r);
      if (top.size() >= MAX_RECORDS) break;
    }
    if (top.isEmpty()) return "";
    return chipLabel(FILTER_ALL, top) + " · " + chipLabel(FILTER_OK, top) + " · "
        + chipLabel(FILTER_FAIL, top) + " · " + summaryLine(top);
  }

  /** v0.6.5 (PadCTS v1.3.20 parity): [확인 기록 지우기] 확인 창 제목. */
  public static final String CLEAR_CONFIRM_TITLE = "확인 기록을 지울까요?";

  /**
   * v0.6.5: [확인 기록 지우기] 확인 창 본문 — 지울 건수를 보여 주고 한 번 더 누르게 한다(오조작 방지).
   * 확인해도 마지막 확인 결과·받아 둔 업데이트는 그대로 남는다. 0건 이하면 빈 문자열.
   */
  public static String clearConfirmBody(int count) {
    if (count <= 0) return "";
    return "업데이트 확인 기록 " + count + "건을 지울까요?\n\n마지막 확인 결과·받아 둔 업데이트는 그대로 남습니다.";
  }

  /**
   * v0.6.6 (v0.6.5 후보 3): [기록 지우기] 뒤 한 번만 되돌리기 확인 창 제목.
   */
  public static final String CLEAR_UNDO_TITLE = "확인 기록을 지웠습니다";

  /**
   * v0.6.6 (v0.6.5 후보 3): 지운 확인 기록 건수와 한 번만 되돌릴 수 있다는 안내. 0건 이하면 빈 문자열.
   */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return "업데이트 확인 기록 " + count + "건을 지웠어요. 지금 [되돌리기]를 누르면 지운 기록이 그대로 돌아옵니다(한 번만 되돌릴 수 있어요).";
  }

  /** v0.6.6: 되돌리기 완료 안내 — 지운 확인 기록을 그대로 복원했다. */
  public static String undoDoneToast(int count) {
    return count > 0 ? "업데이트 확인 기록 " + count + "건을 되돌렸습니다" : "되돌릴 확인 기록이 없습니다";
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면이 다시 만들어졌을 때 [되돌리기] 확인 창을 다시
   * 띄워도 되는지 — 보관한 원문이 있고 건수가 > 0이며, 그사이 새 기록이 들어오지 않아 저장된 기록이 비어 있을 때만 참.
   * undoClearCheckHistory가 막는 조건(그사이 새 기록이 생겼으면 덮어쓰지 않음)과 같다.
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /**
   * v0.5.7 (SmoothOS v0.5.1 · PadCTS v1.3.12 교차 패치): [진단 공유]가 OS 공유 시트를 열지 못해
   * 클립보드로 대신할 때의 안내 문장 — 공유 앱이 없을 때는 {@code 공유 앱이 없어 복사했습니다}.
   */
  public static String shareFallbackMessage(boolean copied) {
    return copied ? "공유 앱이 없어 복사했습니다" : "공유 앱이 없고 진단 정보도 복사하지 못했습니다";
  }

  // ---------------------------------------------------------------- v0.5.7 진단 공유 템플릿 · 시간 초과 예산 라벨

  /**
   * v0.5.7: 진단 공유 제목(EXTRA_SUBJECT) — {@code PayCal v0.5.7 진단}. 버전은 정제·짧게 잘라 넣는다.
   * 버전이 없으면 {@code ?}.
   */
  public static String diagShareSubject(String version) {
    String v = safeShareVersion(version);
    return "PayCal v" + (v.isEmpty() ? "?" : v) + " 진단";
  }

  /**
   * v0.5.7: 진단 공유 본문 — 보고서 위에 머리말 한 줄({@code PayCal v0.5.7 업데이트 진단 · 필터 선택: 전체 3 ·
   * 최근 3건 중 성공 1건 (33%)})을 붙인다. 보고서가 비면 빈 문자열(빈 공유를 열지 않는다).
   * 기록이 없으면 필터·요약 조각은 뺀다.
   */
  public static String diagShareBody(String version, String report, String filter, List<Record> records) {
    return diagShareBody(version, report, filter, records, null);
  }

  /**
   * v0.6.5 (v0.6.4 후보 3): [진단 공유] 머리말에 다운로드 실패 분류별 건수와 다운로드 성공률 추세 한 줄을
   * 덧붙이는 오버로드 — 머리말은 첫 줄(버전·필터 선택·확인 요약), 둘째 줄(다운로드 실패 분류: … · 성공률 추세 …)이다.
   * 다운로드 기록이 없으면(또는 null) 첫 줄만 있는 4인자 결과와 같다.
   */
  public static String diagShareBody(String version, String report, String filter, List<Record> records,
      List<DownloadHistory.Record> downloads) {
    String rep = report == null ? "" : report.trim();
    if (rep.isEmpty()) return "";
    String v = safeShareVersion(version);
    StringBuilder header =
        new StringBuilder(cleanLine("PayCal v" + (v.isEmpty() ? "?" : v) + " 업데이트 진단"));
    if (records != null) {
      boolean any = false;
      for (Record r : records) {
        if (r != null) {
          any = true;
          break;
        }
      }
      if (any) {
        String fs = filterStateLine(filter, records);
        if (!fs.isEmpty()) header.append(" \u00b7 ").append(cleanLine(fs));
        String sum = summaryLine(records);
        if (!sum.isEmpty()) header.append(" \u00b7 ").append(cleanLine(sum));
      }
    }
    String dlLine = diagShareDownloadLine(downloads);
    // v0.6.6 (v0.6.5 후보 2): 확인 기록의 실패 분류별 건수도 머리말에 한 줄로 붙인다.
    String checkLine = diagShareCheckLine(records);
    if (!checkLine.isEmpty()) header.append("\n").append(cleanLine(checkLine));
    if (!dlLine.isEmpty()) header.append("\n").append(cleanLine(dlLine));
    return header + "\n\n" + rep;
  }

  /**
   * v0.6.5: [진단 공유] 머리말의 다운로드 요약 한 줄 —
   * {@code 다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 0 · 저장 공간 0 · 그 밖의 실패 0 · 성공률 추세 · 이전 9건 89% → 최신 1건 0% (하락)}.
   * 다운로드 기록이 없으면 빈 문자열. 실패가 없으면 분류 자리를 {@code 실패 없음}으로, 추세는 기록이
   * 2건 미만이면 붙이지 않는다.
   */
  public static String diagShareDownloadLine(List<DownloadHistory.Record> downloads) {
    String counts = DownloadHistory.categoryCountsLine(downloads);
    if (counts.isEmpty()) return "";
    String line = "다운로드 실패 분류: " + counts;
    String trend = DownloadHistory.trendLine(downloads);
    if (!trend.isEmpty()) line += " \u00b7 " + trend;
    return line;
  }

  /**
   * v0.5.7: 지금 선택된 필터 칩과 건수 한 줄 — {@code 필터 선택: 전체 3}. 기록이 없으면 빈 문자열.
   * 진단 보고서는 필터와 무관하게 전체 기록을 담고, 이 줄은 선택 상태만 알린다.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    // v0.6.7 감사: 유효 기록 수도 최근 MAX_RECORDS건 창으로 센다(창 밖 기록만 남았을 때 유령 "필터 선택" 줄 방지).
    if (validCheckCount(records) == 0) return "";
    return "필터 선택: " + chipLabel(normalizeFilter(filter), records);
  }

  /** v0.5.7: 공유 제목·머리말에 넣는 짧고 안전한 버전 문자열(24자 상한, 서로게이트 안전). */
  private static String safeShareVersion(String version) {
    if (version == null) return "";
    String v = cleanLine(version.trim());
    if (v.length() > 24) {
      int end = 23;
      if (end > 0 && Character.isHighSurrogate(v.charAt(end - 1))) end--;
      v = v.substring(0, end).trim();
    }
    return v;
  }

  /**
   * v0.5.7: 시간 초과 라벨 — 확인 전체 시간 예산을 {@link UpdateCheck#TOTAL_MS}에서 읽어
   * {@code 시간 초과 (16초 예산)}처럼 보여 준다(하드코딩 없음).
   */
  public static String timeoutBudgetLabel() {
    return "시간 초과 (" + (UpdateCheck.TOTAL_MS / 1000) + "초 예산)";
  }

  /**
   * v0.5.7: 카드·기록 줄에 보여 줄 실패 사유 — 시간 초과로 분류되는 사유는 {@link #timeoutBudgetLabel()}을
   * 쓰고, 그 밖에는 정제·토큰 마스킹한 원문이다. 성공·빈 값은 빈 문자열.
   */
  public static String reasonLabel(String rawError) {
    if (failureKind(rawError) == KIND_TIMEOUT) return timeoutBudgetLabel();
    return sanitizeError(rawError);
  }

  // ---------------------------------------------------------------- v0.5.4 접이식 표시

  /**
   * v0.5.4: 확인 기록 접이식 — 접힘({@code expanded=false})이면 최신 {@link #COLLAPSED_VISIBLE_RECORDS}(5)건만,
   * 펼침이면 전체(최대 {@link #MAX_RECORDS}건)를 돌려준다. null 목록·null 항목은 안전하게 건너뛴다.
   * v0.6.8 (SmoothOS v0.6.2 패리티): 접힘 기본 건수를 1 → 5건으로 늘렸다(6건 이상일 때만 접는다).
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return out;
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return out;
  }

  /** v0.5.4: 접을 기록이 있는지 — null 아닌 기록이 {@link #MIN_COLLAPSE_RECORDS}(6)건 이상이면 참. */
  public static boolean collapsible(List<Record> shown) {
    if (shown == null) return false;
    int n = 0;
    for (Record r : shown) {
      if (r != null && ++n >= MIN_COLLAPSE_RECORDS) return true;
    }
    return false;
  }

  /** v0.5.4: 접이식 토글 버튼 이름 — 펼쳤으면 "접기", 접혀 있으면 "자세히 보기". */
  public static String toggleLabel(boolean expanded) {
    return expanded ? "접기" : "자세히 보기";
  }

  /** v0.6.8 (SmoothOS v0.6.2 패리티): 확인 기록 접이식 토글 TalkBack — {@code 확인 기록 10건 자세히 보기}. */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    return "확인 기록 " + validCheckCount(shown) + "건 " + toggleLabel(expanded);
  }

  // ---------------------------------------------------------------- v0.5.4 실패 분류 · 다음 행동 · 상세 다이얼로그

  /**
   * v0.5.4: 실패 사유 분류 — 사용자가 직접 조치할 수 있는 세 가지(오프라인·HTTP 403·시간 초과)와 그 밖.
   *
   * <ol>
   *   <li><b>HTTP 상태</b> — 정제한 사유의 첫 {@code HTTP <3-digit>}(400~599). 403은 따로
   *       {@link #KIND_HTTP_403}, 다른 상태는 그 밖. 검사기가 API 오류와 웹 폴백 오류를 " / "로
   *       이어 붙이므로("HTTP 403 rate limit / timed out") 가장 먼저 본다.</li>
   *   <li><b>오프라인</b> — DNS 실패("unable to resolve host"·"unknownhost"·"no address associated"·
   *       "could not resolve host"), "failed to connect"·"network is unreachable"·"no route to host"·
   *       "enetcunnreach"·"enetunreach"·"errname not resolved", 또는 GitHub 호스트 이름만 있는 메시지.</li>
   *   <li><b>시간 초과</b> — "timed out"·"timeout"·"time out".</li>
   *   <li>그 밖(HTTP 503·TLS·응답 형식 등)과 성공 기록은 {@link #KIND_OTHER}.</li>
   * </ol>
   *
   * 절대 던지지 않는다.
   */
  public static int failureKind(String rawError) {
    // v0.6.8 감사(PadFont v1.3.20 · PadGuard v0.3.13 패리티): 120자 카드 라벨이 아니라 400자 분류 문자열을 본다.
    String error = classifyText(rawError);
    if (error.isEmpty()) return KIND_OTHER;
    int code = httpStatus(error);
    if (code == 403) return KIND_HTTP_403;
    // v0.5.5 교차 패치(PadCTS v1.3.10·NextStop v0.1.29·SmoothOS v0.4.9): HTTP 상태를 가장 먼저 본다.
    // 검사기는 API 오류와 웹 폴백 오류를 " / "로 이어 붙이므로 "HTTP 500 / timed out"의 첫 원인은 HTTP 500이다
    // — 예전에는 403이 아닌 HTTP 상태가 아래 시간 초과·오프라인 검사로 흘러 NEXT_TIMEOUT 안내를 잘못 붙였다.
    if (code > 0) return KIND_OTHER;
    String lower = error.toLowerCase(Locale.ROOT);
    if (isOffline(lower)) return KIND_OFFLINE;
    if (containsAny(lower, "timed out", "timeout", "time out")) return KIND_TIMEOUT;
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): 보안 연결(TLS) 실패는 자기 분류·다음 행동·제목을 쓴다.
    if (containsAny(lower, "ssl", "handshake", "certificate", "trust anchor")) return KIND_TLS;
    return KIND_OTHER;
  }

  /**
   * v0.5.4: 정제한 사유에서 첫 {@code HTTP <3-digit>} 상태 코드(400~599) — 검사기의 "redirect HTTP 404"도
   * 잡는다. 없으면 0.
   */
  public static int httpStatus(String rawError) {
    // v0.6.8 감사: 120자 카드 라벨이 아니라 400자 분류 문자열에서 상태 코드를 찾는다.
    String lower = classifyText(rawError).toLowerCase(Locale.ROOT);
    int from = 0;
    while (from < lower.length()) {
      int i = lower.indexOf("http ", from);
      if (i < 0) return 0;
      // v0.5.5 교차 패치(PadCTS v1.3.10·NextStop v0.1.29): "http "가 더 긴 단어 안에 있으면
      // ("myhttp 500") 상태 코드가 아니다 — 단어 경계의 HTTP만 읽는다.
      boolean wordStart = i == 0 || !isWordChar(lower.charAt(i - 1));
      if (!wordStart) {
        from = i + 5;
        continue;
      }
      int p = i + 5;
      if (p + 3 <= lower.length()) {
        char a = lower.charAt(p);
        char b = lower.charAt(p + 1);
        char c = lower.charAt(p + 2);
        boolean digits = a >= '0' && a <= '9' && b >= '0' && b <= '9' && c >= '0' && c <= '9';
        boolean end = p + 3 == lower.length() || lower.charAt(p + 3) < '0' || lower.charAt(p + 3) > '9';
        if (digits && end) {
          int code = (a - '0') * 100 + (b - '0') * 10 + (c - '0');
          if (code >= 400 && code <= 599) return code;
        }
      }
      from = i + 5;
    }
    return 0;
  }

  private static boolean isWordChar(char c) {
    return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
  }

  private static boolean containsAny(String text, String... needles) {
    for (String n : needles) {
      if (n != null && !n.isEmpty() && text.contains(n)) return true;
    }
    return false;
  }

  /** v0.5.4: 소문자로 접은 사유가 오프라인(연결 실패·DNS) 신호인지. */
  private static boolean isOffline(String lower) {
    return containsAny(lower, "unable to resolve host", "unknownhost", "no address associated",
            "failed to connect", "network is unreachable", "network unreachable", "no route to host",
            "enetcunnreach", "enetunreach", "errname not resolved", "could not resolve host")
        || isHostOnlyOffline(lower);
  }

  /** v0.5.4: 정제한 사유가 이 프로젝트의 GitHub 호스트 이름만(또는 " / "로 이은 두 개만) 있는지 — DNS 실패 메시지.
   * v0.5.5 교차 패치(PadCTS v1.3.10·NextStop v0.1.29): 실제 GitHub 호스트가 하나도 없는 구분자-only 문자열
   * ("/" · "," · "/ , /")은 오프라인이 아니다 — anyHost가 없으면 바로 false. */
  private static boolean isHostOnlyOffline(String lower) {
    boolean anyHost = false;
    String rest = lower;
    for (String host : new String[] {"api.github.com", "github.com",
        "objects.githubusercontent.com", "release-assets.githubusercontent.com"}) {
      if (rest.contains(host)) {
        anyHost = true;
        rest = rest.replace(host, " ");
      }
    }
    if (!anyHost) return false;
    rest = rest.replace("/", " ").replace(",", " ").replace(";", " ").replace("|", " ").replace(" ", "");
    return rest.isEmpty();
  }

  /**
   * v0.5.4: 실패 분류의 짧은 이름 — "오프라인"·"HTTP 403"·시간 초과 라벨({@code 시간 초과 (16초 예산)}),
   * 그 밖은 빈 문자열. v0.5.7: 시간 초과에는 확인 전체 예산을 함께 붙인다.
   * v0.6.6 (v0.6.5 후보 1): HTTP 5xx(500~599)는 "HTTP 5xx"로 따로 이름을 붙인다.
   */
  public static String failureLabel(String rawError) {
    int kind = failureKind(rawError);
    if (kind == KIND_OFFLINE) return "오프라인";
    if (kind == KIND_HTTP_403) return "HTTP 403";
    if (kind == KIND_TIMEOUT) return timeoutBudgetLabel();
    // v0.6.8 (PadCTS v1.3.23 패리티): TLS 실패는 상세 제목·요약에서 '보안 연결 실패'로 이름을 붙인다.
    if (kind == KIND_TLS) return "보안 연결 실패";
    if (isHttp5xx(rawError)) return "HTTP 5xx";
    return "";
  }

  /**
   * v0.5.4: 실패 사유에 맞는 한 줄 다음 행동. v0.6.6: HTTP 5xx에는 {@link #NEXT_HTTP_5XX}.
   * v0.6.8: TLS에는 {@link #NEXT_TLS}.
   * v0.6.9 (PadGuard v0.3.14 · PadRemote v0.1.40 패리티): 남은 비어 있지 않은 실패(그 밖의 실패 — 응답 형식·
   * 차단·403 아닌 4xx·미분류)에도 전용 {@link #NEXT_OTHER}를 붙인다. 빈 사유만 빈 문자열.
   */
  public static String nextAction(String rawError) {
    int kind = failureKind(rawError);
    if (kind == KIND_OFFLINE) return NEXT_OFFLINE;
    if (kind == KIND_HTTP_403) return NEXT_HTTP_403;
    if (kind == KIND_TIMEOUT) return NEXT_TIMEOUT;
    if (isHttp5xx(rawError)) return NEXT_HTTP_5XX;
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): TLS 실패에 전용 다음 행동.
    if (kind == KIND_TLS) return NEXT_TLS;
    // v0.6.9 (PadGuard v0.3.14 패리티): 그 밖의 실패 전용 다음 행동 — 사유가 비어 있을 때만 생략한다.
    if (classifyText(rawError).isEmpty()) return "";
    return NEXT_OTHER;
  }

  /**
   * v0.5.4: 실패 기록에만 다음 행동을 돌려준다(null·성공 기록은 빈 문자열). v0.6.8: 저장 상세(400자) 우선 분류.
   * v0.6.9 (PadGuard v0.3.14 패리티): 사유가 비어 있는 실패 기록에도 {@link #NEXT_OTHER}를 붙인다.
   */
  public static String nextAction(Record rec) {
    if (rec == null || rec.ok) return "";
    String action = nextAction(classifySource(rec));
    return action.isEmpty() ? NEXT_OTHER : action;
  }

  /**
   * v0.5.8: 실패 분류별 인라인 다음 행동 — 오프라인·HTTP 403·시간 초과는 {@link #nextAction(String)}과
   * 같고, 그 밖의 실패(HTTP 5xx·TLS·응답 형식 등)에는 {@link #NEXT_OTHER}를 돌려준다. 성공·null·빈 값은 "".
   */
  public static String inlineAction(String rawError) {
    // v0.6.8 감사: 120자 카드 라벨이 아니라 400자 분류 문자열을 본다.
    String error = classifyText(rawError);
    if (error.isEmpty()) return "";
    int kind = failureKind(error);
    if (kind == KIND_OFFLINE) return NEXT_OFFLINE;
    if (kind == KIND_HTTP_403) return NEXT_HTTP_403;
    if (kind == KIND_TIMEOUT) return NEXT_TIMEOUT;
    // v0.6.6: 서버 오류(HTTP 5xx)는 그 밖의 실패(NEXT_OTHER)와 문구를 나눈다.
    if (isHttp5xx(error)) return NEXT_HTTP_5XX;
    // v0.6.8 (PadCTS v1.3.23 패리티): TLS 실패에도 전용 다음 행동을 붙인다.
    if (kind == KIND_TLS) return NEXT_TLS;
    return NEXT_OTHER;
  }

  /**
   * v0.5.8: 실패 기록의 인라인 다음 행동 — 성공·null은 빈 문자열, 모든 실패 분류에 문장이 있다
   * (사유가 없는 실패도 {@link #NEXT_OTHER}). v0.6.8: 저장 상세(400자) 우선 분류.
   */
  public static String inlineAction(Record rec) {
    if (rec == null || rec.ok) return "";
    String action = inlineAction(classifySource(rec));
    return action.isEmpty() ? NEXT_OTHER : action;
  }

  /** v0.5.8: 실패 줄 아래 caption 문구 — {@code 다음 행동: …} (성공·null은 빈 문자열). */
  public static String inlineCaption(Record rec) {
    String action = inlineAction(rec);
    return action.isEmpty() ? "" : "다음 행동: " + action;
  }

  /** v0.5.8: 보이는 목록의 실패 기록 수 — null 목록·null 기록은 세지 않는다. v0.6.6: 최근 {@link #MAX_RECORDS}건 창만 센다. */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    int f = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (!r.ok) f++;
    }
    return f;
  }

  /** v0.5.8: 실패가 2건 이상인 목록이면 각 실패 줄 아래 분류별 다음 행동 caption을 보여 준다. */
  public static boolean showInlineActions(List<Record> shown) {
    return failureCount(shown) >= 2;
  }

  /** v0.5.8: 취소 소요 시간(ms)의 진단 표기 — {@code 124ms}, 모르면(0·범위 밖) 빈 문자열. */
  public static String cancelElapsedText(long cancelMs) {
    long ms = cleanElapsed(cancelMs);
    return ms > 0L ? ms + "ms" : "";
  }

  /** v0.5.4: 상세 다이얼로그 제목 — "확인 실패 상세 · HTTP 403"처럼 분류 이름을 붙인다. */
  public static String detailTitle(Record rec) {
    if (rec == null) return "확인 상세";
    if (rec.ok) return "확인 성공 상세";
    // v0.6.8 (PadCTS v1.3.23 · PadGuard v0.3.13 패리티): 저장 상세(400자)에서 분류하고 HTTP 5xx·TLS는
    // 분류 이름 제목(확인 실패 상세 · HTTP 5xx / 확인 실패 상세 · 보안 연결 실패)을 쓴다.
    String raw = classifySource(rec);
    if (isHttp5xx(raw)) return "확인 실패 상세 · HTTP 5xx";
    String label = failureLabel(raw);
    return label.isEmpty() ? "확인 실패 상세" : "확인 실패 상세 · " + label;
  }

  /**
   * v0.5.4: 실패 줄을 탭했을 때 보여 줄 다이얼로그 본문 — 시각·소요 시간·결과, <b>오류 사유 전문</b>
   * ({@link Record#detail}), 그리고 분류에 맞는 <b>다음 행동</b> 안내(오프라인·HTTP 403·시간 초과만).
   */
  public static String detailMessage(Record rec, String timeText) {
    if (rec == null) return "";
    String t = cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append("시각 · ").append(t.isEmpty() ? "알 수 없음" : t);
    if (rec.elapsedMs > 0L) sb.append(" · ").append(rec.elapsedMs).append("ms");
    sb.append("\n결과 · ").append(rec.ok ? "성공" : "실패");
    if (!rec.ok) {
      String reason = sanitizeDetail(rec.detail);
      if (reason.isEmpty()) reason = sanitizeDetail(rec.error);
      sb.append("\n\n오류 사유\n").append(reason.isEmpty() ? "기록된 사유가 없습니다" : reason);
      String next = inlineAction(rec);
      if (!next.isEmpty()) sb.append("\n\n다음 행동\n").append(next);
    }
    return sb.toString();
  }

  /**
   * v0.5.4: 실패 줄 TalkBack 설명 — 화면에 보이는 줄 그대로에 "탭하여 자세히 보기" 안내를 붙인다
   * (contentDescription이 붙으면 TalkBack이 글자 대신 이 문장을 읽는다).
   */
  public static String detailA11y(Record rec, String timeText) {
    if (rec == null) return "";
    String line = line(rec, timeText);
    return inlineAction(rec).isEmpty()
        ? line + ". 탭하여 오류 사유를 자세히 봅니다"
        : line + ". 탭하여 오류 사유와 다음 행동을 자세히 봅니다";
  }

  // ------------------------------------------------ v0.6.3 기록 3건 이상 압축 · 통합 요약 다이얼로그

  /** v0.6.3 (PadGuard v0.3.9 parity): 확인 기록과 다운로드 기록을 한 줄로 압축하는 허용 pref 키 — ui prefs {@code open.update_records}. */
  public static final String RECORDS_PREF_KEY = "update_records";
  /** v0.6.3: 기록 영역 압축 최소 건수(확인·다운로드 둘 다 이 값 이상일 때). */
  public static final int MIN_COMPRESS_RECORDS = DownloadHistory.MIN_COMPRESS_RECORDS;

  /** v0.6.3: null이 아닌 유효 확인 기록 수(최대 {@link #MAX_RECORDS}건). */
  private static int validCheckCount(List<Record> checks) {
    if (checks == null) return 0;
    int n = 0;
    for (Record r : checks) {
      if (r == null) continue;
      if (++n >= MAX_RECORDS) break;
    }
    return n;
  }

  /**
   * v0.6.3 (PadGuard v0.3.9 parity): 확인 기록과 다운로드 기록이 둘 다 {@link #MIN_COMPRESS_RECORDS}
   * (3)건 이상이면 카드의 기록 영역을 한 줄 요약으로 접을 수 있다. 어느 쪽이든 3건 미만이면 기존처럼
   * 각각의 기록 블록을 보여 준다.
   */
  public static boolean recordsCompressible(List<Record> checks, List<DownloadHistory.Record> downloads) {
    return validCheckCount(checks) >= MIN_COMPRESS_RECORDS
        && DownloadHistory.validCount(downloads) >= MIN_COMPRESS_RECORDS;
  }

  /** 0..100으로 반올림한 성공률(0건이면 0). */
  private static int percentOf(int part, int total) {
    if (total <= 0) return 0;
    int pct = (int) Math.round(part * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return pct;
  }

  /**
   * v0.6.3 (PadGuard v0.3.9 parity): 압축된 기록 영역의 한 줄 요약 —
   * {@code 확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)}. 성공은 확인 {@code ok}·다운로드 {@code ok} 결과만
   * 세고 취소·실패는 전체에만 든다. 둘 다 없으면 빈 문자열.
   */
  public static String recordsSummary(List<Record> checks, List<DownloadHistory.Record> downloads) {
    int checkTotal = 0;
    int checkOk = 0;
    if (checks != null) {
      for (Record r : checks) {
        if (r == null) continue;
        if (checkTotal >= MAX_RECORDS) break;
        checkTotal++;
        if (r.ok) checkOk++;
      }
    }
    int dlTotal = 0;
    int dlOk = 0;
    if (downloads != null) {
      for (DownloadHistory.Record r : downloads) {
        if (r == null) continue;
        // v0.6.7 감사: 모르는 결과 코드는 다운로드 통계·필터와 같이 건너뛴다(저장 건수·압축 판단 정합).
        String res = DownloadHistory.normalizeResult(r.result);
        if (res.isEmpty()) continue;
        if (dlTotal >= DownloadHistory.MAX_RECORDS) break;
        dlTotal++;
        if (DownloadHistory.RESULT_OK.equals(res)) dlOk++;
      }
    }
    if (checkTotal == 0 && dlTotal == 0) return "";
    return "확인 " + checkTotal + "건(성공률 " + percentOf(checkOk, checkTotal) + "%) · 다운로드 "
        + dlTotal + "건(성공률 " + percentOf(dlOk, dlTotal) + "%)";
  }

  /** v0.6.3: 압축된 기록 영역의 토글 버튼 이름 — 기록 펼치기 / 기록 접기. */
  public static String recordsToggleLabel(boolean expanded) {
    return expanded ? "기록 접기" : "기록 펼치기";
  }

  /** v0.6.3: 기록 영역 토글 TalkBack — {@code 기록 요약, 확인 5건 · 다운로드 3건, 기록 펼치기}. */
  public static String recordsToggleA11y(
      List<Record> checks, List<DownloadHistory.Record> downloads, boolean expanded) {
    return "기록 요약, 확인 " + validCheckCount(checks) + "건 · 다운로드 "
        + DownloadHistory.validCount(downloads) + "건, " + recordsToggleLabel(expanded);
  }

  /** v0.6.3: 기록 요약 다이얼로그 제목. */
  public static final String SUMMARY_DIALOG_TITLE = "업데이트 기록 요약";
  /** v0.6.3: 기록 요약 공유 제목. */
  public static final String SUMMARY_SHARE_SUBJECT = "PayCal 업데이트 기록 요약";

  /** v0.6.3: 확인 실패 한 건의 분류 이름 — 분류 라벨(오프라인·HTTP 403·시간 초과·HTTP 5xx·보안 연결 실패) 우선, 그 밖은 정제한 사유. v0.6.8: 저장 상세 우선 분류. */
  public static String checkFailureSummary(Record rec) {
    if (rec == null || rec.ok) return "";
    // v0.6.8 감사: 카드 error(120자)가 아니라 저장 상세(최대 400자)로 라벨을 고른다(칩·요약 건수와 같은 분류).
    String raw = classifySource(rec);
    String label = failureLabel(raw);
    if (!label.isEmpty()) return label;
    String reason = sanitizeError(raw);
    return reason.isEmpty() ? "알 수 없는 오류" : reason;
  }

  /**
   * v0.6.4: 확인 기록 한도(최근 {@link #MAX_RECORDS}건) 안의 성공률 추세 — 최신 1건의 성공 여부와 그 이전
   * 기록들의 성공률을 비교한다. 예: {@code 확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}.
   * 기록이 2건 미만·null이면 빈 문자열.
   */
  public static String checkTrendLine(List<Record> checks) {
    List<Record> valid = new ArrayList<>();
    if (checks != null) {
      for (Record r : checks) {
        if (r == null) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = valid.get(0).ok ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) if (valid.get(i).ok) olderOk++;
    int olderTotal = valid.size() - 1;
    int olderPct = percentOf(olderOk, olderTotal);
    String dir = newestPct > olderPct ? "상승" : (newestPct < olderPct ? "하락" : "유지");
    return "확인 성공률 추세 · 이전 " + olderTotal + "건 " + olderPct + "% → 최신 1건 " + newestPct + "% (" + dir + ")";
  }

  /**
   * v0.6.3 (v0.6.3 후보 1): 확인 기록·다운로드 기록 요약 다이얼로그 본문 — 한 화면에 최근 성공률·평균
   * 소요 ms·최신 실패 분류를 모은다. v0.6.4: 현재 기록 한도(최근 3건) 안의 성공률 추세 줄을 함께 넣는다.
   *
   * <pre>
   * 확인 기록 · 최근 3건 중 성공 2건 (67%)
   * 확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)
   * 최신 확인 실패 · 시간 초과 (16초 예산)
   *
   * 다운로드 기록 · 최근 3건 중 성공 1건 (33%) · 평균 447 ms
   * 성공률 추세 · 이전 2건 0% → 최신 1건 100% (상승)
   * 최신 다운로드 실패 · 체크섬 파일 손상
   * </pre>
   *
   * 기록이 한쪽도 없어도 "없음" 줄로 정직하게 보여 준다.
   */
  public static String summaryDialogBody(List<Record> checks, List<DownloadHistory.Record> downloads) {
    return summaryDialogBody(checks, downloads, null, null);
  }

  /**
   * v0.6.7 (PadCTS v1.3.22 패리티): [기록 요약] 본문에 지금 선택된 확인·다운로드 필터 상태 줄
   * ({@code 필터 선택: HTTP 5xx 1})을 각 기록 블록에 더하는 4인자 오버로드. 필터 인자가 null이면
   * 기존 2인자 본문과 같다.
   */
  public static String summaryDialogBody(List<Record> checks, List<DownloadHistory.Record> downloads,
      String checkFilter, String downloadFilter) {
    StringBuilder sb = new StringBuilder();
    String checkSummary = summaryLine(checks);
    if (checkSummary.isEmpty()) {
      sb.append("확인 기록 · 없음");
    } else {
      sb.append("확인 기록 · ").append(checkSummary);
      String cTrend = checkTrendLine(checks);
      if (!cTrend.isEmpty()) sb.append("\n").append(cTrend);
      // v0.6.7 (PadCTS v1.3.22 패리티): 선택한 확인 필터 상태 줄 — 기록이 있을 때만.
      if (checkFilter != null) {
        String fs = filterStateLine(checkFilter, checks);
        if (!fs.isEmpty()) sb.append("\n").append(fs);
      }
      Record fail = newestFailure(checks);
      sb.append("\n최신 확인 실패 · ").append(fail == null ? "없음" : cleanLine(checkFailureSummary(fail)));
      // v0.6.6 (v0.6.5 후보 2): 확인 기록의 실패 분류별 건수 요약 — 실패가 있을 때만 붙인다.
      // v0.6.11 (SmoothOS v0.6.5 패리티): 0건 분류를 적지 않는 짧은 summaryCategoryLine으로 바꿔
      // 360dp·1.15×에서 요약 본문이 불필요하게 길어지지 않게 한다.
      if (failureCount(checks) > 0) {
        String checkClasses = cleanLine(summaryCategoryLine(checks));
        if (!checkClasses.isEmpty()) sb.append("\n확인 실패 분류 · ").append(checkClasses);
      }
    }
    sb.append("\n\n");
    String dlSummary = DownloadHistory.statsLine(downloads);
    if (dlSummary.isEmpty()) {
      sb.append("다운로드 기록 · 없음");
    } else {
      sb.append("다운로드 기록 · ").append(dlSummary);
      String dTrend = DownloadHistory.trendLine(downloads);
      if (!dTrend.isEmpty()) sb.append("\n").append(dTrend);
      // v0.6.7 (PadCTS v1.3.22 패리티): 선택한 다운로드 필터 상태 줄 — 기록이 있을 때만.
      if (downloadFilter != null) {
        String dfs = DownloadHistory.filterStateLine(downloadFilter, downloads);
        if (!dfs.isEmpty()) sb.append("\n").append(dfs);
      }
      String dlFail = DownloadHistory.newestFailureLabel(downloads);
      sb.append("\n최신 다운로드 실패 · ").append(dlFail.isEmpty() ? "없음" : cleanLine(dlFail));
      // v0.6.6: 다운로드 기록의 실패 분류별 건수 요약 — 실패(성공·취소 제외)가 있을 때만 붙인다.
      // v0.6.11: 0건 분류를 숨기는 짧은 summaryCategoryLine을 쓴다(SmoothOS v0.6.5 패리티).
      if (DownloadHistory.failureCount(downloads) > 0) {
        String dlClasses = cleanLine(DownloadHistory.summaryCategoryLine(downloads));
        if (!dlClasses.isEmpty()) sb.append("\n다운로드 실패 분류 · ").append(dlClasses);
      }
    }
    return sb.toString();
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
