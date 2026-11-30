package com.vareon.playquest;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootPushReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) return;
        try {
            PushHelper.scheduleBackgroundPushJob(context);
            PushHelper.pollEdgeNotificationsAsync(context);
        } catch (Throwable ignored) {
        }
    }
}
