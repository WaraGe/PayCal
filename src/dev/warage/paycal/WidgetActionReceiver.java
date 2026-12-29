// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.5.0 → v0.5.3 — 홈 화면 위젯의 [정상]/[휴무] 원탭 기록과 그 직후 5초 되돌리기(Undo)를 받는
// 앱 내부 비공개 리시버(exported=false). 새 권한 없음: 위젯 버튼·상태 줄의 PendingIntent 브로드캐스트만 처리한다.
package dev.warage.paycal;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.Map;

public final class WidgetActionReceiver extends BroadcastReceiver {

  @Override
  public void onReceive(Context context, Intent intent) {
    if (context == null || intent == null) return;
    String action = intent.getAction();
    boolean normal = PayWidget.ACTION_NORMAL.equals(action);
    boolean off = PayWidget.ACTION_OFF.equals(action);
    boolean undo = PayWidget.ACTION_UNDO.equals(action);
    // v0.5.7: 5초 되돌리기 창이 닫히면 위젯이 스스로 다시 그려 안내를 내린다.
    boolean undoCheck = PayWidget.ACTION_UNDO_CHECK.equals(action);
    if (!normal && !off && !undo && !undoCheck) return;
    Context app = context.getApplicationContext();
    if (app == null) app = context;
    SharedPreferences appPrefs = app.getSharedPreferences(PayStore.PREFS_APP, Context.MODE_PRIVATE);
    SharedPreferences wPrefs = app.getSharedPreferences(PayWidget.PREFS_WIDGET, Context.MODE_PRIVATE);
    long now = System.currentTimeMillis();
    try {
      boolean didChange;
      if (undoCheck) {
        didChange = PayCalWidget.expireUndoIfDue(app);
      } else if (undo) {
        didChange = applyUndo(appPrefs, wPrefs, now);
      } else {
        didChange = recordTap(appPrefs, wPrefs, normal, now);
      }
      if (didChange && !undoCheck) {
        // 열려 있는 MainActivity가 있으면 dirty 표시를 보고 다시 읽는다(패키지 한정 내부 브로드캐스트로도 알린다).
        Intent changed = new Intent(PayWidget.ACTION_DATA_CHANGED);
        changed.setPackage(app.getPackageName());
        app.sendBroadcast(changed);
      }
    } catch (RuntimeException ignored) {
    }
    // v0.5.7: updateAll이 지금 Undo 상태를 읽어 창이 닫힐 재그리기 예약도 새로 잡는다.
    PayCalWidget.updateAll(app);
  }

  /**
   * v0.5.0/v0.5.3: [정상]/[휴무] 원탭 기록. 바뀐 경우에만 저장하고 dirty 표시를 남기며, 그 직후 5초 동안
   * 상태 줄을 눌러 되돌릴 수 있게 Undo 스냅샷·시각·날짜를 위젯 prefs에 남긴다.
   *
   * <p>v0.5.3 감사: 5초 중복 탭 방어 시각(KEY_LAST_TAP_MS)은 실제로 기록이 바뀐 탭에만 적는다 —
   * 거절·실패한 탭(이미 기록된 날·근무지 없음 등)이 그 뒤 5초 동안의 정상적인 다른 탭까지 막지 않게 한다.
   */
  private static boolean recordTap(SharedPreferences appPrefs, SharedPreferences wPrefs, boolean normal, long now) {
    Map<String, ?> wAll = wPrefs.getAll();
    PayData data = PayStore.load(PayCalWidget.storage(appPrefs));
    long lastTap = SafePrefs.getLong(wAll, PayWidget.KEY_LAST_TAP_MS, 0L);
    String wid = SafePrefs.getString(appPrefs.getAll(), PayWidget.KEY_ACTIVE_WORKPLACE, "");
    LocalDate today = LocalDate.now();
    PayWidget.TapResult res = PayWidget.handleTap(data, today,
        normal ? PayWidget.KIND_NORMAL : PayWidget.KIND_OFF, wid, now, lastTap);
    if (res.changed) {
      PayStore.save(PayCalWidget.storage(appPrefs), data);
      appPrefs.edit().putBoolean(PayWidget.KEY_WIDGET_DIRTY, true).apply();
      wPrefs.edit()
          .putLong(PayWidget.KEY_LAST_TAP_MS, now)
          .putString(PayWidget.KEY_UNDO, PayWidget.encodeUndo(res.undo))
          .putLong(PayWidget.KEY_UNDO_AT, now)
          .putString(PayWidget.KEY_UNDO_DATE, today.toString())
          .apply();
    }
    wPrefs.edit()
        .putString(PayWidget.KEY_STATUS_TEXT, PayWidget.sanitizeStatus(res.message))
        .putLong(PayWidget.KEY_STATUS_AT, now)
        .apply();
    return res.changed;
  }

  /**
   * v0.5.3: 상태 줄을 누르면 방금 탭한 기록을 5초 안에 되돌린다. 성공하면 데이터를 되돌려 저장하고,
   * 화면의 옛 사본이 지워진 기록을 다시 저장하지 않도록 대기 목록(KEY_PENDING_UNDO)에 그 스냅샷을 남기며,
   * 중복 탭 시계를 풀어 바로 다시 기록할 수 있게 한다(새 권한 없음). 실패(시간 지남·충돌·없음)해도
   * 쓰이지 못한 스냅샷을 지워 상태 줄에서 되돌리기 손잡이를 내린다.
   */
  private static boolean applyUndo(SharedPreferences appPrefs, SharedPreferences wPrefs, long now) {
    Map<String, ?> wAll = wPrefs.getAll();
    String undoPayload = SafePrefs.getString(wAll, PayWidget.KEY_UNDO, "");
    long undoAt = SafePrefs.getLong(wAll, PayWidget.KEY_UNDO_AT, 0L);
    String undoDate = SafePrefs.getString(wAll, PayWidget.KEY_UNDO_DATE, "");
    PayData data = PayStore.load(PayCalWidget.storage(appPrefs));
    LocalDate today = LocalDate.now();
    PayWidget.UndoResult res = PayWidget.handleUndo(data, today, undoPayload, undoAt, undoDate, now);
    SharedPreferences.Editor ed = wPrefs.edit()
        .putString(PayWidget.KEY_STATUS_TEXT, PayWidget.sanitizeStatus(res.message))
        .putLong(PayWidget.KEY_STATUS_AT, now)
        .putString(PayWidget.KEY_UNDO, "")
        .putLong(PayWidget.KEY_UNDO_AT, 0L)
        .putString(PayWidget.KEY_UNDO_DATE, "");
    if (res.undone) {
      PayStore.save(PayCalWidget.storage(appPrefs), data);
      appPrefs.edit().putBoolean(PayWidget.KEY_WIDGET_DIRTY, true).apply();
      ed.putLong(PayWidget.KEY_LAST_TAP_MS, 0L)
          .putString(PayWidget.KEY_PENDING_UNDO,
              PayWidget.appendPendingUndo(SafePrefs.getString(wAll, PayWidget.KEY_PENDING_UNDO, ""), undoPayload))
          .apply();
      return true;
    }
    ed.apply();
    return false;
  }
}
