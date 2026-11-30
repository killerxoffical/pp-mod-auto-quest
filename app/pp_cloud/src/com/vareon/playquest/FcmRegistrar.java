package com.vareon.playquest;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class FcmRegistrar {

    private static final String PREF_FCM = "pp_fcm_state_v1";
    private static final String KEY_TOKEN = "fcm_token";

    public static void initAsync(final Context ctx) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        try {
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx);
            }
            FirebaseMessaging fm = FirebaseMessaging.getInstance();
            fm.setAutoInitEnabled(true);
            String appTopic = appCtx.getPackageName().contains("cloud") ? "pp_cloud" : "pp_quest";
            fm.subscribeToTopic(appTopic);
            fm.subscribeToTopic("all_apps");

            fm.getToken().addOnCompleteListener(new TokenCompleteListener(appCtx));
        } catch (Throwable ignored) {
        }
    }

    public static void syncTokenAndTopicsAsync(final Context ctx, final String token) {
        if (ctx == null || TextUtils.isEmpty(token)) return;
        final Context appCtx = ctx.getApplicationContext();
        try {
            SharedPreferences sp = appCtx.getSharedPreferences(PREF_FCM, Context.MODE_PRIVATE);
            sp.edit().putString(KEY_TOKEN, token).apply();
        } catch (Throwable ignored) {
        }
        new Thread(new RegisterTokenWorker(appCtx, token)).start();
    }

    public static void onUidUpdated(final Context ctx) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        try {
            SharedPreferences sp = appCtx.getSharedPreferences(PREF_FCM, Context.MODE_PRIVATE);
            String saved = sp.getString(KEY_TOKEN, "");
            if (!TextUtils.isEmpty(saved)) {
                new Thread(new RegisterTokenWorker(appCtx, saved)).start();
            } else {
                initAsync(appCtx);
            }
        } catch (Throwable ignored) {
        }
    }

    private static class TokenCompleteListener implements OnCompleteListener<String> {
        private final Context appCtx;

        TokenCompleteListener(Context appCtx) {
            this.appCtx = appCtx;
        }

        @Override
        public void onComplete(Task<String> task) {
            try {
                if (task != null && task.isSuccessful()) {
                    String tok = task.getResult();
                    if (!TextUtils.isEmpty(tok)) {
                        syncTokenAndTopicsAsync(appCtx, tok);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static class RegisterTokenWorker implements Runnable {
        private final Context appCtx;
        private final String token;

        RegisterTokenWorker(Context appCtx, String token) {
            this.appCtx = appCtx;
            this.token = token;
        }

        @Override
        public void run() {
            HttpURLConnection conn = null;
            try {
                String renderBase = SecurityGuard.getRenderApi();
                if (TextUtils.isEmpty(renderBase)) return;

                String appName = appCtx.getPackageName().contains("cloud") ? "pp_cloud" : "pp_quest";
                String uid = PushHelper.getLoggedInUid(appCtx);
                if (TextUtils.isEmpty(uid)) {
                    try {
                        String su = new AccountStorage(appCtx).getUserUid();
                        if (!TextUtils.isEmpty(su)) {
                            uid = su.trim();
                            PushHelper.setLoggedInUid(appCtx, uid);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                String devId = SecurityGuard.getDeviceId(appCtx);

                JSONObject body = new JSONObject();
                body.put("fcm_token", token);
                body.put("app", appName);
                body.put("uid", uid != null ? uid : "");
                body.put("device_id", devId != null ? devId : "");

                URL u = new URL(renderBase + "/api/fcm/register");
                byte[] payloadBytes = body.toString().getBytes("UTF-8");
                int[] backoffs = { 2000, 5000, 0 };
                for (int attempt = 0; attempt < 3; attempt++) {
                    try {
                        conn = (HttpURLConnection) u.openConnection();
                        conn.setRequestMethod("POST");
                        conn.setRequestProperty("Content-Type", "application/json");
                        conn.setDoOutput(true);
                        conn.setConnectTimeout(25000);
                        conn.setReadTimeout(25000);

                        OutputStream os = conn.getOutputStream();
                        os.write(payloadBytes);
                        os.flush();
                        os.close();
                        int code = conn.getResponseCode();
                        if (code >= 200 && code < 300) {
                            break;
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        if (conn != null) {
                            try { conn.disconnect(); } catch (Throwable ignored) {}
                            conn = null;
                        }
                    }
                    if (backoffs[attempt] > 0) {
                        try { Thread.sleep(backoffs[attempt]); } catch (Throwable ignored) {}
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) {
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                }
            }
        }
    }
}
