// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.4 → v0.5.5 — 업데이트 확인 한 번의 전체 시간 예산(16초)·홉별 남은 예산 축소 규칙 (순수 Java, Android 의존 없음).
package dev.warage.paycal;

/**
 * v0.5.4 (SmoothOS v0.4.8 교차 패치): 업데이트 확인 한 번의 <b>전체 벽시계 예산</b>을 한 곳에서 정한다.
 *
 * <p>왜: 예전 {@link AppUpdater#fetchLatest()}는 API 경로(최대 5홉 × connect/read 8초)가 끝난 뒤 웹 폴백
 * 경로(최대 5홉 × 8초)까지 이어져, 응답 없는 망에서 확인 한 번이 최악 약 80초까지 걸릴 수 있었다.
 * {@code wait}에 해당하는 {@link AppUpdater#TIMEOUT_MS}는 홉 하나의 connect/read 제한 시간이었기 때문이다.
 * 이제 확인은 {@link #TOTAL_MS}(16초)의 마감 시각 하나를 {@link AppUpdater}에 넘기고, 홉마다
 * {@link #hopTimeoutMs(int, long)}로 {@code min(설정값, 남은 예산)}을 제한 시간으로 주며, 예산이 떨어지면
 * 연결을 열기 전에 {@code timeout}으로 멈춘다. 응답 본문 읽기도 읽기 사이에 예산을 확인한다.
 *
 * <p>또한 확인 슬롯({@link SingleFlight})은 완료 콜백을 <b>한 자리</b>만 들고 마지막 화면이 이전 콜백을
 * 대신한다({@link #MAX_QUEUED_CALLBACKS} = 1) — 버튼 연타·화면 재생성으로 콜백이 무한히 쌓이는 큐가 없다.
 * 이 클래스는 Android 의존이 없어 데스크톱 JVM 테스트가 모든 경계를 고정한다.
 */
public final class UpdateCheck {
  private UpdateCheck() {}

  /**
   * v0.5.4: 확인 한 번(API 시도 + 웹 폴백)의 전체 시간 예산(ms) — 16초.
   * 안드로이드·데스크톱 어디서나 같은 상수라 테스트가 이 값 자체를 고정한다.
   */
  public static final int TOTAL_MS = 16000;

  /**
   * v0.5.4: 확인 슬롯이 동시에 들 수 있는 완료 콜백 수. {@link SingleFlight#adopt(Object)}가 이전 콜백을
   * 새 콜백으로 <b>바꿔</b> 두므로 상한은 1이다(콜백 체인·큐 없음).
   */
  public static final int MAX_QUEUED_CALLBACKS = 1;

  /** v0.5.5 교차 패치(PadCTS v1.3.10·NextStop v0.1.29): 마감 없음(테스트·단발 호출에서 설정된 홉 타임아웃을 그대로 쓸 때). */
  public static final long NO_DEADLINE = Long.MAX_VALUE;

  /**
   * v0.5.4: {@code startNanos}(System.nanoTime 기준)에서 {@link #TOTAL_MS} 뒤의 마감 시각(나노초).
   * 덧셈이 넘치면 {@link Long#MAX_VALUE}(사실상 무제한)로 막는다.
   */
  public static long deadline(long startNanos) {
    final long add = TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /**
   * v0.5.4: 마감까지 남은 시간(ms). 이미 지났으면 0(음수 없음). 마감이 {@link Long#MAX_VALUE}면 사실상
   * 무제한으로 보고 아주 큰 값을 돌려준다(시간 제한 없음 경로 — 테스트 이음새).
   * v0.5.6 교차 패치(NextStop v0.1.30·PadGuard v0.3.3): 단조 시계는 0 아래에서 시작할 수 있으므로
   * {@code deadline - now} 뺄셈이 넘쳐 음수가 될 수 있다 — {@code deadline > now}이면 예산이 충분한 것으로 본다.
   */
  public static long remainingMs(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return Long.MAX_VALUE / 4;
    final long left = deadlineNanos - nowNanos;
    if (left <= 0L) {
      // deadline > now 인데 뺄셈이 음수로 넘쳤다면 예산이 남은 것으로 본다.
      if (deadlineNanos > nowNanos) return Long.MAX_VALUE / 4;
      return 0L;
    }
    return left / 1_000_000L;
  }

  /**
   * v0.5.4: 남은 예산이 0이면 확인을 더 진행하지 않는다.
   * v0.5.6: 마감 1나노초 전은 아직 지나지 않은 것으로 본다(나노초 단위로 정확히 판단하고, 뺄셈 넘침은
   * 예산이 남은 것으로 처리한다).
   */
  public static boolean expired(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return false;
    final long left = deadlineNanos - nowNanos;
    if (left > 0L) return false;
    if (left == 0L) return true;
    // left < 0: genuinely past, or subtraction overflow (deadline > now = budget still left).
    return !(deadlineNanos > nowNanos);
  }

  /**
   * v0.5.4: 한 홉에 줄 connect/read 제한 시간(ms) — 설정값과 남은 예산 중 작은 쪽.
   *
   * <p>남은 예산이 없으면 0을 돌려준다. 호출자는 0이면 연결을 열지 말아야 한다 —
   * {@code HttpURLConnection.setConnectTimeout(0)}은 <b>무한 대기</b>라 그대로 넘기면 예산이 사라진다.
   */
  public static int hopTimeoutMs(int configuredMs, long remainingMs) {
    if (remainingMs <= 0L) return 0;
    final long cap = configuredMs <= 0 ? remainingMs : Math.min((long) configuredMs, remainingMs);
    if (cap <= 0L) return 0;
    return cap > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) cap;
  }

  /**
   * v0.5.5 교차 패치(PadCTS v1.3.10·NextStop v0.1.29): 마감 나노초와 지금 나노초에서 바로 한 홉의
   * 타임아웃을 구한다 — {@code wait}를 남은 예산으로 축소하고, 남은 시간이 1ms 미만이어도 1ms로
   * <b>올림</b>한다(예산 0을 무한 대기로 넘기지 않도록 호출자는 0이면 연결을 열지 않는다).
   *
   * <p>v0.5.5 감사: 올림 나눗셈을 몫과 나머지로 계산해 {@code leftNanos + 999999} 덧셈 오버플로를 막는다
   * — 마감이 {@link Long#MAX_VALUE}에 가까우면 예전 식은 음수로 넘쳐 1ms로 잘못 축소됐다.
   */
  public static int hopTimeout(int wait, long deadlineNanos, long nowNanos) {
    if (wait <= 0) return 0;
    if (deadlineNanos == NO_DEADLINE) return wait;
    final long leftNanos = deadlineNanos - nowNanos;
    long leftMs;
    if (leftNanos <= 0L) {
      // v0.5.6 교차 패치(NextStop v0.1.30): deadline > now 인데 뺄셈이 넘쳤다면 예산이 충분하다.
      if (deadlineNanos > nowNanos) {
        leftMs = Long.MAX_VALUE / 1_000_000L;
      } else {
        return 0;
      }
    } else {
      // v0.5.5 감사: 올림 나눗셈을 몫과 나머지로 계산해 leftNanos + 999999 덧셈 오버플로를 막는다.
      leftMs = leftNanos / 1_000_000L + (leftNanos % 1_000_000L == 0L ? 0L : 1L);
    }
    if (leftMs <= 0L) return 1;
    return (int) Math.max(1L, Math.min(wait, Math.min(leftMs, Integer.MAX_VALUE)));
  }
}
