// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 기기 기본 글자 추출/공유로 들어온 텍스트 감지 (순수 Java).
package dev.warage.paycal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 앱에 OCR 엔진을 넣지 않고, 기기 기본 글자 추출(갤럭시 텍스트 추출·Google 렌즈·아이폰 라이브
 * 텍스트·ColorOS 스마트 텍스트 등)로 복사하거나 공유한 문서 글자를 감지해 파서로 넘긴다.
 */
public final class ScanIntake {
  private ScanIntake() {}

  /**
   * v0.1.8: 사진 스트림이 0바이트만 64번 넘게 돌려주며 멈췄을 때의 안내. 백업 복원
   * ({@link BackupValidator#STALLED_MESSAGE})과 같은 문장을 써서 두 경로의 안내가 어긋나지 않는다.
   */
  public static final String STALLED_MESSAGE = BackupValidator.STALLED_MESSAGE;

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

  /**
   * v0.1.5: 사진 스트림(갤러리·카메라 문서 제공자)을 최대 {@code maxBytes}까지 읽어 바이트로 돌려준다.
   * 스트림은 닫지 않는다(호출자의 try-with-resources가 닫는다).
   *
   * <p>문서 제공자가 {@code read()}에서 0바이트를 돌려주는 경우를 방어한다: 일시적인 0바이트는
   * EOF로 오인하지 않고 이어 읽고(예전 {@code while (read > 0)} 루프는 사진을 0바이트로 잘라
   * "사진이 비어 있습니다"로 안내했습니다), 64번 넘게 0바이트만 돌려주는 깨진 스트림은 무한히
   * 맴돌지 않고 IOException으로 끝낸다. 상한을 넘으면 "사진 파일이 너무 큽니다"로 거절한다.
   */
  public static byte[] readLimited(InputStream in, int maxBytes) throws IOException {
    if (in == null) throw new IOException("사진을 열 수 없습니다");
    if (maxBytes <= 0) throw new IOException("사진 파일이 너무 큽니다");
    ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(64 * 1024, maxBytes));
    byte[] buf = new byte[16 * 1024];
    int zeroReads = 0;
    int n;
    while ((n = in.read(buf)) != -1) {
      if (n == 0) {
        if (++zeroReads > 64) {
          throw new IOException(STALLED_MESSAGE);
        }
        continue;
      }
      zeroReads = 0;
      if ((long) out.size() + (long) n > (long) maxBytes) {
        throw new IOException("사진 파일이 너무 큽니다");
      }
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }
}
