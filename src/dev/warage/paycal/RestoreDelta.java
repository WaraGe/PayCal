// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.1 — JSON 백업 복원 완료 요약(복원 전 이 기기·마지막 JSON 백업과 달라진 점) (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.ZoneId;

/**
 * v0.2.1: JSON 백업에서 복원을 마쳤을 때, 요약 카드에 <b>복원된 건수와 달라진 점</b>을 분명히 보여 주기 위한 문장 도우미.
 *
 * <ul>
 *   <li>복원 전 이 기기에 있던 기록 수(근무지·근무·템플릿)와 복원 뒤 기록 수를 견주어 바뀐 항목만
 *       {@code 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)}처럼 적는다({@link #beforeSection}).</li>
 *   <li>마지막 JSON 백업 기록({@link BackupStamp})이 있으면 그 건수와 이번에 복원한 백업의 건수를 견주어
 *       {@code 근무 35 → 38건 (+3건)}처럼 적는다({@link #backupSection}). 저장값이 없거나 깨졌으면 null.</li>
 * </ul>
 *
 * <p>건수는 음수를 0으로 보고 {@code 9,999,999}처럼 천 단위 쉼표를 넣어 쓴다.
 */
public final class RestoreDelta {
  private RestoreDelta() {}

  /** 바뀐 항목이 없을 때의 '복원 전 이 기기' 비교 줄. */
  public static final String SAME_BEFORE = "없음 — 복원 전 이 기기의 기록 수와 같습니다.";
  /** 바뀐 항목이 없을 때의 '마지막 JSON 백업' 비교 줄. */
  public static final String SAME_BACKUP = "없음 — 마지막 JSON 백업과 기록 수가 같습니다.";

  /** 건수 한 줄: "근무지 2개 · 근무 38건 · 템플릿 3개". 음수는 0으로 본다. */
  public static String counts(int workplaces, int shifts, int templates) {
    return "근무지 " + PayRules.won(nz(workplaces)) + "개 · 근무 " + PayRules.won(nz(shifts)) + "건 · 템플릿 "
        + PayRules.won(nz(templates)) + "개";
  }

  /** 바뀐 항목만 "근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)"처럼. 같으면 빈 문자열. */
  public static String changedItems(int w0, int s0, int t0, int w1, int s1, int t1) {
    StringBuilder sb = new StringBuilder();
    appendChange(sb, "근무지", w0, w1, "개");
    appendChange(sb, "근무", s0, s1, "건");
    appendChange(sb, "템플릿", t0, t1, "개");
    return sb.toString();
  }

  /** 차이 표시: "+33건" · "-2건" · "0". */
  public static String signed(int delta, String unit) {
    if (delta > 0) return "+" + PayRules.won(delta) + unit;
    if (delta < 0) return "-" + PayRules.won(-(long) delta) + unit;
    return "0";
  }

  /**
   * 복원 전 이 기기와 비교한 두 줄:
   * {@code "복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개\n달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)"}.
   * 기록 수가 모두 같으면 달라진 점은 {@link #SAME_BEFORE}.
   */
  public static String beforeSection(int w0, int s0, int t0, int w1, int s1, int t1) {
    String changed = changedItems(w0, s0, t0, w1, s1, t1);
    return "복원 전 이 기기: " + counts(w0, s0, t0) + "\n달라진 점: " + (changed.isEmpty() ? SAME_BEFORE : changed);
  }

  /**
   * 저장된 마지막 JSON 백업({@link BackupStamp#PREFS_KEY} 값)과 이번에 복원한 백업을 견준 두 줄:
   * {@code "마지막 JSON 백업: 2026-12-26 15:30 · 근무지 2개 · 근무 35건 · 템플릿 3개\n이번에 복원한 백업과의 차이: 근무 35 → 38건 (+3건)"}.
   * 저장값이 없거나 깨졌으면 null(보여 줄 백업이 없다).
   */
  public static String backupSection(String stampRaw, int w, int s, int t, ZoneId zone) {
    BackupStamp stamp = BackupStamp.parse(stampRaw);
    if (stamp == null) return null;
    String changed = changedItems(stamp.workplaces, stamp.shifts, stamp.templates, w, s, t);
    return "마지막 JSON 백업: " + stamp.whenLabel(zone) + " · " + stamp.countsLabel()
        + "\n이번에 복원한 백업과의 차이: " + (changed.isEmpty() ? SAME_BACKUP : changed);
  }

  /** 복원 완료 다이얼로그에 넣을 달라진 점 문단 전체(복원 전 이 기기 비교 + 마지막 백업 비교). */
  public static String summaryBlock(int w0, int s0, int t0, int w1, int s1, int t1, String stampRaw, ZoneId zone) {
    StringBuilder sb = new StringBuilder(beforeSection(w0, s0, t0, w1, s1, t1));
    String backup = backupSection(stampRaw, w1, s1, t1, zone);
    if (backup != null) sb.append("\n\n").append(backup);
    return sb.toString();
  }

  private static void appendChange(StringBuilder sb, String name, int before, int after, String unit) {
    int b = nz(before);
    int a = nz(after);
    if (b == a) return;
    if (sb.length() > 0) sb.append(" · ");
    sb.append(name).append(' ').append(PayRules.won(b)).append(" → ").append(PayRules.won(a)).append(unit)
        .append(" (").append(signed(a - b, unit)).append(")");
  }

  private static int nz(int n) {
    return Math.max(0, n);
  }
}
