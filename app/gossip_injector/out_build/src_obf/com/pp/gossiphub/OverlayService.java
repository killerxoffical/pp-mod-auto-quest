package com.pp.gossiphub;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

public final class OverlayService extends Service {
    public static volatile boolean isRunning = false;

    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private FrameLayout rootContainer;
    private View bubbleView;
    private View bubbleDot;
    private View panelView;
    private View blockCardView;
    private TextView tvBlockTitle;
    private TextView tvBlockMsg;
    private volatile boolean isBlockedLockout = false;

    // Auto Play state (Gossip AI Auto Play / Auto-Drive / Auto-Fire / Auto-Tap)
    private boolean isAutoPlaying = false;

    // Custom Branded Floating Pill Toast (Replaces Android/GG-style System Toast)
    private WindowManager.LayoutParams lpToast;
    private LinearLayout toastPill;
    private TextView tvToastPill;
    private final Runnable hideToastTask = () -> {
        if (toastPill != null) toastPill.setVisibility(View.GONE);
    };

    // Top Screen Brand Promo Watermark ("PP LHP")
    private WindowManager.LayoutParams lpPromo;
    private LinearLayout topPromoView;

    // Animated Floating Bubble Cycle (10s Game Icon <-> 5s App Logo)
    private FrameLayout bubbleRing;
    private boolean showingAppPromoLogo = false;
    private final Runnable bubbleCycleTask = new Runnable() {
        @Override
        public void run() {
            if (!isRunning || bubbleView == null || bubbleView.getVisibility() != View.VISIBLE || bubbleHidden) return;
            boolean nextToApp = !showingAppPromoLogo;
            playGijimijiMorphAnimation(nextToApp);
            ui.postDelayed(this, nextToApp ? 5000L : 10000L);
        }
    };

    private LinearLayout mainControlsWrap;
    private LinearLayout infoGuideWrap;
    private LinearLayout infoGuideList;
    private TextView tvInfoGuideTitle;
    private TextView tvPromoUser;

    private TextView tvConnBadge;
    private TextView tvPanelSub;
    private ImageView ivGameBadge;
    private TextView tvStatus;
    private TextView lblTarget;
    private TextView tvValue;
    private TextView tvInfo;
    private Button btnAutoSync;
    private Button btnApply;
    private Button btnLock;
    private Button btnAutoPlay;
    private Button btnTarget;
    private Button btnSpeed;
    private LinearLayout ddMenuCard;
    private TextView tvDropdownCurrent;
    private TextView tvDropdownArrow;
    private boolean dropdownOpen = false;
    private final Button[] presetBtns = new Button[6];

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{40,1,-2,-33,-94,-102,97,73,53,4,-22,-42}, 79);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{52,-3,-62,-93,-122,126,13,4,10,-8,-53,-89,-107}, 115);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,60,21,-3,-55,-88,-117,106,71,44,27,-87,-63,-86,-105,112,75,49,8,30,-20,-33,-77,-119}, 213);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{3,127,94}, 48);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59,36}, 152);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-10,-47,48}, 194);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-8,-36}, 202);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-76,-108,-13,-46,49}, 133);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-70,-104,-9}, 137);
    private boolean freshTabInput = true;
    private int dynamicGameMaxLevel = 0;
    private int currentCurLevel = 1;
    private int speedPresetIdx = 1; // 0=Safe(720ms), 1=Fast(420ms), 2=Turbo(180ms)
    private boolean energyLocked = false;
    private boolean goldLocked = false;
    private boolean gemLocked = false;
    private boolean serveLocked = false;
    private boolean hasSync = false;
    private boolean isSyncing = false;
    private boolean daemonStarted = false;
    private int attachRetries = 0;
    private String pendingAfterSync = null;

    private boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{-76,-118,103,72,39,21,-24,-10,-54}, 198).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{23,-4,-33,-1,-126,96,77,38,9,-1,-124,-95,-127,115}, 116).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{59,31,-9,-38,-89,-112,96,68,57,28,-21,-33}, 88).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-85,-120,107,11,22,2,-5,-26,-95,-78,-105,115,91,117,57,-15,-39,-72,-123,86,70,38,27,-30,-43,-67}, 200).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-32,-48,-72,-112,-117,113,80,53,21,-1,-53}, 131).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-85,-120,107,11,41,26,-15,-43,-91,-83,-121,105,93,60,84,-6,-54,-82,-122,97,91,62,27,-1,-43,-67}, 200).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{72,62,24,-1,-43,-66}, 56).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{112,93,60,94,-1,-57,-93,-62,97,75,36}, 19).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{45,6,-5,-44,-81,-107,108,66,48,3,-17,-19}, 74).equalsIgnoreCase(activeGameId);
    }

    private boolean isScannerGame() {
        return !isGossipMode();
    }

    private int getGameMaxLevel() {
        if (dynamicGameMaxLevel >= 5 && dynamicGameMaxLevel <= 1000) return dynamicGameMaxLevel;
        if (isRocketHit()) return 250;
        if (isCcMode()) return 100;
        if (isCmtMode()) return 200;
        if (isPinJamMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{94,61,51,-25,-62,-71,-73,107,79,38}, 46), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-97,116,111,38,10}, 180)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{78,41,10,-29,-6,-83,-121}, 41))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{36,20,-30,-58,-88,-124,105,79,21,14,-23,-54,-93}, 82), com.pp.gossiphub.Guard.d(new byte[]{7,16,-19,-50,-75,-117,114,88,42,21,-7,-57}, 96));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{-37,-76,-119,106,81,39,30,-12,-58,-79,-99,99}, 188);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{78,41,10,-29,-6,-80,-118,118,77,37}, 41)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{37,0,-19,-6,-31,-87,-107,111,86,60}, 66))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{35,17,-31,-37,-73,-103,106,74,18,11,-22,-57,-84,-73,115,79,49,8,-26}, 85), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-58,-36,-79,-102,117,91,110,37,-27,-33}, 148)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{121,49,25,-8,-59,-11,-73,97,71,56,3,-22,-36}, 58)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{87,65,43,1,-28,-64,-18,-96,101,69,47,27,-88,-13,-65,-122,107,76,44}, 20)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-31,-71,-127,46,103,45,6}, 177)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{85,94,35,28,-25,-35,-20,-93,107,91,42,8,-12}, 18) : activeGameId))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{112,87,56,17,-52,-62,-70,-105}, 23)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-84,-117,100,77,24,22,-18,-61}, 203))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-63,-77,-121,125,85,59,20,-12,-16,-87,-116,97,78,21,25,-29,-64}, 183), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{29,-14,-47,-11,-120,118,91,60,19,-31,-102,-69,-101,101}, 126)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-10,-37,-66,-36,67,81,54,41,-20,-63,-94,-124,110,6,4,14,-28,-53,-80,-95,115,85,86,45,24,-18}, 149)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-122,36,68,49,20,-14,-64,-74,-102,118,64,39,113,29,-17,-59,-85,-114,118,85,62,24,-16,-58}, 173)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{51,0,-29,-125,-68,-126,100,7,34,6,-21}, 80)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-46,-69,-113,123,94,61,24,-11,-46,-91,-37,115,92,33,2,-7,-33,-90,-116,126,73,37,27}, 67) : ""))));
        }
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private Process coreProc;
    private Thread directWorkerThread;
    private BufferedWriter coreOut;
    private final Object pipeLock = new Object();
    private volatile String pendingAfterReconnect = null;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private boolean hasValidRecentLicense() {
        if (Guard.isAdminBuild()) return Guard.verify(this);
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-11,-34,-93,-100,103,93,36,10,-8,-53,-89,-107}, 146) : activeGameId.trim().toLowerCase(java.util.Locale.US);
        return Guard.isSignedGameLicensed(this, gid);
    }

    private void verifyLicensePeriodic() {
        if (Guard.isAdminBuild()) return;
        new Thread(() -> {
            boolean firstRun = true;
            while (isRunning) {
                try {
                    Thread.sleep(firstRun ? 2_000L : 12_000L);
                } catch (InterruptedException e) {
                    break;
                }
                firstRun = false;
                if (!isRunning) break;
                try {
                    if (!Guard.verify(OverlayService.this)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{7,22,-15,-60,-94,-122,122,84,108,42,-26,-52,-70,-109}, 84), com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-78,-63,105,113,74,56,27,-23,-45,-83,-127,55,64,48,6,-6,-44,-72,-109,110,90,36,3,-27,-118,-81,-119,110,74,32,0,-83}, 132));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{68,35,45,-3,-40,-65,-79,97,69,40}, 52), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-103,70,93,58,23,-4,-40}, 188), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{116,35,22,-9,-54,-83,-113,32,77,91,44,9,-14,-56,-68,-100}, 39), com.pp.gossiphub.Guard.d(new byte[]{-120,-101,115,84,39,22,-78,-35,-65,-120,46,68,34,75,-2,-58,-24,-73,86,5,8,43,-46,-127,-90,-74,-116,110,72,117}, 216));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{63,-43,-5,-111,-88,94,121}, 113).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{19,18,-13,-64,-69,-125,120,11,101,73,-55,-60,-91,-128,119,80,98,35,-20,-16,-35,-74,-103,127}, 82),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{58,-10,-40,-69,-111,119,18,62,2,-81,-35,-88,-97,120,67,38,6,-89,-44,-96,-110,108,73,36,4,95,-4,-60,-4,-70,126,84,49,25,-72}, 120) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-123,110,71,30,9,27}, 197), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-91,-120,117}, 206), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-101,114,72,50,58,13,-62,-35,-81}, 196), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{59,11,-17,-35,-81,-109,118,86,8,18,-12,-51,-96}, 95), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{78,45,25,-27,-35,-81}, 47), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-30,-39,-106,-115,127,86,44,22,-26,-58}, 139), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{105,2,43,-49,-12}, 36).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{48,-25,-45,-74,-70,-116,61,113,58,19,-9,-52,-78,-104,116,90,48,23}, 99), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{72,76,63,27,-19,-35,-9,-92,112,69,38,27,-29,-43,-85,-50,37}, 29) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{16,80,-30,-49,-93,-120,106,94,38,26,-2,-122,-92,-108,115,2,52,16,27,-1,-55,-71,-37,115,74,120,5,-13,-60,-95,-102,96,84,52,65,-82,-3,-96,-114,107,90,45,71,-23,-43,-95,-115,34,113,16,127,50,-43,-20,-5,-114,118,24,34,6,-15,-43,-89,-105,63}, 81));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{108,86,61,24,-14,-56,-65,-39,93,79,38,28,-26,-42,-74,-47,63,15,28,8,-6,-60,-95,-116,108}, 32),
                                    com.pp.gossiphub.Guard.d(new byte[]{19,18,-13,-54,-67,-98,44,77,37,27,-88}, 82) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-117,-67,-120,123,7,52,0,-14,-52,-87,-124,100,63,81,47,92,-2,-62,-87,-111,101,83,49,90}, 171));
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
            }
        }).start();
    }

    private void enforceOverlayLockout(final String title, final String msg) {
        ui.post(() -> {
            if (!isRunning) return;
            isBlockedLockout = true;
            isAutoPlaying = false;
            daemonStarted = false;
            ui.removeCallbacks(bubbleCycleTask);
            ui.removeCallbacks(fadeHiddenHintTask);
            stopCoreDaemon();
            if (bubbleView != null) bubbleView.setVisibility(View.GONE);
            if (panelView != null) panelView.setVisibility(View.GONE);
            if (blockCardView != null) {
                if (tvBlockTitle != null) {
                    tvBlockTitle.setText(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, title));
                }
                if (tvBlockMsg != null) tvBlockMsg.setText(msg);
                blockCardView.setVisibility(View.VISIBLE);
            }
            try { wm.updateViewLayout(rootContainer, lp); } catch (Throwable ignored) {}
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{24,97}, 34) + msg));
        });
    }

    public void onCreate() {
        super.onCreate();
        syncGameConfig(null);
        startForegroundSafe();
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return;
        }
        isRunning = true;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm == null) {
            stopSelf();
            return;
        }
        try {
            buildTopPromoWatermark();
            buildOverlayUi();
            buildCustomToastPill();
        } catch (Throwable t) {
            stopSelf();
            return;
        }
        verifyLicensePeriodic();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-15,-107,-81,-81}, 162).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{126,89,58,19,-54,-35,-73}, 25))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{112,87,56,17,-52,-37,-75}, 23))) {
            startForegroundSafe();
            if (panelView != null && (!activeGameId.equals(prevId) || !activeGamePkg.equals(prevPkg))) {
                hasSync = false;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                attachRetries = 0;
                showInfoGuidePage(false);
                applyGameUiMode();
                restartBubbleLogoCycle();
                if (daemonStarted) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-10,-127,-73,69,96,13,26,2}, 165) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{125,-41,-31,-128,-78,81,121}, 119));
                }
            }
        }
        if (!daemonStarted) {
            daemonStarted = true;
            startCoreDaemon();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        ui.removeCallbacks(bubbleCycleTask);
        ui.removeCallbacks(fadeHiddenHintTask);
        ui.removeCallbacks(hideToastTask);
        stopCoreDaemon();
        try { if (wm != null && topPromoView != null) wm.removeView(topPromoView); } catch (Throwable ignored) {}
        try { if (wm != null && rootContainer != null) wm.removeView(rootContainer); } catch (Throwable ignored) {}
        try { if (wm != null && toastPill != null) wm.removeView(toastPill); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void startForegroundSafe() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null) {
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{-54,-92,-76,99,71,34}, 173), com.pp.gossiphub.Guard.d(new byte[]{8,39,-74,-7,-100,-93,50,98,53,29,-8,-60,-81,-114}, 88), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{20,-6,-18,-71,-127,100}, 115))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{1,32,-81,-30,-123,-68}, 81))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-11,22,-109,-112,113,34,-22,-49,-87,-107}, 213))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{57,-40,-121,-118,-83,84}, 105))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-23,10,-121,-124,101,54,-26,-61,-91,-103}, 201))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            }
        } catch (Throwable ignored) {}
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable bg(int fill, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
        d.setCornerRadius(dp(boxR));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable gradBg(int c1, int c2, int radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] { c1, c2 });
        int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
        d.setCornerRadius(dp(boxR));
        return d;
    }

    private void clipRounded(View v, final int radiusDp) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(boxR));
            }
        });
    }

    private int overlayWindowType() {
        return (Build.VERSION.SDK_INT >= 26)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
    }

    private void buildTopPromoWatermark() {
        lpPromo = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
        );
        lpPromo.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lpPromo.y = dp(6);

        topPromoView = new LinearLayout(this);
        topPromoView.setOrientation(LinearLayout.HORIZONTAL);
        topPromoView.setGravity(Gravity.CENTER_VERTICAL);
        topPromoView.setPadding(dp(4), dp(2), dp(4), dp(2));
        topPromoView.setBackground(null);
        topPromoView.setElevation(0f);

        ImageView pLogo = new ImageView(this);
        pLogo.setImageResource(R.drawable.app_icon);
        pLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(14), dp(14));
        plp.setMarginEnd(dp(5));
        pLogo.setLayoutParams(plp);
        clipRounded(pLogo, 3);

        TextView tvPromo = new TextView(this);
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-1,-18,-95,68,123,106}, 144) + getOverlayVerTag());
        tvPromo.setTextColor(0xFFFFFFFF);
        tvPromo.setTextSize(11.5f);
        tvPromo.setTypeface(Typeface.DEFAULT_BOLD);
        tvPromo.setLetterSpacing(0.08f);
        tvPromo.setShadowLayer(4.5f, 0f, 1.5f, 0xE6000000);

        topPromoView.addView(pLogo);
        topPromoView.addView(tvPromo);
        try { wm.addView(topPromoView, lpPromo); } catch (Throwable ignored) {}
    }

    private void buildCustomToastPill() {
        lpToast = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
        );
        lpToast.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lpToast.y = dp(48);

        toastPill = new LinearLayout(this);
        toastPill.setOrientation(LinearLayout.HORIZONTAL);
        toastPill.setGravity(Gravity.CENTER_VERTICAL);
        toastPill.setPadding(dp(12), dp(9), dp(14), dp(9));
        toastPill.setBackground(bg(0xFF0F172A, 6, 0xFF6366F1, 1));
        toastPill.setElevation(dp(10));
        toastPill.setVisibility(View.GONE);

        ImageView tImg = new ImageView(this);
        tImg.setImageResource(R.drawable.app_icon);
        tImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams tiLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        tiLp.setMarginEnd(dp(9));
        tImg.setLayoutParams(tiLp);
        clipRounded(tImg, 3);

        tvToastPill = new TextView(this);
        tvToastPill.setTextColor(0xFFFFFFFF);
        tvToastPill.setTextSize(12.5f);
        tvToastPill.setTypeface(Typeface.DEFAULT_BOLD);
        tvToastPill.setMaxWidth(dp(300));
        tvToastPill.setMaxLines(3);

        toastPill.addView(tImg);
        toastPill.addView(tvToastPill);
        try { wm.addView(toastPill, lpToast); } catch (Throwable ignored) {}
    }

    private void showCustomPillToast(final CharSequence msg) {
        ui.post(() -> {
            if (toastPill == null || tvToastPill == null) return;
            tvToastPill.setText(msg);
            toastPill.setVisibility(View.VISIBLE);
            try { wm.updateViewLayout(toastPill, lpToast); } catch (Throwable ignored) {}
            ui.removeCallbacks(hideToastTask);
            ui.postDelayed(hideToastTask, 4500L);
        });
    }

    private void buildOverlayUi() {
        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(16);
        lp.y = dp(76);

        rootContainer = new FrameLayout(this);

        // 1. Floating Draggable PP MOD Logo Bubble with Live Status Dot
        FrameLayout bWrap = new FrameLayout(this);
        bWrap.setLayoutParams(new FrameLayout.LayoutParams(dp(50), dp(50)));

        FrameLayout ring = new FrameLayout(this);
        ring.setLayoutParams(new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.CENTER));
        ring.setPadding(dp(2), dp(2), dp(2), dp(2));
        ring.setBackground(bg(0xFFFFFFFF, 14, 0xFF4F46E5, 2));
        ring.setElevation(dp(6));
        bubbleRing = ring;

        ImageView bImg = new ImageView(this);
        bImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bImg.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        clipRounded(bImg, 3);
        bImgView = bImg;
        applyOverlayGameLogo(bImgView);
        ring.addView(bImg);

        View dot = new View(this);
        dot.setLayoutParams(new FrameLayout.LayoutParams(dp(11), dp(11), Gravity.BOTTOM | Gravity.END));
        dot.setBackground(bg(0xFFF59E0B, 6, 0xFFFFFFFF, 2));
        dot.setElevation(dp(7));
        bubbleDot = dot;

        bWrap.addView(ring);
        bWrap.addView(dot);
        attachDragTouch(bWrap, () -> {
            if (bubbleHidden) {
                long now = System.currentTimeMillis();
                if (now - lastStealthTapMs > 2500L) {
                    stealthTapCount = 0;
                }
                lastStealthTapMs = now;
                stealthTapCount++;
                if (stealthTapCount >= 4) {
                    stealthTapCount = 0;
                    bubbleHidden = false;
                    ui.removeCallbacks(fadeHiddenHintTask);
                    bWrap.setAlpha(1.0f);
                    toggleExpanded(true);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{8,22,-8,-48,-72,-45,64,84,35,27,-31,-33,-87,-113,43}, 88)));
                }
            } else {
                toggleExpanded(true);
            }
        });
        bubbleView = bWrap;

        // 2. Expanded Compact Scrollable Panel
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(9), dp(7), dp(9), dp(7));
        panel.setBackground(bg(0xFAFFFFFF, 3, 0xFFCBD5E1, 1));
        panel.setElevation(dp(8));
        panel.setLayoutParams(new FrameLayout.LayoutParams(dp(276), LinearLayout.LayoutParams.WRAP_CONTENT));

        // Header Bar: Dual Logo + PP LHP V2.x + Game + READY + Refresh & Minimize (No Close inside panel)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(2), dp(1), dp(2), dp(6));

        FrameLayout dualLogo = new FrameLayout(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(34), dp(26));
        dlp.setMarginEnd(dp(5));
        dualLogo.setLayoutParams(dlp);

        ImageView ivPp = new ImageView(this);
        ivPp.setImageResource(R.drawable.app_icon);
        ivPp.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivPp.setLayoutParams(new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.START | Gravity.CENTER_VERTICAL));
        clipRounded(ivPp, 3);
        dualLogo.addView(ivPp);

        FrameLayout gameBadge = new FrameLayout(this);
        gameBadge.setLayoutParams(new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.END | Gravity.BOTTOM));
        gameBadge.setPadding(dp(1), dp(1), dp(1), dp(1));
        gameBadge.setBackground(bg(0xFFFFFFFF, 2, 0xFFCBD5E1, 1));
        ivGameBadge = new ImageView(this);
        ivGameBadge.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivGameBadge.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        clipRounded(ivGameBadge, 2);
        gameBadge.addView(ivGameBadge);
        dualLogo.addView(gameBadge);

        LinearLayout nameCol = new LinearLayout(this);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout hTitRow = new LinearLayout(this);
        hTitRow.setOrientation(LinearLayout.HORIZONTAL);
        hTitRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-75,36,111,10,49}, 198));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(11.5f);
        title.setSingleLine(true);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        TextView titleVer = new TextView(this);
        titleVer.setText(" " + getOverlayVerTag());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(9f);
        titleVer.setSingleLine(true);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        hTitRow.addView(title);
        hTitRow.addView(titleVer);

        tvPanelSub = new TextView(this);
        tvPanelSub.setText(activeGameTitle);
        tvPanelSub.setTextColor(0xFF64748B);
        tvPanelSub.setTextSize(9f);
        tvPanelSub.setSingleLine(true);
        tvPanelSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvPanelSub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        nameCol.addView(hTitRow);
        nameCol.addView(tvPanelSub);

        tvConnBadge = new TextView(this);
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-50,-27,-107,-71,55,22,121}, 157), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{18,38,-59,-15,-116,-90}, 83)));
        View btnHeaderMin = vectorHeaderBtn(VectorIcons.ICON_MINIMIZE, 0xFFEEF2FF, 0xFFC7D2FE, 0xFF4F46E5, v -> minimizeWithStealthCheck());

        header.addView(dualLogo);
        header.addView(nameCol);
        header.addView(tvConnBadge);
        header.addView(spaceW(5));
        header.addView(btnRefresh);
        header.addView(spaceW(4));
        header.addView(btnHeaderMin);
        attachDragTouch(header, null);
        panel.addView(header);

        mainControlsWrap = new LinearLayout(this);
        mainControlsWrap.setOrientation(LinearLayout.VERTICAL);

        int compactScrollH = Math.min(dp(286),
                Math.max(dp(190), (int) (getResources().getDisplayMetrics().heightPixels * 0.48f)));
        ScrollView mainScroll = new ScrollView(this);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, compactScrollH));
        mainScroll.setVerticalScrollBarEnabled(true);
        mainScroll.setScrollbarFadingEnabled(false);

        LinearLayout mainScrollBody = new LinearLayout(this);
        mainScrollBody.setOrientation(LinearLayout.VERTICAL);
        mainScrollBody.setPadding(0, 0, dp(2), dp(4));
        mainScroll.addView(mainScrollBody);
        mainControlsWrap.addView(mainScroll);

        // Status Card
        tvStatus = new TextView(this);
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-66,-98,97,75,46,24,-30,-60,-82,-56,115,73,101}, 178) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{107,74,-83}, 69));
        tvStatus.setTextColor(0xFF334155);
        tvStatus.setTextSize(9.5f);
        tvStatus.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvStatus.setPadding(dp(8), dp(4), dp(8), dp(4));
        tvStatus.setBackground(bg(0xFFF1F5F9, 7, 0xFFE2E8F0, 1));
        mainScrollBody.addView(tvStatus);
        mainScrollBody.addView(spaceH(4));

        // Top Horizontal Control Row: Resource Dropdown Selector (Left) + Sync All (Right)
        LinearLayout topCtrlRow = new LinearLayout(this);
        topCtrlRow.setOrientation(LinearLayout.HORIZONTAL);
        topCtrlRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout ddTrigger = new LinearLayout(this);
        ddTrigger.setOrientation(LinearLayout.HORIZONTAL);
        ddTrigger.setGravity(Gravity.CENTER_VERTICAL);
        ddTrigger.setPadding(dp(9), 0, dp(8), 0);
        ddTrigger.setBackground(bg(0xFFFFFFFF, 8, 0xFFCBD5E1, 1));
        ddTrigger.setLayoutParams(new LinearLayout.LayoutParams(0, dp(30), 1.18f));
        ddTrigger.setOnClickListener(v -> toggleResourceDropdown());

        tvDropdownCurrent = new TextView(this);
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-113,123,79,62}, 172)));
        tvDropdownCurrent.setTextColor(0xFF0F172A);
        tvDropdownCurrent.setTextSize(10.5f);
        tvDropdownCurrent.setSingleLine(true);
        tvDropdownCurrent.setTypeface(Typeface.DEFAULT_BOLD);
        tvDropdownCurrent.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        tvDropdownArrow = new TextView(this);
        tvDropdownArrow.setText("▼");
        tvDropdownArrow.setTextColor(0xFF4F46E5);
        tvDropdownArrow.setTextSize(9f);
        tvDropdownArrow.setTypeface(Typeface.DEFAULT_BOLD);

        ddTrigger.addView(tvDropdownCurrent);
        ddTrigger.addView(tvDropdownArrow);

        btnAutoSync = new Button(this);
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{34,-23,-63,-83,-51,77,71,38}, 113)));
        btnAutoSync.setTextColor(Color.WHITE);
        btnAutoSync.setTextSize(10.5f);
        btnAutoSync.setSingleLine(true);
        btnAutoSync.setAllCaps(false);
        btnAutoSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnAutoSync.setPadding(dp(8), 0, dp(8), 0);
        btnAutoSync.setMinWidth(0);
        btnAutoSync.setMinimumWidth(0);
        btnAutoSync.setMinHeight(0);
        btnAutoSync.setMinimumHeight(dp(30));
        btnAutoSync.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
        btnAutoSync.setElevation(dp(2));
        LinearLayout.LayoutParams syncLp = new LinearLayout.LayoutParams(0, dp(30), 0.82f);
        syncLp.leftMargin = dp(5);
        btnAutoSync.setLayoutParams(syncLp);
        btnAutoSync.setOnClickListener(v -> triggerAutoSync(null));

        topCtrlRow.addView(ddTrigger);
        topCtrlRow.addView(btnAutoSync);
        mainScrollBody.addView(topCtrlRow);

        // Expandable Dropdown List Card (Opens cleanly when user taps Resource Dropdown)
        ddMenuCard = new LinearLayout(this);
        ddMenuCard.setOrientation(LinearLayout.VERTICAL);
        ddMenuCard.setPadding(dp(4), dp(4), dp(4), dp(4));
        ddMenuCard.setBackground(bg(0xFFFFFFFF, 8, 0xFF4F46E5, 1));
        ddMenuCard.setElevation(dp(4));
        LinearLayout.LayoutParams ddLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ddLp.topMargin = dp(4);
        ddMenuCard.setLayoutParams(ddLp);
        ddMenuCard.setVisibility(View.GONE);
        mainScrollBody.addView(ddMenuCard);
        mainScrollBody.addView(spaceH(4));

        // Target Value Box
        LinearLayout valRow = new LinearLayout(this);
        valRow.setOrientation(LinearLayout.HORIZONTAL);
        valRow.setGravity(Gravity.CENTER_VERTICAL);
        valRow.setPadding(dp(8), dp(3), dp(8), dp(3));
        valRow.setBackground(bg(0xFFFFFFFF, 8, 0xFFCBD5E1, 1));

        lblTarget = new TextView(this);
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{20,62,-54,-4,-118,-75}, 81));
        lblTarget.setTextColor(0xFF64748B);
        lblTarget.setTextSize(9.5f);
        lblTarget.setTypeface(Typeface.DEFAULT_BOLD);
        lblTarget.setLetterSpacing(0.06f);

        tvValue = new TextView(this);
        tvValue.setText(inputDigits);
        tvValue.setTextColor(0xFF0F172A);
        tvValue.setTextSize(16f);
        tvValue.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        tvValue.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        valRow.addView(lblTarget);
        valRow.addView(tvValue);
        mainScrollBody.addView(valRow);
        mainScrollBody.addView(spaceH(4));

        // Presets
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{118,86,-75}, 71), com.pp.gossiphub.Guard.d(new byte[]{116,80,79}, 65), com.pp.gossiphub.Guard.d(new byte[]{107,72,-87}, 82), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-99,-4}, 111), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117}, 94), com.pp.gossiphub.Guard.d(new byte[]{21,115,82,-79,-112}, 36) };
        for (int idx = 0; idx < presets.length; idx++) {
            final String pVal = presets[idx];
            if (idx > 0) presetRow.addView(spaceW(3));
            Button pb = chipBtn(pVal, v -> setDigits(v instanceof Button ? ((Button) v).getText().toString() : pVal));
            presetBtns[idx] = pb;
            presetRow.addView(pb);
        }
        mainScrollBody.addView(presetRow);
        mainScrollBody.addView(spaceH(4));

        // Tactile Numpad
        LinearLayout pad1 = new LinearLayout(this);
        pad1.setOrientation(LinearLayout.HORIZONTAL);
        for (int n = 1; n <= 5; n++) {
            final String s = String.valueOf(n);
            pad1.addView(padBtn(s, false, v -> appendDigit(s)));
            pad1.addView(spaceW(3));
        }
        pad1.addView(padBtn("⌫", true, v -> backspaceDigit()));
        mainScrollBody.addView(pad1);
        mainScrollBody.addView(spaceH(3));

        LinearLayout pad2 = new LinearLayout(this);
        pad2.setOrientation(LinearLayout.HORIZONTAL);
        for (int n = 6; n <= 9; n++) {
            final String s = String.valueOf(n);
            pad2.addView(padBtn(s, false, v -> appendDigit(s)));
            pad2.addView(spaceW(3));
        }
        pad2.addView(padBtn("0", false, v -> appendDigit("0")));
        pad2.addView(spaceW(3));
        pad2.addView(padBtn("C", true, v -> setDigits("0")));
        mainScrollBody.addView(pad2);
        mainScrollBody.addView(spaceH(5));

        // Vertical Function Buttons: Apply -> Lock -> AI Auto Play -> Speed
        btnApply = new Button(this);
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{113,63,30,-31,-43,-21,-81,103,77,53,1,-4}, 48)));
        btnApply.setTextColor(Color.WHITE);
        btnApply.setTextSize(11f);
        btnApply.setAllCaps(false);
        btnApply.setTypeface(Typeface.DEFAULT_BOLD);
        btnApply.setPadding(dp(8), 0, dp(8), 0);
        btnApply.setMinWidth(0);
        btnApply.setMinimumWidth(0);
        btnApply.setMinHeight(0);
        btnApply.setMinimumHeight(dp(34));
        btnApply.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
        btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFEA580C, 8));
        btnApply.setElevation(dp(2));
        btnApply.setOnClickListener(v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,60,-50,-14,-102}, 90).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-30,-88,-102,110,70,105,5,-14,-43,-79,-60,97,71,97,1,11,-66,-47,-71,-102,105,77,120,70,-73}, 174)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{62,-12,-51,-67,-123,54,84,116,5,-13,-35,-71,-117,46,97,41,29,-17,-59,-24,-49,55,5,105,67}, 123) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{2,15,-11,-116,-121,-100,39,8}, 79) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{28,50,20,-71}, 60) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{90,67,122}, 22) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{26,61,23,-14,-59,-69,-45,103,18,52,8,-26,-35,-71,-52,-23,-86,-21,72,-43,-57,-85,-125,102,24,97,44,9,-80,-99,-19,-37,55,25}, 58) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-111,-65,-127,98,84,108,12,-27,-52,-69,-57,115,85,100,23,-19,-127,-116,-87,-48}, 177) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{12,59,-55,-29,-105,-65,79,125,27,10}, 95) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{49,-60,-14,-23,-101}, 98).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-49,-57,-68,-126,116,5,117,67,-81,-127,-7,-26,-57,36,5,98,67}, 138)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{92,86,35,19,-25,-108,-128,-105,99,70,42,78,-50,-61,-94,-124,41,94,38,10,-16,-63,-29,-54,48,0,18,126,68,-91,-126,-29,-64,33,14,127}, 25));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-99,98,68,38,0,-22,-116,-104,-113,123,94,34,70,-93,-124,-127,-115,96,82,91,126,62,-13,-46,-76,-118,54,25,120}, 180));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-121,-74,64,103,21,48,-52,-30,-125,-72,94,85}, 212) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{105,8,33}, 46).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{1,45,-57,-13,-121,-122}, 68).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-121,-102,-77}, 192).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,-119,-104,118,29,42,26,-10,-52,-67,-41,62}, 193) + qv + com.pp.gossiphub.Guard.d(new byte[]{-97,-11,-107,99,66,61,25,-22,-54,-19,14,-117,-120,105,60,-18,-42,-1,-60,63,31,97,84,79,-82,-99,-75,-120,58,74,57,17,-13,-58,-96,-45,115,95,36,6,-93,-49,-83,-123}, 182));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{43,-46,-30,-87}, 120) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{26,-76,-40}, 102) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{25,49,-59,-9,-99}, 85).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{108,2,35,-40,-2,-106,-87,75,106,57}, 46) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{37,-48,-26,-123,-73}, 118).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-57,-14,-6,-101,-89,89,71}, 129) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{91,118,25,-41,-26,-112,-73,69}, 39));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-9,-126,-86,75,119,9,23}, 177) + sv + com.pp.gossiphub.Guard.d(new byte[]{90,116,24,-48,-25,-109,-74,-70}, 38));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-32,-105,-95,70,120,4,28}, 166) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-32,-117,-90}, 156) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-123,-102,-92,88,64}, 130) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{9,-91,-49}, 117) + activeKind;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
            }
        });
        btnLock.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
        mainScrollBody.addView(btnLock);
        mainScrollBody.addView(spaceH(5));

        btnAutoPlay = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> toggleAutoPlay());
        btnAutoPlay.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
        mainScrollBody.addView(btnAutoPlay);
        mainScrollBody.addView(spaceH(5));

        btnSpeed = actionBtn("", 0xFFF0FDF4, 0xFF047857, 0xFFBBF7D0, v -> cycleAutoSpeed());
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{100,38,16,-15,-41,-24,-47,86,78,61,25}, 55)));
        btnSpeed.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));
        mainScrollBody.addView(btnSpeed);

        tvInfo = new TextView(this);
        tvInfo.setTextColor(0xFF059669);
        tvInfo.setTextSize(9.5f);
        tvInfo.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvInfo.setGravity(Gravity.CENTER);
        tvInfo.setPadding(dp(4), dp(4), dp(4), dp(2));
        tvInfo.setVisibility(View.GONE);
        mainScrollBody.addView(tvInfo);

        // Clean hairline separator so scroll area ends strictly above TG & i footer bar
        View scrollSep = new View(this);
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        sepLp.topMargin = dp(4);
        sepLp.bottomMargin = dp(4);
        scrollSep.setLayoutParams(sepLp);
        scrollSep.setBackgroundColor(0xFFE2E8F0);
        mainControlsWrap.addView(scrollSep);

        // Fixed Bottom Bar: Real Telegram Logo + Owner Handle + Info Button (i)
        LinearLayout footerRow = new LinearLayout(this);
        footerRow.setOrientation(LinearLayout.HORIZONTAL);
        footerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerRow.setLayoutParams(flp);
        footerRow.setPadding(dp(6), dp(4), dp(5), dp(4));
        footerRow.setBackground(bg(0xFFF8FAFC, 3, 0xFFE2E8F0, 1));

        LinearLayout tgHandleWrap = new LinearLayout(this);
        tgHandleWrap.setOrientation(LinearLayout.HORIZONTAL);
        tgHandleWrap.setGravity(Gravity.CENTER_VERTICAL);
        tgHandleWrap.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tgHandleWrap.setOnClickListener(v -> openPromoHandle());

        ImageView ivTgBadge = new ImageView(this);
        ivTgBadge.setImageDrawable(new TelegramLogoDrawable());
        LinearLayout.LayoutParams tgIconLp = new LinearLayout.LayoutParams(dp(17), dp(17));
        tgIconLp.setMarginEnd(dp(5));
        ivTgBadge.setLayoutParams(tgIconLp);

        tvPromoUser = new TextView(this);
        tvPromoUser.setText(resolvePromoHandle());
        tvPromoUser.setTextColor(0xFF0369A1);
        tvPromoUser.setTextSize(10.5f);
        tvPromoUser.setSingleLine(true);
        tvPromoUser.setTypeface(Typeface.DEFAULT_BOLD);

        tgHandleWrap.addView(ivTgBadge);
        tgHandleWrap.addView(tvPromoUser);

        ImageView ivInfoIcon = new ImageView(this);
        ivInfoIcon.setImageDrawable(VectorIcons.make(VectorIcons.ICON_INFO, 0xFF4F46E5));
        ivInfoIcon.setPadding(dp(5), dp(4), dp(5), dp(4));
        ivInfoIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(24)));
        ivInfoIcon.setBackground(bg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
        ivInfoIcon.setOnClickListener(v -> showInfoGuidePage(true));

        footerRow.addView(tgHandleWrap);
        footerRow.addView(ivInfoIcon);
        mainControlsWrap.addView(footerRow);
        panel.addView(mainControlsWrap);

        // In-Panel Feature & Usage Guide Page (Hidden until user taps i)
        infoGuideWrap = new LinearLayout(this);
        infoGuideWrap.setOrientation(LinearLayout.VERTICAL);
        infoGuideWrap.setVisibility(View.GONE);

        LinearLayout infoTopBar = new LinearLayout(this);
        infoTopBar.setOrientation(LinearLayout.HORIZONTAL);
        infoTopBar.setGravity(Gravity.CENTER_VERTICAL);
        infoTopBar.setPadding(dp(2), dp(2), dp(2), dp(6));

        tvInfoGuideTitle = new TextView(this);
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-38,-34,-69,-115,109,69,51,6,-76,-12,-89,-104,116,74}, 156)));
        tvInfoGuideTitle.setTextColor(0xFF0F172A);
        tvInfoGuideTitle.setTextSize(11.5f);
        tvInfoGuideTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvInfoGuideTitle.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        infoTopBar.addView(tvInfoGuideTitle);
        infoGuideWrap.addView(infoTopBar);

        ScrollView infoSv = new ScrollView(this);
        infoSv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, compactScrollH));
        infoSv.setVerticalScrollBarEnabled(true);
        infoSv.setScrollbarFadingEnabled(false);
        infoGuideList = new LinearLayout(this);
        infoGuideList.setOrientation(LinearLayout.VERTICAL);
        infoSv.addView(infoGuideList);
        infoGuideWrap.addView(infoSv);

        Button btnInfoBackBottom = new Button(this);
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,6,15,-98,-97,-99,120,81}, 97));
        btnInfoBackBottom.setTextColor(Color.WHITE);
        btnInfoBackBottom.setTextSize(11f);
        btnInfoBackBottom.setAllCaps(false);
        btnInfoBackBottom.setTypeface(Typeface.DEFAULT_BOLD);
        btnInfoBackBottom.setPadding(dp(8), 0, dp(8), 0);
        btnInfoBackBottom.setMinWidth(0);
        btnInfoBackBottom.setMinimumWidth(0);
        btnInfoBackBottom.setMinHeight(0);
        btnInfoBackBottom.setMinimumHeight(dp(30));
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30));
        ibLp.topMargin = dp(6);
        btnInfoBackBottom.setLayoutParams(ibLp);
        btnInfoBackBottom.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 3));
        btnInfoBackBottom.setOnClickListener(v -> showInfoGuidePage(false));
        infoGuideWrap.addView(btnInfoBackBottom);

        panel.addView(infoGuideWrap);

        applyGameUiMode();
        panel.setVisibility(View.GONE);
        panelView = panel;

        LinearLayout blk = new LinearLayout(this);
        blk.setOrientation(LinearLayout.VERTICAL);
        blk.setPadding(dp(14), dp(12), dp(14), dp(12));
        blk.setBackground(bg(0xFAFFFFFF, 10, 0xFFFECACA, 1));
        blk.setElevation(dp(10));
        blk.setLayoutParams(new FrameLayout.LayoutParams(dp(268), LinearLayout.LayoutParams.WRAP_CONTENT));
        blk.setVisibility(View.GONE);
        attachDragTouch(blk, null);

        tvBlockTitle = new TextView(this);
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-107,-112,113,84,35,28,-82,-3,-83,-98,121,76,44}, 212)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{82,76,62,20,-71,-24,-121,-42,89,124,3,82,-16,-64,-65,-50,121,67,107,9,-26,-58,-77,-113,107,81,38,76}, 29));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{10,20,-26,-52,-31,-80,-81,62,113,20,43}, 69), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-112,-98,126,67,42}, 211), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
        btnCloseBlk.setBackground(bg(0xFFFEF2F2, 6, 0xFFFECACA, 1));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(0, dp(32), 0.7f);
        cbLp.setMarginStart(dp(6));
        btnCloseBlk.setLayoutParams(cbLp);

        blkBtns.addView(btnOpenApp);
        blkBtns.addView(btnCloseBlk);
        blk.addView(tvBlockTitle);
        blk.addView(tvBlockMsg);
        blk.addView(blkBtns);
        blockCardView = blk;

        rootContainer.addView(bubbleView);
        rootContainer.addView(panelView);
        rootContainer.addView(blockCardView);
        wm.addView(rootContainer, lp);
        restartBubbleLogoCycle();
    }

    private void toggleAutoPlay() {
        if (isAutoPlaying) {
            isAutoPlaying = false;
            updateAutoPlayBtn();
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{43,-61,-7,-123,-85,82,103,5,63,-37,-17,-99}, 120));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-87,-113,117,20,30,30,-28,-48,-12,-128,102,94,32,31,-21,-55}, 189)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{23,0,-32,-36,-1,-75,98,70,56,8,-84,-40,-66,-122,120,87,35,1}, 86)
                    : ((isCmtMode() || isPinJamMode()) ? com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-9,-83,121,71,118,6,-32,-36,-94,-127,117,75}, 94) : com.pp.gossiphub.Guard.d(new byte[]{95,116,124,58,-17,-51,-73,-41,70,89,53,10,-78,-62,-92,-128,126,93,41,15}, 30)));
            showCustomPillToast(stoppedTxt);
            return;
        }
        isAutoPlaying = true;
        updateAutoPlayBtn();
        toggleExpanded(false);
        ui.postDelayed(() -> {
            if (isAutoPlaying) {
                sendPopupBounds();
                sendAutoTapCoords();
            }
        }, 120);
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,84,88,34,10,-82,-30,-126,-53,-24,-87,-22,71,-46,-60,-76,-61,96,84,34,61,18,-8,-100,-81,-107,57,75,35,25,-27}, 119)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{82,71,37,31,-94,-22,-65,-123,125,79,105,39,-55,-122,39,100,-95,2,21,1,15,-66,-33,-87,-103,120,85,61,87,-30,-38,-12,-128,102,94,32}, 19)
                : ((isCmtMode() || isPinJamMode()) ? com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-9,-83,121,71,118,58,-38,-109,48,113,-78,15,26,12,-4,-117,-88,-100,106,69,42,0,-92,-41,-83,-63,115,107,81,45}, 94) : com.pp.gossiphub.Guard.d(new byte[]{12,37,-85,-27,-121,-56,-27,-90,-25,68,-41,-61,-79,-64,-99,107,95,62,23,-1,-103,-84,-104,54,70,32,28,-30}, 77)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{60,-2,-56,-87,-113,48,9,27,6,-32,-64}, 111);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{115,79,59,24,-8,-127,-6,-83,109,69,52,26}, 32);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{99,63,11,-24,-56,-15,-54,79,73,52,18}, 48);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-40,-17,-99,-73,84,118,0,33,-57,-34}, 139) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-106,-3}, 182) + ms + com.pp.gossiphub.Guard.d(new byte[]{-67,-100,39}, 208));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{114,7,37,-33,-5,-113,-67,112}, 51) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{111,56,24,-28,-121,-113,-127,117,67,101,43,-51}, 46)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,108,38,22,-20,-40}, 197)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{51,-28,-60,-96,-61,73,94,34,28,-20,-120,-120,-88}, 114)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-59,-69,-127,32,104,57,3,-1,-51}, 145)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{96,53,43,17,-80,-24,-70,-118,57,119,25}, 33)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-31,-57,-67,-36,68,78,62}, 117)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-59,-22,-30,-82,78}, 132)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{104,1,71,-57,-48,-80,-116,34,113,44,62,7}, 41)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-35,-29,-101,-65,89,84,119,26,-75,-40,-13,-98,49}, 141));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-8,-120,-74,80,116,63}, 168) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{123,62,8,-26,-51,-83,-123,33,76,86,40,24,-68,-36,-69,-108,125,23,50,20,-32,-46,-4,-33,62}, 40));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{110,27,57,-61,-12,-116,-96,70,99}, 47));
    }

    private void setConnBadge(String txt, int textColor, int fill, int stroke) {
        if (tvConnBadge == null) return;
        tvConnBadge.setText(txt);
        tvConnBadge.setTextColor(textColor);
        tvConnBadge.setTextSize(8.5f);
        tvConnBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvConnBadge.setPadding(dp(5), dp(2), dp(5), dp(2));
        tvConnBadge.setBackground(bg(fill, 7, stroke, 1));
    }

    private View spaceW(int w) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(w), 1));
        return v;
    }

    private View spaceH(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        return v;
    }

    private View vectorHeaderBtn(int iconKind, int fill, int stroke, int iconColor, View.OnClickListener oc) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        wrap.setBackground(bg(fill, 4, stroke, 1));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(VectorIcons.make(iconKind, iconColor));
        iv.setLayoutParams(new FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER));
        wrap.addView(iv);
        wrap.setOnClickListener(oc);
        return wrap;
    }

    private void applyOverlayGameLogo(ImageView iv) {
        if (iv == null) return;
        Drawable gameIcon = null;
        if (activeGamePkg != null && !activeGamePkg.isEmpty()) {
            try { gameIcon = getPackageManager().getApplicationIcon(activeGamePkg); } catch (Throwable ignored) {}
        }
        if (gameIcon != null) {
            iv.setImageDrawable(gameIcon);
            return;
        }
        String gid = activeGameId == null ? "" : activeGameId.toLowerCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{-40,-79,-114,111,82,42,17,-7,-59,-76,-102,102}, 191).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{11,-9,-44,-67,-112,96,91,59,5}, 121).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-59,-83,-123,108,81,34,18,10,-9,-50,-71,-119}, 166).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{43,21,-1,-43,-80,-116,111,72,46,58,12}, 72).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else iv.setImageResource(R.drawable.app_icon);
    }

    private void applyGameUiMode() {
        applyOverlayGameLogo(ivGameBadge);
        applyOverlayGameLogo(bImgView);
        if (tvPanelSub != null) tvPanelSub.setText(activeGameTitle);
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());
        if (infoGuideWrap != null && infoGuideWrap.getVisibility() == View.VISIBLE) populateInfoGuideCards();
        dynamicGameMaxLevel = 0;
        currentCurLevel = 1;
        serveLocked = false;
        dropdownOpen = false;
        if (ddMenuCard != null) ddMenuCard.setVisibility(View.GONE);
        if (tvDropdownArrow != null) tvDropdownArrow.setText("▼");
        if (isRocketHit()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{42,10}, 27);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-85,-118,-23,-56}, 124);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-12,-43}, 205);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-100,-8}, 174);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-60,-78,-104,58,120,52,27}, 158)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{48,-39,-7,-112}, 119));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{32,1,110}, 25);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{38,2,97,64,-65}, 19);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{79,-84,-115}, 118);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74}, 100);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-47,-40,-82,-68,-34,92,80,55}, 130)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{81,-66,-97}, 104);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-1,-35,60,27,122,89}, 206);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-25,-63,32,31}, 210);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{38,6}, 20);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{127,50,4,-22,-120,-122,-118,105}, 44)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{22,119}, 47);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{38,2,97,64,-65}, 19);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-9,-47,51}, 197);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{41,15}, 27);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-123,-116,122,80,114,48,-4,-61}, 214)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{9,105,72}, 58);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{10,110,77,-84,-117}, 63);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{29,120,87}, 41);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{38,6}, 20);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{42,10,105,72,-89}, 27);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-13,-57,-85,-57,71,73,40}, 107)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{44,8,103}, 25);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98,-3,-36,59}, 112);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118}, 93);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{116,80}, 70);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{13,4,-14,-40,-6,-72,116,91}, 94)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-121,-112,-78,89}, 192));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-33,-44,-76,-105,125,84,34,28,-6,-44,-14,-123,127,15}, 156) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{109,76,-81}, 67));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-101,-87,71}, 143).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-85,-119}, 154), com.pp.gossiphub.Guard.d(new byte[]{20,112}, 38), com.pp.gossiphub.Guard.d(new byte[]{17,115}, 36), com.pp.gossiphub.Guard.d(new byte[]{126,93}, 73), com.pp.gossiphub.Guard.d(new byte[]{-7,-17}, 192), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{78,-85}, 127), com.pp.gossiphub.Guard.d(new byte[]{-31,-60}, 210), com.pp.gossiphub.Guard.d(new byte[]{36,4}, 18), com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37}, 173), com.pp.gossiphub.Guard.d(new byte[]{-108,-10,-42}, 165), String.valueOf(maxCap) };
            } else {
                int s1 = Math.max(10, Math.round(maxCap * 0.1f / 5f) * 5);
                int s2 = Math.max(25, Math.round(maxCap * 0.25f / 5f) * 5);
                int s3 = Math.max(50, Math.round(maxCap * 0.50f / 5f) * 5);
                int s4 = Math.max(75, Math.round(maxCap * 0.70f / 5f) * 5);
                int s5 = Math.max(90, Math.round(maxCap * 0.85f / 5f) * 5);
                presets = new String[] {
                    String.valueOf(s1), String.valueOf(s2), String.valueOf(s3),
                    String.valueOf(s4), String.valueOf(s5), String.valueOf(maxCap)
                };
            }
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{25,50,-48,-1}, 94).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113}, 98), com.pp.gossiphub.Guard.d(new byte[]{-110,-10,-43,52}, 167), com.pp.gossiphub.Guard.d(new byte[]{17,119,81,-80,-81}, 35), com.pp.gossiphub.Guard.d(new byte[]{-121,-27,-60,35,2,97}, 182), com.pp.gossiphub.Guard.d(new byte[]{14,106,73,-88,-121,-26}, 59), com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48,-49,46,13}, 131) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,-80}, 97), com.pp.gossiphub.Guard.d(new byte[]{16,116}, 34), com.pp.gossiphub.Guard.d(new byte[]{-71,-101}, 140), com.pp.gossiphub.Guard.d(new byte[]{91,-72}, 98), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-101}, 109), com.pp.gossiphub.Guard.d(new byte[]{-18,-49,44}, 215) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-6,-39}, 140), com.pp.gossiphub.Guard.d(new byte[]{-78,-106,-11,-44}, 135), com.pp.gossiphub.Guard.d(new byte[]{-128,-28,-64,63,30}, 178), com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58,25,120}, 173), com.pp.gossiphub.Guard.d(new byte[]{115,85,-76,-109,-14,-47}, 70), com.pp.gossiphub.Guard.d(new byte[]{-100,-3,-38,59,24,121}, 165) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{81,125,23,35,-41,-10}, 20).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{66,-94,-127}, 115), com.pp.gossiphub.Guard.d(new byte[]{123,93,-73}, 73), com.pp.gossiphub.Guard.d(new byte[]{41,11,106}, 28), com.pp.gossiphub.Guard.d(new byte[]{-106,-9,-44}, 175), com.pp.gossiphub.Guard.d(new byte[]{-3,-41,54,21}, 200), com.pp.gossiphub.Guard.d(new byte[]{-114,-17,-52,45}, 183) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,94,-67}, 79), com.pp.gossiphub.Guard.d(new byte[]{-19,-57,38}, 216), com.pp.gossiphub.Guard.d(new byte[]{99,65,-96,-97}, 82), com.pp.gossiphub.Guard.d(new byte[]{1,99,66,-95}, 52), com.pp.gossiphub.Guard.d(new byte[]{5,99,69,-92,-125}, 55), com.pp.gossiphub.Guard.d(new byte[]{-67,-102,-5,-40,57}, 132) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-28,-115,-83,68}, 163).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,107,74,-87}, 60), com.pp.gossiphub.Guard.d(new byte[]{28,120,92,-69,-102}, 46), com.pp.gossiphub.Guard.d(new byte[]{-73,-107,-12,-45,50,17}, 134), com.pp.gossiphub.Guard.d(new byte[]{10,110,77,-84,-117,-22}, 63), com.pp.gossiphub.Guard.d(new byte[]{-8,-40,55,22,117,84,-77}, 201), com.pp.gossiphub.Guard.d(new byte[]{76,-83,-118,-21,-56,41,22}, 117) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{122,16,56,-50,-4,-125}, 63).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-28}, 181), com.pp.gossiphub.Guard.d(new byte[]{68,-92,-125}, 117), com.pp.gossiphub.Guard.d(new byte[]{-90,-122,-30}, 148), com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60}, 206), com.pp.gossiphub.Guard.d(new byte[]{65,-82,-113}, 120), com.pp.gossiphub.Guard.d(new byte[]{-79,-98,-1,-36}, 136) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{67,-95,-128}, 114), com.pp.gossiphub.Guard.d(new byte[]{36,0,127}, 17), com.pp.gossiphub.Guard.d(new byte[]{-108,-12,-45,50}, 165), com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118}, 93), com.pp.gossiphub.Guard.d(new byte[]{6,102,66,-95,-128}, 52), com.pp.gossiphub.Guard.d(new byte[]{-111,-113,-18,-51,44,11}, 160) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-126,-85,79,102}, 197).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-61,34}, 181), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{98,90,-66,-99,-4}, 80), com.pp.gossiphub.Guard.d(new byte[]{21,115,82,-79,-112,-113}, 36), com.pp.gossiphub.Guard.d(new byte[]{-123,-1,-34,61,28,123}, 176), com.pp.gossiphub.Guard.d(new byte[]{47,12,109,74,-85,-120}, 22) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{18,119}, 35), com.pp.gossiphub.Guard.d(new byte[]{-100,-8}, 169), com.pp.gossiphub.Guard.d(new byte[]{98,67}, 91), com.pp.gossiphub.Guard.d(new byte[]{31,121,91}, 45), com.pp.gossiphub.Guard.d(new byte[]{-98,-1,-36}, 167) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-101,-3}, 169), com.pp.gossiphub.Guard.d(new byte[]{18,114,81}, 35), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-99}, 111), com.pp.gossiphub.Guard.d(new byte[]{-85,-115,-20}, 158), com.pp.gossiphub.Guard.d(new byte[]{113,111,78,-83}, 64), com.pp.gossiphub.Guard.d(new byte[]{107,72,-87,-106}, 82) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-5,-126,-76,83,97}, 168).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-94,-122,-27}, 151), com.pp.gossiphub.Guard.d(new byte[]{-7,-41,54,21}, 200), com.pp.gossiphub.Guard.d(new byte[]{68,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34,61,28}, 176), com.pp.gossiphub.Guard.d(new byte[]{26,126,93,-68,-101}, 47), com.pp.gossiphub.Guard.d(new byte[]{23,117,84,-77,-110,-15}, 38) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{13,38,-60,-29}, 74).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-111,-113,-18,-51}, 160), com.pp.gossiphub.Guard.d(new byte[]{-78,-106,-11,-44}, 135), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-118,-23,-56}, 124), com.pp.gossiphub.Guard.d(new byte[]{19,113,80,79,-82,-115}, 34), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56,39,6,101}, 186), com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64,63,30,125}, 147) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{126,29,58}, 57).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-93,-122,-27}, 151), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37,4}, 215), com.pp.gossiphub.Guard.d(new byte[]{17,15,110,77,-84}, 32), com.pp.gossiphub.Guard.d(new byte[]{111,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,51,18,113,80}, 197), com.pp.gossiphub.Guard.d(new byte[]{-9,-43,52,19,114,81,-80}, 198) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{75,-87,-120}, 122), com.pp.gossiphub.Guard.d(new byte[]{-4,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{4,96,95}, 49), com.pp.gossiphub.Guard.d(new byte[]{-21,-56,41}, 210), com.pp.gossiphub.Guard.d(new byte[]{41,11,106,73}, 28), com.pp.gossiphub.Guard.d(new byte[]{115,81,-80,-81,-114}, 66) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-119,-96}, 135).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{61,-36,-11}, 122).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{62,-44,-26,-118,-94}, 114).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-62,-11,-99,-72,72}, 145).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{43,-60,-26,-115}, 108).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-119}, 134).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,39,-43,-29}, 51).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{42,-35,-27,-128,-80}, 121).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-60,-30,-112,-96,72}, 136).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-120,-70,78,102,105,64,-54,-25,-99,-60}, 174) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{36,-2,-61,-95,-114,103,11,6,31,-90}, 113)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-2,-105,-69,82}, 185).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-101,-72,95,123,7}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-14,-94,-127,124,86,110,46,-29,-62,-92,-102}, 179)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-59,-22,-125,-94,82,118,100,76,-94,-32,-115,-110,-79}, 107));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-10,-64,-8,-91,121,86,63,22,-26,-62}, 61)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-41,-2,-104,-90,52,28,114,50,-47,-4,-122}, 121));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-34,-50,-83,-112,98,26,26,23,-2,-40,-90}, 159)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{38,-52,-28,-110,-104,-89}, 99).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-126,-77,89,20,31,55,-57,-11,-125}, 184));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-94,-99,105,15,8,24,-23,-57}, 148)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{112,30,63,-36,-6,-19,-61,43,121,10,39,-43,-29}, 50));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{54,-26,-59,-72,-118,50,115,63,0,-3,-39}, 119)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-70,81}, 184).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{30,59,-33,-11,-99,-50,78,99,2,36,-38}, 83));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-55,-67,-61,65,78,41,49,13}, 72)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{14,36,-52,-6,-128,-65}, 75).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{76,116,13,60,-54,-105,-123,-96,70,116,23}, 28));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-28,-76,-109,110,88,96,12,11,-17,-37,-66}, 165)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{3,13,39,-51,-24,-108,-38,94,125,26,37}, 64));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-32,-80,-81,-110,100,28,28,31,-12,-53}, 161)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{10,39,-50,-24,-106}, 73));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-89,-35,95,84,51,23,-21}, 98)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{61,-39,-13,-121,-77,74}, 120).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{78,116,18,40,-70,-106,-8,-69,95,99,17,32}, 30));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-4,-84,-117,118,64,120,59,-1,-61,-79,-128}, 189)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-114,-77,-85,91,111,15}, 131));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-75,-120,122,2,3,15,16,-19,-55,-71,-119,105}, 135)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-108,-67,93,116}, 211).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-34,-7,-127,-67}, 114));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{28,12,-21,-42,-96,-40,84,89,60,26,-32}, 93)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{107,18,36,-61,-15}, 56).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{17,36,-46,-55,-5,-3,-38,59,120,22,57,-59,-14,-11,-73,92,123,31,80,-51,-31,-126,-65,95}, 66));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-118,-102,121,68,62,70,-42,-63,-79,-108,100}, 203)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{32,-61,-24}, 103).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-34,-9,-118,-40,63,101,20,50,-42,-110,-19,-51,59,30,125,69}, 124));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-120,48,104,43,0,-1}, 117)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{104,2,46,-40,-18,-111,-57,46,118,5,37,-57,-127,-4,-30,-51,45,12,114}, 45));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{116,36,3,-2,-56,-16,-86,96,72,62,12,-13}, 53)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFEA580C, 8));
            }
        }

        updateDropdownSelectionUi(kind);
        refreshPresetsForTab();
        if (btnLock != null) updateLockBtn();
    }

    private void toggleResourceDropdown() {
        if (ddMenuCard == null) return;
        dropdownOpen = !dropdownOpen;
        if (dropdownOpen) {
            rebuildDropdownOptions();
            ddMenuCard.setVisibility(View.VISIBLE);
            if (tvDropdownArrow != null) tvDropdownArrow.setText("▲");
        } else {
            ddMenuCard.setVisibility(View.GONE);
            if (tvDropdownArrow != null) tvDropdownArrow.setText("▼");
        }
    }

    private void updateDropdownSelectionUi(String kind) {
        String label;
        int color = 0xFF0F172A;
        int icon = VectorIcons.ICON_BOLT;
        if (com.pp.gossiphub.Guard.d(new byte[]{39,-49,-1,-115,-85}, 107).equals(kind)) {
            label = (isRocketHit() || isPinJamMode()) ? com.pp.gossiphub.Guard.d(new byte[]{121,61,9,-32,-61}, 42) : com.pp.gossiphub.Guard.d(new byte[]{-34,-44,-90,-118,98}, 146);
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-15,-102,-72,87}, 182).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{51,-32,-57,-93,-97}, 112) : com.pp.gossiphub.Guard.d(new byte[]{5,25,-10,-33,-74,-122,98}, 87);
            color = com.pp.gossiphub.Guard.d(new byte[]{-12,-99,-67,84}, 179).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-118,-95}, 136).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50}, 197); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-100,-86,80,111}, 155).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{15,29,-30,-54}, 73); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{61,-15,-46,-81,-113}, 127); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{97,46,9,17,-19}, 34); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{117,1,43,-33,-21,-110}, 48).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{42,-19,-59,-79,-112}, 121); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{45,-20,-59,-76}, 106); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{9,34,-64,-17}, 78).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{94,83,50,20,-22}, 29); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{122,16,56,-50,-4,-125}, 63).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-58,-36,-70,-128,50,30,112,35,-25,-37,-87,-104}, 150); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{126,52,21,-22,-52,-78,-124,102}, 60); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{106,3,39,-50}, 45).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{41,-26,-63,-87,-107}, 106); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{12,59,-49,-22,-98}, 95).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{108,59,15,-22,-34,-6,-70,119,94,56}, 63); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{47,-62,-21}, 104).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-46,-47,-66,-127}, 149); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-47,-35,-73,-125,119,86}, 148); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-52,-27,-123,-84}, 139).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-30,-81,-74,-112,110}, 161); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-128,-93,72}, 199).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{19,22,-1,-62}, 84); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{106,32,8,-2,-52,-77}, 47); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
        }
        if (tvDropdownCurrent != null) {
            tvDropdownCurrent.setText(VectorIcons.spanLabel(this, icon, color, 13, label));
            tvDropdownCurrent.setTextColor(color);
        }
    }

    private void rebuildDropdownOptions() {
        if (ddMenuCard == null) return;
        ddMenuCard.removeAllViews();
        final java.util.List<String[]> items = new java.util.ArrayList<>();
        final java.util.List<int[]> icons = new java.util.ArrayList<>();
        if (isRocketHit()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,-50,-20,-5}, 98), com.pp.gossiphub.Guard.d(new byte[]{-2,-77,-110,116,74}, 189) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-73,92}, 211), com.pp.gossiphub.Guard.d(new byte[]{-126,-128,109,70,41,31,-7}, 208) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,62,-52,-4,-108}, 92), com.pp.gossiphub.Guard.d(new byte[]{2,4,-18,-55,-88}, 81) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151), com.pp.gossiphub.Guard.d(new byte[]{53,-6,-35,-67,-127}, 118) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36), com.pp.gossiphub.Guard.d(new byte[]{16,0,-15,-33}, 86) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,-61,-24}, 103), com.pp.gossiphub.Guard.d(new byte[]{-26,-84,-115,114,84}, 164) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,62,-52,-4,-108}, 92), com.pp.gossiphub.Guard.d(new byte[]{24,22,-28,-44,-68}, 84) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213), com.pp.gossiphub.Guard.d(new byte[]{94,83,50,20,-22}, 29) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-65,75,127,14}, 188), com.pp.gossiphub.Guard.d(new byte[]{-9,-74,-112,102,69}, 164) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-94,75}, 200), com.pp.gossiphub.Guard.d(new byte[]{-12,-73,-100,99}, 179) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,58,-56,-8,-112}, 96), com.pp.gossiphub.Guard.d(new byte[]{17,25,-19,-33,-75}, 93) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-36,-11,-107,-68}, 155), com.pp.gossiphub.Guard.d(new byte[]{98,47,54,16,-18}, 33) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-10,-100,-76,66,104,23}, 179), com.pp.gossiphub.Guard.d(new byte[]{67,91,63,3,-81,-127,-19,-96,98,92,44,27}, 19) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,35,-56}, 71), com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-74,-117,99,83,39,7}, 155) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{118,28,46,-46,-6}, 58), com.pp.gossiphub.Guard.d(new byte[]{-63,-59,-79,-120,107}, 146) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-35,-9,-125,-73,86}, 116), com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-72,-114,124,67}, 159) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{41,-62,-32,-113}, 110), com.pp.gossiphub.Guard.d(new byte[]{3,48,23,-13,-49}, 64) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{8,63,-53,-18,-110}, 91), com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-113,106,94,122,58,-9,-34,-72}, 191) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111), com.pp.gossiphub.Guard.d(new byte[]{-47,-48,-71,-128}, 150) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{61,-43,-7,-117,-95}, 113), com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-94,-106,126}, 150) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-35,-10,-108,-77}, 154), com.pp.gossiphub.Guard.d(new byte[]{-13,-96,-121,99,95}, 176) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-107,-95,75,127,11,50}, 208), com.pp.gossiphub.Guard.d(new byte[]{115,59,17,-31,-43,-88}, 54) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{17,48,-39}, 86), com.pp.gossiphub.Guard.d(new byte[]{32,-29,-56,-73}, 103) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72}, 120), com.pp.gossiphub.Guard.d(new byte[]{-35,-43,-71,-117,97}, 145) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        }
        for (int i = 0; i < items.size(); i++) {
            final String k = items.get(i)[0];
            final String lbl = items.get(i)[1];
            final int ic = icons.get(i)[0];
            final int icCol = icons.get(i)[1];
            boolean sel = k.equals(activeKind);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(6), dp(8), dp(6));
            row.setBackground(bg(sel ? 0xFFEEF2FF : 0xFFFFFFFF, 6, sel ? 0xFFC7D2FE : 0x00000000, sel ? 1 : 0));
            if (i > 0) {
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(2);
                row.setLayoutParams(rlp);
            }

            TextView tvL = new TextView(this);
            tvL.setText(VectorIcons.spanLabel(this, ic, icCol, 13, lbl));
            tvL.setTextColor(sel ? 0xFF4338CA : 0xFF1E293B);
            tvL.setTextSize(10.5f);
            tvL.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.SANS_SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
            tvL.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tvL);

            if (sel) {
                TextView tvSel = new TextView(this);
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-2,-42,-68,-101,99,83,49}, 124));
                tvSel.setTextColor(0xFF4F46E5);
                tvSel.setTextSize(9f);
                tvSel.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(tvSel);
            }

            row.setOnClickListener(v -> {
                selectResourceTab(k);
                dropdownOpen = false;
                ddMenuCard.setVisibility(View.GONE);
                if (tvDropdownArrow != null) tvDropdownArrow.setText("▼");
            });
            ddMenuCard.addView(row);
        }
    }

    private Button chipBtn(String txt, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(0xFF334155);
        b.setTextSize(8.5f);
        b.setSingleLine(true);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(24));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(24), 1f));
        b.setBackground(bg(0xFFF8FAFC, 7, 0xFFCBD5E1, 1));
        b.setOnClickListener(oc);
        return b;
    }

    private Button padBtn(String txt, boolean accent, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(accent ? 0xFFBE123C : 0xFF0F172A);
        b.setTextSize(11.5f);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(26));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(26), 1f));
        b.setBackground(bg(accent ? 0xFFFFF1F2 : 0xFFFFFFFF, 8, accent ? 0xFFFECDD3 : 0xFFCBD5E1, 1));
        b.setOnClickListener(oc);
        return b;
    }

    private Button actionBtn(String txt, int fill, int textColor, int stroke, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(textColor);
        b.setTextSize(10.5f);
        b.setSingleLine(true);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(31));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1f));
        b.setBackground(bg(fill, 8, stroke, 1));
        b.setOnClickListener(oc);
        return b;
    }

    private void attachDragTouch(View v, final Runnable onTap) {
        v.setOnTouchListener(new View.OnTouchListener() {
            int initX, initY;
            float touchX, touchY;
            boolean moved;
            long lastUpdate;

            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initX = lp.x;
                        initY = lp.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        moved = false;
                        lastUpdate = 0;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = Math.round(e.getRawX() - touchX);
                        int dy = Math.round(e.getRawY() - touchY);
                        if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true;
                        long now = System.currentTimeMillis();
                        if (moved && now - lastUpdate >= 16) {
                            lastUpdate = now;
                            lp.x = initX + dx;
                            lp.y = initY + dy;
                            try { wm.updateViewLayout(rootContainer, lp); } catch (Throwable ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved && onTap != null) onTap.run();
                        else if (moved) ui.postDelayed(() -> sendPopupBounds(), 50);
                        return true;
                }
                return false;
            }
        });
    }

    private void minimizeWithStealthCheck() {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{13,-20,-28,-74,-111,104,104,58,28,-9}, 125), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{41,13,-3,-42,-70,-127,124,108,58,24,-12,-54,-111,-113,121,73,40,5,-19}, 90), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-127,-127,99,66,32,10,-94,-126,33,70,112,-2,-101,-37,91,122,31,106,23,-79,-66,-76,-43,5,81,119,100,-18,-117,-4,75,106,15,84,7,-96,-101,-92,-60,29,65,102,72,30,-69,-126,-69,-35,6,-104,55,81,-65,25,-77,-43,58,-112,47,72,-95,-52,-19,-44,105,14,119,-58,-27,-126,-36,-126,38,45,95,120,82,-4,-99,-28,-103,62,29,-10,21,-78,-90,-78,-41,32,79,104,95,-20,-116,-51,73,104,1,109,5,-94,-100,-94,-57,48,127,25,90,-36,-5,-100,-33,-104,49,14,53,82,-65,-46,-10,-9}, 201)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-65,-98,82,64,35,26,-42,-60,-82,-123}, 207), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{15,-23,-63,-94,-124,86,92,34,10,-32,-61,-79,-125,108}, 110), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-43,-83}, 155))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-34,-95,-128,99,65,107,95,-96,-38,-29,-127,110,5}, 182))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{92,39,6,-31,-61,-11,-63,34,88,101,7,-20,-121}, 52).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-28,-127,-114,96,67,84,51,18,-14,-34,-93,-52,44}, 164);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-80,-125,98,69,39,73,-67,-98,-92,-63,99,72,99}, 216) + h;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_TELEGRAM, 0xFFFFFFFF, 14, resolvePromoHandle()));
        }
    }

    private void restartBubbleLogoCycle() {
        ui.removeCallbacks(bubbleCycleTask);
        showingAppPromoLogo = false;
        if (bImgView != null) applyOverlayGameLogo(bImgView);
        if (bubbleRing != null) bubbleRing.setBackground(bg(0xFFFFFFFF, 14, 0xFF4F46E5, 2));
        if (isRunning && bubbleView != null && bubbleView.getVisibility() == View.VISIBLE && !bubbleHidden) {
            ui.postDelayed(bubbleCycleTask, 10000L);
        }
    }

    private void playGijimijiMorphAnimation(final boolean toAppLogo) {
        if (bubbleRing == null || bImgView == null) return;
        bubbleRing.animate().cancel();
        bImgView.animate().cancel();

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-74,-116,118,64,52,54,17,-13}, 196), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-53,-73,-125,119,65,61,28,-4,-24}, 185), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{89,42,9,-21,-61,-99}, 42), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{18,-29,-2,-46,-72,-91}, 97), 1f, 0.86f, 1.16f);
        sy1.setDuration(220L);

        AnimatorSet phase1 = new AnimatorSet();
        phase1.playTogether(j1, flipHalf, sx1, sy1);
        phase1.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!isRunning || bImgView == null || bubbleRing == null) return;
                showingAppPromoLogo = toAppLogo;
                if (toAppLogo) {
                    bImgView.setImageResource(R.drawable.app_icon);
                    bubbleRing.setBackground(bg(0xFFFFFFFF, 14, 0xFFF59E0B, 2));
                } else {
                    applyOverlayGameLogo(bImgView);
                    bubbleRing.setBackground(bg(0xFFFFFFFF, 14, 0xFF4F46E5, 2));
                }
                bubbleRing.setRotationY(270f);
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-9,-53,-73,-125,117,73,80,48,36}, 133), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-93,-116,111,65,41,51}, 208), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-55,-70,-103,123,83,12}, 186), 0.84f, 1.14f, 1.0f);
                popY.setDuration(240L);
                AnimatorSet phase2 = new AnimatorSet();
                phase2.playTogether(flipEnd, popX, popY);
                phase2.start();
            }
        });
        phase1.start();
    }

    private void showInfoGuidePage(boolean show) {
        if (mainControlsWrap == null || infoGuideWrap == null) return;
        if (show) {
            populateInfoGuideCards();
            mainControlsWrap.setVisibility(View.GONE);
            infoGuideWrap.setVisibility(View.VISIBLE);
        } else {
            infoGuideWrap.setVisibility(View.GONE);
            mainControlsWrap.setVisibility(View.VISIBLE);
        }
    }

    private void populateInfoGuideCards() {
        if (infoGuideList == null) return;
        infoGuideList.removeAllViews();
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{123,61,-20,-47,-77,-109}, 91)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{121,48,6,-28,-122,-124,-120,111}, 42),
                com.pp.gossiphub.Guard.d(new byte[]{12,1,-29,-62,-82,-119,125,91,103,18,-22,-124}, 79) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{96,51,23,-21,-39,-5,-88,88,117,119,80,-75,-45,-78,-97,116,16,60,15,-5,-55,-72,-54,104,93,51,9,-24,-59,-73,-117,98,65,83,50,4,-68,89,90,109,56,77,51,7,-5,-109,-65,-112,126,90,47,1,-84,-40,-87,-120,102,7,40,0,-31,-57,-89,-123,46}, 64));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-105,-100,123,95,35,79,-88,-115,-98,-124,105,66,45,19,-11}, 212),
                    com.pp.gossiphub.Guard.d(new byte[]{55,-17,-58,-81,-61,65,78,41,49,13,-67,-45,-87,-38,75,87,52,29,-16,-64,-96,-46,119,66,32,3,-83,-40,-93,-113,41,76,53,9,-11,-64,-84,-107,111,12,31,59,19,-24,-34,-88,-39,121,89,47,85,-30,-46,-66,-124,117,15,47,3,-24,-117,-66,-120,120,7,7,21,-12,-49,-69,-63,111,109,30,17,19,-8,-47,-7,-82,118,90,32,17,-67}, 103));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{2,4,-18,-55,-88,-52,73,83,57,9,-12,-43,-27,-52,78,67,57,64,51,-24,-109,-4,-55,47,9,113}, 81),
                    com.pp.gossiphub.Guard.d(new byte[]{37,-16,-40,-74,-111,101,16,28,26,-20,-53,-82,-54,111,90,40,11,-91,-48,-85,-121,33,68,77,49,13,-8,-44,-83,-105,52,23,51,27,-32,-42,-96,-47,100,78,60,10,-23,-33,-22,-102,124,70,33,0,-92,-117,-13,-52,50,42,14,116,92,-6,-44,-67,-40,99,87,37,84,-58,-36,-67,-97,108,69,109,32,-3,-124}, 118));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{102,51,17,-21,-114,-124,-120,114,122,30,123,92,-56,-54,-68,-99,115}, 39),
                    com.pp.gossiphub.Guard.d(new byte[]{-109,-121,117,4,2,23,-11,-49,-110,-104,-108,110,94,122,13,-9,-105,-91,-127,117,65,38,81,-30,-50,-66,-124,104,11,43,28,-4,-56,-26,-125,109,81,39,79,-96,-53,-33,-83,-36,72,74,60,29,-13,-106,-95,-101,51,65,38,25,-5,-51,-91,-52,88,75,47,13,-89,-114,-14,-42,51,79,50,73,95,-79,-99,-102,-102,105,77,120,95,-94,-121,-28,-98,97,24,112,64,-82,-7,-71,-103,104,70,104,79,-73,-99,-12,-114,113,8,110}, 199));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{26,23,-2,-40,-90,-40,51,116,36,21,-29,-114,-21,-52,73,69,38,27,-13}, 89),
                    com.pp.gossiphub.Guard.d(new byte[]{37,-19,-53,-84,-111,100,0,124,49,20,-14,-56,-10,-39,94,66,51,25,-76,-36,-96,-47,82,64,33,30,-8,-117,-84,-101,103,74,102,17,-20,-58,-30,-123,114,112,78,57,19,-20,-44,-7,-103,121,82,117,0,-14,-62,-15,-79,127,94,33,21,-85,-59,-69,-56,75,73,38,15,-93,-12,-96,-116,-118,123,29,58,20,-24,-103,-79,-103,112,92,58,26,-26,-44,-16,-121,97,65,40,69}, 102));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-125,113,95,114,51,-23,-33,-81,-98,127,11,98,36,-23,-33,-26,-87,114,13,98,80,-80,-81,-105}, 183),
                    com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-111,121,88,46,89,-44,-46,-96,-112,120,31,114,20,-2,-37,-85,-97,44,95,43,27,-17,-62,-78,-59,104,70,52,4,-20,-65,-106,-20,-47,42,10,105,81,-73,-41,-69,-112,51,70,48,0,-81,-5,-93,-128,100,73,34,72,-53,-48,-21,-60,74,76,55,1,19,-9,-39,-4,-105,127,79,61,27,-27,-107,-74,-106,107,94,62,11,-82,-100,-4,-37,42,72,58,2,-90,-57,-88,-116,97,74,37,59,80}, 191));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-58,-45,-79,-117,46,102,51,9,9,-5,-99,-6,-37,88,86,55,4,-30,-107,-107,-97,126}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{-112,-105,102,2,3,15,16,-19,-55,-4,-70,118,85,120,24,-8,-107,-104,-106,100,84,60,79,-29,-62,-88,-114,42,93,39,71,-12,-64,-94,-118,110,77,96,62,18,-15,-100,-88,-114,120,76,36,86,-12,-64,-13,-99,127,83,42,66,-83,-61,-71,-54,125,71,32,1,-23,-63,-29,-93,116,84,80,115,57,-18,-46,-84,-100,56,28,118,38,-28,-42,-73,-107,62}, 197));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-10,-69,-102,124,66,124,79,-35,-40,-66,-116,111,9,110,71,-63,-64,-87,-112}, 181),
                    com.pp.gossiphub.Guard.d(new byte[]{-47,-55,-36,-75,-35,122,73,53,20,-72,-61,-66,-112,52,87,32,30,-32,-53,-95,-102,98,7,106,12,-26,-45,-93,-105,36,66,44,24,-96,-2,-45,-78,-119,117,78,121,23,-27,-106,-91,-122,118,65,52,4,-93,-114,-84,-126,111,10,61,9,-9,-122,-124,-108,115,78,56,64,16,-20,-99,-112,-108,121,82,120,33,-9,-39,-95,-106,60}, 129));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{57,-15,-59,-73,-99,48,109,55,29,-19,-40,-71,-55,32,106,39,29,-92,-17,-76,-49,32,45,14,109,85}, 117),
                    com.pp.gossiphub.Guard.d(new byte[]{31,14,-26,-52,-85,-109,38,105,33,21,-25,-51,-20,-1,-101,115,72,62,8,-71,-44,-78,-128,112,88,115,90,-96,-99,-3,-34,61,5,107,11,-25,-52,-25,-110,100,84,99,55,-17,-52,-48,-67,-106,60,119,44,87,-72,-30,-72,-122,97,67,34,30,-30,-37,-85,-119,44,67,35,14,-32,-121,-86,-128,114,70,46,18,-96,-2,-52,-72,-36,121,86,54,27,-4,-45,-79,-44,96,83,55,21,-29,-41,-29}, 76));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{33,10,-22,-46,-15,-81,123,73,120,81,-74,-26,-92,-106,119,85}, 96),
                    com.pp.gossiphub.Guard.d(new byte[]{-98,-120,120,7,7,16,-16,-52,-17,-75,97,111,30,41,19,-69,-37,-84,-116,120,91,52,0,-10,-110,-91,-111,127,93,109,13,-27,-50,-23,-101,112,79,49,7,-21,-126,-110,-127,-103,123,29,115,91,-36,-40,-85,-125,54,26,116,39,-25,-61,-78,-128,46,94,60,14,-17,-51,-24,-122,104,92,48,10,-17,-60,-18}, 202));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{44,-31,-60,-94,-104,38,9,24,14,-24,-42,-28,-59,34,99,47,48,13,-23,-39,-87,-119}, 111),
                    com.pp.gossiphub.Guard.d(new byte[]{-51,-43,-72,-111,57,123,56,31,-5,-57,-1,-46,65,89,33,29,-83,-125,-21,-90,96,94,34,21,-91,-53,-79,-62,67,79,80,45,9,-7,-55,-87,-39,126,69,57,24,-76,-41,-96,-98,96,75,33,26,-30,-117,-20,-55,124,70,54,69,-59,-45,-78,-115,121,63,81,47,92,-41,-43,-70,-109,55,96,52,24,-26,-41,-1}, 157));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{63,-1,-53,-82,-115,39,100,60,20,-30,-47,-78,-64,-41,83,92,36,91,-42,-49,-10,-41,36,0,100,90}, 108),
                    com.pp.gossiphub.Guard.d(new byte[]{109,56,16,-2,-39,-83,-40,68,66,52,19,-10,-98,-15,-107,97,90,40,30,-85,-34,-88,-102,96,67,49,68,-16,-42,-96,-121,-102,62,21,109,86,-88,-116,-24,-34,54,84,58,23,-78,-59,-79,-97,46,120,34,7,-27,-54,-93,-57,74,83,106}, 62));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{55,-32,-64,-68,-33,69,81,63,78,-85,-116,-104,-102,108,77,35}, 118),
                    com.pp.gossiphub.Guard.d(new byte[]{69,81,63,78,-52,-39,-65,-123,36,124,38,22,-91,-48,-84,-62,96,85,75,49,16,-3,-49,-65,-39,108,86,38,6,-76,-46,-68,-107,48,92,57,4,-8,-56,-94,-55,91,70,32,0,-92,-116,-30,-89,97,108,74,125,83,-69,-18,-84,-118,117,89,117,7,-29,-41,-76,-108,47,79,35,21,-1,-61,-92,-115,41}, 17));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{45,-23,-61,-73,-125,122,14,97,35,16,-9,-45,-81,-37,60,25,31,18,-5,-58}, 104),
                    com.pp.gossiphub.Guard.d(new byte[]{-33,-56,-88,-108,55,74,33,25,-11,-58,-12,-100,124,17,50,0,-17,-33,-88,-59,42,121,33,4,-19,-123,-94,-111,109,76,96,59,12,-14,-52,-65,-107,110,86,119,80,-75,-64,-78,-126,49,113,63,30,-31,-43,-21,-123,123,8,11,9,-26,-49,-29,-76,96,76,74,59,83,-68,-109,-101,-105,108,94,123,55,-11,-35,-14,-123,121,95,116,77,-53,-50,-89,-102,40,27,123,69,-80,-109,-14,-51,32,90,80,56,14,-4,-61,-7,-60,42,22,102,68,-93,-101,-1}, 158));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{31,14,-8,-33,-83,-57,32,5,6,12,-29,-45,-92,-1,-67,114,85,53,90,-37,-41,-72,-123,97}, 76),
                    com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-86,-128,103,87,98,50,-27,-19,-56,-72,-36,88,85,48,22,-69,-106,-80,-102,103,87,35,80,-66,-98,-3,-36,59,10,97,7,-11,-122,-92,-118,122,2,34,21,12,-22,-46,-79,-37,121,86,49,25,-74,-61,-75,-97,103,84,121,79,-88,-115,-72,-118,122,9,9,23,-10,-55,-67,-61,81,68,50,41,27,-77,-100,-98,-116,124,74,46,86,-10,-63,-96,-122,126,93,42,28,-83,-1,-82,-104,127,77,103,22,-28,-35,-80,-62,110,85,75,126,4,-13,-50,-88,-39,108,86,36,18,-15,-57,-14,-110,127,70,32,30,-84,-115,-22,-117,103,70,52,1,-92,-64,-83,-120,110,63,90,47,19,-21,-55,-7,-102,120,89,38,0,-77,-58,-66,-48,36,27,125,92,-86}, 136));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{35,-21,-37,-87,-121,42,107,49,23,-25,-42,-73,-61,42,108,33,39,94,-47,-54,-11,-38,43,8,103,95}, 111),
                    com.pp.gossiphub.Guard.d(new byte[]{46,-7,-41,-65,-102,108,23,26,16,-30,-42,-66,-47,121,65,110,9,-2,-60,-70,-115,103,80,40,73,-92,-58,-84,-107,101,109,30,41,29,-23,-35,-68,-116,55,90,48,2,-10,-34,-15,-40,62,3,127,92,-69,-125,-23,-119,105,66,101,16,-30,-46,-31,-75,-111,114,82,63,16,-70,-11,-82,-39}, 125));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-108,-67,51,115,36,4,-32,-114,-99,-128,106,83,105,78,-89,-11,-75,-127,102,70}, 213),
                    com.pp.gossiphub.Guard.d(new byte[]{79,91,41,88,-42,-1,-11,-75,102,70,62,80,-33,-62,-84,-107,43,2,61,29,-11,-56,-74,-60,68,80,36,5,17,-66,-54,-76,-98,116,25,25,62,-74,-6,-102,-38,50,69,63,79,-19,-33,-83,-115,126,9,110,71,-11,-64,-74,-107,103,1,47,45,26,-8,-50,-88,-38,120,77,35,25,-8,-43,-89,-101,114,81,35,2,-12,-126,-21,-71,121,77,34,2,-91,-57,-70,-127,109,69,76,126,46,-3,-35,-65,-39,48,0,100,69,-7,-64,-5,-47,63,15,8,12,-1,-33,-22,-63,60,21,118,8,-9,-118,-30,-50,32,75,75,47,30,-12,-102,-15,-55,47,6,56,7,-70,-100}, 27));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{108,63,11,-7,-101,-104,-104,123,92,35,5,-76,-107,-14,-93,117,92,58,2,-2,-50}, 63),
                com.pp.gossiphub.Guard.d(new byte[]{-50,-55,-68,-40,85,87,54,31,-26,-62,-15,-93,110,88,40,76,-28,-60,-23,-100,111,67,101,5,-13,-46,-26,-109,-33,121,92,49,30,-70,-55,-71,-112,115,21,54,22,-12,-34,-94,-118,46,79,37,12,-86,-52,-84,-114,114,86,100,16,-19,-127,-71,-80,-117,61,95,58,20,-71,-54,-78,-123,97,91,33,23,-79,-39,-95,-50,60,12,63,11,-7,-120,-90,-120,124,80,42,15,-28,-114}, 155));
    }

    private void addGuideRow(int iconKind, int iconColor, String head, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9), dp(7), dp(9), dp(7));
        card.setBackground(bg(0xFFF8FAFC, 3, 0xFFE2E8F0, 1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(5);
        card.setLayoutParams(clp);

        TextView th = new TextView(this);
        th.setText(VectorIcons.spanLabel(this, iconKind, iconColor, 12, head));
        th.setTextColor(0xFF1E293B);
        th.setTextSize(10.5f);
        th.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tb = new TextView(this);
        tb.setText(body);
        tb.setTextColor(0xFF475569);
        tb.setTextSize(9.5f);
        tb.setPadding(0, dp(2), 0, 0);

        card.addView(th);
        card.addView(tb);
        infoGuideList.addView(card);
    }

    private void toggleExpanded(boolean open) {
        if (isBlockedLockout) return;
        if (open) {
            bubbleHidden = false;
            stealthTapCount = 0;
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.removeCallbacks(bubbleCycleTask);
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            showInfoGuidePage(false);
        }
        bubbleView.setVisibility(open ? View.GONE : View.VISIBLE);
        panelView.setVisibility(open ? View.VISIBLE : View.GONE);
        if (!open) {
            restartBubbleLogoCycle();
        }
        try { wm.updateViewLayout(rootContainer, lp); } catch (Throwable ignored) {}
        ui.postDelayed(() -> sendPopupBounds(), 60);
    }

    private void appendDigit(String d) {
        if (freshTabInput || "0".equals(inputDigits)) {
            inputDigits = d;
            freshTabInput = false;
        } else if (inputDigits.length() < 9) {
            inputDigits += d;
        }
        saveActiveDigits();
        tvValue.setText(inputDigits);
    }

    private void backspaceDigit() {
        freshTabInput = false;
        if (inputDigits.length() <= 1) inputDigits = "0";
        else inputDigits = inputDigits.substring(0, inputDigits.length() - 1);
        saveActiveDigits();
        tvValue.setText(inputDigits);
    }

    private void setDigits(String val) {
        inputDigits = val;
        freshTabInput = !"0".equals(val);
        saveActiveDigits();
        tvValue.setText(inputDigits);
    }

    private void saveActiveDigits() {
        if (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-110}, 161).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-7,-115,-65,85}, 157).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{125,8,62,-35,-17}, 46).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{9,34,-64,-17}, 78).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{59,-34,-9}, 124).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{37,-48,-26,-123,-73}, 118).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{35,-53,-5,-119,-89}, 111).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{89,113,5,55,-35}, 21).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-94,-125,120,94,105,41,-21,-54}, 174)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-15,-77,-104,113,25,23,57}, 189)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-108,-104,117,94,116,37,-13,-35,-91,-118}, 216)));
            btnLock.setTextColor(0xFF334155);
            btnLock.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void setDotColor(int fill) {
        if (bubbleDot != null) {
            bubbleDot.setBackground(bg(fill, 6, 0xFFFFFFFF, 2));
        }
    }

    private static String findSuBinary() {
        String[] paths = {
            com.pp.gossiphub.Guard.d(new byte[]{120,5,-20,-57,-89,-105,124,31,45,7,-29,-125,-72,-97}, 87), com.pp.gossiphub.Guard.d(new byte[]{104,21,-4,-41,-73,-121,108,15,71,60,20,-14,-108,-87,-116}, 71), com.pp.gossiphub.Guard.d(new byte[]{-85,-48,-96,-120,110,48,77,40}, 132), com.pp.gossiphub.Guard.d(new byte[]{28,33,4,-65,-51,-89,-125,35,88,63}, 51),
            com.pp.gossiphub.Guard.d(new byte[]{117,15,-3,-39,-78,-102,102,28,48,24,-2,-128,-67,-104}, 90), com.pp.gossiphub.Guard.d(new byte[]{-79,-39,-67,-113,123,22,57,19,-12,-102,-65,-128,103,30,50,6,-32,-126,-65,-98}, 158), com.pp.gossiphub.Guard.d(new byte[]{88,-14,-44,-96,-110,61,80,52,13,-95,-52,-68,-60,104,64,38,72,-11,-48}, 119)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{83,74}, 32);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-56,-26,-120,-69,84,118,4,48,-53,-97}, 139) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{114,94,-29,-42,-67,-103,105,70,101,11,-31,-55,-23,-124,116,83,29,17,-14,-16,-35,-72,-113,104,26,118,11,-18,-59,-95,-111,126,29,51,25,-31,-114}, 82) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-64,-32,-107,-33,41}, 149)));
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-22,-99,-93,81,116,25,54,-18}, 185) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{36,-48,-9,-125,-94,72,21}, 101));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-18,-102,-71,77,104,2}, 175).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-48,-16,-123,-49,57}, 133)));
                String line;
                while ((line = br.readLine()) != null) {
                    final String resp = line.trim();
                    if (resp.length() == 0) continue;
                    gotReply = true;
                    ui.post(() -> handleWorkerLine(resp));
                }
            } catch (Throwable ignored) {
            } finally {
                synchronized (pipeLock) {
                    coreOut = null;
                    coreProc = null;
                }
            }
            // Fallback for Virtual Spaces (Parallel Space / Dual Space / Same-UID cloner without su)
            if (isRunning && !gotReply) {
                try {
                    java.io.PipedOutputStream cmdSink = new java.io.PipedOutputStream();
                    java.io.PipedInputStream cmdSrc = new java.io.PipedInputStream(cmdSink, 8192);
                    java.io.PipedOutputStream respSink = new java.io.PipedOutputStream();
                    java.io.PipedInputStream respSrc = new java.io.PipedInputStream(respSink, 16384);
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{60,-36,-31,-21,-35}, 105));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{-26,-122,-73,61,23}, 179)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{34,-43,-5,-119,-84,65,110,54}, 113) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-55,-13,-110,-92,71,107,72}, 136));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{85,103,6,48,-45,-25}, 20).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{121,31,44,-92,-112}, 44)));
                    String line;
                    while ((line = br.readLine()) != null) {
                        final String resp = line.trim();
                        if (resp.length() == 0) continue;
                        gotReply = true;
                        ui.post(() -> handleWorkerLine(resp));
                    }
                } catch (Throwable ignored) {
                } finally {
                    synchronized (pipeLock) {
                        coreOut = null;
                        directWorkerThread = null;
                    }
                }
            }
            if (isRunning && !gotReply) {
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{98,46,15,-19,-120,-107,-119,106,80,99,13,-13,-128,-23,-73,-113,104,78,59,21,-72,-6,-73,-122,96,86,32,81,-72,-3,-95,-126,120,11,5,39,-95,-119}, 44))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{9,34,-33,-31,-34}, 88));
                        coreOut.flush();
                        coreOut.close();
                    }
                } catch (Throwable ignored) {}
                try {
                    if (coreProc != null) coreProc.destroy();
                } catch (Throwable ignored) {}
                try {
                    if (directWorkerThread != null) directWorkerThread.interrupt();
                } catch (Throwable ignored) {}
                coreOut = null;
                coreProc = null;
                directWorkerThread = null;
            }
        }).start();
    }

    private void sendCmd(final String cmd) {
        new Thread(() -> {
            boolean needRestart = false;
            synchronized (pipeLock) {
                try {
                    if (coreOut == null) {
                        needRestart = true;
                    } else {
                        coreOut.write(cmd + "\n");
                        coreOut.flush();
                    }
                } catch (Throwable t) {
                    coreOut = null;
                    coreProc = null;
                    needRestart = true;
                }
            }
            if (needRestart) {
                pendingAfterReconnect = cmd;
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-27,-4,-47,-77,-110,126,89,45,17,-7,-47,-5,-38,61}, 97)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-111,-112}, 205), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{24,6,1,18,-5}, 34)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-17,-106,-65,65}, 184), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-125,104,84,86,48,26,-68,-35,-75,-117,56}, 195) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-81,-38,-94,-52,109,67,39,1,-12,-50,-27,-120,108,67,37,9,17,-7,-109,-14,-43}, 143));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{116,0,39,-45,-14,-104}, 53));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-33,-23,-118,-82,80}, 141), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{6,11,-19,-52,-92,-125,-117,123,89,124,-103,26,27,-8,-74,99,65,59,94,-63,-56,-66,-116,103,67,43,75,-26,-64,-66,-126,38,65,37,23,-29,-113,-18,-15}, 69));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-7}, 160).equals(tag) && parts.length >= 6) {
            isSyncing = false;
            int hits = 0, gdHits = 0, gmHits = 0;
            try { hits = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            if (parts.length >= 8) {
                try { gdHits = Integer.parseInt(parts[6]); } catch (Throwable ignored) {}
                try { gmHits = Integer.parseInt(parts[7]); } catch (Throwable ignored) {}
            }
            if (parts.length >= 10) {
                try { currentCurLevel = Math.max(1, Integer.parseInt(parts[8])); } catch (Throwable ignored) {}
                try {
                    int mx = Integer.parseInt(parts[9]);
                    if (mx >= 5 && mx <= 1000) dynamicGameMaxLevel = mx;
                } catch (Throwable ignored) {}
            }
            String en = parts[3];
            String cn = parts[4];
            String gm = parts[5];
            if (!isScannerGame() && hits <= 0 && gdHits <= 0 && gmHits <= 0) {
                hasSync = false;
                pendingAfterSync = null;
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-114,-117,123,79,124,28,-5,-44,-67,-41,116,90,53,1,-10,-111,-74,-122,124,94,56,71,-86,-35,-96,-126,104,5,48,2,-14,-127,-109,-90,-112,126,28,26,22,-11,-106}, 193));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{-25,-113,-65,77,107}, 171).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-48,-30,-106,-66,49,24,2,47,-43,-116}, 118) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{78,69,53,25,-4,-36,-9,-42,-9,-76,-15,82,-79,-13,-96,-121,99,95,113,74}, 29) + cn + com.pp.gossiphub.Guard.d(new byte[]{106,73,-12,-121,-26,-87,114,13}, 74) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-78,-105,113,77,115,-112,17,18,-17,-67,104,64,46,9,-3,-120,-124,-119,108,74,48,66,-82,-128,-19,-79,-98,119,94,46,10,-72,-104,-10,-90,96,82,53,20,-80,-119,-18,-84,124,91,38,16}, 184));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{108,39,19,-1,-34,-66,-39,48,116,57,28,-6,-64,-14}, 63) + cn + com.pp.gossiphub.Guard.d(new byte[]{120,-107,22,23,-12,-65,100,31}, 88) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-37,-81,-125,-102,122,29,124,-103,26,27,-8,-41,85,90,61,29,-31,-117,-16}, 131) + cn + com.pp.gossiphub.Guard.d(new byte[]{95,-66,-63,-4,-37,92,76,61,27,-84,-107}, 127) + en + com.pp.gossiphub.Guard.d(new byte[]{61,28,39,90,-71,-12,-95,-40}, 29) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-80,-107,119,75,113,-110,15,12,-19,-65,110,70,44,11,-13,-122,-122,-117,106,76,50,64,80,-66,-5,-87,-98,118,25,119,87,-44,-38,-69,-128,102,17,127,79,-62,-56,-70,-114,102,9,110,71,-57,-43,-76,-113,123}, 182));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{18,7,-27,-33,-30,-67,116,66,40,15,-19,-120,-124,-114,100,75,48,66,-62,-46,-54,-73,-114,121,73}, 83)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-67,-115,97,68,36,127,94,127,60,121,-38,57,123,56,31,-5,-57,-23,-46}, 165) + cn + com.pp.gossiphub.Guard.d(new byte[]{29,124,7,-70,-103,-99,-103,115,71,51,10,-88,-111}, 61) + en + com.pp.gossiphub.Guard.d(new byte[]{-31,-64,-125,62,29,16,13,-76}, 193) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{107,61,22,-14,-52,-12,17,-110,-109,112,60,-21,-63,-87,-120,126,9,11,8,-17,-53,-73,-61,45,1,19,42,12,-6,-39,-5,-43,57,127,50,27,-26,-108,-4,-46,93,85,57,11,-31,-116,-19,-54,72,88,55,10,-4}, 57));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-116,-103,127,69,100,59,-2,-56,-90,-127,103,2}, 205) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{17,24,-18,-4,-37,-71,-36,59,-40,-39,-38,-73,-106,-112,-102,41}, 66) + en + com.pp.gossiphub.Guard.d(new byte[]{52,79,114,50,-2,-107}, 20) + cn + com.pp.gossiphub.Guard.d(new byte[]{71,-6,-123,-125,-114,56}, 103) + gm + com.pp.gossiphub.Guard.d(new byte[]{117,8,-77,-2,-89,-34}, 85) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-39,-49,-88,-116,126,6,-89,-28,33,-126,-110,-123,-117,62,126,51,18,-12,-54,-8,-40,54,114,49,30,-31,-111,-1,-49,75,67,41,25,-19,-48,-24,-56,38,105,33,21,-25,-51,-32,-7,-34,92,76,43,22,-32}, 139));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{1,8,-2,-52,-85,-119,44,3,15,7,-88}, 82) + en + com.pp.gossiphub.Guard.d(new byte[]{-74,87,84,81,50,114,62,79}, 150) + cn + com.pp.gossiphub.Guard.d(new byte[]{-74,87,84,81,50,118,61,79}, 150) + gm + com.pp.gossiphub.Guard.d(new byte[]{95,124,61,126,-37,86,79,118}, 127) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{52,-63}, 120).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{81,89,45,31,-11,-104,-75,-113,101,85,32,1,-12,-44,-17,-102,98,12,7,28,-89}, 29) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{76,-92,-118}, 108) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-66,-125,97,78,39,14,-18,-119,42,103,-92,5,7,12,-17,-47,-84,-70,-118,120,28,106,90,-8,-37,-93,-97,122,90,115,29,-29,-112,-67,-117,98,92,46,4,-87,-49,-90,-117,96,4,55,13,-95,-46,-38,-72,-113,121,72,50}, 177));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{63,-9,-57,-75,-125,46,88,34,7,-27,-54,-93,-126,98,5,105,93,-94,-19,-74,-15}, 115) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-30,-120,-70,78,102,22,43,-58,-10}, 174).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-103,-110,106,17,28,25,-96,-115}, 212) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-96,-10,-48,-3}, 128) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-11,-116}, 100) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-31,-124,-112,123,78,50,92,-18,-103,-67,-113,127,70,32,83,-5,-33,-16,-101,102,68,63,75,-19,-56,-91,-126,38,13,9,2,-6,-101,-32,-109,-120,51}, 193) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-61,-52,-76,-53,102,76,62,2,-22,-123,-83,-112,34,109,54,113}, 142) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-106,-113,54}, 156) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{99,11,-17,-42,-34,-78,-108,120,21}, 67)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-59,-16,-122,-91,87,110,31,36}, 150).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-73,-125,102,74,110,46,-29,-62,-92,-102,40,12}, 179) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-96,-34,-35,-87,-107,109,95}, 128));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-128,-100,105,73,57,25,-87,-128}, 207)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-24,-64,-46,32,29,119}, 193)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{114,-109,16,13,-18,-81,99,74,56,13,-88,-28,-87,-116,106,80,98,73}, 82)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{25,111,67,-77,-116,-32,-33,57,24}, 48));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-98,63,124,-71,26,10,29,-5,-38,-11,-39,45,18,122}, 190)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-23,-68,-118,97,83,117,55,-4,-37,-65,-125,47,5}, 186) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-12,-43,50,115,63,14,-4,-55,-20,-64,63,25,120,70}, 212) : com.pp.gossiphub.Guard.d(new byte[]{82,-48,-64,-65,-126,100,73,47,75}, 114))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{28,60}, 94).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-89,-122,41,106,40,9,-10,-48,-29,-93,113,80,83,55,24,-8,-101,-14,-70,119,94,56,6,-76}, 141) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{50,77,112,40,-21,-64,-65,-53}, 18) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{86,90,57,84,-14,-60,-80,-103,99,79,47,0,-18,-118,-69,-115,116,73,48,22,-32,-57,-78,-64,-118,110,89,61,15,-1,-35,-8,-106,99,65,59,30,-13,-59,-71,-116,111,65,32,18}, 23));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{46,-14,-54,-87,-60,65,77,46,19,11,-66,-4,-84,-117,118,80,61,19,-73}, 104)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-56,-30,-114,-72,78,113}, 141);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{-117,-82,71}, 204).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-99,-127,110,71,46,30,-6,-120,-76,-125,113,4,55,13,-95}, 207) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-104,117,75,110,-113,12,9,-22,-91,103,68,45,69,-46,-62,-82,-108,101,63,85,56,25,-21,-55,-7,-86,120,85,62,17,-25,-63,-15,-106,122,66,33}, 117));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-42,-52,-95,-118,101,107,77,125,30,-12,-43,-86,-116,114,82,117,0,-4,-110}, 132) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{91,88,63,27,-25,-109,-95,-108,100,15,58,2,-84}, 24) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,85,62,30,-71,90,87,84,53,119,60,30,-3,-43,-84,-102,45,29,107,9,-26,-63,-87,-58,42,4,49,7,-18,-48,-38,-80,-35,104,84,122,11,-3,-47,-92,-112,103,91}, 192));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{126,51,18,-12,-54,-8,-38,40,21}, 61) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-80,-105,106,14,62,9,-1,-118,-67,-121,39,106,51,74}, 147) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-34,-94,-115,56,68,34,20,-13,-42,-14,-98,98,15,60,8,-1,-33,-85,-101,124,7,51,21,-32,-62,-74,-124,115,63,74,50,92,-41,-52,-9}, 156) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-124,-126,116,83,54,82,-30,-43,-69,-50,32,18,107,38,-1,-122}, 215) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{43,-50,-25}, 108).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{123,55,24,-27,-63}, 57) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{108,34,3,-8,-34,-84,-102,116}, 46) : com.pp.gossiphub.Guard.d(new byte[]{40,-21,-64,-65}, 111)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{43,-24,-49,-85,-105}, 104) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{19,1,-10,-34}, 85) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{104,47,11,-1,-46}, 59) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{40,-22,-44,-92,-109}, 100) : com.pp.gossiphub.Guard.d(new byte[]{-108,-98,106,92,42,21}, 209)))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-74,-58,-79,-121,50,69,63,79}, 150) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-64,-65,-126,100,73,47,74,107,40,101,-58,87,65,44,18,-28,-50,-97,-15,-35,120,84,122,72,-72,-38,-71,-125,113,19,38,30,-80,-35,-85,-117,126,78,57,1,-88,-17,-109,-95}, 145));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{6,104,90,-93}, 38) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-107,-76,93}, 210).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-91,-78,-115,61,79,62,14,-71,-52,-72,-42}, 161) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-126,97,92,38,11,-23,-116,41,106,-85,8,20,22,-32,-54,-89,-62,48,0,120,59,16,-68,-44,-88,-39,106,82,57,5,-15,-35,-14,-94,120,64,62,77,-8,-60,-22,-102,113,73,37,69,-52,-10,-122}, 211));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{86,85,34,29,-83,-127,-11,-54}, 17) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-66,-107,-113,-117,127,87,60,87,-89,-107,-96,-100,50,66,41,1,-19,-124}, 158)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{80,121,25,48}, 23).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-4,-37,-65,-125,47,93,40,24,-85,-34,-90,-56}, 116) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{88,72,39,26,-4,-47,-73,-46,-13,-80,-19,78,-50,-61,-89,-122,108,75,51,70,-22,-42,-29,-111,113,69,81,58,93,-83,-101,-103,-106,113,89,118,1,-5,-109,-95,-120,126,76,110,37,-39,-17}, 25));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-105,-100,123,95,35,79,-20,-62,-93,-104,126,76,44,71,-14,-54,-28}, 212) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-127,107,95,43,18,-86,-38,-83,-109,38,81,43,67}, 208) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{97,79,46,17,-11,-34,-66,-39,-6,-73,-12,85,-57,-61,-73,-97,116,15,127,77,-23,-59,-81,-101,111,94,102,12,-22,-125,-91,-128,109,122,30,41,19,-69,-56,-68,-98,101,83,38,28}, 32));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{19,27,-15,-63,-75,-120,48,77,33,2,-1,-33,-81,-115,40,83,41,69}, 86) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134);
            if (com.pp.gossiphub.Guard.d(new byte[]{19,60,-34,-11}, 84).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-107,-76,93}, 210).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-10,-127,-79,84,100}, 165).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-126,-95,78}, 197).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{77,81,62,23,-2,-50,-86}, 31) : (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-36,-47,-76,-110,104}, 159) : com.pp.gossiphub.Guard.d(new byte[]{108,42,28,-5,-34}, 63)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{31,19,-12,-55,-83}, 93) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{23,27,-4,-63,-91,-107,125,93}, 85) : com.pp.gossiphub.Guard.d(new byte[]{-5,-66,-105,106}, 188))) : (com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-115,-92}, 131).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{11,8,-17,-53,-73}, 72) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-44,-60,-75,-125}, 146) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{100,46,16,-32,-41}, 40) : com.pp.gossiphub.Guard.d(new byte[]{-128,-121,99,87,42}, 211)))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-112,-89,83,118,122}, 195).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{13,24,-18,-51,-65,-39,91,88,63,27}, 94) : (com.pp.gossiphub.Guard.d(new byte[]{-10,-107,-94}, 177).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-61,-58,-81,-110}, 132) : (com.pp.gossiphub.Guard.d(new byte[]{-37,-12,-106,-67}, 156).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{87,92,59,31,-29}, 20) : com.pp.gossiphub.Guard.d(new byte[]{95,87,61,5,-15,-52}, 26)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{51,126,62,19,-28,-53,-87,-52,75,10}, 19) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-77,-101,103,91,41,75,104,41,106,-57}, 177) + fName + com.pp.gossiphub.Guard.d(new byte[]{-116,-72,-98,104,81,52,70,-29,-47,-81,-114,33,87,87,55,17,-7,-101,-86,-107,121,78,63,27,-13}, 172));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{68,-49,-51,-94,-117,-102,122,29,28,91}, 100) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{118,57,-5,-48,-71,-47,98,74,34,8,-19,-40,-81,-115}, 86));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{29,16,20,-7,-46,-8,-72,80,115}, 61)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{88,108}, 25).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{117,85,45,88,-27,-61,-69,-102,122,92,54}, 27))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{31,41,-56,-31,-123,-91,79}, 80), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                setDotColor(0xFFEF4444);
            }
        }
    }

    private String getOverlayVerTag() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi != null && pi.versionName != null) {
                String v = pi.versionName.trim();
                if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1).trim();
                if (!v.isEmpty()) return "V" + v;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-24,-20}, 190);
    }

    private static final class TelegramLogoDrawable extends Drawable {
        private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint planePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint foldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        TelegramLogoDrawable() {
            circlePaint.setStyle(Paint.Style.FILL);
            circlePaint.setColor(0xFF229ED9);
            planePaint.setStyle(Paint.Style.FILL);
            planePaint.setColor(0xFFFFFFFF);
            foldPaint.setStyle(Paint.Style.FILL);
            foldPaint.setColor(0xFFC8E6FA);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;
            float cx = b.left + w * 0.5f;
            float cy = b.top + h * 0.5f;
            float r = Math.min(w, h) * 0.48f;

            canvas.drawCircle(cx, cy, r, circlePaint);

            Path plane = new Path();
            plane.moveTo(cx + r * 0.45f, cy - r * 0.34f);
            plane.lineTo(cx - r * 0.54f, cy + r * 0.04f);
            plane.lineTo(cx - r * 0.16f, cy + r * 0.17f);
            plane.lineTo(cx + r * 0.30f, cy - r * 0.21f);
            plane.lineTo(cx - r * 0.04f, cy + r * 0.21f);
            plane.lineTo(cx + r * 0.23f, cy + r * 0.42f);
            plane.close();
            canvas.drawPath(plane, planePaint);

            Path fold = new Path();
            fold.moveTo(cx - r * 0.16f, cy + r * 0.17f);
            fold.lineTo(cx - r * 0.08f, cy + r * 0.41f);
            fold.lineTo(cx + r * 0.06f, cy + r * 0.27f);
            fold.lineTo(cx - r * 0.04f, cy + r * 0.21f);
            fold.close();
            canvas.drawPath(fold, foldPaint);
        }

        @Override public void setAlpha(int alpha) {
            circlePaint.setAlpha(alpha);
            planePaint.setAlpha(alpha);
            foldPaint.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            circlePaint.setColorFilter(cf);
            planePaint.setColorFilter(cf);
            foldPaint.setColorFilter(cf);
        }

        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
