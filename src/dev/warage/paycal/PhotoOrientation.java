// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.3 — 사진 EXIF 방향(Orientation 1~8)을 회전·반전 규칙으로 바꾸는 순수 Java 규칙.
package dev.warage.paycal;

/**
 * v0.1.3: 카메라·갤러리 사진의 EXIF {@code Orientation} 태그(1~8)를 비트맵 회전·반전에 쓸 값으로
 * 바꾸는 순수 Java 규칙(Android 의존 없음).
 *
 * <p>세로로 찍은 급여명세서 사진이 픽셀은 가로인데 EXIF 태그로만 세로를 표시하는 경우가 많다.
 * {@code BitmapFactory}는 EXIF를 적용하지 않으므로 그대로 OCR에 넣으면 명세표가 90도 누워 인식률이
 * 크게 떨어진다. 이 클래스가 태그별 회전 각도(시계 방향)·반전 여부·가로세로 바뀜 여부를 알려 주고,
 * {@code MainActivity}가 {@code android.graphics.Matrix}로 픽셀에 반영한다.
 *
 * <table>
 *   <tr><th>EXIF</th><th>의미</th><th>회전(시계)</th><th>회전 뒤 좌우 반전</th></tr>
 *   <tr><td>1</td><td>정상</td><td>0</td><td>아니오</td></tr>
 *   <tr><td>2</td><td>좌우 반전</td><td>0</td><td>예</td></tr>
 *   <tr><td>3</td><td>180도 회전</td><td>180</td><td>아니오</td></tr>
 *   <tr><td>4</td><td>상하 반전</td><td>180</td><td>예</td></tr>
 *   <tr><td>5</td><td>전치(대각선 반전)</td><td>90</td><td>예</td></tr>
 *   <tr><td>6</td><td>시계 90도 회전</td><td>90</td><td>아니오</td></tr>
 *   <tr><td>7</td><td>역전치(대각선 반전)</td><td>270</td><td>예</td></tr>
 *   <tr><td>8</td><td>시계 270도(반시계 90도) 회전</td><td>270</td><td>아니오</td></tr>
 * </table>
 */
public final class PhotoOrientation {
  private PhotoOrientation() {}

  /** EXIF Orientation 1(정상). */
  public static final int NORMAL = 1;

  /** 0이나 9 이상 등 알 수 없는 값은 1(정상)로 본다. */
  public static int normalize(int exifOrientation) {
    return exifOrientation >= 1 && exifOrientation <= 8 ? exifOrientation : NORMAL;
  }

  /** 시계 방향 회전 각도(0, 90, 180, 270). */
  public static int rotationDegrees(int exifOrientation) {
    switch (normalize(exifOrientation)) {
      case 3:
      case 4:
        return 180;
      case 5:
      case 6:
        return 90;
      case 7:
      case 8:
        return 270;
      default:
        return 0;
    }
  }

  /** 회전한 뒤 좌우로 한 번 더 뒤집는지(2·4·5·7). 4는 180도 회전 뒤 좌우 반전 = 상하 반전. */
  public static boolean mirrorAfterRotation(int exifOrientation) {
    switch (normalize(exifOrientation)) {
      case 2:
      case 4:
      case 5:
      case 7:
        return true;
      default:
        return false;
    }
  }

  /** 회전 결과 가로·세로가 바뀌는지(5·6·7·8). */
  public static boolean swapsAxes(int exifOrientation) {
    int o = normalize(exifOrientation);
    return o >= 5 && o <= 8;
  }

  /** 픽셀을 돌려야 하는지(정상 1이 아니면 참). */
  public static boolean needsTransform(int exifOrientation) {
    return normalize(exifOrientation) != NORMAL;
  }

  /** 방향을 반영한 세로 자세의 너비(px). 회전으로 가로세로가 바뀌면 원래 높이를 돌려준다. */
  public static int uprightWidth(int exifOrientation, int width, int height) {
    return swapsAxes(exifOrientation) ? height : width;
  }

  /** 방향을 반영한 세로 자세의 높이(px). */
  public static int uprightHeight(int exifOrientation, int width, int height) {
    return swapsAxes(exifOrientation) ? width : height;
  }
}
