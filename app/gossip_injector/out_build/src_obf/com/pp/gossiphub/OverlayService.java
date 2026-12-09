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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-48,-71,-122,103,90,34,25,-15,-35,-84,-126,126}, 183);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-5,-76,-119,106,81,39,86,-35,-43,-95,-112,126,66}, 188);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-108,125,69,49,16,-13,-46,-65,-108,99,1,41,2,-1,-40,-93,-103,96,70,52,7,-21,-47}, 125);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-67,-99,-4}, 142);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-95,-97,-2,-35,60}, 144);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{125,88,-73}, 73);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{104,76}, 90);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{35,1,96,95,-66}, 18);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-25,-61,34}, 212);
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
        return com.pp.gossiphub.Guard.d(new byte[]{30,-28,-55,-94,-115,115,78,44,16}, 108).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-51,-79,-98,119,94,46,87,-16,-34,-94}, 67).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{79,35,11,-26,-37,-92,-108,112,77,48,7,-13}, 44).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,124,44,21,-52,-53,-92,-127,105,65,107,39,-21,-61,-82,-109,-68,108,72,53,8,-1,-53}, 178).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{74,58,30,-10,-47,-85,-114,107,79,37,45}, 41).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{44,1,-32,-126,-90,-109,122,92,34,20,-4,-48,-94,-123,47,67,77,39,13,-24,-44,-73,-112,118,82,36}, 79).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-76,-118,108,75,33,50}, 196).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,124,66,36,71,-30,-58,-85}, 144).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-81,-104,104,79,40,8,-31,-53,-76,-116}, 203).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-15,-44,-71,-106,60,85,34,14,-23,-62,-94,-113,101,94,38}, 26).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-63,-86,-105,112,75,49,8,30,-20,-33,-77,-119}, 166).equalsIgnoreCase(activeGameId);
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
        if (isDragonDownMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{79,46,34,-16,-45,-86,-90,116,94,53}, 63), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-23,-52,-95,-114,85,64,44}, 142)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{20,-13,-36,-75,-80,103,73}, 115))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{92,44,26,-18,-64,-84,-127,103,125,38,1,18,-5}, 42), com.pp.gossiphub.Guard.d(new byte[]{18,-5,-64,-95,-104,96,71,47,31,-18,-60,-72}, 117));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{91,52,9,-22,-47,-89,-98,116,70,49,29,-29}, 60);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-43,-78,-87,97,93,39,30,-12}, 122)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-54,-83,-122,111,118,60,14,-14,-55,-95}, 173))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-64,-80,-122,122,84,56,21,-21,-15,-86,-115,102,79,22,28,-18,-46,-87,-127}, 182), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{117,41,6,-17,-58,-74,-63,72,118,74}, 39)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{1,9,-31,-16,-51,-3,-65,105,79,48,11,-14,-60}, 66)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-81,-123,107,78,54,88,-38,-33,-69,-111,97,18,5,9,-20,-63,-94,-126}, 190)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-93,-121,40,109,39,8}, 171)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{32,-15,-61,-90,-113,-111,62,121,51,12,-12}, 100)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{15,8,-11,-42,-83,-109,34,105,33,45,28,-14,-50}, 72) : activeGameId)))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{66,37,14,-25,-2,-80,-76,-103}, 37)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{50,21,-2,-41,-114,-128,100,73}, 85))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{4,-12,-62,-90,-120,100,73,47,53,-18,-55,-86,-125,90,84,40,5}, 114), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-82,-108,121,82,61,3,-72,-35,-67,-121}, 96)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{59,24,-5,-101,-122,-110,107,118,49,2,-25,-61,-85,-59,73,65,41,8,-11,-26,-74,-106,107,82,37,45}, 88)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{5,-22,-55,-19,-113,120,83,75,59,15,-27,-49,-69,-98,54,84,36,12,-28,-57,-67,-100,121,65,43,31}, 102)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{17,-2,-35,-31,-98,100,66,101,0,-24,-59}, 114)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-86,-56,98,69,46,7,-81,-60,-51,-65,-102,115,85,62,22,-17,-39}, 137)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-88,-123,100,6,42,3,-9,-61,-90,-123,96,77,90,45,83,-5,-44,-87,-118,113,71,62,20,-26,-47,-67,-125}, 203) : "")))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{42,3,-8,-39,-96,-104,111,71,55,6,-20,-48}, 77) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-10,-95,-128,119,83,41,43,7,-67,-3,-73,-97,107,76}, 165), com.pp.gossiphub.Guard.d(new byte[]{-55,-41,-74,-59,109,77,54,4,-25,-19,-41,-87,-123,59,76,60,10,-2,-48,-68,-105,114,70,56,31,-31,-114,-85,-115,98,70,44,12,-87}, 136));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-85,127,90,33,47,-29,-57,-82}, 182), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-45,-72,-107,122,94}, 58), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{19,58,13,-18,-43,-76,-108,57,106,50,7,-32,-35,-95,-105,117}, 64), com.pp.gossiphub.Guard.d(new byte[]{6,25,-15,-46,-95,-108,48,67,33,10,-84,-62,-92,-55,124,72,102,53,-44,-125,-114,-87,80,63,88,52,14,-24,-50,-9}, 86));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{88,112,0,44,-41,-29,-126}, 22).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{34,-31,-62,-81,-86,-112,105,28,116,90,-40,-37,-76,-109,102,71,115,48,-3,-33,-84,-123,104,72}, 99),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{3,1,17,-16,-40,-72,-37,117,75,120,4,-13,-58,-89,-102,125,95,112,29,-21,-37,-93,-128,111,77,104,5,-1,-123,-123,-121,111,72,46,113}, 65) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{34,5,-18,-57,-98,-119,-101}, 69), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-114,115}, 204), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-84,-125,123,67,53,28,-47,-52,-72}, 181), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-51,-67,-107,103,81,45,12,-20,-2,-92,-66,-121,110}, 169), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,97,93,37,23}, 215), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-71,-74,109,95,54,12,-10,-58,-90}, 171), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-91,69,126}, 174).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{59,-30,-44,-77,-127,113,2,12,1,22,-16,-55,-71,-107,123,87,59,18}, 104), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{64,68,55,19,-27,-43,-17,-68,104,93,62,3,-5,-51,-93,-58,45}, 21) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{125,123,23,-8,-42,-77,-105,97,91,33,11,-79,-47,-65,-98,45,89,59,14,-24,-36,-94,-58,108,87,99,16,-28,-47,-54,-73,-113,121,95,116,89,-56,-37,-77,-108,103,86,114,30,-32,-54,-96,-51,92,123,106,37,-64,-9,-26,-111,107,3,55,17,-28,-2,-54,-72,-46}, 60));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{89,93,48,23,-1,-61,-86,-50,72,84,59,3,-5,-51,-93,-58,42,4,17,7,-9,-49,-44,-69,-103}, 21),
                                    com.pp.gossiphub.Guard.d(new byte[]{-119,-124,101,64,55,16,-94,-57,-81,-83,-34}, 200) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-66,-54,-67,-120,58,75,61,1,-7,-34,-79,-105,50,94,34,79,-21,-43,-68,-126,120,76,44,73}, 158));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{17,106}, 43) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-19,-119,-77,75}, 190).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{56,31,-16,-39,-124,-109,125}, 95))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-50,-87,-118,99,122,45,7}, 169))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{35,-54,-6,-118,-83,70,111,53}, 112) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{36,12,56,-33,-21,-118,-96}, 46));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{-1,-33,-119,-100,122,89}, 152), com.pp.gossiphub.Guard.d(new byte[]{-28,-125,-46,93,120,31,78,-34,-55,-71,-100,96,75,34}, 180), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-104,-113,107,78}, 137))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{18,49,-96,-45,-10,-115}, 66))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{60,-39,-38,-37,-72,-27,-77,-108,112,74}, 28))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-16,-93,70,125}, 146))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-118,43,104,-91,6,23,1,-30,-58,-72}, 170))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-23,-92,79,118,101}, 139) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{14,28,-14,-34,-74,-39,74,82,37,1,-5,-63,-73,-107,49}, 94)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-13,-66,89,96}, 149));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{120,19,39,-53,-119,-24,-53}, 43), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{113,27,58,-52,-17,-125}, 48)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-104,123,81,48,6,-8,-34,-88,-50,121,67,107}, 184) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-7,-40,59}, 215));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-81,-101,111,94}, 140)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{96,43,31,-13,-113,-113,-127,96}, 51)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-115,-89,83,103,102}, 164));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-51}, 191), com.pp.gossiphub.Guard.d(new byte[]{114,86,-75}, 71), com.pp.gossiphub.Guard.d(new byte[]{85,-78,-109}, 108), com.pp.gossiphub.Guard.d(new byte[]{-118,-30,-58,37}, 184), com.pp.gossiphub.Guard.d(new byte[]{-7,-37,58,25}, 204), com.pp.gossiphub.Guard.d(new byte[]{18,114,81,-80,-81}, 35) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-4,-84,-117,118,64,120,50,-8,-48,-90,-108,107}, 189)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{81,121,13,63,-43}, 29).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-120,-122,116,68,44,127,19,-24,-49,-81,-38,123,93,119,23,-31,-108,-65,-105,112,67,59,78,-68,-115}, 196)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-20,-90,-109,99,87,100,2,-94,-41,-95,-77,-105,121,28,23,31,-17,-35,-69,-42,61,5,115,95,-79}, 169) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-13,-68,-124,59,118,47,86,-73}, 190) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{99,11,-17,-128}, 67) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{82,75,114}, 30) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-82,-55,-93,-114,121,71,111,19,-90,-64,-68,-118,113,85,96,-67,-2,63,-100,-119,-101,119,95,50,76,-75,-8,-91,-36,49,1,111,67,-83}, 142) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-82,-62,-94,-121,115,9,47,8,-29,-42,-28,-106,114,1,52,48,94,-47,-54,-11}, 142) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-61,-22,-102,-78,64,110,28,44,-60,-37}, 144) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{57,-52,-6,-111,-93}, 106).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{126,52,13,-3,-59,-10,-60,52,30,114,72,-87,-106,-9,-44,53,18}, 59)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{36,-18,-21,-37,-81,-36,72,95,43,14,-14,-106,-106,-101,122,92,113,6,-18,-62,-72,-119,43,2,120,72,-86,-122,-4,-35,58,27,120,89,70,-73}, 97));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-25,-56,-75,-111,109,77,37,65,-45,-6,-52,-85,-103,59,28,121,58,-8,-41,-89,-112,51,113,62,25,-31,-35,-29,-62,37}, 105));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{28,43,-33,-6,-114,-75,75,103,8,53,-47,-40}, 79) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{34,-63,-18}, 101).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-90,80,102,25}, 165).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-104}, 151).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{123,19,57,-55,-3,-128}, 62).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-77,-98,112,23,32,20,-8,-58,-73,-47,56}, 187) + qv + com.pp.gossiphub.Guard.d(new byte[]{5,107,11,-7,-40,-85,-113,96,64,99,-128,1,2,-97,-118,-108,108,1,122,69,-91,-105,-30,-59,36,19,59,2,-80,-36,-81,-117,105,88,62,73,-23,-55,-78,-116,41,65,35,15}, 44));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-108,-93,81,88}, 199) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-26,-120,-92}, 154) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{55,-33,-17,-99,-69}, 123).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{112,30,63,-36,-6,-110,-83,71,102,53}, 50) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{36,-45,-25,-126,-74}, 119).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-6,-119,-65,92,98,18,10}, 188) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{40,67,-18,-30,-107,-67,88,104}, 84));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-49,-6,-126,-93,95,97,63}, 137) + sv + com.pp.gossiphub.Guard.d(new byte[]{91,119,25,-41,-26,-112,-73,69}, 39));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{63,-54,-14,-109,-81,81,79}, 121) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-64,-21,-122}, 188) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-19,-104,-84,77,125,3,25}, 171) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-73,-37,117}, 203) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{46,-20,-34,-65,-99,34,23,16,20,-25,-57}, 125)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-98,-110,119,65,33,1,-9,-62,-16,-88,123,68,40,14}, 216)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{93,88,109,60,121,59,26,-13}, 191));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{24,27,-12,-45,-90,-121,51,98,48,5,-4,-53,-87}, 89)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-109,103,79,96,15,46,-67,-16,-109,-86,57,89,39,6,-75,-64,-68,-46,114,95,33,26,-28,-62,-66,-113,39}, 196));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{118,40,18,-8,-107,-124,-93,50,125,24,63}, 57), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{50,-4,-64,-67,-120}, 113), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{29,57,-61,-5,-107,-88,93,115,9,49,-59,-13}, 78));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-118,-97,125,71,106,32,-20,-42,-90,-62,114,84,80,46,13,-7,-33}, 203)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{36,-15,-41,-83,-52,68,109,87,43,25,-69,-55,-83,-105,103,70,48,16}, 101)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-60,-47,-73,-115,44,116,94,46,93,-17,-49,-75,-119,104,82,50}, 133) : com.pp.gossiphub.Guard.d(new byte[]{18,59,-79,-15,-70,-102,98,12,27,6,-24,-47,-25,-107,113,75,51,18,-28,-60}, 83)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{24,13,-29,-39,-8,-78,122,64,52,80,-64,-32,-19,14,-117,-120,105,60,-26,-42,-27,-122,118,64,35,12,26,-66,-55,-77,-37,105,77,55,7}, 89)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{61,-18,-50,-74,-43,83,68,60,2,-10,-110,-98,-66,47,-52,-51,-50,-85,-2,-88,-104,39,68,48,6,-31,-50,-92,-64,-117,113,29,47,15,-11,-55}, 124)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{118,35,1,-5,-98,-122,-112,96,15,1,35,-84,73,74,75,40,115,39,21,-92,-63,-73,-125,98,115,91,125,8,-12,-102,-86,-116,120,70}, 55) : com.pp.gossiphub.Guard.d(new byte[]{108,5,75,-59,-25,-24,5,-122,-121,100,55,-29,-47,-32,-67,-117,127,94,55,31,-71,-52,-72,-42,102,64,60,2}, 45)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-3,-67,-119,110,78,115,72,-44,-57,-93,-127}, 174);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-52,-50,-72,-103,127,0,121,44,-30,-60,-73,-101}, 159);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-127,-127,117,74,42,87,-84,-19,-85,-102,124}, 210);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{45,-40,-24,-124,-87,73,125,18,50,-23}, 126) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-80,-121}, 144) + ms + com.pp.gossiphub.Guard.d(new byte[]{-95,-104,35}, 204));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{85,102,6,62,-60,-18,-98,-111}, 20) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{41,-14,-46,-86,-55,69,75,51,5,95,-47,-13}, 104)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-45,-79,-117,46,100,40,18,26}, 135)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{110,59,25,-29,-122,-114,-101,97,81,35,69,-53,-19}, 47)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{40,-3,-45,-87,-56,64,81,43,23,-27}, 105)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{98,55,21,-17,-78,-22,-68,-116,59,117,23}, 35)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{51,-28,-60,-96,-61,89,77,59}, 114)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-128,-56,72,104}, 170)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{123,16,88,-42,-61,-95,-101,51,98,61,17,-10}, 58)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{38,-38,-28,-122,-94,109,0,51,94,-15,-100,-73,-38}, 118));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{38,-38,-28,-122,-94,109}, 118) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{108,39,19,-1,-46,-76,-98,56,91,63,3,-15,-109,-75,-112,125,74,110,9,-19,-33,-85,-57,38,9}, 63));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{2,55,-43,-17,-32,-104,-76,82,127}, 67));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{6,-17,-20,-51,-76,-116,115,91,43,26,-8,-60}, 97).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-81,-68,-107,120,72,51,19,-19}, 161).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{76,38,12,-29,-40,-87,-101,125,78,53,0,-10}, 47).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{9,-5,-47,-73,-110,106,73,42,12,-28,-46}, 106).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{86,44,10,-23,-61,-84}, 38).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-10,-61,-79,-120,97,67,40,4,-3,-57}, 146).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{68,-92}, 117);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{123,89,-72,-105,-10}, 74);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{17,126}, 40);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{41,15}, 27);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{12,7,-13,-33,-5,-69,117,84}, 95)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-70,-101,-8}, 131);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-75,-81,-114,-19,-52}, 128);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-78,-109,-16}, 139);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-105,-15}, 165);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{40,-29,-41,-69,-41,87,89,56}, 123)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{38,-49,-45,-6}, 97));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{101,66,-93}, 92);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{101,67,-94,-127,-32,-33}, 84);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-86,-119,-24}, 123);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{66,-70}, 112);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{31,18,-28,-54,-24,-90,106,73}, 76)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-125,-32}, 186);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96}, 20);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{75,-83,-121}, 121);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-65,-103}, 141);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{109,36,18,-8,-102,-104,-108,123}, 62)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{18,115}, 43);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-25,-63,32,31,126}, 210);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{13,107,74,-87}, 60);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-73,-111}, 133);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-67,-115,97,1,1,51,18}, 165)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-126,-85,79,102}, 197));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-107,-11,-44}, 166);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-2,-38,57,24,119}, 203);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{84,79,-82}, 96);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{75,-83}, 121);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-20,-53,42}, 158);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{20,31,-21,-57,-29,-93,109,76}, 71)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-16,-102,-74,64,118,9}, 181));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62}, 208);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{39,5,100,67,-94,-127}, 22);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{46,10,105,72}, 27);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{30,126}, 44);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-128,-117,127,83,111,47,-31,-64}, 211)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-57,-87,-120,96,71,55,11,-17,-57,-97,-86,-110,60}, 137) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{23,118,89}, 57));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{11,35,-45,-31,-113}, 71).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-47}, 194), com.pp.gossiphub.Guard.d(new byte[]{73,-81}, 123), com.pp.gossiphub.Guard.d(new byte[]{84,-80}, 97), com.pp.gossiphub.Guard.d(new byte[]{95,-78}, 104), com.pp.gossiphub.Guard.d(new byte[]{-95,-121}, 152), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,96}, 54), com.pp.gossiphub.Guard.d(new byte[]{99,90}, 80), com.pp.gossiphub.Guard.d(new byte[]{-108,-12}, 162), com.pp.gossiphub.Guard.d(new byte[]{34,2,97}, 19), com.pp.gossiphub.Guard.d(new byte[]{5,97,71}, 52), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{20,116,83,-78}, 37), com.pp.gossiphub.Guard.d(new byte[]{22,114,81,-80}, 35), com.pp.gossiphub.Guard.d(new byte[]{100,64,-92,-125,-30}, 86), com.pp.gossiphub.Guard.d(new byte[]{107,73,-88,-121,-26,-59}, 90), com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86,-119,-24}, 61), com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118,-23,-56,39}, 93) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{112,80}, 65), com.pp.gossiphub.Guard.d(new byte[]{20,112}, 38), com.pp.gossiphub.Guard.d(new byte[]{74,-82}, 127), com.pp.gossiphub.Guard.d(new byte[]{-11,-46}, 204), com.pp.gossiphub.Guard.d(new byte[]{70,-90,-126}, 116), com.pp.gossiphub.Guard.d(new byte[]{84,-75,-110}, 109) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{112,80,79,-82}, 65), com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126,-31}, 116), com.pp.gossiphub.Guard.d(new byte[]{-104,-4,-40,55,22}, 170), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61,28,123,90}, 207), com.pp.gossiphub.Guard.d(new byte[]{106,78,-83,-116,-21,-54}, 95), com.pp.gossiphub.Guard.d(new byte[]{88,-71,-90,-121,-28,-59}, 97) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{9,37,-49,-5,-113,-66}, 76).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-32,-33}, 177), com.pp.gossiphub.Guard.d(new byte[]{-15,-41,49}, 195), com.pp.gossiphub.Guard.d(new byte[]{-122,-30,-63}, 179), com.pp.gossiphub.Guard.d(new byte[]{-67,-102,-5}, 132), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33,62}, 177), com.pp.gossiphub.Guard.d(new byte[]{-4,-35,58,27}, 197) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52}, 198), com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70}, 25), com.pp.gossiphub.Guard.d(new byte[]{30,122,89,-72}, 43), com.pp.gossiphub.Guard.d(new byte[]{37,3,101,68,-93}, 23), com.pp.gossiphub.Guard.d(new byte[]{-118,-21,-56,41,22}, 179) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{62,-41,-5,-110}, 121).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{73,-85,-118,-23}, 124), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-37,58,25}, 173), com.pp.gossiphub.Guard.d(new byte[]{-70,-102,-7,-40,55,22}, 139), com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-24,-57,38,5}, 154), com.pp.gossiphub.Guard.d(new byte[]{-9,-43,52,19,114,81,-80}, 198), com.pp.gossiphub.Guard.d(new byte[]{-14,-45,48,17,126,95,-68}, 203) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{80,122,22,32,-42,-23}, 21).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{123,93}, 78), com.pp.gossiphub.Guard.d(new byte[]{87,-75,-108}, 102), com.pp.gossiphub.Guard.d(new byte[]{-1,-39,59}, 205), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,63}, 209), com.pp.gossiphub.Guard.d(new byte[]{124,93,-70}, 69), com.pp.gossiphub.Guard.d(new byte[]{7,100,69,-94}, 62) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-65,-99,-4}, 142), com.pp.gossiphub.Guard.d(new byte[]{-120,-20,-53}, 189), com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98,-3}, 112), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121,-26}, 121), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-107,-12,-45}, 103), com.pp.gossiphub.Guard.d(new byte[]{-96,-128,-1,-34,61,28}, 145) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-52,-27,-123,-84}, 139).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{87,-79,-112,-113}, 98), com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-38,57,24}, 172), com.pp.gossiphub.Guard.d(new byte[]{91,-71,-104,-9,-42,53}, 106), com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23,-56,39,6}, 155), com.pp.gossiphub.Guard.d(new byte[]{-96,-127,-18,-49,44,13}, 153) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{34,-56,-32,-106,-92,91}, 103).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{1,122}, 48), com.pp.gossiphub.Guard.d(new byte[]{-120,-20}, 189), com.pp.gossiphub.Guard.d(new byte[]{15,108}, 54), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-118}, 124), com.pp.gossiphub.Guard.d(new byte[]{7,100,69}, 62) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{33,7}, 19), com.pp.gossiphub.Guard.d(new byte[]{105,71,-90}, 88), com.pp.gossiphub.Guard.d(new byte[]{-99,-5,-35}, 175), com.pp.gossiphub.Guard.d(new byte[]{66,-90,-123}, 119), com.pp.gossiphub.Guard.d(new byte[]{35,1,96,95}, 18), com.pp.gossiphub.Guard.d(new byte[]{-31,-50,47,12}, 216) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{10,35,-57,-18}, 77).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34,61}, 176), com.pp.gossiphub.Guard.d(new byte[]{28,120,87,-74}, 41), com.pp.gossiphub.Guard.d(new byte[]{9,111,73,-88,-121}, 59), com.pp.gossiphub.Guard.d(new byte[]{-23,-57,38,5,100,67}, 216), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,63,30,125,92}, 209), com.pp.gossiphub.Guard.d(new byte[]{76,-83,-118,-21,-56,41}, 117) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{92,118,18,36,-46,-19}, 25).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,91}, 76), com.pp.gossiphub.Guard.d(new byte[]{-31,-57}, 211), com.pp.gossiphub.Guard.d(new byte[]{-91,-97}, 144), com.pp.gossiphub.Guard.d(new byte[]{-80,-111}, 137), com.pp.gossiphub.Guard.d(new byte[]{-112,-12,-48}, 162), com.pp.gossiphub.Guard.d(new byte[]{16,113,94}, 41) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-61}, 181), com.pp.gossiphub.Guard.d(new byte[]{-119,-21,-54}, 188), com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41}, 138), com.pp.gossiphub.Guard.d(new byte[]{14,106,73,-88}, 59), com.pp.gossiphub.Guard.d(new byte[]{3,101,95,-66,-99}, 49), com.pp.gossiphub.Guard.d(new byte[]{18,114,81,-80,-81,-114}, 35) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{112,7,51,-42,-38}, 35).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125}, 117), com.pp.gossiphub.Guard.d(new byte[]{8,104,71,-90}, 57), com.pp.gossiphub.Guard.d(new byte[]{47,9,104,71}, 26), com.pp.gossiphub.Guard.d(new byte[]{76,-84,-117,-22,-55}, 125), com.pp.gossiphub.Guard.d(new byte[]{-94,-122,-27,-60,35}, 151), com.pp.gossiphub.Guard.d(new byte[]{101,67,-94,-127,-32,-33}, 84) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70}, 25), com.pp.gossiphub.Guard.d(new byte[]{-84,-120,-25,-58}, 153), com.pp.gossiphub.Guard.d(new byte[]{-14,-22,-50,45,12}, 192), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-43,52,19,114}, 167), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33,62,29,124}, 177), com.pp.gossiphub.Guard.d(new byte[]{92,-68,-101,-6,-39,56,23}, 109) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{6,37,50}, 65).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{84,79,-82}, 96), com.pp.gossiphub.Guard.d(new byte[]{-101,-7,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{-71,-105,-10,-43,52}, 136), com.pp.gossiphub.Guard.d(new byte[]{14,110,77,-84,-117,-22}, 63), com.pp.gossiphub.Guard.d(new byte[]{-128,-28,-61,34,1,96}, 181), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33,0,127,94}, 180) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,123,90}, 44), com.pp.gossiphub.Guard.d(new byte[]{67,-65,-98}, 112), com.pp.gossiphub.Guard.d(new byte[]{-2,-38,57}, 203), com.pp.gossiphub.Guard.d(new byte[]{42,11,104}, 19), com.pp.gossiphub.Guard.d(new byte[]{-85,-115,-20,-53}, 158), com.pp.gossiphub.Guard.d(new byte[]{88,-72,-105,-10,-43}, 105) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-10,-97,-93,74}, 177).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{13,44,-59}, 74).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{84,114,0,48,-40}, 24).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{21,32,-42,-11,-121}, 70).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{46,-51,-22}, 105).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-99,-81,69}, 141).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-11,-128,-74,85,103}, 166).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{110,4,54,58,-46}, 34).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-8,-106,-92,84,124,111,70,-64,-19,-109,-54}, 180) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-39,-70,-102,119,88,114,61,-26,-127}, 152)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-3,-106,-76,83}, 186).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{114,31,38,-64,-2}, 49));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{31,13,-20,-41,-93,-39,91,88,63,27,-25}, 94)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{125,1,46,-57,-18,-98,-70,40,8,102,36,-55,-18,-115}, 47));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{102,54,21,-24,-38,-30,-77,111,124,85,56,8,-24}, 39)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-104,-73}, 150).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-100,-69,95,99,111,65,-83,-17,-118,-71,65}, 180));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-16,-96,-97,98,84,108,40,-27,-64,-90,-108}, 177)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-8,-110,-66,72,126,1}, 189).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-57,-12,-100,-49,66,104,26,46,-58}, 115));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-123,120,74,114,55,-27,-54,-94}, 183)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{86,124,29,34,-60,-113,-31,-51,95,104,5,59,-51}, 20));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-44,-60,-93,-98,104,16,13,1,-30,-33,-65}, 149)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-125,-89,77,117,102,38,-53,-22,-116,-78}, 171));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{82,66,33,28,-10,-114,-114,-125,98,68,58}, 19)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{63,-41,-3,-123,-79,76}, 122).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-53,-12,-121,-77,32,76,107,15,59,-34}, 101));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{11,25,-8,-53,-65,-59,87,86,48,6,-27}, 74)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{103,17,59,-47,-12,-16,-2,-70,89,118,9}, 36));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-11,-93,-126,125,73,111,41,-24,-63,-72}, 180)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-105,-77,79}, 160));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{101,51,18,-19,-39,-97,-99,-110,117,85,41}, 36)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{13,53,-43,-23,-7,-41,55,122,28,34,-42,-31}, 93));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-30,-78,-111,108,102,30,17,21,-19,-33,-86}, 163)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-109,-76,73,109,29,37,-59}, 189));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{50,-30,-63,-68,-106,46,111,35,4,-7,-35,-83,-107,117}, 115)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{127,24,58,-47}, 56).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-60,-29,-121,-69}, 108));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{43,-7,-40,-85,-97,37,103,44,11,-17,-45}, 106)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{32,-54,-26,-112,-90,89}, 101).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-25,-109,-68,89,97,15}, 148));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{121,39,6,-7,-51,-13,-95,101,81,34,7,-29,-51}, 56)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-112,-77,88,103}, 215));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-54,-38,-71,-124,126,6,2,1,-18,-47}, 139)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-113,-106,-80,78}, 161));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{112,32,31,-30,-44,-20,-88,101,64,38,20}, 49)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{31,46,-40,-1,-115}, 76).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-125,-73,82,102,98,71,-96,-35,-15,-100,-82,95,26,26,55,-34,-8,-11,-74,92,125,2,36}, 167));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{108,60,27,-26,-48,-24,-76,99,87,50,6}, 45)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{22,53,-62,-3,-19,-60,88,107,15,45,-89,-102,-8,-48,51,18,104}, 81));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{14,30,-3,-64,-78,-54,78,77,42,21}, 79)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{33,-51,-25,-109,-89,-90,62,21,15,58,-36,-4,-8,-53,43,6,100,67,-69}, 100));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-47,-91,-37,95,87,61,5,-15,-52}, 96)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{43,-61,-13,-127,-81}, 103).equals(kind)) {
            label = (isRocketHit() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-23,-83,-103,112,83}, 186) : com.pp.gossiphub.Guard.d(new byte[]{24,22,-28,-44,-68}, 84);
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-117,111,83}, 164) : com.pp.gossiphub.Guard.d(new byte[]{-109,-113,-100,117,88,40,8}, 193);
            color = com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{46,-57,-21,-126}, 105).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{102,43,10,-20,-46}, 37); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-99,-71,83,103,19,42}, 216).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-50,-46,-93,-119}, 136); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{44,-30,-61,-72,-98}, 110); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-73,-109,111}, 160); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-102,-84,90,101}, 161).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{65,68,34,8,-21}, 18); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{0,3,-24,-41}, 71); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{3,48,23,-13,-49}, 64); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-124,-78,-72,71}, 131).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{107,51,23,-21,-105,-7,-43,88,90,36,20,-29}, 59); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{18,0,-31,-34,-72,-114,120,90}, 80); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{23,28,-5,-33,-93}, 84); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{0,6,-16,-35,-90,-128,108}, 83); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-128,-125,104,87}, 199); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{120,53,16,-10,-60}, 59); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-115,-75,80,96}, 169).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{99,42,28,-5,-55,-21,-87,102,65,41}, 48); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-97,-78,91}, 216).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{80,83,56,7}, 23); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{50,-8,-48,-90,-108,107}, 119); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{114,27,63,-42}, 53).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-35,-46,-75,-107,105}, 158); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{23,10,-29,-34}, 80); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{97,45,7,-13,-57,-58}, 36); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-102,-72,87}, 182), com.pp.gossiphub.Guard.d(new byte[]{24,21,-16,-42,-92}, 91) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-53,-18,-121}, 140), com.pp.gossiphub.Guard.d(new byte[]{65,93,50,27,-22,-38,-66}, 19) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-54,-32,-110,-90,78}, 134), com.pp.gossiphub.Guard.d(new byte[]{-25,-89,-109,118,85}, 180) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-70,81}, 184), com.pp.gossiphub.Guard.d(new byte[]{117,58,29,-3,-63}, 54) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-119,-71,77,112}, 142), com.pp.gossiphub.Guard.d(new byte[]{87,69,42,2}, 17) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-39,-8,-111}, 158), com.pp.gossiphub.Guard.d(new byte[]{-49,-61,-92,-103,125}, 141) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{39,-49,-1,-115,-85}, 107), com.pp.gossiphub.Guard.d(new byte[]{-22,-96,-110,102,78}, 166) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160), com.pp.gossiphub.Guard.d(new byte[]{50,-1,-58,-96,-98}, 113) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{13,41,-61,-9,-125,-70}, 72), com.pp.gossiphub.Guard.d(new byte[]{-41,-42,-80,-122,101}, 132) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{103,122,19}, 32), com.pp.gossiphub.Guard.d(new byte[]{35,-26,-49,-78}, 100) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-98,-94,74}, 138), com.pp.gossiphub.Guard.d(new byte[]{-23,-95,-107,103,77}, 165) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130), com.pp.gossiphub.Guard.d(new byte[]{-13,-96,-121,99,95}, 176) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{23,63,-43,-3,-119,-76}, 82), com.pp.gossiphub.Guard.d(new byte[]{-19,-75,-107,105,25,119,87,-38,-36,-94,-106,97}, 189) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{20,55,-36}, 83), com.pp.gossiphub.Guard.d(new byte[]{-8,-74,-105,100,66,48,6,-32}, 186) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,32,-46,-26,-114}, 70), com.pp.gossiphub.Guard.d(new byte[]{22,16,-30,-59,-92}, 69) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,119,27,50}, 25), com.pp.gossiphub.Guard.d(new byte[]{-110,-97,102,64,62}, 209) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{91,115,25,41,-35,-32}, 30), com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-111,98,71,35,13}, 178) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-106,-65}, 180), com.pp.gossiphub.Guard.d(new byte[]{95,82,59,6}, 24) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{35,-53,-5,-119,-89}, 111), com.pp.gossiphub.Guard.d(new byte[]{97,37,17,-24,-53}, 50) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127), com.pp.gossiphub.Guard.d(new byte[]{-2,-76,-100,106,80,47}, 187) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120), com.pp.gossiphub.Guard.d(new byte[]{14,3,-30,-60,-70}, 77) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,60,-54,-31,-109}, 90), com.pp.gossiphub.Guard.d(new byte[]{79,94,40,15,-3,-105,-107,-102,125,93}, 28) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{95,114,27}, 24), com.pp.gossiphub.Guard.d(new byte[]{16,19,-8,-57}, 87) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,52,-58,-22,-126}, 82), com.pp.gossiphub.Guard.d(new byte[]{59,-13,-61,-79,-97}, 119) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57), com.pp.gossiphub.Guard.d(new byte[]{53,-6,-35,-67,-127}, 118) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-90,66,116,2,61}, 201), com.pp.gossiphub.Guard.d(new byte[]{-113,-121,109,85,33,28}, 202) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-89,76}, 195), com.pp.gossiphub.Guard.d(new byte[]{126,61,26,-27}, 57) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-122,-84,94,98,10}, 202), com.pp.gossiphub.Guard.d(new byte[]{-125,-117,123,73,39}, 207) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-94,-118,96,71,55,7,-27}, 168));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{104,71,9,25,-4,-61,-115,-99,121,76}, 24), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{89,61,13,-26,-54,-79,-116,92,74,40,4,26,-63,-33,-87,-103,120,85,61}, 42), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{122,56,20,-21,-53,-93,-51,43,-54,-17,-25,103,0,66,-60,-29,-124,-13,-128,-40,21,93,122,108,-6,-98,-45,-105,48,5,-12,19,-76,-83,-80,-55,48,77,107,116,-22,-113,-33,-121,32,27,36,68,-99,1,-96,-8,-44,-80,92,124,81,57,-40,-15,-38,117,18,109,18,-73,-128,111,-114,43,51,43,77,-124,-56,-31,-55,101,2,125,2,-89,-118,31,-66,-37,9,91,124,73,-8,-111,-28,-107,51,52,-14,17,-74,-124,-82,-53,51,75,108,89,-24,-128,-63,69,100,5,68,1,-90,-89,-34,-5,-48,123,29,94}, 50)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-1,-45,-74,-115,67,87,51,26}, 98), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{127,89,49,18,-12,-26,-84,-110,122,80,51,1,-13,-36}, 30), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-37,-89}, 149))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-86,-107,116,111,77,103,83,-76,-50,-9,-107,114,25}, 194))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{38,25,-8,-37,-71,-45,39,8,50,75,-23,-58,-19}, 78).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{63,-36,-47,-67,-104,113,84,55,25,-13,-52,-31,-57}, 127);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{44,23,-10,-47,-77,-27,-47,50,72,117,23,-4,-105}, 68) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{60,2,-8,-54,-66,-128,103,73}, 78), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{89,37,29,-23,-45,-81,-118,106,122}, 43), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-70,-117,102,74,32,60}, 201), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{91,36,7,-23,-63,-102}, 40), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{14,-12,-50,-72,-116,126,89,59,45}, 124), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{49,2,-31,-13,-37,-123}, 66), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{101,86,53,31,-9,-24}, 22), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{2,6,21,22,-6,-40}, 34)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-33,-46,-92,-118,40,102,42,9}, 140),
                com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-97,126,74,45,25,-1,-117,-66,-122,40}, 179) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{81,-4,-58,-72,-120,44,121,11,36,-88,-127,-26,-126,101,78,39,65,-13,-2,-56,-72,-113,59,91,44,12,-8,-37,-76,-128,122,81,48,28,-29,-41,-19,14,-117,-66,105,18,-30,-44,-86,-60,110,67,47,21,30,-14,-99,-81,-104,123,87,120,25,-13,-48,-80,-106,118,31}, 113));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-114,104,86,100,69,-94,-13,-81,-68,-107,120,72,40}, 169),
                    com.pp.gossiphub.Guard.d(new byte[]{-39,-63,-92,-115,37,103,44,11,-17,-45,-97,-79,-113,60,105,53,26,-13,-46,-94,-122,52,85,32,30,-3,-113,-70,-123,105,11,46,27,-25,-41,-94,-118,115,77,110,65,-27,-15,-54,-72,-114,59,91,55,1,-73,-64,-76,-104,102,87,113,17,-31,-54,-19,-104,106,90,105,41,-9,-42,-87,-99,35,77,51,64,51,-15,-34,-73,-37,76,88,52,2,-13,-101}, 137));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{11,3,-9,-46,-79,-45,80,72,32,14,-3,-34,-20,-61,71,72,48,71,-54,-45,-22,-61,48,20,112,118}, 88),
                    com.pp.gossiphub.Guard.d(new byte[]{108,59,17,-7,-40,-82,-39,75,67,55,18,-15,-109,-76,-125,127,66,110,25,-28,-50,-22,-115,122,72,54,1,-21,-44,-84,-51,32,122,80,41,25,-23,-102,-83,-103,101,81,48,0,-77,-63,-91,-111,104,75,109,68,-70,-121,-5,-35,55,15,101,5,-19,-58,-31,-108,-98,110,29,9,21,-10,-42,-69,-100,54,121,34,93}, 63));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-52,-39,-65,-123,36,110,46,20,-32,-124,-27,-62,82,80,90,59,25}, 141),
                    com.pp.gossiphub.Guard.d(new byte[]{-36,-58,-74,-59,69,86,54,14,-83,-39,-41,-81,-103,59,78,54,88,-28,-62,-76,-122,103,18,35,17,-1,-57,-87,-52,106,95,61,7,-89,-64,-84,-106,102,12,97,52,30,-18,-99,-113,-117,127,92,60,87,-30,-38,-12,-128,101,88,36,12,-26,-115,-97,-118,108,76,104,79,-79,-105,-12,-114,113,8,96,112,94,-37,-35,-88,-114,57,16,99,68,-91,-39,-96,-37,49,31,111,58,-8,-34,-87,-123,41,0,118,94,-75,-55,-80,-53,47}, 136));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{85,90,61,29,-31,-99,-16,-87,123,72,32,75,-84,-119,-118,-120,105,86,48}, 22),
                    com.pp.gossiphub.Guard.d(new byte[]{-34,-44,-76,-107,106,93,119,53,-6,-35,-67,-127,61,16,9,27,-24,-64,-21,-123,123,8,5,9,-22,-41,-73,-62,103,82,80,51,93,-24,-45,-65,-39,124,69,57,5,-16,-36,-91,-97,48,78,32,9,-84,-33,-85,-103,40,102,54,21,-24,-38,-30,-114,114,63,114,50,31,-16,-102,-113,-103,123,67,48,84,-11,-35,-93,-48,102,64,43,5,-27,-61,-67,-115,39,78,42,8,-25,-116}, 157));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-63,-55,-67,-113,101,8,5,31,-11,-59,-80,-111,33,8,114,63,5,-68,-9,-84,-41,56,6,102,69,-67}, 141),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-83,-117,99,70,48,67,-50,-60,-74,-70,-110,49,28,62,20,-19,-35,-91,-42,97,85,33,21,-12,-60,-17,-126,104,90,46,6,-87,-128,-10,-53,52,20,115,75,-95,-63,-47,-70,-35,104,90,42,89,-51,-39,-70,-102,119,88,114,61,-26,-127,-18,-92,98,93,43,5,-31,-61,-26,-119,97,85,39,13,-13,-65,-36,-72,-123,116,84,61,88,-90,-122,-27,-44,114,64,52,80,-19,-62,-94,-113,96,79,45,70}, 169));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-117,-100,124,72,107,33,-10,-54,-76,-124,32,57,30,31,19,-12,-55,-83,-40,86,90,57}, 202),
                    com.pp.gossiphub.Guard.d(new byte[]{108,43,18,-74,-9,-69,-100,97,69,112,46,-30,-63,-20,-124,100,9,4,2,-16,-64,-88,-61,111,78,36,58,94,-23,-45,-5,-120,124,94,62,26,-7,-108,-78,-98,125,16,60,26,-20,-40,-72,-54,104,92,103,9,-21,-57,-90,-50,33,79,77,126,9,-13,-36,-67,-107,125,23,23,0,-32,-36,-1,-75,98,70,56,8,-84,-128,-22,-70,120,66,35,1,-86}, 57));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{36,-23,-52,-86,-112,46,1,19,42,12,-6,-39,-5,-36,57,127,50,27,-26}, 103),
                    com.pp.gossiphub.Guard.d(new byte[]{-58,-36,-73,-104,50,87,34,0,-29,-115,-72,-125,111,9,44,21,-23,-43,-96,-116,117,79,108,127,27,-13,-56,-66,-120,57,89,57,15,-75,-43,-66,-99,100,94,59,78,-30,-34,-21,-102,123,77,52,3,-15,-120,-29,-125,111,68,31,42,28,-20,-101,-101,-119,104,91,47,85,-5,-63,-14,-67,127,76,37,77,-38,-54,-90,-100,109,9}, 150));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-97,-105,103,85,35,78,-49,-43,-69,-117,122,91,103,78,-56,-59,-69,-62,77,86,17,126,79,-84,-117,-13}, 211),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-18,-58,-84,-117,115,6,9,1,-11,-57,-83,-52,-33,123,83,40,30,-24,-103,-76,-110,96,80,56,83,-70,-128,-3,-35,62,29,101,75,-21,-57,-84,-57,114,68,52,67,-41,-49,-84,-80,-99,118,28,23,12,-73,-104,-126,-104,102,65,35,2,-2,-62,-69,-117,105,12,35,3,-18,-64,-25,-118,96,82,38,14,-14,-128,-34,-84,-104,60,89,54,22,-5,-36,-77,-111,52,64,51,23,-11,-61,-73,-61}, 108));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-77,-42,78,88,40,87,-80,-107,-121,-125,119,84,52}, 127),
                    com.pp.gossiphub.Guard.d(new byte[]{-44,-2,-50,-3,-67,110,78,54,85,-61,-41,-91,-44,103,93,113,17,-6,-38,-94,-127,106,94,44,72,-13,-57,-75,-105,35,67,47,4,95,-19,-54,-75,-113,121,81,120,36,-9,-45,-79,-45,61,17,22,14,-3,-39,-20,-60,42,125,61,21,-28,-54,-28,-112,114,68,37,59,94,-4,-46,-94,-114,112,85,50,88}, 128));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-3,-78,-107,117,73,117,88,-57,-33,-69,-121,51,20,113,50,-32,-63,-66,-104,110,88,58}, 190),
                    com.pp.gossiphub.Guard.d(new byte[]{-60,-38,-79,-102,48,108,33,4,-30,-40,-26,-55,88,78,40,22,-92,-116,-30,-83,105,105,91,46,92,-12,-56,-7,-70,120,89,38,0,-10,-64,-94,-48,105,92,34,1,-85,-50,-69,-121,119,66,42,19,-19,-126,-25,-64,-117,127,77,124,58,-22,-55,-76,-114,54,90,38,83,-34,-34,-77,-124,46,123,45,7,-1,-52,-26}, 148));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-101,-109,103,66,33,67,-64,-40,-80,-66,-115,110,28,115,55,-8,-64,-9,-70,99,26,115,64,-92,-128,-26}, 200),
                    com.pp.gossiphub.Guard.d(new byte[]{-54,-35,-69,-109,118,64,115,33,-27,-47,-88,-117,33,12,46,4,-3,-51,-75,-58,113,69,49,5,-28,-44,-97,-83,-119,125,92,63,89,-80,-122,-5,-57,33,3,123,81,-15,-63,-86,-51,120,74,58,73,-35,-55,-86,-118,103,72,98,45,-10,-79}, 153));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-77,-42,78,88,40,87,-80,-107,-121,-125,119,84,52}, 127),
                    com.pp.gossiphub.Guard.d(new byte[]{103,51,1,-80,-18,-69,-103,99,6,30,8,-8,-121,-78,-118,36,66,55,21,-17,-14,-33,-87,-103,59,78,56,8,-28,-106,-76,-102,119,18,34,7,-26,-38,-82,-124,43,121,40,14,-30,-122,-22,-60,69,67,50,20,95,-79,-99,-120,-114,104,91,55,87,-27,-59,-79,-106,118,17,49,1,-9,-39,-91,-122,111,7}, 51));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-115,109,81,109,64,44,-22,-36,-79,-110,116,88,120,81,-74,-14,-79,-98,97}, 166),
                    com.pp.gossiphub.Guard.d(new byte[]{22,12,-25,-56,-30,-94,111,118,80,46,80,-69,-23,-83,-103,122,95,59,21,-77,-35,-93,-48,72,75,32,31,-85,-52,-69,-121,106,6,33,22,-20,-46,-91,-113,-120,112,29,122,91,-18,-40,-88,-41,87,69,36,31,-21,-111,-65,-99,46,97,35,8,-31,-119,-98,-122,106,80,33,77}, 70));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-97,-97,107,78,45,71,-60,-36,-76,-126,113,82,96,119,51,-4,-60,-5,-74,111,22,119,68,-96,-124,-6}, 204),
                    com.pp.gossiphub.Guard.d(new byte[]{127,46,6,-20,-53,-77,-58,86,80,34,5,-28,-116,-97,-69,-109,104,94,40,89,-20,-42,-92,-110,113,71,114,2,-28,-50,-87,-120,44,3,123,68,-70,-110,-10,-52,36,66,44,5,-96,-21,-33,-83,-36,78,84,53,23,-12,-35,-11,-72,101,28}, 44));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-112,-123,123,65,96,56,-22,-38,-23,-50,39,117,53,1,-26,-58}, 209),
                    com.pp.gossiphub.Guard.d(new byte[]{-27,-79,-97,46,108,57,31,-27,-124,-100,-122,118,5,48,12,-94,-64,-75,-85,-111,112,93,47,31,-71,-52,-74,-122,102,20,50,28,-11,-112,-68,-103,100,88,40,2,-87,-5,-90,-128,96,4,108,66,-57,-63,-52,-86,-35,51,27,14,12,-22,-43,-71,-43,103,67,55,20,-12,-113,-81,-125,117,95,35,4,-19,-119}, 177));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-11,-95,-117,127,75,50,70,-87,-21,-88,-113,107,87,99,68,-95,-25,-38,-77,-114}, 176),
                    com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-108,-112,51,78,37,21,-7,-54,-8,-104,120,21,54,28,-13,-61,-76,-63,46,125,37,8,-31,-119,-82,-107,105,72,100,7,-16,-50,-80,-69,-111,106,82,123,92,-71,-52,-74,-122,53,117,35,2,-3,-55,-17,-127,127,12,7,5,-22,-61,-25,-80,100,72,54,7,-81,-128,-105,-97,-109,104,82,119,59,-7,-39,-10,-127,125,67,104,81,-41,-54,-93,-98,44,23,119,73,-68,-105,-10,-55,36,102,44,4,-14,-8,-57,-3,-64,38,26,106,72,-89,-97,-5}, 162));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-9,-90,-112,119,69,31,120,93,-34,-44,-69,-117,124,23,21,26,-3,-35,-14,-77,127,64,61,25}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{61,-24,-64,-82,-119,125,8,20,3,-9,-46,-90,-62,66,79,86,48,81,-68,-34,-76,-115,125,69,118,68,-92,-125,-30,-63,48,7,33,31,-84,-54,-92,-112,40,68,51,22,-16,-52,-81,-63,99,112,87,51,92,-19,-37,-75,-115,114,31,117,82,-77,-58,-80,-128,47,111,61,28,-25,-45,-23,-69,98,84,51,1,-83,-126,-124,-106,-102,108,68,124,24,-17,-54,-84,-104,123,80,38,83,-63,-44,-94,-103,107,13,60,10,-13,-38,-24,-120,115,81,100,26,-19,-44,-78,-1,-118,124,78,60,31,-19,-104,-76,-103,124,90,32,82,-73,-112,-83,-127,108,94,47,74,-22,-57,-82,-120,37,64,49,13,-15,-45,-97,-68,-110,115,72,46,89,-20,-40,-10,-34,33,3,98,80}, 110));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{15,7,-9,-59,-45,-2,-65,101,75,59,10,-21,-105,-2,-72,117,75,114,61,-26,-127,-18,-33,60,27,99}, 67),
                    com.pp.gossiphub.Guard.d(new byte[]{121,44,4,-30,-59,-79,-60,79,71,55,5,19,-66,-44,-78,-37,126,75,55,7,-14,-38,-93,-99,62,17,53,1,-6,-56,-66,-53,126,72,58,0,-29,-47,-28,-113,103,87,37,51,94,-75,-115,-10,-56,41,8,126,86,-12,-38,-73,-46,101,81,63,78,-40,-62,-89,-123,106,67,103,42,-13,-118}, 42));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{49,-58,-114,-116,-103,127,69,105,56,-21,-57,-68,-60,37,2,18,16,26,-5,-39}, 112),
                    com.pp.gossiphub.Guard.d(new byte[]{121,45,27,-86,-24,-127,-57,71,80,48,12,-94,-15,-84,-66,-121,61,20,47,15,-21,-42,-92,-42,82,70,54,23,-1,-112,-72,-122,104,66,107,43,-64,-120,-120,-88,44,4,55,13,-95,-61,-51,-65,-101,104,27,124,89,-21,-46,-92,-125,113,19,61,3,-12,-54,-68,-98,44,74,63,29,-25,-54,-89,-111,109,64,35,13,-20,-26,-112,-3,-81,107,95,60,28,-73,-43,-84,-105,127,87,34,80,-36,-49,-85,-119,43,2,126,90,-73,-53,-74,-51,35,13,97,38,30,-19,-55,-4,-45,46,11,104,26,-27,-100,-12,-36,50,101,37,29,-20,-62,-20,-61,59,17,120,10,-11,-116,-22}, 45));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-29,-82,-104,104,12,9,11,-22,-61,-78,-106,37,2,99,48,-28,-45,-53,-79,-113,121}, 176),
                com.pp.gossiphub.Guard.d(new byte[]{-109,-106,97,3,0,0,-29,-12,-53,-83,-36,72,91,47,29,-73,-39,-69,-44,103,90,52,80,-18,-34,-67,-53,120,10,46,9,-22,-61,-27,-108,98,69,36,64,29,-5,-37,-77,-119,127,25,58,30,-15,-107,-79,-105,123,69,35,79,-3,-62,-20,-110,101,92,104,4,-25,-53,-28,-111,103,82,52,48,12,-8,-100,-78,-108,57,9,119,2,-12,-60,-13,-109,127,73,59,7,-32,-55,-27}, 198));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-7,-110,-80,95}, 190).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{43,-50,-25}, 108).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{41,-63,-11,-121,-83}, 101).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-98,-87,89,124,12}, 205).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{21,52,-35}, 82).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{116,3,55,-46,-26}, 39).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-22,-128,-78,70,110}, 166).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{112,30,44,-36,-12}, 60).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-63,-94,-97,127,10,8,4,-21}, 143)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-26,-90,-117,108,6,10,42}, 170)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{53,-9,-44,-67,-43,66,82,62,4,-11}, 121)));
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
            com.pp.gossiphub.Guard.d(new byte[]{-69,-64,-85,-126,100,74,35,66,-18,-62,-92,-58,123,82}, 148), com.pp.gossiphub.Guard.d(new byte[]{114,15,-30,-55,-83,-99,122,25,45,22,-6,-36,-2,-125,122}, 93), com.pp.gossiphub.Guard.d(new byte[]{28,33,19,-7,-63,-31,-98,121}, 51), com.pp.gossiphub.Guard.d(new byte[]{-24,-107,112,11,33,11,-17,-113,-52,-85}, 199),
            com.pp.gossiphub.Guard.d(new byte[]{-7,-125,113,93,54,30,-30,-128,-84,-124,98,4,57,28}, 214), com.pp.gossiphub.Guard.d(new byte[]{-112,-70,-100,104,90,117,24,-4,-43,-7,-98,103,70,125,19,-7,-63,-31,-98,121}, 191), com.pp.gossiphub.Guard.d(new byte[]{-105,-77,-105,97,85,124,19,-11,-46,-32,-113,125,3,41,3,-25,-121,-76,-109}, 184)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-3,-40}, 142);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-4,-110,-68,79,104,10,56,-52,-1,-21}, 191) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-95,-113,-52,-89,-114,104,94,55,86,-6,-34,-72,-38,117,67,34,46,-32,-35,-95,-114,105,88,57,73,-89,-44,-65,-106,112,70,47,78,-30,-10,-48,-3}, 129) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{70,102,23,93,-73}, 19)));
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-35,-24,-104,-84,75,100,13,27}, 142) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{84,96,7,51,-46,-8,-59}, 21));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{49,-37,-6,-116,-81,67}, 112).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-50,-18,-97,-43,47}, 155)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{-13,-111,-94,46,26}, 166));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{-105,-75,70,50,6}, 194)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-108,-93,81,99,2,47,-60,-36}, 199) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-113,-71,88,106,9,33,-126}, 206));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-18,-102,-71,77,104,2}, 175).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-101,-71,74,6,114}, 206)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{91,81,54,22,-79,-30,-96,-127,121,12,36,24,-87,-2,-82,-108,113,81,34,14,-95,-19,-34,-83,-119,121,73,122,81,-54,-40,-71,-127,52,124,28,88,-66}, 21))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-95,83,44}, 170));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-73,-110,127,65,32,8,-17,-33,-93,-121,111,9,104,75}, 179)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{45,-20}, 113), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{97,61,-8,-43,-78}, 91)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{17,36,-51,-9}, 70), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-32,-55,-53,-73,-109,123,27,60,22,-22,-105}, 98) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{60,79,53,89,-2,-34,-72,-100,103,91,114,29,-1,-50,-86,-124,98,76,100,71,-90}, 28));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{13,63,-34,-24,-117,-81}, 76));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-79,75,119}, 178), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-118,106,77,39,2,-12,-6,-38,-3,30,-101,-104,121,57,-30,-62,-70,-39,64,75,63,19,-26,-64,-86,-52,103,67,63,13,-89,-62,-92,-112,98,12,111,78}, 198));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{102,0}, 39).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-99,-103,98,80,38,83,-11,-48,-67,-118,46,79,35,10,-8,-51,-24,-127,111,87,55,23,-82,-127,-76,-73,-101,115,28,47,27,-23,-104,-124,-113,123,87,115,51,-3,-36,-31}, 216));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{-59,-19,-111,-93,73}, 137).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-99,-81,69,8,111,43,-60,-4,-29}, 141) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-3,-51,-95,-124,100,63,30,-65,-4,57,-102,-7,-69,120,95,59,7,-87,-110}, 101) + cn + com.pp.gossiphub.Guard.d(new byte[]{-83,-116,-73,-54,41,100,49,72}, 141) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-36,-56,-83,-113,115,9,-86,-25,36,-123,-105,-122,110,68,35,43,94,-34,-45,-78,-108,106,24,120,86,-57,-37,-80,-103,116,68,60,78,-94,-116,-104,-98,104,79,34,70,-93,-124,-126,-110,113,76,70}, 142));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-34,-43,-91,-119,108,76,103,78,-58,-53,-86,-116,114,0}, 141) + cn + com.pp.gossiphub.Guard.d(new byte[]{74,107,40,101,-58,73,82,109}, 106) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-110,100,74,45,3,-90,-123,38,99,-96,1,96,28,17,-12,-46,-88,-64,57}, 204) + cn + com.pp.gossiphub.Guard.d(new byte[]{-81,-114,-79,-52,43,108,60,13,-21,-100,-27}, 143) + en + com.pp.gossiphub.Guard.d(new byte[]{-28,-61,126,1,96,19,8,-77}, 196) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{122,34,7,-31,-35,-29,0,-127,-126,31,13,24,-16,-34,-71,-115,56,116,57,28,-6,-64,-14,-34,48,105,59,8,-32,-117,-27,-55,74,72,41,22,-16,-125,-19,-63,76,122,72,56,16,-69,-100,-7,-71,103,70,57,13}, 40));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{105,50,18,-22,-119,-112,-101,111,67,90,58,93,-33,-45,-69,-106,107,23,21,7,-31,-38,-95,-108,98}, 40)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,44,12,-89,-122,39,100,-95,2,97,35,16,-9,-45,-81,-63,58}, 205) + cn + com.pp.gossiphub.Guard.d(new byte[]{114,81,-20,-113,-18,-88,98,78,56,14,-15,-99,-26}, 82) + en + com.pp.gossiphub.Guard.d(new byte[]{-90,-123,-72,-61,34,109,54,113}, 134) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-79,-110,118,72,112,-115,14,15,-20,-72,111,69,45,4,-14,-123,-121,-116,107,79,51,127,81,-67,-17,-82,-120,126,93,119,89,-75,-13,-74,-97,98,16,96,78,-63,-55,-67,-113,101,8,97,70,-60,-44,-77,-114,120}, 181));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-114,-101,121,67,102,57,-16,-58,-92,-125,97,4}, 207) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-29,-41,-69,-110,114,21,116,-111,18,19,-16,-49,75,67,118}, 123) + en + com.pp.gossiphub.Guard.d(new byte[]{119,10,-75,-9,-67,-56}, 87) + cn + com.pp.gossiphub.Guard.d(new byte[]{18,45,80,-56,-61,-9}, 50) + gm + com.pp.gossiphub.Guard.d(new byte[]{-93,-34,-31,-84,-119,48}, 131) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-106,115,85,41,79,108,45,110,-53,89,76,60,71,-59,-54,-83,-115,113,1,111,127,57,-8,-47,-88,-38,54,24,18,24,-16,-58,-76,-117,49,31,111,34,-24,-38,-82,-122,41,14,103,39,-11,-44,-81,-101}, 212));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{40,-29,-41,-69,-110,114,21,124,54,-4,-111}, 123) + en + com.pp.gossiphub.Guard.d(new byte[]{-69,88,89,90,55,117,59,84}, 155) + cn + com.pp.gossiphub.Guard.d(new byte[]{-12,17,-110,-109,112,40,-29,-115}, 212) + gm + com.pp.gossiphub.Guard.d(new byte[]{5,-90,-29,32,-127,-116,-87,-48}, 37) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{38,-33}, 106).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-79,-123,119,93,112,13,-9,-35,-83,-104,121,76,44,71,-14,-54,-28,-81,116,15}, 181) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{116,92,-78}, 84) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-69,-103,118,95,54,22,-79,82,79,76,45,111,36,7,-7,-60,-94,-110,96,4,114,66,-32,-61,-53,-73,-110,114,27,53,11,-72,-59,-77,-102,100,86,60,81,-9,-50,-93,-120,44,95,37,73,-6,-62,-96,-105,97,80,42}, 153));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{9,1,-11,-57,-83,-64,-118,112,81,51,24,-15,-36,-68,-41,59,11,116,63,-28,-97}, 69) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-26,-108,-92,76,64,125,28,44}, 132).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{96,45,19,-86,-27,-66,-55,38}, 45) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-97,-73,-109,60}, 191) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{114,43,82}, 62) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{95,-6,-46,-71,-120,116,30,44,87,-13,-51,-67,-128,102,17,57,1,-82,-39,-92,-126,121,9,47,6,-21,-64,-28,-53,79,64,56,101,94,-47,-54,-11}, 127) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{59,-12,-52,-13,-98,116,70,42,2,-83,-59,-72,-54,69,94,105}, 118) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{103,69,-56,-43,-20}, 70) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-17,-121,99,90,42,6,-32,-52,-23}, 207)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{76,123,15,42,-34,-27,-106,-77}, 31).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{101,48,6,-27,-41,-15,-77,96,71,35,31,-85,-127}, 54) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-117,-117,-118,124,78,48,0}, 171));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-53,-47,-90,-124,114,108,30,117}, 132)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{0,104,74,-72,-123,-17}, 41)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-100,57,122,-69,24,21,25,-12,-58,-73,-46,82,95,38,0,-2,-116,-29}, 188)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{68,-84,-122,-12,-55,35,18,118,85}, 109));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-68,89,90,91,56,100,51,25,-8,-109,-1,-49,48,4}, 156)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-128,-105,99,70,42,78,-50,-61,-94,-124,122,8,108}, 211) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{30,123,92,-39,-43,-72,-118,115,22,126,65,-93,-126,-16}, 62) : com.pp.gossiphub.Guard.d(new byte[]{119,55,-27,-60,-65,-101,116,84,110}, 87))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-26}, 136).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-84,-108,123,22,23,27,-4,-63,-91,-48,78,94,61,0,-30,-49,-83,-56,47,101,42,13,-19,-47,-31}, 186) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-116,-73,-54,78,77,42,21,-91}, 172) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-93,-126,45,77,61,11,-32,-60,-90,-124,105,65,99,16,-28,-45,-48,-85,-113,127,94,41,89,-19,-57,-78,-108,96,86,54,81,-15,-38,-70,-126,97,74,62,0,-21,-58,-86,-119,125}, 176));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{14,18,-22,-55,-28,-95,109,78,51,43,94,-36,-52,-85,-106,112,93,51,87}, 72)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{109,9,35,-41,-29,-102}, 40);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{37,-7,-42,-65,-106,102,66,112,28,-21,-39,-20,-97,101,9}, 119) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-83,-116,119,83,60,28,-73,84,85,86,51,126,62,19,-28,-114,-101,-115,103,95,44,72,-20,-61,-96,-108,112,2,19,15,28,-11,-40,-88,-120,58,95,45,27,-6}, 190));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{126,36,9,-30,-51,-77,-107,37,70,44,13,-14,-44,-38,-70,-35,104,84,122}, 44) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48,-30,-110,101,107,30,41,19,-69}, 39) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-75,-108,111,75,36,4,95,124,61,126,-37,89,86,52,27,-13,-42,-96,-45,35,17,51,0,-25,-61,-20,-60,42,91,45,8,-10,-64,-86,-61,118,78,96,45,27,-5,-50,-66,-119,113}, 166));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-37,-40,-65,-101,103,19,127,79,-80}, 152) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{98,36,14,-23,-56,-20,-104,111,93,104,19,-23,-123,-120,-107,44}, 49) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-10,-54,-91,-48,124,90,44,11,-18,-118,-90,-102,39,84,32,23,-9,-61,-77,-108,-33,107,77,56,26,-18,-36,-85,-41,98,90,116,63,-28,-97}, 116) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-34,-71,-104,60,72,63,13,-72,-102,-24,-43,88,69,124}, 129) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{61,-36,-11}, 122).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-36,-46,-77,-120,110}, 158) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-22,-88,-119,118,80,38,16,-14}, 168) : com.pp.gossiphub.Guard.d(new byte[]{109,44,5,-12}, 42)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{33,-18,-55,-47,-83}, 98) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{104,56,9,-25}, 46) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{46,-23,-55,-67,-100}, 125) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-10,-80,-114,114,69}, 186) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{18,20,30,-13,-44,-78,-102}, 65) : com.pp.gossiphub.Guard.d(new byte[]{109,41,3,-9,-61,-70}, 40))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-32,-84,-101,105,28,47,21,-71}, 192) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-10,-48,-67,-109,54,-41,-44,-47,-78,-29,-75,-128,126,72,34,75,-91,-119,-84,-120,38,20,100,14,-19,-41,-91,-1,-118,114,28,41,31,-1,-54,-78,-123,125,20,27,39,-43}, 61));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{-101,-9,-57,56}, 187) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-21,-128}, 143).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{33,-32,-55,-80,-62,114,69,75,126,9,-13,-101}, 102) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-38,-71,-124,110,67,33,68,97,34,99,-64,-84,110,88,50,31,-70,-120,-8,-80,115,88,116,28,-32,-111,-94,-118,97,93,41,5,-86,-6,-96,-120,118,5,48,12,-94,-46,-71,-79,-99,61,116,14,62}, 139));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{112,51,24,-25,-109,-1,-49,48}, 55) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{16,103,61,-3,-55,-91,-114,41,25,103,18,-22,-124,-80,-101,111,67,22}, 48)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{27,24,-1,-37,-89,-45,97,84,36,79,-6,-62,-20}, 88) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-126,97,92,38,11,-23,-116,41,106,-85,8,4,9,-23,-56,-90,-127,117,0,80,44,93,-17,-53,-65,-105,124,23,103,85,-41,-36,-69,-97,48,91,33,77,-1,-46,-92,-118,40,111,19,33}, 211));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-107,-102,125,93,33,81,-14,-64,-95,-98,120,78,46,73,-4,-56,-26}, 214) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{26,16,-8,-50,-68,-125,57,75,50,2,-75,-64,-68,-46}, 95) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-90,-128,109,67,102,-121,4,1,-30,-78,112,122,80,57,92,-86,-102,-68,-106,114,68,50,13,-77,-37,-65,-48,104,79,32,9,-85,-34,-90,-56,117,67,35,22,-26,-47,-87}, 109));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{88,82,62,8,-2,-63,-9,-108,122,91,32,6,-12,-44,-17,-102,98,12}, 29) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150);
            if (com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-51,-20,-123}, 138).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{17,36,-46,-55,-5}, 66).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-79}, 190).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{109,49,30,-9,-34,-82,-118}, 63) : (com.pp.gossiphub.Guard.d(new byte[]{13,38,-60,-29}, 74).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{11,8,-17,-53,-73}, 72) : com.pp.gossiphub.Guard.d(new byte[]{49,-11,-63,-40,-69}, 98)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{-57,-38,-13}, 128).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-90,-101,115}, 139) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-36,-46,-77,-120,110,92,42,4}, 158) : com.pp.gossiphub.Guard.d(new byte[]{-8,-69,-112,111}, 191))) : (com.pp.gossiphub.Guard.d(new byte[]{94,119,27,50}, 25).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115}, 130) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{101,55,4,-20}, 35) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{49,-11,-51,-65,-118}, 125) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{110,40,26,-9,-48,-74,-106}, 61) : com.pp.gossiphub.Guard.d(new byte[]{6,1,-31,-43,-76}, 85))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-100,-117,127,90,46,74,-54,-57,-82,-120}, 207) : (com.pp.gossiphub.Guard.d(new byte[]{-16,-109,-72}, 183).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{12,15,-28,-37}, 75) : (com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122}, 121) : com.pp.gossiphub.Guard.d(new byte[]{14,4,-20,-38,-96,-97}, 75)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{21,24,28,-15,-38,-75,-117,46,109,108}, 53) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{119,54,0,-6,-60,-76,-48,-19,-82,-17,76}, 54) + fName + com.pp.gossiphub.Guard.d(new byte[]{-78,-62,-92,-114,119,94,108,13,-1,-59,-92,-57,113,77,45,15,-25,-127,-80,-77,-97,100,85,53,29}, 146));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{55,122,58,23,-8,-41,-75,-48,79,14}, 23) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-69,-10,-74,-101,124,22,39,17,-1,-41,-80,-125,106,74}, 155));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{111,34,-30,-49,-96,-54,70,110,1}, 79)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{123,13}, 58).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-65,-101,46,95,57,5,-28,-64,-90,-128}, 177))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-50,-26,-7,-110,-76,82,126}, 129), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-105,-47}, 193);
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
