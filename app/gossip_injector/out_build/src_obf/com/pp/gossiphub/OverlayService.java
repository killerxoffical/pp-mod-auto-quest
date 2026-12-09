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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{88,49,14,-17,-46,-86,-111,121,69,52,26,-26}, 63);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{120,49,14,-17,-46,-86,-39,80,86,36,23,-5,-63}, 63);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-4,-43,-67,-119,104,75,42,7,-20,-37,-23,-127,106,87,48,11,-15,-56,-34,-84,-97,115,73}, 21);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{89,117,31,43,-33,-18}, 28);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-78,-112,-113}, 129);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-31,-33,62,29,124}, 208);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{4,127,94}, 48);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{25,127}, 43);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118,-23}, 93);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-106,-12,-45}, 165);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-10,-52,-95,-118,101,107,86,52,8}, 132).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{9,-26,-59,-23,-108,106,71,40,7,-11,-114,-41,-73,-119}, 106).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-15,-39,-79,-128,125,78,62,30,-29,-38,-83,-107}, 146).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,6,18,-21,-10,-79,-126,103,67,43,69,-55,-63,-87,-120,117,102,54,22,-21,-46,-91,-83}, 216).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-82,-98,114,90,61,7,-22,-49,-85,-127,113}, 205).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{64,45,12,-82,-14,-57,-82,-120,126,72,32,12,-10,-47,-5,-105,97,75,33,4,-32,-61,-92,-126,110,88}, 35).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-57,-65,-101,126,82,63}, 183).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{52,25,-8,-102,-93,-101,127,30,37,15,-32}, 87).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{76,53,7,-30,-53,-83,-122,110,87,81}, 40).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{15,-28,-57,-25,-113,102,75,32,74,-25,-48,-96,-121,-112,112,89,51,12,-12}, 108).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-46,-69,-128,97,88,32,7,-17,-33,-82,-124,120}, 181).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{97,64,16,2,-27,-36,-108,-122,96,75}, 17), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{6,-31,-14,-37,-126,-107,127}, 97)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{66,37,14,-25,-2,-87,-69}, 37))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{105,91,47,21,-3,-45,-68,-100,72,81,52,25,-10}, 31), com.pp.gossiphub.Guard.d(new byte[]{95,56,5,-26,-35,-93,-102,112,66,45,1,-1}, 56));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{-43,-66,-125,124,71,61,4,-22,-40,-85,-121,117}, 178);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{22,-15,-62,-85,-78,120,66,62,5,-19}, 113)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{49,20,-7,-42,-115,-123,121,91,34,8}, 86))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-58,-86,-100,100,74,34,15,-19,-9,-96,-121,104,65,28,22,-24,-44,-45,-69}, 176), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-30,-96,-115,102,73,63,74,-63,-63,-77}, 176)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{8,2,-24,-57,-76,-58,70,86,54,11,-14,-59,-51}, 75)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{97,51,25,15,-22,-46,-4,-74,115,87,61,5,-74,-31,-83,-112,125,94,62}, 34)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{19,11,-17,-128,-11,-65,-112}, 67)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-95,-109,118,95,33,78,-55,-61,-68,-124}, 180)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{15,8,-11,-42,-83,-109,34,105,33,45,28,-14,-50}, 72) : activeGameId)))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,101,66,25,21,-17,-60}, 202)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-84,-117,100,77,24,22,-18,-61}, 203))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-22,-34,-88,-112,126,94,51,17,-53,-44,-77,-100,117,112,62,6,-21}, 156), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-77,-113,-100,117,88,40,85,-14,-48,-84}, 69)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-65,109,82,13,8,-27,-50,-88,-126,42,96,42,0,-17,-20,-3,-81,-119,114,73,60,10}, 113)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-39,-74,-107,57,91,44,7,-25,-41,-93,-119,123,79,42,66,-24,-40,-80,-104,115,73,40,13,-19,-57,-77}, 186)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{65,46,13,81,-18,-44,-78,-43,112,88,53}, 34)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,113,84,57,22,-68,-43,-94,-114,105,66,34,15,-27,-34,-90}, 154)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-101,112,70,52,23,-10,-47,-94,-117,126,2,44,5,-6,-37,-82,-106,109,69,49,0,-18,-46}, 122) : "")))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-94,-117,112,81,40,16,23,-1,-49,-66,-108,104}, 197) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-19,-72,-97,110,72,48,12,-18,-106,-108,-104,118,64,37}, 190), com.pp.gossiphub.Guard.d(new byte[]{26,10,-23,-104,-66,-104,97,81,52,0,-8,-60,-74,-50,123,73,57,3,-17,-63,-92,-121,113,77,44,12,-95,-58,-34,-73,-111,121,95,116}, 91));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{17,-16,-64,-46,-75,-116,68,86,48,27}, 97), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,127,84,57,30,-6}, 158), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{96,55,2,-29,-58,-95,-125,44,121,47,24,-3,-50,-76,-128,96}, 51), com.pp.gossiphub.Guard.d(new byte[]{11,22,-4,-39,-92,-109,53,88,60,21,-79,-39,-95,-50,121,67,107,58,-39,-120,-117,-82,85,4,37,11,-13,-45,-53,-16}, 91));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{30,42,-38,-14,-119,-71,88}, 80).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-12,-73,-112,125,68,62,27,-82,-126,-20,-86,105,74,45,20,-11,-123,-122,-113,109,66,43,58,26}, 181),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{93,95,51,18,-2,-34,-7,-105,101,22,38,17,-32,-63,-72,-97,97,14,63,9,-3,-59,-94,-115,99,6,39,29,-93,-29,-91,-115,-106,112,19}, 31) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{55,14,-29,-56,-109,-126,110}, 80), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-116,113}, 202), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-7,-61,-86,-112,106,82,37,42,-11,-57}, 156), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-53,-81,-99,111,83,54,22,-56,-46,-76,-115,96}, 159), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-119,117,77,63}, 191), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{1,-12,-7,-96,-100,115,75,51,5,27}, 104), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{126,19,56,-34,-5}, 51).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{68,83,39,2,-10,-64,-15,-67,110,71,35,24,-18,-60,-88,-122,100,67}, 23), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-45,-43,-96,-126,118,68,96,13,27,-20,-55,-78,-120,124,92,119,94}, 134) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{104,104,10,-25,-53,-96,-126,118,78,50,38,94,-4,-52,-85,-38,108,72,51,23,-31,-47,-13,-101,98,16,61,11,-4,-39,-94,-104,108,76,105,70,-43,-56,-90,-125,114,69,31,49,13,-7,-43,-6,-87,72,23,26,61,-60,-109,-90,-98,48,90,62,9,-19,-33,-81,-57}, 41));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{86,80,59,18,-8,-58,-79,-45,87,73,32,6,-4,-56,-88,-53,37,9,26,2,-16,-54,-81,-122,102}, 26),
                                    com.pp.gossiphub.Guard.d(new byte[]{90,89,58,29,-28,-59,-11,-110,124,64,113}, 27) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{120,0,-9,-58,-12,-127,119,71,63,4,-21,-55,-20,-124,120,9,45,31,-10,-52,-74,-122,102,15}, 88));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{-94,-105}, 152) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{126,24,36,-38}, 45).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{4,-29,-52,-91,-128,-105,121}, 99))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-42,-79,-126,107,114,37,15}, 177))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{49,-60,-12,-8,-97,-80,89,71}, 98) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{28,116,0,39,-45,-14,-104}, 22));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{95,63,41,-4,-38,-71}, 56), com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-12,-65,90,97,112,60,-21,-33,-70,-126,105,76}, 150), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{89,53,35,-14,-44,-77}, 62))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{109,12,91,-42,-15,-120}, 61))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-20,9,-118,-117,104,53,-29,-60,-96,-102}, 204))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{8,39,-74,-7,-100,-93}, 88))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-18,15,-116,-119,106,59,-19,-58,-94,-100}, 206))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-12,-65,90,97,112}, 150) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{113,33,49,27,-15,-100,-119,-97,106,76,56,4,-16,-48,-14}, 33)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-53,-102,-107,-80,71}, 124));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{9,32,-42,-12,-8,-37,58}, 90), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{62,-54,-23,-99,-72,82}, 127)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-101,125,92,52,19,-5,-57,-93,-117,43,94,38,72}, 213) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{98,69,-92}, 76));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-29,-85,-127,113,69,56}, 166)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{66,73,33,13,-83,-19,-89,-122}, 17)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{96,10,38,-48,-26,-103}, 37));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-12,-44,51}, 197), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84}, 94), com.pp.gossiphub.Guard.d(new byte[]{-20,-51,42}, 213), com.pp.gossiphub.Guard.d(new byte[]{-111,-9,-47,48}, 163), com.pp.gossiphub.Guard.d(new byte[]{27,125,92,-69}, 46), com.pp.gossiphub.Guard.d(new byte[]{122,90,-71,-104,-9}, 75) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-47,-91,-37,95,87,61,5,-15,-52}, 96)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{5,45,-47,-29,-119}, 73).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-94,-106,126,17,61,26,-3,-39,-20,-119,111,9,41,19,-90,-55,-95,-126,113,85,96,110,95}, 150)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{40,-30,-33,-81,-101,40,70,102,19,-27,-49,-85,-123,32,83,91,43,25,-9,-102,-15,-55,55,27,117}, 109) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-101,-108,108,19,30,7,-66,-113}, 214) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{119,31,-5,-108}, 87) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{97,58,69}, 45) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{120,19,-7,-48,-89,-99,53,69,112,10,-10,-60,-65,-97,42,-53,-56,-59,-90,-9,-91,-115,101,68,122,127,50,-21,-110,-5,-53,57,21,119}, 88) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-16,-128,96,65,53,75,-19,-58,-83,-108,38,80,52,67,-10,-50,-32,-109,-120,51}, 208) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{56,-49,-3,-105,-85,67,115,1,47,-2}, 107) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{64,119,3,38,-54}, 19).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-17,-89,-100,98,84,101,85,-93,-113,-31,-39,-58,39,4,101,66,-93}, 170)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{27,19,-24,-34,-88,-39,75,82,36,3,-15,-109,-111,-98,121,65,110,27,-19,-57,-65,-116,40,15,119,69,-87,-125,-5,-40,57,38,7,100,69,-78}, 94));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{16,30,-1,-36,-70,-124,98,76,106,58,-19,-43,-80,-128,36,5,98,35,-17,-2,-52,-71,-36,88,85,48,22,-28,-104,-5,-38}, 82));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-28,-109,-89,66,118,13,51,-33,-32,-99,-71,112}, 183) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-50,-19,-118}, 137).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-39,-11,-97,-85,95,110}, 156).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-27,-124,-83}, 162).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-124,-82,-70,76,122,5}, 193).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-22,-59,-87,-64,-119,127,81,41,30,-70,-111}, 100) + qv + com.pp.gossiphub.Guard.d(new byte[]{-71,-113,-81,-99,124,71,35,12,-20,-121,36,101,-90,3,22,8,-16,-91,-98,-31,-63,59,14,105,72,-73,-33,-90,-44,96,83,55,21,-4,-38,-19,-115,101,94,32,69,-27,-57,-85}, 144));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-63,-12,-124,-109}, 146) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-65}, 133) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-4,-118,-72,72,96}, 176).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-108,-70,91,96,6,46,-47,-29,-126,-111}, 214) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-96,71,117}, 180).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-128,-73,65,102,24,36,-4}, 198) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{76,127,18,-34,-23,-103,-68,76}, 48));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{91,110,30,63,-61,-3,-85}, 29) + sv + com.pp.gossiphub.Guard.d(new byte[]{107,7,41,39,-42,-32,-121,-75}, 23));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{61,-56,-4,-99,-83,83,73}, 123) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{62,81,-4}, 66) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{102,109,27,56,-58,-2,-90}, 32) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{27,-73,-39}, 103) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{-27,-91,-111,118,86,107,80,-55,-49,-66,-104}, 182)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-113,-115,102,82,48,22,-26,-47,-31,-89,-118,119,89,57}, 201)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{36,99,-108,3,0,0,-29,-12}, 198));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-112,-109,108,75,62,31,-85,-6,-88,-99,116,67,33}, 209)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-29,-41,-65,-48,95,126,109,32,-61,-6,-23,-119,119,86,101,16,-20,-126,-94,-113,-111,106,84,50,14,-1,-105}, 116));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-42,-56,-78,-104,53,100,3,82,-35,-8,-97}, 153), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{44,-30,-62,-65,-114}, 111), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{110,8,52,-54,-26,-103,-94,66,122,0,50,-62}, 61));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{50,-25,-59,-65,-62,72,68,62,14,-86,-38,-68,-120,118,85,33,7}, 115)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{41,-14,-46,-86,-55,71,80,40,22,26,-66,-50,-88,-108,106,73,61,19}, 104)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{104,61,19,-23,-120,-112,-126,114,1,51,43,17,-19,-52,-66,-98}, 41) : com.pp.gossiphub.Guard.d(new byte[]{121,30,86,-44,-63,-89,-99,49,96,35,15,-12,-116,-72,-98,102,88,55,3,-31}, 56)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{57,-30,-62,-70,-39,85,91,35,21,-81,-31,-125,-52,-23,-86,-21,72,-45,-57,-75,-60,97,87,35,2,19,-5,-99,-88,-108,58,74,44,24,-26}, 120)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-119,-110,114,74,105,39,-16,-56,-74,-70,-34,82,114,123,-104,25,26,-9,-94,116,68,115,16,-28,-46,-83,-126,104,12,63,5,-87,-37,-77,-119,117}, 200)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{27,12,-20,-40,-5,-95,117,67,114,62,-34,-113,44,109,-82,11,30,8,-8,-121,-92,-112,102,65,46,4,-96,-21,-47,-3,-113,111,85,41}, 90) : com.pp.gossiphub.Guard.d(new byte[]{26,51,-71,-9,-103,-42,-9,-76,-15,82,-59,-47,-65,-50,111,89,41,8,-27,-51,-25,-110,106,4,48,22,-18,-48}, 91)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-26,-92,-106,119,85,106,79,-35,-52,-86,-114}, 181);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-34,-36,-82,-113,109,18,103,50,-16,-42,-95,-115}, 141);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-104,-102,108,77,35,92,-91,-30,-94,-111,117}, 203);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{96,23,37,-49,-4,-98,-88,73,111,54}, 51) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-106,-3}, 182) + ms + com.pp.gossiphub.Guard.d(new byte[]{11,-10,-115}, 102));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{82,103,5,63,-37,-17,-99,-112}, 19) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{90,79,45,23,-70,-16,-68,-122,118,18,30,62}, 27)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{105,50,18,-22,-119,-123,-117,115,69}, 40)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-34,-66,-122,37,99,52,12,-14,-58,-30,-82,78}, 140)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{88,77,35,25,-72,-16,-95,-101,103,85}, 25)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{95,72,40,20,-73,-19,-71,-121,54,122,26}, 30)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{113,58,26,-30,-127,-97,-117,121}, 48)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-109,-72,48,96,0}, 210)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{25,62,-74,-12,-95,-121,125,17,0,3,-17,-44}, 88)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-52,-12,-118,-84,72,75,102,9,-92,-49,-30,-115,32}, 156));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{7,57,-59,-31,-125,-114}, 87) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-31,-39,-75,-100,122,84,114,29,-7,-39,-85,-51,107,74,39,12,-88,-61,-89,-111,101,13,108,79}, 121));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-52,-7,-97,-91,86,110,14,40,-63}, 141));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-86,-125,120,89,32,24,-17,-57,-73,-122,108,80}, 205).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-46,-48,-67,-106,121,79,50,16,-20}, 160).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-87,-127,-112,109,94,46,14,-13,-54,-67,-123}, 162).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-44,-92,-116,100,71,61,28,-7,-63,-85,-97}, 183).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{106,80,54,29,-9,-40}, 26).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-78,-121,117,84,61,31,-12,-64,-71,-125}, 214).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-93,-127}, 146);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-5,-39,56,23,118}, 202);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{93,-70}, 100);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{22,118}, 36);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-13,-57,-85,-57,71,73,40}, 107)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-52,-27,-123,-84}, 139));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-1,-36,61}, 198);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{99,69,-92,-125,-30}, 86);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-96,-127,-18}, 153);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{94,-66}, 108);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{65,72,62,12,-82,-20,-96,-121}, 18)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{88,113,17,56}, 31));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-75,-110,-13}, 140);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{41,7,102,69,-92,-125}, 24);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-108,-16,-17,-50}, 161);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-113}, 155);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{98,41,1,-19,-115,-115,-121,102}, 49)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-3,-106,-76,83}, 186));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{38,7}, 31);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62,29,124}, 208);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-71,-97,-7}, 139);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{4,96}, 54);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-6,-79,-119,101,5,5,15,-18}, 169)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-112,-71,89,112}, 215));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-67,-102}, 132);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-1,-39,56,23,118}, 202);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59}, 152);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{122,82}, 72);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-34,-43,-91,-119,41,105,43,10}, 141)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{61,-42,-12,-109}, 122));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-6,-40,55}, 201);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{91,-67,-100,-5,-38}, 110);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-76,-81,-114}, 128);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{16,116}, 34);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{118,86,-75,-108,-13}, 71);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,105,41,-21,-54}, 205)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-56,-30,-114,-72,78,113}, 141));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{75,-83,-116}, 126);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{28,124,91,-70,-103,-8}, 45);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{0,100,67,-94}, 53);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{25,127}, 43);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-37,-34,-88,-122,36,98,46,13}, 136)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-118,-95}, 136));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{101,42,10,-19,-57,-94,-108,-106,112,90,124,15,-11,-103}, 38) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{88,-69,-102}, 118));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-121,-75,67}, 147).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,12}, 29), com.pp.gossiphub.Guard.d(new byte[]{84,-80}, 102), com.pp.gossiphub.Guard.d(new byte[]{80,-76}, 101), com.pp.gossiphub.Guard.d(new byte[]{-113,-30}, 184), com.pp.gossiphub.Guard.d(new byte[]{111,69}, 86), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-115,-18}, 188), com.pp.gossiphub.Guard.d(new byte[]{-4,-37}, 207), com.pp.gossiphub.Guard.d(new byte[]{127,93}, 73), com.pp.gossiphub.Guard.d(new byte[]{116,84,-77}, 69), com.pp.gossiphub.Guard.d(new byte[]{116,86,-74}, 69), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{12,37,-59,-20}, 75).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98}, 81), com.pp.gossiphub.Guard.d(new byte[]{121,91,-70,-103}, 76), com.pp.gossiphub.Guard.d(new byte[]{-7,-33,57,24,119}, 203), com.pp.gossiphub.Guard.d(new byte[]{-65,-99,-4,-37,58,25}, 142), com.pp.gossiphub.Guard.d(new byte[]{69,-65,-98,-3,-36,59}, 112), com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-30,-63,32,31,126}, 148) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,8}, 25), com.pp.gossiphub.Guard.d(new byte[]{29,123}, 47), com.pp.gossiphub.Guard.d(new byte[]{-96,-124}, 149), com.pp.gossiphub.Guard.d(new byte[]{-21,-56}, 210), com.pp.gossiphub.Guard.d(new byte[]{-4,-40,60}, 206), com.pp.gossiphub.Guard.d(new byte[]{14,111,76}, 55) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{90,-70,-103,-8}, 107), com.pp.gossiphub.Guard.d(new byte[]{26,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{109,75,-83,-116,-21}, 95), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110,-15,-48,-49}, 100), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79,-112,-113,-18}, 67), com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-35,58,27,120}, 166) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-50,-28,-116,-70,64,127}, 139).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-84,-116,-21}, 157), com.pp.gossiphub.Guard.d(new byte[]{-27,-61,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{9,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-35}, 166), com.pp.gossiphub.Guard.d(new byte[]{113,83,-78,-111}, 68), com.pp.gossiphub.Guard.d(new byte[]{94,-65,-100,-3}, 103) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,95,-66}, 80), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52}, 198), com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59}, 152), com.pp.gossiphub.Guard.d(new byte[]{-87,-117,-22,-55}, 156), com.pp.gossiphub.Guard.d(new byte[]{29,123,93,-68,-101}, 47), com.pp.gossiphub.Guard.d(new byte[]{-74,-105,-12,-43,50}, 143) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-82,69}, 164).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{115,85,-76,-109}, 70), com.pp.gossiphub.Guard.d(new byte[]{-3,-37,61,28,123}, 207), com.pp.gossiphub.Guard.d(new byte[]{94,-66,-99,-4,-37,58}, 111), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{124,92,-69,-102,-7,-40,55}, 77), com.pp.gossiphub.Guard.d(new byte[]{-99,-6,-37,56,25,6,103}, 164) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-102,-84,90,101}, 161).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{115,85}, 70), com.pp.gossiphub.Guard.d(new byte[]{8,104,71}, 57), com.pp.gossiphub.Guard.d(new byte[]{104,76,-88}, 90), com.pp.gossiphub.Guard.d(new byte[]{9,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{91,-72,-103}, 98), com.pp.gossiphub.Guard.d(new byte[]{38,7,100,69}, 31) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,93,-68}, 78), com.pp.gossiphub.Guard.d(new byte[]{-75,-81,-114}, 128), com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64}, 147), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117}, 94), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,48,47,14}, 194), com.pp.gossiphub.Guard.d(new byte[]{-14,-46,49,16,15,110}, 195) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{95,-67,-100,-5}, 110), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{-80,-108,-16,-17,-50}, 130), com.pp.gossiphub.Guard.d(new byte[]{-119,-25,-58,37,4,99}, 184), com.pp.gossiphub.Guard.d(new byte[]{45,7,102,69,-92,-125}, 24), com.pp.gossiphub.Guard.d(new byte[]{-15,-34,63,28,125,90}, 200) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{59,-45,-7,-119,-67,64}, 126).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{70,-93}, 119), com.pp.gossiphub.Guard.d(new byte[]{121,91}, 76), com.pp.gossiphub.Guard.d(new byte[]{-12,-43}, 205), com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-38}, 172), com.pp.gossiphub.Guard.d(new byte[]{98,67,-96}, 91) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-29,-59}, 209), com.pp.gossiphub.Guard.d(new byte[]{81,79,-82}, 96), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-37}, 173), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-57}, 185), com.pp.gossiphub.Guard.d(new byte[]{17,15,110,77}, 32), com.pp.gossiphub.Guard.d(new byte[]{78,-81,-116,-19}, 119) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-107,-66,92,107}, 210).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120}, 91), com.pp.gossiphub.Guard.d(new byte[]{41,11,106,73}, 28), com.pp.gossiphub.Guard.d(new byte[]{24,124,88,-73,-106}, 42), com.pp.gossiphub.Guard.d(new byte[]{-23,-57,38,5,100,67}, 216), com.pp.gossiphub.Guard.d(new byte[]{80,-76,-109,-14,-47,48}, 101), com.pp.gossiphub.Guard.d(new byte[]{90,-69,-104,-7,-26,-57}, 99) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{123,19,57,-55,-3,-128}, 62).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{95,-67}, 110), com.pp.gossiphub.Guard.d(new byte[]{-117,-19}, 185), com.pp.gossiphub.Guard.d(new byte[]{74,-82}, 127), com.pp.gossiphub.Guard.d(new byte[]{-117,-24}, 178), com.pp.gossiphub.Guard.d(new byte[]{-107,-13,-43}, 167), com.pp.gossiphub.Guard.d(new byte[]{37,2,99}, 28) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{100,68,-93}, 85), com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-32}, 146), com.pp.gossiphub.Guard.d(new byte[]{-3,-37,58,25}, 204), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121,-26}, 121), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-54,41,8}, 188), com.pp.gossiphub.Guard.d(new byte[]{-74,-106,-11,-44,51,18}, 135) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-22,-99,-91,64,112}, 185).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,66,-95}, 83), com.pp.gossiphub.Guard.d(new byte[]{116,84,-77,-110}, 69), com.pp.gossiphub.Guard.d(new byte[]{6,98,65,-96}, 51), com.pp.gossiphub.Guard.d(new byte[]{24,120,87,-74,-107}, 41), com.pp.gossiphub.Guard.d(new byte[]{-10,-46,49,16,15}, 195), com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40,7,102}, 187) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-102,-6,-39,56}, 171), com.pp.gossiphub.Guard.d(new byte[]{26,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{41,15,105,72,-89}, 27), com.pp.gossiphub.Guard.d(new byte[]{87,-75,-108,-13,-46,49}, 102), com.pp.gossiphub.Guard.d(new byte[]{-102,-2,-35,60,27,122}, 175), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33,0,127,94}, 180) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{126,29,58}, 57).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-30,-59,36}, 214), com.pp.gossiphub.Guard.d(new byte[]{-128,-32,-33,62}, 177), com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98,-3}, 81), com.pp.gossiphub.Guard.d(new byte[]{111,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{67,-91,-124,-29,-62,33}, 118), com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98,-3,-36,59}, 81) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{-128,-30,-63}, 179), com.pp.gossiphub.Guard.d(new byte[]{-19,-57,38}, 216), com.pp.gossiphub.Guard.d(new byte[]{-123,-30,-61}, 188), com.pp.gossiphub.Guard.d(new byte[]{70,-94,-127,-32}, 115), com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32,-33,62}, 146) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{121,24,49}, 62).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{116,18,32,-48,-8}, 56).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-104,-81,91,126,2}, 203).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-125,-84,78,101}, 196).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{116,23,60}, 51).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-109,-95,79}, 135).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{125,8,62,-35,-17}, 46).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{29,53,-39,-21,-127}, 81).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-16,-126,-74,94,17,120,34,-49,-11,-20}, 150) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-110,-120,105,75,32,9,-95,-20,-55,-16}, 199)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-102,-79}, 152).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{22,59,-38,-4,-126}, 85));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-75,-120,122,2,2,15,22,-16,-50}, 135)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-64,-19,-122,-87,95,121,105,71,-89,-25,-120,-87,76}, 112));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{49,-1,-34,-95,-107,43,120,38,11,-20,-61,-79,-105}, 112)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{12,33,-60,-30,-104,-54,38,8,4,39,-42,-20}, 79));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,102,80,104,36,-23,-52,-86,-112}, 173)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-54,-5,-111,-36,87,127,15,61,-37}, 128));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-25,-75,-108,111,91,97,38,10,-5,-47}, 166)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{0,46,-49,-52,-22,-3,-45,59,105,26,55,-59,-13}, 66));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-29,-79,-112,-109,103,29,30,20,-11,-54,-84}, 162)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-114,-89,75,98}, 201).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-105,-67,69,22,22,59,-38,-4,-126}, 155));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-41,-74,-119,125,3,1,14,-23,-15,-51}, 136)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-44,-19,-100,-86,55,101,0,38,-44,-9}, 124));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-50,-34,-67,-128,114,10,26,29,-11,-63,-96}, 143)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-125,-87,95,122,2,76,-52,-17,-124,-69}, 178));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,41,8,-5,-49,-11,-77,118,95,34}, 58)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-127,-86,72,103}, 198).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-36,-5,-97,-93}, 116));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-90,-112,40,100,41,12,-22,-48}, 109)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{31,55,-35,-27,-111,-84}, 90).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{41,-47,-7,-123,-43,59,19,30,56,-58,-22,-99}, 121));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-91,-104,106,18,29,25,-7,-53,-66}, 151)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-27,-122,-69,83,99,23,55}, 139));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{86,70,37,24,-22,-110,-109,-97,96,93,57,9,-7,-39}, 23)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{122,19,55,-34}, 61).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{122,23,62,-40,-26}, 57));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-64,-65,-126,116,12,8,5,-32,-58,-76}, 145)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{82,120,16,38,-44,-21}, 23).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-60,-18,-125,-92,66,106}, 113));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{112,32,31,-30,-44,-20,-72,126,72,37,14,-24,-60}, 49)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-115,-116}, 130));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{83,65,32,3,-9,-115,-117,-114,103,90}, 18)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-100,-69,95,99}, 180));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-64,-48,-49,-78,-124,60,120,53,16,-10,-60}, 129)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-11,-128,-74,85,103}, 166).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{20,35,-41,-14,-122,-62,39,0,125,17,60,-50,-1,-6,-70,87,126,24,85,-42,-4,-99,-94,68}, 71));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{117,35,2,-3,-55,-17,-67,104,94,61,15}, 52)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-97,-78,91}, 216).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{80,115,24,39,-77,-102,-126,-79,73,107,109,80,-74,-98,-7,-40,46}, 23));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{59,-23,-56,-69,-113,53,115,54,31,-30}, 122)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{116,30,42,-36,-22,-107,-53,34,122,9,33,-61,-123,-8,-34,49,17,112,118}, 49));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{106,58,25,-28,-34,-26,-96,106,70,48,6,-7}, 43)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{110,4,54,58,-46}, 34).equals(kind)) {
            label = (isRocketHit() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{120,62,8,-17,-62}, 43) : com.pp.gossiphub.Guard.d(new byte[]{51,-5,-53,-71,-105}, 127);
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{61,-42,-12,-109}, 122).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{0,13,-24,-50,-52}, 67) : com.pp.gossiphub.Guard.d(new byte[]{-97,-125,104,65,44,28,-12}, 205);
            color = com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-58,-53,-86,-116,114}, 133); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-80,70,116,11}, 183).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{99,49,6,-18}, 37); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-74,-117,99}, 155); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48}, 39); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{0,42,-58,-16,-122,-71}, 69).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-59,-64,-90,-108,119}, 150); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-116,-113,100,91}, 203); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{121,18,48,-33}, 62).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-32,-83,-120,110,108}, 163); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-109,-71,73,125,0}, 190).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-103,-127,105,85,101,75,-93,-18,-88,-106,-102,109}, 201); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-74,-117,99,83,39,7}, 155); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-117,111,83}, 164); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{115,75,63,16,-11,-43,-69}, 32); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-112,-109,120,71}, 215); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{37,-50,-20,-5}, 98).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-10,-69,-102,124,66}, 181); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-96,71,117}, 180).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{26,13,-11,-48,-96,-60,64,77,40,14}, 73); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-44,-9,-100}, 147).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-7,-72,-111,104}, 190); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{97,45,7,-13,-57,-58}, 36); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125}, 146); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-114,-83,74}, 201).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{117,52,29,-4}, 50); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{121,53,31,-21,-33,-82}, 60); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195), com.pp.gossiphub.Guard.d(new byte[]{112,61,24,-2,-36}, 51) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,115,24}, 23), com.pp.gossiphub.Guard.d(new byte[]{-98,-124,105,66,45,19,-11}, 204) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,16,34,-42,-2}, 54), com.pp.gossiphub.Guard.d(new byte[]{31,31,-21,-50,-83}, 76) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207), com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59}, 204) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{12,38,-62,-12,-126,-67}, 73), com.pp.gossiphub.Guard.d(new byte[]{15,29,-30,-54}, 73) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,40,-63}, 78), com.pp.gossiphub.Guard.d(new byte[]{117,57,26,-25,-57}, 55) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{47,-57,-9,-123,-109}, 99), com.pp.gossiphub.Guard.d(new byte[]{-51,-59,-55,-69,-111}, 129) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213), com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59}, 204) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-66,74,124,10,53}, 209), com.pp.gossiphub.Guard.d(new byte[]{104,47,11,-1,-46}, 59) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-94,75}, 200), com.pp.gossiphub.Guard.d(new byte[]{-123,-124,109,108}, 194) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{113,25,45,-33,-11}, 61), com.pp.gossiphub.Guard.d(new byte[]{27,19,-29,-47,-65}, 87) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213), com.pp.gossiphub.Guard.d(new byte[]{37,-22,-51,-83,-111}, 102) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-108,-94,72,119}, 147), com.pp.gossiphub.Guard.d(new byte[]{-28,-70,-100,98,16,96,78,-63,-59,-67,-113,122}, 180) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-44,-3}, 114), com.pp.gossiphub.Guard.d(new byte[]{97,45,14,-13,-21,-37,-81,-113}, 35) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-99,-81,69}, 141), com.pp.gossiphub.Guard.d(new byte[]{16,22,-32,-57,-38}, 67) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-61,-20,-114,-91}, 132), com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50}, 197) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-89,77,117,1,60}, 202), com.pp.gossiphub.Guard.d(new byte[]{-42,-48,-94,-113,104,78,94}, 133) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{116,23,60}, 51), com.pp.gossiphub.Guard.d(new byte[]{13,12,-27,-44}, 74) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{113,25,45,-33,-11}, 61), com.pp.gossiphub.Guard.d(new byte[]{106,44,22,-15,-48}, 57) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{48,-38,-10,-128,-74,73}, 117), com.pp.gossiphub.Guard.d(new byte[]{-111,-99,119,67,55,22}, 212) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{103,112,18,57}, 32), com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92}, 179) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{52,-61,-9,-110,-90}, 103), com.pp.gossiphub.Guard.d(new byte[]{-52,-37,-81,-118,126,26,26,23,-2,-40}, 159) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{35,-58,-17}, 100), com.pp.gossiphub.Guard.d(new byte[]{-21,-82,-121,122}, 172) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{6,44,-34,-30,-118}, 74), com.pp.gossiphub.Guard.d(new byte[]{10,0,-14,-58,-82}, 70) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{83,124,30,53}, 20), com.pp.gossiphub.Guard.d(new byte[]{1,14,-23,-15,-51}, 66) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-43,-31,-117,-65,75,114}, 144), com.pp.gossiphub.Guard.d(new byte[]{53,-31,-53,-65,-117,114}, 112) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,41,-58}, 77), com.pp.gossiphub.Guard.d(new byte[]{-43,-44,-67,-100}, 146) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{41,-63,-11,-121,-83}, 101), com.pp.gossiphub.Guard.d(new byte[]{15,7,-9,-59,-45}, 67) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-125,105,65,32,22,-28,-60}, 199));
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
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-80,-106,100,65,83,42,21,-61,-45,-77,-99,125,104,52,0,-10,-47,-66,-108}, 195), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-61,-61,-83,-116,98,72,100,68,99,4,78,0,89,-103,29,-68,-35,40,89,127,124,-10,-109,-61,-109,53,58,48,73,-66,13,-84,-51,22,73,110,89,-26,-126,-37,-125,36,54,32,121,64,-3,-101,-60,90,121,31,125,-37,-11,-109,-8,82,113,22,99,14,-85,-110,-85,-52,57,-120,39,64,-102,-60,-28,-17,97,6,16,62,91,-94,-37,-4,-45,-72,87,112,96,-12,-107,-30,-111,54,29,46,74,-117,11,-86,-49,35,71,96,90,-28,-123,-14,-127,39,24,-98,61,90,-99,-38,-1,-64,119,16,121,20,-76,-75}, 139)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{81,48,0,18,-11,-52,-124,-106,112,91}, 33), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{123,93,53,30,-8,-22,-96,-106,126,84,55,29,-17,-64}, 26), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{3,-17,-21}, 97))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{66,61,28,-9,-43,-1,-53,44,86,111,13,26,-79}, 42))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-125,102,70,110,92,-67,-59,-2,-126,107,2}, 185).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{2,35,-20,-2,-35,-74,-111,116,84,60,1,-94,-126}, 66);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-66,-127,96,67,33,75,-65,-128,-70,-61,97,78,101}, 214) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{97,93,37,17,-5,-57,-94,-126}, 19), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{90,40,18,-28,-48,-86,-115,111,121}, 40), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-5,-60,-89,-119,97,123}, 136), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-91,-106,117,95,55,40}, 214), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-39,-91,-99,105,83,47,10,-22,-6}, 171), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{18,-29,-2,-46,-72,-92}, 97), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-93,-116,111,65,41,50}, 208), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-83,-21,-66,-125,109,77}, 141)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{36,-17,-37,-73,-45,83,93,60}, 119),
                com.pp.gossiphub.Guard.d(new byte[]{44,-31,-61,-94,-114,105,93,59,71,-14,-54,-28}, 111) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{14,33,5,-3,-49,-23,-70,70,107,101,66,-93,-59,-96,-115,-102,62,78,61,13,-1,-54,-8,-106,99,65,59,30,-13,-59,-71,-116,111,65,32,18,-86,75,72,115,38,95,33,17,-19,-127,-83,-66,-112,104,93,55,90,-22,-37,-74,-104,53,90,54,23,-11,-43,-85,-64}, 46));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{101,42,13,-19,-47,-31,-58,-33,76,82,63,16,-1,-51,-85}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{-31,-71,-116,101,13,15,4,-29,-57,-69,-57,105,87,100,49,-19,-62,-85,-70,-118,110,28,61,8,-10,-43,-9,-126,125,81,115,22,-29,-33,-65,-118,98,91,37,70,-87,-51,-87,-110,96,86,99,3,-17,-39,-97,-88,-100,112,78,63,89,-7,-39,-78,-43,96,82,34,81,-47,-33,-66,-127,117,11,37,27,-88,-21,-87,-122,111,3,20,0,-20,-22,-37,-13}, 177));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{8,14,-8,-33,-78,-42,87,77,35,19,-30,-61,-17,-58,64,77,51,74,-59,-34,-23,-58,55,17,115,75}, 91),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-18,-58,-84,-117,115,6,22,16,-30,-59,-92,-64,-103,108,82,49,91,-18,-47,-67,-41,114,71,59,3,-10,-34,-89,-127,34,13,41,5,-2,-52,-70,-57,114,68,54,4,-25,-43,-32,-84,-118,124,91,62,90,-79,-119,-6,-60,32,4,122,82,-16,-34,-85,-50,121,77,59,74,-36,-58,-85,-119,102,79,99,46,-9,-114}, 108));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-107,-122,102,94,125,41,-25,-33,-87,-53,44,9,27,23,-29,-64,-96}, 212),
                    com.pp.gossiphub.Guard.d(new byte[]{-55,-35,-85,-38,88,77,35,25,-72,-14,-70,-128,116,16,59,1,-83,-33,-65,-117,123,92,103,20,-28,-44,-86,-122,33,65,74,42,18,-68,-35,-77,-117,125,25,118,33,-11,-61,-14,-94,96,74,43,9,-84,-33,-91,-55,123,80,47,17,-25,-53,-30,-78,97,121,91,125,84,-84,-120,-23,-107,100,31,117,91,-77,-12,-80,-125,123,14,101,88,-71,-102,-92,-101,46,6,106,68,-41,-41,-77,-126,-112,62,21,109,67,-86,-44,-85,-34,56}, 157));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-4,-79,-108,114,72,118,89,-34,-62,-77,-103,52,21,114,51,-1,-64,-67,-103}, 191),
                    com.pp.gossiphub.Guard.d(new byte[]{-13,-89,-127,98,95,46,74,-54,-57,-82,-120,118,8,99,36,-12,-59,-45,-2,-110,110,27,24,22,-9,-60,-94,-43,114,65,61,28,-80,-37,-90,-120,44,79,56,6,-8,-61,-87,-110,106,3,35,15,-28,-65,-54,-68,-116,59,123,41,8,-5,-49,-11,-101,97,18,29,31,-20,-59,-19,-70,106,70,60,13,-89,-64,-86,-106,35,75,47,6,22,-16,-44,-88,-98,58,81,55,27,-14,-101}, 176));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{114,56,10,-2,-42,-7,-70,110,70,52,7,-32,-110,-7,-67,110,86,109,32,-3,-124,-23,-39,55,22,108}, 62),
                    com.pp.gossiphub.Guard.d(new byte[]{109,56,16,-2,-39,-83,-40,91,83,35,17,-1,-98,-15,-107,97,90,40,30,-85,-34,-88,-102,96,67,49,68,-17,-57,-73,-123,-109,62,21,109,86,-85,-119,-24,-34,54,84,58,23,-78,-59,-79,-97,46,120,34,7,-27,-54,-93,-57,74,83,106,67,-53,-49,-74,-66,-110,116,88,123,22,-4,-50,-78,-102,102,20,49,23,-24,-33,-95,-118,45,29,123,90,-87,-55,-75,-125,37,70,47,13,-30,-53,-38,-70,-45}, 62));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{123,44,12,-8,-101,-111,-122,122,68,52,80,-87,-114,-113,-125,100,89,61,72,-58,-54,-87}, 58),
                    com.pp.gossiphub.Guard.d(new byte[]{111,42,29,-73,-12,-70,-101,96,70,113,49,-29,-62,-19,-125,101,10,5,13,-15,-61,-87,-60,110,77,37,5,95,-22,-46,-4,-119,127,95,49,27,-6,-107,-75,-97,126,17,35,27,-17,-39,-65,-53,107,93,104,8,-24,-58,-95,-49,34,78,50,127,10,-14,-37,-68,-106,124,24,22,3,-31,-37,-2,-74,99,89,57,11,-83,-121,-21,-71,121,77,34,2,-85}, 58));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-58,-53,-86,-116,114,12,31,13,8,-18,-36,-65,-39,62,23,17,16,-7,-64}, 133),
                    com.pp.gossiphub.Guard.d(new byte[]{0,6,-19,-58,-20,-115,120,70,37,71,-14,-51,-95,-61,102,83,47,47,26,-14,-53,-75,-42,57,93,57,2,-16,-58,-13,-109,127,73,111,15,-32,-61,-66,-124,125,8,40,20,-91,-44,-79,-121,114,69,75,114,93,-3,-43,-66,-39,108,86,38,85,-43,-61,-94,-99,105,15,33,31,-84,-25,-91,-118,99,7,16,4,-24,-42,-89,-49}, 80));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-122,-116,126,66,42,69,-58,-38,-78,-128,115,108,30,117,49,-6,-62,-7,-76,97,24,117,70,-93,-126,-8}, 202),
                    com.pp.gossiphub.Guard.d(new byte[]{122,45,11,-29,-58,-80,-61,78,68,54,58,18,-79,-100,-66,-108,109,93,37,86,-7,-47,-91,-105,125,16,103,95,-96,-98,-5,-38,32,8,38,8,-31,-124,-73,-125,113,0,106,48,17,-13,-40,-79,-39,84,65,120,85,-63,-35,-95,-124,96,95,33,31,-8,-50,-82,-55,96,78,33,13,-92,-49,-89,-105,101,115,77,125,29,-23,-33,-7,-102,123,89,54,31,-10,-42,-15,-125,110,72,40,0,-14,-124}, 41));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-119,-110,114,74,105,55,-29,-47,-32,-7,-34,78,76,62,31,-3}, 200),
                    com.pp.gossiphub.Guard.d(new byte[]{-128,-110,98,17,17,26,-6,-62,-31,-65,107,89,104,19,-23,-123,-91,-106,118,78,45,62,10,-8,-100,-81,-101,105,75,119,23,-5,-48,-13,-127,102,89,59,13,-27,-116,-104,-117,111,77,103,73,-91,-30,-94,-111,117,0,16,126,41,-23,-55,-72,-106,56,68,38,16,-15,-41,-14,-112,126,86,58,4,-31,-50,-28}, 212));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{106,39,14,-24,-42,-24,-61,82,72,46,44,94,-69,-100,-103,-107,118,75,35,19,-25,-57}, 41),
                    com.pp.gossiphub.Guard.d(new byte[]{-103,-127,100,77,101,39,-20,-53,-81,-109,-45,62,109,53,21,-23,-103,-9,-41,90,92,34,22,-31,-111,-65,-99,46,111,35,4,-7,-35,-83,-107,117,5,34,17,-19,-52,-32,-69,-116,114,76,63,21,-18,-42,-9,-48,53,64,50,2,-79,-15,-65,-98,97,85,107,5,-5,-120,-117,-119,102,79,99,52,-32,-52,-54,-69,-45}, 201));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-128,-122,112,87,42,78,-49,-43,-69,-117,122,91,103,78,-56,-59,-69,-62,77,86,17,126,79,-87,-117,-13}, 211),
                    com.pp.gossiphub.Guard.d(new byte[]{-19,-72,-112,126,89,45,88,-60,-62,-76,-109,118,30,113,21,-31,-38,-88,-98,43,94,40,26,-32,-61,-79,-60,112,86,32,7,26,-66,-107,-19,-42,40,12,104,94,-74,-44,-70,-105,50,69,49,31,-82,-8,-94,-121,101,74,35,71,-54,-45,-22}, 190));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{3,20,-12,-16,-109,-119,-99,107,26,127,88,-60,-58,-80,-111,119}, 66),
                    com.pp.gossiphub.Guard.d(new byte[]{64,82,34,81,-47,-38,-70,-126,33,127,43,25,-88,-45,-87,-59,101,86,54,14,-19,-2,-54,-72,-36,111,91,41,11,-73,-41,-69,-112,51,65,38,25,-5,-51,-91,-52,88,75,47,13,-89,-119,-27,-94,98,81,53,64,80,-66,-23,-87,-119,120,86,120,4,-26,-48,-79,-105,50,80,62,22,-6,-60,-95,-114,36}, 20));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{63,-12,-45,-73,-117,59,22,6,0,-14,-33,-72,-98,110,14,107,76,-52,-49,-92,-101}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{0,6,-19,-58,-20,-88,101,64,38,20,-86,-123,-105,-105,99,76,41,49,31,-67,-45,-87,-38,94,93,58,5,-75,-46,-95,-99,124,16,43,28,-30,-36,-81,-123,126,70,103,64,-91,-48,-94,-110,33,97,79,46,17,-27,-101,-75,-117,56,123,57,22,-1,-109,-124,-112,124,90,43,67}, 80));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{41,-19,-39,-80,-109,53,118,42,2,-16,-61,-68,-50,37,97,42,18,-87,-28,-79,-56,37,22,118,82,-88}, 122),
                    com.pp.gossiphub.Guard.d(new byte[]{118,33,15,-25,-62,-76,-1,-83,105,93,60,31,-75,-104,-78,-104,97,81,33,82,-27,-47,-67,-119,104,88,107,25,-3,-55,-96,-125,37,12,114,79,-77,-107,-113,-9,-35,125,85,62,89,-20,-42,-90,-43,65,93,62,30,-13,-60,-18,-95,122,5}, 37));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-114,-101,121,67,102,62,-24,-40,-25,-64,37,119,51,7,-28,-60}, 207),
                    com.pp.gossiphub.Guard.d(new byte[]{37,-15,-33,-18,-84,121,95,37,68,-36,-58,-74,-59,112,76,98,0,-11,-21,-47,-80,-99,111,95,121,12,-10,-58,-90,-44,114,92,53,80,-4,-39,-92,-104,104,66,105,59,-26,-64,-96,-60,44,2,7,1,12,-22,-99,-13,-37,78,76,42,21,-7,-107,-89,-125,119,84,52,79,-17,-61,-75,-97,99,68,45,73}, 113));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{42,-32,-56,-66,-116,115,5,104,36,-23,-52,-86,-112,34,7,96,24,27,-16,-49}, 111),
                    com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-112,108,15,50,25,17,-3,-50,-4,-108,116,25,58,24,-9,-57,-80,-35,50,97,57,12,-27,-115,-86,-103,101,68,104,3,-12,-54,-76,-121,109,86,46,127,88,-67,-56,-70,-118,57,121,39,6,-7,-51,-13,-99,99,16,3,1,-18,-57,-21,-68,104,68,50,3,-85,-124,-21,-93,111,84,86,115,63,-3,-43,-6,-115,113,71,108,85,-45,-42,-65,-126,48,19,115,77,-72,-101,-6,-59,40,98,40,0,-10,-60,-69,-63,60,34,30,110,76,-85,-109,-9}, 166));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{32,-9,-61,-90,-118,46,11,108,41,-27,-56,-70,-125,38,102,43,10,-20,-127,-126,-80,-111,110,72}, 115),
                    com.pp.gossiphub.Guard.d(new byte[]{34,-11,-61,-85,-114,120,11,25,12,-6,-47,-93,-59,71,76,43,15,-84,-65,-37,-77,-120,126,72,121,73,-89,-122,-27,-60,51,26,62,2,-81,-49,-93,-107,43,73,60,27,-13,-55,-88,-60,96,77,40,14,95,-24,-36,-80,-114,127,16,120,81,-74,-63,-75,-125,50,112,32,31,-30,-44,-20,-72,111,91,62,2,-88,-123,-127,-107,103,83,57,127,29,-24,-49,-81,-107,116,93,37,86,-58,-47,-95,-124,116,16,63,15,-12,-33,-21,-123,124,92,103,31,-22,-47,-79,-62,117,65,77,57,24,-24,-101,-71,-106,113,89,37,85,-78,-109,-80,-98,113,93,42,77,-17,-60,-93,-121,40,67,52,10,-12,-48,-30,-125,111,112,77,41,92,-17,-43,-7,-45,34,6,101,85}, 113));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-84,-100,116,23,20,12,-28,-46,-95,-126,48,7,3,12,-12,-117,-122,-97,38,7,116,85,-76,-118}, 156),
                    com.pp.gossiphub.Guard.d(new byte[]{-108,-125,105,65,32,22,-95,-20,-38,-88,-104,112,27,51,23,-72,-45,-92,-102,100,87,61,6,-2,-125,-18,-120,98,95,47,27,-88,-45,-89,-105,99,70,54,65,-20,-6,-56,-72,-112,59,18,104,85,-91,-122,-27,-35,51,83,63,20,-81,-38,-84,-100,43,127,39,4,-24,-59,-82,-60,79,84,111}, 199));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{85,122,114,48,-27,-37,-95,-51,92,71,43,16,-88,-127,-26,-74,116,70,39,5}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-24,-40,-25,-89,76,4,2,23,-11,-49,-97,-114,-111,125,66,122,81,-20,-62,-92,-101,103,19,21,3,-11,-54,-96,-51,123,67,47,7,-88,-26,-113,-59,75,109,107,65,-12,-16,-98,-66,-114,122,92,45,88,-79,-106,-90,-111,97,68,52,80,-32,-36,-87,-119,121,89,105,9,-14,-46,-86,-119,98,86,40,3,30,-14,-47,-91,-43,58,106,40,18,-13,-47,-12,-112,107,82,60,10,-3,-115,-97,-118,108,76,104,79,-79,-105,-12,-114,113,8,96,112,94,-37,-35,-88,-114,57,16,99,68,-91,-39,-96,-37,49,31,111,58,-8,-34,-87,-123,41,0,118,94,-75,-55,-80,-53,47}, 106));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{120,43,31,-19,-121,-124,-124,103,72,55,17,-96,-71,-98,-113,-103,104,78,54,10,-14}, 43),
                com.pp.gossiphub.Guard.d(new byte[]{96,39,22,-78,-13,-79,-116,101,88,60,75,-39,-56,-66,-126,38,74,42,67,-10,-55,-91,-1,-97,109,76,124,9,-71,-33,-74,-101,112,20,35,19,-10,-43,-17,-116,104,74,36,24,-20,-120,-91,-113,98,4,38,6,-24,-44,-52,-2,-114,115,27,35,22,-19,-105,-75,-108,122,19,32,20,-29,-37,-95,-97,105,11,35,7,-88,-106,-26,-111,101,83,98,0,-18,-26,-54,-76,-111,126,20}, 53));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{61,-36,-11}, 122).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{96,14,60,-52,-28}, 44).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-14,-124,-93,81}, 152).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{124,21,53,-36}, 59).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{50,-47,-2}, 117).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{6,49,-63,-28,-108}, 85).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{33,-55,-3,-113,-91}, 109).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{31,55,-57,-11,-125}, 83).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-10,-41,-92,-126,53,117,63,30}, 122)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,62,19,-28,-114,-126,-94}, 50)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-75,-102,115,23,0,20,-8,-58,-73}, 187)));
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
            com.pp.gossiphub.Guard.d(new byte[]{-85,-48,-69,-110,116,122,83,114,30,-14,-44,-10,-117,98}, 132), com.pp.gossiphub.Guard.d(new byte[]{-66,-61,-74,-99,121,73,38,69,-15,-54,-82,-120,42,87,54}, 145), com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-72,-112,118,24,37,0}, 156), com.pp.gossiphub.Guard.d(new byte[]{14,51,42,81,-1,-43,-75,-43,106,77}, 33),
            com.pp.gossiphub.Guard.d(new byte[]{110,22,26,-16,-39,-77,-119,53,91,49,25,-71,-58,-95}, 65), com.pp.gossiphub.Guard.d(new byte[]{-73,-45,-73,-127,117,28,51,21,-14,-128,-91,-98,121,4,40,0,-26,-120,-75,-112}, 152), com.pp.gossiphub.Guard.d(new byte[]{-27,-115,105,83,39,74,-27,-57,-96,-50,97,111,17,63,21,-11,-107,-86,-115}, 202)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{54,17}, 69);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{98,12,30,45,-50,-20,-102,-82,81,5}, 33) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-80,-128,-67,-108,127,95,47,4,-89,-59,-81,-117,43,66,50,17,-33,-17,-52,-78,-97,126,73,42,88,-72,-59,-84,-121,103,87,60,95,-19,-57,-93,-52}, 144) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-48,-16,-123,-49,57}, 133)));
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-97,-82,94,110,9,42,-61,-39}, 204) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{28,40,-49,-5,-102,-80,29}, 93));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{15,57,-40,-22,-119,-95}, 78).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{18,50,-61,-119,-5}, 71)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{119,21,38,82,-90}, 34));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{43,-55,-6,-10,-62}, 126)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{37,-48,-32,-108,-77,92,117,51}, 118) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-38,-18,-115,-71,84,126,95}, 155));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{87,97,0,50,-47,-7}, 22).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-34,-2,-113,-59,63}, 139)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-54,-58,-89,-123,32,77,81,50,8,-69,-43,-85,-40,65,95,39,0,-26,-45,-67,-48,66,79,62,24,-18,-40,-23,-64,85,73,42,16,-93,-19,-113,-55,-47}, 132))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-110,-73,72,116,53}, 195));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-75,-116,97,67,34,14,-23,-35,-95,-119,97,11,106,77}, 177)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-15,-80}, 173), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{92,-62,-59,-82,-121}, 102)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{27,42,-61,-3}, 76), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{124,43,0,-4,-50,-88,-126,36,69,45,19,-96}, 43) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{57,76,56,86,-13,-35,-67,-101,98,88,111,2,-30,-51,-81,-125,103,79,105,72,-85}, 25));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{7,49,-48,-30,-127,-87}, 70));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{25,47,-56,-20,-98}, 75), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-64,-96,-125,105,72,62,12,-20,-121,36,101,-90,3,3,20,-12,-16,-109,-114,-123,117,89,48,22,-16,-106,-71,-99,101,87,113,20,-18,-38,-84,-62,37,4}, 144));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-91}, 196).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-29,-40,-82,-104,41,79,38,11,-32,-124,-95,-115,96,82,91,126,27,-11,-55,-87,-115,52,23,34,29,-15,-35,-14,-123,113,95,110,62,-11,-59,-87,-55,73,75,42,75}, 110));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{89,113,5,55,-35}, 21).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-98,-84,92,116,119,94,-40,-11,-117,-46}, 188) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-102,108,66,37,59,94,-67,94,91,88,57,24,20,25,-4,-38,-96,-56,49}, 196) + cn + com.pp.gossiphub.Guard.d(new byte[]{124,91,-26,-103,-8,-69,96,27}, 92) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{71,81,50,22,-24,-112,45,110,-81,12,24,15,-27,-51,-92,-110,37,103,44,11,-17,-45,-97,-15,-35,78,84,57,18,-3,-61,-91,-43,59,19,1,5,-15,-56,-85,-51,42,11,11,25,-8,-53,-65}, 21));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{100,47,27,-9,-42,-74,-47,56,108,33,4,-30,-40,-22}, 55) + cn + com.pp.gossiphub.Guard.d(new byte[]{7,-92,-27,38,-125,-114,-105,46}, 39) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,44,12,-89,-122,39,100,-95,2,97,35,16,-9,-45,-81,-63,58}, 205) + cn + com.pp.gossiphub.Guard.d(new byte[]{12,107,22,-87,-120,-127,-109,96,72,121,66}, 44) + en + com.pp.gossiphub.Guard.d(new byte[]{51,18,45,80,-81,-30,-69,-62}, 19) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-2,-37,-67,-127,55,-44,-43,-42,-77,-31,-76,-100,106,77,57,76,-56,-59,-96,-122,116,6,106,68,-59,-41,-92,-116,-33,49,29,30,20,-11,-54,-84,-41,57,21,24,22,-28,-44,-68,-49,40,13,13,27,-6,-59,-79}, 124));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-64,-43,-53,-79,-48,79,66,52,26,-3,-45,-10,-74,124,82,61,2,-80,-20,-68,-104,101,88,47,27}, 129)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-28,-46,-72,-97,125,24,119,-108,21,22,-13,-46,82,95,38,0,-2,-106,-21}, 126) + cn + com.pp.gossiphub.Guard.d(new byte[]{-24,-57,122,5,100,38,-20,-60,-78,-72,-121,39,28}, 200) + en + com.pp.gossiphub.Guard.d(new byte[]{105,72,-5,-122,-27,-88,117,12}, 73) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-128,101,71,59,65,98,31,28,-3,-81,126,86,60,27,-29,-106,-106,-101,122,92,34,80,-96,-114,-98,-103,121,77,44,72,-88,-122,-126,-127,110,81,97,79,95,-46,-40,-86,-98,118,25,126,87,-41,-59,-92,-97,107}, 198));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-52,-39,-65,-123,36,123,62,8,-26,-63,-89,-62}, 141) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{100,47,27,-9,-42,-74,-47,48,-51,-50,-49,-84,-117,-113,-121,50}, 55) + en + com.pp.gossiphub.Guard.d(new byte[]{-106,-87,-44,80,92,107}, 182) + cn + com.pp.gossiphub.Guard.d(new byte[]{-94,-35,-32,-104,-109,39}, 130) + gm + com.pp.gossiphub.Guard.d(new byte[]{100,31,-94,-19,-74,-15}, 68) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-27,-2,-38,-92,-36,-7,-70,-5,88,-60,-45,-95,-44,80,93,56,30,-4,-114,-30,-52,76,79,36,27,-89,-119,-27,-95,109,71,51,7,6,-66,-110,-4,-73,127,79,61,27,-74,-109,-12,-78,98,65,60,22}, 97));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-34,-43,-91,-119,108,76,103,78,-64,-54,-29}, 141) + en + com.pp.gossiphub.Guard.d(new byte[]{-121,36,101,-90,3,1,15,-96}, 167) + cn + com.pp.gossiphub.Guard.d(new byte[]{54,-41,-44,-47,-78,-10,-67,-49}, 22) + gm + com.pp.gossiphub.Guard.d(new byte[]{52,-47,-46,-45,-80,-29,-72,-61}, 20) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{63,-60}, 115).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{26,16,-30,-42,-66,-47,114,86,62,12,-1,-40,-81,-115,40,83,41,69,-56,-43,-20}, 86) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{126,82,-68}, 94) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-12,-43,-73,-108,125,80,48,83,112,49,114,-49,77,66,33,27,-26,-52,-68,-126,38,20,100,2,-31,-43,-87,-80,-112,61,83,41,90,-21,-35,-72,-122,112,90,115,21,-16,-35,-86,-50,121,67,107,24,-20,-50,-75,-125,118,76}, 123));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-83,-97,117,24,34,24,-7,-37,-80,-103,116,84,111,67,-77,-116,-121,-100,39}, 157) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72,76,113,16,32}, 120).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{115,60,4,-69,-10,-81,-42,55}, 62) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{105,1,-23,-122}, 73) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-34,-57,-2}, 146) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-118,-83,-121,98,85,43,67,-9,-126,-92,-104,-106,109,73,124,18,-12,-103,-84,-97,127,70,116,20,-13,-36,-75,-49,38,96,45,19,-80,-119,-124,-111,40}, 170) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{104,37,27,-94,-51,-91,-87,-101,113,28,50,9,-71,-12,-95,-40}, 37) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-126,-30,-83,118,49}, 163) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-72,-34,-72,-125,117,95,59,21,-66}, 152)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{73,124,10,33,-45,-22,-101,-72}, 26).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{38,-15,-63,-92,-108,48,108,33,4,-30,-40,-22,-62}, 117) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-114,-116,-113,127,67,63,13}, 174));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{41,-9,-64,-90,-112,114,0,23}, 102)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{22,126,80,-94,-101,-15}, 63)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-14,19,-112,-115,110,47,-29,-54,-72,-115,40,100,41,12,-22,-48,-30,-55}, 210)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{126,86,-72,-118,-13,-39,36,0,127}, 87));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{94,127,60,121,-38,74,93,59,26,-75,-103,-19,-46,58}, 126)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-120,111,93,119,53,-6,-35,-67,-127,49,27}, 188) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-69,-100,-7,-70,120,87,39,16,-77,-103,-28,-64,63,15}, 155) : com.pp.gossiphub.Guard.d(new byte[]{-117,-117,-103,120,75,47,0,-32,-126}, 171))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{86,114}, 20).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-108,108,115,30,31,19,-12,-55,-83,-40,86,70,37,24,-6,-41,-75,-48,39,109,34,5,-27,-39,-23}, 194) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{1,60,127,57,-8,-47,-88,-38}, 33) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{102,42,9,-92,-62,-76,-128,105,115,95,63,16,-2,-102,-85,-99,100,89,32,6,-16,-41,-94,-48,122,94,41,13,-1,-49,-83,-56,102,83,49,11,-18,-61,-75,-119,-100,127,81,48,2}, 39));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,100,75,102,39,-21,-52,-79,-107,32,94,78,45,16,-14,-33,-67,-39}, 202)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{13,41,-61,-9,-125,-70}, 72);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{32,-61,-24}, 103).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-16,-35,-74,-103,111,73,121,11,-14,-62,-11,-128,124,18}, 128) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{8,24,-9,-54,-84,-127,103,2,-93,-32,-35,-66,-15,-77,-104,113,25,14,22,-6,-64,-79,-45,121,84,53,31,-3,-115,-98,-124,105,66,45,19,-11,-123,-94,-106,110,77}, 73));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-123,-103,118,95,54,6,-30,-112,-83,-127,98,95,63,15,-19,-120,-77,-119,37}, 215) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121,9,59,2,-14,-123,-80,-116,34}, 142) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{108,60,27,-26,-64,-83,-125,38,-57,-60,-63,-94,-30,-81,-77,-110,120,95,47,90,-88,-104,-76,-103,124,90,115,93,-79,-62,-86,-127,125,73,37,74,-3,-57,-25,-108,96,66,49,7,-14,-56}, 45));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{111,36,3,-25,-37,-25,-53,59,4}, 44) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-39,-35,-87,-128,99,5,55,6,-10,-127,-76,-80,-34,81,74,117}, 138) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{101,47,17,-4,-121,-75,-111,101,68,39,65,-17,-19,-98,-81,-103,104,78,56,10,-29,-106,-96,-124,119,83,37,21,-4,-114,-71,-125,43,102,63,70}, 43) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{44,-22,-36,-69,-98,58,74,61,3,-74,-104,-22,-45,94,71,126}, 127) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-104}, 151).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-28,-86,-117,112,86}, 166) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-31,-83,-114,115,107,91,47,15}, 163) : com.pp.gossiphub.Guard.d(new byte[]{-63,-64,-87,-112}, 134)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-22,-125,-89,78}, 173).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{7,12,-21,-49,-77}, 68) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{60,-20,-35,-69}, 122) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{14,9,-23,-35,-68}, 93) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{105,45,21,-25,-46}, 37) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-71,-115,102,67,39,9}, 174) : com.pp.gossiphub.Guard.d(new byte[]{3,11,-31,-47,-91,-104}, 70))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-115,-65,-114,126,9,60,8,-90}, 173) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{29,11,-22,-43,-79,-110,114,21,-74,-13,48,-111,-126,-118,97,93,41,5,-86,-122,-24,-125,105,5,117,67,-17,-50,-74,-70,-34,105,83,123,8,-4,-34,-91,-109,102,92,115,58,-60,-12}, 92));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{64,82,-96,-99}, 96) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{55,-54,-29}, 112).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-108,125,92,110,30,-23,-33,-22,-99,103,7}, 210) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-22,-55,-76,-98,115,81,116,-111,18,19,-16,-68,126,72,34,15,-86,-104,-24,-96,99,72,100,12,-16,-127,-78,-70,-111,109,89,53,90,-54,-48,-72,-122,53,64,60,82,-30,-55,-95,-115,45,100,30,46}, 123));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-29,-90,-113,114,0,18,96,93}, 164) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{21,124,32,-30,-44,-66,-117,46,28,108,31,-27,-119,-69,-98,104,70,109}, 53)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-119,108,74,48,66,-14,-59,-53,-2,-119,115,27}, 199) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-14,-47,-84,-74,-101,121,28,-71,-6,59,-104,-108,-103,121,88,54,17,-27,-112,-96,-100,45,95,59,15,-25,-52,-25,-41,37,103,44,11,-17,-128,-53,-79,-35,111,66,52,26,-72,-1,-125,-79}, 99));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-7,-74,-111,121,69,117,22,-4,-35,-94,-124,106,74,109,24,-28,-118}, 186) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-70,-106,96,86,41,79,-3,-56,-72,-53,126,70,104}, 181) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-124,99,94,56,21,-21,-114,47,108,-87,10,26,24,-30,-56,-95,-60,50,2,36,14,26,-20,-38,-91,-37,115,87,120,16,-9,-40,-79,-45,102,94,112,29,-21,-53,-66,-114,121,65}, 213));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{94,84,60,10,-16,-49,-11,-106,124,93,34,4,-22,-54,-19,-104,100,10}, 27) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{13,41,-61,-9,-125,-70}, 72);
            if (com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-111,-72}, 159).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-29,-122,-81}, 164).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{2,53,-35,-8,-120}, 81).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{102,60,17,-6,-43,-69,-99}, 52) : (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{92,81,52,18,-24}, 31) : com.pp.gossiphub.Guard.d(new byte[]{9,13,-7,-48,-77}, 90)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{55,-54,-29}, 112).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{83,95,32,29,-7}, 17) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-52,-62,-93,-104,126,76,58,20}, 142) : com.pp.gossiphub.Guard.d(new byte[]{102,37,50,13}, 33))) : (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-42,-37,-70,-100,98}, 149) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-38,-78}, 129) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-114,-120,118,122,77}, 194) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{123,51,7,-24,-51,-83,-125}, 40) : com.pp.gossiphub.Guard.d(new byte[]{126,57,25,-19,-52}, 45))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{17,36,-46,-55,-5}, 66).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-108,-125,119,82,38,66,-62,-49,-42,-80}, 199) : (com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-102}, 153).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{52,-9,-36,-93}, 115) : (com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{10,7,-18,-56,-74}, 73) : com.pp.gossiphub.Guard.d(new byte[]{114,56,16,-26,-44,-85}, 55)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{120,59,-7,-42,-65,-106,118,17,16,79}, 88) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-85,-105,107,89,123,-104,25,26,-9}, 161) + fName + com.pp.gossiphub.Guard.d(new byte[]{10,58,28,-26,-33,-74,-60,101,87,45,12,95,-23,-43,-75,-105,127,25,40,27,-9,-52,-67,-99,117}, 42));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{72,-53,-55,-90,-113,102,70,97,32,95}, 104) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-85,-26,-90,-117,108,6,55,1,-17,-57,-96,-109,-102,122}, 139));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-118,-123,-121,100,77,101,43,-59,-28}, 170)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-39,-29}, 152).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-59,-91,-99,40,85,51,11,-22,-54,-84,-122}, 171))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{61,-41,-10,-125,-89,67,105}, 114), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-36,-104}, 138);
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
