// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.7 — 마지막 JSON 백업 시각·건수 기록 (순수 Java, Android 의존 없음).
// v0.1.9 — 백업 시점 건수와 현재 건수를 견주는 변경 감지 힌트.
package dev.warage.paycal;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

/**
 * v0.1.7: 설정 탭의 내보내기 · 백업 카드에 <b>마지막 JSON 백업 시각과 건수</b>를 보여 주기 위한 기록.
 *
 * <p>JSON 백업을 클립보드로 복사하거나 파일로 저장하는 데 성공하면 그 순간의 시각(ms)과
 * 근무지·근무·템플릿 수를 {@code atMs|workplaces|shifts|templates} 문자열 하나로 만들어
 * SharedPreferences에 둔다. 화면에는 {@link #label}이 만든
 * {@code "마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개"} 같은 한 줄로 보여 준다.
 *
 * <p>저장값이 없거나 깨졌으면 {@link #NONE_LABEL}을 보여 주고 예외를 던지지 않는다. 숫자는
 * ASCII 0-9만 받는다(전각·아랍어 숫자 우회 거부).
 *
 * <p>v0.1.9: 백업 시점의 근무지·근무·템플릿 수와 지금 수를 견주는 변경 감지 힌트({@link #changeHint})를
 * 더한다. 모두 같으면 {@link #SAME_HINT}, 하나라도 다르면 {@link #CHANGED_HINT}와 바뀐 항목
 * ({@code 근무 35 → 38건})을 보여 준다. 저장값이 없거나 깨졌으면 힌트를 만들지 않는다(null).
 */
public final class BackupStamp {
  /** SharedPreferences 키 이름. */
  public static final String PREFS_KEY = "last_backup_stamp";
  /** 아직 백업한 적이 없거나 저장값이 깨졌을 때 보여 줄 문구. */
  public static final String NONE_LABEL = "아직 JSON 백업을 저장한 적이 없습니다.";
  /** 건수 상한 — 손상된 저장값이 화면을 어지럽히지 않게 자른다. */
  static final int MAX_COUNT = 9_999_999;
  /**
   * v0.2.1: 기록할 수 있는 가장 늦은 시각(ms). UTC+14:00에서도 연도가 네 자리(9999)로 끝나
   * {@code yyyy-MM-dd HH:mm} 날짜가 언제나 16자다. 예전에는 16~18자리 atMs(예: 9999999999999999)를
   * 받아들여 카드에 {@code 318857-05-21 02:46} 같은 다섯~여덟 자리 연도가 나왔다.
   */
  public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L; // 9999-12-31 23:59 UTC+14
  /** v0.1.9: 백업 시점 건수와 지금 건수가 모두 같을 때의 변경 감지 힌트. */
  public static final String SAME_HINT = "지금과 같음";
  /** v0.1.9: 백업 뒤 하나 이상의 건수가 달라졌을 때의 변경 감지 힌트. */
  public static final String CHANGED_HINT = "이후 변경됨 — 다시 백업하세요";
  /** v0.2.2: 내용 지문(backupSignature)까지 같을 때의 변경 감지 힌트. */
  public static final String SAME_CONTENT_HINT = "지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.";
  /** v0.2.2: 건수는 같지만 내용 지문이 다를 때 CHANGED_HINT 뒤에 붙이는 말. */
  public static final String CONTENT_CHANGED_HINT = "기록 수는 같지만 내용이 달라졌습니다.";
  /** v0.2.2: 내용 지문 길이(64자 hex). */
  public static final int SIGNATURE_LENGTH = 64;

  public final long atMs;
  public final int workplaces;
  public final int shifts;
  public final int templates;
  /**
   * v0.2.2: 백업 내용 지문(소문자 64자 hex, {@link PayStore#backupSignature(PayData)}).
   * v0.1.7~v0.2.1의 4칸 저장값(지문 없음)이면 null — 건수로만 비교한다.
   */
  public final String signature;

  private BackupStamp(long atMs, int workplaces, int shifts, int templates) {
    this(atMs, workplaces, shifts, templates, null);
  }

  private BackupStamp(long atMs, int workplaces, int shifts, int templates, String signature) {
    this.atMs = atMs;
    this.workplaces = workplaces;
    this.shifts = shifts;
    this.templates = templates;
    this.signature = signature;
  }

  /** 백업 성공 순간의 시각·건수를 저장 문자열로 만든다(지문 없음 — v0.1.7~v0.2.1과 같은 4칸). 음수 건수는 0, 상한을 넘는 건수는 상한으로 자른다. */
  public static String encode(long atMs, int workplaces, int shifts, int templates) {
    return encode(atMs, workplaces, shifts, templates, null);
  }

  /**
   * v0.2.2: 시각·건수에 내용 지문을 더한 저장 문자열 {@code atMs|workplaces|shifts|templates|signature}.
   * 지문이 null이거나 소문자 64자 hex가 아니면 지문 없이 4칸으로 만든다.
   */
  public static String encode(long atMs, int workplaces, int shifts, int templates, String signature) {
    String base = clampAt(atMs) + "|" + clampCount(workplaces) + "|" + clampCount(shifts) + "|" + clampCount(templates);
    return isSignature(signature) ? base + "|" + signature : base;
  }

  /** v0.2.2: 내용 지문 형식 — 소문자 hex 64자만 받는다(대문자·전각·비ASCII 거부). */
  public static boolean isSignature(String s) {
    if (s == null || s.length() != SIGNATURE_LENGTH) return false;
    for (int i = 0; i < SIGNATURE_LENGTH; i++) {
      char c = s.charAt(i);
      if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
    }
    return true;
  }

  /** v0.2.1: 시각을 0~{@link #MAX_AT_MS}로 보정한다(연도가 네 자리인 날짜만 만든다). */
  private static long clampAt(long atMs) {
    if (atMs < 0L) return 0L;
    return Math.min(atMs, MAX_AT_MS);
  }

  private static int clampCount(int n) {
    if (n < 0) return 0;
    return Math.min(n, MAX_COUNT);
  }

  /**
   * 저장 문자열을 읽는다. 없거나 깨졌거나 시각이 0 이하이거나 {@link #MAX_AT_MS}보다 크면(16~18자리 시각 →
   * 다섯 자리 이상의 연도) null. v0.2.2: 4칸(지문 없음) 또는 5칸(마지막 칸이 소문자 64자 hex 지문)을 받는다.
   */
  public static BackupStamp parse(String raw) {
    if (raw == null) return null;
    String[] parts = raw.split("\\|", -1);
    if (parts.length != 4 && parts.length != 5) return null;
    for (int i = 0; i < 4; i++) {
      if (!isDigits(parts[i])) return null;
    }
    String signature = null;
    if (parts.length == 5) {
      if (!isSignature(parts[4])) return null;
      signature = parts[4];
    }
    try {
      long at = Long.parseLong(parts[0]);
      int w = Integer.parseInt(parts[1]);
      int s = Integer.parseInt(parts[2]);
      int t = Integer.parseInt(parts[3]);
      if (at <= 0L || at > MAX_AT_MS || w > MAX_COUNT || s > MAX_COUNT || t > MAX_COUNT) return null;
      return new BackupStamp(at, w, s, t, signature);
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
    return "마지막 JSON 백업: " + whenLabel(zone) + " · 근무지 " + PayRules.won(workplaces) + "개 · 근무 "
        + PayRules.won(shifts) + "건 · 템플릿 " + PayRules.won(templates) + "개";
  }

  /** v0.2.1: 백업 시각만 "2026-12-26 15:40" 형식으로(복원 요약의 '마지막 JSON 백업' 줄에 쓴다). */
  public String whenLabel(ZoneId zone) {
    LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(clampAt(atMs)), zone == null ? ZoneId.systemDefault() : zone);
    return String.format(Locale.ROOT, "%04d-%02d-%02d %02d:%02d",
        t.getYear(), t.getMonthValue(), t.getDayOfMonth(), t.getHour(), t.getMinute());
  }

  /** v0.2.1: 건수만 "근무지 2개 · 근무 35건 · 템플릿 3개" 형식으로. */
  public String countsLabel() {
    return RestoreDelta.counts(workplaces, shifts, templates);
  }

  /** 저장 문자열 → 표시 문구. 없거나 깨졌으면 {@link #NONE_LABEL}. */
  public static String labelOrNone(String raw) {
    BackupStamp s = parse(raw);
    return s == null ? NONE_LABEL : s.label();
  }

  /**
   * v0.1.9: 백업 시점 건수와 현재 건수(근무지·근무·템플릿)를 견준 변경 감지 힌트 한 줄.
   *
   * <p>모두 같으면 {@code "지금과 같음 · 백업한 뒤 기록 수가 그대로입니다."}, 하나라도 다르면
   * {@code "이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건"}처럼 바뀐 항목만 {@code 이름 이전 → 지금}과
   * 단위(근무지·템플릿은 개, 근무는 건)로 적는다. 현재 건수는 {@link #encode}와 같은 규칙으로
   * 0~{@link #MAX_COUNT}로 자르며 음수는 0으로 본다.
   */
  public String changeHint(int workplaces, int shifts, int templates) {
    return changeHint(workplaces, shifts, templates, null);
  }

  /**
   * v0.2.2: 건수 비교에 <b>내용 지문</b> 비교를 더한 변경 감지 힌트.
   *
   * <p>건수가 다르면 예전처럼 바뀐 항목만 적는다. 건수가 모두 같으면, 이 스탬프와 지금 데이터의 지문
   * ({@link PayStore#backupSignature(PayData)})이 둘 다 있(고 형식이 맞)을 때 지문을 견준다:
   * 같으면 {@link #SAME_CONTENT_HINT}, 다르면(메모·시급·시간·이름 등 내용만 바뀜)
   * {@code "이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다."}. 지문이 없는 예전 스탬프나
   * 지금 지문이 없으면 건수만으로 판단해 예전 문구를 돌려준다.
   */
  public String changeHint(int workplaces, int shifts, int templates, String nowSignature) {
    int w = clampCount(workplaces);
    int s = clampCount(shifts);
    int t = clampCount(templates);
    if (w == this.workplaces && s == this.shifts && t == this.templates) {
      if (signature != null && isSignature(nowSignature)) {
        return signature.equals(nowSignature) ? SAME_CONTENT_HINT : CHANGED_HINT + " · " + CONTENT_CHANGED_HINT;
      }
      return SAME_HINT + " · 백업한 뒤 기록 수가 그대로입니다.";
    }
    StringBuilder parts = new StringBuilder();
    appendChange(parts, "근무지", this.workplaces, w, "개");
    appendChange(parts, "근무", this.shifts, s, "건");
    appendChange(parts, "템플릿", this.templates, t, "개");
    // w·s·t가 모두 상한으로 잘려 실제 수와 다르면 같다고 보지만, 서로 다르면서 바뀐 항목이 없을 수는 없다.
    return CHANGED_HINT + (parts.length() > 0 ? " · " + parts : " · 기록 수가 달라졌습니다.");
  }

  /** 저장 문자열과 현재 건수를 견준 변경 감지 힌트. 저장값이 없거나 깨졌으면 null(힌트 없음). */
  public static String changeHint(String raw, int workplaces, int shifts, int templates) {
    return changeHint(raw, workplaces, shifts, templates, null);
  }

  /** v0.2.2: 저장 문자열과 현재 건수·내용 지문을 견준 변경 감지 힌트. 저장값이 없거나 깨졌으면 null. */
  public static String changeHint(String raw, int workplaces, int shifts, int templates, String nowSignature) {
    BackupStamp s = parse(raw);
    return s == null ? null : s.changeHint(workplaces, shifts, templates, nowSignature);
  }

  private static void appendChange(StringBuilder sb, String name, int was, int now, String unit) {
    if (was == now) return;
    if (sb.length() > 0) sb.append(" · ");
    sb.append(name).append(' ').append(PayRules.won(was)).append(" → ").append(PayRules.won(now)).append(unit);
  }
}
