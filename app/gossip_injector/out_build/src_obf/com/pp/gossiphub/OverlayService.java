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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{22,-1,-36,-67,-124,124,67,43,27,-22,-56,-76}, 113);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{90,83,40,9,-16,-56,-9,-66,116,70,49,29,-29}, 29);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{27,-8,-37,-5,-103,118,64,54,21,-24,-49,-96,-119,120,4,46,7,-12,-43,-84,-108,107,67,51,2,16,-20}, 120);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-100,-86,80,111}, 155);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-74,-108,-13}, 133);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{123,89,-72,-105,-10}, 74);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-91,-128,-1}, 145);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{124,88}, 78);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110,-15,-48}, 100);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{65,-95,-128}, 114);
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
        return com.pp.gossiphub.Guard.d(new byte[]{7,-5,-48,-71,-108,100,71,39,25}, 117).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,92,34,15,-32,-49,-67,-58,111,79,49}, 178).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{5,-19,-59,-84,-111,98,82,74,55,14,-7,-55}, 102).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{5,-22,-55,-19,-80,96,89,120,63,16,-11,-43,-67,-41,91,95,55,26,-25,-16,-96,-124,121,92,43,31}, 102).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{77,63,21,-5,-34,-90,-123,110,72,32,22}, 46).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-63,-78,-103,125,77,53,31,-15,-59,-92,-52,98,82,70,46,9,-13,-42,-77,-105,125,69}, 48).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{52,10,-20,-53,-95,-78}, 68).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-120,42,83,43,15,-82,-11,-33,-80}, 167).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{23,-32,-48,-73,-128,96,73,35,28,-28}, 115).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{45,2,-31,-123,-83,-120,101,66,104,1,-10,-62,-91,-114,110,123,81,42,18}, 78).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{44,27,-17,-35,-65,-103,121,80}, 91).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-27,-54,-87,-51,99,79,36,113,31,-28,-47,-11,-115,117,75}, 134).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{0,-16,-64,-70,-90,-97,116,81}, 99).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{29,-14,-47,-11,-99,120,85,50,88,-10,-58,-78,-120,104,30,46,7,-32}, 126).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-83,-122,123,84,47,21,-20,-62,-80,-125,111,109}, 202).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-48,-49,-127,-111,116,75,5,21,-15,-44}, 160), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{45,8,-27,-62,-103,-116,96}, 74)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{70,33,50,27,-62,-43,-65}, 33))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-48,-96,-106,106,68,40,5,27,-63,-38,-67,-106,127}, 166), com.pp.gossiphub.Guard.d(new byte[]{-87,-126,127,88,35,25,-32,-58,-76,-121,107,81}, 206));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{81,58,7,-32,-37,-95,-104,110,92,47,3,-7}, 54);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{127,86,59,16,-53,-57,-69,-123,124,74}, 24)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{93,56,21,-14,-23,-95,-99,103,94,52}, 58))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{78,50,4,-4,-46,-70,-105,117,111,40,15,-32,-55,-108,-98,96,92,43,3}, 56), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{104,54,27,-4,-45,-95,-44,91,91,37}, 58)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{7,11,-29,-50,-77,-1,-67,111,73,50,9,-4,-54}, 68)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{10,26,-2,-42,-79,-117,35,111,40,14,26,-20,-99,-120,-126,121,86,55,25}, 73)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-43,-75,-38,83,89,58}, 157)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{3,20,-28,-61,-84,-116,33,100,80,41,19}, 71)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{42,-3,-51,-65,-111,119,91,50,79,-40,-46,-95,-123,48,124,58,12,-30,-49}, 125)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{125,47,29,-31,-61,-7,-71,126,91}, 62)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-33,-40,-91,-122,125,67,114,57,-15,-35,-84,-126,126}, 152) : activeGameId)))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{83,50,31,-12,-17,-65,-123,106}, 52)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{77,40,5,-30,-7,-75,-113,100}, 42))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-33,-83,-107,111,67,45,6,-26,-2,-89,-66,-109,120,99,43,17,-2}, 169), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{10,-25,-54,-24,-105,107,64,41,4,-12,-79,-42,-76,-120}, 105)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{64,45,12,-82,-51,-33,-92,-69,122,87,48,22,-16,-104,-106,-100,114,93,34,51,-3,-37,-92,-97,110,88}, 35)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,99,84,63,31,-17,-37,-79,-109,103,66,106,0,-16,-40,-80,-85,-111,112,85,53,31,-21}, 146)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-79,-119,-111,48,87,61,22}, 69)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,95,54,27,-16,-102,-73,-128,112,87,32,0,-23,-61,-68,-124}, 188)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-114,96,73,98,10,-13,-60,-26,-112,106,86}, 115)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-84,-127,96,2,44,11,-28,-51,-23,-123,119,69,57,27,-81,-63,-42,-77}, 207)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,82,59,15,-5,-34,-67,-104,117,82,37,91,-13,-36,-95,-126,121,95,38,12,-2,-55,-91,-101}, 195) : "")))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-7,-46,-81,-120,115,73,48,22,-28,-41,-69,-127}, 158) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-43,-64,-89,-106,112,72,52,38,94,-36,-48,-66,-120,109}, 134), com.pp.gossiphub.Guard.d(new byte[]{-36,-52,-85,-38,112,86,35,19,-14,-58,-70,-122,104,16,57,11,-1,-59,-83,-125,106,73,51,15,-22,-54,-29,-124,96,73,83,59,25,-78}, 157));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-106,-124,111,86,26,8,-22,-63}, 139), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{31,-2,-33,-124,-97,116,89,62,26}, 126), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{43,-14,-59,-90,-99,124,92,113,34,-22,-33,-72,-123,121,79,45}, 120), com.pp.gossiphub.Guard.d(new byte[]{-45,-50,-92,-127,-116,123,29,48,20,-3,-103,-79,-103,54,65,59,83,-62,-31,-16,-93,70,125,108,13,-29,-37,-69,-109,40}, 131));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{-43,-1,-115,-89,82,100,7}, 155).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{27,26,-5,-40,-93,-101,96,19,125,81,-47,-52,-83,-120,127,88,106,43,-28,-56,-91,-114,97,71}, 90),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{9,11,-25,-58,-94,-126,37,75,49,66,-14,-59,-52,-83,-108,115,85,122,11,-3,-63,-71,-98,113,87,114,19,-23,-113,-113,-119,97,66,36,71}, 75) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{113,84,57,22,-51,-40,-76}, 22), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-66,-111,106}, 213), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-88,-97,103,95,41,24,-43,-56,-68}, 177), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-102,124,76,56,2,-27,-57,-105,-125,103,92,55}, 208), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-55,-75,-115,127}, 127), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-85,-88,115,77,36,26,-32,-44,-76}, 185), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{23,56,-47,-7,-126}, 90).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{40,-1,-53,-82,-110,100,21,25,18,-5,-33,-92,-118,96,76,34,8,-17}, 123), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{39,-31,-44,-82,-102,104,12,25,15,-8,-35,-82,-108,96,64,99,74}, 114) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{95,29,49,26,-12,-35,-71,-125,121,71,45,83,-13,-63,-96,-49,123,93,40,10,-2,-52,-24,-114,117,5,54,6,-13,-44,-87,-83,-101,121,18,123,42,-11,-35,-74,-123,112,20,60,2,-12,-34,-17,-66,93,12,7,34,-39,-120,-77,-119,37,81,51,6,-32,-44,-38,-16}, 30));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-58,-64,-85,-126,104,86,33,67,-57,-39,-80,-74,-116,120,88,123,85,-71,-22,-78,-128,122,95,54,22}, 138),
                                    com.pp.gossiphub.Guard.d(new byte[]{85,80,49,20,-29,-36,-18,-117,99,89,106}, 20) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-65,-55,-68,-113,59,72,60,14,-8,-35,-80,-112,51,93,35,80,-22,-42,-67,-123,121,79,45,70}, 159));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{25,98}, 35) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-40,-2,-122,-72}, 139).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{8,-17,-64,-87,-76,99,77}, 111))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{10,-19,-58,-81,-74,97,67}, 109))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-52,-5,-119,-69,90,119,28,4}, 159) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{126,-46,-26,-123,-79,76,102}, 116));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{-53,-93,-75,96,70,45}, 172), com.pp.gossiphub.Guard.d(new byte[]{32,-33,-114,-127,-92,91,10,26,13,-11,-48,-84,-121,102}, 112), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{76,34,54,-31,-55,-84}, 43))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{118,21,68,-49,-22,-111}, 38))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{105,-118,7,4,-27,-74,102,67,37,25}, 73))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-36,-5,-22,-91,64,119}, 140))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-119,42,103,-92,5,22,6,-29,-59,-71}, 169))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-49,-98,-111,-76,75,26}, 128) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{41,-7,-39,-77,-103,52,97,55,2,-28,-64,-68,-120,104,10}, 121)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-44,-13,-30,-83,72,79}, 132));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-123,-84,90,112,124,95,-66}, 214), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-9,-127,-96,82,113,25}, 182)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{36,-23,-53,-86,-122,97,85,41,49,25,-67,-56,-76,-38}, 103) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-27,-60,39}, 203));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-72,-114,124,67}, 159)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-52,-57,-77,-97,59,123,53,20}, 159)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-55,-29,-105,-93,90}, 104));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-102,-6,-39}, 171), com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-32}, 146), com.pp.gossiphub.Guard.d(new byte[]{110,79,-84}, 87), com.pp.gossiphub.Guard.d(new byte[]{64,-92,-128,-1}, 114), com.pp.gossiphub.Guard.d(new byte[]{110,74,-87,-120}, 91), com.pp.gossiphub.Guard.d(new byte[]{35,1,96,95,-66}, 18) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{98,50,17,-20,-26,-98,-104,-110,126,72,62,1}, 35)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-100,-86,88,104,0}, 208).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-103,-111,101,87,61,80,-30,-37,-66,-104,43,72,44,72,-26,-46,-27,-120,102,67,50,20,95,-81,-100}, 213)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{119,63,4,-22,-36,-19,-115,43,92,40,4,-18,-62,-27,-88,102,84,36,12,95,-74,-116,-4,-42,58}, 50) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-27,-90,-98,37,104,53,76,-95}, 168) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{66,-24,-50,-97}, 98) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{103,60,71}, 43) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-89,-62,-86,-127,112,76,102,20,95,-5,-59,-75,-120,110,25,-70,-9,52,-107,-122,-110,124,86,53,85,-82,-31,-70,-59,42,24,104,74,-90}, 135) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{120,24,-8,-39,-83,-45,117,94,53,28,-82,-40,-68,-53,126,70,104,43,-16,-117}, 88) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-113,-91,85,125,1,51,-39,-56}, 157) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{105,28,42,-63,-13}, 58).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-36,-42,-93,-109,103,20,98,82,-68,-112,-10,-41,52,21,114,83,-80}, 153)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-125,-117,112,70,48,65,-45,-6,-52,-85,-103,59,121,54,17,-7,-106,-93,-107,127,71,52,80,-89,-97,-19,-63,43,19,112,81,-66,-97,-4,-35,42}, 198));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{114,32,1,-2,-40,-94,-124,110,8,20,3,-9,-46,-90,-62,39,0,125,49,28,-18,-33,-6,-70,119,94,56,6,-70,-99,-4}, 48));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{79,126,8,47,-35,-24,-108,-70,91,96,6,13}, 28) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-110}, 161).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-111,-67,87,99,23,54}, 212).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{103,122,19}, 32).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{126,20,60,-54,-16,-113}, 59).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{23,23,-6,-44,-5,-116,120,84,34,19,-75,-100}, 95) + qv + com.pp.gossiphub.Guard.d(new byte[]{68,-84,-54,-70,-103,100,78,35,1,-92,65,66,67,32,75,87,45,70,-69,-122,-28,-40,35,6,101,84,-6,-63,-15,-125,110,72,40,31,-1,-118,-88,-122,115,79,104,6,-30,-52}, 109));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{39,-42,-26,-83}, 116) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{39,75,-27}, 91) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-19,-123,-119,-69,81}, 161).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{119,27,60,-63,-27,-113,-82,66,97,48}, 53) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{98,17,39,-60,-6,-6,-94}, 36) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-57,-22,-123,75,114,4,35,-47}, 187));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-53,-2,-114,-81,83,109,59}, 141) + sv + com.pp.gossiphub.Guard.d(new byte[]{93,113,35,45,-40,-18,-115,-65}, 33));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{8,63,-55,-18,-112,-84,116}, 78) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{97,12,39}, 29) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-122,-115,-69,88,102,30,6}, 192) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{0,-86,-58}, 124) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{112,50,4,-27,-5,-124,-3,-70,122,73,45}, 35)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{109,47,8,-4,-46,-76,-128,119,3,5,20,-23,-5,-37}, 43)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{51,118,-97,14,15,13,-24,-63}, 209));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{1,60,29,-8,-49,-88,-38,73,89,34,5,-16,-48}, 64)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{26,4,-10,-36,-15,-96,95,14,1,36,-37,-118,-88,-104,119,6,49,11,-93,-63,-82,-114,-117,119,83,41,30,-76}, 85));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{93,65,53,1,-82,-3,-100,-53,70,97,24}, 18), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-101,-101,121,70,49}, 216), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{23,55,-51,-15,-97,-98,-85,73,115,15,59,-55}, 68));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{45,-2,-34,-90,-59,65,79,55,1,-93,-47,-75,-113,-113,110,88,56}, 108)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{9,18,-14,-54,-23,-89,112,72,54,58,94,-18,-56,-76,-118,105,93,51}, 72)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,0,24,10,-6,-119,-69,-109,105,85,52,6,-26}, 177) : com.pp.gossiphub.Guard.d(new byte[]{49,-58,-114,-116,-103,127,69,105,56,-21,-57,-68,-60,112,86,46,16,15,-5,-39}, 112)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{52,-31,-57,-67,-36,86,70,60,8,-84,-28,-124,-55,-22,-89,-28,69,-48,-62,-78,-63,98,106,92,63,16,-2,-102,-83,-105,55,69,33,27,-29}, 117)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{84,65,39,29,-68,-12,-67,-121,123,73,107,37,-57,-120,37,102,-89,4,23,3,-15,-128,-35,-85,-97,126,87,63,89,-20,-40,-10,-122,96,92,34}, 21)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{125,46,14,-10,-107,-125,-105,101,20,28,60,-79,82,79,76,45,120,42,26,-87,-54,-78,-124,103,72,38,66,-11,-49,-97,-83,-119,115,75}, 60) : com.pp.gossiphub.Guard.d(new byte[]{27,48,-72,-8,-104,-43,-10,-77,-16,81,-60,-50,-66,-51,110,94,40,11,-28,-62,-26,-111,107,3,49,21,-17,-17}, 90)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-43,-43,-95,-122,102,27,96,12,31,-5,-39}, 134);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-127,-127,117,74,42,87,-84,-1,-65,-101,106,72}, 210);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{54,-12,-58,-89,-123,58,63,120,60,15,-17}, 101);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{15,62,-50,-26,-117,-89,83,112,16,15}, 92) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-115,-28}, 173) + ms + com.pp.gossiphub.Guard.d(new byte[]{15,-14,-119}, 98));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{112,5,59,-63,-7,-115,-69,118}, 49) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-60,-47,-73,-115,44,102,86,44,24,-68,-12,-108}, 133)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{85,70,38,30,-67,-23,-89,-97,105}, 20)));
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
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-7,-94,-126,122,25,23,0,-8,-58,-86}, 184)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{120,45,3,-7,-104,-128,-110,98,17,31,33}, 57)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-34,-53,-87,-109,54,110,56,8}, 159)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-49,65,99}, 177)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-103,-66,54,116,33,7,-3,-111,-128,-125,111,84}, 216)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{31,33,-35,-7,-101,-106,57,84,119,26,-75,-40,-13}, 79));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-7,-121,-73,83,117,56}, 169) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-45,-89,-117,110,72,34,68,-17,-53,-73,-123,-33,121,92,49,30,-70,-35,-71,-125,119,27,122,93}, 139));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-54,-1,-99,-89,88,96,12,42,-57}, 139));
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
        else if (com.pp.gossiphub.Guard.d(new byte[]{40,22,-5,-36,-77,-127,124,90,38}, 90).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-59,-83,-123,108,81,34,18,10,-9,-50,-71,-119}, 166).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-95,-109,121,111,74,50,17,-14,-44,-68,-118}, 194).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-62,-72,-98,101,79,32}, 178).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-74,-125,113,72,33,3,-24,-60,-67,-121}, 210).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{20,-29,-41,-91,-73,-111,113,88}, 99).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{125,79,61,1,-29,-40,-79,-102}, 30).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{73,-89}, 120);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{122,90,-71,-104,-9}, 75);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{119,84}, 78);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{105,79}, 91);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-49,-62,-76,-102,56,118,58,25}, 156)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{101,14,44,59}, 34));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{34,3,96}, 27);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-95,-125,-30,-63,32}, 148);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-3,-38,59}, 196);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-80}, 102);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{40,-29,-41,-69,-41,87,89,56}, 123)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-80,-111,-2}, 137);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125,-30,-63}, 86);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{126,90,-71,-104}, 75);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-126,-6}, 176);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{47,-30,-44,-70,-40,86,90,57}, 124)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{14,111}, 55);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-79,-109,-14,-47,48}, 132);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74,-110}, 100);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{12,104}, 62);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-82,-104,118,20,18,30,-3}, 184)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{119,0,34,-55}, 48));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{47,12}, 22);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-90,-126,-31,-64,63}, 147);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61,28}, 207);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-5,-35}, 201);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{127,50,4,-22,-120,-122,-118,105}, 44)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{11,36,-58,-19}, 76));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{73,-74}, 112);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121,-26,-59}, 121);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{19,113,80,79}, 34);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-90,-122}, 148);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-34,-43,-91,-119,41,105,43,10}, 141)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-46,-5,-97,-74}, 149));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{112,81}, 73);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-57,38,5}, 185);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-115,-21,-54,41}, 188);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-104}, 142);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-53,-50,-72,-106,52,114,62,29}, 152)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-17,-120,-86,65}, 168));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{80,-78,-111}, 99);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-32,-60,35,2,97}, 213);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-116,-25,-58}, 184);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{126,94}, 76);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-99,-5,-38,57,24}, 172);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-64,-74,-108,54,116,56,31}, 154)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{19,59,-47,-31,-107,-88}, 86));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-85,-115,-20}, 158);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-16,-48,-49,46,13,108}, 193);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61,28}, 207);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-126,-6}, 176);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-51,-67,-111,49,113,35,2}, 149)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{93,82,50,21,-1,-38,-84,-98,120,82,116,7,-3,-111}, 30) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-120,-21,-54}, 166));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-55,-31,-107,-89,77}, 133).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{67,-95}, 114), com.pp.gossiphub.Guard.d(new byte[]{32,4}, 18), com.pp.gossiphub.Guard.d(new byte[]{71,-95}, 114), com.pp.gossiphub.Guard.d(new byte[]{32,3}, 23), com.pp.gossiphub.Guard.d(new byte[]{21,123}, 44), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,-78}, 104), com.pp.gossiphub.Guard.d(new byte[]{-5,-46}, 200), com.pp.gossiphub.Guard.d(new byte[]{-103,-5}, 175), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{47,15,105}, 30), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{37,-50,-20,-5}, 98).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,95,-66,-99}, 80), com.pp.gossiphub.Guard.d(new byte[]{-96,-124,-29,-62}, 149), com.pp.gossiphub.Guard.d(new byte[]{3,101,95,-66,-99}, 49), com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98,-3,-36}, 81), com.pp.gossiphub.Guard.d(new byte[]{15,105,72,-89,-122,-27}, 58), com.pp.gossiphub.Guard.d(new byte[]{71,-91,-124,-29,-62,33,0}, 118) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-100,-4}, 173), com.pp.gossiphub.Guard.d(new byte[]{-31,-57}, 211), com.pp.gossiphub.Guard.d(new byte[]{-83,-121}, 152), com.pp.gossiphub.Guard.d(new byte[]{-126,-29}, 187), com.pp.gossiphub.Guard.d(new byte[]{102,70,-94}, 84), com.pp.gossiphub.Guard.d(new byte[]{-110,-13,-48}, 171) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{23,117,84,-77}, 38), com.pp.gossiphub.Guard.d(new byte[]{73,-85,-118,-23}, 124), com.pp.gossiphub.Guard.d(new byte[]{-8,-36,56,23,118}, 202), com.pp.gossiphub.Guard.d(new byte[]{-28,-60,35,2,97,64}, 213), com.pp.gossiphub.Guard.d(new byte[]{78,-86,-119,-24,-57,38}, 123), com.pp.gossiphub.Guard.d(new byte[]{7,100,69,-94,-125,-32}, 62) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{108,6,34,-44,-30,-99}, 41).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-52}, 190), com.pp.gossiphub.Guard.d(new byte[]{-11,-17,-50}, 192), com.pp.gossiphub.Guard.d(new byte[]{81,-66,-97}, 104), com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60,27}, 206), com.pp.gossiphub.Guard.d(new byte[]{1,110,79,-84}, 56) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,96,95}, 49), com.pp.gossiphub.Guard.d(new byte[]{-68,-104,-9}, 137), com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70}, 25), com.pp.gossiphub.Guard.d(new byte[]{23,113,80,79}, 34), com.pp.gossiphub.Guard.d(new byte[]{124,88,-68,-101,-6}, 78), com.pp.gossiphub.Guard.d(new byte[]{-23,-42,55,20,117}, 208) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{38,2,97,64}, 19), com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-27,-60,35}, 151), com.pp.gossiphub.Guard.d(new byte[]{-73,-107,-12,-45,50,17}, 134), com.pp.gossiphub.Guard.d(new byte[]{20,112,111,78,-83,-116}, 33), com.pp.gossiphub.Guard.d(new byte[]{117,83,-78,-111,-16,-17,-50}, 68), com.pp.gossiphub.Guard.d(new byte[]{101,66,-93,-128,-31,-50,47}, 92) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,4}, 21), com.pp.gossiphub.Guard.d(new byte[]{-105,-11,-44}, 166), com.pp.gossiphub.Guard.d(new byte[]{6,102,66}, 52), com.pp.gossiphub.Guard.d(new byte[]{-94,-122,-27}, 151), com.pp.gossiphub.Guard.d(new byte[]{-119,-10,-41}, 176), com.pp.gossiphub.Guard.d(new byte[]{3,96,65,-82}, 58) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,83,-78}, 68), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{81,79,-82,-115}, 96), com.pp.gossiphub.Guard.d(new byte[]{-121,-31,-64,63}, 178), com.pp.gossiphub.Guard.d(new byte[]{2,122,94,-67,-100}, 48), com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64,63,30}, 147) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{127,24,58,-47}, 56).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,91,-70,-103}, 76), com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-1,-34}, 145), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,36,3,98}, 214), com.pp.gossiphub.Guard.d(new byte[]{11,105,72,-89,-122,-27}, 58), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51,44,11,106}, 191), com.pp.gossiphub.Guard.d(new byte[]{45,10,107,72,-87,-106}, 20) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{99,11,33,-47,-27,-104}, 38).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{-77,-108}, 130), com.pp.gossiphub.Guard.d(new byte[]{-102,-2}, 175), com.pp.gossiphub.Guard.d(new byte[]{65,-82}, 120), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-52}, 190), com.pp.gossiphub.Guard.d(new byte[]{-126,-29,-64}, 187) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,3}, 23), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{112,84,-80}, 66), com.pp.gossiphub.Guard.d(new byte[]{-1,-39,56}, 202), com.pp.gossiphub.Guard.d(new byte[]{4,100,67,-94}, 53), com.pp.gossiphub.Guard.d(new byte[]{106,75,-88,-119}, 83) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-35,-10,-108,-77}, 154).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33}, 180), com.pp.gossiphub.Guard.d(new byte[]{1,99,66,-95}, 52), com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-27,-60,35}, 151), com.pp.gossiphub.Guard.d(new byte[]{-32,-64,63,30,125,92}, 209), com.pp.gossiphub.Guard.d(new byte[]{19,117,84,-77,-110,-15}, 38), com.pp.gossiphub.Guard.d(new byte[]{-1,-36,61,26,123,88}, 198) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{7,47,-59,-51,-7,-124}, 66).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-30,-62}, 211), com.pp.gossiphub.Guard.d(new byte[]{-1,-39}, 205), com.pp.gossiphub.Guard.d(new byte[]{-93,-123}, 150), com.pp.gossiphub.Guard.d(new byte[]{-72,-103}, 129), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-52}, 190), com.pp.gossiphub.Guard.d(new byte[]{-127,-18,-49}, 184) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,106,73}, 59), com.pp.gossiphub.Guard.d(new byte[]{-99,-9,-42}, 168), com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59}, 152), com.pp.gossiphub.Guard.d(new byte[]{-3,-41,54,21}, 200), com.pp.gossiphub.Guard.d(new byte[]{24,124,88,-73,-106}, 42), com.pp.gossiphub.Guard.d(new byte[]{-4,-36,59,26,121,88}, 205) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{107,4,38,-51}, 44).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,66,-95,-128}, 83), com.pp.gossiphub.Guard.d(new byte[]{17,115,82,-79}, 36), com.pp.gossiphub.Guard.d(new byte[]{44,8,108,75,-86}, 30), com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116,-21,-54,41}, 126), com.pp.gossiphub.Guard.d(new byte[]{80,-76,-109,-14,-47,48}, 101), com.pp.gossiphub.Guard.d(new byte[]{-120,-23,-42,55,20,117}, 177) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{110,78}, 95), com.pp.gossiphub.Guard.d(new byte[]{-2,-34}, 204), com.pp.gossiphub.Guard.d(new byte[]{85,79}, 96), com.pp.gossiphub.Guard.d(new byte[]{-5,-40}, 194), com.pp.gossiphub.Guard.d(new byte[]{122,82,-74}, 72), com.pp.gossiphub.Guard.d(new byte[]{-20,-51,42}, 213) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-48,-49}, 193), com.pp.gossiphub.Guard.d(new byte[]{106,78,-83}, 95), com.pp.gossiphub.Guard.d(new byte[]{-128,-32,-33,62}, 177), com.pp.gossiphub.Guard.d(new byte[]{13,103,70,-91}, 56), com.pp.gossiphub.Guard.d(new byte[]{-93,-123,-1,-34,61}, 145), com.pp.gossiphub.Guard.d(new byte[]{-97,-3,-36,59,26,121}, 174) };
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{21,62,-36,-21}, 82).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40}, 187), com.pp.gossiphub.Guard.d(new byte[]{127,89,-72,-105}, 74), com.pp.gossiphub.Guard.d(new byte[]{-22,-62,38,5,100}, 216), com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120,-25,-58}, 91), com.pp.gossiphub.Guard.d(new byte[]{109,71,-90,-123,-28,-61}, 88), com.pp.gossiphub.Guard.d(new byte[]{119,84,-75,-110,-13,-48}, 78) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-108,-94,72,119}, 147).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{39,5}, 22), com.pp.gossiphub.Guard.d(new byte[]{126,94}, 76), com.pp.gossiphub.Guard.d(new byte[]{-26,-62}, 211), com.pp.gossiphub.Guard.d(new byte[]{37,2}, 28), com.pp.gossiphub.Guard.d(new byte[]{82,74,-82}, 96), com.pp.gossiphub.Guard.d(new byte[]{74,-85,-120}, 115) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-60,35}, 213), com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62}, 208), com.pp.gossiphub.Guard.d(new byte[]{34,2,97,64}, 19), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52,19}, 198), com.pp.gossiphub.Guard.d(new byte[]{33,7,97,64,-65}, 19), com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76,-85,-118}, 31) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-97,-82,88,127,13}, 204).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{34,6,101}, 23), com.pp.gossiphub.Guard.d(new byte[]{-125,-31,-64,63}, 178), com.pp.gossiphub.Guard.d(new byte[]{11,109,76,-85}, 62), com.pp.gossiphub.Guard.d(new byte[]{5,99,66,-95,-128}, 52), com.pp.gossiphub.Guard.d(new byte[]{32,4,99,66,-95}, 21), com.pp.gossiphub.Guard.d(new byte[]{-31,-33,62,29,124,91}, 208) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-110,-80,95}, 190).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-60,35,2}, 213), com.pp.gossiphub.Guard.d(new byte[]{-93,-123,-28,-61}, 150), com.pp.gossiphub.Guard.d(new byte[]{25,127,89,-72,-105}, 43), com.pp.gossiphub.Guard.d(new byte[]{-30,-62,33,0,127,94}, 211), com.pp.gossiphub.Guard.d(new byte[]{110,74,-87,-120,-25,-58}, 91), com.pp.gossiphub.Guard.d(new byte[]{-126,-30,-63,32,31,126,93}, 179) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{20,15,110}, 32), com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64}, 147), com.pp.gossiphub.Guard.d(new byte[]{-16,-48,-49,46,13}, 193), com.pp.gossiphub.Guard.d(new byte[]{23,117,84,-77,-110,-15}, 38), com.pp.gossiphub.Guard.d(new byte[]{-99,-9,-42,53,20,115}, 168), com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32,-33,62,29,124}, 146) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{91,-71,-104}, 106), com.pp.gossiphub.Guard.d(new byte[]{-12,-42,53}, 199), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51}, 191), com.pp.gossiphub.Guard.d(new byte[]{121,102,71}, 64), com.pp.gossiphub.Guard.d(new byte[]{-84,-120,-25,-58}, 153), com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58,25}, 173) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-120,-89}, 134).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-18,-115,-86}, 169).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{60,-54,-8,-120,-96}, 112).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{76,123,15,42,-34}, 31).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-20,-123,-91,76}, 171).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-127,-96,73}, 198).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{33,-55,-3,-113,-91}, 109).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{16,39,-45,-10,-6}, 67).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-127,-87,93,111,5}, 205).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,-85,91,105,7,74,-95,-27,-122,-66,37}, 207) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{110,52,21,-9,-44,-67,-43,88,69,124}, 59)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{56,-47,-15,-104}, 127).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{30,51,-46,-12,-118}, 93));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-64,-65,-126,116,12,8,5,-32,-58,-76}, 145)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-5,-112,-71,84,100,28,78,-94,-116,-118,-89,68,103}, 149));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{8,24,-9,-54,-68,-60,81,77,34,11,26,-22,-50}, 73)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{29,50,-43,-11,-119,-39,55,23,21,52,-57,-5}, 94));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{20,4,-29,-34,-88,-48,76,65,36,2,-8}, 85)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-20,-122,-94,84,98,29}, 169).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-118,-69,81,28,23,63,-49,-3,-101}, 192));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-121,-107,116,79,59,65,-58,-22,-37,-79}, 198)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-43,-10,-117,-93,54,26,116,32,-47,-2,-126,-86}, 123));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-123,-109,114,77,57,127,60,-14,-45,-88,-114}, 196)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-42,-1,-125,-86}, 145).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-110,-76,92,106,119,53,-38,-3,-99,-95}, 188));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{55,-27,-60,-65,-117,49,115,32,7,-29,-33}, 118)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-111,-67,87,99,23,54}, 212).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-50,-9,-6,-116,-35,79,110,8,62,-35}, 98));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-22,-70,-103,100,94,102,54,-15,-47,-91,-124}, 171)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{103,17,59,-47,-12,-16,-2,-70,89,118,9}, 36));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{117,35,2,-3,-55,-17,-87,104,65,56}, 52)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{4,41,-52,-22,-112}, 71));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-56,-40,-73,-118,124,4,0,13,-24,-50,-52}, 137)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{27,51,-39,-23,-99,-96}, 94).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{6,60,-38,-32,-14,-34,48,99,7,59,-55,-8}, 86));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{127,45,12,-9,-61,-7,-76,126,64,48,7}, 62)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-3,-111,-78,79,111,31,43,-53}, 191));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{26,10,-23,-44,-82,-42,87,91,60,1,-27,-43,-67,-99}, 91)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{81,126,25,33,-35}, 18));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-55,-67,-61,65,78,41,49,13}, 72)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{17,61,-41,-29,-105,-74}, 84).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-93,87,120,29,61,-45}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-2,-82,-115,112,66,122,42,-20,-42,-69,-100,122,82}, 191)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{106,9,38,-39}, 45));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{101,51,18,-19,-39,-97,-103,-104,113,72}, 36)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-50,-25,-117,-94,37,11,99,33,-50,-23,-15,-115}, 137));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-109,-127,96,67,55,77,-49,-60,-93,-121,123}, 210)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-3,-105,-93,87,118}, 148).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{92,118,18,36,-46,-19}, 25));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{43,-7,-40,-85,-97,37,97,45,7,-13,-57,-58}, 106)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-79,72}, 190));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,92,95,52,11}, 97)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-35,-10,-108,-77}, 154).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-23,-122,-95,73,117}, 170));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-120,48,108,33,4,-30,-40}, 117)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-15,-101,-81,91,98}, 160).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{104,5,42,-55,-123,-21,-61,71,111,5,13,57,-60}, 41));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-62,-46,-79,-116,-122,62,124,49,22,-11}, 131)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{83,118,31,34}, 20));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{45,-5,-38,-91,-111,39,97,32,9,-16}, 108)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{109,2,37,-59,-7}, 46));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-55,-67,-61,65,78,41,49,13}, 72)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{24,47,-37,-2,-126}, 75).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-118,-68,91,105,107,76,-87,-22,-120,-89,87,96,99,33,-50,-23,-15,-2,-65,83,116,9,45}, 176));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{89,71,38,25,-19,-109,-127,-108,98,89,43}, 24)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{96,3,40}, 39).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-52,-17,-124,-69,39,14,22,37,-59,-25,-31,-36,-62,42,13,108,82}, 139));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-114,-98,125,64,50,74,-50,-51,-86,-107}, 207)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-64,-24,-98,-84,83,9,96,52,-57,-29,-127,-61,62,28,115,111,78,-76}, 111));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-16,-96,-97,98,84,108,46,-28,-52,-70,-128,127}, 177)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-105,-91,-77}, 131).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-112,-121,115,65}, 199) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode()) ? com.pp.gossiphub.Guard.d(new byte[]{52,-14,-60,-93,-122}, 103) : com.pp.gossiphub.Guard.d(new byte[]{22,28,-18,-46,-70}, 90));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125}, 146) : com.pp.gossiphub.Guard.d(new byte[]{-99,-127,110,71,46,30,-6}, 207);
            color = com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{114,27,63,-42}, 53).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-2,-105,-69,82}, 185).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-32,-83,-120,110,108}, 163); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-103,-87,93,96}, 158).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{12,28,-19,-53}, 74); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-40,-42,-73,-124,98}, 154); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-127,-88}, 143).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{34,-17,-10,-48,-82}, 97); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{122,61,21,-31,-64}, 41); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-112,-109,120,71}, 215); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{116,57,28,-6,-64}, 55); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-22,-128,-88,94,108,19}, 175).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{117,45,13,-15,-127,-17,-1,-78,116,74,62,9}, 37); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-65,-100,122,72,62,24}, 146); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-11,-70,-99,125,65}, 182); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{25,53,-33,-21,-97,-82}, 92).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-10,-80,-126,111,72,46,62}, 165); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-124,-121,108,83}, 195); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-127,-88}, 143).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-60,-55,-84,-118,112}, 135); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{12,6,-30,-44,-94,-99}, 73); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{95,82,59,6}, 24); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-115,109,81}, 166); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-126,-75,93,120,8}, 209).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{50,-27,-19,-56,-72,-36,88,85,48,22}, 97); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{14,45,-54}, 73).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{61,-4,-43,-92}, 122); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-108,-98,106,92,42,21}, 209); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-85,-113,115}, 132); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{27,62,-41}, 92).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-108,-105,124,67}, 211); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-9,-65,-107,125,73,52}, 178); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,-50,-20,-5}, 98), com.pp.gossiphub.Guard.d(new byte[]{-11,-70,-99,125,65}, 182) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{112,19,56}, 55), com.pp.gossiphub.Guard.d(new byte[]{100,58,23,-8,-41,-91,-125}, 54) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{51,-37,-21,-103,-73}, 127), com.pp.gossiphub.Guard.d(new byte[]{-123,-127,117,84,55}, 214) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-105,-96,66,105}, 208), com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58}, 57) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87), com.pp.gossiphub.Guard.d(new byte[]{-59,-41,-92,-116}, 131) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,-60,-19}, 98), com.pp.gossiphub.Guard.d(new byte[]{12,2,-29,-40,-66}, 78) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,0,50,-58,-18}, 38), com.pp.gossiphub.Guard.d(new byte[]{-39,-47,-91,-105,125}, 149) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30), com.pp.gossiphub.Guard.d(new byte[]{125,50,21,-11,-55}, 62) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-99,-91,81,108}, 154), com.pp.gossiphub.Guard.d(new byte[]{50,-11,-19,-39,-72}, 97) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,35,-56}, 71), com.pp.gossiphub.Guard.d(new byte[]{45,-20,-59,-76}, 106) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{5,45,-47,-29,-119}, 73), com.pp.gossiphub.Guard.d(new byte[]{-97,-105,103,85,35}, 211) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64), com.pp.gossiphub.Guard.d(new byte[]{-118,-121,110,72,54}, 201) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-46,-8,-112,-90,84,107}, 151), com.pp.gossiphub.Guard.d(new byte[]{-109,-117,111,83,31,113,93,-48,-46,-84,-100,107}, 195) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{92,127,20}, 27), com.pp.gossiphub.Guard.d(new byte[]{-30,-48,-79,-114,104,94,40,10}, 160) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-102,-80,66,118,30}, 214), com.pp.gossiphub.Guard.d(new byte[]{51,11,-1,-38,-71}, 96) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214), com.pp.gossiphub.Guard.d(new byte[]{60,-15,-44,-78,-120}, 127) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-120,-94,78,120,14,49}, 205), com.pp.gossiphub.Guard.d(new byte[]{73,77,57,26,-1,-37,-75}, 26) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182), com.pp.gossiphub.Guard.d(new byte[]{5,4,-19,-20}, 66) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72}, 120), com.pp.gossiphub.Guard.d(new byte[]{1,5,-15,-56,-85}, 82) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{114,27,63,-42}, 53), com.pp.gossiphub.Guard.d(new byte[]{49,-2,-39,-95,-99}, 114) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{107,3,41,-39,-19,-112}, 46), com.pp.gossiphub.Guard.d(new byte[]{55,-1,-43,-67,-119,116}, 114) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-44,-3}, 114), com.pp.gossiphub.Guard.d(new byte[]{-106,-107,98,93}, 209) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,22,36,-44,-4}, 52), com.pp.gossiphub.Guard.d(new byte[]{-7,-84,-102,110}, 174) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104), com.pp.gossiphub.Guard.d(new byte[]{-119,-122,97,73,53}, 202) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,-58,-30,-108,-94,93}, 105), com.pp.gossiphub.Guard.d(new byte[]{-127,-78,-109,114,28,116,90,-36,-42,-78,-124,114,77}, 192) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{55,-54,-29}, 112), com.pp.gossiphub.Guard.d(new byte[]{80,83,56,7}, 23) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,23,39,-43,-29}, 51), com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-90,-127,96}, 137) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-22,-128,-88,94,108,19}, 175), com.pp.gossiphub.Guard.d(new byte[]{-106,-100,116,66,40,23}, 211) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{99,12,46,-59}, 36), com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122}, 121) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-16,-122,-91,87}, 150), com.pp.gossiphub.Guard.d(new byte[]{22,1,-15,-44,-92,-64,-68,113,84,50}, 69) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-97,-78,91}, 216), com.pp.gossiphub.Guard.d(new byte[]{125,60,21,-28}, 58) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{8,38,-44,-28,-116}, 68), com.pp.gossiphub.Guard.d(new byte[]{47,-25,-41,-91,-77}, 99) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106}, 117), com.pp.gossiphub.Guard.d(new byte[]{12,1,-28,-62,-72}, 79) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,25,51,-57,-13,-118}, 56), com.pp.gossiphub.Guard.d(new byte[]{91,83,57,9,-3,-64}, 30) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,125,26}, 25), com.pp.gossiphub.Guard.d(new byte[]{46,-19,-54,-75}, 105) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-117,-93,83,97,15}, 199), com.pp.gossiphub.Guard.d(new byte[]{34,-24,-38,-82,-122}, 110) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-110,122,80,55,7,-9,-43}, 216));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-35,-68,-76,102,65,56,56,-22,-52,-89}, 173), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{68,34,16,-11,-33,-90,-103,79,71,39,9,-23,-12,-88,-100,106,69,42,0}, 55), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-21,-85,-123,100,122,80,124,92,123,28,86,24,-79,-79,117,-108,53,0,49,87,-124,-50,-21,-5,107,13,66,8,-95,-106,101,-124,37,62,33,70,65,-2,-102,-61,-101,60,46,56,81,-88,-43,-13,-20,-78,81,119,69,35,-51,-21,-64,-86,73,110,75,-26,-125,-6,-125,36,17,-32,63,88,-126,-36,-4,-9,121,30,120,22,-77,-118,-77,-44,59,-112,47,72,-104,-52,-19,-38,105,14,117,6,-94,-93,99,-126,39,11,95,120,66,-4,-99,-22,-103,63,48,-10,21,-78,-75,-78,-41,40,79,104,65,-20,-116,-51}, 163)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,75,95,58,1,-49,-61,-89,-114}, 214), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-53,-83,-123,110,72,26,16,-26,-50,-92,-121,-115,127,80}, 170), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-38,-72,-126}, 184))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-65,-126,97,68,32,72,-66,-97,-69,-64,96,73,100}, 215))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{65,60,19,-10,-42,-2,-52,45,85,110,50,27,-78}, 41).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-36,-7,-74,-104,123,92,59,26,-6,-42,-85,-60,36}, 156);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{16,-29,-62,-91,-121,41,29,126,4,-95,-61,-88,-61}, 120) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-71,-123,125,73,51,15,-22,-54}, 203), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{17,-19,-43,-95,-85,-105,114,82,2}, 99), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{13,-2,-35,-73,-97,65}, 126), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-79,-126,97,115,91,4}, 194), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-93,-97,123,79,57,5,-28,-60,-112}, 209), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{20,-27,-60,-88,-122,90}, 103), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-14,-61,-34,-78,-104,69}, 129), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-125,-123,-108,105,123,91}, 163)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-97,-110,100,74,104,38,-22,-55}, 204),
                com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-104,123,81,48,6,-30,-112,-69,-127,45}, 184) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-93,-50,-88,-106,-102,62,111,29,54,-70,-97,-8,-112,119,88,49,83,-31,-48,-90,-118,125,13,45,30,-2,-58,-91,-122,114,76,39,2,-18,-51,-71,-1,28,-99,-88,123,0,-4,-54,-72,-42,120,85,61,7,-16,-36,-17,-99,110,77,37,74,-25,-51,-94,-126,96,64,109}, 131));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58,-12,-43,50,99,63,12,-27,-56,-72,-104}, 57),
                    com.pp.gossiphub.Guard.d(new byte[]{29,5,-24,-63,-23,-85,104,79,43,23,-93,-51,-77,-64,-83,113,94,55,30,-18,-54,-8,-111,100,90,57,83,-26,-39,-75,-49,106,95,35,27,-18,-58,-65,-119,42,5,33,13,-10,-60,-78,-1,-97,115,69,123,12,-8,-44,-94,-109,53,85,61,22,-79,-60,-82,-98,45,109,59,26,-27,-47,-25,-119,119,4,15,13,-30,-53,-97,-120,-100,112,78,63,87}, 77));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{118,48,2,-27,-60,-32,-99,-121,109,93,40,9,-71,-112,-102,-105,109,20,31,4,-65,-112,-3,-37,61,5}, 37),
                    com.pp.gossiphub.Guard.d(new byte[]{70,81,63,23,-14,-60,-17,-67,121,77,44,15,-87,-50,-75,-119,104,4,55,10,-28,-128,-37,-84,-110,108,95,53,14,-10,-101,-10,-112,122,71,55,3,-80,-37,-81,-97,107,78,62,73,-5,-45,-89,-126,97,3,106,80,-83,-83,-117,-19,-43,59,91,55,28,-73,-62,-76,-124,51,103,63,28,-32,-51,-90,-52,71,92,103}, 21));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{61,-18,-50,-74,-43,81,95,39,17,-77,-108,-15,-93,127,75,40,8}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{97,53,3,-78,-16,-91,-101,97,0,10,2,-8,-52,-24,-109,105,5,55,23,-29,-45,-76,-1,-116,124,76,50,30,-71,-39,-94,-126,122,20,53,27,-29,-43,-31,-50,89,77,59,74,-38,-40,-94,-125,97,4,55,13,-95,-45,-56,-73,-119,127,83,122,42,-7,-47,-77,-43,60,4,96,65,-3,-36,-25,-51,35,11,12,8,-5,-45,-26,-51,48,17,114,12,-13,-74,-98,-14,-36,79,79,43,26,-8,-106,-3,-59,43,2,60,3,-90,-128}, 53));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-125,-80,-105,115,79,119,90,-33,-51,-78,-102,53,18,115,48,-2,-33,-68,-102}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-65,-128,125,72,108,40,-27,-64,-90,-108,42,5,2,22,-25,-51,-32,-80,-116,61,126,52,21,-22,-52,-9,-112,103,91,62,82,-27,-40,-86,-50,105,94,36,26,-19,-57,-80,-120,37,69,45,6,-95,-44,-34,-82,-35,93,75,42,21,-31,-105,-71,-121,52,127,61,18,-5,-113,-104,-116,96,94,47,73,-18,-56,-76,-59,109,77,36,8,-18,-10,-54,-72,-36,115,85,53,28,-71}, 146));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-6,-80,-126,118,94,113,50,-10,-34,-84,-97,120,10,97,37,-26,-34,-27,-88,117,12,97,81,79,-82,-108}, 182),
                    com.pp.gossiphub.Guard.d(new byte[]{109,56,16,-2,-39,-83,-40,91,83,35,17,-1,-98,-15,-107,97,90,40,30,-85,-34,-88,-102,96,67,49,68,-17,-57,-73,-123,-109,62,21,109,86,-85,-119,-24,-34,54,84,58,23,-78,-59,-79,-97,46,120,34,7,-27,-54,-93,-57,74,83,106,67,-53,-49,-74,-66,-110,116,88,123,22,-4,-50,-78,-102,102,20,49,23,-24,-33,-95,-118,45,29,123,90,-87,-55,-75,-125,37,70,47,13,-30,-53,-38,-70,-45}, 62));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-54,-78,-47,95,72,48,14,-14,-106,-13,-44,81,93,62,3,-5,-114,-116,-128,103}, 128),
                    com.pp.gossiphub.Guard.d(new byte[]{77,68,51,85,-42,-36,-67,-126,100,15,15,1,-32,-117,-91,-121,40,107,35,19,-31,-49,-30,-116,111,123,91,125,8,-12,-102,-85,-99,113,95,57,24,-77,-45,-67,-100,47,93,57,13,-1,-39,-23,-119,115,6,42,10,-32,-57,-19,-64,-112,108,29,40,20,-3,-34,-76,-110,54,116,33,7,-3,-100,-108,-99,103,91,41,75,-95,-119,-101,-105,99,64,32,77}, 24));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{106,39,14,-24,-42,-24,-61,81,84,50,56,27,-67,-102,-5,-67,124,85,36}, 41),
                    com.pp.gossiphub.Guard.d(new byte[]{24,14,-27,-50,-28,-123,112,78,45,127,10,-11,-39,-5,-98,107,87,39,18,-6,-61,-67,-34,49,85,33,26,-24,-34,-21,-117,103,81,103,7,-24,-53,-74,-116,117,0,80,44,93,-20,-55,-65,-118,125,67,122,85,-11,-35,-74,-47,100,78,62,77,-51,-37,-70,-123,113,7,41,23,-92,-17,-83,-126,107,63,104,60,16,-18,-33,-9}, 72));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-118,-128,114,70,46,65,-62,-26,-50,-68,-113,104,26,113,53,-10,-50,-11,-72,101,28,113,66,-65,-98,-28}, 198),
                    com.pp.gossiphub.Guard.d(new byte[]{-11,-96,-120,102,65,53,64,51,-5,-53,-71,-105,54,25,61,25,-30,-48,-90,-45,126,84,38,10,-30,-115,-28,-38,39,27,120,87,-81,-123,-91,-115,102,1,52,62,14,-67,-23,-75,-106,118,91,60,86,-39,-62,-3,-46,68,94,60,27,-3,-36,-92,-104,125,77,35,70,-19,-51,-92,-118,33,76,90,40,24,-16,-56,-6,-104,106,82,118,23,-8,-36,-79,-102,117,75,110,30,-19,-51,-81,-123,113,9}, 166));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{1,42,10,-14,-111,-113,-101,105,24,113,86,-58,-60,-74,-105,117}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{114,36,20,-93,-29,-76,-108,-112,51,105,61,11,-70,-51,-73,-41,119,64,32,28,-1,-48,-92,-118,46,89,45,27,-7,-119,-87,-119,98,5,55,20,-21,-43,-93,-73,-34,78,93,61,31,-71,-105,-9,-80,116,71,39,82,-66,-112,-101,-101,127,78,36,74,-6,-40,-94,-125,97,4,34,12,-8,-44,-42,-77,-104,50}, 38));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-110,-97,102,64,62,64,-85,-6,-96,-122,116,6,99,68,-63,-51,-82,-109,-117,123,79,47}, 209),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-28,-49,-96,-54,74,71,46,8,-10,-120,-29,-78,104,78,76,126,82,-68,-9,-77,-113,125,68,118,26,-26,-109,-112,-98,127,92,58,8,-2,-40,-22,-113,122,72,43,69,-32,-47,-83,-111,100,112,73,51,92,-67,-102,-83,-103,103,22,20,4,-29,-34,-88,-48,96,92,109,32,-28,-55,-94,-56,81,71,41,17,-26,-116}, 110));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{36,-30,-44,-77,-106,50,115,41,31,-17,-34,-65,-53,34,100,41,31,-90,-23,-78,-51,34,19,117,111,87}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{-64,-41,-67,-107,108,90,109,63,-1,-53,-82,-115,43,6,32,10,-9,-57,-77,-64,-117,127,79,59,30,-18,-103,-85,-125,119,82,49,83,-70,-128,-3,-35,59,29,101,75,-21,-57,-84,-57,114,68,52,67,-41,-49,-84,-80,-99,118,28,23,12,-73}, 147));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{20,1,-25,-35,-4,-92,110,94,109,74,-85,-7,-71,-115,98,66}, 85),
                    com.pp.gossiphub.Guard.d(new byte[]{123,47,29,-84,-22,-65,-99,103,10,18,4,-12,-125,-74,-114,32,126,75,41,19,-10,-37,-83,-99,55,66,52,4,-32,-110,-80,-98,107,14,62,27,-30,-34,-86,-128,39,117,36,2,-26,-126,-18,-64,-71,127,78,40,91,-75,-103,-116,-126,100,87,59,83,-31,-63,-75,-118,106,13,45,5,-13,-35,-95,-118,99,11}, 47));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-9,-68,-101,127,67,99,78,-34,-40,-86,-121,96,70,38,70,-93,-124,-124,-121,108,83}, 180),
                    com.pp.gossiphub.Guard.d(new byte[]{73,81,52,29,-75,-9,-68,-101,127,67,99,78,-34,-40,-86,-121,96,70,38,70,-22,-42,-29,-91,100,77,76,126,27,-18,-44,-73,-39,124,69,57,5,-16,-36,-91,-97,48,9,110,25,-19,-37,-22,-88,120,87,42,28,-92,-52,-80,-63,76,112,93,54,92,-51,-37,-75,-115,114,24}, 25));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-45,-21,-33,-70,-103,59,120,32,8,-10,-59,-90,-44,59,127,48,8,-81,-30,-69,-62,43,24,124,88,-82}, 128),
                    com.pp.gossiphub.Guard.d(new byte[]{-64,-41,-67,-107,108,90,109,63,-1,-53,-82,-115,43,6,32,10,-9,-57,-77,-64,-117,127,79,59,30,-18,-103,-85,-125,119,82,49,83,-70,-128,-3,-35,59,29,101,75,-21,-57,-84,-57,114,68,52,67,-41,-49,-84,-80,-99,118,28,23,12,-73}, 147));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{104,61,19,-23,-120,-112,-126,114,1,102,127,45,-19,-39,-66,-98}, 41),
                    com.pp.gossiphub.Guard.d(new byte[]{108,54,6,-75,-11,-90,-122,126,29,27,15,-3,-116,-65,-123,41,73,50,18,-22,-55,-94,-106,100,0,75,63,13,-17,-101,-69,-105,124,23,37,2,-3,-57,-79,-103,48,124,47,11,-23,-117,-27,-55,78,70,53,17,-92,-116,-30,-75,117,109,92,50,92,-24,-54,-68,-99,115,22,52,26,-22,-58,-72,-99,106,0}, 56));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-127,-114,105,113,77,113,92,-34,-44,-68,-118,112,79,117,82,-77,-11,-76,-99,124}, 194),
                    com.pp.gossiphub.Guard.d(new byte[]{65,89,44,5,-83,-17,-92,-125,103,91,107,70,-64,-54,-90,-112,102,89,31,49,15,-68,-4,-65,-108,107,23,48,7,-5,-34,-14,-107,98,64,62,9,-29,-36,-92,-55,46,7,50,4,-12,-125,-125,-111,112,115,71,125,19,-23,-102,-107,-105,116,93,117,34,-14,-34,-92,-107,33}, 17));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{4,19,-25,-43,-17,-84,116,92,42,25,-6,-120,-17,-85,100,92,99,46,-9,-114,-97,-20,-56,44,18}, 83),
                    com.pp.gossiphub.Guard.d(new byte[]{124,43,1,-23,-56,-66,-55,95,70,48,0,-88,-125,-89,-113,116,122,76,125,8,-6,-56,-66,-99,99,22,34,21,-27,-41,-15,-40,62,3,127,89,-69,-125,-23,-119,105,66,101,16,-30,-46,-31,-75,-111,114,82,63,16,-70,-11,-82,-39}, 47));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-117,-100,124,72,107,49,-27,-45,-30,-57,32,76,78,56,25,-1}, 202),
                    com.pp.gossiphub.Guard.d(new byte[]{-13,-89,-107,36,98,55,21,-17,-78,-22,-68,-116,59,78,54,88,-10,-61,-95,-101,126,83,37,21,-81,-38,-84,-100,120,10,40,6,-29,-122,-74,-109,106,86,34,8,95,-51,-36,-70,-98,58,22,120,49,-9,-58,-96,-45,61,17,4,26,-4,-49,-93,-53,121,89,45,2,-30,-123,-91,-115,123,85,41,50,27,-77}, 167));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{121,54,17,-7,-59,-7,-44,82,95,60,31,-81,-120,-19,-85,110,71,58}, 58),
                    com.pp.gossiphub.Guard.d(new byte[]{-18,-76,-97,112,26,26,23,-2,-40,-90,-40,51,115,60,29,-32,-114,-30,-52,78,68,44,26,-32,-33,-27,-117,113,2,6,5,18,-19,-99,-70,-119,117,84,120,19,-28,-38,-92,-105,125,70,62,79,-88,-115,-72,-118,122,9,9,23,-10,-55,-67,-61,109,83,96,19,17,-2,-41,-5,-84,120,84,34,19,-69}, 190));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{99,59,15,-22,-55,-21,-88,112,88,38,21,-10,-124,-21,-81,96,88,31,18,11,-78,-101,-24,-52,40,30}, 48),
                    com.pp.gossiphub.Guard.d(new byte[]{111,62,22,-4,-37,-93,-42,70,64,50,21,-12,-100,-17,-117,99,88,46,24,-87,-36,-90,-108,98,65,55,66,-14,-44,-34,-71,-104,60,19,107,84,-86,-126,-26,-36,52,82,60,21,-80,-37,-81,-99,44,126,36,5,-25,-60,-83,-59,72,85,108}, 60));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-60,-47,-73,-115,44,116,94,46,93,-70,-101,-119,-119,125,82,50}, 133),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-87,-105,38,100,49,23,-19,-116,-108,-66,-114,61,72,52,90,-8,-51,-93,-103,120,85,39,23,-79,-60,-82,-98,126,12,42,4,-19,-120,-76,-111,108,80,32,10,-95,-13,-34,-72,-104,60,20,122,63,-7,-60,-94,-43,59,19,6,4,-30,-51,-95,-51,127,91,47,12,-20,-121,-89,-117,125,87,43,12,-27,-79}, 169));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{56,-14,-34,-88,-98,97,27,118,54,-5,-38,-68,-126,48,9,110,42,-23,-58,-71}, 125),
                    com.pp.gossiphub.Guard.d(new byte[]{103,48,16,-20,-113,-78,-103,-111,125,78,124,20,-12,-103,-70,-104,119,71,48,93,-78,-31,-71,-116,101,13,42,25,-27,-60,-24,-125,116,74,52,7,-19,-42,-82,-1,-40,61,72,58,10,-71,-7,-89,-122,121,77,115,29,-29,-112,-125,-127,110,71,107,60,-24,-60,-78,-125,43,4,107,35,-17,-44,-42,-13,-65,125,85,122,13,-15,-57,-20,-43,83,86,63,2,-80,-109,-13,-51,56,27,122,69,-88,-30,-88,-128,118,68,59,65,-68,-94,-98,-18,-52,43,19,119}, 38));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-23,-68,-118,97,83,117,82,-77,-16,-66,-111,125,74,109,47,-28,-61,-89,-56,69,73,42,23,-9}, 186),
                    com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-65,-105,114,68,111,61,-24,-34,-67,-113,41,107,40,15,-21,-120,-29,-121,111,84,90,44,93,-83,-117,-22,-55,40,23,126,26,-26,-109,-77,-97,105,15,45,24,-1,-33,-91,-124,40,68,41,12,-22,-125,-76,-128,108,106,91,116,92,-67,-102,-83,-103,103,22,20,4,-29,-34,-88,-48,92,75,63,26,-18,-124,-23,-83,113,67,55,29,-93,-63,-76,-109,-117,113,80,57,9,-70,-22,-67,-123,96,80,116,3,-13,-56,-93,-49,97,88,56,75,-13,-58,-67,-107,38,81,37,17,-27,-60,-76,-1,-99,114,85,53,9,-71,-98,-9,-108,122,85,33,22,-79,-45,-96,-121,99,12,47,24,-26,-40,-76,-58,103,75,44,17,-11,-128,-53,-79,-35,55,14,106,73,-71}, 149));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{26,16,-30,-42,-66,-47,82,86,62,12,-1,-40,-22,-63,69,70,62,69,-56,-43,-20,-63,50,47,14,116}, 86),
                    com.pp.gossiphub.Guard.d(new byte[]{-106,-127,111,71,34,20,95,-46,-40,-86,-98,118,25,49,25,-74,-47,-90,-100,98,85,63,24,-32,-127,-20,-114,100,93,45,21,-90,-47,-91,-111,101,68,52,127,18,-8,-54,-66,-106,57,16,102,91,-89,-124,-29,-37,49,81,33,10,-83,-40,-86,-102,41,125,41,10,-22,-57,-88,-62,77,86,17}, 197));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{106,3,73,-55,-46,-78,-118,36,115,46,0,-7,-65,-104,-3,-81,107,95,60,28}, 43),
                    com.pp.gossiphub.Guard.d(new byte[]{-127,-107,99,18,16,57,-81,-17,-72,-104,100,10,25,4,-26,-33,-27,-52,119,87,51,14,12,-66,-6,-82,-98,127,87,120,0,-2,-48,-70,-45,83,120,112,32,-64,-124,-20,-97,101,9,43,21,-25,-61,-80,-61,36,1,51,58,12,-21,-39,-5,-107,107,92,50,4,-26,-108,-78,-121,101,95,34,15,-7,-59,-88,-117,101,68,62,72,-91,-9,-77,-121,100,68,31,61,4,-1,-41,-65,-118,56,100,55,19,-15,-109,-6,-58,34,31,35,30,-91,-117,-27,-55,78,70,53,17,-92,-117,-10,-45,48,114,77,116,92,-76,-102,-115,-115,101,84,58,84,-69,-125,-23,-64,98,93,100,66}, 213));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{33,-16,-58,-86,-50,79,77,40,1,-4,-40,-25,-64,37,118,38,17,-11,-49,-51,-69}, 114),
                com.pp.gossiphub.Guard.d(new byte[]{78,73,60,88,-43,-41,-74,-97,102,66,113,35,-18,-40,-88,-52,100,68,105,28,-17,-61,-27,-123,115,82,102,19,95,-7,-36,-79,-98,58,73,57,16,-13,-107,-74,-106,116,94,34,10,-82,-49,-91,-116,42,76,44,14,-14,-42,-28,-112,109,1,57,48,11,-67,-33,-70,-108,57,74,50,5,-31,-37,-95,-105,49,89,33,78,-68,-116,-65,-117,121,8,38,8,-4,-48,-86,-113,100,14}, 27));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-46,-5,-97,-74}, 149).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-61,-26,-113}, 132).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{93,117,25,43,-63}, 17).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-21,-97,-70,78}, 143).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-28,-115,-83,68}, 163).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{86,117,2}, 17).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{8,63,-53,-18,-110}, 91).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-24,-122,-76,68,108}, 164).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{28,42,-40,-24,-128}, 80).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-51,-82,-109,-117,62,124,48,23}, 131)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{27,25,-10,-33,-13,-67,95}, 87)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{37,-25,-60,-83,-59,82,66,46,20,-27}, 105)));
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
            com.pp.gossiphub.Guard.d(new byte[]{102,27,-2,-43,-79,-127,110,13,35,9,17,-79,-50,-87}, 73), com.pp.gossiphub.Guard.d(new byte[]{3,56,19,-6,-36,-94,-117,42,92,33,11,-17,-113,-52,-85}, 44), com.pp.gossiphub.Guard.d(new byte[]{-94,-33,-87,-125,103,7,52,19}, 141), com.pp.gossiphub.Guard.d(new byte[]{91,-32,-57,-2,-110,102,64,98,31,-2}, 116),
            com.pp.gossiphub.Guard.d(new byte[]{-25,-111,99,75,32,12,-16,-114,-94,-74,-112,50,79,46}, 200), com.pp.gossiphub.Guard.d(new byte[]{116,30,-8,-52,-74,-39,116,80,49,93,-6,-61,-70,-63,111,69,37,69,-6,-35}, 91), com.pp.gossiphub.Guard.d(new byte[]{24,50,20,-32,-46,-3,-112,116,77,97,12,-4,-124,-88,-128,102,8,53,16}, 55)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-34,-71}, 173);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{47,10,-32,-56,-26,-56,54,19,114,65,-66,-65,-111,-83,-114,116,89,118}, 74) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{106,11,-20,-49,-98,-109,-100,113,79,57,36,-5,-35,-78,-41,36,11,123,23,-9,-57,-1,-127,123,65,32,80,-86,-52,-85,-113,105,5,117,86,-78,-127,-2,-1,-47,109,78,52,25,-74,-100,-13,-39,122,91,62,45,-30,-45,-96,-100,104,115,42,14,-29,-120,-11,-40,42,64,38,20,-82,-50,-54,-78,-111,22}, 69);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{30,48,-38,-23,-118,-88,86,98,29,73}, 93) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-115,-29,-104,115,90,60,2,-21,-118,-90,-118,108,14,33,47,14,-62,-52,-87,-107,122,93,36,5,-75,-101,-96,-117,98,68,42,3,-94,-50,-94,-124,41}, 173) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{66,98,19,89,-85}, 23)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-105,-90,86,102,1,18,59,-31}, 196) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{11,61,-36,-26,-123,-83,14}, 74));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{13,63,-34,-24,-117,-81}, 76).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-53,-23,-102,-42,34}, 158)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{111,13,62,-70,-114}, 58));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{5,59,-56,-128,-12}, 80)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-37,-30,-110,-94,69,110,7,29}, 136) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-124,-80,87,99,2,40,117}, 197));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{51,-59,-28,-114,-83,69}, 114).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{62,-34,-17,-27,-33}, 107)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-32,-88,-119,111,10,27,7,-24,-46,-27,-117,113,2,23,9,13,-22,-56,-67,-105,58,116,57,4,-30,-48,-90,-45,58,99,63,0,-6,-115,-125,-91,35,7}, 174))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{33,-38,-25,-103,-26}, 112));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-95,-114,110,113,91,62,8,-14,-44,-66,-42,57,24}, 132)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{14,13}, 82), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-95,-3,-72,-107,114}, 155)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{123,10,35,-35}, 44), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,-110,123,69,57,1,-23,-115,-86,-124,120,9}, 212) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-121,-78,-118,36,69,43,15,-23,-20,-42,-3,-112,116,91,61,17,-7,-47,-5,-38,61}, 167));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{111,25,56,-54,-23,-127}, 46));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{67,117,14,42,-44}, 17), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-90,-119,99,70,48,6,-26,-127,34,95,92,61,125,46,14,-10,-107,-124,-113,123,87,58,28,-10,-112,-93,-121,123,73,107,14,-24,-36,-90,-56,43,10}, 138));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-20}, 139).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{3,11,-16,-58,-80,-63,103,126,83,56,92,-7,-43,-72,-118,115,22,51,29,-31,-63,-91,-36,47,90,37,9,-27,-118,-67,-119,119,6,22,29,-19,-63,-31,-95,-109,114,19}, 70));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{46,-60,-10,-6,-110}, 98).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{87,127,15,61,-37,-106,-3,-71,82,106,113}, 27) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-68,-118,96,71,37,64,95,124,61,126,-37,58,122,55,30,-8,-58,-18,-45}, 166) + cn + com.pp.gossiphub.Guard.d(new byte[]{-74,-107,-88,-45,50,125,38,65}, 150) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{30,14,-21,-51,-79,-57,-28,-91,-26,67,-47,-60,-84,-70,-99,105,28,24,21,-16,-42,-92,-42,58,20,1,29,-14,-37,-86,-102,126,12,100,74,-38,-36,-90,-127,96,4,101,66,-64,-48,-49,-78,-124}, 76));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-102,-111,105,69,32,0,-93,-118,-126,-113,-106,112,78,124}, 201) + cn + com.pp.gossiphub.Guard.d(new byte[]{28,-71,-6,59,-104,-101,-128,59}, 60) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-69,-113,99,122,90,125,92,121,58,123,-40,55,117,58,29,-3,-63,-21,-48}, 163) + cn + com.pp.gossiphub.Guard.d(new byte[]{64,95,-30,-99,-4,-67,111,92,52,77,-74}, 96) + en + com.pp.gossiphub.Guard.d(new byte[]{29,124,7,-70,-103,-108,-127,56}, 61) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-52,-87,-125,127,5,-90,-29,32,-127,-109,-70,-110,120,95,47,90,-38,-41,-66,-104,102,20,124,82,-41,-59,-86,-126,45,3,107,40,-26,-57,-76,-110,37,11,99,46,-28,-42,-38,-78,-35,58,27,27,9,-24,-37,-81}, 138));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-9,-86,97,89,53,16,-16,-109,-111,-103,113,64,61,77,-49,-39,-65,-128,123,66,52}, 94)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{15,2,-12,-38,-67,-109,54,21,-74,-13,48,-111,-16,-84,97,68,34,24,-80,-119}, 92) + cn + com.pp.gossiphub.Guard.d(new byte[]{101,68,-1,-126,-31,-91,-111,123,79,59,2,-96,-103}, 69) + en + com.pp.gossiphub.Guard.d(new byte[]{0,31,34,93,-68,-9,-84,-41}, 32) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-121,97,93,99,-128,1,2,-97,-115,-104,112,94,57,13,-72,-12,-71,-100,122,64,114,94,-80,-4,-69,-97,107,78,106,70,-88,-32,-93,-120,119,3,109,65,-52,-6,-56,-72,-112,59,28,121,57,-25,-58,-71,-115}, 168));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-111,-102,122,66,97,56,-13,-57,-85,-126,98,5}, 208) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-8,-77,-121,107,66,34,69,-92,65,66,67,32,63,123,51,70}, 171) + en + com.pp.gossiphub.Guard.d(new byte[]{-94,-35,-32,-100,-112,39}, 130) + cn + com.pp.gossiphub.Guard.d(new byte[]{102,25,-92,-28,-81,-37}, 70) + gm + com.pp.gossiphub.Guard.d(new byte[]{101,24,-93,-18,-73,-50}, 69) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-2,-37,-67,-127,55,-44,-43,-42,-77,-31,-76,-124,47,109,34,5,-27,-39,-23,-57,39,97,32,9,-16,-126,-18,-64,-70,112,88,46,28,-29,-103,-9,-41,90,80,34,22,-2,-111,-10,-49,79,93,60,7,-13}, 124));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-97,-110,100,74,45,3,-90,-115,-127,-115,34}, 204) + en + com.pp.gossiphub.Guard.d(new byte[]{-108,49,114,-77,16,12,0,-83}, 180) + cn + com.pp.gossiphub.Guard.d(new byte[]{12,-87,-22,43,-120,-128,-117,37}, 44) + gm + com.pp.gossiphub.Guard.d(new byte[]{-108,49,114,-77,16,3,24,-93}, 180) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-35,-26}, 145).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{89,81,37,23,-3,-112,-83,-105,125,77,56,25,-20,-52,-25,-110,106,4,15,20,-81}, 21) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{74,-90,-120}, 106) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-62,-89,-123,106,67,34,2,-91,70,67,64,33,99,80,51,13,-16,-34,-82,-100,56,6,118,20,-9,-57,-69,-98,126,15,33,31,-84,-39,-81,-122,120,66,40,69,-29,-62,-81,-124,32,107,81,125,14,-2,-36,-85,-99,100,94}, 141));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{30,20,-26,-54,-94,-51,121,69,38,6,-21,-52,-93,-127,36,14,124,65,-52,-23,-112}, 82) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-109,-95,79,125,2,33,47}, 135).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{55,-8,-64,-9,-70,99,26,115}, 122) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-70,-48,-74,-41}, 154) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-71,-64}, 176) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-69,-34,-74,-99,100,88,114,0,-77,-41,-87,-103,124,90,109,5,-27,-118,-67,-128,110,85,101,3,-30,-49,-92,-64,-41,83,92,36,65,-70,-11,-82,-39}, 155) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-21,-92,-100,35,78,36,22,26,-14,-99,-75,-120,58,117,46,89}, 166) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{27,121,52,-31,-104}, 58) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{87,-1,-37,-94,-110,126,88,52,65}, 119)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{113,4,50,41,-37,-30,-109,-80}, 34).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-24,-65,-117,110,82,118,54,-5,-38,-68,-126,48,4}, 187) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{49,113,44,26,-28,-38,-82}, 17));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{48,-20,-39,-71,-119,105,25,112}, 127)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{110,70,-88,-102,-29,-55}, 71)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{95,124,61,126,-37,88,86,57,5,-14,-107,-105,-100,123,95,35,79,-90}, 127)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-75,-101,-9,-57,56,28,99,69,-92}, 156));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-122,39,100,-95,2,18,5,19,-14,-99,-15,-59,58,18}, 166)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{115,90,44,11,-7,-101,-103,-106,113,89,37,85,-65}, 32) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-124,-27,-62,67,79,94,44,25,-68,-112,-17,-55,40,22}, 164) : com.pp.gossiphub.Guard.d(new byte[]{112,46,-2,-35,-96,-126,111,77,105}, 80))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{87,117}, 21).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-107,-109,114,29,30,20,-11,-54,-84,-41,87,69,36,31,-5,-44,-76,-49,38,110,35,2,-28,-38,-24}, 193) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{3,62,65,-57,-6,-45,-82,-36}, 35) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-15,-48,-5,-101,111,89,62,26,-12,-42,-65,-105,49,66,42,29,-30,-39,-71,-119,108,91,103,19,-11,-64,-94,-106,100,68,31,63,8,-24,-44,-73,-104,108,94,53,20,-8,-33,-85}, 126));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{43,-7,-57,-90,-55,74,72,41,22,-16,-125,-125,-111,112,115,87,56,24,-70}, 109)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-50,-28,-116,-70,64,127}, 139);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{18,49,-34}, 85).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-83,-122,105,95,57,73,-5,-62,-78,-59,112,76,98}, 144) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{18,2,-31,-36,-90,-117,105,12,-87,-22,43,-120,-117,-119,102,79,99,52,-32,-52,-54,-69,-35,119,94,63,9,-21,-105,-124,-102,119,88,55,5,-29,-113,-88,-104,96,71}, 83));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-30,-96,-115,102,73,63,25,-87,-54,-88,-119,118,80,38,6,-95,-44,-48,-2}, 176) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-68,94,117}, 212).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115,61,79,62,14,-71,-52,-72,-42}, 130) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-47,-33,-66,-127,101,78,46,73,106,39,100,-59,71,76,46,13,-27,-4,-54,-3,-51,59,89,54,17,-7,-106,-6,-44,97,87,62,0,-22,-64,-19,-104,100,10,59,13,-31,-44,-96,-105,107}, 144));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63,75,-89,-105,-24}, 208) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-7,-51,-84,-113,41,91,34,18,-91,-48,-84,-62,77,86,17}, 110) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-25,-39,-76,-1,-115,105,93,60,31,-71,-41,-91,-42,103,81,32,6,-16,-62,-69,-50,120,92,47,11,-3,-51,-76,-58,113,75,99,46,-9,-114}, 99) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{24,30,-24,-49,-94,-58,118,65,55,66,-84,-98,-97,-110,-117,50}, 75) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{46,-51,-22}, 105).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{60,-14,-45,-88,-114}, 126) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-122,123,83,35,23,-9}, 171) : com.pp.gossiphub.Guard.d(new byte[]{-17,-94,-117,118}, 168)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{50,-1,-58,-96,-98}, 113) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{30,2,-13,-39}, 88) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{13,8,-18,-36,-65}, 94) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-86,-98,105}, 158) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-80,-99,102,64,44}, 147) : com.pp.gossiphub.Guard.d(new byte[]{-119,-123,111,91,47,30}, 204))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{31,45,24,-24,-101,-82,-106,56}, 63) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{5,19,-14,-51,-87,-70,-102,61,-34,-37,-40,-71,-22,-78,-103,101,81,61,82,-66,-112,-85,-127,45,29,107,7,-26,-34,-94,-58,113,75,99,16,-28,-58,-51,-69,-114,116,27,18,44,-36}, 68));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{87,-69,-117,-12}, 119) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{85,116,29}, 18).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-20,-59,-76,-58,118,65,55,66,-11,-49,-97}, 106) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-19,-52,-73,-109,124,92,119,-108,21,22,-13,-95,97,85,33,10,-83,-99,-21,-83,108,69,103,9,-9,-124,-79,-121,110,80,90,48,93,-49,-45,-75,-119,56,67,57,85,-25,-54,-68,-110,48,103,27,41}, 126));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{115,54,31,-30,-112,-30,-48,45}, 52) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{116,91,-63,-63,-75,-127,106,13,125,75,-2,-58,-24,-108,127,75,39,74}, 84)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-105,-96,66,105}, 208).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48,-30,-110,101,107,30,41,19,-69}, 39) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-82,-115,112,82,63,29,-72,85,86,87,52,112,61,29,-4,-54,-83,-103,44,68,56,73,-5,-41,-93,-117,96,3,115,65,-61,-16,-41,-77,-36,111,85,121,11,-18,-40,-74,-44,91,103,21}, 191));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{56,-11,-48,-74,-124,54,87,59,28,-31,-59,-75,-117,46,89,35,75}, 123) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{109,41,3,-9,-61,-70,-62,114,69,75,126,9,-13,-101}, 40) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{116,36,3,-2,-40,-75,-117,46,-49,-52,-55,-86,-6,-72,-126,104,65,100,82,-94,-60,-82,-70,-116,122,69,123,19,-9,-104,-80,-105,120,81,115,6,-2,-112,-67,-117,107,94,46,25,-31}, 53));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{86,92,52,2,-24,-41,-19,-114,100,69,58,28,-30,-62,-27,-112,108,2}, 19) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{12,38,-62,-12,-126,-67}, 73);
            if (com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{124,31,52}, 59).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{96,23,35,-58,-22}, 51).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{123,30,55}, 60).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-127,-99,114,91,42,26,-2}, 211) : (com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125}, 146) : com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-89,-126,97}, 136)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-114,-124,101,90,60}, 204) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{19,31,-32,-35,-71,-119,121,89}, 81) : com.pp.gossiphub.Guard.d(new byte[]{-11,-76,-99,124}, 178))) : (com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58}, 57) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-39,-53,-72,-112}, 159) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{1,5,-3,-49,-70}, 77) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{102,32,18,-1,-40,-66,-114}, 53) : com.pp.gossiphub.Guard.d(new byte[]{-13,-54,-84,-102,121}, 160))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{112,7,51,-42,-38}, 35).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{37,-16,-58,-91,-105,49,115,32,7,-29}, 118) : (com.pp.gossiphub.Guard.d(new byte[]{90,121,22}, 29).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-118,-119,102,89}, 205) : (com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-85,-113,115}, 132) : com.pp.gossiphub.Guard.d(new byte[]{84,94,42,28,-22,-43}, 17)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-113,-126,-126,111,64,47,13,-88,-25,-26}, 175) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-66,-120,114,76,60,88,117,54,119,-44}, 190) + fName + com.pp.gossiphub.Guard.d(new byte[]{-92,-48,-74,-128,121,108,30,59,9,-9,-42,-7,-113,127,95,57,17,-77,-62,-67,-111,118,71,35,11}, 132));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{4,15,13,-30,-53,-38,-70,-35,92,27}, 36) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-116,-121,-123,106,67,103,20,-32,-56,-90,-125,114,69,91}, 172));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{111,34,-30,-49,-96,-54,70,110,1}, 79)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{100,16}, 37).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{11,-21,-41,-30,-109,117,113,80,52,18,-4}, 101))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-126,-86,77,102,0,38,-62}, 205), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
