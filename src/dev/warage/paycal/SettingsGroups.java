// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.7 — 설정 탭 접이식 묶음(그룹) 규칙 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * v0.2.7: 설정 탭을 5개의 접이식 묶음으로 나누는 규칙.
 *
 * <p>묶음마다 제목·오른쪽 한 줄 요약(예: {@code 2곳 · 정직원 포함}, {@code 온디바이스 · Gemini OFF},
 * {@code 자동 · 한국어}, {@code 최근 백업 12/26}, {@code v0.2.7 · 최신})이 있고, 처음에는 모두 접힌
 * 상태({@code ""})다. 한 번에 하나만 펼쳐지며({@link #toggle}), 회전·재생성에도 {@link #normalize}로
 * 되살린다.
 */
public final class SettingsGroups {
  public static final String WORK = "work";
  public static final String SCAN = "scan";
  public static final String DISPLAY = "display";
  public static final String BACKUP = "backup";
  public static final String ABOUT = "about";

  /** 설정 탭 묶음 순서(화면에 보이는 그대로). */
  public static final String[] IDS = {WORK, SCAN, DISPLAY, BACKUP, ABOUT};

  /** 묶음 제목 — 왼쪽에 보여 주는 한 줄. */
  public static final String[] TITLES = {
    "근무지 · 급여 기준",
    "스캔 · OCR · AI",
    "화면 · 테마 · 언어",
    "백업 · 복원 · 내보내기",
    "업데이트 · 앱 정보"
  };

  /** 아무 묶음도 펼치지 않은 기본 상태. */
  public static final String NONE = "";

  private SettingsGroups() {}

  public static int count() {
    return IDS.length;
  }

  public static String idAt(int index) {
    return index < 0 || index >= IDS.length ? "" : IDS[index];
  }

  public static String titleAt(int index) {
    return index < 0 || index >= TITLES.length ? "" : TITLES[index];
  }

  public static int indexOf(String id) {
    if (id == null) return -1;
    for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
    return -1;
  }

  /** 모르는 값·null은 모두 "접힘"("")으로 본다. */
  public static String normalize(String id) {
    return indexOf(id) >= 0 ? id : NONE;
  }

  public static boolean isExpanded(String current, String id) {
    String cur = normalize(current);
    return !cur.isEmpty() && cur.equals(normalize(id));
  }

  /** 하나만 펼치는 토글: 같은 묶음을 다시 누르면 접고, 다른 묶음을 누르면 그것만 펼친다. */
  public static String toggle(String current, String id) {
    String target = normalize(id);
    if (target.isEmpty()) return NONE;
    return target.equals(normalize(current)) ? NONE : target;
  }

  /** 근무지 묶음 요약: "2곳 · 정직원 포함" / "1곳 · 시급제" / "근무지 없음". */
  public static String workSubtitle(int workplaceCount, boolean hasSalaried) {
    if (workplaceCount <= 0) return "근무지 없음";
    return workplaceCount + "곳 · " + (hasSalaried ? "정직원 포함" : "시급제");
  }

  /** 스캔·OCR 묶음 요약: "온디바이스 · Gemini OFF" / "온디바이스 · Gemini ON". */
  public static String scanSubtitle(boolean geminiKeySaved) {
    return geminiKeySaved ? "온디바이스 · Gemini ON" : "온디바이스 · Gemini OFF";
  }

  /** 화면·테마 묶음 요약: "자동 · 한국어" / "다크 · 한국어" / "라이트 · 한국어". */
  public static String displaySubtitle(String themeMode) {
    String m = ThemeMode.normalize(themeMode);
    String theme = ThemeMode.SYSTEM.equals(m) ? "자동" : (ThemeMode.LIGHT.equals(m) ? "라이트" : "다크");
    return theme + " · 한국어";
  }

  /** 백업 묶음 요약: 저장 시각이 있으면 "최근 백업 M/d", 없거나 깨졌으면 "최근 백업 없음". */
  public static String backupSubtitle(String rawStamp) {
    return backupSubtitle(rawStamp, ZoneId.systemDefault());
  }

  /** 테스트용 — 시간대를 지정해 "최근 백업 M/d"를 만든다. */
  public static String backupSubtitle(String rawStamp, ZoneId zone) {
    BackupStamp stamp = BackupStamp.parse(rawStamp);
    if (stamp == null) return "최근 백업 없음";
    LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(stamp.atMs),
        zone == null ? ZoneId.systemDefault() : zone);
    return "최근 백업 " + t.getMonthValue() + "/" + t.getDayOfMonth();
  }

  /**
   * 업데이트·앱 정보 묶음 요약: 현재가 최신이면 "v0.2.7 · 최신", 확인 전이면 "v0.2.7 · 확인 전",
   * 새 버전이 있으면 "v0.2.7 · 새 버전 v0.2.8".
   * v0.2.8: 단순 문자열 비교 대신 버전 비교를 써서, 직접 설치한 새 버전이 캐시된 옛 버전보다
   * 높거나 프리릴리스(0.2.8-beta)만 있을 때 "새 버전"으로 잘못 안내하지 않는다.
   */
  public static String updateSubtitle(String currentVersion, String latestVersion) {
    String cur = cleanVersion(currentVersion);
    if (cur.isEmpty()) return "버전 정보 없음";
    String latest = cleanVersion(latestVersion);
    if (latest.isEmpty()) return "v" + cur + " · 확인 전";
    if (AppUpdater.isNewer(cur, latest)) return "v" + cur + " · 새 버전 v" + latest;
    return "v" + cur + " · 최신";
  }

  /**
   * v0.5.4 감사: 마지막 확인이 <b>실패</b>했을 때 묶음 요약 — 예전 성공이 남긴 latest로 "최신"이라 적지 않고
   * "v0.5.4 · 확인 실패"로 보여 준다. 버전을 읽지 못하면 "버전 정보 없음".
   */
  public static String updateFailedSubtitle(String currentVersion) {
    String cur = cleanVersion(currentVersion);
    if (cur.isEmpty()) return "버전 정보 없음";
    return "v" + cur + " · 확인 실패";
  }

  private static String cleanVersion(String raw) {
    String v = raw == null ? "" : raw.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1).trim();
    return v;
  }
}
