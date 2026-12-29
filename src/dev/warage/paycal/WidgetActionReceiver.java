// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.0 — 홈 화면 위젯의 [정상]/[휴무] 원탭 기록을 받는 앱 내부 비공개 리시버(exported=false).
// 새 권한 없음: 위젯 버튼의 PendingIntent 브로드캐스트만 처리한다.
package dev.warage.paycal;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.time.LocalDate;

public final class WidgetActionReceiver extends BroadcastReceiver {

  @Override
  public void onReceive(Context context, Intent intent) {
    if (context == null || intent == null) return;
    String action = intent.getAction();
    boolean normal = PayWidget.ACTION_NORMAL.equals(action);
    boolean off = PayWidget.ACTION_OFF.equals(action);
    if (!normal && !off) return;
    Context app = context.getApplicationContext();
    if (app == null) app = context;
    SharedPreferences appPrefs = app.getSharedPreferences(PayStore.PREFS_APP, Context.MODE_PRIVATE);
    SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
    long now = System.currentTimeMillis();
    try {
      PayData data = PayStore.load(PayCalWidget.storage(appPrefs));
      long lastTap = SafePrefs.getLong(wPrefs.getAll(), PayWidget.KEY_LAST_TAP_MS, 0L);
      String wid = SafePrefs.getString(appPrefs.getAll(), PayWidget.KEY_ACTIVE_WORKPLACE, "");
      PayWidget.TapResult res = PayWidget.handleTap(data, LocalDate.now(),
          normal ? PayWidget.KIND_NORMAL : PayWidget.KIND_OFF, wid, now, lastTap);
      if (res.changed) {
        PayStore.save(PayCalWidget.storage(appPrefs), data);
        // 열려 있는 MainActivity가 있으면 이 표시를 보고 다시 읽는다(패키지 한정 내부 브로드캐스트로도 알린다).
        appPrefs.edit().putBoolean(PayWidget.KEY_WIDGET_DIRTY, true).apply();
      }
      if (!res.blocked) wPrefs.edit().putLong(PayWidget.KEY_LAST_TAP_MS, now).apply();
      wPrefs.edit()
          .putString(PayWidget.KEY_STATUS_TEXT, PayWidget.sanitizeStatus(res.message))
          .putLong(PayWidget.KEY_STATUS_AT, now)
          .apply();
      if (res.changed) {
        Intent changed = new Intent(PayWidget.ACTION_DATA_CHANGED);
        changed.setPackage(app.getPackageName());
        app.sendBroadcast(changed);
      }
    } catch (RuntimeException ignored) {
    }
    PayCalWidget.updateAll(app);
  }
}
