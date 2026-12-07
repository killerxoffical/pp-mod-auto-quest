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

    // Draggable Target Crosshair for Auto Play
    private WindowManager.LayoutParams lpTarget;
    private FrameLayout targetView;
    private boolean targetVisible = false;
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

    private String activeGameId = "gossipharbor";
    private String activeGameTitle = "Gossip Harbor";
    private String activeGamePkg = "com.mergegames.gossipharbor";

    private boolean bubbleHidden = false;
    private int stealthTapCount = 0;
    private long lastStealthTapMs = 0L;
    private final Runnable fadeHiddenHintTask = () -> {
        if (bubbleHidden && bubbleView != null) {
            bubbleView.setAlpha(0.0f);
        }
    };

    private String activeKind = "ENERGY";
    private String energyDigits = "300";
    private String goldDigits = "10000";
    private String gemDigits = "400";
    private String levelDigits = "25";
    private String inputDigits = "300";
    private boolean freshTabInput = true;
    private int dynamicGameMaxLevel = 0;
    private int currentCurLevel = 1;
    private int speedPresetIdx = 1; // 0=Safe(720ms), 1=Fast(420ms), 2=Turbo(180ms)
    private boolean energyLocked = false;
    private boolean goldLocked = false;
    private boolean gemLocked = false;
    private boolean hasSync = false;
    private boolean isSyncing = false;
    private boolean daemonStarted = false;
    private int attachRetries = 0;
    private String pendingAfterSync = null;

    private boolean isRocketHit() {
        return "rockethit".equalsIgnoreCase(activeGameId) || "com.rocket.hit".equals(activeGamePkg);
    }

    private ImageView bImgView;

    private boolean isCcMode() {
        return "chaoscruiser".equalsIgnoreCase(activeGameId) || "com.RayGaming.ChaosCruiser".equals(activeGamePkg);
    }

    private boolean isCmtMode() {
        return "cryptominer".equalsIgnoreCase(activeGameId) || "com.mysterytag.cryptominer".equals(activeGamePkg);
    }

    private boolean isGossipMode() {
        return "gossipharbor".equalsIgnoreCase(activeGameId);
    }

    private boolean isScannerGame() {
        return !isGossipMode();
    }

    private int getGameMaxLevel() {
        if (dynamicGameMaxLevel >= 5 && dynamicGameMaxLevel <= 1000) return dynamicGameMaxLevel;
        if (isRocketHit()) return 250;
        if (isCcMode()) return 100;
        if (isCmtMode()) return 200;
        if (isGossipMode()) return 200;
        return 150;
    }

    private int currentTapMs() {
        if (speedPresetIdx == 0) return 720;
        if (speedPresetIdx == 2) return 180;
        return 420;
    }

    private void syncGameConfig(Intent intent) {
        android.content.SharedPreferences sp = getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
        String gid = (intent != null && intent.hasExtra("game_id"))
                ? intent.getStringExtra("game_id")
                : sp.getString("verified_game", "gossipharbor");
        if (gid == null || gid.trim().isEmpty()) gid = "gossipharbor";
        activeGameId = gid.trim().toLowerCase();

        String gt = (intent != null && intent.hasExtra("game_title"))
                ? intent.getStringExtra("game_title")
                : sp.getString("verified_game_title", "");
        if (gt != null && !gt.trim().isEmpty()) {
            activeGameTitle = gt.trim();
        } else {
            activeGameTitle = isRocketHit() ? "Rocket Hit"
                    : (isCcMode() ? "Chaos Cruiser"
                    : (isCmtMode() ? "Crypto Miner Tycoon"
                    : (isGossipMode() ? "Gossip Harbor" : activeGameId)));
        }

        String gp = (intent != null && intent.hasExtra("game_pkg"))
                ? intent.getStringExtra("game_pkg")
                : sp.getString("verified_game_pkg", "");
        if (gp != null && !gp.trim().isEmpty()) {
            activeGamePkg = gp.trim();
        } else {
            activeGamePkg = isRocketHit() ? "com.rocket.hit"
                    : (isCcMode() ? "com.RayGaming.ChaosCruiser"
                    : (isCmtMode() ? "com.mysterytag.cryptominer"
                    : (isGossipMode() ? "com.mergegames.gossipharbor" : "")));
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
        if (Guard.isAdminBuild()) return true;
        try {
            android.content.SharedPreferences sp = getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
            String accEmail = sp.getString("acc_email", "");
            if (accEmail != null && !accEmail.trim().isEmpty()) {
                String rawGl = sp.getString("acc_game_licenses_json", "");
                if (rawGl != null && !rawGl.trim().isEmpty()) {
                    org.json.JSONObject obj = new org.json.JSONObject(rawGl);
                    String gid = (activeGameId == null || activeGameId.trim().isEmpty()) ? "gossipharbor" : activeGameId.trim().toLowerCase(java.util.Locale.US);
                    org.json.JSONObject item = obj.optJSONObject(gid);
                    if (item != null && item.optBoolean("active", false)) {
                        long expAt = item.optLong("expires_at", 0L);
                        long nowSec = System.currentTimeMillis() / 1000L;
                        if (expAt == 0L || nowSec <= expAt) return true;
                    }
                }
            }
            String key = sp.getString("license_key", "");
            long vAt = sp.getLong("verified_at", 0L);
            if (key != null && !key.trim().isEmpty()) {
                return (System.currentTimeMillis() - vAt) < 300_000L;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void verifyLicensePeriodic() {
        if (Guard.isAdminBuild()) return;
        new Thread(() -> {
            while (isRunning) {
                try { Thread.sleep(180_000L); } catch (InterruptedException e) { break; }
                if (!isRunning) break;
                try {
                    if (!Guard.verify(OverlayService.this)) {
                        ui.post(() -> stopSelf());
                        break;
                    }
                    android.content.SharedPreferences sp = getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
                    String accEmail = sp.getString("acc_email", "");
                    if (accEmail != null && !accEmail.trim().isEmpty()) {
                        Guard.AccountResult aRes = Guard.checkAccountStatus(OverlayService.this, accEmail);
                        if (!aRes.ok && !"NET_ERR".equals(aRes.code)) {
                            ui.post(() -> {
                                showCustomPillToast("Session revoked: " + aRes.error);
                                stopSelf();
                            });
                            break;
                        } else if (aRes.ok) {
                            org.json.JSONObject map = new org.json.JSONObject();
                            for (java.util.Map.Entry<String, Guard.GameLicInfo> en : aRes.gameLicenses.entrySet()) {
                                Guard.GameLicInfo info = en.getValue();
                                if (info == null) continue;
                                org.json.JSONObject o = new org.json.JSONObject();
                                o.put("expires_at", info.expiresAt);
                                o.put("active", info.active);
                                map.put(info.gameId, o);
                            }
                            sp.edit().putString("acc_game_licenses_json", map.toString()).apply();
                            Guard.GameLicInfo curG = aRes.gameLicenses.get(activeGameId == null ? "" : activeGameId.toLowerCase(java.util.Locale.US));
                            long nowSec = System.currentTimeMillis() / 1000L;
                            if (curG == null || !curG.active || (curG.expiresAt > 0L && nowSec > curG.expiresAt)) {
                                ui.post(() -> {
                                    showCustomPillToast("Game license expired or not active.");
                                    stopSelf();
                                });
                                break;
                            }
                        }
                        continue;
                    }
                    String key = sp.getString("license_key", "");
                    String gameId = sp.getString("verified_game", "gossipharbor");
                    Guard.LicenseResult res = Guard.verifyLicenseWithServer(OverlayService.this, key, gameId);
                    if (!res.ok && !"NET_ERR".equals(res.code)) {
                        sp.edit().putLong("verified_at", 0L).apply();
                        ui.post(() -> {
                            showCustomPillToast("License invalid/revoked: " + res.error);
                            stopSelf();
                        });
                        break;
                    } else if (res.ok) {
                        sp.edit().putLong("verified_at", System.currentTimeMillis()).apply();
                    }
                } catch (Throwable ignored) {}
            }
        }).start();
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
            buildTargetCrosshair();
            buildCustomToastPill();
        } catch (Throwable t) {
            stopSelf();
            return;
        }
        verifyLicensePeriodic();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if ((intent != null && "STOP".equals(intent.getAction())) || !Guard.verify(this) || !hasValidRecentLicense()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.hasExtra("game_id")) {
            String prevId = activeGameId;
            String prevPkg = activeGamePkg;
            syncGameConfig(intent);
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
                    sendCmd("SETGAME|" + activeGameId + "|" + activeGamePkg + "\nATTACH");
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
        try { if (wm != null && targetView != null) wm.removeView(targetView); } catch (Throwable ignored) {}
        try { if (wm != null && toastPill != null) wm.removeView(toastPill); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void startForegroundSafe() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null) {
                    NotificationChannel ch = new NotificationChannel("gh_inj", "PP LHP Service", NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                Notification n = new Notification.Builder(this, "gh_inj")
                        .setContentTitle("PP LHP V1")
                        .setContentText(activeGameTitle + " • Ready")
                        .setSmallIcon(android.R.drawable.ic_menu_manage)
                        .build();
                startForeground(701, n);
            } else {
                Notification n = new Notification.Builder(this)
                        .setContentTitle("PP LHP V1")
                        .setContentText(activeGameTitle + " • Ready")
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
        tvPromo.setText("PP LHP " + getOverlayVerTag());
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

    private void showCustomPillToast(final String msg) {
        ui.post(() -> {
            if (toastPill == null || tvToastPill == null) return;
            tvToastPill.setText(msg);
            toastPill.setVisibility(View.VISIBLE);
            try { wm.updateViewLayout(toastPill, lpToast); } catch (Throwable ignored) {}
            ui.removeCallbacks(hideToastTask);
            ui.postDelayed(hideToastTask, 4500L);
        });
    }

    private void buildTargetCrosshair() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        lpTarget = new WindowManager.LayoutParams(
                dp(46),
                dp(46),
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        double gw = Math.min(dm.widthPixels, dm.heightPixels * 9.0 / 16.0);
        double gh = gw * 16.0 / 9.0;
        double gx0 = (dm.widthPixels - gw) * 0.5;
        double gy0 = (dm.heightPixels - gh) * 0.5;
        lpTarget.gravity = Gravity.TOP | Gravity.START;
        lpTarget.x = (int) Math.round(gx0 + gw * 0.374) - dp(23);
        lpTarget.y = (int) Math.round(gy0 + gh * 0.521) - dp(23);

        targetView = new FrameLayout(this);
        targetView.setBackground(bg(0x334F46E5, 23, 0xFF4F46E5, 2));
        targetView.setElevation(dp(6));

        TextView bull = new TextView(this);
        bull.setText("🎯");
        bull.setTextSize(17);
        bull.setGravity(Gravity.CENTER);
        bull.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        targetView.addView(bull);

        targetView.setOnTouchListener(new View.OnTouchListener() {
            int ix, iy;
            float tx, ty;
            long lastU;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        ix = lpTarget.x;
                        iy = lpTarget.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        lastU = 0;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        long now = System.currentTimeMillis();
                        if (now - lastU >= 16) {
                            lastU = now;
                            lpTarget.x = ix + Math.round(e.getRawX() - tx);
                            lpTarget.y = iy + Math.round(e.getRawY() - ty);
                            try { wm.updateViewLayout(targetView, lpTarget); } catch (Throwable ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (isAutoPlaying) {
                            sendAutoTapCoords();
                        }
                        return true;
                }
                return false;
            }
        });

        targetView.setVisibility(View.GONE);
        try { wm.addView(targetView, lpTarget); } catch (Throwable ignored) {}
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
                    showCustomPillToast("✨ Panel Restored!");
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
        title.setText("PP LHP");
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
        setConnBadge("SYNC...", 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);

        Button btnRefresh = miniHeaderBtn("↻", 0xFFF1F5F9, 0xFFCBD5E1, 0xFF2563EB, v -> sendCmd("ATTACH"));
        Button btnHeaderMin = miniHeaderBtn("▼", 0xFFEEF2FF, 0xFFC7D2FE, 0xFF4F46E5, v -> minimizeWithStealthCheck());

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

        int compactScrollH = Math.min(dp(264),
                Math.max(dp(180), (int) (getResources().getDisplayMetrics().heightPixels * 0.44f)));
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
        tvStatus.setText("Connecting to " + activeGameTitle + "...");
        tvStatus.setTextColor(0xFF334155);
        tvStatus.setTextSize(9.5f);
        tvStatus.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvStatus.setPadding(dp(8), dp(4), dp(8), dp(4));
        tvStatus.setBackground(bg(0xFFF1F5F9, 7, 0xFFE2E8F0, 1));
        mainScrollBody.addView(tvStatus);
        mainScrollBody.addView(spaceH(4));

        // Top Horizontal Control Row: Resource Dropdown Selector (Left) + Auto Sync CTA (Right)
        LinearLayout topCtrlRow = new LinearLayout(this);
        topCtrlRow.setOrientation(LinearLayout.HORIZONTAL);
        topCtrlRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout ddTrigger = new LinearLayout(this);
        ddTrigger.setOrientation(LinearLayout.HORIZONTAL);
        ddTrigger.setGravity(Gravity.CENTER_VERTICAL);
        ddTrigger.setPadding(dp(9), 0, dp(8), 0);
        ddTrigger.setBackground(bg(0xFFFFFFFF, 8, 0xFFCBD5E1, 1));
        ddTrigger.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1.18f));
        ddTrigger.setOnClickListener(v -> toggleResourceDropdown());

        tvDropdownCurrent = new TextView(this);
        tvDropdownCurrent.setText("⚡ Energy");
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
        btnAutoSync.setText("⚡ Sync All");
        btnAutoSync.setTextColor(Color.WHITE);
        btnAutoSync.setTextSize(10.5f);
        btnAutoSync.setSingleLine(true);
        btnAutoSync.setAllCaps(false);
        btnAutoSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnAutoSync.setPadding(dp(8), 0, dp(8), 0);
        btnAutoSync.setMinWidth(0);
        btnAutoSync.setMinimumWidth(0);
        btnAutoSync.setMinHeight(0);
        btnAutoSync.setMinimumHeight(dp(31));
        btnAutoSync.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 8));
        btnAutoSync.setElevation(dp(2));
        LinearLayout.LayoutParams syncLp = new LinearLayout.LayoutParams(0, dp(31), 0.82f);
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
        lblTarget.setText("ENERGY");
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
        String[] presets = { "100", "500", "999", "2500", "5000", "10000" };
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

        // Action Row 1: Apply Resource | Unlimited Lock
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);

        btnApply = new Button(this);
        btnApply.setText("⚡ Apply Energy");
        btnApply.setTextColor(Color.WHITE);
        btnApply.setTextSize(11f);
        btnApply.setAllCaps(false);
        btnApply.setTypeface(Typeface.DEFAULT_BOLD);
        btnApply.setPadding(dp(4), 0, dp(4), 0);
        btnApply.setMinWidth(0);
        btnApply.setMinimumWidth(0);
        btnApply.setMinHeight(0);
        btnApply.setMinimumHeight(dp(31));
        btnApply.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1f));
        btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFEA580C, 8));
        btnApply.setElevation(dp(2));
        btnApply.setOnClickListener(v -> {
            if ("LEVEL".equals(activeKind)) {
                long lvReq = 0L;
                try { lvReq = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                int maxCap = getGameMaxLevel();
                if (lvReq < 1L) {
                    tvStatus.setText("⚠️ Level must be at least 1!");
                    showCustomPillToast("⚠️ Enter a valid Level (1 - " + maxCap + ")");
                    return;
                }
                if (lvReq > (long) maxCap) {
                    tvStatus.setText("🚫 Max Lv. " + maxCap + " in " + activeGameTitle + "!");
                    tvInfo.setText("❌ Lv." + lvReq + " doesn't exist • Supported range: Lv. 1 - " + maxCap);
                    tvInfo.setVisibility(View.VISIBLE);
                    showCustomPillToast("🚫 " + activeGameTitle + " only goes up to Lv." + maxCap + "!");
                    return;
                }
                String cmd = "SET_LEVEL|" + lvReq;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (isGossipMode() && ("GEM".equals(activeKind) || "ENERGY".equals(activeKind))) {
                long qv = 0L;
                try { qv = Long.parseLong(inputDigits.trim()); } catch (Throwable ignored) {}
                if (("GEM".equals(activeKind) && qv > 1000) || ("ENERGY".equals(activeKind) && qv > 800)) {
                    tvInfo.setText("⚠️ High value (" + qv + ") applied • Tip: <= 400 is safest anti-ban");
                    tvInfo.setVisibility(View.VISIBLE);
                }
            }
            String cmd = "SET|" + inputDigits + "|1|" + activeKind;
            if (!hasSync) triggerAutoSync(cmd);
            else sendCmd(cmd);
        });

        btnLock = actionBtn("🔓 Lock OFF", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> {
            if ("LEVEL".equals(activeKind)) {
                String cmd = "BOOST_ALL|" + energyDigits + "|" + goldDigits + "|" + gemDigits;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
                return;
            }
            if (isActiveLocked()) {
                sendCmd("FREEZE|" + inputDigits + "|0|" + activeKind);
            } else {
                String cmd = "FREEZE|" + inputDigits + "|1|" + activeKind;
                if (!hasSync) triggerAutoSync(cmd);
                else sendCmd(cmd);
            }
        });

        actRow.addView(btnApply);
        actRow.addView(spaceW(5));
        actRow.addView(btnLock);
        mainScrollBody.addView(actRow);
        mainScrollBody.addView(spaceH(4));

        // Action Row 2: Target | Speed | Smart AI Toggle
        LinearLayout autoRow = new LinearLayout(this);
        autoRow.setOrientation(LinearLayout.HORIZONTAL);

        btnTarget = actionBtn("🎯 Target", 0xFFEEF2FF, 0xFF4F46E5, 0xFFC7D2FE, v -> toggleTargetCrosshair());
        btnSpeed = actionBtn("⚡ Fast", 0xFFF0FDF4, 0xFF047857, 0xFFBBF7D0, v -> cycleAutoSpeed());
        btnAutoPlay = actionBtn("🤖 Smart AI OFF", 0xFFF1F5F9, 0xFF334155, 0xFFCBD5E1, v -> toggleAutoPlay());

        autoRow.addView(btnTarget);
        autoRow.addView(spaceW(4));
        autoRow.addView(btnSpeed);
        autoRow.addView(spaceW(4));
        autoRow.addView(btnAutoPlay);
        mainScrollBody.addView(autoRow);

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

        Button btnInfoIcon = new Button(this);
        btnInfoIcon.setText("ⓘ");
        btnInfoIcon.setTextColor(0xFF4F46E5);
        btnInfoIcon.setTextSize(13f);
        btnInfoIcon.setTypeface(Typeface.DEFAULT_BOLD);
        btnInfoIcon.setAllCaps(false);
        btnInfoIcon.setPadding(0, 0, 0, 0);
        btnInfoIcon.setMinWidth(0);
        btnInfoIcon.setMinimumWidth(dp(26));
        btnInfoIcon.setMinHeight(0);
        btnInfoIcon.setMinimumHeight(dp(24));
        btnInfoIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(24)));
        btnInfoIcon.setBackground(bg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
        btnInfoIcon.setOnClickListener(v -> showInfoGuidePage(true));

        footerRow.addView(tgHandleWrap);
        footerRow.addView(btnInfoIcon);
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
        tvInfoGuideTitle.setText("ℹ️ Features Guide");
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
        btnInfoBackBottom.setText("← Back");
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

        rootContainer.addView(bubbleView);
        rootContainer.addView(panelView);
        wm.addView(rootContainer, lp);
        restartBubbleLogoCycle();
    }

    private void toggleTargetCrosshair() {
        targetVisible = !targetVisible;
        if (targetView != null) {
            targetView.setVisibility(targetVisible ? View.VISIBLE : View.GONE);
            try { wm.updateViewLayout(targetView, lpTarget); } catch (Throwable ignored) {}
        }
        if (targetVisible) {
            btnTarget.setText("🎯 Hide Target");
            showCustomPillToast("🎯 Drag target onto any generator!");
        } else {
            btnTarget.setText("🎯 Target");
        }
    }

    private void toggleAutoPlay() {
        if (isAutoPlaying) {
            isAutoPlaying = false;
            updateAutoPlayBtn();
            setTargetTouchable(true);
            sendCmd("STOP_AUTOTAP");
            showCustomPillToast("🤖 Smart AI stopped");
            return;
        }
        isAutoPlaying = true;
        updateAutoPlayBtn();
        setTargetTouchable(false);
        toggleExpanded(false);
        ui.postDelayed(() -> {
            if (isAutoPlaying) {
                sendPopupBounds();
                sendAutoTapCoords();
            }
        }, 120);
        showCustomPillToast("🤖 Smart AI ON • Tap bubble to stop");
    }

    private void setTargetTouchable(boolean touchable) {
        if (targetView == null || lpTarget == null) return;
        if (touchable) {
            lpTarget.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            targetView.setAlpha(1.0f);
        } else {
            lpTarget.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            targetView.setAlpha(0.55f);
        }
        try { wm.updateViewLayout(targetView, lpTarget); } catch (Throwable ignored) {}
    }

    private void cycleAutoSpeed() {
        speedPresetIdx = (speedPresetIdx + 1) % 3;
        int ms = currentTapMs();
        if (speedPresetIdx == 0) {
            btnSpeed.setText("🐢 Safe");
            btnSpeed.setTextColor(0xFFB45309);
            btnSpeed.setBackground(bg(0xFFFFFBEB, 10, 0xFFFDE68A, 1));
        } else if (speedPresetIdx == 2) {
            btnSpeed.setText("🚀 Turbo");
            btnSpeed.setTextColor(0xFFBE123C);
            btnSpeed.setBackground(bg(0xFFFFF1F2, 10, 0xFFFECDD3, 1));
        } else {
            btnSpeed.setText("⚡ Fast");
            btnSpeed.setTextColor(0xFF047857);
            btnSpeed.setBackground(bg(0xFFF0FDF4, 10, 0xFFBBF7D0, 1));
        }
        sendCmd("SET_SPEED|" + ms);
        showCustomPillToast("Auto Speed: " + btnSpeed.getText() + " (" + ms + "ms)");
    }

    private void sendAutoTapCoords() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int cx = lpTarget.x + dp(23);
        int cy = lpTarget.y + dp(23);
        if (targetView != null && targetView.getWidth() > 0 && targetView.isShown()) {
            int[] loc = new int[2];
            targetView.getLocationOnScreen(loc);
            if (loc[0] >= 0 && loc[1] >= 0) {
                cx = loc[0] + (targetView.getWidth() / 2);
                cy = loc[1] + (targetView.getHeight() / 2);
            }
        }
        sendCmd("AUTOTAP|" + cx + "|" + cy + "|" + dm.widthPixels + "|" + dm.heightPixels + "|" + currentTapMs());
    }

    private void updateAutoPlayBtn() {
        if (isRocketHit()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText("🚀 Auto-Fire ON");
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(bg(0xFF4F46E5, 3, 0xFF4F46E5, 1));
            } else {
                btnAutoPlay.setText("🚀 Auto-Fire OFF");
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 3, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCcMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText("🚗 Auto-Drive ON");
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(bg(0xFF4F46E5, 3, 0xFF4F46E5, 1));
            } else {
                btnAutoPlay.setText("🚗 Auto-Drive OFF");
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 3, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isCmtMode()) {
            if (isAutoPlaying) {
                btnAutoPlay.setText("⛏️ Auto-Tap ON");
                btnAutoPlay.setTextColor(Color.WHITE);
                btnAutoPlay.setBackground(bg(0xFFF97316, 3, 0xFFEA580C, 1));
            } else {
                btnAutoPlay.setText("⛏️ Auto-Tap OFF");
                btnAutoPlay.setTextColor(0xFF334155);
                btnAutoPlay.setBackground(bg(0xFFF1F5F9, 3, 0xFFCBD5E1, 1));
            }
            return;
        }
        if (isAutoPlaying) {
            btnAutoPlay.setText("🤖 Smart AI ON");
            btnAutoPlay.setTextColor(Color.WHITE);
            btnAutoPlay.setBackground(bg(0xFF4F46E5, 3, 0xFF4F46E5, 1));
        } else {
            btnAutoPlay.setText("🤖 Smart AI OFF");
            btnAutoPlay.setTextColor(0xFF334155);
            btnAutoPlay.setBackground(bg(0xFFF1F5F9, 3, 0xFFCBD5E1, 1));
        }
    }

    private void sendPopupBounds() {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE || panelView.getWidth() <= 0) {
            sendCmd("POPUP|0|0|0|0");
            return;
        }
        int[] loc = new int[2];
        panelView.getLocationOnScreen(loc);
        sendCmd("POPUP|" + loc[0] + "|" + loc[1] + "|" + (loc[0] + panelView.getWidth()) + "|" + (loc[1] + panelView.getHeight()));
    }

    private void triggerAutoSync(String thenCmd) {
        pendingAfterSync = thenCmd;
        if (isSyncing) return;
        isSyncing = true;
        tvStatus.setText("Syncing live game data...");
        tvInfo.setVisibility(View.GONE);
        sendCmd("AUTO_FIND");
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

    private Button miniHeaderBtn(String txt, int fill, int stroke, int textColor, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(textColor);
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinimumWidth(dp(26));
        b.setMinHeight(0);
        b.setMinimumHeight(dp(26));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        b.setBackground(bg(fill, 3, stroke, 1));
        b.setOnClickListener(oc);
        return b;
    }

    private Button tabBtn(String txt, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextSize(9.5f);
        b.setSingleLine(true);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(2), 0, dp(2), 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(26));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(26), 1f));
        b.setOnClickListener(oc);
        return b;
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
        if ("gossipharbor".equals(gid)) iv.setImageResource(R.drawable.ic_g_gh);
        else if ("rockethit".equals(gid)) iv.setImageResource(R.drawable.ic_g_rh);
        else if ("chaoscruiser".equals(gid)) iv.setImageResource(R.drawable.ic_g_cc);
        else if ("cryptominer".equals(gid)) iv.setImageResource(R.drawable.ic_g_cmt);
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
        dropdownOpen = false;
        if (ddMenuCard != null) ddMenuCard.setVisibility(View.GONE);
        if (tvDropdownArrow != null) tvDropdownArrow.setText("▼");
        if (isRocketHit()) {
            energyDigits = "10";
            goldDigits = "10000";
            gemDigits = "99";
            levelDigits = "25";
            btnAutoSync.setText("🛡️ Sync All");
            selectResourceTab("GOLD");
        } else if (isCcMode()) {
            energyDigits = "999";
            goldDigits = "50000";
            gemDigits = "999";
            levelDigits = "25";
            btnAutoSync.setText("⚡ Sync All");
            selectResourceTab("GOLD");
        } else if (isCmtMode()) {
            energyDigits = "999";
            goldDigits = "100000";
            gemDigits = "5000";
            levelDigits = "25";
            btnAutoSync.setText("⚡ Sync All");
            selectResourceTab("GOLD");
        } else if (isGossipMode()) {
            energyDigits = "300";
            goldDigits = "50000";
            gemDigits = "400";
            levelDigits = "25";
            btnAutoSync.setText("⚡ Sync All");
            selectResourceTab("ENERGY");
        } else {
            energyDigits = "500";
            goldDigits = "100000";
            gemDigits = "5000";
            levelDigits = "25";
            btnAutoSync.setText("⚡ Sync All");
            selectResourceTab("GOLD");
        }
        updateAutoPlayBtn();
        if (tvStatus != null) tvStatus.setText("Connecting to " + activeGameTitle + "...");
    }

    private void refreshPresetsForTab() {
        String[] presets;
        if ("LEVEL".equals(activeKind)) {
            int maxCap = getGameMaxLevel();
            if (maxCap <= 100) {
                presets = new String[] { "10", "25", "50", "75", "90", String.valueOf(maxCap) };
            } else if (maxCap <= 150) {
                presets = new String[] { "15", "35", "65", "100", "125", String.valueOf(maxCap) };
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
            if ("GOLD".equals(activeKind)) presets = new String[] { "1000", "5000", "25000", "100000", "500000", "1000000" };
            else presets = new String[] { "10", "25", "50", "99", "250", "999" };
        } else if (isCcMode()) {
            if ("GOLD".equals(activeKind)) presets = new String[] { "1000", "5000", "25000", "100000", "500000", "999999" };
            else if ("ENERGY".equals(activeKind)) presets = new String[] { "100", "250", "500", "999", "5000", "9999" };
            else presets = new String[] { "100", "500", "1000", "5000", "25000", "99999" };
        } else if (isCmtMode()) {
            if ("GOLD".equals(activeKind)) presets = new String[] { "5000", "25000", "100000", "500000", "1000000", "9999999" };
            else if ("ENERGY".equals(activeKind)) presets = new String[] { "50", "100", "250", "500", "999", "9999" };
            else presets = new String[] { "100", "500", "1000", "5000", "25000", "100000" };
        } else {
            if ("GOLD".equals(activeKind)) presets = new String[] { "1000", "5000", "25000", "100000", "500000", "1000000" };
            else if ("GEM".equals(activeKind)) presets = new String[] { "400", "1000", "10000", "100000", "500000", "1000000" };
            else presets = new String[] { "100", "300", "500", "999", "5000", "10000" };
        }
        for (int i = 0; i < presetBtns.length && i < presets.length; i++) {
            if (presetBtns[i] != null) presetBtns[i].setText(presets[i]);
        }
    }

    private void selectResourceTab(String kind) {
        if ("GOLD".equals(activeKind)) goldDigits = inputDigits;
        else if ("GEM".equals(activeKind)) gemDigits = inputDigits;
        else if ("LEVEL".equals(activeKind)) levelDigits = inputDigits;
        else energyDigits = inputDigits;

        activeKind = kind;
        if ("GOLD".equals(kind)) inputDigits = goldDigits;
        else if ("GEM".equals(kind)) inputDigits = gemDigits;
        else if ("LEVEL".equals(kind)) inputDigits = levelDigits;
        else inputDigits = energyDigits;
        freshTabInput = true;

        tvValue.setText(inputDigits);
        if ("LEVEL".equals(kind)) {
            int maxCap = getGameMaxLevel();
            lblTarget.setText("LEVEL (MAX " + maxCap + ")");
            btnApply.setText("🆙 Unlock Lv.");
            btnApply.setBackground(gradBg(0xFF0EA5E9, 0xFF2563EB, 3));
        } else if (isRocketHit()) {
            if ("GOLD".equals(kind)) {
                lblTarget.setText("COINS");
                btnApply.setText("💰 Apply Coins");
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3));
            } else {
                lblTarget.setText("ROCKETS / AMMO");
                btnApply.setText("🎯 Apply Rockets");
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 3));
            }
        } else if (isCcMode()) {
            if ("GOLD".equals(kind)) {
                lblTarget.setText("COINS / CASH");
                btnApply.setText("💰 Apply Coins");
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3));
            } else if ("ENERGY".equals(kind)) {
                lblTarget.setText("FUEL LEVEL");
                btnApply.setText("⛽ Apply Fuel");
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 3));
            } else {
                lblTarget.setText("BOOST / SCORE");
                btnApply.setText("🚀 Apply Boost");
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 3));
            }
        } else if (isCmtMode()) {
            if ("GOLD".equals(kind)) {
                lblTarget.setText("MINER COINS");
                btnApply.setText("💰 Apply Coins");
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3));
            } else if ("ENERGY".equals(kind)) {
                lblTarget.setText("POWER SURGE");
                btnApply.setText("⚡ Apply Surge");
                btnApply.setBackground(gradBg(0xFF059669, 0xFF10B981, 3));
            } else {
                lblTarget.setText("CRYPTO GEMS");
                btnApply.setText("💎 Apply Gems");
                btnApply.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 3));
            }
        } else {
            if ("GOLD".equals(kind)) {
                lblTarget.setText("COINS");
                btnApply.setText("💰 Apply Coins");
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3));
            } else if ("GEM".equals(kind)) {
                lblTarget.setText("GEMS (SAFE <=400)");
                btnApply.setText("💎 Apply Gems");
                btnApply.setBackground(gradBg(0xFFEC4899, 0xFFE11D48, 3));
            } else {
                lblTarget.setText("ENERGY (SAFE <=300)");
                btnApply.setText("⚡ Apply Energy");
                btnApply.setBackground(gradBg(0xFFF59E0B, 0xFFEA580C, 3));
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
        if ("LEVEL".equals(kind)) {
            label = isRocketHit() ? "🆙 Stage" : "🆙 Level";
            color = 0xFF0284C7;
        } else if (isRocketHit()) {
            label = "GOLD".equals(kind) ? "💰 Coins" : "🎯 Rockets";
            color = "GOLD".equals(kind) ? 0xFFD97706 : 0xFFE11D48;
        } else if (isCcMode()) {
            if ("GOLD".equals(kind)) { label = "💰 Coins"; color = 0xFFD97706; }
            else if ("ENERGY".equals(kind)) { label = "⛽ Fuel"; color = 0xFF059669; }
            else { label = "🚀 Boost"; color = 0xFF4F46E5; }
        } else if (isCmtMode()) {
            if ("GOLD".equals(kind)) { label = "💰 Coins"; color = 0xFFD97706; }
            else if ("ENERGY".equals(kind)) { label = "⚡ Surge"; color = 0xFF059669; }
            else { label = "💎 Gems"; color = 0xFF4F46E5; }
        } else if (isGossipMode()) {
            if ("GOLD".equals(kind)) { label = "💰 Coins"; color = 0xFFD97706; }
            else if ("GEM".equals(kind)) { label = "💎 Gems"; color = 0xFFE11D48; }
            else { label = "⚡ Energy"; color = 0xFFEA580C; }
        } else {
            if ("GOLD".equals(kind)) { label = "💰 Coins"; color = 0xFFD97706; }
            else if ("GEM".equals(kind)) { label = "💎 Gems"; color = 0xFF4F46E5; }
            else { label = "⚡ Energy"; color = 0xFF059669; }
        }
        if (tvDropdownCurrent != null) {
            tvDropdownCurrent.setText(label);
            tvDropdownCurrent.setTextColor(color);
        }
    }

    private void rebuildDropdownOptions() {
        if (ddMenuCard == null) return;
        ddMenuCard.removeAllViews();
        final java.util.List<String[]> items = new java.util.ArrayList<>();
        if (isRocketHit()) {
            items.add(new String[] { "GOLD", "💰 Coins" });
            items.add(new String[] { "GEM", "🎯 Rockets" });
            items.add(new String[] { "LEVEL", "🆙 Stage" });
        } else if (isCcMode()) {
            items.add(new String[] { "GOLD", "💰 Coins" });
            items.add(new String[] { "ENERGY", "⛽ Fuel" });
            items.add(new String[] { "GEM", "🚀 Boost" });
            items.add(new String[] { "LEVEL", "🆙 Level" });
        } else if (isCmtMode()) {
            items.add(new String[] { "GOLD", "💰 Coins" });
            items.add(new String[] { "ENERGY", "⚡ Surge" });
            items.add(new String[] { "GEM", "💎 Gems" });
            items.add(new String[] { "LEVEL", "🆙 Level" });
        } else if (isGossipMode()) {
            items.add(new String[] { "ENERGY", "⚡ Energy" });
            items.add(new String[] { "GOLD", "💰 Coins" });
            items.add(new String[] { "GEM", "💎 Gems" });
            items.add(new String[] { "LEVEL", "🆙 Level" });
        } else {
            items.add(new String[] { "GOLD", "💰 Coins" });
            items.add(new String[] { "ENERGY", "⚡ Energy" });
            items.add(new String[] { "GEM", "💎 Gems" });
            items.add(new String[] { "LEVEL", "🆙 Level" });
        }
        for (int i = 0; i < items.size(); i++) {
            final String k = items.get(i)[0];
            final String lbl = items.get(i)[1];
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
            tvL.setText(lbl);
            tvL.setTextColor(sel ? 0xFF4338CA : 0xFF1E293B);
            tvL.setTextSize(10.5f);
            tvL.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.SANS_SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
            tvL.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tvL);

            if (sel) {
                TextView tvSel = new TextView(this);
                tvSel.setText("✓ Selected");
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
        android.content.SharedPreferences sp = getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
        boolean stealth = sp.getBoolean("stealth_hide_bubble", false);
        stealthTapCount = 0;
        if (stealth) {
            bubbleHidden = true;
            toggleExpanded(false);
            if (bubbleView != null) bubbleView.setAlpha(0.32f);
            ui.removeCallbacks(fadeHiddenHintTask);
            ui.postDelayed(fadeHiddenHintTask, 1500L);
            showCustomPillToast("🥷 Hidden! এই লোগোর জায়গায় ৪-৫ বার ট্যাপ করলে ফিরে আসবে");
        } else {
            bubbleHidden = false;
            if (bubbleView != null) bubbleView.setAlpha(1.0f);
            toggleExpanded(false);
        }
    }

    private String resolvePromoHandle() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
            String tg = sp.getString("admin_telegram", "").trim();
            if (!tg.isEmpty() && !tg.toLowerCase().contains("bot")) {
                if (tg.startsWith("https://t.me/")) tg = "@" + tg.substring("https://t.me/".length());
                else if (!tg.startsWith("@") && !tg.contains("/")) tg = "@" + tg;
                if (tg.startsWith("@") && tg.length() > 2) return tg;
            }
        } catch (Throwable ignored) {}
        return "@Blackmoney54";
    }

    private void openPromoHandle() {
        String h = resolvePromoHandle().replace("@", "").trim();
        String url = "https://t.me/" + h;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            showCustomPillToast("👤 " + resolvePromoHandle());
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

        ObjectAnimator j1 = ObjectAnimator.ofFloat(bubbleRing, "rotation", 0f, -15f, 15f, -11f, 11f, -6f, 0f);
        j1.setDuration(260L);
        ObjectAnimator flipHalf = ObjectAnimator.ofFloat(bubbleRing, "rotationY", 0f, 90f);
        flipHalf.setDuration(170L);
        ObjectAnimator sx1 = ObjectAnimator.ofFloat(bubbleRing, "scaleX", 1f, 1.18f, 0.86f);
        sx1.setDuration(220L);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(bubbleRing, "scaleY", 1f, 0.86f, 1.16f);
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
                ObjectAnimator flipEnd = ObjectAnimator.ofFloat(bubbleRing, "rotationY", 270f, 360f);
                flipEnd.setDuration(210L);
                ObjectAnimator popX = ObjectAnimator.ofFloat(bubbleRing, "scaleX", 0.84f, 1.14f, 1.0f);
                popX.setDuration(240L);
                ObjectAnimator popY = ObjectAnimator.ofFloat(bubbleRing, "scaleY", 0.84f, 1.14f, 1.0f);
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
        if (tvInfoGuideTitle != null) tvInfoGuideTitle.setText("ℹ️ " + activeGameTitle + " Guide");
        if (tvPromoUser != null) tvPromoUser.setText(resolvePromoHandle());

        addGuideRow("⚡ Auto Sync All",
                "Connects to " + activeGameTitle + " live RAM & game saves automatically — zero manual scan needed.");

        if (isRocketHit()) {
            addGuideRow("💰 Coins & 🎯 Rockets",
                    "Tap any preset or type your own custom Coins / Rockets count on the keypad and press Apply or 🔒 Lock ON.");
            addGuideRow("🆙 Stage Bypass (Max Lv. 250)",
                    "Switch to '🆙 Stage', enter target stage (1–250) and tap Unlock Lv. Invalid stages above 250 are safely blocked.");
            addGuideRow("🚀 Auto-Fire & Speed Control",
                    "Drag 🎯 Target onto fire spot, cycle ⚡ Speed (Safe / Fast / Turbo) and turn ON 🚀 Auto-Fire!");
        } else if (isCcMode()) {
            addGuideRow("💰 Coins, ⛽ Fuel & 🚀 Boost",
                    "Enter any desired Coins, Fuel or Boost amount directly and tap Apply or 🔒 Lock ON for infinite hold.");
            addGuideRow("🆙 Level Bypass (Max Lv. 100)",
                    "Open '🆙 Level' tab, enter target level (1–100) and tap Unlock Lv. Levels beyond 100 are blocked.");
            addGuideRow("🚗 Auto-Drive & ⚡ Boost All",
                    "Use '⚡ Boost All' on Level tab to refill Coins + Fuel + Boost in 1 tap, or turn ON 🚗 Auto-Drive.");
        } else if (isCmtMode()) {
            addGuideRow("💰 Coins, ⚡ Surge & 💎 Gems",
                    "Pick any tab, type your custom amount or preset, and hit Apply or 🔒 Lock ON.");
            addGuideRow("🆙 Level Bypass (Max Lv. 200)",
                    "Switch to '🆙 Level', enter level (1–200) and tap Unlock Lv. Higher unsupported levels are rejected safely.");
            addGuideRow("⛏️ Auto-Tap & Speed",
                    "Place 🎯 Target on the miner tap area, choose Safe/Fast/Turbo speed and toggle ⛏️ Auto-Tap ON.");
        } else {
            addGuideRow("⚡ Energy, 💰 Coins & 💎 Gems",
                    "Auto-syncs on board. Type any custom amount & tap Apply or 🔒 Lock ON. (Anti-Ban tip: Gems <= 400, Energy <= 300).");
            addGuideRow("🆙 Level Bypass (Max Lv. 200)",
                    "Open '🆙 Level' tab, enter level (1–200) and tap Unlock Lv. Levels above game cap (200) are blocked.");
            addGuideRow("🤖 Smart AI & Speed Control",
                    "Toggle 🤖 Smart AI ON to automatically craft & serve orders on the board. Cycle ⚡ Fast/Turbo/Safe speed anytime.");
        }
        addGuideRow("💾 Save Backup & Restore",
                "Use Backup Save on the app's game page before big edits so you can restore in 1 tap anytime.");
    }

    private void addGuideRow(String head, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9), dp(7), dp(9), dp(7));
        card.setBackground(bg(0xFFF8FAFC, 3, 0xFFE2E8F0, 1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(5);
        card.setLayoutParams(clp);

        TextView th = new TextView(this);
        th.setText(head);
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
        if ("GOLD".equals(activeKind)) goldDigits = inputDigits;
        else if ("GEM".equals(activeKind)) gemDigits = inputDigits;
        else if ("LEVEL".equals(activeKind)) levelDigits = inputDigits;
        else energyDigits = inputDigits;
    }

    private boolean isActiveLocked() {
        if ("GOLD".equals(activeKind)) return goldLocked;
        if ("GEM".equals(activeKind)) return gemLocked;
        if ("LEVEL".equals(activeKind)) return false;
        return energyLocked;
    }

    private void updateLockBtn() {
        if ("LEVEL".equals(activeKind)) {
            btnLock.setText("⚡ Boost All");
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(gradBg(0xFF059669, 0xFF10B981, 10));
            return;
        }
        if (isActiveLocked()) {
            btnLock.setText("🔒 Lock ON");
            btnLock.setTextColor(Color.WHITE);
            btnLock.setBackground(bg(0xFF059669, 10, 0xFF059669, 1));
        } else {
            btnLock.setText("🔓 Lock OFF");
            btnLock.setTextColor(0xFF334155);
            btnLock.setBackground(bg(0xFFF1F5F9, 10, 0xFFCBD5E1, 1));
        }
    }

    private void setDotColor(int fill) {
        if (bubbleDot != null) {
            bubbleDot.setBackground(bg(fill, 6, 0xFFFFFFFF, 2));
        }
    }

    private static String findSuBinary() {
        String[] paths = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
            "/vendor/bin/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su"
        };
        for (String p : paths) {
            try {
                if (new java.io.File(p).exists()) return p;
            } catch (Throwable ignored) {}
        }
        return "su";
    }

    private void startCoreDaemon() {
        new Thread(() -> {
            boolean gotReply = false;
            try {
                String suBin = findSuBinary();
                String apkPath = getPackageCodePath();
                String workerCls = RootMemWorker.class.getName();
                String launchCmd = "CLASSPATH=" + apkPath + " /system/bin/app_process /system/bin " + workerCls + " " + apkPath + "\n";
                Process p = new ProcessBuilder(suBin).redirectErrorStream(true).start();
                synchronized (pipeLock) {
                    coreProc = p;
                    coreOut = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), "UTF-8"));
                    coreOut.write(launchCmd);
                    coreOut.write("SETGAME|" + activeGameId + "|" + activeGamePkg + "\n");
                    coreOut.write("ATTACH\n");
                    String pending = pendingAfterReconnect;
                    pendingAfterReconnect = null;
                    if (pending != null && !"ATTACH".equals(pending)) {
                        coreOut.write(pending + "\n");
                    }
                    coreOut.flush();
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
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
                    java.io.PrintStream ps = new java.io.PrintStream(respSink, true, "UTF-8");

                    Thread wt = new Thread(() -> RootMemWorker.runDirectPipe(cmdSrc, ps));
                    wt.setDaemon(true);
                    wt.start();

                    synchronized (pipeLock) {
                        directWorkerThread = wt;
                        coreOut = new BufferedWriter(new OutputStreamWriter(cmdSink, "UTF-8"));
                        coreOut.write("SETGAME|" + activeGameId + "|" + activeGamePkg + "\n");
                        coreOut.write("ATTACH\n");
                        String pending = pendingAfterReconnect;
                        pendingAfterReconnect = null;
                        if (pending != null && !"ATTACH".equals(pending)) {
                            coreOut.write(pending + "\n");
                        }
                        coreOut.flush();
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(respSrc, "UTF-8"));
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
                ui.post(() -> tvStatus.setText("❌ Need Root or Virtual Master/VMOS (Root ON)."));
            }
        }).start();
    }

    private void stopCoreDaemon() {
        new Thread(() -> {
            synchronized (pipeLock) {
                try {
                    if (coreOut != null) {
                        coreOut.write("QUIT\n");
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
                ui.post(() -> tvStatus.setText("Reconnecting..."));
                startCoreDaemon();
            }
        }).start();
    }

    private void handleWorkerLine(String line) {
        String[] parts = line.split("\\|", -1);
        String tag = parts[0];
        if ("P".equals(tag) && parts.length >= 2) {
            String proc = parts.length >= 3 ? parts[2] : "";
            if (!isScannerGame() && !proc.endsWith(":Game") && attachRetries < 5) {
                attachRetries++;
                setConnBadge("WAIT", 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                tvStatus.setText("Waiting for " + activeGameTitle + " to finish loading...");
                setDotColor(0xFFF59E0B);
                ui.postDelayed(() -> {
                    if (isRunning) sendCmd("ATTACH");
                }, 1800L);
            } else {
                attachRetries = 0;
                setConnBadge("READY", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                tvStatus.setText("Connected • Auto-Syncing live data...");
                setDotColor(0xFF10B981);
                if (!hasSync && !isSyncing) {
                    ui.postDelayed(() -> {
                        if (isRunning && !hasSync && !isSyncing) triggerAutoSync(null);
                    }, 450L);
                }
            }
        } else if ("AF".equals(tag) && parts.length >= 6) {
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
                tvStatus.setText("Enter game board first, then tap ⚡ Auto Sync All.");
                tvInfo.setVisibility(View.GONE);
            } else {
                hasSync = true;
                energyLocked = false;
                goldLocked = false;
                gemLocked = false;
                updateLockBtn();
                if ("LEVEL".equals(activeKind)) {
                    lblTarget.setText("LEVEL (MAX " + getGameMaxLevel() + ")");
                    refreshPresetsForTab();
                }
                if (isRocketHit()) {
                    tvStatus.setText("Synced!  💰" + cn + "  |  🚀Lv." + currentCurLevel + "/" + getGameMaxLevel());
                    tvInfo.setText("✨ Auto Ready • Pick Coins / Rockets / Stage Lv. & Apply!");
                    showCustomPillToast("✅ Synced (💰" + cn + " • 🚀Lv." + currentCurLevel + ")");
                } else if (isCcMode()) {
                    tvStatus.setText("Synced!  💰" + cn + "  |  ⛽" + en + "  |  🆙Lv." + currentCurLevel);
                    tvInfo.setText("✨ Auto Ready • Pick Coins / Fuel / Boost / Level & Apply!");
                    showCustomPillToast("✅ Auto-Synced Chaos Cruiser!");
                } else if (!isGossipMode()) {
                    tvStatus.setText("Synced!  💰" + cn + "  |  ⚡" + en + "  |  🆙Lv." + currentCurLevel);
                    tvInfo.setText("✨ Auto Ready • Pick Coins / Surge / Gems / Level & Apply!");
                    showCustomPillToast("✅ Auto-Synced " + activeGameTitle + "!");
                } else {
                    tvStatus.setText("Synced!  ⚡" + en + "  |  💰" + cn + "  |  💎" + gm + "  |  🆙Lv." + currentCurLevel);
                    tvInfo.setText("✨ Auto Ready • Set any Coins/Gems/Energy/Level & Apply!");
                    showCustomPillToast("✅ Synced (⚡" + en + " • 💰" + cn + " • 💎" + gm + " • Lv." + currentCurLevel + ")");
                }
                tvInfo.setVisibility(View.VISIBLE);
                if (pendingAfterSync != null) {
                    String next = pendingAfterSync;
                    pendingAfterSync = null;
                    sendCmd(next);
                }
            }
        } else if ("LV".equals(tag) && parts.length >= 4) {
            tvStatus.setText("🆙 Level bypassed to Lv." + parts[2] + " / " + parts[3] + "!");
            tvInfo.setText("✨ Unlocked! Complete 1 action or reopen stage/game to refresh.");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast("🆙 Level unlocked -> Lv." + parts[2] + "!");
        } else if ("LEVEL_CAP".equals(tag) && parts.length >= 3) {
            tvStatus.setText("🚫 Max Lv. " + parts[2] + " in " + activeGameTitle + "!");
            tvInfo.setText("❌ Lv." + parts[1] + " doesn't exist in this game (Max: Lv." + parts[2] + ")");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast("🚫 Max level is Lv." + parts[2] + "! Lv." + parts[1] + " invalid.");
        } else if ("BA".equals(tag) && parts.length >= 5) {
            tvStatus.setText("⚡ Full Boost Applied (💰" + parts[3] + " | 💎" + parts[4] + ")!");
            tvInfo.setText("✨ All available resources updated automatically!");
            tvInfo.setVisibility(View.VISIBLE);
            showCustomPillToast("⚡ Full Boost Applied!");
        } else if ("W".equals(tag) && parts.length >= 3) {
            String wk = parts.length >= 4 ? parts[3] : "ENERGY";
            if (isRocketHit()) {
                if ("GEM".equals(wk)) {
                    tvStatus.setText("🎯 Rockets set to " + parts[2] + "!");
                    tvInfo.setText("✨ Auto Applied • Lock ON keeps Rockets full!");
                    showCustomPillToast("🎯 Rockets boosted to " + parts[2] + "!");
                } else if ("GOLD".equals(wk)) {
                    tvStatus.setText("💰 Coins set to " + parts[2] + "!");
                    tvInfo.setText("✨ Auto Applied • Collect 1 coin / reopen to refresh.");
                    showCustomPillToast("💰 Coins -> " + parts[2] + "!");
                } else {
                    tvStatus.setText("🆙 Stage set to Lv." + parts[2] + "!");
                    tvInfo.setText("✨ Next stage or restart updates to Lv." + parts[2] + "!");
                    showCustomPillToast("🆙 Stage set -> Lv." + parts[2] + "!");
                }
            } else if (!isGossipMode()) {
                String lbl = "GEM".equals(wk) ? (isCcMode() ? "Boost" : "Gems")
                        : ("GOLD".equals(wk) ? "Coins" : (isCcMode() ? "Fuel" : (isCmtMode() ? "Surge" : "Energy")));
                tvStatus.setText("✅ " + lbl + " set to " + parts[2] + "!");
                tvInfo.setText("✨ Auto Applied! Reopen / do 1 move to refresh HUD.");
                showCustomPillToast("✅ " + lbl + " -> " + parts[2] + "!");
            } else if ("GEM".equals(wk)) {
                tvStatus.setText("💎 Gems set to " + parts[2] + "!");
                tvInfo.setText("✨ Applied! Spend 1 Gem or reopen Shop to sync HUD.");
                showCustomPillToast("💎 Gems -> " + parts[2] + " (Spend 1 to sync HUD)");
            } else if ("GOLD".equals(wk)) {
                tvStatus.setText("💰 Coins set to " + parts[2] + "!");
                tvInfo.setText("✨ Applied! Collect or spend 1 Coin to sync HUD.");
                showCustomPillToast("💰 Coins boosted to " + parts[2] + "!");
            } else {
                tvStatus.setText("⚡ Energy set to " + parts[2] + "!");
                tvInfo.setText("✨ Applied! Spend 1 energy in game to refresh.");
                showCustomPillToast("⚡ Energy boosted to " + parts[2] + "!");
            }
            tvInfo.setVisibility(View.VISIBLE);
        } else if ("F".equals(tag) && parts.length >= 3) {
            boolean lockedNow = "1".equals(parts[1]);
            String fk = parts.length >= 4 ? parts[3] : "ENERGY";
            if ("GOLD".equals(fk)) goldLocked = lockedNow;
            else if ("GEM".equals(fk)) gemLocked = lockedNow;
            else energyLocked = lockedNow;
            updateLockBtn();
            String fName = isRocketHit()
                    ? ("GEM".equals(fk) ? "Rockets" : ("GOLD".equals(fk) ? "Coins" : "Stage"))
                    : (!isGossipMode()
                        ? ("GEM".equals(fk) ? (isCcMode() ? "Boost" : "Gems") : ("GOLD".equals(fk) ? "Coins" : (isCcMode() ? "Fuel" : "Surge")))
                        : ("GEM".equals(fk) ? "Gems" : ("GOLD".equals(fk) ? "Coins" : "Energy")));
            if (lockedNow) {
                tvStatus.setText("🔒 " + fName + " Locked @ " + parts[2]);
                tvInfo.setText("✨ Active • " + fName + " stays full while playing!");
                tvInfo.setVisibility(View.VISIBLE);
                showCustomPillToast("🔒 " + fName + " Locked @ " + parts[2]);
            } else {
                tvStatus.setText("🔓 " + fName + " Lock OFF.");
                showCustomPillToast("🔓 " + fName + " Lock OFF");
            }
        } else if ("AT".equals(tag) && parts.length >= 2) {
            isAutoPlaying = "1".equals(parts[1]);
            updateAutoPlayBtn();
        } else if ("E".equals(tag) && parts.length >= 2) {
            isSyncing = false;
            pendingAfterSync = null;
            tvStatus.setText("⚠️ " + parts[1]);
            showCustomPillToast("⚠️ " + parts[1]);
            if (parts[1].contains("not running")) {
                hasSync = false;
                setConnBadge("OFFLINE", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
        return "V1";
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
