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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{126,87,36,5,-4,-60,-69,-109,99,82,32,28}, 25);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-19,-90,-101,116,79,53,68,-53,-61,-77,-126,-112,108}, 170);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{33,14,-19,-79,-45,-72,-114,124,95,62,25,-6,-45,-90,-38,116,93,34,3,-26,-34,-91,-115,121,72,38,26}, 66);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-35,-7,-109,-89,83,106}, 152);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{28,126,93}, 47);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-96,-128,-1,-34,61}, 145);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{74,-83,-116}, 126);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-67,-101}, 143);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-76,-109,-14,-47}, 101);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{30,124,91}, 45);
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
        return com.pp.gossiphub.Guard.d(new byte[]{67,63,12,-27,-56,-72,-125,99,93}, 49).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{116,89,56,90,-31,-35,-78,-101,106,90,99,4,-30,-34}, 23).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-76,-101,96,81,35,5,-26,-35,-88,-98}, 151).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-2,-86,-109,78,73,42,15,-21,-61,-19,-95,105,65,80,45,62,-18,-50,-77,-118,125,69}, 48).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{113,67,41,31,-6,-62,-95,-126,100,76,58}, 18).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,61,22,-3,-39,-87,-103,115,93,41,0,-88,-58,-74,-102,114,85,47,50,23,-13,-39,-87}, 212).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{67,59,31,-6,-50,-93}, 51).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{1,-18,-51,-111,-82,-108,114,21,48,24,-11}, 98).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-75,-126,110,73,34,2,-17,-59,-66,-122}, 209).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,125,88,53,18,-72,-47,-90,-110,117,94,62,11,-31,-38,-94}, 158).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{56,15,-5,-55,-93,-123,101,76}, 79).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-45,-65,-108,33,79,52,1,-91,-35,-91,-101}, 54).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{20,-28,-44,-82,-118,115,88,61}, 119).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-81,-124,103,7,47,6,-21,-64,-22,-128,112,64,58,38,80,-4,-43,-74}, 204).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-35,-74,-117,100,95,37,28,-14,-64,-77,-97,125}, 186).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{64,63,49,-31,-60,-69,-75,101,65,36}, 48), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-9,-50,-93,-120,83,66,46}, 144)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{14,-23,-54,-93,-70,109,71}, 105))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-49,-67,-123,127,83,61,22,-10,-18,-73,-114,99,72}, 185), com.pp.gossiphub.Guard.d(new byte[]{25,-14,-49,-88,-109,105,80,54,4,-9,-37,-95}, 126));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{113,90,39,0,-5,-63,-72,-114,124,79,35,25}, 22);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-100,110,82,41,1}, 77)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{125,88,53,18,-55,-63,-67,-121,126,84}, 26))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{45,31,-21,-47,-79,-97,112,80,12,21,-16,-35,-86,-79,121,69,63,6,-20}, 91), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{26,8,-27,-50,-95,-105,34,105,41,43}, 72)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{110,36,10,-27,-38,-24,-92,116,80,45,16,-25,-45}, 45)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{4,20,-4,-44,-73,-115,33,109,86,48,24,-18,-101,-114,-128,123,88,57,27}, 71)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-105,-113,107,4,9,3,-20}, 199)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-100,-123,119,82,59,29,-78,-11,-65,-104,96}, 216)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-103,-116,122,78,34,6,-28,-61,-4,-87,101,80,54,65,-45,-21,-33,-77,-104}, 206)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-75,-121,127,93,99,35,-24,-51}, 168)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{58,-13,-56,-87,-112,104,23,30,20,-26,-47,-67,-125}, 125) : activeGameId)))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-22,-51,-90,-113,86,88,44,1}, 141)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-29,-85,-111,126}, 64))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{46,18,-28,-36,-78,-102,119,85,15,8,-17,-64,-87,-76,122,66,47}, 88), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{4,-23,-56,-22,-111,109,66,43,58,10,-77,-44,-78,-114}, 103)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,106,54,15,-46,-43,-66,-101,127,87,97,45,-27,-51,-92,-103,74,90,50,15,-10,-63,-79}, 188)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{88,53,20,-74,-38,-81,-122,96,86,32,8,-28,-50,-87,-61,111,89,51,25,-4,-56,-85,-116,106,70,48}, 59)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-43,-70,-103,61,66,56,30,-95,-60,-84,-127}, 182)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-53,-86,-121,108,6,35,20,-28,-61,-84,-116,101,79,72,48}, 48)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,48,30,-21,-128,-84,-107,102,4,62,4,-12}, 213)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,104,79,32,9,-91,-55,-69,-119,125,95,107,5,-22,-49}, 147)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{117,90,57,93,-1,-44,-94,-120,107,74,45,6,-17,-38,-26,-128,105,86,55,10,-14,-55,-95,-83,-100,114,78}, 22) : "")))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-63,-86,-105,112,75,49,8,30,-20,-33,-77,-119}, 166) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-38,-51,-92,-109,119,77,55,27,-95,-31,-45,-69,-113,104}, 137), com.pp.gossiphub.Guard.d(new byte[]{96,48,47,94,-12,-46,-81,-97,126,74,62,2,-20,-108,-91,-105,99,89,41,7,-18,-51,-65,-125,102,70,103,0,-28,-51,-81,-121,101,14}, 33));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-4,-37,-107,-123,96,87,25,9,-19,-64}, 140), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-113,84,79,36,9,-18,-54}, 174), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-28,-77,-122,103,90,61,31,-80,-3,-85,-100,121,66,56,12,-20}, 183), com.pp.gossiphub.Guard.d(new byte[]{-56,-37,-77,-108,103,86,114,29,-1,-56,-18,-124,98,11,62,6,-88,-9,-106,-59,72,107,18,65,-26,-10,-52,-82,-120,53}, 152));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{112,24,40,-60,-1,-117,-86}, 62).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{59,-6,-37,-72,-125,123,64,115,93,-79,-15,-84,-115,104,95,56,74,-53,-60,-88,-123,110,65,39}, 122),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{109,47,3,-30,-50,-82,-55,103,85,102,22,-31,-48,-79,-120,111,113,30,47,25,-19,-43,-78,-99,115,22,55,13,-77,-13,-75,-99,102,64,99}, 47) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{20,-13,-36,-75,-80,103,73}, 115), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-34,-93}, 156), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-44,-69,-125,123,77,52,57,-28,-48}, 141), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-103,121,75,61,1,-24,-56,-102,-128,98,91,50}, 205), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{36,7,-9,-53,-73,-123}, 69), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-45,-86,-89,114,78,37,29,-31,-41,-75}, 186), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{11,36,-51,-19,-106}, 70).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-50,-39,-87,-116,124,74,119,59,-12,-35,-67,-122,116,94,46,0,-18,-55}, 157), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-46,-42,-95,-123,119,71,97,50,26,-17,-56,-75,-119,127,93,120,95}, 135) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{-1,-3,-111,122,84,61,25,-29,-39,-89,-115,51,83,33,0,-81,-37,-67,-120,106,94,44,72,-18,-43,-27,-106,102,83,52,9,13,-5,-39,-14,-37,74,85,61,22,-27,-48,-12,-100,98,84,62,79,-34,-3,-20,-89,66,121,104,19,-23,-123,-79,-109,102,64,52,58,80}, 190));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{62,-8,-45,-86,-128,126,73,107,47,-15,-40,-82,-108,96,64,99,77,-95,-14,-38,-88,-110,119,94,62}, 114),
                                    com.pp.gossiphub.Guard.d(new byte[]{-126,-127,98,69,76,45,93,-6,-44,-88,-39}, 195) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-95,-41,-34,-83,-35,110,94,44,22,-13,-46,-78,-43,123,65,114,20,-24,-33,-89,-97,105,79,100}, 129));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{-113,-12}, 181) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{41,-51,-9,-121}, 122).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{114,85,62,23,-50,-39,-85}, 21))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-32,-57,-88,-127,92,75,37}, 135))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{68,115,1,51,-46,-1,-108,-116}, 23) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{56,16,36,-37,-17,-114,-92}, 50));
                }
            }
        }
        if (!daemonStarted) {
            daemonStarted = true;
            startCoreDaemon();
        }
        return START_REDELIVER_INTENT;
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            pendingAfterSync = null;
        }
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{44,2,-42,-63,-87,-116}, 75), com.pp.gossiphub.Guard.d(new byte[]{106,9,88,-37,-2,-123,-44,64,87,35,6,-26,-51,-88}, 58), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-10,-40,-112,-121,99,70}, 145))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{39,-58,-107,-104,-69,66}, 119))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{104,-123,6,7,-28,-79,103,64,36,38}, 72))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-24,-121,-42,89,124,3}, 184))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-14,19,-112,-115,110,63,-23,-54,-82,-112}, 210))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{114,17,64,51,-42,-19,-4}, 34) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-47,-63,-47,-69,-111,60,105,63,10,-20,-40,-92,-112,112,18}, 129)));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{58,-47,-23,-123,-53,42,13}, 105), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-60,-16,-105,-93,66,104}, 133)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-102,122,93,55,18,-28,-58,-96,-118,44,95,37,73}, 214) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{127,94,-95}, 81));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{58,-16,-40,-82,-100,99}, 127)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{109,9,35,-41,-29,-102}, 40));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-110,-14,-47}, 163), com.pp.gossiphub.Guard.d(new byte[]{91,-67,-100}, 110), com.pp.gossiphub.Guard.d(new byte[]{24,121,102}, 33), com.pp.gossiphub.Guard.d(new byte[]{-102,-14,-42,53}, 168), com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-4,-37}, 142), com.pp.gossiphub.Guard.d(new byte[]{5,99,66,-95,-128}, 52) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{26,10,-23,-44,-82,-42,80,90,54,0,-10,-55}, 91)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-102,-80,66,118,30}, 214).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{13,5,9,-5,-47,-4,-106,111,74,44,87,-12,-48,-12,-110,102,17,60,10,-17,-34,-72,-53,59,8}, 65)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-33,-41,-84,-110,100,21,53,83,-28,-48,-68,-122,106,13,0,14,-4,-52,-92,-57,46,20,100,78,-94}, 154) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-13,-68,-124,59,118,47,86,-73}, 190) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{-86,-64,-90,-57}, 138) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-53,-14}, 158) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{75,-18,-58,-83,-108,104,2,48,67,-25,-39,-87,-84,-118,61,-34,-37,-40,-71,-22,-74,-104,114,81,105,82,-35,-58,-31,-50,60,12,102,74}, 107) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{87,-7,-37,-72,-118,50,86,63,10,-3,-115,-71,-101,42,93,39,71,-54,-45,-22}, 119) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-122,-79,71,109,29,53,-39,-21,-127,-112}, 213) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-126,-75,93,120,8}, 209).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-105,-97,100,74,60,77,-67,-117,-25,-55,49,30,127,92,-67,-102,-5}, 210)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{121,53,14,-4,-54,-9,-91,112,70,37,23,-79,-13,-96,-121,99,12,61,11,-27,-35,-94,-58,45,21,99,79,-95,-103,-122,-25,-60,37,2,99,80}, 60));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-48,-79,-114,104,82,52,30,-72,-28,-77,-121,98,86,114,87,-80,-19,-95,-116,126,79,106,42,-25,-50,-88,-106,42,13,108}, 160));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-32,-105,-93,70,106,17,47,-61,-28,-103,-67,116}, 179) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{24,59,-48}, 95).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{23,63,-43,-3,-119,-76}, 82).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{9,40,-63}, 78).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{32,-54,-26,-112,-90,89}, 101).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-3,-44,-70,-47,102,78,34,24,-23,-117,-30}, 117) + qv + com.pp.gossiphub.Guard.d(new byte[]{18,122,24,-24,-57,-70,-100,113,87,114,-109,16,13,-18,-71,101,91,112,73,-76,-102,-26,-47,52,19,98,8,-13,-65,-51,-68,-102,126,73,45,88,-10,-40,-95,-99,62,80,48,30}, 59));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-5,-126,-78,121}, 168) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{19,-65,-47}, 111) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{37,-51,-15,-125,-87}, 105).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{9,37,-58,-5,-109,-71,68,104,15,30}, 75) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{98,21,61,-40,-24}, 49).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{95,106,18,51,-49,-15,-81}, 25) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-19,-128,-77,-67,72,126,29,47}, 145));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{105,28,40,-55,-15,-113,-107}, 47) + sv + com.pp.gossiphub.Guard.d(new byte[]{72,98,14,-62,-11,-99,-72,72}, 52));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-54,-7,-113,-84,82,98,58}, 140) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-26,-119,-92}, 154) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{22,61,-53,-24,-106,-82,118}, 80) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-66,-48,124}, 194) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{66,64,42,11,-23,-106,-21,-84,104,91,51}, 17)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{107,41,10,-2,-36,-70,-126,117,5,3,22,-21,-59,-91}, 45)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-61,-12,-93,-32,-96,-125,-108}, 38));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{13,8,-23,-52,-69,-108,38,117,37,22,-15,-60,-92}, 76)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{47,15,-5,-45,-4,-85,74,25,20,63,-58,-107,-75,-125,98,17,36,0,-82,-50,-93,-123,126,64,38,18,-29,-117}, 96));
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

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-31,-83,-113,-116,123}, 162), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-125,-69,65,125,19,42,-33,-3,-121,-77,71,117}, 208));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{47,-8,-40,-92,-57,79,65,53,3,-91,-41,-73,-115,113,80,90,58}, 110)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-59,-42,-74,-114,45,91,76,52,10,-2,-102,-86,-116,120,70,37,17,-9}, 132)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{24,13,-29,-39,-8,-96,114,66,113,3,-5,-63,-67,-100,110,78}, 89) : com.pp.gossiphub.Guard.d(new byte[]{39,-52,-124,-126,-105,117,79,31,14,17,-3,-62,-6,-118,108,88,38,5,-15,-41}, 102)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-36,-55,-81,-107,52,126,62,4,-16,-108,-100,-68,49,-46,-49,-52,-83,-8,-86,-102,41,74,50,4,-25,-56,-90,-62,117,79,31,45,9,-13,-53}, 157)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{60,-23,-49,-75,-44,92,69,63,3,-15,-109,-99,-65,48,-51,-50,-49,-84,-1,-85,-103,40,69,51,7,-26,-49,-89,-63,116,112,30,46,8,-12,-54}, 125)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-112,-123,123,65,96,56,-22,-38,-23,-89,73,6,-89,-28,33,-126,-107,-127,-113,62,95,41,25,-8,-43,-67,-41,98,90,116,0,-26,-34,-96}, 209) : com.pp.gossiphub.Guard.d(new byte[]{-61,-24,-32,-112,-80,61,-34,-37,-40,-71,-20,-74,-122,53,86,38,16,-13,-36,-86,-50,121,67,107,25,-3,-57,-73}, 130)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{63,-5,-49,-84,-116,61,6,22,5,-27,-57}, 108);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{110,44,30,-1,-35,-30,-41,66,64,38,17,-3}, 61);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{20,22,-32,-63,-89,-40,33,102,94,45,9}, 71);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{28,43,-39,-13,-104,-70,76,109,3,26}, 79) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-78,-103}, 146) + ms + com.pp.gossiphub.Guard.d(new byte[]{123,70,125}, 22));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{51,-60,-28,-128,-70,76,124,55}, 114) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-95,-121,125,28,22,6,-4,-56,-20,-92,68}, 181)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{16,5,-5,-63,-32,-86,98,88,44}, 81)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-7,-94,-126,122,25,23,0,-8,-58,-86,-50,66,98}, 184)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{123,44,12,-8,-101,-111,-122,122,68,52}, 58)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-39,-62,-94,-102,57,103,51,1,-80,-32,-128}, 152)));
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
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-26,-86,74}, 136)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{80,121,111,47,-8,-40,-92,-54,89,68,38,31}, 17)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{41,-41,-25,-125,-91,104,3,46,65,-20,-97,-78,-35}, 121));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{37,-37,-29,-121,-95,108}, 117) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{39,-22,-36,-78,-103,97,73,109,0,-30,-36,-84,-56,96,71,40,1,-93,-58,-96,-108,-98,48,19,114}, 116));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-102,-94,83,109,3,39,-52}, 144));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-23,-62,-65,-104,99,89,32,6,-12,-57,-85,-111}, 142).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-17,-45,-72,-111,124,76,63,31,-31}, 157).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{63,19,-5,-42,-85,-108,100,64,61,0,-9,-61}, 92).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-54,-82,-122,97,91,62,27,-1,-43,-67}, 153).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{93,37,5,-32,-56,-91}, 45).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{41,30,-22,-51,-90,-122,99,73,50,10}, 77).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{4,-13,-57,-75,-121,97,65,40}, 115).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-115,113,83,40,1,-22}, 174).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-96,-128}, 145);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{4,100,67,-94,-127}, 53);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-123,-30}, 188);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-122,-26}, 180);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-99,-108,98,72,106,40,-28,-53}, 206)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{110,7,43,-62}, 41));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{118,87,-76}, 79);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{13,103,70,-91,-124}, 56);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{102,71,-92}, 95);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-80}, 102);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{79,66,52,26,-72,-10,-70,-103}, 28)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-16,-47,62}, 201);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{30,126,93,-68,-101,-6}, 47);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-2,-38,57,24}, 203);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-88,-116}, 154);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{77,68,50,24,-70,-8,-76,-101}, 30)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-14,-103}, 128));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{1,110}, 56);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{88,-68,-101,-6,-39}, 109);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{13,107,77}, 63);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{73,-81}, 123);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-52,-57,-77,-97,59,123,53,20}, 159)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-123,-30}, 188);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{39,1,96,95,-66}, 18);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-70,-102,-7,-40}, 139);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{94,-66}, 108);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-25,-86,-100,114,16,14,2,-31}, 180)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{64,-95}, 121);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118,-23}, 93);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118}, 93);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-114}, 156);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{13,4,-14,-40,-6,-72,116,91}, 94)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-106,-65,67,106}, 209));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-102,-5}, 163);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23,-56,39}, 155);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118}, 93);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{25,127}, 43);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-38,-84,-126,32,94,82,49}, 132)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-82,69}, 164));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{43,7,102}, 24);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-117,-19,-52,43,10}, 190);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{30,121,88}, 42);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{15,105}, 61);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48,-49}, 131);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-56,-61,-73,-101,55,119,57,24}, 155)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51}, 191);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-116,-20,-53,42,9,104}, 189);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86}, 61);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{11,109}, 57);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-35,-44,-94,-120,42,104,36,11}, 142)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-90,-119,99,70,48,10,-20,-58,-32,-85,-111,61}, 138) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{90,-67,-100}, 116));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{106,0,50,-58,-18}, 38).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{81,79}, 96), com.pp.gossiphub.Guard.d(new byte[]{-11,-45}, 199), com.pp.gossiphub.Guard.d(new byte[]{107,77}, 94), com.pp.gossiphub.Guard.d(new byte[]{-117,-18}, 188), com.pp.gossiphub.Guard.d(new byte[]{29,115}, 36), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-47}, 197), com.pp.gossiphub.Guard.d(new byte[]{103,70}, 84), com.pp.gossiphub.Guard.d(new byte[]{-1,-35}, 201), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{-29,-61,37}, 210), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{13,38,-60,-29}, 74).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-92,-124,-29,-62}, 149), com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125,-30}, 117), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,36,3,98}, 214), com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58,25,120}, 173), com.pp.gossiphub.Guard.d(new byte[]{-108,-16,-17,-50,45,12}, 161), com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59,36,3,98}, 152) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-79,-81}, 128), com.pp.gossiphub.Guard.d(new byte[]{115,85}, 65), com.pp.gossiphub.Guard.d(new byte[]{-96,-124}, 149), com.pp.gossiphub.Guard.d(new byte[]{39,4}, 30), com.pp.gossiphub.Guard.d(new byte[]{89,-65,-103}, 107), com.pp.gossiphub.Guard.d(new byte[]{2,99,64}, 59) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{119,85,-76,-109}, 70), com.pp.gossiphub.Guard.d(new byte[]{-120,-20,-53,42}, 189), com.pp.gossiphub.Guard.d(new byte[]{16,116,80,79,-82}, 34), com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40,7,102}, 187), com.pp.gossiphub.Guard.d(new byte[]{31,121,88,-73,-106,-11}, 42), com.pp.gossiphub.Guard.d(new byte[]{-20,-51,42,11,104,73}, 213) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-125,-31,-64}, 178), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-59}, 183), com.pp.gossiphub.Guard.d(new byte[]{25,123,90}, 44), com.pp.gossiphub.Guard.d(new byte[]{77,-86,-117}, 116), com.pp.gossiphub.Guard.d(new byte[]{-10,-46,49,16}, 195), com.pp.gossiphub.Guard.d(new byte[]{-109,-16,-47,62}, 170) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-103,-9,-42}, 168), com.pp.gossiphub.Guard.d(new byte[]{-67,-105,-10}, 136), com.pp.gossiphub.Guard.d(new byte[]{102,70,-91,-124}, 87), com.pp.gossiphub.Guard.d(new byte[]{13,103,70,-91}, 56), com.pp.gossiphub.Guard.d(new byte[]{3,101,95,-66,-99}, 49), com.pp.gossiphub.Guard.d(new byte[]{86,-73,-108,-11,-46}, 111) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-24,-57}, 154), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-22,-55,40}, 156), com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76,-85,-118}, 31), com.pp.gossiphub.Guard.d(new byte[]{47,9,104,71,-90,-123}, 26), com.pp.gossiphub.Guard.d(new byte[]{95,-67,-100,-5,-38,57,24}, 110), com.pp.gossiphub.Guard.d(new byte[]{118,87,-76,-107,-14,-45,48}, 79) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-65,75,127,14}, 188).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-69,-99}, 142), com.pp.gossiphub.Guard.d(new byte[]{-14,-46,49}, 195), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-54}, 188), com.pp.gossiphub.Guard.d(new byte[]{26,126,93}, 47), com.pp.gossiphub.Guard.d(new byte[]{83,-80,-111}, 106), com.pp.gossiphub.Guard.d(new byte[]{21,114,83,-80}, 44) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,121,88}, 42), com.pp.gossiphub.Guard.d(new byte[]{-1,-39,56}, 202), com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76}, 31), com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23,-56}, 155), com.pp.gossiphub.Guard.d(new byte[]{70,-90,-126,-31,-64}, 116), com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70,-91,-124}, 25) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{46,-57,-21,-126}, 105).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,0,127,94}, 17), com.pp.gossiphub.Guard.d(new byte[]{3,101,68,-93}, 54), com.pp.gossiphub.Guard.d(new byte[]{46,14,106,73,-88}, 28), com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-6,-39,56,23}, 140), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,51,18,113,80}, 197), com.pp.gossiphub.Guard.d(new byte[]{-112,-15,-34,63,28,125}, 169) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-41,-1,-107,-67,73,116}, 146).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{18,119}, 35), com.pp.gossiphub.Guard.d(new byte[]{-10,-46}, 195), com.pp.gossiphub.Guard.d(new byte[]{47,12}, 22), com.pp.gossiphub.Guard.d(new byte[]{-6,-46,54}, 200), com.pp.gossiphub.Guard.d(new byte[]{9,118,87}, 48) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{77,-85}, 127), com.pp.gossiphub.Guard.d(new byte[]{112,80,79}, 65), com.pp.gossiphub.Guard.d(new byte[]{-86,-126,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{-74,-110,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{-97,-3,-36,59}, 174), com.pp.gossiphub.Guard.d(new byte[]{-18,-49,44,13}, 215) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-71,80}, 183).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{1,127,94,-67}, 48), com.pp.gossiphub.Guard.d(new byte[]{-73,-111,-16,-17}, 130), com.pp.gossiphub.Guard.d(new byte[]{44,8,108,75,-86}, 30), com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125,-30,-63}, 86), com.pp.gossiphub.Guard.d(new byte[]{-88,-116,-21,-54,41,8}, 157), com.pp.gossiphub.Guard.d(new byte[]{31,124,93,-70,-101,-8}, 38) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-108,-66,74,124,10,53}, 209).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,-69}, 108), com.pp.gossiphub.Guard.d(new byte[]{-73,-111}, 133), com.pp.gossiphub.Guard.d(new byte[]{-88,-116}, 157), com.pp.gossiphub.Guard.d(new byte[]{85,-78}, 108), com.pp.gossiphub.Guard.d(new byte[]{30,126,90}, 44), com.pp.gossiphub.Guard.d(new byte[]{84,-75,-110}, 109) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,112,111}, 33), com.pp.gossiphub.Guard.d(new byte[]{-79,-109,-14}, 132), com.pp.gossiphub.Guard.d(new byte[]{3,97,64,-65}, 50), com.pp.gossiphub.Guard.d(new byte[]{126,90,-71,-104}, 75), com.pp.gossiphub.Guard.d(new byte[]{8,108,72,-89,-122}, 58), com.pp.gossiphub.Guard.d(new byte[]{107,73,-88,-121,-26,-59}, 90) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-82,69}, 164).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,66,-95,-128}, 83), com.pp.gossiphub.Guard.d(new byte[]{10,110,77,-84}, 63), com.pp.gossiphub.Guard.d(new byte[]{25,127,89,-72,-105}, 43), com.pp.gossiphub.Guard.d(new byte[]{98,66,-95,-128,-1,-34}, 83), com.pp.gossiphub.Guard.d(new byte[]{20,112,111,78,-83,-116}, 33), com.pp.gossiphub.Guard.d(new byte[]{108,77,-86,-117,-24,-55}, 85) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-111,-69,79,123,2}, 192).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-20}, 189), com.pp.gossiphub.Guard.d(new byte[]{-127,-25}, 179), com.pp.gossiphub.Guard.d(new byte[]{40,12}, 29), com.pp.gossiphub.Guard.d(new byte[]{78,-81}, 119), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-101}, 109), com.pp.gossiphub.Guard.d(new byte[]{-86,-117,-24}, 147) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116}, 126), com.pp.gossiphub.Guard.d(new byte[]{-78,-106,-11}, 135), com.pp.gossiphub.Guard.d(new byte[]{38,6,101,68}, 23), com.pp.gossiphub.Guard.d(new byte[]{-88,-116,-21,-54}, 157), com.pp.gossiphub.Guard.d(new byte[]{21,115,85,-76,-109}, 39), com.pp.gossiphub.Guard.d(new byte[]{91,-71,-104,-9,-42,53}, 106) };
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98}, 81), com.pp.gossiphub.Guard.d(new byte[]{-103,-5,-38,57}, 172), com.pp.gossiphub.Guard.d(new byte[]{74,-94,-122,-27,-60}, 120), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61,28,123,90}, 207), com.pp.gossiphub.Guard.d(new byte[]{-72,-100,-5,-38,57,24}, 141), com.pp.gossiphub.Guard.d(new byte[]{-75,-110,-13,-48,49,30}, 140) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{118,86}, 71), com.pp.gossiphub.Guard.d(new byte[]{-66,-98}, 140), com.pp.gossiphub.Guard.d(new byte[]{-16,-44}, 197), com.pp.gossiphub.Guard.d(new byte[]{122,91}, 67), com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-19}, 159), com.pp.gossiphub.Guard.d(new byte[]{86,-73,-108}, 111) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-72,-104,-9}, 137), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56}, 186), com.pp.gossiphub.Guard.d(new byte[]{113,111,78,-83}, 64), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65}, 20), com.pp.gossiphub.Guard.d(new byte[]{75,-83,-121,-26,-59}, 121), com.pp.gossiphub.Guard.d(new byte[]{38,6,101,68,-93,-126}, 23) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{0,55,-61,-26,-118}, 83).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56}, 186), com.pp.gossiphub.Guard.d(new byte[]{-117,-23,-56,39}, 186), com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126,-31}, 116), com.pp.gossiphub.Guard.d(new byte[]{-75,-109,-14,-47,48}, 132), com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60,27,122}, 206), com.pp.gossiphub.Guard.d(new byte[]{7,101,68,-93,-126,-31}, 54) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{101,67,-94,-127}, 84), com.pp.gossiphub.Guard.d(new byte[]{35,5,100,67}, 22), com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-3,-36,59}, 143), com.pp.gossiphub.Guard.d(new byte[]{-32,-64,63,30,125,92}, 209), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{110,78,-83,-116,-21,-54,41}, 95) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-128,-87}, 166).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-11,-48,-49}, 193), com.pp.gossiphub.Guard.d(new byte[]{121,87,-74,-107}, 72), com.pp.gossiphub.Guard.d(new byte[]{119,85,-76,-109,-14}, 70), com.pp.gossiphub.Guard.d(new byte[]{105,71,-90,-123,-28,-61}, 88), com.pp.gossiphub.Guard.d(new byte[]{97,67,-94,-127,-32,-33}, 84), com.pp.gossiphub.Guard.d(new byte[]{-88,-120,-25,-58,37,4,99}, 153) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,74,-87}, 91), com.pp.gossiphub.Guard.d(new byte[]{15,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{78,-86,-119}, 123), com.pp.gossiphub.Guard.d(new byte[]{-127,-18,-49}, 184), com.pp.gossiphub.Guard.d(new byte[]{94,-70,-103,-8}, 107), com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-6,-39,56}, 140) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{86,127,3,42}, 17).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{99,11,59,-55,-25}, 47).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{6,37,50}, 65).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{98,8,58,-50,-26}, 46).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-17,-98,-88,79,125}, 188).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-56,-26,-108,-92,76}, 132).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{41,-63,-11,-121,-83,32,55,115,28,36,-69}, 101) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,-3,-34,-66,-109,100,14,1,26,-91}, 116)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{41,-62,-32,-113}, 110).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{107,8,47,-53,-9}, 40));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-119,-105,118,73,61,67,-63,-50,-87,-79,-115}, 200)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-93,72,97,12,60,-44,-122,-22,-60,66,111,12,47}, 205));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-115,-101,122,69,49,71,-44,-54,-89,-120,103,85,51}, 204)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-100,-69,95,99,111,65,-83,-17,-118,-71,65}, 180));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{100,52,19,-18,-40,-32,-100,-111,116,82,40}, 37)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{124,22,50,-60,-14,-115}, 57).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{33,-45,-32,-120,-61,78,100,22,26,50}, 103));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-41,-74,-119,125,3,4,20,-27,-13}, 136)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{89,117,22,43,-61,-106,-6,-44,64,113,30,34,-54}, 27));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-3,-85,-118,117,65,119,52,-6,-37,-96,-122}, 188)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-33,-5,-111,-95,50,114,31,38,-64,-2}, 119));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-115,-101,122,69,49,71,-59,-54,-83,-115,113}, 204)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-54,-13,-122,-80,33,115,106,12,58,-39}, 102));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{3,17,-16,-13,-57,-3,-81,110,72,62,29}, 66)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{13,63,-43,-5,-98,-90,40,96,3,40,-41}, 78));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{12,28,-5,-58,-80,-56,64,67,40,23}, 77)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-105,-96,66,105}, 208).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{124,17,52,-46,-24}, 63));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{87,69,36,31,-21,-111,-109,-128,103,67,63}, 22)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{68,122,28,34,-80,-128,-18,-95,69,125,15,58}, 20));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{59,-23,-56,-69,-113,53,120,58,4,-12,-61}, 122)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-74,75,99,19,39,-57}, 187));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-15,-65,-98,97,85,107,40,-26,-57,-76,-110,96,86,48}, 176)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{21,58,-35,-3,-127}, 86));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-91,-124,127,75,113,51,-32,-57,-93,-97}, 182)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-18,-124,-84,90,96,31}, 171).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{96,6,48,-35,-26,-128,-84}, 51));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{0,16,15,-14,-60,-4,-88,110,88,53,30,-8,-44}, 65)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,-90,79,114}, 196));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-64,-65,-126,116,12,12,15,-28,-37}, 145)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-119,-96}, 135).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-85,79,102,97,79,95,-35,-14,-107,-75,73}, 197));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-125,-111,112,115,71,125,63,-12,-45,-73,-117}, 194)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{31,55,-35,-27,-111,-84}, 90));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,94,84,60,10,-16,-49}, 97)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-14,-115}, 129));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{10,26,-7,-60,-66,-58,66,65,46,17}, 75)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-123,-82,76,91}, 194).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-69,90,124,2}, 213));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,69,123,57,-10,-47,-71,-123}, 192)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-120,-94,78,120,14,49}, 205).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{124,17,54,-43,-103,-9,-41,83,123,17,33,-43,-24}, 61));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-109,-127,96,67,55,77,-51,-58,-89,-122}, 210)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-17,-126,-85,86}, 168));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{91,73,40,27,-17,-107,-109,-106,127,66}, 26)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{23,32,-62,-23}, 80).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-126,-91,69,121}, 174));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{25,7,-26,-39,-83,-45,81,94,57,1,-3}, 88)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{101,16,38,-59,-9}, 54).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-34,-23,-103,-68,76,8,97,70,-57,-21,-126,-80,69,0,124,17,52,-46,-101,-104,-74,87,100,2}, 141));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-61,-47,-80,-77,-121,61,111,62,8,-17,-35}, 130)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-103,-74}, 189).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{32,-61,-24,-105,-61,42,114,1,25,59,-67,-128,-26,-50,41,8,126}, 103));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-49,-35,-68,-121,115,9,15,2,-21,-42}, 142)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-100,-76,66,104,23,77,-92,-8,-117,-81,77,7,122,88,-73,-109,-14,-56}, 179));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{23,5,-28,-33,-85,-47,85,65,43,31,-21,-46}, 86)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{81,121,13,63,-43}, 29).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{65,84,34,22}, 22) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-4,-70,-116,107,78}, 175) : com.pp.gossiphub.Guard.d(new byte[]{-14,-72,-118,126,86}, 190));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{89,86,49,25,-27}, 26) : com.pp.gossiphub.Guard.d(new byte[]{8,22,-5,-36,-77,-127,103}, 90);
            color = com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-111,-72}, 159).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{5,10,-19,-51,-79}, 70); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{107,3,41,-39,-19,-112}, 46).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{58,-18,-33,-75}, 124); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{63,-13,-44,-87,-115}, 125); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{115,32,7,-29,-33}, 48); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{37,49,-37,-17,-101,-94}, 96).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-2,-71,-103,109,76}, 173); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-97,-110,123,70}, 216); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{105,2,32,-49}, 46).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{13,2,-27,-59,-71}, 78); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{12,38,-62,-12,-126,-67}, 73).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{12,18,-12,-54,-8,-40,54,121,61,5,-9,-62}, 92); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{111,35,4,-7,-35,-83,-107,117}, 45); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{99,12,46,-59}, 36).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-73,-109,111}, 160); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-24,-126,-82,88,110,17}, 173).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{3,27,-17,-64,-91,-123,107}, 80); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-5,-66,-105,106}, 188); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-82,69}, 164).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{56,-11,-48,-74,-124}, 123); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{52,-34,-22,-100,-86,85}, 113).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-111,-99,119,67,55,22}, 212); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-39,-40,-79,-120}, 158); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-70,81}, 184).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{1,14,-23,-15,-51}, 66); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{0,23,-29,-58,-86,-50,78,67,34,4}, 83); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{120,27,48}, 63).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{90,89,54,9}, 29); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{107,35,9,-7,-51,-80}, 46); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{117,58,29,-3,-63}, 54); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-124,-83}, 162).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-47,-48,-71,-128}, 150); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{25,21,-1,-53,-65,-114}, 92); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39), com.pp.gossiphub.Guard.d(new byte[]{123,56,31,-5,-57}, 56) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{82,113,30}, 21), com.pp.gossiphub.Guard.d(new byte[]{-9,-85,-128,105,68,52,44}, 165) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-101,-77,67,113,31}, 215), com.pp.gossiphub.Guard.d(new byte[]{-55,-51,-71,-112,115}, 154) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-89,75,98}, 201), com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-94,-124,122}, 141) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,5,47,-37,-17,-98}, 44), com.pp.gossiphub.Guard.d(new byte[]{-121,-107,-102,114}, 193) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-112,-77,88}, 215), com.pp.gossiphub.Guard.d(new byte[]{-119,-123,102,91,51}, 203) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{41,-63,-11,-121,-83}, 101), com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-114,114,90}, 186) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72), com.pp.gossiphub.Guard.d(new byte[]{-101,-104,127,91,39}, 216) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-119,-71,77,112}, 142), com.pp.gossiphub.Guard.d(new byte[]{1,4,-30,-56,-85}, 82) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66), com.pp.gossiphub.Guard.d(new byte[]{102,37,50,13}, 33) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-101,-87,71}, 143), com.pp.gossiphub.Guard.d(new byte[]{100,34,16,-32,-56}, 40) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{38,-49,-45,-6}, 97), com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48}, 39) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-54,-32,-120,-66,76,115}, 143), com.pp.gossiphub.Guard.d(new byte[]{-55,-47,-71,-123,53,27,115,62,-8,-58,-86,-99}, 153) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{57,-40,-15}, 126), com.pp.gossiphub.Guard.d(new byte[]{1,13,-18,-45,-53,-69,-113,111}, 67) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-50,-28,-106,-102,-78}, 130), com.pp.gossiphub.Guard.d(new byte[]{-24,-82,-104,127,82}, 187) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-107,-66,92,107}, 210), com.pp.gossiphub.Guard.d(new byte[]{27,24,-1,-37,-89}, 88) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{1,45,-57,-13,-121,-122}, 68), com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-121,104,77,45,3}, 168) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,18,59}, 56), com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-122,121}, 173) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{121,17,37,-41,-3}, 53), com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-80,-105,106}, 147) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100), com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122}, 121) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-35,-9,-125,-73,86}, 116), com.pp.gossiphub.Guard.d(new byte[]{-51,-55,-93,-105,99,90}, 136) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111), com.pp.gossiphub.Guard.d(new byte[]{51,-10,-33,-94}, 116) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{113,25,45,-33,-11}, 61), com.pp.gossiphub.Guard.d(new byte[]{99,50,4,-12}, 52) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-71,80}, 183), com.pp.gossiphub.Guard.d(new byte[]{44,-31,-60,-94,-104}, 111) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42), com.pp.gossiphub.Guard.d(new byte[]{61,-10,-41,-74,-40,56,22,16,26,-10,-64,-74,-119}, 124) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,62,-41}, 92), com.pp.gossiphub.Guard.d(new byte[]{-105,-118,99,94}, 208) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,34,-48,-32,-120}, 72), com.pp.gossiphub.Guard.d(new byte[]{48,-10,-64,-89,-70}, 99) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-92,76,122,0,63}, 203), com.pp.gossiphub.Guard.d(new byte[]{114,56,16,-26,-44,-85}, 55) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27), com.pp.gossiphub.Guard.d(new byte[]{90,87,62,24,-26}, 25) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{61,-56,-2,-99,-81}, 110), com.pp.gossiphub.Guard.d(new byte[]{-121,-106,96,71,53,79,-51,-62,-91,-123}, 212) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88), com.pp.gossiphub.Guard.d(new byte[]{-37,-34,-73,-118}, 156) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-82,92,108,4}, 204), com.pp.gossiphub.Guard.d(new byte[]{-61,-53,-69,-119,103}, 143) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64), com.pp.gossiphub.Guard.d(new byte[]{-126,-113,-106,112,78}, 193) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,12,36,-46,-40,-25}, 35), com.pp.gossiphub.Guard.d(new byte[]{-1,-73,-99,101,81,44}, 186) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-81,68}, 203), com.pp.gossiphub.Guard.d(new byte[]{104,43,0,-1}, 47) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{34,-56,-6,-114,-90}, 110), com.pp.gossiphub.Guard.d(new byte[]{4,2,-16,-64,-88}, 72) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-123,-109,123,94,40,30,-2}, 193));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-79,-112,-96,114,85,44,36,-10,-48,-69}, 193), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{24,-2,-52,-87,-117,114,77,27,11,-21,-59,-91,-128,-100,104,94,57,22,-4}, 107), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{113,49,19,-14,-48,-70,-46,50,-47,-10,-32,110,11,75,-53,-22,-113,-6,-121,33,46,36,69,-107,-63,-25,-44,-98,59,12,-5,26,-65,-92,-73,-48,43,84,116,109,-15,-106,-40,-114,43,18,43,77,-106,8,-89,-63,47,-119,35,69,-86,0,-33,-8,-47,124,29,100,25,-66,-121,118,-107,50,44,50,86,-99,-49,-24,-62,108,13,116,9,-82,-115,102,-123,34,54,34,71,-80,-1,-104,-17,-100,60,61,-7,24,-79,-99,-75,-46,44,82,119,64,-17,-119,-54,76,107,12,79,8,-95,-98,-91,-62,47,66,102,103}, 57)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-91,117,80,39,41,-7,-35,-80}, 188), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-44,-80,-98,123,95,15,27,-21,-63,-87,-116,120,72,37}, 181), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{74,40,18}, 40))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{9,-12,-21,-50,-82,-58,52,21,45,86,-6,-45,-6}, 97))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{-21,-42,-75,-112,-116,36,18,115,15,-76,-44,-67,-40}, 131).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-52,-23,-90,-120,107,76,43,10,-22,-58,-69,-44,52}, 140);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{68,63,30,-7,-37,-3,-55,42,80,109,15,-28,-113}, 44) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-21,-41,-93,-105,97,93,60,28}, 153), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-68,-126,120,74,62,0,-25,-55,-97}, 206), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{84,37,4,-24,-58,-102}, 39), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{67,44,15,-31,-55,-110}, 48), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-33,-93,-97,107,93,33,8,-24,-4}, 173), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{96,81,48,28,-22,-10}, 19), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-36,-83,-116,96,78,19}, 175), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-90,-30,-79,-118,102,68}, 134)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{117,60,10,-32,-126,-128,-116,-109}, 38),
                com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-119,104,64,39,23,-15,-127,-76,-80,-34}, 169) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-105,-70,-100,98,86,114,35,-47,-30,-18,-53,44,76,43,4,-19,-121,-75,-124,114,70,49,65,-31,-22,-54,-78,-111,122,78,48,27,-10,-38,-71,-115,51,-48,-47,-28,-81,-44,-88,-98,100,10,36,9,-23,-45,-92,-120,35,81,34,1,17,-66,-45,-71,-98,126,92,60,89}, 183));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-90,-128,126,12,109,74,-37,-57,-92,-115,96,80,48}, 145),
                    com.pp.gossiphub.Guard.d(new byte[]{75,83,58,19,-73,-11,-70,-99,125,65,113,31,-3,-114,-97,-125,104,65,44,28,-12,-122,-93,-106,108,79,97,20,23,-5,-99,-72,-119,117,73,60,24,-31,-37,-8,-45,119,95,36,10,-4,-115,-83,-123,115,9,62,6,-22,-48,-95,-61,99,79,36,127,10,-4,-52,-5,-69,105,72,59,15,-75,-37,-95,-46,93,95,44,5,-83,-6,-86,-122,124,77,105}, 27));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-58,-64,-78,-107,116,16,13,23,-3,-51,-72,-103,41,0,10,7,-3,-124,-113,-108,47,0,13,107,77,-75}, 149),
                    com.pp.gossiphub.Guard.d(new byte[]{61,-24,-64,-82,-119,125,8,20,18,-28,-61,-90,-62,103,82,80,51,93,-24,-45,-65,-39,124,69,57,5,-16,-36,-91,-97,60,15,43,3,-8,-50,-72,-55,124,70,52,2,-31,-41,-30,-110,116,126,89,56,92,-77,-117,-12,-54,34,6,124,84,-14,-36,-75,-48,123,79,61,76,-34,-60,-91,-121,100,77,101,40,-11,-116}, 110));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-27,-74,-106,110,13,121,55,15,-7,-101,-4,-39,75,71,51,16,-16}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{8,26,-22,-103,-103,-126,98,90,121,53,-5,-61,-75,-49,122,66,108,24,-2,-56,-70,-109,38,87,37,19,-21,-59,-32,-66,-117,105,83,123,28,-16,-54,-78,-40,53,96,50,2,-79,-29,-65,-117,104,72,107,30,-26,-120,-76,-111,108,80,32,10,-95,-13,-34,-72,-104,60,19,109,75,-88,-38,-91,-36,52,28,114,55,-15,-36,-70,-51,36,31,120,89,-27,-44,-17,-59,43,3,22,20,-14,-3,-47,-3,-44,42,2,105,21,-28,-97,-5}, 92));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-4,-79,-108,114,72,118,89,-34,-62,-77,-103,52,21,114,51,-1,-64,-67,-103}, 191),
                    com.pp.gossiphub.Guard.d(new byte[]{-125,-73,-111,114,79,62,90,-38,-41,-66,-104,102,24,115,52,-28,-43,-93,-50,98,94,107,40,-26,-57,-76,-110,37,66,49,13,-20,-128,-53,-74,-104,60,95,40,22,-24,-45,-71,-126,122,19,51,31,-12,-113,-70,-116,124,11,11,25,-8,-53,-65,-59,107,81,98,45,-17,-4,-43,-3,-86,122,86,44,29,-73,-48,-70,-122,51,91,63,22,-26,-64,-92,-104,110,10,33,7,-21,-62,-21}, 192));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-41,-33,-81,-99,123,22,23,13,-29,-45,-94,-125,47,6,0,13,-13,-118,-123,-98,41,6,116,84,-77,-117}, 155),
                    com.pp.gossiphub.Guard.d(new byte[]{112,39,13,-27,-4,-54,-3,-80,126,76,60,20,-69,-106,-80,-102,103,87,35,80,-5,-49,-65,-117,110,94,105,4,-30,-48,-96,-120,35,10,112,77,78,-82,-115,-11,-37,123,87,60,87,-30,-44,-92,-45,71,95,60,0,-19,-58,-20,-89,124,7,104,46,-24,-45,-91,-113,107,69,96,51,27,-21,-39,-73,-119,57,90,50,15,-6,-38,-73,-46,32,0,127,78,-20,-34,-82,-54,107,68,40,5,-18,-63,-89,-52}, 35));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-112,108,15,5,18,22,-24,-40,-4,-35,58,123,55,24,-27,-63,-12,-78,126,93}, 166),
                    com.pp.gossiphub.Guard.d(new byte[]{-48,-41,-90,-62,67,79,80,45,9,-68,-6,-74,-107,56,88,56,85,-40,-42,-92,-108,124,15,35,2,-24,-50,-22,-99,103,7,52,0,-30,-54,-82,-115,32,126,82,49,92,-24,-50,-72,-116,100,22,52,0,-77,-35,-65,-109,106,2,109,3,-7,-118,-67,-121,96,65,41,1,-93,-29,-76,-108,-112,51,121,46,18,-20,-36,-8,-36,54,102,36,22,-9,-43,-2}, 133));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-15,-66,-103,97,93,97,76,-40,-33,-69,-113,98,6,99,68,-60,-57,-84,-109}, 178),
                    com.pp.gossiphub.Guard.d(new byte[]{40,-2,-43,-66,-44,117,64,62,29,-81,-38,-91,-119,43,78,59,7,-9,-62,-86,-109,109,14,97,5,17,-22,-40,-82,-37,123,87,33,87,-9,-40,-69,-122,124,69,112,0,-4,-115,-68,-103,111,90,45,19,-86,-123,-91,-115,102,1,52,62,14,-67,-3,-85,-118,117,65,119,25,-25,-108,-97,-99,114,91,111,56,-20,-64,-66,-113,39}, 120));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-58,-52,-66,-126,106,5,6,26,-14,-64,-77,-84,-34,53,113,58,2,-71,-12,-95,-40,53,6,99,66,-72}, 138),
                    com.pp.gossiphub.Guard.d(new byte[]{36,-13,-39,-79,-112,102,17,28,10,-8,-56,-96,-57,42,76,38,19,-29,-41,-28,-113,103,87,37,51,94,-75,-115,-10,-56,41,8,126,86,-12,-38,-73,-46,101,81,63,78,-40,-62,-89,-123,106,67,103,42,-13,-118,-29,-73,111,83,74,46,13,-13,-55,-82,-100,124,23,62,28,-13,-37,-14,-99,117,89,43,1,-1,-117,-85,-101,109,7,36,9,-21,-64,-87,-124,100,63,77,60,26,-2,-42,-96,-42}, 119));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{20,1,-25,-35,-4,-92,110,94,109,74,-85,-7,-71,-115,98,66}, 85),
                    com.pp.gossiphub.Guard.d(new byte[]{-36,-58,-74,-59,69,86,54,14,-83,-53,-33,-83,-36,111,85,121,25,-30,-62,-70,-103,114,70,52,80,-5,-49,-67,-97,43,75,39,12,-89,-43,-78,-115,119,65,41,64,44,-1,-37,-71,-37,53,25,30,22,-27,-63,-12,-36,50,101,37,29,-20,-62,-20,-104,122,76,45,3,-90,-60,-86,-102,118,72,45,58,80}, 136));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{8,5,-32,-58,-76,-54,37,116,42,12,-14,-128,-103,-2,-65,115,84,41,13,-3,-59,-91}, 75),
                    com.pp.gossiphub.Guard.d(new byte[]{-55,-47,-76,-99,53,119,60,27,-1,-61,-29,-50,93,69,37,25,-87,-121,-25,-86,108,82,38,17,-95,-49,-51,-2,-65,115,84,41,13,-3,-59,-91,-43,114,65,61,28,-80,-53,-68,-126,124,79,37,30,-26,-121,-32,-59,112,66,50,65,-63,-17,-50,-79,-123,59,85,43,88,-37,-39,-74,-97,51,100,48,28,-6,-53,-29}, 153));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-17,-81,-101,126,93,119,52,-20,-60,-78,-127,98,16,103,35,-20,-44,-21,-90,127,6,103,84,-80,-108,-22}, 188),
                    com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-86,-128,103,87,98,50,-12,-2,-39,-72,-48,59,95,55,12,-14,-60,-11,-128,114,64,54,21,-5,-114,-66,-104,106,77,44,72,-81,-105,-24,-42,54,18,104,64,30,-16,-39,-4,-113,123,73,120,34,-8,-39,-69,-112,121,17,28,25,-96}, 136));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{44,-7,-33,-91,-60,92,70,54,69,-94,-125,-111,-111,101,122,90}, 109),
                    com.pp.gossiphub.Guard.d(new byte[]{78,88,40,87,-41,-64,-96,-100,63,101,49,31,-82,-39,-93,-53,107,92,60,8,-21,-60,-80,-122,34,85,33,47,13,-67,-35,-75,-98,57,75,32,31,-31,-41,-69,-46,66,81,41,11,-83,-125,-21,-84,104,91,51,70,-86,-124,-105,-105,115,66,80,126,14,-20,-34,-65,-99,56,86,56,12,-32,-38,-65,-108,62}, 26));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-66,-104,102,24,115,33,-27,-47,-94,-121,99,77,107,76,-87,-17,-94,-117,118}, 153),
                    com.pp.gossiphub.Guard.d(new byte[]{-102,-128,107,76,102,38,-21,-54,-84,-110,44,63,109,41,29,-10,-45,-73,-103,55,89,39,84,-44,-41,-68,-125,47,72,63,3,-26,-118,-83,-102,104,86,33,11,-12,-52,-31,-58,-33,106,92,44,91,-37,-55,-88,-101,111,21,59,1,-78,-3,-65,-116,101,13,26,10,-26,-36,-83,-55}, 202));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{39,-25,-45,-74,-107,47,108,52,28,-22,-39,-70,-56,47,107,36,28,-93,-18,-73,-50,-33,44,8,108,82}, 116),
                    com.pp.gossiphub.Guard.d(new byte[]{-2,-87,-121,111,74,60,71,-43,-47,-91,-124,103,13,96,58,16,-23,-39,-87,-38,109,89,37,17,-16,-64,-13,-127,101,81,40,11,-83,-124,-6,-57,59,29,119,79,-91,-59,-83,-122,33,84,94,46,93,-55,-43,-74,-106,123,92,118,57,-30,-99}, 173));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{94,75,41,19,-74,-18,-72,-120,55,16,117,39,-29,-41,-76,-108}, 31),
                    com.pp.gossiphub.Guard.d(new byte[]{-128,-110,98,17,17,26,-6,-62,-31,-65,107,89,104,19,-23,-123,-91,-106,118,78,45,62,10,-8,-100,-81,-101,105,75,119,23,-5,-48,-13,-127,102,89,59,13,-27,-116,-104,-117,111,77,103,73,-91,-30,-94,-111,117,0,16,126,41,-23,-55,-72,-106,56,68,38,16,-15,-41,-14,-112,126,86,58,4,-31,-50,-28}, 212));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-12,-71,-100,122,64,126,81,-43,-63,-85,-97,107,82,106,79,-88,-32,-93,-120,119}, 183),
                    com.pp.gossiphub.Guard.d(new byte[]{-25,-65,-106,127,19,17,30,-7,-63,-67,-63,44,110,36,12,-6,-64,-65,-59,107,81,98,38,-27,-14,-51,-3,-102,105,85,52,88,-13,-60,-70,-124,119,93,38,30,-81,-120,-19,-104,106,90,105,41,-9,-42,-87,-99,35,77,51,64,51,-15,-34,-73,-37,76,88,52,2,-13,-101}, 183));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{14,25,-31,-45,-11,-74,106,66,48,3,-4,-114,-27,-95,106,82,105,36,-15,-120,-27,-42,54,18,104}, 89),
                    com.pp.gossiphub.Guard.d(new byte[]{20,3,-23,-63,-96,-106,33,119,94,40,24,-80,-101,-65,-105,108,82,36,85,-32,-46,-96,-106,117,91,110,26,-19,-35,-81,-55,32,22,107,87,-79,-109,-21,-63,97,113,90,125,8,-6,-54,-7,-83,121,90,58,23,-8,-110,-99,-122,33}, 71));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{94,75,41,19,-74,-18,-72,-120,55,16,117,39,-29,-41,-76,-108}, 31),
                    com.pp.gossiphub.Guard.d(new byte[]{102,48,0,-81,-17,-72,-104,100,7,29,9,-9,-122,-79,-117,35,67,52,20,16,-13,-36,-88,-98,58,77,57,7,-27,-107,-75,-99,118,17,35,24,-25,-39,-81,-125,42,122,41,1,-29,-123,-21,-61,68,64,51,43,94,-78,-100,-113,-113,107,90,56,86,-26,-60,-74,-105,117,16,46,0,-12,-40,-94,-121,108,6}, 50));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122,56,19,19,28,-3,-64,-18,-53,44,108,47,4,-5}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{65,89,44,5,-83,-17,-92,-125,103,91,107,70,-60,-55,-82,-115,33,15,31,27,19,-7,-55,-67,-128,56,88,36,85,-45,-42,-65,-126,48,73,60,2,-31,-117,-82,-101,103,87,34,10,-13,-51,-30,-57,32,107,95,45,92,-38,-54,-87,-108,110,22,58,6,-77,-2,-66,-109,100,14,27,13,-25,-33,-84,-58}, 17));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-24,-82,-104,127,82,118,55,-19,-61,-77,-126,99,15,102,32,-19,-45,-22,-91,126,9,102,87,-79,-109,-21}, 187),
                    com.pp.gossiphub.Guard.d(new byte[]{11,18,-6,-48,-73,-121,50,98,36,14,-23,-56,-32,-53,111,71,60,2,-12,-123,-80,-126,112,70,37,43,94,-18,-56,-70,-99,124,24,127,71,-72,-122,-26,-62,56,16,46,0,-23,-116,-65,-117,121,8,18,8,-23,-53,-96,-119,33,108,73,112}, 88));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-105,-128,96,92,127,37,-15,-33,-18,-53,44,120,58,12,-19,-61}, 214),
                    com.pp.gossiphub.Guard.d(new byte[]{-108,-66,-114,61,125,46,14,-10,-107,-125,-105,101,20,39,29,-79,-47,-70,-102,98,65,42,30,-20,-120,-77,-121,117,87,99,3,-17,-60,-97,-83,-118,117,79,57,17,-72,-28,-73,-109,113,19,125,81,-42,-50,-67,-103,44,4,106,61,-3,-43,-92,-118,36,80,50,4,-27,-5,-98,-68,-110,98,78,48,21,-14,-104}, 192));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-127,-115,103,83,39,38,82,-67,-1,-76,-109,119,75,119,80,-75,-13,-74,-97,98}, 196),
                    com.pp.gossiphub.Guard.d(new byte[]{-27,-74,-106,110,13,76,39,19,-1,-56,-6,-106,118,23,52,26,-11,-63,-74,-33,48,127,39,14,-25,-117,-84,-101,103,74,102,1,-10,-52,-78,-123,111,104,80,125,90,-69,-50,-72,-120,55,119,37,4,-1,-53,-15,-97,125,14,1,3,-24,-63,-23,-66,102,74,48,1,-83,-126,-23,-95,-111,106,84,113,57,-5,-41,-8,-125,127,69,110,83,-43,-44,-67,-100,46,17,113,75,-66,-103,-8,-53,38,96,42,6,-16,-58,-71,-1,-62,32,28,104,74,-87,-111,-7}, 164));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{33,-12,-62,-71,-117,45,10,107,40,-26,-55,-75,-126,37,103,44,11,-17,-128,-3,-79,-110,111,79}, 114),
                    com.pp.gossiphub.Guard.d(new byte[]{53,-32,-56,-90,-127,117,0,108,59,15,-22,-34,-6,-70,119,94,56,89,-76,-42,-68,-123,117,93,110,92,-68,-101,-6,-39,40,15,41,23,-92,-62,-84,-104,32,124,75,46,8,-12,-41,-7,-101,120,95,59,84,-27,-45,-67,-123,106,7,109,74,-85,-34,-88,-104,39,103,53,20,-17,-37,-31,-77,-102,108,75,57,85,-70,-4,-82,-110,100,76,116,16,-25,-62,-92,-128,99,72,62,75,-39,-52,-70,-111,99,5,52,2,-5,-46,-32,-80,-117,105,28,34,21,-20,-54,-9,-126,116,70,52,23,-27,-112,-84,-127,100,66,56,74,-81,-120,-91,-119,100,86,39,66,-30,-49,-42,-80,-35,120,73,53,9,-21,-105,-76,-102,123,64,38,81,-28,-64,-18,-58,57,27,122,72}, 102));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{12,58,8,-8,-48,-5,-72,96,72,54,5,-26,-108,-5,-65,112,72,111,34,-5,-126,-21,-40,57,24,110}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{71,86,62,20,-13,-37,-18,-95,105,93,47,5,-88,-50,-88,-59,96,81,45,17,-28,-16,-55,-77,-48,59,95,55,12,-14,-60,-11,-128,114,64,54,21,-5,-114,-95,-119,125,79,37,72,-81,-105,-24,-42,51,18,104,64,30,-16,-39,-4,-113,123,73,120,34,-8,-39,-69,-112,121,17,28,25,-96}, 20));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-10,-76,97,71,61,81,-64,-61,-81,-108,44,13,106,58,-8,-62,-93,-127}, 152),
                    com.pp.gossiphub.Guard.d(new byte[]{1,21,-29,-110,-112,-71,47,111,56,24,-28,-118,-103,-124,102,95,101,76,-9,-41,-77,-114,-116,62,122,46,30,-1,-41,-8,-128,126,80,58,83,-45,-8,-16,-96,64,4,108,31,-27,-119,-85,-107,103,67,48,67,-92,-127,-77,-70,-116,107,89,123,21,-21,-36,-78,-124,102,20,50,7,-27,-33,-94,-113,121,69,40,11,-27,-60,-66,-56,37,119,51,7,-28,-60,-97,-67,-124,127,87,63,10,-72,-28,-73,-109,113,19,122,70,-94,-97,-93,-98,37,11,101,73,-50,-58,-75,-111,36,11,118,83,-80,-14,-51,-12,-36,52,26,13,13,-27,-44,-70,-44,59,3,105,64,-30,-35,-28,-62}, 85));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-108,-121,115,65,99,32,-32,-61,-44,-85,-115,60,29,122,43,-3,-60,-94,-102,102,86}, 199),
                com.pp.gossiphub.Guard.d(new byte[]{22,17,-28,-128,-3,-65,-98,119,78,42,89,-53,-42,-96,-112,52,92,60,81,-28,-57,-85,-51,109,91,58,78,-5,-121,-95,-124,105,70,98,17,-31,-8,-37,-3,-98,126,92,54,10,-14,-106,-73,-99,116,18,52,20,-26,-38,-66,-52,120,69,105,17,-24,-45,-27,-121,98,76,97,18,26,-19,-55,-77,-119,127,25,49,25,-74,-124,-12,-121,115,65,112,14,-32,-44,-72,-126,103,76,102}, 67));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66}, 157).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{98,1,46}, 37).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-22,-104,-88,64}, 144).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-28,-109,-89,66,118}, 183).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{1,32,-55}, 70).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{63,-50,-8,-97,-83}, 108).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{127,23,39,-43,-29}, 51).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{118,28,46,-46,-6}, 58).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{42,-24,-55,-74,-112,35,99,45,12}, 104)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{10,10,-25,-56,-30,-82,78}, 70)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-101,-103,118,95,115,36,-16,-36,-70,-117}, 215)));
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
            com.pp.gossiphub.Guard.d(new byte[]{-96,-35,-76,-97,127,79,36,71,-27,-49,-85,-53,112,87}, 143), com.pp.gossiphub.Guard.d(new byte[]{0,61,20,-1,-33,-81,-124,39,95,36,12,-22,-116,-79,-108}, 47), com.pp.gossiphub.Guard.d(new byte[]{-119,-74,-122,106,76,110,19,10}, 166), com.pp.gossiphub.Guard.d(new byte[]{9,54,17,-84,-64,-88,-114,-48,109,72}, 38),
            com.pp.gossiphub.Guard.d(new byte[]{24,32,16,-6,-41,-67,-125,63,77,39,3,-93,-40,-65}, 55), com.pp.gossiphub.Guard.d(new byte[]{-108,-66,-104,108,86,121,20,-16,-47,-3,-102,99,90,97,15,-27,-59,-27,-102,125}, 187), com.pp.gossiphub.Guard.d(new byte[]{48,90,60,8,-6,-107,-72,-100,117,25,52,4,-68,-48,-72,-98,32,93,56}, 31)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-27,-64}, 150);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{-40,-65,-109,117,25,117,69,-90,-123,-12,-51,50,30,32,29,-31,-50,-29}, 189) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{20,53,22,-11,-24,-91,-106,123,65,55,46,-15,-53,-92,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,90,-96,-6,-35,-75,-109,59,11,108,72,-73,-120,-11,-37,99,64,62,19,-96,-118,-23,-61,100,69,36,55,-12,-59,-86,-106,102,125,32,4,21,-66,-113,-30,-44,126,92,46,88,-8,-64,-72,-97,24}, 59);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{98,12,30,45,-50,-20,-102,-82,81,5}, 33) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-82,-126,-65,-110,121,93,45,10,-87,-57,-83,-115,45,64,48,47,33,-19,-50,-76,-103,124,75,36,86,-70,-57,-86,-127,101,85,34,65,-17,-59,-91,-54}, 142) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{119,21,38,82,-90}, 34)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-72,76,107,4,45,-5}, 174) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{41,-45,-14,-124,-89,75,40}, 104));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-116,-72,95,107,10,32}, 205).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-16,-112,-91,47,25}, 165)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{26,58,-53,-127,-13}, 79));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{56,-40,-19,-25,-47}, 109)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{48,-57,-11,-121,-98,-77,88,64}, 99) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-41,-31,-128,-78,81,121,90}, 150));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-21,-99,-68,70,101,13}, 170).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-111,-37,45}, 153)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{96,40,9,-17,-118,-101,-121,104,82,101,11,-15,-126,-105,-119,-115,106,72,61,23,-70,-12,-71,-124,98,80,38,83,-70,-29,-65,-128,122,13,3,37,-93,-121}, 46))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{18,55,-56,-12,-75}, 67));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-32,-57,-84,-116,111,69,92,42,20,-14,-36,-12,-41,54}, 102)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{50,-15}, 110), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{74,-56,-49,-96,-119}, 112)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{31,38,-49,-15}, 72), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{125,40,1,-13,-49,-85,-125,35,68,46,18,95}, 42) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{102,17,-21,-125,-92,-120,110,118,77,53,92,-9,-43,-72,-100,126,88,50,90,-67,-100}, 70));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-116,-72,95,107,10,32}, 205));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-109,-91,-66,90,100}, 193), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{124,49,19,-14,-34,-71,-115,125,83,118,-105,20,17,-14,-80,101,91,33,64,-33,-46,-92,-118,97,73,33,69,-24,-54,-76,-124,32,123,95,41,29,-75,-108,-9}, 63));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{45,-51}, 108).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-94,-112,102,19,53,16,-3,-54,-18,-113,99,74,56,13,-88,-63,-81,-105,119,87,110,65,-12,-9,-37,-77,-36,111,91,41,88,-60,-49,-69,-105,51,115,61,28,-95}, 152));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{12,26,40,-40,-16}, 64).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{8,38,-44,-28,-116,-1,-42,80,125,3,90}, 68) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{51,6,-16,-34,-71,-97,58,25,-70,-9,52,-107,-12,-80,125,88,62,28,-76,-115}, 96) + cn + com.pp.gossiphub.Guard.d(new byte[]{-100,-5,-122,57,24,27,0,-69}, 188) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-111,114,86,40,80,109,46,111,-52,88,79,37,13,-28,-46,-27,-89,108,75,47,19,95,-79,-99,-114,-108,121,82,61,3,-27,-107,-5,-45,65,69,49,8,-21,-115,-22,-53,75,89,56,11,-1}, 213));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-117,-114,120,86,49,23,-78,-103,-109,-128,103,67,63,75}, 216) + cn + com.pp.gossiphub.Guard.d(new byte[]{81,114,47,108,-51,64,93,100}, 113) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-18,-40,-74,-111,119,18,113,-110,15,12,-19,-52,72,69,32,6,-12,-100,-27}, 120) + cn + com.pp.gossiphub.Guard.d(new byte[]{104,71,-6,-123,-28,-91,119,68,44,101,94}, 72) + en + com.pp.gossiphub.Guard.d(new byte[]{125,92,-25,-102,-7,-76,97,24}, 93) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-65,-103,101,27,-72,-7,58,-105,-123,-112,120,86,49,5,-80,-20,-95,-124,98,88,106,70,-88,-31,-77,-128,104,3,109,65,-62,-16,-47,-82,-120,59,21,121,52,-14,-64,-80,-104,51,20,113,49,-1,-34,-95,-107}, 160));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{121,34,2,-6,-103,-128,-117,127,83,42,10,-83,-17,-93,-117,102,91,103,37,-9,-47,-86,-111,100,82}, 56)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-100,106,64,39,5,-96,-65,92,93,94,59,26,26,23,-2,-40,-90,-50,51}, 198) + cn + com.pp.gossiphub.Guard.d(new byte[]{-74,-107,-88,-45,50,116,62,10,-4,-54,-75,-47,42}, 150) + en + com.pp.gossiphub.Guard.d(new byte[]{68,-93,-34,-31,-64,-77,104,19}, 100) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-14,-41,-79,-115,51,-48,-47,-46,-81,-3,-88,-128,110,73,61,72,-60,-55,-84,-118,112,2,110,64,44,-21,-49,-69,-98,58,22,120,48,-13,-40,-89,-45,61,17,28,10,-8,-56,-96,-53,44,9,9,23,-10,-55,-67}, 120));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-116,-109,-90,-112,126,89,63,90}, 37) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-65,-117,103,70,38,65,-96,125,62,127,-36,59,127,55,66}, 167) + en + com.pp.gossiphub.Guard.d(new byte[]{20,47,82,-46,-34,-11}, 52) + cn + com.pp.gossiphub.Guard.d(new byte[]{-20,-105,42,110,37,93}, 204) + gm + com.pp.gossiphub.Guard.d(new byte[]{-116,-73,-54,69,94,105}, 172) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{74,82,55,17,-19,-109,48,113,-78,15,29,8,-8,-117,-119,-122,97,73,53,69,-85,-125,-123,-124,109,108,30,114,92,-34,-44,-68,-118,112,79,117,91,-77,-2,-76,-122,106,66,109,74,-85,-21,-71,-104,107,95}, 24));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{65,72,62,12,-21,-55,-20,-61,79,71,104}, 18) + en + com.pp.gossiphub.Guard.d(new byte[]{-124,33,98,-93,0,124,48,93}, 164) + cn + com.pp.gossiphub.Guard.d(new byte[]{22,-73,-12,49,-110,-106,-99,47}, 54) + gm + com.pp.gossiphub.Guard.d(new byte[]{26,-69,-8,53,-106,-103,-126,61}, 58) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{46,-41}, 98).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-56,-58,-76,-124,108,63,92,36,12,-6,-55,-86,-99,115,22,33,27,-77,-2,-89,-34}, 132) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{121,87,-73}, 89) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{74,80,49,19,-8,-47,-68,-100,55,-44,-43,-42,-77,-15,-66,-99,127,66,40,24,-18,-118,-8,-56,102,69,49,13,-20,-52,-31,-113,-115,62,79,57,20,-22,-36,-74,-41,113,84,57,22,-78,-59,-65,-49,124,72,42,25,-17,-38,-96}, 31));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-103,-111,101,87,61,80,-6,-64,-95,-125,104,65,44,12,-89,-117,-5,-60,79,84,111}, 213) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{47,-57,-9,-123,-109,-95,94,125,11}, 99).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{55,-8,-64,-9,-70,99,26,115}, 122) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-95,-55,-47,-2}, 129) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-42,-111}, 129) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-12,-105,125,84,35,1,-87,-39,-20,-114,114,64,59,19,-90,-52,-86,-61,118,73,41,44,94,-6,-35,-74,-97,57,16,26,23,-19,-114,-13,-66,103,30}, 212) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-83,-44,127,87,39,21,-29,-114,-92,-97,43,102,63,70}, 151) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-121,-27,-88,117,12}, 166) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{22,60,26,-27,-45,-67,-103,107,0}, 54)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{14,57,-55,-20,-100,-89,88,125}, 93).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-1,-53,-82,-110,54,118,59,26,-4,-62,-16,-60}, 123) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{101,37,-32,-42,-88,-106,-102}, 69));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{105,55,0,-26,-48,-78,-64,-41}, 38)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{55,29,113,69,-70,-110}, 30)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-106,55,116,-79,18,19,31,-18,-36,-87,-52,72,69,32,6,-12,-122,-19}, 182)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{87,-67,-111,-27,-38,50,13,103,70}, 126));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-89,68,69,70,35,113,36,12,19,-66,-112,-30,-37,49}, 135)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-109,-70,-116,107,89,123,57,-10,-47,-71,-123,53,31}, 192) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{97,70,95,-36,-46,-67,-119,126,25,115,66,-90,-123,-11}, 65) : com.pp.gossiphub.Guard.d(new byte[]{73,-55,-41,-74,-119,109,70,38,64}, 105))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-21,-119}, 169).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{87,69,35,2,-83,-18,-92,-123,122,92,103,39,-11,-44,-81,-117,100,68,31,118,62,-13,-46,-76,-118,56}, 17) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-30,-99,32,88,91,48,15,-69}, 194) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-72,-97,50,80,38,14,-25,-63,-83,-119,102,76,104,21,-29,-42,-85,-106,112,66,37,44,94,-24,-52,-65,-101,109,93,51,86,-12,-63,-89,-99,124,81,59,7,-18,-51,-89,-122,112}, 181));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{0,16,-24,-49,-30,-93,111,112,77,41,92,-38,-54,-87,-108,126,83,49,85}, 70)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-125,-85,65,113,5,56}, 198);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{7,27,-16,-39,-76,-124,124,14,62,9,-1,-118,-67,-121,39}, 85) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{14,30,-3,-64,-94,-113,109,8,-91,-26,39,-124,-113,-115,98,75,31,8,28,-16,-50,-65,-39,115,82,51,5,-25,-109,-128,-98,115,68,43,25,-1,-117,-84,-100,100,75}, 79));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-31,-67,-110,123,74,58,30,-84,-55,-91,-122,123,83,35,1,-92,-41,-83,-63}, 179) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-102,-72,87}, 182).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{113,62,25,-31,-35,-19,-97,110,94,105,28,-24,-122}, 50) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{101,51,18,-19,-55,-38,-70,-35,-2,-69,-8,89,-37,-40,-70,-103,113,80,38,81,-95,-113,-83,-126,101,69,106,70,-88,-43,-93,-118,116,70,44,65,-12,-16,-98,-81,-103,125,72,60,11,-1}, 36));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117,5,105,93,-94}, 138) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{35,-5,-49,-86,-119,43,89,44,28,-89,-46,-86,-60,79,84,111}, 112) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-126,126,81,100,16,-10,-64,-89,-70,-34,114,78,123,8,-4,-53,-93,-105,103,64,115,7,-31,-44,-82,-102,104,95,107,30,-26,-120,-117,-112,43}, 200) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-117,-125,119,82,49,83,-31,-44,-92,-49,35,19,108,39,-4,-121}, 216) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122}, 141).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-99,126,67,59}, 211) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-60,-91,-102,124,66,52,22}, 140) : com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-96,-97}, 143)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{3,48,23,-13,-49}, 64) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-50,-65,-107}, 156) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{118,49,17,-27,-60}, 37) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{108,86,40,24,-17}, 32) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-57,-57,-77,-100,121,65,47}, 148) : com.pp.gossiphub.Guard.d(new byte[]{-42,-36,-76,-126,104,87}, 147))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-67,-49,-66,-114,57,76,56,86}, 157) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-103,120,75,47,0,-32,-125,32,97,-94,63,108,56,19,-21,-33,-73,-40,56,22,49,27,-77,-125,-15,-99,96,88,40,76,-1,-59,-23,-102,98,64,55,1,-16,-54,-31,-88,-86,90}, 202));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{96,114,64,-67}, 64) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-117,-82,71}, 204).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{81,80,57,0,-78,-62,-75,-101,46,89,35,75}, 22) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-125,98,93,57,10,-22,-115,46,107,-88,9,27,23,-29,-53,-96,-61,51,1,7,58,19,-67,-45,-87,-38,107,93,56,6,-16,-38,-13,-95,121,95,63,78,-7,-61,-21,-103,112,70,36,70,-51,-15,-121}, 212));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-122,121,9,101,89,-90}, 173) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-105,-2,-90,100,86,60,21,-80,-98,-18,-103,99,11,57,16,-26,-60,-17}, 183)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{25,50,-48,-1}, 94).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50,64,12,-5,-55,-4,-113,117,25}, 197) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-29,-62,-67,-103,106,74,109,-114,11,8,-23,-85,104,74,41,1,-32,-42,-31,-113,-115,62,78,44,30,-12,-35,-8,-58,54,118,59,26,-4,-111,-92,-128,46,94,53,5,-23,-119,-128,-78,66}, 116));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63,75,-24,-58,-89,-108,114,64,32,67,-10,-50,-32}, 208) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{94,84,60,10,-16,-49,-11,-121,118,70,113,4,-32,-114}, 27) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{26,10,-23,-44,-66,-109,113,20,-79,-14,51,-112,-100,-98,104,66,47,74,-72,-120,-94,-120,96,86,36,27,-95,-55,-47,-2,-102,125,86,63,89,-20,-40,-10,-121,113,85,32,20,-29,-57}, 91));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{121,53,31,-21,-33,-82,-42,119,91,60,1,-27,-43,-85,-50,121,67,107}, 60) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{39,-49,-27,-19,-103,-92}, 98);
            if (com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{14,45,-54}, 73).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{73,124,10,33,-45}, 26).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{90,121,22}, 29).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-99,-127,110,71,46,30,-6}, 207) : (com.pp.gossiphub.Guard.d(new byte[]{110,7,43,-62}, 41).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-90,-128,126}, 145) : com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-122,97,64}, 169)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{-122,-91,-78}, 193).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{8,6,-25,-44,-78}, 74) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-11,-71,-102,103,71,55,3,-29}, 183) : com.pp.gossiphub.Guard.d(new byte[]{5,4,-19,-20}, 66))) : (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-119,-122,97,73,53}, 202) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{107,57,14,-26}, 45) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{120,58,4,-12,-61}, 52) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{112,54,0,-19,-10,-48,-68}, 35) : com.pp.gossiphub.Guard.d(new byte[]{32,-25,-61,-73,-118}, 115))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{6,49,-63,-28,-108}, 85).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{3,10,-4,-37,-87,-53,73,70,33,9}, 80) : (com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-99}, 146).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-30,-95,-114,113}, 165) : (com.pp.gossiphub.Guard.d(new byte[]{101,14,44,59}, 34).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115}, 130) : com.pp.gossiphub.Guard.d(new byte[]{84,94,42,28,-22,-43}, 17)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{84,-33,-35,-78,-101,106,74,109,44,-85}, 116) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-70,-116,126,64,48,84,113,50,115,-48}, 186) + fName + com.pp.gossiphub.Guard.d(new byte[]{-75,-57,-89,-109,104,67,111,8,-8,-64,-89,-54,126,64,46,10,-32,-124,-77,-114,96,89,86,48,26}, 149));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-65,-14,-78,-97,112,95,61,88,-41,-106}, 159) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{122,53,-9,-44,-67,-43,102,86,62,20,-15,-36,-85,-119}, 90));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-22,-91,103,68,45,69,-53,-27,-124}, 202)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-118,-66}, 203).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-53,-2,-113,105,85,52,16,-10,-48}, 129))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-98,-74,73,98,4,34,-50}, 209), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{24,92}, 78);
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
