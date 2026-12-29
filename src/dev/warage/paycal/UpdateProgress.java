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
    else if (done > 0L) body = busyLine(done, total);
    else body = DOWNLOADING_TEXT;
    if (r > 0) return "다시 시도 " + r + "/" + tries + " · " + body;
    return body;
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
