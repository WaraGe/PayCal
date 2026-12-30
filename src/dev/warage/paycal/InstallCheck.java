// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.6.7 — 설치 직전 호환성 검사 (PadFont v1.3.19 · PadCTS v1.3.22 패리티, 순수 Java, Android 의존 없음).
// 안드로이드 패키지 설치기는 서명 키가 다르거나 · 버전 코드가 설치본보다 낮거나 · 패키지 이름이 다르면
// "앱이 설치되지 않았습니다"만 보여 준다. 그래서 설치 화면을 열기 전에 같은 규칙으로 미리 판별해
// 이유를 분명히 설명한다.
package dev.warage.paycal;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** 설치 호환성 규칙 — 패키지 불일치 · 서명 불일치(v3 키 회전 계보 허용) · 다운그레이드. */
public final class InstallCheck {
  /** 받아 둔 APK를 설치된 앱 위에 설치할 수 있다. */
  public static final String OK = "ok";
  /** 설치된 앱과 받아 둔 APK의 서명 키가 다르다. */
  public static final String SIGNER_MISMATCH = "signer_mismatch";
  /** 받아 둔 APK의 버전 코드가 설치된 앱보다 낮다(다운그레이드). */
  public static final String DOWNGRADE = "downgrade";
  /** 받아 둔 APK가 다른 패키지다. */
  public static final String PACKAGE_MISMATCH = "package_mismatch";

  private InstallCheck() {}

  /**
   * 지문 배열(대소문자 섞인 SHA-256 hex)을 하나의 정규형 문자열로 만든다 — trim · 소문자 · 정렬 · 중복 제거를
   * 해 서명 순서와 무관하게 같으면 같은 값이 된다. 쓸 값이 없으면 빈 문자열.
   */
  public static String normalizeFingerprints(String[] sha256Hexes) {
    if (sha256Hexes == null) return "";
    TreeSet<String> set = new TreeSet<>();
    for (String h : sha256Hexes) {
      if (h == null) continue;
      String t = h.trim().toLowerCase(Locale.ROOT);
      if (!t.isEmpty()) set.add(t);
    }
    StringBuilder sb = new StringBuilder();
    for (String h : set) {
      if (sb.length() > 0) sb.append(',');
      sb.append(h);
    }
    return sb.toString();
  }

  /** 두 정규형 서명 집합이 모두 알려져 있고 같은지. */
  public static boolean sameSigners(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    return a.equals(b);
  }

  /**
   * 설치된 앱의 서명 지문이 모두 받아 둔 APK의 서명 목록 안에 있는지. 보통의 재서명은 두 집합이 같아
   * {@link #sameSigners}가 이미 받아 준다. APK Signature Scheme v3 키 회전이면 새 APK의 서명 이력
   * ({@code getSigningCertificateHistory()})이 새 키 다음에 설치된 앱을 서명한 이전 키를 담으므로 설치본
   * 집합이 진부분집합이 되고, 안드로이드는 계보 증명으로 업데이트를 받아 준다.
   */
  public static boolean signersCoverInstalled(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    Set<String> archive = new TreeSet<>();
    for (String s : b.split(",")) {
      String t = s.trim();
      if (!t.isEmpty()) archive.add(t);
    }
    if (archive.isEmpty()) return false;
    int count = 0;
    for (String s : a.split(",")) {
      String t = s.trim();
      if (t.isEmpty()) continue;
      count++;
      if (!archive.contains(t)) return false;
    }
    return count > 0;
  }

  /** 버전 코드가 더 낮은 덮어쓰기(INSTALL_FAILED_VERSION_DOWNGRADE)인지. 한쪽이 모르면(0 이하) 거짓. */
  public static boolean isDowngrade(long installedVersionCode, long archiveVersionCode) {
    return installedVersionCode > 0
        && archiveVersionCode > 0
        && archiveVersionCode < installedVersionCode;
  }

  /**
   * {@link #OK} · {@link #PACKAGE_MISMATCH} · {@link #SIGNER_MISMATCH} · {@link #DOWNGRADE} 가운데 하나를
   * 돌려준다. 아카이브 값을 모르면(null·빈 서명·버전 코드 0) 막지 않고 시스템 설치기를 최종 판정으로 둔다.
   */
  public static String check(
      String installedPackage,
      String archivePackage,
      String installedSigners,
      String archiveSigners,
      long installedVersionCode,
      long archiveVersionCode) {
    if (installedPackage != null
        && archivePackage != null
        && !archivePackage.trim().isEmpty()
        && !installedPackage.equals(archivePackage.trim())) {
      return PACKAGE_MISMATCH;
    }
    if (archiveSigners != null
        && !archiveSigners.trim().isEmpty()
        && installedSigners != null
        && !installedSigners.trim().isEmpty()
        && !sameSigners(installedSigners, archiveSigners)
        && !signersCoverInstalled(installedSigners, archiveSigners)) {
      return SIGNER_MISMATCH;
    }
    if (isDowngrade(installedVersionCode, archiveVersionCode)) return DOWNGRADE;
    return OK;
  }

  /** 설치를 막는 이유를 설명하는 다이얼로그 본문(막는 이유가 아니면 빈 문자열). */
  public static String messageText(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) {
      return "이전 버전과 서명 키가 다른 APK라서 덮어쓰기 설치가 안 됩니다. 앱 정보에서 제거한 뒤 새로 설치하세요.";
    }
    if (DOWNGRADE.equals(reason)) {
      return "받아 둔 업데이트의 버전 코드가 설치된 앱보다 낮아요(다운그레이드). [업데이트 확인]으로 최신 버전을 다시 받아 주세요.";
    }
    if (PACKAGE_MISMATCH.equals(reason)) {
      return "받아 둔 파일이 이 앱(PayCal)의 APK가 아니에요. [파일 지우기]로 지우고 다시 내려받아 주세요.";
    }
    return "";
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 · PadFont v1.3.22 패리티): 막는 이유의 짧은 분류 이름 —
   * 서명 불일치 · 버전 낮음 · 패키지 불일치. 막는 이유가 아니면 빈 문자열.
   */
  public static String shortLabel(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) return "서명 불일치";
    if (DOWNGRADE.equals(reason)) return "버전 낮음";
    if (PACKAGE_MISMATCH.equals(reason)) return "패키지 불일치";
    return "";
  }

  /** UPDATE 카드에 보여 줄 짧은 한 줄 상태(막는 이유가 아니면 빈 문자열). */
  public static String statusText(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) return "서명 키가 달라 덮어쓰기 설치를 할 수 없어요";
    if (DOWNGRADE.equals(reason)) return "다운그레이드라 설치할 수 없어요";
    if (PACKAGE_MISMATCH.equals(reason)) return "다른 앱의 APK라 설치할 수 없어요";
    return "";
  }

  /** 설치를 막는 이유의 다이얼로그 제목(막는 이유가 아니면 빈 문자열). */
  public static String titleText(String reason) {
    return OK.equals(normalizeReason(reason)) ? "" : "업데이트를 설치할 수 없어요";
  }

  private static String normalizeReason(String reason) {
    if (SIGNER_MISMATCH.equals(reason) || DOWNGRADE.equals(reason) || PACKAGE_MISMATCH.equals(reason)) {
      return reason;
    }
    return OK;
  }
}
