// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.2.6 — 정기 휴무 · 추가 휴무 · 유급/무급 휴가 기록 한 건(순수 Java).
package dev.warage.paycal;

import java.time.LocalDate;

/**
 * 달력 날짜에 남기는 휴무·휴가 기록.
 *
 * <ul>
 *   <li>{@link #KIND_REGULAR} 정기 휴무 — 근무지의 한 달 고정 휴무일 중 하루 사용.</li>
 *   <li>{@link #KIND_EXTRA} 추가 휴무 — 대체휴무·회사휴무·개인사정 등 정기 휴무 밖의 유·무급 없는 휴무.</li>
 *   <li>{@link #KIND_ANNUAL} 연차 — 유급 1일 차감.</li>
 *   <li>{@link #KIND_HALF} 반차 — 유급 0.5일 차감.</li>
 *   <li>{@link #KIND_OTHER} 경조사·병가 — 유급, {@link #deductPaidLeave}가 켜지면 1일 차감(끄면 차감 없음).</li>
 *   <li>{@link #KIND_UNPAID} 무급 휴가 — 유급 차감 없음, 급여도 없음(기존 무급휴가와 같은 해석).</li>
 * </ul>
 */
public final class LeaveEntry {
  public static final String KIND_REGULAR = "regular";
  public static final String KIND_EXTRA = "extra";
  public static final String KIND_ANNUAL = "annual";
  public static final String KIND_HALF = "half";
  public static final String KIND_OTHER = "other";
  public static final String KIND_UNPAID = "unpaid";

  /** 휴무·휴가 종류(표시 순서). */
  public static final String[] KINDS = {KIND_REGULAR, KIND_EXTRA, KIND_ANNUAL, KIND_HALF, KIND_OTHER, KIND_UNPAID};
  /** 추가 휴무 사유 빠른 선택. */
  public static final String[] EXTRA_REASONS = {"대체휴무", "회사휴무", "개인사정"};
  /** 경조사·병가 빠른 선택. */
  public static final String[] OTHER_REASONS = {"경조사", "병가"};

  public String id = "";
  public String workplaceId = "";
  /** ISO yyyy-MM-dd. */
  public String date = "";
  public String kind = KIND_REGULAR;
  /** KIND_OTHER일 때 true면 유급휴가 1일 차감(경조사·병가 유급). */
  public boolean deductPaidLeave = false;
  /** 추가 휴무 사유·경조사/병가 이름 등 짧은 사유. */
  public String reason = "";
  public String memo = "";

  public LeaveEntry() {}

  public LeaveEntry(String id, String workplaceId, String date, String kind) {
    this.id = id == null ? "" : id;
    this.workplaceId = workplaceId == null ? "" : workplaceId;
    this.date = date == null ? "" : date;
    this.kind = normalizeKind(kind);
  }

  /** v0.2.8: 저장할 수 있는 알려진 종류인지(정확히 KINDS 중 하나). */
  public static boolean isKnownKind(String raw) {
    if (raw == null) return false;
    for (String k : KINDS) if (k.equals(raw)) return true;
    return false;
  }

  /** 알려진 종류만 인정한다. 그 밖은 정기 휴무. */
  public static String normalizeKind(String raw) {
    if (isKnownKind(raw)) return raw;
    return KIND_REGULAR;
  }

  /** 날짜가 ISO yyyy-MM-dd인지·파싱. */
  public LocalDate day() {
    if (!Shift.isIsoDate(date)) return null;
    try {
      return LocalDate.parse(date);
    } catch (RuntimeException e) {
      return null;
    }
  }

  public boolean isRegularOff() {
    return KIND_REGULAR.equals(normalizeKind(kind));
  }

  public boolean isExtraOff() {
    return KIND_EXTRA.equals(normalizeKind(kind));
  }

  /** 정기 휴무·추가 휴무(휴무 기록). */
  public boolean isOffDay() {
    return isRegularOff() || isExtraOff();
  }

  /** 유급 휴가로 차감되는 일수 — 연차 1.0, 반차 0.5, 경조사·병가(차감 켜짐) 1.0, 그 밖 0. */
  public double paidLeaveDays() {
    String k = normalizeKind(kind);
    if (KIND_ANNUAL.equals(k)) return 1.0;
    if (KIND_HALF.equals(k)) return 0.5;
    if (KIND_OTHER.equals(k) && deductPaidLeave) return 1.0;
    return 0.0;
  }

  public boolean countsAsPaidLeave() {
    return paidLeaveDays() > 0.0;
  }

  /** 긴 이름 — "정기 휴무" / "추가 휴무" / "연차" / "반차" / "경조사·병가" / "무급 휴가". */
  public String kindLabel() {
    String k = normalizeKind(kind);
    if (KIND_REGULAR.equals(k)) return "정기 휴무";
    if (KIND_EXTRA.equals(k)) return "추가 휴무";
    if (KIND_ANNUAL.equals(k)) return "연차";
    if (KIND_HALF.equals(k)) return "반차";
    if (KIND_OTHER.equals(k)) return "경조사·병가";
    return "무급 휴가";
  }

  /** 달력 칸 태그 — 휴무 / 추가휴무 / 연차 / 반차 / 유급 / 무급. */
  public String cellTag() {
    String k = normalizeKind(kind);
    if (KIND_REGULAR.equals(k)) return "휴무";
    if (KIND_EXTRA.equals(k)) return "추가휴무";
    if (KIND_ANNUAL.equals(k)) return "연차";
    if (KIND_HALF.equals(k)) return "반차";
    if (KIND_OTHER.equals(k)) return "유급";
    return "무급";
  }

  /** 목록 한 줄 설명 — "연차 · 잔여 13.5일" / "추가 휴무 · 대체휴무 · 메모". */
  public String describe() {
    StringBuilder sb = new StringBuilder(kindLabel());
    if (!reason.isEmpty()) sb.append(" · ").append(reason);
    if (KIND_OTHER.equals(normalizeKind(kind))) {
      sb.append(deductPaidLeave ? " · 유급 1일 차감" : " · 차감 없음");
    }
    if (memo != null && !memo.isEmpty()) sb.append(" · ").append(memo);
    return sb.toString();
  }

  public LeaveEntry copy() {
    LeaveEntry e = new LeaveEntry();
    e.id = id == null ? "" : id;
    e.workplaceId = workplaceId == null ? "" : workplaceId;
    e.date = date == null ? "" : date;
    e.kind = normalizeKind(kind);
    e.deductPaidLeave = deductPaidLeave;
    e.reason = reason == null ? "" : reason;
    e.memo = memo == null ? "" : memo;
    return e;
  }
}
