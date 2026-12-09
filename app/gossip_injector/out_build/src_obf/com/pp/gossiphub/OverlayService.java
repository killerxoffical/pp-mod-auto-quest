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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-51,-82,-107,107,82,56,10,-11,-39,-89}, 128);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{98,43,16,-15,-56,-80,-1,-74,124,78,57,21,-21}, 37);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-97,116,66,40,11,-22,-51,-90,-113,122,6,32,9,-10,-41,-86,-110,105,65,77,60,18,-18}, 118);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{1,45,-57,-13,-121,-122}, 68);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-106,-12,-45}, 165);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-30,-63,32}, 148);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-97,-6,-39}, 171);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-119}, 157);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59,36}, 152);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{115,111,78}, 64);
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
        return com.pp.gossiphub.Guard.d(new byte[]{64,62,19,-28,-53,-71,-124,98,94}, 50).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-40,-90,-117,108,67,49,74,-21,-53,-75}, 46).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-90,-116,98,77,50,3,13,-21,-44,-81,-98,104}, 197).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,31,13,-14,-19,-88,-123,110,72,34,74,-64,-54,-96,-113,-116,93,79,41,18,-23,-36,-86}, 209).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{47,25,-13,-39,-68,-120,107,76,42,6,-16}, 76).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,92,41,28,-6,-56,-66,-110,126,72,47,73,-27,-41,-67,-109,118,78,45,54,16,-8,-50}, 181).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-20,-46,-76,-109,121,90}, 156).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{71,44,15,-81,-48,-42,-80,-45,118,90,55}, 36).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{12,-11,-57,-94,-117,109,70,46,23,17}, 104).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{44,1,-32,-126,-84,-117,100,77,105,2,-9,-59,-92,-115,111,68,80,41,19}, 79).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{83,34,20,-28,-56,-48,-78,-103}, 36).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{113,94,61,65,-17,-61,-88,-59,107,80,37,73,-15,-55,-73}, 18).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{78,62,10,-16,-48,-87,-114,107}, 45).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,71,94,51,24,-78,-40,-88,-104,98,78,120,20,-3,-34}, 164).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{21,-2,-61,-68,-121,125,68,42,24,-21,-57,-75}, 114).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-46,-79,-65,-109,118,77,3,23,-13,-38}, 162), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-88,-113,96,73,20,3,-19}, 207)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-92,-125,108,69,96,55,25}, 195))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-12,-60,-78,-74,-104,116,89,63,37,-2,-39,-70,-109}, 130), com.pp.gossiphub.Guard.d(new byte[]{-74,-97,124,93,36,28,-29,-53,-69,-118,104,84}, 209));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{70,47,44,13,-12,-52,-77,-101,107,90,56,4}, 33);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{58,29,-10,-33,-122,-116,126,66,57,17}, 93)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{125,88,53,18,-55,-63,-67,-121,126,84}, 26))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{30,-30,-44,-84,-126,106,71,37,63,24,-1,-48,-71,-92,110,80,44,27,-13}, 104), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{38,-4,-47,-70,-107,123,14,5,5,-1}, 116)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{53,-3,-43,-68,-127,49,115,61,27,-28,-33,-82,-104}, 118)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{43,-11,-33,-75,-112,108,2,12,9,17,-5,-49,-4,-81,99,90,55,24,-8}, 104)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-107,-115,109,2,11,1,18}, 197)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-124,99,76,44,65,-60,-16,-55,-77}, 167)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-51,-67,-113,97,71,43,2,-65,-24,-94,-111,117,0,108,42,28,-14,-33}, 141)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-18,-66,-118,112,80,104,38,-17,-56}, 173)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-128,-119,118,87,42,18,-95,-24,-34,-84,-97,115,73}, 199) : activeGameId)))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-44,-113,-97,101,74}, 84)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{43,10,-25,-52,-105,-105,109,66}, 76))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{26,-18,-40,-96,-114,110,67,33,59,-28,-61,-84,-123,-96,110,86,59}, 108), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-116,114,95,48,31,-19,-106,-65,-97,97}, 130)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-12,-39,-72,-38,65,83,40,55,-18,-61,-92,-126,108,4,10,0,-26,-55,-74,-89,113,87,40,19,26,-20}, 151)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{69,42,9,-83,-49,-72,-109,-117,123,79,37,15,-5,-34,-10,-108,100,76,36,7,-3,-36,-71,-127,107,95}, 38)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-94,-127,37,90,32,6,-87,-52,-92,-119}, 174)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-91,-118,105,13,37,0,-19,-6,-112,-71,-114,122,93,54,22,-13,-39,-94,-102}, 198)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-8,-42,-77,-40,116,77,62,92,-26,-36,-68}, 29)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,36,3,-20,-59,-111,-67,-113,125,65,35,87,-7,-34,-69}, 199)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-12,-39,-72,-38,126,87,35,23,-22,-55,-84,-127,110,89,103,15,-24,-43,-74,-115,115,74,32,18,29,-15,-49}, 151) : "")))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{71,80,45,14,-11,-53,-78,-104,106,85,57,7}, 32) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{32,-9,-46,-91,-99,103,89,53,75,-53,-59,-83,-107,114}, 115), com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-76,-61,107,79,52,58,25,-17,-43,-81,-125,57,78,50,4,-4,-46,-70,-111,112,68,38,1,-29,-116,-83,-117,96,68,34,2,-85}, 134));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-91,117,80,39,41,-7,-35,-80}, 188), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,53,2,-17,-60,-96}, 212), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-40,-49,-70,-101,110,73,43,68,-47,-57,-80,-107,-106,108,88,56}, 139), com.pp.gossiphub.Guard.d(new byte[]{99,62,20,-15,-36,-85,-51,96,68,45,73,-31,-55,-26,-111,107,3,18,49,-96,-45,-10,-115,-36,125,83,43,11,-29,-104}, 51));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{62,-54,-6,-110,-87,89,120}, 112).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-6,-71,-102,119,66,56,1,-76,-100,-14,-80,115,76,43,30,-1,-117,-120,-123,103,68,45,0,-32}, 187),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{87,85,61,28,-12,-44,-17,-127,127,12,56,15,-6,-37,-82,-119,107,4,49,7,-9,-49,-44,-69,-103,60,89,35,89,-39,-45,-69,-100,122,29}, 21) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-35,-86,-79,100,72}, 114), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{87,62,3}, 60), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-51,-92,-102,96,84,35,48,-17,-39}, 150), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{45,29,-11,-57,-79,-115,108,76,30,4,30,-25,-50}, 73), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-38,-92,-102,110}, 112), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-93,-102,87,66,62,21,-19,-47,-89,-123}, 202), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{34,-49,-28,-126,-65}, 111).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{29,8,-2,-35,-81,-101,40,106,39,12,-22,-41,-89,-113,97,113,93,56}, 78), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-47,-45,-90,-128,116,122,30,15,25,-22,-49,-80,-118,114,82,117,92}, 132) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{54,-74,-40,-75,-99,118,80,36,0,-4,-44,-20,-118,122,89,104,18,-10,-63,-91,-105,103,1,41,44,94,-17,-39,-86,-113,112,74,50,18,-69,-108,-125,-98,116,81,60,11,-83,-61,-69,-113,103,8,23,54,-91,-24,-117,-78,33,84,80,126,8,-20,-33,-69,-115,125,25}, 119));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-118,-116,103,70,44,18,-27,-65,-5,-91,-116,114,72,60,28,-73,-103,-11,-90,118,68,62,27,-22,-54}, 198),
                                    com.pp.gossiphub.Guard.d(new byte[]{9,4,-27,-64,-73,-112,34,71,47,45,94}, 72) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-94,-42,-95,-84,-34,111,89,45,21,-14,-35,-77,-42,122,70,115,23,-23,-64,-90,-100,104,72,101}, 130));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{76,106,18,44}, 31).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-49,-90,-117,96,123,42,6}, 168))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-65,-106,123,80,11,26,-10}, 216))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-41,-26,-106,-90,65,82,123,33}, 132) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-126,-26,-110,-79,69,96,10}, 136));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{-59,-87,-65,-106,112,87}, 162), com.pp.gossiphub.Guard.d(new byte[]{-120,-89,54,121,28,35,-78,-30,-75,-99,120,68,47,14}, 216), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-49,-81,-71,108,74,41}, 168))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-98,-67,44,103,2,57}, 206))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-98,63,124,-71,26,11,29,-10,-46,-84}, 190))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{57,-40,-121,-118,-83,84}, 105))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-124,33,98,-93,0,109,59,28,-8,-62}, 164))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-55,-104,-101,-66,69,20}, 122) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-121,-105,123,81,63,82,-61,-43,-68,-102,98,94,46,14,-88}, 215)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-49,-98,-111,-76,75}, 128));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-37,-2,-120,-90,42,13,108}, 136), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{49,-37,-6,-116,-81,67}, 112)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{121,54,22,-7,-45,-74,-128,122,92,54,80,-5,-63,-19}, 58) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{5,100,71}, 43));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{120,50,30,-24,-34,-95}, 61)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{61,-12,-62,-88,-54,72,68,43}, 110)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-65,75,127,14}, 188));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{21,115,82}, 36), com.pp.gossiphub.Guard.d(new byte[]{36,0,127}, 17), com.pp.gossiphub.Guard.d(new byte[]{46,15,108}, 23), com.pp.gossiphub.Guard.d(new byte[]{-103,-1,-39,56}, 171), com.pp.gossiphub.Guard.d(new byte[]{-109,-11,-44,51}, 166), com.pp.gossiphub.Guard.d(new byte[]{24,120,87,-74,-107}, 41) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{89,71,38,25,-19,-109,-105,-97,117,93,41,20}, 24)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-14,-128,-80,88}, 152).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{81,89,45,31,-11,-104,-70,-125,102,64,115,16,-12,-112,-82,-102,45,64,46,11,-6,-36,-25,-41,36}, 29)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-20,-90,-109,99,87,100,2,-94,-41,-95,-77,-105,121,28,23,31,-17,-35,-69,-42,61,5,115,95,-79}, 169) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{43,-28,-36,-29,-82,119,14,31}, 102) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{122,16,-10,-105}, 90) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-49,-10}, 154) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-124,-89,-115,100,83,81,121,9,-68,-34,-94,-112,107,67,118,-105,20,17,-14,-93,113,65,41,8,-74,-117,-122,-97,38,7,119,69,-87,-125}, 164) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-80,-64,-96,-127,117,11,45,6,-19,-44,-26,-112,116,3,54,14,-96,-45,-56,-13}, 144) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-127,-85,95,119,7,53,-61,-46}, 151) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{27,34,-44,-13,-127}, 72).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-32,-86,-105,103,83,96,110,94,-80,-100,-30,-61,32,1,110,79,-84}, 165)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-4,-74,-125,115,71,116,32,-9,-61,-90,-118,46,110,35,2,-28,-119,-66,-122,106,80,33,67,-86,-112,-32,-14,-34,36,5,98,67,-96,-127,-18,-33}, 185));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{30,20,-11,-54,-84,-98,120,82,116,32,-9,-61,-90,-118,46,11,108,41,-27,-56,-70,-125,38,102,43,10,-20,-46,-18,-15,-48}, 92));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{121,12,58,-47,-29,-102,-90,76,109,18,52,3}, 42) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{120,27,48}, 63).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{107,14,39}, 44).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-39,-11,-97,-85,95,110}, 156).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-74,-104,47,88,44,0,-2,-49,-23,-64}, 147) + qv + com.pp.gossiphub.Guard.d(new byte[]{87,-67,-35,-85,-118,117,81,50,18,-75,86,83,80,49,100,38,30,-73,-116,-9,-41,41,28,119,86,-91,-51,-80,-62,114,65,89,59,14,-24,-101,-69,-105,108,94,123,23,-11,-35}, 126));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-39,-20,-100,-101}, 138) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-88,-62,110}, 212) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{108,122,8,56,-48}, 32).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-64,-18,-113,-116,-86,66,125,23,54,-27}, 130) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-124,-77,71,98,22}, 215).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{116,3,53,-54,-12,-120,-112}, 50) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{78,97,12,-36,-21,-97,-70,78}, 50));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-121,-78,-70,91,103,25,7}, 193) + sv + com.pp.gossiphub.Guard.d(new byte[]{-78,-36,112,120,15,59,-34,-30}, 206));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-16,-121,-79,86,104,20,12}, 182) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{92,15,34}, 32) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-43,-32,-108,-75,85,107,49}, 147) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{109,1,51}, 17) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{50,-16,-6,-37,-71,-58,59,124,56,11,-29}, 97)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{13,15,-24,-36,-78,-108,96,87,99,37,-12,-55,-37,-69}, 75)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-7,14,-99,-98,-102,121,82}, 96));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{93,88,57,28,-21,-60,-10,-91,117,70,33,20,-12}, 28)));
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
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-27,-71,-115,105,6,21,52,-93,-18,-119,-80}, 170), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-34,-48,-76,-119,124}, 157), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{113,21,47,47,-63,-4,-119,-81,85,109,25,39}, 34));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-22,-65,-99,103,10,0,12,-10,-58,-30,-110,116,112,78,45,25,-1}, 171)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{5,22,-10,-50,-19,-101,-116,116,74,62,90,-22,-52,-72,-122,101,81,55}, 68)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{99,52,20,16,-77,-23,-67,-117,58,74,44,24,-26,-59,-79,-105}, 34) : com.pp.gossiphub.Guard.d(new byte[]{118,31,85,-43,-58,-90,-98,48,127,34,12,-11,-117,-71,-99,103,87,54,0,-32}, 55)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{95,72,40,20,-73,-1,-79,-123,115,21,27,61,-78,83,80,77,46,121,45,27,-86,-53,-67,-123,100,73,33,67,-10,-50,-32,-84,-118,114,76}, 30)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-87,-113,117,20,28,5,-1,-61,-79,-45,93,127,112,-115,14,15,-20,-65,107,89,104,5,-13,-57,-90,-113,103,1,52,48,94,-18,-56,-76,-118}, 189)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{3,20,-12,-16,-109,-119,-99,107,26,22,54,-73,84,85,86,51,102,48,0,-81,-52,-72,-114,105,70,44,72,-13,-55,-27,-105,119,77,49}, 66) : com.pp.gossiphub.Guard.d(new byte[]{30,55,-67,-13,-107,-38,-5,-72,-11,86,-63,-43,-93,-46,115,69,45,12,-31,-55,-21,-98,102,8,52,18,-22,-44}, 95)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{124,62,8,-23,-49,-16,-55,91,70,32,0}, 47);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{5,5,-15,-42,-74,-53,48,123,59,31,-18,-60}, 86);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-40,-38,-84,-115,99,28,101,34,-30,-47,-75}, 139);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-45,-38,-22,-126,-81,75,127,28,60,-21}, 128) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{83,-70}, 115) + ms + com.pp.gossiphub.Guard.d(new byte[]{2,-3,-124}, 111));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-34,-21,-119,-77,79,123,9,4}, 159) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{121,34,2,-6,-103,-107,-101,99,85,111,33,-61}, 56)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-96,-128,124,31,23,25,-3,-53}, 182)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-64,-96,-100,63,117,34,6,-8,-56,-20,-92,68}, 150)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-61,-44,-76,-80,-45,89,78,50,12,-4}, 130)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{49,-6,-38,-94,-63,95,75,57,72,-56,-24}, 112)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{106,63,29,-25,-118,-110,-124,116}, 43)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-6,-109,-39,87,121}, 187)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{111,4,76,-54,-33,-67,-121,39,118,41,5,-6}, 46)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-121,-71,69,97,3,14,-95,-52,-1,-110,61,80,123}, 215));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{96,0,62,-40,-4,-73}, 48) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{18,25,17,-3,-44,-78,-100,58,85,49,1,-13,-107,-77,-110,127,84,112,11,-17,-39,-83,-59,36,7}, 65));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{57,-62,-30,-102,-85,85,123,31,52}, 120));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-102,123,78,54,13,-27,-47,-96,-114,114}, 171).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-90,-117,108,67,49,12,-22,-42}, 170).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{86,60,18,-3,-62,-77,-99,123,68,63,14,-8}, 53).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{37,23,-3,-45,-74,-114,109,118,80,56,14}, 70).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{42,16,-10,-35,-73,-104}, 90).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{124,69,55,18,-5,-35,-74,-98,103,65}, 24).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{23,30,-24,-40,-76,-108,118,93}, 96).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{56,8,-8,-62,-82,-105,124,89}, 91).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-114}, 159);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{109,75,-86,-119,-24}, 92);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{94,-65}, 103);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-66,-98}, 140);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-64,-53,-65,-109,47,111,33,0}, 147)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{89,70,-89}, 96);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{90,-66,-99,-4,-37}, 111);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-125,-32,-63}, 186);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{96,68}, 82);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-27,-84,-102,112,18,16,28,-29}, 182)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{13,38,-60,-29}, 74));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{20,117,82}, 45);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-22,-55,40,7}, 156);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-102,-2,-35,60}, 175);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{43,13}, 25);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{48,-5,-49,-93,-1,-65,113,80}, 99)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-23,-126,-96,79}, 174));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-18,-49}, 215);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86,-119}, 61);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{15,105,75}, 61);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{45,11}, 31);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-50,-59,-75,-103,57,121,59,26}, 157)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-126,-85,79,102}, 197));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-85,-120}, 146);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{71,-95,-128,-1,-34}, 114);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74,-107,-12}, 103);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-90,-122}, 148);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-62,-55,-95,-115,45,109,39,6}, 145)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{12,109}, 53);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{26,126,93,-68,-101}, 47);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74,-107,-12}, 103);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{108,72}, 94);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-128,-117,127,83,111,47,-31,-64}, 211)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{37,-50,-20,-5}, 98));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{38,7}, 31);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{43,13,108,75,-86}, 30);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-27,-61,34,1}, 212);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-16,-44}, 194);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-104,-109,103,75,103,39,-23,-56}, 203)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{18,112,111}, 33);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-1,-34,61}, 145);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{97,68,-93}, 85);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{4,96}, 54);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{26,122,89,-72,-105}, 43);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{113,56,14,28,-66,-4,-80,-105}, 34)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{94,-70,-103}, 107);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{13,107,74,-87,-120,-25}, 60);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{117,111,78,-83}, 64);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{123,93}, 73);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-27,-84,-102,112,18,16,28,-29}, 182)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-93,-126,110,73,61,1,-23,-63,-27,-112,108,2}, 143) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{14,17,112}, 32));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{111,7,55,-59,-45}, 35).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,98}, 51), com.pp.gossiphub.Guard.d(new byte[]{-15,-41}, 195), com.pp.gossiphub.Guard.d(new byte[]{30,122}, 43), com.pp.gossiphub.Guard.d(new byte[]{-87,-120}, 158), com.pp.gossiphub.Guard.d(new byte[]{119,93}, 78), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-72,-99}, 137), com.pp.gossiphub.Guard.d(new byte[]{4,99}, 55), com.pp.gossiphub.Guard.d(new byte[]{-85,-119}, 157), com.pp.gossiphub.Guard.d(new byte[]{98,66,-95}, 83), com.pp.gossiphub.Guard.d(new byte[]{-91,-127,-25}, 148), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-109,-68,94,117}, 212).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{96,68,-96,-97,-2}, 82), com.pp.gossiphub.Guard.d(new byte[]{10,106,73,-88,-121,-26}, 59), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56,39,6,101}, 186), com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-35,60,27,122,89}, 175) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-14,-46}, 195), com.pp.gossiphub.Guard.d(new byte[]{-2,-34}, 204), com.pp.gossiphub.Guard.d(new byte[]{-95,-125}, 148), com.pp.gossiphub.Guard.d(new byte[]{1,110}, 56), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-46}, 164), com.pp.gossiphub.Guard.d(new byte[]{-66,-97,-4}, 135) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{122,19,55,-34}, 61).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,71,-90,-123}, 88), com.pp.gossiphub.Guard.d(new byte[]{72,-84,-117,-22}, 125), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-54,41,8}, 188), com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116,-21,-54,41}, 126), com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62,29,124,91}, 208), com.pp.gossiphub.Guard.d(new byte[]{15,108,77,-86,-117,-24}, 54) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{57,-43,-1,-117,-65,78}, 124).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,-80,-81}, 97), com.pp.gossiphub.Guard.d(new byte[]{21,115,85}, 39), com.pp.gossiphub.Guard.d(new byte[]{31,121,88}, 42), com.pp.gossiphub.Guard.d(new byte[]{-20,-51,42}, 213), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52,19}, 198), com.pp.gossiphub.Guard.d(new byte[]{99,64,-95,-114}, 90) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,3,98}, 20), com.pp.gossiphub.Guard.d(new byte[]{84,-80,-81}, 97), com.pp.gossiphub.Guard.d(new byte[]{125,91,-70,-103}, 76), com.pp.gossiphub.Guard.d(new byte[]{77,-89,-122,-27}, 120), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-52,43,10}, 190), com.pp.gossiphub.Guard.d(new byte[]{118,87,-76,-107,-14}, 79) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,70,-91,-124}, 87), com.pp.gossiphub.Guard.d(new byte[]{-108,-16,-44,51,18}, 166), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-115,-20,-53,42}, 127), com.pp.gossiphub.Guard.d(new byte[]{110,74,-87,-120,-25,-58}, 91), com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96,-97,-2,-35}, 51), com.pp.gossiphub.Guard.d(new byte[]{101,66,-93,-128,-31,-50,47}, 92) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{40,-62,-18,-104,-82,81}, 109).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,111}, 64), com.pp.gossiphub.Guard.d(new byte[]{5,99,66}, 52), com.pp.gossiphub.Guard.d(new byte[]{23,113,83}, 37), com.pp.gossiphub.Guard.d(new byte[]{-83,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{-22,-53,40}, 211), com.pp.gossiphub.Guard.d(new byte[]{45,10,107,72}, 20) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-112,-16,-17}, 161), com.pp.gossiphub.Guard.d(new byte[]{83,-75,-108}, 102), com.pp.gossiphub.Guard.d(new byte[]{-80,-112,-113,-18}, 129), com.pp.gossiphub.Guard.d(new byte[]{-65,-103,-8,-41}, 138), com.pp.gossiphub.Guard.d(new byte[]{-100,-8,-36,59,26}, 174), com.pp.gossiphub.Guard.d(new byte[]{72,-88,-121,-26,-59,36}, 121) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96}, 51), com.pp.gossiphub.Guard.d(new byte[]{35,5,100,67}, 22), com.pp.gossiphub.Guard.d(new byte[]{-78,-86,-114,-19,-52}, 128), com.pp.gossiphub.Guard.d(new byte[]{37,3,98,65,-96,-97}, 20), com.pp.gossiphub.Guard.d(new byte[]{-123,-1,-34,61,28,123}, 176), com.pp.gossiphub.Guard.d(new byte[]{106,75,-88,-119,-10,-41}, 83) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{26,127}, 43), com.pp.gossiphub.Guard.d(new byte[]{67,-91}, 118), com.pp.gossiphub.Guard.d(new byte[]{88,-71}, 97), com.pp.gossiphub.Guard.d(new byte[]{-93,-123,-1}, 145), com.pp.gossiphub.Guard.d(new byte[]{44,13,106}, 21) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-95,-121}, 147), com.pp.gossiphub.Guard.d(new byte[]{91,-71,-104}, 106), com.pp.gossiphub.Guard.d(new byte[]{-95,-121,-31}, 147), com.pp.gossiphub.Guard.d(new byte[]{86,-78,-111}, 99), com.pp.gossiphub.Guard.d(new byte[]{110,78,-83,-116}, 95), com.pp.gossiphub.Guard.d(new byte[]{42,11,104,73}, 19) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66}, 157).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{46,10,105,72}, 27), com.pp.gossiphub.Guard.d(new byte[]{116,80,-76,-109,-14}, 70), com.pp.gossiphub.Guard.d(new byte[]{107,73,-88,-121,-26,-59}, 90), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121,-26,-59,36}, 121), com.pp.gossiphub.Guard.d(new byte[]{122,91,-72,-103,-122,-25}, 67) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-23,-123,-81,91,111,30}, 172).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{31,125}, 46), com.pp.gossiphub.Guard.d(new byte[]{17,119}, 35), com.pp.gossiphub.Guard.d(new byte[]{123,93}, 78), com.pp.gossiphub.Guard.d(new byte[]{-67,-102}, 132), com.pp.gossiphub.Guard.d(new byte[]{18,10,110}, 32), com.pp.gossiphub.Guard.d(new byte[]{-78,-109,-16}, 139) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{92,-68,-101}, 109), com.pp.gossiphub.Guard.d(new byte[]{74,-82,-115}, 127), com.pp.gossiphub.Guard.d(new byte[]{19,113,80,79}, 34), com.pp.gossiphub.Guard.d(new byte[]{124,88,-73,-106}, 73), com.pp.gossiphub.Guard.d(new byte[]{12,104,76,-85,-118}, 62), com.pp.gossiphub.Guard.d(new byte[]{-66,-98,-3,-36,59,26}, 143) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{38,-49,-45,-6}, 97).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,95,-66,-99}, 80), com.pp.gossiphub.Guard.d(new byte[]{-29,-59,36,3}, 214), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-101,-6,-39}, 109), com.pp.gossiphub.Guard.d(new byte[]{-76,-108,-13,-46,49,16}, 133), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-57,38,5,100}, 185), com.pp.gossiphub.Guard.d(new byte[]{-23,-42,55,20,117,82}, 208) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{40,-62,-18,-104,-82,81}, 109).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-81,-115}, 158), com.pp.gossiphub.Guard.d(new byte[]{-7,-33}, 203), com.pp.gossiphub.Guard.d(new byte[]{82,-74}, 103), com.pp.gossiphub.Guard.d(new byte[]{79,-84}, 118), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-116}, 126), com.pp.gossiphub.Guard.d(new byte[]{-100,-3,-38}, 165) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-35}, 175), com.pp.gossiphub.Guard.d(new byte[]{-73,-111,-16}, 130), com.pp.gossiphub.Guard.d(new byte[]{-27,-61,34,1}, 212), com.pp.gossiphub.Guard.d(new byte[]{1,99,66,-95}, 52), com.pp.gossiphub.Guard.d(new byte[]{88,-68,-104,-9,-42}, 106), com.pp.gossiphub.Guard.d(new byte[]{23,117,84,-77,-110,-15}, 38) };
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{12,37,-59,-20}, 75).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-88,-120,-25,-58}, 153), com.pp.gossiphub.Guard.d(new byte[]{-8,-36,59,26}, 205), com.pp.gossiphub.Guard.d(new byte[]{96,68,-96,-97,-2}, 82), com.pp.gossiphub.Guard.d(new byte[]{43,9,104,71,-90,-123}, 26), com.pp.gossiphub.Guard.d(new byte[]{80,-76,-109,-14,-47,48}, 101), com.pp.gossiphub.Guard.d(new byte[]{-81,-116,-19,-54,43,8}, 150) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-127,-1}, 176), com.pp.gossiphub.Guard.d(new byte[]{67,-91}, 113), com.pp.gossiphub.Guard.d(new byte[]{-15,-45}, 196), com.pp.gossiphub.Guard.d(new byte[]{89,70}, 96), com.pp.gossiphub.Guard.d(new byte[]{27,125,87}, 41), com.pp.gossiphub.Guard.d(new byte[]{39,4,101}, 30) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62}, 180), com.pp.gossiphub.Guard.d(new byte[]{-32,-60,35}, 213), com.pp.gossiphub.Guard.d(new byte[]{3,97,64,-65}, 50), com.pp.gossiphub.Guard.d(new byte[]{0,100,67,-94}, 53), com.pp.gossiphub.Guard.d(new byte[]{112,84,-80,-81,-114}, 66), com.pp.gossiphub.Guard.d(new byte[]{27,121,88,-73,-106,-11}, 42) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-125,-86,92,123,9}, 208).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33}, 177), com.pp.gossiphub.Guard.d(new byte[]{-108,-12,-45,50}, 165), com.pp.gossiphub.Guard.d(new byte[]{-74,-110,-15,-48}, 131), com.pp.gossiphub.Guard.d(new byte[]{32,0,127,94,-67}, 17), com.pp.gossiphub.Guard.d(new byte[]{124,88,-73,-106,-11}, 73), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37,4,99,66}, 215) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-107,-66,92,107}, 210).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-115,-21,-54,41}, 188), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33,62}, 177), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-46,49,16}, 164), com.pp.gossiphub.Guard.d(new byte[]{109,75,-86,-119,-24,-57}, 92), com.pp.gossiphub.Guard.d(new byte[]{-15,-45,50,17,112,111}, 196), com.pp.gossiphub.Guard.d(new byte[]{-5,-39,56,23,118,85,-76}, 202) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-52,-17,-124}, 139).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{35,6,101}, 23), com.pp.gossiphub.Guard.d(new byte[]{-109,-15,-48,-49}, 162), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33,0}, 180), com.pp.gossiphub.Guard.d(new byte[]{-31,-33,62,29,124,91}, 208), com.pp.gossiphub.Guard.d(new byte[]{102,66,-95,-128,-1,-34}, 83), com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41,54,21,116}, 138) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{13,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{120,90,-71}, 75), com.pp.gossiphub.Guard.d(new byte[]{93,-73,-106}, 104), com.pp.gossiphub.Guard.d(new byte[]{4,101,66}, 61), com.pp.gossiphub.Guard.d(new byte[]{74,-82,-115,-20}, 127), com.pp.gossiphub.Guard.d(new byte[]{-116,-20,-53,42,9}, 189) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106}, 117).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-14,-101}, 152).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{109,5,9,59,-47}, 33).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-122,-80,87,101}, 164).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-45,-4,-98,-75}, 148).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-118,-93}, 176).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-121,-75,67}, 147).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{125,8,62,-35,-17}, 46).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-17,-121,-73,69,83}, 163).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-112,-94,86,126,113,88,-62,-17,-107,-52}, 182) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{2,24,-7,-37,-80,-103,49,124,57,64}, 87)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{112,25,57,-48}, 55).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{39,-52,-21,-113,-77}, 100));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,69,123,57,-10,-47,-71,-123}, 192)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{5,57,-42,-1,-106,-90,66,16,96,78,-52,-31,-122,-91}, 87));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-17,-67,-100,103,83,105,58,-24,-59,-82,-127,119,81}, 174)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{85,126,28,43}, 18).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{86,123,26,60,-62,-112,-32,-50,78,109,24,34}, 21));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-46,-62,-95,-100,118,14,14,3,-30,-60,-70}, 147)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{96,10,38,-48,-26,-103}, 37).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-12,-123,-109,-34,81,121,13,63,-43}, 130));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{82,66,33,28,-10,-114,-117,-103,110,70}, 19)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{8,38,-57,-12,-110,-59,43,3,17,34,-49,-51,-5}, 74));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{47,-3,-36,-89,-109,41,106,40,9,-10,-48}, 110)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-30,-124,-84,90,7,5,42,-51,-19,-111}, 140));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-72,-117,127,5,7,12,-21,-49,-77}, 138)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{41,-59,-17,-101,-81,94}, 108).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{75,117,14,61,-59,-106,-122,-95,65,117,20}, 27));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-115,-101,122,69,49,71,-43,-48,-74,-124,103}, 204)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-12,-100,-76,87,109,97,39,58,-45,-18}, 135));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-62,-46,-79,-116,-122,62,122,57,22,-23}, 131)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-69,90,124,2}, 213));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-47,-33,-66,-127,117,11,9,6,-31,-55,-75}, 144)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{87,127,21,61,-55,-12}, 18).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-67,93,97,113,95,-81,-30,-124,-70,78,121}, 213));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-30,-78,-111,108,102,30,17,21,-19,-33,-86}, 163)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-72,89,102,0,54,-64,-30}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{17,31,-2,-63,-75,-53,72,70,39,20,-14,-64,-74,-112}, 80)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{95,116,19,55,-53}, 28));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-76,-113,123,1,3,48,23,-13,-49}, 134)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-69,81,97,21,40}, 214).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-27,-127,-75,94,123,31,49}, 182));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{27,9,-24,-37,-81,-43,71,71,51,28,-7,-63,-81}, 90)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{29,60,-43,-28}, 90));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,92,95,52,11}, 97)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{23,32,-62,-23}, 80).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97,-38,54,24,20,57,-36,-6,-128}, 126));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-124,-108,115,78,56,64,60,-15,-44,-78,-120}, 197)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{59,-45,-7,-119,-67,64}, 126).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{94,116,28,42,-48,-17}, 27));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-92,-125,126,72,112,42,-32,-56,-66,-116,115}, 181)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,-84,69,116}, 202));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-108,-124,99,94,40,80,-56,-53,-96,-97}, 213)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97}, 126).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{111,4,35,-57,-5}, 44));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-108,-124,99,94,40,80,-52,-63,-92,-126,120}, 213)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{114,31,60,-33,-113,-31,-51,73,101,15,59,-49,-2}, 51));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-120,48,110,35,0,-29}, 117)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{21,52,-35,-4}, 82));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,70,48,72,-64,-61,-88,-105}, 205)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-49,-42,-16,-114}, 97));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-55,-67,-61,65,78,41,49,13}, 72)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-35,-24,-98,-67,79}, 142).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{114,5,13,40,-40,-100,-3,-38,91,119,22,36,-47,-108,-112,-67,88,126,111,44,-62,-29,-104,-66}, 33));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{37,-13,-46,-83,-103,-33,77,88,46,13,-1}, 100)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{63,-46,-5}, 120).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{126,29,58,-59,-107,-4,-96,83,119,21,79,-78,-112,-8,-37,58,0}, 57));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{50,-30,-63,-68,-106,46,106,41,6,-7}, 115)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-79,65,117,8,80,-89,-3,-116,-86,78,10,117,85,-76,-106,-11,-51}, 182));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{62,-18,-51,-80,-126,58,124,54,18,-28,-46,-83}, 127)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{104,6,52,-60,-20}, 36).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{108,59,15,-3}, 59) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-118,109,76}, 173) : com.pp.gossiphub.Guard.d(new byte[]{-3,-75,-103,107,65}, 177));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-102,-79}, 152).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-41,-36,-69,-97,99}, 148) : com.pp.gossiphub.Guard.d(new byte[]{17,13,-30,-53,-38,-86,-114}, 67);
            color = com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{58,-45,-9,-98}, 125).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{57,-10,-47,-71,-123}, 122); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{50,-40,-16,-122,-76,75}, 119).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-19,-65,-116,100}, 171); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-123,-119,106,87,55}, 199); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{107,4,38,-51}, 44).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58}, 57); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{7,47,-59,-51,-7,-124}, 66).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{77,72,46,28,-1}, 30); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-8,-69,-112,111}, 191); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{0,13,-24,-50,-52}, 67); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-114,-92,76,122,0,63}, 203).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{112,86,48,14,-68,-108,-6,-75,113,65,51,6}, 32); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{121,53,22,-21,-61,-77,-121,103}, 59); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-58,-53,-86,-116,114}, 133); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{20,62,-54,-4,-118,-75}, 81).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-122,107,76,42,2}, 169); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{112,51,24,-25}, 55); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59}, 204); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{82,120,16,38,-44,-21}, 23).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{120,50,30,-24,-34,-95}, 61); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-23,-88,-127,120}, 174); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{104,37,0,-26,-44}, 43); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{75,114,4,35,-47}, 24).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{58,-19,-43,-80,-128,36,96,45,8,-18}, 105); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-2,-105}, 156).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{90,89,54,9}, 29); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{10,0,-24,-34,-84,-109}, 79); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{46,-57,-21,-126}, 105).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{99,80,55,19,-17}, 32); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{36,-57,-20}, 99).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-105,-118,99,94}, 208); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-79,-127,117,72}, 150); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50), com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-90,-128,126}, 145) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-89,76}, 195), com.pp.gossiphub.Guard.d(new byte[]{-107,-119,102,79,38,22,-14}, 199) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-89,87,101,115}, 195), com.pp.gossiphub.Guard.d(new byte[]{120,62,8,-17,-62}, 43) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58), com.pp.gossiphub.Guard.d(new byte[]{-6,-73,-98,120,70}, 185) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-124,-78,-72,71}, 131), com.pp.gossiphub.Guard.d(new byte[]{-47,-61,-80,-104}, 151) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-79,94}, 213), com.pp.gossiphub.Guard.d(new byte[]{-119,-123,102,91,51}, 203) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{118,28,46,-46,-6}, 58), com.pp.gossiphub.Guard.d(new byte[]{0,14,-4,-52,-92}, 76) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133), com.pp.gossiphub.Guard.d(new byte[]{82,95,38,0,-2}, 17) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,10,38,-48,-26,-103}, 37), com.pp.gossiphub.Guard.d(new byte[]{54,-15,-47,-91,-124}, 101) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-125,-90,79}, 196), com.pp.gossiphub.Guard.d(new byte[]{118,53,2,-3}, 49) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,51,-61,-15,-97}, 87), com.pp.gossiphub.Guard.d(new byte[]{-123,-115,113,67,41}, 201) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{110,7,43,-62}, 41), com.pp.gossiphub.Guard.d(new byte[]{107,40,15,-21,-41}, 40) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{14,36,-52,-6,-128,-65}, 75), com.pp.gossiphub.Guard.d(new byte[]{32,-26,-64,-66,-52,36,10,5,1,-15,-61,-74}, 112) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160), com.pp.gossiphub.Guard.d(new byte[]{-110,-128,97,94,56,14,-8,-38}, 208) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-119,-95,85,103,13}, 197), com.pp.gossiphub.Guard.d(new byte[]{-33,-33,-85,-114,109}, 140) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-31,-118,-88,71}, 166), com.pp.gossiphub.Guard.d(new byte[]{-59,-54,-83,-115,113}, 134) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-112,-70,86,96,22,41}, 213), com.pp.gossiphub.Guard.d(new byte[]{50,-12,-2,-45,-76,-110,122}, 97) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-9,-118,-93}, 176), com.pp.gossiphub.Guard.d(new byte[]{14,13,-22,-43}, 73) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-108,-90,74,98}, 178), com.pp.gossiphub.Guard.d(new byte[]{-45,-21,-33,-70,-103}, 128) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151), com.pp.gossiphub.Guard.d(new byte[]{-13,-96,-121,99,95}, 176) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26), com.pp.gossiphub.Guard.d(new byte[]{-49,-57,-83,-107,97,92}, 138) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,33,-50}, 69), com.pp.gossiphub.Guard.d(new byte[]{-1,-78,-101,102}, 184) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{63,-41,-25,-107,-93}, 115), com.pp.gossiphub.Guard.d(new byte[]{55,30,-24,-40}, 96) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81), com.pp.gossiphub.Guard.d(new byte[]{-39,-42,-79,-103,101}, 154) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19), com.pp.gossiphub.Guard.d(new byte[]{-48,-35,-94,-127,45,3,107,47,-25,-51,-75,-127,124}, 145) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-126}, 145), com.pp.gossiphub.Guard.d(new byte[]{97,32,9,-16}, 38) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72}, 120), com.pp.gossiphub.Guard.d(new byte[]{-104,-98,104,79,34}, 203) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-103,-87,93,96}, 158), com.pp.gossiphub.Guard.d(new byte[]{5,49,27,-17,-37,-94}, 64) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191), com.pp.gossiphub.Guard.d(new byte[]{40,-27,-64,-90,-108}, 107) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-98,-87,89,124,12}, 205), com.pp.gossiphub.Guard.d(new byte[]{43,-14,-60,-93,-111,51,113,62,25,-31}, 120) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182), com.pp.gossiphub.Guard.d(new byte[]{58,-7,-42,-87}, 125) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-19,-123,-119,-69,81}, 161), com.pp.gossiphub.Guard.d(new byte[]{-23,-95,-107,103,77}, 165) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{84,125,29,52}, 19), com.pp.gossiphub.Guard.d(new byte[]{57,-10,-47,-71,-123}, 122) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,16,56,-50,-4,-125}, 63), com.pp.gossiphub.Guard.d(new byte[]{-56,-62,-82,-104,110,81}, 141) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-51,-20,-123}, 138), com.pp.gossiphub.Guard.d(new byte[]{126,61,26,-27}, 57) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,33,-43,-25,-115}, 69), com.pp.gossiphub.Guard.d(new byte[]{-26,-84,-98,98,74}, 170) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-27,-80,-104,118,81,37,21,-21}, 182));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-57,-90,-86,120,91,34,46,-4,-58,-83}, 183), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-22,-52,-78,-105,121,64,59,45,-7,-39,-85,-117,82,78,62,8,-21,-60,-94}, 153), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{84,82,62,29,-3,-39,-9,-43,-12,-107,-35,-111,54,40,-18,13,-86,-103,-86,-50,3,71,96,114,-28,-124,-55,-127,38,47,-98,61,90,-121,-38,-1,-58,119,17,74,20,-75,-91,-79,-42,49,78,106,115,43,-54,-18,-62,-86,70,98,79,35,-62,-25,-52,-97,56,3,60,93,-86,25,-72,-47,9,85,115,126,-14,-105,-1,-113,40,19,44,77,-96,9,-88,-63,19,69,98,83,-30,-121,-14,-65,-39,26,-100,59,92,-78,-40,-15,-55,117,18,99,18,-74,-73,111,-114,43,42,43,76,-79,-56,-31,-54,101,3,68}, 28)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{42,9,-57,-37,-66,-123,75,95,59,18}, 90), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-49,-87,-127,98,68,22,28,-30,-54,-96,-125,113,67,44}, 174), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{126,84,46}, 28))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-21,-42,-75,-112,-116,36,18,115,15,-76,-44,-67,-40}, 131))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{68,63,30,-7,-37,-3,-55,42,80,109,15,-28,-113}, 44).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{23,52,-7,-43,-80,-103,124,95,33,11,-12,-103,-1}, 87);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-88,-85,-118,109,79,97,85,-74,-52,-7,-101,112,27}, 192) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-19,-47,-87,-99,111,83,54,22}, 159), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{58,8,-14,-60,-80,-118,109,79,25}, 72), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{93,46,13,-25,-49,-111}, 46), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{53,6,-27,-49,-89,-72}, 70), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{52,10,-16,-62,-74,-120,111,113,103}, 70), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{47,24,-5,-43,-67,-81}, 92), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-120,100,66,31}, 171), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{11,13,28,-31,-61,-93}, 43)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-121,-118,124,82,112,46,-30,-63}, 212),
                com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-122,105,67,38,16,-16,-126,-75,-113,-33}, 170) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{22,57,29,-27,-41,-15,-94,78,99,109,74,-85,-51,-88,-123,98,6,54,5,-11,-57,-78,-64,-98,107,73,51,22,-5,-51,-79,-108,119,89,56,10,-78,83,80,123,46,87,41,25,-27,-119,-91,-122,104,80,37,15,-94,-46,-93,-66,-112,61,82,62,31,-3,-35,-77,-40}, 54));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-60,-55,-84,-118,112,2,103,64,45,-15,-34,-73,-98,110,74}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{-45,-53,-94,-117,-33,93,82,53,21,-23,-103,-73,-123,54,103,59,16,-7,-44,-92,-100,46,75,62,4,-25,-119,-68,-113,99,5,32,17,-19,-47,-92,-80,-119,115,16,123,31,-9,-52,-78,-124,53,85,61,11,-79,-58,-82,-126,120,73,107,11,-25,-52,-25,-110,100,84,99,35,-15,-48,-45,-89,-35,115,73,122,53,-9,-44,-67,-43,66,82,62,4,-11,-127}, 131));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-3,-71,-115,108,79,105,42,-2,-42,-92,-105,112,2,105,45,30,-26,-99,-112,-115,52,25,106,66,-90,-100}, 174),
                    com.pp.gossiphub.Guard.d(new byte[]{14,25,-9,-33,-70,-116,55,101,33,21,-12,-41,-15,-106,125,65,32,76,-1,-62,-84,-56,99,84,42,20,-25,-51,-74,-114,-45,62,88,50,15,-1,-53,-8,-125,119,71,51,22,-26,-111,-93,-101,111,74,41,75,-94,-104,-27,-43,51,21,109,67,-29,-49,-92,-1,-118,124,76,123,47,-9,-44,-72,-107,126,20,31,4,-65}, 93));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-31,-54,-86,-110,49,125,51,11,-3,-105,-16,-43,71,67,55,20,-12}, 160),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-84,-100,43,107,60,28,-24,-117,-125,-115,113,71,97,20,16,-66,-50,-88,-102,104,77,120,5,-9,-59,-67,-105,50,80,37,27,-31,-115,-86,-126,120,76,102,71,-46,-60,-76,-61,81,81,37,58,26,-67,-56,-76,-38,106,79,62,2,-10,-36,-13,-95,112,86,42,78,-91,-101,-7,-38,100,91,110,70,-86,-124,-123,-125,114,84,31,118,73,-82,-117,-73,-118,49,23,121,85,-64,-58,-96,-109,127,15,102,92,-76,-101,-89,-102,33,9}, 174));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-117,111,83,19,126,59,-23,-34,-74,-39,62,23,20,26,-5,-64,-90}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{49,-7,-33,-96,-99,104,12,8,5,-32,-58,-76,-54,37,98,54,7,-19,-128,-48,-84,-35,94,84,53,10,-20,-105,-80,-121,123,94,114,5,-8,-54,-18,-119,126,68,58,13,-25,-48,-88,-59,101,77,38,65,-12,-2,-50,-3,-67,107,74,53,1,-73,-39,-89,-44,95,93,50,27,-81,-8,-84,-128,126,79,105,14,-24,-44,-27,-115,109,68,40,14,22,-22,-40,-4,-109,117,85,60,89}, 114));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-85,-103,119,26,27,1,-25,-41,-90,-121,51,26,28,17,-9,-114,-127,-102,37,10,120,88,-73,-113}, 159),
                    com.pp.gossiphub.Guard.d(new byte[]{-122,-111,127,87,50,4,-81,-30,-88,-102,110,70,101,72,-30,-56,-79,-127,113,2,53,1,13,-7,-40,-88,-37,118,92,46,18,-6,-107,-4,-62,63,0,96,95,-89,-115,-83,-123,110,9,60,6,-10,-123,-111,-115,110,78,35,52,94,-47,-54,-11,-38,80,86,33,23,-7,-35,-73,-46,125,85,57,11,-31,-33,-21,-120,108,81,40,8,-31,-124,-14,-46,49,0,94,44,24,-68,-39,-74,-106,123,92,51,17,-70}, 213));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-121,-112,112,76,111,37,-14,-10,-56,-72,-36,61,26,27,23,-8,-59,-95,-44,82,94,61}, 198),
                    com.pp.gossiphub.Guard.d(new byte[]{-35,-44,-93,-59,70,76,45,18,-12,-65,-1,-79,-112,59,85,55,88,-37,-45,-93,-111,127,18,60,31,-21,-53,-19,-104,100,10,59,13,-31,-49,-87,-120,35,67,45,12,95,-19,-55,-67,-113,105,25,57,3,-74,-38,-70,-112,119,29,112,0,-4,-115,-72,-124,109,78,36,2,-90,-28,-79,-105,109,12,4,45,23,-21,-39,-5,-47,57,107,39,19,-16,-48,-3}, 136));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-115,-126,101,69,57,69,-88,-12,-77,-105,99,70,98,71,-96,-40,-37,-80,-113}, 206),
                    com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-83,-122,44,77,56,6,-27,-121,-78,-115,97,3,38,19,-17,-17,-38,-78,-117,117,22,121,29,-7,-62,-80,-122,51,83,63,9,-81,-49,-96,-125,126,68,61,72,-24,-44,-27,-108,113,71,50,5,11,-78,-99,-67,-107,126,25,44,22,-26,-107,-107,-125,98,93,41,79,-31,-33,-20,-89,101,74,35,71,-48,-60,-88,-106,103,15}, 144));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{108,90,40,24,-16,-101,-104,-128,104,86,37,6,-76,-101,-97,-112,104,15,2,27,-94,-117,-8,-39,56,14}, 32),
                    com.pp.gossiphub.Guard.d(new byte[]{79,94,54,28,-5,-61,-10,-71,113,69,55,29,-68,-113,-85,-125,120,78,56,73,-28,-62,-80,-128,104,3,106,80,-83,-83,-114,-19,-43,59,91,55,28,-73,-62,-76,-124,51,103,63,28,-32,-51,-90,-52,71,92,103,72,-46,-56,-74,-111,115,82,46,18,11,-5,-39,-4,-109,115,94,48,87,-6,-48,-94,-106,126,66,112,14,-4,-56,-20,-119,102,70,43,12,-29,-63,-28,-112,99,71,37,51,7,-77}, 28));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{42,-1,-35,-89,-54,82,68,52,67,-92,-127,-109,-81,-101,120,88}, 107),
                    com.pp.gossiphub.Guard.d(new byte[]{-33,-53,-71,-56,70,83,49,11,-82,-10,-96,-112,-33,106,82,124,26,-17,-51,-73,-102,119,65,49,83,-26,-48,-96,-100,46,76,34,15,-86,-38,-65,-114,114,70,44,67,-47,-64,-90,-70,-34,50,28,29,27,-22,-52,-9,-39,53,96,38,0,-13,-33,-17,-99,125,73,46,14,-87,-55,-87,-97,113,77,46,7,-81}, 139));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-60,-55,-84,-118,112,14,97,48,22,-16,-50,-4,-35,58,123,55,24,-27,-63,-79,-127,97}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{-40,-50,-91,-114,36,96,45,8,-18,-20,-110,-3,-84,114,84,42,88,-72,-106,-103,-99,101,87,34,80,-32,-36,-19,-82,100,69,58,28,-30,-44,-74,-60,101,80,46,13,95,-6,-49,-77,-117,126,86,47,25,-74,-109,-12,-121,115,65,112,46,-2,-35,-96,-110,42,70,58,71,-54,-54,-89,-120,34,119,33,51,11,-8,-110}, 136));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{64,70,48,23,-22,-114,-113,-107,123,75,58,27,-89,-114,-120,-123,123,2,13,22,81,-66,-113,-23,-53,51}, 19),
                    com.pp.gossiphub.Guard.d(new byte[]{103,54,30,-12,-45,-69,-50,94,88,42,13,-20,-124,-25,-125,107,80,38,16,-95,-44,-34,-84,-102,121,79,122,10,-20,-42,-79,-112,52,27,99,92,-94,-102,-2,-60,44,74,36,13,-88,-45,-89,-107,36,118,44,13,-17,-4,-43,-3,-80,109,20}, 52));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{50,-25,-59,-65,-62,90,76,60,75,-84,-119,-101,-105,99,64,32}, 115),
                    com.pp.gossiphub.Guard.d(new byte[]{45,-7,-57,-10,-76,97,71,61,92,-60,-50,-66,-51,120,68,106,8,-3,-45,-87,-120,101,87,39,65,-12,-2,-50,-82,-36,122,84,61,88,-28,-63,-68,-128,112,90,113,35,-18,-56,-88,-52,36,10,15,9,-12,-46,-27,-53,35,118,52,18,29,-15,-99,-81,-117,127,92,60,87,-9,-37,-83,-121,123,92,53,65}, 121));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63,71,-86,-6,-68,-122,107,76,42,2,-94,-121,-32,-104,-101,112,79}, 208),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-28,-49,-96,-54,74,71,46,8,-10,-120,-29,-79,117,65,82,55,19,-3,-101,-75,-117,56,112,51,24,-25,-109,-76,-125,127,66,110,9,-2,-60,-70,-115,103,80,40,69,-94,-125,-74,-128,112,63,127,45,12,-9,-61,-7,-105,101,22,25,27,-16,-39,-15,-90,110,66,56,9,-91}, 110));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-93,-122,101,63,124,36,12,-6,-55,-86,-40,63,123,52,12,-77,-2,-89,-34,47,28,120,92,-94}, 132),
                    com.pp.gossiphub.Guard.d(new byte[]{124,43,1,-23,-56,-66,-55,91,83,39,2,-31,-113,-30,-124,110,107,91,47,92,-17,-37,-85,-97,114,66,117,7,-25,-45,-74,-107,47,6,124,65,-71,-97,-7,-63,39,71,43,0,-93,-42,-96,-112,-33,75,83,48,20,-7,-46,-8,-69,96,27}, 47));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,110,54,-32,-48,-97,-8,-35,79,75,63,28,-4}, 199),
                    com.pp.gossiphub.Guard.d(new byte[]{-29,-73,-123,52,114,39,5,-1,-126,-102,-116,124,11,62,6,-88,-58,-77,-111,107,78,35,21,-27,-65,-54,-68,-116,104,26,56,22,-13,-106,-90,-125,122,70,50,24,-81,-3,-84,-118,110,10,102,72,-63,-57,-74,-112,35,13,97,52,10,-20,-33,-77,-37,105,73,61,18,-14,-107,-75,-99,107,69,57,2,-21,-125}, 183));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{22,27,-6,-36,-94,-36,47,107,35,9,-7,-51,-80,-56,33,6,2,1,-18,-47}, 85),
                    com.pp.gossiphub.Guard.d(new byte[]{41,-15,-44,-67,-43,87,92,59,31,-29,-125,-18,-88,98,78,56,14,-15,-121,-87,-105,36,100,39,12,-13,-65,-40,-81,-109,118,26,61,10,-8,-58,-79,-101,100,92,113,86,-81,-38,-84,-100,43,107,57,24,-21,-33,-27,-117,113,2,13,15,28,-11,-99,-118,-102,118,76,61,89}, 121));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-64,-41,-93,-111,51,112,40,0,-18,-35,-66,-52,35,103,40,16,-89,-22,-77,-54,35,16,116,80,86}, 151),
                    com.pp.gossiphub.Guard.d(new byte[]{68,83,57,17,-16,-58,-15,-89,110,88,40,64,-85,-49,-89,-100,98,84,101,16,-30,-48,-90,-123,-117,62,74,61,13,-1,-103,-16,-58,59,7,97,67,-69,-111,-79,-127,106,13,56,10,-6,-119,-99,-119,106,74,39,8,-94,-19,-74,-15}, 23));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,70,80,32,79,-88,-115,-97,-101,111,76,44}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-87,-105,38,100,49,23,-19,-116,-108,-66,-114,61,72,52,90,-8,-51,-93,-103,120,85,39,23,-79,-60,-82,-98,126,12,42,4,-19,-120,-76,-111,108,80,32,10,-95,-13,-34,-72,-104,60,20,122,63,-7,-60,-94,-43,59,19,6,4,-30,-51,-95,-51,127,91,47,12,-20,-121,-89,-117,125,87,43,12,-27,-79}, 169));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-94,-124,122,4,103,39,-24,-55,-84,-62,39,0,120,59,16,-17}, 141),
                    com.pp.gossiphub.Guard.d(new byte[]{1,25,-20,-59,-19,-81,100,67,39,27,-85,-122,-124,-119,110,77,97,79,95,-37,-45,-71,-119,125,64,120,24,-28,-107,-109,-106,127,66,112,9,-4,-62,-95,-53,110,91,39,23,-30,-54,-77,-115,34,7,96,43,31,-19,-100,-102,-118,105,84,46,86,-6,-58,-13,-66,126,83,36,78,-37,-51,-89,-97,108,6}, 81));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{46,-24,-38,-67,-100,56,117,47,5,-11,-64,-95,-47,56,98,47,21,-84,-25,-68,-57,40,21,115,85,-83}, 125),
                    com.pp.gossiphub.Guard.d(new byte[]{15,30,-10,-36,-69,-125,54,102,32,18,-11,-44,-4,-49,107,67,56,14,-8,-119,-68,-122,116,66,33,23,-94,-46,-76,-66,-103,120,28,115,75,-76,-118,-30,-58,60,20,50,28,-11,-112,-69,-113,125,12,30,4,-27,-57,-92,-115,37,104,53,76}, 92));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{58,-17,-51,-73,-38,66,84,36,83,-76,-111,-125,-97,107,72,40}, 123),
                    com.pp.gossiphub.Guard.d(new byte[]{-19,-71,-121,54,116,33,7,-3,-100,-124,-114,126,13,56,4,-86,-56,-67,-109,105,72,37,23,-25,-127,-76,-66,-114,110,28,58,20,-3,-104,-92,-127,124,64,48,26,-79,-29,-82,-120,104,12,100,74,-49,-55,-76,-110,37,11,99,54,-12,-46,-35,-79,-35,111,75,63,28,-4,-105,-73,-101,109,71,59,28,-11,-127}, 185));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{103,47,5,13,-7,-60,-16,-37,89,86,49,25,-27,-107,-14,-45,85,84,61,28}, 34),
                    com.pp.gossiphub.Guard.d(new byte[]{117,38,6,-2,-99,-68,-105,99,79,56,74,-26,-58,-25,-124,106,69,49,6,-81,-128,-17,-73,-98,119,27,60,11,-9,-38,-10,-111,102,92,34,21,-1,-40,-96,-51,42,11,62,8,-8,-121,-121,-107,116,79,59,65,-17,-19,-98,-111,-109,120,81,121,46,-10,-38,-96,-111,61,18,121,49,-31,-38,-92,-63,73,75,39,72,-13,-49,-75,-34,35,101,36,13,12,-66,-127,-31,-37,46,9,104,91,-74,-16,-70,-106,96,86,41,79,-78,-112,-20,-40,58,25,97,73}, 52));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-111,-124,114,105,91,125,90,-69,-8,-74,-103,101,82,117,55,-4,-37,-65,-48,77,65,34,31,-1}, 194),
                    com.pp.gossiphub.Guard.d(new byte[]{-112,-121,109,69,92,42,93,-49,-34,-88,-113,125,23,21,26,-3,-35,-2,-47,117,65,58,8,-2,-117,-5,-39,56,23,118,69,-84,-52,-80,-63,97,113,71,125,31,-18,-55,-83,-105,122,22,54,27,-6,-36,-15,-122,110,66,56,9,-94,-118,-17,-56,115,71,53,68,-62,-46,-79,-116,-122,62,110,57,9,-20,-36,-10,-41,83,67,49,1,-21,-111,-77,-102,125,89,35,6,-17,-37,-24,-76,99,87,50,6,-94,-47,-95,-90,-115,61,83,46,14,-71,-63,-72,-125,103,20,39,19,-29,-41,-86,-102,45,79,36,3,-25,-37,-25,-64,37,70,44,3,-13,-60,-97,-67,-110,117,85,122,29,-22,-40,-90,-122,52,81,61,30,-29,-37,-18,-103,99,11,97,92,-72,-105,-25}, 195));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{45,-27,-23,-37,-79,-36,89,67,41,25,-28,-59,-11,-36,94,83,41,80,-61,-40,-29,-52,57,26,121,65}, 97),
                    com.pp.gossiphub.Guard.d(new byte[]{-45,-6,-46,-72,-97,111,26,21,29,-31,-45,-71,-44,122,92,113,20,-3,-63,-67,-120,100,93,39,68,-89,-61,-85,-112,102,80,97,20,30,-20,-38,-71,-113,58,85,61,1,-13,-39,-12,-37,35,28,98,95,-66,-124,-20,-118,100,77,104,19,-25,-43,-28,-74,108,77,47,60,21,-67,-16,-83,-44}, 128));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{107,0,72,-58,-45,-79,-117,35,114,45,1,6,-66,-101,-4,-88,106,92,61,19}, 42),
                    com.pp.gossiphub.Guard.d(new byte[]{26,12,-4,-117,-117,-96,40,102,51,17,-21,-125,-110,-115,97,102,30,117,8,-18,-56,-73,-117,55,113,39,17,-10,-36,-15,-121,103,75,35,76,-54,-29,-23,-89,73,15,101,16,-20,-126,-94,-110,-98,120,73,124,93,-70,-54,-67,-123,96,80,116,28,-32,-43,-75,-99,125,13,45,30,-2,-58,-91,-122,114,76,39,2,-18,-51,-71,-15,-34,78,76,62,31,-3,-104,-76,-113,118,88,54,1,-79,-29,-82,-120,104,12,99,93,-69,-104,-86,-107,44,4,108,66,-57,-63,-52,-86,-35,52,15,104,73,-11,-60,-1,-43,59,19,6,4,-30,-51,-95,-51,36,26,114,89,-27,-44,-17,-53}, 78));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{103,50,4,-12,-112,-115,-113,110,71,62,26,-87,-114,-25,-76,96,87,55,13,-13,-59}, 52),
                com.pp.gossiphub.Guard.d(new byte[]{64,71,54,82,-45,-47,-84,-123,120,92,107,57,-24,-34,-94,-58,106,74,99,22,-23,-59,-97,-65,-115,108,28,41,89,-1,-42,-69,-112,52,67,51,22,-11,-113,-84,-120,106,68,56,12,-88,-59,-81,-126,36,70,38,8,-12,-20,-98,-82,-109,59,67,54,13,-73,-43,-76,-102,51,64,52,3,-5,-63,-65,-119,43,67,39,72,-74,-122,-79,-123,115,2,32,14,6,-22,-44,-79,-98,52}, 21));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-4,-97,-76}, 187).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{119,31,47,-35,-5}, 59).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-126,-76,83,97}, 168).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{0,35,-56}, 71).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-1,-114,-72,95,109}, 172).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{112,30,44,-36,-12}, 60).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{94,116,6,42,-62}, 18).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{4,10,-21,-48,-74,-63,65,115,82}, 70)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{31,29,-14,-37,-17,-95,67}, 83)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{120,60,17,-6,-112,-103,-113,97,89,46}, 52)));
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
            com.pp.gossiphub.Guard.d(new byte[]{109,18,-7,-20,-54,-72,-111,52,88,48,22,-72,-59,-96}, 66), com.pp.gossiphub.Guard.d(new byte[]{118,11,-18,-59,-95,-111,126,29,41,18,-26,-64,-30,-97,126}, 89), com.pp.gossiphub.Guard.d(new byte[]{-71,-58,-74,-102,124,30,35,26}, 150), com.pp.gossiphub.Guard.d(new byte[]{93,-30,-59,-32,-116,100,66,100,25,-4}, 114),
            com.pp.gossiphub.Guard.d(new byte[]{-107,-81,-99,121,82,58,6,-68,-48,-72,-98,32,93,56}, 186), com.pp.gossiphub.Guard.d(new byte[]{-89,-61,-89,-111,101,12,35,5,-30,-80,-43,-82,-119,52,88,48,22,-72,-59,-96}, 136), com.pp.gossiphub.Guard.d(new byte[]{-68,-42,-80,-124,110,1,44,8,-23,-123,-88,-104,40,68,44,10,-84,-47,-76}, 147)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-73,-106}, 196);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{50,21,-3,-37,-13,-33,35,0,127,78,-77,-116,-28,-102,123,71,36,73}, 87) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{-117,-84,-115,108,127,76,61,18,-18,-34,-123,-104,124,93,118,71,-86,-100,-74,-108,102,0,32,24,-32,-57,-15,-55,109,68,46,10,-92,-110,-9,-47,32,33,30,114,12,-23,-43,-70,-41,51,18,122,27,-4,-33,-114,-125,108,65,63,9,-44,-53,-83,-126,39,20,123,75,-25,-57,-73,-49,-111,107,81,48,113}, 164);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{31,55,-37,-22,-117,-89,87,97,28,78}, 92) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{75,-91,-38,-79,-108,114,64,41,76,-32,-56,-82,-16,-97,109,76,4,10,-21,-41,-76,-109,102,71,115,93,-30,-55,-68,-102,104,65,100,8,-32,-58,-25}, 107) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{18,50,-61,-119,-5}, 71)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-38,-19,-109,-95,68,105,6,30}, 137) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-14,-122,-91,81,108,6,103}, 179));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{91,109,12,54,-43,-3}, 26).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-104,-72,77,7,113}, 205)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{49,-41,-28,-20,-40}, 100));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{-22,-118,-69,49,3}, 191)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{39,-42,-26,-106,-79,66,107,49}, 116) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-21,-99,-68,70,101,13,110}, 170));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-2,-118,-87,93,120,18}, 191).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{112,16,37,-81,-103}, 37)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-63,-53,-88,-120,43,120,38,7,-13,-122,-86,-106,35,116,40,18,11,-21,-36,-80,-37,87,88,43,3,-13,-57,-12,-37,64,94,63,27,-82,-30,-126,-62,36}, 143))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{58,-33,-32,-100,-19}, 107));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{96,52,19,-32,-64,-93,-119,104,94,32,6,-32,-120,-21,-54}, 50)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{22,21}, 74), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-89,-5,-70,-105,124}, 157)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{100,19,56,-60}, 51), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,-117,96,92,46,8,-30,-124,-91,-115,115,0}, 203) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{94,-23,-45,-5,-100,112,86,62,5,-3,-108,-65,-99,112,84,38,0,-22,-126,-27,-60}, 126));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{16,36,-37,-17,-114,-92}, 81));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-109,-91,-66,90,100}, 193), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-27,-57,-90,-126,101,81,33,7,-94,67,64,125,-34,92,73,47,21,-76,-21,-82,-104,118,93,61,21,-79,-36,-90,-104,104,12,47,11,-3,-55,-23,-56,43}, 107));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{87,115}, 22).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-99,102,84,34,79,-23,-52,-95,-114,42,75,39,6,-12,-63,-28,-123,107,83,51,43,82,-67,-56,-77,-97,119,24,35,23,-27,-108,-128,-117,127,83,111,47,-31,-64,-27}, 212));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{25,49,-59,-9,-99}, 85).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-36,-18,-110,-70,53,28,30,51,-55,-112}, 122) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-103,-112,102,68,35,1,-92,-125,32,97,-94,63,30,30,19,-14,-44,-86,-62,55}, 202) + cn + com.pp.gossiphub.Guard.d(new byte[]{20,115,14,-79,-112,-125,-104,35}, 52) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-26,-61,-91,-103,-33,-4,-67,-2,91,-55,-36,-76,-110,117,65,116,48,-3,-40,-66,-100,46,2,108,57,-27,-54,-93,-126,114,86,100,76,-94,-14,-76,-66,-103,120,28,125,90,-40,-56,-89,-102,108}, 100));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{103,42,28,-14,-43,-85,-50,37,111,36,3,-25,-37,-25}, 52) + cn + com.pp.gossiphub.Guard.d(new byte[]{76,105,42,107,-56,75,80,107}, 108) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-103,-111,125,88,56,91,-70,91,88,85,54,21,23,28,-5,-33,-93,-43,46}, 193) + cn + com.pp.gossiphub.Guard.d(new byte[]{-93,-126,-67,-64,-33,88,72,57,23,-96,-103}, 131) + en + com.pp.gossiphub.Guard.d(new byte[]{-78,-111,-84,-49,46,97,58,69}, 146) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-69,-100,120,66,122,-101,24,21,-10,-90,113,95,55,18,-28,-113,-115,-126,101,69,57,73,-89,-121,-128,-112,97,79,98,78,-96,-35,-47,-78,-113,111,26,118,88,-37,-45,-93,-111,127,18,119,80,-50,-34,-67,-128,114}, 191));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-126,-105,117,79,18,13,4,-14,-40,-65,-99,56,116,62,20,-5,-64,-14,-78,98,90,39,30,-23,-39}, 195)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-43,-36,-86,-128,103,69,96,127,-100,29,30,-5,-38,90,87,62,24,-26,-114,-13}, 134) + cn + com.pp.gossiphub.Guard.d(new byte[]{62,29,32,91,-70,-4,-74,-110,100,82,45,73,-78}, 30) + en + com.pp.gossiphub.Guard.d(new byte[]{88,-73,-54,-11,-44,95,68,127}, 120) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{19,5,30,-6,-60,-4,25,-102,-101,120,36,-13,-39,-79,-112,102,17,19,0,-25,-61,-65,-53,37,9,27,18,-12,-62,-95,-61,45,1,7,58,19,-18,-100,-12,-38,85,93,33,19,-7,-108,-11,-46,80,64,63,2,-12}, 65));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-53,-36,-68,-120,43,118,61,13,-31,-60,-92,-1}, 138) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{5,12,-6,-48,-73,-107,48,15,-84,-19,46,-117,-22,-84,102,29}, 86) + en + com.pp.gossiphub.Guard.d(new byte[]{-123,-72,-61,65,79,122}, 165) + cn + com.pp.gossiphub.Guard.d(new byte[]{-103,-92,-41,81,88,110}, 185) + gm + com.pp.gossiphub.Guard.d(new byte[]{73,-12,-121,-118,-109,42}, 105) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-59,-34,-70,-124,60,-39,-38,-37,-72,-28,-77,-127,52,112,61,24,-2,-36,-18,-62,44,108,47,4,-5,-121,-23,-59,65,77,39,19,-25,-26,-98,-14,-36,87,95,47,29,-5,-106,-13,-44,82,66,33,28,-10}, 129));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{41,-32,-42,-76,-109,113,20,123,55,-1,-112}, 122) + en + com.pp.gossiphub.Guard.d(new byte[]{31,-68,-3,62,-101,-103,-105,56}, 63) + cn + com.pp.gossiphub.Guard.d(new byte[]{-21,8,-119,-118,103,33,-24,-124}, 203) + gm + com.pp.gossiphub.Guard.d(new byte[]{109,-114,11,8,-23,-92,113,8}, 77) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-24}, 159).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-113,127,77,43,70,-25,-35,-77,-125,114,83,90,58,93,-24,-44,-6,-75,110,25}, 203) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-29,-51,33}, 195) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-83,-114,110,67,84,59,25,-68,89,90,91,56,116,57,24,-28,-33,-73,-123,117,15,127,77,-19,-56,-66,-128,103,73,102,10,-10,-125,-80,-124,111,111,91,51,92,-4,-37,-76,-99,55,66,58,84,-31,-41,-73,-126,106,93,37}, 164));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-19,-91,-87,-101,113,28,46,20,-11,-41,-76,-99,112,80,115,95,-81,-112,-125,-104,35}, 161) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{80,126,12,60,-44,-24,-107,-76,68}, 28).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-34,-45,-87,-48,67,88,99,76}, 147) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{78,-28,-62,-21}, 110) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-49,-10}, 154) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-19,-120,100,79,58,6,-96,-46,-27,-127,123,75,50,20,95,-9,-45,-4,-113,114,80,43,87,-15,-44,-71,-106,50,25,29,14,-10,-105,-20,-89,124,7}, 205) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{126,51,9,-80,-61,-85,-101,105,71,106,0,-5,-121,-118,-109,42}, 51) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{101,67,-50,-41,-18}, 68) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-16,-122,96,91,45,7,-29,-51,-26}, 208)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-97,-82,88,127,13,56,-55,-18}, 204).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-94,-108,115,65,99,33,-18,-55,-47,-83,-35,55}, 168) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{31,31,30,-24,-46,-84,-100}, 63));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-23,-73,-128,102,80,50,64,87}, 166)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{94,-74,-104,-22,-45,57}, 119)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{117,-106,19,16,-15,-78,96,79,63,8,-85,-23,-90,-127,105,85,101,76}, 85)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-122,-18,-64,50,11,97,92,-72,-105}, 175));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-22,11,-120,-123,102,54,-31,-49,-82,-63,45,33,30,118}, 202)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{51,26,-20,-53,-71,-37,89,86,49,25,-27,-107,-1}, 96) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{50,23,112,45,-31,-52,-66,-113,42,2,125,87,-74,-124}, 18) : com.pp.gossiphub.Guard.d(new byte[]{-104,-106,-122,101,88,58,23,-11,-111}, 184))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{117,23}, 55).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{121,43,17,-16,-101,-104,-106,119,68,34,85,-43,-61,-94,-99,121,74,42,77,-92,-24,-91,-128,102,84,102}, 63) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-90,-39,-28,-92,103,76,51,127}, 134) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-34,-67,-48,110,88,44,5,-25,-53,-85,-124,98,6,55,1,-16,-51,-76,-110,-100,123,78,124,14,-22,-35,-71,-125,115,81,116,18,-25,-59,-65,-126,111,89,37,8,-21,-59,-92,-98}, 147));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{115,33,31,-2,-111,-110,-128,97,94,56,75,-53,-39,-72,-117,111,64,32,66}, 53)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{0,42,-58,-16,-122,-71}, 69);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{28,2,-17,-64,-81,-99,123,7,53,0,-16,-125,-74,-114,32}, 78) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-123,100,95,59,20,-12,-113,44,109,-82,11,6,6,-21,-52,-26,-77,101,79,55,4,-96,-12,-37,-72,-116,104,26,11,23,-12,-35,-80,-128,96,18,55,5,-29,-62}, 214));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{60,-30,-49,-96,-113,125,91,103,4,-22,-53,-80,-106,100,68,31,42,18,-68}, 110) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-115,-92}, 131).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{2,15,22,-16,-50,-4,-120,127,77,120,3,-7,-107}, 65) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-108,115,78,40,5,27,-66,95,92,89,58,122,55,27,-6,-48,-73,-121,50,0,112,12,-31,-60,-94,-53,37,9,58,2,-23,-43,-95,-115,34,85,47,127,12,-8,-38,-87,-97,106,80}, 197));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59,71,-85,-101,-28}, 204) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-97,107,78,45,71,-11,-64,-80,-61,118,78,96,19,8,-77}, 204) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-82,-110,125,8,52,18,-28,-61,-90,-62,110,82,31,44,24,-17,-49,-69,-117,108,23,35,5,-16,-46,-90,-108,99,15,58,2,-84,-25,-68,-57}, 172) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{39,-25,-45,-74,-107,47,93,40,24,-85,-121,-9,-56,75,80,107}, 116) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-35,-4,-107}, 154).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-78,-109,104,78}, 190) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-90,-101,115,67,55,23}, 139) : com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-96,-97}, 143)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{97,10,40,-57}, 38).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-92,-126,120}, 143) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-27,-73,-124,108}, 163) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{44,-21,-49,-69,-98}, 127) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-81,-109,97,80}, 167) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{118,48,2,-17,-56,-82,-66}, 37) : com.pp.gossiphub.Guard.d(new byte[]{126,52,28,-22,-48,-81}, 59))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{93,-17,-34,-82,-39,108,88,118}, 125) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{27,9,-24,-37,-65,-112,112,19,-80,-15,50,-113,-100,-120,99,91,47,7,-88,-120,-26,-127,107,3,115,65,-19,-16,-56,-72,-36,111,85,121,10,-14,-48,-89,-111,96,90,113,56,-38,-22}, 90));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{77,-95,-107,-22}, 109) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{120,27,48}, 63).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{117,52,29,-4,-114,-66,-119,127,10,61,7,-89}, 50) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-62,-95,-100,102,75,41,76,105,42,107,-56,84,86,32,10,-25,-126,-16,-64,-72,123,80,124,20,-24,-103,-86,-110,121,69,49,29,-78,-30,-72,-128,126,13,56,4,-86,-38,-79,-119,101,5,12,54,-58}, 147));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-124,-121,108,83,31,115,67,-68}, 195) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-71,-112,-124,-122,112,90,55,82,-96,-112,-69,-127,45,95,50,4,-22,-127}, 153)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-4,-37,-65,-125,47,93,40,24,-85,-34,-90,-56}, 116) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-74,-107,104,74,39,5,-96,125,62,127,-36,88,85,53,20,-14,-43,-95,-44,124,64,113,3,-1,-53,-93,-120,43,27,105,43,-24,-49,-85,-60,119,77,97,19,6,-16,-34,-4,-77,79,125}, 167));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92,110,15,-29,-60,-71,-99,109,67,102,17,-21,-125}, 179) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{84,94,42,28,-22,-43,-21,-103,108,92,103,18,-22,-124}, 17) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-55,-83,-122,102,1,-94,-33,-36,-67,-17,-85,-97,119,92,119,71,-75,-47,-67,-105,99,87,54,78,-28,-62,-21,-115,104,69,34,70,-15,-53,-29,-112,100,70,77,59,14,-12}, 72));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{114,56,16,-26,-44,-85,-47,114,64,33,30,-8,-50,-82,-55,124,72,102}, 55) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-108,-94,72,119}, 147);
            if (com.pp.gossiphub.Guard.d(new byte[]{-121,-112,-78,89}, 192).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-118,-87,70}, 205).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{108,27,47,-54,-2}, 63).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-18,-115,-86}, 169).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-111,-115,98,75,90,42,14}, 195) : (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{49,-2,-39,-95,-99}, 114) : com.pp.gossiphub.Guard.d(new byte[]{-104,-98,104,79,34}, 203)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{-107,-76,93}, 210).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{44,-30,-61,-72,-98}, 110) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-73,-104,101,65,49,1,-31}, 185) : com.pp.gossiphub.Guard.d(new byte[]{-11,-76,-99,124}, 178))) : (com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{109,34,5,-27,-39}, 46) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{22,26,-21,-63}, 80) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{60,-26,-40,-88,-97}, 112) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{57,-3,-55,-86,-113,107,69}, 106) : com.pp.gossiphub.Guard.d(new byte[]{-17,-82,-120,126,93}, 188))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-125,-86,92,123,9}, 208).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{116,35,23,-14,-58,-30,-94,111,118,80}, 39) : (com.pp.gossiphub.Guard.d(new byte[]{27,62,-41}, 92).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{95,82,59,6}, 24) : (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-10,-69,-102,124,66}, 181) : com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-81,-101,111,94}, 140)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{30,17,19,-8,-47,-68,-100,55,118,117}, 62) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{7,6,-16,-54,-76,-124,32,-3,-66,-1,92}, 70) + fName + com.pp.gossiphub.Guard.d(new byte[]{126,14,-24,-38,-93,-118,56,81,35,25,-8,-109,-91,-103,121,67,43,77,-4,-57,-85,-112,97,73,33}, 94));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-79,-4,-96,-115,102,73,47,74,-55,-120}, 145) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-79,-4,-96,-115,102,12,57,15,-27,-51,-90,-107,96,64}, 145));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-26,-87,107,64,41,65,-49,-39,-8}, 198)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{14,58}, 79).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{87,55,3,-74,-57,-95,-99,124,88,62,8}, 57))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{49,-37,-6,-105,-77,87,125}, 126), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{58,-70}, 108);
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
