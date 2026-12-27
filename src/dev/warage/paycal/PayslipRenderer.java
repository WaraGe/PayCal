// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.1 — 예상 급여명세서 PNG 렌더러(Android Canvas/Bitmap, 순수 레이아웃은 PayslipImage).
package dev.warage.paycal;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 「내 예상 급여명세서」를 흰 종이 단색 이미지(PNG)로 그린다.
 *
 * <p>모든 규칙(행 목록·부호·말줄임·높이·파일 이름)은 순수 Java의 {@link PayslipImage}가 정하고, 이 클래스는
 * {@code Canvas}/{@code Bitmap}으로 그리기만 한다. 권한은 전혀 쓰지 않는다:
 * 저장은 SAF({@code ACTION_CREATE_DOCUMENT})로, 공유는 앱 전용 {@code cache/payslips/}의 파일을
 * {@link PayslipProvider}가 임시 읽기 권한으로 넘긴다.
 */
public final class PayslipRenderer {
  private PayslipRenderer() {}

  /** 이미지를 두는 앱 전용 캐시 폴더 이름(cache/payslips). */
  static final String DIR_NAME = "payslips";

  /** 앱 전용 캐시 폴더(cache/payslips). */
  static File dir(Context c) {
    return new File(c.getCacheDir(), DIR_NAME);
  }

  /**
   * 예상 급여명세서 PNG 바이트를 만든다. 실패(메모리 부족 등)하면 null.
   *
   * @param r 계산 결과(빈 달이면 null 가능)
   * @param deposit 그 달의 실제 입금 기록(없으면 null)
   * @param rangeLabel 정산 기간 표시(예: "2026-12-01 ~ 2026-12-31")
   * @param scopeLabel 근무지 범위 표시(예: "전체 근무지" / 근무지 이름)
   */
  public static byte[] renderPng(int year, int month, PayCalculator.Result r, Payslip.ActualDeposit deposit,
      String rangeLabel, String scopeLabel) {
    Bitmap bmp = null;
    try {
      List<PayslipImage.Row> rows = new ArrayList<>(PayslipImage.rows(r));
      long expectedNet = r == null ? 0L : r.net;
      long actual = deposit == null ? 0L
          : Math.max(0L, Math.min(PayStore.MAX_ADJUSTMENT_AMOUNT, deposit.amount));
      rows.addAll(PayslipImage.actualRows(expectedNet, actual));

      int widthPx = PayslipImage.bitmapWidthPx();
      int heightPx = PayslipImage.bitmapHeightPx(rows);
      bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);
      Canvas cv = new Canvas(bmp);
      cv.drawColor(PayslipImage.COLOR_BG);
      final float scale = PayslipImage.SCALE;
      cv.scale(scale, scale); // 이제부터 단위는 dp(이미지 좌표계)

      Paint ink = textPaint(Typeface.create("sans-serif", Typeface.NORMAL));
      Paint bold = textPaint(Typeface.create("sans-serif", Typeface.BOLD));
      Paint medium = textPaint(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
      line.setColor(PayslipImage.COLOR_LINE);
      Paint netBg = new Paint(Paint.ANTI_ALIAS_FLAG);
      netBg.setColor(PayslipImage.COLOR_NET_BG);

      final int left = PayslipImage.leftXdp();
      final int right = PayslipImage.rightXdp();
      final float contentW = right - left;

      // ---- 머리글: 제목 + 정산 기간/범위 한 줄 + 구분선
      Paint title = textPaint(Typeface.create("sans-serif", Typeface.BOLD));
      title.setColor(PayslipImage.COLOR_INK);
      title.setTextSize(18f);
      float y = PayslipImage.PADDING_DP;
      drawCentered(cv, PayslipImage.header(year, month), left, y, 24f, title, contentW);
      y += 24f;
      Paint sub = textPaint(Typeface.create("sans-serif", Typeface.NORMAL));
      sub.setColor(PayslipImage.COLOR_MUTED);
      sub.setTextSize(10f);
      String subtitle = PayslipImage.ellipsize(PayslipImage.subtitle(rangeLabel, scopeLabel), contentW,
          s -> sub.measureText(s));
      drawCentered(cv, subtitle, left, y, 16f, sub, contentW);
      cv.drawRect(left, PayslipImage.HEADER_DP - 7f, right, PayslipImage.HEADER_DP - 6f, line);

      // ---- 본문 줄
      y = PayslipImage.HEADER_DP;
      Paint sectionPaint = textPaint(Typeface.create("sans-serif", Typeface.BOLD));
      sectionPaint.setColor(PayslipImage.COLOR_MUTED);
      sectionPaint.setTextSize(10.5f);
      Paint itemPaint = textPaint(Typeface.create("sans-serif", Typeface.NORMAL));
      itemPaint.setColor(PayslipImage.COLOR_INK);
      itemPaint.setTextSize(12.5f);
      Paint itemBold = textPaint(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      itemBold.setColor(PayslipImage.COLOR_INK);
      itemBold.setTextSize(12.5f);
      Paint notePaint = textPaint(Typeface.create("sans-serif", Typeface.NORMAL));
      notePaint.setColor(PayslipImage.COLOR_MUTED);
      notePaint.setTextSize(10.5f);
      Paint netLabel = textPaint(Typeface.create("sans-serif", Typeface.BOLD));
      netLabel.setColor(PayslipImage.COLOR_INK);
      netLabel.setTextSize(14f);
      Paint netAmount = textPaint(Typeface.create("sans-serif", Typeface.BOLD));
      netAmount.setColor(PayslipImage.COLOR_INK);
      netAmount.setTextSize(17f);

      // v0.3.2: 내용이 최대 높이(1200dp)를 넘으면 비트맵 밖·꼬리말 위로 줄이 그려지지 않도록 남은 높이 안에서만 그린다.
      final float footTop = PayslipImage.contentHeightDp(rows) - PayslipImage.FOOTER_DP;
      float labelMax = PayslipImage.labelMaxWidthDp();
      float amountMax = PayslipImage.amountMaxWidthDp();
      for (PayslipImage.Row row : rows) {
        if (row == null) continue;
        int h = row.heightDp();
        if (y + h > footTop) break;
        if (row.dividerAbove()) {
          cv.drawRect(left, y + 4f, right, y + 5f, line);
          y += PayslipImage.DIVIDER_DP;
          h -= PayslipImage.DIVIDER_DP;
        }
        if (row.kind == PayslipImage.KIND_SECTION) {
          drawCentered(cv, PayslipImage.ellipsize(row.label, contentW, s -> sectionPaint.measureText(s)),
              left, y + 4f, h - 4f, sectionPaint, contentW);
        } else if (row.kind == PayslipImage.KIND_NOTE) {
          drawCentered(cv, PayslipImage.ellipsize(row.label, contentW, s -> notePaint.measureText(s)),
              left, y, h, notePaint, contentW);
        } else if (row.kind == PayslipImage.KIND_NET) {
          RectF box = new RectF(left, y + 3f, right, y + h - 3f);
          cv.drawRoundRect(box, 9f, 9f, netBg);
          float ty = textTop(y + 3f, h - 6f, netLabel);
          // v0.3.2: 금액이 넓으면(수천만 원 이상) 라벨 폭을 그만큼 줄여 금액과 겹치지 않게 말줄임한다.
          String amt = PayslipImage.ellipsize(row.amountText(), amountMax, s -> netAmount.measureText(s));
          float amtW = netAmount.measureText(amt);
          float netLabelMax = Math.min(labelMax, PayslipImage.netLabelMaxWidthDp(amtW));
          drawLabel(cv, row.label, left + PayslipImage.NET_PADDING_DP, ty, netLabel, netLabelMax);
          cv.drawText(amt, right - PayslipImage.NET_PADDING_DP - amtW, ty, netAmount);
        } else {
          Paint lp = row.kind == PayslipImage.KIND_TOTAL ? itemBold : itemPaint;
          float ty = textTop(y, h, lp);
          drawLabel(cv, row.label, left, ty, lp, labelMax);
          String amt = PayslipImage.ellipsize(row.amountText(), amountMax, s -> itemBold.measureText(s));
          cv.drawText(amt, right - itemBold.measureText(amt), ty, itemBold);
        }
        y += h;
      }

      // ---- 꼬리말: 구분선 + 안내
      cv.drawRect(left, footTop, right, footTop + 1f, line);
      Paint foot = textPaint(Typeface.create("sans-serif", Typeface.NORMAL));
      foot.setColor(PayslipImage.COLOR_MUTED);
      foot.setTextSize(9.5f);
      String ft = PayslipImage.ellipsize(PayslipImage.footer(), contentW, s -> foot.measureText(s));
      drawCentered(cv, ft, left, footTop + 1f, PayslipImage.FOOTER_DP - 1f, foot, contentW);

      ByteArrayOutputStream out = new ByteArrayOutputStream();
      if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) return null;
      return out.toByteArray();
    } catch (OutOfMemoryError | RuntimeException e) {
      return null;
    } finally {
      if (bmp != null) bmp.recycle();
    }
  }

  private static Paint textPaint(Typeface tf) {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setTypeface(tf);
    p.setTextAlign(Paint.Align.LEFT);
    return p;
  }

  /** 줄 세로 가운데에 맞춘 글자 꼭대기(top) — {@code textTop}의 기준. */
  private static float textTop(float top, float height, Paint p) {
    Paint.FontMetrics fm = p.getFontMetrics();
    return top + (height - (fm.descent - fm.ascent)) / 2f - fm.ascent;
  }

  /** top..top+height 안에 세로 가운데로 그린다. */
  private static void drawCentered(Canvas cv, String text, float x, float top, float height, Paint p, float maxWidth) {
    if (text == null || text.isEmpty()) return;
    String shown = PayslipImage.ellipsize(text, maxWidth, s -> p.measureText(s));
    cv.drawText(shown, x, textTop(top, height, p), p);
  }

  /** 항목 이름을 왼쪽에, 폭 안으로 말줄임해 그린다. */
  private static void drawLabel(Canvas cv, String label, float x, float baseline, Paint p, float maxWidth) {
    String shown = PayslipImage.ellipsize(label, maxWidth, s -> p.measureText(s));
    cv.drawText(shown, x, baseline, p);
  }

  // ---------------------------------------------------------------- cache file / provider bridge

  /**
   * PNG 바이트를 앱 전용 캐시(cache/payslips/{name})에 쓴 뒤 파일을 돌려준다. 이름은
   * {@link PayslipImage#isSafeFileName}으로 검증한 것만 받는다. 실패하면 null.
   */
  static File writeCache(Context c, byte[] png, String name) {
    if (c == null || png == null || png.length == 0 || !PayslipImage.isSafeFileName(name)) return null;
    File tmp = null;
    try {
      File dir = dir(c);
      if (AppUpdater.isSymlink(dir)) return null;
      if (!dir.exists() && !dir.mkdirs()) return null;
      File f = new File(dir, name);
      if (AppUpdater.isSymlink(f)) f.delete();
      tmp = new File(dir, name + ".part");
      if (AppUpdater.isSymlink(tmp)) tmp.delete();
      try (FileOutputStream out = new FileOutputStream(tmp)) {
        out.write(png);
        out.flush();
        out.getFD().sync();
      }
      if (f.exists() && !f.delete()) return null;
      if (!tmp.renameTo(f)) return null;
      tmp = null;
      return f;
    } catch (Exception e) {
      return null;
    } finally {
      if (tmp != null && tmp.exists()) {
        //noinspection ResultOfMethodCallIgnored
        tmp.delete();
      }
    }
  }

  /** 새 이미지를 쓰기 전에 지난 공유용 이미지·중간 조각을 지운다(keepName은 남긴다). */
  static void cleanupStale(Context c, String keepName) {
    if (c == null) return;
    try {
      File dir = dir(c);
      if (AppUpdater.isSymlink(dir) || !dir.isDirectory()) return;
      File[] files = dir.listFiles();
      if (files == null) return;
      for (File f : files) {
        if (f == null) continue;
        String n = f.getName();
        boolean part = n.endsWith(".part");
        if (!part && !PayslipImage.isSafeFileName(n)) continue;
        if (!part && n.equals(keepName)) continue;
        if (AppUpdater.isSymlink(f) || f.isFile()) {
          //noinspection ResultOfMethodCallIgnored
          f.delete();
        }
      }
    } catch (RuntimeException ignored) {
    }
  }
}
