// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.0 → v0.5.3 — 홈 화면 위젯(AppWidgetProvider): 이번 달 예상 실수령·급여일 D-day 요약과
// 오늘 [정상]·[휴무] 원탭 기록. 새 권한 없이 PendingIntent(앱 내부 비공개 리시버 브로드캐스트 +
// MainActivity 열기)만 쓴다. v0.5.1: 크기별 레이아웃 — 좁은 위젯(2×2 등)은 예상 실수령액·급여일
// D-day만, 넓은 위젯(4×2 등)은 오늘 상태·[정상]·[휴무] 버튼·안내까지 보여 준다. v0.5.2: 마지막
// 갱신 시각·넓은 위젯 전월 대비 한 줄, 옵션 스냅샷 경합·빈 옵션 폴백 수정. v0.5.3: 상태 줄 5초
// 되돌리기 손잡이(ACTION_UNDO)·전월 대비 한 줄 증감 방향 단색 강조.
package dev.warage.paycal;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

public final class PayCalWidget extends AppWidgetProvider {

  /** v0.5.7: 메인 루퍼의 5초 만료 재그리기 예약(프로세스가 살아 있는 동안 정확히 5초 뒤). */
  private static final Handler MAIN = new Handler(Looper.getMainLooper());
  /** v0.5.7: 예약된 재그리기 러너 — 새 탭·새 예약이 오면 이전 것을 취소한다. */
  private static Runnable pendingUndoRefresh;

  @Override
  public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
    updateAll(context);
  }

  @Override
  public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
      int appWidgetId, Bundle newOptions) {
    // v0.5.1: 크기를 바꾸면 그 위젯의 새 폭으로 좁은/넓은 레이아웃을 골라 다시 그린다.
    updateOne(context, appWidgetManager, appWidgetId, newOptions);
  }

  /** v0.5.0: 앱이 가진 SharedPreferences(appPrefs)를 PayStore 저장소로 감싼다. */
  static PayStore.Storage storage(final SharedPreferences appPrefs) {
    return new PayStore.Storage() {
      @Override public String get(String key) {
        return SafePrefs.getString(appPrefs.getAll(), key, null);
      }

      @Override public void put(String key, String value) {
        appPrefs.edit().putString(key, value).apply();
      }
    };
  }

  /** v0.5.1: AppWidgetManager 옵션의 최소 폭(dp) — 없거나 읽지 못하면 0(폭 모름). */
  static int minWidthDp(Bundle options) {
    if (options == null) return 0;
    try {
      return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
    } catch (RuntimeException e) {
      return 0;
    }
  }

  /** v0.5.0/v0.5.2: 지금 저장된 데이터와 위젯 상태로 위젯 한 벌의 표시 모델을 만든다.
   * v0.5.2 감사: 위젯 상태 prefs를 두 번(getAll 두 번) 읽으면 그 사이 리시버가 쓴 문장과 시각이
   * 서로 다른 시점의 값이 될 수 있었다 — 한 번의 {@code getAll()} 스냅샷에서 둘 다 읽는다. */
  private static PayWidget.Model loadModel(Context app) {
    SharedPreferences appPrefs = app.getSharedPreferences(PayStore.PREFS_APP, Context.MODE_PRIVATE);
    SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
    PayData data = PayStore.load(storage(appPrefs));
    Map<String, ?> wAll = wPrefs.getAll();
    String status = SafePrefs.getString(wAll, PayWidget.KEY_STATUS_TEXT, "");
    long statusAt = SafePrefs.getLong(wAll, PayWidget.KEY_STATUS_AT, 0L);
    // v0.5.3: 같은 스냅샷에서 되돌리기 손잡이 상태(스냅샷·시각·날짜)를 읽어 5초 안일 때만 누를 수 있게 한다.
    String undoPayload = SafePrefs.getString(wAll, PayWidget.KEY_UNDO, "");
    long undoAt = SafePrefs.getLong(wAll, PayWidget.KEY_UNDO_AT, 0L);
    String undoDate = SafePrefs.getString(wAll, PayWidget.KEY_UNDO_DATE, "");
    LocalDate today = LocalDate.now();
    long nowMs = System.currentTimeMillis();
    boolean undoReady = !undoPayload.isEmpty()
        && PayWidget.undoAvailable(undoAt, nowMs, undoDate, today);
    return PayWidget.model(data, today, status, statusAt, nowMs, ZoneId.systemDefault(), undoReady);
  }

  /** v0.5.0/v0.5.1: 지금 데이터로 홈 화면 위젯을 모두 새로 그린다(위젯마다 자기 폭에 맞춰). 없으면 0. */
  static int updateAll(Context context) {
    if (context == null) return 0;
    Context app = context.getApplicationContext();
    if (app == null) app = context;
    int[] ids;
    try {
      AppWidgetManager mgr = AppWidgetManager.getInstance(app);
      if (mgr == null) return 0;
      ids = mgr.getAppWidgetIds(new ComponentName(app, PayCalWidget.class));
      if (ids == null || ids.length == 0) return 0;
      PayWidget.Model model = loadModel(app);
      int updated = 0;
      for (int id : ids) {
        try {
          boolean compact = PayWidget.compactForWidth(minWidthDp(mgr.getAppWidgetOptions(id)));
          mgr.updateAppWidget(id, buildViews(app, model, compact));
          updated++;
        } catch (RuntimeException ignored) {
        }
      }
      // v0.5.7: 되돌리기 창이 아직 살아 있으면 창이 닫힐 때 스스로 다시 그리도록 예약한다.
      scheduleUndoRefresh(app);
      return updated;
    } catch (RuntimeException e) {
      return 0;
    }
  }

  /**
   * v0.5.7: 5초 되돌리기 창이 닫힐 때 위젯이 스스로 다시 그려 상태 줄의 {@code 탭하여 되돌리기}
   * 안내를 평범한 상태 안내로 되돌린다. 프로세스가 살아 있으면 메인 Handler가 정확히 창이 닫힌
   * 직후에 깨어나고, 프로세스가 사라진 경우를 위해 같은 시각의 불정밀 AlarmManager.set 예약도
   * 남긴다(새 권한 없음 — 정밀 알림 권한이 필요한 정확한 시각 예약은 쓰지 않는다).
   */
  static void scheduleUndoRefresh(Context context) {
    if (context == null) return;
    final Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    try {
      SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
      Map<String, ?> wAll = wPrefs.getAll();
      String payload = SafePrefs.getString(wAll, PayWidget.KEY_UNDO, "");
      long undoAt = SafePrefs.getLong(wAll, PayWidget.KEY_UNDO_AT, 0L);
      if (payload.isEmpty() || undoAt <= 0L) return;
      long now = System.currentTimeMillis();
      long delay = PayWidget.undoRefreshDelayMs(undoAt, now);
      if (delay <= 0L) return;
      if (pendingUndoRefresh != null) MAIN.removeCallbacks(pendingUndoRefresh);
      pendingUndoRefresh = new Runnable() {
        @Override public void run() {
          pendingUndoRefresh = null;
          if (expireUndoIfDue(app)) {
            updateAll(app);
          } else {
            // 새 탭이 들어와 창이 다시 살아났다 — 새 시각에 맞춰 다시 예약한다.
            scheduleUndoRefresh(app);
          }
        }
      };
      MAIN.postDelayed(pendingUndoRefresh, Math.min(delay + 40L, PayWidget.UNDO_WINDOW_MS + 40L));
      scheduleUndoAlarm(app, now + delay + 100L);
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.5.7: 불정밀 알림 예약(새 권한 없음) — 프로세스가 죽어 Handler가 못 깨도 앱 내부 리시버가 다시 그린다. */
  private static void scheduleUndoAlarm(Context app, long atMs) {
    try {
      AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
      if (am == null) return;
      Intent i = new Intent(app, WidgetActionReceiver.class);
      i.setAction(PayWidget.ACTION_UNDO_CHECK);
      i.setPackage(app.getPackageName());
      PendingIntent pi = PendingIntent.getBroadcast(app, 5, i,
          PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      am.set(AlarmManager.RTC, atMs, pi);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.5.7: 되돌리기 창이 닫혔으면(또는 날짜가 바뀌었으면) 남아 있던 Undo 스냅샷을 지운다.
   * 아직 창 안이면 아무것도 하지 않고 false. 위젯은 {@link PayWidget#shouldClearUndo}로 판단한다.
   */
  static boolean expireUndoIfDue(Context context) {
    if (context == null) return false;
    Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    try {
      SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
      Map<String, ?> wAll = wPrefs.getAll();
      String payload = SafePrefs.getString(wAll, PayWidget.KEY_UNDO, "");
      long undoAt = SafePrefs.getLong(wAll, PayWidget.KEY_UNDO_AT, 0L);
      String undoDate = SafePrefs.getString(wAll, PayWidget.KEY_UNDO_DATE, "");
      if (!PayWidget.shouldClearUndo(payload, undoAt, System.currentTimeMillis(), undoDate, LocalDate.now())) {
        return false;
      }
      wPrefs.edit()
          .putString(PayWidget.KEY_UNDO, "")
          .putLong(PayWidget.KEY_UNDO_AT, 0L)
          .putString(PayWidget.KEY_UNDO_DATE, "")
          .apply();
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.5.1: 크기 변경 콜백에서 그 위젯 하나만 새 옵션의 폭으로 좁은/넓은 레이아웃을 골라 다시 그린다.
   * v0.5.2 감사: 새 옵션에 최소 폭 키가 없으면(빈 Bundle·키 누락) 그 값이 0(폭 모름)이 되어 작은 위젯도
   * 넓은 레이아웃으로 그려졌다 — 폭 키가 있을 때만 새 옵션을 쓰고, 없으면 AppWidgetManager에 저장된
   * 옵션으로 판정한다.
   */
  static int updateOne(Context context, AppWidgetManager mgr, int appWidgetId, Bundle newOptions) {
    if (context == null || mgr == null || appWidgetId <= 0) return 0;
    Context app = context.getApplicationContext();
    if (app == null) app = context;
    try {
      Bundle options = newOptions;
      if (options == null || !options.containsKey(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)) {
        options = mgr.getAppWidgetOptions(appWidgetId);
      }
      boolean compact = PayWidget.compactForWidth(minWidthDp(options));
      mgr.updateAppWidget(appWidgetId, buildViews(app, loadModel(app), compact));
      scheduleUndoRefresh(app);
      return 1;
    } catch (RuntimeException e) {
      return 0;
    }
  }

  /**
   * v0.5.0/v0.5.1: 위젯 한 벌의 RemoteViews — 요약(누르면 앱 열기)·오늘 상태·[정상]·[휴무]·상태 안내.
   * {@code compact}면 오늘 상태·버튼·안내 줄을 숨기고 예상 실수령액·급여일 D-day만 보여 준다.
   */
  static RemoteViews buildViews(Context c, PayWidget.Model m, boolean compact) {
    RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_paycal);
    PayWidget.Model model = m == null ? new PayWidget.Model() : m;
    rv.setTextViewText(R.id.widget_title, model.monthLabel);
    rv.setTextViewText(R.id.widget_amount, model.amount);
    if (model.hasDday()) {
      rv.setViewVisibility(R.id.widget_dday, View.VISIBLE);
      rv.setTextViewText(R.id.widget_dday, model.dday);
    } else {
      rv.setViewVisibility(R.id.widget_dday, View.GONE);
    }
    rv.setTextViewText(R.id.widget_today, model.today);
    rv.setTextViewText(R.id.widget_compare, model.compare == null ? "" : model.compare);
    // v0.5.3: 전월 대비 한 줄을 증감 방향에 따라 단색으로 강조한다 — 늘면 op_success, 줄면 op_danger,
    // 같거나 기록이 없으면 중립(op_text_secondary). 그라데이션 없음. 부호(+/-)가 글자에도 있어 색만으로 구분하지 않는다.
    int compareColor = R.color.op_text_secondary;
    if (model.compareSign > 0) compareColor = R.color.op_success;
    else if (model.compareSign < 0) compareColor = R.color.op_danger;
    rv.setTextColor(R.id.widget_compare, c.getColor(compareColor));
    rv.setTextViewText(R.id.widget_updated, model.updated == null ? "" : model.updated);
    rv.setTextViewText(R.id.widget_status, model.status);
    // v0.5.1: 좁은 위젯은 예상 실수령액·D-day만 — 나머지 줄은 GONE이라 TalkBack도 숨은 글자를 읽지 않는다.
    // v0.5.2: 넓은 위젯에만 전월 대비 한 줄(widget_compare)을 보여 주고, 갱신 시각(widget_updated)은 두 레이아웃 모두 보여 준다.
    int extra = compact ? View.GONE : View.VISIBLE;
    rv.setViewVisibility(R.id.widget_today, extra);
    rv.setViewVisibility(R.id.widget_buttons, extra);
    rv.setViewVisibility(R.id.widget_status, extra);
    rv.setViewVisibility(R.id.widget_compare,
        compact || model.compare == null || model.compare.isEmpty() ? View.GONE : View.VISIBLE);
    rv.setViewVisibility(R.id.widget_updated,
        model.updated == null || model.updated.isEmpty() ? View.GONE : View.VISIBLE);
    rv.setContentDescription(R.id.widget_summary, compact ? model.a11yCompact : model.a11y);

    // 요약을 누르면 PayCal을 연다(새 창이 아니라 기존 작업으로). PendingIntent는 불변(FLAG_IMMUTABLE).
    Intent open = new Intent(c, MainActivity.class);
    open.setAction(PayWidget.ACTION_OPEN);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    rv.setOnClickPendingIntent(R.id.widget_summary,
        PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

    // [정상]·[휴무]는 앱 안의 비공개 리시버(WidgetActionReceiver)로 가는 브로드캐스트 PendingIntent만 쓴다 — 새 권한 없음.
    if (!compact) {
      rv.setOnClickPendingIntent(R.id.widget_btn_normal, actionPending(c, PayWidget.ACTION_NORMAL, 2));
      rv.setOnClickPendingIntent(R.id.widget_btn_off, actionPending(c, PayWidget.ACTION_OFF, 3));
      // v0.5.3: 탭 직후 5초 안(모델 canUndo)일 때만 상태 줄을 되돌리기 손잡이로 만든다 — 새 권한 0개.
      if (model.canUndo) {
        rv.setOnClickPendingIntent(R.id.widget_status, actionPending(c, PayWidget.ACTION_UNDO, 4));
      }
    }
    return rv;
  }

  static PendingIntent actionPending(Context c, String action, int requestCode) {
    Intent i = new Intent(c, WidgetActionReceiver.class);
    i.setAction(action);
    i.setPackage(c.getPackageName());
    return PendingIntent.getBroadcast(c, requestCode, i,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
}
