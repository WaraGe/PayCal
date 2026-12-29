// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.0 → v0.5.3 — 홈 화면 위젯(이번 달 예상 실수령·급여일 D-day·오늘 [정상]/[휴무] 원탭 기록)의
// 표시 모델과 기록 규칙 (순수 Java, Android 의존 없음). v0.5.1: 크기별(좁은/넓은) 레이아웃 판정과
// 위젯·앱 데이터 경합 합치기. v0.5.2: 마지막 갱신 시각(updated)과 넓은 위젯용 전월 대비 한 줄(compare,
// MonthCompare.widgetLine), 상태 정리 선형화. v0.5.3: 탭 직후 5초 되돌리기(ACTION_UNDO·Undo 스냅샷
// 직렬화/복원·handleUndo), 전월 대비 증감 방향(compareSign), 화면 옛 사본과의 되돌리기 경합 대기 목록.
package dev.warage.paycal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * v0.5.0 홈 화면 위젯의 계산·문구·원탭 기록 규칙을 한곳에 모은 순수 Java 로직이다.
 *
 * <ul>
 *   <li>{@link #model} — 이번 달 예상 실수령액({@link PayCalculator}), 급여일 D-day({@link PaydayCountdown}),
 *       오늘의 기록 상태(정상·휴무·휴가·결근·없음)와 안내 문장을 만든다.</li>
 *   <li>{@link #handleTap} — 위젯의 [정상]·[휴무] 버튼이 부르는 기록. 기존 {@link HomeCalendar#addNormal}·
 *       {@link HomeCalendar#addOff} 규칙을 그대로 쓰고, 5초 안의 중복 탭은 아무것도 바꾸지 않고 거절한다.</li>
 * </ul>
 *
 * <p>위젯 버튼은 새 권한 없이 앱 안의 비공개 리시버로 가는 {@code PendingIntent} 브로드캐스트만 쓴다.
 */
public final class PayWidget {
  private PayWidget() {}

  /** 위젯 [정상] 버튼 브로드캐스트 액션. */
  public static final String ACTION_NORMAL = "dev.warage.paycal.action.WIDGET_NORMAL";
  /** 위젯 [휴무] 버튼 브로드캐스트 액션. */
  public static final String ACTION_OFF = "dev.warage.paycal.action.WIDGET_OFF";
  /** 위젯이 데이터를 바꾼 뒤 열려 있는 화면에 알리는 앱 내부 브로드캐스트 액션(패키지 한정). */
  public static final String ACTION_DATA_CHANGED = "dev.warage.paycal.action.WIDGET_DATA_CHANGED";
  /** 위젯 요약을 눌러 MainActivity를 여는 액션. */
  public static final String ACTION_OPEN = "dev.warage.paycal.action.WIDGET_OPEN";
  /** v0.5.3: 위젯 상태 줄([정상]/[휴무] 탭 직후 5초 안내)을 누르면 그 기록을 되돌리는 액션. */
  public static final String ACTION_UNDO = "dev.warage.paycal.action.WIDGET_UNDO";
  /** v0.5.7: 5초 되돌리기 창이 닫힌 뒤 위젯이 스스로 다시 그려 안내를 내리는 앱 내부 액션. */
  public static final String ACTION_UNDO_CHECK = "dev.warage.paycal.action.WIDGET_UNDO_CHECK";

  /** v0.5.0: 위젯 버튼 5초 중복 탭 방어 창(ms). */
  public static final long DUP_TAP_MS = 5000L;
  /** v0.5.3: 위젯 [정상]/[휴무] 탭 직후 그 기록을 되돌릴 수 있는 시간(ms). */
  public static final long UNDO_WINDOW_MS = 5000L;
  /** v0.4.9: 마지막 탭 안내 문장을 위젯에 보여 주는 시간(ms). 지나면 오늘 상태 안내로 돌아간다. */
  public static final long STATUS_SHOW_MS = 300_000L;
  /** v0.5.0: 위젯 상태 줄 글자 상한. */
  public static final int STATUS_MAX_CHARS = 80;
  /**
   * v0.5.1: 좁은 위젯 판정 기준(최소 폭 dp). 4×2 넓은 위젯(250dp)은 이 값 이상이라 [정상]·[휴무]까지
   * 보여 주고, 2×2 등 좁은 위젯(180~219dp)은 예상 실수령액·급여일 D-day만 간결하게 보여 준다.
   */
  public static final int COMPACT_WIDTH_DP = 220;

  /** 기존 앱 데이터 prefs 이름({@link PayStore#PREFS_APP})과 위젯 자체 상태 prefs 이름. */
  public static final String PREFS_WIDGET = "paycal_widget";
  /** 마지막 위젯 버튼 탭 시각(ms). */
  public static final String KEY_LAST_TAP_MS = "last_tap_ms";
  /** 마지막 탭 결과 안내 문장. */
  public static final String KEY_STATUS_TEXT = "status_text";
  /** 마지막 탭 결과 안내 시각(ms). */
  public static final String KEY_STATUS_AT = "status_at";
  /** MainActivity가 마지막으로 쓰던 기본 근무지 id(위젯 원탭 기록이 같은 근무지를 쓴다). */
  public static final String KEY_ACTIVE_WORKPLACE = "active_workplace_id";
  /** 위젯이 데이터를 바꿨음을 열려 있는 MainActivity에 알리는 앱 데이터 prefs 표시. */
  public static final String KEY_WIDGET_DIRTY = "widget_data_dirty";
  /** v0.5.3: 마지막 [정상]/[휴무] 탭이 바꾼 내용의 되돌리기 스냅샷(JSON, 5초 안에만 쓴다). */
  public static final String KEY_UNDO = "undo_payload";
  /** v0.5.3: 되돌리기 스냅샷이 만들어진 시각(ms). */
  public static final String KEY_UNDO_AT = "undo_at";
  /** v0.5.3: 되돌리기 대상 기록의 날짜(ISO) — 자정을 넘기면 되돌리지 않는다. */
  public static final String KEY_UNDO_DATE = "undo_date";
  /**
   * v0.5.3: 화면이 들고 있던 옛 사본이 위젯 되돌리기로 지워진 기록을 다시 저장하지 않도록, 아직
   * 화면에 반영하지 못한 되돌리기 스냅샷 목록(JSON 배열) — MainActivity.saveData의 합치기에서 소비한다.
   */
  public static final String KEY_PENDING_UNDO = "pending_undo";
  /** v0.5.3: 대기 목록에 남기는 되돌리기 스냅샷 최대 개수. */
  public static final int MAX_PENDING_UNDO = 4;
  /** v0.5.3: 상태 줄이 되돌리기 손잡이일 때 맨 앞에 붙는 안내. */
  public static final String UNDO_TIP = "탭하여 되돌리기";
  /** v0.5.3: 되돌리기 결과 문구. */
  public static final String UNDO_DONE = "기록을 되돌렸습니다";
  public static final String UNDO_EXPIRED = "되돌릴 수 있는 5초가 지났습니다";
  public static final String UNDO_NONE = "되돌릴 기록이 없습니다";
  public static final String UNDO_CONFLICT = "기록이 바뀌어 되돌릴 수 없습니다";

  public static final String KIND_NORMAL = "normal";
  public static final String KIND_OFF = "off";

  /** 오늘 기록 상태. */
  public static final int STATE_NONE = 0;
  public static final int STATE_NORMAL = 1;
  public static final int STATE_OFF = 2;
  public static final int STATE_LEAVE = 3;
  public static final int STATE_ABSENT = 4;

  /** 위젯이 그리는 한 벌의 문구. */
  public static final class Model {
    public String monthLabel = "";
    public String amount = "";
    public String dday = "";
    public String today = "";
    public String status = "";
    public String a11y = "";
    /** v0.5.1: 좁은 위젯용 TalkBack 문장 — 화면에 보이는 예상 실수령액·급여일 D-day만 읽는다. */
    public String a11yCompact = "";
    /** v0.5.2: 마지막 갱신 시각 짧은 표시 — 예: {@code 12/29 18:45 갱신}. */
    public String updated = "";
    /** v0.5.2: 넓은 위젯(4×2)의 전월 대비 한 줄 요약 — {@link MonthCompare#widgetLine} (예: {@code 전월 +124,500원 (+6.4%)}). */
    public String compare = "";
    /** v0.5.3: 전월 대비 증감 방향 — +1(늘음) · -1(줄음) · 0(같음·기록 없음). 위젯 단색 양수/음수 강조에 쓴다. */
    public int compareSign = 0;
    /** v0.5.3: 지금 상태 줄을 누르면 방금 탭한 기록을 되돌릴 수 있는지(5초 안). */
    public boolean canUndo = false;
    public int todayState = STATE_NONE;

    public boolean hasDday() {
      return dday != null && !dday.isEmpty();
    }
  }

  /** 위젯 버튼 탭 결과. */
  public static final class TapResult {
    public final boolean changed;
    public final boolean blocked;
    public final String message;
    /** v0.5.3: 성공한 기록의 되돌리기 스냅샷(실패·차단은 null). */
    public final HomeCalendar.Undo undo;

    TapResult(boolean changed, boolean blocked, String message) {
      this(changed, blocked, message, null);
    }

    TapResult(boolean changed, boolean blocked, String message, HomeCalendar.Undo undo) {
      this.changed = changed;
      this.blocked = blocked;
      this.message = message == null ? "" : message;
      this.undo = changed ? undo : null;
    }
  }

  /** v0.5.3: 위젯 상태 줄 되돌리기 결과. */
  public static final class UndoResult {
    public final boolean undone;
    public final String message;

    UndoResult(boolean undone, String message) {
      this.undone = undone;
      this.message = message == null ? "" : message;
    }
  }

  private static final String[] WEEKDAY_KO = {"월", "화", "수", "목", "금", "토", "일"};

  /**
   * v0.5.0/v0.5.2: 위젯에 보여 줄 이번 달 예상 실수령액·급여일 D-day·오늘 상태·안내 문장을 만든다.
   * v0.5.2: 마지막 갱신 시각({@link #updatedLabel})과 전월 대비 한 줄({@link MonthCompare#widgetLine})도
   * 같은 계산에서 만든다.
   *
   * @param lastStatus 마지막 버튼 탭 결과 문장(없으면 null/빈 값)
   * @param lastStatusAt 그 문장이 만들어진 시각(ms)
   * @param nowMs 지금 시각(ms) — 5분({@link #STATUS_SHOW_MS}) 안의 탭 결과만 보여 주고, 갱신 시각 표시에 쓴다
   */
  public static Model model(PayData data, LocalDate today, String lastStatus, long lastStatusAt, long nowMs) {
    return model(data, today, lastStatus, lastStatusAt, nowMs, ZoneId.systemDefault(), false);
  }

  /**
   * v0.5.2: 시간대를 지정하는 본체 — 기기 시간대 대신 고정 {@link ZoneId}로 갱신 시각을 만든다(테스트·재현용).
   */
  public static Model model(PayData data, LocalDate today, String lastStatus, long lastStatusAt, long nowMs,
      ZoneId zone) {
    return model(data, today, lastStatus, lastStatusAt, nowMs, zone, false);
  }

  /**
   * v0.5.3: 되돌리기 손잡이까지 정하는 본체 — {@code undoReady}가 참이면(방금 탭한 기록이 5초 안에
   * 되돌릴 수 있는 상태) 상태 줄을 누를 수 있게 {@link Model#canUndo}를 켜고 맨 앞에
   * {@link #UNDO_TIP} 안내를 붙인다.
   */
  public static Model model(PayData data, LocalDate today, String lastStatus, long lastStatusAt, long nowMs,
      ZoneId zone, boolean undoReady) {
    Model m = new Model();
    ZoneId z = zone == null ? ZoneId.systemDefault() : zone;
    LocalDate day = today == null ? LocalDate.now(z) : today;
    List<Workplace> workplaces = data == null ? new ArrayList<Workplace>() : data.workplaces;
    List<Shift> shifts = data == null ? new ArrayList<Shift>() : data.shifts;
    List<PayAdjustment> adjustments = data == null ? null : data.adjustments;

    LocalDate[] range = PayCycle.calendarMonth(day.getYear(), day.getMonthValue());
    PayCalculator.Result r = PayCalculator.calculate(workplaces, shifts, range[0], range[1], null,
        adjustments, PayAdjustment.monthKey(day.getYear(), day.getMonthValue()));
    long net = r == null ? 0L : Math.max(0L, r.net);
    m.monthLabel = day.getMonthValue() + "월 예상 실수령";
    m.amount = PayRules.won(net) + "원";
    PaydayCountdown pc = PaydayCountdown.nearest(workplaces, day);
    m.dday = pc == null ? "" : pc.badgeLabel();

    // v0.5.2: 바로 전 달의 같은 계산으로 전월 대비 한 줄(MonthCompare)을 만든다 — 넓은 위젯에 보여 준다.
    // v0.5.3: 같은 비교에서 증감 방향(compareSign)을 남겨 양수·음수 색 강조에 쓴다.
    LocalDate prevDay = day.minusMonths(1);
    LocalDate[] prevRange = PayCycle.calendarMonth(prevDay.getYear(), prevDay.getMonthValue());
    PayCalculator.Result prevResult = PayCalculator.calculate(workplaces, shifts, prevRange[0], prevRange[1], null,
        adjustments, PayAdjustment.monthKey(prevDay.getYear(), prevDay.getMonthValue()));
    MonthCompare.Summary compareSummary = MonthCompare.of(prevResult, r);
    m.compare = MonthCompare.widgetLine(compareSummary);
    m.compareSign = compareSummary.direction();
    m.updated = updatedLabel(day, nowMs, z);

    String iso = day.toString();
    List<Shift> dayShifts = new ArrayList<>();
    for (Shift s : shifts) if (s != null && iso.equals(s.date)) dayShifts.add(s);
    List<LeaveEntry> dayLeaves = data == null ? new ArrayList<LeaveEntry>() : data.leavesOn(iso);
    Shift work = HomeCalendar.firstWorkingShift(dayShifts);
    Shift leaveShift = HomeCalendar.firstLeaveShift(dayShifts);
    int absent = 0;
    int workCount = 0;
    for (Shift s : dayShifts) {
      if (s == null) continue;
      if (s.absent) absent++;
      else if (!s.isLeave()) workCount++;
    }
    String dateLabel = "오늘 " + day.getMonthValue() + "/" + day.getDayOfMonth() + " ("
        + WEEKDAY_KO[day.getDayOfWeek().getValue() - 1] + ")";

    if (work != null) {
      m.todayState = STATE_NORMAL;
      String tag = work.specialWork ? "특근 " : "정상 ";
      String time = work.timeLabel();
      if (workCount > 1) time = time + " 외 " + (workCount - 1) + "건";
      m.today = dateLabel + " · " + tag + time;
    } else if (leaveShift != null) {
      m.todayState = STATE_LEAVE;
      m.today = dateLabel + " · " + leaveShift.leaveLabel();
    } else if (absent > 0) {
      m.todayState = STATE_ABSENT;
      m.today = dateLabel + " · 결근";
    } else if (LeaveBalance.hasOffEntry(dayLeaves, iso)) {
      m.todayState = STATE_OFF;
      m.today = dateLabel + " · 휴무";
    } else if (!dayLeaves.isEmpty()) {
      m.todayState = STATE_LEAVE;
      m.today = dateLabel + " · " + dayLeaves.get(0).kindLabel();
    } else {
      m.todayState = STATE_NONE;
      m.today = dateLabel + " · 아직 기록 없음";
    }

    String guide;
    if (m.todayState == STATE_NORMAL) guide = "오늘은 이미 정상 근무가 기록되어 있습니다";
    else if (m.todayState == STATE_OFF) guide = "오늘은 이미 휴무로 기록되어 있습니다";
    else if (m.todayState == STATE_LEAVE) guide = "오늘은 휴가로 기록되어 있습니다 · 앱에서 확인하세요";
    else if (m.todayState == STATE_ABSENT) guide = "오늘은 결근으로 기록되어 있습니다 · 앱에서 수정하세요";
    else guide = "오늘 [정상] 또는 [휴무]를 눌러 바로 기록하세요";

    String status = sanitizeStatus(lastStatus);
    boolean statusShown = !status.isEmpty() && statusFresh(lastStatusAt, nowMs);
    if (statusShown) m.status = status;
    else m.status = guide;
    // v0.5.3: 5초 안(undoReady)이고 방금 탭 안내가 떠 있을 때만 상태 줄을 되돌리기 손잡이로 바꾼다.
    if (undoReady && statusShown) {
      m.canUndo = true;
      m.status = sanitizeStatus(UNDO_TIP + " · " + status);
    }

    StringBuilder compact = new StringBuilder();
    compact.append(m.monthLabel).append(' ').append(m.amount);
    if (m.hasDday()) compact.append(", 급여일 ").append(m.dday);
    if (m.updated != null && !m.updated.isEmpty()) compact.append(", ").append(m.updated);
    m.a11yCompact = compact.toString();
    StringBuilder a11y = new StringBuilder(m.a11yCompact);
    a11y.append(", ").append(m.today);
    if (m.compare != null && !m.compare.isEmpty()) a11y.append(", ").append(m.compare);
    a11y.append(", ").append(m.status);
    m.a11y = a11y.toString();
    return m;
  }

  /**
   * v0.5.2: 위젯 마지막 갱신 시각 짧은 표시 — {@code 12/29 18:45 갱신}.
   *
   * <ul>
   *   <li>날짜는 위젯을 그리는 날({@code today}, 없으면 지금 날짜)이고, 시:분은 {@code nowMs}를
   *       시간대({@code zone}, 없으면 기기 시간대)로 읽는다.</li>
   *   <li>{@code nowMs}가 0 이하이거나 2100년 이후(잘못된 시계 값)이면 시:분 없이 {@code 12/29 갱신}처럼 날짜만 보여 준다.</li>
   * </ul>
   */
  public static String updatedLabel(LocalDate today, long nowMs, ZoneId zone) {
    ZoneId z = zone == null ? ZoneId.systemDefault() : zone;
    LocalDate day = today == null ? LocalDate.now(z) : today;
    StringBuilder sb = new StringBuilder(16);
    sb.append(day.getMonthValue()).append('/').append(day.getDayOfMonth());
    int[] hm = timeOfDay(nowMs, z);
    if (hm != null) {
      sb.append(' ');
      if (hm[0] < 10) sb.append('0');
      sb.append(hm[0]).append(':');
      if (hm[1] < 10) sb.append('0');
      sb.append(hm[1]);
    }
    return sb.append(" 갱신").toString();
  }

  /** v0.5.2: nowMs를 시간대의 시:분으로 — 0 이하·2100년 이후·변환 실패는 null(시각 모름). */
  private static int[] timeOfDay(long nowMs, ZoneId zone) {
    if (nowMs <= 0L || nowMs > 4_102_444_800_000L) return null;
    try {
      LocalTime t = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalTime();
      return new int[] {t.getHour(), t.getMinute()};
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * v0.5.1: 위젯 최소 폭(dp)이 좁은 위젯인지 — 2×2 등은 예상 실수령액·급여일 D-day만 간결하게
   * 보여 주고, 4×2 등 넓은 위젯은 오늘 상태·[정상]·[휴무]·안내까지 보여 준다.
   * 폭을 모르면(0 이하·잘못된 값) 넓은 레이아웃을 쓴다.
   */
  public static boolean compactForWidth(int minWidthDp) {
    return minWidthDp > 0 && minWidthDp < COMPACT_WIDTH_DP;
  }

  /**
   * v0.5.1 감사: 입력 다이얼로그가 열려 있는 동안 위젯이 저장소에 남긴 기록을 화면이 들고 있던
   * 오래된 {@code data}에 합친다 — 화면이 옛 스냅샷으로 저장해 위젯 기록을 덮어쓰지 않게 한다.
   *
   * <ul>
   *   <li>위젯이 추가한 근무({@code id}가 data에 없음)와 휴무를 더한다.</li>
   *   <li>같은 근무가 그대로인데 위젯 [휴무]가 특근 표시만 켠 경우 그 표시를 옮긴다.
   *       (시각·휴게·결근이 다르면 화면에서 편집한 내용을 우선해 건드리지 않는다.)</li>
   * </ul>
   *
   * @return 합친 항목 수
   */
  public static int mergeExternal(PayData data, PayData fresh) {
    if (data == null || fresh == null) return 0;
    int merged = 0;
    for (Shift s : fresh.shifts) {
      if (s == null || s.id == null || s.id.isEmpty()) continue;
      Shift mine = data.shift(s.id);
      if (mine == null) {
        data.shifts.add(s.copy());
        merged++;
      } else if (!mine.specialWork && s.specialWork
          && mine.startMin == s.startMin && mine.endMin == s.endMin
          && mine.breakMinutes == s.breakMinutes && mine.absent == s.absent
          && (mine.date == null ? s.date == null : mine.date.equals(s.date))) {
        mine.specialWork = true;
        merged++;
      }
    }
    for (LeaveEntry e : fresh.leaves) {
      if (e == null || e.id == null || e.id.isEmpty()) continue;
      if (data.leave(e.id) == null) {
        data.leaves.add(e.copy());
        merged++;
      }
    }
    return merged;
  }

  /** v0.5.0: 마지막 탭 안내 시각이 지금부터 {@link #STATUS_SHOW_MS} 안인지(시계 역행·0 이하는 버림). */
  public static boolean statusFresh(long statusAtMs, long nowMs) {
    return statusAtMs > 0L && nowMs >= statusAtMs && nowMs - statusAtMs < STATUS_SHOW_MS;
  }

  /** v0.5.0/v0.5.2: 위젯 상태 줄 정리 — 제어·ANSI·FORMAT 문자 제거(cleanText), 줄바꿈·탭·연속 공백을
   * 공백 하나로 접고 앞뒤 공백 제거, 80자 상한(서로게이트 안전). v0.5.2 감사: 예전
   * {@code while (s.contains("  ")) s.replace(…)}는 공백이 많은 긴 값에서 O(n²)이었다 — 한 번 훑는 선형으로 바꾸고
   * 80자를 넘으면 거기서 멈춘다. */
  public static String sanitizeStatus(String raw) {
    if (raw == null) return "";
    String cleaned = AppUpdater.cleanText(raw);
    StringBuilder sb = new StringBuilder(Math.min(cleaned.length(), STATUS_MAX_CHARS + 16));
    boolean lastSpace = false;
    for (int i = 0; i < cleaned.length(); i++) {
      char c = cleaned.charAt(i);
      if (c == '\n' || c == '\r' || c == '\t' || c == ' ') {
        if (!lastSpace && sb.length() > 0) sb.append(' ');
        lastSpace = true;
      } else {
        sb.append(c);
        lastSpace = false;
        if (sb.length() > STATUS_MAX_CHARS) break;
      }
    }
    String s = sb.toString().trim();
    if (s.length() <= STATUS_MAX_CHARS) return s;
    int cut = STATUS_MAX_CHARS - 1;
    if (cut > 0 && Character.isHighSurrogate(s.charAt(cut - 1))) cut--;
    return s.substring(0, Math.max(0, cut)) + "\u2026";
  }

  /**
   * v0.5.0: 위젯 버튼 5초 중복 탭 방어. 마지막 처리 시각에서 5초({@link #DUP_TAP_MS}) 안이면 참.
   * 시계가 뒤로 간 경우(now &lt; last)와 0·음수 값은 막지 않는다.
   */
  public static boolean blockedByCooldown(long nowMs, long lastTapMs) {
    if (lastTapMs <= 0L || nowMs <= 0L) return false;
    if (nowMs < lastTapMs) return false;
    return nowMs - lastTapMs < DUP_TAP_MS;
  }

  /**
   * v0.5.0: 위젯 [정상]·[휴무] 원탭 기록. 기존 {@link HomeCalendar#addNormal}·{@link HomeCalendar#addOff}를
   * 그대로 쓰고, 5초 안의 중복 탭은 아무것도 바꾸지 않고 {@code blocked=true}로 돌려준다.
   *
   * @param kind {@link #KIND_NORMAL} 또는 {@link #KIND_OFF}
   * @param workplaceId 마지막으로 쓰던 기본 근무지(없거나 보관됐으면 첫 비보관 근무지)
   */
  public static TapResult handleTap(PayData data, LocalDate today, String kind, String workplaceId,
      long nowMs, long lastTapMs) {
    if (data == null || today == null) return new TapResult(false, false, "기록할 수 없습니다");
    boolean normal = KIND_NORMAL.equals(kind);
    boolean off = KIND_OFF.equals(kind);
    if (!normal && !off) return new TapResult(false, false, "알 수 없는 요청입니다");
    if (blockedByCooldown(nowMs, lastTapMs)) {
      return new TapResult(false, true, "방금 눌렀습니다 · 5초 뒤에 다시 눌러 주세요");
    }
    String wid = HomeCalendar.quickWorkplaceId(data.workplaces, workplaceId);
    if (wid == null) return new TapResult(false, false, "먼저 근무지를 추가해 주세요");
    HomeCalendar.QuickResult qr = normal
        ? HomeCalendar.addNormal(data, today.toString(), wid)
        : HomeCalendar.addOff(data, today.toString(), wid);
    if (qr == null || !qr.ok) {
      return new TapResult(false, false, qr == null ? "기록할 수 없습니다" : qr.message);
    }
    return new TapResult(true, false, qr.message, qr.undo);
  }

  // ---------------------------------------------------------------- v0.5.3 위젯 기록 되돌리기(Undo)

  /**
   * v0.5.3: 지금 이 순간 그 기록을 되돌릴 수 있는지 — 탭 시각에서 {@link #UNDO_WINDOW_MS}(5초) 안이고,
   * 같은 날의 기록이어야 한다. 시각이 0 이하·시계 역행·자정을 넘긴 기록은 거절한다.
   */
  public static boolean undoAvailable(long undoAtMs, long nowMs, String undoDate, LocalDate today) {
    if (undoAtMs <= 0L || nowMs <= 0L || nowMs < undoAtMs) return false;
    if (nowMs - undoAtMs >= UNDO_WINDOW_MS) return false;
    return today != null && undoDate != null && undoDate.equals(today.toString());
  }

  /**
   * v0.5.7: 되돌리기 창이 닫힌 뒤 위젯을 다시 그리기까지 남은 시간(ms).
   *
   * <ul>
   *   <li>{@code undoAtMs <= 0} 또는 {@code nowMs <= 0}(시계 모름)이면 0 — 예약을 걸지 않는다.</li>
   *   <li>시계가 뒤로 갔으면(now &lt; undoAt) 창 길이 {@link #UNDO_WINDOW_MS}를 돌려줌으로써
   *       안내가 너무 일찍 사라지지 않게 한다.</li>
   *   <li>창이 이미 닫혔으면(경과 ≥ 5초) 0.</li>
   * </ul>
   */
  public static long undoRefreshDelayMs(long undoAtMs, long nowMs) {
    if (undoAtMs <= 0L || nowMs <= 0L) return 0L;
    if (nowMs < undoAtMs) return UNDO_WINDOW_MS;
    long left = UNDO_WINDOW_MS - (nowMs - undoAtMs);
    return left > 0L ? left : 0L;
  }

  /**
   * v0.5.7: 저장된 되돌리기 스냅샷을 지워도 되는지 — 스냅샷이 비었으면 false(지울 것 없음),
   * 시각이 없으면 손상된 값으로 보고 true, 아직 5초 창 안이고 날짜가 같으면 false(아직 유효).
   */
  public static boolean shouldClearUndo(
      String undoPayload, long undoAtMs, long nowMs, String undoDate, LocalDate today) {
    if (undoPayload == null || undoPayload.isEmpty()) return false;
    if (undoAtMs <= 0L) return true;
    // v0.5.7 감사: 시계가 뒤로 간 경우(now < undoAt)에는 창이 아직 안 닫혔을 수 있으므로 지우지 않는다.
    if (nowMs <= 0L || nowMs < undoAtMs) return false;
    return !undoAvailable(undoAtMs, nowMs, undoDate, today);
  }

  /**
   * v0.5.3: 위젯 상태 줄을 눌렀을 때의 되돌리기. 성공하면 바꾼 내용을 그대로 되돌리고
   * {@link UndoResult#undone}가 참이다. 5초가 지났거나 날짜가 바뀌었거나 기록이 그 사이 다른 경로로
   * 바뀌었으면(HomeCalendar.undo의 경합 보호) 아무것도 바꾸지 않고 안내 문장만 돌려준다.
   */
  public static UndoResult handleUndo(PayData data, LocalDate today, String undoPayload, long undoAtMs,
      String undoDate, long nowMs) {
    if (data == null || today == null) return new UndoResult(false, "되돌릴 수 없습니다");
    if (undoPayload == null || undoPayload.isEmpty() || undoAtMs <= 0L) return new UndoResult(false, UNDO_NONE);
    if (!undoAvailable(undoAtMs, nowMs, undoDate, today)) return new UndoResult(false, UNDO_EXPIRED);
    HomeCalendar.Undo undo = decodeUndo(undoPayload);
    if (undo == null) return new UndoResult(false, UNDO_NONE);
    if (!HomeCalendar.undo(data, undo)) return new UndoResult(false, UNDO_CONFLICT);
    return new UndoResult(true, UNDO_DONE);
  }

  /**
   * v0.5.3: {@link HomeCalendar.Undo}를 위젯 prefs에 남길 JSON 문자열로 직렬화한다. 되돌릴 것이 없으면 빈 문자열.
   * 위젯이 만드는 되돌리기는 [정상]이 추가한 근무, [휴무]가 추가한 휴무와 특근 표시뿐이지만 기존 Undo의
   * 바꾼 근무(changedShift) 필드까지 그대로 담는다.
   */
  public static String encodeUndo(HomeCalendar.Undo undo) {
    if (undo == null || !undo.canUndo()) return "";
    List<String> marked = new ArrayList<>();
    if (undo.markedShiftIds != null) {
      for (String id : undo.markedShiftIds) if (isSafeId(id) && marked.size() < 32) marked.add(id);
    }
    return Json.obj(
        "addedShift", undo.addedShiftId == null ? "" : undo.addedShiftId,
        "addedLeave", undo.addedLeaveId == null ? "" : undo.addedLeaveId,
        "changedShift", undo.changedShiftId == null ? "" : undo.changedShiftId,
        "marked", marked,
        "prevEnd", undo.prevEndMin,
        "prevBreak", undo.prevBreakMinutes,
        "prevSpecial", undo.prevSpecialWork,
        "hasNew", undo.hasNewState,
        "newStart", undo.newStartMin,
        "newEnd", undo.newEndMin,
        "newBreak", undo.newBreakMinutes,
        "newSpecial", undo.newSpecialWork);
  }

  /**
   * v0.5.3: 위젯 prefs에 저장한 되돌리기 스냅샷을 읽는다. 손상·조작된 값(비객체·타입 불일치·범위 밖 정수·
   * 이상한 id·2KB 초과)은 null로 거절한다 — 위젯 prefs는 백업·복원 도구나 손상 XML로도 바뀔 수 있다.
   */
  public static HomeCalendar.Undo decodeUndo(String raw) {
    if (raw == null) return null;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > 2048) return null;
    try {
      Map<String, Object> m = Json.parseObject(text);
      if (m == null) return null;
      HomeCalendar.Undo u = new HomeCalendar.Undo();
      u.addedShiftId = safeId(m.get("addedShift"));
      u.addedLeaveId = safeId(m.get("addedLeave"));
      u.changedShiftId = safeId(m.get("changedShift"));
      Object marked = m.get("marked");
      if (marked instanceof List) {
        for (Object o : (List<?>) marked) {
          if (u.markedShiftIds.size() >= 32) break;
          String id = safeId(o);
          if (!id.isEmpty()) u.markedShiftIds.add(id);
        }
      }
      Integer prevEnd = boundedInt(m.get("prevEnd"), 0, 2879);
      Integer prevBreak = boundedInt(m.get("prevBreak"), 0, 1440);
      Integer newStart = boundedInt(m.get("newStart"), 0, 2879);
      Integer newEnd = boundedInt(m.get("newEnd"), 0, 2879);
      Integer newBreak = boundedInt(m.get("newBreak"), 0, 1440);
      Boolean prevSpecial = boolOrNull(m.get("prevSpecial"));
      Boolean hasNew = boolOrNull(m.get("hasNew"));
      Boolean newSpecial = boolOrNull(m.get("newSpecial"));
      if (prevEnd == null || prevBreak == null || newStart == null || newEnd == null || newBreak == null
          || prevSpecial == null || hasNew == null || newSpecial == null) return null;
      u.prevEndMin = prevEnd;
      u.prevBreakMinutes = prevBreak;
      u.prevSpecialWork = prevSpecial;
      u.hasNewState = hasNew;
      u.newStartMin = newStart;
      u.newEndMin = newEnd;
      u.newBreakMinutes = newBreak;
      u.newSpecialWork = newSpecial;
      return u.canUndo() ? u : null;
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * v0.5.3: 화면의 옛 사본이 다시 저장하지 않도록 대기 중인 되돌리기 스냅샷 목록을 읽는다.
   * JSON 문자열 배열만, 각 항목은 유효한 스냅샷·2KB 이하·최대 {@link #MAX_PENDING_UNDO}개.
   */
  public static List<String> pendingUndos(String raw) {
    List<String> out = new ArrayList<>();
    if (raw == null) return out;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > 8192) return out;
    try {
      Object root = Json.parse(text);
      if (!(root instanceof List)) return out;
      for (Object o : (List<?>) root) {
        if (out.size() >= MAX_PENDING_UNDO) break;
        if (!(o instanceof String)) continue;
        String s = (String) o;
        if (!s.isEmpty() && s.length() <= 2048 && decodeUndo(s) != null) out.add(s);
      }
    } catch (RuntimeException e) {
      return new ArrayList<>();
    }
    return out;
  }

  /** v0.5.3: 대기 중인 되돌리기 목록에 새 스냅샷을 더한다(최대 {@link #MAX_PENDING_UNDO}개, 오래된 것부터 버림). */
  public static String appendPendingUndo(String raw, String undoPayload) {
    List<String> list = pendingUndos(raw);
    if (undoPayload == null || undoPayload.isEmpty() || decodeUndo(undoPayload) == null) {
      return list.isEmpty() ? "" : Json.value(list);
    }
    list.add(undoPayload);
    while (list.size() > MAX_PENDING_UNDO) list.remove(0);
    return Json.value(list);
  }

  private static boolean isSafeId(String id) {
    if (id == null || id.isEmpty() || id.length() > 64) return false;
    for (int i = 0; i < id.length(); i++) {
      char c = id.charAt(i);
      boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-';
      if (!ok) return false;
    }
    return true;
  }

  private static String safeId(Object o) {
    return o instanceof String && isSafeId((String) o) ? (String) o : "";
  }

  private static Integer boundedInt(Object o, int lo, int hi) {
    if (!(o instanceof Number)) return null;
    double d = ((Number) o).doubleValue();
    if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d)) return null;
    if (d < lo || d > hi) return null;
    return (int) d;
  }

  private static Boolean boolOrNull(Object o) {
    return o instanceof Boolean ? (Boolean) o : null;
  }
}
