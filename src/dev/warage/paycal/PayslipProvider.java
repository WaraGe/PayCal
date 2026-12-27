// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 예상 급여명세서 PNG 공유용 읽기 전용 ContentProvider.
package dev.warage.paycal;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * App-private ContentProvider for sharing the payslip PNG (v0.3.1).
 *
 * <p>Not exported and grants nothing globally: it serves only one regular file directly inside the
 * app's own {@code cache/payslips/} directory whose name is {@code PayCal-payslip-YYYY-MM.png}
 * ({@link PayslipImage#isSafeFileName}). The share sheet's target app gets a temporary read grant
 * through {@code ACTION_SEND} + {@code FLAG_GRANT_READ_URI_PERMISSION}. No external storage, no
 * user files, no directory traversal, read-only.
 */
public final class PayslipProvider extends ContentProvider {
  public static final String AUTHORITY = "dev.warage.paycal.payslips";
  public static final String MIME_PNG = "image/png";

  public PayslipProvider() {}

  /** content://dev.warage.paycal.payslips/PayCal-payslip-YYYY-MM.png */
  static Uri uriFor(String fileName) {
    return new Uri.Builder()
        .scheme("content")
        .authority(AUTHORITY)
        .appendPath(fileName)
        .build();
  }

  /**
   * Resolves the requested Uri to a real file inside {@code cache/payslips/}, or null. The
   * canonical parent check and the symlink refusals keep everything outside that one directory
   * unreachable.
   */
  static File resolve(Context c, Uri uri) {
    if (c == null || uri == null) return null;
    String path = uri.getPath();
    if (path == null) return null;
    while (path.startsWith("/")) path = path.substring(1);
    if (path.isEmpty() || path.indexOf('/') >= 0) return null;
    if (!PayslipImage.isSafeFileName(path)) return null;
    try {
      File dir = PayslipRenderer.dir(c);
      if (AppUpdater.isSymlink(dir)) return null;
      File entry = new File(dir, path);
      if (AppUpdater.isSymlink(entry)) return null;
      File cdir = dir.getCanonicalFile();
      File f = entry.getCanonicalFile();
      if (!cdir.equals(f.getParentFile())) return null;
      if (!f.isFile()) return null;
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
    String[] cols = AppUpdater.sanitizeProjection(projection);
    MatrixCursor cursor = new MatrixCursor(cols, 1);
    Object[] row = new Object[cols.length];
    for (int i = 0; i < cols.length; i++) {
      String col = cols[i];
      if (OpenableColumns.DISPLAY_NAME.equals(col)) row[i] = f.getName();
      else if (OpenableColumns.SIZE.equals(col)) row[i] = f.length();
      else row[i] = null;
    }
    cursor.addRow(row);
    return cursor;
  }

  @Override
  public String getType(Uri uri) {
    return resolve(getContext(), uri) == null ? null : MIME_PNG;
  }

  @Override
  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    File f = resolve(getContext(), uri);
    if (f == null) throw new FileNotFoundException("not a payslip image");
    if (mode != null && mode.contains("w")) throw new SecurityException("read-only");
    // resolve의 확인과 실제 열기 사이에 링크로 바뀌는 TOCTOU를 막는다(UpdateProvider와 같은 패턴):
    // O_NOFOLLOW로 한 번에 열고 S_ISREG인지 fstat으로 확인한 뒤에만 dup해 넘긴다.
    FileDescriptor fd;
    try {
      fd = Os.open(f.getPath(), OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC, 0);
    } catch (ErrnoException | RuntimeException e) {
      throw new FileNotFoundException("not a payslip image");
    }
    int modeBits;
    try {
      modeBits = Os.fstat(fd).st_mode;
    } catch (ErrnoException | RuntimeException e) {
      closeQuietly(fd);
      throw new FileNotFoundException("not a payslip image");
    }
    if (!OsConstants.S_ISREG(modeBits)) {
      closeQuietly(fd);
      throw new FileNotFoundException("not a payslip image");
    }
    try {
      return ParcelFileDescriptor.dup(fd);
    } catch (IOException | RuntimeException e) {
      throw new FileNotFoundException("not a payslip image");
    } finally {
      closeQuietly(fd);
    }
  }

  private static void closeQuietly(FileDescriptor fd) {
    try {
      Os.close(fd);
    } catch (ErrnoException | RuntimeException ignored) {
    }
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }
}
