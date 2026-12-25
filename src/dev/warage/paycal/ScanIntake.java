// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 기기 기본 글자 추출/공유로 들어온 텍스트 감지 (순수 Java).
package dev.warage.paycal;

/**
 * 앱에 OCR 엔진을 넣지 않고, 기기 기본 글자 추출(갤럭시 텍스트 추출·Google 렌즈·아이폰 라이브
 * 텍스트·ColorOS 스마트 텍스트 등)로 복사하거나 공유한 문서 글자를 감지해 파서로 넘긴다.
 */
public final class ScanIntake {
  private ScanIntake() {}

  /**
   * 클립보드 글자가 급여명세서·근로계약서로 볼 만한지: 파서가 서로 다른 항목을 2개 이상 읽으면
   * 문서 후보로 본다. 인사말 한 줄이나 한 항목만 복사한 글에는 배너를 띄우지 않는다.
   */
  public static boolean looksLikeDocument(String clipboardText) {
    if (clipboardText == null) return false;
    String text = clipboardText.trim();
    // v0.0.4: DocumentParser.MAX_TEXT_CHARS와 같은 상한 — 거대 글자는 해석하지 않고 후보에서 뺀다.
    if (text.length() < 10 || text.length() > DocumentParser.MAX_TEXT_CHARS) return false;
    DocumentParser.Parsed parsed = DocumentParser.parse(text);
    return parsed.hasAny() && parsed.filledCount() >= 2;
  }

  /**
   * 배너용 한 줄 요약: 공백을 접고 길면 자른다.
   * v0.0.5: 자를 위치가 이모지(서로게이트 쌍)의 반쪽이면 한 글자 덜덜어 깨진 글자를 만들지 않는다.
   */
  public static String snippet(String text, int maxChars) {
    if (text == null) return "";
    String one = text.replaceAll("\\s+", " ").trim();
    int max = Math.max(4, maxChars);
    if (one.length() <= max) return one;
    int cut = max - 1;
    if (cut > 0 && Character.isHighSurrogate(one.charAt(cut - 1))) cut--;
    return one.substring(0, cut).trim() + "…";
  }

  /** 배너에 보여 줄 요약(파서 결과가 있으면 핵심 값, 없으면 앞부분). */
  public static String documentSummary(String text) {
    if (text == null) return "";
    DocumentParser.Parsed p = DocumentParser.parse(text);
    String shortLine = DocumentParser.shortLine(p);
    if (!shortLine.isEmpty()) return snippet(shortLine, 90);
    return snippet(text, 90);
  }
}
