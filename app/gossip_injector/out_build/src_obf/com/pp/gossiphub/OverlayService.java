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
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{5,14,-13,-20,-41,-83,-36,83,91,43,26,-8,-60}, 66);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-35,-78,-111,53,87,60,10,-16,-45,-78,-107,126,87,34,94,-24,-63,-66,-97,98,90,33,9,-11,-60,-86,-106}, 190);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-122,-84,68,114,120,7}, 195);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{119,83,-78}, 68);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116,-21,-54}, 126);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{27,126,93}, 47);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{32,4}, 18);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-116,-20,-53,42,9}, 189);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-30,-64,63}, 209);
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
        return com.pp.gossiphub.Guard.d(new byte[]{65,61,18,-5,-54,-70,-123,101,95}, 51).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{114,95,34,64,-1,-61,-88,-127,108,92,105,14,-20,-48}, 17).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-23,-63,-87,-120,117,70,54,22,-21,-46,-91,-83}, 138).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{22,-5,-34,-4,-93,113,86,9,12,-31,-62,-92,-114,38,100,46,4,-21,-48,-127,-109,117,118,77,56,14}, 117).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-40,-88,-128,104,67,57,24,-3,-35,-73,-125}, 187).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-58,-77,-102,124,66,52,28,-16,-62,-91,-49,99,109,71,45,8,-12,-41,-80,-106,114,68}, 47).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{75,51,23,-14,-42,-69}, 59).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-20,-46,-76,-41,114,86,59}, 32).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{9,-2,-54,-83,-122,102,67,41,18,-22}, 109).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-51,-88,-123,98,8,33,22,-30,-59,-82,-114,-101,113,74,50}, 46).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{25,-20,-38,-82,-126,102,68,35}, 110).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,34,12,-27,-114,-34,-89,-112,50,76,54,10}, 199).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-86,-102,102,92,60,5,-22,-49}, 201).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-10,-47,-94,-117,35,79,57,11,-13,-47,-23,-121,108,73}, 21).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{17,-6,-57,-96,-101,97,88,46,28,-17,-61,-71}, 118).equalsIgnoreCase(activeGameId);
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
        if (isCrazyAimMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-13,-89,-126,121,119,43,15,-26}, 110), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{64,39,8,-31,-4,-85,-123}, 39)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{113,84,57,22,-51,-40,-76}, 22))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{83,33,17,-21,-57,-87,-70,-102,66,91,58,23,-4}, 37), com.pp.gossiphub.Guard.d(new byte[]{10,-29,-40,-71,-128,120,79,39,23,-26,-52,-80}, 109));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{60,21,-22,-53,-66,-122,125,85,33,16,-2,-62}, 91);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{113,84,57,22,-51,-59,-71,-101,98,72}, 22)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{9,-20,-63,-82,-75,125,65,51,10,-32}, 110))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{90,46,24,-32,-50,-82,-125,97,123,36,3,-20,-59,-32,-86,-108,104,87,63}, 44), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{42,-8,-43,-66,-111,103,18,25,25,-5}, 120)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-70,-112,127,92,110,46,-2,-34,-93,-102,109,85}, 179)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{27,5,-17,-59,-96,-100,50,124,57,1,-21,-33,-20,-65,115,74,39,8,-24}, 88)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-43,-75,-38,83,89,58}, 157)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{112,33,19,-10,-33,-95,-50,73,67,60,4}, 52)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{0,23,-29,-47,-69,-99,125,84,117,34,-20,-33,-65,-54,90,92,38,8,-31}, 87)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{32,-16,-64,-70,-90,-34,92,85,54}, 99)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-45,-88,-119,112,72,119,62,-12,-58,-79,-99,99}, 157) : activeGameId)))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-26,-63,-46,-69,-94,108,80,61}, 129)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-1,-42,-69,-112,75,67,57,22}, 152))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-89,-107,125,71,43,5,-18,-50,-106,-113,102,75,32,59,-13,-55,-90}, 209), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{113,94,61,65,-4,-62,-81,-128,111,93,102,15,-17,-47}, 18)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{45,2,-31,-123,-104,-120,113,96,39,8,-19,-51,-91,-49,67,119,95,50,15,-40,-56,-84,-111,100,83,39}, 78)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-56,-67,-112,118,68,50,38,10,-4,-37,-11,-103,107,65,39,2,-6,-39,-70,-100,116,66}, 41)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,88,46,8,-85,-50,-94,-113}, 172)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{44,1,-32,-126,-84,-117,100,77,105,2,-9,-59,-92,-115,111,68,80,41,19}, 79)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-37,-72,-101,59,85,61,22,-65,-47,-74,-125,35,91,39,25}, 184)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{12,-31,-64,-30,-116,107,68,45,73,-27,-41,-91,-103,123,15,33,54,19}, 111)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-122,36,68,45,21,-31,-64,-93,-126,111,68,51,113,25,-14,-49,-88,-109,105,80,54,4,-9,-37,-95}, 173) : "")))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{117,94,35,28,-25,-35,-92,-118,120,75,39,21}, 18) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{123,34,5,-16,-42,-86,-106,120,0,126,50,24,-18,-49}, 40), com.pp.gossiphub.Guard.d(new byte[]{118,38,5,-76,-38,-68,-123,117,72,60,4,-8,-46,-22,-97,109,85,47,3,-19,-64,-93,-107,105,112,80,125,26,-6,-45,-75,-99,115,24}, 55));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-36,-69,-75,101,64,55,57,-23,-51,-96}, 172), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,112,109,52,29,-18,-57,-95}, 213), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{28,11,-2,-33,-94,-123,103,8,21,3,-12,-47,-86,-112,100,68}, 79), com.pp.gossiphub.Guard.d(new byte[]{-5,-90,-116,105,84,35,69,-24,-52,-91,-63,105,113,30,41,19,-69,-22,-119,-40,91,126,5,84,-11,-37,-93,-125,123,0}, 171));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{80,120,8,36,-33,-21,-118}, 30).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{42,-23,-54,-89,-110,104,81,100,76,-94,-32,-93,-68,-101,110,79,123,56,-11,-41,-76,-99,112,80}, 107),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{25,27,-9,-42,-78,-110,53,91,33,82,-30,-43,-68,-99,100,67,37,74,-5,-51,-79,-119,110,65,39,66,-29,-39,-97,-97,-103,113,82,52,87}, 91) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{36,3,-20,-59,-32,-73,-103}, 67), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{13,-32,-35}, 102), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{49,11,-30,-40,-94,-118,125,114,45,31}, 84), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{17,-31,-63,-77,-123,121,64,32,50,-24,-54,-77,-102}, 117), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{114,81,37,25,-7,-53}, 19), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{49,4,-55,-48,-84,-125,123,67,53,11}, 88), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{126,19,56,-34,-5}, 51).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{79,94,40,15,-3,-59,-10,-72,117,90,60,5,-11,-63,-81,-125,111,78}, 28), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{44,-24,-45,-73,-127,113,19,0,20,-31,-38,-89,-97,105,79,106,65}, 121) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{-39,-105,-69,-108,122,87,51,5,-1,-35,-73,-51,109,91,58,73,-3,-41,-94,-124,112,70,98,8,-13,-65,-52,-72,-115,110,83,43,29,-13,-104,-11,-92,127,87,48,3,-22,-114,-94,-100,110,68,105,56,-41,-122,-119,-84,83,2,53,15,95,-21,-51,-72,-102,110,92,118}, 152));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{113,53,24,-1,-41,-85,-110,54,112,44,3,-5,-61,-75,-117,46,2,108,57,-17,-33,-89,-116,99,65}, 61),
                                    com.pp.gossiphub.Guard.d(new byte[]{-114,-115,110,73,56,25,-87,-50,-88,-108,37}, 207) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{19,37,16,-29,-113,-68,-120,122,68,33,12,-20,-121,-87,-105,36,70,58,17,-23,-19,-37,-71,-46}, 51));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{27,96}, 33) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{118,16,44,-46}, 37).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-43,-78,-87,124,80}, 122))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,89,76,32}, 138))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-127,-77,82,127,20,12}, 151) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{81,59,-51,-20,-106,-75,93}, 91));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{8,-26,-14,-91,-123,96}, 111), com.pp.gossiphub.Guard.d(new byte[]{6,37,-76,-1,-102,-95,48,124,43,31,-6,-62,-87,-116}, 86), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-92,-118,94,73,81,52}, 195))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{76,107,122,53,-48,-25}, 28))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{74,107,40,101,-58,87,65,34,6,-8}, 106))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{106,9,88,-37,-2,-123}, 58))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{95,124,61,126,-37,72,92,57,19,-17}, 127))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{19,50,-95,-20,-9,-114,-35}, 67) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{108,58,20,-4,-44,-9,-92,112,71,39,29,-29,-43,-85,-49}, 60)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{125,28,75,-58,-31,-104}, 45));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{66,105,1,45,-93,-126,-27}, 17), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-121,-79,80,98,1,41}, 198)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-73,-103,120,80,55,7,-5,-33,-73,-49,122,66,108}, 185) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-18,-15,-48}, 192));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-64,-53,-65,-109,47,111,33,0}, 147)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-24,-128,-74,68,123}, 135));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{42,10,105}, 27), com.pp.gossiphub.Guard.d(new byte[]{-111,-13,-46}, 164), com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-35}, 166), com.pp.gossiphub.Guard.d(new byte[]{120,92,-72,-105}, 74), com.pp.gossiphub.Guard.d(new byte[]{93,-73,-106,-11}, 104), com.pp.gossiphub.Guard.d(new byte[]{-119,-25,-58,37,4}, 184) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-19,-69,-102,101,81,103,35,-21,-63,-79,-123,120}, 172)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-11,-99,-95,83,121}, 185).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-50,-60,-74,-70,-110,61,81,46,9,-19,-104,-75,-109,53,85,39,82,-3,-43,-82,-99,121,12,122,75}, 130)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{13,9,-14,-64,-74,-61,99,1,54,62,18,-12,-40,-5,-74,124,78,50,26,-75,-100,-30,-46,60,16}, 72) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-35,-50,-74,-51,64,93,100,73}, 144) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{-86,-64,-90,-57}, 138) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-11,-116}, 100) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{30,57,19,-2,-55,-73,-33,99,22,48,12,-6,-63,-91,-48,-19,-82,-17,76,-39,-53,-89,-113,98,28,101,40,-11,-116,-31,-47,-33,51,29}, 62) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{97,15,17,-14,-60,-4,-100,117,92,43,87,-29,-59,-12,-121,125,17,28,25,-96}, 65) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{103,22,38,-50,-4,-118,-72,72,96,55}, 52) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{14,57,-55,-20,-100}, 93).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-61,-53,-80,-122,112,1,113,127,83,-67,-123,-30,-61,32,1,110,79}, 134)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{55,-1,-60,-86,-100,45,127,46,24,-1,-51,-25,-91,106,77,45,66,-9,-63,-45,-85,-104,60,19,107,89,-75,-105,-17,-52,45,10,107,72,-87,-122}, 114));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{120,54,23,-28,-62,-68,-102,116,18,2,21,-3,-40,-88,-52,45,10,11,7,-26,-44,-95,-60,64,77,40,14,12,-80,-109,-14}, 58));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{47,-34,-24,-113,-67,72,116,26,59,-64,-26,-83}, 124) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-99}, 146).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-6,-112,-72,78,124,3}, 191).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{15,34,-53}, 72).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{8,54,25,-11,-100,-83,-101,117,77,50,86,-67}, 64) + qv + com.pp.gossiphub.Guard.d(new byte[]{-29,-55,105,87,54,9,-19,-58,-90,-63,-30,-97,-100,125,40,-14,-54,-29,-40,43,11,117,64,-93,-126,-15,-103,124,14,62,13,-19,-49,-70,-100,39,71,43,16,-22,-113,-93,-127,-111}, 202));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{108,27,41,-32}, 63) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-84,-34,114}, 208) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-38,-16,-126,-74,94}, 150).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{127,19,52,-55,-19,-121,-74,90,121,40}, 61) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{116,3,55,-46,-26}, 39).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{34,-47,-25,-124,-70,-70,98}, 100) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{51,94,-15,-1,-114,-72,95,109}, 79));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{127,10,50,-45,-17,-111,-113}, 57) + sv + com.pp.gossiphub.Guard.d(new byte[]{-3,-111,-61,-115,-72,78,109,31}, 129));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-38,-23,-97,-68,66,114,42}, 156) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-37,-10,-103}, 167) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{49,-60,-16,-111,-87,87,77}, 119) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{75,103,9}, 55) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-74,-128,97,71,120,65,-58,-2,-51,-87}, 167)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-30,-90,-125,117,85,77,59,14,-68,-4,-81,-112,124,82}, 164)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{119,50,67,-46,83,81,44,5}, 149));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{14,13,-18,-55,-72,-103,41,120,38,19,-10,-63,-89}, 79)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-113,-81,-101,115,28,11,42,-71,-12,-97,-90,53,85,35,2,-79,-60,-96,-50,110,67,37,30,-32,-58,-78,-125,43}, 192));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{60,-30,-44,-66,-49,94,125,108,39,-62,-7}, 115), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{34,-20,-16,-51,-72}, 97), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{55,-41,-19,-111,-65,-66,75,105,19,47,-37,-23}, 100));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{40,-3,-45,-87,-56,66,74,48,4,-96,-20,-54,-78,-116,107,95,61}, 105)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{20,1,-25,-35,-4,-76,125,71,59,9,-85,-39,-67,-121,119,86,32,0}, 85)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-112,-123,123,65,96,56,-22,-38,-23,-101,115,73,53,20,-26,-58}, 209) : com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-25,-89,112,80,44,66,-47,-52,-34,-89,-35,111,79,53,9,-24,-46,-78}, 137)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-116,-103,127,69,100,46,-18,-44,-96,-60,76,108,97,-126,-1,60,-99,-120,-102,106,25,58,2,-12,-41,-72,-106,50,69,63,79,-3,-39,-93,-101}, 205)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{29,14,-18,-42,-11,-77,100,92,34,22,-78,-2,-98,-49,-20,-83,-18,75,-34,-56,-72,-57,100,80,38,1,-18,-60,-32,-85,-111,61,79,47,21,-23}, 92)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{9,18,-14,-54,-23,-73,99,81,96,16,48,-67,94,91,88,57,108,54,6,-75,-42,-90,-112,115,92,42,78,-7,-61,-21,-103,125,71,55}, 72) : com.pp.gossiphub.Guard.d(new byte[]{-108,-67,51,125,31,80,109,46,111,-52,95,75,57,72,-27,-45,-89,-122,111,71,97,20,16,-66,-50,-88,-108,106}, 213)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-56,-54,-68,-99,115,12,117,39,-14,-44,-76}, 155);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-33,-37,-81,-116,108,29,102,49,-15,-47,-96,-114}, 140);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{68,70,48,17,-9,-120,-15,-74,110,93,57}, 23);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{106,29,35,-55,-26,-124,-74,87,117,44}, 57) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{69,-84}, 101) + ms + com.pp.gossiphub.Guard.d(new byte[]{53,4,-65}, 88));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{31,40,-56,-12,-114,-72,72,75}, 94) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{45,-2,-34,-90,-59,65,79,55,1,-93,-19,-113}, 108)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{48,-27,-37,-95,-64,74,66,56,12}, 113)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,44,12,-8,-101,-111,-122,122,68,52,80,-64,-32}, 58)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-88,-120,116,23,29,10,-2,-64,-80}, 190)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{60,-23,-49,-75,-44,76,86,38,85,-37,-3}, 125)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-19,-61,-71,-40,64,82,34}, 121)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-122,-81,37,107,13}, 199)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-47,81,90,58,2,-84,-5,-90,-120,113}, 179)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{68,124,2,36,-64,-45,-2,-111,60,87,122,21,-72}, 20));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-40,-24,-106,-80,84,95}, 136) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{26,17,-23,-59,-84,-118,100,2,45,9,9,-5,-99,-69,-102,119,92,120,19,-9,-63,-75,-35,60,31}, 73));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{38,-45,-15,-117,-68,68,104,14,27}, 103));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{60,21,-22,-53,-66,-122,125,85,33,16,-2,-62}, 91).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{107,87,52,29,-16,-64,-69,-101,101}, 25).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{86,60,18,-3,-62,-77,-99,123,68,63,14,-8}, 53).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{32,16,-8,-48,-53,-79,-112,117,85,63,11}, 67).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-72,-114,104,79,37,14}, 200).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{62,11,-7,-48,-71,-101,112,92,37,31}, 90).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-8,-49,-69,-119,99,69,37,12}, 143).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-43,-89,-107,105,75,48,25,-30}, 182).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{82,-78}, 99);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76,-85}, 31);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{80,-79}, 105);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-128,-28}, 178);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{14,5,-11,-39,-7,-71,123,90}, 93)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-100,-3,-38}, 165);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-25,-63,32,31,126}, 210);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{85,-78,-109}, 108);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{18,10}, 32);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{23,26,-20,-62,-32,-98,-110,113}, 68)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{25,50,-48,-1}, 94));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{69,-94,-125}, 124);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{42,10,105,72,-89,-122}, 27);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{105,75,-86,-119}, 92);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{72,-84}, 122);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{127,50,4,-22,-120,-122,-118,105}, 44)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{14,39,-53,-30}, 73));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{35,0}, 26);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-99,-9,-42,53,20}, 168);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-59}, 183);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-30,-38}, 208);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-108,-97,107,71,99,35,-19,-52}, 199)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-7,-26}, 192);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62,29,124}, 208);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118}, 93);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-85}, 127);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-22,-95,-103,117,21,21,31,-2}, 185)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{17,58,-40,-9}, 86));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{74,-85}, 115);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-106,-14,-47,48,47}, 163);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{6,102,69,-92}, 55);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-75,-109}, 135);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{102,45,29,-15,-111,-111,-125,98}, 53)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{31,124}, 38);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{112,84,-77,-110,-15}, 69);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-117,-23,-56,39}, 186);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{111,73}, 93);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{14,5,-11,-39,-7,-71,123,90}, 93)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{113,26,56,-41}, 54));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-72,-102,-7}, 139);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125,-30,-63}, 117);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-105,-10}, 136);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-11,-45}, 199);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32,31,126}, 210);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{114,57,49,29,-67,-3,-73,-106}, 33)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-121,-81,69,77,121,4}, 194));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{100,64,-65}, 81);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{112,80,79,-82,-115,-20}, 65);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{126,90,-71,-104}, 75);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-126}, 152);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{12,7,-13,-33,-5,-69,117,84}, 95)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-120,-89}, 134));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{98,47,49,16,-8,-33,-81,-109,119,95,119,2,-6,-108}, 33) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{89,-72,-101}, 119));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-104,-74,68,116,28}, 212).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-69,-103}, 138), com.pp.gossiphub.Guard.d(new byte[]{-12,-48}, 198), com.pp.gossiphub.Guard.d(new byte[]{88,-68}, 109), com.pp.gossiphub.Guard.d(new byte[]{122,89}, 77), com.pp.gossiphub.Guard.d(new byte[]{-8,-48}, 193), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-100,-7}, 173), com.pp.gossiphub.Guard.d(new byte[]{3,122}, 48), com.pp.gossiphub.Guard.d(new byte[]{-30,-58}, 212), com.pp.gossiphub.Guard.d(new byte[]{-32,-64,63}, 209), com.pp.gossiphub.Guard.d(new byte[]{114,80,-76}, 67), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120}, 91), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65}, 20), com.pp.gossiphub.Guard.d(new byte[]{-75,-109,-11,-44,51}, 135), com.pp.gossiphub.Guard.d(new byte[]{-104,-8,-41,54,21,116}, 169), com.pp.gossiphub.Guard.d(new byte[]{-128,-28,-61,34,1,96}, 181), com.pp.gossiphub.Guard.d(new byte[]{110,78,-83,-116,-21,-54,41}, 95) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{19,113}, 34), com.pp.gossiphub.Guard.d(new byte[]{35,5}, 17), com.pp.gossiphub.Guard.d(new byte[]{93,-73}, 104), com.pp.gossiphub.Guard.d(new byte[]{74,-85}, 115), com.pp.gossiphub.Guard.d(new byte[]{23,113,83}, 37), com.pp.gossiphub.Guard.d(new byte[]{-123,-30,-61}, 188) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-17,-50,45}, 192), com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125,-30}, 117), com.pp.gossiphub.Guard.d(new byte[]{-90,-122,-30,-63,32}, 148), com.pp.gossiphub.Guard.d(new byte[]{-65,-99,-4,-37,58,25}, 142), com.pp.gossiphub.Guard.d(new byte[]{42,14,109,76,-85,-118}, 31), com.pp.gossiphub.Guard.d(new byte[]{26,123,88,-71,-90,-121}, 35) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{15,39,-51,-11,-127,-68}, 74).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{112,80,79}, 65), com.pp.gossiphub.Guard.d(new byte[]{41,15,105}, 27), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{76,-83,-118}, 117), com.pp.gossiphub.Guard.d(new byte[]{6,98,65,-96}, 51), com.pp.gossiphub.Guard.d(new byte[]{-22,-53,40,9}, 211) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,112,111}, 33), com.pp.gossiphub.Guard.d(new byte[]{100,64,-65}, 81), com.pp.gossiphub.Guard.d(new byte[]{-74,-106,-11,-44}, 135), com.pp.gossiphub.Guard.d(new byte[]{112,84,-77,-110}, 69), com.pp.gossiphub.Guard.d(new byte[]{74,-94,-122,-27,-60}, 120), com.pp.gossiphub.Guard.d(new byte[]{-68,-99,-6,-37,56}, 133) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{127,24,58,-47}, 56).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{79,-87,-120,-25}, 122), com.pp.gossiphub.Guard.d(new byte[]{-76,-112,-12,-45,50}, 134), com.pp.gossiphub.Guard.d(new byte[]{80,-80,-81,-114,-19,-52}, 97), com.pp.gossiphub.Guard.d(new byte[]{-25,-63,32,31,126,93}, 210), com.pp.gossiphub.Guard.d(new byte[]{-97,-3,-36,59,26,121,88}, 174), com.pp.gossiphub.Guard.d(new byte[]{83,-80,-111,-2,-33,60,29}, 106) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{22,60,-44,-30,-120,-73}, 83).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,78}, 95), com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32}, 210), com.pp.gossiphub.Guard.d(new byte[]{111,73,-85}, 93), com.pp.gossiphub.Guard.d(new byte[]{-9,-47,48}, 194), com.pp.gossiphub.Guard.d(new byte[]{17,126,95}, 40), com.pp.gossiphub.Guard.d(new byte[]{1,110,79,-84}, 56) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-1}, 145), com.pp.gossiphub.Guard.d(new byte[]{18,114,81,-80}, 35), com.pp.gossiphub.Guard.d(new byte[]{-66,-102,-7,-40}, 139), com.pp.gossiphub.Guard.d(new byte[]{-1,-39,59,26,121}, 205), com.pp.gossiphub.Guard.d(new byte[]{125,91,-70,-103,-8,-41}, 76) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-128,-87,73,96}, 199).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,71,-90,-123}, 88), com.pp.gossiphub.Guard.d(new byte[]{123,93,-68,-101}, 78), com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-19,-52,43}, 159), com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96,-97,-2}, 51), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52,19,114,81}, 198), com.pp.gossiphub.Guard.d(new byte[]{-101,-8,-39,-58,39,4}, 162) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-111,-67,87,99,23,54}, 212).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{47,8}, 30), com.pp.gossiphub.Guard.d(new byte[]{-103,-5}, 172), com.pp.gossiphub.Guard.d(new byte[]{-118,-21}, 179), com.pp.gossiphub.Guard.d(new byte[]{120,92,-72}, 74), com.pp.gossiphub.Guard.d(new byte[]{-88,-119,-10}, 145) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,92}, 74), com.pp.gossiphub.Guard.d(new byte[]{116,84,-77}, 69), com.pp.gossiphub.Guard.d(new byte[]{12,104,76}, 62), com.pp.gossiphub.Guard.d(new byte[]{31,121,88}, 42), com.pp.gossiphub.Guard.d(new byte[]{102,70,-91,-124}, 87), com.pp.gossiphub.Guard.d(new byte[]{-80,-111,-2,-33}, 137) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-4,-36,59,26}, 205), com.pp.gossiphub.Guard.d(new byte[]{29,119,86,-75}, 40), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-45,50,17}, 165), com.pp.gossiphub.Guard.d(new byte[]{-89,-123,-28,-61,34,1}, 150), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79,-112,-113,-18}, 67), com.pp.gossiphub.Guard.d(new byte[]{23,116,85,-78,-109,-16}, 46) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{20,62,-54,-4,-118,-75}, 81).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-27,-61}, 212), com.pp.gossiphub.Guard.d(new byte[]{-127,-25}, 179), com.pp.gossiphub.Guard.d(new byte[]{-98,-6}, 171), com.pp.gossiphub.Guard.d(new byte[]{-96,-127}, 153), com.pp.gossiphub.Guard.d(new byte[]{109,75,-83}, 95), com.pp.gossiphub.Guard.d(new byte[]{85,-78,-109}, 108) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{78,-82,-115}, 127), com.pp.gossiphub.Guard.d(new byte[]{-100,-8,-41}, 169), com.pp.gossiphub.Guard.d(new byte[]{11,105,72,-89}, 58), com.pp.gossiphub.Guard.d(new byte[]{-122,-30,-63,32}, 179), com.pp.gossiphub.Guard.d(new byte[]{100,64,-92,-125,-30}, 86), com.pp.gossiphub.Guard.d(new byte[]{-76,-108,-13,-46,49,16}, 133) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,71,-90,-123}, 88), com.pp.gossiphub.Guard.d(new byte[]{-72,-100,-5,-38}, 141), com.pp.gossiphub.Guard.d(new byte[]{64,-92,-128,-1,-34}, 114), com.pp.gossiphub.Guard.d(new byte[]{-12,-44,51,18,113,80}, 197), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-104,-9,-42,53}, 106), com.pp.gossiphub.Guard.d(new byte[]{-103,-122,-25,-60,37,2}, 160) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{88,114,30,40,-34,-31}, 29).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-80,-112}, 129), com.pp.gossiphub.Guard.d(new byte[]{-112,-12}, 162), com.pp.gossiphub.Guard.d(new byte[]{107,77}, 94), com.pp.gossiphub.Guard.d(new byte[]{109,74}, 84), com.pp.gossiphub.Guard.d(new byte[]{-80,-108,-16}, 130), com.pp.gossiphub.Guard.d(new byte[]{67,-96,-127}, 122) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{34,2,97}, 19), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-48}, 162), com.pp.gossiphub.Guard.d(new byte[]{115,81,-80,-81}, 66), com.pp.gossiphub.Guard.d(new byte[]{89,-69,-102,-7}, 108), com.pp.gossiphub.Guard.d(new byte[]{16,116,80,79,-82}, 34), com.pp.gossiphub.Guard.d(new byte[]{-12,-44,51,18,113,80}, 197) };
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96}, 51), com.pp.gossiphub.Guard.d(new byte[]{4,96,95,-66}, 49), com.pp.gossiphub.Guard.d(new byte[]{17,119,81,-80,-81}, 35), com.pp.gossiphub.Guard.d(new byte[]{-103,-9,-42,53,20,115}, 168), com.pp.gossiphub.Guard.d(new byte[]{-11,-17,-50,45,12,107}, 192), com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-35,58,27,120}, 166) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-119,-71,77,112}, 142).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-66,-98}, 143), com.pp.gossiphub.Guard.d(new byte[]{94,-66}, 108), com.pp.gossiphub.Guard.d(new byte[]{-90,-126}, 147), com.pp.gossiphub.Guard.d(new byte[]{18,115}, 43), com.pp.gossiphub.Guard.d(new byte[]{3,101,95}, 49), com.pp.gossiphub.Guard.d(new byte[]{119,84,-75}, 78) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-66,-98,-3}, 143), com.pp.gossiphub.Guard.d(new byte[]{47,9,104}, 26), com.pp.gossiphub.Guard.d(new byte[]{-105,-11,-44,51}, 166), com.pp.gossiphub.Guard.d(new byte[]{-120,-20,-53,42}, 189), com.pp.gossiphub.Guard.d(new byte[]{42,2,102,69,-92}, 24), com.pp.gossiphub.Guard.d(new byte[]{117,83,-78,-111,-16,-17}, 68) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-12,-125,-73,82,102}, 167).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-3,-41,54}, 200), com.pp.gossiphub.Guard.d(new byte[]{-126,-30,-63,32}, 179), com.pp.gossiphub.Guard.d(new byte[]{113,83,-78,-111}, 68), com.pp.gossiphub.Guard.d(new byte[]{5,99,66,-95,-128}, 52), com.pp.gossiphub.Guard.d(new byte[]{-115,-25,-58,37,4}, 184), com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113,-18,-51}, 98) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-11,-107,-68}, 155).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-11,-45,50,17}, 196), com.pp.gossiphub.Guard.d(new byte[]{21,15,110,77}, 32), com.pp.gossiphub.Guard.d(new byte[]{-27,-61,37,4,99}, 215), com.pp.gossiphub.Guard.d(new byte[]{-5,-39,56,23,118,85}, 202), com.pp.gossiphub.Guard.d(new byte[]{-90,-126,-31,-64,63,30}, 147), com.pp.gossiphub.Guard.d(new byte[]{-74,-106,-11,-44,51,18,113}, 135) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-98,-73}, 188).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-27,-64,63}, 209), com.pp.gossiphub.Guard.d(new byte[]{7,101,68,-93}, 54), com.pp.gossiphub.Guard.d(new byte[]{-96,-128,-1,-34,61}, 145), com.pp.gossiphub.Guard.d(new byte[]{-85,-119,-24,-57,38,5}, 154), com.pp.gossiphub.Guard.d(new byte[]{42,14,109,76,-85,-118}, 31), com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48,-49,46,13}, 131) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{66,-94,-127}, 115), com.pp.gossiphub.Guard.d(new byte[]{-94,-128,-1}, 145), com.pp.gossiphub.Guard.d(new byte[]{112,84,-77}, 69), com.pp.gossiphub.Guard.d(new byte[]{-127,-18,-49}, 184), com.pp.gossiphub.Guard.d(new byte[]{26,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{68,-92,-125,-30,-63}, 117) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-92,77}, 194).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{42,-64,-14,-122,-82}, 102).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-117,-78,68,99,17}, 216).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{110,7,43,-62}, 41).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-98,-73}, 188).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{115,27,43,-39,-9}, 63).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{103,22,32,-57,-11}, 52).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{40,-58,-12,-124,-84}, 100).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-18,-100,-84,68,7,110,40,-59,-5,-30}, 140) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{122,32,1,-29,-56,-95,-55,68,81,104}, 47)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{24,53,-48,-10,-124}, 91));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-44,-60,-93,-98,104,16,12,1,-28,-62,-72}, 149)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{121,5,42,-61,-30,-110,-74,36,12,98,32,-51,-46,-15}, 43));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{83,65,32,3,-9,-115,-98,-124,105,66,45,19,-11}, 18)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-114,-87,-79,77,29,115,91,-39,-8,-117,-65}, 162));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{16,0,-1,-62,-76,-52,72,69,32,6,-12}, 81)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{10,32,-56,-2,-116,-77}, 79).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{24,40,-39,-9,-6,-75,93,97,19,57}, 94));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{82,66,33,28,-10,-114,-117,-103,110,70}, 19)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-43,-10,-117,-93,54,26,116,32,-47,-2,-126,-86}, 123));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-37,-55,-88,-101,111,21,22,28,-3,-62,-92}, 154)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-72,80,102,115,49,-34,-7,-127,-67}, 184));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-16,-96,-97,98,84,108,40,-27,-64,-90,-108}, 177)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{3,61,-58,-11,-99,-50,94,121,25,45,-52}, 83));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-6,-86,-119,116,78,118,38,-31,-63,-75,-108}, 187)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{36,-44,-4,-108,-73,77,1,7,26,51,-50}, 103));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-103,-121,102,89,45,83,-43,-44,-67,-100}, 216)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66}, 157).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-24,-113,-85,87}, 136));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{53,-29,-62,-67,-119,47,109,34,5,-27,-39}, 116)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-106,-68,84,98,8,55}, 211).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-40,-2,-100,-50,34,12,7,35,-33,-19,-108}, 114));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{61,-21,-54,-75,-127,55,122,60,2,-10,-63}, 124)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{41,-59,-26,-101,-77,67,119,23}, 107));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{103,53,20,-17,-37,-31,-94,-112,113,78,40,30,-24,-54}, 38)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-113,-88,74,97}, 200).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-39,-4,-102,-96}, 119));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-125,-111,112,115,71,125,63,-12,-45,-73,-117}, 194)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-60,-18,-125,-92,66,106}, 113));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-89,-35,79,79,59,20,-15,-39,-73}, 98)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{1,32,-55,-16}, 70));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-91,-104,106,18,22,21,-30,-35}, 151)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119,114,94,-80,-20,-127,-92,66,120}, 214));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{63,-19,-52,-73,-125,57,123,56,31,-5,-57}, 126)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70}, 132).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-113,-91,-83,89,100}, 162));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-11,-93,-126,125,73,111,43,-29,-55,-71,-115,112}, 180)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-48,-7,-128}, 118));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-90,-112,40,96,35,8,-9}, 109)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-102,-67,93,97}, 182));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-123,120,74,114,50,-1,-58,-96,-98}, 183)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{15,39,-51,-11,-127,-68}, 74).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-115,-110,-79,61,19,123,63,-41,-3,-123,-79,76}, 161));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{127,45,12,-9,-61,-7,-71,122,91,58}, 62)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-33,-12,-117}, 123));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{43,-7,-40,-85,-97,37,99,38,15,-14}, 106)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{110,3,34,-60,-6}, 45));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{116,36,3,-2,-56,-16,-84,97,68,34,24}, 53)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{29,40,-34,-3,-113}, 78).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{64,119,3,38,-54,-114,-21,-52,73,101,8,58,-61,-122,-122,-85,74,108,97,34,48,-47,-18,-120}, 19));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{93,75,42,21,-31,-105,-123,-112,102,69,55}, 28)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{22,53,-62}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-36,-11,-124,-42,61,103,18,52,-44,-112,-13,-45,57,28,123,67}, 122));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-10,-64,-8,-80,115,88,39}, 61)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{9,37,-49,-5,-113,-66,38,13,23,34,-60,-28,-32,-29,-61,46,12,107,83}, 76));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-46,-62,-95,-100,118,14,8,2,-18,-40,-82,-111}, 147)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-7,-111,-91,87,125}, 181).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-28,-77,-121,117}, 179) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-112,-106,96,71,90}, 195) : com.pp.gossiphub.Guard.d(new byte[]{-118,-128,114,70,46}, 198));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-118,-95}, 136).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-41,-36,-69,-97,99}, 148) : com.pp.gossiphub.Guard.d(new byte[]{25,5,-22,-61,-94,-110,118}, 75);
            color = com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{100,13,45,-60}, 35).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{18,59,-33,-10}, 85).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-7,-74,-111,121,69}, 186); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{109,63,12,-28}, 43); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{45,-31,-62,-65,-97}, 111); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-123,-118,109,77,49}, 198); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-115,-89,83,103,102}, 164).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{79,78,40,30,-3}, 28); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-45,-42,-65,-126}, 148); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-128,-87,73,96}, 199).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{113,62,25,-31,-35}, 50); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{17,61,-41,-29,-105,-74}, 84).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{18,8,-18,-20,-98,-14,-36,87,83,47,29,-28}, 66); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-59,-55,-86,-105,119,71,51,19}, 135); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92}, 179); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{2,40,-64,-10,-124,-69}, 71).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{48,-10,-64,-83,-74,-112,124}, 99); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-31,-96,-119,112}, 166); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-2,-105,-69,82}, 185).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-14,-65,-122,96,94}, 177); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-119,-71,77,112}, 142).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-51,-55,-93,-105,99,90}, 136); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-23,-88,-127,120}, 174); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{13,2,-27,-59,-71}, 78); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{9,60,-54,-31,-109}, 90).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{99,42,28,-5,-55,-21,-87,102,65,41}, 48); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{104,11,32}, 47).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{96,35,8,-9}, 39); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{33,-19,-57,-77,-121,-122}, 100); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{56,-11,-48,-74,-124}, 123); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-52,-17,-124}, 139).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{10,9,-26,-39}, 77); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-19,-87,-125,119,67,58}, 168); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26), com.pp.gossiphub.Guard.d(new byte[]{-49,-60,-93,-121,123}, 140) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-52,-17,-124}, 139), com.pp.gossiphub.Guard.d(new byte[]{124,34,15,-32,-49,-67,-101}, 46) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-99,-81,69}, 141), com.pp.gossiphub.Guard.d(new byte[]{-18,-88,-102,125,92}, 189) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{18,59,-33,-10}, 85), com.pp.gossiphub.Guard.d(new byte[]{61,-14,-43,-75,-119}, 126) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-44,-2,-118,-68,74,117}, 145), com.pp.gossiphub.Guard.d(new byte[]{-120,-104,105,71}, 206) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{62,-35,-6}, 121), com.pp.gossiphub.Guard.d(new byte[]{39,-21,-52,-79,-107}, 101) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-101,-77,67,113,31}, 215), com.pp.gossiphub.Guard.d(new byte[]{85,93,33,19,-7}, 25) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30), com.pp.gossiphub.Guard.d(new byte[]{114,63,6,-32,-34}, 49) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{28,54,-46,-28,-110,-83}, 89), com.pp.gossiphub.Guard.d(new byte[]{5,0,-26,-44,-73}, 86) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,27,48}, 63), com.pp.gossiphub.Guard.d(new byte[]{49,-16,-39,-96}, 118) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,1,53,-57,-19}, 37), com.pp.gossiphub.Guard.d(new byte[]{114,56,10,-2,-42}, 62) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,17,49,-40}, 63), com.pp.gossiphub.Guard.d(new byte[]{25,22,-15,-39,-91}, 90) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19), com.pp.gossiphub.Guard.d(new byte[]{-108,-118,108,82,96,112,94,-47,-43,-83,-97,106}, 196) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-95}, 174), com.pp.gossiphub.Guard.d(new byte[]{-111,-99,126,67,59,11,-1,-33}, 211) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,60,-50,-14,-102}, 90), com.pp.gossiphub.Guard.d(new byte[]{12,10,-4,-37,-66}, 95) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{123,20,54,-35}, 60), com.pp.gossiphub.Guard.d(new byte[]{102,43,10,-20,-46}, 37) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157), com.pp.gossiphub.Guard.d(new byte[]{36,-30,-44,-71,-102,124,80}, 119) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{95,114,27}, 24), com.pp.gossiphub.Guard.d(new byte[]{-48,-45,-72,-121}, 151) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-105,-91,-77}, 131), com.pp.gossiphub.Guard.d(new byte[]{106,44,22,-15,-48}, 57) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106), com.pp.gossiphub.Guard.d(new byte[]{15,4,-29,-57,-69}, 76) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-103,-87,93,96}, 158), com.pp.gossiphub.Guard.d(new byte[]{30,20,-4,-54,-80,-113}, 91) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111), com.pp.gossiphub.Guard.d(new byte[]{82,81,62,1}, 21) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{59,-45,-29,-111,-65}, 119), com.pp.gossiphub.Guard.d(new byte[]{-46,-59,-75,-121}, 133) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,15,19,58}, 33), com.pp.gossiphub.Guard.d(new byte[]{-2,-77,-110,116,74}, 189) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-124,-78,-72,71}, 131), com.pp.gossiphub.Guard.d(new byte[]{-105,-104,121,92,114,94,-80,-22,-96,-120,126,76,51}, 214) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,3,40}, 39), com.pp.gossiphub.Guard.d(new byte[]{-26,-91,-78,-115}, 161) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-1,-105,-89,85,99}, 179), com.pp.gossiphub.Guard.d(new byte[]{6,0,-14,-43,-76}, 85) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{91,115,25,41,-35,-32}, 30), com.pp.gossiphub.Guard.d(new byte[]{1,13,-25,-45,-89,-90}, 68) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130), com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92}, 179) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,-33,-21,-114,-78}, 123), com.pp.gossiphub.Guard.d(new byte[]{126,41,25,-4,-52,-24,-92,105,76,42}, 45) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-123,-92,77}, 194), com.pp.gossiphub.Guard.d(new byte[]{-123,-124,109,108}, 194) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{124,10,56,-56,-32}, 48), com.pp.gossiphub.Guard.d(new byte[]{54,-4,-50,-78,-102}, 122) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58), com.pp.gossiphub.Guard.d(new byte[]{-62,-49,-42,-80,-114}, 129) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50), com.pp.gossiphub.Guard.d(new byte[]{49,-3,-41,-93,-105,118}, 116) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-29,-122,-81}, 164), com.pp.gossiphub.Guard.d(new byte[]{-4,-65,-108,107}, 187) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{42,-64,-14,-122,-82}, 102), com.pp.gossiphub.Guard.d(new byte[]{-26,-84,-98,98,74}, 170) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-44,-61,-87,-127,96,86,36,4}, 135));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-26,-59,-117,-97,122,65,15,3,-25,-50}, 150), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{38,0,-10,-45,-67,-124,103,113,37,5,-17,-49,-106,-118,114,68,39,8,-26}, 85), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{34,-32,-52,-93,-125,107,5,99,-126,39,47,95,120,122,60,-37,-4,-53,120,16,93,21,-78,-92,-78,-42,27,79,104,93,44,-53,-20,-11,104,1,120,5,-93,-68,-94,-57,23,127,24,99,28,-68,-91,121,-104,48,28,-8,20,-76,-103,113,-112,41,2,45,74,-75,-54,-17,-40,-89,70,99,123,-29,-123,-52,-128,-39,49,93,122,69,-6,-97,-14,87,118,19,65,19,-76,-127,-80,-55,60,77,107,108,42,-55,-18,-52,102,3,123,3,-92,-111,-96,-8,-7,-67,92,125,124,-7,-98,-17,-106,51,24,51,85,-106}, 106)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-89,123,94,37,43,-1,-37,-78}, 186), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{64,36,50,23,-13,-29,-81,-97,117,93,48,4,-12,-39}, 33), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{14,-28,-34}, 108))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-29,-34,-67,-104,116,28,106,75,-9,-116,-84,-123,-48}, 139))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{92,39,6,-31,-61,-11,-63,34,88,101,7,-20,-121}, 52).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{9,42,-21,-57,-90,-113,110,77,47,5,6,-85,-119}, 73);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{9,-12,-21,-50,-82,-58,52,21,45,86,-6,-45,-6}, 97) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-3,-63,-71,-115,127,67,38,6}, 143), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-46,-48,-86,-100,104,82,53,23,-63}, 160), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-90,-105,114,94,52,40}, 213), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{106,91,54,26,-16,-19}, 25), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{54,12,-10,-64,-76,-74,-111,115,101}, 68), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{93,46,13,-25,-49,-111}, 46), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{45,30,-3,-41,-65,-96}, 94), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{85,-45,-58,-69,-107,117}, 117)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{64,75,63,19,-81,-17,-95,-128}, 19),
                com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-122,105,67,38,16,-16,-126,-75,-113,-33}, 170) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-126,-83,-119,-119,123,29,14,58,-41,-103,-2,-41,113,84,57,22,-78,-62,-79,-103,107,94,108,10,-1,-35,-89,-118,103,81,45,0,-29,-51,-84,-90,-34,-1,-68,-49,90,-29,-35,-91,-103,53,89,50,28,-28,-47,-93,-50,126,79,42,4,-87,-58,-94,-125,97,65,39,76}, 162));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-66,-104,102,20,117,82,-61,-33,-84,-123,104,88,56}, 153),
                    com.pp.gossiphub.Guard.d(new byte[]{99,59,18,-5,-113,-115,-126,101,69,57,73,-25,-43,-26,-73,107,64,41,4,-12,-20,-98,-69,-114,116,87,121,12,-1,-45,-11,-112,97,93,33,20,-32,-39,-93,-64,43,79,39,28,-30,-44,-27,-123,109,91,97,22,30,-14,-56,-71,-37,123,87,60,87,-30,-44,-92,-45,83,65,32,3,-9,-115,-93,-103,42,101,39,4,-19,-123,-110,-126,110,84,37,113}, 51));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-108,-110,100,67,38,66,-61,-39,-49,-65,-114,111,27,114,52,-7,-49,-10,-71,98,29,114,67,-91,-97,-25}, 199),
                    com.pp.gossiphub.Guard.d(new byte[]{52,-29,-55,-95,-128,118,1,19,43,31,-6,-39,-5,-100,107,87,58,86,-31,-36,-74,-46,117,66,32,30,-23,-61,-68,-124,37,8,34,8,-15,-63,-79,-62,117,65,77,57,24,-24,-101,-87,-115,121,80,51,85,-68,-126,-1,-61,37,31,103,77,-19,-59,-82,-55,124,70,54,69,-47,-51,-82,-114,99,116,30,17,10,-75}, 103));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-109,-124,100,64,99,43,-27,-39,-81,-55,46,7,21,21,-31,-58,-90}, 210),
                    com.pp.gossiphub.Guard.d(new byte[]{28,6,-10,-123,-123,-106,118,78,109,25,23,-17,-39,-5,-114,118,24,36,2,-12,-58,-89,-46,99,81,63,7,-23,-116,-86,-97,125,71,103,0,-20,-42,-90,-52,33,116,94,46,93,-49,-53,-65,-100,124,23,34,26,-76,-64,-91,-104,100,76,38,77,-33,-54,-84,-116,40,15,113,87,-76,-50,-79,-56,32,48,30,27,29,-24,-50,-7,-48,35,4,101,25,-32,-101,-15,-33,47,122,56,30,-23,-59,-23,-64,54,30,117,9,-16,-117,-17}, 72));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58,-8,-45,84,68,53,3,-82,-117,-20,-87,101,70,59,19}, 57),
                    com.pp.gossiphub.Guard.d(new byte[]{125,53,19,-12,-55,-68,-40,84,89,60,26,-32,-98,-15,-74,122,75,33,76,-28,-40,-23,-86,104,73,54,16,-93,-60,-77,-113,-110,62,73,52,30,-70,-35,-86,-104,102,81,59,4,-4,-111,-79,-127,106,13,56,10,-6,-119,-119,-105,118,73,61,67,-19,-45,-32,-109,-111,126,87,123,44,-8,-44,-94,-109,53,82,60,0,-79,-39,-95,-120,100,66,34,30,-20,-120,-81,-119,105,64,109}, 62));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-108,100,76,31,28,4,-20,-38,-87,-118,56,31,27,20,-20,-109,-98,-121,62,15,127,93,-68,-126}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{99,42,2,-24,-49,-65,-54,69,77,49,3,-23,-120,-29,-121,111,84,90,44,93,-24,-38,-88,-98,125,67,118,25,-15,-59,-73,-99,48,7,127,64,-67,-101,-6,-64,40,70,40,1,-92,-41,-93,-111,32,74,80,49,19,-8,-47,-7,-76,97,24,117,61,-3,-60,-80,-100,102,74,109,0,-18,-36,-84,-124,116,6,39,1,-6,-51,-81,-124,-33,47,13,108,91,-5,-53,-67,-41,116,89,59,16,-7,-44,-76,-63}, 48));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{61,-18,-50,-74,-43,83,68,60,2,-10,-110,-9,-48,77,65,34,31,-1,-118,-120,-124,107}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{-38,-35,-88,-52,73,69,38,27,-13,-122,-124,-120,111,2,46,14,95,-46,-40,-86,-98,118,25,53,24,-14,-48,-12,-121,125,17,34,10,-24,-60,-96,-121,42,72,36,11,-90,-42,-80,-126,118,82,96,62,10,-67,-45,-75,-103,124,20,119,25,-25,-108,-89,-99,118,87,35,11,-83,-19,-66,-98,102,5,3,20,-20,-46,-90,-62,42,0,108,46,24,-7,-33,-12}, 143));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-125,-80,-105,115,79,119,90,-54,-51,-91,-111,112,20,117,82,-42,-43,-94,-99}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{-18,-76,-97,112,26,63,10,-8,-37,-11,-128,123,87,113,20,-3,-63,-67,-120,100,93,39,68,-89,-61,-85,-112,102,80,97,1,17,-25,-99,-67,-106,117,76,54,3,-74,-38,-90,-45,98,67,53,28,-21,-39,-32,-53,107,71,44,71,-14,-60,-76,-61,67,81,48,51,7,-67,-45,-87,-38,85,87,52,29,-75,-30,-78,-98,100,85,97}, 190));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{125,53,25,-21,-63,-20,-87,115,89,41,20,-11,-123,-20,-82,99,89,96,19,8,-77,-100,-23,-54,41,17}, 49),
                    com.pp.gossiphub.Guard.d(new byte[]{-112,-121,109,69,92,42,93,-48,-34,-84,-100,116,27,118,16,-6,-57,-73,-125,48,67,43,27,-23,-57,-22,-63,57,10,116,85,-76,-118,-30,-128,110,123,30,41,29,-21,-102,-116,-106,123,89,54,31,-77,-2,-89,-34,47,123,35,31,-2,-38,-71,-121,117,82,32,0,-93,-54,-88,-121,-105,62,81,57,13,-1,-43,-85,-41,119,71,49,83,-16,-35,-65,-116,101,72,40,75,-7,-56,-82,-126,106,92,106}, 195));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{92,73,47,21,-76,-20,-74,-122,53,18,115,33,-31,-43,-86,-118}, 29),
                    com.pp.gossiphub.Guard.d(new byte[]{-99,-119,119,6,4,17,-9,-51,-20,-76,-98,110,29,40,20,-70,-40,-83,-125,121,88,53,7,-9,-111,-92,-114,126,94,108,10,-28,-51,-24,-108,113,76,48,0,-22,-127,-109,-66,-104,120,28,116,90,-33,-39,-92,-126,53,27,115,38,-28,-62,-83,-127,45,95,59,15,-20,-52,-25,-121,107,93,55,11,-20,-59,-111}, 201));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3,-127,-20,-69,99,71,59,71,-96,-123,-122,-116,109,82,52,58,12,-18}, 18),
                    com.pp.gossiphub.Guard.d(new byte[]{12,18,-7,-46,-8,-76,121,92,58,0,-66,-111,-128,-122,96,94,108,68,-86,-27,-95,-111,99,86,100,12,-16,-127,-126,-80,-111,110,72,62,8,-22,-104,-79,-124,122,89,115,22,-29,-33,-65,-118,98,91,37,74,-81,-120,-77,-121,117,4,2,18,-15,-52,-58,-2,-110,110,27,22,22,-5,-36,-10,-93,117,95,39,20,-66}, 92));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-61,-37,-81,-118,105,11,8,16,-8,-58,-75,-106,36,11,15,0,-8,-65,-14,-85,-46,59,8,108,72,-66}, 144),
                    com.pp.gossiphub.Guard.d(new byte[]{123,34,10,-32,-57,-73,-62,82,84,94,57,24,-80,-101,-65,-105,108,82,36,85,-32,-46,-96,-106,117,91,110,30,-8,-54,-83,-116,40,15,119,72,-74,-106,-14,-56,32,126,80,57,92,-17,-37,-87,-40,66,88,57,27,-16,-39,-15,-68,121,0}, 40));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-32,-75,-85,-111,48,104,58,10,-71,-98,-9,-91,101,81,54,22}, 161),
                    com.pp.gossiphub.Guard.d(new byte[]{23,3,-15,-128,-2,-85,-119,115,22,14,24,-24,-105,-94,-102,52,82,39,5,-1,-62,-81,-103,105,11,62,8,-8,-44,-26,-124,106,71,98,18,-9,-10,-54,-66,-108,59,105,56,30,-14,-106,-6,-44,85,83,34,4,-81,-127,-19,-72,126,88,43,7,-89,-43,-75,-127,102,70,97,1,17,-25,-55,-75,-106,127,23}, 67));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{40,-27,-64,-90,-108,42,5,23,23,-29,-52,-87,-79,-97,61,26,123,61,-4,-43,-92}, 107),
                    com.pp.gossiphub.Guard.d(new byte[]{-18,-76,-97,112,26,26,23,-2,-40,-90,-40,51,97,37,17,-30,-57,-93,-115,43,69,59,72,-64,-61,-88,-105,35,68,51,15,18,-66,-39,-82,-108,106,93,55,0,-8,-107,-14,-45,102,80,32,79,-49,-35,-68,-121,115,9,39,21,-90,-23,-85,-128,105,1,22,62,18,-24,-39,-11}, 190));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{117,49,5,-28,-57,-31,-94,-122,110,92,47,8,-70,-111,-107,-106,110,21,24,5,-68,-111,-30,-38,62,4}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{122,45,11,-29,-58,-80,-61,81,85,33,56,27,-79,-100,-66,-108,109,93,37,86,-31,-43,-95,-107,116,68,111,29,-7,-51,-84,-113,41,0,118,75,-73,-111,-13,-53,33,65,81,58,93,-24,-38,-86,-39,77,89,58,26,-9,-40,-14,-67,102,1}, 41));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{36,-15,-41,-83,-52,84,126,78,125,90,-69,-23,-87,-99,114,82}, 101),
                    com.pp.gossiphub.Guard.d(new byte[]{66,84,36,83,-45,-60,-92,-128,35,121,45,27,-86,-35,-89,-57,103,80,48,12,-17,-64,-76,-70,-34,105,93,43,9,-71,-39,-71,-110,53,71,36,27,-27,-45,-89,-50,94,77,45,15,-87,-121,-25,-96,100,87,55,66,-82,-128,-21,-85,-113,126,84,122,10,-24,-46,-77,-111,52,82,60,8,-28,-58,-93,-120,34}, 22));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{37,-22,-51,-83,-111,45,0,122,48,24,-18,-36,-93,-39,62,23,17,16,-7,-64}, 102),
                    com.pp.gossiphub.Guard.d(new byte[]{-128,-122,109,70,108,40,-27,-64,-90,-108,42,5,1,13,-25,-45,-89,-90,-34,114,78,123,61,-4,-43,-92,-42,115,70,60,31,-79,-44,-67,-127,125,72,36,29,-25,-120,-31,-58,113,69,51,66,-64,-48,-49,-78,-124,60,84,40,89,-44,-40,-75,-98,52,101,51,29,-27,-54,-32}, 208));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-18,-71,-127,115,21,22,10,-30,-48,-93,-100,46,5,1,10,-14,-119,-124,-111,40,5,118,86,-78,-120}, 185),
                    com.pp.gossiphub.Guard.d(new byte[]{-48,-57,-83,-123,-100,106,29,11,26,-20,-36,-12,-41,115,91,32,22,-32,-111,-92,-114,124,74,41,31,-86,-34,-87,-111,99,5,108,82,-81,-109,-11,-17,-41,61,93,53,30,-71,-52,-74,-122,53,97,61,30,-2,-45,-92,-50,65,90,101}, 131));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{52,-31,-57,-67,-36,68,78,62,77,-86,-117,-103,-103,109,66,34}, 117),
                    com.pp.gossiphub.Guard.d(new byte[]{4,14,-2,-115,-115,-98,126,70,101,51,-25,-43,-28,-105,109,1,33,42,10,-14,-47,-70,-114,124,24,35,23,-27,-57,-13,-109,127,84,111,29,-6,-59,-65,-119,97,8,20,7,-29,-63,-29,-51,33,102,94,45,9,-68,-108,-6,-83,109,69,52,26,-76,-64,-94,-108,117,75,110,12,-30,-46,-66,-128,101,66,104}, 80));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-3,-78,-107,117,73,117,88,-42,-37,-72,-101,51,20,113,55,-22,-61,-66}, 190),
                    com.pp.gossiphub.Guard.d(new byte[]{-49,-41,-66,-105,59,121,54,17,-7,-59,-7,-44,82,95,60,31,-81,-127,-19,-87,101,79,59,15,-2,-122,-86,-106,35,101,36,13,12,-66,-37,-82,-108,119,25,60,5,-7,-59,-80,-100,101,95,112,73,-82,-39,-83,-101,42,104,56,23,-22,-36,-28,-116,112,1,12,48,29,-10,-100,-115,-101,117,77,50,88}, 159));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{6,0,-14,-43,-76,-48,77,87,61,13,-8,-39,-23,-64,74,71,61,68,-49,-44,-17,-64,-51,43,13,117}, 85),
                    com.pp.gossiphub.Guard.d(new byte[]{-110,-123,-109,123,94,40,91,-55,-51,-71,-112,115,25,116,22,-4,-59,-75,-99,46,89,45,25,-19,-52,-68,-57,117,81,37,4,-25,-127,-24,-18,-45,47,9,107,83,-71,-39,-71,-110,53,64,50,2,-79,-27,-95,-126,98,79,32,74,-59,-34,-23}, 193));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-54,-33,-67,-121,42,114,36,20,-93,-124,-31,-77,-113,123,88,56}, 139),
                    com.pp.gossiphub.Guard.d(new byte[]{-24,-70,-118,57,121,34,2,-6,-103,-121,-109,97,16,59,1,-83,-51,-66,-98,102,69,38,18,-32,-124,-73,-125,113,83,31,63,19,-8,-101,-87,-114,113,67,53,29,-76,-32,-77,-105,117,15,97,77,-54,-54,-71,-99,40,8,102,49,-15,-47,-96,-114,32,108,78,56,25,-1,-102,-72,-106,110,66,60,25,-10,-100}, 188));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-14,-72,-112,102,84,43,93,-80,-20,-95,-124,98,88,106,79,-88,-32,-93,-120,119}, 183),
                    com.pp.gossiphub.Guard.d(new byte[]{85,70,38,30,-67,-36,-73,-125,111,88,106,6,-26,-121,-92,-118,101,81,38,79,-96,-49,-41,-66,-105,59,92,43,23,-6,-106,-79,-122,124,66,53,31,-8,-64,-19,-54,43,94,40,24,-89,-25,-75,-108,111,91,97,15,13,-66,-15,-77,-104,113,25,14,22,-6,-64,-79,-35,50,25,17,1,-6,-60,-31,-87,107,71,104,19,-17,-43,-2,-61,69,68,45,44,94,-95,-127,-5,-50,41,8,123,86,-48,-38,-74,-128,118,73,111,82,-80,-116,-8,-38,57,1,105}, 20));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-76,-109,97,3,100,65,-62,-16,-33,-81,-104,59,121,54,17,-7,-106,-105,-101,124,65,37}, 136),
                    com.pp.gossiphub.Guard.d(new byte[]{2,21,-29,-53,-82,-104,43,121,44,26,-15,-61,-27,-89,108,75,47,76,95,-5,-45,-88,-98,104,25,105,71,-90,-123,-28,-45,58,94,34,79,-17,-61,-75,-53,105,92,59,19,-23,-56,-28,-128,109,72,46,127,8,-4,-48,-82,-97,48,24,113,86,-31,-43,-93,-46,80,64,63,2,-12,-116,-104,-113,123,94,34,72,-91,-31,-75,-121,115,89,31,61,8,-17,-49,-75,-108,125,69,118,38,-15,-63,-92,-108,48,95,47,20,-1,-117,-91,-100,124,7,63,10,-15,-47,-30,-107,97,109,89,56,8,-69,-39,-74,-111,121,69,117,82,-77,-48,-66,-111,125,74,109,15,-28,-61,-89,-56,99,84,42,20,-16,-126,-93,-113,-112,109,73,124,15,-11,-103,-13,-62,38,5,117}, 81));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-108,100,76,31,28,4,-20,-38,-87,-118,56,31,27,20,-20,-109,-98,-121,62,15,124,93,-68,-126}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-18,-58,-84,-117,115,6,9,1,-11,-57,-83,-64,-106,112,29,56,9,-11,-55,-68,-104,97,91,120,83,-9,-33,-92,-118,124,13,56,10,-8,-50,-83,-109,38,73,33,21,-25,-51,-32,-9,-49,48,14,107,74,-80,-104,-74,-104,113,20,39,19,-31,-112,-102,-128,97,67,40,1,-87,-28,-79,-56}, 108));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{46,-57,-115,-115,-98,126,70,104,55,-22,-60,-67,-61,36,1,19,47,27,-8,-40}, 111),
                    com.pp.gossiphub.Guard.d(new byte[]{50,-28,-44,-29,-93,72,0,126,43,9,-13,-101,-118,-107,121,78,118,93,-32,-58,-96,-97,99,15,9,31,-23,-50,-92,-55,127,79,35,11,-92,-30,-117,-63,79,81,23,125,8,-12,-102,-70,-118,118,80,33,84,-75,-110,-94,-107,125,88,40,76,-28,-40,-83,-115,117,85,101,5,-10,-42,-82,-115,-98,106,84,63,26,-10,-43,-95,-39,54,102,36,22,-9,-43,-16,-116,119,78,32,14,-7,-119,-101,-122,96,64,100,75,-75,-109,-16,-78,-115,52,28,116,90,-33,-39,-92,-126,53,28,103,64,-95,-35,-68,-57,45,3,107,62,-4,-38,-91,-119,37,12,114,90,-79,-51,-52,-9,-45}, 102));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{1,16,-26,-54,-18,-81,109,72,33,28,-8,-121,-32,-59,86,70,49,21,-17,-19,-37}, 82),
                com.pp.gossiphub.Guard.d(new byte[]{-62,-59,-80,-44,81,83,50,27,-6,-34,-19,-65,106,92,44,72,-24,-56,-27,-112,107,71,97,1,15,-18,-102,-81,-37,125,88,53,18,-74,-59,-75,-108,119,17,50,10,-24,-62,-66,-114,42,75,33,0,-90,-64,-96,-118,118,82,96,44,17,-67,-59,-76,-113,57,91,54,24,-75,-58,-74,-127,101,95,61,11,-83,-59,-91,-54,56,8,51,7,-11,-124,-94,-116,120,84,86,51,24,-78}, 151));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46}, 97).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{91,115,3,49,-33}, 23).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-1,-117,-82,82}, 155).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-120,-89}, 134).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-19,-116,-91}, 170).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{0,55,-61,-26,-118}, 83).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{98,8,58,-50,-26}, 46).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{21,61,-63,-13,-103}, 89).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-113,-125,100,89,61,72,-58,-54,-87}, 205)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-87,-122,111,3,13,47}, 167)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{21,23,-12,-35,-11,-94,114,94,36,21}, 89)));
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
            com.pp.gossiphub.Guard.d(new byte[]{78,-13,-26,-51,-87,-103,118,21,59,17,-7,-103,-90,-127}, 97), com.pp.gossiphub.Guard.d(new byte[]{-91,-38,-79,-108,114,64,41,76,-6,-61,-87,-79,-47,110,73}, 138), com.pp.gossiphub.Guard.d(new byte[]{5,58,10,-18,-56,-22,-105,118}, 42), com.pp.gossiphub.Guard.d(new byte[]{70,-5,-46,-23,-121,109,77,109,18,-11}, 105),
            com.pp.gossiphub.Guard.d(new byte[]{14,54,58,16,-7,-45,-87,-43,123,81,57,89,-26,-63}, 33), com.pp.gossiphub.Guard.d(new byte[]{-83,-59,-95,-85,-97,50,93,63,24,-74,-45,-92,-125,58,86,58,28,-66,-61,-70}, 130), com.pp.gossiphub.Guard.d(new byte[]{99,15,-21,-35,-87,-56,103,65,38,76,-29,-47,-17,-67,-105,115,19,40,15}, 76)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{91,50}, 40);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{2,44,62,-51,-18,-116,-70,78,113,101}, 65) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{83,-67,-62,-87,-100,122,72,33,68,-24,-64,-90,-56,103,85,52,60,-14,-45,-81,-68,-101,110,79,123,85,-22,-63,-92,-126,112,89,124,16,-8,-34,-17}, 115) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-107,-117,-72,48,4}, 192)));
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{47,-34,-18,-98,-71,90,115,41}, 124) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-10,-126,-95,85,112,26,123}, 183));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-117,-65,94,116}, 161).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{112,16,37,-81,-103}, 37)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{-6,-102,-85,33,19}, 175));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{9,47,-36,-108,-32}, 92)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{114,5,11,57,-36,-15,-98,-122}, 33) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-27,-105,-74,64,99,119,84}, 164));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{112,4,59,-49,-18,-124}, 49).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-108,-76,-71,51,5}, 193)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{0,8,-23,-49,-22,-69,103,72,50,69,-21,-47,-30,-73,105,109,74,40,29,-9,-102,-108,-103,100,66,48,6,-77,-102,-125,-97,96,90,109,35,-59,-125,-25}, 78))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{3,36,-39,-5,-60}, 82));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-89,-126,111,113,80,56,31,-17,-45,-73,-97,57,24,123}, 163)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-61,-62}, 159), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{0,30,25,-6,-45}, 58)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{68,115,24,36}, 19), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{9,28,-11,-49,-77,-105,127,23,48,26,-26,-109}, 94) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-12,-121,125,17,54,6,-32,-60,-65,-125,42,69,39,6,-30,-52,-86,-124,44,15,110}, 212));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-56,-4,-109,-89,70,108}, 137));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{75,125,22,50,-52}, 25), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{4,9,-21,-54,-90,-127,117,69,91,126,-97,28,25,-6,-72,109,67,57,88,-57,-54,-68,-110,121,65,41,77,-32,-62,-68,-116,40,67,39,17,-27,-115,-20,-49}, 71));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-122,-96}, 199).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-87,-103,105,26,62,25,-6,-45,-11,-106,124,83,35,20,-81,-56,-92,-98,120,94,101,72,-13,-50,-96,-118,35,86,32,16,95,-51,-60,-78,-104,58,120,52,27,-72}, 159));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{123,19,35,-47,-1}, 55).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-33,-17,-99,-69,54,29,25,50,-54,-111}, 123) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{0,11,-1,-45,-86,-118,45,12,-87,-22,43,-120,-25,-91,106,77,45,17,-69,-128}, 83) + cn + com.pp.gossiphub.Guard.d(new byte[]{121,88,-21,-106,-11,-72,101,28}, 89) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-6,-33,-71,-123,59,-40,-39,-38,-73,-27,-80,-104,118,81,37,80,-52,-63,-92,-126,120,10,102,72,-43,-55,-90,-113,102,86,50,64,80,-66,-18,-88,-102,125,92,120,81,-74,-12,-92,-125,126,72}, 128));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-121,-118,124,82,53,11,-82,-123,-113,-124,99,71,59,71}, 212) + cn + com.pp.gossiphub.Guard.d(new byte[]{8,-91,-26,39,-124,-113,-108,47}, 40) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-99,-108,98,72,47,13,-88,-121,36,101,-90,3,98,34,-17,-10,-48,-82,-58,59}, 206) + cn + com.pp.gossiphub.Guard.d(new byte[]{-18,-51,112,11,106,47,-3,-62,-86,-33,36}, 206) + en + com.pp.gossiphub.Guard.d(new byte[]{28,123,6,-71,-104,-101,-128,59}, 60) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{31,9,-22,-50,-80,-56,-27,-90,-25,68,-48,-57,-83,-123,-100,106,29,31,20,-13,-41,-85,-41,57,21,18,6,-9,-35,-16,-64,46,111,35,4,-7,-35,-24,-56,38,105,33,21,-25,-51,-32,-7,-34,92,76,43,22,-32}, 77));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{10,31,-3,-57,-22,-75,124,74,32,7,-27,-128,-4,-74,-100,115,72,122,58,-22,-62,-65,-122,113,65}, 75)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{17,24,-18,-4,-37,-71,-36,59,-40,-39,-38,-73,-106,-106,-101,122,92,34,74,-81}, 66) + cn + com.pp.gossiphub.Guard.d(new byte[]{89,-72,-53,-10,-43,81,93,55,3,-9,-42,-12,-51}, 121) + en + com.pp.gossiphub.Guard.d(new byte[]{-71,-104,-85,-42,53,120,37,92}, 153) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{15,25,-6,-34,-96,-40,-11,-74,-9,84,-64,-41,-67,-107,108,90,109,47,-28,-61,-89,-101,39,9,101,55,-10,-48,-90,-123,-33,49,29,27,30,-9,-54,-8,-40,54,121,49,5,-9,-35,-16,-55,46,108,60,27,-26,-48}, 93));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-118,-97,125,71,106,53,-4,-54,-96,-121,101,0}, 203) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{12,7,-13,-33,-66,-98,57,24,-75,-10,55,-108,-13,-73,127,10}, 95) + en + com.pp.gossiphub.Guard.d(new byte[]{115,14,-79,-13,-95,-44}, 83) + cn + com.pp.gossiphub.Guard.d(new byte[]{52,79,114,54,-3,-107}, 20) + gm + com.pp.gossiphub.Guard.d(new byte[]{100,31,-94,-19,-74,-15}, 68) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{10,18,-9,-47,-83,-45,-16,-79,-14,79,-35,-56,-72,-53,73,70,33,9,-11,-123,-21,-61,69,68,45,44,94,-78,-100,-98,-108,124,74,48,15,-75,-101,-13,-66,116,70,42,2,-83,-118,-21,-85,121,88,43,31}, 88));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-20,-89,-109,127,94,62,89,-80,-14,-72,-43}, 191) + en + com.pp.gossiphub.Guard.d(new byte[]{-116,41,106,-85,8,4,8,-91}, 172) + cn + com.pp.gossiphub.Guard.d(new byte[]{26,-69,-8,53,-106,-110,-103,51}, 58) + gm + com.pp.gossiphub.Guard.d(new byte[]{65,98,31,28,-3,-80,109,20}, 97) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{101,30}, 41).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-108,100,76,31,60,4,-20,-38,-87,-118,125,83,118,1,-5,-109,-98,-121,62}, 164) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{121,87,-73}, 89) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-102,127,93,50,27,-22,-54,-19,14,-117,-120,105,43,-24,-53,-75,-120,102,86,36,64,78,-66,-36,-65,-113,115,86,54,87,-7,-57,-12,-127,119,94,32,10,-32,-115,-85,-118,103,76,104,19,-23,-123,-74,-122,100,83,37,44,22}, 213));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{27,19,-29,-47,-65,-46,100,94,35,1,-18,-57,-82,-114,41,5,121,70,-55,-46,-19}, 87) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{8,38,-44,-28,-116,-128,-67,92,108}, 68).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-123,-122,126,5,8,21,-84,-127}, 200) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{120,30,-8,-107}, 88) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{110,55,78}, 34) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{88,-13,-39,-80,-121,125,21,37,80,-22,-42,-92,-97,127,10,32,6,-89,-46,-83,-115,112,2,38,1,18,-5,-99,-12,-74,123,65,98,87,-38,-61,-6}, 120) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-43,-42,-82,-43,120,86,36,20,-4,-113,-89,-98,44,103,60,71}, 152) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{70,-90,-23,-78,-51}, 103) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-19,-123,101,92,40,4,-18,-62,-21}, 205)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{1,52,-62,-7,-117,-78,67,96}, 82).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{108,59,15,-22,-34,-6,-70,119,94,56,6,-76,-104}, 63) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-116,-118,-119,125,65,49,3}, 172));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-3,-93,-108,106,92,62,76,-93}, 178)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{101,75,-89,-105,-24,-52}, 76)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{83,112,49,114,-49,76,66,45,25,-18,-119,-117,-120,111,75,55,67,-86}, 115)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{79,-91,-119,-3,-62,42,21,15,110}, 102));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{93,126,59,120,-39,75,82,58,25,-76,-98,-20,-47,59}, 125)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{99,42,28,-5,-55,-21,-87,102,65,41,21,-91,-113}, 48) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{70,-93,-124,-127,-115,96,82,91,126,86,-87,-117,-22,-40}, 102) : com.pp.gossiphub.Guard.d(new byte[]{-95,-31,-49,-82,-111,117,94,62,88}, 129))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{112,16}, 50).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-66,-122,101,8,5,9,-22,-41,-73,-62,64,80,79,50,20,-7,-33,-6,-47,91,88,63,27,-25,-109}, 172) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-121,-70,-59,67,70,47,18,-96}, 167) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{3,13,-20,-65,-33,-85,-99,114,86,56,26,-5,-45,-11,-122,118,65,62,5,-3,-51,-88,-97,43,95,57,12,-26,-46,-96,-128,35,67,52,20,16,-13,-36,-88,-110,121,88,52,27,-17}, 66));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{44,-4,-60,-85,-58,71,75,44,17,-11,-128,-2,-82,-115,112,82,63,29,-71}, 106)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-109,-69,81,97,21,40}, 214);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{43,-50,-25}, 108).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-83,-122,105,95,57,73,-5,-62,-78,-59,112,76,98}, 144) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-109,114,77,41,58,26,-67,94,91,88,57,116,56,21,-2,-108,-123,-109,125,69,42,78,-26,-55,-82,-102,122,8,21,9,-26,-49,-90,-106,114,0,89,43,17,-16}, 196));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{125,33,14,-25,-50,-66,-102,40,69,41,10,-9,-41,-89,-123,32,107,81,125}, 47) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-6,-35,-67,-127,49,67,42,26,-83,-40,-92,-54}, 118) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-41,-74,-119,109,70,38,65,98,31,28,-3,-65,116,86,53,29,-12,-62,-11,-59,51,81,62,25,-31,-114,-30,-52,121,79,38,24,-30,-56,-27,-112,108,2,51,5,25,-20,-40,-81,-109}, 136));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125,13,97,85,-86}, 146) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-11,-63,-40,-69,-35,111,94,46,89,-20,-40,-10,-71,98,29}, 98) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{27,17,-21,-58,-15,-125,123,79,42,9,-85,-59,-69,-56,117,67,54,16,-30,-48,-75,-64,-118,110,89,61,15,-1,-54,-8,-125,121,21,24,5,-68}, 85) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{108,42,28,-5,-34,-6,-118,125,67,118,88,-86,-109,-98,-121,62}, 63) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{126,52,21,-22,-52}, 60) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-42,-73,-124,98,80,38,0}, 154) : com.pp.gossiphub.Guard.d(new byte[]{2,1,-18,-47}, 69)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{10,35,-57,-18}, 77).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48}, 39) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-38,-78}, 129) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-44,-45,-73,-125,102}, 135) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{30,24,-26,-54,-67}, 82) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{68,66,52,25,-6,-36,-80}, 23) : com.pp.gossiphub.Guard.d(new byte[]{35,-21,-63,-79,-123,120}, 102))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-99,-81,-98,110,25,44,24,-74}, 189) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-65,-98,97,69,46,14,-87,74,71,68,37,118,38,13,-15,-59,-47,-2,-46,60,95,53,89,-87,-105,-69,-102,98,86,114,5,-1,-113,-68,-120,106,89,47,26,-32,-121,-114,-80,64}, 176));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{79,-93,-109,-20}, 111) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-128,-87}, 166).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{120,59,16,-17,-101,-87,-100,108,23,34,26,-76}, 63) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-70,-123,97,66,34,69,102,35,96,-63,83,111,91,51,24,-69,-117,-7,-65,114,91,117,27,-31,-110,-93,-107,96,94,40,2,-85,-7,-95,-121,119,6,49,11,-93,-47,-72,-114,-100,62,117,9,63}, 140));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{43,-18,-57,-70,-56,42,24,101}, 108) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{72,-81,-11,-75,-127,109,70,97,81,95,-22,-46,-4,-120,99,87,59,94}, 104)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{43,-60,-26,-115}, 108).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-114,104,86,100,16,-25,-43,-32,-85,-111,61}, 169) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{17,31,-2,-63,-91,-114,110,9,-86,-25,36,-123,-121,-116,110,77,37,60,10,-67,-45,-87,-38,106,72,50,24,-15,-108,-30,-46,82,95,38,0,-83,-40,-92,-54,122,81,41,5,-91,-20,-106,-90}, 80));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-4,-79,-108,114,72,122,27,-9,-40,-91,-127,113,87,114,5,-1,-113}, 191) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-64,-88,-98,108,83,105,27,-30,-46,-27,-112,108,2}, 143) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,85,62,30,-71,90,87,84,53,103,35,23,-1,-44,-17,-33,45,73,37,15,-5,-49,-66,-58,108,74,99,5,-32,-51,-38,-2,-119,115,27,40,28,-2,-59,-77,-122,124}, 192));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-22,-96,-120,126,76,51,73,-22,-56,-87,-106,112,70,38,65,-12,-16,-98}, 175) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{47,-57,-19,-107,-95,92}, 106);
            if (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{126,29,58}, 57).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{33,-44,-30,-103,-85}, 114).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-37,-2,-105}, 156).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-97,-125,104,65,44,28,-12}, 205) : (com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-48,-35,-72,-98,124}, 147) : com.pp.gossiphub.Guard.d(new byte[]{70,64,50,21,-12}, 21)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{47,-62,-21}, 104).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-108,-102,123,64,38}, 214) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{59,-9,-40,-91,-127,113,65,33}, 121) : com.pp.gossiphub.Guard.d(new byte[]{104,43,0,-1}, 47))) : (com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{124,49,20,-14,-56}, 63) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-125,112,88}, 215) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-94,-106,97}, 150) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-74,-128,109,118,80,60}, 163) : com.pp.gossiphub.Guard.d(new byte[]{-42,-47,-79,-123,100}, 133))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-46,-27,-19,-120,-72}, 129).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-40,-49,-69,-98,98,6,6,11,-22,-52}, 139) : (com.pp.gossiphub.Guard.d(new byte[]{126,29,58}, 57).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{109,44,5,-12}, 42) : (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-61,-16,-41,-77,-113}, 128) : com.pp.gossiphub.Guard.d(new byte[]{41,-27,-49,-69,-113,126}, 108)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-13,-66,126,83,36,11,-23,-116,-117,-54}, 211) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{38,-27,-47,-83,-107,103,1,-94,-33,-36,-67}, 103) + fName + com.pp.gossiphub.Guard.d(new byte[]{-113,-67,-103,109,82,57,73,-18,-46,-86,-119,36,84,42,8,-20,-6,-98,-83,-112,122,67,48,22,-16}, 175));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-23,-92,104,69,46,1,-25,-126,-127,-64}, 201) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-67,-16,-76,-103,114,24,37,19,-7,-47,-78,-127,116,84}, 157));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-94,-19,-81,-68,-107,61,115,29,60}, 130)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{1,11}, 64).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{7,-25,-45,-26,-105,113,77,44,8,-18,-8}, 105))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-61,-19,-116,-91,65,105,3}, 140), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-53,-115}, 157);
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
