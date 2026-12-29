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

  /** v0.5.8: [다운로드 취소] 뒤 결과가 도착할 때까지 카드가 보여 주는 고정 상태 문구. */
  public static final String CANCEL_TEXT = "취소하는 중…";
  // ---- v0.6.0: horizontal progress bar state (PadCTS v1.3.14 parity)

  /** v0.6.0: 전체 크기를 아직 모를 때의 막대 상태 — 퍼센트 없이 흐르는 indeterminate. */
  public static final int BAR_INDETERMINATE = -1;
  /** v0.6.0: 진행 중인 다운로드가 없거나 취소 요청 뒤일 때의 막대 상태 — 막대를 숨긴다. */
  public static final int BAR_HIDDEN = -2;

  /**
   * v0.6.0 (PadCTS v1.3.14 패리티): UPDATE 카드 진행 줄 아래 가로 진행 막대의 상태.
   * 다운로드 중이고 전체 크기(Content-Length)를 알면 0~100({@link #percent(long, long)}),
   * 전체 크기를 모르면 {@link #BAR_INDETERMINATE}(-1), 진행 중이 아니거나 취소({@code canceling})
   * ·완료·실패면 {@link #BAR_HIDDEN}(-2) — 취소·완료·실패 시 막대를 숨긴다. 절대 던지지 않는다.
   */
  public static int barState(boolean active, boolean canceling, long done, long total) {
    if (!active || canceling) return BAR_HIDDEN;
    if (!isDeterminate(total)) return BAR_INDETERMINATE;
    return percent(done, total);
  }

  /** v0.5.8: 취소 요청이 없었음. */
  public static final int CANCEL_NONE = 0;
  /** v0.5.8: 취소 요청이 워커에 전달되어 다운로드가 취소로 끝났음. */
  public static final int CANCEL_DONE = 1;
  /** v0.5.8: 취소를 눌렀지만 그 사이 다운로드·검증이 이미 끝나 취소하지 못했음. */
  public static final int CANCEL_TOO_LATE = 2; 

  /** 전체 크기를 알 때만 실제 퍼센트를 보여 줄 수 있다. */
  public static boolean isDeterminate(long total) {
    return total > 0;
  }

  // ---- v0.6.2: compact decimal size for a chunked response (no Content-Length)

  /**
   * v0.6.2 (PadCTS v1.3.17 · SmoothOS v0.5.6 parity): 받은 크기 표기 — 십진 단위만 쓴다.
   * {@code 0 B} · {@code 999 B} · {@code 621 KB}(1 KB 반올림) · {@code 1.0 MB} 이상은 십진 MB(소수 첫째 자리),
   * 1 GB 이상은 {@link AppUpdater#formatBytes(long)}. 음수(모름)는 빈 문자열.
   * Content-Length가 없는 chunked 다운로드에서 0% 대신 받은 크기를 KB/MB로 보여 줄 때 쓴다.
   */
  public static String size(long bytes) {
    if (bytes < 0L) return "";
    if (bytes < 1_000L) return bytes + " B";
    if (bytes < 1_000_000L) {
      long kb = Math.round(bytes / 1000.0);
      // 999,500..999,999 B가 "1000 KB"로 보이지 않게 1.0 MB로 넘긴다.
      if (kb < 1000L) return kb + " KB";
      return megabytes(bytes) + " MB";
    }
    if (bytes < 1_000_000_000L) return megabytes(bytes) + " MB";
    return AppUpdater.formatBytes(bytes);
  }

  // ---- v0.6.2: average-speed remaining time (monotonic elapsed ms)

  /** v0.6.2: 남은 시간을 계산할 만큼 충분한 경과 시간(ms) — 이보다 짧으면 생략한다. */
  public static final long ETA_MIN_ELAPSED_MS = 1_000L;
  /** v0.6.2: 남은 시간 문구로 보여 줄 최대 초 — 이보다 길면(느린 연결·비현실적 값) 생략한다. */
  public static final long ETA_MAX_SECONDS = 3_600L;

  /**
   * v0.6.2: 남은 시간(초) 추정 — 받은 양·전체 크기·단조 시계 경과 시간(ms)으로 평균 속도를 내
   * {@code (total - done) / (done / elapsed)}를 올림한다. 전체 크기를 모르거나, 받은 양이 0이거나,
   * 이미 다 받았거나, 경과 시간이 {@link #ETA_MIN_ELAPSED_MS}보다 짧거나, 남은 시간이
   * {@link #ETA_MAX_SECONDS}를 넘으면 -1(생략). 절대 던지지 않고 NaN·무한대·오버플로를 거부한다.
   */
  public static long etaSeconds(long done, long total, long elapsedMs) {
    if (total <= 0L || done <= 0L || done >= total) return -1L;
    if (elapsedMs < ETA_MIN_ELAPSED_MS) return -1L;
    long d = Math.min(done, total);
    double speed = (double) d / (double) elapsedMs; // bytes per ms
    if (!(speed > 0.0) || Double.isNaN(speed) || Double.isInfinite(speed)) return -1L;
    double remainingMs = (double) (total - d) / speed;
    if (Double.isNaN(remainingMs) || Double.isInfinite(remainingMs) || remainingMs <= 0.0) return -1L;
    long secs = (long) Math.ceil(remainingMs / 1000.0);
    if (secs < 1L) secs = 1L;
    if (secs > ETA_MAX_SECONDS) return -1L;
    return secs;
  }

  /**
   * v0.6.2: 남은 시간 문구 — {@code 남은 시간 약 12초}, 계산할 수 없으면 빈 문자열(생략).
   * 360dp·1.15× 한 줄 예산 안의 짧은 문구다.
   */
  public static String etaText(long done, long total, long elapsedMs) {
    long secs = etaSeconds(done, total, elapsedMs);
    return secs > 0L ? "남은 시간 약 " + secs + "초" : "";
  }

  // ---- v0.6.2: TalkBack announcement bucket (PadCTS v1.3.15 parity)

  /**
   * v0.6.2 (PadCTS v1.3.15 · SmoothOS v0.5.6 parity): TalkBack 진행 낭독 버킷 — 매 64 KB 조각마다
   * 읽지 않도록 전체 크기를 알면 10%마다(0..10), 모르면 십진 1 MB마다(0..64) 새 버킷이 된다.
   * 음수 받은 양은 0으로 보고, 곱셈 오버플로는 실수 비율로 피하며 결과는 항상 범위 안이다.
   */
  public static int announceBucket(long done, long total) {
    long d = Math.max(0L, done);
    if (isDeterminate(total)) {
      long p = d >= total
          ? 100L
          : (d <= Long.MAX_VALUE / 100L
              ? (d * 100L) / total
              : (long) ((double) d * 100.0 / (double) total));
      return (int) Math.max(0L, Math.min(10L, Math.max(0L, p) / 10L));
    }
    long mb = d / 1_000_000L;
    return (int) Math.max(0L, Math.min(64L, mb));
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
   * v0.5.8: 취소 중 상태 문구 — 이 상태 동안에는 진행률 콜백이 와도 화면을 바꾸지 않는다(진행률 동결).
   */
  public static String cancelLine() {
    return CANCEL_TEXT;
  }

  /**
   * v0.5.8: 취소가 실제로 끝난 뒤의 안내 — {@code 업데이트 다운로드를 취소했습니다 (124ms)}.
   * 취소 소요 시간을 모르면(0 이하·범위 밖) 괄호를 붙이지 않는다.
   */
  public static String cancelDoneLine(long cancelMs) {
    long ms = cancelMs > 0L && cancelMs <= 3_600_000L ? cancelMs : 0L;
    return ms > 0L ? "업데이트 다운로드를 취소했습니다 (" + ms + "ms)" : "업데이트 다운로드를 취소했습니다";
  }

  /** v0.5.8: 취소를 눌렀지만 이미 다운로드·검증이 끝난 경우의 안내 — 설치 화면을 열지 않고 받아 둔 APK를 남긴다. */
  public static String cancelTooLateLine() {
    return "다운로드가 이미 끝나 취소하지 못했습니다 — 받은 업데이트는 [업데이트 설치]에서 설치할 수 있습니다";
  }

  /**
   * v0.5.8: 취소 요청과 결과의 조합 — 취소 요청이 없었으면 {@link #CANCEL_NONE}, 취소했는데 결과가 성공이면
   * {@link #CANCEL_TOO_LATE}(설치 화면을 열지 않는다), 취소로 interrupted 실패면 {@link #CANCEL_DONE}.
   * 취소 요청 뒤 다른 이유로 실패했으면 취소 결과가 아니므로 {@link #CANCEL_NONE}.
   */
  public static int cancelOutcome(boolean cancelRequested, boolean ok, boolean interrupted) {
    if (!cancelRequested) return CANCEL_NONE;
    if (ok) return CANCEL_TOO_LATE;
    return interrupted ? CANCEL_DONE : CANCEL_NONE;
  }

  /**
   * v0.5.8: 진행 줄 선택 — 취소 중이면 진행률(%) 대신 {@link #cancelLine()}을 유지한다.
   */
  public static String busyLineFor(boolean canceling, long done, long total) {
    return canceling ? cancelLine() : busyLine(done, total);
  }

  /** v0.5.9: 다운로드가 막 시작돼 받은 양·전체 크기를 아직 모를 때의 진행 줄. */
  public static final String DOWNLOADING_TEXT = "업데이트 내려받는 중…";

  /**
   * v0.5.9 (PadCTS v1.3.13 · PadFont v1.3.11 패리티): 화면과 무관한 다운로드 진행 스냅샷 값
   * ({@code retry}/{@code totalRetries}·{@code done}/{@code total})에서 진행 줄을 만든다.
   *
   * <ul>
   *   <li>취소 중({@code canceling})이면 진행률 대신 {@link #cancelLine()} 고정.</li>
   *   <li>아직 아무것도 받지 않았고 전체 크기도 모르면 {@link #DOWNLOADING_TEXT}(재시도 안내만 붙는다).</li>
   *   <li>재시도 중({@code retry > 0})이면 {@code 다시 시도 r/total · } 접두어를 진행 줄 앞에 붙여
   *       화면이 재생성돼도 재시도 번호가 진행률과 함께 이어진다.</li>
   * </ul>
   *
   * 재시도 번호는 1..total(최대) 범위로 보정하고(0·음수·범위 밖), 전체 크기를 모르면 받은 용량만
   * 보여 준다. 절대 던지지 않는다.
   */
  public static String progressLine(boolean canceling, int retry, int totalRetries, long done, long total) {
    if (canceling) return cancelLine();
    int tries = Math.max(1, totalRetries);
    int r = retry <= 0 ? 0 : Math.min(retry, tries);
    String body;
    if (isDeterminate(total)) body = busyLine(done, total);
    else if (done > 0L) body = "업데이트 내려받는 중… " + size(done) + " 수신 · 전체 크기 확인 중";
    else body = DOWNLOADING_TEXT;
    if (r > 0) return "다시 시도 " + r + "/" + tries + " · " + body;
    return body;
  }

  /**
   * v0.6.2: 평균 속도 기반 남은 시간을 함께 붙이는 진행 줄. 5인자 결과 뒤에
   * {@code · 남은 시간 약 N초}를 붙인다 — 전체 크기를 아는 일반 다운로드에서 경과 시간
   * {@code elapsedMs}(단조 시계 nanoTime 기준)가 충분할 때만이고, 재시도 중이거나 전체 크기를 모르면
   * 생략한다(5인자와 같은 문구). 취소 중에는 {@link #cancelLine()} 고정.
   */
  public static String progressLine(
      boolean canceling, int retry, int totalRetries, long done, long total, long elapsedMs) {
    String base = progressLine(canceling, retry, totalRetries, done, total);
    if (canceling) return base;
    int tries = Math.max(1, totalRetries);
    int r = retry <= 0 ? 0 : Math.min(retry, tries);
    if (r > 0) return base;
    String eta = etaText(done, total, elapsedMs);
    if (eta.isEmpty()) return base;
    return base + " · " + eta;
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
