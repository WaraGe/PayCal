// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.4 — 접이식(아코디언) prefs 허용 목록과 고아·손상 키 정리 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * v0.5.4 (PadFont v1.3.7·PadCTS v1.3.8 교차 패치): PayCal의 접이식 위젯이 쓰는 {@code open.<key>} pref의
 * <b>허용 목록</b>과, 목록 밖에 남은 <b>고아 키</b>·값이 Boolean이 아닌 <b>손상 키</b>를 찾아 주는 규칙.
 *
 * <ul>
 *   <li>{@link #KEYS} — 지금 화면이 실제로 그리는 접이식 키. {@code Views.disclosure(...)} 7곳과 확인 기록
 *       접이식({@code update_history}) 하나를 합친 목록이다. MainActivity의 호출 지점과 테스트로 대조한다.</li>
 *   <li>{@link #isKnownKey(String)} / {@link #isKnownPref(String)} — 정확히 {@code open.<허용 키>}만 인정한다.
 *       {@code help.*}는 PayCal이 저장하지 않으므로(도움말 「?」는 화면 상태만 바꾼다) 언제나 고아다.</li>
 *   <li>{@link #staleKeys(Map)} — {@code open.*}·{@code help.*} 가운데 모르는 키와 Boolean이 아닌 값을
 *       가진 키만 골라 정렬해 돌려준다. {@code lang}·테마·업데이트 pref 등 다른 키는 절대 건드리지 않는다.</li>
 *   <li>{@link #bool(Map, String, boolean)} — {@code getAll()} 스냅샷에서 Boolean만 읽고 나머지는 기본값.</li>
 * </ul>
 */
public final class AccordionPrefs {
  private AccordionPrefs() {}

  /** v0.5.4: 열림 상태 pref 접두사 — {@code open.<key>}. */
  public static final String OPEN_PREFIX = "open.";
  /** v0.5.4: 도움말 상태 pref 접두사 — PayCal은 저장하지 않으므로 남아 있으면 고아다. */
  public static final String HELP_PREFIX = "help.";

  /** v0.5.4: 접이식 키 허용 목록 — Views.disclosure 호출 7곳 + 확인 기록 접이식 1곳. */
  public static final String[] KEYS = {
    "weekly_pay",
    "tax_compare",
    "deposit_history",
    "pay_extras",
    "split_period_totals",
    "period_totals_workplaces",
    "year_summary_detail",
    "update_history"
  };

  /** v0.5.4: {@code key}가 허용 목록에 정확히 있는지(대소문자·공백 구분). */
  public static boolean isKnownKey(String key) {
    if (key == null) return false;
    for (String k : KEYS) if (k.equals(key)) return true;
    return false;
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
   *   <li>{@code help.*} — PayCal이 쓰지 않는 접두사라 모두 고아.</li>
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
        out.add(key);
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
}
