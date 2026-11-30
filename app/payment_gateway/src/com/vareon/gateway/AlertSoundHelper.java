package com.vareon.gateway;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONObject;

import java.text.DecimalFormat;

/**
 * Custom Deposit Alert Sound & Rich Approval Notification Manager for PP Auto Gateway.
 * - Supports built-in crystal chimes (Cash Register / Double Bell), Phone Default Ringtone,
 *   or any Ringtone/Audio selected from Android's Ringtone Picker inside the app.
 * - Fires rich expandable notifications displaying User, Deposit Amount, Coins Added,
 *   Balance Before Approval, and Balance After Approval.
 */
public class AlertSoundHelper {

    public static final String APPROVED_CHANNEL_ID = "pp_gateway_approved_alerts_v3";
    private static final String APPROVED_CHANNEL_NAME = "Approved Deposit Alerts";

    public static void playAlertSound(final Context ctx, final GatewayStorage storage, final boolean ignoreToggle) {
        if (ctx == null || storage == null) return;
        if (!ignoreToggle && !storage.isAlertSoundEnabled()) return;

        new Thread(new SoundPlayWorker(ctx.getApplicationContext(), storage)).start();
    }

    private static class SoundPlayWorker implements Runnable {
        private final Context appCtx;
        private final GatewayStorage st;
        SoundPlayWorker(Context appCtx, GatewayStorage st) {
            this.appCtx = appCtx;
            this.st = st;
        }
        @Override
        public void run() {
            playAlertSoundSync(appCtx, st);
        }
    }

    private static void playAlertSoundSync(Context ctx, GatewayStorage storage) {
        String mode = storage.getAlertSoundMode();
        String uriStr = storage.getAlertSoundUri();

        if (GatewayStorage.SOUND_MODE_CUSTOM.equals(mode) && !TextUtils.isEmpty(uriStr)) {
            if (tryPlayUri(ctx, Uri.parse(uriStr))) {
                return;
            }
        }
        if (GatewayStorage.SOUND_MODE_SYSTEM.equals(mode)) {
            Uri defUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (defUri == null) defUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (defUri != null && tryPlayUri(ctx, defUri)) {
                return;
            }
        }
        if (GatewayStorage.SOUND_MODE_BELL.equals(mode)) {
            playSynthesizedChime(new double[] { 880.0, 1108.73, 1318.51, 1760.0 }, new int[] { 120, 120, 150, 360 });
            return;
        }
        // Default: Crisp 3-note POS Cash-Register Ding (C6 -> E6 -> G6)
        playSynthesizedChime(new double[] { 1046.50, 1318.51, 1567.98 }, new int[] { 110, 110, 380 });
    }

    private static boolean tryPlayUri(Context ctx, Uri uri) {
        try {
            Ringtone r = RingtoneManager.getRingtone(ctx, uri);
            if (r == null) return false;
            if (Build.VERSION.SDK_INT >= 21) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                r.setAudioAttributes(attrs);
            }
            r.play();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void playSynthesizedChime(double[] freqs, int[] durationsMs) {
        AudioTrack track = null;
        try {
            final int sampleRate = 44100;
            int totalSamples = 0;
            for (int d : durationsMs) {
                totalSamples += (sampleRate * d) / 1000;
            }
            short[] pcm = new short[totalSamples];
            int cursor = 0;
            for (int n = 0; n < freqs.length; n++) {
                int segSamples = (sampleRate * durationsMs[n]) / 1000;
                double freq = freqs[n];
                for (int i = 0; i < segSamples && (cursor + i) < totalSamples; i++) {
                    double t = (double) i / sampleRate;
                    double env = Math.min(1.0, i / (sampleRate * 0.012)) * Math.exp(-t * 6.5);
                    double wave = (0.78 * Math.sin(2.0 * Math.PI * freq * t))
                            + (0.22 * Math.sin(2.0 * Math.PI * (freq * 2.0) * t));
                    pcm[cursor + i] = (short) Math.max(-32767, Math.min(32767, wave * env * 24500.0));
                }
                cursor += segSamples;
            }

            int byteLen = pcm.length * 2;
            if (Build.VERSION.SDK_INT >= 21) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                AudioFormat fmt = new AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build();
                track = new AudioTrack(attrs, fmt, byteLen, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE);
            } else {
                track = new AudioTrack(
                        AudioManager.STREAM_NOTIFICATION, sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                        byteLen, AudioTrack.MODE_STATIC);
            }
            track.write(pcm, 0, pcm.length);
            track.play();
            Thread.sleep(950L);
        } catch (Throwable ignored) {
        } finally {
            if (track != null) {
                try { track.stop(); } catch (Throwable ignored) {}
                try { track.release(); } catch (Throwable ignored) {}
            }
        }
    }

    public static void handleIncomingAlert(Context ctx, GatewayStorage storage, JSONObject alertObj) {
        if (ctx == null || storage == null || alertObj == null) return;
        String trxId = alertObj.optString("trxId", "").trim().toUpperCase();
        String alertId = alertObj.optString("id", trxId).trim();
        long createdAt = alertObj.optLong("createdAt", System.currentTimeMillis());

        String dedupeKey = !TextUtils.isEmpty(trxId) ? trxId : alertId;
        if (TextUtils.isEmpty(dedupeKey)) return;

        if (storage.isAlertSeen(dedupeKey)) {
            storage.updateLastAlertTs(createdAt);
            return;
        }
        storage.markAlertSeen(dedupeKey, createdAt);
        storage.setLastApprovedAlertJson(alertObj.toString());

        showDepositApprovedNotification(ctx, alertObj);
        playAlertSound(ctx, storage, false);

        try {
            Intent notifyIntent = new Intent(SmsReceiver.ACTION_SMS_PROCESSED);
            notifyIntent.setPackage(ctx.getPackageName());
            notifyIntent.putExtra("trxId", trxId);
            notifyIntent.putExtra("status", "AUTO_APPROVED");
            ctx.sendBroadcast(notifyIntent);
        } catch (Throwable ignored) {}
    }

    public static void showDepositApprovedNotification(Context ctx, JSONObject alertObj) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        APPROVED_CHANNEL_ID, APPROVED_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("Instant alerts when user deposits are approved");
                ch.enableVibration(true);
                ch.enableLights(true);
                ch.setLightColor(0xFF10B981);
                // Silence system default channel sound so AlertSoundHelper custom/selected tone plays cleanly without overlap
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }

            String userName = alertObj.optString("userName", "User").trim();
            String userEmail = alertObj.optString("userEmail", "").trim();
            String uid = alertObj.optString("uid", "").trim();
            String method = alertObj.optString("method", "bKash").trim();
            String trxId = alertObj.optString("trxId", "").trim();
            int amount = alertObj.optInt("amount", 0);
            double coinsAdded = alertObj.optDouble("coinsAdded", 0.0);
            double balBefore = alertObj.optDouble("balanceBefore", 0.0);
            double balAfter = alertObj.optDouble("balanceAfter", 0.0);
            long createdAt = alertObj.optLong("createdAt", System.currentTimeMillis());

            String userDisplay = userName;
            if (!TextUtils.isEmpty(userEmail)) {
                userDisplay = (!TextUtils.isEmpty(userName) && !"User".equalsIgnoreCase(userName))
                        ? (userName + " (" + userEmail + ")")
                        : userEmail;
            } else if (!TextUtils.isEmpty(uid)) {
                userDisplay = userName + " • " + uid;
            }

            String coinsTxt = formatCoin(coinsAdded);
            String beforeTxt = formatCoin(balBefore);
            String afterTxt = formatCoin(balAfter);

            String title = "✅ ৳" + amount + " ডিপোজিট অ্যাপ্রুভ! (+" + coinsTxt + " Coins)";
            String shortSummary = userDisplay + " • আগে: " + beforeTxt + " ➔ এখন: " + afterTxt + " Coins";
            String bigBody =
                    "👤 ইউজার: " + userDisplay + "\n" +
                    "💵 ডিপোজিট: ৳" + amount + " (" + method + " • " + trxId + ") অ্যাপ্রুভ হয়েছে\n" +
                    "🪙 কয়েন যোগ: +" + coinsTxt + " PP Coins\n" +
                    "💰 আগে ব্যালেন্স ছিল: " + beforeTxt + " Coins ➔ নতুন ব্যালেন্স: " + afterTxt + " Coins";

            Intent openIntent = new Intent(ctx, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(ctx, (int) (System.currentTimeMillis() % 10000), openIntent, piFlags);

            Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(ctx, APPROVED_CHANNEL_ID)
                    : new Notification.Builder(ctx);

            b.setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(shortSummary)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setShowWhen(true)
                    .setWhen(createdAt > 0L ? createdAt : System.currentTimeMillis());

            if (Build.VERSION.SDK_INT >= 21) {
                b.setColor(0xFF059669);
                b.setVisibility(Notification.VISIBILITY_PUBLIC);
                b.setCategory(Notification.CATEGORY_STATUS);
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                b.setPriority(Notification.PRIORITY_HIGH);
                b.setDefaults(Notification.DEFAULT_VIBRATE | Notification.DEFAULT_LIGHTS);
            }
            b.setStyle(new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(bigBody));

            int notifId = !TextUtils.isEmpty(trxId)
                    ? (Math.abs(trxId.hashCode()) % 80000 + 2000)
                    : ((int) (System.currentTimeMillis() % 80000) + 2000);
            nm.notify(notifId, b.build());
        } catch (Throwable ignored) {}
    }

    public static String formatCoin(double val) {
        if (Math.abs(val - Math.round(val)) < 0.005) {
            return String.valueOf(Math.round(val));
        }
        return new DecimalFormat("0.##").format(val);
    }
}
