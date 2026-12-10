package com.pp.gossiphub;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.AlphaAnimation;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final class GameEntry {
        final String id, title, pkg, subtitle, accessMode, lastUpdated;
        final int minVer;
        final boolean enabled;
        final double d7Usd, d30Usd, lifeUsd;
        final int d7Bdt, d30Bdt, lifeBdt;
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en) {
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{25,127,71,-62,-64,-89,-61,48,17,114,105}, 41));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-106,-14,-60,71,71,34,64,77,-82,-113,-22}, 166));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{87,119,25,91,-57,-5,-100,-90}, 25).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{110,112,16,80,-50,-12,-107,-83}, 32) : com.pp.gossiphub.Guard.d(new byte[]{-48,-18,-113,-117}, 130);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{76,-84,-102,-99,-99,116,22,103,68,-95,-124}, 124);
        }
    }

    private static final class VectorNavDrawable extends Drawable {
        private final int kind; // 0=Home, 1=Games, 2=Settings
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int iconColor = 0xFF64748B;

        VectorNavDrawable(int kind) {
            this.kind = kind;
            fillPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        void setIconColor(int color) {
            if (iconColor != color) {
                iconColor = color;
                invalidateSelf();
            }
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;
            float cx = b.left + w * 0.5f;
            float cy = b.top + h * 0.5f;
            float s = Math.min(w, h);
            float sw = Math.max(1.8f, s * 0.088f);
            strokePaint.setColor(iconColor);
            strokePaint.setStrokeWidth(sw);
            fillPaint.setColor(iconColor);

            if (kind == 0) {
                // Clean architectural Home icon
                Path roof = new Path();
                roof.moveTo(cx - s * 0.42f, cy - s * 0.02f);
                roof.lineTo(cx, cy - s * 0.40f);
                roof.lineTo(cx + s * 0.42f, cy - s * 0.02f);
                canvas.drawPath(roof, strokePaint);

                Path walls = new Path();
                walls.moveTo(cx - s * 0.30f, cy + s * 0.02f);
                walls.lineTo(cx - s * 0.30f, cy + s * 0.37f);
                walls.lineTo(cx - s * 0.11f, cy + s * 0.37f);
                walls.lineTo(cx - s * 0.11f, cy + s * 0.13f);
                walls.lineTo(cx + s * 0.11f, cy + s * 0.13f);
                walls.lineTo(cx + s * 0.11f, cy + s * 0.37f);
                walls.lineTo(cx + s * 0.30f, cy + s * 0.37f);
                walls.lineTo(cx + s * 0.30f, cy + s * 0.02f);
                canvas.drawPath(walls, strokePaint);
            } else if (kind == 1) {
                // Crisp Gamepad Controller vector icon
                RectF pad = new RectF(cx - s * 0.42f, cy - s * 0.25f, cx + s * 0.42f, cy + s * 0.27f);
                canvas.drawRoundRect(pad, s * 0.18f, s * 0.18f, strokePaint);
                // D-pad cross on left
                float lx = cx - s * 0.20f;
                canvas.drawLine(lx - s * 0.09f, cy, lx + s * 0.09f, cy, strokePaint);
                canvas.drawLine(lx, cy - s * 0.09f, lx, cy + s * 0.09f, strokePaint);
                // Buttons on right
                canvas.drawCircle(cx + s * 0.18f, cy - s * 0.06f, s * 0.055f, fillPaint);
                canvas.drawCircle(cx + s * 0.26f, cy + s * 0.06f, s * 0.055f, fillPaint);
            } else {
                // Crisp Precision Gear/Settings icon
                float outerR = s * 0.36f;
                float innerR = s * 0.14f;
                canvas.drawCircle(cx, cy, outerR * 0.68f, strokePaint);
                canvas.drawCircle(cx, cy, innerR, strokePaint);
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4.0;
                    float x1 = cx + (float) (Math.cos(ang) * outerR * 0.68f);
                    float y1 = cy + (float) (Math.sin(ang) * outerR * 0.68f);
                    float x2 = cx + (float) (Math.cos(ang) * outerR * 0.98f);
                    float y2 = cy + (float) (Math.sin(ang) * outerR * 0.98f);
                    canvas.drawLine(x1, y1, x2, y2, strokePaint);
                }
            }
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); strokePaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); strokePaint.setColorFilter(cf); }
        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private CharSequence iconTxt(int kind, int color, String text) {
        return VectorIcons.spanLabel(this, kind, color, 14, text);
    }

    private CharSequence tgLabel(String text) {
        return VectorIcons.spanLabel(this, VectorIcons.ICON_TELEGRAM, 0xFF229ED9, 17, text);
    }

    private FrameLayout rootHost;
    private View splashView;
    private View authView;
    private View dashboardView;
    private View homeSection;
    private View gameListSection;
    private View settingsSection;
    private View gameDetailSection;
    private ScrollView dashScroll;
    private LinearLayout homeLastGameContainer;
    private LinearLayout gamesContainer;
    private LinearLayout navTab0, navTab1, navTab2;
    private ImageView navIco0, navIco1, navIco2;
    private VectorNavDrawable navDraw0, navDraw1, navDraw2;
    private TextView navLbl0, navLbl1, navLbl2;
    private int activeMainTab = 0;
    private int returnTabOnBack = 0;
    private long lastRealtimeLicCheckMs = 0L;

    private TextView tvTopBadge;
    private TextView tvOverlayPill;
    private TextView tvCorePill;
    private TextView tvLicensePill;
    private TextView tvDetailGamePill;
    private ImageView ivDetIcon;
    private TextView tvDetName;
    private TextView tvDetSub;
    private Button btnPerm;
    private Button btnStealthToggle;
    private Button btnLangToggle;
    private LinearLayout homeMenuBox, detailMenuBox, detailAutoBox;
    private EditText etGameSearch;
    private String currentGameQuery = "";
    private boolean libraryTabActive = false;
    private TextView btnCatalogStore, btnCatalogLibrary;
    private TextView tvCatalogModeHint;
    private LinearLayout btnClearSearch;
    private volatile boolean catalogSyncInFlight = false;
    private ValueAnimator skeletonPulseAnim = null;
    private TextView tvGuideBody, tvGuideHdr, tvDetModePill, tvDetLicPill, tvAuthErr;
    private LinearLayout detailFeaturesList, detailRunWrap, detailLockedWrap, detailPriceRows, detailBanFixWrap, detailSaveBackupWrap;
    private Button btnDetBuyTg, btnDetActivateKey, btnBanFixTool;
    private volatile boolean verifyingLicense = false;

    private final List<GameEntry> catalogGames = new java.util.concurrent.CopyOnWriteArrayList<>();
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{95,56,5,-26,-35,-93,-102,112,66,45,1,-1}, 56);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-16,-71,-122,103,90,34,81,-40,-50,-68,-113,99,89}, 183);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-79,-98,125,1,35,8,-2,-52,-81,-114,105,74,35,22,-86,-60,-83,-110,115,118,78,53,29,-23,-40,-74,-118}, 210);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{16,15,94,-47,-12,-117,-38,-5,-72,-11,86,-44,-41,-89,-101,103,85,111,35,-30,-56,-21,-70,104,70,34,10}, 64);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{-48,-18,-113,-117}, 130);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-66,-128,-3}, 143);
    private int otaMinReqCode = 1;
    private String otaLatestBuildId = "";
    private String otaDownloadUrl = "";
    private String otaReleaseNotes = "";
    private boolean otaForceUpdate = true;
    private boolean otaMaintMode = false;
    private String otaMaintMsg = "";
    private boolean maintDialogShown = false;
    private AlertDialog activeMaintDlg = null;
    private TextView tvMaintMsgBody = null;
    private AlertDialog activeUpdateDlg = null;
    private volatile boolean realtimeWatcherActive = false;
    private boolean guestPreviewMode = false;
    private String lastCatalogRenderSig = "";
    private final Runnable realtimePollTask = new Runnable() {
        @Override
        public void run() {
            if (!realtimeWatcherActive || isFinishing()) return;
            if (!catalogSyncInFlight) {
                syncOnlineCatalogInternal(false);
            }
            ui.postDelayed(this, 30000L);
        }
    };

    private LinearLayout bannerToast;
    private ImageView ivBannerSpinner;
    private ObjectAnimator bannerSpinAnim;
    private TextView tvBannerToast;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable hideBannerTask = () -> {
        if (bannerSpinAnim != null) bannerSpinAnim.cancel();
        if (ivBannerSpinner != null) ivBannerSpinner.setVisibility(View.GONE);
        if (bannerToast != null && bannerToast.getVisibility() == View.VISIBLE) {
            bannerToast.animate()
                    .alpha(0f)
                    .translationY(-dp(12))
                    .setDuration(180L)
                    .withEndAction(() -> {
                        if (bannerToast != null) bannerToast.setVisibility(View.GONE);
                    }).start();
        }
    };

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable cardBg(int fill, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(Math.max(0, radiusDp)));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable gradBg(int c1, int c2, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] { c1, c2 });
        d.setCornerRadius(dp(Math.max(0, radiusDp)));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private void clipRounded(View v, final int radiusDp) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(Math.max(0, radiusDp)));
            }
        });
    }

    private void attachPressAnim(final View v) {
        if (v == null) return;
        v.setOnTouchListener((view, event) -> {
            int act = event.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(90L)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(190L)
                        .setInterpolator(new OvershootInterpolator(1.6f)).start();
            }
            return false;
        });
    }

    private void animateViewFadeSlideIn(View v, int slideDp, long durMs, long delayMs) {
        if (v == null) return;
        v.animate().cancel();
        v.setAlpha(0f);
        v.setTranslationY(dp(slideDp));
        v.animate().alpha(1f).translationY(0f).setDuration(durMs).setStartDelay(delayMs)
                .setInterpolator(new DecelerateInterpolator(1.4f)).start();
    }

    private void animatePopScaleIn(View v) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setScaleX(0.9f);
        v.setScaleY(0.9f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260L)
                .setInterpolator(new OvershootInterpolator(1.15f)).start();
    }

    private void shakeView(View v) {
        if (v == null) return;
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{46,11,-7,-39,-91,-103,117,71,59,30,-2,-9}, 90),
                0f, -dp(7), dp(7), -dp(5), dp(5), -dp(2), dp(2), 0f);
        shk.setDuration(380L);
        shk.start();
    }

    private void clearSearchFocusAndHideIme() {
        if (etGameSearch != null) etGameSearch.clearFocus();
        if (gameListSection != null) gameListSection.requestFocus();
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            View tok = getCurrentFocus();
            if (tok == null) tok = gameListSection;
            if (imm != null && tok != null) imm.hideSoftInputFromWindow(tok.getWindowToken(), 0);
        } catch (Throwable ignored) {}
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                getWindow().setStatusBarColor(0xFFF1F5F9);
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }
        } catch (Throwable ignored) {}
        buildRootUi();
        runSplashTransition();
        new Thread(() -> {
            final boolean ok = Guard.verify(MainActivity.this);
            if (!ok) {
                ui.post(() -> {
                    if (isFinishing()) return;
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{122,45,4,-13,-41,-83,-105,123,1,22,58,12,-12,-38,-78,-103,120,76,62,25,-5}, 41))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-44,-50,-34,-68,-111,121,27,46,22,-72,-63,-77,-121,125,85,43,81,-15,-33,-66,-51,101,69,62,12,-17,-43,-81,-111,125,13,98,49,-20,-6,-33,-82,-103,59,94,54,15,-7,-38,-70,-107,119,18,48,30,-21,-114,-92,-126,120,94,40,4,-21,-122,-79,-116,102,2,46,6,25,-9,-34,-75,-102,118,25,8,39,-74,-7,-100,-93,50,112,0,36,-96}, 129))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{32,-4,-54,-74}, 101), (d, w) -> finish())
                            .show();
                });
            }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Guard.verify(this) == false) {
            finish();
            return;
        }
        if (dashboardView != null && (isAccountLoggedIn() || guestPreviewMode || Guard.isAdminBuild())) {
            renderGameCatalogCards();
            renderHomeLastUsedGame();
            refreshChecks();
            refreshMenuToggleTiles();
            verifySavedLicenseRealtime(false);
            checkPendingOtaPopups();
            if (!Guard.isAdminBuild()) {
                realtimeWatcherActive = true;
                ui.removeCallbacks(realtimePollTask);
                if (!catalogSyncInFlight) syncOnlineCatalogInternal(false);
                ui.postDelayed(realtimePollTask, 30000L);
            }
        } else if (!Guard.isAdminBuild()) {
            checkPendingOtaPopups();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        realtimeWatcherActive = false;
        ui.removeCallbacks(realtimePollTask);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN && OverlayService.isRunning) {
            if (authView != null && rootHost != null && authView.getVisibility() != View.VISIBLE) {
                rootHost.removeView(authView);
                authView = null;
            }
            if (gamesContainer != null && (dashboardView == null || dashboardView.getVisibility() != View.VISIBLE)) {
                gamesContainer.removeAllViews();
                lastCatalogRenderSig = "";
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (authView != null && authView.getVisibility() == View.VISIBLE) {
            super.onBackPressed();
            return;
        }
        if (gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            showGamePanel(false);
            return;
        }
        if (activeMainTab != 0) {
            switchMainTab(0);
            return;
        }
        super.onBackPressed();
    }

    private void buildRootUi() {
        rootHost = new FrameLayout(this);
        rootHost.setBackgroundColor(0xFFF8FAFC);

        splashView = buildSplash();
        bannerToast = new LinearLayout(this);
        bannerToast.setOrientation(LinearLayout.HORIZONTAL);
        bannerToast.setGravity(Gravity.CENTER_VERTICAL);
        bannerToast.setPadding(dp(12), dp(9), dp(16), dp(9));
        bannerToast.setBackground(roundBox(0xFF0F172A, 22, 0xFF6366F1, 1));
        bannerToast.setElevation(dp(10));
        FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL
        );
        bLp.topMargin = dp(18);
        bLp.leftMargin = dp(16);
        bLp.rightMargin = dp(16);
        bannerToast.setLayoutParams(bLp);
        bannerToast.setVisibility(View.GONE);

        ImageView bIcon = new ImageView(this);
        bIcon.setImageResource(R.drawable.app_icon);
        bIcon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams biLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        biLp.setMarginEnd(dp(8));
        bIcon.setLayoutParams(biLp);
        clipRounded(bIcon, 6);

        ivBannerSpinner = new ImageView(this);
        ivBannerSpinner.setImageDrawable(VectorIcons.make(VectorIcons.ICON_SPINNER, 0xFF38BDF8));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        spLp.setMarginEnd(dp(8));
        ivBannerSpinner.setLayoutParams(spLp);
        ivBannerSpinner.setVisibility(View.GONE);

        tvBannerToast = new TextView(this);
        tvBannerToast.setTextColor(0xFFFFFFFF);
        tvBannerToast.setTextSize(12.5f);
        tvBannerToast.setTypeface(Typeface.DEFAULT_BOLD);
        tvBannerToast.setMaxLines(3);

        bannerToast.addView(bIcon);
        bannerToast.addView(ivBannerSpinner);
        bannerToast.addView(tvBannerToast);

        rootHost.addView(splashView);
        rootHost.addView(bannerToast);
        setContentView(rootHost);

        ui.post(() -> {
            if (isFinishing()) return;
            if (isAccountLoggedIn() || Guard.isAdminBuild()) {
                ensureDashboardBuilt();
                dashboardView.setVisibility(View.GONE);
                refreshChecks();
            } else {
                ensureAuthBuilt();
                authView.setVisibility(View.GONE);
            }
            syncOnlineCatalog();
        });
    }

    private void ensureAuthBuilt() {
        if (authView != null || rootHost == null) return;
        authView = buildAuthScreen();
        rootHost.addView(authView, 0);
    }

    private void ensureDashboardBuilt() {
        if (dashboardView != null || rootHost == null) return;
        dashboardView = buildDashboard();
        rootHost.addView(dashboardView, 0);
    }

    private void enterGuestPreviewMode() {
        guestPreviewMode = true;
        ensureDashboardBuilt();
        if (authView != null) authView.setVisibility(View.GONE);
        dashboardView.setVisibility(View.VISIBLE);
        refreshChecks();
        lastCatalogRenderSig = "";
        renderGameCatalogCards();
        animateViewFadeSlideIn(dashboardView, 10, 260L, 0L);
        showToastPill(iconTxt(VectorIcons.ICON_INFO, 0xFF38BDF8, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-13,-104,48,59,53,82,-93,-46,-9,-49,111,8,96,12,-83,-107,-87,-50,14,-122,37,66,-83,-62,-26,-21,-97,56,28,-4,27,-68,-93,-72,-47,40,85,114,65,-14,-106,-47,79,108,45,88,-53,-22,-113,-33,-121,33,34,36,69,-84,1,-96,-7,-19,-67,92,125,66,-7,-97,-48,-106,51,43,51,84,-105,-48,-23,-60,-83,76,109,125,-23,-114,-7,-122,35,35,35,68,-96,0,-33,-8,-37,124,28,93,25,-66,-95,-74,-46,21,83,116,89}, 27),
                com.pp.gossiphub.Guard.d(new byte[]{-32,-67,-117,123,69,46,29,-87,-27,-88,-126,96,4,-95,-30,21,-128,-3,-84,-110,107,72,63,89,-1,-42,-69,-112,103,31,114,1,-30,-58,-83,-120,127,11,108,73,-58,-56,-88,-56,86,76,45,21,-96,-20,-37,-87,-119,107,26,62,13,-2,-46,-80,-121}, 176))));
    }

    private View buildSplash() {
        LinearLayout sp = new LinearLayout(this);
        sp.setOrientation(LinearLayout.VERTICAL);
        sp.setGravity(Gravity.CENTER);
        sp.setBackgroundColor(0xFFF8FAFC);
        sp.setPadding(dp(24), dp(24), dp(24), dp(24));

        FrameLayout logoCard = new FrameLayout(this);
        logoCard.setLayoutParams(new LinearLayout.LayoutParams(dp(104), dp(104)));
        logoCard.setPadding(dp(4), dp(4), dp(4), dp(4));
        logoCard.setBackground(cardBg(0xFFFFFFFF, 26, 0xFFE2E8F0, 2));
        logoCard.setElevation(dp(8));

        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.app_icon);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        clipRounded(iv, 22);
        logoCard.addView(iv);

        ScaleAnimation sa = new ScaleAnimation(0.85f, 1.0f, 0.85f, 1.0f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
        sa.setDuration(550);
        logoCard.startAnimation(sa);

        LinearLayout spTitleRow = new LinearLayout(this);
        spTitleRow.setOrientation(LinearLayout.HORIZONTAL);
        spTitleRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);
        spTitleRow.setPadding(0, dp(16), 0, dp(4));

        TextView spTitle = new TextView(this);
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-20,-5,-74,81,104}, 157));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{86,-61}, 118) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-33,-42,-69,-112,52,113,61,30,-29,-37,-85,-97,44,120,63,0,-4,-62}, 152));
        spSub.setTextColor(0xFF64748B);
        spSub.setTextSize(13);
        spSub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        spSub.setGravity(Gravity.CENTER);

        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setIndeterminate(true);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(140), dp(6));
        pbLp.topMargin = dp(22);
        pb.setLayoutParams(pbLp);

        sp.addView(logoCard);
        sp.addView(spTitleRow);
        sp.addView(spSub);
        sp.addView(pb);
        return sp;
    }

    private void runSplashTransition() {
        ui.postDelayed(() -> {
            if (isFinishing()) return;
            if (isAccountLoggedIn() || Guard.isAdminBuild() || guestPreviewMode) {
                ensureDashboardBuilt();
                if (authView != null) authView.setVisibility(View.GONE);
                dashboardView.setVisibility(View.VISIBLE);
                animateViewFadeSlideIn(dashboardView, 8, 240L, 0L);
                refreshChecks();
            } else {
                if (dashboardView != null) dashboardView.setVisibility(View.GONE);
                ensureAuthBuilt();
                authView.setVisibility(View.VISIBLE);
                animateViewFadeSlideIn(authView, 12, 260L, 0L);
            }
            AlphaAnimation fadeOut = new AlphaAnimation(1f, 0f);
            fadeOut.setDuration(280);
            splashView.startAnimation(fadeOut);
            ui.postDelayed(() -> {
                splashView.setVisibility(View.GONE);
                checkPendingOtaPopups();
            }, 280);
        }, 950L);
    }

    private GradientDrawable roundBox(int fill, int rDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(rDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable roundGrad(int c1, int c2, int rDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setCornerRadius(dp(rDp));
        return d;
    }

    private View buildAuthScreen() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFFF1F5F9);
        sv.setFillViewport(true);
        sv.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);
        wrap.setPadding(dp(16), dp(18), dp(16), dp(24));

        // Sleek Hero Header Banner
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(16), dp(18), dp(22));
        hero.setBackground(roundGrad(0xFF0F172A, 0xFF312E81, 18));
        hero.setElevation(dp(6));

        LinearLayout topLangRow = new LinearLayout(this);
        topLangRow.setOrientation(LinearLayout.HORIZONTAL);
        topLangRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView pillSec = new TextView(this);
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{46,74,-85,6,-86,-49,41,71,96,90,-28,-123,-17,-127,38,33,94,123,123,-5,-100,-31,88,119,16,109,20,-76,-77,-79,-42,63,78,107,121,-21,-115,-60,-120,33,17,37,66,-68,-62,-25,-60}, 206), com.pp.gossiphub.Guard.d(new byte[]{3,124,52,-54,-8,-124,-81,78,10,26,45,-60,-13,-105,-95,71}, 50))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-24,-94,-116,102,64,59,15}, 173) : com.pp.gossiphub.Guard.d(new byte[]{-98,59,16,59,92,-89,-40,-15,-12,117,18,97,18,-73,-114}, 126)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-15,-35}, 148) : com.pp.gossiphub.Guard.d(new byte[]{-84,-125}, 206);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{122,74,41,39,-5,-41,-69,-109}, 27), next).apply();
            if (rootHost != null) {
                if (authView != null) rootHost.removeView(authView);
                authView = buildAuthScreen();
                rootHost.addView(authView, 0);
                if (dashboardView != null) {
                    rootHost.removeView(dashboardView);
                    dashboardView = buildDashboard();
                    dashboardView.setVisibility(View.GONE);
                    rootHost.addView(dashboardView, 0);
                }
            }
        });
        topLangRow.addView(pillSec);
        topLangRow.addView(heroSpacer);
        topLangRow.addView(btnAuthLang);
        hero.addView(topLangRow);
        hero.addView(space(16));

        LinearLayout heroMid = new LinearLayout(this);
        heroMid.setOrientation(LinearLayout.HORIZONTAL);
        heroMid.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout logoFrame = new FrameLayout(this);
        LinearLayout.LayoutParams lfLp = new LinearLayout.LayoutParams(dp(64), dp(64));
        lfLp.setMarginEnd(dp(14));
        logoFrame.setLayoutParams(lfLp);
        logoFrame.setPadding(dp(3), dp(3), dp(3), dp(3));
        logoFrame.setBackground(roundBox(0xFFFFFFFF, 16, 0xFF818CF8, 1));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_icon);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        logo.setClipToOutline(true);
        logo.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(13));
            }
        });
        logoFrame.addView(logo);

        LinearLayout heroTxt = new LinearLayout(this);
        heroTxt.setOrientation(LinearLayout.VERTICAL);
        heroTxt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-23,-92,79,118}, 139));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{90,121}, 44));
        tvVerTag.setTextColor(0xFF93C5FD);
        tvVerTag.setTextSize(11f);
        tvVerTag.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams vtLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vtLp.setMarginStart(dp(7));
        tvVerTag.setLayoutParams(vtLp);
        tvVerTag.setPadding(dp(7), dp(2), dp(7), dp(2));
        tvVerTag.setBackground(roundBox(0x2660A5FA, 10, 0x5593C5FD, 1));

        titleLine.addView(tvTitle);
        titleLine.addView(tvVerTag);

        TextView tvSub = new TextView(this);
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-32,-111,54,56,46,75,-117,-53,-20,-63,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84,59,-38,-1,-3,119,16,112,20,-75,-98,-79,-42,49,-114,45,74,-93,-54,-17,-52,103,1,68,4,-91,-118,97,-128,-39,27,93,123,118,-6,-97,-9,-105,48,11,52,85,-121,-47,-10,-47,110,11,69,11,-84,-127,-88,-64,11,69,98,124,34,-63,-26,-55,-98,58,61,59,92,-85,-40,-16,-9,117,18,123}, 20), com.pp.gossiphub.Guard.d(new byte[]{34,-7,-56,-96,-51,101,69,106,6,-6,-121,-91,-105,97,66,54,4,-96,-2,-98,-77,-103,108,26,56,27,-12,-39,-96,-102,103}, 113)));
        tvSub.setTextColor(0xFFC7D2FE);
        tvSub.setTextSize(12.5f);
        tvSub.setPadding(0, dp(3), 0, 0);

        heroTxt.addView(titleLine);
        heroTxt.addView(tvSub);
        heroMid.addView(logoFrame);
        heroMid.addView(heroTxt);
        hero.addView(heroMid);

        wrap.addView(hero);
        wrap.addView(space(14));

        // Elevated Auth Card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFE2E8F0, 1));
        card.setElevation(dp(6));

        // Hardware Lock Status Pill
        LinearLayout devRow = new LinearLayout(this);
        devRow.setOrientation(LinearLayout.HORIZONTAL);
        devRow.setGravity(Gravity.CENTER_VERTICAL);
        devRow.setPadding(dp(12), dp(8), dp(12), dp(8));
        devRow.setBackground(roundBox(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));

        TextView tvDevPill = new TextView(this);
        tvDevPill.setText(iconTxt(VectorIcons.ICON_PHONE, 0xFF3730A3, Guard.getDeviceId(this)));
        tvDevPill.setTextColor(0xFF3730A3);
        tvDevPill.setTextSize(11f);
        tvDevPill.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvDevPill.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (Guard.needsAsyncDeviceResolve(this)) {
            new Thread(() -> {
                final String permId = Guard.getDeviceId(this);
                runOnUiThread(() -> tvDevPill.setText(iconTxt(VectorIcons.ICON_PHONE, 0xFF3730A3, permId)));
            }).start();
        }

        TextView tvDevLock = new TextView(this);
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,96,65,37,-60,-27,-61,97,6,0,62,91,-79,-37,-4,-57,120,17,81,21,-78,-117}, 168), com.pp.gossiphub.Guard.d(new byte[]{-14,-62,69,101,105,23,62,-39}, 195)));
        tvDevLock.setTextColor(0xFF4F46E5);
        tvDevLock.setTextSize(9.5f);
        tvDevLock.setTypeface(Typeface.DEFAULT_BOLD);
        tvDevLock.setPadding(dp(7), dp(2), dp(7), dp(2));
        tvDevLock.setBackground(roundBox(0xFFFFFFFF, 8, 0xFFA5B4FC, 1));

        devRow.addView(tvDevPill);
        devRow.addView(tvDevLock);
        card.addView(devRow);
        card.addView(space(14));

        // Mode Switcher: Sign In vs Create Account
        LinearLayout modeBar = new LinearLayout(this);
        modeBar.setOrientation(LinearLayout.HORIZONTAL);
        modeBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        modeBar.setBackground(roundBox(0xFFF1F5F9, 12, 0xFFE2E8F0, 1));

        final TextView tabSignIn = new TextView(this);
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-18,-101,60,46,56,81,-111,-43,-14,-37}, 30), com.pp.gossiphub.Guard.d(new byte[]{62,-27,-52,-92,-55,65,73}, 109)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,79,-26,-125,-32,-125,37,32,32,121,86,61,-36,-3,-1,121,31,90,22,-77,-101,-77,-44,47,80,105,123,-19,-118,-11,-118,47,33,39,64,-83,-60,-28,-17,97,6,32}, 169), com.pp.gossiphub.Guard.d(new byte[]{118,38,22,-13,-59,-75,-49,79,78,47,4,-1,-57,-68}, 53)));
        tabSignUp.setGravity(Gravity.CENTER);
        tabSignUp.setTextSize(13f);
        tabSignUp.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignUp.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignUp.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        modeBar.addView(tabSignIn);
        modeBar.addView(tabSignUp);
        card.addView(modeBar);
        card.addView(space(14));

        // Name Input (Create Account only)
        final LinearLayout nameWrap = new LinearLayout(this);
        nameWrap.setOrientation(LinearLayout.VERTICAL);
        TextView lblName = new TextView(this);
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-14,115,20,123,16,-87,-122,-83,-54,53,74,111,88,39,-58,-29,-52,99,4,127,0,89,-80}, 54), com.pp.gossiphub.Guard.d(new byte[]{-42,-40,-93,-97,98,76,53,75,-60,-56,-91,-126}, 146)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-41,-1,-105,33,14,12,0,-18,-46}, 178));
        etName.setSingleLine(true);
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        etName.setTextColor(0xFF0F172A);
        etName.setHintTextColor(0xFF94A3B8);
        etName.setTextSize(14f);
        etName.setPadding(dp(14), dp(12), dp(14), dp(12));
        etName.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        nameWrap.addView(etName);
        nameWrap.addView(space(12));
        nameWrap.setVisibility(View.GONE);
        card.addView(nameWrap);

        TextView lblEm = new TextView(this);
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,71,63,88,-77,-36,-4,-3,121,30,80,22,-77,-122}, 130), com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-127,-106,114,29,29,31,-2,-53,-67,-124,101}, 162)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{119,89,58,19,-43,-45,-66,-109,120,92,97,13,-30,-63}, 25));
        etEmail.setSingleLine(true);
        etEmail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etEmail.setTextColor(0xFF0F172A);
        etEmail.setHintTextColor(0xFF94A3B8);
        etEmail.setTextSize(14f);
        etEmail.setPadding(dp(14), dp(12), dp(14), dp(12));
        etEmail.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        card.addView(etEmail);
        card.addView(space(12));

        TextView lblPw = new TextView(this);
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,107,0,89,-96,-35,-6,-61,122,31,75,23,-79,-86,-76,-43,44,81,118,95,-18,-118,-63,-117,44,8}, 131), com.pp.gossiphub.Guard.d(new byte[]{2,16,-29,-36,-71,-126,126,79}, 82)));
        lblPw.setTextColor(0xFF1E293B);
        lblPw.setTextSize(12f);
        lblPw.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblPw);
        card.addView(space(5));

        LinearLayout pwBox = new LinearLayout(this);
        pwBox.setOrientation(LinearLayout.HORIZONTAL);
        pwBox.setGravity(Gravity.CENTER_VERTICAL);
        pwBox.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        pwBox.setPadding(dp(14), dp(2), dp(6), dp(2));

        final EditText etPass = new EditText(this);
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{123,56,117,20,-107,-106,-79,-14,51,82,79,76,-17,-84,-23,-120,9,10,37,102,-89,-58,-61,-64}, 153));
        etPass.setSingleLine(true);
        etPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPass.setTextColor(0xFF0F172A);
        etPass.setHintTextColor(0xFF94A3B8);
        etPass.setTextSize(14f);
        etPass.setBackground(null);
        etPass.setPadding(0, dp(10), dp(6), dp(10));
        etPass.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final boolean[] pwVis = { false };
        final TextView btnTogglePw = new TextView(this);
        btnTogglePw.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF64748B, ""));
        btnTogglePw.setTextSize(15f);
        btnTogglePw.setTextColor(0xFF64748B);
        btnTogglePw.setPadding(dp(10), dp(8), dp(10), dp(8));
        btnTogglePw.setOnClickListener(v -> {
            pwVis[0] = !pwVis[0];
            if (pwVis[0]) {
                etPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                btnTogglePw.setTextColor(0xFF4F46E5);
            } else {
                etPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                btnTogglePw.setTextColor(0xFF64748B);
            }
            if (etPass.getText() != null) etPass.setSelection(etPass.getText().length());
        });
        pwBox.addView(etPass);
        pwBox.addView(btnTogglePw);
        card.addView(pwBox);
        card.addView(space(12));

        // Confirm Password (Create Account only)
        final LinearLayout pwConfirmWrap = new LinearLayout(this);
        pwConfirmWrap.setOrientation(LinearLayout.VERTICAL);
        TextView lblPw2 = new TextView(this);
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-16,-103,62,9,54,83,-84,-45,-12,-30,112,8,81,13,-86,-107,-86,-49,56,71,97,104,-28,-123,-29,65,96,57,22,61,90,-92,-38,-1,-50,119,17,88,20,-75,-88,-79,-42,48,78,107,72,43,-54,-17,-3,103,0,117,4,-92,-93,-95,-58,-41}, 28), com.pp.gossiphub.Guard.d(new byte[]{-106,-101,125,84,56,2,-30,-114,-99,-115,120,89,62,7,-11,-62}, 213)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{126,59,120,27,-104,-107,-76,-11,54,81,82,83,-14,-81,-20,-113,12,9,40,105,-86,-59,-58,-57}, 156));
        etPass2.setSingleLine(true);
        etPass2.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPass2.setTextColor(0xFF0F172A);
        etPass2.setHintTextColor(0xFF94A3B8);
        etPass2.setTextSize(14f);
        etPass2.setPadding(dp(14), dp(12), dp(14), dp(12));
        etPass2.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        pwConfirmWrap.addView(etPass2);
        pwConfirmWrap.addView(space(10));
        pwConfirmWrap.setVisibility(View.GONE);
        card.addView(pwConfirmWrap);

        tvAuthErr = new TextView(this);
        tvAuthErr.setTextColor(0xFFDC2626);
        tvAuthErr.setTextSize(11.5f);
        tvAuthErr.setTypeface(Typeface.DEFAULT_BOLD);
        tvAuthErr.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
        tvAuthErr.setVisibility(View.GONE);
        card.addView(tvAuthErr);
        card.addView(space(8));

        final boolean[] isSignUpMode = { false };
        final Button btnEmailSubmit = new Button(this);
        btnEmailSubmit.setTextColor(0xFFFFFFFF);
        btnEmailSubmit.setTextSize(14f);
        btnEmailSubmit.setAllCaps(false);
        btnEmailSubmit.setTypeface(Typeface.DEFAULT_BOLD);
        btnEmailSubmit.setPadding(dp(14), dp(13), dp(14), dp(13));
        btnEmailSubmit.setElevation(dp(3));

        final Runnable applyAuthModeUi = () -> {
            tvAuthErr.setVisibility(View.GONE);
            if (isSignUpMode[0]) {
                tabSignIn.setBackground(null);
                tabSignIn.setTextColor(0xFF64748B);
                tabSignUp.setBackground(roundBox(0xFFFFFFFF, 9, 0xFFCBD5E1, 1));
                tabSignUp.setTextColor(0xFF4F46E5);
                tabSignUp.animate().scaleX(1.03f).scaleY(1.03f).setDuration(120L)
                        .withEndAction(() -> tabSignUp.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()).start();
                if (nameWrap.getVisibility() != View.VISIBLE) {
                    nameWrap.setVisibility(View.VISIBLE);
                    animateViewFadeSlideIn(nameWrap, -10, 220L, 0L);
                }
                if (pwConfirmWrap.getVisibility() != View.VISIBLE) {
                    pwConfirmWrap.setVisibility(View.VISIBLE);
                    animateViewFadeSlideIn(pwConfirmWrap, -10, 240L, 30L);
                }
                btnEmailSubmit.setBackground(roundGrad(0xFF059669, 0xFF0D9488, 12));
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,64,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-84,-72,-47,40,85,114,122,-14,-105,-8,-113,41,32,44,77,-107,9,-88,-63,34,69,99,107,-30,-121,-16,-65,-40,34,-100,59,92,-116,-40,-15,-58,117,19,82,18,-73,-104,111,-116,11,62}, 135), com.pp.gossiphub.Guard.d(new byte[]{-39,-53,-67,-106,98,80,116,50,-15,-46,-65,-102,96,89,108,77,-86,-27,-89,-124,109,5,0,6,-12,-56,-93,-70,-34,-1,-70,-55}, 154))));
            } else {
                tabSignUp.setBackground(null);
                tabSignUp.setTextColor(0xFF64748B);
                tabSignIn.setBackground(roundBox(0xFFFFFFFF, 9, 0xFFCBD5E1, 1));
                tabSignIn.setTextColor(0xFF4F46E5);
                tabSignIn.animate().scaleX(1.03f).scaleY(1.03f).setDuration(120L)
                        .withEndAction(() -> tabSignIn.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()).start();
                nameWrap.setVisibility(View.GONE);
                pwConfirmWrap.setVisibility(View.GONE);
                btnEmailSubmit.setBackground(roundGrad(0xFF4F46E5, 0xFF7C3AED, 12));
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,35,80,105,121,-19,-118,-52,-118,47,0,-25,6,-93,-79,-93,-60,49,64,24,95,29,-70,-109,122,-101,30,37}, 83), com.pp.gossiphub.Guard.d(new byte[]{63,-30,-51,-89,-56,78,72,101,-122,5,48}, 108))));
            }
        };
        attachPressAnim(btnEmailSubmit);
        tabSignIn.setOnClickListener(v -> {
            isSignUpMode[0] = false;
            applyAuthModeUi.run();
        });
        tabSignUp.setOnClickListener(v -> {
            isSignUpMode[0] = true;
            applyAuthModeUi.run();
        });
        applyAuthModeUi.run();

        btnEmailSubmit.setOnClickListener(v -> {
            String nm = etName.getText() == null ? "" : etName.getText().toString().trim();
            String em = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
            String pw = etPass.getText() == null ? "" : etPass.getText().toString();
            String pw2 = etPass2.getText() == null ? "" : etPass2.getText().toString();
            if (em.isEmpty() || !em.contains("@") || pw.isEmpty()) {
                tvAuthErr.setTextColor(0xFFDC2626);
                tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-20,-109,52,17,48,73,-79,-51,-22,-2,-86,73,110,96,-26,-125,-22,-125,37,38,32,121,121,-3,-102,-23,90,121,30,88,22,-77,-104,-77,-44,19,-112,47,72,-89,-52,-19,-44,105,14,127,6,-93,-73,-93,-59,30,64,25,96,29,-70,-117,-70,-34,21,87,112,84,52,-45,-12,-41,112,9,113,13,-86,-125}, 22), com.pp.gossiphub.Guard.d(new byte[]{-28,-65,-105,112,67,42,78,-24,-62,-65,-113,123,8,38,70,-13,-59,-81,-117,101,0,90,51,28,-11,-41,-6,-104,118,83,118,5,-11,-64,-95,-122,127,93,42,67}, 180))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-49,100,5,124,1,-90,-89,-34,-5,-17,123,29,70,24,-79,-120,-75,-46,35,82,118,125,-17,-120,-20,76,107,12,92,8,-95,-120,-91,-62,41,66,103,117,31,-71,-80,-68,-35,45,89,127,112,54,-43,-13,-33,-78,81,118,106,-18,-117,-39,-117,45,36,40,65,-79,-59,-30,-45,98,6,71,63,88,-83,28,-69,-36,32,88,113,82,-11,-109,-44,82,113,22,118,14,-85,-128,-85,-51,14}, 39), com.pp.gossiphub.Guard.d(new byte[]{-28,-78,-127,98,71,32,28,-23,-116,-90,-97,122,92,103,4,-32,-124,-94,-106,33,76,90,63,14,-24,-101,-20,-39,123,95,55,7,-11,-48,-90,-108,98,92,96}, 180))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,30,51,84,-81,-48,-23,-42,109,10,88,10,-82,-73,-89,-64,59,68,101,82,-31,-121,-78,-66,-37,61,-101,58,95,-66,-41,-15,-12,116,21,77,17,-73,-92,110,-115,42,5,42,78,-113,-57,-32,-41,100,4,69,1,-90,-73,-34,-5,-61}, 118), com.pp.gossiphub.Guard.d(new byte[]{70,84,39,0,-27,-34,-94,-117,125,13,40,4,-86,-57,-89,-109,38,72,37,23,-31,-55,-18}, 22))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-13,-54,115,20,88,16,-87,-122,-83,-53,6,74,111,119,39,-58,-29,-64,99,5,73,0,89,-82,-35,-6,-60,-70,89,126,78,-10,-109,-50,-109,53,60,48,73,-107,-51,-21,-20,-92,-121,-26}, 101), com.pp.gossiphub.Guard.d(new byte[]{81,67,53,14,-6,-60,-94,-116,42,72,43,4,-23,-48,-86,-105,44,15,110}, 18))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,118,3,-92,-74,-96,-7,-7,125,26,115,-38,-7,-98,-18,-106,51,46,51,85,-100,-48,-23,-11,109,11,76,-60,39,6}, 134), com.pp.gossiphub.Guard.d(new byte[]{-111,-120,103,113,87,51,27,-69,-45,-73,-42,57,24}, 194)));
            tvAuthErr.setVisibility(View.GONE);
            final boolean doSignUp = isSignUpMode[0];
            new Thread(() -> {
                Guard.AccountResult res = doSignUp
                        ? Guard.registerAccountWithEmail(this, nm, em, pw)
                        : Guard.loginAccountWithEmail(this, em, pw);
                ui.post(() -> {
                    btnEmailSubmit.setEnabled(true);
                    btnEmailSubmit.setAlpha(1f);
                    applyAuthModeUi.run();
                    if (res.ok) {
                        onAccountLoginSuccess(res);
                    } else {
                        tvAuthErr.setTextColor(0xFFDC2626);
                        tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-119,-110,114,77,33,13,-10,-56,-93,-66,-118,116,83,53,90,-1,-39,-66,-102,112,80}, 200) : res.error));
                        tvAuthErr.setVisibility(View.VISIBLE);
                        shakeView(tvAuthErr);
                    }
                });
            }).start();
        });
        card.addView(btnEmailSubmit);
        card.addView(space(8));

        Button btnGuestPreview = new Button(this);
        btnGuestPreview.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF4F46E5, tr(
                com.pp.gossiphub.Guard.d(new byte[]{41,78,-126,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-47,-70,89,126,81,-10,-110,-45,-109,52,39,48,72,-113,-51,-22,-61,-86,-122,-24,7,-96,-113,-92,-60,15,65,102,111,30,-69,-125,-69,-36,52,88,113,73,-11,-110,-38,82,-71,80,105,92,-19,-118,-36,-118,47,47,39,64,-83,4,-93,-60,26,64,25,96,29,-69,-89,-70,-33,38,87,112,114,61}, 201),
                com.pp.gossiphub.Guard.d(new byte[]{-110,-109,101,105,87,56,11,-69,-5,-87,-120,55,-44,-43,-42,-77,-16,-93,-97,120,93,40,76,-52,-53,-92,-115,116,6,99,68,-60,-41,-88,-124,-102,109,29,116,53,-11,-103,-108,-104,113,92,58,90}, 194))));
        btnGuestPreview.setTextColor(0xFF4338CA);
        btnGuestPreview.setTextSize(12f);
        btnGuestPreview.setTypeface(Typeface.DEFAULT_BOLD);
        btnGuestPreview.setAllCaps(false);
        btnGuestPreview.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnGuestPreview.setBackground(roundBox(0xFFEEF2FF, 11, 0xFFC7D2FE, 1));
        attachPressAnim(btnGuestPreview);
        btnGuestPreview.setOnClickListener(v -> enterGuestPreviewMode());
        card.addView(btnGuestPreview);
        card.addView(space(10));

        TextView tvHintFooter = new TextView(this);
        tvHintFooter.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-91,-62,43,66,103,72,-46,-2,-101,-20,-101,61,56,56,81,-119,21,-76,-43,62,81,118,81,46,-51,-22,-61,106,15,108,7,-95,-92,-92,-59,42,-127,32,121,121,-3,-102,-46,-102,63,36,55,80,-85,-44,-11,-62,-79,80,105,87,-19,-118,-7,-118,46,47,-25,-63,85,86,38,20,-24,-59,-56,-2,-68,108,75,125,89,120,17,112,21,-78,-116,-78,-42,15,79,105,106,44,-53,-20,-2,104,0,65,5,-94,-115,98,-127,38,45,94,123,67,-5,-100,-31,-104,48,59,53,82,-116,18,-79,-42,28,-114,-101,-68,99,69,39,13,-64,-57,-94,-123,35,-62,-25,-40,-97,57,58,60,93,-123,-39,-2,-15,118,19,126,-45,-14,-105,-57,-113,40,19,44,77,-115,-55,-18,-58,-90,69,98,69,-30,-122,-57,-65,-40,11,92,125,94,-7,-97,-48,86,117,18,121,18,-73,-114,-81,-56,61,76,109,70,-23,-113,-64,-122,35,12,35,71,-91}, 69),
                com.pp.gossiphub.Guard.d(new byte[]{-114,-80,-112,48,78,52,21,-19,-104,-72,-124,53,90,54,5,-79,-58,-90,-99,100,88,36,24,-74,-120,-109,-121,117,4,100,50,-13,-59,-55,-73,-104,107,27,27,9,-24,-112,-10,-108,118,92,36,20,-80,-37,-95,-51,105,83,58,5,-25,-43,-93,-59,99,66,47,4,-13,-77,-98,-83,-114,114,89,60,11,-73,-112,-11,-121,118,70,36,0,-81,-55,-72,-123,111,79,58,72,-31,-49,-73,-105,119,12}, 192)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{49,86,-91,-50,-22,-31,107,12,121,8,-95,-126,-91,-62,60,66,103,127,31,-72,-126,124,-101,60,60,56,80,-101,-43,-14,-36,114,23,110,15,-88,-72,-84,-51,52,73,110,110,-26,-125,-20,-125,37,44,32,121,97,61,-36,-4,-35,121,30,72,22,-77,-117,115,-110,55,17,47,72,-78,-52,-19,-57,105,14,121,6,-93,-93,-93,-60,57,64,24,89,-35,-4,-99,-24,-103,62,34,-10,21,-78,-106,-78,-41,46,79,104,120,-20,-115,-26,-119,47,32,-26,7,-124,-73,98,-127,38,26,94,123,84,-5,-99,-44,-104,49,25,-11,20,-75,-103,-79,-41,4,78,107,68,-21,-115,-50,72,103,0,119,4,-91,-75,-95,-58,-8,126,27,116,-37,-6,-97,-51,-105,48,5,52,85,-96,-47,-9,-24,-82,77,106,71,-22,-114,-59,-121,32,23,36,69,-105,1,-96,-7,-57,125,26,119,26,-66,-65,-73,-45,49}, 209),
                com.pp.gossiphub.Guard.d(new byte[]{62,-5,-38,-80,-41,119,86,55,28,-25,-33,-92,-49,103,94,108,24,-2,-37,-95,-124,114,73,61,67,-18,-50,-93,-76,-101,121,28,47,21,-71,-119,-9,-110,112,66,58,17,-12,-98,-17,-93,120,64,63,3,-92,-52,-94,-112,108,71,38,66,-19,-49,-40,-73,-109,60,82,41,89,-6,-37,-71,-106,127,86,54,95}, 123))));
        tvWarn.setTextColor(0xFF64748B);
        tvWarn.setTextSize(11f);
        tvWarn.setGravity(Gravity.CENTER);
        wrap.addView(tvWarn);

        sv.addView(wrap);
        animateViewFadeSlideIn(hero, 10, 320L, 40L);
        animateViewFadeSlideIn(card, 16, 360L, 90L);
        return sv;
    }

    private void onAccountLoginSuccess(Guard.AccountResult res) {
        guestPreviewMode = false;
        saveAccountState(res);
        if (authView != null) authView.setVisibility(View.GONE);
        rebuildDashboardPreservingTab(0);
        if (dashboardView != null) {
            dashboardView.setVisibility(View.VISIBLE);
            animateViewFadeSlideIn(dashboardView, 12, 280L, 0L);
        }
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,4,53,82,-124,-46,-9,-9,111,8,101,-52,-21,-116,-15,-120,33,13,37,66,-79,24,97}, 120), com.pp.gossiphub.Guard.d(new byte[]{-26,-67,-108,124,84,52,79,-25,-61,-10,-53}, 181)) + getAccountEmail()));
    }

    private View buildDashboard() {
        LinearLayout dashRoot = new LinearLayout(this);
        dashRoot.setOrientation(LinearLayout.VERTICAL);
        dashRoot.setBackgroundColor(0xFFF1F5F9);
        dashRoot.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // 1. Fixed Non-Scrolling Brand Header
        LinearLayout headerWrap = new LinearLayout(this);
        headerWrap.setOrientation(LinearLayout.VERTICAL);
        headerWrap.setPadding(dp(14), dp(12), dp(14), dp(8));
        headerWrap.setBackgroundColor(0xFFF1F5F9);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), dp(12), dp(14), dp(12));
        header.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFE2E8F0, 1));
        header.setElevation(dp(4));

        ImageView ivLogo = new ImageView(this);
        ivLogo.setImageResource(R.drawable.app_icon);
        ivLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(46), dp(46));
        logoLp.setMarginEnd(dp(12));
        ivLogo.setLayoutParams(logoLp);
        clipRounded(ivLogo, 13);

        LinearLayout hTitleCol = new LinearLayout(this);
        hTitleCol.setOrientation(LinearLayout.VERTICAL);
        hTitleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout hTitleRow = new LinearLayout(this);
        hTitleRow.setOrientation(LinearLayout.HORIZONTAL);
        hTitleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{116,19,66,-51,-24,-17}, 36));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-107,-126}, 181) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{-52,-53,-92,-115,39,98,36,23,-21,-64,-82,-127,-115,122}, 139));
        sub.setTextColor(0xFF64748B);
        sub.setTextSize(11.5f);
        sub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        hTitleCol.addView(hTitleRow);
        hTitleCol.addView(sub);

        FrameLayout btnHeaderGift = new FrameLayout(this);
        LinearLayout.LayoutParams giftBtnLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        giftBtnLp.setMarginEnd(dp(8));
        btnHeaderGift.setLayoutParams(giftBtnLp);
        btnHeaderGift.setBackground(roundBox(0xFFFFFBEB, 11, 0xFFFCD34D, 1));
        ImageView ivHeaderGift = new ImageView(this);
        ivHeaderGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_KEY, 0xFF6D28D9));
        ivHeaderGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        btnHeaderGift.addView(ivHeaderGift);
        attachPressAnim(btnHeaderGift);
        btnHeaderGift.setOnClickListener(v -> showLicenseDialog("", null, false, false));

        tvTopBadge = new TextView(this);
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{10,32,-62,-27,-114,-83,77,101}, 73)));
        tvTopBadge.setTextColor(0xFFD97706);
        tvTopBadge.setTextSize(10.5f);
        tvTopBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvTopBadge.setPadding(dp(10), dp(7), dp(10), dp(7));
        tvTopBadge.setBackground(roundBox(0xFFFFFBEB, 11, 0xFFFDE68A, 1));
        attachPressAnim(tvTopBadge);
        tvTopBadge.setOnClickListener(v -> showLicenseInfoPanel());

        header.addView(ivLogo);
        header.addView(hTitleCol);
        header.addView(btnHeaderGift);
        header.addView(tvTopBadge);
        headerWrap.addView(header);
        dashRoot.addView(headerWrap);

        // 2. Scrollable Body Container (Header & Bottom Nav stay fixed)
        dashScroll = new ScrollView(this);
        dashScroll.setBackgroundColor(0xFFF1F5F9);
        dashScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(4), dp(14), dp(18));

        loadDefaultOrCachedCatalog();

        // Tab 0: HOME (Clean Quick Status & Actions)
        LinearLayout hSec = new LinearLayout(this);
        hSec.setOrientation(LinearLayout.VERTICAL);

        LinearLayout setupCard = new LinearLayout(this);
        setupCard.setOrientation(LinearLayout.VERTICAL);
        setupCard.setPadding(dp(14), dp(13), dp(14), dp(14));
        setupCard.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFE2E8F0, 1));
        setupCard.setElevation(dp(2));

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-2,-69,-103,116,64,58,28,-10,-112,-117,-121,126,92,39,11,-16}, 184), com.pp.gossiphub.Guard.d(new byte[]{-115,-123,105,72,33,0,-26,-64,-24,-53,42}, 206));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-90,-101,115,6,0,10,-28,-53,-81,-123}, 139), com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-90,-43,87,91,55,18,-5}, 152));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,36,32,120,115,-3,-102,-12,-102,63,6,55,80,-128,-44,-12,-1,113,22,80,14,-85,-109,-85,-52,36,-120,39,64,-110,-60,-28,-27,97,6,17,62,91,-92}, 99), com.pp.gossiphub.Guard.d(new byte[]{58,-3,-42,-65,-39,84,94,53,16,-6,-64,-73,-126}, 125)), com.pp.gossiphub.Guard.d(new byte[]{8,119,55,-10,-64,-70,-124,116}, 56));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{56,-12,-37,-71,-126,52,117,62,30,-15,-37,-89,-125,107,11,14,0,-5,-41,-86,-124,125}, 121));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-50,-68,-97,112,91,62,29,-83}, 190) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,117,4,-92,-93,-95,-58,-32,-66,93,122,97,-6,-98,-33,-105,48,32}, 135), com.pp.gossiphub.Guard.d(new byte[]{-12,-86,-117,119,2,2,8,26,-3,-42}, 166)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-50,97,7,62,62,91,-92,-37,-3,-12,120,17,73,-43,-12,-107,-41,-111,55,34,46,75,-93,-53,-20,-41,104,1,83,5,-93,-82,-94,-57,56,127,25,90,28,-67,-126}, 36), com.pp.gossiphub.Guard.d(new byte[]{-29,-81,-80,-115,105,28,26,25,-6,-35,-92,-123}, 161)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-44,101,2,125,2,-89,-89,-33,-8,-59,124,28,93,25,-66,-97,-74,-46,25,83,116,73}, 40), com.pp.gossiphub.Guard.d(new byte[]{20,30,-11,-48,-70,-128,119,66}, 88)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,105,-5,-99,-39,88,119,16,70,-44,-13,-108,-31,-112,41,17,45,74,-86,-54,-17,-41,103,0,107}, 190), com.pp.gossiphub.Guard.d(new byte[]{85,88,37,8,-70,-97,-8,-91,115,81,49,22,-1}, 30)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{37,-11,-61,-85,-118,126,74,39,73,-96,-25,-124,-119,101,64,41,12,-17,-15,-37,-92,-55,47,19}, 113), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-22,110,10,65,11,-84,-122,-88,-63,56,69,98,66,-30,-121,-18,-65,-40,34,92,125,82,57,-40,-15,-29,117,18,123,18,-74,-67,-81,-56,18,76,109,84,-23,-114,-46,-122,34,41,35,68,-98}, 49), com.pp.gossiphub.Guard.d(new byte[]{0,13,-17,-44,-34,-67,-119,60,122,62,20,-15,-39}, 67)), 0xFF0284C7,
                v -> openAdminTelegram());
        homeGridRow2.addView(homeBoxTg);

        setupCard.addView(space(10));
        setupCard.addView(btnPerm);
        setupCard.addView(space(8));
        setupCard.addView(homeGridRow1);
        setupCard.addView(space(10));
        setupCard.addView(homeGridRow2);
        hSec.addView(setupCard);

        homeSection = hSec;
        root.addView(homeSection);

        // Tab 1: STORE & MY LIBRARY (Search + Filter Switcher + Sync + Game Cards)
        LinearLayout listSec = new LinearLayout(this);
        listSec.setOrientation(LinearLayout.VERTICAL);
        listSec.setFocusable(true);
        listSec.setFocusableInTouchMode(true);
        listSec.setDescendantFocusability(LinearLayout.FOCUS_BEFORE_DESCENDANTS);
        listSec.setVisibility(View.GONE);

        // Search Box
        LinearLayout searchWrap = new LinearLayout(this);
        searchWrap.setOrientation(LinearLayout.HORIZONTAL);
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.setPadding(dp(12), dp(4), dp(10), dp(4));
        searchWrap.setBackground(roundBox(0xFFFFFFFF, 12, 0xFFCBD5E1, 1));
        searchWrap.setElevation(dp(1));

        ImageView ivSearchIco = new ImageView(this);
        ivSearchIco.setImageDrawable(VectorIcons.make(VectorIcons.ICON_SEARCH, 0xFF64748B));
        LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams(dp(17), dp(17));
        siLp.setMarginEnd(dp(8));
        ivSearchIco.setLayoutParams(siLp);

        etGameSearch = new EditText(this);
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,77,25,-65,-80,-74,-45,58,-109,50,87,-88,-49,-24,-45,108,13,122,9,-81,-86,-90,-61,30,-125,34,71,-107,-1,-104,-19,-100,60,59,57,94,-65,24,123,90}, 156), com.pp.gossiphub.Guard.d(new byte[]{9,28,-7,-59,-75,-99,52,84,51,28,-11,-36,-32,-61,34}, 90)));
        etGameSearch.setSingleLine(true);
        etGameSearch.setBackground(null);
        etGameSearch.setTextColor(0xFF0F172A);
        etGameSearch.setHintTextColor(0xFF94A3B8);
        etGameSearch.setTextSize(13f);
        etGameSearch.setPadding(0, dp(7), 0, dp(7));
        etGameSearch.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final ImageView ivSearchClear = new ImageView(this);
        ivSearchClear.setImageDrawable(VectorIcons.make(VectorIcons.ICON_CLOSE, 0xFF64748B));
        ivSearchClear.setPadding(dp(4), dp(4), dp(4), dp(4));
        ivSearchClear.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        ivSearchClear.setVisibility(View.GONE);
        ivSearchClear.setOnClickListener(v -> etGameSearch.setText(""));

        etGameSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                currentGameQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                ivSearchClear.setVisibility(currentGameQuery.isEmpty() ? View.GONE : View.VISIBLE);
                renderGameCatalogCards();
            }
        });

        searchWrap.addView(ivSearchIco);
        searchWrap.addView(etGameSearch);
        searchWrap.addView(ivSearchClear);
        listSec.addView(searchWrap);
        listSec.addView(space(9));

        // Segmented Switcher: Store | My Library
        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        switchRow.setBackground(roundBox(0xFFE2E8F0, 12, 0xFFCBD5E1, 1));

        btnCatalogStore = new TextView(this);
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-44,-46,-86,-106,102}, 135));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-92,-36,87,83,59,10,-10,-60,-84}, 190));
        btnCatalogLibrary.setGravity(Gravity.CENTER);
        btnCatalogLibrary.setTextSize(12.5f);
        btnCatalogLibrary.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogLibrary.setPadding(0, dp(8), 0, dp(8));
        btnCatalogLibrary.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogLibrary.setOnClickListener(v -> switchCatalogFilter(true));

        switchRow.addView(btnCatalogStore);
        switchRow.addView(spaceW(4));
        switchRow.addView(btnCatalogLibrary);
        listSec.addView(switchRow);
        listSec.addView(space(9));
        updateCatalogFilterTabsUi();

        // Compact Live Sync Strip
        LinearLayout moreCard = new LinearLayout(this);
        moreCard.setOrientation(LinearLayout.HORIZONTAL);
        moreCard.setGravity(Gravity.CENTER_VERTICAL);
        moreCard.setPadding(dp(12), dp(9), dp(12), dp(9));
        moreCard.setBackground(roundBox(0xFFFFFFFF, 12, 0xFFC7D2FE, 1));

        ImageView mBadge = new ImageView(this);
        mBadge.setImageDrawable(VectorIcons.make(VectorIcons.ICON_REFRESH, 0xFF4F46E5));
        mBadge.setPadding(dp(9), dp(9), dp(9), dp(9));
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        mbLp.setMarginEnd(dp(11));
        mBadge.setLayoutParams(mbLp);
        mBadge.setBackground(roundBox(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));

        LinearLayout mCol = new LinearLayout(this);
        mCol.setOrientation(LinearLayout.VERTICAL);
        mCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView mTitle = new TextView(this);
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,72,12,-83,-126,-87,-50,53,70,99,90,-29,-124,-58,-128,-39,54,-99,60,93,-115,-39,-1,-16,118,19,122,-45,-14,-105,-61,79,110,11,126,11,-84,-105,-88,-63,1,69,98,91,-30,-122,-57,-65,-40,53,92,124,119,-7,-98,-17,86,117,18,107,18,-73,-113,-81,-56,20,76,108,103,-23,-114,-46,70,101,2,86,2,-89,-112,-33,-7,-4,124,29,114}, 143), com.pp.gossiphub.Guard.d(new byte[]{75,78,56,22,-76,-4,-68,-99,121,65,43,77,-53,-54,-89,-116,123,7,96,69,-56,-54,-95,-124,110,108,91}, 24)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,78,-27,-126,-25,-126,38,33,95,120,85,60,-37,-4,-18,120,16,81,21,-78,-99,126,81,112,9,100,13,-85,-90,-86,-49,56,71,96,91,-28,-123,-59,-127,38,39,-98,61,90,-120,26,-71,-34,37,86,115,74,-13,-108,-42,-112,41,22,45,75,-116,-54,-17,-64,103,1,72,4,-91,-102,97,-128,-39,38,93,123,118,-6,-97,-57,-105,49,56,52,85,-67,-47,-10,-47,110,11,83,11,-84,-105,-88,-63,62,-123,36,69,-78,-63,-26,-32,-98,59,23,59,93,-108,-40,-15,-58,117,19,84,18,-73,-122,111,-114,43,57,43,76,-71,-56,-31,-62,101,3,68,-62,-31,-122,-96,-66,-38,17,91,124,86,-8,-111,-24,-107,50,25,-14,17,-74,-70,-82,-53,60,75,109,104,-24,-127,-18}, 168), com.pp.gossiphub.Guard.d(new byte[]{-99,-119,119,6,49,11,-93,-48,-92,-122,-115,123,78,52,91,-3,-40,-75,-110,101,25,116,3,-32,-40,-77,-118,125,13,106,75,-8,-52,-87,-117,114,76,41,6,-94,-51,-87,-68,-101,115,79,62}, 201)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-115,-67,81}, 181));
        mSoon.setTextColor(0xFF4F46E5);
        mSoon.setTextSize(9.5f);
        mSoon.setTypeface(Typeface.DEFAULT_BOLD);
        mSoon.setPadding(dp(9), dp(5), dp(9), dp(5));
        mSoon.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));

        moreCard.addView(mBadge);
        moreCard.addView(mCol);
        moreCard.addView(mSoon);
        attachPressAnim(moreCard);
        moreCard.setOnClickListener(v -> syncOnlineCatalogWithUi());
        listSec.addView(moreCard);
        listSec.addView(space(10));

        tvCatalogModeHint = new TextView(this);
        tvCatalogModeHint.setTextColor(0xFF64748B);
        tvCatalogModeHint.setTextSize(10.5f);
        tvCatalogModeHint.setTypeface(Typeface.DEFAULT_BOLD);
        tvCatalogModeHint.setLetterSpacing(0.05f);
        tvCatalogModeHint.setPadding(dp(3), 0, dp(3), dp(6));
        listSec.addView(tvCatalogModeHint);

        gamesContainer = new LinearLayout(this);
        gamesContainer.setOrientation(LinearLayout.VERTICAL);
        renderGameCatalogCards();
        renderHomeLastUsedGame();
        listSec.addView(gamesContainer);

        gameListSection = listSec;
        root.addView(gameListSection);

        // Tab 2: SETTINGS (Language Switch + Hide on Minimize + Telegram Admin + Info)
        LinearLayout sSec = new LinearLayout(this);
        sSec.setOrientation(LinearLayout.VERTICAL);
        sSec.setVisibility(View.GONE);

        TextView lblSetHdr = new TextView(this);
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,109,-58,-27,-126,-5,-126,38,39,95,120,98,-4,-99,-27,-103,62,53,54,83,-84}, 21), com.pp.gossiphub.Guard.d(new byte[]{-56,-8,-105,-58,86,97,23,54,-56,-18,-8,-115}, 137)));
        lblSetHdr.setTextColor(0xFF64748B);
        lblSetHdr.setTextSize(10.5f);
        lblSetHdr.setTypeface(Typeface.DEFAULT_BOLD);
        lblSetHdr.setLetterSpacing(0.08f);
        lblSetHdr.setPadding(dp(2), 0, dp(2), dp(8));
        sSec.addView(lblSetHdr);

        // Language Card (Bangla / English)
        LinearLayout langCard = new LinearLayout(this);
        langCard.setOrientation(LinearLayout.VERTICAL);
        langCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        langCard.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
        LinearLayout langTop = new LinearLayout(this);
        langTop.setOrientation(LinearLayout.HORIZONTAL);
        langTop.setGravity(Gravity.CENTER_VERTICAL);

        TextView langHdr = new TextView(this);
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,54,90,127,70,-9,-112,-30,-108,53,12,-15,-33,47,98,44,2,-20,-33,-88,-113,98}, 93), com.pp.gossiphub.Guard.d(new byte[]{97,45,5,-19,-36,-87,-128,99,5,107,67,98,7,109,63,88,-93,-36,-3,-51,121,30,105}, 45))));
        langHdr.setTextColor(0xFF0F172A);
        langHdr.setTextSize(13f);
        langHdr.setTypeface(Typeface.DEFAULT_BOLD);
        langHdr.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        btnLangToggle = new Button(this);
        btnLangToggle.setTextSize(11f);
        btnLangToggle.setAllCaps(false);
        btnLangToggle.setTypeface(Typeface.DEFAULT_BOLD);
        btnLangToggle.setPadding(dp(12), dp(5), dp(12), dp(5));
        btnLangToggle.setMinHeight(0);
        btnLangToggle.setMinimumHeight(dp(28));
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-60,103,0,123,4,-91,-96,-95,-58,-51,126,27,98,-37,-8,-65,-54,87,-45,-37,-77,-97,123,66,56}, 42) : com.pp.gossiphub.Guard.d(new byte[]{-125,-117,99,79,43,18,-24,-65,92,91,110,59,-38,-1,-44,119,16,107,20,-75,-80,-79,-42,61,78,107,82}, 198));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{91,51}, 62) : com.pp.gossiphub.Guard.d(new byte[]{47,2}, 77);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-19,-37,-70,-74,100,70,40,2}, 140), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-3,-39}, 152).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{33,-26,-39,-69,-115,101,73,47,74,-3,-57,-25,-93,107,67,47,11,-14,-56}, 114) : com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-52,-97,56,3,60,93,-104,-39,-2,-59,118,19,106,-45,-14,-105,-3,-113,40,19,44,77,-67,-55,-18,-39,-90,69,98,121,-30,-121,-2,-65,-40,47,92,124,123,57,-40,-15,-49,117,19,76,18,-74,-73,-81,-56,22,76,108,109}, 34)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,27,54,83,-86,-45,-12,-13,112,9,124,13,-86,-107,106,-119,46,52,-26,5,-94,-92,-94,-57,2,127,24,109,28,-68,-67,-71,-34,11,86,115,75,51,-46,-9,-33,111,9,74,12,-83,-65,-87,-49,12,70,99,76,-29,-123,-54,64,-97,56,5,60,93,-76,-39,-1,-24,-74,85,114,89,-14,-105,-32,-113,40,18,44,77,-90,-55,-18,-41,102,2,73,3,-92,-123,-96,-7,-42,-67,92,125,111,-7,-98,-25,-106,51,16,51,85,-106,16,-81,-56,39,76,109,84,-23,-114,-9,-122,35,8,35,69,-122,-64,-103,-10,-99,57,31}, 121), com.pp.gossiphub.Guard.d(new byte[]{-16,-75,-120,116,124,86,125,30,-2,-50,-82,-99,114,88,117,49,-3,-43,-67,-103,124,70,109,74,-85,-24,-88,-122,96,74,36,68,-30,-52,-72,-108,-106,115,88,114}, 163)));
        langHint.setTextColor(0xFF64748B);
        langHint.setTextSize(11f);
        langHint.setPadding(0, dp(5), 0, 0);
        langCard.addView(langHint);
        sSec.addView(langCard);
        sSec.addView(space(10));

        LinearLayout settingsCard = new LinearLayout(this);
        settingsCard.setOrientation(LinearLayout.VERTICAL);
        settingsCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        settingsCard.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));

        LinearLayout setTopRow = new LinearLayout(this);
        setTopRow.setOrientation(LinearLayout.HORIZONTAL);
        setTopRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView setHdr = new TextView(this);
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{63,-8,-34,-90,-125,100,86,46,74,105,14,82,6,-93,-108,-93,-60,51,64,24,89,-35,-4,-99,-24,-103,63,60,54,83,-125,-45,-11,-6,-80,79,104,84,-20,-115,-12,-119,46,32,38,67,-91,3,-94,-57,21,127,24,109,28,-68,-69,-71,-34,63}, 114), com.pp.gossiphub.Guard.d(new byte[]{10,8,-28,-6,-98,-101,-112,116,91,45,17,-7,-47,-11,-72,124,85,62,80,-32,-64,-19,-95,98,68,32,5,-18,-36,-96}, 66))));
        setHdr.setTextColor(0xFF0F172A);
        setHdr.setTextSize(13f);
        setHdr.setTypeface(Typeface.DEFAULT_BOLD);
        setHdr.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        btnStealthToggle = new Button(this);
        btnStealthToggle.setTextSize(11f);
        btnStealthToggle.setAllCaps(false);
        btnStealthToggle.setTypeface(Typeface.DEFAULT_BOLD);
        btnStealthToggle.setPadding(dp(12), dp(5), dp(12), dp(5));
        btnStealthToggle.setMinHeight(0);
        btnStealthToggle.setMinimumHeight(dp(28));
        btnStealthToggle.setOnClickListener(v -> {
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-54,-84,-110,119,89,32,27,-51,-39,-71,-117,107,114,46,30,-24,-53,-92,-126}, 185), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-66,-104,110,75,37,28,-17,-7,-83,-115,103,71,30,2,10,-4,-33,-80,-98}, 205), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-71,-103,59,117,23,89,-73,-5,-68,-102,122,95,56,10,-22,-114,45,74,-98,-54,-17,-40,103,1,66,-60,-29,-124,-13,-128,-40,21,93,122,108,-6,-98,-45,-105,48,5,-12,19,-76,-83,-80,-55,48,77,107,116,-22,-113,-33,-121,32,27,36,68,-99,1,-96,-8,-44,-80,92,124,81,57,-40,-15,-38,117,18,109,18,-73,-128,111,-114,43,51,43,77,-124,-56,-31,-55,101,2,125,2,-89,-118,31,-66,-37,9,91,124,73,-8,-111,-28,-107,51,52,-14,17,-74,-124,-82,-53,51,75,108,89,-24,-128,-63,69,100,5,68,1,-90,-89,-34,-5,-48,123,29,94}, 159), com.pp.gossiphub.Guard.d(new byte[]{3,3,-19,-51,-25,-87,75,5,99,54,-32,-48,-97,-74,-108,120,95,63,23,-72,-43,-93,-105,118,95,55,81,-15,-35,-85,-116,44,31,103,92,-16,-121,-78,-118,36,81,39,18,-12,-16,-52,-72}, 75)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{14,12,-32,-58,-30,-82,70,89,30,-65,-4,57,-102,-108,-111,121,95,56,29,-23,-41,-15,16,-87,-69,-83,-54,59,74,111,90,-25,-127,-62,68,99,4,106,0,88,-109,-35,-6,-55,122,30,83,23,-80,-86,-76,-43,45,81,118,109,46,-51,-22,-39,106,14,67,7,-96,-78,-92,-60,9,-127,32,121,88,-3,-101,-36,-102,63,46,55,80,-85,-44,-11,-34,113,23,72}, 70), com.pp.gossiphub.Guard.d(new byte[]{95,95,49,17,-77,-3,-105,-74,47,-52,-51,-50,-85,-20,-91,-121,102,82,44,10,-28,-126,-93,-107,-99,124,81,57,91,-23,-51,-71,-114,101,21,34,26,-31,-40,-78,-125,107}, 23))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{103,9,70,101,2,102,2,-89,-98,-33,-8,-24,124,29,104,25,-65,-80,118,-107,50,25,50,86,-99,-49,-24,-62,108,13,116,9,-82,-113,-90,-62,3,67,100,83,-32,-72,-71,125,49,-14,-44,-80,-107,126,76,48,84,115,20,75,16,-87,-112,-83,-54,33,74,111,90,-25,-127,-62,68,99,4,115,0,88,-107,-35,-6,-20,122,30,83,-41,-10,-109,-20,-109,53,60,48,73,-101,-51,-21,-26,106,15,120,7,-96,-102,-92,-59,42,-127,32,121,91,-3,-101,-36,-102,63,45,55,81,-110,20,-77,-44,35,80,104,111,-19,-118,-34,-118,47,23,39,65,-102,-60,-28,-27,-95,64,25,113,29,-70,-123,-70,-33,52,87,113,114,52,-47,-46,-27,-80,79,104,95,-20,-116,-63,-119,46,48,38,66,-113,-61,-28,-47,-96,127,24,65,28,-67,-124,-71,-33,8,86,115,99,-13,-108,-17,-112,40,49,-19,12,-83,-128,-87,-50,55,70,99,78,-29,-124,-15,64,-97,57,23,-15,27,-67,-110,120,-105,48,25,52,85,-84,-47,-10,-33,-82,77,106,116,-22,-114,-59,-121,32,10,36,69,-68,-63,-26,-11,94,125,26,78,26,-65,-120,-73,-48,39,84,116,117,49,-48,-23,-60,109,11,70,10,-81,-121,-89,-64,59,68,101,74,-31,-121,-72,-66,-37,46,-101,58,95,-98,-41,-16,-39,116,21,108,17,-74,-97,110,-115,42,61,42,78,-119,-57,-32,-41,100,4,69,-63,-32,-71,-111,-67,-38,37,90,127,84,-9,-111,-46,85}, 40),
                com.pp.gossiphub.Guard.d(new byte[]{-110,-116,102,76,97,47,49,-78,-99,-111,-110,116,80,53,30,-20,-48,-12,-112,125,92,32,3,-21,-39,-87,-121,115,9,32,14,-30,-64,-73,-61,118,73,37,127,28,-24,-34,-71,-106,124,24,62,21,-6,-38,-13,16,-111,-92,111,31,-8,-59,-88,-127,101,81,103,18,-28,-44,-29,-106,105,65,75,126,14,-20,-44,-82,-39,44,26,99,85,-32,-38,-65,-108,99,15,58,2,-84,-39,-81,-122,120,66,40,69,-16,-53,-89,-63,112,126,80,56,16,-70}, 197)
        ));
        setHint.setTextColor(0xFF64748B);
        setHint.setTextSize(11f);
        setHint.setPadding(0, dp(6), 0, 0);
        settingsCard.addView(setHint);
        sSec.addView(settingsCard);
        sSec.addView(space(10));

        LinearLayout setToolsCard = new LinearLayout(this);
        setToolsCard.setOrientation(LinearLayout.VERTICAL);
        setToolsCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        setToolsCard.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));

        TextView stHdr = new TextView(this);
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,111,-17,-119,-52,-116,45,24,41,78,-65,6,-91,-62,16,-126,33,70,71,-2,-101,-30,-101,60,19,56,80,-99,-43,-14,-61,114,22,93,15,-88,-78}, 178), com.pp.gossiphub.Guard.d(new byte[]{-6,-126,-93,71,121,105,78,-89,-11,-112,-76,83,109,19,52}, 174)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-106,-46,-10,-3,111,8,98,12,-83,-108,-87,-50,38,70,99,74,-29,-124,-2,-128,-39,54,-99,60,93,-113,-39,-2,-33,118,18,89,19,-76,-82,-80,-55,48,77,106,126,-22,-114,-59,-121,32,58,-28,-53,86,68,44,58,25,-17,-35,-74,-45}, 213), com.pp.gossiphub.Guard.d(new byte[]{90,87,57,2,-12,-41,-89,-46,80,84,34,7,-29,-116,-29,-66,108,68,34,1,-9,-59,-82,-53}, 25))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,27,40,65,-72,-59,-30,-28,98,7,120,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,35,-17,14,-85,-69,-85,-51,14,72,97,72,37,-60,-27,-50,97,6,0,62,91,-92,-37,-3,-12,120,17,114,21,-78,-115,-78,-41,32,79,104,82,-20,-115,-18,73,104,1,96,5,-93,-92,-94,-57,22,127,25,92,28,-67,-110}, 107), com.pp.gossiphub.Guard.d(new byte[]{22,8,-14,-40,-11,-72,122,81,52,30,-4,-53,-19,-88,110,94,40,1,-21,-43,-27,-62,35,101,32,13,26,-19}, 89))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,117,-17,-120,-27,-116,45,24,41,78,-71,-58,-29,-29,99,4,105,-64,31,-72,-88,-68,-36,23,89,126,88,-10,-109,-22,-109,52,46,48,73,-80,-51,-22,-39,106,15,95,-57,-26,-125,-41,67,98,7,70,63,88,-73,-36,-3,-37,121,31,80,22,-77,-85,115,-110,55,8,47,72,-78,-52,-19,-13,105,15,74,6,-93,-79}, 178), com.pp.gossiphub.Guard.d(new byte[]{-37,-34,-88,-122,36,108,44,13,-23,-15,-37,-3,-65,122,78,56,20,-8,-47,-11,-46,51,103,33,20,-18,-38,-88,-97}, 136))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,122,16,-88,-93,-83,-54,57,74,110,99,-25,-128,-38,-124,37,29,33,70,125,62,-35,-6,-47,122,30,85,23,-80,-102,-76,-43,44,81,118,71,-18,-118,-53,-117,44,27,-24,7,-96,-119,-92,-59,42,65,103,82,30,-69,-101,123,-102,63,45,55,80,-91,-44,-12,-13,113,22,103}, 147), com.pp.gossiphub.Guard.d(new byte[]{101,41,11,-16,-57,-31,-95,-100,106,84,42,30,-70,-1,-76,-104,119,65,61,29,-11,-111,-128,-114,96,72,32}, 38))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-14,-104,48,59,53,82,-95,-46,-10,-5,111,8,82,12,-83,-107,-87,-50,5,-122,37,66,-87,-62,-26,-19,-97,56,18,60,93,-92,-39,-2,-33,118,18,83,19,-76,-125,112,-113,40,1,44,77,-94,-55,-17,-22,102,3,99,-61,-30,-121,-7,-65,-39,2,92,124,125,-7,-98,-52,-106,50,51}, 27), com.pp.gossiphub.Guard.d(new byte[]{31,20,-8,-41,-95,-99,125,85,113,0,-18,-64,-88,-128,43,73,37,7,-12,-61,-95}, 89)));
        });

        setToolsCard.addView(btnSetTg);
        setToolsCard.addView(space(6));
        setToolsCard.addView(btnSetLic);
        setToolsCard.addView(space(6));
        setToolsCard.addView(btnSetSync);
        setToolsCard.addView(space(6));
        setToolsCard.addView(btnSetCloseOv);
        sSec.addView(setToolsCard);
        sSec.addView(space(10));

        LinearLayout setGuidesCard = new LinearLayout(this);
        setGuidesCard.setOrientation(LinearLayout.VERTICAL);
        setGuidesCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        setGuidesCard.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));

        TextView sgHdr = new TextView(this);
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,116,11,-83,-82,-88,-63,25,69,98,101,-30,-121,-22,127,-98,59,43,59,92,-89,-40,-15,-15,117,18,114,-46,-15,-106,-36,78,109,10,94,10,-81,-122,-89,-64,58,68,101,107,-31,-122,-105,-66,-37,35,91,124,102,-8,-111,-23}, 142), com.pp.gossiphub.Guard.d(new byte[]{25,44,-36,-14,-106,-59,67,118,11,37,-59,-52,-98,-5,-36,88,117,20,53,-62,-8,-100,-96,74}, 74)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{22,15,22,-14,-46,-66,-67,120,95,54,86,117,18,107,18,-74,-73,-81,-56,18,76,109,108,-23,-114,-19,70,101,2,84,2,-89,-98,-33,-8,-6,124,29,123}, 64), com.pp.gossiphub.Guard.d(new byte[]{-38,-5,-94,-122,102,66,1,4,-29,-62,-30,-78,101,107,75,45,92,-36,-49,-80,-100,114}, 140))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{119,74,41,12,-24,-128,-10,-41,99,24,56,17,-68,-62,-95,-124,122,76,40,3,-19,-55,-26,-39,54}, 31)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,72,-28,-123,-4,-127,38,47,94,122,113,-5,-100,-61,-104,48,55,53,83,-116,-46,-9,-50,111,8,127,-52,-21,-116,-24,-120,33,25,37,66,-82,-62,-25,-34,-97,56,58,60,93,-94,25,112,33,-58,-35,-69,-99,119,118,49,8,-17,-124}, 167), com.pp.gossiphub.Guard.d(new byte[]{102,38,28,-7,-39,-86,-122,41,108,34,16,-20,-57,-90,-62,41,118,111,54,18,-14,-34,-99,-104,127,86,127}, 48))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{4,-1,-34,-71,-101,61,9,106,16,-83,-49,-92,-49,-100,49,9,104,76,-93,-116,-21,-59,37,4,109,92,-96,-123}, 108)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-9,113,22,100,14,-85,-109,-85,-52,49,72,97,89,-27,-125,-36,-126,39,30,95,120,79,60,-37,-4,-20,120,17,120,21,-78,-116,-78,-41,25,79,104,69,-20,-115,-11,-119,46,56,38,67,-69,3,106,53,-27,-13,-37,-70,-114,122,87,112}, 52), com.pp.gossiphub.Guard.d(new byte[]{108,42,13,-19,-126,-126,-113,-110,115,72,50,18,-18,-64,-8,-33,66,80,56,22,-11,-61,-79,-126,39}, 38))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-43,-88,-113,106,74,98,88,-71,-63,-6,-98,119,30,55,0,-31,-54,-96,-114,122,69,41,30,-10,-54,-83,-115,118,73,33,60,21}, 189)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,29,87,112,94,-12,-107,-19,-111,54,23,46,75,-77,-53,-19,-10,104,1,120,5,-94,-111,98,-127,38,10,94,123,82,-5,-100,-26,-104,49,63,53,82,-69,-46,-9,-49,111,8,82,12,-83,-107,105,-120,33,49,37,67,-114,-62,-25,-48,-97,57,60,60,93,-80}, 90), com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-123,101,10,6,14,-31,-49,-90,-115,98,78,97,35,16,-13,-48,-87,-107,115,77,33}, 174))));

        setGuidesCard.addView(btnVpSetup);
        setGuidesCard.addView(space(6));
        setGuidesCard.addView(btnVpDevice);
        setGuidesCard.addView(space(6));
        setGuidesCard.addView(btnCommunity);
        sSec.addView(setGuidesCard);
        sSec.addView(space(10));

        LinearLayout infoFoot = new LinearLayout(this);
        infoFoot.setOrientation(LinearLayout.VERTICAL);
        infoFoot.setPadding(dp(14), dp(12), dp(14), dp(12));
        infoFoot.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
        TextView tvVerInfo = new TextView(this);
        String accMail = getAccountEmail();
        tvVerInfo.setText(Guard.isAdminBuild()
                ? (com.pp.gossiphub.Guard.d(new byte[]{94,90,48,21,-11,-102,-108,-105,115,83,111,84,-58,-36,-67,-103,98,71,57,9,-17,-118,-120,-117,100,67,54,23,-93,-118,-128,-116,-109,62,122,61,22,-1,-54,-8,-94,120,89,59,16,-7,-44,-76,-49,-20,-83,-18,75,-60,-58,-24,-85,105,66,45,13,-85,-85,-127,-81,-114,39,28,11,42,-71,-12,-97,-90,53,117,55,31,-8,-34,-17,-104}, 31) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{77,-84,73,74,75,40,7,4,16,-19,-49,-90,-63}, 109) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{89,54,-12,-58,-90,-115,104,12,2,46,-77,-120}, 83) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-35,-105,49,56,52,85,-67,-47,-10,-47,110,11,89,11,-84,-105,-88,-63,15,69,98,75,-30,-122,-51,-65,-40,2,-122,-5}, 26), com.pp.gossiphub.Guard.d(new byte[]{42,-23,-54,-89,-110,104,81,126,67}, 107)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,95,-3,-102,-28,-102,63,21,55,80,-85,-44,-11,-11,113,22,119,-50,-19,-118,-7,-118,47,61,-3,-58,-27,-126,-5,-126,39,53,95,121,112,-4,-99,-22,-103,62,8,54,82,-117,19,122,-111,55,8,-18,13,-86,-118,-86,-49,55,71,96,72,-28,-123,-4,-127,38,24,94,123,68,50,48}, 192), com.pp.gossiphub.Guard.d(new byte[]{-100,-110,96,92,55,22,-78,-3,-65,-116,101,23,108,42,-23,-35,-95,-111,99,5,108,82,-94,-27,-91,-87,-105,126,89,123,53,-9,-44,-82,-33,31}, 216)) +
                com.pp.gossiphub.Guard.d(new byte[]{3,17,-16,-91,-98,-115,-84,59,118,17,40,-73,-64}, 66) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-94,-127,34,95,92,61,28,25,15,-16,-44,-77,-42}, 130) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-84,-127,-127,117,75,34,5,95,-41,-7,-26,-37}, 166) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,122,-2,-102,-47,-101,60,22,56,81,-88,-43,-14,-26,114,23,110,15,-88,-92,-84,-51,34,73,111,106,-26,-125,-37,67,98,7,114,63,88,-118,-36,-3,-4,121,30,94,22,-77,-85,115,-110,55,37,47,72,-67,-52,-20,-21,105,14,111}, 193), com.pp.gossiphub.Guard.d(new byte[]{9,11,-28,-51,-76,-108,-33,95,94,63,20,-17,-41,-84}, 69))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-54,119,16,66,20,-75,-76,-79,-42,6,78,107,115,43,-54,-17,-48,103,0,107,4,-92,-81,-95,-58,-43,126,27,116,27,-67,-76,-72,-47,62,-107,52,85,-85,-47,-9,-16,110,10,75,11,-84,-78,-88,-64,1}, 58), com.pp.gossiphub.Guard.d(new byte[]{-18,-75,-100,116,92,60,87,-7,-64,-96,-45,113,93,53,14,-32,-63,-75,-59}, 189))));
            infoFoot.addView(btnAccLogout);
        }
        sSec.addView(infoFoot);

        settingsSection = sSec;
        root.addView(settingsSection);

        // Section B: Selected Game Panel (Shown when user taps Gossip Harbor)
        LinearLayout detSec = new LinearLayout(this);
        detSec.setOrientation(LinearLayout.VERTICAL);
        detSec.setVisibility(View.GONE);

        // Game Panel Hero Card
        LinearLayout detCard = new LinearLayout(this);
        detCard.setOrientation(LinearLayout.VERTICAL);
        detCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        detCard.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFE2E8F0, 1));
        detCard.setElevation(dp(3));

        LinearLayout detTop = new LinearLayout(this);
        detTop.setOrientation(LinearLayout.HORIZONTAL);
        detTop.setGravity(Gravity.CENTER_VERTICAL);

        ivDetIcon = new ImageView(this);
        applyGameLogo(ivDetIcon, findGameById(selectedGameId));
        ivDetIcon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams idLp = new LinearLayout.LayoutParams(dp(58), dp(58));
        idLp.setMarginEnd(dp(14));
        ivDetIcon.setLayoutParams(idLp);
        clipRounded(ivDetIcon, 14);

        LinearLayout detTxt = new LinearLayout(this);
        detTxt.setOrientation(LinearLayout.VERTICAL);
        detTxt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        tvDetName = new TextView(this);
        tvDetName.setText(selectedGameTitle);
        tvDetName.setTextColor(0xFF0F172A);
        tvDetName.setTextSize(19);
        tvDetName.setTypeface(Typeface.DEFAULT_BOLD);

        tvDetSub = new TextView(this);
        tvDetSub.setText(selectedGameSub);
        tvDetSub.setTextColor(0xFF64748B);
        tvDetSub.setTextSize(11.5f);
        tvDetSub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        LinearLayout detBadgesRow = new LinearLayout(this);
        detBadgesRow.setOrientation(LinearLayout.HORIZONTAL);
        detBadgesRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams dgLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dgLp.topMargin = dp(4);
        detBadgesRow.setLayoutParams(dgLp);

        tvDetailGamePill = new TextView(this);
        tvDetailGamePill.setVisibility(View.GONE);

        tvDetModePill = new TextView(this);
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-32,-127,-71}, 144));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{81,115,24,49,-36,-4}, 29));
        tvDetLicPill.setTextColor(0xFFDC2626);
        tvDetLicPill.setTextSize(10);
        tvDetLicPill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetLicPill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetLicPill.setBackground(roundBox(0xFFFEF2F2, 6, 0xFFFECACA, 1));

        detBadgesRow.addView(tvDetModePill);
        detBadgesRow.addView(spaceW(6));
        detBadgesRow.addView(tvDetLicPill);

        detTxt.addView(tvDetName);
        detTxt.addView(tvDetSub);
        detTxt.addView(detBadgesRow);
        detTop.addView(ivDetIcon);
        detTop.addView(detTxt);
        detCard.addView(detTop);
        detCard.addView(space(12));

        // Feature List (Clean vertical line-by-line list, NOT horizontal boxes)
        TextView tvFeatHdr = new TextView(this);
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-91,-51,-22,-44,106,15,82,7,-96,-101,-92,-59,50,65,102,103,30,-69,-110,-69,-35,27,88,113,79}, 208), com.pp.gossiphub.Guard.d(new byte[]{50,-12,-38,-76,-126,114,80,48,83,-44,-44,-79,-101,123,95,41,24}, 123))));
        tvFeatHdr.setTextColor(0xFF0F172A);
        tvFeatHdr.setTextSize(12f);
        tvFeatHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detCard.addView(tvFeatHdr);
        detCard.addView(space(6));

        detailFeaturesList = new LinearLayout(this);
        detailFeaturesList.setOrientation(LinearLayout.VERTICAL);
        detCard.addView(detailFeaturesList);
        detSec.addView(detCard);
        detSec.addView(space(14));

        detailRunWrap = new LinearLayout(this);
        detailRunWrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout detBoxRow = new LinearLayout(this);
        detBoxRow.setOrientation(LinearLayout.HORIZONTAL);

        detailMenuBox = makeActionBoxTile(
                0xFFECFDF5, 0xFF6EE7B7,
                0xFF059669, VectorIcons.ICON_POWER, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{35,-5,-49,-65,-104,43,103,44,6,-14}, 112), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,21,61,91,-106,-38,-1,-54,119,17,94,20,-75,-83,-79,-42,48,78,107,110,43,-54,-17,-58,103,1,66,4,-91,-118,-95,-57,-2}, 128), com.pp.gossiphub.Guard.d(new byte[]{-18,-85,-119,100,80,99,47,-28,-50,-54}, 168)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,85,-3,-101,-42,-102,63,10,55,81,-98,-44,-11,-19,113,22,112,14,-85,-82,107,-118,47,6,39,65,-126,-60,-27,-54,97,7,62,-2,29,-70,-105,-70,-33,48,87,113,120,-12,-107,-11,81,112,9,119,13,-85,-76,-86,-50,15,71,96,126,-28,-124,-59}, 192), com.pp.gossiphub.Guard.d(new byte[]{106,39,5,-24,-36,-82,-120,98,4,14,7,-17,-43,-97,-111,-69,90}, 44))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-113,-104,120,68,106,38,-58}, 206), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-7,-68,-111,126,26,114,88,-38,-45,-69,-127}, 190), 0xFF4F46E5,
                v -> startPanel(true));

        detBoxRow.addView(detailMenuBox);
        detBoxRow.addView(spaceW(10));
        detBoxRow.addView(detailAutoBox);
        refreshMenuToggleTiles();

        detailRunWrap.addView(detBoxRow);
        detailRunWrap.addView(space(14));
        detSec.addView(detailRunWrap);

        // Locked Preview Pricing + Purchase Box (Shown ONLY when game is not unlocked)
        detailLockedWrap = new LinearLayout(this);
        detailLockedWrap.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.setPadding(dp(14), dp(13), dp(14), dp(13));
        detailLockedWrap.setBackground(cardBg(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        LinearLayout.LayoutParams dlLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlLp.bottomMargin = dp(14);
        detailLockedWrap.setLayoutParams(dlLp);

        TextView tvLockHdr = new TextView(this);
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,68,-19,-117,-58,-118,47,24,39,64,-70,-60,-27,-49,97,6,0,62,91,-107,27,-70,-33,54,87,113,126,-12,-107,-13,81,114,47,90,-51,-20,-115,-59,-119,46,32,-26,5,-94,-76,-94,-58,7,127,24,115,28,-67,-91,-71,-34,40,-106,53,82,-122,-46,-10,-9,111,8,101,12,-83,-108,102,-120,33,32,37,66,-85,-62,-25,-46,-97,56,40,-4,27,-68,-84,-72,-47,38,85,114,77,50,-47,-10,-57,110,10,75,11,-84,-82}, 176), com.pp.gossiphub.Guard.d(new byte[]{-55,-54,-78,-128,124,81,36,82,-36,-33,-85,-117,45,-50,-53,-2,-87,-17,-90,-117,96,4,13,13,-11,-128,-17,-85,-113,127,83,59,10,-3,-45}, 153))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-117,44,47,40,65,-84,-59,-30,-53,98,7,127,-1,30,-69,-108,-69,-36,38,88,113,108,-11,-109,-44,82,113,22,119,14,-85,-128,107,-118,47,3,39,64,-70,-60,-27,-8,97,6,1,62,91,-84,27,-70,-33,11,-105,54,83,-125,-45,-12,-49,112,9,73,13,-86,-118,106,-119,46,1,38,66,-125,-61,-28,-9,96,57,26,61,91,-100,26,-71,-34,61,86,115,74,-13,-108,-31,-112,41,2,45,75,-116,-54,-17,-64,103,3,97,-60,-29,-124,-42,-128,-40,25,93,122,85,-6,-97,-57,-105,48,10,-12,19,-76,-127,-80,-55,48,77,106,67,42,-55,-18,-14,102,3,116,3,-92,-123,-96,-8,-7,-67,92,125,67,-7,-98,-27,-106,50,51,-13,18,-73,-126,-81,-56,51,76,109,109,-23,-114,-1,-122,34,35,35,68,-87,-64,-104,-45,-99,58,3,-6,25,-66,-94,-74,-45,43,83,116,89,-16,-120,-55,77,108,13,95,9,-81,-89,102,-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-14,-7,115,20,78,16,-87,-111,-83,-54,38,74,110,111,-25,-128,-38,68,99,4,84,0,89,-82,-35,-5,-6,122,31,112,-51}, 107),
                com.pp.gossiphub.Guard.d(new byte[]{31,27,-25,-61,-73,-110,100,15,47,1,-32,-117,-84,-116,105,83,51,23,-31,-48,-30,-57,32,120,75,52,24,-2,-102,-69,-99,123,89,34,90,-77,-16,-92,-119,47,79,109,28,-25,-53,-89,-56,104,84,101,5,-32,-42,-88,-106,-98,106,88,124,2,-11,-52,-86,-41,122,92,55,22,-4,-62,-75,-49,101,72,53,75,-2,-58,-24,-110,104,73,43,0,-23,-127,-116,-66,-117,115,95,51,90,-65,-104,-123,-125,123,20,49,7,-27,-60,-96,-128,126,22}, 86)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-19,97,6,41,62,91,-76,-37,-4,-58,-72,87,112,96,-12,-107,-19,-111,54,7,46,74,-115,-53,-20,-63,-88,-113,-92,-82,101,80,42,65,-81,-65,-16,-68,-101,122,94,121,87,-73,-28,-70,-105,120,87,37,89}, 36), com.pp.gossiphub.Guard.d(new byte[]{-107,-125,108,20,29,29,-26,-112,45,110,-81,12,2,4,-6,-36,-90,-120,113,4,2,23,-11,-49,-97,-107,-104,101}, 215))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,57,59,93,-108,-40,-15,-39,117,18,109,18,-73,-111,-81,-56,35,76,109,85,-23,-114,-17,70,101,2,86,2,-89,-120,-33,-7,-16,124,29,69,25,-66,-119,-74,-45,1,83,117,124,-16,-119,-47,77,-92,-21,-120,-123,105,68,45,8,-21,-51,-89,-104,53,43,23}, 126), com.pp.gossiphub.Guard.d(new byte[]{-122,-117,109,86,32,3,11,-66,-4,-72,-106,115,87,120,95,-42,-9,-72,-110,113,90,61,0,-32,-56,-75,-34,62,0}, 197))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,63,78,107,83,-21,-116,-24,-120,33,25,37,66,-83,2,-95,-58,-22,126,26,87,27,-68,-104,120,88,-74,85,114,65,-14,-105,-18,-113,40,42,44,77,-78,-55,-17,-32,102,3,108,3,-91,-84,-96,-7,-58,-67,92,125,92,-7,-98,-24,-106,51,28}, 81), com.pp.gossiphub.Guard.d(new byte[]{98,42,10,-24,-55,-90,-54,69,65,36,3,-21,-41,-90,-62,74,69,70}, 48))));
        btnDetActivateKey.setTextColor(0xFF4F46E5);
        btnDetActivateKey.setTextSize(12.5f);
        btnDetActivateKey.setAllCaps(false);
        btnDetActivateKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetActivateKey.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnDetActivateKey.setBackground(cardBg(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));
        btnDetActivateKey.setOnClickListener(v -> showLicenseDialog(selectedGameId, null, false, false));

        detailLockedWrap.addView(btnDetAutoBuy);
        detailLockedWrap.addView(space(7));
        detailLockedWrap.addView(btnDetActivateKey);
        detailLockedWrap.addView(space(7));
        detailLockedWrap.addView(btnDetBuyTg);
        detailLockedWrap.setVisibility(View.GONE);
        detSec.addView(detailLockedWrap);

        // Ban Fix / Fresh Device Identity Tool (Shown ONLY for Gossip Harbor)
        detailBanFixWrap = new LinearLayout(this);
        detailBanFixWrap.setOrientation(LinearLayout.VERTICAL);
        detailBanFixWrap.setPadding(dp(14), dp(12), dp(14), dp(12));
        detailBanFixWrap.setBackground(cardBg(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        LinearLayout.LayoutParams bfLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bfLp.bottomMargin = dp(14);
        detailBanFixWrap.setLayoutParams(bfLp);

        TextView tvBfTitle = new TextView(this);
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-36,-42,-72,-99,111,83,55,31,-73,-31,-76,-122,125,91,63,23,-88,-114,-30,-52,-21,-116,-27,-120,32,43,37,66,-84,-62,-25,-34,-97,56,21,-4,27,-68,-110,-72,-47,41,85,114,102,-14,-106,-35,-113,40,21,-20,11,-84,-74,-88,-64,7,69,98,81,34,9,18,48,17,-23,-107}, 128), com.pp.gossiphub.Guard.d(new byte[]{109,35,17,-88,-128,-123,-115,97,66,54,8,-18,-8,-98,-118,-99,105,84,48,22,-16,-111,-11,-37,51,115,50,19,-32,-37,-93,-104,43,104,40,6,-89,-114,-105,-117,108,86,104}, 43))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{41,78,-90,-58,-30,-29,99,4,94,0,89,-96,29,-68,-35,15,89,127,122,-10,-109,-26,-109,52,14,48,72,-111,-51,-22,-43,106,15,120,-56,-26,-125,-62,-125,36,9,32,121,121,-3,-102,-13,-102,63,0,55,81,-104,-44,-11,-19,113,22,125,-50,-19,-118,-34,-118,47,24,39,65,-126,-60,-27,-15,-95,64,25,114,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-6,81,112,9,104,13,-85,-84,-86,-49,30,71,96,91,-28,-123,-16,-127,39,24,-98,-115,-112,122,67,121,63,-10,-37,-80,-121,51,-46,-9,-56,111,8,115,12,-83,-83,-87,-50,47,-117,37,66,-123,-62,-25,-23,-97,56,34,-4,27,-68,-86,120,-105,48,20,52,85,-83,-47,-10,-62,110,11,114,11,-84,-82,-88,-63,62,-118,36,69,-121,-63,-25,-46,-98,59,19,59,92,-89,-40,-15,-41,-75,84,117,116,-15,-106,-56,-114,43,13,43,76,-74,8,-89,-64,53,68,101,93,-31,-122,-121,-66,-38,27,91,124,102,56,-41,-16,-32,116,21,98,17,-73,-82,-82,-53,36,-111}, 201),
                com.pp.gossiphub.Guard.d(new byte[]{-119,-71,-34,127,93,53,90,-23,-35,-91,-123,124,71,39,1,-79,-47,-87,-102,104,94,107,41,-27,-51,-90,-108,37,96,34,22,-32,-113,-19,-69,-108,114,72,46,24,-12,-37,-6,-43,102,86,33,20,-28,-113,-98,-127,109,82,106,46,-23,-54,-93,-106,36,66,55,21,-17,-78,-46,-78,-101,114,84,121,83,-73,-9,-79,-44,90,118,113,91,-81,-22,-88,-102,98,73,44,72,-50,-30,-27,-116,102,80,36,90}, 192)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,12,38,67,-69,-61,-28,-12,96,56,51,61,90,-93,26,-71,-34,59,86,114,121,-13,-108,-2,-112,41,16,45,74,-93,10,102,72,103,0,109,4,-91,-122,-95,-57,-2,126,27,116,-37,-6,-97,-7,-105,48,10,52,85,-65,-47,-10,-47,110,11,75,11,-84,-111,104,-121,32,35,36,69,-123,-63,-26,-2,-98,59,3}, 105), com.pp.gossiphub.Guard.d(new byte[]{46,-18,-34,-27,-90,98,76,97,79,95,-40,-49,-71,-120,114,25,28,18,-32,-36,-73,-106,50,120,20}, 104))),
                0xFFDC2626, 0xFFB91C1C, v -> showDeviceResetDialog());
        detailBanFixWrap.addView(btnBanFixTool);
        detailBanFixWrap.setVisibility(View.GONE);
        detSec.addView(detailBanFixWrap);

        // Save Backup & Restore Tool (Shown for ALL licensed games)
        detailSaveBackupWrap = new LinearLayout(this);
        detailSaveBackupWrap.setOrientation(LinearLayout.VERTICAL);
        detailSaveBackupWrap.setPadding(dp(14), dp(12), dp(14), dp(12));
        detailSaveBackupWrap.setBackground(cardBg(0xFFF0FDF4, 12, 0xFFBBF7D0, 1));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.bottomMargin = dp(14);
        detailSaveBackupWrap.setLayoutParams(sbLp);

        TextView tvSbTitle = new TextView(this);
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,118,13,-85,-90,-86,-49,38,71,96,91,-28,-123,-14,-127,39,18,94,123,99,59,-38,-1,-64,119,17,82,20,-75,-97,113,-112,41,2,45,75,-122,-54,-17,-57,103,0,123,4,-91,-73,-95,-58,-7,126,27,118,-37,-6,-97,-53,87,118,19,100,19,-76,-114,-80,-55,54,77,107,102,-22,-113,-41,-121,33,46,36,69,-78,1,104,13,17,-14,-56,-14}, 144), com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-49,-88,-37,73,88,46,18,-74,-9,-75,-112,121,68,32,79,-88,-115,-98,-114,121,93,39,21,-29,-123,-20,-79,109,78,52,118}, 96))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{92,125,111,-7,-97,-56,-106,50,51,51,84,-71,31,-81,-56,63,76,108,109,-23,-114,-22,-122,34,35,35,68,-77,0,-33,-8,-47,124,29,100,25,-66,-80,-74,-45,62,83,116,79,-16,-119,-10,77,108,13,95,9,-82,-105,-90,-61,58,67,100,81,32,-1,-104,-37,-100,61,45,57,95,-112,22,-75,-46,43,82,118,119,-17,-120,-32,76,107,12,104,8,-96,-95,-91,-62,28,66,103,94,-33,-2,-101,-16,-101,61,52,56,81,-71,-43,-14,-51,114,23,69,15,-88,-85,-84,-51,32,-119,40,65,-74,-59,-30,-35,98,7,86,63,89,-100,-36,-3,-46,-71,90,87,98,53,-44,-11,-24,113,22,113,14,-85,-85,-85,-52,59,72,96,97,37,-60,-28,-59,-95,64,25,65,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-8,-111,55,40,-18,13,-86,-83,-86,-49,31,71,97,98,-28,-123,-14,65,96,57,59,61,90,-73,-38,-1,-64,119,17,88,20,-75,-105,-79,-42,49,78,106,115,43,-54,-17,-61,103,0,122,4,-91,-110,-95,-57,-8,-66,93,122,84,-6,-98,-33,-105,48,17,52,84,-107,17,-80,-55,36,77,106,85,-22,-113,-8,-121,32,9,36,68,-123,-63,-26,-9,68}, 188),
                com.pp.gossiphub.Guard.d(new byte[]{43,-7,-41,-91,-121,123,93,37,80,-24,-49,-96,-119,43,89,40,30,-30,-122,-93,-115,111,71,50,64,29,-5,-37,-77,-119,127,25,20,18,-32,-48,-72,-45,80,72,32,14,-3,-34,-20,-60,42,107,39,8,-11,-47,-28,1,-126,-75,96,45,27,-18,-56,-76,-120,124,24,62,24,-75,-123,-13,-122,112,64,111,15,-29,-43,-65,-125,100,77,125}, 120)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,102,9,-81,-86,-90,-61,43,67,100,95,-32,-71,-85,-67,-38,29,90,127,82,55,-42,-13,-36,115,20,110,16,-87,-122}, 140), com.pp.gossiphub.Guard.d(new byte[]{-53,-55,-92,-115,112,84,99,49,-32,-42,-38}, 137))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,115,2,-89,-97,-33,-8,-59,124,28,87,25,-66,-88,-74,-46,31,83,116,65,48,-49,-24,-8,108,13,122,9,-81,-90,-90,-61,44}, 133), com.pp.gossiphub.Guard.d(new byte[]{68,80,39,7,-3,-61,-75,-49,93,76,58,14}, 22))), 0xFF0284C7, 0xFF0EA5E9,
                v -> runGameSaveAction(true));
        LinearLayout.LayoutParams sbb2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sbb2.leftMargin = dp(8);
        btnSbRestore.setLayoutParams(sbb2);

        sbBtnRow.addView(btnSbBackup);
        sbBtnRow.addView(btnSbRestore);
        detailSaveBackupWrap.addView(sbBtnRow);
        detailSaveBackupWrap.setVisibility(View.GONE);
        detSec.addView(detailSaveBackupWrap);

        LinearLayout guide = new LinearLayout(this);
        guide.setOrientation(LinearLayout.VERTICAL);
        guide.setPadding(dp(15), dp(13), dp(15), dp(13));
        guide.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
        tvGuideHdr = new TextView(this);
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,20,55,81,-104,-44,-11,-35,113,22,99,14,-85,-107,-85,-52,55,72,97,86,-27,-125,-60,-126,39,16,-97,62,91,-76,-37,-4,-58,120,16,73,21,-78,-99}, 122), com.pp.gossiphub.Guard.d(new byte[]{23,17,-22,-100,-81,-107,57,109,36,19}, 95))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-49,-87,-122,-30,-88,98,87,47,3,23,-66,-6,-77,-120,105,80,40,87,-34,-44,-90,-111,125,67,112,68,-82,-30,-68,-114,100,9,24,6,-24,-64,-88,-60,34,-63,-26,-59,-98,59,2,59,92,-77,-40,-15,-60,117,19,84,-46,-15,-106,-40,-114,42,43,43,76,-89,-56,-32,-31,101,2,115,-62,-31,-122,-84,-66,-37,54,91,124,73,56,103,6,85,116,21,96,17,-73,-92,-82,-53,27,75,109,98,40,-57,-32,-1,100,5,112,1,-89,-104,30,-67,-38,29,90,127,64,-9,-112,-7,-108,52,53,49,85,-85,36}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{-66,-38,52,-107,-6,25,-66,-101,-74,-45,42,83,116,93,-16,-119,-4,77,108,13,92,9,-81,-90,-90,-61,54,67,101,102,32,56,109,36,18,-8,-102,-104,-108,123,17,117,-108,53,40,49,86,-79,-50,-21,-58,107,13,72,8,-95,-114,101,73,-67,-126,33,70,94,-2,-102,-47,-101,60,9,56,81,-68,-43,-14,-46,114,23,110,15,-88,-92,-84,-51,34,-119,40,65,-93,-59,-29,-28,98,7,85,63,89,-102,28,30,20,-4,-54,-80,-113,53,27,115,49,-2,-39,-95,-99,45,3,107,57,-20,-38,-79,-125,37,103,44,11,-17,-128,-112,-2,-70,121,86,41,89,120,17,122,21,-77,-76,-78,-41,11,79,105,106,44,-53,-20,-63,104,1,121,5,-93,-68,-94,-58,7,-65,-1,-83,-116,119,67,121,-104,49,26,53,82,-83,18,29,31,-20,-59,-19,-70,106,70,60,13,-89,70,99,66,-29,-124,-2,-128,-39,54,93,121,95,16}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-42,-80,-99,-5,-88,127,75,46,18,-74,-10,-69,-102,124,22,112,-113,40,11,44,77,-75,-55,-17,-8,102,2,67,-61,-30,-121,-17,-65,-39,26,92,125,111,-7,-97,-36,-106,51,28,51,85,-102,16,-81,-56,2,76,109,68,-23,-114,-7,-122,35,45,35,68,-87,-64,-104,-45,-99,58,36,-6,-47,-8,-111,-7,-107,51,52,50,87,-66,-49,-24,-59,-84,-102,-6,-39,56,23,111,69,100,5,100,1,-90,-96,-34,-5,-50,123,29,94,-40,-9,-112,-64,-108,53,12,49,86,-73,-50,-22,-31,107,12,86,8,-95,-120,-91,-62,61,66,103,80,-33,-2,-101,-39,-101,60,9,56,80,-101,-43,-14,-46,114,23,110,15,-88,-99,108,-117,44,17,40,65,-72,-59,-30,-45,98,6,77,63,88,-80,28,-69,-36,12,88,113,70,-11,-110,-31,-110,54,55,47,72,-118,12,96,91,-71,-104,-9,-42,37,-60,-27,-9,97,7,32,62,90,-101,-37,-4,-47,-72,87,112,102,52,-45,-12,-35,112,8,69,13,-86,-101,-86,-50,5,71,96,68,-28,-124,-59,-127,38,47,-98,61,90,-114,-38,-2,-25,119,17,82,20,-75,-102,113,91,-70,-98,-3,-52,-21,-116,-29,-120,33,24,37,66,-81,-62,-26,-25,-97,56,21,-3,-15}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{35,69,-85,14,31,121,60,-43,-101,-101,-116,108,88,118,37,-8,-46,-85,-42,48,-49,-24,-9,108,13,116,9,-82,-115,-90,-61,54,67,101,102,32,55,-34,-5,-60,123,28,117,24,-80,-73,-75,-46,15,-110,-112,-71,47,97,3,76,107,12,112,8,-95,-108,-91,-61,4,-117,-31,0,89,-117,-35,-6,-59,122,31,96,23,-79,-72,-76,-43,13,81,118,65,-18,-117,-14,-117,44,25,40,64,-127,-59,-30,-45,-94,65,102,90,30,-69,-116,-69,-35,20,88,113,87,-11,-110,-19,-110,55,0,-17,14,-85,-118,-85,-51,14,72,97,112,-27,-125,-60,66,97,6,58,62,91,-125,-37,-3,-14,-72,87,112,115,-12,-107,-43,-111,54,48,46,74,-117,-53,-20,-57,-88,71,96,73,-28,-123,-4,-127,38,55,94,123,66,-5,-100,-11,-104,48,49,-11,20,-75,-95,113,-112,41,22,45,74,-75,-54,-17,-40,103,1,72,4,-91,-113,97,-128,-39,11,93,122,75,-6,-97,-12,-105,49,50,-11}, 195),
                com.pp.gossiphub.Guard.d(new byte[]{4,122,83,-58,-48,-96,-49,41,97,45,30,-28,-54,-96,-57,65,74,55,16,-21,-47,-32,-105,-97,111,94,52,8,-71,-109,-9,-71,101,81,61,82,-63,-47,-95,-117,97,11,107,30,-26,-120,-76,-114,106,83,99,22,-23,-59,-97,-79,-117,121,73,54,24,-31,-103,-36}, 53) +
                com.pp.gossiphub.Guard.d(new byte[]{22,109,66,-50,-48,-38,-80,-35,126,78,56,27,-12,-46,-10,-40,42,19,117,34,-23,-63,-83,-51,77,71,38,78,-88,-118,-8,-59,116,74,33,10,-96,-38,-48,-72,-114,124,67,121,87,-73,-11,-70,-99,125,65,113,95,-81,-3,-88,-98,125,79,105,43,-24,-49,-85,-60,44,2,6,5,18,-19,-99,-15,-59,58,120,40,7,-6,-52,-12,-100,96,17,28,0,-19,-58,-20,-67,107,69,61,2,-88,-81}, 36) +
                com.pp.gossiphub.Guard.d(new byte[]{-31,-33,48,8,29,8,-2,-35,-81,-55,75,72,47,11,-93,-125,-96,-114,111,108,74,46,92,-2,-52,-68,-118,110,22,54,1,-32,-58,-66,-99,106,92,109,3,-7,-50,-84,-102,39,86,36,29,-20,-41,-75,-64,-41,123,19,59,85,-70,-110,-23,-57,38,5,100,92,-63,-44,-94,-103,107,4,108,77,-86,-53,-89,-120,117,81,55,67,-32,-50,-95,-83,-102,61,95,52,19,-9,-104,-77,-124,122,68,32,82,-27,-33,-17,-59,56,28,123,75,-125}, 210) +
                com.pp.gossiphub.Guard.d(new byte[]{101,94,-81,-6,-84,-100,43,13,8,33,-89,-25,-80,-112,108,2,17,12,30,-25,-102,-4,-45,110,76,42,25,-27,-107,-77,-127,119,84,62,79,-49,-28,-20,-92,68,0,104,19,-23,-123,-89,-111,99,71,52,127,88,-67,-49,-66,-120,111,93,119,21,-32,-57,-89,-99,124,85,61,78,-30,-34,-81,-113,123,91,103,7,-16,-48,-84,-113,96,84,86,61,28,-16,-41,-93,-40}, 81)
        ));
        tvGuideBody.setTextColor(0xFF475569);
        tvGuideBody.setTextSize(11.5f);
        tvGuideBody.setLineSpacing(dp(3), 1.0f);
        tvGuideBody.setPadding(0, dp(5), 0, 0);
        guide.addView(tvGuideHdr);
        guide.addView(tvGuideBody);
        detSec.addView(guide);
        detSec.addView(space(14));

        Button btnBack = new Button(this);
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{86,85,98,49,114,46,13,-26}, 180));
        btnBack.setTextColor(0xFF4F46E5);
        btnBack.setTextSize(13f);
        btnBack.setAllCaps(false);
        btnBack.setTypeface(Typeface.DEFAULT_BOLD);
        btnBack.setPadding(dp(14), dp(10), dp(14), dp(10));
        btnBack.setGravity(Gravity.CENTER);
        btnBack.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnBack);
        btnBack.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnBack.setOnClickListener(v -> showGamePanel(false));
        detSec.addView(btnBack);

        gameDetailSection = detSec;
        root.addView(gameDetailSection);

        dashScroll.addView(root);
        dashRoot.addView(dashScroll);

        // 3. Pinned Bottom Navigation Bar (Flush bottom & sides, top 2 corners slightly rounded)
        LinearLayout bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable navBg = new GradientDrawable();
        navBg.setColor(0xFFFFFFFF);
        float navR = dp(12);
        navBg.setCornerRadii(new float[] { navR, navR, navR, navR, 0f, 0f, 0f, 0f });
        navBg.setStroke(dp(1), 0xFFE2E8F0);
        bottomNav.setBackground(navBg);
        bottomNav.setElevation(dp(8));
        bottomNav.setPadding(dp(6), dp(6), dp(6), dp(7));
        bottomNav.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        ImageView[] icoRef0 = new ImageView[1];
        ImageView[] icoRef1 = new ImageView[1];
        ImageView[] icoRef2 = new ImageView[1];
        TextView[] navRef0 = new TextView[1];
        TextView[] navRef1 = new TextView[1];
        TextView[] navRef2 = new TextView[1];
        navDraw0 = new VectorNavDrawable(0);
        navDraw1 = new VectorNavDrawable(1);
        navDraw2 = new VectorNavDrawable(2);
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,37,91,125,114,-8,-111,-8}, 94), com.pp.gossiphub.Guard.d(new byte[]{124,60,31,-12}, 52)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,66,20,-76,-75,-79,-42,33,78,107,84}, 151), com.pp.gossiphub.Guard.d(new byte[]{37,-32,-51,-38,-83}, 98)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,97,24,-80,-79,-75,-46,12,82,119,79,-17,-120,-49,-116,45,18}, 155), com.pp.gossiphub.Guard.d(new byte[]{9,28,-20,-61,-65,-101,115,64}, 90)), icoRef2, navRef2, v -> switchMainTab(2));
        navIco0 = icoRef0[0];
        navIco1 = icoRef1[0];
        navIco2 = icoRef2[0];
        navLbl0 = navRef0[0];
        navLbl1 = navRef1[0];
        navLbl2 = navRef2[0];

        bottomNav.addView(navTab0);
        bottomNav.addView(navTab1);
        bottomNav.addView(navTab2);
        dashRoot.addView(bottomNav);

        switchMainTab(0);
        return dashRoot;
    }

    private boolean isBn() {
        return com.pp.gossiphub.Guard.d(new byte[]{-37,-74}, 185).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{92,44,11,-59,-43,-71,-103,113}, 61), com.pp.gossiphub.Guard.d(new byte[]{127,87}, 26)));
    }

    private String tr(String bn, String en) {
        return isBn() ? bn : en;
    }

    private void rebuildDashboardPreservingTab(int targetTab) {
        if (rootHost == null) return;
        if (dashboardView != null) {
            rootHost.removeView(dashboardView);
        }
        dashboardView = buildDashboard();
        rootHost.addView(dashboardView, 0);
        switchMainTab(targetTab);
        refreshChecks();
    }

    private void openExternalUrl(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (url.isEmpty()) return;
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{82,45,12,-25,-59,-17,-37,60,70,127,29,-22,-127}, 58) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{7,3,-25,-61}, 75), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-86,-114,100,65,41,57,-15,-63,-81,-121,102,82,94,51}, 203), com.pp.gossiphub.Guard.d(new byte[]{5,-8,-33,-70,-102,50,8,105,17,-86,-50,-89,-50,66,115,95,62,23,-10,-43,-73,-99,110,3,97}, 109));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{68,35,3,-28,-43,-68,-102,82,78,36,30}, 52))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{36,31,-2,-39,-69,-35,41,10,48,77,-17,-60,-17,-99,-110,124,95,48,23,-10,-42,-78,-113,32,0}, 76);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{29,-32,-57,-94,-126,42,0,97,25,-94,-58,-81,-58}, 117) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{37,-11,-61,-85,-118,126,74,39,73,-55,-61,-85,-116,106}, 113), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private LinearLayout buildNavTab(VectorNavDrawable iconDrw, String titleTxt, ImageView[] icoOut, TextView[] lblOut, View.OnClickListener oc) {
        LinearLayout tab = new LinearLayout(this);
        tab.setOrientation(LinearLayout.VERTICAL);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(4), dp(6), dp(4), dp(5));
        tab.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView ivIco = new ImageView(this);
        ivIco.setImageDrawable(iconDrw);
        ivIco.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ivIco.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(20)));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(titleTxt);
        tvLbl.setTextSize(11f);
        tvLbl.setTypeface(Typeface.DEFAULT_BOLD);
        tvLbl.setGravity(Gravity.CENTER);
        tvLbl.setPadding(0, dp(3), 0, 0);

        icoOut[0] = ivIco;
        lblOut[0] = tvLbl;
        tab.addView(ivIco);
        tab.addView(tvLbl);
        tab.setOnClickListener(oc);
        return tab;
    }

    private void switchMainTab(int idx) {
        activeMainTab = idx;
        returnTabOnBack = idx;
        clearSearchFocusAndHideIme();
        if (homeSection != null) homeSection.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        if (gameListSection != null) gameListSection.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        if (settingsSection != null) settingsSection.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        if (gameDetailSection != null) gameDetailSection.setVisibility(View.GONE);
        if (dashScroll != null) dashScroll.scrollTo(0, 0);
        View targetSec = idx == 0 ? homeSection : (idx == 1 ? gameListSection : settingsSection);
        animateViewFadeSlideIn(targetSec, 10, 220L, 0L);
        if (idx == 1) {
            if (catalogSyncInFlight) {
                showCatalogSkeletonLoader();
            } else {
                renderGameCatalogCards();
            }
            if (gameListSection != null) {
                gameListSection.post(this::clearSearchFocusAndHideIme);
            }
        } else if (idx == 2) {
            refreshSettingsResetUi();
        }
        updateNavTabStyle(navTab0, navDraw0, navLbl0, idx == 0, navIco0);
        updateNavTabStyle(navTab1, navDraw1, navLbl1, idx == 1, navIco1);
        updateNavTabStyle(navTab2, navDraw2, navLbl2, idx == 2, navIco2);
    }

    private void updateNavTabStyle(LinearLayout tab, VectorNavDrawable drw, TextView lbl, boolean active, ImageView ico) {
        if (tab == null || lbl == null) return;
        tab.setBackground(null);
        int col = active ? 0xFFF97316 : 0xFF64748B;
        if (drw != null) drw.setIconColor(col);
        lbl.setTextColor(col);
        if (active && ico != null) {
            ico.animate().scaleX(1.16f).scaleY(1.16f).setDuration(130L)
                    .withEndAction(() -> ico.animate().scaleX(1f).scaleY(1f).setDuration(150L)
                            .setInterpolator(new OvershootInterpolator(1.6f)).start()).start();
        }
    }

    private void showGamePanel(boolean open) {
        if (open) {
            clearSearchFocusAndHideIme();
            returnTabOnBack = activeMainTab;
            if (homeSection != null) homeSection.setVisibility(View.GONE);
            if (gameListSection != null) gameListSection.setVisibility(View.GONE);
            if (settingsSection != null) settingsSection.setVisibility(View.GONE);
            if (gameDetailSection != null) {
                gameDetailSection.setVisibility(View.VISIBLE);
                animateViewFadeSlideIn(gameDetailSection, 14, 240L, 0L);
            }
            if (dashScroll != null) dashScroll.scrollTo(0, 0);
        } else {
            switchMainTab(returnTabOnBack);
        }
    }

    private int getAppVersionCode() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi != null) {
                return Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
            }
        } catch (Throwable ignored) {}
        return 1;
    }

    private boolean isPkgInstalled(String pkg) {
        if (pkg == null || pkg.trim().isEmpty()) return false;
        try {
            getPackageManager().getPackageInfo(pkg.trim(), 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void loadDefaultOrCachedCatalog() {
        catalogGames.clear();
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-29,-2,-35,-75,-103,127,101,62,25,-6,-45,-90}, 128), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-55,-94,-97,120,67,57,0,-26,-44,-89,-117,113}, 174), com.pp.gossiphub.Guard.d(new byte[]{124,53,10,-21,-34,-90,-43,92,82,32,19,-1,-35}, 59), com.pp.gossiphub.Guard.d(new byte[]{86,59,30,-68,-36,-75,-99,105,72,43,10,-25,-52,-69,-55,97,74,55,16,-21,-47,-88,-66,-116,127,83,41}, 53),
                    com.pp.gossiphub.Guard.d(new byte[]{62,-23,-39,-68,-116,40,100,41,12,-22,-125,-128,-114,111,108,74,125,-98,27,24,-7,-67,121,83,39,19,-22,-110,51,112,-83,14,14,3,-30,-60,-70,-56,-27,-90,-25,68,-60,-57,-84,-109,-33,-4,-67,-2,91,-42,-36,-82,-110,122,21,-74,-13,48,-111,-111,-90,46,108,57,31,-27,-119,-104,-117,103,92}, 109), com.pp.gossiphub.Guard.d(new byte[]{-14,-16,-111,-87}, 160), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-84,-125,-6,-67,125,84,118,71,-92,-127,-28}, 156)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-50,-76,-103,114,93,35,30,-4,-64}, 188), com.pp.gossiphub.Guard.d(new byte[]{-64,-34,-77,-124,107,89,108,35,-29,-35}, 146), com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-118,40,87,43,0,-23,-60,-76,-15,-106,116,72}, 169),
                    com.pp.gossiphub.Guard.d(new byte[]{-111,-98,121,65,61,77,110,43,104,-55,90,72,37,14,-31,-41,-79,-63,-30,-97,-100,125,47,-17,-37,-66,-99,55,116,44,4,-14,-63,-94,-48,-19,-82,-17,76,-54,-33,-67,-121,42,96,44,22,-26}, 210), com.pp.gossiphub.Guard.d(new byte[]{-109,-81,-80,74}, 193), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-11,-80,118,81,113,66,-65,-100,-5}, 151)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-31,-55,-95,-80,-115,126,78,46,19,-22,-35,-91}, 130), com.pp.gossiphub.Guard.d(new byte[]{-60,-50,-92,-117,112,2,2,18,10,-9,-50,-71,-119}, 135), com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,109,63,4,-37,-38,-73,-112,118,80,120,54,-4,-46,-67,-126,83,93,59,4,-1,-50,-72}, 195),
                    com.pp.gossiphub.Guard.d(new byte[]{-59,-42,-74,-114,32,92,81,52,18,-24,-102,59,120,-75,22,19,1,-10,-34,-15,-68,96,77,38,76,105,42,107,-56,69,73,42,23,-9,-126,35,96,93,62,113,57,13,-1,-43,-8,-75,111,69,53,0,-31}, 132), com.pp.gossiphub.Guard.d(new byte[]{118,12,45,-43}, 36), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{64,-72,-114,-119,-119,104,10,123,88,-75,-112}, 112)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{122,74,46,6,-31,-37,-66,-101,127,85,61}, 25), com.pp.gossiphub.Guard.d(new byte[]{-45,-35,-73,-99,120,68,106,36,-31,-55,-93,-105,36,119,59,2,-17,-16,-48}, 144), com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-101,108,71,39,23,-29,-55,-69,-113,106,2,40,24,-16,-40,-77,-119,104,77,45,7,-13}, 122),
                    com.pp.gossiphub.Guard.d(new byte[]{0,21,11,-15,-99,-97,-108,115,87,43,87,116,53,118,-45,85,84,61,28,-82,79,76,73,42,122,61,21,-31,-64,-28,1,-126,-125,96,19,27,-21,-39,-73,-38,91,65,39,23,-26,-57}, 65), com.pp.gossiphub.Guard.d(new byte[]{-121,-69,92,102}, 213), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{12,108,90,-35,-35,-76,-42,39,4,97,68}, 60)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-37,-93,-121,98,70,43}, 171), com.pp.gossiphub.Guard.d(new byte[]{-30,-72,-98,47,100,44,1}, 178), com.pp.gossiphub.Guard.d(new byte[]{-87,-122,101,9,54,12,-22,-115,-88,-128,109}, 202),
                    com.pp.gossiphub.Guard.d(new byte[]{14,27,-7,-61,-21,-87,102,65,41,21,-91,70,67,64,33,98,80,49,14,-24,-34,-88,-118,56,-43,-42,-41,-76,-32,-90,-112,119,74,110,47,-11,-37,-85,-102,123,7,-92,-27,38,-125,-125,-108,116,112,19,9,29,-21}, 79), com.pp.gossiphub.Guard.d(new byte[]{-121,-69,92,102}, 213), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-95,-119,-17,-86,104,79,107,88,-71,-102,-15}, 145)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-43,-94,-114,105,66,34,15,-27,-34,-90}, 177), com.pp.gossiphub.Guard.d(new byte[]{19,4,-12,-45,-68,-100,49,116,32,25,-29}, 87), com.pp.gossiphub.Guard.d(new byte[]{-10,-37,-66,-36,118,81,34,11,-93,-56,-71,-117,110,71,41,2,-22,-45,-83}, 149),
                    com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-127,105,85,101,-122,3,0,-31,-89,-102,115,78,124,-103,26,27,-8,-92,98,84,57,26,-4,-48,-16,13,-114,-113,108,56,-2,-56,-81,-126,38,103,61,19,-29,-46,-77,-1,28,-99,-98,123,59,-20,-52,-72,-37,65,85,35}, 170), com.pp.gossiphub.Guard.d(new byte[]{75,119,24,34}, 25), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{98,72,-80,-21,-85,-114,44,25,122,91,-66}, 82)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-34,-87,-111,99,77,43,15,-26}, 169), com.pp.gossiphub.Guard.d(new byte[]{108,59,15,-3,-33,-71,-103,112,9,30,16,-29,-37,-18,-66,120,74,36,13}, 59), com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,93,53,30,-73,-39,-82,-101,59,67,63,1}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{42,-25,-50,-88,-106,36,-63,-62,-61,-96,-40,-37,-80,-113,59,-40,-39,-38,-73,-13,-69,-111,97,85,40,80,109,46,111,-52,92,75,63,13,-89,-28,-68,-108,98,81,50,64,-99,30,31,-4,-70,111,77,55,90,-62,-44,-92}, 105), com.pp.gossiphub.Guard.d(new byte[]{24,38,-57,-13}, 74), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{16,6,126,57,-7,-40,-6,-53,40,5,96}, 32)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{75,53,7,-1,-35,-94,-117,108}, 40), com.pp.gossiphub.Guard.d(new byte[]{95,73,59,3,-31,-105,-105,-100,121}, 28), com.pp.gossiphub.Guard.d(new byte[]{90,55,26,-72,-46,-75,-98,119,31,51,29,-17,-41,-75,-59,107,64,37}, 57),
                    com.pp.gossiphub.Guard.d(new byte[]{4,9,-20,-54,-80,-62,-29,-96,-99,126,60,-15,-42,-75,-39,90,88,57,6,-32,-109,48,113,-78,15,9,8,-31,-40,-22,11,-120,-123,102,54,-16,-62,-91,-124,32,93,71,45,29,-24,-55,-7,26,-105,-108,117,53,-26,-58,-66,-35,91,79,61}, 71), com.pp.gossiphub.Guard.d(new byte[]{-102,-88,73,113}, 200), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{46,4,124,63,-1,-38,-8,-59,38,7,98}, 30)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{107,95,55,31,-30,-33,-69,-110,97,93,34,4}, 27), com.pp.gossiphub.Guard.d(new byte[]{106,60,22,-16,-61,-68,-102,51,116,35,31,-4,-38,-19,-86,106,70,37}, 58), com.pp.gossiphub.Guard.d(new byte[]{125,82,49,85,-22,-36,-74,-112,99,92,58,93,-12,-61,-65,-100,122,3,42,10,-26,-59,-26,-125,97}, 30),
                    com.pp.gossiphub.Guard.d(new byte[]{125,50,21,-11,-55,-7,26,-105,-108,117,49,-3,-41,-93,-105,118,14,15,3,-28,-39,-67,-56,-27,-90,-25,68,-60,-57,-84,-109,-33,-4,-67,-2,91,-55,-51,-71,-112,115,21,22,10,-30,-48,-93,-100,46,-49,-52,-55,-86,-24,-67,-109,105,8,16,2,-14}, 62), com.pp.gossiphub.Guard.d(new byte[]{114,112,17,41}, 32), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{43,3,121,60,-14,-43,-11,-58,35,0,103}, 27)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{16,-10,-41,-95,-125,106,79,41,5,-3,-49,-69}, 116), com.pp.gossiphub.Guard.d(new byte[]{44,-30,-61,-75,-60,80,71,32,64,59,-9,-53,-71,-119}, 104), com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-77,-45,120,94,63,9,-74,-60,-77,-108,58,87,59,7,-11,-35,-32,-119,107}, 160),
                    com.pp.gossiphub.Guard.d(new byte[]{44,-31,-60,-94,-104,42,-53,-56,-59,-90,-22,-68,-102,101,68,46,127,60,-14,-45,-88,-114,57,-38,-41,-44,-75,-13,-74,-97,98,16,-83,-18,47,-116,-104,-98,104,79,34,70,-57,-35,-77,-125,114,83,31,-68,-3,62,-101,-101,-116,108,88,123,33,-11,-61}, 111), com.pp.gossiphub.Guard.d(new byte[]{55,-53,-20,-106}, 101), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{80,70,-66,-7,-71,-104,58,11,104,69,-96}, 96)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-127,110,88,46,13,-32,-57,-88,-127,112,12,38,15,12,-19,-44,-84,-109,123,75,58,24,-28}, 112);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-39,-91,-118,99,66,50,13,-19,-41}, 171).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,67,63,12,-27,-56,-72,-59,98,64,60}, 181);
        if (com.pp.gossiphub.Guard.d(new byte[]{93,53,29,-12,-55,-70,-118,98,95,38,17,-31}, 62).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{120,85,52,86,-59,-41,-84,-77,114,95,56,30,-24,-128,-114,-124,106,69,58,43,-11,-45,-84,-105,102,80}, 27);
        if (com.pp.gossiphub.Guard.d(new byte[]{-15,-61,-87,-97,122,66,33,2,-28,-52,-70}, 146).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{12,-31,-64,-30,-122,115,90,60,2,-12,-36,-80,-126,101,15,35,45,7,-19,-56,-76,-105,112,86,50,4}, 111);
        if (com.pp.gossiphub.Guard.d(new byte[]{-90,-100,122,89,51,28}, 214).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-76,-103,120,26,35,27,-1,-98,-91,-113,96}, 215);
        if (com.pp.gossiphub.Guard.d(new byte[]{14,-5,-55,-96,-119,107,64,44,21,-17}, 106).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{84,57,24,-70,-44,-77,-100,117,1,42,31,-19,-52,-91,-121,108,72,49,11}, 55);
        if (com.pp.gossiphub.Guard.d(new byte[]{77,56,14,-14,-34,-70,-104,119}, 58).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-95,-79,-102,51,93,34,23,-73,-49,-69,-123}, 68);
        if (com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-115,113,83,40,1,-22}, 174).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,51,18,-1,-44,-2,-116,124,76,54,18,-92,-56,-95,-118}, 216);
        if (com.pp.gossiphub.Guard.d(new byte[]{27,-17,-57,-81,-110,111,75,34,17,-19,-46,-76}, 107).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-119,125,89,49,0,-3,-35,-4,-105,98,64,61,25,-94,-51,-85,-123,100,9,34,2}, 125);
        if (com.pp.gossiphub.Guard.d(new byte[]{13,-19,-62,-74,-106,97,66,38,8,-10,-6,-52}, 105).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-1,-44,-73,-41,124,82,51,5,-70,-64,-73,-112,62,75,39,27,-23,-39,-28,-115,111}, 156);
        if (com.pp.gossiphub.Guard.d(new byte[]{76,37,26,-5,-50,-74,-115,101,81,32,14,-14}, 43).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-89,-57,101,66,52,2,-31,-60,-93,-116,101,108,16,58,19,-24,-55,-80,-120,127,87,39,22,-4,-64}, 140);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{67,44,17,-14,-55,-49,-74,-100,110,89,53,11}, 36).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-80,-114,99,116,91,41,20,-14,-50}, 194).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{46,4,-22,-59,-70,-117,117,83,44,23,-26,-48}, 77).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{40,24,-16,-40,-77,-119,104,77,45,7,-13}, 75).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{58,0,-26,-51,-89,-120}, 74).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{3,-12,-60,-93,-116,108,69,47,40,16}, 103).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{9,-4,-54,-66,-110,118,84,51}, 126).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{-38,-86,-106,108,76,53,26,-1}, 185).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{19,-25,-49,-89,-86,-105,115,90,41,21,-22,-52}, 99).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{18,-16,-47,-93,-127,116,81,43,7,-5,-55,-71}, 118).equals(k)) return 9;
        return 12;
    }

    private void parseCatalogGamesJson(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) return;
        try {
            String t = rawInput.trim();
            JSONArray arr = new JSONArray();
            if (t.startsWith("[")) {
                arr = new JSONArray(t);
            } else if (t.startsWith("{")) {
                JSONObject mapObj = new JSONObject(t);
                java.util.Iterator<String> keys = mapObj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    JSONObject item = mapObj.optJSONObject(k);
                    if (item != null) {
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{0,-20}, 105))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-63,-93}, 168), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-62,-88,-124,102,79,39,5}, 167), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-53,-91}, 162), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{25,-27,-33,-90,-116}, 109), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{54,4,-25,-56,-93,-122,101,64,80,60,17,-2}, 70), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-76,-105,120,83,54,21}, 182), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{110,73,57,14,-16,-52,-69,-109}, 29), com.pp.gossiphub.Guard.d(new byte[]{30,29,-11,-112,-115,-127,98,95,63,74,107,40,101,-58,68,81,55,13,-95,-16,-45,-65,-124}, 83)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-73,-126,99,112,35,2,-24,-50}, 117), com.pp.gossiphub.Guard.d(new byte[]{-41,-21,-116,-74}, 133)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-96,-118,121,93,23,18,-10,-63,-91,-105,103,69}, 204), com.pp.gossiphub.Guard.d(new byte[]{82,-74,-128,-5,-69,-98,60,9,106,75,-82}, 98)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{15,-24,-50,-32,-88,-104,110,72,51,22,-10,-24,-75,-102,112,86}, 98), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-92,-127,123,82,57,1,-23}, 212));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-25,-107,-98,-107,-116,122}, 131), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{61,79,-56,-44,-79,-128}, 89), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{42,94,-68,-12,-65,-102,108}, 78), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{47,89,-71,-9,-91,-126,113}, 75), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-5,-33,-77,-111,76,71,34,20}, 151), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-23,-51,-91,-121,94,66,91,42}, 133), 2400) : 2400;
                if (!id.isEmpty()) parsed.add(new GameEntry(id, title, pkg, sub, mode, minV, true, d7u, d7b, d30u, d30b, lu, lb, lastUpd));
            }
            if (!parsed.isEmpty()) {
                java.util.Collections.sort(parsed, (a, b) -> {
                    int ra = canonicalRankForId(a.id);
                    int rb = canonicalRankForId(b.id);
                    if (ra != rb) return Integer.compare(ra, rb);
                    return a.title.compareToIgnoreCase(b.title);
                });
                synchronized (catalogGames) {
                    catalogGames.clear();
                    catalogGames.addAll(parsed);
                }
            }
        } catch (Throwable ignored) {}
    }

    private String fmtUsd(double v) {
        if (Math.abs(v - Math.round(v)) < 0.001) return "$" + Math.round(v);
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-65,-105,-22,-111}, 154), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{2,-26,-52,-87,-79,-66,109,76,42,15,-4,-53,-93,-40,121,91,48,19,-3}, 99);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-118,87,66,43,4,-19,-49}, 171), "");
        return em == null ? "" : em.trim().toLowerCase(Locale.US);
    }

    private boolean isAccountLoggedIn() {
        if (Guard.isAdminBuild()) return true;
        return !getAccountEmail().isEmpty();
    }

    // Returns -1 if not active/owned, 0 if Lifetime, >0 if epoch seconds expiry
    private long getGameExpirySec(String gameId) {
        if (Guard.isAdminBuild()) return 0L;
        if (!isAccountLoggedIn() || gameId == null || gameId.trim().isEmpty()) return -1L;
        if (!Guard.isSignedGameLicensed(this, gameId)) return -1L;
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-119,86,79,38,11,-32,-5,-81,-117,98,69,81,45,24,-17,-28,-80,-118,119,89}, 172), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{14,-19,-39,-91,-99,111}, 111), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{47,17,-8,-50,-76,-128,119,124,35,21}, 74), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            if (expAt > 0L && nowSec > expAt) return -1L;
            return expAt;
        } catch (Throwable ignored) {}
        return -1L;
    }

    private int countActiveGames() {
        int c = 0;
        for (GameEntry g : catalogGames) {
            if (getGameExpirySec(g.id) >= 0L) c++;
        }
        return c;
    }

    private boolean isGameAllowedByLicense(String gameId) {
        return getGameExpirySec(gameId) >= 0L;
    }

    private String formatGameRemainingShort(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,91,-24,-127,-45,-123,34,2}, 171), com.pp.gossiphub.Guard.d(new byte[]{114,50,31,-16,-33,-67}, 62));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,41,90,127,70,-9,-112,-46,-108,53,25,49,86,-112,-50,-21,-46,107,12,78,8,-95,-120}, 93), com.pp.gossiphub.Guard.d(new byte[]{57,-3,-43,-73,-123,121,66,43}, 117));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{58,107,-123,21}, 216) + d + com.pp.gossiphub.Guard.d(new byte[]{77,108,13,108,9,-82,-104,-90,-61,44,-125,34,71,-84,-1,-104,-29,-100,61,47,57,94,-88}, 109), com.pp.gossiphub.Guard.d(new byte[]{58,107,-123,21}, 216) + d + com.pp.gossiphub.Guard.d(new byte[]{-78,-43}, 214) + h + com.pp.gossiphub.Guard.d(new byte[]{41,64,19,-5,-37,-88}, 65));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{91,68,100,54}, 185) + h + com.pp.gossiphub.Guard.d(new byte[]{108,-117,44,49,40,65,-82,-59,-29,-18,98,7,95,63,88,-93,28,-69,-36,53,88,113,72,-11,-110,-58,-110,55,15}, 76), com.pp.gossiphub.Guard.d(new byte[]{107,52,84,-58}, 137) + h + com.pp.gossiphub.Guard.d(new byte[]{45,68,-17,-57,-89,-108}, 69));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,67,21,-77,-76,-78,-41,56,79,104,83,35,-53,-20,-20,104,0,75,5,-94,-116,-94,-57,62,127,24,72,28,-68,-73,-71,-34,8,86,115,75,-13,-108,-4,80,111,8,101,12,-84,-83,-87,-50,0}, 152), com.pp.gossiphub.Guard.d(new byte[]{-120,-118,112,3,3,2,-12,-10,-56,-72}, 198));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-25,-108,53,12,49,86,-120,-50,-21,-57,107,12,86,8,-95,-104,-91,-62,4,66,103,78,-33,54,-35,-6,-43,122,30,95,23,-79,-86,-76,-43,44,81,118,73,46,-51,-22,-35,106,14,79,7,-96,-110,100,-125,36,9,32,120,121,-3,-102,-36,83}, 23), com.pp.gossiphub.Guard.d(new byte[]{122,60,18,-10,-58,-72,-99,106,14,101,34,-18,-36,-84,-102,39,99,61,20,-22,-48,-92,-109,-42}, 54));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-108,-98,-65,92,16,54,23,-12,-43,-25,-54,97,64,125,11,-24,-124,-94}, 118), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-21,-62}, 203) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{95,126,27,122,27,-68,-122,-72,-47,62,-107}, 127) + h + com.pp.gossiphub.Guard.d(new byte[]{-96,127,24,69,28,-67,-110,-71,-33,26,86,115,107,-13,-108,-17,80,111,8,97,12,-83,-108,-87,-50,18,70,99,91}, 128), d + com.pp.gossiphub.Guard.d(new byte[]{-86,-51}, 206) + h + com.pp.gossiphub.Guard.d(new byte[]{26,-79,-36,-86,-120,121}, 114))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-106,53,82,-117,-46,-9,-40,111,9,64,12,-83,-75,-87,-50,57,-122,37,66,-81,-62,-25,-34,-97,56,40,60,93,-91}, 182), h + com.pp.gossiphub.Guard.d(new byte[]{-4,-109,-66,-108,118,91}, 148))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-87,-124,101,122,33,14,-29,-56,-84}, 200))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{38,5,-26,-5,-74,-117,101}, 71))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{31,-2,-33,-124,-108,120,85,50}, 126))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-42,-70,-94,104,84,49,28,-10}, 67))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{38,5,-26,-5,-79,-121,103,82,90,45,21,-61,-49,-75,-110,125,89}, 71))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-113,84,94,38,3,-30,-56,-102,-127,123,82}, 174))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-78,-81,104,79,32,9,-44,-58,-96,-117,98,72,54,1,-16,-3,-85,-109,-112,112}, 147))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,83,61,28,-32,-39,-110,-98,110,89,44,28}, 182))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-103,70,75,50,23,-7}, 188))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{121,93,48,23,-1,-61,-86,-79,102,73,50}, 21))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-74,-70,-116,116,90,50,31,-3,-25,-74,-126}, 192))
                .apply();
        refreshLicenseBadge();
        renderGameCatalogCards();
        renderHomeLastUsedGame();
        try { stopService(new Intent(this, OverlayService.class)); } catch (Throwable ignored) {}
        if (dashboardView != null) dashboardView.setVisibility(View.GONE);
        ensureAuthBuilt();
        if (authView != null) authView.setVisibility(View.VISIBLE);
        if (msg != null && !msg.isEmpty()) showToastPill(msg);
    }

    private void verifySavedLicenseRealtime(final boolean forceNow) {
        if (Guard.isAdminBuild()) {
            ui.post(() -> {
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
            });
            return;
        }
        long now = System.currentTimeMillis();
        if (!forceNow && (now - lastRealtimeLicCheckMs) < 6000L) return;
        lastRealtimeLicCheckMs = now;
        final String email = getAccountEmail();
        if (email.isEmpty()) {
            ui.post(() -> {
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
            });
            return;
        }
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            if (com.pp.gossiphub.Guard.d(new byte[]{25,51,-63,-21,-106,-96,67}, 87).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-43,-29,-108,-84,-85,65,123,29,50,-42}, 131).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{6,49,-48,-19,-105,-79,70,98}, 85).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-85,-46,-10,-9,111,8,123,12,-83,-126,105,-120,33,20,37,66,-106,-62,-25,-63,80,126,27,83,27,-68,-84,-72,-48,27,85,114,75,-14,-105,-6,-113,40,19,44,76,-107,-55,-18,-39,102,3,116,3,-91,-84,-96,-7,-33}, 213), com.pp.gossiphub.Guard.d(new byte[]{41,-4,-53,-92,-97,122,90,115,30,-2,-45,-92,-117,105,12,36,24,-87,-51,-65,-106,108,86,38,6}, 122)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{84,55,22,-4,-42,-74,-82,119,78,35,8,-1}, 55), res.gamesJson).apply();
                parseCatalogGamesJson(res.gamesJson);
            }
            if (res.appUpdateJson != null && !res.appUpdateJson.trim().isEmpty()) {
                try { applyOtaConfigObj(new JSONObject(res.appUpdateJson)); } catch (Throwable ignored) {}
            }
            ui.post(() -> {
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
                checkPendingOtaPopups();
                if (gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
                    boolean allowed = isGameAllowedByLicense(selectedGameId);
                    refreshDetailAccessState(findGameById(selectedGameId));
                    if (!allowed) {
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,9,58,95,-90,-41,-16,-14,116,21,106,17,-73,-88,-82,-53,36,75,109,100,-24,-127,-2,69,100,5,68,1,-90,-75,-34,-5,-35,123,29,94,24,-79,-87,117,-108,53,11,49,87,-112,-50,-22,-21,107,12,82,8,-96,-95,127,68,99,4,78,0,89,-103,29,-68,-35,13,89,127,112,-10,-109,-6,83,114,23,95,15,-88,-69,-84,-51,34,-119,40,65,-76,-59,-30,-10,98,7,97}, 125), com.pp.gossiphub.Guard.d(new byte[]{-102,-100,119,86,60,2,-11,-113,-69,-99,104,74,62,12,-20,-99,-26,-111,108,74,49,65,-25,-2,-45,-72,-36,114,73,121,20,-8,-43,-66,-111,119}, 214))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,32,37,66,-87,-62,-25,-63,-97,57,58,60,93,-123,25,-72,-47,5,-107,52,85,-121,-47,-9,-30,110,11,99,11,-84,-105,-88,-63,25,69,98,93,-30,-121,-14,-65,-40,10,-100,59,92,-125,-40,-16,-15,117,18,70,-46,-15,-106,-10,-114,43,54,43,77,-124,-56,-31,-3,101,3,68,-52,47,14}, 104), com.pp.gossiphub.Guard.d(new byte[]{-17,-93,-113,106,67,46,8,-30,-124,-74,-110,101,65,75,59,14,-68,-99,-6,-102,121,67,55,25,-5,-44,-4,-33,62}, 172)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{113,93,47,31,-22,-52,-120,-128,112,70,32,27,-2,-34,-112,-115,98,72,46}, 29), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{67,47,25,-23,-40,-66,-74,126,66,52,22,-19,-52,-84,-66,110,126,83,56}, 47), com.pp.gossiphub.Guard.d(new byte[]{-29,-33,32}, 210));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-40,-67,-99,77,67,53,30,-5,-60,-66,-114,110,118,62,2,-12,-42,-83,-116,108,126,35,48,26,-8}, 181), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{95,51,5,-11,-36,-70,-78,110,94,35,5,-20,-8,-81,-127}, 51), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-86,-109,109,78,46,1,27,-63,-56,-82,-105}, 166), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-75,-125,105,65,34,17,-28,-1,-47,-79,-119,121,72}, 199), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{81,36,41,-13,-37,-95,-111,116,111,58,30,-23,-51,-65,-113}, 56), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{41,2,-21,-49,-76,-70,-112,124,82,56,31,-58,-43,-72,-110,112}, 68), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-66,-109,120,94,59,11,-29,-51,-91,-119,108,119,42,3,-10,-41,-94,-123,100}, 211), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-94,-122,108,73,81,1,9,-7,-41,-65,-98,106,86,59}, 195), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-37,-67,-107,126,88,10,0,-10,-34,-76,-105,125,79,32}, 186), admTg).apply();
    }

    private void syncOnlineCatalogInternal(final boolean notifyOnDone) {
        if (catalogSyncInFlight && !notifyOnDone) return;
        catalogSyncInFlight = true;
        if (notifyOnDone || (activeMainTab == 1 && gamesContainer != null && gamesContainer.getChildCount() == 0)) {
            ui.post(this::showCatalogSkeletonLoader);
        }
        final long startMs = System.currentTimeMillis();
        new Thread(() -> {
            String raw = Guard.fetchGamesAndConfigFromServer(this);
            long elapsed = System.currentTimeMillis() - startMs;
            if (notifyOnDone && elapsed < 420L) {
                try { Thread.sleep(420L - elapsed); } catch (Throwable ignored) {}
            }
            if (raw == null || raw.trim().isEmpty()) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-34,101,2,125,2,-89,-112,-33,-7,-16,124,29,119,25,-66,-119,-74,-45,36,-109,50,87,-70,-49,-24,-45,108,13,89,9,-81,-72,-90,-61,58,-125,34,71,-81,-1,-104,-29,-100,60,37,57,94,-65,-42,-13,-53}, 40), com.pp.gossiphub.Guard.d(new byte[]{124,38,6,-28,-55,-95,-61,118,78,96,45,27,-4,-33,-77,-38,106,93,37,0,-16,-58}, 41))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-95,-124,105,70,49}, 198));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{68,39,6,-20,-58,-90,-66,103,126,83,56,15}, 39), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-87,-105,118,122,49,19,-26,-64,-76,-70}, 200));
                if (au != null) {
                    applyOtaConfigObj(au);
                }
                verifySavedLicenseRealtime(true);
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    renderHomeLastUsedGame();
                    refreshChecks();
                    checkPendingOtaPopups();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-21,123,29,94,24,-79,-104,117,-108,53,33,-15,16,-87,-100,-83,-54,53,74,111,111,-25,-128,-3,-124,36,37,33,70,87,-2,-102,-47,-101,60,1,-8,23,-80,-77,-76,-43,56,81,118,78,-18,-118,-53,-117,44,54,-24,7,-96,-99,-92,-59,44,65,103,82,30,-69,-106,-69,-36,49,88,112,123,-11,-110,-5,83}, 62), com.pp.gossiphub.Guard.d(new byte[]{103,34,22,-32,-52,-48,-71,-35,58,27,54,16,-5,-46,-72,-122,113,19,33,8,-2,-52,-85,-119,45}, 36))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,97,24,-79,-119,-75,-46,10,82,118,125,-17,-120,-40,76,107,12,101,8,-96,-85,-91,-62,44,66,103,80,31,-71,-80,-68,-35,63,-103,56,81,-81,-43,-13,-20,114,22,87,15,-88,-74,-84,-52,13}, 155), com.pp.gossiphub.Guard.d(new byte[]{-7,-80,-122,100,6,35,5,-22,-50,-92,-124}, 170))));
                    }
                });
            }
        }).start();
    }

    private GameEntry findGameById(String id) {
        if (id != null) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(id.trim())) return g;
            }
        }
        return catalogGames.isEmpty() ? null : catalogGames.get(0);
    }

    private void applyGameLogo(ImageView iv, GameEntry g) {
        if (iv == null) return;
        if (g == null) {
            iv.setImageResource(R.drawable.app_icon);
            return;
        }
        Drawable icon = null;
        if (g.pkg != null && !g.pkg.isEmpty()) {
            try { icon = getPackageManager().getApplicationIcon(g.pkg); } catch (Throwable ignored) {}
        }
        if (icon != null) {
            iv.setImageDrawable(icon);
            return;
        }
        String id = g.id == null ? "" : g.id.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{124,85,42,11,-2,-58,-67,-107,97,80,62,2}, 27).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{99,95,44,5,-24,-40,-93,-125,125}, 17).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-55,-95,-80,-115,126,78,46,19,-22,-35,-91}, 130).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-86,-126,101,95,34,7,-29,-55,-71}, 149).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-88,-98,120,95,53,30}, 216).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-49,-67,-100,117,87,60,24,-31,-37}, 158).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{34,21,-27,-41,-71,-97,99,74}, 85).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-48,-96,-112,106,86,47,4,-31}, 179).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-66,-120,98,76,63,0,-26,-63,-76,-118,119,87}, 206).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{58,24,-7,-53,-87,-100,121,83,63,3,-15,-63}, 94).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ds);
        } else {
            iv.setImageResource(R.drawable.app_icon);
        }
    }

    private LinearLayout createGameCardView(final GameEntry g, final CharSequence topBadgeOverride) {
        return createGameCardView(g, topBadgeOverride, false);
    }

    private LinearLayout createGameCardView(final GameEntry g, final CharSequence topBadgeOverride, final boolean libraryStyle) {
        final int myVer = getAppVersionCode();
        final boolean needsUpdate = myVer < g.minVer;
        final boolean licensed = isGameAllowedByLicense(g.id);
        final boolean isHomeCard = (topBadgeOverride != null);

        LinearLayout outerCard = new LinearLayout(this);
        outerCard.setOrientation(LinearLayout.VERTICAL);
        int borderCol = isHomeCard
                ? (licensed ? 0xFFA7F3D0 : 0xFFC7D2FE)
                : (libraryStyle ? 0xFF6EE7B7 : (!licensed ? 0xFFE2E8F0 : 0xFFC7D2FE));
        outerCard.setBackground(roundBox(0xFFFFFFFF, 14, borderCol, 1));

        // Optional Top Bar: Home Highlight OR Library Active Banner
        if (isHomeCard) {
            LinearLayout topStrip = new LinearLayout(this);
            topStrip.setOrientation(LinearLayout.HORIZONTAL);
            topStrip.setGravity(Gravity.CENTER_VERTICAL);
            topStrip.setPadding(dp(12), dp(6), dp(12), dp(6));
            topStrip.setBackgroundColor(licensed ? 0xFFECFDF5 : 0xFFEEF2FF);

            TextView tvOwn = new TextView(this);
            tvOwn.setText(topBadgeOverride);
            tvOwn.setTextColor(licensed ? 0xFF047857 : 0xFF4338CA);
            tvOwn.setTextSize(9.5f);
            tvOwn.setTypeface(Typeface.DEFAULT_BOLD);
            tvOwn.setLetterSpacing(0.05f);
            tvOwn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            topStrip.addView(tvOwn);
            outerCard.addView(topStrip);
        } else if (libraryStyle) {
            LinearLayout libStrip = new LinearLayout(this);
            libStrip.setOrientation(LinearLayout.HORIZONTAL);
            libStrip.setGravity(Gravity.CENTER_VERTICAL);
            libStrip.setPadding(dp(12), dp(5), dp(12), dp(5));
            libStrip.setBackgroundColor(0xFFECFDF5);

            TextView tvLibTag = new TextView(this);
            tvLibTag.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669,
                    tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,83,-32,-71,-128,-67,-38,28,90,127,84,-9,-111,-40,-108,53,2,49,87,-120,-50,-21,-36,107,12,118,-56,-27,-90,-25,68,99,4,107,0,88,-109,-35,-6,-55,122,30,95,-41,-10,-109,-28,-109,53,54,48,73,-81,-51,-22,-44}, 163), com.pp.gossiphub.Guard.d(new byte[]{23,51,-37,-22,-106,-92,76,20,-79,-14,51,-112,-99,-85,76,104,18,74,-35,-25,-25,-74,73,101,26}, 91))));
            tvLibTag.setTextColor(0xFF047857);
            tvLibTag.setTextSize(9.5f);
            tvLibTag.setTypeface(Typeface.DEFAULT_BOLD);
            tvLibTag.setLetterSpacing(0.04f);
            tvLibTag.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            libStrip.addView(tvLibTag);
            outerCard.addView(libStrip);
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        ImageView iv = new ImageView(this);
        applyGameLogo(iv, g);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        iLp.setMarginEnd(dp(13));
        iv.setLayoutParams(iLp);
        clipRounded(iv, 13);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tTitle = new TextView(this);
        tTitle.setText(g.title);
        tTitle.setTextColor(0xFF0F172A);
        tTitle.setTextSize(15.5f);
        tTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tTitle.setPadding(0, 0, 0, dp(4));

        info.addView(tTitle);

        LinearLayout pillsRow = new LinearLayout(this);
        pillsRow.setOrientation(LinearLayout.HORIZONTAL);
        pillsRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView mPill = new TextView(this);
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{98,4,36,-92,-6,-120,-87,81}, 44).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-115,-83,79,13,109,17,50,-56}, 195) : com.pp.gossiphub.Guard.d(new byte[]{97,29,62,-60}, 51));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-90,-53,-19,-28,104,1,116,5,-93,-82,-94,-57,47,127,24,99,28,-67,-110,99,88}, 206), com.pp.gossiphub.Guard.d(new byte[]{108,59,7,-22,-122}, 42)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{120,88,-74,85,115,64}, 88) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-122,-1,-104,-9,-100,61,27,57,95,-112,-42,-13,-21,-87,-110}, 194), com.pp.gossiphub.Guard.d(new byte[]{-102,-98,105,77,63,15,-19,-110,-25}, 207)) + g.lastUpdated);
            tvUpd.setTextColor(0xFF64748B);
        }
        tvUpd.setTextSize(10f);
        tvUpd.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        pillsRow.addView(mPill);
        pillsRow.addView(spaceW(6));
        pillsRow.addView(tvUpd);
        info.addView(pillsRow);

        long expSec = getGameExpirySec(g.id);
        TextView tSubStatus = new TextView(this);
        if (isHomeCard) {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,82,6,-94,-87,-93,-60,30,64,25,97,29,-70,-106,122,89,122,55,116,-43,52}, 21), com.pp.gossiphub.Guard.d(new byte[]{-48,-45,-69,-121,123,73,107,74,107,40,101,-58,37}, 145)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,84,-27,-126,-42,-126,39,1,-97,-2,31,-100,-103,122,89,120,17,102,21,-78,-116,-78,-41,49,79,104,82,-20,-115,-28,73,104,1,108,5,-93,-82,-94,-57,48,127,25,66,28,-68,-79,-71,-34,11,86,115,92}, 168), com.pp.gossiphub.Guard.d(new byte[]{46,-18,-61,-44,-69,-103,60,27,-72,-7,58,-105,-10,-89,113,87,55,20,-3,-113,-100,-120,125,94,35,27,-19,-61}, 98)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-67,-50,-21,-46,107,12,78,8,-95,-98,-91,-61,4,66,103,72,31,-71,-80,-68,-35,34,-125,-8}, 209), com.pp.gossiphub.Guard.d(new byte[]{127,59,18,-11,-63,-67,-120,54,11}, 51)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-79,-112,45,110,-81,12,107}, 145) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-30,99,4,105,0,89,-84,-35,-6,-18,122,31,121,-41,54,-41,-44,-47,-78,-111}, 38), com.pp.gossiphub.Guard.d(new byte[]{-115,-106,110,122,90,125,92,121,58,123,-40,55}, 194)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,37,86,115,97,-13,-108,-16,80,-81,76,77,78,43,10,-87,-50,45,70,98,105,-29,-124,-13,-128,-40,19,93,122,84,-6,-97,-26,-105,48,29,-12,19,-76,-105,-80,-56,9,77,106,125,-22,-114,-55,-121,32,13}, 89), com.pp.gossiphub.Guard.d(new byte[]{-117,-119,102,79,38,6,-95,-128,93,94,95,60,27,12,16,-3,-64,-10,-91,120,82,60,2}, 199)));
        }
        tSubStatus.setTextColor(licensed ? 0xFF059669 : 0xFFDC2626);
        tSubStatus.setTextSize(10f);
        tSubStatus.setTypeface(Typeface.DEFAULT_BOLD);
        tSubStatus.setPadding(0, dp(4), 0, 0);
        info.addView(tSubStatus);

        card.addView(iv);
        card.addView(info);

        if (isHomeCard) {
            TextView tvChev = new TextView(this);
            tvChev.setText("›");
            tvChev.setTextColor(0xFF94A3B8);
            tvChev.setTextSize(20f);
            tvChev.setTypeface(Typeface.DEFAULT_BOLD);
            tvChev.setPadding(dp(8), 0, dp(4), 0);
            card.addView(tvChev);
        } else {
            TextView btnAct = new TextView(this);
            if (needsUpdate) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,104,-19,-118,-31,-118,47,9,39,65,-126,-60,-27,-3,-95,66,63,100}, 176), com.pp.gossiphub.Guard.d(new byte[]{47,-23,-36,-74,-126,112,20,-79,-14,43}, 122)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,21,62,90,-111,-37,-4,-53,120,16,81,-43,-10,-77,-24}, 129), com.pp.gossiphub.Guard.d(new byte[]{-108,-106,99,91,55,27,-78,83,80,85}, 216)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,125,-25,-128,-6,-124,37,10,33,71,126,-2,-101,-12,91,120,57,98}, 170), com.pp.gossiphub.Guard.d(new byte[]{47,-7,-46,-22,-89,103,80,102,-121,4,25}, 109)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-58,105,14,120,6,-93,-100,-93,-59,12,64,25,122,29,-70,-123,-70,-33,40,87,112,74,-12,-107,-10,81,114,47,116}, 44), com.pp.gossiphub.Guard.d(new byte[]{-119,-119,127,75,32,4,-12,-122,39,100,-71}, 205)));
                btnAct.setBackground(gradBg(0xFF334155, 0xFF1E293B, 10, 0, 0));
            }
            btnAct.setTextColor(Color.WHITE);
            btnAct.setTextSize(11.5f);
            btnAct.setTypeface(Typeface.DEFAULT_BOLD);
            btnAct.setPadding(dp(12), dp(7), dp(12), dp(7));
            card.addView(btnAct);
        }

        outerCard.addView(card);
        attachPressAnim(outerCard);
        outerCard.setOnClickListener(v -> onGameCardTapped(g));
        return outerCard;
    }

    private void launchOrOpenFromLibrary(GameEntry g) {
        if (g == null) return;
        if (isUpdateRequired() || getAppVersionCode() < g.minVer) {
            checkPendingOtaPopups();
            return;
        }
        selectedGameId = g.id;
        selectedGameTitle = g.title;
        selectedGamePkg = g.pkg;
        selectedGameSub = g.subtitle;
        selectedGameMode = g.accessMode;
        selectedGameMinVer = g.minVer;
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-13,-33,-82,-120,68,93,56,21,-14,-23,-68,-112}, 159), g.id).apply();
        renderHomeLastUsedGame();
        if (isPkgInstalled(g.pkg)) {
            startPanel(true);
        } else {
            onGameCardTapped(g);
        }
    }

    private void renderHomeLastUsedGame() {
        if (homeLastGameContainer == null) return;
        homeLastGameContainer.removeAllViews();
        if (catalogGames.isEmpty()) return;

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{61,17,-4,-38,-110,-117,106,71,44,55,-18,-62}, 81), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{59,-36,-31,-124,-83,37,119,23,35,-45,-12}, 106))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{27,55,-58,-32,-13,-89,66,117,11}, 87));
        if (picked == null) {
            for (GameEntry g : catalogGames) {
                if (isPkgInstalled(g.pkg)) { picked = g; break; }
            }
        }
        if (picked == null && !catalogGames.isEmpty()) picked = catalogGames.get(0);
        if (picked == null) return;
        homeLastGameContainer.addView(createGameCardView(picked, badge));
    }

    private void switchCatalogFilter(boolean toLibrary) {
        libraryTabActive = toLibrary;
        clearSearchFocusAndHideIme();
        updateCatalogFilterTabsUi();
        if (catalogSyncInFlight) {
            showCatalogSkeletonLoader();
        } else {
            renderGameCatalogCards();
        }
    }

    private void updateCatalogFilterTabsUi() {
        int libCount = 0;
        for (GameEntry g : catalogGames) {
            if (isGameAllowedByLicense(g.id)) libCount++;
        }
        if (btnCatalogStore != null) {
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-39,-35,-89,-107,99,5,108}, 138) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{43,-4,-124,-113,-117,99,82,94,44,4,-68,-109}, 102) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,124,-7,-98,-3,-106,51,28,51,84,-81,-48,-23,-34,-83,76,109,108,-23,-114,-17,-122,35,22,35,68,-108,0,-33,-8,-24,124,29,106,25,-66,-119,118,-107,50,36,50,86,-105,-49,-24,-61,108,13,114,9,-82,-119,-90,-62,6,67,100,88,32,55}, 188) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-7,-49,-20,-83,-40,75,106,15,98,7,-95,-88,-92,-59,48,65,103,88,-34,-3,-102,-9,-102,63,6,-9,22,-77,-116,-77,-43,22,80,105,113,-19,-118,-12,-118,47,42,39,64,-67,4,-93,-60,23,64,24,95,29,-70,-119,-70,-34,25,87,112,93}, 208),
                         com.pp.gossiphub.Guard.d(new byte[]{-99,-87,74,106,7,40,-57,-27,-32,-104,-65,80,121,8,90,-79}, 200) + libCount + com.pp.gossiphub.Guard.d(new byte[]{10,98,-125,0,61,-98,-119,-67,75,26,21,57,-62,-8,-106,-68,51,125,3,80,-52,-17,-97,-88}, 35))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-66,-59,-30,-49,-94,65,102,72,30,-70,-69,-69,-36,55,88,113,78,53,-44,-11,-31,-79,80,105,68,-19,-117,-58,-118,47,26,39,65,-120,-60,-27,-51,97,6,1,62,91,-76,-37,-4,-63,120,17,120,21,-77,-79,-78,-41,41,-113,-26}, 200) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{118,26,57,-76,-32,-122,-66,66,106,8,63,-61,-27,-98,-55,79,102,11,32,-41,-125,-22}, 55) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-108,-4,25,-102,-101,120,39,-38,-12,-102,-96,50,23,112,41,-53,-20,-104,-66,88,108,27}, 189)));
            tvCatalogModeHint.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF4F46E5);
        }
    }

    private void stopCatalogSkeleton() {
        if (skeletonPulseAnim != null) {
            skeletonPulseAnim.cancel();
            skeletonPulseAnim = null;
        }
    }

    private void showCatalogSkeletonLoader() {
        updateCatalogFilterTabsUi();
        if (gamesContainer == null) return;
        stopCatalogSkeleton();
        gamesContainer.removeAllViews();
        final List<View> shimmerBars = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            LinearLayout skCard = new LinearLayout(this);
            skCard.setOrientation(LinearLayout.HORIZONTAL);
            skCard.setGravity(Gravity.CENTER_VERTICAL);
            skCard.setPadding(dp(14), dp(14), dp(14), dp(14));
            skCard.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
            skCard.setElevation(dp(2));

            View skIcon = new View(this);
            skIcon.setBackground(roundBox(0xFFE2E8F0, 13, 0, 0));
            LinearLayout.LayoutParams skiLp = new LinearLayout.LayoutParams(dp(56), dp(56));
            skiLp.setMarginEnd(dp(13));
            skIcon.setLayoutParams(skiLp);
            shimmerBars.add(skIcon);

            LinearLayout skCol = new LinearLayout(this);
            skCol.setOrientation(LinearLayout.VERTICAL);
            skCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            View bar1 = new View(this);
            bar1.setBackground(roundBox(0xFFE2E8F0, 6, 0, 0));
            bar1.setLayoutParams(new LinearLayout.LayoutParams(dp(130), dp(14)));
            shimmerBars.add(bar1);

            View bar2 = new View(this);
            bar2.setBackground(roundBox(0xFFF1F5F9, 6, 0, 0));
            LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(dp(96), dp(11));
            b2Lp.topMargin = dp(8);
            bar2.setLayoutParams(b2Lp);
            shimmerBars.add(bar2);

            View bar3 = new View(this);
            bar3.setBackground(roundBox(0xFFE2E8F0, 6, 0, 0));
            LinearLayout.LayoutParams b3Lp = new LinearLayout.LayoutParams(dp(150), dp(10));
            b3Lp.topMargin = dp(7);
            bar3.setLayoutParams(b3Lp);
            shimmerBars.add(bar3);

            skCol.addView(bar1);
            skCol.addView(bar2);
            skCol.addView(bar3);

            View skPill = new View(this);
            skPill.setBackground(roundBox(0xFFE2E8F0, 10, 0, 0));
            skPill.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(30)));
            shimmerBars.add(skPill);

            skCard.addView(skIcon);
            skCard.addView(skCol);
            skCard.addView(skPill);
            gamesContainer.addView(skCard);
            gamesContainer.addView(space(10));
        }

        skeletonPulseAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
        skeletonPulseAnim.setDuration(1100L);
        skeletonPulseAnim.setRepeatCount(ValueAnimator.INFINITE);
        skeletonPulseAnim.setInterpolator(new LinearInterpolator());
        skeletonPulseAnim.addUpdateListener(anim -> {
            float phase = (Float) anim.getAnimatedValue();
            for (int k = 0; k < shimmerBars.size(); k++) {
                float wave = (float) (0.5f + 0.5f * Math.sin(phase - k * 0.45f));
                shimmerBars.get(k).setAlpha(0.36f + 0.56f * wave);
            }
        });
        skeletonPulseAnim.start();
    }

    private void renderGameCatalogCards() {
        stopCatalogSkeleton();
        updateCatalogFilterTabsUi();
        if (gamesContainer == null) return;
        StringBuilder sig = new StringBuilder();
        sig.append(libraryTabActive ? 'L' : 'S').append('|').append(currentGameQuery).append('|')
                .append(Guard.isAdminBuild() ? 'A' : 'U').append('|').append(getAppVersionCode()).append('|')
                .append(isBn() ? 'B' : 'E').append('|')
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-78,-81,104,79,32,9,-44,-58,-96,-117,98,72,54,1,-16,-3,-85,-109,-112,112}, 147), "")).append('|');
        for (GameEntry ge : catalogGames) {
            sig.append(ge.id).append(':').append(ge.minVer).append(':').append(ge.d7Bdt).append(',');
        }
        String newSig = sig.toString();
        if (newSig.equals(lastCatalogRenderSig) && gamesContainer.getChildCount() > 0) {
            return;
        }
        lastCatalogRenderSig = newSig;
        gamesContainer.removeAllViews();
        int shown = 0;
        for (final GameEntry g : catalogGames) {
            if (libraryTabActive && !isGameAllowedByLicense(g.id)) continue;
            if (!currentGameQuery.isEmpty()) {
                String hay = (g.title + " " + g.id + " " + g.subtitle).toLowerCase(Locale.US);
                if (!hay.contains(currentGameQuery)) continue;
            }
            LinearLayout card = createGameCardView(g, null, libraryTabActive);
            gamesContainer.addView(card);
            animateViewFadeSlideIn(card, 12, 240L, Math.min(shown, 6) * 45L);
            gamesContainer.addView(space(10));
            shown++;
        }
        if (shown == 0) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(18), dp(22), dp(18), dp(22));
            empty.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));

            TextView et = new TextView(this);
            et.setText(libraryTabActive
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,3,48,73,-80,-51,-22,-20,106,15,100,7,-95,-88,-92,-59,50,65,103,88,30,-69,-116,-69,-36,38,88,113,82,-11,-109,-44,82,113,22,64,14,-85,-85,107,-118,47,63,39,65,-126,-60,-27,-52,-95,64,25,118,29,-69,-68,-70,-33,31}, 115), com.pp.gossiphub.Guard.d(new byte[]{43,-21,-125,-113,-128,116,124,86,125,21,-11,-102,-108,-127,55,122,60,22,-31,-45,-93,-119}, 101))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,21,127,25,86,28,-67,-110,-71,-33,28,-106,53,82,-107,-46,-9,-40,111,8,127,12,-83,-65,105,-120,33,51,37,66,-77,-62,-25,-34,95,126,27,75,27,-67,-66,-72,-47,56,-107,52,85,-72,-47,-10,-47,110,11,95,11,-83,-74,-88,-63,56,-123,36,69,-83,-63,-26,-31,-98,58,35,59,92,-79,-40,-15,-55}, 66), com.pp.gossiphub.Guard.d(new byte[]{105,41,69,-47,-51,-82,-114,99,116,91,57,92,-36,-37,-76,-99,100,22,12,17,-25}, 39)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,41,37,66,-124,2,-95,-58,-41,126,27,98,27,-68,-105,-72,-48,17,-107,52,85,-121,-47,-9,-28,110,11,100,11,-83,-94,104,-121,32,50,36,68,-123,-63,-26,-15,94,125,26,113,26,-65,-122,-73,-48,6,84,116,109,-15,-106,-15,78,109,10,100,10,-81,-106,-89,-63,26,68,101,74,-31,-122,-128}, 104), com.pp.gossiphub.Guard.d(new byte[]{-12,-74,-40,80,87,56,17,-32,-110,-105,-97,122,64,41}, 186)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{66,68,32,28,-24,-116,43,76,-84,-56,-32,-31,101,2,86,2,-90,-89,31,-66,-37,11,91,125,126,-8,-111,-8,85,116,21,116,17,-73,-88,-82,-53,26,75,109,104,-24,-127,-18,69,100,5,71,1,-90,-70,-34,-5,-48,123,28,103,-40,-9,-112,-20,-108,52,53,49,86,-82,-50,-21,-46,107,12,121,8,-96,-95,-91,-62,51,-126,33,70,77,-2,-101,-30,-101,60,62,56,81,-82,-43,-13,-12,114,23,120,15,-87,-96,-84,-51,50,-119,40,65,-86,-59,-30,-35,98,7,95,63,88,-75,28,-69,-36,60,88,112,113,-11,-110,-58,-110,54,55,-17,14,-85,-71,-85,-51,2,72,97,71,37,-60,-27,-46,97,6,0,62,91,-67,-37,-4,-58,120,17,120,-43,-12,-107,-57,-111,54,31,46,74,-115,-53,-20,-63,104,2,98}, 17), com.pp.gossiphub.Guard.d(new byte[]{-37,-54,-72,-127,102,81,115,33,-27,-33,-67,-117,45,67,57,74,-3,-55,-73,-58,113,76,38,66,-54,-59,-58,-2,-97,105,79,46,22,-10,-105,-65,-101,52,91,55,16,-12,-54,-68,-51,120,68,106,27,-19,-61,-93,-128,105,3,35,65,-20,-10,-35,-72,-110,104,95,119}, 153))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,3,108,3,-91,-84,-96,-7,-47,-67,92,125,82,-7,-98,-23,-106,51,26,-13,18,-73,-106,-81,-56,50,76,108,117,-23,-113,-64,70,101,2,123,2,-89,-98,-33,-8,-51,124,28,87,25,-66,-83,118,-107,50,38,50,87,-96,-49,-23,-22,-84,75,108,79,-24,-128,-63,-123,34,53,34,70,-127,-1,-104,-11,92,123,28,92,24,-79,-109,-75,-46,63,82,119,78,47,-50,-21,-44,107,12,119,8,-95,-106,-91,-61,14,66,103,122,-33,-2,-101,-55,-101,61,52,56,81,-92,-43,-14,-52,114,22,79,15,-88,-109,-84,-51,58,-119,40,65,-109,-59,-30,-45,98,6,65,63,88,-75,-36,-2,-34}, 41), com.pp.gossiphub.Guard.d(new byte[]{24,25,-13,-119,-87,-119,105,81,44,6,-16,-127,-77,-70,-97,111,95,51,90,-14,-35,-82,-127,122,70,55,82,-2,-62,-17,-115,97,73,42,24,-87,-47,-88,-109,119,4,48,7,-32,-46,-36,-74,-35,122,82,54,13,-3,-59,-8}, 76)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-43,108,13,116,9,-82,-105,-90,-62,9,67,100,123,32,-1,-104,-56,-100,60,55,57,94,-91,-42,-13,-53,115,21,78,16,-87,-112,-83,-54,59,-118,41,78,-110,-58,-29,-44,99,5,64,0,89,-74}, 47), com.pp.gossiphub.Guard.d(new byte[]{104,38,12,-23,-43,-26,-74,97,66,48,2,-24}, 43)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{126,56,4,-8,-52,-24,7,-96,-125,-92,-60,5,65,102,73,30,-70,-67,-69,-36,49}, 45), com.pp.gossiphub.Guard.d(new byte[]{93,76,50,11,-24,-33,-7,-85,99,89,39,17}, 31)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
                empty.addView(bBrowse);
            }
            gamesContainer.addView(empty);
            animateViewFadeSlideIn(empty, 10, 220L, 0L);
        }
    }

    private boolean isUpdateRequired() {
        if (Guard.isAdminBuild()) return false;
        int myVer = getAppVersionCode();
        if (myVer < otaMinReqCode) return true;
        String localBid = Guard.getLocalBuildId(this);
        boolean bidMismatch = (myVer == otaLatestVerCode) && !otaLatestBuildId.isEmpty() && !localBid.isEmpty() && !otaLatestBuildId.equalsIgnoreCase(localBid);
        if (otaForceUpdate && (myVer < otaLatestVerCode || bidMismatch)) {
            return true;
        }
        for (GameEntry g : catalogGames) {
            if (g.enabled && myVer < g.minVer) return true;
        }
        return false;
    }

    private String getAppVersionName() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi != null && pi.versionName != null) return pi.versionName;
        } catch (Throwable ignored) {}
        return com.pp.gossiphub.Guard.d(new byte[]{-109,-17,-48}, 162);
    }

    private void showLockedGamePricingDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFCBD5E1, 1));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        applyGameLogo(iv, g);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        ivLp.setMarginEnd(dp(12));
        iv.setLayoutParams(ivLp);
        clipRounded(iv, 3);

        LinearLayout tc = new LinearLayout(this);
        tc.setOrientation(LinearLayout.VERTICAL);
        tc.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tt = new TextView(this);
        tt.setText(g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(16f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        TextView ts = new TextView(this);
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,34,44,77,-115,9,-88,-63,17,69,99,100,-30,-121,-18,-65,-39,26,92,125,74,57,-40,-15,-60,117,18,109,18,-73,-73,-81,-56,53,76,108,109,-23,-114,-17,-122,34,41,35,68,-71,0,-33,-8,-5,124,29,114,25,-66,-123,-74,-45,1,-109,50,87,-123,-49,-24,-35,108,13,116,-55,-24,-127,-18,-123,35,36,34,71,-121}, 111), com.pp.gossiphub.Guard.d(new byte[]{-36,-37,-76,-99,55,122,58,23,-8,-41,-75,-48,-19,-82,-17,76,-56,-62,-90,-121,116,67,101,5,-93,-14,-83,-127,-111}, 155))));
        ts.setTextColor(0xFFDC2626);
        ts.setTextSize(11.5f);
        ts.setTypeface(Typeface.DEFAULT_BOLD);
        tc.addView(tt);
        tc.addView(ts);
        hdr.addView(iv);
        hdr.addView(tc);
        box.addView(hdr);
        box.addView(space(12));

        // 3 Pricing Tiers Table
        LinearLayout prBox = new LinearLayout(this);
        prBox.setOrientation(LinearLayout.VERTICAL);
        prBox.setPadding(dp(10), dp(10), dp(10), dp(6));
        prBox.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFE2E8F0, 1));

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-45,62,-110,49,86,-87,-50,-21,-45,107,12,97,-56,47,17,101,32,-30,-37,-78,-55}, 85), com.pp.gossiphub.Guard.d(new byte[]{25,109,40,-22,-45,-70,-56,87,74,36,10}, 46))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,42,5,43,77,-81,8,-89,-64,35,68,101,93,-31,-122,-105,126,85,-81,-117,-6,-67,121,78,37,92}, 110), com.pp.gossiphub.Guard.d(new byte[]{18,112,127,58,-4,-59,-88,-38,73,84,54,24}, 33))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-45,96,57,0,61,90,-100,-38,-1,-45,119,16,74,20,-75,-116,-79,-42,8,78,107,66,43,2,5,1,-31,-61,-79,-115,110,71,104}, 35), com.pp.gossiphub.Guard.d(new byte[]{109,41,57,27,-23,-43,-74,-97,57,104,59,23,-5}, 33))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,24,86,115,98,-13,-108,-7,-112,41,17,-19,12,-83,-65,-87,-50,56,70,99,76,-29,-123,-64,-128,-39,54,-99,-12,-103,81,88,43,31,-74,-102,-12,-67,115,86,49,11,-82,-126,-20,-71,101,74,35,2,-14,-116}, 89), com.pp.gossiphub.Guard.d(new byte[]{-25,-79,-102,34,111,47,40,94,127,60,121,-38,80,86,36,2,-12,-38,-89,-46,80,69,59,1,-83,-25,-82,-109}, 165))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-114,-54,-18,-27,103,0,106,4,-91,-100,-95,-58,-34,126,27,114,27,-68,-122,-72,-47,62,-107,52,85,-121,-47,-10,-57,110,10,65,11,-84,-74,-88,-63,56,69,98,118,-30,-122,-51,-65,-40,2,-100,-13,-70,91,84,54,21,-2,-39,-68,-100,116,73,122,90,-92}, 205), com.pp.gossiphub.Guard.d(new byte[]{34,-17,-15,-54,-68,-97,111,26,24,28,-6,-33,-69,-44,59,114,19,28,-18,-51,-90,-127,100,68,44,17,-78,-110,-20}, 97))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-37,100,5,69,1,-90,-89,-34,-6,-5,123,28,113,24,-80,-69,-75,-46,43,-110,49,86,-102,-50,-22,-20,-85,74,111,110,-25,-128,-34,-124,36,37,-2,-64,31,-72,-78,-68,-35,12,89,126,95,-10,-109,-21,83,114,23,118,15,-88,-110,-84,-51,34}, 202), com.pp.gossiphub.Guard.d(new byte[]{14,2,-1,-55,-86,-114,112,8,15,7,-13,-63,-29,-87,100,89,0,126,60,-1,-49,-77,-113,121,67,51}, 79))));
        btnEnterKey.setTextColor(0xFF4F46E5);
        btnEnterKey.setTextSize(12f);
        btnEnterKey.setAllCaps(false);
        btnEnterKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnEnterKey.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnEnterKey.setBackground(roundBox(0xFFEEF2FF, 11, 0xFFC7D2FE, 1));
        attachPressAnim(btnEnterKey);
        btnEnterKey.setOnClickListener(v -> {
            dlg.dismiss();
            showLicenseDialog(g.id, null, false, false);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-3,-112,41,6,45,75,-122,-54,-17,-49,-89,70,99,113,-29,-124,-15,-128,-40,31,93,122,83}, 19), com.pp.gossiphub.Guard.d(new byte[]{98,44,48,13,-8}, 33)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnBuyAuto);
        box.addView(space(6));
        box.addView(btnEnterKey);
        box.addView(space(6));
        box.addView(btnBuyTg);
        box.addView(space(6));
        box.addView(btnClose);
        dlg.show();
        animatePopScaleIn(box);
    }

    private void addPriceTierRow(LinearLayout parent, CharSequence label, String usdTxt, String bdtTxt, int accent) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(10), dp(8), dp(10), dp(8));
        r.setBackground(roundBox(0xFFFFFFFF, 10, 0xFFE2E8F0, 1));

        TextView tl = new TextView(this);
        tl.setText(label);
        tl.setTextColor(0xFF0F172A);
        tl.setTextSize(12f);
        tl.setTypeface(Typeface.DEFAULT_BOLD);
        tl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tp = new TextView(this);
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{5,100,31,-94,-127}, 37) + bdtTxt);
        tp.setTextColor(accent);
        tp.setTextSize(12.5f);
        tp.setTypeface(Typeface.DEFAULT_BOLD);

        r.addView(tl);
        r.addView(tp);
        parent.addView(r);
        parent.addView(space(6));
    }

    private void onGameCardTapped(GameEntry g) {
        if (g == null) return;
        if (isUpdateRequired() || getAppVersionCode() < g.minVer) {
            checkPendingOtaPopups();
            return;
        }
        selectedGameId = g.id;
        selectedGameTitle = g.title;
        selectedGamePkg = g.pkg;
        selectedGameSub = g.subtitle;
        selectedGameMode = g.accessMode;
        selectedGameMinVer = g.minVer;
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-77,-85,-95,122,93,54,31,-58,-47,-77}, 130), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{52,-42,-10,-6,-92,90,123,7}, 122).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{50,-44,-12,-12,-86,88,121,1}, 124) : com.pp.gossiphub.Guard.d(new byte[]{70,124,29,37}, 20),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        populateDetailFeatures(g);
        populateDetailGuide(g);
        if (ivDetIcon != null) {
            applyGameLogo(ivDetIcon, g);
        }
        refreshDetailAccessState(g);
        refreshChecks();
        showGamePanel(true);
    }

    private void populateDetailFeatures(GameEntry g) {
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{-41,-85,-128,105,68,52,55,23,-23}, 165).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,117,73,38,15,-26,-42,-17,-120,-106,106}, 139).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-31,-55,-95,-80,-115,126,78,46,19,-22,-35,-91}, 130).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-40,-75,-108,54,101,55,12,-45,-46,-65,-104,126,72,96,46,-28,-54,-91,-102,75,85,51,12,-9,-58,-80}, 187).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-33,-87,-125,105,76,56,27,-4,-38,-74,-128}, 188).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{36,9,-24,-118,-82,-101,114,84,90,44,4,-24,-38,-67,-41,123,69,47,5,-32,-36,-65,-104,126,74,60}, 71).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{2,-8,-34,-91,-113,96}, 114).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{56,21,-12,-106,-89,-97,123,26,57,19,-4}, 91).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{45,26,-26,-63,-86,-118,103,77,54,14}, 73).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-89,-116,111,15,39,62,19,-8,-110,-65,-120,120,95,56,24,-15,-37,-92,-100}, 196).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{24,-17,-37,-87,-125,101,69,44}, 111).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,81,33,10,-93,-51,-78,-121,39,95,43,21}, 180).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-115,113,83,40,1,-22}, 174).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-86,-121,106,8,34,5,-18,-57,-17,-125,-115,127,71,37,85,-5,-48,-75}, 201).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{92,46,4,-18,-35,-82,-120,99,86,44,17,-11}, 44).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{117,90,57,93,-30,-44,-66,-120,123,68,34,69,-20,-37,-89,-108,114,11,34,2,-18,-51,-18,-69,-103}, 22).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-10,-44,-75,-97,125,72,45,15,-29,-33,-83,-107}, 146).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-56,-82,-113,121,6,52,3,-28,-118,-89,-117,119,69,77,112,25,-5}, 48).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,106,-18,-117,-45,-117,45,34,-24,7,-96,-80,-92,-60,29,65,103,88,30,-69,-108,-69,-36,33,-104,55,80,-122,20,-77,-44,33,80,105,123,-19,-117,-52,-118,47,55,-24,6,-93,-95,-93,-59,12,64,25,113,29,-70,-123,-70,-33,54,87,113,126,52,-45,-12,-10,112,9,102,13,-86,-73,-86,-50,15,71,96,112,-28,-124,-49,-127,38,0}, 177), com.pp.gossiphub.Guard.d(new byte[]{-50,-37,-71,-125,43,105,38,1,-23,-43,-27,-62,35,112,46,3,20,-5,-55,-81,-37,53,25,25,26,-5,-38,-12,-79,125,94,35,27}, 143))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,17,40,64,-117,-59,-30,-51,98,7,126,63,88,-83,-36,-4,-9,121,30,72,-42,-11,-110,-21,-110,54,61,47,72,-110,-52,-20,-19,105,14,91,-58,42,4,-93,-60,51,64,24,89,29,-70,-106,-70,-34,31,87,112,71,52,-45,-12,-35,112,9,112,13,-86,-84,-86,-49,34,71,96,91,-28,-123,-6,65,-88,-45,-56,-13,-36,-5,-99,-2,85,119,17,125,20,-76,-103,-79,-41,41,-121}, 107), com.pp.gossiphub.Guard.d(new byte[]{-19,-80,-99,105,78,121,43,-29,-41,-78,-111,51,29,113,60,-22,-40,-88,-128,43,104,48,24,-26,-43,-74,-60,43,110,55,78,95,-81,95,92,104,40,12,104,94}, 190))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-8,124,29,69,25,-65,-68,123,-107,50,24,50,87,-82,-49,-23,-14,108,13,116,9,-82,-105,102,-123,34,48,-30,1,-90,-89,-34,-6,-15,123,28,115,24,-79,-119,-75,-46,50,-110,49,86,-102,-50,-21,-60,107,13,68,8,-95,-71,-91,-61,14,66,103,80,31,-71,-74,-68,-35,40,-103,-16,-92,119,83,49,92,-44,-48,-93,-101,33,121,57,25,-24,-58,-31}, 63), com.pp.gossiphub.Guard.d(new byte[]{37,-10,-42,-82,-51,-71,119,79,57,91,-68,-103,-117,-121,115,80,48,83,-63,-44,-68,-118,109,89,35,25,-86,-127,-101,-122,96,64,107,37,-29,-46,-76,-16,-86,104,78,57,21,-80}, 100)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,53,47,72,-110,-52,-20,-31,-87,72,97,115,-27,-125,-36,-126,38,39,95,120,85,60,-37,-4,-22,-72,87,112,96,-12,-108,-33,-111,54,0,46,75,-78,-53,-20,-33,-88,71,96,73,-28,-124,-61,-127,38,39,94,122,113,-5,-100,-58,-104,49,8,53,82,-93}, 114), com.pp.gossiphub.Guard.d(new byte[]{-62,-41,-75,-113,-33,93,82,53,21,-23,-103,-2,-41,85,84,39,27,-78,-8,-66,-123,107,78,56,4,-8}, 131))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,16,85,114,91,-14,-105,-30,-113,40,18,44,77,-92,-55,-18,-40,102,3,91,3,-91,-90,-96,-7,-33,-67,92,125,81,-7,-97,-42,-106,50,43,51,85,-106,-48,-23,-36,-83,76,109,88,-23,-114,-46,70,101,2,80,-62,-31,-122,-109,-66,-38,29,91,124,65,-8,-112,-37,-107,50,44}, 88), com.pp.gossiphub.Guard.d(new byte[]{13,25,-6,-36,-71,-102,102,84,52,79,-56,-40,-87,-121,42,101,39,4,-19,-123,-30,-61,81,66,47,45,27,-67,-2,-76,-107,106,76}, 88))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,21,44,76,-121,-55,-18,-55,102,3,122,3,-92,-111,-96,-8,-13,125,26,68,-38,-7,-98,-27,-106,50,51,51,84,-68,-48,-24,-23,109,10,121,-54,-23,-114,-21,-122,35,26,35,68,-122,-64,-103,-12,-99,58,5,58,95,-96,23,126,57,-30,-99,-14,17,-73,-120,99,-115,43,12,42,78,-82,-57,-31,-61,-83,-125,-23,-63,-32,-71,-69,-67,-38,4,90,126,115,58,-42,-13,-43,115,21,92,16,-87,-98,-83,-54,53,74,111,111,-25,-128,-24}, 111), com.pp.gossiphub.Guard.d(new byte[]{-19,-80,-99,105,78,121,52,-14,-64,-80,-104,51,112,40,0,-18,-35,-66,-52,35,102,63,70,-89,-105,39,100,-112,19,113,80,86,-66,-106,-4,-70,111,77,55,90,-46,-57,-67,-123,119}, 190)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,65,3,-92,-66,-96,-8,-11,-67,92,125,84,-7,-98,-23,-106,51,51,51,84,-71,-48,-23,-48,109,10,123,-54,-23,-114,-46,-122,34,59,35,69,-122,-64,-103,-10,-99,58,3,-6,25,-66,-92,118,-107,50,47,50,86,-105,-49,-24,-61,108,13,114}, 134), com.pp.gossiphub.Guard.d(new byte[]{44,-7,-33,-91,-55,69,78,40,0,-10,-125,-127,-114,105,113,77,125,90,-69,-7,-85,-127,103,66,58,84,-44,-41,-68,-125}, 109))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,43,64,25,96,29,-70,-88,-70,-34,7,87,112,75,-12,-107,-30,81,112,9,118,13,-86,-107,-86,-49,56,71,97,104,-28,-123,-34,65,96,57,18,61,91,-102,-38,-1,-64,119,17,88,20,-75,-83,113,-112,41,61,-19,12,-83,-127,-87,-49,6,70,99,86,35,-62,-25,-52,-97,57,60,60,93,-94,-39,-1,-6,118,19,75}, 67), com.pp.gossiphub.Guard.d(new byte[]{6,26,-29,-42,-96,-47,67,90,60,10,-23,-117,-120,-122,103,84,50,69,-94,-125,-13,-52,84,126,78,125,62,-12,-43,-86,-116,55,119,57,24}, 86))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,66,-7,-97,-38,-106,51,26,51,84,-81,-48,-23,-34,109,11,70,10,-81,-73,103,-122,35,22,35,69,-122,-64,-103,-13,-99,59,60,58,95,-86,23,-74,-45,56,83,116,79,-16,-119,-55,-115,42,1,42,79,-74,-57,-32,-35,-92,-117,-114,-105,46,63,-34,-6,-37,-74,90,126,80,-9,-111,-13,-108,52,20,-8,-48,36,14,-83,-54,14,74,111,119,-25,-127,-50,73,99,4,94,0,88,-109,-35,-6,-44,122,31,102,23,-80,-97}, 188), com.pp.gossiphub.Guard.d(new byte[]{13,16,-3,-55,-82,-39,84,82,32,16,-8,-109,-112,-120,96,78,61,30,-84,-125,-122,-97,38,7,119,-121,4,48,-16,-47,48,54,30,118,92,-38,-49,-83,-105,58,98,52,4}, 94)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-120,-52,-19,-11,105,15,76,-58,-27,-126,-42,-126,38,63,95,121,122,-4,-99,-14,89,120,17,69,-43,-12,-107,-2,-111,55,46,46,75,-76,-53,-19,-28,104,1,89,5,-94,-99,-94,-57,48,-65,94,123,123,-5,-100,-15,-104,49,42,53,83,-108,-46,-9,-27,111,9,64,12,-83,-75,-87,-50,55}, 207), com.pp.gossiphub.Guard.d(new byte[]{55,-32,-64,-68,-46,82,95,38,0,-2,-116,-19,-54,75,71,40,21,-15,-63,-79,-111,33,105,81,52,24,-1,-49,-75,-117}, 118))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-28,97,6,23,62,91,-82,-37,-4,-58,120,17,120,21,-78,-116,-78,-41,15,79,105,106,-20,-115,-21,73,104,1,108,5,-94,-100,-94,-57,40,127,24,101,-36,52,26,-71,-34,37,86,115,74,-13,-108,-42,-112,41,3,45,74,-77,10,-87,-50,53,70,99,113}, 36), com.pp.gossiphub.Guard.d(new byte[]{63,-25,-61,-65,-53,37,9,4,14,-16,-64,-73,-61,64,78,47,44,10,-67,-102,-5,-74,118,91,60,86,-61,-43,-65,-121,116}, 111))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,106,17,-73,-94,-82,-53,34,75,108,87,-24,-127,-10,-123,35,46,34,71,-97,63,-34,-5,-60,123,29,84,24,-79,-87,-75,-45,20,82,119,108,47,-50,-21,-64,107,12,119,8,-95,-95,-91,-62,41,66,103,94,31,-72,-123,124,83,-42,-49,-10,-41,-10,-110,-13,94,114,22,120,15,-87,-122,-84,-52,44,-128,-24,-52,38,-59,-30,-26,98,7,95,63,89,-106,17,-69,-36,6,88,112,123,-11,-110,-4,-110,55,14,47,72,-89}, 148), com.pp.gossiphub.Guard.d(new byte[]{12,19,-4,-50,-81,-38,74,76,54,17,-16,-108,-111,-117,97,81,60,29,-83,-124,-121,-100,39,8,118,-124,5,55,-15,-41,49,9,31,117,93,-35,-50,-82,-106,53,99,55,5}, 95)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,108,-24,-127,-39,-123,35,40,-30,1,-90,-118,-34,-6,-29,123,29,94,24,-79,-98,-75,-46,43,-110,49,86,-100,14,-83,-54,23,74,110,111,-25,-128,-21,-124,37,26,-31,0,89,-103,-35,-6,-45,122,31,68,23,-79,-78,-76,-43,7,81,119,98,-18,-117,-45,-117,44,25}, 171), com.pp.gossiphub.Guard.d(new byte[]{-59,-42,-74,-114,32,92,81,52,18,-24,-102,-1,-40,80,83,56,7,-77,-5,-65,-102,106,77,57,3,-7}, 132))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,24,93,122,83,-6,-97,-22,-105,48,10,52,85,-68,-47,-10,-48,110,11,83,11,-83,-82,-88,-63,39,-123,36,69,-70,-63,-25,-46,-98,59,35,59,93,-108,-40,-15,-39,117,18,109,18,-73,-98,-81,-56,50,76,109,66,-23,-114,-7,70,101,2,111,2,-90,-95,-33,-8,-59,124,28,87,25,-66,-88,118,-107,50,32,-14,17,-74,-126,-82,-54,1,75,108,70,-24,-127,-8,-123,34,17,34,70,-127,63,-34,-5,-50,123,28,76}, 96), com.pp.gossiphub.Guard.d(new byte[]{-10,-80,-126,111,72,46,62,94,-33,-45,-76,-119,109,24,113,86,-39,-37,-80,-103,49,102,46,2,-8,-55}, 165))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-46,105,15,74,6,-93,-118,-93,-60,63,64,25,110,29,-69,-74,-70,-33,7,-105,54,83,-84,-45,-11,-4,112,9,81,13,-85,-84,-86,-49,20,-121,38,67,-88,-61,-28,-33,96,57,57,61,90,-79,-38,-1,-58,119,16,109,-44,59,126,39,94,-81,78,106,75,38,-54,-18,-64,103,1,110,4,-92,-124,104,64,84,-66,93,122,126,-6,-97,-57,-105,49,62,-7,19,-76,-82,-80,-56,3,77,106,68,-22,-113,-10,-121,32,15}, 44), com.pp.gossiphub.Guard.d(new byte[]{54,-23,-62,-80,-107,32,76,74,60,27,-2,-102,-101,-127,103,87,38,7,-77,-102,-99,-122,33,14,124,-114,11,57,-5,-35,55,15,101,79,-93,-29,-76,-108,-112,51,105,61,11}, 101)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-24,108,13,85,9,-81,-84,102,-123,34,54,34,70,-97,-1,-103,-38,-100,61,18,-7,24,-79,-91,117,-108,53,46,49,87,-120,-50,-21,-62,107,12,113,-56,-25,-128,-62,-124,37,10,33,70,99,-2,-102,-37,-101,60,44,56,80,-101,-43,-14,-20,114,23,96}, 47), com.pp.gossiphub.Guard.d(new byte[]{60,-23,-49,-75,-39,91,88,63,27,-25,-109,-12,-47,87,74,35,30,-84,-30,-92,-125,109,68,50,10,-10}, 125))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-23,110,11,100,11,-84,-101,-88,-63,57,69,98,77,-30,-121,-1,-65,-40,2,92,124,125,-7,-98,-10,86,117,18,92,18,-73,-104,-81,-56,51,76,109,90,-23,-113,-54,-122,35,56,35,68,-66,0,-33,-8,-47,124,28,91,25,-66,-113,-74,-46,25,83,116,110,48,-49,-24,-2,-84,75,108,68,-24,-128,-53,-123,34,12,34,71,-66,-1,-104,-17,-100,60,59,-7,24,-79,-124,-75,-46,6}, 49), com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-71,-119,125,64,120,53,-7,-38,-89,-121,50,23,112,35,-31,-50,-89,-53,92,72,36,18,-29}, 158))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-88,-49,-23,-32,108,13,100,9,-82,-103,-90,-61,52,67,101,108,-32,-71,-95,125,-100,61,41,57,95,-120,-42,-14,-13,115,20,124,-48,-17,-120,-31,-116,45,20,41,78,-128,-58,-29,-50,99,4,127,0,89,-90,29,116,55,-20,-105,-8,23,-79,-110,121,-109,53,25,48,72,-91,-51,-21,-51,-93,-119,-29,-57,-26,-125,-63,-125,36,62,32,120,117,48,-36,-3,-27,121,31,90,22,-77,-101,-77,-44,47,80,105,68}, 210), com.pp.gossiphub.Guard.d(new byte[]{-127,-100,113,93,58,77,-37,-54,-68,-116,40,101,63,21,-27,-48,-79,-63,40,83,72,115,92,-86,88,89,107,37,3,101,93,-77,-103,-15,-79,122,90,34,65,-33,-53,-71}, 210)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-120,-52,-19,-11,105,15,76,-58,-27,-126,-42,-126,38,63,95,121,122,-4,-99,-14,-103,62,15,-10,21,-78,-96,114,-111,54,51,46,74,-117,-53,-20,-57,104,1,126,-59,-28,-123,-59,-127,38,55,94,123,96,-5,-99,-34,-104,49,35,53,83,-98,-46,-9,-17,111,8,125}, 207), com.pp.gossiphub.Guard.d(new byte[]{-15,-70,-102,98,12,8,5,-32,-58,-76,-58,35,4,4,7,-20,-45,-97,-105,-109,118,94,57,13,-9,-59}, 176))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-26,98,6,77,63,88,-78,-36,-3,-60,121,30,121,22,-78,-65,115,93,-79,80,105,97,-19,-118,-29,-118,47,22,39,64,-75,-60,-28,-17,97,6,35,62,91,-93,27,-70,-33,52,87,113,116,-12,-107,-22,-111,55,34,46,75,-109,11,-86,-49,27,-121,38,67,-87,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-54,119,17,84,-44,-13,-108,-29,-112,41,59}, 37), com.pp.gossiphub.Guard.d(new byte[]{-15,-94,-125,98,12,100,74,-52,-58,-94,-108,98,93,99,32,-18,-49,-52,-86,-35,58,27,22,22,-5,-36,-10,-93,117,95,39,20}, 176))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,19,42,78,-123,-57,-32,-53,100,5,124,1,-90,-81,-34,-6,-15,123,28,70,-40,-9,-112,-19,-108,52,63,49,86,-112,-50,-22,-21,107,12,85,-56,-25,-128,-23,-124,37,28,33,70,120,-2,-101,-10,-101,60,7,56,81,-82,21,124,63,-28,-97,-16,15,-87,-118,97,-117,45,1,40,64,-83,-59,-29,-59,-85,-127,-21,-1,30,-69,-71,-69,-36,6,88,112,125,56,-44,-11,-19,113,23,66,14,-85,-125,-85,-52,55,72,97,76}, 109), com.pp.gossiphub.Guard.d(new byte[]{-14,-83,-66,-116,105,28,8,14,-8,-33,-78,-42,87,77,35,19,-30,-61,-17,-58,65,90,101,74,-72,74,71,117,55,17,115,75,-95,-117,-97,-97,-120,104,84,119,45,-7,-57}, 161)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,75,13,-86,-76,-86,-50,3,-121,38,67,-111,-61,-27,-2,96,56,57,61,90,-77,-38,-1,-64,-73,86,115,103,51,-46,-9,-20,111,9,74,12,-83,-124,-87,-50,63,-122,37,66,-124,-62,-25,-56,-97,56,33,60,92,-99,-39,-2,-30,118,18,89,19,-76,-82,-80,-55,62}, 144), com.pp.gossiphub.Guard.d(new byte[]{80,69,59,1,-83,-17,-92,-125,103,91,103,64,-91,-29,-90,-113,114,0,118,48,23,-7,-40,-82,-106,106}, 17))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,117,-7,-98,-1,-106,51,10,51,84,-95,-48,-24,-29,109,10,87,10,-81,-105,103,-122,35,8,35,69,-128,-64,-103,-26,-99,59,54,58,95,-121,23,-74,-45,7,-109,50,87,-67,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,54,67,101,96,32,-1,-104,-17,-100,61,47}, 188), com.pp.gossiphub.Guard.d(new byte[]{-18,-92,-116,122,64,63,69,-58,-52,-83,-110,116,63,24,125,48,-12,-39,-78,-40,65,87,57,1,-10}, 171))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,92,-29,-123,-52,-128,-39,48,93,122,69,-6,-97,-24,-105,49,56,52,85,-115,17,-80,-55,54,77,107,102,-22,-113,-41,-121,33,34,36,69,-98,1,-96,-7,-46,125,26,101,26,-65,-65,-73,-48,63,84,117,76,-15,-106,-9,78,-91,-32,-67,-60,41,-56,-32,-63,-88,68,100,74,-31,-121,-108,-66,-38,58,-110,-6,-46,56,-41,-16,-16,116,21,77,17,-73,-92,99,-115,42,52,42,78,-123,-57,-32,-54,100,5,124,1,-90,-75}, 166), com.pp.gossiphub.Guard.d(new byte[]{-37,-54,-89,-105,112,3,17,21,-31,-8,-37,-3,-66,98,74,56,11,-28,-106,-3,-72,101,28,113,65,109,46,94,-34,62,26,96,72,-84,-122,-124,-111,119,77,108,52,30,-18}, 136)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-40,-100,61,37,57,95,-100,22,-75,-46,6,82,118,111,-17,-119,-54,-116,45,2,41,78,-65,6,-91,-62,16,-126,33,70,99,-2,-102,-37,-101,60,23,56,81,-82,21,-76,-43,21,81,118,71,-18,-117,-48,-117,45,46,40,65,-109,-59,-29,-18,98,7,95,63,88,-83}, 31), com.pp.gossiphub.Guard.d(new byte[]{39,-16,-48,-84,-62,66,79,86,48,14,-68,-99,-6,-66,125,90,37,85,-35,-35,-72,-108,115,91,33,31}, 102))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-38,-98,59,41,59,93,-108,-40,-15,-50,117,18,108,18,-73,-84,-81,-55,10,76,109,66,41,7,103,-122,35,43,35,68,-87,-64,-103,-32,-99,58,11,58,94,-107,-41,-16,-23,116,21,109,-47,-16,-119,-30,-115,43,42,42,79,-80,-57,-31,-24,100,5,93,-63,-32,-71,-83,125,-100,61,23,57,95,-102,-42,-13,-37,115,20,111,16,-87,-100,-83,-53,10,-118,41,78,-75,-58,-29,-15}, 33), com.pp.gossiphub.Guard.d(new byte[]{-2,-88,-106,105,72,34,75,-91,-119,-115,-119,99,87,35,26,-94,-29,-81,-80,-115,105,28,125,90,-43,-41,-76,-99,53,98,50,30,-28,-43}, 177))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,9,48,72,-125,-51,-22,-59,106,15,118,7,-96,-107,-92,-60,15,65,102,64,-34,-3,-102,-29,-102,62,53,55,80,-118,-44,-12,-11,113,22,83,-50,-19,-118,-25,-118,47,22,39,64,-126,-60,-27,-56,97,6,1,62,91,-92,27,114,53,-18,-103,-10,21,-77,-108,127,-111,55,7,46,74,-89,-53,-19,-49,-95,-121,-19,-59,-28,-123,-57,-127,38,0,94,122,119,54,-38,-1,-25,119,17,88,20,-75,-99,-79,-42,49,78,107,70}, 115), com.pp.gossiphub.Guard.d(new byte[]{79,86,59,11,-20,-105,-123,-127,117,84,55,81,-46,-42,-66,-116,127,88,106,65,-60,-47,-24,-59,53,-63,-62,-14,-78,-86,-114,-12,-36,48,26,24,13,-29,-39,-8,-96,114,66}, 28)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,7,71,96,77,-28,-123,-4,-127,38,47,94,122,113,-5,-100,-59,-104,49,9,-7,-44,-13,-108,-60,-112,40,49,45,75,-116,-54,-17,-64,103,0,125,-60,-29,-124,-46,64,-97,56,40,60,93,-92,-39,-2,-49,118,18,89,19,-76,-82,-80,-55,32,-115,44,77,-106,-55,-17,-32,102,3,106,3,-92,-103,96,-65,-40,24,92,125,101,-7,-97,-36,86,117,18,84,18,-73,-104,-81,-56,17,76,108,109,-23,-114,-46,-122,34,41,35,68,-98}, 74), com.pp.gossiphub.Guard.d(new byte[]{22,3,-31,-37,-13,-73,127,85,61,9,-12,-128,-21,-87,102,65,41,21,-91,-126,-29,-95,116,83,75,49,16,-68,-4,-65,-108,107,23,31,27,-2,-42,-79,-123,127,93}, 87))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,88,31,-71,-80,-68,-35,52,89,126,73,-10,-109,-28,-109,53,60,48,73,-111,13,-84,-51,56,73,111,96,-26,-125,-23,-125,37,38,32,121,76,61,-36,-3,-42,121,30,105,22,-77,-77,-77,-44,59,80,105,80,-19,-118,-13,74,-95,-28,-79,-56,37,-60,-28,-59,-84,64,24,118,29,-69,-99,-70,-34,62,-105,54,83,-70,-45,-11,-4,112,9,97,13,-86,-107,-86,-49,29,71,97,104,-28,-123,-6,65,96,57,43,61,91,-106,-38,-1,-41,119,16,107,20,-75,-104,120}, 162), com.pp.gossiphub.Guard.d(new byte[]{-106,-119,98,80,53,64,51,-5,-53,-71,-105,58,123,33,7,-9,-58,-89,-45,58,125,38,65,-82,-100,46,107,-103,27,120,87,-90,-24,-91,-101,34,98,33,47,87}, 197))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{58,-45,-103,-103,-126,98,90,116,35,-2,-48,-87,-49,-18,-117,-33,75,106,15,112,7,-95,-88,-92,-59,40,65,102,96,30,-69,-99,123,-102,63,45,55,80,-67,-44,-12,-1,113,22,80,14,-86,-95,-85,-52,57,72,96,109,-27,-126,-15}, 123), com.pp.gossiphub.Guard.d(new byte[]{-110,-69,49,113,58,26,-30,-116,-101,-122,104,81,103,64,-91,-9,-77,-121,100,68,31,29,18,-14,-49,-88,-106,116}, 211)))
                };
            }
            for (CharSequence line : lines) {
                TextView tvF = new TextView(this);
                tvF.setText(line);
                tvF.setTextColor(0xFF334155);
                tvF.setTextSize(12f);
                tvF.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
                tvF.setPadding(0, dp(3), 0, dp(3));
                detailFeaturesList.addView(tvF);
            }
        }
    }

    private void populateDetailGuide(GameEntry g) {
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{68,58,23,-8,-41,-91,-104,102,90}, 54).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{79,36,7,-89,-38,-88,-123,110,65,55,76,-23,-55,-53}, 44).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-95,-119,97,112,77,62,14,-18,-45,-86,-99,101}, 194).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{43,8,-21,-117,-106,-126,123,102,33,50,23,-13,-37,-11,-71,113,89,56,5,-42,-58,-90,-101,98,85,61}, 72).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{31,-23,-61,-87,-116,120,91,60,26,-10,-64}, 124).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-43,-82,-123,97,81,33,11,-27,-47,-88,-64,110,94,50,26,-3,-57,-86,-113,107,65,49}, 60).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-48,-42,-80,-105,125,86}, 160).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{86,59,30,-68,-63,-71,-127,32,71,45,6}, 53).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{51,4,-12,-45,-68,-100,117,95,56,0}, 87).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-4,-37,-76,-99,57,82,39,21,-12,-35,-65,-108,96,89,35}, 31).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{82,37,21,-25,-55,-81,-77,-102}, 37).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-2,-45,-74,-44,120,86,51,88,-12,-51,-66,-36,102,92,60}, 157).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{2,-14,-2,-60,-92,-99,114,87}, 97).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{119,92,63,95,-9,-50,-93,-120,34,72,56,8,-14,-34,-24,-124,109,78}, 20).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{-15,-59,-47,-71,-120,117,85,60,11,-9,-60,-94}, 129).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,32,10,-32,-54,-71,-126,100,7,46,21,-23,-42,-80,-51,100,64,44,51,80,-7,-37}, 212).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{31,-1,-36,-88,-124,115,84,48,26,-28,-44,-94}, 123).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-102,120,89,43,84,-22,-35,-74,-40,113,93,37,23,-29,-98,-85,-119}, 130).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,65,-20,-116,-57,-119,46,8,38,67,-88,-61,-28,-40,96,57,0,61,90,-85,-38,-2,-1,119,16,101,-44,-13,-108,-7,-112,41,17,45,75,-108,-54,-17,-58}, 175), com.pp.gossiphub.Guard.d(new byte[]{63,-7,-62,-12,-121,125,17,5,28,-21}, 119))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,126,-42,55,17,25,21,-26,-36,-78,-104,47,124,34,15,-32,-49,-67,-56,79,79,49,68,-88,-126,-114,-112,-102,112,29,12,26,-12,-36,-76,-48,54,-43,-14,-23,114,23,110,15,-88,-121,-84,-51,56,73,111,96,38,-59,-30,-12,98,6,71,63,88,-77,-36,-4,-3,121,30,103,-42,-11,-110,-64,-110,55,26,47,72,-67,12,27,58,-87,72,97,74,-27,-126,-3,-126,39,12,95,120,79,60,-37,-4,-29,120,17,100,21,-77,-76,114,-111,54,41,46,75,-76,-53,-20,-59,104,0,65,-59,-28,-123,-47,65,96,57,59,61,90,-124,-38,-2,-13,-70,86,115,76,-13,-108,-18,-112,41,55,45,75,-122,-54,-17,-3,-89,70,99,93,-29,-124,-19,-128,-40,25,93,121,95,16}, 155) +
                        com.pp.gossiphub.Guard.d(new byte[]{40,64,-82,11,100,32,-19,-56,-82,-84,-34,-3,-102,-9,-102,63,6,-9,-92,122,87,56,23,-27,-61,-17,14,-85,-115,-85,-51,4,72,97,86,-27,-126,-23,-126,39,1,95,120,67,-4,-99,-45,-103,62,31,-10,21,-78,-106,-78,-42,23,79,104,120,-20,-116,-51,73,104,1,106,5,-93,-92,-94,-57,27,127,25,90,-36,-5,-100,-34,-104,49,44,53,83,-98,-46,-9,-21,111,8,115,12,-83,-124,-87,-50,35,70,98,111,35,-62,-25,-40,-97,56,63,60,93,-116,-39,-1,-6,118,19,123,19,-76,-113,112,-113,40,11,44,77,-75,-55,-17,-8,102,2,67,-61,67,81,48,51,7,-67,92,125,86,-7,-98,-23,86,-39,-37,-80,-103,49,102,46,2,-8,-55,-21,10,-81,-114,-89,-64,58,68,101,74,-31,-123,-101,84}, 200) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,112,-42,55,17,6,0,-14,-43,-76,-41,47,-50,-21,-23,107,12,99,8,-95,-112,-91,-62,43,-126,33,70,89,-2,-101,-29,-101,61,38,56,80,-111,21,-76,-43,58,81,118,81,46,-51,-22,-3,106,14,79,7,-96,-105,-92,-60,5,65,102,88,-34,-3,-102,-50,-102,63,6,55,80,-116,-44,-12,-1,113,22,90,14,-86,-95,-85,-52,62,72,97,89,-27,-126,-25,66,97,6,7,62,90,-111,-37,-4,-26,120,16,81,21,-78,-81,114,89,112,9,96,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-41,-127,39,18,94,123,68,59,-38,-2,-48,119,17,126,20,-76,-108,120,80,111,8,75,12,-83,-126,-87,-50,53,70,99,113,35,-62,-25,-11,-97,56,13,60,92,-101,-39,-2,-33,-73}, 155),
                        com.pp.gossiphub.Guard.d(new byte[]{5,125,82,-59,-47,-65,-50,42,96,42,31,-25,-53,-81,-58,87,75,32,9,-28,-44,-97,-106,-108,104,27,113,89,-41,-57,-77,-101,52,99,51,31,-11,-61,-23,-51,-18,-85,-34,73,-8,-58,-88,-128,104,3,35,20,-12,-16,-109,-82,-123,117,89,42,88,-32,-33,-95,-100,51,70,57,21,-81,-55,-84,-127,110,4,67}, 52) +
                        com.pp.gossiphub.Guard.d(new byte[]{26,105,70,-43,-51,-96,-119,33,99,80,55,19,-17,-101,-75,-117,56,101,57,22,-1,-42,-90,-126,48,73,60,2,-31,-117,-82,-101,103,87,34,10,-13,-51,-18,-63,101,113,74,56,14,-69,-52,-72,-108,98,83,117,21,-3,-42,-15,-124,110,94,109,45,-5,-38,-91,-111,39,73,55,68,-49,-51,-94,-117,-33,72,92,48,14,-1,-105,-46}, 40) +
                        com.pp.gossiphub.Guard.d(new byte[]{18,110,127,45,-8,-48,-66,-103,109,24,112,37,-31,-43,-76,-105,54,16,38,0,-83,-56,-71,-123,121,76,40,17,-21,-124,-73,-115,33,66,70,46,28,-17,-56,-6,-118,108,86,49,16,-25,-109,-79,-99,117,78,32,1,-11,-117,-30,-100,120,7,50,10,-92,-50,-93,-103,32,83,72,115,92,-87,-113,-23,-47,54}, 33)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{107,13,110,-58,39,1,9,5,-10,-52,-94,-120,-33,93,85,61,20,-23,-103,-101,-123,99,92,39,22,-32,-111,-5,-49,65,93,41,5,-86,-7,-87,-119,99,73,99,67,98,7,90,63,88,-93,-36,-3,-48,121,30,101,22,-78,-77,115,-110,55,39,47,73,-118,-52,-19,-60,105,15,64,6,-93,-108,99,-126,39,51,95,120,87,-4,-99,-22,89,-56,-25,-10,21,-78,-97,-78,-41,46,79,104,65,-20,-115,-8,73,104,1,92,5,-94,-111,-94,-58,7,-65,94,123,122,-5,-100,-31,-104,49,26,53,83,-108,18,-79,-42,28,-114,45,74,-114,-54,-17,-9,103,1,78,-55,-29,-124,-7,-128,-39,33,93,122,98,-6,-98,-43,-105,48,32,-12,19,-76,-120,-80,-55,34,77,107,108,-22,-116,-20,109}, 139) +
                        com.pp.gossiphub.Guard.d(new byte[]{117,19,123,-36,49,115,32,7,-29,-33,-21,-59,41,110,50,3,-23,-124,-20,-62,67,79,80,45,9,-68,91,124,85,-8,-112,-47,-107,50,40,50,86,-105,15,-82,-53,11,75,108,115,-24,-128,-53,-123,34,56,34,71,-66,-1,-104,-13,-100,61,30,57,95,-100,22,-75,-46,43,82,119,114,-17,-120,-37,-116,44,39,41,78,-88,-58,-29,-38,-93,66,103,82,31,-72,-126,-68,-35,12,89,127,112,54,116,36,3,-2,-56,-16,15,-88,-88,-84,-51,47,73,110,75,-26,-125,-6,67,-91,-29,-81,-80,-115,105,28,26,22,-11,-97,-9,22,-77,-110,-77,-44,46,80,105,70,-19,-119,-17,96}, 149) +
                        com.pp.gossiphub.Guard.d(new byte[]{54,82,-67,29,114,86,-36,-54,-72,-120,96,12,106,-119,46,34,38,67,-82,-61,-28,-41,96,57,22,-3,28,-67,-100,-71,-34,40,86,114,107,-13,-107,-42,80,111,8,127,12,-84,-83,-87,-50,42,70,98,99,-29,-124,-13,64,-97,56,59,60,93,-78,-39,-2,-59,118,19,65,-45,-14,-105,-59,-113,40,29,44,76,-117,-55,-18,-49,-90,69,98,108,-30,-121,-20,-65,-40,31,-100,-4,-69,108,76,56,91,-47,-58,-70,-124,116,23,111,-114,43,0,43,77,-124,-56,-31,-55,101,2,111,2,-89,-103,-33,-8,-61,124,29,106,-39,-8,-111,-61,-107,50,3,50,86,-111,-49,-24,-59,-83}, 214),
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-115,-30,-75,97,111,30,122,48,-6,-49,-73,-101,127,22,22,28,-14,-35,-94,-48,76,92,56,5,-8,-49,-69,-56,44,6,10,20,-26,-52,-31,-80,-98,112,88,48,92,-70,91,88,99,54,84,33,7,-3,-100,-93,-106,96,78,63,75,-21,-36,-68,-120,107,68,48,10,-31,-64,-84,-77,-121,51,54}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{-32,-33,48,127,39,14,-25,-117,-119,-122,97,73,53,69,-85,-125,-124,-108,101,115,30,114,92,-39,-43,-74,-117,99,22,60,26,-77,-42,-93,-97,127,74,34,27,-27,-118,-88,-122,99,6,49,5,-13,-126,-128,-112,-113,114,68,124,20,-24,-103,-102,-104,121,70,32,83,-45,-35,-68,-63,4}, 210) +
                        com.pp.gossiphub.Guard.d(new byte[]{26,102,71,-45,-42,-95,-61,37,109,37,41,27,-15,-101,-5,-100,118,74,119,58,-16,-62,-74,-98,49,114,54,30,-20,-33,-72,-54,33,101,38,30,-91,-24,-75,-52,33,17,15,110,84,-68,-99,-6,-115,119,80,49,25,-15,-109,-109,-124,100,64,99,41,-2,-62,-68,-116,41}, 41)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-54,-94,-117,-19,-91,105,82,40,6,-20,-125,-127,-109,121,111,74,50,92,-42,-45,-73,-99,101,22,1,13,-16,-35,-66,-98,47,5,109,35,-5,-49,-89,-56,87,71,43,1,-17,-123,-31,0,89,-124,-35,-6,-59,122,31,114,23,-80,-121,-76,-44,21,-111,48,73,-103,-51,-21,-20,106,15,102,7,-95,-94,-92,-59,50,-127,32,121,109,-3,-102,-15,-102,63,8,-9,22,-77,-104,-77,-44,47,80,105,66,-19,-118,-7,74,105,14,65,6,-93,-100,-93,-60,45,64,24,89,-35,-4,-99,-55,89,120,17,83,21,-78,-84,-78,-42,27,-126,46,75,-76,-53,-20,-42,104,1,95,5,-93,-82,-94,-57,21,-65,94,123,69,-5,-100,-11,-104,48,49,53,81,-73,56}, 47) +
                        com.pp.gossiphub.Guard.d(new byte[]{44,76,-94,7,104,36,-23,-52,-86,-112,34,14,96,12,11,-17,-37,-66,-38,54,24,16,19,-8,-57,-13,18,-73,-100,-81,-55,10,76,109,113,-23,-113,-64,70,101,2,68,2,-89,-70,-33,-7,-16,124,29,65,25,-66,-119,-74,-45,58,83,116,85,-16,-120,-59,77,108,13,114,9,-82,-91,-90,-61,18,67,101,108,-32,-71,-111,-67,-38,37,-102,57,94,-79,-42,-13,-53,115,21,78,16,-88,-87,109,45,-5,-38,-91,-111,39,-58,-29,-56,99,4,127,-64,-77,113,94,55,91,-52,-40,-76,-126,115,21,-76,-43,52,81,118,80,-18,-117,-28,-117,47,13,-62}, 204) +
                        com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-53,-81,-128,-104,-110,-104,106,94,54,94,-72,87,112,83,-12,-107,-19,-111,55,48,46,74,-117,11,-86,-49,58,71,97,98,-28,-123,-17,-127,39,24,94,123,78,59,-38,-1,-2,119,16,125,20,-75,-128,-79,-42,26,-114,-27,12,-83,-124,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,11,93,123,118,-6,-97,-32,87,118,18,124,19,-75,-105,-80,-56,40,-124,-20,11,-84,-70,104,64,-57,-48,-80,-116,47,117,33,47,89,-67,92,125,66,-7,-97,-38,-106,51,30,51,84,-82,-48,-23,-49,-83,76,109,127,-23,-114,-17,-122,34,41,35,68,-98,-64,-104,-45,-99,58,11,58,94,-109,-41,-16,-57,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,6}, 36),
                        com.pp.gossiphub.Guard.d(new byte[]{-94,-100,-15,-92,110,94,109,75,-57,-53,-68,-122,100,78,101,39,-15,-37,-79,-108,-112,62,112,53,21,-1,-53,-8,-93,111,86,59,28,-4,-111,-5,-49,65,93,41,5,-86,-7,-87,-119,99,73,99,67,-10,-50,-32,-66,-117,105,83,118,25,-10,-42,-71,-109,118,64,125,120}, 147) +
                        com.pp.gossiphub.Guard.d(new byte[]{-108,-21,-60,83,75,34,11,95,-35,-46,-75,-107,105,25,119,87,-59,-64,-90,-108,119,17,127,79,-55,-56,-95,-104,42,64,38,71,-30,-41,-85,-109,102,78,55,49,94,-4,-46,-65,-38,109,89,39,86,-44,-60,-93,-98,104,16,32,28,-83,-32,-92,-119,98,8,17,7,-23,-47,-90,-52,11}, 166) +
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-114,-97,-117,-114,121,27,125,53,-3,-63,-77,-103,51,19,52,30,-30,-113,-126,-120,122,78,38,73,-54,-34,-74,-124,119,80,98,73,-51,-2,-58,-3,-80,109,20,121,74,-89,-122,-4,-44,53,18,2,0,-22,-53,-87,-52,88,79,37,13,-28,-46,-86,-106,34}, 129)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{91,125,94,54,23,113,57,-11,-58,-68,-110,120,15,30,4,-30,-117,-128,-120,101,7,109,69,-53,-45,-89,-113,32,79,95,51,25,-9,-99,-7,24,-79,-84,-75,-46,45,82,119,90,-17,-120,-1,-116,44,45,-23,8,-95,-79,-91,-61,4,66,103,78,31,-71,-70,-68,-35,42,-103,56,81,-123,-43,-14,-39,114,23,96,-49,-18,-117,-32,-117,44,23,40,65,-86,-59,-30,-47,-94,65,102,89,30,-69,-124,-69,-36,53,88,112,113,53,-44,-11,-31,-79,80,105,107,-19,-118,-44,-118,46,35,-22,6,-93,-100,-93,-60,62,64,25,71,29,-69,-74,-70,-33,13,-105,54,83,-83,-45,-12,-35,112,8,73,13,-87,-113,64}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-52,-83,-126,-126,-113,-106,112,78,124,84,-70,-23,-79,-103,101,21,123,83,-48,-34,-65,-100,122,72,62,24,-86,73,110,75,-26,-126,-61,-125,36,58,32,120,121,61,-36,-3,-3,121,30,77,22,-78,-71,-77,-44,10,80,105,80,-19,-118,-27,-118,47,12,39,65,-114,4,-93,-60,57,64,25,92,29,-70,-83,-70,-34,21,87,112,90,-12,-107,-20,81,112,9,104,13,-86,-108,-86,-50,23,71,97,98,36,98,50,17,-20,-26,-98,61,90,-73,-38,-1,-58,-73,-6,-70,-105,120,18,7,17,-29,-37,-88,-52,-21,-116,-17,-120,33,25,37,66,-85,-62,-28,-60,117}, 38) +
                        com.pp.gossiphub.Guard.d(new byte[]{122,30,113,-39,54,18,7,7,-13,-42,-75,-56,46,-51,-22,-51,106,15,119,7,-95,-70,-92,-60,5,-127,32,121,70,-3,-101,-42,-102,63,39,55,81,-110,-44,-11,-18,-79,80,105,104,-19,-118,-29,-118,47,26,39,64,-112,4,107,-126,39,14,95,121,112,-4,-99,-11,-103,62,9,54,83,-127,-45,-11,-4,112,9,118,-51,-20,-116,-30,-119,47,12,38,66,-94,10,98,-127,38,12,-98,-6,-67,110,78,54,85,-61,-41,-91,-45,51,-46,-9,-56,111,9,64,12,-83,-128,-87,-50,56,70,99,69,35,-62,-25,-11,-97,56,21,60,92,-105,-39,-2,-24,118,18,89,19,-76,-127,-80,-56,5,77,106,89,42,-55,-18,-14,102,3,116,3,-91,-96,-96,-7,-42,-68}, 154),
                        com.pp.gossiphub.Guard.d(new byte[]{9,121,86,-63,-43,-93,-46,54,124,46,27,-29,-49,-93,-54,89,65,41,70,-49,-59,-82,-62,42,0,112,46,24,-14,-101,-118,-104,118,82,58,82,-76,-57,-67,-47,113,90,58,2,-95,-56,-91,-121,102,66,37,17,-86,-87}, 56) +
                        com.pp.gossiphub.Guard.d(new byte[]{23,106,67,-46,-56,-93,-76,-34,94,83,50,20,-22,-104,-8,-42,69,93,61,1,-79,-97,-17,-84,98,67,56,30,-20,-38,-76,-58,108,74,99,6,-13,-49,-49,-70,-110,107,85,122,24,-10,-45,-10,-127,117,67,114,48,-32,-33,-94,-108,44,68,56,73,-60,-56,-91,-114,36,117,35,13,-11,-6,-112,-41}, 37) +
                        com.pp.gossiphub.Guard.d(new byte[]{29,99,76,-34,-39,-84,-56,32,117,49,5,-28,-57,-26,-64,-103,113,79,124,40,-18,-40,-65,-110,54,119,45,3,-13,-62,-93,-49,38,96,45,19,-86,-27,-66,-55,38,23,113,83,-85,-127,-26,-1,-65,104,72,52,87,-51,-39,-89,-42,70,68,54,23,-11,-111}, 46)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{107,13,110,-58,39,1,9,5,-10,-52,-94,-120,-33,90,79,61,28,-11,-41,-8,-77,121,66,58,83,-71,-111,-97,-97,107,67,108,59,-21,-57,-83,-117,33,5,-92,-59,24,65,102,97,30,-69,-106,-69,-36,43,88,112,113,53,-44,-11,-27,113,23,72,14,-85,-126,-85,-51,14,72,97,86,37,-60,-27,-15,97,6,21,62,91,-84,27,-70,-33,52,87,112,75,-12,-107,-2,-111,54,29,-18,13,-86,-83,-86,-49,48,71,96,73,-28,-124,-59,65,96,57,45,-3,28,-67,-65,-71,-34,8,86,114,127,62,-46,-9,-56,111,8,114,12,-83,-77,-87,-49,10,70,99,113,35,-62,-25,-39,-97,56,17,60,92,-99,-39,-3,-45,-100}, 139) +
                        com.pp.gossiphub.Guard.d(new byte[]{126,26,116,-43,58,122,55,30,-8,-58,-12,-36,50,98,36,14,-29,-60,-94,-118,42,6,104,32,-29,-56,-73,-61,-30,-121,-20,-65,-39,26,92,125,97,-7,-97,-48,86,117,18,84,18,-73,-86,-81,-55,0,76,109,113,-23,-114,-7,-122,35,10,35,68,-91,-64,-104,-43,93,124,29,98,25,-66,-75,-74,-45,2,83,117,124,-16,-119,-31,-115,42,21,-22,9,-82,-127,-90,-61,59,67,101,126,-32,-72,-71,125,61,-21,-54,-75,-127,55,-42,-13,-40,115,20,111,-48,67,65,46,7,-85,-4,-88,-124,114,67,101,-124,37,4,33,70,64,-2,-101,-12,-101,63,29,-46}, 158) +
                        com.pp.gossiphub.Guard.d(new byte[]{-108,52,27,-1,-48,40,125,57,13,-20,-49,-18,-56,-25,-128,-29,-124,37,29,33,71,96,-2,-102,-37,91,122,31,96,23,-79,-72,-76,-43,13,81,119,104,-18,-117,-48,75,106,15,78,7,-96,-115,-92,-59,48,65,102,74,-34,53,-36,-3,-44,121,31,90,22,-77,-101,-77,-44,47,80,105,123,-19,-117,-58,-118,47,16,-25,6,-94,-116,-93,-59,42,64,24,120,-44,60,-37,-4,-22,-72,-112,-105,-128,96,92,127,37,-15,-33,-23,-51,-20,-115,-14,-119,47,42,38,67,-82,-61,-28,-34,96,57,31,-3,28,-67,-81,-71,-34,63,86,114,121,-13,-108,-50,-112,40,35,45,74,-69,-54,-18,-29,103,0,119,-60,-29,-124,-44,-128,-39,46,93,123,122,-6,-97,-16,86}, 116),
                        com.pp.gossiphub.Guard.d(new byte[]{88,-90,-121,-110,-124,116,3,101,45,-31,-22,-48,-66,-108,59,126,43,25,-16,-39,-69,-44,87,93,38,30,-81,-123,-19,-93,123,79,39,72,-41,-57,-85,-127,111,5,97,20,16,-66,-36,-87,-113,117,20,59,24,-8,-37,-79,-112,102,31,90}, 105) +
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-51,34,113,41,60,21,-67,-1,-76,-109,119,75,119,89,-75,-25,-89,-109,124,89,33,15,-83,-125,-21,-83,108,69,52,70,-20,-54,-29,-122,115,79,79,58,18,-21,-43,-6,-104,118,83,118,1,-11,-61,-14,-80,96,95,34,20,-84,-60,-72,-55,68,72,37,14,-92,-11,-93,-115,117,122,16,87}, 196) +
                        com.pp.gossiphub.Guard.d(new byte[]{69,-69,-108,-122,-127,116,16,104,61,-7,-51,-84,-113,46,8,33,9,-9,-124,-112,-106,96,71,90,126,63,-27,-53,-69,-118,107,23,126,56,-11,-53,-14,-67,102,1,110,95,-71,-101,-29,-55,46,7,7,16,-16,-52,-17,-75,97,111,30,14,12,-2,-33,-67,-39}, 118)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-90,-62,35,-115,-30,-58,76,126,75,51,31,-13,-102,-114,-103,97,83,61,27,-1,-42,-21,-68,110,93,57,76,-40,-34,-88,-122,99,6,110,68,-52,-46,-92,-114,-33,78,92,50,30,-10,-98,-8,23,-80,-81,-76,-43,44,81,118,69,-18,-117,-2,-117,45,46,-24,7,-96,-78,-92,-60,5,65,102,113,30,-70,-69,-69,-36,41,-104,55,80,-122,-44,-11,-40,113,22,127,-50,-19,-118,-25,-118,47,22,39,64,-87,-60,-27,-48,-95,64,25,88,29,-70,-125,-70,-33,52,87,113,114,52,-45,-12,-30,-80,79,104,104,-20,-115,-43,-119,47,44,-21,5,-94,-101,-94,-57,63,127,24,68,28,-68,-73,-71,-34,2,-106,53,82,-86,-46,-9,-36,111,9,74,12,-82,-114,67}, 70) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,104,70,35,12,8,5,-32,-58,-76,-58,42,4,6,12,-28,-46,-40,-89,-35,51,27,29,28,-11,-60,-10,21,-78,-97,-78,-42,23,79,104,118,-20,-116,-51,73,104,1,65,5,-94,-71,-94,-58,13,127,24,70,28,-67,-124,-71,-34,57,86,115,80,-13,-107,-38,80,111,8,117,12,-83,-88,-87,-50,17,70,98,105,-29,-124,-18,-128,-39,32,-99,60,93,-68,-39,-2,-56,118,18,75,19,-75,-74,112,46,-2,-35,-96,-110,42,-55,-18,-53,102,3,122,-61,78,78,35,52,94,-53,-35,-73,-113,124,24,-73,-48,51,84,117,77,-15,-106,-25,-114,40,8,-63}, 176) +
                        com.pp.gossiphub.Guard.d(new byte[]{65,103,118,-48,61,27,12,27,-17,-35,-16,-42,-11,-110,-11,-110,55,15,47,73,-110,-52,-20,-19,-87,72,97,117,-27,-125,-36,-126,38,39,95,120,80,60,-37,-4,-1,120,17,126,21,-78,-127,-78,-41,5,-113,-26,13,-86,-123,-86,-50,5,71,96,74,-28,-123,-4,-127,38,10,94,122,113,-5,-100,-31,88,119,17,125,20,-76,-103,-79,-41,41,-121,-19,12,-83,-71,105,79,-58,-45,-79,-117,46,118,32,16,88,-66,93,122,67,-6,-98,-43,-105,48,31,52,85,-83,-47,-10,-50,-82,77,106,126,-22,-113,-32,-121,33,40,36,69,-99,-63,-25,-46,-98,59,12,59,93,-110,-40,-15,-60,-75,84,117,103,-15,-106,-1,-114,42,45,43,76,-95,9}, 161),
                        com.pp.gossiphub.Guard.d(new byte[]{18,108,65,-44,-2,-50,-3,-37,87,91,44,22,-12,-34,-11,-93,114,68,52,24,-32,-62,-87,-42,71,75,58,28,-89,-11,-79,-123,109,70,97,75,95,-47,-51,-71,-107,58,105,57,25,-13,-39,-13,-45,102,94,112,14,-5,-39,-93,-58,105,70,38,9,-29,-58,-80,-51,8}, 35) +
                        com.pp.gossiphub.Guard.d(new byte[]{42,25,118,37,-3,-48,-71,-47,83,64,39,3,-1,-117,-27,-55,77,73,35,23,-29,-38,-30,-50,32,88,91,48,15,-69,-45,-73,-40,115,68,58,4,-9,-35,-90,-98,47,79,35,8,-85,-34,-88,-104,39,103,53,20,-17,-37,-31,-113,-115,62,113,51,24,-15,-103,-114,-106,122,64,49,93,-104}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{93,-93,-116,-98,-103,108,8,96,49,-28,-46,-90,-59,33,70,80,44,93,-53,-38,-84,-100,56,117,47,5,-11,-64,-95,-47,56,98,47,21,-84,-25,-68,-57,40,21,115,85,-83,-125,-28,-63,65,106,74,50,81,-49,-37,-87,-40,68,70,48,17,-9,-109}, 110)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-82,-54,43,-123,-22,-50,68,70,51,11,-25,-53,-30,-94,114,126,68,36,92,-38,-45,-76,-40,60,22,26,4,-10,-36,-15,-96,110,64,40,0,-84,-118,41,78,-99,-58,-29,-38,99,4,107,0,89,-84,-35,-5,-4,-70,89,126,96,-10,-110,-45,-109,52,31,48,72,-119,-51,-22,-37,-86,73,110,116,-26,-125,-18,-125,36,17,-32,63,88,-79,-36,-3,-60,121,30,123,22,-77,-122,115,-110,55,54,47,72,-75,-52,-19,-58,105,15,64,-58,-27,-126,-48,66,97,6,58,62,91,-125,-37,-3,-14,-75,87,112,77,-12,-107,-19,-111,54,54,46,74,-127,-53,-20,-4,-88,71,96,92,-28,-123,-18,-127,39,24,94,120,88,17}, 78) +
                        com.pp.gossiphub.Guard.d(new byte[]{-41,-15,-35,-70,-109,-111,-98,121,65,61,77,-93,-117,-117,-124,101,72,102,74,-92,-28,-89,-116,115,63,-34,-5,-48,123,29,94,24,-79,-83,-75,-45,20,-110,49,86,-120,-50,-21,-10,107,13,68,8,-95,-67,-91,-62,61,66,103,78,31,-72,-103,-68,-36,17,-103,56,81,-82,-43,-14,-15,114,23,70,15,-87,-96,-84,-51,37,73,110,89,38,-59,-30,-59,98,7,127,63,89,-126,-36,-4,-3,-71,-7,-89,-122,121,77,115,-110,55,28,47,72,-77,12,7,5,-22,-61,-25,-80,100,72,54,7,-95,64,25,120,29,-70,-124,-70,-33,48,87,115,81,30}, 55) +
                        com.pp.gossiphub.Guard.d(new byte[]{34,70,-87,49,30,122,47,-17,-37,-66,-99,48,22,-75,-46,53,82,119,79,-17,-119,-46,-116,44,45,-23,8,-95,-98,-91,-61,14,66,103,127,31,-71,-70,-68,-35,6,-103,56,81,-112,-43,-14,-37,114,23,98,15,-88,-72,108,67,106,15,102,7,-95,-88,-92,-59,45,65,102,97,30,-69,-87,-69,-35,20,88,113,78,53,-44,-12,-38,113,23,100,14,-86,-118,98,74,105,14,84,-58,34,101,54,22,-18,-115,-21,-65,-115,59,27,-70,-33,32,87,113,120,-12,-107,-8,-111,54,16,46,75,-83,11,-86,-49,29,71,96,77,-28,-124,-49,-127,38,0,94,122,113,-5,-100,-23,-104,48,61,53,82,-95,18,-79,-42,26,78,107,92,-21,-115,-56,-120,33,14,-28}, 194),
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-115,-30,-75,97,111,30,122,48,-6,-49,-73,-101,127,22,22,6,-14,-56,-88,-48,78,71,32,76,-96,-118,-122,-104,98,72,101,52,-30,-52,-92,-116,-40,62,73,51,91,-5,-52,-84,-104,59,86,59,29,-4,-44,-77,-101,32,39}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{105,84,-71,-24,-66,-107,126,20,16,29,-8,-34,-68,-50,34,12,10,7,-28,-57,-25,-55,37,99,38,15,-14,-128,-42,-80,-35,120,73,53,9,-4,-40,-95,-101,52,82,60,21,-80,-37,-81,-99,44,106,58,25,-28,-34,-26,-118,118,3,14,14,-29,-12,-98,-117,-99,119,79,60,86,-99}, 91) +
                        com.pp.gossiphub.Guard.d(new byte[]{29,99,76,-34,-39,-84,-56,32,117,49,5,-28,-57,-26,-64,-103,113,79,124,40,-18,-40,-65,-110,54,119,45,3,-13,-62,-93,-49,38,96,45,19,-86,-27,-66,-55,38,23,113,83,-85,-127,-26,-1,-65,104,72,52,87,-51,-39,-89,-42,70,68,54,23,-11,-111}, 46)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{82,118,87,33,14,106,32,-22,-33,-89,-117,111,6,21,1,-19,-59,-76,-119,-111,62,123,46,20,-23,-51,-8,-79,119,89,56,83,-71,-111,-97,-97,107,67,108,59,-21,-57,-83,-117,33,5,-92,-59,24,65,102,97,30,-69,-106,-69,-36,43,88,112,113,53,-44,-11,-27,113,23,72,14,-85,-126,-85,-51,14,72,97,86,37,-60,-27,-15,97,6,21,62,91,-84,27,-70,-33,52,87,112,75,-12,-107,-2,-111,54,29,-18,13,-86,-83,-86,-49,48,71,96,73,-28,-124,-59,65,96,57,45,-3,28,-67,-65,-71,-34,8,86,114,127,62,-46,-9,-56,111,8,114,12,-83,-77,-87,-49,10,70,99,113,35,-62,-25,-39,-97,56,17,60,92,-99,-39,-3,-45,-100}, 178) +
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,4,-27,-54,74,71,46,8,-10,-124,-20,-62,68,78,90,44,26,-27,-101,-11,-39,95,82,59,6,-76,83,116,93,-16,-120,-55,-115,42,48,42,78,-113,7,-90,-61,3,67,100,123,-32,-72,-77,-67,-38,0,90,127,70,-9,-112,-5,-108,53,22,49,87,-124,14,-83,-54,51,74,111,106,-25,-128,-45,-124,36,47,33,70,80,-2,-101,-30,91,122,31,126,23,-80,-118,-76,-44,13,81,119,104,46,108,60,27,-26,-48,-24,7,-96,-119,-92,-59,60,-127,-116,-80,-99,118,28,13,27,-11,-51,-78,-42,-11,-110,-11,-110,55,15,47,72,-91,-52,-18,-50,-125}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-91,-61,42,-116,-31,-57,-84,106,92,59,30,-67,-103,56,81,-80,-43,-14,-52,114,22,79,15,-87,-86,108,-117,44,17,40,64,-117,-59,-30,-4,98,6,71,63,88,-127,28,-69,-36,31,88,113,94,-11,-110,-31,-110,55,37,-17,-58,-19,-118,-27,-118,46,37,39,64,-86,-60,-27,-36,97,6,42,62,90,-111,-37,-4,-63,-72,87,113,93,-12,-108,-7,-111,55,9,-25,-51,-20,-115,-39,73,-81,-26,-77,-111,107,14,22,0,-16,-72,-98,61,90,-93,-38,-2,-11,119,16,127,20,-75,-115,-79,-42,46,-114,45,74,-98,-54,-17,-64,103,1,72,4,-91,-67,-95,-57,-14,126,27,108,27,-67,-78,-72,-47,36,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127,105}, 69),
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-56,37,112,34,18,-95,-121,-13,-65,-120,114,88,50,89,-56,-46,-72,-110,97,90,60,81,-42,-35,-95,-98,120,11,12,8,-28,-53,-26,-50,36,108,50,4,-18,-65,-18,-68,-110,126,86,126,88,-29,-39,-11,-107,102,70,62,93,-20,-63,-93,-126,110,73,61,70,-115}, 199) +
                        com.pp.gossiphub.Guard.d(new byte[]{-4,-61,44,123,35,10,-29,-121,-123,-118,109,77,49,65,-81,-65,-5,-77,-103,105,93,32,88,-72,-106,-110,-111,126,65,113,25,-31,-114,-87,-98,100,90,45,7,-16,-56,-27,-123,109,70,97,20,30,-18,-99,-99,-117,106,85,33,87,-7,-57,-12,-65,125,82,59,79,-40,-52,-96,-98,111,7,66}, 206) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,-18,-1,-85,110,89,123,93,-54,-52,-74,-111,112,19,115,20,-2,-62,-17,-67,121,77,44,15,-87,-22,-66,-106,100,87,48,66,-87,-19,-34,-90,-35,80,77,116,89,-86,-126,-26,-36,52,21,114,48,-27,-37,-95,-64,88,74,58,73,-37,-41,-93,-128,96,2}, 161)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-12,-108,-11,95,-80,-120,-126,-116,121,69,41,1,-88,-29,-93,-128,116,3,17,4,-31,-65,-6,-76,-118,126,72,121,83,-73,-7,-91,-111,125,18,1,17,-31,-53,-95,-53,43,-54,-17,-14,103,0,123,4,-91,-120,-95,-58,-51,126,26,91,-37,-6,-97,-49,-105,49,50,52,85,-68,-47,-9,-24,110,11,124,-53,-22,-113,-37,-121,32,15,36,69,-78,1,-96,-7,-46,125,26,101,26,-65,-108,-73,-48,39,-108,51,84,-105,-48,-23,-42,109,10,103,10,-82,-81,103,-122,35,55,-29,2,-89,-91,-33,-8,-30,124,28,81,-44,-8,-111,-18,-107,50,12,50,87,-119,-49,-23,-32,108,13,95,-55,-24,-127,-1,-123,34,15,34,70,-121,-1,-101,-7,118}, 20) +
                        com.pp.gossiphub.Guard.d(new byte[]{-106,50,28,-3,-46,82,95,38,0,-2,-116,-28,-54,70,80,62,1,-32,-54,-29,-51,33,103,90,51,14,-68,91,124,85,-8,-112,-47,-107,50,40,50,86,-105,15,-82,-53,11,75,108,115,-24,-128,-53,-123,34,56,34,71,-66,-1,-104,-13,-100,61,30,57,95,-100,22,-75,-46,43,82,119,114,-17,-120,-37,-116,44,39,41,78,-88,-58,-29,-38,-93,66,103,70,31,-72,-126,-68,-36,5,89,127,112,54,116,36,3,-2,-56,-16,15,-88,-127,-84,-51,52,-119,-124,-120,101,78,100,53,-29,-51,-75,-70,-34,-3,-102,-3,-102,63,7,55,80,-67,-44,-10,-42,-101}, 118) +
                        com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-26,64,-83,-117,-104,-98,104,79,34,65,-91,68,101,68,-31,-122,-128,-66,-38,3,91,125,126,56,-41,-16,-51,116,20,95,17,-74,-80,-82,-54,11,75,108,117,40,-57,-32,-29,100,5,106,1,-90,-83,-34,-5,-23,-69,-110,57,94,-71,-42,-14,-7,115,20,126,16,-87,-112,-83,-54,30,74,110,101,-25,-128,-3,68,99,5,105,0,88,-75,-35,-5,-35,-77,-103,56,81,-123,21,115,50,-25,-59,-65,-62,90,76,60,76,-86,73,110,95,-26,-126,-55,-125,36,11,32,121,65,-3,-102,-6,90,121,30,66,22,-77,-100,-77,-43,28,80,105,113,-19,-117,-58,-118,47,24,39,65,-114,-60,-27,-48,-95,64,25,75,29,-70,-117,-70,-34,25,87,112,93,53}, 17),
                        com.pp.gossiphub.Guard.d(new byte[]{38,24,117,32,-14,-62,-15,-41,67,79,56,2,-24,-62,-23,-84,98,67,53,68,-48,-57,-96,-64,-69,119,75,57,9,-70,-110,-8,-72,102,80,58,83,-62,-48,-66,-118,98,10,108,31,-27,-119,-87,-110,114,74,105,0,-19,-49,-82,-70,-99,105,18,81}, 23) +
                        com.pp.gossiphub.Guard.d(new byte[]{-88,-105,-8,-89,127,86,63,83,-47,-34,-71,-127,125,13,99,75,-59,-47,-79,-128,99,75,100,76,-94,-26,-91,-78,-115,61,85,53,90,-3,-54,-72,-122,113,91,36,28,-79,-47,-95,-118,45,88,42,26,-87,-23,-73,-106,105,93,99,13,-13,-128,-13,-79,-98,119,27,12,24,-12,-62,-77,-37,30}, 154) +
                        com.pp.gossiphub.Guard.d(new byte[]{1,127,80,-38,-35,-88,-52,44,121,61,9,-32,-61,-30,-60,101,77,51,64,44,-22,-36,-69,-98,58,123,33,7,-9,-58,-89,-45,58,124,49,23,-82,-31,-70,-59,42,27,125,87,-81,-123,-30,-61,67,84,52,48,83,-55,-35,-85,-38,74,72,50,19,-15,-107}, 50)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{104,0,97,-53,36,4,14,0,-11,-15,-35,-75,-36,92,85,42,11,-2,-58,-11,-68,114,64,51,31,-3,-114,-26,-52,68,90,44,6,-89,-10,-92,-118,102,78,102,64,-97,56,39,60,93,-92,-39,-2,-35,118,19,102,19,-75,-74,112,-113,40,58,44,76,-115,-55,-18,-55,102,2,67,3,-92,-111,96,-65,-40,14,92,125,80,-7,-98,-25,86,-59,-28,-13,18,-73,-126,-81,-55,6,76,109,125,-23,-113,-52,70,101,2,89,2,-89,-110,-33,-7,-6,-68,91,124,127,-8,-111,-18,-107,50,31,50,86,-105,15,-82,-53,31,-117,42,79,-115,-57,-32,-6,100,4,73,-52,-32,-71,-122,-67,-38,36,90,127,97,-9,-111,-40,-108,53,39,-15,16,-87,-105,-83,-54,39,74,110,111,-25,-125,-31,110}, 136) +
                        com.pp.gossiphub.Guard.d(new byte[]{-81,-55,37,-126,-21,10,-81,-119,-89,-63,8,68,101,82,-31,-122,-107,-66,-37,61,91,124,71,-8,-111,-33,-107,50,27,-14,17,-74,-118,-82,-54,11,75,108,124,-24,-128,-63,69,-63,-51,-89,-109,103,102,30,114,92,-40,-43,-80,-106,100,22,122,84,-44,-41,-68,-125,47,-50,-21,-64,107,13,78,8,-95,-67,-91,-61,4,-126,33,70,85,-2,-101,-57,-101,60,17,56,80,-101,-43,-14,-43,114,23,126,15,-88,-119,-84,-52,1,-119,40,65,-66,-59,-30,-31,98,7,86,63,89,-112,-36,-3,-43,121,30,105,-42,-11,-110,-31,-110,55,15,47,72,-101,-52,-20,-19,-87,-23,-73,-106,105,93,99,-126,39,12,95,120,67,60,119,53,26,-13,-105,-128,-108,120,70,55,81,112,9,104,13,-86,-108,-86,-49,32,71,99,65,14}, 79) +
                        com.pp.gossiphub.Guard.d(new byte[]{50,86,-71,1,110,74,-64,-50,-68,-116,100,0,102,-123,34,38,34,71,-86,-1,-104,-21,-100,61,18,57,95,-112,22,-75,-46,33,82,118,119,-17,-120,-32,-116,44,45,41,78,-75,6,-91,-62,47,66,103,94,31,-72,-70,-68,-35,48,89,126,73,-10,-109,-20,83,-70,81,118,65,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-10,98,6,77,63,88,-91,28,-69,-35,49,88,112,80,-11,-109,-11,91,-79,80,105,125,45,11,10,35,-87,-23,-78,-110,106,4,19,14,-32,-39,-104,-2,-43,-4,-99,-30,-103,62,27,54,82,-107,-45,-12,-19,-80,-18,-121,-51,67,101,99,73,104,1,106,5,-93,-82,-94,-57,47,127,24,113,28,-67,-125,-71,-34,41,86,115,68,51,-46,-9,-27,111,8,125,12,-84,-85,-87,-50,47,-121}, 210),
                        com.pp.gossiphub.Guard.d(new byte[]{-69,-121,-24,-77,103,85,100,68,-50,-64,-75,-79,-99,117,28,28,21,-22,-53,-66,-122,53,124,50,0,-13,-33,-67,-50,38,12,4,26,-20,-58,-25,-74,100,74,38,14,-90,-128,-53,-79,-35,115,75,63,23,-72,-42,-72,-111,52,82,39,5,-1,-126,-67,-108,98,72,100,99}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{-80,-113,-32,-113,-105,126,87,123,63,-9,-35,-91,-111,108,20,124,82,-46,-33,-90,-128,126,12,100,74,-50,-51,-86,-107,37,66,49,13,-20,-128,-37,-84,-110,108,95,53,14,-10,-105,-5,-53,52,71,51,1,-80,-18,-66,-99,96,82,106,6,-6,-121,-118,-118,103,72,98,55,-31,-13,-53,-72,-46,17}, 130) +
                        com.pp.gossiphub.Guard.d(new byte[]{-104,-28,-55,91,66,42,0,-25,-41,-30,-58,76,122,72,56,16,-68,-102,-65,-105,101,22,25,17,-27,-41,-67,-48,77,87,61,13,-8,-39,-23,-64,74,71,61,68,-49,-44,-17,-64,-51,46,13,117,91,-68,-103,-84,-106,102,21,115,50,-37,-111,-111,-102,122,66,108,59,-26,-56,-79,-64,38,67,43,17,-94,-32,-119,-1,-97,104,72,52,23,-8,-52,-66,-103,123,21}, 171)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-96,-56,90,121,30,81,22,-77,-100,-77,-44,35,80,105,123,-19,-118,-22}, 29), com.pp.gossiphub.Guard.d(new byte[]{71,88,112,34,116,14,19,49,-34,-9,-98,-66}, 165)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,69,-10,-109,-63,-109,52,16}, 185), com.pp.gossiphub.Guard.d(new byte[]{6,38,-53,-20,-125,-95}, 74))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            }
        }
        if (detailRunWrap != null) {
            detailRunWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
        if (detailLockedWrap != null) {
            detailLockedWrap.setVisibility(licensed ? View.GONE : View.VISIBLE);
        }
        if (detailPriceRows != null) {
            detailPriceRows.removeAllViews();
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{110,10,97,-53,-22,-113,-18,-121,32,26,36,69,-86,1,104,104,94,-39,-35,-94,-119,48}, 142), com.pp.gossiphub.Guard.d(new byte[]{-1,-57,66,68,61,16,-94,-15,-84,-66,-112}, 200))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-31,-52,100,4,100,-63,-32,-71,-104,-67,-38,36,90,127,80,55,30,102,68,-77,-10,-80,-119,124,7}, 39), com.pp.gossiphub.Guard.d(new byte[]{116,86,-91,-32,-94,-101,114,0,111,50,28,-14}, 71))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-50,123,28,103,24,-79,-79,-75,-46,56,82,119,111,-17,-120,-13,-116,45,45,41,78,-87,6,109,40,-22,-60,-92,-108,-106,115,88,117}, 62), com.pp.gossiphub.Guard.d(new byte[]{-119,-115,101,71,53,9,18,-5,-99,-116,-105,123,87}, 197))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{43,4,-7,-38,-95,-105,110,68,54,1,-19,-45}, 76).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{117,90,57,93,-1,-44,-94,-120,107,74,45,6,-17,-38,-26,-128,105,86,55,10,-14,-55,-95,-83,-100,114,78}, 22).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{-74,-111,98,75}, 209) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,8,94,122,123,-5,-100,-9,88,119,16,109,20,-75,-115,-79,-42,61,78,106,107,-21,-116,-36,-120,32,43,37,66,-100,2,-95,-58,-22,126,27,108,27,-68,-121,120,-105,48,29,52,84,-107,-47,-10,-24,-81}, 97), com.pp.gossiphub.Guard.d(new byte[]{62,-32,-114,-86,-115,102,79,105,27,-30,-54,-96,-121,119,71,37,65}, 112)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,87,-18,-118,-53,-117,44,4,-24,7,-96,-107,-92,-59,61,65,102,103,30,-70,-79,-69,-36,6,88,112,125,-11,-110,-29,82,113,22,118,14,-85,-74,-85,-51,4,72,97,125,-27,-125,-60,76,-81,-114}, 177), com.pp.gossiphub.Guard.d(new byte[]{107,61,4,-30,-38,-90,-102,124,86,112,8,-17,-64,-87,-53,121,72,62,2,-88,-117,-22}, 57))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-43,108,12,77,9,-82,-118,102,-123,34,15,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-13,-14,115,20,123,-48,-17,-120,-12,-116,45,48,41,79,-118,-58,-29,-1,99,5,70,-50,-47,48}, 47), com.pp.gossiphub.Guard.d(new byte[]{124,60,31,-16,-45,-73,-97,55,67,37,84,-12,-45,-68,-107,47,93,44,26,-18,-124,-25,-58}, 62)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{127,28,-9,-34,-72,-114,103,6,42,14,-24,-118,-73,-106}, 80), com.pp.gossiphub.Guard.d(new byte[]{-79,-50,-91,-120,110,92,53,88,-18,-41,-67,-99,61,66,37}, 158), com.pp.gossiphub.Guard.d(new byte[]{-126,-65,-119,99,71,103,20,-13}, 173), com.pp.gossiphub.Guard.d(new byte[]{-2,-125,122,1,47,5,-27,-123,-70,-99}, 209),
                com.pp.gossiphub.Guard.d(new byte[]{127,25,-21,-61,-88,-124,120,6,42,14,-24,-118,-73,-106}, 80), com.pp.gossiphub.Guard.d(new byte[]{20,62,24,-20,-42,-7,-108,112,81,125,26,-29,-38,-31,-113,101,69,101,26,-3}, 59), com.pp.gossiphub.Guard.d(new byte[]{53,93,57,3,-9,-102,-75,-105,112,30,49,31,-95,-49,-91,-123,37,90,61}, 26), com.pp.gossiphub.Guard.d(new byte[]{90,61}, 41)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-20,-53}, 159);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-74,-111}, 197).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-81,-5,-33,-87,-99,52,86,54,27,-10,-38,-6,-128,126,66,126,0,-1,-15,-95,-124,123,117,58,9,-15,-61,-102,-122,98,65,42,21,15,-19,-110}, 128) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{88,-14,-44,-96,-110,61,85,49,27,-17,-126}, 119) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{56,22,-81,-11,-19,-51,43,7,45,72,-96}, 81) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-65,-105,-117,-50,52,71,58,20,-2,-113,-85,-114,100,68,106,78,-58,-24,-103,-89,69,96,9,52,-48,-72,-123,-3,-103,99,83,45,88,-89,-115,-11,-110,122,56}, 152) +
                com.pp.gossiphub.Guard.d(new byte[]{81,117,7,51,-50,-12,-14,-55}, 21) + dDir + com.pp.gossiphub.Guard.d(new byte[]{29,83}, 58) +
                com.pp.gossiphub.Guard.d(new byte[]{-109,-57,39,5,105,7,-94,-125,-28,-101,-65,73,125,4,62,-69,-104,-118,-42,51,18,115,54,-48,-28,-114,-79,73,17,108,69,-19,-55,-77,-121,42,81,48,7,-13,-113,-113,-15}, 200) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-98,-46}, 185) +
                com.pp.gossiphub.Guard.d(new byte[]{37,13,-86,-14,-24,-58,38,8,32,67,-96,-123,-124,-98,-86,92,99,31,88,-71,-27,-20,-42,97,92,54,28,-79,-43,-84,-122,98,12,108,36,-58,-9,-128,-89,72,97,100,89,-95,-59,-57,-73,-119,60,11,97,89,-2,-34,-36}, 76) +
                com.pp.gossiphub.Guard.d(new byte[]{-46,-65,-47,118,64,60,14,-23,-122,-71,-99,103,87,102,66}, 179) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-122,-32,-31,-47,121,89,45,85,-9,-51,-69,-102,53,6,109,84,-96,-70}, 161) +
                com.pp.gossiphub.Guard.d(new byte[]{70,123,21,77,-85,-122,-66,-104,106,94,105,69,-28,-122,-32,-111,57,7,38,64,93,-70,-7,-99,-81,91,102,28,85,-74,-121,-22,-36,118,84,38,64,-32,-40,-96,-121,35,35}, 19) +
                com.pp.gossiphub.Guard.d(new byte[]{20,78,-96,-56,-21,-51}, 79) + bDir + com.pp.gossiphub.Guard.d(new byte[]{31,60,6,-20,-34,-82,-114,86,88,53,3,-29,-41,-28,-62,92,0,25,120,93,-1,-53,-6,-44,121,81,118,82}, 48) + bDir + com.pp.gossiphub.Guard.d(new byte[]{58,71,59,19,-29,-43,-85,-79,125,94,46,12,-6,-121,-23,-63,37,6,103,38,-64,-12,-2,-127,-71,51,72,50,24,-22,-46,-78,-86,100,65,55,23,-29,-128,-20,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,65,-4,-29,-98,-87,-114,110,95,83}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{43,-81,-125,-87,-52,44}, 112) + bDir + com.pp.gossiphub.Guard.d(new byte[]{57,83,61,31,-9,-62,-9,-49,83,13,106,77,-86,-54,-72,-57,43,68,34,67,-91}, 22) + bDir + com.pp.gossiphub.Guard.d(new byte[]{6,46,14,-22,-64,-73,-52,44,6,96,125,90,-39,-3,-113,-69,70,124,120,16,-4,-40,-74,-127,62,18,111,92,-77,-125,-81,-113,127,7,41,19,-23,-56,-29,-98,125,0,75,44,8,-7,-79}, 41) +
                com.pp.gossiphub.Guard.d(new byte[]{-57,-101,-9,-105,56,21,114,32,-35,-9,-16,-47,77,15,104,75,-84,-56,-94,-122,127,73,102,72,-42,-125,-26,-76,73,91,30,127,88,-33,-5,-115,-71,72,114,122,7,-5,-45,-93,-107,107,113,61,30,-18,-52,-70,-54,39,4,97,32,-62,-10,-128,-65,-69,49,91,53,23,-1,-54,-6,-41,36,11,123,23,-9,-57,-1,-127,123,65,32,75,-10,-43,-24,-109,116,80,33,105}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{119,91,63,30,-12,-113,-7,-38,61,11,104,77,-52,-26,-110,-92,91,103,109,18,-24,-2,-52,-72,-104,68,74,43,29,-15,-59,-9,-44,49,22,21,49,-37,-17,-110,-88,36,76,32,4,-30,-43,-25,-60,49,28,110,4,26,-24,-110,-78,-114,118,85,120,11,-22,-107,-96,-127,103,84,90}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{26,-16,-38,-71,-111,52,5,100,65,-80,-115,-22,-87,77,127,11,54,-52,-120,-75,-115,101,81,39,5,-33,-17,-52,-72,-102,104,24,118,82,-71,-50,-72,-104,51,0,111,95,-21,-53,-69,-61,101,95,37,4,-89,-38,-71,-60,119,80,52,5,117}, 121) +
                com.pp.gossiphub.Guard.d(new byte[]{116,83,39,1,-83,-117,-103,-81,90,124,8,52,-64,-5,-116,-87,38,42}, 17)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{48,-46,-26,-112,-81,75,19,106}, 116) + dDir + com.pp.gossiphub.Guard.d(new byte[]{108,96}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{4,94,-68,-100,-10,-98,57,26,115,50,-44,-32,-110,-83,85,18,111,51,-83,-118,-19,-54,77,105,19,39,-38,-32,-2,-59,46,68,94,42,28,-77,-50,-87,-100,106,24,102,90}, 95) + pkg + com.pp.gossiphub.Guard.d(new byte[]{28,80}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{123,87,112,52,-82,-116,-20,-58,110,9,106,67,-62,-28,-112,-94,93,101,98,127,35,-90,-100,-81,-110,124,86,119,19,-10,-36,-68,-46,54,126,0,49,-54,-19,-122,-81,46,19,103,3,-3,-51,-73,-62,49,27,31,56,20,-106}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{-47,-81,-63,45,109,88,125,91}, 163) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-14,-44,53,20,113,29,-28,-54,-92,-98,43,7,57,72,-96}, 213) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-118,-73,-117,99,83,37,59,33,-19,-50,-66,-100,106,31,119,81}, 165) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-107,-65,-111,123,83,38,83,-103}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{3,87,-69,-47,-12,-47,54,117,17,59,-49,-14,-120,-60,121,65,41,21,-29,-63,-101,-109,112,68,38,44,92,-67,-31,-5,-36,63,24,52,6,-75,-103,-78,-108,49,18,107,42,-52,-8,-118,-75,77,7,52,14,-28,-42,-90,-122,94,80,77,59,27,-17,-108,-12,-37,56,16}, 88) + bDir + com.pp.gossiphub.Guard.d(new byte[]{62,67,39,15,-1,-55,-81,-75,121,90,34,0,-10,-117,-28,-62,51,30,16,58,24,-22,-108,-76,-116,116,91,118,9,-24,-109,-90,-125,101,74,68}, 17) +
                com.pp.gossiphub.Guard.d(new byte[]{53,-83,-127,-81,-54,43,12,3,39,-47,-27,-100,-90,46,70,86,50,24,-17,-103,-6,-92,56,17,112,85,-9,-61,-14,-36,113,73,110,79,-88,-17,-117,-67,73,120,2,74,-30,-54,-82,-124,115,48,16,127,92,-68}, 110) + bDir + com.pp.gossiphub.Guard.d(new byte[]{108,4,-24,-52,-38,-83,-46,59,27,104,71,-73,-45,-77,-125,59,93,39,29,-4,-113,-78,-111,44,95,56,28,-19,-83}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{39,2,-24,-16,-98,-6,-66,90,121,18,45,-57,-23,-102,-65,52,56}, 66)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-108,-69}, 185), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-26,-112,-77,58,63}, 163)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-29,-126,-85,-86,78,98,19,48}, 131))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-109,50,87,-88,-49,-23,-22,108,13,103,-55,-24,-127,-22,-123,35,46,34,71,-81,-1,-104,-29,-100,61,47,57,94,-111,-42,-13,-34,-77,82,119,72,-17,-120,-26,-116,45,24,-24}, 179), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{87,-27,-44,-94,-106,50,83,49,12,-27,-56,-88,-53,127,89,105}, 119))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{15,57,-56,-18,-106,-86,82,105,26,63}, 93))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,73,-16,-120,-55,-115,42,6,-22,9,-82,-105,-90,-61,59,67,100,89,-32,-72,-77,-67,-38,4,90,126,115,-9,-112,-27,84,115,20,105,16,-87,-123,-83,-54,57,-117,-23,8,-95,-87,-91,-62,21,66,103,72,-33,-2,-101,-53,-101,61,62,56,81,-72,21,-76,-43,1,81,118,69,-18,-118,-53,-117,44,1,-24,7,-96,-80,-92,-59,50,65,103,94,30,-69,-108}, 179), com.pp.gossiphub.Guard.d(new byte[]{-111,-128,118,122,30,47,25,-24,-50,-74,-118,114,82,116,84,-33,-45,-92,-98,108,70,109,11,-22,-57,-84,-56,105,73,50}, 194))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-102,-68,77,115,17,44,-59,-8,-100}, 212))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,111,-24,-127,-47,-123,35,36,-30,1,-90,-77,-34,-6,-15,123,28,118,24,-79,-120,-75,-46,6,82,119,118,-17,-120,-25,76,107,12,97,8,-95,-103,-91,-62,43,-125}, 171), com.pp.gossiphub.Guard.d(new byte[]{20,22,-72,-43,-73,-106,127,70,34,81,-10,-64,-69,-125,104,11,51,12,-4,-121,36,101,-112,3,54,0,-16,-65,-4,-68,-97,112,79,41,88,-15,-33,-89,-121,103}, 90))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{1,33,-46,-21,-118,-89,76}, 79))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,100,-14,-106,-41,-113,40,3,44,77,-107,-55,-18,-40,-90,69,98,100,-30,-121,-24,-65,-40,37,92,124,119,-7,-98,-56,-106,51,6,-13,18,-73,-100,-81,-56,51,-116,43,76,-122,-56,-31,-13,101,2,111,2,-89,-98,-33,-8,-51,-68,91,124,106,-8,-111,-4,-107,51,52,50,87,-72,15,-82,-53,25,75,108,89,-24,-127,-8,69,100,5,106,1,-89,-104,-34,-5,-5}, 181), com.pp.gossiphub.Guard.d(new byte[]{-59,-64,-83,-70,-34,121,93,47,27,-71,-34,-72,-102,113,81,33,82,-1,-33,-69,-50,107,67,62,4,-19,-120,-17,-119,117,65,45,66,-26,-63,-46,-69,-35,115,85,57,28,-72,-47,-65,-121,103,71,123}, 130))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-69,-54,-18,-23,103,0,90,-60,-29,-124,-21,-128,-39,32,93,122,75,-6,-97,-10,-105,48,10,52,85,-92,-47,-10,-57,-82,77,106,77,-22,-113,-9,-121,32,13,-28,-53}, 205) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-46,-16,-47,-87,-36,107,95,43,21,-2,-59,-90,-99,124,92,113,2,-22,-33,-72,-123,121,79,45}, 128))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{93,-30,-55,-68,-102,104,65,100,8,-32,-58,-24,-107,112}, 114), com.pp.gossiphub.Guard.d(new byte[]{95,-4,-41,-66,-104,110,71,102,16,-27,-49,-85,-53,112,87}, 112), com.pp.gossiphub.Guard.d(new byte[]{30,35,13,-25,-61,-29,-104,127}, 49), com.pp.gossiphub.Guard.d(new byte[]{9,54,17,-84,-64,-88,-114,-48,109,72}, 38),
            com.pp.gossiphub.Guard.d(new byte[]{118,14,-14,-40,-79,-101,97,29,51,25,-31,-127,-66,-103}, 89), com.pp.gossiphub.Guard.d(new byte[]{68,-18,-56,-68,-122,41,68,32,1,-83,-54,-77,-86,-47,127,85,53,85,-22,-51}, 107), com.pp.gossiphub.Guard.d(new byte[]{88,-14,-44,-96,-110,61,80,52,13,-95,-52,-68,-60,104,64,38,72,-11,-48}, 119), com.pp.gossiphub.Guard.d(new byte[]{20,-13}, 103)
        };
        for (String sp : suPaths) {
            try {
                if (!com.pp.gossiphub.Guard.d(new byte[]{76,43}, 63).equals(sp) && !new java.io.File(sp).exists()) continue;
                Process p = Runtime.getRuntime().exec(new String[] { sp, com.pp.gossiphub.Guard.d(new byte[]{-86,-59}, 135), com.pp.gossiphub.Guard.d(new byte[]{11,-27}, 98) });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                p.waitFor();
                if (sb.toString().contains(com.pp.gossiphub.Guard.d(new byte[]{-23,-46,-66,-60,40}, 156))) return sp;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{92,53,10,-21,-34,-90,-99,117,65,48,30,-30}, 59)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,0,78,107,107,43,-54,-17,-9,103,1,68,4,-91,-112,-95,-58,-32,126,27,99,-37,-6,-97,-12,-105,49,56,52,85,-67,-47,-10,-61,110,11,117,11,-84,-105,-88,-63,54,-123,36,69,-105,-63,-26,-17,-98,59,24,59,93,-98,24,16,25,-26,-57,-70,-126,49,120,46,28,-17,-61,-71,-54,-23,-114,-11,-122,35,26,35,68,-122,-64,-103,-26,-99,59,60,58,95,-80,-41,-15,-8,116,21,106,-47,-16,-119,-53,-115,43,38,42,79,-89,-57,-32,-37,100,5,87,1,-89,-110,-34,-5,-29,123,28,102,24,-79,-101,117,-108,53,23,49,86,-79,-50,-21,-7,107,12,109,8,-96,-95,101,-124,37,27,33,70,83,-2,-102,-37}, 81), com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-99,109,69,45,24,-17,-119,-113,-120,117,86,45,19,-94,-23,-95,-83,-100,114,78,123,22,-16,-37,-78,-104,102,81,115,6,-2,-112,-70,-128,97,67,40,1,-87,-22,-90,-120,37,98,42,26}, 177))));
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-38,-98,59,35,59,93,-110,24,-73,-48,57,84,116,127,-15,-106,-32,-114,43,18,43,76,-95,8,-89,-64,46,68,101,93,-31,-122,-86,-66,-38,17,91,124,65,56,-41,-16,-26,-76,83,116,80,-16,-119,-15,-115,42,6,42,79,-74,-57,-32,-30,100,5,122,-63,-32,-71,-114,-67,-38,36,90,127,64,-9,-111,-46,-108,53,45,-15,-40,93,65,34,24,-94}, 33), com.pp.gossiphub.Guard.d(new byte[]{-119,-6,-94,116,68,115,51,-28,-60,-96,-50,79,77,37,74,-49,-63,-65,-58,45,118,44,13,-11,-119}, 184))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-123,125,8,-89,-64,35,68,101,93,-31,-121,-96,-66,-38,27,-101,58,95,-99,-41,-16,-22,116,20,89,17,-74,-127,-82,-54,11,75,108,118,-24,-127,-7,-123,34,54,34,71,-83,-1,-104,-29,-100,61,22,57,95,-112,22,-75,-46,43,82,119,92,-17,-120,-40,-116,45,21,41,78,-100,-58,-30,-27,-93,66,103,80,31,-72,-126,-68,-35,34,89,127,112,-10,-109,-53,83,114,23,105,15,-88,-73,-84,-52,7,73,110,124,-26,-126,-61,89,-120}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-37,-40,-43,-74,85,114,100,-14,-106,-41,-113,40,3,-20,11,-84,-120,-88,-64,1,69,98,124,-30,-121,-2,115,94,-50,-17,-102,-77,93,24,127,55,-5,-48,-95,-99,120,84,111,39,-55,-123,-25,-54,72,76,103,47,-63,-120,-29,-93,113,80,108,59,9,-43,-33,-6,25,-66,-92,118,37,-8,-46,-85,-47,87,78,35,8,-1,-117,42,79,-99,-57,-31,-24,100,5,109,1,-90,-95,-34,-5,-54,123,31,125,-14}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-11,86,117,18,123,18,-73,-108,-81,-55,12,76,109,66,41,-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,79,25,-66,-119,-74,-45,29,83,116,89,-16,-120,-61,-115,42,52,42,78,-113,7,1,0,-23,-48,-30,-35,61,63,10,109,76,-69,90,127,107,55,115,59,17,-31,-43,-88,-48,51,19,109,95,-69,-102,-23,8,-95,-106,-91,-62,61,66,103,118,31,-71,-68,-68,-35,50,-103,-16,23,-80,-97,-76,-44,19,81,118,95,-18,-118,-57,-117,44,1,40,64,-115,5,-92,-59,46,65,103,82,30,-69,-109,-69,-36,39,88,113,94,-11,-110,-14,82,113,22,119,14,-86,-85,-85,-52,36,-120,39,64,-75,-60,-27,-35,97,6,7,62,90,-111,-37,-4,-26,120,16,93,21,-78,-125,114,-111,54,58,46,75,-68,-53,-20,-59,104,0,65,5,-94,-117,98,-127,38,55,94,123,66,50,-38,-4,-36}, 25),
                com.pp.gossiphub.Guard.d(new byte[]{8,26,-18,-40,-80,-100,111,79,43,3,-93,-48,-92,-109,-102,106,78,124,26,-17,-51,-73,-102,119,65,61,16,-13,-35,-68,-106,46,91,37,10,-86,-5,-89,-120,114,31,78}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{-108,21,22,-13,-75,112,93,42,78,-7,-34,-86,-119,108,91,107,70,-42,-9,-126,-85,69,0,23,31,19,-8,-55,-75,-112,124,23,31,49,-67,-97,-14,-80,116,15,7,41,-96,-117,-117,-103,120,116,35,17,-51,-57,-30,-57,32,79,82,60,5,-69,-3,-72,-107,114,69,117,21,-26,-58,-66,-35,99,65,42,5,-27,-124,-61}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{117,54,119,-44,88,87,52,0,-81,-23,-88,-127,120,10,117,85,-89,-110,-11,-44,35,4,97,37,17,-5,-49,-69,-126,58,5,101,87,-91,-123,-28,-45,123,95,112,1,-21,-38,-20,-118,105,74,39,18,-24,-47,-28,-53,102,78,96,49,17,-23,-100,-87,-97,106,76,56,4,-16,-108,-68,-98,117,16,41,2,-20,-53,-84,-113,109,8,52,7,-13,-63,-22,-52}, 151)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,15,73,110,120,-26,-126,-49,67,98,7,112,63,88,-94,-36,-3,-62,121,31,80,22,-77,-85,115,-110,55,6,47,73,-116,-52,-19,-38,105,15,70,-58,-27,-126,-6,-126,39,58,95,121,112,-4,-99,-63,-103,63,48,-8,-37,58}, 76), com.pp.gossiphub.Guard.d(new byte[]{-56,-50,-72,-118,99,95,59,19,-77,-45,-92,-124,96,67,44,24,-30,-55,-23,-102,104,73,49,68,-15,-57,-78,-123,-117,48,19,114}, 155)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,69,2,-89,-116,-33,-8,-61,124,29,106,-39,-8,-111,-26,-107,50,12,50,87,-88,-49,-23,-22,108,13,85,-55,-24,-127,-45,-123,34,19,34,70,-127,-1,-104,-11,92,-77,-24,-74,-105,99,31}, 133), com.pp.gossiphub.Guard.d(new byte[]{-52,-40,-15,-87,111,87,120,54,-29,-63,-69,-45,80,80,62,79,-56,-60,-76,-53,34,123,39,8,-14,-116}, 158))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-94,-51,-22,-61,106,14,69,7,-96,-126,100,-125,36,52,32,121,78,-3,-101,-38,-102,63,16}, 208), com.pp.gossiphub.Guard.d(new byte[]{-115,-127,99,88,47}, 206)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(9), dp(12), dp(9));

        box.addView(btnRunReset);
        box.addView(space(7));
        box.addView(btnClose);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        btnClose.setOnClickListener(v -> dlg.dismiss());
        dlg.show();

        // Automatically execute full root ban reset immediately on open
        runIdentityResetTool(tvLog, btnRunReset);
    }

    private void runIdentityResetTool(final TextView tvLog, final Button btnRun) {
        btnRun.setEnabled(false);
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-18,106,15,87,7,-95,-82,100,-125,36,17,32,121,65,-3,-102,-29,-102,62,63,55,80,-118,20,-77,-44,40,80,105,116,-19,-117,-58,-118,47,51,39,65,-126,4,107,-126,38,7,95,121,91,49,-37,-3,-47,120,16,112,-43,-12,-107,-22,-111,55,40,46,75,-103,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,33,-74,-112,-13,-46}, 45), com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-80,-116,34,115,37,44,27,-23,-56,-78,-108,126,24,22,26,-7,-108,-102,-74,98,16,103,95,-67,-127,-7,-38,122,1,105,72,-85}, 134)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-78,-107,126,93,61,21,-79,-62,-96,-127,121,12,109,74,-21,-55,-92,-115,108,74,36,66,-12,-48,-97,-103,-110,111,72,51,9,-72,-1,-73,-121,118,92,32,81,-47,-1,-123,-98,34,5,100}, 153));
        tvLog.setTextColor(0xFF0F172A);
        new Thread(() -> {
            String suBin = findSuBinaryPath();
            if (suBin == null) suBin = com.pp.gossiphub.Guard.d(new byte[]{9,-20}, 122);
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-84,-123,-115,121,88,59,26,-9,-36,-85,-39,113,90,39,0,-5,-63,-72,-114,124,79,35,25}, 69);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-16,-60,33,74}, 213), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{-48,-44,-7,-32,-37}, 128) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{122,118}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{96,8,59,-44,-21,-115,-43,32}, 46) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-106,-38}, 177) +
                com.pp.gossiphub.Guard.d(new byte[]{4,44,-33,-8,-114,-96,92,30,101}, 74) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-24,-28}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{116,20,63,-82,-107,-2,-108,110,90,44,67,-25,-59,-86,-119,107,9,49,9,-13,-115,-90,-120,-96,127,77,55,36,-8,-40,-77,-48,28}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{126,18,45,-47,-17,-115,-96,55,14,103,3,-25,-47,-91,-52,110,78,35,62,18,-78,-56,-74,-118,54,95,63,41,-6,-42,-79,-83,115,81,36,73,-121}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{8,53,-33,-27,-106,-83,67,11,113,92,-6,-42,-15,-62,49,1,41,9,-3,-123,-89,-99,107,74,108,110}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-84,-101,61,30,127,47,-48,-4,-120,-71,64,96,113,82,-8,-34,-17,-60,47,89,34,14,-76,-104,-27,-52,44,4,120,89,-95,-118,-106,-2,-104,127,83,53,89,-65,-7,-103,-86,70,124,29,37,-49,-6,-121,-87,60,12,113,73,-19,-33,-81,-111,36,18,121,90,-96,-6,-51,-68,-97,17}, 161) +
                com.pp.gossiphub.Guard.d(new byte[]{-41,-72,-44,117,93,35,19,-22,-125,-66,-104,100,90,105,74,-93,-10,-114,-93,33,2,127,79,27,-5,-53,-13,-107,111,85,52,87,-92,-117,-14,-62,24}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-100,48,76,34,8,-19,-39,-22,-53,44,119,13,34,-90,-125,-4,-50,100,122,72,114,18,-18,-42,-75,-40,37,8,115,69,-103}, 210) +
                com.pp.gossiphub.Guard.d(new byte[]{-128,-74,90,13,107,70,-22,-55,-65,-102,123,71,55,70,-9,-53,-19,-128,116,73,83,58,83,-22,-34,-88,-118,113,88,56,91,-25,-41,-71,-47,34,17,97,9,-23,-35,-27,-121,125,75,42,76,-114}, 211) +
                com.pp.gossiphub.Guard.d(new byte[]{-121,-79,90,124,2,36,-50,-30,-127,-87,79,23,121,98}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{61,21,-78,-22,-16,-62,96,13,110,79,-39,-19,-125,-59,38,120,100,69,-92,-127,-101,-1,-36,57,111,31,49,-69,-104,-6,-111,112,20,97,68,-79,-19,-17,-36,51,3,47,15,-1,-121,-87,-109,105,72,120,66,-11,-56,-38,-80,-9}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{24,119,55,-59,-1,-116,-66,88,99,27,83,-87,-124,-69,-121,41,88,38,18,-19,-124,-31,-58,81,107,120,124,93,-82,-123,-11,-99,125,65,121,27,-31,-33,-66,-47,108,15,61,8,-24,-117,-19,-102,39,121,54,4,-25,-56,-93,-122,101,37,17,114,91,-78,-80}, 56) +
                com.pp.gossiphub.Guard.d(new byte[]{0,31,55,27,-68,-32,-6,-44,118,23,116,81,-43,-29,-103,-82,92,102,29,57,-82,-117,-105,-46,40,83,46,0,-22,-87}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-86,-119,-24,-57,116,72,100,78,-16,-57,-32,-3,-38,95,125,16,88,-71,-102,-13,-71,87,118,12,48,-48,-5,-19,-50,63,18,100,14,-20,-34,-24,-120,112,72,47,104}, 138) +
                com.pp.gossiphub.Guard.d(new byte[]{88,-73,-106,-11,-103,120,86,56,2,-81,-125,-67,-52,41,14,11,41,-52,-124,-49}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-52,43,10,47,7,-11,-122,-107,-60,106,76,97,68,62,-50,-10,-125,-73,83,106,12,76,-74,-47,-69,-45,113,65,112,66,-24,-115,-18,-49,90,11,104,69,-94,-25,-123,-88,45,5,104,61,31,-18,-39,-75,-101,116,93,119,84,-79,-28,-15,-37,51,16,125,80,-94,-56,-82,-100,38,70,50,10,-23,-97,-29,-122,110,78,90,84}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-52,43,10,29,39,-45,-25,-119,-39,51,40}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{-29,-62,33,0,89,49,15,-68,-3,-6,-112,118,23,116,81,-42,-14,-103,-45,63,5,96,12,-4,-64,-15,-55,108,72,76}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{-73,-106,-11,-44,51,18,10,80,-94,-56,-19,-50,47,108,107,72,-38,-122,-71,-104,35,65,46,14,11,-9,-45,-87,-98,16}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-24,-57,38,5,100,67,-47,-5,-3,-5,-42,106,95,123,87,-6,-104,-21,-42,55,16,21,80,-79,-52,-17,-102,127,12,102,14,-87,-113,-25,-70,119,120,45,69,-88,-86}, 200) +
                com.pp.gossiphub.Guard.d(new byte[]{104,71,-90,-123,-28,-61,89,1,109,49,94,-65,-104,-120,-96,59,24,10,86,-77,-110,-13,-90,94,100,14,34,-80,-120,-29,-62,93,103,19,39,-55,-124,-24,-62,82,122,22,119,119}, 72) +
                com.pp.gossiphub.Guard.d(new byte[]{117,84,-77,-110,-75,-97,97,75,71}, 85) +
                com.pp.gossiphub.Guard.d(new byte[]{70,-91,-124,-29,-117,103,0,100,126,95,-72,-17,-107,-83,89,123,116,85,-71,-44,-90,-47,33,31,126,93,-68,-101,-6,-55,85,7,116,91,-85,-57,-89,-105,47,113,75,49,16,-96,-102,-83,-112,114,88,95}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{50,17,112,79,-82,-115,-104,-82,89,125,23,52,-49,-31,-7,-57,42,81,45,127,23,-13,-49,-81,-101,117,84,122,21,-25,-47,-78,-122,116,16,98,61,-83,-114,-17,-66,70,124,6,42,-89,-124,-18,-117,33,67,80,51,83,-3,-43,-66,-117,119,94,50,91,-30,-42,-68,-107,121,65,41,77,-66,-107,-20,-40,40,91,102,2,-10,-58,-78,-63,45,112,123,125,91,-64,-118,-12,-63,74,29,114,84,-17,-110,-91,-111,102,66,109,65,-27,-118,-8,-63,13}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{53,20,115,82,-79,-112,-90,-120,45,119,107,71,-25,-120,-27,-62,81,97,16,54,-34,-13,-10,-102,-33,60,102,97,89,-20,-33,-77,-101,30}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-49,46,13,108,75,-86,-119,-72,-118,38,76,42,16,-10,-64,-84,-77,-45,124,94,58,20,-3,-41,-71,-42,55,16,7,55,-62,-28,-112,-67,68,104,105,74,-73,-121,-93,-125,115,11,45,23,-19,-52,-97,-20,-61,58,10,122,5,-28,-105,-94,-121,97,86,88}, 208) +
                com.pp.gossiphub.Guard.d(new byte[]{9,104,71,-90,-123,-28,-61,34,72,38,127,37,-67,-111,-65,-38,59,23,36,18,-10,-43,-95,-106,62,113,33,10,-1,-61,-94,-114,38,71,37,4,-86,-128,-109,-87,70,2,31,3,93,-70,-99,-6,-94,56,26,56,85,-74,-105,-6,-99,99,15,99,44,-84,-119,-27,-102,108,68,39,23,-32,-116,-125,-113,100,109,81,52,24,-76,-43,-69,-102,56,18,5,63,-44,-112,-15,-62,49,1,41,9,-3,-123,-89,-99,107,74,108,70,-93,-1,-6,-64,-117,118,88,50,113}, 41) +
                com.pp.gossiphub.Guard.d(new byte[]{-71,-104,-9,-42,53,20,115,82,-79,-112,-94,-123,105,69,57,74,-92,-40,-25,-60,33,107,1,32,-34,-30,-2,-107,-33,60,29,124,89,-11,-63,-10,-41,59,64,54,18,-15,-35,-86,-62,77,69,46,27,-25,-50,-94,-54,107,65,32,78,-92,-49,-11,-102,-34,52,16,121,90,-77,-7,-105,-74,76,112,16,59,-96,-116,-19,-34,53,5,45,13,-15,-119,-85,-111,111,78,97,28,3,-66,-55,-82,-114,127,51}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-45,50,17,112,79,-82,-115,-86,-126,0}, 212) +
                com.pp.gossiphub.Guard.d(new byte[]{116,83,-78,-111,-16,-49,46,13,60,6,-86,-36,-90,-114,104,86,48,2,-18,-51,-32,-3,-38,77,119,28,88,-71,-122,-8,-110,112,66,124,28,-28,-36,-93,-50,63,18,109,91,-87,-44,-69,-58,113,86,54,7,-117}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{55,22,117,84,-77,-110,-15,-48,93,107,4,34,-40,-2,-120,-92,75,99,1,89,-78,-88}, 23) +
                com.pp.gossiphub.Guard.d(new byte[]{-122,-27,-60,35,2,97,6,22,-108}, 166) +
                com.pp.gossiphub.Guard.d(new byte[]{18,113,80,-81,-56,-92,-26}, 50) +
                com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-122,-106,20}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{112,92,94}, 22) +
                com.pp.gossiphub.Guard.d(new byte[]{97,95,113,93,-3,-56,-19,-50,36,78,40,28,-26,-119,-95,-123,119,67,110,68,47,-43,-6,-2,-37,56,22,60,22,-30,-44,-5,-122,97,84,34,64,-66,-126,-24,-69,65,110,106,71,-92,-118,-96,-126,118,64,111,42,13,-8,-50,-124,-98,124,23,103,89,-79,-28,-104,-75,51,16,125,80,-94,-56,-82,-100,38,70,50,10,-23,-124,-65,-98,33,84,77,43,24,-106}, 19) +
                com.pp.gossiphub.Guard.d(new byte[]{46,22,-70,-108,-86,-111,54,23,123,0,-10,-46,-79,-99,106,2,13,5,-18,-37,-89,-114,98,10,32,2,-10,-64,-17,-5,-82,86,123,121,90,-69,-105,-92,-126,122,70,50,21,-12,-97,-86,-125,120,64,42,30,-20,-52,-24,-42,42,101,45,6,-13,-49,-42,-70,-46,120,90,46,24,-73,-109,-122,-66,83,17,114,83,-65,-36,-86,-114,109,89,46,70,-55,-55,-94,-105,107,74,38,78,-19,-6,-38,-76,-99,52,30,9,51,-48,-108,-11,-42,60,65,37,31,-3,-49,-86,-119,36,79,36,29,-21,-57,-79,-127,103,13,113,79,62,-16,-39,-82,-108,115,93,119,26,-13,-47,-67,-110,61,21,0,36,-55,-113,-20,-39,52,6,44,2,-16,-118,-86,-106,110,77,96,35,2,-67,-56,-87,-113,124,50}, 92) +
                com.pp.gossiphub.Guard.d(new byte[]{-20,-48,-4,-42,104,95,120,88,-27,-47,-73,-110,96,85,127,65,-29,-60,-81,-103,101,79,61,9,-84,-123,-21,-112,102,66,33,45,26,-78,-110,-74,-97,107,95,50,17,-12,-39,-74,-127,59,16,96,29,-23,-49,-86,-104,109,7,105,1,-22,-41,-80,-117,113,10,31,113,14,-8,-40,-69,-117,124,24,23,27,-16,-63,-67,-104,116,0,42,12,-8,-54,-27,-57,101,78,37,23,-21,-59,-73,-113,42,63,17,46,24,-8,-37,-85,-100,56,114,58,23,-26,-33,-76,-98,123,93,98,66,-26,-61,-86,-102,104,64,48,10,-87,-126,-13,-34,-48,122,88,42,84,-12,-52,-76,-101,54,73,40,83,-26,-61,-91,-118,4}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{6,-31,-55,-81,-1,-39,70,115,16,39,-71,-17,-66,-122,112,80,115,21,-16,-35,-86,-50,105,77,63,11,-91,-120,-78,-107,96,86,28,6,-28,-128,-103,-2,-104,100,79,63,11,-10,-42,-70,-43,96,65,51,18,-11,-36,-23,-25}, 99) +
                com.pp.gossiphub.Guard.d(new byte[]{-103,-70,73,110,2,88,-93,-116,-90,-128,116,126,17,46,5,-24,-50,-68,-107,56,67,38,17,-31,-63,-2,-64,32,93,40,24,-1,-61,-89,-113,116,121,54,23,-30,-53,-91,-50,-121,115,81,123,113}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{90,52,81,-53,-113,-29,-117,44,9,110,58,-37,-26,-113,-95,38,3,31,90,-96,-21,-42,-72,-110,17}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{82,-79,-39,-87,-50,101,73,42,14,-87,-123,-92,-58,49,4,97,70,-46,-13,-2,-105,-71,62,27,104,71,-73,-45,-77,-125,59,93,39,29,-4,-113,-78,-51,107,89,47,25,-88,-118,-73,-59,35,98,0,57,-89,-65,-104,-5,-36,120,85,52,21,-10,-40,-79,-44,62,68,113,17,-19,-42,-1,-108,102,70,105,86,-88,-62,-96,-110,44,76,52,12,19,-66,-113,-30,-35,43,2,120,3,-2,-48,-70,-7}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{83,-78,-111,-16,-114,108,85,126,19,-25,-59,-24,-59,34,118,23,34,-53,-27,-30,-1,-47,121,93,47,27,-74,-44,-72,-107,116,88,124,6,-4,-64,-32,-79,126,95,42,3,-19,-122,-65,-117,105,4,113,92,-82,-60,-38,-88,-46,114,78,54,21,-72,-111,-16,-43,103,86,54,81,-67,-58,-18,-49,35,15,26,34,-49,-120,-94,-57,36,12,38,0,-12,-2,-111,-79,-109,120,91,53,87,-29,-37,-91,-37,76,65,34,17,-26,-54,-29,-108,102,70,105,78,-95,-122,-67,-119,111,16,32,2,7,-66,-110,-72,-102,110,88,119,27,-7,-42,-75,-97,61,69,61,31,-95,-14,-65,-104,107,64,44,73,-2,-56,-88,-61,32,5,19,12,63,-44,-8,-7,-38,43,6,120,18,-16,-62,-4,-100,100,92,35,78,-85,-118,-21,-113,106,64,40,70,-94,-1,-116,-87,92,0,121,50,8,-17,-45,-65,-99,56,118,20,45,-76,-32,-127,-80,89,107,110,8,-30,-33,-72,-112,40,15,7,11,-32,-47,-83,-120,100,63,15,111,87,-78,-99,-45}, 115) +
                com.pp.gossiphub.Guard.d(new byte[]{5,100,67,-94,-45,-83,-1,-45,123,28,116,30,-8,-52,-74,-39,121,91,48,19,-3,-97,-69,-125,125,3,20,25,-6,-55,-82,-126,43,92,46,14,-117}, 37) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-48,106,66,36,10,-85,-51,-69,-115,119,6,104,21,-93,-128,-27,-80,-76,89,31,124,89,-66,-22,-117,-74,95,113,118,83,-96,-113,-1,-117,107,91,99,5,-1,-59,-92,-36,38,81,44,6,-20,-85}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{21,116,83,-78,-62,-75,-117,46,0,37,75,-88,-122,-20,-73,77,98,107,7,-96,-127,-30,-5,-83,78,125,18,62,-69,-104,-27,-56,58,80,54,4,-66,-34,-70,-126,97,12,55,22,-87,-36,-75,-109,96,46}, 53) +
                com.pp.gossiphub.Guard.d(new byte[]{79,-82,-115,-20,-114,105,65,39,71,-95,-2,-117,-88,95,1,6,51,11,-18,-44,-66,-98,57,96,26,58,-75,-25,-128,-77,88,116,111,11,-29,-40,-71,-109,46,34}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{97,64,25,-9,-73}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{99,66,-30,-56,-48,-87,-109,60,10,106,73,-88,-115,-25,-59,36,3,114,83,-76,-4,-99,-84,69,111,104,73,-70,-103,-23,-127,97,85,109,15,-11,-13,-46,-26,-36,120,82,52,23,-13,-106,-29,-60,35,18,115,84,-36,-3,-116,-91,79,8,105,90,-71,-119,-95,-127,117,13,47,21,19,-14,-122,-4,-119,127,74,44,24,-28,-48,-73,-100,124,17,114,75,-35,-2,-115,-94,78,11,104,89,-87,-63,-95,-107,45,79,53,51,18,-67,-114,-27,-36,40,24,43,10,-75,-64,-95,-121,116,58}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{-48,-68,-2}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-15,-106,-114,-44,49,22,3,53,-58,-32,-98,-72,74,102,5,45,-61,-124,-27,-39,35,5,112,71,95,-61,-122,-4,-113,114,92,54,125}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{123,90,-54,-15,-109,-53,49,28,35,31,-79,-39,-95,-99,121,77,39,6,-92,-53,-75,-125,100,80,38,66,-84,-13,-97,-4,-39,72,116,14,56,-44,-107,-10,-40,125,19,49,30,-3,-127,-81,-125,104,89,37,0,-20,-119,-80,-128,106,71,43,15,-25,-65,-116,-29,-38,42,26,37,88,-16,-60,-80,-124,51,31,62,53,-81,-119,-106,-36,38,19,20,67,-96,-122,-71,-60,119,67,40,12,95,-77,-45,-4,-54,51,51}, 91) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-128,-42,-72,-35,71,27,119,23,-72,-107,-14,-90,93,119,112,81,-51,-108,-18,-103,100,78,36,99}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{83,-78,-111,-16,-90,74,117,113,91,-128}, 115) +
                com.pp.gossiphub.Guard.d(new byte[]{28,123,90,-71,-34,-72,-124,53,114,115,27,-1,-112,-19,-54,79,109,0,72,-90,-126,-23,-121,117,79,120,66,-27,-49,-75}, 60) +
                com.pp.gossiphub.Guard.d(new byte[]{-78,-111,-16,-49,46,13,23,75,-89,-49,-24,-59,34,99,102,67,-33,-127,-68,-93,-34,126,83,53,14,-16,-42,-94,-109,31}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{60,27,122,89,-72,-105,-123,-81,41,23,122,6,-13,-113,-29,-114,44,23,106,75,-84,-31,-28,-59,120,3,54,19,-96,-78,-38,-3,-37,59,102,43,36,-7,-111,-4,-2}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{100,67,-94,-127,-32,-1,-114,112,28,50,20,-22,-52,-74,-102,121,25,36,0,-8,-60,-86,-50,32,127,107,72,-83,-5,-99,-60,37,6,103,49,-56,-28,-99,-2,-33,111,100,126,2,-47,-13,-114,-120,58,82,34,26,-78,-113,-20,-55,74,9,106,87,-89,-61,-93,-109,43,77,55,13,-20,-65,-116,-29,-38,42,48}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-51,44,11,106,73,-63,-29,-98,-40,32,11,106,40,-60,-57,-98,-10,-36,42,19,112,114}, 206) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-65,-98,-3,-104,116,84,60,114}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{25,120,87,-74,-36,-78,-45,98,92,112,6,-32,-34,-72,-118,102,69,101,4,-23,-56,-87,-118,118,1,98,123,45,-44,-8,-7,-38,39,23,51,19,-29,-101,-67,-121,125,92,111,92,-77,-118,-6,-47,41,92,47,3,-21,-82}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-21,-54,41,8,103,3,-26,-52,-84,-62,38,123,112,21,32,-68,-23,-65,-112,118,68,34,20,-8,-33,-73,-107,48,104,33,30,-1,-62,-70,-55,64,70,52,7,-21,-47,-30,-126,108,122,95,51,16,-30,-102,-12,-58,55,80,39,17,-32,-38,-15,-79,65,106,31,35,-62,-18,-106,-95,67,6,36,7,-9,-53,-73,-123,-34,57,55}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-121,-26,-59,97,79,49,4,-118}, 136) +
                com.pp.gossiphub.Guard.d(new byte[]{-67,-100,-5,-38,57,24,50,21,-3,-37,-13,-43,74,103,14,60,-61,-15,-21,-72,108,65,41,21,-15,-59,-81,-114,33,70,94,55,17,-7,-33,-6,27,-104,-93,118,52,-60,-8,-95,-47,99,78,56,8,-24,-117,-85,-99,40,8,34,4,-16,-62,-19,-115,111,124,95,49,83,-17,-41,-87,-41,112,94,10,21,-29,-39,-114,-110,110,69,106,102}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{-69,-102,-7,-40,113,95,95}, 155) +
                com.pp.gossiphub.Guard.d(new byte[]{-120,-25,-128,108,46}, 168) +
                com.pp.gossiphub.Guard.d(new byte[]{-118,-23,-127,97,6,30,68,-82,-58,-31,-62,-37,81,127,30,36,-40,-8,-109,-43,54,104,116,85,-76,-111,-117,-49,35,67,108,73,-82,-127,-92,-108,38,8,5,67,-96,-123,-113,-99,-68,66,126,26,49,-69,-104,-27,-56,58,80,54,4,-66,-34,-70,-126,97,5,105,74,-44,-109,-25,-110,109,65,45,104}, 170) +
                com.pp.gossiphub.Guard.d(new byte[]{29,124,91,-70,-44,-77,-109,127,71,116,94,-30,-111,-14,-64,125,73,47,10,-8,-51,-25,-90,104,65,54,12,-21,-59,-17,-80,-100,127,19,127,42,-46,-1,-11,-42,51,18,115,31,-25,-112,-19,-54,66,110,9,53,-53,-23,-116,-60,42,14,99,64,-82,-45,-37,-67,-100,110,95,117,56,-10,-45,-92,-102,125,87,125,30,-14,-51,-31,-55,92,96,13,70,-86,-121,-12,-37,43,71,39,23,-81,-15,-53,-79,-112,59,70,37,88,-29,-60,-96,-111,25}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{-97,-2,-101,117,49}, 191) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-42,103,89,115,95,-29,-42,-17,-52,41,110,10,33,-85,-120,-27,-62,74,102,1,61,-61,-31,-12,-4,-35,46,5,117,29,-3,-63,-7,-101,97,95,62,123}, 215) +
                com.pp.gossiphub.Guard.d(new byte[]{-35,-69,-97,115,20,8,82,-68,-34,-17,-52,41,127,15,33,-85,-120,-102,-58,35,2,99,57,-95,-126,-101,-115,-71,87,25,122,84,-12,-46,-10,-57,33,19,15,81,-94,-111,-31,-119,105,93,101,7,-3,-53,-86,-34,36,87,42,4,-18,-107}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{-25,-58,118,65,55,22,-24,-50,-40,-83,-35,108,78,46,89,-21,-46,-75,-128,102,86,114,16,-2,-53,-68,-126,101,79,21,0,-20,-121,-28,-63,74,102,21,62,-56,-38,-26,-1,-36,41,4,118,28,-14,-64,-6,-102,102,94,61,122}, 199) +
                com.pp.gossiphub.Guard.d(new byte[]{-125,-30,-124,99,119,81,125,94,-64,-11,-110,-91,55,99,37,16,-14,-58,-76,-108,47,79,35,8,-7,-59,-96,-116,88,79,33,68,-82,-100,-31,-60,-79,91,106,3,51,-33,-31,-6,-3}, 163) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-86,-24}, 164) +
                com.pp.gossiphub.Guard.d(new byte[]{10,-25,-119,-82,-120,116,70,33,78,-15,-43,-81,-81,-34,126,83,54,84,-2,-41,-72,-111,121,81,125,19,-1,-44,-67,-127,100,72,101,26,-27,-55,-66,-56,98,69,46,7,-14,-128,-127,-15,-103,121,77,117,23,-19,-37,-70,-43,38,13,116,64,-102}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{98,92,112,12,-30,-56,-83,-103,42,74,39,10,-88,-62,-85,-116,101,77,37,113,31,-13,-40,-87,-107,112,92,121,6,-7,-43,-86,-36,118,81,34,11,-2,-116,-11,-59,109,77,49,73,-21,-47,-81,-114,33,18,1,120,76,-68,-57,-90,-39,108,69,35,16,-98}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{63,16,-68,-35,-75,-117,123,82,123,6,-32,-36,-94,-47,115,64,35,67,-21,-60,-91,-114,100,66,104,4,-22,-57,-80,-114,105,123,16,58,17,-24,-102,-25,-41,115,83,35,91,-3,-57,-67,-100,47,28,115,74,-70,-96}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-128,44,77,37,27,-21,-62,-21,-106,112,76,50,65,-29,-16,-45,-13,-101,116,85,62,20,-14,-104,-76,-102,119,64,62,25,-21,-128,-84,-120,120,79,59,30,-18,-59,-96,-105,45,67,49,9,95,-96,-110,-72,-98,108,22,54,2,-6,-39,-12,-63,44,23,97,101}, 206) +
                com.pp.gossiphub.Guard.d(new byte[]{-23,-54,-26,-125,107,81,33,4,-83,-20,-54,-78,-116,59,89,54,21,-71,-41,-69,-112,97,93,56,20,-95,-49,-87,-97,110,88,63,1,-28,-61,-74,-54,98,82,40,64,65,-79,-39,-71,-115,53,87,45,27,-6,-107,-26,-51,52,0,90}, 136) +
                com.pp.gossiphub.Guard.d(new byte[]{68,46,18,95,-39,-16,-113,-92,94,112,10,87,-1,-37,-12,-36,118,80,36,14,-95,-55,-83,-97,107,6,43,8,-21,-117,-93,-116,109,70,44,58,80,-4,-46,-65,-120,118,81,51,88,-14,-39,-96,-46,62,84,46,26,-20,-125,-66,-103,108,90,104,86,-86,-57,-84,-113,47,71,80,49,26,-16,-34,-12,-104,118,83,36,26,-3,-41,-4,-106,125,92,117,77,-24,-60,-64}, 34) +
                com.pp.gossiphub.Guard.d(new byte[]{56,23,13,85,-71,-41,-14,-45,52,104,3,62,-45,-17,-125,-69,42,7,27,69,-8,-33,-30,-126,111,113,74,52,18,-18,-33,-45}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{8,103,39,-63,-5,-101,-81,77,29,29,122,58,-47,-24,-123,-67,81,101,121,6,-4,-46,-96,-108,116,112,62,31,-23,-51,-71,-58,105,67,47,1,-37,-48,-89,-107,116,118,80,58,15,-75,-62,-76,-108,53,60}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-48,102,72,109,55,-85,-121,-81,-56,37,2,4,32,-36,-6,-116,-84,-35,62,96,103,91,-18,-47,-67,-103,28}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-61,34,1,51,58,26,-67,-111,-78,-38,59,75,120,42,-67,-38,-78,-97,116,13,19,76,-20,-56,-94,-114,86,67,34,31,-39,-122,-104,-68,63,125,21,96,33,-75,-32,-124,-59,69,29,121,41,-91,-105,-100,-76,71,112,15,41,-93,-119,-22,-53,44,102,2,58,-36,-18,-114,-61,32,45,0,114,24,-2,-52,-10,-106,98,90,57,84,-17,-50,-15,-126,98,14,96,10,-85,-120,-19,-87,67,121,29,41,-49,-128,-53}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{15,110,11,-27,-95}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{54,21,38,30,-78,-100,-74,-49,44,9,11,38,-39,-10,-116,-82,84,7,107,16,-22,-64,-78,-70,-102,66,76,41,31,-1,-53,-8,-36,116,68,35,45,-30,-43,-69,-60,35,84,38,6,-87,-118,-29,-95,72,119,28,38,-56,-14,-99,-15,-114,116,90,40,28,-4,-24,-90,-121,113,85,33,94,-13,-64,-93,-61,107,68,37,14,-28,-62,-24,-124,106,71,48,14,-23,-5,-112,-70,-111,104,20,56,8,-25,-33,-79,-38,107,95,61,80,-83,-118,-118,-95,88,117,13,33,-43,-124,-22,-105,107,67,51,5,27,-63,-51,-82,-98,124,74,119,16,-9,-40,-79,-128,56,31,40,2,-30,-115,-18,-49,77,100,27,56,-62,-20,-106,-63,45,69,33,43,31,-1,-35,-88,-97,106,23,48,23,-8,-47,-96,-83,59,30,43,12,-89,-116,-23,-50,78,101,20,57,-63,-19,-111,-64,46,68,94,42,28,-2,-38,-87,-100,107,24,124,20,-28,-61,-95,-108,100,5,110,95,-78,-124,-82,-116,126,8,40,16,-24,-49,-30,-99,124,63,74,47,9,-2,-80}, 22) +
                com.pp.gossiphub.Guard.d(new byte[]{14,-26,-58,-94,-20}, 106) +
                com.pp.gossiphub.Guard.d(new byte[]{93,35,77,-95,-39,-84,-55,39,67,39,17,-27,-116,-73,-110,101,109,97,57,25,-76,-118,-10,-101,120,91,123,19,-4,-35,-74,-100,106,0,44,2,-17,-40,-90,-127,99,8,36,0,-16,-57,-77,-106,-106,125,88,47,85,-5,-55,-79,-40,101,93,53,1,-9,-43,-113,-97,124,72,42,24,-91,-125,-24,-56,98,68,48,2,-83,-44,-77,-70,-116,66,88,62,85,-87,-105,-76,-103,120,26,50,28,-11,-62,-96,-121,105,2,42,14,-6,-51,-75,-112,108,71,38,17,-81,-63,-49,-73,-46,111,83,59,11,-3,-45,-119,-123,102,86,52,2,-65,-123,-18,-33,50,4,46,12,-2,-120,-88,-112,104,79,98,29,-4,-65,-54,-81,-119,126,48}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{9,-24,-62,-90,-56,37,125,10,47,-34,-126,-128,-107,-117,113,16,46,20,-18,-40,-84,-110,114,21,21,23,-78,-8,-108,-49,35,19,108,79,-60,-20,-97,-72,71,97,102,105}, 108) +
                com.pp.gossiphub.Guard.d(new byte[]{38,1,-23,-49,-97,-7,-90,83,112,7,89,-37,-37,-77,-108,102,86,54,81,-47,-33,-66,-66,105,95,3,13,-88,-127,-26,-75,104,66,59,65,-57,-2,-45,-72,-113,59,91,44,12,-8,-101,-71,-101,116,91,63,80,-20,-62,-88,-115,101,70,48,79,-115}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{-67,-108,126,90,116,84,-42,-2,-98,-86,81,127,9,56,-49,-3,-17,-19}, 216);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-70,-43}, 151), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{15,59,-38,-99,-26}, 74)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-18,-72,-101,103,85,124,69}, 171)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-28,-124,-84,87,117,3,54,-63,-9}, 140));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-116,-55,-18,-53,102,3,122,3,-92,-111,96,-65,-40,45,92,125,69,-7,-98,-17,-106,50,51,51,84,-114,16,-81,-56,24,76,109,90,-23,-113,-58,-122,35,12,-29,-54,83,79,80,42,84}, 204), com.pp.gossiphub.Guard.d(new byte[]{54,-26,-113,-109,-107,-111,62,124,41,15,-11,-103,-102,-106,120,21,18,26,-22,-111,-8,-67,97,66,56,66}, 100))));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{70,92,61,5,-80,-50,-83,-114,105,88,57,73,-18,-58,-81,-119,97,71,98,73,-25,-19,-33,-77,-120,59,105,12,88,-25,-45,-89,-103,122,65,34,25,-32,-64,-19,-123,101,10,4,9,-32,-49,-74,-113,35,13,97,43,26,-20,-45,-71,-105,73,108,120,88,-74,-12,-124,-110,102,82,56,70}, 20) : logTxt);
                tvLog.setTextColor(ok ? 0xFF047857 : 0xFFDC2626);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{117,19,116,-46,-15,-106,-38,-114,42,33,43,76,-69,-56,-31,-39,101,2,86,2,-90,-89,31,-66,-37,36,91,124,85,56,-41,-16,-59,116,21,109,17,-74,-105,-82,-54,11,75,108,118,40,-57,-32,-35,100,5,108,1,-89,-110,-34,-5,-42,123,28,113,24,-80,-69,-75,-46,59,-109,-15,16,-87,-95,-83,-54,29,74,111,64,39,97,42,23,-16,-53,-79,-64,-73,127,79,62,20,-24,-103,56,81,-116,-43,-14,-51,114,23,98,15,-87,-84,108,-117,44,60,40,65,-74,-59,-29,-30,98,7,104}, 149),
                            com.pp.gossiphub.Guard.d(new byte[]{105,59,1,-32,-117,-117,-100,124,72,102,39,-27,-51,-30,-77,101,108,91,41,92,-33,-43,-73,-99,54,22,25,21,-26,-36,-78,-104,47,105,34,31,-8,-61,-71,-56,79,71,55,6,-20,-48,-31,-125,-109,123,92,50,23,-29}, 47))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,91,-22,-114,-55,-121,32,58,-28,3,-92,-117,-96,-7,-64,125,26,107,26,-65,-106,-73,-48,42,84,117,68,-15,-106,-25,78,109,10,109,10,-81,-105,-89,-64,45,-124,35,68,-83,-64,-103,-32,93,124,29,104,25,-66,-96,118,-107,50,21,50,86,-105,-49,-24,-5,108,12,75,9,-82,-113}, 173), com.pp.gossiphub.Guard.d(new byte[]{-105,-99,111,67,56,75,-40,-58,-89,-109,38,85,33,17,-17,-56,-77,-84,-105,114,82,123,92,-71,-37,-65,-109,118,95,115,30,-2,-41}, 208))));
                }
            });
        }).start();
    }

    private void checkPendingOtaPopups() {
        if (isFinishing() || isDestroyed() || splashView == null || splashView.getVisibility() == View.VISIBLE) return;
        if (Guard.isAdminBuild()) {
            if (dashboardView != null) dashboardView.setVisibility(View.VISIBLE);
            return;
        }
        if (otaMaintMode) {
            try { stopService(new Intent(this, OverlayService.class)); } catch (Throwable ignored) {}
            if (activeUpdateDlg != null && activeUpdateDlg.isShowing()) {
                try { activeUpdateDlg.dismiss(); } catch (Throwable ignored) {}
            }
            if (dashboardView != null) dashboardView.setVisibility(View.INVISIBLE);
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{38,-10,-43,-28,-118,113,1,35,42,12,-17,-39,-75,-114,117,65,119,3,-5,-48,-74,-128,49,93,46,7,-29,-40,-82,-124,104,70,36,3,-85,-124,-109,-114,100,65,76,59,93,-1,-45,-65,-102,115,23,52,20,-9,-40,-14,-126,127,64,32,67}, 103) : otaMaintMsg;
            if (activeMaintDlg != null && activeMaintDlg.isShowing()) {
                if (tvMaintMsgBody != null) tvMaintMsgBody.setText(msg);
            } else {
                maintDialogShown = true;
                showMaintenanceDialog();
            }
            return;
        }
        if (activeMaintDlg != null && activeMaintDlg.isShowing()) {
            try { activeMaintDlg.dismiss(); } catch (Throwable ignored) {}
            maintDialogShown = false;
        }
        if (isUpdateRequired()) {
            try { stopService(new Intent(this, OverlayService.class)); } catch (Throwable ignored) {}
            if (dashboardView != null) dashboardView.setVisibility(View.INVISIBLE);
            if (activeUpdateDlg == null || !activeUpdateDlg.isShowing()) {
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-6,-6,-105,125,64,118,0,-28,-41,-77,-123,117,15,39,30,-84,-39,-81,-104,125,78,52,0,-32,-125,-74,-114,32,124,81,51,8,-14,-44,-84,-99,55,67,38,29,-3,-43,-15,-96,95,14,1,36,-37,-124}, 187);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{110,90,41,93,-5,-38,-73,-100,56,16}, 32) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-12,-46,55,16,42,0,-22,-59,-91,-113,41,93,55,2,-28,-48,-90,-111,33,65,77,59,93,-18,-34,-69,-99,97,22}, 211);
                        break;
                    }
                }
                showUpdateDialog(headline, true);
            }
        } else {
            if (activeUpdateDlg != null && activeUpdateDlg.isShowing()) {
                try { activeUpdateDlg.dismiss(); } catch (Throwable ignored) {}
            }
            if (dashboardView != null && isAccountLoggedIn()) {
                dashboardView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showMaintenanceDialog() {
        if (isFinishing() || isDestroyed()) return;
        if (activeMaintDlg != null && activeMaintDlg.isShowing()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(18));
        box.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFFECACA, 1));
        TextView t = new TextView(this);
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,122,1,-90,-95,-34,-5,-52,123,29,84,24,-79,-101,-75,-46,45,82,119,64,47,-50,-21,-62,107,13,78,8,-95,-95,-91,-62,43,66,103,127,31,-71,-70,-68,-35,50,89,127,112,-10,-109,-4,-109,53,60,48,73,-74,13,-84,-51,16,73,110,89,-26,-125,-10,-125,37,32}, 132), com.pp.gossiphub.Guard.d(new byte[]{73,92,42,1,-13,-57,-12,-66,115,88,62,27,-21,-61,-83,-123,105,76,104,38,-27,-47,-83,-107,103}, 26))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{62,-18,-51,-4,-110,105,25,59,2,-28,-57,-79,-99,102,93,41,79,-5,-61,-88,-114,120,9,37,6,-17,-53,-80,-122,108,64,46,60,27,-77,-100,-117,-106,124,89,36,19,-75,-41,-69,-105,114,91,111,12,-20,-49,-96,-54,122,71,40,8,-85}, 127) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{39,-7,-55,-53,-2,-68,108,75}, 98), 0xFFDC2626, 0xFFB91C1C, v -> finish());
        box.addView(t);
        box.addView(m);
        box.addView(bExit);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnKeyListener((d, keyCode, event) -> keyCode == android.view.KeyEvent.KEYCODE_BACK);
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        activeMaintDlg = dlg;
        dlg.show();
    }

    private void showUpdateDialog(String headline, boolean forceBlocking) {
        if (isFinishing()) return;
        if (activeUpdateDlg != null && activeUpdateDlg.isShowing()) return;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(18));
        box.setBackground(cardBg(0xFFFFFFFF, 22, 0xFFE0E7FF, 1));
        box.setElevation(dp(12));

        // Top pill badge
        TextView topPill = new TextView(this);
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{108,1,17,58,-36,-24,-108,-88,64,24,2,38,-47,-11,-121,-73}, 33)));
        topPill.setTextColor(0xFF4F46E5);
        topPill.setTextSize(10.5f);
        topPill.setTypeface(Typeface.DEFAULT_BOLD);
        topPill.setPadding(dp(10), dp(4), dp(10), dp(4));
        topPill.setBackground(cardBg(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        topPill.setLayoutParams(tpLp);
        box.addView(topPill);
        box.addView(space(12));

        // Logo + Title row
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView uLogo = new ImageView(this);
        uLogo.setImageResource(R.drawable.app_icon);
        uLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams ulLp = new LinearLayout.LayoutParams(dp(50), dp(50));
        ulLp.setMarginEnd(dp(12));
        uLogo.setLayoutParams(ulLp);
        clipRounded(uLogo, 12);

        LinearLayout hTxt = new LinearLayout(this);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{93,87,38,80,-38,-34,-87,-115,127,79,105,58,-30,-57,-95,-99,34}, 19));
        t.setTextColor(0xFF0F172A);
        t.setTextSize(18.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView sub = new TextView(this);
        sub.setText(headline);
        sub.setTextColor(0xFF64748B);
        sub.setTextSize(12);
        hTxt.addView(t);
        hTxt.addView(sub);
        headRow.addView(uLogo);
        headRow.addView(hTxt);
        box.addView(headRow);
        box.addView(space(12));

        // Version comparison pill strip
        String curVer = getAppVersionName();
        String curBid = Guard.getLocalBuildId(this);
        String newVer = otaLatestVerName.isEmpty() ? curVer : otaLatestVerName;
        String verDiffText = !curVer.equals(newVer)
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{68,-93,-126,35,126,107,62,29,124,13}, 100) + newVer + com.pp.gossiphub.Guard.d(new byte[]{71,-82,-25,-79,-118,110,69,96}, 103) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{82,115,48,109,-50,67,73,60,74,-39,-55,-77,-123,109}, 114) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{-8,-44}, 216) + otaLatestBuildId));
        TextView tvVerStrip = new TextView(this);
        tvVerStrip.setText(iconTxt(VectorIcons.ICON_ROCKET, 0xFF059669, verDiffText));
        tvVerStrip.setTextColor(0xFF059669);
        tvVerStrip.setTextSize(12);
        tvVerStrip.setTypeface(Typeface.DEFAULT_BOLD);
        tvVerStrip.setGravity(Gravity.CENTER);
        tvVerStrip.setPadding(dp(12), dp(8), dp(12), dp(8));
        tvVerStrip.setBackground(cardBg(0xFFECFDF5, 10, 0xFFA7F3D0, 1));
        box.addView(tvVerStrip);
        box.addView(space(10));

        // What's new card
        LinearLayout notesCard = new LinearLayout(this);
        notesCard.setOrientation(LinearLayout.VERTICAL);
        notesCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        notesCard.setBackground(cardBg(0xFFF8FAFC, 12, 0xFFE2E8F0, 1));
        TextView nHdr = new TextView(this);
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{21,9,-31,-21,-103,-82,-36,85,95,46,88,-2,-40,-11,-96,123,91,34,80,-38,-34,-87,-115,127,79}, 66)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{119,59,13,-3,-60,-94,-43,115,82,63,20,-29,-125,-18,-124,97,91,56,6,-2,-62,-85,-128,106,87,49,65,-90,-65,-51,-72,-97,110,72,48,12,-18,-106,-96,-124,119,83,37,21,-4,-114,-92,-126,104,70,60,12,-30,-62,-21}, 59));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-94,37,102,-89,4,13,7,-10,-128,-8,-65,-112,121,1,122}, 168)).append(g.title);
            }
        }
        nBody.setText(nb.toString());
        nBody.setTextColor(0xFF475569);
        nBody.setTextSize(12);
        nBody.setLineSpacing(dp(2), 1.0f);
        nBody.setPadding(0, dp(4), 0, 0);
        notesCard.addView(nHdr);
        notesCard.addView(nBody);
        box.addView(notesCard);
        box.addView(space(12));

        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setVisibility(View.GONE);
        box.addView(pb);

        final TextView tvProg = new TextView(this);
        tvProg.setTextColor(0xFF4F46E5);
        tvProg.setTextSize(12);
        tvProg.setTypeface(Typeface.DEFAULT_BOLD);
        tvProg.setGravity(Gravity.CENTER);
        tvProg.setPadding(0, dp(5), 0, dp(10));
        tvProg.setVisibility(View.GONE);
        box.addView(tvProg);

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnKeyListener((d, keyCode, event) -> keyCode == android.view.KeyEvent.KEYCODE_BACK);
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        String resolvedUrl = otaDownloadUrl;
        if (resolvedUrl == null || resolvedUrl.trim().isEmpty()) {
            JSONObject cfg = Guard.getVaultConfig(this);
            if (cfg != null) {
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-70,116,86,32}, 167), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{-67,-63,-96,-80,98,69,60,52,-21,-39,-93,-56,86,117,27,47,-54,-15,-97,-119,-49,51,93,43,17}, 146);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{93,87,32,24,-7,-37,-78,-106}, 25)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{107,40,22,-4,-124,-106,-80,77}, 40)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,102,6,-93,-102,-93,-60,8,64,25,118,29,-70,-119,-70,-34,19,87,112,84,52,-45,-12,-61,112,9,113,13,-86,-87,-86,-49,29,-121,38,67,-82,-61,-28,-33,96,57,45,61,91,-124,-38,-1,-58,-73,86,115,91,-13,-108,-17,-112,40,49,45,74,-93,-54,-17,-41}, 137), com.pp.gossiphub.Guard.d(new byte[]{-33,-43,-82,-106,123,89,52,16,-77,-25,-125,-68,47,91,35,13,-3,-53,-96,-124,102,68,41,1}, 155))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{120,23,70,-55,-20,-109,-62,84,80,91,63,9,-7,-101,-113,-85,84}, 40), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{121,54,8,-2,-45,-79,-43,51,125,33,21,-31,-114,-92,-126,43,105,33,26,-24,-53,-96,-53,65,80,46,23,12,-5,-49,-4,-113,117,25,60,24,-31,-37,-72,-100,115,85,106,101}, 58) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-8,-75,-119,113,82,50,84}, 187)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{52,-73,-124,35,68,-77,-64,-103,-31,-99,58,57,58,95,-115,23,-74,-45,1,83,116,91,-16,-119,-15,77,108,13,115,9,-81,-72,-90,-62,3,67,100,122,-32,-72,-71,124,92,123,28,117,24,-80,-69,-75,-46,35,82,119,78,-17,-120,-60,-116,45,54,41,78,-71,-58,-29,-44,99,5,70,-64,31,-72,-105,-68,-36,29,89,126,79,-10,-110,-39,-109,52,46,-16,15,-88,-72,-84,-51,58,73,111,96,38,-59,-30,-28,98,7,104,63,88,-91,-36,-4,-9,121,30,72,22,-77,-122,115,-110,55,37,47,72,-67,-52,-20,-21,105,14,111}, 102), com.pp.gossiphub.Guard.d(new byte[]{-40,-101,-24,-78,84,105,100,0,-19,-47,-87,-70,-102,60,28,11,27,-22,-52,-78,-42,124,90,115,16,-29,-33,-72,-99,104,94,107,30,-26,-120,-82,-120,118,80,34,14,-19}, 138))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{52,-7,-59,-83,-45,71,99,28}, 119)));
            }, 2200L);
        });

        updBtnRow.addView(btnUpd);
        updBtnRow.addView(btnCopyUrl);
        box.addView(updBtnRow);
        activeUpdateDlg = dlg;
        dlg.show();
    }

    private LinearLayout makeActionBoxTile(
            int fill, int stroke,
            int iconBg, int iconKind, int iconColor,
            String title, int titleColor,
            String sub, int subColor,
            View.OnClickListener oc) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(8), dp(13), dp(8), dp(13));
        box.setBackground(roundBox(fill, 14, stroke, 1));
        box.setElevation(dp(2));
        box.setMinimumHeight(dp(92));
        box.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout icoWrap = new FrameLayout(this);
        icoWrap.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        icoWrap.setBackground(roundBox(iconBg, 10, 0, 0));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(VectorIcons.make(iconKind, iconColor));
        iv.setLayoutParams(new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        icoWrap.addView(iv);

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextColor(titleColor);
        tvT.setTextSize(12.5f);
        tvT.setSingleLine(true);
        tvT.setGravity(Gravity.CENTER);
        tvT.setTypeface(Typeface.DEFAULT_BOLD);
        tvT.setPadding(0, dp(7), 0, dp(2));

        TextView tvS = new TextView(this);
        tvS.setText(sub);
        tvS.setTextColor(subColor);
        tvS.setTextSize(10f);
        tvS.setSingleLine(true);
        tvS.setGravity(Gravity.CENTER);

        box.addView(icoWrap);
        box.addView(tvT);
        box.addView(tvS);
        attachPressAnim(box);
        box.setOnClickListener(oc);
        return box;
    }

    private void styleActionBoxTile(LinearLayout box, int fill, int stroke,
            int iconBg, int iconKind, int iconColor,
            String title, int titleColor, String sub, int subColor) {
        if (box == null) return;
        box.setBackground(roundBox(fill, 14, stroke, 1));
        if (box.getChildCount() >= 3) {
            View v0 = box.getChildAt(0);
            if (v0 instanceof FrameLayout) {
                v0.setBackground(roundBox(iconBg, 10, 0, 0));
                if (((FrameLayout) v0).getChildCount() > 0 && ((FrameLayout) v0).getChildAt(0) instanceof ImageView) {
                    ((ImageView) ((FrameLayout) v0).getChildAt(0)).setImageDrawable(VectorIcons.make(iconKind, iconColor));
                }
            }
            if (box.getChildAt(1) instanceof TextView) {
                TextView t = (TextView) box.getChildAt(1);
                t.setText(title);
                t.setTextColor(titleColor);
            }
            if (box.getChildAt(2) instanceof TextView) {
                TextView s = (TextView) box.getChildAt(2);
                s.setText(sub);
                s.setTextColor(subColor);
            }
        }
    }

    private void refreshMenuToggleTiles() {
        boolean running = OverlayService.isRunning;
        int fill = running ? 0xFFFEF2F2 : 0xFFECFDF5;
        int stroke = running ? 0xFFFCA5A5 : 0xFF6EE7B7;
        int icoBg = running ? 0xFFDC2626 : 0xFF059669;
        int icoKind = running ? VectorIcons.ICON_CLOSE : VectorIcons.ICON_POWER;
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{123,21,52,-79,-3,-86,-128,120}, 52) : com.pp.gossiphub.Guard.d(new byte[]{107,35,23,-25,-64,-13,-65,116,94,58}, 56);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,121,20,-75,-102,-79,-41,2,78,107,75,43,-54,-17,-3,103,0,117,4,-91,-122,-95,-57,-8,-66,93,122,100,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-59}, 151), com.pp.gossiphub.Guard.d(new byte[]{12,22,-26,-107,-96,-100,50,114,60,0,-3,-56}, 88)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,14,36,68,-113,-63,-26,-19,-98,58,55,59,92,-122,-40,-15,-55,117,18,81,-46,-15,-106,-31,-114,42,43,43,76,-95,-56,-32,-25}, 103), com.pp.gossiphub.Guard.d(new byte[]{47,-28,-56,-89,-111,36,110,39,15,-11}, 105));
        int sCol = running ? 0xFFDC2626 : 0xFF047857;
        if (homeMenuBox != null) {
            styleActionBoxTile(homeMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
        }
        if (detailMenuBox != null) {
            styleActionBoxTile(detailMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
        }
    }

    private void toggleFloatingFromHome() {
        if (OverlayService.isRunning) {
            stopService(new Intent(this, OverlayService.class));
            OverlayService.isRunning = false;
            refreshMenuToggleTiles();
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,88,-14,-106,-35,-113,40,31,44,76,-127,-55,-18,-8,102,3,123,3,-92,-93,96,-65,-40,51,92,124,125,-7,-98,-1,-106,50,53,-13,18,-73,-100,-81,-56,37,76,108,103,-23,-114,-32,70,101,2,122,2,-90,-65,-33,-7,-6,124,29,65,25,-65,-80}, 181), com.pp.gossiphub.Guard.d(new byte[]{-43,-34,-66,-111,123,71,35,11,-85,-25,-84,-122,114,6,10,34,-59}, 147))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{36,6,-11,-47,-101,-124,99,76,37,0,23,-7}, 72), "").trim();
        GameEntry target = findGameById(lastId);
        if (target == null && !catalogGames.isEmpty()) target = catalogGames.get(0);
        if (target != null) {
            selectedGameId = target.id;
            selectedGameTitle = target.title;
            selectedGamePkg = target.pkg;
            selectedGameSub = target.subtitle;
            selectedGameMode = target.accessMode;
            selectedGameMinVer = target.minVer;
        }
        startPanel(false);
    }

    private void showLoadingToast(CharSequence msg) {
        if (bannerSpinAnim != null) bannerSpinAnim.cancel();
        if (ivBannerSpinner != null) {
            ivBannerSpinner.setVisibility(View.VISIBLE);
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{83,47,43,31,-23,-43,-76,-108}, 33), 0f, 360f);
            bannerSpinAnim.setDuration(720L);
            bannerSpinAnim.setRepeatCount(ObjectAnimator.INFINITE);
            bannerSpinAnim.setInterpolator(new LinearInterpolator());
            bannerSpinAnim.start();
        }
        tvBannerToast.setText(msg);
        bannerToast.animate().cancel();
        bannerToast.setAlpha(0f);
        bannerToast.setScaleX(0.92f);
        bannerToast.setScaleY(0.92f);
        bannerToast.setTranslationY(-dp(16));
        bannerToast.setVisibility(View.VISIBLE);
        bannerToast.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(260L).setInterpolator(new OvershootInterpolator(1.25f)).start();
        ui.removeCallbacks(hideBannerTask);
        ui.postDelayed(hideBannerTask, 12000L);
    }

    private void showToastPill(CharSequence msg) {
        if (bannerSpinAnim != null) bannerSpinAnim.cancel();
        if (ivBannerSpinner != null) ivBannerSpinner.setVisibility(View.GONE);
        tvBannerToast.setText(msg);
        bannerToast.animate().cancel();
        bannerToast.setAlpha(0f);
        bannerToast.setScaleX(0.92f);
        bannerToast.setScaleY(0.92f);
        bannerToast.setTranslationY(-dp(16));
        bannerToast.setVisibility(View.VISIBLE);
        bannerToast.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(260L).setInterpolator(new OvershootInterpolator(1.25f)).start();
        ui.removeCallbacks(hideBannerTask);
        ui.postDelayed(hideBannerTask, 4500L);
    }

    private TextView featureChip(String txt, int textColor, int fill) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(textColor);
        tv.setTextSize(10f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(4), dp(6), dp(4), dp(6));
        tv.setBackground(cardBg(fill, 8, 0, 0));
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    private View space(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        return v;
    }

    private View spaceW(int w) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(w), 1));
        return v;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(0xFFF1F5F9);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(6);
        lp.bottomMargin = dp(6);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView addCheckRow(LinearLayout parent, String label, String pillText) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextColor(0xFF1E293B);
        tvLbl.setTextSize(12.5f);
        tvLbl.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvPill = new TextView(this);
        tvPill.setText(pillText);
        tvPill.setTextColor(0xFF64748B);
        tvPill.setTextSize(11);
        tvPill.setTypeface(Typeface.DEFAULT_BOLD);
        tvPill.setPadding(dp(9), dp(3), dp(9), dp(3));
        tvPill.setBackground(cardBg(0xFFF1F5F9, 8, 0xFFE2E8F0, 1));

        row.addView(tvLbl);
        row.addView(tvPill);
        parent.addView(row);
        return tvPill;
    }

    private void setPill(TextView tv, CharSequence text, int textColor, int fill, int stroke) {
        tv.setText(text);
        tv.setTextColor(textColor);
        tv.setBackground(cardBg(fill, 8, stroke, 1));
    }

    private Button makeGradBtn(CharSequence txt, int c1, int c2, View.OnClickListener oc) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13.5f);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(16), dp(13), dp(16), dp(13));
        b.setGravity(Gravity.CENTER);
        b.setBackground(gradBg(c1, c2, 12, 0, 0));
        b.setElevation(dp(2));
        attachPressAnim(b);
        b.setOnClickListener(oc);
        return b;
    }

    private void refreshChecks() {
        if (tvOverlayPill == null || btnPerm == null) return;
        boolean hasOverlay = (Build.VERSION.SDK_INT < 23) || Settings.canDrawOverlays(this);
        if (hasOverlay) {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-7,-90,-54,88,-46,-40,-76,-106,127,87,53}, 27), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-98,-118,107,73,41,15}, 208), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-20,-90,-120,111,64,35,7,-17,-119,-24,-53}, 175), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,5,52,84,-109,-47,-10,-16,-82,77,106,120,42,-55,-18,-53,102,2,69,3,-92,-103,-96,-8,-13,125,26,68,-38,-7,-98,-48,-106,51,42,51,85,-100,-48,-23,-14,109,10,116,10,-81,-128,103,-122,35,62,35,69,-122,-64,-103,-53,93,124,29,99,25,-66,-83,-74,-46,25,83,116,106,-16,-120,-55,67,-94,-123}, 119), com.pp.gossiphub.Guard.d(new byte[]{40,-30,-52,-85,-116,111,75,35,67,-48,-50,-81,-85,-34,59,28,25,21,-10,-53,-93,-42,84,87,48,23,-30,-61,-31,-64,35}, 107)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{81,-18,-59,-88,-114,124,85,120,20,-4,-38,-4,-127,100}, 126), com.pp.gossiphub.Guard.d(new byte[]{70,-5,-34,-75,-111,97,78,109,25,-30,-10,-48,-14,-113,110}, 105), com.pp.gossiphub.Guard.d(new byte[]{-28,-103,107,65,41,73,-10,-47}, 203), com.pp.gossiphub.Guard.d(new byte[]{27,32,7,-66,-46,-90,-128,34,95,62}, 52),
                com.pp.gossiphub.Guard.d(new byte[]{62,70,42,0,-23,-61,-71,-59,107,65,41,73,-10,-47}, 17), com.pp.gossiphub.Guard.d(new byte[]{64,-22,-52,-72,-118,37,72,44,5,-87,-50,-73,-106,45,67,41,49,81,-18,-55}, 111), com.pp.gossiphub.Guard.d(new byte[]{-20,-122,96,84,94,113,28,-8,-39,-11,-104,104,24,52,28,-6,-100,-95,-124}, 195), com.pp.gossiphub.Guard.d(new byte[]{-64,-89}, 179)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-30,-59}, 145);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-44,-77}, 167).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{6,-21,-50,-20,-116,101,109,89,56,27,-6,-41,-68,-117,57,81,58,7,-32,-37,-95,-104,110,92,47,3,-7}, 101);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{10,-29,-40,-71,-128,120,79,39,23,-26,-52,-80}, 109))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-49,-95,-33,35,82,40,4,16,-8,-99}, 166) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-1,-93,98,79,36,64,3,-30,-99,-84,-110,126,86,62,87}, 197) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{92,48,72,-78,-63,-71,-117,97,75,108}, 53) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-23,-128}, 196), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{99,92,48,78,-94}, 22));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-16,-81,-63}, 172))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{85,-23,-54,-72,-107}, 122)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{58,-31,-113}, 102))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{56,17,-2}, 85));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{61,16,-8,-41,-77,-105,125}, 94));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{38,4}, 84))) {
                                        accessOk = true;
                                    } catch (Throwable ignored2) {}
                                }
                            } catch (Throwable ignored2) {}
                        }
                    }
                } catch (Throwable ignored) {}
            }

            final boolean fOk = accessOk;
            final boolean fRun = gameRunning;
            runOnUiThread(() -> {
                if (fOk) {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{75,84,116,38,100,39,23,-21,-41,-91}, 169), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{25,21,-10,-53,-93,-42,80,90,52,27,-1,-43,-17,-68,104,77,47,19,-88}, 91)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{51,108,-100,14,31,25,-27,-60,-96,-122,96}, 209), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{41,-23,-53,-23,-79,109,78,52,127,86,-53,-15,-14}, 103), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{33,0,-48,-62,-91,-100,84,70,32,11}, 81), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{110,72,62,27,-11,-52,-65,-87,125,93,55,23,-50,-46,-70,-116,111,64,46}, 29), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{119,55,25,-7,-127,-6,-74,86}, 63)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{-117,-117,101,69}, 195)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{23,-32,-35,-66,-123,123,66,40,26,-27,-55,-73}, 112).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{72,37,4,-90,-54,-93,-105,99,70,37,0,-19,-6,-51,-13,-101,116,73,42,17,-25,-34,-76,-122,113,93,35}, 43).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{116,93,34,3,-26,-34,-91,-115,121,72,38,26}, 19)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{95,121,17,50,-44,-103,-115,-71,90,122,23,56,-41,-11}, 30)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{104,12,42,-49,-21}, 41)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,101,22,-77,-93,-77,-44,22,80,105,70,45,-52,-19,-64,105,15,74,6,-93,-108,-93,-59,30,64,24,85,29,-70,-89,-70,-33,48}, 153), com.pp.gossiphub.Guard.d(new byte[]{-33,-35,-74,-103,97,14,31,9,-6,-33,-96,-102,98,66}, 147)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{-5,-103,-78,93,125}, 183)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-80,-19,3,-113}, 82) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{100,36,-29,-52,-91}, 68) : com.pp.gossiphub.Guard.d(new byte[]{-16,-88,111,64,41,24}, 208)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-126,-128,-93,-85,87,107,25}, 162)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-92,-45,-12,-50,112,9,111,13,-86,-108,-86,-49,38,-121,38,67,-111,-61,-28,-47,96,56,63,61,90,-77}, 214), com.pp.gossiphub.Guard.d(new byte[]{-45,-59,-37,-69,-104,113,27,17,28,-31}, 129))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-65,-50,-21,-45,107,12,104,8,-95,-103,-91,-62,45}, 209), com.pp.gossiphub.Guard.d(new byte[]{-53,-3,-109,-77,80,121}, 153))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        }
        refreshSettingsResetUi();
    }

    private void showLicenseInfoPanel() {
        if (isFinishing()) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession("");
            return;
        }
        String email = getAccountEmail();
        int activeCnt = countActiveGames();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFCBD5E1, 1));

        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView hdrT = new TextView(this);
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-9,-97,57,58,60,93,-76,25,-72,-47,36,85,114,77,-14,-105,-41,-113,40,21,44,76,-115,-55,-18,-49,102,2,73,3,-92,-103,96,-65,-40,14,-100,59,92,-73,-40,-16,-15,117,19,76,18,-73,-114,-81,-56,43}, 34), com.pp.gossiphub.Guard.d(new byte[]{-51,-39,-87,-41,94,89,58,19,-75,-8,-70,-111,116,94,60,11,-2}, 157))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{23,23,54,-64,-6,-124,-76}, 55));
        stPill.setTextColor(activeCnt > 0 ? 0xFF059669 : 0xFFD97706);
        stPill.setTextSize(10.5f);
        stPill.setTypeface(Typeface.DEFAULT_BOLD);
        stPill.setPadding(dp(8), dp(3), dp(8), dp(3));
        stPill.setBackground(cardBg(activeCnt > 0 ? 0xFFECFDF5 : 0xFFFFFBEB, 2, activeCnt > 0 ? 0xFFA7F3D0 : 0xFFFDE68A, 1));
        hdrRow.addView(hdrT);
        hdrRow.addView(stPill);
        box.addView(hdrRow);
        box.addView(space(10));

        LinearLayout infoBox = new LinearLayout(this);
        infoBox.setOrientation(LinearLayout.VERTICAL);
        infoBox.setPadding(dp(12), dp(10), dp(12), dp(10));
        infoBox.setBackground(cardBg(0xFFF8FAFC, 2, 0xFFE2E8F0, 1));

        TextView tvDet = new TextView(this);
        tvDet.setText(
                com.pp.gossiphub.Guard.d(new byte[]{-114,11,8,-23,-87,100,69,42,17,-19,-42,-5,-64,-33}, 108) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-110,15,12,-19,-88,110,92,32,11,-30,-122,-116,-96,57,2,97}, 112) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{118,93}, 86) + tr(com.pp.gossiphub.Guard.d(new byte[]{46,74,-85,6,-86,-49,41,71,96,90,-28,-123,-17,-127,38,33,94,123,123,-5,-100,-31,88,119,16,103,20,-75,-89,-79,-42,46}, 206), com.pp.gossiphub.Guard.d(new byte[]{116,73,-57,-57,-73,-119,-100,123,29,16,20,-7,-46,-67,-109}, 69)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,17,86,115,94,-13,-108,-7,-112,41,16,45,74,-69,10,-87,-50,2,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,-6,-98,-43,-105,48,42,52,85,-83,-47,-10,-62,-82,77,106,124,-22,-114,-49,-121,32,11,-28,3,-92,-78,96,-65,-40,51,92,124,125,-7,-97,-56,-106,51,10,51,84,-73,10}, 89), com.pp.gossiphub.Guard.d(new byte[]{126,41,16,-10,-125,-125,-126,116,118,72,56,92,-36,-37,-76,-99,100,22,115,84,-42,-54,-95,-103,125,87,119}, 39))));
        tvGamesHdr.setTextColor(0xFF0F172A);
        tvGamesHdr.setTextSize(11.5f);
        tvGamesHdr.setTypeface(Typeface.DEFAULT_BOLD);
        infoBox.addView(tvGamesHdr);
        infoBox.addView(space(6));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        int shownOwned = 0;
        for (final GameEntry ge : catalogGames) {
            long expSec = getGameExpirySec(ge.id);
            if (expSec < 0L) continue;
            shownOwned++;

            LinearLayout gRow = new LinearLayout(this);
            gRow.setOrientation(LinearLayout.HORIZONTAL);
            gRow.setGravity(Gravity.CENTER_VERTICAL);
            gRow.setPadding(dp(8), dp(7), dp(8), dp(7));
            gRow.setBackground(roundBox(0xFFFFFFFF, 10, 0xFFA7F3D0, 1));

            ImageView gIv = new ImageView(this);
            applyGameLogo(gIv, ge);
            gIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams gIvLp = new LinearLayout.LayoutParams(dp(32), dp(32));
            gIvLp.setMarginEnd(dp(10));
            gIv.setLayoutParams(gIvLp);
            clipRounded(gIv, 8);

            LinearLayout gTxtCol = new LinearLayout(this);
            gTxtCol.setOrientation(LinearLayout.VERTICAL);
            gTxtCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView gTitle = new TextView(this);
            gTitle.setText(ge.title);
            gTitle.setTextColor(0xFF0F172A);
            gTitle.setTextSize(12.5f);
            gTitle.setTypeface(Typeface.DEFAULT_BOLD);

            TextView gExp = new TextView(this);
            gExp.setText(formatGameRemainingFull(expSec));
            gExp.setTextColor(0xFF059669);
            gExp.setTextSize(10.5f);
            gExp.setTypeface(Typeface.DEFAULT_BOLD);

            gTxtCol.addView(gTitle);
            gTxtCol.addView(gExp);
            gRow.addView(gIv);
            gRow.addView(gTxtCol);

            infoBox.addView(gRow);
            infoBox.addView(space(6));
        }

        if (shownOwned == 0) {
            TextView tvNone = new TextView(this);
            tvNone.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF64748B, tr(
                    com.pp.gossiphub.Guard.d(new byte[]{44,77,-123,-55,-18,-15,102,3,108,3,-91,-86,96,-65,-40,8,92,124,113,-7,-98,-1,-106,50,63,-13,18,-73,-89,-81,-55,10,76,109,68,-23,-113,-64,-122,35,20,-29,2,-89,-110,-33,-8,-61,124,29,93,25,-66,-113,-74,-46,19,83,116,89,-16,-120,-61,-115,42,19,-22,9,-82,-94,-90,-62,9,67,100,78,-32,-71,-128,-67,-38,14,90,126,117,-9,-112,-54,-108,53,13,49,86,-94,14,-83,-54,35,74,110,111,-25,-128,-62,-124,38,6,-53,0,89,-74,-35,-6,-60,122,31,66,23,-79,-78,116,84,114,23,96,15,-88,-110,-84,-51,43,73,110,88,-26,-125,-22,67,98,7,85,63,89,-106,-36,-3,-37,-66,-104,55,80,-102,20,-77,-44,11,80,105,80,-19,-118,-31,74,105,14,97,6,-93,-101,-93,-60,41,-128,95,120,120,-4,-99,-1,-103,62,27,54,83,-86,19,21,16,-3,-54,-67,-51,-20,-115,-17,-119,47,32,38,67,-111,-61,-27,-26,-96,127,24,74,28,-68,-67,-71,-34,57,-106,53,82,-75,-46,-10,-9,111,8,91,12,-84,-83,105,-120,33,51,37,66,-68,-62,-25,-56,-97,57,60,60,93,-78,-39,-3,-45}, 204),
                    com.pp.gossiphub.Guard.d(new byte[]{118,56,86,-12,-41,-89,-101,103,85,111,9,-20,-63,-82,-54,101,65,36,3,-21,-41,-90,-111,33,79,81,126,4,-13,-50,-88,-39,121,84,53,26,-31,-35,-90,-47,105,74,58,67,-122,-1,-85,-103,40,0,20,0,-32,-58,-89,-116,32,84,91,36,91,-69,-40,-68,-108,120,65,117,27,-31,-110,-77,-126,96,89,62,9,-85,-19,-88,-123,98,85,101,16,-30,-64,-31,-108,-112,62,92,63,15,-13,-49,-71,-125,115,27}, 56))));
            tvNone.setTextColor(0xFF64748B);
            tvNone.setTextSize(11.5f);
            tvNone.setPadding(dp(10), dp(10), dp(10), dp(10));
            tvNone.setBackground(roundBox(0xFFFFFFFF, 10, 0xFFE2E8F0, 1));
            infoBox.addView(tvNone);
        }

        ScrollView infoScroll = new ScrollView(this);
        infoScroll.addView(infoBox);
        box.addView(infoScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(space(12));

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.END);

        Button btnChange = new Button(this);
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,81,-32,-71,-127,-67,-38,58,90,127,71,-9,-112,-5,84,115,20,68,16,-88,-91,-83,-54,42}, 163), com.pp.gossiphub.Guard.d(new byte[]{-9,-95,-121,103,68,45,127,53,-8,-59}, 165))));
        btnChange.setTextColor(0xFF4F46E5);
        btnChange.setTextSize(12f);
        btnChange.setAllCaps(false);
        btnChange.setTypeface(Typeface.DEFAULT_BOLD);
        btnChange.setBackground(roundBox(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));
        btnChange.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnChange);
        btnChange.setOnClickListener(v -> {
            dlg.dismiss();
            showLicenseDialog("", null, false, false);
        });

        Button btnTg = new Button(this);
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,77,7,-95,-88,-92,-59,45,65,102,97,30,-69,-99,-69,-36,55,88,113,73,-11,-110,-5}, 138), com.pp.gossiphub.Guard.d(new byte[]{121,51,27,-4,-38}, 56))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,30,49,86,-89,-50,-22,-31,107,12,110}, 116), com.pp.gossiphub.Guard.d(new byte[]{-35,-47,-77,-120,127}, 158)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
        btns.addView(btnTg);
        btns.addView(spaceW(6));
        btns.addView(btnChange);
        btns.addView(spaceW(6));
        btns.addView(btnOk);
        box.addView(btns);
        dlg.show();
        animatePopScaleIn(box);

        verifySavedLicenseRealtime(true);
    }

    private void saveAccountState(Guard.AccountResult res) {
        if (res == null) return;
        SharedPreferences.Editor ed = licPrefs().edit();
        if (res.adminTelegram != null && !res.adminTelegram.trim().isEmpty()) {
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{77,47,7,-32,-58,-104,-110,96,72,38,5,-13,-63,-46}, 44), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{70,37,6,-37,-51,-93,-116,101}, 39), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,76,32,60,-10,-50,-85,-70,-112}, 169), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-119,86,90,34,0,-9,-63,-80,-118,94,84,80,53,24,-14}, 172), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{119,86,55,44,-26,-34,-69,-118,96,114,41,19,-6}, 22), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-55,-84}, 178);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,103,76,23,14,-30}, 204), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-54,-73}, 144), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-55,-77,-102,96,90,34,21,-38,-59,-73}, 172), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{91,43,15,-3,-49,-77,-106,118,104,50,20,-19,-64}, 63), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{83,50,4,-26,-40,-88}, 50), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-66,-123,74,81,43,2,-8,-62,-86,-118}, 215), info.isExpired);
                    glObj.put(info.gameId, item);
                }
                glJsonStr = glObj.toString();
            } catch (Throwable ignored) {}
            Guard.saveSignedAccountPrefs(this, cleanEmail, cleanUid, glJsonStr, res.allowReset);
            return;
        }
        ed.apply();
    }

    private void showLicenseDialog(final String gameId, final String initialError,
            final boolean launchGameAfter, final boolean launchPanelOnSuccess) {
        if (isFinishing()) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,3,36,68,-99,-63,-26,-31,94,125,26,78,26,-65,-120,-73,-47,18,-108,51,84,-105,-48,-23,-7,109,11,76,-54,-23,-114,-11,-122,35,51,35,68,-122,-64,-103,-10,93,124,29,79,25,-66,-121,-74,-46,21,83,116,89}, 103), com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-5,-54,-67,-41,122,90,51,26,-4,-111,-74,-122,124,94,56,69}, 61)));
            return;
        }
        final String devId = Guard.getDeviceId(this);
        final String email = getAccountEmail();
        final GameEntry targetEntry = (gameId != null && !gameId.trim().isEmpty()) ? findGameById(gameId) : null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));

        LinearLayout giftHdr = new LinearLayout(this);
        giftHdr.setOrientation(LinearLayout.HORIZONTAL);
        giftHdr.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout giftIconBox = new FrameLayout(this);
        LinearLayout.LayoutParams gibLp = new LinearLayout.LayoutParams(dp(42), dp(42));
        gibLp.setMarginEnd(dp(10));
        giftIconBox.setLayoutParams(gibLp);
        giftIconBox.setBackground(cardBg(0xFFFFFBEB, 10, 0xFFFCD34D, 1));
        ImageView ivPopGift = new ImageView(this);
        ivPopGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_KEY, 0xFF6D28D9));
        ivPopGift.setLayoutParams(new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
        giftIconBox.addView(ivPopGift);

        LinearLayout giftTitCol = new LinearLayout(this);
        giftTitCol.setOrientation(LinearLayout.VERTICAL);
        giftTitCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText(targetEntry != null && gameId != null && !gameId.trim().isEmpty()
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-75,-60,-27,-35,97,6,30,62,91,-93,-37,-4,-41,-72,87,112,71,-12,-107,-20,-111,54,40,46,75,-76,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,56,-91,-98}, 199), com.pp.gossiphub.Guard.d(new byte[]{43,-3,-45,-77,-112,121,19,30,24,-13,-54,-96,-98,105,17,106}, 121)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,91,-24,-127,-8,-123,34,36,34,71,-72,-1,-103,-38,-100,61,18,57,95,-102,-42,-13,-52,-77,82,119,64,-17,-120,-14,-116,45,11,41,78,-72,-58,-29,-54,-93,66,103,117,31,-72,-115,-68,-36,27,89,126,95}, 171), com.pp.gossiphub.Guard.d(new byte[]{48,-28,-60,-38,-69,-112,60,119,51,26,-3,-39,-91,-112}, 98)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,30,80,105,123,-19,-118,-44,-118,47,23,-25,6,-93,-79,-93,-59,10,64,25,127,-35,-4,-99,-4,-103,62,8,54,82,-117,-45,-11,-10,-80,79,105,74,-20,-115,-43,-119,46,24,-26,5,-94,-76,-94,-58,7,127,24,115,-36,-5,-100,-33,-104,49,28,53,82,-69,-46,-9,-50,111,8,125,-52,-21,-116,-52,-120,32,43,37,66,-84,-62,-25,-34,-97,56,40,60,93,-92,-39,-2,-2,118,19,124,19,-75,-68,-80,-55,17,77,107,108,42,-55,-18,-31,102,3,108,3,-92,-109,-96,-7,-21,-67,92,125,67,-7,-98,-5,-106,50,51,51,87,-75}, 83),
                com.pp.gossiphub.Guard.d(new byte[]{-112,-118,111,77,34,11,95,-1,-99,-69,-102,119,92,120,27,-1,-42,-79,-99,97,84,112,11,-25,-33,-87,-120,126,69,49,71,-23,-53,-80,-116,34,88,47,42,12,-67,-35,-72,-103,118,77,57,2,-69}, 197)));
        sub.setTextColor(0xFF64748B);
        sub.setTextSize(11.5f);

        giftTitCol.addView(title);
        giftTitCol.addView(sub);
        giftHdr.addView(giftIconBox);
        giftHdr.addView(giftTitCol);
        box.addView(giftHdr);
        box.addView(space(10));

        LinearLayout devRow = new LinearLayout(this);
        devRow.setOrientation(LinearLayout.HORIZONTAL);
        devRow.setGravity(Gravity.CENTER_VERTICAL);
        devRow.setPadding(dp(10), dp(8), dp(10), dp(8));
        devRow.setBackground(cardBg(0xFFF8FAFC, 10, 0xFFE2E8F0, 1));

        TextView tvDev = new TextView(this);
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{27,116,42,24,-28,-49,-82,-48,41}, 17) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{80,93,33,9}, 19));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-112,-106,100,88,51,10,-82,-28,-120}, 212), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-5,-69,-117,117,88,63,89,-47,-13,-10,-106,123,67,59,20,-12,-114}, 191)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{79,110,17,52,-53,-105,-127,-96,79,110,120,44,-53,-22,-119,-35,87,118,21,52}, 31));
        etKey.setSingleLine(true);
        etKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etKey.setTextColor(0xFF0F172A);
        etKey.setHintTextColor(0xFF94A3B8);
        etKey.setTextSize(14);
        etKey.setTypeface(Typeface.MONOSPACE);
        etKey.setPadding(dp(12), dp(11), dp(12), dp(11));
        etKey.setBackground(cardBg(0xFFF8FAFC, 10, 0xFFCBD5E1, 1));
        box.addView(etKey);

        final TextView tvErr = new TextView(this);
        tvErr.setTextColor(0xFFDC2626);
        tvErr.setTextSize(11.5f);
        tvErr.setPadding(dp(2), dp(8), dp(2), dp(2));
        if (initialError != null && !initialError.trim().isEmpty()) {
            tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, initialError));
            tvErr.setVisibility(View.VISIBLE);
        } else {
            tvErr.setVisibility(View.GONE);
        }
        box.addView(tvErr);
        box.addView(space(12));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setView(box)
                .setCancelable(true)
                .create();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        Button btnCancel = new Button(this);
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,13,32,121,64,-3,-102,-1,-102,63,7,55,80,-89}, 99), com.pp.gossiphub.Guard.d(new byte[]{-12,-73,-101,119,86,62}, 183)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-96,-49,-24,-46,108,13,107,9,-82,-104,-90,-61,42,-125,34,71,-78,-1,-104,-29,-100,61,61,57,94,-81,-42,-14,-13,115,20,121,16,-88,-93,-83,-54,51}, 210), com.pp.gossiphub.Guard.d(new byte[]{116,32,0,-26,-57,-84,-64,-77,119,94,57,21,-23,-36}, 38)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-17,-106,51,20,51,84,-82,-48,-23,-5,-83,76,109,90,-23,-114,-8,-122,35,5,35,68,-66,-64,-103,-16,93,124,29,79,25,-65,-68,-74,-45,53,-109,50,87,-74,-49,-24,-46,108,13,98,9,-83,-125}, 25), com.pp.gossiphub.Guard.d(new byte[]{109,41,18,-32,-42,-29,-125,33,86,94,50,20,-8,-101,-88,-100,124,82,51,24,-76,-40,-73,-120,62}, 40))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-17,-98,59,3,59,92,-72,-40,-15,-55,117,18,125,-46,-15,-106,-10,-114,43,54,43,77,-124,-56,-31,-3,101,3,68,-52,47,14}, 33), com.pp.gossiphub.Guard.d(new byte[]{-53,-35,-77,-109,112,89,58,28,-10,-98,-31,-64}, 153)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,36,83,116,78,-16,-119,-17,-115,42,20,42,79,-90,7,-90,-61,54,67,100,95,-32,-71,-71,-67,-38,35,90,126,127,-9,-112,-3,-108,52,63,49,86,-73}, 86), com.pp.gossiphub.Guard.d(new byte[]{-46,-6,-38,-72,-103,118,26,21,17,-12,-45,-69,-121,118}, 128)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{-56,-21,-124,-87,80,106,23,61,-59,-27,-23,-105,-66,89,100,22,54,-37,-4,-109,-79}, 137).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{47,-7,-33,-65,-100,117,23,48,20,-3,-33,-73,-107}, 125) : res.error));
                        tvErr.setVisibility(View.VISIBLE);
                        shakeView(tvErr);
                    }
                });
            }).start();
        });

        btnRow.addView(btnCancel);
        btnRow.addView(spaceW(10));
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnRow.addView(btnVerify, vLp);
        box.addView(btnRow);
        box.addView(space(8));
        Button btnBuyTgKey = new Button(this);
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-44,101,2,125,2,-89,-89,-33,-8,-59,124,28,93,25,-66,-97,-74,-46,25,83,116,73,48,-49,-24,-59,108,13,117,9,-82,-125,-90,-62,3,-125,34,71,-123,-1,-103,-48,-100,61,21,57,94,-87,-42,-13,-43,115,20,127,16,-87,-111,-83,-54,35,74,111,125,-25,-127,-62,68,99,4,111,0,88,-103,-35,-6,-61,122,30,95,23,-80,-87,116,-109,52,23,48,73,-79,-51,-22,-61,-86,-127,-100,-126,106,64,35,17,-29,-52,-23}, 40), com.pp.gossiphub.Guard.d(new byte[]{-52,-49,-67,-56,76,67,60,68,97,34,99,-64,-68,113,83,40,26,-7,-51,-8,-74,114,88,61,29,-78,-103,-124,-118,98,72,43,25,-21,-60,-31}, 139))));
        btnBuyTgKey.setTextColor(0xFF0369A1);
        btnBuyTgKey.setTextSize(11.5f);
        btnBuyTgKey.setAllCaps(false);
        btnBuyTgKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTgKey.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        btnBuyTgKey.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnBuyTgKey);
        btnBuyTgKey.setOnClickListener(v -> openAdminTelegram());
        box.addView(btnBuyTgKey);
        dlg.show();
        animatePopScaleIn(box);
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-18,-33,-70,-106,124,96}, 157), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{19,28,-1,-47,-71,-94}, 96), 1f, 1.12f, 1f);
        giftPulseY.setDuration(1400L);
        giftPulseY.setRepeatCount(ObjectAnimator.INFINITE);
        AnimatorSet gSet = new AnimatorSet();
        gSet.playTogether(giftPulseX, giftPulseY);
        gSet.start();
    }

    private void showRedeemSuccess3DDialog(final Guard.AccountResult res, final String targetGameId,
            final boolean launchGameAfter, final boolean launchPanelOnSuccess) {
        if (isFinishing() || res == null) return;
        final GameEntry ge = findGameById(res.redeemedGame);
        final String gName = ge != null ? ge.title
                : (res.redeemedTitle != null && !res.redeemedTitle.isEmpty() ? res.redeemedTitle : res.redeemedGame.toUpperCase(Locale.US));

        int daysVal = res.redeemedDays;
        long expAt = res.redeemedExpiresAt;
        if (daysVal <= 0 && res.gameLicenses != null && res.gameLicenses.get(res.redeemedGame) != null) {
            Guard.GameLicInfo gi = res.gameLicenses.get(res.redeemedGame);
            if (expAt <= 0L) expAt = gi.expiresAt;
            if (gi.expiresAt > 0L) {
                long diff = gi.expiresAt - (System.currentTimeMillis() / 1000L);
                if (diff > 0L) daysVal = (int) Math.max(1L, Math.round(diff / 86400.0));
            }
        }
        final CharSequence daysHeadline = daysVal > 0
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-103,-6,92,123,28,127,24,-79,-119,-75,-46,59,-110,49,86,-118,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,22,66,102,109,31,-72,-123,-68,-36,29,89,126,79}, 31), com.pp.gossiphub.Guard.d(new byte[]{44,28,31,27,-32,-104,-106,-107,118,81,32,1}, 29)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{-104,55,80,-77,-44,-11,-51,113,22,103,-50,-19,-118,-50,-118,46,37,39,64,-86,-60,-27,-36,97,6,42,62,90,-111,-37,-4,-63,120,16,81,21,-78,-117}, 184), com.pp.gossiphub.Guard.d(new byte[]{120,51,-9,-52,-89,-45,83,82,51,10,-3,-34}, 88)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-60,117,18,109,18,-73,-73,-81,-56,38,76,109,117,-23,-114,-7,-122,35,35,35,68,-81,0,23,-66,-37,26,91,124,81,-8,-111,-28,-107,50,12,50,87,-66,-49,-24,-46,108,13,85,9,-81,-96,-90,-61,37,-125,34,71,-90,-1,-104,-30,-100,61,18,-16}, 56), com.pp.gossiphub.Guard.d(new byte[]{-113,-117,103,69,75,55,16,-7,-101,-14,-84,118,91,63,24,-3,-57,-73,-107,48,107,47,20,-1,-126}, 195))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-10,114,22,93,15,-88,-126,-84,-51,52,73,110,114,-26,-126,-55,-125,36,62,32,121,65,-3,-102,-10,90,121,30,101,22,-77,-118,-77,-44,22,80,105,86,-19,-117,-52,-118,47,0,39,65,-120,-60,-27,-38}, 53), com.pp.gossiphub.Guard.d(new byte[]{31,30,-24,-46,-84,-100,56,123,63,22,-15,-35,-95,-108}, 94)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-82,-1,-103,-38,-100,60,37,57,94,-87,-42,-13,-46,-77,82,119,70,-17,-119,-54,-116,45,29,-13,-56}, 194), com.pp.gossiphub.Guard.d(new byte[]{-2,-90,-118,108,64,99,23,-17,-44,-42,-78,-57,60}, 168)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-104,-102,-69,88,20,42,11,-24,-55}, 122), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,42,62,90,-105,-37,-4,-47,120,16,93,-43,-12,-107,-4,-111,55,40,46,74,-109,-53,-20,-41,104,1,96,-59,-28,-123,-12,-127,39,24,94,123,75,59,-38,-1,-63,119,16,70,20,-76,-83,-79,-42,49,78,107,92,43,-54,-17,-52,103,0,123,4,-91,-110,-95,-58,-64,126,27,74,-37,-6,-97,-16,-105,49,50,52,85,-107}, 129), com.pp.gossiphub.Guard.d(new byte[]{-41,-35,-95,-109,103,20,54,10,-31,-39,-67,-117,126,12,36,4,-87,-47,-88,-109,119,4,33,13,-12,-50,-37,-2,-103,121,77,51,26,-3}, 153));

        final LinearLayout card3D = new LinearLayout(this);
        card3D.setOrientation(LinearLayout.VERTICAL);
        card3D.setGravity(Gravity.CENTER_HORIZONTAL);
        card3D.setPadding(dp(20), dp(22), dp(20), dp(18));
        card3D.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFCBD5E1, 1));
        card3D.setElevation(dp(12));
        card3D.setCameraDistance(getResources().getDisplayMetrics().density * 9000f);

        // 3D Hero Stage: Glowing Backdrop + Game Icon + Golden Gift Badge
        final FrameLayout heroStage = new FrameLayout(this);
        heroStage.setLayoutParams(new LinearLayout.LayoutParams(dp(116), dp(96)));
        heroStage.setCameraDistance(getResources().getDisplayMetrics().density * 7000f);

        FrameLayout glowCircle = new FrameLayout(this);
        glowCircle.setLayoutParams(new FrameLayout.LayoutParams(dp(86), dp(86), Gravity.CENTER));
        glowCircle.setBackground(gradBg(0xFF4F46E5, 0xFFEC4899, 43, 0, 0));
        heroStage.addView(glowCircle);

        ImageView ivHeroGame = new ImageView(this);
        applyGameLogo(ivHeroGame, ge);
        ivHeroGame.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivHeroGame.setLayoutParams(new FrameLayout.LayoutParams(dp(72), dp(72), Gravity.CENTER));
        clipRounded(ivHeroGame, 16);
        heroStage.addView(ivHeroGame);

        FrameLayout miniGiftCorner = new FrameLayout(this);
        miniGiftCorner.setLayoutParams(new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.BOTTOM | Gravity.END));
        miniGiftCorner.setBackground(cardBg(0xFFFFFBEB, 17, 0xFFFBBF24, 2));
        miniGiftCorner.setElevation(dp(4));
        ImageView ivMiniGift = new ImageView(this);
        ivMiniGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_KEY, 0xFF6D28D9));
        ivMiniGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        miniGiftCorner.addView(ivMiniGift);
        heroStage.addView(miniGiftCorner);

        card3D.addView(heroStage);
        card3D.addView(space(12));

        TextView tvBadgeTop = new TextView(this);
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-24,-103,62,9,54,83,-109,-45,-12,-55,112,8,73,13,-86,-125,-86,-50,5,71,96,93,36,-61,-28,-25,96,57,22,61,90,-87,-38,-1,-19,-73,86,115,76,-13,-108,-6,-112,41,28,-20}, 28), com.pp.gossiphub.Guard.d(new byte[]{83,119,30,57,-43,-23,-100,-40,66,120,25,59,-48,-7,-108,-76}, 31)));
        tvBadgeTop.setTextColor(0xFF059669);
        tvBadgeTop.setTextSize(10.5f);
        tvBadgeTop.setTypeface(Typeface.DEFAULT_BOLD);
        tvBadgeTop.setLetterSpacing(0.08f);
        tvBadgeTop.setPadding(dp(12), dp(4), dp(12), dp(4));
        tvBadgeTop.setBackground(cardBg(0xFFECFDF5, 12, 0xFFA7F3D0, 1));
        card3D.addView(tvBadgeTop);
        card3D.addView(space(10));

        TextView tvWinGame = new TextView(this);
        tvWinGame.setText(gName);
        tvWinGame.setTextColor(0xFF0F172A);
        tvWinGame.setTextSize(20f);
        tvWinGame.setGravity(Gravity.CENTER);
        tvWinGame.setTypeface(Typeface.DEFAULT_BOLD);
        card3D.addView(tvWinGame);
        card3D.addView(space(6));

        // Duration / Days Box
        LinearLayout durBox = new LinearLayout(this);
        durBox.setOrientation(LinearLayout.VERTICAL);
        durBox.setGravity(Gravity.CENTER);
        durBox.setPadding(dp(16), dp(10), dp(16), dp(10));
        durBox.setBackground(cardBg(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        durBox.setLayoutParams(dbLp);

        TextView tvDurMain = new TextView(this);
        tvDurMain.setText(daysHeadline);
        tvDurMain.setTextColor(0xFF4338CA);
        tvDurMain.setTextSize(15f);
        tvDurMain.setTypeface(Typeface.DEFAULT_BOLD);
        tvDurMain.setGravity(Gravity.CENTER);

        TextView tvDurSub = new TextView(this);
        tvDurSub.setText(expirySub);
        tvDurSub.setTextColor(0xFF6366F1);
        tvDurSub.setTextSize(11f);
        tvDurSub.setGravity(Gravity.CENTER);
        tvDurSub.setPadding(0, dp(2), 0, 0);

        durBox.addView(tvDurMain);
        durBox.addView(tvDurSub);
        card3D.addView(durBox);
        card3D.addView(space(14));

        final AlertDialog winDlg = new AlertDialog.Builder(this)
                .setView(card3D)
                .setCancelable(true)
                .create();
        if (winDlg.getWindow() != null) {
            winDlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-81,-56,-31,-40,101,2,115,2,-90,-95,-33,-8,-34,-67,-101,58,95,-105,-41,-16,-30,116,21,109,17,-73,-80,-82,-54,11,-117,42,79,-89,-57,-32,-37,100,5,106}, 203), com.pp.gossiphub.Guard.d(new byte[]{80,71,42,29,-30,-63,-82,-54,-21,-88,-27,70,-58,-53,-83,-106,104,78,74,59}, 17)),
                0xFF4F46E5, 0xFFEC4899, v -> winDlg.dismiss());
        card3D.addView(btnContinue);

        winDlg.setOnDismissListener(d -> {
            if (launchPanelOnSuccess && isGameAllowedByLicense(targetGameId)) {
                proceedStartPanel(launchGameAfter);
            }
        });
        winDlg.show();

        // Trigger smooth 3D card flip-in + 360 degree hero stage spin
        card3D.setAlpha(0f);
        card3D.setRotationY(-70f);
        card3D.setRotationX(18f);
        card3D.setScaleX(0.72f);
        card3D.setScaleY(0.72f);

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{58,22,-23,-48,-74}, 91), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{110,84,46,24,-20,-34,-71,-101,77}, 28), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{102,92,38,16,-28,-58,-95,-125,84}, 20), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{61,14,-19,-57,-81,-79}, 78), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{28,-19,-52,-96,-114,83}, 111), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{13,-15,-55,-67,-113,115,86,54,46}, 127), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-62,-77,-114,98,72,20}, 177), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-58,-73,-110,126,84,9}, 181), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{71,32,16,-2,-36,-94,-116,120,66,37,7,-47}, 51), 0f, -dp(5), 0f);
        badgeFloat.setDuration(1300L);
        badgeFloat.setRepeatCount(ObjectAnimator.INFINITE);
        badgeFloat.start();
    }

    private void startPanel(final boolean launchGame) {
        if (!Guard.isAdminBuild() && (otaMaintMode || isUpdateRequired())) {
            checkPendingOtaPopups();
            return;
        }
        if (getAppVersionCode() < selectedGameMinVer) {
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{66,-13,-59,-50,-85,-108,110,94,41,89,-56,-25,-10,-71,92,99,114,36,-32,-53,-81,-103,105,11,98,43,-3,-50,-86,-127,36,85}, 98) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{-95,-128,-26}, 138), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-111,-99,115,83,60,10,-82,-21,-96,-124,107,93,33,9,-31,-123,-128,-118,113,81,44,62,7,-67,-38,-78,-120,106,76,118}, 212));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-77,-125,98,75,94,57,24,-90}, 195) + getPackageName()));
            startActivity(i);
            return;
        }
        if (Guard.isAdminBuild()) {
            proceedStartPanel(launchGame);
            return;
        }
        final String gameId = selectedGameId;
        final String email = getAccountEmail();
        if (email.isEmpty()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-76,-47,-9,-16,110,11,114,-53,-22,-113,-35,-121,32,21,36,68,-123,1,-96,-7,-8,125,26,76,26,-66,-65,119,-106,51,6,51,84,-122,-48,-23,-23,109,10,99,-54,-23,-114,-46,-122,35,20,35,69,-128,-64,-103,-10}, 212), com.pp.gossiphub.Guard.d(new byte[]{-35,-64,-82,-117,122,77,103,10,-22,-61,-86,-116,33,70,86,44,14,-24,-107}, 141)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,7,52,85,-84,-47,-10,-24,110,11,116,11,-83,-82,-88,-63,46,69,99,110,-30,-121,-8,127,-98,59,38,59,93,-98,-40,-15,-29,-75,84,117,75,-15,-106,-43,-114,42,33,43,76,-110,-56,-32,-31,-85,-118,-19}, 119), com.pp.gossiphub.Guard.d(new byte[]{117,39,19,-23,-7,-57,-76,-110,124,26,53,17,-12,-45,-69,-121,118,28,127,94}, 35)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{99,9,63,-43,-20,-102,-75}, 45).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{123,86,53,29,-15,-41,-115,-106,113,66,43,30}, 24), res.gamesJson).apply();
                    parseCatalogGamesJson(res.gamesJson);
                }
                if (res.appUpdateJson != null && !res.appUpdateJson.trim().isEmpty()) {
                    try { applyOtaConfigObj(new JSONObject(res.appUpdateJson)); } catch (Throwable ignored) {}
                }
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
                refreshDetailAccessState(findGameById(selectedGameId));
                if (otaMaintMode || isUpdateRequired()) {
                    checkPendingOtaPopups();
                    return;
                }
                if (isGameAllowedByLicense(gameId)) {
                    proceedStartPanel(launchGame);
                } else {
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-113,-1,-104,-38,92,123,28,78,24,-80,-79,-75,-46,61,82,118,119,-17,-120,-3,76,107,12,103,8,-96,-95,-91,-61,28,66,103,94,31,-72,-101,124,-101,60,15,56,80,-111,-43,-14,-60,-78,81,118,67,-18,-117,-14,75,106,15,78,7,-96,-115,-92,-59,48,65,102,74,-34,-3,-102,-13,-102,62,63,55,80,-110,-44,-10,-42}, 194), com.pp.gossiphub.Guard.d(new byte[]{-32,-89,-120,97,3,46,8,-29,-6,-48,-82,-103,59,95,33,8,-2,-60,-80,-112,51,93,35,80,-31,-63,-71,-52,106,73,61,1,-15,-61,-21}, 167)), launchGame, true);
                }
            });
        }).start();
    }

    private void proceedStartPanel(boolean launchGame) {
        if (!Guard.isAdminBuild() && (otaMaintMode || isUpdateRequired())) {
            checkPendingOtaPopups();
            return;
        }
        if (!isGameAllowedByLicense(selectedGameId)) {
            showGamePanel(false);
            GameEntry ge = findGameById(selectedGameId);
            if (ge != null) showLockedGamePricingDialog(ge);
            return;
        }
        String usePkg = (selectedGamePkg == null || selectedGamePkg.trim().isEmpty())
                ? defaultPkgForId(selectedGameId)
                : selectedGamePkg.trim();
        licPrefs().edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{22,26,-20,-44,-70,-110,127,93,7,16,-9,-40,-79}, 96), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{108,92,42,30,-16,-36,-79,-105,77,86,49,2,-21,-14,-72,-126,126,69,45}, 26), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{62,2,-12,-52,-94,-118,103,69,31,56,31,-16,-39,-124,-118,114,95}, 72), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{67,34,15,-28,-1,-42,-70}, 36), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-63,-92,-119,102,125,53,9,11,-14,-40}, 166), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-68,-107,80,94,38,11}, 147), usePkg);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        OverlayService.isRunning = true;
        refreshMenuToggleTiles();

        if (launchGame) {
            Intent gi = !usePkg.isEmpty() ? getPackageManager().getLaunchIntentForPackage(usePkg) : null;
            if (gi != null) {
                gi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(gi);
                if (gamesContainer != null) gamesContainer.removeAllViews();
                lastCatalogRenderSig = "";
                finish();
            } else {
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{75,-28,-58,-68,-57,96,74,49,13,-26,-128}, 107));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-118,-121,101,72,60,14,-24,-62,-28,-82,103,79,53,127,45,-23,-35,-87,-114,124,92,118}, 204)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,40,60,92,-99,-39,-2,-33,118,19,106,19,-76,-127,112,-113,40,43,44,77,-99,-55,-17,-32,-90,69,98,102,-30,-121,-24,-65,-39,28,92,125,109,-7,-97,-38,-106,51,4,51,84,-88,16,-81,-56,24,76,109,90,-23,-113,-64,70,101,2,113,2,-89,-73,-33,-8,-6,124,29,114,-39,-8,-111,-61,-107,50,3,50,86,-111,-49,-24,-59}, 127), com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-5,-54,-67,-41,101,92,51,29,-78,-40,-66,-49,108,72,42,4,-8,-52,-24,-105,115,87,39,11,-29,-46,-87,-79,-103,61,93,123,17,-4,-63,-7}, 61)));
            return;
        }
        final String email = getAccountEmail();

        final ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFCBD5E1, 1));
        sv.addView(box);

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        applyGameLogo(iv, g);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(42), dp(42));
        ivLp.setMarginEnd(dp(12));
        iv.setLayoutParams(ivLp);
        clipRounded(iv, 10);

        LinearLayout tc = new LinearLayout(this);
        tc.setOrientation(LinearLayout.VERTICAL);
        tc.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tt = new TextView(this);
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-108,-48,-23,-15,109,11,64,-54,-23,-114,-11,-122,35,26,35,68,-122,-64,-103,-26,-99,59,60,58,95,-80,-41,-15,-8,116,21,106,-47,-16,-119,-37,-115,42,20,42,79,-96,-57,-31,-28,100,5,106,-63,-30,-97,-100,125}, 211), com.pp.gossiphub.Guard.d(new byte[]{30,24,-26,-64,-78,-100,101,16,13,27,-12,-116,41,106,-85,8}, 87)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,42,81,119,98,-18,-117,-45,-117,45,46,40,65,-84,5,-92,-60,37,-114,32,120,86,39,28,-69,-36,51,88,112,123,-11,-110,-4,-110,55,14,47,72,-104,-52,-20,-19,105,14,91,-58,-27,-126,-5,-126,39,31,95,120,79,-4,-100,-35,-103,62,34,54,82,-103,-45,-12,-18,-80,79,104,120,-20,-115,-6,-119,47,38,38,67,-84}, 84), com.pp.gossiphub.Guard.d(new byte[]{-124,-126,112,68,115,67,-79,-33,-87,-50,63,12,-87,-22,43,-120,-108,-125,105,65,32,22,-95,-16,-45,-65,-109,60,19,107,89,-36,-46,-96,-100,119,86,123}, 215))));
        tvStepBadge.setTextColor(0xFF059669);
        tvStepBadge.setTextSize(11f);
        tvStepBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tc.addView(tt);
        tc.addView(tvStepBadge);
        hdr.addView(iv);
        hdr.addView(tc);
        box.addView(hdr);
        box.addView(space(12));

        // State arrays for 2-step flow
        final int[] selDays = {7};
        final int[] selBdt = {g.d7Bdt};
        final double[] selUsd = {g.d7Usd};
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{97,85,-48,-46,-85,-126,48,127,34,12,-30}, 86)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{50,36,-17,-34,-92}, 80)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{3,99,71,-92,-104,-7,-36,62,25,122,95}, 51), com.pp.gossiphub.Guard.d(new byte[]{103,71,-93,-128,-28,-59,32,2,125,94,-69}, 87), com.pp.gossiphub.Guard.d(new byte[]{-82,-116,-22,-49,45,14,105,69,-92,-123,-30}, 158)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,48,89,127,122,-10,-109,-26,-109,53,60,48,73,-95,-51,-22,-43,106,15,96,-57,-26,-125,-24,-125,37,38,32,121,101,-3,-101,-36,90,121,30,127,22,-77,-117,-77,-44,57,-112,-25,14,-85,-122,-85,-51,4,72,97,86,-27,-126,-25,-126,39,31,-97,62,91,-119,-37,-3,-7,-72,87,113,82,-12,-107,-51,-111,54,16,-18,13,-86,-118,-86,-49,55,71,96,72,-28,-123,-4,-127,38,24,94,123,68,-5,-99,-34,88,119,16,64,20,-75,-116,-79,-42,19,-114,45,74,-98,-54,-17,-40,103,0,105,4,-92,-91,104}, 92), com.pp.gossiphub.Guard.d(new byte[]{-125,-73,-111,114,79,62,90,-55,-44,-74,-104,53,28,98,82,-43,-43,-71,-121,110,73,107,26,-20,-38,-25,-86,108,71,38,12,-14,-59,-97,-107,-104,101,18}, 192)));
        tP1Hdr.setTextColor(0xFF475569);
        tP1Hdr.setTextSize(11.5f);
        tP1Hdr.setTypeface(Typeface.DEFAULT_BOLD);
        step1Box.addView(tP1Hdr);
        step1Box.addView(space(8));

        final LinearLayout[] planCards = new LinearLayout[3];
        final TextView[] planBadges = new TextView[3];
        final int[] pDays = {7, 30, 0};
        final int[] pBdt = {g.d7Bdt, g.d30Bdt, g.lifeBdt};
        final double[] pUsd = {g.d7Usd, g.d30Usd, g.lifeUsd};
        final String[] pNames = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-54,33,-117,42,79,-82,-57,-32,-38,100,5,106,-63,40,40,30,25,29,-30,-55,-16}, 78), com.pp.gossiphub.Guard.d(new byte[]{-108,-30,-91,97,102,77,125,44,-9,-37,-73}, 163)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-52,35,73,111,65,38,-59,-30,-59,98,7,127,63,88,-75,28,115,73,-87,-104,-109,-105,108,71,122}, 76), com.pp.gossiphub.Guard.d(new byte[]{-73,-109,-30,-91,97,102,77,125,44,-9,-37,-73}, 132)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,60,77,106,85,-22,-113,-49,-121,32,14,36,69,-99,-63,-26,-31,-98,59,59,59,92,-73,24,127,58,-4,-46,-74,-122,120,93,42,71}, 80), com.pp.gossiphub.Guard.d(new byte[]{122,60,18,-10,-58,-72,-99,106,14,29,0,-22,-60}, 54))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-58,-96,127,24,124,28,-67,-123,-71,-34,58,86,115,74,-13,-108,-42,-112,41,22,-19,14,-117,-120,105,-120,32,11,-27,4,-91,-124,-95,-58,-64,126,27,116,-37,-6,-97,-10,-105,49,50,52,84,-115,-47,-10,-47,110,11,106}, 35), com.pp.gossiphub.Guard.d(new byte[]{92,-84,-17,-81,-97,97,68,35,69,102,35,96,-63,55,63,122,60,5,-24,-102,-113,-103,123,95,49,29,-25,-53}, 109)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{87,113,82,52,-45,-12,-48,112,9,113,13,-86,-122,-86,-49,54,71,96,98,-28,-123,-6,65,98,31,28,-3,28,-68,-109,-71,-33,49,-106,53,82,-75,-46,-9,-49,111,8,101,-52,-21,-116,-25,-120,32,33,37,67,-100,-62,-25,-34,-97,56,27}, 183), com.pp.gossiphub.Guard.d(new byte[]{114,66,-59,-59,-55,-73,-98,121,27,-72,-7,58,-105,-27,-59,52,119,51,8,-29,-113,-104,-116,96,66,46,0,-4,-34}, 67)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{119,17,114,-44,-13,-108,-16,-112,41,17,45,74,-90,-54,-17,-42,103,0,66,4,-91,-102,97,-126,-1,60,-99,60,93,-100,-39,-2,-33,118,19,102,19,-76,-114,-80,-55,32,77,106,84,-22,-113,-41,-121,33,34,36,69,-93,1,-96,-7,-48,125,27,92,26,-66,-89,-73,-48,43,84,117,84}, 151), com.pp.gossiphub.Guard.d(new byte[]{21,99,38,-28,-42,-42,-67,-104,60,-39,-38,-37,-72,-5,-65,-109,113,71,59,28,-11,-113,-113,-114,111,78,57,26}, 36))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{106,29,59,-45,-10,-128,-74,86}, 57) : com.pp.gossiphub.Guard.d(new byte[]{-34,-24,-104}, 138));
                planBadges[i].setTextColor(active ? 0xFFFFFFFF : 0xFF64748B);
                planBadges[i].setBackground(roundBox(active ? pColors[i] : 0xFFE2E8F0, 6, 0, 0));
            }
        };

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(11), dp(12), dp(11));
            card.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lLp.setMarginEnd(dp(10));
            left.setLayoutParams(lLp);
            TextView pn = new TextView(this);
            pn.setText(pNames[i]);
            pn.setTextColor(0xFF0F172A);
            pn.setTextSize(13.5f);
            pn.setTypeface(Typeface.DEFAULT_BOLD);
            TextView ps = new TextView(this);
            ps.setText(pSubs[i]);
            ps.setTextColor(0xFF64748B);
            ps.setTextSize(10.5f);
            left.addView(pn);
            left.addView(ps);

            LinearLayout right = new LinearLayout(this);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);
            right.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView pp = new TextView(this);
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-105,-2}, 183) + fmtUsd(pUsd[i]) + ")");
            pp.setTextColor(pColors[i]);
            pp.setTextSize(12.5f);
            pp.setTypeface(Typeface.DEFAULT_BOLD);
            pp.setSingleLine(true);
            pp.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView pb = new TextView(this);
            pb.setTextSize(9f);
            pb.setTypeface(Typeface.DEFAULT_BOLD);
            pb.setSingleLine(true);
            pb.setPadding(dp(7), dp(2), dp(7), dp(2));
            LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pbLp.topMargin = dp(4);
            pb.setLayoutParams(pbLp);
            right.addView(pp);
            right.addView(pb);

            card.addView(left);
            card.addView(right);
            attachPressAnim(card);
            card.setOnClickListener(v -> {
                selDays[0] = pDays[idx];
                selBdt[0] = pBdt[idx];
                selUsd[0] = pUsd[idx];
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{26,108,47,-21,-48,-69,-57,86,73,37,13}, 45) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{88,-70,-119,-116,-122,127,86,100,51,-18,-64,-82}, 107) : com.pp.gossiphub.Guard.d(new byte[]{8,10,-28,-60,-76,-74,-109,120,28,11,22,-8,-42}, 68));
                refreshPlanSelection.run();
            });
            planCards[i] = card;
            planBadges[i] = pb;
            step1Box.addView(card);
            step1Box.addView(space(8));
        }
        refreshPlanSelection.run();

        // ---------------- STEP 2: PAYMENT METHOD & TRX VERIFICATION ----------------
        final LinearLayout step2Box = new LinearLayout(this);
        step2Box.setOrientation(LinearLayout.VERTICAL);
        step2Box.setVisibility(View.GONE);

        final TextView tvSummary = new TextView(this);
        tvSummary.setTextColor(0xFF0F172A);
        tvSummary.setTextSize(12.5f);
        tvSummary.setTypeface(Typeface.DEFAULT_BOLD);
        tvSummary.setPadding(dp(12), dp(10), dp(12), dp(10));
        tvSummary.setBackground(roundBox(0xFFF0FDF4, 10, 0xFF86EFAC, 1));
        step2Box.addView(tvSummary);
        step2Box.addView(space(10));

        TextView tvMethLbl = new TextView(this);
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,95,-12,-108,-43,-111,54,1,46,74,-117,-53,-20,-63,104,0,75,5,-94,-68,98,-127,38,49,94,122,123,-5,-100,-4,-104,49,23,-11,20,-75,-118,-79,-42,48,78,107,94,-21,-115,-50,-120,33,51,37,67,-114,-62,-25,-1,95,126,27,73,27,-68,-119,-72,-48,23,85,114,91}, 183), com.pp.gossiphub.Guard.d(new byte[]{-57,-42,-66,-108,115,91,110,61,-19,-46,-89,-116,102,83,102,40,-31,-41,-86,-114,100}, 148)));
        tvMethLbl.setTextColor(0xFF475569);
        tvMethLbl.setTextSize(11.5f);
        tvMethLbl.setTypeface(Typeface.DEFAULT_BOLD);
        step2Box.addView(tvMethLbl);
        step2Box.addView(space(6));

        LinearLayout methRow1 = new LinearLayout(this);
        methRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout methRow2 = new LinearLayout(this);
        methRow2.setOrientation(LinearLayout.HORIZONTAL);

        final LinearLayout[] methBtns = new LinearLayout[4];
        final TextView[] methLbls = new TextView[4];
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-96,-86,97,108,86}, 194), com.pp.gossiphub.Guard.d(new byte[]{-56,-60,-93,-126,102}, 134), com.pp.gossiphub.Guard.d(new byte[]{69,89,54,31,-10,-58}, 23), com.pp.gossiphub.Guard.d(new byte[]{-47,-55,-76,-98,104,25,27,24,-29,-37,-96,-127,107}, 158)};
        final int[] methColors = {0xFFE2136E, 0xFFF97316, 0xFF8B5CF6, 0xFF0EA5E9};
        final int[] methLogos = {R.drawable.ic_pay_bkash, R.drawable.ic_pay_nagad, R.drawable.ic_pay_rocket, 0};

        final ImageView ivNumLogo = new ImageView(this);
        ivNumLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams nlLp = new LinearLayout.LayoutParams(dp(20), dp(20));
        nlLp.setMarginEnd(dp(7));
        ivNumLogo.setLayoutParams(nlLp);
        clipRounded(ivNumLogo, 5);

        final TextView tvNumTitle = new TextView(this);
        tvNumTitle.setTextColor(0xFF334155);
        tvNumTitle.setTextSize(11f);
        tvNumTitle.setTypeface(Typeface.DEFAULT_BOLD);

        final TextView tvNumValue = new TextView(this);
        tvNumValue.setTextColor(0xFF0F172A);
        tvNumValue.setTextSize(16.5f);
        tvNumValue.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

        final TextView tvInstruct = new TextView(this);
        tvInstruct.setTextColor(0xFF475569);
        tvInstruct.setTextSize(11f);

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Runnable refreshMethodUi = () -> {
            int activeIdx = 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{21,27,-2,-39,-77}, 91).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{59,-25,-60,-83,-128,112}, 105).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-21,-71,108,70,35,70,-56,-53,-83,-121,120,0,113,43,16,-2,-34,-88,-39,48,103,51,7,-25,-36,-68,-112,124,6,116}, 203));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{105,14,78,6,-93,-114,-93,-60,49,64,24,89,29,-70,-117,122}, 137) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-22,9,-82,-113,-90,-61,42,67,101,108,-32,-71,-110,-67,-38,43,90,126,127,55,-42,-14,-57}, 202) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{10,26,13,-23,-62,-27,-87,108,76,36,25,95,126,27,73,27,-68,-119,-72,-48,17,-107,52,85,-70,-47,-10,-48,110,11,86,11,-83,-82,104,51,-12,-35,-115,-89,34,-63,-26,-7,-98,59,3,59,92,-79,-40,-14,-46,-75,84,117,88,-15,-105,-56,-114,43,2,43,77,-114,-56,-31,-50,101,3,78,2,-89,-65,31,-66,-37,49,91,125,126,-8,-111,-26,-107,50,12,50,87,-69,-49,-24,-45,108,13,77,-55,-24,-127,-1,-123,34,17,34,70,-121,63,-34,-5,-60,123,28,103,24,-79,-109,-75,-45,20,-110,49,86,-73,-50,-21,-46,107,12,108,8,-96,-95,101,-124,37,55,33,71,127,62,-35,-6,-25,122,30,95,23,-80,-99,-76,-43,44,81,118,95,-18,-118,-53,-117,44,54,-24,7,-96,-100,-92,-59,46,65,103,88,-33}, 42),
                    com.pp.gossiphub.Guard.d(new byte[]{-97,-114,100,77,104,42,-23,-53,-95,-102,34,-63,-25,-20}, 204) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{77,-8,-60,-22,-99,96,66,102}, 109) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-78,-33,-91,-126,108,72,62,75,-21,-53,-89,-111,99,9,100,23,-22,-60,-82,-1,-101,115,72,62,8,-71,-63,-72,-125,103,20,7,0,-23,-7,-117,-50,111,73,39,5,-2,-120,-95,-119,119,4,42,12,-14,-44,-34,-80,-119,60,90,47,13,-9,-105,-67,-112,109,19,53,20,-2,-54,-68,-116,120,66,37,7,-90}, 146)));
        };

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout pill = new LinearLayout(this);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(8), dp(8), dp(8), dp(8));

            ImageView icon = new ImageView(this);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(22), dp(22));
            iLp.setMarginEnd(dp(6));
            icon.setLayoutParams(iLp);
            if (methLogos[i] != 0) {
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
                icon.setImageResource(methLogos[i]);
                clipRounded(icon, 5);
            } else {
                icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                icon.setImageDrawable(VectorIcons.make(VectorIcons.ICON_GLOBE, methColors[i]));
            }

            TextView mb = new TextView(this);
            mb.setText(methNames[i]);
            mb.setTextSize(11.5f);
            mb.setTypeface(Typeface.DEFAULT_BOLD);
            mb.setSingleLine(true);

            pill.addView(icon);
            pill.addView(mb);
            attachPressAnim(pill);
            pill.setOnClickListener(v -> {
                if (idx == 3) {
                    showOtherCountryPaymentDialog(g, selPlanTitle[0], selUsd[0]);
                    return;
                }
                selMethod[0] = methNames[idx];
                refreshMethodUi.run();
            });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 0) mlp.setMarginEnd(dp(6));
            pill.setLayoutParams(mlp);
            methBtns[i] = pill;
            methLbls[i] = mb;
            if (i < 2) methRow1.addView(pill);
            else methRow2.addView(pill);
        }
        step2Box.addView(methRow1);
        step2Box.addView(space(6));
        step2Box.addView(methRow2);
        step2Box.addView(space(10));

        // Merchant number box + Copy
        LinearLayout numCard = new LinearLayout(this);
        numCard.setOrientation(LinearLayout.VERTICAL);
        numCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        numCard.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFE2E8F0, 1));
        LinearLayout numHdrRow = new LinearLayout(this);
        numHdrRow.setOrientation(LinearLayout.HORIZONTAL);
        numHdrRow.setGravity(Gravity.CENTER_VERTICAL);
        numHdrRow.addView(ivNumLogo);
        numHdrRow.addView(tvNumTitle);
        numCard.addView(numHdrRow);
        numCard.addView(space(4));

        LinearLayout numRow = new LinearLayout(this);
        numRow.setOrientation(LinearLayout.HORIZONTAL);
        numRow.setGravity(Gravity.CENTER_VERTICAL);
        tvNumValue.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnCopyNum = new TextView(this);
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{36,-23,-43,-67}, 103)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{12,26,-29,-44,-67,-103,98,21,26,6,-1,-45,-75,-99}, 92), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{12,37,31,-28,-54,-94,-108,37,71,44,18,-24,-59,-37,-1}, 44)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,85,9,-81,-86,-90,-61,52,67,100,95,-32,-71,-106,-67,-38,7,90,126,127,-9,-112,-64,-108,53,4,49,86,-89,14,-83,-54,13,74,111,111,-25,-128,-28,-124,37,29,-31,0,89,-84,-35,-6,-60,122,31,78,23,-79,-76,-76,-43,58,-111,-8,15,-88,-126,-84,-52,13,73,110,73,-26,-125,-20,89,-94,-27,-120,-102,-58,47,5,106,34,-45,-111}, 140), com.pp.gossiphub.Guard.d(new byte[]{-22,-96,-103,105,89,106,61,-6,-58,-88,-106,101,64,54,8,-17,-15,-98,-108,-72,59,18,13,10,-17,-1,-111,-35}, 175)));
        etTrx.setSingleLine(true);
        etTrx.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etTrx.setTextColor(0xFF0F172A);
        etTrx.setHintTextColor(0xFF94A3B8);
        etTrx.setTextSize(14f);
        etTrx.setTypeface(Typeface.MONOSPACE);
        etTrx.setPadding(dp(12), dp(11), dp(12), dp(11));
        etTrx.setBackground(cardBg(0xFFF8FAFC, 10, 0xFFCBD5E1, 1));
        step2Box.addView(etTrx);

        final TextView tvErr = new TextView(this);
        tvErr.setTextColor(0xFFDC2626);
        tvErr.setTextSize(11.5f);
        tvErr.setPadding(dp(2), dp(6), dp(2), dp(2));
        tvErr.setVisibility(View.GONE);
        step2Box.addView(tvErr);

        box.addView(step1Box);
        box.addView(step2Box);
        box.addView(space(12));

        // Action Buttons Row
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,15,36,69,-78,-63,-26,-13,-98,59,12,59,93,-108,-40,-15,-46,117,19,83,-46,-15,-106,-24,-114,43,18,43,76,-93,8,111,40,-32,-36,-73,-53,33,-62,-71,-52}, 103), com.pp.gossiphub.Guard.d(new byte[]{-11,-65,-127,108,13,118,37,-11,-54,-65,-108,126,91,110,32,-23,-33,-94,-122,108,7,-92,-29,22}, 187))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,96,12,-84,-83,-87,-50,55,70,99,91,-29,-124,-22,-128,-39,32,93,122,124,58,-39,-2,-28,-74,85,114,102,-14,-106,-48,79,110,11,80,11,-83,-82,-88,-63,46,69,98,93,-30,-121,-16,-65,-39,26,92,125,101,57,-40,-15,-29,117,18,99,18,-74,-79,-81,-56,37}, 143), com.pp.gossiphub.Guard.d(new byte[]{-15,-93,-105,109,69,59,65,-90,-65,-7,-72,-110,126,72,56,12,-14,-106,-103,-99,112,87,63,3,-22,-114,-122,-119,114}, 167))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-60,-15,-96,127,24,119,28,-68,-73,-71,-34,56,86,115,74,-13,-108,-60,-112,40,41,45,74,-105,10,-87,-50,45,70,99,84,-29,-124,-2,-128,-39,50,93,122,75,-6,-98,-43,-105,48,17,52,85,-70,17,-80,-55,27,77,106,91,-22,-114,-55,-121,32,13}, 35), com.pp.gossiphub.Guard.d(new byte[]{118,53,66,-47,83,71,47,3,-21,-50,-22,-71,100,70,40}, 148)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,45,64,25,96,29,-70,-97,-70,-33,39,87,112,71}, 67), com.pp.gossiphub.Guard.d(new byte[]{63,-6,-44,-70,-99,123}, 124)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        btnNext.setOnClickListener(v -> {
            step1Box.setVisibility(View.GONE);
            step2Box.setVisibility(View.VISIBLE);
            btnNext.setVisibility(View.GONE);
            btnVerify.setVisibility(View.VISIBLE);
            btnBack.setVisibility(View.VISIBLE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,23,46,74,-127,-53,-20,-10,104,0,65,5,-94,-119,98,-127,39,55,-111,61,91,-77,0,121,-104,49,28,53,83,-108,-46,-9,-34,111,9,74,12,-83,-126,-87,-49,10,70,99,123,35,-62,-25,-40,-97,56,19,60,92,-105,-39,-2,-35,118,19,124,19,-75,-68,-80,-55,38,-115,44,77,-97,-55,-18,-41,102,2,69,3,-92,-119}, 113), com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-126,118,5,118,67,-19,-57,-32,-19,-34,-1,-68,-7,90,-38,-41,-70,-122,121,81,39,23,-79,-32,-82,-105,96,73,37,30}, 169))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-65,92,93,94,59}, 159) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-93,64,65,66,-33,78,92,37,26,-8,-43,-67,-51,54,-43,-13,-64}, 131) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-100,-13}, 188) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-76,-53,-19,-28,104,1,89,5,-93,-92,-94,-57,42,-65,94,122,91,52,-38,-2,-48,-83,-106,53,82,-71,-46,-10,-3,111,8,98,12,-83,-108,-87,-50,18,70,98,99,-29,-124,-35,64,-97,56,5,60,93,-91,-39,-2,-59,118,18,83,19,-76,-92,-80,-56,3,77,106,116,42,-55,-18,-14,102,3,116,3,-91,-96,-96,-7,-42}, 206), com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-93,-107,36,18,98,14,-26,-65,-116,-3,30,-101,-104,121,43,-14,-38,-80,-105,103,18,1,28,-18,-64,-19,-60,58,10,13,13,-15,-49,-90,-127,42}, 136))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,68,-5,-100,-7,-104,49,9,53,82,-122,18,5,2,-9,-25,-119,-52,-21,-116,-17,-120,33,25,37,66,-85,2,105,-128,-39,11,93,122,85,-6,-97,-14,-105,48,32,52,84,-97,-47,-10,-40,110,10,75,-53,-22,-114,-29,71,102,3,65,3,-92,-76,-96,-8,-13,125,26,108,26,-65,-120,126}, 190), com.pp.gossiphub.Guard.d(new byte[]{117,40,6,-29,-46,-91,-1,-101,115,72,62,8,-71,-39,-9,-128,116,88,58,22,-79,-28,-67,-113,99,95,42,9,-3,-63,-88,-120,37,109,7,66,-87,-12,-51,-90,-76,88,18,116}, 37))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,1,42,78,-113,-57,-32,-53,100,4,69,1,-90,-73,-34,-6,-15,123,28,70,-40,-9,-112,-8,-108,52,53,49,86,-65,-50,-21,-45,107,12,98,8,-95,-104,-91,-62,4,-126,33,70,70,-2,-101,-58,-101,61,52,56,81,-115,-43,-13,-12,-68,-97,-2}, 109), com.pp.gossiphub.Guard.d(new byte[]{101,55,3,-7,-55,-73,-124,98,76,106,57,-23,-34,-85,-128,106,87,98,50,-51,-52,-112,-13,-46}, 51)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-84,-64,-104,-39,-99,58,11,58,95,-89,-41,-16,-34,116,21,108,17,-74,-88,110,-115,42,56,-22,9,-82,-78,-90,-62,4,-125,34,71,-100,-1,-103,-38,-100,61,18,57,94,-87,-42,-13,-60,115,21,86,16,-87,-79,109,-116,45,63,41,78,-73,-58,-30,-27,99,4,105}, 195), com.pp.gossiphub.Guard.d(new byte[]{-109,-127,113,75,39,25,95,-72,-99,-101,-98,116,92,42,22,-30,-48,-12,-65,123,82,53,1,-3,-56,-20,-96,111,80}, 197))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{44,9}, 67), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,111}, 216), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-9,-57,-93,-111,123,71,34,2,-44,-50,-88,-111,116}, 147), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{34,15,-11,-13,-81,-113,127,65,36,3,-10}, 79), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{74,60,31,-29,-39}, 47), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,91,-16,-120,-55,-115,42,5,42,78,-113,-57,-32,-51,100,4,79,1,-90,-128,30,-67,-38,54,90,126,127,-9,-112,-27,-108,53,13,49,86,-92,-50,-21,-46,107,12,78,-56,-25,-128,-48,-124,37,18,33,70,65,62,-35,-6,-44,122,31,102,23,-79,-86,-76,-43,58,81,118,80,-18,-120,-24,75,106,15,93,7,-96,-102,-92,-59,25,65,103,94,30,-69,-87,-69,-35,20,88,113,65,-11,-110,-16,82,113,22,101,14,-85,-100,107,-118,47,46,39,64,-87,-60,-27,-36,97,6,15,-2,29,-70,-95,-70,-34,31,87,112,66,-12,-108,-33,-111,54,48,46,75,-78,11,-86,-49,29,71,96,85,-28,-124,-61,-127,38,55,94,120,88}, 179), com.pp.gossiphub.Guard.d(new byte[]{67,83,40,29,-22,-64,-71,-52,125,79,59,1,-31,-49,-90,-123,119,75,46,14,95,-8,-36,-75,-105,127,93,118,87,-43,-35,-79,-112,121,17,4,29,-10,-28,-120,-53,44,9,41,10,-23,-48,-86,-105,44}, 19));
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, err));
                        tvErr.setVisibility(View.VISIBLE);
                        shakeView(box);
                    }
                });
            }).start();
        });

        box.addView(btnNext);
        box.addView(btnVerify);
        box.addView(space(6));
        box.addView(btnBack);
        box.addView(space(6));
        box.addView(btnClose);

        // Fetch live merchant numbers from Firestore (same source as PP Quest)
        refreshMethodUi.run();
        new Thread(() -> {
            final JSONObject nums = Guard.fetchLivePaymentNumbers();
            ui.post(() -> {
                if (isFinishing() || nums == null) return;
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-38,-79,-100,102}, 146), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-57,-94,-123,103}, 135), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-54,-89,-120,103,85}, 134), "").trim();
                if (!b.isEmpty()) liveNums[0] = b;
                if (!n.isEmpty()) liveNums[1] = n;
                if (!r.isEmpty()) liveNums[2] = r;
                refreshMethodUi.run();
            });
        }).start();

        dlg.show();
        animatePopScaleIn(box);
    }

    private void showOtherCountryPaymentDialog(final GameEntry g, final String planLabel, final double usdPrice) {
        if (isFinishing()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(16));
        box.setBackground(roundBox(0xFFFFFFFF, 16, 0xFF7DD3FC, 1));

        TextView badge = new TextView(this);
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{84,114,15,63,-53,-10,-106,-94,92,123,29,51,-35,-112,-115,-69,84,105,25,57}, 29)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-31,-54,-69,-97,119,15,8,31,-29,-58,-22,-90,125,83,53,12,-32,-58,-30,-93,97,113,89,49,29,-1,-33,-86,-112,40}, 117));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{15,24,-8,-60,-89,-120,124,78,37,69,-26,-24,-93,-110,104,51,30,19,29,-4,-37,-67,-44,55,87,59,16,-77,-32,-66,-109,100,75,57,76,-24,-62,-84,-117,108,73,48,16,-93,-53,-78,-64,-112,112,81,37,91,-5,-49,-71,-98,122,84,54,31,-9,-111,-89,-122,122,69,37,5,-86,-21,-87,-119,97,73,37,7,-25,-46,-88,-15,-12,23}, 78)
                + com.pp.gossiphub.Guard.d(new byte[]{85,93,122,0,-9,-62,-10,-108,102,86,114,30,-27,-37,-67,-124,104,78,106,43,-23,-55,-95,-119,101,71,39,18,-24,-77,-98,-83,-112,126,91,42,29,-73,-43,-70,-102,103,83,50,4,-81,-63,-72,-98,43,69,47,14,-18,-59,-84,-123,111,2,0,4,18,-9,-45,-4,-97,115,75,61,20,-30,-39,-83,-45,125,95,112,59,-21,-63,-87,-116,120,72,37,71,-14,-54,-28,-109,119,83,35,55,31,-18,-39,-5,-125,118,77,37,86}, 28)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{-111,-108,121,86}, 214)) + com.pp.gossiphub.Guard.d(new byte[]{-65,-106}, 159) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{-65,92,93,94,59}, 159) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{17,119,26,-4,-41,-74,-100,98,85,111,5,-24,-43,-21,-97,122,65,41,1,-91,-26,-86,-116,96,78,92,59,81,-68,-21,-69,-128,72,86,58,89,-76,-16,-96,-120,96,91,33,65,-84,-60,-72,-55,65,73,50,0,-10,-51,-93,-107,105,112,80,60,16,-69,-39,-72,-118,115,69,123}, 56));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{25,22,-10,-61,-73,-106,96,19,19,21,-3,-58,-96,-51,36,107,8,5,-23,-60,-83,-120,107,77,39,24,-75,-85,-105}, 90)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{-47,-45,-78,-101}, 147));
        btnClose.setTextColor(0xFF475569);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnContact);
        box.addView(space(6));
        box.addView(btnClose);
        dlg.show();
        animatePopScaleIn(box);
    }

    private void showGeneratedKeyDialog(final GameEntry g, final String key, final int days, final int maxDev) {
        if (isFinishing() || key == null || key.isEmpty()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(16));
        box.setBackground(roundBox(0xFFFFFFFF, 18, 0xFF6EE7B7, 2));

        TextView badge = new TextView(this);
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-40,113,23,72,14,-85,-126,-85,-51,14,72,97,78,-27,-125,-50,-126,39,63,-97,62,91,-92,-37,-4,-46,120,17,100,-43,-10,-77,-16,81,112,9,124,13,-86,-107,-86,-49,15,71,96,93,-28,-124,-59,-127,38,55,94,122,113,-5,-100,-31,88,119,16,64,20,-76,-78,113,-112,41,10,45,75,-125,-54,-17,-40,103,0,122,-60,-29,-124,-8,-128,-40,1,93,123,124,-6,-97,-61,-105,49,50}, 52), com.pp.gossiphub.Guard.d(new byte[]{-20,-102,-93,84,125,25,34,-75,-30,-106,-96,88,118,6,43,-55,-116,41,106,-85,8,12,35,-36,-124,-124,-89,79,101,109,31,41,-39,-1}, 188))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{-94,67,64,125,-34}, 130) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-94,-122,118,72,45,58}, 134) : (days + com.pp.gossiphub.Guard.d(new byte[]{87,-46,-44,-83,-128}, 119))) + com.pp.gossiphub.Guard.d(new byte[]{15,102}, 47) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{64,59,-5,-53,-75,-104,127,16}, 96) : com.pp.gossiphub.Guard.d(new byte[]{-31,-92,-102,104,84,63,30,-23,-112}, 193)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(15f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(10));

        LinearLayout keyBox = new LinearLayout(this);
        keyBox.setOrientation(LinearLayout.HORIZONTAL);
        keyBox.setGravity(Gravity.CENTER_VERTICAL);
        keyBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        keyBox.setBackground(roundBox(0xFFF8FAFC, 12, 0xFF4F46E5, 1));

        TextView tvKey = new TextView(this);
        tvKey.setText(key);
        tvKey.setTextColor(0xFF312E81);
        tvKey.setTextSize(15f);
        tvKey.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvKey.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnCopy = new TextView(this);
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{46,-29,-37,-77,-55,67,66,63}, 109)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{16,15,94,-47,-12,-117,-38,85,81,52,19,-5,-57,-74,-46,90,85,54}, 64), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-32,116,20,82,-47,-16,-119,-37,-115,42,1,42,79,-73,7,-90,-61,61,67,101,126,-32,-72,-71,-67,-38,0,90,126,127,54}, 55), com.pp.gossiphub.Guard.d(new byte[]{-25,-93,-118,109,73,53,0,-92,-56,-89,-104,32,124,81,45,21,-2,-34,-8}, 171))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,13,65,102,88,-34,-3,-102,-50,-102,62,56,-9}, 68) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-59,-103,62,8,-10,21,-78,-110,-78,-41,47,79,104,64,-20,-115,-12,-119,46,32,38,67,-68,-61,-27,-26,-96,127,24,113,28,-68,-73,-71,-34,56,86,115,88,-13,-108,-24,-112,41,16,45,74,-69,10,-87,-50,18,70,99,84,-29,-124,-1,64,-97,56,18,60,93,-92,-39,-2,-37,118,18,83,19,-73,-107,112,-113,40,5,44,77,-75,-55,-18,-3,102,2,67,3,-92,-111,96,-65,-40,49,92,125,68,-7,-98,-56,-106,51,28,51,85,-106,16,-81,-56,23,76,109,84,-23,-114,-19,70,101,2,101,2,-89,-97,-33,-7,-30,124,28,93,-39,-8,-111,-39,-107,50,37,50,87,-72,-49,-24,-46,-84,75,108,108,-24,-128,-53,-123,34,12,34,71,-66,-1,-104,-56,-100,60,55,57,94,-120,-42,-13,-53,115,20,124,16,-88,-87,-83,-54,20,-118,41,78,-110,-58,-29,-44,99,5,64,0,89,-74,28}, 28),
                com.pp.gossiphub.Guard.d(new byte[]{58,-27,-59,-72,-54,98,77,62,70,-10,-47,-77,-110,110,82,75,45,93}, 110) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-84,-49,-81,-97,97,68,35,75}, 140) : com.pp.gossiphub.Guard.d(new byte[]{78,-23,-55,-67,-125,106,77,52,72}, 110)) + com.pp.gossiphub.Guard.d(new byte[]{-69,-23,-72,-114,114,22,60,0,-77,-35,-93,-48,123,79,61,76,-54,-55,-67,-127,113,71,49,1,-93,-20,-82,-105,-33,124,88,48,20,-19,-104}, 155)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-43,-103,62,33,54,83,-68,-45,-12,-50,-80,79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-12,96,56,51,61,90,-124,-38,-1,-57,119,16,120,20,-76,-75,-79,-42,16,-114,45,74,-98,-54,-17,-40,103,1,68,4,-91,-118,97,72,62,-3,-55,-75,-115,123,77,61,87,-40,-38,-93,-38}, 28), com.pp.gossiphub.Guard.d(new byte[]{88,91,35,31,-29,-43,-89,-105,49,126,32,25}, 25))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,106,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-10,98,6,77,63,88,-126,-36,-3,-59,121,30,122,22,-78,-77,-77,-44,14,-112,47,72,-76,-52,-19,-16,105,15,74,6,-93,-65,-93,-59,6,-114,-111,-16}, 177), com.pp.gossiphub.Guard.d(new byte[]{125,56,14,-16,-50,-74,-126,124,90,52,82,-38,-43,-74,-64,35,2}, 60)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-25,103,0,83,4,-91,-118,-95,-58,-64,-66,93,122,126,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-6,110,10,65,11,-84,-74,-88,-63,57,69,98,78,-30,-122,-57,-65,-40,2,-100,59,92,-116,-40,-15,-58,117,19,82,18,-73,-104,111,70,-52,-49,-65,-125,127,73,51,3,-91,-22,-84,-107,40}, 42), com.pp.gossiphub.Guard.d(new byte[]{82,81,37,25,-7,-49,-71,-119,43,100,38,31}, 19))));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, targetGid, false, false);
                    } else {
                        tvNote.setTextColor(0xFFDC2626);
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{9,4,-14,-52,-78,-126,118,72,47,49,94,-5,-35,-78,-106,124,92,121,86,-59,-40,-74,-109,98,85,111,13,-30,-36,-78,-54,98,77,62,70,-28,-54,-89,-62,96,67,75,55,11,-3,-49,-65,-39,117,86,56,0,-11,-33,-66,-120,62}, 72));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-4,-107,50,3,50,86,-105,15,-82,-53,9,75,109,100,-24,-127,-23,-123,34,29,34,71,-107,-1,-103,-48,-100,61,37,57,94,-88,-42,-13,-39,115,21,86,16,-87,-79,109,-116,45,63,41,78,-73,-58,-29,-56,99,5,74,-64,-41,93,81,51,8,-1,-112}, 24), com.pp.gossiphub.Guard.d(new byte[]{126,48,20,-23,-36}, 61)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnActivate);
        box.addView(space(6));
        box.addView(btnClose);
        dlg.show();
        animatePopScaleIn(box);
    }

    private void showNonRootGuideDialog() {
        if (isFinishing()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(16));
        box.setBackground(roundBox(0xFFFFFFFF, 18, 0xFFFDE68A, 2));

        TextView badge = new TextView(this);
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-33,118,19,124,-34,-14,-105,-32,-113,41,44,44,77,-107,9,-88,-63,39,69,98,92,-30,-121,-19,-65,-40,35,92,125,125,-7,-98,-17,86,117,18,68,18,-73,-114,-81,-56,10,76,109,75}, 57), com.pp.gossiphub.Guard.d(new byte[]{120,26,58,-66,-32,-98,-65,91,14,9,41,-35,-29,-118,-83,39,107,10,32,-58}, 54))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-92,-53,-20,-63,-91,71,96,85,-28,-124,-61,-127,38,0,-98,61,90,-80,-38,-2,-13,119,16,125,20,-76,-75,113,-112,41,59,45,75,-117,-54,-17,-59,103,0,123,4,-91,-114,-95,-57,-8,-66,93,122,87,-6,-98,-43,-105,48,26,52,85,-66,-47,-10,-42,110,11,114,11,-84,-103,104,-121,32,48,36,69,-78,-63,-26,-13,-98,58,59,59,92,-79,7}, 206), com.pp.gossiphub.Guard.d(new byte[]{31,25,-30,-108,-89,-99,49,101,60,11,-83,-61,-91,-54,71,71,41,75,-41,-53,-84,-106,33,112,87,49,19,-7,-56}, 87)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-44,-102,63,63,-9,22,-77,-97,-77,-43,26,80,105,70,-19,-117,-52,74,-37,-57,-88,-110,37,-60,-27,-56,97,6,1,62,91,-113,-37,-3,-26,120,17,104,-43,-12,-107,-3,-111,54,17,46,74,-109,-53,-20,-63,104,1,121,5,-95,-121,98,-127,38,59,94,123,80,-5,-99,-34,88,119,16,83,20,-75,-104,-79,-42,39,78,107,83,43,-54,-17,-25,103,0,66,-60,-29,-124,-60,-128,-40,19,93,122,84,-6,-97,-26,-105,48,31,52,84,-107,17,-80,-55,54,77,106,71,42,-55,-18,-16,102,2,67,3,-92,-113,108,127,-98,59,22,59,93,-108,-40,-15,-58,117,18,109,18,-73,-73,-81,-56,53,-116,43,76,-102,8,-89,-64,18,68,101,92,-31,-122,-72,-66,-37,61,-101,58,95,-76,-41,-15,-8,116,21,98,17,-74,-111,-82,-53,5,75,108,117,40,-57,-32,-16,100,5,114,1,-90,-69,-34,-6,-5,-69,90,127,82,-9,-112,-21,-108,53,2,49,86,-93,-50,-22,-21,107,12,97,8,-94,-126,79,110}, 29)
                        + com.pp.gossiphub.Guard.d(new byte[]{48,73,-90,-51,-22,-61,-89,73,110,87,-26,-126,-59,-125,36,62,-32,63,88,-74,-36,-4,-15,121,30,127,22,-78,-77,115,-110,55,39,47,73,-118,-52,-19,-60,-87,72,97,95,-27,-125,-50,-126,39,15,95,120,67,-4,-99,-49,86,120,17,81,21,-78,-101,-78,-41,12,79,105,106,-20,-115,-33,-119,47,42,38,67,-101,3,-94,-57,26,127,24,99,28,-67,-120,-71,-33,22,-106,53,82,-122,-46,-9,-64,111,8,105,12,-84,-83,105,-120,33,14,37,66,-68,-62,-25,-6,-97,57,58,60,93,-86,25,14,39,-2,-38,-70,-106,85,80,55,14,-82,77,106,70,-22,-113,-10,-121,32,21,36,68,-113,-63,-26,-59,-98,58,61,59,93,-122,-40,-15,-56,117,18,97,-46,-15,-106,-54,-114,42,33,43,76,-90,-56,-31,-40,101,2,105,2,-90,-89,31,12,18,-13,-49,-6,25,-66,-78,-74,-45,60,-109,50,87,-123,-49,-24,-35,108,12,77,-55,88,119,102,41,-52,-13,-30,1,-90,-77,-34,-6,-15,123,28,118,24,-79,-102,-75,-46,42,82,119,78,-17,-120,-3,76,107,12,92,8,-95,-106,-91,-61,2,66,103,72,-59}, 208),
                com.pp.gossiphub.Guard.d(new byte[]{110,80,126,25,-11,-55,-65,-102,108,23,4,26,-5,-57,-14,-107,117,91,43,14,-8,-50,-82,-55,103,73,102,17,-20,-54,-79,-63,112,119,81,51,25,-75,-102,-128,-105,98,22,54,21,-3,-110,-73,-126,106,75,33,21,-85,-56,-69,-121,112,85,32,68,-30,-50,-83,-64,-104,127,80,57,8,-74,-103,-88,-123,127,86,61,29,-11,-99,-16,-114,96,73,108,24,-17,-35,-67,-105,38,66,49,10,-26,-60,-77,-1,-106,120,78,62,84,-109,-78}, 32)
                        + com.pp.gossiphub.Guard.d(new byte[]{116,80,126,15,-23,-43,-6,-107,113,65,51,85,-13,-46,-65,-108,48,70,32,7,-23,-56,-66,-128,103,73,102,10,-22,-125,-93,-63,78,112,80,112,46,-12,-43,-83,-40,115,83,35,29,-16,-41,-3,-48,102,64,62,24,-22,-58,-91,-56,104,83,55,68,-15,-57,-94,-113,-110,115,88,50,31,-1,-35,-8,-95,70,93,59,29,-9,-10,-79,-120,111,13,58,2,-8,-35,-67,-122,106,5,33,13,-12,-56,-78,-80,-112,112,89,53,14,-71,-49,-66,-126,125,20,1,29,-2,-60,-17,-117,99,77,41,6,-20,-52,-3}, 32)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-79,-105,121,83,18,21,-12,-45,-15,-93,106,90,56,28,-85,-19,-68,-127,99,67}, 155)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{20,-17,-50,-87,-117,45,25,122,0,-67,-33,-76,-33,127,94,57,25,-23,-49,-90,-114,100,9,116,85}, 124));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-47,-37,-92,-100,125,95,46,10,-83,-6,-94,-104,125,93,38,10,-91,-32,-90,-108,104,67,90,126,85,-54,-21,-78,-106,118,82,17,20,-13,-46,-5}, 149)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{90,37,4,-1,-35,-9,-61,36,94,103,5,-30,-119,-90,-53,55,22,118,89,74,-83,-113,-17,-54,35,22,106,67}, 50));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,26,53,82,-69,-46,-10,-3,111,8,106,-52,-21,-116,-36,-120,33,22,37,67,-126,-62,-25,-56}, 120), com.pp.gossiphub.Guard.d(new byte[]{-109,-125,97,94,41}, 208)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnGuide);
        box.addView(space(6));
        box.addView(btnVm);
        box.addView(space(6));
        box.addView(btnClose);
        dlg.show();
        animatePopScaleIn(box);
    }
}
