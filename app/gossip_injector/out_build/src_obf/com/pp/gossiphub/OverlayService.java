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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-63,-86,-105,112,75,49,8,30,-20,-33,-77,-119}, 166);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{43,-28,-39,-70,-127,119,6,13,5,-15,-64,-82,-110}, 108);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-108,125,69,49,16,-13,-46,-65,-108,99,1,41,2,-1,-40,-93,-103,96,70,52,7,-21,-47}, 125);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{-113,-89,77,117,1,60}, 202);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-86,-120,-25}, 153);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-61,34,1}, 181);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{95,-70,-103}, 107);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-23}, 189);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{3,97,64,-65,-98}, 50);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-21,-54}, 188);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-92,-102,119,88,55,5,-8,-58,-70}, 214).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-48,-67,-100,62,93,33,14,-25,-50,-66,-57,96,78,50}, 179).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{26,-16,-42,-71,-122,119,65,39,24,-29,-54,-68}, 121).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-8,-88,-111,64,71,40,13,-19,-59,-17,-93,-105,127,82,47,56,-24,-52,-79,-124,115,71}, 46).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{4,-12,-36,-76,-105,109,76,41,49,27,-17}, 103).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,61,22,-3,-39,-87,-103,115,93,41,0,-88,-58,-74,-102,114,85,47,50,23,-13,-39,-87}, 212).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-24,-34,-72,-97,117,94}, 152).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-30,-49,-46,-16,-115,117,85,116,19,-7,-38}, 129).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{121,78,58,29,-10,-42,-77,-103,98,90}, 29).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-20,-63,-96,-62,108,75,36,13,-87,-62,-73,-123,100,77,47,4,16,-23,-45}, 143).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{22,-31,-23,-37,-75,-109,119,94}, 97).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{15,-28,-57,-25,-119,105,66,107,5,-6,-49,-17,-105,-109,109}, 108).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-82,-98,106,80,48,9,-18,-53}, 205).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{37,10,-23,-115,-91,-128,109,122,16,62,14,-6,-64,-96,-42,118,95,56}, 70).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-71,-115,105,65,48,13,-19,-60,-77,-113,-116,106}, 201).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-123,113,93,53,4,-7,-63,-32,-117,126,68,57,29,-90,-63,-89,-119,104,13,38,6}, 121).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{21,-11,-54,-66,-98,105,74,46,0,-2,-62,-76}, 113).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,103,71,36,16,81,-19,-40,-67,-43,126,80,46,18,-28,-101,-80,-108}, 135).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-61,-84,-111,114,73,79,54,28,-18,-39,-75,-117}, 164).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,79,67,38,29,-45,-57,-93,-118}, 210), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-96,-121,104,65,28,11,-27}, 199)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-3,-40,-75,-110,73,92,48}, 154))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{64,48,6,-6,-44,-72,-107,107,113,42,13,-26,-49}, 54), com.pp.gossiphub.Guard.d(new byte[]{-77,-100,97,66,57,31,-26,-52,-66,-119,101,91}, 212));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{40,1,-2,-33,-94,-102,97,73,53,4,-22,-42}, 79);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-60,-93,-116,101,64,74,52,8,-9,-33}, 163)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-41,-68,-89,99,95,33,24,-10}, 124))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-5,-55,-71,-125,111,65,34,2,-38,-61,-94,-113,100,127,75,55,9,-16,-34}, 141), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{20,10,-25,-56,-89,-107,32,87,87,41}, 70)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{13,5,-19,-60,-71,-55,75,85,51,12,-9,-58,-80}, 78)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{20,4,-20,-60,-89,-99,49,125,38,0,-24,-34,-21,-66,112,75,40,9,-21}, 87)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{67,91,63,80,-59,-49,-96}, 19)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{90,79,61,28,-11,-41,-8,-77,121,66,58}, 30)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-88,-98,98,78,42,8,-25,-104,-115,-127,-116,106,29,15,15,-5,-41,-68}, 170)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-53,-43,-89,-97,125,3,3,8,-19}, 136)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{21,1,-19,-59,-76,-119,-111,62,123,46,20,-23,-51,-8,-79,119,89,56}, 69)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-69,-104,108,27,9,28,-7,-105,-110,-100,98,86,32}, 191)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{59,-12,-55,-86,-111,103,22,29,21,-31,-48,-66,-126}, 124) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{125,88,53,18,-55,-59,-65,-108}, 26)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{6,-31,-14,-37,-126,-116,112,93}, 97))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{34,22,-32,-40,-74,-122,107,73,19,12,-21,-60,-83,-72,118,78,35}, 84), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{49,30,-3,-127,-68,-126,111,64,47,29,-90,-49,-81,-111}, 82)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-102,56,103,53,10,-43,-48,-67,-122,96,74,98,40,-30,-56,-89,-108,69,87,49,10,-15,-60,-78}, 185)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,123,76,39,7,-9,-61,-87,-101,111,74,98,8,-8,-48,-72,-109,105,72,45,13,-25,-45}, 154)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{20,-7,-40,-6,-125,123,95,126,5,-17,-64}, 119)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{87,60,31,-65,-41,-82,-125,104,2,47,24,-24,-49,-88,-120,97,75,52,12}, 52)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-43,-67,-106,63,81,54,3,-93,-37,-89,-103}, 56)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{87,60,31,-65,-41,-82,-125,104,2,40,24,-24,-46,-66,-56,100,77,46}, 52)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-49,-69,-109,123,78,51,23,-74,-47,-92,-102,103,71,124,23,-15,-61,-94,-61,104,76}, 67)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,54,20,-11,-33,-32,-98,105,74,100,13,-31,-47,-93,-105,42,71,37}, 214)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{70,43,14,-84,-52,-91,-83,-103,120,91,58,23,-4,-53,-7,-111,122,71,32,27,-31,-40,-82,-100,111,67,57}, 37) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{-34,-73,-124,101,92,36,27,-13,-61,-78,-128,124}, 185) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-109,-70,-99,104,78,50,14,-32,-104,-106,-102,112,70,39}, 192), com.pp.gossiphub.Guard.d(new byte[]{97,79,46,93,-11,-43,-82,-100,127,69,63,1,-19,-109,-92,-108,98,70,40,4,-17,-54,-66,-128,103,73,102,3,-27,-54,-82,-124,100,49}, 32));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{60,27,-43,-59,-96,-105,89,73,45,0}, 76), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-114,83,78,39,8,-31,-53}, 175), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{18,5,12,-19,-44,-77,-107,58,107,61,6,-29,-36,-90,-106,118}, 65), com.pp.gossiphub.Guard.d(new byte[]{75,86,60,25,-28,-45,-11,-104,124,85,113,25,-31,-114,-71,-125,43,122,25,72,-53,-18,-107,-60,101,75,51,19,11,-80}, 27));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{57,-45,-31,-117,-74,64,99}, 119).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-68,-111,104,82,47,90,-74,-104,-106,-107,118,81,32,1,-79,-14,-93,-127,110,71,46,14}, 161),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{52,-12,-38,-67,-105,117,16,32,28,-83,-33,-82,-103,122,65,40,8,-91,-42,-90,-108,110,75,90,58,93,-2,-62,-6,-72,124,90,63,27,-70}, 118) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{78,41,10,-29,-6,-83,-121}, 41), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-86,-105}, 176), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-44,-69,-125,123,77,52,57,-28,-48}, 141), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{51,3,-25,-43,-89,-101,126,94,16,10,-20,-43,-72}, 87), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-99,97,81,35}, 171), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{117,72,5,28,-32,-57,-65,-121,113,87}, 28), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{122,23,60,-38,-25}, 55).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{124,43,31,-6,-50,-72,-55,69,70,47,11,-16,-58,-84,-128,110,124,91}, 47), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{24,28,-17,-53,-67,-115,39,116,32,21,-10,-53,-77,-123,-101,62,21}, 77) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{42,-86,-60,-87,-119,98,68,48,12,-16,-40,-32,-66,-114,109,28,46,10,-3,-39,-93,-109,53,93,32,82,-29,-43,-66,-101,100,94,46,14,-89,-120,-105,-118,96,69,48,7,-95,-49,-49,-69,-109,60,107,10,89,-44,-1,-122,-43,96,92,114,4,-32,-53,-81,-103,105,5}, 107));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{50,-12,-33,-66,-108,106,93,119,51,-19,-60,-70,-128,116,84,111,65,-83,-2,-82,-100,102,67,34,2}, 126),
                                    com.pp.gossiphub.Guard.d(new byte[]{-25,-90,-121,102,81,50,64,25,-15,-49,-4}, 166) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-73,-63,-76,-121,51,64,52,6,-32,-59,-88,-120,43,69,59,72,-30,-34,-75,-115,113,71,37,78}, 151));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{73,-78}, 115) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-45,-53,-15,-115}, 128).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{90,61,22,-1,-26,-79,-109}, 61))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-83,-70,-95,116,88}, 130))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{45,-40,-24,-100,-69,84,125,43}, 126) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-82,-126,-74,85,97,124,22}, 164));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{68,42,62,-23,-15,-44}, 35), com.pp.gossiphub.Guard.d(new byte[]{-22,-119,-40,91,126,5,84,-64,-41,-93,-122,102,77,40}, 186), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{60,18,-58,-47,-71,-100}, 91))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{111,14,93,-48,-13,-118}, 63))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-91,70,67,64,33,114,90,63,25,-27}, 133))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{114,17,64,51,-42,-19}, 34))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{28,-71,-6,59,-104,-123,-109,116,80,42}, 60))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-63,-112,-125,-90,93,12}, 114) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{119,39,11,-31,-49,-30,-77,101,108,74,50,14,-2,-34,-8}, 39)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-22,-7,-76,95,102}, 155));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{37,-52,-6,-112,-36,63,30}, 118), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        View btnRefresh = vectorHeaderBtn(VectorIcons.ICON_REFRESH, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd(com.pp.gossiphub.Guard.d(new byte[]{106,30,61,-55,-28,-114}, 43)));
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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{100,41,11,-22,-58,-95,-107,105,113,89,125,8,-12,-102}, 39) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{53,20,119}, 27));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-103,105,93,32}, 190)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{4,15,-5,-41,-13,-77,125,92}, 87)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{108,6,34,-44,-30,-99}, 41));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{6,102,69}, 55), com.pp.gossiphub.Guard.d(new byte[]{22,114,81}, 35), com.pp.gossiphub.Guard.d(new byte[]{23,116,85}, 46), com.pp.gossiphub.Guard.d(new byte[]{-7,-33,57,24}, 203), com.pp.gossiphub.Guard.d(new byte[]{-7,-37,58,25}, 204), com.pp.gossiphub.Guard.d(new byte[]{-107,-13,-46,49,16}, 164) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{82,66,33,28,-10,-114,-120,-126,110,88,46,17}, 19)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-113,-89,87,101,115}, 195).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{39,-17,-33,-83,-117,38,72,49,16,-10,-127,-94,-70,-34,124,72,123,22,-4,-39,-92,-126,53,5,114}, 107)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{100,46,43,27,-17,-100,-70,-38,111,89,59,31,-15,-108,-97,-105,103,85,35,78,-91,-99,-21,-57,41}, 33) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{91,84,44,83,-34,-57,-2,-49}, 22) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{-109,-69,-97,48}, 179) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{104,53,76}, 36) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{-11,-112,124,87,34,30,-88,-38,-19,-119,115,67,58,28,-89,68,69,70,35,112,32,14,24,-5,-121,-4,-73,108,23,120,70,-74,-104,-12}, 213) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{93,-13,-43,-74,-128,56,80,57,16,-25,-109,-89,-127,48,91,33,77,-64,-35,-28}, 125) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-32,-105,-91,79,99,11,59,-55,-25,-74}, 179) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{41,-36,-22,-127,-77}, 122).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{123,51,8,-2,-56,-7,-55,55,27,117,77,-86,-117,-24,-55,54,23}, 62)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{114,56,1,-15,-63,-14,-94,117,93,56,8,-84,-24,-91,-128,102,7,48,4,-24,-42,-89,-63,40,46,30,112,92,-94,-125,-32,-63,46,15,108,93}, 55));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-7,-38,-89,-121,123,95,55,79,-35,-56,-66,-99,111,9,110,71,-60,-54,-91,-111,102,1,3,48,23,-13,-49,-11,-44,55}, 119));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{77,120,14,45,-33,-26,-102,-72,89,102,0,15}, 30) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-19,-116,-91}, 170).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{82,120,16,38,-44,-21}, 23).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{3,38,-49}, 68).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-115,-75,65,124}, 138).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-124,106,1,54,62,18,-24,-39,-5,-46}, 165) + qv + com.pp.gossiphub.Guard.d(new byte[]{-116,-28,-126,114,81,44,54,27,-7,-100,57,122,-69,24,3,31,-27,-114,-13,-50,44,16,123,94,-67,-116,-94,-103,41,91,38,0,-32,-41,-73,-62,96,78,75,55,80,-2,-38,-76}, 165));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-40,-17,-99,-108}, 139) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-25,-117,-91}, 155) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{97,9,61,-49,-27}, 45).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-106,-68,93,98,4,48,-49,-31,-128,-105}, 212) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{64,119,3,38,-54}, 19).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-109,-90,86,119,11,53,-13}, 213) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-22,-123,-88,-96,87,99,6,42}, 150));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-127,-76,64,97,25,39,-3}, 199) + sv + com.pp.gossiphub.Guard.d(new byte[]{92,14,34,46,-39,-23,-116,-68}, 32));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-15,-124,-80,81,105,23,13}, 183) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-42,-7,-108}, 170) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{50,-63,-9,-108,-86,74,82}, 116) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{10,-92,-56}, 118) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{-18,-84,-98,127,93,98,87,-48,-44,-89,-121}, 189)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-58,-6,-33,-87,-119,105,95,42,88,-48,-61,-68,-112,118}, 128)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-113,10,59,-22,-85,105,68,45}, 109));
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
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-94,-108,126,15,30,61,-84,-25,-126,-71,40,70,54,21,-92,-41,-83,-63,99,112,80,41,21,-11,-49,-68,-42}, 179));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{112,46,24,-14,-101,-118,-87,56,123,30,37}, 63), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-64,-50,-82,-109,-102}, 131), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{124,26,34,-36,-12,-117,-68,92,104,18,36,-44}, 47));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{94,75,41,19,-74,-4,-80,-118,114,22,38,0,-4,-62,-95,-107,107}, 31)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-116,-103,127,69,100,44,-11,-49,-77,-127,35,81,53,15,15,-18,-40,-72}, 205)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{61,-18,-50,-74,-43,67,87,37,84,-32,-58,-66,-128,127,75,41}, 124) : com.pp.gossiphub.Guard.d(new byte[]{15,36,-84,-22,-65,-99,103,7,22,9,-27,-38,-30,-110,116,112,78,45,25,-1}, 78)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{126,43,9,-13,-106,-100,-112,106,82,118,58,-38,-109,48,113,-78,15,26,12,-4,-117,-88,-100,106,69,42,0,-92,-41,-83,-63,115,107,81,45}, 63)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{95,72,40,20,-73,-3,-86,-98,96,80,116,60,-36,-111,50,111,-84,13,24,10,-6,-119,-86,-110,100,71,40,6,-94,-43,-81,-1,-115,105,83,43}, 30)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{38,-13,-47,-85,-50,86,64,48,127,49,-45,-100,57,122,-69,24,3,23,-27,-108,-79,-121,115,82,35,11,-83,-40,-92,-54,122,92,40,22}, 103) : com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-13,-67,95,16,-83,-18,47,-116,-97,-117,121,8,37,19,-25,-58,-81,-121,33,84,80,126,14,-24,-44,-86}, 149)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{66,64,42,11,-23,-106,-21,-71,104,78,34}, 17);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{25,25,-19,-62,-94,-33,36,119,55,19,-30,-16}, 74);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{40,-22,-36,-67,-109,44,21,18,18,-31,-59}, 123);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{14,57,-49,-27,-118,-88,82,115,17,8}, 93) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{116,91}, 84) + ms + com.pp.gossiphub.Guard.d(new byte[]{115,78,117}, 30));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{111,24,56,-60,-2,-120,-72,123}, 46) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-56,-35,-77,-119,40,98,42,16,-28,-128,-16,-112}, 137)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-6,-81,-115,119,26,16,28,-26,-42}, 187)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-77,-42,94,75,49,1,-13,-107,-101,-67}, 127)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{92,73,47,21,-76,-4,-91,-97,99,81}, 29)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-106,-125,97,91,126,38,-16,-64,-17,-95,67}, 215)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-128,-107,-117,113,16,8,26,-22}, 193)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{51,-40,-112,-128,-96}, 114)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-55,-65,-1,-88,-120,116,26,9,20,-10,-49}, 97)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-126,-66,64,122,30,17,-68,-41,-6,-107,56,91,118}, 210));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{2,62,-64,-6,-98,-111}, 82) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-28,-46,-72,-109,119,95,119,26,-4,-62,-74,-46,118,81,34,11,-83,-56,-86,-98,104,6,105,72}, 126));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-11,-122,-90,94,111,9,39,-61,-24}, 180));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-12,-35,-94,-125,102,94,37,13,-7,-56,-90,-102}, 147).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{84,42,7,-24,-57,-75,-120,-106,106}, 38).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-20,-58,-84,-125,120,73,59,29,-18,-43,-96,-106}, 143).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-87,-101,113,87,50,10,-23,-54,-84,-124,114}, 202).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-93,-121,98,70,43}, 171).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-4,-59,-73,-110,123,93,54,30,-25,-63}, 152).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-43,-96,-106,-102,118,82,48,31}, 162).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{127,73,59,3,-31,-42,-65,-104}, 28).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{87,35,11,-29,-42,-85,-113,102,109,81,46,8}, 39).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-79,-106,98,66,53,14,-22,-60,-70,-114,120}, 181).equals(gid) || isDeepSeaDiverMode()) iv.setImageResource(R.drawable.ic_g_ds);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-100}, 141);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-122,-26,-59,36,3}, 183);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{38,7}, 31);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{23,113}, 37);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{73,64,54,20,-74,-12,-72,-97}, 26)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{117,82,-77}, 76);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-104,-9,-42,53}, 137);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{38,7,100}, 31);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{2,122}, 48);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{58,-15,-55,-91,-59,69,79,46}, 105)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-10,-41,52}, 207);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-121,-27,-60,35,2,97}, 182);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{34,6,101,68}, 23);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-68,-104}, 142);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{3,22,-32,-50,-20,-86,102,69}, 80)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-117,-24}, 178);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{68,-96,-97,-2,-35}, 113);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{110,78,-86}, 92);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-26,-58}, 212);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-28,-81,-101,119,19,19,29,-4}, 183)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-115,-92}, 131));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{31,124}, 38);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-126,-26,-59,36,3}, 183);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32,-33}, 146);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-31,-57}, 211);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{31,18,-28,-54,-24,-90,106,73}, 76)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-115,-22}, 180);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{25,123,90,-71,-104}, 44);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{15,109,76,-85}, 62);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{76,-88}, 126);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{73,64,54,20,-74,-12,-72,-97}, 26)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{121,18,48,-33}, 62));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{84,-75}, 109);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126,-31,-64}, 116);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{77,-85,-118,-23}, 124);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{22,118}, 36);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,105,41,-21,-54}, 205)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-66,-97}, 135);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-111,-13,-46,49,16}, 164);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{0,96,95,-66}, 49);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-13,-43}, 193);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-117,-114,120,86,116,50,-2,-35}, 216)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{22,116,83}, 37);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{78,-86,-119,-24,-57}, 123);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{84,79,-82}, 96);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-89,-127}, 149);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{116,84,-77,-110,-15}, 69);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{11,14,-8,-42,-12,-78,126,93}, 88)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{124,22,50,-60,-14,-115}, 57));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{26,126,93}, 47);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-90,-122,-27,-60,35,2}, 151);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{105,75,-86,-119}, 92);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{20,112}, 38);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-31,-88,-98,108,14,12,0,-25}, 178)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-113,-124,100,71,45,4,-14,-52,-86,-124,34,85,47,127}, 204) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{92,-65,-98}, 114));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-121,-75,67}, 147).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-8,-40}, 201), com.pp.gossiphub.Guard.d(new byte[]{10,98}, 56), com.pp.gossiphub.Guard.d(new byte[]{115,85}, 70), com.pp.gossiphub.Guard.d(new byte[]{-3,-36}, 202), com.pp.gossiphub.Guard.d(new byte[]{109,67}, 84), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-31}, 181), com.pp.gossiphub.Guard.d(new byte[]{71,-90}, 116), com.pp.gossiphub.Guard.d(new byte[]{-91,-121}, 147), com.pp.gossiphub.Guard.d(new byte[]{-103,-9,-42}, 168), com.pp.gossiphub.Guard.d(new byte[]{119,87,-79}, 70), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-59,36,3}, 214), com.pp.gossiphub.Guard.d(new byte[]{-100,-8,-41,54}, 169), com.pp.gossiphub.Guard.d(new byte[]{83,-75,-81,-114,-19}, 97), com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96,-97,-2}, 51), com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-1,-34,61,28}, 145), com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-20,-53,42,9,104}, 158) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{68,-92}, 117), com.pp.gossiphub.Guard.d(new byte[]{-114,-18}, 188), com.pp.gossiphub.Guard.d(new byte[]{-92,-128}, 145), com.pp.gossiphub.Guard.d(new byte[]{113,94}, 72), com.pp.gossiphub.Guard.d(new byte[]{-114,-18,-54}, 188), com.pp.gossiphub.Guard.d(new byte[]{110,79,-84}, 87) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{100,13,45,-60}, 35).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32,31}, 210), com.pp.gossiphub.Guard.d(new byte[]{93,-73,-106,-11}, 104), com.pp.gossiphub.Guard.d(new byte[]{127,89,-69,-102,-7}, 77), com.pp.gossiphub.Guard.d(new byte[]{98,66,-95,-128,-1,-34}, 83), com.pp.gossiphub.Guard.d(new byte[]{-87,-117,-22,-55,40,7}, 156), com.pp.gossiphub.Guard.d(new byte[]{-106,-9,-44,53,18,115}, 175) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{105,5,47,-37,-17,-98}, 44).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{41,7,102}, 24), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-22}, 156), com.pp.gossiphub.Guard.d(new byte[]{106,78,-83}, 95), com.pp.gossiphub.Guard.d(new byte[]{104,73,-74}, 81), com.pp.gossiphub.Guard.d(new byte[]{94,-70,-103,-8}, 107), com.pp.gossiphub.Guard.d(new byte[]{-98,-1,-36,61}, 167) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-12,-45}, 165), com.pp.gossiphub.Guard.d(new byte[]{-14,-42,53}, 199), com.pp.gossiphub.Guard.d(new byte[]{17,15,110,77}, 32), com.pp.gossiphub.Guard.d(new byte[]{-106,-14,-47,48}, 163), com.pp.gossiphub.Guard.d(new byte[]{-108,-16,-44,51,18}, 166), com.pp.gossiphub.Guard.d(new byte[]{-94,-125,-32,-63,46}, 155) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-15,-45,50,17}, 196), com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-53,42,9}, 189), com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-22,-55,40,7}, 156), com.pp.gossiphub.Guard.d(new byte[]{104,76,-85,-118,-23,-56}, 93), com.pp.gossiphub.Guard.d(new byte[]{11,105,72,-89,-122,-27,-60}, 58), com.pp.gossiphub.Guard.d(new byte[]{-116,-19,-54,43,8,105,86}, 181) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-111,-67,87,99,23,54}, 212).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,8}, 25), com.pp.gossiphub.Guard.d(new byte[]{44,12,107}, 29), com.pp.gossiphub.Guard.d(new byte[]{-26,-58,34}, 212), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{-90,-121,-28}, 159), com.pp.gossiphub.Guard.d(new byte[]{-115,-22,-53,40}, 180) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32}, 210), com.pp.gossiphub.Guard.d(new byte[]{34,6,101}, 23), com.pp.gossiphub.Guard.d(new byte[]{-8,-40,55,22}, 201), com.pp.gossiphub.Guard.d(new byte[]{76,-88,-121,-26}, 121), com.pp.gossiphub.Guard.d(new byte[]{4,96,68,-93,-126}, 54), com.pp.gossiphub.Guard.d(new byte[]{90,-70,-103,-8,-41,54}, 107) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-94,-126,-31,-64}, 147), com.pp.gossiphub.Guard.d(new byte[]{-16,-44,51,18}, 197), com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-28,-61,34}, 150), com.pp.gossiphub.Guard.d(new byte[]{108,76,-85,-118,-23,-56}, 93), com.pp.gossiphub.Guard.d(new byte[]{-83,-121,-26,-59,36,3}, 152), com.pp.gossiphub.Guard.d(new byte[]{-90,-121,-28,-59,34,3}, 159) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{44,-58,-30,-108,-94,93}, 105).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{84,-79}, 101), com.pp.gossiphub.Guard.d(new byte[]{5,127}, 48), com.pp.gossiphub.Guard.d(new byte[]{125,90}, 68), com.pp.gossiphub.Guard.d(new byte[]{99,69,-65}, 81), com.pp.gossiphub.Guard.d(new byte[]{-1,-36,61}, 198) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{89,-65}, 107), com.pp.gossiphub.Guard.d(new byte[]{-72,-104,-9}, 137), com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-9}, 137), com.pp.gossiphub.Guard.d(new byte[]{86,-78,-111}, 99), com.pp.gossiphub.Guard.d(new byte[]{115,81,-80,-81}, 66), com.pp.gossiphub.Guard.d(new byte[]{-125,-32,-63,46}, 186) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-100,-4,-37,58}, 173), com.pp.gossiphub.Guard.d(new byte[]{108,72,-89,-122}, 89), com.pp.gossiphub.Guard.d(new byte[]{-110,-118,-18,-51,44}, 160), com.pp.gossiphub.Guard.d(new byte[]{-95,-97,-2,-35,60,27}, 144), com.pp.gossiphub.Guard.d(new byte[]{-10,-46,49,16,15,110}, 195), com.pp.gossiphub.Guard.d(new byte[]{3,96,65,-82,-113,-20}, 58) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{15,39,-51,-11,-127,-68}, 74).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{124,92}, 77), com.pp.gossiphub.Guard.d(new byte[]{42,2}, 24), com.pp.gossiphub.Guard.d(new byte[]{-67,-105}, 136), com.pp.gossiphub.Guard.d(new byte[]{-83,-118}, 148), com.pp.gossiphub.Guard.d(new byte[]{-124,-32,-60}, 182), com.pp.gossiphub.Guard.d(new byte[]{121,102,71}, 64) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-14,-47}, 163), com.pp.gossiphub.Guard.d(new byte[]{65,-93,-126}, 116), com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113}, 98), com.pp.gossiphub.Guard.d(new byte[]{-9,-47,48,47}, 194), com.pp.gossiphub.Guard.d(new byte[]{89,-65,-103,-8,-41}, 107), com.pp.gossiphub.Guard.d(new byte[]{-125,-31,-64,63,30,125}, 178) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{3,97,64,-65}, 50), com.pp.gossiphub.Guard.d(new byte[]{106,78,-83,-116}, 95), com.pp.gossiphub.Guard.d(new byte[]{112,84,-80,-81,-114}, 66), com.pp.gossiphub.Guard.d(new byte[]{-118,-22,-55,40,7,102}, 187), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96,-97}, 20), com.pp.gossiphub.Guard.d(new byte[]{-109,-16,-47,62,31,124}, 170) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{108,6,34,-44,-30,-99}, 41).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{13,107}, 60), com.pp.gossiphub.Guard.d(new byte[]{-119,-17}, 187), com.pp.gossiphub.Guard.d(new byte[]{-122,-30}, 179), com.pp.gossiphub.Guard.d(new byte[]{47,12}, 22), com.pp.gossiphub.Guard.d(new byte[]{1,103,65}, 51), com.pp.gossiphub.Guard.d(new byte[]{122,91,-72}, 67) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34}, 176), com.pp.gossiphub.Guard.d(new byte[]{-29,-59,36}, 214), com.pp.gossiphub.Guard.d(new byte[]{97,95,-66,-99}, 80), com.pp.gossiphub.Guard.d(new byte[]{119,81,-80,-81}, 66), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-125,-30,-63}, 117), com.pp.gossiphub.Guard.d(new byte[]{-89,-123,-28,-61,34,1}, 150) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-104,-73}, 150).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,-69,-102,-7}, 108), com.pp.gossiphub.Guard.d(new byte[]{-6,-34,61,28}, 207), com.pp.gossiphub.Guard.d(new byte[]{24,124,88,-73,-106}, 42), com.pp.gossiphub.Guard.d(new byte[]{44,12,107,74,-87,-120}, 29), com.pp.gossiphub.Guard.d(new byte[]{-126,-26,-59,36,3,98}, 183), com.pp.gossiphub.Guard.d(new byte[]{20,117,82,-77,-112,-15}, 45) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-115,-75,65,124}, 138).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{3,97}, 50), com.pp.gossiphub.Guard.d(new byte[]{36,0}, 22), com.pp.gossiphub.Guard.d(new byte[]{76,-88}, 121), com.pp.gossiphub.Guard.d(new byte[]{84,-75}, 109), com.pp.gossiphub.Guard.d(new byte[]{79,-87,-117}, 125), com.pp.gossiphub.Guard.d(new byte[]{74,-85,-120}, 115) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97}, 113), com.pp.gossiphub.Guard.d(new byte[]{-117,-19,-52}, 190), com.pp.gossiphub.Guard.d(new byte[]{8,104,71,-90}, 57), com.pp.gossiphub.Guard.d(new byte[]{17,115,82,-79}, 36), com.pp.gossiphub.Guard.d(new byte[]{-9,-47,51,18,113}, 197), com.pp.gossiphub.Guard.d(new byte[]{-7,-41,54,21,116,83}, 200) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-43,-32,-106,-75,71}, 134).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{111,73,-88}, 90), com.pp.gossiphub.Guard.d(new byte[]{-73,-107,-12,-45}, 134), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-51,44}, 191), com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-32,-33,62}, 146), com.pp.gossiphub.Guard.d(new byte[]{8,108,75,-86,-119}, 61), com.pp.gossiphub.Guard.d(new byte[]{44,12,107,74,-87,-120}, 29) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{21,62,-36,-21}, 82).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-59,36,3}, 214), com.pp.gossiphub.Guard.d(new byte[]{-13,-43,52,19}, 198), com.pp.gossiphub.Guard.d(new byte[]{-8,-36,56,23,118}, 202), com.pp.gossiphub.Guard.d(new byte[]{64,-96,-97,-2,-35,60}, 113), com.pp.gossiphub.Guard.d(new byte[]{71,-95,-128,-1,-34,61}, 114), com.pp.gossiphub.Guard.d(new byte[]{110,78,-83,-116,-21,-54,41}, 95) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46}, 97).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{76,-89,-122}, 120), com.pp.gossiphub.Guard.d(new byte[]{-99,-5,-38,57}, 172), com.pp.gossiphub.Guard.d(new byte[]{27,121,88,-73,-106}, 42), com.pp.gossiphub.Guard.d(new byte[]{-120,-24,-57,38,5,100}, 185), com.pp.gossiphub.Guard.d(new byte[]{9,107,74,-87,-120,-25}, 60), com.pp.gossiphub.Guard.d(new byte[]{-74,-106,-11,-44,51,18,113}, 135) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{75,-87,-120}, 122), com.pp.gossiphub.Guard.d(new byte[]{125,93,-68}, 78), com.pp.gossiphub.Guard.d(new byte[]{97,67,-94}, 84), com.pp.gossiphub.Guard.d(new byte[]{85,-78,-109}, 108), com.pp.gossiphub.Guard.d(new byte[]{93,-73,-106,-11}, 104), com.pp.gossiphub.Guard.d(new byte[]{-121,-27,-60,35,2}, 182) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{-26,-113,-109,-70}, 161).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-103}, 150).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{54,-36,-18,-110,-70}, 122).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{55,-58,-16,-105,-91}, 100).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{0,41,-55,-32}, 71).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{106,0,50,-58,-18}, 38).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{72,127,11,46,-46}, 27).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-115,-79,67,105}, 169).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-59,-55,-5,-111,-36,51,119,24,32,-73}, 97) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-128,-102,127,93,50,27,-81,-30,-69,-62}, 213)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-18,-125,-94,68,122}, 173));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-111,-97,126,65,53,75,-55,-58,-95,-119,117}, 208)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{73,117,26,51,-46,-30,-122,-44,60,18,16,61,-62,-31}, 27));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-110,-126,97,92,54,78,-33,-61,-88,-127,108,92,52}, 211)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{21,62,-36,-21}, 82).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{122,23,62,-40,-26,-12,-36,50,114,17,60,-58}, 57));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{102,54,21,-24,-38,-30,-94,111,118,80,46}, 39)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{43,-61,-23,-103,-83,80}, 110).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-24,-104,-87,71,10,5,45,-47,-29,-119}, 174));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{42,-6,-39,-92,-98,38,99,49,6,-18}, 107)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-99,-94,68,15,97,77,-33,-24,-123,-69,77}, 148));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-25,-75,-108,111,91,97,34,16,-15,-50,-88}, 166)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{95,120,26,49}, 24).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{92,121,1,43,-33,-116,-120,-91,64,102,20}, 17));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-21,-71,-104,107,95,101,39,-20,-53,-81,-109}, 170)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-52,-26,-126,-76,66,125}, 137).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-99,-90,85,125,110,62,-39,-7,-115,-84}, 179));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{113,63,30,-31,-43,-21,-71,124,90,32,3}, 48)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{36,-44,-4,-108,-73,77,1,7,26,51,-50}, 103));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-45,-63,-96,-125,119,13,11,14,-25,-38}, 146)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-17,-120,-86,65}, 168).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-21,-118,-84,82}, 133));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,46,13,-16,-62,-6,-70,119,94,56,6}, 63)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{104,2,46,-40,-18,-111}, 45).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-62,-28,-102,-56,40,6,9,45,-43,-25,-110}, 108));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{94,78,45,16,-30,-102,-107,-111,97,83,38}, 31)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{27,55,-40,-27,-127,-79,65,97}, 89));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-122,-106,117,72,58,66,-61,-49,-48,-83,-119,121,73,41}, 199)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-19,-122,-92,67}, 170).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{19,32,-57,-29,-97}, 80));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-90,-112,40,100,41,12,-22,-48}, 109)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-29,-117,-95,81,101,24}, 166).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{97,5,49,-62,-25,-125,-83}, 50));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-78,-115,121,63,109,41,29,-10,-45,-73,-103}, 132)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-26,-113,-78}, 132));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{62,-18,-51,-80,-126,58,126,61,26,-27}, 127)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-31,-118,-88,71}, 166).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{112,25,57,-48,-109,-3,-47,83,96,7,35,-33}, 55));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-17,-50,-79,-123,59,121,54,17,-7,-59}, 128)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-30,-114,-72,78,113}, 141).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{6,44,-60,-14,-8,-121}, 67));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{53,-29,-62,-67,-119,47,107,35,9,-7,-51,-80}, 116)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{27,62,-41,-22}, 92));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,102,80,104,32,-29,-56,-73}, 173)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{95,116,19,55,-53}, 28));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-46,-92,-36,88,85,48,22,-28}, 97)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-113,-84,79,63,17,125,57,-43,-1,-117,-65,78}, 163));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,70,48,72,-58,-53,-88,-117}, 205)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-122,-81,82}, 164));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{34,-14,-47,-84,-90,-34,90,89,54,9}, 99)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-109,-68,94,117}, 212).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-9,-109,-81}, 128));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{30,14,-19,-48,-94,-38,90,87,62,24,-26}, 95)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-1,-107,-67,73,116,108,68,-86,-21,-121,-88,85,113}, 146));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-8,-88,-121,122,76,116,54,-4,-44,-94,-120,119}, 185)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46,-19}, 97));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{39,-11,-44,-81,-101,33,103,90,51,14}, 102)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{10,35,-57,-18}, 77).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{88,117,16,54,-60}, 27));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-90,-112,40,100,41,12,-22,-48}, 109)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{105,5,47,-37,-17,-98}, 44).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{1,53,-43,-20,-113,-89,40,8,102,32,-54,-26,-112,-90,89}, 78));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{39,-11,-44,-81,-101,33,111,71,39,26,-7,-43}, 102)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{62,-35,-6,-123}, 121));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-94,-99,105,15,9,8,-31,-40}, 148)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-115,-90,68,99}, 202).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{15,36,-61,-25,-101}, 76));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-4,-84,-117,118,64,120,52,-7,-36,-70,-128}, 189)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{45,-40,-18,-115,-65}, 126).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{0,55,-61,-26,-118,-50,43,12,9,37,-56,-6,-125,-58,70,107,10,44,-95,-30,-16,-111,-82,72}, 83));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{1,47,14,-15,-59,-5,-87,124,74,33,19}, 64)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{84,119,28}, 19).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122,-71,41,0,20,39,-61,-31,-29,-34,60,20,15,110,84}, 141));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-77,-114,120,0,120,59,16,-17}, 133)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-27,-113,-69,79,126,102,77,-41,-30,-124,-92,32,35,3,110,76,-85,-109}, 140));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{105,55,22,-23,-35,-29,-89,111,69,77,57,4}, 40)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-5,-109,-93,81,127}, 183).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-86,-100,108}, 172) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{109,41,29,-4,-33}, 62) : com.pp.gossiphub.Guard.d(new byte[]{3,11,-5,-55,-89}, 79));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{11,8,-17,-53,-73}, 72) : com.pp.gossiphub.Guard.d(new byte[]{25,5,-22,-61,-94,-110,118}, 75);
            color = com.pp.gossiphub.Guard.d(new byte[]{42,-61,-25,-114}, 109).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{44,-59,-27,-116}, 107).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{97,46,9,17,-19}, 34); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-116,-90,66,116,2,61}, 201).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{101,55,4,-20}, 35); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-51,-63,-94,-97,127}, 143); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{80,121,25,48}, 23).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125}, 146); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-102,-84,90,101}, 161).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{44,-21,-49,-69,-98}, 127); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-54,-55,-90,-103}, 141); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-14,-103}, 128).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-45,-64,-89,-125,127}, 144); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-55,-27,-113,-69,79,126}, 140).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{103,63,27,-25,-109,-3,-47,92,70,56,8,-1}, 55); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{103,43,12,-15,-43,-91,-83,-115}, 37); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-5,-108,-74,93}, 188).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-128,-115,104,78,76}, 195); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{51,-37,-15,-127,-75,72}, 118).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-106,-112,98,79,40,14,30}, 197); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{41,-24,-63,-72}, 110); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{56,-47,-15,-104}, 127).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{97,46,9,17,-19}, 34); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{60,-42,-14,-124,-78,77}, 121).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{60,-10,-46,-92,-110,109}, 121); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-126,-127,110,81}, 197); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-127,105,85}, 170); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-80,70,116,11}, 183).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{11,4,-27,-56,-26,-54,36,102,44,4,-14,-8,-57}, 74); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-97,-110,123,70}, 216); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{124,21,53,-36}, 59).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-108,-103,124,90,32}, 215); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-52,-26,-126,-76,66,125}, 137).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-51,-55,-93,-105,99,90,98,78,-96,-35,-47,-78,-113,111}, 136); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-115,-116,101,84}, 202); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{9,34,-64,-17}, 78).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{13,2,-27,-59,-71}, 78); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{32,-54,-26,-112,-90,89}, 101).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-118,-100,122,69,36,14,95,-79,-99,-103,-107,127,75,63,14}, 197); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-19,-84,-123,116}, 170); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-113,-88,74,97}, 200).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58}, 57); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{121,12,58,-47,-29}, 42).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{123,34,20,-13,-63,-29,-95,110,73,81}, 40); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{110,13,42}, 41).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{39,26,-13,-50}, 96); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{28,22,-14,-60,-78,-115}, 89); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{43,-60,-26,-115}, 108).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{27,24,-1,-37,-89}, 88); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{107,14,39}, 44).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-27,-92,-115,-116}, 162); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-30,-88,-128,118,68,59}, 167); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{12,37,-59,-20}, 75), com.pp.gossiphub.Guard.d(new byte[]{96,45,8,-18,-20}, 35) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{16,51,-40}, 87), com.pp.gossiphub.Guard.d(new byte[]{-124,-102,119,88,55,5,-29}, 214) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{62,-44,-26,-118,-94}, 114), com.pp.gossiphub.Guard.d(new byte[]{-8,-66,-120,111,66}, 171) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129), com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117}, 138) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-119,-91,79,123,15,62}, 204), com.pp.gossiphub.Guard.d(new byte[]{-39,-53,-72,-112}, 159) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50), com.pp.gossiphub.Guard.d(new byte[]{62,-12,-43,-86,-116}, 124) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{120,22,36,-44,-4}, 52), com.pp.gossiphub.Guard.d(new byte[]{-35,-43,-71,-117,97}, 145) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-113,-88,74,97}, 200), com.pp.gossiphub.Guard.d(new byte[]{93,82,53,21,-23}, 30) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-49,-25,-115,-75,65,124}, 138), com.pp.gossiphub.Guard.d(new byte[]{75,66,36,18,-15}, 24) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,1,46}, 37), com.pp.gossiphub.Guard.d(new byte[]{46,-19,-54,-75}, 105) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{42,-64,-14,-122,-82}, 102), com.pp.gossiphub.Guard.d(new byte[]{-52,-6,-56,-72,-112}, 128) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{53,-34,-4,-117}, 114), com.pp.gossiphub.Guard.d(new byte[]{-7,-74,-111,121,69}, 186) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36), com.pp.gossiphub.Guard.d(new byte[]{112,86,48,14,-68,-108,-6,-75,113,65,51,6}, 32) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{92,127,20}, 27), com.pp.gossiphub.Guard.d(new byte[]{102,44,13,-14,-44,-38,-84,-114}, 36) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-51,-27,-23,-101,-79}, 129), com.pp.gossiphub.Guard.d(new byte[]{107,35,23,-14,-47}, 56) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{113,26,56,-41}, 54), com.pp.gossiphub.Guard.d(new byte[]{52,-7,-36,-70,-128}, 119) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{84,126,10,60,-54,-11}, 17), com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-75,-98,123,95,49}, 150) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-125,-90,79}, 196), com.pp.gossiphub.Guard.d(new byte[]{-119,-120,97,88}, 206) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{105,1,53,-57,-19}, 37), com.pp.gossiphub.Guard.d(new byte[]{12,10,-4,-37,-66}, 95) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,22,52,-45}, 58), com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63}, 208) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{13,41,-61,-9,-125,-70}, 72), com.pp.gossiphub.Guard.d(new byte[]{-48,-38,-74,-128,118,73}, 149) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-109}, 160), com.pp.gossiphub.Guard.d(new byte[]{-29,-90,-113,114}, 164) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-55,-31,-107,-89,77}, 133), com.pp.gossiphub.Guard.d(new byte[]{-43,-64,-74,-70}, 130) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39), com.pp.gossiphub.Guard.d(new byte[]{-47,-34,-71,-127,125}, 146) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,47,-59,-51,-7,-124}, 66), com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-90,-123,41,7,103,35,-21,-63,-79,-123,120}, 141) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-73,92}, 211), com.pp.gossiphub.Guard.d(new byte[]{-53,-50,-89,-102}, 140) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-9,-97,-81,93,123}, 187), com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-100,123,94}, 191) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{44,-59,-27,-116}, 107), com.pp.gossiphub.Guard.d(new byte[]{-26,-85,-118,108,82}, 165) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,51,-39,-23,-99,-96}, 94), com.pp.gossiphub.Guard.d(new byte[]{-52,-58,-94,-108,98,93,99,77,-95,-30,-48,-79,-114,104}, 137) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175), com.pp.gossiphub.Guard.d(new byte[]{-114,-115,106,85}, 201) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-85,89,119}, 191), com.pp.gossiphub.Guard.d(new byte[]{54,-16,-62,-91,-124}, 101) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,118,20,51}, 26), com.pp.gossiphub.Guard.d(new byte[]{89,86,49,25,-27}, 26) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{123,19,57,-55,-3,-128}, 62), com.pp.gossiphub.Guard.d(new byte[]{121,45,13,-12,-41,-65,-48,32,14,8,2,-18,-40,-82,-111}, 54) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{119,10,35}, 48), com.pp.gossiphub.Guard.d(new byte[]{-122,-123,-110,109}, 193) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-117,-93,83,97,15}, 199), com.pp.gossiphub.Guard.d(new byte[]{-27,-95,-107,116,87}, 182) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{12,38,-62,-12,-126,-67}, 73), com.pp.gossiphub.Guard.d(new byte[]{14,4,-20,-38,-96,-97}, 75) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-16,-110,-71}, 160), com.pp.gossiphub.Guard.d(new byte[]{0,13,-24,-50,-52}, 67) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-104,-65,77}, 140), com.pp.gossiphub.Guard.d(new byte[]{110,57,9,-20,-36,-8,-76,121,92,58}, 61) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175), com.pp.gossiphub.Guard.d(new byte[]{57,-8,-47,-88}, 126) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{83,123,11,57,-41}, 31), com.pp.gossiphub.Guard.d(new byte[]{101,45,17,-29,-55}, 41) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{126,23,59,-46}, 57), com.pp.gossiphub.Guard.d(new byte[]{16,29,-8,-34,-68}, 83) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{93,121,19,39,-45,-22}, 24), com.pp.gossiphub.Guard.d(new byte[]{114,56,16,-26,-44,-85}, 55) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-102}, 153), com.pp.gossiphub.Guard.d(new byte[]{-26,-91,-78,-115}, 161) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-21,-125,-77,65,111}, 167), com.pp.gossiphub.Guard.d(new byte[]{121,49,5,-9,-35}, 53) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{-8,-81,-123,109,68,50,0,-32}, 171));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-26,-76,-97,102,106,56,26,-15}, 123), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-68,-102,104,77,39,30,-31,-9,-81,-113,97,65,28,0,-12,-62,-35,-78,-104}, 207), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-57,-57,-87,-120,110,68,104,72,103,0,74,4,-91,-91,97,-128,-39,44,93,123,112,-6,-97,-49,-105,49,62,52,85,-94,17,-80,-55,18,77,106,85,-22,-114,-41,-121,32,50,36,69,-68,-63,-25,-64,94,125,27,113,-41,-7,-97,-4,86,117,18,127,18,-73,-114,-81,-56,61,-116,43,76,-106,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-41,-68,91,124,108,-8,-111,-26,-107,50,1,50,86,-105,15,-82,-53,39,75,108,86,-24,-127,-10,-123,35,36,-30,1,-90,-103,-34,-5,-60,123,28,117,24,-80,-79}, 143)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-19,-52,-124,-106,113,72,8,26,-4,-41}, 157), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-10,-46,-72,-99,125,109,37,21,-29,-53,-86,-98,106,71}, 151), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-97,123}, 209))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{11,-10,-43,-80,-84,-60,50,19,47,84,-12,-35,-8}, 99))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{2,-3,-36,-73,-107,63,11,108,22,-81,-51,-38,-15}, 106).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-34,-1,-80,-102,121,82,53,24,-8,-48,-83,-58,38}, 158);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{-24,-21,-54,-83,-113,33,21,118,12,-71,-37,-80,-37}, 128) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{57,5,-3,-55,-77,-113,106,74}, 75), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-61,-65,-101,111,89,37,4,-28,-16}, 177), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{107,84,55,25,-15,-21}, 24), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{39,16,-13,-35,-75,-74}, 84), 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-63,-67,-123,113,91,39,2,-30,-14}, 179), 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-47,-94,-127,-109,123,101}, 162), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{106,91,54,26,-16,-19}, 25), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-98,-102,-119,114,94,60}, 190)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-21,-82,-104,118,20,18,30,-3}, 184),
                com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-119,104,64,39,23,-15,-127,-76,-80,-34}, 169) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{57,84,62,0,-16,-108,-127,-77,92,16,105,78,-22,-51,-90,-113,41,91,38,16,-32,-41,-29,-125,116,84,80,51,28,-24,-46,-71,-104,116,91,47,85,118,51,70,-47,106,74,60,2,-84,-58,-85,-121,125,70,42,69,-9,-64,-93,-113,32,113,91,56,24,-2,-34,-9}, 25));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{4,9,-20,-54,-80,-62,39,0,109,49,30,-9,-34,-82,-118}, 71),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-91,-120,97,9,11,8,-17,-53,-73,-61,109,83,96,13,17,-2,-41,-66,-114,106,24,49,4,-6,-39,-13,-122,121,85,111,10,-1,-61,-69,-114,102,95,41,74,-91,-63,-83,-106,100,82,31,63,19,-27,-101,-84,-104,116,66,51,85,-11,-35,-74,-47,100,78,62,77,-51,-37,-70,-123,113,7,41,23,-92,-17,-83,-126,107,63,104,60,16,-18,-33,-9}, 173));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{65,69,49,8,-21,-115,-114,-110,122,72,59,20,-90,-115,-119,-126,122,1,12,41,80,-67,-114,-18,-54,48}, 18),
                    com.pp.gossiphub.Guard.d(new byte[]{110,57,23,-1,-38,-84,-41,69,65,53,20,-9,-111,-74,-99,97,64,108,31,-30,-52,-24,-125,116,74,52,7,-19,-42,-82,-13,-34,120,82,47,31,-21,-104,-93,-105,103,83,54,6,-79,-61,-69,-113,106,73,107,66,-72,-123,-11,-45,53,13,99,3,-17,-60,-97,-86,-100,108,27,15,23,-12,-40,-75,-98,52,127,36,95}, 61));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-33,-56,-88,-108,55,127,49,5,-13,-107,-14,-45,65,65,53,10,-22}, 158),
                    com.pp.gossiphub.Guard.d(new byte[]{6,16,-32,-113,-113,-104,120,68,103,47,-31,-43,-93,-59,112,76,98,18,-12,-2,-52,-87,-36,105,91,41,17,-13,-106,-76,-127,103,93,113,22,-26,-36,-88,-62,43,126,40,24,-89,-11,-75,-127,102,70,97,20,16,-66,-50,-85,-110,110,90,48,87,-59,-44,-78,-106,50,25,103,93,-66,-64,-65,-62,42,6,104,33,-25,-42,-80,-61,42,21,114,111,19,-18,-107,-5,-43,57,108,34,4,-9,-37,-13,-38,32,8,127,3,-2,-123,-27}, 82));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{25,22,-15,-39,-91,-39,52,117,39,20,-4,-113,-24,-51,78,68,37,26,-4}, 90),
                    com.pp.gossiphub.Guard.d(new byte[]{-110,-104,96,65,62,9,-85,-23,-90,-127,105,85,105,68,-59,-41,-92,-116,-33,113,79,124,57,-11,-42,-85,-125,54,83,38,28,-1,-111,-92,-121,107,13,40,25,-27,-39,-84,-120,113,75,100,2,-20,-59,-32,-85,-97,109,28,26,10,-23,-44,-82,-42,122,70,115,62,-2,-45,-92,-50,91,77,39,31,-20,-120,-95,-119,119,4,42,12,-25,-55,-47,-73,-119,121,27,50,22,-12,-45,-8}, 209));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{115,59,11,-7,-41,-6,-69,97,71,55,6,-25,-109,-6,-68,113,87,110,33,-6,-123,-22,-40,56,23,111}, 63),
                    com.pp.gossiphub.Guard.d(new byte[]{-123,-112,120,86,49,5,-80,-29,-85,-101,105,71,102,73,-19,-55,-78,-128,118,3,54,0,-14,-8,-37,-87,-36,119,95,47,29,-5,-106,-3,-59,62,3,97,64,-90,-114,-84,-126,111,10,61,9,-9,-122,-112,-118,111,77,34,11,95,-46,-53,-14,-37,83,87,46,22,-6,-36,-80,-45,126,84,38,10,-30,-34,-20,-119,111,80,39,9,-30,-123,-11,-45,50,1,33,45,27,-67,-34,-73,-107,122,83,50,18,-69}, 214));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{8,29,-13,-55,-24,-96,113,75,55,5,95,-72,-99,-98,-108,117,74,44,87,-41,-39,-72}, 73),
                    com.pp.gossiphub.Guard.d(new byte[]{-111,-112,103,1,2,48,17,-18,-56,-5,-69,117,84,119,25,-5,-108,-97,-105,103,85,35,78,-32,-61,-81,-113,41,92,40,70,-9,-63,-91,-117,109,76,31,63,17,-16,-101,-87,-115,121,67,37,85,-11,-57,-14,-98,126,76,43,65,-84,-60,-72,-55,124,72,33,2,-24,-58,-30,-96,117,107,81,112,56,-23,-45,-81,-99,55,29,117,39,-29,-41,-76,-108,33}, 196));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{31,20,-13,-41,-85,-37,54,102,33,1,-11,-44,-16,-55,46,106,41,6,-7}, 92),
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-44,-65,-112,58,95,42,24,-5,-107,-96,-101,119,17,52,29,-31,-35,-88,-124,125,71,100,71,-29,-53,-80,-122,112,1,33,49,7,-67,-35,-74,-107,108,86,35,86,-6,-58,-13,-126,99,85,60,11,-7,-128,-21,-117,103,76,103,18,-28,-44,-29,-93,113,80,83,39,93,-13,-55,-6,-75,119,84,61,85,-62,-46,-66,-124,117,1}, 158));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{26,16,-30,-42,-66,-47,82,86,62,12,-1,-40,-22,-63,69,70,62,69,-56,-43,-20,-63,50,47,14,116}, 86),
                    com.pp.gossiphub.Guard.d(new byte[]{-99,-120,96,78,41,29,-88,-21,-93,-109,97,79,110,65,-27,-15,-54,-72,-114,59,86,60,14,-14,-38,-11,-36,34,31,99,64,-65,-121,-19,-115,101,78,105,28,-26,-42,-27,-79,109,78,46,3,20,-66,-15,-86,-43,58,108,54,4,-29,-59,-92,-100,96,69,53,11,-82,-59,-91,-116,98,9,36,2,-16,-64,-88,-112,34,64,50,58,94,-1,-48,-76,-103,114,93,51,86,-26,-43,-75,-105,125,73,97}, 206));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{126,43,9,-13,-106,-114,-104,104,23,112,85,-57,-61,-73,-108,116}, 63),
                    com.pp.gossiphub.Guard.d(new byte[]{4,14,-2,-115,-115,-98,126,70,101,51,-25,-43,-28,-105,109,1,33,42,10,-14,-47,-70,-114,124,24,35,23,-27,-57,-13,-109,127,84,111,29,-6,-59,-65,-119,97,8,20,7,-29,-63,-29,-51,33,102,94,45,9,-68,-108,-6,-83,109,69,52,26,-76,-64,-94,-108,117,75,110,12,-30,-46,-66,-128,101,66,104}, 80));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-66,-104,102,24,115,34,-8,-34,-68,-50,43,12,9,5,-26,-37,-77,-125,119,87}, 153),
                    com.pp.gossiphub.Guard.d(new byte[]{42,-16,-37,-68,-42,86,91,58,28,-30,-100,-17,-66,100,66,56,74,-90,-120,-117,-113,115,65,48,66,-18,-46,-97,-100,-110,115,72,46,28,-22,-60,-10,-109,102,92,63,81,-12,-35,-95,-99,104,68,61,7,-88,-127,-26,-111,101,83,98,32,-16,-17,-46,-92,-36,116,72,121,52,-8,-43,-66,-44,69,83,61,5,-22,-128}, 122));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-34,-40,-86,-115,108,8,5,31,-11,-59,-80,-111,33,8,114,63,5,-68,-9,-84,-41,56,5,99,69,-67}, 141),
                    com.pp.gossiphub.Guard.d(new byte[]{-44,-61,-87,-127,96,86,97,51,11,-1,-38,-71,-41,58,92,54,3,-13,-57,-12,-121,115,67,55,10,-6,-115,-65,-97,107,78,45,71,-82,-108,-23,-47,55,17,105,127,31,-13,-40,-5,-114,120,72,119,35,-5,-40,-68,-111,122,16,3,24,-93}, 135));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-116,-108,-66,-114,61,26,123,41,-23,-35,-78,-110}, 37),
                    com.pp.gossiphub.Guard.d(new byte[]{111,59,9,-72,-10,-93,-127,123,30,6,16,-32,-113,-70,-126,44,74,63,29,-25,-54,-89,-111,97,3,54,0,-16,-20,-98,-68,-110,127,26,42,15,-2,-62,-74,-100,51,97,48,22,-22,-114,-30,-52,77,75,58,28,-89,-119,-27,-80,118,80,35,15,95,-19,-51,-71,-98,126,25,57,25,-17,-63,-67,-98,119,31}, 59));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{98,47,54,16,-18,-112,-5,-87,109,89,58,31,-5,-43,-13,-44,49,119,42,3,-2}, 33),
                    com.pp.gossiphub.Guard.d(new byte[]{32,-26,-51,-90,-52,72,69,32,6,-12,-118,-27,-73,119,67,44,9,17,-1,-99,-77,-119,58,126,61,26,-27,-107,-78,-127,125,92,112,11,-4,-62,-68,-113,101,94,38,71,-96,-123,-80,-126,114,1,1,47,14,-15,-59,-5,-107,107,24,27,25,-10,-33,-13,-92,112,92,58,11,-93}, 112));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{70,64,50,21,-12,-112,-115,-105,125,77,56,25,-87,-128,-118,-121,125,4,15,20,-81,-128,-115,-21,-51,53}, 21),
                    com.pp.gossiphub.Guard.d(new byte[]{51,26,-14,-40,-65,-113,58,106,44,22,-15,-48,-8,-45,119,95,36,10,-4,-115,-72,-118,120,78,45,19,-90,-42,-80,-126,101,68,96,119,79,-80,-114,-18,-54,48,24,54,24,-15,-108,-89,-109,97,16,26,0,-31,-61,-88,-127,41,100,49,72}, 96));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-58,-45,-79,-117,46,118,32,16,95,-72,-99,-113,-117,127,92,60}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{117,33,47,94,-36,-55,-81,-107,52,108,54,6,-75,-64,-68,-46,112,69,59,1,-32,-51,-65,-113,41,92,38,22,-10,-124,-94,-116,101,0,76,41,20,-24,-40,-78,-39,75,86,48,16,-76,-100,-14,-73,113,92,58,77,-93,-117,-98,-100,122,69,41,69,-9,-45,-89,-124,100,63,95,51,5,-17,-45,-76,-99,57}, 33));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{49,-2,-39,-95,-99,33,12,14,4,-20,-38,-96,-97,37,2,99,37,-28,-51,-52}, 114),
                    com.pp.gossiphub.Guard.d(new byte[]{101,61,16,-7,-111,-109,-128,103,67,63,71,-86,-20,-90,-126,116,66,61,67,-19,-45,-32,-104,-101,112,79,123,28,-21,-41,-70,-42,113,70,60,2,-11,-33,-72,-128,45,10,107,30,-24,-40,-25,-89,117,84,47,27,-95,-49,-51,-2,-79,115,88,49,89,-50,-42,-70,-128,113,29}, 53));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-102,-115,125,79,105,42,-2,-42,-92,-105,112,2,105,45,30,-26,-99,-112,-115,52,25,106,66,-90,-100}, 205),
                    com.pp.gossiphub.Guard.d(new byte[]{52,-29,-55,-95,-128,118,1,23,62,8,-8,-112,-5,-97,119,76,50,4,-75,-64,-78,-128,118,85,59,78,-6,-51,-67,-113,41,0,118,75,-73,-111,-13,-53,33,65,81,58,93,-24,-38,-86,-39,77,89,58,26,-9,-40,-14,-67,102,1}, 103));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,70,80,32,79,-88,-115,-97,-101,111,76,44}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{110,56,8,-73,-9,-96,-128,124,31,5,17,-1,-114,-71,-125,43,75,60,28,-24,-53,-92,-112,102,2,53,1,15,-19,-99,-67,-107,126,25,43,0,-1,-63,-73,-101,50,98,49,9,-21,-115,-29,-53,76,72,59,19,-90,-118,-28,-73,119,83,34,48,94,-18,-52,-66,-97,125,24,54,24,-20,-64,-70,-97,116,30}, 58));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-20,-95,-124,98,88,102,73,-55,-54,-85,-118,36,5,98,38,-27,-14,-51}, 175),
                    com.pp.gossiphub.Guard.d(new byte[]{7,31,-10,-33,-13,-79,126,89,33,29,-95,-116,-118,-121,100,71,103,73,-91,-31,-83,-121,115,71,70,126,18,-18,-101,-99,-100,117,68,118,19,-26,-36,-65,-47,116,93,33,29,-24,-60,-67,-121,40,1,102,17,-27,-45,-30,-96,112,111,82,36,92,-12,-56,-7,-76,120,85,62,84,-59,-45,-67,-123,106,0}, 87));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{72,78,56,31,-14,-106,-105,-115,99,83,34,3,-81,-122,-128,-115,115,10,5,30,-87,-122,-9,-47,51,11}, 27),
                    com.pp.gossiphub.Guard.d(new byte[]{-4,-85,-127,105,72,62,73,-37,-45,-89,-126,97,15,98,4,-18,-21,-37,-81,-36,111,91,43,31,-14,-62,-11,-121,103,83,54,21,-81,-122,-4,-63,57,31,121,65,-89,-57,-85,-128,35,86,32,16,95,-53,-45,-80,-108,121,82,120,59,-32,-101}, 175));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-121,-112,112,76,111,53,-31,-17,-98,-5,-36,72,74,60,29,-13}, 198),
                    com.pp.gossiphub.Guard.d(new byte[]{72,90,42,89,-39,-62,-94,-102,57,103,51,1,-80,-37,-95,-51,109,94,62,6,-27,-58,-78,-128,36,87,35,17,-13,-65,-33,-77,-104,59,73,46,17,-29,-43,-67,-44,64,83,55,21,-81,-127,-19,-86,106,89,61,72,-88,-122,-111,-111,113,64,46,64,12,-18,-40,-71,-97,58,88,54,14,-30,-36,-71,-106,60}, 28));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-64,-51,-88,-114,-116,50,29,25,21,-1,-53,-65,-114,54,19,116,52,-9,-36,-93}, 131),
                    com.pp.gossiphub.Guard.d(new byte[]{112,86,61,22,-68,-8,-75,-112,118,68,122,85,-47,-35,-73,-125,119,86,110,66,-84,-23,-91,-122,123,83,102,10,-10,-125,-123,-124,109,108,30,59,14,-12,-41,-7,-100,101,89,37,16,-4,-59,-65,-48,41,14,57,13,-5,-118,-120,-104,119,74,60,68,-20,-48,-31,-84,-112,125,86,124,45,-5,-43,-83,-110,56}, 32));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{71,71,51,22,-11,-113,-116,-108,124,74,57,26,-88,-113,-117,-124,124,3,14,23,-82,-65,-116,-24,-52,50}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{-36,-53,-95,-119,104,94,105,59,-13,-57,-94,-127,47,2,36,14,11,-5,-49,-4,-113,123,75,63,18,-30,-107,-89,-121,115,86,53,79,-90,-100,-31,-39,63,25,97,71,-25,-53,-96,-61,118,64,48,127,43,-13,-48,-76,-103,114,24,27,0,-69}, 143));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{44,-7,-33,-91,-60,92,70,54,69,-94,-125,-111,-111,101,122,90}, 109),
                    com.pp.gossiphub.Guard.d(new byte[]{14,24,-24,-105,-105,-128,96,92,127,37,-15,-33,-18,-103,99,11,43,28,-4,-56,-85,-124,112,70,98,21,-31,-17,-51,-3,-99,117,94,121,11,-32,-33,-95,-105,123,18,2,17,-23,-53,-19,-61,43,108,40,27,-13,-122,-22,-60,87,87,51,2,16,-66,-50,-84,-98,127,93,120,22,-8,-52,-96,-102,127,84,126}, 90));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{113,62,25,-31,-35,-31,-52,68,82,48,15,-30,-56,-27,-62,35,101,36,13,12}, 50),
                    com.pp.gossiphub.Guard.d(new byte[]{-41,-49,-90,-113,35,97,46,9,17,-19,-111,-4,-76,98,64,63,18,-8,-107,-5,-45,87,95,53,29,-23,-44,-20,-124,120,9,15,2,-21,-42,-28,-123,112,78,45,127,26,-17,-45,-85,-98,118,79,57,86,-77,-108,-89,-109,97,16,14,30,-3,-64,-78,-54,102,90,103,42,-22,-57,-88,-62,87,65,83,43,24,-78}, 135));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{79,79,59,30,-3,-105,-108,-116,100,82,33,2,-80,-121,-125,-116,116,11,6,31,-90,-121,-12,-48,52,10}, 28),
                    com.pp.gossiphub.Guard.d(new byte[]{-45,-6,-46,-72,-97,111,26,10,12,-10,-47,-80,-40,51,87,63,4,-22,-36,-19,-104,106,88,46,13,-13,-122,-74,-112,98,69,36,64,87,-81,-112,-18,-50,42,16,120,22,-8,-47,-12,-121,115,65,112,58,-32,-63,-93,-120,97,9,4,17,-88}, 128));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-80,-116,47,117,33,47,94,-69,-100,-120,-118,124,93,51}, 134),
                    com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-82,-35,93,78,46,22,-75,-29,-73,-123,52,71,61,81,-15,-38,-70,-126,97,74,62,12,-88,-45,-89,-107,119,3,35,15,-28,-65,-51,-86,-107,111,89,49,88,-60,-41,-77,-111,51,29,113,54,-18,-35,-71,-52,36,10,29,29,-11,-60,-86,-60,112,82,36,5,27,-66,-36,-78,-126,110,80,53,18,-72}, 160));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-65,-117,127,78,122,85,-41,-36,-69,-97,99,15,104,77,-53,-50,-89,-102}, 156),
                    com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-34,97,72,62,12,-3,-115,-93,-123,42,75,39,6,-12,-63,-22,-61,82,72,35,52,94,-5,-50,-76,-105,57,92,37,25,-27,-48,-68,-123,127,16,105,78,-7,-51,-69,-54,72,88,55,10,-4,-124,-84,-112,33,108,80,61,22,-68,-19,-69,-107,109,82,120,85,-68,-14,-68,-123,121,2,12,12,-30,-117,-66,-128,120,29,102,34,-31,-50,-79,-63,60,34,30,105,76,-85,-106,-7,-67,121,83,39,19,-22,-110,-19,-51,47,29,125,92,-94,-124}, 119));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{38,-15,-63,-92,-108,48,9,110,47,-29,-54,-72,-115,40,100,41,12,-22,-125,-128,-114,111,108,74}, 117),
                    com.pp.gossiphub.Guard.d(new byte[]{27,2,-22,-64,-89,-105,34,114,37,45,8,-8,-100,-104,-107,112,86,123,86,-16,-38,-89,-105,99,16,126,94,-67,-100,-5,-54,33,71,53,70,-28,-54,-70,-62,98,85,76,42,18,-15,-101,-71,-106,113,89,118,3,-11,-33,-89,-108,57,15,104,77,-8,-54,-70,-55,73,87,54,9,-3,-125,-111,-124,114,105,91,115,92,-34,-52,-68,-118,110,22,54,1,-32,-58,-66,-99,106,92,109,63,-18,-40,-65,-115,39,86,36,29,-16,-126,-82,-107,-117,62,68,51,14,-24,-103,-84,-106,100,82,49,7,-78,-46,-65,-122,96,94,108,77,-86,-53,-89,-122,116,65,100,0,-19,-56,-82,-1,-102,111,83,43,9,-71,-38,-72,-103,102,64,115,6,-2,-112,-28,-37,61,28,106}, 72));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-25,-81,-97,109,75,102,39,-3,-45,-93,-110,115,63,22,16,29,-29,-102,-107,-114,57,22,103,68,-93,-101}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{107,50,26,-16,-41,-89,-46,93,85,57,11,-31,-116,-94,-124,41,76,53,9,-11,-64,-84,-107,111,12,31,59,19,-24,-34,-88,-39,108,86,36,18,-15,-57,-14,-99,117,89,43,1,-84,-125,-5,-60,58,23,118,76,-92,-62,-84,-123,32,107,95,45,92,-50,-44,-75,-105,116,93,117,56,-27,-100}, 56));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{123,16,88,-42,-61,-95,-101,51,98,61,17,-10,-114,-21,-52,88,90,44,13,-29}, 58),
                    com.pp.gossiphub.Guard.d(new byte[]{-59,-47,-65,-50,76,101,107,43,-4,-36,-88,-58,85,72,34,27,-95,-120,-53,-85,-113,114,72,122,62,-22,-46,-77,-101,52,68,58,20,-2,-113,-113,-92,44,100,4,64,-88,-45,-87,-59,103,81,35,7,-12,-65,-104,-3,-113,126,72,47,29,-73,-39,-89,-112,118,64,34,80,-18,-37,-71,-125,102,75,61,1,-28,-57,-87,-120,122,12,97,51,15,-5,-40,-72,-37,121,64,59,27,-13,-58,-12,-96,115,87,53,79,-90,-102,-2,-37,103,90,97,71,-87,-123,-126,-126,113,85,96,119,74,-81,-116,-74,-119,48,24,120,86,-63,-63,-95,-112,126,16,103,95,-75,-100,-90,-103,32,6}, 145));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-117,-106,96,80,116,49,-13,-46,-69,-102,126,13,106,75,-40,-52,-69,-109,105,87,33}, 216),
                com.pp.gossiphub.Guard.d(new byte[]{-35,-44,-93,-59,70,66,33,10,-11,-17,-98,-114,-99,109,95,121,23,-7,-106,-95,-100,118,18,48,0,-1,-119,-66,-52,108,75,36,13,-89,-42,-92,-125,102,2,35,5,25,-15,-49,-71,-37,120,80,63,87,-13,-47,-67,-121,97,17,35,0,-82,-44,-93,-98,42,74,41,9,-90,-41,-95,-112,118,78,50,58,94,-12,-46,-5,-53,57,76,54,6,-75,-43,-67,-117,101,89,34,11,-93}, 136));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{31,56,-38,-15}, 88).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{29,60,-43}, 90).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{35,-53,-5,-119,-89}, 111).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-12,-126,-71,75}, 146).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-106,-65,67,106}, 209).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{102,5,18}, 33).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-40,-17,-101,-66,66}, 139).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{127,23,39,-43,-29}, 51).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{47,-57,-9,-123,-109}, 99).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-3,-79,-110,111,79,122,56,-12,-37}, 191)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-50,-50,-93,-76,-34,82,114}, 130)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{101,39,4,-19,-123,-110,-126,110,84,37}, 41)));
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
            com.pp.gossiphub.Guard.d(new byte[]{23,36,15,-26,-64,-74,-97,62,82,38,0,-94,-33,-66}, 56), com.pp.gossiphub.Guard.d(new byte[]{-123,-70,-111,116,82,32,9,-84,-38,-93,-119,-111,49,78,41}, 170), com.pp.gossiphub.Guard.d(new byte[]{11,48,0,-24,-50,-112,-83,-120}, 36), com.pp.gossiphub.Guard.d(new byte[]{-96,-35,-72,-61,105,67,39,71,-12,-45}, 143),
            com.pp.gossiphub.Guard.d(new byte[]{24,32,16,-6,-41,-67,-125,63,77,39,3,-93,-40,-65}, 55), com.pp.gossiphub.Guard.d(new byte[]{-29,-113,107,93,41,72,-25,-63,-90,-52,105,82,53,112,28,-12,-46,-12,-119,108}, 204), com.pp.gossiphub.Guard.d(new byte[]{-27,-115,105,83,39,74,-27,-57,-96,-50,97,111,17,63,21,-11,-107,-86,-115}, 202)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-65,-98}, 204);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{37,60,22,-14,-100,-10,-56,41,8,119,72,-75,-101,-93,-128,126,83,96}, 64) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{-128,-95,-126,97,116,57,10,-25,-43,-93,-70,101,71,40,65,-78,-95,-111,-71,-103,109,21,55,13,-5,-38,-18,-44,118,81,57,31,-81,-97,-8,-36,43,20,105,71,-9,-44,-86,-121,44,6,101,79,16,-15,-48,-125,-120,121,86,42,18,-55,-44,-80,-103,50,3,110,64,-22,-56,-70,-60,100,92,36,11,-116}, 175);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{94,112,26,41,-54,-24,-106,-94,93,9}, 29) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{15,97,30,-11,-40,-66,-116,101,8,36,12,-22,-116,-93,-111,112,64,78,47,19,-8,-33,-86,-117,55,25,38,13,-32,-58,-76,-99,32,76,36,2,-85}, 47) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{-14,-110,-93,41,27}, 167)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{105,28,44,-48,-9,-104,-79,111}, 58) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{0,52,43,-33,-2,-108,-15}, 65));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{33,43,-54,-4,-97,-77}, 96).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{61,-45,-32,-24,-36}, 104)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{2,34,-45,-103,-21}, 87));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{107,9,58,-74,-126}, 62)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{3,42,-38,-22,-115,-90,79,85}, 80) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{115,5,36,-50,-19,-123,-26}, 50));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{-10,-126,-95,85,112,26}, 183).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{73,111,28,84,-96}, 28)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{113,59,24,-8,-101,-120,-106,119,67,118,26,-26,-109,-124,-104,98,91,59,12,-32,-117,-121,-120,123,83,35,23,-92,-117,-112,-114,111,107,30,18,50,-78,-108}, 63))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-52,-23,-110,-82,19}, 157));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{36,-16,-41,-68,-100,127,85,44,26,-28,-62,-84,-60,39,6}, 118)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{40,-17}, 116), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{102,60,-5,-44,-67}, 92)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-98,-94}, 153), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{98,53,26,-26,-40,-66,-120,46,75,35,25,-86}, 53) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{95,-22,-46,-4,-99,115,87,49,4,-2,-107,-72,-100,115,85,57,1,-23,-125,-30,-59}, 127));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{1,11,42,-36,-1,-109}, 64));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-1,-119,-86,78,112}, 173), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{37,-22,-54,-83,-121,98,84,90,58,93,126,59,120,-39,89,66,34,26,-71,-32,-85,-97,115,70,32,10,-84,-57,-93,-97,109,7,34,4,-16,-62,-20,-49,46}, 102));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{101,5}, 36).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{6,12,-11,-59,-51,-2,-102,125,86,63,89,-6,-40,-73,-121,112,19,52,24,-30,-36,-70,-63,44,95,34,12,-26,-121,-78,-124,116,3,17,24,-18,-4,-98,-100,-112,119,20}, 67));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{42,-64,-14,-122,-82}, 102).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-94,80,96,8,67,-86,-20,-127,-121,-34}, 200) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-42,-96,-114,105,79,106,73,106,39,100,-59,36,96,45,8,-18,-20,-124,-3}, 144) + cn + com.pp.gossiphub.Guard.d(new byte[]{-14,-47,108,15,110,33,-6,-123}, 210) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{103,49,18,-10,-56,-16,13,-114,-113,108,56,-17,-59,-83,-124,114,5,7,12,-21,-49,-77,-1,-47,61,110,52,25,-14,-35,-93,-123,53,27,115,33,-27,-47,-88,-117,45,10,107,43,-7,-40,-85,-97}, 53));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-45,-26,-48,-66,-103,127,26,113,59,-8,-33,-69,-121,51}, 128) + cn + com.pp.gossiphub.Guard.d(new byte[]{126,-97,28,25,-6,-75,110,25}, 94) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{125,52,2,-24,-49,-83,-56,39,-60,-59,-58,-93,-126,-126,-113,-106,112,78,102,91}, 46) + cn + com.pp.gossiphub.Guard.d(new byte[]{117,84,-17,-110,-15,-74,122,75,33,86,-85}, 85) + en + com.pp.gossiphub.Guard.d(new byte[]{-127,-32,-93,-34,61,112,45,84}, 161) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-88,-115,111,83,105,-118,7,4,-27,-73,102,78,36,3,11,-66,-2,-77,-110,116,74,120,88,-74,-13,-95,-106,126,17,127,79,-52,-62,-93,-104,126,9,103,71,-54,-64,-78,-122,110,1,102,127,63,-19,-52,-73,-125}, 174));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{88,77,35,25,-72,-25,-86,-100,114,85,43,78,-50,-60,-86,-123,122,8,4,20,-16,-51,-80,-121,115}, 25)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{76,71,51,31,-2,-34,-7,-40,-11,-74,-9,84,-77,-15,-66,-103,97,93,119,76}, 31) + cn + com.pp.gossiphub.Guard.d(new byte[]{72,-89,-38,-27,-60,70,76,36,18,24,-25,-121,-4}, 104) + en + com.pp.gossiphub.Guard.d(new byte[]{-101,-6,-123,56,23,26,3,-70}, 187) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{40,-4,-39,-77,-113,53,-42,-45,-48,-79,-29,-86,-126,104,79,63,74,-54,-57,-82,-120,118,4,108,66,-46,-43,-51,-71,-104,60,20,122,62,-3,-38,-91,-43,59,19,30,20,-26,-54,-94,-51,42,11,11,25,-8,-53,-65}, 122));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{15,24,-8,-60,-25,-70,113,73,37,0,-32,-125}, 78) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{4,15,-5,-41,-74,-106,49,16,-83,-18,47,-116,-21,-81,103,18}, 87) + en + com.pp.gossiphub.Guard.d(new byte[]{116,15,-78,-14,-66,-43}, 84) + cn + com.pp.gossiphub.Guard.d(new byte[]{60,71,122,62,-11,-115}, 28) + gm + com.pp.gossiphub.Guard.d(new byte[]{121,4,-73,-6,-93,-38}, 89) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{29,11,-20,-56,-78,-54,-21,-88,-27,70,-42,-63,-73,-62,66,79,86,48,14,-68,-108,-6,-66,125,90,37,85,-69,-109,-105,-97,117,93,41,20,-84,-124,-22,-91,109,81,35,9,-92,-123,-30,-96,112,111,82,36}, 79));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-7,-80,-122,100,67,33,68,-85,-25,-81,-64}, 170) + en + com.pp.gossiphub.Guard.d(new byte[]{72,101,38,103,-60,64,76,97}, 104) + cn + com.pp.gossiphub.Guard.d(new byte[]{-108,49,114,-77,16,8,3,-83}, 180) + gm + com.pp.gossiphub.Guard.d(new byte[]{-84,73,74,75,40,107,48,75}, 140) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{34,-37}, 110).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-28,-42,-38,-78,-35,126,66,42,24,-21,-60,-77,-111,52,71,61,81,-36,-39,-32}, 98) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{15,97,77}, 47) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,-103,122,90,55,24,-9,-43,-16,13,-114,-113,108,40,-27,-60,-72,-117,99,81,33,67,-77,-127,-95,-68,-118,116,83,53,90,-10,-54,-9,-124,112,91,35,23,-1,-112,-88,-113,96,73,107,30,-26,-120,-75,-125,99,86,38,17,-23}, 216));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-4,-86,-104,104,64,107,31,-25,-60,-88,-123,110,65,39,66,-84,-98,-97,-110,-117,50}, 176) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{3,43,-37,-23,-121,-75,74,105,23}, 79).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-102,-105,109,20,31,4,-65,-112}, 215) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-30,-120,110,63}, 194) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{10,19,-86}, 70) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{-12,-105,125,84,35,1,-87,-39,-20,-114,114,64,59,19,-90,-52,-86,-61,118,73,41,44,94,-6,-35,-74,-97,57,16,26,23,-19,-114,-13,-66,103,30}, 212) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{-37,-44,-84,-45,126,84,38,10,-30,-115,-91,-104,42,101,62,73}, 150) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-71,98,29}, 183) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{64,22,-16,-53,-67,-105,115,93,118}, 96)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{10,61,-59,-32,-112,-85,92,121}, 89).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{71,86,32,7,-11,-113,-115,-126,101,69,57,73,-93}, 20) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{102,36,-25,-41,-85,-105,101}, 70));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-11,-85,-100,114,68,38,84,-69}, 186)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-68,-108,-2,-52,49,27}, 149)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-108,49,114,-77,16,13,1,-20,-34,-81,-54,74,71,46,8,-10,-124,-21}, 180)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{-15,-41,59,11,116,88,-89,-127,-32}, 216));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{23,-76,-11,54,-109,-127,-108,124,67,110,64,-78,-117,-31}, 55)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{63,-18,-40,-65,-115,39,101,42,13,-19,-47,-31,-53}, 108) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-18,-53,44,105,37,8,-6,-61,-26,-50,49,19,114,64}, 206) : com.pp.gossiphub.Guard.d(new byte[]{89,-39,-57,-90,-103,125,86,54,80}, 121))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{51,-47}, 113).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-89,-99,124,15,12,2,-29,-40,-66,-55,73,87,54,9,-19,-58,-90,-63,40,92,81,52,18,-24,-102}, 179) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{-70,-59,-8,-80,115,88,39,83}, 154) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-77,-110,61,93,45,27,-16,-44,-74,-108,121,81,115,0,-12,-61,-96,-101,127,79,46,25,-87,-35,-73,-126,100,80,38,6,-95,-63,-54,-86,-110,113,90,46,16,-5,-42,-70,-103,109}, 192));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{58,-18,-42,-75,-40,85,89,58,7,-25,-110,-112,-128,127,66,36,9,-17,-117}, 124)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{53,-63,-21,-97,-85,82}, 112);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{97,61,18,-5,-54,-70,-98,44,88,47,29,-88,-45,-87,-59}, 51) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-19,-52,-73,-109,124,92,119,-108,21,22,-13,-66,126,83,36,78,-37,-51,-89,-97,108,8,44,3,-32,-44,-80,-62,83,79,92,53,24,-24,-56,-6,-97,109,91,58}, 126));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-41,-53,-96,-119,100,84,76,126,31,-13,-44,-87,-115,125,83,118,1,-5,-109}, 133) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-64,-89,-125,127,11,57,12,-4,-121,-78,-118,36}, 144) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-103,120,75,47,0,-32,-125,32,97,-94,63,125,50,16,-9,-33,-70,-116,55,7,117,23,-4,-37,-65,-48,32,14,63,9,-28,-38,-84,-122,39,82,42,68,-15,-57,-89,-110,-102,109,85}, 202));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-107,-102,125,93,33,81,-67,-111,-18}, 214) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-118,109,76,104,20,-29,-47,-28,-105,109,1,12,41,80}, 173) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{27,17,-21,-58,-15,-125,123,79,42,9,-85,-59,-69,-56,117,67,54,16,-30,-48,-75,-64,-118,110,89,61,15,-1,-54,-8,-125,121,21,24,5,-68}, 85) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-9,-73,-125,102,69,31,45,24,-24,-101,-9,-57,56,123,32,91}, 164) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{-126,-95,78}, 197).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{11,7,-24,-43,-79}, 73) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{53,-7,-38,-89,-121,119,67,35}, 119) : com.pp.gossiphub.Guard.d(new byte[]{-7,-72,-111,104}, 190)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{18,59,-33,-10}, 85).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{-62,-49,-42,-80,-114}, 129) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{54,-6,-53,-95}, 112) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-20,-85,-113,123,94}, 191) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{60,-26,-40,-88,-97}, 112) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{30,24,-22,-57,-96,-122,102}, 77) : com.pp.gossiphub.Guard.d(new byte[]{44,-26,-62,-76,-126,125}, 105))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{30,46,25,-17,-102,-83,-105,55}, 62) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{92,76,43,22,-16,-35,-77,-42,-9,-76,-15,82,-61,-43,-96,-98,104,66,107,69,-87,-52,-88,-58,52,4,46,13,-9,-59,-97,-86,-110,60,73,63,31,-22,-46,-91,-99,52,123,7,53}, 29));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{28,118,68,-71}, 60) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-103,-74}, 189).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-20,-59,-76,-58,118,65,55,66,-11,-49,-97}, 106) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-47,-75,-98,126,25,-70,-9,52,-107,-121,-125,119,95,52,79,-65,-115,-117,-114,103,9,39,21,-90,-41,-95,-116,114,68,46,127,45,-11,-45,-85,-38,109,87,119,5,-20,-38,-80,-46,89,101,11}, 96));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-39,-40,-79,-120,58,20,102,87}, 158) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{13,100,56,-6,-52,-90,-125,38,20,100,23,-19,-127,-77,-90,-112,126,21}, 45)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{46,-57,-21,-126}, 105).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-64,-89,-125,127,11,57,12,-4,-121,-78,-118,36}, 144) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{120,40,7,-6,-36,-79,-105,50,-45,-48,-51,-82,-18,-93,-121,102,76,43,19,-90,-54,-74,-61,113,81,37,49,26,-67,-115,-5,-71,118,81,57,86,-31,-37,-13,-127,104,94,44,78,-59,-7,-113}, 57));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-17,-92,-125,103,91,103,4,-22,-53,-80,-106,100,68,31,42,18,-68}, 172) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{8,2,-18,-40,-82,-111,39,85,32,16,-93,-42,-82,-64}, 77) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-80,-81,-110,116,89,63,90,123,56,117,-42,70,68,54,28,-11,-112,-2,-50,104,66,46,24,-18,-47,-25,-113,107,4,36,3,-20,-59,-97,-86,-110,60,73,63,31,-22,-46,-91,-99}, 161));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{6,12,-28,-46,-40,-89,-35,126,84,53,10,-20,-46,-78,-43,96,92,114}, 67) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{24,50,-34,-24,-98,-95}, 93);
            if (com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-111,-72}, 159).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{63,-46,-5}, 120).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-101,-94,84,115,1}, 200).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{15,34,-53}, 72).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{1,29,-14,-37,-86,-102,126}, 83) : (com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-75,92}, 187).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{21,26,-3,-35,-95}, 86) : com.pp.gossiphub.Guard.d(new byte[]{43,-29,-41,-78,-111}, 120)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{-122,-91,-78}, 193).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{119,59,28,-31,-59}, 53) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{124,50,19,-24,-50,-68,-118,100}, 62) : com.pp.gossiphub.Guard.d(new byte[]{27,30,-9,-54}, 92))) : (com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{5,10,-19,-51,-79}, 70) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{55,-27,-54,-94}, 113) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-17,-85,-105,101,108}, 163) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{2,4,-18,-61,-92,-126,106}, 81) : com.pp.gossiphub.Guard.d(new byte[]{-106,-111,113,69,36}, 197))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{-117,-78,68,99,17}, 216).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{8,31,-21,-50,-78,-42,86,91,58,28}, 91) : (com.pp.gossiphub.Guard.d(new byte[]{-128,-93,72}, 199).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-60,-57,-84,-109}, 131) : (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{32,-19,-56,-82,-84}, 99) : com.pp.gossiphub.Guard.d(new byte[]{-128,-118,102,80,38,25}, 197)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-74,-7,-69,-112,121,84,52,79,-50,-115}, 150) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{122,57,13,-15,-63,-77,-43,-10,-77,-16,81}, 59) + fName + com.pp.gossiphub.Guard.d(new byte[]{61,79,47,27,-32,-53,-9,-112,96,88,63,82,-26,-40,-90,-126,104,12,59,6,-24,-47,-82,-120,98}, 29));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{3,14,14,-29,-12,-37,-71,-36,91,26}, 35) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{-21,-90,102,75,44,70,-9,-63,-81,-121,96,83,90,58}, 203));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{97,44,16,-3,-42,-4,-76,92,127}, 65)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{126,10}, 63).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{51,19,-17,-102,-85,-115,121,88,60,26,-12}, 93))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-128,-88,75,96,2,36,-52}, 207), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{79,9}, 25);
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
