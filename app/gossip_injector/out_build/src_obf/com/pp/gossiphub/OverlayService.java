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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-102,123,78,54,13,-27,-47,-96,-114,114}, 171);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{100,45,18,-13,-10,-50,-3,-76,122,72,59,23,-27}, 35);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,99,72,62,12,-17,-50,-87,-118,99,86,106,4,-19,-46,-77,-74,-114,117,93,41,24,-10,-54}, 146);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{82,120,16,38,-44,-21}, 23);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{47,11,106}, 28);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-23,-57,38,5,100}, 216);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-28,-33,62}, 208);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{121,95}, 75);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-19,-52,43,10}, 190);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{32,2,97}, 19);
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
        return com.pp.gossiphub.Guard.d(new byte[]{14,-12,-39,-78,-99,99,94,60,0}, 124).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-18,-61,-90,-60,123,71,36,13,-32,-48,-19,-118,104,84}, 141).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-76,-101,96,81,35,5,-26,-35,-88,-98}, 151).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-43,-70,-103,61,96,48,9,-56,-49,-96,-123,101,77,103,43,-17,-57,-86,-105,64,80,52,9,12,-5,-49}, 182).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-79,-125,105,95,58,2,-31,-62,-92,-116,122}, 210).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-21,-56,-85,-53,105,90,49,21,-27,-19,-57,-87,-99,124,20,58,10,-18,-58,-95,-101,126,91,63,21,-3}, 136).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-34,-92,-126,97,75,36}, 174).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-14,-33,-94,-64,125,69,37,68,-29,-55,-86}, 145).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{88,41,27,-2,-41,-71,-110,122,67,61}, 60).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,71,94,51,24,-78,-33,-88,-104,127,88,56,17,-5,-60,-68}, 164).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-39,-84,-102,110,66,38,4,-29}, 174).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{58,23,-6,-104,-76,-102,119,28,48,9,-30,-128,-70,-128,120}, 89).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{71,49,3,-5,-39,-34,-73,-112}, 36).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-89,-66,-109,120,18,56,8,-8,-62,-82,-40,116,93,62}, 68).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-61,-73,-97,119,90,39,3,-22,-39,-91,-102,124}, 179).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{114,95,34,64,-3,-55,-91,-115,124,65,41,72,-29,-42,-84,-111,117,14,89,63,17,-16,-107,-66,-98}, 17).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{119,87,52,0,-4,-53,-84,-120,98,92,44,26}, 19).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-51,-83,-126,118,11,55,6,-29,-113,-92,-74,-120,120,78,117,30,-2}, 45).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{84,61,2,-29,-58,-66,-123,109,89,40,6,-6}, 51).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-11,-44,-100,-114,105,80,96,50,20,-1}, 133), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{120,95,48,25,-60,-45,-67}, 31)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-51,-38,-127,-108,120}, 98))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{97,83,39,29,-11,-37,-76,-108,80,73,44,1,-18}, 23), com.pp.gossiphub.Guard.d(new byte[]{124,85,42,11,-2,-58,-67,-107,97,80,62,2}, 27));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{-44,-67,-126,99,70,62,5,-19,-39,-88,-122,122}, 179);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{112,87,56,17,-52,-58,-72,-124,99,75}, 23)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-15,-44,-71,-106,77,69,57,27,-30,-56}, 150))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-54,-66,-120,112,94,62,19,-15,-21,-76,-109,124,85,16,26,-28,-40,-89,-113}, 188), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-57,-37,-80,-103,116,68,111,38,-28,-40}, 149)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-115,-123,109,68,57,73,-53,-43,-77,-116,119,70,48}, 206)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-23,-69,-111,119,82,42,68,-50,-53,-81,-123,-115,62,105,37,24,-11,-42,-74}, 170)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-9,-81,-117,36,105,35,12}, 167)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{5,18,30,-7,-46,-78,-37,94,86,47,25}, 65)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-98,-119,113,67,45,11,-17,-58,-5,-84,-98,109,73,124,40,-18,-40,-74,-109}, 201)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-120,-104,104,82,62,70,-60,-51,-82}, 203)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-65,-105,127,66,63,27,-76,-11,-96,-98,99,91,110,43,-19,-57,-90}, 187)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{98,32,1,-13,-126,-110,-123,-98,62,121,53,13,-1,-53}, 38)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{6,15,12,-19,-44,-84,-37,82,88,42,21,-7,-57}, 65) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{1,-28,-55,-90,-67,113,75,88}, 102)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,101,66,25,21,-17,-60}, 202))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{29,-17,-37,-95,-127,111,64,32,60,-27,-64,-83,-70,-95,109,87,60}, 107), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,90,40,5,-18,-63,-73,-52,105,73,75}, 172)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,30,10,-13,-18,-87,-118,111,75,35,77,-63,-55,-95,-80,-115,94,78,46,19,-22,-35,-91}, 208)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-10,-61,-86,-116,114,68,44,0,-14,-43,-1,-109,125,87,61,24,-28,-57,-96,-122,98,84}, 31)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-65,-121,99,2,33,11,-28}, 83)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{15,-28,-57,-25,-113,102,75,32,74,-25,-48,-96,-121,-112,112,89,51,12,-12}, 108)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-104,118,83,120,20,-19,-34,-4,-122,124,92}, 125)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-47,-80,-46,124,91,52,29,-71,-43,-89,-107,105,75,127,17,-26,-61}, 159)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{-12,-39,-72,-38,99,87,63,23,-6,-57,-93,-62,109,88,38,27,-13,-120,-93,-123,111,78,111,4,24}, 151)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-7,-39,-66,-118,55,75,50,23,-69,-48,-70,-124,116,66,97,10,-22}, 33)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-118,40,72,33,17,-27,-60,-89,-66,-109,120,79,117,29,-10,-53,-92,-97,101,92,50,0,-13,-33,-67}, 169) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{116,93,34,3,-26,-34,-91,-115,121,72,38,26}, 19) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-91,-112,118,74,54,24,-96,-34,-46,-72,-114,111}, 136), com.pp.gossiphub.Guard.d(new byte[]{62,-18,-51,-4,-110,116,77,61,16,-28,-36,-96,-118,50,71,53,29,-25,-53,-91,-120,107,93,33,8,-24,-123,-94,-126,107,77,37,59,80}, 127));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{59,26,-42,-60,-81,-106,90,72,42,1}, 75), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{126,93,62,35,-2,-41,-72,-111,123}, 31), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{45,-8,-49,-88,-109,118,86,119,36,-16,-59,-90,-101,99,85,43}, 126), com.pp.gossiphub.Guard.d(new byte[]{-7,-92,-126,103,86,33,67,-18,-50,-89,-1,-105,115,28,47,21,-71,-24,-121,-42,89,124,3,82,-9,-39,-67,-99,121,2}, 169));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{-40,-16,-128,-84,87,99,2}, 150).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-115,-120,105,70,61,9,-14,-123,-21,-61,67,66,35,58,13,-18,-100,-103,-106,118,91,60,19,-15}, 204),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-18,-86,-124,103,77,35,70,-22,-42,-29,-111,100,83,76,55,18,-14,-101,-88,-100,110,88,61,16,-16,-109,-80,-120,48,110,42,0,-27,-59,-28}, 172) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{116,83,60,21,-48,-57,-87}, 19), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{69,40,21}, 46), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{127,65,40,30,-28,-48,-89,-84,115,69}, 26), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{81,33,1,-13,-59,-71,-128,96,114,40,10,-13,-38}, 53), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{57,20,-30,-36,-94,-106}, 88), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{64,59,56,-29,-35,-76,-118,112,68,36}, 41), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{-59,-26,-113,-85,80}, 136).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{3,10,-4,-37,-87,-103,42,100,41,14,-24,-47,-95,-115,99,79,35,58}, 80), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{0,4,-9,-45,-91,-107,47,124,40,29,-2,-61,-69,-115,99,6,109}, 85) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{32,-96,-14,-33,-77,-104,122,78,54,10,-18,-106,-76,-124,99,18,36,0,-21,-49,-71,-119,43,67,58,72,-11,-61,-76,-111,106,80,36,4,81,-66,-19,-80,-98,123,74,61,87,-7,-59,-79,-99,50,97,0,79,-62,-27,-100,-53,126,70,104,18,-10,-63,-91,-105,103,15}, 97));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-125,-121,110,73,37,25,-20,-120,-126,-98,117,77,49,7,-27,-128,-112,-2,-81,121,77,53,18,-3,-45}, 207),
                                    com.pp.gossiphub.Guard.d(new byte[]{27,26,-5,-46,-91,-122,52,85,61,3,-80}, 90) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-82,-38,-83,-104,42,91,45,17,-23,-50,-95,-121,34,78,50,127,27,-27,-52,-78,-120,124,92,121}, 142));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{105,82}, 83) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-42,-16,-116,-78}, 133).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{74,45,6,-17,-10,-95,-125}, 45))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-33,-74,-101,112,107,58,22}, 184))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-104,-81,93,111,6,43,-64,-40}, 203) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{29,119,1,32,-46,-15,-103}, 23));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{32,14,-38,-51,-83,-120}, 71), com.pp.gossiphub.Guard.d(new byte[]{-64,-1,-18,-95,68,123,106,58,-19,-43,-80,-116,103,70}, 144), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{65,45,59,-22,-52,-85}, 38))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{38,-59,-108,-97,-70,65}, 118))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{73,106,39,100,-59,86,70,35,5,-7}, 105))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{35,-62,-111,-100,-89,94}, 115))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-90,53,120,27,34,-79}, 215) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{30,12,-30,-50,-90,-55,90,66,53,17,-21,-47,-89,-123,33}, 78)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{105,8,87,-38,-3,-124}, 57));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-13,-26,-112,-66,50,21,116}, 160), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-117,-65,94,116}, 161)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-91,-124,108,75,51,15,-21,-61,-29,-106,110,0}, 141) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{108,79,-82}, 66));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{81,93,55,3,-9,-42}, 20)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{35,-53,-31,-111,-91,88}, 102));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-20}, 158), com.pp.gossiphub.Guard.d(new byte[]{-10,-46,49}, 195), com.pp.gossiphub.Guard.d(new byte[]{125,90,-69}, 68), com.pp.gossiphub.Guard.d(new byte[]{-31,-57,33,0}, 211), com.pp.gossiphub.Guard.d(new byte[]{96,68,-93,-126}, 85), com.pp.gossiphub.Guard.d(new byte[]{-11,-45,50,17,112}, 196) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-70,-123,113,7,3,11,-31,-47,-91,-104}, 140)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{8,38,-44,-28,-116}, 68).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-1,-73,-121,117,67,110,0,-7,-40,-66,-55,106,66,102,4,-16,-125,-82,-124,97,108,74,125,77,-70}, 179)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-45,-37,-96,-106,96,17,49,79,-8,-52,-96,-126,110,9,4,2,-16,-64,-88,-61,42,16,96,114,94}, 150) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{105,34,26,-95,-20,-55,-16,-35}, 36) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{57,81,57,86}, 25) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-40,-29}, 143) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{13,40,4,-17,-38,-90,-64,114,5,33,27,-21,-46,-76,-1,28,-99,-98,123,40,-8,-42,-80,-109,47,20,31,4,-65,-112,-2,-50,32,12}, 45) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{104,8,-24,-55,-67,-61,101,78,37,44,94,-24,-52,-5,-114,118,24,27,0,-69}, 72) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-48,-25,-107,-65,-77,91,107,25,55,-26}, 131) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-96,71,117}, 180).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-113,-121,124,66,52,69,-75,-125,-17,-63,57,38,7,100,69,-94,-125}, 202)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{-60,-50,-53,-69,-113,60,104,63,11,-18,-46,-10,-74,123,90,60,81,-26,-50,-94,-104,105,11,98,88,-88,-118,-26,-36,61,26,123,88,-71,-90,-105}, 129));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{27,23,-8,-59,-95,-99,125,85,113,35,-22,-36,-69,-119,43,12,105,42,-24,-57,-73,-128,35,97,46,9,17,-19,-109,-14,-43}, 89));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-22,-99,-91,64,112,11,49,-35,-2,-125,-69,114}, 185) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-126}, 145).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{119,31,53,-35,-23,-108}, 50).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{8,43,-64}, 79).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{36,-50,-38,-20,-102,-91}, 97).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-73,-102,116,27,44,24,-12,-62,-77,-43,60}, 191) + qv + com.pp.gossiphub.Guard.d(new byte[]{-73,-99,-67,-117,106,85,49,18,-14,-107,54,115,-80,17,4,6,-2,-105,-20,-41,55,9,124,87,-74,-123,-83,-112,34,82,33,57,27,-18,-56,-5,-101,119,76,62,91,-9,-43,-67}, 158));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-113,-122}, 157) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-15,-99,-73}, 141) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{36,-62,-16,-128,-88}, 104).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-55,-27,-122,-69,83,121,4,40,-49,-34}, 139) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{119,6,48,-41,-27}, 36).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{2,49,-57,-28,-102,-102,-126}, 68) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{94,113,28,44,-37,-17,-118,-66}, 34));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-8,-113,-71,94,96,28,4}, 190) + sv + com.pp.gossiphub.Guard.d(new byte[]{3,-81,-63,-113,-66,72,111,29}, 127));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{30,37,-45,-16,-114,-74,110}, 88) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{19,-66,-47}, 111) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{104,31,41,-50,-16,-116,-108}, 46) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{62,80,-4}, 66) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{101,37,17,-10,-42,-21,-48,73,79,62,24}, 54)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{5,7,-32,-44,-54,-84,-104,111,27,29,12,-15,-45,-77}, 67)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-52,-7,-88,-27,-89,-122,111}, 43));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-118,-119,106,77,52,21,-91,-12,-94,-105,114,69,91}, 203)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-85,-97,119,24,7,38,-75,-8,-101,-94,49,81,63,30,-83,-40,-92,-54,106,71,41,18,-20,-54,-74,-121,47}, 188));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{22,8,-14,-40,-11,-92,67,18,29,56,-33}, 89), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{45,-31,-61,-72,-113}, 110), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-35,-7,-125,-69,85,104,29,51,-55,-15,-123,-77}, 142));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-108,-112,51,123,53,9,-1,-103,-85,-125,121,69,36,22,-10}, 162)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{113,58,26,-30,-127,-113,-104,96,94,34,70,-10,-48,-84,-110,113,69,91}, 48)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-110,-121,101,95,98,58,-20,-36,-21,-103,125,71,55,22,-32,-64}, 211) : com.pp.gossiphub.Guard.d(new byte[]{2,43,-95,-31,-54,-86,-110,60,107,54,24,-31,-105,-91,-127,123,67,34,20,-12}, 67)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{32,-11,-21,-47,-16,-70,114,72,60,88,-40,-8,-11,22,-109,-112,113,36,-18,-34,-19,-114,126,72,43,4,-30,-122,-79,-117,35,81,53,15,15}, 97)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-46,-57,-91,-97,34,106,63,5,-3,-49,-23,-89,73,6,-89,-28,33,-126,-107,-127,-113,62,95,41,25,-8,-43,-67,-41,98,90,116,0,-26,-34,-96}, 147)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,70,80,32,79,-63,-29,-20,9,-118,-117,104,51,-25,-43,-28,-127,119,67,34,51,27,-67,-56,-76,-38,106,76,56,6}, 119) : com.pp.gossiphub.Guard.d(new byte[]{-57,-20,-28,-84,76,1,-94,-33,-36,-67,-24,-70,-118,57,90,34,20,-9,-40,-74,-46,101,95,111,29,-7,-61,-69}, 134)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{59,-9,-61,-96,-128,57,2,18,1,25,-5}, 104);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-125,-97,107,72,40,81,-86,-3,-67,-107,100,74}, 208);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{124,62,8,-23,-49,-16,-55,78,70,53,17}, 47);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-32,-105,-91,79,124,30,40,-55,-17,-74}, 179) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{59,18}, 27) + ms + com.pp.gossiphub.Guard.d(new byte[]{-58,-71,-64}, 171));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-58,-13,-111,-85,87,99,17,28}, 135) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-71,-97,101,4,14,14,-12,-64,-28,-84,76}, 173)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{91,76,44,24,-69,-13,-67,-127,119}, 26)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-54,-78,-47,95,72,48,14,-14,-106,-102,-70}, 128)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-95,-121,125,28,20,29,-25,-37,-87}, 181)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{5,22,-10,-50,-19,-117,-97,109,28,20,52}, 68)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-106,-125,97,91,126,38,-16,-64}, 215)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{7,44,-92,-20,-116}, 70)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{7,44,-92,-30,-73,-107,111,63,110,49,29,-30}, 70)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-56,-8,-122,-96,68,79,98,13,-96,-45,-2,-111,60}, 152));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-102,-90,88,114,22,25}, 202) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{108,39,19,-1,-46,-76,-98,56,91,63,3,-15,-109,-75,-112,125,74,110,9,-19,-33,-85,-57,38,9}, 63));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{31,40,-56,-12,-123,-65,81,121,18}, 94));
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
        else if (com.pp.gossiphub.Guard.d(new byte[]{28,-30,-49,-96,-113,125,64,46,18}, 110).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-94,-120,103,84,37,23,-15,-54,-79,-124,114}, 171).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{89,43,1,-25,-62,-70,-103,122,92,52,2}, 58).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{23,-17,-53,-82,-126,111}, 103).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-86,-97,109,76,37,7,-20,-56,-79,-117}, 206).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{1,-12,-62,-74,-102,126,92,43}, 118).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{73,59,9,-3,-33,-92,-115,110}, 42).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-82,-124,110,93,46,8,-29,-42,-84,-111,117}, 172).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
        else if (com.pp.gossiphub.Guard.d(new byte[]{4,26,-5,-51,-81,-98,123,93,49,1,-13,-57}, 96).equals(gid) || isDeepSeaDiverMode()) iv.setImageResource(R.drawable.ic_g_ds);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-23,-57}, 216);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-111,-113,-18,-51,44}, 160);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-77,-112}, 138);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{80,-76}, 98);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{36,-17,-37,-73,-45,83,93,60}, 119)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{9,34,-64,-17}, 78));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-81,-116}, 119);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96}, 20);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-12,-43,50}, 205);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{115,85}, 65);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{38,-19,-35,-79,-47,81,67,34}, 117)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-117,-24,-55}, 178);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{86,-74,-107,-12,-45,50}, 103);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{41,11,106,73}, 28);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-126,-6}, 176);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-53,-50,-72,-106,52,114,62,29}, 152)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{24,49,-47,-8}, 95));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-19,-54}, 212);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{64,-92,-125,-30,-63}, 117);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-82,-118}, 124);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{117,83}, 71);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-5,-66,-120,102,4,2,14,-19}, 168)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{108,77}, 85);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{95,-71,-104,-9,-42}, 106);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{37,3,98,65}, 20);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-8,-36}, 202);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{63,-14,-60,-86,-56,70,74,41}, 108)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{19,60,-34,-11}, 84));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{118,87}, 79);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-123,-1,-34,61,28}, 176);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-35,60}, 175);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-66,-98}, 140);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{99,54,0,-18,-116,-118,-122,101}, 48)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{112,25,57,-48}, 55));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-8,-39}, 193);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{36,0,127,94,-67}, 17);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-118,-23,-56}, 155);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{100,64}, 86);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{54,-3,-51,-95,-63,65,115,82}, 101)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{106,3,39,-50}, 45));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-84,-115}, 149);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-79,-109,-14,-47,48}, 132);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{114,82,-79,-112}, 67);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{90,-78}, 104);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-24,-93,-105,123,23,23,25,-8}, 187)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{43,-60,-26,-115}, 108));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{99,95,-66}, 80);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{35,5,100,67,-94}, 22);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-69,-98,-3}, 143);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-126}, 152);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40,7}, 187);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-100,-105,99,79,107,43,-27,-60}, 207)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{95,119,29,37,-47,-20}, 26));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-8,-36,59}, 205);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{4,100,67,-94,-127,-32}, 53);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{0,100,67,-94}, 53);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-23}, 189);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-61,-42,-96,-114,44,106,38,5}, 144)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-115,-92}, 131));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-12,-44,-73,-99,116,66,60,26,-12,-110,-91,-97,47}, 124) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{12,111,78}, 34));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{29,53,-39,-21,-127}, 81).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-79,-81}, 128), com.pp.gossiphub.Guard.d(new byte[]{12,104}, 62), com.pp.gossiphub.Guard.d(new byte[]{116,80}, 65), com.pp.gossiphub.Guard.d(new byte[]{6,101}, 49), com.pp.gossiphub.Guard.d(new byte[]{121,111}, 64), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-85,-116}, 154), com.pp.gossiphub.Guard.d(new byte[]{-21,-62}, 216), com.pp.gossiphub.Guard.d(new byte[]{-86,-114}, 156), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{86,-76,-112}, 103), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-105,-11,-44,51}, 166), com.pp.gossiphub.Guard.d(new byte[]{38,2,97,64}, 19), com.pp.gossiphub.Guard.d(new byte[]{106,66,-90,-123,-28}, 88), com.pp.gossiphub.Guard.d(new byte[]{-13,-47,48,47,14,109}, 194), com.pp.gossiphub.Guard.d(new byte[]{112,84,-77,-110,-15,-48}, 69), com.pp.gossiphub.Guard.d(new byte[]{115,81,-80,-81,-114,-19,-52}, 66) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-1,-35}, 206), com.pp.gossiphub.Guard.d(new byte[]{76,-88}, 126), com.pp.gossiphub.Guard.d(new byte[]{2,102}, 55), com.pp.gossiphub.Guard.d(new byte[]{-82,-113}, 151), com.pp.gossiphub.Guard.d(new byte[]{37,3,101}, 23), com.pp.gossiphub.Guard.d(new byte[]{88,-71,-90}, 97) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{84,125,29,52}, 19).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-66,-98,-3,-36}, 143), com.pp.gossiphub.Guard.d(new byte[]{18,118,85,-76}, 39), com.pp.gossiphub.Guard.d(new byte[]{-25,-63,35,2,97}, 213), com.pp.gossiphub.Guard.d(new byte[]{66,-94,-127,-32,-33,62}, 115), com.pp.gossiphub.Guard.d(new byte[]{24,124,91,-70,-103,-8}, 45), com.pp.gossiphub.Guard.d(new byte[]{94,-65,-100,-3,-38,59}, 103) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70}, 132).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-98,-2,-35}, 175), com.pp.gossiphub.Guard.d(new byte[]{94,-66,-102}, 108), com.pp.gossiphub.Guard.d(new byte[]{46,10,105}, 27), com.pp.gossiphub.Guard.d(new byte[]{-65,-100,-3}, 134), com.pp.gossiphub.Guard.d(new byte[]{125,87,-74,-107}, 72), com.pp.gossiphub.Guard.d(new byte[]{91,-72,-103,-122}, 98) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{101,67,-94}, 84), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-33}, 177), com.pp.gossiphub.Guard.d(new byte[]{-99,-5,-38,57}, 172), com.pp.gossiphub.Guard.d(new byte[]{109,71,-90,-123}, 88), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,48,47,14}, 194), com.pp.gossiphub.Guard.d(new byte[]{-95,-114,-17,-52,45}, 152) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-26,-62,33,0}, 211), com.pp.gossiphub.Guard.d(new byte[]{102,70,-94,-127,-32}, 84), com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96,-97,-2}, 51), com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118,-23,-56}, 93), com.pp.gossiphub.Guard.d(new byte[]{109,75,-86,-119,-24,-57,38}, 92), com.pp.gossiphub.Guard.d(new byte[]{42,11,104,73,-74,-105,-12}, 19) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{47,-57,-19,-107,-95,92}, 106).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-48}, 193), com.pp.gossiphub.Guard.d(new byte[]{86,-74,-107}, 103), com.pp.gossiphub.Guard.d(new byte[]{-11,-45,53}, 199), com.pp.gossiphub.Guard.d(new byte[]{95,-71,-104}, 106), com.pp.gossiphub.Guard.d(new byte[]{66,-93,-128}, 123), com.pp.gossiphub.Guard.d(new byte[]{96,65,-82,-113}, 89) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{70,-90,-123}, 119), com.pp.gossiphub.Guard.d(new byte[]{-83,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{-12,-44,51,18}, 197), com.pp.gossiphub.Guard.d(new byte[]{-31,-61,34,1}, 212), com.pp.gossiphub.Guard.d(new byte[]{-123,-29,-59,36,3}, 183), com.pp.gossiphub.Guard.d(new byte[]{-86,-118,-23,-56,39,6}, 155) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-127,-88}, 143).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{11,105,72,-89}, 58), com.pp.gossiphub.Guard.d(new byte[]{-10,-46,49,16}, 195), com.pp.gossiphub.Guard.d(new byte[]{114,106,78,-83,-116}, 64), com.pp.gossiphub.Guard.d(new byte[]{84,-76,-109,-14,-47,48}, 101), com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-32,-33,62,29}, 146), com.pp.gossiphub.Guard.d(new byte[]{42,11,104,73,-74,-105}, 19) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{90,-65}, 107), com.pp.gossiphub.Guard.d(new byte[]{125,87}, 72), com.pp.gossiphub.Guard.d(new byte[]{-97,-4}, 166), com.pp.gossiphub.Guard.d(new byte[]{-95,-121,-31}, 147), com.pp.gossiphub.Guard.d(new byte[]{-4,-35,58}, 197) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,-76}, 98), com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32}, 146), com.pp.gossiphub.Guard.d(new byte[]{-95,-121,-31}, 147), com.pp.gossiphub.Guard.d(new byte[]{6,98,65}, 51), com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{-16,-47,62,31}, 201) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,0,127,94}, 17), com.pp.gossiphub.Guard.d(new byte[]{-91,-97,-2,-35}, 144), com.pp.gossiphub.Guard.d(new byte[]{4,96,68,-93,-126}, 54), com.pp.gossiphub.Guard.d(new byte[]{22,118,85,-76,-109,-14}, 39), com.pp.gossiphub.Guard.d(new byte[]{117,111,78,-83,-116,-21}, 64), com.pp.gossiphub.Guard.d(new byte[]{12,109,74,-85,-120,-23}, 53) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-119,-91,79,123,15,62}, 204).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,66}, 83), com.pp.gossiphub.Guard.d(new byte[]{67,-91}, 113), com.pp.gossiphub.Guard.d(new byte[]{114,86}, 71), com.pp.gossiphub.Guard.d(new byte[]{66,-93}, 123), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-46}, 164), com.pp.gossiphub.Guard.d(new byte[]{-7,-26,-57}, 192) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{13,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{12,104,71}, 57), com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{-68,-104,-9,-42}, 137), com.pp.gossiphub.Guard.d(new byte[]{98,90,-66,-99,-4}, 80), com.pp.gossiphub.Guard.d(new byte[]{124,92,-69,-102,-7,-40}, 77) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{97,10,40,-57}, 38).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-61,34}, 181), com.pp.gossiphub.Guard.d(new byte[]{107,77,-84,-117}, 94), com.pp.gossiphub.Guard.d(new byte[]{105,79,-87,-120,-25}, 91), com.pp.gossiphub.Guard.d(new byte[]{-8,-40,55,22,117,84}, 201), com.pp.gossiphub.Guard.d(new byte[]{-76,-112,-113,-18,-51,44}, 129), com.pp.gossiphub.Guard.d(new byte[]{-108,-11,-46,51,16,113}, 173) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-17,-121,-83,85,97,28}, 170).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{42,10}, 27), com.pp.gossiphub.Guard.d(new byte[]{41,15}, 27), com.pp.gossiphub.Guard.d(new byte[]{-4,-40}, 201), com.pp.gossiphub.Guard.d(new byte[]{-109,-16}, 170), com.pp.gossiphub.Guard.d(new byte[]{26,114,86}, 40), com.pp.gossiphub.Guard.d(new byte[]{-80,-111,-2}, 137) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,-73,-106}, 104), com.pp.gossiphub.Guard.d(new byte[]{96,68,-93}, 85), com.pp.gossiphub.Guard.d(new byte[]{-84,-116,-21,-54}, 157), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,63,30}, 209), com.pp.gossiphub.Guard.d(new byte[]{110,78,-86,-119,-24}, 92), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-43,52,19,114}, 167) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-43,-2,-100,-85}, 146).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{85,-77,-110,-15}, 100), com.pp.gossiphub.Guard.d(new byte[]{66,-90,-123,-28}, 119), com.pp.gossiphub.Guard.d(new byte[]{-111,-9,-47,48,47}, 163), com.pp.gossiphub.Guard.d(new byte[]{1,127,94,-67,-100,-5}, 48), com.pp.gossiphub.Guard.d(new byte[]{83,-75,-108,-13,-46,49}, 102), com.pp.gossiphub.Guard.d(new byte[]{97,78,-81,-116,-19,-54}, 88) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{59,-45,-7,-119,-67,64}, 126).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-105,-11}, 166), com.pp.gossiphub.Guard.d(new byte[]{71,-95}, 117), com.pp.gossiphub.Guard.d(new byte[]{107,77}, 94), com.pp.gossiphub.Guard.d(new byte[]{117,82}, 76), com.pp.gossiphub.Guard.d(new byte[]{85,-77,-107}, 103), com.pp.gossiphub.Guard.d(new byte[]{-117,-24,-55}, 178) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{112,80,79}, 65), com.pp.gossiphub.Guard.d(new byte[]{-30,-58,37}, 215), com.pp.gossiphub.Guard.d(new byte[]{23,117,84,-77}, 38), com.pp.gossiphub.Guard.d(new byte[]{125,87,-74,-107}, 72), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-53,42,9}, 189), com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120,-25,-58}, 91) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-26,-111,-95,68,116}, 181).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-32}, 146), com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70}, 25), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56,39}, 186), com.pp.gossiphub.Guard.d(new byte[]{-95,-97,-2,-35,60}, 144), com.pp.gossiphub.Guard.d(new byte[]{88,-68,-101,-6,-39}, 109), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-102,-7,-40,55}, 108) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{2,43,-49,-26}, 69).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,90,-71,-104}, 75), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-128,-1}, 114), com.pp.gossiphub.Guard.d(new byte[]{66,-70,-98,-3,-36}, 112), com.pp.gossiphub.Guard.d(new byte[]{29,123,90,-71,-104,-9}, 44), com.pp.gossiphub.Guard.d(new byte[]{6,98,65,-96,-97,-2}, 51), com.pp.gossiphub.Guard.d(new byte[]{42,10,105,72,-89,-122,-27}, 27) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{9,40,-63}, 78).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,-71,-104}, 106), com.pp.gossiphub.Guard.d(new byte[]{79,-83,-116,-21}, 126), com.pp.gossiphub.Guard.d(new byte[]{8,104,71,-90,-123}, 57), com.pp.gossiphub.Guard.d(new byte[]{-32,-64,63,30,125,92}, 209), com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61,28,123,90}, 207), com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-61,34,1,96,95}, 181) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112}, 98), com.pp.gossiphub.Guard.d(new byte[]{77,-83,-116}, 126), com.pp.gossiphub.Guard.d(new byte[]{115,85,-76}, 70), com.pp.gossiphub.Guard.d(new byte[]{114,83,-80}, 75), com.pp.gossiphub.Guard.d(new byte[]{102,66,-95,-128}, 83), com.pp.gossiphub.Guard.d(new byte[]{-89,-123,-28,-61,34}, 150) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{58,-45,-9,-98}, 125).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{4,34,-48,-32,-120}, 72).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{36,-45,-25,-126,-74}, 119).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{97,0,41}, 38).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-124,-94,80,96,8}, 200).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-28,-110,-119,-69}, 130).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-43,-3,-127,-77,89}, 153).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-119,-67,79,101,104,79,-53,-28,-100,-61}, 173) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{65,93,62,30,-13,-60,-18,-95,122,5}, 20)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-126,-91,69,121}, 174));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-54,-38,-71,-124,126,6,6,11,-22,-52,-78}, 139)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-61,-24,-127,-84,92,116,102,74,-92,-30,-113,-84,79}, 109));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-64,-48,-49,-78,-124,60,105,53,26,-13,-46,-94,-122}, 129)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{22,63,-61,-22}, 81).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{98,15,22,48,-50,-100,-12,-38,90,121,4,62}, 33));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-32,-80,-81,-110,100,28,24,21,-16,-42,-92}, 161)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-121,-81,69,77,121,4}, 194).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{48,-64,-15,-97,-46,93,117,25,43,-63}, 118));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-92,-125,126,72,112,41,-5,-56,-96}, 181)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-107,-86,76,23,121,85,-57,-16,-99,-93,85}, 156));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-24,-72,-105,106,92,100,33,-19,-50,-77,-85}, 169)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-97,-72,90,113}, 216).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-102,-68,84,98,111,45,-62,-27,-123,-71}, 180));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{27,9,-24,-37,-81,-43,87,92,59,31,-29}, 90)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{4,46,58,-52,-6,-123}, 65).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-118,-77,70,112,97,51,42,-52,-6,-103}, 166));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{89,71,38,25,-19,-109,-127,-124,98,72,43}, 24)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-79,91,113,20,16,94,-38,-7,-106,-87}, 196));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-110,-126,97,92,54,78,-54,-55,-90,-103}, 211)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{33,-50,-23,-15,-115}, 98));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{30,14,-19,-48,-94,-38,90,87,62,24,-26}, 95)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{113,29,55,-61,-9,-106}, 52).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{4,58,-36,-30,-16,-64,46,97,5,61,-49,-6}, 84));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,70,48,72,-53,-49,-77,-127,112}, 205)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-47,-3,-98,-93,91,107,31,63}, 147));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{111,61,28,-25,-45,-23,-86,104,73,54,16,-26,-48,-78}, 46)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-106,-65,67,106}, 209).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-4,-101,-65,67}, 148));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-7,-89,-122,121,77,115,49,-2,-39,-95,-99}, 184)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-60,-18,-125,-92,66,106}, 113));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-114,-98,125,64,50,74,-38,-36,-90,-117,108,74,34}, 207)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-104,-89}, 151));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-38,-54,-87,-108,110,22,18,17,-2,-63}, 155)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66,57,23,119,53,-38,-3,-99,-95}, 157));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-117,-103,120,75,63,69,-57,-52,-85,-113,115}, 202)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-24,-126,-82,88,110,17}, 173).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-40,-16,-122,-76,75}, 119));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-22,-70,-103,100,94,102,32,-22,-58,-80,-122,121}, 171)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{4,39,-52,-13}, 67));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{82,66,33,28,-10,-114,-118,-119,102,89}, 19)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-61,-20,-114,-91}, 132).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,-94,69,101,25}, 206));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{90,74,41,20,-18,-106,-106,-101,122,92,34}, 27)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-116,-90,66,116,2,61}, 201).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{20,57,-34,-3,-15,-33,47,107,3,41,-39,-19,-112}, 85));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{123,41,8,-5,-49,-11,-75,126,95,62}, 58)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{86,117,2,61}, 17));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{86,70,37,24,-22,-110,-106,-107,98,93}, 23)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-65,86}, 181).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-8,-107,-80,86,100}, 187));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-9,-91,-124,127,75,113,51,-32,-57,-93,-97}, 182)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{46,-60,-20,-102,-96,95}, 107).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-79,65,117,8,80,-96,-114,-113,-93,68,121,29}, 182));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-49,-35,-68,-121,115,9,13,9,-29,-41,-93,-102}, 142)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-103,-74,73}, 189));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-91,-104,106,18,22,21,-30,-35}, 151)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-56,-17,-117,-73}, 104));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{121,39,6,-7,-51,-13,-79,126,89,33,29}, 56)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{48,-38,-10,-128,-74,73}, 117).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{39,-33,-1,-126,-95,77,2,110,64,58,-48,-8,-114,-68,67}, 104));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{115,33,0,-29,-41,-19,-93,115,83,46,13,-23}, 50)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96,95}, 175));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{23,5,-28,-33,-85,-47,87,74,35,30}, 86)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,-90,65,105,21}, 202));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{83,65,32,3,-9,-115,-113,-124,99,71,59}, 18)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{30,41,-39,-4,-116}, 77).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-75,93,120,8,76,-83,-118,-117,-89,70,116,1,68,-64,-19,-120,-82,-33,92,114,19,40,-50}, 209));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{88,72,39,26,-20,-108,-128,-105,99,70,42}, 25)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{23,42,-61,-2,-20,-61,89,104,14,34,-90,-103,-7,-41,50,17,105}, 80));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-10,-64,-8,-80,115,88,39}, 61)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109,115,90,-62,-15,-119,-85,45,16,118,89,-71,-104,-18}, 153));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-71,-104,107,95,101,33,-19,-57,-77,-121,-122}, 170)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{51,-37,-21,-103,-73}, 127).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{53,-32,-42,-38}, 98) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-105,114,81}, 184) : com.pp.gossiphub.Guard.d(new byte[]{2,8,-6,-50,-90}, 78));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{-116,-127,100,66,56}, 207) : com.pp.gossiphub.Guard.d(new byte[]{-21,-73,-108,125,80,32,0}, 185);
            color = com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3}, 18); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-117,-93,73,121,13,48}, 206).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-114,-110,99,73}, 200); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{57,-11,-42,-85,-125}, 123); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{19,0,-25,-61,-65}, 80); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{94,116,28,42,-48,-17}, 27).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{66,69,61,9,-24}, 17); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-102,101}, 185); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{85,126,28,43}, 18).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{90,87,62,24,-26}, 25); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-120,-98,120,70,116,92,-78,-3,-71,-103,107,94}, 216); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{120,54,23,-28,-62,-80,-122,96}, 58); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{105,38,1,-23,-43}, 42); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-11,-127,-85,95,107,18}, 176).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-128,-122,112,93,38,0,-20}, 211); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{35,-26,-49,-78}, 100); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-23,-126,-96,79}, 174).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{80,93,56,30,-4}, 19); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-120,-126,110,88,46,17}, 205); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-55,-56,-95,-104}, 142); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{40,-27,-64,-90,-108}, 107); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{28,54,-46,-28,-110,-83}, 89).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{26,23,-12,-41,-9,-39,53,113,61,23,-29,-41,-74}, 91); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{98,33,14,-15}, 37); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{124,49,20,-14,-56}, 63); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-19,-121,-77,71,70}, 132).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{24,18,-2,-56,-66,-127,55,25,117,54,-4,-35,-94,-124}, 93); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-23,-88,-127,120}, 174); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{97,10,40,-57}, 38).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-61,-16,-41,-77,-113}, 128); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{87,127,21,61,-55,-12}, 18).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{37,-15,-47,-96,-125,107,4,108,66,-60,-50,-38,-84,-102,101}, 106); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{47,-30,-53,-74}, 104); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{86,127,3,42}, 17).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-123,-118,109,77,49}, 198); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-30,-107,-67,88,104}, 177).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-34,-55,-71,-100,108,8,4,9,-20,-54}, 141); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-103}, 150).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{57,-8,-47,-88}, 126); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-117,-125,105,89,45,16}, 206); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{40,-27,-64,-90,-108}, 107); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{61,-36,-11}, 122).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{29,28,-11,-60}, 90); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{80,90,54,0,-10,-55}, 21); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-91,69,108}, 203), com.pp.gossiphub.Guard.d(new byte[]{10,7,-18,-56,-74}, 73) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-81,68}, 203), com.pp.gossiphub.Guard.d(new byte[]{-38,-56,-91,-114,97,87,49}, 136) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-20,-6,-120,-72,80}, 160), com.pp.gossiphub.Guard.d(new byte[]{-105,-105,99,70,37}, 196) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-89,75,98}, 201), com.pp.gossiphub.Guard.d(new byte[]{-35,-46,-75,-107,105}, 158) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-80,70,116,11}, 183), com.pp.gossiphub.Guard.d(new byte[]{-108,-124,117,67}, 210) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{90,121,22}, 29), com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-122,123,83}, 171) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{17,57,-51,-1,-107}, 93), com.pp.gossiphub.Guard.d(new byte[]{121,49,5,-9,-35}, 53) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67), com.pp.gossiphub.Guard.d(new byte[]{-20,-95,-124,98,88}, 175) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-35,-7,-109,-89,83,106}, 152), com.pp.gossiphub.Guard.d(new byte[]{-107,-112,118,68,39}, 198) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-46,-15,-98}, 149), com.pp.gossiphub.Guard.d(new byte[]{85,84,61,28}, 18) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-4,-118,-72,72,96}, 176), com.pp.gossiphub.Guard.d(new byte[]{29,21,-7,-53,-95}, 81) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{10,35,-57,-18}, 77), com.pp.gossiphub.Guard.d(new byte[]{-120,-123,96,70,52}, 203) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{114,24,48,-58,-12,-117}, 55), com.pp.gossiphub.Guard.d(new byte[]{52,-22,-52,-78,-64,-48,62,113,53,13,-1,-54}, 100) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,53,-62}, 81), com.pp.gossiphub.Guard.d(new byte[]{99,47,48,13,-23,-39,-87,-119}, 33) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-53,-29,-109,-95,79}, 135), com.pp.gossiphub.Guard.d(new byte[]{56,-2,-56,-81,-126}, 107) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-100,-66,85}, 180), com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71}, 184) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-41,-1,-107,-67,73,116}, 146), com.pp.gossiphub.Guard.d(new byte[]{-128,-122,112,93,38,0,-20}, 211) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{110,13,42}, 41), com.pp.gossiphub.Guard.d(new byte[]{-24,-85,-128,127}, 175) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{22,60,-50,-14,-102}, 90), com.pp.gossiphub.Guard.d(new byte[]{45,-23,-35,-68,-97}, 126) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-71,80}, 183), com.pp.gossiphub.Guard.d(new byte[]{80,93,56,30,-4}, 19) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150), com.pp.gossiphub.Guard.d(new byte[]{-15,-67,-105,99,87,54}, 180) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122}, 141), com.pp.gossiphub.Guard.d(new byte[]{-63,-64,-87,-112}, 134) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-110,-96,80,120}, 184), com.pp.gossiphub.Guard.d(new byte[]{-24,-65,-117,121}, 191) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{102,15,19,58}, 33), com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115}, 130) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{116,30,42,-36,-22,-107}, 49), com.pp.gossiphub.Guard.d(new byte[]{5,14,-17,-50,-32,-16,-34,88,82,62,8,-2,-63}, 68) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,61,-38}, 89), com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-102,101}, 185) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,58,-56,-8,-112}, 96), com.pp.gossiphub.Guard.d(new byte[]{73,77,57,16,-13}, 26) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118), com.pp.gossiphub.Guard.d(new byte[]{59,-8,-33,-69,-121}, 120) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,1,43,-33,-21,-110}, 48), com.pp.gossiphub.Guard.d(new byte[]{7,15,-27,-19,-39,-92,-36,52,26,27,23,-8,-59,-95}, 66) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-29,-122,-81}, 164), com.pp.gossiphub.Guard.d(new byte[]{-33,-46,-69,-122}, 152) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-120,-90,84,100,12}, 196), com.pp.gossiphub.Guard.d(new byte[]{78,72,58,29,-4}, 29) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-30,-117,-81,70}, 165), com.pp.gossiphub.Guard.d(new byte[]{91,88,63,27,-25}, 24) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{56,-46,-2,-120,-66,65}, 125), com.pp.gossiphub.Guard.d(new byte[]{37,-15,-47,-96,-125,107,4,108,66,-60,-50,-38,-84,-102,101}, 106) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{85,116,29}, 18), com.pp.gossiphub.Guard.d(new byte[]{32,-29,-56,-73}, 103) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,34,-48,-32,-120}, 72), com.pp.gossiphub.Guard.d(new byte[]{-124,-126,116,83,54}, 215) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{90,112,24,46,-36,-29}, 31), com.pp.gossiphub.Guard.d(new byte[]{98,40,0,-10,-60,-69}, 39) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{101,14,44,59}, 34), com.pp.gossiphub.Guard.d(new byte[]{-28,-87,-116,106,80}, 167) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-100,-85,95,122,14}, 207), com.pp.gossiphub.Guard.d(new byte[]{0,23,-29,-58,-86,-50,78,67,34,4}, 83) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175), com.pp.gossiphub.Guard.d(new byte[]{-3,-68,-107,100}, 186) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{94,116,6,42,-62}, 18), com.pp.gossiphub.Guard.d(new byte[]{-113,-121,119,69,83}, 195) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106), com.pp.gossiphub.Guard.d(new byte[]{9,6,-31,-55,-75}, 74) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-118,-96,72,126,12,51}, 207), com.pp.gossiphub.Guard.d(new byte[]{95,87,61,5,-15,-52}, 26) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{81,112,25}, 22), com.pp.gossiphub.Guard.d(new byte[]{-15,-80,-103,96}, 182) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,34,-48,-32,-120}, 72), com.pp.gossiphub.Guard.d(new byte[]{29,21,-7,-53,-95}, 81) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{5,16,-8,-42,-79,-123,117,75}, 86));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{111,78,2,16,-13,-54,-122,-108,126,85}, 31), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{0,-26,-44,-79,-125,122,69,19,3,-29,-51,-83,-72,100,80,38,1,-18,-60}, 115), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-53,-53,-91,-124,-102,112,28,124,-101,60,54,56,81,-111,21,-76,-43,32,81,119,100,-18,-117,-37,-117,45,34,40,65,-74,5,-92,-59,30,65,102,97,30,-70,-93,-69,-36,14,88,113,72,-11,-109,-52,82,113,23,101,-61,-19,-117,-32,74,105,14,107,6,-93,-102,-93,-60,49,-128,95,120,98,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-37,-80,79,104,120,-20,-115,-6,-119,46,21,38,66,-125,3,-94,-57,43,127,24,98,28,-67,-118,-71,-33,16,-106,53,82,-107,-46,-9,-56,111,8,97,12,-84,-83}, 131)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{81,48,0,18,-11,-52,-124,-106,112,91}, 33), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-75,-105,127,88,62,48,-6,-56,-96,-114,109,91,41,10}, 212), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{9,-27,-35}, 107))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-3,-64,-89,-126,98,10,96,65,-7,-126,-90,-113,38}, 149))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{73,52,43,14,-18,-122,-12,-43,109,22,58,19,-70}, 33).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-19,-114,-121,107,74,35,10,-23,-53,-95,-102,55,21}, 173);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{76,55,22,-15,-45,-123,-15,-46,104,21,55,28,-73}, 36) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{18,16,-22,-36,-88,-110,117,87}, 96), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-75,-119,113,69,55,11,-18,-50,-26}, 199), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{100,85,52,24,-10,-22}, 23), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{10,-5,-42,-70,-112,77}, 121), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-67,-127,121,77,63,3,-26,-58,-98}, 207), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{56,9,-24,-60,-94,-66}, 75), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-49,-72,-101,117,93,14}, 188), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{103,33,-16,-51,-89,-121}, 71)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{21,28,-22,-64,-30,-96,108,115}, 70),
                com.pp.gossiphub.Guard.d(new byte[]{-122,-117,109,76,36,3,11,-19,-99,-88,-108,58}, 197) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-123,-88,-118,116,68,96,13,63,-48,-100,-3,-38,126,89,58,19,-75,-57,-78,-124,116,67,111,15,-8,-40,-92,-121,104,92,46,5,-28,-56,-81,-101,33,-62,-65,-54,93,-26,-34,-88,-106,56,90,55,27,-31,-46,-66,-47,99,76,47,3,-84,-59,-81,-116,108,66,34,75}, 165));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{118,59,26,-4,-62,-16,-55,46,127,35,8,-31,-52,-68,-108}, 53),
                    com.pp.gossiphub.Guard.d(new byte[]{-9,-81,-122,111,3,1,14,-23,-15,-51,-3,-109,105,26,11,23,-12,-35,-80,-128,96,18,55,2,-32,-61,-19,-104,99,79,105,12,-11,-55,-75,-128,108,85,47,76,95,-5,-45,-88,-98,104,25,57,25,-17,-107,-94,-110,126,68,53,79,-17,-61,-88,-53,126,72,56,71,-57,-43,-76,-113,123,1,47,45,94,-47,-45,-72,-111,57,110,54,26,-32,-47,-3}, 167));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-114,105,72,108,41,-13,-39,-87,-108,117,5,108,46,-29,-39,-32,-109,-120,51,28,105,79,-87,-111}, 177),
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-39,-73,-97,122,76,119,37,-31,-43,-76,-105,49,86,61,1,-32,-116,-65,-126,108,8,35,20,-22,-44,-89,-115,118,78,19,126,24,-14,-49,-65,-117,56,67,55,7,-13,-42,-90,-47,99,91,47,10,-23,-117,-30,-40,37,21,115,85,-83,-125,-93,-113,100,63,74,60,12,-69,-17,-73,-108,120,85,62,84,-33,-60,-1}, 157));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{4,17,-9,-51,-20,-90,-106,108,88,124,93,-70,-22,-88,-110,115,81}, 69),
                    com.pp.gossiphub.Guard.d(new byte[]{46,-8,-56,-9,-73,96,64,60,95,-41,-39,-67,-117,45,88,36,74,-6,-36,-90,-108,113,4,49,3,-15,-55,-37,-2,-100,105,79,53,89,-2,-34,-92,-112,58,19,6,16,-32,-113,-99,-99,105,78,46,73,-4,-56,-26,-106,115,74,54,2,-24,-65,-19,-68,-102,126,26,113,79,-91,-122,-72,-121,58,18,126,80,-55,-49,-66,-104,43,2,125,90,-73,-53,-74,-51,35,13,97,52,10,-20,-33,-77,-37,50,8,96,71,-5,-58,-3,-35}, 122));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{24,21,-16,-42,-92,-38,53,114,38,23,-3,-112,-23,-50,79,67,36,25,-3}, 91),
                    com.pp.gossiphub.Guard.d(new byte[]{-14,-72,-128,97,94,41,75,-55,-58,-95,-119,117,9,100,37,-9,-60,-84,-1,-111,111,28,25,21,-10,-53,-93,-42,115,70,60,31,-79,-60,-89,-117,45,72,57,5,-7,-52,-88,-111,107,4,34,12,-27,-128,-53,-65,-115,60,122,42,9,-12,-50,-10,-102,102,19,30,30,-13,-60,-18,-69,109,71,63,12,-88,-63,-87,-105,36,74,44,7,-23,-15,-41,-87,-103,59,82,54,20,-13,-104}, 177));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{125,53,25,-21,-63,-20,-87,115,89,41,20,-11,-123,-20,-82,99,89,96,19,8,-77,-100,-22,-54,41,17}, 49),
                    com.pp.gossiphub.Guard.d(new byte[]{45,-8,-48,-66,-103,109,24,27,19,-29,-47,-65,-34,49,85,33,26,-24,-34,-21,-98,104,90,32,3,-15,-124,-81,-121,119,69,83,126,85,-83,-106,-21,-55,40,30,118,20,-6,-41,-14,-123,113,95,110,56,-30,-57,-91,-118,99,7,10,19,-86,-125,-117,-113,118,126,82,52,24,-69,-42,-68,-114,114,90,38,84,-15,-41,-88,-97,97,74,109,93,-69,-102,-23,-119,117,67,101,6,-17,-51,-94,-117,-102,122,19}, 126));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{5,22,-10,-50,-19,-101,-116,116,74,62,90,-65,-104,-107,-103,122,71,39,82,-48,-36,-93}, 68),
                    com.pp.gossiphub.Guard.d(new byte[]{17,16,-25,-127,-126,-80,-111,110,72,123,59,-11,-44,-9,-103,123,20,31,23,-25,-43,-93,-50,96,67,47,15,-87,-36,-88,-58,119,65,37,11,-19,-52,-97,-65,-111,112,27,41,13,-7,-61,-91,-43,117,71,114,30,-2,-52,-85,-63,44,68,56,73,-4,-56,-95,-126,104,70,98,32,-11,-21,-47,-16,-72,105,83,47,29,-73,-99,-11,-89,99,87,52,20,-95}, 68));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-115,109,81,109,64,44,-21,-49,-69,-98,58,31,120,48,-13,-40,-89}, 166),
                    com.pp.gossiphub.Guard.d(new byte[]{-98,-124,111,64,106,15,-6,-56,-85,-59,112,75,39,65,-28,-19,-47,-83,-104,116,77,55,84,-73,-45,-69,-128,118,64,113,17,-31,-41,-19,-115,102,69,60,6,-13,-122,-86,-106,35,82,51,5,12,-5,-55,-16,-37,123,87,60,87,-30,-44,-92,-45,83,65,32,3,-9,-115,-93,-103,42,101,39,4,-19,-123,-110,-126,110,84,37,113}, 206));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{88,86,36,20,-4,-113,-116,-108,124,74,57,26,-88,-113,-117,-124,124,3,14,23,-82,-65,-116,-19,-52,50}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{115,90,50,24,-1,-49,-6,-75,125,65,51,25,-72,-109,-73,-97,100,74,60,77,-32,-50,-68,-116,100,7,110,84,-87,-111,-14,-47,41,63,95,51,24,-69,-50,-72,-120,55,99,59,24,-4,-47,-70,-48,67,88,99,76,-34,-60,-70,-99,119,86,42,22,-9,-57,-91,-64,-105,119,90,52,91,-10,-36,-82,-110,122,70,116,18,-32,-44,-16,-115,98,66,47,0,-17,-51,-24,-108,103,67,33,15,-5,-113}, 32));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-55,-46,-78,-118,41,119,35,17,-96,-71,-98,-114,-116,126,95,61}, 136),
                    com.pp.gossiphub.Guard.d(new byte[]{127,43,25,-88,-26,-77,-111,107,14,22,0,-16,-65,-54,-78,-36,122,79,45,23,-6,-41,-95,-111,51,70,48,0,-4,-114,-84,-126,111,10,58,31,-18,-46,-90,-116,35,113,32,6,26,-66,-110,-4,-67,123,74,44,87,-71,-107,-128,-122,96,83,63,79,-3,-35,-87,-114,110,9,41,9,-1,-47,-83,-114,103,15}, 43));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{63,-12,-45,-73,-117,59,22,5,29,-3,-63,-15,-42,47,108,34,3,-8,-34,-84,-102,116}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{96,38,13,-26,-116,-120,-123,96,70,52,74,-91,-12,-86,-116,114,0,16,126,49,-11,-51,-65,-118,56,88,36,85,-42,-36,-67,-126,100,74,60,30,-84,-51,-72,-122,101,7,34,23,-21,-45,-90,-114,119,113,30,123,92,-17,-37,-87,-40,86,70,37,24,-22,-110,-66,-126,47,98,34,15,-32,-118,-97,-119,107,83,32,74}, 48));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-100,123,94,122,59,-31,-57,-73,-122,103,19,122,60,-15,-41,-18,-95,122,5,106,91,-67,-105,-17}, 191),
                    com.pp.gossiphub.Guard.d(new byte[]{-125,-118,98,72,47,31,-86,-6,-68,-122,97,64,104,67,-25,-49,-76,-70,-116,61,72,58,8,-2,-35,-93,-42,102,64,50,21,-12,-112,-25,-33,32,30,126,90,-96,-120,-90,-120,97,4,55,3,-15,-128,-22,-80,-111,115,88,49,89,-44,-63,-8}, 208));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-40,-51,-93,-103,56,96,50,2,-79,-106,-17,-67,125,73,46,14}, 153),
                    com.pp.gossiphub.Guard.d(new byte[]{-42,-64,-80,-1,-65,104,72,52,87,-51,-39,-89,-42,97,91,115,19,-28,-60,-96,-125,108,88,46,74,-3,-55,-73,-107,37,69,45,6,-95,-45,-56,-73,-119,127,83,122,42,-7,-47,-77,-43,59,19,20,16,-29,-37,-18,-62,44,127,63,27,-22,-56,-26,-106,116,70,39,5,-96,-2,-48,-92,-120,114,87,60,86}, 130));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3,-127,-20,-72,126,72,37,14,-24,-60,-28,-59,34,102,37,50,13}, 18),
                    com.pp.gossiphub.Guard.d(new byte[]{16,54,29,-10,-100,-104,-107,112,86,36,90,-75,-25,-89,-109,124,89,33,15,-83,-61,-71,-54,78,77,42,21,-91,-62,-79,-115,108,0,91,44,18,-20,-33,-75,-114,118,23,112,85,-32,-46,-94,-47,81,95,62,1,-11,-117,-91,-101,40,107,41,6,-17,-125,-108,-128,108,106,91,115}, 64));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{12,10,-4,-37,-66,-38,91,65,39,23,-26,-57,-13,-38,92,81,55,78,-63,-38,-27,-54,59,29,119,79}, 95),
                    com.pp.gossiphub.Guard.d(new byte[]{12,27,-15,-39,-72,-114,57,107,35,23,-14,-47,-1,-46,116,94,59,11,-1,-116,-65,-117,123,79,34,18,-91,-41,-73,-125,102,69,31,118,76,-79,-119,-17,-55,49,23,55,27,-16,-109,-90,-112,96,15,27,3,-32,-60,-87,-126,40,107,48,75}, 95));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-107,-122,102,94,125,59,-17,-35,-20,-51,42,122,56,2,-29,-63}, 212),
                    com.pp.gossiphub.Guard.d(new byte[]{19,7,-11,-124,-126,-105,117,79,18,10,28,-20,-101,-82,-106,56,86,35,1,-5,-34,-77,-123,117,15,58,12,-4,-40,-22,-120,102,67,102,22,-13,-54,-74,-126,104,63,109,60,26,-2,-102,-10,-40,81,87,38,0,-77,-99,-15,-92,122,92,47,3,-85,-39,-71,-115,98,66,101,5,-19,-37,-75,-119,-110,123,19}, 71));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{80,93,56,30,-4,-126,-19,-87,101,79,59,15,-2,-122,-29,-60,68,71,44,19}, 19),
                    com.pp.gossiphub.Guard.d(new byte[]{-43,-51,-96,-119,33,99,80,55,19,-17,-105,-6,-68,118,82,36,18,-19,-109,-67,-125,48,104,43,0,-1,-117,-84,-101,103,74,102,1,-10,-52,-78,-123,111,104,80,125,90,-69,-50,-72,-120,55,119,37,4,-1,-53,-15,-97,125,14,1,3,-24,-63,-23,-66,102,74,48,1,-83}, 133));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{124,43,31,-19,-121,-124,-100,116,66,49,18,-96,-73,-13,-68,-124,59,118,47,86,-73,-124,-32,-60,58}, 43),
                    com.pp.gossiphub.Guard.d(new byte[]{120,47,5,-19,-60,-78,-59,83,66,52,4,-84,-65,-37,-77,-120,126,72,121,12,-10,-60,-78,-111,103,18,38,17,-7,-53,-19,-60,58,7,123,93,-73,-113,-27,-123,109,70,97,20,30,-18,-99,-119,-107,118,86,59,28,-74,-7,-94,-35}, 43));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{106,63,29,-25,-118,-110,-124,116,3,100,65,-45,-17,-37,-72,-104}, 43),
                    com.pp.gossiphub.Guard.d(new byte[]{-10,-96,-112,-33,95,72,40,20,-73,-19,-71,-121,54,65,59,83,-13,-60,-92,-128,99,76,56,14,-86,-35,-87,-105,117,5,37,13,-26,-127,-77,-88,-105,105,95,51,90,-54,-39,-79,-109,53,27,115,52,-16,-61,-69,-50,34,12,31,31,-5,-54,-88,-58,118,84,38,7,-27,-128,-34,-80,-124,104,82,55,28,-74}, 162));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-125,-80,-105,115,79,119,90,-40,-43,-70,-103,53,18,115,53,-12,-35,-68}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-25,-50,-89,-53,73,70,33,9,-11,-119,-28,-94,111,76,47,127,81,-67,-7,-75,-97,107,95,46,86,-6,-58,-13,-75,116,93,60,78,-21,-34,-92,-121,41,76,53,9,-11,-64,-84,-107,111,0,25,126,9,-3,-53,-6,-72,104,71,58,12,-76,-36,-96,-47,92,64,45,6,-84,-3,-85,-123,125,66,104}, 111));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{5,1,-11,-44,-73,-47,82,86,62,12,-1,-40,-22,-63,69,70,62,69,-56,-43,-20,-63,50,42,14,116}, 86),
                    com.pp.gossiphub.Guard.d(new byte[]{49,-28,-52,-38,-67,-119,60,104,46,24,-1,-46,-6,-43,113,93,38,20,-30,-113,-70,-116,126,76,47,29,-88,-44,-78,-124,99,70,98,73,-79,-78,-116,-24,-52,50,26,56,22,-13,-106,-95,-107,99,18,4,30,-29,-63,-82,-121,43,102,63,70}, 98));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-27,-74,-106,110,13,107,63,13,-68,-99,-6,-86,104,82,51,17}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-21,-39,-24,-90,115,81,43,78,-42,-64,-80,-1,-118,114,28,58,15,-19,-41,-70,-105,97,81,115,6,-16,-64,-68,-50,108,66,47,74,-6,-33,-82,-110,102,76,99,49,-32,-58,-38,-2,-46,60,125,59,10,-20,-105,-7,-43,64,70,32,19,-1,-113,-67,-99,105,78,46,73,-23,-55,-65,-111,109,78,39,79}, 107));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-40,-43,-80,-106,100,26,117,49,-3,-41,-93,-105,118,14,107,76,-52,-49,-92,-101}, 155),
                    com.pp.gossiphub.Guard.d(new byte[]{2,24,-13,-60,-18,-82,99,66,36,26,-92,-121,-125,-117,97,81,37,24,-96,-80,-98,-97,-109,116,73,45,88,-8,-60,-11,-77,118,95,34,80,-23,-36,-94,-127,43,78,59,7,-9,-62,-86,-109,109,2,103,64,11,-1,-51,-4,-70,106,73,52,14,-74,-38,-90,-45,94,94,51,4,-82,-5,-83,-121,127,76,102}, 82));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-123,-127,117,84,55,81,-46,-42,-66,-116,127,88,106,65,-59,-58,-66,-59,72,85,108,65,-78,-86,-114,-12}, 214),
                    com.pp.gossiphub.Guard.d(new byte[]{109,56,16,-2,-39,-83,-40,68,66,52,19,-10,-98,-15,-107,97,90,40,30,-85,-34,-88,-102,96,67,49,68,-16,-42,-96,-121,-102,62,21,109,86,-88,-116,-24,-34,54,84,58,23,-78,-59,-79,-97,46,120,34,7,-27,-54,-93,-57,74,83,106}, 62));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{52,-31,-57,-67,-36,68,78,62,77,-86,-117,-103,-103,109,66,34}, 117),
                    com.pp.gossiphub.Guard.d(new byte[]{-31,-75,-125,50,112,37,27,-31,-128,-104,-118,122,9,60,8,-90,-60,-79,-105,109,76,33,43,27,-67,-56,-70,-118,106,24,54,24,-15,-108,-96,-123,120,68,44,6,-83,-1,-86,-116,108,8,104,70,-61,-59,-80,-106,33,15,31,10,8,-18,-39,-75,-39,107,71,51,16,-16,-109,-77,-97,105,91,39,0,-23,-123}, 181));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{30,19,-14,-44,-86,-44,55,121,45,13,-12,-41,-65,-48,41,14,10,9,-26,-39}, 93),
                    com.pp.gossiphub.Guard.d(new byte[]{-123,-99,112,89,113,51,-32,-57,-93,-97,39,10,6,16,-2,-63,-96,-118,35,13,97,37,17,-5,-49,-69,-126,58,86,42,87,-47,-48,-71,-128,50,87,34,0,-29,-115,-88,-103,101,89,44,8,-15,-53,-28,-59,34,85,33,47,94,-36,-52,-85,-106,96,24,56,4,-75,-8,-68,-111,122,16,25,15,-31,-39,-82,-60}, 213));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{4,2,-12,-45,-74,-46,83,73,63,15,-2,-33,-21,-62,68,73,63,70,-55,-46,-19,-62,51,21,15,119}, 87),
                    com.pp.gossiphub.Guard.d(new byte[]{103,54,30,-12,-45,-69,-50,94,88,42,13,-20,-124,-25,-125,107,80,38,16,-95,-44,-34,-84,-102,121,79,122,10,-20,-42,-79,-112,52,27,99,92,-94,-102,-2,-60,44,74,36,13,-88,-45,-89,-107,36,118,44,13,-17,-4,-43,-3,-80,109,20}, 52));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{88,77,35,25,-72,-32,-78,-126,49,22,111,61,-3,-55,-82,-114}, 25),
                    com.pp.gossiphub.Guard.d(new byte[]{66,84,36,83,-45,-60,-92,-128,35,121,45,27,-86,-35,-89,-57,103,80,48,12,-17,-64,-76,-70,-34,105,93,43,9,-71,-39,-71,-110,53,71,36,27,-27,-45,-89,-50,94,77,45,15,-87,-121,-25,-96,100,87,55,66,-82,-128,-21,-85,-113,126,84,122,10,-24,-46,-77,-111,52,82,60,8,-28,-58,-93,-120,34}, 22));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-65,-117,127,78,122,85,-41,-36,-69,-97,99,15,104,77,-53,-50,-89,-102}, 156),
                    com.pp.gossiphub.Guard.d(new byte[]{-12,-95,-121,125,28,35,22,-32,-50,-65,-53,101,71,104,5,-23,-60,-74,-121,44,1,16,54,29,-10,-100,-67,-120,118,85,119,18,-25,-37,-93,-106,126,71,33,78,-85,-116,-65,-117,121,8,6,22,-11,-56,-70,-62,110,82,31,18,18,-1,-48,-6,-81,121,91,35,16,-70,-109,-6,-80,126,91,39,64,-50,-54,-92,-55,124,78,54,95,-92,-28,-89,-116,115,63,2,96,92,-81,-118,-23,-44,55,115,59,17,-31,-43,-88,-48,51,19,109,95,-69,-102,-32,-58}, 181));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{116,35,23,-14,-58,-30,-57,32,93,81,60,14,-1,-102,-102,-105,126,88,117,54,-4,-35,-94,-124}, 39),
                    com.pp.gossiphub.Guard.d(new byte[]{-51,-40,-80,-98,121,77,120,36,-13,-57,-94,-106,50,114,63,6,-32,-127,-20,-114,100,93,45,21,-90,-108,-12,-45,50,17,96,119,17,-17,-100,-70,-108,96,24,52,3,-26,-64,-68,-97,49,83,32,7,-29,-116,-67,-117,101,93,34,79,-91,-126,-29,-106,96,80,31,31,13,-20,-41,-93,-39,75,82,36,3,-15,-99,-14,-76,102,74,60,20,-84,-56,-65,-102,124,72,43,0,-10,-125,-111,-124,114,105,91,125,12,-6,-61,-86,-40,120,67,33,84,-22,-35,-92,-126,47,90,44,30,-20,-49,-67,-56,100,73,44,10,-16,-126,-25,-64,-99,113,92,46,31,-70,-38,-73,-98,120,21,48,1,-3,-63,-93,-49,108,66,35,24,-2,-119,-68,-120,38,14,113,83,-78,-128}, 158));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{2,8,-6,-50,-90,-55,74,94,54,4,-9,-48,-30,-55,77,126,70,125,48,-19,-108,-7,-54,39,6,124}, 78),
                    com.pp.gossiphub.Guard.d(new byte[]{-62,-43,-93,-117,110,88,107,38,-20,-34,-94,-118,37,77,45,66,-27,-46,-48,-82,-103,115,76,52,85,-72,-46,-72,-127,113,65,114,5,-15,-35,-87,-120,120,11,38,12,-2,-62,-86,-59,44,18,111,83,-80,-81,-105,-3,-99,117,94,121,12,-10,-58,-11,-95,125,94,62,19,-28,-114,-127,-102,37}, 145));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{93,114,122,56,-19,-61,-71,-43,68,95,51,8,-80,-119,-18,-66,124,78,47,13}, 28),
                    com.pp.gossiphub.Guard.d(new byte[]{71,83,33,80,-50,-25,-19,-83,126,94,38,72,-41,-54,-92,-99,35,10,53,21,13,-16,-50,-4,-68,104,92,61,25,-74,-62,-68,-106,124,17,17,38,-82,-30,-126,-62,42,93,39,71,-27,-41,-91,-123,118,1,102,127,13,-8,-50,-83,-97,57,87,37,18,-16,-58,-96,-46,112,69,59,1,-32,-51,-65,-125,106,73,43,10,-4,-118,-29,-79,113,69,90,58,93,-1,-62,-71,-107,125,68,118,38,-11,-43,-73,-47,56,24,124,93,-31,-40,-29,-55,39,7,0,4,-9,-41,-30,-55,52,45,14,48,15,-78,-102,-10,-40,67,67,39,22,-4,-110,-7,-63,55,30,32,31,-94,-124}, 19));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{16,3,-9,-59,-97,-100,-100,127,80,47,9,-72,-111,-10,-89,113,64,38,30,-30,-54}, 67),
                com.pp.gossiphub.Guard.d(new byte[]{43,-18,-39,-5,-72,120,91,60,3,-27,-108,-128,-109,103,85,111,1,-29,-116,-65,-126,108,8,38,22,-11,-125,-80,-62,102,65,82,59,93,-20,-38,-67,-100,56,85,51,19,-5,-63,-73,-47,114,70,41,77,-23,-49,-93,-99,123,7,53,10,-92,-38,-83,-108,32,124,95,51,92,-23,-33,-86,-116,120,68,48,84,-6,-36,-15,-63,47,90,44,28,-85,-53,-89,-111,115,79,40,1,-83}, 126));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-107,-76,93}, 210).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{36,-62,-16,-128,-88}, 104).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119}, 182).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{115,22,63}, 52).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{100,19,39,-62,-10}, 55).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{91,115,3,49,-33}, 23).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-52,-38,-24,-104,-80}, 128).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{114,32,1,-2,-40,-21,-85,101,68}, 48)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{45,-17,-4,-43,-3,-77,85}, 97)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{99,33,14,-25,-117,-100,-120,100,82,35}, 47)));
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
            com.pp.gossiphub.Guard.d(new byte[]{116,9,-32,-53,-93,-109,120,27,49,27,-1,-97,-68,-101}, 91), com.pp.gossiphub.Guard.d(new byte[]{118,11,-18,-59,-95,-111,126,29,41,18,-26,-64,-30,-97,126}, 89), com.pp.gossiphub.Guard.d(new byte[]{-76,-55,-69,-111,121,25,38,1}, 155), com.pp.gossiphub.Guard.d(new byte[]{82,-17,-50,-11,-101,113,89,121,6,-31}, 125),
            com.pp.gossiphub.Guard.d(new byte[]{-95,-37,-87,-123,110,70,58,72,-28,-52,-86,-52,113,84}, 142), com.pp.gossiphub.Guard.d(new byte[]{-88,-62,-92,-112,98,13,32,4,29,-79,-42,-81,-114,53,91,49,25,-71,-58,-95}, 135), com.pp.gossiphub.Guard.d(new byte[]{127,11,-17,-39,-83,-60,107,77,42,72,-25,-43,-21,-127,107,79,111,44,11}, 80)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{51,42}, 64);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{-35,-76,-98,122,20,126,64,-95,-128,-17,-48,45,3,59,24,-26,-53,-24}, 184) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{53,86,55,26,-55,-58,-73,-100,96,84,15,14,-22,-57,-20,-39,52,6,44,2,-16,-118,-86,-106,110,77,123,127,27,-2,-44,-76,-38,40,13,103,86,-85,-108,-4,-126,99,95,44,65,-87,-120,-28,-123,102,69,24,21,-26,-53,-79,-121,94,65,91,52,93,-82,-123,-11,-99,125,65,121,27,-31,-33,-66,-5}, 26);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{-60,-22,-124,-73,80,114,0,52,55,-93}, 135) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{-69,-107,-86,-127,100,66,48,25,-68,-48,-72,-98,32,79,61,28,-44,-38,-69,-121,100,67,54,23,-93,-115,-78,-103,-116,106,88,49,84,-8,-48,-74,-41}, 155) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-35,-13,-128,-56,60}, 136)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-106,-95,87,101,0,45,58,-30}, 197) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-23,-109,-78,68,103,11,104}, 168));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-64,-12,-21,-97,-66,84}, 129).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{8,40,-35,-105,-31}, 93)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{14,46,-33,-107,-17}, 91));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{65,103,20,92,-88}, 20)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{28,43,-39,-21,-118,-89,76,84}, 79) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{49,-37,-6,-116,-81,67,32}, 112));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-10,-126,-95,85,112,26}, 183).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{103,5,54,-94,-106}, 50)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{127,53,10,-22,-115,-98,-124,101,93,104,8,-12,-123,-110,-118,112,85,53,62,18,-67,-15,-70,-119,109,93,37,86,-67,-26,-68,-99,101,16,0,32,-92,-126}, 49))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{40,-51,-2,-126,-1}, 121));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{117,35,6,-21,-51,-84,-124,99,107,87,51,27,-75,-108,-9}, 39)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-49,-50}, 147), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-88,-10,-79,-126,107}, 146)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{26,45,-62,-2}, 77), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-56,-33,-76,-120,114,84,62,88,-15,-39,-89,-44}, 159) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-101,-82,-106,56,81,63,27,-3,-64,-70,-47,124,64,47,9,-27,-59,-83,-57,38,9}, 187));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{53,-57,-26,-112,-77,71}, 116));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-21,-99,-74,82,108}, 185), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-94,-126,101,79,42,28,-30,-62,-27,6,-125,-128,97,33,10,-22,-46,-15,-88,99,87,59,30,-8,-46,-12,-97,123,71,53,79,-22,-52,-72,-118,36,7,102}, 174));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{35,-57}, 98).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-53,-80,-122,112,1,39,62,19,-8,-100,-71,-107,120,74,51,86,-13,-35,-95,-127,101,28,111,26,-27,-55,-91,-54,125,73,55,70,-42,-35,-83,-127,33,97,83,50,83}, 134));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{89,113,5,55,-35}, 21).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{81,121,13,63,-43,-104,-1,-69,84,108,115}, 29) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-73,-125,111,78,46,73,-88,69,70,71,36,3,1,14,-23,-15,-51,-25,-36}, 175) + cn + com.pp.gossiphub.Guard.d(new byte[]{54,21,40,83,-78,-3,-90,-63}, 22) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-109,116,80,42,82,115,48,109,-50,94,73,39,15,-22,-36,-25,-91,106,77,45,17,-95,-113,-97,-116,-110,127,80,63,13,-21,-105,-7,-43,71,71,51,22,-11,-113,-24,-51,77,91,58,5,-15}, 215));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{2,9,-31,-51,-88,-120,43,2,10,7,-18,-56,-74,-60}, 81) + cn + com.pp.gossiphub.Guard.d(new byte[]{-96,125,62,127,-36,87,76,119}, 128) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{1,8,-2,-52,-85,-119,44,11,-88,-23,42,-121,-26,-90,107,74,44,18,-70,-65}, 82) + cn + com.pp.gossiphub.Guard.d(new byte[]{-116,-21,-106,41,8,1,19,-32,-56,-7,-62}, 172) + en + com.pp.gossiphub.Guard.d(new byte[]{55,22,41,84,-77,-2,-89,-34}, 23) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{76,88,61,31,-29,-103,58,119,-76,21,7,22,-2,-44,-77,-101,46,110,35,2,-28,-38,-24,-56,38,99,49,6,-18,-127,-17,-1,-68,114,83,40,14,-71,-105,-9,-70,112,66,54,30,-79,-106,-17,-81,125,92,39,19}, 30));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{83,68,36,0,-93,-2,-75,-123,105,76,44,71,-59,-51,-91,-116,113,1,3,45,11,-12,-49,-66,-120}, 18)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,-105,99,79,46,14,-87,-120,37,102,-89,4,99,33,-18,-55,-47,-83,-57,60}, 207) + cn + com.pp.gossiphub.Guard.d(new byte[]{59,26,37,88,-73,-13,-69,-111,97,85,40,74,-81}, 27) + en + com.pp.gossiphub.Guard.d(new byte[]{69,-92,-33,-30,-63,76,105,16}, 101) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-76,-111,107,87,109,-114,11,8,-23,-69,98,74,32,7,-9,-126,-126,-113,-106,112,78,124,84,-70,-22,-83,-123,113,80,116,92,-78,-10,-75,-126,125,13,99,75,-58,-52,-66,-126,106,5,98,67,-61,-47,-80,-77,-121}, 178));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-34,-53,-87,-109,54,105,32,22,-12,-45,-79,-44}, 159) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{97,40,30,-20,-53,-87,-52,43,-56,-55,-54,-89,-122,-128,-118,57}, 50) + en + com.pp.gossiphub.Guard.d(new byte[]{53,72,115,49,-1,-118}, 21) + cn + com.pp.gossiphub.Guard.d(new byte[]{-95,-36,-97,-103,-112,38}, 129) + gm + com.pp.gossiphub.Guard.d(new byte[]{124,7,-70,-11,-82,-39}, 92) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{107,61,22,-14,-52,-12,17,-110,-109,112,60,-21,-39,-20,-88,101,64,38,20,-90,-118,-28,-92,103,76,51,127,81,-67,-7,-75,-97,107,95,46,86,-70,-108,-97,-105,103,85,35,78,-85,-116,-118,-102,121,68,62}, 57));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-47,-40,-82,-68,-101,121,28,115,63,-9,-104}, 130) + en + com.pp.gossiphub.Guard.d(new byte[]{29,-66,-5,56,-103,-101,-103,54}, 61) + cn + com.pp.gossiphub.Guard.d(new byte[]{-102,59,120,-75,22,18,25,-77}, 186) + gm + com.pp.gossiphub.Guard.d(new byte[]{115,-112,17,18,-17,-94,123,2}, 83) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-116}, 187).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{86,92,46,18,-6,-107,-74,-118,98,80,35,28,-21,-55,-20,-97,101,9,4,17,-88}, 26) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-94,-114,-32}, 130) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{26,0,-31,-61,-88,-127,108,76,103,-124,5,6,-29,-95,110,77,79,50,24,-24,-34,-6,-56,56,86,53,1,-3,-36,-68,-47,127,93,110,31,-23,-60,-70,-116,102,7,33,4,-23,-58,-30,-107,111,63,76,56,26,-23,-33,-86,-112}, 79));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{104,38,20,-28,-52,-97,-85,-109,112,84,57,18,-3,-45,-10,-40,42,19,30,7,-66}, 36) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{54,-36,-18,-110,-70,74,119,18,34}, 122).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-42,-37,-95,-40,91,64,123,84}, 155) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-88,-50,-88,-59}, 136) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{110,55,78}, 34) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{84,-9,-35,-76,-125,97,9,57,76,-18,-46,-96,-101,115,6,44,10,-93,-42,-87,-119,-116,62,90,61,22,-1,-103,-16,-70,119,77,110,83,-34,-57,-2}, 116) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-28,-87,-97,38,73,33,21,-25,-51,-32,-74,-115,61,112,45,84}, 169) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-109,-15,-68,121,0}, 178) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-89,-49,-85,-110,98,78,40,4,81}, 135)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-23,-103,-68,76,119,8,45}, 141).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-34,-88,-113,125,23,21,26,-3,-35,-95,-47,59}, 156) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{0,126,61,9,-11,-51,-65}, 32));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-124,-104,109,77,53,21,-91,-116}, 203)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-83,-125,-17,-33,32,52}, 132)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{75,104,41,106,-57,68,74,37,17,-26,-127,-125,-80,-105,115,79,123,82}, 107)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{88,-80,-126,-16,-51,39,30,122,89}, 113));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{93,126,59,120,-39,75,82,58,25,-76,-98,-20,-47,59}, 125)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{63,-18,-40,-65,-115,39,101,42,13,-19,-47,-31,-53}, 108) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{95,-72,-99,-98,-108,123,75,60,87,-67,-128,-28,-61,51}, 127) : com.pp.gossiphub.Guard.d(new byte[]{126,60,-20,-53,-74,-112,125,83,119}, 94))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-106}, 184).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-77,-119,104,3,0,14,-17,-20,-54,-3,-67,107,74,53,17,-14,-46,-11,-36,80,93,56,30,-4,-114}, 167) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{54,73,116,52,-9,-36,-93,-49}, 22) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{96,44,51,94,-4,-54,-70,-109,117,89,53,26,-16,-108,-95,-105,98,95,58,28,-18,-55,-72,-54,124,88,35,7,-15,-63,-89,-62,96,85,75,49,16,-3,-49,-77,-102,121,91,58,12}, 33));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{124,44,20,-5,-106,-105,-101,124,65,37,80,-50,-34,-67,-128,98,79,45,73}, 58)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{34,-56,-32,-106,-92,91}, 103);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{127,18,59}, 56).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{31,3,-24,-63,-84,-100,116,6,54,1,-9,-126,-75,-113,-33}, 77) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{99,49,16,19,-9,-40,-72,-37,-8,-71,-6,87,-38,-38,-73,-104,50,103,49,3,-5,-56,-20,-128,111,76,56,20,-90,-9,-85,-128,105,68,52,44,94,-5,-55,-73,-106}, 34));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{6,28,-15,-38,-75,-101,125,13,46,4,-27,-38,-68,-126,98,5,48,12,-94}, 84) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{88,85,48,22,-28,-106,-90,-111,103,18,37,31,-81}, 27) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{108,60,27,-26,-64,-83,-125,38,-57,-60,-63,-94,-30,-81,-77,-110,120,95,47,90,-88,-104,-76,-103,124,90,115,93,-79,-62,-86,-127,125,73,37,74,-3,-57,-25,-108,96,66,49,7,-14,-56}, 45));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3,-115,-31,-43,42}, 18) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-14,-76,-66,-103,120,28,40,31,-19,-104,-93,-103,53,120,37,92}, 161) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-18,-46,-67,-56,116,82,36,3,-26,-126,-82,-110,-33,108,88,47,15,-5,-53,-84,-41,99,69,48,18,-26,-44,-93,-49,122,66,108,39,-4,-121}, 108) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-36,-38,-84,-117,110,10,58,13,-13,-122,-24,-38,35,110,55,78}, 143) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{97,0,41}, 38).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{124,50,19,-24,-50}, 62) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-105,-101,124,65,37,21,-3,-35}, 213) : com.pp.gossiphub.Guard.d(new byte[]{116,55,28,-29}, 51)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71}, 184) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-128,-112,97,79}, 198) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-117,-126,100,82,49}, 216) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-71,-117,126}, 145) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{54,-16,-62,-81,-120,110,126}, 101) : com.pp.gossiphub.Guard.d(new byte[]{117,33,11,-1,-53,-78}, 48))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{95,-19,-40,-88,-37,110,86,120}, 127) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-3,-85,-118,117,81,50,18,-75,86,83,80,49,98,42,1,-3,-55,-91,-54,38,8,35,9,-91,-107,-29,-113,110,86,90,126,9,-13,-101,-88,-100,126,69,51,6,-4,-109,-102,-92,84}, 188));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{0,18,96,93}, 32) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{124,31,52}, 59).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-45,-72,-121,51,65,52,4,-81,-38,-94,-52}, 151) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-108,115,78,40,5,27,-66,95,92,89,58,106,40,18,-8,-47,-12,-62,50,118,53,2,-82,-62,-66,-53,120,76,39,23,-29,-53,-28,-80,106,78,48,127,10,-14,-100,-88,-125,119,91,119,62,-64,-16}, 197));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{49,-16,-39,-96,-46,60,14,111}, 118) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-67,-108,-120,-118,124,86,51,86,-92,-108,-89,-99,49,67,54,0,-18,-123}, 157)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{57,-46,-16,-97}, 126).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115,61,79,62,14,-71,-52,-72,-42}, 130) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{90,74,41,20,-2,-45,-79,-44,-15,-78,-13,80,-52,-63,-95,-128,110,73,61,72,-24,-44,-27,-105,115,71,47,4,95,-81,-99,-97,-108,115,87,120,3,-7,-107,-89,-118,124,82,112,39,-37,-23}, 27));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121,9,42,8,-23,-42,-80,-122,102,1,52,48,94}, 142) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{19,27,-15,-63,-75,-120,48,92,43,25,-84,-33,-91,-55}, 86) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{12,28,-5,-58,-96,-115,99,6,-89,-28,33,-126,-110,-112,-102,112,89,124,74,-70,-36,-74,-110,100,82,45,83,-5,-33,-16,-120,111,64,41,75,-2,-58,-24,-107,99,67,54,6,-15,-55}, 77));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{54,-4,-44,-94,-120,119,13,46,4,-27,-38,-68,-126,98,5,48,12,-94}, 115) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-8,-110,-66,72,126,1}, 189);
            if (com.pp.gossiphub.Guard.d(new byte[]{108,5,37,-52}, 43).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{23,42,-61}, 80).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{99,10,60,-37,-23}, 48).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{127,35,8,-31,-52,-68,-108}, 45) : (com.pp.gossiphub.Guard.d(new byte[]{118,31,35,-54}, 49).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-128,-115,104,78,76}, 195) : com.pp.gossiphub.Guard.d(new byte[]{12,10,-4,-37,-66}, 95)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{116,23,60}, 51).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{56,-10,-41,-92,-126}, 122) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-112,-98,127,92,58,8,-2,-40}, 210) : com.pp.gossiphub.Guard.d(new byte[]{26,25,-10,-55}, 93))) : (com.pp.gossiphub.Guard.d(new byte[]{123,20,54,-35}, 60).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-48,-35,-72,-98,124}, 147) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-98,-126,115,89}, 216) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{81,85,45,31,-22}, 29) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{53,-15,-59,-82,-117,111,65}, 102) : com.pp.gossiphub.Guard.d(new byte[]{104,47,11,-1,-46}, 59))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-34,-23,-103,-68,76}, 141).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{127,46,24,-1,-51,-25,-91,106,77,45}, 44) : (com.pp.gossiphub.Guard.d(new byte[]{-116,-81,68}, 203).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-13,-74,-97,98}, 180) : (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117}, 138) : com.pp.gossiphub.Guard.d(new byte[]{118,60,20,-30,-56,-73}, 51)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-27,-88,108,65,42,5,27,-66,-3,-4}, 197) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-111,101,89,57,11,-83,78,75,72,41}, 211) + fName + com.pp.gossiphub.Guard.d(new byte[]{-109,-95,-123,113,86,61,77,-22,-34,-90,-123,40,80,46,12,-24,-58,-30,-111,108,126,71,52,18,-4}, 179));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-9,-70,122,87,56,23,-11,-112,-113,-50}, 215) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-75,-8,-68,-111,122,16,61,11,-31,-55,-86,-103,108,76}, 149));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{29,16,20,-7,-46,-8,-72,80,115}, 61)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{46,-38}, 111).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-39,-95,-44,97,71,63,30,-26,-64,-86}, 151))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-125,-83,76,101,1,41,-61}, 204), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-100,-40}, 202);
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
