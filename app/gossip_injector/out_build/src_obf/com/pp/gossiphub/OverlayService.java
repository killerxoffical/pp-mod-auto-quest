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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{32,9,-10,-41,-86,-110,105,65,77,60,18,-18}, 71);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{44,-27,-38,-69,-114,118,5,12,2,-16,-61,-81,-83}, 107);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-18,-61,-90,-60,100,77,53,1,-32,-61,-94,-113,100,83,17,57,18,-17,-56,-77,-119,112,86,36,23,-5,-63}, 141);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-108,-66,74,124,10,53}, 209);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{30,124,91}, 45);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{105,71,-90,-123,-28}, 88);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{37,0,127}, 17);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{32,4}, 18);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32,31,126}, 210);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-11,-43,52}, 198);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-45,-81,-68,-107,120,72,51,19,-19}, 161).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-121,123,80,57,20,-28,-127,-90,-124,120}, 121).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{47,3,-21,-58,-69,-124,116,80,45,16,-25,-45}, 76).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,31,13,-14,-19,-88,-123,110,72,34,74,-64,-54,-96,-113,-116,93,79,41,18,-23,-36,-86}, 209).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-94,-110,-122,110,73,51,22,-13,-41,-67,-123}, 193).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{24,-11,-44,-10,-102,111,70,32,22,-32,-56,-92,-114,105,3,47,25,-13,-39,-68,-120,107,76,42,6,-16}, 123).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-78,-120,110,117,95,48}, 194).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{72,37,4,-90,-41,-81,-117,42,73,35,12}, 43).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{12,-11,-57,-94,-117,109,70,46,23,17}, 104).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,53,16,-3,-54,-32,-119,126,74,45,6,-26,-61,-87,-110,106}, 214).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-39,-84,-102,110,66,38,4,-29}, 174).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{8,-27,-60,-26,-122,104,65,106,2,-5,-52,-18,-88,-110,110}, 107).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{43,21,-25,-33,-67,-126,107,76}, 72).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,96,71,40,1,-83,-63,-77,-127,-123,103,19,61,18,-9}, 139).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-42,-96,-118,100,87,40,14,25,-20,-46,-81,-113}, 166).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,88,34,8,-30,-47,-86,-116,47,70,77,49,14,-24,-107,-68,-104,116,91,120,17,-13}, 172).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{16,-10,-41,-95,-125,106,79,41,5,-3,-49,-69}, 116).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-68,-110,115,69,122,0,-9,-48,-2,-117,103,91,41,25,-92,-51,-81}, 92).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-56,-95,-98,127,66,58,1,-23,-43,-92,-118,118}, 175).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{24,-9,-7,-87,-116,115,125,45,9,28}, 104), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-121,108,119,46,2}, 172)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-18,-55,-86,-125,90,77,39}, 137))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{37,23,-29,-39,-87,-121,104,72,20,13,-24,-59,-94}, 83), com.pp.gossiphub.Guard.d(new byte[]{-65,-104,101,70,61,3,-6,-48,-94,-115,97,95}, 216));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{13,-26,-37,-76,-113,117,76,34,16,-29,-49,-51}, 106);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{47,6,-21,-64,-101,-105,107,85,44,58}, 72)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-49,-90,-117,96,123,55,11,-11,-52,-38}, 168))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{73,59,15,-11,-35,-77,-100,124,104,49,20,-7,-42,-115,-123,121,91,34,8}, 63), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{101,57,22,-1,-42,-90,-47,88,70,58}, 55)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{99,87,63,18,-17,-101,-103,-117,109,94,37,16,-26}, 32)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{48,-32,-56,-96,-101,97,13,1,2,-28,-52,-70,-57,82,92,39,12,-19,-49}, 115)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-23,-79,-103,54,127,53,30}, 185)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-33,-83,-116,101,71,104,35,-23,-46,-86}, 142)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-9,-34,-88,-104,116,84,54,29,-94,-5,-73,-122,96,19,1,5,-15,-63,-86}, 160)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{45,-1,-51,-79,-109,41,105,46,11}, 110)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{103,51,27,-13,-58,-69,-97,48,105,60,2,-1,-33,-22,-81,105,75,42}, 55)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-95,-109,34,114,37,62,94,-39,-43,-83,-97,107}, 134)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{33,-22,-41,-80,-117,113,0,119,63,15,-2,-44,-88}, 102) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{94,57,26,-13,-22,-92,-104,117}, 57)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-3,-40,-75,-110,73,69,63,20}, 154))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-7,-53,-65,-123,109,67,44,12,-40,-63,-92,-119,102,125,49,11,24}, 143), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{113,94,61,65,-4,-62,-81,-128,111,93,102,15,-17,-47}, 18)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-3,-81,-108,75,74,39,0,-26,-64,-24,-90,108,66,45,18,-61,-19,-53,-76,-113,126,72}, 51)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-120,42,78,59,18,-12,-6,-52,-92,-120,122,93,119,27,-27,-49,-91,-128,124,95,56,30,-22,-36}, 167)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-118,40,85,45,13,-84,-53,-95,-78}, 169)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-102,56,82,53,30,-9,-97,-76,-99,111,74,35,5,-18,-58,-65,-119}, 185)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-67,-107,126,23,57,14,-5,-101,-93,-97,97}, 96)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-5,-38,-73,-100,54,84,36,20,-18,-54,-4,-112,121,66}, 32)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-19,-62,-95,-59,122,76,38,0,-13,-52,-86,-51,100,83,47,44,10,-77,-38,-70,-106,117,22,51,17}, 142)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,106,72,41,27,-92,-38,-83,-122,40,65,45,21,-25,-45,-18,-69,-103}, 146)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{6,-21,-50,-20,-116,101,109,89,56,27,-6,-41,-68,-117,57,81,58,7,-32,-37,-95,-104,110,92,47,3,-7}, 101) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-58,-81,-84,-115,116,76,51,27,-21,-38,-72,-124}, 161) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{71,86,49,4,-30,-58,-70,-108,44,106,38,12,-6,-45}, 20), com.pp.gossiphub.Guard.d(new byte[]{119,37,4,-77,-37,-65,-124,106,73,63,5,-1,-45,-23,-98,98,84,44,2,-22,-63,-96,-108,-106,113,83,124,29,-5,-48,-76,-110,114,27}, 54));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{52,19,-35,-51,-88,-81,-95,113,85,56}, 68), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{44,15,-24,-11,-84,-123,102,79,41}, 77), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-18,-71,-120,105,80,55,25,-74,-25,-79,-126,103,88,34,10,-22}, 189), com.pp.gossiphub.Guard.d(new byte[]{-109,-114,100,65,76,59,93,-16,-44,-67,-39,113,89,118,1,-5,-109,-126,-95,48,99,6,61,-84,-51,-93,-101,123,83,104}, 195));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{-103,-77,65,107,22,32,-61}, 215).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-20,-81,-120,101,92,38,19,-90,-118,-28,-94,97,66,37,44,13,-67,-2,-73,-107,122,83,50,18}, 173),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-25,-91,-115,108,68,36,127,17,-17,-100,-88,-97,106,75,62,25,-5,-108,-95,-105,103,95,36,11,-23,-116,-87,-109,41,105,35,11,-20,-54,-19}, 165) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-75,-98,119,110,57,11}, 181), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-67,-114}, 185), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{50,14,-27,-35,-95,-105,98,111,46,26}, 87), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{59,11,-17,-35,-81,-109,118,86,8,18,-12,-51,-96}, 95), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-103,101,93,47}, 175), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{55,14,-61,-34,-94,-119,113,69,51,17}, 94), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{89,114,27,63,-60}, 20).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-27,-80,-122,101,87,35,80,-62,-49,-92,-126,127,79,39,9,-23,-59,-96}, 182), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-47,-45,-90,-128,116,122,30,15,25,-22,-49,-80,-118,114,82,117,92}, 132) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{-44,-108,-66,-109,127,84,46,26,-30,-34,-78,-54,104,88,55,70,-16,-44,-89,-125,117,69,31,55,14,-68,-55,-65,-120,109,94,36,16,-16,-99,-14,-95,124,74,47,30,-23,-117,-91,-103,109,73,102,53,-44,-125,-114,-87,80,63,74,50,92,-18,-54,-67,-103,99,83,123}, 149));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-121,102,76,50,5,95,-37,-59,-84,-110,104,92,60,87,-71,-107,-122,-106,100,94,59,10,-22}, 166),
                                    com.pp.gossiphub.Guard.d(new byte[]{106,41,10,-19,-44,-75,-59,98,76,48,65}, 43) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{49,71,46,29,-83,-34,-82,-100,102,67,34,2,-91,-53,-79,-62,100,88,79,55,15,-7,-33,-12}, 17));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{121,66}, 67) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-111,-75,79,79}, 194).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{75,42,7,-20,-9,-82,-126}, 44))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{124,91,52,29,-56,-33,-79}, 27))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{56,-49,-3,-113,-90,75,96,56}, 107) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-72,-112,-92,91,111,14,36}, 178));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{-39,-75,-93,114,84,51}, 190), com.pp.gossiphub.Guard.d(new byte[]{-123,-92,51,126,25,32,-81,-3,-88,-98,125,67,42,13}, 213), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{31,-1,-23,-68,-102,121}, 120))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-103,-72,39,106,13,52}, 201))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{0,-35,-34,-33,-68,-23,-65,-104,124,78}, 32))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{40,-57,-106,-103,-68,67}, 120))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-93,64,65,66,-33,76,88,61,31,-29}, 131))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-101,-54,69,96,23,70}, 172) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-60,-46,-68,-108,124,15,28,8,-1,-33,-91,-101,109,67,103}, 148)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-110,-63,76,87,110}, 163));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{19,6,48,-34,-110,-11,-44}, 64), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-114,-70,89,109,8,34}, 207)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-112,-99,127,94,42,13,-7,-59,-91,-115,41,92,40,70}, 211) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-10,-39,56}, 216));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-59,-15,-37,-81,-101,98}, 128)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-33,-46,-92,-118,40,102,42,9}, 140)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-112,-70,86,96,22,41}, 213));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{39,5,100}, 22), com.pp.gossiphub.Guard.d(new byte[]{16,116,83}, 37), com.pp.gossiphub.Guard.d(new byte[]{79,-84,-115}, 118), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-37,58}, 173), com.pp.gossiphub.Guard.d(new byte[]{-115,-25,-58,37}, 184), com.pp.gossiphub.Guard.d(new byte[]{-75,-109,-14,-47,48}, 132) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-44,-60,-93,-98,104,16,10,0,-24,-34,-84,-109}, 149)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-99,-81,69}, 141).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-12,-78,-128,112,88,115,31,-28,-61,-69,-50,111,73,107,11,-3,-120,-85,-125,100,87,55,66,-80,-127}, 184)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-28,-82,-85,-101,111,28,58,90,-17,-39,-69,-97,113,20,31,23,-25,-43,-93,-50,37,29,107,71,-87}, 161) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-30,-81,-107,44,103,60,71,-88}, 175) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{-16,-122,96,13}, 208) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-92,-33}, 179) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-78,-43,-65,-118,125,67,107,31,-86,-52,-80,-114,117,81,100,-127,2,3,-32,-115,-97,115,91,62,64,-71,-12,-95,-40,53,5,115,95,-79}, 146) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{123,21,-9,-44,-82,-42,114,91,54,1,-79,-59,-65,-50,121,67,107,38,-1,-122}, 91) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{78,121,15,37,-43,-3,-127,-77,89,72}, 29) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{2,53,-35,-8,-120}, 81).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-118,-128,121,73,57,74,-72,-120,-22,-58,60,29,122,91,-72,-103,-122}, 207)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-20,-90,-109,99,87,100,48,-25,-45,-74,-70,-34,94,83,50,20,-71,-50,-74,-102,96,81,115,90,-96,-112,-30,-50,52,21,114,83,-80,-111,-2,-49}, 169));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{95,83,52,9,-19,-47,-71,-111,53,103,54,0,-25,-43,-17,-56,45,110,36,11,-5,-52,-25,-91,106,77,45,17,-81,-114,-111}, 29));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-37,-30,-108,-77,65,124,0,46,-49,-52,-22,-95}, 136) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-119}, 134).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-106,-68,84,98,8,55}, 211).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-28,-121,-84}, 163).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-35,-7,-109,-89,83,106}, 152).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-3,-44,-70,-47,102,78,34,24,-23,-117,-30}, 117) + qv + com.pp.gossiphub.Guard.d(new byte[]{-70,-110,-80,-128,127,66,36,9,-17,-118,43,104,-91,6,17,13,-13,-104,-31,-36,-62,62,9,108,75,-70,-48,-85,-41,101,84,50,22,-31,-59,-16,-114,96,89,37,70,-24,-56,-90}, 147));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{9,60,-52,-53}, 90) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{94,112,28}, 34) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{21,61,-63,-13,-103}, 89).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{31,51,-44,-23,-115,-89,86,122,25,8}, 93) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{64,119,3,38,-54}, 19).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{112,7,49,-42,-24,-108,-116}, 54) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{1,-84,-57,-119,-68,74,97,19}, 125));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-11,-128,-76,85,117,11,17}, 179) + sv + com.pp.gossiphub.Guard.d(new byte[]{-9,-101,-75,-69,66,116,19,33}, 139));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{100,19,37,58,-60,-8,-96}, 34) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{109,0,51}, 17) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-124,-77,69,90,100,24,0}, 194) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{82,124,16}, 46) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{-25,-93,-105,116,84,117,78,-53,-51,-72,-98}, 180)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-109,-111,114,70,36,2,-22,-35,-19,-85,126,67,45,13}, 213)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-75,-16,5,-108,-111,-109,114,91}, 87));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-64,-61,-36,-69,-114,111,27,10,24,-19,-60,-77,-111}, 129)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-41,-93,-117,36,115,18,65,-52,-41,-18,-3,-99,107,74,121,12,-8,-106,-74,-101,125,70,56,30,-6,-53,-29}, 136));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-102,-124,118,92,113,32,-33,-114,-127,-92,91}, 213), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{3,51,17,-18,-39}, 64), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{60,-38,-30,-100,-76,75,124,28,40,-46,-28,-108}, 111));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-32,-75,-85,-111,48,122,50,8,-4,-104,-92,-126,122,68,35,23,-11}, 161)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-6,-81,-115,119,26,18,7,-3,-59,-73,-47,99,91,33,29,-4,-50,-82}, 187)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-20,-71,-97,101,4,28,6,-10,-123,-73,-105,109,81,48,58,26}, 173) : com.pp.gossiphub.Guard.d(new byte[]{-46,-5,-15,-79,122,90,34,76,-37,-58,-88,-111,39,85,49,11,-13,-46,-92,-124}, 147)));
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
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{41,-14,-46,-86,-55,71,80,40,22,26,-66,-14,-110,-37,-8,-71,-6,87,-62,-44,-92,-45,112,68,50,13,-30,-56,-20,-97,101,9,59,19,-23,-43}, 104)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,110,54,-32,-48,-97,-111,-77,60,-39,-38,-37,-72,-29,-73,-123,52,81,39,19,-14,-61,-85,-51,120,68,106,26,-4,-56,-74}, 199) : com.pp.gossiphub.Guard.d(new byte[]{8,33,-89,-23,-117,-60,-31,-94,-29,64,43,-1,-51,-4,-103,111,91,58,27,-13,-107,-96,-100,50,66,36,0,-2}, 73)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-1,-69,-113,108,76,125,70,-42,-59,-91,-121}, 172);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-86,-117,105,22,107,62,-4,-38,-91,-119}, 145);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{79,75,63,28,-4,-115,-10,-77,117,64,38}, 28);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-99,-88,88,116,25,57,-51,-30,-126,-103}, 206) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{21,124}, 53) + ms + com.pp.gossiphub.Guard.d(new byte[]{120,71,122}, 21));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{122,15,45,-41,-29,-105,-91,104}, 59) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,0,10,2,-8,-52,-24,-88,72}, 177)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-49,-40,-72,-124,39,111,33,21,-29}, 142)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-115,-98,126,70,101,35,-12,-52,-78,-122,34,110,14}, 204)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-116,-124,-83,-105,107,89}, 37)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-126,-105,117,79,18,10,28,-20,-101,-107,-73}, 195)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{83,68,36,0,-93,-7,-83,-101}, 18)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{39,-52,-124,-116,-84}, 102)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{8,33,-89,-25,-80,-112,108,2,17,12,30,-25}, 73)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{36,-36,-30,-124,-96,115,30,49,92,-9,-102,-75,-40}, 116));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{39,-39,-27,-127,-93,110}, 119) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-119,97,77,36,2,-20,-118,-91,-127,113,67,101,3,-30,-49,-92,-64,-101,127,73,61,85,-76,-105}, 209));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{120,13,35,-39,-22,-110,-70,92,117}, 57));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{34,11,-16,-47,-88,-112,-105,127,79,62,20,-24}, 69).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{80,46,3,20,-5,-55,-76,-110,110}, 34).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-10,-36,-78,-99,98,83,61,27,-28,-33,-82,-104}, 149).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{87,33,11,-31,-60,-96,-125,100,66,46,24}, 52).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-30,-40,-66,-123,111,64}, 146).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{32,17,-29,-58,-81,-79,-102,114,75,53}, 68).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-55,-68,-118,126,82,54,20,-13}, 190).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{51,29,-17,-41,-75,-118,99,68}, 80).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-38,-84,-122,96,83,44,10,-27,-48,-82,-109,-117}, 170).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
        else if (com.pp.gossiphub.Guard.d(new byte[]{117,85,42,30,-2,-55,-86,-114,96,94,34,20}, 17).equals(gid) || isDeepSeaDiverMode()) iv.setImageResource(R.drawable.ic_g_ds);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-126,-30}, 179);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58,25}, 173);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{76,-83}, 117);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-69,-99}, 137);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-123,-116,122,80,114,48,-4,-61}, 214)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-45,-4,-98,-75}, 148));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-81,-116}, 119);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{97,67,-94,-127,-32}, 84);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{97,78,-81}, 88);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-95,-121}, 147);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{114,57,49,29,-67,-3,-73,-106}, 33)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{85,-78,-109}, 108);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-11,-45,50,17,112,111}, 196);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-72,-100,-5,-38}, 141);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-79,-105}, 131);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-56,-61,-73,-101,55,119,57,24}, 155)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{66,-93}, 123);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-57,38,5}, 185);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{23,113,83}, 37);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{103,65}, 85);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{47,-30,-44,-70,-40,86,90,57}, 124)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-123,-30}, 188);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-98,-6,-39,56,23}, 171);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-4,-36,59,26}, 205);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{116,80}, 70);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-49,-62,-76,-102,56,118,58,25}, 156)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{122,19,55,-34}, 61));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-91,-126}, 156);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{83,-75,-108,-13,-46}, 102);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-71,-105,-10,-43}, 136);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{89,-65}, 107);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-70,-116,98,0,126,50,17}, 164)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{46,15}, 23);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{66,-90,-123,-28,-61}, 119);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-82,-115,-20}, 127);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{43,13}, 25);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-2,-75,-123,105,9,9,11,-22}, 173)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-120,-23}, 177);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-67,-105,-10,-43,52}, 136);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34,61}, 176);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-31,-57}, 211);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-39,-48,-90,-124,38,100,40,15}, 138)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{32,2,97}, 19);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125,-30,-63}, 117);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-87,-116,-21}, 157);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{42,2}, 24);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64,63}, 147);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{48,-5,-49,-93,-1,-65,113,80}, 99)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{37,49,-37,-17,-101,-94}, 96));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60}, 206);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{127,93,-68,-101,-6,-39}, 78);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{39,1,96,95}, 18);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-85}, 127);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{125,52,2,-24,-118,-120,-124,107}, 46)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{120,17,49,-40}, 63));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-114,110,113,91,62,8,-14,-44,-66,-40,99,89,117}, 194) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{126,65,-96}, 80));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{113,25,45,-33,-11}, 61).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{40,8}, 25), com.pp.gossiphub.Guard.d(new byte[]{-109,-11}, 161), com.pp.gossiphub.Guard.d(new byte[]{30,122}, 43), com.pp.gossiphub.Guard.d(new byte[]{25,120}, 46), com.pp.gossiphub.Guard.d(new byte[]{-104,-16}, 161), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-103,-14}, 168), com.pp.gossiphub.Guard.d(new byte[]{41,12}, 26), com.pp.gossiphub.Guard.d(new byte[]{-111,-13}, 167), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-115}, 127), com.pp.gossiphub.Guard.d(new byte[]{109,73,-81}, 92), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{123,20,54,-35}, 60).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-85,-119,-24,-57}, 154), com.pp.gossiphub.Guard.d(new byte[]{6,98,65,-96}, 51), com.pp.gossiphub.Guard.d(new byte[]{31,121,91,-70,-103}, 45), com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26,-59,36,3}, 152), com.pp.gossiphub.Guard.d(new byte[]{109,71,-90,-123,-28,-61}, 88), com.pp.gossiphub.Guard.d(new byte[]{-96,-128,-1,-34,61,28,123}, 145) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{24,120}, 41), com.pp.gossiphub.Guard.d(new byte[]{-80,-108}, 130), com.pp.gossiphub.Guard.d(new byte[]{96,68}, 85), com.pp.gossiphub.Guard.d(new byte[]{2,99}, 59), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-125}, 117), com.pp.gossiphub.Guard.d(new byte[]{-95,-114,-17}, 152) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{38,-49,-45,-6}, 97).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98}, 81), com.pp.gossiphub.Guard.d(new byte[]{115,85,-76,-109}, 70), com.pp.gossiphub.Guard.d(new byte[]{1,103,65,-96,-97}, 51), com.pp.gossiphub.Guard.d(new byte[]{-6,-38,57,24,119,86}, 203), com.pp.gossiphub.Guard.d(new byte[]{-2,-38,57,24,119,86}, 203), com.pp.gossiphub.Guard.d(new byte[]{109,74,-85,-120,-23,-42}, 84) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{89,117,31,43,-33,-18}, 28).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-89,-123,-28}, 150), com.pp.gossiphub.Guard.d(new byte[]{-112,-12,-48}, 162), com.pp.gossiphub.Guard.d(new byte[]{-31,-61,34}, 212), com.pp.gossiphub.Guard.d(new byte[]{-108,-11,-46}, 173), com.pp.gossiphub.Guard.d(new byte[]{-15,-45,50,17}, 196), com.pp.gossiphub.Guard.d(new byte[]{68,-91,-126,-29}, 125) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-30,-62,33}, 211), com.pp.gossiphub.Guard.d(new byte[]{-31,-61,34}, 212), com.pp.gossiphub.Guard.d(new byte[]{76,-84,-117,-22}, 125), com.pp.gossiphub.Guard.d(new byte[]{-127,-29,-62,33}, 180), com.pp.gossiphub.Guard.d(new byte[]{-76,-112,-12,-45,50}, 134), com.pp.gossiphub.Guard.d(new byte[]{70,-89,-124,-27,-62}, 127) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-20,-123,-91,76}, 171).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{67,-91,-124,-29}, 118), com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-38,57,24}, 172), com.pp.gossiphub.Guard.d(new byte[]{-80,-112,-113,-18,-51,44}, 129), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89,-122,-27,-60}, 89), com.pp.gossiphub.Guard.d(new byte[]{90,-70,-103,-8,-41,54,21}, 107), com.pp.gossiphub.Guard.d(new byte[]{44,13,106,75,-88,-119,-10}, 21) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{14,36,-52,-6,-128,-65}, 75).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-16}, 161), com.pp.gossiphub.Guard.d(new byte[]{-68,-100,-5}, 141), com.pp.gossiphub.Guard.d(new byte[]{26,114,86}, 40), com.pp.gossiphub.Guard.d(new byte[]{-80,-108,-13}, 133), com.pp.gossiphub.Guard.d(new byte[]{100,69,-94}, 93), com.pp.gossiphub.Guard.d(new byte[]{-20,-51,42,11}, 213) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-19}, 159), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121}, 121), com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41}, 138), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79,-112}, 67), com.pp.gossiphub.Guard.d(new byte[]{66,-70,-98,-3,-36}, 112), com.pp.gossiphub.Guard.d(new byte[]{74,-86,-119,-24,-57,38}, 123) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{81,122,24,55}, 22).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-77,-111,-16,-17}, 130), com.pp.gossiphub.Guard.d(new byte[]{-15,-45,50,17}, 196), com.pp.gossiphub.Guard.d(new byte[]{17,119,81,-80,-81}, 35), com.pp.gossiphub.Guard.d(new byte[]{24,120,87,-74,-107,-12}, 41), com.pp.gossiphub.Guard.d(new byte[]{-128,-28,-61,34,1,96}, 181), com.pp.gossiphub.Guard.d(new byte[]{-98,-1,-36,61,26,123}, 167) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-100,-86,80,111}, 155).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{-116,-23}, 189), com.pp.gossiphub.Guard.d(new byte[]{-2,-38}, 203), com.pp.gossiphub.Guard.d(new byte[]{123,88}, 66), com.pp.gossiphub.Guard.d(new byte[]{-75,-109,-11}, 135), com.pp.gossiphub.Guard.d(new byte[]{-122,-25,-60}, 191) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-92,-128}, 150), com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{69,-93,-123}, 119), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52}, 198), com.pp.gossiphub.Guard.d(new byte[]{121,87,-74,-107}, 72), com.pp.gossiphub.Guard.d(new byte[]{-13,-48,49,30}, 202) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{2,43,-49,-26}, 69).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48}, 131), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56,39}, 186), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-54,41,8}, 188), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-115,-20,-53,42}, 127), com.pp.gossiphub.Guard.d(new byte[]{-122,-30,-63,32,31,126}, 179), com.pp.gossiphub.Guard.d(new byte[]{-12,-43,50,19,112,81}, 205) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-103,-87,93,96}, 158).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,96}, 49), com.pp.gossiphub.Guard.d(new byte[]{-28,-64}, 214), com.pp.gossiphub.Guard.d(new byte[]{-94,-122}, 151), com.pp.gossiphub.Guard.d(new byte[]{-120,-23}, 177), com.pp.gossiphub.Guard.d(new byte[]{91,-67,-105}, 105), com.pp.gossiphub.Guard.d(new byte[]{105,86,-73}, 80) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-77,-111,-16}, 130), com.pp.gossiphub.Guard.d(new byte[]{81,-77,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{-9,-43,52,19}, 198), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-48,-49}, 162), com.pp.gossiphub.Guard.d(new byte[]{-77,-107,-113,-18,-51}, 129), com.pp.gossiphub.Guard.d(new byte[]{-23,-57,38,5,100,67}, 216) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{36,-51,-19,-124}, 99).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,106,73,-88}, 59), com.pp.gossiphub.Guard.d(new byte[]{-32,-60,35,2}, 213), com.pp.gossiphub.Guard.d(new byte[]{-1,-39,59,26,121}, 205), com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125,-30,-63}, 86), com.pp.gossiphub.Guard.d(new byte[]{14,106,73,-88,-121,-26}, 59), com.pp.gossiphub.Guard.d(new byte[]{-103,-122,-25,-60,37,2}, 160) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,100}, 53), com.pp.gossiphub.Guard.d(new byte[]{72,-84}, 122), com.pp.gossiphub.Guard.d(new byte[]{40,12}, 29), com.pp.gossiphub.Guard.d(new byte[]{3,96}, 58), com.pp.gossiphub.Guard.d(new byte[]{19,117,111}, 33), com.pp.gossiphub.Guard.d(new byte[]{105,86,-73}, 80) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{100,68,-93}, 85), com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{101,67,-94,-127}, 84), com.pp.gossiphub.Guard.d(new byte[]{46,10,105,72}, 27), com.pp.gossiphub.Guard.d(new byte[]{98,90,-66,-99,-4}, 80), com.pp.gossiphub.Guard.d(new byte[]{82,-78,-111,-16,-17,-50}, 99) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-106,-65,67,106}, 209).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{74,-86,-119,-24}, 123), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51,44}, 191), com.pp.gossiphub.Guard.d(new byte[]{0,100,64,-65,-98}, 50), com.pp.gossiphub.Guard.d(new byte[]{-1,-35,60,27,122,89}, 206), com.pp.gossiphub.Guard.d(new byte[]{90,-66,-99,-4,-37,58}, 111), com.pp.gossiphub.Guard.d(new byte[]{110,79,-84,-115,-22,-53}, 87) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-122,-84,68,114,120,7}, 195).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-23,-57}, 216), com.pp.gossiphub.Guard.d(new byte[]{73,-81}, 123), com.pp.gossiphub.Guard.d(new byte[]{96,68}, 85), com.pp.gossiphub.Guard.d(new byte[]{66,-93}, 123), com.pp.gossiphub.Guard.d(new byte[]{-68,-104,-4}, 142), com.pp.gossiphub.Guard.d(new byte[]{112,81,-66}, 73) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{20,116,83}, 37), com.pp.gossiphub.Guard.d(new byte[]{-30,-58,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{47,13,108,75}, 30), com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-1,-34}, 145), com.pp.gossiphub.Guard.d(new byte[]{-109,-11,-17,-50,45}, 161), com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116,-21,-54,41}, 126) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-26,-111,-95,68,116}, 181).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23}, 155), com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98,-3}, 112), com.pp.gossiphub.Guard.d(new byte[]{-29,-59,36,3}, 214), com.pp.gossiphub.Guard.d(new byte[]{39,5,100,67,-94}, 22), com.pp.gossiphub.Guard.d(new byte[]{4,96,95,-66,-99}, 49), com.pp.gossiphub.Guard.d(new byte[]{-109,-15,-48,-49,46,13}, 162) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-82,69}, 164).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98}, 81), com.pp.gossiphub.Guard.d(new byte[]{23,113,80,79}, 34), com.pp.gossiphub.Guard.d(new byte[]{-73,-111,-13,-46,49}, 133), com.pp.gossiphub.Guard.d(new byte[]{34,2,97,64,-65,-98}, 19), com.pp.gossiphub.Guard.d(new byte[]{100,64,-65,-98,-3,-36}, 81), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-51,44,11,106,73}, 191) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-38,-13}, 128).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{71,-94,-127}, 115), com.pp.gossiphub.Guard.d(new byte[]{45,11,106,73}, 28), com.pp.gossiphub.Guard.d(new byte[]{117,83,-78,-111,-16}, 68), com.pp.gossiphub.Guard.d(new byte[]{122,90,-71,-104,-9,-42}, 75), com.pp.gossiphub.Guard.d(new byte[]{100,64,-65,-98,-3,-36}, 81), com.pp.gossiphub.Guard.d(new byte[]{-66,-98,-3,-36,59,26,121}, 143) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-92,-124,-29}, 149), com.pp.gossiphub.Guard.d(new byte[]{-102,-8,-41}, 169), com.pp.gossiphub.Guard.d(new byte[]{15,105,72}, 58), com.pp.gossiphub.Guard.d(new byte[]{42,11,104}, 19), com.pp.gossiphub.Guard.d(new byte[]{-11,-17,-50,45}, 192), com.pp.gossiphub.Guard.d(new byte[]{97,95,-66,-99,-4}, 80) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{36,-51,-19,-124}, 99).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-106,-75,66}, 209).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-103,-79,69,119,29}, 213).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-104,-65,77}, 140).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-74,95}, 212).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-125,-79,95}, 151).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-43,-32,-106,-75,71}, 134).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-20,-6,-120,-72,80}, 160).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-110,-96,80,120,115,90,-36,-15,-105,-50}, 184) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{33,-3,-34,-66,-109,100,14,1,26,-91}, 116)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-22,-125,-89,78}, 173).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-114,-93,66,100,26}, 205));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{103,53,20,-17,-37,-31,-93,-112,119,83,47}, 38)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{65,125,18,59,-54,-6,-98,-52,36,10,8,37,-54,-23}, 19));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-45,-63,-96,-125,119,13,30,4,-23,-62,-83,-109,117}, 146)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-114,-87,-79,77,29,115,91,-39,-8,-117,-65}, 162));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-22,-70,-103,100,94,102,38,-21,-54,-84,-110}, 171)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-17,-123,-115,-71,68}, 130).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{94,98,19,57,-76,-1,-105,-89,85,99}, 24));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,46,13,-16,-62,-6,-65,109,82,58}, 63)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{28,50,-45,-24,-114,-39,55,23,5,54,-37,-31,-105}, 94));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{4,20,-13,-50,-72,-64,-67,113,82,47,15}, 69)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{81,114,20,60,-54,-105,-107,-70,93,125,1}, 28));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{94,78,45,16,-30,-102,-102,-105,126,88,38}, 31)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{109,9,35,-41,-29,-102}, 40).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-59,-2,-115,-75,38,118,17,49,-59,-28}, 107));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-105,-123,100,95,43,81,-61,-38,-68,-118,105}, 214)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,-69,81,119,18,42,-92,-28,-121,-84,83}, 202));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{25,7,-26,-39,-83,-45,85,84,61,28}, 88)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{97,14,41,49,-51}, 34));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{55,-27,-60,-65,-117,49,115,32,7,-29,-33}, 118)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-110,-72,80,102,20,43}, 215).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-72,94,124,110,66,-84,-25,-125,-65,77,116}, 210));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-13,-95,-128,99,87,109,32,-30,-36,-84,-101}, 178)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{10,40,-55,-10,-112,-90,80,114}, 72));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,89,85,54,11,-29,-45,-89,-121}, 97)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{88,113,17,56}, 31).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-49,-42,-16,-114}, 97));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-50,-34,-67,-128,114,10,10,7,-18,-56,-74}, 143)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{22,60,-44,-30,-120,-73}, 83).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{100,2,52,-39,-6,-100,-80}, 55));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-59,-92,-97,107,17,3,27,-17,-64,-91,-123,107}, 150)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-99,-70,69}, 185));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{36,-12,-45,-82,-104,32,88,91,48,15}, 101)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{101,14,44,59,-66,-110,-4,-72,85,112,22,36}, 34));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{94,78,45,16,-30,-102,-102,-105,126,88,38}, 31)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{56,-46,-2,-120,-66,65}, 125).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70}, 132));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-89,-35,89,85,63,11,-1,-50}, 98)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{16,51,-40,-25}, 87));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{21,3,-30,-35,-87,-49,73,72,33,24}, 84)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-116,-85,79,115}, 164));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{38,-10,-43,-88,-102,34,98,47,54,16,-18}, 103)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-124,-82,-70,76,122,5}, 193).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-23,-114,-83,33,15,31,27,51,-39,-23,-99,-96}, 133));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{99,49,16,19,-25,-99,-99,-106,119,86}, 34)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-55,-26,-103}, 109));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{22,6,-27,-40,-86,-46,86,85,34,29}, 87)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{107,8,47,-53,-9}, 40));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{45,-5,-38,-91,-111,39,101,42,13,-19,-47}, 108)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{61,-39,-13,-121,-77,74}, 120).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{93,121,19,39,-45,-22,-14,-34,48,109,1,34,-33,-1}, 24));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,46,13,-16,-62,-6,-68,118,82,36,18,-19}, 63)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{81,112,25,32}, 22));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-114,113,69,123,61,-4,-43,-92}, 192)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{31,52,-45,-9,-117}, 92));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-77,-114,120,0,124,49,20,-14,-56}, 133)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-90,80,102,25}, 165).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{125,9,41,-56,-21,-125,-52,36,10,12,38,-62,-12,-126,-67}, 50));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{112,32,31,-30,-44,-20,-92,114,80,47,2,-24}, 49)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{89,120,17,40}, 30));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{43,-7,-40,-85,-97,37,99,38,15,-14}, 106)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{100,13,45,-60}, 35).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-30,-123,-91,89}, 142));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-76,-113,123,1,3,48,23,-13,-49}, 134)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{20,35,-41,-14,-122}, 71).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-53,-1,-102,-82,42,15,104,37,-55,-28,-106,-89,34,98,15,22,48,-67,-2,-108,-75,74,108}, 111));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{25,7,-26,-39,-83,-45,65,84,34,25,-21}, 88)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{96,3,40}, 39).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{101,4,45,44,-66,-107,-113,-70,92,124,120,75,-85,-127,-28,-61,59}, 34));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{14,30,-3,-64,-78,-54,78,77,42,21}, 79)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{31,55,-35,-27,-111,-84,52,27,1,48,-42,-22,-18,-47,49,24,122,89,-95}, 90));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-14,-94,-127,124,86,110,40,-30,-50,-72,-114,113}, 179)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-109,-95,79}, 135).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-113,-106,96,80}, 216) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-70,-99,124}, 157) : com.pp.gossiphub.Guard.d(new byte[]{47,-25,-41,-91,-77}, 99));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{6,11,-22,-52,-78}, 69) : com.pp.gossiphub.Guard.d(new byte[]{-56,-42,-69,-100,115,65,39}, 154);
            color = com.pp.gossiphub.Guard.d(new byte[]{97,10,40,-57}, 38).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{91,116,22,61}, 28).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{121,54,17,-7,-59}, 58); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-99,-71,83,103,19,42}, 216).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{34,-10,-57,-83}, 100); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{109,33,2,-1,-33}, 47); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{125,50,21,-11,-55}, 62); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-105,-106,112,70,37}, 196); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-18,-83,-118,117}, 169); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97}, 126).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122}, 121); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{11,19,-9,-53,-9,-39,53,120,58,4,-12,-61}, 91); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-11,-71,-102,103,71,55,3,-29}, 183); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-30,-119}, 112).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71}, 184); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{118,28,52,-62,-24,-105}, 51).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-56,-50,-72,-107,126,88,52}, 155); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-118,-119,102,89}, 205); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{56,-11,-48,-74,-124}, 123); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{56,-46,-2,-120,-66,65}, 125).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-121,-113,101,109,89,36}, 194); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-126,-127,110,81}, 197); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-126,-113,-106,112,78}, 193); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-35,-42,-73,-106,56,24,118,48,-6,-42,-96,-106,105}, 156); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{81,80,57,0}, 22); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{41,-62,-32,-113}, 110).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{93,82,53,21,-23}, 30); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{80,90,54,0,-10,-55,-17,-63,45,110,36,5,-6,-36}, 21); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{23,10,-29,-34}, 80); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{127,52,19,-9,-53}, 60); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-60,-18,-6,-116,-70,69}, 129).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-2,-88,-106,105,72,34,75,-91,-119,-115,-119,99,87,35,26}, 177); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{34,-31,-50,-79}, 101); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-49,-60,-93,-121,123}, 140); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{121,12,58,-47,-29}, 42).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-5,-94,-108,115,65,99,33,-18,-55,-47}, 168); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{112,19,56}, 55).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{86,85,34,29}, 17); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{114,56,16,-26,-44,-85}, 55); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{33,-54,-24,-121}, 102).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-18,-93,-126,100,90}, 173); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{98,33,14,-15}, 37); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{91,83,57,9,-3,-64}, 30); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{85,126,28,43}, 18), com.pp.gossiphub.Guard.d(new byte[]{91,88,63,27,-25}, 24) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,0,41}, 38), com.pp.gossiphub.Guard.d(new byte[]{8,22,-5,-36,-77,-127,103}, 90) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,16,34,-42,-2}, 54), com.pp.gossiphub.Guard.d(new byte[]{41,-19,-39,-80,-109}, 122) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87), com.pp.gossiphub.Guard.d(new byte[]{19,0,-25,-61,-65}, 80) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,1,43,-33,-21,-110}, 48), com.pp.gossiphub.Guard.d(new byte[]{-52,-36,-83,-117}, 138) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-53,-18,-121}, 140), com.pp.gossiphub.Guard.d(new byte[]{17,29,-2,-61,-69}, 83) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-117,-93,83,97,15}, 199), com.pp.gossiphub.Guard.d(new byte[]{100,34,16,-32,-56}, 40) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118), com.pp.gossiphub.Guard.d(new byte[]{86,91,58,28,-30}, 21) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115), com.pp.gossiphub.Guard.d(new byte[]{-112,-105,115,71,90}, 195) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,115,24}, 23), com.pp.gossiphub.Guard.d(new byte[]{30,29,-6,-59}, 89) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,116,6,42,-62}, 18), com.pp.gossiphub.Guard.d(new byte[]{21,29,-31,-45,-71}, 89) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90), com.pp.gossiphub.Guard.d(new byte[]{114,63,6,-32,-34}, 49) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,60,-44,-30,-120,-73}, 83), com.pp.gossiphub.Guard.d(new byte[]{-37,-61,-89,-101,39,9,101,40,-22,-44,-92,-109}, 139) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-44,-3}, 114), com.pp.gossiphub.Guard.d(new byte[]{2,48,17,-18,-56,-66,-120,106}, 64) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{36,-62,-16,-128,-88}, 104), com.pp.gossiphub.Guard.d(new byte[]{-23,-83,-103,112,83}, 186) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180), com.pp.gossiphub.Guard.d(new byte[]{-62,-49,-42,-80,-114}, 129) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{42,-64,-24,-98,-84,83}, 111), com.pp.gossiphub.Guard.d(new byte[]{118,48,2,-17,-56,-82,-66}, 37) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-99}, 146), com.pp.gossiphub.Guard.d(new byte[]{-17,-94,-117,118}, 168) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-122,-84,94,98,10}, 202), com.pp.gossiphub.Guard.d(new byte[]{99,59,15,-22,-55}, 48) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{31,56,-38,-15}, 88), com.pp.gossiphub.Guard.d(new byte[]{46,-29,-62,-92,-102}, 109) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-6,-112,-72,78,124,3}, 191), com.pp.gossiphub.Guard.d(new byte[]{-107,-127,107,95,43,18}, 208) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{52,-41,-4}, 115), com.pp.gossiphub.Guard.d(new byte[]{22,21,-30,-35}, 81) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{45,-59,-55,-5,-111}, 97), com.pp.gossiphub.Guard.d(new byte[]{103,46,24,-24}, 48) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{121,18,48,-33}, 62), com.pp.gossiphub.Guard.d(new byte[]{53,-6,-35,-67,-127}, 118) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50), com.pp.gossiphub.Guard.d(new byte[]{-31,-46,-77,-110,60,20,122,60,-10,-46,-92,-110,109}, 160) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,41,-58}, 77), com.pp.gossiphub.Guard.d(new byte[]{117,52,29,-4}, 50) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-127,-87,93,111,5}, 205), com.pp.gossiphub.Guard.d(new byte[]{11,3,-9,-46,-79}, 88) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{11,36,-58,-19}, 76), com.pp.gossiphub.Guard.d(new byte[]{12,1,-28,-62,-72}, 79) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-24,-126,-82,88,110,17}, 173), com.pp.gossiphub.Guard.d(new byte[]{-114,-124,108,90,32,31,-91,-117,-29,-96,110,79,76,42}, 203) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-79,94}, 213), com.pp.gossiphub.Guard.d(new byte[]{58,-7,-42,-87}, 125) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-19,-111,-93,73}, 137), com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-70,-99,124}, 157) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120), com.pp.gossiphub.Guard.d(new byte[]{16,29,-8,-34,-68}, 83) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127), com.pp.gossiphub.Guard.d(new byte[]{110,56,38,25,-8,-46,-5,-43,57,125,57,19,-25,-45,-86}, 33) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-105,-68}, 179), com.pp.gossiphub.Guard.d(new byte[]{98,33,14,-15}, 37) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-92,86,90,114}, 194), com.pp.gossiphub.Guard.d(new byte[]{-101,-109,103,66,33}, 200) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-120,-94,78,120,14,49}, 205), com.pp.gossiphub.Guard.d(new byte[]{91,83,57,9,-3,-64}, 30) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71), com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121}, 142) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-105,-90,80,119,5}, 196), com.pp.gossiphub.Guard.d(new byte[]{21,0,-10,-43,-89,-63,67,112,87,51}, 70) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-97,-78,91}, 216), com.pp.gossiphub.Guard.d(new byte[]{41,-24,-63,-72}, 110) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-98,-94,74}, 138), com.pp.gossiphub.Guard.d(new byte[]{105,33,21,-25,-51}, 37) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39), com.pp.gossiphub.Guard.d(new byte[]{32,-19,-56,-82,-84}, 99) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36), com.pp.gossiphub.Guard.d(new byte[]{-8,-78,-98,104,94,33}, 189) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-33,-14,-101}, 152), com.pp.gossiphub.Guard.d(new byte[]{105,40,1,-8}, 46) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{91,115,3,49,-33}, 23), com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-85,-103,119}, 159) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-65,-105,114,68,42,10}, 149));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-91,-124,76,94,57,0,-48,-62,-92,-113}, 213), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{110,72,62,27,-11,-52,-65,-87,125,93,55,23,-50,-46,-70,-116,111,64,46}, 29), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-114,-116,96,71,39,15,-95,-65,94,123,115,-5,-100,-34,88,119,16,103,20,-76,-71,-79,-42,24,78,106,103,-21,-116,-7,72,103,0,89,4,-91,-100,-95,-57,-32,126,27,75,27,-68,-121,-72,-48,9,-107,52,84,-72,28,-80,-56,37,-115,44,77,-90,-55,-18,-39,102,3,116,-61,-30,-121,-33,-65,-39,16,92,125,85,-7,-98,-23,-106,51,30,-13,18,-73,-91,-81,-56,61,76,109,88,-23,-113,-64,70,101,2,104,2,-89,-97,-33,-8,-51,124,28,93,-39,-8,-111,-48,-107,50,11,50,87,-68,-49,-23,-22}, 198)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-27,-60,-116,-98,121,64,16,2,-28,-49}, 149), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-56,-84,-118,111,75,27,23,-25,-51,-91,-72,-116,124,81}, 169), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-40,-94}, 152))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{83,46,13,-24,-60,-20,-38,59,71,124,28,-11,-128}, 59))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{-93,-98,125,88,52,92,-86,-117,-73,-52,108,69,16}, 203).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{28,57,-10,-40,-69,-100,123,90,58,22,-21,-124,-28}, 92);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{62,1,-32,-61,-95,-53,63,0,58,67,-31,-50,-27}, 86) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{78,52,14,-8,-52,-66,-103,123}, 60), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{1,-3,-59,-79,-101,103,66,34,50}, 115), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-72,-119,104,68,34,62}, 203), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{94,47,10,-26,-52,-111}, 45), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{53,9,-15,-59,-73,-117,110,78,102}, 71), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{8,-7,-40,-76,-110,78}, 123), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-1,-56,-85,-123,109,126}, 140), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-127,-121,-86,-105,121,89}, 161)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-108,-97,107,71,99,35,-19,-52}, 199),
                com.pp.gossiphub.Guard.d(new byte[]{127,52,20,-9,-35,-76,-126,102,20,39,29,-79}, 60) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-8,-101,127,67,49,83,-64,-16,-99,-49,40,13,43,10,-25,-52,-24,-108,103,83,33,16,-94,-64,-75,-85,-111,112,93,47,19,-6,-39,-69,-102,108,20,-79,-14,5,-112,-75,-117,127,67,107,7,-24,-58,-78,-121,105,4,48,1,-32,-50,-97,-80,-104,121,95,63,29,-74}, 216));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50,64,89,-66,-17,-77,-104,113,92,44,4}, 197),
                    com.pp.gossiphub.Guard.d(new byte[]{43,-13,-38,-77,-41,85,90,61,29,-31,-111,-65,-99,46,127,35,8,-31,-52,-68,-108,38,67,54,12,-17,-127,-76,-73,-101,61,88,41,21,-23,-36,-72,-127,123,24,115,23,-1,-60,-86,-100,45,77,37,19,-87,-34,-90,-118,112,65,99,3,-17,-60,-97,-86,-100,108,27,27,9,-24,-37,-81,-43,123,65,114,61,-1,-52,-91,-51,90,74,38,28,-19,-119}, 123));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{42,-20,-42,-79,-112,52,113,43,1,-15,-36,-67,-51,36,102,43,17,-88,-21,-80,-53,36,17,119,81,-87}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-111,121,88,46,89,-53,-61,-73,-110,113,19,52,3,-1,-62,-18,-103,100,78,106,13,-6,-56,-74,-127,107,84,44,77,-96,-6,-48,-87,-103,105,26,45,25,-27,-47,-80,-128,51,65,37,17,-24,-53,-19,-60,58,7,123,93,-73,-113,-27,-123,109,70,97,20,30,-18,-99,-119,-107,118,86,59,28,-74,-7,-94,-35}, 191));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{122,47,13,-9,-102,-112,-100,102,86,114,87,-80,-4,-66,-120,105,79}, 59),
                    com.pp.gossiphub.Guard.d(new byte[]{8,26,-22,-103,-103,-126,98,90,121,53,-5,-61,-75,-49,122,66,108,24,-2,-56,-70,-109,38,87,37,19,-21,-59,-32,-66,-117,105,83,123,28,-16,-54,-78,-40,53,96,50,2,-79,-29,-65,-117,104,72,107,30,-26,-120,-76,-111,108,80,32,10,-95,-13,-34,-72,-104,60,19,109,75,-88,-38,-91,-36,52,28,114,55,-15,-36,-70,-51,36,31,120,89,-27,-44,-17,-59,43,3,22,20,-14,-3,-47,-3,-44,42,2,105,21,-28,-97,-5}, 92));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121,5,104,33,-13,-64,-88,-61,36,1,2,48,17,-18,-56}, 142),
                    com.pp.gossiphub.Guard.d(new byte[]{115,39,1,-30,-33,-82,-54,74,71,46,8,-10,-120,-29,-92,116,69,83,126,18,-18,-101,-104,-106,119,68,34,85,-14,-63,-67,-100,48,91,38,8,-84,-49,-72,-122,120,67,41,18,-22,-125,-93,-113,100,63,74,60,12,-69,-5,-87,-120,123,79,117,27,-31,-110,-99,-97,108,69,109,58,-22,-58,-68,-115,39,64,42,22,-93,-53,-81,-122,-106,112,84,40,30,-70,-47,-73,-101,114,27}, 48));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{111,39,23,-27,-13,-98,-97,-123,107,91,42,11,-73,-98,-104,-107,107,18,29,6,-95,-114,-4,-36,59,3}, 35),
                    com.pp.gossiphub.Guard.d(new byte[]{43,-14,-38,-80,-105,103,18,29,21,-7,-53,-95,-64,43,79,39,28,-30,-44,-27,-112,98,80,38,5,11,-66,-47,-71,-115,127,85,120,95,-89,-104,-27,-61,34,24,112,14,-32,-55,-20,-97,107,89,104,50,-24,-55,-85,-128,105,1,12,41,80,-67,-11,-75,-116,120,84,62,18,-75,-40,-74,-124,116,92,60,78,-17,-55,-78,-123,103,76,103,87,-75,-108,-29,-125,115,69,31,60,17,-13,-40,-79,-100,124,25}, 120));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{32,-11,-21,-47,-16,-72,105,83,47,29,-73,-112,-11,-74,124,93,34,4,-81,-17,-95,-128}, 97),
                    com.pp.gossiphub.Guard.d(new byte[]{-61,-58,-79,-45,80,94,63,28,-6,-115,-115,-121,102,9,39,9,-90,-23,-95,-107,103,77,96,50,17,-7,-39,-5,-114,118,24,37,19,-13,-35,-65,-98,49,81,35,2,-83,-33,-65,-117,125,91,103,7,-15,-124,-84,-116,98,69,19,126,18,-18,-101,-82,-106,127,80,58,16,-76,-14,-89,-123,127,2,10,31,-27,-35,-81,-55,35,7,21,21,-31,-58,-90,-49}, 150));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{101,42,13,-19,-47,-19,-64,-84,107,79,59,30,-70,-97,-8,-80,115,88,39}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{-37,-61,-86,-125,39,64,55,11,-18,-126,-75,-120,-102,62,89,46,20,-22,-35,-73,-128,120,25,116,22,-4,-59,-75,-99,46,76,34,18,-86,-56,-91,-120,115,75,48,67,-19,-45,-32,-81,-116,120,79,62,14,-75,-104,-74,-104,113,20,39,19,-31,-112,-114,-98,125,64,50,74,-26,-38,-25,-86,106,71,40,66,-41,-63,-45,-85,-104,50}, 139));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{16,30,-20,-36,-76,-41,84,76,36,18,-31,-62,-16,-57,67,76,52,75,-58,-33,-26,-57,52,21,116,74}, 92),
                    com.pp.gossiphub.Guard.d(new byte[]{-8,-81,-123,109,68,50,69,-56,-58,-76,-124,108,51,30,56,18,-17,-33,-85,-40,123,83,35,17,-1,-110,-7,-63,34,28,125,92,-94,-118,-88,-122,99,6,49,5,-13,-126,-108,-114,-109,113,94,55,91,-42,-49,-10,-41,67,91,39,6,-30,-63,-65,-99,122,72,40,75,-30,-64,-81,-113,38,73,33,21,-25,-51,-77,-1,-97,111,89,123,24,-11,-41,-76,-99,112,80,115,1,-16,-42,-86,-126,116,2}, 171));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-128,-107,-117,113,16,8,26,-22,-103,-2,-41,69,69,49,22,-10}, 193),
                    com.pp.gossiphub.Guard.d(new byte[]{-34,-56,-72,-57,71,80,48,12,-81,-11,-95,-81,-34,105,83,123,27,-20,-52,-72,-101,116,64,54,82,-27,-47,-65,-99,45,77,37,14,-87,-37,-80,-113,113,71,43,66,-46,-63,-39,-69,-35,51,27,28,24,-21,-61,-10,-38,52,103,39,3,-14,-64,-18,-98,124,78,47,13,-88,-58,-88,-100,112,74,47,4,-82}, 138));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-41,-36,-69,-97,99,3,110,61,-27,-59,-71,-55,46,7,4,10,-21,-48,-74,-124,114,108}, 148),
                    com.pp.gossiphub.Guard.d(new byte[]{-58,-36,-73,-104,50,114,63,6,-32,-34,-32,-53,90,64,38,20,-90,-118,-28,-81,107,87,37,44,94,-14,-50,-5,-72,118,87,36,2,-16,-58,-96,-46,119,66,32,3,-83,-56,-71,-123,121,76,40,17,-21,-124,-27,-62,117,65,79,126,60,-20,-53,-74,-128,56,88,36,85,-40,-36,-79,-102,48,121,47,1,-7,-50,-28}, 150));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-128,-122,112,87,42,78,-49,-43,-69,-117,122,91,103,78,-56,-59,-69,-62,77,86,17,126,79,-87,-117,-13}, 211),
                    com.pp.gossiphub.Guard.d(new byte[]{96,55,29,-11,-52,-70,-51,95,95,43,14,-19,-117,-26,-128,106,87,39,19,-96,-21,-33,-81,-101,126,78,121,11,-29,-41,-78,-111,51,26,96,93,-67,-101,-3,-59,43,75,39,12,-89,-46,-92,-108,35,119,47,12,16,-3,-42,-4,-73,108,23}, 51));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-43,-58,-90,-98,61,123,47,29,-84,-115,-22,-70,120,66,35,1}, 148),
                    com.pp.gossiphub.Guard.d(new byte[]{-54,-36,-84,-37,91,76,44,24,-69,-31,-75,-125,50,69,63,79,-17,-40,-72,-124,103,72,60,2,-90,-47,-91,-109,113,1,33,49,26,-67,-49,-84,-109,109,91,63,86,-58,-43,-75,-105,49,31,111,40,-20,-33,-65,-54,38,8,19,19,-9,-58,-84,-62,114,80,90,59,25,-68,-38,-76,-128,108,94,59,16,-70}, 158));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{36,-23,-52,-86,-112,46,1,19,43,31,-16,-43,-75,-101,57,30,119,49,-16,-39,-96}, 103),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-91,-120,97,9,11,8,-17,-53,-73,-49,34,114,52,62,19,-12,-46,-70,-38,118,74,119,49,-16,-39,-96,-46,119,66,32,3,-83,-56,-71,-123,121,76,40,17,-21,-124,-27,-62,117,65,79,126,60,-20,-53,-74,-128,56,88,36,85,-40,-36,-79,-102,48,121,47,1,-7,-50,-28}, 173));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-8,-66,-120,111,66,102,39,-3,-45,-93,-110,115,63,22,16,29,-29,-102,-107,-114,57,22,103,65,-93,-101}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{-97,-114,102,76,43,19,-90,-10,-80,-126,101,68,108,127,27,-13,-56,-66,-120,57,76,54,4,-14,-47,-89,-46,98,68,46,9,-24,-116,-29,-37,36,26,114,86,-84,-124,-94,-116,101,0,75,63,13,-68,-18,-76,-107,119,84,61,85,-40,-59,-4}, 204));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{80,69,59,1,-96,-8,-86,-102,41,14,103,53,-11,-63,-90,-122}, 17),
                    com.pp.gossiphub.Guard.d(new byte[]{-29,-73,-123,52,114,39,5,-1,-126,-102,-116,124,11,62,6,-88,-58,-77,-111,107,78,35,21,-27,-65,-54,-68,-116,104,26,56,22,-13,-106,-90,-125,122,70,50,24,-81,-3,-84,-118,110,10,102,72,-63,-57,-74,-112,35,13,97,52,10,-20,-33,-77,-37,105,73,61,18,-14,-107,-75,-99,107,69,57,2,-21,-125}, 183));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-32,-83,-120,110,108,18,125,57,-11,-33,-85,-97,110,22,115,84,-44,-41,-68,-125}, 163),
                    com.pp.gossiphub.Guard.d(new byte[]{108,50,25,-14,-104,-108,-103,124,90,32,94,-79,-11,-95,-117,127,75,50,74,-26,-38,-25,-95,96,73,48,66,-25,-46,-48,-77,-35,120,73,53,9,-4,-40,-95,-101,52,21,114,5,-15,-33,-18,-84,124,91,38,16,-88,-56,-76,-59,72,76,33,10,-96,-55,-33,-79,-119,126,20}, 60));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-113,125,23,20,12,-28,-46,-95,-126,48,7,3,12,-12,-117,-122,-97,38,7,116,80,-76,-118}, 187),
                    com.pp.gossiphub.Guard.d(new byte[]{43,-14,-38,-80,-105,103,18,6,17,-7,-53,-31,-52,110,68,61,13,-11,-122,-79,-123,113,69,36,20,95,-23,-36,-86,-98,58,17,105,90,-92,-128,-28,-38,50,80,62,11,-82,-39,-83,-101,42,124,38,11,-23,-58,-81,-61,78,87,110}, 120));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{32,-11,-21,-47,-16,-88,122,74,121,94,-73,-27,-91,-111,118,86}, 97),
                    com.pp.gossiphub.Guard.d(new byte[]{-31,-75,-125,50,112,37,27,-31,-128,-104,-118,122,9,60,8,-90,-60,-79,-105,109,76,33,43,27,-67,-56,-70,-118,106,24,54,24,-15,-108,-96,-123,120,68,44,6,-83,-1,-86,-116,108,8,104,70,-61,-59,-80,-106,33,15,31,10,8,-18,-39,-75,-39,107,71,51,16,-16,-109,-77,-97,105,91,39,0,-23,-123}, 181));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{63,-12,-45,-73,-117,59,22,20,25,-2,-35,-15,-42,47,105,40,1,-8}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{-12,-86,-127,106,0,124,49,20,-14,-56,-10,-39,89,90,59,26,-76,-100,-14,-76,126,74,60,10,-11,-117,-91,-101,40,96,35,8,-9,-125,-92,-109,111,114,30,57,14,-12,-54,-67,-105,96,88,117,82,-77,-58,-80,-128,47,111,61,28,-25,-45,-23,-121,117,6,9,11,-32,-55,-31,-74,-98,114,72,57,85}, 164));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{125,57,13,-20,-49,-23,-86,126,86,36,23,-16,-126,-23,-83,-98,102,29,16,13,-76,-103,-22,-62,38,28}, 46),
                    com.pp.gossiphub.Guard.d(new byte[]{96,55,29,-11,-52,-70,-51,95,95,43,14,-19,-117,-26,-128,106,87,39,19,-96,-21,-33,-81,-101,126,78,121,11,-29,-41,-78,-111,51,26,96,93,-67,-101,-3,-59,43,75,39,12,-89,-46,-92,-108,35,119,47,12,16,-3,-42,-4,-73,108,23}, 51));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-26,-77,-111,107,14,22,0,-16,-65,-104,-3,-81,107,95,60,28}, 167),
                    com.pp.gossiphub.Guard.d(new byte[]{69,81,63,78,-52,-39,-65,-123,36,124,38,22,-91,-48,-84,-62,96,85,75,49,16,-3,-49,-65,-39,108,86,38,6,-76,-46,-68,-107,48,92,57,4,-8,-56,-94,-55,91,70,32,0,-92,-116,-30,-89,97,108,74,125,83,-69,-18,-84,-118,117,89,117,7,-29,-41,-76,-108,47,79,35,21,-1,-61,-92,-115,41}, 17));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-20,-95,-124,98,88,102,73,-51,-55,-93,-105,99,90,98,71,-96,-40,-37,-80,-113}, 175),
                    com.pp.gossiphub.Guard.d(new byte[]{-15,-87,-68,-107,61,127,52,19,-9,-53,-5,-42,80,90,54,0,-10,-55,-17,-63,45,110,36,5,-6,-36,-25,-119,119,4,4,7,-20,-45,-97,-72,-113,115,86,122,29,-22,-40,-90,-111,123,68,60,81,-74,-113,-70,-116,124,11,11,25,-8,-53,-65,-59,107,81,98,45,-17,-4,-43,-3,-86,122,86,44,29,-71}, 161));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{123,51,7,-30,-63,-29,-96,120,80,94,45,14,-68,-109,-105,-104,96,23,26,3,-70,-109,-32,-60,32,6}, 40),
                    com.pp.gossiphub.Guard.d(new byte[]{125,40,0,-18,-55,-67,-56,84,82,36,3,-26,-114,-31,-123,-111,106,88,46,91,-18,-40,-86,-112,115,65,116,0,-26,-48,-73,-118,46,5,125,70,-72,-100,-8,-50,38,68,42,7,-94,-43,-95,-81,-34,72,82,55,21,-6,-45,-9,-70,99,26}, 46));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-9,-83,121,71,118,83,-76,-32,-94,-108,117,75}, 94),
                    com.pp.gossiphub.Guard.d(new byte[]{24,10,-6,-119,-119,-110,114,74,105,55,-29,-47,-32,-85,-111,61,93,46,14,-10,-43,-74,-126,112,20,39,19,-31,-61,-17,-113,99,72,107,25,-2,-63,-77,-123,109,4,16,3,-25,-59,-97,-15,-35,90,90,41,13,-72,-104,-10,-95,97,65,48,30,-80,-36,-66,-120,105,79,106,8,-26,-34,-78,-116,105,70,108}, 76));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{28,17,-12,-46,-88,-42,57,119,47,15,-14,-47,-67,-46,55,16,8,11,-32,-33}, 95),
                    com.pp.gossiphub.Guard.d(new byte[]{41,-15,-44,-67,-43,87,92,59,31,-29,-125,-18,-94,116,82,45,12,-26,-121,-23,-59,65,77,39,19,-25,-26,-98,-78,-114,59,125,60,21,-28,-106,-77,-122,124,95,113,20,-3,-63,-67,-120,100,93,39,72,-95,-122,-79,-123,115,2,0,16,15,-14,-60,-4,-108,104,25,20,24,-11,-34,-12,-91,115,93,37,10,-96}, 121));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-23,-83,-103,112,83,117,54,-22,-62,-80,-125,124,14,101,33,-22,-46,-23,-92,113,8,101,86,-74,-110,-24}, 186),
                    com.pp.gossiphub.Guard.d(new byte[]{126,41,7,-17,-54,-68,-57,85,81,37,4,-25,-115,-32,-70,-112,105,89,41,90,-19,-39,-91,-111,112,64,115,1,-27,-47,-88,-117,45,4,122,71,-69,-99,-9,-49,37,69,45,6,-95,-44,-34,-82,-35,73,85,54,22,-5,-36,-10,-71,98,29}, 45));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{109,62,30,-26,-123,-109,-121,117,4,101,66,-46,-48,-38,-69,-103}, 44),
                    com.pp.gossiphub.Guard.d(new byte[]{73,93,43,90,-40,-51,-93,-103,56,96,50,2,-79,-60,-96,-50,108,89,63,5,-28,-55,-77,-125,37,80,34,18,-14,-128,-34,-80,-103,60,72,45,16,-20,-44,-66,-43,71,82,52,20,-80,-128,-18,-85,109,88,62,73,-89,-121,-110,-112,118,65,45,65,-13,-17,-37,-72,-104,59,91,55,1,-29,-33,-72,-111,61}, 29));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{11,3,-23,-39,-83,-112,36,7,5,10,-19,-51,-79,-63,38,63,121,56,17,-24}, 78),
                    com.pp.gossiphub.Guard.d(new byte[]{-44,-63,-89,-99,60,67,54,0,-18,-33,-21,-123,103,8,37,9,-28,-42,-89,-52,33,112,86,61,22,-68,-35,-88,-106,117,23,50,7,-5,-61,-74,-98,103,65,110,75,-84,-33,-85,-103,40,102,54,21,-24,-38,-30,-114,114,63,114,50,31,-16,-102,-113,-103,123,67,48,90,-77,-102,-112,-98,123,71,96,46,-22,-60,-23,-100,110,86,127,68,-60,-57,-84,-109,-33,34,0,124,79,-86,-119,-12,-41,83,91,49,1,-11,-56,-16,-45,51,13,127,91,-70,-128,-26}, 149));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{124,43,31,-6,-50,-22,-49,40,101,41,4,-10,-57,-30,-94,111,118,80,125,62,-12,-43,-86,-116}, 47),
                    com.pp.gossiphub.Guard.d(new byte[]{52,-29,-55,-95,-128,118,1,19,58,12,-21,-39,-5,-71,118,81,57,90,-75,-47,-67,-122,116,66,111,95,-67,-100,-5,-38,41,0,40,20,-91,-59,-83,-101,33,67,74,45,9,-13,-42,-6,-102,119,94,56,85,-30,-46,-66,-124,117,6,110,75,-84,-33,-85,-103,40,102,54,21,-24,-38,-30,-78,101,109,72,56,82,-69,-1,-81,-99,101,79,117,23,-26,-63,-91,-97,98,75,63,76,-40,-49,-69,-98,98,6,53,5,-6,-47,-31,-113,-118,106,29,37,20,-17,-53,-8,-125,119,71,51,22,-26,-111,-77,-128,103,67,63,75,-84,-119,-86,-120,103,87,32,67,-31,-50,-87,-79,-34,121,78,52,10,-22,-104,-75,-103,122,71,39,82,-27,-33,-17,-59,56,28,123,75}, 103));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-34,-44,-90,-118,98,13,14,18,-6,-56,-69,-108,38,13,9,2,-6,-127,-116,-87,-48,61,14,107,74,-80}, 146),
                    com.pp.gossiphub.Guard.d(new byte[]{-44,-61,-87,-127,96,86,97,44,26,-24,-40,-80,-37,115,87,120,19,-28,-38,-92,-105,125,70,62,67,-82,-56,-94,-97,111,91,104,19,-25,-41,-93,-122,118,1,44,58,8,-8,-48,-5,-46,40,21,101,70,-91,-99,-13,-109,127,84,111,26,-20,-36,-21,-65,103,68,40,5,-18,-124,-113,-108,47}, 135));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-107,-70,50,112,37,27,-31,-115,-100,-121,107,80,104,65,-90,-10,-76,-122,103,69}, 212),
                    com.pp.gossiphub.Guard.d(new byte[]{1,21,-29,-110,-112,-71,47,111,56,24,-28,-118,-103,-124,102,95,101,76,-9,-41,-77,-114,-116,62,122,46,30,-1,-41,-8,-128,126,80,58,83,-45,-8,-16,-96,64,4,108,31,-27,-119,-85,-107,103,67,48,67,-92,-127,-77,-70,-116,107,89,123,21,-21,-36,-78,-124,102,20,50,7,-27,-33,-94,-113,121,69,40,11,-27,-60,-66,-56,37,119,51,7,-28,-60,-97,-67,-124,127,87,63,10,-72,-28,-73,-109,113,19,122,70,-94,-97,-93,-98,37,11,101,73,-50,-58,-75,-111,36,11,118,83,-80,-14,-51,-12,-36,52,26,13,13,-27,-44,-70,-44,59,3,105,64,-30,-35,-28,-62}, 85));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-48,-61,-73,-123,-33,92,92,63,16,-17,-55,-8,-47,54,103,49,0,-26,-34,-94,-118}, 131),
                com.pp.gossiphub.Guard.d(new byte[]{21,44,27,-67,-2,-70,-103,114,77,39,86,-58,-43,-91,-105,49,95,33,78,-7,-60,-82,-54,104,88,55,65,-10,-124,-92,-125,108,69,31,46,28,-5,-34,-6,-101,125,81,57,7,-15,-109,-80,-104,119,15,43,9,-27,-33,-71,-55,123,72,102,28,-21,-42,-30,-126,97,113,30,47,25,-24,-50,-74,-118,114,22,60,26,-77,-125,-15,-124,110,94,109,13,-27,-45,-67,-127,106,67,107}, 64));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{95,120,26,49}, 24).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{19,54,-33}, 84).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{60,-54,-8,-120,-96}, 112).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-12,-126,-71,75}, 146).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-104,-73}, 150).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{75,114,4,35,-47}, 24).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72}, 120).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-1,-105,-89,85,99}, 179).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-77,-108,105,77,120,54,-6,-39}, 189)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-28,-55,-94,-56,72,104}, 108)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-48,-44,-71,-110,56,97,55,25,-31,-42}, 156)));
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
            com.pp.gossiphub.Guard.d(new byte[]{-109,-88,-125,106,76,50,27,-70,-42,-70,-100,62,67,58}, 188), com.pp.gossiphub.Guard.d(new byte[]{6,59,30,-11,-47,-95,-114,45,89,34,54,16,-78,-49,-82}, 41), com.pp.gossiphub.Guard.d(new byte[]{125,2,-14,-58,-96,-62,127,94}, 82), com.pp.gossiphub.Guard.d(new byte[]{67,-8,-33,-26,-118,110,72,106,23,-10}, 108),
            com.pp.gossiphub.Guard.d(new byte[]{12,52,4,-18,-5,-47,-81,-45,121,83,55,87,-28,-61}, 35), com.pp.gossiphub.Guard.d(new byte[]{-30,-120,106,94,40,71,-26,-62,-89,-53,104,81,52,79,29,-9,-45,-13,-120,111}, 205), com.pp.gossiphub.Guard.d(new byte[]{-96,-54,-84,-104,106,5,40,12,-27,-119,-92,-108,44,64,40,14,80,-19,-56}, 143)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{79,46}, 60);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{122,93,53,19,-69,-105,-21,-56,39,22,107,84,-68,-62,-93,-97,108,1}, 31) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{19,52,21,-12,-25,-92,-107,122,70,54,45,-16,-44,-91,-50,63,18,100,14,-20,-34,-24,-120,112,72,47,89,-95,-59,-36,-74,-110,60,10,111,73,-72,-119,-10,-38,100,65,61,18,-65,-117,-22,-62,99,68,39,54,-5,-60,-87,-105,97,124,35,5,-22,-65,-116,-29,-45,127,95,47,87,-7,-61,-71,-104,25}, 60);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-126,-84,-66,77,110,12,58,-50,-15,-27}, 193) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-114,-30,-97,114,89,61,13,-22,-119,-89,-115,109,13,32,16,15,-63,-51,-82,-108,121,92,43,4,-74,-102,-89,-118,97,69,53,2,-95,-49,-91,-123,42}, 174) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{108,12,49,-69,-115}, 57)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{13,56,-56,-4,-101,-76,93,75}, 94) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{92,104,15,59,-38,-16,-35}, 29));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-39,-29,-126,-76,87,123}, 152).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{-29,-127,-78,62,10}, 182)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{68,100,9,67,-75}, 17));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{-24,-120,-67,55,1}, 189)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{126,9,63,-51,-24,-123,-94,122}, 45) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-113,-71,88,106,9,33,-126}, 206));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{127,9,40,-38,-7,-111}, 62).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-12,-108,-103,-45,37}, 161)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-23,-93,-128,96,3,16,14,-17,-21,-98,-78,-114,59,108,48,10,-29,-61,-76,-104,51,127,48,3,-5,-53,-65,-52,35,120,38,7,-13,-122,-118,-86,42,12}, 167))));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-25,-62,-81,-79,-112,120,95,47,19,-9,-33,-7,-40,59}, 99)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-17,-82}, 179), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-123,-103,-100,113,94}, 191)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{70,113,6,58}, 17), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{109,56,17,-29,-33,-69,-109,51,84,62,2,-81}, 58) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-95,-44,-48,-2,-101,117,85,51,10,-16,-105,-70,-102,117,87,59,31,-9,-127,-32,-61}, 129));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-27,-105,-74,64,99,119}, 164));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{0,52,-47,-21,-105}, 82), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-80,-109,121,88,46,28,-4,-105,52,117,-74,19,19,4,-28,-64,-29,-66,117,69,41,0,-26,-64,-26,-119,109,85,39,65,-28,-2,-54,-68,-46,53,20}, 160));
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{108,38,19,-29,-41,-28,-124,99,76,37,127,28,-14,-35,-87,-98,57,94,62,4,-26,-64,-1,-46,101,88,42,0,-83,-40,-86,-102,41,123,62,8,-26,-124,-126,-114,109,14}, 41));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{18,56,-54,-2,-106}, 94).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{83,123,11,57,-41,-102,-15,-75,86,110,117}, 31) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-102,108,66,37,59,94,-67,94,91,88,57,24,20,25,-4,-38,-96,-56,49}, 196) + cn + com.pp.gossiphub.Guard.d(new byte[]{-119,-24,-101,38,5,8,21,-84}, 169) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{123,45,6,-30,-36,-28,1,-126,-125,96,12,27,-15,-39,-72,-114,57,123,56,31,-5,-57,-13,-35,49,98,32,13,-26,-55,-65,-103,41,7,103,53,-15,-59,-92,-121,33,6,31,31,13,-20,-41,-93}, 41));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{76,71,51,31,-2,-34,-7,-48,84,89,60,26,-32,-110}, 31) + cn + com.pp.gossiphub.Guard.d(new byte[]{107,-120,9,10,-25,-86,115,10}, 75) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-42,-96,-114,105,79,106,73,106,39,100,-59,36,96,45,8,-18,-20,-124,-3}, 144) + cn + com.pp.gossiphub.Guard.d(new byte[]{-108,-13,-114,49,16,9,27,-24,-64,-15,-54}, 180) + en + com.pp.gossiphub.Guard.d(new byte[]{-91,-124,-65,-62,33,108,73,112}, 133) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{125,43,12,-24,-46,-22,11,-120,-123,102,54,-31,-49,-89,-126,116,63,125,50,21,-11,-55,-7,-41,55,112,32,17,-1,-110,-2,-48,77,65,34,31,-1,-118,-26,-56,75,67,51,1,-17,-126,-25,-64,-66,110,77,48,2}, 47));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-115,-98,126,70,101,52,-1,-53,-89,-122,102,1,3,55,31,-14,-49,-5,-71,107,77,62,5,-16,-58}, 204)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-65,-117,103,70,38,65,-96,125,62,127,-36,59,121,54,17,-7,-59,-17,-44}, 167) + cn + com.pp.gossiphub.Guard.d(new byte[]{74,-87,-44,-25,-58,64,74,38,16,-26,-39,-123,-2}, 106) + en + com.pp.gossiphub.Guard.d(new byte[]{4,99,30,-95,-128,-13,-88,-45}, 36) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{14,30,-5,-35,-95,-41,-12,-75,-10,83,-63,-44,-68,-118,109,89,108,40,-27,-64,-90,-108,38,10,100,48,-9,-45,-89,-70,-34,50,28,28,31,-12,-53,-9,-39,53,120,54,4,-12,-36,-17,-56,45,109,59,26,-27,-47}, 92));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-6,-91,108,90,48,23,-11,-112}, 91) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,-105,99,79,46,14,-87,-120,37,102,-89,4,99,39,-17,-102}, 207) + en + com.pp.gossiphub.Guard.d(new byte[]{51,78,113,51,-31,-108}, 19) + cn + com.pp.gossiphub.Guard.d(new byte[]{-89,-38,-27,-93,110,24}, 135) + gm + com.pp.gossiphub.Guard.d(new byte[]{2,61,64,51,-24,-109}, 34) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-83,-122,98,92,100,-127,2,3,-32,-116,-101,105,28,24,21,-16,-42,-92,-42,58,20,20,23,-4,-61,-17,-63,45,105,37,15,-5,-49,-66,-58,42,4,15,7,-9,-59,-45,-2,-37,60,122,42,9,-12,-50}, 169));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{47,-30,-44,-70,-99,115,22,125,49,-3,-110}, 124) + en + com.pp.gossiphub.Guard.d(new byte[]{-87,74,71,68,37,103,45,66}, 137) + cn + com.pp.gossiphub.Guard.d(new byte[]{-98,63,124,-71,26,30,21,-73}, 190) + gm + com.pp.gossiphub.Guard.d(new byte[]{107,-120,9,10,-25,-86,115,10}, 75) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{99,24}, 47).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-61,-77,-127,111,2,35,25,15,-1,-50,-81,-98,126,25,44,24,-74,-7,-94,-35}, 135) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{115,93,-79}, 83) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{77,89,58,26,-9,-40,-73,-107,48,-51,-50,-49,-84,-24,-91,-124,120,75,35,17,-31,-125,-13,-63,97,124,74,52,19,-11,-102,-74,-118,55,68,48,27,-29,-41,-65,-48,104,79,32,9,-85,-34,-90,-56,117,67,35,22,-26,-47,-87}, 24));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{53,-3,-63,-77,-103,52,70,60,29,-1,-52,-91,-120,104,11,103,87,-88,-21,-80,-53}, 121) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{57,-47,-27,-105,-67,79,108,15,61}, 117).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{109,94,38,93,-48,-51,-12,-39}, 32) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-68,-46,-76,-39}, 156) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{2,27,-94}, 78) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-69,-34,-74,-99,100,88,114,0,-77,-41,-87,-103,124,90,109,5,-27,-118,-67,-128,110,85,101,3,-30,-49,-92,-64,-41,83,92,36,65,-70,-11,-82,-39}, 155) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-63,-54,-78,-55,100,66,48,0,-24,-125,-85,-110,32,83,72,115}, 140) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{8,104,43,-16,-117}, 41) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-26,-116,106,85,35,13,-23,-5,-112}, 198)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{125,8,62,-35,-17,-106,-89,76}, 46).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-32,-42,-75,-121,33,99,80,55,19,-17,-101,-15}, 102) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{9,9,4,-14,-52,-78,-122}, 41));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{105,55,0,-26,-48,-78,-64,-41}, 38)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{48,24,122,72,-75,-97}, 25)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{21,-74,-13,48,-111,-110,-128,111,95,40,75,-55,-58,-95,-119,117,5,108}, 53)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-84,-124,-18,-36,33,11,10,110,77}, 133));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-21,8,-119,-118,103,53,-32,-56,-81,-62,44,30,31,117}, 203)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-125,-118,124,91,41,75,-55,-58,-95,-119,117,5,111}, 208) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-21,-52,41,106,40,7,-9,-64,-29,-55,52,16,15,127}, 203) : com.pp.gossiphub.Guard.d(new byte[]{111,47,-3,-36,-89,-125,108,76,102}, 79))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-102,-74}, 216).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{15,29,-21,-54,-27,-90,108,77,50,20,95,-33,-51,-84,-105,115,92,60,87,-66,-10,-69,-102,124,66,112}, 73) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-19,-112,43,109,44,5,-12,-122}, 205) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{2,14,-19,-128,-34,-88,-100,117,87,59,27,-12,-46,-10,-121,113,64,61,4,-30,-52,-85,-98,44,94,58,13,-23,-45,-93,-127,36,66,55,21,-17,-14,-33,-87,-107,120,91,53,20,-18}, 67));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-19,-65,-123,100,7,4,10,-21,-48,-74,-63,65,111,78,49,21,-2,-34,-8}, 171)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-125,-85,65,113,5,56}, 198);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-98,115,68,43,25,-1,-117,-71,-116,124,7,50,10,-92}, 210) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-91,-124,127,91,52,20,-81,76,77,78,43,102,38,11,-20,-122,-109,-123,111,87,36,64,20,-5,-40,-84,-120,58,107,55,20,-3,-48,-96,-128,50,87,37,3,-30}, 182));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-24,-74,-101,124,83,33,7,-77,-48,-66,-97,124,90,40,8,-85,-34,-90,-56}, 186) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-14,-103}, 128).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-30,-59,-91,-103,41,91,34,18,-91,-48,-84,-62}, 110) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{117,35,2,-3,-39,-86,-118,45,-50,-53,-56,-87,-21,-88,-118,105,65,32,22,-95,-111,-97,-67,-110,117,85,122,86,-72,-59,-77,-102,100,86,60,81,-28,-64,-18,-97,105,77,56,12,-5,-49}, 52));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{60,-15,-44,-78,-120,58,20,102,87}, 127) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{73,77,57,16,-13,-107,-89,-106,102,17,36,0,-82,-31,-70,-59}, 26) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-77,-115,96,19,33,5,-15,-56,-85,-51,99,89,106,27,-19,-44,-78,-124,118,87,98,20,-16,-5,-33,-87,-103,104,26,45,23,-73,-6,-93,-38}, 183) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-126,-124,110,73,40,76,-8,-49,-67,-56,42,24,101,40,-11,-116}, 209) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{45,-52,-27}, 106).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-33,-45,-76,-119,109}, 157) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{97,45,14,-13,-21,-37,-81,-113}, 35) : com.pp.gossiphub.Guard.d(new byte[]{127,50,27,-26}, 56)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-125,-84,78,101}, 196).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{112,61,24,-2,-36}, 51) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{21,7,-12,-36}, 83) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{31,30,-8,-50,-83}, 76) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-24,-86,-108,100,83}, 164) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-93,-116,105,113,95}, 132) : com.pp.gossiphub.Guard.d(new byte[]{101,81,59,15,-5,-62}, 32))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{-113,-67,-120,120,11,62,6,-88}, 175) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{1,47,14,-15,-43,-66,-98,57,-38,-41,-44,-75,-26,-74,-99,97,85,33,78,-94,-116,-81,-123,41,25,103,11,-22,-46,-90,-62,117,79,31,44,24,-6,-55,-65,-118,112,23,30,32,-48}, 64));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{19,127,79,-80}, 51) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{59,-34,-9}, 124).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{4,7,-20,-45,-97,-83,-104,104,27,46,22,-72}, 67) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-112,-113,114,84,57,31,-70,91,88,85,54,102,36,22,-4,-43,-16,-34,46,106,41,6,-86,-58,-70,-57,116,64,43,19,-25,-49,-32,-116,-106,114,76,123,14,-10,-104,-92,-113,123,87,115,58,-60,-12}, 193));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-126,-127,110,81,97,77,65,-66}, 197) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-93,-118,-110,-112,-102,112,89,124,74,-70,-51,-73,-41,101,76,58,16,-69}, 131)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{110,7,43,-62}, 41).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{35,16,-9,-45,-81,-37,105,92,44,87,-30,-38,-12}, 96) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-31,-64,-93,-121,104,72,107,-120,9,10,-25,-91,106,72,47,7,-30,-44,-97,-79,-113,60,72,42,28,-10,-45,-10,-60,52,112,61,24,-2,-113,-70,-126,44,88,51,7,-21,-121,-114,-80,64}, 114));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{54,-5,-38,-68,-126,48,77,33,2,-1,-33,-81,-115,40,83,41,69}, 117) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-114,-102,108,90,37,91,-23,-36,-84,-41,98,90,116}, 193) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{5,19,-14,-51,-87,-70,-102,61,-34,-37,-40,-71,-21,-89,-109,123,80,115,67,-79,-43,-95,-117,127,75,50,74,-32,-58,-25,-127,100,73,38,66,-11,-49,-97,-84,-104,122,73,63,10,-16}, 68));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{8,2,-18,-40,-82,-111,39,68,42,11,-16,-42,-92,-124,-33,106,82,124}, 77) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115);
            if (com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-126,-76,83,97}, 168).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-22,-119,-90}, 173).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-34,-60,-87,-126,109,83,53}, 140) : (com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{41,-26,-63,-87,-107}, 106) : com.pp.gossiphub.Guard.d(new byte[]{64,70,48,23,-22}, 19)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{11,46,-57}, 76).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-118,-120,105,86,48}, 200) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-118,-120,105,86,48,6,-16,-46}, 200) : com.pp.gossiphub.Guard.d(new byte[]{-117,-114,103,90}, 204))) : (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-41,-36,-69,-97,99}, 148) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{118,58,11,-31}, 48) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{50,-12,-54,-66,-119}, 126) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{113,53,1,18,-9,-45,-67}, 34) : com.pp.gossiphub.Guard.d(new byte[]{65,68,34,8,-21}, 18))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{110,25,41,-52,-4}, 61).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{103,54,0,-25,-43,-17,-83,98,69,37}, 52) : (com.pp.gossiphub.Guard.d(new byte[]{126,29,58}, 57).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{25,24,-15,-56}, 94) : (com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-58,-53,-86,-116,114}, 133) : com.pp.gossiphub.Guard.d(new byte[]{-53,-61,-87,-103,109,80}, 142)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{86,-39,-37,-80,-103,116,84,111,46,-83}, 118) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{6,5,-15,-51,-75,-121,33,-62,-65,-4,93}, 71) + fName + com.pp.gossiphub.Guard.d(new byte[]{-90,-42,-80,-126,123,82,96,57,11,-15,-48,-5,-115,113,81,59,19,-75,-60,-65,-109,104,89,33,9}, 134));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-102,-107,-105,116,93,48,16,-77,-14,-15}, 186) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-121,-118,-118,103,72,98,19,-27,-13,-37,-68,-113,126,94}, 167));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-128,-13,-79,-98,119,27,21,63,-34}, 160)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-127,-117}, 192).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-45,-81,-38,107,77,57,24,-4,-38,-76}, 157))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{50,-38,-3,-106,-80,86,114}, 125), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{26,90}, 76);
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
