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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{81,58,7,-32,-37,-95,-104,110,92,47,3,-7}, 54);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{113,58,7,-32,-37,-95,-48,71,79,63,14,-28,-40}, 54);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{55,28,-1,-97,-67,-118,124,74,41,12,-21,-60,-83,-108,40,66,43,16,-15,-56,-80,-73,-97,111,94,52,8}, 84);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{61,-39,-13,-121,-77,74}, 120);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{31,123,90}, 44);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-85,-118,-23,-56}, 124);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-71,-100,-5}, 141);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-6,-46}, 200);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{89,-73,-106,-11,-44}, 104);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{29,125,92}, 46);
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
        return com.pp.gossiphub.Guard.d(new byte[]{3,-1,-52,-91,-120,120,67,35,29}, 113).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-23,-43,-70,-109,114,66,123,28,-6,-58}, 31).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{7,-21,-61,-82,-109,-100,108,72,53,8,-1,-53}, 100).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{60,17,-16,-110,-119,-101,96,127,54,27,-4,-38,-76,-36,82,88,46,1,-2,-17,-71,-97,96,91,34,20}, 95).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{36,20,-4,-44,-73,-115,108,73,81,59,15}, 71).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{58,23,-6,-104,-72,-115,96,70,52,2,-10,-38,-84,-117,37,73,59,17,-9,-46,-86,-119,106,76,36,18}, 89).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{69,61,29,-8,-48,-67}, 53).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-37,-93,-121,38,77,39,8}, 47).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-24,-39,-85,-114,103,73,34,10,-13,-51}, 140).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-14,-43,-66,-105,63,84,61,15,-22,-61,-91,-114,102,95,41}, 25).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{97,84,34,22,-6,-34,-68,-117}, 22).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{127,84,55,87,-7,-39,-78,-37,117,74,63,95,-25,-61,-67}, 28).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-87,-101,105,93,63,4,-19,-50}, 202).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{6,-21,-50,-20,-122,97,114,91,115,31,-23,-37,-93,-127,57,87,60,25}, 101).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{46,24,-14,-36,-81,-112,118,81,36,26,-25,-57}, 94).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-87,-122,101,9,54,0,-22,-60,-73,-120,110,49,88,47,19,-24,-50,-9,-98,118,90,57,90,-9,-43}, 202).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-12,-54,-85,-99,127,78,43,13,-31,-47,-93,-105}, 144).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{61,18,-15,-107,-66,-100,125,71,120,6,-15,-46,-4,-107,121,89,43,31,-94,-49,-83}, 94).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{14,-25,-44,-75,-116,116,75,35,19,-30,-16,-52}, 105).equalsIgnoreCase(activeGameId);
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
        if (isPenguinFrostMode()) return 250;
        if (isDeepSeaDiverMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-114,-100,103,94,18,0,-30,-55}, 147), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-55,-84,-127,110,117,32,12}, 174)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{113,84,57,22,-51,-40,-76}, 22))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-7,-53,-65,-123,109,67,44,12,-40,-63,-92,-119,102}, 143), com.pp.gossiphub.Guard.d(new byte[]{-56,-95,-98,127,66,58,1,-23,-43,-92,-118,118}, 175));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{-19,-58,-69,-108,111,85,44,2,-16,-61,-81,-83}, 138);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{126,89,58,19,-54,-64,-70,-122,125,85}, 25)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-90,-127,-110,123,98,40,18,-18,-43,-67}, 193))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-24,-40,-82,-110,124,80,61,19,-55,-46,-75,-98,119,110,36,6,-6,-63,-87}, 158), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-112,-114,99,116,91,41,92,-45,-45,-83}, 194)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-125,-73,-97,114,79,123,57,-21,-51,-66,-123,112,70}, 192)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-56,-96,-120,99,89,117,57,-6,-36,-76,-126,47,122,52,15,-28,-59,-89}, 155)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-1,-89,-125,44,97,43,4}, 175)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{91,76,60,27,-12,-44,-7,-68,120,65,59}, 31)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-64,-41,-93,-111,123,93,61,20,-75,-30,-84,-97,127,10,26,28,-26,-56,-95}, 151)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-1,-87,-101,99,65,119,55,-4,-39}, 188)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-48,-6,-48,-70,-119,114,84,121,62,-27,-39,-90,-128,51,116,48,28,-29}, 128)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-109,-109,112,68,115,33,-12,-47,-17,-86,100,90,46,24}, 215)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{112,57,6,-25,-38,-94,-47,88,78,60,15,-29,-39}, 55) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{75,42,7,-20,-9,-73,-115,98}, 44)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-87,-116,97,78,21,25,-29,-64}, 206))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{93,47,27,-31,-63,-81,-128,96,124,37,0,-19,-6,-31,-83,-105,124}, 43), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-54,-72,-107,126,81,39,92,-7,-39,-69}, 60)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-49,-35,-94,-67,120,85,62,24,-14,-102,-112,-102,112,95,60,45,-1,-39,-94,-103,108,90}, 33)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{65,46,13,81,-13,-60,-81,-113,127,75,33,3,-9,-46,-6,-112,96,72,32,27,-31,-64,-91,-123,111,91}, 34)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{125,82,49,85,-22,-48,-74,-39,124,84,57}, 30)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{71,44,15,-81,-57,-34,-77,-104,50,95,40,24,-1,-40,-72,-111,123,68,60}, 36)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,73,41,2,-85,-59,-70,-113,47,87,83,45}, 172)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-77,-45,123,90,55,28,-74,-44,-92,-108,110,74,124,16,-7,-62}, 160)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-36,-82,-124,110,93,46,8,-85,-62,-79,-115,114,84,17,56,28,-16,-41,-12,-99,127}, 48)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-118,40,65,33,6,-14,-113,-77,-70,-97,51,88,50,12,-4,-54,-7,-110,114}, 169)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-89,-57,101,66,52,2,-31,-60,-93,-116,101,108,16,58,19,-24,-55,-80,-120,127,87,39,22,-4,-64}, 140) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-43,-66,-125,124,71,61,4,-22,-40,-85,-121,117}, 178) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{96,55,18,-27,-35,-89,-103,117,11,11,5,-19,-43,-78}, 51), com.pp.gossiphub.Guard.d(new byte[]{107,57,24,-89,-49,-85,-112,102,69,51,9,11,-25,-99,-86,-98,104,80,62,30,-11,-44,-96,-102,125,95,112,9,-17,-60,-96,-114,110,7}, 42));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-30,-80,-109,106,102,52,30,-11}, 127), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-111,78,85,34,15,-28,-64}, 180), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-124,-109,102,71,58,29,-1,-112,-99,-117,124,89,34,24,-20,-52}, 215), com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-117,108,95,46,74,-27,-57,-96,-58,108,74,99,22,-18,-128,-17,-114,-35,80,115,10,89,-2,-34,-92,-122,96,29}, 176));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{12,36,-44,-64,-5,-113,-82}, 66).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-27,-96,-127,110,85,81,42,93,-77,-101,-101,-102,123,82,37,6,-76,-15,-66,-98,115,68,43,9}, 164),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{51,-15,-63,-96,-120,104,11,37,27,-88,-44,-93,-106,119,74,45,15,-96,-19,-37,-85,-109,112,95,61,88,-11,-49,-11,-75,119,95,56,30,-95}, 113) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{36,3,-20,-59,-32,-73,-103}, 67), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{17,-4,-63}, 122), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-22,-42,-67,-123,121,79,58,55,-26,-46}, 143), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-124,98,78,58,4,-29,-59,-107,-115,105,94,53}, 210), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,103,91,39,21}, 213), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-31,-44,-103,-128,124,83,43,19,-27,-5}, 136), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-125,-89,92}, 140).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{42,-3,-59,-96,-112,102,19,31,16,-7,-63,-70,-120,98,74,36,10,-19}, 121), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-27,-65,-118,108,88,46,74,-37,-51,-74,-109,108,86,38,6,-95,-120}, 176) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{119,117,25,-14,-36,-75,-111,123,65,63,21,-85,-53,-71,-104,39,83,53,0,-30,-42,-92,-64,-106,109,29,46,30,-21,-52,-79,-123,115,81,122,83,-62,-35,-75,-114,125,72,108,4,-6,-52,-90,-57,86,117,100,47,-54,-15,-32,-85,-111,61,73,43,30,-8,-52,-78,-40}, 54));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-122,-128,107,66,40,22,-31,-125,-121,-103,112,118,76,56,24,-69,-107,-7,-86,114,64,58,31,-10,-42}, 202),
                                    com.pp.gossiphub.Guard.d(new byte[]{117,48,17,-12,-61,-68,-50,107,67,57,74}, 52) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{88,-32,-41,-90,-44,97,87,39,31,-28,-53,-87,-52,100,88,105,13,-1,-42,-84,-106,102,70,111}, 120));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{28,101}, 38) + msg));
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
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{65,36,9,-26,-3,-88,-124}, 38))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-127,99}, 77))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-127,-76,68,104,15,32,-55,-41}, 210) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-122,-22,-98,-67,73,100,14}, 140));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{9,-27,-13,-94,-124,99}, 110), com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-13,-66,89,96,111,61,-24,-34,-67,-125,106,77}, 149), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-31,-51,-101,-118,108,75}, 134))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-18,-115,-36,87,114,9}, 190))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-121,36,101,-90,3,16,4,-31,-5,-57}, 167))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{115,18,65,-52,-41,-18}, 35))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{62,-33,-36,-39,-70,-21,-67,-106,114,76}, 30))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-125,-46,93,120,31,78}, 180) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-53,-37,-73,-99,123,22,7,17,-32,-58,-66,-126,106,74,108}, 155)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{39,-58,-107,-104,-69,66}, 119));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{7,42,-36,-14,-2,-63,32}, 84), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{32,-44,-53,-1,-98,-76}, 97)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-14,-46,-75,-97,122,76,62,24,-14,-108,-89,-99,49}, 126) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-25,-58,41}, 201));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-14,-34,-88,-98,97}, 125)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-51,-67,-111,49,113,35,2}, 149)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-106,-78,68,114,13}, 185));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{41,7,102}, 24), com.pp.gossiphub.Guard.d(new byte[]{102,66,-95}, 83), com.pp.gossiphub.Guard.d(new byte[]{47,12,109}, 22), com.pp.gossiphub.Guard.d(new byte[]{-71,-97,-7,-40}, 139), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89,-122}, 89), com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-20,-53,42}, 158) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-91,-124,127,75,113,53,-31,-53,-65,-117,114}, 182)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-28,-126,-80,64,104}, 168).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{102,44,30,-30,-54,-27,-119,118,81,53,64,29,-5,-99,-67,-113,58,85,61,22,-27,-63,-12,-62,51}, 42)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{33,-19,-42,-92,-110,-33,127,29,42,26,-10,-48,-68,-41,90,80,34,22,-2,-111,-8,-34,46,0,108}, 100) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{107,36,28,-93,-18,-73,-50,-33}, 38) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{-72,-34,-72,-43}, 152) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-59,-4}, 148) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{89,-4,-40,-77,-122,122,20,38,81,-11,-41,-89,-98,120,11,-88,-23,42,-121,-108,-124,106,68,39,91,-96,-45,-56,-13,-36,42,26,116,88}, 121) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-8,-104,120,89,45,83,-11,-34,-75,-100,46,88,60,75,-2,-58,-24,-85,112,11}, 216) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-6,-115,-77,89,105,1,53,-57,-19,-68}, 169) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-51,-8,-114,-83,95}, 158).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-27,-47,-86,-104,110,27,107,89,-75,-105,-17,-52,45,10,107,72,-87}, 160)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{98,40,17,-31,-47,-30,-78,101,109,72,56,92,-40,-43,-80,-106,55,64,52,24,-26,-41,-15,-40,62,14,96,76,-78,-109,-16,-47,62,31,124,77}, 39));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-15,-46,-81,-113,115,87,63,87,-59,-48,-90,-123,119,17,118,79,-52,-62,-83,-103,110,9,11,8,-17,-53,-73,-51,44,15}, 127));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{70,113,1,36,-44,-17,-115,-95,66,127,31,22}, 21) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122}, 141).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{46,-60,-20,-102,-96,95}, 107).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-121,-102,-77}, 192).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-54,-32,-120,-66,76,115}, 143).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-79,-99,52,69,51,29,-27,-54,-18,-59}, 152) + qv + com.pp.gossiphub.Guard.d(new byte[]{74,-94,-64,-80,-81,-110,116,89,63,90,123,56,117,-42,65,93,35,72,-79,-116,-14,-50,57,28,123,74,-32,-37,-25,-107,100,66,38,17,-11,-128,-34,-80,-119,117,22,56,24,-10}, 99));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-56,-1,-115,-124}, 155) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{15,-93,-51}, 115) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-62,-24,-102,-82,70}, 142).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-105,-69,92,97,5,47,-50,-30,-127,-112}, 213) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-121,-94,86}, 151).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{84,99,21,42,-44,-24,-80}, 18) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-13,-98,-79,-65,78,120,31,45}, 143));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-60,-13,-123,-102,-92,88,64}, 130) + sv + com.pp.gossiphub.Guard.d(new byte[]{79,99,13,-61,-22,-100,-69,73}, 51));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-58,-51,-5,-104,-90,94,70}, 128) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{28,79,-30}, 96) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{88,111,25,62,-64,-4,-92}, 30) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-84,-34,114}, 208) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{36,-26,-48,-79,-105,40,17,22,14,-3,-39}, 119)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-56,-56,-83,-97,127,91,45,20,-90,-30,-79,-118,102,68}, 142)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-56,-3,-84,-23,-85,-118,99}, 47));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{80,83,44,11,-2,-33,-21,-70,104,93,52,3,-31}, 17)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-61,-73,-97,48,127,30,77,-64,-29,-102,-55,105,87,54,69,-16,-52,-30,-126,111,113,74,52,18,-18,-33,-9}, 148));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-123,-103,109,73,102,53,-44,-125,-114,-87,80}, 202), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{12,2,-30,-33,-82}, 79), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{90,79,45,23,-70,-16,-68,-122,118,18,34,4,-32,-34,-67,-119,111}, 27)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,0,8,25,-29,-33,-83,-57,117,81,43,19,-14,-60,-92}, 177)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-107,-122,102,94,125,59,-17,-35,-20,-104,126,70,56,23,-29,-63}, 212) : com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-25,-89,112,80,44,66,-47,-52,-34,-89,-35,111,79,53,9,-24,-46,-78}, 137)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-23,-78,-110,106,9,5,11,-13,-59,-97,-111,-77,60,-39,-38,-37,-72,-29,-73,-123,52,81,39,19,-14,-61,-85,-51,120,68,106,26,-4,-56,-74}, 168)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{38,-13,-47,-85,-50,70,83,41,41,27,-67,-13,-107,-38,-5,-72,-11,86,-63,-43,-93,-46,115,69,45,12,-31,-55,-21,-98,102,8,52,18,-22,-44}, 103)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-18,-69,-103,99,6,30,8,-8,-121,-119,-85,36,-63,-62,-61,-96,-53,-33,-83,-36,121,79,59,26,-5,-45,-11,-128,124,18,34,4,-32,-34}, 175) : com.pp.gossiphub.Guard.d(new byte[]{-109,-72,48,96,0,77,110,43,104,-55,92,70,54,69,-26,-42,-96,-125,108,122,30,41,19,-69,-55,-83,-105,103}, 210)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{107,39,19,-16,-48,-23,-46,66,81,41,11}, 56);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-7,-71,-115,98,66,127,68,-41,-41,-77,-126,-112}, 170);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{12,14,-8,-39,-65,-64,57,126,54,5,-31}, 95);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-96,76,97,1,53,-54,-22,-79}, 182) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{97,72}, 65) + ms + com.pp.gossiphub.Guard.d(new byte[]{-39,-96,-37}, 180));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{60,-55,-17,-107,-83,89,103,42}, 125) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{48,-27,-37,-95,-64,74,66,56,12,-88,-24,-120}, 113)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{118,35,1,-5,-98,-108,-104,98,74}, 55)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{99,52,20,16,-77,-7,-82,-110,108,92,120,56,-40}, 34)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-128,-107,-117,113,16,24,9,-13,-49,-67}, 193)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-5,-84,-116,120,27,1,21,-29,-110,-98,-66}, 186)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{60,-23,-49,-75,-44,76,86,38}, 125)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{5,42,-94,-18,-114}, 68)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{83,120,112,46,-5,-39,-93,-53,90,69,41,30}, 18)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-61,-3,-127,-91,95,82,125,16,-69,-42,-7,-108,55}, 147));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-104,110,124,87,51,27,-69,-42,-80,-114,114,22,50,21,-2,-41,-15,-108,110,90,44,66,-91,-124}, 194));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-34,-21,-119,-77,68,124,16,54,-45}, 159));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-82,-121,116,85,44,20,-21,-61,-77,-126,-112,108}, 201).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-70,-120,101,78,33,23,-22,-56,-76}, 200).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{55,27,-13,-34,-93,-116,124,88,37,24,-17,-37}, 84).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{72,56,16,-8,-45,-87,-120,109,77,39,19}, 43).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-61,-89,-126,102,75}, 139).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{68,77,63,26,-13,-43,-66,-106,111,89}, 32).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{82,37,21,-25,-55,-81,-77,-102}, 37).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{93,47,29,-31,-61,-72,-111,122}, 62).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{15,-5,-45,-69,-114,115,87,62,5,-7,-58,-96}, 127).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
        else if (com.pp.gossiphub.Guard.d(new byte[]{57,25,-2,-54,-86,-99,118,82,60,2,-10,-64}, 93).equals(gid) || isDeepSeaDiverMode()) iv.setImageResource(R.drawable.ic_g_ds);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{127,93}, 78);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97,-2,-35}, 113);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{20,117}, 45);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{32,4}, 18);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,62,8,-26,-124,-126,-114,109}, 40)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{46,15,108}, 23);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{12,104,71,-90,-123}, 57);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-75,-110}, 109);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{119,81}, 69);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-56,-66,-116,46,108,32,7}, 146)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{105,2,32,-49}, 46));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-107,-14,-45}, 172);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-100,-5,-38,57,24}, 141);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23,-56}, 155);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-118,-30}, 184);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{23,26,-20,-62,-32,-98,-110,113}, 68)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{39,4}, 30);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{92,-72,-105,-10,-43}, 105);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{122,82,-74}, 72);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-126}, 152);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-55,-64,-74,-108,54,116,56,31}, 154)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{3,96}, 58);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{27,125,92,-69,-102}, 46);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{76,-84,-117,-22}, 125);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-80}, 102);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-27,-84,-102,112,18,16,28,-29}, 182)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{110,79}, 87);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{79,-87,-120,-25,-58}, 122);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{119,85,-76,-109}, 70);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-13,-43}, 193);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-46,-39,-47,-67,-35,93,87,54}, 129)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-118,-21}, 179);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118,-23}, 93);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{11,105,72,-89}, 58);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{109,75}, 95);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-110,-103,-111,125,29,29,23,-10}, 193)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-115,-92}, 131));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{38,7}, 31);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86,-119}, 61);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-7,-41,54,21}, 200);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-119}, 157);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-78,-124,106,8,6,10,-23}, 172)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-14,-48,-49}, 193);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{34,6,101,68,-93}, 23);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-3,-40,55}, 201);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{93,-69}, 111);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{47,13,108,75,-86}, 30);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{96,43,31,-13,-113,-113,-127,96}, 51)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70}, 132));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{26,126,93}, 47);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110,-15,-48,-49}, 100);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-99,-9,-42,53}, 168);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{40,12}, 26);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-37,-81,-125,-33,95,81,48}, 131)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-39,-14,-112,-65}, 158));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-31,-61,-94,-114,105,93,33,9,-31,-123,-80,-116,34}, 111) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-5,-38,61}, 213));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-35,-11,-103,-85,65}, 145).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,123}, 44), com.pp.gossiphub.Guard.d(new byte[]{-123,-29}, 183), com.pp.gossiphub.Guard.d(new byte[]{109,71}, 88), com.pp.gossiphub.Guard.d(new byte[]{92,-65}, 107), com.pp.gossiphub.Guard.d(new byte[]{-10,-34}, 207), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{12,105}, 61), com.pp.gossiphub.Guard.d(new byte[]{13,104}, 62), com.pp.gossiphub.Guard.d(new byte[]{3,97}, 53), com.pp.gossiphub.Guard.d(new byte[]{122,90,-71}, 75), com.pp.gossiphub.Guard.d(new byte[]{-102,-8,-36}, 171), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{17,58,-40,-9}, 86).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{107,73,-88,-121}, 90), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,51,18}, 197), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,58,25,120}, 204), com.pp.gossiphub.Guard.d(new byte[]{9,103,70,-91,-124,-29}, 56), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96,-97}, 20), com.pp.gossiphub.Guard.d(new byte[]{120,88,-73,-106,-11,-44,51}, 73) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{18,114}, 35), com.pp.gossiphub.Guard.d(new byte[]{110,78}, 92), com.pp.gossiphub.Guard.d(new byte[]{75,-83}, 126), com.pp.gossiphub.Guard.d(new byte[]{127,92}, 70), com.pp.gossiphub.Guard.d(new byte[]{-79,-105,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{119,84,-75}, 78) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{36,4,99,66}, 21), com.pp.gossiphub.Guard.d(new byte[]{86,-78,-111,-16}, 99), com.pp.gossiphub.Guard.d(new byte[]{20,112,84,-77,-110}, 38), com.pp.gossiphub.Guard.d(new byte[]{81,79,-82,-115,-20,-53}, 96), com.pp.gossiphub.Guard.d(new byte[]{-78,-106,-11,-44,51,18}, 135), com.pp.gossiphub.Guard.d(new byte[]{0,97,78,-81,-116,-19}, 57) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-17,-121,-83,85,97,28}, 170).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,93,-68}, 78), com.pp.gossiphub.Guard.d(new byte[]{35,5,127}, 17), com.pp.gossiphub.Guard.d(new byte[]{-107,-113,-18}, 160), com.pp.gossiphub.Guard.d(new byte[]{-11,-46,51}, 204), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52,19}, 198), com.pp.gossiphub.Guard.d(new byte[]{80,-79,-98,-1}, 105) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{109,75,-86}, 92), com.pp.gossiphub.Guard.d(new byte[]{112,84,-77}, 69), com.pp.gossiphub.Guard.d(new byte[]{66,-94,-127,-32}, 115), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-48,-49}, 162), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-101,-6,-39}, 109), com.pp.gossiphub.Guard.d(new byte[]{-112,-15,-34,63,28}, 169) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-108,-67,93,116}, 211).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,110,77,-84}, 63), com.pp.gossiphub.Guard.d(new byte[]{70,-90,-126,-31,-64}, 116), com.pp.gossiphub.Guard.d(new byte[]{10,106,73,-88,-121,-26}, 59), com.pp.gossiphub.Guard.d(new byte[]{-84,-120,-25,-58,37,4}, 153), com.pp.gossiphub.Guard.d(new byte[]{92,-68,-101,-6,-39,56,23}, 109), com.pp.gossiphub.Guard.d(new byte[]{-19,-54,43,8,105,86,-73}, 212) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,100}, 53), com.pp.gossiphub.Guard.d(new byte[]{14,110,77}, 63), com.pp.gossiphub.Guard.d(new byte[]{119,81,-77}, 69), com.pp.gossiphub.Guard.d(new byte[]{-104,-4,-37}, 173), com.pp.gossiphub.Guard.d(new byte[]{34,3,96}, 27), com.pp.gossiphub.Guard.d(new byte[]{46,15,108,77}, 23) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-6,-38,57}, 203), com.pp.gossiphub.Guard.d(new byte[]{-77,-107,-12}, 134), com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125}, 86), com.pp.gossiphub.Guard.d(new byte[]{-86,-114,-19,-52}, 159), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-107,-12,-45}, 103), com.pp.gossiphub.Guard.d(new byte[]{118,86,-75,-108,-13,-46}, 71) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41}, 138), com.pp.gossiphub.Guard.d(new byte[]{-90,-126,-31,-64}, 147), com.pp.gossiphub.Guard.d(new byte[]{69,-93,-123,-28,-61}, 119), com.pp.gossiphub.Guard.d(new byte[]{68,-92,-125,-30,-63,32}, 117), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79,-112,-113,-18}, 67), com.pp.gossiphub.Guard.d(new byte[]{6,103,68,-91,-126,-29}, 63) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{12,105}, 61), com.pp.gossiphub.Guard.d(new byte[]{18,118}, 39), com.pp.gossiphub.Guard.d(new byte[]{-21,-56}, 210), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,48}, 194), com.pp.gossiphub.Guard.d(new byte[]{25,6,103}, 32) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{91,-67}, 105), com.pp.gossiphub.Guard.d(new byte[]{123,89,-72}, 74), com.pp.gossiphub.Guard.d(new byte[]{20,112,84}, 38), com.pp.gossiphub.Guard.d(new byte[]{83,-75,-108}, 102), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-19,-52}, 159), com.pp.gossiphub.Guard.d(new byte[]{-67,-102,-5,-40}, 132) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-20,-123,-91,76}, 171).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{15,109,76,-85}, 62), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-48,-49}, 162), com.pp.gossiphub.Guard.d(new byte[]{75,-83,-121,-26,-59}, 121), com.pp.gossiphub.Guard.d(new byte[]{46,14,109,76,-85,-118}, 31), com.pp.gossiphub.Guard.d(new byte[]{120,92,-69,-102,-7,-40}, 77), com.pp.gossiphub.Guard.d(new byte[]{88,-71,-90,-121,-28,-59}, 97) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{79,-83}, 126), com.pp.gossiphub.Guard.d(new byte[]{69,-93}, 119), com.pp.gossiphub.Guard.d(new byte[]{85,79}, 96), com.pp.gossiphub.Guard.d(new byte[]{111,76}, 86), com.pp.gossiphub.Guard.d(new byte[]{42,2,102}, 24), com.pp.gossiphub.Guard.d(new byte[]{-84,-115,-22}, 149) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,-73,-106}, 104), com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126}, 116), com.pp.gossiphub.Guard.d(new byte[]{18,114,81,-80}, 35), com.pp.gossiphub.Guard.d(new byte[]{-15,-45,50,17}, 196), com.pp.gossiphub.Guard.d(new byte[]{-99,-5,-35,60,27}, 175), com.pp.gossiphub.Guard.d(new byte[]{122,90,-71,-104,-9,-42}, 75) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{74,-86,-119,-24}, 123), com.pp.gossiphub.Guard.d(new byte[]{-110,-10,-43,52}, 167), com.pp.gossiphub.Guard.d(new byte[]{89,-65,-103,-8,-41}, 107), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-19,-52,43,10}, 159), com.pp.gossiphub.Guard.d(new byte[]{66,-90,-123,-28,-61,34}, 119), com.pp.gossiphub.Guard.d(new byte[]{-120,-23,-42,55,20,117}, 177) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{103,15,37,45,-39,-28}, 34).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,94}, 79), com.pp.gossiphub.Guard.d(new byte[]{99,69}, 81), com.pp.gossiphub.Guard.d(new byte[]{-99,-9}, 168), com.pp.gossiphub.Guard.d(new byte[]{45,10}, 20), com.pp.gossiphub.Guard.d(new byte[]{20,112,84}, 38), com.pp.gossiphub.Guard.d(new byte[]{122,91,-72}, 67) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-119,-25,-58}, 184), com.pp.gossiphub.Guard.d(new byte[]{20,112,111}, 33), com.pp.gossiphub.Guard.d(new byte[]{113,111,78,-83}, 64), com.pp.gossiphub.Guard.d(new byte[]{23,113,80,79}, 34), com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-3,-36,59}, 143), com.pp.gossiphub.Guard.d(new byte[]{75,-87,-120,-25,-58,37}, 122) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,121,88,-73}, 42), com.pp.gossiphub.Guard.d(new byte[]{47,9,104,71}, 26), com.pp.gossiphub.Guard.d(new byte[]{6,102,66,-95,-128}, 52), com.pp.gossiphub.Guard.d(new byte[]{111,77,-84,-117,-22,-55}, 94), com.pp.gossiphub.Guard.d(new byte[]{-77,-107,-12,-45,50,17}, 134), com.pp.gossiphub.Guard.d(new byte[]{-94,-125,-32,-63,46,15}, 155) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{3,43,-63,-15,-123,-72}, 70).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{84,-76}, 101), com.pp.gossiphub.Guard.d(new byte[]{-13,-43}, 193), com.pp.gossiphub.Guard.d(new byte[]{-121,-31}, 178), com.pp.gossiphub.Guard.d(new byte[]{-86,-117}, 147), com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-21}, 157), com.pp.gossiphub.Guard.d(new byte[]{74,-85,-120}, 115) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{36,4,99}, 21), com.pp.gossiphub.Guard.d(new byte[]{-19,-57,38}, 216), com.pp.gossiphub.Guard.d(new byte[]{109,75,-86,-119}, 92), com.pp.gossiphub.Guard.d(new byte[]{43,13,108,75}, 30), com.pp.gossiphub.Guard.d(new byte[]{37,3,101,68,-93}, 23), com.pp.gossiphub.Guard.d(new byte[]{31,125,92,-69,-102,-7}, 46) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-7,-116,-70,81,99}, 170).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-65,-103,-8}, 138), com.pp.gossiphub.Guard.d(new byte[]{-70,-102,-7,-40}, 139), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65}, 20), com.pp.gossiphub.Guard.d(new byte[]{-13,-47,48,47,14}, 194), com.pp.gossiphub.Guard.d(new byte[]{-100,-8,-41,54,21}, 169), com.pp.gossiphub.Guard.d(new byte[]{-117,-23,-56,39,6,101}, 186) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{70,-90,-123,-28}, 119), com.pp.gossiphub.Guard.d(new byte[]{99,69,-92,-125}, 86), com.pp.gossiphub.Guard.d(new byte[]{-77,-107,-113,-18,-51}, 129), com.pp.gossiphub.Guard.d(new byte[]{73,-89,-122,-27,-60,35}, 120), com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-4,-37,58,25}, 142), com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-30,-63,32,31,126}, 148) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-87,-116,-21}, 157), com.pp.gossiphub.Guard.d(new byte[]{-102,-6,-39,56}, 171), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37,4,99}, 215), com.pp.gossiphub.Guard.d(new byte[]{121,87,-74,-107,-12,-45}, 72), com.pp.gossiphub.Guard.d(new byte[]{13,103,70,-91,-124,-29}, 56), com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-22,-55,40,7,102}, 156) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{86,-74,-107}, 103), com.pp.gossiphub.Guard.d(new byte[]{14,108,75}, 61), com.pp.gossiphub.Guard.d(new byte[]{-119,-21,-54}, 188), com.pp.gossiphub.Guard.d(new byte[]{83,-80,-111}, 106), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33,62}, 177), com.pp.gossiphub.Guard.d(new byte[]{72,-88,-121,-26,-59}, 121) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-65,86}, 181).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{23,42,-61}, 80).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-7,-115,-65,85}, 157).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-15,-127,-92,84}, 149).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-71,80}, 183).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-13,-106,-65}, 180).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{98,8,58,-50,-26}, 46).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{17,36,-46,-55,-5}, 66).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{97,9,61,-49,-27}, 45).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-80,66,118,30,81,-72,-30,-113,-75,44}, 214) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-60,-34,-93,-127,110,71,107,38,-1,-122}, 145)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{103,112,18,57}, 32).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-69,90,124,2}, 213));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{55,-27,-60,-65,-117,49,115,32,7,-29,-33}, 118)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{19,47,60,-43,-8,-120,-88,58,22,120,54,-37,-8,-101}, 65));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-64,-65,-126,116,12,25,5,-22,-61,-94,-110,118}, 145)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-39,-4,-102,-96,50,30,112,44,-49,-2,-124}, 119));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-47,-91,-37,89,86,49,25,-27}, 96)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-79,65,117,8}, 182).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-39,-18,-122,-55,68,98,16,32,-56}, 109));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-114,-98,125,64,50,74,-49,-35,-94,-118}, 207)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{11,39,-56,-11,-111,-60,44,2,18,35,48,-52,-8}, 73));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{7,21,-12,-49,-69,-63,66,112,81,46,8}, 70)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{8,33,-63,-24}, 79).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{104,13,45,-57,-13,-32,-100,-79,84,114,8}, 37));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{89,71,38,25,-19,-109,-111,-98,121,65,61}, 24)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-49,-56,-5,-113,-36,72,111,11,63,-46}, 97));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{106,58,25,-28,-34,-26,-74,113,81,37,4}, 43)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-52,-28,-116,-81,85,25,31,50,-37,-26}, 127));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{95,77,44,23,-29,-103,-97,-110,123,70}, 30)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-31,-118,-88,71}, 166).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{121,22,49,-39,-27}, 58));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-120,48,108,33,4,-30,-40}, 117)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{107,3,41,-39,-19,-112}, 46).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-27,-99,-67,65,17,127,79,-62,-28,-102,-82,89}, 181));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,69,123,54,-16,-50,-78,-123}, 192)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{125,17,50,-49,-17,-97,-85,75}, 63));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{40,-8,-41,-86,-100,36,97,45,14,-13,-21,-37,-81,-113}, 105)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{14,39,-53,-30}, 73).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{107,8,47,-53,-9}, 40));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-114,-98,125,64,50,74,-54,-57,-82,-120,118}, 207)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{113,29,55,-61,-9,-106}, 52).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-124,-82,67,100,2,42}, 177));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-17,-50,-79,-123,59,105,45,25,-6,-33,-69,-107}, 128)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{103,122,19,46}, 32));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-72,-117,127,5,3,6,-17,-46}, 138)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106,-47,63,15,13,34,-59,-27,-103}, 117));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-19,-69,-102,101,81,103,37,-22,-51,-83,-111}, 172)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{91,115,25,41,-35,-32}, 30).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-99,-71,83,103,19,42}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,46,13,-16,-62,-6,-68,118,82,36,18,-19}, 63)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-119,-80}, 134));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{104,56,23,-22,-36,-28,-92,103,76,51}, 41)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{101,14,44,59}, 34).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-26,-127,-87,85}, 138));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,102,80,104,36,-23,-52,-86,-112}, 173)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-39,-11,-97,-85,95,110}, 156).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{39,-56,-23,-116,-62,46,0,122,16,56,-50,-4,-125}, 102));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-72,-117,127,5,5,14,-17,-50}, 138)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{26,57,-42,-23}, 93));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{13,27,-6,-59,-79,-57,65,64,41,16}, 76)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-64,-25,-125,-65}, 112));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-83,-116,119,67,121,59,-8,-33,-69,-121}, 190)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{104,2,46,-40,-18,-111}, 45).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-46,-8,-112,-90,84,107,113,95,-81,-20,-126,-93,88,126}, 151));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{30,14,-19,-48,-94,-38,92,86,50,4,-14,-51}, 95)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{17,48,-39,-32}, 86));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{51,-31,-64,-93,-105,45,107,46,7,-6}, 114)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-111,-72}, 159).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{124,17,52,-46,-24}, 63));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-47,-91,-37,89,86,49,25,-27}, 96)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-81,79,114,17,61,-78,-98,-16,-86,64,104,30,44,-45}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{16,0,-1,-62,-76,-52,68,82,48,15,-30,-56}, 81)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{89,120,17,40}, 30));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{57,-25,-58,-71,-115,51,117,52,29,-4}, 120)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{28,53,-43,-4}, 91).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{12,33,-60,-30,-104}, 79));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{18,2,-31,-36,-74,-50,78,67,34,4,-6}, 83)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{18,37,45,-56,-8}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-18,-103,-87,76,124,120,81,-74,-9,-101,-78,64,117,112,44,-63,-28,-126,-53,72,102,7,52,-46}, 189));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-118,-102,121,68,62,70,-42,-63,-79,-108,100}, 203)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{0,35,-56,-9,-29,-54,82,97,121,27,93,-96,-122,-18,-55,40,30}, 71));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-123,120,74,114,54,-11,-62,-67}, 183)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-22,-122,-80,70,121,31,118,46,-35,-3,-97,-39,36,10,101,69,-92,-102}, 133));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-121,-107,116,79,59,65,-59,-15,-37,-81,-101,98}, 198)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{105,1,53,-57,-19}, 37).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{16,7,-13,-63}, 71) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{78,72,58,29,-4}, 29) : com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-93,-111,127}, 151));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-117,-92,70,109}, 204).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{116,57,28,-6,-64}, 55) : com.pp.gossiphub.Guard.d(new byte[]{9,21,-6,-45,-78,-126,102}, 91);
            color = com.pp.gossiphub.Guard.d(new byte[]{-36,-11,-107,-68}, 155).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{-30,-117,-81,70}, 165).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{31,20,-13,-41,-85}, 92); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{46,-60,-20,-102,-96,95}, 107).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{29,15,-4,-44}, 91); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-108,-102,123,64,38}, 214); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-65,86}, 181).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{0,13,-24,-50,-52}, 67); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{111,7,45,-43,-31,-100}, 42).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{118,49,17,-27,-60}, 37); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-108,-105,124,67}, 211); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-115,-126,101,69,57}, 206); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-99,-123,101,89,105,71,-89,-22,-84,-110,102,81}, 205); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-35,-47,-78,-113,111,95,43,11}, 159); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-42,-1,-125,-86}, 145).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{123,56,31,-5,-57}, 56); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-99,-71,83,103,19,42}, 216).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-100,113,82,52,24}, 191); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{115,54,31,-30}, 52); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117}, 138); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-115,-75,65,124}, 138).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{115,59,17,-31,-43,-88}, 54); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{110,45,10,-11}, 41); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{6,11,-22,-52,-78}, 69); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{4,46,58,-52,-6,-123}, 65).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{30,19,-16,-45,-5,-43,57,125,57,19,-25,-45,-86}, 95); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{10,9,-26,-39}, 77); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{112,25,57,-48}, 55).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50}, 197); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-20,-122,-94,84,98,29}, 169).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{120,50,30,-24,-34,-95,-41,57,21,22,28,-3,-62,-92}, 61); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-33,-46,-69,-122}, 152); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{52,-7,-36,-70,-128}, 119); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{55,-33,-11,-99,-87,84}, 114).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-45,-61,-93,-98,125,89,118,90,-76,-10,-68,-108,98,72,55}, 156); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{42,-23,-58,-71}, 109); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{53,-6,-35,-67,-127}, 118); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{102,17,33,-60,-12}, 53).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{127,46,24,-1,-51,-25,-91,106,77,45}, 44); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-22,-119,-90}, 173).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{123,62,23,-22}, 60); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-122,-116,100,82,88,39}, 195); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{41,-62,-32,-113}, 110).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{25,22,-15,-39,-91}, 90); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-95}, 174).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-12,-73,-100,99}, 179); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{49,-3,-41,-93,-105,118}, 116); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{19,60,-34,-11}, 84), com.pp.gossiphub.Guard.d(new byte[]{-3,-78,-107,117,73}, 190) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-125,-90,79}, 196), com.pp.gossiphub.Guard.d(new byte[]{-34,-60,-87,-126,109,83,53}, 140) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-39,-19,-97,-75}, 125), com.pp.gossiphub.Guard.d(new byte[]{0,6,-16,-41,-86}, 83) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,15,19,58}, 33), com.pp.gossiphub.Guard.d(new byte[]{36,-23,-52,-86,-112}, 103) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{35,-53,-31,-111,-91,88}, 102), com.pp.gossiphub.Guard.d(new byte[]{-106,-102,107,65}, 208) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175), com.pp.gossiphub.Guard.d(new byte[]{59,-9,-40,-91,-127}, 121) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-85,89,119}, 191), com.pp.gossiphub.Guard.d(new byte[]{-15,-71,-115,127,85}, 189) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133), com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92}, 179) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{2,40,-64,-10,-124,-69}, 71), com.pp.gossiphub.Guard.d(new byte[]{-31,-92,-126,104,75}, 178) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182), com.pp.gossiphub.Guard.d(new byte[]{-6,-71,-106,105}, 189) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{104,6,52,-60,-20}, 36), com.pp.gossiphub.Guard.d(new byte[]{-51,-59,-55,-69,-111}, 129) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{123,20,54,-35}, 60), com.pp.gossiphub.Guard.d(new byte[]{-117,-120,111,75,55}, 200) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127), com.pp.gossiphub.Guard.d(new byte[]{119,47,11,-9,-125,-19,-63,76,118,72,56,15}, 39) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{59,-34,-9}, 124), com.pp.gossiphub.Guard.d(new byte[]{118,60,29,-30,-60,-86,-100,126}, 52) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{108,122,8,56,-48}, 32), com.pp.gossiphub.Guard.d(new byte[]{33,-27,-47,-88,-117}, 114) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180), com.pp.gossiphub.Guard.d(new byte[]{-35,-46,-75,-107,105}, 158) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-52,-26,-126,-76,66,125}, 137), com.pp.gossiphub.Guard.d(new byte[]{11,3,-9,-40,-67,-99,115}, 88) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,62,-41}, 92), com.pp.gossiphub.Guard.d(new byte[]{-122,-123,-110,109}, 193) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{87,127,15,61,-37}, 27), com.pp.gossiphub.Guard.d(new byte[]{-105,-105,99,70,37}, 196) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-3,-106,-76,83}, 186), com.pp.gossiphub.Guard.d(new byte[]{49,-2,-39,-95,-99}, 114) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,116,28,42,-48,-17}, 27), com.pp.gossiphub.Guard.d(new byte[]{-46,-40,-80,-122,116,75}, 151) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{34,-63,-18}, 101), com.pp.gossiphub.Guard.d(new byte[]{39,26,-13,-50}, 96) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{100,2,48,-64,-24}, 40), com.pp.gossiphub.Guard.d(new byte[]{-106,-127,-119,123}, 193) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{121,18,48,-33}, 62), com.pp.gossiphub.Guard.d(new byte[]{100,41,12,-22,-48}, 39) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{56,-46,-2,-120,-66,65}, 125), com.pp.gossiphub.Guard.d(new byte[]{-8,-75,-102,121,21,123,83,-41,-33,-75,-99,105,84}, 185) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,60,-43}, 90), com.pp.gossiphub.Guard.d(new byte[]{-125,-122,111,82}, 196) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,14,60,-52,-28}, 44), com.pp.gossiphub.Guard.d(new byte[]{-97,-97,107,78,45}, 204) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-34,-4,-117}, 114), com.pp.gossiphub.Guard.d(new byte[]{25,22,-15,-39,-91}, 90) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-64,-22,-122,-80,70,121}, 133), com.pp.gossiphub.Guard.d(new byte[]{-62,-56,-96,-106,100,91,97,79,95,-36,-46,-77,-120,110}, 135) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-117,-82,71}, 204), com.pp.gossiphub.Guard.d(new byte[]{-107,-108,125,92}, 210) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,1,53,-57,-19}, 37), com.pp.gossiphub.Guard.d(new byte[]{-60,-62,-76,-109,118}, 151) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,119,27,50}, 25), com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71}, 184) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-126,-88,64,118,4,59}, 199), com.pp.gossiphub.Guard.d(new byte[]{103,63,31,-30,-63,-83,-62,46,0,122,48,24,-18,-36,-93}, 40) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{101,4,45}, 34), com.pp.gossiphub.Guard.d(new byte[]{-113,-126,107,86}, 200) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-3,-107,-71,75,97}, 177), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-74,-111,112}, 153) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{99,11,33,-47,-27,-104}, 38), com.pp.gossiphub.Guard.d(new byte[]{-29,-85,-127,113,69,56}, 166) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,17,49,-40}, 63), com.pp.gossiphub.Guard.d(new byte[]{80,93,56,30,-4}, 19) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{103,22,32,-57,-11}, 52), com.pp.gossiphub.Guard.d(new byte[]{-40,-49,-69,-98,98,6,6,11,-22,-52}, 139) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-103}, 150), com.pp.gossiphub.Guard.d(new byte[]{-126,-127,110,81}, 197) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-103,-79,69,119,29}, 213), com.pp.gossiphub.Guard.d(new byte[]{-62,-56,-70,-114,102}, 142) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103), com.pp.gossiphub.Guard.d(new byte[]{104,37,0,-26,-44}, 43) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-35,-7,-109,-89,83,106}, 152), com.pp.gossiphub.Guard.d(new byte[]{20,30,-22,-36,-86,-107}, 81) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,-49,-28}, 107), com.pp.gossiphub.Guard.d(new byte[]{6,5,18,-19}, 65) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-7,-111,-91,87,125}, 181), com.pp.gossiphub.Guard.d(new byte[]{54,-4,-50,-78,-102}, 122) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-27,-13,-37,-66,-120,126,94}, 97));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-93,119,82,41,39,-5,-33,-74}, 190), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-36,-70,-120,109,71,62,1,-41,-49,-81,-127,97,124,32,20,-30,-3,-46,-72}, 175), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{27,27,-11,-44,-86,-128,44,12,-85,-52,6,72,97,97,37,-60,-27,-48,97,7,52,62,91,-117,-37,-3,-14,120,17,102,-43,-12,-107,-50,-111,54,17,46,74,-109,-53,-20,-2,104,1,120,5,-93,-68,98,-127,39,53,-109,61,91,-80,26,-71,-34,59,86,115,74,-13,-108,-31,80,111,8,82,12,-84,-89,-87,-50,40,70,99,90,-29,-124,-21,64,-97,56,40,60,93,-86,-39,-2,-59,118,18,83,-45,-14,-105,-5,-113,40,18,44,77,-70,-55,-17,-32,-90,69,98,101,-30,-121,-8,-65,-40,49,92,124,125}, 83)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{0,-1,-15,-95,-124,123,117,37,1,-28}, 112), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-17,-55,-95,-126,100,118,60,2,-22,-64,-93,-111,99,76}, 142), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{77,33,25}, 47))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-91,-104,127,90,58,82,-88,-119,-79,-54,110,71,110}, 205))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{92,39,6,-31,-61,-11,-63,34,88,101,7,-20,-121}, 52).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{16,45,-30,-52,-81,-128,103,70,38,2,-1,-112,-16}, 80);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-93,-98,125,88,52,92,-86,-117,-73,-52,108,69,16}, 203) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-48,-82,-108,-98,106,84,51,21}, 162), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{103,91,39,19,-27,-39,-96,-128,84}, 21), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-13,-4,-33,-79,-103,67}, 128), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-45,-36,-65,-111,121,98}, 160), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-10,-52,-74,-128,116,118,81,51,37}, 132), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{24,-23,-56,-92,-126,94}, 107), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{4,-11,-44,-72,-106,75}, 119), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{31,25,8,-11,-33,-65}, 63)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{6,13,-3,-47,-15,-79,99,66}, 85),
                com.pp.gossiphub.Guard.d(new byte[]{-59,-54,-86,-115,103,66,52,44,94,-23,-45,-5}, 134) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-69,-42,-80,-114,114,22,7,53,-34,-110,-9,-48,104,79,32,9,-85,-39,-88,-98,98,85,101,5,-10,-42,-82,-115,-98,106,84,63,26,-10,-43,-95,-41,-12,-75,-64,83,-24,-44,-94,-128,46,64,45,5,-1,-56,-92,-57,117,70,37,13,-94,-49,-91,-70,-102,120,88,117}, 155));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{8,5,-32,-58,-76,-58,35,4,17,13,-30,-53,-38,-86,-114}, 75),
                    com.pp.gossiphub.Guard.d(new byte[]{-98,-124,111,64,106,42,-25,-50,-88,-106,36,76,48,65,-46,-16,-35,-74,-103,111,73,121,30,-27,-39,-72,-44,103,90,52,80,-21,-36,-94,-100,111,69,62,6,-85,-122,-96,-118,119,71,51,64,30,-16,-60,-4,-115,123,85,45,18,-74,-44,-70,-105,50,69,49,31,-82,-20,-68,-101,102,80,104,8,-12,-123,-120,-116,97,74,96,9,31,-15,-55,-66,-44}, 206));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-8,-66,-120,111,66,102,39,-3,-45,-93,-110,115,63,22,16,29,-29,-102,-107,-114,57,22,103,65,-93,-101}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{75,82,58,16,-9,-57,-14,-94,100,78,41,8,-84,-51,-72,-122,101,7,50,13,-31,-125,-90,-109,111,111,90,50,11,-11,-106,-7,-99,121,66,48,6,-77,-58,-80,-126,104,75,57,76,-8,-34,-88,-113,98,6,109,85,-82,-112,-12,-48,-42,62,92,50,31,-70,-51,-71,-121,54,96,58,31,-3,-46,-69,-49,66,91,98}, 24));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{23,0,-32,-36,-1,-73,121,93,43,77,-86,-117,-103,-103,109,66,34}, 86),
                    com.pp.gossiphub.Guard.d(new byte[]{67,87,37,84,-46,-57,-91,-97,34,104,36,30,-18,-118,-67,-121,39,85,49,5,-15,-42,-31,-110,-98,110,84,56,91,-5,-52,-84,-104,54,83,61,1,-9,-97,-16,-69,111,93,108,56,-6,-52,-83,-125,38,81,43,67,-15,-42,-87,-85,-99,117,28,8,27,-1,-35,-9,-34,34,6,99,31,-30,-103,-17,-63,45,106,42,25,-3,-120,-17,-46,55,20,46,17,-88,-128,-112,-2,-87,105,73,56,22,-72,-97,-25,-51,36,94,33,88,-66}, 23));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{15,4,-29,-57,-69,-53,38,99,49,6,-18,-127,-26,-1,-68,114,83,40,14}, 76),
                    com.pp.gossiphub.Guard.d(new byte[]{86,92,60,29,-30,-43,-17,-83,98,69,37,25,-91,-120,-127,-109,96,72,99,13,-13,-128,-3,-79,-110,111,79,122,31,-22,-40,-69,-43,96,91,55,81,-12,-35,-95,-99,104,68,61,7,-88,-58,-88,-127,36,87,35,17,-96,-34,-50,-83,-112,98,26,54,10,-73,-6,-70,-105,120,18,7,17,-29,-37,-88,-52,109,69,59,72,-18,-56,-93,-115,109,75,53,5,95,-10,-46,-80,-97,52}, 21));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-14,-72,-118,126,86,121,58,-18,-58,-76,-121,96,18,121,61,-18,-42,-19,-96,125,4,105,89,-73,-106,-20}, 190),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-83,-117,99,70,48,67,-50,-60,-74,-70,-110,49,28,62,20,-19,-35,-91,-42,97,85,33,21,-12,-60,-17,-126,104,90,46,6,-87,-128,-10,-53,52,20,115,75,-95,-63,-47,-70,-35,104,90,42,89,-51,-39,-70,-102,119,88,114,61,-26,-127,-18,-92,98,93,43,5,-31,-61,-26,-119,97,85,39,13,-13,-65,-36,-72,-123,116,84,61,88,-90,-122,-27,-44,114,64,52,80,-19,-62,-94,-113,96,79,45,70}, 169));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{10,31,-3,-57,-22,-94,119,77,53,7,-95,-122,-97,-100,-110,115,72,46,89,-39,-37,-70}, 75),
                    com.pp.gossiphub.Guard.d(new byte[]{100,35,10,-82,-17,-93,-124,121,93,104,38,-22,-55,-28,-116,108,1,12,58,8,-8,-48,-5,-105,118,92,50,86,-31,-37,-13,-128,116,86,38,2,-31,-116,-86,-122,101,8,52,18,-28,-48,-80,-62,96,84,31,49,19,-1,-34,-10,-39,119,69,118,1,-5,-44,-75,-99,117,15,15,24,-8,-60,-25,-83,122,78,48,0,-92,-120,-30,-78,112,122,91,57,82}, 49));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{3,48,23,-13,-49,-9,-38,74,77,37,17,-16,-108,-11,-46,86,85,34,29}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{-32,-90,-115,102,12,45,24,-26,-59,-25,-110,109,65,99,6,-13,-49,-49,-70,-110,107,85,118,89,-3,-39,-94,-112,102,19,51,31,-23,-113,-81,-128,99,94,36,29,-88,-56,-76,-59,116,81,39,18,-27,-21,-110,-3,-99,117,94,121,12,-10,-58,-11,-75,99,66,61,9,-81,-63,-65,-52,71,69,42,3,-89,-16,-92,-120,118,71,111}, 176));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{45,-27,-23,-37,-79,-36,89,67,41,25,-28,-59,-11,-36,94,83,41,80,-61,-40,-29,-52,57,26,121,65}, 97),
                    com.pp.gossiphub.Guard.d(new byte[]{-2,-87,-121,111,74,60,71,-54,-64,-78,-122,110,13,96,58,16,-23,-39,-87,-38,117,93,33,19,-7,-108,-5,-61,60,2,127,94,-92,-116,-86,-124,109,8,51,7,-11,-124,-106,-116,109,79,92,53,93,-48,-51,-12,-39,77,89,37,0,-28,-61,-67,-125,100,74,42,77,-28,-62,-83,-127,40,75,35,19,-31,-49,-79,-63,97,109,91,125,30,-9,-43,-70,-109,114,82,117,7,-14,-44,-76,-100,118,0}, 173));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-39,-62,-94,-102,57,103,51,1,-80,-119,-18,-66,124,78,47,13}, 152),
                    com.pp.gossiphub.Guard.d(new byte[]{98,52,4,-77,-13,-92,-124,96,3,25,13,-5,-118,-67,-121,39,71,48,16,-20,-49,-96,-108,-102,62,73,61,11,-23,-103,-71,-103,114,21,39,4,-5,-59,-77,-121,46,126,45,13,-17,-119,-25,-57,64,68,55,23,-94,-114,-32,-117,-117,111,94,52,90,-22,-56,-78,-109,113,20,50,28,-24,-60,-90,-125,104,2}, 54));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{15,4,-29,-57,-69,-53,38,117,45,13,-15,-127,-26,-1,-68,114,83,40,14,-4,-54,-92}, 76),
                    com.pp.gossiphub.Guard.d(new byte[]{-35,-59,-88,-127,41,107,40,15,-21,-41,-17,-62,81,73,81,45,93,-77,-101,-106,-112,110,82,37,85,-5,-63,-14,-77,127,64,61,25,-23,-39,-71,-55,110,85,41,8,-92,-57,-80,-114,112,123,81,42,18,-69,-100,-7,-116,118,70,117,53,-29,-62,-67,-119,47,65,63,76,-57,-59,-86,-125,39,112,36,8,-10,-57,-17}, 141));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{34,-28,-50,-87,-120,44,105,51,25,-23,-44,-75,-59,44,110,35,25,-96,-45,-56,-13,-36,41,15,105,81}, 113),
                    com.pp.gossiphub.Guard.d(new byte[]{45,-8,-48,-66,-103,109,24,4,2,-12,-45,-74,-34,49,85,33,26,-24,-34,-21,-98,104,90,32,3,-15,-124,-80,-106,96,71,90,126,85,-83,-106,-24,-52,40,30,118,20,-6,-41,-14,-123,113,95,110,56,-30,-57,-91,-118,99,7,10,19,-86}, 126));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-54,-33,-67,-121,42,114,36,20,-93,-124,-31,-77,-113,123,88,56}, 139),
                    com.pp.gossiphub.Guard.d(new byte[]{17,5,-13,-126,-128,-107,-117,113,16,8,26,-22,-103,-84,-104,54,84,33,7,-3,-36,-79,-101,107,13,56,10,-6,-38,-24,-122,104,65,100,16,-11,-56,-76,-68,-106,61,111,58,28,-4,-104,-8,-42,83,85,32,6,-79,-97,-17,-70,120,94,41,5,-87,-37,-73,-125,96,64,99,3,-17,-39,-53,-73,-112,121,21}, 69));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{107,40,15,-21,-41,-17,-62,82,84,94,51,20,-14,-38,-6,-33,56,112,51,24,-25}, 40),
                    com.pp.gossiphub.Guard.d(new byte[]{50,-24,-61,-44,-2,-66,115,82,52,10,-76,-105,-123,-127,117,94,59,31,-15,-113,-95,-97,44,108,47,4,-5,-121,-96,-105,107,78,98,5,-14,-16,-50,-71,-109,108,84,121,94,-73,-62,-76,-124,51,115,33,0,-29,-41,-19,-125,121,10,5,7,-28,-51,-27,-78,98,78,52,5,81}, 98));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{44,-22,-36,-69,-98,58,123,33,7,-9,-58,-89,-45,58,124,49,23,-82,-31,-70,-59,42,27,125,87,-81}, 127),
                    com.pp.gossiphub.Guard.d(new byte[]{25,12,-28,-62,-91,-111,36,112,54,0,-25,-6,-110,-3,-103,117,78,60,10,-73,-62,-76,-122,116,87,37,80,-4,-38,-84,-117,110,10,97,89,-86,-108,-16,-44,42,2,32,14,27,-66,-55,-67,-117,58,108,54,27,-7,-42,-65,-45,94,71,126}, 74));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-44,-63,-89,-99,60,100,46,30,-83,-118,-21,-71,121,77,34,2}, 149),
                    com.pp.gossiphub.Guard.d(new byte[]{117,33,47,94,-36,-55,-81,-107,52,108,54,6,-75,-64,-68,-46,112,69,59,1,-32,-51,-65,-113,41,92,38,22,-10,-124,-94,-116,101,0,76,41,20,-24,-40,-78,-39,75,86,48,16,-76,-100,-14,-73,113,92,58,77,-93,-117,-98,-100,122,69,41,69,-9,-45,-89,-124,100,63,95,51,5,-17,-45,-76,-99,57}, 33));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-113,107,87,111,66,-60,-50,-38,-84,-102,101,27,124,89,-33,-46,-69,-122}, 168),
                    com.pp.gossiphub.Guard.d(new byte[]{55,-17,-58,-81,-61,65,78,41,49,13,-79,-100,-98,-108,124,74,48,15,-75,-37,-95,-46,86,85,34,29,-83,-54,-71,-123,100,8,35,20,-22,-44,-89,-115,118,78,31,120,93,-24,-38,-86,-39,89,71,38,25,-19,-109,-67,-125,48,99,33,14,-25,-117,-100,-120,100,82,35,75}, 103));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{97,52,2,-10,-110,-109,-119,127,79,62,31,-85,-126,-124,-119,127,6,9,18,-83,-126,-13,-43,-49,55}, 54),
                    com.pp.gossiphub.Guard.d(new byte[]{17,4,-20,-6,-35,-87,-36,76,91,47,29,-69,-106,-80,-102,103,87,35,80,-5,-49,-65,-117,110,94,105,31,-26,-48,-96,-60,43,19,108,82,74,-82,-108,-4,-102,116,93,120,3,-9,-59,-12,-90,124,93,63,12,-27,-115,-128,-99,36}, 66));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{82,71,37,31,-94,-6,-84,-100,43,12,105,59,-9,-61,-96,-128}, 19),
                    com.pp.gossiphub.Guard.d(new byte[]{37,-15,-33,-18,-84,121,95,37,68,-36,-58,-74,-59,112,76,98,0,-11,-21,-47,-80,-99,111,95,121,12,-10,-58,-90,-44,114,92,53,80,-4,-39,-92,-104,104,66,105,59,-26,-64,-96,-60,44,2,7,1,12,-22,-99,-13,-37,78,76,42,21,-7,-107,-89,-125,119,84,52,79,-17,-61,-75,-97,99,68,45,73}, 113));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{112,61,24,-2,-36,-30,-51,77,70,39,6,-88,-127,-26,-94,97,78,49}, 51),
                    com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-113,96,10,10,7,-18,-56,-74,-56,35,99,44,13,16,-66,-110,-4,-66,116,92,42,16,-17,-107,-69,-127,50,118,53,2,-3,-115,-86,-103,101,68,104,3,-12,-54,-76,-121,109,86,46,127,88,-67,-56,-70,-118,57,121,39,6,-7,-51,-13,-99,99,16,3,1,-18,-57,-21,-68,104,68,50,3,-85}, 174));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{1,5,-15,-56,-85,-51,78,82,58,8,-5,-44,-26,-51,73,66,58,65,-52,-23,-112,-3,-50,46,10,112}, 82),
                    com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-111,121,88,46,89,-53,-61,-73,-110,113,31,114,20,-2,-37,-85,-97,44,95,43,27,-17,-62,-78,-59,119,87,35,6,-27,-65,-106,-20,-47,41,15,105,81,-73,-41,-69,-112,51,70,48,0,-81,-5,-93,-128,100,73,34,72,-53,-48,-21}, 191));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,108,52,30,-18,-99,-6,-37,73,73,61,18,-14}, 197),
                    com.pp.gossiphub.Guard.d(new byte[]{36,-18,-34,-19,-83,126,94,38,69,-45,-57,-75,-60,119,77,97,1,10,-22,-46,-79,-102,110,92,120,3,-9,-59,-89,-45,115,95,52,79,-3,-38,-91,-97,105,65,104,52,-25,-61,-95,-61,45,1,6,62,13,-23,-100,-12,-38,77,77,37,20,-6,-108,-96,-126,116,85,43,78,-20,-62,-78,-98,96,69,34,72}, 112));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{3,48,23,-13,-49,-9,-38,92,86,50,4,-14,-51,-13,-44,49,119,42,3,-2}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{126,36,15,-32,-118,-118,-121,110,72,54,72,-93,-25,-81,-123,-115,121,68,124,84,-70,-5,-73,-104,101,65,116,28,-32,-111,-105,-118,99,94,108,13,-8,-58,-91,-57,98,87,43,19,-26,-50,-73,-79,-34,59,28,47,27,-23,-104,-106,-122,101,88,42,82,-2,-62,-17,-94,98,79,32,74,-33,-55,-85,-109,96,10}, 46));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{18,20,30,-7,-40,-4,-71,99,73,57,4,-27,-107,-4,-66,115,73,112,35,-8,-125,-20,-39,63,25,97}, 65),
                    com.pp.gossiphub.Guard.d(new byte[]{-103,-116,100,66,37,17,-92,-16,-74,-128,103,122,18,125,25,-11,-50,-68,-118,55,66,52,6,-12,-41,-91,-48,124,90,44,11,-18,-118,-31,-39,42,20,112,84,-86,-126,-96,-114,-101,62,73,61,11,-70,-20,-74,-101,121,86,63,83,-34,-57,-2}, 202));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-24,-67,-109,105,8,16,2,-14,-127,-26,-1,-83,109,89,62,30}, 169),
                    com.pp.gossiphub.Guard.d(new byte[]{50,-28,-44,-29,-93,116,84,80,115,41,-3,-53,-6,-115,119,23,55,0,-32,-36,-65,-112,100,74,110,25,-19,-37,-71,-55,105,73,34,69,-9,-44,-85,-107,99,119,30,14,29,-3,-33,-7,-41,55,112,52,7,-25,-110,-2,-48,91,91,63,14,-28,-118,-70,-104,98,67,33,68,-30,-52,-72,-108,-106,115,88,114}, 102));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-117,-120,111,75,55,79,-94,-18,-72,-90,-103,120,82,123,92,-71,-1,-78,-101,102}, 200),
                    com.pp.gossiphub.Guard.d(new byte[]{-32,-90,-115,102,12,8,5,-32,-58,-76,-54,37,107,59,27,-26,-59,-47,-2,-46,60,126,52,28,-22,-48,-81,-43,123,65,114,54,-11,-62,-67,-51,106,89,37,4,-88,-61,-76,-118,116,71,45,22,-18,-65,-104,-3,-120,122,74,121,57,-25,-58,-71,-115,51,93,35,80,-61,-63,-82,-121,43,124,40,4,-14,-61,-21}, 176));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{118,48,2,-27,-60,-32,-99,-121,109,93,40,9,-71,-112,-102,-105,109,20,31,4,-65,-112,-3,-37,61,5}, 37),
                    com.pp.gossiphub.Guard.d(new byte[]{-36,-53,-95,-119,104,94,105,59,-13,-57,-94,-127,47,2,36,14,11,-5,-49,-4,-113,123,75,63,18,-30,-107,-89,-121,115,86,53,79,-90,-100,-31,-39,63,25,97,71,-25,-53,-96,-61,118,64,48,127,43,-13,-48,-76,-103,114,24,27,0,-69}, 143));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-24,-67,-109,105,8,16,2,-14,-127,-26,-1,-83,109,89,62,30}, 169),
                    com.pp.gossiphub.Guard.d(new byte[]{-123,-111,127,14,12,25,-1,-59,-28,-68,102,86,101,16,-20,-126,-96,-107,-117,113,80,61,15,-1,-103,-84,-106,102,70,116,18,-4,-43,-16,-100,121,68,56,8,-30,-119,-101,-122,96,64,100,76,-94,-25,-95,-84,-118,61,19,123,46,-20,-54,-75,-103,53,71,35,23,-12,-44,-17,-113,99,85,63,3,-28,-51,-23}, 209));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{22,28,-12,-62,-88,-105,33,12,8,5,-32,-58,-76,-58,35,4,4,7,-20,-45}, 83),
                    com.pp.gossiphub.Guard.d(new byte[]{120,45,3,-7,-104,-89,-118,124,82,35,79,-31,-61,-20,-119,101,72,58,3,-88,-123,-108,-118,97,74,96,57,12,-14,-47,-5,-98,107,87,39,18,-6,-61,-67,-46,55,16,59,15,-3,-116,-118,-102,121,68,62,70,-22,-42,-29,-82,110,67,84,126,43,-3,-41,-81,-100,54,23,126,52,-6,-57,-69,-36,82,78,32,77,-8,-62,-70,-45,40,96,35,8,-9,-125,-2,-36,32,43,14,109,80,-69,-1,-73,-99,101,81,44,84,-81,-113,-15,-61,63,30,100,66}, 57));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-127,-108,98,89,43,77,-86,-117,-120,-122,105,85,34,69,-57,-52,-85,-113,32,93,81,50,15,-17}, 210),
                    com.pp.gossiphub.Guard.d(new byte[]{-117,-110,122,80,55,7,-78,-30,-75,-99,120,72,108,40,-27,-64,-90,-53,38,64,42,23,-25,-45,-32,-18,-50,45,12,107,90,-79,-41,-91,-42,116,90,42,82,-14,-59,-68,-102,98,65,107,9,-26,-63,-87,-58,115,69,47,23,-28,-119,-97,-8,-35,104,90,42,89,-39,-57,-90,-103,109,19,1,20,-30,-39,-85,-61,44,110,60,12,-6,-34,-26,-122,113,80,54,14,-19,-6,-52,-3,-81,126,72,47,29,-73,-58,-76,-115,96,18,62,5,-5,-114,-76,-125,126,88,105,28,-26,-44,-94,-127,119,2,34,15,22,-16,-50,-4,-35,58,91,55,22,-28,-47,-12,-112,125,88,62,79,-22,-33,-93,-101,121,9,42,8,-23,-42,-80,-61,118,78,96,116,75,-83,-116,-6}, 216));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{47,-25,-41,-91,-77,-34,95,69,43,27,-22,-53,-9,-34,88,85,43,82,-35,-58,-31,-50,63,28,123,67}, 99),
                    com.pp.gossiphub.Guard.d(new byte[]{-27,-80,-104,118,81,37,80,-61,-53,-69,-119,103,10,32,6,-89,-62,-73,-117,115,70,46,23,17,-78,-99,-71,-107,110,92,42,87,-30,-44,-90,-108,119,69,112,3,-21,-37,-87,-121,42,1,121,74,-76,-107,-12,-54,34,64,46,59,94,-23,-35,-85,-38,76,86,59,25,-10,-33,-13,-66,103,30}, 182));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{123,16,88,-42,-61,-95,-101,51,98,61,17,-10,-114,-21,-52,88,90,44,13,-29}, 58),
                    com.pp.gossiphub.Guard.d(new byte[]{-125,-105,101,20,18,59,-79,-15,-70,-102,98,12,27,6,-24,-47,-25,-50,113,81,49,12,-14,-128,-8,-84,-104,121,85,122,14,-16,-46,-72,-43,85,122,114,62,-34,-122,-18,-103,99,11,41,27,-23,-63,-78,-59,34,3,49,4,-14,-23,-37,-3,-109,105,94,60,10,-28,-106,-76,-127,103,93,60,17,-5,-57,-82,-115,103,70,48,70,-89,-11,-75,-127,102,70,97,3,6,-3,-47,-71,-120,58,106,57,17,-13,-107,-4,-60,32,1,61,28,-89,-115,-29,-53,76,72,59,19,-90,-115,-16,-47,50,76,51,118,94,-78,-100,-113,-113,107,90,56,86,-67,-123,-21,-62,124,67,102,64}, 215));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{122,41,17,-29,-123,-122,-126,97,74,53,47,94,-69,-100,-119,-97,106,76,56,4,-16}, 41),
                com.pp.gossiphub.Guard.d(new byte[]{3,6,-15,-109,-112,-112,115,68,59,29,-84,-8,-85,-97,109,7,41,11,-92,-41,-86,-124,32,126,78,45,91,-24,-102,-66,-103,122,83,117,4,-14,-43,-76,-48,109,75,43,3,-7,-49,-23,-118,110,65,101,1,-25,-53,-75,-109,-33,109,82,124,2,-11,-52,-8,-108,119,91,116,1,-9,-62,-92,-128,124,72,108,2,-28,-119,-7,-57,114,68,52,67,-29,-49,-71,-85,-105,112,89,117}, 86));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-52,-27,-123,-84}, 139).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-38,-13}, 128).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{108,122,8,56,-48}, 32).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{123,2,52,-45,-31}, 40).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{121,12,58,-47,-29}, 42).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-43,-3,-127,-77,89}, 153).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{17,57,-51,-1,-107}, 93).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-31,-83,-114,115,107,30,28,16,-9}, 163)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-38,-38,-73,-104,50,126,30}, 150)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-123,-121,100,77,101,50,-30,-50,-76,-123}, 201)));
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
            com.pp.gossiphub.Guard.d(new byte[]{21,42,1,-28,-62,-80,-103,60,80,56,30,-96,-35,-72}, 58), com.pp.gossiphub.Guard.d(new byte[]{125,2,-23,-36,-70,-120,97,4,50,11,-31,-55,-23,-106,113}, 82), com.pp.gossiphub.Guard.d(new byte[]{-74,-53,-75,-97,123,27,32,7}, 153), com.pp.gossiphub.Guard.d(new byte[]{-21,-112,119,14,34,54,16,-78,-49,-82}, 196),
            com.pp.gossiphub.Guard.d(new byte[]{111,41,27,-13,-40,-76,-120,54,90,62,24,-70,-57,-90}, 64), com.pp.gossiphub.Guard.d(new byte[]{-125,-81,-117,125,73,104,7,-31,-58,-20,-119,114,85,16,60,20,-14,-108,-87,-116}, 172), com.pp.gossiphub.Guard.d(new byte[]{54,92,54,2,-12,-101,-78,-106,115,31,46,30,-94,-50,-94,-124,38,91,50}, 25)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{56,31}, 75);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{5,28,-10,-46,-4,-42,40,9,104,87,-88,-107,-5,-125,96,94,51,64}, 96) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{-91,-58,-89,-118,89,86,39,12,-16,-60,-97,-66,-102,119,28,105,68,-74,-36,-78,-128,58,90,38,30,-3,-117,-17,-117,110,68,36,74,-72,-99,-9,-58,59,4,108,18,-13,-49,-36,-15,-39,56,20,53,22,-11,-24,-91,-106,123,65,55,46,-15,-53,-92,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,107}, 138);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{101,9,37,-48,-15,-111,-95,-85,86,0}, 38) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{31,113,14,-27,-56,-82,-100,117,24,52,28,-6,-100,-77,-127,96,112,62,31,-29,-56,-81,-102,123,7,105,22,-3,-48,-74,-124,109,48,92,52,18,-69}, 63) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{98,2,51,-71,-117}, 55)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-16,-121,-75,71,94,115,24,0}, 163) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{116,0,39,-45,-14,-104,-27}, 53));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{58,-50,-19,-103,-76,94}, 123).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{27,57,-54,-122,-14}, 78)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{-109,-79,66,14,122}, 198));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{37,-37,-24,-32,-44}, 112)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{109,24,40,-36,-5,-108,-67,107}, 62) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-41,-31,-128,-78,81,121,90}, 150));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-117,-67,92,102,5,45}, 202).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{65,103,20,92,-88}, 20)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{83,89,62,30,-71,-22,-72,-103,97,20,60,0,-79,-26,-90,-100,121,89,42,6,-87,-27,-90,-107,113,65,49,66,-87,-14,-48,-79,-119,60,116,20,80,-74}, 29))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{7,32,-35,-25,-40}, 86));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-74,-101,125,92,52,19,-5,-57,-93,-117,37,4,103}, 151)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-5,-70}, 167), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{16,14,9,-22,-61}, 42)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{116,3,40,-44}, 35), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{10,29,-14,-50,-80,-106,112,22,51,27,-31,-110}, 93) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-127,-76,-80,-34,123,85,53,19,-22,-48,-9,-102,122,85,55,27,-1,-41,-31,-64,35}, 161));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{59,-51,-20,-106,-75,93}, 122));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{37,-45,-12,-112,-86}, 119), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-35,-65,-98,106,77,57,9,-17,-118,43,104,-91,6,4,17,-9,-51,-20,-77,-122,112,94,53,21,-3,-103,-76,-98,96,80,116,23,-13,-59,-79,-63,32,3}, 147));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{97,121}, 32).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{99,43,16,-26,-48,-31,-121,-98,115,88,124,25,-11,-40,-86,-109,54,83,61,1,-31,-59,-4,-49,122,69,41,5,-86,-35,-87,-105,38,118,61,13,-31,-127,-127,-77,-110,51}, 38));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{104,6,52,-60,-20}, 36).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{8,38,-44,-28,-116,-1,-42,80,125,3,90}, 68) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-117,127,83,42,10,-83,-116,41,106,-85,8,103,37,-22,-51,-83,-111,59,0}, 211) + cn + com.pp.gossiphub.Guard.d(new byte[]{-90,-123,-72,-61,34,109,54,113}, 134) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-128,101,71,59,65,98,31,28,-3,-81,126,86,60,27,-29,-106,-106,-101,122,92,34,80,-96,-114,-97,-125,104,65,44,28,-12,-122,-22,-60,80,86,32,7,26,-66,-101,-4,-70,106,73,52,14}, 198));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{64,75,63,19,-22,-54,-19,-60,72,69,32,6,-12,-122}, 19) + cn + com.pp.gossiphub.Guard.d(new byte[]{-103,58,119,-76,21,24,5,-68}, 185) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{74,65,57,21,-16,-48,-13,-46,-13,-80,-19,78,-83,-17,-92,-125,103,91,125,70}, 25) + cn + com.pp.gossiphub.Guard.d(new byte[]{106,73,-12,-121,-26,-93,113,70,46,91,-96}, 74) + en + com.pp.gossiphub.Guard.d(new byte[]{7,102,25,-92,-125,-114,-105,46}, 39) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{70,86,51,21,-23,-113,44,109,-82,11,25,12,-28,-62,-91,-111,36,96,45,8,-18,-20,-98,-14,-36,93,79,60,20,-73,-103,-11,-74,124,93,34,4,-81,-127,-19,-96,110,92,44,4,-89,-128,-27,-91,115,82,45,25}, 20));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-115,-98,126,70,101,52,-1,-53,-89,-122,102,1,3,55,31,-14,-49,-5,-71,107,77,62,5,-16,-58}, 204)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-37,-81,-125,-102,122,29,124,-103,26,27,-8,-41,85,90,61,29,-31,-117,-16}, 131) + cn + com.pp.gossiphub.Guard.d(new byte[]{-10,-43,104,19,114,52,-2,-54,-68,-118,117,17,106}, 214) + en + com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-100,-33,62,113,42,85}, 162) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{102,54,19,-11,-55,-17,12,-115,-114,107,57,-20,-60,-94,-123,113,4,0,13,-24,-50,-52,-2,-46,60,104,47,11,-1,-46,-10,-38,52,116,55,28,-29,-113,-31,-51,64,78,60,12,-28,-121,-32,-59,69,83,50,13,-7}, 52));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-59,-42,-74,-114,45,76,71,51,31,-2,-34,-7}, 132) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-6,-52,-94,-123,-101,62,29,-66,-5,56,-103,-8,-78,120,15}, 100) + en + com.pp.gossiphub.Guard.d(new byte[]{119,10,-75,-9,-67,-56}, 87) + cn + com.pp.gossiphub.Guard.d(new byte[]{-79,-52,-17,-87,96,22}, 145) + gm + com.pp.gossiphub.Guard.d(new byte[]{-20,-105,42,101,62,73}, 204) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{18,58,31,-7,-59,-5,24,-103,-102,119,37,-16,-64,-13,-79,126,89,33,29,-83,-125,-21,-83,108,69,52,70,-86,-124,-122,-116,100,82,88,39,93,-77,-101,-106,-100,110,82,58,85,-78,-109,-109,-127,96,67,55}, 64));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-5,-66,-120,102,65,39,66,-87,-27,-47,-2}, 168) + en + com.pp.gossiphub.Guard.d(new byte[]{85,118,51,112,-47,83,65,110}, 117) + cn + com.pp.gossiphub.Guard.d(new byte[]{-122,39,100,-95,2,6,13,95}, 166) + gm + com.pp.gossiphub.Guard.d(new byte[]{-72,85,86,87,52,127,36,95}, 152) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{83,104}, 31).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-15,-59,-73,-99,48,77,55,29,-19,-40,-71,-116,108,7,50,10,-92,-17,-76,-49}, 117) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-19,-61,43}, 205) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-65,-100,96,77,38,9,-17,-118,43,104,-91,6,6,11,-18,-46,-83,-123,-117,123,29,109,91,-5,-38,-84,-98,121,91,116,28,-32,-111,-94,-118,97,93,41,5,-86,-50,-87,-118,99,5,48,12,-94,-45,-91,-71,-116,120,79,51}, 178));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{11,3,-13,-63,-81,-62,116,78,83,49,30,-9,-34,-66,-39,53,9,118,57,-30,-99}, 71) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-30,-106,-66,78,115,14,62}, 118).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-117,-124,124,3,14,23,-82,-65}, 198) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{76,-30,-60,-23}, 108) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{3,24,-93}, 79) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{110,9,-29,-50,-71,-121,47,83,102,0,-4,-54,-79,-107,32,118,80,125,8,-13,-45,-86,-40,112,87,56,17,-77,-102,-100,-111,119,20,109,32,-3,-124}, 78) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{26,23,-19,-108,-65,-105,103,85,35,78,-28,-33,-21,-90,127,6}, 87) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{105,71,-54,-45,-22}, 72) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{2,40,14,9,-1,-47,-75,-97,52}, 34)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{102,17,33,-60,-12,-113,-96,69}, 53).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-36,-53,-65,-102,110,10,10,7,-18,-56,-74,-60,40}, 143) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-18,-84,111,95,35,31,-19}, 206));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{3,25,-18,-52,-70,-108,38,13}, 76)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{75,-95,-115,-127,-2,-42}, 98)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{101,-122,3,0,-31,-94,-112,127,79,56,91,-39,-42,-79,-103,101,21,124}, 69)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{115,89,-75,-119,-10,-34,33,3,98}, 90));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{81,114,47,108,-51,95,78,38,5,-88,-118,-8,-59,47}, 113)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{66,85,61,24,-24,-116,-120,-123,96,70,52,70,-82}, 17) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{70,-93,-124,-127,-115,96,82,91,126,86,-87,-117,-22,-40}, 102) : com.pp.gossiphub.Guard.d(new byte[]{61,125,43,10,-11,-47,-78,-110,52}, 29))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{10,38}, 72).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{88,72,48,23,-70,-5,-73,-104,101,65,116,50,-30,-63,-68,-122,107,73,108,67,-55,-58,-95,-119,117,5}, 30) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-92,-33,-30,-90,101,114,77,125}, 132) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{80,92,35,78,-20,-38,-86,-125,101,73,37,10,-32,-124,-79,-121,114,79,74,44,30,-7,-56,-6,-116,104,83,55,1,-15,-41,-14,-112,101,91,33,0,-19,-33,-93,-118,105,75,42,28}, 17));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-42,-38,-94,-127,44,105,37,6,-5,-45,-26,-92,116,83,46,8,-27,-5,-97}, 144)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-128,-86,70,112,6,57}, 197);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-67}, 178).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{9,21,-6,-45,-78,-126,102,20,32,23,-27,-112,-69,-127,45}, 91) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{121,39,6,-7,-35,-74,-106,49,-46,-49,-52,-83,-32,-92,-119,98,8,17,7,-23,-47,-90,-62,106,69,90,46,14,-68,-23,-75,-102,115,82,34,6,-76,-43,-89,-99,124}, 56));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-112,-114,99,116,91,41,15,-69,-40,-74,-105,100,66,48,16,-77,-58,-66,-48}, 194) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{4,9,-20,-54,-80,-62,114,69,75,126,9,-13,-101}, 71) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-55,-88,-101,127,80,48,83,112,49,114,-49,77,66,32,7,-17,-54,-68,-57,55,5,39,12,-21,-49,-32,-16,-34,111,89,52,10,-4,-42,-9,-126,122,20,33,23,-9,-62,-86,-99,101}, 154));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-40,-43,-80,-106,100,22,120,74,-77}, 155) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{17,21,-31,-8,-37,-3,-113,126,78,121,12,-8,-106,-103,-126,61}, 66) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{38,-30,-34,-79,-60,112,86,32,7,26,-66,-46,-82,-37,104,92,43,3,-9,-57,-96,-45,103,65,52,14,-6,-56,-65,-53,126,70,104,43,-16,-117}, 104) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{27,19,-25,-62,-95,-61,113,68,52,127,83,-93,-100,-105,-116,55}, 72) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{31,19,-12,-55,-83}, 93) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{16,30,-1,-36,-70,-120,126,88}, 82) : com.pp.gossiphub.Guard.d(new byte[]{-51,-52,-91,-108}, 138)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{84,125,29,52}, 19).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-35,-46,-75,-107,105}, 158) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-105,-123,106,66}, 209) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{58,-3,-43,-95,-128}, 105) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{51,-9,-53,-71,-120}, 127) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-34,-88,-123,110,72,36}, 139) : com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-103,105,93,32}, 190))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-30,-110,101,107,30,41,19,-69}, 194) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-23,-73,-106,105,77,38,6,-95,66,63,124,-35,78,94,53,9,-3,-39,-10,-38,52,87,61,81,-95,-113,-93,-126,122,78,106,29,-25,-121,-76,-128,98,81,39,18,-24,-65,-10,-120,-72}, 168));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{28,118,68,-71}, 60) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-39,-8,-111}, 158).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-22,-61,-66,-52,120,79,61,72,-13,-55,-27}, 112) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{4,20,-13,-50,-88,-123,-101,62,-33,-36,-39,-70,-22,-88,-110,120,81,116,66,-78,-10,-75,-126,46,66,62,75,-8,-52,-89,-105,99,75,100,48,-22,-50,-80,-1,-118,114,28,40,3,-9,-37,-9,-66,64,112}, 69));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{56,-5,-48,-81,-37,55,7,120}, 127) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{10,97,59,-9,-61,-85,-128,35,19,97,20,16,-66,-50,-91,-107,121,16}, 42)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{11,36,-58,-19}, 76).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-30,-59,-91,-103,41,91,34,18,-91,-48,-84,-62}, 110) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{102,54,21,-24,-54,-89,-123,32,-3,-66,-1,92,-40,-43,-75,-108,114,85,33,84,-4,-64,-15,-125,127,75,35,8,-85,-101,-23,-85,104,79,43,68,-9,-51,-31,-109,-122,112,94,124,51,-49,-3}, 39));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-104,126,92,110,15,-29,-60,-71,-99,109,67,102,17,-21,-125}, 179) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{83,91,49,1,-11,-56,-16,-100,107,89,108,31,-27,-119}, 22) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{106,58,25,-28,-50,-93,-127,36,-63,-62,-61,-96,-52,-50,-72,-110,127,26,104,88,-14,-40,-80,-122,116,75,113,25,-31,-114,-86,-115,102,79,105,28,-24,-122,-73,-127,101,80,36,19,23}, 43));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-6,-80,-104,110,92,35,89,-6,-40,-71,-122,96,86,54,81,-28,-64,-18}, 191) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-4,-106,-78,68,114,13}, 185);
            if (com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-104,-73}, 150).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{21,52,-35}, 82).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-102,-84,75,121}, 192).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{86,117,2}, 17).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{37,-7,-42,-65,-106,102,66}, 119) : (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{108,33,4,-30,-40}, 47) : com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-105,114,81}, 184)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{96,3,40}, 39).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{37,-23,-54,-73,-105}, 103) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-110,-128,97,94,56,14,-8,-38}, 208) : com.pp.gossiphub.Guard.d(new byte[]{103,90,51,14}, 32))) : (com.pp.gossiphub.Guard.d(new byte[]{-97,-72,90,113}, 216).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{57,-10,-47,-71,-123}, 122) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{38,10,-5,-47}, 96) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-124,-114,112,64,55}, 200) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-114,99,68,34,10}, 177) : com.pp.gossiphub.Guard.d(new byte[]{-100,-101,127,75,46}, 207))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{98,21,61,-40,-24}, 49).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-100,-117,127,90,46,74,-54,-57,-82,-120}, 207) : (com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-14}, 129).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-31,-96,-119,112}, 166) : (com.pp.gossiphub.Guard.d(new byte[]{88,113,17,56}, 31).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-31,-82,-119,-111,109}, 162) : com.pp.gossiphub.Guard.d(new byte[]{-25,-81,-123,-115,121,68}, 162)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{106,37,-25,-60,-83,-128,96,3,2,65}, 74) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-14,-60,-90,-104,104,12,-87,-22,43,-120}, 114) + fName + com.pp.gossiphub.Guard.d(new byte[]{84,-32,-58,-80,-119,124,14,43,25,-25,-58,-23,-97,111,79,41,1,-93,-46,-83,-127,-122,119,83,59}, 116));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-74,-7,-69,-112,121,84,52,79,-50,-115}, 150) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-75,-8,-68,-111,122,16,61,11,-31,-55,-86,-103,108,76}, 149));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-80,-29,-95,-114,103,11,5,47,-50}, 144)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{89,99}, 24).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{33,1,-7,-116,-71,-97,103,70,46,8,-30}, 79))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{56,-48,-13,-104,-70,92,116}, 119), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-112,-44}, 198);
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
