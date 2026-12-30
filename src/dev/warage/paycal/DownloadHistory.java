// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.9 — last three update-download outcomes (result · time · file · reason), pure Java,
// no Android imports (PadCTS v1.3.14 · PadFont v1.3.11 parity).
// v0.6.0 — tap a failed/canceled record for the detail dialog: full sanitized reason + next action.
// v0.6.1 — stats line (success rate · average ms), expected/actual SHA prefix summary, pending APK
//          summary + detail copy text (PadCTS v1.3.16 · SmoothOS v0.5.5 parity).
// v0.6.5 — record limit 10, HTTP 5xx · other failure classes (every failure in exactly one chip),
//          effectiveFilter (a lost failure class returns to 전체), category count line.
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
 *   <li>v0.6.1: {@link Record#elapsedMs} — 다운로드 소요 시간(ms). 0~1시간 밖은 0(모름).</li>
 *   <li>{@link Record#file} — 성공한 검증 APK 파일 이름(정제·토큰 마스킹·{@link #MAX_FILE_CHARS} 상한).</li>
 *   <li>{@link Record#detail} — 실패·취소 사유 또는 성공 뒤 남은 상세(정제·토큰 마스킹·{@link #MAX_DETAIL_CHARS} 상한).</li>
 *   <li>v0.6.1: {@link Record#shaExpected}/{@link Record#shaActual} — SHA-256 불일치·digest 불일치 실패의
 *       기대/실제 SHA-256 앞 hex(최대 {@link #MAX_SHA_STORE_CHARS}자). 다른 결과는 빈 문자열.</li>
 * </ul>
 *
 * <p>{@link #append}는 새 결과를 맨 앞에 넣고 최대 3건만 JSON 배열로 직렬화한다. 모르는 결과 코드,
 * 범위 밖 시각, 손상된 이전 값은 절대 던지지 않는다(그 기록만 버리거나 이전 목록을 다시 쓴다).
 * {@link #parse}는 비배열·{@link #MAX_RAW_CHARS} 초과·필드 타입이 틀린 항목을 거부한다.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /** v0.6.5: 카드·진단에 남기는 최대 기록 수(최근 10건 — v0.6.4까지 3건). */
  public static final int MAX_RECORDS = 10;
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
  /** v0.6.5: 저장된 JSON 문자열 최대 길이(10건이 최악 크기로도 들어가는 크기, 4096 → 16384). 이보다 길면 손상으로 본다. */
  public static final int MAX_RAW_CHARS = 16384;
  /** 한 기록에 남기는 파일 이름 최대 글자 수. */
  public static final int MAX_FILE_CHARS = 80;
  /** 한 기록에 남기는 사유 최대 글자 수. */
  public static final int MAX_DETAIL_CHARS = 200;
  /** 시각으로 인정하는 최대 값(ms, 2100-01-01T00:00:00Z) — {@link UpdateHistory#MAX_AT_MS}와 같다. */
  public static final long MAX_TIME_MS = UpdateHistory.MAX_AT_MS;
  /** 정제 전 원문 사유의 상한(거대한 예외 메시지 방어). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;
  /** v0.6.1: 실패 상세에 보여 줄 기대/실제 SHA-256 앞 hex 자릿수. */
  public static final int SHA_PREFIX_CHARS = 8;
  /** v0.6.1: 저장하는 기대/실제 SHA-256 hex 최대 자릿수. */
  public static final int MAX_SHA_STORE_CHARS = 16;
  /** v0.6.3: 다운로드 기록 필터 키 — 전체. */
  public static final String FILTER_ALL = "all";
  /** v0.6.3: 다운로드 기록 필터 키 — 성공({@code ok})만. */
  public static final String FILTER_OK = "ok";
  /** v0.6.3: 다운로드 기록 필터 키 — 실패·취소만. */
  public static final String FILTER_FAIL = "fail";
  private static final String[] FILTER_KEYS = {FILTER_ALL, FILTER_OK, FILTER_FAIL};
  private static final String[] FILTER_LABELS = {"전체", "성공", "실패"};
  /** v0.6.4: 다운로드 기록 실패 분류 필터 키 — HTTP 403. */
  public static final String FILTER_HTTP_403 = "403";
  /** v0.6.4: 다운로드 기록 실패 분류 필터 키 — 시간 초과. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v0.6.4: 다운로드 기록 실패 분류 필터 키 — 체크섬(SHA-256 검증 실패·다이제스트 불일치·체크섬 파일 손상). */
  public static final String FILTER_CHECKSUM = "checksum";
  /** v0.6.4: 다운로드 기록 실패 분류 필터 키 — 저장 공간 부족. */
  public static final String FILTER_SPACE = "space";
  /** v0.6.5 (PadCTS v1.3.20 parity): 다운로드 기록 실패 분류 필터 키 — HTTP 5xx(500~599). */
  public static final String FILTER_HTTP_5XX = "5xx";
  /** v0.6.5 (PadCTS v1.3.20 parity): 다운로드 기록 실패 분류 필터 키 — 그 밖의 실패(위 분류에 없는 모든 실패). */
  public static final String FILTER_OTHER = "other";
  /** v0.6.9 (v0.6.8 후보 3): 다운로드 기록 실패 분류 필터 키 — 보안 연결(TLS) 실패. */
  public static final String FILTER_TLS = "tls";
  private static final String[] CATEGORY_FILTER_KEYS = {
    FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_CHECKSUM, FILTER_SPACE, FILTER_TLS, FILTER_OTHER
  };
  private static final String[] CATEGORY_LABELS = {
    "HTTP 403", "HTTP 5xx", "시간 초과", "체크섬", "저장 공간", "TLS", "그 밖의 실패"
  };
  /** v0.6.3 (PadGuard v0.3.9 parity): 기록 3건 이상 압축 표시 최소 건수. */
  public static final int MIN_COMPRESS_RECORDS = 3;
  /** v0.6.7 (PadCTS v1.3.22 패리티): 다운로드 기록 접힘 시 기본으로 보여 줄 최신 건수. */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;
  /** v0.6.7 (PadCTS v1.3.22 패리티): 다운로드 기록 접기를 시작하는 최소 건수(6건 이상이면 최신 5건만 접어 보여 준다). */
  public static final int MIN_COLLAPSE_RECORDS = 6;
  /** v0.6.7: 다운로드 기록 펼침 상태 pref 키 — ui prefs {@code open.update_dl_history} (AccordionPrefs 허용 목록). */
  public static final String PREF_KEY = "update_dl_history";
  /** v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티): 선택한 다운로드 기록 필터를 기억하는 ui prefs 키. */
  public static final String PREF_FILTER = "download_history_filter";
  /** v0.6.8: 저장된 다운로드 필터 값으로 인정하는 최대 글자 수(가장 긴 실제 키는 "checksum" = 8). */
  public static final int MAX_FILTER_CHARS = 16;

  /** 다운로드 결과 한 건. */
  public static final class Record {
    public final String result;
    public final long atMs;
    /** v0.6.1: 다운로드 소요 시간(ms) — 0은 모름. */
    public final long elapsedMs;
    public final String file;
    public final String detail;
    /** v0.6.1: SHA-256 불일치·digest 불일치 실패의 기대/실제 SHA-256 앞 hex(최대 16자), 아니면 빈 문자열. */
    public final String shaExpected;
    public final String shaActual;

    public Record(String result, long atMs, String file, String detail) {
      this(result, atMs, 0L, file, detail, "", "");
    }

    /** v0.6.1: 소요 시간(ms)을 함께 저장하는 기록(기존 4인자 기록은 elapsedMs 0 = 모름). */
    public Record(String result, long atMs, long elapsedMs, String file, String detail) {
      this(result, atMs, elapsedMs, file, detail, "", "");
    }

    /** v0.6.1: 소요 시간과 기대/실제 SHA-256 앞 hex까지 담는 기록. */
    public Record(String result, long atMs, long elapsedMs, String file, String detail,
        String shaExpected, String shaActual) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.elapsedMs = UpdateHistory.cleanElapsed(elapsedMs);
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
      this.shaExpected = cleanSha(shaExpected);
      this.shaActual = cleanSha(shaActual);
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
    if ("update_sha_failed".equals(reasonKey) || "update_digest_failed".equals(reasonKey)
        || "update_sha_asset_failed".equals(reasonKey)) return RESULT_SHA;
    if (isDigestDisagree(detail) || isShaAssetCorrupt(detail)) return RESULT_SHA;
    if (AppUpdater.isSpaceFailure(detail)) return RESULT_SPACE;
    return RESULT_FAILED;
  }

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): {@code sha-asset:<원인>} 토큰에서 손상 원인 코드를 돌려준다 —
   * {@code len65}·{@code name}·{@code two}·{@code empty}, 모르는/빠진 원인은 {@code format}.
   * {@code sha-asset} 토큰이 아니면 빈 문자열.
   */
  public static String shaAssetCause(String rawError) {
    if (rawError == null) return "";
    String clean = UpdateHistory.sanitizeError(rawError);
    if (!clean.startsWith(AppUpdater.SHA_ASSET_TOKEN)) return "";
    String rest = clean.substring(AppUpdater.SHA_ASSET_TOKEN.length());
    if (rest.startsWith(":")) rest = rest.substring(1);
    if (rest.equals(AppUpdater.ASSET_LEN65) || rest.equals(AppUpdater.ASSET_NAME)
        || rest.equals(AppUpdater.ASSET_TWO) || rest.equals(AppUpdater.ASSET_EMPTY)) {
      return rest;
    }
    return AppUpdater.ASSET_FORMAT;
  }

  /** v0.6.3: {@code .sha256} 자산 자체가 손상됐다는 실패인지(원인 코드가 있으면 참). */
  public static boolean isShaAssetCorrupt(String detail) {
    return !shaAssetCause(detail).isEmpty();
  }

  /** v0.6.3: 손상 원인 코드의 사람이 읽는 이름 — 65자 해시 · 파일 이름 안 해시 · 서로 다른 해시 2개 · 빈 파일 · 형식 오류. */
  public static String shaAssetCauseLabel(String cause) {
    if (AppUpdater.ASSET_LEN65.equals(cause)) return "65자 해시";
    if (AppUpdater.ASSET_NAME.equals(cause)) return "파일 이름 안 해시";
    if (AppUpdater.ASSET_TWO.equals(cause)) return "서로 다른 해시 2개";
    if (AppUpdater.ASSET_EMPTY.equals(cause)) return "빈 파일";
    return "형식 오류";
  }

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): 손상된 {@code .sha256} 자산 실패의 원인 요약 줄 —
   * {@code 체크섬 파일 손상 · 원인: 65자 해시}. 다른 실패면 빈 문자열.
   */
  public static String shaAssetSummaryLine(String rawError) {
    String cause = shaAssetCause(rawError);
    if (cause.isEmpty()) return "";
    return "체크섬 파일 손상 · 원인: " + shaAssetCauseLabel(cause);
  }

  /**
   * v0.6.2 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): 이 기록이 'API 다이제스트와 .sha256 체크섬 파일이
   * 서로 다름' 실패인지 — 받은 파일의 SHA-256이 기대와 달랐던 것(SHA-256 mismatch)과 라벨을 나눈다.
   * 정제된 사유를 소문자로 접어 {@code digest-disagree}·{@code api digest mismatch}를 찾는다.
   */
  public static boolean isDigestDisagree(String detail) {
    if (detail == null) return false;
    String lower = UpdateHistory.sanitizeError(detail).toLowerCase(Locale.ROOT);
    return lower.contains("digest-disagree") || lower.contains("api digest mismatch");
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

  /** v0.6.1: SHA-256 앞 hex 정리 — hex 숫자만 소문자로 남기고 {@link #MAX_SHA_STORE_CHARS}자 상한. 없으면 빈 문자열. */
  public static String cleanSha(String raw) {
    if (raw == null) return "";
    StringBuilder b = new StringBuilder(MAX_SHA_STORE_CHARS);
    for (int i = 0; i < raw.length() && b.length() < MAX_SHA_STORE_CHARS; i++) {
      char c = Character.toLowerCase(raw.charAt(i));
      if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')) b.append(c);
    }
    return b.toString();
  }

  /** v0.6.1: SHA-256 앞부분 요약 — 앞 {@link #SHA_PREFIX_CHARS}자 hex + {@code …}. 없으면 빈 문자열. */
  public static String shaPrefix(String raw) {
    String hex = cleanSha(raw);
    if (hex.isEmpty()) return "";
    return hex.substring(0, Math.min(SHA_PREFIX_CHARS, hex.length())) + "\u2026";
  }

  /**
   * v0.6.1 (SmoothOS v0.5.5 parity): 기대/실제 SHA-256 앞부분 비교 한 줄
   * {@code SHA 기대 01234567… · 실제 fedcba98…}. 어느 한쪽이 없으면 빈 문자열(반쪽 줄을 보여 주지 않는다).
   */
  public static String shaSummaryLine(String expected, String actual) {
    String e = shaPrefix(expected);
    String a = shaPrefix(actual);
    if (e.isEmpty() || a.isEmpty()) return "";
    return "SHA 기대 " + e + " · 실제 " + a;
  }

  /** v0.6.1: 이 기록의 기대/실제 SHA 요약 줄(없으면 빈 문자열). */
  public static String shaLine(Record rec) {
    if (rec == null) return "";
    // v0.6.2: API 다이제스트와 체크섬 파일의 불일치는 발행된 두 값을 나란히 보여 준다.
    if (isDigestDisagree(rec.detail)) return shaApiSummaryLine(rec.shaExpected, rec.shaActual);
    return shaSummaryLine(rec.shaExpected, rec.shaActual);
  }

  /**
   * v0.6.2 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): API 다이제스트와 .sha256 체크섬 파일이 서로 다를 때의
   * 별도 한 줄 — {@code API 다이제스트 a1b2c3d4… · 체크섬 9f8e7d6c…}. 파일 기대/실제 라벨
   * ({@link #shaSummaryLine})과 구분하며 어느 한쪽이 없으면 빈 문자열.
   */
  public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {
    String e = shaPrefix(apiDigest);
    String a = shaPrefix(checksumAsset);
    if (e.isEmpty() || a.isEmpty()) return "";
    return "API 다이제스트 " + e + " · 체크섬 " + a;
  }

  /**
   * v0.6.1 (PadCTS v1.3.16 parity): 최근 다운로드 기록의 성공률·평균 소요 시간 한 줄 —
   * {@code 최근 3건 중 성공 1건 (33%) · 평균 447 ms}. 성공은 {@code ok} 결과만 세고 취소·실패는 전체에만 든다.
   * 평균은 소요 시간(ms)이 있는 기록만으로 내고 하나도 없으면 성공률 문장만 보여 준다. 빈 목록·null은 빈 문자열.
   */
  public static String statsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int timed = 0;
    long sum = 0L;
    for (Record r : records) {
      if (r == null) continue;
      // v0.6.7 감사(NextStop v0.1.38 · PadCTS v1.3.22 패리티): 모르는 결과 코드는 filter · failureCount처럼
      // 건너뛴다 — 예전에는 전체 건수에 넣어 칩 건수·성공률·접힘 판단이 서로 다른 범위를 셌다.
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(res)) ok++;
      long e = UpdateHistory.cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        sum += e;
        timed++;
      }
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    String rate = "최근 " + total + "건 중 성공 " + ok + "건 (" + pct + "%)";
    if (timed == 0) return rate;
    long avg = Math.round((double) sum / timed);
    if (avg < 0L) avg = 0L;
    return rate + " · 평균 " + String.format(Locale.ROOT, "%,d", avg) + " ms";
  }

  /**
   * v0.6.1: 대기 APK 요약 한 줄 — {@code 받아 둔 업데이트 파일 · PayCal-0.6.1.apk · 9.99 MB · SHA-256 036d5a48…}.
   * 이름이 없으면 빈 문자열. 용량은 십진 KB/MB/GB({@link AppUpdater#formatBytes(long)}), SHA는 64-hex일 때만
   * 짧게 요약한다.
   */
  public static String pendingSummary(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder("받아 둔 업데이트 파일 · ").append(file);
    if (sizeBytes > 0L) sb.append(" · ").append(AppUpdater.formatBytes(sizeBytes));
    String sha = AppUpdater.isSha256Hex(sha256) ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT)) : "";
    if (!sha.isEmpty()) sb.append(" · SHA-256 ").append(sha);
    return sb.toString();
  }

  /**
   * v0.6.3: 대기 APK 서명 키 요약 한 줄 — {@code 대기 APK 서명 키 · ace365e5…a06470 · 서명 일치}
   * (v0.6.3 후보 3 — 성공 기록 상세에서도 설치 전 키 일치를 한눈에 본다). 지문이 8자…6자 hex
   * 모양이 아니면 빈 문자열. 상태는 {@link AppUpdater#signerSummaryText(int)}.
   */
  public static String signerLine(String fingerprint, int signerState) {
    if (fingerprint == null) return "";
    String fp = fingerprint.trim().toLowerCase(Locale.ROOT);
    if (fp.length() != 15 || fp.charAt(8) != '\u2026') return "";
    for (int i = 0; i < fp.length(); i++) {
      if (i == 8) continue;
      char c = fp.charAt(i);
      if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return "";
    }
    return "대기 APK 서명 키 · " + fp + " · " + AppUpdater.signerSummaryText(signerState);
  }

  /**
   * v0.6.3: [파일 지우기] 확인 창 본문 — 파일 이름 · 십진 크기 · SHA-256 앞부분(12자)을 보여 주고
   * 한 번 더 누르게 한다(오조작 방지). 이름이 없으면 빈 문자열.
   */
  public static String deleteConfirmBody(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder("받아 둔 업데이트 파일을 지울까요?");
    sb.append("\n\n파일 · ").append(file);
    if (sizeBytes > 0L) sb.append("\n크기 · ").append(AppUpdater.formatBytes(sizeBytes));
    String sha = AppUpdater.isSha256Hex(sha256) ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT)) : "";
    if (!sha.isEmpty()) sb.append("\nSHA-256 · ").append(sha);
    return sb.toString();
  }

  /** v0.6.3: [파일 지우기] 확인 창 제목. */
  public static final String DELETE_CONFIRM_TITLE = "대기 파일 지우기";

  /** v0.6.3: 다운로드 기록 필터 칩 수(3 — 전체·성공·실패). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v0.6.3: 알려진 필터 키만 인정하고 모르는 값·null은 전체로 돌린다. v0.6.4: 실패 분류 키도 인정. */
  public static String normalizeFilter(String raw) {
    if (raw == null) return FILTER_ALL;
    String v = raw.trim();
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTER_KEYS) if (k.equals(v)) return k;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return k;
    return FILTER_ALL;
  }

  /**
   * v0.6.8 (PadCTS v1.3.23 패리티): {@code raw}가 다운로드 기록 필터 키(전체·성공·실패 기본 3키 + 실패 분류
   * 6키)에 정확히 해당하고 길이 상한 안이면 참. 앞뒤 공백·대문자·미지 값·긴 값은 거짓.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) if (k.equals(raw)) return true;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(raw)) return true;
    return false;
  }

  /** v0.6.8: prefs에서 읽은 다운로드 필터 값 — 유효한 키는 그대로, 손상·미지·길이 초과는 빈 문자열(호출자가 지운다). */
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

  /** v0.6.3: 필터 칩 이름 — 전체·성공·실패. v0.6.4: 실패 분류 이름(HTTP 403·시간 초과·체크섬·저장 공간). */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    for (int i = 0; i < FILTER_KEYS.length; i++) if (FILTER_KEYS[i].equals(f)) return FILTER_LABELS[i];
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      if (CATEGORY_FILTER_KEYS[i].equals(f)) return CATEGORY_LABELS[i];
    }
    return FILTER_LABELS[0];
  }

  /**
   * v0.6.3: 다운로드 기록에서 성공({@code ok})만·실패(취소 포함 그 밖)만 고른다. 순서는 최신순 그대로,
   * null 항목은 건너뛰고 최대 {@link #MAX_RECORDS}건까지만 본다.
   */
  public static List<Record> filter(List<Record> records, String filter) {
    List<Record> out = new ArrayList<>();
    if (records == null) return out;
    String f = normalizeFilter(filter);
    boolean category = isCategoryFilter(f);
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      boolean ok = RESULT_OK.equals(res);
      if (FILTER_OK.equals(f) && !ok) continue;
      if (FILTER_FAIL.equals(f) && ok) continue;
      if (category && !f.equals(failureCategory(r))) continue;
      out.add(r);
    }
    return out;
  }

  /** v0.6.3: 필터에 맞는 기록 수(칩 배지). */
  public static int countFilter(List<Record> records, String filter) {
    return filter(records, filter).size();
  }

  /** v0.6.3: 필터 칩 글자 — {@code 전체 3} · {@code 성공 1} · {@code 실패 2}. */
  public static String chipLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + countFilter(records, f);
  }

  /** v0.6.3: 필터 칩 TalkBack 설명 — {@code 전체 3 필터, 선택됨} · {@code 성공 1 필터}. */
  public static String chipDesc(String filter, List<Record> records, boolean selected) {
    return chipLabel(filter, records) + " 필터" + (selected ? ", 선택됨" : "");
  }

  /** v0.6.4: 실패 분류 필터 칩 수(4 — HTTP 403·시간 초과·체크섬·저장 공간). */
  public static int categoryFilterCount() {
    return CATEGORY_FILTER_KEYS.length;
  }

  /** v0.6.4: 실패 분류 필터 칩 키(순서: 403·timeout·checksum·space). 범위 밖은 빈 문자열. */
  public static String categoryFilterKeyAt(int index) {
    return index < 0 || index >= CATEGORY_FILTER_KEYS.length ? "" : CATEGORY_FILTER_KEYS[index];
  }

  /** v0.6.4: 실패 분류 필터 키인지(전체·성공·실패 3개 기본 필터는 거짓). */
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
   * v0.6.4: 기록 한 건의 실패 분류 필터 키 — 체크섬({@link #RESULT_SHA})·저장 공간 부족({@link #RESULT_SPACE})은
   * 결과 코드로, 그 밖의 실패는 사유의 분류(HTTP 403·시간 초과)로 고른다.
   * v0.6.5 (PadCTS v1.3.20 parity): HTTP 5xx(500~599)와 그 밖의 실패({@link #FILTER_OTHER})를 더해
   * 성공·취소가 아닌 모든 기록이 정확히 한 분류에 든다. 성공·취소·null만 빈 문자열.
   */
  public static String failureCategory(Record rec) {
    if (rec == null) return "";
    String r = normalizeResult(rec.result);
    if (r.isEmpty() || RESULT_OK.equals(r) || RESULT_CANCELED.equals(r)) return "";
    if (RESULT_SHA.equals(r)) return FILTER_CHECKSUM;
    if (RESULT_SPACE.equals(r)) return FILTER_SPACE;
    int kind = UpdateHistory.failureKind(rec.detail);
    if (kind == UpdateHistory.KIND_HTTP_403) return FILTER_HTTP_403;
    if (kind == UpdateHistory.KIND_TIMEOUT) return FILTER_TIMEOUT;
    // v0.6.9 (v0.6.8 후보 3): TLS 실패는 그 밖의 실패와 나눠 자기 칩에 넣는다.
    if (kind == UpdateHistory.KIND_TLS) return FILTER_TLS;
    // v0.6.5: 서버 오류(HTTP 5xx)는 그 밖의 실패와 나눠 자기 칩에 넣는다(HTTP 500 / timed out도 첫 원인이 5xx).
    int status = UpdateHistory.httpStatus(rec.detail);
    if (status >= 500 && status <= 599) return FILTER_HTTP_5XX;
    return FILTER_OTHER;
  }

  /** v0.6.4: 최근 기록(최대 {@link #MAX_RECORDS}건) 중 실패(성공·취소 제외) 기록 수 — 실패 분류 칩 줄 표시 판단. */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    int f = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (!RESULT_OK.equals(res) && !RESULT_CANCELED.equals(res)) f++;
    }
    return f;
  }

  /** v0.6.4: 실패 분류 칩 줄을 보여야 하는지 — 유효 기록 중 실패(성공·취소 제외)가 하나라도 있을 때. */
  public static boolean hasFailure(List<Record> records) {
    return failureCount(records) > 0;
  }

  /**
   * v0.6.5 (PadCTS v1.3.20 parity): 화면에 실제로 보여 줄 다운로드 기록 필터 — 전체·성공·실패 3개 기본
   * 칩(늘 보이는 칩)은 사용자가 고른 대로 유지한다(성공 칩이 0건이어도 그대로). 유효 기록이 하나도 없으면
   * 복원한 필터를 그대로 둔다. 실패 분류 칩만, 그 분류 기록이 최근 {@link #MAX_RECORDS}건 안에서 사라졌으면
   * {@link #FILTER_ALL}(전체)로 되돌린다 — 예전 기록에 고른 분류 뒤로 새 기록이 숨지 않게 한다.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f) || FILTER_FAIL.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v0.6.5: 다운로드 기록의 실패 분류별 건수 한 줄 —
   * {@code HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 0 · 저장 공간 0 · 그 밖의 실패 0}.
   * 유효 기록이 없으면 빈 문자열, 실패(성공·취소 제외)가 없으면 {@code 실패 없음}.
   * 칩과 같은 분류 순서·같은 이름을 쓴다.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (validCount(records) == 0) return "";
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
   * 패리티): [기록 요약]용 짧은 다운로드 실패 분류 줄 — 1건 이상인 분류만 칩 순서대로
   * {@code HTTP 5xx 1 · 체크섬 파일 손상 1}처럼 적는다(360dp · 1.15× 예산). 실패(성공·취소 제외)가 없으면 "".
   * 0건까지 적는 {@link #categoryCountsLine}는 [진단 공유] 진단 머리말을 위해 그대로 둔다.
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
   * v0.6.5 (PadCTS v1.3.20 parity): 카드에 그릴 실패 분류 칩 키 — 실패(성공·취소 제외)가 하나라도 있을 때만,
   * 최근 {@link #MAX_RECORDS}건 안에서 1건 이상 있는 분류를 칩 순서(HTTP 403 · HTTP 5xx · 시간 초과 ·
   * 체크섬 · 저장 공간 · 그 밖의 실패)대로 돌려준다. 지금 고른 분류 칩(selected)은 0건이어도 남긴다.
   * 실패가 없으면 빈 목록.
   */
  public static List<String> visibleCategoryFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    if (!hasFailure(records)) return out;
    // v0.6.6: 0건 분류는 고른 상태여도 그리지 않는다 — 사라진 분류는 effectiveFilter가 이미 전체로 되돌렸고,
    // 빈 기록에서 복원된 분류가 고아 칩(0건 배지)으로 보이지 않게 한다.
    for (String k : CATEGORY_FILTER_KEYS) {
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /** v0.6.5 (PadCTS v1.3.20 parity): [다운로드 기록 지우기] 확인 창 제목. */
  public static final String CLEAR_CONFIRM_TITLE = "다운로드 기록을 지울까요?";

  /**
   * v0.6.5: [다운로드 기록 지우기] 확인 창 본문 — 지울 건수를 보여 주고 한 번 더 누르게 한다(오조작 방지).
   * 확인해도 받아 둔 업데이트 파일·확인 기록은 그대로 남는다. 0건 이하면 빈 문자열.
   */
  public static String clearConfirmBody(int count) {
    if (count <= 0) return "";
    return "다운로드 기록 " + count + "건을 지울까요?\n\n받아 둔 업데이트 파일·확인 기록은 그대로 남습니다.";
  }

  /**
   * v0.6.4: 현재 기록 한도(최근 {@link #MAX_RECORDS}건) 안의 성공률 추세 — 최신 1건의 성공 여부와 그 이전
   * 기록들의 성공률을 비교한다. 예: {@code 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}.
   * 기록이 2건 미만·null이면 빈 문자열.
   */
  public static String trendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = RESULT_OK.equals(normalizeResult(valid.get(0).result)) ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (RESULT_OK.equals(normalizeResult(valid.get(i).result))) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = (int) Math.round(olderOk * 100.0 / olderTotal);
    if (olderPct < 0) olderPct = 0;
    if (olderPct > 100) olderPct = 100;
    String dir = newestPct > olderPct ? "상승" : (newestPct < olderPct ? "하락" : "유지");
    return "성공률 추세 · 이전 " + olderTotal + "건 " + olderPct + "% → 최신 1건 " + newestPct + "% (" + dir + ")";
  }

  /**
   * v0.6.7: 정상 기록 수(결과 코드가 알려진 항목만, 최대 {@link #MAX_RECORDS}건) — 압축 표시 판단에 쓴다.
   * v0.6.7 감사: 모르는 결과 코드(normalizeResult가 빈 문자열)는 filter · failureCount · trendLine처럼
   * 건너뛴다 — 예전에는 세어 `실패 없음`·접힘 판단·저장 건수가 어긎났다(NextStop v0.1.38 · PadCTS v1.3.22 패리티).
   */
  public static int validCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (++n >= MAX_RECORDS) break;
    }
    return n;
  }

  /**
   * v0.6.6: [다운로드 기록 지우기] 확인 창 제목.
   */
  public static final String CLEAR_UNDO_TITLE = "다운로드 기록을 지웠습니다";

  /**
   * v0.6.6 (v0.6.5 후보 3): 지운 다운로드 기록 건수와 한 번만 되돌릴 수 있다는 안내. 0건 이하면 빈 문자열.
   */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return "다운로드 기록 " + count + "건을 지웠어요. 지금 [되돌리기]를 누르면 지운 기록이 그대로 돌아옵니다(한 번만 되돌릴 수 있어요).";
  }

  /** v0.6.6: 되돌리기 완료 안내 — 지운 다운로드 기록을 그대로 복원했다. */
  public static String undoDoneToast(int count) {
    return count > 0 ? "다운로드 기록 " + count + "건을 되돌렸습니다" : "되돌릴 다운로드 기록이 없습니다";
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면이 다시 만들어졌을 때 [되돌리기] 확인 창을 다시
   * 띄워도 되는지 — 보관한 원문이 있고 건수가 > 0이며, 그사이 새 다운로드 기록이 들어오지 않아 저장된 기록이
   * 비어 있을 때만 참. undoClearDownloadHistory가 막는 조건과 같다.
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /**
   * v0.6.9 (PadCTS v1.3.18 · PadGuard v0.3.14 패리티): 저장된 다운로드 기록의 결과별 건수 한 줄 —
   * {@code 성공 1 · 취소 1 · 실패 1 · HTTP 5xx ×1, 체크섬 파일 손상 ×1}. 성공은 {@code ok}, 취소는
   * {@code canceled}, 나머지는 실패로 세고 실패 사유는 처음 본 순서로 {@code ×N}을 붙인다.
   * v0.6.9 감사: 모르는 결과 코드(normalizeResult 빈 값)와 null은 건너뛰고 최신 {@link #MAX_RECORDS}건 창만 센다.
   * 기록이 없으면(유효 기록 0건) 빈 문자열.
   */
  public static String countsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int canceled = 0;
    int failed = 0;
    Map<String, Integer> reasons = new LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(res)) {
        ok++;
      } else if (RESULT_CANCELED.equals(res)) {
        canceled++;
      } else {
        failed++;
        String why = failureLabel(r);
        if (!why.isEmpty()) {
          Integer prev = reasons.get(why);
          reasons.put(why, prev == null ? 1 : prev + 1);
        }
      }
    }
    if (total == 0) return "";
    StringBuilder sb = new StringBuilder("성공 " + ok + " · 취소 " + canceled + " · 실패 " + failed);
    if (!reasons.isEmpty()) {
      sb.append(" · ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" \u00d7").append(e.getValue());
      }
    }
    return sb.toString();
  }

  /** v0.6.3: 최신 실패(성공이 아닌 기록)의 짧은 분류 이름 — 최신이 성공뿐이거나 없으면 빈 문자열. */
  public static String newestFailureLabel(List<Record> records) {
    if (records == null) return "";
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      // v0.6.7 감사: 모르는 결과 코드는 창에 세지 않고 건너뛴다(filter · failureCount와 같은 10건 창).
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (RESULT_OK.equals(res)) continue;
      return failureLabel(r);
    }
    return "";
  }

  /** v0.6.7 (NextStop v0.1.38 · PadCTS v1.3.22 패리티): 실패(성공·취소 제외) 기록인지. */
  public static boolean isFailure(Record rec) {
    if (rec == null) return false;
    String r = normalizeResult(rec.result);
    return RESULT_SPACE.equals(r) || RESULT_SHA.equals(r) || RESULT_FAILED.equals(r);
  }

  /**
   * v0.6.7 (NextStop v0.1.38 · PadCTS v1.3.22 패리티): 최근 창(최신순, 최대 {@link #MAX_RECORDS}건)의
   * 가장 최근 실패 기록 — 성공·취소·모르는 결과는 건너뛴다. 실패가 없으면 null.
   */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) return r;
    }
    return null;
  }

  /**
   * v0.6.7 (NextStop v0.1.38 · PadCTS v1.3.22 패리티): {@code rec}이 최근 창의 가장 최근 실패인지 —
   * [다시 받기]는 가장 최근 실패 기록에만 붙이고 지난 실패 상세는 읽기 전용([복사]·[닫기])으로 둔다.
   * 결과·시각·소요 ms·파일·사유·SHA 앞부분이 모두 같아야 같은 기록으로 본다(같은 ms의 다른 체크섬 실패를 섞지 않는다).
   */
  public static boolean isNewestFailure(Record rec, List<Record> records) {
    if (rec == null) return false;
    Record newest = newestFailure(records);
    return newest != null
        && newest.result.equals(rec.result)
        && newest.atMs == rec.atMs
        && newest.elapsedMs == rec.elapsedMs
        && newest.file.equals(rec.file)
        && newest.detail.equals(rec.detail)
        && newest.shaExpected.equals(rec.shaExpected)
        && newest.shaActual.equals(rec.shaActual);
  }

  /** v0.6.7: 필터 적용 뒤 일치하는 기록이 6건 이상이면 접을 수 있다(최신 5건만 기본 표시). */
  public static boolean collapsible(List<Record> shown) {
    return validCount(shown) >= MIN_COLLAPSE_RECORDS;
  }

  /**
   * v0.6.7 (PadCTS v1.3.22 패리티): 접힘이면 최신 {@link #COLLAPSED_VISIBLE_RECORDS}(5)건만, 펼치면 최대
   * {@link #MAX_RECORDS}(10)건을 돌려준다. null 항목·모르는 결과 코드는 건너뛴다.
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return out;
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (out.size() >= limit) break;
      out.add(r);
    }
    return out;
  }

  /** v0.6.7: 다운로드 기록 접이식 토글 버튼 이름 — 펼쳤으면 "접기", 접혔으면 "자세히 보기". */
  public static String toggleLabel(boolean expanded) {
    return expanded ? "접기" : "자세히 보기";
  }

  /** v0.6.7: 다운로드 기록 접이식 토글 TalkBack — {@code 다운로드 기록 10건 자세히 보기}. */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    return "다운로드 기록 " + validCount(shown) + "건 " + toggleLabel(expanded);
  }

  /**
   * v0.6.7 (PadCTS v1.3.22 패리티): [기록 요약] 다이얼로그의 선택된 다운로드 필터 상태 한 줄 —
   * {@code 필터 선택: HTTP 5xx 1}. 유효한 기록이 없으면 빈 문자열.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (validCount(records) == 0) return "";
    return "필터 선택: " + chipLabel(normalizeFilter(filter), records);
  }

  /** v0.6.7: [기록 요약] 다이얼로그의 분류 건수 바로가기 버튼 이름 — {@code 다운로드 · HTTP 5xx 1}. */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    // v0.6.10 감사(PadFont v1.3.22 패리티): 분류 키가 아닌 필터(전체·성공·실패·미지 값)에는 바로가기
    // 라벨을 만들지 않는다 — 예전에는 "다운로드 · 전체 5" 같은 분류가 아닌 바로가기 이름을 돌려줬다.
    if (!isCategoryFilter(f)) return "";
    return "다운로드 · " + chipLabel(f, records);
  }

  /** v0.6.3: 실패·취소 기록의 짧은 분류 이름 — '저장 공간 부족'·'체크섬 파일 손상'·'API 다이제스트 불일치'·'SHA-256 검증 실패'·'오프라인'·'HTTP 403'·시간 초과 라벨·'취소'·사유 문장. */
  public static String failureLabel(Record rec) {
    if (rec == null) return "";
    String r = normalizeResult(rec.result);
    if (r.isEmpty() || RESULT_OK.equals(r)) return "";
    String d = resultDetail(rec);
    if (d.startsWith("실패 · ")) return d.substring("실패 · ".length());
    if (RESULT_CANCELED.equals(r)) return "취소";
    String reason = reasonText(rec);
    return reason.isEmpty() ? "실패" : reason;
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
    String t = UpdateHistory.cleanLine(timeText);
    // v0.6.2 (PadGuard v0.3.8 · PadCTS v1.3.17 parity): 시각이 비면 "실패 ·  · HTTP 503" 같은 빈 시각 줄을
    // 만들지 않고 빈 문자열로 보낸다 — 이 줄은 표시하지 않는다.
    if (t.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(label);
    sb.append(" \u00b7 ").append(t);
    if (RESULT_OK.equals(rec.result)) {
      if (!rec.file.isEmpty()) sb.append(" \u00b7 ").append(rec.file);
    } else if (!RESULT_CANCELED.equals(rec.result) && !rec.detail.isEmpty()) {
      // v0.5.9: 취소는 결과 자체가 사유라 기술 상세(interrupted)를 줄에 붙이지 않는다.
      // v0.6.2: API 다이제스트 불일치는 기술 문구 대신 읽을 수 있는 이름을 보여 준다.
      // v0.6.3: .sha256 자산 자체 손상은 '체크섬 파일 손상' 이름을 보여 준다.
      sb.append(" \u00b7 ").append(failureShortLabel(rec.detail));
    }
    return sb.toString();
  }

  /** v0.6.3: 실패 상세의 짧은 라벨 — digest 불일치·체크섬 파일 손상·HTTP 5xx는 이름으로, 그 밖은 정제된 상세 그대로. */
  public static String failureShortLabel(String detail) {
    if (isDigestDisagree(detail)) return "API 다이제스트 불일치";
    if (isShaAssetCorrupt(detail)) return "체크섬 파일 손상";
    // v0.6.7 (NextStop v0.1.38 패리티): 실패 줄 라벨을 상세 다이얼로그·제목·분류 칩과 같은 HTTP 5xx로 통일한다
    // — 예전에는 HTTP 503이 그대로 찍혀 같은 실패가 위치마다 다른 이름으로 보였다.
    if (UpdateHistory.isHttp5xx(detail)) return "HTTP 5xx";
    // v0.6.8 (PadCTS v1.3.23 패리티): TLS 실패 줄 라벨도 상세 제목과 같은 분류 이름으로 통일한다.
    if (UpdateHistory.failureKind(detail) == UpdateHistory.KIND_TLS) return "보안 연결 실패";
    return detail == null ? "" : detail;
  }

  // ---- v0.6.0: failed/canceled record detail dialog (SmoothOS v0.5.4 parity)

  /** v0.6.0: 취소 기록의 다음 행동. */
  public static final String NEXT_CANCELED = "취소한 다운로드예요. 다시 받으려면 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: 저장 공간 부족 기록의 다음 행동. */
  public static final String NEXT_SPACE = "저장 공간이 부족해요. 불필요한 파일을 정리한 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: SHA-256 검증 실패 기록의 다음 행동. */
  public static final String NEXT_SHA = "내려받은 파일이 손상됐거나 전송이 끊겨 검증에 실패했어요. 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.2: API 다이제스트와 체크섬 파일이 서로 다른 기록의 다음 행동. */
  public static final String NEXT_DIGEST = "업데이트 파일의 두 해시 값(API 다이제스트·체크섬 파일)이 서로 달라 설치를 멈췄어요. 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.3 (SmoothOS v0.5.7 parity): 발행된 .sha256 자산 자체가 손상된 기록의 다음 행동. */
  public static final String NEXT_SHA_ASSET = "체크섬 파일(.sha256) 내용이 손상돼 검증하지 못했어요. 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: 오프라인 실패 기록의 다음 행동. */
  public static final String NEXT_OFFLINE = "인터넷 연결을 확인한 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: HTTP 403 실패 기록의 다음 행동. */
  public static final String NEXT_HTTP_403 = "GitHub 요청 한도에 걸렸어요. 15분쯤 뒤 다시 시도하거나 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: 시간 초과 실패 기록의 다음 행동. */
  public static final String NEXT_TIMEOUT = "네트워크가 느려 시간이 초과됐어요. 연결을 확인한 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.0: 그 밖의 실패 기록의 다음 행동. */
  public static final String NEXT_OTHER = "일시적인 오류일 수 있어요. 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /**
   * v0.6.6 (v0.6.5 후보 1): 서버 오류(HTTP 5xx) 전용 다음 행동 — 그 밖의 실패({@link #NEXT_OTHER})와 문구를 나눈다.
   */
  public static final String NEXT_HTTP_5XX = "서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /** v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): 보안 연결(TLS) 실패 전용 다음 행동. */
  public static final String NEXT_TLS = "보안 연결(TLS)을 확인하지 못했어요. Wi-Fi나 모바일 네트워크를 바꿔 [다시 받기]를 눌러 주세요.";

  /** v0.6.0: 이 기록 줄을 탭해 상세를 볼 수 있는지 — 실패·취소 기록만 탭한다(성공·null·모르는 코드는 false). */
  public static boolean tappable(Record rec) {
    if (rec == null) return false;
    String r = normalizeResult(rec.result);
    return !r.isEmpty() && !RESULT_OK.equals(r);
  }

  /**
   * v0.6.1: 상세 다이얼로그를 열 수 있는 기록인지 — 실패·취소 기록(v0.6.0) 또는 받아 둔 대기 APK가 있을 때의
   * 성공 기록. 대기 APK 정보와 [파일 지우기가 들어가는 성공 상세의 진입 조건이다.
   */
  public static boolean detailOpenable(Record rec, boolean hasPendingApk) {
    if (rec == null) return false;
    if (tappable(rec)) return true;
    return hasPendingApk && RESULT_OK.equals(normalizeResult(rec.result));
  }

  /** v0.6.0: 결과의 사람이 읽는 이름 — 성공 · 취소 · 실패(분류: 저장 공간 부족 / SHA-256 검증 실패 / 오프라인 / HTTP 403 / 시간 초과). */
  public static String resultDetail(Record rec) {
    if (rec == null) return "";
    String r = normalizeResult(rec.result);
    if (r.isEmpty()) return "";
    if (RESULT_OK.equals(r)) return "성공";
    if (RESULT_CANCELED.equals(r)) return "취소";
    if (RESULT_SPACE.equals(r)) return "실패 · 저장 공간 부족";
    if (RESULT_SHA.equals(r)) {
      // v0.6.3: .sha256 자산 자체의 손상은 파일 SHA 불일치·두 해시 불일치와 라벨을 나눈다.
      if (isDigestDisagree(rec.detail)) return "실패 · API 다이제스트 불일치";
      if (isShaAssetCorrupt(rec.detail)) return "실패 · 체크섬 파일 손상";
      return "실패 · SHA-256 검증 실패";
    }
    int kind = UpdateHistory.failureKind(rec.detail);
    if (kind == UpdateHistory.KIND_OFFLINE) return "실패 · 오프라인";
    if (kind == UpdateHistory.KIND_HTTP_403) return "실패 · HTTP 403";
    if (kind == UpdateHistory.KIND_TIMEOUT) return "실패 · " + UpdateHistory.timeoutBudgetLabel();
    // v0.6.8 (PadCTS v1.3.23 패리티): TLS 실패도 상세 제목과 같은 분류 이름으로 보여 준다.
    if (kind == UpdateHistory.KIND_TLS) return "실패 · 보안 연결 실패";
    // v0.6.6 (v0.6.5 후보 1): HTTP 5xx는 "실패"로만 보여 주지 않고 전용 라벨을 붙인다.
    if (UpdateHistory.isHttp5xx(rec.detail)) return "실패 · HTTP 5xx";
    return "실패";
  }

  /**
   * v0.6.0: 실패 분류별 다음 행동 — 취소·저장 공간 부족·SHA-256은 결과 코드로, 실패는 사유의 분류
   * (오프라인·HTTP 403·시간 초과·그 밖)로 고른다. 성공·null·모르는 코드는 빈 문자열.
   */
  public static String nextAction(Record rec) {
    if (rec == null) return "";
    String r = normalizeResult(rec.result);
    if (r.isEmpty() || RESULT_OK.equals(r)) return "";
    if (RESULT_CANCELED.equals(r)) return NEXT_CANCELED;
    if (RESULT_SPACE.equals(r)) return NEXT_SPACE;
    if (RESULT_SHA.equals(r)) {
      if (isDigestDisagree(rec.detail)) return NEXT_DIGEST;
      if (isShaAssetCorrupt(rec.detail)) return NEXT_SHA_ASSET;
      return NEXT_SHA;
    }
    int kind = UpdateHistory.failureKind(rec.detail);
    if (kind == UpdateHistory.KIND_OFFLINE) return NEXT_OFFLINE;
    if (kind == UpdateHistory.KIND_HTTP_403) return NEXT_HTTP_403;
    if (kind == UpdateHistory.KIND_TIMEOUT) return NEXT_TIMEOUT;
    // v0.6.6 (v0.6.5 후보 1): HTTP 5xx는 전용 다음 행동(잠시 뒤 다시 받기).
    if (UpdateHistory.isHttp5xx(rec.detail)) return NEXT_HTTP_5XX;
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): TLS 실패 전용 다음 행동.
    if (kind == UpdateHistory.KIND_TLS) return NEXT_TLS;
    return NEXT_OTHER;
  }

  /** v0.6.0: 상세 다이얼로그 제목 — "다운로드 실패 상세 · 저장 공간 부족", "다운로드 취소 상세", "다운로드 성공 상세". */
  public static String detailTitle(Record rec) {
    if (rec == null) return "다운로드 기록 상세";
    String r = normalizeResult(rec.result);
    if (RESULT_OK.equals(r)) return "다운로드 성공 상세";
    if (RESULT_CANCELED.equals(r)) return "다운로드 취소 상세";
    if (RESULT_SPACE.equals(r)) return "다운로드 실패 상세 · 저장 공간 부족";
    if (RESULT_SHA.equals(r)) {
      if (isDigestDisagree(rec.detail)) return "다운로드 실패 상세 · API 다이제스트 불일치";
      if (isShaAssetCorrupt(rec.detail)) return "다운로드 실패 상세 · 체크섬 파일 손상";
      return "다운로드 실패 상세 · SHA-256 검증 실패";
    }
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): HTTP 5xx는 분류 이름(HTTP 5xx)으로,
    // TLS는 보안 연결 실패로 상세 제목을 통일한다(단일 상태 코드 대신).
    if (FILTER_HTTP_5XX.equals(failureCategory(rec))) return "다운로드 실패 상세 · HTTP 5xx";
    String label = UpdateHistory.failureLabel(rec.detail);
    return label.isEmpty() ? "다운로드 실패 상세" : "다운로드 실패 상세 · " + label;
  }

  /**
   * v0.6.0: 실패·취소 기록 줄을 탭했을 때 보여 줄 다이얼로그 본문 — 시각·결과·파일(있으면),
   * 정제된 사유 전문(저장 상한 200자, 토큰 마스킹 포함), 그리고 분류별 다음 행동.
   * 취소 사유가 기술 문자열(interrupted)뿐이면 사람이 읽는 문장으로 바꾼다.
   * v0.6.1: 기대/실제 SHA-256 앞부분 요약({@link #shaSummaryLine})을 사유 뒤에 붙인다.
   */
  public static String detailMessage(Record rec, String timeText) {
    if (rec == null) return "";
    String t = UpdateHistory.cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append("시각 · ").append(t.isEmpty() ? "알 수 없음" : t);
    String detailName = resultDetail(rec);
    if (!detailName.isEmpty()) sb.append("\n결과 · ").append(detailName);
    if (rec.elapsedMs > 0L) sb.append("\n소요 시간 · ").append(String.format(Locale.ROOT, "%,d", rec.elapsedMs)).append(" ms");
    if (!rec.file.isEmpty()) sb.append("\n파일 · ").append(rec.file);
    if (RESULT_OK.equals(normalizeResult(rec.result))) {
      sb.append("\n\nSHA-256 검증까지 끝난 업데이트 파일이에요.");
      return sb.toString();
    }
    sb.append("\n\n사유\n").append(reasonText(rec));
    String shaLine = shaLine(rec);
    if (!shaLine.isEmpty()) sb.append("\n").append(shaLine);
    // v0.6.3: .sha256 자산 자체의 손상은 사유 뒤에 원인 요약 줄을 따로 붙인다.
    String assetLine = isShaAssetCorrupt(rec.detail) ? shaAssetSummaryLine(rec.detail) : "";
    if (!assetLine.isEmpty()) sb.append("\n").append(assetLine);
    String next = nextAction(rec);
    if (!next.isEmpty()) sb.append("\n\n다음 행동\n").append(next);
    return sb.toString();
  }

  /**
   * v0.6.1: 상세 본문에 받아 둔 대기 APK 요약을 붙인 버전 — 이름·용량·SHA-256 요약
   * ({@link #pendingSummary})을 본문 끝에 한 블록으로 더한다. 대기 APK가 없으면 기존 본문 그대로.
   */
  public static String detailMessage(Record rec, String timeText, String pendingName,
      long pendingSizeBytes, String pendingSha256) {
    return detailMessage(rec, timeText, pendingName, pendingSizeBytes, pendingSha256, "", 0);
  }

  /**
   * v0.6.3: 대기 APK 요약 블록 뒤에 서명 키 요약 줄({@link #signerLine})을 덧붙이는 7인자 오버로드 —
   * 성공 기록 상세에서도 설치 전에 서명 키 일치를 한눈에 본다(v0.6.3 후보 3). 지문이 없으면 5인자와 같다.
   */
  public static String detailMessage(Record rec, String timeText, String pendingName,
      long pendingSizeBytes, String pendingSha256, String pendingFingerprint, int signerState) {
    String base = detailMessage(rec, timeText);
    if (base.isEmpty()) return "";
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    String out = base + "\n\n" + pending;
    String signer = signerLine(pendingFingerprint, signerState);
    if (!signer.isEmpty()) out += "\n" + signer;
    return out;
  }

  /** v0.6.0: 상세 다이얼로그의 사유 문장 — 취소는 기술 문자열 대신 사람이 읽는 문장, 빈 사유는 안내 문장. */
  public static String reasonText(Record rec) {
    if (rec == null) return "";
    String r = normalizeResult(rec.result);
    if (RESULT_CANCELED.equals(r)) {
      if (rec.detail.isEmpty() || AppUpdater.isInterruptError(rec.detail)) {
        return "사용자가 [다운로드 취소]로 중단했습니다";
      }
      return rec.detail;
    }
    // v0.6.2: 두 발행 해시가 서로 다른 실패는 기술 토큰 대신 사람이 읽는 이름을 보여 준다.
    if (isDigestDisagree(rec.detail)) return "API 다이제스트 불일치";
    // v0.6.3: .sha256 자산 자체의 손상도 읽을 수 있는 이름으로 보여 준다.
    if (isShaAssetCorrupt(rec.detail)) return "체크섬 파일 손상";
    return rec.detail.isEmpty() ? "기록된 사유가 없습니다" : rec.detail;
  }

  /**
   * v0.6.0: 다운로드 기록 줄 TalkBack 설명 — 화면의 줄 그대로에 "탭하여 자세히 보기" 안내를 붙인다.
   */
  public static String detailA11y(Record rec, String timeText) {
    if (rec == null) return "";
    String line = line(rec, timeText);
    if (line.isEmpty()) return "";
    return tappable(rec) ? line + ". 탭하여 시각·결과·사유와 다음 행동을 자세히 봅니다" : line;
  }

  /** v0.6.1: 길게 누르면 상세 내용을 복사하는 줄의 TalkBack 안내 문장. */
  public static final String LONG_PRESS_COPY_HINT = "길게 눌러 상세 내용을 복사합니다";

  /**
   * v0.6.1 (PadCTS v1.3.16 parity): 상세를 열 수 있는 줄의 TalkBack 설명 —
   * {@link #detailA11y(Record, String)}에 길게 누르기 복사 안내를 덧붙인다. 열 수 없는 줄은 줄 그대로.
   */
  public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {
    if (rec == null) return "";
    String plain = line(rec, timeText);
    if (plain.isEmpty()) return "";
    if (!detailOpenable(rec, hasPendingApk)) return plain;
    String base = tappable(rec)
        ? detailA11y(rec, timeText)
        : plain + ". 탭하여 받아 둔 업데이트 파일을 자세히 봅니다";
    return base + ". " + LONG_PRESS_COPY_HINT;
  }

  /**
   * v0.6.2 (PadGuard v0.3.8 · PadCTS v1.3.17 parity): 저장된 {@code ms}는 진짜 JSON 정수 리터럴
   * (Long/Integer/Short/Byte)만 인정하고 0~{@link UpdateHistory#MAX_ELAPSED_MS}로 정리한다.
   * 지수 표기({@code 1e3}·{@code 1e300})·소수({@code 1.9})는 파서가 Double로 읽어 Long이 아니므로 0(모름),
   * 문자열·불리언·NaN/Infinity도 0이다.
   */
  public static long wholeElapsed(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      return UpdateHistory.cleanElapsed(((Number) v).longValue());
    }
    return 0L;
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
        // v0.6.1: 소요 시간(ms)은 JSON 정수(Long)만 — 없거나 손상돼도 기록 자체는 살리고 0(모름)으로 둔다.
        // v0.6.2: 지수 표기(1e3)·소수(1.9)는 파서가 Double로 읽으므로 wholeElapsed가 거부한다.
        long elapsed = wholeElapsed(m.get("ms"));
        Object fileVal = m.get("file");
        Object detailVal = m.get("detail");
        Object shaWantVal = m.get("shaWant");
        Object shaGotVal = m.get("shaGot");
        out.add(
            new Record(
                result,
                at,
                elapsed,
                fileVal instanceof String ? (String) fileVal : "",
                detailVal instanceof String ? (String) detailVal : "",
                shaWantVal instanceof String ? (String) shaWantVal : "",
                shaGotVal instanceof String ? (String) shaGotVal : ""));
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
    return append(raw, result, atMs, 0L, file, detail, "", "");
  }

  /** v0.6.1: 소요 시간(ms)까지 저장하는 append(기대/실제 SHA 없음). */
  public static String append(String raw, String result, long atMs, long elapsedMs, String file, String detail) {
    return append(raw, result, atMs, elapsedMs, file, detail, "", "");
  }

  /** v0.6.1: 소요 시간과 기대/실제 SHA-256 앞 hex까지 저장하는 append. */
  public static String append(String raw, String result, long atMs, long elapsedMs, String file, String detail,
      String shaExpected, String shaActual) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, elapsedMs, file, detail, shaExpected, shaActual));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    String json = toJson(all);
    // 정제 덕분에 3건은 4 KB 안에 들어가지만, 예외적으로 넘치면 오래된 기록부터 떨어뜨린다.
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = toJson(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v0.6.1: 기록 목록을 저장용 JSON 배열로 바꾸는 한 곳 — 모든 필드를 여기서만 직렬화한다. */
  private static String toJson(List<Record> all) {
    List<Map<String, Object>> list = new ArrayList<>(all.size());
    for (Record r : all) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("result", r.result);
      m.put("at", r.atMs);
      m.put("ms", r.elapsedMs);
      m.put("file", r.file);
      m.put("detail", r.detail);
      m.put("shaWant", r.shaExpected);
      m.put("shaGot", r.shaActual);
      list.add(m);
    }
    return Json.value(list);
  }
}
