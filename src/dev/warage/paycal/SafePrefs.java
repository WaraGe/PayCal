// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.4 — SharedPreferences 타입 안전 읽기 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.Map;

/**
 * v0.1.4: {@code SharedPreferences}에서 값을 읽을 때 <b>저장된 타입이 다르면
 * {@code ClassCastException}으로 앱이 죽던 문제</b>를 막는 순수 Java 도우미.
 *
 * <p>Android의 {@code SharedPreferences.getInt/getLong/getString/getBoolean}은 같은 키에 다른
 * 타입의 값이 들어 있으면(이전 버전이 다른 타입으로 저장한 값·기기 백업/복원 도구가 옮긴 값·손상된
 * 환경설정 XML) 예외를 던진다. {@code getAll()}이 돌려주는 {@code Map<String, ?>}은 타입을 바꾸지
 * 않고 원래 객체를 그대로 주므로, 여기서 {@code instanceof}로 확인한 뒤 읽으면 절대 던지지 않는다.
 *
 * <ul>
 *   <li>문자열·불리언은 같은 타입만 인정하고 아니면 기본값({@code fallback}).</li>
 *   <li>정수({@code getInt})는 {@code Integer}뿐 아니라 범위 안의 {@code Long}도 받는다(예전에
 *       {@code putLong}으로 저장한 값을 읽어도 죽지 않게). 숫자가 아니면 기본값.</li>
 *   <li>긴 정수({@code getLong})는 {@code Long}뿐 아니라 {@code Integer}도 받는다.</li>
 * </ul>
 *
 * <p>모든 메서드는 {@code all}이 null이거나 키가 없어도 기본값을 돌려주며 예외를 던지지 않는다.
 */
public final class SafePrefs {
  private SafePrefs() {}

  /** 저장된 문자열. 타입이 문자열이 아니면 {@code fallback}. */
  public static String getString(Map<String, ?> all, String key, String fallback) {
    if (all == null || key == null) return fallback;
    Object v = all.get(key);
    return v instanceof String ? (String) v : fallback;
  }

  /** 저장된 불리언. 타입이 불리언이 아니면 {@code fallback}. */
  public static boolean getBoolean(Map<String, ?> all, String key, boolean fallback) {
    if (all == null || key == null) return fallback;
    Object v = all.get(key);
    return v instanceof Boolean ? ((Boolean) v).booleanValue() : fallback;
  }

  /**
   * 저장된 정수. {@code Integer}이거나 int 범위 안의 {@code Long}이면 그 값, 그 밖에는 {@code fallback}.
   */
  public static int getInt(Map<String, ?> all, String key, int fallback) {
    if (all == null || key == null) return fallback;
    Object v = all.get(key);
    if (v instanceof Integer) return ((Integer) v).intValue();
    if (v instanceof Long) {
      long l = ((Long) v).longValue();
      if (l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) return (int) l;
    }
    return fallback;
  }

  /** 저장된 긴 정수. {@code Long}이거나 {@code Integer}이면 그 값, 그 밖에는 {@code fallback}. */
  public static long getLong(Map<String, ?> all, String key, long fallback) {
    if (all == null || key == null) return fallback;
    Object v = all.get(key);
    if (v instanceof Long) return ((Long) v).longValue();
    if (v instanceof Integer) return ((Integer) v).longValue();
    return fallback;
  }
}
