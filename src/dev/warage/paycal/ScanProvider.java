// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * App-private ContentProvider for the payslip/contract photo picker.
 *
 * <p>Not exported: it serves only one file directly inside {@code cache/scans/} — the empty
 * {@code capture.jpg} the camera app writes into through a temporary grant from
 * {@code ACTION_IMAGE_CAPTURE} ({@code FLAG_GRANT_WRITE_URI_PERMISSION}). Gallery picks use the
 * system document picker ({@code ACTION_OPEN_DOCUMENT}) which needs no permission and no provider.
 * Nothing outside {@code cache/scans/} can be read or written.
 */
public final class ScanProvider extends ContentProvider {
  public static final String AUTHORITY = "dev.warage.paycal.scan";
  public static final String CAPTURE_NAME = "capture.jpg";

  public ScanProvider() {}

  static File scansDir(Context c) {
    return new File(c.getCacheDir(), "scans");
  }

  /** content://dev.warage.paycal.scan/capture.jpg */
  static Uri captureUri(Context c) {
    return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(CAPTURE_NAME).build();
  }

  /** Creates (or truncates) the capture file and returns its uri, or null. */
  static Uri prepareCapture(Context c) {
    try {
      File dir = scansDir(c);
      if (AppUpdater.isSymlink(dir)) return null;
      if (!dir.exists() && !dir.mkdirs()) return null;
      File f = new File(dir, CAPTURE_NAME);
      if (f.exists()) f.delete();
      if (!f.createNewFile()) return null;
      return captureUri(c);
    } catch (Exception e) {
      return null;
    }
  }

  /** v0.1.5: 지난 촬영 사진 사본(cache/scans/capture.jpg)을 지운다 — 촬영 결과를 읽은 뒤·취소·종료 때 남기지 않는다. */
  static void clearCapture(Context c) {
    if (c == null) return;
    try {
      File dir = scansDir(c);
      if (AppUpdater.isSymlink(dir)) return;
      File f = new File(dir, CAPTURE_NAME);
      if (f.exists() || AppUpdater.isSymlink(f)) f.delete();
    } catch (Exception ignored) {
    }
  }

  static File resolve(Context c, Uri uri) {
    if (c == null || uri == null) return null;
    String path = uri.getPath();
    if (path == null) return null;
    while (path.startsWith("/")) path = path.substring(1);
    if (!CAPTURE_NAME.equals(path)) return null;
    try {
      File dir = scansDir(c);
      // v0.1.5: 심볼릭 링크(디렉터리·캡처 파일 자리)는 따라가지 않는다.
      if (AppUpdater.isSymlink(dir)) return null;
      File entry = new File(dir, CAPTURE_NAME);
      if (AppUpdater.isSymlink(entry)) return null;
      File cdir = dir.getCanonicalFile();
      File f = entry.getCanonicalFile();
      if (!cdir.equals(f.getParentFile())) return null;
      return f;
    } catch (Exception e) {
      return null;
    }
  }

  @Override
  public boolean onCreate() {
    return true;
  }

  @Override
  public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
    File f = resolve(getContext(), uri);
    if (f == null) return null;
    String[] cols = projection;
    if (cols == null || cols.length == 0 || "".equals(cols[0])) {
      cols = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
    }
    MatrixCursor cursor = new MatrixCursor(cols, 1);
    Object[] row = new Object[cols.length];
    for (int i = 0; i < cols.length; i++) {
      if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
      else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
      else row[i] = null;
    }
    cursor.addRow(row);
    return cursor;
  }

  @Override
  public String getType(Uri uri) {
    return resolve(getContext(), uri) == null ? null : "image/jpeg";
  }

  @Override
  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    File f = resolve(getContext(), uri);
    if (f == null) throw new FileNotFoundException("not the scan capture file");
    int flags = (mode != null && mode.contains("w"))
        ? ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE
        : ParcelFileDescriptor.MODE_READ_ONLY;
    return ParcelFileDescriptor.open(f, flags);
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read/write single capture file only");
  }

  @Override
  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("not allowed");
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("not allowed");
  }
}
