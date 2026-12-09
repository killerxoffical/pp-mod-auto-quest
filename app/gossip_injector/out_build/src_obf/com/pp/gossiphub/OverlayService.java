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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{72,33,30,-1,-62,-70,-127,105,85,36,10,-10}, 47);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{121,50,15,-24,-45,-87,-40,95,87,39,22,-4,-64}, 62);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{29,-14,-47,-11,-105,124,74,48,19,-14,-43,-66,-105,98,30,40,1,-2,-33,-94,-102,97,73,53,4,-22,-42}, 126);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-80,70,116,11}, 183);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{69,-91,-124}, 118);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76,-85}, 31);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{105,76,-85}, 93);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-79,-105}, 131);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{93,-69,-102,-7,-40}, 108);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-122,-28,-61}, 181);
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
        return com.pp.gossiphub.Guard.d(new byte[]{106,88,53,30,-15,-57,-70,-104,100}, 24).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,49,13,-30,-53,-38,-86,-45,116,82,46}, 199).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-42,-68,-110,125,66,51,29,-5,-60,-65,-114,120}, 181).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-120,42,113,35,24,-57,-2,-45,-76,-110,124,20,26,16,-10,-39,-90,-73,97,71,56,3,-22,-36}, 167).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-16,-64,-88,-128,123,65,32,5,-27,-49,-69}, 147).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,93,54,29,-7,-55,-71,-109,125,73,32,72,-26,-42,-70,-110,117,79,82,55,19,-7,-55}, 180).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{51,11,-17,-54,-34,-77}, 67).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,88,46,8,-85,-50,-94,-113}, 172).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{49,6,-14,-43,-66,-98,107,65,58,2}, 85).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,105,76,33,14,-92,-51,-70,-122,97,74,42,7,-19,-42,-82}, 146).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-73,-66,-120,120,84,52,22,-3}, 192).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-95,-79,-102,51,93,34,23,-73,-49,-69,-123}, 68).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{88,49,14,-17,-46,-86,-111,121,69,52,26,-26}, 63).equalsIgnoreCase(activeGameId);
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
        if (isWaveholdMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{75,42,38,-12,-33,-90,-86,120,90,49}, 59), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-124,109,120,47,1}, 171)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-29,-78,-98}, 64))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{103,85,61,7,-21,-59,-82,-114,86,79,38,11,-32}, 17), com.pp.gossiphub.Guard.d(new byte[]{95,56,5,-26,-35,-93,-102,112,66,45,1,-1}, 56));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{-95,-118,119,80,43,17,-24,-2,-52,-65,-109,105}, 198);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-65,-106,123,80,11,7,-5,-59,-68,-118}, 216)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{81,52,25,-10,-19,-91,-103,123,66,40}, 54))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{29,-17,-37,-95,-127,111,64,32,60,-27,-64,-83,-70,-95,105,85,47,22,-4}, 107), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{8,22,-5,-36,-77,-127,52,123,59,5}, 90)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-63,-55,-95,-80,-115,61,127,41,15,-16,-53,-78,-124}, 130)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-126,-110,-122,110,73,51,91,-41,-48,-74,-110,100,21,0,10,-15,-34,-65,-127}, 193)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-59,-35,-67,-46,91,81,34}, 149)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-18,-69,-119,96,73,43,68,-57,-51,-74,-114}, 170)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-124,-109,103,85,39,1,-31,-56,-15,-90,104,91,51,70,-42,-48,-94,-116,101}, 211)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{81,90,39,0,-5,-63,-16,-89,111,95,46,4,-8}, 22) : activeGameId))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{40,15,-32,-55,-108,-102,98,79}, 79)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{123,90,55,28,-57,-57,-67,-110}, 28))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-77,-127,113,75,39,9,26,-6,-30,-69,-102,119,92,7,7,-3,-46}, 197), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{59,24,-5,-101,-90,-100,113,90,53,27,-96,-59,-91,-97}, 88)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{70,43,14,-84,-13,-95,-90,-71,124,81,50,20,-2,-106,-108,-98,116,91,32,49,-29,-59,-90,-99,104,94}, 37)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-62,-81,-78,-48,112,69,40,14,-4,-54,-82,-126,116,83,125,17,-29,-55,-65,-102,98,65,34,4,-20,-38}, 161)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{11,-24,-53,-21,-108,106,76,111,10,30,-13}, 104)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{51,0,-29,-125,-85,-118,103,76,102,3,-12,-60,-93,-116,108,69,47,40,16}, 80)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{34,15,18,-80,-36,-78,-97,52,88,33,26,-72,-62,-72,-128}, 65)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,119,92,42,16,-13,-46,-75,-98,119,66,126,8,-31,-34,-65,-126,122,65,41,21,-28,-54,-74}, 158) : ""))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{11,-28,-39,-70,-127,119,78,36,22,-31,-51,-77}, 108) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-105,-122,97,84,50,54,10,-28,-100,-102,-106,124,74,35}, 196), com.pp.gossiphub.Guard.d(new byte[]{61,-21,-54,-7,-111,121,66,48,19,-31,-37,-91,-119,47,88,40,30,-30,-52,-96,-117,102,82,44,11,-19,-126,-89,-127,-106,114,88,56,85}, 124));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-89,-122,74,88,59,2,-50,-36,-90,-115}, 215), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-103,70,93,58,23,-4,-40}, 188), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{45,-8,-49,-88,-109,118,86,119,36,-16,-59,-90,-101,99,85,43}, 126), com.pp.gossiphub.Guard.d(new byte[]{59,-26,-52,-87,-108,99,5,40,12,-27,-127,-87,-79,-34,105,83,123,42,-55,-104,-101,-66,69,20,53,27,-29,-61,-69,-64}, 107));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{33,-53,-7,-109,-82,88,123}, 111).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-115,-120,105,70,61,9,-14,-123,-21,-61,67,66,35,58,13,-18,-100,-103,-106,118,91,60,19,-15}, 204),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-27,-89,-117,106,70,38,65,-17,-19,-98,-82,-103,104,73,48,23,-7,-106,-89,-111,101,93,58,21,-21,-114,-81,-107,43,107,45,5,-18,-56,-21}, 167) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{16,-9,-40,-79,-84,123,85}, 119), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-12,-37,-92}, 159), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{9,-13,-38,-96,-102,98,85,26,5,-9}, 108), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{16,-26,-64,-80,-124,102,65,35,51,-17,-53,-80,-101}, 116), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-35,-87,-107,109,95}, 159), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-61,-112,-117,117,92,34,24,-20,-52}, 145), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{26,55,-36,-6,-121}, 87).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-47,-60,-78,-87,-101,111,28,22,27,-16,-42,-93,-109,123,85,61,17,-12}, 130), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{56,-4,-49,-85,-99,109,7,20,0,-11,-42,-85,-109,101,123,30,117}, 109) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{-48,-112,-94,-113,99,72,42,30,-26,-38,-66,-58,100,84,51,66,-12,-48,-37,-65,-119,121,27,51,10,-72,-59,-77,-124,97,90,32,20,-12,-127,-18,-67,96,78,43,26,-19,-121,-87,-107,97,77,98,49,-48,-65,-14,-107,-84,59,78,54,88,-30,-58,-79,-107,103,87,127}, 145));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{104,42,1,-28,-50,-52,-69,-35,89,67,42,16,-22,-46,-78,-43,59,19,0,20,-26,-64,-91,-120,104}, 36),
                                    com.pp.gossiphub.Guard.d(new byte[]{108,47,8,-17,-38,-69,-57,96,74,54,67}, 45) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{82,-26,-47,-68,-50,127,73,61,5,-30,-51,-93,-58,106,86,99,7,-7,-48,-42,-84,-104,120,21}, 114));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{78,-77}, 116) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{127,31,37,-39}, 44).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{62,25,-6,-45,-118,-99,119}, 89))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-44,-113,-122,106}, 84))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{109,24,40,-36,-5,-108,-67,107}, 62) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{23,125,15,46,-40,-5,-97}, 29));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{12,-30,-10,-95,-119,108}, 107), com.pp.gossiphub.Guard.d(new byte[]{31,62,-83,-32,-125,-70,41,123,34,20,-13,-51,-96,-121}, 79), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{68,42,62,-23,-15,-44}, 35))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{14,45,-68,-9,-110,-87}, 94))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{76,105,42,107,-56,85,67,36,0,-6}, 108))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-64,-1,-18,-95,68,123}, 144))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{73,106,39,100,-59,86,70,35,5,-7}, 105))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{66,97,112,35,-58,-3,-20}, 18) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{121,41,9,-29,-55,-28,-79,103,82,52,48,12,-8,-40,-6}, 41)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{119,22,69,-56,-21,-110}, 39));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{70,109,29,49,-65,-98,-31}, 21), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{55,-63,-32,-110,-79,89}, 118)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-80,-109,121,88,46,16,-10,-48,-10,-127,123,19}, 160) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{73,-88,-117}, 103));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-52,-92,-110,-104,103}, 131)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-103,-112,102,68,102,36,-24,-49}, 202)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{84,126,10,60,-54,-11}, 17));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-22}, 156), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-128}, 114), com.pp.gossiphub.Guard.d(new byte[]{-101,-8,-39}, 162), com.pp.gossiphub.Guard.d(new byte[]{79,-87,-117,-22}, 125), com.pp.gossiphub.Guard.d(new byte[]{74,-82,-115,-20}, 127), com.pp.gossiphub.Guard.d(new byte[]{-105,-11,-44,51,18}, 166) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-125,-111,112,115,71,125,57,-11,-33,-85,-97,110}, 194)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{114,24,42,-34,-10}, 62).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{127,55,7,-11,-61,-18,-128,121,88,62,73,-22,-62,-26,-124,112,3,46,4,-31,-20,-54,-3,-51,58}, 51)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-98,108,90,103,7,-91,-46,-94,-114,104,68,31,18,24,-22,-34,-74,-39,48,6,118,88,-76}, 172) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-103,-110,106,17,28,25,-96,-115}, 212) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{83,-5,-33,-16}, 115) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{120,37,92}, 52) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{53,80,60,23,-30,-34,-24,-102,45,73,51,3,-6,-36,-25,4,-123,-122,99,48,-32,-50,-40,-69,-57,60,119,44,87,-72,-122,-10,-40,52}, 21) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-85,-59,-89,-124,126,6,34,11,-26,-47,-31,-107,-113,62,73,51,91,-42,-49,-10}, 139) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-127,-85,95,119,7,53,-61,-46}, 151) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{54,-63,-15,-108,-92}, 101).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{80,90,39,23,-29,-112,-2,-50,32,12,114,83,-80,-111,-2,-33,60}, 21)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{102,44,21,-27,-19,-98,-114,-103,105,76,60,88,-44,-39,-68,-102,51,68,48,28,-6,-53,-19,-60,58,10,100,72,-66,-97,-4,-35,58,27,120,73}, 35));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{104,38,7,-12,-46,-84,-118,100,2,18,5,13,-24,-40,-4,-35,58,123,55,22,-28,-47,-12,-80,125,88,62,28,-96,-125,-30}, 42));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-2,-119,-71,92,108,23,37,-55,-22,-105,-73,126}, 173) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{93,124,21}, 26).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-122,-84,68,114,120,7}, 195).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{107,14,39}, 44).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-114,-92,76,122,0,63}, 203).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{100,34,13,-31,-120,-79,-121,105,81,38,66,-87}, 44) + qv + com.pp.gossiphub.Guard.d(new byte[]{53,27,59,9,-24,-37,-65,-112,112,19,-80,-15,50,-113,-102,-124,124,17,106,85,-75,-121,-14,-43,52,3,43,18,-96,-20,-33,-69,-103,104,78,121,25,-7,-62,-68,-39,113,83,63}, 28));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-5,-126,-78,121}, 168) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{62,80,-4}, 66) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-30,-120,-70,78,102}, 174).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-60,-22,-117,-80,86,126,1,19,50,-31}, 134) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-105,-90,80,119,5}, 196).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-5,-114,-66,95,99,29,11}, 189) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-82,-63,108,124,11,63,-38,-18}, 210));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{36,-45,-27,-6,-124,-72,96}, 98) + sv + com.pp.gossiphub.Guard.d(new byte[]{-9,-101,-75,-69,66,116,19,33}, 139));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{4,51,-59,-38,-28,-104,-128}, 66) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{44,95,-14}, 80) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{108,27,45,-62,-4,-128,-104}, 42) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{60,110,2}, 64) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{15,11,-1,-36,-68,-51,54,115,53,0,-26}, 92)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{117,55,16,-28,-38,-68,-120,127,11,13,28,-31,-61,-93}, 51)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{100,35,84,-61,64,64,35,52}, 134));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{30,29,-2,-39,-88,-119,57,104,54,3,-26,-47,-73}, 95)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-60,-74,-100,49,96,31,78,-63,-28,-101,-54,104,88,55,70,-15,-53,-29,-127,110,78,75,55,19,-23,-34,-12}, 149));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{86,72,50,24,-75,-28,-125,-46,93,120,31}, 25), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{40,-26,-58,-69,-126}, 107), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{58,-36,-24,-106,-70,69,118,22,46,-44,-34,-18}, 105));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{33,10,-22,-46,-15,-67,115,75,61,87,-27,-63,-69,-125,98,84,52}, 96)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{125,46,14,-10,-107,-109,-124,124,66,54,82,-30,-60,-96,-98,125,73,47}, 60)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,110,54,-32,-48,-97,-83,-119,115,75,42,28,-4}, 199) : com.pp.gossiphub.Guard.d(new byte[]{111,4,76,-54,-33,-67,-121,39,118,41,5,-6,-126,-78,-108,-112,110,77,57,31}, 46)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-103,-126,98,90,121,53,-5,-61,-75,-49,65,99,108,-119,10,11,-24,-77,103,85,100,1,-9,-61,-94,-77,-101,61,72,52,90,-22,-52,-72,-122}, 216)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-125,-108,116,112,19,25,14,-14,-52,-68,-40,88,120,117,-106,19,16,-15,-92,110,94,109,14,-2,-56,-85,-124,98,6,49,11,-93,-47,-75,-113,-113}, 194)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-14,-89,-123,127,2,26,12,-4,-117,-123,-89,40,-59,-58,-57,-92,-9,-93,-111,32,125,75,63,30,-9,-33,-7,-116,120,22,38,0,-4,-62}, 179) : com.pp.gossiphub.Guard.d(new byte[]{96,9,127,49,-45,-100,57,122,-69,24,3,23,-27,-108,-79,-121,115,82,35,11,-83,-40,-92,-54,122,92,40,22}, 33)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-126,99,65,126,67,-47,-64,-90,-70}, 169);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-106,-108,102,71,37,90,95,-54,-56,-82,-103,117}, 197);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{98,32,10,-21,-55,-10,-53,76,72,59,19}, 49);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{114,5,11,33,-50,-20,-98,-65,93,68}, 33) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{9,96}, 41) + ms + com.pp.gossiphub.Guard.d(new byte[]{-29,-34,-27}, 142));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-12,-127,-89,93,101,17,63,-14}, 181) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-14,-89,-123,127,2,8,4,-2,-50,-22,-90,70}, 179)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{43,-4,-36,-88,-53,67,77,49,7}, 106)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-31,-57,-67,-36,84,93,39,27,-23,-117,-123,-89}, 117)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-24,-67,-109,105,8,0,17,-21,-41,-91}, 169)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,44,12,-8,-101,-127,-107,99,18,30,62}, 58)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-116,-108,-66,-114}, 37)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-27,-85,77}, 135)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-4,-12,-78,103,69,63,79,-34,-63,-83,-110}, 150)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{34,-34,-32,-102,-66,113,28,55,90,-11,-104,-69,-42}, 114));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{73,119,7,35,-59,-56}, 25) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-75,-123,105,64,38,0,-90,-55,-83,-107,103,1,39,62,19,-8,-100,-65,-101,109,89,121,88,-69}, 173));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-106,-93,65,123,12,52,-40,-2,-117}, 215));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-3,-42,-85,-124,127,69,60,18,-32,-45,-65,-99}, 154).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-32,-34,-77,-124,107,89,36,2,-2}, 146).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{63,19,-5,-42,-85,-108,100,64,61,0,-9,-61}, 92).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{56,8,-32,-56,-93,-103,120,93,61,23,-29}, 91).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{81,41,49,20,-4,-47}, 33).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{27,-20,-36,-69,-108,116,93,55,0,-8}, 127).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{83,34,20,-28,-56,-48,-78,-103}, 36).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-94,-126}, 147);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{109,75,-86,-119,-24}, 92);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-86}, 116);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{80,-76}, 98);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-101,-98,104,70,100,34,-18,-51}, 200)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-6,-109,-73,94}, 189));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{68,-91,-126}, 125);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-80,-81,-114,-19}, 97);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{87,-76,-107}, 110);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{96,68}, 82);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-17,-94,-108,122,24,22,26,-7}, 188)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-72,-103,-122}, 129);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{93,-69,-102,-7,-40,55}, 108);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-117,-22,-55}, 156);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{117,83}, 71);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-38,-84,-126,32,94,82,49}, 132)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-10,-41}, 207);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{102,66,-95,-128,-1}, 83);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{102,70,-94}, 84);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{31,121}, 45);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-103,-112,102,68,102,36,-24,-49}, 202)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{25,6}, 32);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96}, 20);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-22,-55}, 156);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{2,122}, 48);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{58,-15,-55,-91,-59,69,79,46}, 105)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{48,-39,-7,-112}, 119));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-69,-104}, 130);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61,28,123}, 207);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-71,-105,-10,-43}, 136);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{113,87}, 67);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{13,4,-14,-40,-6,-72,116,91}, 94)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{111,8,42,-63}, 40));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-29,-33,62}, 208);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{40,12,107,74,-87}, 29);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{7,98,65}, 51);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-80,-108}, 130);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{88,-72,-105,-10,-43}, 105);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-89,-109,127,27,27,21,-12}, 191)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-9,-47,48}, 194);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34,61,28,123}, 176);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-114,-19,-52}, 159);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-73,-111}, 133);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{63,-14,-60,-86,-56,70,74,41}, 108)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-119,104,64,39,23,-21,-49,-89,-1,-118,114,28}, 169) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{121,88,-69}, 87));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-115,-91,-87,91,113}, 193).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-68,-100}, 141), com.pp.gossiphub.Guard.d(new byte[]{-13,-43}, 193), com.pp.gossiphub.Guard.d(new byte[]{-117,-19}, 190), com.pp.gossiphub.Guard.d(new byte[]{94,-67}, 105), com.pp.gossiphub.Guard.d(new byte[]{-102,-14}, 163), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-6,-33}, 203), com.pp.gossiphub.Guard.d(new byte[]{-16,-41}, 195), com.pp.gossiphub.Guard.d(new byte[]{-101,-7}, 173), com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98}, 112), com.pp.gossiphub.Guard.d(new byte[]{-92,-122,-26}, 149), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-30,-117,-81,70}, 165).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{99,65,-96,-97}, 82), com.pp.gossiphub.Guard.d(new byte[]{-111,-13,-46,49}, 164), com.pp.gossiphub.Guard.d(new byte[]{16,116,80,79,-82}, 34), com.pp.gossiphub.Guard.d(new byte[]{25,119,86,-75,-108,-13}, 40), com.pp.gossiphub.Guard.d(new byte[]{42,14,109,76,-85,-118}, 31), com.pp.gossiphub.Guard.d(new byte[]{14,110,77,-84,-117,-22,-55}, 63) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,70}, 87), com.pp.gossiphub.Guard.d(new byte[]{-67,-101}, 143), com.pp.gossiphub.Guard.d(new byte[]{108,72}, 89), com.pp.gossiphub.Guard.d(new byte[]{-31,-50}, 216), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-118}, 124), com.pp.gossiphub.Guard.d(new byte[]{0,97,78}, 57) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-12,-99,-67,84}, 179).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,70,-91,-124}, 87), com.pp.gossiphub.Guard.d(new byte[]{69,-65,-98,-3}, 112), com.pp.gossiphub.Guard.d(new byte[]{-78,-86,-114,-19,-52}, 128), com.pp.gossiphub.Guard.d(new byte[]{-125,-31,-64,63,30,125}, 178), com.pp.gossiphub.Guard.d(new byte[]{-114,-22,-55,40,7,102}, 187), com.pp.gossiphub.Guard.d(new byte[]{-16,-47,62,31,124,93}, 201) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{68,-96,-124}, 118), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84}, 94), com.pp.gossiphub.Guard.d(new byte[]{32,1,110}, 25), com.pp.gossiphub.Guard.d(new byte[]{119,81,-80,-81}, 66), com.pp.gossiphub.Guard.d(new byte[]{-31,-50,47,12}, 216) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-74,-106,-11}, 135), com.pp.gossiphub.Guard.d(new byte[]{33,3,98}, 20), com.pp.gossiphub.Guard.d(new byte[]{76,-84,-117,-22}, 125), com.pp.gossiphub.Guard.d(new byte[]{84,-80,-81,-114}, 97), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-53,42,9}, 189), com.pp.gossiphub.Guard.d(new byte[]{-92,-123,-30,-61,32}, 157) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{-14,-22,-50,45,12}, 192), com.pp.gossiphub.Guard.d(new byte[]{-70,-102,-7,-40,55,22}, 139), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51,44,11,106}, 191), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33,0,127,94}, 180), com.pp.gossiphub.Guard.d(new byte[]{42,11,104,73,-74,-105,-12}, 19) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-85,-115}, 158), com.pp.gossiphub.Guard.d(new byte[]{-88,-120,-25}, 153), com.pp.gossiphub.Guard.d(new byte[]{88,-68,-104}, 106), com.pp.gossiphub.Guard.d(new byte[]{38,2,97}, 19), com.pp.gossiphub.Guard.d(new byte[]{8,105,86}, 49), com.pp.gossiphub.Guard.d(new byte[]{-2,-33,60,29}, 199) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,101,68}, 54), com.pp.gossiphub.Guard.d(new byte[]{-11,-17,-50}, 192), com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48}, 131), com.pp.gossiphub.Guard.d(new byte[]{3,101,68,-93}, 54), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,58,25,120}, 204), com.pp.gossiphub.Guard.d(new byte[]{104,72,-89,-122,-27,-60}, 89) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-20,-123,-91,76}, 171).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-89,-123,-28,-61}, 150), com.pp.gossiphub.Guard.d(new byte[]{28,120,87,-74}, 41), com.pp.gossiphub.Guard.d(new byte[]{13,107,77,-84,-117}, 63), com.pp.gossiphub.Guard.d(new byte[]{26,122,89,-72,-105,-10}, 43), com.pp.gossiphub.Guard.d(new byte[]{-85,-115,-20,-53,42,9}, 158), com.pp.gossiphub.Guard.d(new byte[]{-6,-37,56,25,6,103}, 195) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{22,60,-44,-30,-120,-73}, 83).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{45,14}, 28), com.pp.gossiphub.Guard.d(new byte[]{6,98}, 51), com.pp.gossiphub.Guard.d(new byte[]{0,97}, 57), com.pp.gossiphub.Guard.d(new byte[]{72,-84,-120}, 122), com.pp.gossiphub.Guard.d(new byte[]{35,0,97}, 26) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-18}, 188), com.pp.gossiphub.Guard.d(new byte[]{6,102,69}, 55), com.pp.gossiphub.Guard.d(new byte[]{7,97,67}, 53), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79}, 67), com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98,-3}, 112), com.pp.gossiphub.Guard.d(new byte[]{16,113,94,-65}, 41) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-115,-90,68,99}, 202).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{82,-78,-111,-16}, 99), com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62,29}, 208), com.pp.gossiphub.Guard.d(new byte[]{107,77,-89,-122,-27}, 89), com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113,-18,-51}, 98), com.pp.gossiphub.Guard.d(new byte[]{-85,-115,-20,-53,42,9}, 158), com.pp.gossiphub.Guard.d(new byte[]{31,124,93,-70,-101,-8}, 38) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-107,-13}, 164), com.pp.gossiphub.Guard.d(new byte[]{71,-95}, 117), com.pp.gossiphub.Guard.d(new byte[]{-98,-6}, 171), com.pp.gossiphub.Guard.d(new byte[]{45,10}, 20), com.pp.gossiphub.Guard.d(new byte[]{36,0,100}, 22), com.pp.gossiphub.Guard.d(new byte[]{-107,-14,-45}, 172) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{7,97,64}, 50), com.pp.gossiphub.Guard.d(new byte[]{72,-88,-121,-26}, 121), com.pp.gossiphub.Guard.d(new byte[]{0,100,67,-94}, 53), com.pp.gossiphub.Guard.d(new byte[]{81,-73,-111,-16,-17}, 99), com.pp.gossiphub.Guard.d(new byte[]{-11,-45,50,17,112,111}, 196) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,0,127,94}, 17), com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126,-31}, 116), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-45,50,17}, 165), com.pp.gossiphub.Guard.d(new byte[]{-31,-33,62,29,124,91}, 208), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{-7,-26,-57,36,5,98}, 192) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{91,115,25,41,-35,-32}, 30).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-66,-98}, 143), com.pp.gossiphub.Guard.d(new byte[]{123,93}, 73), com.pp.gossiphub.Guard.d(new byte[]{83,-75}, 102), com.pp.gossiphub.Guard.d(new byte[]{103,68}, 94), com.pp.gossiphub.Guard.d(new byte[]{-79,-105,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{106,75,-88}, 83) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-102,-6,-39}, 171), com.pp.gossiphub.Guard.d(new byte[]{-120,-20,-53}, 189), com.pp.gossiphub.Guard.d(new byte[]{117,83,-78,-111}, 68), com.pp.gossiphub.Guard.d(new byte[]{18,118,85,-76}, 39), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,34,1,96}, 212), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-19,-52,43,10}, 159) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-98,-87,89,124,12}, 205).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-74,-110,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40}, 187), com.pp.gossiphub.Guard.d(new byte[]{-84,-120,-25,-58}, 153), com.pp.gossiphub.Guard.d(new byte[]{76,-84,-117,-22,-55}, 125), com.pp.gossiphub.Guard.d(new byte[]{-111,-13,-46,49,16}, 164), com.pp.gossiphub.Guard.d(new byte[]{42,10,105,72,-89,-122}, 27) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-105,-69,82}, 185).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120}, 91), com.pp.gossiphub.Guard.d(new byte[]{2,102,69,-92}, 55), com.pp.gossiphub.Guard.d(new byte[]{107,77,-89,-122,-27}, 89), com.pp.gossiphub.Guard.d(new byte[]{34,2,97,64,-65,-98}, 19), com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-4,-37,58,25}, 142), com.pp.gossiphub.Guard.d(new byte[]{-116,-20,-53,42,9,104,71}, 189) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{86,-79,-112}, 98), com.pp.gossiphub.Guard.d(new byte[]{120,88,-73,-106}, 73), com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41,54}, 138), com.pp.gossiphub.Guard.d(new byte[]{-8,-40,55,22,117,84}, 201), com.pp.gossiphub.Guard.d(new byte[]{-79,-109,-14,-47,48,47}, 132), com.pp.gossiphub.Guard.d(new byte[]{70,-90,-123,-28,-61,34,1}, 119) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-111,-113,-18}, 160), com.pp.gossiphub.Guard.d(new byte[]{40,10,105}, 27), com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-4}, 142), com.pp.gossiphub.Guard.d(new byte[]{-92,-123,-30}, 157), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56,39}, 186), com.pp.gossiphub.Guard.d(new byte[]{-9,-43,52,19,114}, 198) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97}, 126).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{54,-43,-30}, 113).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{107,3,51,-63,-17}, 39).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-116,-70,81,99}, 170).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{50,-47,-2}, 117).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-98,-94,74}, 138).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-89,83,118,122}, 195).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{11,35,-45,-31,-113}, 71).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{36,-62,-16,-128,-88,35,10,12,33,39,-66}, 104) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{104,50,23,-11,-38,-77,-41,90,67,122}, 61)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-14,-103}, 128).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{3,16,55,-45,-17}, 64));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{125,43,10,-11,-63,-9,-75,122,93,61,1}, 60)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{99,31,44,-59,-24,-104,-72,42,6,104,38,-53,-24,-117}, 49));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-118,-102,121,68,62,70,-41,-53,-96,-119,100,84,76}, 203)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-59,-32,-122,-76,38,10,100,32,-61,-14,-120}, 107));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{42,-6,-39,-92,-98,38,102,43,10,-20,-46}, 107)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{92,108,29,59,-74,-7,-111,-91,87,125}, 26));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-26,-74,-107,104,90,98,39,-11,-6,-46}, 167)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-102,-69,64,102,113,95,-81,-3,-114,-93,89,111}, 182));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-124,-108,115,78,56,64,61,-15,-46,-81,-113}, 197)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{113,18,52,-36,-22,-9,-75,90,125,29,33}, 60));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{125,43,10,-11,-63,-9,-75,122,93,61,1}, 60)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-97,-75,93,105,20}, 178).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{122,6,63,-62,-12,-27,-73,86,112,6,37}, 42));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-5,-87,-120,123,79,117,39,-26,-64,-74,-107}, 186)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-79,91,113,20,16,94,-38,-7,-106,-87}, 196));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-77,-114,120,0,120,59,16,-17}, 133)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-113,-88,74,97}, 200).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-20,-127,-92,66,120}, 175));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-18,-66,-99,96,82,106,42,-25,-50,-88,-106}, 175)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-70,86,96,22,41}, 213).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-57,-29,-97,-53,37,9,4,46,-48,-32,-105}, 111));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{91,73,40,27,-17,-107,-104,-102,100,84,35}, 26)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-120,-87,86,112,6,48,-46}, 168));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-39,-57,-90,-103,109,19,16,30,-1,-36,-70,-120,126,88}, 152)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{22,59,-38,-4,-126}, 85));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,70,48,72,-60,-55,-84,-118,112}, 205)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-111,-69,79,123,2}, 192).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-80,66,111,8,46,62}, 197));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{87,69,36,31,-21,-111,-125,-101,111,64,37,5,-21}, 22)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-118,-93,94}, 176));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{96,48,47,18,-28,-100,-100,-97,116,75}, 33)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77,8,104,70,-58,-21,-118,-84,82}, 172));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-89,-35,95,84,51,23,-21}, 98)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{104,2,46,-40,-18,-111}, 45).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-94,-99,105,15,11,3,-23,-39,-83,-112}, 148)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-109,-74,95,98}, 212));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{5,19,-14,-51,-71,-1,-71,120,81,40}, 68)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{27,56,-33,-5,-121}, 88));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{1,47,14,-15,-59,-5,-71,118,81,57,5}, 64)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{105,28,42,-63,-13}, 58).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{77,120,14,45,-33,-103,-2,-41,84,122,21,33,-42,-111,-109,-96,71,99,108,41,-59,-26,-101,-77}, 30));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{20,4,-29,-34,-88,-48,92,75,63,26,-18}, 85)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122}, 141).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-49,-28,-101,-57,46,118,5,37,-57,-127,-4,-30,-54,45,12,114}, 107));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{120,40,7,-6,-52,-12,-76,119,92,35}, 57)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{62,-44,-4,-118,-80,79,21,124,32,-45,-9,-107,-49,50,16,127,91,-70,-128}, 123));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{117,29,33,-45,-7}, 57).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{2,21,-27,-41}, 85) : ((isRocketHit() || isPinJamMode() || isDragonDownMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-121,-121,115,86,53}, 212) : com.pp.gossiphub.Guard.d(new byte[]{101,45,17,-29,-55}, 41));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-70,81}, 184).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-17,-92,-125,103,91}, 172) : com.pp.gossiphub.Guard.d(new byte[]{-19,-79,-98,119,94,46,10}, 191);
            color = com.pp.gossiphub.Guard.d(new byte[]{-36,-11,-107,-68}, 155).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97}, 126).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-46,-5,-97,-74}, 149).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{55,-4,-37,-65,-125}, 116); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{89,117,31,43,-33,-18}, 28).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{25,11,-8,-48}, 95); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{109,33,2,-1,-33}, 47); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{62,-13,-46,-76,-118}, 125); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{116,51,23,-29,-58}, 39); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{113,48,25,-32}, 54); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-54,-57,-82,-120,118}, 137); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{102,12,36,-46,-40,-25}, 35).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{117,45,13,-15,-127,-17,-1,-78,116,74,62,9}, 37); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{113,61,30,-29,-37,-85,-97,127}, 51); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3}, 18); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{20,62,-54,-4,-118,-75}, 81).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-27,-95,-107,126,91,63,17}, 182); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{61,-4,-43,-92}, 122); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-71,80}, 183).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-128,-115,104,78,76}, 195); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-25,-113,-91,-83,89,100}, 162).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{112,58,22,-32,-42,-87}, 53); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-4,-65,-108,107}, 187); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-106,-101,122,92,34}, 213); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-17,-101,-66,66}, 139).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-120,111,93,119,53,-6,-35,-67}, 188); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{60,-33,-12}, 123).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-25,-38,-77,-114}, 160); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-108,98,72,55}, 179); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-117,-92,70,109}, 204).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-113,107,87}, 168); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-108,-73,92}, 211).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{0,3,-24,-41}, 71); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{28,22,-14,-60,-78,-115}, 89); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-97,-72,90,113}, 216), com.pp.gossiphub.Guard.d(new byte[]{108,33,4,-30,-40}, 47) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46}, 97), com.pp.gossiphub.Guard.d(new byte[]{-111,-115,98,75,90,42,14}, 195) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-110,-96,80,120}, 184), com.pp.gossiphub.Guard.d(new byte[]{56,-2,-56,-81,-126}, 107) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81), com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-66,-104,102}, 153) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-102,-74,64,118,9}, 181), com.pp.gossiphub.Guard.d(new byte[]{-24,-72,-119,103}, 174) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87), com.pp.gossiphub.Guard.d(new byte[]{19,31,-32,-35,-71}, 81) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-100,-86,88,104,0}, 208), com.pp.gossiphub.Guard.d(new byte[]{-54,-64,-78,-122,110}, 134) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71), com.pp.gossiphub.Guard.d(new byte[]{14,3,-30,-60,-70}, 77) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-64,-22,-122,-80,70,121}, 133), com.pp.gossiphub.Guard.d(new byte[]{-106,-111,113,69,36}, 197) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-105,-68}, 179), com.pp.gossiphub.Guard.d(new byte[]{9,8,-31,-40}, 78) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{60,-54,-8,-120,-96}, 112), com.pp.gossiphub.Guard.d(new byte[]{-64,-50,-68,-116,100}, 140) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,43,-49,-26}, 69), com.pp.gossiphub.Guard.d(new byte[]{10,7,-18,-56,-74}, 73) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{61,-39,-13,-121,-77,74}, 120), com.pp.gossiphub.Guard.d(new byte[]{36,-6,-36,-94,-48,32,14,1,5,-3,-49,-70}, 116) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-79,94}, 213), com.pp.gossiphub.Guard.d(new byte[]{-56,-58,-89,-108,114,64,54,16}, 138) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,9,61,-49,-27}, 45), com.pp.gossiphub.Guard.d(new byte[]{-52,-54,-68,-101,126}, 159) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{28,53,-43,-4}, 91), com.pp.gossiphub.Guard.d(new byte[]{82,95,38,0,-2}, 17) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,37,-49,-5,-113,-66}, 76), com.pp.gossiphub.Guard.d(new byte[]{-55,-51,-71,-102,127,91,53}, 154) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-14}, 129), com.pp.gossiphub.Guard.d(new byte[]{-6,-71,-106,105}, 189) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{28,42,-40,-24,-128}, 80), com.pp.gossiphub.Guard.d(new byte[]{37,-31,-43,-76,-105}, 118) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104), com.pp.gossiphub.Guard.d(new byte[]{14,3,-30,-60,-70}, 77) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-102,-84,90,101}, 161), com.pp.gossiphub.Guard.d(new byte[]{-34,-44,-68,-118,112,79}, 155) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{50,-47,-2}, 117), com.pp.gossiphub.Guard.d(new byte[]{21,20,-3,-36}, 82) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{39,-49,-1,-115,-85}, 107), com.pp.gossiphub.Guard.d(new byte[]{-103,-116,122,78}, 206) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{56,-46,-2,-120,-66,65}, 125), com.pp.gossiphub.Guard.d(new byte[]{-126,-120,96,86,36,27}, 199) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-106,-65,67,106}, 209), com.pp.gossiphub.Guard.d(new byte[]{112,61,24,-2,-36}, 51) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-62,-11,-99,-72,72}, 145), com.pp.gossiphub.Guard.d(new byte[]{107,50,4,-29,-47,-13,-79,126,89,33}, 56) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{21,52,-35}, 82), com.pp.gossiphub.Guard.d(new byte[]{-54,-55,-90,-103}, 141) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{38,-52,-2,-126,-86}, 106), com.pp.gossiphub.Guard.d(new byte[]{-43,-35,-95,-109,121}, 153) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49), com.pp.gossiphub.Guard.d(new byte[]{19,0,-25,-61,-65}, 80) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153), com.pp.gossiphub.Guard.d(new byte[]{-12,-66,-118,124,74,53}, 177) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{14,45,-54}, 73), com.pp.gossiphub.Guard.d(new byte[]{-51,-52,-91,-108}, 138) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-98,-94,74}, 138), com.pp.gossiphub.Guard.d(new byte[]{-25,-81,-97,109,75}, 171) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-106,124,91,35,19,-15}, 188));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{59,26,-42,-60,-81,-106,90,72,42,1}, 75), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-37,-85,-116,96,95,34,54,-32,-50,-94,-128,91,65,55,3,-30,-13,-37}, 144), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-114,109,77,41,71,-91,68,101,109,-31,-122,-72,126,-99,58,9,58,94,-109,-41,-16,-30,116,20,89,17,-74,-97,110,-115,42,55,42,79,-74,-57,-31,-6,100,5,85,1,-90,-95,-34,-6,-29,-69,90,126,82,58,-42,-14,-33,-77,82,119,92,-17,-120,-13,-116,45,26,-23,8,-95,-71,-91,-61,14,66,103,79,31,-72,-125,-68,-35,48,-103,56,81,-125,-43,-14,-61,114,23,98,15,-87,-86,108,-117,44,2,40,65,-71,-59,-30,-45,98,6,71,-1,30,-69,-70,-69,-36,33,88,113,90,-11,-109,-44}, 172)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{48,47,33,-15,-44,-85,-91,117,81,52}, 64), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{0,-28,-14,-41,-77,-93,111,95,53,29,-16,-60,-76,-103}, 97), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{60,18,-24}, 94))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{84,47,14,-23,-53,-19,-39,58,64,125,31,-12,-97}, 60))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{8,11,-22,-51,-81,-63,53,22,44,89,-5,-48,-5}, 96).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-22,-117,-124,102,69,46,9,-20,-52,-92,-103,-54,42}, 170);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-64,-77,-110,117,87,121,77,-82,-44,-111,-77,-104,51}, 168) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{26,-24,-46,-92,-112,106,77,47}, 104), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{94,36,30,-24,-36,-82,-119,107,125}, 44), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-63,-78,-111,99,75,21}, 178), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{38,23,-14,-34,-76,-87}, 85), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-56,-74,-116,118,66,60,27,-3,-21}, 186), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-95,-110,113,67,43,53}, 210), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{24,-23,-56,-92,-126,95}, 107), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-82,-22,-71,-126,110,76}, 142)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{41,-32,-42,-76,-42,84,88,63}, 122),
                com.pp.gossiphub.Guard.d(new byte[]{12,1,-29,-62,-82,-119,125,91,103,18,-22,-124}, 79) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{126,17,-11,-51,-65,-39,74,118,27,85,-78,-109,-75,-112,125,74,110,30,-19,-35,-81,-102,40,70,51,17,-21,-50,-93,-107,105,124,95,49,16,-30,-102,59,120,-125,22,47,17,-31,-35,-15,-99,110,64,56,13,-25,-118,-70,-117,102,72,101,10,-26,-57,-91,-123,-101,48}, 94));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{9,6,-31,-55,-75,-59,34,3,16,14,-29,-12,-37,-87,-113}, 74),
                    com.pp.gossiphub.Guard.d(new byte[]{76,82,57,18,-72,-12,-71,-100,122,64,114,30,-30,-113,-100,-126,111,64,47,29,-5,-121,-96,-105,107,78,98,21,-24,-6,-98,-71,-114,116,74,61,23,-32,-40,-7,-44,118,92,37,21,-3,-114,-84,-126,114,10,63,9,-21,-45,-96,-60,98,76,37,64,11,-1,-51,-4,-70,106,73,52,14,-74,-38,-90,-45,94,94,51,4,-82,-5,-83,-121,127,76,102}, 28));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{124,58,12,-21,-50,-22,-85,113,87,39,22,-9,-125,-22,-84,97,103,30,17,10,-75,-102,-21,-51,39,31}, 47),
                    com.pp.gossiphub.Guard.d(new byte[]{99,42,2,-24,-49,-65,-54,90,92,38,1,-32,-124,-91,-112,110,77,31,42,21,-7,-101,-66,-117,119,71,50,26,-29,-35,-2,-47,117,65,58,8,-2,-117,-66,-120,122,64,35,17,-92,-48,-74,-128,103,122,30,117,77,-74,-120,-20,-56,62,22,52,26,-9,-110,-91,-111,127,14,24,2,-25,-59,-86,-125,39,106,51,74}, 48));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{110,59,25,-29,-122,-116,-128,122,66,102,67,-92,-16,-78,-124,101,123}, 47),
                    com.pp.gossiphub.Guard.d(new byte[]{6,16,-32,-113,-113,-104,120,68,103,47,-31,-43,-93,-59,112,76,98,18,-12,-2,-52,-87,-36,105,91,41,17,-13,-106,-76,-127,103,93,113,22,-26,-36,-88,-62,43,126,40,24,-89,-11,-75,-127,102,70,97,20,16,-66,-50,-85,-110,110,90,48,87,-59,-44,-78,-106,50,25,103,93,-66,-64,-65,-62,42,6,104,33,-25,-42,-80,-61,42,21,114,111,19,-18,-107,-5,-43,57,108,34,4,-9,-37,-13,-38,32,8,127,3,-2,-123,-27}, 82));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{108,33,4,-30,-40,-26,-55,78,82,35,9,-92,-123,-30,-93,111,112,77,41}, 47),
                    com.pp.gossiphub.Guard.d(new byte[]{-108,-98,122,91,32,23,-79,-13,-96,-121,99,95,103,74,-49,-35,-94,-118,37,75,49,66,-61,-49,-48,-83,-119,60,93,40,22,-11,-105,-94,-99,113,19,54,3,-1,-33,-86,-126,123,69,106,8,-26,-61,-26,-111,101,83,98,32,-16,-17,-46,-92,-36,116,72,121,52,-8,-43,-66,-44,69,83,61,5,-22,-114,-85,-125,121,10,32,6,-31,-49,-85,-115,119,71,97,8,16,-14,-39,-14}, 215));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-114,114,90,117,54,-22,-62,-80,-125,124,14,101,33,-22,-46,-23,-92,113,8,101,85,-77,-110,-24}, 186),
                    com.pp.gossiphub.Guard.d(new byte[]{-124,-109,121,81,48,6,-79,-4,-86,-104,104,64,103,74,-20,-58,-77,-125,119,4,55,3,-13,-57,-38,-86,-35,112,94,44,28,-12,-105,-2,-60,57,2,98,65,-71,-113,-81,-125,104,11,62,8,-8,-121,-109,-117,104,76,33,10,-96,-45,-56,-13,-36,82,84,47,25,-5,-33,-79,-44,127,87,39,21,-29,-35,-19,-114,110,83,38,6,-29,-122,-12,-44,51,2,32,18,26,-66,-33,-80,-108,121,82,61,19,-72}, 215));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{7,16,-16,-52,-17,-91,114,118,72,56,92,-67,-102,-101,-105,120,69,33,84,-46,-34,-67}, 70),
                    com.pp.gossiphub.Guard.d(new byte[]{43,-18,-39,-5,-72,118,87,36,2,-75,-11,-65,-98,49,95,33,78,-63,-55,-67,-113,101,8,42,9,-31,-63,-29,-106,110,0,77,59,27,-11,-41,-74,-39,121,91,58,85,-25,-57,-77,-123,99,15,47,25,-84,-60,-92,-118,109,11,102,10,-10,-125,-74,-114,103,120,82,56,92,-38,-49,-83,-105,58,114,39,29,-27,-41,-15,-37,47,125,61,9,-18,-50,-25}, 126));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{46,-29,-62,-92,-102,36,7,21,16,-10,-60,-89,-63,38,63,121,56,17,-24}, 109),
                    com.pp.gossiphub.Guard.d(new byte[]{-101,-125,106,67,103,0,-9,-53,-82,-62,117,72,90,126,25,-18,-44,-86,-99,119,64,56,89,-76,-42,-68,-123,117,93,110,12,-30,-46,-22,-120,101,72,51,11,-16,-125,-83,-109,32,111,76,56,15,-2,-50,-11,-40,118,88,49,84,-25,-45,-95,-48,78,94,61,0,-14,-118,-90,-102,39,106,42,7,-24,-126,-105,-127,-109,107,88,114}, 203));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{106,32,18,-26,-50,-31,-94,-122,110,92,47,8,-70,-111,-107,-106,110,21,24,5,-68,-111,-30,-33,62,4}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{44,-5,-47,-71,-104,110,25,20,18,-32,-48,-72,-33,50,84,62,27,-21,-33,-20,-121,111,95,45,11,-90,-115,-11,-50,48,17,112,118,94,-4,-46,-65,-38,109,89,39,86,-64,-38,-65,-99,114,91,111,34,-5,-126,-21,-65,103,91,50,22,-11,-53,-79,-106,100,68,31,54,20,-5,-45,-6,-107,125,65,51,25,-25,-109,-77,-125,117,15,44,1,-29,-56,-95,-116,108,7,53,4,-30,-58,-82,-104,46}, 127));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{59,-20,-52,-72,-37,65,85,35,82,-73,-112,-100,-98,104,73,47}, 122),
                    com.pp.gossiphub.Guard.d(new byte[]{-56,-38,-86,-39,89,66,34,26,-71,-25,-77,-127,48,91,33,77,-19,-34,-66,-122,101,70,50,0,-92,-41,-93,-111,115,63,95,51,24,-69,-55,-82,-111,99,85,61,84,-64,-45,-73,-107,47,1,109,42,-22,-39,-67,-56,40,6,17,17,-15,-64,-82,-64,-116,110,88,57,31,-70,-40,-74,-114,98,92,57,22,-68}, 156));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{18,31,-26,-64,-66,-64,43,122,32,6,-12,-122,-29,-60,65,77,46,19,11,-5,-49,-81}, 81),
                    com.pp.gossiphub.Guard.d(new byte[]{121,33,4,-19,-123,-121,-116,107,79,51,115,94,-51,-43,-75,-119,57,23,119,58,-4,-62,-74,-127,49,95,61,78,-49,-61,-92,-103,125,77,53,21,-91,-62,-79,-115,108,0,91,44,18,-20,-33,-75,-114,118,23,112,85,-32,-46,-94,-47,81,95,62,1,-11,-117,-91,-101,40,107,41,6,-17,-125,-108,-128,108,106,91,115}, 41));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-111,104,75,109,46,-14,-38,-88,-101,116,6,109,41,-30,-38,-31,-84,-119,48,29,110,78,-86,-112}, 178),
                    com.pp.gossiphub.Guard.d(new byte[]{0,23,-3,-43,-84,-102,45,127,63,11,-18,-51,-21,-58,96,74,55,7,-13,-128,-53,-65,-113,123,94,46,89,-21,-61,-73,-110,113,19,122,64,-67,-99,-5,-35,37,11,43,7,-20,-121,-78,-124,116,3,23,15,-20,-16,-35,-74,-36,87,76,119}, 83));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{89,66,34,26,-71,-25,-77,-127,48,9,110,62,-4,-50,-81,-115}, 24),
                    com.pp.gossiphub.Guard.d(new byte[]{29,9,-9,-122,-124,-111,119,77,108,52,30,-18,-99,-88,-108,58,88,45,3,-7,-40,-75,-121,119,17,36,14,-2,-34,-20,-118,100,77,104,20,-15,-52,-80,-128,106,1,19,62,24,-8,-100,-12,-38,95,89,36,2,-75,-101,-13,-90,100,66,45,1,-83,-33,-69,-113,108,76,103,7,-21,-35,-73,-117,108,69,17}, 73));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121,5,104,52,-14,-60,-87,-118,108,64,96,121,94,-38,-39,-74,-119}, 142),
                    com.pp.gossiphub.Guard.d(new byte[]{53,-19,-64,-87,-63,67,112,87,51,15,-73,-102,-118,-116,118,91,60,26,-14,-110,-66,-126,47,105,40,1,-8,-118,-81,-102,104,75,101,0,-15,-51,-79,-124,-112,105,83,124,93,-70,-51,-71,-121,54,116,36,3,-2,-56,-16,-128,124,13,0,4,-23,-62,-24,-79,103,73,49,6,-84}, 101));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{114,52,62,25,-8,-100,-103,-125,105,89,36,5,-75,-100,-98,-109,105,16,3,24,-93,-116,-7,-33,57,1}, 33),
                    com.pp.gossiphub.Guard.d(new byte[]{97,52,28,-22,-51,-71,-52,88,94,40,15,-30,-118,-27,-127,109,86,36,18,95,-22,-36,-82,-100,127,77,120,4,-30,-44,-77,-106,50,25,97,66,-68,-104,-4,-62,42,72,38,3,-90,-47,-91,-109,34,116,46,51,17,-2,-41,-5,-74,111,22}, 50));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{113,58,26,-30,-127,-97,-117,121,8,97,70,-42,-44,-90,-121,101}, 48),
                    com.pp.gossiphub.Guard.d(new byte[]{65,85,35,82,-48,-59,-69,-127,32,120,42,26,-87,-36,-88,-58,100,81,55,13,-20,-63,-53,-69,-35,104,90,42,10,-72,-42,-72,-111,52,64,37,24,-28,-52,-90,-51,95,74,44,12,-88,-120,-26,-93,101,80,54,65,-81,-65,-22,-88,-114,121,85,121,11,-25,-45,-80,-112,51,83,63,9,-5,-57,-96,-119,37}, 21));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-110,-97,102,64,62,64,-85,-17,-89,-115,117,65,60,68,-91,-126,-122,-123,-110,109}, 209),
                    com.pp.gossiphub.Guard.d(new byte[]{-111,-119,-100,117,29,31,20,-13,-41,-85,-37,54,112,58,22,-32,-42,-87,-49,97,95,108,44,-17,-60,-69,-57,96,87,43,14,-94,-59,-78,-80,-114,121,83,44,20,-71,-98,-9,-126,116,68,115,51,-31,-64,-93,-105,45,67,57,74,-59,-57,-92,-115,37,114,34,14,-12,-59,-111}, 193));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{101,48,6,-22,-114,-113,-107,123,75,58,27,-89,-114,-120,-123,123,2,13,22,81,-66,-113,-23,-53,51}, 50),
                    com.pp.gossiphub.Guard.d(new byte[]{39,-10,-34,-76,-109,123,14,26,13,-3,-49,-27,-56,98,72,49,1,-15,-126,-75,-127,-115,121,88,40,91,-19,-40,-82,-110,54,29,101,94,-96,-124,-32,-58,46,76,34,15,-86,-35,-87,-105,38,112,42,15,-19,-62,-85,-1,-78,107,18}, 116));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{115,36,4,-32,-125,-103,-115,123,10,111,72,-44,-42,-96,-127,103}, 50),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-21,-39,-24,-90,115,81,43,78,-42,-64,-80,-1,-118,114,28,58,15,-19,-41,-70,-105,97,81,115,6,-16,-64,-68,-50,108,66,47,74,-6,-33,-82,-110,102,76,99,49,-32,-58,-38,-2,-46,60,125,59,10,-20,-105,-7,-43,64,70,32,19,-1,-113,-67,-99,105,78,46,73,-23,-55,-65,-111,109,78,39,79}, 107));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-110,-104,112,70,52,11,-67,-112,-116,-127,100,66,56,74,-81,-120,-128,-125,104,87}, 215),
                    com.pp.gossiphub.Guard.d(new byte[]{15,24,-8,-60,-25,-102,113,73,37,22,-92,-52,-84,-63,98,112,95,47,24,-75,-102,-119,-111,116,93,117,18,-31,-35,-68,-48,107,92,34,28,-17,-59,-66,-122,39,0,101,16,-30,-46,-31,-95,-113,110,81,37,91,-11,-53,-8,-69,121,86,63,83,-60,-48,-68,-102,107,3,108,67,-53,-57,-68,-114,43,103,37,13,-94,-43,-87,-81,-60,61,123,62,23,-22,-104,-21,-53,53,0,99,66,-67,-112,-118,-128,104,94,44,19,-87,-108,-6,-58,54,20,115,75,-81}, 78));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{10,29,-27,-64,-80,-44,53,18,19,31,-18,-36,-87,-52,72,69,32,6,-89,-28,-86,-117,112,86}, 89),
                    com.pp.gossiphub.Guard.d(new byte[]{-47,-60,-84,-70,-99,105,28,8,31,-21,-50,-78,-42,86,91,58,28,-67,-112,-86,-128,121,73,57,74,-72,-104,-9,-42,53,4,107,13,-13,-128,-34,-80,-124,60,88,47,10,-20,-40,-69,-43,119,92,59,31,-80,-39,-81,-127,121,78,99,73,-82,-121,-78,-124,116,3,3,17,-16,-13,-57,-3,-81,126,72,47,29,-71,-106,-112,-126,118,64,40,80,-20,-37,-66,-104,100,71,44,26,-89,-11,-96,-106,117,71,97,16,30,-25,-50,-4,-108,111,77,120,14,-7,-64,-90,-45,102,80,34,8,-21,-39,-20,-120,101,64,38,20,-90,-125,-28,-127,109,64,50,59,94,-2,-45,-78,-108,57,92,37,25,-27,-57,-13,-112,126,95,60,26,-83,-40,-92,-54,34,29,119,86,-92}, 130));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-60,-62,-80,-128,104,3,0,24,-16,-2,-51,-82,-36,51,119,56,0,-73,-6,-93,-38,51,0,97,64,-90}, 136),
                    com.pp.gossiphub.Guard.d(new byte[]{51,26,-14,-40,-65,-113,58,117,61,1,-13,-39,-12,-102,124,17,52,29,-31,-35,-88,-124,125,71,100,71,-29,-53,-80,-122,112,1,52,62,12,-6,-39,-81,-38,117,93,33,19,-7,-108,-5,-61,60,2,127,94,-92,-116,-86,-124,109,8,51,7,-11,-124,-106,-116,109,79,92,53,93,-48,-51,-12}, 96));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{56,-47,-105,-105,-128,96,92,114,33,-4,-50,-73,-51,42,11,25,25,-19,-62,-94}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{116,94,46,93,-35,-14,-6,-72,109,67,57,85,-60,-33,-77,-120,48,7,58,24,-2,-59,-71,-55,79,85,35,0,-22,-125,-75,-119,101,113,30,28,53,-69,-11,-105,-47,55,66,58,84,-16,-64,-80,-106,123,14,107,76,-8,-49,-69,-98,98,6,42,22,-25,-57,-77,-109,-33,127,72,40,20,-9,-40,-84,-98,117,84,56,31,-21,-97,-16,-68,126,72,41,15,-86,-54,-79,-124,106,64,55,67,-47,-64,-90,-70,-34,53,11,105,74,-12,-53,-2,-42,58,20,21,19,-30,-60,-17,-58,57,30,123,7,-6,-127,-25,-55,37,112,54,16,-29,-49,-97,-10,-52,36,11,55,10,-79,-103}, 32));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-110,-127,-119,123,29,30,26,-7,-46,-83,-121,54,19,116,33,-9,-62,-92,-128,124,72}, 193),
                com.pp.gossiphub.Guard.d(new byte[]{100,35,10,-82,-17,-83,-120,97,92,56,71,-43,-60,-78,-122,34,78,46,127,10,-11,-39,-5,-101,105,72,112,5,-75,-45,-78,-97,116,16,63,15,-22,-55,-21,-120,108,78,40,20,-32,-124,-95,-117,102,0,90,58,20,-24,-56,-6,-118,119,23,47,26,-31,-109,-79,-112,126,15,60,8,-1,-33,-91,-101,109,7,47,11,-92,-110,-30,-107,97,111,30,60,18,-30,-50,-80,-107,114,24}, 49));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-106,-75,66}, 209).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{13,37,41,-37,-15}, 65).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-104,-65,77}, 140).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{13,38,-60,-29}, 74).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{56,-37,-16}, 127).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-48,-25,-109,-74,-70}, 131).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-2,-108,-90,74,98}, 178).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-56,-26,-108,-92,76}, 132).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-52,-83,-110,116,63,127,49,16}, 132)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-67,-110,123,15,1,35}, 179)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{4,8,-27,-50,-28,-75,99,77,53,58}, 72)));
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
            com.pp.gossiphub.Guard.d(new byte[]{85,-22,-63,-92,-126,112,89,124,16,-8,-34,-32,-99,120}, 122), com.pp.gossiphub.Guard.d(new byte[]{-76,-55,-96,-117,99,83,56,91,-21,-48,-72,-98,32,93,56}, 155), com.pp.gossiphub.Guard.d(new byte[]{-79,-50,-66,-110,116,22,43,2}, 158), com.pp.gossiphub.Guard.d(new byte[]{11,48,23,-82,-62,-42,-80,-46,111,78}, 36),
            com.pp.gossiphub.Guard.d(new byte[]{77,-9,-59,-47,-70,-110,110,20,56,16,-10,-104,-91,-128}, 98), com.pp.gossiphub.Guard.d(new byte[]{-127,-87,-115,127,75,102,9,-29,-60,-22,-113,112,87,110,2,22,-16,-110,-81,-114}, 174), com.pp.gossiphub.Guard.d(new byte[]{-68,-42,-80,-124,110,1,44,8,-23,-123,-88,-104,40,68,44,10,-84,-47,-76}, 147)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-56,-81}, 187);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-24,-122,-88,91,116,22,36,-48,-21,-1}, 171) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{52,28,33,8,-29,-37,-85,-128,35,73,35,7,-89,-58,-74,-107,91,83,48,14,-29,-6,-51,-82,-36,52,73,32,11,-29,-45,-72,-37,113,91,63,80}, 20) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{38,-58,-9,-3,-41}, 115)));
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-98,-82,73,106,3,25}, 140) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-48,-28,-101,-81,78,100,65}, 145));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-3,-113,-82,88,123,31}, 188).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{26,58,-53,-127,-13}, 79)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{118,22,39,-83,-89}, 35));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{120,24,45,-89,-111}, 45)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-108,-93,81,99,2,47,-60,-36}, 199) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{47,-39,-8,-118,-87,65,34}, 110));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-23,-109,-78,68,103,11}, 168).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{12,44,-47,-101,-19}, 89)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{105,35,0,-32,-125,-112,-114,111,107,30,50,14,-69,-20,-80,-118,99,67,52,24,-77,-1,-80,-125,123,75,63,76,-93,-8,-90,-121,115,6,10,42,-86,-116}, 39))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-36,-7,-126,-66,3}, 141));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-67,-110,114,85,63,26,-20,-34,-72,-110,58,29,124}, 160)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-64,-57}, 156), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-92,-6,-67,-106,127}, 158)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-10,-127,-106,-86}, 161), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{117,32,9,11,-9,-45,-69,-37,124,86,42,87}, 34) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-128,-53,-79,-35,122,82,52,16,-21,-33,-10,-103,123,82,54,24,-2,-56,-32,-61,34}, 160));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-7,-125,-94,84,119,27}, 184));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-98,-82,75,109,17}, 204), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{19,0,-32,-61,-87,-120,126,76,44,71,100,37,102,-61,67,84,52,48,83,-50,-59,-75,-103,112,86,48,86,-7,-35,-91,-105,49,84,46,26,-20,-126,-27,-60}, 80));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-22,-116}, 171).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{25,21,-18,-36,-86,-41,113,84,57,22,-78,-45,-65,-114,124,73,108,13,-29,-37,-69,-109,42,5,48,11,-25,-49,-32,-85,-97,109,28,8,3,-9,-37,-9,-73,121,88,125}, 92));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{-5,-109,-93,81,127}, 183).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-58,-12,-124,-84,-33,54,112,29,35,-70}, 100) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{76,71,51,31,-2,-34,-7,-40,-11,-74,-9,84,-77,-15,-66,-103,97,93,119,76}, 31) + cn + com.pp.gossiphub.Guard.d(new byte[]{115,82,-19,-112,-17,-94,123,2}, 83) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{15,25,-6,-34,-96,-40,-11,-74,-9,84,-64,-41,-67,-107,108,90,109,47,-28,-61,-89,-101,39,9,101,54,-20,-63,-86,-123,-117,109,29,115,91,-55,-51,-71,-112,115,21,114,83,-45,-63,-96,-125,119}, 93));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-44,-33,-85,-121,102,70,97,72,60,-15,-44,-78,-120,58}, 135) + cn + com.pp.gossiphub.Guard.d(new byte[]{8,-91,-26,39,-124,-113,-108,47}, 40) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{110,37,21,-7,-36,-68,-41,54,-41,-44,-47,-78,-111,-109,-128,103,67,63,81,-86}, 61) + cn + com.pp.gossiphub.Guard.d(new byte[]{54,21,40,83,-78,-9,-91,-118,98,23,108}, 22) + en + com.pp.gossiphub.Guard.d(new byte[]{-80,-113,-78,-51,44,103,60,71}, 144) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{76,88,61,31,-29,-103,58,119,-76,21,7,22,-2,-44,-77,-101,46,110,35,2,-28,-38,-24,-56,38,99,49,6,-18,-127,-17,-1,-68,114,83,40,14,-71,-105,-9,-70,112,66,54,30,-79,-106,-17,-81,125,92,39,19}, 30));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-55,-46,-78,-118,41,112,59,15,-29,-6,-38,-3,-65,115,91,54,11,-73,-11,-89,-127,122,65,52,2}, 136)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-115,125,81,52,20,-81,-114,47,108,-87,10,105,43,-24,-49,-85,-105,57,2}, 213) + cn + com.pp.gossiphub.Guard.d(new byte[]{-101,-6,-123,56,23,19,27,-15,-63,-75,-120,42,15}, 187) + en + com.pp.gossiphub.Guard.d(new byte[]{5,100,31,-94,-127,-116,-87,-48}, 37) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-22,-49,-87,-107,43,-56,-55,-54,-89,-11,-96,-120,102,65,53,64,60,-15,-44,-78,-120,58,22,120,36,-29,-57,-77,-106,50,30,112,40,-21,-64,-65,-53,37,9,4,2,-16,-64,-88,-61,36,1,1,47,14,-15,-59}, 112));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{106,63,29,-25,-118,-107,-100,106,64,39,5,-96}, 43) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{32,-21,-33,-77,-118,106,13,108,-119,10,11,-24,-57,67,75,126}, 115) + en + com.pp.gossiphub.Guard.d(new byte[]{49,76,111,45,-29,-106}, 17) + cn + com.pp.gossiphub.Guard.d(new byte[]{-87,-44,-25,-95,104,30}, 137) + gm + com.pp.gossiphub.Guard.d(new byte[]{-83,-48,-21,-90,127,6}, 141) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{9,31,-8,-36,-82,-42,-9,-76,-15,82,-62,-43,-69,-50,78,67,34,4,-6,-120,-24,-58,66,65,46,17,-95,-113,-97,-101,-109,121,73,61,0,-72,-104,-10,-71,113,69,55,29,-80,-119,-18,-84,124,91,38,16}, 91));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-105,-102,108,66,37,59,94,-75,-7,-75,-38}, 196) + en + com.pp.gossiphub.Guard.d(new byte[]{-120,37,102,-89,4,0,12,-95}, 168) + cn + com.pp.gossiphub.Guard.d(new byte[]{118,-105,20,17,-14,-74,125,15}, 86) + gm + com.pp.gossiphub.Guard.d(new byte[]{-120,37,102,-89,4,15,20,-81}, 168) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-108,-95}, 216).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{127,55,7,-11,-61,-18,-113,117,91,43,26,-5,-62,-94,-59,112,76,98,45,-10,-79}, 51) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-94,-114,-32}, 130) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{23,15,-20,-16,-35,-74,-103,127,26,-69,-8,53,-106,-106,-101,126,66,61,21,-5,-53,-19,-35,43,75,42,28,-18,-55,-85,-60,108,80,97,18,26,-15,-51,-71,-107,58,94,57,26,-13,-107,-96,-100,50,67,53,9,-4,-56,-65,-125}, 66));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-12,-78,-128,112,88,115,7,-1,-36,-96,-115,102,73,47,74,-92,-106,-25,-86,115,10}, 184) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{30,52,-58,-22,-126,-78,79,106,26}, 82).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{36,-23,-33,-26,-87,114,13,98}, 105) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{85,-3,-35,-14}, 117) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-72,-61}, 175) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-123,-96,-116,103,82,46,120,10,-67,-39,-93,-109,106,76,119,31,-5,-108,-89,-102,120,67,111,9,-20,-63,-82,-54,33,101,38,30,-65,-124,-113,-108,47}, 165) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-41,-40,-96,-41,122,80,34,22,-2,-111,-71,-100,46,97,58,69}, 154) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{5,99,46,-9,-114}, 36) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{113,25,-31,-40,-84,-128,98,78,103}, 81)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-119,-84,92,103,24,61}, 157).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-124,114,105,91,125,63,-12,-45,-73,-117,55,29}, 194) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-77,-13,-78,-124,102,88,40}, 147));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-58,-38,-93,-125,119,87,99,74}, 137)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{3,105,69,-71,-122,-18}, 42)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{12,-87,-22,43,-120,-123,-119,100,86,39,66,-62,-49,-42,-80,-114,60,19}, 44)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-95,-121,-21,-37,36,8,119,81,-80}, 136));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{28,-71,-6,59,-104,-124,-109,121,88,115,95,-81,-112,-28}, 60)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{115,90,44,11,-7,-101,-103,-106,113,89,37,85,-65}, 32) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{64,89,-66,-1,-77,-102,104,93,120,92,-93,-123,-28,-46}, 96) : com.pp.gossiphub.Guard.d(new byte[]{59,123,41,8,-5,-33,-80,-112,50}, 27))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-26}, 136).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{127,45,27,-6,-107,-106,-100,125,66,36,79,-49,-35,-68,-121,99,76,44,71,-82,-26,-85,-118,108,82,96}, 57) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{56,75,118,50,-15,-34,-95,-47}, 24) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-15,-48,-5,-101,111,89,62,26,-12,-42,-65,-105,49,66,42,29,-30,-39,-71,-119,108,91,103,19,-11,-64,-94,-106,100,68,31,63,8,-24,-44,-73,-104,108,94,53,20,-8,-33,-85}, 126));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{56,-24,-48,-73,-38,91,87,56,5,-31,-108,-110,-126,97,92,38,11,-23,-115}, 126)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{46,-60,-20,-102,-96,95}, 107);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{35,-58,-17}, 100).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{111,51,24,-15,-36,-84,-124,54,70,49,7,-78,-59,-65,-49}, 61) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{37,-13,-46,-83,-119,-102,122,29,-66,-5,56,-103,-108,-104,117,94,116,37,-13,-35,-91,-118,46,70,41,14,-6,-38,-24,-75,105,70,47,6,-10,-46,-32,-71,-117,113,80}, 100));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{62,-28,-55,-94,-115,115,85,101,6,-20,-51,-78,-108,-102,122,29,40,20,-70}, 108) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{88,113,17,56}, 31).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-127,100,66,56,74,-6,-51,-77,-58,113,75,99}, 207) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{120,40,7,-6,-36,-79,-105,50,-45,-48,-51,-82,-18,-93,-121,102,76,43,19,-90,-108,-28,-128,109,72,46,127,81,-67,-50,-66,-107,105,93,57,86,-31,-37,-13,-128,116,86,61,11,-2,-60}, 57));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-18,-93,-126,100,90,104,74,-72,-123}, 173) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-100,102,65,32,68,-16,-57,-75,-64,-117,113,29,16,13,-76}, 201) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{84,92,32,3,-74,-58,-96,-110,117,84,112,0,-4,-115,-66,-114,121,93,41,21,-14,-123,-79,-109,102,64,52,58,13,-67,-56,-76,-38,85,78,121}, 26) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-97,-97,107,78,45,71,-11,-64,-80,-61,47,31,96,19,8,-77}, 204) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-127,-96,73}, 198).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{117,57,26,-25,-57}, 55) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-121,116,82,32,22,-16}, 170) : com.pp.gossiphub.Guard.d(new byte[]{35,-26,-49,-78}, 100)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-42,-1,-125,-86}, 145).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-44,-39,-68,-102,96}, 151) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{97,51,0,-24}, 39) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{26,29,-11,-63,-96}, 73) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-33,-37,-89,-107,124}, 147) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-70,-116,97,66,36,8}, 175) : com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-108,98,72,55}, 179))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{95,-19,-40,-88,-37,110,86,120}, 127) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{118,38,5,-8,-38,-73,-107,48,-51,-50,-49,-84,-7,-81,-122,120,66,40,69,-85,-125,-90,-114,32,46,30,48,19,-19,-33,-7,-116,120,22,39,17,-11,-64,-76,-125,103,14,5,57,-49}, 55));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{6,104,90,-93}, 38) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-10,-33,-94,-48,124,75,57,76,-1,-59,-23}, 116) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{126,46,13,-16,-46,-65,-99,56,-43,-42,-41,-76,-32,-94,-108,126,75,110,92,-84,-20,-81,-124,40,72,52,69,-10,-58,-83,-111,101,113,30,14,20,-12,-54,-7,-116,120,22,38,13,-3,-47,-15,-72,90,106}, 63));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{10,9,-26,-39,-23,-59,57,6}, 77) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{103,78,-42,-44,-90,-116,101,0,14,126,9,-13,-101,-87,-128,118,84,127}, 71)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{84,89,60,26,-32,-110,-94,-107,123,14,57,3,-85}, 23) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-73,-104,120,27,-72,-7,58,-105,-107,-102,120,95,55,18,-28,-113,-95,-97,44,88,58,12,-26,-61,-26,-44,36,96,45,8,-18,-65,-54,-78,-36,104,67,55,27,-73,-2,-128,-80}, 98));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{56,-11,-48,-74,-124,54,87,59,28,-31,-59,-75,-117,46,89,35,75}, 123) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-79,-127,117,72,112,28,-21,-39,-20,-97,101,9}, 150) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-22,-55,-76,-98,115,81,116,-111,18,19,-16,-68,126,72,34,15,-86,-104,-24,-126,104,64,54,4,-5,-127,-87,-79,-34,122,93,54,31,-71,-52,-72,-42,103,81,53,0,-12,-61,-89}, 123));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-8,-78,-98,104,94,33,87,-12,-38,-69,-128,102,84,52,79,-6,-62,-20}, 189) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{42,-64,-24,-98,-84,83}, 111);
            if (com.pp.gossiphub.Guard.d(new byte[]{8,33,-63,-24}, 79).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-122,-91,-78}, 193).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-14,-124,-93,81}, 152).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{47,-62,-21}, 104).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{122,40,5,-18,-63,-73,-111}, 40) : (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-13,-96,-121,99,95}, 176) : com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-118,109,76}, 173)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-99,126,67,59}, 211) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{96,46,15,12,-22,-40,-82,-120}, 34) : com.pp.gossiphub.Guard.d(new byte[]{92,95,52,11}, 27))) : (com.pp.gossiphub.Guard.d(new byte[]{-31,-118,-88,71}, 166).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50}, 197) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{98,54,7,-19}, 36) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-102,110,89}, 174) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-43,-47,-91,-114,107,79,33}, 134) : com.pp.gossiphub.Guard.d(new byte[]{-22,-83,-123,113,80}, 185))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{45,-40,-18,-115,-65}, 126).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{11,18,-28,-61,-79,-45,81,94,57,1}, 88) : (com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-67}, 178).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-109,-106,127,66}, 212) : (com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{105,38,1,-23,-43}, 42) : com.pp.gossiphub.Guard.d(new byte[]{-112,-102,118,64,54,9}, 213)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-112,-125,-127,110,71,46,14,-87,-24,-25}, 176) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{17,12,-6,-60,-70,-114,42,-53,-56,-59,-90}, 80) + fName + com.pp.gossiphub.Guard.d(new byte[]{16,60,26,-20,-43,-72,-54,111,93,43,10,-91,-45,-85,-117,109,69,31,46,17,-3,-62,-77,-105,127}, 48));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{60,119,53,26,-13,-46,-78,-43,84,19}, 28) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{108,39,-27,-54,-93,-57,116,64,40,6,-29,-46,-91,-69}, 76));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{62,113,51,24,-15,-103,-105,-79,80}, 30)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{30,42}, 95).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-96,-126,120,11,56,28,-26,-55,-81,-117,99}, 206))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{81,123,26,55,-45,-9,-99}, 30), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{110,102}, 56);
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
