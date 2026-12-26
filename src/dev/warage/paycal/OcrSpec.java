// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.1 — 사진 글자 읽기(OCR) 사양·순수 계산 (Android 의존 없음).
package dev.warage.paycal;

/**
 * v0.1.1 PayCal OCR 사양을 한곳에서 관리한다.
 *
 * <p>온디바이스 OCR은 <b>Tesseract4Android 4.9.0</b>(Tesseract 5.5.1 · Leptonica 1.85.0)의
 * JNI 라이브러리와 공식 {@code tesseract-ocr/tessdata_fast}의 {@code kor}·{@code eng} 모델을
 * APK에 함께 넣어 오프라인으로 동작한다. 이 클래스의 파일 이름·크기·SHA-256·ABI 목록은
 * JVM 테스트가 실제 저장소 파일({@code assets/tessdata/*}, {@code libs/tesseract4android/*})과
 * 대조한다.
 */
public final class OcrSpec {
  private OcrSpec() {}

  /** Tesseract4Android JitPack 릴리스 버전. */
  public static final String T4A_VERSION = "4.9.0";
  /** Tesseract4Android 4.9.0에 들어 있는 Tesseract 코어 버전. */
  public static final String TESSERACT_VERSION = "5.5.1";
  public static final String LEPTONICA_VERSION = "1.85.0";
  public static final String ENGINE_LABEL = "Tesseract4Android " + T4A_VERSION + " (Tesseract " + TESSERACT_VERSION + " · Leptonica " + LEPTONICA_VERSION + ")";

  /** Tesseract 언어 문자열: 한국어 + 영문. */
  public static final String LANG = "kor+eng";

  /**
   * 선택형 Gemini API 키 전용 SharedPreferences 파일 이름과 키. 본 데이터 저장소({@code paycal})와
   * 분리되어 있으며 백업 JSON·앱 정보·업데이트·진단 어디에도 넣지 않는다.
   */
  public static final String SECRET_PREFS = "paycal_secret";
  public static final String KEY_GEMINI = "gemini_api_key";

  /** APK assets 안의 tessdata 폴더 이름. */
  public static final String ASSET_DIR = "tessdata";
  /** 기기 filesDir 아래 Tesseract 데이터 폴더. (filesDir/ocr/tessdata/*.traineddata) */
  public static final String DATA_SUBDIR = "ocr";

  /** 번들하는 traineddata 파일 이름(assets/tessdata/). */
  public static final String[] TRAINEDDATA = {"kor.traineddata", "eng.traineddata"};
  /** 공식 tessdata_fast 파일 크기(바이트). */
  public static final long[] TRAINEDDATA_BYTES = {1677415L, 4113088L};
  /** 공식 tesseract-ocr/tessdata_fast(main) SHA-256. */
  public static final String[] TRAINEDDATA_SHA256 = {
      "6b85e11d9bbf07863b97b3523b1b112844c43e713df8b66418a081fd1060b3b2",
      "7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2"
  };

  /** APK에 넣는 JNI ABI. x86/x86_64는 넣지 않는다. */
  public static final String[] ABIS = {"arm64-v8a", "armeabi-v7a"};
  /** 저장소에 보관하는 Tesseract4Android classes.jar (AAR의 classes.jar, SHA-256 동일). */
  public static final String CLASSES_JAR = "libs/tesseract4android/classes.jar";
  public static final String CLASSES_JAR_SHA256 = "5466930812c64924a3bbe02dcc7dbfa4c4ba19eed86dd2ae5ec2a666301ad1a1";
  /** 원본 AAR(JitPack cz.adaptech.tesseract4android:tesseract4android:4.9.0) SHA-256. */
  public static final String T4A_AAR_SHA256 = "bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a";
  /** 각 ABI 폴더에 넣는 네이티브 라이브러리 이름. */
  public static final String[] NATIVE_LIBS = {"libjpeg.so", "libleptonica.so", "libpngx.so", "libtesseract.so"};

  /** DocumentParser.MAX_TEXT_CHARS와 같은 상한(앞 100,000자). */
  public static final int MAX_OCR_TEXT_CHARS = 100000;

  /**
   * v0.1.6: OCR이 사진에서 글자를 찾지 못했을 때의 공통 안내. 기기 안 OCR·Gemini API 두 경로가
   * 같은 문장을 보여 주도록 한곳에 둔다(예전에는 Gemini 쪽만 짧은 문장으로 달랐다).
   */
  public static final String EMPTY_TEXT_MESSAGE =
      "사진에서 글자를 찾지 못했습니다. 글자가 선명하게 보이는 사진으로 다시 시도하거나 기기 기본 글자 추출을 이용해 주세요";

  /** v0.1.6: OCR·사진 처리 중 메모리가 부족할 때(OutOfMemoryError)의 공통 안내. */
  public static final String OOM_MESSAGE = "사진이 너무 커서 메모리가 부족합니다. 사진을 조금 작게 다시 찍어 보세요";

  /** v0.1.6: OCR 실패 사유를 알 수 없을 때의 기본 안내. */
  public static final String DEFAULT_FAILURE_MESSAGE = "사진에서 글자를 읽지 못했습니다";

  /** OCR 전처리 목표: 가장 긴 변 상한(px)·짧은 변이 이보다 작으면 2배 확대. */
  public static final int OCR_MAX_SIDE = 3000;
  public static final int OCR_MIN_SIDE = 700;

  public static int traineddataBytes(String name) {
    for (int i = 0; i < TRAINEDDATA.length; i++) {
      if (TRAINEDDATA[i].equals(name)) return (int) TRAINEDDATA_BYTES[i];
    }
    return -1;
  }

  /**
   * v0.1.3: 번들 traineddata의 공식 SHA-256(소문자 hex). 이름이 목록에 없으면 빈 문자열.
   * 기기에 복사한 언어 데이터가 크기는 같아도 내용이 손상됐는지 확인하고 다시 복사할 때 쓴다.
   */
  public static String traineddataSha256(String name) {
    for (int i = 0; i < TRAINEDDATA.length; i++) {
      if (TRAINEDDATA[i].equals(name)) return TRAINEDDATA_SHA256[i];
    }
    return "";
  }

  public static boolean isTraineddata(String name) {
    return traineddataBytes(name) >= 0;
  }

  /**
   * 사진 해상도를 Tesseract에 넣기 좋은 크기로 맞추는 배율.
   *
   * <ul>
   *   <li>가장 긴 변이 3000px을 넘으면 3000px로 줄인다(메모리·속도 보호).</li>
   *   <li>짧은 변이 700px보다 작으면 원래의 2배까지 확대한다(작은 글씨 인식 보조, 최대 3000px).</li>
   *   <li>그 밖에는 1.0(원본 크기).</li>
   * </ul>
   */
  public static float ocrScale(int width, int height) {
    if (width <= 0 || height <= 0) return 1f;
    int max = Math.max(width, height);
    int min = Math.min(width, height);
    if (max > OCR_MAX_SIDE) return (float) OCR_MAX_SIDE / (float) max;
    if (min < OCR_MIN_SIDE) {
      float s = Math.min(2f, (float) OCR_MAX_SIDE / (float) max);
      if (s > 1f) return s;
    }
    return 1f;
  }

  /**
   * OCR 결과 글자를 정리한다: CRLF/CR/폼피드 → LF, 줄 끝 공백 제거, 빈 줄 3개 이상 → 1개,
   * 앞뒤 공백 제거, 100,000자 상한(서로게이트 쌍은 자르지 않음).
   */
  public static String sanitizeOcrText(String raw) {
    if (raw == null) return "";
    String s = raw.replace("\r\n", "\n").replace('\r', '\n').replace("\f", "\n");
    StringBuilder out = new StringBuilder(Math.min(s.length(), MAX_OCR_TEXT_CHARS + 16));
    boolean pendingBlank = false;
    boolean first = true;
    int lineStart = 0;
    int n = s.length();
    while (lineStart <= n) {
      int nl = s.indexOf('\n', lineStart);
      int lineEnd = nl < 0 ? n : nl;
      int start = lineStart;
      while (start < lineEnd && (s.charAt(start) == ' ' || s.charAt(start) == '\t')) start++;
      int end = lineEnd;
      while (end > start && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\t')) end--;
      if (start == end) {
        if (!first) pendingBlank = true;
      } else {
        if (!first) out.append(pendingBlank ? "\n\n" : "\n");
        out.append(s, start, end);
        pendingBlank = false;
        first = false;
      }
      if (nl < 0) break;
      lineStart = nl + 1;
    }
    String trimmed = out.toString().trim();
    if (trimmed.length() <= MAX_OCR_TEXT_CHARS) return trimmed;
    int cut = MAX_OCR_TEXT_CHARS;
    if (cut > 0 && Character.isHighSurrogate(trimmed.charAt(cut - 1))) cut--;
    return trimmed.substring(0, cut).trim();
  }

  /** "약 5.6 MB" 같은 사람이 읽는 크기. */
  public static String formatSize(long bytes) {
    if (bytes < 1024L) return bytes + " B";
    double kb = bytes / 1024.0;
    if (kb < 1024.0) return String.format(java.util.Locale.ROOT, "%.1f KB", kb);
    return String.format(java.util.Locale.ROOT, "%.1f MB", kb / 1024.0);
  }

  /** 번들 traineddata 전체 크기(바이트). */
  public static long traineddataTotalBytes() {
    long total = 0;
    for (long b : TRAINEDDATA_BYTES) total += b;
    return total;
  }

  /** 사람이 읽는 ABI 목록: "arm64-v8a · armeabi-v7a". */
  public static String abiLabel() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < ABIS.length; i++) {
      if (i > 0) sb.append(" · ");
      sb.append(ABIS[i]);
    }
    return sb.toString();
  }
}
