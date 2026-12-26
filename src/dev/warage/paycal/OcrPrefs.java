// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.1 — 사용자 본인 Gemini API 키 전용 기기 저장소 (앱 전용 SharedPreferences).
package dev.warage.paycal;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * v0.1.1 선택형 Gemini API 키를 기기 안 <b>앱 전용</b> SharedPreferences 파일({@code paycal_secret})에만
 * 저장한다.
 *
 * <p>절대 하지 않는 일: 백업 JSON 직렬화({@link PayStore}), 복원 검증({@link BackupValidator}),
 * 앱 정보 카드({@link AppFacts}), 업데이트 확인({@link AppUpdater}/{@link UpdateCenter}), 로그·토스트·진단 문구
 * 어디에도 키 값을 넣지 않는다. 저장된 키는 화면에 다시 표시하지 않고 끝 4자리 가림 표시만 보여 준다.
 * 앱 매니페스트가 {@code android:allowBackup="false"}라 시스템 백업에도 실리지 않는다.
 */
public final class OcrPrefs {
  private OcrPrefs() {}

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(OcrSpec.SECRET_PREFS, Context.MODE_PRIVATE);
  }

  /** 저장된 Gemini API 키(형식이 꺼졌으면 null). v0.1.4: 타입이 어긋난 값도 ClassCastException 없이 null. */
  public static String loadGeminiKey(Context c) {
    try {
      String raw = SafePrefs.getString(prefs(c).getAll(), OcrSpec.KEY_GEMINI, null);
      return GeminiOcr.normalizeKey(raw);
    } catch (RuntimeException e) {
      return null;
    }
  }

  public static boolean hasGeminiKey(Context c) {
    return loadGeminiKey(c) != null;
  }

  /** 형식이 올바른 키만 저장한다(잘못된 값이면 IllegalArgumentException). */
  public static void saveGeminiKey(Context c, String key) {
    String problem = GeminiOcr.keyProblem(key);
    if (problem != null) throw new IllegalArgumentException(problem);
    // v0.1.3: 앞뒤 공백·줄바꿈·BOM·제로폭 문자를 걷어 낸 값으로 저장한다.
    prefs(c).edit().putString(OcrSpec.KEY_GEMINI, GeminiOcr.normalizeKey(key)).apply();
  }

  public static void clearGeminiKey(Context c) {
    prefs(c).edit().remove(OcrSpec.KEY_GEMINI).apply();
  }

  /** "••••abcd" — 화면 표시용. 키가 없으면 "". */
  public static String maskedGeminiKey(Context c) {
    return GeminiOcr.maskKey(loadGeminiKey(c));
  }

  /** 설정 카드 상태 한 줄. 키 전체는 절대 담지 않는다. */
  public static String keyStatusLine(Context c) {
    String key = loadGeminiKey(c);
    if (key == null) return "Gemini API 모드 꺼짐 · 저장된 키 없음";
    return "Gemini API 모드 사용 가능 · 키 저장됨 (" + GeminiOcr.maskKey(key) + ")";
  }
}
