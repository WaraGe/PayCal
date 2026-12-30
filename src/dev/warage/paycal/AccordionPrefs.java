// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.4 — 접이식(아코디언) prefs 허용 목록과 고아·손상 키 정리 (순수 Java, Android 의존 없음).
// v0.6.0 — 도움말(ⓘ) 열림 상태 help.<key> 허용 목록(HELP_KEYS) 추가.
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * v0.5.4 (PadFont v1.3.7·PadCTS v1.3.8 교차 패치): PayCal의 접이식 위젯이 쓰는 {@code open.<key>} pref의
 * <b>허용 목록</b>과, 목록 밖에 남은 <b>고아 키</b>·값이 Boolean이 아닌 <b>손상 키</b>를 찾아 주는 규칙.
 *
 * <ul>
 *   <li>{@link #KEYS} — 지금 화면이 실제로 그리는 접이식 키. {@code Views.disclosure(...)} 7곳과 확인 기록
 *       접이식({@code update_history}) 하나를 합친 목록이다. MainActivity의 호출 지점과 테스트로 대조한다.</li>
 *   <li>{@link #isKnownKey(String)} / {@link #isKnownPref(String)} — 정확히 {@code open.<허용 키>}만 인정한다.</li>
 *   <li>v0.6.0: {@link #HELP_KEYS} / {@link #isKnownHelpKey(String)} / {@link #isKnownHelpPref(String)} —
 *       섹션 도움말(ⓘ)을 열어 둔 상태를 화면 재생성 뒤에도 기억하는 {@code help.<허용 키>}. 키는
 *       {@code MainActivity.section()}의 오버라인을 {@link #normalizeKey(String)}로 다듬은 것이다.</li>
 *   <li>{@link #staleKeys(Map)} — {@code open.*}·{@code help.*} 가운데 모르는 키와 Boolean이 아닌 값을
 *       가진 키만 골라 정렬해 돌려준다. {@code lang}·테마·업데이트 pref 등 다른 키는 절대 건드리지 않는다.</li>
 *   <li>{@link #bool(Map, String, boolean)} — {@code getAll()} 스냅샷에서 Boolean만 읽고 나머지는 기본값.</li>
 * </ul>
 */
public final class AccordionPrefs {
  private AccordionPrefs() {}

  /** v0.5.4: 열림 상태 pref 접두사 — {@code open.<key>}. */
  public static final String OPEN_PREFIX = "open.";
  /** v0.5.4: 도움말 상태 pref 접두사 — v0.6.0부터 허용 목록 {@link #HELP_KEYS}의 키만 저장한다. */
  public static final String HELP_PREFIX = "help.";

  /**
   * v0.6.0: 도움말(ⓘ) 열림 상태를 기억하는 허용 키 — {@code MainActivity.section()} 호출의 오버라인을
   * {@link #normalizeKey(String)}로 다듬은 값(25곳). 목록 밖 {@code help.*}는 고아로 지운다.
   */
  public static final String[] HELP_KEYS = {
    "summary",
    "breakdown",
    "by_workplace",
    "weekly_allowance",
    "weekly_40h_52h",
    "payslip",
    "deposit_history",
    "leave",
    "adjustments",
    "extras",
    "period_totals",
    "schedule_share",
    "search",
    "scan",
    "workplaces",
    "templates",
    "quick_clock",
    "ocr",
    "theme",
    "liquid_glass",
    "icon",
    "language",
    "export_backup",
    "update",
    "about"
  };

  /** v0.5.4: 접이식 키 허용 목록 — Views.disclosure 호출 7곳 + 확인 기록·기록 영역·다운로드 기록 접이식 3곳. */
  public static final String[] KEYS = {
    "weekly_pay",
    "tax_compare",
    "deposit_history",
    "pay_extras",
    "split_period_totals",
    "period_totals_workplaces",
    "year_summary_detail",
    "update_history",
    "update_records",
    // v0.6.7 (PadCTS v1.3.22 패리티): 다운로드 기록 10건 접힘(최신 5건 + [자세히 보기]) 펼침 상태.
    "update_dl_history"
  };

  /** v0.5.4: {@code key}가 허용 목록에 정확히 있는지(대소문자·공백 구분). */
  public static boolean isKnownKey(String key) {
    if (key == null) return false;
    for (String k : KEYS) if (k.equals(key)) return true;
    return false;
  }

  /**
   * v0.6.0: 오버라인 같은 사람이 읽는 키를 {@code help.*}에 쓸 소문자·밑줄 키로 다듬는다.
   * 영숫자만 남기고 나머지 묶음은 밑줄 하나로 접는다({@code "BY WORKPLACE"} → {@code "by_workplace"},
   * {@code "WEEKLY 40H · 52H"} → {@code "weekly_40h_52h"}). null·빈 값이면 빈 문자열.
   */
  public static String normalizeKey(String raw) {
    if (raw == null) return "";
    String s = raw.trim().toLowerCase(Locale.ROOT);
    StringBuilder sb = new StringBuilder(s.length());
    boolean pendingUnderscore = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
        if (pendingUnderscore && sb.length() > 0) sb.append('_');
        pendingUnderscore = false;
        sb.append(c);
      } else {
        pendingUnderscore = true;
      }
    }
    return sb.toString();
  }

  /** v0.6.0: {@code key}가 도움말 허용 목록({@link #HELP_KEYS})에 정확히 있는지. */
  public static boolean isKnownHelpKey(String key) {
    if (key == null) return false;
    for (String k : HELP_KEYS) if (k.equals(key)) return true;
    return false;
  }

  /** v0.6.0: 도움말 키의 pref 이름 — {@code help.<정규화 키>}. 빈 키면 빈 문자열. */
  public static String helpPref(String key) {
    String k = normalizeKey(key);
    return k.isEmpty() ? "" : HELP_PREFIX + k;
  }

  /** v0.6.0: {@code pref}가 {@code help.<허용 키>}인지. 허용 목록 밖·다른 접두사는 false. */
  public static boolean isKnownHelpPref(String pref) {
    if (pref == null || !pref.startsWith(HELP_PREFIX)) return false;
    return isKnownHelpKey(pref.substring(HELP_PREFIX.length()));
  }

  /** v0.5.4: {@code pref}가 {@code open.<허용 키>}인지. {@code help.*}·다른 접두사는 false. */
  public static boolean isKnownPref(String pref) {
    if (pref == null || !pref.startsWith(OPEN_PREFIX)) return false;
    return isKnownKey(pref.substring(OPEN_PREFIX.length()));
  }

  /** v0.5.4: 접이식 키의 pref 이름 — {@code open.<key>}. null·빈 값이면 빈 문자열. */
  public static String openPref(String key) {
    if (key == null || key.trim().isEmpty()) return "";
    return OPEN_PREFIX + key;
  }

  /**
   * v0.5.4: 정리할 고아·손상 접이식 pref 키를 정렬해 돌려준다.
   *
   * <ul>
   *   <li>{@code open.*} — 허용 목록 밖 키(고아)이거나 값이 Boolean이 아닌 키(손상).</li>
   *   <li>{@code help.*} — v0.6.0부터 {@link #HELP_KEYS} 밖 키(고아)이거나 값이 Boolean이 아닌 키(손상)만.</li>
   *   <li>그 밖의 키(lang·theme·update_* 등)는 절대 넣지 않는다.</li>
   * </ul>
   */
  public static List<String> staleKeys(Map<?, ?> all) {
    if (all == null || all.isEmpty()) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (Map.Entry<?, ?> e : all.entrySet()) {
      Object rawKey = e.getKey();
      if (!(rawKey instanceof String)) continue;
      String key = (String) rawKey;
      if (key.startsWith(HELP_PREFIX)) {
        if (!isKnownHelpPref(key) || !(e.getValue() instanceof Boolean)) out.add(key);
        continue;
      }
      if (key.startsWith(OPEN_PREFIX)) {
        if (!isKnownPref(key) || !(e.getValue() instanceof Boolean)) out.add(key);
      }
    }
    Collections.sort(out);
    return out;
  }

  /** v0.5.4: {@code getAll()} 스냅샷에서 Boolean 값만 읽는다 — 타입이 다르거나 없으면 {@code fallback}. */
  public static boolean bool(Map<?, ?> all, String pref, boolean fallback) {
    if (all == null || pref == null) return fallback;
    Object v = all.get(pref);
    return v instanceof Boolean ? (Boolean) v : fallback;
  }

  // ---- v0.6.1: 도움말 모두 접기/초기화

  /**
   * v0.6.1: 지금 열어 둔 도움말({@code help.<허용 키>} = Boolean.TRUE)의 pref 이름을
   * {@link #HELP_KEYS} 순서로 돌려준다. 허용 목록 밖 키·Boolean 아닌 손상 값·false는 넣지 않는다.
   */
  public static List<String> openHelpKeys(Map<?, ?> all) {
    if (all == null || all.isEmpty()) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (String k : HELP_KEYS) {
      String pref = HELP_PREFIX + k;
      Object v = all.get(pref);
      if (v instanceof Boolean && (Boolean) v) out.add(pref);
    }
    return out;
  }

  /** v0.6.1: 지금 열어 둔 도움말 개수({@link #openHelpKeys(Map)}의 크기). */
  public static int countOpenHelp(Map<?, ?> all) {
    return openHelpKeys(all).size();
  }

  /**
   * v0.6.1: [도움말 모두 접기]가 지울 키 — 남아 있는 모든 {@code help.*} 키(열림·닫힘·손상 값 포함)와
   * {@link #staleKeys(Map)}의 고아·손상 {@code open.*} 키. 정렬해 돌려준다. {@code open.<허용 키>}·
   * lang·theme·update pref처럼 다른 키는 절대 넣지 않는다. null·빈 맵은 빈 목록.
   */
  public static List<String> helpResetKeys(Map<?, ?> all) {
    if (all == null || all.isEmpty()) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (Map.Entry<?, ?> e : all.entrySet()) {
      Object rawKey = e.getKey();
      if (!(rawKey instanceof String)) continue;
      String key = (String) rawKey;
      if (key.startsWith(HELP_PREFIX) && !out.contains(key)) out.add(key);
    }
    for (String stale : staleKeys(all)) {
      if (!out.contains(stale)) out.add(stale);
    }
    Collections.sort(out);
    return out;
  }
}
