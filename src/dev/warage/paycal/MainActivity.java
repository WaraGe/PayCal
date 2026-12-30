// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.0.5 — 근무시간 · 시급 · 주휴수당 캘린더.
// UI: PadFont/PadCTS/NextStop 계열의 Liquid Glass 프레임(단색 무채색 배경, 플로팅 독, 불투명 다이얼로그).
package dev.warage.paycal;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MainActivity extends Activity {
  private static final String TAB_CALENDAR = "calendar";
  private static final String TAB_PAY = "pay";
  private static final String TAB_SCAN = "scan";
  private static final String TAB_SETTINGS = "settings";
  private static final String[] TABS = {TAB_CALENDAR, TAB_PAY, TAB_SCAN, TAB_SETTINGS};
  private static final int[] TAB_ICONS = {
    R.drawable.op_ic_calendar, R.drawable.op_ic_payments, R.drawable.op_ic_photo, R.drawable.op_ic_settings
  };
  private static final String[] TAB_LABELS = {"캘린더", "급여·통계", "스캔", "설정"};

  private static final String PREFS_APP = PayStore.PREFS_APP;
  private static final String KEY_CLOCKIN_AT = "clockin_at";
  private static final String KEY_CLOCKIN_WORKPLACE = "clockin_workplace";

  private static final int REQ_CSV_SAVE = 6101;
  private static final int REQ_JSON_SAVE = 6102;
  private static final int REQ_JSON_OPEN = 6103;
  private static final int REQ_SCAN_CAMERA = 6104;
  private static final int REQ_SCAN_GALLERY = 6105;
  /** v0.3.1: 예상 급여명세서 PNG를 SAF로 저장하는 창. */
  private static final int REQ_PAYSLIP_SAVE = 6106;
  /** v0.0.6: SAF 저장을 기다리는 글을 잠시 두는 캐시 파일 이름. */
  private static final String PENDING_EXPORT_FILE = "pending_export.txt";
  /** v0.3.1: SAF 저장을 기다리는 예상 급여명세서 PNG 바이트를 잠시 두는 캐시 파일 이름. */
  private static final String PENDING_PAYSLIP_FILE = "pending_payslip.png";
  /** v0.1.4: 스캔 탭에 첨부한 사진 바이트의 임시 사본(앱 전용 cacheDir). 테마 전환·재생성에도 사진을 되살린다. */
  private static final String SCAN_CACHE_FILE = "scan_photo.bin";
  /** v0.0.9: 재생성용 입력 초안(Bundle)에 담는 한 칸 글자 상한(메모 거대 붙여넣기로 Bundle이 커지는 것 방지). */
  private static final int MAX_DRAFT_CHARS = 64 * 1024;

  private static final String[] WEEKDAY_KO = {"일", "월", "화", "수", "목", "금", "토"};
  private static final String[] WEEKDAY_MON_KO = {"월", "화", "수", "목", "금", "토", "일"};

  // ---- state
  private String tab = TAB_CALENDAR;
  private int lastRenderedTabIndex = 0;
  private boolean animateIndicator;
  private boolean scrollToTopNext;
  private int pendingScrollY;

  private PayData data;
  private int year, month;          // 달력에 보이는 달
  /** v0.2.6: 달력 급여 모드 필터 — "" 전체 / "HOURLY" 알바 / "SALARY" 정직원. 둘 다 있을 때만 전환 칩을 보여 준다. */
  private String modeFilter = "";
  /** v0.1.3: 달력에서 마지막으로 누른 날짜(선택 테두리·+ 추가 기본 날짜). ISO yyyy-MM-dd, 없으면 "". */
  private String selectedDate = "";
  private int payYear, payMonth;    // 급여 탭의 정산 월
  private String payFilter = "";    // "" = 전체
  private String activeWorkplaceId = "";
  /** v0.0.8: 급여·통계 탭 근무 기록 검색어(회전·재생성에도 유지). */
  private String shiftSearchQuery = "";
  /** v0.3.3: 근무 기록 검색 바로 필터 칩 — 전체/연장/특근/야간/휴무·휴가/메모(회전·재생성에도 유지). */
  private String shiftSearchFilter = ShiftSearch.FILTER_ALL;
  /** v0.3.6: PERIOD TOTALS 카드 보기 모드 — "recent6"(최근 6개월) / "year"(연간 누적 요약). 회전·재생성에도 유지. */
  private String periodTotalsView = "recent6";
  /** v0.3.6: 연간 누적 요약에서 고른 해(0이면 정산 월 연도). */
  private int yearSummaryYear = 0;
  /** v0.2.7: 설정 탭에서 지금 펼쳐 둔 묶음 id(빈 값 = 모두 접힘). render·테마 전환·회전에도 유지된다. */
  private String expandedSettingsGroup = SettingsGroups.NONE;
  /** v0.0.8: 검색 결과를 카드 안에서만 새로 그리는 컨테이너와 입력칸. */
  private EditText shiftSearchEdit;
  private LinearLayout shiftSearchResults;

  // 타이머
  private TextView timerClockView;
  private TextView timerPayView;
  private TextView timerStatusView;
  /** v0.3.3: 달력 탭 한 줄 실시간 수당 배지(출근 중일 때만). */
  private TextView livePayView;

  // 문서 스캔
  private Bitmap scanBitmap;
  private String scanNote;
  private String scanMessage;
  private boolean scanMessageError;
  // v0.1.1: 사진 글자 읽기(OCR) — 기기 안 Tesseract 기본 + 선택형 본인 Gemini API 키 모드
  private boolean ocrBusy;
  /** 읽는 중인 모드: "local"(기기 안 Tesseract) / "gemini"(본인 Gemini API). */
  private String ocrBusyMode;
  /** 마지막 OCR 결과·오류 안내(키 값은 절대 담지 않는다). */
  private String ocrStatus;
  private boolean ocrStatusError;
  /** v0.1.1: 사진이 바뀌면(새 사진 첨부·지우기) 그 전에 시작한 OCR 결과를 버리기 위한 번호. */
  private int scanPhotoSeq;
  private final java.util.concurrent.ExecutorService ocrExecutor = java.util.concurrent.Executors.newSingleThreadExecutor();
  private String pendingCsvText;
  private String pendingJsonText;
  /**
   * v0.0.6: SAF(시스템 파일 저장창)를 띄운 사이 보낼 내용의 종류("csv" / "json").
   * 내용 자체는 Bundle이 아니라 cacheDir/pending_export.txt에 둔다 — 근무 5,000건 백업 JSON은
   * 660KB가 넘어 onSaveInstanceState Bundle에 넣으면 TransactionTooLargeException으로 죽는다.
   */
  private String pendingExportKind;
  /** v0.1.0: SAF 파일 저장 성공 안내(내보낸 건수·근무지 수 요약). 회전·재생성에도 유지하고 복원하면 지운다. */
  private String exportNotice;
  private String clipboardDocText;
  private String clipboardDocSummary;
  private String pendingSharedText;

  // 아이콘
  private String iconChoice = IconChoice.DEFAULT_ID;
  private String iconNotice;
  private String iconProblem;

  // 업데이트
  private boolean updateBusy;
  private boolean updateChecking;
  /** v0.5.7: [다운로드 취소] 버튼을 보여 줄지 — 다운로드 중일 때만 참. */
  private boolean updateDownloading;
  /** v0.5.7: 취소 요청을 이미 눌렀다 — 버튼 비활성·"취소하는 중…" 표시. */
  private boolean updateCancelRequested;
  private String updateBusyText = "";
  private String updateNotice;
  private boolean updateNoticeError;

  private final Handler main = new Handler(Looper.getMainLooper());
  private FrameLayout frame;
  private ScrollView scroll;
  private boolean resumed;
  /** v0.2.1: 마지막으로 화면을 그린 날짜 — 다른 앱에 다녀오는 사이 날짜가 바뀌면(자정) '오늘' 표시를 다시 그린다. */
  private LocalDate lastRenderedDay;

  // v0.0.5: 다이얼로그 수명·중복 방지·재생성 보존
  /** 지금 떠 있는 불투명 다이얼로그(한 번에 하나). 새 다이얼로그를 열면 먼저 닫는다. */
  private Dialog activeDialog;
  /** 날짜 상세 다이얼로그와 그 날짜(재생성 후 같은 날짜 상세를 다시 연다). */
  private Dialog dayDialogRef;
  private String openDayDialogDate;
  /** 근무 편집 다이얼로그와 입력칸 캐처(재생성 후 입력칸을 그대로 되살린다). */
  private Dialog shiftEditorDialogRef;
  private ShiftDraftCapture shiftDraftCapture;
  /** 자동 업데이트 안내가 다른 다이얼로그 뒤에 밀렸을 때 닫힌 뒤에 띄울 릴리스. */
  private AppUpdater.ReleaseInfo deferredUpdateDialog;
  /** v0.0.8: 열린 다이얼로그를 새 팔레트로 다시 그리는 방법(야간/주간 모드 전환 때 즉시 재적용). */
  private Runnable activeDialogRebuilder;
  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 · PadRemote v0.1.40 패리티): 화면에 떠 있는 [되돌리기] 확인 창의
   * 종류("check" / "download" / ""). 화면 재생성(onSaveInstanceState "undoDialog") 뒤 이어 다시 띄운다.
   */
  private String undoDialogKind = "";
  /** v0.6.9: 다이얼로그가 어떤 경로로 닫힐 때(버튼·뒤로 가기·바깥 탭·다른 창으로 교체) 한 번 실행할 훅. */
  private Runnable dialogDismissHook;
  /** 마지막으로 본 야간 모드 비트(설정 변경 때 다이얼로그 색이 낡지 않게 닫을지 판단). */
  private int lastNightMode;
  /** v0.3.0: 마지막으로 반영한 시스템 글꼴 배율·밀도 — onConfigurationChanged에서 바뀜을 감지한다. */
  private float lastFontScale = 1f;
  private float lastDensity = 1f;
  /** v0.3.0: UPDATE 카드의 진행 줄 TextView — 내려받기 중에는 화면을 다시 그리지 않고 이 줄 글자만 바꿔 퍼센트를 보여 준다. */
  private TextView updateBusyView;
  /** v0.6.0: UPDATE 카드의 단색 가로 진행 막대(다운로드 중에만 표시) — render() 시작에서 비운다. */
  private ProgressBar updateBarView;
  /**
   * v0.6.2 (PadCTS v1.3.15 parity): TalkBack에게 마지막으로 알린 진행 낭독 버킷 — 이 값이 바뀔
   * 때만 진행 줄 contentDescription을 바꿔 64 KB 조각마다 읽지 않게 한다.
   */
  private int updateAnnounceBucket = -1;
  /** v0.1.2: 열린 날짜·시간 피커 다이얼로그. v0.2.3부터 앱이 직접 그리는 커스텀 피커다. 닫히거나 종료할 때 참조를 비운다. */
  private Dialog pickerDialog;
  /**
   * v0.4.4: 원탭 기록 직후 잠깐 보이는 [되돌리기] 막대 — 방금 추가한 정상 근무·연장·휴무를 정확히 되돌린다.
   * 화면을 다시 그리거나(다른 조작·날짜 탭) 5초가 지나면 사라지고, 그 뒤에는 되돌릴 수 없다.
   */
  private HomeCalendar.Undo pendingUndo;
  private View undoBar;
  /** v0.4.4: 되돌리기 막대가 보이는 시간(ms). */
  private static final long UNDO_SHOW_MS = 5000L;

  // v0.5.0: 홈 화면 위젯 원탭 기록을 열려 있는 화면에 바로 반영하는 앱 내부 브로드캐스트 수신기.
  private BroadcastReceiver widgetDataReceiver;
  private boolean widgetReceiverRegistered;

  /** 근무 편집 입력칸을 인스턴스 상태용 Bundle로 뽑는다. */
  private interface ShiftDraftCapture {
    Bundle capture();
  }

  // v0.4.6 (NextStop v0.1.22·PadCTS v1.3.0 교차 패치): 입력 초안 보존
  /** 메인 계산기 입력칸(연봉·퇴직금·목표 실수령·시급 환산)의 정수/소수·금액 초안. 다시 그리기·재생성에도 복원한다. */
  private final java.util.HashMap<String, NumberInput.Draft> calcIntDrafts = new java.util.HashMap<>();
  private final java.util.HashMap<String, MoneyInput.Draft> calcMoneyDrafts = new java.util.HashMap<>();
  /** onSaveInstanceState에서 되살린 계산기 초안 원문 — 다음 그리기 때 해당 칸이 가져간다. */
  private final java.util.HashMap<String, String> calcDraftsRestored = new java.util.HashMap<>();
  /** 열린 입력 폼(추가 지급·차감, 근무지, 스캔 확인)의 입력 초안 캐처 — 테마 전환·재생성 때 복원한다. */
  private interface FormDraftCapture {
    Bundle capture();
  }
  private FormDraftCapture activeDialogFormDraft;
  /** 테마/모드 전환·재생성 뒤 다시 여는 폼에 넣어 줄 초안 Bundle. */
  private Bundle formDraftToRestore;

  // ---------------------------------------------------------------- lifecycle

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(base);
    applyOverrideConfiguration(ThemePreference.override(base));
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    frame = new FrameLayout(this);
    // v0.4.1: 순수 단색 캔버스(#FFFFFF 라이트 / #000000 다크) + 표면 단차 + 헤어라인. 그라데이션·오브 없음.
    frame.setBackgroundColor(ink(R.color.op_background));
    if (Build.VERSION.SDK_INT >= 30) {
      frame.setOnApplyWindowInsetsListener((v, insets) -> {
        android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        // v0.2.9: 검색·입금액 입력칸에 키보드(IME)가 올라오면 화면 아래 패딩을 키보드 높이만큼 늘려
        // 입력칸이 키보드에 가리지 않게 한다(스크롤로 위로 올릴 수 있다).
        android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
        v.setPadding(b.left, b.top, b.right, Math.max(b.bottom, ime.bottom));
        return insets;
      });
    }
    setContentView(frame);

    LocalDate today = LocalDate.now();
    year = today.getYear();
    month = today.getMonthValue();
    payYear = year;
    payMonth = month;

    if (state != null) {
      tab = normalizeTab(state.getString("tab"));
      lastRenderedTabIndex = tabIndex(tab);
      year = state.getInt("year", year);
      month = state.getInt("month", month);
      selectedDate = state.getString("selectedDate", "");
      modeFilter = normalizeModeFilter(state.getString("modeFilter", ""));
      if (parseDateInput(selectedDate) == null) selectedDate = "";
      payYear = state.getInt("payYear", payYear);
      payMonth = state.getInt("payMonth", payMonth);
      payFilter = state.getString("payFilter", "");
      periodTotalsView = normalizePeriodTotalsView(state.getString("periodTotalsView"));
      yearSummaryYear = Math.max(0, Math.min(YearSummary.MAX_YEAR, state.getInt("yearSummaryYear", 0)));
      expandedSettingsGroup = SettingsGroups.normalize(state.getString("expandedSettingsGroup", ""));
      shiftSearchQuery = state.getString("shiftQuery", "");
      shiftSearchFilter = ShiftSearch.normalizeFilter(state.getString("shiftFilter", ShiftSearch.FILTER_ALL));
      if (shiftSearchFilter.isEmpty()) shiftSearchFilter = ShiftSearch.FILTER_ALL;
      // v0.5.2: 업데이트 확인 기록 성공/실패 필터 — 화면 재생성에도 유지한다.
      updateHistoryFilter = UpdateHistory.normalizeFilter(state.getString("updateHistoryFilter", UpdateHistory.FILTER_ALL));
      // v0.6.3: 다운로드 기록 성공/실패 필터 선택도 화면 재생성 뒤 이어 간다.
      downloadHistoryFilter = DownloadHistory.normalizeFilter(state.getString("downloadHistoryFilter", DownloadHistory.FILTER_ALL));
      // v0.6.9 (PadGuard v0.3.14 패리티): 떠 있던 [되돌리기] 확인 창 종류 — "check"·"download"만 받는다.
      String undoKind = state.getString("undoDialog", "");
      undoDialogKind = "check".equals(undoKind) || "download".equals(undoKind) ? undoKind : "";
      activeWorkplaceId = state.getString("activeWorkplaceId", "");
      iconNotice = state.getString("iconNotice");
      iconProblem = state.getString("iconProblem");
      updateNotice = state.getString("updateNotice");
      updateNoticeError = state.getBoolean("updateNoticeError", false);
      scanNote = state.getString("scanNote");
      scanMessage = state.getString("scanMessage");
      scanMessageError = state.getBoolean("scanMessageError", false);
      ocrStatus = state.getString("ocrStatus");
      ocrStatusError = state.getBoolean("ocrStatusError", false);
      // v0.0.3: 파일 저장 창(SAF)을 띄운 사이 화면이 재생성돼도 보낼 텍스트를 잃지 않는다.
      // v0.0.6: 작은 종류 표시만 상태에 담고 내용은 캐시 파일에서 다시 읽는다(대용량 Bundle 방지).
      pendingExportKind = state.getString("pendingExportKind");
      exportNotice = state.getString("exportNotice");
      pendingCsvText = state.getString("pendingCsvText");
      pendingJsonText = state.getString("pendingJsonText");
      pendingScrollY = state.getInt("scrollY", 0);
      // v0.0.5: 화면이 재생성돼도 열어 둔 날짜 상세·근무 편집 입력칸을 잃지 않는다.
      openDayDialogDate = state.getString("dayDialogDate");
      shiftEditorDraftToRestore = state.getBundle("shiftEditorDraft");
      // v0.4.6: 계산기 입력칸·열린 폼의 입력 초안 복원
      Bundle calcDrafts = state.getBundle("calcDrafts");
      if (calcDrafts != null) {
        for (String key : calcDrafts.keySet()) {
          String raw = calcDrafts.getString(key);
          if (key != null && raw != null) calcDraftsRestored.put(key, raw);
        }
      }
      formDraftToRestore = state.getBundle("formDraft");
    }
    // v0.0.9: SAF 흐름 없이 새로 시작(state null)했거나, 상태를 되살렸어도 대기 중인 내보내기가 없으면
    // 지난번에 남은 대기 내보내기 파일(급여 데이터 포함)을 정리한다. 대기 중(csv/json)이면 결과를 기다린다.
    cleanupStalePendingExport();
    data = PayStore.load(storage());
    if (!payFilter.isEmpty() && data.workplace(payFilter) == null) payFilter = "";
    lastNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
    lastFontScale = getResources().getConfiguration().fontScale;
    lastDensity = getResources().getDisplayMetrics().density;
    // v0.5.0: 새로 시작했을 때(상태 없음) 마지막으로 쓰던 기본 근무지를 되살린다 — 홈 화면 위젯의
    // [정상]·[휴무] 원탭 기록도 같은 근무지를 쓴다.
    if (state == null) {
      String savedWid = SafePrefs.getString(appPrefs().getAll(), PayWidget.KEY_ACTIVE_WORKPLACE, "");
      if (savedWid != null && !savedWid.isEmpty() && data.workplace(savedWid) != null) activeWorkplaceId = savedWid;
    }
    if (activeWorkplaceId == null || data.workplace(activeWorkplaceId) == null) {
      activeWorkplaceId = data.workplaces.isEmpty() ? "" : data.workplaces.get(0).id;
    }
    // v0.6.10 감사: 저장·되살림된 활성 근무지가 보관 목록에 남아 있으면 보관하지 않은 첫 근무지로 옮긴다.
    ensureActiveWorkplaceOpen();
    iconChoice = LauncherIcons.selected(this);
    LauncherIcons.sync(this);

    handleIncomingShare(getIntent());
    // v0.0.8: 지난번에 남은 오래된 업데이트 APK·중단된 쓰기 조각(.part)을 정리한다(대기 중인 검증 APK는 유지, 다운로드 중이면 건너뜀).
    UpdateCenter.cleanupStaleApks(this);
    // v0.5.4 (PadFont v1.3.7·PadCTS v1.3.8 교차 패치): 허용 목록 밖의 고아·손상 아코디언 pref를 한 번 정리한다.
    cleanOrphanAccordionPrefs();
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티): 기억해 둔
    // 확인·다운로드 기록 필터를 시작 시 1회 정리(손상·미지·앞뒤 공백 이전)하고, 새로 시작할 때(state 없음)
    // 저장된 선택을 되살린다. 화면 재생성(state 있음)은 Bundle 복원 값을 그대로 쓴다.
    cleanUpdateFilterPrefs();
    if (state == null) {
      SharedPreferences uiFilterPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      updateHistoryFilter = UpdateHistory.normalizeFilter(
          SafePrefs.getString(uiFilterPrefs.getAll(), KEY_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL));
      downloadHistoryFilter = DownloadHistory.normalizeFilter(
          SafePrefs.getString(uiFilterPrefs.getAll(), KEY_DOWNLOAD_HISTORY_FILTER, DownloadHistory.FILTER_ALL));
    }

    if (UpdateCenter.isDownloadInFlight()) {
      updateBusy = true;
      updateDownloading = true;
      // v0.5.8: 취소를 누른 뒤 화면이 재생성됐으면 진행률이 아니라 "취소하는 중…" 상태를 되살린다.
      // v0.5.9: 진행률·재시도 번호는 UpdateCenter의 변경 불가 스냅샷에서 이어 읽는다(재생성 뒤에도 유지).
      updateCancelRequested = UpdateCenter.isDownloadCancelling();
      updateBusyText = updateCancelRequested ? UpdateProgress.cancelLine() : UpdateCenter.downloadProgressText();
      // v0.5.5 감사: isDownloadInFlight 확인과 adopt 사이에 다운로드가 끝났으면 busy를 되돌린다.
      // v0.5.7: 재생성된 화면도 재시도 안내(onRetry)를 받을 수 있는 콜백을 넘긴다.
      if (!UpdateCenter.adoptDownload(downloadCallback())) {
        updateBusy = false;
        updateDownloading = false;
        updateCancelRequested = false;
        updateBusyText = "";
      }
    } else if (UpdateCenter.isCheckInFlight()) {
      updateChecking = true;
      updateBusy = true;
      updateBusyText = "업데이트 확인 중…";
      // v0.5.5 감사: 확인이 그 사이 끝나 adopt가 거절되면 "확인 중…"에 영구히 잠기지 않게 되돌린다.
      if (!UpdateCenter.adoptCheck(this::handleAdoptedCheckResult)) {
        updateChecking = false;
        updateBusy = false;
        updateBusyText = "";
      }
    }
    // v0.1.4: 테마 전환·프로세스 재생성으로 액티비티가 새로 만들어지면 첨부해 둔 스캔 사진을 캐시에서 되살린다.
    // (회전은 configChanges로 재생성되지 않으므로 그대로 scanBitmap이 남는다.)
    restoreScanBitmapFromCache(state != null);
    // v0.1.5: 새로 시작했을 때(상태 없음)만 지난 촬영 사본을 치운다. 상태를 되살렸는데 사진이 아직 없으면
    // 카메라가 돌려줄 결과(capture.jpg)가 대기 중일 수 있으므로 지우면 안 된다.
    if (state == null) ScanProvider.clearCapture(this);
    render();
    restoreOpenDialogs();
    // v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면이 다시 만들어졌으면 떠 있던 [되돌리기] 확인 창을 다시 띄운다.
    restoreUndoDialogAfterRecreate();
    maybeAutoUpdateCheck();
    consumePendingShare();
  }

  /** v0.0.5: 재생성 직전에 열려 있던 날짜 상세·근무 편집을 입력칸 그대로 다시 연다. */
  private void restoreOpenDialogs() {
    final Bundle draft = shiftEditorDraftToRestore;
    shiftEditorDraftToRestore = null;
    if (draft != null) {
      main.post(() -> {
        if (!alive()) return;
        reopenEditorFromDraft(draft);
      });
      return;
    }
    // v0.4.6: 추가 지급·차감, 근무지, 스캔 확인 폼도 재생성 전 입력 초안으로 다시 연다.
    final Bundle formDraft = formDraftToRestore;
    formDraftToRestore = null;
    if (formDraft != null) {
      main.post(() -> {
        if (!alive() || activeDialog != null) return;
        reopenFormFromDraft(formDraft);
      });
      return;
    }
    final String dayText = openDayDialogDate;
    if (dayText != null && !dayText.isEmpty()) {
      main.post(() -> {
        if (!alive()) return;
        LocalDate d = parseDateInput(dayText);
        if (d != null && activeDialog == null) showDayDialog(d);
      });
    }
  }

  /** v0.0.8: 입력칸 초안(Bundle)으로 근무 편집 창을 다시 연다(재생성·테마 전환 공용). */
  private void reopenEditorFromDraft(final Bundle draft) {
    if (draft == null || !alive()) return;
    String eid = draft.getString("existingId", "");
    Shift ex = eid.isEmpty() ? null : data.shift(eid);
    if (!eid.isEmpty() && ex == null) return; // 그 사이 지워진 근무면 되살리지 않는다
    openShiftEditor(ex, draft.getString("date", LocalDate.now().toString()), draft);
  }

  /**
   * v0.4.6: 입력 초안(Bundle)으로 금액/스캔 입력 폼을 다시 연다(테마 전환·재생성 공용).
   * "adj" = 추가 지급·차감, "wp" = 근무지, "scan" = 스캔 확인.
   */
  private void reopenFormFromDraft(final Bundle draft) {
    if (draft == null || !alive()) return;
    String kind = draft.getString("_kind", "");
    if ("adj".equals(kind)) {
      String id = draft.getString("id", "");
      PayAdjustment ex = null;
      for (PayAdjustment a : data.adjustments) if (a != null && id.equals(a.id)) { ex = a; break; }
      if (!id.isEmpty() && ex == null) return;
      formDraftToRestore = draft;
      openAdjustmentEditor(ex, null);
    } else if ("wp".equals(kind)) {
      String id = draft.getString("id", "");
      Workplace ex = id.isEmpty() ? null : data.workplace(id);
      if (!id.isEmpty() && ex == null) return;
      formDraftToRestore = draft;
      openWorkplaceEditor(ex);
    } else if ("scan".equals(kind)) {
      formDraftToRestore = draft;
      showScanConfirmDialog(new DocumentParser.Parsed());
    }
  }

  /** v0.4.6: 복원해 둔 폼 초안을 해당 종류의 폼이 가져간다(다른 종류면 버린다). */
  private Bundle takeFormDraft(String kind) {
    Bundle d = formDraftToRestore;
    formDraftToRestore = null;
    if (d == null) return null;
    return kind.equals(d.getString("_kind", "")) ? d : null;
  }

  private Bundle shiftEditorDraftToRestore;

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    handleIncomingShare(intent);
    consumePendingShare();
    // v0.5.0: 위젯 버튼으로 데이터가 바뀌었으면 화면을 최신으로 다시 그린다.
    reloadIfWidgetChanged();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("tab", tab);
    out.putInt("year", year);
    out.putInt("month", month);
    out.putString("selectedDate", selectedDate == null ? "" : selectedDate);
    out.putString("modeFilter", modeFilter == null ? "" : modeFilter);
    out.putInt("payYear", payYear);
    out.putInt("payMonth", payMonth);
    out.putString("payFilter", payFilter);
    out.putString("periodTotalsView", normalizePeriodTotalsView(periodTotalsView));
    out.putInt("yearSummaryYear", Math.max(0, Math.min(YearSummary.MAX_YEAR, yearSummaryYear)));
    out.putString("expandedSettingsGroup", SettingsGroups.normalize(expandedSettingsGroup));
    // v0.0.8: 회전·재생성에도 근무 기록 검색어를 그대로 되살린다(거대한 붙여넣기로 Bundle이 커지지 않게 상한).
    out.putString("shiftQuery", shiftSearchQuery == null || shiftSearchQuery.length() > 2000 ? "" : shiftSearchQuery);
    out.putString("shiftFilter", ShiftSearch.normalizeFilter(shiftSearchFilter));
    out.putString("updateHistoryFilter", UpdateHistory.normalizeFilter(updateHistoryFilter));
    out.putString("downloadHistoryFilter", DownloadHistory.normalizeFilter(downloadHistoryFilter));
    // v0.6.9 (PadGuard v0.3.14 패리티): 떠 있던 [되돌리기] 확인 창 종류를 재생성 뒤에도 기억한다.
    out.putString("undoDialog", undoDialogKind);
    out.putString("activeWorkplaceId", activeWorkplaceId);
    out.putString("iconNotice", iconNotice);
    out.putString("iconProblem", iconProblem);
    out.putString("updateNotice", updateNotice);
    out.putBoolean("updateNoticeError", updateNoticeError);
    out.putString("scanNote", scanNote);
    out.putString("scanMessage", scanMessage);
    out.putBoolean("scanMessageError", scanMessageError);
    // v0.1.1: OCR 결과 안내(짧은 문장, 키 값 없음)만 상태에 담는다. 읽는 중 여부는 저장하지 않는다.
    out.putString("ocrStatus", ocrStatus == null || ocrStatus.length() > 500 ? null : ocrStatus);
    out.putBoolean("ocrStatusError", ocrStatusError);
    out.putString("pendingCsvText", pendingCsvText == null || pendingCsvText.length() > 64 * 1024 ? null : pendingCsvText);
    out.putString("pendingJsonText", pendingJsonText == null || pendingJsonText.length() > 64 * 1024 ? null : pendingJsonText);
    out.putString("pendingExportKind", pendingExportKind);
    // v0.1.0: 파일 저장 성공 안내(내보낸 근무·근무지 수)는 짧은 한 줄이라 Bundle 상한 안에서 그대로 보존한다.
    out.putString("exportNotice", exportNotice == null || exportNotice.length() > 300 ? null : exportNotice);
    out.putInt("scrollY", currentScrollY());
    // v0.0.5: 열어 둔 날짜 상세·근무 편집 입력칸 보존
    out.putString("dayDialogDate", openDayDialogDate);
    if (shiftEditorDialogRef != null && shiftEditorDialogRef.isShowing() && shiftDraftCapture != null) {
      out.putBundle("shiftEditorDraft", shiftDraftCapture.capture());
    }
    // v0.4.6: 계산기 입력칸·열린 폼의 입력 초안(입력 중 글자·오류)도 재생성 때 복원한다.
    out.putBundle("calcDrafts", saveCalcDrafts());
    if (activeDialogFormDraft != null) out.putBundle("formDraft", activeDialogFormDraft.capture());
  }

  @Override
  protected void onResume() {
    super.onResume();
    resumed = true;
    // v0.0.9: SAF 결과 콜백은 onResume보다 먼저 온다. 대기 종류만 남은 채 화면으로 돌아왔으면 결과가
    // 오지 않은 것이므로 캐시의 대기 내보내기 파일(급여 데이터)을 지운다.
    if (pendingExportKind != null) {
      clearPendingExport();
    } else {
      cleanupStalePendingExport();
    }
    if (UpdateCenter.waitingInstallPermission(this)
        && UpdateCenter.canInstall(this)
        && !UpdateCenter.pendingApk(this).isEmpty()) {
      UpdateCenter.setWaitingInstallPermission(this, false);
      launchPendingInstall();
    }
    scheduleTimerTick();
    // v0.5.0: 홈 화면 위젯 — 열려 있는 동안 위젯 원탭 기록을 바로 반영하도록 내부 브로드캐스트를 받고,
    // 자리를 비운 사이 위젯이 바꾼 기록이 있으면 불러와 다시 그린다. 위젯도 지금 달· 오늘로 새로 그린다.
    registerWidgetReceiver();
    reloadIfWidgetChanged();
    PayCalWidget.updateAll(this);
    // v0.1.3: 복사한 문서 글자 배너는 스캔 탭 카드에 있다.
    boolean clipChanged = refreshClipboardDoc();
    // v0.2.1: 다른 앱에 다녀오는 사이 날짜가 바뀌었으면(자정) 달력의 '오늘' 표시·'오늘' 버튼 선택·급여일 D-day·요약을
    // 지금 날짜로 다시 그린다. 같은 날이면 다시 그리지 않아 스크롤·검색 입력이 그대로 남는다.
    boolean dayRolled = lastRenderedDay != null && !lastRenderedDay.equals(LocalDate.now());
    if (dayRolled || (clipChanged && TAB_SCAN.equals(tab))) render();
  }

  @Override
  protected void onPause() {
    super.onPause();
    resumed = false;
    unregisterWidgetReceiver();
    main.removeCallbacks(timerTick);
  }

  /** v0.5.0: 위젯 데이터 변경 내부 브로드캐스트(패키지 한정·비공개 수신기)를 등록한다. */
  private void registerWidgetReceiver() {
    if (widgetReceiverRegistered) return;
    if (widgetDataReceiver == null) {
      widgetDataReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
          if (intent == null || !PayWidget.ACTION_DATA_CHANGED.equals(intent.getAction())) return;
          reloadIfWidgetChanged();
        }
      };
    }
    IntentFilter filter = new IntentFilter(PayWidget.ACTION_DATA_CHANGED);
    try {
      if (Build.VERSION.SDK_INT >= 33) registerReceiver(widgetDataReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
      else registerReceiver(widgetDataReceiver, filter);
      widgetReceiverRegistered = true;
    } catch (RuntimeException ignored) {
    }
  }

  private void unregisterWidgetReceiver() {
    if (!widgetReceiverRegistered) return;
    widgetReceiverRegistered = false;
    try {
      unregisterReceiver(widgetDataReceiver);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.5.0: 홈 화면 위젯이 데이터를 바꿨으면(표시가 true) 저장소에서 다시 읽어 화면을 갱신한다.
   * 입력 다이얼로그가 열려 있는 동안에는 기존 입력 객체를 건드리지 않도록 다음 기회로 미룬다.
   */
  private void reloadIfWidgetChanged() {
    if (!alive()) return;
    if (!SafePrefs.getBoolean(appPrefs().getAll(), PayWidget.KEY_WIDGET_DIRTY, false)) return;
    if (activeDialog != null && activeDialog.isShowing()) return;
    appPrefs().edit().putBoolean(PayWidget.KEY_WIDGET_DIRTY, false).apply();
    // v0.5.3: 전체를 새로 읽었으니 대기 중인 위젯 되돌리기 목록도 비운다(화면 옛 사본이 이미 버려졌다).
    widgetPrefs().edit().remove(PayWidget.KEY_PENDING_UNDO).apply();
    data = PayStore.load(storage());
    if (!payFilter.isEmpty() && data.workplace(payFilter) == null) payFilter = "";
    if (activeWorkplaceId == null || data.workplace(activeWorkplaceId) == null) {
      activeWorkplaceId = data.workplaces.isEmpty() ? "" : data.workplaces.get(0).id;
    }
    // v0.6.10 감사: 위젯이 바꾼 데이터를 다시 읽은 뒤에도 활성 근무지가 보관됐으면 보관하지 않은 곳으로.
    ensureActiveWorkplaceOpen();
    render();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    // v0.0.5: 야간/주간 모드가 바뀌면 새 테마로 다시 그린다(회전·글꼴 변경에는 다이얼로그를 유지).
    // v0.0.8: 열린 다이얼로그는 닫기만 하지 않고 같은 날짜·입력칸·문구 그대로 새 팔레트로 즉시 다시 그린다.
    // v0.3.0: fontScale·밀도도 configChanges라 Activity가 재생성되지 않는다 — 바뀌면 페이지는 render()가 새 배율로
    // 다시 그리고, 열려 있는 다이얼로그 글자는 refitActiveDialogText()가 1.25×/1.2× 상한 안에서 다시 계산한다.
    float scaleNow = newConfig == null ? lastFontScale : newConfig.fontScale;
    float densityNow = getResources().getDisplayMetrics().density;
    boolean textMetricsChanged = Math.abs(scaleNow - lastFontScale) > 0.001f
        || Math.abs(densityNow - lastDensity) > 0.001f;
    lastFontScale = scaleNow;
    lastDensity = densityNow;
    int night = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
    boolean nightChanged = lastNightMode != 0 && night != lastNightMode;
    lastNightMode = night;
    if (nightChanged) rethemeOpenDialog();
    render();
    // v0.1.5: 회전·멀티윈도우로 화면 폭이 바뀌면 열려 있는 다이얼로그 창 폭도 새 화면에 맞춘다.
    updateActiveDialogWidth();
    if (textMetricsChanged) refitActiveDialogText();
  }

  /**
   * v0.3.0: 시스템 글꼴 크기·화면 밀도가 바뀤 뒤 열려 있는 다이얼로그의 모든 글자(제목·본문·버튼·입력칸·캡션)를
   * 새 배율(다시 1.25×/1.2× 상한)로 다시 칠하고, 창 폭과 FormDialogBox 높이 상한도 새 화면에 맞춘다.
   * v0.2.9까지는 다이얼로그가 열린 채 글꼴을 바꾸면 페이지는 다시 그려지는데 다이얼로그 글자만 옛 px 크기로 남았다.
   */
  private void refitActiveDialogText() {
    for (Dialog d : new Dialog[] {activeDialog, pickerDialog}) {
      if (d == null) continue;
      Window w = d.getWindow();
      if (w == null) continue;
      try {
        Views.refitTextSizes(w.getDecorView());
      } catch (RuntimeException ignored) {
      }
      applyDialogWindowWidth(w);
    }
  }

  /**
   * v0.0.8: 야간/주간 모드가 바뀌었을 때 열려 있는 다이얼로그의 팔레트를 즉시 다시 적용한다.
   * 날짜 상세·근무 편집은 같은 날짜·입력값 그대로, 확인·안내 다이얼로그는 같은 문구·동작으로 다시 띄운다.
   * 다시 그릴 방법이 없는 입력 폼은 예전처럼 닫는다.
   */
  private void rethemeOpenDialog() {
    dismissPicker();
    if (activeDialog == null || !activeDialog.isShowing()) return;
    final Dialog dialog = activeDialog;
    final boolean wasDay = dialog == dayDialogRef;
    final boolean wasEditor = dialog == shiftEditorDialogRef;
    final String dayText = openDayDialogDate;
    final Bundle draft = wasEditor && shiftDraftCapture != null ? shiftDraftCapture.capture() : null;
    // v0.4.6: 금액/스캔 입력 폼의 입력 중 글자·오류도 새 팔레트로 그대로 옮긴다.
    final Bundle formDraft = activeDialogFormDraft != null ? activeDialogFormDraft.capture() : null;
    final Runnable rebuild = activeDialogRebuilder;
    activeDialogRebuilder = null;
    dialog.dismiss();
    if (!alive()) return;
    main.post(() -> {
      if (!alive() || activeDialog != null) return; // 그 사이 다른 다이얼로그를 열었으면 건드리지 않는다
      if (draft != null) {
        reopenEditorFromDraft(draft);
      } else if (wasDay && dayText != null) {
        LocalDate d = parseDateInput(dayText);
        if (d != null) showDayDialog(d);
      } else if (rebuild != null) {
        if (formDraft != null) formDraftToRestore = formDraft;
        rebuild.run();
      }
    });
  }

  @Override
  protected void onDestroy() {
    // v0.0.5: 워커 콜백·타이머가 종료된 화면을 붙잡지 않게 하고, 떠 있는 다이얼로그 창을 닫는다(WindowLeaked 방지).
    main.removeCallbacks(timerTick);
    if (activeDialog != null) {
      // v0.0.9: 닫힘 리스너가 종료 뒤 main에 flushDeferredUpdateDialog를 다시 올리지 않게 먼저 뗀다.
      activeDialog.setOnDismissListener(null);
      if (activeDialog.isShowing()) activeDialog.dismiss();
    }
    dismissPicker();
    activeDialog = null;
    activeDialogRebuilder = null;
    dayDialogRef = null;
    shiftEditorDialogRef = null;
    shiftDraftCapture = null;
    shiftSearchEdit = null;
    shiftSearchResults = null;
    livePayView = null;
    pendingSharedText = null;
    // v0.0.9: 액티비티가 완전히 끝나는 거면(재생성·회전이 아님) SAF 대기 내보내기 파일(급여 데이터)도 남기지 않는다.
    if (isFinishing()) clearPendingExport();
    // v0.1.4: 첨부해 둔 스캔 사진 임시 사본(cacheDir)도 앱이 완전히 끝날 때 지운다.
    if (isFinishing()) clearScanCache();
    // v0.1.5: 촬영 사본(cache/scans/capture.jpg)도 끝낼 때 남기지 않는다.
    if (isFinishing()) ScanProvider.clearCapture(this);
    // v0.0.7: 다이얼로그 닫힘·삭제 확인 등으로 main에 대기 중인 다른 콜백(익명 Runnable이 Activity를 붙잡음)도
    // 모두 비운다. 예전에는 timerTick만 지워, 종료 직후 대기 중인 flushDeferredUpdateDialog·삭제 확인 등이
    // Activity 참조를 남겼다.
    deferredUpdateDialog = null;
    ocrBusy = false;
    ocrBusyMode = null;
    ocrStatus = null;
    ocrExecutor.shutdownNow();
    main.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  // ---------------------------------------------------------------- prefs / storage

  private SharedPreferences appPrefs() {
    return getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE);
  }

  /** v0.5.3: 위젯 상태 prefs — 화면 옛 사본과의 되돌리기 경합 대기 목록만 읽고 지운다. */
  private SharedPreferences widgetPrefs() {
    return getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
  }

  private PayStore.Storage storage() {
    return new PayStore.Storage() {
      @Override
      public String get(String key) {
        // v0.1.4: 저장된 값의 타입이 문자열이 아니어도 ClassCastException으로 죽지 않는다.
        return SafePrefs.getString(appPrefs().getAll(), key, null);
      }

      @Override
      public void put(String key, String value) {
        appPrefs().edit().putString(key, value).apply();
      }
    };
  }

  private void saveData() {
    // v0.5.1 감사: 입력 다이얼로그가 열려 있는 동안 위젯이 저장소에 남긴 기록(dirty)을 먼저 합친다 —
    // 화면이 들고 있던 옛 스냅샷으로 저장해 위젯 기록을 덮어쓰지 않게 한다.
    mergePendingWidgetChanges();
    PayStore.save(storage(), data);
    // v0.5.0: 위젯 원탭 기록이 같은 기본 근무지를 쓰도록 기억하고, 홈 화면 위젯을 지금 데이터로 새로 그린다.
    appPrefs().edit().putString(PayWidget.KEY_ACTIVE_WORKPLACE, activeWorkplaceId == null ? "" : activeWorkplaceId).apply();
    PayCalWidget.updateAll(this);
  }

  /**
   * v0.5.1 감사: 위젯 기록 변경 표시(widget_data_dirty)가 켜져 있으면 저장소의 최신 기록에서 위젯이 더한
   * 근무·휴무(그리고 [휴무]가 켠 특근 표시)를 화면의 data에 합친다. dirty 표시는 지우지 않는다 —
   * 다이얼로그가 닫힌 뒤 reloadIfWidgetChanged가 저장소를 다시 읽어 화면을 맞춘다.
   *
   * <p>v0.5.3 감사: 위젯 상태 줄 되돌리기(Undo)는 저장소에서 방금 더한 기록을 지운다 — 화면의 옛 data가
   * 그 기록을 그대로 들고 있으면 그대로 저장해 되돌린 기록을 되살려 버린다. 그래서 합치기 전에 대기 중인
   * 되돌리기 스냅샷(KEY_PENDING_UNDO)을 HomeCalendar.undo로 같은 경합 보호를 거쳐 먼저 적용한다.
   */
  private void mergePendingWidgetChanges() {
    if (!SafePrefs.getBoolean(appPrefs().getAll(), PayWidget.KEY_WIDGET_DIRTY, false)) return;
    String pendingRaw = SafePrefs.getString(widgetPrefs().getAll(), PayWidget.KEY_PENDING_UNDO, "");
    List<String> pending = PayWidget.pendingUndos(pendingRaw);
    if (!pending.isEmpty()) {
      for (String payload : pending) {
        HomeCalendar.Undo undo = PayWidget.decodeUndo(payload);
        if (undo != null) HomeCalendar.undo(data, undo);
      }
      widgetPrefs().edit().remove(PayWidget.KEY_PENDING_UNDO).apply();
    }
    PayWidget.mergeExternal(data, PayStore.load(storage()));
  }

  private long clockInAt() {
    return SafePrefs.getLong(appPrefs().getAll(), KEY_CLOCKIN_AT, 0L);
  }

  private String clockInWorkplace() {
    return SafePrefs.getString(appPrefs().getAll(), KEY_CLOCKIN_WORKPLACE, "");
  }

  // ---------------------------------------------------------------- small helpers

  private int ink(int res) {
    return getColor(res);
  }

  private int dp(int n) {
    return Views.dp(this, n);
  }

  private void toast(String msg) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
  }

  private boolean alive() {
    return !isDestroyed() && !isFinishing();
  }

  private void styleSystemBars() {
    boolean dark = ThemePreference.dark(this);
    Window w = getWindow();
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController c = w.getInsetsController();
      if (c != null) {
        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        c.setSystemBarsAppearance(dark ? 0 : mask, mask);
      }
    } else {
      w.setStatusBarColor(ink(R.color.op_background));
      w.setNavigationBarColor(ink(R.color.op_background));
      View d = w.getDecorView();
      int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
      int cur = d.getSystemUiVisibility();
      d.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
    }
  }

  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  /**
   * v0.5.0: 클립보드 복사 — null·빈 문자열은 시도하지 않고 false. 클립보드를 얻지 못하거나 복사 중
   * 예외가 나도 false를 돌려줘 호출부가 성공/실패 토스트를 구분한다(예전에는 조용히 삼키고 성공 토스트를 띄웠다).
   */
  private boolean copyToClipboard(String text, String label) {
    if (text == null || text.isEmpty()) return false;
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      if (cm == null) return false;
      cm.setPrimaryClip(ClipData.newPlainText(label == null ? "PayCal" : label, text));
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** v0.5.0: copyToClipboard 결과에 따라 성공/실패 토스트를 구분한다. */
  private void toastCopied(boolean copied, String successMessage) {
    toast(copied ? successMessage : "복사할 내용이 없거나 클립보드에 복사하지 못했습니다");
  }

  /** 다른 앱으로 텍스트를 공유한다(v0.0.3 — 정산 내역·CSV를 메신저·메모앱으로 보낼 때). */
  private void shareText(String subject, String text) {
    Intent send = new Intent(Intent.ACTION_SEND);
    send.setType("text/plain");
    send.putExtra(Intent.EXTRA_SUBJECT, subject == null ? "PayCal" : subject);
    send.putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
    try {
      startActivity(Intent.createChooser(send, "공유"));
    } catch (ActivityNotFoundException e) {
      toast("공유 화면을 열 수 없습니다");
    }
  }

  private String readClipboard() {
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
        CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        return cs == null ? "" : cs.toString();
      }
    } catch (RuntimeException ignored) {
    }
    return "";
  }

  /** 다른 앱에서 글자를 공유해 PayCal로 보낸 경우(ACTION_SEND text/plain) 붙여넣기 창으로 연다. */
  private void handleIncomingShare(Intent intent) {
    if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
    String type = intent.getType();
    if (type != null && !type.startsWith("text/")) return;
    CharSequence shared = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
    if (shared == null) return;
    String text = shared.toString().trim();
    if (text.length() < 4) return;
    pendingSharedText = text;
  }

  private void consumePendingShare() {
    final String text = pendingSharedText;
    if (text == null || text.isEmpty()) return;
    pendingSharedText = null;
    // v0.1.3: 공유받은 글자 자동 기입은 스캔 탭에서 연다.
    tab = TAB_SCAN;
    scrollToTopNext = true;
    render();
    main.post(() -> {
      if (alive()) openPasteScanDialog(text);
    });
  }

  /**
   * 클립보드에서 급여명세서·근로계약서로 보이는 글자를 감지한다. Android 10+는 앱이 화면에
   * 있을 때만 읽을 수 있으므로 onResume/설정 화면 그리기에서만 호출한다. 반환값은 후보 변경 여부.
   */
  private boolean refreshClipboardDoc() {
    String clip = readClipboard();
    String next = ScanIntake.looksLikeDocument(clip) ? clip.trim() : null;
    boolean same = next == null ? clipboardDocText == null : next.equals(clipboardDocText);
    if (same) return false;
    clipboardDocText = next;
    clipboardDocSummary = next == null ? null : ScanIntake.documentSummary(next);
    return true;
  }

  private static long parseMoney(String raw) {
    // v0.3.1: 너무 큰 숫자는 0이 아니라 Long.MAX_VALUE로 포화시켜 호출부의 상한(MoneyInput)으로 자르게 한다.
    // 예전에는 19자리 이상에서 Long.parseLong이 예외를 던져 0을 돌려줘, 한도를 넘는 입금액을 저장하면
    // 0원으로 읽혀 저장된 입금액이 지워졌다.
    return MoneyInput.parse(raw);
  }

  private static int parseIntOr(String raw, int fallback) {
    if (raw == null) return fallback;
    String d = raw.replaceAll("[^0-9]", "");
    if (d.isEmpty()) return fallback;
    try {
      return Integer.parseInt(d);
    } catch (NumberFormatException e) {
      // v0.0.5: 자릿수가 너무 큰 숫자는 0(기본값)으로 잠기 뜨지 않고 상한에 포화시켜 검증에 걸리게 한다.
      return Integer.MAX_VALUE;
    }
  }

  /** v0.2.6: 시각 버튼 글자("HH:MM") → 0..1439분. 못 읽으면 fallback. */
  private static int parseClockMinutes(String raw, int fallback) {
    int m = DateTimeInput.parseTime(raw == null ? "" : raw);
    if (m < 0 || m > 1439) return fallback;
    return m;
  }

  /** v0.2.6: 소수 입력("15.5") → double. 못 읽으면 fallback. */
  private static double parseDoubleOr(String raw, double fallback) {
    if (raw == null) return fallback;
    String s = raw.trim().replace(',', '.');
    if (s.isEmpty()) return fallback;
    try {
      double d = Double.parseDouble(s);
      return Double.isNaN(d) || Double.isInfinite(d) ? fallback : d;
    } catch (NumberFormatException e) {
      return fallback;
    }
  }

  /** "09:00" / "9" / "0900" / "9시" 형식의 시각 → 자정 기준 분. 못 읽으면 -1. (v0.1.2: DateTimeInput) */
  static int parseTimeInput(String raw) {
    return DateTimeInput.parseTime(raw);
  }

  static String timeInputLabel(int minutes) {
    return PayRules.clockLabel(minutes);
  }

  /** v0.1.2: "2026-12-26 (토)" 피커 표시·직접 입력 "2026.12.26"을 모두 읽는다. */
  private static LocalDate parseDateInput(String raw) {
    return DateTimeInput.parseDate(raw);
  }

  // ---------------------------------------------------------------- section / chips

  /**
   * v0.4.2 섹션 머리글 — 개발자식 영문 오버라인·장황한 설명문을 걷어 내고 굵은 한글 제목만 크게.
   * 설명(summary)은 오른쪽 「ⓘ」 도움말을 누르면 펼쳐지는 접이식 안내로 옮긴다.
   * v0.5.9: 맨 글자 「?」 대신 선형 원형 ⓘ 아이콘(24dp, 48dp 터치) — 열려 있으면 닫기 × 아이콘 + main 색 강조.
   */
  private void section(LinearLayout page, String overline, String title, String summary) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(UiTokens.SPACE_24_DP), 0, dp(UiTokens.SPACE_8_DP));
    LinearLayout row = horizontal();
    TextView tt = new TextView(this);
    tt.setText(title);
    Views.pageText(tt, Views.HEADING);
    tt.setTypeface(Views.medium());
    tt.setTextColor(ink(R.color.op_text));
    row.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
    final TextView detail;
    if (summary != null && !summary.isEmpty()) {
      // v0.5.9 (SmoothOS v0.5.3 · PadCTS v1.3.14 패리티): 맨 글자 "?" → 선형 원형 ⓘ 정보 아이콘.
      // 48dp 터치 상자(24dp 아이콘 + 12dp 여백), 단색 벡터(op_text_secondary), 열면 닫기 × + op_text 강조.
      final ImageView help = new ImageView(this);
      help.setImageResource(R.drawable.op_ic_info_outline);
      help.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
      help.setScaleType(ImageView.ScaleType.FIT_CENTER);
      help.setPadding(dp(12), dp(12), dp(12), dp(12));
      help.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), null, null));
      help.setClickable(true);
      help.setFocusable(true);
      help.setContentDescription(title + " 도움말 보기");
      help.setTooltipText(title + " 도움말 보기");
      detail = new TextView(this);
      detail.setText(summary);
      Views.pageText(detail, Views.CAPTION);
      detail.setTextColor(ink(R.color.op_text_secondary));
      detail.setLineSpacing(0, 1.15f);
      // v0.6.0: 도움말(ⓘ) 열림 상태를 ui prefs help.<오버라인 키>에 기억해 화면 재생성·탭 이동 뒤에도 연다.
      // 허용 목록 AccordionPrefs.HELP_KEYS에 없는 키(고아)와 Boolean 아닌 손상 값은 onCreate에서 지운다.
      final SharedPreferences helpPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      final String helpPref = AccordionPrefs.helpPref(overline);
      final boolean helpOpen = helpPref.isEmpty() ? false
          : AccordionPrefs.bool(Views.prefSnapshot(helpPrefs), helpPref, false);
      detail.setVisibility(helpOpen ? View.VISIBLE : View.GONE);
      help.setContentDescription(helpOpen ? title + " 도움말 접기" : title + " 도움말 보기");
      help.setTooltipText(helpOpen ? title + " 도움말 접기" : title + " 도움말 보기");
      help.setSelected(helpOpen);
      if (helpOpen) {
        help.setImageResource(R.drawable.op_ic_close);
        help.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text)));
      }
      final String titleTxt = title;
      help.setOnClickListener(v -> {
        boolean show = detail.getVisibility() != View.VISIBLE;
        detail.setVisibility(show ? View.VISIBLE : View.GONE);
        help.setContentDescription(show ? titleTxt + " 도움말 접기" : titleTxt + " 도움말 보기");
        help.setTooltipText(show ? titleTxt + " 도움말 접기" : titleTxt + " 도움말 보기");
        help.setSelected(show);
        help.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info_outline);
        help.setImageTintList(ColorStateList.valueOf(ink(show ? R.color.op_text : R.color.op_text_secondary)));
        if (!helpPref.isEmpty()) helpPrefs.edit().putBoolean(helpPref, show).apply();
      });
      row.addView(help, new LinearLayout.LayoutParams(dp(UiTokens.MIN_TOUCH_DP), dp(UiTokens.MIN_TOUCH_DP)));
      box.addView(row);
      LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
      dlp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
      box.addView(detail, dlp);
    } else {
      box.addView(row);
    }
    page.addView(box, lp);
  }

  private HorizontalScrollView scrollRow(LinearLayout row) {
    HorizontalScrollView h = new HorizontalScrollView(this);
    h.setHorizontalScrollBarEnabled(false);
    h.setClipToPadding(false);
    h.addView(row, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    return h;
  }

  private LinearLayout chipRow() {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(0, dp(2), dp(4), dp(2));
    return row;
  }

  private TextView choiceChip(String label, boolean selected, Runnable onClick) {
    TextView t = new TextView(this);
    t.setText(label);
    Views.pageText(t, 14);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(selected ? R.color.op_on_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    if (selected) {
      bg.setColor(ink(R.color.op_primary));
      bg.setStroke(dp(1), ink(R.color.op_primary));
    } else {
      bg.setColor(ink(R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke));
    }
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    // v0.4.2 여백 5대 공식: 칩 터치 영역 48dp, 여백 16/8dp — 8·16·24dp만.
    t.setPadding(dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP));
    t.setMinHeight(dp(DialogLayout.CHIP_HEIGHT_DP));
    t.setGravity(Gravity.CENTER);
    t.setSingleLine(true);
    t.setClickable(true);
    t.setFocusable(true);
    t.setOnClickListener(v -> onClick.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    lp.setMargins(0, 0, dp(8), 0);
    t.setLayoutParams(lp);
    return t;
  }

  /** v0.3.3: 이미 만든 필터 칩의 선택 모양만 바꾼다(검색 카드 안에서 render() 없이). */
  private void styleChoiceChip(TextView t, boolean selected) {
    if (t == null) return;
    t.setTextColor(ink(selected ? R.color.op_on_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    if (selected) {
      bg.setColor(ink(R.color.op_primary));
      bg.setStroke(dp(1), ink(R.color.op_primary));
    } else {
      bg.setColor(ink(R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke));
    }
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 패리티): 방금 다시 그린 필터 칩에 TalkBack/접근성 포커스를 주고, 화면을 스크롤해
   * 보이게 한다. render()가 화면을 새로 만들므로 post 뒤에 새 칩 뷰에 요청한다.
   */
  private static void focusChip(final TextView chip) {
    if (chip == null) return;
    chip.post(() -> {
      chip.setFocusableInTouchMode(true);
      chip.requestFocus();
      android.graphics.Rect r = new android.graphics.Rect();
      chip.getDrawingRect(r);
      chip.requestRectangleOnScreen(r, false);
    });
  }

  private TextView tag(String text, int fgRes, int bgRes) {
    TextView t = new TextView(this);
    t.setText(text);
    Views.pageText(t, 11);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(fgRes));
    t.setBackground(Views.rounded(this, ink(bgRes), 999));
    t.setPadding(dp(8), dp(3), dp(8), dp(3));
    t.setSingleLine(true);
    return t;
  }

  /** v0.2.7: 목록 줄 동작 버튼 톤 — 채움(강조) · 연한 테두리(기본) · 위험(삭제). */
  private static final int ACTION_TONE_TONAL = 0;
  private static final int ACTION_TONE_PRIMARY = 1;
  private static final int ACTION_TONE_DANGER = 2;

  /**
   * v0.2.7: 목록 줄의 [수정]·[삭제] 같은 작은 동작 버튼 하나 — 어디서나 같은 컴팩트 캡슐 모양.
   * 13sp 한 줄, 좌우 12dp·위아래 6dp 여백, 높이 34dp, 둥근 끝(캡슐). 연한 테두리 톤은
   * 라이트·다크 모두에서 표면과 구분되고, 8dp 간격({@link #actionPair})과 함께 쓰면 둥근 끝이
   * 겹쳐 보이지 않는다.
   */
  private Button compactActionButton(String label, int tone, Runnable action) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    Views.controlText(b, 13);
    b.setTypeface(Views.medium());
    int fgRes;
    int fillRes;
    int strokeRes;
    if (tone == ACTION_TONE_PRIMARY) {
      fgRes = R.color.op_on_primary;
      fillRes = R.color.op_primary;
      strokeRes = R.color.op_primary;
    } else if (tone == ACTION_TONE_DANGER) {
      fgRes = R.color.op_danger;
      fillRes = R.color.op_danger_container;
      strokeRes = R.color.op_outline;
    } else {
      fgRes = R.color.op_on_primary_container;
      fillRes = R.color.op_choice_fill;
      strokeRes = R.color.op_outline;
    }
    b.setTextColor(ink(fgRes));
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    GradientDrawable bg = Views.rounded(this, ink(fillRes), 999);
    bg.setStroke(Math.max(1, dp(1)), ink(strokeRes));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    b.setMinHeight(dp(DialogLayout.COMPACT_BUTTON_HEIGHT_DP));
    b.setMinimumHeight(dp(DialogLayout.COMPACT_BUTTON_HEIGHT_DP));
    b.setMinWidth(dp(UiTokens.MIN_TOUCH_DP));
    b.setMinimumWidth(dp(UiTokens.MIN_TOUCH_DP));
    b.setPadding(dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP));
    b.setSingleLine(true);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setGravity(Gravity.CENTER);
    b.setIncludeFontPadding(false);
    b.setOnClickListener(v -> action.run());
    return b;
  }

  /** 기존 호출부 호환 — primary=true는 채움, [삭제] 라벨은 위험 톤, 나머지는 연한 테두리 톤. */
  private Button smallButton(String label, boolean primary, Runnable action) {
    int tone = primary ? ACTION_TONE_PRIMARY : ("삭제".equals(label) ? ACTION_TONE_DANGER : ACTION_TONE_TONAL);
    return compactActionButton(label, tone, action);
  }

  /**
   * v0.2.7: [수정]·[삭제]처럼 나란히 두는 동작 버튼을 8dp 간격으로 담는 줄. 버튼은
   * WRAP_CONTENT라 옆 글자가 길어도 눌리거나 겹치지 않는다.
   */
  private LinearLayout actionPair(View... buttons) {
    LinearLayout pair = new LinearLayout(this);
    pair.setOrientation(LinearLayout.HORIZONTAL);
    pair.setGravity(Gravity.CENTER_VERTICAL);
    pair.setClipChildren(false);
    pair.setClipToPadding(false);
    for (int i = 0; i < buttons.length; i++) {
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
      if (i > 0) lp.setMargins(dp(8), 0, 0, 0);
      pair.addView(buttons[i], lp);
    }
    return pair;
  }

  private EditText field(String hint, String value, int inputType) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setText(value == null ? "" : value);
    Views.controlText(e, DialogLayout.BODY_SP);
    e.setTextColor(ink(R.color.op_text));
    e.setHintTextColor(ink(R.color.op_text_muted));
    e.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 12));
    e.setPadding(dp(16), dp(16), dp(16), dp(16));
    e.setInputType(inputType);
    e.setSingleLine(true);
    e.setMinHeight(dp(48));
    return e;
  }

  // ---------------------------------------------------------------- v0.4.5 숫자 입력칸 범위 검증

  /** v0.4.5: 정수 입력칸 하나의 검증 상태 — 범위 밖·비숫자·빈 칸을 NumberInput으로 판정한다. */
  private static final class NumberCheck {
    final EditText edit;
    final int min;
    final int max;
    final String label;
    final boolean allowEmpty;
    final TextView error;

    NumberCheck(EditText edit, int min, int max, String label, boolean allowEmpty, TextView error) {
      this.edit = edit;
      this.min = min;
      this.max = max;
      this.label = label == null ? "" : label;
      this.allowEmpty = allowEmpty;
      this.error = error;
    }

    String raw() {
      CharSequence cs = edit == null ? null : edit.getText();
      return cs == null ? "" : cs.toString();
    }

    /** 유효하면 null, 아니면 인라인 오류 문장. 비우면 기본값을 쓰는 칸은 빈 값도 유효다. */
    String message() {
      int st = NumberInput.state(raw(), min, max);
      if (st == NumberInput.STATE_VALID) return null;
      if (st == NumberInput.STATE_EMPTY) return allowEmpty ? null : NumberInput.requiredText(label, min, max);
      return NumberInput.errorText(label, min, max);
    }

    boolean refresh() {
      String m = message();
      if (m == null) {
        error.setVisibility(View.GONE);
        return true;
      }
      error.setText(m);
      error.setVisibility(View.VISIBLE);
      return false;
    }

    /** v0.4.6: 입력 초안 — 입력 중 글자와 오류를 재생성·다시 그리기 뒤에도 복원한다. */
    NumberInput.Draft draft() {
      return NumberInput.Draft.of(raw(), min, max, label);
    }
  }

  /** v0.4.5: 소수(0.5일 단위 등) 입력칸 검증 상태. */
  private static final class DecimalCheck {
    final EditText edit;
    final double min;
    final double max;
    final String label;
    final boolean allowEmpty;
    final TextView error;

    DecimalCheck(EditText edit, double min, double max, String label, boolean allowEmpty, TextView error) {
      this.edit = edit;
      this.min = min;
      this.max = max;
      this.label = label == null ? "" : label;
      this.allowEmpty = allowEmpty;
      this.error = error;
    }

    String raw() {
      CharSequence cs = edit == null ? null : edit.getText();
      return cs == null ? "" : cs.toString();
    }

    String message() {
      int st = NumberInput.decimalState(raw(), min, max);
      if (st == NumberInput.STATE_VALID) return null;
      if (st == NumberInput.STATE_EMPTY) return allowEmpty ? null : label + " 값을 입력해 주세요";
      return NumberInput.decimalErrorText(label, min, max);
    }

    boolean refresh() {
      String m = message();
      if (m == null) {
        error.setVisibility(View.GONE);
        return true;
      }
      error.setText(m);
      error.setVisibility(View.VISIBLE);
      return false;
    }

    /** v0.4.6: 입력 초안 — 입력 중 글자와 오류를 재생성·다시 그리기 뒤에도 복원한다. */
    NumberInput.Draft draft() {
      return NumberInput.Draft.ofDecimal(raw(), min, max, label);
    }
  }

  /**
   * v0.4.6: 금액 입력칸 하나의 검증 상태 — 범위 밖(상한 초과·하한 미만)·음수·비숫자·빈 칸을
   * {@link MoneyInput}으로 판정한다. 예전처럼 상한값으로 조용히 잘라 저장하지 않고 인라인 오류 +
   * 토스트로 알리며 저장을 막는다.
   */
  private static final class MoneyCheck {
    final EditText edit;
    final long min;
    final long max;
    final String label;
    final boolean allowEmpty;
    final TextView error;

    MoneyCheck(EditText edit, long min, long max, String label, boolean allowEmpty, TextView error) {
      this.edit = edit;
      this.min = min;
      this.max = max;
      this.label = label == null ? "" : label;
      this.allowEmpty = allowEmpty;
      this.error = error;
    }

    String raw() {
      CharSequence cs = edit == null ? null : edit.getText();
      return cs == null ? "" : cs.toString();
    }

    /** 유효하면 null, 아니면 인라인 오류 문장. 비우면 0원으로 쓰는 칸은 빈 값도 유효다. */
    String message() {
      int st = MoneyInput.state(raw(), min, max);
      if (st == MoneyInput.STATE_VALID) return null;
      if (st == MoneyInput.STATE_EMPTY) return allowEmpty ? null : MoneyInput.requiredText(label);
      return MoneyInput.errorText(raw(), label, min, max);
    }

    boolean refresh() {
      String m = message();
      if (m == null) {
        error.setVisibility(View.GONE);
        return true;
      }
      error.setText(m);
      error.setVisibility(View.VISIBLE);
      return false;
    }

    /** 검증을 통과한 금액. 잘못된 글자·빈 값은 0원이다(저장·미리보기 전에 refresh로 확인한다). */
    long value() {
      return MoneyInput.isValid(raw(), min, max) ? MoneyInput.value(raw()) : 0L;
    }

    /** 화면 미리보기용 — 잘못된 글자면 계산에 쓰지 않도록 0원으로 본다. */
    long valueOrZero() {
      return message() == null ? value() : 0L;
    }

    /** v0.4.6: 입력 초안 — 입력 중 글자와 오류를 재생성·다시 그리기 뒤에도 복원한다. */
    MoneyInput.Draft draft() {
      return MoneyInput.Draft.of(raw(), min, max, label);
    }
  }

  /** v0.4.5: 정수 입력칸 뒤에 인라인 오류 줄을 붙이고, 입력 중 바로 검증한다. */
  private NumberCheck attachNumberCheck(LinearLayout parent, final EditText edit, final int min, final int max,
      final String label, final boolean allowEmpty) {
    return attachNumberCheck(parent, edit, min, max, label, allowEmpty, null);
  }

  /** v0.4.6: draftKey를 주면 입력 초안({@link NumberInput.Draft})을 계산기 칸 초안 지도에 보관/복원한다. */
  private NumberCheck attachNumberCheck(LinearLayout parent, final EditText edit, final int min, final int max,
      final String label, final boolean allowEmpty, final String draftKey) {
    final TextView error = textLabel("", Views.CAPTION, R.color.op_danger, true);
    error.setLineSpacing(0, 1.15f);
    error.setVisibility(View.GONE);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(4), 0, 0);
    parent.addView(error, lp);
    final NumberCheck check = new NumberCheck(edit, min, max, label, allowEmpty, error);
    restoreIntDraft(edit, draftKey);
    edit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { check.refresh(); rememberIntDraft(draftKey, check.draft()); }
    });
    check.refresh();
    rememberIntDraft(draftKey, check.draft());
    return check;
  }

  /** v0.4.5: 소수 입력칸 뒤에 인라인 오류 줄을 붙이고, 입력 중 바로 검증한다. */
  private DecimalCheck attachDecimalCheck(LinearLayout parent, final EditText edit, final double min,
      final double max, final String label, final boolean allowEmpty) {
    return attachDecimalCheck(parent, edit, min, max, label, allowEmpty, null);
  }

  /** v0.4.6: draftKey를 주면 소수 칸 입력 초안도 보관/복원한다. */
  private DecimalCheck attachDecimalCheck(LinearLayout parent, final EditText edit, final double min,
      final double max, final String label, final boolean allowEmpty, final String draftKey) {
    final TextView error = textLabel("", Views.CAPTION, R.color.op_danger, true);
    error.setLineSpacing(0, 1.15f);
    error.setVisibility(View.GONE);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(4), 0, 0);
    parent.addView(error, lp);
    final DecimalCheck check = new DecimalCheck(edit, min, max, label, allowEmpty, error);
    restoreIntDraft(edit, draftKey);
    edit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { check.refresh(); rememberIntDraft(draftKey, check.draft()); }
    });
    check.refresh();
    rememberIntDraft(draftKey, check.draft());
    return check;
  }

  /** v0.4.6: 금액 입력칸 뒤에 인라인 오류 줄을 붙이고, 입력 중 바로 검증한다. */
  private MoneyCheck attachMoneyCheck(LinearLayout parent, final EditText edit, final long min, final long max,
      final String label, final boolean allowEmpty) {
    return attachMoneyCheck(parent, edit, min, max, label, allowEmpty, null);
  }

  /** v0.4.6: draftKey를 주면 금액 입력 초안({@link MoneyInput.Draft})을 계산기 칸 초안 지도에 보관/복원한다. */
  private MoneyCheck attachMoneyCheck(LinearLayout parent, final EditText edit, final long min, final long max,
      final String label, final boolean allowEmpty, final String draftKey) {
    final TextView error = textLabel("", Views.CAPTION, R.color.op_danger, true);
    error.setLineSpacing(0, 1.15f);
    error.setVisibility(View.GONE);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(4), 0, 0);
    parent.addView(error, lp);
    final MoneyCheck check = new MoneyCheck(edit, min, max, label, allowEmpty, error);
    restoreMoneyDraft(edit, draftKey);
    edit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { check.refresh(); rememberMoneyDraft(draftKey, check.draft()); }
    });
    check.refresh();
    rememberMoneyDraft(draftKey, check.draft());
    return check;
  }

  /**
   * v0.4.7: 금액 칸 보정 스텝·단축 금액 칩 — {@link #attachMoneyCheck} 바로 위에 붙인다.
   * 큰 금액 칸은 [−10만] [−1만] [+1만] [+5만] [+10만], 시급 칸은 [−100] [+100] [+500] [+1,000].
   * 누르면 입력칸 글자를 {@link MoneyInput#step(String, long)}으로 바꾸고, 범위 초과·음수면
   * 기존 MoneyCheck TextWatcher가 즉시 인라인 오류를 띄우고 저장을 막는다(조용히 자르지 않는다).
   */
  private void attachMoneySteps(LinearLayout parent, final EditText edit, final long[] steps) {
    if (parent == null || edit == null || steps == null || steps.length == 0) return;
    LinearLayout row = chipRow();
    for (int i = 0; i < steps.length; i++) {
      final long delta = steps[i];
      TextView chip = choiceChip(MoneyInput.stepLabel(delta), false, () -> {
        String next = MoneyInput.step(edit.getText().toString(), delta);
        edit.setText(next);
        edit.setSelection(edit.getText().length());
      });
      chip.setContentDescription(MoneyInput.stepDescription(delta));
      row.addView(chip);
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
    parent.addView(scrollRow(row), lp);
  }

  /** v0.4.5: 저장 직전 검증 — 잘못된 값이면 인라인 오류를 보이고 토스트로도 알린 뒤 false. */
  private boolean requireNumber(NumberCheck check) {
    if (check.refresh()) return true;
    String m = check.message();
    if (m != null) toast(m);
    return false;
  }

  private boolean requireDecimal(DecimalCheck check) {
    if (check.refresh()) return true;
    String m = check.message();
    if (m != null) toast(m);
    return false;
  }

  /** v0.4.6: 저장·추가·반영 직전 금액 검증 — 잘못된 값이면 인라인 오류 + 토스트로 알리고 차단한다. */
  private boolean requireMoney(MoneyCheck check) {
    if (check.refresh()) return true;
    String m = check.message();
    if (m != null) toast(m);
    return false;
  }

  // ---------------------------------------------------------------- v0.4.6 입력 초안 보관소

  private void restoreIntDraft(EditText edit, String key) {
    if (key == null || edit == null) return;
    NumberInput.Draft d = calcIntDrafts.get(key);
    String raw = d != null ? d.raw : calcDraftsRestored.remove(key);
    if (raw != null && !raw.equals(edit.getText().toString())) edit.setText(raw);
  }

  private void restoreMoneyDraft(EditText edit, String key) {
    if (key == null || edit == null) return;
    MoneyInput.Draft d = calcMoneyDrafts.get(key);
    String raw = d != null ? d.raw : calcDraftsRestored.remove(key);
    if (raw != null && !raw.equals(edit.getText().toString())) edit.setText(raw);
  }

  private void rememberIntDraft(String key, NumberInput.Draft d) {
    if (key == null || d == null) return;
    if (d.raw.isEmpty()) calcIntDrafts.remove(key);
    else calcIntDrafts.put(key, d);
  }

  private void rememberMoneyDraft(String key, MoneyInput.Draft d) {
    if (key == null || d == null) return;
    if (d.raw.isEmpty()) calcMoneyDrafts.remove(key);
    else calcMoneyDrafts.put(key, d);
  }

  /** v0.4.6: 초안 지도(계산기 입력칸)를 Bundle로 — 화면 재생성(onSaveInstanceState)에 넘긴다. */
  private Bundle saveCalcDrafts() {
    Bundle b = new Bundle();
    for (java.util.Map.Entry<String, NumberInput.Draft> e : calcIntDrafts.entrySet()) {
      b.putString(e.getKey(), e.getValue().raw);
    }
    for (java.util.Map.Entry<String, MoneyInput.Draft> e : calcMoneyDrafts.entrySet()) {
      b.putString(e.getKey(), e.getValue().raw);
    }
    // 아직 다시 그리지 않아 가져가지 않은 복원 초안도 다음 재생성에 넘긴다.
    for (java.util.Map.Entry<String, String> e : calcDraftsRestored.entrySet()) {
      if (!b.containsKey(e.getKey()) && e.getValue() != null) b.putString(e.getKey(), e.getValue());
    }
    return b;
  }

  // ---------------------------------------------------------------- v0.1.2 date / time picker fields

  /**
   * v0.1.2: 날짜 입력은 직접 타이핑 대신 버튼형 필드로 바꿨다. 필드는 현재 날짜를
   * "2026-12-26 (토)"처럼 보여 주고, 누르면 앱이 직접 그린 커스텀 달력 다이얼로그(v0.2.3)가 열린다.
   * 저장값·검증 포맷은 예전과 같은 ISO(yyyy-MM-dd)이며 필드 태그에 둔다.
   */
  private Button datePickerField(String rawDate) {
    return datePickerField(rawDate, null);
  }

  /** v0.3.8: 날짜를 고른 뒤 값을 확인해 다른 칸(퇴직금 카드의 1일 평균임금 등)을 다시 계산할 콜백을 붙인 변형. */
  private Button datePickerField(String rawDate, Runnable onPicked) {
    final Button f = pickerField(R.drawable.op_ic_calendar);
    setDatePickerValue(f, DateTimeInput.normalizeDate(rawDate));
    f.setOnClickListener(v -> openDatePicker(f, onPicked));
    return f;
  }

  /**
   * v0.1.2: 시간 입력은 버튼형 필드로 바꿨다. 필드는 24시간제 "09:00"을 보여 주고, 누르면
   * 앱이 직접 그린 숫자 전용 24시간 피커(NumberPicker 2개)가 열린다(v0.2.3). 잘못된 값이면 기본 시각으로 연다.
   */
  private Button timePickerField(String rawTime, int fallbackMinutes) {
    final Button f = pickerField(R.drawable.op_ic_timer);
    setTimePickerValue(f, DateTimeInput.timeOr(rawTime, fallbackMinutes));
    f.setOnClickListener(v -> openTimePicker(f));
    return f;
  }

  /** 입력칸(field)과 같은 톤의 보더·리플이 있는 버튼형 피커 필드. 오른쪽에 달력/시계 아이콘이 붙는다. */
  private Button pickerField(int iconRes) {
    Button b = new Button(this);
    b.setAllCaps(false);
    Views.controlText(b, DialogLayout.BODY_SP);
    b.setTypeface(Views.medium());
    b.setTextColor(ink(R.color.op_text));
    GradientDrawable bg = Views.rounded(this, ink(R.color.op_choice_fill), 12);
    bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    b.setPadding(dp(16), dp(16), dp(16), dp(16));
    b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    b.setSingleLine(true);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setMinHeight(dp(48));
    b.setMinimumHeight(dp(48));
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, iconRes, 0);
    b.setCompoundDrawableTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
    b.setCompoundDrawablePadding(dp(8));
    return b;
  }

  /** v0.1.2: 피커 필드의 ISO 날짜 값(잘못됐으면 null). */
  static String pickerDateValue(TextView f) {
    if (f == null) return null;
    Object tag = f.getTag();
    return tag instanceof String ? DateTimeInput.normalizeDate((String) tag) : null;
  }

  /** v0.1.2: 피커 필드의 "HH:MM" 값(잘못됐으면 null). */
  static String pickerTimeValue(TextView f) {
    if (f == null) return null;
    Object tag = f.getTag();
    if (!(tag instanceof String)) return null;
    int m = DateTimeInput.parseTime((String) tag);
    return m < 0 ? null : DateTimeInput.timeLabel(m);
  }

  /** 날짜 필드 값을 ISO로 저장하고 표시 글자를 "2026-12-26 (토)"로 바꾼다. null이면 오늘. */
  private void setDatePickerValue(TextView f, String iso) {
    String norm = DateTimeInput.normalizeDate(iso);
    if (norm == null) norm = LocalDate.now().toString();
    f.setTag(norm);
    String label = DateTimeInput.dateLabel(norm);
    f.setText(label);
    f.setContentDescription("날짜 " + label + ", 누르면 달력이 열립니다");
  }

  /** 시각 필드 값을 "HH:MM"으로 저장하고 표시 글자·접근성 안내를 바꾼다. */
  private void setTimePickerValue(TextView f, int minutes) {
    String label = DateTimeInput.timeLabel(minutes);
    f.setTag(label);
    f.setText(label);
    f.setContentDescription("시간 " + label + ", 누르면 시간 선택기가 열립니다");
  }

  // ---------------------------------------------------------------- v0.4.5 날짜·시간 직접 입력 (휠 + 키패드 + 범위 오류)

  /**
   * v0.4.5: NumberPicker 한 칸의 실제 입력 글자와 범위 검증 상태.
   * 성욱님 지시("눌려서 숫자편집도 가능하게 해야 해. 13월이나 32일 이상 눌리면 잘못됐다고 알려줘야 하고.")에 따라
   * 휠 스크롤뿐 아니라 내부 EditText에 키보드로 직접 친 글자(예: 13월·32일·25시·60분)를 읽어 검증하고,
   * 범위 밖·비숫자·빈 값이면 조용히 고치지 않고 오류를 보여 주며 [확인]·[이동]을 막는다.
   */
  private static final class WheelField {
    final NumberPicker picker;
    final int min;
    final int max;
    final String label;
    final String suffix;
    final boolean twoDigit;
    EditText edit;
    int value;
    boolean valid = true;

    WheelField(NumberPicker picker, int min, int max, String label, String suffix, boolean twoDigit) {
      this.picker = picker;
      this.min = min;
      this.max = max;
      this.label = label == null ? "" : label;
      this.suffix = suffix == null ? "" : suffix;
      this.twoDigit = twoDigit;
      this.value = picker.getValue();
    }

    /** 지금 EditText에 보이는 실제 글자(없으면 휠 값). */
    String rawText() {
      if (edit != null) {
        CharSequence cs = edit.getText();
        return cs == null ? "" : cs.toString();
      }
      return formatted(value);
    }

    /** 표시 꼬리(년·월·일·시·분)를 뗀 숫자 글자. */
    String numberText() {
      return DateTimeInput.stripSuffix(rawText(), suffix);
    }

    int state() {
      return NumberInput.state(numberText(), min, max);
    }

    int parsed() {
      return NumberInput.parse(numberText());
    }

    String formatted(int v) {
      return twoDigit ? String.format(Locale.ROOT, "%02d", v) : v + suffix;
    }

    /** 글자를 다시 읽어 유효하면 마지막 유효값(value)을 새 값으로 바꾼다. 범위 밖이면 valid=false만 둔다. */
    void validateAndStore() {
      int st = state();
      if (st == NumberInput.STATE_VALID) {
        valid = true;
        value = parsed();
      } else {
        valid = false;
      }
    }

    /** 이 칸의 인라인 오류 문장 — 유효하면 null. */
    String errorText() {
      int st = state();
      if (st == NumberInput.STATE_VALID) return null;
      if (st == NumberInput.STATE_EMPTY) {
        return label + " 값을 입력해 주세요 (" + min + "~" + max + ")";
      }
      if (st == NumberInput.STATE_INVALID) return label + "을(를) 숫자로 입력해 주세요";
      return "잘못된 " + label + "입니다. " + min + "~" + max + " 범위로 입력해 주세요";
    }
  }

  /** NumberPicker 안의 실제 EditText(숫자를 눌러 키보드로 입력하는 칸) 찾기. */
  private static EditText findPickerEditText(View v) {
    if (v instanceof EditText) return (EditText) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        EditText e = findPickerEditText(g.getChildAt(i));
        if (e != null) return e;
      }
    }
    return null;
  }

  /**
   * v0.4.5: NumberPicker를 직접 입력·검증 가능한 WheelField로 묶는다.
   * NumberPicker의 기본 포커스 리스너는 포커스가 빠질 때 범위 밖 글자를 조용히 이전 값으로 되돌린다 —
   * 여기서는 포커스 시 전체 선택, 포커스 아웃·IME 완료 시에는 검증만 하고 글자를 되돌리지 않는다
   * (범위 밖 값은 [확인]에서 오류로 막는다). 글자가 바뀔 때마다 onChange로 화면의 오류 줄·달력 미리보기를 갱신한다.
   */
  private WheelField bindWheel(NumberPicker picker, int min, int max, String label, String suffix,
      boolean twoDigit, final Runnable onChange) {
    final WheelField f = new WheelField(picker, min, max, label, suffix, twoDigit);
    final EditText et = findPickerEditText(picker);
    if (et != null) {
      f.edit = et;
      et.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
      et.setOnFocusChangeListener((v, hasFocus) -> {
        if (hasFocus) et.selectAll();
        else {
          f.validateAndStore();
          if (onChange != null) onChange.run();
        }
      });
      et.setOnEditorActionListener((v, actionId, event) -> {
        f.validateAndStore();
        if (onChange != null) onChange.run();
        return true;
      });
      et.addTextChangedListener(new TextWatcher() {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable s) {
          f.validateAndStore();
          if (onChange != null) onChange.run();
        }
      });
    }
    picker.setOnValueChangedListener((p, oldVal, newVal) -> {
      // 휠 스크롤로 고른 값은 항상 범위 안이다 — 그 값을 기억하고 화면을 갱신한다.
      f.value = newVal;
      f.valid = true;
      if (onChange != null) onChange.run();
    });
    return f;
  }

  /** v0.4.5: 코드에서 휠 값을 바꿀 때(달력 날짜 탭·오늘·빠른 칩) — 표시 글자까지 맞추고 오류를 지운다. */
  private static void setWheelValue(WheelField f, int v) {
    int clamped = NumberInput.clamp(v, f.min, f.max);
    f.picker.setValue(clamped);
    f.value = clamped;
    f.valid = true;
    if (f.edit != null) {
      String text = f.formatted(clamped);
      CharSequence cur = f.edit.getText();
      if (cur == null || !text.contentEquals(cur)) f.edit.setText(text);
    }
  }

  /**
   * v0.2.3: 날짜 버튼을 누르면 현재 값(없으면 오늘)으로 앱이 직접 그린 월간 달력 다이얼로그를 연다.
   * ColorOS·기기 테마와 무관하게 항상 같은 불투명 달력이 뜬다 — < > 달 이동, 일~토 요일, 날짜 격자
   * (오늘·선택·공휴일 표시), [오늘] 빠른 버튼, 하단 고정 [취소]/[확인]. 확인하면 필드 값을 ISO(yyyy-MM-dd)로 바꾼다.
   *
   * <p>v0.4.5: 달력 위에 <b>연·월·일 숫자 휠(NumberPicker)</b> 3개를 더해 ① 휠을 위아래로 밀어 한 칸씩 고르기
   * ② 숫자를 눌러 키패드로 직접 입력 ③ 달력 날짜 탭 — 세 가지를 모두 지원한다. 키패드로 13월·32일·0월·0일·
   * 평년 2월 29일·4월 31일처럼 범위 밖이거나 존재하지 않는 날짜를 넣으면 인라인 오류를 보여 주고 [확인]을 막는다.
   */
  private void openDatePicker(final Button field, final Runnable onPicked) {
    if (!alive()) return;
    LocalDate start = DateTimeInput.dateOr(pickerDateValue(field), LocalDate.now());
    final LocalDate[] chosen = {start};
    final int[] shown = {start.getYear(), start.getMonthValue()};
    final LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    // 360dp 창(내부 284dp)에서도 7칸이 넘치지 않는 날짜 원 크기
    final int daySize = Math.min(dp(40), Math.max(dp(24), (dialogWindowWidthPx() - dp(44)) / 7 - dp(2)));
    final int dayRowH = daySize + dp(6);
    final boolean[] syncing = {false};
    final LinearLayout calendarBox = new LinearLayout(this);
    calendarBox.setOrientation(LinearLayout.VERTICAL);
    final Runnable[] renderMonth = new Runnable[1];
    final Runnable[] onWheelChanged = new Runnable[1];
    final Runnable wheelListener = () -> { if (onWheelChanged[0] != null) onWheelChanged[0].run(); };

    // v0.4.5: 연·월·일 직접 입력 휠 — 숫자를 누르면 키패드로 직접 입력할 수 있다.
    LinearLayout wheels = new LinearLayout(this);
    wheels.setOrientation(LinearLayout.HORIZONTAL);
    wheels.setGravity(Gravity.CENTER);
    final NumberPicker yearPicker = wheelNumberPicker(DateTimeInput.MIN_YEAR, DateTimeInput.MAX_YEAR, start.getYear(), "년");
    final NumberPicker monthPicker = wheelNumberPicker(DateTimeInput.MIN_MONTH, DateTimeInput.MAX_MONTH, start.getMonthValue(), "월");
    final NumberPicker dayPicker = wheelNumberPicker(DateTimeInput.MIN_DAY, DateTimeInput.MAX_DAY, start.getDayOfMonth(), "일");
    wheels.addView(yearPicker, new LinearLayout.LayoutParams(0, dp(112), 1.25f));
    wheels.addView(monthPicker, new LinearLayout.LayoutParams(0, dp(112), 0.85f));
    wheels.addView(dayPicker, new LinearLayout.LayoutParams(0, dp(112), 0.85f));
    content.addView(wheels, new LinearLayout.LayoutParams(-1, -2));
    final WheelField[] wf = new WheelField[3];
    wf[0] = bindWheel(yearPicker, DateTimeInput.MIN_YEAR, DateTimeInput.MAX_YEAR, "연도", "년", false, wheelListener);
    wf[1] = bindWheel(monthPicker, DateTimeInput.MIN_MONTH, DateTimeInput.MAX_MONTH, "월", "월", false, wheelListener);
    wf[2] = bindWheel(dayPicker, DateTimeInput.MIN_DAY, DateTimeInput.MAX_DAY, "일", "일", false, wheelListener);
    final TextView wheelError = textLabel("", Views.CAPTION, R.color.op_danger, true);
    wheelError.setLineSpacing(0, 1.15f);
    wheelError.setVisibility(View.GONE);
    LinearLayout.LayoutParams welp = new LinearLayout.LayoutParams(-1, -2);
    welp.setMargins(0, dp(4), 0, 0);
    content.addView(wheelError, welp);
    Views.caption(content, "연·월·일 숫자를 위아래로 밀거나 숫자를 눌러 키보드로 직접 입력하고, 달력에서 날짜를 눌러 고른 뒤 [확인]을 누르세요(1~12월 · 1~31일).");
    content.addView(calendarBox, new LinearLayout.LayoutParams(-1, -2));

    final Runnable syncWheelsFromChosen = () -> {
      syncing[0] = true;
      setWheelValue(wf[0], chosen[0].getYear());
      setWheelValue(wf[1], chosen[0].getMonthValue());
      setWheelValue(wf[2], chosen[0].getDayOfMonth());
      syncing[0] = false;
      wheelError.setVisibility(View.GONE);
    };

    renderMonth[0] = () -> {
      calendarBox.removeAllViews();
      // 달 이동 헤더: <  2026년 12월  >
      LinearLayout head = new LinearLayout(this);
      head.setOrientation(LinearLayout.HORIZONTAL);
      head.setGravity(Gravity.CENTER_VERTICAL);
      head.addView(Views.iconButton(this, R.drawable.op_ic_chevron_left, "이전 달", () -> {
        LocalDate d = LocalDate.of(shown[0], shown[1], 1).minusMonths(1);
        shown[0] = d.getYear();
        shown[1] = d.getMonthValue();
        renderMonth[0].run();
      }));
      TextView title = new TextView(this);
      title.setText(shown[0] + "년 " + shown[1] + "월");
      Views.dialogText(title, DialogLayout.TITLE_SP);
      title.setTypeface(Views.medium());
      title.setTextColor(ink(R.color.op_text));
      title.setGravity(Gravity.CENTER);
      head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
      head.addView(Views.iconButton(this, R.drawable.op_ic_chevron_right, "다음 달", () -> {
        LocalDate d = LocalDate.of(shown[0], shown[1], 1).plusMonths(1);
        shown[0] = d.getYear();
        shown[1] = d.getMonthValue();
        renderMonth[0].run();
      }));
      calendarBox.addView(head, new LinearLayout.LayoutParams(-1, -2));

      // 일~토 요일 머리글
      LinearLayout weekdays = new LinearLayout(this);
      weekdays.setOrientation(LinearLayout.HORIZONTAL);
      for (int i = 0; i < 7; i++) {
        TextView w = new TextView(this);
        w.setText(WEEKDAY_KO[i]);
        Views.controlText(w, Views.CAPTION);
        w.setTypeface(Views.medium());
        w.setGravity(Gravity.CENTER);
        w.setTextColor(ink(i == 0 ? R.color.cal_sunday : (i == 6 ? R.color.cal_saturday : R.color.op_text_secondary)));
        weekdays.addView(w, new LinearLayout.LayoutParams(0, dp(30), 1f));
      }
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
      wlp.setMargins(0, dp(8), 0, dp(4));
      calendarBox.addView(weekdays, wlp);

      // 날짜 격자 (일~토 시작 — CalendarGrid가 공휴일·오늘을 알려 준다)
      List<List<CalendarGrid.Cell>> weeks = CalendarGrid.build(shown[0], shown[1], LocalDate.now(), null, null);
      for (int r = 0; r < weeks.size(); r++) {
        LinearLayout weekRow = new LinearLayout(this);
        weekRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int c = 0; c < 7; c++) {
          final CalendarGrid.Cell cell = weeks.get(r).get(c);
          if (!cell.inMonth) {
            weekRow.addView(new View(this), new LinearLayout.LayoutParams(0, dayRowH, 1f));
            continue;
          }
          final LocalDate d = cell.date;
          final boolean selected = d.equals(chosen[0]);
          TextView day = new TextView(this);
          day.setText(String.valueOf(d.getDayOfMonth()));
          Views.controlText(day, Views.BODY);
          day.setGravity(Gravity.CENTER);
          day.setTypeface(selected ? Views.medium() : Typeface.create("sans-serif", Typeface.NORMAL));
          GradientDrawable bg = new GradientDrawable();
          bg.setShape(GradientDrawable.OVAL);
          if (selected) {
            bg.setColor(ink(R.color.op_primary));
            day.setTextColor(ink(R.color.op_on_primary));
          } else if (cell.today) {
            bg.setColor(ink(R.color.cal_cell_today_bg));
            bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_primary));
            day.setTextColor(ink(R.color.op_text));
          } else {
            bg.setColor(0x00000000);
            int tone = CalendarGrid.dateTone(cell);
            day.setTextColor(ink(tone == 1 ? R.color.cal_sunday : (tone == 2 ? R.color.cal_saturday : R.color.op_text)));
          }
          day.setBackground(bg);
          day.setContentDescription(d.getYear() + "년 " + d.getMonthValue() + "월 " + d.getDayOfMonth() + "일"
              + (cell.today ? " 오늘" : "") + (cell.holidayName != null ? " " + cell.holidayName : "")
              + (selected ? " 선택됨" : ""));
          day.setOnClickListener(v -> {
            chosen[0] = d;
            shown[0] = d.getYear();
            shown[1] = d.getMonthValue();
            syncWheelsFromChosen.run();
            renderMonth[0].run();
          });
          LinearLayout cellWrap = new LinearLayout(this);
          cellWrap.setOrientation(LinearLayout.HORIZONTAL);
          cellWrap.setGravity(Gravity.CENTER);
          cellWrap.addView(day, new LinearLayout.LayoutParams(daySize, daySize));
          weekRow.addView(cellWrap, new LinearLayout.LayoutParams(0, dayRowH, 1f));
        }
        calendarBox.addView(weekRow, new LinearLayout.LayoutParams(-1, -2));
      }

      // 오늘 빠른 버튼 + 선택한 날짜 표시
      LinearLayout quick = new LinearLayout(this);
      quick.setOrientation(LinearLayout.HORIZONTAL);
      Button todayBtn = smallButton("오늘", false, () -> {
        LocalDate t = LocalDate.now();
        chosen[0] = t;
        shown[0] = t.getYear();
        shown[1] = t.getMonthValue();
        syncWheelsFromChosen.run();
        renderMonth[0].run();
      });
      todayBtn.setContentDescription("오늘 날짜 선택");
      // v0.2.8: 꽉 찬 가로 버튼 대신 가운데 작은 [오늘] 알약.
      quick.setGravity(Gravity.CENTER);
      quick.addView(todayBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
      qlp.setMargins(0, dp(8), 0, 0);
      calendarBox.addView(quick, qlp);
      TextView picked = textLabel("선택한 날짜: " + DateTimeInput.dateLabel(chosen[0].toString()), Views.CAPTION, R.color.op_text_secondary, false);
      picked.setGravity(Gravity.CENTER);
      calendarBox.addView(picked, new LinearLayout.LayoutParams(-1, -2));
    };

    onWheelChanged[0] = () -> {
      if (syncing[0]) return;
      String err = DateTimeInput.dateTextError(wf[0].rawText(), wf[1].rawText(), wf[2].rawText());
      if (err == null) {
        wheelError.setVisibility(View.GONE);
        LocalDate d = DateTimeInput.parseDateText(wf[0].rawText(), wf[1].rawText(), wf[2].rawText());
        if (d != null && !d.equals(chosen[0])) {
          chosen[0] = d;
          shown[0] = d.getYear();
          shown[1] = d.getMonthValue();
          renderMonth[0].run();
        }
      } else {
        wheelError.setText(err);
        wheelError.setVisibility(View.VISIBLE);
      }
    };

    renderMonth[0].run();
    pickerShell("날짜 선택", content, () -> {
      String err = DateTimeInput.dateTextError(wf[0].rawText(), wf[1].rawText(), wf[2].rawText());
      if (err != null) {
        wheelError.setText(err);
        wheelError.setVisibility(View.VISIBLE);
        toast(err);
        return false;
      }
      LocalDate picked = DateTimeInput.parseDateText(wf[0].rawText(), wf[1].rawText(), wf[2].rawText());
      if (picked == null) {
        err = "잘못된 날짜입니다. 1~12월 / 1~31일 범위로 입력해 주세요";
        wheelError.setText(err);
        wheelError.setVisibility(View.VISIBLE);
        toast(err);
        return false;
      }
      setDatePickerValue(field, picked.toString());
      if (onPicked != null) onPicked.run();
      return true;
    });
  }

  /**
   * v0.2.3: 시간 버튼을 누르면 현재 값(없으면 기본)으로 숫자만 바꾸는 24시간 피커를 연다.
   * 원형 시계판이 아니라 NumberPicker 2개(시 00~23 · 분 00~59)로 숫자를 휠·키보드로 바꾼다.
   * [00][15][30][45] 분 빠른 칩과 하단 고정 [취소]/[확인].
   *
   * <p>v0.4.5: 시·분 휠의 내부 EditText에 키보드로 직접 입력한 글자(예: 24시·25시·60분·비숫자)를
   * 입력 중과 [확인] 시점에 검증한다. 범위 밖이면 인라인 오류를 보여 주고 조용히 0~23·0~59로
   * 맞춰 저장하지 않으며 [확인]을 막는다.
   */
  private void openTimePicker(final Button field) {
    if (!alive()) return;
    int current = DateTimeInput.parseTime(pickerTimeValue(field));
    if (current < 0) current = DateTimeInput.DEFAULT_START_MIN;
    final NumberPicker hourPicker = timeNumberPicker(0, 23, current / 60, "시");
    final NumberPicker minutePicker = timeNumberPicker(0, 59, current % 60, "분");
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    LinearLayout clockRow = new LinearLayout(this);
    clockRow.setOrientation(LinearLayout.HORIZONTAL);
    clockRow.setGravity(Gravity.CENTER_VERTICAL);
    clockRow.addView(hourPicker, new LinearLayout.LayoutParams(0, dp(168), 1f));
    TextView colon = new TextView(this);
    colon.setText(":");
    Views.controlText(colon, 26);
    colon.setTypeface(Views.medium());
    colon.setTextColor(ink(R.color.op_text));
    clockRow.addView(colon);
    clockRow.addView(minutePicker, new LinearLayout.LayoutParams(0, dp(168), 1f));
    content.addView(clockRow, new LinearLayout.LayoutParams(-1, -2));

    final TextView timeError = textLabel("", Views.CAPTION, R.color.op_danger, true);
    timeError.setLineSpacing(0, 1.15f);
    timeError.setVisibility(View.GONE);
    LinearLayout.LayoutParams telp = new LinearLayout.LayoutParams(-1, -2);
    telp.setMargins(0, dp(4), 0, 0);
    content.addView(timeError, telp);

    final Runnable[] refreshError = new Runnable[1];
    final Runnable onWheel = () -> { if (refreshError[0] != null) refreshError[0].run(); };
    final WheelField wh = bindWheel(hourPicker, DateTimeInput.MIN_HOUR, DateTimeInput.MAX_HOUR, "시", "", true, onWheel);
    final WheelField wm = bindWheel(minutePicker, DateTimeInput.MIN_MINUTE, DateTimeInput.MAX_MINUTE, "분", "", true, onWheel);
    refreshError[0] = () -> {
      String err = DateTimeInput.timeTextError(wh.rawText(), wm.rawText());
      if (err == null) timeError.setVisibility(View.GONE);
      else {
        timeError.setText(err);
        timeError.setVisibility(View.VISIBLE);
      }
    };

    // 자주 쓰는 분 빠른 칩: 00 · 15 · 30 · 45
    LinearLayout chips = new LinearLayout(this);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    final int[] quickMinutes = {0, 15, 30, 45};
    for (int q = 0; q < quickMinutes.length; q++) {
      final int mm = quickMinutes[q];
      Button chip = smallButton(String.format(Locale.ROOT, "%02d", mm), false, () -> {
        setWheelValue(wm, mm);
        if (refreshError[0] != null) refreshError[0].run();
      });
      chip.setContentDescription("분 " + mm + " 선택");
      LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
      if (q > 0) clp.setMargins(dp(6), 0, 0, 0);
      chips.addView(chip, clp);
    }
    LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(-1, -2);
    chlp.setMargins(0, dp(8), 0, 0);
    content.addView(chips, chlp);
    Views.caption(content, "숫자를 위아래로 밀거나 숫자를 눌러 키보드로 직접 입력하세요(시 00~23 · 분 00~59). 범위 밖 값은 저장되지 않습니다.");

    pickerShell("시간 선택", content, () -> {
      String err = DateTimeInput.timeTextError(wh.rawText(), wm.rawText());
      if (err != null) {
        timeError.setText(err);
        timeError.setVisibility(View.VISIBLE);
        toast(err);
        return false;
      }
      int hourOfDay = wh.parsed();
      int minute = wm.parsed();
      int minutes = DateTimeInput.minutesOf(hourOfDay, minute);
      if (minutes < 0) {
        err = "잘못된 시간입니다. 00~23시 / 00~59분 범위로 입력해 주세요";
        timeError.setText(err);
        timeError.setVisibility(View.VISIBLE);
        toast(err);
        return false;
      }
      setTimePickerValue(field, minutes);
      return true;
    });
  }

  /** v0.2.3: 두 자리(00~23·00~59) 숫자 휠 피커 — 순환 스크롤, 숫자를 눌러 키보드로 직접 입력(FOCUS_AFTER_DESCENDANTS). */
  private NumberPicker timeNumberPicker(int min, int max, int value, String label) {
    // v0.2.9: 플랫폼 NumberPicker는 리소스의 글꼴 배율을 그대로 곱한다 — 글꼴 2.0×에서 휠 숫자가 넘치지 않게
    // 상한(1.2×) 안으로 자른 Configuration의 Context로 만든다.
    NumberPicker picker = new NumberPicker(Views.clampedContext(this, FontScale.CONTROL_MAX));
    picker.setMinValue(min);
    picker.setMaxValue(max);
    picker.setValue(Math.max(min, Math.min(max, value)));
    picker.setFormatter(v -> String.format(Locale.ROOT, "%02d", v));
    picker.setWrapSelectorWheel(true);
    picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    picker.setContentDescription(label + " " + String.format(Locale.ROOT, "%02d", picker.getValue()));
    return picker;
  }

  /**
   * v0.2.3: 앱이 직접 그리는 피커 다이얼로그의 뼈대 — 제목 + (스크롤되는) 내용 + 하단 고정 [취소] / [확인].
   * 실제 다이얼로그(activeDialog)와 따로 pickerDialog에 둬서 근무 편집 창 위에 겹쳐 띄운다.
   */
  /** v0.4.5: 피커 [확인] 콜백 — true일 때만 다이얼로그를 닫는다(범위 밖 값이면 오류를 보여 주고 false로 막는다). */
  private interface PickerConfirm {
    boolean run();
  }

  private Dialog pickerShell(String title, View content, final PickerConfirm onConfirm) {
    if (!alive()) return null;
    dismissPicker();
    final Dialog dlg = new Dialog(this);
    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
    FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = dp(DialogLayout.PADDING_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText(title);
    Views.dialogText(t, DialogLayout.TITLE_SP);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text));
    box.addView(t);

    ScrollView sv = cappedScroll(content, 10);
    box.addView(sv);

    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(8), 0, 0);
    box.addView(row, rlp);
    Views.button(row, "취소", dlg::dismiss);
    Views.primaryButton(row, "확인", () -> {
      if (onConfirm.run()) dlg.dismiss();
    });

    dlg.setContentView(box);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0x00000000));
      applyDialogWindowWidth(w);
    }
    dlg.setOnDismissListener(d -> { if (pickerDialog == dlg) pickerDialog = null; });
    pickerDialog = dlg;
    dlg.show();
    return dlg;
  }

  /** v0.2.3: 다른 다이얼로그를 열거나 테마가 바뀌거나 Activity가 끝날 때 열린 피커 창을 닫는다. */
  private void dismissPicker() {
    if (pickerDialog == null) return;
    Dialog d = pickerDialog;
    pickerDialog = null;
    d.setOnDismissListener(null);
    if (d.isShowing()) d.dismiss();
  }

  /** v0.2.5: 폼·피커 다이얼로그 상자의 최대 높이(px) — 화면 높이의 85%(최소 240dp). */
  private int formDialogMaxHeightPx() {
    return DialogLayout.boxHeightPx(getResources().getDisplayMetrics().heightPixels,
        getResources().getDisplayMetrics().density);
  }

  /**
   * v0.2.5: 내용이 짧으면 내용만큼, 길면 maxHeightPx에서 잘리고 스크롤되는 ScrollView.
   * LayoutParams는 항상 (MATCH_PARENT, WRAP_CONTENT, weight 0)로 고정하며 onMeasure에서 lp를 바꾸지 않는다
   * (v0.2.3 FormDialogBox가 onMeasure에서 lp.weight·height를 바꿨다 되돌리던 방식은 짧은 가로 창에서
   *  다시 측정될 때 height=0·weight=1로 찌그러져 글자가 0px가 되는 원인이었다).
   */
  static final class CappedScrollView extends ScrollView {
    private int maxHeightPx;

    CappedScrollView(Context c, int maxHeightPx) {
      super(c);
      this.maxHeightPx = Math.max(0, maxHeightPx);
      setFillViewport(false);
      setVerticalScrollBarEnabled(true);
      setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
          LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    void setMaxHeight(int px) {
      int next = Math.max(0, px);
      if (next != maxHeightPx) {
        maxHeightPx = next;
        requestLayout();
      }
    }

    int getMaxHeight() {
      return maxHeightPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = MeasureSpec.getMode(heightMeasureSpec);
      int size = MeasureSpec.getSize(heightMeasureSpec);
      int cap = maxHeightPx;
      if (mode == MeasureSpec.AT_MOST || mode == MeasureSpec.EXACTLY) {
        if (cap <= 0 || size <= 0) cap = size;
        else cap = Math.min(cap, size);
      }
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Math.max(0, cap), MeasureSpec.AT_MOST));
    }
  }

  /**
   * v0.2.5: 폼 다이얼로그 상자. 화면 높이의 85%(maxHeightPx)를 상한으로 두되,
   * 스크롤 영역(CappedScrollView)은 항상 (MATCH_PARENT, WRAP_CONTENT, weight 0)다.
   * onMeasure에서는 먼저 스크롤 밖(패딩·제목·오류문구·하단 버튼) 높이를 직접 재어 chromeHeight를 구하고,
   * budget = min(상한, 창이 준 높이)에서 chromeHeight를 뺀 만큼(budget − chrome, 최소 72dp)을
   * 스크롤 최대 높이로 정한 뒤 super.onMeasure를 한 번만 부른다.
   * 측정 중에 LayoutParams를 바꾸지 않으므로 어떤 창 높이에서도 스크롤 영역이 0px로 찌그러지지 않는다.
   */
  static final class FormDialogBox extends LinearLayout {
    private int maxHeightPx;
    private final int minScrollPx;

    FormDialogBox(Context c, int maxHeightPx) {
      super(c);
      this.maxHeightPx = maxHeightPx;
      this.minScrollPx = Math.round(c.getResources().getDisplayMetrics().density * DialogLayout.MIN_SCROLL_DP);
      setOrientation(VERTICAL);
    }

    /** v0.2.9: 회전·멀티윈도우로 화면 높이가 바뀌면 열린 다이얼로그의 높이 상한(85%)을 새 화면에 맞춘다. */
    void setMaxHeightPx(int px) {
      int next = Math.max(0, px);
      if (next != maxHeightPx) {
        maxHeightPx = next;
        requestLayout();
      }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = MeasureSpec.getMode(heightMeasureSpec);
      int size = MeasureSpec.getSize(heightMeasureSpec);
      boolean windowBounded = mode == MeasureSpec.AT_MOST || mode == MeasureSpec.EXACTLY;
      // Dialog가 WRAP_CONTENT로 UNSPECIFIED(0)를 줘도 상한(maxHeightPx)으로 잰다.
      int cap = DialogLayout.windowCapPx(maxHeightPx, size, windowBounded);

      // 1) 스크롤 영역 몫을 빼고 나머지(패딩 + 제목 + 고정 버튼 등)가 차지하는 높이를 먼저 잰다.
      CappedScrollView scroll = null;
      int chrome = getPaddingTop() + getPaddingBottom();
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        if (child instanceof CappedScrollView) {
          scroll = (CappedScrollView) child;
          // v0.6.6 (PadCTS v1.3.21 audit 패리티): 스크롤 영역 자신의 위아래 여백도 스크롤 밖 고정 높이로 센다 —
          // 예전에는 이 여백을 빼고 예산을 잡아 상자가 화면의 85%를 그만큼 넘칠 수 있었다.
          LinearLayout.LayoutParams slp = (LinearLayout.LayoutParams) child.getLayoutParams();
          chrome += slp.topMargin + slp.bottomMargin;
          continue;
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
        int ml = lp.leftMargin, mr = lp.rightMargin, mt = lp.topMargin, mb = lp.bottomMargin;
        int childWSpec = getChildMeasureSpec(widthMeasureSpec, getPaddingLeft() + getPaddingRight() + ml + mr, lp.width);
        int childHSpec = getChildMeasureSpec(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), 0, lp.height);
        child.measure(childWSpec, childHSpec);
        chrome += child.getMeasuredHeight() + mt + mb;
      }

      // 2) 예산에서 스크롤 밖 높이를 뺀 만큼을 스크롤 최대 높이로 정한다(최소 72dp 보장 → 0px 없음).
      int scrollMax = 0;
      if (scroll != null) {
        scrollMax = DialogLayout.scrollMaxPx(cap, chrome, minScrollPx);
        scroll.setMaxHeight(scrollMax);
      }

      // 3) 이제 한 번에 잰다 — 스크롤 영역은 CappedScrollView.onMeasure가 maxHeight에서 스스로 자른다.
      // v0.6.7 (NextStop v0.1.39 패리티): 버튼이 6개 이상 세로로 쌓인 [기록 요약]처럼 고정 영역 + 최소
      // 스크롤 높이가 85% 예산을 넘으면 예산에서 상자를 자르지 말고 그만큼 늘려 하단 버튼이 화면 밖으로
      // 밀리지 않게 한다(DialogLayout.boxCapPx).
      int boxCap = DialogLayout.boxCapPx(cap, chrome, scrollMax);
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(boxCap, MeasureSpec.AT_MOST));
    }
  }

  /**
   * v0.2.5: 달력 격자 좌우 밀기(스와이프)를 감지하는 FrameLayout.
   * 가로로 충분히(48dp 이상) 끌거나 빠르게 튕길 때만 달을 바꾸고, 탭·길게 누르기·세로 스크롤은
   * 자식에게 그대로 전달한다. 밀기가 확정되면 자식에게 ACTION_CANCEL을 보내 눌림을 풀고 달을 옮긴다.
   */
  static final class SwipeFrameLayout extends FrameLayout {
    interface Listener {
      void onSwipe(View source, int direction);
    }

    private final int touchSlop;
    private final float density;
    private final Listener listener;
    private float downX, downY;
    private long downTime;
    private boolean tracking;
    private boolean consumed;

    SwipeFrameLayout(Context c, Listener listener) {
      super(c);
      this.touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
      this.density = c.getResources().getDisplayMetrics().density;
      this.listener = listener;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
      switch (ev.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downX = ev.getX();
          downY = ev.getY();
          downTime = ev.getEventTime();
          tracking = true;
          consumed = false;
          break;
        case MotionEvent.ACTION_MOVE:
          if (tracking && !consumed) {
            float dx = ev.getX() - downX, dy = ev.getY() - downY;
            long dt = Math.max(1L, ev.getEventTime() - downTime);
            if (CalendarSwipe.isSwipe(dx, dy, dt, touchSlop, density)) {
              consumed = true;
              tracking = false;
              cancelChildren(ev);
              int dir = CalendarSwipe.directionFor(dx);
              if (listener != null && dir != CalendarSwipe.NONE) listener.onSwipe(this, dir);
              return true;
            }
          }
          break;
        case MotionEvent.ACTION_UP:
          if (tracking && !consumed) {
            float dx = ev.getX() - downX, dy = ev.getY() - downY;
            long dt = Math.max(1L, ev.getEventTime() - downTime);
            if (CalendarSwipe.isSwipe(dx, dy, dt, touchSlop, density)) {
              consumed = true;
              tracking = false;
              cancelChildren(ev);
              int dir = CalendarSwipe.directionFor(dx);
              if (listener != null && dir != CalendarSwipe.NONE) listener.onSwipe(this, dir);
              return true;
            }
          }
          tracking = false;
          break;
        case MotionEvent.ACTION_CANCEL:
          tracking = false;
          break;
        default:
          break;
      }
      return super.dispatchTouchEvent(ev);
    }

    private void cancelChildren(MotionEvent ev) {
      MotionEvent cancel = MotionEvent.obtain(ev);
      cancel.setAction(MotionEvent.ACTION_CANCEL);
      super.dispatchTouchEvent(cancel);
      cancel.recycle();
    }
  }

  /** v0.2.5: 다이얼로그 안의 스크롤 내용 — CappedScrollView(MATCH_PARENT, WRAP_CONTENT, weight 0)로 감싼다. */
  private ScrollView cappedScroll(View content, int topMarginDp) {
    CappedScrollView sv = new CappedScrollView(this, 0);
    sv.addView(content, new FrameLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(topMarginDp), 0, 0);
    sv.setLayoutParams(lp);
    return sv;
  }

  private View dot(int color, int sizeDp) {
    View v = new View(this);
    GradientDrawable d = new GradientDrawable();
    d.setShape(GradientDrawable.OVAL);
    d.setColor(color);
    v.setBackground(d);
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
    return v;
  }

  private View colorBar(int color, int wDp, int hDp) {
    View v = new View(this);
    GradientDrawable d = new GradientDrawable();
    d.setCornerRadius(dp(3));
    d.setColor(color);
    v.setBackground(d);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(wDp), dp(hDp));
    v.setLayoutParams(lp);
    return v;
  }

  /** 카드 안쪽 여백을 줄여 달력 격자를 넓게 쓰는 Liquid Glass 카드. */
  private LinearLayout tightCard(LinearLayout parent, int padH, int padV) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(LiquidGlassDrawable.card(this));
    card.setPadding(dp(padH), dp(padV), dp(padH), dp(padV));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(16));
    parent.addView(card, p);
    return card;
  }

  private LinearLayout horizontal() {
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    return r;
  }

  private TextView textLabel(String s, int sizeSp, int colorRes, boolean medium) {
    TextView t = new TextView(this);
    t.setText(s);
    Views.controlText(t, sizeSp);
    t.setTextColor(ink(colorRes));
    if (medium) t.setTypeface(Views.medium());
    return t;
  }

  // ---------------------------------------------------------------- render shell

  private void render() {
    if (!alive()) return;
    lastRenderedDay = LocalDate.now();
    int oldY = scrollToTopNext ? 0 : currentScrollY();
    scrollToTopNext = false;
    pendingScrollY = oldY;
    // v0.4.4: 다른 조작으로 화면을 다시 그리면 지난 원탭 기록의 되돌리기 기회는 끝난다.
    clearUndoBar();
    styleSystemBars();
    frame.setBackgroundColor(ink(R.color.op_background));
    frame.removeAllViews();
    timerClockView = null;
    timerPayView = null;
    timerStatusView = null;
    livePayView = null;
    updateBusyView = null;
    updateBarView = null;
    updateAnnounceBucket = -1;
    updateAllChipView = null;
    updateCatChipViews.clear();
    downloadAllChipView = null;
    downloadCatChipViews.clear();

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    // v0.4.5 (PadCTS v1.2.8·PadGuard v0.2.5 교차 패치): 상단 바를 페이지와 같은 960dp 상자에 가운데 정렬한다.
    FrameLayout topWrap = new FrameLayout(this);
    topWrap.addView(topBar(), new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    shell.addView(topWrap);

    LinearLayout page = TAB_CALENDAR.equals(tab) ? calendarPage() : Views.page(this);
    buildPage(page);
    scroll = Views.scroll(page);
    scroll.setBackgroundColor(0x00000000);
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));

    // v0.4.1: 플로팅 리퀴드 글래스 탭 바 — 좌우 18dp 여백, 아래 14dp(+시스템 내비게이션 인셋).
    int navWidth = Math.min(dp(520),
        getResources().getDisplayMetrics().widthPixels - dp(2 * UiTokens.TAB_MARGIN_H_DP));
    FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(navWidth, dp(Views.NAV_BAR_HEIGHT_DP));
    navLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    navLp.bottomMargin = dp(Views.NAV_BAR_MARGIN_DP);
    frame.setClipChildren(false);
    frame.setClipToPadding(false);
    frame.addView(GlassDock.wrap(scroll, bottomNav()), navLp);
    lastRenderedTabIndex = tabIndex(tab);
    animateIndicator = false;

    final ScrollView target = scroll;
    if (oldY > 0) {
      target.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
          target.removeOnLayoutChangeListener(this);
          if (target == scroll) target.scrollTo(0, oldY);
        }
      });
    }
    scheduleTimerTick();
  }

  private View topBar() {
    // v0.1.3: 달력 탭은 초슬림 월 이동 바만 — 브랜드·부제목 카드를 두지 않는다.
    if (TAB_CALENDAR.equals(tab)) return calendarTopBar();
    // v0.4.5: 상단 바도 960dp 폭 제한 + 페이지와 같은 왼쪽 시작선(16/24dp)을 쓴다.
    LinearLayout bar = Views.clamped(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    int side = Views.wide(this) ? UiTokens.WIDE_PAGE_SIDE_DP : UiTokens.PAGE_SIDE_DP;
    bar.setPadding(dp(side), dp(8), dp(6), dp(2));
    ImageView logo = new ImageView(this);
    logo.setImageResource(logoRes(iconChoice));
    logo.setContentDescription("PayCal");
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(30), dp(30));
    lp.setMargins(0, 0, dp(10), 0);
    bar.addView(logo, lp);
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView brand = new TextView(this);
    brand.setText("PayCal");
    Views.pageText(brand, Views.TITLE);
    brand.setTypeface(Views.medium());
    brand.setTextColor(ink(R.color.op_text));
    words.addView(brand);
    TextView sub = new TextView(this);
    sub.setText("근무시간 · 시급 · 주휴수당 캘린더");
    Views.pageText(sub, 11);
    sub.setTextColor(ink(R.color.op_text_muted));
    sub.setSingleLine(true);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(sub);
    bar.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    final boolean dark = ThemePreference.dark(this);
    bar.addView(Views.iconButton(
        this,
        dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
        dark ? "라이트 모드로 전환" : "다크 모드로 전환",
        () -> {
          if (updateBusy || updateChecking) return;
          ThemePreference.setDark(this, !dark);
          recreate();
        }));
    return bar;
  }

  private static int logoRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "dark": return R.mipmap.ic_launcher_dark_round;
      case "light": return R.mipmap.ic_launcher_light_round;
      case "calendar": return R.mipmap.ic_launcher_calendar_round;
      case "ledger": return R.mipmap.ic_launcher_ledger_round;
      default: return R.mipmap.ic_launcher_classic_round;
    }
  }

  private static int iconPreviewRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "dark": return R.drawable.ic_icon_preview_dark;
      case "light": return R.drawable.ic_icon_preview_light;
      case "calendar": return R.drawable.ic_icon_preview_calendar;
      case "ledger": return R.drawable.ic_icon_preview_ledger;
      default: return R.drawable.ic_icon_preview_classic;
    }
  }

  /**
   * v0.1.3: 달력 탭 전용 페이지 — 좌우 여백만 두고 아래는 떠 있는 독 높이만 비운다.
   * 내용이 화면 높이를 그대로 채워 스크롤 없이 달력 한 장이 한 화면에 들어온다.
   */
  private LinearLayout calendarPage() {
    // v0.4.5: 달력 페이지도 960dp 폭 제한(가운데 정렬) — 상단 바와 왼쪽 시작선이 맞는다.
    LinearLayout l = Views.clamped(this);
    l.setOrientation(LinearLayout.VERTICAL);
    // v0.4.2 여백 5대 공식: 왼쪽 시작선 16dp (넓은 화면 24dp), 위 8dp — 8·16·24dp만.
    int side = Views.wide(this) ? UiTokens.WIDE_PAGE_SIDE_DP : UiTokens.PAGE_SIDE_DP;
    l.setPadding(dp(side), dp(UiTokens.SPACE_8_DP), dp(side), dp(Views.NAV_BAR_HEIGHT_DP + Views.NAV_BAR_MARGIN_DP + 8));
    return l;
  }

  /**
   * v0.2.5: 달력 탭 상단 바 — FrameLayout 가운데 정렬.
   * 왼쪽 [<], 오른쪽 [>] [오늘] 위에 제목 「2026년 12월 ▾」을 Gravity.CENTER로 얹어
   * 좌우 버튼 폭과 상관없이 제목이 정확히 화면 50% 지점에 온다. 제목을 누르면 년·월 선택 창이 열린다.
   */
  private View calendarTopBar() {
    LocalDate today = LocalDate.now();
    // v0.4.5 (PadCTS v1.2.8·PadGuard v0.2.5 교차 패치): 상단 바를 960dp 상자로 묶어 가운데 정렬하고
    // 페이지와 같은 왼쪽 시작선(16/24dp)을 쓴다.
    FrameLayout outer = new FrameLayout(this);
    FrameLayout bar = Views.clampedFrame(this);
    int side = Views.wide(this) ? UiTokens.WIDE_PAGE_SIDE_DP : UiTokens.PAGE_SIDE_DP;
    bar.setPadding(dp(side), 0, dp(side), 0);
    bar.setMinimumHeight(dp(48));

    ImageButton prev = slimIconButton(R.drawable.op_ic_chevron_left, "이전 달", () -> shiftMonth(-1));
    FrameLayout.LayoutParams prevLp = new FrameLayout.LayoutParams(dp(48), dp(48));
    prevLp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
    bar.addView(prev, prevLp);

    // 가운데 제목 단추 — 좌우 여백을 같게 둬 정확히 가운데. 양옆 버튼 영역(왼 40dp · 오른 86dp)과 겹치지 않는다.
    View titlePill = calendarMonthTitleButton();
    FrameLayout.LayoutParams titleLp = new FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT, dp(48));
    titleLp.gravity = Gravity.CENTER;
    titleLp.setMargins(dp(96), 0, dp(96), 0);
    bar.addView(titlePill, titleLp);

    LinearLayout right = new LinearLayout(this);
    right.setOrientation(LinearLayout.HORIZONTAL);
    right.setGravity(Gravity.CENTER_VERTICAL);
    right.addView(slimIconButton(R.drawable.op_ic_chevron_right, "다음 달", () -> shiftMonth(1)));
    final boolean viewingToday = year == today.getYear() && month == today.getMonthValue();
    TextView todayBtn = calendarPill("오늘", viewingToday);
    todayBtn.setContentDescription(viewingToday ? "오늘 날짜로 이동 (지금 이번 달)" : "오늘 날짜로 이동");
    todayBtn.setOnClickListener(v -> goToToday());
    right.addView(todayBtn);
    FrameLayout.LayoutParams rightLp = new FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT, dp(48));
    rightLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
    bar.addView(right, rightLp);
    outer.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return outer;
  }

  /** v0.2.5: 달력 상단 월 제목 단추 「2026년 12월 ▾」 — 누르면 연도·월 선택 창이 열린다. 터치 높이 48dp. */
  private View calendarMonthTitleButton() {
    LinearLayout pill = new LinearLayout(this);
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER);
    pill.setMinimumHeight(dp(48));
    pill.setPadding(dp(8), 0, dp(8), 0);
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    bg.setColor(0x00000000);
    pill.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_choice_fill)), bg, null));
    pill.setContentDescription(PayCycle.monthTitle(year, month) + ", 눌러서 연도와 월 선택");
    pill.setOnClickListener(v -> openMonthPicker());

    TextView title = new TextView(this);
    title.setText(PayCycle.monthTitle(year, month));
    Views.controlText(title, 18);
    title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    title.setTextColor(ink(R.color.op_text));
    title.setSingleLine(true);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setAccessibilityHeading(true);
    pill.addView(title);

    ImageView chevron = new ImageView(this);
    chevron.setImageResource(R.drawable.op_ic_expand_more);
    chevron.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
    chevron.setClickable(false);
    chevron.setFocusable(false);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(18), dp(18));
    clp.setMargins(dp(2), 0, 0, 0);
    pill.addView(chevron, clp);
    return pill;
  }

  /** v0.4.2: 초슬림 상단 바 아이콘 버튼 — 터치 영역 최소 48×48dp. */
  private ImageButton slimIconButton(int res, String desc, Runnable action) {
    ImageButton b = new ImageButton(this);
    b.setImageResource(res);
    b.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), null, null));
    b.setContentDescription(desc);
    b.setTooltipText(desc);
    b.setOnClickListener(v -> action.run());
    b.setLayoutParams(new LinearLayout.LayoutParams(dp(UiTokens.MIN_TOUCH_DP), dp(UiTokens.MIN_TOUCH_DP)));
    return b;
  }

  /** v0.1.3: 달력 상단의 「오늘」 알약 버튼. 이번 달을 보고 있으면 선택 색으로 칠한다. */
  private TextView calendarPill(String label, boolean selected) {
    TextView t = new TextView(this);
    t.setText(label);
    Views.controlText(t, 13);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(selected ? R.color.op_on_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    bg.setColor(ink(selected ? R.color.op_primary : R.color.op_choice_fill));
    bg.setStroke(Math.max(1, dp(1)), ink(selected ? R.color.op_primary : R.color.op_choice_stroke));
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    t.setPadding(dp(16), dp(8), dp(16), dp(8));
    t.setMinHeight(dp(UiTokens.MIN_TOUCH_DP));
    t.setGravity(Gravity.CENTER);
    t.setSingleLine(true);
    t.setClickable(true);
    t.setFocusable(true);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(0, 0, dp(2), 0);
    t.setLayoutParams(lp);
    return t;
  }

  /** v0.2.5: 오늘 날짜로 달력을 옮기고 오늘을 선택한다. */
  private void goToToday() {
    LocalDate today = LocalDate.now();
    selectedDate = today.toString();
    applyMonth(today.getYear(), today.getMonthValue());
  }

  /** v0.2.5: 연도·월을 적용해 달력을 그 달로 바로 옮긴다(선택 날짜는 그대로). 범위 밖 값은 범위 안으로 맞춘다. */
  private void applyMonth(int newYear, int newMonth) {
    LocalDate today = LocalDate.now();
    int[] applied = MonthPicker.apply(newYear, newMonth, today.getYear());
    year = applied[0];
    month = applied[1];
    scrollToTopNext = true;
    render();
  }

  /**
   * v0.2.5: 달력 상단 「2026년 12월 ▾」를 누르면 뜨는 연도·월 선택 창.
   * NumberPicker 2개(연도 ±10년 · 월 1~12)와 [오늘] · [취소] · [이동] 버튼을 둔다.
   * 다른 피커 창처럼 pickerDialog에 두어 테마 전환·종료 때 함께 닫힌다.
   *
   * <p>v0.4.5: 연·월 휠의 내부 EditText에 키보드로 직접 입력한 글자(예: 13월·0월·비숫자)를
   * 입력 중과 [이동] 시점에 검증한다. 범위 밖이면 인라인 오류를 보여 주고 조용히 1~12로 맞춰
   * 이동하지 않으며 [이동]을 막는다.
   */
  private void openMonthPicker() {
    if (!alive()) return;
    dismissPicker();
    final Dialog dlg = new Dialog(this);
    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
    FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = dp(DialogLayout.PADDING_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText("연도 · 월 선택");
    Views.dialogText(t, DialogLayout.TITLE_SP);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text));
    box.addView(t);

    final LocalDate today = LocalDate.now();
    final int[] range = MonthPicker.yearRange(today.getYear());
    final int[] sel = MonthPicker.selection(year, month, today.getYear());

    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    LinearLayout wheels = new LinearLayout(this);
    wheels.setOrientation(LinearLayout.HORIZONTAL);
    wheels.setGravity(Gravity.CENTER);
    final NumberPicker yearPicker = wheelNumberPicker(range[0], range[1], sel[0], "년");
    final NumberPicker monthPicker = wheelNumberPicker(MonthPicker.MIN_MONTH, MonthPicker.MAX_MONTH, sel[1], "월");
    wheels.addView(yearPicker, new LinearLayout.LayoutParams(0, -2, 1f));
    wheels.addView(monthPicker, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(wheels, new LinearLayout.LayoutParams(-1, -2));
    final TextView monthError = textLabel("", Views.CAPTION, R.color.op_danger, true);
    monthError.setLineSpacing(0, 1.15f);
    monthError.setVisibility(View.GONE);
    LinearLayout.LayoutParams melp = new LinearLayout.LayoutParams(-1, -2);
    melp.setMargins(0, dp(4), 0, 0);
    content.addView(monthError, melp);
    final Runnable[] refreshError = new Runnable[1];
    final Runnable onWheel = () -> { if (refreshError[0] != null) refreshError[0].run(); };
    final WheelField wy = bindWheel(yearPicker, range[0], range[1], "연도", "년", false, onWheel);
    final WheelField wm = bindWheel(monthPicker, MonthPicker.MIN_MONTH, MonthPicker.MAX_MONTH, "월", "월", false, onWheel);
    refreshError[0] = () -> {
      String err = wy.errorText() != null ? wy.errorText() : wm.errorText();
      if (err == null) err = DateTimeInput.dateTextError(wy.rawText(), wm.rawText(), "1");
      if (err == null) monthError.setVisibility(View.GONE);
      else {
        monthError.setText(err);
        monthError.setVisibility(View.VISIBLE);
      }
    };
    Views.caption(content, "연도와 월을 위아래로 밀거나 숫자를 눌러 키보드로 직접 입력한 뒤 [이동]을 누르세요(월 1~12).");

    ScrollView sv = cappedScroll(content, 10);
    box.addView(sv);

    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(8), 0, 0);
    box.addView(row, rlp);
    Views.button(row, "오늘", () -> {
      int[] now = MonthPicker.todaySelection(today);
      dlg.dismiss();
      applyMonth(now[0], now[1]);
    });
    Views.button(row, "취소", dlg::dismiss);
    Views.primaryButton(row, "이동", () -> {
      // v0.4.5: 연도는 이 휠의 범위(올해 ±10년) 안이어야 한다 — 범위 밖 연도를 조용히 맞춰 이동하지 않는다.
      String err = wy.errorText() != null ? wy.errorText() : wm.errorText();
      if (err == null) err = DateTimeInput.dateTextError(wy.rawText(), wm.rawText(), "1");
      if (err != null) {
        monthError.setText(err);
        monthError.setVisibility(View.VISIBLE);
        toast(err);
        return;
      }
      int y = wy.parsed();
      int m = wm.parsed();
      dlg.dismiss();
      applyMonth(y, m);
    });

    dlg.setContentView(box);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0x00000000));
      applyDialogWindowWidth(w);
    }
    dlg.setOnDismissListener(d -> { if (pickerDialog == dlg) pickerDialog = null; });
    pickerDialog = dlg;
    dlg.show();
  }

  /** v0.2.5: 연도·월 휠 — 값 뒤에 년/월을 붙여 보여 주고, 누르면 키보드로 직접 입력할 수 있다. */
  private NumberPicker wheelNumberPicker(int min, int max, int value, final String suffix) {
    // v0.2.9: 연·월 휠 피커도 글꼴 배율 1.2× 상한 Context에서 만든다.
    NumberPicker picker = new NumberPicker(Views.clampedContext(this, FontScale.CONTROL_MAX));
    picker.setMinValue(min);
    picker.setMaxValue(max);
    picker.setValue(Math.max(min, Math.min(max, value)));
    picker.setFormatter(v -> v + suffix);
    picker.setWrapSelectorWheel(false);
    picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    picker.setContentDescription(suffix + " 선택");
    return picker;
  }

  /**
   * v0.1.3: 달력 상단 [+] — 선택한 날짜(없거나 다른 달이면 오늘, 이번 달이 아니면 그 달 1일)로
   * 근무 추가 창을 연다. 날짜는 창 안 날짜 피커로 바꿀 수 있다.
   */
  private void onCalendarAddClick() {
    LocalDate today = LocalDate.now();
    LocalDate base = parseDateInput(selectedDate);
    if (base == null || base.getYear() != year || base.getMonthValue() != month) {
      base = (year == today.getYear() && month == today.getMonthValue()) ? today : LocalDate.of(year, month, 1);
    }
    openShiftEditor(null, base.toString());
  }

  private static String normalizeTab(String value) {
    if (TAB_PAY.equals(value) || TAB_SCAN.equals(value) || TAB_SETTINGS.equals(value)) return value;
    return TAB_CALENDAR;
  }

  private static int tabIndex(String value) {
    for (int i = 0; i < TABS.length; i++) if (TABS[i].equals(value)) return i;
    return 0;
  }

  private void selectTab(String next) {
    String target = normalizeTab(next);
    if (target.equals(tab)) return;
    tab = target;
    if (TAB_PAY.equals(tab)) {
      payYear = year;
      payMonth = month;
    }
    scrollToTopNext = true;
    animateIndicator = true;
    render();
  }

  /**
   * v0.4.1: 네이티브 리퀴드 글래스 플로팅 탭 바 — 동심원 알약(28 − 4 = 24dp), 드래그 탭 이동,
   * 잡는 순간 1.05배 확대, 손을 떼면 스프링 스냅. TABS · TAB_LABELS · TAB_ICONS를 그대로 쓴다.
   */
  private View bottomNav() {
    final int current = tabIndex(tab);
    LiquidGlassTabBar bar = new LiquidGlassTabBar(
        this, TABS, TAB_LABELS, TAB_ICONS, lastRenderedTabIndex,
        index -> selectTab(TABS[index]));
    bar.setSelectedIndex(current, animateIndicator);
    return bar;
  }

  private void buildPage(LinearLayout page) {
    if (TAB_PAY.equals(tab)) {
      buildPayPage(page);
    } else if (TAB_SCAN.equals(tab)) {
      buildScanPage(page);
    } else if (TAB_SETTINGS.equals(tab)) {
      buildSettingsPage(page);
    } else {
      buildCalendarPage(page);
    }
    // v0.1.3: 달력 탭은 한 화면에 달력만 — 하단 버전 문구도 두지 않는다(다른 탭에만).
    if (!TAB_CALENDAR.equals(tab)) footer(page);
  }

  private void footer(LinearLayout page) {
    String ver = versionLabel();
    TextView f = Views.caption(page, "PayCal" + (ver.isEmpty() ? "" : " " + ver) + " · 근무시간·시급·주휴수당 캘린더 · WaraGe");
    f.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) f.getLayoutParams();
    lp.setMargins(0, dp(14), 0, dp(26));
  }

  private String versionLabel() {
    try {
      String v = Build.VERSION.SDK_INT >= 33
          ? getPackageManager().getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0)).versionName
          : getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
      return v == null || v.trim().isEmpty() ? "" : "v" + v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  // ================================================================ TAB 1: CALENDAR

  private void shiftMonth(int delta) {
    LocalDate d = LocalDate.of(year, month, 1).plusMonths(delta);
    // v0.4.4: 이전·다음 달로 밀어도 보던 날의 「일」을 유지한다(그 달에 없는 31일은 말일로 — 예: 1/31 → 2/28).
    String keep = HomeCalendar.monthDayAfterSwipe(selectedDate, d.getYear(), d.getMonthValue());
    year = d.getYear();
    month = d.getMonthValue();
    if (!keep.isEmpty()) selectedDate = keep;
    scrollToTopNext = true;
    render();
  }

  /**
   * v0.4.3 홈(달력) 탭 = 꽉 찬 메인 캘린더.
   * 컴팩트 헤더(근무지 1줄 + 근무 추가·테마) → 컴팩트 월 예상 실수령액 요약 띠 → 화면 중앙을 차지하는
   * 풀-폭 메인 클린 달력 → 달력 바로 아래 「선택한 날 요약 + 원탭 빠른 기록 바」([정상] [연장 +] [휴무] [상세]).
   * 고정 휴무·공휴일 안내는 달력 아래로 내려 달력을 주인공으로 만든다.
   */
  private void buildCalendarPage(LinearLayout page) {
    LocalDate today = LocalDate.now();
    LocalDate[] monthRange = PayCycle.calendarMonth(year, month);
    // v0.2.6: 정직원/알바가 하나만 남으면 모드 필터를 풀어 달력이 비지 않게 한다.
    if (!hasBothPayModes()) modeFilter = "";
    // v0.2.6: 급여 모드 필터(전체/알바/정직원)에 맞는 근무지·근무·휴무만 골라 계산·표시한다.
    final List<Workplace> shownWorkplaces = calendarWorkplaces();
    final List<Shift> shownShifts = calendarShifts(shownWorkplaces);
    PayCalculator.Result monthResult = PayCalculator.calculate(shownWorkplaces, shownShifts,
        monthRange[0], monthRange[1], null, data.adjustments, PayAdjustment.monthKey(year, month));

    // v0.4.3: 선택한 날이 없거나 보고 있는 달 밖이면 오늘(이번 달이 아니면 1일)을 선택해 달력·요약 바가 늘 살아 있게 한다.
    LocalDate sel = parseDateInput(selectedDate);
    if (sel == null || sel.getYear() != year || sel.getMonthValue() != month) {
      sel = (year == today.getYear() && month == today.getMonthValue()) ? today : LocalDate.of(year, month, 1);
      selectedDate = sel.toString();
    }

    // 1) 컴팩트 헤더: 근무지 1줄 + 근무 추가·테마 전환(48dp 아이콘).
    final boolean dark = ThemePreference.dark(this);
    LinearLayout headerRow = horizontal();
    headerRow.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
    TextView headTitle = textLabel(workplaceHeadline(shownWorkplaces), 15, R.color.op_text, true);
    headTitle.setSingleLine(true);
    headTitle.setEllipsize(TextUtils.TruncateAt.END);
    headerRow.addView(headTitle, new LinearLayout.LayoutParams(0, -2, 1f));
    headerRow.addView(slimIconButton(R.drawable.op_ic_add, "근무 추가", this::onCalendarAddClick));
    headerRow.addView(slimIconButton(
        dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
        dark ? "라이트 모드로 전환" : "다크 모드로 전환",
        () -> {
          if (updateBusy || updateChecking) return;
          ThemePreference.setDark(this, !dark);
          recreate();
        }));
    LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(-1, -2);
    headerLp.setMargins(0, 0, 0, dp(UiTokens.SPACE_8_DP));
    page.addView(headerRow, headerLp);

    // 2) 컴팩트 월 예상 실수령액 요약 띠 — 「2,619,527원 · 근무 18일 · 연장 50h」, 누르면 급여·통계 탭.
    // v0.4.5: 띠 아래 1줄 컴팩트 요약 — 전월 대비(MonthCompare)·목표 달성률(GoalProgress)·급여일 D-day(PaydayCountdown).
    LocalDate prevAnchor = LocalDate.of(year, month, 1).minusMonths(1);
    LocalDate[] prevRange = PayCycle.calendarMonth(prevAnchor.getYear(), prevAnchor.getMonthValue());
    PayCalculator.Result prevMonthResult = PayCalculator.calculate(shownWorkplaces, shownShifts,
        prevRange[0], prevRange[1], null, data.adjustments,
        PayAdjustment.monthKey(prevAnchor.getYear(), prevAnchor.getMonthValue()));
    final PaydayCountdown payday = PaydayCountdown.nearest(shownWorkplaces, today);
    final String strip = HomeCalendar.monthStrip(prevMonthResult, monthResult,
        GoalProgress.totalGoal(shownWorkplaces, null), payday);
    final String summary = monthSummaryLine(monthResult);
    buildMonthBand(page, monthResult, summary, strip, payday);

    if (hasBothPayModes()) page.addView(calendarModeSwitcher());
    // v0.3.3: 출근 중이면 달력 위에 한 줄 컴팩트 실시간 수당 배지(LivePay) — 누르면 오늘 날짜 상세(퇴근 버튼).
    buildLivePayStrip(page);

    // 3) 화면 중앙을 차지하는 풀-폭 메인 클린 달력.
    buildCalendarGrid(page, today, monthResult, shownWorkplaces, shownShifts);
    // 4) 달력 바로 아래 선택한 날 요약 + 원탭 빠른 기록 바.
    buildDayQuickBar(page, today, shownWorkplaces, shownShifts);
    // v0.3.4: 고정 휴무·연차 잔여와 다가오는 공휴일은 달력 아래로 내려 달력을 더 크게 보여 준다.
    buildUpcomingStrip(page, shownWorkplaces, shownShifts);
  }

  /**
   * v0.4.3 컴팩트 월 예상 실수령액 요약 띠 — 단색 표면(op_surface) 위 18sp 볼드 금액(tnum) +
   * 「 · 근무 N일 · 연장 Nh」. 48dp 터치 영역, 누르면 급여·통계 탭으로 이동한다.
   */
  private void buildMonthBand(LinearLayout page, final PayCalculator.Result r, String summary, String strip,
      final PaydayCountdown payday) {
    // v0.4.5: 띠는 세로 상자(첫 줄 금액·요약 + 선택적 1줄 컴팩트 요약) — 높이 예산 48dp는 그대로 유지한다.
    LinearLayout band = new LinearLayout(this);
    band.setOrientation(LinearLayout.VERTICAL);
    band.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
    band.setPadding(dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_8_DP));
    GradientDrawable bg = Views.rounded(this, ink(R.color.op_surface), UiTokens.BUTTON_RADIUS_DP);
    band.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), bg, null));
    band.setClickable(true);
    band.setFocusable(true);
    String bandText = HomeCalendar.payBand(r.net, r.workedDays, r.overtimeMinutes);
    boolean hasStrip = strip != null && !strip.isEmpty();
    band.setContentDescription("이번 달 예상 실수령액 " + bandText + (hasStrip ? ", " + strip : "") + ", 눌러서 급여·통계 보기");
    band.setOnClickListener(v -> selectTab(TAB_PAY));

    LinearLayout bandRow = horizontal();
    band.addView(bandRow, new LinearLayout.LayoutParams(-1, -2));

    TextView amount = new TextView(this);
    amount.setText(PayRules.won(r.net) + "원");
    Views.controlText(amount, 18);
    amount.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    amount.setTextColor(ink(R.color.op_text));
    Views.tabular(amount);
    amount.setSingleLine(true);
    amount.setIncludeFontPadding(false);
    bandRow.addView(amount);

    String metaText;
    if (r.workedDays <= 0 && r.net <= 0) {
      metaText = " · 아직 근무 기록 없음";
    } else {
      StringBuilder mb = new StringBuilder(" · 근무 ").append(r.workedDays).append("일");
      if (r.overtimeMinutes > 0) mb.append(" · 연장 ").append(PayRules.hoursShort(r.overtimeMinutes));
      metaText = mb.toString();
    }
    TextView line = new TextView(this);
    line.setText(metaText);
    Views.controlText(line, 12);
    line.setTypeface(Views.medium());
    line.setTextColor(ink(R.color.op_text_secondary));
    line.setSingleLine(true);
    line.setEllipsize(TextUtils.TruncateAt.END);
    line.setIncludeFontPadding(false);
    line.setContentDescription(summary);
    LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(0, -2, 1f);
    lineLp.setMargins(dp(UiTokens.SPACE_8_DP), 0, dp(UiTokens.SPACE_8_DP), 0);
    bandRow.addView(line, lineLp);

    // v0.4.7: 급여일 D-day 배지 — 누르면 급여·통계 탭의 정산 요약(D-day 배지·다음 지급일)으로 이동한다.
    // 급여일이 설정된 근무지가 없으면 배지를 그리지 않는다.
    if (payday != null) {
      TextView dday = tag(payday.badgeLabel(), R.color.op_on_primary_container, R.color.op_primary_container);
      dday.setPadding(dp(UiTokens.SPACE_8_DP), dp(4), dp(UiTokens.SPACE_8_DP), dp(4));
      dday.setClickable(true);
      dday.setFocusable(true);
      dday.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      dday.setOnClickListener(v -> selectTab(TAB_PAY));
      LinearLayout.LayoutParams ddlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2);
      ddlp.setMargins(0, 0, dp(UiTokens.SPACE_8_DP), 0);
      bandRow.addView(dday, ddlp);
    }

    ImageView chevron = Views.icon(this, R.drawable.op_ic_chevron_right, ink(R.color.op_text_muted), 18);
    chevron.setClickable(false);
    chevron.setFocusable(false);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    bandRow.addView(chevron);

    if (hasStrip) {
      TextView stripView = new TextView(this);
      stripView.setText(strip);
      Views.controlText(stripView, 11);
      stripView.setTextColor(ink(R.color.op_text_secondary));
      stripView.setSingleLine(true);
      stripView.setEllipsize(TextUtils.TruncateAt.END);
      stripView.setIncludeFontPadding(false);
      stripView.setContentDescription(strip);
      LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
      slp.setMargins(0, dp(2), dp(UiTokens.SPACE_8_DP), 0);
      band.addView(stripView, slp);
    }

    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
    blp.setMargins(0, 0, 0, dp(UiTokens.SPACE_8_DP));
    page.addView(band, blp);
  }

  /**
   * v0.4.3 달력 바로 아래 「선택한 날 요약 + 원탭 빠른 기록 바」.
   * 왼쪽에 선택한 날(월·일·요일)과 상태/예상 금액을, 바로 아래에 [정상] [연장 +] [휴무] [상세]
   * 버튼을 48dp 높이·8dp 간격으로 둔다. 탭을 옮기지 않고 그 자리에서 기록·편집한다.
   */
  private void buildDayQuickBar(LinearLayout page, LocalDate today, final List<Workplace> shownWorkplaces,
      List<Shift> shownShifts) {
    LocalDate sel = parseDateInput(selectedDate);
    if (sel == null || sel.getYear() != year || sel.getMonthValue() != month) sel = today;
    final LocalDate date = sel;
    HomeCalendar.DayView dv = HomeCalendar.dayView(date, shownWorkplaces, shownShifts, calendarLeaves(shownWorkplaces));

    LinearLayout panel = new LinearLayout(this);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setPadding(dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP));
    panel.setBackground(Views.rounded(this, ink(R.color.op_surface), UiTokens.CARD_RADIUS_DP));

    LinearLayout summaryRow = horizontal();
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView title = textLabel(dv.title, Views.BODY, R.color.op_text, true);
    title.setSingleLine(true);
    title.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(title, new LinearLayout.LayoutParams(-1, -2));
    TextView detail = textLabel(dv.detail, 12, R.color.op_text_secondary, false);
    detail.setSingleLine(true);
    detail.setEllipsize(TextUtils.TruncateAt.END);
    detail.setContentDescription(dv.a11y);
    words.addView(detail, new LinearLayout.LayoutParams(-1, -2));
    summaryRow.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
    if (dv.amount != null && !dv.amount.isEmpty()) {
      TextView amount = textLabel(dv.amount, 15, R.color.op_text, true);
      Views.tabular(amount);
      amount.setSingleLine(true);
      amount.setGravity(Gravity.END);
      LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2);
      alp.setMargins(dp(UiTokens.SPACE_8_DP), 0, 0, 0);
      summaryRow.addView(amount, alp);
    }
    panel.addView(summaryRow, new LinearLayout.LayoutParams(-1, -2));

    LinearLayout buttons = new LinearLayout(this);
    buttons.setOrientation(LinearLayout.HORIZONTAL);
    buttons.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams btnRowLp = new LinearLayout.LayoutParams(-1, -2);
    btnRowLp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
    panel.addView(buttons, btnRowLp);

    final String[] labels = {"정상", "연장 +", "휴무", "상세"};
    final String[] descs = {
        "선택한 날 정상 근무로 기록", "선택한 날 연장 2시간 추가",
        "선택한 날 휴무로 기록", "선택한 날 상세 보기·편집"};
    for (int i = 0; i < labels.length; i++) {
      final int idx = i;
      Button b = quickActionButton(labels[i], idx == 0, descs[i], () -> {
        if (idx == 3) {
          showDayDialog(date);
        } else {
          onQuickRecord(idx, date, shownWorkplaces);
        }
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(UiTokens.MIN_TOUCH_DP), 1f);
      if (i < labels.length - 1) lp.setMargins(0, 0, dp(UiTokens.CONTROL_GAP_DP), 0);
      buttons.addView(b, lp);
    }

    // v0.4.7: 지난주 같은 요일 근무를 한 번에 복사 — ShiftPlanner.copySameWeekdayLastWeek 재사용.
    // v0.4.9: 반복 기록 묶음 — 「지난주 복사」와 요일 반복 칩(월~일 한 줄, 가로 스크롤)을 한 줄로 묶는다.
    // 요일 칩은 선택한 날 근무를 같은 주의 그 요일로 복사한다(ShiftPlanner.copyToWeekdayIds·5초 [되돌리기]).
    LinearLayout repeatRow = new LinearLayout(this);
    repeatRow.setOrientation(LinearLayout.HORIZONTAL);
    repeatRow.setGravity(Gravity.CENTER_VERTICAL);
    Button copyLastWeek = quickActionButton("지난주 복사", false, "선택한 날에 지난주 같은 요일 근무 복사",
        () -> copyLastWeekToSelected(date));
    LinearLayout.LayoutParams copyLastWeekLp = new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, dp(UiTokens.MIN_TOUCH_DP));
    copyLastWeekLp.setMargins(0, 0, dp(UiTokens.SPACE_8_DP), 0);
    repeatRow.addView(copyLastWeek, copyLastWeekLp);
    // v0.5.0: 「월~금」 한 번에 복사 칩 — 이미 기록된 날은 건너뛰고 복사한 날·건수·건너뛴 날을 알려 준다.
    TextView monFriChip = choiceChip("월~금", false,
        () -> copySelectedToWeekdays(date, ShiftPlanner.MON_FRI_MASK));
    monFriChip.setMinWidth(dp(UiTokens.MIN_TOUCH_DP));
    monFriChip.setContentDescription("선택한 날 근무를 이번 주 월~금요일로 한 번에 복사");
    repeatRow.addView(monFriChip);
    for (int wi = 0; wi < ShiftPlanner.WEEKDAY_CHIPS_KO.length; wi++) {
      final int weekday = wi;
      String wdLabel = ShiftPlanner.WEEKDAY_CHIPS_KO[wi];
      TextView wdChip = choiceChip(wdLabel, false, () -> copySelectedToWeekday(date, weekday));
      wdChip.setMinWidth(dp(UiTokens.MIN_TOUCH_DP));
      wdChip.setContentDescription("선택한 날 근무를 이번 주 " + wdLabel + "요일로 복사");
      repeatRow.addView(wdChip);
    }
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(UiTokens.MIN_TOUCH_DP));
    clp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
    panel.addView(scrollRow(repeatRow), clp);

    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
    plp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
    page.addView(panel, plp);
  }

  /**
   * v0.4.7: 선택한 날에 지난주 같은 요일 근무를 복사한다(ShiftPlanner.copySameWeekdayLastWeekIds 재사용).
   * v0.4.8: 복사한 근무는 5초 [되돌리기] 막대로 한 번에 되돌릴 수 있다.
   */
  private void copyLastWeekToSelected(LocalDate date) {
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    List<String> copiedIds = ShiftPlanner.copySameWeekdayLastWeekIds(data, date);
    if (!copiedIds.isEmpty()) {
      saveData();
      render();
      // v0.4.8: 복사 직후 5초 [되돌리기] 막대 — render()가 이전 기회를 지운 뒤이므로 그 다음에 띄운다.
      pendingUndo = HomeCalendar.copyLastWeekUndo(data, copiedIds);
      pendingUndo.retryDate = date.toString();
      pendingUndo.retryWeekday = -1;
      if (pendingUndo.canUndo()) showUndoBar("지난주 같은 요일 근무 " + copiedIds.size() + "건을 복사했습니다");
      else toast("지난주 같은 요일 근무 " + copiedIds.size() + "건을 복사했습니다");
    } else {
      toast("지난주 같은 요일에 복사할 근무가 없습니다");
    }
  }

  /**
   * v0.4.9: 홈 요일 반복 칩 — 선택한 날의 근무 전부를 같은 주의 지정 요일(0=월…6=일)로 복사한다.
   * 기존 복사 규칙(중복·없어진 근무지 건너뜀)을 그대로 쓰고, 복사 직후 5초 [되돌리기] 막대와
   * 되돌린 뒤 [다시 복사] 재시도를 연결한다.
   */
  private void copySelectedToWeekday(LocalDate date, int weekday) {
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    String wdName = weekday >= 0 && weekday < ShiftPlanner.WEEKDAY_CHIPS_KO.length
        ? ShiftPlanner.WEEKDAY_CHIPS_KO[weekday] : "?";
    LocalDate target = ShiftPlanner.weekdayTarget(date, weekday);
    if (target == null) {
      toast("선택한 날과 같은 요일(" + wdName + ")입니다");
      return;
    }
    List<String> copiedIds = ShiftPlanner.copyToWeekdayIds(data, date, weekday);
    if (!copiedIds.isEmpty()) {
      saveData();
      render();
      pendingUndo = HomeCalendar.copyWeekdayUndo(data, copiedIds, date.toString(), weekday);
      if (pendingUndo.canUndo()) showUndoBar("이번 주 " + wdName + "요일로 근무 " + copiedIds.size() + "건을 복사했습니다");
      else toast("이번 주 " + wdName + "요일로 근무 " + copiedIds.size() + "건을 복사했습니다");
    } else {
      toast("이번 주 " + wdName + "요일에 복사할 근무가 없거나 이미 같은 근무가 있습니다");
    }
  }

  /**
   * v0.5.0: 「월~금」 한 번에 복사 — 선택한 날 근무를 같은 주 월~금요일로 복사한다. 이미 근무·휴무·휴가가
   * 기록된 날은 덮어쓰지 않고 건너뛰며, 복사한 날·건수와 건너뛴 날 수를 안내하고 5초 [되돌리기]를 띄운다.
   */
  private void copySelectedToWeekdays(LocalDate date, int mask) {
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    ShiftPlanner.WeekdayCopyResult res = ShiftPlanner.copyToWeekdaysIds(data, date, mask);
    if (res.anyCopied()) {
      saveData();
      render();
      pendingUndo = HomeCalendar.copyWeekdaysUndo(data, res.addedIds, date.toString(), mask);
      String msg = "이번 주 " + res.copiedDays() + "일에 근무 " + res.copiedShifts() + "건을 복사했습니다";
      if (res.skippedDays() > 0) msg = msg + " · 이미 기록된 " + res.skippedDays() + "일은 건너뜀";
      if (pendingUndo.canUndo()) showUndoBar(msg);
      else toast(msg);
    } else if (res.skippedDays() > 0) {
      toast("이미 기록된 " + res.skippedDays() + "일은 건너뛰었습니다 · 복사할 새 날이 없습니다");
    } else {
      toast("이번 주에 복사할 새 날이 없습니다");
    }
  }

  /**
   * v0.4.9: 복사 되돌리기 뒤 [다시 복사] 재시도 — 같은 원본 날짜에서 지난주 복사(-1), 같은 주 요일
   * 복사(0…6), 또는 여러 요일 한 번에 복사(-2, mask)를 다시 실행한다.
   */
  private void retryCopy(String dateIso, int weekday, int mask) {
    LocalDate d = parseDateInput(dateIso);
    if (d == null) {
      toast("날짜를 읽을 수 없어 다시 복사하지 못했습니다");
      return;
    }
    if (weekday == HomeCalendar.RETRY_LAST_WEEK) copyLastWeekToSelected(d);
    else if (weekday == HomeCalendar.RETRY_WEEKDAYS) copySelectedToWeekdays(d, mask);
    else if (weekday >= 0 && weekday <= 6) copySelectedToWeekday(d, weekday);
    else toast("복사 종류를 알 수 없어 다시 복사하지 못했습니다");
  }

  /** v0.4.3 원탭 기록 바 버튼 하나 — 48dp 높이, 13sp medium, 주 버튼(정상)만 단색 채움. */
  private Button quickActionButton(String label, boolean primary, String desc, Runnable action) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    Views.controlText(b, 13);
    b.setTypeface(Views.medium());
    b.setTextColor(ink(primary ? R.color.op_on_primary : R.color.op_text));
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    GradientDrawable bg = Views.rounded(this, ink(primary ? R.color.op_primary : R.color.op_choice_fill), UiTokens.BUTTON_RADIUS_DP);
    if (!primary) bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_outline));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    b.setPadding(dp(UiTokens.SPACE_8_DP), 0, dp(UiTokens.SPACE_8_DP), 0);
    b.setMinHeight(dp(UiTokens.MIN_TOUCH_DP));
    b.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
    b.setMinWidth(dp(UiTokens.MIN_TOUCH_DP));
    b.setSingleLine(true);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setIncludeFontPadding(false);
    b.setGravity(Gravity.CENTER);
    b.setContentDescription(desc);
    b.setOnClickListener(v -> action.run());
    return b;
  }

  /** v0.4.3 원탭 기록 실행 — [정상]=0 · [연장 +]=1 · [휴무]=2. */
  private void onQuickRecord(int action, LocalDate date, List<Workplace> shownWorkplaces) {
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    String wid = HomeCalendar.quickWorkplaceId(shownWorkplaces, activeWorkplaceId);
    if (wid == null) {
      toast("보관되지 않은 근무지가 없습니다. [설정]의 근무지 관리에서 [복구]해 주세요");
      return;
    }
    HomeCalendar.QuickResult qr;
    if (action == 0) qr = HomeCalendar.addNormal(data, date.toString(), wid);
    else if (action == 1) qr = HomeCalendar.addOvertime(data, date.toString(), wid);
    else qr = HomeCalendar.addOff(data, date.toString(), wid);
    if (!qr.ok) {
      toast(qr.message);
      return;
    }
    activeWorkplaceId = wid;
    saveData();
    render();
    // v0.4.4: 성공한 원탭 기록은 토스트 대신 바로 위 [되돌리기] 막대로 알리고, 한 번에 되돌릴 수 있게 한다.
    pendingUndo = qr.undo;
    if (pendingUndo != null && pendingUndo.canUndo()) showUndoBar(qr.message);
    else toast(qr.message);
  }

  /** v0.4.4: 원탭 기록 직후 [되돌리기] 막대를 탭 바 바로 위에 띄운다. 5초 뒤 또는 화면을 다시 그리면 사라진다. */
  private void showUndoBar(String message) {
    if (!alive() || pendingUndo == null || !pendingUndo.canUndo()) return;
    showActionBar(message, "되돌리기", message + ". 방금 기록을 되돌리기", () -> applyUndo());
  }

  /**
   * v0.4.9: 탭 바 바로 위 5초 동작 막대([되돌리기]·복사 되돌리기 뒤 [다시 복사]가 같은 막대를 쓴다).
   * 48dp 터치 버튼 하나, 본문은 TalkBack이 버튼 설명으로 읽고 글자는 장식으로 숨긴다.
   */
  private void showActionBar(String message, String actionLabel, String actionDesc, final Runnable action) {
    if (!alive() || action == null) return;
    final String label = actionLabel == null ? "" : actionLabel;
    removeUndoBarView();
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
    bar.setPadding(dp(UiTokens.SPACE_16_DP), 0, dp(UiTokens.SPACE_8_DP), 0);
    GradientDrawable bg = Views.rounded(this, ink(R.color.op_primary), UiTokens.BUTTON_RADIUS_DP);
    bar.setBackground(bg);
    final String safeMessage = message == null ? "" : message;
    bar.setContentDescription(safeMessage + ", " + label + " 버튼");

    TextView words = new TextView(this);
    words.setText(safeMessage);
    Views.controlText(words, 13);
    words.setTypeface(Views.medium());
    words.setTextColor(ink(R.color.op_on_primary));
    words.setSingleLine(true);
    words.setEllipsize(TextUtils.TruncateAt.END);
    words.setIncludeFontPadding(false);
    words.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    bar.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));

    Button undo = new Button(this);
    undo.setText(label);
    undo.setAllCaps(false);
    Views.controlText(undo, 13);
    undo.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    undo.setTextColor(ink(R.color.op_on_primary));
    undo.setStateListAnimator(null);
    undo.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null));
    undo.setMinHeight(dp(UiTokens.MIN_TOUCH_DP));
    undo.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
    undo.setMinWidth(dp(UiTokens.MIN_TOUCH_DP));
    undo.setPadding(dp(UiTokens.SPACE_8_DP), 0, dp(UiTokens.SPACE_8_DP), 0);
    undo.setSingleLine(true);
    undo.setIncludeFontPadding(false);
    undo.setContentDescription(actionDesc == null ? "" : actionDesc);
    undo.setOnClickListener(v -> action.run());
    bar.addView(undo, new LinearLayout.LayoutParams(-2, dp(UiTokens.MIN_TOUCH_DP)));

    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2);
    lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    lp.setMargins(dp(UiTokens.PAGE_SIDE_DP), 0, dp(UiTokens.PAGE_SIDE_DP),
        dp(Views.NAV_BAR_HEIGHT_DP + Views.NAV_BAR_MARGIN_DP + UiTokens.SPACE_8_DP));
    frame.setClipChildren(false);
    frame.setClipToPadding(false);
    frame.addView(bar, lp);
    undoBar = bar;
    main.removeCallbacks(undoExpire);
    main.postDelayed(undoExpire, UNDO_SHOW_MS);
  }

  /** v0.4.4: [되돌리기]를 누르면 방금 바꾼 근무·휴무·특근 표시만 이전 상태로 되돌린다. */
  private void applyUndo() {
    HomeCalendar.Undo u = pendingUndo;
    clearUndoBar();
    if (u == null) return;
    boolean reverted = HomeCalendar.undo(data, u);
    if (reverted) {
      saveData();
      render();
      String undone = u.doneText != null && !u.doneText.isEmpty() ? u.doneText
          : (u.label == null || u.label.isEmpty() ? "방금 기록" : u.label) + "을(를) 되돌렸습니다";
      // v0.4.9: 복사 되돌리기 뒤에는 5초 [다시 복사] 재시도 막대 — 원래 복사를 한 번에 다시 한다.
      if (HomeCalendar.hasCopyRetry(u)) {
        showActionBar(undone, "다시 복사", undone + ". 같은 복사를 다시 하기",
            () -> retryCopy(u.retryDate, u.retryWeekday, u.retryMask));
      } else {
        toast(undone);
      }
    } else {
      toast("이미 바뀐 기록이라 되돌릴 수 없습니다");
    }
  }

  /** v0.4.4: 되돌리기 기회를 끝낸다(막대 제거 · 예약된 자동 숨김 취소 · 되돌리기 정보 비움). */
  private void clearUndoBar() {
    main.removeCallbacks(undoExpire);
    removeUndoBarView();
    pendingUndo = null;
  }

  private void removeUndoBarView() {
    if (undoBar != null) {
      android.view.ViewParent parent = undoBar.getParent();
      if (parent instanceof android.view.ViewGroup) ((android.view.ViewGroup) parent).removeView(undoBar);
      undoBar = null;
    }
  }

  private final Runnable undoExpire = new Runnable() {
    @Override
    public void run() {
      if (!alive()) return;
      pendingUndo = null;
      removeUndoBarView();
    }
  };

  /**
   * v0.3.4: 달력 탭 위 한 줄 컴팩트 카드 — 고정 휴무·연차 잔여 요약 + 다가오는 공휴일 미리보기(HolidayPreview).
   * \"고정 휴무 6일 중 2일 사용 (잔여 4일) · 연차 14.5일 남음 (연 15일)\" / \"다가오는 공휴일 · 1/1 신정 · D-5\".
   * 글은 줄바꿈을 허용해 360dp에서 길면 다음 줄로 넘어가고 잘리지 않는다. 화면에 보이는 근무지·모드 필터를 그대로 따른다.
   */
  private void buildUpcomingStrip(LinearLayout page, List<Workplace> shownWorkplaces, List<Shift> shownShifts) {
    HolidayPreview.Strip st = HolidayPreview.strip(shownWorkplaces, calendarLeaves(shownWorkplaces), shownShifts,
        LocalDate.now(), year, month);
    if (st.isEmpty()) return;
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(0, dp(UiTokens.SPACE_8_DP), 0, dp(UiTokens.SPACE_8_DP));
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
    clp.setMargins(0, 0, 0, dp(UiTokens.SPACE_8_DP));
    page.addView(card, clp);
    card.setContentDescription(st.accessibilityLabel());
    if (st.hasOffLine()) {
      TextView off = textLabel(st.offLine, Views.BODY, R.color.op_text, true);
      off.setLineSpacing(0, 1.15f);
      off.setContentDescription(st.offLine);
      card.addView(off);
    }
    if (st.hasHolidayLine()) {
      TextView hol = textLabel(st.holidayLine, Views.CAPTION, R.color.op_text_secondary, true);
      hol.setLineSpacing(0, 1.15f);
      hol.setContentDescription(st.holidayLine);
      LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
      hlp.setMargins(0, dp(2), 0, 0);
      card.addView(hol, hlp);
    }
  }

  /**
   * v0.3.3: 출근 중(clock-in)일 때만 달력 탭 위에 붙는 한 줄 컴팩트 카드.
   * 예: "근무 중 · 2시간 15분 · 예상 약 24,500원" (월급제는 기본 시간 밖 연장수당만 별도 표기).
   * 갱신은 화면이 보일 때만 도는 Handler(updateTimerViews, 30초 주기)가 이 TextView만 바꾼다.
   */
  private void buildLivePayStrip(LinearLayout page) {
    long at = clockInAt();
    if (at <= 0L) return;
    Workplace w = data.workplace(clockInWorkplace());
    if (w == null) return;
    LivePay.State st = LivePay.of(at, System.currentTimeMillis(), w);
    if (!st.active) return;
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP), dp(UiTokens.SPACE_16_DP), dp(UiTokens.SPACE_8_DP));
    card.setBackground(Views.rounded(this, ink(R.color.op_primary_container), UiTokens.FIELD_RADIUS_DP));
    LinearLayout.LayoutParams lclp = new LinearLayout.LayoutParams(-1, -2);
    lclp.setMargins(0, 0, 0, dp(UiTokens.SPACE_8_DP));
    page.addView(card, lclp);
    card.setClickable(true);
    card.setFocusable(true);
    card.setContentDescription(st.accessibilityLabel() + ", 눌러서 오늘 근무 상세");
    card.setOnClickListener(v -> showDayDialog(LocalDate.now()));
    livePayView = textLabel(st.compactLine(), Views.BODY, R.color.op_text, true);
    livePayView.setSingleLine(true);
    livePayView.setEllipsize(TextUtils.TruncateAt.END);
    livePayView.setContentDescription(st.accessibilityLabel());
    card.addView(livePayView);
  }

  /** v0.2.6: 급여 모드 필터 값 정리 — "" / "HOURLY" / "SALARY"만 인정. */
  private static String normalizeModeFilter(String raw) {
    if (PayRules.PAY_HOURLY.equals(raw) || PayRules.PAY_SALARY.equals(raw)) return raw;
    return "";
  }

  /** v0.2.6: 알바(시급제)와 정직원(월급제) 근무지가 둘 다 있을 때만 모드 전환 칩을 보여 준다. */
  private boolean hasBothPayModes() {
    boolean hourly = false, salary = false;
    for (Workplace w : data.workplaces) {
      if (w == null) continue;
      if (w.isSalaried()) salary = true;
      else hourly = true;
    }
    return hourly && salary;
  }

  /** v0.2.6: 달력 모드 필터에 맞는 근무지 목록(전체면 데이터 그대로). */
  private List<Workplace> calendarWorkplaces() {
    if (modeFilter == null || modeFilter.isEmpty()) return data.workplaces;
    List<Workplace> out = new ArrayList<>();
    for (Workplace w : data.workplaces) {
      if (w != null && modeFilter.equals(w.effectivePayType())) out.add(w);
    }
    return out;
  }

  private List<Shift> calendarShifts(List<Workplace> workplaces) {
    if (modeFilter == null || modeFilter.isEmpty()) return data.shifts;
    List<String> ids = new ArrayList<>();
    for (Workplace w : workplaces) ids.add(w.id);
    List<Shift> out = new ArrayList<>();
    for (Shift s : data.shifts) if (s != null && ids.contains(s.workplaceId)) out.add(s);
    return out;
  }

  private List<LeaveEntry> calendarLeaves(List<Workplace> workplaces) {
    if (modeFilter == null || modeFilter.isEmpty()) return data.leaves;
    List<String> ids = new ArrayList<>();
    for (Workplace w : workplaces) ids.add(w.id);
    List<LeaveEntry> out = new ArrayList<>();
    for (LeaveEntry e : data.leaves) {
      if (e == null) continue;
      if (e.workplaceId == null || e.workplaceId.isEmpty() || ids.contains(e.workplaceId)) out.add(e);
    }
    return out;
  }

  /** v0.2.6: 알바·정직원이 둘 다 있을 때만 보이는 작은 3분할 칩 — 전체 / 알바 / 정직원. */
  private View calendarModeSwitcher() {
    LinearLayout row = chipRow();
    row.setGravity(Gravity.CENTER);
    final String[] keys = {"", PayRules.PAY_HOURLY, PayRules.PAY_SALARY};
    final String[] labels = {"전체", "알바", "정직원"};
    for (int i = 0; i < keys.length; i++) {
      final String key = keys[i];
      TextView chip = choiceChip(labels[i], key.equals(modeFilter), () -> {
        if (key.equals(modeFilter)) return;
        modeFilter = key;
        scrollToTopNext = true;
        render();
      });
      chip.setContentDescription(labels[i] + " 모드" + (key.equals(modeFilter) ? " 선택됨" : ""));
      row.addView(chip);
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, 0, 0, dp(2));
    row.setLayoutParams(lp);
    return row;
  }

  /** v0.4.2 1줄 헤더: 근무지가 하나면 이름, 여러 곳이면 "첫 근무지 외 N곳", 없으면 "내 급여". */
  private String workplaceHeadline(List<Workplace> workplaces) {
    if (workplaces == null || workplaces.isEmpty()) return "내 급여";
    Workplace first = workplaces.get(0);
    String name = first == null || first.name == null || first.name.trim().isEmpty() ? "내 급여" : first.name.trim();
    return workplaces.size() <= 1 ? name : name + " 외 " + (workplaces.size() - 1) + "곳";
  }

  /** v0.2.5: 달력 위 한 줄 요약 — 빈 달은 「1월 · 등록된 근무 없음」, 근무가 있으면 「12월 예상 1,240,000원 · 근무 12일」. */
  private String monthSummaryLine(PayCalculator.Result r) {
    if (r == null) return CalendarSummary.line(month, 0L, 0, 0);
    return CalendarSummary.line(month, r.net, r.workedDays, r.shiftCount);
  }

  /**
   * 월 목표 실수령액 대비 진행률 막대(v0.0.3). 목표가 0이면 그리지 않는다.
   * 막대는 단색 무지개 없이 선택 배경 위에 단색 채움(달성하면 초록, 미달이면 파랑)만 쓴다.
   */
  private void addGoalProgress(LinearLayout card, long goal, long net) {
    if (goal <= 0L) return;
    final GoalProgress g = GoalProgress.of(goal, net);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
    bp.setMargins(0, dp(12), 0, 0);
    card.addView(box, bp);

    LinearLayout track = new LinearLayout(this);
    track.setOrientation(LinearLayout.HORIZONTAL);
    GradientDrawable tg = new GradientDrawable();
    tg.setCornerRadius(dp(999));
    tg.setColor(ink(R.color.op_choice_fill));
    track.setBackground(tg);
    track.setClipToOutline(true);
    track.setContentDescription(g.accessibilityLabel());
    int fill = g.barPercent();
    if (fill > 0) {
      View f = new View(this);
      GradientDrawable fg = new GradientDrawable();
      fg.setCornerRadius(dp(999));
      fg.setColor(ink(g.reached() ? R.color.op_success : R.color.op_primary));
      f.setBackground(fg);
      track.addView(f, new LinearLayout.LayoutParams(0, -1, fill));
    }
    if (fill < 100) track.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 100 - fill));
    box.addView(track, new LinearLayout.LayoutParams(-1, dp(10)));

    LinearLayout words = horizontal();
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1, -2);
    wp.setMargins(0, dp(6), 0, 0);
    box.addView(words, wp);
    TextView label = textLabel(g.label(), Views.CAPTION, R.color.op_text_secondary, true);
    label.setContentDescription(g.accessibilityLabel());
    words.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView pct = textLabel(g.percent() + "%", Views.CAPTION, g.reached() ? R.color.op_success : R.color.op_primary, true);
    words.addView(pct);
  }

  /**
   * v0.1.6: 정산 요약 카드에 월 목표 잔여/초과·최저임금 충족 여부를 요약 배지로 보여 준다.
   * 배지는 각각 한 줄에 놓고 화면 폭이 좁아도 문구가 잘리지 않게 줄바꿈을 허용한다.
   */
  private void addSummaryBadges(LinearLayout card, long goal, long net, PayStats st) {
    java.util.List<PaySummaryBadges.Badge> badges = PaySummaryBadges.of(goal, net, st);
    if (badges.isEmpty()) return;
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
    bp.setMargins(0, dp(8), 0, 0);
    card.addView(box, bp);
    for (int i = 0; i < badges.size(); i++) {
      PaySummaryBadges.Badge b = badges.get(i);
      int fg;
      int bg;
      switch (b.tone) {
        case PaySummaryBadges.TONE_SUCCESS:
          fg = R.color.op_success;
          bg = R.color.op_success_container;
          break;
        case PaySummaryBadges.TONE_WARNING:
          fg = R.color.op_warning;
          bg = R.color.op_warning_container;
          break;
        case PaySummaryBadges.TONE_PRIMARY:
          fg = R.color.op_on_primary_container;
          bg = R.color.op_primary_container;
          break;
        default:
          fg = R.color.op_text;
          bg = R.color.op_choice_fill;
      }
      TextView badge = tag(b.text, fg, bg);
      Views.controlText(badge, 12);
      badge.setSingleLine(false);
      badge.setContentDescription(b.a11y);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMargins(0, dp(6), 0, 0);
      box.addView(badge, lp);
    }
  }

  /**
   * v0.0.4: 근무지 필터별 통계 요약 — 총 근무시간·평균 시급(시간 가중)·주휴수당 비중(세전 대비)·
   * 최저임금 대비(연도별 최저시급 가중). 선택한 정산 기간과 근무지 필터의 결과 r로 계산한다.
   */
  private void addStatsSummary(LinearLayout card, PayCalculator.Result r, String filter) {
    if (r == null) return;
    PayStats st = PayStats.of(r, data.shifts, filter);
    Views.divider(card);
    Workplace fw = filter == null || filter.isEmpty() ? null : data.workplace(filter);
    String who = fw == null ? "전체 근무지" : "'" + fw.name + "'만";
    String period = r.from != null && r.toExclusive != null ? PayCycle.rangeLabel(r.from, r.toExclusive) : "";
    TextView head = textLabel("통계 요약 · " + who + (period.isEmpty() ? "" : " (" + period + ")"), Views.CAPTION, R.color.op_text_secondary, true);
    card.addView(head);
    LinearLayout row1 = horizontal();
    LinearLayout.LayoutParams r1p = new LinearLayout.LayoutParams(-1, -2);
    r1p.setMargins(0, dp(8), 0, 0);
    card.addView(row1, r1p);
    row1.addView(statCell("평균 시급", st.averageHourlyLabel()), new LinearLayout.LayoutParams(0, -2, 1f));
    row1.addView(statCell("주휴수당 비중", st.weeklyShareLabel()), new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout row2 = horizontal();
    LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
    r2p.setMargins(0, dp(8), 0, 0);
    card.addView(row2, r2p);
    row2.addView(statCell("최저임금 대비", st.minWageRatioLabel()), new LinearLayout.LayoutParams(0, -2, 1f));
    row2.addView(statCell("총 근무시간", PayRules.hoursLabel(st.minutes)), new LinearLayout.LayoutParams(0, -2, 1f));
    Views.caption(card, st.caption());
    TextView sentence = textLabel(st.minWageSentence(), Views.CAPTION, R.color.op_text_secondary, false);
    sentence.setLineSpacing(0, 1.15f);
    card.addView(sentence);
  }

  private LinearLayout statCell(String label, String value) {
    LinearLayout cell = new LinearLayout(this);
    cell.setOrientation(LinearLayout.VERTICAL);
    TextView l = textLabel(label, 11, R.color.op_text_muted, false);
    cell.addView(l);
    TextView v = textLabel(value, Views.BODY, R.color.op_text, true);
    v.setSingleLine(true);
    v.setEllipsize(TextUtils.TruncateAt.END);
    Views.tabular(v);
    cell.addView(v);
    return cell;
  }

  /**
   * v0.4.3: 화면 중앙 60~70%를 차지하는 풀-폭 메인 클린 달력.
   * 가중치(weight) 행이 남은 높이를 채우되, 아주 짧은 화면에서도 찌그러지지 않게
   * 최소 높이({@link NarrowLayout#calendarMinGridHeightDp})를 보장하고 페이지가 스크롤된다.
   * 격자선·카드 박스는 0%, 태블릿 가로에서는 최대 720dp로 가운데 정렬한다.
   */
  private void buildCalendarGrid(LinearLayout page, LocalDate today, PayCalculator.Result monthResult,
      List<Workplace> workplaces, List<Shift> shifts) {
    boolean wide = Views.wide(this);
    int widthDp = getResources().getConfiguration().screenWidthDp;
    int weekRows = CalendarGrid.weekRows(year, month);

    // v0.2.5: 달력 격자를 좌우로 밀면 이전/다음 달 — 가로 48dp 이상 또는 빠른 가로 플링만 반영한다.
    SwipeFrameLayout holder = new SwipeFrameLayout(this, (v, direction) -> {
      v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
      shiftMonth(direction == CalendarSwipe.NEXT_MONTH ? 1 : -1);
    });
    // v0.4.3: 최소 높이 + weight 1 — 한 화면에 다 들어가면 남는 높이를 모두 달력이 갖고, 모자라면 페이지가 스크롤된다.
    LinearLayout.LayoutParams holderLp = new LinearLayout.LayoutParams(
        -1, dp(NarrowLayout.calendarMinGridHeightDp(widthDp, weekRows)), 1f);
    holderLp.setMargins(0, 0, 0, dp(2));
    page.addView(holder, holderLp);

    // v0.4.2 클린 달력: 카드 박스·격자선 없이 순수 배경 위 날짜와 작은 점/금액만.
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(null);
    int padH = NarrowLayout.calendarCardPadDp(widthDp);
    card.setPadding(0, 0, 0, 0);
    int gridW = wide
        ? Math.min(dp(720), getResources().getDisplayMetrics().widthPixels - dp(2 * NarrowLayout.pageSideDp(widthDp)))
        : -1;
    holder.addView(card, new FrameLayout.LayoutParams(gridW, -1, Gravity.CENTER_HORIZONTAL));

    // 요일 머리글 (일~토)
    LinearLayout head = horizontal();
    head.setGravity(Gravity.CENTER);
    for (int i = 0; i < 7; i++) {
      TextView t = new TextView(this);
      t.setText(WEEKDAY_KO[i]);
      Views.controlText(t, wide ? 13 : 11);
      t.setTypeface(Views.medium());
      t.setGravity(Gravity.CENTER);
      t.setTextColor(ink(i == 0 ? R.color.cal_sunday : i == 6 ? R.color.cal_saturday : R.color.op_text_secondary));
      head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
    }
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
    hp.setMargins(0, 0, 0, dp(UiTokens.SPACE_8_DP));
    card.addView(head, hp);

    // v0.2.6: 날짜 칸에 휴무·휴가 태그를 보여 주려고 LeaveEntry 목록도 넘긴다.
    List<List<CalendarGrid.Cell>> weeks = CalendarGrid.build(year, month, today, workplaces, shifts, calendarLeaves(workplaces));
    // v0.2.9: 시스템 글꼴 배율을 달력 글자 상한(1.2×)으로 자른 예산에 넣고, v0.4.3에서는 연장 태그 줄까지 함께 센다.
    int heightDp = getResources().getConfiguration().screenHeightDp;
    float fontScale = getResources().getConfiguration().fontScale;
    for (List<CalendarGrid.Cell> week : weeks) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      for (CalendarGrid.Cell cell : week) {
        boolean hasTag = cell.inMonth && !cell.leaves.isEmpty();
        boolean hasHoliday = cell.inMonth && cell.holidayName != null;
        boolean hasOvertime = cell.inMonth && !HomeCalendar.extraTag(cell).isEmpty();
        NarrowLayout.CalendarCellFit fit = NarrowLayout.calendarCellFit(
            widthDp, heightDp, weekRows, hasHoliday, hasTag, cell.shifts.size(), hasOvertime, fontScale);
        row.addView(buildDayCell(cell, fit), new LinearLayout.LayoutParams(0, -1, 1f));
      }
      card.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));
    }
  }

  /**
   * v0.4.3 달력 칸 — 날짜 원(오늘 링·선택일 반전 원) 아래에 근무 유형별 짧은 태그 + 은은한 상태 점
   * ({@code 16-22} · {@code 연차} · {@code 휴무} · 공휴일), 연장·특근 태그({@code 연+2}·{@code 특근}),
   * 예상 일당/수당 숫자(tabular-nums, {@code 12.5만})를 세로 예산에 맞게 보여 준다.
   */
  private View buildDayCell(final CalendarGrid.Cell cell, NarrowLayout.CalendarCellFit fit) {
    int widthDp = getResources().getConfiguration().screenWidthDp;
    int cellPad = (int) NarrowLayout.calendarCellPadDp(widthDp);
    final boolean selected = cell.inMonth && cell.date.toString().equals(selectedDate);
    Shift workShift = HomeCalendar.firstWorkingShift(cell.shifts);
    Shift leaveShift = HomeCalendar.firstLeaveShift(cell.shifts);
    LeaveEntry firstLeave = cell.leaves.isEmpty() ? null : cell.leaves.get(0);
    String primaryTag = HomeCalendar.cellTag(cell);
    String extraTag = HomeCalendar.extraTag(cell);

    LinearLayout cellBox = new LinearLayout(this);
    cellBox.setOrientation(LinearLayout.VERTICAL);
    cellBox.setPadding(dp(cellPad), dp(3), dp(cellPad), dp(2));
    cellBox.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
    cellBox.setClipChildren(true);
    // v0.4.3: 격자선은 0% 그대로 — 선택한 날만 은은한 표면 하이라이트 + 날짜 반전 원.
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(UiTokens.CARD_INNER_RADIUS_DP));
    bg.setColor(selected ? ink(R.color.op_choice_fill) : 0x00000000);
    cellBox.setBackground(bg);
    if (cell.inMonth) {
      cellBox.setClickable(true);
      cellBox.setFocusable(true);
      // v0.4.3: 날짜를 누르면 그 날을 선택하고 달력 바로 아래 요약·원탭 기록 바를 바로 바꾼다.
      // 전체 편집(수정·삭제·템플릿)은 기록 바의 [상세] 버튼으로 연다.
      cellBox.setOnClickListener(v -> {
        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        selectedDate = cell.date.toString();
        render();
      });
      // v0.0.5: 날짜 길게 누르기 → 그날 근무를 내일·모레·다음 주 같은 요일 등 다른 날로 복사
      cellBox.setOnLongClickListener(v -> {
        openQuickCopyDialog(cell.date);
        return true;
      });
      String a11yTag = workShift != null ? workShift.timeLabel()
          : leaveShift != null ? leaveShift.leaveShortLabel()
          : cell.absentCount > 0 ? "결근"
          : firstLeave != null ? firstLeave.kindLabel()
          : cell.holidayName != null ? cell.holidayName : "";
      String copyHint = cell.shifts.isEmpty() ? "" : ", 길게 누르면 그날 근무를 다른 날로 복사";
      cellBox.setContentDescription(cell.date.getMonthValue() + "월 " + cell.date.getDayOfMonth() + "일"
          + (a11yTag.isEmpty() ? "" : ", " + a11yTag)
          + (cell.minutes > 0 ? ", " + PayRules.hoursLabel(cell.minutes) : "")
          + (cell.pay > 0 ? ", 약 " + PayRules.won(cell.pay) + "원" : "")
          + (selected ? ", 선택됨" : "")
          + copyHint);
    }

    // 날짜 숫자 — v0.2.9: 칸 세로 예산이 고른 단계(fit.dayCircleDp·fit.dayTextSp)를 그대로 쓴다
    // (짧은 가로 화면 6주 달에서는 원과 숫자가 함께 작아져 칸을 넘지 않는다).
    TextView day = new TextView(this);
    day.setText(String.valueOf(cell.date.getDayOfMonth()));
    Views.controlText(day, fit.dayTextSp);
    day.setTypeface(Views.medium());
    // v0.2.9: 작은 날짜 원(14~20dp 단계)에서도 숫자가 원 밖으로 잘리지 않게 기본 글자 여백을 없앤다.
    day.setIncludeFontPadding(false);
    day.setGravity(Gravity.CENTER);
    int tone = CalendarGrid.dateTone(cell);
    int colorRes = tone == 1 ? R.color.cal_sunday : tone == 2 ? R.color.cal_saturday : R.color.op_text;
    day.setTextColor(ink(colorRes));
    int size = dp(fit.dayCircleDp);
    day.setWidth(size);
    day.setHeight(size);
    if (selected) {
      // v0.4.1: 선택일만 반전 솔리드 원 — 잉크 채움(op_primary) + on_primary 글자.
      GradientDrawable circle = new GradientDrawable();
      circle.setShape(GradientDrawable.OVAL);
      circle.setColor(ink(R.color.op_primary));
      day.setBackground(circle);
      day.setTextColor(ink(R.color.op_on_primary));
    } else if (cell.today && cell.inMonth) {
      // v0.4.1: 오늘은 투명 채움 + 2dp 원형 링.
      GradientDrawable ring = new GradientDrawable();
      ring.setShape(GradientDrawable.OVAL);
      ring.setColor(0x00000000);
      ring.setStroke(Math.max(2, dp(2)), ink(R.color.op_primary));
      day.setBackground(ring);
      day.setTextColor(ink(colorRes));
    } else if (!cell.inMonth) {
      day.setAlpha(0.35f);
    }
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(size, size);
    dlp.setMargins(0, 0, 0, dp(1));
    cellBox.addView(day, dlp);

    // v0.4.3: 근무 유형별 짧은 태그 + 은은한 상태 점 — 16-22 / 연차 / 휴무 / 공휴일.
    if (fit.showTag && cell.inMonth && !primaryTag.isEmpty()) {
      int dotColor;
      int tagColorRes;
      if (workShift != null) {
        Workplace tw = data.workplace(workShift.workplaceId);
        dotColor = tw == null ? ink(R.color.op_primary) : Workplace.Colors.colorOf(tw.color);
        tagColorRes = R.color.op_text;
      } else if (leaveShift != null) {
        dotColor = ink(R.color.op_primary);
        tagColorRes = R.color.op_text;
      } else if (cell.absentCount > 0) {
        dotColor = ink(R.color.op_danger);
        tagColorRes = R.color.op_danger;
      } else if (firstLeave != null) {
        dotColor = ink(R.color.op_text_muted);
        tagColorRes = R.color.op_text_secondary;
      } else {
        dotColor = ink(R.color.cal_sunday);
        tagColorRes = R.color.cal_sunday;
      }
      LinearLayout tagRow = new LinearLayout(this);
      tagRow.setOrientation(LinearLayout.HORIZONTAL);
      tagRow.setGravity(Gravity.CENTER);
      View dot = new View(this);
      GradientDrawable dotBg = new GradientDrawable();
      dotBg.setShape(GradientDrawable.OVAL);
      dotBg.setColor(dotColor);
      dot.setBackground(dotBg);
      LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(4), dp(4));
      dotLp.setMargins(0, 0, dp(2), 0);
      tagRow.addView(dot, dotLp);
      TextView tag = new TextView(this);
      tag.setText(primaryTag);
      Views.controlText(tag, fit.chipTextSp);
      tag.setTypeface(Views.medium());
      tag.setTextColor(ink(tagColorRes));
      tag.setIncludeFontPadding(false);
      tag.setSingleLine(true);
      tag.setEllipsize(TextUtils.TruncateAt.END);
      tag.setMaxWidth(dp(Math.max(20, (int) NarrowLayout.calendarCellContentWidthDp(widthDp) - 6)));
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2);
      tlp.setMargins(0, 0, 0, 0);
      tagRow.addView(tag, tlp);
      tagRow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      cellBox.addView(tagRow, new LinearLayout.LayoutParams(-1, -2));
    }

    // v0.4.6: 360dp 좁은 화면에서 금액·태그 글자가 칸 밖으로 잘리지 않게 글자 수 예산을 먼저 계산한다.
    int chipMaxChars = NarrowLayout.calendarCellTextMaxChars(widthDp, fit.fontScale, fit.chipTextSp);

    // v0.4.3: 연장·특근 두 번째 태그 — 연+2 / 특근.
    if (fit.showOvertime && cell.inMonth && !extraTag.isEmpty()) {
      TextView ot = new TextView(this);
      ot.setText(HomeCalendar.fitCellText(extraTag, chipMaxChars));
      Views.controlText(ot, fit.chipTextSp);
      ot.setTypeface(Views.medium());
      ot.setTextColor(ink(R.color.op_text_secondary));
      ot.setIncludeFontPadding(false);
      ot.setSingleLine(true);
      ot.setEllipsize(TextUtils.TruncateAt.END);
      ot.setGravity(Gravity.CENTER);
      ot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      cellBox.addView(ot, new LinearLayout.LayoutParams(-1, -2));
    }

    // v0.4.3: 예상 일당/수당 숫자(tabular-nums) — 12.5만. 정직원 기본 시간 안(가산 0원)은 생략.
    // v0.4.6: 칸 글자 예산을 넘는 큰 금액(예: 1234.5만)은 1235만·1.2억으로 줄이거나 …로 자른다.
    if (cell.inMonth && cell.minutes > 0) {
      if (fit.showPay && cell.pay > 0) {
        float paySp = Math.min(fit.chipTextSp, 9f);
        int payMaxChars = NarrowLayout.calendarCellTextMaxChars(widthDp, fit.fontScale, paySp);
        TextView pay = new TextView(this);
        pay.setText(HomeCalendar.cellPayLabel(cell.pay, payMaxChars));
        Views.controlText(pay, paySp);
        Views.tabular(pay);
        pay.setTypeface(Views.medium());
        pay.setTextColor(ink(R.color.op_text_secondary));
        pay.setIncludeFontPadding(false);
        pay.setSingleLine(true);
        pay.setEllipsize(TextUtils.TruncateAt.END);
        pay.setGravity(Gravity.CENTER);
        pay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cellBox.addView(pay, new LinearLayout.LayoutParams(-1, -2));
      }
    }
    return cellBox;
  }

  /**
   * v0.0.5: 날짜 길게 누르기 — 그날 근무를 다른 날로 빠르게 복사한다. 내일·모레·다음 주 같은 요일
   * 빠른 선택 칩과 날짜 입력칸을 주고, 같은 날·근무지·시간의 근무가 이미 있으면 건너뛴다.
   */
  private void openQuickCopyDialog(final LocalDate source) {
    openQuickCopyDialog(source, source.plusDays(1).toString());
  }

  /** v0.0.9: initialDate를 주면 테마 전환 재그리기 때도 입력해 둔 날짜를 그대로 채운다. */
  private void openQuickCopyDialog(final LocalDate source, final String initialDate) {
    if (!alive()) return;
    List<Shift> list = new ArrayList<>();
    for (Shift s : data.shifts) if (s != null && source.toString().equals(s.date)) list.add(s);
    if (list.isEmpty()) {
      toast("이 날은 복사할 근무가 없습니다. 날짜를 눌러 근무를 추가하세요");
      return;
    }
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, source.getMonthValue() + "월 " + source.getDayOfMonth() + "일 근무 " + list.size()
        + "건을 다른 날로 복사합니다. 같은 날·근무지·시간의 근무가 이미 있으면 건너뜁니다.");

    content.addView(formLabel("복사할 날짜 (누르면 달력)"));
    final Button dateEdit = datePickerField(initialDate == null ? source.plusDays(1).toString() : initialDate);
    content.addView(dateEdit);

    content.addView(formLabel("빠른 선택"));
    LinearLayout quick = chipRow();
    final int[] offsets = {1, 2, 3, 7, 14};
    final String[] labels = {"내일", "모레", "3일 후", "다음 주 같은 요일", "2주 후"};
    for (int i = 0; i < offsets.length; i++) {
      final int off = offsets[i];
      quick.addView(choiceChip(labels[i], false, () -> setDatePickerValue(dateEdit, source.plusDays(off).toString())));
    }
    content.addView(scrollRow(quick), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "빠른 칩이나 달력 버튼으로 복사할 날짜를 고른 뒤 [복사]를 누르세요.");

    Dialog quickCopy = showFormDialog("근무 복사 · " + source.getMonthValue() + "/" + source.getDayOfMonth(), content, "복사", "취소", () -> {
      LocalDate target = parseDateInput(dateEdit.getText().toString());
      if (target == null) {
        toast("날짜를 2026-12-27 형식으로 입력해 주세요");
        return false;
      }
      if (target.equals(source)) {
        toast("같은 날짜에는 복사할 수 없습니다");
        return false;
      }
      int copied = ShiftPlanner.copyDay(data, source, target);
      if (copied <= 0) {
        toast("복사할 근무가 없거나 같은 근무가 이미 있습니다");
        return false;
      }
      saveData();
      year = target.getYear();
      month = target.getMonthValue();
      scrollToTopNext = true;
      toast(target.getMonthValue() + "/" + target.getDayOfMonth() + "에 근무 " + copied + "건을 복사했습니다");
      return true;
    }, null, false);
    // v0.0.9: 야간/주간 모드가 바뀌어도 입력한 날짜를 그대로 다시 띄운다.
    if (quickCopy != null) {
      activeDialogRebuilder = () -> openQuickCopyDialog(source, dateEdit.getText().toString());
    }
  }

  /**
   * v0.1.4: 날짜 상세의 [복제] — 근무 한 건(근무지·시작·종료·휴게·결근·메모)을 다른 날짜에 그대로
   * 복제한다. 날짜는 버튼형 달력 피커나 빠른 선택 칩(내일~2주 후)으로 고르고, 같은 날·근무지·시각의
   * 근무가 이미 있으면 복제하지 않고 안내한다.
   */
  private void openShiftDuplicateDialog(final Shift source) {
    openShiftDuplicateDialog(source, null);
  }

  /** v0.1.4: initialDate를 주면 테마 전환 재그리기 때도 입력해 둔 날짜를 그대로 채운다. */
  private void openShiftDuplicateDialog(final Shift source, final String initialDate) {
    if (!alive() || source == null) return;
    final Workplace w = data.workplace(source.workplaceId);
    final LocalDate sourceDate = parseDateInput(source.date);
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, DateTimeInput.dateLabel(source.date) + " " + source.timeLabel() + " · "
        + (w == null ? "알 수 없는 근무지" : w.name)
        + " 근무를 다른 날짜에 같은 내용으로 복제합니다. 같은 날·근무지·시각의 근무가 이미 있으면 건너뜁니다.");

    String nextDay = sourceDate == null ? LocalDate.now().plusDays(1).toString() : sourceDate.plusDays(1).toString();
    content.addView(formLabel("복제할 날짜 (누르면 달력)"));
    final Button dateEdit = datePickerField(initialDate == null ? nextDay : initialDate);
    content.addView(dateEdit);

    content.addView(formLabel("빠른 선택"));
    LinearLayout quick = chipRow();
    final int[] offsets = {1, 2, 3, 7, 14};
    final String[] labels = {"내일", "모레", "3일 후", "다음 주 같은 요일", "2주 후"};
    if (sourceDate != null) {
      for (int i = 0; i < offsets.length; i++) {
        final int off = offsets[i];
        quick.addView(choiceChip(labels[i], false, () -> setDatePickerValue(dateEdit, sourceDate.plusDays(off).toString())));
      }
    }
    content.addView(scrollRow(quick), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "빠른 칩이나 달력 버튼으로 복제할 날짜를 고른 뒤 [복제]를 누르세요.");

    Dialog dupDialog = showFormDialog("근무 복제", content, "복제", "취소", () -> {
      if (!data.shifts.contains(source)) {
        toast("이미 삭제된 근무 기록입니다");
        return true;
      }
      LocalDate target = parseDateInput(dateEdit.getText().toString());
      if (target == null) {
        toast("날짜를 2026-12-27 형식으로 입력해 주세요");
        return false;
      }
      if (target.toString().equals(source.date)) {
        toast("원래 날짜에는 복제할 수 없습니다");
        return false;
      }
      Shift copied = ShiftPlanner.copyShift(data, source, target);
      if (copied == null) {
        toast("복제하지 못했습니다. 같은 근무가 이미 있거나 근무지가 없습니다");
        return false;
      }
      saveData();
      year = target.getYear();
      month = target.getMonthValue();
      scrollToTopNext = true;
      toast(target.getMonthValue() + "/" + target.getDayOfMonth() + "에 근무를 복제했습니다");
      return true;
    }, null, false);
    // v0.1.4: 야간/주간 모드가 바뀌어도 고른 날짜를 그대로 다시 띄운다.
    if (dupDialog != null) {
      activeDialogRebuilder = () -> openShiftDuplicateDialog(source, dateEdit.getText().toString());
    }
  }

  /**
   * v0.0.6: ShiftPlanner.addTemplate로 추가한다 — 같은 날·근무지·시각의 근무가 이미 있으면 건너뛴다.
   * v0.1.3: 달력 빠른 등록 카드가 없어져 날짜 상세의 템플릿 칩이 이 경로를 쓴다. 추가했으면 true.
   */
  private boolean addShiftFromTemplate(ShiftTemplate t, LocalDate date) {
    // v0.6.10 감사: 템플릿 대체 근무지로 쓰는 활성 근무지가 보관 상태가 아니도록 먼저 보정한다.
    ensureActiveWorkplaceOpen();
    ShiftPlanner.TemplateAdd added = ShiftPlanner.addTemplate(data, t, date, activeWorkplaceId);
    if (added.added()) {
      saveData();
      toast(added.workplace.name + " · " + t.name + " 근무를 추가했습니다 (" + date.getMonthValue() + "/" + date.getDayOfMonth() + ")");
      render();
      return true;
    } else if (added.duplicate()) {
      toast(added.workplace.name + " · " + t.name + " 근무가 이미 있습니다");
    } else {
      toast("먼저 근무지를 추가해 주세요");
    }
    return false;
  }

  /**
   * v0.3.2: 반복 근무 패턴 한 번에 채우기 — 근무지·채울 내용(근무/정기 휴무)·템플릿·출퇴근 시간·휴게·
   * 요일(월~일)·기간(시작일~종료일)·기존 기록 덮어쓰기 여부를 고르고 {@link PatternFill#apply}로 채운다.
   */
  private void openPatternFillDialog(LocalDate defaultStart) {
    if (!alive()) return;
    final List<Workplace> wChoices = selectableWorkplaces(null);
    if (wChoices.isEmpty()) {
      toast("보관되지 않은 근무지가 없습니다. [설정]의 근무지 관리에서 [복구]해 주세요");
      return;
    }
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, "요일·기간을 고르면 그 날들에 같은 출퇴근 시간(또는 정기 휴무)을 한 번에 채웁니다. 이미 그 근무지 근무가 있는 날은 기본으로 건너뜁니다.");

    content.addView(formLabel("근무지"));
    final String[] wid = {containsWorkplace(wChoices, activeWorkplaceId) ? activeWorkplaceId : wChoices.get(0).id};
    final List<TextView> wChips = new ArrayList<>();
    LinearLayout wRow = chipRow();
    for (final Workplace w : wChoices) {
      TextView chip = choiceChip(w.name, w.id.equals(wid[0]), () -> {
        wid[0] = w.id;
        for (int i = 0; i < wChips.size(); i++) restyleChip(wChips.get(i), wChoices.get(i).id.equals(wid[0]));
      });
      wChips.add(chip);
      wRow.addView(chip);
    }
    content.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("채울 내용"));
    final boolean[] offDay = {false};
    final LinearLayout modeRow = chipRow();
    final TextView workChip = choiceChip("근무", true, () -> {});
    final TextView offChip = choiceChip("정기 휴무", false, () -> {});
    modeRow.addView(workChip);
    modeRow.addView(offChip);
    content.addView(scrollRow(modeRow), new LinearLayout.LayoutParams(-1, -2));

    // ---- 근무 시간(정기 휴무를 고르면 숨김)
    final LinearLayout timeBox = new LinearLayout(this);
    timeBox.setOrientation(LinearLayout.VERTICAL);
    LinearLayout timeRow = new LinearLayout(this);
    timeRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    left.addView(formLabel("출근 시각 (누르면 시/분 선택)"));
    final Button startEdit = timePickerField("09:00", DateTimeInput.DEFAULT_START_MIN);
    left.addView(startEdit);
    LinearLayout right = new LinearLayout(this);
    right.setOrientation(LinearLayout.VERTICAL);
    right.addView(formLabel("퇴근 시각 (자정 넘기면 02:00)"));
    final Button endEdit = timePickerField("15:00", DateTimeInput.DEFAULT_END_MIN);
    right.addView(endEdit);
    LinearLayout.LayoutParams half1 = new LinearLayout.LayoutParams(0, -2, 1f);
    half1.setMargins(0, 0, dp(8), 0);
    timeRow.addView(left, half1);
    timeRow.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
    timeBox.addView(timeRow);
    timeBox.addView(formLabel("휴게시간 (분)"));
    final EditText breakEdit = field("0", String.valueOf(data.workplace(wid[0]) == null ? 0 : data.workplace(wid[0]).breakMinutes), InputType.TYPE_CLASS_NUMBER);
    timeBox.addView(breakEdit);
    // v0.4.5: 휴게시간(분) 직접 입력 — 범위 밖·비숫자는 인라인 오류와 함께 저장을 막는다.
    final NumberCheck breakCheck = attachNumberCheck(timeBox, breakEdit, 0, Shift.MAX_SPAN_MINUTES, "휴게시간(분)", true);
    if (!data.templates.isEmpty()) {
      timeBox.addView(formLabel("템플릿으로 시간 채우기 (누르면 시각·휴게가 채워집니다)"));
      LinearLayout tplRow = chipRow();
      for (final ShiftTemplate t : data.templates) {
        TextView chip = choiceChip(t.name, false, () -> {
          setTimePickerValue(startEdit, t.startMin);
          setTimePickerValue(endEdit, t.endMin);
          breakEdit.setText(String.valueOf(Math.max(0, t.breakMinutes)));
        });
        tplRow.addView(chip);
      }
      timeBox.addView(scrollRow(tplRow), new LinearLayout.LayoutParams(-1, -2));
    }
    content.addView(timeBox, new LinearLayout.LayoutParams(-1, -2));

    // ---- 요일
    content.addView(formLabel("반복할 요일"));
    final boolean[] days = {true, true, true, true, true, false, false}; // 월~금
    final List<TextView> dayChips = new ArrayList<>();
    LinearLayout dayRow = chipRow();
    final Runnable[] refreshPreview = new Runnable[1];
    for (int i = 0; i < 7; i++) {
      final int idx = i;
      TextView chip = choiceChip(WEEKDAY_MON_KO[i], days[i], () -> {
        days[idx] = !days[idx];
        restyleChip(dayChips.get(idx), days[idx]);
        if (refreshPreview[0] != null) refreshPreview[0].run();
      });
      dayChips.add(chip);
      dayRow.addView(chip);
    }
    content.addView(scrollRow(dayRow), new LinearLayout.LayoutParams(-1, -2));

    // ---- 기간
    content.addView(formLabel("기간 (시작일 ~ 종료일 포함)"));
    LocalDate s0 = defaultStart != null ? defaultStart : LocalDate.now();
    final Button fromEdit = datePickerField(s0.toString());
    final Button toEdit = datePickerField(s0.plusDays(27).toString());
    LinearLayout periodRow = new LinearLayout(this);
    periodRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout pLeft = new LinearLayout(this);
    pLeft.setOrientation(LinearLayout.VERTICAL);
    pLeft.addView(formLabel("시작일"));
    pLeft.addView(fromEdit);
    LinearLayout pRight = new LinearLayout(this);
    pRight.setOrientation(LinearLayout.VERTICAL);
    pRight.addView(formLabel("종료일"));
    pRight.addView(toEdit);
    LinearLayout.LayoutParams ph1 = new LinearLayout.LayoutParams(0, -2, 1f);
    ph1.setMargins(0, 0, dp(8), 0);
    periodRow.addView(pLeft, ph1);
    periodRow.addView(pRight, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(periodRow);
    LinearLayout quick = chipRow();
    quick.addView(choiceChip("+2주", false, () -> {
      LocalDate f = parseDateInput(fromEdit.getText().toString());
      if (f != null) setDatePickerValue(toEdit, f.plusDays(13).toString());
    }));
    quick.addView(choiceChip("+4주", false, () -> {
      LocalDate f = parseDateInput(fromEdit.getText().toString());
      if (f != null) setDatePickerValue(toEdit, f.plusDays(27).toString());
    }));
    quick.addView(choiceChip("+8주", false, () -> {
      LocalDate f = parseDateInput(fromEdit.getText().toString());
      if (f != null) setDatePickerValue(toEdit, f.plusDays(55).toString());
    }));
    quick.addView(choiceChip("이번 달 말일", false, () -> {
      LocalDate f = parseDateInput(fromEdit.getText().toString());
      if (f != null) setDatePickerValue(toEdit, f.withDayOfMonth(f.lengthOfMonth()).toString());
    }));
    content.addView(scrollRow(quick), new LinearLayout.LayoutParams(-1, -2));

    final boolean[] overwrite = {false};
    Views.toggleRow(timeBox, "기존 기록 덮어쓰기", "켜면 같은 날 그 근무지의 기존 근무를 지우고 패턴 근무 하나로 바꿉니다(다른 근무지 근무·휴가는 그대로). 끄면 이미 근무가 있는 날은 건너뜁니다.", false,
        (buttonView, isChecked) -> overwrite[0] = isChecked);

    final TextView preview = textLabel("", Views.CAPTION, R.color.op_primary, true);
    preview.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
    plp.setMargins(dp(2), dp(8), 0, 0);
    content.addView(preview, plp);
    refreshPreview[0] = () -> {
      LocalDate f = parseDateInput(fromEdit.getText().toString());
      LocalDate t = parseDateInput(toEdit.getText().toString());
      if (f == null || t == null) {
        preview.setText("날짜를 2026-12-27 형식으로 입력해 주세요");
        return;
      }
      PatternFill.Plan pv = new PatternFill.Plan();
      pv.from = f;
      pv.toInclusive = t;
      pv.weekdays = days;
      int n = PatternFill.countDays(pv);
      if (t.isBefore(f)) preview.setText("종료일이 시작일보다 빠릅니다");
      else preview.setText("이 기간에 약 " + n + "일 · " + (offDay[0] ? "정기 휴무로 기록" : "출근 " + startEdit.getText() + " ~ " + endEdit.getText()));
    };
    fromEdit.addTextChangedListener(watcherOf(() -> { if (refreshPreview[0] != null) refreshPreview[0].run(); }));
    toEdit.addTextChangedListener(watcherOf(() -> { if (refreshPreview[0] != null) refreshPreview[0].run(); }));
    startEdit.addTextChangedListener(watcherOf(() -> { if (refreshPreview[0] != null) refreshPreview[0].run(); }));
    endEdit.addTextChangedListener(watcherOf(() -> { if (refreshPreview[0] != null) refreshPreview[0].run(); }));
    final Runnable refreshMode = () -> {
      boolean off = offDay[0];
      restyleChip(workChip, !off);
      restyleChip(offChip, off);
      timeBox.setVisibility(off ? View.GONE : View.VISIBLE);
      if (refreshPreview[0] != null) refreshPreview[0].run();
    };
    workChip.setOnClickListener(v -> {
      offDay[0] = false;
      refreshMode.run();
    });
    offChip.setOnClickListener(v -> {
      offDay[0] = true;
      refreshMode.run();
    });
    refreshMode.run();

    showFormDialog("반복 패턴 채우기", content, "채우기", "취소", () -> {
      LocalDate from = parseDateInput(fromEdit.getText().toString());
      LocalDate to = parseDateInput(toEdit.getText().toString());
      if (from == null || to == null) {
        toast("날짜를 2026-12-27 형식으로 입력해 주세요");
        return false;
      }
      if (to.isBefore(from)) {
        toast("종료일이 시작일보다 빠릅니다");
        return false;
      }
      boolean anyDay = false;
      for (boolean d : days) if (d) anyDay = true;
      if (!anyDay) {
        toast("반복할 요일을 하나 이상 고르세요");
        return false;
      }
      PatternFill.Plan plan = new PatternFill.Plan();
      plan.workplaceId = wid[0];
      plan.weekdays = days.clone();
      plan.from = from;
      plan.toInclusive = to;
      plan.offDay = offDay[0];
      plan.overwrite = overwrite[0];
      if (!offDay[0]) {
        int st = parseTimeInput(startEdit.getText().toString());
        int en = parseTimeInput(endEdit.getText().toString());
        if (st < 0 || en < 0) {
          toast("시각을 09:00 형식으로 입력해 주세요");
          return false;
        }
        if (st == en) {
          toast("출근과 퇴근 시각이 같습니다. 다르게 입력해 주세요");
          return false;
        }
        if (en < st) en += 1440;
        if (!requireNumber(breakCheck)) return false;
        int br = Math.max(0, parseIntOr(breakEdit.getText().toString(), 0));
        if (br >= en - st) {
          toast("휴게시간이 근무 시간보다 깁니다");
          return false;
        }
        plan.startMin = st;
        plan.endMin = en;
        plan.breakMinutes = br;
      }
      PatternFill.Outcome out = PatternFill.apply(data, plan);
      if (out.invalid > 0) {
        toast("채울 수 없습니다 — 근무지·요일·시간을 확인해 주세요");
        return false;
      }
      saveData();
      year = from.getYear();
      month = from.getMonthValue();
      scrollToTopNext = true;
      toast(out.summary(offDay[0]));
      return true;
    }, null, false);
  }

  /** 템플릿 하나를 고른 요일(월~일)에 1·2·4·8주 반복 등록하는 다이얼로그. */
  private void openWeeklyRepeatDialog() {
    openWeeklyRepeatDialog(null, null, 0, null);
  }

  /**
   * v0.1.4: draft 값을 주면 야간/주간 모드 전환으로 다시 그릴 때도 고른 템플릿·요일·기간·기준 날짜를
   * 그대로 새 팔레트로 다시 연다(null이면 기본값: 첫 템플릿, 월~금, 4주, 오늘).
   */
  private void openWeeklyRepeatDialog(String draftTplId, boolean[] draftDays, int draftWeeks, String draftDate) {
    if (data.templates.isEmpty()) {
      toast("먼저 [설정] 탭에서 근무 템플릿을 추가해 주세요");
      return;
    }
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    content.addView(formLabel("반복할 템플릿"));
    final String[] chosenTpl = {data.templates.get(0).id};
    if (draftTplId != null && data.template(draftTplId) != null) chosenTpl[0] = draftTplId;
    final List<TextView> tplChips = new ArrayList<>();
    LinearLayout tplRow = chipRow();
    for (final ShiftTemplate t : data.templates) {
      TextView chip = choiceChip(t.name, t.id.equals(chosenTpl[0]), () -> {
        chosenTpl[0] = t.id;
        for (int i = 0; i < tplChips.size(); i++) restyleChip(tplChips.get(i), data.templates.get(i).id.equals(chosenTpl[0]));
      });
      tplChips.add(chip);
      tplRow.addView(chip);
    }
    content.addView(scrollRow(tplRow), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "템플릿에 근무지가 없으면 지금 기본 근무지로 등록합니다.");

    content.addView(formLabel("반복할 요일"));
    final boolean[] days = draftDays != null && draftDays.length == 7
        ? draftDays.clone() : new boolean[] {true, true, true, true, true, false, false}; // 월~금
    final List<TextView> dayChips = new ArrayList<>();
    LinearLayout dayRow = chipRow();
    for (int i = 0; i < 7; i++) {
      final int idx = i;
      TextView chip = choiceChip(WEEKDAY_MON_KO[i], days[i], () -> {
        days[idx] = !days[idx];
        restyleChip(dayChips.get(idx), days[idx]);
      });
      dayChips.add(chip);
      dayRow.addView(chip);
    }
    content.addView(scrollRow(dayRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("기간"));
    final int[] weeks = {draftWeeks > 0 ? draftWeeks : 4};
    final int[] weekOptions = {1, 2, 4, 8};
    final List<TextView> weekChips = new ArrayList<>();
    LinearLayout weekRow = chipRow();
    for (int i = 0; i < weekOptions.length; i++) {
      final int w = weekOptions[i];
      TextView chip = choiceChip(w + "주", w == weeks[0], () -> {
        weeks[0] = w;
        for (int k = 0; k < weekChips.size(); k++) restyleChip(weekChips.get(k), weekOptions[k] == weeks[0]);
      });
      weekChips.add(chip);
      weekRow.addView(chip);
    }
    content.addView(scrollRow(weekRow), new LinearLayout.LayoutParams(-1, -2));

    LocalDate today = LocalDate.now();
    content.addView(formLabel("기준 날짜 (버튼을 누르면 달력 · 이 날이 속한 주의 월요일부터)"));
    final Button dateEdit = datePickerField(draftDate != null ? draftDate : today.toString());
    content.addView(dateEdit);
    Views.caption(content, "이미 같은 날·근무지·시간의 근무가 있는 날은 건너뜁니다. 바뀐 날은 달력 상세에서 고치거나 삭제하세요.");

    Dialog repeatDialog = showFormDialog("요일 반복 등록", content, "반복 등록", "취소", () -> {
      LocalDate base = parseDateInput(dateEdit.getText().toString());
      if (base == null) {
        toast("날짜를 2026-12-26 형식으로 입력해 주세요");
        return false;
      }
      boolean any = false;
      for (boolean d : days) if (d) any = true;
      if (!any) {
        toast("반복할 요일을 하나 이상 고르세요");
        return false;
      }
      ShiftTemplate tpl = data.template(chosenTpl[0]);
      if (tpl == null) {
        toast("템플릿을 찾을 수 없습니다");
        return false;
      }
      // v0.6.10 감사: 반복 등록의 대체 근무지가 보관 근무지가 되지 않도록 먼저 보정한다.
      ensureActiveWorkplaceOpen();
      int added = ShiftPlanner.fillTemplate(data, tpl, base, days, weeks[0], activeWorkplaceId);
      if (added <= 0) {
        toast("추가할 근무가 없습니다(이미 같은 근무가 있거나 근무지가 없음)");
        return false;
      }
      saveData();
      toast(tpl.name + " 근무 " + added + "건을 반복 등록했습니다");
      return true;
    }, null, false);
    // v0.1.4: 야간/주간 모드가 바뀌어도 고른 템플릿·요일·기간·기준 날짜를 그대로 다시 띄운다.
    if (repeatDialog != null) {
      activeDialogRebuilder = () -> openWeeklyRepeatDialog(chosenTpl[0], days.clone(), weeks[0], dateEdit.getText().toString());
    }
  }

  // ---- quick timer strip (shared)

  private void buildTimerStrip(LinearLayout card) {
    long at = clockInAt();
    String wid = clockInWorkplace();
    Workplace w = data.workplace(wid);
    // v0.6.4 감사: 출근 기록의 근무지 id가 사라졌을 때 보관된 근무지가 아니라 보관하지 않은 첫 근무지로 보여 줍니다.
    if (w == null && !data.workplaces.isEmpty()) w = data.workplace(firstOpenWorkplaceId());
    if (at <= 0L) {
      timerStatusView = Views.caption(card, "출근 버튼을 누르면 지금부터 근무 시간과 예상 급여가 쌓입니다.");
      LinearLayout row = Views.actions(card);
      Views.primaryButton(row, "지금 출근", this::clockIn);
      return;
    }
    if (w == null) {
      Views.caption(card, "진행 중인 출근 기록이 있지만 근무지가 없습니다.");
      LinearLayout row = Views.actions(card);
      Views.button(row, "기록 취소", this::cancelClockIn);
      return;
    }
    LinearLayout row = horizontal();
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(10), 0, 0);
    card.addView(row, rp);
    row.addView(dot(Workplace.Colors.colorOf(w.color), 12), new LinearLayout.LayoutParams(dp(12), dp(12)));
    TextView name = textLabel(" " + w.name + " · 출근 중", Views.BODY, R.color.op_text, true);
    timerStatusView = name;
    row.addView(name);
    timerClockView = textLabel("00:00 경과", Views.BODY, R.color.op_primary, true);
    timerClockView.setGravity(Gravity.END);
    row.addView(timerClockView, new LinearLayout.LayoutParams(0, -2, 1));
    timerPayView = textLabel("₩ 0", Views.HEADING, R.color.op_text, true);
    card.addView(timerPayView);
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "지금 퇴근 · 근무 기록에 추가", this::clockOut);
    Views.button(btns, "출근 기록 취소", this::cancelClockIn);
    updateTimerViews();
  }

  private void clockIn() {
    Workplace w = data.workplace(activeWorkplaceId);
    // v0.3.2: 보관한 근무지에는 출근 기록을 시작하지 않고 보관하지 않은 첫 근무지를 고른다.
    if (w != null && w.archived) w = null;
    if (w == null) w = data.workplace(firstOpenWorkplaceId());
    if (w == null) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    long now = System.currentTimeMillis();
    appPrefs().edit().putLong(KEY_CLOCKIN_AT, now).putString(KEY_CLOCKIN_WORKPLACE, w.id).apply();
    toast(w.name + " 출근 기록을 시작했습니다");
    render();
  }

  private void cancelClockIn() {
    appPrefs().edit().remove(KEY_CLOCKIN_AT).remove(KEY_CLOCKIN_WORKPLACE).apply();
    toast("출근 기록을 취소했습니다");
    render();
  }

  private void clockOut() {
    long at = clockInAt();
    if (at <= 0L) return;
    String wid = clockInWorkplace();
    Workplace w = data.workplace(wid);
    if (w == null) {
      toast("근무지를 찾을 수 없습니다");
      cancelClockIn();
      return;
    }
    long now = System.currentTimeMillis();
    if (now - at < 60000L) {
      toast("1분 이상 지난 뒤 기록해 주세요");
      return;
    }
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(at);
    LocalDate day = LocalDate.of(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    int startMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    // v0.3.2: 날짜가 바뀌는 장시간 출근(24시간 넘음)을 '시각만 비교'하면 몇 분짜리로 둔갑하던 버그 —
    // 경과 분을 그대로 더해 종료 시각을 구하고 24시간(1440분)으로 자른다.
    long elapsedMin = (now - at) / 60000L;
    boolean capped = elapsedMin > Shift.MAX_SPAN_MINUTES;
    int endMin = Shift.endMinForElapsed(startMin, elapsedMin);
    Shift s = new Shift(PayData.newId("s", data.shiftIds()), w.id, day.toString(), startMin, endMin, w.breakMinutes);
    data.shifts.add(s);
    saveData();
    appPrefs().edit().remove(KEY_CLOCKIN_AT).remove(KEY_CLOCKIN_WORKPLACE).apply();
    toast(w.name + " " + PayRules.hoursLabel(s.workedMinutes()) + " 근무를 기록했습니다" + (capped ? " (24시간으로 제한)" : ""));
    render();
  }

  private void scheduleTimerTick() {
    main.removeCallbacks(timerTick);
    if (!resumed) return;
    if (clockInAt() > 0L) main.postDelayed(timerTick, LivePay.TICK_MS);
  }

  private final Runnable timerTick = new Runnable() {
    @Override
    public void run() {
      // v0.0.5: 종료된 화면이면 타이머를 멈춘다(뷰를 붙잡는 콜백 방지).
      if (!alive()) {
        main.removeCallbacks(this);
        return;
      }
      updateTimerViews();
      // v0.3.3: 화면이 보일 때만(resumed) 30초 주기로 갱신 — onPause에서 removeCallbacks(timerTick)로 멈춘다.
      if (resumed && clockInAt() > 0L) main.postDelayed(this, LivePay.TICK_MS);
    }
  };

  /**
   * v0.3.3: 진행 중 출근의 타이머·실시간 수당(LivePay)을 갱신한다. 표시가 분 단위라 30초 주기로 충분하고,
   * onPause에서 timerTick을 지우므로 앱이 뒤로 가면 멈춘다(새 권한·백그라운드 서비스 없음).
   */
  private void updateTimerViews() {
    long at = clockInAt();
    if (at <= 0L) return;
    Workplace w = data.workplace(clockInWorkplace());
    LivePay.State st = LivePay.of(at, System.currentTimeMillis(), w);
    if (!st.active) return;
    if (timerClockView != null) {
      timerClockView.setText(PayRules.hoursLabel(st.workedMinutes) + " 경과" + (st.capped ? " · 24시간 상한" : ""));
    }
    if (timerPayView != null) {
      if (st.salaried) {
        timerPayView.setText(st.payEstimate > 0 ? "연장수당 약 " + PayRules.won(st.payEstimate) + "원"
            : (st.hasRegularWindow ? "기본 시간 내 (연장 0원)" : "월급제 · 기본급 포함"));
      } else {
        timerPayView.setText("예상 약 " + PayRules.won(st.payEstimate) + "원");
      }
    }
    if (livePayView != null) {
      livePayView.setText(st.compactLine());
      livePayView.setContentDescription(st.accessibilityLabel());
    }
  }

  // ---------------------------------------------------------------- day dialog

  private void showDayDialog(final LocalDate date) {
    if (!alive()) return;
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

    // v0.2.6: 날짜 상세도 FormDialogBox + CappedScrollView — 짧은 가로 화면에서도 내용이 잘리지 않고 스크롤된다.
    FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = dp(DialogLayout.PADDING_DP);
    box.setPadding(pad, pad, pad, pad);

    String[] wd = {"월", "화", "수", "목", "금", "토", "일"};
    Holiday.Day h = Holiday.find(date);
    String titleText = date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 (" + wd[date.getDayOfWeek().getValue() - 1] + ")";
    TextView title = new TextView(this);
    title.setText(titleText);
    Views.dialogText(title, DialogLayout.TITLE_SP);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(date.getDayOfWeek().getValue() == 7 || h != null ? R.color.cal_sunday : R.color.op_text));
    box.addView(title);

    if (h != null) {
      String holidayLine = h.name + (h.isSubstitute() && !h.basis.isEmpty() ? " (" + h.basis + " 대체)" : "") + (h.isOvertimeSubject() ? " · 공휴일" : " · 공휴일");
      TextView hl = textLabel(holidayLine, Views.CAPTION, R.color.cal_holiday_text, true);
      LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
      hlp.setMargins(0, dp(4), 0, 0);
      box.addView(hl, hlp);
      // v0.2.7: 공휴일 가산이 켜져 있는지·어떤 방식인지 항상 한 줄로 보여 준다(0원이면 이유도).
      boolean anyOn = false, anyOff = false, anyExtra15 = false;
      for (Workplace w : data.workplaces) {
        if (w == null) continue;
        if (PayRules.HOLIDAY_EXTRA_15.equals(PayRules.normalizeHolidayPayMode(w.holidayPayMode))) anyExtra15 = true;
        if (w.fivePlus || PayRules.HOLIDAY_EXTRA_15.equals(PayRules.normalizeHolidayPayMode(w.holidayPayMode))) anyOn = true;
        else anyOff = true;
      }
      String payHint = anyExtra15
          ? (anyOff ? "근무지 설정에서 빨간날 별도 1.5배(추가수당형) 선택됨 · 5인 미만 근무지는 공휴일 가산 꺼짐" : "근무지 설정에서 빨간날 별도 1.5배(추가수당형) 선택됨")
          : (anyOn ? "5인 이상 사업장 공휴일 가산(8시간 이내 0.5배 · 초과 1.0배)" : "공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영 (근무지 기준에서 빨간날 별도 1.5배 선택 가능)");
      TextView ph = textLabel(payHint, Views.CAPTION, anyOn ? R.color.op_primary : R.color.op_warning, true);
      ph.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(-1, -2);
      phlp.setMargins(0, dp(2), 0, 0);
      box.addView(ph, phlp);
    }

    final LinearLayout body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    ScrollView sv = cappedScroll(body, 12);
    box.addView(sv);

    final String[] dayTab = {"work"};
    final Runnable[] renderDay = new Runnable[1];
    renderDay[0] = () -> buildDayDetailBody(date, dialog, body, dayTab, renderDay);
    renderDay[0].run();

    LinearLayout buttons = Views.actions(box);
    Views.button(buttons, "닫기", dialog::dismiss);

    dialog.setContentView(box);
    Window wdw = dialog.getWindow();
    if (wdw != null) {
      wdw.setBackgroundDrawable(new ColorDrawable(0x00000000));
      applyDialogWindowWidth(wdw);
    }
    // v0.0.5: 빠른 두 번 누르기·자동 팝업과 사용자 다이얼로그가 겹쳐 쌓이지 않게 한 번에 하나만 띄운다.
    // 재생성 때 같은 날짜 상세를 다시 열기 위해 열어 둔 날짜를 기억한다(닫을 때 지움).
    openDayDialogDate = date.toString();
    dayDialogRef = dialog;
    activateDialog(dialog);
  }

  /**
   * v0.2.6: 날짜 상세 본문 — 위쪽 선택 탭 「근무」 | 「정기 휴무」 | 「추가 휴무」 | 「유급 휴가」 아래에
   * 고른 탭의 내용(근무 목록 또는 휴무·휴가 기록과 입력)을 그린다.
   */
  private void buildDayDetailBody(final LocalDate date, final Dialog dialog, final LinearLayout body,
      final String[] dayTab, final Runnable[] renderDay) {
    body.removeAllViews();
    final String[] tabKeys = {"work", "regular", "extra", "leave"};
    final String[] tabLabels = {"근무", "정기 휴무", "추가 휴무", "유급 휴가"};
    LinearLayout tabs = chipRow();
    for (int i = 0; i < tabKeys.length; i++) {
      final String key = tabKeys[i];
      TextView chip = choiceChip(tabLabels[i], key.equals(dayTab[0]), () -> {
        dayTab[0] = key;
        renderDay[0].run();
      });
      chip.setContentDescription(tabLabels[i] + " 탭" + (key.equals(dayTab[0]) ? " 선택됨" : ""));
      tabs.addView(chip);
    }
    body.addView(scrollRow(tabs), new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-1, dp(8));
    body.addView(new View(this), gap);

    if ("work".equals(dayTab[0])) {
      buildDayWorkPanel(date, dialog, body);
    } else {
      buildDayLeavePanel(date, dialog, body, dayTab[0], renderDay);
    }
  }

  /** 날짜 상세 「근무」 탭 — 그날의 근무 목록·복제/수정/삭제·출퇴근·템플릿·근무 추가. */
  private void buildDayWorkPanel(final LocalDate date, final Dialog dialog, LinearLayout listBox) {
    // 이 날의 근무 목록
    List<Shift> list = new ArrayList<>();
    for (Shift s : data.shifts) if (date.toString().equals(s.date)) list.add(s);
    list.sort((a, b) -> Integer.compare(a.startMin, b.startMin));

    // v0.2.6: 휴무(정기·추가)로 표시한 날에 근무가 있으면 특근 안내
    boolean offDay = LeaveBalance.hasOffEntry(data.leaves, date.toString());
    if (offDay && !list.isEmpty()) {
      TextView offNote = textLabel("휴무일 출근 — 근무 칩에 '특' 표시(특근)로 표시됩니다.", Views.CAPTION, R.color.op_warning, true);
      listBox.addView(offNote);
    }
    // v0.2.7: 공휴일·특근 수당이 그날 얼마나 붙었는지 날짜 상세 맨 위에 한 줄로 보여 준다.
    Holiday.Day todayHoliday = Holiday.find(date);
    if (todayHoliday != null && !list.isEmpty()) {
      PayCalculator.Result dayR = PayCalculator.calculate(data.workplaces, data.shifts, date, date.plusDays(1), null, null, null);
      PayCalculator.DaySummary ds = dayR.day(date);
      long hpay = ds == null ? 0L : ds.holidayExtra;
      if (hpay > 0) {
        listBox.addView(textLabel("공휴일 (" + todayHoliday.shortLabel() + ") 수당 +" + PayRules.won(hpay) + "원", Views.CAPTION, R.color.op_primary, true));
      } else {
        listBox.addView(textLabel("공휴일 (" + todayHoliday.shortLabel() + ") — 공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영 (또는 근무지 기준에서 빨간날 별도 1.5배 선택)", Views.CAPTION, R.color.op_warning, true));
      }
      if (ds != null && ds.specialWorkExtra > 0) {
        listBox.addView(textLabel("특근 수당 +" + PayRules.won(ds.specialWorkExtra) + "원", Views.CAPTION, R.color.op_warning, true));
      }
    }

    long dayTotal = 0;
    int dayMinutes = 0;
    if (list.isEmpty()) {
      Views.body(listBox, "이 날의 근무 기록이 없습니다.");
    } else {
      for (final Shift s : list) {
        final Workplace w = data.workplace(s.workplaceId);
        int color = w == null ? ink(R.color.op_text_muted) : Workplace.Colors.colorOf(w.color);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 14));
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, 0, 0, dp(8));
        listBox.addView(row, rlp);

        LinearLayout top = horizontal();
        top.addView(colorBar(s.absent ? ink(R.color.op_danger) : (s.isLeave() ? ink(R.color.op_primary) : color), 4, 32), new LinearLayout.LayoutParams(dp(4), dp(32)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.setMargins(dp(10), 0, dp(8), 0);
        top.addView(words, wlp);
        String stateText = s.absent ? " · 결근" : (s.isLeave() ? " · " + s.leaveLabel() : " · " + PayRules.hoursLabel(s.workedMinutes()));
        TextView nameT = textLabel((w == null ? "알 수 없는 근무지" : w.name) + stateText + (s.specialWork ? " · 특근" : ""), Views.BODY,
            s.absent ? R.color.op_danger : R.color.op_text, true);
        words.addView(nameT);
        String payLine = s.timeLabel() + " · 휴게 " + s.breakMinutes + "분";
        if (s.isLeave()) {
          if (s.isPaidLeave() && w != null && !w.isSalaried()) {
            payLine = s.leaveLabel() + " · 유급 " + PayRules.hoursLabel(s.leavePaidMinutes()) + " × 시급";
          } else {
            payLine = s.leaveLabel() + (s.isPaidLeave() ? " · 유급(월급제는 기본급 포함)" : " · 무급휴가(결근 차감 없음)");
          }
        } else if (!s.absent && w != null) {
          if (s.specialWork) {
            // v0.2.7: 특근은 휴무일 근무 — 기본 시간 창과 무관하게 특근 수당을 보여 준다.
            long ow = PayCalculator.effectiveHourlyWage(w);
            if (w.isSalaried()) {
              long sp = Math.round(s.workedMinutes() * (double) ow * PayRules.SPECIAL_WORK_SALARY_RATE / 60.0);
              payLine += " · 특근 " + PayRules.hoursLabel(s.workedMinutes()) + " × " + PayRules.won(ow) + "원 × 1.5 (+" + PayRules.won(sp) + "원)";
              dayTotal += sp;
            } else if (w.fivePlus) {
              long sp = Math.round(s.workedMinutes() * (double) ow * PayRules.SPECIAL_WORK_HOURLY_RATE / 60.0);
              payLine += " · 특근 " + PayRules.hoursLabel(s.workedMinutes()) + " × " + PayRules.won(ow) + "원 × 0.5 (+" + PayRules.won(sp) + "원)";
              dayTotal += sp;
            } else {
              payLine += " · 특근(표시만 · 5인 이상 켜면 0.5배 가산)";
            }
            long pay = Math.round(s.workedMinutes() * (w.hourlyWage / 60.0));
            if (!w.isSalaried()) dayTotal += pay;
            dayMinutes += s.workedMinutes();
          } else if (w.isSalaried() && RegularHours.isSet(w.regularStartMin, w.regularEndMin)) {
            // v0.2.6: 정직원 기본 시간 안/밖 — "기본 6시간 · 연장 2시간 (+27,273원)" / "기본 6시간 · 기본 근무"
            RegularHours.Split sp = RegularHours.split(s.startMin, s.endMin, s.breakMinutes, w.regularStartMin, w.regularEndMin);
            long ow = PayCalculator.effectiveHourlyWage(w);
            payLine += " · " + RegularHours.dayLine(sp, ow, w.nightAllowance);
            long pay = RegularHours.overtimePay(sp.overtimeMinutes, ow)
                + (w.nightAllowance ? RegularHours.nightExtraPay(sp.nightOvertimeMinutes, ow) : 0L);
            dayTotal += pay;
            dayMinutes += s.workedMinutes();
          } else {
            long pay = Math.round(s.workedMinutes() * (w.hourlyWage / 60.0));
            payLine += " · 약 " + PayRules.won(pay) + "원" + (s.specialWork ? " · 특근" : "");
            dayTotal += pay;
            dayMinutes += s.workedMinutes();
          }
          if (Holiday.isHoliday(date) && !w.isSalaried()) {
            payLine += (w.fivePlus ? " · 공휴일 가산 적용" : " · 공휴일 가산 꺼짐(5인 이상 켜면 반영)");
          }
        }
        TextView pt = textLabel(payLine, Views.CAPTION, R.color.op_text_secondary, false);
        pt.setLineSpacing(0, 1.15f);
        words.addView(pt);
        if (s.memo != null && !s.memo.isEmpty()) {
          words.addView(textLabel("메모: " + s.memo, Views.CAPTION, R.color.op_text_muted, false));
        }
        row.addView(top);
        // v0.1.4: 근무 한 건을 다른 날로 복제하는 [복제] 버튼을 이름 줄 아래 별도 버튼 줄에 둔다.
        // 360dp에서도 근무지 이름이 밀리지 않게 하기 위함이다.
        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        acts.setGravity(Gravity.END);
        LinearLayout.LayoutParams actsLp = new LinearLayout.LayoutParams(-1, -2);
        actsLp.setMargins(0, dp(8), 0, 0);
        row.addView(acts, actsLp);
        Button dup = smallButton("복제", false, () -> {
          dialog.dismiss();
          openShiftDuplicateDialog(s);
        });
        dup.setContentDescription((w == null ? "알 수 없는 근무지" : w.name) + " " + s.timeLabel() + " 근무를 다른 날로 복제");
        LinearLayout.LayoutParams alb = new LinearLayout.LayoutParams(-2, -2);
        alb.setMargins(0, 0, dp(8), 0);
        acts.addView(dup, alb);
        Button edit = smallButton("수정", true, () -> {
          dialog.dismiss();
          openShiftEditor(s, s.date);
        });
        edit.setContentDescription((w == null ? "알 수 없는 근무지" : w.name) + " " + s.timeLabel() + " 근무 수정");
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
        elp.setMargins(0, 0, dp(8), 0);
        acts.addView(edit, elp);
        Button del = smallButton("삭제", false, () -> {
          dialog.dismiss();
          confirmDeleteShift(s);
        });
        // v0.1.5: [복제]·[수정]처럼 [삭제]에도 근무지·시간이 들어간 접근성 설명을 붙인다.
        del.setContentDescription((w == null ? "알 수 없는 근무지" : w.name) + " " + s.timeLabel() + " 근무 삭제");
        acts.addView(del);
      }
      TextView total = textLabel("합계 " + PayRules.hoursLabel(dayMinutes) + " · 기본급 기준 약 " + PayRules.won(dayTotal) + "원 (가산·주휴 제외)", Views.CAPTION, R.color.op_text_secondary, true);
      listBox.addView(total);
    }

    if (date.equals(LocalDate.now())) {
      final boolean clockedIn = clockInAt() > 0L;
      LinearLayout clockRow = Views.actions(listBox);
      Views.primaryButton(clockRow, clockedIn ? "지금 퇴근 · 근무 기록에 추가" : "지금 출근", () -> {
        dialog.dismiss();
        if (clockedIn) clockOut();
        else clockIn();
      });
    }
    // v0.0.6: 날짜 상세 카드에서 저장된 템플릿을 1탭으로 이 날에 추가한다(중복이면 건너뜀).
    if (!data.templates.isEmpty()) {
      TextView tplLabel = textLabel("이 날에 템플릿으로 바로 추가", Views.LABEL, R.color.op_text_secondary, true);
      LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
      tl.setMargins(0, dp(10), 0, dp(4));
      listBox.addView(tplLabel, tl);
      LinearLayout tplRow = chipRow();
      for (final ShiftTemplate t : data.templates) {
        tplRow.addView(choiceChip(t.name, false, () -> {
          // v0.1.3: 템플릿 원탭 추가를 한 곳(addShiftFromTemplate)으로 모았다.
          if (addShiftFromTemplate(t, date)) dialog.dismiss();
        }));
      }
      listBox.addView(scrollRow(tplRow), new LinearLayout.LayoutParams(-1, -2));
    }
    LinearLayout buttons = Views.actions(listBox);
    Views.primaryButton(buttons, "+ 근무 추가", () -> {
      dialog.dismiss();
      openShiftEditor(null, date.toString());
    });
    // v0.1.3: 달력 빠른 등록 카드에 있던 「요일 반복 등록」을 날짜 상세로 옮겼다.
    Views.button(buttons, "요일 반복 등록 (월~금 등)", () -> {
      dialog.dismiss();
      openWeeklyRepeatDialog();
    });
    // v0.3.2: 요일 + 기간(시작~종료일) + 기본 출퇴근/정기 휴무 + 덮어쓰기까지 한 번에 채우는 반복 패턴
    Views.button(buttons, "반복 패턴 채우기 (요일·기간·휴무)", () -> {
      dialog.dismiss();
      openPatternFillDialog(date);
    });
    Views.button(buttons, "지난주 복사 (같은 요일)", () -> {
      dialog.dismiss();
      // v0.4.8: 날짜 상세에서도 복사 직후 5초 [되돌리기] 막대를 띄운다(복사한 근무 일괄 되돌리기).
      List<String> copiedIds = ShiftPlanner.copySameWeekdayLastWeekIds(data, date);
      if (!copiedIds.isEmpty()) {
        saveData();
        render();
        pendingUndo = HomeCalendar.copyLastWeekUndo(data, copiedIds);
        pendingUndo.retryDate = date.toString();
        pendingUndo.retryWeekday = -1;
        if (pendingUndo.canUndo()) showUndoBar("지난주 같은 요일 근무 " + copiedIds.size() + "건을 복사했습니다");
        else toast("지난주 같은 요일 근무 " + copiedIds.size() + "건을 복사했습니다");
      } else {
        toast("지난주 같은 요일에 복사할 근무가 없습니다");
      }
    });
  }

  /**
   * v0.2.6: 날짜 상세 「정기 휴무」 / 「추가 휴무」 / 「유급 휴가」 탭 — 그 날짜에 남긴 기록([수정]·[삭제])과
   * 바로 기록하는 입력을 보여 준다. 정기 휴무는 사용/남음, 유급 휴가는 잔여 연차를 함께 보여 준다.
   */
  private void buildDayLeavePanel(final LocalDate date, final Dialog dialog, final LinearLayout body,
      final String tabKey, final Runnable[] renderDay) {
    final boolean regularTab = "regular".equals(tabKey);
    final boolean extraTab = "extra".equals(tabKey);
    final String dateIso = date.toString();

    // 1) 이 날짜에 이미 남긴 기록
    List<LeaveEntry> dayEntries = data.leavesOn(dateIso);
    boolean anyShown = false;
    for (final LeaveEntry e : dayEntries) {
      if (e == null) continue;
      boolean match = regularTab ? e.isRegularOff() : (extraTab ? e.isExtraOff() : !e.isOffDay());
      if (!match) continue;
      anyShown = true;
      Workplace ew = data.workplace(e.workplaceId);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.VERTICAL);
      row.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 14));
      row.setPadding(dp(12), dp(10), dp(12), dp(10));
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, 0, 0, dp(8));
      body.addView(row, rlp);
      row.addView(textLabel(e.describe(), Views.BODY, R.color.op_text, true));
      if (ew != null) row.addView(textLabel(ew.name, Views.CAPTION, R.color.op_text_secondary, false));
      LinearLayout acts = new LinearLayout(this);
      acts.setOrientation(LinearLayout.HORIZONTAL);
      acts.setGravity(Gravity.END);
      LinearLayout.LayoutParams actsLp = new LinearLayout.LayoutParams(-1, -2);
      actsLp.setMargins(0, dp(8), 0, 0);
      row.addView(acts, actsLp);
      Button edit = smallButton("수정", true, () -> {
        dialog.dismiss();
        openLeaveEntryEditor(e, date, tabKey);
      });
      edit.setContentDescription(e.kindLabel() + " 기록 수정");
      LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
      elp.setMargins(0, 0, dp(8), 0);
      acts.addView(edit, elp);
      Button del = smallButton("삭제", false, () -> {
        dialog.dismiss();
        confirmDeleteLeave(e, date);
      });
      del.setContentDescription(e.kindLabel() + " 기록 삭제");
      acts.addView(del);
    }
    if (!anyShown) {
      Views.caption(body, regularTab ? "이 날짜에 기록된 정기 휴무가 없습니다."
          : (extraTab ? "이 날짜에 기록된 추가 휴무가 없습니다." : "이 날짜에 기록된 유급·무급 휴가가 없습니다."));
    }

    // 2) 새 기록 입력
    // v0.3.2: 보관된 근무지는 새 휴무·휴가 기록의 선택 목록에서 숨긴다.
    List<Workplace> workplaces = selectableWorkplaces(null);
    if (workplaces.isEmpty()) {
      Views.caption(body, "보관되지 않은 근무지가 없습니다. [설정]의 근무지 관리에서 [복구]해 주세요.");
      return;
    }
    final String[] wid = {activeWorkplaceId};
    // v0.6.4 감사: 활성 근무지가 보관 목록에 남아 있어도 선택 목록에 없으면 보관하지 않은 첫 근무지로 고릅니다.
    if (!containsWorkplace(workplaces, wid[0])) wid[0] = workplaces.get(0).id;

    body.addView(textLabel("기록할 근무지", Views.LABEL, R.color.op_text_secondary, true));
    final LinearLayout wRow = chipRow();
    final List<TextView> wChips = new ArrayList<>();
    for (final Workplace w : workplaces) {
      TextView chip = choiceChip(w.name, w.id.equals(wid[0]), () -> {
        wid[0] = w.id;
        for (int i = 0; i < wChips.size(); i++) restyleChip(wChips.get(i), workplaces.get(i).id.equals(wid[0]));
      });
      wChips.add(chip);
      wRow.addView(chip);
    }
    body.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));

    final TextView info = textLabel("", Views.CAPTION, R.color.op_text_secondary, true);
    info.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
    ilp.setMargins(0, dp(6), 0, dp(4));
    body.addView(info, ilp);

    final String[] reason = {extraTab ? LeaveEntry.EXTRA_REASONS[0] : ""};
    final String[] kind = {regularTab ? LeaveEntry.KIND_REGULAR : (extraTab ? LeaveEntry.KIND_EXTRA : LeaveEntry.KIND_ANNUAL)};
    final boolean[] deduct = {true};

    if (!regularTab && !extraTab) {
      // 유급 휴가 종류 칩 — 연차(1일) / 반차(0.5일) / 경조사·병가(차감 선택) / 무급 휴가
      final String[] leaveKinds = {LeaveEntry.KIND_ANNUAL, LeaveEntry.KIND_HALF, LeaveEntry.KIND_OTHER, LeaveEntry.KIND_UNPAID};
      final String[] leaveLabels = {"연차 (유급 · 1일)", "반차 (유급 · 0.5일)", "경조사·병가", "무급 휴가"};
      LinearLayout kRow = chipRow();
      final List<TextView> kChips = new ArrayList<>();
      for (int i = 0; i < leaveKinds.length; i++) {
        final String k = leaveKinds[i];
        final String lb = leaveLabels[i];
        TextView chip = choiceChip(lb, k.equals(kind[0]), () -> {
          kind[0] = k;
          for (int j = 0; j < kChips.size(); j++) restyleChip(kChips.get(j), leaveKinds[j].equals(kind[0]));
        });
        kChips.add(chip);
        kRow.addView(chip);
      }
      body.addView(scrollRow(kRow), new LinearLayout.LayoutParams(-1, -2));
    }

    final EditText memoEdit = field(extraTab ? "사유·메모 (선택)" : "메모 (선택)", "", InputType.TYPE_CLASS_TEXT);
    if (extraTab) {
      body.addView(textLabel("사유", Views.LABEL, R.color.op_text_secondary, true));
      LinearLayout rRow = chipRow();
      final List<TextView> rChips = new ArrayList<>();
      for (final String preset : LeaveEntry.EXTRA_REASONS) {
        TextView chip = choiceChip(preset, preset.equals(reason[0]), () -> {
          reason[0] = preset;
          for (int i = 0; i < rChips.size(); i++) restyleChip(rChips.get(i), LeaveEntry.EXTRA_REASONS[i].equals(reason[0]));
        });
        rChips.add(chip);
        rRow.addView(chip);
      }
      body.addView(scrollRow(rRow), new LinearLayout.LayoutParams(-1, -2));
    }

    final Runnable refreshInfo = () -> {
      Workplace w = data.workplace(wid[0]);
      if (w == null) return;
      if (regularTab) {
        int used = LeaveBalance.regularOffUsed(data.leaves, w.id, date.getYear(), date.getMonthValue());
        info.setText(LeaveBalance.regularOffLine(w, used) + (w.isSalaried() ? "\n" + w.regularBasisLabel() : ""));
        info.setTextColor(ink(used > PayRules.normalizeOffDays(w.monthlyOffDays) && w.monthlyOffDays > 0 ? R.color.op_warning : R.color.op_text_secondary));
      } else if (extraTab) {
        info.setText("추가 휴무 " + LeaveBalance.extraOffUsed(data.leaves, w.id, date.getYear(), date.getMonthValue()) + "일 · 급여 차감 없음");
        info.setTextColor(ink(R.color.op_text_secondary));
      } else {
        LeaveBalance.PaidLeave p = LeaveBalance.paidLeaveForYear(w, data.leaves, data.shifts, date.getYear());
        info.setText("잔여 연차 " + LeaveBalance.dayLabel(p.remaining()) + "일 · " + p.line());
        info.setTextColor(ink(p.overused() ? R.color.op_warning : R.color.op_text_secondary));
      }
    };
    for (int i = 0; i < wChips.size(); i++) {
      final int idx = i;
      wChips.get(i).setOnClickListener(v -> {
        wid[0] = workplaces.get(idx).id;
        for (int j = 0; j < wChips.size(); j++) restyleChip(wChips.get(j), workplaces.get(j).id.equals(wid[0]));
        refreshInfo.run();
      });
    }
    refreshInfo.run();

    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
    mlp.setMargins(0, dp(6), 0, 0);
    body.addView(memoEdit, mlp);

    LinearLayout actionRow = Views.actions(body);
    String addLabel = regularTab ? "정기 휴무로 기록" : (extraTab ? "추가 휴무로 기록" : "유급 휴가로 기록");
    Views.primaryButton(actionRow, addLabel, () -> {
      LeaveEntry e = new LeaveEntry(PayData.newId("lv", data.leaveIds()), wid[0], dateIso, kind[0]);
      if (extraTab) e.reason = reason[0] == null ? "" : reason[0];
      if (LeaveEntry.KIND_OTHER.equals(kind[0])) {
        e.deductPaidLeave = deduct[0];
        e.reason = LeaveEntry.OTHER_REASONS[0];
      }
      e.memo = memoEdit.getText().toString().trim();
      data.leaves.add(e);
      saveData();
      toast(e.kindLabel() + " 기록을 추가했습니다");
      render();
      if (renderDay[0] != null) renderDay[0].run();
    });
  }

  /** v0.2.6: 휴무·휴가 기록 추가/수정 창 — 날짜·근무지·종류·사유·메모. FormDialogBox + CappedScrollView. */
  private void openLeaveEntryEditor(final LeaveEntry existing, final LocalDate date, final String presetTab) {
    if (!alive()) return;
    final boolean isNew = existing == null;
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    // v0.3.2: 보관된 근무지는 새 휴무·휴가 기록의 근무지 선택에서 숨긴다(편집 중인 기존 기록의 근무지는 남김).
    final List<Workplace> leaveWorkplaces = selectableWorkplaces(isNew ? null : existing.workplaceId);
    if (leaveWorkplaces.isEmpty()) {
      toast("보관되지 않은 근무지가 없습니다. [설정]의 근무지 관리에서 [복구]해 주세요");
      return;
    }
    final String[] wid = {isNew ? activeWorkplaceId : existing.workplaceId};
    if (data.workplace(wid[0]) == null || !containsWorkplace(leaveWorkplaces, wid[0])) wid[0] = leaveWorkplaces.get(0).id;

    content.addView(formLabel("근무지"));
    final LinearLayout wRow = chipRow();
    final List<TextView> wChips = new ArrayList<>();
    for (final Workplace w : leaveWorkplaces) {
      TextView chip = choiceChip(w.name, w.id.equals(wid[0]), () -> {});
      wChips.add(chip);
      wRow.addView(chip);
    }
    content.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("종류"));
    final String[] kinds = {LeaveEntry.KIND_REGULAR, LeaveEntry.KIND_EXTRA, LeaveEntry.KIND_ANNUAL, LeaveEntry.KIND_HALF, LeaveEntry.KIND_OTHER, LeaveEntry.KIND_UNPAID};
    final String[] kindLabels = {"정기 휴무", "추가 휴무", "연차 (유급 · 1일)", "반차 (유급 · 0.5일)", "경조사·병가", "무급 휴가"};
    final String initKind = isNew
        ? ("regular".equals(presetTab) ? LeaveEntry.KIND_REGULAR
            : ("extra".equals(presetTab) ? LeaveEntry.KIND_EXTRA : LeaveEntry.KIND_ANNUAL))
        : LeaveEntry.normalizeKind(existing.kind);
    final String[] kind = {initKind};
    final LinearLayout kRow = chipRow();
    final List<TextView> kChips = new ArrayList<>();
    for (int i = 0; i < kinds.length; i++) {
      final String k = kinds[i];
      TextView chip = choiceChip(kindLabels[i], k.equals(kind[0]), () -> {
        kind[0] = k;
        for (int j = 0; j < kChips.size(); j++) restyleChip(kChips.get(j), kinds[j].equals(kind[0]));
      });
      kChips.add(chip);
      kRow.addView(chip);
    }
    content.addView(scrollRow(kRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("사유 (선택)"));
    final EditText reasonEdit = field("예: 대체휴무, 회사휴무, 개인사정, 병가", isNew ? "" : (existing.reason == null ? "" : existing.reason), InputType.TYPE_CLASS_TEXT);
    content.addView(reasonEdit);
    final LinearLayout quickRow = chipRow();
    final String[] presets = {"대체휴무", "회사휴무", "개인사정", "경조사", "병가"};
    for (final String p : presets) {
      quickRow.addView(choiceChip(p, false, () -> reasonEdit.setText(p)));
    }
    content.addView(scrollRow(quickRow), new LinearLayout.LayoutParams(-1, -2));

    final boolean[] deduct = {isNew ? false : existing.deductPaidLeave};
    Views.toggleRow(content, "경조사·병가 유급휴가 1일 차감", "켜면 경조사·병가도 연차처럼 1일을 차감합니다. 끄면 차감 없이 유급으로 기록합니다.", deduct[0],
        (buttonView, isChecked) -> deduct[0] = isChecked);

    content.addView(formLabel("메모 (선택)"));
    final EditText memoEdit = field("예: 가족 행사, 병원 방문", isNew ? "" : (existing.memo == null ? "" : existing.memo), InputType.TYPE_CLASS_TEXT);
    content.addView(memoEdit);

    final TextView balanceHint = textLabel("", Views.CAPTION, R.color.op_text_secondary, true);
    LinearLayout.LayoutParams bhlp = new LinearLayout.LayoutParams(-1, -2);
    bhlp.setMargins(dp(2), dp(6), 0, 0);
    content.addView(balanceHint, bhlp);
    final Runnable refreshBal = () -> {
      Workplace w = data.workplace(wid[0]);
      if (w == null) return;
      LeaveBalance.PaidLeave p = LeaveBalance.paidLeaveForYear(w, data.leaves, data.shifts, date.getYear());
      int used = LeaveBalance.regularOffUsed(data.leaves, w.id, date.getYear(), date.getMonthValue());
      balanceHint.setText(p.line() + "\n" + LeaveBalance.regularOffLine(w, used) + " · 기본 " + LeaveBalance.dayLabel(LeaveBalance.normalizeAnnualDays(w.annualPaidLeaveDays)) + "일");
    };
    for (int i = 0; i < wChips.size(); i++) {
      final int idx = i;
      wChips.get(i).setOnClickListener(v -> {
        // v0.6.4 감사: 보관 근무지를 숨긴 leaveWorkplaces 기준으로 읽습니다(예전에는 data.workplaces를 써서
        // 보관 근무지가 앞에 있으면 엉뚱한/보관된 근무지가 선택되고 다른 칩이 강조됐습니다).
        wid[0] = leaveWorkplaces.get(idx).id;
        for (int j = 0; j < wChips.size(); j++) restyleChip(wChips.get(j), leaveWorkplaces.get(j).id.equals(wid[0]));
        refreshBal.run();
      });
    }
    refreshBal.run();

    final Dialog[] ref = new Dialog[1];
    if (!isNew) {
      LinearLayout delRow = Views.actions(content);
      Views.dangerButton(delRow, "이 기록 삭제", () -> {
        if (ref[0] != null) ref[0].dismiss();
        main.post(() -> confirmDeleteLeave(existing, date));
      });
    }

    ref[0] = showFormDialog(isNew ? "휴무·휴가 추가" : "휴무·휴가 수정", content, isNew ? "추가" : "수정 저장", "취소", () -> {
      if (!isNew && !data.leaves.contains(existing)) {
        toast("이미 삭제된 기록입니다");
        return true;
      }
      String reason = reasonEdit.getText().toString().trim();
      String memo = memoEdit.getText().toString().trim();
      LeaveEntry e = isNew ? new LeaveEntry(PayData.newId("lv", data.leaveIds()), wid[0], date.toString(), kind[0]) : existing;
      e.workplaceId = wid[0];
      e.kind = LeaveEntry.normalizeKind(kind[0]);
      e.date = date.toString();
      e.reason = reason;
      e.memo = memo;
      e.deductPaidLeave = LeaveEntry.KIND_OTHER.equals(e.kind) && deduct[0];
      if (isNew) data.leaves.add(e);
      saveData();
      toast(isNew ? "휴무·휴가 기록을 추가했습니다" : "휴무·휴가 기록을 저장했습니다");
      return true;
    }, null, false);
  }

  /** v0.2.6: 휴무·휴가 기록 삭제 확인 — 날짜 상세에서 지웠으면 그 날짜 상세를 다시 연다. */
  private void confirmDeleteLeave(final LeaveEntry e, final LocalDate reopenDate) {
    showGlassDialog("휴무·휴가 삭제", e.date + " " + e.kindLabel() + " 기록을 삭제할까요?", "삭제", "취소", () -> {
      data.leaves.remove(e);
      saveData();
      toast("휴무·휴가 기록을 삭제했습니다");
      render();
      if (reopenDate != null) main.post(() -> { if (alive() && activeDialog == null) showDayDialog(reopenDate); });
    }, null, false);
  }

  /**
   * v0.0.5: 불투명 다이얼로그 하나만 유지한다. 이미 뜬 다이얼로그가 있으면 먼저 닫고 새 것을 띄운다.
   * 닫힐 때 참조를 비우고, 자동 업데이트 안내가 밀려 있으면 이어서 띄운다.
   */
  private void activateDialog(final Dialog dialog) {
    activateDialog(dialog, null);
  }

  /**
   * v0.0.8: rebuilder는 야간/주간 모드가 바뀔 때 이 다이얼로그를 같은 문구·동작으로 새 팔레트에
   * 다시 그리는 방법이다(null이면 다시 그릴 수 없어 닫는다).
   */
  private void activateDialog(final Dialog dialog, final Runnable rebuilder) {
    dismissPicker();
    if (activeDialog != null && activeDialog != dialog && activeDialog.isShowing()) {
      activeDialog.dismiss();
    }
    activeDialog = dialog;
    activeDialogRebuilder = rebuilder;
    activeDialogFormDraft = null;
    dialog.setOnDismissListener(d -> {
      if (activeDialog == dialog) activeDialog = null;
      if (activeDialog == dialog) activeDialogFormDraft = null;
      if (activeDialog == null) activeDialogRebuilder = null;
      if (dialog == dayDialogRef) {
        dayDialogRef = null;
        openDayDialogDate = null;
      }
      if (dialog == shiftEditorDialogRef) {
        shiftEditorDialogRef = null;
        shiftDraftCapture = null;
      }
      // v0.6.9 (PadGuard v0.3.14 패리티): 일회용 닫힘 훅 — [되돌리기] 확인 창이 어떤 경로로 닫혀도 기억을 지운다.
      Runnable onDismissed = dialogDismissHook;
      dialogDismissHook = null;
      if (onDismissed != null) onDismissed.run();
      main.post(this::flushDeferredUpdateDialog);
    });
    dialog.show();
  }

  /** 다른 다이얼로그 뒤에 밀려 있던 자동 업데이트 안내를 띄운다. */
  private void flushDeferredUpdateDialog() {
    if (!alive() || deferredUpdateDialog == null) {
      // v0.5.0: 위젯 기록 변경이 다이얼로그 뒤에 밀려 있었으면 다이얼로그가 닫힌 지금 반영한다.
      reloadIfWidgetChanged();
      return;
    }
    if (activeDialog != null && activeDialog.isShowing()) return;
    AppUpdater.ReleaseInfo rel = deferredUpdateDialog;
    deferredUpdateDialog = null;
    showUpdateDialog(rel);
    reloadIfWidgetChanged();
  }

  private void confirmDeleteShift(final Shift s) {
    showGlassDialog("근무 삭제", s.date + " " + s.timeLabel() + " 근무 기록을 삭제할까요?", "삭제", "취소", () -> {
      data.shifts.remove(s);
      saveData();
      toast("근무 기록을 삭제했습니다");
      render();
    }, null, false);
  }

  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn) {
    showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        (String[]) null, (Runnable[]) null);
  }

  /**
   * v0.6.1 (PadCTS v1.3.16 parity): 같은 다이얼로그에 선택적 중립 버튼 하나({@code extraLabel} — 실패 다운로드
   * 상세의 [복사])를 함께 둔다. 버튼이 셋이면 폭과 무관하게 버튼 열(중립 · 닫기 · 주 동작)로 쌓아 360dp·
   * 600dp 1.15×에서 글자가 잘리지 않는다. {@code extraLabel}이 null이면 기존 2버튼 다이얼로그와 같다.
   * v0.6.4: 중립 버튼 목록(extraLabels/extraActions)으로 일반화 — [기록 요약]의 [복사]·[확인 기록 지우기]·
   * [다운로드 기록 지우기]를 한 열에 쌓는다.
   */
  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String extraLabel, final Runnable onExtra) {
    showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabel == null ? null : new String[] {extraLabel},
        extraLabel == null ? null : new Runnable[] {onExtra});
  }

  /** v0.6.4: 중립 버튼을 여러 개 세로로 쌓는 본체. extraLabels가 비면 기존 2/3버튼 다이얼로그와 같다. */
  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String[] extraLabels, final Runnable[] extraActions) {
    showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabels, extraActions, null);
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 패리티): 중립 버튼마다 TalkBack 설명(extraDescriptions, 같은 순서·null 허용)을
   * 따로 지정하는 오버로드 — [기록 요약]의 분류 바로가기 버튼에 "필터 적용: 확인 · HTTP 5xx 1" 같은
   * 이름을 붙인다.
   */
  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String[] extraLabels, final Runnable[] extraActions, final String[] extraDescriptions) {
    if (!alive()) return;
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    // v0.2.5: 업데이트 안내처럼 긴 본문도 짧은 가로 화면에서 글자가 사라지지 않게
    // FormDialogBox(높이 상한) + CappedScrollView(내용이 길면 스크롤)로 감싼다.
    FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = dp(DialogLayout.PADDING_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText(title);
    // v0.2.8: 업데이트 팝업 제목 20 → 17sp, 본문 15 → 14sp, 여백 28 → 20dp —
    // 360dp 휴대폰과 960×540dp 가로 태블릿에서 글자가 커서 본문이 잘리던 문제를 고친다.
    Views.dialogText(t, DialogLayout.TITLE_SP);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text));
    box.addView(t);

    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    TextView m = new TextView(this);
    m.setText(message == null ? "" : message);
    Views.dialogText(m, DialogLayout.BODY_SP);
    m.setTextColor(ink(R.color.op_text_secondary));
    m.setLineSpacing(0f, 1.18f);
    m.setMinHeight(dp(20));
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
    mp.setMargins(0, dp(10), 0, 0);
    content.addView(m, mp);
    ScrollView sv = cappedScroll(content, 0);
    box.addView(sv);

    boolean hasExtra = false;
    if (extraLabels != null) {
      for (String l : extraLabels) {
        if (l != null && !l.isEmpty()) {
          hasExtra = true;
          break;
        }
      }
    }
    boolean twoButtons = negativeLabel != null;
    LinearLayout row = (twoButtons && !hasExtra && !alwaysColumn && !NarrowLayout.stackDialogButtons(getResources().getConfiguration().screenWidthDp))
        ? Views.actions(box) : Views.buttonColumn(box);
    if (hasExtra) {
      for (int i = 0; i < extraLabels.length; i++) {
        final String label = extraLabels[i];
        if (label == null || label.isEmpty()) continue;
        final Runnable act = extraActions != null && i < extraActions.length ? extraActions[i] : null;
        Button extraBtn = Views.button(row, label, () -> {
          dialog.dismiss();
          if (act != null) act.run();
        });
        if (extraDescriptions != null && i < extraDescriptions.length
            && extraDescriptions[i] != null && !extraDescriptions[i].isEmpty()) {
          extraBtn.setContentDescription(extraDescriptions[i]);
        }
      }
    }
    if (twoButtons) {
      Views.button(row, negativeLabel, () -> {
        dialog.dismiss();
        if (onNegative != null) onNegative.run();
        if (alive()) render();
      });
    }
    Views.primaryButton(row, positiveLabel == null ? "확인" : positiveLabel, () -> {
      dialog.dismiss();
      if (onPositive != null) onPositive.run();
    });

    dialog.setContentView(box);
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0x00000000));
      applyDialogWindowWidth(w);
    }
    // v0.0.8: 야간/주간 모드가 바뀌면 같은 문구·같은 동작으로 새 팔레트에 다시 띄운다.
    activateDialog(dialog, () -> showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn, extraLabels, extraActions, extraDescriptions));
  }

  /** 반환값이 true면 다이얼로그를 닫는다. */
  private interface DialogAction {
    boolean run();
  }

  /** 제목 + (스크롤되는) 내용 + 버튼의 불투명 다이얼로그. v0.2.3: 높이 상한(화면의 85%) 안에서 스크롤 영역이 남는 높이를 차지해 하단 버튼이 항상 보인다. */
  private Dialog showFormDialog(String title, View content, String positiveLabel, String negativeLabel,
      final DialogAction onPositive, final Runnable onNegative, final boolean alwaysColumn) {
    if (!alive()) return null;
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    FormDialogBox box = new FormDialogBox(this, formDialogMaxHeightPx());
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = dp(DialogLayout.PADDING_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText(title);
    Views.dialogText(t, DialogLayout.TITLE_SP);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text));
    box.addView(t);

    // v0.2.5: 내용이 길어도 버튼이 화면 밖으로 밀리지 않도록 CappedScrollView(weight 0 · WRAP_CONTENT)로 감싼다.
    // 높이 상한은 FormDialogBox가 스크롤 밖 높이를 뺀 만큼으로 정한다(측정 중 LayoutParams 변경 없음).
    ScrollView sv = cappedScroll(content, 10);
    box.addView(sv);

    boolean twoButtons = negativeLabel != null;
    LinearLayout row = (twoButtons && !alwaysColumn && !NarrowLayout.stackDialogButtons(getResources().getConfiguration().screenWidthDp))
        ? Views.actions(box) : Views.buttonColumn(box);
    if (twoButtons) {
      Views.button(row, negativeLabel, () -> {
        dialog.dismiss();
        if (onNegative != null) onNegative.run();
        if (alive()) render();
      });
    }
    Views.primaryButton(row, positiveLabel == null ? "확인" : positiveLabel, () -> {
      boolean close = onPositive == null || onPositive.run();
      if (close) dialog.dismiss();
      if (alive() && close) render();
    });

    dialog.setContentView(box);
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0x00000000));
      applyDialogWindowWidth(w);
    }
    activateDialog(dialog);
    return dialog;
  }

  /**
   * v0.1.5: 모든 다이얼로그 창 폭을 NarrowLayout.dialogWindowWidthDp(min(520, 화면-32)) 하나로 통일한다.
   * 화면 폭은 지금 configuration에서 읽으므로 회전 뒤 다시 적용하면 가로에서 열린 520dp 창이
   * 세로(360dp)에서 화면을 넘지 않는다.
   */
  private int dialogWindowWidthPx() {
    int widthDp = getResources().getConfiguration().screenWidthDp;
    return Math.max(1, dp(Math.round(NarrowLayout.dialogWindowWidthDp(widthDp))));
  }

  private void applyDialogWindowWidth(Window w) {
    if (w == null) return;
    w.setLayout(dialogWindowWidthPx(), WindowManager.LayoutParams.WRAP_CONTENT);
    // v0.2.9: 폼 안 EditText를 누르면 키보드(IME)가 올라온다 — 다이얼로그 창을 키보드 위로 줄여
    // 입력칸과 하단 고정 버튼이 키보드에 가리지 않게 한다(FormDialogBox 높이 상한과 함께 동작).
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED);
    // v0.2.9: 회전으로 화면 높이가 바뀌면 열린 폼 다이얼로그의 높이 상한도 새 화면의 85%로 다시 맞춘다.
    FormDialogBox box = findFormDialogBox(w.getDecorView());
    if (box != null) box.setMaxHeightPx(formDialogMaxHeightPx());
  }

  /** v0.1.5: 회전·멀티윈도우 크기 변경(configChanges로 재생성 없음) 때 열려 있는 다이얼로그 창 폭을 새 화면에 맞춘다. */
  private void updateActiveDialogWidth() {
    if (activeDialog == null || !activeDialog.isShowing()) return;
    applyDialogWindowWidth(activeDialog.getWindow());
  }

  /** 열린 다이얼로그 창 안의 FormDialogBox를 찾는다(없으면 null). */
  private static FormDialogBox findFormDialogBox(View v) {
    if (v == null) return null;
    if (v instanceof FormDialogBox) return (FormDialogBox) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        FormDialogBox found = findFormDialogBox(g.getChildAt(i));
        if (found != null) return found;
      }
    }
    return null;
  }

  private TextView formLabel(String text) {
    TextView l = new TextView(this);
    l.setText(text);
    Views.controlText(l, Views.CAPTION);
    l.setTypeface(Views.medium());
    l.setTextColor(ink(R.color.op_text_secondary));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(dp(2), dp(10), 0, dp(4));
    l.setLayoutParams(lp);
    return l;
  }

  // ---------------------------------------------------------------- shift editor

  private void openShiftEditor(final Shift existing, final String defaultDate) {
    openShiftEditor(existing, defaultDate, null);
  }

  /**
   * v0.0.5: draft가 있으면 재생성 전에 입력하던 근무지·날짜·시각·휴게·결근·메모를 그대로 채워 다시 연다.
   */
  private void openShiftEditor(final Shift existing, final String defaultDate, final Bundle draft) {
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      return;
    }
    // v0.3.2: 보관(archived)한 근무지는 새 근무의 근무지 선택 목록에서 숨긴다(편집 중인 기존 근무지의 근무지는 남김).
    final List<Workplace> wChoices = selectableWorkplaces(existing != null ? existing.workplaceId : null);
    if (wChoices.isEmpty()) {
      toast("보관되지 않은 근무지가 없습니다. [설정]의 근무지 관리에서 [복구]해 주세요");
      return;
    }
    final String[] chosenWid = {existing != null ? existing.workplaceId : activeWorkplaceId};
    if (draft != null) {
      String dw = draft.getString("workplaceId", "");
      if (data.workplace(dw) != null) chosenWid[0] = dw;
    }
    if (data.workplace(chosenWid[0]) == null || !containsWorkplace(wChoices, chosenWid[0])) chosenWid[0] = wChoices.get(0).id;

    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    // 근무지 칩
    content.addView(formLabel("근무지"));
    final LinearLayout wRow = chipRow();
    final TextView wageHint = textLabel("", Views.CAPTION, R.color.op_text_secondary, false);
    final Runnable refreshWageHint = () -> {
      Workplace cw = data.workplace(chosenWid[0]);
      if (cw == null) {
        wageHint.setText("");
        return;
      }
      // v0.2.8: 월급제(정직원) 근무지에 시급 0원·최저시급 안내를 보여 주던 문제를 고쳤다 —
      // 월 기본급과 통상시급을 보여 주고 최저시급 비교는 시급제에만 한다.
      if (cw.isSalaried()) {
        long ordinary = PayCalculator.effectiveHourlyWage(cw);
        wageHint.setText("월급제 · 기본급 " + PayRules.won(cw.baseSalary) + "원"
            + (ordinary > 0 ? " · 통상시급 " + PayRules.won(ordinary) + "원" : ""));
        wageHint.setTextColor(ink(R.color.op_text_secondary));
        return;
      }
      int y = year;
      LocalDate dd = parseDateInput(defaultDate);
      if (dd != null) y = dd.getYear();
      String warn = PayRules.minWageWarning(y, cw.hourlyWage);
      if (warn == null) {
        wageHint.setText("시급 " + PayRules.won(cw.hourlyWage) + "원 · " + PayRules.minWageBasisYear(y) + "년 최저시급 " + PayRules.won(PayRules.minWageForYear(y)) + "원 이상");
        wageHint.setTextColor(ink(R.color.op_text_secondary));
      } else {
        wageHint.setText("안내: " + warn + " (" + PayRules.minWageBasisYear(y) + "년 기준)");
        wageHint.setTextColor(ink(R.color.op_warning));
      }
    };
    final List<TextView> wChips = new ArrayList<>();
    for (final Workplace w : wChoices) {
      TextView chip = choiceChip(w.name + (w.archived ? " (보관)" : ""), w.id.equals(chosenWid[0]), () -> {
        chosenWid[0] = w.id;
        for (int i = 0; i < wChips.size(); i++) restyleChip(wChips.get(i), wChoices.get(i).id.equals(chosenWid[0]));
        activeWorkplaceId = w.id;
        refreshWageHint.run();
      });
      wChips.add(chip);
      wRow.addView(chip);
    }
    content.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));
    if (wChoices.size() < data.workplaces.size()) {
      Views.caption(content, "보관된 근무지는 이 목록에 보이지 않습니다. 예전 기록을 고치려면 그 근무를 달력에서 눌러 [수정]하세요.");
    }
    LinearLayout.LayoutParams whlp = new LinearLayout.LayoutParams(-1, -2);
    whlp.setMargins(dp(2), dp(2), 0, 0);
    content.addView(wageHint, whlp);
    refreshWageHint.run();

    content.addView(formLabel("날짜 (버튼을 누르면 달력)"));
    final Button dateEdit = datePickerField(draft != null ? draft.getString("date", defaultDate) : defaultDate);
    content.addView(dateEdit);

    LinearLayout timeRow = new LinearLayout(this);
    timeRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    left.addView(formLabel("시작 (누르면 시/분 선택)"));
    final Button startEdit = timePickerField(draft != null ? draft.getString("start", "09:00") : (existing != null ? PayRules.clockLabel(existing.startMin).replace("익일 ", "") : "09:00"), DateTimeInput.DEFAULT_START_MIN);
    left.addView(startEdit);
    LinearLayout right = new LinearLayout(this);
    right.setOrientation(LinearLayout.VERTICAL);
    right.addView(formLabel("종료 (자정 넘기면 02:00)"));
    int defaultEnd = 15 * 60;
    if (existing != null) defaultEnd = existing.endMin;
    final Button endEdit = timePickerField(draft != null ? draft.getString("end", "15:00") : (existing != null ? PayRules.clockLabel(existing.endMin).replace("익일 ", "") : PayRules.clockLabel(defaultEnd).replace("익일 ", "")), DateTimeInput.normalizeMinutes(defaultEnd));
    right.addView(endEdit);
    LinearLayout.LayoutParams half1 = new LinearLayout.LayoutParams(0, -2, 1f);
    half1.setMargins(0, 0, dp(8), 0);
    timeRow.addView(left, half1);
    timeRow.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(timeRow);

    content.addView(formLabel("휴게시간 (분)"));
    Workplace initW = data.workplace(chosenWid[0]);
    final EditText breakEdit = field("0", draft != null ? draft.getString("break", "0") : String.valueOf(existing != null ? existing.breakMinutes : (initW != null ? initW.breakMinutes : 0)), InputType.TYPE_CLASS_NUMBER);
    content.addView(breakEdit);
    final NumberCheck breakCheck = attachNumberCheck(content, breakEdit, 0, Shift.MAX_SPAN_MINUTES, "휴게시간(분)", true);
    attachBreakHelper(content, startEdit, endEdit, breakEdit);

    final boolean[] absent = {draft != null ? draft.getBoolean("absent", false) : (existing != null && existing.absent)};
    // v0.2.4: 근무 상태 — 근무 / 연차(유급 8h) / 반차(유급 4h) / 무급휴가.
    final String[] leave = {draft != null ? Shift.normalizeLeave(draft.getString("leave", ""))
        : (existing != null ? Shift.normalizeLeave(existing.leaveType) : "")};
    final Switch[] absentSwitchRef = new Switch[1];
    content.addView(formLabel("근무 상태"));
    final String[] leaveKeys = {"", Shift.LEAVE_ANNUAL, Shift.LEAVE_HALF, Shift.LEAVE_UNPAID};
    final String[] leaveLabels = {"근무", "연차 (유급)", "반차 (유급)", "무급휴가"};
    final LinearLayout leaveRow = chipRow();
    final List<TextView> leaveChips = new ArrayList<>();
    for (int i = 0; i < leaveKeys.length; i++) {
      final String key = leaveKeys[i];
      TextView chip = choiceChip(leaveLabels[i], key.equals(leave[0]), () -> {
        leave[0] = key;
        for (int k = 0; k < leaveChips.size(); k++) restyleChip(leaveChips.get(k), leaveKeys[k].equals(leave[0]));
        if (!key.isEmpty() && absentSwitchRef[0] != null) absentSwitchRef[0].setChecked(false);
      });
      leaveChips.add(chip);
      leaveRow.addView(chip);
    }
    content.addView(scrollRow(leaveRow), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "연차(유급 8시간)·반차(유급 4시간)는 시급제면 소정근로시간 × 시급으로 유급 처리하고(월급제는 기본급에 포함), 무급휴가는 급여 없이 결근 차감 없이 기록합니다.");
    Switch absentSwitch = Views.toggleRow(content, "결근", "일하지 않은 날로 표시합니다. 그 주 주휴수당(개근)이 빠집니다.", absent[0],
        (buttonView, isChecked) -> absent[0] = isChecked);
    absentSwitchRef[0] = absentSwitch;
    final boolean[] specialWork = {draft != null ? draft.getBoolean("specialWork", existing != null && existing.specialWork)
        : (existing != null && existing.specialWork)};
    Views.toggleRow(content, "특근 (휴무일·고정 휴무 초과 근무)", "월급제는 특근 시간 × 통상시급 × 1.5를 특근수당으로 더하고, 시급제는 5인 이상일 때 0.5배 가산합니다. 고정 휴무 N일 · 특근 M일 배지에도 셉니다.", specialWork[0],
        (buttonView, isChecked) -> specialWork[0] = isChecked);

    content.addView(formLabel("메모 (선택)"));
    final EditText memoEdit = field("예: 대타, 교육", draft != null ? draft.getString("memo", "") : (existing != null ? existing.memo : ""), InputType.TYPE_CLASS_TEXT);
    content.addView(memoEdit);

    Views.caption(content, "시작·종료가 09:00~02:00처럼 자정을 넘기면 자동으로 다음 날로 계산합니다.");

    final Dialog editor = showFormDialog(existing == null ? "근무 추가" : "근무 수정", content, existing == null ? "추가" : "수정 저장", "취소", () -> {
      if (existing != null && !data.shifts.contains(existing)) {
        toast("이미 삭제된 근무 기록입니다");
        return true;
      }
      LocalDate date = parseDateInput(dateEdit.getText().toString());
      if (date == null) {
        toast("날짜를 2026-12-25 형식으로 입력해 주세요");
        return false;
      }
      final boolean isLeave = !leave[0].isEmpty();
      int st = parseTimeInput(startEdit.getText().toString());
      int en = parseTimeInput(endEdit.getText().toString());
      if (!isLeave) {
        if (st < 0 || en < 0) {
          toast("시각을 09:00 형식으로 입력해 주세요");
          return false;
        }
        if (st == en) {
          // v0.0.3: 시작=종료를 자정 넘김으로 바꾸면 24시간 근무가 돼 버려서 막는다.
          toast("시작과 종료 시각이 같습니다. 다르게 입력해 주세요");
          return false;
        }
      } else if (st < 0 || en < 0 || st == en) {
        // 휴가는 시각이 의미 없으므로 기본 09:00~15:00으로 저장한다.
        st = 9 * 60;
        en = 15 * 60;
      }
      if (en <= st) en += 1440;
      if (!requireNumber(breakCheck)) return false;
      int br = parseIntOr(breakEdit.getText().toString(), 0);
      if (br < 0) br = 0;
      if (!isLeave && br >= en - st) {
        toast("휴게시간이 근무 시간보다 깁니다");
        return false;
      }
      String wid = chosenWid[0];
      if (data.workplace(wid) == null) {
        toast("근무지를 선택해 주세요");
        return false;
      }
      final boolean leaveOn = isLeave && !absent[0];
      // v0.2.6: 정기·추가 휴무로 표시한 날에 근무를 넣으면 특근으로 표시한다(휴무일 출근).
      final boolean offDayAuto = !leaveOn && !absent[0] && LeaveBalance.hasOffEntry(data.leaves, date.toString());
      if (existing == null) {
        Shift s = new Shift(PayData.newId("s", data.shiftIds()), wid, date.toString(), st, en, br);
        s.absent = absent[0];
        s.leaveType = leaveOn ? leave[0] : "";
        s.specialWork = specialWork[0];
        if (offDayAuto) s.specialWork = true;
        s.memo = memoEdit.getText().toString().trim();
        data.shifts.add(s);
        toast(offDayAuto ? "휴무일 출근이라 특근(특)으로 표시해 추가했습니다" : "근무를 추가했습니다");
      } else {
        existing.workplaceId = wid;
        existing.date = date.toString();
        existing.startMin = st;
        existing.endMin = en;
        existing.breakMinutes = br;
        existing.absent = absent[0];
        existing.leaveType = leaveOn ? leave[0] : "";
        existing.specialWork = specialWork[0];
        if (offDayAuto) existing.specialWork = true;
        existing.memo = memoEdit.getText().toString().trim();
        toast(offDayAuto ? "휴무일 출근이라 특근(특)으로 표시해 저장했습니다" : "근무를 저장했습니다");
      }
      activeWorkplaceId = wid;
      saveData();
      return true;
    }, null, false);
    // v0.0.5: 편집 창이 열려 있는 동안 입력칸을 Bundle로 뽑을 수 있게 하고, 재생성 때 그대로 되살린다.
    if (editor != null) {
      shiftEditorDialogRef = editor;
      shiftDraftCapture = () -> {
        Bundle b = new Bundle();
        b.putString("existingId", existing == null ? "" : existing.id);
        b.putString("workplaceId", chosenWid[0]);
        b.putString("date", dateEdit.getText().toString());
        b.putString("start", startEdit.getText().toString());
        b.putString("end", endEdit.getText().toString());
        b.putString("break", breakEdit.getText().toString());
        b.putBoolean("absent", absent[0]);
        b.putString("leave", leave[0]);
        b.putBoolean("specialWork", specialWork[0]);
        // v0.0.9: 메모 거대 붙여넣기가 Bundle을 넘기지 않게 64KB로 자른다.
        b.putString("memo", capDraft(memoEdit.getText().toString()));
        return b;
      };
    }
  }

  /**
   * 휴게시간 자동 제안 도우미(v0.0.3): 시작·종료 시각에 맞는 근로기준법 제54조 권장 휴게시간
   * (4시간 이상 30분, 8시간 이상 60분)을 안내하고 버튼 한 번으로 휴게시간 입력칸에 채운다.
   * 법정 최소보다 짧게 입력해도 저장을 막지 않고 안내 색만 바꾼다(유급 휴게 등 계약 차이).
   */
  private LinearLayout attachBreakHelper(LinearLayout content, final TextView startEdit, final TextView endEdit, final EditText breakEdit) {
    final TextView hint = textLabel("", Views.CAPTION, R.color.op_text_muted, false);
    hint.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(dp(2), dp(4), 0, 0);
    content.addView(hint, hlp);
    final Button auto = smallButton("권장 휴게 넣기", false, () -> {});
    auto.setOnClickListener(v -> {
      int st = parseTimeInput(startEdit.getText().toString());
      int en = parseTimeInput(endEdit.getText().toString());
      if (st < 0 || en < 0) {
        toast("시각을 09:00 형식으로 입력해 주세요");
        return;
      }
      if (en <= st) en += 1440;
      int sug = BreakRule.suggestBreakMinutes(en - st);
      if (sug <= 0) {
        toast("4시간 미만 근무는 법정 휴게 기준이 없습니다");
        return;
      }
      breakEdit.setText(String.valueOf(sug));
      toast("권장 휴게 " + sug + "분을 넣었습니다");
    });
    final Runnable refresh = () -> {
      int st = parseTimeInput(startEdit.getText().toString());
      int en = parseTimeInput(endEdit.getText().toString());
      int sug;
      if (st < 0 || en < 0) {
        hint.setText("시작·종료 시각을 넣으면 근로기준법 제54조(4시간 30분·8시간 60분) 권장 휴게시간을 알려 줍니다.");
        hint.setTextColor(ink(R.color.op_text_muted));
        sug = 0;
        auto.setText("권장 휴게 넣기");
      } else {
        if (en <= st) en += 1440;
        int span = en - st;
        int cur = parseIntOr(breakEdit.getText().toString(), 0);
        sug = BreakRule.suggestBreakMinutes(span);
        hint.setText(BreakRule.hint(span, cur));
        // v0.0.4: 법정 최소 미달뿐 아니라 휴게가 총 근무시간을 넘는 경우도 경고 색으로 안내한다.
        hint.setTextColor(ink(BreakRule.warning(span, cur) != null ? R.color.op_warning : R.color.op_text_muted));
        auto.setText(sug > 0 ? ("권장 휴게 " + sug + "분 넣기") : "4시간 미만 · 휴게 기준 없음");
      }
      auto.setEnabled(sug > 0);
      auto.setAlpha(sug > 0 ? 1f : 0.45f);
    };
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(6), 0, 0);
    row.addView(auto, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(row, rlp);
    TextWatcher watcher = new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { refresh.run(); }
    };
    startEdit.addTextChangedListener(watcher);
    endEdit.addTextChangedListener(watcher);
    breakEdit.addTextChangedListener(watcher);
    refresh.run();
    return row;
  }

  private void restyleChip(TextView t, boolean selected) {
    t.setTextColor(ink(selected ? R.color.op_on_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    if (selected) {
      bg.setColor(ink(R.color.op_primary));
      bg.setStroke(dp(1), ink(R.color.op_primary));
    } else {
      bg.setColor(ink(R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke));
    }
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
  }

  // ================================================================ TAB 2: PAY · STATS

  private int payStartDayFor(Workplace filterWorkplace) {
    if (filterWorkplace != null) return PayCycle.normalizeStartDay(filterWorkplace.payStartDay);
    for (Workplace w : data.workplaces) if (w != null) return PayCycle.normalizeStartDay(w.payStartDay);
    return 1;
  }

  /** v0.3.2: 정산 기간 프리셋 모드 — 필터 근무지, 없으면 첫 근무지 기준(기본 모드는 빈 문자열). */
  private String payPeriodModeFor(Workplace filterWorkplace) {
    if (filterWorkplace != null) return PayPeriod.normalizeMode(filterWorkplace.payPeriodMode);
    for (Workplace w : data.workplaces) if (w != null) return PayPeriod.normalizeMode(w.payPeriodMode);
    return PayPeriod.MODE_DEFAULT;
  }

  /** v0.2.4: 그 정산 월의 당월 추가 지급·차감(data.adjustments)을 반영해 계산한다. */
  private PayCalculator.Result calcRange(LocalDate from, LocalDate toExclusive, String filter, int anchorYear, int anchorMonth) {
    return PayCalculator.calculate(data.workplaces, data.shifts, from, toExclusive, filter,
        data.adjustments, PayAdjustment.monthKey(anchorYear, anchorMonth));
  }

  private PayCalculator.Result payResult() {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, startDay, payPeriodModeFor(filterW));
    return calcRange(range[0], range[1], payFilter, payYear, payMonth);
  }

  private void shiftPayMonth(int delta) {
    LocalDate d = LocalDate.of(payYear, payMonth, 1).plusMonths(delta);
    payYear = d.getYear();
    payMonth = d.getMonthValue();
    scrollToTopNext = true;
    render();
  }

  private void buildPayPage(LinearLayout page) {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    String periodMode = payPeriodModeFor(filterW);
    LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, startDay, periodMode);
    PayCalculator.Result r = calcRange(range[0], range[1], payFilter, payYear, payMonth);
    LocalDate prevPayMonth = LocalDate.of(payYear, payMonth, 1).minusMonths(1);
    LocalDate[] prevRange = PayPeriod.rangeFor(prevPayMonth.getYear(), prevPayMonth.getMonthValue(), startDay, periodMode);
    PayCalculator.Result prevR = calcRange(prevRange[0], prevRange[1], payFilter, prevPayMonth.getYear(), prevPayMonth.getMonthValue());

    LinearLayout switcher = horizontal();
    switcher.addView(Views.iconButton(this, R.drawable.op_ic_chevron_left, "이전 정산 월", () -> shiftPayMonth(-1)));
    TextView title = new TextView(this);
    title.setText(PayCycle.monthTitle(payYear, payMonth) + " 정산");
    Views.pageText(title, Views.TITLE);
    title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    title.setTextColor(ink(R.color.op_text));
    title.setGravity(Gravity.CENTER);
    switcher.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    switcher.addView(Views.iconButton(this, R.drawable.op_ic_chevron_right, "다음 정산 월", () -> shiftPayMonth(1)));
    page.addView(switcher, new LinearLayout.LayoutParams(-1, -2));
    // v0.3.2: 현재 적용 기간을 짧은 기간(예: 11/16 ~ 12/15)과 프리셋 이름으로 또렷하게 보여 준다.
    TextView rangeLabel = textLabel("정산 기간 " + PayPeriod.compactRange(range[0], range[1]) + " · " + PayPeriod.describe(startDay, periodMode)
        + (filterW == null && data.workplaces.size() > 1 ? " (첫 근무지 기준)" : ""),
        Views.CAPTION, R.color.op_text, true);
    rangeLabel.setGravity(Gravity.CENTER);
    rangeLabel.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams rllp = new LinearLayout.LayoutParams(-1, -2);
    rllp.setMargins(0, dp(2), 0, 0);
    page.addView(rangeLabel, rllp);

    // 근무지 필터 칩 (v0.3.2: 보관 근무지는 이름 옆에 (보관) 표시 — 과거 기록·명세서는 그대로 볼 수 있다)
    LinearLayout fRow = chipRow();
    fRow.addView(choiceChip("전체", payFilter == null || payFilter.isEmpty(), () -> {
      payFilter = "";
      scrollToTopNext = true;
      render();
    }));
    for (final Workplace w : data.workplaces) {
      fRow.addView(choiceChip(w.archived ? w.name + " (보관)" : w.name, w.id.equals(payFilter), () -> {
        payFilter = w.id;
        scrollToTopNext = true;
        render();
      }));
    }
    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
    flp.setMargins(0, dp(8), 0, dp(4));
    page.addView(scrollRow(fRow), flp);

    // ---- 정산 요약
    section(page, "SUMMARY", "정산 요약", "선택한 정산 기간과 근무지 기준으로 계산한 금액입니다.");
    LinearLayout sum = Views.card(page);
    // v0.1.3: 달력 요약 카드에 있던 급여일 D-day 배지를 급여·통계 탭 정산 요약으로 옮겼다.
    LinearLayout sumHead = horizontal();
    sumHead.setGravity(Gravity.CENTER_VERTICAL);
    TextView netLabel = textLabel("예상 실수령액", Views.CAPTION, R.color.op_text_secondary, true);
    sumHead.addView(netLabel, new LinearLayout.LayoutParams(0, -2, 1f));
    PaydayCountdown payday = PaydayCountdown.nearest(data.workplaces, LocalDate.now());
    if (payday != null) {
      TextView badge = tag(payday.badgeLabel(), R.color.op_on_primary_container, R.color.op_primary_container);
      badge.setContentDescription(payday.accessibilityLabel());
      sumHead.addView(badge);
    }
    sum.addView(sumHead);
    // v0.4.1 히어로 숫자: 32sp Bold + 자간 −0.02em + tabular-nums(tnum) — 카드 최상단에 시원하게.
    TextView net = new TextView(this);
    net.setText(PayRules.won(r.net) + "원");
    Views.heroNumber(net);
    net.setTextColor(ink(R.color.op_text));
    net.setSingleLine(true);
    net.setEllipsize(TextUtils.TruncateAt.END);
    sum.addView(net);
    LinearLayout deltaRow = horizontal();
    LinearLayout.LayoutParams drlp = new LinearLayout.LayoutParams(-1, -2);
    drlp.setMargins(0, dp(8), 0, 0);
    sum.addView(deltaRow, drlp);
    String delta = MonthComparison.label(prevR.net, prevR.shiftCount, r.net);
    deltaRow.addView(tag(delta, R.color.op_text, R.color.op_choice_fill));
    if (payday != null) {
      TextView payCaption = textLabel(payday.caption(), 11, R.color.op_text_secondary, false);
      payCaption.setGravity(Gravity.END);
      LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(0, -2, 1f);
      pclp.setMargins(dp(8), 0, 0, 0);
      deltaRow.addView(payCaption, pclp);
    } else {
      TextView payHint = textLabel("근무지 설정에서 급여일을 넣으면 D-day 배지가 표시됩니다", 11, R.color.op_text_muted, false);
      payHint.setGravity(Gravity.END);
      LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(0, -2, 1f);
      phlp.setMargins(dp(8), 0, 0, 0);
      deltaRow.addView(payHint, phlp);
    }
    // v0.3.7: 전월 대비 실수령·연장·특근·근무일 증감 한 줄 요약(MonthCompare) — 지난달 기록이 없으면 컴팩트 안내.
    String compareText = MonthCompare.line(prevR, r);
    TextView compareLine = textLabel(compareText, Views.CAPTION, R.color.op_text_secondary, true);
    compareLine.setLineSpacing(0, 1.15f);
    compareLine.setContentDescription("전월 대비 증감: " + compareText);
    LinearLayout.LayoutParams cmpLp = new LinearLayout.LayoutParams(-1, -2);
    cmpLp.setMargins(0, dp(6), 0, 0);
    sum.addView(compareLine, cmpLp);
    // v0.1.6: 이 정산 기간의 목표 잔여/초과 금액과 최저임금 충족 여부를 한눈에 보는 요약 배지
    addSummaryBadges(sum, GoalProgress.totalGoal(data.workplaces, payFilter), r.net, PayStats.of(r, data.shifts, payFilter));
    LinearLayout sums = horizontal();
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
    sp.setMargins(0, dp(12), 0, 0);
    sum.addView(sums, sp);
    sums.addView(statCell("세전 총액", PayRules.won(r.gross) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    sums.addView(statCell("공제액", PayRules.won(r.deduction) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    sums.addView(statCell("근무", r.workedDays + "일 · " + PayRules.hoursShort(r.minutes)), new LinearLayout.LayoutParams(0, -2, 1f));
    // v0.2.3: 정규직(월급제) 근무지 요약 — 월급제 · 기본급 N원 · 월 고정 휴무 N일
    String salaryScopeNote = PayRules.salarySummary(payFilter == null || payFilter.isEmpty()
        ? data.workplaces : (filterW == null ? data.workplaces : java.util.Collections.singletonList(filterW)));
    if (!salaryScopeNote.isEmpty()) {
      TextView salaryLine = textLabel(salaryScopeNote, Views.CAPTION, R.color.op_text_secondary, true);
      salaryLine.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(-1, -2);
      sllp.setMargins(0, dp(8), 0, 0);
      sum.addView(salaryLine, sllp);
    }
    // v0.2.7: 월급제·시급제 기준(월 기본급·기본 출퇴근 시간·고정 휴무·시급)을 이 카드에서 바로 고친다.
    LinearLayout baseEditRow = horizontal();
    LinearLayout.LayoutParams belp = new LinearLayout.LayoutParams(-1, -2);
    belp.setMargins(0, dp(8), 0, 0);
    sum.addView(baseEditRow, belp);
    Button baseEditBtn = compactActionButton("기본급·기준 수정", ACTION_TONE_TONAL, this::openBasePayEditor);
    baseEditBtn.setContentDescription("근무지 기본급·근무 기준 수정");
    baseEditRow.addView(baseEditBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    // v0.2.4: 월급제 고정 휴무·특근 한 줄 배지(예: 고정 휴무 4일 · 특근 2일) + 휴가 일수.
    String offBadge = r.salaryOffBadge();
    if (!offBadge.isEmpty() || r.leaveDays > 0) {
      StringBuilder sbOff = new StringBuilder();
      if (!offBadge.isEmpty()) sbOff.append(offBadge);
      if (r.leaveDays > 0) {
        if (sbOff.length() > 0) sbOff.append(" · ");
        sbOff.append("휴가 ").append(r.leaveDays).append("일");
      }
      if (r.paidLeaveMinutes > 0 && r.paidLeavePay > 0) sbOff.append(" · 유급 ").append(PayRules.hoursShort(r.paidLeaveMinutes));
      TextView offLine = textLabel(sbOff.toString(), Views.CAPTION, R.color.op_text_secondary, true);
      offLine.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams ollp = new LinearLayout.LayoutParams(-1, -2);
      ollp.setMargins(0, dp(4), 0, 0);
      sum.addView(offLine, ollp);
    }
    if (r.absentCount > 0) Views.caption(sum, "결근 " + r.absentCount + "건 포함");
    addGoalProgress(sum, GoalProgress.totalGoal(data.workplaces, payFilter), r.net);
    addStatsSummary(sum, r, payFilter);
    if (r.minWageSpanNotice != null) Views.callout(sum, Views.Tone.INFO, "연도별 최저임금", r.minWageSpanNotice);
    for (String w : r.warnings) Views.callout(sum, Views.Tone.WARNING, "최저임금 확인", w);
    // v0.4.0: 자체 벤치마크 발굴 — 주차별 예상 급여(주급): 월~일 주차별 날짜 급여 합 + 주휴수당(WeeklyPay, 접이식)
    WeeklyPay.Summary weeklyPay = WeeklyPay.of(r, payYear, payMonth);
    if (weeklyPay.hasRecord()) {
      LinearLayout wpBody = Views.disclosure(sum, WeeklyPay.TITLE, "weekly_pay", false);
      TextView wpHead = textLabel(weeklyPay.headline(), Views.BODY, R.color.op_text, true);
      wpHead.setLineSpacing(0, 1.15f);
      wpHead.setContentDescription(weeklyPay.headline());
      wpBody.addView(wpHead);
      for (WeeklyPay.Row wrow : weeklyPay.rows) {
        TextView wline = textLabel(wrow.line(), Views.CAPTION, R.color.op_text_secondary, false);
        wline.setLineSpacing(0, 1.15f);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(4), 0, 0);
        wpBody.addView(wline, wlp);
      }
      Views.caption(wpBody, weeklyPay.note());
      Views.caption(wpBody, WeeklyPay.CAPTION);
    }
    // v0.0.7: 최근 6개월 급여·근무시간 비교와 연간 누적 미니 카드(같은 SUMMARY 구역 안)
    // v0.3.2: 주 52시간 누적 진행 바·연장 주의 배지 + 근무 겹침·짧은 휴식 점검
    buildWeekLimitCard(page, payFilter);
    addRecentMonthsCard(page, payYear, payMonth, startDay, payFilter);
    // v0.3.5: 최근 6개월 누적 요약(PeriodTotals) — 추이 카드·입금 이력과 겹치지 않게 합계 전용 섹션
    buildPeriodTotalsCard(page, payYear, payMonth, startDay, periodMode, payFilter);
    // v0.2.6: 내 예상 급여명세서(실제 입금액 비교 포함) · 휴무·유급휴가 현황
    buildExpectedPayslipCard(page, r);
    // v0.3.1: 최근 12개월 예상 vs 실제 입금액 이력(접이식 표)
    buildDepositHistoryCard(page);
    buildLeaveSummaryCard(page, r);

    // v0.0.8: 현재 정산 월 근무 기록 빠른 검색(근무지·메모·날짜) — 검색어는 회전·재생성에도 유지된다.
    // v0.3.3: 검색 카드에 빠른 필터 칩(전체/연장/특근/야간/휴무·휴가/메모) 추가.
    buildShiftSearchSection(page, range[0], range[1]);
    // v0.3.3: 자체 벤치마크 발굴 — 이 정산 기간의 월간 근무표를 텍스트로 복사·공유.
    buildScheduleShareCard(page, range[0], range[1]);

    // ---- 항목별 상세 (v0.2.4: 항목마다 계산식 한 줄 포함)
    section(page, "BREAKDOWN", "항목별 상세", "기본급·가산 수당·공제를 항목별로 나눠 계산식과 함께 보여 줍니다.");
    LinearLayout detail = Views.card(page);
    String baseSub = !r.baseFormula.isEmpty() ? r.baseFormula
        : (r.salaryBasePay > 0
            ? "월급제 월 기본급 " + PayRules.won(r.salaryBasePay) + "원" + (r.basePay > r.salaryBasePay ? " + 시급제 " + PayRules.won(r.basePay - r.salaryBasePay) + "원" : "")
            : PayRules.hoursLabel(r.minutes) + " × 시급");
    detail.addView(detailRow("기본급", baseSub, r.basePay, false));
    detail.addView(detailRow("주휴수당", !r.weeklyFormula.isEmpty() ? r.weeklyFormula
        : (r.salaryBasePay > 0 ? "월급제는 기본급에 포함 · 주 15시간 이상 · 개근 주 합계" : "주 15시간 이상 · 개근 주 합계"), r.weeklyAllowance, false));
    detail.addView(detailRow("연장근로 가산", !r.overtimeFormula.isEmpty() ? r.overtimeFormula : "5인 이상 · 1일 8시간/주 40시간 초과", r.overtimeExtra, false));
    detail.addView(detailRow("야간근로 가산", !r.nightFormula.isEmpty() ? r.nightFormula : "5인 이상 · 22:00~06:00", r.nightExtra, false));
    detail.addView(detailRow("휴일근로 가산", !r.holidayFormula.isEmpty() ? r.holidayFormula : "5인 이상 · 공휴일 1.5배(8h 초과 2배)", r.holidayExtra, false));
    // v0.2.7: 특근 수당을 별도 줄로 보여 준다.
    detail.addView(detailRow("특근수당", !r.specialWorkFormula.isEmpty() ? r.specialWorkFormula
        : (r.specialWorkDays > 0 ? "특근 " + r.specialWorkDays + "일 · 시급제는 5인 이상일 때 0.5배 가산" : "특근 없음"), r.specialWorkExtra, false));
    detail.addView(detailRow("식대·수당", !r.mealFormula.isEmpty() ? r.mealFormula + " · 비과세" : "출근일 기준 · 비과세", r.mealAllowance, false));
    if (r.fixedAllowance > 0) {
      detail.addView(detailRow("월 고정 수당", !r.fixedAllowanceFormula.isEmpty() ? r.fixedAllowanceFormula + " · 과세" : "월 고정 수당 · 과세", r.fixedAllowance, false));
    }
    if (r.fixedMealNonTax > 0) {
      detail.addView(detailRow("월 고정 식대", !r.fixedMealFormula.isEmpty() ? r.fixedMealFormula : "월 고정 식대", r.fixedMealNonTax, false));
    }
    if (r.paidLeavePay > 0) {
      detail.addView(detailRow("유급 휴가", !r.paidLeaveFormula.isEmpty() ? r.paidLeaveFormula : "연차·반차 유급", r.paidLeavePay, false));
    }
    String absDetailSub = !r.absenceFormula.isEmpty() ? r.absenceFormula
        : (r.absentCount > 0 ? "결근 " + r.absentCount + "일" : "결근 없음");
    if (Payslip.absenceCapped(r)) absDetailSub += " · 지급분까지 반영";
    detail.addView(detailRow("결근 차감", absDetailSub, -Payslip.effectiveAbsenceDeduct(r), false));
    // v0.2.4: 당월 추가 지급·차감 항목을 항목별 상세에도 한 줄씩 보여 준다.
    for (PayCalculator.AppliedAdjustment a : r.appliedAdjustments) {
      String sub = PayFormula.adjustment(a.label, a.amount, a.deduct, a.taxable)
          + (a.workplaceId == null || a.workplaceId.isEmpty() ? " · 공통" : " · " + a.workplaceName);
      detail.addView(detailRow(a.label, sub, a.deduct ? -a.amount : a.amount, false));
    }
    Views.divider(detail);
    detail.addView(detailRow("세전 합계", "", r.gross, true));
    Views.divider(detail);
    if (r.deductions.incomeTax > 0 || r.deductions.localTax > 0) {
      detail.addView(detailRow("소득세 (3%)", PayFormula.pctForResult(r, PayRules.INCOME_TAX_PCT), r.deductions.incomeTax, false));
      detail.addView(detailRow("지방소득세 (0.3%)", PayFormula.pctForResult(r, PayRules.LOCAL_TAX_PCT), r.deductions.localTax, false));
    }
    if (r.deductions.pension > 0 || r.deductions.health > 0 || r.deductions.longTermCare > 0 || r.deductions.employment > 0) {
      detail.addView(detailRow("국민연금 (4.75%)", PayFormula.pctForResult(r, PayRules.PENSION_PCT), r.deductions.pension, false));
      detail.addView(detailRow("건강보험 (3.595%)", PayFormula.pctForResult(r, PayRules.HEALTH_PCT), r.deductions.health, false));
      detail.addView(detailRow("장기요양 (건강보험료×13.14%)", PayFormula.longTermCare(r.deductions.health), r.deductions.longTermCare, false));
      detail.addView(detailRow("고용보험 (0.9%)", PayFormula.pctForResult(r, PayRules.EMPLOYMENT_PCT), r.deductions.employment, false));
    }
    if (r.deduction == 0) {
      Views.caption(detail, "이 근무지는 공제 방식이 '공제 없음'입니다. [설정] 탭에서 3.3% 또는 4대보험으로 바꿀 수 있습니다.");
    }
    detail.addView(detailRow("공제 합계", "", r.deduction, true));
    if (r.adjustDeduct > 0) {
      detail.addView(detailRow("차감 합계 (가불 등)", "공제 뒤 실수령액에서 차감", -r.adjustDeduct, false));
    }
    detail.addView(detailRow("예상 실수령액", "세전 − 공제" + (r.adjustDeduct > 0 ? " − 차감" : ""), r.net, true));
    Views.caption(detail, "공제(3.3%·4대보험)는 항목별 원 단위 버림 후 10원 미만 절사합니다. 실제 급여명세서·고지액과 10원 단위에서 다를 수 있습니다.");

    // ---- v0.2.4: 당월 추가 지급·차감(상여금·인센티브·교통비·가불·기타 차감)
    buildAdjustmentsSection(page, r);

    // ---- v0.2.4: 연봉 환산·퇴직금 간편 계산(접을 수 있는 카드)
    buildPayExtrasCard(page, r);

    // ---- 근무지별 집계
    section(page, "BY WORKPLACE", "근무지별 집계", "가게별 색 도트 · 시간 · 주휴수당 · 세전/실수령");
    LinearLayout byW = Views.card(page);
    if (r.workplaces.isEmpty()) {
      Views.body(byW, "표시할 근무지가 없습니다.");
    }
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      LinearLayout row = horizontal();
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(4), 0, dp(10));
      byW.addView(row, rlp);
      row.addView(dot(Workplace.Colors.colorOf(t.color), 12), new LinearLayout.LayoutParams(dp(12), dp(12)));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(dp(10), 0, dp(8), 0);
      row.addView(words, wlp);
      words.addView(textLabel(t.name, Views.BODY, R.color.op_text, true));
      // v0.0.7: 근무지별 주휴·5인 이상·공제 방식 한 줄 요약 배지
      Workplace bw = data.workplace(t.workplaceId);
      if (bw != null) {
        TextView badges = textLabel(bw.statusBadges(), 11, R.color.op_text_muted, true);
        badges.setLineSpacing(0, 1.12f);
        words.addView(badges);
      }
      String line = PayRules.hoursLabel(t.minutes) + " · " + t.workedDays + "일 · "
          + (t.salaryMode
              ? PayRules.salaryLabel(t.baseSalary, t.monthlyOffDays, t.fixedAllowance, t.fixedMealNonTax) + (t.weeklyAllowance > 0 ? " · 주휴 " + PayRules.won(t.weeklyAllowance) + "원" : "")
              : "시급 " + PayRules.won(t.hourlyWage) + "원 · 주휴 " + PayRules.won(t.weeklyAllowance) + "원");
      // v0.2.4: 월급제는 고정 휴무·특근 배지, 시급제는 유급 휴가를 한 줄 덧붙인다.
      if (t.salaryMode) {
        String offBadgeOne = PayRules.salaryOffBadge(t.monthlyOffDays, t.specialWorkDays, t.excessOffDays);
        if (!offBadgeOne.isEmpty()) line += " · " + offBadgeOne;
      }
      if (t.leaveDays > 0) line += " · 휴가 " + t.leaveDays + "일";
      if (t.paidLeavePay > 0) line += " · 유급휴가 " + PayRules.won(t.paidLeavePay) + "원";
      if (t.describeAdjust() != null && !t.describeAdjust().isEmpty()) line += " · " + t.describeAdjust();
      TextView l2 = textLabel(line, Views.CAPTION, R.color.op_text_secondary, false);
      l2.setLineSpacing(0, 1.15f);
      words.addView(l2);
      LinearLayout nums = new LinearLayout(this);
      nums.setOrientation(LinearLayout.VERTICAL);
      nums.setGravity(Gravity.END);
      TextView n1 = textLabel("세전 " + PayRules.won(t.gross) + "원", Views.CAPTION, R.color.op_text_secondary, false);
      n1.setGravity(Gravity.END);
      nums.addView(n1);
      TextView n2 = textLabel("실수령 " + PayRules.won(t.net) + "원", Views.BODY, R.color.op_text, true);
      n2.setGravity(Gravity.END);
      nums.addView(n2);
      row.addView(nums);
    }

    // ---- 주차별 주휴수당 표 + 주휴 누수 점검 (v0.0.5)
    section(page, "WEEKLY ALLOWANCE", "주차별 주휴수당", "월~일 한 주씩 15시간 충족·개근 여부와 주휴수당 금액, 15시간까지 부족한 시간·결근·제외 설정을 한눈에 봅니다.");
    LinearLayout weekCard = Views.card(page);
    WeeklyAudit.Summary audit = WeeklyAudit.of(r, data.workplaces);
    if (!r.weeks.isEmpty()) {
      // v0.0.6: 기간 전체 주휴수당 합계 vs 놓친 주휴·더 일하면 받을 주휴를 한 줄 배지로 보여 준다.
      TextView totals = textLabel(audit.totalsLine(), Views.CAPTION, R.color.op_text, true);
      totals.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
      tlp.setMargins(dp(2), dp(2), dp(2), dp(6));
      weekCard.addView(totals, tlp);
      Views.callout(weekCard, audit.hasLeak() ? Views.Tone.WARNING : (audit.earned > 0 ? Views.Tone.SUCCESS : Views.Tone.INFO),
          "주휴 누수 점검", audit.detail());
    }
    weekCard.addView(weekTableHeader());
    Views.divider(weekCard);
    for (int i = 0; i < r.weeks.size(); i++) {
      PayCalculator.WeekSummary w = r.weeks.get(i);
      WeeklyAudit.Week aw = i < audit.weeks.size() ? audit.weeks.get(i) : null;
      String period = w.start.getMonthValue() + "/" + w.start.getDayOfMonth() + "~" + w.end.getMonthValue() + "/" + w.end.getDayOfMonth();
      weekCard.addView(weekRow(w.index + "주차", period, PayRules.hoursShort(w.minutes), w.metMinimum, w.fullAttendance, w.allowance, false, w.anyShift,
          w.anyShift ? () -> showWeekShiftsDialog(w.index, w.start, w.end) : null));
      if (w.anyShift) {
        // v0.1.2: 주별 상세에서도 그 주의 근무를 바로 고칠 수 있게 눈에 띄는 [수정] 버튼을 둔다.
        LinearLayout editLine = new LinearLayout(this);
        editLine.setOrientation(LinearLayout.HORIZONTAL);
        editLine.setGravity(Gravity.END);
        Button weekEdit = smallButton("이 주 근무 수정", false, () -> showWeekShiftsDialog(w.index, w.start, w.end));
        weekEdit.setContentDescription(w.index + "주차 근무 수정");
        editLine.addView(weekEdit);
        LinearLayout.LayoutParams welp = new LinearLayout.LayoutParams(-1, -2);
        welp.setMargins(0, 0, 0, dp(4));
        weekCard.addView(editLine, welp);
      }
      if (w.rows.size() > 1) {
        for (PayCalculator.WeekWorkplace ww : w.rows) {
          if (!ww.hasShift) continue;
          weekCard.addView(weekRow("ㄴ " + ww.name, "", PayRules.hoursShort(ww.minutes), ww.metMinimum, ww.fullAttendance, ww.allowance, true, ww.hasShift, null));
        }
      }
      if (aw != null) {
        if (w.rows.size() > 1) {
          for (WeeklyAudit.Row row : aw.rows) {
            if (row.status == WeeklyAudit.STATUS_ELIGIBLE || row.status == WeeklyAudit.STATUS_EMPTY) continue;
            String line = row.name + ": " + row.reason + (row.hint.isEmpty() ? "" : " · " + row.hint);
            weekCard.addView(weekNote(line));
          }
        } else {
          if (!aw.reason().isEmpty()) weekCard.addView(weekNote(aw.reason()));
          if (!aw.hint().isEmpty()) weekCard.addView(weekNote(aw.hint()));
        }
      }
    }
    Views.caption(weekCard, "주휴수당 = min(주 근무시간, 40시간) ÷ 40 × 8 × 시급(원 단위 반올림). 1주 15시간 이상이고 결근이 없어야 지급됩니다(사업장 규모 무관).");
    Views.caption(weekCard, "주휴·주 40시간은 월~일 온전한 한 주 전체로 판정하고 그 주 일요일이 속한 정산 기간에 한 번만 반영합니다. 기간 밖 근무는 이 판정에만 쓰고 기본급에는 넣지 않습니다.");

  }

  /**
   * v0.2.4: 당월 추가 지급·차감 카드 — 상여금·인센티브·교통비·가불·기타 차감을 1탭 추가·수정·삭제한다.
   * TICA·하우머치·스텝노트 벤치마크.
   */
  /**
   * v0.2.6: 「내 예상 급여명세서」 카드 — 급여명세서를 받기 전 예상 금액을 지급/공제 항목으로 나눠 보여 주고,
   * 실제 입금액을 입력하면 차이(일치/덜 들어옴/더 들어옴)를 바로 보여 준다. 명세서 텍스트 복사·공유 버튼 포함.
   */
  /**
   * v0.3.2: 이번 주 40시간 / 52시간 누적 진행 카드 — 이번 주(월~일) 누적 근무시간을 52시간 막대와
   * 40시간 경계 눈금으로 보여 준다. 40시간을 넘으면 연장 주의, 48시간 이상 52시간 근접, 52시간 이상 경고 배지.
   * 같은 카드 아래에 이 정산 기간의 근무 겹침·짧은 휴식 점검(ScheduleCheck)을 함께 붙인다.
   */
  private void buildWeekLimitCard(LinearLayout page, String filter) {
    WeeklyLimit.WeekProgress wp = WeeklyLimit.of(data.shifts, data.workplaces, LocalDate.now(), filter);
    section(page, "WEEKLY 40H · 52H", "이번 주 근무시간 · 52시간 진행",
        "이번 주(월~일) 누적 근무시간입니다. 자정을 넘긴 근무는 날짜별로 나눠 이번 주에 들어가는 시간만 세고, 40시간을 넘으면 연장 주의·52시간(연장 12시간 한도)에 가까우면 경고 배지를 보여 줍니다.");
    LinearLayout card = Views.card(page);
    LocalDate today = LocalDate.now();
    TextView rangeT = textLabel("이번 주 " + wp.rangeLabel() + " · 오늘 " + today.getMonthValue() + "/" + today.getDayOfMonth() + " (" + WEEKDAY_KO[today.getDayOfWeek().getValue() % 7] + ")",
        Views.CAPTION, R.color.op_text_secondary, true);
    card.addView(rangeT);
    TextView head = textLabel(wp.headline(), Views.BODY, R.color.op_text, true);
    head.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(0, dp(4), 0, 0);
    head.setContentDescription(wp.accessibilityLabel());
    card.addView(head, hlp);

    // 막대: 왼쪽 77%(0~40h) + 오른쪽 23%(40~52h) 두 칸 — 단색 배경에 칸마다 진행률만큼 단색 채움.
    int p1 = 0, p2 = 0;
    if (wp.minutes > 0) {
      p1 = (int) Math.max(0L, Math.min(100L, Math.round(wp.minutes * 100.0 / WeeklyLimit.LIMIT_40)));
      if (wp.minutes > WeeklyLimit.LIMIT_40) {
        p2 = (int) Math.max(0L, Math.min(100L, Math.round((wp.minutes - WeeklyLimit.LIMIT_40) * 100.0 / (WeeklyLimit.LIMIT_52 - WeeklyLimit.LIMIT_40))));
      }
    }
    int fill1Color = wp.minutes > WeeklyLimit.LIMIT_40 ? R.color.op_warning : R.color.op_primary;
    int fill2Color = wp.level >= WeeklyLimit.LEVEL_OVER52 ? R.color.op_danger : (wp.level >= WeeklyLimit.LEVEL_NEAR52 ? R.color.op_warning : R.color.op_warning);
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 999));
    bar.setClipToOutline(true);
    bar.setContentDescription(wp.accessibilityLabel());
    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(12));
    blp.setMargins(0, dp(10), 0, 0);
    card.addView(bar, blp);
    bar.addView(weekBarSegment(p1, fill1Color), new LinearLayout.LayoutParams(0, -1, WeeklyLimit.WeekProgress.percent40Mark()));
    bar.addView(weekBarSegment(p2, fill2Color), new LinearLayout.LayoutParams(0, -1, 100 - WeeklyLimit.WeekProgress.percent40Mark()));

    LinearLayout scale = horizontal();
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
    slp.setMargins(0, dp(4), 0, 0);
    card.addView(scale, slp);
    TextView s40 = textLabel("40시간", 11, R.color.op_text_secondary, true);
    s40.setGravity(Gravity.END);
    TextView s52 = textLabel("52시간", 11, R.color.op_text_secondary, true);
    s52.setGravity(Gravity.END);
    scale.addView(s40, new LinearLayout.LayoutParams(0, -2, WeeklyLimit.WeekProgress.percent40Mark()));
    scale.addView(s52, new LinearLayout.LayoutParams(0, -2, 100 - WeeklyLimit.WeekProgress.percent40Mark()));

    LinearLayout badgeRow = horizontal();
    badgeRow.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(-1, -2);
    brlp.setMargins(0, dp(8), 0, 0);
    card.addView(badgeRow, brlp);
    TextView barLbl = textLabel(wp.barLabel() + (wp.workedDays > 0 ? " · " + wp.workedDays + "일" : ""), Views.CAPTION, R.color.op_text_secondary, true);
    badgeRow.addView(barLbl, new LinearLayout.LayoutParams(0, -2, 1f));
    if (!wp.badge().isEmpty()) {
      int fg = wp.level >= WeeklyLimit.LEVEL_NEAR52 ? R.color.op_danger : R.color.op_warning;
      int bg = wp.level >= WeeklyLimit.LEVEL_NEAR52 ? R.color.op_danger_container : R.color.op_warning_container;
      TextView badge = tag(wp.badge(), fg, bg);
      badge.setContentDescription(wp.badge());
      badgeRow.addView(badge);
    }
    Views.caption(card, "근로기준법 제53조: 1주 40시간에 최대 12시간(주 52시간)까지 연장근로. 위 막대는 52시간을 100%로 보고 40시간 지점을 나눠 표시합니다.");

    // ---- v0.3.2 자체 발굴: 이 정산 기간의 근무 겹침 · 짧은 휴식 점검
    Workplace fw = filter == null || filter.isEmpty() ? null : data.workplace(filter);
    LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, payStartDayFor(fw), payPeriodModeFor(fw));
    ScheduleCheck.Report check = ScheduleCheck.of(data, range[0], range[1], filter);
    Views.divider(card);
    TextView checkHead = textLabel("근무 겹침 · 짧은 휴식 점검 (" + PayPeriod.compactRange(range[0], range[1]) + ")", Views.LABEL, R.color.op_text_secondary, true);
    card.addView(checkHead);
    if (check.clean()) {
      TextView okLine = textLabel(check.headline(), Views.CAPTION, R.color.op_text_secondary, false);
      okLine.setLineSpacing(0, 1.15f);
      card.addView(okLine);
    } else {
      StringBuilder body = new StringBuilder();
      int shown = 0;
      for (ScheduleCheck.Issue issue : check.issues) {
        if (shown >= 3) break;
        if (body.length() > 0) body.append('\n');
        body.append("• ").append(issue.summary());
        shown++;
      }
      if (check.issues.size() > shown) body.append("\n• 외 ").append(check.issues.size() - shown).append("건");
      Views.callout(card, Views.Tone.WARNING, "근무 점검 — " + check.headline(), body.toString());
    }
    Views.caption(card, "겹침: 앞 근무가 끝나기 전에 다음 근무가 시작. 짧은 휴식: 근무 사이 휴식이 11시간 미만. 결근·휴가는 점검에서 제외합니다.");
  }

  /** v0.3.2: 주 52시간 막대의 한 칸 — 트랙 위에 percent(0~100)만큼 단색으로 채운다. */
  private View weekBarSegment(int percent, int colorRes) {
    LinearLayout seg = new LinearLayout(this);
    seg.setOrientation(LinearLayout.HORIZONTAL);
    int p = Math.max(0, Math.min(100, percent));
    if (p > 0) {
      View fill = new View(this);
      fill.setBackgroundColor(ink(colorRes));
      seg.addView(fill, new LinearLayout.LayoutParams(0, -1, p));
    }
    if (p < 100) seg.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 100 - p));
    return seg;
  }

  private void buildExpectedPayslipCard(LinearLayout page, final PayCalculator.Result r) {
    section(page, "PAYSLIP", "내 예상 급여명세서", Payslip.CAPTION);
    LinearLayout card = Views.card(page);

    // v0.3.2: 명세서 맨 위에 지금 적용 중인 정산 기간을 또렷하게 — 예: "정산 기간 11/16 ~ 12/15 · 전월 16일~당월 15일"
    Workplace periodW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    TextView periodHead = textLabel("정산 기간 " + PayPeriod.compactRange(r.from, r.toExclusive) + " · " + PayPeriod.describe(payStartDayFor(periodW), payPeriodModeFor(periodW)),
        Views.BODY, R.color.op_text, true);
    periodHead.setLineSpacing(0, 1.15f);
    periodHead.setContentDescription("정산 기간 " + PayPeriod.compactRange(r.from, r.toExclusive));
    card.addView(periodHead);
    LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(-1, -2);
    phlp.setMargins(0, dp(2), 0, dp(2));
    card.addView(textLabel("이 기간에 일한 근무로 " + payYear + "년 " + payMonth + "월 예상 급여를 계산합니다.", Views.CAPTION, R.color.op_text_secondary, false), phlp);

    // v0.2.7: 예상 급여명세서 카드에서도 월 기본급·기준을 바로 고칠 수 있게 맨 위에 버튼을 둔다.
    LinearLayout baseEditRow = horizontal();
    LinearLayout.LayoutParams belp = new LinearLayout.LayoutParams(-1, -2);
    belp.setMargins(0, 0, 0, dp(8));
    card.addView(baseEditRow, belp);
    Button baseEditBtn = compactActionButton("기본급·기준 수정", ACTION_TONE_PRIMARY, this::openBasePayEditor);
    baseEditBtn.setContentDescription("근무지 기본급·근무 기준 수정");
    baseEditRow.addView(baseEditBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    card.addView(textLabel("지급 내역", Views.LABEL, R.color.op_text_secondary, true));
    String baseSub = !r.baseFormula.isEmpty() ? r.baseFormula
        : (r.salaryBasePay > 0
            ? "월급제 월 기본급 " + PayRules.won(r.salaryBasePay) + "원" + (r.basePay > r.salaryBasePay ? " + 시급제 " + PayRules.won(r.basePay - r.salaryBasePay) + "원" : "")
            : PayRules.hoursLabel(r.minutes) + " × 시급");
    card.addView(detailRow("기본급", baseSub, r.basePay, false));
    if (r.fixedAllowance > 0) {
      card.addView(detailRow("고정수당", !r.fixedAllowanceFormula.isEmpty() ? r.fixedAllowanceFormula : "월 고정 수당", r.fixedAllowance, false));
    }
    if (r.fixedMealNonTax > 0) {
      card.addView(detailRow("비과세 식대", !r.fixedMealFormula.isEmpty() ? r.fixedMealFormula : "월 고정 식대", r.fixedMealNonTax, false));
    }
    card.addView(detailRow("연장수당 (1.5배)", !r.overtimeFormula.isEmpty() ? r.overtimeFormula
        : (r.overtimeMinutes > 0 ? "연장 " + PayRules.hoursLabel(r.overtimeMinutes) : "연장 없음"), r.overtimeExtra, false));
    card.addView(detailRow("야간수당 (0.5배)", !r.nightFormula.isEmpty() ? r.nightFormula
        : (r.nightMinutes > 0 ? "야간 " + PayRules.hoursLabel(r.nightMinutes) : "야간 없음"), r.nightExtra, false));
    String specialSub = !r.specialWorkFormula.isEmpty() ? r.specialWorkFormula
        : (r.specialWorkDays > 0 ? "특근 " + r.specialWorkDays + "일 · 시급제는 5인 이상일 때 0.5배 가산" : "특근 없음");
    card.addView(detailRow("특근수당", specialSub, r.specialWorkExtra, false));
    String holidaySub = !r.holidayFormula.isEmpty() ? r.holidayFormula : (r.holidayExtra > 0 ? "공휴일 근무" : "공휴일 근무 없음");
    card.addView(detailRow("휴일수당", holidaySub, r.holidayExtra, false));
    if (r.weeklyAllowance > 0) {
      card.addView(detailRow("주휴수당", !r.weeklyFormula.isEmpty() ? r.weeklyFormula : "주휴수당", r.weeklyAllowance, false));
    }
    if (r.mealAllowance > 0) {
      card.addView(detailRow("식대·수당", !r.mealFormula.isEmpty() ? r.mealFormula + " · 비과세" : "출근일 기준 · 비과세", r.mealAllowance, false));
    }
    if (r.paidLeavePay > 0) {
      card.addView(detailRow("유급 휴가", !r.paidLeaveFormula.isEmpty() ? r.paidLeaveFormula : "연차·반차 유급", r.paidLeavePay, false));
    }
    long adjustAdd = r.adjustAddTaxable + r.adjustAddNonTax;
    card.addView(detailRow("추가 지급", r.appliedAdjustments.isEmpty() ? "추가 지급 없음" : "당월 추가 지급 항목", adjustAdd, false));
    // v0.3.4: 결근 차감은 계산 결과에서 이미 세전 안에 빠져 있다 — 지급 내역 맨 끝에 음수 줄로 두어
    // 지급 줄 합 − 결근 차감 = 총지급(세전), 지급 합 − 공제 합 = 실수령액이 화면에서도 1원까지 맞는다.
    // v0.3.5: 세전이 0으로 잘리는 달에는 지급분까지만 차감해 보여 주어 합이 계속 맞는다.
    String absSub = !r.absenceFormula.isEmpty() ? r.absenceFormula : "결근 차감 없음";
    if (Payslip.absenceCapped(r)) absSub += " · 지급분까지 반영";
    card.addView(detailRow("무급휴가·결근 차감", absSub, -Payslip.effectiveAbsenceDeduct(r), false));
    Views.divider(card);
    card.addView(detailRow("총지급 (세전)", "", r.gross, true));

    card.addView(textLabel("공제 내역", Views.LABEL, R.color.op_text_secondary, true));
    long tax = r.deductions.incomeTax + r.deductions.localTax;
    long ins = r.deductions.pension + r.deductions.health + r.deductions.longTermCare + r.deductions.employment;
    card.addView(detailRow("세금 예상 (3.3% 등)", tax > 0 ? "과세 대상 × 요율" : "공제 없음", tax, false));
    card.addView(detailRow("4대보험 예상", ins > 0 ? "국민연금·건강·장기요양·고용" : "공제 없음", ins, false));
    card.addView(detailRow("추가 차감", r.adjustDeduct > 0 ? "가불 등 차감" : "추가 차감 없음", -r.adjustDeduct, false));
    card.addView(detailRow("총공제", "", r.deduction + r.adjustDeduct, true));
    Views.divider(card);
    card.addView(detailRow("예상 실수령액 (총지급 − 총공제)", "", r.net, true));
    // v0.3.5: 자체 벤치마크 발굴 — 공제 방식별 실수령 비교(3.3% · 4대보험 · 공제 없음, 접이식)
    buildTaxCompareSection(card, r);

    // 명세서 텍스트 복사·공유 (기존 복사·공유 도우미 재사용) — v0.3.9: 실제 입금 비교 절 포함
    LinearLayout exportRow = Views.actions(card);
    Views.button(exportRow, "명세서 텍스트 복사", () -> {
      boolean copied = copyToClipboard(Payslip.text(payYear, payMonth, r, depositSummaryFor(r)), "PayCal 예상 급여명세서");
      toastCopied(copied, "예상 급여명세서를 복사했습니다");
    });
    Views.button(exportRow, "명세서 공유", () -> shareText("PayCal 예상 급여명세서",
        Payslip.text(payYear, payMonth, r, depositSummaryFor(r))));
    // v0.3.1: 명세서 이미지(PNG) 공유·저장 — 권한 추가 없이 앱 전용 캐시 + PayslipProvider 임시 읽기 권한 / SAF
    LinearLayout imageRow = Views.actions(card);
    Views.button(imageRow, "명세서 이미지 공유", this::sharePayslipImage);
    Views.button(imageRow, "이미지로 저장", this::savePayslipImageToSaf);
    Views.caption(card, "이미지는 흰 바탕 단색 예상 명세서이고, 공유·저장할 때만 만들어 집니다. 저장은 시스템 파일 선택 창(SAF)으로 하므로 저장소 권한이 필요 없습니다.");

    // ---- v0.3.9: 실제 입금 대조 — 미입력 / 입금 없음 확인(0원) / 근무지·정산 기간별 분할 입금(입금일+금액 여러 건)
    Views.divider(card);
    card.addView(textLabel("실제 입금액 비교", Views.LABEL, R.color.op_text_secondary, true));
    final String monthKey = PayAdjustment.monthKey(payYear, payMonth);
    final String depositScope = payFilter == null ? "" : payFilter;
    final int depositStartDay = payStartDayFor(periodW);
    final String depositPeriodMode = payPeriodModeFor(periodW);
    final DepositLedger.Summary depSummary = DepositLedger.summarize(data.deposits, monthKey, r.net,
        depositScope, depositStartDay, depositPeriodMode);
    TextView depScopeLine = textLabel("범위: " + DepositLedger.scopeLabel(depositScope, data.workplaces)
        + " · 정산 기간 " + PayPeriod.compactRange(r.from, r.toExclusive)
        + " · 다른 근무지·다른 정산 기간 기록과 섞이지 않습니다.", Views.CAPTION, R.color.op_text_muted, false);
    depScopeLine.setLineSpacing(0, 1.15f);
    card.addView(depScopeLine);
    final TextView deltaLine = textLabel(depSummary.deltaLabel(), Views.BODY, R.color.op_text_secondary, true);
    deltaLine.setLineSpacing(0, 1.15f);
    deltaLine.setContentDescription(depSummary.contentLabel());
    int depToneColor = depSummary.tone == 1 ? R.color.op_success : (depSummary.tone == 2 ? R.color.op_danger
        : (depSummary.tone == 3 ? R.color.op_primary : R.color.op_text_secondary));
    deltaLine.setTextColor(ink(depToneColor));
    LinearLayout.LayoutParams dllp = new LinearLayout.LayoutParams(-1, -2);
    dllp.setMargins(dp(2), dp(8), 0, 0);
    card.addView(deltaLine, dllp);

    // 저장된 입금 기록 목록 — 입금일 + 금액(분할 입금 여러 건), 건별 [삭제]
    for (int i = 0; i < depSummary.records.size(); i++) {
      final Payslip.ActualDeposit rec = depSummary.records.get(i);
      LinearLayout recRow = horizontal();
      recRow.setGravity(Gravity.CENTER_VERTICAL);
      TextView recText = textLabel((i + 1) + ". " + rec.recordLabel(), Views.BODY, R.color.op_text, false);
      recText.setLineSpacing(0, 1.15f);
      recText.setContentDescription("입금 기록 " + rec.recordLabel());
      recRow.addView(recText, new LinearLayout.LayoutParams(0, -2, 1f));
      Button del = smallButton("삭제", false, () -> {
        DepositLedger.removeRecord(data, rec);
        DepositLedger.Summary after = DepositLedger.summarize(data.deposits, monthKey, r.net,
            depositScope, depositStartDay, depositPeriodMode);
        toast("입금 기록을 지웠습니다 — " + after.deltaLabel());
        saveData();
        render();
      });
      del.setContentDescription(rec.recordLabel() + " 삭제");
      recRow.addView(del);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(6), 0, 0);
      card.addView(recRow, rlp);
    }
    if (depSummary.confirmedAbsent()) {
      Views.caption(card, "이번 정산 월·범위에 입금이 없다고 확인했습니다. 실제로 들어오면 [입금 기록 추가]로 바꾸세요.");
    } else if (depSummary.status == DepositLedger.STATUS_UNENTERED && depSummary.legacyFallback
        && DepositLedger.hasLegacyZero(data.deposits, monthKey)) {
      Views.caption(card, "예전 버전에서 저장된 0원 기록은 아직 확인 전이라 미입력으로 표시합니다. [입금 없음 확인 (0원)]을 눌러야 입금 없음으로 기록됩니다.");
    }

    // 입금일 + 금액 추가 — 날짜는 기존 달력 피커(datePickerField)를 그대로 쓴다.
    final Button depDateField = datePickerField(LocalDate.now().toString());
    depDateField.setContentDescription("입금일 선택");
    card.addView(depDateField, new LinearLayout.LayoutParams(-1, -2));
    final EditText depositEdit = field("입금 금액 (원)", "", InputType.TYPE_CLASS_NUMBER);
    depositEdit.setContentDescription("입금 금액 (원)");
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
    dlp.setMargins(0, dp(4), 0, 0);
    card.addView(depositEdit, dlp);
    // v0.4.6: 상한 초과·음수·비숫자 입금 금액은 인라인 오류 + 토스트로 알리고 기록을 막는다.
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(card, depositEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck depositCheck = attachMoneyCheck(card, depositEdit, 1L, PayStore.MAX_ADJUSTMENT_AMOUNT, "입금 금액", false);
    LinearLayout depositRow = Views.actions(card);
    Views.primaryButton(depositRow, "입금 기록 추가", () -> {
      if (!requireMoney(depositCheck)) return;
      long amt = depositCheck.value();
      if (amt <= 0L) {
        toast("입금 금액을 입력해 주세요");
        return;
      }
      DepositLedger.addRecord(data, monthKey, pickerDateValue(depDateField), amt, depositScope,
          depositStartDay, depositPeriodMode);
      DepositLedger.Summary after = DepositLedger.summarize(data.deposits, monthKey, r.net,
          depositScope, depositStartDay, depositPeriodMode);
      toast("입금 기록을 추가했습니다 — " + after.deltaLabel());
      saveData();
      render();
    });
    if (depSummary.confirmedAbsent()) {
      Views.button(depositRow, "입금 없음 확인 취소", () -> {
        DepositLedger.clearScope(data, monthKey, depositScope, depositStartDay, depositPeriodMode);
        toast("입금 없음 확인을 취소했습니다");
        saveData();
        render();
      });
    } else {
      Views.button(depositRow, "입금 없음 확인 (0원)", () -> {
        DepositLedger.confirmNone(data, monthKey, pickerDateValue(depDateField), depositScope,
            depositStartDay, depositPeriodMode);
        DepositLedger.Summary after = DepositLedger.summarize(data.deposits, monthKey, r.net,
            depositScope, depositStartDay, depositPeriodMode);
        toast("입금 없음(0원)으로 확인했습니다 — " + after.deltaLabel());
        saveData();
        render();
      });
    }
    Views.caption(card, "입금은 정산 기간 합계로 대조합니다. 나눠 들어오면 입금일과 금액을 여러 건 추가하세요. 다른 근무지·다른 정산 기간 기록은 합치지 않습니다.");

    // v0.3.5: 입금 차액 확인용 정중한 급여 문의 초안(DepositInquiry) — 3상태 중 차액이 있을 때만 보인다.
    final LinearLayout inquiryBox = new LinearLayout(this);
    inquiryBox.setOrientation(LinearLayout.VERTICAL);
    inquiryBox.setVisibility(View.GONE);
    // v0.3.7: 날짜별 근거(연장·야간·특근·공휴일이 있는 날) — 칩 토글로 기본 OFF, 켜면 문의 문구에 최대 5건을 덧붙인다.
    final java.util.List<DepositInquiry.Evidence> inquiryEvidence = DepositInquiry.evidence(r);
    final boolean[] includeEvidence = {false};
    final TextView inquiryPreview = textLabel("", Views.CAPTION, R.color.op_text_secondary, false);
    inquiryPreview.setLineSpacing(0, 1.15f);
    inquiryBox.addView(inquiryPreview);
    if (!inquiryEvidence.isEmpty()) {
      final TextView evidenceChip = choiceChip(DepositInquiry.EVIDENCE_TOGGLE_LABEL, false, () -> {});
      evidenceChip.setContentDescription("날짜별 근거 포함 꺼짐");
      evidenceChip.setOnClickListener(v -> {
        includeEvidence[0] = !includeEvidence[0];
        styleChoiceChip(evidenceChip, includeEvidence[0]);
        evidenceChip.setContentDescription("날짜별 근거 포함 " + (includeEvidence[0] ? "켜짐" : "꺼짐"));
        if (DepositInquiry.needed(depSummary)) {
          String updated = DepositInquiry.draft(payYear, payMonth, r, depSummary, true, includeEvidence[0]);
          inquiryPreview.setText(updated);
          inquiryPreview.setContentDescription(updated);
        }
      });
      LinearLayout evRow = chipRow();
      evRow.addView(evidenceChip);
      LinearLayout.LayoutParams evLp = new LinearLayout.LayoutParams(-1, -2);
      evLp.setMargins(0, dp(6), 0, 0);
      inquiryBox.addView(scrollRow(evRow), evLp);
      TextView evSummary = textLabel(DepositInquiry.evidenceLine(inquiryEvidence), Views.CAPTION, R.color.op_text_muted, false);
      evSummary.setLineSpacing(0, 1.15f);
      inquiryBox.addView(evSummary);
      Views.caption(inquiryBox, DepositInquiry.EVIDENCE_HINT);
    }
    Button inquiryCopy = compactActionButton("문의 문구 복사", ACTION_TONE_PRIMARY, () -> {
      String draft = DepositInquiry.draft(payYear, payMonth, r, depSummary, true, includeEvidence[0]);
      if (draft.isEmpty()) {
        toast("차액이 있을 때만 문의 문구를 만들 수 있습니다");
        return;
      }
      boolean copied = copyToClipboard(draft, DepositInquiry.title(payYear, payMonth));
      toastCopied(copied, "급여 확인 문의 문구를 복사했습니다");
    });
    inquiryCopy.setContentDescription("급여 확인 문의 문구 복사");
    Button inquiryShare = compactActionButton("문의 문구 공유", ACTION_TONE_TONAL, () -> {
      String draft = DepositInquiry.draft(payYear, payMonth, r, depSummary, true, includeEvidence[0]);
      if (draft.isEmpty()) {
        toast("차액이 있을 때만 문의 문구를 만들 수 있습니다");
        return;
      }
      shareText(DepositInquiry.title(payYear, payMonth), draft);
    });
    inquiryShare.setContentDescription("급여 확인 문의 문구 공유");
    LinearLayout.LayoutParams ibbtnlp = new LinearLayout.LayoutParams(-1, -2);
    ibbtnlp.setMargins(0, dp(8), 0, 0);
    inquiryBox.addView(actionPair(inquiryCopy, inquiryShare), ibbtnlp);
    Views.caption(inquiryBox, DepositInquiry.CARD_CAPTION);
    LinearLayout.LayoutParams iboxlp = new LinearLayout.LayoutParams(-1, -2);
    iboxlp.setMargins(0, dp(6), 0, dp(2));
    card.addView(inquiryBox, iboxlp);
    // v0.3.9: 차액이 있을 때만 정중한 문의 문구 미리보기·[문의 문구 복사]·[문의 문구 공유]를 보여 준다.
    boolean needInquiry = DepositInquiry.needed(depSummary);
    inquiryBox.setVisibility(needInquiry ? View.VISIBLE : View.GONE);
    if (needInquiry) {
      String draft = DepositInquiry.draft(payYear, payMonth, r, depSummary, true, includeEvidence[0]);
      inquiryPreview.setText(draft);
      inquiryPreview.setContentDescription(draft);
    }
  }

  /** v0.3.9: 지금 보고 있는 정산 월·근무지 필터·정산 기간의 입금 대조 요약(화면·문의·이미지·내보내기가 같은 값을 쓴다). */
  private DepositLedger.Summary depositSummaryFor(PayCalculator.Result r) {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    String mode = payPeriodModeFor(filterW);
    return DepositLedger.summarize(data.deposits, PayAdjustment.monthKey(payYear, payMonth),
        r == null ? 0L : r.net, payFilter == null ? "" : payFilter, startDay, mode);
  }

  // ================================================================ v0.3.1 payslip PNG · deposit history

  /**
   * v0.3.5: 자체 벤치마크 발굴 — 공제 방식별 실수령 비교(3.3% · 4대보험 · 공제 없음, TaxCompare).
   * 접이식(기본 닫힘)이라 평소에는 한 줄만 차지하고, 펼치면 같은 과세 대상 금액을 세 방식으로 계산한 결과와
   * 차이를 보여 준다.
   */
  private void buildTaxCompareSection(LinearLayout parent, PayCalculator.Result r) {
    final TaxCompare.Comparison c = TaxCompare.of(r, extrasTaxMode());
    if (c == null) return;
    LinearLayout body = Views.disclosure(parent, "공제 방식별 실수령 비교 (3.3% · 4대보험 · 공제 없음)", "tax_compare", false);
    TextView head = textLabel("과세 대상 " + PayRules.won(c.taxable) + "원 · 비과세 " + PayRules.won(c.nonTaxable) + "원 제외"
        + (c.adjustDeduct > 0 ? " · 추가 차감 " + PayRules.won(c.adjustDeduct) + "원 반영" : ""),
        Views.CAPTION, R.color.op_text_secondary, false);
    head.setLineSpacing(0, 1.15f);
    body.addView(head);
    for (TaxCompare.Option o : c.options) {
      TextView line = textLabel(o.line(), Views.BODY, o.current ? R.color.op_text : R.color.op_text_secondary, o.current);
      line.setLineSpacing(0, 1.15f);
      line.setContentDescription(o.accessibilityLabel());
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(4), 0, 0);
      body.addView(line, lp);
    }
    TextView diff = textLabel(c.differenceLine(), Views.CAPTION, R.color.op_primary, true);
    diff.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
    dlp.setMargins(0, dp(8), 0, 0);
    body.addView(diff, dlp);
    Views.caption(body, c.currentLine() + " · " + TaxCompare.NOTE);
  }

  /** v0.3.1: 명세서 이미지에 적을 근무지 범위("전체 근무지" / 근무지 이름). */
  private String payslipScopeLabel() {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    return filterW == null ? "전체 근무지" : filterW.name;
  }

  /** v0.3.1: 지금 보고 있는 정산 월의 예상 급여명세서 PNG 바이트(실패하면 null). 저장·공유에만 만들고 평소에는 안 만든다. */
  private byte[] renderPayslipPng() {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, startDay, payPeriodModeFor(filterW));
    PayCalculator.Result r = calcRange(range[0], range[1], payFilter, payYear, payMonth);
    // v0.3.9: 화면·문의와 같은 입금 대조 요약(미입력 / 입금 없음 확인(0원) / 근무지·정산 기간별 분할 입금 합계)
    DepositLedger.Summary depSummary = DepositLedger.summarize(data.deposits,
        PayAdjustment.monthKey(payYear, payMonth), r.net, payFilter == null ? "" : payFilter,
        startDay, payPeriodModeFor(filterW));
    return PayslipRenderer.renderPng(payYear, payMonth, r, depSummary, PayCycle.rangeLabel(range[0], range[1]), payslipScopeLabel());
  }

  /**
   * v0.3.1: 명세서 이미지를 앱 전용 캐시(cache/payslips)에 쓰고 공유 시트로 넘긴다 — 저장소 권한 없이
   * PayslipProvider가 임시 읽기 권한(FLAG_GRANT_READ_URI_PERMISSION)으로 이 파일 하나만 넘긴다.
   */
  private void sharePayslipImage() {
    if (!alive()) return;
    final String fileName = PayslipImage.fileName(payYear, payMonth);
    byte[] png = renderPayslipPng();
    if (fileName.isEmpty() || png == null) {
      toast("명세서 이미지를 만들지 못했습니다");
      return;
    }
    File f = PayslipRenderer.writeCache(this, png, fileName);
    if (f == null) {
      toast("명세서 이미지를 준비하지 못했습니다");
      return;
    }
    // 지난 달 공유용 이미지·중간 조각은 지우고 지금 파일만 남긴다.
    PayslipRenderer.cleanupStale(this, fileName);
    Uri uri = PayslipProvider.uriFor(fileName);
    Intent send = new Intent(Intent.ACTION_SEND);
    send.setType(PayslipProvider.MIME_PNG);
    send.putExtra(Intent.EXTRA_STREAM, uri);
    send.putExtra(Intent.EXTRA_SUBJECT, "PayCal 예상 급여명세서 " + payYear + "년 " + payMonth + "월");
    send.setClipData(ClipData.newUri(getContentResolver(), "PayCal 예상 급여명세서", uri));
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      startActivity(Intent.createChooser(send, "명세서 이미지 공유"));
    } catch (ActivityNotFoundException e) {
      toast("공유 화면을 열 수 없습니다");
    }
  }

  /** v0.3.1: 명세서 이미지를 SAF(ACTION_CREATE_DOCUMENT)로 저장한다 — 저장소 권한이 필요 없다. */
  private void savePayslipImageToSaf() {
    if (!alive()) return;
    final String fileName = PayslipImage.fileName(payYear, payMonth);
    byte[] png = renderPayslipPng();
    if (fileName.isEmpty() || png == null) {
      toast("명세서 이미지를 만들지 못했습니다");
      return;
    }
    if (!stagePendingPayslip(png)) {
      toast("명세서 이미지를 준비하지 못했습니다");
      return;
    }
    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType(PayslipProvider.MIME_PNG);
    i.putExtra(Intent.EXTRA_TITLE, fileName);
    try {
      startActivityForResult(i, REQ_PAYSLIP_SAVE);
    } catch (ActivityNotFoundException e) {
      clearPendingExport();
      toast("파일 저장 화면을 열 수 없습니다");
    }
  }

  /** v0.3.1: SAF 저장 창이 열린 동안 PNG 바이트를 캐시 파일에 둠(재생성에도 잃지 않게). */
  private boolean stagePendingPayslip(byte[] png) {
    pendingExportKind = "png";
    pendingCsvText = null;
    pendingJsonText = null;
    //noinspection ResultOfMethodCallIgnored
    new File(getCacheDir(), PENDING_EXPORT_FILE).delete();
    File f = new File(getCacheDir(), PENDING_PAYSLIP_FILE);
    if (AppUpdater.isSymlink(f)) {
      //noinspection ResultOfMethodCallIgnored
      f.delete();
    }
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(png);
      out.flush();
      out.getFD().sync();
      return true;
    } catch (Exception e) {
      //noinspection ResultOfMethodCallIgnored
      f.delete();
      pendingExportKind = null;
      return false;
    }
  }

  /** v0.3.1: SAF 대기 PNG 바이트를 읽는다. 심볼릭 링크는 따르지 않고 32MB를 넘으면 버린다. */
  private byte[] readPendingPayslip() {
    File f = new File(getCacheDir(), PENDING_PAYSLIP_FILE);
    if (AppUpdater.isSymlink(f) || !f.isFile()) return null;
    final long max = 32L * 1024L * 1024L;
    try (InputStream in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
      java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      int zeroReads = 0;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          if (++zeroReads > 64) return null;
          continue;
        }
        zeroReads = 0;
        if (bos.size() + (long) n > max) return null;
        bos.write(buf, 0, n);
      }
      return bos.size() == 0 ? null : bos.toByteArray();
    } catch (Exception e) {
      return null;
    }
  }

  /** v0.3.1: SAF 저장 결과 — 대기 PNG 바이트를 고른 파일에 쓰고 요약을 남긴다. */
  private void finishPendingPayslipExport(int resultCode, Intent result) {
    if (resultCode != RESULT_OK || result == null || result.getData() == null) {
      clearPendingExport();
      return;
    }
    byte[] png = readPendingPayslip();
    if (png == null) {
      clearPendingExport();
      if (alive()) toast("저장할 이미지를 찾지 못했습니다. 다시 [이미지로 저장]을 눌러 주세요");
      return;
    }
    writePayslipToUri(result.getData(), png);
    clearPendingExport();
    if (exportNotice != null && alive()) render();
  }

  /** v0.3.1: PNG 바이트를 SAF Uri에 쓴다. 성공하면 요약을 토스트·안내로 남긴다. */
  private void writePayslipToUri(Uri uri, byte[] png) {
    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
      if (os == null) throw new java.io.IOException("출력 스트림을 열 수 없습니다");
      os.write(png);
      os.flush();
      if (os instanceof java.io.FileOutputStream) {
        try {
          ((java.io.FileOutputStream) os).getFD().sync();
        } catch (Exception ignored) {
        }
      }
      String summary = exportSavedSummary("png", png.length);
      exportNotice = summary;
      toast(summary);
    } catch (Exception e) {
      exportNotice = null;
      toast("저장 실패: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
      if (alive()) render();
    }
  }

  /**
   * v0.3.1: 「월별 예상 vs 실제 입금 이력」 카드 — 저장된 실제 입금액과 최근 12개월 예상 실수령액을 표로
   * 비교한다. 요약·합계는 늘 보이고 표는 접이식(Views.disclosure)이며, 줄을 누르면 그 정산 월로 이동한다.
   */
  private void buildDepositHistoryCard(LinearLayout page) {
    section(page, "DEPOSIT HISTORY", "월별 예상 vs 실제 입금 이력",
        "저장해 둔 실제 입금액과 그 달의 예상 실수령액을 최근 12개월 표로 비교합니다. 줄을 누르면 그 정산 월로 이동합니다.");
    LinearLayout card = Views.card(page);
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    String periodMode = payPeriodModeFor(filterW);
    // v0.3.1: 실제 입금액은 data.deposits(백업 JSON·변경 지문·복원 검증과 같은 목록)만 읽는다.
    // v0.3.2: 전월 16일~당월 15일 프리셋이면 그 기간(전월 16일~당월 15일)으로 계산한다.
    final DepositHistory.History h = PayPeriod.isPrev16(periodMode)
        ? DepositHistory.of(data.workplaces, data.shifts, data.adjustments,
            data.deposits, startDay, periodMode, payFilter, payYear, payMonth, DepositHistory.DEFAULT_MONTHS)
        : DepositHistory.of(data.workplaces, data.shifts, data.adjustments,
        data.deposits, startDay, payFilter, payYear, payMonth, DepositHistory.DEFAULT_MONTHS);
    // v0.3.2: 입금 이력 상단에도 지금 적용 중인 정산 기간을 또렷하게 보여 준다.
    TextView periodHead = textLabel(h.periodLine(), Views.BODY, R.color.op_text, true);
    periodHead.setLineSpacing(0, 1.15f);
    periodHead.setContentDescription(h.periodLine());
    LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(-1, -2);
    phlp.setMargins(0, 0, 0, dp(6));
    card.addView(periodHead, phlp);
    if (!h.hasDepositRecord()) {
      TextView hint = textLabel(DepositHistory.EMPTY_HINT, Views.BODY, R.color.op_text_secondary, false);
      hint.setLineSpacing(0, 1.15f);
      card.addView(hint);
      Views.caption(card, "입금 기록은 JSON 백업·내용 지문·복원 검증에 그대로 포함됩니다.");
      return;
    }
    TextView summary = textLabel(h.summaryLine(), Views.BODY, R.color.op_text, true);
    summary.setLineSpacing(0, 1.15f);
    card.addView(summary);
    TextView range = textLabel(h.rangeLine(), Views.CAPTION, R.color.op_text_secondary, false);
    range.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(4), 0, 0);
    card.addView(range, rlp);

    LinearLayout totals = horizontal();
    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
    tlp.setMargins(0, dp(10), 0, 0);
    card.addView(totals, tlp);
    totals.addView(statCell("예상 합계", PayRules.won(h.totalExpected) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    totals.addView(statCell("실제 합계", PayRules.won(h.totalActual) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));

    LinearLayout body = Views.disclosure(card, "월별 입금 이력 표 펼치기", "deposit_history", false);
    LinearLayout head = horizontal();
    head.addView(historyCell("월", DepositHistory.COL_MONTH_WEIGHT, Gravity.START, R.color.op_text_muted, true));
    head.addView(historyCell("예상", DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END, R.color.op_text_muted, true));
    head.addView(historyCell("실제", DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END, R.color.op_text_muted, true));
    head.addView(historyCell("차이", DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END, R.color.op_text_muted, true));
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(0, dp(6), 0, dp(2));
    body.addView(head, hlp);
    for (final DepositHistory.Row row : h.rows) {
      LinearLayout line = horizontal();
      line.setMinimumHeight(dp(UiTokens.MIN_TOUCH_DP));
      line.setGravity(Gravity.CENTER_VERTICAL);
      line.setClickable(true);
      line.setFocusable(true);
      line.setForeground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), null, Views.rounded(this, 0xffffffff, 10)));
      line.setContentDescription(row.contentLabel());
      line.setOnClickListener(v -> {
        payYear = row.year;
        payMonth = row.month;
        scrollToTopNext = true;
        render();
      });
      LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
      llp.setMargins(0, dp(2), 0, dp(2));
      line.setLayoutParams(llp);
      // v0.3.9: 입금 없음 확인(0원)도 실제 0·차이 -전액으로 보여 준다(입금 기록 없음과 구분).
      line.addView(historyCell(row.shortLabel(h.anchorYear), DepositHistory.COL_MONTH_WEIGHT, Gravity.START,
          row.hasStatus() ? R.color.op_text : R.color.op_text_secondary, row.hasStatus()));
      line.addView(historyCell(row.expectedCell(), DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END, R.color.op_text, false));
      line.addView(historyCell(row.actualCell(), DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END,
          row.hasStatus() ? R.color.op_text : R.color.op_text_muted, row.hasDeposit));
      int diffColor = row.tone == 1 ? R.color.op_success : (row.tone == 2 ? R.color.op_danger
          : (row.tone == 3 ? R.color.op_primary : R.color.op_text_muted));
      line.addView(historyCell(row.diffCell(), DepositHistory.COL_AMOUNT_WEIGHT, Gravity.END,
          row.hasStatus() ? diffColor : R.color.op_text_muted, row.hasStatus() && row.tone == 2));
      body.addView(line);
    }
    Views.caption(body, "금액 단위: 원 · 줄을 누르면 그 정산 월로 이동합니다. 실제 입금(분할 입금 합계·입금 없음 확인 0원 포함)은 「내 예상 급여명세서」 카드에서 저장합니다.");
    Views.caption(card, "예상 금액은 「급여·통계」 정산 카드와 같은 정산 기간·근무지 필터·추가 지급·차감으로 계산합니다. 합계에는 실제 입금액이 있는 달만 들어갑니다.");
  }

  /** v0.3.1: 입금 이력 표 한 칸 — 11sp, 한 줄, 넘치면 말줄임, weight 비율로 나눈다. */
  private TextView historyCell(String text, float weight, int gravity, int colorRes, boolean medium) {
    TextView t = new TextView(this);
    t.setText(text);
    Views.pageText(t, DepositHistory.CELL_SP);
    if (medium) t.setTypeface(Views.medium());
    t.setTextColor(ink(colorRes));
    t.setGravity(gravity);
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, weight));
    return t;
  }

  /**
   * v0.2.6: 「휴무 · 유급휴가 현황」 카드 — 이번 달 정기 휴무 사용/남음 · 추가 휴무 · 올해 유급휴가 사용/잔여.
   * 근무지 기준을 바로 고치거나([수정]) 휴무·휴가를 추가([추가])할 수 있고, 이번 달 기록도 여기서 수정·삭제한다.
   */
  private void buildLeaveSummaryCard(LinearLayout page, final PayCalculator.Result r) {
    section(page, "LEAVE", "휴무 · 유급휴가 현황", "이번 달 정기 휴무·추가 휴무와 올해 유급휴가 사용/잔여입니다. 날짜를 눌러 기록하거나 [추가]로 바로 넣을 수 있습니다.");
    LinearLayout card = Views.card(page);
    List<Workplace> ws = new ArrayList<>();
    for (Workplace w : data.workplaces) {
      if (w == null) continue;
      if (payFilter != null && !payFilter.isEmpty() && !payFilter.equals(w.id)) continue;
      ws.add(w);
    }
    if (ws.isEmpty()) {
      Views.body(card, "표시할 근무지가 없습니다.");
      return;
    }
    for (final Workplace w : ws) {
      LinearLayout head = horizontal();
      head.addView(dot(Workplace.Colors.colorOf(w.color), 10), new LinearLayout.LayoutParams(dp(10), dp(10)));
      TextView nameT = textLabel(w.name, Views.BODY, R.color.op_text, true);
      LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
      nlp.setMargins(dp(8), 0, dp(8), 0);
      head.addView(nameT, nlp);
      Button editBase = smallButton("기준 수정", false, () -> openWorkplaceEditor(w));
      editBase.setContentDescription(w.name + " 기본 시간·휴무 기준 수정");
      head.addView(editBase);
      LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
      hlp.setMargins(0, dp(6), 0, 0);
      card.addView(head, hlp);

      int regUsed = LeaveBalance.regularOffUsed(data.leaves, w.id, payYear, payMonth);
      int extraUsed = LeaveBalance.extraOffUsed(data.leaves, w.id, payYear, payMonth);
      LeaveBalance.PaidLeave paid = LeaveBalance.paidLeaveForYear(w, data.leaves, data.shifts, payYear);
      String line = LeaveBalance.regularOffLine(w, regUsed) + " · 추가 휴무 " + extraUsed + "일\n" + paid.line();
      if (w.isSalaried()) line += "\n" + w.regularBasisLabel();
      TextView sum = textLabel(line, Views.CAPTION, R.color.op_text_secondary, false);
      sum.setLineSpacing(0, 1.18f);
      LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
      slp.setMargins(dp(18), dp(2), 0, dp(8));
      card.addView(sum, slp);
    }

    // 이번 달 기록 목록 — 각 기록에 [수정]·[삭제]
    final List<LeaveEntry> monthEntries = new ArrayList<>();
    for (LeaveEntry e : data.leaves) {
      LocalDate d = e == null ? null : e.day();
      if (d == null || d.getYear() != payYear || d.getMonthValue() != payMonth) continue;
      if (payFilter != null && !payFilter.isEmpty() && !payFilter.equals(e.workplaceId)) continue;
      monthEntries.add(e);
    }
    monthEntries.sort((a, b) -> a.date.compareTo(b.date));
    if (!monthEntries.isEmpty()) {
      Views.divider(card);
      card.addView(textLabel("이번 달 기록", Views.LABEL, R.color.op_text_secondary, true));
      for (final LeaveEntry e : monthEntries) {
        // v0.2.7: 글자가 길어도 버튼과 부딪히지 않게 글은 전체 폭, [수정]·[삭제]는 오른쪽 정렬 아래 줄에 8dp 간격으로 둔다.
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, dp(6), 0, dp(2));
        card.addView(row, rlp);
        LocalDate d = e.day();
        String dateLbl = d == null ? e.date : (d.getMonthValue() + "/" + d.getDayOfMonth());
        Workplace ew = data.workplace(e.workplaceId);
        TextView txt = textLabel(dateLbl + " · " + e.describe() + (ew == null ? "" : " · " + ew.name), Views.CAPTION, R.color.op_text, false);
        txt.setLineSpacing(0, 1.12f);
        row.addView(txt, new LinearLayout.LayoutParams(-1, -2));
        Button edit = smallButton("수정", true, () -> openLeaveEntryEditor(e, d == null ? LocalDate.now() : d, "leave"));
        Button del = smallButton("삭제", false, () -> confirmDeleteLeave(e, null));
        LinearLayout acts = actionPair(edit, del);
        acts.setGravity(Gravity.END);
        LinearLayout.LayoutParams actsLp = new LinearLayout.LayoutParams(-1, -2);
        actsLp.setMargins(0, dp(6), 0, 0);
        row.addView(acts, actsLp);
      }
    }

    LinearLayout addRow = Views.actions(card);
    Views.primaryButton(addRow, "+ 휴무·휴가 추가", () -> {
      LocalDate today = LocalDate.now();
      LocalDate base = (today.getYear() == payYear && today.getMonthValue() == payMonth) ? today : LocalDate.of(payYear, payMonth, 1);
      openLeaveEntryEditor(null, base, "leave");
    });
  }

  private void buildAdjustmentsSection(LinearLayout page, PayCalculator.Result r) {
    section(page, "ADJUSTMENTS", "당월 추가 지급·차감", "상여금·인센티브·교통비·가불·기타 차감처럼 그 달에만 더하거나 빠지는 항목을 기록합니다.");
    LinearLayout card = Views.card(page);
    final String monthKey = PayAdjustment.monthKey(payYear, payMonth);
    List<PayAdjustment> mine = new ArrayList<>();
    for (PayAdjustment a : data.adjustments) {
      if (a == null) continue;
      if (!monthKey.equals(PayAdjustment.normalizeMonth(a.month))) continue;
      if (payFilter != null && !payFilter.isEmpty() && a.workplaceId != null && !a.workplaceId.isEmpty() && !payFilter.equals(a.workplaceId)) continue;
      mine.add(a);
    }
    if (mine.isEmpty()) {
      Views.caption(card, PayAdjustment.monthLabel(monthKey) + "에 등록된 추가 지급·차감 항목이 없습니다. 아래 빠른 선택으로 1탭 추가하세요.");
    }
    for (final PayAdjustment a : mine) {
      // v0.2.7: 금액·글이 길어도 [수정]·[삭제]가 글자와 부딪히지 않게 아래 오른쪽 정렬 줄에 8dp 간격으로 둔다.
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(4), 0, dp(10));
      card.addView(row, rlp);
      LinearLayout top = horizontal();
      row.addView(top, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(0, 0, dp(8), 0);
      top.addView(words, wlp);
      String name = a.label == null || a.label.isEmpty() ? "항목" : a.label;
      words.addView(textLabel(name, Views.BODY, R.color.op_text, true));
      String wname = "공통";
      if (a.workplaceId != null && !a.workplaceId.isEmpty()) {
        Workplace aw = data.workplace(a.workplaceId);
        wname = aw == null ? a.workplaceId : aw.name;
      }
      String sub = PayAdjustment.monthLabel(a.month) + " · " + a.kindLabel() + " · " + wname;
      TextView subView = textLabel(sub, Views.CAPTION, R.color.op_text_secondary, false);
      subView.setLineSpacing(0, 1.15f);
      words.addView(subView);
      TextView amt = textLabel((a.deduct ? "-" : "+") + PayRules.won(Math.max(0L, a.amount)) + "원", Views.BODY,
          a.deduct ? R.color.op_danger : R.color.op_primary, true);
      amt.setGravity(Gravity.END);
      top.addView(amt);
      Button edit = smallButton("수정", true, () -> openAdjustmentEditor(a, null));
      edit.setContentDescription(name + " 수정");
      Button del = smallButton("삭제", false, () -> confirmDeleteAdjustment(a));
      del.setContentDescription(name + " 삭제");
      LinearLayout rowActs = actionPair(edit, del);
      rowActs.setGravity(Gravity.END);
      LinearLayout.LayoutParams ralp = new LinearLayout.LayoutParams(-1, -2);
      ralp.setMargins(0, dp(6), 0, 0);
      row.addView(rowActs, ralp);
    }
    // 프리셋 칩 — 1탭으로 이름·구분·과세가 채워진 편집 창을 연다.
    contentRowAdd(card, formLabel("빠른 선택 (1탭 추가)"));
    LinearLayout quick = chipRow();
    for (final String presetLabel : PayAdjustment.PRESETS) {
      TextView chip = choiceChip("+ " + presetLabel, false, () -> openAdjustmentEditor(null, presetLabel));
      chip.setContentDescription(presetLabel + " 추가");
      quick.addView(chip);
    }
    card.addView(scrollRow(quick), new LinearLayout.LayoutParams(-1, -2));
    LinearLayout acts = Views.actions(card);
    Views.primaryButton(acts, "+ 직접 추가", () -> openAdjustmentEditor(null, null));
    Views.caption(card, "추가 지급은 세전에 더하고(과세 항목은 공제 대상에 포함, 비과세는 제외), 차감(가불 등)은 공제 뒤 실수령액에서 뺍니다. 근무지를 고르지 않으면 공통으로 처리합니다.");
  }

  private void contentRowAdd(LinearLayout parent, View child) {
    parent.addView(child);
  }

  /** v0.2.4: 추가 지급·차감 항목 삭제 확인. */
  private void confirmDeleteAdjustment(final PayAdjustment a) {
    String name = a.label == null || a.label.isEmpty() ? "이 항목" : "'" + a.label + "'";
    showGlassDialog("항목 삭제", name + " (" + PayAdjustment.monthLabel(a.month) + " · " + PayRules.won(Math.max(0L, a.amount)) + "원)을 삭제할까요?",
        "삭제", "취소", () -> {
          data.adjustments.remove(a);
          saveData();
          toast("추가 지급·차감 항목을 삭제했습니다");
          render();
        }, null, true);
  }

  /**
   * v0.2.4: 추가 지급·차감 항목 추가/수정 창 — 프리셋 칩, 항목명, 금액, 지급/차감, 과세/비과세,
   * 귀속 월(yyyy-MM), 근무지(공통 또는 특정 근무지). showFormDialog라 하단 버튼이 고정된다.
   */
  private void openAdjustmentEditor(final PayAdjustment existing, final String presetLabel) {
    final boolean isNew = existing == null;
    final PayAdjustment init = isNew ? (presetLabel != null ? PayAdjustment.preset(presetLabel) : new PayAdjustment()) : existing.copy();
    if (init.month == null || init.month.isEmpty()) init.month = PayAdjustment.monthKey(payYear, payMonth);
    // v0.4.6: 테마 전환·재생성으로 다시 열 때 입력 중 글자·오류를 되살린다.
    final Bundle draft = takeFormDraft("adj");

    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    final EditText labelEdit = field("예: 상여금", draft != null ? draft.getString("label", init.label) : init.label, InputType.TYPE_CLASS_TEXT);
    final EditText amountEdit = field("예: 500000", draft != null ? draft.getString("amount", init.amount > 0 ? String.valueOf(init.amount) : "") : (init.amount > 0 ? String.valueOf(init.amount) : ""), InputType.TYPE_CLASS_NUMBER);
    final EditText monthEdit = field("예: 2026-12", draft != null ? draft.getString("month", init.month) : init.month, InputType.TYPE_CLASS_TEXT);
    final boolean[] deduct = {draft != null ? draft.getBoolean("deduct", init.deduct) : init.deduct};
    final boolean[] taxable = {draft != null ? draft.getBoolean("taxable", init.taxable) : init.taxable};
    final String[] deductKeys = {"지급", "차감"};
    final boolean[] deductVals = {false, true};
    final String[] taxableKeys = {"과세", "비과세"};
    final boolean[] taxableVals = {true, false};

    // 프리셋 칩 — 이름·구분·과세 기본값을 채운다.
    content.addView(formLabel("빠른 선택 (프리셋)"));
    final LinearLayout presetRow = chipRow();
    final List<TextView> presetChips = new ArrayList<>();
    final Runnable[] refreshKinds = new Runnable[1];
    for (int i = 0; i < PayAdjustment.PRESETS.length; i++) {
      final String presetName = PayAdjustment.PRESETS[i];
      TextView chip = choiceChip(presetName, presetName.equals(init.label) && (presetLabel != null || !isNew), () -> {
        PayAdjustment p = PayAdjustment.preset(presetName);
        labelEdit.setText(p.label);
        deduct[0] = p.deduct;
        taxable[0] = p.taxable;
        refreshKinds[0].run();
      });
      presetChips.add(chip);
      presetRow.addView(chip);
    }
    content.addView(scrollRow(presetRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("항목명"));
    content.addView(labelEdit);
    content.addView(formLabel("금액 (원)"));
    content.addView(amountEdit);
    // v0.4.6: 금액 상한 초과·음수·비숫자 금액은 인라인 오류 + 저장 차단(조용히 상한값으로 자르지 않는다).
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(content, amountEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck amountCheck = attachMoneyCheck(content, amountEdit, 1L, PayStore.MAX_ADJUSTMENT_AMOUNT, "금액", false);

    content.addView(formLabel("구분"));
    final LinearLayout deductRow = chipRow();
    final List<TextView> deductChips = new ArrayList<>();
    for (int i = 0; i < deductKeys.length; i++) {
      final int idx = i;
      TextView chip = choiceChip(deductKeys[i], deduct[0] == deductVals[idx], () -> {
        deduct[0] = deductVals[idx];
        refreshKinds[0].run();
      });
      deductChips.add(chip);
      deductRow.addView(chip);
    }
    content.addView(scrollRow(deductRow), new LinearLayout.LayoutParams(-1, -2));

    content.addView(formLabel("과세"));
    final LinearLayout taxableRow = chipRow();
    final List<TextView> taxableChips = new ArrayList<>();
    for (int i = 0; i < taxableKeys.length; i++) {
      final int idx = i;
      TextView chip = choiceChip(taxableKeys[i], taxable[0] == taxableVals[idx], () -> {
        taxable[0] = taxableVals[idx];
        refreshKinds[0].run();
      });
      taxableChips.add(chip);
      taxableRow.addView(chip);
    }
    content.addView(scrollRow(taxableRow), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "과세 지급(상여금·인센티브)은 소득·4대보험 공제 대상에 포함하고, 비과세 지급(교통비 등)은 빼고 계산합니다. 차감은 과세와 상관없이 공제 뒤 실수령액에서 뺍니다.");

    content.addView(formLabel("귀속 월 (yyyy-MM)"));
    content.addView(monthEdit);
    Views.caption(content, "예: 2026-12. 이 정산 월에만 더해지거나 빠집니다.");

    content.addView(formLabel("근무지"));
    final String[] chosenWid = {draft != null ? draft.getString("wid", init.workplaceId == null ? "" : init.workplaceId) : (init.workplaceId == null ? "" : init.workplaceId)};
    if (!chosenWid[0].isEmpty() && data.workplace(chosenWid[0]) == null) chosenWid[0] = "";
    final LinearLayout wRow = chipRow();
    final List<TextView> wChips = new ArrayList<>();
    final List<String> wIds = new ArrayList<>();
    wIds.add("");
    wChips.add(choiceChip("공통", chosenWid[0].isEmpty(), () -> {
      chosenWid[0] = "";
      for (int i = 0; i < wChips.size(); i++) restyleChip(wChips.get(i), wIds.get(i).equals(chosenWid[0]));
    }));
    wRow.addView(wChips.get(0));
    for (final Workplace w : data.workplaces) {
      wIds.add(w.id);
      TextView chip = choiceChip(w.name, w.id.equals(chosenWid[0]), () -> {
        chosenWid[0] = w.id;
        for (int i = 0; i < wChips.size(); i++) restyleChip(wChips.get(i), wIds.get(i).equals(chosenWid[0]));
      });
      wChips.add(chip);
      wRow.addView(chip);
    }
    content.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "공통은 정산 전체에 한 번 적용합니다. 특정 근무지를 고르면 그 근무지 정산에만 붙습니다.");

    refreshKinds[0] = () -> {
      for (int i = 0; i < deductChips.size(); i++) restyleChip(deductChips.get(i), deduct[0] == deductVals[i]);
      for (int i = 0; i < taxableChips.size(); i++) restyleChip(taxableChips.get(i), taxable[0] == taxableVals[i]);
      taxableChips.get(0).setAlpha(deduct[0] ? 0.45f : 1f);
      taxableChips.get(1).setAlpha(deduct[0] ? 0.45f : 1f);
    };
    refreshKinds[0].run();

    final Dialog[] editorRef = new Dialog[1];
    if (!isNew) {
      LinearLayout delRow = Views.actions(content);
      Views.dangerButton(delRow, "이 항목 삭제", () -> {
        if (editorRef[0] != null) editorRef[0].dismiss();
        main.post(() -> confirmDeleteAdjustment(existing));
      });
    }

    editorRef[0] = showFormDialog(isNew ? "추가 지급·차감 추가" : "추가 지급·차감 수정", content, isNew ? "추가" : "수정 저장", "취소", () -> {
      if (!isNew && !data.adjustments.contains(existing)) {
        toast("이미 삭제된 항목입니다");
        return true;
      }
      String label = labelEdit.getText().toString().trim();
      if (label.isEmpty()) {
        toast("항목명을 입력해 주세요");
        return false;
      }
      // v0.4.6: 금액은 MoneyCheck로 먼저 검증한다(상한 초과·음수·비숫자는 인라인 오류 + 토스트로 저장 차단).
      if (!requireMoney(amountCheck)) return false;
      long amount = amountCheck.value();
      String month = PayAdjustment.normalizeMonth(monthEdit.getText().toString());
      if (month.isEmpty()) {
        toast("귀속 월을 2026-12 형식으로 입력해 주세요");
        return false;
      }
      PayAdjustment a = isNew ? new PayAdjustment() : existing;
      if (isNew) a.id = PayData.newId("adj", data.adjustmentIds());
      a.label = label;
      a.amount = amount;
      a.month = month;
      a.deduct = deduct[0];
      a.taxable = taxable[0];
      a.workplaceId = chosenWid[0];
      if (isNew) data.adjustments.add(a);
      saveData();
      toast(isNew ? "추가 지급·차감 항목을 추가했습니다" : "추가 지급·차감 항목을 저장했습니다");
      return true;
    }, null, false);
    if (editorRef[0] != null) {
      activeDialogRebuilder = () -> openAdjustmentEditor(isNew ? null : existing, null);
      // v0.4.6: 입력 중 글자·오류를 테마 전환·재생성 뒤에도 복원할 캐처.
      activeDialogFormDraft = () -> {
        Bundle b = new Bundle();
        b.putString("_kind", "adj");
        b.putString("id", isNew ? "" : existing.id);
        b.putString("label", labelEdit.getText().toString());
        b.putString("amount", amountEdit.getText().toString());
        b.putString("month", monthEdit.getText().toString());
        b.putBoolean("deduct", deduct[0]);
        b.putBoolean("taxable", taxable[0]);
        b.putString("wid", chosenWid[0]);
        return b;
      };
    }
  }

  /**
   * v0.2.4: 접을 수 있는 연봉·퇴직금 간편 계산 카드(위스토어·카피오·월급계산기끝판왕·기그 벤치마크).
   * 월급 × 12 연봉 환산, 평균 월급·재직 개월 수로 예상 퇴직금(1일 평균임금 × 30일 × 재직일수 ÷ 365) 참고치.
   */
  private void buildPayExtrasCard(LinearLayout page, PayCalculator.Result r) {
    section(page, "EXTRAS", "연봉·퇴직금 간편 계산", "월급을 연봉·통상시급으로 환산하고, 평균 월급·재직 개월 수로 예상 퇴직금을 계산해 봅니다(참고용). 아래 퇴직금 정밀 계산에서는 입사일·예상 퇴직일로 재직일수와 1년 미만 D-day를 구하고, 최근 3개월 근무 기록·연간 상여금·연차수당(3/12)으로 1일 평균임금·예상 퇴직금·예상 퇴직소득세를 계산합니다. 받고 싶은 실수령액(목표)에서 필요한 세전 금액을 역산하고, 시급에서 주휴 포함 시급·일급·주급·월 환산도 구해 봅니다.");
    LinearLayout card = Views.card(page);
    LinearLayout body = Views.disclosure(card, "연봉·퇴직금 간편 계산 펼치기", "pay_extras", false);

    body.addView(formLabel("월급 (원/월)"));
    final EditText monthlyEdit = field("예: 2500000", r.gross > 0 ? String.valueOf(r.gross) : "", InputType.TYPE_CLASS_NUMBER);
    body.addView(monthlyEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, monthlyEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck monthlyCheck = attachMoneyCheck(body, monthlyEdit, 0L, PayStore.MAX_BASE_SALARY, "월급", true, "calc.monthly");
    Views.caption(body, "이번 정산의 세전 총액을 미리 채웠습니다. 다른 금액으로 바꿔도 됩니다.");

    body.addView(formLabel("재직 개월 수"));
    final EditText monthsEdit = field("예: 24", "", InputType.TYPE_CLASS_NUMBER);
    body.addView(monthsEdit);
    attachNumberCheck(body, monthsEdit, 0, 1200, "재직 개월 수", true, "calc.months");

    final TextView out = textLabel("", Views.BODY, R.color.op_text, true);
    out.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
    olp.setMargins(0, dp(10), 0, 0);
    body.addView(out, olp);
    final TextView subOut = Views.caption(body, "");
    subOut.setLineSpacing(0, 1.15f);

    final Runnable refresh = () -> {
      // v0.4.6: 잘못된 금액·개월 수는 계산에 쓰지 않는다(인라인 오류가 먼저 보인다).
      long monthly = monthlyCheck.valueOrZero();
      int months = NumberInput.isValid(monthsEdit.getText().toString(), 0, 1200) ? NumberInput.parse(monthsEdit.getText().toString()) : 0;
      if (monthly <= 0) {
        out.setText("월급을 입력하면 연봉과 예상 퇴직금을 계산합니다.");
        subOut.setText("");
        return;
      }
      double m = Math.max(0, months);
      StringBuilder sb = new StringBuilder();
      sb.append("연봉 환산: ").append(PayRules.won(PayEstimate.annualSalary(monthly))).append("원 (월급 × 12)");
      // v0.3.7: 월급 → 통상시급·일급·주급·월 환산(PayRate, 자체 벤치마크 발굴) — 같은 월급 입력으로 함께 보여 준다.
      String monthlyRateLine = PayRate.fromMonthly(monthly).monthlyLine();
      if (!monthlyRateLine.isEmpty()) sb.append('\n').append(monthlyRateLine);
      if (months > 0) {
        sb.append("\n예상 퇴직금: ").append(PayRules.won(PayEstimate.severance(monthly, m))).append("원 (재직 ")
            .append(PayEstimate.serviceDays(m)).append("일 기준)");
        subOut.setText(PayEstimate.eligible(m) ? PayEstimate.NOTE : PayEstimate.BELOW_YEAR_NOTE + " " + PayEstimate.NOTE);
      } else {
        subOut.setText("재직 개월 수를 넣으면 예상 퇴직금(1일 평균임금 × 30일 × 재직일수 ÷ 365)을 계산합니다. " + PayEstimate.NOTE);
      }
      out.setText(sb.toString());
    };
    monthlyEdit.addTextChangedListener(watcherOf(refresh));
    monthsEdit.addTextChangedListener(watcherOf(refresh));
    refresh.run();

    // ---- v0.3.8: 퇴직금 계산기 풀 업그레이드(Severance) — 입사일·예상 퇴직일 재직일수 + 1년 미만 D-day,
    //      최근 3개월 실제 근무 기록 불러오기, 연간 상여금·연차수당 3/12 가산, 예상 퇴직소득세·세후 실수령, 결과 복사.
    Views.divider(body);
    body.addView(formLabel("퇴직금 정밀 계산 — 입사일 · 예상 퇴직일"));
    final LocalDate severanceToday = LocalDate.now();
    final LocalDate defaultLeaveDate = severanceToday;
    // 기본값: 오늘 퇴직 가정의 정확히 1년(365일 — 입사일·퇴직일 양 끝 포함) 전 입사일.
    final LocalDate defaultJoinDate = severanceToday.minusYears(1).plusDays(1);
    final boolean[] severanceSyncing = {false};
    final Severance.Quote[] severanceQuoteRef = {null};
    final Severance.Comparison[] severanceComparisonRef = {null};
    final Severance.RecentThreeMonths[] loadedRecRef = {null};
    final boolean[] linkOvertime = {false};
    final Runnable[] syncSeveranceDailyRef = new Runnable[1];
    final Runnable[] refreshSeveranceRef = new Runnable[1];
    final Runnable[] applyRecentLoadRef = new Runnable[1];
    final Runnable afterSeveranceDatePick = () -> {
      if (syncSeveranceDailyRef[0] != null) syncSeveranceDailyRef[0].run();
      if (refreshSeveranceRef[0] != null) refreshSeveranceRef[0].run();
    };
    final Button joinDateField = datePickerField(defaultJoinDate.toString(), afterSeveranceDatePick);
    joinDateField.setContentDescription("입사일 선택");
    body.addView(formLabel("입사일"));
    body.addView(joinDateField);
    final Button leaveDateField = datePickerField(defaultLeaveDate.toString(), afterSeveranceDatePick);
    leaveDateField.setContentDescription("예상 퇴직일 선택");
    body.addView(formLabel("예상 퇴직일"));
    body.addView(leaveDateField);
    Views.caption(body, Severance.RECENT_CAPTION);

    // 입력칸은 [내 최근 3개월 불러오기] 버튼보다 먼저 만들어 버튼이 값을 채울 수 있게 한다(화면 순서는 안내·버튼 → 입력칸).
    final EditText avgMonthlyEdit = field("예: 2500000", r.gross > 0 ? String.valueOf(r.gross) : "", InputType.TYPE_CLASS_NUMBER);
    avgMonthlyEdit.setContentDescription("퇴직금 평균 월급 입력");
    final EditText avgDailyEdit = field("자동 계산 · 직접 입력 가능", "", InputType.TYPE_CLASS_NUMBER);
    avgDailyEdit.setContentDescription("1일 평균임금 입력");
    final EditText annualBonusEdit = field("예: 1200000", "", InputType.TYPE_CLASS_NUMBER);
    annualBonusEdit.setContentDescription("연간 상여금 입력");
    final EditText annualLeaveEdit = field("예: 600000", "", InputType.TYPE_CLASS_NUMBER);
    annualLeaveEdit.setContentDescription("연간 연차수당 입력");
    // v0.3.8: 급여소급분·일회성 정산금 제외 입력 — 최근 3개월 세전 합계에서 뺀다.
    final EditText excludeEdit = field("예: 500000", "", InputType.TYPE_CLASS_NUMBER);
    excludeEdit.setContentDescription("제외할 소급·일회성 금액 입력");
    body.addView(formLabel(Severance.EXCLUDE_LABEL));
    body.addView(excludeEdit);
    // v0.4.6: 금액 칸마다 MoneyCheck·입력 초안(Draft)을 붙인다 — 잘못된 금액은 계산하지 않고 오류를 보여 준다.
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, excludeEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck excludeCheck = attachMoneyCheck(body, excludeEdit, 0L, PayStore.MAX_BASE_SALARY, "제외 금액", true, "calc.exclude");
    Views.caption(body, Severance.EXCLUDE_NOTE);

    final TextView loadInfo = textLabel("", Views.CAPTION, R.color.op_text_secondary, false);
    loadInfo.setLineSpacing(0, 1.15f);
    loadInfo.setVisibility(View.GONE);
    LinearLayout.LayoutParams loadInfoLp = new LinearLayout.LayoutParams(-1, -2);
    loadInfoLp.setMargins(0, dp(6), 0, 0);
    body.addView(loadInfo, loadInfoLp);
    final Runnable applyRecentLoad = () -> {
      LocalDate leave = DateTimeInput.dateOr(pickerDateValue(leaveDateField), severanceToday);
      long exclude = excludeCheck.valueOrZero();
      Severance.RecentThreeMonths rec = Severance.recentThreeMonths(data.workplaces, data.shifts, leave, payFilter, exclude);
      String line = rec.loadLine();
      loadInfo.setVisibility(View.VISIBLE);
      loadInfo.setText(line);
      loadInfo.setContentDescription(line);
      loadedRecRef[0] = rec.recordedMonths > 0 ? rec : null;
      if (rec.recordedMonths <= 0) {
        if (refreshSeveranceRef[0] != null) refreshSeveranceRef[0].run();
        return;
      }
      severanceSyncing[0] = true;
      avgMonthlyEdit.setText(String.valueOf(rec.avgMonthlyWage));
      severanceSyncing[0] = false;
      if (syncSeveranceDailyRef[0] != null) syncSeveranceDailyRef[0].run();
      if (refreshSeveranceRef[0] != null) refreshSeveranceRef[0].run();
    };
    applyRecentLoadRef[0] = applyRecentLoad;
    Button loadRecentBtn = smallButton(Severance.LOAD_LABEL, true, () -> {
      if (applyRecentLoadRef[0] != null) applyRecentLoadRef[0].run();
    });
    loadRecentBtn.setContentDescription(Severance.LOAD_LABEL);
    LinearLayout.LayoutParams loadBtnLp = new LinearLayout.LayoutParams(-1, -2);
    loadBtnLp.setMargins(0, dp(8), 0, 0);
    body.addView(actionPair(loadRecentBtn), loadBtnLp);
    excludeEdit.addTextChangedListener(watcherOf(() -> {
      // 이미 불러온 뒤 제외 금액을 바꾸면 같은 퇴직일로 다시 불러와 평균 월급을 갱신한다.
      if (severanceSyncing[0]) return;
      if (loadedRecRef[0] != null && applyRecentLoadRef[0] != null) applyRecentLoadRef[0].run();
    }));

    body.addView(formLabel("평균 월급 (원/월)"));
    body.addView(avgMonthlyEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, avgMonthlyEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck avgMonthlyCheck = attachMoneyCheck(body, avgMonthlyEdit, 0L, PayStore.MAX_BASE_SALARY, "평균 월급", true, "calc.avgMonthly");
    body.addView(formLabel("1일 평균임금 (원/일)"));
    body.addView(avgDailyEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, avgDailyEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck avgDailyCheck = attachMoneyCheck(body, avgDailyEdit, 0L, PayStore.MAX_BASE_SALARY, "1일 평균임금", true, "calc.avgDaily");
    Views.caption(body, "평균 월급·연간 상여금·연차수당과 퇴직일이 속한 달 직전 3개월 일수(89~92일)로 1일 평균임금을 자동 계산해 채웁니다. 1일 평균임금을 직접 고쳐도 됩니다.");
    body.addView(formLabel("연간 상여금 (원/년, 선택)"));
    body.addView(annualBonusEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, annualBonusEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck annualBonusCheck = attachMoneyCheck(body, annualBonusEdit, 0L, PayStore.MAX_BASE_SALARY, "연간 상여금", true, "calc.bonus");
    body.addView(formLabel("연간 연차수당 (원/년, 선택)"));
    body.addView(annualLeaveEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, annualLeaveEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck annualLeaveMoneyCheck = attachMoneyCheck(body, annualLeaveEdit, 0L, PayStore.MAX_BASE_SALARY, "연간 연차수당", true, "calc.leaveAllow");
    Views.caption(body, Severance.ACCURACY_NOTE);

    final TextView severanceOut = textLabel("", Views.BODY, R.color.op_text, true);
    severanceOut.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams severanceOutLp = new LinearLayout.LayoutParams(-1, -2);
    severanceOutLp.setMargins(0, dp(10), 0, 0);
    body.addView(severanceOut, severanceOutLp);

    // v0.3.8: 월급 인상 시뮬레이터 — 월급 인상 예정액 + 연장수당 시급 연동 토글 + 퇴직 시점 비교표.
    body.addView(formLabel(Severance.RAISE_LABEL));
    final EditText raiseEdit = field("예: 100000", "", InputType.TYPE_CLASS_NUMBER);
    raiseEdit.setContentDescription("월급 인상 예정액 입력");
    body.addView(raiseEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, raiseEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck raiseCheck = attachMoneyCheck(body, raiseEdit, 0L, PayStore.MAX_BASE_SALARY, "월급 인상 예정액", true, "calc.raise");
    final TextView linkToggleChip = choiceChip(Severance.LINK_TOGGLE_LABEL, false, () -> {});
    linkToggleChip.setContentDescription(Severance.LINK_TOGGLE_LABEL + " 꺼짐");
    linkToggleChip.setOnClickListener(v -> {
      linkOvertime[0] = !linkOvertime[0];
      styleChoiceChip(linkToggleChip, linkOvertime[0]);
      linkToggleChip.setContentDescription(Severance.LINK_TOGGLE_LABEL + (linkOvertime[0] ? " 켜짐" : " 꺼짐"));
      if (refreshSeveranceRef[0] != null) refreshSeveranceRef[0].run();
    });
    LinearLayout linkToggleRow = chipRow();
    linkToggleRow.addView(linkToggleChip);
    LinearLayout.LayoutParams linkToggleLp = new LinearLayout.LayoutParams(-1, -2);
    linkToggleLp.setMargins(0, dp(6), 0, 0);
    body.addView(scrollRow(linkToggleRow), linkToggleLp);
    Views.caption(body, Severance.LINK_TOGGLE_CAPTION);

    final TextView comparisonOut = textLabel("", Views.CAPTION, R.color.op_text_secondary, true);
    comparisonOut.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams comparisonLp = new LinearLayout.LayoutParams(-1, -2);
    comparisonLp.setMargins(0, dp(10), 0, 0);
    body.addView(comparisonOut, comparisonLp);
    Views.caption(body, Severance.COMPARE_CAPTION);

    final Runnable syncSeveranceDaily = () -> {
      LocalDate leave = DateTimeInput.dateOr(pickerDateValue(leaveDateField), severanceToday);
      int periodDays = Severance.threeMonthDays(leave);
      long avgMonthly = avgMonthlyCheck.valueOrZero();
      long bonus = annualBonusCheck.valueOrZero();
      long leaveAllow = annualLeaveMoneyCheck.valueOrZero();
      if (avgMonthly <= 0L) return;
      long daily = Severance.dailyAverageFromMonthly(avgMonthly, bonus, leaveAllow, periodDays);
      String next = daily > 0L ? String.valueOf(daily) : "";
      if (next.equals(avgDailyEdit.getText().toString())) return;
      severanceSyncing[0] = true;
      avgDailyEdit.setText(next);
      severanceSyncing[0] = false;
    };
    final Runnable refreshSeverance = () -> {
      LocalDate join = DateTimeInput.dateOr(pickerDateValue(joinDateField), severanceToday);
      LocalDate leave = DateTimeInput.dateOr(pickerDateValue(leaveDateField), severanceToday);
      long avgMonthly = avgMonthlyCheck.valueOrZero();
      long avgDaily = avgDailyCheck.valueOrZero();
      long bonus = annualBonusCheck.valueOrZero();
      long leaveAllow = annualLeaveMoneyCheck.valueOrZero();
      long monthlyForOrdinary = monthlyCheck.valueOrZero();
      Severance.Quote quote = Severance.calculate(join, leave, avgMonthly, avgDaily, bonus, leaveAllow, monthlyForOrdinary);
      severanceQuoteRef[0] = quote;
      String text = quote.uiText();
      severanceOut.setText(text);
      severanceOut.setContentDescription(text.replace('\n', ' '));
      // v0.3.8: 퇴직 시점 비교표 + 월급 인상 시뮬레이터 — 입력한 퇴직일·+3개월 뒤·다음 근속연수 올림 경계.
      long raise = raiseCheck.valueOrZero();
      Severance.RecentThreeMonths loadedRec = loadedRecRef[0];
      long linkedMonthly = (loadedRec != null && loadedRec.recordedMonths > 0 && loadedRec.avgMonthlyWage == avgMonthly)
          ? loadedRec.linkedMonthlyWage() : 0L;
      Severance.Comparison comparison = Severance.compareLeaveDates(join, leave, avgMonthly, bonus, leaveAllow, raise,
          linkOvertime[0], linkedMonthly);
      severanceComparisonRef[0] = comparison;
      String comparisonText = comparison.text();
      comparisonOut.setText(comparisonText);
      comparisonOut.setContentDescription(comparisonText.replace('\n', ' '));
    };
    syncSeveranceDailyRef[0] = syncSeveranceDaily;
    refreshSeveranceRef[0] = refreshSeverance;
    final Runnable onSeveranceInput = () -> {
      if (severanceSyncing[0]) return;
      syncSeveranceDaily.run();
      refreshSeverance.run();
    };
    avgMonthlyEdit.addTextChangedListener(watcherOf(onSeveranceInput));
    annualBonusEdit.addTextChangedListener(watcherOf(onSeveranceInput));
    annualLeaveEdit.addTextChangedListener(watcherOf(onSeveranceInput));
    avgDailyEdit.addTextChangedListener(watcherOf(() -> {
      if (!severanceSyncing[0]) refreshSeverance.run();
    }));
    raiseEdit.addTextChangedListener(watcherOf(() -> {
      if (!severanceSyncing[0]) refreshSeverance.run();
    }));
    monthlyEdit.addTextChangedListener(watcherOf(refreshSeverance));

    Button copySeveranceBtn = smallButton(Severance.COPY_LABEL, false, () -> {
      Severance.Quote quote = severanceQuoteRef[0];
      if (quote == null || quote.dailyAvgWage <= 0L || quote.serviceDays <= 0L) {
        toast("평균 월급이나 1일 평균임금을 입력하면 결과를 복사할 수 있습니다");
        return;
      }
      String copyText = quote.summaryText();
      Severance.Comparison comparison = severanceComparisonRef[0];
      if (comparison != null && comparison.rows.length > 0) {
        copyText += "\n[퇴직 시점 비교]\n" + comparison.text() + "\n";
      }
      boolean copied = copyToClipboard(copyText, "PayCal 퇴직금 계산");
      toastCopied(copied, "퇴직금 계산 결과를 클립보드에 복사했습니다");
    });
    copySeveranceBtn.setContentDescription(Severance.COPY_LABEL);
    LinearLayout.LayoutParams copySeveranceLp = new LinearLayout.LayoutParams(-1, -2);
    copySeveranceLp.setMargins(0, dp(8), 0, 0);
    body.addView(actionPair(copySeveranceBtn), copySeveranceLp);
    Views.caption(body, Severance.ORDINARY_WAGE_NOTE);
    Views.caption(body, Severance.NOTE + " " + Severance.TAX_NOTE);
    syncSeveranceDaily.run();
    refreshSeverance.run();

    // ---- v0.3.4: 목표 실수령액 역산(NetTarget) — 원하는 실수령액을 받으려면 세전이 얼마여야 하나
    Views.divider(body);
    body.addView(formLabel("목표 실수령액 역산 (원/월)"));
    final EditText netTargetEdit = field("예: 2500000", r.net > 0 ? String.valueOf(r.net) : "", InputType.TYPE_CLASS_NUMBER);
    netTargetEdit.setContentDescription("목표 실수령액 입력");
    body.addView(netTargetEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, netTargetEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck netTargetCheck = attachMoneyCheck(body, netTargetEdit, 0L, PayStore.MAX_BASE_SALARY, "목표 실수령액", true, "calc.netTarget");
    final String targetTaxMode = extrasTaxMode();
    final long targetNonTax = NetTarget.nonTaxableOf(r);
    Views.caption(body, "목표 실수령액을 받는 가장 작은 세전 금액을 계산합니다. 이번 정산의 공제 방식(" + PayRules.taxModeLabel(targetTaxMode)
        + ")과 비과세 " + PayRules.won(targetNonTax) + "원을 반영합니다.");
    final TextView targetOut = textLabel("", Views.BODY, R.color.op_text, true);
    targetOut.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams tolp = new LinearLayout.LayoutParams(-1, -2);
    tolp.setMargins(0, dp(8), 0, 0);
    body.addView(targetOut, tolp);
    final TextView targetSub = Views.caption(body, "");
    targetSub.setLineSpacing(0, 1.15f);
    final Runnable refreshTarget = () -> {
      long target = netTargetCheck.valueOrZero();
      if (target <= 0) {
        targetOut.setText("받고 싶은 실수령액을 넣으면 필요한 세전 금액·통상시급을 계산합니다.");
        targetOut.setContentDescription(null);
        targetSub.setText("");
        return;
      }
      NetTarget.Quote q = NetTarget.solve(target, targetTaxMode, targetNonTax);
      targetOut.setText(q.line());
      targetOut.setContentDescription(q.accessibilityLabel());
      targetSub.setText(q.detailLine());
    };
    netTargetEdit.addTextChangedListener(watcherOf(refreshTarget));
    refreshTarget.run();

    // ---- v0.3.7: 자체 벤치마크 발굴 — 시급·일급·주급·월급 환산 + 주휴 포함 시급(PayRate)
    Views.divider(body);
    body.addView(formLabel("시급·일급·주급·월급 환산 (원/시간)"));
    final EditText hourlyRateEdit = field("예: 10320", hourlyPrefill(r), InputType.TYPE_CLASS_NUMBER);
    hourlyRateEdit.setContentDescription("시급 환산 입력");
    body.addView(hourlyRateEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(body, hourlyRateEdit, MoneyInput.STEPS_HOURLY);
    final MoneyCheck hourlyRateCheck = attachMoneyCheck(body, hourlyRateEdit, 0L, PayStore.MAX_HOURLY_WAGE, "시급", true, "calc.hourlyRate");
    final TextView rateOut = textLabel(PayRate.EMPTY_HINT, Views.BODY, R.color.op_text, true);
    rateOut.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams rolp = new LinearLayout.LayoutParams(-1, -2);
    rolp.setMargins(0, dp(8), 0, 0);
    body.addView(rateOut, rolp);
    Views.caption(body, PayRate.CAPTION);
    final Runnable refreshRate = () -> {
      long hourly = hourlyRateCheck.valueOrZero();
      PayRate.Quote q = PayRate.of(hourly);
      rateOut.setText(q.hourlyLine());
      rateOut.setContentDescription(q.hourlyLine());
    };
    hourlyRateEdit.addTextChangedListener(watcherOf(refreshRate));
    refreshRate.run();
  }

  /** v0.3.7: 시급 환산 입력칸의 기본값 — 지금 보고 있는 범위(근무지 필터)의 첫 통상·입력 시급. 없으면 빈 문자열. */
  private String hourlyPrefill(PayCalculator.Result r) {
    if (r == null) return "";
    for (PayCalculator.WorkplaceTotal t : r.workplaces) {
      if (t != null && t.hourlyWage > 0L) return String.valueOf(t.hourlyWage);
    }
    return "";
  }

  /** v0.3.4: 연봉·퇴직금·실수령 역산 카드에 쓸 공제 방식 — 고른 근무지(없으면 첫 근무지)의 세금/공제 방식. */
  private String extrasTaxMode() {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    if (filterW != null) return PayRules.normalizeTaxMode(filterW.taxMode);
    for (Workplace w : data.workplaces) if (w != null) return PayRules.normalizeTaxMode(w.taxMode);
    return PayRules.TAX_NONE;
  }

  /**
   * v0.1.3: 내보내기 · 백업 카드 — 급여·통계 탭에서 설정 탭으로 옮겼다.
   * 지금 보고 있는 정산 월·근무지 필터 그대로 CSV·텍스트·JSON을 만든다.
   */
  private void buildExportCard(LinearLayout page) {
    Workplace filterW = payFilter == null || payFilter.isEmpty() ? null : data.workplace(payFilter);
    int startDay = payStartDayFor(filterW);
    LocalDate[] range = PayPeriod.rangeFor(payYear, payMonth, startDay, payPeriodModeFor(filterW));
    PayCalculator.Result r = calcRange(range[0], range[1], payFilter, payYear, payMonth);
    LinearLayout ex = Views.card(page);
    final PayCalculator.Result exportResult = r;
    final String exportTitle = PayCycle.monthTitle(payYear, payMonth) + " 정산";
    // v0.3.9: 내보내기(CSV·텍스트)에도 화면과 같은 입금 대조(미입력 / 입금 없음 확인(0원) / 분할 입금 합계)를 넣는다.
    final DepositLedger.Summary exportDeposit = DepositLedger.summarize(data.deposits,
        PayAdjustment.monthKey(payYear, payMonth), r.net, payFilter == null ? "" : payFilter,
        startDay, payPeriodModeFor(filterW));
    LinearLayout er1 = Views.actions(ex);
    Views.primaryButton(er1, "CSV 급여명세서 복사", () -> {
      String csv = PayStore.exportCsv(data, exportResult, exportTitle, exportDeposit);
      boolean copied = copyToClipboard(csv, "PayCal 급여명세서");
      toastCopied(copied, "CSV 급여명세서를 클립보드에 복사했습니다");
    });
    Views.button(er1, "CSV 파일로 저장", () -> {
      String csv = "\uFEFF" + PayStore.exportCsv(data, exportResult, exportTitle, exportDeposit);
      if (!stagePendingExport("csv", csv)) {
        pendingCsvText = csv;
      }
      Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("text/csv");
      // v0.0.8: 정산 내역 파일 제안 이름 — PayCal-summary-YYYY-MM.csv
      i.putExtra(Intent.EXTRA_TITLE, PayStore.summaryFileName(payYear, payMonth));
      try {
        startActivityForResult(i, REQ_CSV_SAVE);
      } catch (ActivityNotFoundException e) {
        // v0.0.7: 저장 화면을 열지 못하면 방금 캐시에 둔 대기 파일을 즉시 지운다(급여 데이터 잔류 방지).
        clearPendingExport();
        toast("파일 저장 화면을 열 수 없습니다");
      }
    });
    LinearLayout erShare = Views.actions(ex);
    Views.button(erShare, "CSV 급여명세서 공유", () -> shareText("PayCal " + exportTitle,
        PayStore.exportCsv(data, exportResult, exportTitle, exportDeposit)));
    Views.button(erShare, "정산 내역 텍스트 공유", () -> shareText("PayCal " + exportTitle,
        PayStore.exportSummaryText(data, exportResult, exportTitle, exportDeposit)));
    Views.divider(ex);
    LinearLayout erText = Views.actions(ex);
    Views.primaryButton(erText, "정산 내역 텍스트 복사", () -> {
      String text = PayStore.exportSummaryText(data, exportResult, exportTitle, exportDeposit);
      boolean copied = copyToClipboard(text, "PayCal 정산 내역");
      toastCopied(copied, "정산 내역 텍스트를 클립보드에 복사했습니다");
    });
    Views.divider(ex);
    LinearLayout er2 = Views.actions(ex);
    Views.primaryButton(er2, "JSON 백업 복사", () -> {
      String json = PayStore.encode(data);
      // v0.5.0 감사: 복사에 성공했을 때만 백업 시각을 남긴다(예전에는 빈 값·실패에도 성공 토스트와 스탬프가 남았다).
      boolean copied = copyToClipboard(json, "PayCal 백업");
      if (!copied) {
        toast("복사할 내용이 없거나 클립보드에 복사하지 못했습니다");
        return;
      }
      toast("JSON 백업을 클립보드에 복사했습니다");
      // v0.1.7: 마지막 JSON 백업 시각·건수를 카드에 남긴다.
      rememberBackupStamp();
      if (alive()) render();
    });
    Views.button(er2, "JSON 백업 파일 저장", () -> {
      String json = PayStore.encode(data);
      if (!stagePendingExport("json", json)) {
        pendingJsonText = json;
      }
      Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("application/json");
      // v0.0.8: 백업 파일 제안 이름 — PayCal-backup-YYYYMMDD-HHmm.json
      i.putExtra(Intent.EXTRA_TITLE, PayStore.backupFileName(LocalDateTime.now()));
      try {
        startActivityForResult(i, REQ_JSON_SAVE);
      } catch (ActivityNotFoundException e) {
        clearPendingExport();
        toast("파일 저장 화면을 열 수 없습니다");
      }
    });
    LinearLayout er3 = Views.actions(ex);
    Views.button(er3, "JSON 백업 파일에서 복원", () -> {
      Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("*/*");
      try {
        startActivityForResult(i, REQ_JSON_OPEN);
      } catch (ActivityNotFoundException e) {
        toast("파일 선택 화면을 열 수 없습니다");
      }
    });
    Views.button(er3, "JSON 붙여넣어 복원", this::openPasteRestoreDialog);
    // v0.1.0: SAF 파일 저장 성공 안내 — 내보낸 근무지 수·근무 건수·템플릿 수(또는 CSV 근무 건수)를 카드에 남긴다.
    if (exportNotice != null && !exportNotice.isEmpty()) {
      Views.callout(ex, Views.Tone.SUCCESS, "파일로 저장했습니다", exportNotice);
    }
    // v0.1.7: 마지막 JSON 백업 시각·건수 — 백업을 한 번도 하지 않았거나 저장값이 깨졌으면 안내 문구.
    Views.caption(ex, BackupStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null)));
    // v0.1.9: 백업 시점 건수와 지금 근무지·근무·템플릿 수를 견주는 변경 감지 힌트 — 다르면 주의 색으로 강조한다.
    // v0.2.2: 건수가 같아도 내용(근무지·근무·템플릿의 메모·시급·시간 등)이 달라지면 지문(backupSignature)으로 잡아낸다.
    String backupHint = BackupStamp.changeHint(
        SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null),
        data.workplaces.size(), data.shifts.size(), data.templates.size(),
        PayStore.backupSignature(data));
    if (backupHint != null) {
      TextView backupHintView = Views.caption(ex, backupHint);
      if (backupHint.startsWith(BackupStamp.CHANGED_HINT)) backupHintView.setTextColor(ink(R.color.op_warning));
    }
    Views.caption(ex, "복원하면 지금 기기의 PayCal 데이터를 백업 내용으로 덮어씁니다. 복사·공유는 기기 안에서만 처리되며 외부로 자동 전송되지 않습니다.");

  }

  /** v0.1.7: JSON 백업 성공(클립보드 복사·파일 저장) 시각과 건수를 저장해 설정 카드에 보여 준다. v0.2.2: 내용 지문까지 함께 저장. */
  private void rememberBackupStamp() {
    if (data == null) return;
    appPrefs().edit().putString(BackupStamp.PREFS_KEY, BackupStamp.encode(
        System.currentTimeMillis(), data.workplaces.size(), data.shifts.size(), data.templates.size(),
        PayStore.backupSignature(data))).apply();
  }

  /**
   * v0.0.7: 최근 6개월 급여·근무시간 비교 + 연간 누적 미니 카드.
   * 현재 정산 월·정산 시작일·근무지 필터를 그대로 따르며 SUMMARY 구역의 작은 카드로만 붙는다.
   */
  private void addRecentMonthsCard(LinearLayout page, int anchorYear, int anchorMonth, int startDay, String filter) {
    Workplace filterW = filter == null || filter.isEmpty() ? null : data.workplace(filter);
    String periodMode = payPeriodModeFor(filterW);
    RecentMonths.Trend trend = PayPeriod.isPrev16(periodMode)
        ? RecentMonths.of(data.workplaces, data.shifts, startDay, periodMode, filter,
            anchorYear, anchorMonth, RecentMonths.DEFAULT_MONTHS)
        : RecentMonths.of(data.workplaces, data.shifts, startDay, filter,
        anchorYear, anchorMonth, RecentMonths.DEFAULT_MONTHS);
    LinearLayout card = Views.card(page);
    TextView head = textLabel(trend.title(), Views.CAPTION, R.color.op_text_secondary, true);
    head.setLetterSpacing(0.04f);
    card.addView(head);
    TextView annual = textLabel(trend.annualLine(), Views.BODY, R.color.op_text, true);
    annual.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
    alp.setMargins(0, dp(4), 0, 0);
    card.addView(annual, alp);
    TextView avg = textLabel(trend.averageLine(), Views.CAPTION, R.color.op_text_secondary, false);
    avg.setLineSpacing(0, 1.15f);
    card.addView(avg);
    if (!trend.hasRecord()) {
      Views.caption(card, "최근 6개월에 근무 기록이 없습니다. 근무를 기록하면 달마다 근무시간·실수령액과 지난달 대비 증감을 보여 줍니다.");
      return;
    }
    Views.divider(card);
    for (int i = 0; i < trend.months.size(); i++) {
      RecentMonths.Month m = trend.months.get(i);
      String delta = i > 0 ? RecentMonths.deltaCompact(trend.months.get(i - 1), m) : "—";
      LinearLayout row = horizontal();
      row.setGravity(Gravity.CENTER_VERTICAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(3), 0, dp(3));
      row.setLayoutParams(rlp);
      TextView mon = textLabel(m.shortLabel(anchorYear), 12, R.color.op_text_secondary, true);
      mon.setSingleLine(true);
      mon.setMinWidth(dp(44));
      row.addView(mon);
      TextView lineT = textLabel(m.compactLine(), 13, m.hasRecord() ? R.color.op_text : R.color.op_text_muted, m.hasRecord());
      lineT.setSingleLine(true);
      lineT.setEllipsize(TextUtils.TruncateAt.END);
      LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, -2, 1f);
      llp.setMargins(dp(8), 0, dp(6), 0);
      row.addView(lineT, llp);
      int tone = delta.startsWith("+") ? R.color.op_success : delta.startsWith("-") ? R.color.op_danger : R.color.op_text_muted;
      TextView dv = textLabel(delta, 11, tone, true);
      dv.setSingleLine(true);
      row.addView(dv);
      card.addView(row);
    }
    Views.caption(card, "정산 기간 기준 · 선택한 근무지 필터 적용. 증감은 직전 달과 비교한 실수령액 차이(+/-)입니다.");
  }

  /** v0.3.6: PERIOD TOTALS 카드 보기 모드 — "recent6"(최근 6개월) / "year"(연간 누적 요약). */
  private static final String PERIOD_VIEW_RECENT = "recent6";
  private static final String PERIOD_VIEW_YEAR = "year";

  /** v0.3.6: 알 수 없는 값·null은 최근 6개월 보기로 본다. */
  private static String normalizePeriodTotalsView(String raw) {
    return PERIOD_VIEW_YEAR.equals(raw) ? PERIOD_VIEW_YEAR : PERIOD_VIEW_RECENT;
  }

  /**
   * v0.3.5: 최근 6개월 누적 요약(PeriodTotals) — 총 근무시간·연장/야간/특근/공휴일 시간·세전/실수령 합계·월평균을
   * 전체와 근무지별로 보여 준다. 최근 6개월 추이 카드·입금 이력 카드와 겹치지 않게 합계 전용 섹션으로 둔다.
   * v0.3.6: [최근 6개월 | 연간] 전환 — 연간은 선택한 해의 12개 정산 월을 합산한 YearSummary를 보여 주고,
   * 근무지마다 정산 기간이 다를 때는 각 근무지의 기간으로 계산한 SplitPeriodTotals를 접이식으로 덧붙인다.
   * 360dp에서 긴 줄은 줄바꿈되도록 한 줄 고정(singleLine)을 쓰지 않는다.
   */
  private void buildPeriodTotalsCard(LinearLayout page, int anchorYear, int anchorMonth, int startDay,
      String periodMode, String filter) {
    section(page, "PERIOD TOTALS", "기간별 누적 요약",
        "최근 6개월 합계와 연간 누적(총 근무·연장/야간/특근·세전·세금/4대보험/추가 차감·실수령·실제 입금)을 전환해 봅니다.");
    LinearLayout card = Views.card(page);

    // v0.3.6: [최근 6개월 | 연간] 전환 — 두 내용 상자를 만들어 두고 표시만 바꾼다(선택은 필드에 남아 회전·재생성에도 유지).
    final boolean startInYear = PERIOD_VIEW_YEAR.equals(normalizePeriodTotalsView(periodTotalsView));
    final LinearLayout recentBox = new LinearLayout(this);
    recentBox.setOrientation(LinearLayout.VERTICAL);
    final LinearLayout yearBox = new LinearLayout(this);
    yearBox.setOrientation(LinearLayout.VERTICAL);
    // v0.4.1: 동심원 세그먼트 컨트롤 — 바깥 20dp − 패딩 4dp = 안쪽 알약 16dp.
    final LinearLayout toggleRow = Views.segmentedTrack(card);
    final TextView recentChip = Views.segmentedSegment(toggleRow, "최근 6개월", !startInYear, () -> {});
    final TextView yearChip = Views.segmentedSegment(toggleRow, "연간", startInYear, () -> {});
    recentChip.setContentDescription("최근 6개월 누적 요약" + (!startInYear ? " 선택됨" : ""));
    yearChip.setContentDescription("연간 누적 요약" + (startInYear ? " 선택됨" : ""));
    LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(-1, -2);
    trlp.setMargins(0, 0, 0, dp(8));
    card.addView(toggleRow, trlp);
    card.addView(recentBox, new LinearLayout.LayoutParams(-1, -2));
    card.addView(yearBox, new LinearLayout.LayoutParams(-1, -2));
    recentBox.setVisibility(startInYear ? View.GONE : View.VISIBLE);
    yearBox.setVisibility(startInYear ? View.VISIBLE : View.GONE);
    final boolean[] yearBuilt = {false};
    final Runnable buildYearBox = () -> {
      if (yearBuilt[0]) return;
      yearBuilt[0] = true;
      fillYearSummaryCard(yearBox, yearSummaryYear > 0 ? yearSummaryYear : anchorYear, startDay, periodMode, filter, anchorYear);
    };
    recentChip.setOnClickListener(v -> {
      if (PERIOD_VIEW_RECENT.equals(normalizePeriodTotalsView(periodTotalsView))) return;
      periodTotalsView = PERIOD_VIEW_RECENT;
      Views.styleSegment(recentChip, true);
      Views.styleSegment(yearChip, false);
      recentChip.setContentDescription("최근 6개월 누적 요약 선택됨");
      yearChip.setContentDescription("연간 누적 요약");
      recentBox.setVisibility(View.VISIBLE);
      yearBox.setVisibility(View.GONE);
    });
    yearChip.setOnClickListener(v -> {
      if (PERIOD_VIEW_YEAR.equals(normalizePeriodTotalsView(periodTotalsView))) return;
      periodTotalsView = PERIOD_VIEW_YEAR;
      Views.styleSegment(recentChip, false);
      Views.styleSegment(yearChip, true);
      recentChip.setContentDescription("최근 6개월 누적 요약");
      yearChip.setContentDescription("연간 누적 요약 선택됨");
      buildYearBox.run();
      recentBox.setVisibility(View.GONE);
      yearBox.setVisibility(View.VISIBLE);
    });
    if (startInYear) buildYearBox.run();

    // 최근 6개월 내용 — 기존 PeriodTotals (전환이 바꾸는 건 이 상자의 표시 여부뿐이다).
    fillRecentPeriodTotalsCard(recentBox, anchorYear, anchorMonth, startDay, periodMode, filter);

    // v0.3.6: 자체 벤치마크 발굴 — 근무지마다 정산 기간(시작일·프리셋)이 다를 때 각 근무지의 기간으로 따로 계산한 합계.
    SplitPeriodTotals.Summary split = SplitPeriodTotals.of(data.workplaces, data.shifts, data.adjustments,
        anchorYear, anchorMonth, filter);
    if (split.mixedPeriods) {
      LinearLayout splitBody = Views.disclosure(card, "근무지별 정산 기간으로 나눠 본 합계 (기간이 서로 다름)", "split_period_totals", false);
      TextView splitHead = textLabel(split.headline(), Views.BODY, R.color.op_text, true);
      splitHead.setLineSpacing(0, 1.15f);
      splitHead.setContentDescription(split.headline());
      splitBody.addView(splitHead);
      for (SplitPeriodTotals.Row row : split.rows) addSplitPeriodRow(splitBody, row);
      if (split.common != null) addSplitPeriodRow(splitBody, split.common);
      Views.caption(splitBody, split.note());
      Views.caption(splitBody, SplitPeriodTotals.CAPTION);
    }
  }

  /**
   * v0.3.6: PERIOD TOTALS 카드의 최근 6개월 내용(기존 v0.3.5 PeriodTotals) — 내용 상자(card)에 채운다.
   * 총 근무시간·연장/야간/특근/공휴일 시간·세전/실수령 합계·월평균을 전체와 근무지별로 보여 준다.
   */
  private void fillRecentPeriodTotalsCard(LinearLayout card, int anchorYear, int anchorMonth, int startDay,
      String periodMode, String filter) {
    PeriodTotals.Summary pt = PeriodTotals.of(data.workplaces, data.shifts, data.adjustments, startDay,
        periodMode, filter, anchorYear, anchorMonth, PeriodTotals.DEFAULT_MONTHS);
    TextView head = textLabel(pt.rangeLabel() + " · " + pt.scopeLine(), Views.CAPTION, R.color.op_text_secondary, true);
    head.setLineSpacing(0, 1.15f);
    card.addView(head);
    if (!pt.hasRecord()) {
      TextView hint = textLabel(PeriodTotals.EMPTY_HINT, Views.BODY, R.color.op_text_secondary, false);
      hint.setLineSpacing(0, 1.15f);
      card.addView(hint);
      Views.caption(card, PeriodTotals.CAPTION);
      return;
    }
    TextView hours = textLabel(pt.hoursHeadline(), Views.BODY, R.color.op_text, true);
    hours.setLineSpacing(0, 1.15f);
    hours.setContentDescription(pt.hoursHeadline());
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(0, dp(6), 0, 0);
    card.addView(hours, hlp);
    TextView money = textLabel(pt.moneyHeadline(), Views.BODY, R.color.op_text, true);
    money.setLineSpacing(0, 1.15f);
    money.setContentDescription(pt.moneyHeadline());
    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
    mlp.setMargins(0, dp(4), 0, 0);
    card.addView(money, mlp);

    LinearLayout row1 = horizontal();
    LinearLayout.LayoutParams r1p = new LinearLayout.LayoutParams(-1, -2);
    r1p.setMargins(0, dp(10), 0, 0);
    card.addView(row1, r1p);
    row1.addView(statCell("총 근무시간", PayRules.hoursLabel(pt.total.minutes)), new LinearLayout.LayoutParams(0, -2, 1f));
    row1.addView(statCell("월평균 실수령", PayRules.won(pt.total.averageNet()) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout row2 = horizontal();
    LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
    r2p.setMargins(0, dp(8), 0, 0);
    card.addView(row2, r2p);
    row2.addView(statCell("세전 합계", PayRules.won(pt.total.gross) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    row2.addView(statCell("실수령 합계", PayRules.won(pt.total.net) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));

    // 근무지별 누적은 접이식(기본 닫힘) — 360dp에서 이름·금액이 길면 줄바꿈한다.
    LinearLayout body = Views.disclosure(card, "근무지별 누적 보기", "period_totals_workplaces", false);
    if (pt.workplaces.isEmpty() && pt.common == null) {
      Views.caption(body, "근무지별로 나눌 기록이 없습니다.");
    }
    for (PeriodTotals.Bucket b : pt.workplaces) addPeriodTotalRow(body, b);
    if (pt.common != null) addPeriodTotalRow(body, pt.common);
    Views.caption(body, "근무지별 합계에는 그 근무지에 귀속된 추가 지급·차감만 들어가고, 공통 추가 지급·차감은 「공통」 줄에 따로 있습니다.");
    Views.caption(card, PeriodTotals.CAPTION);
  }

  /** v0.3.5: PeriodTotals 근무지별 한 칸 — 줄바꿈 허용(singleLine 없음). */
  private void addPeriodTotalRow(LinearLayout body, PeriodTotals.Bucket b) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(6), 0, 0);
    body.addView(box, lp);
    TextView name = textLabel(b.label(), Views.BODY, R.color.op_text, true);
    name.setLineSpacing(0, 1.15f);
    box.addView(name);
    TextView money = textLabel(b.hoursLine() + " · " + b.moneyLine() + " (기록 " + b.months + "개월)",
        Views.CAPTION, R.color.op_text_secondary, false);
    money.setLineSpacing(0, 1.15f);
    box.addView(money);
    TextView extra = textLabel(b.extraHoursLine(), Views.CAPTION, R.color.op_text_secondary, false);
    extra.setLineSpacing(0, 1.15f);
    box.addView(extra);
  }

  /**
   * v0.3.6: 연간 누적 요약(YearSummary) — 선택한 해의 1월~12월 정산 월을 합산해 총 근무·연장/야간/특근 시간·
   * 세전 합계·세금/4대보험/추가 차감·실수령 합계·실제 입금 기록 합계를 보여 준다.
   * 해 선택 화살표는 자료가 있는 해 범위 안에서만 움직이고, 360dp에서 긴 줄은 줄바꿈되도록 한 줄 고정을 쓰지 않는다.
   */
  private void fillYearSummaryCard(final LinearLayout box, int desiredYear, final int startDay,
      final String periodMode, final String filter, final int anchorYear) {
    box.removeAllViews();
    final int[] bounds = YearSummary.availableYears(data.workplaces, data.shifts, data.adjustments, data.deposits,
        filter, anchorYear, startDay, periodMode);
    final int year = Math.max(bounds[0], Math.min(bounds[1], YearSummary.normalizeYear(desiredYear)));
    yearSummaryYear = year;

    // 해 선택 줄: ‹ 2026년 › — 자료가 있는 해 범위 안에서만 움직인다.
    LinearLayout yearRow = horizontal();
    yearRow.setGravity(Gravity.CENTER_VERTICAL);
    final boolean canPrev = year > bounds[0];
    final boolean canNext = year < bounds[1];
    ImageButton prev = Views.iconButton(this, R.drawable.op_ic_chevron_left, "이전 해", () -> {
      if (year > bounds[0]) fillYearSummaryCard(box, year - 1, startDay, periodMode, filter, anchorYear);
    });
    prev.setEnabled(canPrev);
    prev.setAlpha(canPrev ? 1f : 0.3f);
    ImageButton next = Views.iconButton(this, R.drawable.op_ic_chevron_right, "다음 해", () -> {
      if (year < bounds[1]) fillYearSummaryCard(box, year + 1, startDay, periodMode, filter, anchorYear);
    });
    next.setEnabled(canNext);
    next.setAlpha(canNext ? 1f : 0.3f);
    yearRow.addView(prev);
    TextView yearLabel = textLabel(year + "년", Views.HEADING, R.color.op_text, true);
    yearLabel.setGravity(Gravity.CENTER);
    yearLabel.setContentDescription(year + "년 연간 누적 요약 · 이전 해와 다음 해로 이동");
    yearRow.addView(yearLabel, new LinearLayout.LayoutParams(0, -2, 1f));
    yearRow.addView(next);
    box.addView(yearRow);

    final YearSummary.Summary ys = YearSummary.of(data.workplaces, data.shifts, data.adjustments, data.deposits,
        startDay, periodMode, filter, year);
    TextView head = textLabel(ys.headline() + " · " + ys.rangeLabel(), Views.CAPTION, R.color.op_text_secondary, true);
    head.setLineSpacing(0, 1.15f);
    box.addView(head);
    if (!ys.hasRecord() && !ys.hasDepositRecord()) {
      TextView hint = textLabel(YearSummary.EMPTY_HINT, Views.BODY, R.color.op_text_secondary, false);
      hint.setLineSpacing(0, 1.15f);
      box.addView(hint);
      Views.caption(box, YearSummary.CAPTION);
      return;
    }
    TextView hours = textLabel(ys.hoursHeadline(), Views.BODY, R.color.op_text, true);
    hours.setLineSpacing(0, 1.15f);
    hours.setContentDescription(ys.hoursHeadline());
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(0, dp(6), 0, 0);
    box.addView(hours, hlp);
    TextView money = textLabel(ys.moneyHeadline(), Views.BODY, R.color.op_text, true);
    money.setLineSpacing(0, 1.15f);
    money.setContentDescription(ys.moneyHeadline());
    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
    mlp.setMargins(0, dp(4), 0, 0);
    box.addView(money, mlp);
    TextView dedLine = textLabel(ys.deductionLine(), Views.BODY, R.color.op_text_secondary, false);
    dedLine.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
    dlp.setMargins(0, dp(4), 0, 0);
    box.addView(dedLine, dlp);
    TextView depLine = textLabel(ys.depositLine(), Views.BODY, R.color.op_text_secondary, false);
    depLine.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams dplp = new LinearLayout.LayoutParams(-1, -2);
    dplp.setMargins(0, dp(2), 0, 0);
    box.addView(depLine, dplp);

    LinearLayout r1 = horizontal();
    LinearLayout.LayoutParams r1p = new LinearLayout.LayoutParams(-1, -2);
    r1p.setMargins(0, dp(10), 0, 0);
    box.addView(r1, r1p);
    r1.addView(statCell("총 근무시간", PayRules.hoursLabel(ys.minutes)), new LinearLayout.LayoutParams(0, -2, 1f));
    r1.addView(statCell("월평균 실수령", PayRules.won(ys.averageNet()) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout r2 = horizontal();
    LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
    r2p.setMargins(0, dp(8), 0, 0);
    box.addView(r2, r2p);
    r2.addView(statCell("세전 합계", PayRules.won(ys.gross) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    r2.addView(statCell("실수령 합계", PayRules.won(ys.net) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout r3 = horizontal();
    LinearLayout.LayoutParams r3p = new LinearLayout.LayoutParams(-1, -2);
    r3p.setMargins(0, dp(8), 0, 0);
    box.addView(r3, r3p);
    r3.addView(statCell("세금", PayRules.won(ys.tax) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    r3.addView(statCell("4대보험", PayRules.won(ys.insurance) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout r4 = horizontal();
    LinearLayout.LayoutParams r4p = new LinearLayout.LayoutParams(-1, -2);
    r4p.setMargins(0, dp(8), 0, 0);
    box.addView(r4, r4p);
    r4.addView(statCell("추가 차감", PayRules.won(ys.adjustDeduct) + "원"), new LinearLayout.LayoutParams(0, -2, 1f));
    r4.addView(statCell("실제 입금 합계", ys.hasDepositRecord() ? PayRules.won(ys.actualDeposit) + "원" : "—"), new LinearLayout.LayoutParams(0, -2, 1f));

    // 상세: 공제 항목별 + 월별 12달 (접이식, 기본 닫힘)
    LinearLayout detailBody = Views.disclosure(box, "연간 상세 보기 (공제 항목별 · 월별 내역)", "year_summary_detail", false);
    TextView dedDetail = textLabel(ys.deductionDetailLine(), Views.CAPTION, R.color.op_text_secondary, false);
    dedDetail.setLineSpacing(0, 1.15f);
    detailBody.addView(dedDetail);
    if (ys.hasDepositRecord()) {
      TextView depDetail = textLabel("실제 입금 기록 " + ys.depositMonths + "개월 · 합계 " + PayRules.won(ys.actualDeposit)
          + "원 · 예상 실수령 합계 " + PayRules.won(ys.depositExpectedNet) + "원과의 차이 "
          + YearSummary.signedWon(ys.depositDiff)
          + (ys.depositAbsent > 0 ? " · 입금 없음 확인(0원) " + ys.depositAbsent + "개월" : ""),
          Views.CAPTION, R.color.op_text_secondary, false);
      depDetail.setLineSpacing(0, 1.15f);
      detailBody.addView(depDetail);
    }
    for (YearSummary.Month m : ys.monthRows) {
      TextView line = textLabel(m.line(), Views.CAPTION,
          m.hasRecord || m.hasDeposit || m.confirmedAbsent ? R.color.op_text_secondary : R.color.op_text_muted, false);
      line.setLineSpacing(0, 1.15f);
      detailBody.addView(line);
    }
    Views.caption(detailBody, "근무·지급 기록이 없는 달은 빼고 합계합니다. 입금 기록만 있는 달은 입금 합계에만 들어갑니다.");

    // 복사: 기기 안에서만 만들고 버튼을 누를 때만 클립보드로 보낸다(새 권한·자동 전송 없음).
    LinearLayout copyActions = Views.actions(box);
    Views.primaryButton(copyActions, "연간 요약 텍스트 복사", () -> {
      boolean copied = copyToClipboard(ys.text(), "PayCal 연간 요약 " + year + "년");
      toastCopied(copied, year + "년 연간 요약 텍스트를 복사했습니다");
    });
    Views.button(copyActions, "연간 요약 CSV 복사", () -> {
      boolean copiedCsv = copyToClipboard(ys.csv(), "PayCal 연간 요약 " + year + "년 CSV");
      toastCopied(copiedCsv, year + "년 연간 요약 CSV를 복사했습니다");
    });
    Views.caption(box, YearSummary.CAPTION);
  }

  /** v0.3.6: SplitPeriodTotals 근무지 한 칸 — 줄바꿈 허용(한 줄 고정 없음). */
  private void addSplitPeriodRow(LinearLayout body, SplitPeriodTotals.Row row) {
    TextView line = textLabel(row.line(), Views.BODY,
        row.common ? R.color.op_text_secondary : R.color.op_text, true);
    line.setLineSpacing(0, 1.15f);
    line.setContentDescription(row.line());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(6), 0, 0);
    body.addView(line, lp);
  }

  /**
   * v0.3.3: 월간 근무표 텍스트 공유 카드 — 자체 벤치마크 발굴(ScheduleShare).
   * 정산 기간의 근무·휴무·휴가를 한 장짜리 근무표 글로 복사하거나 다른 앱으로 공유한다.
   */
  private void buildScheduleShareCard(LinearLayout page, final LocalDate from, final LocalDate toExclusive) {
    section(page, "SCHEDULE SHARE", "월간 근무표 텍스트 공유",
        "이 정산 기간의 근무·휴무·휴가를 한 장짜리 텍스트 근무표로 복사하거나 메신저로 공유합니다. 특근·야간·연장·공휴일·메모도 짧게 붙습니다.");
    LinearLayout card = Views.card(page);
    final String text = ScheduleShare.text(data, from, toExclusive, payFilter);
    String preview = ScheduleShare.preview(text, ScheduleShare.PREVIEW_CHARS);
    TextView previewView = textLabel(preview, Views.CAPTION, R.color.op_text_secondary, false);
    previewView.setLineSpacing(0, 1.15f);
    card.addView(previewView);
    LinearLayout row = Views.actions(card);
    Views.button(row, "근무표 복사", () -> {
      boolean copied = copyToClipboard(text, "PayCal 근무표");
      toastCopied(copied, "월간 근무표를 복사했습니다");
    });
    Views.button(row, "근무표 공유", () -> shareText("PayCal 근무표", text));
    Views.caption(card, "근무 기록이나 휴무·휴가를 바꾸면 이 근무표도 바로 갱신됩니다.");
  }

  /**
   * v0.0.8: 근무 기록 빠른 검색 카드. 검색어는 shiftSearchQuery에 담아 인스턴스 상태에 저장하고,
   * 결과는 입력할 때마다 이 카드 안에서만 새로 그린다(화면 전체를 다시 그리지 않아 입력칸 포커스가 유지된다).
   */
  private void buildShiftSearchSection(LinearLayout page, final LocalDate from, final LocalDate toExclusive) {
    section(page, "SEARCH", "근무 기록 검색 · 빠른 필터",
        "이 정산 기간(" + PayCycle.rangeLabel(from, toExclusive) + ")의 근무를 근무지 이름·메모·날짜로 찾거나, 전체·연장·특근·야간·휴무·휴가·메모 칩으로 바로 걸러 봅니다. 결과 합계(건수·시간·세전 추정액)를 한 줄로 보여 줍니다.");
    LinearLayout card = Views.card(page);
    // v0.3.3: 빠른 필터 칩 — 360dp에서도 가로 스크롤 안전(scrollRow + chipRow). 선택은 회전·재생성에도 유지.
    if (ShiftSearch.normalizeFilter(shiftSearchFilter).isEmpty()) shiftSearchFilter = ShiftSearch.FILTER_ALL;
    LinearLayout filterChips = chipRow();
    final String[] chipKeys = new String[ShiftSearch.filterCount()];
    final TextView[] chipViews = new TextView[ShiftSearch.filterCount()];
    for (int i = 0; i < ShiftSearch.filterCount(); i++) {
      final String key = ShiftSearch.filterKeyAt(i);
      final String label = ShiftSearch.filterLabelAt(i);
      TextView chip = choiceChip(label, key.equals(shiftSearchFilter), () -> {
        if (key.equals(shiftSearchFilter)) return;
        shiftSearchFilter = key;
        for (int k = 0; k < chipViews.length; k++) {
          if (chipViews[k] == null) continue;
          boolean on = chipKeys[k].equals(shiftSearchFilter);
          styleChoiceChip(chipViews[k], on);
          chipViews[k].setContentDescription(ShiftSearch.filterLabelAt(k) + " 필터" + (on ? " 선택됨" : ""));
        }
        refreshShiftSearchResults(from, toExclusive);
      });
      chipKeys[i] = key;
      chipViews[i] = chip;
      chip.setContentDescription(label + " 필터" + (key.equals(shiftSearchFilter) ? " 선택됨" : ""));
      filterChips.addView(chip);
    }
    LinearLayout.LayoutParams fclp = new LinearLayout.LayoutParams(-1, -2);
    fclp.setMargins(0, 0, 0, dp(4));
    card.addView(scrollRow(filterChips), fclp);
    shiftSearchEdit = field("근무지 이름·메모·날짜 (예: 카페, 대타, 12-10)", shiftSearchQuery, InputType.TYPE_CLASS_TEXT);
    shiftSearchEdit.setContentDescription("정산 기간 근무 기록 검색어");
    card.addView(shiftSearchEdit);
    LinearLayout actions = Views.actions(card);
    Views.button(actions, "검색어 지우기", () -> {
      if (shiftSearchEdit != null) shiftSearchEdit.setText("");
    });
    shiftSearchResults = new LinearLayout(this);
    shiftSearchResults.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(6), 0, 0);
    card.addView(shiftSearchResults, rlp);
    shiftSearchEdit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) {
        shiftSearchQuery = s == null ? "" : s.toString();
        refreshShiftSearchResults(from, toExclusive);
      }
    });
    refreshShiftSearchResults(from, toExclusive);
  }

  /** v0.0.8: 검색·빠른 필터 결과를 카드 안에서 다시 그린다. 결과를 누르면 그 날짜 상세(수정·삭제)가 열린다. */
  private void refreshShiftSearchResults(LocalDate from, LocalDate toExclusive) {
    if (shiftSearchResults == null) return;
    shiftSearchResults.removeAllViews();
    ShiftSearch.Result res = ShiftSearch.search(data, from, toExclusive, payFilter, shiftSearchQuery, shiftSearchFilter);
    if (res.hasHits()) {
      // v0.0.9: 결과 합계(건수·시간·세전 추정액)를 한 줄 배지로 보여 주고, 기준·최저임금 참고 캡션을 붙인다.
      TextView badge = tag(res.summary(), R.color.op_text, R.color.op_choice_fill);
      badge.setSingleLine(false);
      badge.setLineSpacing(0, 1.15f);
      shiftSearchResults.addView(badge);
      TextView note = textLabel(res.estimateNote() + " · " + res.minWageNote(), Views.CAPTION,
          R.color.op_text_secondary, false);
      note.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
      nlp.setMargins(0, dp(4), 0, dp(2));
      shiftSearchResults.addView(note, nlp);
    } else {
      TextView msg = textLabel(res.message(), Views.CAPTION,
          R.color.op_text_secondary, res.isActive());
      msg.setLineSpacing(0, 1.15f);
      shiftSearchResults.addView(msg);
    }
    for (final ShiftSearch.Hit hit : res.hits) {
      LinearLayout row = horizontal();
      row.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 12));
      row.setPadding(dp(10), dp(8), dp(10), dp(8));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(3), 0, dp(3));
      row.setLayoutParams(lp);
      int color = hit.workplace == null ? ink(R.color.op_text_muted) : Workplace.Colors.colorOf(hit.workplace.color);
      row.addView(colorBar(hit.shift.absent ? ink(R.color.op_danger) : color, 4, 30), new LinearLayout.LayoutParams(dp(4), dp(30)));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(dp(10), 0, dp(6), 0);
      row.addView(words, wlp);
      TextView name = textLabel(hit.workplaceName(), Views.BODY, R.color.op_text, true);
      name.setSingleLine(true);
      name.setEllipsize(TextUtils.TruncateAt.END);
      words.addView(name);
      TextView line = textLabel(hit.line(), Views.CAPTION, R.color.op_text_secondary, false);
      line.setLineSpacing(0, 1.15f);
      words.addView(line);
      // v0.1.2: 검색 결과에서도 날짜 상세를 거치지 않고 바로 [수정]으로 고칠 수 있게 한다.
      Button editHit = smallButton("수정", true, () -> openShiftEditor(hit.shift, hit.shift.date));
      editHit.setContentDescription(hit.workplaceName() + " " + hit.line() + " 수정");
      LinearLayout.LayoutParams ehlp = new LinearLayout.LayoutParams(-2, -2);
      ehlp.setMargins(dp(8), 0, 0, 0);
      row.addView(editHit, ehlp);
      row.setContentDescription(hit.accessibilityLabel());
      row.setClickable(true);
      row.setFocusable(true);
      row.setOnClickListener(v -> showDayDialog(hit.date));
      shiftSearchResults.addView(row);
    }
    // v0.3.3: '전체'·'휴무·휴가' 필터에서 함께 모은 휴무·휴가 기록(LeaveEntry) — [수정]으로 바로 고친다.
    for (final ShiftSearch.LeaveHit lh : res.leaveHits) {
      LinearLayout row = horizontal();
      row.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 12));
      row.setPadding(dp(10), dp(8), dp(10), dp(8));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(3), 0, dp(3));
      row.setLayoutParams(lp);
      int color = lh.workplace == null ? ink(R.color.op_text_muted) : Workplace.Colors.colorOf(lh.workplace.color);
      row.addView(colorBar(color, 4, 30), new LinearLayout.LayoutParams(dp(4), dp(30)));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(dp(10), 0, dp(6), 0);
      row.addView(words, wlp);
      TextView name = textLabel(lh.workplaceName(), Views.BODY, R.color.op_text, true);
      name.setSingleLine(true);
      name.setEllipsize(TextUtils.TruncateAt.END);
      words.addView(name);
      TextView line = textLabel(lh.line(), Views.CAPTION, R.color.op_text_secondary, false);
      line.setLineSpacing(0, 1.15f);
      words.addView(line);
      Button editLeave = smallButton("수정", true, () -> openLeaveEntryEditor(lh.leave, lh.date, "leave"));
      editLeave.setContentDescription(lh.workplaceName() + " " + lh.line() + " 수정");
      LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
      elp.setMargins(dp(8), 0, 0, 0);
      row.addView(editLeave, elp);
      row.setContentDescription(lh.accessibilityLabel());
      row.setClickable(true);
      row.setFocusable(true);
      row.setOnClickListener(v -> showDayDialog(lh.date));
      shiftSearchResults.addView(row);
    }
  }

  private LinearLayout detailRow(String label, String sub, long amount, boolean strong) {
    LinearLayout row = horizontal();
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(3), 0, dp(3));
    row.setLayoutParams(rlp);
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
    wlp.setMargins(0, 0, dp(10), 0);
    row.addView(words, wlp);
    words.addView(textLabel(label, Views.BODY, strong ? R.color.op_text : R.color.op_text_secondary, strong));
    if (sub != null && !sub.isEmpty()) {
      TextView s = textLabel(sub, 11, R.color.op_text_muted, false);
      s.setLineSpacing(0, 1.12f);
      words.addView(s);
    }
    // v0.4.1: 우측 정렬 tabular-nums 금액 + 아래 1dp 얇은 구분선만.
    TextView amt = textLabel(PayRules.won(amount) + "원", strong ? Views.HEADING : Views.BODY, R.color.op_text, strong);
    amt.setSingleLine(true);
    amt.setGravity(Gravity.END);
    Views.tabular(amt);
    row.addView(amt);
    row.setPadding(0, dp(6), 0, dp(8));
    GradientDrawable base = new GradientDrawable();
    base.setColor(0x00000000);
    GradientDrawable hairline = new GradientDrawable();
    hairline.setColor(ink(R.color.op_outline));
    LayerDrawable underline = new LayerDrawable(new android.graphics.drawable.Drawable[] {base, hairline});
    underline.setLayerGravity(1, Gravity.BOTTOM);
    underline.setLayerHeight(1, Math.max(1, dp(1)));
    row.setBackground(underline);
    return row;
  }

  private LinearLayout weekTableHeader() {
    LinearLayout row = horizontal();
    row.addView(tableCell("주차", 0.9f, true));
    row.addView(tableCell("기간", 1.3f, true));
    row.addView(tableCell("근무", 0.8f, true));
    row.addView(tableCell("15h", 0.6f, true));
    row.addView(tableCell("개근", 0.6f, true));
    row.addView(tableCell("주휴수당", 1.3f, true));
    return row;
  }

  private TextView tableCell(String s, float weight, boolean header) {
    TextView t = new TextView(this);
    t.setText(s);
    Views.pageText(t, 11);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(header ? R.color.op_text_muted : R.color.op_text));
    t.setGravity(header ? Gravity.CENTER : Gravity.END);
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, weight));
    return t;
  }

  /** v0.0.5: 주차 표 아래 붙는 판정·안내 줄(줄바꿈 가능). */
  private TextView weekNote(String text) {
    TextView t = textLabel("  " + text, 12, R.color.op_text_secondary, false);
    t.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(dp(2), dp(2), dp(2), dp(2));
    t.setLayoutParams(lp);
    return t;
  }

  /**
   * 주차 표 한 줄. v0.0.5: 근무가 없는 주(anyShift=false)는 개근 X(빨강)가 아니라 —로 표시한다.
   * v0.1.2: onClick이 있으면 줄 전체를 누를 수 있다(그 주 근무 목록으로 이동).
   */
  private LinearLayout weekRow(String week, String period, String hours, boolean met15, boolean full, long allowance, boolean subRow, boolean anyShift, final Runnable onClick) {
    LinearLayout row = horizontal();
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, dp(4), 0, dp(4));
    row.setLayoutParams(rlp);
    TextView c1 = tableCell(week, 1.1f, false);
    c1.setGravity(Gravity.START);
    c1.setTextColor(ink(subRow ? R.color.op_text_secondary : R.color.op_text));
    row.addView(c1);
    row.addView(tableCell(period, 1.3f, false));
    row.addView(tableCell(hours, 0.8f, false));
    TextView c4 = tableCell(!anyShift ? "—" : (met15 ? "O" : "X"), 0.6f, false);
    c4.setGravity(Gravity.CENTER);
    c4.setTextColor(ink(met15 ? R.color.op_success : R.color.op_text_muted));
    c4.setTypeface(Views.medium());
    row.addView(c4);
    TextView c5 = tableCell(!anyShift ? "—" : (full ? "O" : "X"), 0.6f, false);
    c5.setGravity(Gravity.CENTER);
    c5.setTextColor(ink(!anyShift ? R.color.op_text_muted : (full ? R.color.op_success : R.color.op_danger)));
    c5.setTypeface(Views.medium());
    row.addView(c5);
    row.addView(tableCell(PayRules.won(allowance), 1.3f, false));
    if (onClick != null) {
      row.setClickable(true);
      row.setFocusable(true);
      row.setOnClickListener(v -> onClick.run());
      row.setContentDescription(week + (period.isEmpty() ? "" : " " + period) + " 근무 고치기");
    }
    return row;
  }

  /**
   * v0.1.2: 주별 주휴수당 표에서 한 주의 [수정] 버튼·줄을 누르면 그 주의 근무를 날짜·시간과 함께
   * 보여 주고, 각 근무의 [수정]으로 날짜·시각 피커가 있는 근무 수정 창을 바로 연다.
   */
  private void showWeekShiftsDialog(final int weekIndex, final LocalDate start, final LocalDate endInclusive) {
    if (!alive()) return;
    List<Shift> list = new ArrayList<>();
    for (Shift s : data.shifts) {
      if (s == null) continue;
      LocalDate d = parseDateInput(s.date);
      if (d == null) continue;
      if (d.isBefore(start) || d.isAfter(endInclusive)) continue;
      list.add(s);
    }
    list.sort((a, b) -> {
      int c = a.date.compareTo(b.date);
      return c != 0 ? c : Integer.compare(a.startMin, b.startMin);
    });
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, weekIndex + "주차 · " + start.getMonthValue() + "/" + start.getDayOfMonth() + "~"
        + endInclusive.getMonthValue() + "/" + endInclusive.getDayOfMonth() + " 근무 " + list.size()
        + "건. [수정]을 누르면 날짜·시각을 바로 고칩니다.");
    if (list.isEmpty()) Views.body(content, "이 주에는 근무 기록이 없습니다.");
    for (final Shift s : list) {
      final Workplace w = data.workplace(s.workplaceId);
      LinearLayout row = horizontal();
      row.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 12));
      row.setPadding(dp(10), dp(8), dp(10), dp(8));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(3), 0, dp(3));
      row.setLayoutParams(lp);
      int color = w == null ? ink(R.color.op_text_muted) : Workplace.Colors.colorOf(w.color);
      row.addView(colorBar(s.absent ? ink(R.color.op_danger) : color, 4, 30), new LinearLayout.LayoutParams(dp(4), dp(30)));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(dp(10), 0, dp(6), 0);
      row.addView(words, wlp);
      words.addView(textLabel(DateTimeInput.dateLabel(s.date) + " · " + (w == null ? "알 수 없는 근무지" : w.name),
          Views.BODY, s.absent ? R.color.op_danger : R.color.op_text, true));
      String sub = s.timeLabel() + " · " + (s.absent ? "결근" : PayRules.hoursLabel(s.workedMinutes()))
          + (s.memo != null && !s.memo.isEmpty() ? " · " + s.memo : "");
      words.addView(textLabel(sub, Views.CAPTION, R.color.op_text_secondary, false));
      Button edit = smallButton("수정", true, () -> openShiftEditor(s, s.date));
      edit.setContentDescription(DateTimeInput.dateLabel(s.date) + " " + s.timeLabel() + " 근무 수정");
      LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
      elp.setMargins(0, 0, dp(8), 0);
      row.addView(edit, elp);
      row.addView(smallButton("삭제", false, () -> confirmDeleteShift(s)));
      content.addView(row);
    }
    showFormDialog(weekIndex + "주차 근무", content, "닫기", null, null, null, false);
  }

  private void openPasteRestoreDialog() {
    openPasteRestoreDialog(null);
  }

  /** v0.0.9: prefill을 주면 클립보드 대신 그 글자(테마 전환 재그리기용으로 입력칸에 있던 초안)로 채운다. */
  private void openPasteRestoreDialog(String prefill) {
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, "백업 JSON을 아래에 붙여넣고 [복원]을 누르세요. 지금 데이터를 덮어씁니다. 복원 전에 BOM·스키마·손상된 줄을 먼저 검사합니다.");
    final EditText edit = new EditText(this);
    edit.setHint("{\"schema\":\"paycal.v1\", ...}");
    Views.controlText(edit, 13);
    edit.setTextColor(ink(R.color.op_text));
    edit.setHintTextColor(ink(R.color.op_text_muted));
    edit.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 12));
    edit.setPadding(dp(12), dp(10), dp(12), dp(10));
    edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    edit.setMinLines(4);
    edit.setMaxLines(8);
    if (prefill != null) {
      edit.setText(prefill);
    } else {
      String clip = readClipboard();
      if (clip != null && clip.contains("\"workplaces\"")) edit.setText(clip);
    }
    LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
    elp.setMargins(0, dp(10), 0, 0);
    content.addView(edit, elp);
    final TextView errorView = textLabel("", Views.CAPTION, R.color.op_danger, true);
    errorView.setLineSpacing(0, 1.15f);
    errorView.setVisibility(View.GONE);
    LinearLayout.LayoutParams errlp = new LinearLayout.LayoutParams(-1, -2);
    errlp.setMargins(0, dp(8), 0, 0);
    content.addView(errorView, errlp);
    Dialog dialog = showFormDialog("JSON 붙여넣어 복원", content, "복원", "취소", () -> {
      BackupValidator.Result res = BackupValidator.validate(edit.getText().toString());
      if (!res.ok) {
        errorView.setText("복원할 수 없습니다\n" + res.errorText());
        errorView.setVisibility(View.VISIBLE);
        return false;
      }
      errorView.setVisibility(View.GONE);
      applyRestoredBackup(res);
      return true;
    }, null, false);
    // v0.0.9: 야간/주간 모드가 바뀌어도 붙여넣던 JSON을 잃지 않게 입력칸 초안 그대로 다시 띄운다.
    if (dialog != null) {
      activeDialogRebuilder = () -> openPasteRestoreDialog(edit.getText().toString());
    }
  }

  /**
   * v0.0.4: 검증을 통과한 백업을 데이터에 반영한다. v0.0.6: 경고 유무와 상관없이 상세 요약 카드로 결과를 보여 준다.
   * v0.2.1: 복원 전 이 기기의 기록 수와 마지막 JSON 백업(BackupStamp) 건수를 견준 달라진 점을 요약에 붙인다.
   */
  private void applyRestoredBackup(BackupValidator.Result res) {
    // v0.2.1: data를 덮어쓰기 전에 이 기기에 있던 기록 수를 기억해 둔다(복원 뒤 달라진 점 계산용).
    // v0.2.2: 건수가 같아도 내용 차이를 알 수 있게 복원 전 내용 지문도 기억해 둔다.
    int beforeWorkplaces = data == null ? 0 : data.workplaces.size();
    int beforeShifts = data == null ? 0 : data.shifts.size();
    int beforeTemplates = data == null ? 0 : data.templates.size();
    String beforeSignature = data == null ? null : PayStore.backupSignature(data);
    data = res.data;
    // v0.1.0: 복원으로 데이터가 바뀌면 예전 내보내기 안내의 건수는 더 이상 맞지 않는다.
    exportNotice = null;
    saveData();
    if (data.workplaces.isEmpty()) activeWorkplaceId = "";
    else if (data.workplace(activeWorkplaceId) == null) activeWorkplaceId = data.workplaces.get(0).id;
    // v0.6.10 감사: 복원한 백업의 근무지가 보관 상태면 활성 근무지를 보관하지 않은 첫 근무지로 옮긴다.
    ensureActiveWorkplaceOpen();
    String summary = "백업을 복원했습니다 (근무지 " + data.workplaces.size() + " · 근무 " + data.shifts.size() + "건 · 템플릿 " + data.templates.size() + "개)";
    toast(summary);
    // v0.0.6: 복원 결과 상세 요약 카드 — 근무지·근무·템플릿 수와 건너뜀·보정 건수를 함께 보여 준다.
    StringBuilder msg = new StringBuilder(res.summaryText());
    // v0.2.1: 복원된 건수 + 이 기기의 이전 기록·마지막 JSON 백업과 달라진 점을 분명히 요약한다.
    // v0.2.2: 복원 전·뒤 내용 지문(beforeSignature·afterSignature)을 넘겨 건수가 같아도 내용 차이를 알린다.
    String afterSignature = PayStore.backupSignature(data);
    msg.append("\n\n").append(RestoreDelta.summaryBlock(
        beforeWorkplaces, beforeShifts, beforeTemplates,
        data.workplaces.size(), data.shifts.size(), data.templates.size(),
        SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null),
        beforeSignature, afterSignature,
        java.time.ZoneId.systemDefault()));
    if (res.hasWarnings()) msg.append("\n\n확인할 내용\n").append(res.warningText());
    showGlassDialog("백업 복원 완료", msg.toString(), "확인", null, null, null, false);
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent result) {
    super.onActivityResult(requestCode, resultCode, result);
    if (requestCode == REQ_CSV_SAVE) {
      finishPendingExport(resultCode, result, "csv");
      return;
    }
    if (requestCode == REQ_JSON_SAVE) {
      finishPendingExport(resultCode, result, "json");
      return;
    }
    if (requestCode == REQ_PAYSLIP_SAVE) {
      finishPendingPayslipExport(resultCode, result);
      return;
    }
    if (requestCode == REQ_JSON_OPEN) {
      if (resultCode == RESULT_OK && result != null && result.getData() != null) {
        restoreFromUri(result.getData());
      }
      return;
    }
    if (requestCode == REQ_SCAN_CAMERA) {
      // v0.1.5: 카메라가 쓴 cache/scans/capture.jpg는 읽은 뒤(성공·취소 무관) 바로 지워 사진 사본을 남기지 않는다.
      // 사진 바이트는 loadScanBitmapFromUri가 메모리·scan_photo.bin 사본으로 옮긴다.
      if (resultCode == RESULT_OK) {
        loadScanBitmapFromUri(ScanProvider.captureUri(this), "카메라로 촬영한 사진");
      }
      ScanProvider.clearCapture(this);
      return;
    }
    if (requestCode == REQ_SCAN_GALLERY) {
      if (resultCode == RESULT_OK && result != null && result.getData() != null) {
        loadScanBitmapFromUri(result.getData(), "갤러리에서 고른 사진");
      }
      return;
    }
  }

  /**
   * v0.0.6: SAF로 내보낼 글을 캐시 파일에 먼저 둔다. 저장 수락 창이 뜸 동안 앱이 종료·재생성돼도
   * 내용을 잃지 않게 하기 위함이며, 큰 백업을 Bundle에 담아 죽는 일도 막는다.
   */
  private boolean stagePendingExport(String kind, String text) {
    pendingExportKind = kind;
    pendingCsvText = null;
    pendingJsonText = null;
    // v0.3.1: 다른 종류의 내보내기를 시작하면 지난 PNG 대기 파일을 지운다.
    //noinspection ResultOfMethodCallIgnored
    new File(getCacheDir(), PENDING_PAYSLIP_FILE).delete();
    File f = new File(getCacheDir(), PENDING_EXPORT_FILE);
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(text.getBytes(StandardCharsets.UTF_8));
      out.getFD().sync();
      return true;
    } catch (Exception e) {
      //noinspection ResultOfMethodCallIgnored
      f.delete();
      return false;
    }
  }

  private String readPendingExport() {
    File f = new File(getCacheDir(), PENDING_EXPORT_FILE);
    if (!f.isFile()) return null;
    // v0.1.7: 검사 뒤 열기 사이에 링크로 바뀌는 TOCTOU를 막는다 — NOFOLLOW_LINKS로 연다.
    try (InputStream in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
      java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      int zeroReads = 0;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          if (++zeroReads > 64) return null;
          continue;
        }
        zeroReads = 0;
        bos.write(buf, 0, n);
      }
      return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    } catch (Exception e) {
      return null;
    }
  }

  private void clearPendingExport() {
    pendingExportKind = null;
    pendingCsvText = null;
    pendingJsonText = null;
    //noinspection ResultOfMethodCallIgnored
    new File(getCacheDir(), PENDING_EXPORT_FILE).delete();
    //noinspection ResultOfMethodCallIgnored
    new File(getCacheDir(), PENDING_PAYSLIP_FILE).delete();
  }

  /**
   * v0.0.9: SAF 대기 중이 아닐 때 cacheDir/pending_export.txt에 남은 파일(급여 데이터 포함)을 지운다.
   * 상태를 되살린 재생성·onResume·종료 어느 경로든 남은 대기 파일이 이어지지 않게 한다.
   * v0.3.1: PNG 대기 파일(pending_payslip.png)도 같은 규칙으로 정리한다.
   */
  private void cleanupStalePendingExport() {
    boolean pendingText = "csv".equals(pendingExportKind) || "json".equals(pendingExportKind);
    boolean pendingPng = "png".equals(pendingExportKind);
    if (!pendingText) {
      File f = new File(getCacheDir(), PENDING_EXPORT_FILE);
      if (f.exists()) {
        //noinspection ResultOfMethodCallIgnored
        f.delete();
      }
    }
    if (!pendingPng) {
      File png = new File(getCacheDir(), PENDING_PAYSLIP_FILE);
      if (png.exists()) {
        //noinspection ResultOfMethodCallIgnored
        png.delete();
      }
    }
  }

  /** v0.0.9: 재생성용 입력 초안 한 칸을 Bundle 안전 크기로 자른다. */
  private static String capDraft(String s) {
    if (s == null) return "";
    return s.length() > MAX_DRAFT_CHARS ? s.substring(0, MAX_DRAFT_CHARS) : s;
  }

  /**
   * v0.0.6: 파일 선택창이 돌려준 결과를 처리한다. 예전에는 화면 재생성으로 대기 글을 잃으면
   * 아무 안내 없이 저장이 건너뛰어졌다 → 대기 글이 없으면 사용자에게 실패를 분명히 알린다.
   */
  private void finishPendingExport(int resultCode, Intent result, String kind) {
    if (resultCode != RESULT_OK || result == null || result.getData() == null) {
      clearPendingExport();
      return;
    }
    String text = readPendingExport();
    if (text == null) text = "csv".equals(kind) ? pendingCsvText : pendingJsonText;
    if (text == null) {
      clearPendingExport();
      if (alive()) {
        toast("저장할 내용을 찾지 못했습니다. 다시 [파일로 저장]을 눌러 주세요");
      }
      return;
    }
    writeTextToUri(result.getData(), text, kind);
    clearPendingExport();
    // v0.1.0: 저장 성공 안내(exportNotice)를 EXPORT 카드에 남기려면 다시 그린다.
    if (exportNotice != null && alive()) render();
  }

  private void writeTextToUri(Uri uri, String text) {
    writeTextToUri(uri, text, null);
  }

  /**
   * v0.0.6: 파일 저장을 마치면 무엇이 몇 바이트·몇 건 저장됐는지 요약해 알린다(저장 결과 요약 카드).
   */
  private void writeTextToUri(Uri uri, String text, String kind) {
    byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
      if (os == null) throw new java.io.IOException("출력 스트림을 열 수 없습니다");
      os.write(bytes);
      os.flush();
      if (os instanceof java.io.FileOutputStream) {
        try {
          ((java.io.FileOutputStream) os).getFD().sync();
        } catch (Exception ignored) {
          // SAF 공급자가 실제 파일이 아니면 sync를 지원하지 않을 수 있다.
        }
      }
      String summary = exportSavedSummary(kind, bytes.length);
      // v0.1.7: JSON 백업 파일 저장 성공도 마지막 백업 시각·건수에 기록한다.
      if ("json".equals(kind)) rememberBackupStamp();
      // v0.1.0: 토스트는 금방 사라지므로 내보낸 근무 건수·근무지 수 요약을 EXPORT 카드 안내로도 남긴다.
      exportNotice = summary;
      toast(summary);
    } catch (Exception e) {
      // v0.1.8: 새 저장이 실패하면 앞선 성공 안내(exportNotice)를 남기지 않는다 — 카드가 계속
      // '파일로 저장했습니다'를 보여 주면 이번 저장이 성공한 것처럼 읽힌다.
      exportNotice = null;
      toast("저장 실패: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
      if (alive()) render();
    }
  }

  /** 저장 완료 요약 문구. 종류(kind)가 없으면 예전처럼 한 줄만. */
  private String exportSavedSummary(String kind, int bytes) {
    if ("json".equals(kind)) {
      return "JSON 백업을 저장했습니다 · " + PayRules.won(bytes) + "바이트 · 근무지 " + data.workplaces.size()
          + "개 · 근무 " + data.shifts.size() + "건 · 템플릿 " + data.templates.size() + "개";
    }
    if ("csv".equals(kind)) {
      return "CSV 급여명세서를 저장했습니다 · " + PayRules.won(bytes) + "바이트 · 근무 " + data.shifts.size() + "건 기준";
    }
    if ("png".equals(kind)) {
      return "예상 급여명세서 이미지를 저장했습니다 · " + PayRules.won(bytes) + "바이트";
    }
    return "파일을 저장했습니다 (" + PayRules.won(bytes) + "바이트)";
  }

  private void restoreFromUri(Uri uri) {
    try (InputStream is = getContentResolver().openInputStream(uri)) {
      if (is == null) throw new java.io.IOException("입력 스트림을 열 수 없습니다");
      // v0.1.5: 0바이트 read()에 EOF로 오인해 잘리거나 무한히 맴돌지 않도록 BackupValidator.readAll에 맡긴다
      // (일시적 0은 이어 읽고, 0바이트만 64번 넘게 주는 문서 제공자 스트림은 IOException으로 끝낸다).
      byte[] bytes = BackupValidator.readAll(is, BackupValidator.MAX_BYTES);
      String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
      // v0.0.4: 덮어쓰기 전에 사전 검증 — BOM·스키마·손상 줄·큰 파일을 상세 사유로 안내한다.
      BackupValidator.Result res = BackupValidator.validate(text);
      if (!res.ok) {
        showGlassDialog("복원할 수 없는 백업", res.errorText(), "확인", null, null, null, false);
        return;
      }
      applyRestoredBackup(res);
      render();
    } catch (RuntimeException | java.io.IOException e) {
      toast("복원 실패: " + (e.getMessage() == null ? "JSON 형식이 아닙니다" : e.getMessage()));
    }
  }

  // ================================================================ DOCUMENT SCAN (photo + text paste + confirm)

  private void onScanCamera() {
    Uri uri = ScanProvider.prepareCapture(this);
    if (uri == null) {
      toast("촬영 파일을 준비하지 못했습니다");
      return;
    }
    Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
    i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
    i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      startActivityForResult(i, REQ_SCAN_CAMERA);
    } catch (ActivityNotFoundException e) {
      toast("카메라 앱을 찾을 수 없습니다");
    }
  }

  private void onScanGallery() {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("image/*");
    try {
      startActivityForResult(i, REQ_SCAN_GALLERY);
    } catch (ActivityNotFoundException e) {
      toast("사진 선택 화면을 열 수 없습니다");
    }
  }

  private static byte[] readAllLimited(InputStream is, int maxBytes) throws java.io.IOException {
    // v0.1.5: 사진 스트림의 0바이트 read() 방어(일시적 0은 이어 읽고, 0만 반복하는 문서 제공자는 IOException).
    return ScanIntake.readLimited(is, maxBytes);
  }

  private void loadScanBitmapFromUri(Uri uri, String note) {
    scanMessageError = false;
    try (InputStream is = getContentResolver().openInputStream(uri)) {
      if (is == null) throw new java.io.IOException("사진을 열 수 없습니다");
      byte[] bytes = readAllLimited(is, 16 * 1024 * 1024);
      if (bytes.length == 0) throw new java.io.IOException("사진이 비어 있습니다");
      Bitmap bm = decodeScanBitmap(bytes);
      scanBitmap = bm;
      scanPhotoSeq++;
      writeScanCache(bytes);
      scanNote = note + " · " + Math.max(1, bytes.length / 1024) + " KB · " + bm.getWidth() + "×" + bm.getHeight();
      ocrStatus = null;
      ocrStatusError = false;
      scanMessage = "사진을 첨부했습니다. [사진 글자 읽기 (기기 안)]을 누르면 사진 속 글자를 읽어 확인 창에 채웁니다. 기기 기본 글자 추출로 복사한 글자는 [글자 붙여넣기로 자동 기입]으로 분석할 수 있습니다.";
    } catch (Exception e) {
      scanBitmap = null;
      scanPhotoSeq++;
      clearScanCache();
      scanNote = null;
      scanMessage = "사진을 불러오지 못했습니다: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
      scanMessageError = true;
    } catch (OutOfMemoryError oom) {
      scanBitmap = null;
      scanPhotoSeq++;
      clearScanCache();
      scanNote = null;
      scanMessage = "사진이 너무 커서 메모리가 부족합니다. 사진을 조금 작게 다시 찍어 보세요";
      scanMessageError = true;
    }
    render();
  }

  /** v0.1.4: 첨부 사진 임시 사본 파일(앱 전용 cacheDir). */
  private File scanCacheFile() {
    return new File(getCacheDir(), SCAN_CACHE_FILE);
  }

  /** v0.1.4: 첨부 사진 바이트를 앱 전용 cacheDir에 임시 사본으로 둔다(재생성 때 사진 되살리기). 실패는 무시. */
  private void writeScanCache(byte[] bytes) {
    File f = scanCacheFile();
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(bytes);
      out.getFD().sync();
    } catch (Exception e) {
      //noinspection ResultOfMethodCallIgnored
      f.delete();
    }
  }

  private void clearScanCache() {
    //noinspection ResultOfMethodCallIgnored
    scanCacheFile().delete();
  }

  /**
   * v0.1.4: 액티비티가 새로 만들어질 때(테마 전환 recreate·프로세스 재생성. 회전은 configChanges라
   * 재생성되지 않는다) 첨부해 둔 스캔 사진을 캐시 사본에서 되살린다. 사본이 없거나 깨졌으면 사진에
   * 딸린 안내(scanNote·scanMessage·ocrStatus)도 지워 사진 없는 화면에 남지 않게 한다.
   */
  private void restoreScanBitmapFromCache(boolean restoredState) {
    if (scanBitmap != null) return;
    File f = scanCacheFile();
    if (!restoredState || scanNote == null || scanNote.isEmpty()) {
      // 새로 시작했거나 되살릴 사진 안내가 없으면 이전 사진 사본은 남기지 않는다(심볼릭 링크·끊어진 링크도 포함).
      if (f.exists() || AppUpdater.isSymlink(f)) f.delete();
      return;
    }
    try {
      if (AppUpdater.isSymlink(f) || !f.isFile() || f.length() <= 0L || f.length() > 16L * 1024 * 1024) throw new java.io.IOException("no scan cache");
      byte[] bytes;
      try (InputStream in = java.nio.file.Files.newInputStream(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        bytes = readAllLimited(in, 16 * 1024 * 1024);
      }
      if (bytes.length == 0) throw new java.io.IOException("no scan cache");
      Bitmap bm = decodeScanBitmap(bytes);
      scanBitmap = bm;
      scanPhotoSeq++;
    } catch (Exception | OutOfMemoryError e) {
      scanBitmap = null;
      scanNote = null;
      scanMessage = null;
      scanMessageError = false;
      ocrStatus = null;
      ocrStatusError = false;
      //noinspection ResultOfMethodCallIgnored
      f.delete();
    }
  }

  /**
   * v0.1.3: 사진 바이트 → 화면·OCR용 Bitmap.
   * <ul>
   *   <li><b>EXIF 회전·반전 보정</b>: 세로로 찍은 명세표가 픽셀은 가로로 저장되고 EXIF Orientation 태그로만
   *       바로 선 경우, 그대로 OCR에 넣으면 90° 누운 글자를 읽어 인식률이 떨어졌다. PhotoOrientation으로
   *       방향을 풀어 픽셀 자체를 정상(세로) 자세로 만든다.</li>
   *   <li><b>OOM 방어</b>: 긴 변 1600px 이하로 샘플링하고, 디코드·회전 중 OutOfMemoryError가 나면 샘플을 두 배로
   *       키워 두 번 더 시도한다(앱이 죽지 않고 사진 첨부 오류로 안내).</li>
   * </ul>
   */
  private Bitmap decodeScanBitmap(byte[] bytes) throws java.io.IOException {
    BitmapFactory.Options bounds = new BitmapFactory.Options();
    bounds.inJustDecodeBounds = true;
    BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new java.io.IOException("사진 형식을 읽을 수 없습니다");
    int sample = 1;
    while ((bounds.outWidth / sample) > 1600 || (bounds.outHeight / sample) > 1600) sample *= 2;
    int orientation = readExifOrientation(bytes);
    for (int attempt = 0; attempt < 3; attempt++) {
      try {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        if (raw == null) throw new java.io.IOException("사진 형식을 읽을 수 없습니다");
        return applyExifOrientation(raw, orientation);
      } catch (OutOfMemoryError oom) {
        sample *= 2;
      }
    }
    throw new java.io.IOException("사진이 너무 커서 메모리가 부족합니다. 사진을 조금 작게 다시 찍어 보세요");
  }

  /** v0.1.3: 사진 바이트의 EXIF Orientation 태그(1~8). 읽지 못하면 1(정상). */
  private static int readExifOrientation(byte[] bytes) {
    try {
      android.media.ExifInterface exif = new android.media.ExifInterface(new java.io.ByteArrayInputStream(bytes));
      return PhotoOrientation.normalize(
          exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, PhotoOrientation.NORMAL));
    } catch (Throwable ignored) {
      return PhotoOrientation.NORMAL;
    }
  }

  /** v0.1.3: EXIF 방향을 Bitmap 픽셀에 반영한다(회전 뒤 반전 포함, 원본은 새 비트맵이 생기면 재활용). */
  private static Bitmap applyExifOrientation(Bitmap source, int orientation) {
    int o = PhotoOrientation.normalize(orientation);
    if (!PhotoOrientation.needsTransform(o)) return source;
    Matrix m = new Matrix();
    int degrees = PhotoOrientation.rotationDegrees(o);
    if (degrees != 0) m.postRotate(degrees);
    if (PhotoOrientation.mirrorAfterRotation(o)) m.postScale(-1, 1);
    try {
      Bitmap out = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), m, true);
      if (out != null && out != source) source.recycle();
      return out == null ? source : out;
    } catch (OutOfMemoryError e) {
      // 회전용 새 비트맵 메모리가 없으면 원본을 그대로 쓴다(앱은 계속 동작).
      return source;
    }
  }

  // ---- v0.1.1: 사진 글자 읽기 (온디바이스 Tesseract 기본 + 선택형 본인 Gemini API 키)

  private void onLocalOcrClick() {
    if (scanBitmap == null) {
      toast("먼저 사진을 촬영하거나 선택해 주세요");
      return;
    }
    if (ocrBusy) return;
    final Bitmap bm = scanBitmap;
    final int seq = scanPhotoSeq;
    final Context app = getApplicationContext();
    ocrBusy = true;
    ocrBusyMode = "local";
    ocrStatus = null;
    ocrStatusError = false;
    render();
    ocrExecutor.execute(() -> {
      String text = null;
      String error = null;
      try {
        text = LocalOcr.recognize(app, bm);
        if (text == null || text.trim().isEmpty()) {
          error = OcrSpec.EMPTY_TEXT_MESSAGE;
        }
      } catch (Throwable t) {
        error = LocalOcr.describeFailure(t);
      }
      final String fText = text;
      final String fError = error;
      main.post(() -> {
        if (!alive()) return;
        finishOcr(seq, "local", fText, fError);
      });
    });
  }

  private void onGeminiOcrClick() {
    if (scanBitmap == null) {
      toast("먼저 사진을 촬영하거나 선택해 주세요");
      return;
    }
    if (ocrBusy) return;
    final String key = OcrPrefs.loadGeminiKey(this);
    if (key == null) {
      toast("먼저 OCR 카드에서 본인 Gemini API 키를 저장해 주세요");
      return;
    }
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.body(content, "이 사진을 Google Gemini API(" + GeminiOcr.MODEL + ")로 보내 글자를 읽습니다.");
    Views.caption(content, "Gemini API 모드는 사진이 Google 서버로 전송되며, 저장한 본인 API 키의 사용량·요금이 적용됩니다. 급여명세서에는 이름·급여 같은 개인정보가 들어 있을 수 있으니 보내도 괜찮은 사진인지 확인하세요. 사진을 기기 밖으로 보내지 않으려면 [기기 안 OCR]을 쓰세요.");
    Dialog geminiDialog = showFormDialog("Gemini API로 사진 읽기", content, "사진 보내기", "취소", () -> {
      startGeminiOcr(key);
      return true;
    }, null, false);
    // v0.1.4: 야간/주간 모드가 바뀌어도 같은 확인 창을 새 팔레트로 다시 띄운다(사진은 바뀌지 않음).
    if (geminiDialog != null) {
      activeDialogRebuilder = this::onGeminiOcrClick;
    }
  }

  private void startGeminiOcr(final String key) {
    if (scanBitmap == null || ocrBusy) return;
    final Bitmap bm = scanBitmap;
    final int seq = scanPhotoSeq;
    ocrBusy = true;
    ocrBusyMode = "gemini";
    ocrStatus = null;
    ocrStatusError = false;
    render();
    ocrExecutor.execute(() -> {
      String text = null;
      String error = null;
      try {
        byte[] jpeg = LocalOcr.encodeJpeg(bm, 85);
        if (jpeg == null || jpeg.length == 0) throw new java.io.IOException("사진을 JPEG로 바꾸지 못했습니다");
        String b64 = android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP);
        GeminiOcr.Result r = GeminiOcr.recognize(key, b64);
        if (r.ok) {
          text = OcrSpec.sanitizeOcrText(r.text);
          if (text.trim().isEmpty()) error = OcrSpec.EMPTY_TEXT_MESSAGE;
        } else {
          error = r.error;
        }
      } catch (Throwable t) {
        // v0.1.6: 메모리 부족은 다른 OCR 경로와 같은 안내로, 그 밖의 예외는 키를 지운 상세 문장으로 보여 준다.
        if (t instanceof OutOfMemoryError) {
          error = OcrSpec.OOM_MESSAGE;
        } else {
          String msg = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
          error = "Gemini API 오류: " + GeminiOcr.redact(msg, key);
        }
      }
      final String fText = text;
      final String fError = error;
      main.post(() -> {
        if (!alive()) return;
        finishOcr(seq, "gemini", fText, fError);
      });
    });
  }

  /** OCR이 끝나면 안내를 남기고, 읽은 글자를 바로 DocumentParser로 넘겨 확인·수정 창을 연다. */
  private void finishOcr(int seq, String mode, String text, String error) {
    ocrBusy = false;
    ocrBusyMode = null;
    if (seq != scanPhotoSeq) {
      // 읽는 사이 사진이 바뀌었거나 지워졌으면 늦게 온 결과를 적용하지 않는다.
      render();
      return;
    }
    if (error != null || text == null || text.trim().isEmpty()) {
      ocrStatus = error == null ? OcrSpec.EMPTY_TEXT_MESSAGE : error;
      ocrStatusError = true;
      // v0.1.8: 사진 글자 읽기 실패도 '최근 문서 분석' 한 줄에 시각과 함께 남긴다.
      rememberScanStamp(ScanStamp.OUTCOME_OCR_FAILED, 0);
      render();
      toast(OcrSpec.DEFAULT_FAILURE_MESSAGE);
      return;
    }
    String engine = "gemini".equals(mode)
        ? "Gemini API(" + GeminiOcr.MODEL + ")" : "기기 안 OCR(Tesseract " + OcrSpec.LANG + ")";
    ocrStatus = engine + "로 글자 " + text.length() + "자를 읽었습니다. 확인 창에서 고친 뒤 [반영]을 누르면 저장됩니다.";
    ocrStatusError = false;
    dispatchOcrText(text);
  }

  /** v0.1.1: OCR 글자를 파서로 넘긴다. 파서가 값을 찾으면 확인·수정 창, 못 찾으면 글자 편집 창. */
  private void dispatchOcrText(String text) {
    DocumentParser.Parsed parsed = DocumentParser.parse(text);
    if (parsed.hasAny()) {
      // v0.1.8: 분석 성공(항목 수)을 스캔 탭 '최근 문서 분석' 줄에 남기고 카드를 다시 그린다.
      rememberScanStamp(ScanStamp.OUTCOME_OK, parsed.filledCount());
      render();
      showScanConfirmDialog(parsed);
    } else {
      rememberScanStamp(ScanStamp.OUTCOME_NO_FIELDS, 0);
      toast("문서 항목을 찾지 못했습니다. 읽은 글자를 확인·수정해 다시 분석해 주세요");
      render();
      openPasteScanDialog(text, false);
    }
  }

  /** v0.1.8: 문서 분석(사진 OCR·붙여넣기 분석) 결과를 시각과 함께 저장해 스캔 탭 카드에 한 줄로 보여 준다. */
  private void rememberScanStamp(int outcome, int fields) {
    appPrefs().edit().putString(ScanStamp.PREFS_KEY, ScanStamp.encode(
        System.currentTimeMillis(), outcome, fields)).apply();
  }

  private void openPasteScanDialog() {
    openPasteScanDialog(null);
  }

  /** @param prefill 다른 앱에서 공유받은 글자(없으면 현재 클립보드를 읽는다). */
  private void openPasteScanDialog(String prefill) {
    openPasteScanDialog(prefill, true);
  }

  /**
   * v0.0.9: allowClipboard=false면 prefill이 비어 있을 때 클립보드를 다시 읽지 않는다(테마 전환으로
   * 다시 띄울 때 사용자가 지워 둔 입력칸을 클립보드로 되살리지 않게).
   */
  private void openPasteScanDialog(String prefill, boolean allowClipboard) {
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, "급여명세서·근로계약서에서 복사한 글자를 그대로 붙여넣으세요. 사업장명·시급·월급·수당·공제·근무시간·요일·휴게시간·지급일을 찾아냅니다.");
    final EditText edit = new EditText(this);
    edit.setHint("예) 사업장명: ○○카페\n시급: 10,320원\n근무시간: 09:00~15:00\n근무요일: 월,화,수,목,금\n휴게시간: 30분");
    Views.controlText(edit, 14);
    edit.setTextColor(ink(R.color.op_text));
    edit.setHintTextColor(ink(R.color.op_text_muted));
    edit.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 12));
    edit.setPadding(dp(12), dp(10), dp(12), dp(10));
    edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    edit.setMinLines(6);
    edit.setMaxLines(12);
    edit.setGravity(Gravity.TOP);
    String clip = prefill != null && !prefill.trim().isEmpty()
        ? prefill : (allowClipboard ? readClipboard() : prefill);
    if (clip != null && clip.trim().length() >= 4) edit.setText(clip);
    LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
    elp.setMargins(0, dp(10), 0, 0);
    content.addView(edit, elp);
    Views.caption(content, "사진에서 읽었거나 기기 기본 글자 추출로 복사한 글자를 그대로 붙여넣으세요. 문서에 없는 값은 비워 두고 추측하지 않습니다.");
    Dialog dialog = showFormDialog("문서 글자 붙여넣기", content, "자동 분석", "취소", () -> {
      String text = edit.getText().toString();
      if (text.trim().length() < 4) {
        toast("문서 글자를 붙여넣어 주세요");
        return false;
      }
      DocumentParser.Parsed parsed = DocumentParser.parse(text);
      if (!parsed.hasAny()) {
        // v0.1.8: 붙여넣기 분석 실패도 '최근 문서 분석' 줄에 남긴다(창은 열어 둔 채 카드만 다시 그린다).
        rememberScanStamp(ScanStamp.OUTCOME_NO_FIELDS, 0);
        toast("문서에서 값을 찾지 못했습니다. 라벨(시급, 근무시간 등)과 함께 다시 넣어 보세요");
        render();
        return false;
      }
      rememberScanStamp(ScanStamp.OUTCOME_OK, parsed.filledCount());
      showScanConfirmDialog(parsed);
      return true;
    }, null, false);
    // v0.0.9: 야간/주간 모드가 바뀌어도 붙여넣던 문서 글자를 잃지 않게 입력칸 초안 그대로 다시 띄운다.
    if (dialog != null) {
      activeDialogRebuilder = () -> openPasteScanDialog(edit.getText().toString(), false);
    }
  }

  /** 문서에서 읽은 값을 사용자가 확인·수정한 뒤 반영하는 불투명 미리보기 다이얼로그. */
  private void showScanConfirmDialog(final DocumentParser.Parsed p) {
    showScanConfirmDialog(p, null);
  }

  /**
   * v0.1.4: draft를 주면 야간/주간 모드가 바뀌어 다이얼로그를 다시 그릴 때도 고치던 값(반영 대상·이름·
   * 시급·휴게·식대·정산일·지급일·공제·5인 이상·근무 시간·템플릿 저장)을 그대로 새 팔레트로 다시 연다.
   */
  private void showScanConfirmDialog(final DocumentParser.Parsed p, final Bundle draftIn) {
    // v0.4.6: 테마 전환·재생성으로 다시 열 때 입력 중 글자·오류를 되살린다.
    final Bundle draft = draftIn != null ? draftIn : takeFormDraft("scan");
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    TextView summary = new TextView(this);
    summary.setText(DocumentParser.summary(p));
    Views.controlText(summary, Views.CAPTION + 1);
    summary.setTypeface(Typeface.MONOSPACE);
    summary.setTextColor(ink(R.color.op_text_secondary));
    summary.setLineSpacing(0, 1.15f);
    summary.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 12));
    summary.setPadding(dp(12), dp(10), dp(12), dp(10));
    content.addView(summary);
    Views.caption(content, "문서에 없던 항목은 비워 두었습니다. 아래에서 고치거나 확인한 뒤 [반영]을 누르면 근무지 설정에 저장됩니다.");

    // 반영 대상
    content.addView(formLabel("반영 대상"));
    final String[] target = {"__new__"};
    if (draft != null && draft.getString("target") != null) target[0] = draft.getString("target");
    // v0.6.4 감사: 기본 반영 대상을 보관 목록의 첫 근무지가 아니라 활성 근무지(없으면 첫 근무지)로 고릅니다.
    else if (containsWorkplace(data.workplaces, activeWorkplaceId)) target[0] = activeWorkplaceId;
    else if (!data.workplaces.isEmpty()) target[0] = data.workplaces.get(0).id;
    if (!"__new__".equals(target[0]) && data.workplace(target[0]) == null) {
      target[0] = data.workplaces.isEmpty() ? "__new__"
          : (containsWorkplace(data.workplaces, activeWorkplaceId) ? activeWorkplaceId
              : data.workplaces.get(0).id);
    }
    final LinearLayout targetRow = chipRow();
    final List<TextView> targetChips = new ArrayList<>();
    for (final Workplace w : data.workplaces) {
      final String wid = w.id;
      TextView chip = choiceChip(w.name, wid.equals(target[0]), () -> {
        target[0] = wid;
        for (int i = 0; i < targetChips.size(); i++) {
          String cid = i < data.workplaces.size() ? data.workplaces.get(i).id : "__new__";
          restyleChip(targetChips.get(i), cid.equals(target[0]));
        }
      });
      targetChips.add(chip);
      targetRow.addView(chip);
    }
    final TextView[] newChipRef = new TextView[1];
    final TextView newChip = choiceChip("새 근무지로 추가", target[0].equals("__new__"), () -> {
      target[0] = "__new__";
      for (int i = 0; i < targetChips.size(); i++) restyleChip(targetChips.get(i), false);
      if (newChipRef[0] != null) restyleChip(newChipRef[0], true);
    });
    newChipRef[0] = newChip;
    targetChips.add(newChip);
    targetRow.addView(newChip);
    content.addView(scrollRow(targetRow), new LinearLayout.LayoutParams(-1, -2));

    Workplace base = data.workplace(target[0]);
    content.addView(formLabel("근무지 이름"));
    String dName = draft == null ? null : draft.getString("name");
    final EditText nameEdit = field("근무지 이름", dName != null ? dName : (p.workplaceName != null ? p.workplaceName : (base != null ? base.name : "새 근무지")), InputType.TYPE_CLASS_TEXT);
    content.addView(nameEdit);

    content.addView(formLabel("시급 (원)"));
    String dWage = draft == null ? null : draft.getString("wage");
    final EditText wageEdit = field("10320", dWage != null ? dWage : String.valueOf(p.hourlyWage != null ? p.hourlyWage : (base != null ? base.hourlyWage : PayRules.minWageForYear(year))), InputType.TYPE_CLASS_NUMBER);
    content.addView(wageEdit);
    // v0.4.6: 스캔 확인 창의 시급·식대도 금액 상한 초과·음수·비숫자를 인라인 오류로 알리고 반영을 막는다.
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(content, wageEdit, MoneyInput.STEPS_HOURLY);
    final MoneyCheck scanWageCheck = attachMoneyCheck(content, wageEdit, 1L, PayStore.MAX_HOURLY_WAGE, "시급", false);
    final TextView wageNotice = textLabel("", Views.CAPTION, R.color.op_warning, false);
    LinearLayout.LayoutParams wnlp = new LinearLayout.LayoutParams(-1, -2);
    wnlp.setMargins(dp(2), dp(4), 0, 0);
    content.addView(wageNotice, wnlp);
    final Runnable refreshWarn = () -> {
      String warn = PayRules.minWageWarning(year, scanWageCheck.valueOrZero());
      wageNotice.setText(warn == null ? "" : "안내: " + warn + " (" + PayRules.minWageBasisYear(year) + "년 기준)");
    };
    refreshWarn.run();
    LinearLayout quickWage = chipRow();
    quickWage.addView(choiceChip("2026 최저 10,320원", false, () -> {
      wageEdit.setText(String.valueOf(PayRules.MIN_WAGE_2026));
      refreshWarn.run();
    }));
    quickWage.addView(choiceChip("2027 최저 10,700원", false, () -> {
      wageEdit.setText(String.valueOf(PayRules.MIN_WAGE_2027));
      refreshWarn.run();
    }));
    content.addView(scrollRow(quickWage), new LinearLayout.LayoutParams(-1, -2));
    wageEdit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { refreshWarn.run(); }
    });

    content.addView(formLabel("휴게시간 (분)"));
    String dBreak = draft == null ? null : draft.getString("break");
    final EditText breakEdit = field("0", dBreak != null ? dBreak : String.valueOf(p.breakMinutes != null ? p.breakMinutes : (base != null ? base.breakMinutes : 0)), InputType.TYPE_CLASS_NUMBER);
    content.addView(breakEdit);
    final NumberCheck scanBreakCheck = attachNumberCheck(content, breakEdit, 0, 600, "휴게시간(분)", true);

    content.addView(formLabel("식대·수당 (원/출근일, 선택)"));
    String dMeal = draft == null ? null : draft.getString("meal");
    final EditText mealEdit = field("0", dMeal != null ? dMeal : String.valueOf(p.mealAllowance != null ? p.mealAllowance : (base != null ? base.mealAllowance : 0)), InputType.TYPE_CLASS_NUMBER);
    content.addView(mealEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(content, mealEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck scanMealCheck = attachMoneyCheck(content, mealEdit, 0L, PayStore.MAX_ALLOWANCE, "식대·수당", true);
    if (p.mealAllowance != null) {
      Views.caption(content, "명세서의 식대·수당은 월 합계일 수 있습니다. PayCal은 출근일당 금액으로 계산하니 1일 금액인지 확인하세요.");
    }

    content.addView(formLabel("정산 시작일 (1~28)"));
    String dStartDay = draft == null ? null : draft.getString("startDay");
    final EditText startDayEdit = field("1", dStartDay != null ? dStartDay : String.valueOf(p.payStartDay != null ? p.payStartDay : (base != null ? base.payStartDay : 1)), InputType.TYPE_CLASS_NUMBER);
    content.addView(startDayEdit);
    final NumberCheck scanStartDayCheck = attachNumberCheck(content, startDayEdit, 1, 28, "정산 시작일", false);

    content.addView(formLabel("급여 지급일 (1~31, 비우면 미설정)"));
    int initialPayDay = p.payDay != null ? p.payDay : (base != null ? base.payDay : 0);
    String dPayDay = draft == null ? null : draft.getString("payDay");
    final EditText payDayEdit = field("예: 10", dPayDay != null ? dPayDay : (initialPayDay > 0 ? String.valueOf(initialPayDay) : ""), InputType.TYPE_CLASS_NUMBER);
    content.addView(payDayEdit);
    final NumberCheck scanPayDayCheck = attachNumberCheck(content, payDayEdit, 0, 31, "급여 지급일", true);

    content.addView(formLabel("세금·공제 방식"));
    String dTax = draft == null ? null : draft.getString("taxMode");
    final String[] taxMode = {PayRules.normalizeTaxMode(dTax != null ? dTax : (p.taxMode != null ? p.taxMode : (base != null ? base.taxMode : PayRules.TAX_NONE)))};
    final LinearLayout taxRow = chipRow();
    final String[] taxKeys = {PayRules.TAX_NONE, PayRules.TAX_FREELANCE, PayRules.TAX_INSURANCE};
    final String[] taxLabels = {"공제 없음", "3.3%", "4대보험"};
    final List<TextView> taxChips = new ArrayList<>();
    for (int i = 0; i < taxKeys.length; i++) {
      final String key = taxKeys[i];
      TextView chip = choiceChip(taxLabels[i], key.equals(taxMode[0]), () -> {
        taxMode[0] = key;
        for (int k = 0; k < taxChips.size(); k++) restyleChip(taxChips.get(k), taxKeys[k].equals(taxMode[0]));
      });
      taxChips.add(chip);
      taxRow.addView(chip);
    }
    content.addView(scrollRow(taxRow), new LinearLayout.LayoutParams(-1, -2));

    final boolean[] fivePlus = {draft != null ? draft.getBoolean("fivePlus", p.fivePlus != null ? p.fivePlus : (base != null && base.fivePlus)) : (p.fivePlus != null ? p.fivePlus : (base != null && base.fivePlus))};
    Views.toggleRow(content, "상시 5인 이상 사업장", "연장·야간·휴일 가산(50%) 적용", fivePlus[0], (buttonView, isChecked) -> fivePlus[0] = isChecked);

    // v0.1.3: OCR·문서가 읽은 근무 시간을 버튼형 시간 피커로 바로 고쳐 템플릿에 저장한다.
    content.addView(formLabel("근무 시간 (템플릿에 저장 · 누르면 시/분 선택)"));
    LinearLayout scanTimeRow = new LinearLayout(this);
    scanTimeRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout scanLeft = new LinearLayout(this);
    scanLeft.setOrientation(LinearLayout.VERTICAL);
    scanLeft.addView(formLabel("시작"));
    final Button scanStartEdit = timePickerField(p.startMin != null ? DateTimeInput.timeLabel(p.startMin) : "09:00", DateTimeInput.DEFAULT_START_MIN);
    if (draft != null && draft.getString("scanStart") != null) {
      setTimePickerValue(scanStartEdit, DateTimeInput.timeOr(draft.getString("scanStart"), DateTimeInput.DEFAULT_START_MIN));
    }
    scanLeft.addView(scanStartEdit);
    LinearLayout scanRight = new LinearLayout(this);
    scanRight.setOrientation(LinearLayout.VERTICAL);
    scanRight.addView(formLabel("종료"));
    final Button scanEndEdit = timePickerField(p.endMin != null ? DateTimeInput.timeLabel(p.endMin) : "15:00", DateTimeInput.DEFAULT_END_MIN);
    if (draft != null && draft.getString("scanEnd") != null) {
      setTimePickerValue(scanEndEdit, DateTimeInput.timeOr(draft.getString("scanEnd"), DateTimeInput.DEFAULT_END_MIN));
    }
    scanRight.addView(scanEndEdit);
    LinearLayout.LayoutParams scanHalf = new LinearLayout.LayoutParams(0, -2, 1f);
    scanHalf.setMargins(0, 0, dp(8), 0);
    scanTimeRow.addView(scanLeft, scanHalf);
    scanTimeRow.addView(scanRight, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(scanTimeRow);

    final boolean[] addTemplate = {draft != null ? draft.getBoolean("addTemplate", p.startMin != null && p.endMin != null) : (p.startMin != null && p.endMin != null)};
    Views.toggleRow(content, "근무 템플릿으로도 저장", "위 근무 시간을 자주 쓰는 근무 템플릿에 추가", addTemplate[0], (buttonView, isChecked) -> addTemplate[0] = isChecked);
    Views.caption(content, "급여 지급일은 달력 요약의 D-day 배지에 쓰입니다. 급여명세서의 지급·공제 금액은 확인용이며 따로 저장하지 않습니다.");

    Dialog confirmDialog = showFormDialog("문서에서 읽은 내용 확인", content, "반영", "취소", () -> {
      if (!requireNumber(scanBreakCheck) || !requireNumber(scanStartDayCheck) || !requireNumber(scanPayDayCheck)
          || !requireMoney(scanWageCheck) || !requireMoney(scanMealCheck)) return false;
      String name = nameEdit.getText().toString().trim();
      Workplace w = data.workplace(target[0]);
      if (w == null) {
        if (name.isEmpty()) name = "새 근무지";
        w = new Workplace(PayData.newId("w", data.workplaceIds()), name, data.workplaces.size() % Workplace.Colors.FILL.length, scanWageCheck.value());
        data.workplaces.add(w);
      }
      if (!name.isEmpty()) w.name = name;
      w.hourlyWage = scanWageCheck.value();
      w.breakMinutes = Math.max(0, Math.min(600, parseIntOr(breakEdit.getText().toString(), 0)));
      w.mealAllowance = scanMealCheck.value();
      w.payStartDay = PayCycle.normalizeStartDay(parseIntOr(startDayEdit.getText().toString(), 1));
      w.payDay = PayCycle.normalizePayDay(parseIntOr(payDayEdit.getText().toString(), 0));
      w.taxMode = taxMode[0];
      w.fivePlus = fivePlus[0];
      if (addTemplate[0]) {
        // v0.1.3: 피커에서 고친(또는 문서 그대로인) 시작·종료 시각으로 템플릿을 만든다.
        int scanSt = parseTimeInput(scanStartEdit.getText().toString());
        int scanEn = parseTimeInput(scanEndEdit.getText().toString());
        if (scanSt < 0 || scanEn < 0) {
          toast("시각을 09:00 형식으로 입력해 주세요");
          return false;
        }
        if (scanSt == scanEn) {
          toast("시작과 종료 시각이 같습니다. 다르게 입력해 주세요");
          return false;
        }
        if (scanEn < scanSt) scanEn += 1440;
        String scanTimeLabel = DateTimeInput.timeLabel(scanSt) + "~" + (scanEn >= 1440 ? "익일 " : "") + DateTimeInput.timeLabel(scanEn);
        ShiftTemplate tpl = new ShiftTemplate(PayData.newId("tpl", data.templateIds()), "문서 " + scanTimeLabel, w.id, scanSt, scanEn, w.breakMinutes);
        data.templates.add(tpl);
      }
      activeWorkplaceId = w.id;
      saveData();
      toast("문서 내용을 '" + w.name + "' 근무지에 반영했습니다");
      return true;
    }, null, false);
    // v0.1.4: 야간/주간 모드가 바뀌어도 고치던 값을 그대로 새 팔레트로 다시 연다(스캔 탭 확인 창).
    // v0.4.6: 입력 초안 캐처를 activeDialogFormDraft로 묶어 재생성(onSaveInstanceState)에도 복원한다.
    if (confirmDialog != null) {
      final FormDraftCapture scanDraft = () -> {
        Bundle d = new Bundle();
        d.putString("_kind", "scan");
        d.putString("target", target[0]);
        d.putString("name", nameEdit.getText().toString());
        d.putString("wage", wageEdit.getText().toString());
        d.putString("break", breakEdit.getText().toString());
        d.putString("meal", mealEdit.getText().toString());
        d.putString("startDay", startDayEdit.getText().toString());
        d.putString("payDay", payDayEdit.getText().toString());
        d.putString("taxMode", taxMode[0]);
        d.putBoolean("fivePlus", fivePlus[0]);
        d.putString("scanStart", scanStartEdit.getText().toString());
        d.putString("scanEnd", scanEndEdit.getText().toString());
        d.putBoolean("addTemplate", addTemplate[0]);
        return d;
      };
      activeDialogFormDraft = scanDraft;
      activeDialogRebuilder = () -> showScanConfirmDialog(p, null);
    }
  }

  // ================================================================ TAB 3: WORKPLACES · SETTINGS

  /** v0.1.3: 스캔 탭 — 사진 촬영·선택, 온디바이스 OCR·선택형 Gemini OCR, 복사·공유 글자 자동 기입만 모은 화면. */
  private void buildScanPage(LinearLayout page) {
    section(page, "SCAN", "사진 · 글자로 자동 기입", "급여명세서·근로계약서 사진을 붙여 기기 안 OCR(Tesseract 한글+영문)이나 선택형 Gemini API로 글자를 읽어 근무지 설정으로 자동 기입합니다. 복사한 글자도 바로 분석합니다.");
    buildScanCard(page);
  }

  /**
   * v0.1.3: 설정 탭 — 근무지·템플릿·출퇴근·내보내기/백업·OCR API 키·테마·글래스·아이콘·업데이트·앱 정보.
   * 사진 스캔 카드는 스캔 탭으로, 백업 카드는 급여·통계 탭에서 이곳으로 옮겼다.
   */
  private void buildSettingsPage(LinearLayout page) {
    // v0.2.7: 설정 탭 — 5개의 접이식 묶음. 처음에는 모두 접혀 한 화면에 다 보인다.
    LinearLayout header = new LinearLayout(this);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(dp(4), dp(2), dp(4), dp(8));
    page.addView(header, hlp);
    TextView ht = new TextView(this);
    ht.setText("설정");
    Views.pageText(ht, Views.TITLE);
    ht.setTypeface(Views.medium());
    ht.setTextColor(ink(R.color.op_text));
    header.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView hc = textLabel("5묶음 · 눌러서 펼치기", Views.CAPTION, R.color.op_text_secondary, false);
    hc.setGravity(Gravity.END);
    header.addView(hc);

    // v0.6.1: 다른 탭에서 열어 둔 도움말(ⓘ) help.* 25개를 한 번에 접는 버튼 — 허용 목록 밖·손상 help.*와
    // 고아 open.* 키도 함께 정리한다. 열어 둔 도움말이 없으면 버튼을 비활성으로 둔다.
    final java.util.Map<String, ?> uiHelpAll = Views.prefSnapshot(getSharedPreferences("ui", MODE_PRIVATE));
    final int openHelpCount = AccordionPrefs.countOpenHelp(uiHelpAll);
    Views.caption(page, openHelpCount > 0
        ? "열어 둔 도움말 " + openHelpCount + "개 · 섹션 제목 옆 ⓘ를 누르면 설명이 펼쳐집니다"
        : "열어 둔 도움말이 없습니다 · 섹션 제목 옆 ⓘ를 누르면 설명이 펼쳐집니다");
    LinearLayout helpRow = Views.actions(page);
    Button collapseHelpBtn = Views.button(helpRow, "도움말 모두 접기", this::collapseAllHelp);
    collapseHelpBtn.setEnabled(openHelpCount > 0);
    collapseHelpBtn.setAlpha(openHelpCount > 0 ? 1f : 0.45f);
    collapseHelpBtn.setContentDescription(openHelpCount > 0
        ? "열어 둔 도움말 " + openHelpCount + "개 모두 접기" : "열어 둔 도움말 없음");

    LinearLayout groupCard = null;
    for (int i = 0; i < SettingsGroups.count(); i++) {
      final String id = SettingsGroups.idAt(i);
      if (groupCard == null) {
        groupCard = Views.card(page);
      } else {
        addSettingsHairline(groupCard);
      }
      boolean expanded = SettingsGroups.isExpanded(expandedSettingsGroup, id);
      groupCard.addView(settingsGroupRow(i, expanded));
      if (expanded) {
        groupCard = null;
        buildSettingsGroupContent(page, id);
      }
    }
  }

  /** v0.2.7: 묶음 사이 1dp 머리카락 구분선(iOS·토스 설정 느낌). */
  private void addSettingsHairline(LinearLayout card) {
    View line = new View(this);
    line.setBackgroundColor(ink(R.color.op_outline));
    card.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
  }

  /** v0.2.7: 묶음 머리줄 — 왼쪽 제목·오른쪽 현재 상태 요약·펼침/접힘 셰브론. 높이 56dp. */
  private LinearLayout settingsGroupRow(final int index, final boolean expanded) {
    final String id = SettingsGroups.idAt(index);
    final String title = SettingsGroups.titleAt(index);
    final String subtitle = settingsGroupSubtitle(id);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(56));
    row.setPadding(0, dp(8), 0, dp(8));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), null, Views.rounded(this, 0xffffffff, 12)));
    TextView tv = new TextView(this);
    tv.setText(title);
    Views.pageText(tv, Views.BODY);
    tv.setTypeface(Views.medium());
    tv.setTextColor(ink(R.color.op_text));
    tv.setSingleLine(true);
    tv.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
    tlp.setMargins(0, 0, dp(8), 0);
    row.addView(tv, tlp);
    TextView sub = new TextView(this);
    sub.setText(subtitle);
    Views.pageText(sub, 12);
    sub.setTextColor(ink(R.color.op_text_secondary));
    sub.setSingleLine(true);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    sub.setGravity(Gravity.END);
    row.addView(sub, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2));
    ImageView chev = new ImageView(this);
    chev.setImageResource(R.drawable.op_ic_expand_more);
    chev.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
    chev.setRotation(expanded ? 180 : 0);
    // v0.5.9: 셰브런은 클릭·포커스·TalkBack 대상이 아니다 — 헤더 행(>= 48dp) 전체가 탭 대상.
    chev.setClickable(false);
    chev.setFocusable(false);
    chev.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(20), dp(20));
    clp.setMargins(dp(4), 0, 0, 0);
    row.addView(chev, clp);
    row.setContentDescription(title + " · " + subtitle + " · " + Lang.f(expanded ? "a11y_expanded" : "a11y_collapsed", title));
    row.setOnClickListener(v -> {
      expandedSettingsGroup = SettingsGroups.toggle(expandedSettingsGroup, id);
      render();
    });
    return row;
  }

  /** v0.2.7: 묶음 오른쪽 한 줄 요약 — 실제 현재 값에서 바로 만든다. */
  private String settingsGroupSubtitle(String id) {
    if (SettingsGroups.WORK.equals(id)) {
      boolean salaried = false;
      for (Workplace w : data.workplaces) if (w != null && w.isSalaried()) salaried = true;
      return SettingsGroups.workSubtitle(data.workplaces.size(), salaried);
    }
    if (SettingsGroups.SCAN.equals(id)) return SettingsGroups.scanSubtitle(OcrPrefs.hasGeminiKey(this));
    if (SettingsGroups.DISPLAY.equals(id)) return SettingsGroups.displaySubtitle(ThemePreference.mode(this));
    if (SettingsGroups.BACKUP.equals(id)) {
      return SettingsGroups.backupSubtitle(SafePrefs.getString(appPrefs().getAll(), BackupStamp.PREFS_KEY, null));
    }
    if (SettingsGroups.ABOUT.equals(id)) {
      String cur = UpdateCenter.currentVersion(this);
      if (UpdateCenter.lastCheckedMs(this) <= 0L) return SettingsGroups.updateSubtitle(cur, "");
      // v0.5.4 감사: 마지막 확인이 실패했으면 예전 latest로 "최신"이라 적지 않고 "확인 실패"로 보여 준다.
      if (!UpdateCenter.lastCheckOk(this)) return SettingsGroups.updateFailedSubtitle(cur);
      String latest = UpdateCenter.latestVersion(this);
      if (!UpdateCenter.available(this)) latest = cur;
      return SettingsGroups.updateSubtitle(cur, latest);
    }
    return "";
  }

  /** v0.2.7: 펼친 묶음의 내용 — 기존 설정 카드 빌더를 그대로 불러 기능 손실이 없다. */
  private void buildSettingsGroupContent(LinearLayout page, String id) {
    if (SettingsGroups.WORK.equals(id)) buildSettingsWorkGroup(page);
    else if (SettingsGroups.SCAN.equals(id)) buildSettingsScanGroup(page);
    else if (SettingsGroups.DISPLAY.equals(id)) buildSettingsDisplayGroup(page);
    else if (SettingsGroups.BACKUP.equals(id)) buildSettingsBackupGroup(page);
    else if (SettingsGroups.ABOUT.equals(id)) buildSettingsAboutGroup(page);
  }

  private void buildSettingsWorkGroup(LinearLayout page) {
    section(page, "WORKPLACES", "근무지 관리", "근무지마다 시급·휴게시간·5인 이상 여부·주휴수당·공제 방식·정산 시작일을 따로 둡니다.");
    buildWorkplacesCard(page);
    section(page, "TEMPLATES", "자주 쓰는 근무 템플릿", "오픈 09:00~15:00, 마감 17:00~23:00 같은 시간대를 저장해 두고 날짜 상세에서 원탭으로 등록합니다.");
    buildTemplatesCard(page);
    section(page, "QUICK CLOCK", "빠른 출퇴근 기록", "출근을 누르면 시간과 예상 급여가 쌓이고, 퇴근을 누르면 오늘 근무로 저장됩니다.");
    buildQuickClockCard(page);
  }

  private void buildSettingsScanGroup(LinearLayout page) {
    section(page, "OCR", "사진 글자 읽기 · OCR", "기본은 기기 안 Tesseract OCR(한글+영문, 오프라인, 무료)입니다. 선택형으로 본인 Gemini API 키를 저장해 쓸 수 있습니다.");
    buildOcrCard(page);
  }

  private void buildSettingsDisplayGroup(LinearLayout page) {
    section(page, "THEME", "화면 · 테마", "라이트는 #F5F6F8, 다크는 #0E1014 단색 무채색 배경입니다. 자동은 기기 설정을 따릅니다.");
    buildThemeCard(page);
    section(page, "LIQUID GLASS", "리퀴드 글래스", "하단 독과 카드의 투명도를 각각 0%(불투명) ~ 100%(완전 투명)로 조절합니다.");
    buildGlassCard(page);
    section(page, "ICON", "앱 아이콘 (5종)", "선택하면 홈 화면 아이콘과 앱 안 상단 로고가 함께 바뀝니다.");
    buildIconCard(page);
    section(page, "LANGUAGE", "언어", "PayCal 앱은 한국어 단일 지원입니다. 6개 언어 README는 GitHub 문서로 제공합니다.");
    Views.caption(page, "언어: 한국어 (앱은 한국어 단일 지원 · README 6개 언어는 GitHub)");
  }

  private void buildSettingsBackupGroup(LinearLayout page) {
    section(page, "EXPORT · BACKUP", "내보내기 · 백업", "CSV 급여명세서와 텍스트 정산 내역, JSON 백업. 저장 권한은 묻지 않으며, 시스템 파일 선택창으로 고른 파일만 씁니다.");
    buildExportCard(page);
  }

  private void buildSettingsAboutGroup(LinearLayout page) {
    section(page, "UPDATE", "앱 업데이트", "GitHub WaraGe/PayCal Releases의 최신 버전을 확인합니다.");
    buildUpdateCard(page);
    section(page, "ABOUT", "앱 정보", "설치된 버전·허용 권한 2개·지금 기기에 저장된 기록 수를 요약합니다.");
    buildAppInfoCard(page);
  }

  // ---- ABOUT (v0.1.0)

  /**
   * v0.1.0: 앱 정보 카드 — 버전·권한(2개)·기능 요약·저장된 근무지/근무/템플릿 수를 배지와 설명 줄로 보여 준다.
   * v0.2.0: 현재 버전 줄(AppFacts.versionLine)과 기능 요약(AppFacts.featureSummary)을 추가해 정돈했다.
   * 권한 목록은 AppFacts(매니페스트와 같은 순서)에서 가져온다.
   */
  private void buildAppInfoCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "ABOUT", "PayCal 정보", "설치된 버전과 허용 권한, 지금 기기에 저장된 기록 수입니다.");
    String ver = UpdateCenter.currentVersion(this);
    TextView badge = tag(AppFacts.summaryBadge(ver, data.workplaces.size(), data.shifts.size(), data.templates.size()),
        R.color.op_text, R.color.op_choice_fill);
    badge.setSingleLine(false);
    badge.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
    blp.setMargins(0, dp(6), 0, dp(6));
    card.addView(badge, blp);
    Views.body(card, AppFacts.versionLine(ver) + " · " + AppFacts.permissionsLine());
    Views.caption(card, AppFacts.featureSummary());
    Views.caption(card, "권한 용도: " + AppFacts.permissionsDetail() + ". 저장소·카메라·위치·연락처 권한은 요청하지 않습니다.");
    Views.caption(card, "기기에 저장된 기록: " + AppFacts.dataLine(data.workplaces.size(), data.shifts.size(), data.templates.size())
        + ". 기록은 이 기기에만 저장되며 외부로 자동 전송되지 않습니다.");
  }

  // ---- SCAN

  private void buildScanCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "SCAN", "사진 첨부 · 글자 자동 기입",
        "명세표·근로계약서 사진을 붙여 기기 안 OCR(Tesseract 한글+영문)이나 선택형 Gemini API로 글자를 읽어 근무지 설정에 자동으로 채웁니다.");
    // v0.1.8: 마지막 문서 분석(사진 OCR·붙여넣기) 결과와 시각 — 분석한 적이 없거나 저장값이 깨졌으면 안내 문구.
    Views.caption(card, ScanStamp.labelOrNone(SafePrefs.getString(appPrefs().getAll(), ScanStamp.PREFS_KEY, null)));
    LinearLayout row = Views.actions(card);
    Views.primaryButton(row, "사진 촬영", this::onScanCamera);
    Views.button(row, "사진 선택", this::onScanGallery);

    if (scanBitmap != null) {
      ImageView iv = new ImageView(this);
      iv.setImageBitmap(scanBitmap);
      iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
      iv.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 14));
      iv.setPadding(dp(4), dp(4), dp(4), dp(4));
      LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, dp(180));
      ilp.setMargins(0, dp(10), 0, 0);
      card.addView(iv, ilp);
    }
    if (scanNote != null) Views.caption(card, "첨부한 사진: " + scanNote);
    if (scanMessage != null) {
      Views.callout(card, scanMessageError ? Views.Tone.WARNING : Views.Tone.INFO,
          scanMessageError ? "사진 첨부 문제" : "사진 글자 읽기 안내", scanMessage);
    } else {
      Views.callout(card, Views.Tone.INFO, "사진 글자 읽기 안내",
          "사진을 붙인 뒤 [사진 글자 읽기 (기기 안)]을 누르면 Tesseract 한글+영문 OCR이 이 기기 안에서 글자를 읽습니다(무료·오프라인, 사진 외부 전송 없음). 본인 Gemini API 키를 저장하면 [Gemini API로 읽기]도 고를 수 있습니다.");
    }

    // v0.1.1: 사진에서 글자 읽기(OCR) — 기기 안 Tesseract 기본, 키를 저장했을 때만 Gemini API 선택 가능
    boolean hasKey = OcrPrefs.hasGeminiKey(this);
    if (scanBitmap != null) {
      LinearLayout ocrRow = Views.actions(card);
      Button localBtn = Views.primaryButton(ocrRow, ocrBusy && "local".equals(ocrBusyMode) ? "글자 읽는 중…" : "사진 글자 읽기 (기기 안)", this::onLocalOcrClick);
      localBtn.setEnabled(!ocrBusy);
      if (hasKey) {
        Button geminiBtn = Views.button(ocrRow, ocrBusy && "gemini".equals(ocrBusyMode) ? "글자 읽는 중…" : "Gemini API로 읽기", this::onGeminiOcrClick);
        geminiBtn.setEnabled(!ocrBusy);
      }
      Views.caption(card, hasKey
          ? "기기 안 OCR은 무료·오프라인(" + OcrSpec.ENGINE_LABEL + ", " + OcrSpec.LANG + ")입니다. Gemini API 모드는 사진을 Google 서버로 보내며 본인 키 사용량·요금이 적용됩니다."
          : "기기 안 OCR은 무료·오프라인(" + OcrSpec.ENGINE_LABEL + ", " + OcrSpec.LANG + ")입니다. [설정] 탭의 OCR 카드에서 본인 Gemini API 키를 저장하면 Gemini API 모드도 고를 수 있습니다.");
      if (ocrBusy) {
        Views.callout(card, Views.Tone.INFO, "사진에서 글자를 읽는 중",
            ("gemini".equals(ocrBusyMode) ? "Gemini API(" + GeminiOcr.MODEL + ")" : "기기 안 OCR(Tesseract " + OcrSpec.LANG + ")")
                + "로 글자를 읽고 있습니다. 잠시만 기다려 주세요…");
      }
    }
    if (ocrStatus != null) {
      Views.callout(card, ocrStatusError ? Views.Tone.WARNING : Views.Tone.SUCCESS,
          ocrStatusError ? "사진 글자 읽기 문제" : "사진 글자 읽기 결과", ocrStatus);
    }

    // 기기 기본 글자 추출로 복사해 온 문서 후보(2개 이상 항목을 읽을 수 있는 글)를 배너로 제안한다.
    refreshClipboardDoc();
    if (clipboardDocText != null) {
      Views.callout(card, Views.Tone.INFO, "복사한 문서 글자를 감지했습니다", clipboardDocSummary == null ? "" : clipboardDocSummary);
      LinearLayout clipRow = Views.actions(card);
      final String clip = clipboardDocText;
      Views.primaryButton(clipRow, "복사한 글자로 자동 기입", () -> openPasteScanDialog(clip));
    }

    LinearLayout row2 = Views.actions(card);
    Views.primaryButton(row2, "글자 붙여넣기로 자동 기입", this::openPasteScanDialog);
    Views.button(row2, "기기 글자 추출로 복사하는 방법", this::openCopyGuideDialog);
    Views.caption(card, "사진에서 읽은 글자도 항상 미리보기·확인 다이얼로그에서 직접 고친 뒤 [반영]을 눌러야 저장됩니다. 문서에 없는 값은 추측해 채우지 않습니다.");
    if (scanBitmap != null || scanMessage != null) {
      LinearLayout row3 = Views.actions(card);
      Views.button(row3, "첨부 사진 지우기", () -> {
        scanBitmap = null;
        scanPhotoSeq++;
        clearScanCache();
        scanNote = null;
        scanMessage = null;
        scanMessageError = false;
        ocrStatus = null;
        ocrStatusError = false;
        render();
      });
    }
  }

  /** 기기 기본 글자 추출로 사진 속 글자를 복사해 오는 방법 안내(온디바이스 OCR과 함께 쓰는 보조 경로). */
  private void openCopyGuideDialog() {
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    String[] steps = {
        "1. 먼저 사진을 붙인 뒤 [사진 글자 읽기 (기기 안)]을 누르면 PayCal이 기기 안에서 바로 글자를 읽습니다(온디바이스 OCR, 사진 외부 전송 없음).",
        "2. 기기 안 OCR 결과가 아쉬우면 갤러리·공유·Google 렌즈 등 기기 기본 글자 추출로 사진 속 글자를 복사합니다. (갤럭시: 텍스트 추출 / OPPO·ColorOS: 스마트 텍스트 / 아이폰: 라이브 텍스트)",
        "3. PayCal로 돌아오면 복사한 문서 글자를 클립보드에서 자동 감지해 안내 배너로 보여 줍니다.",
        "4. [글자 붙여넣기로 자동 기입]을 누르면 사업장명·시급·근무시간·공제를 분석해 확인 창에 채웁니다.",
        "다른 앱에서 글자를 공유할 때 PayCal을 고르면 붙여넣기 창이 바로 열립니다."
    };
    for (int i = 0; i < steps.length; i++) {
      TextView t = textLabel(steps[i], i == steps.length - 1 ? Views.CAPTION : Views.BODY,
          i == steps.length - 1 ? R.color.op_text_secondary : R.color.op_text, false);
      t.setLineSpacing(0, 1.2f);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, i == 0 ? 0 : dp(10), 0, 0);
      content.addView(t, lp);
    }
    Views.caption(content, "PayCal v0.1.1부터는 사진을 앱 안에서 바로 읽는 온디바이스 OCR(Tesseract 한글+영문)이 기본입니다. 기기 글자 추출로 복사한 글자와 다른 앱에서 공유한 글자도 그대로 쓸 수 있고, 이 경로의 사진과 글자는 외부 서버로 보내지 않습니다.");
    Dialog guideDialog = showFormDialog("기기 글자 추출로 글자 복사하기", content, "확인", null, null, null, false);
    // v0.1.4: 야간/주간 모드가 바뀌어도 같은 안내 창을 새 팔레트로 다시 띄운다.
    if (guideDialog != null) {
      activeDialogRebuilder = this::openCopyGuideDialog;
    }
  }

  // ---- OCR (v0.1.1)

  /**
   * v0.1.1: OCR 카드 — 기본 온디바이스 Tesseract OCR 안내 + 선택형 본인 Gemini API 키 입력·저장·삭제.
   * 저장된 키는 다시 보여 주지 않고 끝 4자리만 표시하며, 키 값은 다른 어디에도 넣지 않는다.
   */
  private void buildOcrCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "OCR", "사진 글자 읽기 엔진",
        "기본은 기기 안 Tesseract OCR(한글+영문)이고, 선택형으로 본인 Gemini API 키를 저장해 쓸 수 있습니다.");
    Views.body(card, "온디바이스 OCR · " + OcrSpec.ENGINE_LABEL + " · 언어 " + OcrSpec.LANG + " · 오프라인 · 무료");
    Views.caption(card, "언어 데이터(kor·eng, tessdata_fast) " + OcrSpec.formatSize(OcrSpec.traineddataTotalBytes())
        + "를 앱에 내장해 처음부터 오프라인으로 읽습니다. 사진은 기기 밖으로 나가지 않습니다. 지원 CPU: " + OcrSpec.abiLabel() + ".");
    String key = OcrPrefs.loadGeminiKey(this);
    TextView badge = tag(OcrPrefs.keyStatusLine(this), R.color.op_text, R.color.op_choice_fill);
    badge.setSingleLine(false);
    badge.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
    blp.setMargins(0, dp(6), 0, dp(6));
    card.addView(badge, blp);
    Views.caption(card, "Gemini API 키 (선택 · 본인 키)");
    final EditText keyEdit = field("AIza… 본인 Gemini API 키", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    keyEdit.setSaveEnabled(false);
    card.addView(keyEdit);
    LinearLayout keyRow = Views.actions(card);
    Views.primaryButton(keyRow, "Gemini API 키 저장", () -> {
      String input = keyEdit.getText().toString();
      String problem = GeminiOcr.keyProblem(input);
      if (problem != null) {
        toast(problem);
        return;
      }
      OcrPrefs.saveGeminiKey(this, input);
      keyEdit.setText("");
      toast("Gemini API 키를 저장했습니다");
      render();
    });
    if (key != null) {
      Views.button(keyRow, "저장한 키 삭제", () -> {
        OcrPrefs.clearGeminiKey(this);
        toast("Gemini API 키를 삭제했습니다");
        render();
      });
    }
    Views.caption(card, "키는 이 기기의 앱 전용 저장소(" + OcrSpec.SECRET_PREFS + ")에만 저장됩니다. 백업 JSON·앱 정보·업데이트 확인·공유 어디에도 포함하지 않고, 저장한 키는 화면에 다시 표시하지 않습니다(끝 4자리만 표시).");
    Views.caption(card, "Gemini API 모드(" + GeminiOcr.MODEL + ")는 키를 저장하고 사진 인식 화면에서 [Gemini API로 읽기]를 눌렀을 때만 호출합니다. 이때 사진이 Google 서버로 전송되며 본인 키의 사용량·요금이 적용됩니다.");
  }

  // ---- WORKPLACES

  private void buildWorkplacesCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    if (data.workplaces.isEmpty()) {
      Views.body(card, "등록된 근무지가 없습니다. [+ 근무지 추가]로 시작하세요.");
    }
    for (final Workplace w : data.workplaces) {
      // v0.2.7: 근무지 행을 눌러도 편집 창이 열리고, [수정]·[삭제]는 오른쪽 정렬 아래 줄에 8dp 간격으로 둔다.
      LinearLayout block = new LinearLayout(this);
      block.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(6), 0, dp(12));
      card.addView(block, rlp);
      LinearLayout row = horizontal();
      row.setGravity(Gravity.CENTER_VERTICAL);
      block.addView(row, new LinearLayout.LayoutParams(-1, -2));
      row.setClickable(true);
      row.setFocusable(true);
      row.setContentDescription(w.name + " 근무지 수정");
      row.setOnClickListener(v -> openWorkplaceEditor(w));
      row.addView(dot(Workplace.Colors.colorOf(w.color), 14), new LinearLayout.LayoutParams(dp(14), dp(14)));
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
      wlp.setMargins(dp(10), 0, dp(0), 0);
      row.addView(words, wlp);
      words.addView(textLabel(w.name + (w.id.equals(activeWorkplaceId) ? " · 기본" : "") + (w.archived ? " · 보관됨" : "") + "  ▸", Views.BODY,
          w.archived ? R.color.op_text_secondary : R.color.op_text, true));
      // v0.2.4: 모드별 한 줄 — 시급제는 시급·주휴, 월급제는 월급제 배지·통상시급(자동/직접).
      String modeLine = w.isSalaried()
          ? w.salaryBadge() + " · 통상시급 " + PayRules.won(PayCalculator.effectiveHourlyWage(w)) + "원" + (w.hourlyWage > 0 ? " (직접)" : " (자동)")
          : "시급제 · 시급 " + PayRules.won(w.hourlyWage) + "원" + " · " + (w.weeklyAllowance ? "주휴 적용" : "주휴 제외");
      String line = modeLine
          + " · " + PayRules.taxModeLabel(w.taxMode)
          + " · " + (w.fivePlus ? "5인 이상" : "5인 미만")
          + " · 정산 " + w.payPeriodLabel() + (w.payDay > 0 ? " · 지급 " + w.payDay + "일" : "")
          + " · 휴게 " + w.breakMinutes + "분"
          + " · 공휴일 " + (PayRules.HOLIDAY_EXTRA_15.equals(PayRules.normalizeHolidayPayMode(w.holidayPayMode)) ? "별도 1.5배" : "법정 기준")
          + (w.monthlyGoal > 0 ? " · 목표 " + PayRules.won(w.monthlyGoal) + "원" : "");
      TextView l2 = textLabel(line, Views.CAPTION, R.color.op_text_secondary, false);
      l2.setLineSpacing(0, 1.15f);
      words.addView(l2);
      // v0.2.4: 최저시급 경고는 시급제(알바)에만 — 월급제는 월급 단위라 직접 비교하지 않는다.
      String warn = w.isSalaried() ? null : PayRules.minWageWarning(year, w.hourlyWage);
      if (warn != null) {
        TextView wl = textLabel("주의: " + warn, 11, R.color.op_warning, true);
        wl.setLineSpacing(0, 1.12f);
        words.addView(wl);
      }
      Button archiveBtn = smallButton(w.archived ? "복구" : "보관", false, () -> toggleArchiveWorkplace(w));
      archiveBtn.setContentDescription(w.name + (w.archived ? " 근무지 복구" : " 근무지 보관"));
      Button edit = smallButton("수정", true, () -> openWorkplaceEditor(w));
      Button del = smallButton("삭제", false, () -> confirmDeleteWorkplace(w));
      LinearLayout rowActs = actionPair(archiveBtn, edit, del);
      rowActs.setGravity(Gravity.END);
      LinearLayout.LayoutParams ralp = new LinearLayout.LayoutParams(-1, -2);
      ralp.setMargins(0, dp(6), 0, 0);
      block.addView(rowActs, ralp);
    }
    LinearLayout actions = Views.actions(card);
    Views.primaryButton(actions, "+ 근무지 추가", () -> openWorkplaceEditor(null));
    Views.caption(card, "[보관]은 그만둔 근무지의 과거 기록·명세서·입금 이력은 그대로 두고 달력의 새 근무 입력·선택 목록에서만 숨깁니다. [복구]로 언제든 되돌립니다.");
    Views.caption(card, "2026년 최저시급 10,320원(고용노동부고시 제2025-47호) · 2027년 최저시급 10,700원(고용노동부고시 제2026-60호).");
  }

  /** v0.3.2: 근무지 목록에 그 id가 있는지. */
  private static boolean containsWorkplace(List<Workplace> list, String id) {
    if (list == null || id == null) return false;
    for (Workplace w : list) if (w != null && id.equals(w.id)) return true;
    return false;
  }

  /**
   * v0.3.2: 그만둔 근무지 보관/복구. 보관해도 과거 근무·명세서·입금 이력·정산 계산은 그대로이고,
   * 달력의 새 근무 편집·휴무 기록·반복 패턴·출퇴근의 근무지 선택 목록에서만 빠진다.
   */
  private void toggleArchiveWorkplace(final Workplace w) {
    if (w == null) return;
    w.archived = !w.archived;
    if (w.archived) {
      if (w.id.equals(activeWorkplaceId)) activeWorkplaceId = firstOpenWorkplaceId();
      toast("'" + w.name + "' 근무지를 보관했습니다 — 기록·명세서·입금 이력은 그대로 남습니다");
    } else {
      toast("'" + w.name + "' 근무지를 복구했습니다");
    }
    saveData();
    render();
  }

  /** v0.3.2: 보관하지 않은 첫 근무지 id(없으면 ""). 새 근무 입력·출근의 기본 근무지. */
  private String firstOpenWorkplaceId() {
    for (Workplace w : data.workplaces) {
      if (w != null && !w.archived) return w.id;
    }
    return "";
  }

  /**
   * v0.6.10 감사(보관 근무지): 활성 근무지가 보관됐거나 사라졌으면 보관하지 않은 첫 근무지로 옮긴다 —
   * 새 근무의 기본값·템플릿 대체 근무지·출근 기록이 보관 근무지에 붙지 않게 한다(보관하지 않은
   * 근무지가 없으면 그대로 둔다).
   */
  private void ensureActiveWorkplaceOpen() {
    Workplace cur = data == null || activeWorkplaceId == null ? null : data.workplace(activeWorkplaceId);
    if (cur != null && !cur.archived) return;
    String open = firstOpenWorkplaceId();
    if (!open.isEmpty()) activeWorkplaceId = open;
  }

  /** v0.3.2: 새 근무 입력·선택 목록의 근무지 — 보관 근무지는 숨긴다(keepId는 편집 중인 기존 근무지). */
  private List<Workplace> selectableWorkplaces(String keepId) {
    List<Workplace> out = new ArrayList<>();
    for (Workplace w : data.workplaces) {
      if (w == null) continue;
      if (w.archived && (keepId == null || !keepId.equals(w.id))) continue;
      out.add(w);
    }
    return out;
  }

  private void confirmDeleteWorkplace(final Workplace w) {
    int count = 0;
    for (Shift s : data.shifts) if (w.id.equals(s.workplaceId)) count++;
    String msg = count > 0
        ? "'" + w.name + "' 근무지와 이 근무지의 근무 기록 " + count + "건을 함께 삭제할까요?"
        : "'" + w.name + "' 근무지를 삭제할까요?";
    showGlassDialog("근무지 삭제", msg, "삭제", "취소", () -> {
      data.workplaces.remove(w);
      for (int i = data.shifts.size() - 1; i >= 0; i--) {
        if (w.id.equals(data.shifts.get(i).workplaceId)) data.shifts.remove(i);
      }
      for (int i = data.templates.size() - 1; i >= 0; i--) {
        if (w.id.equals(data.templates.get(i).workplaceId)) data.templates.get(i).workplaceId = "";
      }
      if (w.id.equals(activeWorkplaceId)) {
        activeWorkplaceId = data.workplaces.isEmpty() ? "" : data.workplaces.get(0).id;
      }
      // v0.6.10 감사: 지웠을 때 첫 목으로 떨어지는 근무지가 보관 상태면 활성으로 두지 않는다.
      ensureActiveWorkplaceOpen();
      if (w.id.equals(clockInWorkplace())) {
        appPrefs().edit().remove(KEY_CLOCKIN_AT).remove(KEY_CLOCKIN_WORKPLACE).apply();
      }
      if (w.id.equals(payFilter)) payFilter = "";
      saveData();
      toast("근무지를 삭제했습니다");
      render();
    }, null, true);
  }

  /**
   * v0.2.4: 근무지 편집 — 맨 위에서 시급제(알바) / 월급제(정규직) 모드를 고르고, 고른 모드에 맞는
   * 입력칸만 보여 준다. 숨긴 칸은 저장할 때 쓰지 않는다(Workplace.payType: HOURLY / SALARY).
   */
  /**
   * v0.2.7: 급여·통계에서 [기본급·기준 수정] — 필터로 고른 근무지가 있으면 그 근무지를, 없으면
   * 근무지가 하나일 때 바로 편집 창을 연다. 여럿이면 먼저 근무지를 고르는 짧은 창을 띄운다.
   */
  private void openBasePayEditor() {
    if (!alive()) return;
    if (payFilter != null && !payFilter.isEmpty()) {
      Workplace filtered = data.workplace(payFilter);
      if (filtered != null) {
        openWorkplaceEditor(filtered);
        return;
      }
    }
    if (data.workplaces.isEmpty()) {
      toast("먼저 근무지를 추가해 주세요");
      openWorkplaceEditor(null);
      return;
    }
    if (data.workplaces.size() == 1) {
      openWorkplaceEditor(data.workplaces.get(0));
      return;
    }
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    Views.caption(content, "기본급·근무 기준을 고칠 근무지를 고르세요. 월급제(정직원)는 월 기본급과 기본 출퇴근 시간을 바로 고칩니다.");
    final Dialog[] pickerRef = new Dialog[1];
    for (final Workplace w : data.workplaces) {
      String line = w.isSalaried()
          ? w.salaryBadge() + (RegularHours.isSet(w.regularStartMin, w.regularEndMin) ? " · 기본 " + RegularHours.windowLabel(w.regularStartMin, w.regularEndMin) : "")
          : "시급제 · 시급 " + PayRules.won(w.hourlyWage) + "원";
      Button b = compactActionButton(w.name + " · " + line, ACTION_TONE_TONAL, () -> {
        if (pickerRef[0] != null) pickerRef[0].dismiss();
        openWorkplaceEditor(w);
      });
      b.setSingleLine(false);
      b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
      b.setMinHeight(dp(48));
      b.setMinimumHeight(dp(48));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(6), 0, 0);
      content.addView(b, lp);
    }
    pickerRef[0] = showFormDialog("기본급·기준 수정", content, "닫기", null, null, null, false);
  }

  private void openWorkplaceEditor(final Workplace existing) {
    final boolean isNew = existing == null;
    // v0.4.6: 테마 전환·재생성으로 다시 열 때 입력 중 글자·오류를 되살린다.
    final Bundle draft = takeFormDraft("wp");
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);

    content.addView(formLabel("근무지 이름"));
    final EditText nameEdit = field("예: ○○카페", draft != null ? draft.getString("name", isNew ? "" : existing.name) : (isNew ? "" : existing.name), InputType.TYPE_CLASS_TEXT);
    content.addView(nameEdit);

    content.addView(formLabel("색상 (달력 칩 색)"));
    final int[] color = {draft != null ? draft.getInt("color", isNew ? (data.workplaces.size() % Workplace.Colors.FILL.length) : Workplace.Colors.normalize(existing.color)) : (isNew ? (data.workplaces.size() % Workplace.Colors.FILL.length) : Workplace.Colors.normalize(existing.color))};
    final LinearLayout colorRow = chipRow();
    final List<View> colorDots = new ArrayList<>();
    for (int i = 0; i < Workplace.Colors.FILL.length; i++) {
      final int idx = i;
      View d = new View(this);
      colorDots.add(d);
      colorRow.addView(d, new LinearLayout.LayoutParams(dp(48), dp(48)));
      LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) d.getLayoutParams();
      dlp.setMargins(0, 0, dp(8), 0);
      d.setOnClickListener(v -> {
        color[0] = idx;
        restyleColorDots(colorDots, color[0]);
      });
    }
    restyleColorDots(colorDots, color[0]);
    content.addView(scrollRow(colorRow), new LinearLayout.LayoutParams(-1, -2));

    // ---- v0.2.4: 시급제 / 월급제 모드 분리 — v0.2.6: 폼 맨 위 전체 폭 2분할 토글
    content.addView(formLabel("급여 모드"));
    final String[] payMode = {draft != null ? draft.getString("payMode", isNew ? PayRules.PAY_HOURLY : existing.effectivePayType()) : (isNew ? PayRules.PAY_HOURLY : existing.effectivePayType())};
    final TextView hourlyModeChip = choiceChip("시급제 (알바)", PayRules.PAY_HOURLY.equals(payMode[0]), () -> {});
    final TextView salaryModeChip = choiceChip("월급제 (정직원)", PayRules.PAY_SALARY.equals(payMode[0]), () -> {});
    hourlyModeChip.setGravity(Gravity.CENTER);
    salaryModeChip.setGravity(Gravity.CENTER);
    final LinearLayout modeRow = new LinearLayout(this);
    modeRow.setOrientation(LinearLayout.HORIZONTAL);
    modeRow.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 18));
    modeRow.setPadding(dp(4), dp(4), dp(4), dp(4));
    modeRow.addView(hourlyModeChip, new LinearLayout.LayoutParams(0, dp(44), 1f));
    modeRow.addView(salaryModeChip, new LinearLayout.LayoutParams(0, dp(44), 1f));
    content.addView(modeRow, new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "정직원 기본급·고정 휴무·기본 근무시간을 넣으려면 '월급제 (정직원)'을 선택하세요.");
    final Runnable[] applyMode = new Runnable[1];

    // ---- 시급제(알바) 전용 입력칸
    final LinearLayout hourlySection = new LinearLayout(this);
    hourlySection.setOrientation(LinearLayout.VERTICAL);
    content.addView(hourlySection, new LinearLayout.LayoutParams(-1, -2));

    hourlySection.addView(formLabel("시급 (원/시간)"));
    final EditText wageEdit = field("10320", draft != null ? draft.getString("wage", String.valueOf(isNew ? PayRules.minWageForYear(year) : existing.hourlyWage)) : String.valueOf(isNew ? PayRules.minWageForYear(year) : existing.hourlyWage), InputType.TYPE_CLASS_NUMBER);
    hourlySection.addView(wageEdit);
    // v0.4.6: 시급·식대·월 기본급 등 금액 칸 전수 MoneyCheck — 상한 초과·음수·비숫자는 인라인 오류 + 저장 차단.
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(hourlySection, wageEdit, MoneyInput.STEPS_HOURLY);
    final MoneyCheck wpWageCheck = attachMoneyCheck(hourlySection, wageEdit, 1L, PayStore.MAX_HOURLY_WAGE, "시급", false);
    final TextView wageNotice = textLabel("", Views.CAPTION, R.color.op_warning, false);
    LinearLayout.LayoutParams wnlp = new LinearLayout.LayoutParams(-1, -2);
    wnlp.setMargins(dp(2), dp(4), 0, 0);
    hourlySection.addView(wageNotice, wnlp);
    final Runnable refreshWarn = () -> {
      long v = wpWageCheck.valueOrZero();
      String warn = PayRules.minWageWarning(year, v);
      if (v <= 0) wageNotice.setText("시급을 입력해 주세요");
      else if (warn == null) wageNotice.setText(PayRules.minWageBasisYear(year) + "년 최저시급 " + PayRules.won(PayRules.minWageForYear(year)) + "원 이상입니다");
      else wageNotice.setText("안내: " + warn + " (" + PayRules.minWageBasisYear(year) + "년 기준)");
      wageNotice.setTextColor(ink(warn != null || v <= 0 ? R.color.op_warning : R.color.op_success));
    };
    refreshWarn.run();
    LinearLayout quick = chipRow();
    quick.addView(choiceChip("2026 최저 10,320원", false, () -> {
      wageEdit.setText(String.valueOf(PayRules.MIN_WAGE_2026));
      refreshWarn.run();
    }));
    quick.addView(choiceChip("2027 최저 10,700원", false, () -> {
      wageEdit.setText(String.valueOf(PayRules.MIN_WAGE_2027));
      refreshWarn.run();
    }));
    hourlySection.addView(scrollRow(quick), new LinearLayout.LayoutParams(-1, -2));
    wageEdit.addTextChangedListener(watcherOf(refreshWarn));

    final boolean[] weeklyAllowance = {isNew || existing.weeklyAllowance};
    Views.toggleRow(hourlySection, "주휴수당 적용", "1주 15시간 이상이고 결근이 없으면 주휴수당(최대 8시간분)을 계산합니다. 사업장 규모와 무관하게 적용됩니다.", weeklyAllowance[0],
        (buttonView, isChecked) -> weeklyAllowance[0] = isChecked);

    hourlySection.addView(formLabel("식대·수당 (원/출근일, 선택)"));
    final EditText mealEdit = field("0", draft != null ? draft.getString("meal", String.valueOf(isNew ? 0 : existing.mealAllowance)) : String.valueOf(isNew ? 0 : existing.mealAllowance), InputType.TYPE_CLASS_NUMBER);
    hourlySection.addView(mealEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(hourlySection, mealEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpMealCheck = attachMoneyCheck(hourlySection, mealEdit, 0L, PayStore.MAX_ALLOWANCE, "식대·수당", true);
    Views.caption(hourlySection, "식대는 비과세로 보고 3.3%·4대보험 공제 대상에서 뺍니다.");

    // ---- 월급제(정규직) 전용 입력칸
    final LinearLayout salarySection = new LinearLayout(this);
    salarySection.setOrientation(LinearLayout.VERTICAL);
    content.addView(salarySection, new LinearLayout.LayoutParams(-1, -2));

    salarySection.addView(formLabel("월 기본급 (원)"));
    final String salaryInit = isNew || existing.baseSalary <= 0 ? "" : String.valueOf(existing.baseSalary);
    final EditText salaryEdit = field("예: 1900000", draft != null ? draft.getString("salary", salaryInit) : salaryInit, InputType.TYPE_CLASS_NUMBER);
    salarySection.addView(salaryEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(salarySection, salaryEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpSalaryCheck = attachMoneyCheck(salarySection, salaryEdit, 1L, PayStore.MAX_BASE_SALARY, "월 기본급", false);
    Views.caption(salarySection, "정직원 월 기본급은 근무 일수와 상관없이 매달 이 금액 그대로 유지되고, 추가 수당만 더해집니다.");

    // v0.2.7: 공휴일 급여 방식 — 기본은 법정 기준, 빨간날 별도 1.5배를 원하면 추가수당형을 고른다.
    salarySection.addView(formLabel("공휴일 급여 방식 (빨간날)"));
    final String[] holidayMode = {isNew ? PayRules.HOLIDAY_LEGAL : PayRules.normalizeHolidayPayMode(existing.holidayPayMode)};
    final TextView holLegalChip = choiceChip("법정 기준 · 0.5배 가산", PayRules.HOLIDAY_LEGAL.equals(holidayMode[0]), () -> {});
    final TextView holExtraChip = choiceChip("추가수당형 · 별도 1.5배", PayRules.HOLIDAY_EXTRA_15.equals(holidayMode[0]), () -> {});
    final TextView holNotice = textLabel(PayRules.holidayPayModeLabel(holidayMode[0]), Views.CAPTION, R.color.op_text_secondary, false);
    holNotice.setLineSpacing(0, 1.15f);
    final Runnable refreshHol = () -> {
      boolean extra = PayRules.HOLIDAY_EXTRA_15.equals(holidayMode[0]);
      restyleChip(holLegalChip, !extra);
      restyleChip(holExtraChip, extra);
      holNotice.setText(PayRules.holidayPayModeLabel(holidayMode[0]));
      holNotice.setTextColor(ink(extra ? R.color.op_primary : R.color.op_text_secondary));
    };
    holLegalChip.setOnClickListener(v -> {
      holidayMode[0] = PayRules.HOLIDAY_LEGAL;
      refreshHol.run();
    });
    holExtraChip.setOnClickListener(v -> {
      holidayMode[0] = PayRules.HOLIDAY_EXTRA_15;
      refreshHol.run();
    });
    LinearLayout holRow = chipRow();
    holRow.addView(holLegalChip);
    holRow.addView(holExtraChip);
    salarySection.addView(scrollRow(holRow), new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams hnLp = new LinearLayout.LayoutParams(-1, -2);
    hnLp.setMargins(dp(2), dp(4), 0, dp(4));
    salarySection.addView(holNotice, hnLp);
    refreshHol.run();

    // ---- v0.2.6: 기본 출퇴근 시간(예: 16:00~22:00) — 범위 밖 근무는 자동 연장 1.5배
    salarySection.addView(formLabel("기본 출퇴근 시간 (예: 16:00~22:00)"));
    // v0.2.8: 「기본 출퇴근 시간 사용」을 끄면 제목과 시각 버튼 줄도 함께 숨겨 빈 라벨만 남지 않게 한다.
    final View regTitle = salarySection.getChildAt(salarySection.getChildCount() - 1);
    final boolean[] regEnabled = {isNew || RegularHours.isSet(existing.regularStartMin, existing.regularEndMin)};
    int initRegStart = isNew || !RegularHours.isSet(existing.regularStartMin, existing.regularEndMin) ? 16 * 60 : existing.regularStartMin;
    int initRegEnd = isNew || !RegularHours.isSet(existing.regularStartMin, existing.regularEndMin) ? 22 * 60 : existing.regularEndMin;
    final Button regStartBtn = timePickerField(PayRules.clockLabel(initRegStart).replace("익일 ", ""), initRegStart);
    final Button regEndBtn = timePickerField(PayRules.clockLabel(initRegEnd).replace("익일 ", ""), initRegEnd);
    LinearLayout regRow = new LinearLayout(this);
    regRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout regLeft = new LinearLayout(this);
    regLeft.setOrientation(LinearLayout.VERTICAL);
    regLeft.addView(formLabel("기본 출근"));
    regLeft.addView(regStartBtn);
    LinearLayout regRight = new LinearLayout(this);
    regRight.setOrientation(LinearLayout.VERTICAL);
    regRight.addView(formLabel("기본 퇴근 (자정 넘기면 02:00)"));
    regRight.addView(regEndBtn);
    LinearLayout.LayoutParams regHalf1 = new LinearLayout.LayoutParams(0, -2, 1f);
    regHalf1.setMargins(0, 0, dp(8), 0);
    regRow.addView(regLeft, regHalf1);
    regRow.addView(regRight, new LinearLayout.LayoutParams(0, -2, 1f));
    salarySection.addView(regRow);
    final LinearLayout regBody = new LinearLayout(this);
    regBody.setOrientation(LinearLayout.VERTICAL);
    final TextView regNotice = textLabel("", Views.CAPTION, R.color.op_text_secondary, true);
    LinearLayout.LayoutParams rnlp = new LinearLayout.LayoutParams(-1, -2);
    rnlp.setMargins(dp(2), dp(4), 0, 0);
    regBody.addView(regNotice, rnlp);
    final boolean[] nightAllow = {isNew || existing.nightAllowance};
    Views.toggleRow(regBody, "야간(22:00~06:00) 연장에 야간 가산 0.5배", "기본 시간 밖 연장이 22:00~06:00에 걸치면 1.5배에 0.5배를 더합니다.", nightAllow[0],
        (buttonView, isChecked) -> nightAllow[0] = isChecked);
    final Runnable[] refreshReg = new Runnable[1];
    refreshReg[0] = () -> {};
    Views.toggleRow(salarySection, "기본 출퇴근 시간 사용", "끄면 기본 시간 없이 기존 월급제 계산 그대로입니다.", regEnabled[0],
        (buttonView, isChecked) -> {
          regEnabled[0] = isChecked;
          if (refreshReg[0] != null) refreshReg[0].run();
        });
    salarySection.addView(regBody);
    regStartBtn.addTextChangedListener(watcherOf(() -> { if (refreshReg[0] != null) refreshReg[0].run(); }));
    regEndBtn.addTextChangedListener(watcherOf(() -> { if (refreshReg[0] != null) refreshReg[0].run(); }));

    salarySection.addView(formLabel("한 달 고정 휴무일 (회)"));
    final String offDaysInit = isNew || existing.monthlyOffDays <= 0 ? "" : String.valueOf(existing.monthlyOffDays);
    final EditText offDaysEdit = field("예: 6", draft != null ? draft.getString("offDays", offDaysInit) : offDaysInit, InputType.TYPE_CLASS_NUMBER);
    salarySection.addView(offDaysEdit);
    final NumberCheck offDaysCheck = attachNumberCheck(salarySection, offDaysEdit, 0, 31, "한 달 고정 휴무일(회)", true);
    Views.caption(salarySection, "한 달에 쉬는 날 수입니다. 달력 날짜 상세의 정기 휴무 사용/남음 계산에 쓰입니다.");

    salarySection.addView(formLabel("연간 유급휴가 (일, 기본 15)"));
    final String annualLeaveInit = LeaveBalance.dayLabel(isNew ? LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS : existing.annualPaidLeaveDays);
    final EditText annualLeaveEdit = field("예: 15", draft != null ? draft.getString("annualLeave", annualLeaveInit) : annualLeaveInit, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    salarySection.addView(annualLeaveEdit);
    final DecimalCheck annualLeaveCheck = attachDecimalCheck(salarySection, annualLeaveEdit, 0, LeaveBalance.MAX_ANNUAL_PAID_DAYS, "연간 유급휴가(일)", true);
    Views.caption(salarySection, "연차·반차(0.5일) 사용 시 차감되는 한 해 유급휴가 일수입니다(0.5일 단위).");

    salarySection.addView(formLabel("월 고정 수당 (원/월, 선택)"));
    final String allowInit = isNew || existing.fixedAllowance <= 0 ? "" : String.valueOf(existing.fixedAllowance);
    final EditText allowEdit = field("예: 200000", draft != null ? draft.getString("allow", allowInit) : allowInit, InputType.TYPE_CLASS_NUMBER);
    salarySection.addView(allowEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(salarySection, allowEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpAllowCheck = attachMoneyCheck(salarySection, allowEdit, 0L, PayStore.MAX_FIXED_ALLOWANCE, "월 고정 수당", true);
    Views.caption(salarySection, "직책·자격·포괄고정 수당처럼 매달 고정으로 받는 과세 수당입니다. 통상시급 환산에 포함합니다.");

    salarySection.addView(formLabel("월 비과세 식대 (원/월, 선택)"));
    final String fixedMealInit = isNew || existing.fixedMealNonTax <= 0 ? "" : String.valueOf(existing.fixedMealNonTax);
    final EditText fixedMealEdit = field("예: 200000", draft != null ? draft.getString("fixedMeal", fixedMealInit) : fixedMealInit, InputType.TYPE_CLASS_NUMBER);
    salarySection.addView(fixedMealEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(salarySection, fixedMealEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpFixedMealCheck = attachMoneyCheck(salarySection, fixedMealEdit, 0L, PayStore.MAX_FIXED_ALLOWANCE, "월 비과세 식대", true);
    final TextView fixedMealNotice = textLabel("", Views.CAPTION, R.color.op_text_secondary, false);
    LinearLayout.LayoutParams fmlp = new LinearLayout.LayoutParams(-1, -2);
    fmlp.setMargins(dp(2), dp(4), 0, 0);
    salarySection.addView(fixedMealNotice, fmlp);
    final Runnable refreshFixedMeal = () -> {
      long v = wpFixedMealCheck.valueOrZero();
      if (v <= 0) {
        fixedMealNotice.setText("월 " + PayRules.won(PayRules.MEAL_NONTAX_MONTHLY_LIMIT) + "원까지 비과세입니다.");
        fixedMealNotice.setTextColor(ink(R.color.op_text_secondary));
      } else if (v <= PayRules.MEAL_NONTAX_MONTHLY_LIMIT) {
        fixedMealNotice.setText("전액 비과세 — 월 " + PayRules.won(PayRules.MEAL_NONTAX_MONTHLY_LIMIT) + "원 한도 안입니다.");
        fixedMealNotice.setTextColor(ink(R.color.op_success));
      } else {
        fixedMealNotice.setText("비과세 " + PayRules.won(PayRules.MEAL_NONTAX_MONTHLY_LIMIT) + "원 + 한도 초과 "
            + PayRules.won(PayRules.mealTaxableExcess(v)) + "원은 과세 처리됩니다.");
        fixedMealNotice.setTextColor(ink(R.color.op_warning));
      }
    };
    refreshFixedMeal.run();
    fixedMealEdit.addTextChangedListener(watcherOf(refreshFixedMeal));

    salarySection.addView(formLabel("통상시급 (원/시간, 비우면 자동)"));
    final String autoWageInit = isNew || existing.hourlyWage <= 0 ? "" : String.valueOf(existing.hourlyWage);
    final EditText autoWageEdit = field("비우면 (기본급 + 고정수당) ÷ 209", draft != null ? draft.getString("autoWage", autoWageInit) : autoWageInit, InputType.TYPE_CLASS_NUMBER);
    salarySection.addView(autoWageEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(salarySection, autoWageEdit, MoneyInput.STEPS_HOURLY);
    final MoneyCheck wpAutoWageCheck = attachMoneyCheck(salarySection, autoWageEdit, 0L, PayStore.MAX_HOURLY_WAGE, "통상시급", true);
    final TextView autoWageNotice = textLabel("", Views.CAPTION, R.color.op_text_secondary, false);
    LinearLayout.LayoutParams awlp = new LinearLayout.LayoutParams(-1, -2);
    awlp.setMargins(dp(2), dp(4), 0, 0);
    salarySection.addView(autoWageNotice, awlp);
    final Runnable refreshAutoWage = () -> {
      long base = wpSalaryCheck.valueOrZero();
      long allow = wpAllowCheck.valueOrZero();
      long direct = wpAutoWageCheck.valueOrZero();
      long auto = PayRules.salaryHourlyRate(base, allow);
      if (direct > 0) {
        autoWageNotice.setText("직접 입력한 통상시급 " + PayRules.won(direct) + "원을 연장·야간·휴일 가산 환산에 씁니다.");
      } else {
        autoWageNotice.setText("자동: (기본급 " + PayRules.won(base) + "원 + 고정수당 " + PayRules.won(allow) + "원) ÷ 209 = " + PayRules.won(auto) + "원");
      }
    };
    refreshAutoWage.run();
    autoWageEdit.addTextChangedListener(watcherOf(refreshAutoWage));
    salaryEdit.addTextChangedListener(watcherOf(refreshAutoWage));
    allowEdit.addTextChangedListener(watcherOf(refreshAutoWage));
    // v0.2.6: 기본 시간 안/밖 미리보기 — 기본급·고정수당을 바꾸면 통상시급 미리보기도 함께 갱신한다.
    refreshReg[0] = () -> {
      int rs = parseClockMinutes(regStartBtn.getText().toString(), -1);
      int re = parseClockMinutes(regEndBtn.getText().toString(), -1);
      regStartBtn.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);
      regEndBtn.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);
      regTitle.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);
      regRow.setVisibility(regEnabled[0] ? View.VISIBLE : View.GONE);
      if (regEnabled[0] && RegularHours.isSet(rs, re)) {
        long base = wpSalaryCheck.valueOrZero();
        long allow = wpAllowCheck.valueOrZero();
        long auto = PayRules.salaryHourlyRate(base, allow);
        regNotice.setText("기본 " + PayRules.hoursLabel(RegularHours.lengthMinutes(rs, re))
            + " · 범위 밖 근무 자동 연장 1.5배 · 통상시급 " + PayRules.won(auto) + "원 (기본급 ÷ 209)");
        regNotice.setTextColor(ink(R.color.op_success));
      } else {
        regNotice.setText("기본 시간 미설정 — 기존 월급제 계산 그대로(기본급 + 5인 이상 가산)");
        regNotice.setTextColor(ink(R.color.op_text_secondary));
      }
    };
    refreshReg[0].run();
    salaryEdit.addTextChangedListener(watcherOf(() -> { if (refreshReg[0] != null) refreshReg[0].run(); }));
    allowEdit.addTextChangedListener(watcherOf(() -> { if (refreshReg[0] != null) refreshReg[0].run(); }));
    Views.caption(salarySection, "비워 두면 (월 기본급 + 월 고정 수당) ÷ 209시간 자동 환산 통상시급으로 연장·야간·휴일 가산을 계산합니다.");

    // ---- 공통 입력칸
    content.addView(formLabel("기본 휴게시간 (분)"));
    final String wpBreakInit = String.valueOf(isNew ? 0 : existing.breakMinutes);
    final EditText breakEdit = field("30", draft != null ? draft.getString("break", wpBreakInit) : wpBreakInit, InputType.TYPE_CLASS_NUMBER);
    content.addView(breakEdit);
    final NumberCheck wpBreakCheck = attachNumberCheck(content, breakEdit, 0, 600, "기본 휴게시간(분)", true);

    final boolean[] fivePlus = {draft != null ? draft.getBoolean("fivePlus", !isNew && existing.fivePlus) : (!isNew && existing.fivePlus)};
    Views.toggleRow(content, "상시 5인 이상 사업장", "켜면 연장(1일 8h·주 40h 초과)·야간(22~06시)·휴일(1.5배/8h 초과 2배) 가산 50%가 붙습니다. 끄면 가산 없이 기본급만 계산합니다.", fivePlus[0],
        (buttonView, isChecked) -> fivePlus[0] = isChecked);

    content.addView(formLabel("세금·공제 방식"));
    final String[] taxMode = {draft != null ? draft.getString("taxMode", isNew ? PayRules.TAX_NONE : PayRules.normalizeTaxMode(existing.taxMode)) : (isNew ? PayRules.TAX_NONE : PayRules.normalizeTaxMode(existing.taxMode))};
    final LinearLayout taxRow = chipRow();
    final String[] taxKeys = {PayRules.TAX_NONE, PayRules.TAX_FREELANCE, PayRules.TAX_INSURANCE};
    final String[] taxLabels = {"공제 없음", "3.3%", "4대보험"};
    final List<TextView> taxChips = new ArrayList<>();
    for (int i = 0; i < taxKeys.length; i++) {
      final String key = taxKeys[i];
      TextView chip = choiceChip(taxLabels[i], key.equals(taxMode[0]), () -> {
        taxMode[0] = key;
        for (int k = 0; k < taxChips.size(); k++) restyleChip(taxChips.get(k), taxKeys[k].equals(taxMode[0]));
      });
      taxChips.add(chip);
      taxRow.addView(chip);
    }
    content.addView(scrollRow(taxRow), new LinearLayout.LayoutParams(-1, -2));
    Views.caption(content, "3.3% = 소득세 3% + 지방소득세 0.3% · 4대보험 근로자 부담(2026) = 국민연금 4.75% + 건강보험 3.595% + 장기요양(건강보험료×13.14%) + 고용보험 0.9%.");

    // v0.3.2: 정산 기간(Pay Period) 프리셋 — 매월 1일~말일 / 전월 16일~당월 15일 / 사용자 지정 시작일(1~28일)
    content.addView(formLabel("급여 정산 기간"));
    final String[] periodPreset = {draft != null ? draft.getString("periodPreset", isNew ? PayPeriod.PRESET_MONTH : PayPeriod.presetOf(existing.payStartDay, existing.payPeriodMode)) : (isNew ? PayPeriod.PRESET_MONTH : PayPeriod.presetOf(existing.payStartDay, existing.payPeriodMode))};
    final int[] customStartDay = {PayCycle.normalizeStartDay(draft != null ? draft.getInt("customStartDay", isNew ? 1 : existing.payStartDay) : (isNew ? 1 : existing.payStartDay))};
    final String[] presetKeys = {PayPeriod.PRESET_MONTH, PayPeriod.PRESET_PREV16, PayPeriod.PRESET_CUSTOM};
    final LinearLayout presetRow = chipRow();
    final List<TextView> presetChips = new ArrayList<>();
    final EditText customStartEdit = field("1", draft != null ? draft.getString("customStart", String.valueOf(customStartDay[0])) : String.valueOf(customStartDay[0]), InputType.TYPE_CLASS_NUMBER);
    final LinearLayout customBox = new LinearLayout(this);
    customBox.setOrientation(LinearLayout.VERTICAL);
    customBox.addView(formLabel("매월 며칠부터 정산할까요? (1~28일)"));
    customBox.addView(customStartEdit);
    final NumberCheck customStartCheck = attachNumberCheck(customBox, customStartEdit, 1, 28, "정산 시작일", false);
    Views.caption(customBox, "25일이면 매월 25일~다음 달 24일을 한 정산 기간으로 계산합니다.");
    final TextView periodPreview = textLabel("", Views.CAPTION, R.color.op_text_secondary, true);
    periodPreview.setLineSpacing(0, 1.15f);
    final Runnable refreshPeriod = () -> {
      for (int i = 0; i < presetChips.size(); i++) restyleChip(presetChips.get(i), presetKeys[i].equals(periodPreset[0]));
      boolean custom = PayPeriod.PRESET_CUSTOM.equals(periodPreset[0]);
      customBox.setVisibility(custom ? View.VISIBLE : View.GONE);
      int sd = custom ? PayCycle.normalizeStartDay(parseIntOr(customStartEdit.getText().toString(), 1))
          : PayPeriod.startDayForPreset(periodPreset[0], customStartDay[0]);
      String md = PayPeriod.modeForPreset(periodPreset[0]);
      LocalDate[] pv = PayPeriod.rangeFor(payYear, payMonth, sd, md);
      periodPreview.setText("이번 정산(" + payMonth + "월) → " + PayPeriod.compactRange(pv[0], pv[1]) + " · " + PayPeriod.describe(sd, md));
    };
    for (int i = 0; i < presetKeys.length; i++) {
      final String key = presetKeys[i];
      TextView chip = choiceChip(PayPeriod.presetLabel(key), key.equals(periodPreset[0]), () -> {
        if (PayPeriod.PRESET_CUSTOM.equals(periodPreset[0]) && !key.equals(PayPeriod.PRESET_CUSTOM)) {
          customStartDay[0] = PayCycle.normalizeStartDay(parseIntOr(customStartEdit.getText().toString(), customStartDay[0]));
        }
        periodPreset[0] = key;
        if (PayPeriod.PRESET_CUSTOM.equals(key)) customStartEdit.setText(String.valueOf(customStartDay[0]));
        refreshPeriod.run();
      });
      presetChips.add(chip);
      presetRow.addView(chip);
    }
    content.addView(scrollRow(presetRow), new LinearLayout.LayoutParams(-1, -2));
    content.addView(customBox, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
    plp.setMargins(dp(2), dp(6), 0, dp(4));
    content.addView(periodPreview, plp);
    customStartEdit.addTextChangedListener(watcherOf(refreshPeriod));
    refreshPeriod.run();

    content.addView(formLabel("급여 지급일 (1~31일, 비우면 미설정)"));
    int initPayDay = isNew ? 0 : existing.payDay;
    final String payDayInit = initPayDay > 0 ? String.valueOf(initPayDay) : "";
    final EditText payDayEdit = field("예: 10", draft != null ? draft.getString("payDay", payDayInit) : payDayInit, InputType.TYPE_CLASS_NUMBER);
    content.addView(payDayEdit);
    final NumberCheck payDayCheck = attachNumberCheck(content, payDayEdit, 0, 31, "급여 지급일", true);
    Views.caption(content, "설정하면 달력 요약에 다음 급여일 D-day 배지가 표시됩니다. 29~31일은 짧은 달의 말일로 당겨집니다.");

    content.addView(formLabel("결근 차감 (원/결근일, 선택)"));
    final String absentInit = String.valueOf(isNew ? 0 : existing.absenceDeduct);
    final EditText absentEdit = field("0", draft != null ? draft.getString("absent", absentInit) : absentInit, InputType.TYPE_CLASS_NUMBER);
    content.addView(absentEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(content, absentEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpAbsentCheck = attachMoneyCheck(content, absentEdit, 0L, PayStore.MAX_ALLOWANCE, "결근 차감", true);
    Views.caption(content, "결근 표시가 있는 날 하루당 차감합니다. 연차·반차·무급휴가에는 적용하지 않습니다.");

    content.addView(formLabel("월 목표 실수령액 (원, 비우면 미설정)"));
    final String goalInit = isNew || existing.monthlyGoal <= 0 ? "" : String.valueOf(existing.monthlyGoal);
    final EditText goalEdit = field("예: 2000000", draft != null ? draft.getString("goal", goalInit) : goalInit, InputType.TYPE_CLASS_NUMBER);
    content.addView(goalEdit);
    // v0.4.7: 금액 보정 스텝·단축 금액 칩 — MoneyCheck 바로 위에 붙인다.
    attachMoneySteps(content, goalEdit, MoneyInput.STEPS_SALARY);
    final MoneyCheck wpGoalCheck = attachMoneyCheck(content, goalEdit, 0L, PayStore.MAX_MONTHLY_GOAL, "월 목표 실수령액", true);
    Views.caption(content, "설정하면 달력·급여 요약에 목표 대비 진행률 막대가 표시됩니다. 전체 보기에서는 목표가 설정된 근무지 금액을 합산합니다.");

    content.addView(formLabel("메모 (선택)"));
    final EditText memoEdit = field("예: 사장님 연락처, 급여일", draft != null ? draft.getString("memo", isNew ? "" : existing.memo) : (isNew ? "" : existing.memo), InputType.TYPE_CLASS_TEXT);
    content.addView(memoEdit);

    // 모드 칩 — 고른 모드의 입력칸만 보여 준다.
    hourlyModeChip.setOnClickListener(v -> {
      payMode[0] = PayRules.PAY_HOURLY;
      applyMode[0].run();
    });
    salaryModeChip.setOnClickListener(v -> {
      payMode[0] = PayRules.PAY_SALARY;
      applyMode[0].run();
    });
    applyMode[0] = () -> {
      boolean hourly = PayRules.PAY_HOURLY.equals(payMode[0]);
      restyleChip(hourlyModeChip, hourly);
      restyleChip(salaryModeChip, !hourly);
      hourlySection.setVisibility(hourly ? View.VISIBLE : View.GONE);
      salarySection.setVisibility(hourly ? View.GONE : View.VISIBLE);
      hourlyModeChip.setContentDescription("시급제 (알바)" + (hourly ? " 선택됨" : ""));
      salaryModeChip.setContentDescription("월급제 (정규직)" + (!hourly ? " 선택됨" : ""));
    };
    applyMode[0].run();

    // 수정 다이얼로그에서 삭제를 누르면 부모 수정 창을 먼저 닫은 뒤 삭제 확인을 띄운다.
    // 부모가 남아 있으면 삭제 후 [저장]을 눌러 이미 지워진 근무지를 저장하는 버그가 생긴다.
    final Dialog[] editorRef = new Dialog[1];
    if (!isNew) {
      LinearLayout delRow = Views.actions(content);
      Views.dangerButton(delRow, "이 근무지 삭제", () -> {
        if (editorRef[0] != null) editorRef[0].dismiss();
        main.post(() -> confirmDeleteWorkplace(existing));
      });
    }

    editorRef[0] = showFormDialog(isNew ? "근무지 추가" : "근무지 수정", content, isNew ? "추가" : "수정 저장", "취소", () -> {
      if (!isNew && !data.workplaces.contains(existing)) {
        toast("이미 삭제된 근무지입니다");
        return true;
      }
      String name = nameEdit.getText().toString().trim();
      if (name.isEmpty()) {
        toast("근무지 이름을 입력해 주세요");
        return false;
      }
      final String mode = payMode[0];
      final boolean salaried = PayRules.PAY_SALARY.equals(mode);
      // v0.4.6: 고른 급여 모드의 금액 칸과 공통 금액 칸을 모두 먼저 검증한다(인라인 오류 + 토스트 + 저장 차단).
      if (salaried) {
        if (!requireMoney(wpSalaryCheck) || !requireMoney(wpAllowCheck) || !requireMoney(wpFixedMealCheck)
            || !requireMoney(wpAutoWageCheck)) return false;
      } else {
        if (!requireMoney(wpWageCheck) || !requireMoney(wpMealCheck)) return false;
      }
      if (!requireMoney(wpAbsentCheck) || !requireMoney(wpGoalCheck)) return false;
      long baseSalary = salaried ? wpSalaryCheck.value() : 0L;
      long wage = salaried ? wpAutoWageCheck.value() : wpWageCheck.value();
      if (!salaried && wage <= 0) {
        toast("시급을 입력해 주세요");
        return false;
      }
      if (salaried && baseSalary <= 0) {
        toast("월 기본급을 입력해 주세요");
        return false;
      }
      if (!requireNumber(offDaysCheck) || !requireDecimal(annualLeaveCheck) || !requireNumber(wpBreakCheck)
          || !requireNumber(customStartCheck) || !requireNumber(payDayCheck)) return false;
      int br = Math.max(0, Math.min(600, parseIntOr(breakEdit.getText().toString(), 0)));
      String preset = periodPreset[0];
      int startDay = PayPeriod.PRESET_CUSTOM.equals(preset)
          ? PayCycle.normalizeStartDay(parseIntOr(customStartEdit.getText().toString(), 1))
          : PayPeriod.startDayForPreset(preset, customStartDay[0]);
      String periodMode = PayPeriod.modeForPreset(preset);
      Workplace w = isNew ? new Workplace(PayData.newId("w", data.workplaceIds()), name, color[0], wage) : existing;
      w.name = name;
      w.color = color[0];
      w.payType = mode;
      w.hourlyWage = wage;
      // v0.2.3: 정규직(월급제) 월 기본급·한 달 고정 휴무일(0~31). v0.2.4: 시급제로 바꾸면 월급제 값은 지운다.
      w.baseSalary = salaried ? baseSalary : 0;
      w.monthlyOffDays = salaried ? PayRules.normalizeOffDays(parseIntOr(offDaysEdit.getText().toString(), 0)) : 0;
      w.fixedAllowance = salaried ? wpAllowCheck.value() : 0;
      w.fixedMealNonTax = salaried ? wpFixedMealCheck.value() : 0;
      // v0.2.6: 정직원 기본 출퇴근 시간·야간 가산·연간 유급휴가.
      int regStart = regEnabled[0] ? parseClockMinutes(regStartBtn.getText().toString(), -1) : RegularHours.UNSET;
      int regEnd = regEnabled[0] ? parseClockMinutes(regEndBtn.getText().toString(), -1) : RegularHours.UNSET;
      boolean regOk = salaried && RegularHours.isSet(regStart, regEnd);
      w.regularStartMin = regOk ? RegularHours.normalizeClock(regStart) : RegularHours.UNSET;
      w.regularEndMin = regOk ? RegularHours.normalizeClock(regEnd) : RegularHours.UNSET;
      w.nightAllowance = nightAllow[0];
      w.holidayPayMode = salaried ? PayRules.normalizeHolidayPayMode(holidayMode[0]) : PayRules.HOLIDAY_LEGAL;
      w.annualPaidLeaveDays = LeaveBalance.normalizeAnnualDays(
          parseDoubleOr(annualLeaveEdit.getText().toString(), LeaveBalance.DEFAULT_ANNUAL_PAID_DAYS));
      w.breakMinutes = br;
      w.fivePlus = fivePlus[0];
      w.weeklyAllowance = weeklyAllowance[0];
      w.taxMode = taxMode[0];
      w.payStartDay = startDay;
      w.payPeriodMode = periodMode;
      w.payDay = PayCycle.normalizePayDay(parseIntOr(payDayEdit.getText().toString(), 0));
      w.mealAllowance = salaried ? 0 : wpMealCheck.value();
      w.absenceDeduct = wpAbsentCheck.value();
      w.monthlyGoal = wpGoalCheck.value();
      w.memo = memoEdit.getText().toString().trim();
      if (isNew) data.workplaces.add(w);
      if (activeWorkplaceId.isEmpty() || data.workplace(activeWorkplaceId) == null) activeWorkplaceId = w.id;
      saveData();
      toast(isNew ? "근무지를 추가했습니다" : "근무지를 저장했습니다");
      return true;
    }, null, false);
    if (editorRef[0] != null) {
      // v0.0.8: 야간/주간 모드가 바뀌면 같은 대상으로 새 팔레트에 다시 연다.
      activeDialogRebuilder = () -> openWorkplaceEditor(isNew ? null : existing);
      // v0.4.6: 입력 중 글자·오류를 테마 전환·재생성 뒤에도 복원할 캐처.
      activeDialogFormDraft = () -> {
        Bundle b = new Bundle();
        b.putString("_kind", "wp");
        b.putString("id", isNew ? "" : existing.id);
        b.putString("name", nameEdit.getText().toString());
        b.putInt("color", color[0]);
        b.putString("payMode", payMode[0]);
        b.putString("wage", wageEdit.getText().toString());
        b.putString("meal", mealEdit.getText().toString());
        b.putString("salary", salaryEdit.getText().toString());
        b.putString("offDays", offDaysEdit.getText().toString());
        b.putString("annualLeave", annualLeaveEdit.getText().toString());
        b.putString("allow", allowEdit.getText().toString());
        b.putString("fixedMeal", fixedMealEdit.getText().toString());
        b.putString("autoWage", autoWageEdit.getText().toString());
        b.putString("break", breakEdit.getText().toString());
        b.putString("customStart", customStartEdit.getText().toString());
        b.putInt("customStartDay", customStartDay[0]);
        b.putString("periodPreset", periodPreset[0]);
        b.putString("payDay", payDayEdit.getText().toString());
        b.putString("absent", absentEdit.getText().toString());
        b.putString("goal", goalEdit.getText().toString());
        b.putString("memo", memoEdit.getText().toString());
        b.putBoolean("fivePlus", fivePlus[0]);
        b.putString("taxMode", taxMode[0]);
        return b;
      };
    }
  }

  /** v0.2.4: 입력칸 변경을 Runnable로 묶는 TextWatcher. */
  private TextWatcher watcherOf(final Runnable r) {
    return new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) { r.run(); }
    };
  }

  private void restyleColorDots(List<View> dots, int selected) {
    for (int i = 0; i < dots.size(); i++) {
      GradientDrawable d = new GradientDrawable();
      d.setShape(GradientDrawable.OVAL);
      d.setColor(Workplace.Colors.colorOf(i));
      if (i == selected) {
        d.setStroke(dp(3), ink(R.color.op_text));
      } else {
        d.setStroke(Math.max(1, dp(1)), ink(R.color.op_outline));
      }
      dots.get(i).setBackground(d);
    }
  }

  // ---- TEMPLATES

  private void buildTemplatesCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    if (data.templates.isEmpty()) {
      Views.body(card, "등록된 템플릿이 없습니다.");
    }
    for (final ShiftTemplate t : data.templates) {
      // v0.2.7: 글은 전체 폭, [수정]·[삭제]는 오른쪽 정렬 아래 줄에 8dp 간격으로.
      LinearLayout block = new LinearLayout(this);
      block.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
      rlp.setMargins(0, dp(4), 0, dp(10));
      card.addView(block, rlp);
      LinearLayout words = new LinearLayout(this);
      words.setOrientation(LinearLayout.VERTICAL);
      block.addView(words, new LinearLayout.LayoutParams(-1, -2));
      Workplace tw = data.workplace(t.workplaceId);
      words.addView(textLabel(t.name, Views.BODY, R.color.op_text, true));
      String sub = t.timeLabel() + " · 휴게 " + t.breakMinutes + "분" + (tw != null ? " · " + tw.name : " · 모든 근무지");
      words.addView(textLabel(sub, Views.CAPTION, R.color.op_text_secondary, false));
      // v0.1.2: 템플릿도 시간을 잘못 넣었으면 바로 고칠 수 있게 [수정] 버튼을 둔다.
      Button tplEdit = smallButton("수정", true, () -> openTemplateEditor(t));
      tplEdit.setContentDescription(t.name + " 템플릿 수정");
      Button tplDel = smallButton("삭제", false, () -> {
        data.templates.remove(t);
        saveData();
        toast("템플릿을 삭제했습니다");
        render();
      });
      LinearLayout rowActs = actionPair(tplEdit, tplDel);
      rowActs.setGravity(Gravity.END);
      LinearLayout.LayoutParams ralp = new LinearLayout.LayoutParams(-1, -2);
      ralp.setMargins(0, dp(6), 0, 0);
      block.addView(rowActs, ralp);
    }
    LinearLayout actions = Views.actions(card);
    Views.primaryButton(actions, "+ 템플릿 추가", this::openTemplateEditor);
    Views.caption(card, "날짜를 눌러 연 날짜 상세에서 템플릿을 누르면 그 날 근무로 바로 추가됩니다.");
  }

  private void openTemplateEditor() {
    openTemplateEditor(null);
  }

  /** v0.1.2: existing이 있으면 템플릿 수정 창(시작·종료는 버튼형 시간 피커), 없으면 추가 창. */
  private void openTemplateEditor(final ShiftTemplate existing) {
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    content.addView(formLabel("템플릿 이름"));
    final EditText nameEdit = field("예: 오픈, 마감, 주말", existing != null ? existing.name : "", InputType.TYPE_CLASS_TEXT);
    content.addView(nameEdit);

    content.addView(formLabel("근무지 (비우면 모든 근무지)"));
    final String[] wid = {existing != null && data.workplace(existing.workplaceId) != null ? existing.workplaceId : ""};
    final LinearLayout wRow = chipRow();
    final List<TextView> chips = new ArrayList<>();
    final String[] ids = new String[data.workplaces.size() + 1];
    final String[] labels = new String[data.workplaces.size() + 1];
    ids[0] = "";
    labels[0] = "모든 근무지";
    chips.add(choiceChip(labels[0], wid[0].isEmpty(), () -> {
      wid[0] = "";
      for (int i = 0; i < chips.size(); i++) restyleChip(chips.get(i), ids[i].equals(wid[0]));
    }));
    wRow.addView(chips.get(0));
    for (int i = 0; i < data.workplaces.size(); i++) {
      ids[i + 1] = data.workplaces.get(i).id;
      labels[i + 1] = data.workplaces.get(i).name;
      final int idx = i + 1;
      TextView chip = choiceChip(labels[idx], ids[idx].equals(wid[0]), () -> {
        wid[0] = ids[idx];
        for (int k = 0; k < chips.size(); k++) restyleChip(chips.get(k), ids[k].equals(wid[0]));
      });
      chips.add(chip);
      wRow.addView(chip);
    }
    content.addView(scrollRow(wRow), new LinearLayout.LayoutParams(-1, -2));

    LinearLayout timeRow = new LinearLayout(this);
    timeRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    left.addView(formLabel("시작 (누르면 시/분 선택)"));
    final Button startEdit = timePickerField(existing != null ? PayRules.clockLabel(existing.startMin).replace("익일 ", "") : "09:00", DateTimeInput.DEFAULT_START_MIN);
    left.addView(startEdit);
    LinearLayout right = new LinearLayout(this);
    right.setOrientation(LinearLayout.VERTICAL);
    right.addView(formLabel("종료 (자정 넘기면 다음 날)"));
    final Button endEdit = timePickerField(existing != null ? PayRules.clockLabel(existing.endMin).replace("익일 ", "") : "15:00",
        existing != null ? DateTimeInput.normalizeMinutes(existing.endMin) : DateTimeInput.DEFAULT_END_MIN);
    right.addView(endEdit);
    LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1f);
    half.setMargins(0, 0, dp(8), 0);
    timeRow.addView(left, half);
    timeRow.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
    content.addView(timeRow);

    content.addView(formLabel("휴게시간 (분)"));
    final EditText breakEdit = field("0", String.valueOf(existing != null ? existing.breakMinutes : 0), InputType.TYPE_CLASS_NUMBER);
    content.addView(breakEdit);
    final NumberCheck tplBreakCheck = attachNumberCheck(content, breakEdit, 0, Shift.MAX_SPAN_MINUTES, "휴게시간(분)", true);
    attachBreakHelper(content, startEdit, endEdit, breakEdit);

    Dialog tplDialog = showFormDialog(existing == null ? "템플릿 추가" : "템플릿 수정", content, existing == null ? "추가" : "수정 저장", "취소", () -> {
      if (existing != null && !data.templates.contains(existing)) {
        toast("이미 삭제된 템플릿입니다");
        return true;
      }
      String name = nameEdit.getText().toString().trim();
      if (name.isEmpty()) {
        toast("템플릿 이름을 입력해 주세요");
        return false;
      }
      int st = parseTimeInput(startEdit.getText().toString());
      int en = parseTimeInput(endEdit.getText().toString());
      if (st < 0 || en < 0) {
        toast("시각을 09:00 형식으로 입력해 주세요");
        return false;
      }
      if (st == en) {
        toast("시작과 종료 시각이 같습니다. 다르게 입력해 주세요");
        return false;
      }
      if (en <= st) en += 1440;
      if (!requireNumber(tplBreakCheck)) return false;
      int br = parseIntOr(breakEdit.getText().toString(), 0);
      if (br < 0 || br >= en - st) {
        toast("휴게시간이 근무 시간보다 깁니다");
        return false;
      }
      if (existing == null) {
        data.templates.add(new ShiftTemplate(PayData.newId("tpl", data.templateIds()), name, wid[0], st, en, br));
        saveData();
        toast("템플릿을 추가했습니다");
      } else {
        existing.name = name;
        existing.workplaceId = wid[0];
        existing.startMin = st;
        existing.endMin = en;
        existing.breakMinutes = br;
        saveData();
        toast("템플릿을 저장했습니다");
      }
      return true;
    }, null, false);
    if (tplDialog != null) {
      // v0.0.8: 야간/주간 모드가 바뀌면 입력칸 그대로 새 팔레트에 다시 연다.
      if (existing == null) {
        activeDialogRebuilder = this::openTemplateEditor;
      } else {
        activeDialogRebuilder = () -> openTemplateEditor(existing);
      }
    }
  }

  // ---- QUICK CLOCK

  private void buildQuickClockCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "CLOCK", "출퇴근 타이머", "출근할 근무지를 고르고 [지금 출근]을 누르세요. 퇴근을 누르면 오늘 근무로 저장됩니다.");
    LinearLayout row = chipRow();
    // v0.3.3: 보관(archived)한 근무지는 출퇴근 근무지 선택 칩에서도 숨긴다(clockIn의 선택 목록과 같은 규칙).
    for (final Workplace w : selectableWorkplaces(null)) {
      row.addView(choiceChip(w.name, w.id.equals(activeWorkplaceId), () -> {
        if (clockInAt() > 0L) {
          toast("출근 중에는 근무지를 바꿀 수 없습니다");
          return;
        }
        activeWorkplaceId = w.id;
        render();
      }));
    }
    card.addView(scrollRow(row), new LinearLayout.LayoutParams(-1, -2));
    Views.divider(card);
    buildTimerStrip(card);
  }

  // ---- THEME

  private void buildThemeCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "THEME", "화면 테마", "라이트는 #F5F6F8, 다크는 #0E1014 단색 배경입니다. 자동은 기기 설정을 따릅니다.");
    final String mode = ThemePreference.mode(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(8), 0, 0);
    card.addView(row, rp);
    Views.langChoiceCell(row, "다크", ThemeMode.DARK.equals(mode), () -> onThemeModeChoice(ThemeMode.DARK));
    Views.langChoiceCell(row, "라이트", ThemeMode.LIGHT.equals(mode), () -> onThemeModeChoice(ThemeMode.LIGHT));
    LinearLayout autoRow = new LinearLayout(this);
    autoRow.setOrientation(LinearLayout.VERTICAL);
    autoRow.setPadding(dp(3), 0, dp(3), 0);
    card.addView(autoRow, new LinearLayout.LayoutParams(-1, -2));
    Views.langChoiceCell(autoRow, "자동 (시스템)", ThemeMode.SYSTEM.equals(mode), () -> onThemeModeChoice(ThemeMode.SYSTEM));
    Views.caption(card, "상단 막대의 해/달 버튼으로도 다크·라이트를 바로 바꿀 수 있습니다.");
  }

  private void onThemeModeChoice(String mode) {
    if (updateBusy || updateChecking) return;
    final String chosen = ThemeMode.normalize(mode);
    if (ThemePreference.mode(this).equals(chosen)) return;
    ThemePreference.setMode(this, chosen);
    recreate();
  }

  // ---- GLASS

  private void buildGlassCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "LIQUID GLASS", "하단 독 · 카드 투명도", "각 슬라이더는 0%(불투명) ~ 100%(완전 투명)이며 즉시 저장됩니다.");
    addGlassSlider(card, "하단 독 투명도", LiquidGlassDrawable.currentDockPercent(this), true, true);
    Views.divider(card);
    addGlassSlider(card, "카드 투명도", LiquidGlassDrawable.currentCardPercent(this), false, false);
    Views.caption(card, "팝업·다이얼로그는 두 슬라이더와 무관하게 항상 불투명(0%)입니다.");
  }

  private void addGlassSlider(LinearLayout card, String labelText, int saved, final boolean dock, boolean first) {
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView name = new TextView(this);
    name.setText(labelText);
    Views.pageText(name, Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
    np.setMargins(0, 0, dp(10), 0);
    head.addView(name, np);
    final TextView value = new TextView(this);
    value.setText(GlassOpacity.label(saved));
    Views.pageText(value, Views.BODY + 1);
    value.setTypeface(Views.medium());
    value.setTextColor(ink(R.color.op_primary));
    value.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));
    value.setPadding(dp(10), dp(3), dp(10), dp(3));
    value.setSingleLine(true);
    value.setGravity(Gravity.CENTER);
    head.addView(value, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
    hp.setMargins(0, dp(first ? 10 : 0), 0, dp(2));
    card.addView(head, hp);

    final SeekBar bar = new SeekBar(this);
    Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);
    card.addView(bar, new LinearLayout.LayoutParams(-1, -2));

    LinearLayout ends = new LinearLayout(this);
    ends.setOrientation(LinearLayout.HORIZONTAL);
    TextView opaque = new TextView(this);
    opaque.setText("0% 불투명");
    Views.pageText(opaque, Views.CAPTION);
    opaque.setTextColor(ink(R.color.op_text_muted));
    ends.addView(opaque, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView clear = new TextView(this);
    clear.setText("100% 완전 투명");
    Views.pageText(clear, Views.CAPTION);
    clear.setTextColor(ink(R.color.op_text_muted));
    clear.setGravity(Gravity.END);
    ends.addView(clear, new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
    ep.setMargins(0, 0, 0, dp(2));
    card.addView(ends, ep);

    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      private void apply(int progress) {
        int pct = GlassOpacity.clamp(progress);
        value.setText(GlassOpacity.label(pct));
        if (dock) {
          LiquidGlassDrawable.saveDockPercent(MainActivity.this, pct);
          LiquidGlassDrawable.previewDockTransparency(pct);
        } else {
          LiquidGlassDrawable.saveCardPercent(MainActivity.this, pct);
          LiquidGlassDrawable.previewCardTransparency(pct);
        }
      }

      @Override
      public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        apply(progress);
      }

      @Override
      public void onStartTrackingTouch(SeekBar seekBar) {}

      @Override
      public void onStopTrackingTouch(SeekBar seekBar) {
        apply(seekBar.getProgress());
      }
    });
  }

  // ---- ICON

  private void buildIconCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "ICON", "런처 아이콘 (5종)", "선택하면 홈 화면 아이콘과 앱 안 상단 로고가 함께 바뀝니다.");
    final int columns = NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp);
    final List<IconChoice.Option> options = IconChoice.options();
    for (int start = 0; start < options.size(); start += columns) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, dp(start == 0 ? 6 : 4), 0, 0);
      card.addView(row, rp);
      int end = Math.min(start + columns, options.size());
      for (int i = start; i < end; i++) {
        final IconChoice.Option option = options.get(i);
        Views.iconChoiceCell(row, iconPreviewRes(option.id), option.label, option.id.equals(iconChoice), () -> onIconChoice(option.id));
      }
      for (int i = end - start; i < columns; i++) {
        row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
      }
    }
    if (iconProblem != null) {
      Views.callout(card, Views.Tone.WARNING, "아이콘 전환 실패", iconProblem);
    } else if (iconNotice != null) {
      Views.callout(card, Views.Tone.SUCCESS, "아이콘을 바꿨습니다", iconNotice);
    }
    Views.caption(card, "현재 아이콘: " + IconChoice.label(iconChoice));
    Views.caption(card, IconChoice.launcherDelayNote());
  }

  private void onIconChoice(final String id) {
    final String chosen = IconChoice.normalize(id);
    if (chosen.equals(iconChoice) && iconProblem == null) return;
    LauncherIcons.Result result = LauncherIcons.apply(this, chosen);
    if (result.ok) {
      iconChoice = chosen;
      iconProblem = null;
      iconNotice = IconChoice.switchNotice(chosen);
    } else {
      iconChoice = LauncherIcons.selected(this);
      iconNotice = null;
      iconProblem = result.error == null ? "아이콘을 바꾸지 못했습니다" : result.error;
    }
    render();
  }

  // ---- UPDATE

  /** v0.4.6: UPDATE 카드 릴리스 노트 한 줄 요약 길이(글자). */
  private static final int UPDATE_NOTES_MAX_CHARS = AppUpdater.NOTES_SUMMARY_CHARS;
  /** v0.6.8 (PadCTS v1.3.23 패리티): 선택한 확인 기록 필터를 기억하는 ui prefs 키 — 앱을 다시 열어도 선택이 남는다. */
  private static final String KEY_UPDATE_HISTORY_FILTER = UpdateHistory.PREF_FILTER;
  /** v0.6.8: 선택한 다운로드 기록 필터를 기억하는 ui prefs 키. */
  private static final String KEY_DOWNLOAD_HISTORY_FILTER = DownloadHistory.PREF_FILTER;
  /** v0.5.2: 확인 기록 필터 칩 상태 — 전체/성공/실패(UpdateHistory.FILTER_*). */
  private String updateHistoryFilter = UpdateHistory.FILTER_ALL;
  /** v0.6.3: 다운로드 기록 필터 칩 상태 — 전체/성공/실패(DownloadHistory.FILTER_*). */
  private String downloadHistoryFilter = DownloadHistory.FILTER_ALL;
  /**
   * v0.6.10 (SmoothOS v0.6.4 패리티): 마지막 렌더가 그린 확인·다운로드 필터 칩 — 분류 칩을 다시 눌러 선택을
   * 풀면 기본 줄의 [전체] 칩으로, 분류 칩·[기록 요약] 바로가기로 켜면 그 분류 칩으로 포커스·스크롤을 옮긴다.
   * render()가 화면을 새로 만들 때마다 비운다.
   */
  private TextView updateAllChipView;
  private final Map<String, TextView> updateCatChipViews = new LinkedHashMap<>();
  private TextView downloadAllChipView;
  private final Map<String, TextView> downloadCatChipViews = new LinkedHashMap<>();
  /** v0.4.8: 업데이트 카드의 긴 릴리스 노트 펼침 상태를 기억하는 ui prefs 키. */
  private static final String KEY_UPDATE_NOTES_OPEN = "update_notes_open";
  /** v0.4.8: 대기 APK SHA-256 전문 펼침 상태를 기억하는 ui prefs 키. */
  private static final String KEY_UPDATE_SHA_OPEN = "update_sha_open";
  /** v0.5.0: 노트 펼침 상태가 어느 새 버전에 속하는지 — 버전이 바뀌면 펼침 상태를 지운다. */
  private static final String KEY_UPDATE_NOTES_VERSION = "update_notes_version";
  /** v0.5.0: SHA-256 펼침 상태가 어느 대기 APK에 속하는지 — 파일이 바뀌거나 없으면 펼침 상태를 지운다. */
  private static final String KEY_UPDATE_SHA_APK = "update_sha_apk";

  private void buildUpdateCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    // v0.6.10: 이번 렌더가 그릴 필터 칩 참조를 다시 모은다.
    updateCatChipViews.clear();
    downloadCatChipViews.clear();
    Views.cardHeader(card, "UPDATE", "앱 업데이트", "GitHub WaraGe/PayCal Releases의 최신 버전을 확인합니다.");

    Views.toggleRow(card, "실행 시 업데이트 알림 팝업", "앱을 열 때 새 버전이 있으면 바로 알려 줍니다. 끄면 [업데이트 확인] 버튼만 동작합니다.",
        UpdateCenter.popupEnabled(this),
        (buttonView, isChecked) -> UpdateCenter.setPopupEnabled(this, isChecked));

    // v0.5.8: 취소 중에는 다시 그려도 진행률 대신 "취소하는 중…"을 유지한다(진행률 동결).
    final boolean histCanceling = updateDownloading && (updateCancelRequested || UpdateCenter.isDownloadCancelling());
    String updateBusyShown = updateBusyText == null || updateBusyText.isEmpty() ? "업데이트 확인 중…" : updateBusyText;
    if (histCanceling) updateBusyShown = UpdateProgress.cancelLine();
    if (updateChecking || updateBusy) addBusyRow(card, updateBusyShown);
    // v0.6.2 (PadCTS v1.3.15 parity): 다운로드 중 진행 줄은 polite 라이브 리전 — 낭독 버킷이 바뀔 때만
    // contentDescription을 갱신해 TalkBack이 10%·1 MB 경계에서만 읽는다. 재생성 뒤 첫 화면은 현재 값으로 시작.
    if (updateDownloading && updateBusyView != null) {
      updateBusyView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      updateBusyView.setContentDescription(updateBusyShown);
      updateAnnounceBucket = UpdateCenter.downloadAnnounceBucket();
    }
    // v0.6.0: 다운로드 중에만 보이는 단색 가로 진행 막대 — 전체 크기를 알면 0~100% 결정적(0% 그라데이션
    // SliderTrack), 모르면 indeterminate, 취소·완료·실패(updateDownloading=false)면 그리지 않는다.
    final int barState = UpdateCenter.downloadProgressBarState(updateDownloading && !histCanceling);
    if (barState != UpdateProgress.BAR_HIDDEN) addUpdateProgressBar(card, barState);
    // v0.5.7: 다운로드 중(재시도 대기 포함)에는 [다운로드 취소] — 워커를 interrupt해 대기를 즉시 끊는다.
    // v0.5.8: 취소 중에는 버튼도 "취소하는 중…" 비활성 + TalkBack 설명도 현재 상태를 말한다.
    if (updateDownloading) {
      LinearLayout cancelRow = Views.actions(card);
      Button cancelBtn = Views.button(cancelRow,
          histCanceling ? UpdateProgress.cancelLine() : "다운로드 취소", this::cancelUpdateDownload);
      cancelBtn.setEnabled(!histCanceling);
      cancelBtn.setAlpha(histCanceling ? 0.45f : 1f);
      cancelBtn.setContentDescription(histCanceling ? "업데이트 다운로드 취소하는 중" : "업데이트 다운로드 취소");
    }
    if (updateNotice != null && !updateNotice.isEmpty()) {
      Views.callout(card, updateNoticeError ? Views.Tone.WARNING : Views.Tone.SUCCESS, updateNoticeError ? "문제" : "완료", updateNotice);
    }

    String cur = "v" + UpdateCenter.currentVersion(this);
    long last = UpdateCenter.lastCheckedMs(this);
    String latest = UpdateCenter.latestVersion(this);
    String err = UpdateCenter.lastError(this);
    final boolean hasNewVersion = UpdateCenter.available(this) && !latest.isEmpty();
    // v0.5.0 pref 위생: 새 버전이 없으면(확인 전·최신·실패) 이전에 펼쳐 둔 노트 상태를 지운다.
    if (!hasNewVersion) {
      SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      if (uiPrefs.contains(KEY_UPDATE_NOTES_OPEN) || uiPrefs.contains(KEY_UPDATE_NOTES_VERSION)) {
        uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).remove(KEY_UPDATE_NOTES_VERSION).apply();
      }
    }
    if (last <= 0L) {
      Views.body(card, "아직 업데이트를 확인하지 않았습니다.");
    } else if (!UpdateCenter.lastCheckOk(this)) {
      // v0.5.4 감사: 마지막 확인이 실패했는데 예전 성공이 남긴 latest로 "최신 버전입니다"를 보여 주지 않는다.
      // v0.5.7: 시간 초과는 예산 라벨(시간 초과 (16초 예산)), 나머지는 정제·토큰 가린 사유.
      String failReason = UpdateHistory.reasonLabel(err);
      Views.body(card, "확인 실패: " + (failReason.isEmpty() ? "알 수 없는 오류" : failReason));
      Views.caption(card, "마지막 확인: " + formatCheckTime(last));
    } else {
      if (UpdateCenter.available(this) && !latest.isEmpty()) Views.body(card, "새 버전 v" + latest + " 있음 (현재 " + cur + ")");
      else if (!latest.isEmpty()) Views.body(card, "최신 버전입니다 (" + cur + ")");
      Views.caption(card, "마지막 확인: " + formatCheckTime(last));
    }
    // v0.4.9: 최근 확인 결과 이력 3줄 — 성공/실패·시각·소요 시간(ms)·(실패 시) 정제한 사유. 손상된 값은 빈 목록.
    // v0.5.1: 줄 문구는 UpdateHistory.line 한 곳에서 만든다(카드·진단 복사가 같은 규칙).
    // v0.5.2: 성공/실패 필터 칩 + 필터에 맞는 줄만 보여 주고, 필터 결과가 없으면 안내 한 줄.
    // v0.5.4: 확인 기록은 최근 1줄만 보이고 [자세히 보기]로 펼친다(펼침 상태는 ui prefs open.update_history).
    //        실패 줄을 탭하면 오류 사유 전문과 실패별 다음 행동 안내를 앱 안 다이얼로그로 보여 준다.
    List<UpdateHistory.Record> checkHistory = UpdateCenter.checkHistory(this);
    // v0.6.1: 받아 둔 대기 APK 정보(이름·용량·SHA-256·서명 키)를 확인·다운로드 기록 상세에 함께 쓴다.
    // 대기 APK 검증(pendingApk)은 카드 그리기에서 여기서 한 번만 불러 아래 받아 둔 업데이트 블록과 같은 값을 쓴다.
    final String pendingApkNow = UpdateCenter.pendingApk(this);
    final long pendingSizeNow = pendingApkNow.isEmpty() ? 0L : UpdateCenter.pendingSizeBytes(this, pendingApkNow);
    final String pendingShaNow = pendingApkNow.isEmpty() ? "" : UpdateCenter.verifiedPendingSha(this);
    // v0.6.3: 상세·롱프레스 복사 본문에 붙는 대기 APK 서명 키 요약(지문·설치된 앱과의 일치 상태).
    final String pendingFpNow = pendingApkNow.isEmpty() ? "" : UpdateCenter.pendingSignerFingerprint(this, pendingApkNow);
    final int pendingSignerNow = pendingApkNow.isEmpty()
        ? UpdateCenter.SIGNER_UNKNOWN : UpdateCenter.signerState(this, pendingApkNow);
    // v0.5.9 (PadCTS v1.3.14 · PadFont v1.3.11 패리티): 최근 다운로드 결과 3건(성공·취소·실패 — 시각·파일·사유).
    // 확인 기록과 별개로 남으며, 같은 줄이 [진단 복사]·[진단 공유] 본문에도 들어간다. [다운로드 기록 지우기]는
    // 확인 기록·받아 둔 업데이트를 건드리지 않는다.
    List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);
    // v0.6.3 (PadGuard v0.3.9 parity): 확인·다운로드 기록이 둘 다 3건 이상이면 기록 영역을 한 줄 요약으로 접는다
    // (펼침 상태는 ui prefs open.update_records). 어느 쪽이든 3건 미만이면 기존처럼 각 블록을 보여 준다.
    final boolean recordsCompressible = UpdateHistory.recordsCompressible(checkHistory, dlHistory);
    final String recordsKey = AccordionPrefs.openPref(UpdateHistory.RECORDS_PREF_KEY);
    final SharedPreferences uiPrefsHist = getSharedPreferences("ui", MODE_PRIVATE);
    if (!recordsCompressible && uiPrefsHist.contains(recordsKey)) {
      uiPrefsHist.edit().remove(recordsKey).apply();
    }
    final boolean recordsExpanded = recordsCompressible
        && AccordionPrefs.bool(Views.prefSnapshot(uiPrefsHist), recordsKey, false);
    final boolean recordsCompressed = recordsCompressible && !recordsExpanded;
    if (recordsCompressed) {
      String recordsSummary = UpdateHistory.recordsSummary(checkHistory, dlHistory);
      if (!recordsSummary.isEmpty()) Views.caption(card, recordsSummary);
      Button recordsToggle = Views.button(Views.actions(card), UpdateHistory.recordsToggleLabel(false), () -> {
        uiPrefsHist.edit().putBoolean(recordsKey, true).apply();
        render();
      });
      recordsToggle.setContentDescription(UpdateHistory.recordsToggleA11y(checkHistory, dlHistory, false));
    }
    // v0.5.8 교차 패치(PadCTS v1.3.13 · PadFont v1.3.10): 기록이 빈 렌더는 기억해 둔 필터 선택을 지우지
    // 않는다 — 필터 선택은 다음 기록이 들어올 때까지 살아 있어야 하고, 지우는 곳은 명시적 [기록 지우기]뿐이다.
    // v0.6.6 (v0.6.5 후보 2): 확인 기록에도 실패 분류 칩(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패) —
    // effectiveFilter가 사라진 분류만 전체로 되돌리고, 기본 3칩(전체·성공·실패)과 기록 0건의 복원 필터는 유지한다.
    final String histFilter = UpdateHistory.effectiveFilter(updateHistoryFilter, checkHistory);
    if (!histFilter.equals(UpdateHistory.normalizeFilter(updateHistoryFilter))) {
      updateHistoryFilter = histFilter;
      // v0.6.8: 사라진 분류 필터는 저장된 선택도 전체로 되돌린다(effectiveFilter가 이미 전체를 돌려줬다).
      saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, histFilter);
    }
    final String histOpenKey = AccordionPrefs.openPref(UpdateHistory.PREF_KEY);
    if (checkHistory.isEmpty() && uiPrefsHist.contains(histOpenKey)) {
      // v0.5.4 pref 위생: 기록이 비면 펼침 상태도 남기지 않는다.
      uiPrefsHist.edit().remove(histOpenKey).apply();
    }
    String historyNextAction = "";
    boolean historyCalloutShown = false;
    if (!recordsCompressed && !checkHistory.isEmpty()) {
      LinearLayout filterRow = horizontal();
      for (int i = 0; i < UpdateHistory.filterCount(); i++) {
        final String key = UpdateHistory.filterKeyAt(i);
        final boolean active = key.equals(histFilter);
        String label = UpdateHistory.filterLabel(key) + " " + UpdateHistory.countFilter(checkHistory, key);
        TextView chip = choiceChip(label, active, () -> {
          if (key.equals(updateHistoryFilter)) return;
          updateHistoryFilter = key;
          saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, key);
          render();
        });
        // v0.5.5 (NextStop v0.1.29·PadCTS v1.3.10 패리티): 건수 배지 칩 TalkBack 선택 상태.
        chip.setSelected(active);
        chip.setContentDescription(UpdateHistory.chipDesc(key, checkHistory, active));
        if (UpdateHistory.FILTER_ALL.equals(key)) updateAllChipView = chip;
        filterRow.addView(chip);
      }
      card.addView(filterRow);
      // v0.6.6: 실패 분류별 칩 — 실패가 있을 때만 1건 이상 있는 분류를 두 칩씩 줄지어 그린다(0건 분류는 숨김).
      if (UpdateHistory.failureCount(checkHistory) > 0) {
        List<String> visibleCheckCats = UpdateHistory.visibleCategoryFilters(checkHistory, histFilter);
        for (int r = 0; r < visibleCheckCats.size(); r += 2) {
          LinearLayout catRow = horizontal();
          for (int i = r; i < Math.min(r + 2, visibleCheckCats.size()); i++) {
            final String key = visibleCheckCats.get(i);
            final boolean active = key.equals(histFilter);
            TextView catChip = choiceChip(UpdateHistory.chipLabel(key, checkHistory), active, () -> {
              // v0.6.10 (SmoothOS v0.6.4 패리티): 이미 고른 분류 칩을 다시 누르면 전체로 풀고 [전체] 칩으로
              // 포커스를 돌린다. 다른 분류를 고르면 그 칩에 포커스를 둔다(TalkBack).
              boolean cleared = key.equals(histFilter);
              updateHistoryFilter = UpdateHistory.toggleSelection(updateHistoryFilter, key);
              saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, updateHistoryFilter);
              render();
              if (cleared) focusChip(updateAllChipView);
              else focusChip(updateCatChipViews.get(updateHistoryFilter));
            });
            catChip.setSelected(active);
            catChip.setContentDescription(UpdateHistory.chipDesc(key, checkHistory, active));
            updateCatChipViews.put(key, catChip);
            catRow.addView(catChip);
          }
          card.addView(catRow);
        }
      }
      List<UpdateHistory.Record> shownHistory = UpdateHistory.filter(checkHistory, histFilter);
      String histHead = UpdateHistory.FILTER_ALL.equals(histFilter)
          ? "확인 기록 (최근 " + checkHistory.size() + "건)"
          : "확인 기록 · " + UpdateHistory.filterLabel(histFilter) + " " + shownHistory.size() + "건 / 전체 " + checkHistory.size() + "건";
      Views.caption(card, histHead);
      // v0.5.5: 최근 3건 성공률 한 줄 — 기록이 0건이면 summaryLine이 빈 문자열이라 그리지 않는다.
      String histSummary = UpdateHistory.summaryLine(checkHistory);
      if (!histSummary.isEmpty()) Views.caption(card, histSummary);
      if (shownHistory.isEmpty()) {
        Views.caption(card, "• " + UpdateHistory.filterLabel(histFilter) + " 기록이 없습니다");
      } else {
        // v0.6.8 (SmoothOS v0.6.2 패리티): 확인 기록도 필터 결과 6건 이상이면 접힌 상태로 최신 5건만 그리고
        // [자세히 보기]/[접기]로 최대 10건을 펼친다. 펼침 상태는 ui prefs open.update_history에 기억하고,
        // 접을 수 없게 되면 pref를 지운다.
        final boolean histCollapsible = UpdateHistory.collapsible(shownHistory);
        if (!histCollapsible && uiPrefsHist.contains(histOpenKey)) {
          uiPrefsHist.edit().remove(histOpenKey).apply();
        }
        final boolean histExpanded = histCollapsible
            && AccordionPrefs.bool(Views.prefSnapshot(uiPrefsHist), histOpenKey, false);
        // v0.5.8: 실패가 2건 이상이면 각 실패 줄 아래 해당 분류의 다음 행동 caption을 붙인다.
        final boolean inlineActions = UpdateHistory.showInlineActions(shownHistory);
        for (UpdateHistory.Record rec : UpdateHistory.visibleRecords(shownHistory, histExpanded)) {
          TextView histRow = Views.caption(card, "• " + UpdateHistory.line(rec, formatCheckTime(rec.atMs)));
          if (!rec.ok) {
            final UpdateHistory.Record detailRec = rec;
            Views.historyTap(histRow, UpdateHistory.detailA11y(rec, formatCheckTime(rec.atMs)), () -> showCheckDetail(detailRec));
            if (inlineActions) {
              String actionCaption = UpdateHistory.inlineCaption(rec);
              if (!actionCaption.isEmpty()) {
                TextView actionView = Views.caption(card, actionCaption);
                actionView.setTextColor(ink(R.color.op_text));
                actionView.setPadding(dp(12), 0, 0, dp(4));
              }
            }
          }
        }
        if (histCollapsible) {
          final Button histToggle = Views.button(Views.actions(card), UpdateHistory.toggleLabel(histExpanded), () -> {
            uiPrefsHist.edit().putBoolean(histOpenKey, !histExpanded).apply();
            render();
          });
          histToggle.setContentDescription(UpdateHistory.toggleA11y(shownHistory, histExpanded));
        }
        // v0.5.5 (PadGuard v0.3.2·PadCTS v1.3.8 패리티): 필터 결과에 실패가 보이면 그 실패의 다음 행동 안내와
        // 원탭 [다시 확인]을 둔다 — 확인·다운로드가 진행 중이면 비활성.
        // v0.6.7 (v0.6.6 후보 2): 실패 분류별 다음 행동 정리 — 모든 분류에 문장이 있다(그 밖의 실패 → NEXT_OTHER).
        // 분류 필터를 고른 상태면 그 분류의 다음 행동을, 아니면 보이는 가장 최근 실패의 다음 행동을 보여 준다.
        final UpdateHistory.Record newestFailure = UpdateHistory.newestFailure(shownHistory);
        if (newestFailure != null) {
          String categoryAction = UpdateHistory.isCategoryFilter(histFilter)
              ? UpdateHistory.categoryNextAction(histFilter) : "";
          historyNextAction = categoryAction.isEmpty()
              ? UpdateHistory.inlineAction(newestFailure) : categoryAction;
          if (!historyNextAction.isEmpty()) {
            Views.callout(card, Views.Tone.WARNING, "다음 행동", historyNextAction);
            historyCalloutShown = true;
          }
          Button retryHistoryBtn = Views.button(Views.actions(card), "다시 확인", this::onUpdateCheckClick);
          retryHistoryBtn.setContentDescription("업데이트 확인을 다시 시도");
          boolean retryEnabled = !updateBusy && !updateChecking;
          retryHistoryBtn.setEnabled(retryEnabled);
          retryHistoryBtn.setAlpha(retryEnabled ? 1f : 0.45f);
        }
      }
    }
    // v0.6.3: 기록 영역이 압축돼도 마지막 확인 실패의 다음 행동 안내는 그대로 보여 준다.
    if (!historyCalloutShown && last > 0L && !UpdateCenter.lastCheckOk(this)) {
      String fallbackNext = UpdateHistory.inlineAction(err);
      if (!fallbackNext.isEmpty()) {
        Views.callout(card, Views.Tone.WARNING, "다음 행동", fallbackNext);
      }
    }
    // v0.5.1: 확인 기록 3줄 지우기 + 오류 사유·소요 시간(ms) 포함 [진단 복사] — 복사 실패는 실패 토스트로 구분.
    // v0.5.2: [진단 공유] — OS 공유 시트로 같은 진단 본문을 보내고, 공유 화면을 열지 못하면 클립보드로 대신한다(새 권한 없음).
    LinearLayout histActions = Views.actions(card);
    if (!checkHistory.isEmpty()) {
      Views.button(histActions, "기록 지우기", this::confirmClearUpdateHistory);
    }
    Button diagBtn = Views.button(histActions, "진단 복사", this::copyUpdateDiagnostics);
    diagBtn.setContentDescription("업데이트 확인 기록과 오류 사유·소요 시간을 클립보드에 복사");
    Button shareBtn = Views.button(histActions, "진단 공유", this::shareUpdateDiagnostics);
    shareBtn.setContentDescription("업데이트 확인 기록과 오류 사유·소요 시간을 다른 앱으로 공유");
    // v0.6.3 후보 1: 확인·다운로드 기록을 한 화면에 모은 [기록 요약] — 다이얼로그에서 [복사]·[공유].
    if (!checkHistory.isEmpty() || !dlHistory.isEmpty()) {
      Button summaryBtn = Views.button(histActions, "기록 요약", this::showUpdateSummaryDialog);
      summaryBtn.setContentDescription("확인·다운로드 기록 요약을 보고 복사하거나 공유");
    }

    // v0.6.8 감사(PadFont v1.3.20 패리티): 다운로드 기록이 비면 아래 블록이 건너뛰어져 남던
    // open.update_dl_history 접힘 pref도 함께 지운다(다음에 6건이 쌓였을 때 펼쳐진 채로 보이지 않게).
    final String dlOpenKeyOuter = AccordionPrefs.openPref(DownloadHistory.PREF_KEY);
    if (dlHistory.isEmpty() && uiPrefsHist.contains(dlOpenKeyOuter)) {
      uiPrefsHist.edit().remove(dlOpenKeyOuter).apply();
    }
    if (!recordsCompressed && !dlHistory.isEmpty()) {
      // v0.6.3: 다운로드 기록에도 전체/성공/실패 필터 칩 + 건수 배지(확인 기록 패리티).
      // v0.6.5 (PadCTS v1.3.20 · PadFont v1.3.17 parity): effectiveFilter — 사라진 실패 분류 필터만
      // 전체로 되돌린다. 전체·성공·실패 기본 칩(성공 0건 포함)과 기록 0건일 때의 복원 필터는 유지한다.
      final String dlFilter = DownloadHistory.effectiveFilter(downloadHistoryFilter, dlHistory);
      if (!dlFilter.equals(DownloadHistory.normalizeFilter(downloadHistoryFilter))) {
        downloadHistoryFilter = dlFilter;
        saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, dlFilter);
      }
      LinearLayout dlFilterRow = horizontal();
      for (int i = 0; i < DownloadHistory.filterCount(); i++) {
        final String key = DownloadHistory.filterKeyAt(i);
        final boolean active = key.equals(dlFilter);
        TextView dlChip = choiceChip(DownloadHistory.chipLabel(key, dlHistory), active, () -> {
          if (key.equals(downloadHistoryFilter)) return;
          downloadHistoryFilter = key;
          saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, key);
          render();
        });
        dlChip.setSelected(active);
        dlChip.setContentDescription(DownloadHistory.chipDesc(key, dlHistory, active));
        if (DownloadHistory.FILTER_ALL.equals(key)) downloadAllChipView = dlChip;
        dlFilterRow.addView(dlChip);
      }
      card.addView(dlFilterRow);
      // v0.6.4: 실패 분류별 필터 칩(HTTP 403·시간 초과·체크섬·저장 공간 건수 배지) — 실패가 있을 때만
      // 두 칩씩 줄을 나눠 360dp 카드 안쪽 296dp를 넘지 않게 한다.
      // v0.6.5 (PadCTS v1.3.20 parity): HTTP 5xx·그 밖의 실패까지 6개 분류 — 0건 분류는 숨기고(고른 칩은 유지),
      // effectiveFilter가 사라진 분류를 이미 전체로 돌렸으므로 보이는 칩은 모두 고를 수 있다.
      if (DownloadHistory.hasFailure(dlHistory)) {
        List<String> visibleCats = DownloadHistory.visibleCategoryFilters(dlHistory, dlFilter);
        for (int r = 0; r < visibleCats.size(); r += 2) {
          LinearLayout catRow = horizontal();
          for (int i = r; i < Math.min(r + 2, visibleCats.size()); i++) {
            final String key = visibleCats.get(i);
            final boolean active = key.equals(dlFilter);
            TextView catChip = choiceChip(DownloadHistory.chipLabel(key, dlHistory), active, () -> {
              // v0.6.10 (SmoothOS v0.6.4 패리티): 분류 칩 다시 탭 시 전체 해제 + 포커스 이동.
              boolean cleared = key.equals(dlFilter);
              downloadHistoryFilter = DownloadHistory.toggleSelection(downloadHistoryFilter, key);
              saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, downloadHistoryFilter);
              render();
              if (cleared) focusChip(downloadAllChipView);
              else focusChip(downloadCatChipViews.get(downloadHistoryFilter));
            });
            catChip.setSelected(active);
            catChip.setContentDescription(DownloadHistory.chipDesc(key, dlHistory, active));
            downloadCatChipViews.put(key, catChip);
            catRow.addView(catChip);
          }
          card.addView(catRow);
        }
      }
      List<DownloadHistory.Record> shownDl = DownloadHistory.filter(dlHistory, dlFilter);
      if (DownloadHistory.FILTER_ALL.equals(dlFilter)) {
        Views.caption(card, "다운로드 기록 (최근 " + dlHistory.size() + "건)");
      } else {
        Views.caption(card, "다운로드 기록 · " + DownloadHistory.filterLabel(dlFilter) + " " + shownDl.size()
            + "건 / 전체 " + dlHistory.size() + "건");
      }
      // v0.6.1 (PadCTS v1.3.16 패리티): 최근 3건 성공률·평균 소요 ms 한 줄.
      String dlStats = DownloadHistory.statsLine(dlHistory);
      if (!dlStats.isEmpty()) Views.caption(card, dlStats);
      // v0.6.11 (NextStop v0.1.37 · PadFont v1.3.16 카드 패리티): v0.6.9에 더한 결과별 건수 한 줄
      // (countsLine — 성공·취소·실패와 실패 사유별 횟수)을 카드에도 보여 준다. 0건이면 빈 문자열이라 숨김.
      String dlCounts = DownloadHistory.countsLine(dlHistory);
      if (!dlCounts.isEmpty()) Views.caption(card, dlCounts);
      // v0.6.7 (PadCTS v1.3.22 패리티): 다운로드 기록 6건 이상이면 접힌 상태로 최신 5건만 그리고
      // [자세히 보기]/[접기]로 최대 10건을 펼친다. 펼침 상태는 ui prefs open.update_dl_history에 기억하고,
      // 접을 수 없게 되거나 기록을 지우면 지운다.
      final boolean dlCollapsible = DownloadHistory.collapsible(shownDl);
      final String dlOpenKey = AccordionPrefs.openPref(DownloadHistory.PREF_KEY);
      if (!dlCollapsible && uiPrefsHist.contains(dlOpenKey)) {
        uiPrefsHist.edit().remove(dlOpenKey).apply();
      }
      final boolean dlExpanded = dlCollapsible
          && AccordionPrefs.bool(Views.prefSnapshot(uiPrefsHist), dlOpenKey, false);
      final boolean dlHasPending = !pendingApkNow.isEmpty();
      if (shownDl.isEmpty()) {
        Views.caption(card, "• " + DownloadHistory.filterLabel(dlFilter) + " 기록이 없습니다");
      }
      for (DownloadHistory.Record dlRec : DownloadHistory.visibleRecords(shownDl, dlExpanded)) {
        TextView dlRow = Views.caption(card, "• " + DownloadHistory.line(dlRec, formatCheckTime(dlRec.atMs)));
        // v0.6.0 (SmoothOS v0.5.4 패리티): 실패·취소 줄만 탭(48dp·TalkBack)해 시각·결과·파일·정제된 사유
        // 전문·분류별 다음 행동을 다이얼로그로 보고 [다시 받기]로 바로 재시도한다. 성공 줄은 캡션 그대로.
        // v0.6.1: 받아 둔 대기 APK가 있으면 성공 줄도 탭해 이름·용량·SHA-256 요약과 [파일 지우기]를 보고,
        // 모든 상세 줄은 길게 누르면 같은 본문을 클립보드로 복사한다(PadCTS v1.3.16 · SmoothOS v0.5.5).
        if (DownloadHistory.detailOpenable(dlRec, dlHasPending)) {
          final DownloadHistory.Record dlDetailRec = dlRec;
          final String dlTime = formatCheckTime(dlRec.atMs);
          Views.historyTap(dlRow, DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending),
              () -> showDownloadDetail(dlDetailRec, pendingApkNow),
              () -> copyDownloadDetail(DownloadHistory.detailMessage(dlDetailRec, dlTime, pendingApkNow,
                  pendingSizeNow, pendingShaNow, pendingFpNow, pendingSignerNow)));
        }
      }
      // v0.6.7 (PadCTS v1.3.22 패리티): 다운로드 기록 접이식 — 6건 이상일 때만 [자세히 보기]/[접기].
      if (dlCollapsible) {
        final Button dlToggle = Views.button(Views.actions(card), DownloadHistory.toggleLabel(dlExpanded), () -> {
          uiPrefsHist.edit().putBoolean(dlOpenKey, !dlExpanded).apply();
          render();
        });
        dlToggle.setContentDescription(DownloadHistory.toggleA11y(shownDl, dlExpanded));
      }
      Button clearDlBtn = Views.button(Views.actions(card), "다운로드 기록 지우기", this::confirmClearDownloadHistory);
      clearDlBtn.setContentDescription("다운로드 기록 " + dlHistory.size() + "건 지우기");
      if (recordsCompressible && recordsExpanded) {
        Button recordsToggleBottom = Views.button(Views.actions(card), UpdateHistory.recordsToggleLabel(true), () -> {
          uiPrefsHist.edit().putBoolean(recordsKey, false).apply();
          render();
        });
        recordsToggleBottom.setContentDescription(UpdateHistory.recordsToggleA11y(checkHistory, dlHistory, true));
      }
    }

    // v0.4.6 (PadCTS v1.3.0·NextStop v0.1.22 교차 패치): 최신 릴리스 노트 한 줄 요약과 APK 자산 크기
    // (십진 KB/MB/GB — MiB 금지) — 새 버전이 있을 때만 보여 준다.
    if (UpdateCenter.available(this) && !latest.isEmpty()) {
      String notes = AppUpdater.summarizeLine(UpdateCenter.latestBody(this), UPDATE_NOTES_MAX_CHARS);
      if (!notes.isEmpty()) {
        // v0.4.8 (PadCTS v1.3.2 교차 패치): 긴 릴리스 노트는 요약 한 줄과 [더 보기]/[접기] 토글 —
        // 펼친 상태는 ui prefs에 기억해 다시 그리기·언어 전환 뒤에도 유지한다.
        final String notesBody = UpdateCenter.latestBody(this);
        final SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
        // v0.5.0 pref 위생: 새 버전이 바뀌면 지난 버전에서 펼쳐 둔 노트 상태를 지운다(새 노트가 저절로 펼쳐지지 않게).
        String notesVersion = SafePrefs.getString(uiPrefs.getAll(), KEY_UPDATE_NOTES_VERSION, "");
        if (!latest.equals(notesVersion)) {
          uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).putString(KEY_UPDATE_NOTES_VERSION, latest).apply();
        }
        final boolean collapsible = AppUpdater.notesCollapsible(notesBody);
        if (!collapsible) uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).apply();
        final boolean expanded = collapsible && SafePrefs.getBoolean(uiPrefs.getAll(), KEY_UPDATE_NOTES_OPEN, false);
        if (expanded) notes = AppUpdater.notesFull(notesBody);
        if (!notes.isEmpty()) Views.body(card, "릴리스 노트: " + notes);
        // v0.4.9: [체인지로그 보기] — 릴리스 노트 전문을 높이 85% 상한 다이얼로그로 연다.
        // 긴 노트의 [더 보기]/[접기]와 같은 줄(태블릿 2분할 420dp에서도 잘리지 않는 두 버튼)에 둔다.
        final String fullNotes = AppUpdater.notesFull(notesBody);
        if (!fullNotes.isEmpty() || collapsible) {
          LinearLayout nr = Views.actions(card);
          if (!fullNotes.isEmpty()) {
            final String changelogText = fullNotes;
            Views.button(nr, "체인지로그 보기", () ->
                showGlassDialog("릴리스 노트 · v" + latest, changelogText, "확인", null, null, null, false));
          }
          if (collapsible) {
            Views.button(nr, expanded ? "접기" : "더 보기", () -> {
              uiPrefs.edit().putBoolean(KEY_UPDATE_NOTES_OPEN, !expanded).apply();
              render();
            });
          }
        }
      }
      long apkSize = UpdateCenter.latestApkSize(this);
      if (apkSize > 0L) Views.caption(card, "APK 크기: " + AppUpdater.formatBytes(apkSize));
      // v0.4.8 (PadCTS v1.3.2 교차 패치): 설치된 앱의 서명 인증서 지문 요약(앞 8…뒤 6 hex).
      String installedFp = UpdateCenter.installedSignerFingerprint(this);
      if (!installedFp.isEmpty()) Views.caption(card, "설치 서명 키: " + installedFp);
    }

    String pending = pendingApkNow;
    // v0.5.0 pref 위생: 대기 APK가 없으면 SHA-256 펼침 상태를 지운다.
    if (pending.isEmpty()) {
      SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      if (uiPrefs.contains(KEY_UPDATE_SHA_OPEN) || uiPrefs.contains(KEY_UPDATE_SHA_APK)) {
        uiPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();
      }
    }
    if (!pending.isEmpty()) {
      Views.caption(card, "받아 둔 업데이트: " + pending);
      // v0.6.2 (PadCTS v1.3.17 parity): 대기 APK 블록에서도 바로 정리하는 [파일 지우기] — 지운 뒤
      // 설치 요약·SHA-256 접이식 상태(prefs)를 함께 정리한다.
      Button deletePendingBtn = Views.button(Views.actions(card), "파일 지우기", this::deletePendingApkFromCard);
      deletePendingBtn.setContentDescription("받아 둔 업데이트 파일 " + pending + " 지우기");
      boolean deleteEnabled = !updateDownloading && !updateChecking;
      deletePendingBtn.setEnabled(deleteEnabled);
      deletePendingBtn.setAlpha(deleteEnabled ? 1f : 0.45f);
      String sha = pendingShaNow;
      int signer = UpdateCenter.signerState(this, pending);
      final SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      if (sha != null && !sha.isEmpty()) {
        // v0.4.8: SHA-256 전문은 접이식 — 기본은 짧은 요약(shortSha), [SHA-256 전문 보기]로 펼친다.
        // v0.5.0 pref 위생: 대기 APK 파일이 바뀌면 지난 파일의 펼침 상태를 지운다.
        String shaApk = SafePrefs.getString(uiPrefs.getAll(), KEY_UPDATE_SHA_APK, "");
        if (!pending.equals(shaApk)) {
          uiPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).putString(KEY_UPDATE_SHA_APK, pending).apply();
        }
        final boolean shaOpen = SafePrefs.getBoolean(uiPrefs.getAll(), KEY_UPDATE_SHA_OPEN, false);
        Views.caption(card, "SHA-256 검증 통과: " + (shaOpen ? sha : AppUpdater.shortSha(sha)));
        // v0.4.7 (PadCTS v1.2.9 교차 패치): 한 줄 설치 요약 — 짧은 SHA-256 + 서명 일치 비교.
        Views.caption(card, "설치 요약: SHA-256 " + AppUpdater.shortSha(sha) + " · "
            + AppUpdater.signerSummaryText(signer));
        Views.button(Views.actions(card), shaOpen ? "SHA-256 접기" : "SHA-256 전문 보기", () -> {
          uiPrefs.edit().putBoolean(KEY_UPDATE_SHA_OPEN, !shaOpen).apply();
          render();
        });
      } else if (uiPrefs.contains(KEY_UPDATE_SHA_OPEN) || uiPrefs.contains(KEY_UPDATE_SHA_APK)) {
        // v0.5.0 pref 위생: 대기 SHA-256이 없으면 펼침 상태를 남기지 않는다.
        uiPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();
      }
      // v0.4.6: 받아 둔 검증 APK 파일에서 직접 읽은 메타 정보(버전·버전 코드·최소 SDK·용량).
      UpdateCenter.PendingMeta meta = UpdateCenter.pendingMeta(this, pending);
      // v0.6.10 (SmoothOS v0.6.4 · PadRemote v0.1.41 패리티): 대기 APK의 매니페스트 메타로 설치 가능 여부를
      // 설치 창 전에 판정한다 — minSdk가 기기 API보다 높거나 versionCode가 설치본과 같으면 사전 안내를 붙이고,
      // 막는 이유(설치 호환성 검사·minSdk 초과·같은 versionCode)가 있으면 [파일 지우기]를 안내하며 설치 버튼을
      // 비활성 [설치할 수 없어요]로 바꾼다. 모르는 값(0)은 거짓 차단을 내지 않는다.
      final int pendingDeviceSdk = Build.VERSION.SDK_INT;
      final long pendingInstalledCode = UpdateCenter.currentVersionCode(this);
      final String pendingBlockReason = installCompatibility(pending);
      final String pendingInstallBlock = UpdateHistory.pendingInstallBlock(pendingBlockReason,
          meta == null ? 0 : meta.minSdk, meta == null ? 0L : meta.versionCode,
          pendingDeviceSdk, pendingInstalledCode);
      if (meta != null) {
        // v0.6.11 (v0.6.10 후보 3 — 360dp·1.15× 폭 예산): 대기 APK 정보를 짧은 한 줄로 정리한다 —
        // 예전 "대기 APK 정보: v… · 버전 코드 … · 최소 SDK … · 크기"는 470dp로 넘쳐 두 줄로 접혔다.
        // 크기는 릴리스의 APK 크기 줄·[파일 지우기] 확인 창·다운로드 상세에 그대로 보인다.
        Views.caption(card, UpdateHistory.pendingMetaInfoLine(meta.versionName, meta.versionCode, meta.minSdk));
        String compatNotice = UpdateHistory.pendingCompatNotice(meta.minSdk, meta.versionCode,
            pendingDeviceSdk, pendingInstalledCode);
        if (!compatNotice.isEmpty()) Views.caption(card, compatNotice);
      }
      String pendingBlockNotice = UpdateHistory.pendingInstallBlockNotice(pendingBlockReason);
      if (!pendingBlockNotice.isEmpty()) Views.caption(card, pendingBlockNotice);
      if (!pendingInstallBlock.isEmpty()) Views.caption(card, UpdateHistory.pendingDeleteHint());
      // v0.4.8 (PadCTS v1.3.2 교차 패치): 대기 APK의 서명 인증서 지문 요약(앞 8…뒤 6 hex).
      String pendingFp = UpdateCenter.pendingSignerFingerprint(this, pending);
      if (!pendingFp.isEmpty()) Views.caption(card, "대기 APK 서명 키: " + pendingFp);
      if (signer == UpdateCenter.SIGNER_MISMATCH) {
        Views.callout(card, Views.Tone.WARNING, "서명 키가 다릅니다",
            "이전 버전과 서명 키가 다른 APK라서 덮어쓰기 설치가 안 됩니다. 앱 정보에서 제거한 뒤 새로 설치하세요.");
        LinearLayout sr = Views.actions(card);
        Views.primaryButton(sr, "앱 정보 열기", this::openAppDetails);
        Views.button(sr, "그래도 설치 시도", () -> launchPendingInstallForce());
      } else if (!pendingInstallBlock.isEmpty()) {
        // v0.6.10: 이 기기에서는 설치할 수 없거나 설치해도 바뀌지 않는 대기 APK — 주 동작 버튼을 비활성으로 둔다.
        // v0.6.11 감사: 설치 권한 callout보다 차단 상태를 먼저 보여 준다 — 설치할 수 없는 APK인데
        // "설치 권한이 필요합니다 / [설정 열기]"로 설정 화면을 먼저 열게 하던 순서를 바로잡았다.
        LinearLayout pr = Views.actions(card);
        Button blockedBtn = Views.primaryButton(pr, UpdateHistory.PENDING_BLOCKED_BUTTON, () -> {});
        blockedBtn.setEnabled(false);
        blockedBtn.setAlpha(0.45f);
        blockedBtn.setContentDescription("받아 둔 업데이트를 설치할 수 없어요 — " + UpdateHistory.pendingDeleteHint());
      } else if (!UpdateCenter.canInstall(this)) {
        Views.callout(card, Views.Tone.WARNING, "설치 권한이 필요합니다", "'알 수 없는 앱 설치'에서 PayCal을 허용하면 업데이트 설치 화면이 열립니다.");
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, "설정 열기", this::openInstallPermission);
      } else {
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, "업데이트 설치", this::launchPendingInstall);
      }
    } else if (UpdateCenter.available(this) && !latest.isEmpty()) {
      LinearLayout ir = Views.actions(card);
      Button installBtn = Views.primaryButton(ir, "v" + latest + " 설치", this::onUpdateInstallClick);
      boolean enabled = !updateBusy && !updateChecking;
      installBtn.setEnabled(enabled);
      installBtn.setAlpha(enabled ? 1f : 0.45f);
    }

    LinearLayout row = Views.actions(card);
    Button checkBtn = Views.primaryButton(row,
        (updateChecking || updateBusy) ? "확인 중…" : "업데이트 확인",
        this::onUpdateCheckClick);
    boolean enabled = !updateBusy && !updateChecking;
    checkBtn.setEnabled(enabled);
    checkBtn.setAlpha(enabled ? 1f : 0.45f);
    // v0.4.7 (PadCTS v1.2.9·v1.3.1 교차 패치): 검증된 릴리스 페이지를 여는 버튼. UpdateCenter.latestUrl이
    // 이 저장소의 https 릴리스 페이지이면 그 주소를, 아니면 고정 최신 릴리스 주소를 연다.
    final String releasePage = AppUpdater.releasePageUrl(UpdateCenter.latestUrl(this));
    if (AppUpdater.isAllowedReleasePageUrl(releasePage)) {
      LinearLayout rr = Views.actions(card);
      Views.button(rr, "릴리스 페이지 열기", () -> openReleasePage(releasePage));
      // v0.4.9 (PadCTS v1.3.4 교차 패치): 600dp 가로 화면의 420dp 버튼 줄에서 3개를 나누면
      // 「릴리스 페이지 열기」가 줄바꿈·잘림이 나던 문제 — 둘째 줄에 [주소 복사]·[공유]만 둔다.
      rr = Views.actions(card);
      // v0.4.8: 릴리스 페이지 주소를 클립보드로 복사하거나 다른 앱으로 공유한다(둘 다 같은 검증을 거친다).
      Views.button(rr, "주소 복사", () -> {
        if (!AppUpdater.isAllowedReleasePageUrl(releasePage)) return;
        boolean copied = copyToClipboard(releasePage, "PayCal 릴리스 페이지");
        toastCopied(copied, "릴리스 페이지 주소를 복사했습니다");
      });
      Views.button(rr, "공유", () -> {
        if (!AppUpdater.isAllowedReleasePageUrl(releasePage)) return;
        shareText("PayCal 릴리스 페이지", releasePage);
      });
      Views.caption(card, "릴리스 페이지: " + releasePage);
    }
    // v0.6.11 (NextStop v0.1.42 · PadFont v1.3.23 · SmoothOS v0.6.5 패리티): 저장 공간 정리 안내 — cache/updates의
    // 받아 둔 업데이트 파일과 오래된 .idsig/.part 잔존을 십진 KB/MB로 한 줄에 보여 주고, 잔존이 있을 때만
    // [오래된 파일 정리] 원탭 버튼(확인·다운로드 중 비활성, NOFOLLOW·디렉터리 안전)을 둔다.
    final File storageDir = UpdateProvider.updatesDir(this);
    final List<UpdateStorage.Leftover> staleLeftovers =
        UpdateStorage.scan(storageDir, pending, System.currentTimeMillis());
    final int staleCount = staleLeftovers.size();
    final long staleBytes = UpdateStorage.totalBytes(staleLeftovers);
    String storageLine = UpdateStorage.spaceLine(!pending.isEmpty(), pendingSizeNow, staleCount, staleBytes);
    if (!storageLine.isEmpty()) Views.caption(card, storageLine);
    if (staleCount > 0) {
      Button cleanStaleBtn = Views.button(Views.actions(card), "오래된 파일 정리", this::cleanStaleUpdateFiles);
      cleanStaleBtn.setContentDescription(UpdateStorage.cleanButtonA11y(staleCount, staleBytes));
      boolean cleanEnabled = !updateDownloading && !updateChecking && !updateBusy;
      cleanStaleBtn.setEnabled(cleanEnabled);
      cleanStaleBtn.setAlpha(cleanEnabled ? 1f : 0.45f);
    }
    Views.caption(card, "하루 한 번 자동으로 확인하며, 받은 APK는 SHA-256을 검증한 뒤에만 설치 화면을 엽니다.");
  }

  /**
   * v0.4.7 (PadCTS v1.2.9 교차 패치): 업데이트 카드의 [릴리스 페이지 열기]. 이 저장소의 https 릴리스
   * 페이지 검증을 통과한 주소만 브라우저로 연다. 브라우저를 열 수 없으면 주소를 클립보드에 복사한다.
   */
  private void openReleasePage(final String url) {
    if (!AppUpdater.isAllowedReleasePageUrl(url)) return;
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(url, "PayCal 릴리스 페이지");
      if (copied) toast("브라우저를 열 수 없어 릴리스 주소를 복사했습니다");
      else toast("브라우저를 열 수 없고 릴리스 주소도 복사하지 못했습니다");
    }
  }

  /**
   * v0.5.5 감사: 업데이트 확인·다운로드 실패 안내 문구에 넣을 정제된 사유 — 제어·줄바꿈 문자를 걷어 내고
   * 120자 상한으로 자른다({@link UpdateHistory#sanitizeError(String)}). 비면 "알 수 없는 오류".
   */
  private static String updateErrorText(String raw) {
    String clean = UpdateHistory.sanitizeError(raw);
    return clean.isEmpty() ? "알 수 없는 오류" : clean;
  }

  private String formatCheckTime(long ms) {
    try {
      return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(ms));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  /**
   * v0.5.4: 확인 기록 실패 줄을 탭했을 때 — 오류 사유 전문과 실패별 다음 행동 안내(오프라인·HTTP 403·시간 초과)를
   * 앱 안 다이얼로그로 보여 준다. 제목·본문·TalkBack 문구는 UpdateHistory 한 곳에서 만든다.
   */
  private void showCheckDetail(final UpdateHistory.Record rec) {
    if (rec == null || !alive()) return;
    showGlassDialog(UpdateHistory.detailTitle(rec), UpdateHistory.detailMessage(rec, formatCheckTime(rec.atMs)),
        "확인", null, null, null, false);
  }

  /**
   * v0.6.0 (SmoothOS v0.5.4 패리티): 실패·취소 다운로드 기록 줄을 탭했을 때 — 시각·결과·파일·정제된 사유
   * 전문(최대 200자)·분류별 다음 행동을 보여 주고 [다시 받기] 바로가기로 최신 릴리스를 다시 확인·다운로드한다.
   * v0.6.1 (PadCTS v1.3.16 · SmoothOS v0.5.5 패리티): 받아 둔 대기 APK의 이름·용량·SHA-256 요약을 본문에
   * 붙이고, 실패 상세엔 [복사](롱프레스와 같은 본문)를, 대기 APK가 있는 성공 상세엔 [파일 지우기]를 둔다.
   * 제목·본문은 DownloadHistory 한 곳에서 만든다.
   */
  private void showDownloadDetail(final DownloadHistory.Record rec, final String pendingName) {
    if (rec == null || !alive()) return;
    final String pending = pendingName == null ? "" : pendingName;
    // v0.6.3: 대기 APK 서명 키 지문·일치 상태도 본문에 붙인다(v0.6.3 후보 3 — 설치 전 키 일치를 한눈에).
    final String msg = DownloadHistory.detailMessage(rec, formatCheckTime(rec.atMs), pending,
        pending.isEmpty() ? 0L : UpdateCenter.pendingSizeBytes(this, pending),
        pending.isEmpty() ? "" : UpdateCenter.verifiedPendingSha(this),
        pending.isEmpty() ? "" : UpdateCenter.pendingSignerFingerprint(this, pending),
        pending.isEmpty() ? UpdateCenter.SIGNER_UNKNOWN : UpdateCenter.signerState(this, pending));
    final Runnable copyDetail = () -> copyDownloadDetail(msg);
    if (DownloadHistory.tappable(rec)) {
      // v0.6.7 (NextStop v0.1.38 · PadCTS v1.3.22 패리티): [다시 받기]는 가장 최근 실패 기록에만 붙인다 —
      // 지난 실패 상세는 읽기 전용([복사]·[닫기])이다. 취소 기록은 사용자가 직접 멈춘 것이라 그대로 [다시 받기]를 둔다.
      final boolean canRetry = !DownloadHistory.isFailure(rec)
          || DownloadHistory.isNewestFailure(rec, UpdateCenter.downloadHistory(this));
      if (canRetry) {
        // 실패·취소: [복사] · [닫기] · [다시 받기] 3버튼 열
        showGlassDialog(DownloadHistory.detailTitle(rec), msg, "다시 받기", "닫기",
            this::retryUpdateDownload, null, true, "복사", copyDetail);
      } else {
        // 지난 실패: [복사] · [닫기] 읽기 전용 상세
        showGlassDialog(DownloadHistory.detailTitle(rec), msg, "복사", "닫기",
            copyDetail, null, false);
      }
    } else if (!pending.isEmpty()) {
      // 성공 + 대기 APK: [복사] · [닫기] · [파일 지우기] 3버튼 열(v0.6.3: 누르면 확인 창을 먼저 연다)
      showGlassDialog(DownloadHistory.detailTitle(rec), msg, "파일 지우기", "닫기",
          this::confirmDeletePendingApkFromDetail, null, true, "복사", copyDetail);
    } else {
      showGlassDialog(DownloadHistory.detailTitle(rec), msg, "확인", null, null, null, false);
    }
  }

  /** v0.6.7: [기록 요약] 분류 바로가기 버튼 상한 — 버튼이 쌓여 다이얼로그 높이 예산을 넘지 않게 최대 2개. */
  private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;

  /**
   * v0.6.3 후보 1: [기록 요약] — 확인 기록·다운로드 기록을 한 알림창에 모아 최근 성공률·평균 소요 ms·
   * 최신 실패 분류를 보여 주고 [복사]·[공유]를 제공한다. 본문은 UpdateHistory 한 곳에서 만든다.
   * v0.6.7 (PadCTS v1.3.22 패리티): 본문에 선택된 확인·다운로드 필터 상태 줄(4인자 summaryDialogBody)을
   * 더하고, 1건 이상 있는 실패 분류는 [확인 · HTTP 5xx 1] 같은 바로가기 버튼(최대 2개)으로 카드 필터를 켠다.
   */
  private void showUpdateSummaryDialog() {
    if (!alive()) return;
    final List<UpdateHistory.Record> checks = UpdateCenter.checkHistory(this);
    final List<DownloadHistory.Record> downloads = UpdateCenter.downloadHistory(this);
    final String checkFilterNow = UpdateHistory.effectiveFilter(updateHistoryFilter, checks);
    final String dlFilterNow = DownloadHistory.effectiveFilter(downloadHistoryFilter, downloads);
    final String body = UpdateHistory.summaryDialogBody(checks, downloads, checkFilterNow, dlFilterNow);
    final String subject = UpdateHistory.SUMMARY_SHARE_SUBJECT;
    // v0.6.4: [복사]와 함께 확인·다운로드 기록 지우기 바로가기를 요약 다이얼로그에 둔다.
    List<String> extraLabels = new ArrayList<>();
    List<Runnable> extraActions = new ArrayList<>();
    // v0.6.10 (SmoothOS v0.6.4 패리티): 바로가기 버튼에는 이름+건수 배지를 TalkBack 설명으로 따로 붙인다.
    List<String> extraDescriptions = new ArrayList<>();
    extraLabels.add("복사");
    extraActions.add(() -> {
      boolean copied = copyToClipboard(body, "PayCal 업데이트 기록 요약");
      toastCopied(copied, "기록 요약을 복사했습니다");
    });
    extraDescriptions.add(null);
    // v0.6.5: [확인 기록 지우기]·[다운로드 기록 지우기]는 바로 지우지 않고 건수 확인 창을 먼저 띄운다(오조작 방지).
    if (!checks.isEmpty()) {
      extraLabels.add("확인 기록 지우기");
      extraActions.add(this::confirmClearUpdateHistory);
      extraDescriptions.add(null);
    }
    if (!downloads.isEmpty()) {
      extraLabels.add("다운로드 기록 지우기");
      extraActions.add(this::confirmClearDownloadHistory);
      extraDescriptions.add(null);
    }
    // v0.6.7 (v0.6.6 후보 2): 분류 건수에서 카드 필터로 바로 넘어가는 바로가기 — 1건 이상인 분류만
    // (확인 → 다운로드 순). 버튼은 합계 6개(복사·지우기·바로가기·확인·공유)를 넘기지 않게 제한해
    // 짧은 가로 화면에서도 다이얼로그 높이 예산 안에 둔다. 누르면 그 필터를 켜고 기록 영역을 펼쳐
    // 카드에서 걸러진 기록을 바로 보여 준다.
    // v0.6.10 감사(PadFont v1.3.22 패리티): 바로가기가 기록 영역(open.update_records)뿐 아니라 그 기록
    // 블록의 5건 접힘(open.update_history / open.update_dl_history)도 함께 펼쳐 6건 이상인 분류의
    // 나머지 기록이 숨어 있지 않게 하고, 그 분류 칩에 포커스를 옮긴다.
    // v0.6.11 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 · SmoothOS v0.6.5
    // 패리티): 확인 → 다운로드 순으로만 채우던 배분을 summaryFilterShortcuts 한 곳으로 옮겼다 — 남은 자리가
    // 1개면 더 최근 실패 쪽이 먼저(같은 시각이면 확인), 2개 이상이면 확인 → 받기 교대 배분해 다운로드
    // 바로가기가 굶지 않는다.
    final int maxShortcuts = Math.min(SUMMARY_MAX_FILTER_SHORTCUTS,
        Math.max(0, 6 - (extraLabels.size() + 2)));
    for (UpdateHistory.SummaryShortcut sc : UpdateHistory.summaryFilterShortcuts(
        checks, downloads, checkFilterNow, dlFilterNow, maxShortcuts)) {
      if (sc == null) continue;
      if (sc.downloads) {
        final String key = sc.filter;
        String label = DownloadHistory.filterShortcutLabel(key, downloads);
        extraLabels.add(label);
        extraDescriptions.add(UpdateHistory.filterShortcutA11y(label));
        extraActions.add(() -> {
          downloadHistoryFilter = key;
          saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, key);
          getSharedPreferences("ui", MODE_PRIVATE).edit()
              .putBoolean(AccordionPrefs.openPref(UpdateHistory.RECORDS_PREF_KEY), true)
              .putBoolean(AccordionPrefs.openPref(DownloadHistory.PREF_KEY), true).apply();
          render();
          focusChip(downloadCatChipViews.get(key));
        });
      } else {
        final String key = sc.filter;
        String label = UpdateHistory.filterShortcutLabel(key, checks);
        extraLabels.add(label);
        extraDescriptions.add(UpdateHistory.filterShortcutA11y(label));
        extraActions.add(() -> {
          updateHistoryFilter = key;
          saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, key);
          getSharedPreferences("ui", MODE_PRIVATE).edit()
              .putBoolean(AccordionPrefs.openPref(UpdateHistory.RECORDS_PREF_KEY), true)
              .putBoolean(AccordionPrefs.openPref(UpdateHistory.PREF_KEY), true).apply();
          render();
          focusChip(updateCatChipViews.get(key));
        });
      }
    }
    showGlassDialog(UpdateHistory.SUMMARY_DIALOG_TITLE, body, "확인", "공유",
        null, () -> shareText(subject, body), true,
        extraLabels.toArray(new String[0]), extraActions.toArray(new Runnable[0]),
        extraDescriptions.toArray(new String[0]));
  }

  /**
   * v0.6.3: [파일 지우기] 확인 창 — 파일 이름·십진 크기·SHA-256 앞부분을 보여 주고 [지우기]를 한 번 더
   * 누르게 한다(오조작 방지). 상세 다이얼로그의 [파일 지우기]도 이 창을 먼저 연다.
   */
  private void confirmDeletePendingApkFromDetail() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      deletePendingApkFromDetail();
      return;
    }
    String body = DownloadHistory.deleteConfirmBody(pending,
        UpdateCenter.pendingSizeBytes(this, pending), UpdateCenter.verifiedPendingSha(this));
    showGlassDialog(DownloadHistory.DELETE_CONFIRM_TITLE, body, "지우기", "취소",
        this::deletePendingApkFromDetail, null, false);
  }

  /** v0.6.1: 상세 다이얼로그의 [복사]·롱프레스가 함께 쓰는 복사 — 빈 본문은 복사하지 않고 안내한다. */
  private void copyDownloadDetail(String text) {
    if (text == null || text.trim().isEmpty()) {
      toast("복사할 상세 내용이 없습니다");
      return;
    }
    boolean copied = copyToClipboard(text, "PayCal 다운로드 상세");
    toastCopied(copied, "다운로드 상세를 복사했습니다");
  }

  /**
   * v0.6.1: 상세 다이얼로그의 [파일 지우기] — 받아 둔 대기 APK 파일과 pending 기록을 지우고 카드를 다시 그린다.
   * 다운로드가 진행 중이면 지우지 않는다.
   */
  private void deletePendingApkFromDetail() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    boolean deleted = UpdateCenter.deletePendingApk(this);
    clearPendingShaPrefs();
    updateNotice = null;
    toast(deleted ? "받아 둔 업데이트 파일을 지웠습니다" : "받아 둔 업데이트 파일을 지우지 못했습니다");
    render();
  }

  /**
   * v0.6.2 (PadCTS v1.3.17 parity): 대기 APK 블록의 [파일 지우기] — v0.6.3부터 바로 지우지 않고
   * 확인 창(파일명·십진 크기·SHA-256 앞부분)을 먼저 띄워 [지우기]를 한 번 더 누르게 한다.
   */
  private void deletePendingApkFromCard() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      performDeletePendingApk();
      return;
    }
    String body = DownloadHistory.deleteConfirmBody(pending,
        UpdateCenter.pendingSizeBytes(this, pending), UpdateCenter.verifiedPendingSha(this));
    showGlassDialog(DownloadHistory.DELETE_CONFIRM_TITLE, body, "지우기", "취소",
        this::performDeletePendingApk, null, false);
  }

  /** v0.6.3: 대기 APK 블록 확인 창의 [지우기] — 받아 둔 파일과 pending 기록을 지우고 정리한 뒤 다시 그린다. */
  private void performDeletePendingApk() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    boolean deleted = UpdateCenter.deletePendingApk(this);
    clearPendingShaPrefs();
    updateNotice = null;
    toast(deleted ? "받아 둔 업데이트 파일을 지웠습니다" : "받아 둔 업데이트 파일을 지우지 못했습니다");
    render();
  }

  /**
   * v0.6.11 (NextStop v0.1.42 · PadFont v1.3.23 · SmoothOS v0.6.5 패리티): [오래된 파일 정리] — cache/updates의
   * 오래된 {@code PayCal-*.apk.idsig}/{@code .part} 잔존만 지운다(대기 APK·그 동반 파일·6시간 안의 .part·실제
   * 디렉터리·링크 대상은 그대로, 링크는 링크만 NOFOLLOW unlink). 다운로드 중에는 쓰고 있는 .part를 지울 수
   * 있으므로 아무것도 지우지 않고 안내만 한다.
   */
  private void cleanStaleUpdateFiles() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight() || updateDownloading) {
      toast("다운로드 중에는 오래된 파일을 지울 수 없습니다");
      return;
    }
    String pending = UpdateCenter.pendingApk(this);
    UpdateStorage.CleanResult res = UpdateStorage.clean(
        UpdateProvider.updatesDir(this), pending, System.currentTimeMillis());
    toast(UpdateStorage.cleanToast(res.removedCount, res.freedBytes, res.failedCount));
    render();
  }

  /** v0.6.2: 지운 뒤 SHA-256 접이식 상태(ui prefs)를 즉시 정리한다 — RuntimeException 가드. */
  private void clearPendingShaPrefs() {
    try {
      SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      if (uiPrefs.contains(KEY_UPDATE_SHA_OPEN) || uiPrefs.contains(KEY_UPDATE_SHA_APK)) {
        uiPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();
      }
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.6.0: 다운로드 기록 상세의 [다시 받기] — 최신 릴리스를 다시 확인해 새 버전이 있으면 바로 내려받는다
   * (진행 중이거나 확인 중이면 아무것도 하지 않는다). 설치 화면은 검증이 끝난 뒤에만 연다.
   */
  private void retryUpdateDownload() {
    if (updateBusy || updateChecking) return;
    updateChecking = true;
    updateBusy = true;
    updateBusyText = "업데이트 확인 중…";
    updateNotice = null;
    render();
    UpdateCenter.check(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      updateChecking = false;
      updateBusy = false;
      updateBusyText = "";
      if (!ok || release == null) {
        updateNotice = "업데이트 확인 실패: " + updateErrorText(error);
        updateNoticeError = true;
        render();
      } else if (newer) {
        startUpdateDownload(release);
      } else {
        updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
        updateNoticeError = false;
        render();
      }
    });
  }

  /**
   * v0.5.4 (PadFont v1.3.7·PadCTS v1.3.8 교차 패치): ui prefs의 아코디언 open.* · help.* 키 중 허용 목록 밖의
   * 고아 키와 Boolean이 아닌 손상 키만 지운다. 언어·테마·업데이트 pref는 건드리지 않는다.
   */
  private void cleanOrphanAccordionPrefs() {
    try {
      SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      List<String> stale = AccordionPrefs.staleKeys(uiPrefs.getAll());
      if (stale.isEmpty()) return;
      SharedPreferences.Editor ed = uiPrefs.edit();
      for (String key : stale) ed.remove(key);
      ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티): 시작 시 기억해 둔
   * 확인·다운로드 기록 필터({@code update_history_filter} / {@code download_history_filter}) 정리.
   * 문자열이 아니거나 모르는 값·길이 초과는 지우고, 앞뒤 공백이 붙은 유효 키({@code " 5xx "})는 정확한 키로
   * 한 번만 이전한다. 유효한 선택은 그대로 두므로 사용자가 고른 칩은 재시작 뒤에도 유지된다.
   */
  private void cleanUpdateFilterPrefs() {
    try {
      SharedPreferences p = getSharedPreferences("ui", MODE_PRIVATE);
      java.util.Map<String, ?> all = Views.prefSnapshot(p);
      SharedPreferences.Editor ed = p.edit();
      boolean write = false;
      String[] keys = {KEY_UPDATE_HISTORY_FILTER, KEY_DOWNLOAD_HISTORY_FILTER};
      for (String key : keys) {
        if (!all.containsKey(key)) continue;
        Object raw = all.get(key);
        String valid = KEY_UPDATE_HISTORY_FILTER.equals(key)
            ? UpdateHistory.migrateStoredFilter(raw) : DownloadHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(key);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(key, valid);
          write = true;
        }
      }
      if (write) ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.6.8: 선택한 기록 필터를 ui prefs에 저장한다 — 앱을 다시 열어도 선택한 칩이 유지된다. */
  private void saveHistoryFilter(String prefKey, String filter) {
    try {
      getSharedPreferences("ui", MODE_PRIVATE).edit().putString(prefKey, filter).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.6.1: 설정 탭의 [도움말 모두 접기] — 모든 help.* 키(열림·닫힘·손상 값)와 고아·손상 open.* 키를
   * 한 번에 지우고 다시 그린다. 허용 목록의 open.<키>·언어·테마·업데이트 pref는 건드리지 않는다.
   */
  private void collapseAllHelp() {
    try {
      SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
      List<String> keys = AccordionPrefs.helpResetKeys(Views.prefSnapshot(uiPrefs));
      if (!keys.isEmpty()) {
        SharedPreferences.Editor ed = uiPrefs.edit();
        for (String key : keys) ed.remove(key);
        ed.apply();
      }
      toast("도움말을 모두 접었습니다");
    } catch (RuntimeException e) {
      toast("도움말을 접지 못했습니다");
    }
    render();
  }

  /**
   * v0.6.5 (PadCTS v1.3.20 parity): [확인 기록 지우기] 확인 창 — 지울 건수를 보여 주고 [지우기]를 한 번 더
   * 누르게 한다(오조작 방지). 카드의 [기록 지우기]와 [기록 요약] 다이얼로그 바로가기가 함께 쓴다.
   */
  private void confirmClearUpdateHistory() {
    if (!alive()) return;
    final int count = UpdateCenter.checkHistory(this).size();
    if (count <= 0) return;
    showGlassDialog(UpdateHistory.CLEAR_CONFIRM_TITLE, UpdateHistory.clearConfirmBody(count),
        "지우기", "취소", this::clearUpdateHistory, null, false);
  }

  /**
   * v0.6.5 (PadCTS v1.3.20 parity): [다운로드 기록 지우기] 확인 창 — 지울 건수를 보여 주고 [지우기]를 한 번 더
   * 누르게 한다(오조작 방지). 카드의 [다운로드 기록 지우기]와 [기록 요약] 다이얼로그 바로가기가 함께 쓴다.
   */
  private void confirmClearDownloadHistory() {
    if (!alive()) return;
    final int count = UpdateCenter.downloadHistory(this).size();
    if (count <= 0) return;
    showGlassDialog(DownloadHistory.CLEAR_CONFIRM_TITLE, DownloadHistory.clearConfirmBody(count),
        "지우기", "취소", this::clearDownloadHistory, null, false);
  }

  /** v0.5.1: 확인 기록 3줄만 지운다(마지막 확인 결과·최신 버전 정보는 그대로).
   * v0.5.2: 기록이 비면 필터 칩도 사라지므로 필터도 전체로 되돌린다 — 예전 필터(성공/실패)가 남아
   * 다음 확인 기록을 숨기는 일이 없게.
   * v0.6.6 (v0.6.5 후보 3): 지운 직후 한 번만 [되돌리기] 확인 창을 띄운다. */
  private void clearUpdateHistory() {
    UpdateCenter.clearCheckHistory(this);
    updateHistoryFilter = UpdateHistory.FILTER_ALL;
    // v0.6.8 (PadCTS v1.3.23 패리티): [기록 비우기]는 저장된 확인 필터를 전체로 되돌리고 접힘 상태 pref도 지운다.
    getSharedPreferences("ui", MODE_PRIVATE).edit()
        .putString(KEY_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)
        .remove(AccordionPrefs.openPref(UpdateHistory.PREF_KEY))
        .apply();
    final int cleared = UpdateCenter.clearedCheckHistoryCount();
    if (cleared > 0) {
      render();
      showUndoClearCheckDialog(cleared);
      return;
    }
    toast("업데이트 확인 기록을 지웠습니다");
    render();
  }

  /** v0.6.6 (v0.6.5 후보 3): [기록 지우기] 직후 확인 창의 [되돌리기] — 지운 확인 기록을 한 번만 그대로 돌려놓는다. */
  private void undoClearUpdateHistory() {
    boolean restored = UpdateCenter.undoClearCheckHistory(this);
    toast(UpdateHistory.undoDoneToast(restored ? UpdateCenter.checkHistory(this).size() : 0));
    render();
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 확인 기록을 지운 직후의 [되돌리기] 확인 창 —
   * 띄우기 직전 닫힘 훅을 걸고 띄운 뒤 종류("check")를 기억해 화면 재생성 뒤에도 같은 창을 다시 띄운다.
   */
  private void showUndoClearCheckDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(UpdateHistory.CLEAR_UNDO_TITLE, UpdateHistory.clearUndoBody(cleared),
        "되돌리기", "닫기", this::undoClearUpdateHistory, null, false);
    undoDialogKind = "check";
  }

  /** v0.5.9: 최근 다운로드 기록 3건만 지운다(받아 둔 업데이트·확인 기록·취소 ms는 그대로).
   * v0.6.3: 기록이 비면 다운로드 필터 칩도 사라지므로 필터를 전체로 되돌린다.
   * v0.6.6 (v0.6.5 후보 3): 지운 직후 한 번만 [되돌리기] 확인 창을 띄운다. */
  private void clearDownloadHistory() {
    UpdateCenter.clearDownloadHistory(this);
    downloadHistoryFilter = DownloadHistory.FILTER_ALL;
    // v0.6.8 (PadCTS v1.3.23 · PadFont v1.3.20 패리티): [기록 비우기]는 저장된 다운로드 필터를 전체로 되돌리고
    // 접힘 상태 pref(open.update_dl_history)도 함께 지운다 — 빈 기록에서 블록이 사라져 pref가 남던 문제 수정.
    getSharedPreferences("ui", MODE_PRIVATE).edit()
        .putString(KEY_DOWNLOAD_HISTORY_FILTER, DownloadHistory.FILTER_ALL)
        .remove(AccordionPrefs.openPref(DownloadHistory.PREF_KEY))
        .apply();
    final int cleared = UpdateCenter.clearedDownloadHistoryCount();
    if (cleared > 0) {
      render();
      showUndoClearDownloadDialog(cleared);
      return;
    }
    toast("다운로드 기록을 지웠습니다");
    render();
  }

  /** v0.6.6 (v0.6.5 후보 3): [다운로드 기록 지우기] 직후 확인 창의 [되돌리기] — 지운 기록을 한 번만 그대로 돌려놓는다. */
  private void undoClearDownloadHistory() {
    boolean restored = UpdateCenter.undoClearDownloadHistory(this);
    toast(DownloadHistory.undoDoneToast(restored ? UpdateCenter.downloadHistory(this).size() : 0));
    render();
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 다운로드 기록을 지운 직후의 [되돌리기] 확인 창 —
   * 띄우기 직전 닫힘 훅을 걸고 띄운 뒤 종류("download")를 기억한다.
   */
  private void showUndoClearDownloadDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(DownloadHistory.CLEAR_UNDO_TITLE, DownloadHistory.clearUndoBody(cleared),
        "되돌리기", "닫기", this::undoClearDownloadHistory, null, false);
    undoDialogKind = "download";
  }

  /**
   * v0.6.9 (PadGuard v0.3.14 · PadCTS v1.3.24 패리티): 화면이 다시 만들어졌을 때(테마 전환 recreate()·시스템
   * 재생성) 떠 있던 [되돌리기] 확인 창을 다시 띄운다. 보관분이 아직 유효한지(건수 > 0 · 그사이 새 기록 없음)를
   * 각 기록 잠금 안의 canUndo로 확인하고, 그사이 새 기록이 들어왔으면 다시 띄우지 않는다.
   */
  private void restoreUndoDialogAfterRecreate() {
    String kind = undoDialogKind;
    undoDialogKind = "";
    if ("check".equals(kind)) {
      int count = UpdateCenter.undoableCheckHistoryCount(this);
      if (count > 0) showUndoClearCheckDialog(count);
    } else if ("download".equals(kind)) {
      int count = UpdateCenter.undoableDownloadHistoryCount(this);
      if (count > 0) showUndoClearDownloadDialog(count);
    }
  }

  /**
   * v0.5.1/v0.5.2: [진단 복사]·[진단 공유]가 함께 쓰는 진단 본문 — 마지막 확인 결과(성공/실패·소요 시간 ms·사유)·
   * 최신 버전·APK 크기·받아 둔 업데이트·설치 서명 키·확인 기록 3줄(필터와 무관하게 전체, 오류 사유·소요 시간 포함).
   */
  private String buildUpdateDiagnostics() {
    String cur = "v" + UpdateCenter.currentVersion(this);
    long last = UpdateCenter.lastCheckedMs(this);
    long lastElapsed = UpdateCenter.lastElapsedMs(this);
    boolean lastOk = UpdateCenter.lastCheckOk(this);
    String err = UpdateCenter.lastError(this);
    String lastLine;
    if (last <= 0L) {
      lastLine = "아직 확인하지 않음";
    } else {
      StringBuilder sb = new StringBuilder(formatCheckTime(last));
      sb.append(lastOk ? " · 성공" : " · 실패");
      if (lastElapsed > 0L) sb.append(" · ").append(lastElapsed).append("ms");
      // v0.5.7: 오류 원문을 그대로 넣지 않고 정제·토큰 마스킹·시간 초과 예산 라벨을 거친다.
      if (!lastOk && err != null && !err.isEmpty()) sb.append(" — ").append(UpdateHistory.reasonLabel(err));
      lastLine = sb.toString();
    }
    String latest = UpdateCenter.latestVersion(this);
    String latestLine = latest.isEmpty() ? "" : "v" + latest
        + (UpdateCenter.available(this) ? " · 새 버전 있음" : " · 최신");
    long apkSize = UpdateCenter.latestApkSize(this);
    String apkSizeLine = apkSize > 0L ? AppUpdater.formatBytes(apkSize) : "";
    String pendingLine = UpdateCenter.pendingApk(this);
    String fp = UpdateCenter.installedSignerFingerprint(this);
    List<String> histLines = new ArrayList<>();
    List<UpdateHistory.Record> histRecords = UpdateCenter.checkHistory(this);
    for (UpdateHistory.Record rec : histRecords) {
      histLines.add(UpdateHistory.line(rec, formatCheckTime(rec.atMs)));
    }
    // v0.5.9: 최근 다운로드 결과 3건(성공·취소·실패 — 시각·파일·사유)도 같은 보고서에 넣는다.
    // v0.6.1 (PadCTS v1.3.16 패리티): 성공률·평균 소요 ms 통계 한 줄도 12번째 인자로 넣는다.
    List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);
    List<String> dlLines = new ArrayList<>();
    for (DownloadHistory.Record dlRec : dlHistory) {
      if (dlLines.size() >= DownloadHistory.MAX_RECORDS) break;
      dlLines.add(DownloadHistory.line(dlRec, formatCheckTime(dlRec.atMs)));
    }
    String dlStats = DownloadHistory.statsLine(dlHistory);
    // v0.5.6: 건수 배지(전체·성공·실패)와 최근 성공률 요약을 [진단 복사]·[진단 공유] 본문에 함께 넣는다.
    String report = UpdateHistory.diagnostics(cur,
        UpdateHistory.environmentLine(Build.VERSION.RELEASE, UpdateCenter.currentVersionCode(this),
            Locale.getDefault().toLanguageTag()),
        lastLine, latestLine, apkSizeLine, pendingLine, fp, histLines,
        UpdateHistory.historySummary(histRecords),
        UpdateHistory.cancelElapsedText(UpdateCenter.lastCancelMs(this)),
        dlLines,
        dlStats);
    return report;
  }

  /**
   * v0.5.1: [진단 복사] — buildUpdateDiagnostics 본문을 한 덩어리 글로 클립보드에 복사한다.
   * 복사에 실패하면 성공 문구 대신 실패 토스트를 띄운다(toastCopied).
   */
  private void copyUpdateDiagnostics() {
    String report = buildUpdateDiagnostics();
    boolean copied = copyToClipboard(report, "PayCal 업데이트 진단");
    toastCopied(copied, "업데이트 진단 정보를 복사했습니다");
  }

  /**
   * v0.5.2: [진단 공유] — 같은 진단 본문을 OS 공유 시트(ACTION_SEND text/plain)로 다른 앱에 보낸다.
   * 새 권한은 없다. 공유 화면을 열지 못하면(핸들러 없음·런타임 오류) 클립보드 복사로 대신하고 그 결과를
   * 안내 토스트로 알린다(UpdateHistory.shareFallbackMessage).
   */
  private void shareUpdateDiagnostics() {
    String report = buildUpdateDiagnostics();
    if (report == null || report.isEmpty()) {
      toast("공유할 진단 정보가 없습니다");
      return;
    }
    // v0.5.7 (SmoothOS v0.5.1 · PadCTS v1.3.12 교차 패치): 제목은 "PayCal v0.5.7 진단", 본문에는 머리말 한 줄
    // (버전 · 필터 선택: … · 최근 성공률)을 붙인 뒤 마스킹된 보고서를 보낸다. [진단 복사]는 맨 보고서 그대로.
    // v0.6.5: 머리말 둘째 줄에 다운로드 실패 분류별 건수와 성공률 추세 한 줄을 덧붙인다(diagShareBody 5인자).
    String curVersion = UpdateCenter.currentVersion(this);
    List<UpdateHistory.Record> shareHist = UpdateCenter.checkHistory(this);
    List<DownloadHistory.Record> shareDownloads = UpdateCenter.downloadHistory(this);
    // v0.6.7 감사(NextStop v0.1.39 패리티): 카드는 effectiveFilter로 사라진 분류를 이미 전체로 되돌렸는데
    // 공유는 저장된 필터를 그대로 적어 '필터 선택: HTTP 403 0' 같은 유령 선택이 나갔다 → 화면과 같은 값을 넘긴다.
    String body = UpdateHistory.diagShareBody(curVersion, report,
        UpdateHistory.effectiveFilter(updateHistoryFilter, shareHist), shareHist, shareDownloads);
    if (body.isEmpty()) {
      toast("공유할 진단 정보가 없습니다");
      return;
    }
    String subject = UpdateHistory.diagShareSubject(curVersion);
    Intent send = new Intent(Intent.ACTION_SEND);
    send.setType("text/plain");
    send.putExtra(Intent.EXTRA_SUBJECT, subject);
    send.putExtra(Intent.EXTRA_TEXT, body);
    try {
      startActivity(Intent.createChooser(send, "업데이트 진단 공유"));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(body, subject);
      toast(UpdateHistory.shareFallbackMessage(copied));
    }
  }

  private void maybeAutoUpdateCheck() {
    if (updateBusy || updateChecking) return;
    if (!UpdatePopup.shouldCheckOnLaunch(
        UpdateCenter.popupEnabled(this), UpdateCenter.lastCheckedMs(this), UpdateCenter.lastCheckOk(this), System.currentTimeMillis())) return;
    UpdateCenter.checkQuiet(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      if (!ok || release == null) return;
      if (TAB_SETTINGS.equals(tab)) render();
      if (UpdateCenter.popupEnabled(this)
          && UpdatePopup.shouldShowDialog(ok, newer, UpdateCenter.isSnoozed(this, release.version))) {
        showUpdateDialog(release);
      }
    });
  }

  private void onUpdateCheckClick() {
    if (updateBusy || updateChecking) return;
    updateChecking = true;
    updateBusy = true;
    updateBusyText = "업데이트 확인 중…";
    updateNotice = null;
    render();
    UpdateCenter.check(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      updateChecking = false;
      updateBusy = false;
      updateBusyText = "";
      if (!ok) {
        updateNotice = "업데이트 확인 실패: " + updateErrorText(error);
        updateNoticeError = true;
        render();
      } else if (newer && release != null) {
        render();
        showUpdateDialog(release);
      } else {
        updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
        updateNoticeError = false;
        render();
      }
    });
  }

  private void onUpdateInstallClick() {
    if (updateBusy || updateChecking) return;
    String pending = UpdateCenter.pendingApk(this);
    if (!pending.isEmpty()) {
      launchPendingInstall();
      return;
    }
    updateChecking = true;
    updateBusy = true;
    updateBusyText = "업데이트 확인 중…";
    updateNotice = null;
    render();
    UpdateCenter.check(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      updateChecking = false;
      updateBusy = false;
      updateBusyText = "";
      if (!ok || release == null) {
        updateNotice = "업데이트 확인 실패: " + updateErrorText(error);
        updateNoticeError = true;
        render();
      } else if (newer) {
        startUpdateDownload(release);
      } else {
        updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
        updateNoticeError = false;
        render();
      }
    });
  }

  private void showUpdateDialog(final AppUpdater.ReleaseInfo release) {
    if (!alive() || release == null) return;
    // v0.0.5: 다른 다이얼로그(날짜 상세·편집 등)를 밀어내지 않고 그 창이 닫힌 뒤에 띄운다.
    if (activeDialog != null && activeDialog.isShowing()) {
      deferredUpdateDialog = release;
      return;
    }
    String cur = "v" + UpdateCenter.currentVersion(this);
    String newer = "v" + release.version;
    String msg = "현재 " + cur + " → 새 버전 " + newer + "이 있습니다.";
    // v0.2.9: 화면 크기·높이·글꼴 배율로 실제 보이는 줄 수를 계산해 요약 글자 수를 정한다(휴대폰 ≤320자·태블릿 ≤480자).
    int summaryChars = UpdatePopup.summaryChars(
        getResources().getConfiguration().screenWidthDp,
        getResources().getConfiguration().screenHeightDp,
        getResources().getConfiguration().fontScale);
    String summary = AppUpdater.summarizeBody(release.body, summaryChars);
    if (!summary.isEmpty()) msg = msg + "\n\n" + summary;
    // v0.6.11 (SmoothOS v0.6.5 패리티): 받아 둔 대기 APK가 이 기기에서 설치할 수 없는 상태(서명·다운그레이드·
    // 패키지 불일치·minSdk 초과·같은 versionCode)면 팝업에도 이유와 대기 APK 정보를 적고, 같은 이름의 새 파일을
    // 다시 받게 하는 [업데이트] 대신 [닫기]와 [파일 지우기] 바로가기(카드와 같은 확인 창)를 둔다.
    final String pendingNow = UpdateCenter.pendingApk(this);
    String popupBlock = "";
    if (!pendingNow.isEmpty()) {
      UpdateCenter.PendingMeta pmeta = UpdateCenter.pendingMeta(this, pendingNow);
      final String popupReason = installCompatibility(pendingNow);
      final long popupInstalledCode = UpdateCenter.currentVersionCode(this);
      popupBlock = UpdateHistory.pendingInstallBlock(popupReason,
          pmeta == null ? 0 : pmeta.minSdk, pmeta == null ? 0L : pmeta.versionCode,
          Build.VERSION.SDK_INT, popupInstalledCode);
      if (!popupBlock.isEmpty()) {
        StringBuilder block = new StringBuilder();
        if (pmeta != null) {
          block.append(UpdateHistory.pendingMetaInfoLine(pmeta.versionName, pmeta.versionCode, pmeta.minSdk));
        }
        String compat = pmeta == null ? "" : UpdateHistory.pendingCompatNotice(pmeta.minSdk,
            pmeta.versionCode, Build.VERSION.SDK_INT, popupInstalledCode);
        if (!compat.isEmpty()) block.append(block.length() > 0 ? "\n" : "").append(compat);
        String blockNotice = UpdateHistory.pendingInstallBlockNotice(popupReason);
        if (!blockNotice.isEmpty()) block.append(block.length() > 0 ? "\n" : "").append(blockNotice);
        block.append(block.length() > 0 ? "\n" : "").append(UpdateHistory.pendingDeleteHint());
        if (block.length() > 0) msg = msg + "\n\n" + block;
      }
    }
    if (!popupBlock.isEmpty()) {
      showGlassDialog("업데이트 " + newer, msg, "닫기", null, null, null, false,
          "파일 지우기", this::deletePendingApkFromCard);
      return;
    }
    showGlassDialog("업데이트 " + newer, msg, "업데이트", "나중에",
        () -> startUpdateDownload(release), () -> UpdateCenter.snoozeVersion(this, release.version), false);
  }

  private void handleAdoptedCheckResult(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error) {
    if (!alive()) return;
    updateChecking = false;
    updateBusy = false;
    updateBusyText = "";
    if (!ok) {
      updateNotice = "업데이트 확인 실패: " + updateErrorText(error);
      updateNoticeError = true;
      render();
    } else if (newer && release != null) {
      render();
      showUpdateDialog(release);
    } else {
      updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
      updateNoticeError = false;
      render();
    }
  }

  private void startUpdateDownload(final AppUpdater.ReleaseInfo release) {
    if (updateBusy) return;
    updateBusy = true;
    updateDownloading = true;
    updateCancelRequested = false;
    updateBusyText = "업데이트 내려받는 중…";
    updateNotice = null;
    render();
    // v0.3.0: 내려받는 동안 받은 양·전체 크기를 UPDATE 카드 진행 줄에 보여 준다(콜백은 네트워크 스레드).
    // v0.5.7: 재시도 대기 중 "다시 시도 1/2" 안내(onRetry)와 [다운로드 취소]를 같은 콜백으로 받는다.
    UpdateCenter.downloadAndVerify(this, release, release.version, downloadCallback(),
        (done, total) -> {
          main.post(() -> {
            // v0.5.8: [다운로드 취소]를 누른 뒤에는 결과가 올 때까지 진행률 콜백을 무시한다(진행률 동결).
            // v0.5.9: 진행률 스냅샷은 UpdateCenter가 화면과 무관하게 갱신한다 — 화면은 같은 스냅샷을 읽는다.
            if (!alive()) return;
            if (updateCancelRequested) return;
            updateBusyText = UpdateCenter.downloadProgressText();
            if (updateBusyView != null) updateBusyView.setText(updateBusyText);
            refreshUpdateProgressBar();
          });
        });
  }

  /**
   * v0.5.7: 다운로드 완료·재시도 안내를 받는 콜백. 화면이 재생성돼도 adopt되어 지금 화면으로 온다.
   */
  private UpdateCenter.DownloadCallback downloadCallback() {
    return new UpdateCenter.DownloadCallback() {
      @Override
      public void onRetry(int retry, int totalRetries) {
        // v0.5.8: 취소 중에는 재시도 안내도 진행률 갱신도 "취소하는 중…"을 덮지 않는다.
        // v0.5.9: 재시도 번호도 UpdateCenter 진행률 스냅샷에서 읽는다(재생성 뒤에도 이어 표시).
        if (!alive() || updateCancelRequested) return;
        updateBusyText = UpdateCenter.downloadProgressText();
        // v0.6.2: 재시도 안내는 버킷과 무관하게 한 번 읽어 준다.
        updateAnnounceBucket = -1;
        if (updateBusyView != null) updateBusyView.setText(updateBusyText);
        refreshUpdateProgressBar();
      }

      @Override
      public void onDownloadProgress(long bytesRead, long totalBytes) {
        // v0.5.9: 진행률 스냅샷(UpdateCenter)을 읽어 진행 줄만 제자리에서 바꾼다 — 화면이 재생성돼
        // adopt된 새 화면도 이 콜백으로 계속 진행률·재시도 번호를 이어 받는다.
        if (!alive() || updateCancelRequested) return;
        updateBusyText = UpdateCenter.downloadProgressText();
        if (updateBusyView != null) updateBusyView.setText(updateBusyText);
        // v0.6.0: 가로 진행 막대도 같은 스냅샷에서 결정적 %·indeterminate를 따라 움직인다.
        refreshUpdateProgressBar();
      }

      @Override
      public void onDownloaded(
          boolean ok, String fileName, String sha256, String reasonKey, String detail) {
        handleUpdateDownloadResult(ok, fileName, sha256, reasonKey, detail);
      }
    };
  }

  /**
   * v0.5.7: [다운로드 취소] — 다운로드 워커 스레드를 interrupt해 재시도 대기를 즉시 깨우고 .part를 편다.
   * 이미 검증된 이전 대기 APK는 건드리지 않는다.
   */
  private void cancelUpdateDownload() {
    if (!updateDownloading || updateCancelRequested) return;
    updateCancelRequested = true;
    boolean requested = UpdateCenter.cancelDownload();
    if (!requested) {
      // v0.6.0 감사: 워커가 이미 검증을 끝내고 결과 배달만 남은 순간의 늦은 취소다. 취소 요청을 되돌리면
      // 곧바로 도착한 성공 결과가 설치 화면을 자동으로 열어 버리므로, 요청을 유지해 결과가 오면
      // CANCEL_TOO_LATE(설치 화면 미오픈·받은 APK는 남김)로 처리한다. 배달은 바로 오므로 오래 잠기지 않는다.
      updateBusyText = UpdateProgress.cancelLine();
      render();
      return;
    }
    updateBusyText = UpdateProgress.cancelLine();
    render();
  }

  private void handleUpdateDownloadResult(boolean ok, String fileName, String sha, String reasonKey, String detail) {
    if (!alive()) return;
    final boolean cancelRequested = updateCancelRequested;
    final boolean interrupted = !ok && AppUpdater.isInterruptError(detail);
    updateBusy = false;
    updateDownloading = false;
    updateCancelRequested = false;
    updateBusyText = "";
    int cancelOutcome = UpdateProgress.cancelOutcome(cancelRequested || interrupted, ok, interrupted);
    if (cancelOutcome == UpdateProgress.CANCEL_DONE) {
      // v0.5.8: 사용자가 누른 [다운로드 취소]는 오류가 아니라 취소 안내(소요 ms 포함)를 보여 준다.
      updateNotice = UpdateProgress.cancelDoneLine(UpdateCenter.lastCancelMs(this));
      updateNoticeError = false;
      render();
      return;
    }
    if (cancelOutcome == UpdateProgress.CANCEL_TOO_LATE) {
      // v0.5.8 감사: 취소를 눌렀지만 그 사이 검증까지 끝난 경우 설치 화면을 자동으로 열지 않는다.
      updateNotice = UpdateProgress.cancelTooLateLine();
      updateNoticeError = false;
      render();
      return;
    }
    if (!ok) {
      updateNotice = "update_sha_failed".equals(reasonKey)
          ? "SHA-256 검증 실패 — 설치하지 않았습니다"
          : "update_digest_failed".equals(reasonKey)
              ? "업데이트 중단 — API 다이제스트와 체크섬 파일이 서로 달라 설치하지 않았습니다"
              : "update_sha_asset_failed".equals(reasonKey)
                  ? "업데이트 중단 — 체크섬 파일(.sha256) 내용이 손상돼 설치하지 않았습니다"
                  : AppUpdater.isSpaceFailure(detail)
                      ? "저장 공간이 부족합니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요"
                      : "다운로드 실패: " + updateErrorText(detail);
      updateNoticeError = true;
      render();
      return;
    }
    updateNotice = "SHA-256 검증 완료 — 설치 화면을 엽니다";
    updateNoticeError = false;
    render();
    if (!UpdateCenter.canInstall(this)) {
      UpdateCenter.setWaitingInstallPermission(this, true);
      showInstallPermissionDialog();
    } else {
      launchPendingInstall();
    }
  }

  private void showInstallPermissionDialog() {
    if (!alive()) return;
    showGlassDialog("설치 권한이 필요합니다",
        "'알 수 없는 앱 설치'에서 PayCal을 허용한 뒤 돌아오면 설치가 이어집니다.",
        "설정 열기", "나중에", this::openInstallPermission,
        () -> {
          UpdateCenter.setWaitingInstallPermission(this, false);
          render();
        }, false);
  }

  private void openInstallPermission() {
    UpdateCenter.setWaitingInstallPermission(this, true);
    if (UpdateCenter.openInstallPermissionSettings(this)) {
      updateNotice = "설정에서 PayCal의 설치를 허용해 주세요";
      updateNoticeError = false;
    } else {
      updateNotice = "설정 화면을 열지 못했습니다";
      updateNoticeError = true;
    }
    render();
  }

  private void launchPendingInstall() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = "받아 둔 업데이트 APK가 없습니다";
      updateNoticeError = true;
      render();
      return;
    }
    if (UpdateCenter.signerState(this, pending) == UpdateCenter.SIGNER_MISMATCH) {
      updateNotice = "서명 키가 달라 덮어쓰기 설치가 안 됩니다";
      updateNoticeError = true;
      showSignerMismatchDialog();
      return;
    }
    // v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 설치 직전 호환성 검사가 카드가 이미 읽은 아카이브
    // 캐시(InstallArchiveCache)를 다시 읽지 않고 나눠 쓴다 — 패키지 불일치·다운그레이드는 설치 전에 설명한다.
    final String blocked = installCompatibility(pending);
    if (!InstallCheck.OK.equals(blocked)) {
      updateNotice = InstallCheck.statusText(blocked);
      updateNoticeError = true;
      showInstallBlockedDialog(blocked);
      return;
    }
    // v0.6.10 (SmoothOS v0.6.4 패리티): InstallCheck 사유가 아니어도 대기 APK의 minSdk가 기기 API보다 높거나
    // versionCode가 설치본과 같으면 설치 창을 열지 않고 미리 설명한다 — 카드의 비활성 [설치할 수 없어요]와 같은 결정.
    UpdateCenter.PendingMeta pmeta = UpdateCenter.pendingMeta(this, pending);
    final String installBlock = UpdateHistory.pendingInstallBlock(blocked,
        pmeta == null ? 0 : pmeta.minSdk, pmeta == null ? 0L : pmeta.versionCode,
        Build.VERSION.SDK_INT, UpdateCenter.currentVersionCode(this));
    if (!installBlock.isEmpty()) {
      updateNotice = "minsdk".equals(installBlock)
          ? "이 기기(Android API " + Build.VERSION.SDK_INT + ")보다 높은 API가 필요해 설치할 수 없어요"
          : "이미 설치된 버전과 versionCode가 같아 설치해도 버전이 바뀌지 않아요";
      updateNoticeError = true;
      showPendingInstallBlockedDialog(pmeta);
      return;
    }
    launchPendingInstallForce();
  }

  /**
   * v0.6.7 (PadFont v1.3.19 · PadCTS v1.3.22 패리티): 설치 직전 호환성 검사 — 설치된 앱과 받아 둔 APK의
   * 패키지명·서명 이력·버전 코드. 아카이브 필드는 카드의 한 번의 읽기와 공유하는 캐시
   * ({@link UpdateCenter#pendingInstallArchive})에서 가져오고, 아카이브 값을 모르면 막지 않고
   * 시스템 설치기를 최종 판정으로 둔다.
   */
  private String installCompatibility(String fileName) {
    AppUpdater.InstallArchive install = UpdateCenter.pendingInstallArchive(this, fileName);
    String archivePkg = install == null ? "" : install.packageName;
    String archiveSigners = install == null ? "" : install.signers;
    long archiveCode = install == null ? 0L : install.versionCode;
    return InstallCheck.check(
        getPackageName(),
        archivePkg,
        UpdateCenter.installedSignerFingerprints(this),
        archiveSigners,
        UpdateCenter.currentVersionCode(this),
        archiveCode);
  }

  /** v0.6.7: 설치를 막는 이유(다운그레이드 · 패키지 불일치)를 기존 공용 다이얼로그로 설명한다. */
  private void showInstallBlockedDialog(final String reason) {
    if (!alive()) return;
    showGlassDialog(InstallCheck.titleText(reason), InstallCheck.messageText(reason),
        "확인", null, null, null, false);
  }

  /**
   * v0.6.10 (SmoothOS v0.6.4 패리티): minSdk가 기기 API보다 높거나 versionCode가 설치본과 같은 대기 APK를
   * 설치하려 할 때 — 사전 안내 문구와 [파일 지우기] 안내를 보여 주고 설치 창을 열지 않는다.
   */
  private void showPendingInstallBlockedDialog(final UpdateCenter.PendingMeta meta) {
    if (!alive()) return;
    String body = UpdateHistory.pendingCompatNotice(meta == null ? 0 : meta.minSdk,
        meta == null ? 0L : meta.versionCode, Build.VERSION.SDK_INT, UpdateCenter.currentVersionCode(this));
    if (body == null || body.isEmpty()) body = "받아 둔 업데이트를 이 기기에 설치할 수 없어요.";
    showGlassDialog("업데이트를 설치할 수 없어요", body + "\n\n" + UpdateHistory.pendingDeleteHint(),
        "확인", null, null, null, false);
  }

  private void launchPendingInstallForce() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = "받아 둔 업데이트 APK가 없습니다";
      updateNoticeError = true;
      render();
      return;
    }
    if (!UpdateCenter.launchInstall(this, pending)) {
      updateNotice = "설치 화면을 열지 못했습니다: " + pending;
      updateNoticeError = true;
      render();
      return;
    }
    updateNotice = "설치 화면을 열었습니다";
    updateNoticeError = false;
    render();
  }

  private void showSignerMismatchDialog() {
    if (!alive()) return;
    showGlassDialog("서명 키가 다릅니다",
        "이전 버전과 서명 키가 다른 APK라서 덮어쓰기 설치가 안 됩니다. 앱 정보에서 제거한 뒤 새로 설치하세요.",
        "앱 정보 열기", "나중에", this::openAppDetails, null, true);
  }

  private void openAppDetails() {
    try {
      Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      i.setData(Uri.parse("package:" + getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      updateNotice = "앱 정보 화면을 열지 못했습니다";
      updateNoticeError = true;
      render();
    }
  }

  /**
   * v0.6.0 (PadCTS v1.3.14 패리티): UPDATE 카드 진행 줄 아래 가로 진행 막대. 전체 크기를 알면 결정적
   * 0~100%(단색 채움 — Views.SliderTrack, 0% 그라데이션), 모르면 indeterminate. 진행 줄 옆 글자가 같은
   * 상태를 말하므로 TalkBack 대상에서 빼고, 취소·완료·실패하면 부르지 않는다(숨김).
   */
  private void addUpdateProgressBar(LinearLayout parent, int state) {
    ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setProgressDrawable(new Views.SliderTrack(this));
    bar.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    applyUpdateProgressBarState(bar, state);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(Views.GLASS_TRACK_DP));
    lp.setMargins(0, dp(UiTokens.SPACE_8_DP), 0, 0);
    parent.addView(bar, lp);
    updateBarView = bar;
  }

  /** v0.6.0: 막대 상태(0~100 결정적·-1 indeterminate·-2 숨김)를 View에 반영한다. */
  private void applyUpdateProgressBarState(ProgressBar bar, int state) {
    if (bar == null) return;
    if (state == UpdateProgress.BAR_HIDDEN) {
      bar.setVisibility(View.GONE);
      return;
    }
    bar.setVisibility(View.VISIBLE);
    if (state == UpdateProgress.BAR_INDETERMINATE) {
      if (!bar.isIndeterminate()) bar.setIndeterminate(true);
      return;
    }
    if (bar.isIndeterminate()) bar.setIndeterminate(false);
    int pct = Math.max(0, Math.min(100, state));
    if (bar.getProgress() != pct) bar.setProgress(pct);
  }

  /** v0.6.0: 화면을 다시 그리지 않고 진행 막대만 최신 스냅샷에 맞춘다(진행 콜백·재시도 콜백). */
  private void refreshUpdateProgressBar() {
    if (!alive() || updateBarView == null) return;
    applyUpdateProgressBarState(updateBarView,
        UpdateCenter.downloadProgressBarState(updateDownloading && !updateCancelRequested));
    // v0.6.2 (PadCTS v1.3.15 parity): TalkBack 낭독은 버킷(10%·1 MB)이 바뀔 때만 — 64 KB마다 읽지 않는다.
    if (updateBusyView != null && updateDownloading) {
      int bucket = UpdateCenter.downloadAnnounceBucket();
      if (bucket != updateAnnounceBucket) {
        updateAnnounceBucket = bucket;
        updateBusyView.setContentDescription(updateBusyText == null ? "" : updateBusyText);
      }
    }
  }

  private void addBusyRow(LinearLayout parent, String text) {
    LinearLayout busyRow = new LinearLayout(this);
    busyRow.setGravity(Gravity.CENTER_VERTICAL);
    busyRow.setPadding(0, dp(6), 0, dp(6));
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
    pb.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    // v0.6.2: 작은 스피너는 장식 — 진행 상태는 옆 글자(contentDescription)가 말하므로 TalkBack 대상에서 뺀다.
    pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    busyRow.addView(pb, new LinearLayout.LayoutParams(dp(24), dp(24)));
    TextView bt = new TextView(this);
    bt.setText(text);
    Views.pageText(bt, Views.BODY);
    bt.setTypeface(Views.medium());
    bt.setTextColor(ink(R.color.op_primary));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
    bp.setMargins(dp(10), 0, 0, 0);
    busyRow.addView(bt, bp);
    parent.addView(busyRow);
    // v0.3.0: 내려받기 진행률을 글자만 바꿔 갱신할 수 있게 기억한다(render() 시작에서 비움).
    updateBusyView = bt;
  }
}
