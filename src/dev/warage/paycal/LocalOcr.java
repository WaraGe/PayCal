// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.1 — 온디바이스 Tesseract OCR (Tesseract4Android 4.9.0, 한글+영문).
package dev.warage.paycal;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * v0.1.1 온디바이스 OCR: APK assets에 함께 넣은 Tesseract4Android 4.9.0(네이티브 libtesseract·
 * libleptonica·libjpeg·libpngx)과 {@code tessdata_fast}의 {@code kor}·{@code eng} 모델로 사진 속
 * 글자를 기기 안에서 읽는다. 네트워크를 쓰지 않으며 사진이 기기를 떠나지 않는다.
 *
 * <p>언어 데이터는 첫 사용 때 assets/tessdata/*.traineddata를 앱 전용 저장소(filesDir/ocr/tessdata/)로
 * 복사한다(이미 같은 크기로 있으면 다시 복사하지 않음).
 */
public final class LocalOcr {
  private LocalOcr() {}

  /** 이 기기에서 온디바이스 OCR을 쓸 수 없을 때(네이티브 라이브러리 없음 등). */
  public static final class OcrUnavailableException extends Exception {
    public OcrUnavailableException(String message, Throwable cause) {
      super(message, cause);
    }
  }

  private static final Object DATA_LOCK = new Object();

  /**
   * assets/tessdata/{kor,eng}.traineddata를 filesDir/ocr/tessdata/로 준비하고 Tesseract에 넘길
   * 데이터 경로(filesDir/ocr)를 돌려준다.
   */
  static File ensureTessdata(Context context) throws IOException {
    Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    synchronized (DATA_LOCK) {
      File dataDir = new File(app.getFilesDir(), OcrSpec.DATA_SUBDIR);
      File td = new File(dataDir, OcrSpec.ASSET_DIR);
      if (!td.isDirectory() && !td.mkdirs()) {
        throw new IOException("OCR 언어 데이터 폴더를 만들지 못했습니다");
      }
      for (String name : OcrSpec.TRAINEDDATA) {
        long expected = OcrSpec.traineddataBytes(name);
        String expectedSha = OcrSpec.traineddataSha256(name);
        File out = new File(td, name);
        // v0.1.3: 크기만 아니라 SHA-256까지 맞아야 재사용한다 — 크기는 같고 내용이 깨진 파일은 다시 복사해 복구한다.
        if (out.isFile() && out.length() == expected && expectedSha.equalsIgnoreCase(sha256Hex(out))) continue;
        File tmp = new File(td, name + ".part");
        if (tmp.exists()) tmp.delete();
        InputStream in = null;
        OutputStream os = null;
        try {
          in = app.getAssets().open(OcrSpec.ASSET_DIR + "/" + name);
          os = new FileOutputStream(tmp);
          byte[] buf = new byte[16384];
          int n;
          int zeroReads = 0;
          long total = 0;
          while ((n = in.read(buf)) != -1) {
            if (n == 0) {
              // v0.1.5: 0바이트 read()를 EOF로 오인해 잘린 tessdata를 저장하거나 무한히 맴돌지 않는다.
              if (++zeroReads > 64) throw new IOException("OCR 언어 데이터를 읽지 못했습니다: " + name);
              continue;
            }
            zeroReads = 0;
            total += n;
            if (total > expected) throw new IOException("OCR 언어 데이터 크기가 예상과 다릅니다: " + name);
            os.write(buf, 0, n);
          }
          os.flush();
        } catch (IOException e) {
          if (tmp.exists()) tmp.delete();
          throw new IOException("OCR 언어 데이터(" + name + ")를 준비하지 못했습니다: " + e.getMessage(), e);
        } finally {
          if (in != null) try { in.close(); } catch (IOException ignored) {}
          if (os != null) try { os.close(); } catch (IOException ignored) {}
        }
        if (tmp.length() != expected) {
          tmp.delete();
          throw new IOException("OCR 언어 데이터(" + name + ")가 손상되었습니다");
        }
        // v0.1.3: 복사한 tmp의 해시도 확인한다(다른 길이/Ctrl 글자만 다른 사본을 거부).
        if (!expectedSha.isEmpty() && !expectedSha.equalsIgnoreCase(sha256Hex(tmp))) {
          tmp.delete();
          throw new IOException("OCR 언어 데이터(" + name + ")가 손상되었습니다 (SHA-256 불일치)");
        }
        if (out.exists() && !out.delete()) {
          tmp.delete();
          throw new IOException("예전 OCR 언어 데이터를 바꾸지 못했습니다: " + name);
        }
        if (!tmp.renameTo(out)) {
          tmp.delete();
          throw new IOException("OCR 언어 데이터를 저장하지 못했습니다: " + name);
        }
      }
      return dataDir;
    }
  }

  /** v0.1.3: 파일의 SHA-256을 소문자 hex로 돌려준다(읽지 못하면 빈 문자열). */
  static String sha256Hex(File f) {
    if (f == null || !f.isFile()) return "";
    InputStream in = null;
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      // v0.1.7: 검사 뒤 열기 사이 링크 치환(TOCTOU)을 막는다 — NOFOLLOW_LINKS로 연다.
      in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
      byte[] buf = new byte[65536];
      int n;
      int zeroReads = 0;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          if (++zeroReads > 64) return "";
          continue;
        }
        zeroReads = 0;
        md.update(buf, 0, n);
      }
      byte[] d = md.digest();
      StringBuilder sb = new StringBuilder(d.length * 2);
      for (byte b : d) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (IOException | NoSuchAlgorithmException | RuntimeException e) {
      return "";
    } finally {
      if (in != null) try { in.close(); } catch (IOException ignored) {}
    }
  }

  /** 사진을 Tesseract에 넣을 크기·형식(ARGB_8888)으로 맞춘다. 원본을 바꾸지 않는다. */
  static Bitmap prepare(Bitmap source) {
    if (source == null) return null;
    float scale = OcrSpec.ocrScale(source.getWidth(), source.getHeight());
    Bitmap argb;
    try {
      argb = source.getConfig() == Bitmap.Config.ARGB_8888
          ? source : source.copy(Bitmap.Config.ARGB_8888, false);
    } catch (OutOfMemoryError oom) {
      // v0.1.6: ARGB_8888 사본을 만들 메모리가 없으면 원본 그대로 진행한다(앱을 죽이지 않는다).
      return source;
    }
    if (argb == null) argb = source;
    if (scale != 1f) {
      int w = Math.max(1, Math.round(source.getWidth() * scale));
      int h = Math.max(1, Math.round(source.getHeight() * scale));
      Bitmap scaled;
      try {
        scaled = Bitmap.createScaledBitmap(argb, w, h, true);
      } catch (OutOfMemoryError oom) {
        // v0.1.6: 확대·축소 비트맵을 만들지 못하면 중간 사본을 정리하고 원본으로 계속한다.
        if (argb != source && !argb.isRecycled()) argb.recycle();
        return source;
      }
      if (argb != source && argb != scaled && !argb.isRecycled()) argb.recycle();
      if (scaled != null) return scaled;
    }
    return argb;
  }

  /**
   * 사진에서 글자를 읽는다. 반드시 백그라운드 스레드에서 호출한다.
   *
   * @return 정리된 글자(빈 문자열일 수 있음)
   */
  public static String recognize(Context context, Bitmap source) throws Exception {
    if (source == null || source.isRecycled()) throw new IOException("사진이 없습니다");
    Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    File dataDir = ensureTessdata(app);
    Bitmap prepared = null;
    TessBaseAPI api = null;
    try {
      prepared = prepare(source);
      try {
        api = new TessBaseAPI();
      } catch (UnsatisfiedLinkError e) {
        throw new OcrUnavailableException(unsupportedAbiMessage(), e);
      }
      boolean inited;
      try {
        inited = api.init(dataDir.getAbsolutePath(), OcrSpec.LANG, TessBaseAPI.OEM_LSTM_ONLY);
      } catch (UnsatisfiedLinkError e) {
        throw new OcrUnavailableException(unsupportedAbiMessage(), e);
      }
      if (!inited) {
        throw new IOException("OCR 엔진을 초기화하지 못했습니다 (언어 " + OcrSpec.LANG + ")");
      }
      api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);
      api.setImage(prepared);
      String text = api.getUTF8Text();
      return OcrSpec.sanitizeOcrText(text);
    } finally {
      if (api != null) {
        try {
          api.recycle();
        } catch (Throwable ignored) {
          // v0.1.6: recycle 실패(네이티브 미탑재 등)가 원래 예외(OcrUnavailableException 등)를 가리지 않게 한다.
        }
      }
      if (prepared != null && prepared != source && !prepared.isRecycled()) {
        try {
          prepared.recycle();
        } catch (RuntimeException ignored) {
        }
      }
    }
  }

  /** Gemini API 모드로 보낼 JPEG 바이트. */
  public static byte[] encodeJpeg(Bitmap source, int quality) {
    if (source == null || source.isRecycled()) return null;
    Bitmap prepared = prepare(source);
    if (prepared == null) return null;
    try {
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      int q = Math.max(40, Math.min(95, quality));
      if (!prepared.compress(Bitmap.CompressFormat.JPEG, q, bos)) return null;
      return bos.toByteArray();
    } finally {
      if (prepared != source && !prepared.isRecycled()) {
        try {
          prepared.recycle();
        } catch (RuntimeException ignored) {
        }
      }
    }
  }

  /** 온디바이스 OCR 실패를 사용자에게 보여 줄 한국어 문장으로 바꾼다. */
  public static String describeFailure(Throwable t) {
    // v0.1.6: 공통 규칙은 OcrMessages(순수 Java)에 두어 Gemini 경로·JVM 테스트와 같은 문장을 쓴다.
    if (t instanceof OcrUnavailableException) return OcrMessages.unavailable(t.getMessage());
    return OcrMessages.describe(t);
  }

  private static String unsupportedAbiMessage() {
    String abi = "알 수 없음";
    try {
      if (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) abi = Build.SUPPORTED_ABIS[0];
    } catch (RuntimeException ignored) {
    }
    return "이 기기(" + abi + ")에는 온디바이스 OCR 라이브러리(" + OcrSpec.abiLabel()
        + ")가 없습니다. Gemini API 모드나 기기 기본 글자 추출을 이용해 주세요";
  }
}
