// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.2 — 버튼형 날짜·시간 피커의 값 규칙(순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.time.LocalDate;
import java.util.Locale;

/**
 * 달력(DatePickerDialog)·시간 스피너(TimePickerDialog) 버튼 필드와 기존 저장 형식
 * ({@code yyyy-MM-dd} · {@code HH:MM}) 사이의 변환을 한곳에 모은 순수 Java 규칙.
 *
 * <ul>
 *   <li>날짜 표시: {@code "2026-12-26 (토)"} — 저장값은 {@code "2026-12-26"} 그대로다.</li>
 *   <li>시각 표시·저장값: 24시간제 {@code "09:00"} · {@code "18:00"}.</li>
 *   <li>피커가 열릴 때 값이 비었거나 잘못됐으면 합리적 기본값(오늘 / 09:00·15:00)으로 연다.</li>
 *   <li>기존 직접 입력값({@code 9}, {@code 0900}, {@code 9시}, {@code 2026.12.26}, 요일 꼬리가 붙은
 *       피커 표시 문자열)도 그대로 읽어 새 피커 필드와 호환한다.</li>
 * </ul>
 */
public final class DateTimeInput {
  private DateTimeInput() {}

  /** 새 근무·템플릿의 기본 시작 시각(분). */
  public static final int DEFAULT_START_MIN = 9 * 60;
  /** 새 근무·템플릿의 기본 종료 시각(분) — v0.1.1 이하 기본값 09:00~15:00 유지. */
  public static final int DEFAULT_END_MIN = 15 * 60;

  private static final String[] WEEKDAY_KO = {"일", "월", "화", "수", "목", "금", "토"};

  // ---------------------------------------------------------------- date

  /**
   * "2026-12-26" · "2026.12.26" · "2026/12/26" · "2026-12-26 (토)"(NFC/공백 변형 포함)을
   * {@link LocalDate}로 읽는다. 비었거나 잘못된 값이면 null.
   */
  public static LocalDate parseDate(String raw) {
    if (raw == null) return null;
    String s = raw.trim();
    // 피커 버튼 표시("2026-12-26 (토)")의 요일 꼬리를 뗀다.
    s = s.replaceAll("\\s*\\([^)]*\\)\\s*$", "");
    s = s.replace('.', '-').replace('/', '-').replaceAll("\\s+", "");
    if (s.isEmpty()) return null;
    // v0.1.7: 전각·아랍어-인도 숫자 같은 비ASCII 숫자는 날짜로 받지 않는다(ASCII 0-9와 '-'만).
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (!((c >= '0' && c <= '9') || c == '-')) return null;
    }
    try {
      return LocalDate.parse(s);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 저장 형식 ISO(yyyy-MM-dd). 잘못된 값이면 null. */
  public static String normalizeDate(String raw) {
    LocalDate d = parseDate(raw);
    return d == null ? null : d.toString();
  }

  /** 피커 초기 날짜: 비었거나 잘못된 값이면 fallback, fallback도 없으면 오늘. */
  public static LocalDate dateOr(String raw, LocalDate fallback) {
    LocalDate d = parseDate(raw);
    if (d != null) return d;
    return fallback == null ? LocalDate.now() : fallback;
  }

  /** DatePickerDialog 결과(year, month 1~12, day)를 저장 형식 ISO로 바꾼다. 잘못된 날짜면 null. */
  public static String formatDate(int year, int month, int day) {
    try {
      return LocalDate.of(year, month, day).toString();
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 날짜 버튼 표시: "2026-12-26 (토)". 잘못된 값이면 빈 문자열. */
  public static String dateLabel(String raw) {
    LocalDate d = parseDate(raw);
    return d == null ? "" : dateLabel(d);
  }

  /** 날짜 버튼 표시: "2026-12-26 (토)". */
  public static String dateLabel(LocalDate date) {
    if (date == null) return "";
    return date + " (" + weekdayKo(date) + ")";
  }

  /** 한국어 요일 한 글자(일~토). */
  public static String weekdayKo(LocalDate date) {
    if (date == null) return "";
    return WEEKDAY_KO[date.getDayOfWeek().getValue() % 7];
  }

  // ---------------------------------------------------------------- time

  /**
   * "09:00" / "9" / "0900" / "9시" / "9시 30분" 형식의 시각 → 자정 기준 분(0~1439).
   * 못 읽으면 -1. "24:00"은 00:00(0)으로 본다(기존 parseTimeInput 호환).
   * v0.3.1: 24시는 정각(24:00·2400·24시)만 인정한다 — 예전에는 "24:30"·"2430"이 허용되어
   * 00:30으로 둔갑했다(DocumentParser v0.2.9와 같은 규칙).
   */
  public static int parseTime(String raw) {
    if (raw == null) return -1;
    String s = raw.trim().replace("：", ":").replace("시", ":").replace("분", "").replaceAll("\\s+", "");
    if (s.endsWith(":")) s = s.substring(0, s.length() - 1);
    if (s.isEmpty()) return -1;
    // v0.1.7: Integer.parseInt는 전각(９)·아랍어-인도(٩) 숫자도 읽는다 — ASCII 0-9와 ':'만 받는다.
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (!((c >= '0' && c <= '9') || c == ':')) return -1;
    }
    String[] parts = s.split(":");
    try {
      int h, m = 0;
      if (parts.length == 1) {
        if (s.length() <= 2) {
          h = Integer.parseInt(s);
        } else if (s.length() == 3) {
          h = Integer.parseInt(s.substring(0, 1));
          m = Integer.parseInt(s.substring(1));
        } else if (s.length() == 4) {
          h = Integer.parseInt(s.substring(0, 2));
          m = Integer.parseInt(s.substring(2));
        } else {
          return -1;
        }
      } else if (parts.length == 2) {
        h = Integer.parseInt(parts[0]);
        m = parts[1].isEmpty() ? 0 : Integer.parseInt(parts[1]);
      } else {
        return -1;
      }
      if (h < 0 || h > 24 || m < 0 || m > 59) return -1;
      if (h == 24 && m != 0) return -1; // 24시는 정각만 — 24:30 → 00:30 둔갑 방지
      return (h % 24) * 60 + m;
    } catch (RuntimeException e) {
      return -1;
    }
  }

  /** 0~1439 밖의 분도 하루 기준으로 정규화한다(예: 1500 → 60). */
  public static int normalizeMinutes(int minutes) {
    int m = minutes % 1440;
    return m < 0 ? m + 1440 : m;
  }

  /** 잘못된 시각이면 fallback(분)으로 연다. */
  public static int timeOr(String raw, int fallbackMinutes) {
    int m = parseTime(raw);
    return m >= 0 ? m : normalizeMinutes(fallbackMinutes);
  }

  /** 시간 버튼 표시·저장 형식 "HH:MM"(24시간제). 분은 하루 기준으로 정규화한다. */
  public static String timeLabel(int minutes) {
    int m = normalizeMinutes(minutes);
    return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60);
  }

  /** 잘못된 시각이면 fallback을 "HH:MM"으로 돌려준다. */
  public static String timeOrLabel(String raw, int fallbackMinutes) {
    return timeLabel(timeOr(raw, fallbackMinutes));
  }

  /** TimePickerDialog 결과(hour 0~23, minute 0~59)를 저장 형식 "HH:MM"으로. 잘못되면 null. */
  public static String formatTime(int hour, int minute) {
    if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return null;
    return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
  }

  /** "HH:MM"에서 시(0~23). 잘못된 값이면 -1. */
  public static int hourOf(String raw) {
    int m = parseTime(raw);
    return m < 0 ? -1 : m / 60;
  }

  /** "HH:MM"에서 분(0~59). 잘못된 값이면 -1. */
  public static int minuteOf(String raw) {
    int m = parseTime(raw);
    return m < 0 ? -1 : m % 60;
  }

  /** TimePickerDialog 결과를 분으로. 잘못된 값이면 -1. */
  public static int minutesOf(int hour, int minute) {
    if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return -1;
    return hour * 60 + minute;
  }
}
