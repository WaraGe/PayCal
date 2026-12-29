// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.3.0 — 앱 내 업데이트 내려받기 진행률 표기(순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.util.Locale;

/**
 * 업데이트 APK를 내려받는 동안 UPDATE 카드가 보여 주는 진행률 문구.
 *
 * <ul>
 *   <li>{@link #format(long, long)} — 전체 크기를 알면(HTTP {@code Content-Length}) {@code "XX% · X.X / Y.Y MB"};</li>
 *   <li>{@link #unknown(long)} — 전체 크기를 모르면 퍼센트를 지어내지 않고 받은 용량만 보여 준다.</li>
 *   <li>{@link #shouldEmit(long, long, int, long, long)} — 진행 콜백을 얼마나 자주 보낼지 정하는 순수 계산.
 *       마지막(100%) 콜백은 제한 시간과 상관없이 절대 버리지 않는다.</li>
 * </ul>
 */
public final class UpdateProgress {
  private UpdateProgress() {}

  /**
   * v0.5.7 감사: 십진 MB (1 MB = 1,000,000 B). 예전에는 1024×1024를 써서 카드의 APK 크기 표시
   * ({@link AppUpdater#formatBytes}, 십진)와 진행률 숫자가 서로 어긋났다 — 용량 표기는 십진 KB/MB/GB/TB만 쓴다.
   */
  private static final double BYTES_PER_MB = 1_000_000.0;

  /** 콜백을 보내는 최소 간격(ms) — 같은 퍼센트라도 이 시간이 지나면 받은 용량을 갱신한다. */
  public static final long MIN_INTERVAL_MS = 150L;

  /** 전체 크기를 알 때만 실제 퍼센트를 보여 줄 수 있다. */
  public static boolean isDeterminate(long total) {
    return total > 0;
  }

  /**
   * 받은 양 {@code done} / 전체 {@code total}의 퍼센트(0..100). 전체를 모르면 -1.
   * 전체를 넘긴 값은 100으로, 음수는 0으로 자른다.
   */
  public static int percent(long done, long total) {
    if (total <= 0) return -1;
    long d = Math.max(0L, done);
    if (d >= total) return 100;
    // v0.3.0: done이 아주 큰 값(> Long.MAX_VALUE / 100)이면 d * 100이 음수로 넘쳐 percent가 0으로
    // 돌아가던 것을, 실수 비율로 계산해 넘침을 피한다.
    long p = d <= Long.MAX_VALUE / 100L
        ? (d * 100L) / total
        : (long) ((double) d * 100.0 / (double) total);
    return (int) Math.max(0L, Math.min(99L, p));
  }

  /** 메가바이트 표기(십진 1,000,000 바이트 = 1 MB, 소수 첫째 자리), 예: {@code "1.2"}. */
  public static String megabytes(long bytes) {
    double mb = Math.max(0L, bytes) / BYTES_PER_MB;
    if (Double.isNaN(mb) || Double.isInfinite(mb)) mb = 0.0;
    return String.format(Locale.ROOT, "%.1f", mb);
  }

  /**
   * v0.5.7: 재시도 대기("다시 시도 1/2") 안내 — PadFont v1.3.9 패리티. {@code retry}는 1부터
   * {@code totalRetries}(최대 시도 - 1)까지이고, 범위 밖 값은 1 / 1로 보정해 빈 문구를 만들지 않는다.
   */
  public static String retryLine(int retry, int totalRetries) {
    int total = Math.max(1, totalRetries);
    int r = Math.max(1, Math.min(retry, total));
    return "다시 시도 " + r + "/" + total + " — 연결이 끊겨 다시 내려받는 중…";
  }

  /**
   * 전체 크기를 아는 진행률 문구: {@code "42% · 0.9 / 2.1 MB"}.
   * 전체 크기를 모르면 빈 문자열(대신 {@link #unknown(long)}을 쓴다).
   * 받은 양이 전체를 넘겨도 전체보다 큰 값을 보이지 않는다(받은 양을 total로 자름).
   */
  public static String format(long done, long total) {
    if (!isDeterminate(total)) return "";
    long shown = Math.max(0L, Math.min(done, total));
    return percent(done, total)
        + "% · "
        + megabytes(shown)
        + " / "
        + megabytes(total)
        + " MB";
  }

  /** 전체 크기를 모를 때의 문구: {@code "0.9 MB 수신 · 전체 크기 확인 중"}. */
  public static String unknown(long done) {
    return megabytes(done) + " MB 수신 · 전체 크기 확인 중";
  }

  /** UPDATE 카드의 진행 줄: 전체 크기를 알면 퍼센트, 모르면 받은 용량. */
  public static String busyLine(long done, long total) {
    if (isDeterminate(total)) return "업데이트 내려받는 중… " + format(done, total);
    return "업데이트 내려받는 중… " + unknown(done);
  }

  /**
   * v0.3.0: 진행 콜백을 지금 보낼지 정한다.
   *
   * <ul>
   *   <li>전체를 알면({@code total > 0}) 퍼센트가 바뀔 때만 — 다만 마지막 콜백({@code done >= total},
   *       100%)은 테두리 시간 제한과 상관없이 <b>항상</b> 참이다(100% 표시를 놓치지 않는다).</li>
   *   <li>전체를 모르면({@code total <= 0}) {@code minIntervalMs}마다 받은 용량을 갱신한다.</li>
   *   <li>첫 콜백({@code lastPercent < 0})은 시간 제한 없이 보낸다.</li>
   * </ul>
   *
   * @param done 받은 바이트
   * @param total 전체 바이트(모르면 0 이하)
   * @param lastPercent 마지막으로 보낸 퍼센트(모르면 -1)
   * @param sinceLastMs 마지막 콜백 뒤 지난 시간(ms)
   * @param minIntervalMs 최소 간격(ms) — 0 이하면 시간 제한 없음
   */
  public static boolean shouldEmit(
      long done, long total, int lastPercent, long sinceLastMs, long minIntervalMs) {
    if (total > 0) {
      long d = Math.max(0L, done);
      if (d >= total) return true; // 마지막 100% — 절대 버리지 않는다.
      int p = percent(d, total);
      if (p == lastPercent) return false; // 전체를 알면 같은 퍼센트는 새 정보가 없다
      return lastPercent < 0 || minIntervalMs <= 0 || sinceLastMs >= minIntervalMs;
    }
    return lastPercent < 0 || minIntervalMs <= 0 || sinceLastMs >= minIntervalMs;
  }
}
