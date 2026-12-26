// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.8 — 마지막 문서 분석(사진 OCR·붙여넣기 분석) 결과 기록 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

/**
 * v0.1.8: 스캔 탭 카드에 <b>마지막 문서 분석 결과</b>를 한 줄로 보여 주기 위한 기록.
 *
 * <p>사진 글자 읽기(OCR)나 붙여넣기 자동 분석이 끝나면 그 순간의 시각(ms)과 결과(성공·항목 없음·글자 읽기 실패),
 * 성공이면 읽어 낸 항목 수를 {@code atMs|outcome|fields} 문자열 하나로 만들어 SharedPreferences에 둔다.
 * 화면에는 {@link #label}이 만든 {@code "최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식"} 같은 한 줄로
 * 보여 준다.
 *
 * <p>저장값이 없거나 깨졌으면 {@link #NONE_LABEL}을 보여 주고 예외를 던지지 않는다. 숫자는 ASCII 0-9만 받는다
 * (전각·아랍어 숫자 우회 거부). {@link BackupStamp}와 같은 형식 규칙을 쓴다.
 */
public final class ScanStamp {
  /** SharedPreferences 키 이름. */
  public static final String PREFS_KEY = "last_scan_stamp";
  /** 아직 문서를 분석한 적이 없거나 저장값이 깨졌을 때 보여 줄 문구. */
  public static final String NONE_LABEL = "아직 문서를 분석한 적이 없습니다.";
  /** 분석 성공 — 문서에서 항목을 하나 이상 읽었다. */
  public static final int OUTCOME_OK = 0;
  /** 분석 실패 — 글자는 읽었지만 문서 항목(시급·근무시간 등)을 하나도 찾지 못했다. */
  public static final int OUTCOME_NO_FIELDS = 1;
  /** 분석 실패 — 사진에서 글자를 읽지 못했다(OCR 오류·빈 결과·메모리 부족). */
  public static final int OUTCOME_OCR_FAILED = 2;
  /** 항목 수 상한 — 손상된 저장값이 화면을 어지럽히지 않게 자른다. */
  static final int MAX_FIELDS = 99;
  /**
   * v0.2.1: 기록할 수 있는 가장 늦은 시각(ms) — {@link BackupStamp#MAX_AT_MS}와 같은 상한이다.
   * UTC+14:00에서도 연도가 네 자리(9999)로 끝나 {@code yyyy-MM-dd HH:mm} 날짜가 언제나 16자다.
   * 예전에는 16~18자리 atMs를 받아들여 카드에 다섯~여덟 자리 연도가 나왔다.
   */
  public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L; // 9999-12-31 23:59 UTC+14

  public final long atMs;
  public final int outcome;
  public final int fields;

  private ScanStamp(long atMs, int outcome, int fields) {
    this.atMs = atMs;
    this.outcome = outcome;
    this.fields = fields;
  }

  /** 결과 코드를 알려진 값으로 정리한다(모르는 값은 성공으로). */
  static int normalizeOutcome(int outcome) {
    return outcome == OUTCOME_NO_FIELDS || outcome == OUTCOME_OCR_FAILED ? outcome : OUTCOME_OK;
  }

  /**
   * 분석 결과 순간의 시각·결과·항목 수를 저장 문자열로 만든다. 성공이면 항목 수를 1~{@link #MAX_FIELDS}로
   * 자르고, 실패면 항목 수는 항상 0이다.
   */
  public static String encode(long atMs, int outcome, int fields) {
    int o = normalizeOutcome(outcome);
    int f = o == OUTCOME_OK ? Math.max(1, Math.min(MAX_FIELDS, fields)) : 0;
    return clampAt(atMs) + "|" + o + "|" + f;
  }

  /** v0.2.1: 시각을 0~{@link #MAX_AT_MS}로 보정한다. */
  private static long clampAt(long atMs) {
    if (atMs < 0L) return 0L;
    return Math.min(atMs, MAX_AT_MS);
  }

  /**
   * 저장 문자열을 읽는다. 없거나 깨졌거나 시각이 0 이하이거나 {@link #MAX_AT_MS}보다 크면(다섯 자리 이상 연도)
   * null.
   */
  public static ScanStamp parse(String raw) {
    if (raw == null) return null;
    String[] parts = raw.split("\\|", -1);
    if (parts.length != 3) return null;
    for (int i = 0; i < 3; i++) {
      if (!isDigits(parts[i])) return null;
    }
    try {
      long at = Long.parseLong(parts[0]);
      int outcome = Integer.parseInt(parts[1]);
      int fields = Integer.parseInt(parts[2]);
      if (at <= 0L || at > MAX_AT_MS) return null;
      if (outcome != OUTCOME_OK && outcome != OUTCOME_NO_FIELDS && outcome != OUTCOME_OCR_FAILED) return null;
      if (fields < 0 || fields > MAX_FIELDS) return null;
      if (outcome == OUTCOME_OK && fields < 1) return null;
      if (outcome != OUTCOME_OK && fields != 0) return null;
      return new ScanStamp(at, outcome, fields);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static boolean isDigits(String s) {
    if (s == null || s.isEmpty() || s.length() > 16) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /** 기기 시간대 기준 한 줄 문구. */
  public String label() {
    return label(ZoneId.systemDefault());
  }

  /** 지정한 시간대 기준 한 줄 문구(테스트용). 범위 밖 시각은 0~{@link #MAX_AT_MS}로 보정한다. */
  public String label(ZoneId zone) {
    LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(clampAt(atMs)), zone == null ? ZoneId.systemDefault() : zone);
    String when = String.format(Locale.ROOT, "%04d-%02d-%02d %02d:%02d",
        t.getYear(), t.getMonthValue(), t.getDayOfMonth(), t.getHour(), t.getMinute());
    String tail;
    if (outcome == OUTCOME_OCR_FAILED) {
      tail = "실패 · 사진에서 글자를 읽지 못했습니다";
    } else if (outcome == OUTCOME_NO_FIELDS) {
      tail = "실패 · 문서 항목을 찾지 못했습니다";
    } else {
      tail = "성공 · " + PayRules.won(fields) + "개 항목 인식";
    }
    return "최근 문서 분석: " + when + " · " + tail;
  }

  /** 저장 문자열 → 표시 문구. 없거나 깨졌으면 {@link #NONE_LABEL}. */
  public static String labelOrNone(String raw) {
    ScanStamp s = parse(raw);
    return s == null ? NONE_LABEL : s.label();
  }
}
