// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android glue for the in-app updater (v1.0.0): SharedPreferences state, the background check
 * and download (delegated to the pure-Java {@link AppUpdater}), writing the verified APK into
 * {@code cache/updates/}, and opening the system install screen through {@link UpdateProvider}.
 *
 * <p>Release checks ({@code CHECK_NET}) and downloads ({@code NET}) each run on their own single
 * background thread (v1.1.7: separate queues, so a check never waits behind a download); every
 * callback is posted back
 * to the main thread.
 */
final class UpdateCenter {
  private UpdateCenter() {}

  static final String PREFS = "update";
  static final String KEY_LAST_CHECK = "last_check_ms";
  static final String KEY_LATEST_VERSION = "latest_version";
  static final String KEY_LATEST_NAME = "latest_name";
  static final String KEY_LATEST_BODY = "latest_body";
  static final String KEY_LATEST_URL = "latest_html_url";
  /** v0.4.6: 마지막 성공한 확인이 알려 준 APK 자산 크기(바이트, 모르면 0). */
  static final String KEY_LATEST_SIZE = "latest_apk_size";
  static final String KEY_AVAILABLE = "available";
  static final String KEY_LAST_ERROR = "last_error";
  /** Whether the last check succeeded: a failed check retries after FAILED_RETRY_MS, not a day. */
  static final String KEY_LAST_OK = "last_ok";
  /** v0.4.9: 마지막 확인 결과 이력(최신 3건) — UpdateHistory가 만든 JSON 배열 문자열. */
  static final String KEY_CHECK_HISTORY = "check_history";
  /** v0.5.1: 마지막 확인에 걸린 소요 시간(ms) — 진단 복사 [진단 복사]에 쓴다. 모르면 0. */
  static final String KEY_LAST_ELAPSED = "last_elapsed_ms";
  /** v0.5.8: 마지막 [다운로드 취소] 소요 시간(ms) — 진단 본문의 '다운로드 취소' 줄에 쓴다. */
  static final String KEY_LAST_CANCEL_MS = "last_cancel_ms";
  /** v0.5.9: 최근 다운로드 결과 3건(성공·취소·실패 — 시각·파일·사유) — DownloadHistory가 만든 JSON 배열. */
  static final String KEY_DOWNLOAD_HISTORY = "download_history";
  /** [나중에] snoozes the automatic prompt for the same version for SNOOZE_MS (not forever). */
  static final String KEY_SNOOZE_VERSION = "snooze_version";
  static final String KEY_SNOOZE_UNTIL = "snooze_until_ms";
  static final String KEY_PENDING_APK = "pending_apk";
  static final String KEY_PENDING_SHA = "pending_sha";
  /** True while the user is in the "Install unknown apps" settings screen for the pending APK. */
  static final String KEY_WAIT_INSTALL = "waiting_install_permission";

  /** Result of comparing the installed app's signer with a downloaded APK (v1.1.1). */
  static final int SIGNER_UNKNOWN = 0;
  static final int SIGNER_MATCH = 1;
  static final int SIGNER_MISMATCH = 2;

  private static final ExecutorService NET = Executors.newSingleThreadExecutor();
  /**
   * v1.1.7: release checks get their own single thread. Checks and downloads used to share
   * {@link #NET}, so a release check submitted while a download was queued/running waited behind
   * the whole APK transfer (and vice versa).
   */
  private static final ExecutorService CHECK_NET = Executors.newSingleThreadExecutor();
  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  /**
   * v1.1.5/v1.1.7: one download at a time can be in flight. A screen recreated while it runs (system
   * recreation, "don't keep activities" in the background, low-memory recreate) takes the
   * completion callback over with {@link #adoptDownload}, so the finished pending APK shows on
   * the recreated screen right away instead of waiting for its next manual refresh. The slot
   * stays adoptable until the result is delivered on the main thread (SingleFlight DELIVERING),
   * so an adoption in the window between the end of the background work and that delivery is no
   * longer lost to the destroyed activity's callback.
   */
  private static final SingleFlight<DownloadCallback> DOWNLOAD = new SingleFlight<>();
  /**
   * v0.5.7: [다운로드 취소]가 interrupt할 현재 다운로드 워커 스레드. 재시도 대기(Thread.sleep)는
   * interrupt로 즉시 깨고, 본문 읽기 루프는 다음 조각에서 멈춘다.
   * v0.6.0: 오래된 워커의 finally가 새 다운로드의 워커 참조·취소 상태를 지우지 않도록
   * {@code downloadWorker == Thread.currentThread()}일 때만 정리한다.
   */
  private static volatile Thread downloadWorker;
  /** v0.5.7: 취소 요청 표시 — 워커가 스레드를 알리기 전에 취소를 눌러도 다음 기회에 멈춘다. */
  private static volatile boolean downloadCancelRequested;
  /**
   * v0.5.8: [다운로드 취소]를 누른 순간부터 워커가 끝날 때까지 참. 화면이 다시 그려져도(재생성 adopt)
   * 진행률 대신 "취소하는 중…"을 유지한다.
   */
  private static volatile boolean downloadCanceling;
  /** v0.5.8: 취소를 누른 단조 시계 시각(nanoTime) — 취소 소요 시간을 재서 진단에 남긴다. */
  private static volatile long cancelRequestedNanos;
  /** v0.5.8: 마지막 취소 소요 시간(ms) — 같은 프로세스에서 바로 읽을 수 있게 기억한다. */
  private static volatile long lastCancelElapsedMs;
  /** v0.5.8: 이번 프로세스에서 취소를 한 번이라도 기록했는지 — 0ms도 저장값보다 우선한다. */
  private static volatile boolean lastCancelRecorded;
  /**
   * v0.5.9 (PadCTS v1.3.13 · PadFont v1.3.11 패리티): 화면과 무관한 변경 불가 진행률 스냅샷.
   * 워커(또는 메인)가 통째로 새 인스턴스로 바꾸고 UI는 읽기만 하므로, 화면이 재생성돼도 adopt된 새
   * 화면이 마지막 진행률(%)·재시도 번호를 이어 보여 줄 수 있다. volatile 참조 하나라 retry·done·total이
   * 서로 섞인 상태가 보이지 않는다.
   */
  private static final class DownloadProgress {
    final long done;
    final long total;
    final int retry;
    final int retryMax;

    DownloadProgress(long done, long total, int retry, int retryMax) {
      this.done = done;
      this.total = total;
      this.retry = retry;
      this.retryMax = retryMax;
    }
  }

  private static volatile DownloadProgress downloadProgress =
      new DownloadProgress(0L, -1L, 0, 0);
  /**
   * v0.6.2: 이번 시도의 시작 시각(단조 시계 nanoTime) — 평균 속도 기반 남은 시간(ETA)을 계산한다.
   * resetDownloadProgress와 각 시도의 첫 진행(받은 양 0)에서 다시 잡는다. 재시도 대기 시간은 넣지 않는다.
   */
  private static volatile long downloadStartedNanos;
  /**
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 최근 4초 구간의 (경과, 받은 양) 표본 창 — 남은 시간을
   * 이번 시도의 평균이 아니라 최근 속도로 낸다. 다운로드·재시도·진행 재시작(받은 양 0)마다 비운다.
   */
  private static final UpdateProgress.EtaWindow downloadEtaWindow =
      new UpdateProgress.EtaWindow();
  /**
   * v1.1.6/v1.1.7: one release check at a time, with the same callback handover as the download. A
   * screen recreated while a manual check ran used to lose the busy state, the guard and the
   * result (dialog / error) because the result was posted to the destroyed activity's callback.
   */
  private static final Object CHECK_LOCK = new Object();
  /**
   * v0.6.1 (PadCTS v1.3.16 parity): [다운로드 취소] 확인·플래그 설정, 다운로드 시작(플래그 초기화),
   * 워커 참조 등록, 결과 배달 완료(complete + take 시 플래그 해제)를 한 잠금으로 묶는다 — 취소가
   * begin/배달과 경합해도 새 다운로드의 취소 요청을 지우거나 cancelDownload 상태가 오래 남지 않는다.
   */
  private static final Object CANCEL_LOCK = new Object();
  /** v0.6.1: 다운로드 기록 읽기-수정-쓰기와 clearDownloadHistory가 함께 쓰는 잠금 — 지우기가 동시 append로 되살아나지 않는다. */
  private static final Object DOWNLOAD_HISTORY_LOCK = new Object();
  /**
   * v0.6.5 감사(DOWNLOAD_HISTORY_LOCK 패리티): 확인 기록 읽기-수정-쓰기(진행 중 확인 워커의 append 3곳)와
   * clearCheckHistory가 함께 쓰는 잠금 — 진행 중 확인이 끝나는 순간 [기록 지우기]를 누르면 워커가 지우기 전에 읽은
   * 이전 목록을 새 기록과 함께 다시 쓰여 지운 기록이 되살아나던 경합을 막는다.
   */
  private static final Object CHECK_HISTORY_LOCK = new Object();
  /**
   * v0.6.6 (v0.6.5 후보 3): [기록 지우기]로 지운 직후 한 번만 [되돌리기]로 복원하기 위한 메모리 보관 —
   * 지운 원문과 건수. 앱 프로세스가 살아 있는 동안만 유지한다(파일·prefs에 쓰지 않는다).
   */
  private static volatile String lastClearedCheckRaw = "";
  private static volatile int lastClearedCheckCount = 0;
  private static volatile String lastClearedDownloadRaw = "";
  private static volatile int lastClearedDownloadCount = 0;
  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): 대기 APK의 SHA-256 검증 결과 캐시 — 카드를 다시 그릴 때마다
   * 10 MB 파일을 다시 해시하지 않는다(경로·크기·수정 시각이 그대로면 기억한 결과를 재사용).
   */
  private static final AppUpdater.ShaMatchCache pendingShaCache = new AppUpdater.ShaMatchCache();
  /**
   * v0.6.4 (v0.6.3 후보 2): 대기 APK의 서명 키 지문·일치 상태 캐시 — 카드 재그리기마다
   * PackageManager.getPackageArchiveInfo를 두 번 묻지 않는다(경로·크기·수정 시각 키).
   */
  private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();
  /**
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 대기 APK의 매니페스트 메타(minSdk·버전 코드·이름·크기)
   * 캐시 — 카드를 다시 그릴 때마다 PackageManager.getPackageArchiveInfo로 아카이브를 다시 읽지 않는다.
   * 서명 캐시와 같은 한 번의 아카이브 읽기({@link #readPendingArchive})로 채워지고 함께 비운다.
   */
  private static final AppUpdater.PendingMetaCache pendingMetaCache = new AppUpdater.PendingMetaCache();
  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 대기 APK의 설치 호환성 필드(패키지명·서명 이력 지문·
   * 버전 코드) 캐시 — 카드가 이미 읽은 한 번의 아카이브 읽기({@link #readPendingArchive})를 설치 직전
   * 호환성 검사({@link #pendingInstallArchive})가 다시 읽지 않고 나눠 쓴다. 서명·메타 캐시와 함께 비운다.
   */
  private static final AppUpdater.InstallArchiveCache pendingInstallCache =
      new AppUpdater.InstallArchiveCache();

  private static final SingleFlight<CheckCallback> CHECK = new SingleFlight<>();
  /** True when the in-flight check came from a screen that showed the busy state (manual). */
  private static boolean checkAdoptable;

  interface CheckCallback {
    /** Called on the main thread. {@code release} is null when the check failed. */
    void onChecked(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error);
  }

  interface DownloadCallback {
    /** Called on the main thread; {@code ok} false means failure with a localized reason key. */
    void onDownloaded(
        boolean ok, String fileName, String sha256, String reasonKey, String detail);

    /**
     * v0.5.7: Called on the main thread right before the pause between download tries
     * ({@code retry} of {@code totalRetries}) — the UPDATE card shows {@code 다시 시도 1/2}.
     * A default so existing one-method callbacks keep working.
     */
    default void onRetry(int retry, int totalRetries) {}

    /**
     * v0.5.9: called on the main thread with throttled download progress — bytes written so far
     * and the Content-Length total (≤0 when the response declared none). Delivered to whichever
     * screen currently owns the download callback (a recreated screen adopted it), so the progress
     * line keeps moving after recreation instead of freezing at the recreated snapshot.
     */
    default void onDownloadProgress(long bytesRead, long totalBytes) {}
  }

  /** v0.5.8: true from [다운로드 취소] until the worker finishes — progress stays frozen as "취소하는 중…". */
  static boolean isDownloadCancelling() {
    return downloadCanceling;
  }

  /**
   * v0.5.7: [다운로드 취소] — interrupts the download worker thread so the retry pause wakes
   * immediately (and the body loop stops at its next chunk). The worker ends with detail
   * {@code interrupted}, removes only its own regular {@code .part} file and leaves any earlier
   * verified APK untouched. False when no download is in flight.
   */
  static boolean cancelDownload() {
    // v0.6.1 (PadCTS v1.3.16 parity): re-check busy/delivering, set the flags and interrupt the worker
    // under CANCEL_LOCK — deliver()/take() clear them under the same lock, so a cancel arriving right
    // as the worker finishes either wins (handled as CANCEL_TOO_LATE) or is refused with no stale flag.
    synchronized (CANCEL_LOCK) {
      return cancelLocked();
    }
  }

  /** v0.6.1: [다운로드 취소]의 확인과 플래그 설정은 {@link #CANCEL_LOCK} 안에서 한다. */
  private static boolean cancelLocked() {
    if (!DOWNLOAD.isBusy() || DOWNLOAD.isDelivering()) return false;
    if (!downloadCancelRequested) cancelRequestedNanos = System.nanoTime();
    downloadCancelRequested = true;
    downloadCanceling = true;
    final Thread t = downloadWorker;
    if (t != null) t.interrupt();
    return true;
  }

  /** v0.5.8: 취소 소요 시간을 기록한다(음수·역행·1시간 초과는 0) — 진단 본문의 '다운로드 취소' 줄. */
  static void recordCancelElapsed(Context app, long startNanos, long endNanos) {
    long ms = UpdateHistory.elapsedSince(startNanos, endNanos);
    lastCancelElapsedMs = ms;
    lastCancelRecorded = true;
    if (app == null) return;
    try {
      prefs(app).edit().putLong(KEY_LAST_CANCEL_MS, ms).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.5.8: 마지막 취소 소요 시간(ms). 이번 프로세스 기록이 있으면 그것을, 없으면 저장값(범위 밖·손상은 0)을 읽는다. */
  static long lastCancelMs(Context c) {
    if (lastCancelRecorded) return UpdateHistory.cleanElapsed(lastCancelElapsedMs);
    return UpdateHistory.cleanElapsed(num(c, KEY_LAST_CANCEL_MS, 0L));
  }

  /** v0.5.9: 새 다운로드 시작 — 진행률 스냅샷을 0바이트·전체 크기 모름·재시도 0으로 되돌린다. */
  static void resetDownloadProgress() {
    downloadStartedNanos = System.nanoTime();
    // v0.6.6: 새 다운로드는 빈 최근 4초 창에서 시작한다.
    downloadEtaWindow.reset();
    downloadProgress = new DownloadProgress(0L, -1L, 0, 0);
  }

  /**
   * v0.5.9: 받은 양·전체 크기를 스냅샷에 기록한다(재시도 번호는 그대로 둔다).
   * v0.6.6: 진행 이벤트마다 최근 4초 창({@link UpdateProgress.EtaWindow})에 (받은 양, 시도 경과 ms) 표본을
   * 넣는다 — 받은 양 0으로 다시 시작하면 시계와 창도 비운다.
   */
  static void noteDownloadProgress(long done, long total) {
    // v0.6.2: 새 시도의 첫 진행(받은 양 0)에서 ETA 기준 시각을 다시 잡는다 — 재시도 대기 시간 제외.
    if (done <= 0L) {
      downloadStartedNanos = System.nanoTime();
      downloadEtaWindow.reset();
    }
    DownloadProgress p = downloadProgress;
    long d = Math.max(0L, done);
    long t = total > 0L ? total : -1L;
    long elapsed = UpdateHistory.elapsedSince(downloadStartedNanos, System.nanoTime());
    downloadEtaWindow.add(d, elapsed);
    downloadProgress = new DownloadProgress(d, t, p.retry, p.retryMax);
  }

  /**
   * v0.5.9: 재시도 시작 전 — 받은 양을 0으로 되돌리고 재시도 번호(retry/total)를 기억한다.
   * v0.6.6: 재시도 대기 시간은 전송 시간이 아니다 — 남은 시간 시계와 최근 4초 창을 이번 시도 것으로 비운다.
   */
  static void noteDownloadRetry(int retry, int totalRetries) {
    int tries = Math.max(1, totalRetries);
    int r = Math.max(1, Math.min(retry, tries));
    downloadProgress = new DownloadProgress(0L, -1L, r, tries);
    downloadStartedNanos = System.nanoTime();
    downloadEtaWindow.reset();
  }

  /**
   * v0.5.9: UPDATE 카드 진행 줄 — 취소 중이면 "취소하는 중…", 아니면 스냅샷의 진행률·재시도 번호를
   * {@link UpdateProgress#progressLine}으로 만든다. 화면이 재생성돼도 이 값을 그대로 읽어 이어 보여 준다.
   * v0.6.6: 남은 시간은 최근 4초 창({@link UpdateProgress.EtaWindow})에 이번 시도의 현재 경과 시간을 넘겨
   * 낸다 — 진행 표본 없이 멈춰 있어도 남은 시간이 늘어난다(멈춤 반영).
   */
  static String downloadProgressText() {
    DownloadProgress p = downloadProgress;
    long start = downloadStartedNanos;
    long elapsedNow = start == 0L ? 0L : UpdateHistory.elapsedSince(start, System.nanoTime());
    return UpdateProgress.progressLine(downloadCanceling, p.retry, p.retryMax, p.done, p.total, downloadEtaWindow, elapsedNow);
  }

  /**
   * v0.6.2 (PadCTS v1.3.15 parity): 지금 진행 스냅샷의 TalkBack 낭독 버킷 — 전체 크기를 알면 10%마다,
   * 모르면 1 MB마다 바뀐다({@link UpdateProgress#announceBucket}). 화면은 이 값이 바뀔 때만
   * contentDescription을 바꿔 TalkBack이 64 KB 조각마다 읽지 않게 한다.
   */
  static int downloadAnnounceBucket() {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.announceBucket(p.done, p.total);
  }

  /**
   * v0.6.0: UPDATE 카드 가로 진행 막대 상태 — {@link UpdateProgress#barState}에 지금 스냅샷과
   * {@code downloadCanceling}을 넘긴다. {@code active}는 화면이 아는 다운로드 진행 여부다. 0~100이면
   * 결정적 막대, -1이면 전체 크기 모름(indeterminate), -2면 숨김(취소·완료·실패).
   */
  static int downloadProgressBarState(boolean active) {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.barState(active, downloadCanceling, p.done, p.total);
  }

  /** v0.5.9: 최근 다운로드 결과(성공·취소·실패 — 시각·파일·사유) 최대 3건, 최신 순. 손상 값은 빈 목록. */
  static List<DownloadHistory.Record> downloadHistory(Context c) {
    return DownloadHistory.parse(str(c, KEY_DOWNLOAD_HISTORY, ""));
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면 재생성 뒤 [되돌리기] 확인 창을 다시 띄워도 되는지 —
   * 보관분이 있고 건수 > 0 · 그사이 새 다운로드 기록이 없어 저장된 기록이 비어 있을 때만 복원 건수를 돌려준다(아니면 0).
   * clearDownloadHistory·undoClearDownloadHistory와 같은 {@code DOWNLOAD_HISTORY_LOCK} 안에서 확인한다.
   */
  static int undoableDownloadHistoryCount(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        if (!DownloadHistory.canUndo(
            lastClearedDownloadRaw,
            lastClearedDownloadCount,
            SafePrefs.getString(sp.getAll(), KEY_DOWNLOAD_HISTORY, ""))) {
          return 0;
        }
        if (!downloadHistory(c).isEmpty()) return 0;
        return lastClearedDownloadCount;
      } catch (RuntimeException e) {
        return 0;
      }
    }
  }

  /** v0.5.9: 최근 다운로드 기록만 지운다(받아 둔 업데이트·확인 기록·취소 ms는 그대로). 손상 prefs 가드. */
  static void clearDownloadHistory(Context c) {
    // v0.6.1: 지우기와 worker의 기록 append가 같은 DOWNLOAD_HISTORY_LOCK을 잡아 동시 append로 지운 기록이 되살아나지 않는다.
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      try {
        // v0.6.6 (v0.6.5 후보 3): 지우기 전 원문을 메모리에 한 번만 보관해 [되돌리기]로 복원할 수 있게 한다.
        String before = str(c, KEY_DOWNLOAD_HISTORY, "");
        lastClearedDownloadRaw = before;
        lastClearedDownloadCount = before.isEmpty() ? 0 : DownloadHistory.parse(before).size();
        prefs(c).edit().remove(KEY_DOWNLOAD_HISTORY).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v0.6.6 (v0.6.5 후보 3): [다운로드 기록 지우기]로 지운 기록을 한 번만 되돌린다 — 그사이 새 기록이 생겼으면
   * 덮어쓰지 않고 false. 성공하면 true.
   */
  static boolean undoClearDownloadHistory(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      String stash = lastClearedDownloadRaw;
      lastClearedDownloadRaw = "";
      lastClearedDownloadCount = 0;
      if (c == null || stash == null || stash.isEmpty()) return false;
      try {
        SharedPreferences sp = prefs(c);
        if (!SafePrefs.getString(sp.getAll(), KEY_DOWNLOAD_HISTORY, "").isEmpty()) return false;
        sp.edit().putString(KEY_DOWNLOAD_HISTORY, stash).apply();
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  /** v0.6.6: 방금 지운 다운로드 기록 건수(되돌리기 확인 창에 쓴다) — 없으면 0. */
  static int clearedDownloadHistoryCount() {
    return lastClearedDownloadCount;
  }

  /**
   * v0.5.9: 진행률 갱신을 지금 다운로드 콜백을 소유한 화면(재생성된 새 화면이면 adopt된 화면)으로
   * 메인 스레드에서 보낸다. 원래 화면의 진행 리스너는 재생성 뒤 alive()가 false라 더 이상 UI를 못
   * 그리므로, 스냅샷과 함께 이 경로로 새 화면에 계속 전달한다. 메인 루퍼 게시 실패는 무시.
   */
  private static void deliverProgress(final long bytesRead, final long totalBytes) {
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              DownloadCallback target = DOWNLOAD.peek();
              if (target != null) target.onDownloadProgress(bytesRead, totalBytes);
            }
          });
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.5.9: 다운로드 결과를 최근 3건 구조화 이력에 한 번만 저장한다(성공·취소·실패 — 시각·파일·사유).
   * 워커 스레드에서 결과 전달 직전에 불리므로 화면이 재생성돼 adopt된 새 화면으로 결과가 가도 이력은
   * 남는다. 손상된 prefs·쓰기 실패는 다운로드 결과를 뒤집지 않는다.
   * v0.6.1: 소요 시간(ms)·기대/실제 SHA-256 앞 hex·단일 finishedAt 타임스탬프를 같은 기록에 넣고,
   * 읽기-수정-쓰기를 {@link #DOWNLOAD_HISTORY_LOCK}으로 감는다(clear와의 경합 방지).
   */
  private static void recordDownloadOutcome(
      Context app, boolean ok, String file, String reasonKey, String detail,
      long elapsedMs, String shaExpected, String shaActual, long finishedAt) {
    if (app == null) return;
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(app);
        String result = DownloadHistory.resultCode(ok, reasonKey, detail);
        if (result.isEmpty()) return;
        String raw = SafePrefs.getString(sp.getAll(), KEY_DOWNLOAD_HISTORY, "");
        String next = DownloadHistory.append(raw, result, finishedAt, elapsedMs,
            file == null ? "" : file, detail == null ? "" : detail,
            shaExpected == null ? "" : shaExpected, shaActual == null ? "" : shaActual);
        sp.edit().putString(KEY_DOWNLOAD_HISTORY, next).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /** True while a download+verify is running in this process (v1.1.5). */
  static boolean isDownloadInFlight() {
    return DOWNLOAD.isBusy();
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight download (v1.1.5).
   * Returns false when no download is running, so the caller leaves its busy state alone.
   */
  static boolean adoptDownload(DownloadCallback cb) {
    return DOWNLOAD.adopt(cb);
  }

  /** True while a manual release check is running in this process (v1.1.6). */
  static boolean isCheckInFlight() {
    synchronized (CHECK_LOCK) {
      return CHECK.isBusy() && checkAdoptable;
    }
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight manual check
   * (v1.1.6). Returns false when no adoptable check is running, so the caller leaves its busy
   * state alone. A quiet automatic check keeps its original callback (it showed no busy state).
   */
  static boolean adoptCheck(CheckCallback cb) {
    synchronized (CHECK_LOCK) {
      if (!CHECK.isBusy() || !checkAdoptable) return false;
      return CHECK.adopt(cb);
    }
  }

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  // v0.1.4: SharedPreferences.getXxx는 저장된 타입이 다르면 ClassCastException으로 앱을 죽인다.
  // getAll() 맵과 SafePrefs로 읽어 타입이 어긋난 값은 기본값으로 돌린다.
  private static String str(Context c, String key, String fallback) {
    return SafePrefs.getString(prefs(c).getAll(), key, fallback);
  }

  private static boolean flag(Context c, String key, boolean fallback) {
    return SafePrefs.getBoolean(prefs(c).getAll(), key, fallback);
  }

  private static long num(Context c, String key, long fallback) {
    return SafePrefs.getLong(prefs(c).getAll(), key, fallback);
  }

  // ---------------------------------------------------------------- state

  static long lastCheckedMs(Context c) {
    return num(c, KEY_LAST_CHECK, 0L);
  }

  static String latestVersion(Context c) {
    return str(c, KEY_LATEST_VERSION, "");
  }

  static String latestName(Context c) {
    return str(c, KEY_LATEST_NAME, "");
  }

  static String latestBody(Context c) {
    return str(c, KEY_LATEST_BODY, "");
  }

  /** v0.4.6: 마지막 확인이 알려 준 APK 자산 크기(바이트). 모르면 0. */
  static long latestApkSize(Context c) {
    long v = num(c, KEY_LATEST_SIZE, 0L);
    // v0.5.0 교차 패치: 0·음수·상한(MAX_ASSET_BYTES) 초과는 저장된 값이라도 믿지 않는다.
    return AppUpdater.isValidAssetSize(v) ? v : 0L;
  }

  /** v0.4.6: 캐시에 받아 둔 검증된 대기 APK 파일에서 읽은 메타데이터(네트워크·설치 없이). */
  static final class PendingMeta {
    final int minSdk;
    final long versionCode;
    final String versionName;
    final long sizeBytes;

    PendingMeta(int minSdk, long versionCode, String versionName, long sizeBytes) {
      this.minSdk = minSdk;
      this.versionCode = versionCode;
      this.versionName = versionName == null ? "" : versionName;
      this.sizeBytes = sizeBytes;
    }
  }

  /**
   * v0.4.6 (PadCTS v1.3.0·NextStop v0.1.22 교차 패치): 대기 APK의 매니페스트 메타(minSdk·버전 코드·이름)와
   * 바이트 크기를 PackageManager.getPackageArchiveInfo로 읽는다. 안전한 이름이 아니거나 파일이 없으면
   * null, 플랫폼이 읽지 못한 항목은 0/""로 둔다.
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 결과를 {@link #pendingMetaCache}(경로·크기·수정 시각 키)에
   * 기억하고, 캐시 미스에서는 {@link #pendingSignerCache}와 같은 한 번의 아카이브 읽기를 나눠 쓴다 —
   * 카드 한 번 그리기에 아카이브를 지문·서명 비교·메타로 세 번 읽던 것을 한 번으로 줄인다.
   */
  static PendingMeta pendingMeta(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    AppUpdater.PendingMeta hit = pendingMetaCache.get(f);
    if (hit != null) return new PendingMeta(hit.minSdk, hit.versionCode, hit.versionName, hit.sizeBytes);
    // v0.6.3: 링크·특수 파일은 PackageManager에 넘기지 않는다(NOFOLLOW 속성 확인).
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    PendingArchive archive = readPendingArchive(c, f);
    pendingSignerCache.put(f, archive.fingerprint, archive.state);
    pendingMetaCache.put(f, archive.meta);
    pendingInstallCache.store(f, archive.install);
    return new PendingMeta(
        archive.meta.minSdk, archive.meta.versionCode, archive.meta.versionName, archive.meta.sizeBytes);
  }

  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 대기 APK의 설치 호환성 필드(패키지명·서명 이력
   * 지문·버전 코드). {@link #pendingInstallCache}에 기억된 값이 있으면 아카이브를 다시 읽지 않고 그대로
   * 돌려주고, 미스에서는 서명·메타 캐시와 같은 한 번의 {@link #readPendingArchive}로 세 캐시를 함께 채운다.
   * 안전하지 않은 이름·없는 파일·심볼릭 링크·특수 파일은 null.
   */
  static AppUpdater.InstallArchive pendingInstallArchive(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    if (pendingInstallCache.matches(f)) return pendingInstallCache.value();
    // v0.6.3: 링크·특수 파일은 PackageManager에 넘기지 않는다(NOFOLLOW 속성 확인).
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    PendingArchive archive = readPendingArchive(c, f);
    pendingSignerCache.put(f, archive.fingerprint, archive.state);
    pendingMetaCache.put(f, archive.meta);
    pendingInstallCache.store(f, archive.install);
    return archive.install;
  }

  static String latestUrl(Context c) {
    // v0.4.5 (PadCTS v1.2.8 교차 패치): 예전 버전이 검증 없이 저장한 html_url도 읽을 때 다시 검증한다 —
    // https GitHub 호스트가 아니거나 백슬래시·제어 문자가 섞였으면 빈 문자열(고정 릴리스 주소로 대체).
    String url = str(c, KEY_LATEST_URL, "");
    return AppUpdater.isSafeWebUrl(url) && AppUpdater.isAllowedCheckUrl(url) ? url : "";
  }

  /**
   * True when the latest known release is still newer than the installed version. v1.1.2: once
   * the update has been installed the stale flag is cleared here, instead of the card claiming
   * "new version v1.1.2 available (current v1.1.2)" until the next daily check (up to 24h).
   */
  static boolean available(Context c) {
    if (!flag(c, KEY_AVAILABLE, false)) return false;
    String latest = latestVersion(c);
    if (latest.isEmpty()) return false;
    if (!AppUpdater.isNewer(currentVersion(c), latest)) {
      // v0.5.5 감사(PadCTS v1.3.10·NextStop v0.1.29 교차 패치): 카드 렌더마다 부르는 곳이라
      // 손상된 prefs 파일이 edit()에서 던져도 UPDATE 카드가 죽지 않게 가드한다.
      try {
        prefs(c).edit().putBoolean(KEY_AVAILABLE, false).apply();
      } catch (RuntimeException ignored) {
      }
      return false;
    }
    return true;
  }

  /** True while the user went to the install-permission settings and the install continues on return. */
  static boolean waitingInstallPermission(Context c) {
    return flag(c, KEY_WAIT_INSTALL, false);
  }

  /** Persisted so returning from Settings still continues the install after the activity was recreated. */
  static void setWaitingInstallPermission(Context c, boolean waiting) {
    try {
      prefs(c).edit().putBoolean(KEY_WAIT_INSTALL, waiting).apply();
    } catch (RuntimeException ignored) {
    }
  }

  static String lastError(Context c) {
    return str(c, KEY_LAST_ERROR, "");
  }

  static String snoozedVersion(Context c) {
    return str(c, KEY_SNOOZE_VERSION, "");
  }

  /** [나중에]: holds back the automatic prompt for this version for 24 hours. */
  static void snoozeVersion(Context c, String version) {
    try {
      prefs(c)
          .edit()
          .putString(KEY_SNOOZE_VERSION, version == null ? "" : version)
          .putLong(KEY_SNOOZE_UNTIL, System.currentTimeMillis() + AppUpdater.SNOOZE_MS)
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  static boolean isSnoozed(Context c, String version) {
    return AppUpdater.snoozeActive(
        version,
        str(c, KEY_SNOOZE_VERSION, ""),
        num(c, KEY_SNOOZE_UNTIL, 0L),
        System.currentTimeMillis());
  }

  static boolean shouldAutoCheck(Context c) {
    return AppUpdater.shouldAutoCheck(
        lastCheckedMs(c),
        flag(c, KEY_LAST_OK, true),
        System.currentTimeMillis());
  }

  /** Whether the last recorded release check succeeded (defaults to true before any check). */
  static boolean lastCheckOk(Context c) {
    return flag(c, KEY_LAST_OK, true);
  }

  /** v1.2: the "update popup on launch" toggle (stored under UpdatePopup.KEY_ENABLED, default ON). */
  static boolean popupEnabled(Context c) {
    // getAll() is type-safe: a stray non-string value can never throw ClassCastException here.
    Object value = prefs(c).getAll().get(UpdatePopup.KEY_ENABLED);
    return UpdatePopup.enabled(value == null ? null : String.valueOf(value));
  }

  static void setPopupEnabled(Context c, boolean enabled) {
    try {
      prefs(c).edit().putString(UpdatePopup.KEY_ENABLED, UpdatePopup.store(enabled)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** Installed app versionName, e.g. "1.0.0" (never null; "" when unreadable). */
  static String currentVersion(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      String v =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : pm.getPackageInfo(c.getPackageName(), 0).versionName;
      return v == null ? "" : v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /**
   * v0.6.10 감사(PadRemote v0.1.41 패리티): 설치된 앱의 versionCode는 프로세스 수명 동안 바뀌지 않는다
   * (재설치하면 프로세스가 새로 뜬다). v0.6.10부터 카드 렌더마다 대기 APK 사전 안내에 쓰이므로 한 번 읽은
   * 양수 값을 기억하고, 읽기 실패(0)는 캐시하지 않고 다음 호출에 다시 시도한다.
   */
  private static volatile long installedVersionCodeCache = 0L;

  /**
   * v0.5.3: 설치된 앱의 versionCode(진단 본문의 기기 줄에 쓴다). 읽지 못하면 0.
   */
  static long currentVersionCode(Context c) {
    long cached = installedVersionCodeCache;
    if (cached > 0L) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info = Build.VERSION.SDK_INT >= 33
          ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
          : pm.getPackageInfo(c.getPackageName(), 0);
      long code = info.getLongVersionCode();
      if (code > 0L) installedVersionCodeCache = code;
      return code;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return 0L;
    }
  }

  /** True when a verified APK is waiting in cache/updates to be installed. */
  static String pendingApk(Context c) {
    String name = str(c, KEY_PENDING_APK, "");
    boolean safe = UpdateProvider.isSafeName(name);
    File pendingFile = safe ? new File(UpdateProvider.updatesDir(c), name) : null;
    // v0.1.5: 이름만 있고 0바이트·잘린(손상) APK이거나 심볼릭 링크는 설치 화면을 열기 전에 걸러 낸다.
    // (File.isFile()은 링크를 따라가므로 apkFileIntact가 링크를 먼저 거부한다.)
    boolean exists = pendingFile != null && AppUpdater.apkFileIntact(pendingFile);
    // v1.1.6: a recorded name whose file is gone (cache cleared, file deleted) or that is not a
    // safe name is forgotten together with its SHA key — not only the stale installed version.
    int state = AppUpdater.pendingState(name, safe, exists, currentVersion(c));
    if (state == AppUpdater.PENDING_CLEAR) {
      // v0.5.5 감사: 카드 렌더 경로 — 손상된 prefs가 던져도 카드를 죽이지 않는다.
      try {
        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
      } catch (RuntimeException ignored) {
      }
      // v0.6.3: 남아 있던 대기 기록을 지운 뒤에는 SHA 캐시도 비운다.
      pendingShaCache.clear();
      // v0.6.4: 서명 캐시도 함께 비운다.
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      // v0.0.8: 설치한 버전의 APK·안전하지 않은 이름·사라진 파일 → 남은 오래된 APK·.part도 정리한다.
      cleanupStaleApks(c);
      return "";
    }
    if (state == AppUpdater.PENDING_USE) {
      // v0.0.4: the cache file may have been corrupted or swapped after it was verified. Check its
      // SHA-256 against the digest recorded at download time and delete a corrupt APK instead of
      // offering an install that would fail in the system installer.
      // v0.0.8: 기록된 SHA가 없거나 64자 hex가 아니면 검증할 수 없는 APK다 — 설치 안내에 쓰지 않고 지운다.
      String sha = str(c, KEY_PENDING_SHA, "");
      File pending = new File(UpdateProvider.updatesDir(c), name);
      if (!AppUpdater.isSha256Hex(sha) || !pendingShaCache.matches(pending, sha)) {
        //noinspection ResultOfMethodCallIgnored
        pending.delete();
        pendingShaCache.clear();
        pendingSignerCache.clear();
        pendingMetaCache.clear();
        pendingInstallCache.clear();
        try {
          prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
        } catch (RuntimeException ignored) {
        }
        cleanupStaleApks(c);
        return "";
      }
      // v0.0.8: 검증된 이 APK만 남기고 지난 버전의 APK·중단된 .part를 정리한다(다운로드 중이면 건드리지 않음).
      cleanupStaleApks(c);
    }
    return state == AppUpdater.PENDING_USE ? name : "";
  }

  /**
   * v0.0.8: 대기 중인 APK(기록된 안전한 이름)만 남기고 cache/updates의 오래된 APK·.part·.sha256을 정리한다.
   * 다운로드가 진행 중이면 쓰고 있는 .part를 지울 수 있으므로 아무것도 하지 않는다.
   */
  static int cleanupStaleApks(Context c) {
    if (c == null || isDownloadInFlight()) return 0;
    String name = str(c, KEY_PENDING_APK, "");
    String keep = UpdateProvider.isSafeName(name) ? name : null;
    return AppUpdater.cleanupStaleApks(UpdateProvider.updatesDir(c), keep);
  }

  static String pendingSha(Context c) {
    if (pendingApk(c).isEmpty()) return "";
    return verifiedPendingSha(c);
  }

  /**
   * v0.6.2 감사: 이미 {@link #pendingApk(Context)}로 검증된 대기 APK의 SHA-256만 읽는다(파일 재해시 없음).
   * 10 MB APK를 카드 그리기 한 번에 세 번씩 해시하던 것을 한 번으로 줄인다 — pendingApkNow를 이미 아는
   * 화면이 같은 값에 쓰고, 저장된 값이 64자 hex가 아니면 빈 문자열.
   */
  static String verifiedPendingSha(Context c) {
    String sha = str(c, KEY_PENDING_SHA, "");
    return AppUpdater.isSha256Hex(sha) ? sha.toLowerCase(Locale.ROOT) : "";
  }

  /**
   * v0.6.1: 대기 APK 파일의 바이트 크기(파일이 없거나 안전하지 않은 이름·심볼릭 링크면 0).
   * 상세 다이얼로그의 대기 APK 요약(이름·용량·SHA-256)에 쓴다.
   */
  static long pendingSizeBytes(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return 0L;
    try {
      File f = new File(UpdateProvider.updatesDir(c), fileName);
      // v0.6.3: 심볼릭 링크·특수 파일은 크기를 읽지 않는다(NOFOLLOW 속성 확인).
      if (java.nio.file.Files.isSymbolicLink(f.toPath()) || !AppUpdater.isRegularNoFollow(f)) return 0L;
      return Math.max(0L, f.length());
    } catch (RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v0.6.1: [파일 지우기] — 받아 둔 대기 APK 파일과 pending prefs를 지우고 오래된 APK·.part를 정리한다.
   * 다운로드가 진행 중이면 지우지 않는다(false). 심볼릭 링크는 링크 자체만 지우며 대상을 따라가지 않고,
   * 안전하지 않은 이름·이미 사라진 파일도 기록만 지우고 true(정리됨)를 돌려준다.
   */
  static boolean deletePendingApk(Context c) {
    if (c == null || isDownloadInFlight()) return false;
    try {
      String name = str(c, KEY_PENDING_APK, "");
      boolean gone = true;
      if (UpdateProvider.isSafeName(name)) {
        File f = new File(UpdateProvider.updatesDir(c), name);
        try {
          boolean link = java.nio.file.Files.isSymbolicLink(f.toPath());
          if (link || f.isFile()) gone = f.delete();
          else if (f.exists()) gone = false; // 진짜 디렉터리·특수 파일은 건드리지 않는다
        } catch (RuntimeException ignored) {
          gone = false;
        }
      }
      try {
        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
      } catch (RuntimeException ignored) {
      }
      pendingShaCache.clear();
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      cleanupStaleApks(c);
      return gone;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** v0.4.9: 최근 업데이트 확인 결과 이력(최신 순, 최대 3건). 손상된 값은 빈 목록. */
  static List<UpdateHistory.Record> checkHistory(Context c) {
    return UpdateHistory.parse(str(c, KEY_CHECK_HISTORY, ""));
  }

  /** v0.5.1: 마지막 확인에 걸린 소요 시간(ms). 저장된 값이 범위 밖이거나 손상됐으면 0. */
  static long lastElapsedMs(Context c) {
    return UpdateHistory.cleanElapsed(num(c, KEY_LAST_ELAPSED, 0L));
  }

  /**
   * v0.5.1: 확인 기록 3줄만 지운다 — 마지막 확인 시각·결과·최신 버전 정보는 그대로 둔다.
   * v0.5.8 감사: 손상된 prefs 파일이 edit()에서 던져도 [기록 지우기]가 앱을 죽이지 않게 가드한다.
   * v0.6.5 감사: 진행 중 확인 워커의 기록 append와 같은 {@link #CHECK_HISTORY_LOCK}을 잡는다 —
   * 지우기 직전에 워커가 읽은 이전 목록이 새 기록과 함께 되살아나지 않는다(DOWNLOAD_HISTORY_LOCK 패리티).
   */
  static void clearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      try {
        // v0.6.6 (v0.6.5 후보 3): 지우기 전 원문을 메모리에 한 번만 보관해 [되돌리기]로 복원할 수 있게 한다.
        String before = str(c, KEY_CHECK_HISTORY, "");
        lastClearedCheckRaw = before;
        lastClearedCheckCount = before.isEmpty() ? 0 : UpdateHistory.parse(before).size();
        prefs(c).edit().remove(KEY_CHECK_HISTORY).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v0.6.6 (v0.6.5 후보 3): [기록 지우기]로 지운 확인 기록을 한 번만 되돌린다 — 지운 뒤 새 확인 기록이
   * 쌓이지 않았고 보관한 원문이 있으면 그대로 다시 쓴다. 성공하면 true.
   */
  static boolean undoClearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      String stash = lastClearedCheckRaw;
      lastClearedCheckRaw = "";
      lastClearedCheckCount = 0;
      if (c == null || stash == null || stash.isEmpty()) return false;
      try {
        SharedPreferences sp = prefs(c);
        // 그사이 새 기록이 생겼으면 덮어쓰지 않는다.
        if (!SafePrefs.getString(sp.getAll(), KEY_CHECK_HISTORY, "").isEmpty()) return false;
        sp.edit().putString(KEY_CHECK_HISTORY, stash).apply();
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  /** v0.6.6: 방금 지운 확인 기록 건수(되돌리기 확인 창에 쓴다) — 없으면 0. */
  static int clearedCheckHistoryCount() {
    return lastClearedCheckCount;
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면 재생성 뒤 [되돌리기] 확인 창을 다시 띄워도 되는지 —
   * 보관분이 있고 건수 > 0 · 그사이 새 확인 기록이 없어 저장된 기록이 비어 있을 때만 복원 건수를 돌려준다(아니면 0).
   * clearCheckHistory·undoClearCheckHistory와 같은 {@code CHECK_HISTORY_LOCK} 안에서 확인한다.
   */
  static int undoableCheckHistoryCount(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        if (!UpdateHistory.canUndo(
            lastClearedCheckRaw,
            lastClearedCheckCount,
            SafePrefs.getString(sp.getAll(), KEY_CHECK_HISTORY, ""))) {
          return 0;
        }
        return lastClearedCheckCount;
      } catch (RuntimeException e) {
        return 0;
      }
    }
  }

  // ---------------------------------------------------------------- check

  /**
   * Checks GitHub's latest release on a background thread and posts {@link CheckCallback} to the
   * main thread. A failed automatic check (offline / 403) is recorded quietly and returns ok=false.
   *
   * <p>v1.1.6: only one check runs at a time; a caller arriving while one is in flight takes over
   * the completion callback (same handover as {@link #adoptDownload}), so a recreated screen gets
   * the result instead of the destroyed one. Any unchecked failure is reported as a failed check
   * and always clears the in-flight state.
   */
  static void check(final Context c, final CheckCallback cb) {
    startCheck(c, cb, true);
  }

  /**
   * Silent automatic check (daily launch check): shows no busy state, so a recreated screen does
   * not adopt it (v1.1.6). Shares the one-check-at-a-time slot with {@link #check}.
   */
  static void checkQuiet(final Context c, final CheckCallback cb) {
    startCheck(c, cb, false);
  }

  private static void startCheck(final Context c, final CheckCallback cb, boolean adoptable) {
    final Context app = c.getApplicationContext();
    synchronized (CHECK_LOCK) {
      if (!CHECK.begin(cb)) {
        // v0.5.5 감사: 수동 확인이 도는 중에 도착한 조용한 자동 확인(adoptable=false)이
        // CHECK.adopt(cb)로 수동 확인의 콜백을 가로채면 화면은 영원히 "확인 중…"에 갇힌다.
        // 수동 확인·재생성 화면(adoptable=true)만 콜백을 넘겨받고, 조용한 확인은 그냥 건너뛴다.
        if (adoptable) {
          CHECK.adopt(cb);
          checkAdoptable = true;
        }
        return;
      }
      checkAdoptable = adoptable;
    }
    try {
      CHECK_NET.execute(
          new Runnable() {
            @Override
            public void run() {
              boolean ok = false;
              AppUpdater.ReleaseInfo release = null;
              boolean newer = false;
              String error = null;
              // v0.5.1: 확인에 걸린 소요 시간(ms)을 이력·진단에 남긴다. v0.5.6: 벽시계가 아니라 단조 시계(nanoTime)로 재어
              // 사용자가 시계를 바꿔도 소요 시간이 흔들리지 않게 한다(clock going backwards → 0).
              final long startedNanos = System.nanoTime();
              try {
                final AppUpdater.CheckResult r = AppUpdater.fetchLatest();
                final long now = System.currentTimeMillis();
                final long elapsed = UpdateHistory.elapsedSince(startedNanos, System.nanoTime());
                if (!r.ok) {
                  error = r.error;
                  try {
                    synchronized (CHECK_HISTORY_LOCK) {
                      prefs(app)
                          .edit()
                          .putLong(KEY_LAST_CHECK, now)
                          .putBoolean(KEY_LAST_OK, false)
                          .putString(KEY_LAST_ERROR, r.error)
                          .putLong(KEY_LAST_ELAPSED, UpdateHistory.cleanElapsed(elapsed))
                          .putString(KEY_CHECK_HISTORY, UpdateHistory.append(str(app, KEY_CHECK_HISTORY, ""), false, now, r.error, elapsed))
                          .apply();
                    }
                  } catch (RuntimeException ignored) {
                    // v0.5.3 (PadRemote v0.1.25·NextStop v0.1.27 교차 패치): 실패 기록 쓰기가 던져도 실제 사유(r.error)를
                    // 잃거나 바깥 catch로 튀지 않게 여기서 삼킨다 — 확인 슬롯은 아래 CHECK.complete()로 항상 풀린다.
                  }
                } else {
                  final String current = currentVersion(app);
                  newer = AppUpdater.isNewer(current, r.release.version);
                  ok = true;
                  release = r.release;
                  AppUpdater.Asset apkAsset = AppUpdater.pickApkAsset(r.release, r.release.version);
                  long apkSize = apkAsset == null ? 0L : AppUpdater.cleanAssetSize(apkAsset.size);
                  try {
                    synchronized (CHECK_HISTORY_LOCK) {
                      prefs(app)
                          .edit()
                          .putLong(KEY_LAST_CHECK, now)
                          .putString(KEY_LATEST_VERSION, r.release.version)
                          .putString(KEY_LATEST_NAME, r.release.name)
                          .putString(KEY_LATEST_BODY, r.release.body)
                          .putString(KEY_LATEST_URL, r.release.htmlUrl)
                          .putLong(KEY_LATEST_SIZE, apkSize)
                          .putBoolean(KEY_AVAILABLE, newer)
                          .putBoolean(KEY_LAST_OK, true)
                          .putString(KEY_LAST_ERROR, "")
                          .putLong(KEY_LAST_ELAPSED, UpdateHistory.cleanElapsed(elapsed))
                          .putString(KEY_CHECK_HISTORY, UpdateHistory.append(str(app, KEY_CHECK_HISTORY, ""), true, now, "", elapsed))
                          .apply();
                    }
                  } catch (RuntimeException ignored) {
                    // v0.5.5 감사: 성공 확인의 기록 쓰기가 던져도 성공 결과를 실패로 뒤집지 않는다.
                  }
                }
              } catch (Throwable t) {
                error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                // v0.2.8: CheckResult로 돌아오지 않는 예기치 않은 오류도 실패로 기록해야 다음 실행이
                // 15분 뒤 재시도한다(예전에는 이 기록이 빠져 마지막 성공 시각이 그대로 남았다).
                ok = false;
                release = null;
                newer = false;
                final long failedAt = System.currentTimeMillis();
                final long failedElapsed = UpdateHistory.elapsedSince(startedNanos, System.nanoTime());
                try {
                  // v0.4.9: 예기치 않은 런타임 예외도 실패 시각·last_ok=false·사유를 남기고,
                  // 확인 기록 3줄 이력에도 같은 결과를 더한다(성공 이력만 남아 오해를 사지 않게).
                  // v0.5.3 (PadRemote v0.1.25·NextStop v0.1.27 교차 패치): 이 실패 기록 쓰기의 RuntimeException도
                  // 여기서 삼킨다 — 밖으로 튀면 CHECK.complete()를 건너뛰어 확인 슬롯이 영구히 잠긴다.
                  synchronized (CHECK_HISTORY_LOCK) {
                    prefs(app)
                      .edit()
                      .putLong(KEY_LAST_CHECK, failedAt)
                      .putBoolean(KEY_LAST_OK, false)
                      .putString(KEY_LAST_ERROR, error)
                      .putLong(KEY_LAST_ELAPSED, UpdateHistory.cleanElapsed(failedElapsed))
                      .putString(KEY_CHECK_HISTORY, UpdateHistory.append(str(app, KEY_CHECK_HISTORY, ""), false, failedAt, error, failedElapsed))
                      .apply();
                  }
                } catch (RuntimeException ignored) {
                }
              }
              // v1.1.7: the flight stays adoptable (DELIVERING) until the main-thread take, so a
              // screen recreated between the end of the fetch and this delivery still gets it.
              CHECK.complete();
              final boolean fOk = ok;
              final AppUpdater.ReleaseInfo fRelease = release;
              final boolean fNewer = newer;
              final String fError = error;
              try {
                MAIN.post(
                    new Runnable() {
                      @Override
                      public void run() {
                        final CheckCallback target;
                        synchronized (CHECK_LOCK) {
                          target = CHECK.take();
                          checkAdoptable = false;
                        }
                        if (target != null) target.onChecked(fOk, fRelease, fNewer, fError);
                      }
                    });
              } catch (RuntimeException e) {
                // v0.5.5 감사: 메인 루퍼가 죽어 게시가 던지면 슬롯을 즉시 되돌린다(영구 잠금 방지).
                synchronized (CHECK_LOCK) {
                  CHECK.reset();
                  checkAdoptable = false;
                }
              }
            }
          });
    } catch (RuntimeException e) {
      // v0.5.5 감사: 작업 큐가 거절(셧다운·메모리 부족)해도 확인 슬롯을 끊고 실패를 전한다 —
      // 예전에는 슬롯이 RUNNING에 갇혀 버튼이 모든 화면에서 "확인 중…"으로 잠겼다.
      synchronized (CHECK_LOCK) {
        CHECK.reset();
        checkAdoptable = false;
      }
      final String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      try {
        cb.onChecked(false, null, false, err);
      } catch (RuntimeException ignored) {
      }
    }
  }

  // ---------------------------------------------------------------- download + verify

  /**
   * Downloads the release APK, resolves the expected SHA-256 (API digest or the .sha256 asset),
   * verifies it, and writes the verified APK to {@code cache/updates/PayCal-<version>.apk}.
   * v0.5.6: the APK streams into {@code <name>.part} through {@link AppUpdater#downloadVerified}
   * (up to 3 tries) and is renamed to the pending APK only after size, SHA-256 and APK structure
   * all pass — no {@code .part} remains after success or failure.
   */
  static void downloadAndVerify(
      final Context c, final AppUpdater.ReleaseInfo release, final String version, final DownloadCallback cb) {
    downloadAndVerify(c, release, version, cb, null);
  }

  /**
   * v0.3.0: 진행 콜백({@link AppUpdater.ProgressListener})을 받는 본체. 내려받는 동안 받은 양·전체 크기를
   * 알려 UPDATE 카드가 퍼센트를 보여 줄 수 있다. 콜백은 네트워크 스레드에서 불린다.
   */
  static void downloadAndVerify(
      final Context c,
      final AppUpdater.ReleaseInfo release,
      final String version,
      final DownloadCallback cb,
      final AppUpdater.ProgressListener progress) {
    final Context app = c.getApplicationContext();
    // v1.1.5: record the in-flight download before the background work starts, so a screen
    // recreated while it runs can adopt the completion callback (see adoptDownload).
    // v1.1.7: one download at a time — a duplicate request hands its callback over instead of
    // queuing a second transfer that would deliver its result to the wrong callback.
    // v0.6.1 (PadCTS v1.3.16 parity): begin() and the flag reset share CANCEL_LOCK with
    // cancelDownload(), so a cancel landing right after begin() can never be wiped by this reset.
    synchronized (CANCEL_LOCK) {
      if (!DOWNLOAD.begin(cb)) {
        DOWNLOAD.adopt(cb);
        return;
      }
      downloadCancelRequested = false;
      downloadCanceling = false;
      cancelRequestedNanos = 0L;
    }
    // v0.5.9: 진행률 스냅샷은 화면과 무관하게 UpdateCenter가 먼저 갱신한다 — 화면이 재생성돼도
    // adopt된 새 화면이 마지막 진행률(%)을 이어 보여 줄 수 있다. 원래 리스너(null 가능)에게도 그대로 전달.
    final AppUpdater.ProgressListener progressSnapshot =
        new AppUpdater.ProgressListener() {
          @Override
          public void onProgress(long done, long total) {
            noteDownloadProgress(done, total);
            deliverProgress(done, total);
            if (progress != null) progress.onProgress(done, total);
          }
        };
    // v0.5.7: a new download starts uncancelled. The worker thread reference is set inside run().
    // v0.5.9: 새 다운로드는 0바이트·재시도 0에서 시작한다(지난 다운로드의 100%가 남지 않게).
    resetDownloadProgress();
    try {
      NET.execute(
        new Runnable() {
          @Override
          public void run() {
            // v0.5.7: [다운로드 취소] interrupts this thread; the finally below always clears the
            // interrupt flag so the pooled single-thread executor stays reusable.
            final Thread self = Thread.currentThread();
            synchronized (CANCEL_LOCK) {
              downloadWorker = self;
            }
            boolean ok = false;
            String outFile = null;
            String sha = null;
            String reasonKey = null;
            String detail = null;
            // v0.6.1: SHA-256 실패의 기대/실제 앞 hex(다른 결과는 빈 문자열) — 실패 상세의 SHA 앞부분 요약용.
            String shaExpected = "";
            String shaActual = "";
            // v0.6.1: 다운로드 소요 시간(ms)을 단조 시계로 잰다 — 평균 소요 ms 통계에 쓴다.
            final long startedNanos = System.nanoTime();
            try {
              // v0.5.7: cancelled before the worker started — no connection is opened.
              if (downloadCancelRequested) {
                reasonKey = "update_download_failed";
                detail = "interrupted";
              }
              final AppUpdater.Asset apk = downloadCancelRequested ? null : AppUpdater.pickApkAsset(release, version);
              if (downloadCancelRequested) {
                reasonKey = "update_download_failed";
                detail = "interrupted";
              } else if (apk == null || apk.url.isEmpty()) {
                reasonKey = "update_download_failed";
                detail = "APK asset not found";
              } else {
                // v0.5.6 (NextStop v0.1.30·PadFont v1.3.8 교차 패치): APK를 메모리에 통째로 받아 두지 않고
                // cache/updates/<name>.part 로 스트리밍하며 최대 3회(800/1,600 ms) 재시도한다. 예전에는 원격
                // 자산 크기·Content-Length를 확인하지 않았고 20 MB 상한만 있었다.
                // v1.1.2: use both SHA-256 sources. The API digest and the release's .sha256
                // asset are independent; when both exist they must agree before anything is
                // installed (parity with PadFont v1.1.1). The fallback path has no API digest,
                // so the .sha256 asset is its only source.
                String apiDigest = AppUpdater.expectedSha(apk, null);
                String shaFileText = null;
                // v0.6.3 (SmoothOS v0.5.7 parity): .sha256 자산을 받았는데 내용 자체가 손상된 경우의 원인
                // (len65·name·two·empty·format) — 받지 못한 경우(shaFileText null)와 구분한다.
                String shaAssetCause = "";
                AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(release, apk);
                if (shaAsset != null && !shaAsset.url.isEmpty()) {
                  byte[] shaBytes = AppUpdater.downloadBytes(shaAsset.url);
                  if (shaBytes != null) {
                    shaFileText =
                        new String(shaBytes, java.nio.charset.Charset.forName("UTF-8"));
                    shaAssetCause = AppUpdater.parseSha256Asset(shaFileText).cause;
                  }
                }
                String expected = AppUpdater.reconcileSha(apiDigest, shaFileText);
                if (expected == null) {
                  // v0.6.2 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): API digest와 .sha256 자산이 서로 다른 것은
                  // 파일 해시 불일치(SHA-256 mismatch)와 별개의 실패(digest-disagree)로 두고 두 발행 값을 남긴다.
                  String fromApi = AppUpdater.sha256Digest(apk.digest);
                  String fromFile = AppUpdater.parseSha256Text(shaFileText);
                  if (fromApi != null && fromFile != null && !fromApi.equals(fromFile)) {
                    reasonKey = "update_digest_failed";
                    detail = "digest-disagree";
                    shaExpected = fromApi;
                    shaActual = fromFile;
                  } else if (fromApi == null && !shaAssetCause.isEmpty()) {
                    // v0.6.3 (SmoothOS v0.5.7 parity): API 다이제스트가 없어 .sha256 자산이 유일한 출처인데 그 파일
                    // 내용이 손상됐다 — 체크섬 파일 손상으로 따로 기록해 파일 SHA 불일치와 구분한다.
                    reasonKey = "update_sha_asset_failed";
                    detail = AppUpdater.SHA_ASSET_TOKEN + ":" + shaAssetCause;
                  } else {
                    reasonKey = "update_sha_failed";
                    detail = "no usable SHA-256";
                  }
                } else {
                  final String fileName =
                      AppUpdater.apkFileName(version.isEmpty() ? release.version : version);
                  long expectedSize = AppUpdater.cleanAssetSize(apk.size);
                  try {
                    // v0.5.6: .part에 받아 크기·SHA-256·APK 구조를 확인한 뒤에만 이름을 바꾼다(실패·성공 뒤 .part 없음).
                    // v0.5.7: 재시도 대기 전에 "다시 시도 1/2"를 지금 화면의 콜백에 알려 준다(어느 화면이든 adopt된 콜백).
                    AppUpdater.downloadVerified(apk.url, UpdateProvider.updatesDir(app), fileName,
                        expected, expectedSize, progressSnapshot, (retry, totalRetries) -> {
                          // v0.5.9: 재시도 번호도 스냅샷에 남겨 progressLine이 "다시 시도 1/2 · …"로 이어 보여 준다.
                          noteDownloadRetry(retry, totalRetries);
                          final DownloadCallback running = DOWNLOAD.peek();
                          if (running == null) return;
                          try {
                            MAIN.post(new Runnable() {
                              @Override public void run() {
                                DownloadCallback current = DOWNLOAD.peek();
                                if (current != null) current.onRetry(retry, totalRetries);
                              }
                            });
                          } catch (RuntimeException ignored) {
                          }
                        });
                  } catch (IOException e) {
                    String dlError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    boolean shaFailed = "SHA-256 mismatch".equals(dlError);
                    // v0.6.1 (SmoothOS v0.5.5 parity): 불일치 예외는 기대/실제 SHA-256 앞 hex를 나른다.
                    if (e instanceof AppUpdater.Sha256MismatchException) {
                      AppUpdater.Sha256MismatchException sm = (AppUpdater.Sha256MismatchException) e;
                      shaExpected = sm.expectedSha;
                      shaActual = sm.actualSha;
                    }
                    reasonKey = shaFailed ? "update_sha_failed" : "update_download_failed";
                    detail = dlError;
                  }
                  if (reasonKey == null) {
                    try {
                      prefs(app)
                          .edit()
                          .putString(KEY_PENDING_APK, fileName)
                          .putString(KEY_PENDING_SHA, expected)
                          .apply();
                    } catch (RuntimeException writeFailed) {
                      // v0.5.6 감사: 손상된 prefs에 대기 APK 기록을 쓰지 못하면 설치 화면이 찾지 못한다 — 성공으로
                      // 안내하지 않고 실패로 알린다(예전에는 바깥 catch(Throwable)가 처리했다).
                      reasonKey = "update_download_failed";
                      detail = "pending prefs write failed";
                    }
                  }
                  if (reasonKey == null) {
                    ok = true;
                    outFile = fileName;
                    sha = expected;
                    // v0.6.3: 새 대기 APK를 저장했으니 해시 캐시를 비운다.
                    pendingShaCache.clear();
                    pendingSignerCache.clear();
                    pendingMetaCache.clear();
                    pendingInstallCache.clear();
                  }
                }
              }
            } catch (Throwable t) {
              ok = false;
              outFile = null;
              sha = null;
              reasonKey = "update_download_failed";
              detail = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            } finally {
              // v0.5.8: 취소가 interrupted로 끝났으면 취소 요청부터 걸린 시간(ms)을 진단에 남긴다.
              if (detail != null && AppUpdater.isInterruptError(detail)) {
                recordCancelElapsed(app, cancelRequestedNanos, System.nanoTime());
              }
              // v0.5.7: clear the interrupt flag [다운로드 취소] set so the pooled worker stays reusable.
              Thread.interrupted();
              // v0.6.0 감사: 오래된 워커의 finally가 새 다운로드의 워커 참조·취소 상태를 지우지 않게
              // 자기 워커일 때만 참조를 해제한다. 취소 플래그는 결과가 화면에 배달(deliver)될 때 지운다 —
              // 전달 직전 화면이 재생성돼도 "늦은 취소(CANCEL_TOO_LATE)"를 알 수 있게.
              if (downloadWorker == self) downloadWorker = null;
            }
            // v0.6.1 감사: 완료·취소·실패 소요 시간은 단조 시계로, 기록 시각(finishedAt)은 한 번만 읽어
            // 기록의 at과 다른 시각이 1 ms라도 어긋나지 않게 한다.
            final long elapsedMs = UpdateHistory.elapsedSince(startedNanos, System.nanoTime());
            final long finishedAt = System.currentTimeMillis();
            // v0.5.9: 다운로드 결과(성공·취소·실패 — 시각·파일·사유)를 최근 3건 구조화 이력으로 남긴다.
            // 결과 전달 직전에 워커에서 한 번만 기록해 화면 재생성과 무관하게 이력이 남는다.
            recordDownloadOutcome(app, ok, outFile, reasonKey, detail, elapsedMs, shaExpected, shaActual, finishedAt);
            deliver(cb, ok, outFile, sha, reasonKey, detail);
          }
        });
    } catch (RuntimeException e) {
      // v0.5.5 감사: 다운로드 작업 큐가 거절해도 DOWNLOAD 슬롯을 끊고 실패를 전한다.
      synchronized (CANCEL_LOCK) {
        DOWNLOAD.reset();
        downloadCancelRequested = false;
        downloadCanceling = false;
        downloadWorker = null;
      }
      final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      final long failedAt = System.currentTimeMillis();
      recordDownloadOutcome(app, false, null, "update_download_failed", msg, 0L, "", "", failedAt);
      deliver(cb, false, null, null, "update_download_failed", msg);
    }
  }

  private static void deliver(
      final DownloadCallback cb,
      final boolean ok,
      final String fileName,
      final String sha,
      final String reasonKey,
      final String detail) {
    // v1.1.7: the background work is done but the flight stays busy (DELIVERING) until the
    // main-thread delivery runs, so a screen recreated in that window can still adopt it and
    // the result reaches the current screen instead of the destroyed activity's callback.
    // v0.6.1 (PadCTS v1.3.16 parity): complete() happens under CANCEL_LOCK, so a [다운로드 취소]
    // racing the completion is either accepted (handled as CANCEL_TOO_LATE) or refused cleanly.
    synchronized (CANCEL_LOCK) {
      DOWNLOAD.complete();
    }
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              final DownloadCallback taken;
              synchronized (CANCEL_LOCK) {
                taken = DOWNLOAD.take();
                // v0.6.0: 결과가 배달되는 순간 이 다운로드의 취소 요청 상태를 끝낸다. 그 전까지
                // downloadCanceling이 남아 있어야 재생성된 화면이 늦은 취소를 CANCEL_TOO_LATE로
                // 받아 설치 화면을 자동으로 열지 않는다(한 번에 한 다운로드만 진행).
                downloadCancelRequested = false;
                downloadCanceling = false;
              }
              final DownloadCallback target = taken == null ? cb : taken;
              if (target != null) target.onDownloaded(ok, fileName, sha, reasonKey, detail);
            }
          });
    } catch (RuntimeException e) {
      // v0.5.5 감사: 메인 루퍼가 죽어 게시가 던지면 DOWNLOAD 슬롯을 비운다.
      synchronized (CANCEL_LOCK) {
        DOWNLOAD.reset();
        downloadCancelRequested = false;
        downloadCanceling = false;
      }
    }
  }

  // ---------------------------------------------------------------- signer compatibility

  /**
   * Compares the signing certificates of the installed app with a downloaded update APK
   * (v1.1.1). A different key means Android refuses the overwrite
   * (INSTALL_FAILED_UPDATE_INCOMPATIBLE), e.g. when a re-signed build was installed; the screen
   * then explains that the app must be uninstalled and installed fresh instead of failing in the
   * system installer with a cryptic error.
   */
  static int signerState(Context c, String fileName) {
    AppUpdater.SignerCache.Entry info = pendingSignerInfo(c, fileName);
    return info == null ? SIGNER_UNKNOWN : info.state;
  }

  /**
   * v0.6.4 (v0.6.3 후보 2): 대기 APK의 서명 지문과 설치된 앱과의 일치 상태를 한 번에 조회하고 파일 키
   * (경로·크기·수정 시각)로 캐시한다 — 카드를 다시 그릴 때마다 두 번 묻던 PackageManager 아카이브 조회를
   * 같은 파일이면 캐시로 답한다. 안전하지 않은 이름·심볼릭 링크·특수 파일·없는 파일은 null.
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 캐시 미스에서는 {@link #readPendingArchive} 한 번으로
   * 서명 지문·일치 상태·매니페스트 메타를 함께 읽어 {@link #pendingSignerCache}와 {@link #pendingMetaCache}를
   * 모두 채운다 — 뒤이은 pendingMeta()는 아카이브를 다시 읽지 않는 캐시 적중이다.
   */
  private static AppUpdater.SignerCache.Entry pendingSignerInfo(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    // v0.6.3: 심볼릭 링크·특수 파일은 서명을 읽거나 비교하지 않는다.
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    AppUpdater.SignerCache.Entry hit = pendingSignerCache.get(f);
    if (hit != null) return hit;
    PendingArchive archive = readPendingArchive(c, f);
    pendingSignerCache.put(f, archive.fingerprint, archive.state);
    pendingMetaCache.put(f, archive.meta);
    pendingInstallCache.store(f, archive.install);
    return new AppUpdater.SignerCache.Entry(archive.fingerprint, archive.state);
  }

  /** v0.6.6: 대기 APK 아카이브를 한 번 읽은 결과 — 짧은 서명 지문·일치 상태·매니페스트 메타. */
  private static final class PendingArchive {
    final String fingerprint;
    final int state;
    final AppUpdater.PendingMeta meta;
    /** v0.6.7: 같은 한 번의 읽기에서 얻은 패키지명·서명 이력 지문·버전 코드. */
    final AppUpdater.InstallArchive install;

    PendingArchive(String fingerprint, int state, AppUpdater.PendingMeta meta,
        AppUpdater.InstallArchive install) {
      this.fingerprint = fingerprint == null ? "" : fingerprint;
      this.state = state;
      this.meta = meta;
      this.install = install;
    }
  }

  /**
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): PackageManager.getPackageArchiveInfo
   * (GET_SIGNING_CERTIFICATES) 한 번으로 짧은 서명 지문·설치된 앱과의 일치 상태·매니페스트 메타
   * (minSdk·버전 코드·이름·바이트 크기)를 함께 읽는다 — 카드 한 번 그리기에 아카이브를 지문·서명 비교·
   * 메타로 세 번 읽던 것을 한 번으로 줄인다. 플랫폼이 읽지 못한 항목은 0/""로 둔다.
   */
  private static PendingArchive readPendingArchive(Context c, File f) {
    PackageInfo info = archiveSignerInfo(c, f);
    String[] installed = installedSignerDigests(c);
    String[] apk = signerDigests(info);
    int state = SIGNER_UNKNOWN;
    if (installed != null && apk != null) {
      // v1.1.3: 서명 키 교체 회전이면 아카이브의 이력에 설치된 앱을 서명한 이전 키도 들어 있어
      // 설치된 집합이 아카이브 집합의 부분집합일 수 있다 — 회전 이력도 호환으로 본다.
      boolean compatible =
          AppUpdater.sameSignerSets(installed, apk)
              || AppUpdater.signerSetCoveredBy(installed, apk);
      state = compatible ? SIGNER_MATCH : SIGNER_MISMATCH;
    }
    String fp = currentSignerFingerprint(info);
    int minSdk = 0;
    long code = 0L;
    String versionName = "";
    String packageName = "";
    if (info != null) {
      if (info.applicationInfo != null) minSdk = info.applicationInfo.minSdkVersion;
      if (Build.VERSION.SDK_INT >= 28) code = info.getLongVersionCode();
      else code = info.versionCode;
      versionName = info.versionName == null ? "" : info.versionName.trim();
      packageName = info.packageName == null ? "" : info.packageName;
    }
    long size = 0L;
    try {
      size = Math.max(0L, f.length());
    } catch (RuntimeException ignored) {
    }
    // v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 같은 한 번의 읽기에서 설치 호환성 필드(패키지명·
    // 정규화한 서명 이력 지문·버전 코드)까지 얻는다 — 설치 직전 검사가 아카이브를 다시 읽지 않는다.
    AppUpdater.InstallArchive install =
        new AppUpdater.InstallArchive(packageName, InstallCheck.normalizeFingerprints(apk), code);
    return new PendingArchive(fp, state, new AppUpdater.PendingMeta(minSdk, code, versionName, size), install);
  }

  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 설치된 앱의 서명 이력 지문을 정규형 문자열 하나로
   * 돌려준다(콤마 결합 · 소문자 · 정렬 · 중복 제거 — {@link InstallCheck#check}가 비교하는 모양).
   * 프로세스가 살아 있는 동안 바뀌지 않으므로 매번 PackageManager를 묻지 않고 한 번 읽어 기억한다.
   */
  private static volatile String installedFingerprintsCache = "";

  static String installedSignerFingerprints(Context c) {
    String cached = installedFingerprintsCache;
    if (!cached.isEmpty()) return cached;
    String fps = InstallCheck.normalizeFingerprints(installedSignerDigests(c));
    if (!fps.isEmpty()) installedFingerprintsCache = fps;
    return fps;
  }

  /** v0.6.6: 대기 APK 아카이브를 서명 인증서 포함으로 한 번 읽는다 — 읽지 못하면 null. */
  private static PackageInfo archiveSignerInfo(Context c, File apk) {
    try {
      PackageManager pm = c.getPackageManager();
      return Build.VERSION.SDK_INT >= 33
          ? pm.getPackageArchiveInfo(
              apk.getAbsolutePath(),
              PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
          : pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static String[] installedSignerDigests(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      return signerDigests(info);
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return null;
    }
  }

  private static String[] signerDigests(PackageInfo info) {
    if (info == null || info.signingInfo == null) return null;
    // v1.1.2: a rotated signing key keeps its lineage in getSigningCertificateHistory(); a
    // multi-signer APK has no single history and uses getApkContentsSigners(). Same rule as
    // PadFont's InstallCheck, and since v1.1.3 both apps compare the history as a set the
    // installed signers must be covered by (a rotation lineage keeps the previous key).
    Signature[] signers =
        info.signingInfo.hasMultipleSigners()
            ? info.signingInfo.getApkContentsSigners()
            : info.signingInfo.getSigningCertificateHistory();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getApkContentsSigners();
    }
    if (signers == null || signers.length == 0) return null;
    String[] out = new String[signers.length];
    for (int i = 0; i < signers.length; i++) {
      out[i] = AppUpdater.sha256Hex(signers[i].toByteArray());
    }
    return out;
  }

  /**
   * v0.4.9 (PadCTS v1.3.4·PadFont v1.3.2 교차 패치): 설치된 앱의 서명 인증서는 이 프로세스가 살아 있는
   * 동안 바뀌지 않는다(다시 설치하면 프로세스가 죽는다). 성공한 비어 있지 않은 지문만 프로세스 수명 동안
   * 캐시해 업데이트 카드를 다시 그릴 때마다 PackageManager를 다시 묻지 않는다. 실패·빈 값은 캐시하지 않는다.
   */
  private static volatile String installedFingerprintCache = "";

  /**
   * v0.4.8 (PadCTS v1.3.2 교차 패치): 설치된 앱의 서명 인증서 짧은 지문(앞 8…뒤 6 hex) — 앞으로
   * 받을 업데이트가 덮어쓰기로 맞춰야 할 키. 모르면 빈 문자열.
   */
  static String installedSignerFingerprint(Context c) {
    String cached = installedFingerprintCache;
    if (!cached.isEmpty()) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      String fp = currentSignerFingerprint(info);
      if (!fp.isEmpty()) installedFingerprintCache = fp;
      return fp;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /** v0.4.8: 검증된 대기 APK의 서명 인증서 짧은 지문 — 읽지 못하면 빈 문자열. v0.6.4: 파일 키 캐시. */
  static String pendingSignerFingerprint(Context c, String fileName) {
    AppUpdater.SignerCache.Entry info = pendingSignerInfo(c, fileName);
    return info == null ? "" : info.fingerprint;
  }

  /** v0.4.8: APK 내용에 서명한 현재 인증서의 짧은 지문(앞 8…뒤 6 hex), 없으면 빈 문자열. */
  private static String currentSignerFingerprint(PackageInfo info) {
    if (info == null || info.signingInfo == null) return "";
    Signature[] signers = info.signingInfo.getApkContentsSigners();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getSigningCertificateHistory();
    }
    if (signers == null || signers.length == 0) return "";
    return AppUpdater.shortFingerprint(AppUpdater.sha256Hex(signers[0].toByteArray()));
  }

  // ---------------------------------------------------------------- install

  /** True when the user already allowed PayCal to open APK install screens. */
  static boolean canInstall(Context c) {
    if (Build.VERSION.SDK_INT < 26) return true;
    try {
      return c.getPackageManager().canRequestPackageInstalls();
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Opens Settings → Install unknown apps → PayCal (falls back to app details). */
  static boolean openInstallPermissionSettings(Context c) {
    String pkg = c.getPackageName();
    try {
      Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
      i.setData(Uri.parse("package:" + pkg));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
      return true;
    } catch (RuntimeException e) {
      try {
        Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        fallback.setData(Uri.parse("package:" + pkg));
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(fallback);
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  /**
   * Opens the system APK install screen for the verified APK via ACTION_VIEW with a temporary
   * read grant on the app-private ContentProvider Uri. Returns false when no handler exists.
   */
  static boolean launchInstall(Context c, String fileName) {
    if (!UpdateProvider.isSafeName(fileName)) return false;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    // v0.6.4: 심볼릭 링크·특수 파일은 설치 화면을 열지 않는다(NOFOLLOW 속성 확인 — UpdateProvider와 같은 규칙).
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return false;
    try {
      Uri uri = UpdateProvider.uriFor(fileName);
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(uri, AppUpdater.APK_MIME);
      i.addFlags(
          Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      // v1.1.2: the same URI in ClipData keeps the read grant with OEM installers that copy the
      // clip.
      i.setClipData(ClipData.newRawUri("apk", uri));
      // v1.1.6: start the install screen directly and catch ActivityNotFoundException. Since
      // Android 11 (targetSdk 35 here) Intent.resolveActivity() is filtered by package
      // visibility, so it can return null for the system installer even though startActivity()
      // opens it fine (Android's own guidance: invoke the intent and handle the exception). The
      // old resolveActivity gate could refuse a working install with "no installer".
      c.startActivity(i);
      // Keep the pending entry (and the verified file) so the Settings card can reopen the
      // install screen if the user backs out of it.
      return true;
    } catch (android.content.ActivityNotFoundException e) {
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }
}
