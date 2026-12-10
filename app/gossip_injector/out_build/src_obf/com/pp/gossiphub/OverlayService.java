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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-33,-72,-123,102,93,35,26,-16,-62,-83,-127,127}, 184);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{31,24,-27,-58,-67,-125,50,121,49,29,-20,-62,-66}, 88);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{34,15,18,-80,-48,-71,-119,125,92,63,22,-5,-48,-89,-35,117,94,35,28,-25,-35,-92,-118,120,75,39,21}, 65);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-29,-117,-95,81,101,24}, 166);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{95,-69,-102}, 108);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-10,-42,53,20,115}, 199);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-128,-29,-62}, 180);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74}, 100);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-110,-14,-47,48,47}, 163);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-5,-41,54}, 200);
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
        return com.pp.gossiphub.Guard.d(new byte[]{88,38,11,-20,-61,-79,-116,106,86}, 42).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-41,-85,-128,105,68,52,113,22,-12,-56}, 41).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{34,8,30,-15,-50,-65,-119,111,80,43,18,-28}, 65).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,109,63,4,-37,-38,-73,-112,118,80,120,54,-4,-46,-67,-126,83,93,59,4,-1,-50,-72}, 195).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{117,71,45,3,-26,-34,-67,-122,96,72,62}, 22).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-79,-126,105,77,61,5,-17,-63,-75,-108,60,82,34,22,-2,-39,-93,-122,99,71,45,21}, 96).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{33,25,-31,-60,-84,-127}, 81).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{35,48,19,-77,-52,-78,-108,55,82,54,27}, 64).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-55,-66,-118,109,70,38,3,-23,-46,-86}, 173).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-59,-86,-119,45,69,32,13,26,-80,-39,-82,-102,125,86,54,19,-7,-62,-70}, 166).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{111,86,32,16,-4,-36,-66,-107}, 24).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,51,31,-12,-127,-81,-108,97,5,61,5,-5}, 214).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-84,-100,108,86,50,11,-32,-59}, 207).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-90,-127,-110,123,19,63,9,-5,-61,-95,-39,119,92,57}, 69).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{2,-12,-34,-88,-101,100,66,45,24,-26,-37,-77}, 114).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,72,50,24,-14,-63,-70,-100,63,86,61,1,-2,-40,-27,-116,104,68,43,72,-31,-61}, 188).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{57,25,-2,-54,-86,-99,118,82,60,2,-10,-64}, 93).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{90,55,26,-72,-47,-79,-106,98,31,35,10,-17,-125,-88,-126,124,76,58,73,-30,-62}, 57).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-92,-115,114,83,86,46,21,-3,-55,-72,-106,106}, 195).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-20,-53,-123,-107,112,71,9,25,-3,-48}, 156), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-28,-61,-84,-123,-96,119,89}, 131)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{88,63,16,-7,-28,-77,-99}, 63))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-60,-76,-126,102,72,36,9,-17,-11,-82,-119,106,67}, 178), com.pp.gossiphub.Guard.d(new byte[]{23,-32,-35,-66,-123,123,66,40,26,-27,-55,-73}, 112));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{18,-5,-64,-95,-104,96,71,47,31,-18,-60,-72}, 117);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-100,110,82,41,1}, 77)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-82,-119,106,67,26,16,-22,-42,-83,-123}, 201))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-7,-53,-65,-123,109,67,44,12,-40,-63,-92,-119,102,125,53,9,11,-14,-40}, 143), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-89,-124,109,64,48,67,-54,-56,-76}, 169)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{23,27,-13,-34,-93,-49,77,95,57,2,-7,-52,-70}, 84)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-28,-76,-100,116,87,45,65,-51,-10,-48,-72,-114,59,110,32,27,-8,-39,-69}, 167)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{55,-17,-53,-28,-87,99,76}, 103)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-124,99,76,44,65,-60,-16,-55,-77}, 167)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-85,-97,109,79,41,9,-32,-103,-114,-128,115,107,30,14,8,-6,-44,-67}, 171)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-125,-83,-97,103,69,123,59,-16,-43}, 192)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-53,-33,-73,-97,98,95,59,84,-43,-64,-66,-125,123,14,11,13,-25,-58}, 155)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-67,-110,102,21,7,22,-13,-111,-108,-122,120,72,62}, 185)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{48,-7,-58,-89,-102,98,17,24,14,-4,-49,-93,-103}, 119) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{10,-19,-58,-81,-74,120,76,33}, 109)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{18,-11,-34,-73,-82,96,68,41}, 117))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-21,-39,-87,-109,127,81,50,18,-54,-45,-78,-97,116,111,63,5,-22}, 157), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{36,9,-24,-118,-79,-115,98,75,90,42,83,-12,-46,-82}, 71)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-82,-125,102,4,27,9,-2,-31,-92,-119,106,76,38,78,60,-10,-36,-77,-120,89,75,45,30,-27,-48,-90}, 205)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-101,108,71,39,23,-29,-55,-69,-113,106,2,40,24,-16,-40,-77,-119,104,77,45,7,-13}, 122)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-56,-85,-53,116,74,44,79,-22,-2,-45}, 136)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-9,-36,-65,-33,119,78,35,8,-94,-49,-72,-120,111,72,40,1,-21,-44,-84}, 148)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{29,-14,-47,-11,-101,119,92,121,23,-20,-39,-3,-123,125,67}, 126)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{53,26,-7,-99,-75,-112,125,74,96,14,-2,-54,-80,-112,38,70,47,8}, 86)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-23,-58,-91,-55,118,64,42,4,-9,-56,-82,-15,-104,111,83,40,14,-73,-34,-74,-102,121,26,55,21}, 138)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{93,50,17,-75,-34,-68,-99,103,24,38,17,-14,-100,-75,-103,121,75,63,66,-17,-51}, 62)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-127,110,88,46,13,-32,-57,-88,-127,112,12,38,15,12,-19,-44,-84,-109,123,75,58,24,-28}, 112) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-18,-57,-76,-107,108,84,43,3,-13,-62,-48,-84}, 137) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-80,-121,99,89,59,23,-83,-19,-89,-113,123,92}, 149), com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-70,-48,-74,-125,115,82,38,26,-26,-56,-16,-103,107,95,37,13,-29,-54,-87,-109,111,74,42,67,-28,-64,-87,-77,-101,121,18}, 61));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-15,-48,-32,-78,-107,108,100,54,16,-5}, 129), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{72,43,4,-39,-64,-87,-126,107,77}, 41), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{101,48,7,-32,-37,-66,-98,47,124,40,29,-2,-61,-69,-115,99}, 54), com.pp.gossiphub.Guard.d(new byte[]{-111,-116,-102,127,78,57,91,-10,-42,-65,-41,127,91,116,7,-3,-111,-128,-65,46,97,4,59,-86,-49,-95,-107,117,81,106}, 193));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{-63,-21,-103,-77,78,120,27}, 143).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{82,81,50,31,-6,-64,-71,-52,36,10,8,11,-28,-61,-74,-105,35,96,45,15,28,-11,-40,-72}, 19),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{114,46,0,-29,-55,-81,-54,102,90,103,21,-32,-41,-80,-117,110,78,31,44,24,-22,-44,-79,-100,124,23,52,12,-76,-14,-74,-100,121,65,96}, 48) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{121,92,49,30,-59,-48,-68}, 30), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{52,27,-28}, 95), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{53,23,-2,-60,-66,-114,121,118,41,19}, 80), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-55,-71,-103,107,93,33,8,-24,-6,-96,-126,123,82}, 173), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-48,-86,-108,100}, 102), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{3,-6,-9,-94,-98,117,77,49,7,-27}, 106), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{98,15,36,-62,-1}, 47).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-124,-109,103,66,54,0,-79,-3,-82,-121,99,88,46,4,-24,-58,-92,-125}, 215), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-12,-80,-69,-97,105,89,123,40,-4,-55,-94,-97,103,81,55,82,-71}, 161) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{50,-78,-36,-79,-127,106,76,56,4,-8,-48,-24,-122,118,85,100,22,-14,-59,-95,-85,-101,61,85,40,90,-21,-35,-90,-125,124,70,54,22,-65,-112,-97,-126,104,77,56,15,-87,-57,-73,-125,107,4,19,50,-95,-20,-9,-114,-35,104,84,122,12,-24,-45,-73,-127,113,29}, 115));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{89,93,48,23,-1,-61,-86,-50,72,84,59,3,-5,-51,-93,-58,42,4,17,7,-9,-49,-44,-69,-103}, 21),
                                    com.pp.gossiphub.Guard.d(new byte[]{-105,-106,119,86,33,2,-80,-55,-95,-97,44}, 214) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{7,49,4,-9,-125,-80,-124,118,112,85,56,24,-69,-43,-85,-40,114,78,37,29,-31,-41,-75,-34}, 39));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{45,22}, 23) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-20,-118,-78,76}, 191).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{69,32,13,26,-63,-44,-72}, 34))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-38,-67,-106,127,102,49,19}, 189))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{29,40,-40,-20,-117,-92,77,91}, 78) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-57,-83,95,126,8,43,-49}, 205));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{11,-29,-11,-96,-122,109}, 108), com.pp.gossiphub.Guard.d(new byte[]{126,29,76,-57,-30,-103,-56,84,67,55,18,-22,-63,-92}, 46), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{20,-6,-18,-71,-127,100}, 115))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-13,-110,-63,76,87,110}, 163))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-24,5,-122,-121,100,49,-25,-64,-92,-90}, 200))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-110,-79,32,83,118,13}, 194))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-126,35,96,93,62,111,57,26,-2,-64}, 162))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-24,-9,-70,93,100,115}, 153) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{124,42,4,-20,-60,-25,-76,96,87,55,13,-13,-59,-37,-1}, 44)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-39,-120,-117,-82,85}, 106));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-12,-97,-85,71,13,108,79}, 167), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{7,49,-48,-30,-127,-87}, 70)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{22,27,-3,-36,-76,-109,123,71,35,11,-85,-34,-90,-56}, 85) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{102,73,-88}, 72));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-22,-58,-80,-122,121}, 101)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-13,-57,-85,-57,71,73,40}, 107)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{91,115,25,41,-35,-32}, 30));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-6}, 140), com.pp.gossiphub.Guard.d(new byte[]{46,10,105}, 27), com.pp.gossiphub.Guard.d(new byte[]{116,85,-78}, 77), com.pp.gossiphub.Guard.d(new byte[]{-104,-4,-40,55}, 170), com.pp.gossiphub.Guard.d(new byte[]{73,-85,-118,-23}, 124), com.pp.gossiphub.Guard.d(new byte[]{-125,-31,-64,63,30}, 178) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-1,-83,-116,119,67,121,61,-7,-45,-89,-109,106}, 190)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-86,94,118}, 190).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-119,-127,117,71,45,64,18,-21,-50,-88,-37,120,92,120,22,-30,-107,-72,-106,115,66,36,79,-65,-116}, 197)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{87,95,36,10,-4,-115,-83,-53,124,72,36,14,-30,-123,-120,-122,116,68,44,127,86,-84,-100,-10,-38}, 18) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{113,58,2,-71,-12,-95,-40,53}, 60) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{55,95,59,84}, 23) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{32,-3,-124}, 108) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-89,-62,-86,-127,112,76,102,20,95,-5,-59,-75,-120,110,25,-70,-9,52,-107,-122,-110,124,86,53,85,-82,-31,-70,-59,42,24,104,74,-90}, 135) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{69,-21,-51,-82,-104,32,120,81,56,15,-69,-49,-87,-40,99,89,117,56,-27,-100}, 101) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{72,127,13,39,-37,-13,-125,-79,95,78}, 27) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{113,4,50,41,-37}, 34).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-123,-79,-118,120,78,123,75,-71,-107,-9,-49,44,13,106,75,-88,-119}, 192)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-127,-115,118,68,50,127,45,-8,-50,-83,-97,57,123,56,31,-5,-108,-91,-109,125,69,42,78,-91,-99,-21,-57,41,17,126,95,-68,-99,-6,-37,40}, 196));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{118,60,29,-30,-60,-90,-128,106,12,24,15,-5,-34,-94,-58,35,4,1,13,-32,-46,-37,-2,-66,115,82,52,10,-74,-103,-8}, 52));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-96,71,117,16,44,-62,-29,-104,-66,117}, 180) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{11,46,-57}, 76).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-127,-83,71,115,7,6}, 196).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{98,1,46}, 37).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{93,121,19,39,-45,-22}, 24).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-49,-94,-116,35,84,32,12,10,-5,-99,-12}, 135) + qv + com.pp.gossiphub.Guard.d(new byte[]{93,-77,-45,-95,-128,99,71,40,8,-85,72,73,74,39,114,44,20,-71,-126,-3,-35,-33,42,13,108,91,-13,-54,-8,-124,119,83,49,0,-26,-111,-79,-127,122,68,97,9,-21,-57}, 116));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-127,-76,68,83}, 210) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-20,-98,-78}, 144) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{87,127,15,61,-37}, 27).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{107,7,40,-43,-15,-101,-94,78,109,60}, 41) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-23,-100,-86,65,115}, 186).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-33,-22,-110,-77,79,113,47}, 153) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-85,-58,105,103,22,32,-57,-11}, 215));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-22,-103,-81,76,114,2,26}, 172) + sv + com.pp.gossiphub.Guard.d(new byte[]{6,-88,-60,-124,-77,71,98,22}, 122));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{11,62,-50,-17,-109,-83,123}, 77) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{61,80,3}, 65) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{43,-34,-18,-113,-77,77,91}, 109) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-81,-61,109}, 211) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{42,-24,-46,-77,-111,46,19,20,16,-29,-37}, 121)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{23,21,-18,-38,-72,-98,110,89,105,47,-14,-49,-95,-127}, 81)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{111,42,91,-54,75,73,36,13}, 141));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-50,-51,-82,-119,120,89,105,56,-26,-45,-74,-127,103}, 143)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-120,-106,96,74,99,50,-47,-128,-13,-106,-83,60,90,42,9,-72,-61,-71,-43,119,92,60,5,-7,-63,-69,-120,34}, 199));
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

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-59,-55,-85,-112,103}, 134), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-44,-14,-118,-76,92,99,20,52,48,-54,-4,-116}, 135));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{96,53,43,17,-80,-6,-78,-120,124,24,36,2,-6,-60,-93,-105,117}, 33)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-19,-66,-98,102,5,3,20,-20,-46,-90,-62,114,84,80,46,13,-7,-33}, 172)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{13,30,-2,-58,-27,-77,103,85,100,16,-10,-50,-80,-81,-101,121}, 76) : com.pp.gossiphub.Guard.d(new byte[]{-36,-11,-5,-69,108,76,56,86,-59,-40,-78,-117,49,67,59,1,-3,-36,-82,-114}, 157)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{12,25,-1,-59,-28,-82,110,84,32,68,-52,-20,-31,2,127,-68,29,8,26,-22,-103,-70,-126,116,87,56,22,-78,-59,-65,-49,125,89,35,27}, 77)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-34,-66,-122,37,99,52,12,-14,-58,-30,-82,78,63,-36,-35,-34,-69,-18,-72,-120,55,84,32,22,-15,-34,-76,-48,123,65,109,31,-1,-59,-71}, 140)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-19,-66,-98,102,5,19,7,-11,-124,-116,-84,33,-62,-65,-4,93,-56,-38,-86,-39,122,66,52,23,-8,-42,-14,-123,127,15,61,25,-29,-37}, 172) : com.pp.gossiphub.Guard.d(new byte[]{119,28,84,-36,-4,-15,18,-113,-116,109,56,-22,-38,-23,-118,114,68,39,8,-26,-126,-75,-113,-33,109,73,51,11}, 54)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-86,-117,105,22,107,57,-24,-50,-94}, 145);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{96,34,20,-11,-53,-12,-51,88,94,56,11,-25}, 51);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{71,67,55,20,-12,-107,-18,-85,109,88,62}, 20);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{69,112,0,44,-63,-31,-107,-86,74,81}, 22) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{95,-74}, 127) + ms + com.pp.gossiphub.Guard.d(new byte[]{-36,-93,-58}, 177));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{25,34,-62,-6,-128,-78,66,77}, 88) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-34,-53,-87,-109,54,124,48,10,-14,-106,-102,-70}, 159)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-125,-108,116,112,19,27,21,-23,-33}, 194)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-62,-41,-75,-113,-46,90,79,53,13,-1,-103,-105,-71}, 131)));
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
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{56,-19,-61,-71,-40,64,82,34,81,-33,-31}, 121)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{53,-26,-58,-66,-35,91,79,61}, 116)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-97,-43,91,125}, 183)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{127,20,92,-38,-49,-83,-105,55,102,57,21,-22}, 62)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-97,-95,93,121,27,22,-71,-44,-9,-102,53,88,115}, 207));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{126,2,60,-34,-6,-75}, 46) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{11,14,-8,-42,-67,-99,117,17,60,6,-8,-56,-20,-116,107,68,45,71,-30,-60,-80,-126,44,15,110}, 88));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{104,29,51,-55,-6,-126,-86,76,101}, 41));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{87,32,29,-2,-59,-69,-126,104,90,37,9,-9}, 48).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{106,88,53,30,-15,-57,-70,-104,100}, 24).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-125,110,83,92,44,8,-11,-56,-65,-117}, 164).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{36,20,-4,-44,-73,-115,108,73,81,59,15}, 71).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-88,-98,120,95,53,30}, 216).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-57,-75,-108,125,95,52,0,-7,-61}, 150).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-79,-124,114,70,42,14,-20,-5}, 198).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{119,65,51,11,-23,-50,-89,-128}, 20).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-67,-119,101,77,60,1,-23,-64,-73,-117,112,86}, 205).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
        else if (com.pp.gossiphub.Guard.d(new byte[]{55,23,-12,-64,-68,-117,108,72,34,28,-20,-38}, 83).equals(gid) || isDeepSeaDiverMode()) iv.setImageResource(R.drawable.ic_g_ds);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-125,-31}, 178);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32,-33,62}, 146);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{33,14}, 24);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-88,-116}, 154);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{79,66,52,26,-72,-10,-70,-103}, 28)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{62,-41,-5,-110}, 121));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{107,72,-87}, 82);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{116,80,79,-82,-115}, 65);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-86,-117}, 116);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{79,-87}, 125);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{2,9,-31,-51,-19,-83,103,70}, 81)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-75,-110,-13}, 140);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64,63,30}, 147);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{36,0,127,94}, 17);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-29,-59}, 209);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{21,28,-22,-64,-30,-96,108,115}, 70)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-118,-21}, 179);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-86,-119,-24,-57}, 123);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{36,0,100}, 22);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{66,-70}, 112);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-101,-98,104,70,100,34,-18,-51}, 200)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-127,-88}, 143));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{5,98}, 60);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-121,-31,-64,63,30}, 178);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{65,-65,-98,-3}, 112);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-16,-44}, 194);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{1,8,-2,-52,-18,-84,96,71}, 82)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{18,115}, 43);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{113,83,-78,-111,-16}, 68);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48}, 131);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{21,115}, 39);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-123,-116,122,80,114,48,-4,-61}, 214)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-6,-109,-73,94}, 189));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{44,13}, 21);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{103,65,-96,-97,-2}, 82);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-91,-125,-30,-63}, 148);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-119,-17}, 187);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{59,-2,-56,-90,-60,66,78,45}, 104)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-14,-103}, 128));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-98,-1}, 167);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-24,-57,38}, 154);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{0,96,95,-66}, 49);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{7,97}, 53);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-99,-108,98,72,106,40,-28,-53}, 206)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-99,-3,-36}, 174);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33,62,29}, 177);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-13,-42,53}, 199);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-119}, 157);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58,25}, 173);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-51,-67,-111,49,113,35,2}, 149)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-90,80,102,25}, 165));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{29,119,86}, 40);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{123,89,-72,-105,-10,-43}, 74);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{21,15,110,77}, 32);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-23}, 189);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{75,78,56,22,-76,-14,-66,-99}, 24)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{95,120,26,49}, 24));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{24,21,-9,-42,-78,-107,97,93,61,21,-79,-60,-96,-50}, 91) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-96,-125,-30}, 142));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{17,57,-51,-1,-107}, 93).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-74,-106}, 135), com.pp.gossiphub.Guard.d(new byte[]{-99,-5}, 175), com.pp.gossiphub.Guard.d(new byte[]{-96,-124}, 149), com.pp.gossiphub.Guard.d(new byte[]{-93,-122}, 148), com.pp.gossiphub.Guard.d(new byte[]{-6,-46}, 195), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{104,77}, 89), com.pp.gossiphub.Guard.d(new byte[]{81,-76}, 98), com.pp.gossiphub.Guard.d(new byte[]{37,7}, 19), com.pp.gossiphub.Guard.d(new byte[]{-72,-104,-9}, 137), com.pp.gossiphub.Guard.d(new byte[]{91,-69,-99}, 106), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-119,-96}, 135).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{71,-91,-124,-29}, 118), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,63,30}, 209), com.pp.gossiphub.Guard.d(new byte[]{28,120,92,-69,-102}, 46), com.pp.gossiphub.Guard.d(new byte[]{20,116,83,-78,-111,-16}, 37), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96,-97}, 20), com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125,-30,-63,32}, 86) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,3}, 20), com.pp.gossiphub.Guard.d(new byte[]{35,5}, 17), com.pp.gossiphub.Guard.d(new byte[]{26,126}, 47), com.pp.gossiphub.Guard.d(new byte[]{68,-91}, 125), com.pp.gossiphub.Guard.d(new byte[]{-9,-47,51}, 197), com.pp.gossiphub.Guard.d(new byte[]{-83,-118,-21}, 148) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-10,-42,53,20}, 199), com.pp.gossiphub.Guard.d(new byte[]{11,109,76,-85}, 62), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,-49,46,13}, 193), com.pp.gossiphub.Guard.d(new byte[]{-31,-33,62,29,124,91}, 208), com.pp.gossiphub.Guard.d(new byte[]{-106,-14,-47,48,47,14}, 163), com.pp.gossiphub.Guard.d(new byte[]{-91,-126,-29,-64,33,14}, 156) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-99,-91,81,108}, 154).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{9,103,70}, 56), com.pp.gossiphub.Guard.d(new byte[]{-122,-26,-62}, 180), com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-24}, 154), com.pp.gossiphub.Guard.d(new byte[]{74,-85,-120}, 115), com.pp.gossiphub.Guard.d(new byte[]{-114,-22,-55,40}, 187), com.pp.gossiphub.Guard.d(new byte[]{106,75,-88,-119}, 83) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{107,73,-88}, 90), com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{121,87,-74,-107}, 72), com.pp.gossiphub.Guard.d(new byte[]{31,121,88,-73}, 42), com.pp.gossiphub.Guard.d(new byte[]{-71,-97,-7,-40,55}, 139), com.pp.gossiphub.Guard.d(new byte[]{113,94,-65,-100,-3}, 72) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{21,15,110,77}, 32), com.pp.gossiphub.Guard.d(new byte[]{-68,-104,-4,-37,58}, 142), com.pp.gossiphub.Guard.d(new byte[]{41,7,102,69,-92,-125}, 24), com.pp.gossiphub.Guard.d(new byte[]{81,-77,-110,-15,-48,-49}, 100), com.pp.gossiphub.Guard.d(new byte[]{68,-92,-125,-30,-63,32,31}, 117), com.pp.gossiphub.Guard.d(new byte[]{-75,-110,-13,-48,49,30,127}, 140) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-20,-122,-94,84,98,29}, 169).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{92,-72}, 105), com.pp.gossiphub.Guard.d(new byte[]{-23,-57,38}, 216), com.pp.gossiphub.Guard.d(new byte[]{-79,-105,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{-98,-6,-39}, 171), com.pp.gossiphub.Guard.d(new byte[]{25,6,103}, 32), com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-35,58}, 166) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{8,108,75}, 61), com.pp.gossiphub.Guard.d(new byte[]{91,-71,-104,-9}, 106), com.pp.gossiphub.Guard.d(new byte[]{-82,-118,-23,-56}, 155), com.pp.gossiphub.Guard.d(new byte[]{64,-92,-128,-1,-34}, 114), com.pp.gossiphub.Guard.d(new byte[]{84,-76,-109,-14,-47,48}, 101) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{123,20,54,-35}, 60).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-1,-35,60,27}, 206), com.pp.gossiphub.Guard.d(new byte[]{118,82,-79,-112}, 67), com.pp.gossiphub.Guard.d(new byte[]{26,114,86,-75,-108}, 40), com.pp.gossiphub.Guard.d(new byte[]{94,-66,-99,-4,-37,58}, 111), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,51,18,113,80}, 197), com.pp.gossiphub.Guard.d(new byte[]{93,-70,-101,-8,-39,-58}, 100) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{112,85}, 65), com.pp.gossiphub.Guard.d(new byte[]{78,-86}, 123), com.pp.gossiphub.Guard.d(new byte[]{-114,-17}, 183), com.pp.gossiphub.Guard.d(new byte[]{30,126,90}, 44), com.pp.gossiphub.Guard.d(new byte[]{-7,-26,-57}, 192) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,4}, 18), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{10,98,70}, 56), com.pp.gossiphub.Guard.d(new byte[]{-8,-36,59}, 205), com.pp.gossiphub.Guard.d(new byte[]{13,107,74,-87}, 60), com.pp.gossiphub.Guard.d(new byte[]{-31,-50,47,12}, 216) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-112,-16,-17,-50}, 161), com.pp.gossiphub.Guard.d(new byte[]{119,81,-80,-81}, 66), com.pp.gossiphub.Guard.d(new byte[]{26,114,86,-75,-108}, 40), com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64,63,30}, 147), com.pp.gossiphub.Guard.d(new byte[]{72,-84,-117,-22,-55,40}, 125), com.pp.gossiphub.Guard.d(new byte[]{-71,-90,-121,-28,-59,34}, 128) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{3,43,-63,-15,-123,-72}, 70).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-82,-114}, 159), com.pp.gossiphub.Guard.d(new byte[]{-97,-7}, 173), com.pp.gossiphub.Guard.d(new byte[]{111,73}, 90), com.pp.gossiphub.Guard.d(new byte[]{99,64}, 90), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-125}, 117), com.pp.gossiphub.Guard.d(new byte[]{-79,-98,-1}, 136) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{46,14,109}, 31), com.pp.gossiphub.Guard.d(new byte[]{74,-82,-115}, 127), com.pp.gossiphub.Guard.d(new byte[]{-12,-44,51,18}, 197), com.pp.gossiphub.Guard.d(new byte[]{36,0,127,94}, 17), com.pp.gossiphub.Guard.d(new byte[]{-70,-110,-10,-43,52}, 136), com.pp.gossiphub.Guard.d(new byte[]{-96,-128,-1,-34,61,28}, 145) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,126,93,-68}, 47), com.pp.gossiphub.Guard.d(new byte[]{113,83,-78,-111}, 68), com.pp.gossiphub.Guard.d(new byte[]{120,92,-72,-105,-10}, 74), com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96,-97,-2}, 51), com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-40,55,22,117}, 170), com.pp.gossiphub.Guard.d(new byte[]{21,114,83,-80,-111,-2}, 44) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{81,125,23,35,-41,-10}, 20).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,70}, 87), com.pp.gossiphub.Guard.d(new byte[]{-1,-39}, 205), com.pp.gossiphub.Guard.d(new byte[]{-95,-125}, 148), com.pp.gossiphub.Guard.d(new byte[]{94,-65}, 103), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,36}, 214), com.pp.gossiphub.Guard.d(new byte[]{117,82,-77}, 76) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{82,-78,-111}, 99), com.pp.gossiphub.Guard.d(new byte[]{-90,-126,-31}, 147), com.pp.gossiphub.Guard.d(new byte[]{123,89,-72,-105}, 74), com.pp.gossiphub.Guard.d(new byte[]{-81,-119,-24,-57}, 154), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-52,43,10}, 190), com.pp.gossiphub.Guard.d(new byte[]{-76,-108,-13,-46,49,16}, 133) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-22,-125,-89,78}, 173).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{19,113,80,79}, 34), com.pp.gossiphub.Guard.d(new byte[]{-110,-10,-43,52}, 167), com.pp.gossiphub.Guard.d(new byte[]{78,-82,-118,-23,-56}, 124), com.pp.gossiphub.Guard.d(new byte[]{92,-68,-101,-6,-39,56}, 109), com.pp.gossiphub.Guard.d(new byte[]{87,-79,-112,-113,-18,-51}, 98), com.pp.gossiphub.Guard.d(new byte[]{75,-88,-119,-10,-41,52}, 114) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-24,-126,-82,88,110,17}, 173).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-31,-33}, 208), com.pp.gossiphub.Guard.d(new byte[]{24,124}, 42), com.pp.gossiphub.Guard.d(new byte[]{19,117}, 38), com.pp.gossiphub.Guard.d(new byte[]{92,-67}, 101), com.pp.gossiphub.Guard.d(new byte[]{2,122,94}, 48), com.pp.gossiphub.Guard.d(new byte[]{71,-92,-123}, 126) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-80,-112,-113}, 129), com.pp.gossiphub.Guard.d(new byte[]{74,-82,-115}, 127), com.pp.gossiphub.Guard.d(new byte[]{41,7,102,69}, 24), com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86}, 61), com.pp.gossiphub.Guard.d(new byte[]{99,69,-65,-98,-3}, 81), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-62,33,0,127}, 180) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-37,-30,-108,-77,65}, 136).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,90,-71}, 75), com.pp.gossiphub.Guard.d(new byte[]{10,106,73,-88}, 59), com.pp.gossiphub.Guard.d(new byte[]{68,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{42,10,105,72,-89}, 27), com.pp.gossiphub.Guard.d(new byte[]{-76,-112,-113,-18,-51}, 129), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-102,-7,-40,55}, 108) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{44,-59,-27,-116}, 107).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{43,9,104,71}, 26), com.pp.gossiphub.Guard.d(new byte[]{-106,-14,-47,48}, 163), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,-49,46,13}, 193), com.pp.gossiphub.Guard.d(new byte[]{-88,-120,-25,-58,37,4}, 153), com.pp.gossiphub.Guard.d(new byte[]{36,0,127,94,-67,-100}, 17), com.pp.gossiphub.Guard.d(new byte[]{19,113,80,79,-82,-115,-20}, 34) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-73,-110,-15}, 131), com.pp.gossiphub.Guard.d(new byte[]{22,118,85,-76}, 39), com.pp.gossiphub.Guard.d(new byte[]{-103,-9,-42,53,20}, 168), com.pp.gossiphub.Guard.d(new byte[]{-111,-113,-18,-51,44,11}, 160), com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60,27,122,89}, 206), com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118,-23,-56,39}, 93) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-34,61}, 207), com.pp.gossiphub.Guard.d(new byte[]{-90,-124,-29}, 149), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{-72,-103,-122}, 129), com.pp.gossiphub.Guard.d(new byte[]{85,79,-82,-115}, 96), com.pp.gossiphub.Guard.d(new byte[]{82,-78,-111,-16,-17}, 99) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-95}, 174).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{103,15,63,-51,-21}, 43).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{4,51,-57,-30,-106}, 87).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{95,120,26,49}, 24).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-30,-106,-66}, 118).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{76,123,15,42,-34}, 31).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-17,-121,-73,69,83}, 163).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-105,-91,-77,62,21,17,58,-62,-103}, 131) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{57,-27,-58,-90,-117,108,6,9,18,-83}, 108)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-24,-113,-85,87}, 136));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,102,80,104,36,-23,-52,-86,-112}, 173)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-61,-24,-127,-84,92,116,102,74,-92,-30,-113,-84,79}, 109));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-32,-80,-81,-110,100,28,9,21,-6,-45,-78,-126,102}, 161)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{0,45,-56,-18,-20,-2,-46,60,120,27,42,-48}, 67));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{11,25,-8,-53,-65,-59,71,76,43,15,-13}, 74)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{26,48,-40,-18,-100,-93}, 95).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{102,106,27,49,-68,-9,-97,-81,93,123}, 32));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,93,79,60,20}, 97)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-27,-122,-69,83,6,106,68,-48,-31,-114,-78,-70}, 139));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{21,3,-30,-35,-87,-49,76,66,35,24,-2}, 84)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{84,125,29,52}, 19).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-107,-75,95,107,120,52,-39,-4,-102,-96}, 189));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{96,48,47,18,-28,-100,-104,-107,112,86,36}, 33)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{20,62,-54,-4,-118,-75}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-86,83,102,16,65,-45,-54,-20,-102,-71}, 198));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{109,59,26,-27,-47,-25,-75,112,86,36,7}, 44)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-20,-100,-76,92,127,5,73,-49,-30,-117,-74}, 175));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{111,61,28,-25,-45,-23,-81,98,75,54}, 46)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-109,-68,94,117}, 212).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-9,-98,-72,70}, 153));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{19,1,-32,-61,-73,-51,79,68,35,7,-5}, 82)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{113,9,17,45,-67,-109,-5,-74,80,110,18,37}, 33));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{11,25,-8,-53,-65,-59,72,74,52,4,-13}, 74)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-17,-16,-115,-87,89,105,9}, 129));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-30,-78,-111,108,102,30,31,19,-12,-55,-83,-99,101,69}, 163)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-47,-12,-110,-88}, 127));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{5,19,-14,-51,-71,-1,-67,114,85,53,9}, 68)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-70,86,96,22,41}, 213).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{76,106,28,49,-46,-12,-104}, 31));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-47,-33,-66,-127,117,11,25,29,-23,-54,-81,-117,101}, 144)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-2,-105,-86}, 156));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{88,72,39,26,-20,-108,-108,-105,124,67}, 25)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27,-32,-16,-34,94,115,18,52,-54}, 68));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{115,33,0,-29,-41,-19,-81,100,67,39,27}, 50)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{21,33,-53,-1,-117,-78}, 80).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{18,56,-48,-26,-108,-85}, 87));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{3,17,-16,-13,-57,-3,-71,117,95,43,31,-18}, 66)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-62,-21,-106}, 104));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-71,-104,107,95,101,35,-26,-49,-78}, 170)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{88,113,17,56}, 31).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{21,58,-35,-3,-127}, 86));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{109,59,26,-27,-47,-25,-91,106,77,45,17}, 44)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-14,-98,-88,94,97}, 157).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-121,-90,40,8,102,32,-54,-26,-112,-90,89}, 140));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-92,-125,126,72,112,46,-29,-64,-93}, 181)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{96,3,40,-41}, 39));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{113,63,30,-31,-43,-21,-83,108,69,52}, 48)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{16,57,-39,-16}, 87).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-117,-86,76,114}, 165));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-40,-56,-89,-102,108,20,16,29,-8,-34,-68}, 153)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{11,35,-55,-7,-115,-80}, 78).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{26,48,-40,-18,-100,-93,57,23,119,52,-38,-5,-128,-90}, 95));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-59,-92,-97,107,17,21,1,-21,-33,-85,-110}, 150)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-96,73,112}, 198));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{113,63,30,-31,-43,-21,-83,108,69,52}, 48)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{27,52,-42,-3}, 92).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-64,-25,-125,-65}, 112));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-113,-99,124,71,51,73,-53,-56,-81,-117,119}, 206)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{28,54,-46,-28,-110,-83}, 89).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{12,58,-40,-25,-6,-112,-35,51,27,31,55,-35,-27,-111,-84}, 67));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,41,8,-5,-49,-11,-69,107,75,54,21,-31}, 58)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{100,7,44,-45}, 35));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-41,-59,-92,-97,107,17,23,10,-29,-34}, 150)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{10,39,-50,-24,-106}, 73));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{84,68,35,30,-24,-112,-116,-127,100,66,56}, 21)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{127,14,56,-33,-19}, 44).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{108,27,47,-54,-2,-6,-33,56,117,25,52,-58,-9,-14,-78,95,102,0,77,-50,-28,-123,-70,92}, 63));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{105,55,22,-23,-35,-29,-79,100,82,73,59}, 40)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-126}, 145).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-98,-73,74,24,127,37,-44,-14,-106,-46,45,13,123,94,-67,-123}, 188));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{94,78,45,16,-30,-102,-98,-99,122,69}, 31)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70,30,117,47,-38,-4,-100,-40,43,11,102,68,-93,-101}, 132));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{97,79,46,17,-27,-101,-97,-105,125,69,49,12}, 32)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-102,-80,66,118,30}, 214).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-127,-108,98,86}, 214) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{24,30,-24,-49,-94}, 75) : com.pp.gossiphub.Guard.d(new byte[]{107,35,19,-31,-49}, 39));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{31,56,-38,-15}, 88).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{114,63,6,-32,-34}, 49) : com.pp.gossiphub.Guard.d(new byte[]{-61,-33,-84,-123,104,88,56}, 145);
            color = com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{-12,-99,-67,84}, 179).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50}, 197); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-115,-89,83,103,102}, 164).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-115,107}, 170); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{46,-28,-59,-70,-100}, 108); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{28,53,-43,-4}, 91).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{98,47,54,16,-18}, 33); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{15,39,-51,-11,-127,-68}, 74).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-107,-112,118,68,39}, 198); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{11,14,-25,-38}, 76); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{18,31,-26,-64,-66}, 81); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{40,-62,-18,-104,-82,81}, 109).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-59,-35,-67,-127,49,31,111,34,-28,-38,-82,-103}, 149); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-63,-51,-82,-109,-117,123,79,47}, 131); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-3,-106,-76,83}, 186).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{60,-15,-44,-78,-120}, 127); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{31,55,-35,-27,-111,-84}, 90).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{51,11,-1,-48,-75,-107,123}, 96); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{48,-13,-40,-89}, 119); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-123,-118,109,77,49}, 198); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-19,-87,-125,119,67,58}, 168); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{113,48,25,-32}, 54); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{116,57,28,-6,-64}, 55); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{11,4,-27,-56,-26,-54,36,102,44,4,-14,-8,-57}, 74); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{93,92,53,4}, 26); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-43,-38,-67,-99,97}, 150); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{106,0,40,-34,-20,-109}, 47).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{102,44,4,-14,-8,-57,-3,-45,59,120,54,23,-28,-62}, 35); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-29,-90,-113,114}, 164); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-45,-4,-98,-75}, 148).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{96,45,8,-18,-20}, 35); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-100,-86,80,111}, 155).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{92,74,40,23,-22,-64,-19,-61,43,111,39,13,-11,-63,-68}, 19); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{42,-23,-58,-71}, 109); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{36,-51,-19,-124}, 99).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-123,-118,109,77,49}, 198); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{48,-57,-13,-106,-102}, 99).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{41,-4,-54,-95,-109,53,119,60,27,-1}, 122); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{94,125,26}, 25).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{100,39,12,-13}, 35); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{50,-8,-48,-90,-108,107}, 119); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{30,19,-14,-44,-86}, 93); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{10,41,-58}, 77).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-96,-97}, 143); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191), com.pp.gossiphub.Guard.d(new byte[]{127,52,19,-9,-53}, 60) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{110,13,42}, 41), com.pp.gossiphub.Guard.d(new byte[]{38,-4,-47,-70,-107,123,93}, 116) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{106,0,50,-58,-18}, 38), com.pp.gossiphub.Guard.d(new byte[]{-57,-57,-77,-106,117}, 148) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-6,-109,-73,94}, 189), com.pp.gossiphub.Guard.d(new byte[]{52,-7,-36,-70,-128}, 119) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{43,-61,-23,-103,-83,80}, 110), com.pp.gossiphub.Guard.d(new byte[]{-28,-76,-123,-109}, 162) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,60,-43}, 90), com.pp.gossiphub.Guard.d(new byte[]{98,80,49,14,-24}, 32) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{0,46,-36,-20,-124}, 76), com.pp.gossiphub.Guard.d(new byte[]{38,-20,-34,-94,-118}, 106) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169), com.pp.gossiphub.Guard.d(new byte[]{44,-31,-60,-94,-104}, 111) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{108,6,34,-44,-30,-99}, 41), com.pp.gossiphub.Guard.d(new byte[]{63,-2,-40,-82,-115}, 108) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-109,-74,95}, 212), com.pp.gossiphub.Guard.d(new byte[]{90,89,54,9}, 29) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,-50,-4,-116,-92}, 108), com.pp.gossiphub.Guard.d(new byte[]{101,45,17,-29,-55}, 41) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141), com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-73,-109,111}, 160) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,20,60,-54,-16,-113}, 59), com.pp.gossiphub.Guard.d(new byte[]{34,-8,-34,-68,-50,34,12,7,3,-1,-51,-76}, 114) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-5,-98,-73}, 188), com.pp.gossiphub.Guard.d(new byte[]{-13,-65,-128,125,89,41,25,-7}, 177) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{50,-40,-22,-98,-74}, 126), com.pp.gossiphub.Guard.d(new byte[]{43,-29,-41,-78,-111}, 120) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42), com.pp.gossiphub.Guard.d(new byte[]{24,21,-16,-42,-92}, 91) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-52,-26,-126,-76,66,125}, 137), com.pp.gossiphub.Guard.d(new byte[]{101,33,21,-2,-37,-65,-111}, 54) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-104}, 151), com.pp.gossiphub.Guard.d(new byte[]{-8,-69,-112,111}, 191) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,58,-56,-8,-112}, 96), com.pp.gossiphub.Guard.d(new byte[]{74,76,54,17,-16}, 25) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52), com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63}, 208) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{37,49,-37,-17,-101,-94}, 96), com.pp.gossiphub.Guard.d(new byte[]{92,86,50,4,-14,-51}, 25) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,-49,-28}, 107), com.pp.gossiphub.Guard.d(new byte[]{55,-22,-61,-66}, 112) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{108,122,8,56,-48}, 32), com.pp.gossiphub.Guard.d(new byte[]{-42,-63,-55,-69}, 129) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57), com.pp.gossiphub.Guard.d(new byte[]{54,-5,-38,-68,-126}, 117) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-63,-21,-97,-85,82}, 112), com.pp.gossiphub.Guard.d(new byte[]{31,16,-15,-44,-6,-42,56,114,56,16,-26,-44,-85}, 94) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,120,17}, 30), com.pp.gossiphub.Guard.d(new byte[]{94,93,58,5}, 25) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,16,34,-42,-2}, 54), com.pp.gossiphub.Guard.d(new byte[]{36,-30,-44,-77,-106}, 119) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{86,127,3,42}, 17), com.pp.gossiphub.Guard.d(new byte[]{11,8,-17,-53,-73}, 72) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77), com.pp.gossiphub.Guard.d(new byte[]{-105,-97,117,93,41,20,-84,-124,-22,-85,103,72,53,17}, 210) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-111,-80,89}, 214), com.pp.gossiphub.Guard.d(new byte[]{29,28,-11,-60}, 90) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-18,-124,-74,-70,82}, 162), com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-122,97,64}, 169) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187), com.pp.gossiphub.Guard.d(new byte[]{89,86,49,25,-27}, 26) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77), com.pp.gossiphub.Guard.d(new byte[]{58,-20,-54,-75,-108,126,15,97,77,-55,-59,-81,-101,111,94}, 117) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-89,76}, 195), com.pp.gossiphub.Guard.d(new byte[]{120,59,16,-17}, 63) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{57,-47,-27,-105,-67}, 117), com.pp.gossiphub.Guard.d(new byte[]{40,-18,-40,-65,-110}, 123) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-35,-9,-125,-73,86}, 116), com.pp.gossiphub.Guard.d(new byte[]{33,-19,-57,-77,-121,-122}, 100) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-115,-83,68}, 163), com.pp.gossiphub.Guard.d(new byte[]{9,6,-31,-55,-75}, 74) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-121,-74,64,103,21}, 212), com.pp.gossiphub.Guard.d(new byte[]{-97,-114,120,95,45,71,-59,-54,-83,-115}, 204) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,124,21}, 26), com.pp.gossiphub.Guard.d(new byte[]{-127,-128,105,80}, 198) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{118,28,46,-46,-6}, 58), com.pp.gossiphub.Guard.d(new byte[]{-33,-41,-89,-107,99}, 147) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,35,-57,-18}, 77), com.pp.gossiphub.Guard.d(new byte[]{-3,-78,-107,117,73}, 190) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93), com.pp.gossiphub.Guard.d(new byte[]{116,62,10,-4,-54,-75}, 49) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-18,-115,-86}, 169), com.pp.gossiphub.Guard.d(new byte[]{126,61,26,-27}, 57) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-99,-75,89,107,1}, 209), com.pp.gossiphub.Guard.d(new byte[]{81,89,45,31,-11}, 29) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-28,-52,-38,-67,-119,121,95}, 98));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-82,124,71,62,50,-32,-62,-87}, 179), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{82,52,58,31,-15,-56,-77,-91,113,81,51,19,-54,-42,-90,-112,115,92,42}, 33), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{118,52,24,-1,-33,-73,-39,55,-42,-13,-5,115,20,86,-48,-17,-120,-1,-116,44,33,41,78,-112,-58,-30,-17,99,4,113,-64,31,-72,-95,-68,-35,36,89,127,104,-10,-109,-61,-109,52,15,48,72,-111,13,-84,-52,32,-124,40,64,-83,5,-92,-59,46,65,102,97,30,-69,-116,123,-102,63,39,55,81,-104,-44,-11,-35,113,22,113,14,-85,-122,107,-118,47,61,39,64,-75,-60,-27,-48,97,7,56,-2,29,-70,-112,-70,-33,39,87,112,69,-12,-108,-43,81,112,9,72,13,-86,-109,-86,-49,36,71,97,98}, 62)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-92,-125,77,93,56,31,-47,-63,-91,-120}, 212), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-94,-122,108,73,81,1,9,-7,-41,-65,-98,106,86,59}, 195), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{92,50,8}, 62))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{48,3,-30,-59,-89,-55,61,30,36,65,-29,-56,-29}, 88))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{54,9,-24,-53,-87,-61,55,24,34,91,-7,-42,-3}, 94).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-13,-112,-99,113,76,37,0,-29,-59,-81,-112,61,19}, 179);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-51,-80,-105,114,82,122,112,81,-23,-110,-74,-97,54}, 165) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{31,-29,-33,-85,-99,97,72,40}, 109), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-11,-55,-79,-123,119,75,46,14,38}, 135), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-120,100,66,30}, 171), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-50,-65,-102,118,92,1}, 189), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{2,-32,-38,-84,-104,98,69,39,49}, 112), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{80,33,0,-20,-6,-26}, 35), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{13,-2,-35,-73,-97,64}, 126), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{118,50,-31,-38,-74,-108}, 86)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{77,68,50,24,-70,-8,-76,-101}, 30),
                com.pp.gossiphub.Guard.d(new byte[]{27,24,-8,-37,-79,-112,102,66,112,27,-31,-115}, 88) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-105,-70,-100,98,86,114,35,-47,-30,-18,-53,44,76,43,4,-19,-121,-75,-124,114,70,49,65,-31,-22,-54,-78,-111,122,78,48,27,-10,-38,-71,-115,51,-48,-47,-28,-81,-44,-88,-98,100,10,36,9,-23,-45,-92,-120,35,81,34,1,17,-66,-45,-71,-98,126,92,60,89}, 183));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-18,-93,-126,100,90,104,65,-90,-9,-85,-128,105,68,52,44}, 173),
                    com.pp.gossiphub.Guard.d(new byte[]{23,15,-26,-49,-29,-95,110,73,81,45,93,-13,-55,-6,-85,119,84,61,16,-32,-64,-14,-105,98,64,35,77,-8,-61,-81,-55,108,85,41,21,-32,-52,-75,-113,44,63,91,51,8,-2,-56,-7,-103,121,79,117,2,-14,-34,-92,-107,47,79,35,8,-85,-34,-88,-104,39,103,53,20,-17,-37,-31,-113,-115,62,113,51,24,-15,-103,-114,-106,122,64,49,93}, 71));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{18,20,30,-7,-40,-4,-71,99,73,57,4,-27,-107,-4,-66,115,73,112,35,-8,-125,-20,-39,63,25,97}, 65),
                    com.pp.gossiphub.Guard.d(new byte[]{-5,-94,-118,96,71,55,66,-46,-44,-34,-71,-104,60,93,40,22,-11,-105,-94,-99,113,19,54,3,-1,-33,-86,-126,123,69,102,73,-19,-55,-78,-128,118,3,54,0,-14,-8,-37,-87,-36,104,78,56,31,-14,-106,-3,-59,62,0,100,64,-90,-114,-84,-126,111,10,61,9,-9,-122,-112,-118,111,77,34,11,95,-46,-53,-14}, 168));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-14,-89,-123,127,2,8,4,-2,-50,-22,-49,40,116,54,0,-31,-57}, 179),
                    com.pp.gossiphub.Guard.d(new byte[]{-98,-120,120,7,7,16,-16,-52,-17,-89,105,109,91,125,8,-12,-102,-86,-116,118,68,33,84,-31,-45,-95,-103,107,14,44,25,-1,-59,-23,-114,110,84,32,74,-93,-10,-96,-112,-33,77,77,57,30,-2,-103,-84,-104,54,70,35,26,-26,-46,-72,-49,93,76,42,14,-86,-127,-1,-43,54,72,55,74,-94,-114,-32,-103,-97,110,72,123,82,-83,-118,-25,-101,102,29,115,93,-79,-28,-70,-100,111,67,107,66,-72,-112,-9,-117,118,13,109}, 202));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{101,42,13,-19,-47,-19,-64,-71,107,88,48,91,-68,-103,-102,-104,121,70,32}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{-117,-113,105,74,55,6,-94,-30,-81,-74,-112,110,16,123,60,-20,-35,-69,-42,122,70,115,48,-2,-33,-68,-102,45,74,57,5,-28,-120,-77,-114,96,4,39,16,-18,-48,-37,-79,-118,114,27,59,23,-4,-105,-94,-108,100,19,19,1,-32,-61,-73,-51,99,89,106,37,-25,-60,-83,-59,82,66,46,20,-27,-65,-40,-78,-114,59,83,55,30,-2,-40,-68,-128,118,18,57,31,-29,-54,-29}, 200));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{87,95,47,29,-5,-106,-105,-115,99,83,34,3,-81,-122,-128,-115,115,10,5,30,-87,-122,-12,-44,51,11}, 27),
                    com.pp.gossiphub.Guard.d(new byte[]{-106,-127,111,71,34,20,95,-46,-40,-86,-98,118,21,120,18,-8,-63,-79,-127,50,69,49,29,-23,-56,-72,-53,102,76,62,2,-22,-123,-20,-46,47,16,112,111,87,-67,-35,-75,-98,57,76,54,6,-75,-31,-67,-98,126,83,36,78,-63,-38,-27,-54,64,70,49,7,-23,-51,-89,-62,109,69,73,59,17,-17,-101,-72,-100,97,88,56,17,-76,-126,-30,-63,48,78,60,8,-84,-55,-90,-122,107,76,35,1,-86}, 197));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,86,67,57,25,-21,-115,-22,-53,72,70,39,20,-14,-123,-123,-113,110}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{52,-13,-6,-98,-97,-109,116,73,45,88,-42,-38,-71,-44,124,92,113,60,-22,-40,-88,-128,43,71,38,12,-30,-122,-79,-117,35,80,36,6,22,-14,-47,-4,-102,118,85,120,4,-30,-44,-96,-128,50,80,36,79,-31,-61,-81,-114,38,9,39,21,-90,-47,-85,-124,101,77,37,127,63,-24,-56,-76,-41,93,74,62,0,-16,-108,-8,-46,66,64,42,11,-23,-126}, 97));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-85,-113,115,51,30,14,9,-23,-35,-68,-40,49,22,18,17,-2,-63}, 132),
                    com.pp.gossiphub.Guard.d(new byte[]{-122,-100,119,88,114,23,-30,-64,-93,-51,120,67,47,73,-20,-43,-87,-107,96,76,53,15,-84,-65,-37,-77,-120,126,72,121,25,-7,-49,-11,-107,126,93,36,30,-5,-114,-94,-98,43,90,59,13,-12,-61,-79,-56,35,67,47,4,95,-22,-36,-84,-37,91,73,40,27,-17,-107,-69,-127,50,125,63,12,-27,-115,-102,-118,102,92,45,73}, 214));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-35,-43,-71,-117,97,12,9,19,-7,-55,-76,-107,37,12,14,3,-7,-128,-13,-88,-45,60,9,106,73,-79}, 145),
                    com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-111,121,88,46,89,-44,-46,-96,-112,120,31,114,20,-2,-37,-85,-97,44,71,47,31,-19,-53,-26,-51,53,14,112,81,-80,-74,-98,-68,-110,127,26,45,25,-25,-106,-128,-102,127,93,50,27,-81,-30,-69,-62,43,127,39,27,-14,-42,-75,-117,113,86,36,4,95,-10,-44,-69,-109,58,85,61,1,-13,-39,-89,-45,115,67,53,79,-20,-63,-93,-120,97,76,44,71,-11,-60,-94,-122,110,88,110}, 191));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-51,-34,-66,-122,37,115,39,21,-92,-123,-30,-78,112,122,91,57}, 140),
                    com.pp.gossiphub.Guard.d(new byte[]{7,19,-31,-112,-114,-101,121,67,102,62,-24,-40,-25,-110,106,4,34,23,-11,-49,-46,-65,-119,121,27,46,24,-24,-60,-10,-108,122,87,114,2,-25,-58,-70,-114,100,11,25,8,-18,-62,-26,-54,36,101,35,18,-12,-65,-111,-3,-88,110,72,59,23,-73,-59,-91,-111,118,86,113,17,-31,-41,-71,-123,102,79,103}, 83));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{87,92,59,31,-29,-125,-18,-67,101,69,57,73,-82,-121,-124,-118,107,80,54,4,-14,-20}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{-127,-103,108,69,109,47,-28,-61,-89,-101,43,6,21,13,-19,-47,-31,-49,-33,82,84,42,30,-23,-103,-73,-123,54,119,59,28,-31,-59,-75,-99,125,13,42,25,-27,-60,-24,-125,116,74,52,7,-19,-42,-82,-1,-40,61,72,58,10,-71,-7,-89,-122,121,77,115,29,-29,-112,-125,-127,110,71,107,60,-24,-60,-78,-125,43}, 209));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-52,-54,-68,-101,126,26,27,1,-25,-41,-90,-121,51,26,28,17,-9,-114,-127,-102,37,10,123,93,-73,-113}, 159),
                    com.pp.gossiphub.Guard.d(new byte[]{17,4,-20,-6,-35,-87,-36,72,78,56,31,-14,-102,-11,-111,125,70,52,2,-81,-38,-84,-98,108,79,61,72,-12,-46,-92,-125,102,2,105,81,82,-84,-120,-20,-46,58,88,54,19,-74,-63,-75,-125,50,100,62,3,-31,-50,-89,-53,70,95,102}, 66));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-125,-108,116,112,19,9,29,-21,-102,-1,-40,68,70,48,17,-9}, 194),
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-40,-88,-41,87,64,32,28,-65,-27,-79,-97,46,89,35,75,-21,-36,-68,-120,107,68,48,6,-94,-43,-95,-81,-115,61,93,53,30,-71,-53,-96,-97,97,87,59,82,-62,-47,-87,-117,45,3,107,44,-24,-37,-77,-58,42,4,23,23,-13,-62,-48,-2,-114,108,94,63,29,-72,-42,-72,-116,96,90,63,20,-66}, 154));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{111,36,3,-25,-37,-21,-58,86,80,34,15,-24,-50,-34,-2,-37,60,124,63,20,-21}, 44),
                    com.pp.gossiphub.Guard.d(new byte[]{-4,-94,-119,98,8,4,9,-20,-54,-80,-50,33,115,75,63,16,-11,-43,-69,-39,119,69,118,50,-15,-34,-95,-47,118,93,33,0,-84,-49,-72,-122,120,67,41,18,-22,-125,-28,-63,116,126,78,125,61,-21,-54,-75,-127,55,89,39,84,-33,-35,-78,-101,47,120,44,0,-2,-49,-25}, 172));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{72,78,56,31,-14,-106,-105,-115,99,83,34,3,-81,-122,-128,-115,115,10,5,30,-87,-122,-9,-47,51,11}, 27),
                    com.pp.gossiphub.Guard.d(new byte[]{-51,-40,-80,-98,121,77,120,36,-30,-44,-77,-106,62,17,53,1,-6,-56,-66,-53,126,72,58,0,-29,-47,-28,-112,118,64,39,58,94,-75,-115,-10,-56,44,8,126,86,-12,-38,-73,-46,101,81,63,78,-40,-62,-89,-123,106,67,103,42,-13,-118}, 158));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{101,54,22,-18,-115,-21,-65,-115,60,29,122,42,-24,-46,-77,-111}, 36),
                    com.pp.gossiphub.Guard.d(new byte[]{53,-31,-17,-98,-100,-119,111,85,116,44,-10,-58,-11,-128,124,18,48,5,-5,-63,-96,-115,127,79,105,28,-26,-42,-74,-60,98,76,37,64,12,-23,-44,-88,-104,114,25,11,22,-16,-48,-12,-36,50,119,49,28,-6,-115,-29,-53,94,92,58,5,-23,-123,-73,-109,103,68,36,127,31,-13,-59,-81,-109,116,93,121}, 97));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-114,-125,98,68,58,68,-89,-29,-85,-127,113,69,56,64,89,-66,-6,-71,-106,105}, 205),
                    com.pp.gossiphub.Guard.d(new byte[]{-8,-82,-123,110,4,0,13,-24,-50,-52,-14,-35,89,85,63,11,-1,-50,-10,-102,102,19,21,20,-3,-36,-18,-117,126,68,39,73,-20,-43,-87,-107,96,76,53,15,-96,-71,-98,-87,-99,107,26,24,8,-25,-38,-84,-44,124,64,113,60,-32,-51,-90,-52,93,75,37,29,-30,-120}, 168));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{46,-7,-63,-77,-43,86,74,34,16,-29,-36,-18,-59,65,74,50,73,-60,-47,-24,-59,54,22,114,72}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{126,41,7,-17,-54,-68,-57,81,68,50,6,-82,-127,-91,-79,-118,120,78,123,14,-8,-54,-80,-109,97,20,36,19,-25,-43,-17,-58,60,1,121,95,-71,-127,-25,-121,107,64,99,22,-32,-48,-97,-117,-109,112,84,57,18,-72,-5,-96,-37}, 45));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{103,48,16,-20,-113,-107,-127,-113,62,27,124,40,-22,-36,-67,-109}, 38),
                    com.pp.gossiphub.Guard.d(new byte[]{-7,-83,-101,42,104,61,19,-23,-120,-112,-126,114,1,52,48,94,-4,-55,-81,-107,116,89,35,19,-75,-64,-78,-126,98,16,46,0,-23,-116,-72,-99,96,92,36,14,-91,-9,-94,-124,100,0,16,126,59,-3,-56,-82,-39,55,23,2,0,-26,-47,-67,-47,99,95,43,8,-24,-117,-85,-121,113,83,47,8,-31,-115}, 173));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{28,17,-12,-46,-88,-42,57,121,58,27,-6,-108,-11,-46,86,85,34,29}, 95),
                    com.pp.gossiphub.Guard.d(new byte[]{40,-2,-43,-66,-44,80,93,56,30,-4,-126,-19,-83,102,71,38,72,-88,-122,-128,-118,102,80,38,25,95,-15,-49,-4,-68,127,84,43,87,-16,-57,-69,-98,50,85,34,0,-2,-55,-93,-100,100,9,110,71,-14,-60,-76,-61,67,81,48,51,7,-67,-45,-87,-38,85,87,52,29,-75,-30,-78,-98,100,85,97}, 120));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-123,-127,117,84,55,81,-46,-42,-66,-116,127,88,106,65,-59,-58,-66,-59,72,85,108,65,-78,-86,-114,-12}, 214),
                    com.pp.gossiphub.Guard.d(new byte[]{-33,-50,-90,-116,107,83,102,54,-16,-62,-91,-124,44,63,91,51,8,-2,-56,-7,-116,118,68,50,17,-25,-110,-94,-124,110,73,40,76,-93,-101,-28,-38,50,22,108,68,-30,-52,-91,-64,-117,127,77,124,46,-12,-43,-73,-108,125,21,24,5,-68}, 140));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{88,77,35,25,-72,-32,-78,-126,49,22,111,61,-3,-55,-82,-114}, 25),
                    com.pp.gossiphub.Guard.d(new byte[]{36,-18,-34,-19,-83,126,94,38,69,-45,-57,-75,-60,119,77,97,1,10,-22,-46,-79,-102,110,92,120,3,-9,-59,-89,-45,115,95,52,79,-3,-38,-91,-97,105,65,104,52,-25,-61,-95,-61,45,1,6,62,13,-23,-100,-12,-38,77,77,37,20,-6,-108,-96,-126,116,85,43,78,-20,-62,-78,-98,96,69,34,72}, 112));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{58,-9,-34,-72,-122,56,19,23,31,-11,-35,-87,-108,44,13,106,46,-19,-54,-75}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{20,10,-31,-54,-32,-100,-111,116,82,40,86,-71,-3,-71,-109,103,83,42,82,-66,-112,-115,-127,98,95,63,74,-26,-38,-25,-95,96,73,48,66,-25,-46,-48,-77,-35,120,73,53,9,-4,-40,-95,-101,52,21,114,5,-15,-33,-18,-84,124,91,38,16,-88,-56,-76,-59,72,76,33,10,-96,-55,-33,-79,-119,126,20}, 68));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-61,-37,-81,-118,105,11,8,16,-8,-58,-75,-106,36,11,15,0,-8,-65,-14,-85,-46,59,8,108,72,-66}, 144),
                    com.pp.gossiphub.Guard.d(new byte[]{-39,-52,-92,-126,101,81,100,48,-10,-64,-89,-70,-46,61,89,53,14,-4,-54,-9,-126,116,70,52,23,-27,-112,-68,-102,108,75,46,74,-95,-103,-22,-44,48,20,106,66,-32,-50,-37,-2,-119,125,75,122,44,-10,-37,-71,-106,127,19,30,7,-66}, 138));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,108,52,30,-18,-99,-6,-37,73,73,61,18,-14}, 197),
                    com.pp.gossiphub.Guard.d(new byte[]{96,50,2,-79,-15,-70,-102,98,1,31,11,-7,-120,-77,-119,37,69,54,22,-18,-51,-34,-86,-104,60,79,59,9,-21,-105,-73,-101,112,19,33,6,-7,-37,-83,-123,44,120,43,15,-19,-121,-23,-59,66,66,49,21,-96,-80,-98,-119,-119,105,88,54,88,-28,-58,-80,-111,119,18,48,30,-10,-38,-92,-127,110,4}, 52));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-8,-75,-112,118,68,122,85,-37,-53,-85,-106,117,65,110,75,-84,-20,-81,-124,123}, 187),
                    com.pp.gossiphub.Guard.d(new byte[]{-99,-123,104,65,105,43,-24,-49,-85,-105,47,2,14,24,6,-7,-40,-78,-37,53,25,29,25,-13,-57,-77,-118,50,94,34,79,-55,-56,-95,-104,42,79,58,8,-21,-123,-96,-111,109,81,36,48,9,-13,-100,-3,-38,109,89,39,86,-44,-60,-93,-98,104,16,32,28,-83,-32,-92,-119,98,8,17,7,-23,-47,-90,-52}, 205));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{23,23,-29,-58,-91,-1,-68,100,76,58,9,-22,-104,-1,-69,116,76,115,62,-25,-98,-17,-36,56,28,98}, 68),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-88,-128,110,73,61,72,-44,-46,-92,-125,102,14,97,5,17,-22,-40,-82,-37,110,88,42,16,-13,-63,-12,-128,102,80,55,10,-82,-123,-3,-58,56,28,120,78,-90,-60,-86,-121,34,85,33,47,94,-56,-46,-73,-107,122,83,119,58,-29,-102}, 174));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{57,-30,-62,-70,-39,71,83,33,80,-87,-114,-98,-100,110,79,45}, 120),
                    com.pp.gossiphub.Guard.d(new byte[]{-43,-63,-49,-2,-68,105,79,53,84,-52,-42,-90,-43,96,92,114,16,-27,-37,-95,-128,109,95,47,73,-4,-58,-74,-106,36,66,44,5,-96,-20,-55,-76,-120,120,82,121,43,-10,-48,-80,-44,60,18,23,17,-4,-38,-19,-61,43,126,60,26,-27,-55,-27,-105,115,71,36,4,95,-1,-45,-91,-113,115,84,61,89}, 129));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{102,44,4,-14,-8,-57,-15,-36,88,85,48,22,-28,-106,-13,-44,84,87,60,3}, 35),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-81,-115,119,26,37,12,-6,-48,-95,-47,127,65,110,15,-29,-54,-72,-115,38,7,22,12,-25,-56,-30,-121,114,112,83,125,24,-23,-43,-87,-100,120,65,59,84,-75,-110,-91,-111,127,14,12,28,-5,-58,-80,-56,104,84,101,40,-20,-63,-86,-64,-87,127,81,41,30,-76,-103,-16,-74,120,65,61,94,-48,-48,-66,-49,122,68,60,81,-86,-18,-83,-118,117,5,120,94,-94,-107,-16,-17,-46,61,121,53,31,-21,-33,-82,-42,41,9,115,65,-95,-128,-26,-64}, 187));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{30,9,-7,-36,-84,-56,33,6,7,11,-30,-48,-91,-64,-68,113,84,50,91,-40,-42,-73,-124,98}, 77),
                    com.pp.gossiphub.Guard.d(new byte[]{-121,-106,126,84,51,27,-82,-2,-87,-103,124,76,104,36,-23,-52,-86,-49,34,68,46,43,27,-17,-100,-22,-54,41,8,103,86,-67,-37,-95,-46,112,94,54,78,-18,-39,-72,-98,102,69,103,5,-22,-51,-83,-62,119,65,83,43,24,-75,-101,-4,-39,108,86,38,85,-43,-61,-94,-99,105,15,29,8,-2,-35,-81,-57,40,98,48,0,-10,-38,-30,-126,117,108,74,50,17,-2,-56,-7,-85,114,68,35,17,-77,-62,-80,-119,124,14,34,25,-1,-118,-80,-121,114,84,101,16,-30,-48,-90,-123,-117,62,94,51,18,-12,-54,-8,-47,54,87,59,18,-32,-43,-16,-116,97,68,34,75,-18,-37,-89,-105,117,5,38,12,-19,-46,-76,-1,-118,114,28,112,79,-87,-120,-10}, 212));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-83,-97,117,24,21,15,-27,-43,-96,-127,49,24,2,15,-11,-116,-121,-100,39,8,117,86,-75,-115}, 157),
                    com.pp.gossiphub.Guard.d(new byte[]{99,42,2,-24,-49,-65,-54,69,77,49,3,-23,-124,-86,-116,33,68,77,49,13,-8,-44,-83,-105,52,23,51,27,-32,-42,-96,-47,100,78,60,10,-23,-33,-22,-123,109,81,35,9,-92,-117,-13,-52,50,47,14,116,92,-6,-44,-67,-40,99,87,37,84,-58,-36,-67,-97,108,69,109,32,-3,-124}, 48));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{50,-37,-111,-111,-102,122,66,108,59,-26,-56,-79,-57,32,5,23,19,-25,-60,-92}, 115),
                    com.pp.gossiphub.Guard.d(new byte[]{54,-32,-48,-97,-97,-76,60,122,47,13,-9,-105,-122,-103,117,74,114,89,-28,-38,-68,-125,127,11,13,27,-19,-62,-88,-59,115,75,39,15,-96,-34,-9,-3,-77,85,19,121,12,-8,-106,-74,-122,114,84,37,80,-87,-114,-66,-119,121,92,44,72,-24,-44,-95,-127,113,81,97,1,10,-22,-46,-79,-102,110,80,59,22,-6,-39,-83,-35,50,98,32,10,-21,-55,-20,-120,115,74,36,2,-11,-123,-105,-126,100,68,96,119,73,-81,-116,-74,-119,48,24,120,86,-45,-43,-96,-122,49,24,123,92,-67,-63,-72,-61,41,7,103,50,-16,-42,-95,-115,33,8,14,102,77,-15,-56,-13,-41}, 98));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{60,-17,-37,-87,-53,72,72,43,12,-13,-43,-28,-59,34,115,37,44,10,-14,-50,-66}, 111),
                com.pp.gossiphub.Guard.d(new byte[]{-13,-74,-127,35,96,32,3,20,-21,-51,-4,-88,123,79,61,87,-7,-37,-12,-121,122,84,112,14,-2,-35,-21,-104,42,78,41,10,-29,-123,-76,-126,101,68,96,61,27,-5,-45,-87,-97,57,90,62,17,-75,-47,-73,-101,101,67,111,29,-30,-116,-78,-123,124,8,36,7,-21,-124,-79,-121,114,84,80,44,24,-68,-46,-76,-39,41,23,34,20,-28,-109,-77,-97,105,91,39,0,-23,-123}, 166));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{9,40,-63}, 78).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-99,-75,89,107,1}, 209).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{20,35,-41,-14,-122}, 71).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{34,-63,-18}, 101).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{125,21,57,-53,-31}, 49).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{100,2,48,-64,-24}, 40).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-63,-94,-97,127,10,8,4,-21}, 143)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-104,-100,113,90,112,32,-64}, 212)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{0,4,-23,-62,-24,-79,103,73,49,6}, 76)));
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
            com.pp.gossiphub.Guard.d(new byte[]{10,55,26,-15,-43,-91,-78,-47,127,85,53,85,-22,-51}, 37), com.pp.gossiphub.Guard.d(new byte[]{-22,-105,122,81,53,5,18,-79,-59,-66,-110,116,22,43,2}, 197), com.pp.gossiphub.Guard.d(new byte[]{9,54,6,-22,-52,-18,-109,-118}, 38), com.pp.gossiphub.Guard.d(new byte[]{30,35,26,-95,-49,-91,-123,37,90,61}, 49),
            com.pp.gossiphub.Guard.d(new byte[]{119,1,-13,-37,-80,-100,96,30,50,6,-32,-126,-65,-98}, 88), com.pp.gossiphub.Guard.d(new byte[]{86,-4,-42,-94,-108,59,82,54,19,-65,-60,-67,-104,35,73,35,7,-89,-44,-77}, 121), com.pp.gossiphub.Guard.d(new byte[]{-26,-116,102,82,36,75,-30,-58,-93,-49,-98,110,18,62,18,-12,-106,-85,-126}, 201)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{39,6}, 84);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{75,46,4,-28,-118,-28,-38,55,22,101,90,-93,-115,-79,-110,-112,125,18}, 46) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{100,5,-26,-59,-104,-107,102,75,49,7,-34,-63,-37,-76,-35,46,5,117,29,-3,-63,-7,-101,97,95,62,74,-80,-54,-83,-123,99,11,123,92,-72,-121,-8,-59,43,83,48,14,-29,-80,-102,-7,-45,116,85,52,39,-28,-43,-70,-122,118,109,48,20,-27,-114,-1,-46,36,78,44,30,-88,-56,-80,-120,111,40}, 75);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-37,-5,-105,-90,71,99,19,37,-40,-110}, 152) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-76,-100,-95,-120,99,91,43,0,-93,-55,-93,-121,39,70,54,21,-37,-45,-80,-114,99,122,77,46,92,-76,-55,-96,-117,99,83,56,91,-15,-37,-65,-48}, 148) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-101,-71,74,6,114}, 206)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{49,-60,-12,-8,-97,-80,89,71}, 98) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{37,-41,-10,-128,-93,-73,20}, 100));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{49,-37,-6,-116,-81,67}, 112).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{75,105,26,86,-94}, 30)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{-54,-22,-101,-47,35}, 159));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{-44,-12,-7,-13,-59}, 129)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{72,127,13,63,-42,-5,-112,-120}, 27) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-105,-95,64,114,17,57,-102}, 214));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{57,-61,-30,-108,-73,91}, 120).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-104,-72,77,7,113}, 205)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-45,-39,-66,-98,57,106,56,25,-31,-108,-68,-128,49,102,38,28,-7,-39,-86,-122,41,101,38,21,-15,-63,-79,-62,41,114,80,49,9,-68,-12,-108,-48,54}, 157))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-126,-89,88,100,69}, 211));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{73,95,58,23,-7,-40,-80,-105,103,91,63,23,-95,-128,-29}, 27)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{10,9}, 86), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{101,57,-4,-47,-66}, 95)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{57,-52,-27,-97}, 110), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{7,14,-25,-39,-91,-123,109,9,46,8,-12,-123}, 80) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{67,-10,-50,-32,-71,-105,115,85,40,18,-71,-44,-72,-105,113,93,61,21,-65,-98,-31}, 99));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{94,106,9,61,-40,-14}, 31));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-102,-94,71,97,29}, 200), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{106,39,9,-24,-64,-89,-105,103,69,96,-67,-2,63,-100,-102,-113,109,87,122,37,-20,-38,-80,-101,127,87,111,2,-28,-38,-82,-54,109,73,51,7,-85,-118,-19}, 41));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-1,-101}, 190).equals(tag) && parts.length >= 6) {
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
                if (com.pp.gossiphub.Guard.d(new byte[]{2,40,-38,-18,-122}, 78).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-19,-111,-93,73,4,107,47,-64,-8,-97}, 137) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-6,-52,-94,-123,-101,62,29,-66,-5,56,-103,-8,-76,121,92,58,0,-88,-111}, 100) + cn + com.pp.gossiphub.Guard.d(new byte[]{-117,-22,-107,40,7,10,19,-86}, 171) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-78,-105,113,77,115,-112,17,18,-17,-67,104,64,46,9,-3,-120,-124,-119,108,74,48,66,-82,-128,-19,-79,-98,119,94,46,10,-72,-104,-10,-90,96,82,53,20,-80,-119,-18,-84,124,91,38,16}, 184));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{115,70,48,30,-7,-33,-6,-47,91,88,63,27,-25,-109}, 32) + cn + com.pp.gossiphub.Guard.d(new byte[]{107,-120,9,10,-25,-86,115,10}, 75) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-25,-45,-65,-98,126,25,120,-107,22,23,-12,-45,81,94,57,1,-3,-105,-20}, 127) + cn + com.pp.gossiphub.Guard.d(new byte[]{119,86,-23,-108,-13,-76,100,85,35,84,-83}, 87) + en + com.pp.gossiphub.Guard.d(new byte[]{-74,-107,-88,-45,50,125,38,65}, 150) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-47,-78,-106,104,16,-83,-18,47,-116,-104,-113,101,77,36,18,-91,-25,-84,-117,111,83,31,113,93,-38,-50,-65,-107,56,24,118,55,-5,-36,-95,-123,48,0,110,33,-23,-35,-81,-123,40,1,102,36,-12,-45,-82,-104}, 149));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{120,45,3,-7,-104,-121,-118,124,82,53,11,-82,-18,-92,-118,101,90,104,36,-12,-48,-83,-112,103,83}, 57)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-1,-53,-89,-122,102,1,96,-67,-2,63,-100,-5,-71,118,81,57,5,-81,-108}, 103) + cn + com.pp.gossiphub.Guard.d(new byte[]{60,27,38,89,-72,-14,-72,-112,102,84,43,75,-80}, 28) + en + com.pp.gossiphub.Guard.d(new byte[]{90,-71,-60,-9,-42,89,66,125}, 122) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{30,14,-21,-51,-79,-57,-28,-91,-26,67,-47,-60,-84,-70,-99,105,28,24,21,-16,-42,-92,-42,58,20,0,7,-29,-41,-86,-50,34,12,12,15,-28,-37,-25,-55,37,104,38,20,-28,-52,-97,-8,-35,93,75,42,21,-31}, 76));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{57,-30,-62,-70,-39,64,75,63,19,-22,-54,-19}, 120) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,44,12,-89,-122,39,100,-95,2,97,37,17,-92}, 205) + en + com.pp.gossiphub.Guard.d(new byte[]{89,-28,-105,-107,-101,46}, 121) + cn + com.pp.gossiphub.Guard.d(new byte[]{89,-28,-105,-111,-104,46}, 121) + gm + com.pp.gossiphub.Guard.d(new byte[]{-105,-86,-43,88,69,124}, 183) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-121,96,68,70,126,-97,28,25,-6,-86,125,67,118,54,-5,-38,-68,-126,48,0,110,42,-23,-58,-71,-55,39,7,3,11,-31,-47,-91,-104,32,48,30,17,25,-19,-33,-75,-40,49,22,20,4,-29,-34,-88}, 195));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-40,-45,-89,-117,98,66,101,76,-58,-52,-31}, 139) + en + com.pp.gossiphub.Guard.d(new byte[]{-18,15,-116,-119,106,42,-26,-121}, 206) + cn + com.pp.gossiphub.Guard.d(new byte[]{105,-118,7,4,-27,-93,110,2}, 73) + gm + com.pp.gossiphub.Guard.d(new byte[]{105,-118,7,4,-27,-88,117,12}, 73) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-60,-15}, 136).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{125,53,25,-21,-63,-20,-119,115,89,41,20,-11,-64,-96,-61,118,78,96,19,8,-77}, 49) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-86,-122,-24}, 138) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-61,-96,-124,105,66,45,3,-90,71,68,65,34,98,47,50,14,-15,-39,-81,-97,57,9,119,23,-10,-64,-70,-99,127,16,32,28,-83,-34,-82,-123,121,77,41,70,-30,-59,-82,-121,33,84,80,126,15,-7,-35,-88,-100,107,95}, 142));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-1,-73,-121,117,67,110,24,-30,-57,-91,-118,99,66,34,69,-87,-99,-30,-83,118,49}, 179) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-83,81,99,9,59,-64,-29,-111}, 201).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-117,-124,124,3,14,23,-82,-65}, 198) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{120,30,-8,-107}, 88) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-11,-116}, 100) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{14,41,3,-18,-39,-89,-49,115,6,32,28,-22,-47,-75,-64,-106,112,29,40,19,-13,-54,-8,-112,119,88,49,83,-70,-4,-79,-105,52,13,0,29,-92}, 46) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-39,-46,-86,-47,124,74,56,8,-32,-117,-93,-102,40,107,48,75}, 148) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{122,90,-43,-50,-7}, 91) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-110,-72,-98,121,79,33,5,-17,-124}, 178)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-42,-31,-111,-76,68,127,112,21}, 133).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{16,7,-13,-42,-38,-2,-66,115,82,52,10,-72,-100}, 67) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{106,40,-21,-45,-81,-109,97}, 74));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{47,13,-6,-40,-82,-120,58,17}, 96)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-128,-24,-54,56,5,111}, 169)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-81,76,77,78,43,104,38,9,-11,-62,-27,-89,108,75,47,19,95,-74}, 143)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{77,-93,-113,-1,-64,-44,43,13,108}, 100));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-128,93,94,95,60,104,63,21,-12,-105,-5,-53,52,24}, 160)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{-99,-120,126,93,47,73,-53,-56,-81,-117,119,3,105}, 206) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{116,85,-78,-13,-65,-114,124,73,108,64,-65,-103,-8,-58}, 84) : com.pp.gossiphub.Guard.d(new byte[]{67,-61,-47,-80,-77,-105,120,88,122}, 99))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{105,11}, 43).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-66,-122,101,8,5,9,-22,-41,-73,-62,64,80,79,50,20,-7,-33,-6,-47,91,88,63,27,-25,-109}, 172) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-118,-75,-56,64,67,40,23,-93}, 170) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-45,-78,-35,125,77,59,16,-12,-42,-76,-103,113,19,32,20,-29,-64,-69,-97,111,78,57,73,-3,-41,-94,-124,112,70,38,65,-31,-22,-54,-78,-111,122,78,48,27,-10,-38,-71,-115}, 160));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{63,-19,-37,-70,-43,86,92,61,2,-28,-113,-113,-99,124,71,35,12,-20,-122}, 121)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-5,-109,-71,73,125,0}, 190);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{57,-40,-15}, 126).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-47,-66,-105,126,78,42,88,-28,-45,-95,-44,103,93,113}, 159) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-120,-104,119,74,44,1,-25,-126,35,96,93,62,113,51,24,-15,-103,-114,-106,122,64,49,83,-7,-44,-75,-97,125,13,30,4,-23,-62,-83,-109,117,5,34,22,-18,-51}, 201));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{101,57,22,-1,-42,-90,-126,48,77,33,2,-1,-33,-81,-115,40,83,41,69}, 55) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-127,100,66,56,74,-6,-51,-77,-58,113,75,99}, 207) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{121,39,6,-7,-35,-74,-106,49,-46,-49,-52,-83,-17,-92,-122,101,77,36,18,-91,-107,-29,-127,110,73,81,126,82,-68,-55,-65,-106,104,82,56,85,-32,-36,-14,-125,117,73,60,8,-1,-61}, 56));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{95,84,51,23,-21,-105,-5,-53,52}, 28) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-42,-96,-121,-102,62,78,57,15,-70,-51,-73,-41,90,67,122}, 131) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-3,-49,-94,-43,103,71,51,22,-11,-113,-95,-97,44,89,47,26,-4,-58,-76,-111,36,86,50,5,-31,-21,-37,-82,-36,111,85,121,52,-31,-104}, 121) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{76,74,60,27,-2,-102,-86,-99,99,22,120,74,-77,-2,-89,-34}, 31) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{19,54,-33}, 84).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-56,-58,-89,-108,114}, 138) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{90,88,57,6,-32,-42,-96,-126}, 24) : com.pp.gossiphub.Guard.d(new byte[]{101,36,13,12}, 34)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-1,-76,-109,119,75}, 188) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-98,-126,115,89}, 216) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-104,-97,123,79,34}, 203) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{51,-9,-53,-71,-120}, 127) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-107,97,114,87,51,29}, 194) : com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-79,-127,117,72}, 150))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{117,7,-10,-58,-15,-124,96,14}, 85) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-48,-49,-78,-108,121,95,122,-101,24,21,-10,-89,113,92,34,20,-2,-113,-31,-51,104,68,106,88,-88,-54,-87,-109,97,3,54,14,-96,-19,-37,-69,-114,126,73,49,88,-33,-29,-111}, 129));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{6,104,90,-93}, 38) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{4,39,-52}, 67).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{117,52,29,-4,-114,-66,-119,127,10,61,7,-89}, 50) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-78,-115,105,122,90,125,-98,27,24,-7,-85,103,83,59,16,-77,-125,-15,-73,106,67,109,3,-7,-118,-69,-115,104,86,32,10,-93,-15,-87,-113,-113,62,73,51,91,-23,-64,-74,-108,54,125,1,55}, 132));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-127,-128,105,80,98,76,-66,-65}, 198) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{84,-69,-31,-95,-107,97,74,109,93,-85,-34,-90,-56,116,95,43,7,-86}, 116)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-43,-38,-67,-99,97,17,35,10,-6,-115,-72,-124,42}, 150) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-66,-104,117,75,110,-113,12,9,-22,-86,103,75,42,0,-25,-41,-30,-114,114,63,77,45,25,-11,-34,-7,-55,55,117,58,29,-3,-110,-91,-97,47,93,52,2,-24,-118,-127,-67,67}, 117));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{50,-1,-58,-96,-98,44,73,37,6,-5,-45,-93,-127,36,87,45,65}, 113) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-67,-105,99,87,54,78,-2,-55,-65,-54,125,71,103}, 180) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-113,-99,124,71,35,12,-20,-121,36,101,-90,3,17,17,-27,-15,-38,-3,-51,59,95,55,29,-27,-47,-84,-44,122,92,113,23,-18,-61,-88,-52,127,69,105,26,-30,-64,-73,-127,112,74}, 206));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-117,-125,105,89,45,16,-88,-59,-87,-118,119,87,39,5,-96,-21,-47,-3}, 206) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{6,44,-60,-14,-8,-121}, 67);
            if (com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{17,48,-39}, 86).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-32,-105,-93,70,106}, 179).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{62,-28,-55,-94,-115,115,85}, 108) : (com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-33,-44,-77,-105,107}, 156) : com.pp.gossiphub.Guard.d(new byte[]{-15,-75,-127,-104,123}, 162)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{46,-51,-22}, 105).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-102,-104,121,70,32}, 216) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-32,-82,-113,-116,106,88,46,8}, 162) : com.pp.gossiphub.Guard.d(new byte[]{-45,-42,-65,-126}, 148))) : (com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-111,-72}, 159).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{50,-1,-58,-96,-98}, 113) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{54,-6,-53,-95}, 112) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-1,-69,-121,117,92}, 179) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{68,66,52,25,-6,-36,-80}, 23) : com.pp.gossiphub.Guard.d(new byte[]{-110,-107,-115,121,88}, 193))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{30,41,-39,-4,-116}, 77).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{20,3,-9,-46,-90,-62,66,79,86,48}, 71) : (com.pp.gossiphub.Guard.d(new byte[]{60,-33,-12}, 123).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-48,-45,-72,-121}, 151) : (com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{98,47,54,16,-18}, 33) : com.pp.gossiphub.Guard.d(new byte[]{94,84,60,10,-16,-49}, 27)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{78,-63,-61,-88,-127,108,76,103,38,-91}, 110) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{56,-5,-61,-65,-125,113,19,-80,-15,50,-113}, 121) + fName + com.pp.gossiphub.Guard.d(new byte[]{-10,-122,96,82,43,2,-80,-55,-69,-127,96,11,61,1,-31,-53,-93,-59,116,79,35,24,-23,-15,-39}, 214));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{0,115,49,30,-9,-34,-66,-39,88,23}, 32) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-119,-124,-120,101,78,100,17,-25,-51,-91,-66,-115,120,88}, 169));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{50,125,63,12,-27,-115,-125,-83,76}, 18)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{58,-50}, 123).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{125,93,37,80,-3,-37,-93,-126,98,68,46}, 19))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{80,120,27,48,-46,-12,-100}, 31), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{23,81}, 65);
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
