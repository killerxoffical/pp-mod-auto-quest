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

    private String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{123,84,41,10,-15,-57,-66,-108,102,81,61,3}, 28);
    private String activeGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-14,-69,-128,97,88,32,79,-58,-52,-66,-119,101,91}, 181);
    private String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,82,59,15,-5,-34,-67,-104,117,82,37,91,-13,-36,-95,-126,121,95,38,12,-2,-55,-91,-101}, 195);

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = com.pp.gossiphub.Guard.d(new byte[]{25,53,-33,-21,-97,-82}, 92);
    private String energyDigits = com.pp.gossiphub.Guard.d(new byte[]{45,13,108}, 30);
    private String goldDigits = com.pp.gossiphub.Guard.d(new byte[]{28,124,91,-70,-103}, 45);
    private String gemDigits = com.pp.gossiphub.Guard.d(new byte[]{29,120,87}, 41);
    private String levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-110,-118}, 160);
    private String serveDigits = com.pp.gossiphub.Guard.d(new byte[]{117,83,-78,-111,-16}, 68);
    private String inputDigits = com.pp.gossiphub.Guard.d(new byte[]{-108,-10,-43}, 167);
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
        return com.pp.gossiphub.Guard.d(new byte[]{76,50,31,-16,-33,-83,-112,126,66}, 62).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-58,-68,-111,122,85,59,64,-27,-59,-65}, 56).equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{60,22,-4,-45,-88,-103,107,77,62,5,-16,-58}, 95).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{120,85,52,86,-59,-41,-84,-77,114,95,56,30,-24,-128,-114,-124,106,69,58,43,-11,-45,-84,-105,102,80}, 27).equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{71,49,27,-15,-44,-48,-77,-108,114,94,40}, 36).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,123,76,39,7,-9,-61,-87,-101,111,74,98,8,-8,-48,-72,-109,105,72,45,13,-25,-45}, 154).equals(activeGamePkg);
    }

    private boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{29,-27,-59,-96,-120,101}, 109).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-35,-78,-111,53,74,48,22,-71,-36,-76,-103}, 190).equals(activeGamePkg);
    }

    private boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-20,-43,-89,-126,107,77,38,14,-9,-15}, 136).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{89,54,21,-71,-47,-76,-103,118,28,53,2,-18,-55,-94,-126,111,69,62,6}, 58).equals(activeGamePkg);
    }

    private boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{25,-20,-38,-82,-126,102,68,35}, 110).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-6,-41,-70,-40,116,90,55,92,-16,-55,-94,-64,122,64,56}, 153).equals(activeGamePkg);
    }

    private boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{59,5,-9,-49,-83,-110,123,92}, 88).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-103,124,81,62,84,-6,-54,-74,-116,108,26,50,27,-4}, 130).equals(activeGamePkg);
    }

    private boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-69,-113,103,79,50,15,-21,-62,-79,-115,114,84}, 203).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-62,-76,-98,104,91,36,2,-91,-52,-69,-121,116,82,107,2,-30,-50,-83,-50,-101,121}, 54).equals(activeGamePkg);
    }

    private boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{15,-17,-52,-72,-108,99,68,32,10,-12,-60,-78}, 107).equalsIgnoreCase(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{37,10,-23,-115,-90,-124,101,111,16,46,25,-6,-108,-67,-111,97,83,39,90,-9,-43}, 70).equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-102,123,78,54,13,-27,-47,-96,-114,114}, 171).equalsIgnoreCase(activeGameId);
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-27,-60,-116,-98,121,64,16,2,-28,-49}, 149), MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{86,49,2,-21,-14,-91,-113}, 49)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-60,-93,-116,101,64,87,57}, 163))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-20,-36,-86,-98,112,92,49,23,-51,-42,-79,-126,107}, 154), com.pp.gossiphub.Guard.d(new byte[]{1,-22,-41,-80,-117,113,72,94,44,31,-13,-55}, 102));
        if (gid == null || gid.trim().isEmpty()) gid = com.pp.gossiphub.Guard.d(new byte[]{117,94,35,28,-25,-35,-92,-118,120,75,39,21}, 18);
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{81,52,25,-10,-19,-91,-103,123,66,40}, 54)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{63,22,-5,-48,-117,-121,123,69,60,10}, 88))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{92,44,26,-18,-64,-84,-127,103,125,38,1,18,-5,-30,-88,-110,110,85,61}, 42), "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{-97,-125,104,65,44,28,-89,-18,-84,-112}, 205)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-57,-53,-93,-114,115,63,125,47,9,-14,-55,-68,-118}, 132)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-75,-97,117,80,44,66,-52,-55,-47,-69,-113,60,111,35,26,-9,-40,-72}, 168)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-44,-78,-37,80,88,53}, 158)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-39,-50,-70,-99,118,86,119,50,-6,-61,-67}, 157)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{57,-20,-38,-82,-126,102,68,35,92,-55,-59,-80,-106,33,115,75,63,19,-8}, 110)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{62,-18,-38,-96,-128,56,118,63,24}, 125)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{26,12,-26,-64,-77,-116,106,3,4,19,-17,-20,-54,-3,-70,122,86,53}, 74)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-49,-49,-84,-104,39,117,32,5,-93,-26,-88,-106,-102,108}, 139)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{-49,-56,-75,-106,109,83,98,41,-31,-19,-36,-78,-114}, 136) : activeGameId)))))))));
        }

        String gp = (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-113,100,127,79,53,26}, 164)))
                ? intent.getStringExtra(com.pp.gossiphub.Guard.d(new byte[]{-34,-71,-102,115,106,36,24,-11}, 185))
                : sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-36,-84,-102,110,64,44,1,-25,-3,-90,-127,-110,123,98,44,16,-3}, 170), "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-28,-38,-73,-104,119,69,126,7,-25,-39}, 26)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-32,-51,-84,-50,-83,127,68,27,26,-9,-48,-74,-112,56,118,60,18,-3,-62,-109,-99,123,68,63,14,-8}, 131)
                    : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-116,46,114,71,46,8,-2,-56,-96,-116,118,81,123,23,-31,-53,-95,-124,96,67,36,2,-18,-40}, 163)
                    : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,79,55,19,-78,-47,-69,-108}, 195)
                    : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-47,-80,-46,124,91,52,29,-71,-46,-89,-107,116,93,63,20,-32,-39,-93}, 159)
                    : (isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-16,-34,-85,-64,108,85,38,68,-2,-60,-76}, 21)
                    : (isCrazyAimMode() ? com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-82,-52,102,65,82,59,83,-1,-55,-69,-125,97,25,55,28,-7}, 133)
                    : (isPenguinFrostMode() ? com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-65,-117,99,75,62,3,-25,-122,-95,-108,106,87,55,76,-25,-63,-45,-78,-45,120,92}, 83)
                    : (isDeepSeaDiverMode() ? com.pp.gossiphub.Guard.d(new byte[]{-63,-82,-115,-47,122,88,57,11,-76,-54,-67,-106,56,81,61,5,-9,-61,-2,-117,105}, 162)
                    : (isGossipMode() ? com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-4,-43,-67,-119,104,75,42,7,-20,-37,-23,-127,106,87,48,11,-15,-56,-34,-84,-97,115,73}, 21) : "")))))))));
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
        String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? com.pp.gossiphub.Guard.d(new byte[]{60,21,-22,-53,-66,-122,125,85,33,16,-2,-62}, 91) : activeGameId.trim().toLowerCase(java.util.Locale.US);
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
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-35,-56,-81,-98,120,64,60,30,-90,-28,-88,-122,112,85}, 142), com.pp.gossiphub.Guard.d(new byte[]{-47,-33,-66,-51,101,69,62,12,-17,-43,-81,-111,125,3,52,4,-14,-10,-40,-76,-97,122,78,48,23,-7,-106,-77,-107,122,94,52,20,-95}, 144));
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{56,23,-39,-55,-84,-109,93,77,41,60}, 72), MODE_PRIVATE);
                    String accEmail = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-89,-122,103,124,39,12,-31,-10,-46}, 198), "");
                    if (accEmail == null || accEmail.trim().isEmpty()) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{9,28,-21,-60,-65,-102,122,19,0,20,-31,-38,-89,-97,105,79}, 90), com.pp.gossiphub.Guard.d(new byte[]{11,22,-4,-39,-92,-109,53,88,60,21,-79,-39,-95,-50,121,67,107,58,-39,-120,-117,-82,85,4,37,11,-13,-45,-53,-16}, 91));
                        break;
                    }
                    Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                    if (!aRes.ok && !com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-126,-86,81,97,0}, 152).equals(aRes.code)) {
                        enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{6,5,-26,-53,-74,-116,117,0,16,126,60,-1,-40,-65,-118,107,23,20,25,-5,-48,-71,-108,116}, 71),
                                aRes.error == null || aRes.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-108,-108,122,93,55,21,-80,-64,-68,-51,127,78,57,26,-31,-56,-88,-59,118,70,52,14,-21,-6,-38,-3,-98,98,26,24,28,-6,-33,-69,-38}, 214) : aRes.error);
                        break;
                    } else if (aRes.ok) {
                        org.json.JSONObject map = new org.json.JSONObject();
                        for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                            Guard.GameLicInfo info = en.getValue();
                            if (info == null) continue;
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-57,-84,-73,110,66}, 108), info.gameId);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{75,90,39}, 32), info.key);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-14,-50,-91,-99,97,87,34,47,-18,-38}, 151), info.expiresAt);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{61,13,-27,-41,-95,-99,124,92,14,20,-18,-41,-66}, 89), info.durationDays);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{88,59,3,-1,-61,-79}, 57), info.active);
                            o.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-94,-81,106,86,61,5,-7,-49,-83}, 178), info.isExpired);
                            map.put(info.gameId, o);
                        }
                        Guard.saveSignedAccountPrefs(OverlayService.this, aRes.email, aRes.uid, map.toString(), aRes.allowReset);

                        String[] otaBlock = Guard.checkRealtimeOtaEnforcement(OverlayService.this, aRes.appUpdateJson, aRes.gamesJson);
                        if (otaBlock != null) {
                            if (com.pp.gossiphub.Guard.d(new byte[]{13,30,55,-45,-24}, 64).equals(otaBlock[0])) {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{-103,-116,122,81,35,23,-92,-18,-93,-120,110,107,91,51,29,-11,-39,-68}, 202), otaBlock[1]);
                            } else {
                                enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{108,40,19,-9,-63,-79,-45,64,84,33,26,-25,-33,-87,-113,42,1}, 57) + otaBlock[1] + ")",
                                        com.pp.gossiphub.Guard.d(new byte[]{54,-74,-40,-75,-99,118,80,36,0,-4,-44,-20,-118,122,89,104,18,-10,-63,-91,-105,103,1,41,44,94,-17,-39,-86,-113,112,74,50,18,-69,-108,-125,-98,116,81,60,11,-83,-61,-69,-113,103,8,23,54,-91,-24,-117,-78,33,84,80,126,8,-20,-33,-69,-115,125,25}, 119));
                            }
                            break;
                        }

                        Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                            enforceOverlayLockout(com.pp.gossiphub.Guard.d(new byte[]{28,6,-19,-56,-94,-104,111,9,13,31,-10,-52,-74,-122,102,1,111,127,44,-8,-54,-76,-111,124,92}, 80),
                                    com.pp.gossiphub.Guard.d(new byte[]{57,-12,-43,-80,-121,96,18,55,31,-3,-114}, 120) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{107,29,-24,-37,-25,-108,96,82,44,9,-28,-60,-97,-79,-113,60,94,34,9,-15,-59,-77,-111,58}, 75));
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
            showCustomPillToast(VectorIcons.spanLabel(OverlayService.this, VectorIcons.ICON_WARN, 0xFFF87171, 14, title + com.pp.gossiphub.Guard.d(new byte[]{39,28}, 29) + msg));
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
        if (intent != null && com.pp.gossiphub.Guard.d(new byte[]{-34,-8,-124,-70}, 141).equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String prevId = activeGameId;
        String prevPkg = activeGamePkg;
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{-46,-75,-98,119,110,57,11}, 181))) {
            syncGameConfig(intent);
        }
        if (!Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra(com.pp.gossiphub.Guard.d(new byte[]{115,82,63,20,-49,-58,-86}, 20))) {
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
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{104,31,45,-33,-10,-101,-80,104}, 59) + activeGameId + "|" + activeGamePkg + com.pp.gossiphub.Guard.d(new byte[]{-116,-28,-112,-73,67,98,8}, 134));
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
                    NotificationChannel ch = new NotificationChannel(com.pp.gossiphub.Guard.d(new byte[]{81,61,43,-6,-36,-69}, 54), com.pp.gossiphub.Guard.d(new byte[]{113,16,127,50,-43,-20,-5,-87,124,74,33,31,-10,-47}, 33), NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, com.pp.gossiphub.Guard.d(new byte[]{-53,-93,-75,96,70,45}, 172))
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{68,99,114,61,-40,-1}, 20))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{76,105,42,107,-56,85,67,36,0,-6}, 108))
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle(com.pp.gossiphub.Guard.d(new byte[]{-1,-98,-51,64,99,26}, 175))
                        .setContentText(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{86,119,52,113,-46,67,85,46,10,-12}, 118))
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
        tvPromo.setText(com.pp.gossiphub.Guard.d(new byte[]{15,46,-67,-16,-109,-86,57}, 95) + getOverlayVerTag());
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
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_SPARKLE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{106,56,22,-14,-38,-11,-90,118,65,37,31,-3,-53,-87,-51}, 58)));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{107,10,89,-44,-1,-122}, 59));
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
        setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{40,-61,-9,-101,-39,56,27}, 123), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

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
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-76,-108,119,93,52,2,-4,-38,-76,-46,101,95,111}, 188) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-105,-10,-39}, 185));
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
        tvDropdownCurrent.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFEA580C, 13, com.pp.gossiphub.Guard.d(new byte[]{-106,-100,116,66,40,23}, 211)));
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
        btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-28,-81,-101,119,19,19,29,-4}, 183)));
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
        lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-65,85,125,9,52}, 210));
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
        String[] presets = { com.pp.gossiphub.Guard.d(new byte[]{-87,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{-83,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{-109,-16,-47}, 170), com.pp.gossiphub.Guard.d(new byte[]{123,93,-73,-106}, 73), com.pp.gossiphub.Guard.d(new byte[]{126,90,-71,-104}, 75), com.pp.gossiphub.Guard.d(new byte[]{96,64,-65,-98,-3}, 81) };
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
        btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{88,72,39,26,-20,-108,-106,-100,116,66,40,23}, 25)));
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
            if (com.pp.gossiphub.Guard.d(new byte[]{34,-56,-6,-114,-90}, 110).equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{62,-12,-58,-86,-126,45,65,62,25,-3,-120,-91,-125,37,69,55,66,-19,-59,-34,-83,-119,60,10,123}, 114)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{58,-16,-55,-71,-119,58,88,120,1,-9,-39,-67,-105,50,125,53,25,-21,-63,-20,-61,59,9,101,71}, 127) + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-36,-47,-73,-50,65,90,101,74}, 145) + maxCap + com.pp.gossiphub.Guard.d(new byte[]{1,41,49,94}, 33) + activeGameTitle + "!"));
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{121,34,93}, 53) + lvReq + com.pp.gossiphub.Guard.d(new byte[]{26,61,23,-14,-59,-69,-45,103,18,52,8,-26,-35,-71,-52,-23,-86,-21,72,-43,-57,-85,-125,102,24,97,44,9,-80,-99,-19,-37,55,25}, 58) + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast(activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-125,-83,-113,108,102,30,58,19,-2,-55,-7,-115,103,22,33,27,-77,-2,-89,-34}, 163) + maxCap + "!");
                    return;
                }
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{4,51,-63,-21,-97,-73,71,117,3,18}, 87) + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{73,124,10,33,-45}, 26).equals(activeKind)) {
                long sv = 0L;
                try { sv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (sv < 1L || sv > 9999999L) {
                    tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, com.pp.gossiphub.Guard.d(new byte[]{-54,-64,-71,-119,121,10,120,72,-86,-122,-4,-35,58,27,120,89,70}, 143)));
                    showCustomPillToast(com.pp.gossiphub.Guard.d(new byte[]{121,53,14,-4,-54,-9,-91,112,70,37,23,-79,-13,-96,-121,99,12,61,11,-27,-35,-94,-58,45,21,99,79,-95,-103,-122,-25,-60,37,2,99,80}, 60));
                    return;
                }
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-120,-122,103,84,50,12,-22,-60,-30,-78,101,109,72,56,92,-67,-102,-101,-105,118,68,49,84,-48,-35,-72,-98,124,0,99,66}, 202));
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{21,32,-42,-11,-121,-66,66,80,113,14,40,-25}, 70) + sv);
                return;
            }
            if (isGossipMode() && (com.pp.gossiphub.Guard.d(new byte[]{-19,-116,-91}, 170).equals(activeKind) || com.pp.gossiphub.Guard.d(new byte[]{-27,-15,-101,-81,91,98}, 160).equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if ((com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-115}, 130).equals(activeKind) && qv > 1000) || (com.pp.gossiphub.Guard.d(new byte[]{121,21,63,-53,-1,-114}, 60).equals(activeKind) && qv > 800)) {
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{2,0,-17,-49,-26,-109,101,79,55,4,-96,-73}, 74) + qv + com.pp.gossiphub.Guard.d(new byte[]{7,109,13,-5,-38,-91,-127,98,66,101,-122,3,0,-31,-76,-106,110,7,124,71,-89,-103,-20,-57,38,21,61,0,-78,-62,-79,-119,107,94,56,75,-21,-57,-68,-114,43,71,37,13}, 46));
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{46,-39,-17,-90}, 125) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-90}, 156) + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });
        mainScrollBody.addView(btnApply);
        mainScrollBody.addView(spaceH(5));

        btnLock = actionBtn("", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if (com.pp.gossiphub.Guard.d(new byte[]{-28,-126,-80,64,104}, 168).equals(activeKind)) {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{94,116,21,42,-52,-24,-105,-71,88,79}, 28) + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{37,-48,-26,-123,-73}, 118).equals(activeKind)) {
                if (serveLocked) {
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-18,-107,-93,64,126,6,30}, 168) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{101,8,43,37,-48,-26,-123,-73}, 25));
                } else {
                    long sv = 10000L;
                    try { sv = Math.max(1L, Math.min(9999999L, Long.parseLong(inputDigits.trim()))); } catch (Throwable ignored) {}
                    sendCmd(com.pp.gossiphub.Guard.d(new byte[]{20,35,-43,-22,-108,-88,112}, 82) + sv + com.pp.gossiphub.Guard.d(new byte[]{33,77,-25,-23,-100,-86,65,115}, 93));
                }
                return;
            }
            if (isActiveLocked()) {
                sendCmd(com.pp.gossiphub.Guard.d(new byte[]{10,57,-49,-20,-110,-94,122}, 76) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{98,13,32}, 30) + activeKind);
            } else {
                String cmd = com.pp.gossiphub.Guard.d(new byte[]{-111,-92,80,113,9,55,-19}, 215) + inputDigits + com.pp.gossiphub.Guard.d(new byte[]{102,8,36}, 26) + activeKind;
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
        btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, com.pp.gossiphub.Guard.d(new byte[]{123,55,3,-32,-64,-7,-62,71,65,76,42}, 40)));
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
        tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, com.pp.gossiphub.Guard.d(new byte[]{-122,-70,-97,105,73,41,31,-22,-104,-112,-125,124,80,54}, 192)));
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
        btnInfoBackBottom.setText(com.pp.gossiphub.Guard.d(new byte[]{-66,-3,10,-103,-102,-106,117,94}, 92));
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
        tvBlockTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 14, com.pp.gossiphub.Guard.d(new byte[]{-35,-40,-71,-100,107,68,118,37,-11,-58,-95,-108,116}, 156)));
        tvBlockTitle.setTextColor(0xFFDC2626);
        tvBlockTitle.setTextSize(13f);
        tvBlockTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvBlockMsg = new TextView(this);
        tvBlockMsg.setText(com.pp.gossiphub.Guard.d(new byte[]{16,14,-8,-46,-5,-86,73,24,27,62,-59,-108,-78,-126,97,16,59,1,-83,-49,-92,-124,125,65,41,19,-32,-118}, 95));
        tvBlockMsg.setTextColor(0xFF475569);
        tvBlockMsg.setTextSize(11f);
        tvBlockMsg.setPadding(0, dp(6), 0, dp(10));

        LinearLayout blkBtns = new LinearLayout(this);
        blkBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnOpenApp = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-121,-105,99,75,100,51,-46,-127,-116,-105,-82}, 200), Color.WHITE, Color.WHITE, 0, v -> {
            try {
                Intent mi = new Intent(OverlayService.this, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(mi);
            } catch (Throwable ignored) {}
            stopSelf();
        });
        btnOpenApp.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 6));
        btnOpenApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));

        Button btnCloseBlk = actionBtn(com.pp.gossiphub.Guard.d(new byte[]{-50,-64,-92,-103,108}, 141), 0xFFDC2626, 0xFFDC2626, 0xFFFECACA, v -> stopSelf());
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
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-27,-127,-69,67,109,16,37,-37,-31,-103,-83,91}, 182));
            String stoppedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{1,42,10,-14,-111,-99,-109,107,93,119,5,-31,-37,-93,-126,116,84}, 64)
                    : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-53,-36,-68,-120,43,97,54,10,-12,-60,-32,-84,-118,114,76,43,31,-3}, 138)
                    : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{117,38,6,-2,-99,-101,-113,125,12,56,30,-26,-40,-73,-125,97}, 52) : com.pp.gossiphub.Guard.d(new byte[]{113,6,78,-52,-39,-65,-123,41,120,43,7,-4,-124,-80,-106,110,80,79,59,25}, 48)));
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
        String startedTxt = isRocketHit() ? com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-9,-65,113,69,51,85,-37,-3,-14,19,-112,-115,110,57,-19,-37,-22,-117,125,69,36,9,-31,-125,-74,-114,32,108,74,50,12}, 94)
                : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-33,-67,-121,42,98,55,13,-11,-57,-31,-81,-79,62,-33,-36,-39,-70,-19,-71,-121,54,87,33,17,-16,-35,-75,-49,122,66,108,24,-2,-58,-72}, 139)
                : ((isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,108,52,30,-18,-99,-109,-75,58,-37,-40,-43,-74,-31,-75,-125,50,83,37,13,-20,-63,-87,-53,126,70,104,20,-14,-54,-76}, 197) : com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-41,89,123,116,-111,18,19,-16,-69,111,93,108,9,-1,-53,-86,-117,99,5,48,12,-94,-46,-76,-80,-114}, 185)));
        showCustomPillToast(startedTxt);
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        String sLbl;
        if (speedPresetIdx == 0) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{17,17,-27,-6,-38,-25,-36,72,91,63,29}, 66);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFB45309, 13, sLbl));
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 8, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{79,75,63,28,-4,-115,-10,-95,97,65,48,30}, 28);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFFBE123C, 13, sLbl));
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 8, 0xFFFECDD3, 1));
        } else {
            sLbl = com.pp.gossiphub.Guard.d(new byte[]{-22,-88,-110,115,81,110,83,-44,-48,-93,-101}, 185);
            btnSpeed.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SPEED, 0xFF047857, 13, sLbl));
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 8, 0xFFBBF7D0, 1));
        }
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{63,-50,-2,-106,-69,87,99,0,32,-1}, 108) + ms);
        showCustomPillToast(sLbl + com.pp.gossiphub.Guard.d(new byte[]{-9,-34}, 215) + ms + com.pp.gossiphub.Guard.d(new byte[]{-61,-66,-59}, 174));
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        int cx = (int) Math.round(gx0 + gw * 0.50);
        int cy = (int) Math.round(gy0 + gh * 0.52);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{88,109,3,57,-63,-11,-125,-114}, 25) + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-80,-116,47,103,41,45,27,-67,-13,-107}, 134)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{3,20,-12,-16,-109,-101,-107,105,95}, 66)));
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
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_CAR, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{109,62,30,-26,-123,-125,-108,108,82,38}, 44)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode() || isPinJamMode() || isDragonDownMode() || isWaveholdMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-6,-94,116,68,115,61,-33}, 91)));
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{-115,-98,126,70,101,51,-25,-43}, 204)));
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-7,-73,89}, 155)));
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnAutoPlay.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_AI_PLAY, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{92,117,123,59,-20,-52,-72,-42,69,88,50,11}, 29)));
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 8, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd(com.pp.gossiphub.Guard.d(new byte[]{125,3,59,-33,-7,-76,-41,122,21,56,83,-2,-111}, 45));
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-105,-87,85,113,19,30}, 199) + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,-106,96,78,37,5,-19,-119,-92,-114,112,64,100,4,-29,-52,-91,-1,-102,124,72,58,84,-73,-106}, 208));
        tvInfo.setVisibility(View.GONE);
        sendCmd(com.pp.gossiphub.Guard.d(new byte[]{92,105,15,53,-58,-2,-98,-72,81}, 29));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-11,-34,-93,-100,103,93,36,10,-8,-53,-89,-107}, 146).equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-49,-77,-104,113,92,44,31,-1,-63}, 189).equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-94,-120,-98,113,78,63,9,-17,-48,-85,-110,100}, 193).equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-48,-96,-120,96,91,33,0,-27,-59,-81,-101}, 179).equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
        else if (com.pp.gossiphub.Guard.d(new byte[]{106,80,54,29,-9,-40}, 26).equals(gid) || isPinJamMode()) iv.setImageResource(R.drawable.ic_g_pin);
        else if (com.pp.gossiphub.Guard.d(new byte[]{33,22,-30,-59,-82,-114,-101,113,74,50}, 69).equals(gid) || isDragonDownMode()) iv.setImageResource(R.drawable.ic_g_dd);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-24,-33,-85,-103,115,85,53,28}, 159).equals(gid) || isWaveholdMode()) iv.setImageResource(R.drawable.ic_g_wh);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-84,-100,102,66,59,16,-11}, 191).equals(gid) || isCrazyAimMode()) iv.setImageResource(R.drawable.ic_g_ca);
        else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-94,-120,98,81,42,12,-25,-46,-48,-83,-119}, 168).equals(gid) || isPenguinFrostMode()) iv.setImageResource(R.drawable.ic_g_pf);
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
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-108,-12}, 165);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-73,-107,-12,-45,50}, 134);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-113}, 151);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{14,110}, 60);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_SHIELD, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{13,4,-14,-40,-6,-72,116,91}, 94)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-121,-112,-78,89}, 192));
        } else if (isCcMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-115,-22,-53}, 180);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{32,4,99,66,-95}, 21);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-121,-28,-59}, 190);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{83,-75}, 97);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-12,-65,-117,103,3,3,13,-20}, 167)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{43,-60,-26,-115}, 108));
        } else if (isCmtMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-96,-127,-18}, 153);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-84,-116,-21,-54,41,8}, 157);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-98,-6,-39,56}, 171);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-127,-25}, 179);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{24,19,-25,-53,-25,-89,105,72}, 75)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{38,-49,-45,-6}, 97));
        } else if (isPinJamMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{112,81}, 73);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-27,-33,62,29,124}, 208);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{33,7,97}, 19);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{14,110}, 60);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{58,-15,-55,-91,-59,69,79,46}, 105)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-37,-12,-106,-67}, 156));
        } else if (isDragonDownMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-81,-116}, 150);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{69,-65,-98,-3,-36}, 112);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{40,8,103,70}, 25);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-107,-13}, 167);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{54,-3,-51,-95,-63,65,115,82}, 101)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116));
        } else if (isWaveholdMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{29,122}, 36);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-94,-122,-27,-60,35}, 151);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{100,68,-93,-126}, 85);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{72,-84}, 122);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-61,-42,-96,-114,44,106,38,5}, 144)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83));
        } else if (isCrazyAimMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-82,-113}, 151);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{90,-66,-99,-4,-37}, 111);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{38,6,101,68}, 23);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-8,-36}, 202);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-109,-90,-112,126,28,26,22,-11}, 192)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{105,2,32,-49}, 46));
        } else if (isPenguinFrostMode() || isDeepSeaDiverMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{72,-87}, 113);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-79,-109,-14,-47,48}, 132);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{2,98,65,-96}, 51);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{-115,-21}, 191);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{29,20,-30,-56,-22,-88,100,75}, 78)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-55,-30,-128,-81}, 142));
        } else if (isGossipMode()) {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{46,12,107}, 29);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-3,-41,54,21,116}, 200);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{-110,-11,-44}, 166);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{94,-66}, 108);
            serveDigits = com.pp.gossiphub.Guard.d(new byte[]{113,111,78,-83,-116}, 64);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-2,-75,-123,105,9,9,11,-22}, 173)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-90,80,102,25}, 165));
        } else {
            energyDigits = com.pp.gossiphub.Guard.d(new byte[]{-113,-23,-56}, 186);
            goldDigits = com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-34,61,28,123}, 176);
            gemDigits = com.pp.gossiphub.Guard.d(new byte[]{6,98,65,-96}, 51);
            levelDigits = com.pp.gossiphub.Guard.d(new byte[]{80,-76}, 98);
            btnAutoSync.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{14,5,-11,-39,-7,-71,123,90}, 93)));
            selectResourceTab(com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39));
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-120,107,65,32,22,-24,-50,-40,-2,-119,115,27}, 168) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{9,104,75}, 39));
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if (com.pp.gossiphub.Guard.d(new byte[]{-57,-17,-97,-83,75}, 139).equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{82,-78}, 99), com.pp.gossiphub.Guard.d(new byte[]{-13,-43}, 193), com.pp.gossiphub.Guard.d(new byte[]{-105,-15}, 162), com.pp.gossiphub.Guard.d(new byte[]{-121,-6}, 176), com.pp.gossiphub.Guard.d(new byte[]{30,118}, 39), String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{17,10}, 32), com.pp.gossiphub.Guard.d(new byte[]{29,120}, 46), com.pp.gossiphub.Guard.d(new byte[]{4,100}, 50), com.pp.gossiphub.Guard.d(new byte[]{35,1,96}, 18), com.pp.gossiphub.Guard.d(new byte[]{88,-70,-110}, 105), String.valueOf(maxCap) };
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-12,-99,-67,84}, 179).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-66,-98,-3,-36}, 143), com.pp.gossiphub.Guard.d(new byte[]{94,-70,-103,-8}, 107), com.pp.gossiphub.Guard.d(new byte[]{23,113,83,-78,-111}, 37), com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113,-18,-51}, 98), com.pp.gossiphub.Guard.d(new byte[]{-103,-5,-38,57,24,119}, 172), com.pp.gossiphub.Guard.d(new byte[]{104,72,-89,-122,-27,-60,35}, 89) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{64,-96}, 113), com.pp.gossiphub.Guard.d(new byte[]{4,96}, 54), com.pp.gossiphub.Guard.d(new byte[]{-127,-29}, 180), com.pp.gossiphub.Guard.d(new byte[]{-14,-45}, 203), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-99}, 111), com.pp.gossiphub.Guard.d(new byte[]{-81,-116,-19}, 150) };
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-12,-99,-67,84}, 179).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{1,127,94,-67}, 48), com.pp.gossiphub.Guard.d(new byte[]{121,91,-70,-103}, 76), com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-3,-36,59}, 143), com.pp.gossiphub.Guard.d(new byte[]{1,127,94,-67,-100,-5}, 48), com.pp.gossiphub.Guard.d(new byte[]{106,78,-83,-116,-21,-54}, 95), com.pp.gossiphub.Guard.d(new byte[]{31,124,93,-70,-101,-8}, 38) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-13,-103,-87,93,96}, 158).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{111,77,-84}, 94), com.pp.gossiphub.Guard.d(new byte[]{15,105,75}, 61), com.pp.gossiphub.Guard.d(new byte[]{126,90,-71}, 75), com.pp.gossiphub.Guard.d(new byte[]{83,-80,-111}, 106), com.pp.gossiphub.Guard.d(new byte[]{81,-77,-110,-15}, 100), com.pp.gossiphub.Guard.d(new byte[]{-23,-42,55,20}, 208) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{69,-93,-126}, 116), com.pp.gossiphub.Guard.d(new byte[]{122,94,-67}, 79), com.pp.gossiphub.Guard.d(new byte[]{-71,-105,-10,-43}, 136), com.pp.gossiphub.Guard.d(new byte[]{-88,-116,-21,-54}, 157), com.pp.gossiphub.Guard.d(new byte[]{99,69,-65,-98,-3}, 81), com.pp.gossiphub.Guard.d(new byte[]{102,71,-92,-123,-30}, 95) };
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-127,-86,72,103}, 198).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{101,95,-66,-99}, 80), com.pp.gossiphub.Guard.d(new byte[]{-86,-126,-26,-59,36}, 152), com.pp.gossiphub.Guard.d(new byte[]{106,74,-87,-120,-25,-58}, 91), com.pp.gossiphub.Guard.d(new byte[]{93,-73,-106,-11,-44,51}, 104), com.pp.gossiphub.Guard.d(new byte[]{-80,-112,-113,-18,-51,44,11}, 129), com.pp.gossiphub.Guard.d(new byte[]{-107,-14,-45,48,17,126,95}, 172) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-12,-98,-86,92,106,21}, 177).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-95,-125}, 148), com.pp.gossiphub.Guard.d(new byte[]{114,82,-79}, 67), com.pp.gossiphub.Guard.d(new byte[]{8,108,72}, 58), com.pp.gossiphub.Guard.d(new byte[]{9,107,74}, 60), com.pp.gossiphub.Guard.d(new byte[]{37,2,99}, 28), com.pp.gossiphub.Guard.d(new byte[]{6,103,68,-91}, 63) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{32,0,127}, 17), com.pp.gossiphub.Guard.d(new byte[]{-83,-121,-26}, 152), com.pp.gossiphub.Guard.d(new byte[]{47,13,108,75}, 30), com.pp.gossiphub.Guard.d(new byte[]{-107,-113,-18,-51}, 160), com.pp.gossiphub.Guard.d(new byte[]{10,98,70,-91,-124}, 56), com.pp.gossiphub.Guard.d(new byte[]{107,73,-88,-121,-26,-59}, 90) };
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-127,-86,72,103}, 198).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{69,-93,-126,-31}, 116), com.pp.gossiphub.Guard.d(new byte[]{19,117,84,-77}, 38), com.pp.gossiphub.Guard.d(new byte[]{-84,-120,-20,-53,42}, 158), com.pp.gossiphub.Guard.d(new byte[]{39,5,100,67,-94,-127}, 22), com.pp.gossiphub.Guard.d(new byte[]{33,3,98,65,-96,-97}, 20), com.pp.gossiphub.Guard.d(new byte[]{-71,-90,-121,-28,-59,34}, 128) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-106,-68,84,98,8,55}, 211).equals(activeKind)) presets = new String[] { "5", com.pp.gossiphub.Guard.d(new byte[]{-124,-31}, 181), com.pp.gossiphub.Guard.d(new byte[]{-120,-20}, 189), com.pp.gossiphub.Guard.d(new byte[]{103,68}, 94), com.pp.gossiphub.Guard.d(new byte[]{-83,-117,-19}, 159), com.pp.gossiphub.Guard.d(new byte[]{-120,-23,-42}, 177) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-90,-122}, 148), com.pp.gossiphub.Guard.d(new byte[]{-107,-13,-46}, 164), com.pp.gossiphub.Guard.d(new byte[]{112,84,-80}, 66), com.pp.gossiphub.Guard.d(new byte[]{-78,-106,-11}, 135), com.pp.gossiphub.Guard.d(new byte[]{98,66,-95,-128}, 83), com.pp.gossiphub.Guard.d(new byte[]{8,105,86,-73}, 49) };
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-31,-118,-88,71}, 166).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-1,-35,60,27}, 206), com.pp.gossiphub.Guard.d(new byte[]{-11,-17,-50,45}, 192), com.pp.gossiphub.Guard.d(new byte[]{99,69,-65,-98,-3}, 81), com.pp.gossiphub.Guard.d(new byte[]{-68,-100,-5,-38,57,24}, 141), com.pp.gossiphub.Guard.d(new byte[]{-128,-28,-61,34,1,96}, 181), com.pp.gossiphub.Guard.d(new byte[]{86,-73,-108,-11,-46,51}, 111) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-20,-124,-78,-72,71}, 131).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-32}, 177), com.pp.gossiphub.Guard.d(new byte[]{100,64}, 86), com.pp.gossiphub.Guard.d(new byte[]{-93,-123}, 150), com.pp.gossiphub.Guard.d(new byte[]{-117,-24}, 178), com.pp.gossiphub.Guard.d(new byte[]{94,-66,-102}, 108), com.pp.gossiphub.Guard.d(new byte[]{116,85,-78}, 77) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-75,-109,-14}, 132), com.pp.gossiphub.Guard.d(new byte[]{96,68,-93}, 85), com.pp.gossiphub.Guard.d(new byte[]{-78,-110,-15,-48}, 131), com.pp.gossiphub.Guard.d(new byte[]{44,8,103,70}, 25), com.pp.gossiphub.Guard.d(new byte[]{111,73,-85,-118,-23}, 93), com.pp.gossiphub.Guard.d(new byte[]{120,88,-73,-106,-11,-44}, 73) };
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66}, 157).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,93,-68,-101}, 78), com.pp.gossiphub.Guard.d(new byte[]{101,95,-66,-99}, 80), com.pp.gossiphub.Guard.d(new byte[]{70,-90,-126,-31,-64}, 116), com.pp.gossiphub.Guard.d(new byte[]{-3,-37,58,25,120,87}, 204), com.pp.gossiphub.Guard.d(new byte[]{88,-68,-101,-6,-39,56}, 109), com.pp.gossiphub.Guard.d(new byte[]{2,99,64,-95,-114,-17}, 59) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,90}, 75), com.pp.gossiphub.Guard.d(new byte[]{-94,-102}, 144), com.pp.gossiphub.Guard.d(new byte[]{-76,-112}, 129), com.pp.gossiphub.Guard.d(new byte[]{105,86}, 80), com.pp.gossiphub.Guard.d(new byte[]{10,98,70}, 56), com.pp.gossiphub.Guard.d(new byte[]{-10,-41,52}, 207) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{121,87,-74}, 72), com.pp.gossiphub.Guard.d(new byte[]{-5,-35,60}, 206), com.pp.gossiphub.Guard.d(new byte[]{103,69,-92,-125}, 86), com.pp.gossiphub.Guard.d(new byte[]{75,-83,-116,-21}, 126), com.pp.gossiphub.Guard.d(new byte[]{-28,-64,36,3,98}, 214), com.pp.gossiphub.Guard.d(new byte[]{-69,-103,-8,-41,54,21}, 138) };
        } else if (isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{25,119,86,-75}, 40), com.pp.gossiphub.Guard.d(new byte[]{28,120,87,-74}, 41), com.pp.gossiphub.Guard.d(new byte[]{115,85,79,-82,-115}, 65), com.pp.gossiphub.Guard.d(new byte[]{21,115,82,-79,-112,-113}, 36), com.pp.gossiphub.Guard.d(new byte[]{97,67,-94,-127,-32,-33}, 84), com.pp.gossiphub.Guard.d(new byte[]{37,2,99,64,-95,-114}, 28) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{52,-34,-22,-100,-86,85}, 113).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-84,-116}, 157), com.pp.gossiphub.Guard.d(new byte[]{-118,-30}, 184), com.pp.gossiphub.Guard.d(new byte[]{-79,-109}, 132), com.pp.gossiphub.Guard.d(new byte[]{13,106}, 52), com.pp.gossiphub.Guard.d(new byte[]{107,77,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{19,112,81}, 42) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-97,-3,-36}, 174), com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-48}, 162), com.pp.gossiphub.Guard.d(new byte[]{-119,-25,-58,37}, 184), com.pp.gossiphub.Guard.d(new byte[]{68,-96,-97,-2}, 113), com.pp.gossiphub.Guard.d(new byte[]{-93,-123,-1,-34,61}, 145), com.pp.gossiphub.Guard.d(new byte[]{16,112,111,78,-83,-116}, 33) };
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{16,39,-45,-10,-6}, 67).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,87,-74}, 72), com.pp.gossiphub.Guard.d(new byte[]{-82,-114,-19,-52}, 159), com.pp.gossiphub.Guard.d(new byte[]{-109,-11,-44,51}, 166), com.pp.gossiphub.Guard.d(new byte[]{-106,-10,-43,52,19}, 167), com.pp.gossiphub.Guard.d(new byte[]{92,-72,-105,-10,-43}, 105), com.pp.gossiphub.Guard.d(new byte[]{12,108,75,-86,-119,-24}, 61) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{107,4,38,-51}, 44).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{-26,-58,37,4}, 215), com.pp.gossiphub.Guard.d(new byte[]{3,101,68,-93}, 54), com.pp.gossiphub.Guard.d(new byte[]{91,-67,-105,-10,-43}, 105), com.pp.gossiphub.Guard.d(new byte[]{-128,-32,-33,62,29,124}, 177), com.pp.gossiphub.Guard.d(new byte[]{-31,-61,34,1,96,95}, 212), com.pp.gossiphub.Guard.d(new byte[]{-29,-63,32,31,126,93,-68}, 210) };
            else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-79}, 190).equals(activeKind)) presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{96,67,-94}, 84), com.pp.gossiphub.Guard.d(new byte[]{72,-88,-121,-26}, 121), com.pp.gossiphub.Guard.d(new byte[]{116,84,-77,-110,-15}, 69), com.pp.gossiphub.Guard.d(new byte[]{121,87,-74,-107,-12,-45}, 72), com.pp.gossiphub.Guard.d(new byte[]{7,97,64,-65,-98,-3}, 50), com.pp.gossiphub.Guard.d(new byte[]{83,-79,-112,-113,-18,-51,44}, 98) };
            else presets = new String[] { com.pp.gossiphub.Guard.d(new byte[]{98,66,-95}, 83), com.pp.gossiphub.Guard.d(new byte[]{42,8,103}, 25), com.pp.gossiphub.Guard.d(new byte[]{21,15,110}, 32), com.pp.gossiphub.Guard.d(new byte[]{126,95,-68}, 71), com.pp.gossiphub.Guard.d(new byte[]{-70,-98,-3,-36}, 143), com.pp.gossiphub.Guard.d(new byte[]{-86,-118,-23,-56,39}, 155) };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if (com.pp.gossiphub.Guard.d(new byte[]{60,-43,-11,-100}, 123).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{113,16,57}, 54).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-103,-79,69,119,29}, 213).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-89,83,118,122}, 195).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if (com.pp.gossiphub.Guard.d(new byte[]{111,8,42,-63}, 40).equals(kind)) inputDigits = goldDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{120,27,48}, 63).equals(kind)) inputDigits = gemDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{81,121,13,63,-43}, 29).equals(kind)) inputDigits = levelDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{66,117,29,56,-56}, 17).equals(kind)) inputDigits = serveDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if (com.pp.gossiphub.Guard.d(new byte[]{-118,-96,82,102,14}, 198).equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,-95,85,103,13,64,87,-45,-4,-124,-37}, 197) + maxCap + ")");
            btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-32,-70,-97,125,82,59,79,-62,-37,-30}, 181)));
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 8));
        } else if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-33,-12,-109,-73,75}, 156));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{118,38,5,-8,-54,-14,-78,127,70,32,30}, 55)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-119,-90,79,102,22,50,-96,-80,-98,-100,-79,86,117}, 167));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,70,48,72,-43,-55,-90,-113,102,86,50}, 205)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            }
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{15,36,-61,-25,-101,-57,41,5,7,34,-47,-23}, 76));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{0,16,15,-14,-60,-4,-72,117,80,54,4}, 65)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{103,15,37,45,-39,-28}, 34).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-74,71,109,96,19,59,-53,-7,-105}, 196));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_FUEL, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{101,51,18,-19,-39,-97,-104,-120,121,87}, 36)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{1,45,-50,-13,-21,-2,-46,60,104,25,54,-54,-14}, 67));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{83,65,32,3,-9,-115,-114,-124,101,90,60}, 18)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{113,18,52,-36,-22,-9,-75,90,125,29,33}, 60));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{59,-23,-56,-69,-113,53,119,60,27,-1,-61}, 122)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{38,-52,-28,-110,-104,-89}, 99).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-39,-25,-112,-93,87,4,16,55,-45,-25,-6}, 137));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{7,21,-12,-49,-69,-63,83,106,76,58,25}, 70)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-7,-109,-71,92,104,102,34,-63,-18,-111}, 140));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{0,16,15,-14,-60,-4,-68,127,84,43}, 65)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{31,56,-38,-15}, 88).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-40,-1,-101,-89}, 120));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{112,32,31,-30,-44,-20,-88,101,64,38,20}, 49)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-99,-73,67,119,22}, 180).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-86,76,114,96,112,94,-47,-11,-115,-65,74}, 196));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-32,-80,-81,-110,100,28,23,19,-17,-35,-92}, 161)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{99,15,16,45,-55,-7,-119,-87}, 33));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-27,-77,-110,109,89,31,28,18,-13,-56,-82,-100,106,68}, 164)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{102,15,19,58}, 33).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-56,-27,-128,-90,84}, 139));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{30,14,-19,-48,-94,-38,90,87,62,24,-26}, 95)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-97,-75,93,105,20}, 178).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-100,-90,75,108,10,34}, 169));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{6,22,-11,-56,-70,-62,82,84,94,51,20,-14,-38}, 71)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-42,-1,-126}, 116));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{35,-15,-48,-45,-89,-35,91,94,55,10}, 98)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-112,-78,89,28,116,90,-38,-9,-98,-72,70}, 192));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{23,5,-28,-33,-85,-47,83,64,39,3,-1}, 86)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-70,86,96,22,41}, 213).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{86,124,20,34,-56,-9}, 19));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{120,40,7,-6,-52,-12,-74,124,84,34,8,-9}, 57)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-54,-29,-98}, 112));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{19,1,-32,-61,-73,-51,75,78,39,26}, 82)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-61,-20,-114,-91}, 132).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-83,72,110,108}, 195));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-123,120,74,114,50,-1,-58,-96,-98}, 183)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{12,38,-62,-12,-126,-67}, 73).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{20,57,-34,-3,-15,-33,47,107,3,41,-39,-19,-112}, 85));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,102,80,104,38,-21,-56,-85}, 173)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-48,-7,-128}, 118));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-91,-104,106,18,22,21,-30,-35}, 151)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-118,-95}, 136).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{96,13,40,-50,-52}, 35));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{41,-9,-42,-87,-99,35,97,46,9,17,-19}, 104)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{13,41,-61,-9,-125,-70}, 72).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-100,-76,66,104,23,77,-93,-117,-120,-90,71,116,18}, 179));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{21,3,-30,-35,-87,-49,75,67,41,25,-19,-48}, 84)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-114,-89,90}, 172));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-110,-126,97,92,54,78,-54,-55,-90,-103}, 211)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-54,-29,-121,-82}, 141).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-88,79,107,23}, 200));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-23,-73,-106,105,93,99,33,-18,-55,-47,-83}, 168)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{123,19,57,-55,-3,-128}, 62).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-20,-102,-72,71,90,112,125,83,-69,-1,-105,-67,69,113,12}, 163));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{103,53,20,-17,-37,-31,-81,-121,103,90,57,21}, 38)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-78,91,102}, 216));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-30,-78,-111,108,102,30,26,25,-10,-55}, 163)));
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
            }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-111,-70,88,119}, 214).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-60,-29,-121,-69}, 108));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{61,-21,-54,-75,-127,55,117,58,29,-3,-63}, 124)));
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{44,-37,-17,-118,-66}, 127).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-114,-72,95,109,103,64,-91,-26,-116,-93,83,100,31,29,50,-43,-11,-6,-69,87,120,5,33}, 172));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{15,29,-4,-57,-77,-55,91,66,52,19,-31}, 78)));
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-115,-84,69}, 202).equals(kind)) {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-125,-88,87,3,106,50,-63,-39,-5,-3,-64,38,14,105,72,-66}, 167));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{116,36,3,-2,-56,-16,-88,107,64,63}, 53)));
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 8));
            } else {
                lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{-118,-96,72,126,12,51,-87,-128,-108,-89,67,97,99,94,-68,-109,-113,-18,-44}, 207));
                btnApply.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-7,-89,-122,121,77,115,55,-1,-43,-67,-119,116}, 184)));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-113,-89,87,101,115}, 195).equals(kind)) {
            label = isWaveholdMode() ? com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-113,125}, 187) : ((isRocketHit() || isPinJamMode() || isDragonDownMode() || isCrazyAimMode() || isPenguinFrostMode() || isDeepSeaDiverMode()) ? com.pp.gossiphub.Guard.d(new byte[]{-98,-104,106,77,44}, 205) : com.pp.gossiphub.Guard.d(new byte[]{87,95,47,29,-5}, 27));
            color = 0xFF0284C7;
            icon = VectorIcons.ICON_LEVEL;
        } else if (isRocketHit()) {
            label = com.pp.gossiphub.Guard.d(new byte[]{62,-41,-5,-110}, 121).equals(kind) ? com.pp.gossiphub.Guard.d(new byte[]{92,81,52,18,-24}, 31) : com.pp.gossiphub.Guard.d(new byte[]{73,85,58,19,-14,-62,-90}, 27);
            color = com.pp.gossiphub.Guard.d(new byte[]{51,-36,-2,-107}, 116).equals(kind) ? 0xFFD97706 : 0xFFE11D48;
            icon = com.pp.gossiphub.Guard.d(new byte[]{100,13,45,-60}, 35).equals(kind) ? VectorIcons.ICON_COIN : VectorIcons.ICON_ROCKET;
        } else if (isCcMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{53,-34,-4,-117}, 114).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-115,109,81}, 166); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-124,-82,-70,76,122,5}, 193).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{107,57,14,-26}, 45); color = 0xFF059669; icon = VectorIcons.ICON_FUEL; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{18,0,-31,-34,-72}, 80); color = 0xFF4F46E5; icon = VectorIcons.ICON_ROCKET; }
        } else if (isCmtMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-123,-82,76,91}, 194).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{62,-13,-46,-76,-118}, 125); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-17,-123,-115,-71,68}, 130).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-2,-71,-103,109,76}, 173); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{90,89,54,9}, 29); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPinJamMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71}, 184); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-48,-6,-106,-96,86,105}, 149).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-60,-38,-68,-126,48,0,110,33,-27,-35,-81,-102}, 148); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-35,-47,-78,-113,111,95,43,11}, 159); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDragonDownMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{114,27,63,-42}, 53).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-44,-39,-68,-102,96}, 151); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{100,14,26,44,-38,-27}, 33).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-45,-21,-33,-80,-107,117,91}, 128); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{2,1,-18,-47}, 69); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isWaveholdMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-109,-68,94,117}, 212).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59}, 204); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{83,123,17,33,-43,-24}, 22).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-7,-75,-97,107,95,46}, 188); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-31,-96,-119,112}, 166); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isCrazyAimMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-59,-54,-83,-115,113}, 134); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-15,-101,-81,91,98}, 160).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{91,84,53,24,-74,-102,-12,-74,124,84,34,8,-9}, 26); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{6,5,18,-19}, 65); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isPenguinFrostMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-121,-112,-78,89}, 192).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{52,-7,-36,-70,-128}, 119); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{5,17,59,-49,-5,-126}, 64).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{98,40,0,-10,-60,-69,-63,47,63,124,50,19,-24,-50}, 39); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{36,-25,-52,-77}, 99); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isDeepSeaDiverMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{62,-41,-5,-110}, 121).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-107,-102,125,93,33}, 214); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-36,-54,-88,-105,106,64,109,67,-85,-17,-89,-115,117,65,60}, 147); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-48,-45,-72,-121}, 151); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
        } else if (isGossipMode()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{127,24,58,-47}, 56).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{122,55,30,-8,-58}, 57); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{45,-40,-18,-115,-65}, 126).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{72,95,43,14,-14,-106,-106,-101,122,92}, 27); color = 0xFF059669; icon = VectorIcons.ICON_GIFT; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-1,-108}, 155).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{48,-13,-40,-89}, 119); color = 0xFFE11D48; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{-11,-95,-117,127,75,50}, 176); color = 0xFFEA580C; icon = VectorIcons.ICON_BOLT; }
        } else {
            if (com.pp.gossiphub.Guard.d(new byte[]{-117,-92,70,109}, 204).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-124,-119,108,74,48}, 199); color = 0xFFD97706; icon = VectorIcons.ICON_COIN; }
            else if (com.pp.gossiphub.Guard.d(new byte[]{8,43,-64}, 79).equals(kind)) { label = com.pp.gossiphub.Guard.d(new byte[]{-62,-63,-82,-111}, 133); color = 0xFF4F46E5; icon = VectorIcons.ICON_GEM; }
            else { label = com.pp.gossiphub.Guard.d(new byte[]{6,12,-28,-46,-40,-89}, 67); color = 0xFF059669; icon = VectorIcons.ICON_BOLT; }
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
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90), com.pp.gossiphub.Guard.d(new byte[]{-113,-124,99,71,59}, 204) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88), com.pp.gossiphub.Guard.d(new byte[]{58,-24,-59,-82,-127,119,81}, 104) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{58,-48,-30,-106,-66}, 118), com.pp.gossiphub.Guard.d(new byte[]{110,40,26,-3,-36}, 61) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCcMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{18,59,-33,-10}, 85), com.pp.gossiphub.Guard.d(new byte[]{107,40,15,-21,-41}, 40) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-108,-94,72,119}, 147), com.pp.gossiphub.Guard.d(new byte[]{-15,-93,-112,120}, 183) }); icons.add(new int[] { VectorIcons.ICON_FUEL, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-109,-72}, 183), com.pp.gossiphub.Guard.d(new byte[]{-37,-41,-72,-123,97}, 153) }); icons.add(new int[] { VectorIcons.ICON_ROCKET, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{125,21,57,-53,-31}, 49), com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-109,97,79}, 167) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCmtMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-87,73,96}, 199), com.pp.gossiphub.Guard.d(new byte[]{24,21,-16,-42,-92}, 91) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,122,22,32,-42,-23}, 21), com.pp.gossiphub.Guard.d(new byte[]{53,-16,-42,-92,-121}, 102) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{127,18,59}, 56), com.pp.gossiphub.Guard.d(new byte[]{-97,-110,123,70}, 216) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{4,34,-48,-32,-120}, 72), com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-83,-97,117}, 157) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPinJamMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-112,-71,89,112}, 215), com.pp.gossiphub.Guard.d(new byte[]{114,63,6,-32,-34}, 49) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{123,19,57,-55,-3,-128}, 62), com.pp.gossiphub.Guard.d(new byte[]{-9,-81,-117,119,3,109,65,-52,-10,-56,-72,-113}, 167) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{103,122,19}, 32), com.pp.gossiphub.Guard.d(new byte[]{-123,-119,106,87,55,7,-13,-45}, 199) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-16,-98,-84,92,116}, 188), com.pp.gossiphub.Guard.d(new byte[]{27,19,-25,-62,-95}, 72) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDragonDownMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-91,69,108}, 203), com.pp.gossiphub.Guard.d(new byte[]{124,49,20,-14,-56}, 63) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-102,-84,90,101}, 161), com.pp.gossiphub.Guard.d(new byte[]{-7,-67,-119,106,79,43,5}, 170) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-95}, 174), com.pp.gossiphub.Guard.d(new byte[]{18,17,-2,-63}, 85) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{50,-40,-22,-98,-74}, 126), com.pp.gossiphub.Guard.d(new byte[]{15,15,-5,-34,-67}, 92) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isWaveholdMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-89,75,98}, 201), com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-91,-123,121}, 142) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77), com.pp.gossiphub.Guard.d(new byte[]{98,40,0,-10,-60,-69}, 39) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-110}, 161), com.pp.gossiphub.Guard.d(new byte[]{-113,-126,107,86}, 200) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{33,-55,-3,-113,-91}, 109), com.pp.gossiphub.Guard.d(new byte[]{54,-31,-23,-37}, 97) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isCrazyAimMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-122,-81,-77,90}, 193), com.pp.gossiphub.Guard.d(new byte[]{61,-14,-43,-75,-119}, 126) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36), com.pp.gossiphub.Guard.d(new byte[]{-43,-34,-65,-98,48,0,110,40,-30,-50,-72,-114,113}, 148) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{107,14,39}, 44), com.pp.gossiphub.Guard.d(new byte[]{37,-28,-51,-52}, 98) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,47,-33,-19,-117}, 75), com.pp.gossiphub.Guard.d(new byte[]{119,55,3,-26,-59}, 36) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isPenguinFrostMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{124,21,53,-36}, 59), com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115}, 130) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{100,14,26,44,-38,-27}, 33), com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-119,121,77,48,72,-88,-122,-121,-117,108,81,53}, 174) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{15,34,-53}, 72), com.pp.gossiphub.Guard.d(new byte[]{-60,-57,-84,-109}, 131) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{124,10,56,-56,-32}, 48), com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-75,-108,119}, 150) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isDeepSeaDiverMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178), com.pp.gossiphub.Guard.d(new byte[]{41,-26,-63,-87,-107}, 106) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{28,54,-46,-28,-110,-83}, 89), com.pp.gossiphub.Guard.d(new byte[]{18,4,-30,-35,-68,-106,55,25,117,49,-3,-41,-93,-105,118}, 93) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-40,-5,-112}, 159), com.pp.gossiphub.Guard.d(new byte[]{44,-17,-60,-69}, 107) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{97,9,61,-49,-27}, 45), com.pp.gossiphub.Guard.d(new byte[]{78,72,58,29,-4}, 29) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else if (isGossipMode()) {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-17,-121,-83,85,97,28}, 170), com.pp.gossiphub.Guard.d(new byte[]{-34,-44,-68,-118,112,79}, 155) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFFEA580C });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-42,-1,-125,-86}, 145), com.pp.gossiphub.Guard.d(new byte[]{-1,-76,-109,119,75}, 188) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{122,13,53,-48,-32}, 41), com.pp.gossiphub.Guard.d(new byte[]{-21,-78,-124,99,81,115,49,-2,-39,-95}, 184) }); icons.add(new int[] { VectorIcons.ICON_GIFT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{124,31,52}, 59), com.pp.gossiphub.Guard.d(new byte[]{-1,-78,-101,102}, 184) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFFE11D48 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-123,-83,81,99,9}, 201), com.pp.gossiphub.Guard.d(new byte[]{-11,-67,-127,115,89}, 185) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
        } else {
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-128,-87,73,96}, 199), com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-85,-113,115}, 132) }); icons.add(new int[] { VectorIcons.ICON_COIN, 0xFFD97706 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-50,-28,-116,-70,64,127}, 139), com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-119,121,77,48}, 174) }); icons.add(new int[] { VectorIcons.ICON_BOLT, 0xFF059669 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-124,-89,76}, 195), com.pp.gossiphub.Guard.d(new byte[]{-60,-57,-84,-109}, 131) }); icons.add(new int[] { VectorIcons.ICON_GEM, 0xFF4F46E5 });
            items.add(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-121,-81,95,109,11}, 203), com.pp.gossiphub.Guard.d(new byte[]{-30,-88,-102,110,70}, 174) }); icons.add(new int[] { VectorIcons.ICON_LEVEL, 0xFF0284C7 });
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
                tvSel.setText(com.pp.gossiphub.Guard.d(new byte[]{118,33,15,-25,-62,-76,-70,-102}, 37));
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
        android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{60,27,-43,-59,-96,-105,89,73,45,0}, 76), MODE_PRIVATE);
        boolean stealth = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-30,-60,-86,-113,97,88,35,53,-31,-63,-93,-125,90,70,54,0,-29,-52,-38}, 145), false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_EYE, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{20,18,-2,-35,-67,-103,55,21,-76,-43,29,81,118,104,46,-51,-22,-39,106,14,67,7,-96,-78,-92,-60,9,65,102,111,-34,-3,-102,-57,-102,63,6,55,81,-118,-44,-11,-27,113,22,113,14,-86,-77,107,-118,46,2,-22,6,-94,-113,99,-126,39,12,95,120,67,-4,-99,-22,89,120,17,73,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-32,73,104,1,83,5,-94,-109,-94,-57,50,127,25,90,-36,-5,-100,-14,-104,49,9,53,82,-93,-46,-10,-9,-81,78,107,106,-21,-116,-15,-120,33,10,37,67,-124}, 92)));
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-93,119,82,41,39,-5,-33,-74}, 190), MODE_PRIVATE);
            String tg = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{117,87,63,24,-2,-16,-70,-120,96,78,45,27,-23,-54}, 20), "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-61,-65}, 141))) {
                if (tg.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-19,-48,-73,-110,114,26,16,113,9,-78,-42,-65,-42}, 133))) tg = "@" + tg.substring(com.pp.gossiphub.Guard.d(new byte[]{95,34,1,-28,-64,-24,-34,63,91,96,0,-23,-124}, 55).length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-56,-27,-86,-124,103,72,47,14,-18,-6,-57,-24,-56}, 136);
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = com.pp.gossiphub.Guard.d(new byte[]{4,-1,-34,-71,-101,61,9,106,16,-83,-49,-92,-49}, 108) + h;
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-40,-90,-100,102,82,44,11,-19}, 170), 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-32,-34,-92,-114,122,68,35,5,-45}, 146), 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{-24,-39,-72,-108,114,110}, 155), 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{3,-20,-49,-95,-119,82}, 112), 1f, 0.86f, 1.16f);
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
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{77,62,29,-9,-33,-127}, 62), 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, com.pp.gossiphub.Guard.d(new byte[]{18,-29,-2,-46,-72,-91}, 97), 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_INFO, 0xFF4F46E5, 13, activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-105,-111,-128,125,87,55}, 183)));
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow(VectorIcons.ICON_BOLT, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-23,-96,-106,116,22,20,24,-1}, 186),
                com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-118,109,71,34,20,12,-66,-55,-77,-37}, 166) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-29,-114,104,86,90,126,47,-35,-10,-6,-33,56,80,55,24,-15,-109,-95,-112,102,74,61,77,-19,-34,-66,-122,101,70,50,12,-25,-62,-82,-115,121,63,-36,-35,-24,-69,-64,-68,-118,120,22,56,21,-3,-57,-80,-100,47,93,46,13,-27,-118,-89,-115,98,66,32,0,-83}, 195));

        if (isRocketHit()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-115,-126,101,69,57,73,-82,-121,-108,-118,103,72,39,21,-13}, 206),
                    com.pp.gossiphub.Guard.d(new byte[]{-3,-91,-120,97,9,11,8,-17,-53,-73,-61,109,83,96,13,17,-2,-41,-66,-114,106,24,49,4,-6,-39,-13,-122,121,85,111,10,-1,-61,-69,-114,102,95,41,74,-91,-63,-83,-106,100,82,31,63,19,-27,-101,-84,-104,116,66,51,85,-11,-35,-74,-47,100,78,62,77,-51,-37,-70,-123,113,7,41,23,-92,-17,-83,-126,107,63,104,60,16,-18,-33,-9}, 173));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{104,46,24,-1,-46,-10,-73,109,67,51,2,-29,-113,-26,-96,109,83,106,37,-2,-119,-26,-41,49,19,107}, 59),
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-39,-73,-97,122,76,119,37,-31,-43,-76,-105,49,86,61,1,-32,-116,-65,-126,108,8,35,20,-22,-44,-89,-115,118,78,19,126,24,-14,-49,-65,-117,56,67,55,7,-13,-42,-90,-47,99,91,47,10,-23,-117,-30,-40,37,21,115,85,-83,-125,-93,-113,100,63,74,60,12,-69,-17,-73,-108,120,85,62,84,-33,-60,-1}, 157));
            addGuideRow(VectorIcons.ICON_ROCKET, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{56,-19,-61,-71,-40,82,90,32,20,-80,-119,-18,-66,124,78,47,13}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-24,-40,-25,-89,112,80,44,79,-57,-55,-51,-69,-35,104,84,122,10,-20,-42,-92,-127,52,65,51,1,-7,-53,-18,-116,121,95,37,73,-18,-50,-76,-128,42,3,22,0,-16,-65,-19,-83,-103,126,94,121,12,-8,-106,-90,-125,122,70,50,24,-81,-3,-84,-118,110,10,97,95,-75,-106,-88,-105,42,2,110,64,57,-1,-50,-88,-37,50,13,106,71,-5,-58,-3,-45,61,17,4,26,-4,-49,-93,-53,34,24,112,87,-21,-42,-19,-51}, 106));
        } else if (isCcMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117,9,100,37,-9,-60,-84,-1,-40,61,126,52,21,-22,-52}, 138),
                    com.pp.gossiphub.Guard.d(new byte[]{125,53,19,-12,-55,-68,-40,84,89,60,26,-32,-98,-15,-74,122,75,33,76,-28,-40,-23,-86,104,73,54,16,-93,-60,-77,-113,-110,62,73,52,30,-70,-35,-86,-104,102,81,59,4,-4,-111,-79,-127,106,13,56,10,-6,-119,-119,-105,118,73,61,67,-19,-45,-32,-109,-111,126,87,123,44,-8,-44,-94,-109,53,82,60,0,-79,-39,-95,-120,100,66,34,30,-20,-120,-81,-119,105,64,109}, 62));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-57,-49,-65,-115,107,6,7,29,-13,-61,-78,-109,-33,54,112,61,3,-70,-11,-82,-39,54,4,100,67,-69}, 139),
                    com.pp.gossiphub.Guard.d(new byte[]{-19,-72,-112,126,89,45,88,-37,-45,-93,-111,127,30,113,21,-31,-38,-88,-98,43,94,40,26,-32,-61,-79,-60,111,71,55,5,19,-66,-107,-19,-42,43,9,104,94,-74,-44,-70,-105,50,69,49,31,-82,-8,-94,-121,101,74,35,71,-54,-45,-22,-61,75,79,54,62,18,-12,-40,-5,-106,124,78,50,26,-26,-108,-79,-105,104,95,33,10,-83,-99,-5,-38,41,73,53,3,-91,-58,-81,-115,98,75,90,58,83}, 190));
            addGuideRow(VectorIcons.ICON_CAR, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-15,-70,-102,98,1,15,24,-32,-34,-94,-58,35,4,1,13,-18,-45,-53,-2,-68,112,87}, 176),
                    com.pp.gossiphub.Guard.d(new byte[]{-35,-44,-93,-59,70,76,45,18,-12,-65,-1,-79,-112,59,85,55,88,-37,-45,-93,-111,127,18,60,31,-21,-53,-19,-104,100,10,59,13,-31,-49,-87,-120,35,67,45,12,95,-19,-55,-67,-113,105,25,57,3,-74,-38,-70,-112,119,29,112,0,-4,-115,-72,-124,109,78,36,2,-90,-28,-79,-105,109,12,4,45,23,-21,-39,-5,-47,57,107,39,19,-16,-48,-3}, 136));
        } else if (isCmtMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-122,-117,106,76,50,76,95,-51,-56,-82,-100,127,25,126,87,-47,-48,-71,-128}, 197),
                    com.pp.gossiphub.Guard.d(new byte[]{-62,-40,-77,-124,46,75,62,4,-25,-119,-68,-113,99,5,32,17,-19,-47,-92,-80,-119,115,16,123,31,-9,-52,-78,-124,53,85,61,11,-79,-47,-94,-127,120,66,63,74,-26,-38,-25,-106,119,65,48,7,-11,-116,-97,-65,-109,120,27,46,24,-24,-105,-105,-123,100,95,43,81,-1,-35,-18,-95,99,72,33,73,-34,-58,-86,-112,97,13}, 146));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-108,100,76,31,28,4,-20,-38,-87,-118,56,31,27,20,-20,-109,-98,-121,62,15,124,93,-68,-126}, 164),
                    com.pp.gossiphub.Guard.d(new byte[]{106,61,27,-13,-42,-96,-45,94,84,38,10,-30,-127,-20,-114,100,93,45,21,-90,-55,-95,-107,103,77,96,119,79,-80,-114,-21,-54,48,24,54,24,-15,-108,-89,-109,97,16,26,0,-31,-61,-88,-127,41,100,49,72,-91,-15,-83,-111,116,80,79,49,15,-24,-34,-66,-39,112,94,49,29,-76,-33,-73,-121,117,67,61,77,-19,-39,-81,-55,106,75,41,6,-17,-58,-90,-63,115,126,88,56,16,-30,-108}, 57));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-123,-106,118,78,109,11,31,-19,-100,-3,-38,74,72,50,19,-15}, 196),
                    com.pp.gossiphub.Guard.d(new byte[]{18,4,-12,-125,-125,-108,116,112,19,9,29,-21,-102,-83,-105,55,87,32,0,-4,-33,-80,-124,106,14,57,13,-5,-39,-23,-119,105,66,101,23,-12,-53,-75,-125,-105,62,110,61,29,-1,-103,-9,-41,80,84,39,7,-78,-98,-16,-69,123,95,46,4,-86,-38,-72,-126,99,65,100,2,-20,-40,-76,-74,-109,120,18}, 70));
        } else if (isPinJamMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-20,-95,-124,98,88,102,73,-40,-50,-88,-106,36,5,98,35,-17,-16,-51,-87,-103,105,73}, 175),
                    com.pp.gossiphub.Guard.d(new byte[]{41,-15,-44,-67,-43,87,92,59,31,-29,-125,-18,-67,101,69,57,73,-89,-121,-118,-116,114,70,49,65,-17,-19,-98,-97,-109,116,73,45,29,-27,-59,-11,-110,97,93,60,80,-21,-36,-94,-100,111,69,62,6,-89,-128,-27,-112,98,82,97,33,15,-18,-47,-91,-37,117,75,120,59,-7,-42,-65,-45,68,80,60,26,-21,-125}, 121));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-34,-71,-104,60,121,35,9,-7,-60,-91,-43,60,126,51,9,-80,-29,-72,-61,44,25,127,89,-95}, 129),
                    com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-65,-105,114,68,111,61,-7,-51,-84,-113,37,8,34,8,-15,-63,-79,-62,117,65,77,57,24,-24,-101,-87,-115,121,80,51,85,-68,-126,-1,-61,37,31,103,77,-19,-59,-82,-55,124,70,54,69,-47,-51,-82,-114,99,116,30,17,10,-75}, 149));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{12,25,-1,-59,-28,-68,102,86,101,66,-93,-15,-79,-123,-102,122}, 77),
                    com.pp.gossiphub.Guard.d(new byte[]{-21,-65,-115,60,122,47,13,-9,-102,-126,-108,100,19,38,30,-80,-50,-69,-103,99,70,43,29,-19,-121,-78,-124,116,80,98,0,-18,-5,-98,-82,-117,114,78,58,16,-73,-27,-76,-110,118,18,126,80,-55,-49,-66,-104,43,5,105,60,-14,-44,-89,-117,35,81,49,5,26,-6,-99,-67,-107,99,77,49,26,-13,-101}, 191));
        } else if (isDragonDownMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{36,-23,-52,-86,-112,46,1,19,43,31,-16,-43,-75,-101,57,30,119,49,-16,-39,-96}, 103),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-28,-49,-96,-54,74,71,46,8,-10,-120,-29,-79,117,65,82,55,19,-3,-101,-75,-117,56,112,51,24,-25,-109,-76,-125,127,66,110,9,-2,-60,-70,-115,103,80,40,69,-94,-125,-74,-128,112,63,127,45,12,-9,-61,-7,-105,101,22,25,27,-16,-39,-15,-90,110,66,56,9,-91}, 110));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-45,-21,-33,-70,-103,59,120,32,8,-10,-59,-90,-44,59,127,48,8,-81,-30,-69,-62,43,24,124,88,-82}, 128),
                    com.pp.gossiphub.Guard.d(new byte[]{42,-3,-37,-77,-106,96,19,1,5,-15,-56,-85,-63,44,78,36,29,-19,-43,-26,-111,101,81,37,4,-12,-65,-51,-87,-99,124,95,121,80,-90,-101,-25,-63,35,27,113,17,-31,-54,-19,-104,106,90,105,61,-23,-54,-86,-121,104,2,13,22,81}, 121));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-55,-46,-78,-118,41,119,35,17,-96,-71,-98,-114,-116,126,95,61}, 136),
                    com.pp.gossiphub.Guard.d(new byte[]{126,40,24,-89,-25,-80,-112,108,15,21,1,15,-66,-55,-77,-37,123,76,44,24,-5,-44,-96,-106,50,69,49,31,-3,-115,-83,-123,110,9,59,16,-17,-47,-89,-117,34,114,33,57,27,-67,-109,-5,-68,120,75,35,86,-70,-108,-121,-121,99,82,32,78,-2,-36,-82,-113,109,8,38,8,-4,-48,-86,-113,100,14}, 42));
        } else if (isWaveholdMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-26,-85,-118,108,82,108,127,59,-13,-39,-87,-99,96,24,113,86,-46,-47,-66,-127}, 165),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-28,-49,-96,-54,74,71,46,8,-10,-120,-29,-89,111,69,77,57,4,-68,-44,-88,-39,95,82,59,6,-76,-43,-96,-98,125,15,42,31,-29,-37,-82,-122,127,73,102,67,-92,-41,-93,-111,32,94,78,45,16,-30,-102,-74,-118,55,122,58,23,-8,-110,-121,-111,99,91,40,66}, 110));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-101,-118,124,76,104,37,-1,-43,-91,-112,113,1,104,18,31,-27,-100,-105,-116,55,24,101,67,-91,-99}, 204),
                    com.pp.gossiphub.Guard.d(new byte[]{-8,-81,-123,109,68,50,69,-45,-62,-76,-124,44,63,91,51,8,-2,-56,-7,-116,118,68,50,17,-25,-110,-90,-111,121,75,109,68,-70,-121,-5,-35,55,15,101,5,-19,-58,-31,-108,-98,110,29,9,21,-10,-42,-69,-100,54,121,34,93}, 171));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{86,67,33,27,-66,-26,-80,-128,47,8,109,63,-5,-49,-84,-116}, 23),
                    com.pp.gossiphub.Guard.d(new byte[]{-30,-76,-124,51,115,36,4,-32,-125,-103,-115,123,10,61,7,-89,-57,-80,-112,108,79,32,20,26,-66,-55,-67,-117,105,25,57,25,-14,-107,-89,-124,123,69,51,7,-82,-2,-83,-115,111,9,103,71,-64,-60,-73,-105,34,14,96,11,11,-17,-34,-76,-38,106,72,50,19,-15,-108,-78,-100,104,68,38,3,-24,-126}, 182));
        } else if (isCrazyAimMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-126,-113,-106,112,78,112,91,-37,-44,-75,-104,54,19,116,52,-9,-36,-93}, 193),
                    com.pp.gossiphub.Guard.d(new byte[]{98,56,19,-28,-114,-114,-125,98,68,58,68,-89,-25,-88,-119,108,2,110,64,58,-16,-40,-82,-100,99,25,55,5,-74,-14,-79,-98,97,17,54,29,-31,-64,-20,-113,120,70,56,3,-23,-46,-86,-61,36,1,52,62,14,-67,-3,-85,-118,117,65,119,25,-25,-108,-97,-99,114,91,111,56,-20,-64,-66,-113,39}, 50));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-103,-99,105,64,35,69,-58,-38,-78,-128,115,108,30,117,49,-6,-62,-7,-76,97,24,117,70,-90,-126,-8}, 202),
                    com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-86,-128,103,87,98,50,-12,-2,-39,-72,-48,59,95,55,12,-14,-60,-11,-128,114,64,54,21,-5,-114,-66,-104,106,77,44,72,-81,-105,-24,-42,54,18,104,64,30,-16,-39,-4,-113,123,73,120,34,-8,-39,-69,-112,121,17,28,25,-96}, 136));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{85,70,38,30,-67,-5,-81,-99,44,13,106,58,-8,-62,-93,-127}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{-125,-105,101,20,18,7,-27,-33,-30,-70,108,92,107,30,-26,-120,-90,-109,113,75,46,3,-11,-59,-97,-86,-100,108,72,122,24,-10,-45,-10,-122,99,90,38,18,-8,-113,-99,-116,106,78,106,70,-88,-31,-89,-106,112,3,109,65,-44,-22,-52,-65,-109,59,73,41,29,-14,-46,-11,-107,125,75,37,25,-30,-53,-29}, 215));
        } else if (isPenguinFrostMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-26,-85,-118,108,82,108,127,59,-13,-39,-87,-99,96,24,113,86,-46,-47,-66,-127}, 165),
                    com.pp.gossiphub.Guard.d(new byte[]{-103,-127,100,77,101,39,-20,-53,-81,-109,-45,62,120,50,30,-24,-34,-95,-41,57,21,22,28,-3,-62,-92,-49,97,95,108,44,-17,-60,-69,-57,96,87,43,14,-94,-59,-78,-80,-114,121,83,44,20,-71,-98,-9,-126,116,68,115,51,-31,-64,-93,-105,45,67,57,74,-59,-57,-92,-115,37,114,34,14,-12,-59,-111}, 201));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-17,-81,-101,126,93,119,52,-20,-60,-78,-127,98,16,103,35,-20,-44,-21,-90,127,6,103,84,-80,-108,-22}, 188),
                    com.pp.gossiphub.Guard.d(new byte[]{28,11,-31,-55,-88,-98,41,123,51,7,-30,-63,-17,-62,100,78,75,59,15,-68,-49,-69,-117,127,82,34,85,-25,-57,-77,-106,117,15,102,92,-95,-103,-1,-39,33,7,39,11,-32,-125,-74,-128,112,63,107,51,16,-12,-39,-78,-40,91,64,123}, 79));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-59,-42,-74,-114,45,75,95,45,92,-67,-102,-118,-120,114,83,49}, 132),
                    com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-90,-43,85,70,38,30,-67,-5,-81,-99,44,95,37,73,-23,-46,-78,-118,105,66,54,4,-96,-21,-33,-83,-113,59,91,55,28,-73,-59,-94,-99,103,81,57,80,-36,-49,-85,-119,43,5,105,46,-26,-43,-79,-60,44,2,21,21,13,-4,-46,-4,-120,106,92,61,19,-74,-44,-70,-118,102,88,61,10,-96}, 152));
        } else if (isDeepSeaDiverMode()) {
            addGuideRow(VectorIcons.ICON_COIN, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-127,105,85,105,68,-52,-38,-72,-121,-102,112,29,122,91,-35,-36,-75,-124}, 170),
                    com.pp.gossiphub.Guard.d(new byte[]{14,20,-1,-48,-6,-70,119,94,56,6,-72,-109,-99,-119,105,72,43,3,-84,-124,-22,-84,102,66,52,2,-3,-125,-83,-109,32,88,91,48,15,-69,-36,-85,-105,122,22,49,6,-4,-62,-75,-97,120,64,109,74,-85,-34,-88,-104,39,103,53,20,-17,-37,-31,-113,-115,62,113,51,24,-15,-103,-114,-106,122,64,49,93}, 94));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{101,33,21,-12,-41,-15,-78,118,94,44,31,-8,-118,-31,-91,102,94,101,40,-11,-116,-31,-46,-54,46,20}, 54),
                    com.pp.gossiphub.Guard.d(new byte[]{-20,-69,-111,121,88,46,89,-53,-61,-73,-110,113,31,114,20,-2,-37,-85,-97,44,95,43,27,-17,-62,-78,-59,119,87,35,6,-27,-65,-106,-20,-47,41,15,105,81,-73,-41,-69,-112,51,70,48,0,-81,-5,-93,-128,100,73,34,72,-53,-48,-21}, 191));
            addGuideRow(VectorIcons.ICON_BOLT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{16,5,-5,-63,-32,-72,106,90,105,78,-89,-11,-75,-127,102,70}, 81),
                    com.pp.gossiphub.Guard.d(new byte[]{-55,-35,-85,-38,88,77,35,25,-72,-32,-78,-126,49,68,32,78,-20,-39,-65,-123,100,73,51,3,-91,-48,-94,-110,114,0,94,48,25,-68,-56,-83,-112,108,84,62,85,-57,-46,-76,-108,48,0,110,43,-19,-40,-66,-55,39,7,18,16,-10,-63,-83,-63,115,111,91,56,24,-69,-37,-73,-127,99,95,56,17,-67}, 157));
        } else {
            addGuideRow(VectorIcons.ICON_BOLT, 0xFFEA580C, com.pp.gossiphub.Guard.d(new byte[]{47,-25,-51,-75,-127,124,8,99,33,-18,-55,-47,-83,-35,58,27,29,28,-11,-60}, 106),
                    com.pp.gossiphub.Guard.d(new byte[]{46,-5,-39,-93,-58,121,80,38,4,-11,-123,-85,-115,34,67,47,62,12,-7,-110,-5,-86,112,91,60,86,-13,-58,-68,-97,49,84,61,1,-3,-56,-92,-99,103,8,97,70,-15,-59,-77,-62,64,80,79,50,4,-68,-44,-88,-39,84,88,53,30,-76,-27,-77,-99,101,74,96,77,-92,-22,-92,-99,97,10,4,4,-22,-125,-74,-120,112,37,30,26,25,-10,-55,-7,-60,42,22,97,68,-93,-98,-15,-75,97,75,63,11,-14,-118,-11,-43,39,21,117,84,-86,-116}, 111));
            addGuideRow(VectorIcons.ICON_GIFT, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{47,-2,-56,-81,-99,55,16,117,54,-4,-45,-93,-108,47,109,34,5,-27,-118,-117,-121,104,85,49}, 124),
                    com.pp.gossiphub.Guard.d(new byte[]{98,53,3,-21,-50,-72,-53,89,76,58,17,-29,-123,-121,-116,107,79,108,127,27,-13,-56,-66,-120,57,9,103,70,-91,-124,-13,-38,126,66,111,15,-29,-43,-21,-119,124,91,51,9,-24,-124,-96,-115,104,78,31,40,28,-16,-50,-65,-48,56,17,118,1,-11,-61,-14,-80,96,95,34,20,-84,-8,-81,-101,126,66,104,69,-63,-43,-89,-109,121,63,93,40,15,-17,-43,-76,-99,101,22,6,17,-31,-60,-76,-48,127,79,52,31,-85,-59,-68,-100,39,95,42,17,-15,-126,-75,-127,-115,121,88,40,91,-7,-42,-79,-103,101,21,114,83,-16,-34,-79,-99,106,13,47,4,-29,-57,-24,-125,116,74,52,16,-94,-61,-81,-80,-115,105,28,47,21,-71,-109,-30,-58,37,21}, 49));
            addGuideRow(VectorIcons.ICON_LEVEL, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{118,60,14,-14,-38,-11,-74,106,66,48,3,-4,-114,-27,-95,106,82,105,36,-15,-120,-27,-42,51,18,104}, 58),
                    com.pp.gossiphub.Guard.d(new byte[]{-2,-87,-121,111,74,60,71,-54,-64,-78,-122,110,1,41,49,94,-7,-50,-76,-118,125,87,32,24,-71,-108,-74,-100,101,85,61,78,-7,-51,-71,-115,108,92,103,10,-32,-46,-90,-114,33,8,14,115,79,-84,-117,-13,-39,121,89,50,85,-32,-46,-94,-47,69,65,34,2,-17,-64,-22,-91,126,9}, 173));
            addGuideRow(VectorIcons.ICON_AI_PLAY, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-45,-8,-16,-82,123,89,35,75,-38,-59,-87,-98,38,3,100,48,-14,-60,-91,-69}, 146),
                    com.pp.gossiphub.Guard.d(new byte[]{-123,-111,127,14,12,37,-85,-21,-68,-100,104,6,21,8,-30,-37,-31,-56,-117,107,79,50,8,-70,-2,-86,-110,115,91,116,4,-6,-44,-66,-49,79,100,108,36,-60,-128,-24,-109,105,5,39,17,-29,-57,-76,-1,-40,61,79,62,8,-17,-35,-9,-103,103,80,54,0,-30,-112,-82,-101,121,67,38,11,-3,-63,-92,-121,105,72,58,76,-95,-13,-49,-69,-104,120,27,57,0,-5,-37,-77,-122,52,96,51,23,-11,-113,-26,-38,62,27,39,26,-95,-121,-23,-59,66,66,49,21,-96,-73,-118,-17,-52,118,73,112,88,-72,-106,-127,-127,97,80,62,80,-89,-97,-11,-36,102,89,96,70}, 209));
        }
        addGuideRow(VectorIcons.ICON_SAVE, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{119,34,20,-28,-128,-3,-65,-98,119,78,42,89,-66,-105,-124,-112,103,71,61,3,-11}, 36),
                com.pp.gossiphub.Guard.d(new byte[]{26,29,-24,-116,-119,-117,106,67,50,22,-91,-9,-94,-108,100,0,80,48,93,-24,-45,-65,-39,121,71,38,82,-25,-109,-75,-112,125,74,110,29,-19,-52,-81,-55,106,66,32,10,-10,-58,-30,-125,105,120,30,56,24,-14,-50,-86,-40,100,89,117,13,-4,-57,-15,-109,110,64,109,30,-18,-39,-67,-121,117,67,101,13,-19,-126,-16,-64,-117,127,77,124,26,-12,-64,-84,-98,123,80,122}, 79));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(activeKind)) goldDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{51,-42,-1}, 116).equals(activeKind)) gemDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{53,-35,-31,-109,-71}, 121).equals(activeKind)) levelDigits = inputDigits;
        else if (com.pp.gossiphub.Guard.d(new byte[]{5,48,-58,-27,-105}, 86).equals(activeKind)) serveDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-17,-120,-86,65}, 168).equals(activeKind)) return goldLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-124,-83}, 162).equals(activeKind)) return gemLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{-99,-88,94,125,15}, 206).equals(activeKind)) return serveLocked;
        if (com.pp.gossiphub.Guard.d(new byte[]{31,55,-57,-11,-125}, 83).equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if (com.pp.gossiphub.Guard.d(new byte[]{-42,-4,-114,-78,90}, 154).equals(activeKind)) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{126,52,21,-22,-52,-9,-73,121,88}, 60)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, Color.WHITE, 13, com.pp.gossiphub.Guard.d(new byte[]{-63,-61,-88,-127,41,103,9}, 141)));
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 8));
        } else {
            btnLock.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFF334155, 13, com.pp.gossiphub.Guard.d(new byte[]{6,6,-21,-52,-26,-77,101,79,55,4}, 74)));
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
            com.pp.gossiphub.Guard.d(new byte[]{-89,-44,-65,-106,112,70,47,78,-30,-10,-48,-14,-113,110}, 136), com.pp.gossiphub.Guard.d(new byte[]{-81,-20,-57,-82,-120,126,87,118,0,-11,-33,-69,-37,96,71}, 128), com.pp.gossiphub.Guard.d(new byte[]{98,31,-23,-61,-89,-57,116,83}, 77), com.pp.gossiphub.Guard.d(new byte[]{27,32,7,-66,-46,-90,-128,34,95,62}, 52),
            com.pp.gossiphub.Guard.d(new byte[]{-126,-70,-114,100,77,39,21,-87,-57,-83,-115,45,82,53}, 173), com.pp.gossiphub.Guard.d(new byte[]{18,56,26,-18,-40,-9,-106,114,87,123,24,-31,-60,-1,-115,103,67,99,24,-1}, 61), com.pp.gossiphub.Guard.d(new byte[]{-101,-73,-109,101,81,96,15,-23,-50,-28,-117,121,7,37,15,-21,-117,-80,-105}, 180)
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return com.pp.gossiphub.Guard.d(new byte[]{-11,-48}, 134);
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                int svcPid = android.os.Process.myPid();
                String oomCmd = com.pp.gossiphub.Guard.d(new byte[]{-76,-109,103,65,109,65,-71,-102,-7,-56,57,6,106,20,-15,-51,-94,-49}, 209) + svcPid + com.pp.gossiphub.Guard.d(new byte[]{84,-11,-42,-75,-88,101,86,59,1,-9,-18,-79,-117,100,13,126,85,-91,-51,-83,-111,41,75,49,15,-18,-102,-32,-70,-99,117,83,123,75,-84,-120,-9,-56,53,27,35,0,-2,-45,-32,-54,41,3,36,5,-28,-9,-76,-123,106,86,38,61,-32,-60,-43,-2,-49,34,20,62,28,-18,-104,-72,-128,120,95,88}, 123);
                String launchCmd = com.pp.gossiphub.Guard.d(new byte[]{33,-51,-31,-20,-115,-83,93,111,18,68}, 98) + apkPath + com.pp.gossiphub.Guard.d(new byte[]{15,97,30,-11,-40,-66,-116,101,8,36,12,-22,-116,-93,-111,112,64,78,47,19,-8,-33,-86,-117,55,25,38,13,-32,-58,-76,-99,32,76,36,2,-85}, 47) + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), com.pp.gossiphub.Guard.d(new byte[]{7,37,-42,-126,-10}, 82)));
                    coreOut.write(oomCmd);
                    coreOut.write(launchCmd);
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-72,76,107,4,45,-5}, 174) + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{39,-47,-16,-126,-95,73,42}, 102));
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{27,45,-52,-10,-107,-67}, 90).equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), com.pp.gossiphub.Guard.d(new byte[]{114,18,35,-87,-101}, 39)));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, com.pp.gossiphub.Guard.d(new byte[]{0,32,-43,-97,-23}, 85));

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, com.pp.gossiphub.Guard.d(new byte[]{44,-52,-15,-5,-51}, 121)));
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{15,62,-50,-2,-103,-70,83,73}, 92) + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{55,-63,-32,-110,-79,89,58}, 118));
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !com.pp.gossiphub.Guard.d(new byte[]{58,-50,-19,-103,-76,94}, 123).equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, com.pp.gossiphub.Guard.d(new byte[]{-24,-120,-67,55,1}, 189)));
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
                ui.post(() -> tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-57,-51,-94,-126,37,118,44,13,-11,-128,-48,-84,-35,74,82,40,13,-19,-42,-70,-43,89,82,33,5,-11,-35,-18,-59,94,68,37,29,-88,-24,-120,-52,42}, 137))));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write(com.pp.gossiphub.Guard.d(new byte[]{69,102,27,37,-102}, 20));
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
                ui.post(() -> tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-121,98,79,81,48,24,-1,-49,-77,-105,127,25,120,91}, 195)));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-18,-83}, 178), -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-123,-103,-100,113,94}, 191)) && attachRetries < 5) {
                attachRetries++;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{118,1,22,42}, 33), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{9,28,-11,-49,-77,-105,127,23,48,26,-26,-109}, 94) + activeGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-16,-101,97,13,42,2,-28,-64,-69,-113,38,73,43,2,-26,-56,-82,-72,-48,51,18}, 208));
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd(com.pp.gossiphub.Guard.d(new byte[]{-108,-96,71,115,18,56}, 213));
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{46,-34,-5,-99,-95}, 124), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-56,-88,-117,97,64,54,4,-28,-65,92,93,94,59,123,44,12,-8,-101,-122,-115,125,81,56,30,-24,-114,-95,-123,125,79,105,12,-26,-46,-92,-54,45,12}, 136));
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, isGossipMode() ? 1600L : 700L);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-62,-28}, 131).equals(tag) && parts.length >= 6) {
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
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-93,-104,110,88,105,15,-26,-53,-96,-60,97,77,32,18,27,-66,-37,-75,-119,105,77,116,87,-30,-35,-79,-99,50,69,49,31,-82,-2,-75,-123,105,9,9,11,-22,-117}, 174));
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if (com.pp.gossiphub.Guard.d(new byte[]{-119,-95,85,103,13}, 197).equals(activeKind)) {
                    lblTarget.setText(com.pp.gossiphub.Guard.d(new byte[]{120,22,36,-44,-4,-17,-58,64,109,19,74}, 52) + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-14,-60,-86,-115,99,6,101,-122,3,0,-31,-64,-68,113,84,50,8,-96,-103}, 108) + cn + com.pp.gossiphub.Guard.d(new byte[]{56,23,42,85,-76,-1,-92,-33}, 24) + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{8,28,-7,-45,-81,-43,-10,-77,-16,81,-61,-54,-94,-120,111,95,106,42,-25,-50,-88,-106,36,12,98,51,-17,-4,-43,-72,-120,104,26,118,88,-60,-62,-76,-109,118,18,119,80,-50,-34,-67,-128,114}, 90));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-98,-107,101,73,44,12,-89,-114,-122,-117,106,76,50,64}, 205) + cn + com.pp.gossiphub.Guard.d(new byte[]{-20,9,-118,-117,104,43,-16,-117}, 204) + currentCurLevel + ")"));
                } else if (isCcMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{24,19,-25,-53,-94,-126,37,4,-95,-30,35,-128,-97,-99,-110,117,85,41,67,-72}, 75) + cn + com.pp.gossiphub.Guard.d(new byte[]{26,121,4,-73,-106,-109,-127,118,94,107,80}, 58) + en + com.pp.gossiphub.Guard.d(new byte[]{-25,-58,121,4,99,46,-9,-114}, 199) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-2,-37,-67,-127,55,-44,-43,-42,-77,-31,-76,-100,106,77,57,76,-56,-59,-96,-122,116,6,106,68,-59,-41,-92,-116,-33,49,29,30,20,-11,-54,-84,-41,57,21,24,22,-28,-44,-68,-49,40,13,13,27,-6,-59,-79}, 124));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{49,-6,-38,-94,-63,88,83,39,11,-30,-62,-27,-89,107,67,46,19,95,-35,-49,-87,-110,105,92,42}, 112)));
                } else if (!isGossipMode()) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{3,22,-32,-50,-87,-113,42,9,-86,-25,36,-123,-28,-96,109,72,46,44,68,-67}, 80) + cn + com.pp.gossiphub.Guard.d(new byte[]{64,95,-30,-99,-4,-66,116,92,42,16,-17,-113,-12}, 96) + en + com.pp.gossiphub.Guard.d(new byte[]{-65,-98,-95,-36,59,118,47,86}, 159) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-24,-51,-81,-109,41,-54,-57,-60,-91,-9,-90,-114,100,67,75,126,62,-13,-46,-76,-118,56,24,118,38,-31,-63,-75,-108,48,0,110,42,-23,-58,-71,-55,39,7,10,0,-14,-58,-82,-63,38,63,127,45,12,-9,-61}, 110));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{93,78,46,22,-75,-28,-81,-101,119,86,54,81}, 28) + activeGameTitle));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-83,-99,113,84,52,79,-82,79,76,73,42,9,13,9,-68}, 181) + en + com.pp.gossiphub.Guard.d(new byte[]{-122,-71,-60,64,76,123}, 166) + cn + com.pp.gossiphub.Guard.d(new byte[]{85,-24,-109,-107,-100,42}, 117) + gm + com.pp.gossiphub.Guard.d(new byte[]{74,-11,-120,-117,-112,43}, 106) + currentCurLevel);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{67,85,46,10,-12,-116,41,106,-85,8,20,3,-15,-124,-128,-115,104,78,76,126,82,-68,-4,-65,-108,107,23,121,85,-47,-35,-73,-125,119,86,110,66,-84,-25,-81,-97,109,75,102,67,-92,-30,-78,-111,108,102}, 17));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{44,-25,-45,-65,-98,126,25,112,50,-8,-107}, 127) + en + com.pp.gossiphub.Guard.d(new byte[]{-112,45,110,-81,12,8,4,-87}, 176) + cn + com.pp.gossiphub.Guard.d(new byte[]{105,-118,7,4,-27,-93,110,2}, 73) + gm + com.pp.gossiphub.Guard.d(new byte[]{-32,61,126,-65,28,23,12,-73}, 192) + currentCurLevel + ")"));
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{51,-56}, 127).equals(tag) && parts.length >= 4) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{56,-10,-60,-76,-100,47,76,52,28,-22,-39,-70,-115,99,6,49,11,-93,-18,-73,-50}, 116) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-70,-106,-8}, 154) + parts[3]);
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{127,39,4,-24,-59,-82,-127,103,2,-93,-32,-35,-66,-2,-77,-106,106,85,61,3,-13,-107,-27,-45,115,82,36,6,-31,-61,-20,-124,120,9,58,2,-23,-43,-95,-115,34,70,33,50,27,-67,-56,-76,-38,107,93,49,4,-16,-57,-69}, 42));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{-6,-80,-126,118,94,113,5,-31,-62,-94,-113,96,79,45,72,-86,-104,-27,-88,117,12}, 182) + parts[2]));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-26,-116,-66,66,106,26,39,-62,-14}, 170).equals(tag) && parts.length >= 3) {
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFDC2626, 12, com.pp.gossiphub.Guard.d(new byte[]{-60,-55,-65,-58,73,82,109,66}, 137) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{-14,-104,126,15}, 210) + activeGameTitle));
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{113,42,85}, 61) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{76,-17,-59,-84,-101,105,1,49,68,-26,-38,-88,-109,-117,62,84,50,91,-18,-47,-79,-124,54,82,53,30,-9,-111,-8,-94,111,85,118,75,-58,-33,-26}, 108) + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, com.pp.gossiphub.Guard.d(new byte[]{16,29,-29,-102,-75,-99,97,83,57,84,-6,-63,-15,-68,121,0}, 93) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{55,21,24,5,-68}, 22) + parts[1] + com.pp.gossiphub.Guard.d(new byte[]{56,94,56,3,-11,-33,-69,-107,62}, 24)));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-66,93,111,22,39,-52}, 174).equals(tag) && parts.length >= 5) {
            int pCnt = 0, sCnt = 0, cCnt = 0;
            try { pCnt = Integer.parseInt(parts[1]); } catch (Throwable ignored) {}
            try { sCnt = Integer.parseInt(parts[2]); } catch (Throwable ignored) {}
            try { cCnt = Integer.parseInt(parts[3]); } catch (Throwable ignored) {}
            String targetVal = parts[4];
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-78,-124,99,81,115,49,-2,-39,-95,-99,45,7}, 184) + targetVal + com.pp.gossiphub.Guard.d(new byte[]{-95,-31,-36,-86,-108,106,94}, 129));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{19,9,-2,-36,-86,-124,54,29}, 92)).append(pCnt).append(com.pp.gossiphub.Guard.d(new byte[]{75,-95,-115,-127,-2,-42}, 98)).append(targetVal);
            if (cCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{-121,36,101,-90,3,0,14,-31,-19,-38,-3,-65,116,83,55,11,-73,-98}, 167)).append(cCnt).append(com.pp.gossiphub.Guard.d(new byte[]{96,72,-86,-104,-27,-49,54,18,113}, 73));
            if (sCnt > 0) sb.append(com.pp.gossiphub.Guard.d(new byte[]{79,108,45,110,-53,89,76,36,11,-90,-120,-6,-61,41}, 111)).append(targetVal);
            tvInfo.setText(sb.toString());
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GIFT, 0xFF10B981, 14,
                    com.pp.gossiphub.Guard.d(new byte[]{27,2,-12,-45,-95,-61,65,78,41,49,13,-67,-105}, 72) + targetVal + (cCnt > 0 ? com.pp.gossiphub.Guard.d(new byte[]{-93,-124,-31,-94,-112,127,79,56,91,-79,-116,-24,-57,55}, 131) : com.pp.gossiphub.Guard.d(new byte[]{96,30,14,-19,-48,-78,-97,125,25}, 64))));
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-101}, 187).equals(tag) && parts.length >= 5) {
            tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-45,-63,-65,-98,49,114,32,1,-2,-40,-21,-85,121,88,43,15,-32,-64,-29,-54,66,79,86,48,14,-68}, 149) + parts[3] + com.pp.gossiphub.Guard.d(new byte[]{66,-3,-128,-8,-69,-112,111,27}, 98) + parts[4] + ")");
            tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{35,-19,-52,-97,-65,-117,125,82,54,24,-6,-37,-77,-43,102,86,33,30,-27,-35,-83,-120,127,11,63,25,-20,-58,-78,-128,96,3,35,20,-12,-16,-45,-68,-120,114,89,56,20,-5,-49}, 98));
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFF10B981, 14, com.pp.gossiphub.Guard.d(new byte[]{-62,-42,-82,-115,32,93,81,50,15,-17,-102,-104,-120,103,90,60,17,-9,-109}, 132)));
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{125,25,51,-57,-13,-118}, 56);
            if (isRocketHit()) {
                if (com.pp.gossiphub.Guard.d(new byte[]{60,-33,-12}, 123).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{65,93,50,27,-22,-38,-66,-52,120,79,61,72,-13,-55,-27}, 19) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{104,56,23,-22,-52,-95,-121,34,-61,-64,-3,94,-47,-45,-72,-111,57,110,54,26,-32,-47,-13,-103,116,85,63,29,-83,-2,-92,-119,98,77,51,21,-91,-62,-74,-114,109}, 41));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_ROCKET, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{29,1,-18,-57,-82,-98,122,8,37,9,-22,-41,-73,-121,101,0,75,49,93}, 79) + parts[2]));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(wk)) {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-24,-49,-85,-105,35,81,36,20,95,-22,-46,-4}, 104) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{98,50,17,-20,-10,-37,-71,-36,-7,-70,-5,88,-44,-39,-71,-104,118,81,37,80,-66,-114,-82,-125,98,68,105,71,-89,-44,-96,-117,115,71,47,64,11,-15,-99,-82,-98,124,75,61,4,-2}, 35));
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{-13,-96,-121,99,95,107,71,-73,-120}, 176) + parts[2]));
                } else {
                    tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-109,-85,-97,122,89,123,9,-4,-52,-9,-126,122,20,31,4,-65}, 192) + parts[2]);
                    tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-55,-61,-67,-112,35,81,53,1,24,-5,-99,-77,-119,58,75,61,4,-30,-44,-90,-121,50,68,32,11,-17,-39,-87,-104,42,93,39,71,-54,-45,-22}, 135) + parts[2]);
                    showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LEVEL, 0xFF38BDF8, 14, com.pp.gossiphub.Guard.d(new byte[]{46,-24,-38,-67,-100,56,68,51,1,-76,-98,-20,-47,92,89,96}, 125) + parts[2]));
                }
            } else if (!isGossipMode()) {
                String lbl = com.pp.gossiphub.Guard.d(new byte[]{33,-64,-23}, 102).equals(wk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{86,92,61,2,-28}, 20) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-42,-73,-124,98,80,38,0}, 154) : com.pp.gossiphub.Guard.d(new byte[]{63,-14,-37,-90}, 120)))
                        : (com.pp.gossiphub.Guard.d(new byte[]{111,8,42,-63}, 40).equals(wk) ? com.pp.gossiphub.Guard.d(new byte[]{119,60,27,-1,-61}, 52) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{4,20,-27,-13}, 66) : (isCmtMode() ? com.pp.gossiphub.Guard.d(new byte[]{1,4,-30,-56,-85}, 82) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-78,-116,124,75}, 188) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-4,-70,-116,97,66,36,8}, 175) : com.pp.gossiphub.Guard.d(new byte[]{-11,-95,-117,127,75,50}, 176))))));
                tvStatus.setText(lbl + com.pp.gossiphub.Guard.d(new byte[]{119,5,-16,-64,-13,-122,126,16}, 87) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{17,31,-2,-63,-91,-114,110,9,-86,-25,36,-123,-106,-122,109,81,37,49,94,-78,-100,-65,-107,57,9,119,27,-6,-62,-74,-46,101,95,111,28,-24,-54,-71,-113,122,64,103,46,-48,-32}, 80));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_CHECK, 0xFF10B981, 14, lbl + com.pp.gossiphub.Guard.d(new byte[]{89,-75,-119,-10}, 121) + parts[2]));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{9,40,-63}, 78).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{98,33,14,-15,-127,-77,-70,-118,61,72,52,90}, 37) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-56,-89,-102,124,81,55,82,115,48,109,-50,94,92,46,4,-19,-120,-10,-58,66,65,46,66,-18,-46,-97,-84,-104,115,75,63,23,-72,-28,-66,-102,100,19,38,30,-80,-36,-73,-125,111,11,2,60,-52}, 153));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_GEM, 0xFFF472B6, 14, com.pp.gossiphub.Guard.d(new byte[]{-110,-111,126,65,113,93,-79,-114}, 213) + parts[2] + com.pp.gossiphub.Guard.d(new byte[]{116,91,-63,-63,-75,-127,106,13,125,75,-2,-58,-24,-108,127,75,39,74}, 84)));
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129).equals(wk)) {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-109,-128,103,67,63,75,-7,-52,-68,-57,114,74,100}, 208) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-77,-114,104,69,91,126,-97,28,25,-6,-70,119,91,58,16,-9,-57,-14,-98,98,15,61,29,-23,-59,-82,-55,57,7,5,10,-19,-51,-30,-107,111,63,77,36,18,-8,-102,-111,-83,83}, 133));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_COIN, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{88,85,48,22,-28,-106,-73,-101,124,65,37,21,-21,-114,-71,-125,43}, 27) + parts[2]));
            } else {
                tvStatus.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-82,-70,-116,122,69,123,9,-4,-52,-9,-126,122,20}, 161) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{124,44,11,-10,-48,-67,-109,54,-41,-44,-47,-78,-30,-96,-118,96,73,108,90,-86,-52,-90,-126,116,66,61,67,-21,-49,-32,-72,-97,112,89,123,14,-10,-104,-91,-109,115,70,54,1,-7}, 61));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_BOLT, 0xFFFBBF24, 14, com.pp.gossiphub.Guard.d(new byte[]{50,-8,-48,-90,-108,107,17,50,0,-31,-34,-72,-114,110,9,60,8,-90}, 119) + parts[2]));
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{1,45,-57,-13,-121,-122}, 68);
            if (com.pp.gossiphub.Guard.d(new byte[]{46,-57,-21,-126}, 105).equals(fk)) goldLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{102,5,18}, 33).equals(fk)) gemLocked = lockedNow;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-119,-84,92}, 157).equals(fk)) serveLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? (com.pp.gossiphub.Guard.d(new byte[]{92,127,20}, 27).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-20,-78,-97,112,95,45,11}, 190) : (com.pp.gossiphub.Guard.d(new byte[]{106,3,39,-50}, 45).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{42,-25,-50,-88,-106}, 105) : com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-122,97,64}, 169)))
                    : (!isGossipMode()
                        ? (com.pp.gossiphub.Guard.d(new byte[]{60,-33,-12}, 123).equals(fk) ? (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{6,12,-19,-46,-76}, 68) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{-118,-120,105,86,48,6,-16,-46}, 200) : com.pp.gossiphub.Guard.d(new byte[]{44,-17,-60,-69}, 107))) : (com.pp.gossiphub.Guard.d(new byte[]{-47,-6,-104,-73}, 150).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{-19,-94,-123,101,89}, 174) : (isCcMode() ? com.pp.gossiphub.Guard.d(new byte[]{-106,-102,107,65}, 208) : (isPinJamMode() ? com.pp.gossiphub.Guard.d(new byte[]{100,46,16,-32,-41}, 40) : (isDragonDownMode() ? com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-34,-77,-108,114,90}, 129) : com.pp.gossiphub.Guard.d(new byte[]{78,73,41,29,-4}, 29))))))
                        : (com.pp.gossiphub.Guard.d(new byte[]{76,123,15,42,-34}, 31).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{55,-26,-48,-73,-123,-33,93,82,53,21}, 100) : (com.pp.gossiphub.Guard.d(new byte[]{-111,-80,89}, 214).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{40,-21,-64,-65}, 111) : (com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206).equals(fk) ? com.pp.gossiphub.Guard.d(new byte[]{81,94,57,1,-3}, 18) : com.pp.gossiphub.Guard.d(new byte[]{117,33,11,-1,-53,-78}, 48)))));
            if (lockedNow) {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{62,113,51,24,-15,-36,-68,-41,86,21}, 30) + parts[2]);
                tvInfo.setText(com.pp.gossiphub.Guard.d(new byte[]{52,-9,-57,-69,-121,117,15,-84,-19,46,-117}, 117) + fName + com.pp.gossiphub.Guard.d(new byte[]{-117,-71,-99,105,94,53,69,-30,-42,-82,-115,32,104,86,52,16,-2,-102,-87,-108,118,79,60,26,-12}, 171));
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_LOCK, 0xFF10B981, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{-76,-1,-67,-110,123,74,42,77,-52,-117}, 148) + parts[2]));
            } else {
                tvStatus.setText(fName + com.pp.gossiphub.Guard.d(new byte[]{104,43,-23,-58,-81,-61,112,68,44,58,31,-18,-39,-65}, 72));
                showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_UNLOCK, 0xFFCBD5E1, 14, fName + com.pp.gossiphub.Guard.d(new byte[]{114,61,-1,-52,-91,-51,67,109,12}, 82)));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{23,33}, 86).equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFD97706, 12, parts[1]));
            showCustomPillToast(VectorIcons.spanLabel(this, VectorIcons.ICON_WARN, 0xFFF59E0B, 14, parts[1]));
            if (parts[1].contains(com.pp.gossiphub.Guard.d(new byte[]{-83,-115,117,0,77,43,19,-14,-46,-76,-98}, 195))) {
                hasSync = false;
                setConnBadge(com.pp.gossiphub.Guard.d(new byte[]{-2,-106,-87,66,100,2,46}, 177), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return com.pp.gossiphub.Guard.d(new byte[]{-21,-19}, 189);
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
