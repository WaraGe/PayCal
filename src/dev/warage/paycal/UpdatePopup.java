// SPDX-License-Identifier: GPL-3.0-only
// PayCal — pure-Java decision core for the "update popup on app launch" toggle (no Android imports).
package dev.warage.paycal;

/**
 * v1.2 — the in-app updater now checks for a newer release when the app launches and shows the
 * Liquid Glass popup right away, and the user can turn that behaviour off from
 * Settings → UPDATE → “실행 시 업데이트 알림 팝업” (stored string "1" / "0", default ON).
 *
 * <p>Pure Java so the ON/OFF toggle, the short duplicate-protection cooldown and the same-version
 * “나중에” snooze can all be unit-tested without Android.
 */
public final class UpdatePopup {
  /** SharedPreferences key in {@code UpdateCenter.PREFS} ("update"). */
  public static final String KEY_ENABLED = "popup_on_launch";

  /**
   * v0.2.9: 업데이트 팝업 릴리스 노트 요약의 기본 글자 수(휴대폰 상한).
   * v0.2.8의 560자는 360×640dp 휴대폰에서 글자 상한 없이 스크롤 영역(약 367dp)을 넘길 수 있었다.
   * 이제 화면 크기·높이·글꼴 배율로 실제 보이는 줄 수를 계산한다({@link #summaryChars(int, int, float)}).
   */
  public static final int PHONE_SUMMARY_CHARS = 320;
  /** v0.2.9: 태블릿(폭 600dp 이상) 요약 상한. 가로 태블릿 스크롤 영역(약 330dp)에 맞춘다. */
  public static final int TABLET_SUMMARY_CHARS = 480;
  /** v0.2.9: 아주 작은 창·큰 글꼴에서도 최소한 보여 줄 글자 수. */
  public static final int MIN_SUMMARY_CHARS = 120;
  /** v0.2.9: 기본(휴대폰) 요약 글자 수 — 예전 {@code UpdatePopup.SUMMARY_CHARS} 자리. */
  public static final int SUMMARY_CHARS = PHONE_SUMMARY_CHARS;

  /** 한글 글자 한 칸이 대략 1em(본문 글자 크기)라고 보고 줄당 글자 수를 계산한다. */
  static final float KOREAN_GLYPH_EM = 1.0f;
  /** 줄 사이 여백 포함 본문 줄 높이 배율(showGlassDialog의 setLineSpacing 1.18과 같음). */
  static final float BODY_LINE_MULT = 1.18f;
  /** 제목 한 줄 높이 배율(17sp × 1.35 ≈ 23dp). */
  static final float TITLE_LINE_MULT = 1.35f;
  /** 스크롤 밖 고정 높이 — 제목 아래 본문 간격 10dp. */
  static final int BODY_TOP_MARGIN_DP = 10;
  /** 스크롤 밖 고정 높이 — 버튼 두 개가 세로로 쌓일 때(v0.4.2: 48dp 버튼 + 위아래 여백 8dp 합 64 × 2 + 행 위 8dp = 136). */
  static final int STACKED_BUTTONS_DP = 2 * (DialogLayout.BUTTON_HEIGHT_DP + 2 * UiTokens.SPACE_8_DP) + UiTokens.CONTROL_GAP_DP;
  /** 스크롤 밖 고정 높이 — 버튼 두 개가 가로로 나란할 때(v0.4.2: 48dp + 위아래 8dp 합 + 행 위 8dp = 72). */
  static final int ROW_BUTTONS_DP = DialogLayout.BUTTON_HEIGHT_DP + 2 * UiTokens.SPACE_8_DP + UiTokens.CONTROL_GAP_DP;
  /** 글자 수 추정에 남겨 두는 여유 비율(줄바꿈·긴 단어·단락 사이 빈 줄). */
  static final float SAFETY_FACTOR = 0.8f;

  /**
   * Short duplicate-protection cooldown: a second launch (or an Activity recreation) within this
   * window does not fire another check/popup, so a quick close-and-reopen never nags twice.
   */
  public static final long LAUNCH_COOLDOWN_MS = 2L * 60L * 1000L;

  private UpdatePopup() {}

  /** Stored form of the toggle ("1" on, "0" off). */
  public static String store(boolean enabled) {
    return enabled ? "1" : "0";
  }

  /**
   * Reads the toggle. Default is ON when the key has never been written (fresh install or upgrade
   * from v1.1.x, which had no toggle); only an explicit off value turns it off.
   */
  public static boolean enabled(String raw) {
    if (raw == null) return true;
    String s = raw.trim().toLowerCase(java.util.Locale.ROOT);
    if (s.isEmpty()) return true;
    return !("0".equals(s) || "false".equals(s) || "off".equals(s));
  }

  /**
   * True when an app launch should run the automatic update check (which shows the popup when a
   * newer release exists). With the toggle OFF it never runs automatically — the manual
   * [업데이트 확인] button stays available. With it ON it runs on launch, but at most once a day
   * after a successful check (v0.0.3: the screen says "하루 한 번 자동으로 확인" and the old rule
   * only waited {@link #LAUNCH_COOLDOWN_MS} = 2 min, so every launch after 2 minutes hit the
   * GitHub API again). After a failed check it retries after {@link AppUpdater#FAILED_RETRY_MS} so
   * an offline / 403 launch is skipped quietly instead of retried on every tap.
   */
  public static boolean shouldCheckOnLaunch(
      boolean popupEnabled, long lastCheckMs, boolean lastCheckOk, long nowMs) {
    if (!popupEnabled) return false;
    if (lastCheckMs <= 0L) return true;
    long since = nowMs - lastCheckMs;
    if (since < 0L) return true; // device clock moved back: treat as due once
    long wait = lastCheckOk
        ? Math.max(LAUNCH_COOLDOWN_MS, AppUpdater.CHECK_INTERVAL_MS)
        : AppUpdater.FAILED_RETRY_MS;
    return since >= wait;
  }

  /**
   * True when the finished launch check should open the update dialog: a successful check found a
   * newer version and the user has not pressed [나중에] for that same version within its snooze
   * window. Offline / 403 results (ok=false) stay silent.
   */
  public static boolean shouldShowDialog(boolean ok, boolean newer, boolean snoozed) {
    return ok && newer && !snoozed;
  }

  /** v0.2.9: 릴리스 노트 요약 — 실제 정리 규칙은 {@link AppUpdater#summarizeBody(String, int)}와 같다(표 구분줄·수평선 제거). */
  public static String summarizeBody(String body, int maxChars) {
    return AppUpdater.summarizeBody(body, maxChars);
  }

  /**
   * v0.2.9: 화면 크기(dp)·높이(dp)·시스템 글꼴 배율에 맞춰 업데이트 팝업에 넣을 릴리스 요약 글자 수를 계산한다.
   *
   * <p>계산 순서(모두 순수 Java, {@link DialogLayout}·{@link NarrowLayout} 예산과 같은 값):
   * <ol>
   *   <li>글꼴 배율은 다이얼로그 상한({@link FontScale#DIALOG_MAX} 1.25×)으로 자른다.</li>
   *   <li>상자 높이 상한 = 화면 높이의 85%(최소 240dp, {@link DialogLayout#boxHeightPx}).</li>
   *   <li>스크롤 밖 높이 = 패딩 40 + 제목 한 줄(17sp × 1.35 × 배율) + 간격 10 + 버튼
   *       (좁은 화면 104dp 세로 / 넓은 화면 56dp 가로).</li>
   *   <li>스크롤 영역 = max(72dp, 상한 − 스크롤 밖).</li>
   *   <li>본문 내용 폭 = min(520, 화면 폭 − 32) − 패딩 40dp. 줄당 글자 수 = 내용 폭 ÷ (14sp × 배율).</li>
   *   <li>보이는 줄 수 = 스크롤 영역 ÷ 줄 높이(14sp × 1.18 × 배율). 글자 수 = 줄 수 × 줄당 글자 수 × 0.8.</li>
   *   <li>10자 단위로 내림하고, 최소 120자 ~ 휴대폰 320자 / 태블릿(폭 ≥ 600dp) 480자로 자른다.</li>
   * </ol>
   */
  public static int summaryChars(int screenWidthDp, int screenHeightDp, float systemFontScale) {
    int w = Math.max(240, screenWidthDp);
    int h = Math.max(320, screenHeightDp);
    float scale = FontScale.clamped(systemFontScale, FontScale.DIALOG_MAX);
    boolean wide = w >= NarrowLayout.WIDE_MIN_DP;

    float titleLine = (float) Math.ceil(DialogLayout.TITLE_SP * scale * TITLE_LINE_MULT);
    float buttons = wide ? ROW_BUTTONS_DP : STACKED_BUTTONS_DP;
    float chrome = 2f * DialogLayout.PADDING_DP + titleLine + BODY_TOP_MARGIN_DP + buttons;
    int box = DialogLayout.boxHeightPx(h, 1f);
    int scroll = DialogLayout.scrollMaxPx(box, (int) Math.ceil(chrome), DialogLayout.MIN_SCROLL_DP);

    float inner = NarrowLayout.dialogWindowWidthDp(w) - 2f * DialogLayout.PADDING_DP;
    float bodySp = DialogLayout.BODY_SP * scale;
    int charsPerLine = Math.max(8, (int) Math.floor(inner / (bodySp * KOREAN_GLYPH_EM)));
    int lineHeight = Math.max(1, (int) Math.ceil(bodySp * BODY_LINE_MULT));
    int lines = Math.max(1, scroll / lineHeight);
    int estimate = (int) Math.floor(lines * charsPerLine * SAFETY_FACTOR);
    int budget = (estimate / 10) * 10;
    int cap = wide ? TABLET_SUMMARY_CHARS : PHONE_SUMMARY_CHARS;
    return Math.max(MIN_SUMMARY_CHARS, Math.min(cap, budget));
  }
}
