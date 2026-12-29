// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.9 — last three update-download outcomes (result · time · file · reason), pure Java,
// no Android imports (PadCTS v1.3.14 · PadFont v1.3.11 parity).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * v0.5.9: 최근 {@link #MAX_RECORDS}(3)건의 업데이트 다운로드 결과를 구조화해 저장·읽기 한다.
 * UPDATE 카드의 {@code 다운로드 기록 (최근 3건)} 줄과 [진단 복사]·[진단 공유] 본문에 같은 줄로 보인다.
 *
 * <ul>
 *   <li>{@link Record#result} — {@link #RESULT_OK}({@code ok}) · {@link #RESULT_CANCELED}(취소) ·
 *       {@link #RESULT_SPACE}(저장 공간 부족) · {@link #RESULT_SHA}(SHA-256 검증 실패) ·
 *       {@link #RESULT_FAILED}(그 밖의 실패).</li>
 *   <li>{@link Record#atMs} — 다운로드가 끝난 시각(ms). 0 이하·{@link #MAX_TIME_MS} 초과는 손상으로 버린다.</li>
 *   <li>{@link Record#file} — 성공한 검증 APK 파일 이름(정제·토큰 마스킹·{@link #MAX_FILE_CHARS} 상한).</li>
 *   <li>{@link Record#detail} — 실패·취소 사유 또는 성공 뒤 남은 상세(정제·토큰 마스킹·{@link #MAX_DETAIL_CHARS} 상한).</li>
 * </ul>
 *
 * <p>{@link #append}는 새 결과를 맨 앞에 넣고 최대 3건만 JSON 배열로 직렬화한다. 모르는 결과 코드,
 * 범위 밖 시각, 손상된 이전 값은 절대 던지지 않는다(그 기록만 버리거나 이전 목록을 다시 쓴다).
 * {@link #parse}는 비배열·{@link #MAX_RAW_CHARS} 초과·필드 타입이 틀린 항목을 거부한다.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /** 카드·진단에 남기는 최대 기록 수(최근 3건). */
  public static final int MAX_RECORDS = 3;
  /** 결과 코드 — 검증까지 끝낸 성공. */
  public static final String RESULT_OK = "ok";
  /** 결과 코드 — 사용자가 [다운로드 취소]로 중단. */
  public static final String RESULT_CANCELED = "canceled";
  /** 결과 코드 — 저장 공간 부족(ENOSPC). */
  public static final String RESULT_SPACE = "space";
  /** 결과 코드 — SHA-256 검증 실패. */
  public static final String RESULT_SHA = "sha";
  /** 결과 코드 — 그 밖의 실패(네트워크·HTTP·응답 형식 등). */
  public static final String RESULT_FAILED = "failed";
  /** 저장된 JSON 문자열 최대 길이(3건이 충분히 들어가는 크기). 이보다 길면 손상으로 본다. */
  public static final int MAX_RAW_CHARS = 4096;
  /** 한 기록에 남기는 파일 이름 최대 글자 수. */
  public static final int MAX_FILE_CHARS = 80;
  /** 한 기록에 남기는 사유 최대 글자 수. */
  public static final int MAX_DETAIL_CHARS = 200;
  /** 시각으로 인정하는 최대 값(ms, 2100-01-01T00:00:00Z) — {@link UpdateHistory#MAX_AT_MS}와 같다. */
  public static final long MAX_TIME_MS = UpdateHistory.MAX_AT_MS;
  /** 정제 전 원문 사유의 상한(거대한 예외 메시지 방어). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;

  /** 다운로드 결과 한 건. */
  public static final class Record {
    public final String result;
    public final long atMs;
    public final String file;
    public final String detail;

    public Record(String result, long atMs, String file, String detail) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
    }
  }

  /** 알려진 결과 코드만 소문자로 돌려준다. 모르는 값·null은 빈 문자열. */
  public static String normalizeResult(String raw) {
    if (raw == null) return "";
    String r = raw.trim().toLowerCase(Locale.ROOT);
    if (RESULT_OK.equals(r)
        || RESULT_CANCELED.equals(r)
        || RESULT_SPACE.equals(r)
        || RESULT_SHA.equals(r)
        || RESULT_FAILED.equals(r)) {
      return r;
    }
    return "";
  }

  /**
   * v0.5.9: 다운로드 결과(ok·reasonKey·detail)를 저장용 결과 코드로 바꾼다.
   * 성공 → {@link #RESULT_OK}, 인터럽트(취소) → {@link #RESULT_CANCELED}, SHA-256 실패 →
   * {@link #RESULT_SHA}, 저장 공간 부족 → {@link #RESULT_SPACE}, 그 밖 → {@link #RESULT_FAILED}.
   * 취소를 눌렀지만 이미 성공한 경우(ok=true)는 실제 결과대로 성공이다.
   */
  public static String resultCode(boolean ok, String reasonKey, String detail) {
    if (ok) return RESULT_OK;
    if (AppUpdater.isInterruptError(detail)) return RESULT_CANCELED;
    if ("update_sha_failed".equals(reasonKey)) return RESULT_SHA;
    if (AppUpdater.isSpaceFailure(detail)) return RESULT_SPACE;
    return RESULT_FAILED;
  }

  /** 파일 이름 한 줄 정리 — 토큰 마스킹 포함, 80자 상한(서로게이트 안전). null은 빈 문자열. */
  public static String cleanFile(String raw) {
    if (raw == null) return "";
    return clip(UpdateHistory.sanitizeError(raw), MAX_FILE_CHARS);
  }

  /** 사유 한 줄 정리 — 원문 2,048자 상한 뒤 토큰 마스킹·정제, 200자 상한(서로게이트 안전). */
  public static String cleanDetail(String raw) {
    if (raw == null) return "";
    String bounded = raw.length() > MAX_RAW_DETAIL_CHARS ? raw.substring(0, MAX_RAW_DETAIL_CHARS) : raw;
    return clip(UpdateHistory.sanitizeDetail(bounded), MAX_DETAIL_CHARS);
  }

  /** 서로게이트 안전 자르기(상한을 넘으면 …). */
  static String clip(String s, int maxChars) {
    if (s == null) return "";
    if (maxChars <= 0 || s.length() <= maxChars) return s;
    int end = maxChars - 1;
    if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
    return s.substring(0, end).trim() + "\u2026";
  }

  /** 결과 코드의 짧은 한국어 이름 — 성공 · 취소 · 실패. 모르는 코드는 빈 문자열. */
  public static String resultLabel(String result) {
    String r = normalizeResult(result);
    if (r.isEmpty()) return "";
    if (RESULT_OK.equals(r)) return "성공";
    if (RESULT_CANCELED.equals(r)) return "취소";
    return "실패";
  }

  /**
   * v0.5.9: 카드·진단 한 줄 — {@code 성공 · 12-29 21:40 · PayCal-0.5.9.apk} ·
   * {@code 취소 · 12-29 21:40} · {@code 실패 · 12-29 21:40 · HTTP 503}. 결과 코드가 모르면 빈 문자열.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String label = resultLabel(rec.result);
    if (label.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(label);
    String t = UpdateHistory.cleanLine(timeText);
    if (!t.isEmpty()) sb.append(" \u00b7 ").append(t);
    if (RESULT_OK.equals(rec.result)) {
      if (!rec.file.isEmpty()) sb.append(" \u00b7 ").append(rec.file);
    } else if (!RESULT_CANCELED.equals(rec.result) && !rec.detail.isEmpty()) {
      // v0.5.9: 취소는 결과 자체가 사유라 기술 상세(interrupted)를 줄에 붙이지 않는다.
      sb.append(" \u00b7 ").append(rec.detail);
    }
    return sb.toString();
  }

  /**
   * 저장된 다운로드 기록을 최신 순(최대 3건)으로 읽는다. 손상된 값은 빈 목록.
   * 필드 타입이 틀린 항목(문자열이 아닌 result·file·detail, 정수가 아닌 at, 범위 밖 시각)은 건너뛴다.
   */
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
        Object resultVal = m.get("result");
        if (!(resultVal instanceof String)) continue;
        String result = normalizeResult((String) resultVal);
        if (result.isEmpty()) continue;
        Object atVal = m.get("at");
        // v0.5.9: JSON 정수(Long)만 — 소수(1.5)·지수(1e3)·문자열·불리언은 손상으로 버린다.
        if (!(atVal instanceof Long)) continue;
        long at = (Long) atVal;
        if (at <= 0L || at > MAX_TIME_MS) continue;
        Object fileVal = m.get("file");
        Object detailVal = m.get("detail");
        out.add(
            new Record(
                result,
                at,
                fileVal instanceof String ? (String) fileVal : "",
                detailVal instanceof String ? (String) detailVal : ""));
      }
    } catch (RuntimeException e) {
      return new ArrayList<>();
    }
    return out;
  }

  /**
   * 새 다운로드 결과를 맨 앞에 넣어 최신 {@link #MAX_RECORDS}건으로 직렬화한다. 모르는 결과 코드와
   * 범위 밖 시각(0 이하·2100년 이후)은 저장하지 않고 이전 기록만 남긴다. 손상된 이전 값은 무시한다.
   */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, file, detail));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    List<Map<String, Object>> list = new ArrayList<>(all.size());
    for (Record r : all) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("result", r.result);
      m.put("at", r.atMs);
      m.put("file", r.file);
      m.put("detail", r.detail);
      list.add(m);
    }
    String json = Json.value(list);
    // 정제 덕분에 3건은 4 KB 안에 들어가지만, 예외적으로 넘치면 오래된 기록부터 떨어뜨린다.
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      list.clear();
      for (Record r : all) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("result", r.result);
        m.put("at", r.atMs);
        m.put("file", r.file);
        m.put("detail", r.detail);
        list.add(m);
      }
      json = Json.value(list);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }
}
