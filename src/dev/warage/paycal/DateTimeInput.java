// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.2 → v0.4.8 → v0.4.9 → v0.5.0 → v0.5.2 → v0.5.3 → v0.5.4 → v0.5.5 → v0.5.6 — 버튼형 날짜·시간 피커의 값 규칙(순수 Java, Android 의존 없음).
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

  // ---- v0.4.5: 날짜·시간 직접 입력의 범위와 명시적 오류
  /** 연도 허용 범위 — PayPeriod·LocalDate 보정과 같은 1900~2999. */
  public static final int MIN_YEAR = 1900;
  public static final int MAX_YEAR = 2999;
  /** 월 허용 범위 1~12. */
  public static final int MIN_MONTH = 1;
  public static final int MAX_MONTH = 12;
  /** 일 허용 범위 1~31(실제 없는 날짜는 {@link #dateError(int, int, int)}가 거부). */
  public static final int MIN_DAY = 1;
  public static final int MAX_DAY = 31;
  /** 시 0~23 · 분 0~59 — 24시·25시·60분은 거부한다. */
  public static final int MIN_HOUR = 0;
  public static final int MAX_HOUR = 23;
  public static final int MIN_MINUTE = 0;
  public static final int MAX_MINUTE = 59;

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

  /**
   * v0.4.5: 연·월·일 값 검증 — 유효하면 null, 아니면 사용자에게 보여 줄 한국어 오류.
   * 13월·0월·32일·0일·평년 2월 29일·2월 30일·4월 31일을 모두 거부한다(조용히 맞춰 저장하지 않는다).
   */
  public static String dateError(int year, int month, int day) {
    if (year < MIN_YEAR || year > MAX_YEAR) {
      return "연도가 올바르지 않습니다. " + MIN_YEAR + "~" + MAX_YEAR + " 사이로 입력해 주세요";
    }
    if (month < MIN_MONTH || month > MAX_MONTH) {
      return "월이 올바르지 않습니다. " + MIN_MONTH + "~" + MAX_MONTH + "월 범위로 입력해 주세요";
    }
    if (day < MIN_DAY || day > MAX_DAY) {
      return "일이 올바르지 않습니다. " + MIN_DAY + "~" + MAX_DAY + "일 범위로 입력해 주세요";
    }
    try {
      LocalDate.of(year, month, day);
      return null;
    } catch (RuntimeException e) {
      return year + "년 " + month + "월은 " + day + "일이 없습니다";
    }
  }

  /**
   * v0.4.5: 직접 입력한 연·월·일 글자 검증 — 유효하면 null, 아니면 오류 문장.
   * 빈 칸·비숫자·범위 밖·없는 날짜를 구분한다.
   */
  public static String dateTextError(String yearText, String monthText, String dayText) {
    int ys = NumberInput.state(stripSuffix(yearText, "년"), MIN_YEAR, MAX_YEAR);
    if (ys == NumberInput.STATE_EMPTY) return "연도를 입력해 주세요 (" + MIN_YEAR + "~" + MAX_YEAR + ")";
    if (ys == NumberInput.STATE_INVALID) return "연도를 숫자로 입력해 주세요";
    if (ys == NumberInput.STATE_RANGE) return "연도가 올바르지 않습니다. " + MIN_YEAR + "~" + MAX_YEAR + " 사이로 입력해 주세요";
    int ms = NumberInput.state(stripSuffix(monthText, "월"), MIN_MONTH, MAX_MONTH);
    if (ms == NumberInput.STATE_EMPTY) return "월을 입력해 주세요 (1~12)";
    if (ms == NumberInput.STATE_INVALID) return "월을 숫자로 입력해 주세요";
    if (ms == NumberInput.STATE_RANGE) return "잘못된 날짜입니다. 1~12월 범위로 입력해 주세요";
    int ds = NumberInput.state(stripSuffix(dayText, "일"), MIN_DAY, MAX_DAY);
    if (ds == NumberInput.STATE_EMPTY) return "일을 입력해 주세요 (1~31)";
    if (ds == NumberInput.STATE_INVALID) return "일을 숫자로 입력해 주세요";
    if (ds == NumberInput.STATE_RANGE) return "잘못된 날짜입니다. 1~31일 범위로 입력해 주세요";
    return dateError(NumberInput.parse(stripSuffix(yearText, "년")), NumberInput.parse(stripSuffix(monthText, "월")),
        NumberInput.parse(stripSuffix(dayText, "일")));
  }

  /** 직접 입력한 날짜 글자를 LocalDate로 — 하나라도 잘못되면 null. */
  public static LocalDate parseDateText(String yearText, String monthText, String dayText) {
    if (dateTextError(yearText, monthText, dayText) != null) return null;
    try {
      return LocalDate.of(NumberInput.parse(stripSuffix(yearText, "년")),
          NumberInput.parse(stripSuffix(monthText, "월")), NumberInput.parse(stripSuffix(dayText, "일")));
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * v0.4.5: 시·분 값 검증 — 유효하면 null, 아니면 오류 문장. 24시·25시·60분을 거부한다.
   */
  public static String timeError(int hour, int minute) {
    if (hour < MIN_HOUR || hour > MAX_HOUR) {
      return "잘못된 시간입니다. " + String.format(Locale.ROOT, "%02d", MIN_HOUR) + "~"
          + String.format(Locale.ROOT, "%02d", MAX_HOUR) + "시 범위로 입력해 주세요";
    }
    if (minute < MIN_MINUTE || minute > MAX_MINUTE) {
      return "잘못된 시간입니다. " + String.format(Locale.ROOT, "%02d", MIN_MINUTE) + "~"
          + String.format(Locale.ROOT, "%02d", MAX_MINUTE) + "분 범위로 입력해 주세요";
    }
    return null;
  }

  /** v0.4.5: 직접 입력한 시·분 글자 검증 — 유효하면 null, 아니면 오류 문장. */
  public static String timeTextError(String hourText, String minuteText) {
    int hs = NumberInput.state(stripSuffix(hourText, "시"), MIN_HOUR, MAX_HOUR);
    if (hs == NumberInput.STATE_EMPTY) return "시를 입력해 주세요 (00~23)";
    if (hs == NumberInput.STATE_INVALID) return "시를 숫자로 입력해 주세요";
    if (hs == NumberInput.STATE_RANGE) return "잘못된 시간입니다. 00~23시 범위로 입력해 주세요";
    int ms = NumberInput.state(stripSuffix(minuteText, "분"), MIN_MINUTE, MAX_MINUTE);
    if (ms == NumberInput.STATE_EMPTY) return "분을 입력해 주세요 (00~59)";
    if (ms == NumberInput.STATE_INVALID) return "분을 숫자로 입력해 주세요";
    if (ms == NumberInput.STATE_RANGE) return "잘못된 시간입니다. 00~59분 범위로 입력해 주세요";
    return timeError(NumberInput.parse(stripSuffix(hourText, "시")), NumberInput.parse(stripSuffix(minuteText, "분")));
  }

  /** 직접 입력한 시·분 글자를 분(0~1439)으로 — 하나라도 잘못되면 -1. */
  public static int parseTimeText(String hourText, String minuteText) {
    if (timeTextError(hourText, minuteText) != null) return -1;
    return NumberInput.parse(stripSuffix(hourText, "시")) * 60 + NumberInput.parse(stripSuffix(minuteText, "분"));
  }

  /** NumberPicker 표시 꼬리(년·월·일·시·분)를 떼고 앞뒤 공백을 지운다. */
  static String stripSuffix(String raw, String suffix) {
    if (raw == null) return "";
    String s = raw.trim();
    if (suffix != null && !suffix.isEmpty() && s.endsWith(suffix)) {
      s = s.substring(0, s.length() - suffix.length()).trim();
    }
    return s;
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
