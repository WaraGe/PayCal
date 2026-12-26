// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.6 — OCR 실패 안내 문구 공통 규칙 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * v0.1.6: 기기 안 OCR·Gemini API OCR이 실패했을 때 보여 줄 문장을 한곳에서 만든다.
 * 두 경로가 서로 다른 말투(예: Gemini만 짧은 "글자를 찾지 못했습니다")를 쓰지 않도록
 * {@link OcrSpec}의 공통 문구 상수를 사용한다.
 */
public final class OcrMessages {
  private OcrMessages() {}

  /** 예외를 사용자 안내 문장으로 바꾼다. null·메모리 부족·사유 없는 예외도 빠지지 않는다. */
  public static String describe(Throwable t) {
    if (t == null) return OcrSpec.DEFAULT_FAILURE_MESSAGE;
    if (t instanceof OutOfMemoryError) return OcrSpec.OOM_MESSAGE;
    String msg = t.getMessage();
    if (msg == null || msg.trim().isEmpty()) msg = t.getClass().getSimpleName();
    return OcrSpec.DEFAULT_FAILURE_MESSAGE + ": " + msg;
  }

  /** OCR 엔진을 쓸 수 없을 때(OcrUnavailableException)의 안내. 사유가 비면 기본 실패 문구. */
  public static String unavailable(String message) {
    return message == null || message.trim().isEmpty() ? OcrSpec.DEFAULT_FAILURE_MESSAGE : message;
  }
}
