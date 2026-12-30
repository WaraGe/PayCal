// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java update core for PayCal v1.2 (no Android imports, so the desktop JVM tests cover
 * every decision the app makes: GitHub release JSON parsing, semver comparison, SHA-256
 * verification and the daily check interval).
 *
 * <p>The app side ({@link UpdateCenter}) only adds Android glue: SharedPreferences, the download
 * cache, the glass pop-up dialog and the install intent.
 */
public final class AppUpdater {
  private AppUpdater() {}

  /** GitHub repository the in-app updater checks. */
  public static final String REPO = "WaraGe/PayCal";
  /** Latest published (non-prerelease) release API endpoint. */
  public static final String API_LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
  /** Human-readable release page (also used for the manual link). */
  public static final String RELEASES_LATEST = "https://github.com/" + REPO + "/releases/latest";
  /**
   * Release page of one tag. Used when the REST API is unavailable (v1.1.2): the
   * {@code /releases/latest} redirect gives the tag, the download URLs follow the repository's
   * {@code PayCal-<version>.apk} naming rule.
   */
  public static final String RELEASES_TAG_BASE = "https://github.com/" + REPO + "/releases/tag/";
  /** Tagged asset download base (fallback path). */
  public static final String RELEASES_DOWNLOAD_BASE =
      "https://github.com/" + REPO + "/releases/download/";
  /** User-Agent sent with every update request. */
  public static final String USER_AGENT = "PayCal/0.6.11";
  /** v0.4.6: 리다이렉트를 직접 따라갈 때 최대 홉 수 — API 확인·태그 확인·다운로드 모두 같은 상한(5홉). */
  public static final int MAX_REDIRECT_HOPS = 5;
  /**
   * v0.4.9 (PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24 교차 패치): 업데이트 확인·다운로드 주소의
   * 최대 길이(글자). 실제 GitHub 302 서명 Location은 약 945자로 이 상한 안에 든다.
   */
  public static final int DOWNLOAD_URL_MAX = 2048;
  /** Connect/read timeout for the release check. */
  public static final int TIMEOUT_MS = 8000;
  /** Download timeout for the APK (bytes can be slower than the JSON check). */
  public static final int DOWNLOAD_TIMEOUT_MS = 20000;
  /**
   * v0.5.6 (NextStop v0.1.30·PadFont v1.3.8 교차 패치): 다운로드 한 번(최대 3회 시도 + 쉼)의 전체 시간 예산(ms, 3분).
   * 예전에는 홉마다 read 제한 시간 20초만 있어, 조금씩 흘리는(drip) 응답이면 진행률이 오래 멈춘 채 끝나지 않았다.
   */
  public static final int DOWNLOAD_TOTAL_MS = 180_000;
  /** v0.5.6: 한 번의 업데이트 APK 다운로드에서 시도할 수 있는 최대 횟수(첫 시도 + 두 번의 재시도). */
  public static final int DOWNLOAD_MAX_TRIES = 3;
  /** v0.5.6: 실패한 시도 뒤 쉬는 기본 간격(ms) — 1회 실패 뒤 800 ms, 2회 실패 뒤 1,600 ms. */
  public static final long DOWNLOAD_RETRY_BASE_MS = 800L;
  /** Maximum APK size accepted from the update asset (sanity cap). v0.5.6: 20 MB → 64 MB (PadFont v1.3.8 정렬). */
  public static final int MAX_APK_BYTES = 64 * 1024 * 1024;
  /**
   * v0.5.0 (PadCTS v1.3.5·SmoothOS v0.4.4·PadRemote v0.1.23 교차 패치): 릴리스 자산 size 상한(바이트).
   * APK 상한과 같은 값이며, 이 범위 밖(0·음수·거대값)의 size는 손상·조작된 API 응답으로 보고 거부한다.
   */
  public static final long MAX_ASSET_BYTES = MAX_APK_BYTES;
  /** Automatic check interval: once a day after a successful check. */
  public static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;
  /** After a failed check (offline / 403), try again quietly this much sooner than a full day. */
  public static final long FAILED_RETRY_MS = 15L * 60L * 1000L;
  /** How long [나중에] (later) holds back the automatic prompt for the same version. */
  public static final long SNOOZE_MS = 24L * 60L * 60L * 1000L;

  public static final String APK_PREFIX = "PayCal-";
  public static final String APK_SUFFIX = ".apk";
  public static final String SHA_SUFFIX = ".apk.sha256";
  /**
   * v0.1.6: 고아 {@code .part} 파일을 정리하기 전까지 기다리는 시간(6시간). 다운로드가 잠깐 멈췄거나
   * 다른 작업이 같은 폴더를 정리해도 진행 중인 쓰기 조각을 지우지 않는다. 6시간을 넘긴 .part만 지운다.
   */
  public static final long PART_STALE_MS = 6L * 60L * 60L * 1000L;
  /** Authority of the app-private ContentProvider that serves only cache/updates/*.apk. */
  public static final String PROVIDER_AUTHORITY = "dev.warage.paycal.updates";
  public static final String APK_MIME = "application/vnd.android.package-archive";

  // ---------------------------------------------------------------- data

  /** One release asset from the GitHub API. */
  public static final class Asset {
    public final String name;
    public final String url;
    public final long size;
    /**
     * API "digest" field, normalized by {@link AppUpdater#sha256Digest(String)}: a lowercase 64-hex
     * SHA-256, or "" when the response had no digest or a non-SHA-256 algorithm (sha512: / md5: etc.).
     */
    public final String digest;

    public Asset(String name, String url, long size, String digest) {
      this.name = name == null ? "" : name;
      this.url = url == null ? "" : url;
      this.size = size;
      this.digest = digest;
    }
  }

  /** Parsed subset of GitHub's /releases/latest response. */
  public static final class ReleaseInfo {
    public final String tag;
    public final String version;
    public final String name;
    public final String body;
    public final String htmlUrl;
    public final List<Asset> assets;
    public final boolean prerelease;
    public final boolean draft;

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets) {
      this(tag, version, name, body, htmlUrl, assets, false, false);
    }

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets,
        boolean prerelease,
        boolean draft) {
      this.tag = tag == null ? "" : tag;
      this.version = version == null ? "" : version;
      this.name = name == null ? "" : name;
      this.body = body == null ? "" : body;
      this.htmlUrl = htmlUrl == null ? "" : htmlUrl;
      this.assets = assets == null ? Collections.<Asset>emptyList() : assets;
      this.prerelease = prerelease;
      this.draft = draft;
    }

    /** First line of the release notes, for compact status text. */
    public String title() {
      if (!name.isEmpty()) return name;
      return version.isEmpty() ? tag : "v" + version;
    }

    /**
     * v0.0.6: 정식(안정) 릴리스인지. GitHub의 /releases/latest 는 보통 draft·prerelease를 빼고
     * 주지만, 프록시·미러나 다른 응답이 섞여 들어올 수 있으므로 앱은 이 값이 false인 릴리스를
     * 업데이트 안내에 쓰지 않는다.
     */
    public boolean isStable() {
      return !prerelease && !draft;
    }
  }

  /** Result of checking the latest release: either ok with a release, or an error message. */
  public static final class CheckResult {
    public final boolean ok;
    public final ReleaseInfo release;
    public final String error;

    private CheckResult(boolean ok, ReleaseInfo release, String error) {
      this.ok = ok;
      this.release = release;
      this.error = error;
    }

    public static CheckResult ok(ReleaseInfo release) {
      return new CheckResult(true, release, null);
    }

    public static CheckResult error(String error) {
      return new CheckResult(false, null, error == null ? "" : error);
    }
  }

  // ---------------------------------------------------------------- versions

  /** Strips a leading "v"/"V" and whitespace from a release tag ("v1.0.0" → "1.0.0"). */
  public static String normalizeVersion(String tag) {
    if (tag == null) return "";
    String v = tag.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
    return v.trim();
  }

  /** Builds the APK file name for a version ("1.0.0" → "PayCal-1.0.0.apk"). */
  public static String apkFileName(String version) {
    return APK_PREFIX + normalizeVersion(version) + APK_SUFFIX;
  }

  /** v0.0.5: HTML 본문을 읽는 최대 크기(2MB). 그 이상은 앞부분만 보고 태그를 찾는다. */
  public static final int MAX_HTML_BYTES = 2 * 1024 * 1024;

  /**
   * Compares two dotted versions numerically: negative when {@code a < b}, zero when equal,
   * positive when {@code a > b}. A pre-release suffix ("-beta.2" / "+build") sorts before the
   * plain release of the same core version; missing numeric parts count as 0.
   *
   * <p>v0.0.5: pre-release identifiers are compared by SemVer 2.0.0 rules instead of plain string
   * order — dot-separated parts, numeric parts numerically (beta.2 &lt; beta.10), numeric before
   * alphanumeric (alpha.1 &lt; alpha.beta), a shorter list first when its prefix matches
   * (alpha &lt; alpha.1). Build metadata (+…) is ignored.
   */
  public static int compareVersions(String a, String b) {
    String va = normalizeVersion(a);
    String vb = normalizeVersion(b);
    String coreA = core(va);
    String coreB = core(vb);
    String[] pa = coreA.isEmpty() ? new String[0] : coreA.split("\\.");
    String[] pb = coreB.isEmpty() ? new String[0] : coreB.split("\\.");
    int n = Math.max(pa.length, pb.length);
    for (int i = 0; i < n; i++) {
      // v0.3.3: int로 바꾸지 않고 ASCII 숫자 문자열끼리 자릿수로 비교한다.
      // 예전에는 Integer.parseInt가 넘치면 0을 돌려줘 99999999999999999999.0이 0.3.3보다 오래된 버전으로 둔갑했다.
      String na = i < pa.length ? leadingAsciiDigits(pa[i]) : "";
      String nb = i < pb.length ? leadingAsciiDigits(pb[i]) : "";
      int c = compareNumeric(na, nb);
      if (c != 0) return c;
    }
    boolean preA = hasPrerelease(va);
    boolean preB = hasPrerelease(vb);
    if (preA != preB) return preA ? -1 : 1;
    if (preA) return comparePrerelease(preSuffix(va), preSuffix(vb));
    return 0;
  }

  /** SemVer 2.0.0 §11 pre-release 비교: 점으로 나눈 식별자를 숫자끼리는 숫자로, 숫자는 문자보다 먼저, 짧은 쪽이 먼저. */
  private static int comparePrerelease(String a, String b) {
    String[] ia = a.split("\\.");
    String[] ib = b.split("\\.");
    int n = Math.max(ia.length, ib.length);
    for (int i = 0; i < n; i++) {
      if (i >= ia.length) return -1; // "alpha" < "alpha.1"
      if (i >= ib.length) return 1;
      String x = ia[i];
      String y = ib[i];
      boolean nx = allDigits(x);
      boolean ny = allDigits(y);
      if (nx && ny) {
        int c = compareDigitStrings(x, y);
        if (c != 0) return c;
      } else if (nx != ny) {
        return nx ? -1 : 1; // 숫자 식별자가 문자 식별자보다 항상 먼저
      } else {
        int c = x.compareTo(y);
        if (c != 0) return c < 0 ? -1 : 1;
      }
    }
    return 0;
  }

  private static boolean allDigits(String s) {
    if (s == null || s.isEmpty()) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /** 자릿수가 긴 숫자 식별자도 int 범위를 넘지 않고 비교한다. */
  private static int compareDigitStrings(String a, String b) {
    String x = a.replaceFirst("^0+(?=.)", "");
    String y = b.replaceFirst("^0+(?=.)", "");
    if (x.length() != y.length()) return x.length() < y.length() ? -1 : 1;
    int c = x.compareTo(y);
    return c == 0 ? 0 : (c < 0 ? -1 : 1);
  }

  /** True when {@code latest} is strictly newer than {@code current}. */
  public static boolean isNewer(String current, String latest) {
    return compareVersions(latest, current) > 0;
  }

  private static String core(String v) {
    int cut = v.length();
    int dash = v.indexOf('-');
    if (dash >= 0 && dash < cut) cut = dash;
    int plus = v.indexOf('+');
    if (plus >= 0 && plus < cut) cut = plus;
    return v.substring(0, cut).trim();
  }

  private static boolean hasPrerelease(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    return noBuild.indexOf('-') >= 0;
  }

  private static String preSuffix(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    int dash = noBuild.indexOf('-');
    return dash >= 0 ? noBuild.substring(dash + 1) : "";
  }

  /**
   * v0.3.3: 버전 조각의 앞쪽 ASCII 숫자만 뽑는다. v0.1.7부터 전각(０)·아랍어-인도(٠) 숫자는
   * 숫자로 보지 않으므로 그런 조각은 빈 문자열(=0)이 된다. 길이 제한 없음.
   */
  private static String leadingAsciiDigits(String part) {
    if (part == null) return "";
    int i = 0;
    while (i < part.length() && part.charAt(i) >= '0' && part.charAt(i) <= '9') i++;
    return i == 0 ? "" : part.substring(0, i);
  }

  /**
   * v0.3.3: 두 ASCII 숫자 문자열을 int/long 범위와 상관없이 수로 비교한다 — negative/zero/positive.
   * 앞 0은 무시하고(02 = 2), 숫자가 아닌 글자·전각·아랍어 숫자는 0으로 본다(Int.parse 없이 자릿수 → 사전순).
   */
  public static int compareNumeric(String a, String b) {
    String x = normalizedDigits(leadingAsciiDigits(a));
    String y = normalizedDigits(leadingAsciiDigits(b));
    if (x.length() != y.length()) return x.length() < y.length() ? -1 : 1;
    int c = x.compareTo(y);
    return c == 0 ? 0 : (c < 0 ? -1 : 1);
  }

  private static String normalizedDigits(String digits) {
    int i = 0;
    while (i < digits.length() - 1 && digits.charAt(i) == '0') i++;
    String s = digits.substring(i);
    return s.isEmpty() ? "0" : s;
  }

  /** True when the automatic daily check should run now. */
  public static boolean shouldAutoCheck(long lastCheckMs, long nowMs) {
    return shouldAutoCheck(lastCheckMs, true, nowMs);
  }

  /**
   * True when the automatic check should run now: a full day after a successful check, but only
   * {@link #FAILED_RETRY_MS} after a failed one (offline / 403) so one transient error no longer
   * hides a new release for 24 hours.
   */
  public static boolean shouldAutoCheck(long lastCheckMs, boolean lastCheckOk, long nowMs) {
    if (lastCheckMs <= 0L) return true;
    if (nowMs < lastCheckMs) return true; // clock moved back: check rather than wait forever
    return nowMs - lastCheckMs >= (lastCheckOk ? CHECK_INTERVAL_MS : FAILED_RETRY_MS);
  }

  /** True while [나중에] (later) holds back the automatic prompt for the same version. */
  public static boolean snoozeActive(
      String version, String snoozedVersion, long snoozedUntilMs, long nowMs) {
    if (version == null || version.isEmpty() || snoozedVersion == null) return false;
    if (!version.equals(snoozedVersion)) return false;
    return snoozedUntilMs > 0L && nowMs < snoozedUntilMs && nowMs >= snoozedUntilMs - SNOOZE_MS;
  }

  /** Version inside a release APK file name ("PayCal-1.1.1.apk" → "1.1.1"), or "". */
  public static String versionFromApkName(String name) {
    if (name == null) return "";
    String n = name.trim();
    if (!n.startsWith(APK_PREFIX) || !n.endsWith(APK_SUFFIX)) return "";
    String v = n.substring(APK_PREFIX.length(), n.length() - APK_SUFFIX.length());
    return v.trim();
  }

  /**
   * True when a downloaded pending APK is still newer than the installed version. Once the user
   * has installed it (same or older), the cached file is stale and the card must stop offering it.
   */
  public static boolean pendingStillUseful(String pendingFileName, String currentVersion) {
    String pendingVersion = versionFromApkName(pendingFileName);
    if (pendingVersion.isEmpty()) return false;
    return isNewer(currentVersion, pendingVersion);
  }

  /** No pending APK was ever recorded (nothing to show, nothing to forget). */
  public static final int PENDING_NONE = 0;
  /** The recorded APK is a safe name, exists on disk and is still newer: offer it. */
  public static final int PENDING_USE = 1;
  /** A pending name is recorded but cannot be used (file gone, bad name, already installed): forget it. */
  public static final int PENDING_CLEAR = 2;

  /**
   * Decides what UpdateCenter.pendingApk() should do with the recorded pending APK name (v1.1.6).
   *
   * <p>v1.1.5 cleared the {@code pending_apk}/{@code pending_sha} preferences only when the APK was
   * stale (already installed). When the file was missing (the OS cleared {@code cache/updates},
   * the user removed it) or the stored name was not a safe file name, the method returned "" but
   * left both keys behind, so the stale name/SHA stayed in preferences forever. PENDING_CLEAR
   * tells the caller to remove both keys in every one of those cases.
   */
  public static int pendingState(
      String pendingFileName, boolean validName, boolean fileExists, String currentVersion) {
    if (pendingFileName == null || pendingFileName.isEmpty()) return PENDING_NONE;
    // v0.0.6: 호출자가 넘긴 validName만 믿지 않고 파일 이름 규칙을 여기서 한 번 더 확인한다.
    // (경로가 섞인 이름·다른 접두사는 validName이 잘못 넘어와도 절대 쓰지 않는다.)
    if (!validName || !isSafeApkName(pendingFileName) || !fileExists) return PENDING_CLEAR;
    if (!pendingStillUseful(pendingFileName, currentVersion)) return PENDING_CLEAR;
    return PENDING_USE;
  }

  /**
   * Compares the signing-certificate SHA-256 digests of the installed app and a downloaded APK
   * (order-insensitive, case-insensitive). Android refuses to overwrite an app when the signer
   * differs (INSTALL_FAILED_UPDATE_INCOMPATIBLE); the app checks first so it can say so plainly.
   * This is the exact-set test; {@link #signerSetCoveredBy} additionally accepts a rotated APK
   * whose signing lineage still names the installed signer.
   */
  public static boolean sameSignerSets(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty() || a.size() != b.size()) return false;
    Collections.sort(a);
    Collections.sort(b);
    return a.equals(b);
  }

  private static List<String> normalizedDigests(String[] digests) {
    List<String> out = new ArrayList<>();
    for (String d : digests) {
      if (d == null) continue;
      String t = d.trim().toLowerCase(Locale.ROOT);
      if (isSha256Hex(t)) out.add(t);
    }
    return out;
  }

  /**
   * True when every signer digest of the installed app is also in the APK's signer list
   * (v1.1.3). For an ordinary re-sign the two sets are equal and {@link #sameSignerSets} already
   * says so. With Android's APK Signature Scheme v3 key rotation, the new APK's
   * {@code getSigningCertificateHistory()} lists its new key first and the previous key that
   * signed the installed app after it — the installed set is then a strict subset, and Android
   * accepts the update through the lineage proof. Demanding equality there raised a false
   * "different signing key — uninstall first" warning. The archive's multiple-signer set never
   * grows in practice; if it did, this check only says "same key family", never blocks.
   */
  public static boolean signerSetCoveredBy(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty()) return false;
    return b.containsAll(a);
  }

  // ---------------------------------------------------------------- JSON parsing

  /** Parses GitHub's /releases/latest JSON. Returns null when the payload is not usable. */
  public static ReleaseInfo parseReleaseJson(String json) {
    if (json == null) return null;
    Object root;
    JsonParser parser = new JsonParser(json);
    try {
      root = parser.parseValue();
      // v0.3.4: 루트 값 뒤에 공백 말고 다른 글이 붙은 응답(예: `{...} garbage`, `{...}{...}`, `{...}<!DOCTYPE…>`)은
      // JSON이 아니다 — 앞부분만 맞다고 읽으면 프록시 오류 페이지·잘린 응답을 릴리스로 오인한다(Json.parse와 같은 규칙).
      if (!parser.atEnd()) return null;
    } catch (RuntimeException e) {
      return null;
    } catch (StackOverflowError e) {
      // v0.0.7: 깊이 제한(64)이 있어도 방어적으로 한 번 더 — 사이트 응답 때문에 앱이 죽지 않게 한다.
      return null;
    }
    if (!(root instanceof Map)) return null;
    Map<?, ?> map = (Map<?, ?>) root;
    // v0.3.5: 엄격 타입 검사 — 예전에는 str()이 String.valueOf로 숫자·불리언·객체까지 문자열로 바꿔 받아들였고,
    // bool()은 문자열 "true"와 숫자 1을 읽어 prerelease:"true"·draft:1 같은 비불리언 값을 통과시켰다.
    Object rawTag = map.get("tag_name");
    if (!(rawTag instanceof String)) return null;
    String tag = (String) rawTag;
    if (tag.isEmpty()) return null;
    String version = normalizeVersion(tag);
    // v0.3.6: "v"·"V"·" v "처럼 정규화하고 나면 빈 버전이 되는 태그는 릴리스 버전이 아니다 — 거부한다.
    if (version.isEmpty()) return null;
    // 선택 문자열(name·body·html_url)은 없음/null이면 빈 문자열, 문자열이 아니면 응답 자체를 거부한다.
    if (!isStringOrNull(map.get("name")) || !isStringOrNull(map.get("body"))
        || !isStringOrNull(map.get("html_url"))) return null;
    String name = cleanText(str(map.get("name")));
    String body = str(map.get("body"));
    String htmlUrl = str(map.get("html_url"));
    // v0.4.5 (PadCTS v1.2.8 교차 패치): html_url은 "업데이트 페이지 열기"에 쓰는 주소다 — https의
    // GitHub 호스트(api.github.com·github.com)가 아니거나 백슬래시·제어 문자·보이지 않는 FORMAT 문자가
    // 섞였으면 버린다(빈 문자열 → 앱은 고정 최신 릴리스 주소를 쓴다).
    if (!isSafeWebUrl(htmlUrl) || !isAllowedCheckUrl(htmlUrl)) htmlUrl = "";
    // prerelease·draft는 없으면 false, 있으면 반드시 불리언(true/false)만 — 문자열·숫자·null은 거부한다.
    Boolean preFlag = strictBool(map, "prerelease");
    Boolean draftFlag = strictBool(map, "draft");
    if (preFlag == null || draftFlag == null) return null;
    boolean prerelease = preFlag;
    boolean draft = draftFlag;
    List<Asset> assets = new ArrayList<>();
    Object rawAssets = map.get("assets");
    if (rawAssets != null && !(rawAssets instanceof List)) return null;
    if (rawAssets instanceof List) {
      for (Object o : (List<?>) rawAssets) {
        if (!(o instanceof Map)) continue;
        Map<?, ?> m = (Map<?, ?>) o;
        // v0.3.5: 자산의 이름·다운로드 URL·다이제스트는 문자열만, 크기는 숫자(또는 ASCII 정수 문자열)만 인정한다.
        // 타입이 틀린 필드가 하나라도 있으면 그 자산은 버린다(문자열로 이어 붙여 엉뚱한 URL·이름을 만들지 않는다).
        if (!isStringOrNull(m.get("name")) || !isStringOrNull(m.get("browser_download_url"))
            || !isStringOrNull(m.get("digest")) || !isSizeValue(m.get("size"))) continue;
        String assetName = str(m.get("name"));
        if (assetName.isEmpty()) continue;
        String url = str(m.get("browser_download_url"));
        // v0.5.0 교차 패치: size가 있으면 0·음수·상한(MAX_ASSET_BYTES) 초과를 거부해 그 자산을 버린다.
        // (예전에는 음수·Long.MAX_VALUE·Infinity 둔갑 값이 그대로 카드에 "9,223,372.04 TB"처럼 찍혔다.)
        long size = 0L;
        Object rawSize = m.get("size");
        if (rawSize != null) {
          size = num(rawSize);
          if (!isValidAssetSize(size)) continue;
        }
        String digest = str(m.get("digest"));
        // v0.5.3 (PadFont v1.3.6·PadRemote v0.1.25·NextStop v0.1.27 교차 패치): digest는 SHA-256만 인정한다 —
        // "sha256:<64 hex>" 또는 맨 64-hex(대소문자 무관)만 소문자 64-hex로 정규화하고, "sha512:…"·"md5:…"
        // 처럼 다른 알고리즘이거나 길이가 틀린 값은 버린다(그 자산은 .sha256 자산으로만 검증하게 된다).
        String digestSha = sha256Digest(digest);
        assets.add(new Asset(assetName, url, size, digestSha == null ? "" : digestSha));
      }
    }
    return new ReleaseInfo(
        tag,
        version,
        name,
        body,
        htmlUrl,
        Collections.unmodifiableList(assets),
        prerelease,
        draft);
  }

  /** v0.3.5: 없음/null 또는 문자열인지. */
  private static boolean isStringOrNull(Object o) {
    return o == null || o instanceof String;
  }

  /** v0.3.5: 엄격 불리언 — 키가 없으면 false, 값이 Boolean이 아니면 null(거부). */
  private static Boolean strictBool(Map<?, ?> map, String key) {
    if (map == null || !map.containsKey(key)) return Boolean.FALSE;
    Object o = map.get(key);
    if (o instanceof Boolean) return (Boolean) o;
    return null;
  }

  /** v0.3.5: 자산 size 값 검사 — 없음/null·Number·ASCII 정수 문자열만 허용. */
  private static boolean isSizeValue(Object o) {
    if (o == null) return true;
    if (o instanceof Number) return true;
    if (o instanceof String) return isAsciiInt(((String) o).trim());
    return false;
  }

  /**
   * v0.5.0 교차 패치: 자산 size 상한 검증 — 1바이트 이상 {@link #MAX_ASSET_BYTES} 이하만 유효하다.
   * 0·음수·거대값(Long.MAX_VALUE·Infinity 둔갑 포함)은 거부한다.
   */
  public static boolean isValidAssetSize(long size) {
    return size > 0L && size <= MAX_ASSET_BYTES;
  }

  /** v0.5.0 교차 패치: 유효한 자산 size만 그대로 돌려주고 0·음수·상한 초과는 0(모름)으로 정리한다. */
  public static long cleanAssetSize(long size) {
    return isValidAssetSize(size) ? size : 0L;
  }

  private static String str(Object o) {
    return o == null ? "" : String.valueOf(o);
  }

  private static long num(Object o) {
    if (o instanceof Number) return ((Number) o).longValue();
    if (o instanceof String) {
      // v0.1.7: Long.parseLong은 전각·아랍어 숫자도 읽는다 — ASCII 정수만 받는다.
      String s = ((String) o).trim();
      if (!isAsciiInt(s)) return 0L;
      try {
        return Long.parseLong(s);
      } catch (NumberFormatException ignored) {
      }
    }
    return 0L;
  }

  /** v0.1.7: 부호(선택) + ASCII 0-9만으로 된 정수 문자열인지. 전각·아랍어 숫자·공백·구분자는 거부한다. */
  static boolean isAsciiInt(String s) {
    if (s == null || s.isEmpty()) return false;
    int i = (s.charAt(0) == '+' || s.charAt(0) == '-') ? 1 : 0;
    if (i >= s.length()) return false;
    for (; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /** Minimal recursive-descent JSON reader (objects → LinkedHashMap, arrays → ArrayList). */
  private static final class JsonParser {
    /** v0.0.7: 거대하게 중첩된 배열·객체([[[… / {"a":{… )로 인한 StackOverflowError를 막는 깊이 상한. */
    static final int MAX_JSON_DEPTH = 64;
    private final String s;
    private int i;
    private int depth;

    JsonParser(String s) {
      this.s = s;
    }

    /** v0.3.4: 루트 값을 읽은 뒤 공백(JSON ws)만 남았는지 — 뒤따르는 쓰레기 글자를 거부하는 데 쓴다. */
    boolean atEnd() {
      ws();
      return i >= s.length();
    }

    Object parseValue() {
      ws();
      if (i >= s.length()) throw new IllegalArgumentException("empty JSON");
      char c = s.charAt(i);
      switch (c) {
        case '{':
          return object();
        case '[':
          return array();
        case '"':
          return string();
        case 't':
          expect("true");
          return Boolean.TRUE;
        case 'f':
          expect("false");
          return Boolean.FALSE;
        case 'n':
          expect("null");
          return null;
        default:
          return number();
      }
    }

    private void ws() {
      while (i < s.length()) {
        char c = s.charAt(i);
        if (c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == '\uFEFF') i++;
        else break;
      }
    }

    private void expect(String word) {
      if (!s.startsWith(word, i)) throw new IllegalArgumentException("bad literal at " + i);
      i += word.length();
    }

    private Map<String, Object> object() {
      if (++depth > MAX_JSON_DEPTH) throw new IllegalArgumentException("json nested too deep (max " + MAX_JSON_DEPTH + ")");
      try {
        Map<String, Object> map = new LinkedHashMap<>();
        i++; // {
        ws();
        if (i < s.length() && s.charAt(i) == '}') {
          i++;
          return map;
        }
        while (true) {
          ws();
          if (i >= s.length() || s.charAt(i) != '"')
            throw new IllegalArgumentException("expected key at " + i);
          String key = string();
          ws();
          if (i >= s.length() || s.charAt(i) != ':')
            throw new IllegalArgumentException("expected : at " + i);
          i++;
          map.put(key, parseValue());
          ws();
          if (i >= s.length()) throw new IllegalArgumentException("unterminated object");
          char c = s.charAt(i++);
          if (c == '}') return map;
          if (c != ',') throw new IllegalArgumentException("expected , or } at " + (i - 1));
        }
      } finally {
        depth--;
      }
    }

    private List<Object> array() {
      if (++depth > MAX_JSON_DEPTH) throw new IllegalArgumentException("json nested too deep (max " + MAX_JSON_DEPTH + ")");
      try {
        List<Object> list = new ArrayList<>();
        i++; // [
        ws();
        if (i < s.length() && s.charAt(i) == ']') {
          i++;
          return list;
        }
        while (true) {
          list.add(parseValue());
          ws();
          if (i >= s.length()) throw new IllegalArgumentException("unterminated array");
          char c = s.charAt(i++);
          if (c == ']') return list;
          if (c != ',') throw new IllegalArgumentException("expected , or ] at " + (i - 1));
        }
      } finally {
        depth--;
      }
    }

    private String string() {
      StringBuilder sb = new StringBuilder();
      i++; // opening quote
      while (i < s.length()) {
        char c = s.charAt(i++);
        if (c == '"') return sb.toString();
        if (c != '\\') {
          // v0.3.0: RFC 8259 — 문자열 안의 날것 제어 문자(U+0000..U+001F)는 거절한다(Json 문자열 파서와 같은 규칙).
          // 예전에는 이스케이프 없는 \n·\t·NUL을 그대로 문자열에 넣었다.
          if (c < 0x20) throw new IllegalArgumentException("control char in string");
          sb.append(c);
          continue;
        }
        if (i >= s.length()) throw new IllegalArgumentException("bad escape");
        char e = s.charAt(i++);
        switch (e) {
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case '/':
            sb.append('/');
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            // v0.1.0: 4자리 hex만 허용한다(Integer.parseInt는 부호 '+'/'-'도 받아 \\u-001이 깨진 글자가 됐다).
            if (!Json.isHex4(s, i)) throw new IllegalArgumentException("bad \\u escape");
            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
            i += 4;
            break;
          default:
            throw new IllegalArgumentException("bad escape \\" + e);
        }
      }
      throw new IllegalArgumentException("unterminated string");
    }

    /**
     * v0.3.3: RFC 8259 숫자 문법을 엄격히 검사한다(Json.Parser와 같은 규칙) — [ '-' ] ('0' | 1-9 *DIGIT)
     * [ '.' 1*DIGIT ] [ e/E [+/-] 1*DIGIT ]. 앞 0(01·-01), 끝 점(1.), 앞 점(.5), 숫자 없는 지수(1e·1e+),
     * 앞 부호(+1)를 거절한다.
     */
    private Object number() {
      int start = i;
      if (i < s.length() && s.charAt(i) == '-') i++;
      if (i >= s.length()) throw new IllegalArgumentException("bad number at " + start);
      char c = s.charAt(i);
      if (c == '0') {
        i++;
        if (i < s.length() && isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("leading zero at " + start);
      } else if (c >= '1' && c <= '9') {
        i++;
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      } else {
        throw new IllegalArgumentException("unexpected char at " + i);
      }
      boolean floating = false;
      if (i < s.length() && s.charAt(i) == '.') {
        floating = true;
        i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("bad fraction at " + start);
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
        floating = true;
        i++;
        if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("bad exponent at " + start);
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      String n = s.substring(start, i);
      try {
        if (!floating) return Long.valueOf(Long.parseLong(n));
        double d = Double.parseDouble(n);
        // v0.3.5: 1e999·-1e999는 Infinity로 파싱돼 예외 없이 통과했다(자산 크기가 Long.MAX_VALUE로 둔갑).
        // 유한한 숫자만 받고 NaN/Infinity는 거부한다.
        if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("non-finite number " + n);
        return Double.valueOf(d);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("bad number " + n);
      }
    }

    private static boolean isAsciiDigit(char c) {
      return c >= '0' && c <= '9';
    }
  }

  // ---------------------------------------------------------------- assets

  /** Picks the PayCal APK asset for a release, preferring the exact "PayCal-<version>.apk". */
  public static Asset pickApkAsset(ReleaseInfo release, String version) {
    if (release == null) return null;
    String expected = apkFileName(version == null || version.isEmpty() ? release.version : version);
    Asset fallback = null;
    for (Asset a : release.assets) {
      if (a.name.equals(expected)) return a;
      if (fallback == null
          && a.name.startsWith(APK_PREFIX)
          && a.name.endsWith(APK_SUFFIX)
          && !a.url.isEmpty()) {
        fallback = a;
      }
    }
    return fallback != null && !fallback.url.isEmpty() ? fallback : null;
  }

  /** Picks the ".apk.sha256" companion asset, if the release includes one. */
  public static Asset pickShaAsset(ReleaseInfo release, Asset apk) {
    if (release == null || apk == null) return null;
    String want = apk.name + ".sha256";
    for (Asset a : release.assets) {
      if (a.name.equals(want) || a.name.equals(apk.name.replace(APK_SUFFIX, SHA_SUFFIX))) {
        return a;
      }
    }
    return null;
  }

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): 실패 사유 토큰 접두사 — 발행된 {@code .sha256} 자산 자체의 내용이
   * 손상돼 검증 값을 얻지 못한 경우 {@code sha-asset:<원인>}으로 기록한다.
   */
  public static final String SHA_ASSET_TOKEN = "sha-asset";
  /** v0.6.3: {@code .sha256} 자산 손상 원인 — 65자 이상 hex 덩어리. */
  public static final String ASSET_LEN65 = "len65";
  /** v0.6.3: {@code .sha256} 자산 손상 원인 — 파일 이름·줄 안의 다른 위치에 박힌 해시. */
  public static final String ASSET_NAME = "name";
  /** v0.6.3: {@code .sha256} 자산 손상 원인 — 서로 다른 해시 두 개. */
  public static final String ASSET_TWO = "two";
  /** v0.6.3: {@code .sha256} 자산 손상 원인 — 빈 파일. */
  public static final String ASSET_EMPTY = "empty";
  /** v0.6.3: {@code .sha256} 자산 손상 원인 — 그 밖의 형식 오류. */
  public static final String ASSET_FORMAT = "format";

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): {@link #parseSha256Asset(String)}의 결과 — 올바르면 소문자 64-hex
   * {@link #digest}와 빈 {@link #cause}, 손상이면 빈 digest와 원인 코드({@code len65}·{@code name}·
   * {@code two}·{@code empty}·{@code format}) 하나.
   */
  public static final class ShaAsset {
    public final String digest;
    public final String cause;

    public ShaAsset(String digest, String cause) {
      this.digest = digest == null ? "" : digest;
      this.cause = cause == null ? "" : cause;
    }

    public boolean ok() {
      return cause.isEmpty() && !digest.isEmpty();
    }
  }

  /**
   * v0.0.5: .sha256 파일 본문을 엄격하게 해석한다. sha256sum 형식의 줄
   * ({@code <64자 hex>} + 끝/공백/\* + 파일 이름)만 받아들이고, 64자가 아닌 해시·설명 글 사이에
   * 박힌 해시·서로 다른 해시 여러 개·다른 글자가 섞인 줄은 거부(null)한다.
   * v0.1.6: 줄 구분으로 CRLF·LF·단독 CR·U+2028·U+2029를 모두 인정한다.
   * v0.6.3: 실패 원인을 함께 돌려주는 {@link #parseSha256Asset(String)}에 위임한다.
   */
  public static String parseSha256Text(String text) {
    String d = parseSha256Asset(text).digest;
    return d.isEmpty() ? null : d;
  }

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): {@link #parseSha256Text}와 같은 엄격 파서를 쓰되, 거부한 이유를
   * 원인 코드로 돌려준다 — 고정 순서 {@code len65}(65자 이상 hex 덩어리) → {@code name}(파일 이름·줄 안
   * 다른 위치의 해시) → {@code two}(서로 다른 유효 해시 두 개) → {@code empty}(빈 파일·공백뿐) →
   * {@code format}(그 밖의 깨진 줄). 해시가 없는 보통 글 줄은 유효한 파일에서처럼 건너뛴다.
   */
  public static ShaAsset parseSha256Asset(String text) {
    // v0.0.7: 빈 파일("")에서 charAt(0)이 StringIndexOutOfBoundsException을 던져 앱이 죽던 문제.
    if (text == null || text.isEmpty()) return new ShaAsset("", ASSET_EMPTY);
    // v0.0.8/v0.1.5: 앞쪽 공백 뒤·문서 중간(둘째 줄 첫 글자·해시와 공백 사이)에 섞인 U+FEFF BOM도 지운다.
    String body = Json.stripLeadingBom(text).replace("\uFEFF", "");
    // v0.1.6: 줄 구분은 CRLF·LF뿐 아니라 단독 CR과 유니코드 줄바꿈(U+2028/U+2029)까지 모두 한 줄로 나눈다.
    // (예전에는 단독 CR·U+2028 파일이 한 줄로 붙어 '깨진 줄'로 거부되거나 해시 두 개가 섞였다.)
    String normalized = body.replace("\r\n", "\n").replace('\r', '\n')
        .replace('\u2028', '\n').replace('\u2029', '\n');
    String found = null;
    boolean any = false;
    boolean bad = false;
    boolean len65 = false;
    boolean name = false;
    boolean two = false;
    boolean format = false;
    for (String raw : normalized.split("\n", -1)) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      any = true;
      boolean startsHex64 = line.length() >= 64 && isSha256Hex(line.substring(0, 64));
      boolean validLine = startsHex64
          && (line.length() == 64 || line.charAt(64) == ' ' || line.charAt(64) == '\t' || line.charAt(64) == '*');
      if (!validLine) {
        // v0.0.9: 64자 hex로 시작하는데 구분자가 없거나(65자 이상 hex, hex:파일 등) 64자 hex가 박힌
        // 깨진 줄은 조용히 건너뛰지 않고 거부한다. 예전에는 앞 64자 hex + 다른 글자로 된 줄을
        // 지나쳐 다른 유효한 줄의 해시를 돌려주어 엉뚱한 파일을 검증할 수 있었다.
        if (startsHex64) {
          bad = true;
          if (isHexDigit(line.charAt(64))) len65 = true;
          else format = true;
        } else if (hasHexRun(line, 64)) {
          bad = true;
          if (hasHexRun(line, 65)) len65 = true;
          else name = true;
        }
        continue;
      }
      String rest = line.length() > 64 ? line.substring(65) : "";
      if (hasHexRun(rest, 64)) {
        bad = true; // 파일 이름 자리에 또 다른 해시가 들어 있음
        if (hasHexRun(rest, 65)) len65 = true;
        else name = true;
        continue;
      }
      String hex = line.substring(0, 64).toLowerCase(Locale.ROOT);
      if (found != null && !found.equals(hex)) {
        two = true; // 서로 다른 해시가 두 개 이상
        bad = true;
      } else if (found == null) {
        found = hex;
      }
    }
    if (!any) return new ShaAsset("", ASSET_EMPTY);
    if (!bad && found != null) return new ShaAsset(found, "");
    String cause = len65 ? ASSET_LEN65
        : name ? ASSET_NAME
        : two ? ASSET_TWO
        : ASSET_FORMAT;
    if (!len65 && !name && !two && !format && found != null) {
      // 도달하지 않지만 방어: bad인데 원인을 못 고르면 format.
      cause = ASSET_FORMAT;
    }
    return new ShaAsset("", cause);
  }

  /** v0.6.3: 16진 숫자 하나인지. */
  private static boolean isHexDigit(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
  }

  /** v0.0.9: 문자열 어디에든 64자 연속 hex가 있는지(단어 경계 없이도 검사해 깨진 해시 줄을 잡는다). */
  private static boolean containsSha256HexRun(String s) {
    return hasHexRun(s, 64);
  }

  /** v0.6.3: 문자열 어디에든 {@code min}자 이상 연속 hex가 있는지. */
  private static boolean hasHexRun(String s, int min) {
    if (s == null || s.length() < min) return false;
    int run = 0;
    for (int i = 0; i < s.length(); i++) {
      run = isHexDigit(s.charAt(i)) ? run + 1 : 0;
      if (run >= min) return true;
    }
    return false;
  }

  /** Brief/legacy name for {@link #parseSha256Text}. */
  public static String parseSha256File(String text) {
    return parseSha256Text(text);
  }

  /**
   * v0.5.3 (PadFont v1.3.6·PadRemote v0.1.25·NextStop v0.1.27 교차 패치): GitHub API asset의 {@code digest}
   * 값에서 SHA-256만 인정한다.
   *
   * <ul>
   *   <li>{@code sha256:<64 hex>} 또는 맨 64-hex(앞뒤 공백·대소문자 무관)만 소문자 64-hex로 돌려준다.</li>
   *   <li>{@code sha512:<128 hex>}·{@code md5:<32 hex>}처럼 다른 알고리즘이거나, 길이가 틀리거나, 앞뒤</li>
   *   <li>말고 다른 글자가 섞인 값은 모두 null(거절)로 돌려준다. 예전처럼 다른 알고리즘의 앞 64자를
   *       SHA-256으로 삼거나, 값이 비정상인데도 자산 크기·해시 검증에 섞이지 않게 한다.</li>
   * </ul>
   */
  public static String sha256Digest(String digest) {
    if (digest == null) return null;
    String d = digest.trim();
    if (d.isEmpty() || d.length() > 128) return null;
    int colon = d.indexOf(':');
    if (colon >= 0) {
      if (!asciiEqualsIgnoreCase(d.substring(0, colon).trim(), "sha256")) return null;
      d = d.substring(colon + 1).trim();
    }
    return isSha256Hex(d) ? d.toLowerCase(Locale.ROOT) : null;
  }

  /**
   * Resolves the expected SHA-256 hex digest: the API {@code digest} field ("sha256:…" or a bare
   * 64-hex value) when it is a valid SHA-256, otherwise the strictly-parsed 64-hex digest from the
   * downloaded {@code .sha256} file. v0.5.3: non-SHA-256 digests (sha512: / md5:) are rejected.
   */
  public static String expectedSha(Asset apk, String shaFileText) {
    if (apk != null) {
      String d = sha256Digest(apk.digest);
      if (d != null) return d;
    }
    return parseSha256Text(shaFileText);
  }

  /**
   * Reconciles the two independent SHA-256 sources: the API asset {@code digest} (64-hex, or
   * null) and the text of the release's {@code .sha256} asset. Returns the digest to verify
   * against, or null when neither source has a usable digest OR when both are present and
   * disagree (a swapped asset must never pass). v1.1.2 pairs this with the 403 fallback.
   */
  public static String reconcileSha(String apiDigestHex, String shaFileText) {
    String fromApi = isSha256Hex(apiDigestHex) ? apiDigestHex.toLowerCase(Locale.ROOT) : null;
    String fromFile = parseSha256Text(shaFileText);
    if (fromApi != null && fromFile != null) {
      return fromApi.equals(fromFile) ? fromApi : null;
    }
    return fromApi != null ? fromApi : fromFile;
  }

  /** 태그에 허용되는 글자인지(영문·숫자·. _ - +). */
  private static boolean tagChar(char ch) {
    return (ch >= 'a' && ch <= 'z')
        || (ch >= 'A' && ch <= 'Z')
        || (ch >= '0' && ch <= '9')
        || ch == '.'
        || ch == '_'
        || ch == '-'
        || ch == '+';
  }

  /**
   * Extracts the tag (e.g. "v1.1.2") from a github.com {@code /releases/tag/<tag>} location.
   * Returns null when the location is not a release-tag URL. Query, fragment, extra path
   * parts and trailing markup (HTML quote, tag, whitespace) end the tag.
   *
   * <p>v0.0.4: the 200-HTML fallback passes the whole page tail here. The old version demanded
   * every remaining character be a tag character, so an HTML anchor {@code /releases/tag/v0.0.4">}
   * returned null and the 200 fallback never worked. Now reading stops at the first character
   * that cannot be part of a tag.
   */
  /** v0.0.7: 태그 최대 길이(글자). 이보다 긴 태그는 잘라 돌려주지 않고 잘못된 후보로 버린다. */
  public static final int MAX_TAG_CHARS = 96;

  /**
   * v0.4.6 (PadFont v1.3.0 교차 패치): 리다이렉트 {@code Location}이 이 저장소의 릴리스 태그 주소인지.
   * 루트 기준 경로({@code /WaraGe/PayCal/releases/tag/v0.4.6}) 또는 https의 github.com 같은 경로만 허용한다.
   *
   * <p>예전에는 호스트만 보았기 때문에 protocol-relative {@code //evil.example/WaraGe/PayCal/releases/tag/v9.9.9}
   * 나 다른 저장소 {@code /Other/Repo/releases/tag/v1}·dot segment({@code ..}) 경로도 태그로 삼킬 수 있었다.
   * 이제 {@code //}로 시작하는 protocol-relative, 다른 저장소 경로, {@code .}/{@code ..} 구간, 공백·제어/형식
   * 문자를 모두 거절한다.
   */
  static boolean isAllowedTagLocation(String location) {
    if (location == null) return false;
    String l = location.trim();
    if (l.isEmpty() || !l.equals(location)) return false;
    for (int i = 0; i < l.length(); i++) {
      char ch = l.charAt(i);
      if (ch <= 0x20 || ch >= 0x7f || Character.getType(ch) == Character.FORMAT) return false;
    }
    if (l.startsWith("/")) {
      if (l.startsWith("//")) return false;
      String path = l;
      int cut = path.length();
      for (char stop : new char[] {'?', '#'}) {
        int k = path.indexOf(stop);
        if (k >= 0 && k < cut) cut = k;
      }
      path = path.substring(0, cut);
      return hasSafePath(path) && path.startsWith("/" + REPO + "/releases/tag/");
    }
    try {
      URL u = new URL(l);
      if (!asciiEqualsIgnoreCase("https", u.getProtocol())) return false;
      if (u.getUserInfo() != null) return false;
      int port = u.getPort();
      if (port != -1 && port != 443) return false;
      String host = u.getHost();
      if (host == null) return false;
      host = host.toLowerCase(Locale.ROOT);
      if (!host.equals("github.com")) return false;
      String path = u.getPath();
      return path != null && hasSafePath(path) && path.startsWith("/" + REPO + "/releases/tag/");
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.4.6: 경로 구간은 글자 그대로여야 한다 — {@code .}/{@code ..} 구간 금지, 허용 글자는 영문·대문자·
   * 숫자·{@code - _ . ~ /} 뿐이다. {@code /WaraGe/PayCal/../../Other/Repo} 같은 경로가 서버 정규화로
   * 허용 접두사를 벗어나는 것을 막는다.
   */
  static boolean hasSafePath(String path) {
    if (path == null || path.isEmpty() || !path.startsWith("/")) return false;
    for (int i = 0; i < path.length(); i++) {
      char ch = path.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '/'
              || ch == '-'
              || ch == '_'
              || ch == '.'
              || ch == '~';
      if (!ok) return false;
    }
    for (String seg : path.split("/", -1)) {
      if (seg.equals(".") || seg.equals("..")) return false;
    }
    return true;
  }

  /**
   * Extracts the tag (e.g. "v1.1.2") from a github.com {@code /releases/tag/<tag>} location.
   * Returns null when the location is not a release-tag URL. Query, fragment, extra path
   * parts and trailing markup (HTML quote, tag, whitespace) end the tag.
   *
   * <p>v0.0.4: the 200-HTML fallback passes the whole page tail here. The old version demanded
   * every remaining character be a tag character, so an HTML anchor {@code /releases/tag/v0.0.4">}
   * returned null and the 200 fallback never worked. Now reading stops at the first character
   * that cannot be part of a tag.
   *
   * <p>v0.0.7: 태그가 {@link #MAX_TAG_CHARS}(96)자를 넘으면 앞 96자만 잘라 버전처럼 보이게
   * 돌려주지 않고 null을 돌려준다(스트림 스캐너와 같은 규칙).
   */
  public static String tagFromReleaseLocation(String location) {
    if (location == null) return null;
    String l = location.trim();
    int i = l.indexOf("/releases/tag/");
    if (i < 0) return null;
    return tagAt(l, i + "/releases/tag/".length());
  }

  /** {@code start}부터 tagChar가 이어지는 만큼(최대 {@link #MAX_TAG_CHARS}자) 읽는다. 비었거나 너무 길면 null. */
  private static String tagAt(String s, int start) {
    int cut = 0;
    while (start + cut < s.length() && cut <= MAX_TAG_CHARS && tagChar(s.charAt(start + cut))) cut++;
    if (cut == 0 || cut > MAX_TAG_CHARS) return null;
    return s.substring(start, start + cut);
  }

  /**
   * Finds a release tag in a github.com HTML page (200 response after a proxy resolved the
   * /releases/latest redirect): looks for {@code /releases/tag/<tag>} in canonical links or
   * anchors. Returns null when the page has none.
   */
  public static String tagFromHtml(String html) {
    return tagFromHtml(html, false);
  }

  /**
   * v0.0.6: {@code truncatedAtEnd}가 true면 글 끝에서 잘린(끝 글자가 태그 글자인) 후보는 버린다.
   * 예를 들어 읽기 상한에 걸려 "v0.0.9"가 "v0.0."로 잘린 경우 그 조각을 태그로 돌려주면
   * 엉뚱한 다운로드 URL을 만들거나 이미 있는 버전을 새 버전으로 오인할 수 있다.
   */
  public static String tagFromHtml(String html, boolean truncatedAtEnd) {
    if (html == null || html.isEmpty()) return null;
    // v0.1.0: HTML 주석(<!-- … -->)·선언(<!DOCTYPE …>)·처리 명령어(<?…?>)는 요소가 아니므로 건너뛴다.
    // v0.0.8: rel 대소문자·따옴표·공백 변형을 인정하고 data-rel·canonicalize는 거부한다.
    // v0.0.9: rel이 href보다 뒤에 와도 그 rel이 속한 요소의 '<'부터 '>'까지를 본다.
    final int n = html.length();
    int i = 0;
    while (i < n) {
      int lt = html.indexOf('<', i);
      if (lt < 0) break;
      int constructEnd = htmlConstructEnd(html, lt);
      if (constructEnd > 0) {
        i = constructEnd;
        continue;
      }
      // v0.1.0: 인용 속성 안의 '>'는 요소의 끝이 아니다(따옴표 바깥의 '>'만 요소를 닫는다).
      int limit = Math.min(n, lt + CANONICAL_WINDOW);
      int gt = findElementEnd(html, lt + 1, limit);
      int elemEnd = gt < 0 ? limit : gt;
      String elem = html.substring(lt, Math.max(lt + 1, elemEnd));
      // v0.2.1: 예산(4096글자)에 걸려 닫는 '>' 전에 잘렸으면(windowCut) 태그를 요소 밖까지 이어 읽어
      // 완성된 태그만 돌려준다 — 예전에는 창 끝의 조각("v0.2.")을 그대로 돌려줬다.
      boolean windowCut = gt < 0 && limit < n;
      boolean headCut = gt < 0 && (windowCut || (limit == n && truncatedAtEnd));
      if (isCanonicalElement(elem)) {
        String t = windowCut ? firstTagInCutElement(html, lt, elemEnd, truncatedAtEnd) : firstTagIn(elem, headCut);
        if (t != null) return t;
      }
      if (gt < 0) {
        i = lt + 1; // 닫히지 않은 요소(예산 초과): '<' 다음부터 다시 찾는다
        continue;
      }
      i = gt + 1;
    }
    return firstTagInHtml(html, truncatedAtEnd);
  }

  /**
   * v0.1.0: HTML 주석·선언·처리 명령어가 {@code lt}에서 시작하면 그 뒤 위치를, 요소('<tag …>')면 -1을
   * 돌려준다. 닫히지 않은 주석·선언은 문서 끝까지 삼킨다(주석 안의 링크를 읽지 않게).
   *
   * <p>v0.1.4(NextStop v0.1.1과 같은 패턴): HTML5는 빈 주석 {@code <!-->}·{@code <!--->}를 여는 즉시
   * 닫히는 주석으로 본다. 예전에는 이 둘을 문서 끝까지 주석으로 삼켜 바로 뒤의 canonical 링크를
   * 보지 못했다(보안·업데이트 확인 실패). 주석은 {@code -->}뿐 아니라 {@code --!>}로도 끝나고,
   * {@code <![CDATA[ … ]]>}는 {@code ]]>}까지 한 구역으로 건너뛴다.
   */
  private static int htmlConstructEnd(String html, int lt) {
    final int n = html.length();
    if (html.startsWith("<!--", lt)) {
      int end = commentEnd(html, lt + 4);
      return end < 0 ? n : end;
    }
    if (lt + 1 < n) {
      char c = html.charAt(lt + 1);
      if (c == '!') {
        if (lt + 9 <= n && html.regionMatches(true, lt, "<![CDATA[", 0, 9)) {
          int end = html.indexOf("]]>", lt + 9);
          return end < 0 ? n : end + 3;
        }
        int gt = html.indexOf('>', lt + 2);
        return gt < 0 ? n : gt + 1;
      }
      if (c == '?') {
        int gt = html.indexOf('>', lt + 2);
        return gt < 0 ? n : gt + 1;
      }
    }
    return -1;
  }

  /**
   * v0.1.4: {@code from}(주석 여는 {@code <!--} 바로 뒤)부터 주석이 끝나는 위치(끝 표시 뒤)를 돌려준다.
   * HTML5 토크나이저처럼 {@code <!-->}와 {@code <!--->}는 여는 즉시 닫히고(abrupt closing of empty
   * comment), 그 밖에는 {@code -->} 또는 {@code --!>} 중 먼저 오는 곳에서 닫힌다. 없으면 -1(닫히지 않음).
   */
  private static int commentEnd(String html, int from) {
    final int n = html.length();
    if (from < n) {
      if (html.charAt(from) == '>') return from + 1; // <!-->
      if (html.charAt(from) == '-' && from + 1 < n && html.charAt(from + 1) == '>') return from + 2; // <!--->
    }
    int a = html.indexOf("-->", from);
    int b = html.indexOf("--!>", from);
    if (a < 0 && b < 0) return -1;
    if (a >= 0 && (b < 0 || a < b)) return a + 3;
    return b + 4;
  }

  /**
   * v0.1.7: 태그 속성 따옴표 상태 — 0 따옴표 밖, 1 '"' 값 안, 2 '\'' 값 안, 3 '=' 직후(값 시작 대기).
   */
  private static final int ATTR_NONE = 0;
  private static final int ATTR_DQ = 1;
  private static final int ATTR_SQ = 2;
  private static final int ATTR_EQ = 3;

  /**
   * v0.1.7: HTML5 속성 토크나이저 규칙대로 따옴표 상태를 한 글자 진행한다. 값 따옴표는 '=' 뒤(공백 허용)에
   * 값이 시작될 때만 열리고, 속성 이름 자리의 따옴표(예: {@code <a x="1" ">})는 값 따옴표가 아니다.
   * 예전에는 따옴표 밖에서 만난 모든 '"'·'\''를 값 따옴표로 열어, 닫힌 인용부호 뒤 홀로 남은 따옴표가
   * '>'를 요소 끝으로 보지 못하게 만들고 다음 canonical 요소를 앞 링크 요소에 삼켰다
   * ({@code <a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">} →
   * v0.0.9 대신 앞 링크의 v0.1.0을 canonical로 잘못 귀속).
   */
  private static int attrStep(int state, int c) {
    if (state == ATTR_DQ) return c == '"' ? ATTR_NONE : ATTR_DQ;
    if (state == ATTR_SQ) return c == '\'' ? ATTR_NONE : ATTR_SQ;
    if (state == ATTR_EQ) {
      if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f') return ATTR_EQ;
      if (c == '"') return ATTR_DQ;
      if (c == '\'') return ATTR_SQ;
      // 값이 따옴표로 시작하지 않으면(따옴표 없는 값) 이 글자부터 일반 상태로 본다.
    }
    return c == '=' ? ATTR_EQ : ATTR_NONE;
  }

  /** v0.1.7: 따옴표 값 안인지. */
  private static boolean inQuotedAttr(int state) {
    return state == ATTR_DQ || state == ATTR_SQ;
  }

  /** v0.1.0: {@code from}부터 {@code limit} 앞까지에서 따옴표 바깥의 첫 '>' 위치. 없으면 -1. */
  private static int findElementEnd(String s, int from, int limit) {
    int state = ATTR_NONE;
    for (int i = from; i < limit; i++) {
      char c = s.charAt(i);
      if (inQuotedAttr(state)) {
        state = attrStep(state, c);
      } else if (c == '>') {
        return i;
      } else {
        state = attrStep(state, c);
      }
    }
    return -1;
  }

  private static String firstTagIn(String html, boolean truncatedAtEnd) {
    return firstTagIn(html, truncatedAtEnd, html.length());
  }

  /**
   * v0.2.1: 마커는 {@code markerLimit} 앞에서 시작해야 하고(예산에 걸려 잘린 요소의 안쪽), 태그 글자는
   * 문자열 끝까지 이어 읽는다. {@code truncatedAtEnd}면 끝에 닿아 완성되지 못한 태그는 버린다.
   */
  private static String firstTagIn(String html, boolean truncatedAtEnd, int markerLimit) {
    final int mlen = "/releases/tag/".length();
    int from = 0;
    while (true) {
      int i = html.indexOf("/releases/tag/", from);
      if (i < 0 || i >= markerLimit) return null;
      // v0.0.7: 나머지 전체를 substring으로 복사하지 않고 그 위치에서 바로 읽는다(O(n)).
      String t = tagAt(html, i + mlen);
      if (t != null) {
        int tagEnd = i + mlen + t.length();
        // 상한/스트림 끝에서 태그가 잘렸으면 태그 뒤 글자가 없다 → 완성된 태그가 아니다.
        if (!(truncatedAtEnd && tagEnd >= html.length())) return t;
      }
      from = i + mlen;
    }
  }

  /**
   * v0.2.1: 예산(4096글자)에 걸려 요소가 잘렸을 때(닫는 '>'가 예산 안에 없음) 요소 안에서 시작하는
   * 첫 태그를 찾는다. 스트림 경로처럼 마커는 요소 안에서 시작하고 태그 글자는 요소 밖까지 이어질 수 있으며,
   * 창 끝에 닿은 불완전한 태그 조각은 버린다.
   */
  private static String firstTagInCutElement(String html, int lt, int elemEnd, boolean truncatedAtEnd) {
    int n = html.length();
    int srcEnd = Math.min(n, elemEnd + 14 + MAX_TAG_CHARS + 4);
    String source = html.substring(lt, Math.max(lt + 1, srcEnd));
    // 스트림 경로는 마커 바로 앞까지의 글자 수가 예산과 같을 때(요소가 마커 자리에서 끝남)도
    // 그 요소를 보고, 그 요소까지 예산이 다 찬 경우만 canonical 판정을 한다 — 같은 경계를 쓰려면 마커가
    // elemEnd에서 시작하는 경우(글자 수 == 예산)까지 허용해야 한다.
    int markerLimit = Math.max(0, elemEnd - lt + 1);
    boolean srcCut = srcEnd < n || truncatedAtEnd;
    return firstTagIn(source, srcCut, markerLimit);
  }

  /**
   * v0.1.0: canonical 폴백 — 주석·선언·처리 명령어 안의 링크를 건너뛰고 첫 완성 태그를 찾는다.
   * '<'와 마커 위치를 앞으로만 훑어 O(n)로 끝난다.
   */
  private static String firstTagInHtml(String html, boolean truncatedAtEnd) {
    final String marker = "/releases/tag/";
    final int mlen = marker.length();
    final int n = html.length();
    int lt = html.indexOf('<', 0);
    int m = html.indexOf(marker, 0);
    while (m >= 0) {
      if (lt < 0 || m < lt) {
        String t = tagAt(html, m + mlen);
        if (t != null) {
          int tagEnd = m + mlen + t.length();
          if (!(truncatedAtEnd && tagEnd >= n)) return t;
        }
        int from = m + mlen;
        m = html.indexOf(marker, from);
        if (lt >= 0 && lt < from) lt = html.indexOf('<', from);
        continue;
      }
      int constructEnd = htmlConstructEnd(html, lt);
      int next = constructEnd > 0 ? constructEnd : lt + 1;
      lt = html.indexOf('<', next);
      if (m < next) m = html.indexOf(marker, next);
    }
    return null;
  }

  private static final byte[] TAG_MARKER = "/releases/tag/".getBytes(StandardCharsets.US_ASCII);
  /** v0.0.7: KMP 실패 함수 — 겹치는 접두("/releases/releases/tag/…")를 놓치지 않고 O(n)로 찾기 위해. */
  private static final int[] TAG_MARKER_FAILURE = markerFailure(TAG_MARKER);
  /**
   * canonical 요소 판정 시 요소의 '<'부터 요소 끝(또는 예산 소진)까지 살펴보는 최대 <b>글자(코드 포인트)</b> 수.
   *
   * <p>v0.2.1: 예전에는 400이었고, 스트림 경로는 이 값을 <b>바이트</b>로 세어 문자열 경로(400글자)와 달랐다.
   * 그래서 한글 제목(한 글자 3바이트)이 든 속성이 마커 앞에 있으면 스트림 경로만 요소를 400바이트에서 잘라
   * canonical 링크를 놓쳤다(예: 한글 130자 ≈ 390바이트 + 속성 이름 → 400바이트 초과, 문자열 경로는 통과).
   * 이제 두 경로 모두 글자(코드 포인트)로 세고, 예산을 4096글자로 넓혀 한글 제목 1400자(4200바이트)가 든
   * {@code <link … rel="canonical" …>} 태그도 canonical로 읽는다. 4096글자를 넘는 태그는 예전처럼 버린다.
   * 스트림 경로에서는 UTF-8 연속 바이트(10xxxxxx)를 앞 글자의 일부로 보고 새 글자로 세지 않는다.
   */
  private static final int CANONICAL_WINDOW = 4096;
  /** UTF-8 한 글자는 최대 4바이트 — 링 크기·순차 상한을 바이트로 잡을 때 쓰는 보수적 상한. */
  private static final int CANONICAL_WINDOW_BYTES = CANONICAL_WINDOW * 4;
  /** 최근 바이트만 남기는 링 크기(2의 거듭제곱). CANONICAL_WINDOW_BYTES×2 + 마커 14 + 태그 96보다 크다. */
  private static final int RING_SIZE = 65536;

  private static int[] markerFailure(byte[] p) {
    int[] f = new int[p.length];
    int k = 0;
    for (int i = 1; i < p.length; i++) {
      while (k > 0 && p[i] != p[k]) k = f[k - 1];
      if (p[i] == p[k]) k++;
      f[i] = k;
    }
    return f;
  }

  private static byte ringAt(byte[] ring, long pos) {
    return ring[(int) (pos & (RING_SIZE - 1))];
  }

  /** 스트림에서 찾은 태그 후보(완성 글자를 만난 순간). 요소의 끝('>')과 rel 속성을 뒤이어 확인한다. */
  private static final class TagCandidate {
    final String tag;
    /** 마커(/releases/tag/)의 첫 '/' 위치. */
    final long markerStart;
    /** 태그 글자 바로 뒤의 비태그 바이트(또는 EOF면 total) 위치. */
    final long tagEnd;
    /**
     * v0.1.0: canonical 요소 판정 진행 상태. 0 = 요소 시작 찾는 중, 1 = 요소 끝 '>' 찾는 중,
     * 2 = 끝 확인(요소 문자열 완성), 3 = 요소 밖(canonical 아님).
     */
    int stage;
    long elemStart = -1;
    long scanPos;
    /** v0.1.7: 요소 안 속성 따옴표 상태(ATTR_NONE/ATTR_DQ/ATTR_SQ/ATTR_EQ). */
    int attr;
    long elemEnd = -1;
    /** v0.2.1: 요소의 '<'부터 지금까지 센 글자(코드 포인트) 수 — UTF-8 연속 바이트는 세지 않는다. */
    int chars = 0;

    TagCandidate(String tag, long markerStart, long tagEnd) {
      this.tag = tag;
      this.markerStart = markerStart;
      this.tagEnd = tagEnd;
    }
  }

  /**
   * v0.0.6: github.com 릴리스 페이지 스트림에서 릴리스 태그를 <b>바이트 단위로 증분 검색</b>한다.
   * 상한에 닿아 끝이 잘린 후보는 버리고, 완성된 후보만 쓴다. canonical 링크({@code rel="canonical"}이
   * 같은 요소 안에 있음)가 완성되면 본문 앞쪽의 옛 릴리스 링크보다 우선해 바로 돌려준다.
   *
   * <p>v0.0.7: KMP 실패 함수로 겹치는 접두를 O(n)로 찾고, 최근 1024바이트 링만 보고 canonical을
   * 판정하며, 96자를 넘는 태그는 버리고, rel이 href 뒤에 와도 canonical로 인정한다.
   *
   * <p>v0.1.0 감사 수정:
   * <ul>
   *   <li><b>주석·선언·처리 명령어 무시</b>: {@code <!-- … -->}·{@code <!DOCTYPE …>}·{@code <?…?>} 안의
   *       링크는 태그로 읽지 않는다(주석 처리된 canonical 링크가 이기지 않게). v0.1.4: HTML5 빈 주석
   *       {@code <!-->}·{@code <!--->}는 즉시 닫고, {@code --!>}도 주석 끝으로 보며, {@code <![CDATA[…]]>}도
   *       건너뛴다.</li>
   *   <li><b>인용 속성 안의 '>'</b>: 요소 끝 '>'를 따옴표 바깥에서만 찾아 {@code title="a>b"}가 요소를
   *       일찍 끝내지 않는다.</li>
   *   <li><b>선형 시간</b>: canonical 판정을 후보마다 바이트를 한 번씩만 읽는 증분 상태({@code stage}·
   *       {@code scanPos}·{@code attr})로 이어 가 적대적 페이지에서도 O(n)이다.</li>
   *   <li><b>따옴표 짝(HTML5 속성 규칙)</b>(v0.1.7): 값 따옴표는 '=' 뒤에만 열고, 닫힌 인용부호 뒤 홀로 남은
   *       따옴표나 속성 이름 자리의 따옴표는 무시해 다음 요소를 삼키지 않는다.</li>
   *   <li><b>예산 중단 조각 태그</b>: 상한이 태그 한가운데에서 끝나면 조각을 돌려주지 않고, 태그를
   *       끝내는 구분 글자까지 실제로 읽었을 때만 후보로 인정한다.</li>
   * </ul>
   *
   * @return 완성된 태그(예: "v0.1.0"), 없으면 null
   */
  public static String readHtmlTag(InputStream in) throws IOException {
    // v0.4.7 (PadCTS v1.3.1 교차 패치): 200 /releases/latest HTML 폴백은 이 저장소
    // (/WaraGe/PayCal/releases/tag/<숫자 버전>)만 인정한다. 예전에는 페이지 어디에나 있는 첫
    // /releases/tag/ 링크를 썼기 때문에 다른 저장소 링크나 엉뚱한 태그도 믿을 수 있었다.
    // 상한(MAX_HTML_BYTES)까지 읽은 본문에서 저장소 스코프로 읽고, 상한에서 잘린 후보는 버린다.
    return readHtmlTagScoped(in, MAX_HTML_BYTES);
  }

  /**
   * v0.4.7: 200 본문을 상한까지 읽어 {@link #tagFromLatestPageBody(String, boolean)}로 저장소 스코프 태그를
   * 찾는다. 상한에 닿았는데 스트림에 더 있으면 잘린 것으로 보고 끝에서 끊긴 후보는 버린다.
   */
  static String readHtmlTagScoped(InputStream in, int maxBytes) throws IOException {
    return readHtmlTagWithin(in, maxBytes, Long.MAX_VALUE);
  }

  /**
   * v0.5.4 (SmoothOS v0.4.8 교차 패치): {@link #readHtmlTagScoped(InputStream, int)}와 같은 200 HTML 본문 읽기지만,
   * 읽기 사이마다 {@code deadlineNanos}를 확인해 예산이 떨어지면 {@code IOException("timeout")}으로 끊는다 —
   * 조금씩 천천히 흘리는(drip) 응답이 read 제한 시간만으로는 예산을 넘겨 길어지는 것을 막는다.
   * 마감이 {@link Long#MAX_VALUE}면 시간 제한이 없다(기존 동작 그대로).
   */
  static String readHtmlTagWithin(InputStream in, int maxBytes, long deadlineNanos) throws IOException {
    if (in == null) return null;
    int cap = maxBytes <= 0 ? MAX_HTML_BYTES : maxBytes;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8 * 1024];
    boolean eof = false;
    int zeroReads = 0;
    while (out.size() < cap) {
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("timeout");
      int n = in.read(buf, 0, Math.min(buf.length, cap - out.size()));
      if (n < 0) {
        eof = true;
        break;
      }
      if (n == 0) {
        if (++zeroReads > 64) throw new IOException("HTML 응답을 읽지 못했습니다");
        continue;
      }
      zeroReads = 0;
      out.write(buf, 0, n);
    }
    boolean truncated = false;
    if (!eof && out.size() >= cap) {
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("timeout");
      int peek = 0;
      for (int tries = 0; tries < 8 && peek == 0; tries++) peek = in.read(buf, 0, 1);
      truncated = peek >= 0;
    }
    String body = new String(out.toByteArray(), "UTF-8");
    return tagFromLatestPageBody(body, truncated);
  }

  public static String readHtmlTag(InputStream in, int maxBytes) throws IOException {
    if (in == null) return null;
    final int cap = maxBytes <= 0 ? MAX_HTML_BYTES : maxBytes;
    final byte[] buf = new byte[8 * 1024];
    final byte[] ring = new byte[RING_SIZE];
    final ArrayDeque<TagCandidate> pending = new ArrayDeque<>();
    final String[] firstTag = new String[1];
    // v0.1.0: 주석·선언·처리 명령어 건너뛰기 상태 (v0.1.4: 빈 주석·CDATA 포함 · v0.2.0: 태그 안 따옴표 상태)
    final int[] htmlState = new int[6];
    long total = 0;
    int matchLen = 0;
    boolean collecting = false;
    boolean candOverflow = false;
    long markerStart = -1;
    int zeroReads = 0;
    StringBuilder cand = new StringBuilder(16);
    boolean eof = false;
    String canonical;
    while (total < cap) {
      int n = in.read(buf, 0, (int) Math.min(buf.length, cap - total));
      if (n < 0) {
        eof = true;
        break;
      }
      if (n == 0) {
        // v0.1.5: 0바이트를 계속 돌려주는 깨진 스트림에서 무한히 맴돌지 않는다(일시적 0은 허용).
        if (++zeroReads > 64) throw new IOException("HTML 응답을 읽지 못했습니다");
        continue;
      }
      zeroReads = 0;
      for (int i = 0; i < n; i++) {
        byte b = buf[i];
        long pos = total;
        total++;
        ring[(int) (pos & (RING_SIZE - 1))] = b;

        // 1) 이미 대기 중인 후보가 결과 확정되면 먼저 처리한다(증분 분석으로 O(n)).
        canonical = drainCandidates(pending, ring, total, false, firstTag);
        if (canonical != null) return canonical;

        // v0.1.0: HTML 주석·선언·처리 명령어 안의 바이트는 태그·마커로 읽지 않는다.
        if (htmlSkip(b, htmlState)) continue;

        // 2) 태그 수집 중이면
        if (collecting) {
          if (isTagByte(b)) {
            if (cand.length() < MAX_TAG_CHARS) cand.append((char) (b & 0xff));
            else candOverflow = true; // 96자 초과 후보는 잘라 쓰지 않고 버린다
            continue; // 태그 글자 안에서는 새 마커가 시작될 수 없다('/'가 태그 글자가 아님)
          }
          // 태그가 아닌 글자가 와서 후보가 완성됐다. 이 글자는 마커 검사로 다시 넘긴다.
          collecting = false;
          if (!candOverflow && cand.length() > 0) {
            pending.addLast(new TagCandidate(cand.toString(), markerStart, pos));
          }
          cand.setLength(0);
          candOverflow = false;
        }

        // 3) KMP 마커 검사 — 겹치는 접두(예: /releases/releases/tag/v…)도 놓치지 않는다.
        while (matchLen > 0 && b != TAG_MARKER[matchLen]) matchLen = TAG_MARKER_FAILURE[matchLen - 1];
        if (b == TAG_MARKER[matchLen]) matchLen++;
        if (matchLen == TAG_MARKER.length) {
          collecting = true;
          markerStart = pos - TAG_MARKER.length + 1;
          cand.setLength(0);
          candOverflow = false;
          matchLen = TAG_MARKER_FAILURE[TAG_MARKER.length - 1];
        }

        // 4) 방금 만든 후보가 그 자리에서 확정(완성 글자가 '>' 등)될 수 있다.
        canonical = drainCandidates(pending, ring, total, false, firstTag);
        if (canonical != null) return canonical;
      }
    }
    boolean truncated = false;
    if (!eof && total >= cap) {
      // 상한에 딱 닿았다. 스트림에 바이트가 더 있으면 상한에서 잘린 것이다.
      int peek = 0;
      for (int tries = 0; tries < 8 && peek == 0; tries++) peek = in.read(buf, 0, 1);
      truncated = peek >= 0;
    }
    if (collecting) {
      // truncated면 끝에서 잘린 태그 조각이므로 버린다.
      if (!truncated && !candOverflow && cand.length() > 0) {
        pending.addLast(new TagCandidate(cand.toString(), markerStart, total));
      }
      collecting = false;
      cand.setLength(0);
    }
    canonical = drainCandidates(pending, ring, total, true, firstTag);
    return canonical != null ? canonical : firstTag[0];
  }

  /** v0.1.4: 바이트 수준에서 맞추는 CDATA 여는 표시(대소문자 무시). */
  private static final String CDATA_OPEN = "[CDATA[";

  /**
   * v0.1.0: HTML 주석(<!-- … -->)·선언(<!DOCTYPE …>)·처리 명령어(<?…?>) 안의 바이트인지 추적한다.
   * 안이면 true를 돌려주어 그 바이트를 태그·마커로 읽지 않게 한다(주석 처리된 canonical 링크 무시).
   * 여는 표시를 이루는 글자는 그대로 처리해 태그 수집을 정상적으로 끝낸다('<'). 상태를 int[]로 유지해
   * 청크 경계에서도 선형이다.
   *
   * <p>v0.1.4(NextStop v0.1.1과 같은 패턴): HTML5의 빈 주석 {@code <!-->}·{@code <!--->}는 여는 즉시
   * 닫히고, 주석은 {@code --!>}로도 끝나며, {@code <![CDATA[ … ]]>}는 {@code ]]>}까지 한 구역으로
   * 건너뛴다. 예전에는 {@code <!-->} 뒤의 문서 전체를 주석으로 삼켜 폴백 스캔이 태그를 찾지 못했다.
   *
   * <p>v0.2.0: 태그 안(따옴표 속성 값 포함)에서는 {@code <!--}·{@code <![CDATA[}·{@code <!}·{@code <?}를
   * 주석/선언/처리 명령어로 보지 않는다. 예전에는 {@code <a title="<!--">}처럼 따옴표 속성 값 안에 든
   * {@code <!--}가 스트림 경로에서만 주석을 열어 뒤의 canonical 링크를 통째로 삼켰다(문자 경로
   * {@code tagFromHtml}은 {@code findElementEnd}가 따옴표를 존중해 canonical을 찾는다 — 두 경로 불일치).
   * 태그 경계는 문자열 경로처럼 {@link #attrStep}으로 따옴표를 '=' 뒤에서만 열고 따옴표 밖 '>'에서 닫는다.
   *
   * <p>state = {mode, sub, dashes, commentStart, extra, tagQuote} (길이 6): mode 0 일반, 1 주석, 2 선언/처리
   * 명령어(bogus comment), 3 CDATA. sub 0 일반, 1 '<' 뒤, 2 '<!' 뒤, 3 '<!-' 뒤, 4 "[CDATA[" 접두 맞추는 중,
   * 5 태그 안(attrStep 따옴표 상태 tagQuote).
   */
  private static boolean htmlSkip(byte b, int[] state) {
    int mode = state[0];
    int sub = state[1];
    int dashes = state[2];
    int commentStart = state[3];
    int extra = state[4];
    int tagQuote = state[5];
    boolean skip;
    if (mode == 1) {
      // 주석: --> 또는 --!> 로 닫힌다. 여는 직후의 <!-->·<!---> 는 빈 주석이라 즉시 닫힌다.
      skip = true;
      if (b == '-') {
        dashes = Math.min(3, dashes + 1);
        extra = 0; // "--!" 뒤에 '-'가 오면 종료 표시가 아니다
      } else if (b == '>' && (dashes >= 2 || extra == 1 || (commentStart == 1 && dashes <= 1))) {
        mode = 0;
        dashes = 0;
        commentStart = 0;
        extra = 0;
      } else if (b == '!' && dashes >= 2) {
        dashes = 0;
        commentStart = 0;
        extra = 1; // "--!": 다음 '>' 가 오면 주석 끝
      } else {
        dashes = 0;
        commentStart = 0;
        extra = 0;
      }
    } else if (mode == 3) {
      // CDATA: "]]>" 까지 건너뛴다(extra = 연속으로 본 ']' 수 0..2).
      skip = true;
      if (b == ']') {
        extra = Math.min(2, extra + 1);
      } else if (b == '>' && extra == 2) {
        mode = 0;
        extra = 0;
      } else {
        extra = 0;
      }
    } else if (mode == 2) {
      if (b == '>') mode = 0;
      skip = true;
    } else if (sub == 5) {
      // v0.2.0: 태그 안 — 따옴표 속성 값 안의 글자는 주석/선언/CDATA 여는 표시가 아니다.
      // 따옴표는 '=' 뒤에서만 열리고(attrStep), 따옴표 밖 '>'에서 태그가 닫힌다(문자열 경로 findElementEnd와 같음).
      skip = false;
      if (inQuotedAttr(tagQuote)) {
        tagQuote = attrStep(tagQuote, b & 0xff);
      } else if (b == '>') {
        sub = 0;
        tagQuote = ATTR_NONE;
      } else {
        tagQuote = attrStep(tagQuote, b & 0xff);
      }
    } else if (sub == 4) {
      // "<![CDATA[" 접두를 맞추는 중 — extra = 지금까지 맞춘 글자 수(1..6).
      char want = CDATA_OPEN.charAt(extra);
      tagQuote = ATTR_NONE;
      if (asciiIgnoreCase(b, want)) {
        if (extra == CDATA_OPEN.length() - 1) {
          mode = 3;
          sub = 0;
          dashes = 0;
          extra = 0;
        } else {
          extra++;
        }
        skip = false;
      } else if (b == '>') {
        // v0.2.0: CDATA 접두가 아닌 '<!…'는 이 '>'에서 끝나는 bogus 선언이다(문자열 경로 indexOf('>')).
        sub = 0;
        extra = 0;
        skip = true;
      } else if (b == '<') {
        // v0.2.0: bogus 선언 안의 '<'는 선언을 다시 시작하지 않는다(HTML5 bogus comment — '>'까지 한 구역).
        mode = 2;
        sub = 0;
        extra = 0;
        skip = true;
      } else {
        mode = 2;
        sub = 0;
        extra = 0;
        skip = true;
      }
    } else if (sub == 0) {
      if (b == '<') { sub = 1; skip = false; } else skip = false;
    } else if (sub == 1) {
      if (b == '!') { sub = 2; skip = false; }
      else if (b == '?') { mode = 2; sub = 0; skip = false; }
      else {
        // v0.2.0: '<' 뒤 첫 글자부터 태그 안(따옴표 상태 추적). 예전에는 이 자리에서 바로 일반 상태로 돌아가
        // 태그 속성 값 안의 <!--·<![CDATA[를 주석/CDATA로 잘못 읽었다.
        sub = 5;
        tagQuote = attrStep(ATTR_NONE, b & 0xff);
        skip = false;
      }
    } else if (sub == 2) {
      if (b == '-') { sub = 3; skip = false; }
      else if (b == '[') { sub = 4; extra = 1; skip = false; }
      else if (b == '>') { sub = 0; skip = true; } // v0.2.0: <!> 는 빈 bogus 선언 — 자기 '>'에서 끝난다
      else { mode = 2; sub = 0; skip = true; } // v0.2.0: '<'도 bogus 선언 안의 글자다(재시작 아님)
    } else {
      if (b == '-') { mode = 1; sub = 0; dashes = 0; commentStart = 1; extra = 0; skip = false; }
      else if (b == '>') { sub = 0; skip = false; }
      else { mode = 2; sub = 0; skip = true; } // v0.2.0: '<'도 bogus 선언 안의 글자다
    }
    state[0] = mode;
    state[1] = sub;
    state[2] = dashes;
    state[3] = commentStart;
    state[4] = extra;
    state[5] = tagQuote;
    return skip;
  }

  /** v0.1.4: ASCII 대소문자 무시 비교("<![CDATA[" 접두). */
  private static boolean asciiIgnoreCase(byte b, char want) {
    int c = b & 0xff;
    if (c >= 'a' && c <= 'z') c -= 32;
    int w = want;
    if (w >= 'a' && w <= 'z') w -= 32;
    return c == w;
  }

  private static boolean isTagByte(byte b) {
    int c = b & 0xff;
    if (c >= 0x80) return false; // 태그는 ASCII 글자만 쓴다
    return tagChar((char) c);
  }

  /**
   * 대기 중인 후보 중 결과가 확정된 것을 완성 순서대로 판정한다.
   * canonical 요소면 그 태그를 돌려주고, 아니면 firstTag[0]을 채운다. 아직 요소 끝이 덜 왔으면 null.
   */
  private static String drainCandidates(ArrayDeque<TagCandidate> pending, byte[] ring, long total,
      boolean flush, String[] firstTag) {
    while (!pending.isEmpty()) {
      TagCandidate c = pending.peekFirst();
      advanceCandidate(c, ring, total);
      if (c.stage == 1 && flush) {
        c.elemEnd = Math.min(total, c.tagEnd + CANONICAL_WINDOW_BYTES);
        c.stage = 2;
      }
      boolean complete = flush || c.stage == 2 || c.stage == 3 || total - c.tagEnd >= CANONICAL_WINDOW_BYTES;
      if (!complete) return null; // 뒤 후보들은 이 후보보다 좁은 구간만 보므로 아직 확정되지 않았다
      pending.removeFirst();
      if (c.stage == 2) {
        String tag = canonicalTagOf(c, ring);
        if (tag != null) return tag; // canonical은 본문의 어떤 링크보다 우선한다
      }
      if (firstTag[0] == null) firstTag[0] = c.tag;
    }
    return null;
  }

  /**
   * v0.1.0: 후보의 canonical 요소 판정을 이어서 진행한다(한 후보가 읽는 바이트는 최대 한 번 → O(n)).
   * 요소 시작 '<'는 마커 앞 {@link #CANONICAL_WINDOW}글자 안에서 가장 먼(바깥) 것부터 찾아, 그 '<'부터
   * 마커까지 따옴표 밖 '>'가 없어야 한다. 요소 끝 '>'는 따옴표 바깥에서만 찾는다(인용 속성 안 '>' 무시).
   *
   * <p>v0.2.1: 창을 바이트가 아니라 글자(코드 포인트)로 센다 — 마커 앞쪽은 UTF-8 연속 바이트(10xxxxxx)를
   * 새 글자로 세지 않고 뒤로 훑어 창의 시작을 정하고, 요소 끝까지는 '<'부터 센 글자가
   * {@link #CANONICAL_WINDOW}를 넘으면 그 자리에서 요소를 자른다(문자열 경로의 lt + CANONICAL_WINDOW와 같은 예산).
   */
  private static void advanceCandidate(TagCandidate c, byte[] ring, long total) {
    if (c.stage == 0) {
      long from = windowStartCodePoints(ring, c.markerStart);
      long found = -1;
      int attrAtMarker = ATTR_NONE;
      for (long i = from; i < c.markerStart; i++) {
        if (ringAt(ring, i) != '<') continue;
        int q = elementAttrStateAt(ring, i, c.markerStart);
        if (q >= 0) {
          found = i;
          attrAtMarker = q;
          break;
        }
      }
      c.elemStart = found;
      if (found < 0) {
        c.stage = 3;
        return;
      }
      c.attr = attrAtMarker;
      c.scanPos = c.markerStart;
      c.chars = countCodePoints(ring, found, c.markerStart);
      c.stage = 1;
    }
    if (c.stage == 1) {
      long limit = Math.min(total, c.tagEnd + CANONICAL_WINDOW_BYTES);
      while (c.scanPos < limit) {
        int v = ringAt(ring, c.scanPos) & 0xff;
        boolean continuation = (v & 0xC0) == 0x80; // v0.2.1: UTF-8 연속 바이트는 앞 글자의 일부
        if (!continuation && c.chars >= CANONICAL_WINDOW) {
          // 글자 예산 소진 — 다음 글자(4097번째)부터는 요소 밖으로 본다(문자열 경로 limit과 같은 예산).
          c.elemEnd = c.scanPos;
          c.stage = 2;
          return;
        }
        if (inQuotedAttr(c.attr)) {
          c.attr = attrStep(c.attr, v);
        } else if (v == '>') {
          c.elemEnd = c.scanPos;
          c.stage = 2;
          return;
        } else {
          c.attr = attrStep(c.attr, v);
        }
        if (!continuation) c.chars++;
        c.scanPos++;
      }
      if (total - c.tagEnd >= CANONICAL_WINDOW_BYTES) {
        c.elemEnd = limit;
        c.stage = 2;
      }
    }
  }

  /**
   * v0.2.1: {@code markerStart} 앞쪽으로 {@link #CANONICAL_WINDOW}글자(코드 포인트)만큼만 되짚은 위치.
   * UTF-8 연속 바이트(10xxxxxx)는 앞 글자의 일부라 새 글자로 세지 않는다. 한 글자가 최대 4바이트이므로
   * 바이트 하한({@code markerStart - CANONICAL_WINDOW_BYTES})을 함께 둔다.
   */
  private static long windowStartCodePoints(byte[] ring, long markerStart) {
    long bound = Math.max(0L, markerStart - CANONICAL_WINDOW_BYTES);
    int chars = 0;
    for (long i = markerStart - 1; i >= bound; i--) {
      int v = ringAt(ring, i) & 0xff;
      if ((v & 0xC0) == 0x80) continue; // 연속 바이트는 앞 글자의 일부
      if (chars >= CANONICAL_WINDOW) return i + 1; // 이 글자부터는 예산 밖
      chars++;
    }
    return bound;
  }

  /** v0.2.1: [from, to) 바이트의 글자(코드 포인트) 수 — UTF-8 연속 바이트(10xxxxxx)는 세지 않는다. */
  private static int countCodePoints(byte[] ring, long from, long to) {
    int chars = 0;
    for (long i = from; i < to; i++) {
      if ((ringAt(ring, i) & 0xC0) != 0x80) chars++;
    }
    return chars;
  }

  /**
   * v0.1.0: {@code lt}의 '<'부터 {@code markerStart}까지 따옴표 밖 '>'가 없으면 마커 위치의 속성
   * 상태(ATTR_NONE/ATTR_DQ/ATTR_SQ/ATTR_EQ)를, 중간에 요소가 끝나면('>'가 따옴표 밖) -1을 돌려준다.
   * v0.1.7: 따옴표 짝은 HTML5 속성 규칙(값 따옴표는 '=' 뒤에만)으로 센다.
   */
  private static int elementAttrStateAt(byte[] ring, long lt, long markerStart) {
    int state = ATTR_NONE;
    for (long i = lt + 1; i < markerStart; i++) {
      int v = ringAt(ring, i) & 0xff;
      if (inQuotedAttr(state)) {
        state = attrStep(state, v);
      } else if (v == '>') {
        return -1;
      } else {
        state = attrStep(state, v);
      }
    }
    return state;
  }

  /** 요소 문자열 [elemStart, elemEnd)이 rel="canonical"을 담고 있으면 그 태그, 아니면 null. */
  private static String canonicalTagOf(TagCandidate c, byte[] ring) {
    long elemStart = c.elemStart;
    long elemEnd = c.elemEnd;
    if (elemStart < 0 || elemEnd <= elemStart) return null;
    StringBuilder sb = new StringBuilder((int) Math.min(elemEnd - elemStart, 2048L));
    for (long i = elemStart; i < elemEnd; i++) {
      int v = ringAt(ring, i) & 0xff;
      // v0.1.9: 비ASCII 바이트를 ASCII 공백으로 바꾸면 rel="canonical\u00a0alternate" 같은 값이
      // 토큰 목록으로 쪼개져 canonical이 된다(문자 경로의 isCanonicalElement는 NBSP를 토큰 구분자로 보지 않는다).
      // 토큰 구분자가 아닌 대체 문자로 바꿔 두 경로가 같은 판정을 하게 한다.
      sb.append(v < 0x80 ? (char) v : '\uFFFD');
    }
    return isCanonicalElement(sb.toString()) ? c.tag : null;
  }

  /**
   * 요소 문자열에 rel 속성값이 canonical인지(따옴표·공백·대소문자 변형 포함, data-rel 등은 제외).
   *
   * <p>v0.1.8: 요소 글자를 HTML5처럼 태그 이름 → 속성 이름 → (선택) '=' → 속성 값 순서로 읽는다.
   * 예전에는 글자 전체에서 ' rel='을 찾아, 다른 속성 값 안에 글자로 들어 있는
   * {@code <link title=" rel='canonical'" href="...v9.9.9">} 같은 가짜 요소가 진짜 canonical 링크를
   * 이겼습니다. 이제 따옴표 안의 값은 통째로 속성 값으로 읽어 속성 이름으로 보지 않습니다.
   *
   * <p>v0.1.9: HTML5처럼 rel은 ASCII 공백으로 나눈 토큰 목록이다 — 그중 한 토큰이 정확히
   * {@code canonical}이면 canonical 링크다({@code rel="canonical alternate"}·{@code rel="alternate canonical"}
   * 인정, {@code rel="canonicalize"} 거부). 예전에는 값 전체가 {@code canonical}일 때만 인정해,
   * 토큰이 여러 개인 진짜 canonical 링크를 놀쳐 앞의 옛 릴리스 링크로 떨어졌다.
   */
  private static boolean isCanonicalElement(String element) {
    if (element == null) return false;
    // v0.2.2: 문자열 전체를 toLowerCase(Locale.ROOT)로 접지 않고 ASCII만 대소문자를 무시한다
    // (터키어 ı/İ·Kelvin K처럼 비ASCII 글자가 ASCII로 접히거나 길이가 늘어나는 것을 막는다).
    final int n = element.length();
    int i = 0;
    while (i < n && element.charAt(i) != '<') i++;
    if (i >= n) return false;
    i++; // '<' 다음
    // 태그 이름(속성이 아니다)
    while (i < n && !isHtmlSpace(element.charAt(i)) && element.charAt(i) != '>' && element.charAt(i) != '/') i++;
    while (i < n) {
      while (i < n && (isHtmlSpace(element.charAt(i)) || element.charAt(i) == '/')) i++;
      if (i >= n || element.charAt(i) == '>') return false; // 요소 끝
      int nameStart = i;
      while (i < n && !isHtmlSpace(element.charAt(i)) && element.charAt(i) != '=' && element.charAt(i) != '>'
          && element.charAt(i) != '/') i++;
      String name = element.substring(nameStart, i);
      while (i < n && isHtmlSpace(element.charAt(i))) i++;
      String value = "";
      if (i < n && element.charAt(i) == '=') {
        i++;
        while (i < n && isHtmlSpace(element.charAt(i))) i++;
        if (i < n && (element.charAt(i) == '"' || element.charAt(i) == '\'')) {
          char q = element.charAt(i++);
          int end = element.indexOf(q, i);
          if (end < 0) {
            value = element.substring(i);
            i = n;
          } else {
            value = element.substring(i, end);
            i = end + 1;
          }
        } else {
          int vs = i;
          while (i < n && !isHtmlSpace(element.charAt(i)) && element.charAt(i) != '>' && element.charAt(i) != '/') i++;
          value = element.substring(vs, i);
        }
      }
      // v0.2.2: HTML5처럼 속성 값의 숫자 문자 참조(&#…; · &#x…;)를 해석한 뒤, ASCII 대소문자만 무시하고 rel 토큰을 본다.
      if (asciiEqualsIgnoreCase(name, "rel") && relHasCanonical(decodeNumericCharRefs(value))) return true;
    }
    return false;
  }

  /**
   * v0.2.2: HTML5 숫자 문자 참조(&#십진수; · &#x16진수;)를 HTML5 규칙대로 해석한다.
   *
   * <ul>
   *   <li>{@code &#0;}, UTF-16 서로게이트({@code &#xD800;}–{@code &#xDFFF;}), {@code &#x110000;} 이상(자릿수가 아무리 길어도)은
   *       U+FFFD로 바꾼다. {@code &#x110000;} 이상은 공백이 아니므로 rel 토큰 구분자가 되지 않는다.</li>
   *   <li>C1 제어 문자({@code &#x80;}–{@code &#x9F;})는 windows-1252 표로 옮긴다(0x80 → €, 0x85 → …, 0x9F → Ÿ).
   *       표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그 코드 포인트 그대로 남긴다. 어느 것도 HTML5 ASCII 공백이 아니다.</li>
   *   <li>숫자가 없으면(&#;·&#x;) 글자 그대로 둔다. 속성 값 안에서 세미콜론이 없고 바로 뒤가 '=' 또는 ASCII 영숫자면
   *       HTML5처럼 문자 참조로 해석하지 않는다({@code &#105cal} → 그대로).</li>
   * </ul>
   */
  static String decodeNumericCharRefs(String s) {
    if (s == null || s.indexOf('&') < 0) return s;
    final int n = s.length();
    StringBuilder sb = new StringBuilder(n);
    int i = 0;
    while (i < n) {
      char c = s.charAt(i);
      if (c != '&' || i + 1 >= n || s.charAt(i + 1) != '#') {
        sb.append(c);
        i++;
        continue;
      }
      int p = i + 2;
      boolean hex = p < n && (s.charAt(p) == 'x' || s.charAt(p) == 'X');
      if (hex) p++;
      int digitsStart = p;
      long cp = 0L;
      while (p < n) {
        int d = hexDigit(s.charAt(p), hex);
        if (d < 0) break;
        if (cp <= 0x10FFFFL) cp = cp * (hex ? 16L : 10L) + d;
        if (cp > 0x10FFFFL) cp = 0x110000L; // 자릿수가 아무리 길어도 상한을 넘지 않게 고정(→ U+FFFD)
        p++;
      }
      if (p == digitsStart) { // 숫자가 없다 — 글자 그대로
        sb.append(c);
        i++;
        continue;
      }
      boolean semi = p < n && s.charAt(p) == ';';
      if (!semi && p < n) {
        // HTML5: 속성 값 안에서 세미콜론이 없고 바로 뒤가 '=' 또는 ASCII 영숫자면 문자 참조가 아니다.
        char next = s.charAt(p);
        if (next == '=' || isAsciiAlnum(next)) {
          sb.append(c);
          i++;
          continue;
        }
      }
      if (semi) p++;
      appendHtmlNumericReference(sb, cp);
      i = p;
    }
    return sb.toString();
  }

  private static int hexDigit(char c, boolean hex) {
    if (c >= '0' && c <= '9') return c - '0';
    if (!hex) return -1;
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return -1;
  }

  private static boolean isAsciiAlnum(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
  }

  /** HTML5 C1(0x80–0x9F) → windows-1252 대응표. 표에 없는 자리(0x81·0x8D·0x8F·0x90·0x9D)는 그 코드 포인트 그대로다. */
  private static final char[] WINDOWS_1252_C1 = {
      '\u20AC', '\u0081', '\u201A', '\u0192', '\u201E', '\u2026', '\u2020', '\u2021',
      '\u02C6', '\u2030', '\u0160', '\u2039', '\u0152', '\u008D', '\u017D', '\u008F',
      '\u0090', '\u2018', '\u2019', '\u201C', '\u201D', '\u2022', '\u2013', '\u2014',
      '\u02DC', '\u2122', '\u0161', '\u203A', '\u0153', '\u009D', '\u017E', '\u0178'
  };

  /** v0.2.2: 해석한 코드 포인트 하나를 HTML5 규칙대로 StringBuilder에 붙인다(0·서로게이트·초과 → U+FFFD, C1 → windows-1252). */
  private static void appendHtmlNumericReference(StringBuilder sb, long cp) {
    if (cp == 0L || cp > 0x10FFFFL || (cp >= 0xD800L && cp <= 0xDFFFL)) {
      sb.append('\uFFFD');
      return;
    }
    if (cp >= 0x80L && cp <= 0x9FL) {
      sb.append(WINDOWS_1252_C1[(int) cp - 0x80]);
      return;
    }
    sb.appendCodePoint((int) cp);
  }

  /**
   * v0.2.2: ASCII A–Z만 대소문자를 무시하는 비교. String.equalsIgnoreCase는 터키어 점 없는 i(ı, U+0131)·
   * 점 있는 İ(U+0130)·Kelvin K(K, U+212A) 같은 비ASCII 글자를 ASCII와 같다고 보므로 쓰지 않는다.
   * 예: {@code asciiEqualsIgnoreCase("canonıcal", "canonical") == false}, {@code asciiEqualsIgnoreCase("REL", "rel") == true}.
   */
  static boolean asciiEqualsIgnoreCase(String a, String b) {
    if (a == null || b == null) return a == b;
    if (a.length() != b.length()) return false;
    return asciiEqualsIgnoreCase(a, 0, b);
  }

  /** v0.2.2: {@code s}의 {@code start}부터 {@code want}(ASCII)와 ASCII 대소문자만 무시하고 같은지. */
  static boolean asciiEqualsIgnoreCase(String s, int start, String want) {
    if (s == null || want == null || start < 0 || start + want.length() > s.length()) return false;
    for (int k = 0; k < want.length(); k++) {
      char x = s.charAt(start + k);
      char y = want.charAt(k);
      if (x == y) continue;
      if (x >= 'A' && x <= 'Z') x += 32;
      if (y >= 'A' && y <= 'Z') y += 32;
      if (x != y) return false;
    }
    return true;
  }

  /**
   * v0.1.9: HTML의 rel은 ASCII 공백으로 나눈 토큰 목록(WHATWG HTML "unordered set of unique
   * space-separated tokens")이다. 그중 한 토큰이 정확히 {@code canonical}이면 true.
   * v0.2.2: 토큰 비교는 ASCII 대소문자만 무시한다(비ASCII가 ASCII로 접히지 않는다).
   * U+00A0 같은 비ASCII 공백은 토큰 구분자가 아니다(HTML5와 같음).
   */
  private static boolean relHasCanonical(String value) {
    if (value == null) return false;
    int n = value.length();
    int i = 0;
    while (i < n) {
      while (i < n && isHtmlSpace(value.charAt(i))) i++;
      int start = i;
      while (i < n && !isHtmlSpace(value.charAt(i))) i++;
      if (i - start == 9 && asciiEqualsIgnoreCase(value, start, "canonical")) return true;
    }
    return false;
  }

  /** HTML 속성 구분 공백(HTML5 ASCII whitespace). */
  private static boolean isHtmlSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f';
  }

  /**
   * Builds a {@link ReleaseInfo} from just a tag using the repository's asset naming rule:
   * {@code .../releases/download/<tag>/PayCal-<version>.apk} plus its {@code .sha256}. Release
   * notes and the API digest are unavailable on this path (empty / null); the .sha256 asset is
   * still downloaded and checked before installing.
   */
  public static ReleaseInfo fallbackRelease(String tag) {
    if (tag == null || tag.trim().isEmpty()) return null;
    String t = tag.trim();
    String version = normalizeVersion(t);
    if (version.isEmpty()) return null;
    // v0.0.6: 프리릴리스 표시가 붙은 태그(v0.0.7-beta.1 등)는 정식 업데이트로 안내하지 않는다.
    if (hasPrerelease(version)) return null;
    String apkName = apkFileName(version);
    String base = RELEASES_DOWNLOAD_BASE + t + "/";
    List<Asset> assets = new ArrayList<>();
    assets.add(new Asset(apkName, base + apkName, 0L, null));
    assets.add(new Asset(apkName + ".sha256", base + apkName + ".sha256", 0L, null));
    return new ReleaseInfo(
        t,
        version,
        "PayCal " + t,
        "",
        RELEASES_TAG_BASE + t,
        Collections.unmodifiableList(assets),
        false,
        false);
  }

  public static boolean isSha256Hex(String s) {
    if (s == null || s.length() != 64) return false;
    for (int i = 0; i < 64; i++) {
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
      if (!hex) return false;
    }
    return true;
  }

  /** Lowercase hex SHA-256 of the given bytes. */
  public static String sha256Hex(byte[] data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(data == null ? new byte[0] : data);
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  /** True only when the data's SHA-256 matches a 64-hex expected digest. */
  public static boolean verifySha256(byte[] data, String expectedHex) {
    if (!isSha256Hex(expectedHex)) return false;
    String actual = sha256Hex(data);
    return asciiEqualsIgnoreCase(actual, expectedHex);
  }

  /**
   * v0.6.1: lowercase hex SHA-256 of a regular file, streamed in 16 KB chunks (no full-file buffer).
   * A symlink, non-file, unreadable or oversized file returns "" so the caller never reports a fake digest.
   */
  static String fileSha256Hex(File file) {
    // v0.6.3: isSymlink/isFile만 보던 것을 NOFOLLOW 속성(isRegularNoFollow)까지 확인하고, 연 뒤에도
    // 그 자리가 일반 파일인지 다시 본다(디렉터리·특수 파일·심볼릭 링크는 해시하지 않는다).
    if (file == null || isSymlink(file) || !isRegularNoFollow(file)) return "";
    long len = file.length();
    if (len <= 0L || len > MAX_APK_BYTES) return "";
    InputStream in = null;
    try {
      in = java.nio.file.Files.newInputStream(file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
      if (!isRegularNoFollow(file)) return "";
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] buf = new byte[16 * 1024];
      int n;
      int zeroReads = 0;
      long total = 0L;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          if (++zeroReads > 64) return "";
          continue;
        }
        zeroReads = 0;
        total += n;
        if (total > MAX_APK_BYTES) return "";
        md.update(buf, 0, n);
      }
      byte[] digest = md.digest();
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    } finally {
      if (in != null) {
        try {
          in.close();
        } catch (IOException ignored) {
        }
      }
    }
  }

  /**
   * v0.0.4: checks a cached pending APK on disk against the SHA-256 recorded when it was verified.
   * A file that is missing, empty, larger than {@link #MAX_APK_BYTES}, or whose bytes no longer
   * match is reported false so {@code UpdateCenter.pendingApk} can delete the corrupt file.
   */
  public static boolean fileMatchesSha256(File file, String expectedHex) {
    // v0.6.3: NOFOLLOW 속성까지 확인한다 — 링크·디렉터리·특수 파일은 해시하지 않는다.
    if (file == null || isSymlink(file) || !isRegularNoFollow(file) || !isSha256Hex(expectedHex)) return false;
    long len = file.length();
    if (len <= 0L || len > MAX_APK_BYTES) return false;
    InputStream in = null;
    try {
      // v0.1.7: isSymlink 검사 뒤 열기까지 사이에 링크로 바뀌는 TOCTOU를 막는다 — NOFOLLOW_LINKS로 연다.
      in = java.nio.file.Files.newInputStream(file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
      if (!isRegularNoFollow(file)) return false;
      ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.min(len, 1_048_576L));
      byte[] buf = new byte[16 * 1024];
      int n;
      int zeroReads = 0;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          // v0.1.5: 0바이트 read()를 EOF로 오인해 잘린 해시를 계산하거나 무한히 맴돌지 않는다.
          if (++zeroReads > 64) return false;
          continue;
        }
        zeroReads = 0;
        out.write(buf, 0, n);
        if (out.size() > MAX_APK_BYTES) return false;
      }
      return verifySha256(out.toByteArray(), expectedHex);
    } catch (Exception e) {
      return false;
    } finally {
      if (in != null) {
        try {
          in.close();
        } catch (IOException ignored) {
        }
      }
    }
  }

  /**
   * v0.6.3 (SmoothOS v0.5.7 parity): 대기 APK의 SHA-256 검증 결과를 경로·크기·수정 시각·기대 해시로 캐시한다.
   * 10 MB 파일을 해시하는 {@link #fileMatchesSha256(File, String)}을 파일이 바뀌지 않은 동안 다시 부르지
   * 않는다(화면 재그리기·카드 갱신마다 다시 해시하던 비용 제거). 링크·특수 파일·읽을 수 없는 파일은
   * 캐시하지 않고 바로 거짓을 돌려준다.
   */
  public static final class ShaMatchCache {
    private String key = "";
    private boolean matched;
    /** 캐시가 그대로 맞은 횟수(해시 재실행 없음). */
    public int hits;
    /** 실제로 파일을 해시한 횟수. */
    public int misses;

    public synchronized boolean matches(File file, String expectedHex) {
      String k = cacheKey(file, expectedHex);
      if (k.isEmpty()) {
        key = "";
        matched = false;
        // 링크·잘못된 해시·읽기 불가: 해시하지 않고 거짓.
        if (file == null || !isSha256Hex(expectedHex) || isSymlink(file) || !isRegularNoFollow(file)) return false;
        key = "";
        misses++;
        return fileMatchesSha256(file, expectedHex);
      }
      if (k.equals(key)) {
        hits++;
        return matched;
      }
      boolean ok = fileMatchesSha256(file, expectedHex);
      key = k;
      matched = ok;
      misses++;
      return ok;
    }

    /** v0.6.3: 기억한 결과를 버린다(다운로드 완료·[파일 지우기] 뒤 호출). */
    public synchronized void clear() {
      key = "";
      matched = false;
    }

    /** 캐시 키 — 경로·크기·수정 시각·기대 해시. 링크·비정상 파일·시각 0이면 빈 문자열(캐시 안 함). */
    static String cacheKey(File file, String expectedHex) {
      if (file == null || !isSha256Hex(expectedHex)) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = file.length();
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime + "|" + expectedHex.toLowerCase(Locale.ROOT);
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v0.6.4 (v0.6.3 후보 2): 대기 APK의 서명 키 지문·설치된 앱과의 일치 상태를 경로·크기·수정 시각 키로
   * 기억한다. 카드를 다시 그릴 때마다 PackageManager.getPackageArchiveInfo를 두 번(지문·서명 비교) 묻던 것을
   * 같은 파일이면 기억한 결과로 줄인다. 링크·비정상 파일·시각 0은 캐시하지 않는다.
   */
  public static final class SignerCache {
    /** 캐시에 담는 서명 조회 결과 한 벌 — 짧은 지문(없으면 빈 문자열)과 일치 상태 코드. */
    public static final class Entry {
      public final String fingerprint;
      public final int state;

      public Entry(String fingerprint, int state) {
        this.fingerprint = fingerprint == null ? "" : fingerprint;
        this.state = state;
      }
    }

    private String key = "";
    private String fingerprint = "";
    private int state;
    private boolean has;
    /** 캐시가 그대로 맞은 횟수(PackageManager 재조회 없음). */
    public int hits;
    /** 새로 조회해 캐시에 넣은 횟수. */
    public int misses;

    /** 파일 키가 그대로인 기억이 있으면 돌려준다. 없으면 null(호출부가 새로 조회해 {@link #put} 한다). */
    public synchronized Entry get(File file) {
      String k = cacheKey(file);
      if (k.isEmpty() || !has || !k.equals(key)) return null;
      hits++;
      return new Entry(fingerprint, state);
    }

    /** 새 조회 결과를 파일 키와 함께 기억한다. 키를 만들 수 없는 링크·비정상 파일은 무시한다. */
    public synchronized void put(File file, String fingerprint, int state) {
      String k = cacheKey(file);
      if (k.isEmpty()) return;
      key = k;
      this.fingerprint = fingerprint == null ? "" : fingerprint;
      this.state = state;
      has = true;
      misses++;
    }

    /** 기억한 결과를 버린다(새 대기 APK 저장·PENDING_CLEAR·[파일 지우기] 뒤 호출). */
    public synchronized void clear() {
      key = "";
      fingerprint = "";
      state = 0;
      has = false;
    }

    /** 캐시 키 — 경로·크기·수정 시각. 링크·비정상 파일·크기 0 이하·시각 0이면 빈 문자열(캐시 안 함). */
    static String cacheKey(File file) {
      if (file == null) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = file.length();
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime;
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 대기 APK의 매니페스트 메타데이터 — minSdk·버전 코드·
   * 버전 이름·바이트 크기. 음수·null은 0/""로 정제해 기억한다.
   */
  public static final class PendingMeta {
    public final int minSdk;
    public final long versionCode;
    public final String versionName;
    public final long sizeBytes;

    public PendingMeta(int minSdk, long versionCode, String versionName, long sizeBytes) {
      this.minSdk = Math.max(0, minSdk);
      this.versionCode = Math.max(0L, versionCode);
      this.versionName = versionName == null ? "" : versionName.trim();
      this.sizeBytes = Math.max(0L, sizeBytes);
    }
  }

  /**
   * v0.6.6 (PadFont v1.3.18 · PadCTS v1.3.21 parity): 대기 APK의 매니페스트 메타({@link PendingMeta})를
   * 경로·바이트 크기·수정 시각 키로 기억한다 — 카드 재그리기·진단 보고서·업데이트 안내가 아카이브를
   * PackageManager로 다시 파싱하지 않고 기억한 버전·minSdk·크기를 재사용한다. 심볼릭 링크·디렉터리·
   * 특수 파일은 캐시하지 않고(기억한 값도 지운다), 파일이 바뀌면 바로 미스다. {@link #hits}는 다시 읽지 않고
   * 재사용한 횟수, {@link #misses}는 새로 저장한 횟수다.
   */
  public static final class PendingMetaCache {
    private String key = "";
    private PendingMeta meta;
    /** 아카이브를 다시 읽지 않고 기억한 메타를 재사용한 횟수. */
    public int hits;
    /** 새로 읽은 메타를 저장한 횟수. */
    public int misses;

    /**
     * 파일 키가 그대로인 기억이 있으면 돌려준다. 없으면 null(호출부가 아카이브를 읽어 {@link #put} 한다).
     * 다른 파일이거나 잘못된 경로(null·링크·디렉터리·없는 파일·0바이트)면 기억한 값을 지우고 null.
     */
    public synchronized PendingMeta get(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        meta = null;
        return null;
      }
      if (k.equals(key) && meta != null) {
        hits++;
        return meta;
      }
      if (!k.equals(key)) {
        key = "";
        meta = null;
      }
      return null;
    }

    /** 새 메타를 파일 키와 함께 기억한다. null 값·키를 만들 수 없는 링크·비정상 파일이면 기억을 지운다. */
    public synchronized void put(File file, PendingMeta value) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || value == null) {
        key = "";
        meta = null;
        return;
      }
      misses++;
      key = k;
      meta = value;
    }

    /** 기억한 메타를 버린다(대기 APK 없음·[파일 지우기]·새 다운로드·설치 뒤 호출). */
    public synchronized void clear() {
      key = "";
      meta = null;
    }
  }

  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 대기 APK 아카이브의 설치 호환성 필드 — 서명 캐시·
   * 메타 캐시와 같은 한 번의 {@code PackageManager.getPackageArchiveInfo} 읽기에서 함께 얻는다. 패키지 이름,
   * 정규화한 서명 이력 지문(콤마 결합·소문자·정렬·중복 제거), 버전 코드. 읽지 못한 항목은 "" / 0으로 두며
   * 설치를 막지 않는다({@link InstallCheck}).
   */
  public static final class InstallArchive {
    public final String packageName;
    public final String signers;
    public final long versionCode;

    public InstallArchive(String packageName, String signers, long versionCode) {
      String p = packageName == null ? "" : packageName.trim();
      this.packageName = p.length() > 255 ? p.substring(0, 255) : p;
      this.signers = signers == null ? "" : signers.trim().toLowerCase(Locale.ROOT);
      this.versionCode = Math.max(0L, versionCode);
    }
  }

  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 대기 APK의 설치 호환성 필드({@link InstallArchive})를
   * 경로·바이트 크기·수정 시각 키({@link SignerCache#cacheKey})로 기억한다 — 설치 직전 호환성 검사가 카드가
   * 이미 읽은 아카이브를 다시 {@code getPackageArchiveInfo}로 묻지 않는다. 심볼릭 링크·디렉터리·특수 파일·
   * 0바이트·없는 파일은 캐시하지 않고 기억한 값도 지우며, 파일이 바뀌면 바로 미스다. {@link #hits}는 다시 읽지
   * 않고 재사용한 횟수, {@link #misses}는 새로 저장한 횟수다.
   */
  public static final class InstallArchiveCache {
    private String key = "";
    private InstallArchive value;
    /** 아카이브를 다시 읽지 않고 기억한 설치 필드를 재사용한 횟수. */
    public int hits;
    /** 새로 읽은 설치 필드를 저장한 횟수. */
    public int misses;

    /**
     * 기억한 설치 필드가 이 파일을 그대로 가리키면 참. 다른 파일(경로·크기·수정 시각)과 잘못된 경로(null·링크·
     * 디렉터리·없는 파일·0바이트)는 기억한 값을 지우고 거짓 — 거짓 뒤에는 {@link #value()}로 옛 값이 보이지 않는다.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        value = null;
        return false;
      }
      if (k.equals(key) && value != null) {
        hits++;
        return true;
      }
      key = "";
      value = null;
      return false;
    }

    /** 기억한 설치 필드 — 맞는 파일이 없으면 null. */
    public synchronized InstallArchive value() {
      return value;
    }

    /** 새로 읽은 설치 필드를 이 파일의 키로 기억한다. null 값·링크·비정상 파일이면 기억을 지운다. */
    public synchronized void store(File file, InstallArchive v) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || v == null) {
        key = "";
        value = null;
        return;
      }
      misses++;
      key = k;
      value = v;
    }

    /** 기억한 설치 필드를 버린다(대기 APK 없음·[파일 지우기]·새 다운로드·설치 뒤 호출). */
    public synchronized void clear() {
      key = "";
      value = null;
    }
  }

  private static final Pattern SAFE_APK_NAME = Pattern.compile("PayCal-[0-9A-Za-z._-]+\\.apk");

  /** True for a plain "PayCal-<version>.apk" file name with no path parts (same rule as UpdateProvider). */
  public static boolean isSafeApkName(String name) {
    return name != null && name.length() <= 96 && SAFE_APK_NAME.matcher(name).matches();
  }

  /**
   * v0.1.5: true when {@code f} itself is a symbolic link (checked without following it).
   * {@link java.nio.file.Files#isSymbolicLink} is available from Android API 26 (minSdk 28).
   * File.isFile()/length()/FileInputStream/FileOutputStream all follow a link, so a link planted
   * at cache/updates/PayCal-&lt;v&gt;.apk (or its .part) could otherwise make PayCal read, hash,
   * overwrite or hand to the installer whatever file it points at.
   */
  static boolean isSymlink(File f) {
    if (f == null) return false;
    try {
      return java.nio.file.Files.isSymbolicLink(f.toPath());
    } catch (RuntimeException | Error e) {
      return false;
    }
  }

  /**
   * v0.2.1: 링크를 따라가지 않고 그 자리의 항목이 일반 파일(레귤러)인지. 디렉터리·특수 파일·심볼릭 링크·
   * 없는 파일은 false. `Files.readAttributes(..., NOFOLLOW_LINKS)`는 Android API 26부터라 minSdk 28에서 쓸 수 있다.
   */
  static boolean isRegularNoFollow(File f) {
    if (f == null) return false;
    try {
      return java.nio.file.Files.readAttributes(f.toPath(), java.nio.file.attribute.BasicFileAttributes.class,
          java.nio.file.LinkOption.NOFOLLOW_LINKS).isRegularFile();
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.6.11 (NextStop v0.1.42 · PadFont v1.3.23 · SmoothOS v0.6.5 패리티): 링크를 따라가지 않고(NOFOLLOW)
   * 일반 파일의 바이트 크기를 읽는다. 심볼릭 링크·디렉터리·특수 파일·없는 파일·읽기 실패는 0.
   * {@link UpdateStorage}가 오래된 .idsig/.part 잔존 용량을 셀 때 링크 대상을 재지 않도록 쓴다.
   */
  public static long regularFileSizeNoFollow(File f) {
    try {
      if (f == null || isSymlink(f) || !isRegularNoFollow(f)) return 0L;
      Object size = java.nio.file.Files.getAttribute(f.toPath(), "size",
          java.nio.file.LinkOption.NOFOLLOW_LINKS);
      return size instanceof Number ? Math.max(0L, ((Number) size).longValue()) : 0L;
    } catch (java.io.IOException | RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v0.1.5: cheap structural check of a cached APK file on disk (no full read): it must not be a
   * symbolic link, and its size, ZIP local-header signature and end-of-central-directory record
   * (in the last 22 + 65,535 bytes) must be consistent. Returns false for missing files,
   * directories, links, empty files and truncated/corrupt archives, so a 0-byte or half-written
   * file left under a pending name is never offered to the system installer.
   *
   * <p>v0.2.2: isSymlink/isFile 확인 뒤 RandomAccessFile(경로를 다시 열어 링크를 따라감)로 읽던
   * TOCTOU를 없앴다. 이제 {@link #isRegularNoFollow}로 일반 파일인지 본 뒤
   * {@code FileChannel.open(…, READ, LinkOption.NOFOLLOW_LINKS)}로 <b>한 번만</b> 열고(O_NOFOLLOW —
   * 여는 순간 링크면 IOException), 연 직후에도 그 자리가 일반 파일인지 다시 확인한 다음,
   * <b>같은 채널</b>에서 위치 지정 읽기({@code ch.read(buf, position)})로 머리 4바이트와 EOCD 꼬리 창을
   * 읽는다. 크기도 경로가 아니라 연 채널의 {@code ch.size()}로 잰다.
   */
  public static boolean apkFileIntact(File file) {
    if (file == null || isSymlink(file) || !file.isFile() || !isRegularNoFollow(file)) return false;
    java.nio.channels.FileChannel ch = null;
    try {
      // v0.2.2: 경로를 다시 여는 RandomAccessFile 대신 NOFOLLOW_LINKS로 한 번에 연다(여는 순간 링크면 실패).
      ch = java.nio.channels.FileChannel.open(file.toPath(),
          java.nio.file.StandardOpenOption.READ, java.nio.file.LinkOption.NOFOLLOW_LINKS);
      // 연 직후 그 자리가 여전히 일반 파일인지 다시 본다(디렉터리·특수 파일은 FileChannel.open이 성공할 수 있다).
      if (!isRegularNoFollow(file)) return false;
      long length = ch.size();
      if (length < 22L || length > MAX_APK_BYTES) return false;
      java.nio.ByteBuffer head = java.nio.ByteBuffer.allocate(4);
      if (readAt(ch, head, 0L) != 4) return false;
      byte[] h = head.array();
      boolean startZip =
          h[0] == 'P'
              && h[1] == 'K'
              && ((h[2] == 3 && h[3] == 4) || (h[2] == 5 && h[3] == 6));
      if (!startZip) return false;
      int tailLen = (int) Math.min(length, 22L + 0xFFFFL);
      java.nio.ByteBuffer tailBuf = java.nio.ByteBuffer.allocate(tailLen);
      if (readAt(ch, tailBuf, length - tailLen) != tailLen) return false;
      byte[] tail = tailBuf.array();
      long base = length - tailLen;
      for (int i = tailLen - 22; i >= 0; i--) {
        if (tail[i] == 'P' && tail[i + 1] == 'K' && tail[i + 2] == 5 && tail[i + 3] == 6) {
          if (validEocdAt(tail, i, base, length)) return true;
        }
      }
      return false;
    } catch (IOException | RuntimeException e) {
      return false;
    } finally {
      if (ch != null) {
        try {
          ch.close();
        } catch (IOException ignored) {
        }
      }
    }
  }

  /**
   * v0.2.2: 연 채널의 {@code position}에서 {@code buf}가 찰 때까지 위치 지정 읽기(seek 없음).
   * 다 읽기 전에 EOF(또는 64번 넘게 0바이트)면 읽은 바이트 수를 돌려준다.
   */
  private static int readAt(java.nio.channels.FileChannel ch, java.nio.ByteBuffer buf, long position)
      throws IOException {
    int total = 0;
    int zeroReads = 0;
    while (buf.hasRemaining()) {
      int n = ch.read(buf, position + total);
      if (n < 0) break;
      if (n == 0) {
        if (++zeroReads > 64) break;
        continue;
      }
      zeroReads = 0;
      total += n;
    }
    return total;
  }

  /** EOCD check for a window starting at absolute offset {@code base} of a {@code total}-byte file. */
  private static boolean validEocdAt(byte[] b, int pos, long base, long total) {
    if (pos < 0 || pos + 22 > b.length) return false;
    int disk = le16(b, pos + 4);
    int cdDisk = le16(b, pos + 6);
    int entriesDisk = le16(b, pos + 8);
    int entries = le16(b, pos + 10);
    long cdSize = le32(b, pos + 12);
    long cdOffset = le32(b, pos + 16);
    int commentLen = le16(b, pos + 20);
    if (disk != 0 || cdDisk != 0) return false;
    if (entriesDisk != entries) return false;
    long absPos = base + pos;
    if (absPos + 22L + commentLen != total) return false;
    if (cdOffset + cdSize > absPos) return false;
    return true;
  }

  private static int le16(byte[] b, int pos) {
    return (b[pos] & 0xff) | ((b[pos + 1] & 0xff) << 8);
  }

  private static long le32(byte[] b, int pos) {
    return (b[pos] & 0xffL)
        | ((b[pos + 1] & 0xffL) << 8)
        | ((b[pos + 2] & 0xffL) << 16)
        | ((b[pos + 3] & 0xffL) << 24);
  }

  /**
   * Writes SHA-256-verified update bytes into {@code dir} atomically (v1.1.4).
   *
   * <p>The bytes go to {@code <name>.part} first and are renamed over the destination only once
   * the write and fsync finished, so the replacement is a single same-filesystem rename. Older
   * {@code PayCal-*.apk} files and stale {@code *.part} files are removed only <em>after</em> the
   * new APK is in place: a failed write (storage full, I/O error) leaves the previously verified
   * pending APK untouched and removes only the new partial file, instead of first deleting the
   * old APK and then failing. UpdateCenter used to delete old downloads before writing, so a
   * failed write lost the pending APK the install screen was about to use.
   */
  /** Opener of the {@code .part} file; the desktop tests inject a stream that fails unchecked. */
  interface StreamOpener {
    FileOutputStream open(File f) throws IOException;
  }

  public static File storeVerifiedApk(File dir, String fileName, byte[] bytes) throws IOException {
    return storeVerifiedApk(
        dir,
        fileName,
        bytes,
        new StreamOpener() {
          @Override
          public FileOutputStream open(File f) throws IOException {
            return new FileOutputStream(f);
          }
        });
  }

  static File storeVerifiedApk(File dir, String fileName, byte[] bytes, StreamOpener opener)
      throws IOException {
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (bytes == null || bytes.length == 0) throw new IOException("empty update");
    if (isSymlink(dir)) throw new IOException("unsafe cache dir");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    File tmp = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // v0.1.5: never open/write through a symbolic link planted at the .part path (it would
    // truncate the link's target outside the update directory). Remove the link itself first.
    // v0.2.1: 남아 있던 일반 .part(중단된 저장의 찌꺼기·다른 파일과 하드 링크된 .part)도 먼저 지우고 새 파일로
    // 만든다 — 예전에는 그 자리에서 O_TRUNC로 열어, 하드 링크라면 그 파일 내용까지 잘렸다. 지울 수 없는
    // 항목(디렉터리 등)이 남으면 거절한다.
    try {
      if (tmp.exists() || isSymlink(tmp)) java.nio.file.Files.delete(tmp.toPath());
      if (tmp.exists() || isSymlink(tmp)) throw new IOException("unsafe part file");
    } catch (IOException e) {
      throw new IOException("unsafe part file");
    } catch (RuntimeException e) {
      throw new IOException("unsafe part file");
    }
    if (isSymlink(dest)) {
      // The rename below replaces the link itself, never its target, but make sure a dangling
      // link cannot linger when the fallback path runs.
      if (!dest.delete() && isSymlink(dest)) throw new IOException("unsafe dest file");
    }
    try {
      try (FileOutputStream out = opener.open(tmp)) {
        // v0.2.1: 열기 직전에 링크·비일반 파일로 바뀌었으면 쓰기 전에 거절한다(TOCTOU).
        if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException("unsafe part file");
        out.write(bytes);
        out.getFD().sync();
      }
    } catch (IOException e) {
      //noinspection ResultOfMethodCallIgnored
      tmp.delete();
      throw e;
    } catch (RuntimeException | Error e) {
      // v1.1.6: an unchecked failure while writing/syncing/closing (e.g. an OOM or a ROM storage
      // wrapper throwing RuntimeException) also leaves no partial file behind.
      //noinspection ResultOfMethodCallIgnored
      tmp.delete();
      throw e;
    }
    if (!tmp.renameTo(dest)) {
      // rename(2) replaces dest atomically on Android; fall back only if the rename refused.
      if (dest.exists() && !dest.delete()) {
        //noinspection ResultOfMethodCallIgnored
        tmp.delete();
        throw new IOException("old file");
      }
      if (!tmp.renameTo(dest)) {
        //noinspection ResultOfMethodCallIgnored
        tmp.delete();
        throw new IOException("rename failed");
      }
    }
    cleanupStaleApks(dir, fileName);
    return dest;
  }

  /**
   * v0.0.8: {@code cache/updates} 같은 업데이트 폴더에서 지금 쓰는 APK 하나만 남기고 오래된 것을 정리한다.
   *
   * <ul>
   *   <li>{@code keepName}(지금 대기 중인 검증된 APK)이 아니면 지우는 대상: 다른 {@code PayCal-*.apk},
   *       중단된 쓰기 조각 {@code *.part}, 남은 {@code *.apk.sha256}.</li>
   *   <li>{@code keepName}이 null이거나 안전한 이름이 아니면 {@code PayCal-*.apk}를 모두 지운다.</li>
   *   <li>진짜 디렉터리·특수 파일은 건드리지 않는다. v0.1.5: 심볼릭 링크는 링크 자체만(대상은 따라가지 않고)
   *       이름으로 판정해 우리 이름이면 지운다 — 끊어진 링크도 정리되며, keepName 자리의 링크는 남기지
   *       않는다. 다운로드 중일 때는 호출부가 쉬게 지킨다.</li>
   *   <li>v0.1.6: 고아 {@code .part}는 마지막 수정 뒤 {@link #PART_STALE_MS}(6시간)를 넘은 것만 지운다.
   *       최근 .part는 진행 중인 다운로드 조각으로 보고 보존한다.</li>
   *   <li>v0.1.9: {@code dir} 자체가 심볼릭 링크면 링크를 따라가지 않고 아무것도 지우지 않는다(0).</li>
   * </ul>
   *
   * @return 지운 파일 수
   */
  public static int cleanupStaleApks(File dir, String keepName) {
    return cleanupStaleApks(dir, keepName, System.currentTimeMillis());
  }

  /**
   * v0.1.6: {@link #cleanupStaleApks(File, String)}에 기준 시각을 넘기는 본체. 고아 {@code .part}는
   * 마지막 수정 뒤 {@link #PART_STALE_MS}(6시간)를 <b>넘은</b> 것만 지우고 최근 .part는 진행 중인 다운로드
   * 조각으로 보고 보존한다(정확히 6시간은 보존, 1ms라도 넘으면 정리). 심볼릭 링크는 시각과 무관하게
   * 링크 자체만 지운다.
   */
  public static int cleanupStaleApks(File dir, String keepName, long nowMs) {
    if (dir == null) return 0;
    // v0.1.9: 링크된 updates 디렉터리는 따라가지 않는다 — 심볼릭 링크 너머의 PayCal-* 파일을 지우지 않게.
    if (isSymlink(dir)) return 0;
    try {
      if (!dir.isDirectory()) return 0;
    } catch (SecurityException e) {
      return 0;
    }
    String keep = keepName != null && isSafeApkName(keepName) ? keepName : null;
    File[] files;
    try {
      files = dir.listFiles();
    } catch (SecurityException e) {
      return 0;
    }
    if (files == null) return 0;
    int removed = 0;
    for (File f : files) {
      if (f == null) continue;
      String n = f.getName();
      // v0.1.0: 우리 파일(PayCal- 접두)만 지운다. 예전에는 *.part·*.apk.sha256이면 다른 앱 파일까지
      // 지워 cache/updates를 함께 쓰는 다른 앱의 받다 만 파일을 없앨 수 있었다.
      boolean stalePart = n.startsWith(APK_PREFIX) && n.endsWith(".part");
      boolean staleApk = n.startsWith(APK_PREFIX) && n.endsWith(APK_SUFFIX);
      boolean staleSha = n.startsWith(APK_PREFIX) && n.endsWith(SHA_SUFFIX);
      if (!stalePart && !staleApk && !staleSha) continue;
      try {
        // v0.1.5: 심볼릭 링크는 링크 자체만 이름으로 판정해 지운다(File.delete는 대상을 따라가지 않음).
        // 예전에는 링크를 건너뛰어 PayCal-*.apk.part 링크가 남았고, 뒤이은 storeVerifiedApk가 그 링크를
        // 따라가 대상 파일을 덮어쓸 수 있었다. 끊어진 링크도 정리된다. 진짜 디렉터리·특수 파일은 남긴다.
        boolean link = java.nio.file.Files.isSymbolicLink(f.toPath());
        if (!link && !f.isFile()) continue;
        if (keep != null && n.equals(keep) && !link) continue; // 대기 APK는 남기되, 같은 이름의 링크는 남기지 않는다
        // v0.1.6: .part는 최근 6시간 동안은 보존한다(진행 중인 다운로드 조각일 수 있음).
        // 6시간을 넘긴 고아 .part와 .apk·.apk.sha256, 링크는 나이와 무관하게 정리한다.
        if (stalePart && !link) {
          long modified;
          try {
            modified = f.lastModified();
          } catch (SecurityException e) {
            continue;
          }
          if (nowMs - modified <= PART_STALE_MS) continue;
        }
        if (f.delete()) removed++;
      } catch (SecurityException | java.nio.file.InvalidPathException ignored) {
      }
    }
    return removed;
  }

  // ---------------------------------------------------------------- update provider projection

  /** Column names of {@link android.provider.OpenableColumns} used by UpdateProvider.query(). */
  public static final String COLUMN_DISPLAY_NAME = "_display_name";

  public static final String COLUMN_SIZE = "_size";

  /**
   * Sanitizes the projection a ContentResolver caller passed to UpdateProvider.query()
   * (v1.1.5). Unknown columns (for example {@code _data}) are kept so the caller sees the column
   * with a null value, but a null or blank column name is dropped: MatrixCursor would otherwise
   * be built with a null column name, which crashes callers that scan the cursor with
   * columnName.equals(...) and can break the window bridge when the cursor crosses a process.
   *
   * <p>A null projection (all columns) or one with no usable name falls back to
   * [_display_name, _size], the same two columns AndroidX FileProvider reports. The returned
   * array is always a fresh copy.
   */
  public static String[] sanitizeProjection(String[] projection) {
    String[] defaults = {COLUMN_DISPLAY_NAME, COLUMN_SIZE};
    if (projection == null) return defaults;
    String[] out = new String[projection.length];
    int n = 0;
    for (String col : projection) {
      if (isBlankColumn(col)) continue;
      out[n++] = col;
    }
    if (n == 0) return defaults;
    return n == out.length ? out : java.util.Arrays.copyOf(out, n);
  }

  /**
   * v0.3.0: MatrixCursor의 열 이름으로 쓸 수 없는 값 — null·빈 문자열뿐 아니라 ASCII 공백(" ")과
   * String.trim()이 지우지 못하는 비ASCII 공백(NBSP U+00A0 · 전각 공백 U+3000), BOM(U+FEFF),
   * 너비 0 문자(U+200B–U+200D · U+2060)만 있는 이름도 빈 열 이름으로 본다.
   */
  public static boolean isBlankColumn(String col) {
    if (col == null) return true;
    for (int i = 0; i < col.length(); i++) {
      char c = col.charAt(i);
      if (c == '\uFEFF' || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\u2060') continue;
      if (Character.isWhitespace(c) || Character.isSpaceChar(c)) continue;
      return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- release notes summary

  /**
   * v0.2.9: 마크다운 수평선(--- / *** / ___ / - - -) 줄인지. 공백을 뺀 글자가 같은 기호 3개 이상의 반복이면 참.
   */
  static boolean isMarkdownRule(String line) {
    if (line == null) return false;
    StringBuilder sig = new StringBuilder();
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (c == ' ' || c == '\t') continue;
      sig.append(c);
    }
    if (sig.length() < 3) return false;
    char ch = sig.charAt(0);
    if (ch != '-' && ch != '*' && ch != '_') return false;
    for (int i = 1; i < sig.length(); i++) if (sig.charAt(i) != ch) return false;
    return true;
  }

  /**
   * v0.2.9: 마크다운 표 구분줄(| --- | :---: | ---: |, --- | ---)인지.
   * '|'·'-'·':'·공백만으로 되어 있고 '-'가 하나 이상 있어야 한다. 글자가 섞인 표 데이터 줄은 거짓.
   */
  static boolean isTableSeparator(String line) {
    if (line == null) return false;
    boolean pipe = false;
    int dashes = 0;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (c == '|') pipe = true;
      else if (c == '-') dashes++;
      else if (c == ':' || c == ' ' || c == '\t') continue;
      else return false;
    }
    if (dashes == 0) return false;
    return pipe || dashes >= 3;
  }

  /**
   * Turns the markdown release body into a short plain-text summary for the update dialog:
   * markdown markers are removed, blank lines collapsed, and the text cut at {@code maxChars}.
   *
   * <p>v0.2.9: 표 구분줄({@code |---|---|})과 수평선({@code ---})은 글자만 남아 팝업을 어지럽히므로
   * 줄째 버린다. 인용(&gt;) 기호를 덜고, 인라인 링크 {@code [글자](주소)}는 글자만 남긴다.
   */
  /**
   * v0.4.9: 줄 앞의 마커({@code >} 또는 {@code #})와 그 사이 공백을 한 번의 스캔으로 걷어 낸다.
   * 예전 {@code while (line.startsWith("#")) line = line.substring(1).trim();}와 같은 결과를 내되
   * 선형 시간(O(n))이다.
   */
  static String stripLeadingMarker(String line, char marker) {
    if (line == null || line.isEmpty()) return "";
    int i = 0;
    int n = line.length();
    while (i < n) {
      char c = line.charAt(i);
      if (c == marker || c == ' ' || c == '\t') {
        i++;
        continue;
      }
      break;
    }
    return i == 0 ? line : line.substring(i).trim();
  }

  public static String summarizeBody(String body, int maxChars) {
    if (body == null) return "";
    StringBuilder sb = new StringBuilder();
    String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    for (String rawLine : lines) {
      // v0.4.5 (PadCTS v1.2.8 교차 패치): 릴리스 노트는 원격 글자다 — ANSI/VT 이스케이프, C0/C1 제어
      // 문자, 양방향/제로폭 FORMAT 문자, U+2028/U+2029 줄 구분자를 먼저 걷어 낸 뒤 마크다운을 정리한다.
      String line = cleanText(rawLine).trim(); // cleanText는 제어·FORMAT 문자만 걷어내고 서로게이트는 그대로 둔다
      if (line.isEmpty()) continue;
      if (isMarkdownRule(line) || isTableSeparator(line)) continue;
      // v0.4.9 (PadCTS v1.3.4·SmoothOS v0.4.3 교차 패치): 인용 '>'와 제목 '#' 걷어내기를 한 번의
      // 인덱스 스캔으로 바꿨다 — 반복 substring(1).trim()은 '#'·'>' 수십만 개의 적대적 릴리스 노트에서
      // O(n²)로 UI 스레드를 붙잡았다(업데이트 카드·체인지로그 다이얼로그가 그 글을 그린다).
      line = stripLeadingMarker(line, '>');
      if (line.isEmpty()) continue;
      line = stripLeadingMarker(line, '#');
      if (line.startsWith("- ") || line.startsWith("* ")) line = "• " + line.substring(2).trim();
      line = line.replaceAll("\\[([^\\]\\n]+)\\]\\([^)\\n]*\\)", "$1");
      line = line.replace("**", "").replace("`", "").replace("__", "");
      // v0.2.8: 마크다운 표 정렬용으로 늘어진 공백을 한 칸으로 줄여 팝업에서 줄이 과하게 길어지지 않게 한다.
      line = line.replaceAll("[ \\t]{2,}", " ").trim();
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(line);
      if (maxChars > 0 && sb.length() >= maxChars) break;
    }
    // v0.3.0: 짝 없는 서로게이트(잘린 \\uD83D 이스케이프 등)를 먼저 버려 팝업에 깨진 글자가 남지 않게 한다.
    String out = Json.stripLoneSurrogates(sb.toString());
    if (maxChars > 0 && out.length() > maxChars) {
      // v0.2.8: 글자를 자르는 자리가 이모지(서로게이트 쌍)의 반쪽이면 한 글자 덜어 깨진 글자를 만들지 않는다.
      int cut = Math.max(0, maxChars - 1);
      if (cut > 0 && Character.isHighSurrogate(out.charAt(cut - 1))) cut--;
      out = out.substring(0, cut).trim() + "…";
    }
    return out;
  }

  /**
   * v0.4.6 (PadCTS v1.3.0·NextStop v0.1.22 교차 패치): 업데이트 카드용 한 줄 릴리스 노트 요약.
   * {@link #summarizeBody}로 정제한 줄들을 {@code " · "}로 이어 한 줄로 만들고 {@code maxChars}자로
   * 자른다(서로게이트 안전, {@code …} 중복 없음). 비었으면 빈 문자열.
   */
  public static String summarizeLine(String body, int maxChars) {
    String s = summarizeBody(body, maxChars);
    if (s.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (String raw : s.split("\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(line);
    }
    String out = sb.toString();
    if (maxChars > 0 && out.length() > maxChars) {
      int end = Math.max(0, maxChars - 1);
      if (end > 0 && Character.isHighSurrogate(out.charAt(end - 1))) end--;
      out = out.substring(0, end).trim();
      if (!out.endsWith("\u2026")) out = out + "\u2026";
    }
    return out;
  }

  // ---------------------------------------------------------------- v0.4.8 release notes collapsible

  /** v0.4.8: 업데이트 카드에 접어서 보여 주는 릴리스 노트 한 줄 요약 길이(글자) — PayCal 카드 요약과 같은 값. */
  public static final int NOTES_SUMMARY_CHARS = 140;
  /** v0.4.8: 펼친 릴리스 노트의 안전 상한(글자, 서로게이트 안전). */
  public static final int NOTES_FULL_MAX_CHARS = 4000;
  /** v0.4.8: 펼친 릴리스 노트의 최대 줄 수. */
  public static final int NOTES_FULL_MAX_LINES = 200;

  /**
   * v0.4.8 (PadCTS v1.3.2 교차 패치): 정제한 릴리스 노트가 한 줄 요약({@link #NOTES_SUMMARY_CHARS})보다
   * 길면 참 — 카드에 [더 보기]/[접기] 토글을 붙인다. 짧은 노트에는 토글이 붙지 않는다.
   */
  public static boolean notesCollapsible(String body) {
    String full = notesFull(body);
    return !full.isEmpty() && full.length() > NOTES_SUMMARY_CHARS;
  }

  /**
   * v0.4.8 (PadCTS v1.3.2 교차 패치): 카드에서 펼쳐 보여 줄 릴리스 노트 전문 — 대화상자와 같은
   * 마크다운 정리 글을 {@link #NOTES_FULL_MAX_CHARS}자·{@link #NOTES_FULL_MAX_LINES}줄 안으로
   * 자른다(자르면 서로게이트를 깨지 않고 {@code …}). 비었으면 빈 문자열.
   */
  public static String notesFull(String body) {
    if (body == null) return "";
    String full = summarizeBody(body, NOTES_FULL_MAX_CHARS);
    if (full.isEmpty()) return "";
    String[] lines = full.split("\n", -1);
    if (lines.length <= NOTES_FULL_MAX_LINES) return full;
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < NOTES_FULL_MAX_LINES; i++) {
      if (i > 0) sb.append('\n');
      sb.append(lines[i]);
    }
    String out = sb.toString();
    if (out.length() > NOTES_FULL_MAX_CHARS - 1) out = out.substring(0, NOTES_FULL_MAX_CHARS - 1);
    if (out.length() > 0 && Character.isHighSurrogate(out.charAt(out.length() - 1))) {
      out = out.substring(0, out.length() - 1);
    }
    out = out.trim();
    if (!out.endsWith("\u2026")) out = out + "\u2026";
    return out.length() > NOTES_FULL_MAX_CHARS ? out.substring(0, NOTES_FULL_MAX_CHARS) : out;
  }

  /**
   * v0.4.6: 십진수 용량 표기 — {@code KB}/{@code MB}/{@code GB}/{@code TB}만 쓴다(1,000 B = 1 KB,
   * 1,000,000 B = 1 MB). 음수는 빈 문자열. 이진 단위(KiB/MiB/GiB)는 내지 않는다.
   */
  public static String formatBytes(long bytes) {
    if (bytes < 0L) return "";
    if (bytes < 1000L) return bytes + " B";
    // v0.4.7 (PadCTS v1.3.1 교차 패치): 반올림해서 1000.00이 되는 경계는 다음 단위로 올린다 —
    // 999,999 B가 "1000.00 KB"로 찍히던 것을 "1.00 MB"로 고친다. 십진 단위만 쓰고 KiB/MiB/GiB는 내지 않는다.
    double v = bytes / 1000.0;
    String[] units = {"KB", "MB", "GB", "TB"};
    int u = 0;
    while (u < units.length - 1 && Math.round(v * 100.0) >= 100000L) {
      v /= 1000.0;
      u++;
    }
    return String.format(Locale.ROOT, "%.2f %s", v, units[u]);
  }

  // ---------------------------------------------------------------- v0.4.7 update card helpers

  /** 서명 비교 상태 — {@code UpdateCenter.SIGNER_*}와 같은 값. */
  public static final int SIGNER_UNKNOWN = 0, SIGNER_MATCH = 1, SIGNER_MISMATCH = 2;

  /**
   * v0.4.7 (PadCTS v1.2.9 교차 패치): 설치 요약에 쓰는 짧은 SHA-256 — 앞 12자 + {@code …}.
   * 16자 이하면 다듬은 그대로, null이면 빈 문자열.
   */
  public static String shortSha(String sha) {
    if (sha == null) return "";
    String s = sha.trim();
    if (s.length() <= 16) return s;
    return s.substring(0, 12) + "\u2026";
  }

  /** v0.4.7: 대기 APK 설치 요약의 서명 부분 문구. */
  public static String signerSummaryText(int signerState) {
    if (signerState == SIGNER_MATCH) return "서명 일치";
    if (signerState == SIGNER_MISMATCH) return "서명 불일치";
    return "서명 확인 불가";
  }

  /**
   * v0.4.8 (PadCTS v1.3.2 교차 패치): 서명 인증서 지문 짧은 요약 — 64자 hex SHA-256의 앞 8자,
   * {@code …}, 뒤 6자(예: {@code ace365e5…a06470}). 64자 hex가 아니면 빈 문자열.
   */
  public static String shortFingerprint(String sha256) {
    if (!isSha256Hex(sha256)) return "";
    String s = sha256.toLowerCase(Locale.ROOT);
    return s.substring(0, 8) + "\u2026" + s.substring(s.length() - 6);
  }

  /**
   * v0.4.7 (PadCTS v1.2.9·v1.3.1 교차 패치): 업데이트 카드가 여는 릴리스 페이지. 확인된
   * {@code html_url}이 이 저장소의 https 릴리스 페이지 검증을 통과하면 그 주소, 아니면 고정
   * 최신 릴리스 주소. https·이 저장소 밖 주소는 절대 돌려주지 않는다.
   */
  public static String releasePageUrl(String checkedHtmlUrl) {
    if (checkedHtmlUrl != null && isAllowedReleasePageUrl(checkedHtmlUrl)) return checkedHtmlUrl;
    return RELEASES_LATEST;
  }

  /**
   * v0.4.7: 릴리스 페이지 버튼이 열어도 되는 주소 — 이 저장소의 https github.com
   * {@code /WaraGe/PayCal/releases/...} 경로만(API 주소·다른 저장소·dot segment·공백/제어/FORMAT 글자 거절).
   */
  public static boolean isAllowedReleasePageUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!isSafeWebUrl(u)) return false;
    if (!u.startsWith("https://github.com/" + REPO + "/releases/")) return false;
    return isAllowedCheckUrl(u);
  }

  /**
   * v0.4.7 (PadCTS v1.3.1 교차 패치): 점으로 구분한 숫자 버전 태그인지 — 앞의 선택적 v/V,
   * 숫자 핵심 부분(각 1~6자리), 선택적 {@code -pre} 접미사(영문·숫자·.·-·+). "..", "evil", 빈 문자열은 거절.
   */
  public static boolean isValidVersion(String version) {
    if (version == null) return false;
    String t = normalizeVersion(version);
    if (t.isEmpty() || t.length() > 40) return false;
    String core = t;
    int dash = t.indexOf('-');
    if (dash >= 0) {
      core = t.substring(0, dash);
      String pre = t.substring(dash + 1);
      if (pre.isEmpty()) return false;
      for (int i = 0; i < pre.length(); i++) {
        char ch = pre.charAt(i);
        boolean ok =
            (ch >= '0' && ch <= '9')
                || (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || ch == '.'
                || ch == '-'
                || ch == '+';
        if (!ok) return false;
      }
    }
    if (core.isEmpty()) return false;
    String[] parts = core.split("\\.", -1);
    for (String p : parts) {
      if (p.isEmpty() || p.length() > 6) return false;
      for (int i = 0; i < p.length(); i++) {
        char ch = p.charAt(i);
        if (ch < '0' || ch > '9') return false;
      }
    }
    return true;
  }

  /**
   * v0.4.7 (PadCTS v1.3.1 교차 패치): 200 {@code /releases/latest} HTML 본문에서 이 저장소의
   * {@code /WaraGe/PayCal/releases/tag/<태그>} 링크만 읽는다. 다른 저장소의 링크·버전 모양이 아닌
   * 태그는 건너뛰고, 없으면 null. {@code truncatedAtEnd}면 본문 끝에서 잘린 후보는 버린다.
   */
  public static String tagFromLatestPageBody(String body, boolean truncatedAtEnd) {
    if (body == null) return null;
    String marker = "/" + REPO + "/releases/tag/";
    int from = 0;
    while (true) {
      int i = body.indexOf(marker, from);
      if (i < 0) return null;
      int start = i + marker.length();
      int end = start;
      while (end < body.length()) {
        char ch = body.charAt(end);
        boolean ok =
            (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == '.'
                || ch == '_'
                || ch == '-'
                || ch == '+';
        if (!ok) break;
        end++;
      }
      boolean atEnd = end == body.length();
      String t = body.substring(start, end);
      if (!t.isEmpty() && isValidVersion(t) && !(truncatedAtEnd && atEnd)) return t;
      from = i + marker.length();
    }
  }

  /** v0.4.7: 잘림 표시 없는 {@link #tagFromLatestPageBody(String, boolean)}. */
  public static String tagFromLatestPageBody(String body) {
    return tagFromLatestPageBody(body, false);
  }

  // ---------------------------------------------------------------- network

  /**
   * Fetches and parses the latest published GitHub release (8 s timeout). Never throws.
   *
   * <p>v1.1.2 — when the REST API fails (HTTP 403 rate-limit on a shared carrier IP, 5xx,
   * timeout), falls back to the plain github.com {@code /releases/latest} redirect to read the
   * tag and builds the download URLs from the {@code PayCal-<version>.apk} naming rule (parity
   * with PadFont v1.1.1).
   */
  public static CheckResult fetchLatest() {
    // v0.4.7: 운영 확인은 이 저장소의 GitHub API/웹 경로만 허용한다(isAllowedCheckUrl). loopback 허용은 테스트 이음새에만 둔다.
    // v0.5.4 (SmoothOS v0.4.8 교차 패치): 3인자 fetchLatestFromUrls가 호출 시점에 16초 예산(UpdateCheck.deadline)을 세운다.
    return fetchLatestFromUrls(API_LATEST, RELEASES_LATEST, AppUpdater::isAllowedCheckUrl);
  }

  /** Test seam for {@link #fetchLatest()}: the API URL and web redirect URL are injectable. */
  static CheckResult fetchLatestFromUrls(final String apiUrl, final String webLatestUrl) {
    return fetchLatestFromUrls(apiUrl, webLatestUrl, AppUpdater::isAllowedTestCheckUrl);
  }

  /**
   * v0.4.7 (PadCTS v1.3.1 교차 패치): 테스트 서버(loopback)만 추가로 허용하는 확인 URL 정책 —
   * 이 저장소의 GitHub 경로이거나 로컬 테스트 서버(http/https loopback)일 때만 참. 운영은 isAllowedCheckUrl만 쓴다.
   */
  static boolean isAllowedTestCheckUrl(String url) {
    if (isAllowedCheckUrl(url)) return true;
    if (url == null) return false;
    try {
      URL u = new URL(url);
      return isLoopbackHost(u.getHost()) && isAllowedUpdateUrl(u);
    } catch (Exception e) {
      return false;
    }
  }

  /** Test seam that also injects the API-hop URL policy (production passes isAllowedCheckUrl). */
  static CheckResult fetchLatestFromUrls(
      final String apiUrl, final String webLatestUrl, final java.util.function.Predicate<String> apiAllowed) {
    return fetchLatestFromUrls(apiUrl, webLatestUrl, apiAllowed, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v0.5.4 (SmoothOS v0.4.8 교차 패치): 마감 시각({@code deadlineNanos}, System.nanoTime 기준) 하나로 API 시도와
   * 웹 폴백을 합친 확인 전체 시간을 {@link UpdateCheck#TOTAL_MS}(16초) 안으로 묶는다. API 경로가 예산을 다 썼으면
   * 웹 폴백의 첫 홉은 연결을 열기 전에 timeout으로 멈춘다 — 예전에는 폴백까지 최악 약 80초까지 걸릴 수 있었다.
   */
  static CheckResult fetchLatestFromUrls(
      final String apiUrl,
      final String webLatestUrl,
      final java.util.function.Predicate<String> apiAllowed,
      final long deadlineNanos) {
    CheckResult api = fetchLatestApi(apiUrl, apiAllowed, deadlineNanos);
    if (api.ok && api.release != null && !api.release.version.isEmpty() && api.release.isStable()) return api;
    String apiError = api.error == null || api.error.isEmpty() ? "API failed" : api.error;
    try {
      String tag = fetchLatestTag(webLatestUrl, deadlineNanos);
      ReleaseInfo rel = fallbackRelease(tag);
      if (rel == null) throw new IOException("bad release tag");
      return CheckResult.ok(rel);
    } catch (Exception e) {
      String fallbackError = e.getMessage();
      if (fallbackError == null || fallbackError.isEmpty()) {
        fallbackError = e.getClass().getSimpleName();
      }
      return CheckResult.error(apiError + " / " + fallbackError);
    }
  }

  /** v0.5.4: 새 마감 시각으로 API 확인을 시작한다(테스트 이음새는 아래의 마감 인자 오버로드를 직접 부른다). */
  static CheckResult fetchLatestApi(String apiUrl, java.util.function.Predicate<String> apiAllowed) {
    return fetchLatestApi(apiUrl, apiAllowed, UpdateCheck.deadline(System.nanoTime()));
  }

  static CheckResult fetchLatestApi(
      String apiUrl, java.util.function.Predicate<String> apiAllowed, long deadlineNanos) {
    HttpURLConnection conn = null;
    try {
      // v0.4.4/v0.4.7: 리다이렉트를 직접 따라가며 첫 URL을 포함한 모든 홉을 isAllowedCheckUrl 정책(이 저장소의
      // https api.github.com/repos/WaraGe/PayCal · github.com/WaraGe/PayCal 경로만)으로 검증한다.
      // 예전에는 HttpURLConnection의 자동 리다이렉트(setInstanceFollowRedirects(true))가 임의의 호스트로
      // 넘어가도 그대로 따라갔고, v0.4.4의 수동 5홉도 호스트만 보고 다른 저장소 경로는 허용했다.
      String target = apiUrl;
      int code = -1;
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        if (apiAllowed == null || !apiAllowed.test(target)) return CheckResult.error("disallowed check url");
        URL u = new URL(target);
        if (!isAllowedUpdateUrl(u)) return CheckResult.error("untrusted host");
        // v0.5.4: 홉마다 남은 예산만큼만 기다린다 — 예산이 없으면 연결 자체를 열지 않는다(hopTimeout 0은 무한 대기라 금지).
        int hopTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
        if (hopTimeout <= 0) return CheckResult.error("timeout");
        conn = (HttpURLConnection) u.openConnection();
        conn.setConnectTimeout(hopTimeout);
        conn.setReadTimeout(hopTimeout);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        conn.setInstanceFollowRedirects(false);
        code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String next = safeRedirectUrl(target, conn.getHeaderField("Location"));
          conn.disconnect();
          conn = null;
          if (next == null) return CheckResult.error("HTTP " + code + " redirect rejected");
          target = next;
          continue;
        }
        break;
      }
      if (code != HttpURLConnection.HTTP_OK) {
        return CheckResult.error("HTTP " + code);
      }
      // v0.5.4: 본문을 읽기 전 남은 예산으로 read 제한 시간을 다시 맞춘다(헤더를 기다리는 동안 예산이 줄었을 수 있다).
      int bodyTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
      if (bodyTimeout <= 0) return CheckResult.error("timeout");
      conn.setReadTimeout(bodyTimeout);
      String body = readText(conn.getInputStream(), deadlineNanos);
      ReleaseInfo info = parseReleaseJson(body);
      if (info == null || info.version.isEmpty()) return CheckResult.error("invalid release JSON");
      // v0.0.6: draft·prerelease 릴리스는 업데이트 안내에 쓰지 않는다(웹 리다이렉트 대체 경로로 넘어간다).
      if (info.draft) return CheckResult.error("draft release");
      if (info.prerelease) return CheckResult.error("prerelease release");
      return CheckResult.ok(info);
    } catch (Exception e) {
      String msg = e.getMessage();
      return CheckResult.error(msg == null ? e.getClass().getSimpleName() : msg);
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  /**
   * Reads the latest release tag from the {@code /releases/latest} redirect without following
   * it. GitHub answers 302 with {@code Location: https://github.com/WaraGe/PayCal/releases/tag/v1.1.2}.
   */
  static String fetchLatestTag(String webLatestUrl) throws IOException {
    return fetchLatestTag(webLatestUrl, UpdateCheck.deadline(System.nanoTime()));
  }

  /** v0.5.4: 마감 시각 안에서만 {@code /releases/latest} 리다이렉트와 200 HTML 본문 읽기를 진행한다. */
  static String fetchLatestTag(String webLatestUrl, long deadlineNanos) throws IOException {
    String target = webLatestUrl;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      URL u = new URL(target);
      if (!isAllowedUpdateUrl(u)) throw new IOException("redirect to untrusted host");
      // v0.5.4: 홉마다 남은 예산으로 connect/read 제한 시간을 줄인다 — 예산이 없으면 연결을 열지 않는다.
      int hopTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
      if (hopTimeout <= 0) throw new IOException("timeout");
      HttpURLConnection c = (HttpURLConnection) u.openConnection();
      try {
        c.setConnectTimeout(hopTimeout);
        c.setReadTimeout(hopTimeout);
        c.setRequestMethod("GET");
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", USER_AGENT);
        int code = c.getResponseCode();
        String location = c.getHeaderField("Location");
        if (location == null) location = c.getHeaderField("location");
        boolean redirect = code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
        if (redirect) {
          if (location == null || location.trim().isEmpty()) throw new IOException("redirect without location");
          String loc = location.trim();
          // 해석한 목적지가 허용 호스트(https GitHub / 로컬 테스트 서버)가 아니면 즉시 거절한다.
          URL next = new URL(u, loc);
          if (!isAllowedUpdateUrl(next)) throw new IOException("redirect to untrusted host");
          if (isAllowedTagLocation(location)) {
            String tag = tagFromReleaseLocation(location);
            if (tag != null) return tag;
          }
          // 태그 주소가 아닌 중간 리다이렉트는 이 저장소 경로의 안전한 주소일 때만 다음 홉으로 따라간다.
          String path = next.getPath() == null ? "" : next.getPath();
          if (!hasSafePath(path) || !path.startsWith("/" + REPO + "/")) {
            throw new IOException("redirect to untrusted tag location");
          }
          target = next.toString();
          continue;
        }
        if (code == HttpURLConnection.HTTP_OK) {
          // Some networks/proxies already resolve the redirect: look for /releases/tag/<tag> in the body.
          // v0.0.4: parse the tag out of HTML markup (quotes, tags) — see tagFromHtml.
          // v0.0.6: readHtmlTag streams the page byte by byte so a tag cut at the read cap or at a
          // read() chunk boundary is never returned half-finished.
          // v0.5.4: 남은 예산으로 read 제한 시간을 다시 맞추고, 읽기 사이에 마감을 확인한다(readHtmlTagWithin).
          int bodyTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
          if (bodyTimeout <= 0) throw new IOException("timeout");
          c.setReadTimeout(bodyTimeout);
          String t = readHtmlTagWithin(c.getInputStream(), MAX_HTML_BYTES, deadlineNanos);
          if (t != null && !hasPrerelease(normalizeVersion(t))) return t;
          throw new IOException(t != null ? "prerelease tag in page" : "latest release tag not found in page");
        }
        throw new IOException("redirect HTTP " + code);
      } finally {
        c.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  /**
   * v0.2.9: 리다이렉트 Location을 현재 URL 기준으로 풀어 http/https 주소만 돌려준다.
   * file:·content:·javascript: 같은 다른 스킴, 빈 주소, 호스트 없는 주소, 해석할 수 없는 값은 null.
   * v0.4.4: 호스트 검증 — 업데이트 확인·다운로드는 https의 GitHub 호스트(github.com · api.github.com ·
   * *.githubusercontent.com)와 로컬 테스트 서버(loopback)만 허용한다. 공개 http(다운그레이드)·임의 호스트는 null.
   * 예전에는 임의의 http/https 호스트로의 리다이렉트를 그대로 따라가 앱 업데이트 APK를 다른 곳에서 받아올 수 있었다.
   */
  static String safeRedirectUrl(String baseUrl, String location) {
    if (baseUrl == null || location == null) return null;
    String loc = location.trim();
    if (loc.isEmpty()) return null;
    try {
      URL base = new URL(baseUrl);
      URL next = new URL(base, loc);
      if (!isAllowedUpdateUrl(next)) return null;
      return next.toString();
    } catch (Exception e) {
      return null;
    }
  }

  /**
   * v0.4.5 (PadCTS GuideLinks.isWebUrl 교차 패치): 브라우저에 넘겨도 되는 https 주소인지.
   * 공백·제어 문자·보이지 않는 FORMAT 문자·백슬래시(브라우저가 '/'로 읽어 다른 호스트가 될 수 있음)를
   * 거부한다.
   */
  public static boolean isSafeWebUrl(String url) {
    if (url == null || !url.startsWith("https://") || url.length() <= "https://".length()) return false;
    for (int i = 0; i < url.length(); i++) {
      char c = url.charAt(i);
      if (c <= 0x20 || c == 0x7f || Character.isWhitespace(c) || Character.isSpaceChar(c)) return false;
      if (c == '\\') return false;
      if (Character.getType(c) == Character.FORMAT) return false;
    }
    return true;
  }

  /** v0.4.5: 업데이트 메타데이터·API 확인용 https GitHub 호스트(api.github.com·github.com)인지. */
  public static boolean isAllowedCheckUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!isSafeWebUrl(u)) return false;
    try {
      URL uu = new URL(u);
      if (!asciiEqualsIgnoreCase(uu.getProtocol(), "https")) return false;
      if (uu.getUserInfo() != null) return false;
      int port = uu.getPort();
      if (port != -1 && port != 443) return false;
      String host = uu.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      String path = uu.getPath();
      // v0.4.7 (PadCTS v1.3.1 교차 패치): 호스트만 보던 것을 이 저장소 경로로 제한한다 —
      // api.github.com은 /repos/WaraGe/PayCal, github.com은 /WaraGe/PayCal 아래만 허용한다.
      // 다른 저장소·dot segment·공백/제어/FORMAT 글자·2048자 초과·양끝 공백은 거절한다.
      if (!hasSafePath(path)) return false;
      if (host.equals("api.github.com")) {
        return path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/");
      }
      if (host.equals("github.com")) {
        return path.equals("/" + REPO) || path.startsWith("/" + REPO + "/");
      }
      return false;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.4.5 (PadCTS Diagnostics.clean 교차 패치): 원격/기기 글자에서 ANSI·VT 이스케이프, C0/C1 제어
   * 문자, 양방향·제로폭 FORMAT 문자, U+2028/U+2029를 걷어 낸다. 탭은 공백 하나로 바꾼다.
   */
  public static String cleanText(String raw) {
    if (raw == null) return "";
    StringBuilder out = new StringBuilder(raw.length());
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c == 0x1b) {
        // ESC [ … final / ESC ] … BEL or ST 시퀀스 건너뜀
        int j = i + 1;
        if (j < raw.length() && raw.charAt(j) == '[') {
          j++;
          while (j < raw.length() && (raw.charAt(j) < 0x40 || raw.charAt(j) > 0x7e)) j++;
          i = j;
          continue;
        }
        if (j < raw.length() && raw.charAt(j) == ']') {
          j++;
          while (j < raw.length() && raw.charAt(j) != 0x07 && raw.charAt(j) != 0x1b) j++;
          if (j < raw.length() && raw.charAt(j) == 0x1b && j + 1 < raw.length() && raw.charAt(j + 1) == '\\') j++;
          i = j;
          continue;
        }
        continue;
      }
      if (c == '\t') { out.append(' '); continue; }
      if (c == 0x2028 || c == 0x2029) { out.append(' '); continue; }
      if (c < 0x20 || (c >= 0x7f && c <= 0x9f)) continue;
      if (Character.getType(c) == Character.FORMAT) continue;
      // 서로게이트는 여기서 건드리지 않는다 — summarizeBody 끝의 Json.stripLoneSurrogates가 기존 규칙대로 버린다.
      out.append(c);
    }
    return out.toString();
  }

  /**
   * v0.4.4: 업데이트 확인·다운로드 URL 허용 호스트 — GitHub가 소유한 호스트(https만).
   * v0.4.9 (PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24 교차 패치): 와일드카드
   * {@code *.githubusercontent.com}을 없애고 GitHub 릴리스 자산을 실제로 내주는 정확한 두 호스트만
   * 허용한다 — raw/user-images/gist 등 다른 용도 호스트는 확인·리다이렉트 정책에서도 배제한다.
   */
  public static boolean isTrustedUpdateHost(String host) {
    if (host == null) return false;
    String h = host.trim().toLowerCase(Locale.ROOT);
    if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
    if (h.isEmpty()) return false;
    return "github.com".equals(h)
        || "api.github.com".equals(h)
        || "codeload.github.com".equals(h)
        || "objects.githubusercontent.com".equals(h)
        || "release-assets.githubusercontent.com".equals(h);
  }

  /** v0.4.4: 로컬 테스트 서버 주소인지(localhost · 127.0.0.0/8 · ::1). 닮은 꼴 도메인(127.0.0.1.evil.example)은 false. */
  public static boolean isLoopbackHost(String host) {
    if (host == null) return false;
    String h = host.trim().toLowerCase(Locale.ROOT);
    if (h.startsWith("[") && h.endsWith("]")) h = h.substring(1, h.length() - 1);
    if ("localhost".equals(h) || "::1".equals(h)) return true;
    if (!h.startsWith("127.")) return false;
    String[] parts = h.split("\\.", -1);
    if (parts.length != 4) return false;
    for (String part : parts) {
      if (part.isEmpty() || part.length() > 3) return false;
      for (int i = 0; i < part.length(); i++) {
        char c = part.charAt(i);
        if (c < '0' || c > '9') return false;
      }
      if (Integer.parseInt(part) > 255) return false;
    }
    return true;
  }

  /** v0.4.4: 업데이트 확인·다운로드에 허용되는 URL인지 — https GitHub 호스트 또는 로컬 테스트 서버(http/https). */
  public static boolean isAllowedUpdateUrl(URL u) {
    if (u == null) return false;
    String raw = u.toString();
    // v0.4.5: 백슬래시·제어 문자·FORMAT 문자 금지, user-info(https://a@b) 금지
    if (hasUnsafeUrlChars(raw)) return false;
    if (u.getUserInfo() != null) return false;
    String p = u.getProtocol() == null ? "" : u.getProtocol().toLowerCase(Locale.ROOT);
    String host = u.getHost();
    if (host == null || host.isEmpty()) return false;
    if (isLoopbackHost(host)) return "http".equals(p) || "https".equals(p);
    int port = u.getPort();
    if (port != -1 && port != 443) return false;
    return "https".equals(p) && isTrustedUpdateHost(host);
  }

  /** v0.4.5: URL 글자 안에 백슬래시·공백·제어 문자·FORMAT 문자가 있는지. */
  static boolean hasUnsafeUrlChars(String url) {
    if (url == null) return true;
    for (int i = 0; i < url.length(); i++) {
      char c = url.charAt(i);
      if (c <= 0x20 || c == 0x7f || c == '\\') return true;
      if (Character.isWhitespace(c) || Character.isSpaceChar(c)) return true;
      if (Character.getType(c) == Character.FORMAT) return true;
    }
    return false;
  }

  /**
   * v0.5.1 (SmoothOS v0.4.5 교차 패치): github.com 릴리스 다운로드 경로의 자산 바인딩 —
   * {@code /WaraGe/PayCal/releases/download/<tag>/<asset>}는 정확히 두 구간이고, 태그는 {@code v<버전>},
   * 자산은 그 버전의 {@code PayCal-<버전>.apk} 또는 {@code PayCal-<버전>.apk.sha256}만 허용한다.
   *
   * <p>예전에는 {@code /WaraGe/PayCal/releases/download/} 접두사만 보았기 때문에 이 저장소 릴리스에
   * 붙은 어떤 파일·다른 태그·하위 경로까지 다운로드 대상으로 열려 있었다. 다른 태그, 다른 자산 이름,
   * 버전 불일치, 추가 경로 구간, 대문자 {@code V}, dot segment({@code ..})은 모두 거절한다.
   */
  public static boolean releaseDownloadPath(String path) {
    final String prefix = "/" + REPO + "/releases/download/";
    if (path == null || !path.startsWith(prefix)) return false;
    final String rest = path.substring(prefix.length());
    final int slash = rest.indexOf('/');
    if (slash <= 0 || slash == rest.length() - 1 || rest.indexOf('/', slash + 1) >= 0) return false;
    final String tag = rest.substring(0, slash);
    final String asset = rest.substring(slash + 1);
    if (!tag.startsWith("v") || tag.length() < 2) return false;
    final String ver = tag.substring(1);
    if (!isValidVersion(ver)) return false;
    final String apk = apkFileName(ver);
    return asset.equals(apk) || asset.equals(apk + ".sha256");
  }

  /**
   * v0.4.8 (PadCTS v1.3.2 교차 패치): URL 글자가 안전한지 — 백슬래시·공백·제어 문자·FORMAT 문자가
   * 없어야 참. null은 거절한다.
   */
  static boolean hasUrlSafeChars(String s) {
    return s != null && !hasUnsafeUrlChars(s);
  }

  /**
   * v0.4.8 (PadCTS v1.3.2·SmoothOS v0.4.2 교차 패치): 업데이트 다운로드(APK·.sha256)와 모든
   * 리다이렉트 홉이 허용되는 주소인지. 예전에는 호스트만 보았지만 이제 확인 URL과 같은 글자·경로
   * 규칙을 적용한다 — {@link #hasUrlSafeChars}, 2,048자 상한, {@link #hasSafePath}(dot segment·%
   * 인코딩·공백 금지) — 그리고 github.com / api.github.com 경로는 이 저장소
   * ({@code /WaraGe/PayCal/releases/download/...}, {@code /repos/WaraGe/PayCal/...})만 허용한다.
   *
   * <p>GitHub가 발급하는 서명된 자산 주소는 정확히 {@code objects.githubusercontent.com} ·
   * {@code release-assets.githubusercontent.com} 두 호스트만 허용하고, 쿼리(만료·서명·jwt)는 그대로
   * 두고 경로만 리터럴로 검사한다(실제 302 Location은 약 945자로 {@link #DOWNLOAD_URL_MAX} 안에 든다).
   * http loopback은 데스크톱 테스트 서버 이음새 전용이다(GitHub 리다이렉트는 loopback을 가리키지 않는다).
   */
  public static boolean isAllowedDownloadUrl(String url) {
    if (url == null) return false;
    String raw = url.trim();
    if (raw.isEmpty() || raw.length() > DOWNLOAD_URL_MAX || !raw.equals(url)) return false;
    if (!hasUrlSafeChars(raw)) return false;
    try {
      URL u = new URL(url);
      if (u.getUserInfo() != null) return false;
      String host = u.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      String path = u.getPath();
      if (!hasSafePath(path)) return false;
      String proto = u.getProtocol() == null ? "" : u.getProtocol().toLowerCase(Locale.ROOT);
      if (isLoopbackHost(host)) return "http".equals(proto) || "https".equals(proto);
      int port = u.getPort();
      if (port != -1 && port != 443) return false;
      if (!"https".equals(proto)) return false;
      if (host.equals("github.com")) {
        // v0.5.1 (SmoothOS v0.4.5 교차 패치): 접두사만 보던 것을 tag/asset 2구간 바인딩으로 좁힌다.
        return releaseDownloadPath(path);
      }
      if (host.equals("api.github.com")) {
        // v0.5.2 교차 패치(SmoothOS v0.4.6·PadRemote v0.1.24·PadCTS v1.3.6·PadFont v1.3.5): 이 저장소의 releases
        // 경로만 다운로드 대상으로 연다 — 예전에는 /repos/WaraGe/PayCal/ 아래이면 issues·contents 같은
        // 다른 API 경로까지 다운로드 URL로 허용했다. (/repos/WaraGe/PayCal 자체·releases 밖 경로 거절)
        return (path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/"))
            && (path.equals("/repos/" + REPO + "/releases")
                || path.startsWith("/repos/" + REPO + "/releases/"));
      }
      // v0.4.9 (PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24 교차 패치): 예전 와일드카드
      // *.githubusercontent.com은 raw/user-images 등 다른 용도의 호스트까지 다운로드 대상으로
      // 열어 두었다 — GitHub 릴리스 자산을 실제로 내주는 이 두 호스트만 정확히 허용한다.
      return host.equals("objects.githubusercontent.com")
          || host.equals("release-assets.githubusercontent.com");
    } catch (Exception e) {
      return false;
    }
  }

  /** v0.3.0: 내려받기 진행 콜백 — 받은 바이트와 전체 바이트(Content-Length를 모르면 0 이하). */
  public interface ProgressListener {
    void onProgress(long bytesRead, long totalBytes);
  }

  /** Downloads a URL into memory (redirects followed, timeout, size cap). Never throws. */
  public static byte[] downloadBytes(String url) {
    return downloadBytes(url, (ProgressListener) null);
  }

  /**
   * v0.3.0: {@code listener}가 있으면 받은 양·전체 크기(Content-Length, 모르면 -1)를 알린다.
   * 콜백은 {@link UpdateProgress#shouldEmit}로 제한해 보내되, 마지막 100%({@code done >= total})는
   * 제한과 상관없이 반드시 한 번 보낸다.
   *
   * <p>v0.4.8: 첫 주소와 모든 리다이렉트 홉을 {@link #isAllowedDownloadUrl(String)} 정책으로 검증한다.
   */
  public static byte[] downloadBytes(String url, ProgressListener listener) {
    return downloadBytes(url, listener, AppUpdater::isAllowedDownloadUrl);
  }

  /**
   * v0.4.8 test seam: {@link #downloadBytes(String)} with an injectable hop policy (the desktop
   * tests run a local HTTP server and permit only their own 127.0.0.1 URLs, so every blocked hop
   * can be observed). The policy is checked for the first URL and for every resolved Location
   * before any connection to that hop is opened; at most {@link #MAX_REDIRECT_HOPS} requests are
   * made (a redirect loop stops after the fifth, with no sixth request).
   */
  static byte[] downloadBytes(String url, java.util.function.Predicate<String> allowed) {
    return downloadBytes(url, null, allowed);
  }

  /** v0.4.8: 진행 콜백과 홉 정책을 함께 받는 다운로드 본체. */
  static byte[] downloadBytes(
      String url, ProgressListener listener, java.util.function.Predicate<String> allowed) {
    HttpURLConnection conn = null;
    try {
      String target = url;
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        // v0.4.8: 첫 주소와 모든 홉을 정책으로 검증한다 — 막힌 홉에는 연결 자체를 열지 않는다.
        if (allowed == null || target == null || !allowed.test(target)) return null;
        URL u = new URL(target);
        conn = (HttpURLConnection) u.openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(DOWNLOAD_TIMEOUT_MS);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          conn.disconnect();
          conn = null;
          // v0.2.9/v0.4.8: 리다이렉트는 http/https만, 원문 Location의 글자부터 검사한 뒤 현재 주소
          // 기준으로 풀어 다음 홉 정책 검사에 맡긴다.
          if (loc == null) return null;
          String rawLoc = loc.trim();
          if (rawLoc.isEmpty() || !hasUrlSafeChars(rawLoc)) return null;
          target = new URL(u, rawLoc).toString();
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) return null;
        InputStream in = conn.getInputStream();
        try {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          byte[] buf = new byte[16 * 1024];
          int n;
          int zeroReads = 0;
          // v0.3.0: 전체 크기(Content-Length)를 알면 퍼센트, 모르면 받은 용량만 알린다.
          long total = -1L;
          try {
            long cl = conn.getContentLengthLong();
            if (cl > 0L) total = cl;
          } catch (RuntimeException ignored) {
          }
          int lastPercent = -1;
          // v0.5.8 감사: 진행 콜백 간격은 벽시계가 아니라 단조 시계(nanoTime)로 잰다 — 다운로드 중
          // 시계를 뒤로 돌려도 since가 음수가 되어 진행률이 멈추지 않는다.
          long lastEmitNanos = 0L;
          boolean finalSent = false;
          while ((n = in.read(buf)) != -1) {
            if (n == 0) {
              if (++zeroReads > 64) return null;
              continue;
            }
            zeroReads = 0;
            out.write(buf, 0, n);
            long done = out.size();
            if (done > MAX_APK_BYTES) return null;
            if (listener != null) {
              long nowNanos = System.nanoTime();
              long since = lastEmitNanos == 0L ? Long.MAX_VALUE : (nowNanos - lastEmitNanos) / 1_000_000L;
              if (UpdateProgress.shouldEmit(done, total, lastPercent, since, UpdateProgress.MIN_INTERVAL_MS)) {
                lastPercent = UpdateProgress.percent(done, total);
                lastEmitNanos = nowNanos;
                if (total > 0 && done >= total) finalSent = true;
                listener.onProgress(done, total);
              }
            }
          }
          // v0.3.0: 마지막 조각이 정확히 전체 크기에 닿았는데 시간 제한으로 건너뛰었을 수 있으니
          // 끝에서 한 번 더 확인해 100% 콜백을 절대 놓치지 않는다.
          if (listener != null && total > 0 && out.size() >= total && !finalSent) {
            listener.onProgress(out.size(), total);
          }
          return out.toByteArray();
        } finally {
          in.close();
        }
      }
      return null;
    } catch (Exception e) {
      return null;
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  // ---------------------------------------------------------------- v0.5.6 download retry core

  /** v0.5.6: 한 번의 업데이트 APK 다운로드 결과(최대 {@link #DOWNLOAD_MAX_TRIES}회 시도). */
  public static final class DownloadResult {
    public final boolean ok;
    public final long bytes;
    public final int attempts;
    public final String error;
    /** v0.6.1: SHA-256 불일치의 기대/실제 hex(최대 16자). 다른 실패는 빈 문자열. */
    public final String shaExpected;
    public final String shaActual;

    DownloadResult(boolean ok, long bytes, int attempts, String error) {
      this(ok, bytes, attempts, error, "", "");
    }

    DownloadResult(boolean ok, long bytes, int attempts, String error, String shaExpected, String shaActual) {
      this.ok = ok;
      this.bytes = bytes;
      this.attempts = attempts;
      this.error = error == null ? "" : error;
      this.shaExpected = shaExpected == null ? "" : shaExpected;
      this.shaActual = shaActual == null ? "" : shaActual;
    }

    /** True when the failure was a full cache volume (ENOSPC / "No space left on device"). */
    public boolean isSpace() {
      return !ok && isSpaceFailure(error);
    }
  }

  /**
   * v0.6.1 (SmoothOS v0.5.5 parity): SHA-256 검증 불일치 — 메시지는 그대로 {@code SHA-256 mismatch}이고,
   * 실패 상세의 {@code SHA 기대 … · 실제 …} 요약을 위해 기대/실제 해시 앞 hex를 함께 나른다.
   */
  public static final class Sha256MismatchException extends IOException {
    public final String expectedSha;
    public final String actualSha;

    public Sha256MismatchException(String expectedSha, String actualSha) {
      super("SHA-256 mismatch");
      this.expectedSha = expectedSha == null ? "" : expectedSha;
      this.actualSha = actualSha == null ? "" : actualSha;
    }
  }

  /** v0.5.6: the pause between download tries (tests record the pauses). */
  interface Sleeper {
    void sleep(long ms) throws InterruptedException;
  }

  /**
   * v0.5.7: retry progress notice — called right before the pause between tries with the retry being
   * prepared ({@code 1} of {@code totalRetries}); the UPDATE card shows {@code 다시 시도 1/2}
   * (PadFont v1.3.9 parity).
   */
  public interface RetryListener {
    void onRetry(int retry, int totalRetries);
  }

  /** v0.5.6: opens the .part file exclusively (tests inject an ENOSPC / Error failure). */
  interface PartOpener {
    java.nio.channels.FileChannel open(File part) throws IOException;
  }

  private static final Sleeper THREAD_SLEEPER = new Sleeper() {
    @Override public void sleep(long ms) throws InterruptedException {
      Thread.sleep(ms);
    }
  };

  /** v0.5.6: the production .part opener — CREATE_NEW(배타 생성)으로 링크 따라쓰기를 막는다. */
  private static final PartOpener CREATENEW_PART_OPENER = new PartOpener() {
    @Override public java.nio.channels.FileChannel open(File part) throws IOException {
      return java.nio.channels.FileChannel.open(part.toPath(),
          java.nio.file.StandardOpenOption.CREATE_NEW, java.nio.file.StandardOpenOption.WRITE);
    }
  };

  /** v0.5.6: pause after failed attempt 1 → 800 ms, after failed attempt 2 → 1,600 ms (clamped at 60 s). */
  public static long downloadRetryPauseMs(int failedAttempt) {
    if (failedAttempt < 1) return 0L;
    long pause = DOWNLOAD_RETRY_BASE_MS * failedAttempt;
    return pause > 60_000L ? 60_000L : pause;
  }

  /** v0.5.6: true for a full cache volume (ENOSPC / "No space left on device"). */
  public static boolean isSpaceFailure(String error) {
    if (error == null) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    return lower.contains("enospc")
        || lower.contains("no space left")
        || lower.equals("space")
        || lower.startsWith("space:");
  }

  /**
   * v0.5.6: whether a failed download try is worth repeating. A full volume (ENOSPC), a refused URL
   * or redirect, an oversized asset, a size/SHA-256 mismatch, an APK integrity failure, a local
   * cache/rename failure and a 4xx response other than 408/429 are final; network errors, HTTP
   * 5xx / 408 / 429, short reads, stalled streams and timeouts are retried after the pause.
   */
  public static boolean isRetryableDownloadError(String error) {
    if (error == null || error.isEmpty()) return false;
    if (isSpaceFailure(error)) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    if (lower.contains("disallowed")
        || lower.contains("redirect")
        || lower.contains("too many redirects")
        || lower.contains("64 mb")
        || lower.contains("unsafe")
        || lower.contains("cache dir")
        || lower.contains("no usable sha")
        || lower.contains("sha-256 mismatch")
        || lower.contains("size mismatch")
        || lower.contains("integrity")
        || lower.contains("rename failed")
        || lower.contains("old file")
        || lower.contains("mkdirs failed")
        || lower.contains("no url")
        || lower.contains("interrupted")) {
      return false;
    }
    if (lower.startsWith("http ")) {
      if (lower.startsWith("http 408") || lower.startsWith("http 429")) return true;
      return !lower.startsWith("http 4") && !lower.startsWith("http 3");
    }
    return lower.contains("timed out")
        || lower.contains("timeout")
        || lower.contains("connect")
        || lower.contains("reset")
        || lower.contains("broken pipe")
        || lower.contains("short read")
        || lower.contains("socket")
        || lower.contains("stream")
        || lower.contains("unexpected end")
        || lower.contains("eof")
        || lower.contains("network")
        || lower.contains("unreachable")
        || lower.contains("unknownhost")
        || lower.contains("host")
        || lower.contains("incomplete")
        || lower.contains("stalled")
        || lower.contains("refused");
  }

  /** v0.5.6: 다운로드 전체 시간 예산(3분)의 마감 나노초 — 덧셈이 넘치면 Long.MAX_VALUE로 막는다. */
  public static long downloadDeadline(long startNanos) {
    final long add = DOWNLOAD_TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /**
   * v0.5.6 (NextStop v0.1.30 · PadFont v1.3.8 교차 패치): 릴리스 APK를 {@code dir/fileName}(으)로 안전하게
   * 내려받는다 — 최대 {@link #DOWNLOAD_MAX_TRIES}(3)회 시도, 실패한 시도 뒤 {@link #downloadRetryPauseMs(int)}
   * (800 ms → 1,600 ms)만큼 쉬고 새 {@code .part}로 다시 받는다. 매 시도는 선언된 {@code Content-Length}와
   * 자산 크기 확인 → SHA-256 일치 → APK 무결성 통과 뒤에만 {@code .part}의 이름을 바꾸므로 성공 뒤에도
   * 실패 뒤에도 {@code .part}가 남지 않는다. 저장 공간 부족(ENOSPC)은 첫 실패에서 곧바로 멈춘다.
   */
  public static long downloadVerified(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener) throws IOException {
    return downloadVerified(url, dir, fileName, expectedSha256, expectedSize, listener, null);
  }

  /**
   * v0.5.7: {@link #downloadVerified} with a retry-progress listener ({@code 다시 시도 1/2}).
   * A cancelled download interrupts the worker thread: the retry pause wakes at once with
   * {@code InterruptedException}, the body loop stops at its next chunk and the call ends with
   * {@code IOException("interrupted")} after its {@code .part} file is removed.
   */
  public static long downloadVerified(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, RetryListener retryListener) throws IOException {
    DownloadResult r = downloadWithRetries(url, dir, fileName, expectedSha256, expectedSize, listener,
        DOWNLOAD_MAX_TRIES, THREAD_SLEEPER, CREATENEW_PART_OPENER, downloadDeadline(System.nanoTime()),
        retryListener);
    if (r.ok) return r.bytes;
    // v0.6.1: SHA-256 불일치는 기대/실제 해시를 실은 하위 예외로 던져 실패 상세에 앞부분 요약을 붙인다.
    if (!r.shaExpected.isEmpty() || !r.shaActual.isEmpty()) {
      throw new Sha256MismatchException(r.shaExpected, r.shaActual);
    }
    throw new IOException(r.error);
  }

  /** v0.5.7: true when the failure text says the download was cancelled by interrupting its thread. */
  public static boolean isInterruptError(String error) {
    if (error == null) return false;
    return error.toLowerCase(Locale.ROOT).contains("interrupt");
  }

  /**
   * v0.5.6: the pure-Java download retry core. Each try calls {@link #downloadAttempt} on a fresh
   * {@code .part}; a failed try's {@code .part} is removed before the retry, and the loop stops at
   * once on ENOSPC or a non-retryable failure. Package-private test seam: the sleeper, the .part
   * opener and the overall deadline are injectable (null opener = the production CREATE_NEW opener).
   */
  static DownloadResult downloadWithRetries(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, int maxTries, Sleeper sleeper, PartOpener opener, long deadlineNanos) {
    return downloadWithRetries(url, dir, fileName, expectedSha256, expectedSize, listener, maxTries,
        sleeper, opener, deadlineNanos, null);
  }

  /**
   * v0.5.7: the retry core with a retry-progress listener and thread-interrupt cancellation.
   * 
   * <ul>
   *   <li>Before each try a cancelled worker (interrupted flag already set) stops with
   *       {@code interrupted} — no new connection is opened.</li>
   *   <li>Right before the pause between tries the listener is told {@code onRetry(attempt, totalRetries)}
   *       ({@code 다시 시도 1/2}) so the UPDATE card can show it.</li>
   *   <li>Interrupting the worker during the pause wakes {@code Thread.sleep} immediately: the flag is
   *       restored for the caller ({@code DownloadResult.error = "interrupted"}), and the worker's
   *       {@code finally} clears it once the result is delivered.</li>
   * </ul>
   */
  static DownloadResult downloadWithRetries(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, int maxTries, Sleeper sleeper, PartOpener opener, long deadlineNanos,
      RetryListener retryListener) {
    final int tries = Math.max(1, maxTries);
    final int totalRetries = Math.max(0, tries - 1);
    String lastError = "";
    String shaExpected = "";
    String shaActual = "";
    for (int attempt = 1; attempt <= tries; attempt++) {
      // v0.5.7: a cancelled download stops before opening another connection.
      if (Thread.currentThread().isInterrupted()) {
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      // v0.5.6: a retry starts from zero — the progress row must not keep the previous try's bytes.
      if (attempt > 1) notifyProgress(listener, 0L, -1L);
      try {
        long bytes =
            downloadAttempt(url, dir, fileName, expectedSha256, expectedSize, listener, opener, deadlineNanos);
        return new DownloadResult(true, bytes, attempt, "");
      } catch (IOException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        // v0.6.1: a SHA-256 mismatch carries the expected/received hex for the failure detail summary.
        if (e instanceof Sha256MismatchException) {
          Sha256MismatchException sm = (Sha256MismatchException) e;
          shaExpected = sm.expectedSha;
          shaActual = sm.actualSha;
        }
      } catch (RuntimeException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      }
      if (isSpaceFailure(lastError) || !isRetryableDownloadError(lastError) || attempt >= tries) {
        return new DownloadResult(false, 0L, attempt, lastError, shaExpected, shaActual);
      }
      long pause = downloadRetryPauseMs(attempt);
      // v0.5.6: 전체 시간 예산이 쉼을 넘지 못하면 다음 시도를 시작하지 않는다.
      if (UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause) {
        return new DownloadResult(false, 0L, attempt, "download timeout");
      }
      // v0.5.7: tell the UI which retry is about to run ("다시 시도 1/2") before the pause.
      if (retryListener != null) {
        try {
          retryListener.onRetry(attempt, totalRetries);
        } catch (RuntimeException ignored) {
        }
      }
      try {
        if (sleeper != null) sleeper.sleep(pause);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(false, 0L, attempt, "download timeout");
      }
    }
    return new DownloadResult(false, 0L, tries, lastError);
  }

  /**
   * v0.5.6: one download try — validates the arguments, writes {@code <fileName>.part}, checks the
   * declared Content-Length against {@link #MAX_APK_BYTES} (64 MB) before reading a byte, streams
   * the body (stopping at the overall deadline), fails a body cut short of its declared length with
   * {@code short read N/M}, confirms the size, SHA-256 and APK structure and renames over the
   * destination only after all pass. On any failure — including an unchecked Error (OOM) — the
   * partial file is removed in {@code finally} and the existing pending APK is left untouched.
   */
  static long downloadAttempt(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, PartOpener opener, long deadlineNanos) throws IOException {
    if (url == null || url.trim().isEmpty()) throw new IOException("no url");
    // v0.5.7: a download cancelled before this try starts opens no connection.
    if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (isSymlink(dir)) throw new IOException("unsafe cache dir");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    String expected = expectedSha256 == null ? "" : expectedSha256.trim().toLowerCase(Locale.ROOT);
    if (!isSha256Hex(expected)) throw new IOException("no usable SHA-256");
    if (expectedSize > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
    File part = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // 미리 만들어 둔 심볼릭/하드 링크 .part를 따라 쓰지 않도록 남아 있던 항목을 먼저 지운다(storeVerifiedApk와 같은 규칙).
    try {
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.delete(part.toPath());
      }
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        throw new IOException("unsafe partial file");
      }
    } catch (IOException | RuntimeException deleteFailed) {
      throw new IOException("unsafe partial file");
    }
    HttpURLConnection conn = null;
    long total = 0L;
    boolean stored = false;
    try {
      conn = openFollowingRedirects(url, deadlineNanos);
      int code = conn.getResponseCode();
      if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
      long contentLength = -1L;
      try {
        contentLength = conn.getContentLengthLong();
      } catch (RuntimeException ignored) {
      }
      // v0.5.6: a declared Content-Length beyond the 64 MB cap is refused before reading a byte.
      if (contentLength > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
      if (expectedSize > 0 && contentLength > 0 && contentLength != expectedSize) {
        throw new IOException("APK size mismatch");
      }
      long progressTotal = contentLength > 0 ? contentLength : (expectedSize > 0 ? expectedSize : -1L);
      int bodyTimeout = UpdateCheck.hopTimeoutMs(DOWNLOAD_TIMEOUT_MS,
          UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
      if (bodyTimeout <= 0) throw new IOException("download timeout");
      conn.setReadTimeout(bodyTimeout);
      notifyProgress(listener, 0L, progressTotal);
      try (InputStream in = conn.getInputStream()) {
        // .part를 CREATE_NEW(배타 생성)로 열어, 지우기 직후 경합으로 생긴 심볼릭 링크를 따라가 다른 파일을
        // 잘라 쓰는 TOCTOU를 막는다(FileOutputStream은 O_TRUNC로 링크를 따른다).
        java.nio.channels.FileChannel out;
        try {
          out = opener == null ? CREATENEW_PART_OPENER.open(part) : opener.open(part);
        } catch (java.nio.file.FileAlreadyExistsException exists) {
          throw new IOException("unsafe partial file");
        }
        if (isSymlink(part) || !isRegularNoFollow(part)) {
          try {
            out.close();
          } catch (IOException ignored) {
          }
          throw new IOException("unsafe partial file");
        }
        try {
          byte[] buf = new byte[16 * 1024];
          int n;
          int zeros = 0;
          int lastPercent = -1;
          // v0.5.8 감사: 진행 콜백 간격은 단조 시계(nanoTime) — 시계 역행으로 진행률이 멈추지 않는다.
          long lastEmitNanos = 0L;
          boolean finalSent = false;
          while ((n = in.read(buf)) != -1) {
            // v0.5.7: [다운로드 취소]가 워커 스레드를 interrupt하면 다음 조각에서 즉시 멈추고 .part를 지운다.
            if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
            // v0.5.6: 전체 시간 예산을 넘기면 느린 drip 응답이라도 끊는다.
            if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("download timeout");
            if (n == 0) {
              if (++zeros > 64) throw new IOException("download stalled");
              continue;
            }
            zeros = 0;
            total += n;
            if (total > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
            java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(buf, 0, n);
            while (bb.hasRemaining()) out.write(bb);
            if (listener != null) {
              long nowNanos = System.nanoTime();
              long since = lastEmitNanos == 0L ? Long.MAX_VALUE : (nowNanos - lastEmitNanos) / 1_000_000L;
              if (UpdateProgress.shouldEmit(total, progressTotal, lastPercent, since, UpdateProgress.MIN_INTERVAL_MS)) {
                lastPercent = UpdateProgress.percent(total, progressTotal);
                lastEmitNanos = nowNanos;
                if (progressTotal > 0 && total >= progressTotal) finalSent = true;
                notifyProgress(listener, total, progressTotal);
              }
            }
          }
          if (listener != null && progressTotal > 0 && total >= progressTotal && !finalSent) {
            notifyProgress(listener, total, progressTotal);
          }
          out.force(true);
        } finally {
          try {
            out.close();
          } catch (IOException ignored) {
          }
        }
      }
      // v0.5.6: a body cut short of its declared Content-Length is a truncated download (retried).
      if (contentLength >= 0 && total != contentLength) {
        throw new IOException("short read " + total + "/" + contentLength);
      }
      if (expectedSize > 0 && total != expectedSize) throw new IOException("APK size mismatch");
      // v0.6.1: compute the received SHA-256 once and throw Sha256MismatchException carrying both digests.
      String gotSha = fileSha256Hex(part);
      if (gotSha.isEmpty() || !asciiEqualsIgnoreCase(gotSha, expected)) {
        throw new Sha256MismatchException(expected, gotSha);
      }
      if (!apkFileIntact(part)) throw new IOException("APK integrity check failed");
      if (!part.renameTo(dest)) {
        // rename(2) replaces dest atomically on Android; fall back only if the rename refused.
        if (dest.exists() && !dest.delete()) throw new IOException("old file");
        if (!part.renameTo(dest)) throw new IOException("rename failed");
      }
      if (isSymlink(dest) || !isRegularNoFollow(dest)) {
        try {
          java.nio.file.Files.deleteIfExists(dest.toPath());
        } catch (IOException | RuntimeException ignored) {
        }
        throw new IOException("rename failed");
      }
      cleanupStaleApks(dir, fileName);
      stored = true;
      return total;
    } catch (IOException | RuntimeException e) {
      if (e instanceof IOException) throw (IOException) e;
      throw new IOException(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    } finally {
      if (conn != null) conn.disconnect();
      // v0.5.6 감사: IOException·RuntimeException뿐 아니라 Error(OOM 등)가 나도 .part를 지운다.
      if (!stored) deletePart(part);
    }
  }

  /** v0.5.6: 실패한 시도의 .part를 안전하게 지운다 — 심볼릭 링크는 링크 자체만 지우고 대상을 따라가지 않는다. */
  private static void deletePart(File part) {
    if (part == null) return;
    try {
      if (isSymlink(part)) {
        java.nio.file.Files.deleteIfExists(part.toPath());
      } else if (isRegularNoFollow(part)) {
        //noinspection ResultOfMethodCallIgnored
        part.delete();
      }
    } catch (IOException | RuntimeException ignored) {
    }
  }

  /**
   * v0.5.6 (NextStop v0.1.30 교차 패치): 리다이렉트(301/302/303/307/308)를 최대 {@link #MAX_REDIRECT_HOPS}번
   * 따라가 200 응답 연결을 돌려준다. 첫 URL과 모든 홉을 {@link #isAllowedDownloadUrl}로 검증하고, 마감이
   * 지났으면 연결을 열지 않는다. 모든 비-반환 경로(상태·헤더를 읽다 예외가 난 경우 포함)에서 연결을 닫아
   * 재시도마다 소켓이 새는 일이 없다.
   */
  private static HttpURLConnection openFollowingRedirects(String url, long deadlineNanos) throws IOException {
    String target = url;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      // v0.5.7: a cancelled download stops between redirect hops (no further connection).
      if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
      if (!isAllowedDownloadUrl(target)) throw new IOException("disallowed download url");
      long remaining = UpdateCheck.remainingMs(deadlineNanos, System.nanoTime());
      if (remaining <= 0L) throw new IOException("download timeout");
      int connectTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, remaining);
      if (connectTimeout <= 0) throw new IOException("download timeout");
      URL u = new URL(target);
      HttpURLConnection conn = (HttpURLConnection) u.openConnection();
      boolean handedOff = false;
      try {
        conn.setConnectTimeout(connectTimeout);
        conn.setReadTimeout(UpdateCheck.hopTimeoutMs(DOWNLOAD_TIMEOUT_MS, remaining));
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          if (loc == null) throw new IOException("redirect without location");
          String rawLoc = loc.trim();
          if (rawLoc.isEmpty() || !hasUrlSafeChars(rawLoc)) throw new IOException("blocked redirect");
          String next;
          try {
            next = new URL(u, rawLoc).toString();
          } catch (Exception e) {
            throw new IOException("bad redirect location");
          }
          target = next;
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
        handedOff = true;
        return conn;
      } finally {
        if (!handedOff) conn.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  private static void notifyProgress(ProgressListener listener, long done, long total) {
    if (listener == null) return;
    try {
      listener.onProgress(done, total);
    } catch (RuntimeException ignored) {
    }
  }

  private static String readText(InputStream in) throws IOException {
    return readText(in, Long.MAX_VALUE);
  }

  /**
   * v0.5.4: 응답 본문 읽기 — 읽기 사이마다 마감을 확인해 예산이 떨어지면 {@code IOException("timeout")}으로 끊는다.
   */
  private static String readText(InputStream in, long deadlineNanos) throws IOException {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8 * 1024];
      int n;
      int zeroReads = 0;
      while (true) {
        if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("timeout");
        n = in.read(buf);
        if (n == -1) break;
        if (n == 0) {
          if (++zeroReads > 64) throw new IOException("응답을 읽지 못했습니다");
          continue;
        }
        zeroReads = 0;
        out.write(buf, 0, n);
        if (out.size() >= MAX_HTML_BYTES) break;
      }
      return new String(out.toByteArray(), "UTF-8");
    } finally {
      in.close();
    }
  }
}
