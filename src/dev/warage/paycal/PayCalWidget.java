// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.0 — 홈 화면 위젯(AppWidgetProvider): 이번 달 예상 실수령·급여일 D-day 요약과
// 오늘 [정상]·[휴무] 원탭 기록. 새 권한 없이 PendingIntent(앱 내부 비공개 리시버 브로드캐스트 +
// MainActivity 열기)만 쓴다.
package dev.warage.paycal;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;

public final class PayCalWidget extends AppWidgetProvider {

  @Override
  public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
    updateAll(context);
  }

  @Override
  public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
      int appWidgetId, android.os.Bundle newOptions) {
    // 크기를 바꾸면 다시 그린다(레이아웃은 고정, 글자 줄임만 레이아웃이 맞춘다).
    updateAll(context);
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

  /** v0.5.0: 지금 데이터로 홈 화면 위젯을 모두 새로 그린다. 위젯이 없으면 아무 일도 하지 않고 0. */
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
      SharedPreferences appPrefs = app.getSharedPreferences(PayStore.PREFS_APP, Context.MODE_PRIVATE);
      SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
      PayData data = PayStore.load(storage(appPrefs));
      String status = SafePrefs.getString(wPrefs.getAll(), PayWidget.KEY_STATUS_TEXT, "");
      long statusAt = SafePrefs.getLong(wPrefs.getAll(), PayWidget.KEY_STATUS_AT, 0L);
      PayWidget.Model model = PayWidget.model(data, LocalDate.now(), status, statusAt, System.currentTimeMillis());
      RemoteViews views = buildViews(app, model);
      int updated = 0;
      for (int id : ids) {
        try {
          mgr.updateAppWidget(id, views);
          updated++;
        } catch (RuntimeException ignored) {
        }
      }
      return updated;
    } catch (RuntimeException e) {
      return 0;
    }
  }

  /** v0.5.0: 위젯 한 벌의 RemoteViews — 요약(누르면 앱 열기)·오늘 상태·[정상]·[휴무]·상태 안내. */
  static RemoteViews buildViews(Context c, PayWidget.Model m) {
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
    rv.setTextViewText(R.id.widget_status, model.status);
    rv.setContentDescription(R.id.widget_summary, model.a11y);

    // 요약을 누르면 PayCal을 연다(새 창이 아니라 기존 작업으로). PendingIntent는 불변(FLAG_IMMUTABLE).
    Intent open = new Intent(c, MainActivity.class);
    open.setAction(PayWidget.ACTION_OPEN);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    rv.setOnClickPendingIntent(R.id.widget_summary,
        PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

    // [정상]·[휴무]는 앱 안의 비공개 리시버(WidgetActionReceiver)로 가는 브로드캐스트 PendingIntent만 쓴다 — 새 권한 없음.
    rv.setOnClickPendingIntent(R.id.widget_btn_normal, actionPending(c, PayWidget.ACTION_NORMAL, 2));
    rv.setOnClickPendingIntent(R.id.widget_btn_off, actionPending(c, PayWidget.ACTION_OFF, 3));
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
