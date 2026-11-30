package com.vareon.playquest;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

public class QuestAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (context == null) return;
        final String action = intent != null ? intent.getAction() : "";
        final boolean isBootOrUpdate = Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);

        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String uid = PushHelper.getLoggedInUid(context);
                    if (isBootOrUpdate) {
                        PushHelper.scheduleBackgroundPushJob(context);
                    }
                    if (!TextUtils.isEmpty(uid)) {
                        PushHelper.scheduleQuestAlarm(context);
                        PushHelper.pollQuestAlertsSync(context, false);
                        PushHelper.pollEdgeNotificationsSync(context);
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (pending != null) {
                        try {
                            pending.finish();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        }).start();
    }
}
