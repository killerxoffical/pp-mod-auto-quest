package com.vareon.playquest;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class PushHelper {

    private static final String CHANNEL_ID = "pp_cloud_alerts_v1";
    private static final String CHANNEL_NAME = "PP CLOUD Notifications";
    private static final String QUEST_CHANNEL_ID = "pp_cloud_quest_alerts_v1";
    private static final String QUEST_CHANNEL_NAME = "Quest Box Reminders";
    private static final String PREF_NAME = "pp_cloud_push_v1";
    private static final String KEY_SEEN_IDS = "seen_ids";
    private static final String KEY_LAST_TS = "last_ts";
    private static final String KEY_USER_UID = "logged_in_uid";
    private static final String KEY_KNOWN_QUEST_KEYS = "known_quest_keys_v1";
    private static final String KEY_LAST_QUEST_REMINDER_MS = "last_quest_reminder_ms_v1";
    private static final String KEY_LAST_QUEST_POLL_MS = "last_quest_poll_ms_v1";
    private static final String KEY_INACTIVE_UNTIL_MS = "inactive_until_ms_v1";
    private static final long QUEST_ALARM_INTERVAL_MS = 3L * 60L * 60L * 1000L;
    private static final long QUEST_REMINDER_COOLDOWN_MS = 3L * 60L * 60L * 1000L - (2L * 60L * 1000L);
    private static final long QUEST_POLL_THROTTLE_MS = 3L * 60L * 60L * 1000L;
    private static final long INACTIVE_COOLDOWN_MS = 6L * 60L * 60L * 1000L;
    private static final int PUSH_JOB_ID = 7749;
    private static final int QUEST_ALARM_REQ_CODE = 8849;
    private static final int QUEST_NOTIF_ID = 88001;

    public static void setLoggedInUid(Context ctx, String uid) {
        if (ctx == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            sp.edit()
                    .putString(KEY_USER_UID, uid != null ? uid.trim() : "")
                    .remove(KEY_INACTIVE_UNTIL_MS)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    public static String getLoggedInUid(Context ctx) {
        if (ctx == null) return "";
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String u = sp.getString(KEY_USER_UID, "");
            return u != null ? u.trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void ensureChannels(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("PP CLOUD VIP alerts and announcements");
            ch.enableVibration(true);
            ch.enableLights(true);
            ch.setLightColor(0xFF10B981);
            nm.createNotificationChannel(ch);

            NotificationChannel qch = new NotificationChannel(
                    QUEST_CHANNEL_ID, QUEST_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            qch.setDescription("PP CLOUD Quest Box reminders");
            qch.enableVibration(true);
            qch.enableLights(true);
            qch.setLightColor(0xFF6366F1);
            nm.createNotificationChannel(qch);
        } catch (Throwable ignored) {
        }
    }

    public static void scheduleBackgroundPushJob(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < 21) return;
        try {
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            ComponentName comp = new ComponentName(ctx, PushPollJobService.class);
            JobInfo.Builder b = new JobInfo.Builder(PUSH_JOB_ID, comp)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true);
            if (Build.VERSION.SDK_INT >= 24) {
                b.setPeriodic(15L * 60L * 1000L, 5L * 60L * 1000L);
            } else {
                b.setPeriodic(15L * 60L * 1000L);
            }
            js.schedule(b.build());
        } catch (Throwable ignored) {
        }
    }

    public static void scheduleQuestAlarm(Context ctx) {
        if (ctx == null) return;
        try {
            String uid = getLoggedInUid(ctx);
            if (TextUtils.isEmpty(uid)) return;
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent intent = new Intent(ctx, QuestAlarmReceiver.class);
            intent.setAction("com.ppq.cloud.vip.ACTION_QUEST_ALARM");
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(ctx, QUEST_ALARM_REQ_CODE, intent, flags);
            long triggerAt = System.currentTimeMillis() + QUEST_ALARM_INTERVAL_MS;
            if (Build.VERSION.SDK_INT >= 23) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void cancelQuestAlarm(Context ctx) {
        if (ctx == null) return;
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent intent = new Intent(ctx, QuestAlarmReceiver.class);
            intent.setAction("com.ppq.cloud.vip.ACTION_QUEST_ALARM");
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(ctx, QUEST_ALARM_REQ_CODE, intent, flags);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void clearQuestAlertState(Context ctx) {
        if (ctx == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            sp.edit()
                    .remove(KEY_KNOWN_QUEST_KEYS)
                    .remove(KEY_LAST_QUEST_REMINDER_MS)
                    .remove(KEY_LAST_QUEST_POLL_MS)
                    .remove(KEY_INACTIVE_UNTIL_MS)
                    .apply();
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(QUEST_NOTIF_ID);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void pollQuestAlertsAsync(final Context ctx, final boolean forceServerCheck) {
        if (ctx == null) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                pollQuestAlertsSync(ctx, forceServerCheck);
            }
        }).start();
    }

    public static synchronized void pollQuestAlertsSync(Context ctx, boolean forceServerCheck) {
        if (ctx == null) return;
        try {
            String savedUid = getLoggedInUid(ctx);
            if (TextUtils.isEmpty(savedUid)) return;

            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            long inactiveUntil = sp.getLong(KEY_INACTIVE_UNTIL_MS, 0L);
            if (!forceServerCheck && inactiveUntil > now) {
                return;
            }
            long lastPoll = sp.getLong(KEY_LAST_QUEST_POLL_MS, 0L);
            if (!forceServerCheck && lastPoll > 0L && (now - lastPoll) < QUEST_POLL_THROTTLE_MS) {
                return;
            }

            String renderBase = SecurityGuard.getRenderApi();
            if (TextUtils.isEmpty(renderBase)) return;

            String devId = SecurityGuard.getDeviceId(ctx);
            String fullUrl = renderBase + "/api/cloud/quest_alerts?uid="
                    + java.net.URLEncoder.encode(savedUid, "UTF-8");
            if (!TextUtils.isEmpty(devId)) {
                fullUrl += "&deviceId=" + java.net.URLEncoder.encode(devId, "UTF-8");
            }
            if (forceServerCheck) {
                fullUrl += "&force=1";
            }

            URL url = new URL(fullUrl);
            HttpURLConnection conn = null;
            int code = -1;
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(18000);
                    conn.setReadTimeout(45000);
                    conn.setRequestProperty("Accept", "application/json");
                    code = conn.getResponseCode();
                    if (code != 502 && code != 503 && code != 504) {
                        break;
                    }
                } catch (java.net.SocketTimeoutException ste) {
                    if (attempt == 1) throw ste;
                } finally {
                    if (attempt == 0 && (code == 502 || code == 503 || code == 504 || code == -1)) {
                        if (conn != null) { try { conn.disconnect(); } catch (Throwable ignored) {} }
                        try { Thread.sleep(1800); } catch (Throwable ignored) {}
                    }
                }
            }
            if (code == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                sp.edit().putLong(KEY_LAST_QUEST_POLL_MS, now).apply();
                JSONObject root = new JSONObject(sb.toString());
                if (!root.optBoolean("ok", false)) {
                    conn.disconnect();
                    return;
                }
                boolean active = root.optBoolean("active", false);
                int count = root.optInt("count", 0);
                JSONArray alerts = root.optJSONArray("alerts");

                if (!active || count <= 0 || alerts == null || alerts.length() == 0) {
                    SharedPreferences.Editor ed = sp.edit()
                            .remove(KEY_KNOWN_QUEST_KEYS)
                            .remove(KEY_LAST_QUEST_REMINDER_MS);
                    if (!active) {
                        ed.putLong(KEY_INACTIVE_UNTIL_MS, now + INACTIVE_COOLDOWN_MS);
                    } else {
                        ed.remove(KEY_INACTIVE_UNTIL_MS);
                    }
                    ed.apply();
                    cancelQuestAlarm(ctx);
                    try {
                        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) nm.cancel(QUEST_NOTIF_ID);
                    } catch (Throwable ignored) {}
                    conn.disconnect();
                    return;
                }

                sp.edit().remove(KEY_INACTIVE_UNTIL_MS).apply();
                scheduleQuestAlarm(ctx);

                String prevKnown = sp.getString(KEY_KNOWN_QUEST_KEYS, "");
                if (prevKnown == null) prevKnown = "";
                long lastRemMs = sp.getLong(KEY_LAST_QUEST_REMINDER_MS, 0L);

                StringBuilder currKeysSb = new StringBuilder("|");
                boolean hasNewQuest = false;
                for (int i = 0; i < alerts.length(); i++) {
                    JSONObject item = alerts.optJSONObject(i);
                    if (item == null) continue;
                    String qCode = item.optString("code", "");
                    String qPromo = item.optString("promo_id", "");
                    String tokenKey = qCode + ":" + qPromo;
                    if (!TextUtils.isEmpty(qCode) || !TextUtils.isEmpty(qPromo)) {
                        currKeysSb.append(tokenKey).append("|");
                        if (!prevKnown.contains("|" + tokenKey + "|")) {
                            hasNewQuest = true;
                        }
                    }
                }
                String currKnown = currKeysSb.toString();
                boolean hourElapsed = (lastRemMs <= 0L) || ((now - lastRemMs) >= QUEST_REMINDER_COOLDOWN_MS);

                if (hasNewQuest) {
                    String title = root.optString("new_title", "");
                    String body = root.optString("new_body", "");
                    if (!TextUtils.isEmpty(title) && !TextUtils.isEmpty(body)) {
                        showQuestReminderNotificationSync(ctx, title, body, now);
                        sp.edit()
                                .putString(KEY_KNOWN_QUEST_KEYS, currKnown)
                                .putLong(KEY_LAST_QUEST_REMINDER_MS, now)
                                .apply();
                    }
                } else if (hourElapsed) {
                    String title = root.optString("reminder_title", "");
                    String body = root.optString("reminder_body", "");
                    if (!TextUtils.isEmpty(title) && !TextUtils.isEmpty(body)) {
                        showQuestReminderNotificationSync(ctx, title, body, now);
                        sp.edit()
                                .putString(KEY_KNOWN_QUEST_KEYS, currKnown)
                                .putLong(KEY_LAST_QUEST_REMINDER_MS, now)
                                .apply();
                    }
                } else {
                    if (!currKnown.equals(prevKnown)) {
                        sp.edit().putString(KEY_KNOWN_QUEST_KEYS, currKnown).apply();
                    }
                }
            } else if (code == 401 || code == 403 || code == 404 || code == 409) {
                sp.edit().putLong(KEY_INACTIVE_UNTIL_MS, now + INACTIVE_COOLDOWN_MS).apply();
                cancelQuestAlarm(ctx);
            }
            conn.disconnect();
        } catch (Throwable ignored) {
        }
    }

    private static void showQuestReminderNotificationSync(Context ctx, String title, String message, long whenMs) {
        try {
            if (ctx == null) return;
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        QUEST_CHANNEL_ID, QUEST_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("Immediate and hourly reminders for active Play Points Quest Boxes");
                ch.enableVibration(true);
                ch.enableLights(true);
                ch.setLightColor(0xFFF59E0B);
                nm.createNotificationChannel(ch);
            }

            Intent openIntent = new Intent(ctx, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(ctx, QUEST_NOTIF_ID, openIntent, piFlags);

            Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(ctx, QUEST_CHANNEL_ID)
                    : new Notification.Builder(ctx);

            builder.setSmallIcon(R.drawable.ic_notif_cloud)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setShowWhen(true)
                    .setWhen(whenMs > 0L ? whenMs : System.currentTimeMillis());

            if (Build.VERSION.SDK_INT >= 21) {
                builder.setColor(0xFFF59E0B);
                builder.setCategory(Notification.CATEGORY_REMINDER);
                builder.setVisibility(Notification.VISIBILITY_PUBLIC);
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                builder.setPriority(Notification.PRIORITY_HIGH);
                builder.setDefaults(Notification.DEFAULT_ALL);
            }

            Bitmap largeLogo = getRoundedLogoBitmap(ctx);
            if (largeLogo != null) {
                builder.setLargeIcon(largeLogo);
            }

            builder.setStyle(new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(message));

            nm.notify(QUEST_NOTIF_ID, builder.build());
        } catch (Throwable ignored) {
        }
    }

    public static synchronized boolean isAlreadySeen(Context ctx, String notifId) {
        if (ctx == null || TextUtils.isEmpty(notifId)) return false;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_SEEN_IDS, "");
            if (raw != null && raw.contains("|" + notifId + "|")) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static synchronized void markSeen(Context ctx, String notifId, long createdAt) {
        if (ctx == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit();
            if (!TextUtils.isEmpty(notifId)) {
                String raw = sp.getString(KEY_SEEN_IDS, "|");
                if (raw == null || raw.isEmpty()) raw = "|";
                if (!raw.contains("|" + notifId + "|")) {
                    raw = raw + notifId + "|";
                    if (raw.length() > 2400) {
                        int cut = raw.indexOf('|', raw.length() - 1600);
                        if (cut > 0) raw = raw.substring(cut);
                    }
                    ed.putString(KEY_SEEN_IDS, raw);
                }
            }
            if (createdAt > 0) {
                long prev = sp.getLong(KEY_LAST_TS, 0L);
                if (createdAt > prev) {
                    ed.putLong(KEY_LAST_TS, createdAt);
                }
            }
            ed.commit();
        } catch (Throwable ignored) {
        }
    }

    public static void pollEdgeNotificationsAsync(final Context ctx) {
        if (ctx == null) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                pollEdgeNotificationsSync(ctx);
            }
        }).start();
    }

    public static synchronized void pollEdgeNotificationsSync(Context ctx) {
        if (ctx == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            long lastTs = sp.getLong(KEY_LAST_TS, 0L);
            if (lastTs <= 0L) {
                lastTs = now - (2L * 60L * 1000L);
                sp.edit().putLong(KEY_LAST_TS, lastTs).commit();
            }

            String apiBase = SecurityGuard.getCloudWorkerApi();
            if (TextUtils.isEmpty(apiBase)) return;

            String savedUid = getLoggedInUid(ctx);
            String fullUrl = apiBase + "/api/push/latest?since=" + lastTs + "&limit=5&app=pp_cloud";
            if (!TextUtils.isEmpty(savedUid)) {
                try {
                    fullUrl += "&uid=" + java.net.URLEncoder.encode(savedUid, "UTF-8");
                } catch (Throwable ignored) {
                }
            }
            URL url = new URL(fullUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Accept", "application/json");

            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                JSONObject root = new JSONObject(sb.toString());
                long serverTime = root.optLong("serverTime", 0L);
                long maxTs = lastTs;
                JSONArray arr = root.optJSONArray("notifications");
                if (arr != null && arr.length() > 0) {
                    // Dispatch oldest -> newest
                    for (int i = arr.length() - 1; i >= 0; i--) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item == null) continue;
                        String id = item.optString("id", "");
                        String title = item.optString("title", "PP CLOUD");
                        String msg = item.optString("message", "");
                        String img = item.optString("imageUrl", "");
                        long ts = item.optLong("createdAt", now);
                        if (ts > maxTs) maxTs = ts;
                        if (TextUtils.isEmpty(msg)) continue;
                        if (!TextUtils.isEmpty(id) && id.startsWith("UPUSH-") && (now - ts) > (2L * 60L * 60L * 1000L)) {
                            markSeen(ctx, id, ts);
                            continue;
                        }
                        if (!TextUtils.isEmpty(id) && isAlreadySeen(ctx, id)) {
                            markSeen(ctx, id, ts);
                            continue;
                        }
                        showRichNotificationSync(ctx, title, msg, img, id, ts);
                    }
                }
                if (serverTime > maxTs) maxTs = serverTime;
                if (maxTs > lastTs) {
                    sp.edit().putLong(KEY_LAST_TS, maxTs).commit();
                }
            }
            conn.disconnect();
        } catch (Throwable ignored) {
        }
    }

    public static void showRichNotification(final Context ctx, final String title, final String message,
                                            final String imageUrl, final String notifId) {
        if (ctx == null) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                showRichNotificationSync(ctx, title, message, imageUrl, notifId, System.currentTimeMillis());
            }
        }).start();
    }

    private static synchronized void showRichNotificationSync(Context ctx, String title, String message,
                                                              String imageUrl, String notifId, long createdAt) {
        try {
            if (ctx == null) return;
            if (!TextUtils.isEmpty(notifId) && isAlreadySeen(ctx, notifId)) {
                return;
            }
            if (!TextUtils.isEmpty(notifId)) {
                markSeen(ctx, notifId, createdAt);
            }

            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("PP CLOUD VIP alerts and announcements");
                ch.enableVibration(true);
                ch.enableLights(true);
                ch.setLightColor(0xFF10B981);
                nm.createNotificationChannel(ch);
            }

            Intent openIntent = new Intent(ctx, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(ctx, (int) (System.currentTimeMillis() % 10000), openIntent, piFlags);

            Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(ctx, CHANNEL_ID)
                    : new Notification.Builder(ctx);

            String safeTitle = TextUtils.isEmpty(title) ? "PP CLOUD" : title;
            String safeMsg = message == null ? "" : message;

            builder.setSmallIcon(R.drawable.ic_notif_cloud)
                    .setContentTitle(safeTitle)
                    .setContentText(safeMsg)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setShowWhen(true)
                    .setWhen(createdAt > 0 ? createdAt : System.currentTimeMillis());

            if (Build.VERSION.SDK_INT >= 21) {
                builder.setColor(0xFF6366F1);
                builder.setCategory(Notification.CATEGORY_MESSAGE);
                builder.setVisibility(Notification.VISIBILITY_PUBLIC);
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                builder.setPriority(Notification.PRIORITY_HIGH);
                builder.setDefaults(Notification.DEFAULT_ALL);
            }

            Bitmap largeLogo = getRoundedLogoBitmap(ctx);
            if (largeLogo != null) {
                builder.setLargeIcon(largeLogo);
            }

            Bitmap bannerBmp = null;
            if (!TextUtils.isEmpty(imageUrl) && imageUrl.startsWith("http")) {
                bannerBmp = downloadBitmap(imageUrl);
            }

            if (bannerBmp != null) {
                Notification.BigPictureStyle bps = new Notification.BigPictureStyle()
                        .bigPicture(bannerBmp)
                        .setBigContentTitle(safeTitle)
                        .setSummaryText(safeMsg);
                builder.setStyle(bps);
            } else {
                builder.setStyle(new Notification.BigTextStyle()
                        .setBigContentTitle(safeTitle)
                        .bigText(safeMsg));
            }

            int idInt = !TextUtils.isEmpty(notifId)
                    ? Math.abs(notifId.hashCode()) % 90000 + 200
                    : ((int) (System.currentTimeMillis() % 90000) + 200);
            nm.notify(idInt, builder.build());
        } catch (Throwable ignored) {
        }
    }

    private static Bitmap getRoundedLogoBitmap(Context ctx) {
        try {
            Bitmap src = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.ic_launcher_user_round);
            if (src == null) {
                src = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.ic_launcher_user);
            }
            if (src == null) return null;
            int size = 128;
            Bitmap scaled = Bitmap.createScaledBitmap(src, size, size, true);
            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF rectF = new RectF(0, 0, size, size);
            canvas.drawRoundRect(rectF, 28f, 28f, paint);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            canvas.drawBitmap(scaled, new Rect(0, 0, size, size), rectF, paint);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap downloadBitmap(String imgUrl) {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(imgUrl);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setDoInput(true);
            conn.connect();
            if (conn.getResponseCode() == 200) {
                InputStream is = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(is);
                is.close();
                return bmp;
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }
}
