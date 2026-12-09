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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-101,-3,-55,76,66,37,69,-74,-109,-16,-41}, 171));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{76,-84,-102,-99,-99,116,22,103,68,-95,-124}, 124));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{88,122,26,94,-64,-2,-97,-69}, 22).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{49,-47,-13,-15,-87,85,118,12}, 127) : com.pp.gossiphub.Guard.d(new byte[]{30,36,-59,-3}, 76);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-51,72,78,41,73,-70,-105,-12,-45}, 175);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{29,-10,-53,-92,-97,101,92,50,0,-13,-33,-67}, 122);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{61,-10,-53,-92,-97,101,20,27,19,-29,-46,-96,-100}, 122);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-89,-116,111,15,45,58,12,-6,-39,-68,-101,116,93,36,88,-14,-37,-96,-127,120,64,39,15,-1,-50,-92,-104}, 196);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{22,53,-92,-17,-118,-79,32,-3,-66,-1,92,-38,-39,-83,-111,97,83,117,57,-4,-42,-15,-96,110,64,40,0}, 70);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{-97,-93,68,126}, 205);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{119,75,-76}, 70);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{9,-18,-38,-76,-118,116,86,34,28,-5,-35,-118}, 125),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-2,-87,-120,127,91,33,19,-1,-123,-110,-122,112,72,38,54,29,-4,-56,-78,-107,119}, 173))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-97,-121,105,69,42,0,-92,-41,-83,-63,118,122,76,52,26,-30,-102,-72,-120,103,22,60,26,-25,-41,-74,-126,102,90,52,66,-85,-6,-91,-115,102,85,32,68,-25,-51,-74,-114,-109,113,92,56,91,-5,-41,-68,-41,127,91,39,7,-13,-35,-68,-49,122,69,41,75,-27,-49,-82,-114,101,76,37,15,-94,-15,-112,-1,-78,85,108,123,59,-55,-13,-7}, 202))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-6,-90,-108,104}, 191), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-61,104,0,75,5,-94,-109,-94,-57,63,127,24,112,28,-67,-123,-71,-34,30,-106,53,82,-67,-46,-10,-5,111,8,108,-52,-21,-116,-45,-120,33,24,37,66,-79,-62,-26,-31,95,124,61,72,-37,-6,-97,-49,-105,49,50,52,85,-68,17,-80,-55,29,-115,44,77,-78,-55,-17,-32,102,3,91,3,-92,-89,-96,-7,-44,-67,92,125,109,-7,-98,-23,-106,51,51,51,84,-80,16,-81,-56,43,76,108,109,-23,-114,-47,-122,34,37,35,68,-87}, 43),
                com.pp.gossiphub.Guard.d(new byte[]{-27,-90,-106,100,88,53,24,-82,-32,-93,-113,111,9,-86,-25,18,-123,-122,-111,109,86,51,58,94,-6,-35,-74,-97,106,20,119,6,-25,-35,-80,-105,98,16,105,78,-61,-61,-91,-57,91,71,40,18,-91,-41,-90,-106,116,80,31,57,8,-11,-33,-65,-118}, 181))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-17,-94,69,124}, 145));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{79,-40}, 111) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{1,4,-23,-58,-30,-93,111,112,77,41,25,-23,-102,-118,-115,126,66,48}, 70));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-61,36,-113,33,70,94,-2,-101,-29,-101,60,20,56,81,-88,-43,-14,-12,114,23,104,-49,-18,-117,-12,-117,45,40,40,65,-74,-59,-30,-10,98,6,77,63,88,-86,-36,-3,-59,121,30,115}, 69), com.pp.gossiphub.Guard.d(new byte[]{-85,-108,-100,-78,64,124,23,54,-78,-30,-107,-84,91,127,9,47}, 154))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{43,-29,-53,-89,-125,122,64}, 110) : com.pp.gossiphub.Guard.d(new byte[]{48,73,-94,-51,-22,-43,106,15,74,7,-96,-105,-92,-59,60}, 208)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-18,-60}, 139) : com.pp.gossiphub.Guard.d(new byte[]{13,-32}, 111);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-42,-90,-123,75,95,51,31,-9}, 183), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-102,-55,68,111,22}, 171));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{68,99}, 50));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,27,40,65,-111,-59,-30,-28,98,7,104,-1,30,-69,-87,-69,-36,41,88,112,119,-11,-110,-5,82,113,22,74,14,-85,-119,-85,-52,37,72,97,88,37,-60,-27,-54,97,6,27,62,90,-99,-37,-4,-47,-72,87,112,112,-12,-108,-33,-111,54,0,46,75,-78,-53,-20,-4,104,1,120,5,-94,-86,-94,-57,40,127,25,80,28,-67,-91,121,-104,49,32,53,83,-110,-46,-9,-62,111,9,76,12,-83,-126}, 107), com.pp.gossiphub.Guard.d(new byte[]{-23,-80,-97,121,22,60,26,-77,-35,-93,-48,108,92,40,13,-1,-49,-23,-119,39,72,32,19,-93,-61,-94,-125,-112,107,83,40}, 186)));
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

        TextView tvDevLock = new TextView(this);
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{48,72,-87,13,-84,-51,43,73,110,88,-26,-125,-23,-125,36,31,32,121,121,-3,-102,-29}, 208), com.pp.gossiphub.Guard.d(new byte[]{69,-77,-10,-108,-90,70,109,8}, 116)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,35,80,105,121,-19,-118,-52,-118,47,0}, 83), com.pp.gossiphub.Guard.d(new byte[]{-126,-103,104,64,109,37,-27}, 209)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,31,54,83,-80,-45,-11,-16,112,9,102,-51,-20,-115,-49,-119,47,42,38,67,-85,-61,-28,-33,96,57,43,61,90,-91,-38,-1,-15,119,16,125,20,-76,-65,-79,-42,16}, 121), com.pp.gossiphub.Guard.d(new byte[]{93,79,57,26,-18,-36,-8,-74,117,86,59,6,-4,-59}, 30)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-36,-103,62,29,54,83,-68,-45,-12,-49,112,9,126,-51,-20,-115,-30,-119,46,25,38,67,-86}, 28), com.pp.gossiphub.Guard.d(new byte[]{81,93,32,2,-3,-47,-74,-50,67,77,38,15}, 21)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-18,-124,-82,-58,39,103,41,1,-5}, 139));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,61,57,94,-71,-42,-14,-13,115,20,86,16,-87,-100}, 124), com.pp.gossiphub.Guard.d(new byte[]{-53,-64,-83,-126,102,9,9,3,-30,-41,-95,-112,113}, 142)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-1,-47,-94,-117,77,75,38,11,-32,-60,-23,-123,106,73}, 145));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,124,21,-78,-115,-78,-41,40,79,104,126,-20,-116,-43,-119,46,25,38,67,-76,-61,-27,-20,96,57,31}, 152), com.pp.gossiphub.Guard.d(new byte[]{25,9,-12,-43,-78,-117,113,70}, 73)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{103,36,97,0,-127,-126,-35,-34,-33,126,59,120,27,-104,-107,-76,-11,54,81,82,83,-14,-81,-20}, 133));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-36,117,18,109,18,-73,-120,-81,-56,30,76,108,117,-23,-114,-7,-122,35,20,35,69,-116,-64,-103,-1,93,124,29,114,25,-66,-120,-74,-45,34,83,117,124,-16,-119,-44,-115,42,20,42,79,-84,7,-90,-61,17,67,100,81,-32,-72,-65,-67,-38,51}, 56), com.pp.gossiphub.Guard.d(new byte[]{-58,-53,-83,-124,104,82,82,126,45,-3,-56,-87,-114,119,69,50}, 133)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-95,-30,35,66,63,124,31,-100,-103,-72,-7,58,85,86,87,-10,-77,-16,-109,16,13,44,109,-82}, 67));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,70,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-94,-74,-45,42,83,116,120,-16,-119,-26,-115,43,38,42,79,-105,7,-90,-61,32,67,101,105,-32,-71,-114,-67,-38,36,-102,57,94,-126,-42,-13,-60,115,21,80,16,-87,-122,109,-114,13,56}, 133), com.pp.gossiphub.Guard.d(new byte[]{29,15,-7,-38,-82,-100,56,118,53,22,-5,-58,-68,-123,48,9,110,33,-29,-56,-95,-55,76,66,48,12,-25,-58,-30,3,-122,-115}, 94))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,63,76,109,125,-23,-114,-64,-122,35,12,-29,2,-89,-75,-33,-8,-51,124,28,91,25,-66,-97,118,-105,18,33}, 79), com.pp.gossiphub.Guard.d(new byte[]{-61,-58,-87,-125,44,98,36,73,106,33,84}, 144))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,29,36,69,-94,-63,-26,-32,-98,59,41,-5,26,-65,-65,-73,-48,59,84,116,117,-15,-106,-56,-114,43,30,-21,10,-81,-89,-89,-64,41,68,101,96,33,-64,-103,-12,-99,58,5,58,95,-96,-41,-16,-26,116,20,77,17,-74,-111,-82,-53,60,75,109,100,-24,-127,-25,69,100,5,100,1,-90,-96,-34,-5,-44}, 103), com.pp.gossiphub.Guard.d(new byte[]{-100,-121,111,72,59,2,-90,-64,-86,-105,103,83,96,62,94,-21,-35,-73,-109,125,24,50,27,-12,-35,-65,-46,112,94,43,78,-3,-51,-72,-103,126,71,53,2,-85}, 204))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,118,27,-68,-121,-72,-47,46,85,114,96,-14,-106,-49,-113,40,19,44,77,-70,-55,-17,-22,102,3,101,-61,-30,-121,-43,-65,-40,51,92,125,80,-7,-98,-62,-106,50,57,51,84,-90,-48,-24,-23,-83,76,108,70,41,-56,-31,-29,101,2,86,2,-90,-83,-33,-8,-54,124,29,106,25,-65,-80,-74,-45,36,-109,50,87,-87,-49,-24,-55,108,12,77,-55,-24,-127,-1,-123,34,15,34,70,-121}, 158), com.pp.gossiphub.Guard.d(new byte[]{-47,-63,-52,-83,-118,115,73,62,89,-11,-62,-91,-127,52,81,55,81,-15,-37,-18,-127,105,74,57,29,-88,-111,-26,-122,108,66,48,0,-29,-21,-37,-81,-113,53}, 129))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-41,124,29,100,25,-66,-113,-74,-45,7,83,117,110,-16,-119,-16,-115,42,27,42,78,-123,-57,-32,-60,-92,67,100,71,-32,-72,-65,-67,-38,4,90,126,115,55,-42,-13,-38,115,21,86,16,-87,-100,-83,-53,12,74,111,64,-25,-128,-6}, 63), com.pp.gossiphub.Guard.d(new byte[]{119,39,22,-9,-44,-83,-109,100,108,30,57,19,-69,-44,-74,-116,55,91,52,0,-16,-38,-1}, 39))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-43,-113,41,32,44,77,-91,-55,-18,-39,102,3,81,3,-92,-97,-96,-7,-9,125,26,115,26,-66,-75,-73,-48,10,-108,51,84,-75,-48,-24,-26,109,10,123,10,-81,-105,103,-122,35,29,35,68,-101,-64,-104,-45,-99,58,32,58,94,-97,25,120,91}, 18), com.pp.gossiphub.Guard.d(new byte[]{-16,-96,-108,113,91,39,3,-21,-117,-85,-118,107,72,51,11,-16,-115,-20,-49}, 179))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,115,0,89,-119,-35,-6,-4,122,31,112,-41,-10,-109,-19,-109,52,43,48,72,-125,-51,-22,-16,106,14,79,-55,40,11}, 131), com.pp.gossiphub.Guard.d(new byte[]{-14,-87,-72,-112,116,82,60,90,-16,-42,-7,-40,59}, 161)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{25,2,-30,-35,-79,-99,102,88,51,14,-6,-60,-93,-123,42,79,41,14,-22,-64,-96}, 88) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{76,109,111,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-12,93,124,29,124,25,-65,-80,-74,-45,2,83,117,112,-16,-119,-26,77,-93,-117,42,79,-94,-57,-31,-24,100,5,114,1,-90,-96,-34,-5,-47,123,28,102,24,-79,-65,117,92,115,20,99,16,-87,-71,-83,-54,12,74,111,64,39,-58,-29,-1,99,4,127,0,88,-126,-35,-6,-59,122,31,95,-34}, 172),
                com.pp.gossiphub.Guard.d(new byte[]{102,39,17,-27,-37,-76,-121,47,111,61,28,-85,72,73,74,39,100,55,11,-12,-47,-92,-64,-72,127,80,57,8,-70,-97,-8,-80,99,92,48,22,-31,-111,-8,-95,97,13,0,4,-19,-64,-90,-50}, 54))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-66,-37,52,91,124,81,53,-41,-16,-59,116,20,83,17,-74,-80,110,-115,42,7,42,79,-74,7,-90,-61,44,67,100,69,-32,-72,-65,-67,-38,51,-102,57,94,-112,-42,-13,-3,115,20,77,16,-87,-112,-83,-54,59,-118,41,78,-66,-58,-29,-42,99,5,70,-64,-40,78,79,57,13,-13,-36,-81,-41,87,69,36,84,-78,81,118,73,-18,-117,-13,-117,45,54,40,64,-127,5,-92,-59,21,65,103,88,30,-69,-110,123,-102,63,10,55,80,-86,-44,-11,-54,113,23,66,14,-85,-77,107,-118,47,59,-25,-80,85,76,44,12,-28,-25,-34,-71,-100,60,-37,-4,-63,120,16,81,21,-78,-84,-78,-41,22,79,104,71,44,-53,-20,-2,104,1,120,5,-94,-92,-94,-57,33,-65,94,123,90,-5,-99,-34,-104,49,32,53,82,-73,-46,-10,-9,-81,78,107,70,-21,-116,-9,-120,33,22,37,66,-81,-62,-26,-25,-97,56,21,60,94,-66}, 94),
                com.pp.gossiphub.Guard.d(new byte[]{-11,-75,-105,53,69,57,26,-32,-109,-67,-125,48,65,43,26,-84,-35,-93,-102,97,83,41,23,-69,-125,-106,-128,112,63,25,13,14,-2,-52,-80,-99,96,22,20,4,-29,-107,-15,-111,109,65,59,9,-85,-34,-90,-56,98,94,53,8,-20,-48,-92,-64,-104,127,80,57,8,-74,-103,-88,-123,127,86,49,0,-78,-105,-16,-100,107,89,57,27,-86,-50,-67,-114,98,64,55,67,-28,-56,-78,-84,-118,51}, 187)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{108,13,96,9,-81,-86,-90,-61,52,67,100,69,-32,-71,-127,-67,-38,4,90,127,71,55,-42,-13,-15,115,21,92,16,-87,-127,-83,-54,53,74,111,125,-25,-128,-5,-124,37,43,33,70,87,-2,-102,-47,-101,60,38,-8,23,-79,-110,-76,-43,13,81,118,80,46,-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,-69,-35,30,-104,55,80,-89,-44,-11,-25,-79,80,105,75,-19,-118,-11,-118,47,61,39,64,-87,-60,-28,-27,-95,66,63,74,-35,-4,-99,-33,-103,62,31,54,82,-103,-45,-12,-34,-80,79,104,70,-20,-116,-63,-119,46,15,38,66,-125,3,-94,-57,50,127,24,74,28,-67,-67,-71,-34,63,-106,53,82,-122,-46,-9,-64,111,8,127,12,-84,-83,105,-120,33,10,37,67,-114,-62,-25,-46,-97,56,40,-4,27,-68,-128,-72,-47,58,85,115,116,-14,-108,-12}, 140),
                com.pp.gossiphub.Guard.d(new byte[]{-41,-48,-77,-121,46,76,47,8,-27,-36,-90,-109,38,76,55,67,-15,-43,-78,-74,-99,105,80,34,90,-11,-41,-76,-99,112,80,115,6,-2,-112,-2,-50,105,73,61,3,-22,-51,-23,-58,72,81,47,22,-24,-115,-37,-69,-117,117,88,63,89,-12,-40,-79,-100,122,19,59,2,-80,-51,-94,-126,111,64,47,13,-90}, 146))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,99,16,-87,-71,-83,-54,12,74,111,64,39,-58,-29,-36,99,4,106,0,89,-84,7,124}, 147), com.pp.gossiphub.Guard.d(new byte[]{-14,-87,-72,-112,120,88,123,19,-9,-126,-9}, 161)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{19,50,-95,-20,-9,-114}, 67));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{50,103}, 18) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{22,17,-30,-53,-19,-88,106,89,33,10,-24,-57,-73,-128}, 81));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-113,-93,79,106,3,46,-56,-30}, 204)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{5,14,-18,-63,-53,-73,-109,123,27,30,16,-21,-57,-70,-108,109}, 67), com.pp.gossiphub.Guard.d(new byte[]{-23,-95,-115,100,77,44,10,-28,-116,-17,-50}, 170));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{17,29,-2,-61,-69,-50,72,66,44,3,-25,-51}, 83), com.pp.gossiphub.Guard.d(new byte[]{32,-14,-62,-15,-77,103,75,46,7}, 116));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,95,25,-65,-70,-74,-45,59,83,116,79,-16,-119,-37,-115,43,38,42,79,-105,-57,-32,-38,100,5,111,-63,-32,-71,-87,-67,-37,28,90,127,86,-9,-112,-19}, 156), com.pp.gossiphub.Guard.d(new byte[]{-19,-88,-123,98,6,9,13,-32,-57,-81,-109,-102,109}, 170)), com.pp.gossiphub.Guard.d(new byte[]{-91,-108,-110,-111,101,89,57,11}, 149));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{3,13,-20,-16,-55,-3,-70,119,85,56,12,-2,-40,-78,-44,87,91,34,0,-29,-49,-76}, 66));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{47,31,-2,-41,-70,-99,124,2}, 95) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,40,87,113,116,-12,-107,-51,81,112,9,84,13,-85,-84,-86,-49,29}, 90), com.pp.gossiphub.Guard.d(new byte[]{-3,-95,-126,120,11,9,1,-19,-60,-83}, 175)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,18,61,91,-102,-38,-1,-64,119,17,88,20,-75,-83,113,-112,41,43,45,75,-122,-54,-17,-57,103,0,123,4,-91,-73,-95,-57,-14,126,27,100,27,-67,-66,-72,-47,46}, 128), com.pp.gossiphub.Guard.d(new byte[]{-51,-63,-94,-97,127,10,8,11,-28,-61,-74,-105}, 143)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,112,1,-90,-95,-34,-5,-5,123,28,97,24,-80,-79,-75,-46,59,82,118,125,-17,-120,-11}, 132), com.pp.gossiphub.Guard.d(new byte[]{33,-27,-56,-81,-121,123,66,53}, 109)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-58,-110,54,48,-17,14,-85,-65,107,-118,47,24,39,64,-70,-60,-27,-61,97,6,0,62,91,-78}, 21), com.pp.gossiphub.Guard.d(new byte[]{27,10,-9,-34,-20,-51,42,123,45,3,-29,-64,-87}, 80)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{58,-24,-64,-82,-115,123,73,42,70,-83,-28,-127,-114,96,67,84,51,18,-14,-34,-93,-52,44,30}, 110), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,30,90,126,117,-9,-112,-6,-108,53,12,49,86,-82,-50,-21,-62,107,12,118,8,-95,-114,101,-124,37,55,33,70,87,-2,-102,-47,-101,60,38,56,81,-88,-43,-14,-26,114,22,93,15,-88,-78}, 93), com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-84,-107,97,124,74,125,61,-1,-41,-80,-106}, 132)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,68,18,-74,-73,-81,-56,35,-116,43,76,-79,-56,-31,-40,101,2,115,2,-90,-83,-33,-8,-25,-68,91,124,108,-8,-111,-26,-107,51,50,50,87,-72,1,96,67}, 149), com.pp.gossiphub.Guard.d(new byte[]{64,87,48,2,-20,-58,-19,-117,106,71,44,27,-87,-120,-21}, 19)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-69,-127,119}, 150));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{29,22,-82,-31,-91,-119,120,72,58,30}, 80));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,21,79,104,69,-20,-115,-8,-119,46,25,38,67,-125,-61,-28,-55,-96,127,24,74,28,-68,-67,-71,-34,57,-106,53,82,-128,18,-79,-42,61,78,107,82,-21,-116,-50,-120,33,30,37,67,-124,-62,-25,-56,-97,57,48,60,93,-94,25,-72,-47,46,85,114,76,-14,-105,-55,-113,41,32,44,77,-97,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53}, 82), com.pp.gossiphub.Guard.d(new byte[]{-127,-120,126,76,110,34,-30,-57,-93,-121,109,7,1,4,-23,-58,-79,-63,38,63,114,52,31,-2,-44,-86,-99}, 210)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-43,124,29,126,25,-65,-74,-74,-45,60,-109,50,87,-121,-49,-23,-22,108,13,100,-59,40,-57,-32,-49,100,4,79,1,-90,-81,-34,-5,-62,123,28,94,24,-79,-114,117,-108,53,33,-15,16,-87,-100,-83,-54,53,74,111,111,-25,-128,-3,-124,36,37,33,70,87,-2,-102,-47,-101,60,1,-8,23,-80,-115,-76,-44,31,81,118,112,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-4,98,7,126,63,88,-91,28,-69,-36,41,88,113,73,-11,-110,-8,-110,54,61,47,72,-67,-52,-20,-19,105,14,113,-58,-27,-126,-42,-126,39,16,95,120,89,-4,-100,-35,89,120,17,73,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-32,73,104,1,83,5,-94,-109,-94,-58,1,127,24,117}, 63), com.pp.gossiphub.Guard.d(new byte[]{63,-21,-39,-24,-109,105,5,54,6,-28,-45,-91,-84,-106,61,91,58,23,-4,-53,-5,-42,101,70,58,17,-12,-61,-17,-56,45,94,46,11,-27,-36,-82,-117,96,4,47,11,-30,-59,-47,-83,-104}, 107)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-97,-85,71}, 167));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,60,56,80,-101,-43,-14,-36,114,23,110,15,-88,-121,108,-117,44,17,40,64,-127,-59,-30,-4,98,7,127,63,88,-97,-36,-3,-62}, 123), com.pp.gossiphub.Guard.d(new byte[]{-46,-30,-127,-48,92,107,25,56,-62,-28,-114,-69}, 147)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-62,110,11,114,11,-84,-98,-88,-63,56,-123,-21,-61,78,64,46,56,11,-4,-37,-66}, 49), com.pp.gossiphub.Guard.d(new byte[]{-40,-46,-68,-106,101,78,41,8,-84,-124,-22,9,-82,-118,-90,-61,58,67,100,86,-32,-71,-128}, 148))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-93,-60,45,64,25,96,29,-70,-71,-70,-33,42,87,112,75,52,-47,-44,-29,-80,-22,-96,-118,96,66,57,1}, 67) : com.pp.gossiphub.Guard.d(new byte[]{-41,-33,-73,-125,103,94,36,75,104,47,90,-57,-26,-125,-24,-125,36,31,32,121,124,-3,-102,-23,-102,63,6}, 146));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{2,-24}, 103) : com.pp.gossiphub.Guard.d(new byte[]{124,83}, 30);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{91,41,8,-56,-38,-76,-102,116}, 58), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{24,-14}, 125).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{-31,-90,-103,123,77,37,9,-17,-118,-67,-121,39,99,43,3,-17,-53,-78,-120}, 178) : com.pp.gossiphub.Guard.d(new byte[]{-104,49,26,53,82,-83,-46,-9,-14,111,8,127,12,-83,-108,105,-120,33,11,37,66,-67,-62,-25,-41,-97,56,3,-4,27,-68,-93,-72,-47,40,85,114,65,-14,-106,-47,79,110,11,117,11,-83,-74,-88,-64,1,69,98,120,-30,-122,-57}, 120)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,114,29,-70,-123,-70,-33,26,87,112,71,-12,-107,-20,81,112,9,93,-51,-20,-115,-51,-119,46,37,38,67,-76,-61,-27,-26,96,57,34,61,90,-92,26,-71,-34,56,86,114,115,-13,-108,-60,-112,40,37,45,74,-93,-54,-18,-29,-89,70,99,92,-29,-124,-17,-128,-40,1,-99,60,93,-80,-39,-2,-57,118,19,107,19,-76,-99,-80,-55,62,77,107,102,-22,-113,-20,-121,32,13,-28,3,-92,-76,-96,-7,-50,125,26,127,26,-66,-65,119,-106,51,30,51,84,-81,-48,-23,-34,109,10,103,10,-82,-81,-89,-64,45,68,102,70}, 160), com.pp.gossiphub.Guard.d(new byte[]{-46,-41,-42,-86,-98,116,27,56,28,-20,-64,-77,-112,122,19,23,31,-9,-61,-89,-98,100,11,108,73,-54,-58,-88,-126,104,66,98,0,-18,-26,-54,-76,-111,126,20}, 129)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-116,-119,-111,119,80,53,1,-1,-103,56,81,-125,-43,-14,-61,114,23,98,15,-87,-86,108,-117,44,27,40,64,-115,-59,-30,-12,98,6,75,-1,30,-69,-123,-69,-36,39,88,113,113,-11,-110,-14,82,113,22,90,14,-85,-100,-85,-51,8,72,97,78}, 193), com.pp.gossiphub.Guard.d(new byte[]{-46,-48,-68,-110,54,115,56,28,-13,-59,-71,-127,105,13,0,4,-19,-58,-24,-120,104,5,9,10,-20,-56,-83,-74,-124,120}, 154))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-91,-127,113,82,62,5,-8,-16,-90,-124,104,78,21,11,-3,-59,-92,-119,97}, 214), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-3,-39,-87,-118,102,93,32,56,-18,-52,-96,-122,93,67,53,61,28,-15,-39}, 142), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{18,16,-4,-46,-10,-70,90,18,114,60,-7,-63,-89,-128,101,81,47,73,104,1,83,5,-94,-109,-94,-58,7,-65,94,123,78,-5,-99,-46,-104,49,33,53,83,-104,-46,-9,-64,-81,78,107,112,-21,-116,-9,-120,32,57,37,66,-108,-62,-25,-34,-97,57,34,-4,27,-67,-109,117,-105,49,30,-12,19,-76,-99,-80,-55,48,77,106,91,42,-55,-18,-8,102,2,73,3,-92,-114,-96,-7,-64,125,26,113,-38,-7,-98,-62,-106,51,4,51,84,-93,-48,-24,-23,-83,76,109,65,-23,-114,-8,-122,35,20,35,69,-122,0,-33,-8,-5,124,29,98,25,-66,-101,-74,-46,19}, 90), com.pp.gossiphub.Guard.d(new byte[]{-7,-71,-117,107,13,3,37,-85,-119,-100,-122,118,5,44,10,-26,-59,-91,-79,-34,127,73,57,24,-11,-35,-9,-105,103,81,50,82,-91,-99,-6,-106,45,88,36,74,-5,-51,-76,-110,106,86,38}, 177)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{87,87,57,25,-69,-11,-97,-66,55,-44,-43,-42,-77,-1,-72,-98,102,67,36,22,-18,-118,41,78,-110,-58,-29,-44,99,4,115,0,88,-103,29,-68,-35,49,89,127,122,-10,-109,-26,-109,53,58,48,73,-111,-51,-22,-44,106,15,74,-57,-26,-125,-10,-125,37,42,32,121,105,-3,-101,-48,90,121,30,113,22,-78,-77,-77,-44,7,80,105,80,-19,-118,-25,-118,46,47}, 31), com.pp.gossiphub.Guard.d(new byte[]{52,-14,-34,-68,-40,88,112,19,84,113,50,115,-48,73,66,34,13,-1,-61,-89,-113,39,68,48,6,-31,-50,-92,-64,-116,106,92,37,8,-70,-49,-79,-124,127,87,56,22}, 124))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-48,-16,-3,28,-67,-97,-71,-34,41,86,115,97,-13,-108,-29,-112,40,41,-19,12,-83,-128,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,54,93,123,124,-6,-97,-22,-105,49,50,-12,-66,123,95,57,2,-25,-41,-87,-53,-22,-113,-46,-121,32,27,36,69,-88,-63,-26,-19,-98,58,59,-5,26,-65,-118,-73,-47,30,84,117,101,-15,-105,-60,78,109,10,115,10,-82,-91,-89,-64,16,68,100,111,-31,-122,-113,-66,-37,35,91,124,81,56,-41,-16,-48,116,20,85,17,-74,-70,-82,-54,11,-117,42,79,-70,-57,-31,-28,100,5,87,1,-90,-96,-34,-6,-29,123,29,94,-40,-9,-112,-6,-108,53,12,49,86,-93,-50,-22,-21,-85,72,73,124,39,-58,-29,-42,99,5,74,0,89,-119,-35,-5,-16,122,31,104,-41,-10,-109,-56,-109,52,15,48,72,-111,-51,-22,-4,106,15,118,7,-95,-70,100,-125,36,11,32,121,78,-3,-102,-15,-102,63,8,-9,22,-78,-98,126,-110,54,27,-17,14,-85,-128,-85,-52,55,72,97,86,37,-60,-27,-3,97,7,50,62,91,-77,-37,-4,-57,120,17,124,-43,-12,-107,-57,-111,54,31,46,75,-66,-53,-19,-18,-88,71,96,79,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-15,-104,48,49,53,82,-95,18,-79,-42,9,78,107,64,-21,-116,-9,-120,33,22,-27,4,-91,-76,-95,-57,-2,126,27,110,27,-67,-66,120,-105,48,26,52,85,-84,-47,-10,-61,110,10,75,-54}, 159),
                com.pp.gossiphub.Guard.d(new byte[]{96,62,16,-6,-109,-99,-65,60,15,3,4,-30,-62,-89,-128,114,66,102,6,-21,-50,-78,-115,101,107,91,49,5,-69,-46,-80,-100,114,69,117,0,-5,-41,-15,-110,122,76,47,0,-18,-118,-96,-117,104,72,101,-122,3,54,-31,-111,-118,119,94,55,23,-29,-103,-84,-106,102,21,32,27,-13,-59,-16,-100,126,66,56,75,-66,-124,-3,-57,114,76,41,6,-15,-127,-76,-80,-34,111,89,52,10,-4,-42,-9,-126,125,81,115,2,-16,-34,-86,-126,44}, 55)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,118,-24,-128,-57,-123,34,17,34,71,-72,63,-34,-5,-17,-69,90,127,64,-9,-112,-21,-108,53,24,49,87,-124,-50,-21,-36,107,13,68,8,-95,-71}, 171), com.pp.gossiphub.Guard.d(new byte[]{98,26,59,-33,-31,-15,-42,47,125,24,60,-37,-27,-101,-68}, 54)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,82,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-22,-118,47,6,39,64,-70,-60,-27,-54,-95,64,25,75,29,-70,-109,-70,-34,21,87,112,106,-12,-107,-20,-111,54,58,46,74,-127,-53,-20,-10,-88,-113,-110,-128,104,70,37,19,-31,-14,-105}, 153), com.pp.gossiphub.Guard.d(new byte[]{-120,-123,103,92,38,5,-15,-124,-126,-122,108,73,81,126,85,-56,-34,-74,-100,127,69,55,24,-67}, 203))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,27,40,65,-72,-59,-30,-28,98,7,120,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,35,-17,14,-85,-69,-85,-51,14,72,97,72,37,-60,-27,-50,97,6,0,62,91,-92,-37,-3,-12,120,17,114,21,-78,-115,-78,-41,32,79,104,82,-20,-115,-18,73,104,1,96,5,-93,-92,-94,-57,22,127,25,92,28,-67,-110}, 107), com.pp.gossiphub.Guard.d(new byte[]{118,40,18,-8,-107,-104,-102,113,84,62,28,-21,-115,-120,-114,126,72,33,11,-11,-123,-30,-61,69,64,45,58,13}, 57))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,66,6,-93,-116,-93,-60,51,64,25,96,29,-70,-68,-70,-33,48,-105,54,83,-127,-45,-11,-4,112,9,97,13,-86,-107,-86,-49,23,71,96,91,-28,-123,-16,-127,38,8,-98,61,90,-120,26,-71,-34,17,86,115,94,-13,-108,-16,-112,40,41,45,74,-108,10,-87,-50,63,70,99,91,-29,-124,-40,-128,-40,19,93,122,110}, 137), com.pp.gossiphub.Guard.d(new byte[]{-26,-83,-99,113,17,31,1,-30,-60,-94,-114,42,106,41,19,-25,-55,-85,-124,34,7,96,10,14,-7,-35,-81,-97,106}, 181))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-8,-110,54,61,47,72,-65,-52,-20,-31,105,14,88,6,-93,-101,-93,-60,3,-128,95,120,87,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-39,112,8,73,13,-86,-103,106,-119,46,11,38,67,-84,-61,-27,-20,96,57,25,-3,28,-67,-81,-71,-34,39,86,114,117,-13,-108,-7}, 21), com.pp.gossiphub.Guard.d(new byte[]{-106,-104,124,65,52,80,-50,-51,-71,-123,125,79,105,46,-21,-55,-92,-112,106,76,38,64,47,-1,-45,-71,-105}, 213))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-65,-45,-11,-4,112,9,124,13,-85,-96,-86,-49,23,71,96,90,-28,-123,-64,65,96,57,20,61,91,-106,-38,-1,-41,119,16,107,20,-75,-102,-79,-41,8,78,107,94,43,-54,-17,-60,103,0,109,4,-92,-81,-95,-58,-40,-66,93,122,66,-6,-98,-57,-105,49,50,52,85,-119,-47,-9,-24}, 214), com.pp.gossiphub.Guard.d(new byte[]{-39,-46,-78,-99,111,83,55,31,-73,-58,-76,-102,118,94,113,19,-29,-63,-66,-119,111}, 159)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,88,31,-71,-70,-68,-35,5,89,126,113,-10,-109,-2,83,114,23,71,15,-88,-109,-84,-51,13,73,110,70,38,-59,-30,-16,-94,65,102,74,30,-69,-110,-69,-36,38,88,113,127,-11,-110,-5,-110,55,15,47,72,-110,-52,-19,-43}, 162), com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-98,-68,88,7,1,48,-51,-25,-121,-78,32,57,30,30,51,-42,-9,-116,-74,94,98,12}, 140)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{18,51,-22,-50,-82,-70,-71,124,91,58,90,121,30,111,22,-78,-77,-77,-44,14,80,105,104,-19,-118,-31,74,105,14,80,6,-93,-102,-93,-60,6,64,25,127}, 68), com.pp.gossiphub.Guard.d(new byte[]{104,13,20,-12,-44,-68,-65,118,81,52,84,-64,-41,-91,-123,127,14,10,25,-30,-50,-84}, 62))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-61,-90,-122,46,28,125,5,-66,-62,-85,-62,124,91,62,28,-22,-62,-87,-125,103,12,115,80}, 121)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-56,100,5,124,1,-90,-81,-34,-6,-15,123,28,67,24,-80,-73,-75,-45,12,82,119,78,-17,-120,-1,76,107,12,104,8,-95,-103,-91,-62,46,66,103,94,31,-72,-70,-68,-35,34,-103,-16,-95,70,93,59,29,-9,-10,-79,-120,111,4}, 39), com.pp.gossiphub.Guard.d(new byte[]{107,53,9,-18,-52,-71,-101,54,113,49,5,-5,-46,-75,-49,38,123,28,3,-27,-57,-83,-96,103,66,37,74}, 61))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{51,14,-19,-56,-92,-52,58,27,39,92,-4,-43,-32,-115,34,24,127,93,-80,-99,-12,-44,54,21,122,77,-77,-108}, 91)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-124,-64,-103,-11,-99,58,4,58,95,-96,-41,-16,-54,116,20,77,17,-74,-111,-82,-53,62,-117,42,79,-99,-57,-32,-53,100,5,125,1,-90,-106,-34,-5,-44,123,28,102,24,-79,-87,-75,-46,44,-110,-7,-92,106,66,40,11,-7,-53,-92,-63}, 195), com.pp.gossiphub.Guard.d(new byte[]{46,-20,-53,-81,-64,-68,113,80,49,14,-12,-48,-84,-114,54,29,0,22,-2,-44,-73,-99,111,64,101}, 100))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{63,2,-31,-60,-96,-56,62,31,59,64,-32,-55,-28,-115,102,71,32,10,-32,-44,-81,-125,120,80,80,55,19,-24,-45,-69,-102,115}, 87)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,116,-16,-119,-27,-115,42,20,42,79,-80,-57,-32,-38,100,4,93,1,-90,-95,-34,-5,-50,-69,90,127,109,-9,-112,-5,-108,53,13,49,86,-122,-50,-21,-60,107,12,118,8,-95,-71,-91,-62,60,-126,33,70,104,-2,-102,-47,-101,60,9,56,80,-105,-43,-14,-39}, 179), com.pp.gossiphub.Guard.d(new byte[]{-24,-82,-119,-111,62,114,58,29,-13,-38,-79,-106,122,21,23,28,-1,-36,-91,-127,103,89,53}, 162))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{11,13,-27,-50,-88,-59,73,76,38,4,-70,-65,-21,-77,-112,114,87,48,12,-14,-46,-11,-75,112,81,52,3,-4,-114,-27,-83,103,70,105,47,-26,-53,-96,-105,35,119,47,12,16,-3,-42,-71,-97,58,-37,-40,-43,-74,-5,-69,-45,94,94,55,6,-32,-124,-58,-86,122,89,114,71,-42,-11,-28,-81,74,113,96,30,26,-16,-43,-75,-38,111}, 74) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{7,102,-121,4,1,-30,-63,66,106,87,49,24,-69}, 39) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{24,117,53,25,-25,-50,-87,-53,67,109,114,71}, 18) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-32,-37,100,5,75,1,-90,-73,-34,-6,-15,123,28,70,-62,55}, 86), com.pp.gossiphub.Guard.d(new byte[]{34,-31,-62,-81,-86,-112,105,6,123}, 99)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,73,-25,-128,-6,-124,37,15,33,70,65,-2,-101,-37,-101,60,1,-8,23,-80,-121,-76,-43,7,-117,-16,15,-88,-107,-84,-51,31,73,111,106,-26,-125,-12,-125,36,30,32,120,97,61,20,-69,-35,62,-104,55,80,-76,-44,-11,-51,113,22,98,14,-85,-110,-85,-52,14,72,97,94,44,46}, 170), com.pp.gossiphub.Guard.d(new byte[]{90,88,42,18,-7,-36,-8,-69,121,86,63,73,-78,-16,-77,-101,103,91,41,75,-94,-104,-24,-93,99,83,45,0,-25,-127,-113,-79,-110,100,21,81}, 30)) +
                com.pp.gossiphub.Guard.d(new byte[]{40,-8,-41,-4,-59,84,115,98,45,-56,-49,-98,-85}, 105) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{124,91,120,57,122,-41,54,119,33,26,-2,-43,-16}, 92) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{124,-47,-47,-91,-101,114,85,111,39,-55,-106,-21}, 118) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-118,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,22,66,103,94,31,-72,-76,-68,-35,50,89,127,122,-10,-109,-53,83,114,23,98,15,-88,-70,-84,-51,12,73,110,110,-26,-125,-37,67,98,7,85,63,88,-83,-36,-4,-5,121,30,127}, 209), com.pp.gossiphub.Guard.d(new byte[]{25,27,-12,-35,-92,-124,47,111,46,15,-28,-33,-89,-100}, 85))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,118,3,-92,-74,-96,-7,-8,125,26,82,26,-65,-89,119,-106,51,12,51,84,-65,-48,-24,-29,109,10,97,10,-81,-128,-89,-63,8,68,101,74,33,-64,-103,-25,-99,59,36,58,94,-97,-41,-16,-18,116,20,85}, 134), com.pp.gossiphub.Guard.d(new byte[]{75,94,49,27,-15,-41,-14,-98,101,91,110,14,-32,-50,-85,-121,100,94,104}, 24))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{101,25,58,-64}, 55));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-128,-83,70,105,15}, 176));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-59,109,10,116,10,-81,-78,-89,-64,59,68,101,82,-31,-122,-121,-66,-37,50,91,125,123,-8,-111,-17}, 48), com.pp.gossiphub.Guard.d(new byte[]{-125,-121,107,75,51,1,-31,-57,-30,-89,101,126,74,40,14,-2,-55}, 202))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-100,110,79,122,52,-3,-39,-93}, 191), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,62,84,116,127,-15,-106,-3,-114,42,39,43,76,-106,-56,-31,-39,101,2,65,-62,-31,-122,-111,-66,-38,27,91,124,81,-8,-112,-41}, 87), com.pp.gossiphub.Guard.d(new byte[]{126,59,25,-12,-64,-13,-65,116,94,58}, 56)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,71,-21,-115,-60,-120,33,20,37,67,-120,-62,-25,-1,-97,56,2,60,93,-104,25,-72,-47,56,85,115,116,-14,-105,-8,-113,41,44,-20,11,-84,-123,-88,-63,46,69,99,110,-30,-121,-25,127,-98,59,5,59,93,-122,-40,-16,-15,117,18,72,18,-74,-73}, 174), com.pp.gossiphub.Guard.d(new byte[]{-21,-96,-124,107,93,33,9,-31,-123,-119,-122,108,84,96,16,56,-37}, 173))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{99,52,20,16,-66,-14,-110}, 34), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-54,-51,-90,-113,41,3,103,43,-32,-54,-74}, 141), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-48,121,31,90,22,-77,-124,-77,-44,46,80,105,67,-19,-118,-12,-118,47,33,-25,6,-93,-118,-93,-59,10,64,25,127,-35,-2,-69,-50,89,120,17,89,21,-78,-76,114,-111,54,56,46,74,-117,-53,-20,-57,104,1,89,5,-94,-100,98,-127,38,10,94,122,123,-5,-100,-15,-104,49,8,-6,20,-75,-76,-79,-42,39,78,107,94,-21,-116,-36,72,103,0,80,4,-91,-110,-95,-58,-63,-66,93,122,83,-6,-98,-33,-105,48,50}, 60), com.pp.gossiphub.Guard.d(new byte[]{-36,-39,-81,-97,97,66,49,69,-55,-52,-90,-124,32,-3,-66,-55,92,-36,-37,-76,-99,55,120,58,0,-77,-30,-92,-126,108,70,44,31,-18,-50}, 140))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-24,109,10,97,10,-81,-128,-89,-64,58,-124,35,68,-87,-64,-103,-31,-99,58,33,58,94,-97,23,-74,-45,44,83,116,93,48,-49,-24,-58,108,13,117,9,-82,-67,-90,-61,58,67,100,81,32,-1,-104,-50,92,123,28,78,24,-79,-120,-75,-46,20,82,119,81,47,-50,-21,-54,107,13,78,8,-95,-80,-91,-62,39,66,102,103,-33,-2,-101,-10,-101,60,7,56,81,-90,-43,-14,-33,114,22,87,15,-88,-123,-84,-50,46,-119,40,65,-111,-59,-29,-28,98,7,110,63,88,-126,-36,-3,-59,-71,88,113,70,-11,-110,-19,-110,55,24,-17,14,-85,-71,-85,-52,57,72,97,66,-27,-125,-60,66,97,6,6,62,91,-82,-37,-3,-2,-72,87,112,71,-12,-107,-20,-111,54,40,46,75,-76,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,56,-65,94,123,105,-5,-100,-26,-104,49,30,53,83,-108,18,-79,-42,26,78,106,108,43,-54,-17,-19,103,1,72,4,-91,-115,-95,-58,-63,126,27,73,27,-67,-76,-72,-47,9,85,114,76,-14,-105,-3,-113,41,42,44,77,-107,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53,-122}, 48),
                com.pp.gossiphub.Guard.d(new byte[]{-7,-95,-99,125,73,40,30,-87,-55,-85,-118,37,66,38,3,-11,-43,-51,-69,-114,60,29,122,30,-19,-34,-78,-112,52,81,55,29,-1,-40,-32,-51,78,94,51,73,-23,-121,-74,-119,101,77,98,14,-14,-65,-33,-66,-120,114,76,56,12,-14,-106,-84,-101,102,64,113,28,-26,-51,-88,-126,120,79,105,3,-30,-33,-27,-112,108,2,52,14,19,-15,-34,-73,-37,86,88,45,25,-11,-35,-12,-43,50,99,37,1,-82,-49,-71,-97,126,70,38,20,-68}, 176)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,77,1,-90,-119,-34,-5,-44,123,28,102,-40,-9,-112,-64,-108,53,13,49,86,-89,-50,-22,-19,107,12,97,-56,47,68,14,5,-16,-54,-31,-49,-33,80,92,59,26,-2,-103,-9,-41,68,90,55,24,-9,-59,-7}, 132), com.pp.gossiphub.Guard.d(new byte[]{-3,-85,-124,60,117,53,14,-72,85,86,87,52,122,60,2,-28,-50,-96,-103,44,106,63,29,-25,-121,-115,-128,125}, 191))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,127,122,-10,-109,-5,-109,52,15,48,73,-81,-51,-22,-59,106,15,119,7,-96,-115,100,-125,36,52,32,121,86,-3,-101,-42,-102,63,39,55,80,-85,-44,-11,-25,113,23,66,14,-85,-77,107,66,-55,-22,-85,-121,102,79,46,13,-17,-59,-58,-21,-55,53}, 92), com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-80,-119,125,88,46,89,-39,-45,-69,-100,122,19,122,49,-46,-61,-81,-114,103,70,37,7,-19,-34,-13,-47,45}, 160))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-94,-47,-10,-48,110,11,109,11,-84,-106,-88,-63,40,-123,36,69,-105,-63,-25,-44,-98,59,29,-5,-43,57,-40,-15,-60,117,18,109,18,-73,-73,-81,-56,53,76,108,109,-23,-114,-17,-122,34,41,35,68,-71,0,-33,-8,-37,124,29,101,25,-66,-97}, 212), com.pp.gossiphub.Guard.d(new byte[]{-102,-126,98,64,33,14,-94,-19,-87,-68,-101,115,79,62,90,-46,-35,-82}, 200))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-32,-86,-124,97,107,87,51,27,-69,-19,-72,-118,121,95,59,19,-76,-110,-2,-48,-17,-120,-31,-116,44,39,41,78,-88,-58,-29,-38,99,4,105,-64,31,-72,-106,-68,-35,37,89,126,98,-10,-110,-39,-109,52,9,-16,15,-88,-78,-84,-52,11,73,110,85,38,13,22,12,-19,-43,-23}, 132), com.pp.gossiphub.Guard.d(new byte[]{-108,-104,104,15,105,46,-28,-50,-85,-99,97,73,33,69,-45,-62,-80,-113,105,113,89,122,92,-76,-102,-104,-101,116,89,32,26,-25,-110,-109,-111,97,14,101,62,-28,-59,-67,-63}, 210))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{105,14,102,6,-94,-93,-93,-60,30,64,25,96,-35,-4,-99,-49,-103,63,58,54,83,-90,-45,-12,-50,112,8,81,13,-86,-107,-86,-49,56,-120,38,67,-126,-61,-28,-55,96,57,57,61,90,-77,-38,-1,-64,119,17,88,20,-75,-83,-79,-42,61,-114,45,74,-98,-54,-17,-40,103,1,66,4,-91,-79,97,-128,-39,50,93,123,118,-6,-97,-9,-105,48,11,52,85,-70,17,-80,-55,40,77,107,108,-22,-113,-34,-121,32,27,36,69,-80,-63,-25,-40,94,-51,-48,-70,-125,57,127,54,27,-16,-57,-13,18,-73,-120,-81,-56,51,76,109,109,-23,-114,-17,75,101,2,69,2,-89,-87,-33,-8,-30,-68,91,124,106,56,-41,-16,-44,116,21,109,17,-74,-126,-82,-53,50,75,108,110,-24,-127,-2,74,100,5,71,1,-89,-110,-34,-5,-45,123,28,103,24,-79,-105,117,-108,53,52,49,86,-120,-50,-21,-51,107,12,118,-56,-25,-128,-11,-124,37,29,33,70,71,-2,-102,-37,-101,60,38,-8,23,-80,-96,-76,-43,34,81,119,110,-18,-117,-28,81}, 137),
                com.pp.gossiphub.Guard.d(new byte[]{90,84,113,18,-18,-64,-19,-100,110,88,58,1,-12,-46,-74,-60,98,68,53,5,13,-66,-2,-80,-98,123,75,120,51,-9,-63,-75,-36,64,84,57,1,-3,-39,-83,-121,102,5,104,21,-29,-42,-95,-105,34,113,44,62,7,-67,-5,-70,-105,124,75,119,23,-32,-64,-68,-33,125,95,40,7,-29,-116,-32,-54,72,76,103,47,-63,-124,-24,-62,69,69,73,55,30,-7,-101,-109,-67,56,95,51,7,-15,-119}, 19)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,17,57,94,-88,-42,-13,-31,115,21,92,16,-87,-106,109,-116,45,6,41,79,-118,-58,-29,-53,99,4,127,0,89,-74,29,115,91,122,31,112,23,-80,-111,-76,-44,19,81,118,71,46,-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,123,-102,63,62,55,80,-110,-44,-11,-45,113,22,112}, 124), com.pp.gossiphub.Guard.d(new byte[]{32,-20,-36,-29,-96,96,78,31,113,93,-38,-55,-65,-118,112,23,18,16,-30,-38,-79,-108,48,102,10}, 102))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,99,26,-66,-75,-73,-48,59,84,117,76,-15,-106,-1,-114,42,33,43,76,-106,8,-89,-64,61,68,100,101,-31,-122,-110,126,-99,58,23,58,94,-107,-41,-16,-38,116,21,108,17,-74,-70,-82,-53,10,75,108,67,40,-57,-32,-10,-92,67,100,81,-32,-71,-127,-67,-38,35,90,126,117,-9,-112,-54,-108,52,57,49,86,-65,14,101,62,-28,-59,-67,-63}, 157), com.pp.gossiphub.Guard.d(new byte[]{-124,-101,116,70,39,82,-62,-47,-71,-117,45,110,42,9,-30,-35,-73,-58,35,4,17,7,-14,-44,-48,-84,-104,60,19,8,22,-9,-61,-1}, 215))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{70,99,113,-29,-123,-34,-128,-40,25,93,122,83,53,-39,-2,-59,118,18,83,19,-76,-100,-80,-56,9,77,106,89,42,-55,-18,-53,102,3,122,3,-92,-90,-96,-7,-44,125,26,101,26,-65,-128,119,-106,51,33,51,84,-95,-48,-23,-48,109,10,123,-54,-23,-114,-63,-122,35,51,35,69,-122,0,-33,-8,-59,124,28,93,25,-66,-102,118,-107,50,18,50,86,-105,-49,-24,-14,108,13,116,-55,-24,-127,-22,-123,35,46,34,71,-81,-1,-104,-29,-100,61,47,57,94,-111,-42,-13,-34,-77,82,119,64,-17,-120,-13,-116,45,60,41,79,-122,-58,-29,-52,-93,64,65,116,-33,-2,-101,-58,-101,60,7,56,81,-111,-43,-14,-63,114,22,87,-49,-18,-118,-21,75,106,15,87,7,-95,-88,-92,-59,45,65,102,97,30,-69,-106,-69,-35,30,-104,55,80,-109,-44,-11,-27,113,23,72,14,-85,-100,107,-118,47,45,39,64,-87,-60,-27,-38,97,7,50,62,91,-71,-37,-4,-57,120,16,73,-43,-12,-107,-7,-111,54,16,46,75,-68,-53,-19,-18,-88,71,96,74,-28,-124,-59,-127,38,59,94,122,123,59,-38,-1,-46,119,16,107,20,-75,-126,-79,-42,35,78,106,107,-21,-116,-31,82}, 166),
                com.pp.gossiphub.Guard.d(new byte[]{25,7,-23,-41,-75,-115,107,87,98,6,-31,-14,-37,-3,-113,122,76,60,88,-15,-33,-71,-111,96,18,51,21,-23,-63,-65,-119,43,102,44,30,-30,-54,-27,-90,122,82,32,19,12,-66,-110,-4,-71,117,86,43,3,-74,87,84,103,50,67,53,28,-6,-62,-66,-114,42,64,38,71,-73,-123,-80,-126,114,1,33,49,7,-23,-43,-74,-97,35}, 74)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,98,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-41,-127,38,25,94,123,86,59,-38,-1,-48,119,16,106,20,-75,-102}, 144), com.pp.gossiphub.Guard.d(new byte[]{107,41,4,-19,-48,-76,-61,81,64,54,58}, 41))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-60,115,20,110,16,-87,-106,-83,-53,6,74,111,119,-25,-127,-50,-124,37,18,-31,0,89,-117,-35,-6,-53,122,30,89,23,-80,-99}, 54), com.pp.gossiphub.Guard.d(new byte[]{112,36,19,11,-15,-49,-71,-37,73,88,46,18}, 34))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-2,-111,55,34,46,75,-93,-53,-20,-59,104,1,127,5,-94,-99,-94,-57,48,127,25,90,28,-67,-118,121,-104,49,30,53,82,-84,-46,-10,-17,111,8,99}, 20), com.pp.gossiphub.Guard.d(new byte[]{5,3,-4,-118,-67,-121,39,115,54,1}, 77))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{112,8,105,-61,44,12,6,8,-3,-55,-91,-115,36,100,45,18,-13,-10,-50,-3,-76,122,72,59,23,-27,-106,-2,-44,92,66,52,30,-81,-2,-84,-126,110,70,110,72,103,0,95,4,-91,-100,-95,-58,-43,126,27,110,27,-67,-66,120,-105,48,34,52,84,-107,-47,-10,-63,110,10,75,11,-84,-103,104,-121,32,54,36,69,-88,-63,-26,-17,94,-51,-20,-5,26,-65,-118,-73,-47,30,84,117,101,-15,-105,-60,78,109,10,81,10,-81,-102,-89,-63,2,-124,35,68,-121,-64,-103,-26,-99,58,23,58,94,-97,-41,-13,-47,-98}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-55,37,-126,-21,10,-81,-124,-89,-64,59,68,101,78,-31,-122,-115,126,-99,58,45,58,94,-103,-41,-16,-57,116,20,85,-47,55,124,55,3,-17,-117,-117,-123,100,0,102,-123,34,57,34,71,-66,-1,-104,-9,-100,60,59,57,94,-65,22,120,74,-77,82,119,81,-17,-119,-64,-116,45,26,41,78,-83,-58,-29,-59,99,4,127,0,89,-105,-35,-6,-45,-70,89,126,82,-10,-110,-45,-109,52,36,48,72,-119,13,9,5,-17,-37,-81,-98,38,10,100,32,-19,-56,-82,-84,-34,50,28,8,31,-21,-50,-78,-42,86,91,58,28,-79,-97,-17,-87,104,65,56,74,105,14,107,6,-94,-93,-93,-60,26,64,24,89,-35,-4,-99,-14,-103,62,8,54,82,-117,-45,-11,-10,-80,-18,-66,-99,96,82,106,-119,46,11,38,67,-70,3,14,14,-29,-12,-98,-117,-99,119,79,60,88,119,16,115,20,-75,-115,-79,-42,39,78,104,72,1}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-111,55,6,-32,-51,43,120,47,27,-2,-62,-26,-90,107,74,44,70,-96,127,24,123,28,-67,-123,-71,-33,8,86,114,115,51,-46,-9,-33,111,9,74,12,-83,-65,-87,-49,12,70,99,76,-29,-123,-54,64,-97,56,50,60,93,-76,-39,-2,-55,118,19,93,19,-76,-103,-80,-56,3,77,106,116,42,1,-88,-63,41,69,99,100,-30,-121,-18,-65,-40,53,-100,-22,-54,41,8,103,95,-75,84,117,84,-15,-106,-16,-114,43,30,43,77,-114,8,-89,-64,16,68,101,92,-31,-122,-121,-66,-38,17,91,124,102,-8,-111,-8,-107,50,13,50,87,-96,15,-82,-53,9,75,108,89,-24,-128,-53,-123,34,2,34,71,-66,-1,-104,-19,92,123,28,97,24,-79,-120,-75,-46,35,82,118,125,-17,-120,-32,76,107,12,92,8,-95,-106,-91,-62,49,66,102,103,31,-72,-70,124,80,-85,-119,-24,-57,38,21,-76,-43,7,81,119,112,-18,-118,-53,-117,44,1,-24,7,-96,-74,100,-125,36,13,32,120,117,-3,-102,-21,-102,62,53,55,80,-76,-44,-12,-11,113,22,127,-50,-19,-118,-34,-118,46,55,39,65,-126,-60,-27,-54,-95,-117,-118,-18,-51,60,-37,-4,-45,120,17,104,21,-78,-97,-78,-42,23,79,104,69,45,33}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{112,8,100,-61,44,12,11,32,-88,-26,-77,-111,107,3,18,13,-31,-26,-103,-3,28,-67,-96,-71,-34,41,86,115,94,-13,-108,-29,-112,40,41,-19,-60,-21,-116,-15,-120,33,10,37,67,-126,-62,-25,-4,95,-33,-12,-4,-76,84,25,-72,-47,47,85,114,65,-14,-106,-41,70,-82,77,106,126,-22,-113,-10,-121,32,29,36,68,-113,-63,-26,-64,-98,59,18,59,92,-89,-40,-15,-58,117,19,84,18,-73,-128,111,-114,43,41,43,76,-71,-56,-32,-21,101,2,98,2,-89,-98,-33,-8,-51,-68,91,124,95,-8,-112,-47,-107,50,37,50,86,-105,15,-82,-53,9,75,108,118,-24,-128,-51,69,100,5,68,1,-90,-104,-34,-5,-29,123,29,94,24,-79,-104,117,-108,53,30,49,86,-79,-50,-21,-60,107,12,119,8,-95,-118,-91,-61,4,-126,33,70,108,62,-35,-6,-61,122,31,102,23,-80,-123,-76,-44,31,81,118,66,46,-51,-22,-2,106,15,120,7,-96,-119,-92,-60,5,-128}, 144),
                com.pp.gossiphub.Guard.d(new byte[]{-2,-64,45,120,42,26,-87,-113,-117,-121,112,74,32,10,-95,-25,-48,-83,-114,117,75,122,49,-7,-59,-76,-102,102,19,121,81,-33,-33,-85,-125,44,123,43,7,-19,-53,-31,-59,112,76,98,18,-24,-16,-55,-3,-120,115,95,121,23,-31,-45,-89,-104,114,75,127,122}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{-106,-19,-62,78,80,90,48,93,-2,-50,-72,-101,116,82,118,88,-86,-109,-11,-94,105,65,45,77,-51,-57,-90,-50,40,10,120,69,-12,-54,-95,-118,32,90,80,56,14,-4,-61,-7,-41,55,117,58,29,-3,-63,-15,-33,47,125,40,30,-3,-49,-23,-85,104,79,43,68,-84,-126,-122,-123,-110,109,29,113,69,-70,-8,-88,-121,122,76,116,28,-32,-111,-100,-128,109,70,108,61,-21,-59,-67,-126,40,47}, 164) +
                com.pp.gossiphub.Guard.d(new byte[]{87,-83,-126,-26,-77,-102,108,75,57,91,-39,-42,-79,-103,49,21,54,28,-3,-62,-92,-100,46,72,58,14,-8,-48,-24,-124,115,86,48,12,-17,-60,-78,-1,-111,111,88,62,8,-71,-56,-74,-113,122,65,39,82,-71,-43,-31,-119,35,12,96,91,-71,-104,-9,-42,42,119,38,16,-9,-59,-106,-2,-37,60,89,53,22,-21,-61,-91,-43,118,92,51,3,-12,-113,-83,-126,101,69,106,13,-6,-56,-74,-106,36,87,45,65,-85,-86,-114,-19,-35,17}, 100) +
                com.pp.gossiphub.Guard.d(new byte[]{-84,-103,-10,-95,117,67,114,86,-47,-26,-18,-84,121,95,37,73,-40,-53,-89,-100,35,3,106,21,-11,-19,-48,-82,-36,124,72,60,29,-7,-106,-108,-67,51,125,31,89,-81,-38,-94,-52,104,88,40,14,-13,-122,-29,-60,112,71,51,22,26,-66,-34,-87,-120,110,86,53,18,-28,-107,-69,-127,118,84,34,28,-82,-52,-71,-97,101,68,41,19,-17,-58,-91,-113,110,88,97}, 152)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{71,66,115,34,99,33,60,21}, 165));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-86,-46,-10,-5,111,8,99}, 213), com.pp.gossiphub.Guard.d(new byte[]{120,32,3,-24}, 48)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,29,73,111,96,-26,-125,-22,-125,36,25}, 76), com.pp.gossiphub.Guard.d(new byte[]{-36,-37,-76,-99,100}, 155)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,76,-13,-107,-42,-112,41,49,45,74,-76,-54,-17,-22,103,0,125}, 182), com.pp.gossiphub.Guard.d(new byte[]{64,87,37,4,-26,-64,-86,-97}, 19)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-21,-58}, 137).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{83,33,0,-48,-62,-84,-126,108}, 50), com.pp.gossiphub.Guard.d(new byte[]{-43,-95}, 176)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-39,-92,-101,126,94,118,68,-91,-35,-26,-118,99,10}, 177) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-100,-122,96,70}, 208), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-25,-63,-87,-118,108,126,52,58,18,-8,-37,-87,-101,116}, 134), com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-86,-115,111,1,117,86,-20,-103,-69,-112,59,113,62,16,-13,-60,-93,-126,98,78,51,92,-68}, 160));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{9,-24,-58,-93,-112,103,71,13,19,-1,-37}, 121))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-59,-72,-97,122,90,114,72,-87,-47,-22,-114,103,14,2,51,31,-2,-41,-74,-107,119,93,46,67,-95}, 173);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-45,-82,-115,104,68,108,90,-69,-57,-4,-100,117,0}, 187) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-4,-94,-118,96,67,49,3,-20,-128,-2,-70,-112,117,85}, 168), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{34,1,28,-10,-40,-72,-92,125,88,53,18,-27}, 65), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{66,43,16,-15,-56,-80,-73,-97,111,94,52,8}, 37), com.pp.gossiphub.Guard.d(new byte[]{106,35,24,-7,-64,-72,-57,78,68,54,1,-19,-45}, 45), com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-43,-78,-124,114,81,52,19,-4,-43,-68,-64,106,67,56,25,-32,-40,-81,-121,119,70,44,16}, 60),
                    com.pp.gossiphub.Guard.d(new byte[]{-124,-109,103,66,54,82,-46,-33,-90,-128,45,110,36,5,-6,-36,-25,4,-123,-122,99,39,-17,-59,-51,-71,-124,60,-39,-38,-37,-72,-12,-71,-100,122,64,114,-109,16,13,-18,-86,105,70,57,73,106,39,100,-59,72,70,52,4,-20,-65,92,93,94,59,123,16,88,-42,-61,-95,-101,51,98,61,17,-10}, 215), com.pp.gossiphub.Guard.d(new byte[]{60,-62,-29,-97}, 110), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-81,-122,-3,-72,126,89,121,74,-89,-124,-29}, 159)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{46,20,-7,-46,-67,-125,126,92,32}, 92), com.pp.gossiphub.Guard.d(new byte[]{-103,-123,106,67,34,18,-91,-20,-86,-106}, 203), com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-86,-56,119,75,32,9,-28,-44,-111,-74,-108,104}, 137),
                    com.pp.gossiphub.Guard.d(new byte[]{82,95,38,0,-2,-116,41,106,-85,8,21,9,-26,-49,-90,-106,114,0,-35,-34,-33,-68,-24,-82,-104,127,82,118,55,-19,-61,-77,-126,99,15,-84,-19,46,-117,-117,-100,124,72,107,35,-19,-47,-89}, 17), com.pp.gossiphub.Guard.d(new byte[]{-21,-105,-72,66}, 185), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{41,15,119,50,-16,-41,-13,-64,33,2,121}, 25)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{118,92,50,29,-30,-45,-67,-101,100,95,46,24}, 21), com.pp.gossiphub.Guard.d(new byte[]{54,-4,-46,-67,-126,48,108,60,24,-27,-40,-81,-101}, 117), com.pp.gossiphub.Guard.d(new byte[]{116,89,56,90,-63,-45,-88,-73,110,67,36,2,-20,-124,-118,-128,102,73,54,39,-15,-41,-88,-109,-102,108}, 23),
                    com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-9,-75,122,93,61,1,-79,82,79,76,45,106,62,15,-27,-120,-117,-119,102,79,99,-128,1,2,-97,-100,-110,115,72,46,89,122,55,116,-43,88,86,36,20,-4,-113,-116,-108,124,74,57,26}, 91), com.pp.gossiphub.Guard.d(new byte[]{110,20,53,-51}, 60), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{-68,-100,-22,-83,109,68,102,87,-76,-111,-12}, 140)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{27,-27,-49,-91,-128,124,95,56,30,-22,-36}, 120), com.pp.gossiphub.Guard.d(new byte[]{89,75,33,7,-30,-38,-12,-66,123,95,53,29,-82,-7,-75,-120,101,70,38}, 26), com.pp.gossiphub.Guard.d(new byte[]{52,25,-8,-102,-66,-117,98,68,42,28,-12,-40,-86,-115,39,75,53,31,-11,-48,-84,-113,104,78,90,44}, 87),
                    com.pp.gossiphub.Guard.d(new byte[]{-12,-95,-121,125,17,19,0,-25,-61,-65,-53,-24,-87,-22,71,-63,-64,-87,-112,34,-61,-64,-3,94,-50,-55,-87,-99,124,24,-75,-10,55,-108,-97,-105,103,85,35,78,-49,-43,-69,-117,122,91}, 181), com.pp.gossiphub.Guard.d(new byte[]{36,-38,-5,-121}, 118), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-128,-8,-50,73,73,40,74,-69,-104,-11,-48}, 176)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{20,-22,-52,-85,-127,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{-61,-37,-65,-48,69,79,32}, 147), com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-60,-70,-100,63,90,46,3}, 56),
                    com.pp.gossiphub.Guard.d(new byte[]{6,19,-15,-53,-29,-95,110,73,81,45,93,126,59,120,-39,90,88,57,6,-32,-42,-96,-126,48,-51,-50,-49,-84,-8,-66,-120,111,66,102,39,-3,-45,-93,-110,115,63,-36,-35,-34,-69,-5,-84,-116,120,27,1,21,-29}, 71), com.pp.gossiphub.Guard.d(new byte[]{-2,-124,-91,93}, 172), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{126,84,-84,-17,-81,-118,40,21,118,87,-78}, 78)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-12,-35,-81,-118,99,69,46,6,-1,-55}, 144), com.pp.gossiphub.Guard.d(new byte[]{109,58,6,-31,-54,-86,-61,70,78,55,49}, 41), com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-14,-43,-66,-105,63,84,61,15,-22,-61,-91,-114,102,95,41}, 25),
                    com.pp.gossiphub.Guard.d(new byte[]{-15,-66,-103,97,93,109,-114,11,8,-23,-81,98,75,54,68,97,34,99,-64,-84,106,92,49,18,-12,-40,-8,21,-106,-105,116,32,-26,-48,-73,-118,46,111,53,27,-21,-38,-69,-57,-28,-91,-26,67,-61,-44,-76,-80,-45,73,93,43}, 178), com.pp.gossiphub.Guard.d(new byte[]{-35,-31,-126,-72}, 143), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-86,-128,-8,-77,115,86,116,65,-94,-125,-26}, 154)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-23,-36,-86,-98,114,86,52,19}, 158), com.pp.gossiphub.Guard.d(new byte[]{-12,-93,-105,101,119,81,49,24,-95,-10,-72,-117,99,22,6,0,-14,-36,-75}, 163), com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-12,-38,-73,-36,112,73,34,64,-6,-64,-72}, 25),
                    com.pp.gossiphub.Guard.d(new byte[]{-36,-47,-76,-110,104,26,-69,-8,53,-106,-110,-111,126,65,113,-110,15,12,-19,-87,101,79,59,15,-2,-122,39,100,-95,2,22,1,9,-5,-99,-98,-126,106,88,43,4,-74,87,84,81,50,112,37,27,-31,-128,-104,-118,122}, 159), com.pp.gossiphub.Guard.d(new byte[]{8,54,-41,-29}, 90), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{35,11,113,52,-22,-51,-19,-34,59,24,127}, 19)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-78,-126,110,84,52,13,-30,-57}, 209), com.pp.gossiphub.Guard.d(new byte[]{31,9,-5,-61,-95,-41,87,92,57}, 92), com.pp.gossiphub.Guard.d(new byte[]{20,-7,-40,-6,-108,115,92,53,65,-19,-33,-83,-111,115,7,41,14,-21}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{123,56,31,-5,-57,-13,16,-111,-110,111,47,-32,-63,-92,-54,75,71,40,21,-15,-124,33,98,-93,0,120,59,16,-17,-101,56,121,-70,23,5,1,-11,-44,-73,-47,82,86,62,12,-1,-40,-22,11,-120,-123,102,36,-15,-41,-83,-52,84,126,78}, 56), com.pp.gossiphub.Guard.d(new byte[]{51,-49,-48,-22}, 97), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-16,-26,-34,89,89,56,90,-85,-120,-27,-64}, 192)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,97,78,56,14,-19,-64,-89,-120,97,80,108,6,-17,-20,-51,-76,-116,115,91,43,26,-8,-60}, 144);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-94,-128,109,70,41,31,-30,-64,-68}, 208).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{20,-7,-40,-6,-127,125,82,59,10,-6,-125,-92,-126,126}, 119);
        if (com.pp.gossiphub.Guard.d(new byte[]{87,59,19,-2,-61,-84,-100,120,69,56,15,-5}, 52).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-22,-74,-113,82,85,62,27,-1,-41,-31,-83,101,77,36,25,-54,-38,-78,-113,118,65,49}, 60);
        if (com.pp.gossiphub.Guard.d(new byte[]{120,72,32,8,-29,-39,-72,-99,125,87,35}, 27).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-55,-90,-123,41,75,60,23,-9,-57,-77,-103,-117,127,90,114,24,-24,-64,-88,-125,121,88,61,29,-9,-61}, 170);
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-35,-67,-104,112,93}, 149).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,51,11,-17,-114,-43,-65,-112}, 199);
        if (com.pp.gossiphub.Guard.d(new byte[]{65,54,2,-27,-50,-82,-69,-111,106,82}, 37).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,95,54,27,-16,-102,-73,-128,112,87,32,0,-23,-61,-68,-124}, 188);
        if (com.pp.gossiphub.Guard.d(new byte[]{-92,-109,103,85,39,1,-31,-56}, 211).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-89,-116,111,15,33,49,26,-77,-35,-94,-105,55,79,59,5}, 196);
        if (com.pp.gossiphub.Guard.d(new byte[]{63,9,-5,-61,-95,-106,127,88}, 92).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{42,7,-22,-120,-94,-123,110,71,111,3,13,-1,-57,-91,-43,123,80,53}, 73);
        if (com.pp.gossiphub.Guard.d(new byte[]{-4,-43,-86,-117,126,70,61,21,-31,-48,-66,-126}, 155).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-58,-81,-101,111,66,33,4,-23,-58,-79,-49,103,112,77,46,21,-21,-46,-72,-118,117,89,39}, 47);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{120,81,46,15,-14,-54,-79,-103,101,84,58,6}, 31).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-89,-101,112,89,52,4,-25,-57,-71}, 213).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{-24,-62,-88,-121,116,69,55,17,-22,-47,-92,-110}, 139).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{80,32,8,-32,-37,-95,-128,101,69,47,27}, 51).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{48,54,16,-9,-35,-74}, 64).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{-42,-93,-111,104,65,35,8,-28,-35,-89}, 178).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{100,83,39,21,-25,-63,-95,-120}, 19).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{90,42,22,-20,-52,-75,-102,127}, 57).equals(k)) return 7;
        return 10;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{127,81}, 22))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-1,-47}, 150), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-46,-72,-108,118,95,55,21}, 183), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{26,-10}, 115), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-40,-94,-98,101,77}, 172), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{16,30,-3,-42,-67,-100,127,102,54,22,-5,-48}, 96), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-80,-109,100,79,42,9}, 178), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,111,88,34,30,-27,-51}, 207), com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-107,48,109,33,2,-1,-33,-22,11,-120,-123,102,36,-15,-41,-83,-63,80,115,95,36}, 179)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-6,-39,-70,-99,100,69,10,25,-4,-42,-76}, 155), com.pp.gossiphub.Guard.d(new byte[]{-51,-15,-110,-88}, 159)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{52,22,-27,-63,-117,-122,98,85,49,27,-21,-55}, 88), com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-11,-80,118,81,113,66,-65,-100,-5}, 151)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{-62,-89,-125,83,93,47,27,-5,-50,-87,-117,91,64,45,5,-27}, 175), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-65,-106,125,93,53}, 152));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{14,-66,-9,-78,-107,97}, 106), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-54,-6,-77,105,78,61}, 174), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-56,-8,-38,86,93,52,2}, 172), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-63,-9,-45,93,67,36,43}, 165), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-62,-92,-118,110,117,60,27,-29}, 174), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-16,-46,-68,-100,71,85,50,1}, 156), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{119,95,-94,-55}, 82), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-18,-54,-96,-123,101,106,57,24,-10,-45,-96,-105,119,12,45,15,28,-1,-47}, 143);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-115,-108,125,78,39,1}, 117), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{82,49,18,-49,-56,-81,-128,105,116,38,0,-21,-62,-88,-106,97,80,29,11,-13,-16,-48}, 51), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{121,84,34,28,-30,-42}, 24), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-76,-120,127,71,63,9,-8,-11,-88,-100}, 209), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-39,106,15,93,7,-96,-124}, 45), com.pp.gossiphub.Guard.d(new byte[]{-24,-84,-127,106,69,91}, 164));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,75,-8,-111,-24,-107,50,52,50,87,-69,-49,-24,-14,108,13,116,9,-82,-96,-90,-61,42}, 187), com.pp.gossiphub.Guard.d(new byte[]{42,-20,-62,-90,-106,104,77,90}, 102));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{88,69,107,55}, 186) + d + com.pp.gossiphub.Guard.d(new byte[]{56,-41,-16,-45,116,21,109,17,-74,-121,110,-115,42,7,42,79,-74,-57,-32,-16,100,5,125}, 24), com.pp.gossiphub.Guard.d(new byte[]{-119,22,58,-24}, 107) + d + com.pp.gossiphub.Guard.d(new byte[]{55,82}, 83) + h + com.pp.gossiphub.Guard.d(new byte[]{-25,-114,-95,-119,109,94}, 143));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{39,120,-112,2}, 197) + h + com.pp.gossiphub.Guard.d(new byte[]{-97,62,91,-124,-37,-4,-47,120,16,91,21,-78,-84,-78,-41,46,-113,46,75,-96,-53,-20,-41,104,1,83,5,-94,-100}, 191), com.pp.gossiphub.Guard.d(new byte[]{-90,-1,17,-127}, 68) + h + com.pp.gossiphub.Guard.d(new byte[]{85,124,23,-1,-33,-84}, 61));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,109,-9,-111,-46,-108,53,26,49,86,-79,1,-83,-54,14,74,110,101,-25,-128,-22,-124,37,28,33,70,106,-2,-102,-47,-101,60,38,56,81,-87,-43,-14,-34,-78,81,118,71,-18,-118,-53,-117,44,46}, 186), com.pp.gossiphub.Guard.d(new byte[]{-59,-59,-67,-56,70,69,49,13,-11,-57}, 139));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-51,126,27,98,27,-68,-66,-72,-47,61,85,114,108,-14,-105,-18,-113,40,42,44,77,-92,9,96,-121,32,11,36,68,-123,-63,-25,-64,-98,59,2,59,92,-65,24,-73,-48,35,84,116,117,-15,-106,-8,78,109,10,99,10,-82,-81,-89,-64,2,-115}, 65), com.pp.gossiphub.Guard.d(new byte[]{-48,-46,-68,-100,108,94,59,16,-76,-101,-100,-108,102,74,60,77,-55,-45,-70,-128,122,66,53,76}, 156));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{76,35,70,-56,-23,-114,-62,120,89,70,39,81,-68,-45,-78,-61,117,90,118,20}, 40), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{64,87}, 96) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{77,108,13,108,9,-82,-104,-90,-61,44,-125}, 109) + h + com.pp.gossiphub.Guard.d(new byte[]{78,109,10,83,10,-81,-128,-89,-63,8,68,101,125,-31,-122,-127,126,-99,58,23,58,95,-90,-41,-16,-32,116,21,109}, 110), d + com.pp.gossiphub.Guard.d(new byte[]{43,78}, 79) + h + com.pp.gossiphub.Guard.d(new byte[]{-12,-101,-74,-100,126,67}, 156))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{101,-124,37,58,33,70,87,-2,-102,-47,-101,60,38,56,81,-88,21,-76,-43,62,81,118,81,-18,-117,-39,-117,44,22}, 69), h + com.pp.gossiphub.Guard.d(new byte[]{-64,-25,-118,96,66,55}, 168))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{112,83,44,49,-24,-63,-86,-125,101}, 17))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-2,-35,-66,-93,110,83,61}, 159))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{37,0,-31,-2,-82,-66,-109,120}, 68))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,116,88,4,14,-10,-45,-78,-104}, 161))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{39,6,-25,-4,-80,-124,102,109,91,46,20,-60,-50,-74,-109,114,88}, 70))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{87,54,23,-52,-58,-66,-101,106,64,18,9,-13,-38}, 54))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,105,118,47,6,-21,-64,-101,-113,107,66,37,49,13,-8,-49,-124,-112,106,87,57}, 204))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-3,-41,-74,-106,111,104,36,16,-25,-42,-90}, 32))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,102,81,50,30}, 153))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{49,21,-8,-33,-73,-117,114,105,62,17,-22}, 93))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{111,93,37,31,-13,-35,-74,-106,78,81,59}, 25))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{11,33,-41,-3,-124,-78,-83}, 69).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{50,-62,-9,-115,-76,-96,88,124,21,55}, 100).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{40,-33,-6,-121,-79,87,124,24}, 123).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-24,-113,41,42,44,77,-68,-55,-18,-49,-90,69,98,81,-30,-121,-43,-65,-40,60,-109,59,92,-106,-40,-15,-29,117,19,94,18,-73,-120,-81,-56,39,76,109,84,-23,-113,-40,-122,35,26,35,68,-79,-64,-104,-45,-99,58,26}, 18), com.pp.gossiphub.Guard.d(new byte[]{58,-19,-44,-75,-116,107,77,98,13,-17,-4,-43,-72,-104,59,85,43,88,-14,-50,-91,-99,97,87,53}, 105)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-64,-86,-124,100,64,89,60,17,-2,-55}, 101), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,116,5,-94,-99,-94,-57,7,127,24,101,28,-68,-67,-71,-34,63,86,114,121,-13,-108,-23,80,111,8,75,12,-83,-128,-87,-50,38,70,98,99,-29,-124,-34,64,-97,56,4,60,92,-123,-39,-1,-16,118,19,79,19,-75,-74,106,79,110,11,67,11,-84,-82,104,-121,32,50,36,68,-123,-63,-26,-15,94,125,26,84,26,-65,-82,-73,-48,61,-108,51,84,-93,-48,-23,-5,109,10,106}, 136), com.pp.gossiphub.Guard.d(new byte[]{110,40,3,26,-16,-50,-71,-37,111,73,60,22,-30,-48,-80,-55,50,69,56,6,-3,-115,-85,-118,103,76,104,14,-11,-123,-88,-116,97,74,37,59}, 34))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,61,58,95,-78,-41,-16,-44,116,20,85,17,-74,-80,110,-115,42,56,-22,9,-82,-78,-90,-62,9,67,100,78,-32,-71,-128,-67,-38,4,90,127,70,-9,-112,-25,-108,53,37,-15,16,-87,-76,-83,-53,12,74,111,125,39,-58,-29,-35,99,4,91,0,88,-109,-35,-6,-32,122,30,95,-39,56,27}, 125), com.pp.gossiphub.Guard.d(new byte[]{52,-2,-48,-73,-104,123,95,55,79,-5,-35,-88,-118,126,76,59,71,-96,-123,-89,-126,118,64,44,48,25,-77,-110,-11}, 119)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-87,-123,119,71,50,20,32,-24,-40,-82,-120,115,86,54,40,-11,-38,-80,-106}, 197), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-42,-94,-112,103,71,13,7,-11,-35,-67,-124,99,69,21,7,-23,-54,-93}, 152), com.pp.gossiphub.Guard.d(new byte[]{-122,-8,-59}, 183));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-49,-88,-114,-96,108,88,45,14,-13,-53,-67,-109,73,67,49,1,-31,-40,-65,-127,81,78,35,15,-17}, 162), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{66,44,24,-18,-39,-67,-73,101,83,44,8,-25,-3,-88,-124}, 46), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{80,60,5,-1,-36,-96,-113,105,115,62,24,-27}, 52), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-42,-68,-103,100,83,10,26,-4,-58,-76,-125}, 124), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{84,47,36,-4,-42,-86,-108,115,106,33,3,-10,-48,-92,-118}, 61), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-84,-127,-106,112,73,57,21,-5,-41,-69,-110,73,88,59,23,-9}, 193), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{53,22,-1,-37,-96,-106,124,80,62,12,-21,-14,-95,-114,121,90,41,0,-29}, 88), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{57,19,-5,-36,-70,-84,102,84,60,10,-23,-33,-83,-122}, 88), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{69,39,15,-24,-50,-32,-86,-104,112,94,61,11,-7,-38}, 36), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,45,84,117,76,-15,-106,-1,-114,42,33,43,76,-92,-56,-31,-40,101,2,115,-62,-31,-122,-107,-66,-37,34,91,124,106,-8,-112,-55,-107,50,13,-14,17,-74,-128,-82,-53,50,75,109,118,-24,-127,-18,-123,34,28}, 87), com.pp.gossiphub.Guard.d(new byte[]{-26,-68,-112,114,67,43,77,-8,-60,-22,-101,109,70,37,13,-92,-48,-89,-109,118,122,76}, 179))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{45,8,-27,-62,-75}, 74));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{27,-10,-43,-67,-111,119,109,54,17,-30,-53,-66}, 120), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-16,-64,-65,-79,120,92,47,11,-3,-51}, 145));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{88,113,97,-11,-109,-44,-110,55,30,-17,14,-85,-65,107,-118,47,26,39,64,-69,-60,-27,-27,97,6,7,62,90,-101,-37,-4,-47,120,16,91,21,-78,-117,114,-111,54,41,46,75,-90,-53,-20,-56,104,0,65,5,-94,-68,98,-127,38,39,94,123,82,-5,-99,-44,-104,49,28,53,82,-69,-46,-10,-3,111,8,101,-51}, 184), com.pp.gossiphub.Guard.d(new byte[]{39,-30,-42,-96,-116,-112,121,29,122,91,-10,-48,-69,-110,120,70,49,83,-31,-56,-66,-116,107,73,109}, 100))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-22,-111,54,16,46,75,-107,-53,-19,-28,104,1,83,-59,-28,-123,-18,-127,39,18,94,123,83,-5,-100,-23,-104,48,59,53,82,-74,18,-79,-42,54,78,106,115,-21,-115,-50,-120,33,61,37,67,-124}, 20), com.pp.gossiphub.Guard.d(new byte[]{-16,-69,-113,99,63,88,60,21,-9,-33,-67}, 163))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-84,-123,122,91,46,22,-19,-59,-79,-128,110,82}, 203).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{69,57,22,-1,-42,-90,-103,121,91}, 55).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{38,12,-30,-51,-78,-125,-115,107,84,47,30,-24}, 69).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-93,-119,127,90,34,1,-30,-60,-84,-102}, 178).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{35,27,-1,-38,-82,-125}, 83).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{75,60,12,-21,-60,-92,-115,103,80,40}, 47).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-39,-84,-102,110,66,38,4,-29}, 174).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-34,-82,-102,96,64,57,30,-5}, 189).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-40,105,14,121,6,-93,-93,-93,-60,45,64,24,83,29,-70,-117,-70,-34,31,87,112,69,-12,-107,-19,81,114,47,108,-51,-20,-115,-32,-119,47,42,38,67,-74,-61,-27,-26,-96,127,24,109,28,-68,-67,-71,-34,54,86,115,75}, 44), com.pp.gossiphub.Guard.d(new byte[]{38,-64,-22,-107,-89,87,125,99,-128,1,2,-97,-116,-72,93,127,3,89,-52,-8,-10,-91,88,114,11}, 106))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{87,119,25,91,-57,-5,-100,-90}, 25).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-100,-66,94,2,28,34,-61,-1}, 210) : com.pp.gossiphub.Guard.d(new byte[]{63,-61,-28,-98}, 109));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-40,113,23,66,14,-85,-98,-85,-51,4,72,97,73,-27,-126,-3,-126,39,8,-123,-2}, 52), com.pp.gossiphub.Guard.d(new byte[]{-40,-49,-77,-106,58}, 158)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{14,98,76,107,13,122}, 46) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,21,82,119,90,-17,-120,-20,-116,44,45,41,78,-104,28,101}, 85), com.pp.gossiphub.Guard.d(new byte[]{49,-13,-58,-96,-108,-102,122,7,124}, 100)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,87,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-45,-123,35,46,34,71,-97,-1,-104,-30,-100,61,23,-7,-40,-11,-74,-9,84,-77}, 148), com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-99,97,81,35,69,-92,65,66,67,32,63}, 171)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-33,108,13,95,9,-82,-122,102,69,102,35,96,-63,32,-1,-104,-19,-100,61,5,57,94,-74,-42,-13,-53,115,20,127,-48,-17,-120,-25,-116,44,39,41,78,-73,-58,-30,-5,99,5,74,0,89,-126,-35,-6,-45}, 47), com.pp.gossiphub.Guard.d(new byte[]{125,63,12,-27,-56,-88,-53,42,-53,-56,-59,-90,-123,-106,-122,102,68,37,50,94,-49,-39,-86,-113,112,74,50,18}, 49)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,113,2,-89,-98,-33,-8,-6,124,29,98,25,-65,-80,-74,-45,60,83,117,124,-16,-119,-10,87,-84}, 133), com.pp.gossiphub.Guard.d(new byte[]{96,34,9,-20,-58,-76,-125,63,4}, 44)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{67,-94,67,64,125,-34,61}, 99) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-125,-60,-27,-54,97,6,13,62,91,-119,-37,-4,-40,-72,-105,52,117,-74,19,114}, 199), com.pp.gossiphub.Guard.d(new byte[]{116,45,23,-3,-45,-10,-43,-10,-77,-16,81,-80}, 59)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,111,28,-67,-81,-71,-34,54,-106,-11,22,-109,-112,113,80,111,8,103,12,-84,-89,-87,-50,53,70,98,105,-29,-124,-18,-128,-39,32,93,122,83,58,-39,-2,-47,118,18,83,19,-76,-89,-80,-56,15,77,106,67}, 159), com.pp.gossiphub.Guard.d(new byte[]{-57,-59,-86,-125,98,66,101,68,97,34,99,-64,-33,72,84,57,12,-70,-23,-76,-106,120,70}, 139)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,94,23,-80,-97,-76,-43,51,81,119,104,-18,-117,-45,75,104,41,114}, 154), com.pp.gossiphub.Guard.d(new byte[]{77,71,50,20,-32,-42,-14,19,-112,-107}, 24)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-71,-46,-10,-3,111,8,127,12,-84,-83,105,-118,7,28}, 213), com.pp.gossiphub.Guard.d(new byte[]{48,-6,-49,-73,-101,127,22,-73,-12,41}, 124)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,57,43,76,-74,-56,-31,-50,101,3,66,2,-89,-120,31,-68,-3,38}, 110), com.pp.gossiphub.Guard.d(new byte[]{90,66,47,85,-38,-36,-91,-47,-14,-81,-12}, 24)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,102,9,-82,-104,-90,-61,60,67,101,108,-32,-71,-102,-67,-38,37,90,127,72,-9,-112,-22,-108,53,22,-15,18,-113,-108}, 140), com.pp.gossiphub.Guard.d(new byte[]{43,-21,-39,-83,-126,102,90,104,-123,6,31}, 111)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{17,-3,-56,-82,-90,127,86,59,16,-53,-38,-74}, 125), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{10,-28,-41,-73,-67,102,65,82,59,34,-11,-33}, 102), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-120,-93,-76,62,110,8,58,-56,-19}, 131))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{56,-46,-31,-123,-48,90,125,8,40}, 116));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-87,-105,97,3,106}, 136) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{80,69,123,54,-16,-38,-91,-105,103,77,115,90}, 29) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,119,-16,-119,-28,-115,42,3,42,79,-74,-57,-32,-43,-92,67,100,103,-32,-71,-106,-67,-38,41,90,127,109,55,-42,-13,-31,115,20,97,16,-87,-112,109,-116,45,61,41,79,-128,-58,-29,-54,99,4,121,0,89,-80,-35,-5,-7,122,31,97,-41,62}, 179) + libCount + com.pp.gossiphub.Guard.d(new byte[]{22,126,-97,28,47,-6,25,-66,-99,-74,-46,25,83,116,67,-16,-120,-55,77,108,13,102,9,-82,-103,102,-123,34,27,34,70,-121,-1,-104,-62,-100,61,5,57,94,-107,-42,-13,-52,-77,82,119,102,-17,-119,-52,-116,45,24,41,79,-122,-58,-29,-52}, 63),
                         com.pp.gossiphub.Guard.d(new byte[]{-127,-67,94,126,19,36,-53,-23,-20,-84,75,100,13,52,-90,-115}, 212) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-96,-120,37,102,-89,4,23,35,-47,-128,-13,-97,-88,82,120,18,89,-41,-27,-10,-74,85,97,22}, 137))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,96,23,-80,-103,116,-109,52,38,48,72,-119,-51,-22,-59,106,15,112,-57,-26,-125,-41,67,98,7,106,63,89,-112,-36,-3,-56,121,31,90,22,-77,-101,-77,-44,47,80,105,70,-19,-118,-13,-118,47,6,39,65,-121,-60,-27,-37,-95,-120}, 154) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{2,46,-51,-128,-20,-118,-78,78,126,28,43,-41,-7,-126,-43,83,114,31,52,-61,-113,-26}, 67) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{106,66,99,32,29,-2,-83,80,122,20,42,-72,-111,-10,-77,81,114,6,36,-62,-22,-99}, 67)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-57,-90,-121,92,69,32,13,26,-63,-47,-75,-104,127,87,43,18,-27,-22,-66,-128,125,95}, 166), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,99,16,-87,-112,-83,-54,12,74,111,68,-25,-127,-56,-124,37,18,33,71,120,-2,-101,-20,-101,60,6,56,81,-78,-43,-13,-12,-78,81,118,96,-18,-117,-53,75,106,15,95,7,-95,-94,-92,-59,44,-127,32,121,86,-3,-101,-36,-102,63,63}, 147), com.pp.gossiphub.Guard.d(new byte[]{100,38,72,-54,-57,-79,-121,107,2,40,14,95,-45,-60,-4,-73,115,91,42,22,-28,-52}, 42))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,69,15,-87,-90,-84,-51,34,73,111,108,38,-59,-30,-27,98,7,104,63,88,-81,-36,-3,-17,-71,88,113,99,-11,-110,-29,-110,55,14,-17,14,-85,-69,-85,-51,14,72,97,72,37,-60,-27,-56,97,6,1,62,91,-113,-37,-3,-26,120,17,104,-43,-12,-107,-3,-111,54,17,46,74,-109,-53,-20,-63,104,1,121}, 146), com.pp.gossiphub.Guard.d(new byte[]{7,7,-89,-13,-85,-120,108,65,42,5,27,-66,-6,-67,-106,127,74,120,46,-13,-63}, 73)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,100,-22,-113,-49,71,102,3,108,3,-92,-97,-96,-7,-48,125,27,92,-38,-7,-98,-62,-106,50,63,51,84,-71,-48,-24,-27,-83,76,109,125,-23,-113,-64,-122,35,10,-29,2,-89,-118,-33,-8,-61,124,29,73,25,-65,-88,-74,-45,42,-109,50,87,-65,-49,-24,-45,108,12,85,9,-82,-113,-90,-61,59}, 173), com.pp.gossiphub.Guard.d(new byte[]{101,37,73,-49,-58,-85,-128,119,3,4,14,-11,-15,-38}, 43)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-48,-84,-112,100,0,-33,-8,-40,124,28,93,25,-66,-94,-74,-46,19,-109,50,87,-121,-49,-23,-22,108,13,100,-55,-24,-127,-32,-123,35,36,34,71,-106,-1,-103,-36,-100,61,18,-7,24,-79,-77,-75,-46,54,82,119,92,-17,-120,-13,76,107,12,112,8,-96,-95,-91,-62,34,66,103,94,31,-72,-115,-68,-36,29,89,126,71,54,-43,-14,-63,114,23,110,15,-88,-86,-84,-51,50,73,111,96,-26,-125,-20,-125,37,44,32,121,70,61,-36,-3,-42,121,30,105,22,-77,-85,-77,-44,57,-112,47,72,-88,-52,-20,-19,105,14,82,6,-94,-93,99,-126,39,53,95,121,118,-4,-99,-5,89,120,17,102,21,-78,-116,-78,-41,49,79,104,82,-20,-115,-28,73,104,1,83,5,-94,-109,-94,-58,1,127,24,117,28,-66,-98}, 133), com.pp.gossiphub.Guard.d(new byte[]{-32,-77,-113,-120,109,88,124,40,-18,-42,-86,-110,54,90,38,83,-26,-48,-96,-49,122,69,41,75,-63,-52,-79,-57,100,80,48,23,-19,-49,-32,-74,-112,61,84,62,27,-3,-35,-91,-42,97,91,115,0,-12,-44,-86,-117,96,12,42,74,-27,-63,-92,-125,107,87,38,76}, 162))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,101,31,-72,-107,-68,-36,23,89,126,88,54,-43,-14,-37,114,23,110,15,-88,-125,108,-117,44,15,40,65,-71,-59,-29,-4,98,6,71,-1,30,-69,-124,-69,-36,39,88,113,70,-11,-109,-34,-110,55,42,-17,14,-85,-71,-85,-52,57,72,96,97,37,-60,-27,-60,97,7,56,62,91,-118,-37,-3,-8,120,17,126,-43,-12,-107,-41,-111,54,10,46,75,-96,-53,-20,-41,-88,71,96,93,-28,-123,-4,-127,38,47,94,122,113,-5,-100,-61,88,119,16,64,20,-76,-65,-79,-42,61,78,107,83,-21,-115,-42,-120,33,24,37,66,-77,2,-95,-58,-22,126,27,108,27,-67,-72,-72,-47,62,85,113,87}, 162), com.pp.gossiphub.Guard.d(new byte[]{70,67,41,79,-17,-61,-93,-97,98,76,58,71,-11,-64,-91,-111,97,73,96,52,27,-28,-53,-76,-120,125,24,56,4,-75,-41,-65,-105,112,66,111,23,-30,-39,-71,-54,122,77,38,20,-26,-52,-29,-124,104,76,75,59,15,-78}, 18)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,115,10,-81,-106,-89,-64,53,68,100,111,-31,-122,-91,126,-99,58,46,58,94,-107,-41,-16,-57,116,21,109,17,-73,-80,-82,-53,50,75,108,89,40,-57,-32,-16,100,5,114,1,-89,-98,-34,-5,-44}, 141), com.pp.gossiphub.Guard.d(new byte[]{115,35,11,-20,-34,-21,-71,108,73,53,5,-19}, 48)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{125,57,3,-7,-49,-23,8,-95,-128,-91,-61,4,66,103,118,31,-71,-68,-68,-35,50}, 46), com.pp.gossiphub.Guard.d(new byte[]{6,17,-19,-42,-77,-70,-34,78,72,52,8,-4}, 68)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{64,-66,-97}, 113);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,2,76,109,109,41,-56,-31,-15,101,3,68,2,-89,-114,-33,-7,-6,124,29,106,-39,-8,-111,-28,-107,50,13,50,87,-105,-49,-24,-43,108,12,77,9,-82,-113,-90,-62,9,67,100,89,32,-1,-104,-37,-100,61,18,57,94,-91,-42,-13,-31,-77,82,119,101,-17,-120,-3,-116,45,20,-23,8,-95,-114,-91,-61,4,66,103,103}, 79), com.pp.gossiphub.Guard.d(new byte[]{101,32,13,26,-66,-15,-77,-104,113,92,60,87,116,53,118,-45,81,89,63,0,-3,-56,-20,-118,42,121,36,6,-24}, 34))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{124,28,119,-39,-8,-111,-16,-107,50,12,50,87,-72,15,102,90,-84,-17,-85,-112,123,14}, 156), com.pp.gossiphub.Guard.d(new byte[]{-103,-19,-88,106,83,58,72,-41,-54,-92,-118}, 174))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{124,28,115,25,-65,-111,118,-107,50,21,50,87,-81,-49,-24,-59,-84,-125,-7,-39,40,99,39,28,-9,-118}, 156), com.pp.gossiphub.Guard.d(new byte[]{10,104,87,-46,-44,-83,-128,50,97,60,14,-32}, 57))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-30,-113,40,19,44,77,-115,-55,-18,-52,102,3,91,3,-92,-97,-96,-7,-7,125,26,117,-38,49,116,62,16,-16,-64,-70,-97,116,25}, 18), com.pp.gossiphub.Guard.d(new byte[]{-28,-82,-128,96,80,42,15,-28,-128,-17,-78,-100,114}, 168))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-25,103,0,83,4,-91,-118,-95,-58,-64,-66,93,122,110,-6,-97,-25,-105,48,29,52,84,-109,-47,-10,-57,-82,-123,-82,-96,107,90,32,71,-87,-123,-118,-126,101,64,36,127,81,-67,-18,-76,-103,114,93,35,95}, 42), com.pp.gossiphub.Guard.d(new byte[]{49,-25,-56,-16,-95,97,90,108,-119,10,11,-24,-82,104,86,48,2,-20,-43,-32,-98,-117,105,83,123,49,-4,-63}, 115))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,10,78,106,97,-21,-116,-26,-120,33,24,37,66,-94,-62,-25,-50,-97,56,2,60,93,-78,25,-72,-47,3,85,114,91,-14,-106,-35,-113,40,50,44,77,-76,-55,-18,-14,102,2,73,3,-92,-66,96,119,62,-33,-48,-70,-103,114,85,56,24,-16,-51,-26,-58,56}, 81), com.pp.gossiphub.Guard.d(new byte[]{-125,-80,-112,105,93,56,14,-71,-7,-77,-101,124,90,115,90,-47,-14,-93,-113,110,71,38,5,-25,-51,-66,-45,49,13}, 192))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,74,-9,-112,-21,-108,53,53,49,86,-73,-50,-22,-21,107,12,97,8,-96,-85,-91,-62,59,-126,33,70,106,-2,-102,-36,91,122,31,94,23,-80,-82,-76,-44,21,-114,-16,15,-88,-94,-84,-51,28,73,110,79,-26,-125,-5,67,98,7,102,63,88,-94,-36,-3,-46}, 186), com.pp.gossiphub.Guard.d(new byte[]{124,48,9,-1,-40,-68,-114,54,125,53,5,-9,-111,-101,-118,119,18,108,42,-23,-35,-95,-111,103,81,33}, 61))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-52,-97,56,21,60,92,-105,-39,-2,-48,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94}, 34), com.pp.gossiphub.Guard.d(new byte[]{-17,-89,-123,122,77}, 172)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{65,-96,-29,-98,-3}, 97) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{86,56,11,-29,-23,-78,-107,126,87,14,25,-21}, 58), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-40,-6,-102,-34,64,126,31,59}, 150).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{5,37,-57,-123,-107,-87,74,112}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-112,-82,79,75}, 194),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{60,2,-17,-64,-81,-99,96,78,50}, 78).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{8,-27,-60,-26,-107,105,70,47,6,-10,-113,-88,-74,-118}, 107).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-76,-101,96,81,35,5,-26,-35,-88,-98}, 151).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,124,44,21,-52,-53,-92,-127,105,65,107,39,-21,-61,-82,-109,-68,108,72,53,8,-1,-53}, 178).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{20,-28,-52,-92,-121,125,92,57,1,-21,-33}, 119).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{75,40,11,-85,-55,-70,-111,117,69,77,39,9,-3,-36,-12,-102,106,78,38,1,-5,-34,-69,-97,117,93}, 40).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-34,-92,-126,97,75,36}, 174).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-56,-66,-104,59,94,50,31}, 60).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-21,-36,-84,-117,100,68,45,7,-16,-56}, 143).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,38,1,18,-5,-109,-72,-119,123,94,55,25,-14,-38,-93,-99}, 197).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{95,38,16,-32,-52,-84,-114,101}, 40).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{34,15,18,-80,-36,-78,-97,52,88,33,26,-72,-62,-72,-128}, 65).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{127,73,59,3,-31,-42,-65,-104}, 28).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{64,45,12,-82,-8,-33,-80,-103,53,89,43,25,-19,-49,-5,-107,122,95}, 35).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-22,110,11,83,11,-83,-94,104,-121,32,48,36,68,-99,-63,-25,-40,-98,59,20,59,92,-95,24,-73,-48,6,-108,51,84,-95,-48,-23,-5,109,11,76,10,-81,-73,104,-122,35,33,35,69,-116,-64,-103,-15,-99,58,5,58,95,-74,-41,-15,-2,-76,83,116,118,-16,-119,-26,-115,42,55,42,78,-113,-57,-32,-16,100,4,79,1,-90,-128}, 49), com.pp.gossiphub.Guard.d(new byte[]{9,18,-14,-54,-28,-96,109,72,46,44,94,-69,-100,-119,-107,122,83,50,2,-26,-108,-4,-46,80,93,34,1,-83,-18,-92,-123,122,92}, 72))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-84,-45,-11,-4,112,9,96,13,-86,-107,-86,-49,56,71,97,104,-28,-123,-35,65,96,57,6,61,91,-106,-38,-1,-25,119,17,82,20,-75,-82,113,95,-81,78,107,94,-21,-115,-50,-120,33,11,37,67,-124,-62,-25,-46,95,126,27,112,27,-68,-121,-72,-47,17,85,114,89,-14,-105,-18,-113,40,21,-20,-61,70,95,102,71,102,2,99,-50,-30,-122,-24,-65,-39,54,92,124,92,48}, 214), com.pp.gossiphub.Guard.d(new byte[]{113,44,1,13,-22,-99,-113,-113,123,94,61,87,-71,-107,-104,-106,100,84,60,79,-52,-44,-68,-118,121,90,104,79,-54,-45,-22,-61,51,-61,-64,-52,76,-88,-116,-14}, 34))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,59,61,90,-124,-38,-2,-13,-70,86,115,95,-13,-108,-17,-112,40,49,45,74,-75,-54,-17,-40,-89,70,99,119,35,-62,-25,-40,-97,57,48,60,93,-80,-39,-2,-56,118,19,117,-45,-14,-105,-59,-113,40,5,44,76,-121,-55,-18,-8,102,2,73,3,-92,-111,-96,-8,-11,125,26,105,-38,49,107,54,16,-16,-101,-107,-109,98,68,96,58,-8,-34,-87,-123,32}, 128), com.pp.gossiphub.Guard.d(new byte[]{11,28,-4,-56,-21,-93,109,81,39,65,-90,-65,-19,-83,-103,126,94,121,43,-14,-38,-80,-105,103,93,35,80,-89,-3,-84,-118,110,5,15,9,-12,-46,-22,-80,118,80,35,15,86}, 74)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,86,18,-73,-81,-81,-55,6,-116,43,76,-100,-56,-32,-7,101,3,68,2,-89,-120,31,-66,-37,15,-101,58,95,-115,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,58,-117,42,79,-92,-57,-31,-28,100,5,122,1,-89,-110,-34,-5,-29,123,28,103,24,-79,-122}, 149), com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-77,-37,89,86,49,25,-27,-107,-14,-45,81,80,35,7,-82,-28,-94,-127,111,74,60,8,-12}, 127))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,99,-28,-123,-22,-127,38,45,94,123,67,-5,-100,-9,-104,49,9,53,82,-116,-46,-10,-9,111,8,108,-52,-21,-116,-30,-120,32,39,37,67,-100,-62,-26,-25,-97,56,15,-4,27,-68,-117,-72,-47,3,-107,52,85,-127,17,-80,-55,34,77,107,106,-22,-113,-16,-121,33,40,36,69,-99}, 167), com.pp.gossiphub.Guard.d(new byte[]{-21,-77,-112,114,87,48,12,-14,-46,-11,-78,102,87,61,80,-61,-63,-82,-121,43,12,105,59,-28,-55,-73,-127,35,96,46,15,12,-22}, 190))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,104,15,-87,-96,-84,-51,36,73,110,89,-26,-125,-12,-125,37,44,32,121,97,61,-36,-3,-56,121,31,80,22,-77,-103,-77,-43,22,80,105,92,45,-52,-19,-58,105,14,121,6,-93,-93,-93,-60,43,64,25,96,29,-70,-125,122,81,-44,-63,-8,-43,-12,-108,-11,92,112,8,105,13,-85,-115,-86,-50,46,-114,-26,-50,36,-61,-28,-28,96,57,33,61,91,-112,23,-71,-34,54,86,114,121,-13,-108,-31,-112,41,16,45,74,-116,-54,-17,-59}, 146), com.pp.gossiphub.Guard.d(new byte[]{-52,-45,-68,-114,111,26,21,29,-31,-45,-71,-44,81,75,33,17,-4,-35,-19,-60,71,92,103,72,-74,68,69,119,50,18,113,73,95,-75,-99,-99,-114,110,86,117,51,-28,-36,-94,-106}, 159)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,48,93,122,69,-6,-97,-33,-105,48,29,52,85,-84,-47,-10,-33,-82,77,106,126,-22,-114,-41,-121,33,34,36,69,-86,-63,-26,-25,94,125,26,72,-38,-7,-98,-53,-106,50,51,51,84,-65,-48,-23,-42}, 42), com.pp.gossiphub.Guard.d(new byte[]{15,24,-8,-60,-22,-92,97,73,35,23,-92,-32,-83,-120,110,108,30,123,92,-40,-56,-96,-120,99,89,117,51,-10,-33,-94}, 78))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-6,-113,40,19,44,77,-103,-55,-17,-8,102,3,122,3,-92,-111,96,-65,-40,37,92,125,68,-7,-98,-25,-106,50,57,51,84,-115,16,-81,-56,33,76,108,107,-23,-114,-1,-122,34,41,35,68,-98,0,-33,-8,-18,-68,91,124,82,-8,-112,-41,-107,50,1,-14,17,-74,-125,-82,-54,13,75,108,81,-24,-128,-53,-123,34,60}, 18), com.pp.gossiphub.Guard.d(new byte[]{-108,-116,117,68,50,127,45,-24,-50,-68,-97,57,122,56,25,-26,-64,-13,-44,49,1,98,58,-20,-36,-21,-88,102,71,52,18,-91,-27,-81,-114}, 196))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,11,50,86,-99,-49,-24,-61,108,13,116,9,-82,-105,-90,-62,9,67,100,126,32,-1,-104,-17,-100,60,61,57,94,-70,-42,-14,-13,115,20,99,-48,-17,-120,-31,-116,45,20,41,78,-128,-58,-29,-50,99,4,127,0,89,-90,29,116,55,-20,-105,-8,23,-79,-110,121,-109,53,25,48,72,-88,-51,-21,-51,-93,-119,-29,-57,-26,-125,-63,-125,36,62,32,120,117,48,-36,-3,-27,121,31,90,22,-77,-101,-77,-44,47,80,105,68}, 117), com.pp.gossiphub.Guard.d(new byte[]{-54,-43,-74,-124,97,20,31,23,-25,-43,-93,-50,79,85,59,11,-6,-37,-25,-50,73,82,109,66,-80,66,63,77,-49,44,11,115,89,-77,-105,-105,-128,96,92,127,37,-15,-33}, 153)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,11,93,123,100,-6,-98,-33,-105,48,29,-12,19,-76,-94,112,-113,40,1,44,76,-117,-55,-18,-33,102,2,73,3,-92,-66,-96,-7,-64,125,26,107,-38,-7,-98,-48,-106,51,28,51,84,-115,-48,-24,-23,109,10,94,10,-82,-91,-89,-64,26,68,101,82}, 42), com.pp.gossiphub.Guard.d(new byte[]{-7,-94,-126,122,20,16,29,-8,-34,-68,-50,43,12,9,5,-26,-37,-77,-125,119,87,99,43,-17,-54,-38,-67,-119,115,73}, 184))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,60,57,94,-65,-42,-13,-58,115,20,110,16,-87,-128,-83,-54,52,74,111,119,-25,-127,-62,-124,37,3,-31,0,89,-76,-35,-6,-60,122,31,112,23,-80,-115,116,92,-78,81,118,93,-18,-117,-14,-117,44,46,40,65,-85,-59,-30,-37,-94,65,102,109,30,-69,-87}, 124), com.pp.gossiphub.Guard.d(new byte[]{12,18,-12,-54,-8,-40,54,121,61,5,-9,-62,-16,-83,97,66,63,31,-86,-113,-24,-85,105,70,47,67,-44,-64,-84,-86,-101}, 92))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,88,31,-71,-80,-68,-35,52,89,126,73,-10,-109,-28,-109,53,60,48,73,-111,13,-84,-51,50,73,111,106,-26,-125,-37,-125,37,38,32,121,98,61,-36,-3,-42,121,30,105,22,-77,-77,-77,-44,59,80,105,80,-19,-118,-13,74,-95,-28,-79,-56,37,-60,-28,-59,-84,64,24,118,29,-69,-112,-70,-34,62,-98,-10,-34,52,-45,-12,-12,112,9,81,13,-85,-96,103,-119,46,56,38,66,-119,-61,-28,-50,96,57,0,61,90,-79}, 162), com.pp.gossiphub.Guard.d(new byte[]{-100,-125,108,94,63,74,-38,-36,-90,-127,96,4,1,27,-15,-63,-52,-83,-35,52,119,44,87,-72,-122,52,117,-121,1,103,65,-71,-113,-27,-51,77,94,62,6,-91,-13,-89,-107}, 207)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-42,-110,55,47,47,73,-122,12,-85,-52,28,72,96,121,-27,-125,-60,-126,39,8,95,120,69,60,-37,-4,-22,-72,87,112,105,-12,-108,-43,-111,54,1,46,75,-76,11,-86,-49,15,71,96,77,-28,-123,-34,-127,39,24,94,123,105,-5,-99,-44,-104,49,41,53,82,-93}, 21), com.pp.gossiphub.Guard.d(new byte[]{103,48,16,-20,-126,-126,-113,-106,112,78,124,93,-70,-2,-67,-102,101,21,29,29,-8,-44,-77,-101,97,95}, 38))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-43,-110,55,24,47,72,-65,-52,-19,-43,105,14,105,6,-93,-101,-93,-60,30,64,24,89,29,-70,-102,122,-103,62,15,54,82,-103,-45,-12,-18,112,8,67,13,-86,-124,-86,-49,54,71,96,75,-28,-123,-3,-127,38,55,94,123,66,59,-38,-1,-44,119,17,84,20,-75,-118,-79,-41,2,78,107,115,43,-54,-17,-5,-89,70,99,73,-29,-123,-52,-128,-39,49,93,122,69,-6,-97,-22,-105,49,52,-12,19,-76,-125,-80,-55,27}, 21), com.pp.gossiphub.Guard.d(new byte[]{59,-13,-57,-88,-115,109,67,97,34,16,-15,-50,-88,-37,60,25,20,24,-11,-34,-12,-91,115,93,37,10}, 104))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-71,-64,-104,-45,-99,58,21,58,95,-90,-41,-16,-59,116,20,95,17,-74,-80,110,-115,42,19,42,78,-123,-57,-32,-6,100,4,69,1,-90,-125,30,-67,-38,55,90,127,70,-9,-112,-46,-108,53,24,49,86,-79,-50,-21,-44,-85,-126,-123,-98,41,6,-91,-61,36,-113,33,71,87,-2,-102,-9,-101,61,31,-15,-41,61,21,-76,-43,23,81,118,112,-18,-118,-57,70,106,15,87,7,-95,-88,-92,-59,45,65,102,97,30,-69,-106}, 195), com.pp.gossiphub.Guard.d(new byte[]{19,50,31,-17,-56,-5,-87,109,89,48,19,-75,-10,-86,-126,112,67,60,78,-91,-32,-67,-60,41,25,-91,-26,22,-106,-10,-46,40,0,20,126,60,-23,-49,-75,-44,76,86,38}, 64)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,11,93,123,100,-6,-98,-33,-105,48,29,-12,19,-76,-94,112,-113,40,49,44,76,-115,-55,-18,-55,102,3,124,-61,-30,-121,-57,-65,-40,53,92,125,102,-7,-97,-48,-106,51,33,51,85,-100,-48,-23,-15,109,10,123}, 42), com.pp.gossiphub.Guard.d(new byte[]{109,62,30,-26,-120,-124,-119,108,74,48,66,-89,-128,-8,-69,-112,111,27,19,23,-14,-46,-75,-127,123,65}, 44))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-20,105,14,111,6,-93,-106,-93,-60,62,64,25,112,29,-70,-124,-70,-33,7,87,113,114,-12,-107,-13,81,112,9,65,13,-86,-125,-86,-49,54,71,96,85,-28,-124,-49,-127,38,3,94,123,67,59,-38,-1,-44,119,17,84,20,-75,-118,-79,-41,2,78,107,115,43,-54,-17,-5,-89,70,99,73,-29,-123,-52,-128,-39,49,93,122,69,-6,-97,-22,-105,49,52,-12,19,-76,-125,-80,-55,27}, 44), com.pp.gossiphub.Guard.d(new byte[]{-33,-41,-67,-123,113,76,116,49,-3,-34,-93,-101,46,11,108,39,-27,-54,-93,-57,80,68,40,22,-25}, 154))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,31,38,66,-119,-61,-28,-49,96,57,0,61,90,-85,-38,-2,-11,119,16,74,-44,-13,-108,-62,-112,40,49,45,75,-116,-54,-17,-59,-89,70,99,72,-29,-124,-1,-128,-39,25,93,122,81,-6,-97,-26,-105,48,13,-12,-37,94,71,126,79,110,10,107,-58,-22,-114,-32,-121,33,14,36,68,-92,8,96,116,94,125,26,94,26,-65,-89,-73,-47,30,-103,51,84,-114,-48,-24,-29,109,10,100,10,-81,-106,-89,-64,47}, 105), com.pp.gossiphub.Guard.d(new byte[]{28,3,-20,-34,-65,-54,94,73,49,3,-91,-26,-70,-110,96,83,76,126,85,-48,-51,-12,-39,41,-43,-42,-26,-90,-122,-30,-40,48,4,110,44,-7,-33,-91,-60,92,70,54}, 79)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,76,8,-95,-71,-91,-61,8,-126,33,70,106,-2,-102,-61,-101,61,62,56,81,-66,-43,-14,-53,-78,81,118,124,46,-51,-22,-9,106,14,79,7,-96,-117,-92,-59,58,-127,32,121,121,-3,-102,-13,-102,63,36,55,81,-110,-44,-11,-25,113,23,66,14,-85,-77,-85,-52,57}, 139), com.pp.gossiphub.Guard.d(new byte[]{91,76,44,24,-74,-10,-69,-102,124,66,112,73,-82,-22,-87,-122,121,9,1,9,-20,-64,-89,-105,109,83}, 26))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,35,37,67,-114,-62,-25,-49,-97,56,3,60,93,-76,-39,-1,-4,-74,-102,-12,19,-76,-66,-80,-55,38,77,106,85,-22,-113,-8,-121,33,40,36,69,-98,-63,-26,-32,94,125,26,119,26,-66,-71,-73,-48,45,84,116,127,-15,-106,-48,78,109,10,88,-54,-23,-114,-22,-122,34,41,35,68,-82,-64,-103,-32,-99,58,9,58,94,-103,23,-74,-45,38,83,116,100}, 104), com.pp.gossiphub.Guard.d(new byte[]{3,12,-19,-16,-98,-14,-36,94,84,60,10,-16,-49,-11,-74,124,93,34,4,-81,-120,-19,-96,100,73,34,72,-47,-57,-87,-111,102}, 66))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,6,61,91,-106,-38,-1,-42,119,16,107,20,-75,-126,-79,-41,2,78,107,115,43,-54,-17,-48,103,1,72,4,-91,-67,-95,-57,-8,126,27,64,-37,-6,-97,-12,-105,48,11,52,85,-107,-47,-10,-59,110,11,114,11,-84,-111,104,79,-54,-45,-22,-61,-30,-122,-25,114,-98,58,20,59,93,-78,-40,-16,-48,-68,-108,-8,-46,-15,-106,-54,-114,43,51,43,77,-126,5,-89,-64,26,68,100,111,-31,-122,-112,-66,-37,34,91,124,83}, 128), com.pp.gossiphub.Guard.d(new byte[]{-24,-73,-104,106,67,118,38,-32,-46,-75,-108,48,109,55,29,-19,-40,-71,-55,32,107,48,75,-92,-110,32,97,-109,45,11,109,85,-69,-111,-7,-71,98,66,58,89,-57,-45,-95}, 187)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,80,30,-69,-108,-69,-36,39,88,113,70,-11,-109,-34,-110,55,44,47,72,-78,0,107,-118,47,61,39,65,-102,-60,-28,-27,97,6,23,62,91,-92,27,-70,-33,11,-105,54,83,-127,-45,-12,-49,112,9,118,13,-85,-90,-86,-49,23,71,96,75,36,-61,-28,-3,96,56,57,61,90,-75,-38,-1,-64,-73,86,115,113,-13,-108,-50,-112,40,37,-19,12,-83,-83,-87,-50,47,70,99,120,-29,-123,-58,-128,-39,11,93,123,118,-6,-97,-57}, 161), com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-127,-123,-79,-101,111,91,34,86,-71,-5,-72,-97,123,71,115,84,-79,-13,-70,-99,121,67,38,74,-50,-51,-86,-107,37,109,45,8,-28,-61,-53,-79,-113}, 37))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-85,-91,-62,45,66,103,94,31,-72,-115,-68,-36,23,89,126,104,54,-43,-14,-63,114,22,87,15,-88,-128,-84,-52,13,73,110,85,38,-59,-30,-49,98,7,126,63,88,-102,-36,-3,-48,121,30,105,22,-77,-116,115,90,-35,-58,-31,-50,-19,-117,-20,71,105,15,111,6,-94,-126,-93,-59,39,-128,95,120,83,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-28,112,8,67,13,-86,-109,106,-119,46,50,38,66,-119,-61,-28,-50,96,57,0,61,90,-79,19}, 139), com.pp.gossiphub.Guard.d(new byte[]{123,42,7,-9,-48,-29,-82,100,86,90,50,93,-34,-62,-86,-104,107,68,118,93,-40,-59,-4,-47,33,-51,-50,-2,-66,-101,-6,-55,69,70,62,69,-57,-62,-78,-56}, 40))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{94,119,125,61,-18,-50,-74,-40,71,90,52,13,-77,82,119,99,47,-50,-21,-44,107,13,68,8,-95,-116,-91,-62,60,66,103,65,-33,-2,-101,-55,-101,60,17,56,80,-101,-43,-14,-20,114,22,93,15,-88,-99,-84,-52,1,73,110,85}, 31), com.pp.gossiphub.Guard.d(new byte[]{36,-51,-125,-125,-108,116,112,30,13,16,-6,-61,-7,-34,55,101,37,17,-10,-42,-15,-77,96,64,57,30,-28,-58}, 101)))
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
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-89,-54,-18,-27,103,0,106,4,-91,-114,-95,-58,-58,126,27,98,27,-68,-119,-72,-48,17,85,114,67,50,-47,-10,-57,110,11,115,11,-83,-74,-88,-63,40}, 205), com.pp.gossiphub.Guard.d(new byte[]{108,44,21,-95,-44,-48,-2,-88,111,94}, 36))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{43,77,-82,6,103,65,-55,-59,-74,-116,98,72,31,12,18,-1,-48,-65,-115,56,127,63,1,-76,-104,-14,-66,96,74,32,77,-36,-54,-92,-116,100,0,102,-123,34,57,34,71,-66,-1,-104,-9,-100,61,8,57,95,-112,22,-75,-46,4,82,118,119,-17,-120,-29,-116,44,45,41,78,-73,6,-91,-62,16,66,103,74,31,-72,-115,124,43,-54,-103,56,81,-70,-43,-14,-51,114,23,124,15,-88,-97,108,-117,44,51,40,65,-76,-59,-29,-28,-94,65,102,89,30,-69,-124,-69,-36,53,88,112,113,53,-44,-11,-31,-79,80,105,107,-19,-118,-44,-118,46,35,-22,6,-93,-100,-93,-60,62,64,25,71,29,-69,-74,-70,-33,13,-105,54,83,-83,-45,-12,-35,112,8,73,13,-87,-113,64}, 203) +
                        com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-25,64,-83,-17,-92,-125,103,91,103,-122,35,8,35,68,-65,0,109,49,30,-9,-34,-82,-118,56,-41,-16,-44,116,20,95,17,-74,-97,-82,-53,38,75,108,72,-24,-127,-8,-123,34,42,34,71,-88,63,-34,-5,-39,123,29,94,24,-79,-93,-75,-45,20,-110,49,86,-93,-50,-22,-21,107,12,82,8,-96,-95,101,-124,37,37,33,70,101,-2,-102,-47,-101,60,34,56,81,-88,-43,-14,-35,114,23,116,15,-87,-90,108,-117,44,17,40,65,-124,-59,-30,-11,98,6,77,63,88,-78,-36,-3,-60,-71,88,113,80,-11,-110,-20,-110,54,47,47,73,-118,12,10,26,-7,-60,-66,-58,-27,-126,-17,-126,39,30,-97,-110,-110,127,80,122,47,-7,-37,-93,-112,52,-45,-12,-41,112,9,113,13,-86,-125,-86,-52,44,-83}, 17) +
                        com.pp.gossiphub.Guard.d(new byte[]{-89,-63,44,-118,-29,-59,82,84,94,57,24,-69,-101,58,95,-99,-41,-16,-33,116,21,100,17,-74,-121,110,-115,42,13,42,79,-73,-57,-31,-6,100,4,69,-63,-32,-71,-106,-67,-38,37,-102,57,94,-127,-42,-14,-13,115,20,99,16,-88,-87,-83,-54,12,-118,41,78,-110,-58,-29,-38,99,4,88,0,88,-109,-35,-6,-18,122,30,85,23,-80,-126,-76,-43,45,81,118,75,46,-51,-22,-45,106,14,69,7,-96,-70,-92,-60,5,65,102,67,-34,53,-36,-3,-44,121,31,90,22,-77,-101,-77,-44,47,80,105,123,-19,-117,-58,-118,47,16,-25,6,-94,-116,-93,-59,42,64,24,120,-44,60,-37,-4,-1,120,17,126,21,-78,-127,-78,-41,5,-113,46,75,-103,-53,-20,-39,104,0,71,5,-94,-117,99}, 71),
                        com.pp.gossiphub.Guard.d(new byte[]{124,66,-85,-2,-88,-104,39,1,9,5,-10,-52,-94,-120,-33,76,82,63,16,-1,-51,-8,-65,127,65,116,88,-78,-2,-96,-118,96,13,28,10,-28,-52,-92,-64,38,-57,-60,-9,-94,-47,-95,-79,-101,113,28,58,15,-19,-41,-6,-123,108,90,48,1,-79,-57,-90,-102,101,12,63,2,-20,-120,-96,-121,104,65,109,104}, 77) +
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-79,-98,-115,-107,120,81,121,59,-8,-33,-69,-121,51,93,35,80,-35,-63,-82,-121,110,94,58,72,-31,-44,-86,-119,35,70,51,15,15,-6,-46,-85,-107,54,25,61,25,-30,-48,-90,-45,100,80,60,26,-21,-115,-83,-123,110,9,60,6,-10,-123,-123,-109,114,77,57,127,17,-17,-100,-105,-107,122,83,119,32,-12,-40,-90,-105,63,58}, 128) +
                        com.pp.gossiphub.Guard.d(new byte[]{10,118,87,-59,-48,-72,-106,113,69,112,72,-35,-39,-83,-116,111,14,104,14,-24,-123,-96,-111,109,81,36,48,9,-13,-100,-81,-107,57,90,46,6,-12,-57,-96,-46,98,68,46,9,-24,-33,-21,-119,101,77,38,8,-23,-35,-29,-54,116,80,31,42,18,-68,-42,-69,-127,56,123,32,91,-76,-127,-25,-63,57,14}, 57)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{111,9,106,-62,43,13,5,9,-14,-56,-90,-116,35,97,41,1,16,-19,-99,-97,-119,111,80,43,18,-28,-107,-1,-45,93,65,53,1,-82,-3,-83,-123,111,69,111,71,102,3,94,3,-92,-97,-96,-7,-44,125,26,105,26,-66,-65,119,-106,51,35,51,85,-106,-48,-23,-64,109,11,76,10,-81,-104,103,-122,35,55,35,68,-85,-64,-103,-18,93,-52,-21,-6,25,-66,-101,-74,-45,42,83,116,93,-16,-119,-4,77,108,13,80,9,-82,-107,-90,-62,3,-125,34,71,-122,-1,-104,-27,-100,61,22,57,95,-112,22,-75,-46,0,-110,49,86,-118,-50,-21,-13,107,13,66,-59,-25,-128,-3,-124,37,29,33,70,102,-2,-102,-47,-101,60,44,-8,23,-80,-116,-76,-43,62,81,119,104,-18,-120,-24,97}, 143) +
                        com.pp.gossiphub.Guard.d(new byte[]{68,100,74,47,0,124,49,20,-14,-56,-6,-42,56,113,35,16,-8,-109,-3,-47,82,64,33,30,-8,-117,42,79,-92,-57,-31,-30,100,5,89,1,-89,-104,30,-67,-38,28,90,127,98,-9,-111,-40,-108,53,41,49,86,-79,-50,-21,-62,107,12,109,8,-96,-83,101,-124,37,26,33,70,125,-2,-101,-54,-101,61,52,56,81,-71,-43,-14,-51,-78,81,118,93,-18,-117,-13,-117,44,63,40,64,-127,5,5,19,-14,-51,-71,-1,30,-69,-71,-69,-36,60,88,113,90,-11,-110,-19,82,-74,-14,-96,-127,126,88,107,43,-27,-60,-32,-58,-27,-126,-27,-126,39,31,95,120,85,-4,-98,-2,115}, 164) +
                        com.pp.gossiphub.Guard.d(new byte[]{47,73,-92,2,107,77,-59,-51,-79,-125,105,3,99,-126,39,37,95,120,87,-4,-99,-20,-103,62,31,-10,21,-78,-107,-78,-41,47,79,105,114,-20,-116,-51,73,104,1,116,5,-93,-92,-94,-57,45,127,25,90,28,-67,-120,121,-104,49,48,53,82,-69,-46,-9,-62,111,8,88,-52,-21,-116,-36,-120,33,22,37,67,-126,-62,-25,-56,95,126,27,83,27,-68,-107,-72,-47,20,-107,-13,-78,103,69,63,66,-54,-33,-91,-99,111,14,104,-121,32,9,36,68,-113,-63,-26,-16,-98,59,16,59,92,-96,-40,-15,-56,117,18,99,-46,-15,-106,-38,-114,43,28,43,77,-120,-56,-31,-50,-92}, 207),
                        com.pp.gossiphub.Guard.d(new byte[]{6,120,85,-64,-46,-94,-47,55,99,47,24,-30,-56,-94,-55,75,79,39,10,-9,-125,-127,-109,117,118,77,56,14,-69,-111,-7,-73,103,83,59,84,-61,-45,-65,-107,99,9,109,-114,11,62,-23,-119,114,82,42,73,-16,-37,-81,-125,-116,62,92,41,15,-11,-44,-71,-125,127,86,53,31,-2,-56,-2,-27}, 55) +
                        com.pp.gossiphub.Guard.d(new byte[]{-84,-109,-4,-85,115,90,51,87,-43,-38,-67,-99,97,17,127,79,-56,-40,-87,-121,42,6,104,37,-23,-54,-73,-105,34,72,46,127,26,-17,-45,-85,-98,118,79,57,86,-12,-38,-73,-46,101,81,63,78,-52,-36,-69,-122,112,8,40,20,-91,-26,-84,-115,114,84,31,31,17,-16,-107,-48}, 158) +
                        com.pp.gossiphub.Guard.d(new byte[]{65,-65,-112,-102,-99,104,12,108,38,-20,-34,-94,-118,34,4,37,13,-13,-128,-13,-69,-117,121,87,122,59,-31,-57,-73,-122,103,19,122,60,-15,-41,-18,-95,122,5,106,88,-72,-105,-17,-59,34,3,54,14,-25,-8,-46,-72,-36,90,79,45,23,-70,-14,-89,-99,101,87,112}, 114)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-84,-52,45,-121,-24,-64,74,68,49,13,-31,-55,-32,-100,-116,100,76,47,21,-71,-11,-66,-104,112,70,115,38,-24,-45,-96,-127,99,12,96,74,-58,-40,-94,-120,37,116,34,12,-28,-52,-104,-2,29,-70,-95,-70,-33,38,87,112,95,-12,-107,-32,-111,55,40,-18,13,-86,-68,-86,-50,15,71,96,75,-28,-124,-59,-127,38,47,-98,61,90,-120,-38,-1,-46,119,16,101,-44,-13,-108,-3,-112,41,16,45,74,-89,-54,-17,-38,-89,70,99,98,-29,-124,-7,-128,-39,50,93,123,124,58,-39,-2,-28,-74,85,114,118,-14,-105,-49,-113,41,38,-31,11,-84,-111,-88,-63,57,69,98,122,-30,-122,-51,-65,-40,8,-100,59,92,-96,-40,-15,-38,117,19,84,18,-76,-108,69}, 76) +
                        com.pp.gossiphub.Guard.d(new byte[]{-89,-63,45,-118,-29,-95,110,73,81,45,93,-77,-101,-119,-116,106,80,51,85,-69,-109,-107,-108,125,92,110,-115,42,7,42,78,-113,-57,-32,-2,100,4,69,-63,-32,-71,-71,-67,-38,1,90,126,117,-9,-112,-50,-108,53,12,49,86,-95,-50,-21,-56,107,13,66,-56,-25,-128,-3,-124,37,32,33,70,105,-2,-102,-47,-101,60,22,56,81,-88,21,-76,-43,52,81,118,80,-18,-118,-45,-117,45,46,-24,-90,118,85,40,26,-94,65,102,115,30,-69,-126,123,54,-10,-37,-68,-42,67,85,63,7,-12,-112,47,72,-85,-52,-19,-43,105,14,111,6,-96,-128,73}, 71) +
                        com.pp.gossiphub.Guard.d(new byte[]{89,127,94,56,21,115,63,-9,-57,-75,-125,41,13,-84,-51,44,73,110,88,-26,-126,-37,-125,37,38,-32,63,88,-81,-36,-4,-3,121,30,122,22,-78,-77,-77,-44,35,-112,47,72,-117,-52,-19,-62,105,14,117,6,-93,-79,99,74,97,6,17,62,90,-111,-37,-4,-42,120,17,104,21,-78,-90,-78,-42,29,79,104,85,44,-53,-19,-63,104,0,96,5,-93,-123,107,65,96,57,45,-3,-37,90,79,45,23,-70,-30,-76,-124,52,18,-79,-42,55,78,106,97,-21,-116,-29,-120,33,25,37,66,-94,2,-95,-58,-22,126,27,116,27,-67,-76,-72,-47,9,85,115,126,-14,-105,-32,-113,41,38,44,77,-72,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53,-99}, 185),
                        com.pp.gossiphub.Guard.d(new byte[]{23,107,68,-41,-61,-79,-64,-40,82,92,41,21,-7,-47,-8,-76,100,76,36,7,-3,-111,-99,-122,96,72,62,75,-34,-48,-85,-120,105,75,100,72,-94,-18,-80,-70,-112,61,108,58,20,-4,-44,-16,-42,97,91,115,19,-28,-60,-96,-61,110,67,37,4,-20,-53,-77,-56,15}, 38) +
                        com.pp.gossiphub.Guard.d(new byte[]{4,123,84,-61,-37,-78,-101,47,109,34,5,-27,-39,-23,-57,39,117,48,22,-28,-57,-31,-49,-33,89,88,49,8,-70,-48,-74,-41,114,71,59,3,-10,-34,-89,-127,46,76,34,15,-86,-35,-87,-105,38,100,52,19,-18,-40,-32,-80,-116,61,112,52,25,-14,-104,-127,-105,121,65,54,92,-101}, 54) +
                        com.pp.gossiphub.Guard.d(new byte[]{77,-77,-100,-114,-119,124,24,112,58,-16,-62,-74,-98,54,16,41,1,-1,-116,-121,-113,127,77,43,70,-57,-35,-77,-125,114,83,31,118,48,-3,-61,-6,-75,110,25,118,71,-92,-125,-5,-47,54,15,29,29,-23,-50,-82,-55,91,66,42,0,-25,-41,-83,-109,33}, 126)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-93,-59,38,-114,-97,-7,-79,125,78,52,26,-16,-105,-122,-100,122,19,24,16,-3,-113,-27,-51,67,91,47,7,-88,-9,-89,-117,97,79,101,65,96,57,36,61,90,-91,-38,-1,-46,119,16,103,20,-76,-75,113,-112,41,57,45,75,-116,-54,-17,-58,103,1,66,4,-91,-110,97,-128,-39,13,93,122,81,-6,-97,-24,87,118,19,120,19,-76,-113,-80,-55,34,77,106,89,42,-55,-18,-31,102,3,124,3,-92,-115,-96,-8,-7,-67,92,125,105,57,-40,-15,-13,117,18,76,18,-74,-69,98,-114,43,20,43,76,-74,-56,-31,-1,101,3,78,2,-89,-75,31,-66,-37,37,91,124,85,-8,-112,-47,-107,49,23,-40}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-116,44,2,-25,-56,68,73,44,10,-16,-126,-18,-64,-81,119,83,47,91,-75,-103,-102,-104,121,70,32,22,-32,-62,-16,15,-88,-127,-84,-52,13,73,110,124,-26,-126,-61,67,98,7,71,63,88,-121,-36,-4,-9,121,30,76,22,-77,-118,-77,-44,63,80,105,74,-19,-117,-64,74,105,14,127,6,-93,-90,-93,-60,23,64,24,83,29,-70,-108,-70,-33,38,-105,54,83,-78,-45,-12,-50,112,8,81,13,-85,-84,106,40,-8,-41,-86,-100,36,-61,-28,-51,96,57,0,-3,-80,116,89,50,88,-63,-41,-71,-127,118,18,-79,-42,41,78,107,83,-21,-116,-31,-120,34,2,-49}, 108) +
                        com.pp.gossiphub.Guard.d(new byte[]{81,119,70,32,13,107,56,-2,-56,-81,-126,33,5,-92,-59,36,65,102,96,30,-70,-93,-69,-35,30,-104,55,80,-83,-44,-12,-1,113,22,80,14,-86,-85,-85,-52,21,-120,39,64,-125,-60,-27,-54,97,6,13,62,91,-119,27,114,-103,62,25,54,82,-103,-45,-12,-34,112,9,112,13,-86,-66,-86,-50,5,71,96,93,36,-61,-27,-55,96,56,21,61,91,-67,19,121,-104,49,37,-11,-45,82,71,37,31,-94,-6,-84,-100,44,10,-87,-50,63,70,98,105,-29,-124,-21,-128,-39,33,93,122,90,58,-39,-2,-30,118,19,124,19,-75,-68,-80,-55,17,77,107,102,-22,-113,-8,-121,33,46,36,69,-80,1,-96,-7,-21,125,26,107,26,-66,-71,-73,-48,61,-107}, 177),
                        com.pp.gossiphub.Guard.d(new byte[]{-76,-118,-29,-74,96,80,31,121,49,-3,-50,-76,-102,112,23,6,28,-6,-109,-104,-112,125,15,101,77,-61,-37,-81,-121,40,119,39,11,-31,-49,-27,-63,116,112,30,60,9,-17,-43,-12,-101,120,88,59,17,-16,-58,-1,-6}, 133) +
                        com.pp.gossiphub.Guard.d(new byte[]{74,-71,-106,-123,-99,112,89,113,51,-32,-57,-93,-97,43,5,105,56,-18,-56,-74,-60,44,2,3,15,16,-19,-55,-71,-119,105,25,49,25,-74,-47,-90,-100,98,85,63,24,-32,-115,-83,-123,110,9,60,6,-10,-123,-123,-109,114,77,57,127,17,-17,-100,-105,-107,122,83,119,32,-12,-40,-90,-105,63,58}, 120) +
                        com.pp.gossiphub.Guard.d(new byte[]{-119,-9,-40,66,69,48,84,-76,-31,-91,-111,104,75,106,76,-19,-59,-69,-56,84,82,36,3,-26,-126,-125,-103,-113,127,78,47,91,-78,-12,-71,-113,54,121,34,93,-78,-125,-27,-33,39,13,106,75,-53,-36,-68,-120,43,113,37,19,-94,-14,-80,-70,-101,121,29}, 186)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{41,79,-96,8,101,67,-49,-61,-76,-114,-100,118,29,24,9,-5,-34,-73,-103,54,113,59,4,-4,-111,-5,-49,65,93,41,5,-86,-7,-87,-119,99,73,99,67,98,7,90,63,88,-93,-36,-3,-48,121,30,101,22,-78,-77,115,-110,55,39,47,73,-118,-52,-19,-60,105,15,64,6,-93,-108,99,-126,39,51,95,120,87,-4,-99,-22,89,120,17,122,21,-78,-115,-78,-41,60,79,104,95,44,-53,-20,-17,104,1,126,5,-94,-113,-94,-58,7,-65,94,123,111,59,-38,-1,-3,119,16,74,20,-76,-71,124,-112,41,22,45,74,-76,-54,-17,-15,103,1,72,4,-91,-73,97,-128,-39,39,93,122,87,-6,-98,-33,-105,51,17,-34}, 201) +
                        com.pp.gossiphub.Guard.d(new byte[]{-104,48,30,-5,-44,80,93,56,30,-4,-114,-30,-52,88,94,40,5,-18,-56,-92,-60,44,2,6,5,18,-19,-99,60,93,-74,-39,-1,-16,118,19,79,19,-75,-74,112,-113,40,42,44,77,-112,-55,-17,-22,102,3,95,3,-92,-97,-96,-7,-48,125,26,127,26,-66,-77,119,-106,51,12,51,84,-109,-48,-23,-8,109,11,70,10,-81,-121,-89,-64,59,-124,35,68,-89,-64,-103,-31,-99,59,36,58,94,-97,23,23,5,-28,-33,-85,-47,-16,-119,-30,-115,42,21,-22,-91,103,68,45,69,-46,-62,-82,-108,101,63,-34,-5,-38,123,28,102,24,-79,-98,-75,-47,55,-72}, 120) +
                        com.pp.gossiphub.Guard.d(new byte[]{-121,33,12,-22,-61,37,114,52,62,25,-8,-101,-5,26,-65,-98,-73,-48,42,84,116,109,-15,-105,-56,78,109,10,115,10,-82,-91,-89,-64,26,68,100,101,-31,-122,-93,126,-99,58,61,58,95,-80,-41,-16,-57,116,21,71,-47,56,-49,-24,-61,108,12,71,9,-82,-120,-90,-61,58,67,100,116,-32,-72,-77,-67,-38,35,-102,57,95,-65,-42,-14,-33,115,21,119,-39,47,-50,-21,-1,-85,-115,-120,-99,115,73,104,48,-30,-46,-26,-64,31,-72,-123,-68,-36,23,89,126,93,-10,-109,-21,-109,52,16,-16,15,-88,-72,-84,-51,34,73,111,106,-26,-125,-37,-125,37,44,32,121,78,-3,-101,-48,-102,63,10,-9,22,-77,-95,-77,-44,33,80,104,111,-19,-118,-29,75}, 103),
                        com.pp.gossiphub.Guard.d(new byte[]{64,-66,-113,-102,-116,124,11,109,37,-23,-46,-88,-122,108,3,6,19,-31,-8,-47,-77,-36,95,85,46,22,-73,-99,-11,-69,99,87,63,80,-33,-49,-93,-119,103,13,105,28,-24,-122,-92,-111,119,77,108,3,16,-16,-45,-71,-104,110,23,82}, 113) +
                        com.pp.gossiphub.Guard.d(new byte[]{93,-96,-115,-100,-126,105,66,104,36,-23,-52,-86,-112,34,14,96,12,10,-4,-47,-78,-108,120,24,120,86,-46,-47,-66,-127,49,89,33,78,-23,-34,-92,-102,109,71,48,8,-91,-59,-83,-122,33,84,94,46,93,-35,-53,-86,-107,97,23,57,7,-76,-1,-67,-110,123,15,24,12,-32,-34,-81,-57,2}, 111) +
                        com.pp.gossiphub.Guard.d(new byte[]{-7,-57,40,114,53,0,-92,-124,-111,-107,97,120,91,122,92,-3,-43,-85,-40,68,66,52,19,-10,-110,-109,-119,127,79,62,31,-85,-126,-124,-119,127,6,9,18,-83,-126,-13,-43,-49,55,29,122,91,-37,-52,-84,-104,59,97,53,3,-78,-30,-96,-118,107,73,109}, 202)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-12,92,-79,-105,-125,-113,120,66,40,2,-87,-1,-90,-112,96,76,44,14,-27,-102,-13,-65,-114,104,27,9,13,-7,-39,-78,-43,63,19,29,1,-11,-63,-18,-67,109,69,47,5,-81,-121,38,67,-98,-61,-28,-33,96,57,20,61,90,-87,-38,-2,-1,-73,86,115,99,-13,-107,-42,-112,41,0,45,75,-116,-54,-17,-40,-89,70,99,119,-29,-124,-21,-128,-39,46,-99,60,93,-74,-39,-2,-55,118,19,120,19,-76,-125,112,-113,40,43,44,77,-78,-55,-18,-53,102,2,67,-61,-30,-121,-45,127,-98,59,57,59,92,-122,-40,-16,-3,-72,84,117,74,-15,-106,-16,-114,43,53,43,77,-124,-56,-31,-13,-91,68,101,91,-31,-122,-109,-66,-38,27,91,127,93,18}, 21) +
                        com.pp.gossiphub.Guard.d(new byte[]{-109,53,25,-2,-49,77,66,37,5,-7,-119,-25,-57,67,75,33,17,-27,-40,-32,-16,-34,90,89,54,9,-71,88,113,90,-11,-109,-44,-110,55,43,47,73,-118,12,-85,-52,14,72,97,124,-27,-125,-50,-126,39,59,95,120,67,-4,-99,-12,-103,62,19,54,82,-97,19,-78,-41,40,79,104,111,-20,-115,-36,-119,47,42,38,67,-85,-61,-28,-33,-96,127,24,123,28,-67,-123,-71,-33,8,86,114,115,51,115,33,0,-29,-41,-19,12,-83,-122,-87,-50,57,-122,-119,-117,96,73,97,54,30,-14,-56,-71,-37,-6,-97,-2,-105,48,10,52,85,-70,-47,-11,-53,-124}, 115) +
                        com.pp.gossiphub.Guard.d(new byte[]{-102,62,17,-7,-42,50,99,50,4,-12,-105,-17,14,-85,-118,-85,-52,54,72,96,121,-27,-125,-60,66,97,6,44,62,90,-125,-37,-3,-2,120,17,123,-43,-12,-107,-44,-111,54,7,46,75,-66,-53,-20,-4,-88,-113,38,67,-86,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-19,119,17,88,20,-75,-118,113,-112,40,6,45,75,-96,-54,-18,-50,-82,-122,37,66,-112,2,102,33,10,-22,-46,-15,-81,123,73,127,87,118,19,108,19,-75,-68,-80,-55,36,77,106,84,-22,-113,-23,71,102,3,81,3,-92,-119,-96,-8,-13,125,26,68,26,-66,-75,-73,-48,37,84,116,121,-15,-106,-3,78,109,10,94,10,-81,-104,-89,-63,4,68,101,74,32}, 122),
                        com.pp.gossiphub.Guard.d(new byte[]{109,85,-70,-19,-71,-121,54,18,24,18,-25,-33,-77,-121,46,122,45,29,-17,-63,-89,-117,98,31,8,2,-15,-43,-32,-116,-118,124,82,63,90,-78,-104,-104,-122,112,90,115,34,-16,-34,-86,-126,42,12,63,5,-87,-55,-78,-110,106,9,32,13,-17,-50,-38,-67,-119,50,49}, 92) +
                        com.pp.gossiphub.Guard.d(new byte[]{-120,-9,-40,71,95,54,31,-77,-15,-66,-103,97,93,109,67,-85,-17,-89,-115,117,65,60,68,-84,-126,-122,-123,-110,109,29,53,21,-70,-35,-86,-104,102,81,59,4,-4,-111,-79,-127,106,13,56,10,-6,-119,-119,-105,118,73,61,67,-19,-45,-32,-109,-111,126,87,123,44,-8,-44,-94,-109,59,62}, 186) +
                        com.pp.gossiphub.Guard.d(new byte[]{-5,-55,38,112,55,6,-94,-122,-105,-66,-120,120,27,123,28,-10,-54,-9,-95,116,66,54,82,-45,-55,-65,-113,126,95,107,66,-60,-55,-65,-58,73,82,109,66,-77,-107,-113,-9,-35,58,27,27,12,-20,-40,-5,-95,117,67,114,34,-32,-54,-85,-119,45}, 200)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-66,-38,59,-107,-6,-34,84,86,35,27,-9,-37,-14,-78,98,78,52,20,-84,-22,-93,-124,40,12,102,42,-12,-58,-84,-63,80,126,80,56,16,-68,-102,57,94,-115,-42,-13,-54,115,20,123,16,-87,-100,-83,-53,12,-118,41,78,-112,-58,-30,-29,99,4,111,0,88,-103,-35,-6,-53,-70,89,126,100,-10,-109,-2,-109,52,1,-16,15,-88,-127,-84,-51,52,73,110,75,-26,-125,-10,67,98,7,70,63,88,-91,-36,-3,-42,121,31,80,-42,-11,-110,-64,82,113,22,74,14,-85,-77,-85,-51,2,-123,39,64,-67,-60,-27,-35,97,6,38,62,90,-111,-37,-4,-20,-72,87,112,76,-12,-107,-2,-111,55,40,46,72,-88,33}, 94) +
                        com.pp.gossiphub.Guard.d(new byte[]{118,18,124,-35,50,114,63,6,-32,-34,-20,-60,42,104,37,10,-23,-123,-21,-61,69,68,45,44,94,125,26,119,26,-66,-65,-73,-48,14,84,116,117,49,-48,-23,-23,109,10,81,10,-82,-91,-89,-64,30,68,101,92,-31,-122,-111,-66,-37,56,91,125,114,56,-41,-16,-51,116,21,80,17,-74,-71,-82,-54,1,75,108,70,-24,-127,-8,69,100,5,100,1,-90,-96,-34,-6,-29,123,29,94,-40,86,70,37,24,-22,-110,49,86,-93,-50,-21,-46,-85,-26,-90,-117,108,6,19,5,-17,-41,-92,-64,31,-72,-101,-68,-35,37,89,126,95,-10,-112,-16,121}, 150) +
                        com.pp.gossiphub.Guard.d(new byte[]{114,22,121,-63,46,10,31,31,-21,-50,-83,-64,38,-59,-30,-59,98,7,127,63,89,-126,-36,-4,-3,-71,88,113,78,-11,-109,-34,-110,55,47,47,73,-118,-52,-19,-10,-87,72,97,96,-27,-126,-21,-126,39,18,95,120,104,60,19,-70,-33,54,87,113,120,-12,-107,-3,-111,54,17,46,75,-103,-53,-19,-28,104,1,126,-59,-28,-124,-22,-127,39,52,94,122,90,50,26,-71,-34,4,-106,-14,-75,102,70,62,93,-37,-49,-67,-53,43,-54,-17,-48,103,1,72,4,-91,-120,-95,-58,-64,126,27,125,-37,-6,-97,-51,-105,48,29,52,84,-97,-47,-10,-16,110,10,65,11,-84,-103,-88,-64,13,69,98,81,34,-63,-26,-54,-98,59,12,59,93,-104,-40,-15,-34,-76}, 146),
                        com.pp.gossiphub.Guard.d(new byte[]{96,94,-81,-6,-84,-100,43,13,5,9,-14,-56,-90,-116,35,97,51,1,5,-25,-99,-99,-110,119,25,115,87,-39,-59,-79,-99,50,97,49,1,-21,-63,-21,-53,126,70,104,6,-13,-47,-85,-50,97,78,46,49,27,-2,-56,-11,-16}, 81) +
                        com.pp.gossiphub.Guard.d(new byte[]{67,-66,-113,-98,-124,111,64,106,42,-25,-50,-88,-106,36,12,98,32,-19,-14,-47,-3,-45,59,125,60,21,-28,-106,-68,-102,51,86,35,31,-1,-54,-94,-101,101,10,40,6,-29,-122,-79,-123,115,2,0,16,15,-14,-60,-4,-108,104,25,20,24,-11,-34,-12,-91,115,93,37,10,-96,-89}, 113) +
                        com.pp.gossiphub.Guard.d(new byte[]{19,17,126,40,-17,-34,-6,-34,75,67,55,18,-15,-108,-14,-105,127,93,110,62,-8,-54,-83,-116,40,101,63,21,-27,-48,-79,-63,40,82,95,37,92,-41,-52,-9,-40,37,3,101,93,-77,-108,-15,-79,122,90,34,65,-33,-53,-71,-56,84,86,32,1,-25,-125}, 32)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{104,0,97,-53,36,4,14,0,-11,-15,-35,-75,-36,92,85,42,11,-2,-58,-11,-68,114,64,51,31,-3,-114,-26,-52,68,90,44,6,-89,-10,-92,-118,102,78,102,64,-97,56,39,60,93,-92,-39,-2,-35,118,19,102,19,-75,-74,112,-113,40,58,44,76,-115,-55,-18,-55,102,2,67,3,-92,-111,96,-65,-40,14,92,125,80,-7,-98,-25,86,-59,-28,-13,18,-73,-126,-81,-55,6,76,109,125,-23,-113,-52,70,101,2,89,2,-89,-110,-33,-7,-6,-68,91,124,127,-8,-111,-18,-107,50,31,50,86,-105,15,-82,-53,31,-117,42,79,-115,-57,-32,-6,100,4,73,-52,-32,-71,-122,-67,-38,36,90,127,97,-9,-111,-40,-108,53,39,-15,16,-87,-105,-83,-54,39,74,110,111,-25,-125,-31,110}, 136) +
                        com.pp.gossiphub.Guard.d(new byte[]{-82,-54,36,-123,-22,9,-82,-122,-90,-62,9,67,100,81,-32,-71,-108,-67,-38,58,90,127,70,-9,-112,-36,-108,53,26,-15,16,-87,-117,-83,-53,12,74,111,125,-25,-127,-62,68,-58,-52,-92,-110,-104,103,29,115,91,-39,-42,-79,-103,101,21,123,83,-43,-44,-67,-100,46,-51,-22,-57,106,14,79,7,-96,-66,-92,-60,5,-127,32,121,84,-3,-102,-64,-102,63,16,55,81,-104,-44,-11,-44,113,22,97,14,-85,-120,-85,-51,2,-120,39,64,-67,-60,-27,-32,97,6,41,62,90,-111,-37,-4,-42,120,17,104,-43,-12,-107,-32,-111,54,16,46,75,-102,-53,-19,-18,-88,-26,-74,-107,104,90,98,-127,38,51,94,123,66,59,118,54,27,-4,-106,-125,-107,127,71,52,80,111,8,107,12,-83,-107,-87,-50,47,70,96,64,9}, 78) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,112,-42,55,17,25,17,-27,-41,-67,-41,47,-50,-21,-23,107,12,99,8,-95,-112,-91,-62,43,66,102,103,-33,-2,-101,-18,-101,61,62,56,81,-69,-43,-13,-12,114,23,98,-49,-18,-117,-32,-117,44,23,40,65,-127,-59,-30,-55,98,7,126,63,88,-91,28,115,-102,63,22,55,81,-104,-44,-11,-35,113,22,113,14,-85,-71,-85,-51,4,72,97,94,37,-60,-28,-54,97,7,25,62,90,-70,18,122,-103,62,36,-10,-46,85,122,114,48,-27,-37,-95,-51,92,71,43,16,-81,-121,-18,5,-94,-101,-94,-57,44,127,25,92,28,-67,-90,121,57,-34,-106,-102,-70,58,18,-79,-42,35,78,106,97,-21,-116,-26,-120,33,10,37,66,-70,-62,-25,-34,-97,56,13,-4,27,-68,-84,-72,-47,38,85,115,114,-14,-105,-8,78}, 155),
                        com.pp.gossiphub.Guard.d(new byte[]{-25,-37,52,103,51,1,-80,-120,-126,-116,121,69,41,1,-88,-32,-87,-106,119,74,50,65,-56,-2,-52,-65,-109,105,26,114,88,-40,-58,-80,-102,51,98,48,30,-22,-62,-22,-52,127,69,105,7,-9,-61,-85,-60,98,76,37,64,30,-21,-55,-77,-42,105,64,54,20,-72,-65}, 214) +
                        com.pp.gossiphub.Guard.d(new byte[]{44,19,124,43,-13,-38,-77,-41,83,91,49,1,-11,-56,-16,-64,46,110,35,2,-28,-38,-24,-56,38,98,33,14,-15,-127,-90,-83,-111,112,28,63,8,-10,-56,-77,-103,98,90,115,95,-81,-112,-69,-113,125,12,10,26,-7,-60,-66,-58,106,86,99,46,-18,-61,-44,-2,-85,125,87,47,28,-74,-67}, 30) +
                        com.pp.gossiphub.Guard.d(new byte[]{-82,-110,-5,-87,124,84,50,21,-31,-108,-12,-66,116,70,42,2,-86,-116,-83,-123,123,8,11,3,-13,-63,-81,-62,67,89,79,63,14,-17,-101,-14,-76,121,79,118,57,-30,-99,-14,-61,32,31,103,77,-86,-117,-66,-120,120,7,97,36,-51,-125,-125,-108,116,112,30,13,16,-6,-61,-2,-40,113,89,39,84,-46,-5,-15,-111,122,90,34,1,-22,-34,-96,-121,105,7}, 157)
                ));
            }
        }
        if (ivDetIcon != null) {
            applyGameLogo(ivDetIcon, g);
        }
        refreshDetailAccessState(g);
        refreshChecks();
        showGamePanel(true);
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{77,82,126,44,-53,-20,-17,104,1,110,5,-94,-111,-94,-57,21,127,24,124}, 175), com.pp.gossiphub.Guard.d(new byte[]{67,92,76,-34,72,114,23,53,-38,-13,-110,-78}, 161)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,40,89,126,98,-10,-109,-11}, 92), com.pp.gossiphub.Guard.d(new byte[]{-127,-93,72,97,12,44}, 205))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{43,77,-92,8,-89,-64,35,68,101,93,-31,-122,-105,126,85,-85,-101,-98,-104,97,68,127}, 203), com.pp.gossiphub.Guard.d(new byte[]{22,96,27,31,-28,-49,-5,-86,117,89,57}, 33))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,54,25,47,73,-85,12,-85,-52,47,72,97,89,-27,-126,-21,66,-87,-109,-113,-2,-71,125,66,41,80}, 114), com.pp.gossiphub.Guard.d(new byte[]{37,5,116,55,-13,-56,-93,-49,94,65,45,5}, 22))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-43,102,3,122,3,-92,-90,-96,-7,-43,125,26,68,26,-65,-122,-73,-48,18,84,117,92,49,24,3,7,-21,-55,-65,-125,100,77,110}, 41), com.pp.gossiphub.Guard.d(new byte[]{113,53,29,-1,-51,-79,-102,115,21,4,31,-13,-33}, 61))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-23,-62,-65,-104,99,89,32,6,-12,-57,-85,-111}, 142).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-102,56,88,49,1,-11,-44,-73,-114,99,72,63,69,-19,-58,-69,-108,111,85,44,2,-16,-61,-81,-83}, 185).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{-32,-57,-88,-127}, 135) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-125,-45,-11,-10,112,9,96,-51,-20,-115,-14,-119,46,24,38,67,-74,-61,-27,-26,96,57,43,61,91,-106,-38,-1,-25,-73,86,115,97,-13,-108,-31,-112,41,16,-19,12,-83,-126,-87,-49,0,70,99,99,34}, 214), com.pp.gossiphub.Guard.d(new byte[]{48,-14,-100,-68,-101,116,93,119,5,-16,-40,-74,-111,101,85,43,79}, 126)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,28,35,69,-122,-64,-103,-13,93,124,29,106,25,-66,-120,-74,-45,44,83,117,124,-16,-119,-47,-115,43,32,42,79,-72,7,-90,-61,61,67,100,123,-32,-72,-77,-67,-38,0,90,126,127,57,24,123}, 102), com.pp.gossiphub.Guard.d(new byte[]{16,4,-13,-21,-47,-81,-107,117,93,121,31,-10,-37,-80,-44,96,83,39,21,-95,-128,-29}, 66))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,45,84,116,117,-15,-106,-30,78,109,10,103,10,-82,-91,-89,-64,42,68,101,92,-31,-122,-86,-66,-37,26,91,124,83,56,-41,-16,-52,116,21,72,17,-73,-94,-82,-53,23,75,109,110,38,9,104}, 87), com.pp.gossiphub.Guard.d(new byte[]{-44,-44,-73,-104,123,95,55,79,-5,-35,-20,-116,107,68,45,71,-11,-60,-78,-122,44,15,110}, 150)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{50,79,34,9,-19,-35,-70,-39,119,93,61,93,-30,-59}, 29), com.pp.gossiphub.Guard.d(new byte[]{-66,-61,-74,-99,121,73,38,69,-15,-54,-82,-120,42,87,54}, 145), com.pp.gossiphub.Guard.d(new byte[]{58,71,49,27,-1,-97,-68,-101}, 21), com.pp.gossiphub.Guard.d(new byte[]{-5,-128,103,30,50,6,-32,-126,-65,-98}, 212),
                com.pp.gossiphub.Guard.d(new byte[]{70,-2,-62,-88,-127,107,81,109,3,-23,-15,-111,-82,-119}, 105), com.pp.gossiphub.Guard.d(new byte[]{-111,-71,-99,111,91,118,25,-13,-44,-6,-97,96,71,126,18,-26,-64,-30,-97,126}, 190), com.pp.gossiphub.Guard.d(new byte[]{-8,-110,116,64,50,93,-16,-44,-83,-63,108,92,100,8,-32,-58,-24,-107,112}, 215), com.pp.gossiphub.Guard.d(new byte[]{-13,-22}, 128)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{4,-29}, 119);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-29,-38}, 144).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-70,-48,-78,-122,112,31,35,1,-18,-51,-89,-59,125,69,55,73,-11,-44,-100,-114,105,80,96,45,28,-22,-34,-123,-101,121,84,61,0,-28,-64,-3}, 149) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-7,-111,117,71,51,94,-12,-50,-70,-116,35}, 214) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{95,51,84,-56,-110,-16,-48,34,74,109,75}, 54) + bDir + com.pp.gossiphub.Guard.d(new byte[]{58,28,6,65,-71,-52,-65,-109,123,20,54,17,-7,-33,-17,-55,67,99,20,40,-56,-21,-116,-77,85,3,120,66,-28,-40,-42,-86,-35,44,0,122,31,-15,-67}, 29) +
                com.pp.gossiphub.Guard.d(new byte[]{115,23,33,-43,-20,-106,-52,55}, 55) + dDir + com.pp.gossiphub.Guard.d(new byte[]{7,53}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-64,-34,62,16,56,91,-72,-99,-100,-74,66,116,11,55,-80,-111,-115,-49,40,11,108,47,-53,-3,-119,-72,66,24,99,76,-26,-64,-76,-66,-47,104,79,62,8,-74,-120,-8}, 193) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-104,-44}, 191) +
                com.pp.gossiphub.Guard.d(new byte[]{40,6,95,-59,-99,-3,-37,55,93,120,85,-78,-15,-107,-89,83,110,20,77,-82,-16,-9,-53,126,65,45,9,-90,-64,-89,-117,109,1,103,17,49,-62,-5,-102,-73,92,31,108,86,-16,-52,-70,-122,49,0,116,78,-21,-59,-63}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{-39,-70,-42,115,91,33,17,-12,-99,-68,-102,98,92,107,77}, 184) + pkg + com.pp.gossiphub.Guard.d(new byte[]{115,83,-84,-98,-76,-118,120,2,34,30,-26,-59,-24,-43,56,3,117,105}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{23,40,-60,-94,-102,-11,-113,111,91,45,88,-70,-43,-11,-47,102,8,116,23,-81,-116,-23,-88,74,126,8,55,-61,-124,-27,-42,61,13,37,5,9,-79,-45,-87,-105,118,16,82}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{-109,-57,43,65,100,68}, 200) + bDir + com.pp.gossiphub.Guard.d(new byte[]{79,12,-10,-36,-82,-98,126,102,40,5,-13,-45,-89,-44,50,108,112,73,-88,-115,-81,-101,42,4,41,1,-90,-126}, 96) + bDir + com.pp.gossiphub.Guard.d(new byte[]{14,51,55,31,-17,-39,-65,-91,105,74,50,16,-26,-101,-3,-43,49,18,107,42,-52,-8,-118,-75,77,7,52,14,-28,-42,-90,-122,94,80,77,59,27,-17,-108,-8,-39,42,9,121,17,-15,-59,-3,-97,101,67,34,77,-16,-41,-22,-99,122,82,35,111}, 33) +
                com.pp.gossiphub.Guard.d(new byte[]{74,16,98,10,-83,-117}, 17) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-103,-77,-99,127,87,34,87,-81,-13,-19,-54,45,10,42,24,-89,-117,-92,-126,35,5}, 182) + bDir + com.pp.gossiphub.Guard.d(new byte[]{69,-17,-63,-85,-125,118,11,109,69,-95,-126,-101,-102,-68,72,122,5,61,-73,-47,-65,-103,113,64,125,83,-80,-99,-16,-62,104,78,60,70,-26,-46,-86,-119,36,95,62,65,-12,-19,-53,-72,-10}, 106) +
                com.pp.gossiphub.Guard.d(new byte[]{118,108,70,-28,-119,-22,-61,83,108,0,65,-94,-4,-32,-7,-40,61,95,51,21,-18,-42,-9,-37,71,20,119,39,-40,-12,-17,-52,41,104,10,62,-56,-9,-125,-55,118,76,34,16,-28,-60,-32,-82,-113,121,93,41,91,-72,-107,-14,-79,85,103,19,46,-44,-128,-88,-124,96,78,57,75,-88,-107,-8,-54,96,70,52,78,-18,-22,-46,-79,-36,103,70,121,12,-27,-61,-80,-2}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-49,-85,-118,96,3,117,86,-79,-65,-100,-7,-72,90,110,24,39,-45,-103,-90,-100,114,64,52,20,-48,-34,-65,-119,109,89,107,72,-91,-126,-127,-91,87,99,30,36,80,-8,-44,-80,-98,105,27,120,69,-88,-102,-80,-106,100,30,62,26,-30,-63,-20,-105,118,9,60,21,-13,-64,-50}, 136) +
                com.pp.gossiphub.Guard.d(new byte[]{38,12,-18,-51,-91,-64,-55,40,13,124,89,-66,-3,-103,-93,87,106,16,92,-31,-39,-79,-99,107,73,19,27,-8,-52,-82,-108,36,10,110,77,-6,-52,-84,-1,-52,35,19,63,31,-17,-105,-71,-125,121,88,115,14,-19,-112,-69,-100,120,73,65}, 69) +
                com.pp.gossiphub.Guard.d(new byte[]{125,84,62,26,-76,-108,-128,-76,67,123,1,63,-55,-12,-123,-94,47,45}, 24)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{114,20,32,-46,-19,-107,-51,40}, 54) + dDir + com.pp.gossiphub.Guard.d(new byte[]{49,63}, 22) +
                com.pp.gossiphub.Guard.d(new byte[]{121,97,65,95,-77,-39,-4,-39,62,125,25,35,-41,-22,-112,-47,50,108,112,73,-88,-115,-120,-86,94,104,23,35,-69,-126,-21,-121,99,85,33,112,11,-18,-39,-87,-43,41,23}, 34) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-79,-65}, 150) +
                com.pp.gossiphub.Guard.d(new byte[]{54,24,-67,-25,-5,-37,57,21,51,86,-73,-112,-105,-77,69,113,16,42,-81,-116,-106,-47,41,92,47,3,-21,-124,-90,-127,105,79,31,121,51,-45,-28,-99,-72,85,114,113,78,-76,-42,-86,-104,100,15,126,86,-84,-51,-93,-29}, 95) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-56,-28,-50,112,71,96,120}, 134) + bDir + com.pp.gossiphub.Guard.d(new byte[]{63,23,112,83,-76,-34,-71,-107,121,93,110,64,-4,-117,-19}, 24) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-113,-52,-74,-100,110,94,62,38,-24,-59,-77,-109,103,20,114,86}, 160) + bDir + com.pp.gossiphub.Guard.d(new byte[]{91,-11,-37,-67,-107,124,9,71}, 116) +
                com.pp.gossiphub.Guard.d(new byte[]{10,80,-94,-54,-19,-50,47,110,8,60,-58,-7,-127,-53,112,74,32,18,26,-6,-30,-84,-119,127,95,43,85,-74,-24,-12,-43,52,17,51,31,-82,-128,-83,-115,42,11,108,35,-57,-15,-123,-68,70,14,51,55,31,-17,-39,-65,-91,105,74,50,16,-26,-101,-3,-48,49,23}, 81) + bDir + com.pp.gossiphub.Guard.d(new byte[]{119,4,-2,-44,-90,-106,118,110,32,29,-21,-53,-65,-60,45,9,122,89,-87,-63,-95,-107,45,79,53,51,18,-67,-64,-89,-38,109,74,34,19,-97}, 88) +
                com.pp.gossiphub.Guard.d(new byte[]{-13,-25,-53,97,4,97,70,-59,-31,-21,-97,-94,88,20,60,16,-12,-46,-91,-41,52,110,114,87,-74,-113,-83,-99,44,6,43,15,-88,-123,-30,-95,69,119,3,62,-60,-80,-40,-76,-112,126,73,118,86,-75,-106,-14}, 168) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-123,-81,-127,107,67,54,75,-92,-126,-13,-34,-48,122,88,42,84,-12,-52,-76,-101,54,73,40,83,-26,-61,-91,-118,4}, 170) +
                com.pp.gossiphub.Guard.d(new byte[]{-61,-90,-116,108,2,102,34,62,-35,-10,-119,-85,69,118,19,80,-100}, 166)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{123,22}, 86), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{55,-61,-30,-11,-50}, 114)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{29,63,-34,-9,-114,-86,70,119,28}, 95))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-110,49,86,-73,-50,-22,-21,107,12,100,-56,-25,-128,-23,-124,36,47,33,70,80,-2,-101,-30,-101,60,44,56,81,-112,-43,-14,-39,-78,81,118,87,-18,-117,-25,-117,44,27,-23}, 178), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-111,-93,-114,120,72,108,9,-21,-54,-93,-126,98,5,49,19,-93}, 177))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{31,41,-40,-2,-122,-70,66,121,10,47}, 77))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-66,-59,-29,-28,98,7,109,-1,30,-69,-116,-69,-36,38,88,113,78,-11,-109,-34,-110,55,47,47,73,-122,-52,-19,-38,-87,72,97,94,-27,-126,-24,-126,39,18,-98,-2,29,-70,-76,-70,-33,14,87,112,93,52,-45,-12,-26,112,8,73,13,-86,-123,106,-119,46,52,38,67,-82,-61,-27,-26,96,57,22,-3,28,-67,-81,-71,-34,39,86,114,117,-13,-108,-7}, 200), com.pp.gossiphub.Guard.d(new byte[]{119,34,20,-28,-128,-51,-69,-114,104,84,40,28,-4,-106,-10,-71,117,70,60,18,-8,-113,-87,-116,97,78,106,7,-25,-48}, 36))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{98,4,53,-53,-23,-124,-83,80,116}, 44))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,86,15,-88,-70,-84,-52,13,-119,40,65,-86,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-17,121,30,81,22,-77,-98,115,-110,55,24,47,72,-78,-52,-19,-62,-88}, 146), com.pp.gossiphub.Guard.d(new byte[]{-52,-50,-32,-67,-97,126,87,46,10,-71,-34,-72,-125,123,80,115,11,-12,-60,-17,12,-115,-72,107,30,-24,-40,-25,-92,100,71,40,23,-15,-128,-39,-73,-113,111,79}, 130))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{125,29,46,-41,-18,-125,-88}, 51))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-20,122,30,95,23,-80,-101,-76,-43,13,81,118,80,46,-51,-22,-20,106,15,96,7,-96,-99,-92,-60,15,65,102,64,30,-69,-114,123,-102,63,20,55,80,-85,20,-77,-44,30,80,105,123,-19,-118,-25,-118,47,22,39,64,-75,4,-93,-60,18,64,25,116,29,-69,-68,-70,-33,48,-105,54,83,-127,-45,-12,-63,112,9,112,-51,-20,-115,-30,-119,47,32,38,67,-125}, 61), com.pp.gossiphub.Guard.d(new byte[]{-1,-74,-101,112,20,55,19,-27,-47,-17,-120,98,64,47,15,-5,-120,-87,-119,113,4,37,13,-12,-50,-37,-2,-43,115,75,63,23,-72,-48,-73,-104,113,19,61,31,-13,-54,-18,-117,101,89,57,29,-95}, 184))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-49,126,26,93,27,-68,-90,120,-105,48,31,52,85,-84,-47,-10,-33,110,11,98,11,-84,-106,-88,-63,48,69,98,75,34,-63,-26,-7,-98,59,3,59,92,-79,24,127}, 65) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-38,-56,-87,-111,36,83,39,19,-19,-10,-51,-82,-107,116,84,121,10,-14,-57,-96,-99,97,87,53}, 136))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{13,50,25,12,-22,-40,-79,-44,120,80,54,88,-27,-64}, 34), com.pp.gossiphub.Guard.d(new byte[]{6,59,30,-11,-47,-95,-114,45,89,34,54,16,-78,-49,-82}, 41), com.pp.gossiphub.Guard.d(new byte[]{16,45,31,-11,-43,-11,-118,109}, 63), com.pp.gossiphub.Guard.d(new byte[]{24,37,0,-69,-47,-69,-97,63,92,59}, 55),
            com.pp.gossiphub.Guard.d(new byte[]{2,58,14,-28,-51,-89,-107,41,71,45,13,-83,-46,-75}, 45), com.pp.gossiphub.Guard.d(new byte[]{20,62,24,-20,-42,-7,-108,112,81,125,26,-29,-38,-31,-113,101,69,101,26,-3}, 59), com.pp.gossiphub.Guard.d(new byte[]{69,-19,-55,-77,-121,42,69,39,0,-82,-63,-49,-15,-97,117,85,117,10,-19}, 106)
        };
        for (String sp : suPaths) {
            try {
                if (new java.io.File(sp).exists()) return sp;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{42,3,-8,-39,-96,-104,111,71,55,6,-20,-48}, 77)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,35,43,76,-114,8,-89,-64,26,68,100,99,-31,-122,-115,-66,-37,3,91,124,70,56,-41,-16,-39,116,20,95,17,-74,-128,-82,-53,32,75,108,80,-24,-127,-8,-123,34,19,-30,1,-90,-118,-34,-5,-52,123,28,125,24,-80,-79,117,51,-4,-63,-94,-103,127,14,5,13,-7,-56,-90,-102,39,-58,-29,-42,99,4,127,0,89,-103,-35,-6,-61,122,30,95,23,-80,-99,-76,-44,31,81,118,87,46,-51,-22,-18,106,14,69,7,-96,-118,-92,-59,60,65,102,74,30,-70,-79,-69,-36,6,88,113,73,-11,-110,-2,82,113,22,106,14,-85,-110,-85,-52,28,72,97,66,-27,-125,-60,66,97,6,6,62,91,-80,-37,-3,-2}, 110), com.pp.gossiphub.Guard.d(new byte[]{-3,-71,-103,105,65,41,20,-29,-123,-125,-116,113,82,41,47,94,-43,-35,-87,-104,118,74,119,26,-4,-41,-74,-100,98,85,111,26,-30,-116,-66,-124,101,71,36,13,-91,-26,-94,-116,33,102,86,38}, 173))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,58,85,115,126,-14,-105,-1,-113,40,19,44,77,-94,9,-88,-63,45,69,98,92,-30,-121,-43,-65,-39,16,92,125,66,57,-40,-15,-27,-75,84,117,83,-15,-106,-16,-114,43,1,43,76,-73,-56,-31,-31,101,2,123,-62,-31,-122,-113,-66,-37,35,91,124,65,-8,-112,-47,-107,50,44,-14,-39,66,64,33,25,-91}, 88), com.pp.gossiphub.Guard.d(new byte[]{-62,-2,-48,-3,-70,114,66,121,94,-73,-14,-80,-126,122,81,52,80,-35,-53,-66,-119,127,10,97,58,-24,-55,-79,-51}, 128))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{99,63,0,-6,-115,44,77,-113,-55,-17,-22,102,3,107,3,-92,-97,-96,-7,-21,125,27,86,26,-65,-128,-73,-47,18,84,117,74,49,-48,-23,-56,109,10,116,10,-82,-73,-89,-63,2,-124,35,69,-90,0,-33,-8,-24,124,28,87,25,-66,-123,-74,-45,43,83,116,100,-16,-120,-55,-115,42,44,-22,9,-82,-94,-90,-61,27,67,101,106,32,-1,-104,-19,-100,61,5,57,94,-81,-42,-14,-13,115,20,78,-48,-17,-120,-12,-116,45,6,41,79,-128,28,79}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{86,114,83,61,18,-79,-42,39,78,107,83,-21,-116,-45,-120,32,33,-27,-61,76,82,36,14,95,-50,-47,-67,-126,58,126,57,26,-13,-58,-12,-96,119,69,36,6,-32,-54,-65,-52,42,-55,-18,-8,102,3,123,3,-92,-117,-96,-8,-7,-67,92,125,127,-7,-98,-56,-106,50,63,-13,18,-73,-120,-81,-56,51,76,109,109,-23,-114,-17,75,101,2,68,2,-89,-120,31,-66,-37,48,91,124,81,-8,-112,-37,-107,50,20,-3,17,-74,-121,-82,-53,40,75,109,104,-24,-127,-18,69,100,5,94,1,-90,-96,-34,-5,-46,123,29,94,24,-79,-79,-75,-46,33,-110,49,86,-87,-50,-21,-45,107,12,97,8,-94,-126,79}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-2,91,-76,-108,-128,-108,99,74,58,77,-56,-50,-68,-128,107,66,102,67,-92,-30,-90,-63,73,91,30,117,46,-12,-43,-83,-47,48,22,-75,-46,9,82,119,78,-17,-120,-25,-116,44,43,41,78,-81,6,-89,-28,23,-126,33,70,104,-2,-102,-37,-101,60,23,-8,23,-80,-108,-76,-44,21,81,118,112,-18,-117,-14,71,-86,-24,-84,-57,79,97,100,-125,36,50,-32,-101,-101,107,85,56,31,-71,-15,-109,-42,-11,-110,-42,-110,55,47,47,73,-122,12,-85,-52,57,72,97,89,-27,-126,-5,-126,38,39,95,120,98,60,-37,-4,-64,120,17,122,21,-77,-76,-78,-44,52,-91}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{88,112,95,59,20,-77,-44,57,80,105,74,-19,-117,-54,-118,47,0,-25,6,-93,-95,-93,-59,12,64,25,113,29,-70,-123,-70,-33,13,87,112,75,-12,-107,-37,-111,54,7,46,74,-127,-53,-20,-10,104,0,65,-59,67,70,47,18,-96,-93,-125,-3,-56,43,10,121,-104,49,37,-11,-79,125,87,35,23,-10,-114,-15,-47,43,25,121,88,-89,70,99,84,-29,-124,-1,-128,-39,8,93,123,122,-6,-97,-16,-105,51,17}, 184),
                com.pp.gossiphub.Guard.d(new byte[]{-110,-80,-111,105,28,22,21,-3,-35,-9,20,-107,-96,115,67,-68,-60,-82,-98,45,77,62,30,-26,-120,-75,-125,118,65,55,88,-117}, 192) +
                com.pp.gossiphub.Guard.d(new byte[]{75,-73,-104,-125,-105,101,20,116,61,-31,-43,-95,-50,93,64,42,19,-87,-17,-90,-117,96,87,99,49,-28,-44,-53,-73,-109,123,72,125,89,-7,-39,-78,-43,96,70,32,31,-80,-64,-88,-117,44,74,63,29,-25,-118,-86,-118,99,74,44,65,-81,-65,-51,-86,-107,111,89,49,88,-10,-43,-74,-101,102,92,37,94,-123}, 122) +
                com.pp.gossiphub.Guard.d(new byte[]{-10,-51,34,117,33,47,94,-70,-18,-66,-119,124,76,119,50,-16,-62,-70,-111,116,16,105,78,-52,-56,-21,-93,77,8,111,52,-22,-53,-73,-53,38,0,93,59,17,-13,-52,-6,-115,119,23,33,28,-28,-42,-14,-107,113,91,47,65,-84,-22,-82,-55,65,99,102,67,-92,-25,-89,-105,105,124,91,125,53,-33,-108,-45}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{-5,-55,38,110,33,6,-14,-127,-121,-70,-109,110,28,103,71,-71,-116,-25,-58,53,18,115,55,-1,-43,-67,-119,116,12,119,87,-87,-101,-9,-42,37,77,45,66,-17,-59,-56,-2,-100,127,88,53,12,-10,-61,-8}, 200)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-87,-48,-24,-29,109,10,84,10,-82,-91,-89,-64,42,68,101,92,-31,-122,-96,-66,-37,34,91,124,65,34,23,4,26,-5,-57,-14,17,-74,-123,-82,-54,1,75,108,89,-24,-127,-2,-123,35,46,34,71,-92,-1,-103,-36,-100,61,30}, 211), com.pp.gossiphub.Guard.d(new byte[]{-44,-46,-92,-112,118,81,123,64,45,-15,-46,-88,-37,72,92,57,19,-17}, 135))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-41,110,10,65,11,-84,-74,-88,-64,11,69,98,76,-30,-121,-2,-65,-40,2,92,125,68,-7,-98,-17,76,-75,-26,-68,-99,101,16,-81,-56,39,76,109,84,-23,-114,-44,-122,34,59,35,68,-65,0,-33,-8,-46,124,29,100,25,-65,-88,-74,-45,60,83,116,78,48,7,24,61,-28,-60,-92,-116,79,70,33,4,-87,67,100,69,-32,-72,-71,125,46,-12,-43,-83,-40,88,120,117,-108,53,39,49,86,-65,-50,-22,-19,107,12,97,-63}, 49), com.pp.gossiphub.Guard.d(new byte[]{-117,-125,119,65,33,0,-88,-111,-126,-128,97,89,108,25,-17,-40,-67,-114,116,64,32,67,-86,-60,-82,-66,-100,113,89,123,40,-10,-41,-93,-42,124,90,115,36,-63,-40,-96,-128,104,107,42,13,-24,-127}, 216)));
        tvLog.setTextColor(hasRoot ? 0xFF0F172A : 0xFFDC2626);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{85,115,84,60,17,0,3,-17,-44,-20,-84,107,68,45,20,-90,69,98,91,-30,-122,-57,-65,-40,2,92,125,69,-7,-98,-43,-106,51,12,-13,18,-73,-90,-81,-55,12,76,109,88,-23,-113,-58,-122,35,12}, 181), com.pp.gossiphub.Guard.d(new byte[]{39,27,116,60,-30,-44,-66,-49,94,65,45,18,-86,-18,-87,-118,99,86,100,48,-25,-43,-76,-74,-112,122,79}, 22))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-120,97,66,43,7,-17,-121,-87,-119,98,87,43,10,-26,-113,-80,-77,-97,100,18,60,27,-12,-35,-92}, 115);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{83,35,2,-21,-2,-39,-72,-58}, 35) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{54,-23,-59,-70,-62,70,65,82,59,14,-68,91,124,83,-8,-111,-24,-107,50,32,50,86,-113,-49,-24,-45,-84,75,108,70,-24,-127,-8,-123,35,60,34,71,-88,-1,-104,-30}, 102), com.pp.gossiphub.Guard.d(new byte[]{-14,-83,-127,-122,62,122,61,22,-1,-54,-8,-106,102,69,116,29,-3,-59,-16,-119,97,88,34,15}, 162)));
            }
        });

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{106,14,96,-55,38,119,33,16,-25,-43,-32,-101,-101,107,85,56,31,-71,-98,-9,-73,113,20,26,54,-79,-104,-99,-127,98,88,98}, 138), com.pp.gossiphub.Guard.d(new byte[]{10,121,86,-57,-47,-96,-105,101,16,11,11,-5,-59,-88,-113,41,14,103,39,-31,-124,-118,-90,33,8,109,49,18,-24,-110}, 56))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> {
            if (!hasRoot) {
                tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-38,-69,-121,50,-47,-10,-22,110,10,65,11,-84,-122,-88,-63,56,69,98,118,-30,-122,-51,-65,-40,37,92,124,125,-7,-98,-17,86,117,18,121,18,-73,-114,-81,-56,30,76,108,117,-23,-114,-7,70,101,2,108,2,-89,-98,-33,-7,-30,124,29,114,25,-66,-120,119,85,-62,-29,-70,-98,126,74,9,12,-21,-54,-25,9,-82,-125,-90,-62,3,-125,-112,-114,111,107,30,-67,-38,30,90,127,80,55,-42,-13,-31,115,20,97,16,-88,-87,109,-116,45,6,41,79,-118,-58,-29,-53,99,4,109,0,89,-89,-35,-6,-59,122,31,104,-41,-10,-109,-63,-109,52,1,48,72,-113,-51,-22,-61,106,12,108}, 150), com.pp.gossiphub.Guard.d(new byte[]{1,29,-2,-60,-17,-113,110,79,46,25,-6,-120,-75,-125,116,81,42,16,-28,-60,-98,-2,-72,114,90,56,21,-3,-105,-124,-102,123,71,114,24,-2,-113,-104,-67,100,68,36,12,-49,-58,-95,-124,42}, 83)));
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-40,-71,-127,52,-45,-12,-37,112,8,67,13,-86,-101,-86,-50,23,71,97,110,-28,-123,-34,-127,38,55,-97}, 152), com.pp.gossiphub.Guard.d(new byte[]{50,16,-15,-55,-4,-102,121,90,61,4,-27,-107,-90,-106,99,68,57,29,-21,-55,-19}, 96))));
                return;
            }
            runIdentityResetTool(tvLog, btnRunReset);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,122,21,-78,-101,-78,-42,29,79,104,74,44,-53,-20,-4,104,1,118,5,-93,-94,-94,-57,40}, 152), com.pp.gossiphub.Guard.d(new byte[]{118,56,28,-31,-44}, 53)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(9), dp(12), dp(9));

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnRunReset);
        box.addView(space(7));
        box.addView(btnClose);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        btnClose.setOnClickListener(v -> dlg.dismiss());
        dlg.show();
    }

    private void runIdentityResetTool(final TextView tvLog, final Button btnRun) {
        btnRun.setEnabled(false);
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-25,-106,51,11,51,84,-87,-48,-24,-23,109,10,84,-54,-23,-114,-2,-122,35,62,35,69,-116,-64,-103,-59,-99,59,60,-12,-41,54}, 25), com.pp.gossiphub.Guard.d(new byte[]{6,22,-31,-44,-92,-101,103,67,43,75,-61,-19,-69,-55,40,11}, 84)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-1,-57,-90,-114,104,66,100,17,-19,-50,-76,-1,-99,113,89,58,20,-20,-56,-7,-40,59}, 107));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{75,-16,-37,-78,-108,-102,115,18,62,18,-12,-106,-85,-126}, 100), com.pp.gossiphub.Guard.d(new byte[]{19,40,3,-22,-52,-78,-101,58,76,49,27,-1,-97,-68,-101}, 60), com.pp.gossiphub.Guard.d(new byte[]{124,1,-13,-39,-95,-63,126,89}, 83), com.pp.gossiphub.Guard.d(new byte[]{-101,-96,-121,62,82,38,0,-94,-33,-66}, 180),
                com.pp.gossiphub.Guard.d(new byte[]{18,42,30,-12,-35,-73,-123,57,87,61,29,-67,-62,-91}, 61), com.pp.gossiphub.Guard.d(new byte[]{-71,-47,-75,-121,115,30,49,11,-20,-126,-89,-104,127,6,42,14,-24,-118,-73,-106}, 150), com.pp.gossiphub.Guard.d(new byte[]{56,82,52,0,-14,-99,-80,-108,109,1,44,28,-92,-56,-96,-122,40,85,48}, 23), com.pp.gossiphub.Guard.d(new byte[]{96,71}, 19)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-12,-45}, 135);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-1,-34}, 140).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-87,-122,101,9,43,0,-10,-60,-89,-122,97,114,91,46,82,-4,-43,-86,-117,126,70,61,21,-31,-48,-66,-126}, 202);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{118,66,-93,-56}, 83), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{-40,-20,-127,-40,35}, 136) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{49,63}, 22) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-109,-94,75,114,22,76,-73}, 183) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{17,95}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-24,-101,-76,66,108,16,90,-95}, 142) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{112,124}, 87) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-48,-4,-99,117,75,59,18,-69,-58,-96,-100,98,17,114,75,-34,-26,-117,-55,42,23,103,3,-29,-45,-21,-115,119,77,44,127,76,-93,-102,-22,-16}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{-72,-118,38,70,40,6,-29,-45,-32,-3,-38,77,119,28,88,-71,-122,-8,-110,112,66,124,28,-28,-36,-93,-50,63,18,109,91,-125}, 200) +
                com.pp.gossiphub.Guard.d(new byte[]{61,3,-83,-127,-71,-116,41,10,104,21,-31,-57,-94,-112,101,15,126,48,25,-18,-44,-77,-99,55,83,55,1,-11,-100,-10,-95,91,104,108,77,-82,-124,-71,-99,103,85,39,2,-31,-116,-89,-116,117,115,95,41,25,-1,-107,-23,-41,86,88,49,6,-4,-37,-75,-33,107,79,57,13,-92,-114,-103,-93,64,4,101,86,-67,-115,-91,-123,-119,49,83,41,23,-10,-77}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-63,-96,-118,110,0,24,5,50,-41,-26,-6,-70,116,82,55,7,-15,-41,-14,-106,113,66,43,77,-24,-54,-66,-120,40,1,102,74,-59,-51,-90,-109,111,118,90,114,24,-6,-50,-72,-33,29}, 164) +
                com.pp.gossiphub.Guard.d(new byte[]{-3,-97,-91,65,117,27,75,-78,-101,-73,-109,101,81,96,10,-20,-40,-86,-59,106,71,42,72,-30,-53,-84,-123,109,69,17,63,19,-8,-55,-75,-112,124,25,49,24,-25,-100,-95,-103,113,93,43,9,-45,-37,-72,-116,110,84,105,4,-32,-54,-90,-66,115,122,74,41,21,-11,-35,-86,-42,111,91,57,83,-103}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{90,52,81,-53,-113,-29,-117,44,9,110,40,-52,-8,-98,-88,72,1,98,60,-69,-65,-54,-75,-103,117,48}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{82,-79,-61,-86,-118,45,1,34,74,-85,-37,-24,-70,45,74,34,15,-28,-99,-29,-4,-100,120,82,62,38,-13,-46,-81,-87,54,104,12,79,-51,-123,-16,-79,37,112,20,85,-43,-115,-23,-71,53,7,12,36,-41,-64,-1,-103,-45,57,26,123,92,-42,-14,-118,-84,94,126,115,80,-67,-112,-30,-120,110,92,102,6,-14,-54,-87,-60,127,94,97,20,13,-21,-40,-42}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{65,-96,-2,-45,-3,-102,116,72,58,29,-70,-59,-95,-101,99,18,50,31,-30,-128,-86,-125,100,77,37,13,-87,-57,-85,-128,113,77,40,4,81,-7,-48,-81,-37,36,22,60,18,-32,-102,-70,-122,126,93,112,93,-80,-117,-3,-31}, 97) +
                com.pp.gossiphub.Guard.d(new byte[]{114,81,-11,-52,-90,-126,44,9,17,38,-61,-6,-26,-73,107,87,35,21,-27,-5,-98,-100,-104,59,115,29,88,-70,-120,-11,-48,93,119,6,47,-50,-22,-17,-26}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{13,-21,-43,-96,-18}, 104) +
                com.pp.gossiphub.Guard.d(new byte[]{79,-82,-56,-81,-125,101,9,111,60,-49,-21,-126,-84,95,1,1,59,94,-44,-8,-5,-100,112,84,50,86,-5,-37,-89,-46,97,66,42,29,-24,-62,-65,-54,112,77,51,65,-113}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{37,11,-117}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{79,127,17,68,-68,-97,-79,-112,96,67,32,30,-32,-113,-68,-126,34,73,63,0,-28,-61,-24,-109,97,81,49,8,-17,-15,-112,-82,-104,112,26,107,70,-72,-46,-80,-126,60,92,36,28,-29,-121,-57}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{123,20,39,-52,-32,-2,-59,46,68,94,42,28,-77,-56,-93,-118,108,82,59,90,-31,-64,-73,-125,99,0,126,66,-1,-50,-66,-99,97,73,33,22,-37,-48,-79,-128,105,123,16,37,17,-9,-99,-45}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{-68,-110,51,105,113,93,-23,-114,-17,-56,88,121,8,33,-61,-124,-27,-71,35,4,103,64,24,-20,-40,-84,-37,55,72,120,85,-26,-44,-73,-104,115,86,53,82,-46,-113,-24,-69,65,110,20,69,-92,-123,-26,-57,81,114,1,22,58,-65,-100,-23,-60,54,92,50,0,-70,-38,-90,-98,125,11,111,26,-27,-55,-91,-32}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{-10,-43,103,86,54,81,-67,-58,-18,-49,35,15,26,34,-49,-120,-75,-54,114,66,46,20,-27,-94,-30,-1,-89,69,102,123,37,-67,-22,-9,-37,101,83,61,5,-22,-109,-111,-50,47,100,12,63,-40,-18,-128,-68,95,0,110,66,95,-68,-103,-113,-88,91,112,28,85,-74,-121,-22,-36,118,84,38,64,-32,-40,-96,-121,42,85,52,71,-14,-41,-79,-122,8}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-41,115,86,60,28,-78,-109,-117,-96,69,112,108,57,-27,-35,-87,-109,99,65,100,19,-25,-45,-19,-66,-114,109,28,8,41,-40,-15,-109,-42,56,10,115,86,-33,-11,-104,-79,69,105,19,72,-125}, 216) +
                com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-73,-101,60,96,122,84,-10,-105,-12,-47,71,119,25,83,-80,-14,-18,-53,42,11,17,73,-86,-125,-107,-95,79,1,98,76,-20,-6,-98,-17,-55,59,103,121,74,-87,-103,-79,-111,101,29,63,5,-29,-62,-10,-52,127,66,44,6,-115}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-109,-102,106,73,53,21,-3,-54,-8,-121,99,65,116,0,-9,-46,-91,-99,107,13,45,5,-18,-37,-89,-114,98,122,45,7,-94,-125,-28,-111,-69,74,99,19,63,-63,-102,-9,-60,43,27,55,23,-25,-97,-95,-101,97,64,65}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{93,-68,-34,-71,-111,119,23,116,46,-37,-8,-113,-47,69,95,42,12,-8,-50,-82,-55,105,73,34,23,-21,-54,-90,-66,105,123,30,112,66,-69,-98,-105,-67,64,105,29,49,-53,-112,-37}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{39,13,-13,-6,-76}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{-86,-119,-83,-124,110,74,100,68,-39,-24,-114,-103,-79,64,28,20,20,-71,-7,-71,-110,103,91,58,22,-79,-120,-28,-62,45,73,37,25,-4,-38,-94,-58,85,72,34,27,-95,-25,-34,-77,-104,111,27,51,10,-72,-60,-65,-110,122,86,54,81,-1,-38,-70,-51,120,68,37,78,-126}, 138) +
                com.pp.gossiphub.Guard.d(new byte[]{-78,-102,24}, 212) +
                com.pp.gossiphub.Guard.d(new byte[]{121,88,50,22,-72,-112,-110,-70,90,118,13,35,-43,-4,-117,-71,43,33}, 28);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-86,-59}, 135), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{22,32,-61,-118,-17}, 83)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{49,-31,-64,-66,-126,53,14}, 116)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-18,-114,-102,-95,79,121,8,63,-51}, 130));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{55,-31,-48,-89,-107,32,91,91,43,21,-8,-33,-7,-34,55,119,49,84,-38,-10,-15,-40,93,65,34,24,-94}, 101)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{101,57,26,-32,-109,-77,-110,115,74,61,30,-84,-51,-85,-128,100,66,34,69,-84,-60,-80,-128,110,107,30,14,41,-69,-54,-68,-118,122,95,38,7,-6,-35,-65,-39}, 55) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,7,46,75,-88,-53,-19,-24,104,1,110,-59,-28,-123,-29,-127,38,32,94,123,81,-5,-100,-25,-104,49,49,53,82,-85,29,-79,-42,10,78,106,97,-21,-116,-26,-120,33,24,37,66,-94,2,-95,-58,-7,126,27,91,27,-68,-104,-72,-47,41,-107,52,85,-86,-47,-9,-24,110,11,83,-53,-22,-113,-15,-121,33,58,36,68,-123,-63,-26,-60,-98,58,59,-6,-38,73,84,54,15,-75,-13,-78,-97,116,67,111,-114,43,20,43,76,-73,-56,-31,-31,101,2,107,-49,-31,-122,-71,-66,-37,21,91,124,102,56,-41,-16,-32,116,21,98,17,-73,-88,110,-115,42,60,42,78,-113,-57,-32,-53,-92,67,100,119,-32,-72,-65,-67,-38,41,90,126,121,-9,-112,-3}, 113),
                            com.pp.gossiphub.Guard.d(new byte[]{-49,-38,-94,-107,109,4,10,38,-14,-128,-34,-82,-115,112,82,63,29,-71,-105,-123,-100,115,93,114,30,-27,-37,-18,-67,96,74,51,73,-49,-58,-85,-128,119,3,100,65,-20,-2,-53,-77,-97,115,26,62,25,-6,-45}, 137))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-25,-106,50,53,51,84,-114,16,-81,-56,39,76,109,84,-23,-114,-9,-122,35,10,35,68,-66,-64,-103,-24,-99,58,19,-6,25,-66,-111,-74,-45,43,83,116,89,48,-49,-24,-63,108,13,116,-55,-24,-127,-12,-123,34,52,-30,1,-90,-71,-34,-6,-5,123,28,79,24,-80,-73,-75,-46,59}, 25), com.pp.gossiphub.Guard.d(new byte[]{105,63,13,-27,-34,-23,-70,104,73,49,68,-13,-57,-77,-115,-106,109,78,53,20,-12,-103,-2,-41,100,80,32,1,-21}, 46))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-124,-108,115,2,40,19,95,-3,-56,-82,-119,127,87,44,27,-17,-107,-95,-99,118,84,34,79,-29,-52,-91,-123,126,76,38,6,-24,-58,-95,-51,34,113,44,58,31,-18,-39,-5,-103,113,93,52,29,-75,-42,-78,-111,122,16,60,1,-30,-62,-27}, 197) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{3,65,-18,-6,-55,-3,-119,107,94,56,12,-14,-106,-68,-121,51,64,52,1,-6,-57,-65,-119,111,10,61,7,-89,-59,-86,-118,119,75,47,21,26,-66,-56,-81,-110,116,94,120,39,-58,-107,-104,-69,66,31}, 66);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{107,33,20,-94,-58,-95,-78,-101,61,27}, 37) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-21,-53,44,9,45,9,-31,-52,-86,-122,34,84,48,59,31,-23,-39,-88,-38,120,74,50,86,-25,-47,-78,-106,104,17}, 204);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,122,1,-90,-95,-34,-5,-52,123,29,84,24,-79,-101,-75,-46,45,82,119,64,47,-50,-21,-62,107,13,78,8,-95,-95,-91,-62,43,66,103,127,31,-71,-70,-68,-35,50,89,127,112,-10,-109,-4,-109,53,60,48,73,-74,13,-84,-51,16,73,110,89,-26,-125,-10,-125,37,32}, 132), com.pp.gossiphub.Guard.d(new byte[]{102,49,1,-28,-44,-94,-49,67,76,37,5,-2,-52,-90,-122,104,70,33,67,-61,-62,-76,-74,-120,120}, 53))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-105,-123,100,19,59,2,-80,-52,-69,-97,126,78,36,29,-28,-34,-26,-112,106,71,39,19,-96,-14,-33,-76,-110,111,95,55,25,-7,-43,-80,-38,51,98,61,21,-18,-35,-88,-52,104,66,44,11,-20,-122,-89,-123,96,73,97,19,16,-15,-45,-14}, 214) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{16,12,-6,-58,-15,-79,127,94}, 85), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-64,-19,-123,-82,72,124,8,52,-36,-124,-106,-78,69,97,107,27}, 141)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{-103,-109,98,20,6,2,-11,-47,-69,-117,45,126,46,11,-19,-47,-26}, 215));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{72,-89,-122,39,122,-105,2,97,64,9}, 104) + newVer + com.pp.gossiphub.Guard.d(new byte[]{86,-67,-10,-90,-101,125,84,111}, 118) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-10,23,-108,-111,114,63,-11,-40,-18,-67,109,95,41,1}, 214) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{49,19}, 17) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-19,-79,-103,99,17,38,84,-35,-41,-90,-48,102,64,109,56,-29,-61,-70,-56,82,86,33,5,-9,-57}, 186)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{27,23,-31,-47,-96,-122,49,87,46,3,-24,-33,-25,-54,96,69,55,20,-22,-46,-90,-113,100,78,75,45,93,-70,-101,-87,-100,123,66,36,28,-32,-54,-14,-124,96,75,47,25,-23,-40,-22,-128,102,68,42,16,-32,-58,-90,-49}, 87));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{19,-38,-41,-44,-75,-6,-74,-123,49,119,46,3,-24,-106,-21}, 25)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-8,-101,-105,-105,115,71}, 138), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{102,24,-9,-7,-87,-116,115,125,32,16,20,-79,-19,-116,-92,86,113,8,40,-64,-124,-6,-110,98,90}, 73);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{120,52,13,-9,-44,-72,-105,113}, 60)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-37,-40,-90,-116,52,102,0,61}, 152)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,92,-4,-99,-28,-103,62,62,54,83,-68,-45,-12,-61,112,8,69,13,-86,-118,106,-119,46,21,38,67,-69,-61,-28,-29,96,57,43,-3,28,-67,-112,-71,-34,41,86,115,103,-13,-107,-50,-112,41,16,-19,12,-83,-123,-87,-50,57,70,98,123,-29,-124,-23,-128,-39,33}, 191), com.pp.gossiphub.Guard.d(new byte[]{-62,-54,-77,-115,110,78,33,59,94,-56,-18,-105,-38,108,86,54,0,-12,-35,-65,-109,115,92,42}, 134))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{38,-59,-108,-97,-70,65,16,26,30,-23,-51,-65,-113,41,125,21,42}, 118), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{11,8,-10,-52,-95,-121,35,1,15,47,27,-13,-100,-78,-108,57,123,63,4,-6,-39,-74,-35,83,66,32,25,-2,-55,-71,-54,125,71,103,2,-22,-45,-83,-114,110,65,91,100,119}, 72) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{108,33,29,-27,-50,-82,-56}, 47)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{1,64,-79,80,105,92,-19,-118,-12,-118,47,42,39,64,-112,4,-93,-60,20,64,25,116,29,-70,-124,122,-103,62,14,54,82,-117,-45,-11,-10,112,9,85,13,-85,-84,107,73,104,1,106,5,-93,-82,-94,-57,48,127,24,99,28,-67,-77,-71,-34,11,86,115,74,-13,-108,-31,-112,40,41,-19,12,-83,-128,-87,-49,0,70,99,92,-29,-123,-52,-128,-39,1,-99,60,93,-113,-39,-2,-57,118,18,83,-45,-14,-105,-41,-113,40,5,44,77,-78,-55,-17,-22,102,3,91,3,-92,-109,96,-65,-40,8,92,125,74,-7,-97,-42,-106,51,28}, 83), com.pp.gossiphub.Guard.d(new byte[]{127,126,75,-33,-5,-124,-57,101,74,52,10,-25,-59,-31,-1,-82,124,79,47,31,-71,-47,-71,-42,119,70,60,5,-30,-43,-67,-50,121,67,107,3,-25,-37,-77,-121,105,72}, 45))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{120,53,9,-31,-105,-125,-89,88}, 59)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-22,-126,-91,34,108,37,49,11}, 165) : com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-121,119,80,99,47,-28,-50,-54}, 168);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,121,20,-75,-102,-79,-41,2,78,107,75,43,-54,-17,-3,103,0,117,4,-91,-122,-95,-57,-8,-66,93,122,100,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-59}, 151), com.pp.gossiphub.Guard.d(new byte[]{-100,-122,118,5,48,12,-94,-30,-84,-80,-115,120}, 200)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,59,79,105,96,-20,-115,-8,-119,47,44,38,67,-101,-61,-28,-34,96,57,60,-3,28,-67,-108,-71,-33,16,86,115,92,-13,-107,-48}, 82), com.pp.gossiphub.Guard.d(new byte[]{-43,-34,-66,-111,123,14,0,9,-27,-33}, 147));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,69,-19,-117,-58,-118,47,26,39,65,-114,-60,-27,-3,97,6,0,62,91,-98,27,-70,-33,54,87,113,114,-12,-107,-6,-111,55,46,-18,13,-86,-121,-86,-49,32,71,97,104,-28,-123,-27,65,96,57,7,61,91,-124,-38,-2,-1,119,16,78,20,-76,-75}, 176), com.pp.gossiphub.Guard.d(new byte[]{116,61,31,-18,-38,-92,-126,108,10,4,13,-23,-45,-27,-85,69,100}, 50))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-52,-34,-83,-119,67,92,59,20,-3,-24,-65,-111}, 160), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{86,44,22,-32,-44,-42,-79,-109}, 36), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-111,14,34,-16,-86,96,76,46,7,-17,-51}, 115), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-127,-117,104,72,46,14}, 207), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{27,31,-13,-42,-65,-102,124,86,126,65,-96}, 88), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,92,-21,-115,-56,-120,33,57,-27,4,-91,-79,97,-128,-39,50,93,123,122,-6,-97,-32,-105,49,56,52,85,-115,17,-80,-55,9,77,106,117,-22,-114,-59,-121,32,57,36,69,-67,-63,-26,-9,94,125,26,65,26,-66,-65,-73,-48,0,-108,51,84,-88,-48,-23,-12,109,11,70,10,-81,-77,-89,-63,2,-118,-19,-52}, 174), com.pp.gossiphub.Guard.d(new byte[]{-46,-40,-86,-115,102,69,37,13,-87,-6,-88,-119,113,4,101,66,-61,-49,-48,-83,-119,60,122,57,26,-3,-60,-91,-37,58,29}, 145)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{0,61,20,-1,-33,-81,-124,39,69,47,11,-85,-48,-73}, 47), com.pp.gossiphub.Guard.d(new byte[]{4,57,16,-5,-45,-93,-120,43,91,32,8,-18,-80,-51,-88}, 43), com.pp.gossiphub.Guard.d(new byte[]{29,34,18,-26,-64,-30,-97,126}, 50), com.pp.gossiphub.Guard.d(new byte[]{71,-12,-45,-22,-122,106,76,110,19,10}, 104),
                com.pp.gossiphub.Guard.d(new byte[]{25,35,17,-3,-42,-66,-126,32,76,36,2,-92,-39,-68}, 54), com.pp.gossiphub.Guard.d(new byte[]{-28,-114,104,92,38,73,-28,-64,-95,-51,106,83,74,113,31,-11,-43,-11,-118,109}, 203), com.pp.gossiphub.Guard.d(new byte[]{86,-4,-42,-94,-108,59,82,54,19,-65,-50,-66,-62,110,66,36,70,-5,-46}, 121), com.pp.gossiphub.Guard.d(new byte[]{81,52}, 34)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-17,-50}, 156);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-42,-79}, 165).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,82,59,15,-5,-34,-67,-104,117,82,37,91,-13,-36,-95,-126,121,95,38,12,-2,-55,-91,-101}, 195);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-11,-54,-85,-98,102,93,53,1,-16,-34,-94}, 123))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{18,-2,-126,-8,-121,127,81,59,21,-78}, 123) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{119,43,-22,-57,-84,-56,123,90,101,20,-22,-58,-82,-122,-33}, 77) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-62,-82,-46,40,87,47,1,-21,-59,-30}, 171) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{28,51}, 49), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{96,93,55,79,-95}, 21));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-97,-122,42}, 195))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{83,-21,-56,-74,-101}, 124)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{71,94,114}, 27))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-92,-115,106}, 201));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{77,32,8,-25,-61,-89,-115}, 46));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{9,-19}, 123))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-33,-64,-24,-70,-8,-69,-125,127,67,49}, 61), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-33,-45,-76,-119,109,24,18,24,-14,-35,-67,-105,49,98,42,15,-23,-43,-22}, 157)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-96,-3,19,-65,-20,-88,-110,117,83,55,31}, 66), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{90,92,60,92,-62,-64,-95,-103,44,3,28,36,-95}, 20), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,85,69,32,23,-39,-55,-83,-128}, 204), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-76,-110,96,69,47,22,-23,-1,-41,-73,-103,121,100,56,12,-6,-43,-70,-112}, 199), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{41,-23,-5,-37,-25,-36,84,116}, 97)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{-11,-75,-97,127}, 189)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{-78,-101,96,65,56,0,-25,-49,-65,-114,100,88}, 213).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{-91,-118,105,13,47,4,-14,-8,-37,-70,-99,118,95,42,86,-16,-39,-90,-121,122,66,57,17,-3,-52,-94,-98}, 198).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{-61,-84,-111,114,73,79,54,28,-18,-39,-75,-117}, 164)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-41,-15,-103,-70,92,17,5,33,-62,-30,-113,-96,79,109}, 150)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{55,-47,-7,-102,-68}, 118)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-74,-61,-28,-10,96,57,57,61,90,-77,26,-71,-34,61,86,114,121,-13,-108,-31,-112,40,49,45,75,-128,-54,-17,-12,103,0,109}, 198), com.pp.gossiphub.Guard.d(new byte[]{108,80,57,20,-14,-101,-120,-100,105,66,63,7,-15,-41}, 32)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{102,6,47,-50,-24}, 42)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{55,104,-128,18}, 213) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-93,-27,-96,-115,-102}, 131) : com.pp.gossiphub.Guard.d(new byte[]{-70,-2,-71,-102,115,70}, 154)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{22,20,55,-57,-5,-121,-75}, 54)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,49,64,25,97,29,-70,-102,-70,-33,39,87,112,91,52,-45,-12,-28,112,9,126,13,-85,-86,-86,-49,32}, 67), com.pp.gossiphub.Guard.d(new byte[]{-127,-105,117,85,42,3,-83,-25,-82,-109}, 211))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,87,-26,-125,-5,-125,36,0,32,121,65,-3,-102,-11}, 169), com.pp.gossiphub.Guard.d(new byte[]{102,22,54,-44,-11,-126}, 52))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-31,117,19,84,18,-73,-98,111,-114,43,30,43,76,-73,-56,-31,-31,101,2,123,2,-90,-89,-33,-8,-43,124,28,87,25,-66,-113,118,-107,50,32,-14,17,-74,-127,-82,-54,11,75,109,118,-24,-127,-8,-123,34,5}, 56), com.pp.gossiphub.Guard.d(new byte[]{46,-8,-50,-10,-67,120,85,50,86,-39,-35,-80,-105,127,67,42,29}, 126))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-32,-98,-67,73,117,13,63}, 192));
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
                com.pp.gossiphub.Guard.d(new byte[]{-65,-4,57,-102,-104,-101,116,89,32,26,-25,-120,-15,-48}, 93) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{82,79,76,45,104,46,28,-32,-53,-94,-58,76,96,121,66,-95}, 176) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-110,-7}, 178) + tr(com.pp.gossiphub.Guard.d(new byte[]{95,121,90,49,-37,-4,-40,120,17,105,21,-78,-98,-78,-41,46,79,104,106,-20,-115,-14,73,104,1,116,5,-94,-74,-94,-57,33}, 191), com.pp.gossiphub.Guard.d(new byte[]{23,104,32,-26,-44,-88,-125,-102,62,113,51,24,-15,-36,-68}, 38)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,101,-30,-121,-22,-65,-40,53,92,125,68,-7,-98,-25,86,117,18,86,18,-74,-67,-81,-56,34,76,109,84,-23,-114,-46,-122,34,41,35,68,-98,-64,-103,-31,-99,58,22,-6,25,-66,-96,-74,-46,19,83,116,95,48,-49,-24,-2,-84,75,108,71,-24,-128,-63,-123,35,60,34,71,-66,-1,-104,-5,70}, 165), com.pp.gossiphub.Guard.d(new byte[]{14,25,-32,-58,-13,-77,114,68,38,24,-24,-116,-116,-117,100,77,52,70,-93,-124,-122,-102,113,73,77,39,71}, 87))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{-106,51,59,51,84,-121,-48,-23,-58,109,11,64,-54,-23,-114,-46,-122,34,47,35,68,-87,-64,-104,-43,93,124,29,77,25,-65,-80,-74,-45,58,83,117,118,-16,-119,-2,77,108,13,120,9,-82,-103,-90,-61,3,67,100,89,-32,-72,-71,-67,-38,51,90,126,117,-9,-112,-19,84,115,20,84,16,-88,-93,-83,-54,36,74,111,86,-25,-128,-48,-124,36,47,33,70,96,-2,-101,-29,-101,60,20,-8,23,-80,-99,-76,-44,21,81,118,104,-18,-120,-24,97,106,15,96,7,-96,-102,-92,-59,24,65,103,88,-34,58,-36,-3,-54,121,30,104,22,-77,-107,-77,-44,46,80,105,64,45,-52,-19,-1,105,15,76,6,-93,-123,100,66,97,6,48,-2,29,-70,-95,-70,-33,38,87,112,95,52,-45,-12,-41,112,9,113,13,-86,-125,106,-119,46,34,38,67,-95,-61,-28,-51,96,57,0,-3,-69,122,87,60,11,-73,86,115,81,-13,-107,-42,-112,41,59,45,75,-116,10,-87,-50,16,70,98,99,-29,-124,-17,64,-97,56,27,60,92,-99,-39,-2,-31,118,18,83,-45,-14,-105,-59,-113,40,18,44,77,-94,-55,-17,-26,102,3,108,3,-89,-123}, 118),
                    com.pp.gossiphub.Guard.d(new byte[]{-58,-56,-26,-124,103,87,43,23,-27,-65,-39,-68,-111,126,26,53,17,-12,-45,-69,-121,118,65,113,31,-31,-114,-76,-125,126,88,105,9,-28,-59,-86,-111,109,86,97,25,26,-22,-109,-42,-81,123,73,120,80,-60,-48,-80,-106,119,92,112,36,-21,-44,-21,-53,104,76,36,8,-15,-123,-85,-111,34,67,50,48,9,-18,-39,-5,-67,120,85,50,5,-75,-64,-78,-112,49,68,32,78,-20,-49,-65,-125,127,73,51,3,-85}, 136))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,72,-9,-112,-22,-108,53,19,49,86,-80,-50,-21,-62,-85,74,111,125,-25,-127,-50,-124,37,3}, 186), com.pp.gossiphub.Guard.d(new byte[]{48,-28,-60,-38,-69,-112,60,112,63,0}, 98))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,66,6,-94,-87,-93,-60,46,64,25,96,29,-70,-102,-70,-33,54,87,112,74,-12,-107,-6}, 137), com.pp.gossiphub.Guard.d(new byte[]{91,93,53,30,-8}, 26))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,26,53,82,-69,-46,-10,-3,111,8,106}, 120), com.pp.gossiphub.Guard.d(new byte[]{-24,-90,-122,123,66}, 171)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{76,40,6,-29,-57,-105,-109,99,73,33,4,-16,-64,-83}, 45), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-46,-79,-110,79,65,47,0,-23}, 179), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-63,-98,-119,-101,65,73,51,16,-1,-41}, 100), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-84,-79,127,73,45,24,-20,-37,-81,-71,113,75,40,7,-17}, 145), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{28,-1,-40,-123,-115,119,92,51,27,-53,-42,-86,-127}, 125), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-62,-91}, 185);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-80,-105,120,81,12,27,-11}, 215), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{36,11,-12}, 79), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{43,21,-4,-62,-72,-116,123,120,39,17}, 78), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{118,68,34,14,-6,-60,-93,-123,85,77,41,30,-11}, 18), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{88,59,3,-1,-61,-79}, 57), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{31,-26,-21,-74,-118,97,89,61,11,-23}, 118), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-49,104,0,89,5,-94,-99,98,-127,38,10,94,123,76,-5,-99,-34,88,119,16,83,20,-75,-91,-79,-41,8,-114,45,74,-71,-54,-17,-1,103,0,66,4,-91,-118,97,-128,-39,11,93,122,75,-6,-98,-39,-105,48,29}, 43), com.pp.gossiphub.Guard.d(new byte[]{11,22,-4,-39,-92,-109,53,88,60,21,-8,-34,-17,-120,100,94,56,30,-89}, 91)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,75,-6,-97,-25,-105,48,20,52,85,-83,-47,-10,-63,-82,77,106,89,-22,-113,-10,-121,32,34,36,69,-70,-63,-25,-40,-98,59,20,59,93,-108,-40,-15,-50,-81,-108}, 189), com.pp.gossiphub.Guard.d(new byte[]{-64,-44,-76,-118,107,64,108,39,-29,-54,-83,-119,117,64,126,67}, 146)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,83,-32,-71,-128,-67,-38,28,90,127,64,-9,-111,-46,-108,53,26,49,87,-126,-50,-21,-44,-85,74,111,88,-25,-128,-6,-124,37,3,33,70,64,-2,-101,-14,91,122,31,77,23,-80,-123,-76,-44,19,81,118,71}, 163), com.pp.gossiphub.Guard.d(new byte[]{123,45,3,-29,-64,-87,-61,78,72,35,58,16,-18,-39}, 41)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,65,13,-86,-66,-86,-49,23,71,96,90,36,-61,-28,-12,96,56,53,61,90,-70,26,-71,-34,49,86,115,75,-13,-107,-50,-112,40,41,-19,12,-84,-115,-87,-50,24,70,99,91,35,-62,-25,-9,-97,57,58,60,93,-76,25,-72,-47,16,85,114,89,-14,-105,-8,-113,40,19,44,77,-70,9,-88,-63,3,69,99,110,-30,-121,-17,-65,-40,35,92,125,111,-7,-98,-23,-106,51,61,51,84,-71,-48,-24,-29,109,10,84,10,-82,-81,103,-122,35,34,35,68,-87,-64,-103,-20,-99,58,46,-6,25,-66,-114,-74,-45,56,83,117,118,-16,-118,-22}, 144),
                com.pp.gossiphub.Guard.d(new byte[]{-62,-40,-71,-101,112,89,113,17,-81,-55,-84,-127,110,10,37,1,-28,-61,-85,-105,102,2,37,9,13,-5,-34,-88,-105,99,25,55,25,-30,-38,-12,-118,125,68,34,79,-17,-50,-81,-124,127,71,60,73}, 151)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-103,-10,-76,-122,102,77,40,86,-85}, 147) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-82,-124}, 160));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{89,89,45,19,-6,-35,-9,-65,81}, 29), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{89,89,45,19,-6,-35,-9,-65,81,20,48,29,-31,-39,-86,-118,44}, 29)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{-128,-65,66,101,28,70,-46,-15,-112,-65,43,125,28,59,-38,-116,-104,-121,-90,69}, 208));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,101,8,-95,-104,-91,-62,39,66,103,95,31,-72,-113}, 139), com.pp.gossiphub.Guard.d(new byte[]{-59,-60,-86,-128,103,77}, 134)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,98,17,-74,-112,-82,-53,45,75,108,86,-24,-127,-24,69,100,5,112,1,-90,-95,-34,-5,-5,123,28,97,24,-80,-79,-75,-46,59,82,118,125,-17,-120,-11}, 148), com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-126,96,65,46,66,-51,-55,-36,-69,-109,111,94}, 168)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,19,42,79,-88,-57,-32,-38,100,5,87,-63,-32,-71,-114,-67,-38,36,90,127,89,-9,-112,-22,-108,53,28,-15,16,-87,-69,-83,-53,0,74,111,73,39,-58,-29,-62,99,4,126,0,89,-74,-35,-7,-33}, 109), com.pp.gossiphub.Guard.d(new byte[]{115,59,0,-10,-64,-15,-111,47,88,44,0,-30,-50,-23,-102,98,66,32,1,-18,-126,-86,-123,-122,48}, 54))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,90,-23,-114,-8,-122,35,5,35,68,-66,-64,-103,-16,93,124,29,99,25,-66,-83,-74,-46,25,83,116,106,-16,-120,-55,67,-94,-123}, 172), com.pp.gossiphub.Guard.d(new byte[]{100,48,16,-10,-41,-68,-103,97,73,99,66,-91}, 54)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,93,-20,-115,-11,-119,46,6,38,67,-69,-61,-28,-49,-96,127,24,111,28,-67,-124,-71,-34,16,86,115,76,-13,-107,-42,-112,41,6,45,75,-122,-54,-17,-48}, 175), com.pp.gossiphub.Guard.d(new byte[]{-40,-52,-84,-126,99,72,100,47,-21,-62,-91,-79,-115,120}, 138)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{114,17,50,-33,-6,-128,-71,83,111,15,63,-63,-28,-125,-70,72,108,1,42,-59,-37}, 51).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{74,82,50,16,-15,-34,-14,-105,113,70,34,8,-24}, 24) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-32,-111,54,17,46,75,-117,-53,-20,-47,104,0,65,5,-94,-117,-94,-58,13,127,24,101,-36,-5,-100,-15,-104,49,9,53,82,-73,-46,-10,-9,-81,78,107,105,-21,-115,-60,-120,33,9,37,66,-67,-62,-25,-63,-97,56,19,60,93,-91,-39,-2,-33,118,19,65,19,-75,-74,112,-113,40,3,44,76,-115,-55,-18,-33,102,2,67,3,-92,-67,96,-65,-40,59,92,125,69,-7,-98,-1,86,-67,-32,-74,-98,116,87,61,15,-32,-123}, 20), com.pp.gossiphub.Guard.d(new byte[]{-119,-120,120,11,1,12,-15,-121,36,101,-90,3,1,14,-18,-21,-33,-66,-120,59,123,61,21,-2,-40,-11,-36,71,87,61,21,-24,-36,-84,-127,34}, 206))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{80,33,0,-20,-6,-26}, 35), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-47,-94,-127,-109,123,100}, 162), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-4,-35,-71,88,113,80,-11,-110,-20,-110,55,24,-17,14,-85,-87,-85,-51,4,72,97,73,-27,-126,-3,-126,39,53,95,121,112,-4,-99,-30,-103,63,48,54,83,-84}, 60), com.pp.gossiphub.Guard.d(new byte[]{20,100,39,-29,-40,-32,-98,-99,126,89,40,9}, 37)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{68,99,4,103,0,89,-95,-35,-6,-45,-70,89,126,114,-10,-110,-39,-109,52,30,48,73,-80,-51,-22,-2,106,14,69,7,-96,-99,-92,-60,5,65,102,103}, 100), com.pp.gossiphub.Guard.d(new byte[]{-101,-98,-104,97,68,118,52,-9,-48,-73,-126,99}, 187)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-60,117,18,109,18,-73,-73,-81,-56,38,76,109,117,-23,-114,-7,-122,35,35,35,68,-81,0,23,-66,-37,26,91,124,81,-8,-111,-28,-107,50,12,50,87,-66,-49,-24,-46,108,13,85,9,-81,-96,-90,-61,37,-125,34,71,-90,-1,-104,-30,-100,61,18,-16}, 56), com.pp.gossiphub.Guard.d(new byte[]{125,57,9,-21,-39,-91,-122,111,9,96,50,-24,-55,-83,-114,107,85,37,59,94,-39,-35,-94,-119,48}, 49))) : tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,91,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-57,-111,55,34,46,75,-109,-53,-20,-42,104,1,107,-59,-28,-123,-16,-127,38,33,94,123,123,-5,-100,-31,-104,48,49,53,82,-69,-46,-10,-3,111,8,117}, 160), com.pp.gossiphub.Guard.d(new byte[]{102,37,17,-19,-43,-89,-63,76,118,93,56,18,-24,-33}, 39)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,77,-30,-122,-57,-65,-39,2,92,125,68,-7,-98,-15,86,117,18,101,18,-74,-73,-81,-56,58,-106,-21}, 165), com.pp.gossiphub.Guard.d(new byte[]{-62,-46,-66,-104,116,15,59,3,-8,-62,-90,-45,40}, 148)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{38,5,-96,-46,-13,-112,-36,98,67,32,1}, 66), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,30,74,110,99,-25,-128,-19,-124,36,41,-31,0,89,-80,-35,-5,-4,122,30,71,23,-80,-117,-76,-43,52,-111,48,73,-72,-51,-21,-20,106,15,127,-57,-26,-125,-3,-125,36,50,32,120,97,-3,-102,-27,-102,63,8,-9,22,-77,-112,-77,-44,47,80,105,94,-19,-118,-12,-118,47,62,-25,6,-93,-116,-93,-59,6,64,25,89}, 77), com.pp.gossiphub.Guard.d(new byte[]{-121,-115,113,67,55,68,-26,-38,-79,-119,-115,123,78,124,20,-12,-103,-95,-104,99,71,116,17,-3,-60,-66,-117,46,73,41,29,-29,-54,-83}, 201));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,111,28,-67,-124,-71,-34,16,86,115,76,-13,-107,-42,-112,41,6,45,75,-122,-54,-17,-48,-89,70,99,98,-29,-124,-23,-128,-39,44,93,122,110,58,-39,-2,-49,118,19,127,19,-76,-125,113}, 159), com.pp.gossiphub.Guard.d(new byte[]{80,114,25,60,-42,-28,-109,-43,65,125,30,62,-45,-28,-117,-87}, 28)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-90,-1,-104,-29,-100,61,10,57,95,-106,-42,-13,-41,-78,-110,49,86,-128,-50,-21,-5,107,12,118,8,-96,-71,-91,-61,4,-126,33,70,80,-2,-101,-30,-101,60,17}, 194), com.pp.gossiphub.Guard.d(new byte[]{35,-10,-59,-52,-79,-112,121,27,-72,-7,58,-105,-107,-102,122,71,59,31,-27,-54}, 98)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{121,91,38,29,-11}, 24), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{37,25,-31,-43,-89,-101,126,94,22}, 87), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{37,25,-31,-43,-89,-101,126,94,23}, 87), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{74,59,22,-6,-48,-116}, 57), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-32,-47,-80,-100,106,119}, 147), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-26,-36,-90,-112,100,70,33,3,-43}, 148), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-120,100,66,30}, 171), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-68,-115,108,64,46,51}, 207), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-65,-104,104,70,52,10,-28,-48,-86,-115,111,121}, 203), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{66,-13,-59,-50,-85,-108,110,94,41,89,-56,-25,-10,-71,92,99,114,36,-32,-53,-81,-103,105,11,98,43,-3,-50,-86,-127,36,85}, 98) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{-25,-62,36}, 204), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{20,30,-18,-52,-95,-119,43,108,37,7,-26,-46,-84,-118,100,2,5,9,12,-18,-47,-67,-126,58,95,49,5,-27,-63,-11}, 81));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{100,82,49,26,-15,-56,-85,-41}, 20) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,127,24,-80,-87,-75,-46,45,-110,49,86,-102,-50,-21,-36,107,13,78,-56,-25,-128,-61,-124,37,53,33,71,120,62,-35,-6,-55,122,31,79,23,-80,-78,-76,-43,58,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115}, 155), com.pp.gossiphub.Guard.d(new byte[]{122,37,13,-26,-43,-96,-60,111,77,38,9,17,-66,-37,-75,-119,105,77,118}, 42)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,27,40,65,-72,-59,-30,-28,98,7,120,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,42,47,73,-118,-52,-19,-1,-87,72,97,95,-27,-126,-39,-126,38,45,95,120,102,-4,-100,-35,87,-74,-103}, 107), com.pp.gossiphub.Guard.d(new byte[]{48,-32,-42,-86,-124,120,73,81,57,93,-16,-46,-71,-100,118,68,51,91,-70,-99}, 102)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{-115,-89,85,127,122,12,47}, 195).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{50,17,-20,-58,-88,-120,84,77,40,5,-30,-43}, 81), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,109,-31,-122,-72,126,-99,58,44,58,94,-97,-41,-16,-37,116,20,85,17,-74,-97,110,-115,42,5,42,78,-113,-57,-31,-6,100,5,124,1,-90,-71,30,-67,-38,45,90,126,127,-9,-112,-30,84,115,20,125,16,-87,-112,109,-116,45,44,41,78,-81,-58,-29,-42,99,4,84,-64,31,-72,-107,-68,-36,29,89,126,112,-10,-112,-16}, 164), com.pp.gossiphub.Guard.d(new byte[]{-17,-90,-117,96,4,47,11,-30,-59,-47,-83,-104,60,94,34,9,-15,-59,-77,-111,52,92,32,81,-2,-64,-70,-51,109,72,62,0,-2,-62,-24}, 168)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{76,60,10,-2,-48,-68,-111,119,109,54,17,-30,-53}, 58), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-35,-81,-101,97,65,47,0,-32,-4,-91,-128,109,122,97,41,21,-17,-42,-68}, 171), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-44,-92,-110,-106,120,84,57,31,-59,-34,-71,-102,115,106,36,24,-11}, 162), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{70,33,50,27,-62,-43,-65}, 33), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{37,0,-19,-6,-31,-87,-107,111,86,60}, 66), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{55,14,-29,-56,-109,-101,97,78}, 80), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{2,47,15,11,-66,-37,-77,-114,116,93,121}, 34));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{90,87,53,24,-20,-34,-72,-110,52,126,55,31,-27,-113,-99,-103,109,89,62,12,-20,-122}, 28)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-123,-49,-23,-22,108,13,98,9,-82,-103,-90,-61,52,-125,34,71,-122,-1,-104,-54,-100,60,61,-7,24,-79,-77,-75,-46,59,82,118,113,-17,-120,-38,-116,44,39,41,78,-73,-58,-29,-35,-93,66,103,117,31,-72,-115,-68,-36,29,-103,56,81,-92,-43,-14,-28,114,23,87,15,-88,-123,108,-117,44,60,40,65,-74,-59,-29,-30,98,7,104}, 210), com.pp.gossiphub.Guard.d(new byte[]{8,27,-13,-44,-89,-106,50,66,57,8,-32,-115,-91,-123,42,75,45,1,-23,-41,-95,-61,114,84,50,60,22,-4,-49,-78,-108,126,24,54,86,-2,-47,-86,-36}, 88)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,22,82,119,111,-17,-119,-58,76,107,12,123,8,-95,-104,-91,-62,4,66,103,88,31,-71,-70,-68,-35,50,89,127,122,-10,-109,-20,83,114,23,69,15,-88,-110,-84,-51,34,73,111,102,-26,-125,-20,67,96,33,98,-1}, 85), com.pp.gossiphub.Guard.d(new byte[]{-104,-98,124,90,44,2,-1,-118,-117,-99,126,6,-89,-28,33,-126}, 209)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,87,-18,-118,-63,-117,44,54,40,64,-127,-59,-30,-55,-94,65,103,120,-47,-3,-101,-13,64,-71,88,113,92,-11,-109,-34,-110,55,31,47,72,-77,-52,-19,-1,105,15,64,6,-93,-72,99,-126,39,24,95,120,66,-4,-99,-24,-103,63,48,54,83,-127,-45,-11,-4,112,9,81,-51,-20,-115,-33,-119,46,23,38,66,-123,-61,-28,-55}, 177), com.pp.gossiphub.Guard.d(new byte[]{-13,-53,-69,-115,60,10,122,22,-2,-105,-28,-43,-10,-77,-16,81,-61,-54,-94,-120,111,95,106,57,-28,-58,-88,-59,44,18,98,37,-27,-23,-41,-66,-103,50}, 160))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{17,101,32,-30,-37,-78,-64,-81,114,92,50}, 38)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-44,-98,-107,96,90}, 182)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{119,87,-77,-112,-12,-43,48,18,13,110,75}, 71), com.pp.gossiphub.Guard.d(new byte[]{69,-91,-123,-26,-58,39,30,124,95,-68,-99}, 117), com.pp.gossiphub.Guard.d(new byte[]{99,67,-89,-124,-8,-39,60,30,121,90,-65}, 83)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,37,78,106,97,-21,-116,-5,-120,32,43,37,66,-84,-62,-25,-34,-97,56,21,-4,27,-68,-107,-72,-48,17,85,114,104,-14,-106,-41,79,110,11,100,11,-84,-106,-88,-63,46,-123,-20,3,-92,-117,-96,-8,-13,125,26,107,26,-65,-100,-73,-48,42,-108,51,84,-124,-48,-24,-18,-83,76,108,77,-23,-114,-40,-122,35,27,-29,2,-89,-127,-33,-8,-62,124,29,119,25,-66,-119,-74,-45,19,83,116,73,-16,-120,-55,77,108,13,95,9,-82,-103,-90,-61,24,-125,34,71,-107,-1,-104,-19,-100,61,22,57,95,-112,31}, 81), com.pp.gossiphub.Guard.d(new byte[]{19,7,-31,-62,-65,-114,42,121,36,6,-24,-123,-20,-46,34,101,37,41,23,-2,-39,-5,-118,124,74,119,58,-4,-41,-74,-100,98,85,111,37,-24,-43,-30}, 80)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-54,33,-117,42,79,-82,-57,-32,-38,100,5,106,-63,40,40,30,25,29,-30,-55,-16}, 78), com.pp.gossiphub.Guard.d(new byte[]{123,75,-50,-56,-79,-108,38,117,40,2,-20}, 76)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{124,28,115,25,-65,-111,118,-107,50,21,50,87,-81,-49,-24,-59,-84,-125,-7,-39,40,99,39,28,-9,-118}, 156), com.pp.gossiphub.Guard.d(new byte[]{-116,-18,-35,88,90,35,10,-72,-25,-70,-108,122}, 191)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-21,-104,49,8,53,82,-108,-46,-9,-37,111,8,82,12,-83,-108,-87,-50,0,70,99,74,35,10,13,9,25,-5,-55,-75,-106,127,16}, 27), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-109,113,71,59,28,-11,-113,-98,-127,109,69}, 183))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{65,103,120,-34,-3,-102,-6,-102,63,7,55,80,-72,-44,-11,-52,113,22,72,14,-85,-108,107,-120,9,10,-25,6,-94,-119,99,-126,39,6,95,120,66,-4,-99,-14,89,120,17,120,21,-77,-76,-78,-42,15,79,104,83,-20,-115,-20}, 161), com.pp.gossiphub.Guard.d(new byte[]{121,71,-62,-64,-78,-118,97,68,96,-67,-2,63,-100,-20,-38,93,89,46,5,-75,-30,-78,-98,120,84,38,26,-12}, 72)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-22,-53,-85,74,111,73,-25,-128,-6,-124,37,15,33,70,65,-2,-101,-37,-101,60,1,-8,21,-106,-105,116,-109,53,24,48,72,-88,13,-84,-51,44,73,110,88,-26,-125,-20,67,98,7,110,63,89,-102,-36,-4,-27,121,30,105,22,-77,-110}, 46), com.pp.gossiphub.Guard.d(new byte[]{-66,-114,-119,-119,125,67,42,13,-89,68,69,70,35,17,113,64,59,-1,-60,-81,-37,76,88,52,30,-14,-36,-96,-118}, 143)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-59,-95,64,25,127,29,-70,-124,-70,-33,53,87,112,75,-12,-107,-43,-111,54,23,-18,15,-116,-119,106,-119,46,33,38,67,-84,-61,-28,-45,96,57,1,61,90,-75,-38,-1,-57,119,16,74,20,-76,-75,-79,-42,46,-114,45,74,-91,-54,-18,-17,103,1,90,4,-91,-100,-95,-58,-39}, 36), com.pp.gossiphub.Guard.d(new byte[]{-118,-6,-67,125,65,63,22,-15,-109,48,113,-78,15,2,4,-22,-50,-66,-128,101,66,102,36,-25,-64,-89,-110,115}, 187))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-31,-108,-68,74,109,25,41,-49}, 178) : com.pp.gossiphub.Guard.d(new byte[]{-27,-111,-65}, 177));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{4,107}, 36) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{4,114,53,-15,-42,-67,-51,92,71,43,7}, 51) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-97,-5,-54,77,73,62,21,-91,-12,-81,-125,111}, 172) : com.pp.gossiphub.Guard.d(new byte[]{-120,-118,100,68,52,54,19,-8,-100,-117,-106,120,86}, 196));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,100,13,-85,-84,-86,-49,38,71,97,98,-28,-123,-22,-127,39,18,94,123,99,59,-38,-1,-42,119,17,82,20,-75,-105,-79,-42,46,-114,45,74,-77,-54,-17,-41,103,0,119,4,-92,-91,-95,-58,-22,126,26,81,27,-68,-90,120,-105,48,32,52,85,-94,-47,-9,-18,110,11,100}, 144), com.pp.gossiphub.Guard.d(new byte[]{-127,-108,124,74,45,25,-84,-5,-85,-112,101,66,40,17,-92,-18,-89,-107,104,112,90}, 210)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-47,-103,-112,99,71}, 179), com.pp.gossiphub.Guard.d(new byte[]{10,2,-27,-64,-92}, 68), com.pp.gossiphub.Guard.d(new byte[]{-128,-98,115,68,43,25}, 210), com.pp.gossiphub.Guard.d(new byte[]{125,37,24,-22,-36,-19,-81,100,95,39,28,-11,-33}, 50)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{106,34,5,-32,-60}, 36).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-4,-94,-113,96,79,61}, 174).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-65,-19,-72,-110,127,26,20,23,-7,-45,-84,-44,93,71,60,18,-22,-36,-19,-60,91,79,59,27,-24,-56,-92,-120,42,24}, 159));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-90,-61,13,67,100,75,-32,-71,-114,-67,-37,28,90,127,72,55}, 70) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-118,41,78,-81,-58,-29,-54,99,5,76,0,89,-78,-35,-6,-53,122,30,95,-41,-10,-110,-25}, 170) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{27,9,28,-10,-45,-10,-72,123,93,55,8,-80,79,104,120,-20,-115,-6,-119,47,32,-26,5,-94,-117,-94,-57,63,127,24,71,28,-68,-67,121,44,-27,-50,-100,-80,51,-46,-9,-42,111,8,114,12,-83,-126,-87,-51,35,-122,37,66,-87,-62,-26,-25,-97,56,19,60,92,-99,-39,-2,-33,118,18,89,19,-76,-82,112,-113,40,0,44,76,-115,-55,-18,-41,102,3,123,3,-92,-118,-96,-7,-64,125,26,92,-38,-7,-98,-18,-106,51,6,51,85,-106,16,-81,-56,53,76,109,84,-23,-114,-30,-122,34,35,-29,2,-89,-104,-33,-8,-61,124,29,127,25,-65,-80,118,-107,50,38,50,86,-112,15,-82,-53,16,75,109,110,-24,-127,-18,-123,34,29,34,71,-80,-1,-103,-38,-100,61,37,-7,24,-79,-113,-75,-46,63,82,118,119,46}, 59),
                    com.pp.gossiphub.Guard.d(new byte[]{23,6,-20,-59,-32,-110,-111,115,89,34,90,121,31,100}, 68) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{7,50,10,-92,-41,-86,-124,32}, 39) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-123,-86,-106,111,67,37,45,94,-4,-34,-76,-116,124,20,119,2,-3,-47,-67,-46,116,94,59,11,-1,-116,-78,-123,124,90,103,50,-9,-36,-118,-90,33,66,90,50,18,-21,-101,-68,-106,106,23,63,27,-25,-57,-77,-97,100,15,47,24,-8,-60,-22,-126,109,94,102,2,-31,-51,-89,-109,97,107,87,50,18,-75}, 165)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{42,-25,-41,-65}, 105)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{21,5,-6,-49,-92,-114,-117,62,115,41,22,-8,-36,-86}, 69), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-118,-89,-99,106,68,32,22,-93,-63,-82,-112,-106,123,89,125}, 170)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,85,9,-81,-86,-90,-61,52,67,100,95,-32,-71,-106,-67,-38,7,90,126,127,-9,-112,-64,-108,53,4,49,86,-89,14,-83,-54,13,74,111,111,-25,-128,-28,-124,37,29,-31,0,89,-84,-35,-6,-60,122,31,78,23,-79,-76,-76,-43,58,-111,-8,15,-88,-126,-84,-52,13,73,110,73,-26,-125,-20,89,-94,-27,-120,-102,-58,47,5,106,34,-45,-111}, 140), com.pp.gossiphub.Guard.d(new byte[]{-124,-114,-117,123,79,124,47,-24,-40,-74,-124,119,86,32,26,-3,-33,-16,-90,74,13,100,63,-8,-47,-127,-93,47}, 193)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,97,10,-81,-104,-89,-64,41,68,101,82,-31,-121,-78,-66,-37,56,91,125,121,56,-41,-16,-46,116,21,108,17,-74,-123,110,69,-62,-50,-78,-99,33,7,-92,-29,22}, 141), com.pp.gossiphub.Guard.d(new byte[]{-57,-51,-65,-110,63,4,19,3,-8,-51,-38,-80,-119,60,118,63,13,-16,-40,-78,-43,-10,-75,-64}, 137))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-40,116,20,85,17,-74,-97,-82,-53,51,75,108,66,-24,-127,-8,-123,34,36,-30,1,-90,-116,30,-67,-38,14,90,126,120,55,-42,-13,-24,115,21,86,16,-87,-122,-83,-54,53,74,111,88,-25,-127,-62,-124,37,61,-31,0,89,-117,-35,-6,-53,122,30,89,23,-80,-99}, 55), com.pp.gossiphub.Guard.d(new byte[]{116,36,18,22,-8,-60,-4,-35,58,126,61,25,-13,-57,-75,-121,119,17,28,6,-19,-56,-94,-104,111,9,3,2,-1}, 34))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,47,88,-57,-26,-125,-18,-125,37,44,32,121,81,-3,-102,-27,-102,63,45,55,81,-110,-44,-11,-18,-79,80,105,68,-19,-118,-5,-118,47,23,39,64,-87,-60,-27,-46,97,7,50,62,91,-72,-37,-4,-47,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92}, 138), com.pp.gossiphub.Guard.d(new byte[]{82,73,126,45,111,35,11,-25,-49,-94,-58,85,72,34,12}, 176)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,65,-20,-115,-12,-119,46,3,38,67,-69,-61,-28,-45}, 175), com.pp.gossiphub.Guard.d(new byte[]{6,5,-19,-63,-92,-116}, 69)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-62,121,31,90,22,-77,-85,-77,-43,22,80,105,68,45,-52,-20,-62,-90,72,96,78,63,4,-93,-60,43,64,24,89,29,-70,-107,-70,-34,31,87,112,93,-12,-108,-33,-111,54,48,-18,13,-86,-109,-86,-49,38,71,97,104,-28,-123,-24,-127,38,55,94,122,113,-5,-100,-15,88,119,16,64,20,-75,-126,-79,-41,14,78,107,68}, 60), com.pp.gossiphub.Guard.d(new byte[]{53,-15,-63,-77,-62,51,0,80,56,93,-82,-101,56,121,-70,23,21,26,-7,-61,-66,-108,100,74,110,61,-19,-46,-89,-116,102,83}, 102))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{51,-48,-47,-46,-81}, 19) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{127,-100,29,30,-5,-86,120,65,54,20,-7,-47,-23,-46,-15,-105,-4}, 95) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{88,-65}, 120) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-84,-89,-87,-50,24,70,98,99,-29,-124,-21,64,-97,57,26,-13,27,-67,-111,98,87,118,19,126,19,-75,-68,-80,-55,33,77,106,85,-22,-113,-35,-121,33,34,36,69,-98,1,-96,-7,-58,125,26,100,26,-65,-118,-73,-47,18,84,117,103,-15,-105,-62,-114,43,51,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105}, 143), com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-66,-118,57,9,119,25,-13,-108,-31,-46,-13,-80,-19,78,-34,-55,-89,-113,106,92,103,54,-23,-59,-83,-62,41,17,31,26,24,-22,-46,-71,-100,49}, 157))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,0,55,80,-75,-44,-11,-51,113,22,90,-50,89,94,51,35,-51,-120,39,64,-93,-60,-27,-35,97,6,23,-2,-43,-4,-99,-49,-103,62,25,54,83,-66,-45,-12,-28,112,8,67,13,-86,-100,-86,-50,15,-121,38,66,-81,3,-94,-57,5,127,24,72,28,-68,-73,-71,-34,32,86,115,68,58}, 122), com.pp.gossiphub.Guard.d(new byte[]{16,51,27,-4,-49,-66,-38,124,86,35,19,-25,-108,-78,-46,103,81,35,7,-23,-116,-97,-104,104,70,52,7,-26,-48,-86,-115,111,0,118,26,93,-76,-17,-88,-127,81,115,127,91}, 64))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,61,86,114,115,-13,-108,-1,-112,40,41,45,74,-93,-54,-18,-27,103,0,90,-60,-29,-124,-20,-128,-40,25,93,122,75,-6,-97,-25,-105,48,30,52,85,-84,-47,-10,-24,-82,77,106,82,-22,-113,-46,-121,33,40,36,69,-103,-63,-25,-40,80,-77,-110}, 89), com.pp.gossiphub.Guard.d(new byte[]{-126,-106,96,88,54,22,-25,-61,-85,-53,90,72,49,10,-29,-53,-80,-61,81,108,19,113,80,-77}, 212)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-95,-53,-19,-18,104,1,118,5,-94,-100,-94,-57,43,127,24,99,28,-67,-67,121,-104,49,37,-11,20,-75,-89,-79,-41,15,-114,45,74,-105,-54,-18,-17,103,0,109,4,-91,-100,-95,-58,-49,126,26,91,27,-68,-90,120,-105,48,32,52,85,-94,-47,-9,-18,110,11,100}, 206), com.pp.gossiphub.Guard.d(new byte[]{103,53,29,-25,-53,-75,-53,44,9,15,2,-24,-64,-74,-126,118,68,96,19,23,-2,-39,-75,-119,124,24,28,19,-20}, 49))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{47,52}, 64), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{59,10,-9}, 80), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-83,-99,117,71,49,13,-20,-52,-98,-124,-98,103,78}, 201), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{47,0,-8,-64,-38,-72,-118,114,89,60,11}, 66), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-98,121,69,59}, 205), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,118,27,-67,-66,-72,-47,56,85,115,116,-14,-105,-8,-113,41,32,44,77,-107,9,-88,-63,43,69,99,100,-30,-121,-16,-65,-40,34,92,125,81,-7,-98,-23,-106,51,51,-13,18,-73,-91,-81,-56,61,76,109,84,41,-56,-31,-55,101,2,125,2,-90,-65,-33,-8,-43,124,29,101,25,-67,-109,118,-107,50,38,50,87,-81,-49,-24,-10,108,12,75,9,-82,-78,-90,-62,9,67,100,86,-32,-71,-99,125,-100,61,16,57,94,-89,22,-75,-46,21,82,119,92,-17,-120,-13,-116,45,26,-23,8,-95,-68,-91,-61,4,66,103,87,31,-71,-80,-68,-35,5,89,126,73,54,-43,-14,-26,114,23,96,15,-87,-84,-84,-51,34,73,109,67}, 158), com.pp.gossiphub.Guard.d(new byte[]{-21,-69,-128,117,82,56,1,-76,-59,-73,-125,121,73,39,14,-19,-33,-93,-122,102,7,32,4,-19,-49,-89,-123,46,63,125,53,25,-8,-47,-7,-84,101,78,28,48,-77,-108,-15,-111,98,65,56,2,-1,-124}, 187));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-19,-60,-73,-117}, 103), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-67,-100,123,93}, 189), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{74,56,21,-2,-47,-89}, 56), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{95,123,0,54,-64,-1,-111,-69,71,98,2,42,-58,-119,-118,-78,95,96,22,48}, 22)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-22,-57,-76,-110,124,26,31,10,-8,-37,-11,-69,102,70,34,25,-21,-53,-19,-82,106,68,46,4,-26,-62,-96,-105,107,29}, 128));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,-108,116,112,83,60,8,-14,-39,-7,-102,92,87,38,28,-65,-110,-97,-111,104,79,41,64,-85,-53,-89,-116,39,116,42,7,-24,-57,-75,-64,-100,118,88,63,16,-11,-52,-84,-41,127,70,116,28,-4,-35,-87,-49,111,91,45,2,-26,-56,-86,-117,99,5,51,10,-10,-55,-87,-79,-34,95,93,53,29,-11,-39,-77,-109,102,92,125,120,-101}, 194)
                + com.pp.gossiphub.Guard.d(new byte[]{55,-5,-100,-94,-107,108,24,54,4,-16,-108,-68,-121,101,67,38,10,-24,-116,-119,-117,103,79,43,7,-31,-63,-80,-118,45,0,79,50,24,-3,-56,-65,-39,123,88,56,1,-11,-48,-90,-47,127,90,60,77,-29,-51,-84,-128,107,78,39,9,-92,-30,-90,-116,105,113,30,57,21,-23,-33,-70,-116,123,79,117,27,-3,-110,-123,-107,99,75,42,30,-22,-57,-23,-100,104,6,53,17,-15,-63,-87,-127,-116,123,29,37,20,-17,-53,-8}, 126)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{-40,-33,-80,-103}, 159)) + com.pp.gossiphub.Guard.d(new byte[]{93,-76}, 125) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{90,123,56,117,-42}, 122) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{50,26,53,17,-12,-45,-69,-121,118,18,58,21,-10,-114,-72,-97,98,68,46,72,-59,-49,-85,-123,109,65,36,76,95,-50,-36,-91,-85,123,85,116,87,-43,-57,-83,-125,102,94,124,79,-31,-33,-20,-94,100,93,45,21,-24,-60,-80,-118,109,79,33,51,94,-2,-35,-87,-98,106,22}, 27));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-121,-116,108,85,33,60,10,-67,-3,-65,-105,112,86,119,94,-43,-10,-65,-109,114,91,34,1,-29,-55,-78,-33,61,1}, 196)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{110,42,9,-30}, 44));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-6,-113,41,42,44,77,-92,-55,-17,-32,102,3,108,3,-91,-84,-96,-7,-31,-67,92,125,66,-7,-98,-4,-106,51,6,-13,16,-111,-110,111,-114,43,30,43,76,-73,-56,-31,-31,101,2,123,2,-90,-89,-33,-8,-43,124,28,87,25,-66,-113,118,-107,50,38,50,86,-112,15,-82,-53,40,75,109,97,-24,-127,-10,-123,34,28,-30,1,-90,-90,-34,-6,-29,123,29,94,24,-79,-83,-75,-45,20}, 18), com.pp.gossiphub.Guard.d(new byte[]{-103,-87,94,107,0,42,-41,-126,-105,-91,-83,87,123,21,62,-34,-103,58,119,-76,21,31,54,-53,-111,-105,-86,64,104,30,42,-34,-20,-116}, 201))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{18,-77,-16,45,-114}, 50) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-1,-69,-105,117,91,39,0,-23}, 179) : (days + com.pp.gossiphub.Guard.d(new byte[]{-91,-32,-94,-101,114}, 133))) + com.pp.gossiphub.Guard.d(new byte[]{94,-75}, 126) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-112,-117,-117,123,69,40,15,-96}, 176) : com.pp.gossiphub.Guard.d(new byte[]{1,4,58,8,-12,-33,-66,-119,48}, 33)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{53,-6,-60,-86,-46,90,85,54}, 118)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{4,35,-78,-3,-104,-65,46,97,37,8,-17,-57,-69,-126,38,110,33,26}, 84), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-58,-110,54,48,-17,14,-85,-71,-85,-52,35,72,97,89,37,-60,-27,-37,97,7,32,62,90,-101,-37,-4,-30,120,16,81,-44}, 21), com.pp.gossiphub.Guard.d(new byte[]{111,43,2,-27,-15,-51,-72,-36,112,95,32,88,-12,-39,-91,-99,118,86,112}, 35))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,89,21,-78,-76,114,-111,54,58,46,74,-116,11}, 152) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{46,75,-109,-53,-20,-42,-88,71,96,68,-28,-123,-3,-127,38,50,94,123,66,-5,-100,-34,-104,49,14,53,83,-108,18,-79,-42,35,78,106,97,-21,-116,-26,-120,33,10,37,66,-70,-62,-25,-34,-97,56,13,-4,27,-68,-84,-72,-47,38,85,114,77,50,-47,-10,-64,110,11,114,11,-84,-123,-88,-64,1,69,97,71,34,-63,-26,-9,-98,59,3,59,92,-125,-40,-16,-15,117,18,99,-46,-15,-106,-29,-114,43,18,43,76,-106,-56,-31,-50,101,3,68,-62,-31,-122,-91,-66,-37,34,91,124,83,56,-41,-16,-45,116,21,109,17,-73,-80,-82,-54,11,-117,42,79,-121,-57,-32,-13,100,5,106,1,-90,-96,30,-67,-38,30,90,126,117,-9,-112,-6,-108,53,12,49,86,-102,-50,-22,-31,107,12,86,8,-95,-103,-91,-62,46,66,102,103,31,-72,-94,124,-101,60,44,56,81,-90,-43,-13,-14,114,23,120,-50}, 206),
                com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-27,-107,-65,-106,107,17,35,26,-2,-35,-93,-103,126,90,104}, 57) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-80,-53,-85,-101,101,72,47,71}, 144) : com.pp.gossiphub.Guard.d(new byte[]{-104,-77,-109,99,93,48,23,-30,-98}, 184)) + com.pp.gossiphub.Guard.d(new byte[]{75,-39,-56,-66,-126,38,76,48,67,-19,-45,-32,-85,-97,109,28,26,25,-19,-47,-95,-105,97,81,115,60,-2,-57,-17,-116,104,64,36,29,-88}, 107)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-126,-52,-19,-4,105,14,111,6,-93,-101,99,-126,39,37,95,121,112,-4,-99,-11,-103,62,9,54,83,-127,-45,-11,-4,112,9,81,13,-86,-108,-86,-49,37,71,97,98,-28,-123,-35,65,96,57,43,61,90,-85,-38,-2,-7,119,16,125,-44,59,115,50,4,-26,-40,-84,-104,110,10,7,7,-16,-113}, 207), com.pp.gossiphub.Guard.d(new byte[]{123,58,12,-2,-64,-76,-128,118,18,31,31,-8}, 58))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-41,-111,55,34,46,75,-93,-53,-20,-41,104,1,83,5,-93,-82,-94,-57,31,127,24,98,28,-67,-105,-71,-33,16,86,115,107,51,-46,-9,-55,111,8,87,12,-84,-89,-87,-50,28,70,98,99,45,12,111}, 20), com.pp.gossiphub.Guard.d(new byte[]{-1,-66,-120,114,76,56,12,-2,-40,-78,-44,88,87,40,94,-95,-128}, 190)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,96,-18,-117,-38,-117,44,1,40,65,-71,5,-92,-59,7,65,103,82,30,-69,-109,-69,-36,39,88,113,99,-11,-109,-34,-110,55,47,47,72,-78,-52,-19,-57,105,15,64,6,-93,-69,99,-126,39,53,95,120,77,-4,-100,-37,-103,62,31,-10,-35,85,80,38,24,-26,-50,-70,-120,44,101,37,30,-95}, 177), com.pp.gossiphub.Guard.d(new byte[]{107,42,28,-18,-48,-92,-112,102,2,15,15,8}, 42))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{-12,-73,-121,123,71,49,27,-25,-62,-94,-53,108,72,33,11,-29,-63,-22,-61,82,77,37,62,13,-8,-100,-72,-107,105,65,119,29,-16,-51,-13,-109,127,84,111,15,-18,-40,-94,-100,104,92,34,70,-24,-59,-83,-105,96,76,83,39,83}, 181));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-57,108,13,122,9,-81,-96,102,-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-14,-7,115,20,78,16,-87,-111,-83,-54,38,74,110,111,-25,-128,-38,68,99,4,84,0,89,-82,-35,-6,-41,122,30,83,-41,62,118,56,28,-31,-44,-7}, 47), com.pp.gossiphub.Guard.d(new byte[]{49,-3,-33,-68,-117}, 114)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,10,33,70,87,51,-35,-6,-53,122,30,89,23,-80,-86,116,-109,52,16,48,73,-79,-51,-22,-58,106,15,118,7,-96,-94,-92,-59,58,-127,32,121,105,-3,-102,-27,-102,63,63,55,80,-76}, 100), com.pp.gossiphub.Guard.d(new byte[]{97,1,35,-95,-7,-123,-90,92,7,2,32,-46,-22,-127,-92,32,82,113,25,57}, 47))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-54,97,6,23,-13,29,-70,-117,-70,-34,25,87,112,106,52,-45,-12,-38,112,8,69,13,-86,-125,-86,-50,15,-121,38,67,-111,-61,-27,-31,96,57,19,61,90,-91,-38,-1,-44,119,17,82,-44,-13,-108,-3,-112,40,35,45,74,-92,-54,-17,-60,103,0,124,4,-91,-100,-95,-58,-49,-66,93,122,110,-6,-97,-24,-105,48,25,52,84,-107,-47,-10,-57,-79}, 36), com.pp.gossiphub.Guard.d(new byte[]{18,22,-17,-105,-94,-102,52,102,33,20,-80,-64,-96,-51,66,68,36,68,-38,-56,-87,-111,36,115,42,14,-18,-6,-51}, 90)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{112,9,65,13,-86,-84,106,-119,46,12,38,66,-113,-61,-28,-55,96,56,57,-3,-82,116,85,45,88,119,16,127,20,-75,-116,-79,-42,28,78,106,115,-21,-116,-9,72,103,0,106,4,-91,-100,-95,-57,-32,126,27,116,27,-68,-122,-72,-46,50,-107,52,85,-74,-47,-10,-61,110,10,75,-53,-22,-113,-50,-121,32,15,36,69,-86,-63,-26,-32,94,125,26,84,26,-65,-65,119,-106,51,49,51,85,-100,-48,-23,-63,109,10,117,10,-81,-126,-89,-63,2,-124,35,68,-71,-64,-103,-14,93,124,29,77,25,-65,-80,-74,-45,58,-97,-14,17,-74,-123,-82,-54,1,75,108,89,-24,-127,-8,-123,34,36,34,71,-72,63,-34,-5,-17,-69,90,127,111,-9,-112,-21,-108,53,53,49,86,-82,14,-83,-54,39,74,110,101,-25,-128,-11,-124,37,28,33,70,118,-2,-101,-64,91,122,31,77,23,-80,-123,-76,-43,54,81,119,104,46,-51,-22,-63,106,15,118,7,-96,-107,-92,-59,46,65,103,88,30,-69,-108,-69,-33,61,-78,-35}, 144)
                        + com.pp.gossiphub.Guard.d(new byte[]{45,74,-93,-54,-17,-64,-86,70,99,84,-29,-123,-64,-128,-39,1,-99,60,93,-79,-39,-1,-4,118,19,124,19,-75,-74,112,-113,40,58,44,76,-115,-55,-18,-55,-90,69,98,90,-30,-122,-51,-65,-40,50,92,125,68,-7,-98,-62,89,117,18,84,18,-73,-104,-81,-56,17,76,108,109,-23,-114,-46,-122,34,41,35,68,-98,0,-33,-8,-25,124,29,100,25,-66,-123,-74,-46,21,-109,50,87,-123,-49,-24,-35,108,13,110,9,-81,-96,102,-123,34,11,34,71,-65,-1,-104,-57,-100,60,61,57,94,-89,22,3,36,-5,-35,-65,-107,72,79,42,13,-85,74,111,69,-25,-128,-5,-124,37,18,33,71,114,-2,-101,-58,-101,61,56,56,80,-119,-43,-14,-51,114,23,98,-49,-18,-117,-55,-117,45,36,40,65,-87,-59,-30,-35,98,7,106,63,89,-102,28,9,21,-10,-52,-9,22,-77,-79,-77,-44,57,-112,47,72,-104,-52,-19,-38,105,15,64,-58,85,116,99,46,-55,-16,-97,62,91,-80,-37,-3,-12,120,17,121,21,-78,-97,-78,-41,41,79,104,83,-20,-115,-6,73,104,1,83,5,-94,-109,-94,-58,1,127,24,117,-58}, 205),
                com.pp.gossiphub.Guard.d(new byte[]{120,58,84,-9,-37,-93,-107,108,90,109,62,-28,-59,-67,-56,99,67,49,1,-32,-42,-92,-124,-33,113,83,124,15,-14,-48,-85,-41,102,93,59,29,-9,-97,-16,-74,97,88,108,8,-21,-57,-24,-127,116,64,33,15,-5,-127,-94,-83,-111,106,79,62,90,-8,-44,-69,-42,114,85,62,23,-30,-100,-17,-98,127,69,40,3,-25,-49,-21,-58,100,74,39,66,-14,-59,-53,-85,-115,60,92,47,16,-4,-46,-91,-43,124,86,32,20,-66,-91,-60}, 54)
                        + com.pp.gossiphub.Guard.d(new byte[]{18,10,-92,-47,-73,-113,32,115,87,43,25,-69,-35,-72,-107,114,22,60,26,-7,-41,-78,-124,102,65,35,76,-28,-60,-23,-119,39,104,42,10,-82,-16,-82,-113,-117,62,89,57,13,-13,-38,-67,-37,54,92,58,0,-26,-48,-68,-125,46,66,57,25,-86,-37,-83,-124,105,72,41,6,-20,-59,-91,-69,-34,75,108,51,21,-9,-35,-112,-105,114,85,115,4,-8,-62,-69,-101,108,64,107,15,-25,-34,-82,-108,106,74,46,7,-17,-44,-97,-87,-108,104,83,122,43,-9,-40,-94,-43,113,93,51,19,-4,-54,-86,-41}, 70)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{33,-58,-35,-69,-99,119,118,49,8,-17,-115,-97,-114,126,92,56,71,-63,-48,-83,-121,103}, 119)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{46,17,-16,-45,-79,-37,47,48,74,115,17,-2,-107,-87,-120,99,67,55,17,-4,-44,-78,-33,62,31}, 70));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{52,-32,-39,-93,-128,100,75,45,72,-47,-49,-73,-112,118,67,45,64,59,-5,-53,-75,-104,127,25,112,33,-58,-35,-69,-99,119,118,49,8,-17,-124}, 112)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{59,6,-27,-64,-68,-44,34,3,63,68,-28,-51,-24,-123,42,16,119,85,-72,-107,-116,-20,-50,45,2,117,75,-84}, 83));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-29,-114,43,4,43,77,-124,-56,-31,-63,-91,68,101,119,-31,-122,-113,-66,-38,29,91,124,81}, 17), com.pp.gossiphub.Guard.d(new byte[]{-10,-72,-100,97,84}, 181)));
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
