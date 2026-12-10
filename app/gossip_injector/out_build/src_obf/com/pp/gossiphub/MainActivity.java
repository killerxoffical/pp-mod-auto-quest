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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-119,-17,-41,82,80,55,83,-96,-127,-30,-39}, 185));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{66,-90,-112,-117,-117,110,12,121,90,-69,-98}, 114));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{60,-34,-2,-30,-68,66,99,31}, 114).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{23,55,-39,-101,-121,-69,92,102}, 89) : com.pp.gossiphub.Guard.d(new byte[]{102,28,61,-59}, 52);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{-108,-12,-62,69,69,92,126,79,-84,-119,-20}, 164);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{12,-27,-38,-69,-114,118,77,37,17,-32,-50,-78}, 107);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{26,19,-24,-55,-80,-120,55,126,52,6,-15,-35,-93}, 93);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-94,-117,127,75,46,13,-24,-59,-94,-107,43,67,44,17,-14,-55,-49,-74,-100,110,89,53,11}, 83);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{28,59,-86,-27,-128,-73,38,-57,-60,-63,-94,-32,-93,-85,-105,107,89,123,55,-10,-36,-9,-90,116,90,54,30}, 76);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{62,-60,-27,-99}, 108);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-8,-58,55}, 201);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{7,-32,-48,-66,-100,98,76,56,2,-27,-57,-112}, 115),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-104,-113,106,93,53,15,-15,-35,-29,-76,100,82,86,56,20,-1,-38,-82,-112,119,89}, 203))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{122,32,12,-18,-57,-81,-55,124,72,102,19,-31,-47,-85,-121,121,63,95,45,12,-69,-45,-73,-116,114,81,39,29,-25,-53,-1,-48,95,66,40,13,-8,-49,-23,-116,104,81,43,8,-20,-61,-91,-64,-98,112,89,124,18,-12,-54,-84,-106,122,89,116,7,-6,-44,-16,-128,104,75,37,8,-29,-56,-92,-57,86,117,100,47,-54,-15,-32,-98,-82,86,18}, 47))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{119,41,25,-5}, 50), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{-92,-59,40,65,103,82,30,-69,-116,-69,-36,38,88,113,91,-11,-110,-20,-110,55,57,-17,14,-85,-126,-85,-51,2,72,97,71,37,-60,-27,-8,97,6,1,62,91,-82,-37,-3,-8,-72,85,86,97,52,-45,-12,-26,112,8,73,13,-86,-123,106,-119,46,52,-26,5,-94,-101,-94,-58,7,127,24,66,28,-67,-68,-71,-34,61,-106,53,82,-124,-46,-9,-50,111,8,74,12,-83,-117,105,-120,33,0,37,67,-124,-62,-25,-10,-97,57,60,60,93,-78}, 68),
                com.pp.gossiphub.Guard.d(new byte[]{-64,-35,-85,-101,101,78,61,73,-59,-56,-94,-128,36,-63,-62,-11,-96,-35,-52,-78,-117,104,95,121,31,-10,-37,-80,-121,63,18,33,2,-26,-51,-88,-97,43,12,105,38,-24,-56,-24,-74,108,77,53,64,12,-5,-55,-87,-117,58,94,45,30,-14,-48,-89}, 144))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-107,-60,79,106,17}, 166));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{82,-57}, 114) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{23,14,-29,-56,-20,-87,101,70,59,19,-29,-41,-28,-80,119,72,52,58}, 80));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{69,99,68,47,-63,-26,-2,-98,59,3,59,92,-76,-40,-15,-56,117,18,84,18,-73,-120,111,-114,43,20,43,77,-120,-56,-31,-42,101,2,86,2,-90,-83,-33,-8,-54,124,29,101,25,-66,-109}, 165), com.pp.gossiphub.Guard.d(new byte[]{-124,-7,-73,87,103,25,44,-53,-115,-97,-82,73,124,26,34,-62}, 181))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-56,-62,-84,-122,96,91,47}, 141) : com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-43,120,17,104,21,-78,-79,-78,-41,34,79,104,83}, 59)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{36,14}, 65) : com.pp.gossiphub.Guard.d(new byte[]{-30,-15}, 128);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-32,-48,-49,-127,-111,125,85,61}, 129), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-71,40,107,14,53}, 202));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{-56,-17}, 190));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-55,122,31,79,23,-80,-78,-76,-43,58,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,100,-125,36,36,32,121,91,-3,-102,-9,-102,63,6,-9,22,-77,-100,-77,-44,53,80,104,111,-19,-118,-29,74,105,14,66,6,-94,-87,-93,-60,46,64,25,96,29,-70,-82,-70,-33,38,87,112,124,-12,-107,-6,-111,55,34,46,75,-109,11,-86,-49,30,71,97,100,-28,-123,-16,-127,39,30,94,123,84}, 61), com.pp.gossiphub.Guard.d(new byte[]{-34,-59,-84,-124,41,65,41,70,-22,-42,-29,-127,115,69,94,42,24,-68,-38,-6,-105,125,64,118,20,-9,-48,-67,-124,126,91}, 141)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{42,78,-81,7,-90,-61,37,67,100,94,-32,-71,-109,-67,-38,37,90,127,127,-9,-112,-19}, 202), com.pp.gossiphub.Guard.d(new byte[]{-114,-2,-71,89,109,19,58,-35}, 191)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-47,98,7,87,63,88,-102,-36,-3,-46}, 37), com.pp.gossiphub.Guard.d(new byte[]{127,34,13,-25,-120,-114,-120}, 44)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,21,60,93,-66,-39,-1,-10,118,19,124,-45,-14,-105,-43,-113,41,32,44,77,-91,-55,-18,-39,102,3,81,3,-92,-97,-96,-7,-9,125,26,115,26,-66,-75,-73,-48,10}, 127), com.pp.gossiphub.Guard.d(new byte[]{-118,-102,98,71,49,1,-93,-29,-94,-125,-112,107,83,40}, 201)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,121,-2,-101,-10,-101,60,17,56,81,-88,-43,-14,-61,-78,81,118,71,-18,-117,-14,-117,44,7}, 193), com.pp.gossiphub.Guard.d(new byte[]{-29,-81,-106,116,79,35,24,-96,-47,-33,-80,-103}, 167)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{84,126,8,-96,-115,-115,-121,111,81}, 49));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-26,96,57,16,61,91,-100,-38,-1,-1,119,16,103}, 35), com.pp.gossiphub.Guard.d(new byte[]{122,51,28,-11,-41,-6,-72,124,83,36,16,-25,-64}, 63)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{78,94,51,24,-36,-36,-73,-104,113,91,120,22,-5,-34}, 32));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,26,47,72,-77,-52,-19,-46,105,14,84,6,-94,-69,-93,-60,63,64,25,110,29,-69,-74,-70,-33,57}, 114), com.pp.gossiphub.Guard.d(new byte[]{-120,-106,101,70,35,28,-32,-43}, 216)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-8,-71,-6,-107,22,23,54,115,-80,-45,-48,-51,108,45,110,9,-118,-117,-86,-25,36,71,68,65}, 26));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-58,107,12,119,8,-95,-98,-91,-62,16,66,102,127,31,-72,-125,-68,-35,42,89,127,122,-10,-109,-11,83,114,23,120,15,-88,-110,-84,-51,60,73,111,106,-26,-125,-34,-125,36,30,32,121,90,61,-36,-3,-17,121,30,103,22,-78,-75,-77,-44,57}, 46), com.pp.gossiphub.Guard.d(new byte[]{120,53,23,-2,-34,-92,-104,52,99,51,2,-29,-40,-95,-97,104}, 59)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-119,10,11,42,103,-92,-57,-60,-63,96,33,98,61,126,-65,-34,-37,-40,123,56,117,20,-107,-106}, 107));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-16,116,20,95,17,-74,-128,-82,-53,50,75,108,124,-24,-127,-8,-123,34,42,34,71,-88,-1,-103,-48,-100,61,37,-7,24,-79,-110,-75,-45,27,82,119,64,-17,-120,-14,76,107,12,92,8,-95,-106,-91,-61,2,66,103,72,-33,-4,-69,-50}, 55), com.pp.gossiphub.Guard.d(new byte[]{8,24,-20,-55,-77,-125,37,101,32,1,-18,-43,-47,-86,-35,58,27,22,22,-5,-36,-10,-79,113,69,59,18,-11,-113,44,107,-98}, 75))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,14,59,92,-114,-40,-15,-15,117,18,123,-46,-15,-106,-38,-114,43,28,43,77,-120,-56,-31,-50,-91,70,69,112}, 126), com.pp.gossiphub.Guard.d(new byte[]{70,93,52,28,-79,-7,-95,-50,-17,-86,-39}, 21))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,124,3,-92,-127,-96,-7,-63,125,26,78,-38,-7,-98,-48,-106,51,26,51,85,-106,-48,-23,-23,109,10,121,-54,-23,-114,-56,-122,35,8,35,68,-125,0,-33,-8,-41,124,29,100,25,-66,-113,-74,-45,7,83,117,110,-16,-119,-16,-115,42,27,42,78,-123,-57,-32,-60,-92,67,100,71,-32,-71,-127,-67,-38,51}, 134), com.pp.gossiphub.Guard.d(new byte[]{105,52,18,-9,-58,-79,-45,119,95,36,10,-4,-115,-83,-53,124,72,36,14,-30,-123,-95,-114,99,72,44,127,31,-13,-40,-5,-118,120,75,36,1,-6,-58,-73,-36}, 57))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,0,41,78,-71,-58,-29,-36,99,4,82,0,88,-127,-35,-6,-59,122,31,104,23,-79,-72,-76,-43,51,-111,48,73,-101,-51,-22,-59,106,15,98,7,-96,-80,-92,-60,15,65,102,104,30,-70,-69,123,-102,62,20,-9,22,-77,-79,-77,-44,4,80,104,99,-19,-118,-4,-118,47,24,39,65,-126,-60,-27,-46,-95,64,25,103,29,-70,-97,-70,-34,31,-105,54,83,-83,-45,-12,-35,112,8,73}, 108), com.pp.gossiphub.Guard.d(new byte[]{-29,-77,-126,99,88,33,31,-24,-117,-89,-100,123,83,102,7,-31,-125,-93,-107,32,115,91,60,15,-17,-102,-17,-40,116,94,52,6,-14,-47,-91,-107,125,93,99}, 179))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,127,20,-75,-116,-79,-42,55,78,107,127,-21,-115,-42,-120,33,24,37,66,-77,-62,-26,-19,-97,56,28,-4,27,-68,-97,-72,-48,23,85,114,108,-14,-106,-37,79,110,11,98,11,-83,-82,-88,-63,52,69,99,100,-30,-121,-24,-65,-40,34}, 151), com.pp.gossiphub.Guard.d(new byte[]{41,-7,-60,-91,-126,123,65,54,2,-80,-53,-95,-51,98,68,62,73,-27,-58,-78,-122,108,13}, 121))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-125,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-17,121,30,105,22,-77,-67,-77,-44,57,80,104,99,-19,-118,-44,74,105,14,99,6,-94,-84,-93,-60,49,64,25,97,-35,-4,-99,-29,-103,62,45,54,82,-103,-45,-12,-22,112,8,73,-61,34,5}, 200), com.pp.gossiphub.Guard.d(new byte[]{88,72,60,25,-29,-33,-69,-109,51,83,50,19,-32,-37,-93,-104,37,4,103}, 27))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,50,127,24,74,28,-67,-67,-71,-34,63,-106,53,82,-86,-46,-9,-22,111,9,64,12,-83,-79,-87,-49,0,-120,-21,-54}, 66), com.pp.gossiphub.Guard.d(new byte[]{50,-23,-8,-48,-76,-110,124,26,48,22,-71,-104,-5}, 97)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-106,-125,97,92,54,28,-27,-39,-84,-113,121,69,36,4,-87,-50,-90,-113,105,65,39}, 215) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-104,49,51,53,83,-98,-46,-9,-33,111,8,115,12,-83,-128,105,-120,33,0,37,67,-124,-62,-25,-10,-97,57,60,60,93,-78,25,119,87,118,19,126,19,-75,-68,-80,-55,62,77,106,84,-22,-113,-27,-121,32,26,36,69,-117,1,104,-65,-40,47,92,125,109,-7,-98,-48,-106,51,28,-13,18,-73,-85,-81,-56,51,76,108,118,-23,-114,-7,-122,35,35,-22}, 120),
                com.pp.gossiphub.Guard.d(new byte[]{46,-17,-39,-83,-109,124,79,119,55,-27,-60,-13,16,-111,-110,111,44,-1,-61,-68,-103,108,8,0,7,-24,-63,-80,-62,39,0,120,43,20,-8,-34,-87,-39,48,121,57,85,-40,-36,-75,-104,126,6}, 126))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-119,46,15,38,67,-84,14,-94,-57,48,127,25,92,28,-67,-91,121,-104,49,26,53,82,-83,18,-79,-42,39,78,107,72,-21,-115,-56,-120,33,14,-27,4,-91,-91,-95,-58,-10,126,27,64,27,-68,-121,-72,-47,38,-107,52,85,-85,-47,-10,-35,110,10,75,-53,45,121,58,2,-16,-52,-95,-108,34,96,48,47,89,-67,92,125,92,-7,-98,-24,-106,50,43,51,85,-106,16,-81,-56,26,76,108,109,-23,-114,-23,70,101,2,113,2,-89,-97,-33,-8,-59,124,28,87,25,-66,-88,118,-107,50,32,-14,-89,64,71,33,3,-23,-20,-85,-114,105,7,-90,-61,60,67,101,102,-32,-71,-95,-67,-38,29,90,127,82,55,-42,-13,-29,115,20,111,16,-87,-87,-83,-54,42,-118,41,78,-95,-58,-30,-29,99,4,87,0,89,-70,-35,-5,-4,-70,89,126,93,-10,-109,-22,-109,52,1,48,73,-94,-51,-21,-20,106,15,96,7,-93,-127}, 105),
                com.pp.gossiphub.Guard.d(new byte[]{56,-6,-38,-2,-128,126,95,59,78,-30,-34,-21,-124,108,95,103,16,-20,-41,-86,-106,110,82,0,126,41,-3,-53,-6,-34,72,69,51,3,-3,-42,-91,-47,81,95,62,74,-84,-54,-88,-122,126,66,102,17,-21,-125,-89,-103,112,115,81,47,25,-69,-35,-72,-107,114,69,121,84,-29,-64,-72,-109,106,93,109,74,-85,-39,-84,-100,114,86,101,3,-10,-53,-91,-123,-116,62,91,53,9,-23,-51,-10}, 118)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{55,80,-65,-44,-12,-1,113,22,127,14,-85,-120,-85,-52,54,72,97,121,-27,-126,-4,66,97,6,58,62,90,-111,-37,-4,-42,120,17,104,21,-78,-90,-78,-41,46,79,104,100,-20,-115,-30,-119,47,42,38,67,-101,3,-94,-58,39,127,24,66,28,-67,-123,121,-104,49,23,53,82,-84,-46,-9,-35,111,8,115,12,-83,-83,-87,-50,63,70,98,99,35,-62,-25,-46,-97,56,40,-4,27,-68,-100,-72,-47,40,85,114,102,-14,-105,-4,-113,41,42,-20,9,-118,-67,104,-121,32,32,36,69,-86,-63,-25,-46,-98,59,19,-5,26,-65,-109,-73,-47,30,84,117,90,-15,-105,-56,78,109,10,121,10,-81,-65,-89,-64,2,68,101,74,33,-64,-103,-53,-99,58,11,58,95,-86,-41,-15,-14,-76,83,116,93,-16,-120,-61,-115,42,25,42,79,-99,7,-90,-61,61,67,100,77,-32,-72,-71,-67,-39,63}, 215),
                com.pp.gossiphub.Guard.d(new byte[]{50,-9,-42,-68,-45,115,82,51,0,-5,-61,-72,-53,99,90,104,20,-14,-41,-83,-128,118,77,57,127,18,-14,-33,-80,-97,125,24,35,25,-75,-123,-13,-106,116,70,38,13,-24,-126,-21,-89,124,68,51,15,-88,-64,-90,-108,104,67,90,126,17,-13,-36,-77,-105,56,94,37,85,-10,-33,-67,-110,123,74,42,67}, 119))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,111,28,-67,-83,-71,-34,16,86,115,92,51,-46,-9,-56,111,8,102,12,-83,-104,115,72}, 159), com.pp.gossiphub.Guard.d(new byte[]{53,-20,-61,-83,-121,101,0,86,48,71,-68}, 102)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{9,40,-73,-6,-99,-92}, 89));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-128}, 183) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-24,-59,-94,-58,65,69,48,10,-29,-49,-34,-84,-103}, 106));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{123,31,51,-42,-1,-102,-68,86}, 56)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{4,13,-17,-2,-54,-76,-110,124,26,29,17,-28,-58,-71,-107,106}, 66), com.pp.gossiphub.Guard.d(new byte[]{28,22,-8,-33,-80,-109,119,95,121,88,-69}, 95));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{118,60,29,-30,-60,-17,-85,99,75,34,4,-20}, 52), com.pp.gossiphub.Guard.d(new byte[]{20,62,14,-67,-1,-77,-97,122,83}, 64));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,12,72,96,107,-27,-126,-20,-126,39,30,95,120,104,-4,-100,-41,-103,62,40,54,83,-85,-45,-12,-36,-80,79,104,122,-20,-116,-51,-119,46,9,38,67,-68}, 75), com.pp.gossiphub.Guard.d(new byte[]{5,0,-19,-6,-98,-111,-107,120,95,55,11,-14,-59}, 66)), com.pp.gossiphub.Guard.d(new byte[]{-15,-64,-66,125,73,53,13,-1}, 193));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-113,110,78,55,127,56,-15,-45,-70,-114,112,86,48,86,-47,-35,-96,-126,125,81,54}, 196));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{46,28,-1,-48,-69,-98,125,13}, 94) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-47,96,56,63,61,90,-124,26,-71,-34,13,86,114,115,-13,-108,-60}, 35), com.pp.gossiphub.Guard.d(new byte[]{77,81,50,8,-69,-7,-79,-99,116,93}, 31)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-16,-101,61,56,56,81,-82,-43,-13,-2,114,23,79,-49,-18,-117,-55,-117,45,36,40,65,-87,-59,-30,-35,98,7,85,63,89,-112,-36,-3,-62,121,31,80,22,-77,-116}, 30), com.pp.gossiphub.Guard.d(new byte[]{-5,-73,-104,101,65,116,50,-15,-46,-75,-100,125}, 185)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,24,41,78,-71,-58,-29,-29,99,4,121,0,88,-103,-35,-6,-45,122,30,85,23,-80,-115}, 108), com.pp.gossiphub.Guard.d(new byte[]{-20,-42,-67,-104,114,72,63,10}, 160)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,90,14,-86,-84,107,-118,47,59,-25,6,-93,-108,-93,-60,62,64,25,127,29,-70,-124,-70,-33,54}, 145), com.pp.gossiphub.Guard.d(new byte[]{110,33,26,-15,-127,-26,-1,-84,120,88,62,31,-12}, 37)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-54,-40,-80,-98,125,75,57,26,-74,-99,-108,-79,126,80,51,4,-29,-62,-94,-114,115,28,124,78}, 158), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,125,-9,-111,-40,-108,53,29,49,86,-79,-50,-21,-51,107,12,103,8,-95,-103,-91,-62,43,-126,33,70,106,-2,-101,-12,-101,61,52,56,81,-119,-43,-14,-51,114,23,69,15,-87,-96,-84,-51,21}, 186), com.pp.gossiphub.Guard.d(new byte[]{18,31,-31,-38,-84,-113,127,10,8,12,-22,-49,-85}, 81)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-60,-110,54,55,47,72,-93,12,-85,-52,49,72,97,88,-27,-126,-13,-126,38,45,95,120,103,60,-37,-4,-20,120,17,102,21,-77,-78,-78,-41,56,-127,-32,-61}, 21), com.pp.gossiphub.Guard.d(new byte[]{36,-13,-44,-90,-112,122,17,55,14,-29,-56,-65,-59,36,7}, 119)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-97,101,91,45}, 204));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{103,48,72,-53,-49,-89,-106,98,80,56}, 42));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,83,21,-78,-101,-78,-41,34,79,104,83,-20,-115,-51,-119,46,15,-26,5,-94,-76,-94,-58,7,127,24,115,-36,-5,-100,-54,88,119,16,103,20,-75,-116,-79,-42,8,78,107,84,-21,-115,-50,-120,33,14,37,67,-114,-62,-25,-40,95,126,27,100,27,-68,-122,-72,-47,15,85,115,126,-14,-105,-59,79,110,11,89,11,-84,-103,-88,-64,7,69,98,75}, 152), com.pp.gossiphub.Guard.d(new byte[]{70,77,61,17,-79,-1,-95,-126,100,66,46,74,-50,-55,-86,-125,118,4,101,66,-51,-55,-36,-69,-109,111,94}, 21)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,27,50,87,-76,-49,-23,-20,108,13,98,-55,-24,-127,-47,-123,35,36,34,71,-82,51,30,-67,-38,49,90,126,117,-9,-112,-27,-108,53,12,49,86,-120,-50,-21,-44,-85,74,111,123,39,-58,-29,-42,99,4,127,0,89,-103,-35,-6,-61,122,30,95,23,-80,-99,-76,-44,31,81,118,87,46,-51,-22,-45,106,14,69,7,-96,-70,-92,-60,15,65,102,112,30,-69,-126,-69,-36,6,88,113,72,-11,-110,-21,82,113,22,127,14,-85,-109,-85,-52,34,72,96,107,-27,-126,-13,-126,38,39,95,120,75,60,-37,-4,-20,120,17,102,21,-78,-105,-78,-42,23,-113,46,75,-109,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,42,-65,94,123,105,-5,-100,-23,-104,48,55,53,82,-69}, 117), com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-82,-35,104,84,122,11,-3,-47,-92,-112,103,91,114,22,-15,-62,-85,-98,32,11,58,27,-31,-60,-93,-106,36,5,98,19,-27,-2,-46,-87,-107,118,95,121,20,-2,-43,-80,-102,96,87}, 160)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-47,-8,-114,-100}, 130));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-93,-82,-94,-57,47,127,24,99,28,-67,-112,121,-104,49,14,53,83,-108,-46,-9,-17,111,8,114,12,-83,-88,-87,-50,63}, 136), com.pp.gossiphub.Guard.d(new byte[]{-107,-93,66,17,3,42,-38,-7,-123,-91,77,122}, 212)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,26,54,83,-86,-45,-12,-58,112,9,112,-51,35,11,6,8,-26,-64,-77,-124,99,70}, 121), com.pp.gossiphub.Guard.d(new byte[]{-46,-36,-78,-100,111,88,63,18,-74,-102,-12,19,-76,-100,-80,-55,48,77,106,92,-22,-113,-10}, 158))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{91,124,85,-8,-111,-24,-107,50,49,50,87,-94,-49,-24,-45,-84,73,76,123,40,98,40,2,-24,-54,-79,-119}, 187) : com.pp.gossiphub.Guard.d(new byte[]{43,-29,-53,-89,-125,122,64,103,-124,3,54,-29,2,-89,-116,-33,-8,-61,124,29,88,25,-66,-123,-74,-45,42}, 110));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{94,52}, 59) : com.pp.gossiphub.Guard.d(new byte[]{-94,-79}, 192);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-35,-109,-121,107,71,47}, 111), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-2,-44}, 155).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{16,21,-24,-44,-36,-74,-104,120,27,46,22,-72,-14,-72,-110,120,90,33,25}, 67) : com.pp.gossiphub.Guard.d(new byte[]{98,7,108,63,88,-93,-36,-3,-8,121,30,101,22,-77,-118,115,-110,55,29,47,72,-77,-52,-19,-35,105,14,121,-58,-27,-126,-39,-126,39,30,95,120,79,-4,-100,-37,89,120,17,111,21,-77,-84,-78,-42,23,79,104,118,-20,-116,-51}, 130)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,88,-13,-108,-17,-112,41,44,45,74,-71,-54,-17,-42,-89,70,99,119,35,-62,-25,-25,-97,56,63,60,93,-86,-39,-1,-16,118,19,72,19,-76,-114,112,-113,40,2,44,76,-115,-55,-18,-14,102,2,79,3,-92,-119,-96,-8,-11,-67,92,125,66,-7,-98,-7,-106,50,43,-13,18,-73,-102,-81,-56,61,76,109,85,-23,-114,-21,-122,35,20,35,69,-116,-64,-103,-6,-99,58,19,-6,25,-66,-94,-74,-45,36,83,116,85,-16,-120,-55,77,108,13,96,9,-82,-103,-90,-61,52,67,100,77,-32,-72,-71,-67,-38,51,90,124,92}, 182), com.pp.gossiphub.Guard.d(new byte[]{125,58,5,-1,-55,-95,-56,101,67,49,19,-26,-57,-81,-64,-70,112,90,48,18,-23,-47,-8,-47,54,119,53,29,-11,-35,-79,-49,111,67,53,31,-29,-60,-83,-55}, 46)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-63,-87,-113,104,77,57,7,-95,64,25,75,29,-70,-117,-70,-33,42,87,113,114,52,-45,-12,-61,112,8,69,13,-86,-68,-86,-50,3,-121,38,67,-67,-61,-28,-33,96,57,57,61,90,-70,26,-71,-34,2,86,115,68,-13,-107,-48,-112,41,6}, 137), com.pp.gossiphub.Guard.d(new byte[]{62,-4,-48,-74,-46,87,92,32,15,-7,-59,-91,-115,41,100,40,1,-22,-124,-84,-116,33,109,86,48,20,-15,-46,-96,-100}, 118))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-94,-124,106,79,33,24,-29,-11,-95,-127,99,67,26,6,-10,-64,-93,-116,-102}, 209), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{45,9,-7,-38,-74,-115,112,104,62,28,-16,-42,-115,-109,101,77,44,1,-23}, 94), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-78,-112,52,124,28,80,-80,-30,-89,-125,101,70,35,19,-19,-121,38,67,-111,-61,-28,-47,96,56,57,-3,28,-67,-120,-71,-33,28,86,115,99,-13,-107,-38,-112,41,30,-19,12,-83,-74,-87,-50,57,70,98,123,-29,-124,-42,-128,-39,32,93,123,100,58,-39,-1,-35,-69,85,115,88,50,-47,-10,-61,110,11,114,11,-84,-103,104,-121,32,58,36,68,-113,-63,-26,-16,-98,59,2,59,92,-77,24,-73,-48,0,84,117,66,-15,-106,-3,-114,42,43,-21,10,-81,-125,-89,-64,58,68,101,82,-31,-121,-72,126,-99,58,61,58,95,-96,-41,-16,-39,116,20,85}, 152), com.pp.gossiphub.Guard.d(new byte[]{32,-18,-62,-96,-60,76,108,96,64,43,-1,-51,-4,-109,115,93,60,18,-8,-107,-74,-122,112,83,60,10,-82,-52,-66,-114,107,9,124,74,-77,-35,-28,-105,109,1,50,58,13,-23,-45,-87,-97}, 104)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{81,81,51,19,-75,-5,-107,-76,49,-46,-49,-52,-83,-31,-94,-124,96,69,46,28,-32,-124,35,68,-108,-64,-103,-18,-99,58,9,58,94,-97,23,-74,-45,63,83,117,124,-16,-119,-4,-115,43,32,42,79,-105,-57,-32,-38,100,5,64,-63,-32,-71,-116,-67,-37,16,90,127,111,-9,-111,-34,84,115,20,119,16,-88,-87,-83,-54,29,74,111,86,-25,-128,-23,-124,36,37}, 25), com.pp.gossiphub.Guard.d(new byte[]{-117,-117,101,69,31,17,59,-38,-101,56,121,-70,23,16,25,-5,-46,-90,-104,126,72,110,15,-7,-55,-88,-123,109,7,53,17,-27,-38,-79,-63,118,118,77,52,30,-9,-33}, 195))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{97,3,76,107,12,108,8,-95,-104,-91,-62,22,66,103,82,31,-71,-70,124,-101,60,19,56,80,-101,-43,-14,-36,114,23,110,15,-88,-123,-84,-52,13,73,110,85,-26,-126,-61,67,-49,-56,-82,-74,-109,116,70,62,90,121,30,77,22,-77,-118,-77,-44,59,80,105,92,-19,-117,-52,74,105,14,117,6,-94,-81,-93,-60,22,64,24,85,-35,-4,-99,-30,-103,63,58,54,83,-127,-45,-11,-4,112,9,126,13,-86,-108,-86,-49,32,-121,38,67,-95,-61,-27,-26,96,57,43,61,91,-100,26,-71,-34,37,86,114,117,-13,-108,-60,-112,41,17,45,75,-108,-54,-18,-17,-89,70,99,75,-29,-124,-1,-128,-39,50,93,123,124,58,-37,-40,-29,-74,85,114,65,-14,-106,-37,-113,40,58,44,76,-127,-55,-18,-41,-90,69,98,127,-30,-121,-2,-65,-39,2,92,125,109,-7,-98,-23,-106,50,43,-13,18,-73,-102,-81,-56,61,76,109,64,-23,-114,-9,70,101,3,105,-49,-31,-121,-108,126,-99,58,23,58,95,-90,-41,-16,-59,-76,83,116,110,-16,-120,-61,-115,42,4,42,79,-74,-57,-32,-49,-92,67,100,116,-32,-71,-114,-67,-38,41,90,126,127,55,-42,-13,-34,115,21,92,16,-87,-127,-83,-54,53,74,111,64,-25,-127,-62,-124,37,16,-31,0,89,-104,-35,-6,-41,122,31,102,23,-80,-123,116,-109,52,39,48,72,-113,-51,-22,-39,106,14,79,-57,-26,-125,-21,-125,36,31,32,121,82,-3,-101,-36,91}, 46),
                com.pp.gossiphub.Guard.d(new byte[]{-100,-126,108,70,103,41,-53,-120,-29,-81,104,78,86,51,20,-26,-34,-6,-102,119,90,38,25,-15,-57,-73,-99,105,15,38,4,-24,-50,-71,-55,124,79,35,69,-26,-42,-96,-125,108,122,30,52,31,-12,-44,-7,26,-105,-94,117,5,-26,-37,-78,-101,99,87,109,24,-22,-38,-23,-100,111,71,49,68,-16,-46,-82,-108,-33,42,16,105,91,-18,-48,-75,-110,101,21,32,28,-78,-61,-75,-128,126,72,34,75,-2,-63,-83,-57,118,68,42,6,-18,-128}, 203)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-48,-114,42,45,43,76,-69,-56,-31,-34,-91,68,101,113,33,-64,-103,-26,-99,58,5,58,95,-78,-41,-15,-2,116,21,98,17,-73,-94,-82,-53,19}, 17), com.pp.gossiphub.Guard.d(new byte[]{25,35,-60,-26,-102,-56,33,6,22,49,-45,-14,-114,-78,-85}, 77)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-18,106,14,69,7,-96,-118,-92,-59,60,65,102,126,30,-69,-110,-69,-36,38,88,113,94,53,-44,-11,-25,113,22,103,14,-86,-95,-85,-52,22,72,97,88,-27,-126,-42,-126,38,45,95,120,98,60,19,14,28,-12,-46,-79,-121,117,94,123}, 45), com.pp.gossiphub.Guard.d(new byte[]{-32,-83,-113,116,126,93,41,92,-38,-34,-76,-111,121,22,125,32,-10,-34,-76,-105,125,79,32,69}, 163))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,24,41,78,-71,-58,-29,-29,99,4,121,0,88,-103,-35,-6,-45,122,30,85,23,-80,-115,116,-109,52,34,-16,15,-88,-70,-84,-52,13,73,110,73,38,-59,-30,-49,98,7,127,63,88,-91,-36,-4,-9,121,30,115,22,-77,-118,-77,-44,33,80,105,81,-19,-118,-17,74,105,14,97,6,-94,-93,-93,-60,23,64,24,95,29,-70,-109}, 108), com.pp.gossiphub.Guard.d(new byte[]{14,16,26,-16,-99,-112,-110,121,92,54,4,-13,-107,-112,-106,102,80,57,3,-3,-115,-22,-53,77,72,37,2,-11}, 65))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,124,-8,-111,-2,-107,50,1,50,87,-82,-49,-24,-22,108,13,98,-55,-24,-127,-45,-123,35,46,34,71,-81,-1,-104,-29,-100,61,37,57,94,-87,-42,-13,-58,115,20,70,-48,-17,-120,-34,76,107,12,79,8,-95,-116,-91,-62,34,66,102,103,31,-72,-94,124,-101,60,1,56,81,-87,-43,-14,-22,114,22,93,15,-88,-72}, 187), com.pp.gossiphub.Guard.d(new byte[]{-107,-100,106,64,98,46,-18,-13,-41,-77,-103,59,121,56,12,-10,-38,-70,-109,51,20,113,37,-1,-54,-84,-104,110,89}, 198))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,40,66,102,109,31,-72,-113,-68,-36,17,89,126,104,-10,-109,-21,-109,52,51,-16,15,-88,-121,-84,-52,7,73,110,72,-26,-125,-6,-125,36,9,32,120,121,-3,-102,-23,90,121,30,123,22,-77,-100,-77,-43,28,80,105,73,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41}, 69), com.pp.gossiphub.Guard.d(new byte[]{-2,-80,-108,105,92,120,54,-11,-63,-67,-123,119,17,22,3,-31,-52,-72,-126,100,78,104,55,-25,-53,-95,-113}, 189))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-6,-112,40,35,45,74,-71,-54,-18,-29,103,0,90,4,-91,-99,-95,-58,-3,-66,93,122,81,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-57,110,10,75,11,-84,-101,104,-121,32,9,36,69,-86,-63,-25,-46,-98,59,27,-5,26,-65,-127,-73,-47,10,84,116,117,-15,-106,-44,-114,42,43}, 19), com.pp.gossiphub.Guard.d(new byte[]{-56,-63,-93,-118,126,64,38,0,-90,-43,-91,-115,103,77,96,60,18,-14,-49,-66,-98}, 142)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-68,-61,-27,-26,96,57,33,61,90,-99,-38,-1,-46,-73,86,115,99,-13,-108,-17,-112,41,41,45,74,-86,10,-87,-50,20,-122,37,66,-106,-62,-25,-50,-97,56,2,60,93,-109,-39,-2,-33,118,19,107,19,-76,-82,-80,-55,49}, 198), com.pp.gossiphub.Guard.d(new byte[]{111,30,46,-52,-24,-9,-79,64,125,23,55,-62,-112,-23,-50,78,99,6,39,-36,-26,-114,-78,92}, 60)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-123,-94,121,95,33,11,-54,-51,-84,-117,41,-56,-31,-34,101,3,68,2,-89,-65,-33,-8,-5,124,29,112,-39,-8,-111,-63,-107,50,13,50,87,-105,-49,-24,-52}, 211), com.pp.gossiphub.Guard.d(new byte[]{60,-39,-64,-88,-120,96,99,34,5,-32,-128,-20,-69,-119,105,75,122,62,-19,-34,-78,-112}, 106))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{18,-19,-52,-89,-123,47,27,124,6,-65,-35,-86,-63,125,92,63,31,-21,-51,-88,-128,102,11,114,83}, 122)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,18,62,91,-94,-37,-4,-55,120,16,91,21,-78,-87,-78,-42,17,79,105,114,-20,-115,-12,-119,46,21,-26,5,-94,-126,-94,-57,63,127,24,112,28,-67,-124,-71,-34,16,86,115,76,51,26,7,32,-25,-63,-93,-119,76,75,46,9,-82}, 129), com.pp.gossiphub.Guard.d(new byte[]{-36,-64,-70,-109,115,68,40,67,-58,-60,-74,-74,-99,120,28,115,44,-55,-48,-72,-104,112,115,50,21,-16,-103}, 138))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-6,-59,-92,-97,125,23,99,68,-2,-121,-91,-126,41,70,107,87,-74,-106,-7,-22,-51,47,15,106,67,-74,-118,-29}, 146)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,44,40,65,-83,-59,-30,-36,98,7,120,63,88,-94,-36,-4,-27,121,30,105,22,-77,-122,115,-110,55,37,47,72,-93,-52,-19,-43,105,14,78,6,-93,-116,-93,-60,62,64,25,65,29,-70,-124,122,81,-52,-46,-70,-112,115,65,51,28,-71}, 107), com.pp.gossiphub.Guard.d(new byte[]{-33,-37,-70,-100,49,115,32,3,-32,-39,-91,-125,125,81,103,78,-47,-63,-81,-121,102,82,94,51,84}, 149))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{125,64,39,2,-30,-118,-32,-63,121,2,38,15,-90,-49,-88,-119,98,72,38,18,-19,-63,-58,-82,-110,117,85,46,17,-7,-44,-67}, 21)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,58,62,91,-73,-37,-4,-58,120,17,110,21,-78,-116,-78,-42,15,79,104,83,-20,-115,-8,73,104,1,83,5,-94,-115,-94,-57,63,127,24,84,28,-67,-110,-71,-34,40,86,115,107,-13,-108,-18,80,111,8,90,12,-84,-89,-87,-50,55,70,98,101,-29,-124,-21}, 129), com.pp.gossiphub.Guard.d(new byte[]{119,51,18,-12,-103,-105,-111,112,92,55,26,-13,-35,-16,-84,97,64,33,30,-28,-64,-68,-98}, 61))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{-44,-48,-66,-101,127,16,2,1,-23,-55,-15,-54,92,70,43,15,-24,-51,-73,-121,101,0,126,61,30,-7,-56,-87,-39,48,118,58,25,-76,-12,-77,-100,117,92,110,56,-30,-57,-91,-118,99,66,34,69,102,35,96,-63,78,112,30,17,19,-4,-45,-73,-47,29,119,37,4,-87,-110,-127,-96,47,98,5,60,-85,-21,-83,-123,110,72,101,18}, 149) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{56,23,-76,-11,54,-109,-14,-77,101,70,34,9,-84}, 24) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{90,43,-21,-37,-91,-120,111,9,1,35,-68,-123}, 80) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,1,67,101,108,-32,-71,-111,-67,-38,37,90,127,109,-9,-112,-21,-108,53,59,49,86,-89,-50,-22,-31,107,12,86,-46,39}, 70), com.pp.gossiphub.Guard.d(new byte[]{91,90,59,24,-29,-37,-96,-55,50}, 26)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,69,-29,-124,-2,-128,-39,51,93,122,69,-6,-97,-33,-105,48,13,-12,19,-76,-125,-80,-55,27,-105,-20,11,-84,-111,-88,-63,19,69,99,110,-30,-121,-16,-65,-40,34,92,124,101,57,16,-73,-47,50,-108,51,84,-80,-48,-23,-47,109,10,102,10,-81,-106,-89,-64,2,68,101,90,40,42}, 166), com.pp.gossiphub.Guard.d(new byte[]{-49,-49,-65,-127,100,67,101,40,-20,-63,-86,-38,-33,95,94,40,18,-20,-36,-8,-33,39,21,16,22,-28,-40,-77,-118,46,98,34,7,-13,-128,-62}, 139)) +
                com.pp.gossiphub.Guard.d(new byte[]{88,72,39,76,-75,-28,-125,-46,93,120,31,78,-5}, 25) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-83,-116,41,106,-85,8,103,36,-16,-51,-81,-122,33}, 141) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{110,-57,-57,-73,-119,-100,123,29,21,63,-96,-103}, 100) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,39,33,71,114,-2,-101,-13,-101,60,7,56,81,-125,-43,-14,-51,114,23,89,15,-88,-123,-84,-52,7,73,110,120,38,-59,-30,-47,98,7,87,63,88,-101,-36,-3,-13,121,30,72,-42,-11,-110,-58,-110,55,0,47,73,-116,-52,-19,-62}, 100), com.pp.gossiphub.Guard.d(new byte[]{-56,-52,-91,-114,117,107,30,28,31,-8,-43,-84,-106,99}, 132))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,71,-12,-107,-59,-111,54,41,46,75,-123,-53,-20,-10,-88,71,96,93,-28,-123,-20,-127,39,18,94,123,86,-5,-100,-15,-104,48,59,53,82,-69,18,-79,-42,54,78,106,115,-21,-115,-50,-120,33,61,37,67,-124}, 183), com.pp.gossiphub.Guard.d(new byte[]{-10,-83,-124,108,68,36,127,17,-24,-56,-5,-103,117,93,54,24,-7,-51,-3}, 165))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-118,-85,87}, 166));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{25,59,-48,-7,-108,-76}, 85));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-13,-105,48,10,52,85,-120,-47,-10,-47,110,11,124,11,-84,-111,-88,-63,40,69,99,97,-30,-121,-7}, 26), com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-128,110,84,36,58,26,-67,-6,-66,-101,109,77,37,19,-26}, 165))));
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
                com.pp.gossiphub.Guard.d(new byte[]{117,49,5,-15,-42,-31,-83,-102,112,72}, 38), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-37,111,9,64,12,-83,-104,-87,-49,12,70,99,123,-29,-124,-2,-128,-39,28,-99,60,93,-76,-39,-1,-16,118,19,124,19,-75,-80}, 50), com.pp.gossiphub.Guard.d(new byte[]{107,32,4,-21,-35,-24,-86,99,75,49}, 45)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,0,42,78,-123,-57,-32,-41,100,4,73,1,-90,-128,-34,-5,-61,123,28,91,-40,-9,-112,-5,-108,52,53,49,86,-89,-50,-22,-19,-85,74,111,68,-25,-128,-19,-124,36,47,33,70,88,62,-35,-6,-62,122,30,71,23,-79,-78,-76,-43,9,81,119,104}, 109), com.pp.gossiphub.Guard.d(new byte[]{43,-32,-60,-85,-99,97,73,33,69,-55,-58,-84,-108,32,80,120,27}, 109))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{60,-23,-49,-75,-39,87,121}, 125), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-46,-43,-66,-105,49,27,111,35,-24,-62,-66}, 149), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,43,64,24,83,29,-70,-117,-70,-33,39,87,112,88,-12,-107,-19,-111,54,38,-18,13,-86,-123,-86,-50,3,71,96,68,36,-63,-62,-11,-96,127,24,82,28,-67,-67,121,-104,49,33,53,83,-108,-46,-9,-34,111,8,82,12,-83,-107,105,-120,33,51,37,67,-124,-62,-25,-56,-97,56,3,-13,27,-68,-65,-72,-47,62,85,114,65,-14,-105,-59,79,110,11,89,11,-84,-103,-88,-63,56,-123,36,69,-86,-63,-25,-40,-98,59,59}, 67), com.pp.gossiphub.Guard.d(new byte[]{47,-20,-40,-86,-110,127,78,120,58,-7,-47,-79,-45,-16,-79,-60,79,-55,-52,-95,-114,42,103,39,19,-90,-11,-79,-111,97,73,33,44,27,-7}, 127))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{69,98,101,-30,-121,-22,-65,-40,53,92,125,69,57,-40,-15,-34,117,18,108,18,-73,-86,-81,-55,10,-116,43,76,-79,-56,-31,-54,-91,68,101,73,-31,-122,-128,-66,-37,6,91,124,71,-8,-111,-26,85,116,21,65,-47,-16,-119,-39,-115,42,21,42,79,-113,-57,-32,-60,-92,67,100,71,-32,-72,-71,-67,-38,13,90,127,92,-9,-111,-46,84,115,20,123,16,-87,-112,-83,-54,59,74,111,68,-25,-127,-62,-124,37,10,33,69,91,62,-35,-6,-20,122,30,95,23,-80,-101,-76,-43,13,81,118,80,46,-51,-22,-37,106,15,118,7,-96,-115,100,-125,36,52,32,121,78,-3,-102,-1,-102,62,63,-9,22,-77,-115,-77,-44,35,80,104,105,45,-52,-19,-40,105,14,121,6,-93,-93,-93,-60,57,64,24,89,29,-70,-109,-70,-34,21,87,112,77,52,-45,-12,-28,112,9,113,13,-86,-125,-86,-50,15,-121,38,67,-111,-61,-27,-31,-96,127,24,88,28,-68,-73,-71,-34,56,86,115,74,-13,-108,-60,-112,40,35,45,74,-108,-54,-17,-41,103,0,104,4,-92,-91,-95,-58,-32,-66,93,122,110,-6,-97,-24,-105,49,52,52,85,-70,11}, 165),
                com.pp.gossiphub.Guard.d(new byte[]{88,94,60,30,-24,-49,-65,-54,104,68,43,70,-29,-63,-94,-106,116,82,90,45,93,-70,-101,-67,-116,113,83,51,85,-10,-42,-66,-98,103,1,110,47,-7,-46,-22,-120,40,87,42,4,-22,-125,-83,-109,32,126,93,41,21,-19,-37,-83,-99,55,79,58,1,-31,-110,-67,-103,108,75,35,31,-18,-118,-94,-115,126,6,49,11,-93,-41,-81,-116,-112,125,86,124,55,-5,-52,-74,-108,126,21,114,83,-64,-60,-66,-49,108,88,56,31,-27,-57,-69,-35}, 17)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,87,23,-80,-93,-76,-43,58,81,118,80,46,-51,-22,-2,106,15,119,7,-96,-115,-92,-60,3,65,102,119,-34,53,94,16,27,-22,-48,-9,-39,53,122,50,21,-16,-44,-17,-63,45,126,36,9,-30,-51,-77,-49}, 154), com.pp.gossiphub.Guard.d(new byte[]{63,-23,-62,-6,-73,119,64,118,-105,20,17,-14,-72,126,92,58,12,-30,-33,-22,-88,125,83,41,69,-49,-58,-69}, 125))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,58,62,90,-111,-37,-4,-42,120,17,104,21,-78,-110,-78,-41,62,79,104,82,-20,-115,-30,73,104,1,83,5,-94,-117,-94,-58,13,127,24,66,28,-67,-124,-71,-34,2,86,114,121,-13,-108,-50,80,-89,-18,-113,-128,106,73,34,5,-24,-56,-96,-99,54,22,104}, 129), com.pp.gossiphub.Guard.d(new byte[]{63,-12,-44,-83,-103,116,66,117,53,-9,-33,-72,-98,47,6,13,46,-25,-53,-86,-125,106,73,43,1,-6,-105,-11,-55}, 124))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,62,77,106,84,-22,-113,-23,-121,32,26,36,69,-84,1,-96,-7,-21,125,27,80,26,-65,-103,119,89,-75,84,117,64,-15,-106,-15,-114,43,43,43,76,-79,-56,-32,-31,101,2,107,2,-90,-83,-33,-8,-59,-68,91,124,95,-8,-111,-23,-107,50,27}, 80), com.pp.gossiphub.Guard.d(new byte[]{-49,-39,-65,-97,124,85,119,58,-4,-41,-74,-100,98,85,111,37,-24,-43}, 157))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-17,-92,110,64,37,23,-21,-49,-89,-1,-87,124,78,53,19,-9,-33,-16,-42,58,20,-77,-44,61,80,104,99,-19,-118,-28,-118,47,22,39,64,-83,4,-93,-60,42,64,25,97,29,-70,-82,-70,-34,21,87,112,77,52,-45,-12,-18,112,8,79,13,-86,-103,106,65,-38,-56,-87,-111,45}, 200), com.pp.gossiphub.Guard.d(new byte[]{-121,-119,-121,62,26,31,19,-1,-40,-84,-98,120,82,116,36,-13,-61,-66,-122,96,74,107,75,-91,-119,-119,-124,101,74,49,13,-10,-127,-126,-66,-112,61,20,9,21,-10,-52,-2}, 193))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{43,76,-88,-56,-32,-31,101,2,92,2,-89,-98,31,-66,-37,9,91,125,116,-8,-111,-28,-107,50,12,50,86,-113,-49,-24,-45,108,13,122,-58,-24,-127,-64,-123,34,11,34,71,-121,-1,-104,-11,-100,61,2,57,95,-102,-42,-13,-21,115,20,99,-48,-17,-120,-40,-116,45,26,41,79,-128,-58,-29,-9,-93,66,103,76,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-4,83,114,23,118,15,-87,-86,-84,-51,28,73,110,89,-26,-125,-10,-125,37,38,-32,-113,-110,124,69,123,61,-8,-43,-78,-123,53,-44,-11,-54,113,22,113,14,-85,-85,-85,-52,33,-123,39,64,-125,-60,-27,-21,97,6,32,-2,29,-70,-88,122,-103,62,22,54,83,-85,-45,-12,-36,112,9,112,13,-86,-84,-86,-49,48,-120,38,67,-127,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-39,-73,86,115,114,-13,-108,-42,-112,41,15,45,74,-76,10,-87,-50,55,70,99,91,-29,-124,-7,-128,-40,25,93,122,100,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38,-105}, 203),
                com.pp.gossiphub.Guard.d(new byte[]{-59,-51,-22,-117,105,73,102,21,-31,-47,-79,-120,115,107,77,125,29,-3,-50,-68,-118,55,117,57,17,-14,-64,-15,-76,110,90,44,67,-39,-49,-96,-122,116,82,36,8,-17,-114,-31,-110,-102,109,88,40,91,-54,-43,-71,-114,54,114,53,30,-9,-62,-16,-114,123,89,35,70,-26,-58,-81,-114,104,5,111,67,-61,-59,-32,-106,-70,61,23,123,62,-4,-50,-66,-107,112,20,26,54,-79,-40,-86,-100,104,22}, 140)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,110,4,-91,-99,-95,-58,-22,126,26,81,27,-68,-127,120,-105,48,25,52,84,-97,-47,-10,-64,110,11,114,11,-84,-127,104,72,-90,69,98,75,-30,-121,-28,-65,-39,28,92,125,82,57,-40,-15,-41,117,18,108,18,-73,-99,-81,-56,51,76,109,109,-23,-114,-1,70,101,2,69,2,-89,-89,-33,-8,-36,124,29,101}, 135), com.pp.gossiphub.Guard.d(new byte[]{-61,-51,-69,-62,67,65,81,126,82,-68,-3,-88,-100,107,95,118,49,-15,-59,-69,-110,117,15,7,41}, 133))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,76,-13,-107,-36,-112,41,0,45,74,-75,-54,-17,-40,103,1,72,4,-91,-67,97,-128,-39,38,93,123,124,-6,-97,-11,87,118,19,120,19,-75,-68,-80,-55,33,77,106,85,-22,-113,-35,-121,32,35,36,69,-88,1,-96,-7,-19,-67,92,125,74,-7,-98,-24,-106,51,12,51,85,-100,-48,-23,-15,109,11,64,10,-81,-104,103,78,-41,-53,-84,-106,40}, 182), com.pp.gossiphub.Guard.d(new byte[]{-12,-85,-124,118,87,98,50,-31,-23,-37,-3,-66,122,89,50,13,-25,-106,-13,-44,65,87,34,4,-32,-36,-88,-52,35,120,38,7,-13,-113}, 167))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-116,45,63,41,79,-104,-58,-30,-29,99,4,105,-49,31,-72,-113,-68,-36,29,89,126,90,-10,-110,-45,-109,52,3,-16,15,-88,-127,-84,-51,52,73,110,96,-26,-125,-18,-125,36,31,32,121,70,61,-36,-3,-17,121,30,103,22,-77,-118,-77,-44,33,-112,47,72,-117,-52,-19,-3,105,15,64,-58,-27,-126,-5,-126,38,39,95,120,80,60,-37,-4,-40,120,16,81,21,-78,-84,-78,-41,46,-113,46,75,-96,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,21,127,24,91,28,-67,-112,121,-104,49,6,53,82,-83,-46,-9,-26,111,9,76,12,-83,-126,105,-118,7,50,-27,4,-91,-72,-95,-58,-63,126,27,91,27,-68,-117,-72,-48,17,-107,52,84,-75,17,-80,-55,17,77,107,102,-22,-113,-25,-121,32,27,36,69,-88,-63,-25,-40,94,125,26,93,26,-65,-81,-73,-47,18,84,117,66,49,-48,-23,-21,109,10,103,10,-81,-112,-89,-63,8,68,101,71,-31,-122,-127,-66,-38,3,-101,58,95,-77,-41,-16,-54,116,21,98,17,-73,-88,110,-115,42,4,42,78,-113,-57,-32,-63,100,4,69,-63,-32,-71,-108,-67,-38,37,90,127,72,-9,-112,-7,-108,52,53,49,86,-89,20}, 108),
                com.pp.gossiphub.Guard.d(new byte[]{119,45,3,-15,-45,-41,-79,-119,60,92,59,20,-3,-105,-91,-108,98,86,114,23,-7,-61,-85,-98,44,73,47,15,-25,-43,-93,-59,72,70,52,4,-20,-65,-4,-92,-116,122,73,42,88,-72,-106,-105,-101,124,65,37,80,109,46,89,-52,121,79,58,28,-24,-44,-96,-60,106,76,97,81,95,-22,-36,-84,-37,123,87,33,3,-1,-40,-79,-55}, 36)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,13,32,120,115,-3,-102,-12,-102,63,6,55,80,-128,-44,-11,-12,113,22,101,-50,-19,-118,-29,-118,47,23,39,64,-83}, 99), com.pp.gossiphub.Guard.d(new byte[]{30,26,-7,-46,-83,-121,54,102,53,5,-9}, 92))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,53,68,101,93,-31,-122,-121,-66,-38,17,91,124,102,-8,-112,-35,-107,50,3,-14,17,-74,-70,-82,-53,60,75,109,104,-24,-127,-18}, 71), com.pp.gossiphub.Guard.d(new byte[]{73,95,42,12,-8,-60,-80,-44,64,83,39,21}, 27))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,26,53,83,-98,-46,-9,-33,111,8,97,12,-83,-109,-87,-50,57,70,99,84,-29,-123,-58,-128,-39,46,-99,60,93,-78,-39,-2,-56,118,18,75,19,-76,-97}, 120), com.pp.gossiphub.Guard.d(new byte[]{-119,-113,-120,62,73,51,91,-49,-54,-67}, 193))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-50,-22,-53,-91,-118,-18,-92,102,83,43,7,-21,-126,-122,-113,-116,109,84,44,91,-46,-40,-86,-107,121,71,116,88,-78,-2,-96,-118,96,13,28,10,-28,-52,-92,-64,38,-59,-30,-7,98,7,126,63,88,-73,-36,-3,-56,121,31,80,-42,-11,-110,-60,-110,54,55,47,72,-93,-52,-20,-19,105,14,119,-58,-27,-126,-48,-126,39,10,95,120,77,60,107,10,89,120,17,100,21,-77,-72,-78,-41,7,79,105,102,44,-53,-20,-13,104,1,116,5,-93,-92,98,-127,38,25,94,123,68,-5,-100,-11,-104,48,49,53,81,-73,56}, 46) +
                com.pp.gossiphub.Guard.d(new byte[]{77,107,67,36,9,-88,-63,42,69,98,93,-30,-121,-20,-65,-40,47,-100,59,92,-113,-40,-16,-9,117,18,97,18,-74,-73,111,73,-34,-43,-91,-119,41,105,43,10,-94,-124,35,68,-101,-64,-103,-32,-99,58,17,58,94,-103,-41,-16,-35,-76,-98,-20,-47,-16,-119,-17,-115,43,38,42,79,-72,-57,-32,-49,100,5,99,1,-90,-95,-34,-5,-11,123,28,113,-40,-9,-112,-16,-108,52,53,49,86,-102,-50,-22,-21,-85,-17,-89,-115,117,65,60,68,-84,-126,-126,-113,-106,112,78,124,84,-70,-22,-67,-123,96,80,116,48,-3,-40,-66,-49,33,13,11,14,-25,-38,-24,7,-96,-119,-92,-60,5,65,102,68,30,-70,-69,123,-102,63,16,55,80,-86,-44,-12,-19,113,23,72,-50,76,92,59,6,-16,-120,39,64,-87,-60,-27,-36,-95,-20,-48,-67,-106,60,109,59,21,-19,-46,-10,21,-78,-107,-78,-41,47,79,104,69,-20,-114,-18,99}, 173) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-41,-77,-100,-4,-87,124,74,33,19,-75,-9,-68,-101,127,23,111,-114,43,10,43,76,-74,-56,-32,-7,101,3,68,-62,-31,-122,-112,-66,-38,27,91,124,108,-8,-112,-35,-107,50,27,50,86,-101,15,-82,-53,3,75,108,71,-24,-127,-8,-123,34,42,34,71,-88,-1,-103,-48,-100,61,37,-7,-48,-9,-112,-6,-108,52,53,49,86,-95,-50,-21,-60,-85,-101,-7,-40,55,22,108,68,99,4,103,0,89,-95,-35,-6,-55,122,30,95,-41,-10,-109,-63,-109,52,15,48,73,-74,-51,-21,-26,106,15,87,7,-96,-117,-92,-59,60,65,102,111,-34,-3,-102,-34,-102,63,8,55,81,-104,-44,-11,-45,113,22,113,14,-85,-100,107,-118,47,16,39,64,-69,-60,-27,-46,97,7,50,62,91,-79,27,-70,-33,13,87,112,69,-12,-107,-32,-111,55,40,46,75,-117,11,97,88,-72,-105,-10,-43,36,-61,-28,-12,96,56,33,61,91,-100,-38,-1,-48,-73,86,115,103,51,-46,-9,-36,111,9,70,12,-83,-102,-87,-49,10,70,99,69,-29,-123,-58,-128,-39,46,-99,60,93,-113,-39,-1,-24,118,18,83,19,-76,-103,112,68,-69,-99,-4,-53,-22,-113,-30,-121,32,27,36,69,-82,-63,-25,-40,-98,59,20,-6,-16}, 64) +
                com.pp.gossiphub.Guard.d(new byte[]{69,99,73,44,1,103,30,55,-67,-3,-82,-114,118,24,7,26,-12,-51,-12,-46,-15,-106,-43,-114,43,18,43,76,-93,-56,-31,-44,101,3,68,-62,41,-64,-103,-26,-99,58,23,58,94,-103,-41,-16,-23,-76,-14,-101,-47,95,97,110,-115,42,18,42,79,-70,-57,-31,-30,-83,-125,34,71,-107,-1,-104,-29,-100,61,2,57,95,-102,-42,-13,-21,115,20,127,16,-87,-112,-83,-54,59,74,110,111,-25,-128,-11,68,99,4,68,0,89,-82,-35,-5,-10,122,31,121,23,-80,-117,-76,-43,34,-111,48,73,-88,-51,-21,-20,106,15,94,7,-95,-94,100,-125,36,36,32,121,97,-3,-101,-48,90,121,30,81,22,-77,-77,-77,-44,14,80,104,105,-19,-118,-27,74,105,14,107,6,-93,-102,-93,-60,41,64,25,96,29,-70,-105,-70,-34,31,-105,54,83,-121,19,-78,-41,40,79,104,83,-20,-115,-6,-119,47,42,38,67,-87,3,-94,-57,21,127,24,109,28,-67,-106,-71,-33,16,-105}, 165),
                com.pp.gossiphub.Guard.d(new byte[]{-67,-123,-22,-67,105,87,102,66,-56,-62,-73,-113,99,119,30,26,19,-24,-55,-80,-120,55,126,52,6,-15,-35,-93,-48,36,14,2,28,-18,-60,-23,-72,102,72,32,8,-92,-126,-75,-113,-33,109,85,51,12,-70,-51,-80,-110,54,90,34,22,-32,-35,-79,-106,32,39}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-57,40,104,54,0,-22,-125,-96,-108,98,125,82,56,92,-74,-124,-7,-33,68,79,59,23,-77,-13,-67,-100,40,14,96,82,-85,-38,-96,-117,108,6,0,10,-26,-48,-90,-103,-33,49,29,31,20,-13,-41,-85,-41,57,21,7,22,-32,-57,-75,-49,77,66,37,5,-86,-122,-24,-96,99,72,55,67,-81,-97,-32,-98,-114,109,80,34,90,-10,-54,-9,-70,122,87,56,82,-57,-47,-93,-101,104,2,65}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{-87,-105,-8,-48,69,80,38,5,-9,-111,-109,-128,103,67,107,75,-24,-58,-89,-108,114,86,100,6,-12,-60,-78,-90,-34,126,73,40,14,-10,-43,-78,-124,53,91,33,22,-12,-62,-17,-98,108,85,36,31,-3,-120,-17,-125,43,67,109,66,-86,-111,-113,-18,-51,44,20,9,28,-22,-63,-77,-36,52,21,114,19,-1,-64,-67,-103,127,11,40,6,-23,-43,-94,-59,103,76,43,15,-96,-5,-52,-78,-116,104,26,45,23,-73,-99,-32,-60,35,19,91}, 154) +
                com.pp.gossiphub.Guard.d(new byte[]{69,-66,-113,-102,-116,124,11,109,40,-63,-121,-121,-112,112,76,98,49,-20,-2,-57,-6,-36,51,78,44,10,-7,-59,-11,-109,97,87,52,30,-81,-17,-124,-52,68,100,96,72,-13,-55,-27,-121,113,67,39,20,95,-72,-99,-81,-98,104,79,61,87,-11,-64,-89,-121,125,92,53,29,-82,-62,-66,-113,111,91,59,71,-25,-48,-80,-116,111,64,52,54,29,-4,-48,-73,-125,56}, 113)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{101,32,85,-60,65,67,34,11}, 135));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,102,30,-70,-73,-69,-36,55}, 161), com.pp.gossiphub.Guard.d(new byte[]{15,9,-24,-63}, 71)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,23,127,25,90,28,-67,-108,-71,-34,47}, 66), com.pp.gossiphub.Guard.d(new byte[]{105,44,1,-18,-39}, 46)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-25,-98,58,59,59,92,-122,-40,-15,-55,117,18,81,18,-73,-120}, 33), com.pp.gossiphub.Guard.d(new byte[]{-53,-46,-94,-127,125,93,53,2}, 152)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-95,-116}, 195).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{64,48,47,33,-15,-35,-75,-99}, 33), com.pp.gossiphub.Guard.d(new byte[]{47,7}, 74)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-54,-75,-108,-113,109,7,115,84,-18,-105,-75,-110,57}, 162) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-63,-59,-91,-127}, 141), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-40,-68,-102,127,91,11,7,-9,-35,-75,-120,124,76,33}, 185), com.pp.gossiphub.Guard.d(new byte[]{-27,-40,-65,-102,122,18,104,73,-15,-118,-82,-121,46,98,83,63,30,-9,-42,-75,-105,125,78,99,65}, 141));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-80,-107,-102,109,73,3,25,-11,-51}, 131))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-65,-126,97,68,32,72,-66,-97,-69,-64,96,73,100,40,-27,-55,-92,-115,104,75,45,7,-8,-107,-117}, 215);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{37,24,-1,-38,-70,-46,40,9,49,74,-18,-57,-18}, 77) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{121,41,7,-17,-50,-70,-122,107,5,5,7,-17,-56,-82}, 45), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-47,-80,-109,103,75,41,51,-20,-53,-92,-115,116}, 178), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-5,-44,-87,-118,113,71,62,20,-26,-47,-67,-125}, 156), com.pp.gossiphub.Guard.d(new byte[]{15,8,-11,-42,-83,-109,34,105,33,45,28,-14,-50}, 72), com.pp.gossiphub.Guard.d(new byte[]{-95,-114,109,49,83,56,14,-4,-33,-66,-103,122,83,38,90,-12,-35,-94,-125,102,94,37,13,-7,-56,-90,-102}, 194),
                    com.pp.gossiphub.Guard.d(new byte[]{-122,-111,97,68,52,80,-52,-63,-92,-126,43,104,38,7,-12,-46,-27,6,-125,-128,97,37,17,-5,-49,-69,-126,58,-37,-40,-43,-74,-10,-69,-102,124,66,112,-115,14,15,-20,-84,111,68,59,71,100,37,102,-61,78,68,54,58,18,-67,94,91,88,57,121,30,86,-44,-63,-89,-99,49,96,35,15,-12}, 213), com.pp.gossiphub.Guard.d(new byte[]{-63,-3,-98,-92}, 147), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-124,-21,-46,85,85,44,78,-65,-100,-7,-36}, 180)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-4,-62,-81,-128,111,93,32,14,-14}, 142), com.pp.gossiphub.Guard.d(new byte[]{31,3,-24,-63,-84,-100,39,110,44,16}, 77), com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-54,-72,-107,126,81,39,92,-7,-39,-69}, 60),
                    com.pp.gossiphub.Guard.d(new byte[]{-115,-126,101,69,57,73,106,39,100,-59,86,76,33,10,-27,-21,-51,-3,30,-101,-104,121,43,-29,-41,-78,-111,51,112,40,0,-18,-35,-66,-52,-23,-86,-21,72,-58,-45,-79,-117,46,100,40,18,26}, 206), com.pp.gossiphub.Guard.d(new byte[]{31,35,-60,-2}, 77), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{107,77,-71,-4,-78,-107,53,6,99,64,-89}, 91)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{17,-7,-47,-96,-99,110,94,62,3,-6,-51,-75}, 114), com.pp.gossiphub.Guard.d(new byte[]{19,7,-17,-62,-65,-53,73,91,61,14,-11,-64,-74}, 80), com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,85,71,60,35,-30,-49,-88,-114,-104,48,126,52,26,-11,-54,-101,-123,99,92,39,22,-32}, 139),
                    com.pp.gossiphub.Guard.d(new byte[]{110,59,25,-29,-117,-119,-122,97,73,53,69,102,35,96,-63,70,106,91,49,92,-41,-43,-70,-109,55,-44,-43,-42,-77,-16,-66,-97,124,90,109,-114,11,8,-23,-92,98,80,32,8,-93,-32,-72,-112,-98,109,78}, 47), com.pp.gossiphub.Guard.d(new byte[]{15,51,-44,-18}, 93), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-51,72,78,41,73,-70,-105,-12,-45}, 175)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-75,-121,109,67,38,30,-3,-58,-96,-120,126}, 214), com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-108,124,95,37,73,-59,-50,-88,-128,118,3,22,24,-29,-16,-47,-77}, 175), com.pp.gossiphub.Guard.d(new byte[]{35,48,19,-77,-47,-94,-119,109,93,37,15,-31,-43,-76,-36,114,66,54,30,-7,-61,-90,-125,103,77,53}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{113,58,26,-30,-116,-120,-123,96,70,52,70,103,36,97,-62,70,69,82,45,93,126,59,120,-39,75,66,36,18,-15,-109,48,113,-78,15,2,8,-6,-50,-90,-55,74,94,54,4,-9,-48}, 48), com.pp.gossiphub.Guard.d(new byte[]{44,-46,-13,-113}, 126), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{95,-71,-115,-120,-114,105,9,122,87,-76,-109}, 111)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{30,-28,-62,-95,-117,100}, 110), com.pp.gossiphub.Guard.d(new byte[]{-27,-67,-99,50,123,49,2}, 181), com.pp.gossiphub.Guard.d(new byte[]{64,45,12,-82,-17,-41,-77,-46,113,91,52}, 35),
                    com.pp.gossiphub.Guard.d(new byte[]{59,-20,-52,-72,-42,86,91,58,28,-30,-112,45,110,-81,12,9,5,-26,-37,-77,-125,119,87,99,-128,1,2,-97,-115,-119,125,92,63,89,-38,-50,-90,-108,103,64,114,-109,16,13,-18,-84,121,95,37,68,-36,-58,-74}, 122), com.pp.gossiphub.Guard.d(new byte[]{-53,-9,-104,-94}, 153), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{125,85,-85,-18,-84,-117,39,20,117,86,-75}, 77)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{8,-7,-53,-82,-121,105,66,42,19,-19}, 108), com.pp.gossiphub.Guard.d(new byte[]{44,-11,-57,-94,-117,109,2,5,15,8,-16}, 104), com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,36,3,-20,-59,-111,-70,-113,125,92,53,23,-4,-40,-95,-101}, 199),
                    com.pp.gossiphub.Guard.d(new byte[]{41,-26,-63,-87,-107,37,-58,-61,-64,-95,-25,-38,-77,-114,60,-39,-38,-37,-72,-28,-94,-108,121,90,60,16,-80,77,78,79,44,120,62,8,-17,-62,-26,-89,125,83,35,18,-13,-65,92,93,94,59,123,44,12,-8,-101,-127,-107,99}, 106), com.pp.gossiphub.Guard.d(new byte[]{-45,-17,-16,-118}, 129), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{33,9,111,42,-24,-49,-21,-40,57,26,113}, 17)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{12,-5,-49,-67,-97,121,89,48}, 123), com.pp.gossiphub.Guard.d(new byte[]{61,-24,-34,-94,-114,106,72,39,88,-51,-63,-52,-86,-35,79,79,59,23,-4}, 106), com.pp.gossiphub.Guard.d(new byte[]{-19,-62,-95,-59,107,71,44,73,-25,-36,-87,-51,117,77,51}, 142),
                    com.pp.gossiphub.Guard.d(new byte[]{18,31,-26,-64,-66,-52,-23,-86,-21,72,-64,-61,-88,-105,35,-64,-63,-62,95,-37,-45,-71,-119,125,64,120,-107,22,23,-12,-92,115,71,53,79,-52,-44,-68,-118,121,90,104,-123,6,7,-28,-94,119,85,47,114,42,-4,-52}, 81), com.pp.gossiphub.Guard.d(new byte[]{3,63,-64,-6}, 81), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-125,-21,-47,84,74,45,77,-66,-101,-8,-33}, 179)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{52,4,-12,-50,-86,-109,120,93}, 87), com.pp.gossiphub.Guard.d(new byte[]{8,24,-24,-46,-66,-58,68,77,46}, 75), com.pp.gossiphub.Guard.d(new byte[]{47,4,-25,-121,-81,-122,107,64,106,0,-16,-64,-70,-90,-48,124,85,54}, 76),
                    com.pp.gossiphub.Guard.d(new byte[]{9,6,-31,-55,-75,-59,-26,-93,-32,65,-63,-14,-45,-78,-36,89,85,54,11,-29,-106,55,116,-79,18,22,21,-30,-35,-19,14,-117,-120,105,59,-13,-57,-94,-127,35,96,56,16,30,-19,-50,-4,25,-102,-101,120,54,-29,-63,-69,-34,70,80,32}, 74), com.pp.gossiphub.Guard.d(new byte[]{-24,-106,-73,67}, 186), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-77,-101,-31,-92,-102,125,29,110,75,-88,-113}, 131)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{59,15,-25,-49,-78,-113,107,66,49,13,-14,-44}, 75), com.pp.gossiphub.Guard.d(new byte[]{35,-9,-33,-73,-102,103,67,108,45,-8,-58,-69,-109,38,99,37,15,-18}, 115), com.pp.gossiphub.Guard.d(new byte[]{114,95,34,64,-3,-55,-91,-115,124,65,41,72,-29,-42,-84,-111,117,14,89,63,17,-16,-107,-66,-98}, 17),
                    com.pp.gossiphub.Guard.d(new byte[]{-120,-123,96,70,52,70,103,36,97,-62,68,78,90,44,26,-27,-101,-104,-106,119,68,34,85,118,51,112,-47,87,74,35,30,-84,73,74,75,40,116,50,4,-29,-58,-30,-93,121,111,95,46,15,-69,88,89,90,55,119,32,0,-4,-97,-123,-111,127}, 203), com.pp.gossiphub.Guard.d(new byte[]{-45,-17,-16,-118}, 129), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{34,8,112,43,-21,-50,-20,-39,58,27,126}, 18)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-84,-126,99,85,55,6,-29,-59,-87,-87,-101,111}, 200), com.pp.gossiphub.Guard.d(new byte[]{-108,-118,107,93,108,56,-17,-56,-24,-93,111,83,33,17}, 208), com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,76,34,3,-11,-118,-80,-121,96,14,91,55,11,-7,-55,-12,-99,127}, 172),
                    com.pp.gossiphub.Guard.d(new byte[]{42,-25,-50,-88,-106,36,-63,-62,-61,-96,-48,-58,-92,-101,126,84,121,58,-8,-39,-90,-128,51,-48,-47,-46,-81,-23,-88,-127,120,10,-85,-24,37,-122,-106,-112,98,69,36,64,61,-25,-51,-67,-120,105,25,-70,-9,52,-107,-107,-122,102,94,125,59,-17,-35}, 105), com.pp.gossiphub.Guard.d(new byte[]{-56,-10,-105,-93}, 154), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-113,-25,-35,88,94,57,89,-86,-121,-28,-61}, 191)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{70,43,14,-84,-52,-91,-83,-103,120,91,58,23,-4,-53,-7,-111,122,71,32,27,-31,-40,-82,-100,111,67,57}, 37);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{46,20,-7,-46,-67,-125,126,92,32}, 92).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{113,94,61,65,-4,-62,-81,-128,111,93,102,15,-17,-47}, 18);
        if (com.pp.gossiphub.Guard.d(new byte[]{59,31,-9,-38,-89,-112,96,68,57,28,-21,-33}, 88).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,94,74,51,46,-23,-54,-81,-117,99,13,1,9,-31,-16,-51,-98,-114,110,83,42,29,-27}, 144);
        if (com.pp.gossiphub.Guard.d(new byte[]{12,-4,-44,-68,-97,101,68,33,9,-29,-41}, 111).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,60,9,-4,-38,-88,-98,114,94,40,15,-87,-59,-73,-99,115,86,46,13,22,-16,-40,-82}, 213);
        if (com.pp.gossiphub.Guard.d(new byte[]{-63,-71,-127,100,76,33}, 177).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-85,-120,107,11,52,10,-20,-113,-86,-66,-109}, 200);
        if (com.pp.gossiphub.Guard.d(new byte[]{-10,-61,-79,-120,97,67,40,4,-3,-57}, 146).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{12,-31,-64,-30,-116,107,68,45,73,-30,-41,-91,-124,109,79,36,48,9,-13}, 111);
        if (com.pp.gossiphub.Guard.d(new byte[]{-65,-122,112,64,44,12,-18,-59}, 200).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-39,-71,-110,59,85,42,31,-65,-57,-93,-99}, 60);
        if (com.pp.gossiphub.Guard.d(new byte[]{-28,-44,-92,-98,122,67,40,13}, 135).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{41,6,-27,-119,-95,-124,105,70,108,2,-14,-2,-60,-92,-46,122,83,52}, 74);
        if (com.pp.gossiphub.Guard.d(new byte[]{80,90,48,26,-23,-46,-76,-97,106,88,37,1}, 32).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-119,125,89,49,0,-3,-35,-4,-105,98,64,61,25,-94,-51,-85,-123,100,9,34,2}, 125);
        if (com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-84,-104,116,67,36,0,-22,-44,-92,-110}, 139).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-79,-98,125,1,42,8,-23,-37,-28,-102,109,70,104,1,-19,-43,-89,-109,46,123,89}, 210);
        if (com.pp.gossiphub.Guard.d(new byte[]{84,61,2,-29,-58,-66,-123,109,89,40,6,-6}, 51).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-12,-39,-72,-38,126,87,35,23,-22,-55,-84,-127,110,89,103,15,-24,-43,-74,-115,115,74,32,18,29,-15,-49}, 151);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-102,123,78,54,13,-27,-47,-96,-114,114}, 171).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{30,-28,-55,-94,-115,115,78,44,16}, 108).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{46,4,-22,-59,-70,-117,117,83,44,23,-26,-48}, 77).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{0,-16,-40,-80,-85,-111,112,85,53,31,-21}, 99).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{11,-13,-41,-78,-106,123}, 123).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{11,-4,-52,-85,-124,100,77,39,16,-24}, 111).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{33,20,-30,-42,-70,-98,124,75}, 86).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{4,-12,-60,-66,-102,99,72,45}, 103).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{-8,-62,-88,-126,113,74,44,7,-14,-16,-51,-87}, 136).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{78,44,13,-9,-43,-96,-123,103,75,55,5,13}, 42).equals(k)) return 9;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{78,34}, 39))) item.put(com.pp.gossiphub.Guard.d(new byte[]{3,-19}, 106), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{116,94,46,12,-31,-55,-81}, 17), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{9,27}, 96), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{46,16,-20,-37,-77}, 90), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-96,-114,109,70,45,12,-17,-10,-90,-122,107,64}, 208), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-2,-52,-81,-128,107,78,45}, 142), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-46,-75,-67,-118,116,72,55,31}, 161), com.pp.gossiphub.Guard.d(new byte[]{-15,-76,-98,57,122,56,25,-26,-64,-13,16,-111,-110,111,47,-8,-40,-92,-54,89,68,38,31}, 188)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{58,25,-6,-35,-92,-123,74,89,60,22,-12}, 91), com.pp.gossiphub.Guard.d(new byte[]{-20,-110,-77,79}, 190)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{59,23,-26,-64,-116,-121,97,84,46,26,-24,-56}, 87), com.pp.gossiphub.Guard.d(new byte[]{119,81,-91,-32,-90,-127,33,18,15,108,75}, 71)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{-44,-79,-103,73,67,49,1,-31,-40,-65,-127,81,78,35,15,-17}, 185), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{51,16,-24,-61,-42,-80,-102}, 67));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-1,-115,-122,-115,100,82}, 155), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{59,73,-62,-34,-65,-114}, 95), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-40,-24,-54,70,77,36,18}, 188), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{76,116,86,-38,-58,-89,-106}, 40), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-89,-125,111,77,24,19,-10,-64}, 203), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{72,42,4,-28,-1,-35,-70,-119}, 36), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{29,121,68,-13}, 56), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-84,-120,102,67,39,40,-9,-42,-76,-111,102,81,53,78,19,-15,-34,-67,-105}, 205);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{68,39,0,-35,-60,-83,-66,-105,113}, 37), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,107,74,39,12,-41,-53,-81,-122,97,77,49,4,-13,-64,-44,-82,-109,117}, 144), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{86,53,1,-3,-59,-73}, 55), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-63,-69,-110,104,82,90,45,34,-3,-49}, 164), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-24,-103,62,34,54,83,-75}, 28), com.pp.gossiphub.Guard.d(new byte[]{121,59,16,-7,-44,-76}, 53));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,64,-15,-106,-15,-114,43,43,43,76,-94,-56,-31,-7,101,2,125,2,-89,-89,-33,-8,-45}, 180), com.pp.gossiphub.Guard.d(new byte[]{-40,-38,-76,-108,100,70,35,8}, 148));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-63,-17,-69}, 62) + d + com.pp.gossiphub.Guard.d(new byte[]{24,-73,-48,51,84,117,77,-15,-106,-25,78,109,10,103,10,-81,-106,-89,-64,16,68,101,93}, 56), com.pp.gossiphub.Guard.d(new byte[]{79,80,120,42}, 173) + d + com.pp.gossiphub.Guard.d(new byte[]{82,117}, 54) + h + com.pp.gossiphub.Guard.d(new byte[]{71,110,1,-23,-51,-66}, 47));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{84,73,103,51}, 182) + h + com.pp.gossiphub.Guard.d(new byte[]{18,-79,-42,23,78,107,68,-21,-115,-60,-120,33,57,37,66,-67,2,-95,-58,-45,126,27,98,27,-68,-84,-72,-47,41}, 50), com.pp.gossiphub.Guard.d(new byte[]{71,88,112,34}, 165) + h + com.pp.gossiphub.Guard.d(new byte[]{53,92,-9,-33,-65,-116}, 93));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-27,111,9,74,12,-83,-126,-87,-50,57,-119,37,66,-122,-62,-26,-19,-97,56,18,60,93,-92,-39,-2,-30,118,18,89,19,-76,-82,-80,-55,49,77,106,70,42,-55,-18,-49,102,2,67,3,-92,-90}, 50), com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-93,-42,84,87,39,27,-25,-43}, 153));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-78,-1,-104,-29,-100,61,61,57,94,-68,-42,-13,-21,115,20,111,16,-87,-87,-83,-54,37,-118,-31,8,-95,-120,-91,-61,4,66,102,127,31,-72,-125,-68,-35,60,-103,56,81,-96,-43,-13,-12,114,23,103,-49,-18,-117,-28,-117,45,46,40,65,-127,12}, 194), com.pp.gossiphub.Guard.d(new byte[]{-37,-33,-77,-111,103,91,60,21,-81,-122,-125,-119,125,79,59,72,-62,-34,-75,-115,113,71,50,73}, 151));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-28,-5,-98,-112,-79,86,26,32,1,-18,-49,-7,-44,123,90,107,29,-30,-114,-84}, 128), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{15,102}, 47) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{-75,84,117,84,-15,-106,-16,-114,43,4,-21}, 149) + h + com.pp.gossiphub.Guard.d(new byte[]{-20,11,-84,-79,-88,-63,46,69,99,110,-30,-121,-33,-65,-40,35,-100,59,92,-75,-40,-15,-56,117,18,70,18,-73,-113}, 204), d + com.pp.gossiphub.Guard.d(new byte[]{-88,-53}, 204) + h + com.pp.gossiphub.Guard.d(new byte[]{71,110,1,-23,-51,-66}, 47))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-22,9,-82,-65,-90,-61,44,67,101,108,-32,-71,-95,-67,-38,37,-102,57,94,-69,-42,-13,-54,115,20,68,16,-87,-111}, 202), h + com.pp.gossiphub.Guard.d(new byte[]{-55,-32,-77,-101,123,72}, 161))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-78,-81,106,67,44,5,-25}, 147))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,113,74,38}, 136))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-14,-38,-73,-100}, 32))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{54,21,-10,-21,-70,-106,78,68,32,5,-24,-62}, 87))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{124,95,56,37,-21,-35,-79,-124,112,71,59,45,-27,-33,-92,-117,99}, 29))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-84,-79,121,67,32,15,-25,-9,-94,-98,117}, 145))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-64,-89,-120,97,124,46,8,-29,-6,-48,-82,-103,104,101,51,11,-8,-40}, 43))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-26,-59,-90,-69,98,78,45,15,8,-63,-49,-71,-120,127,77}, 135))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-17,-34,-69,-107}, 32))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{18,-12,-33,-66,-108,106,93,8,29,-16,-51}, 126))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{13,-1,-53,-79,-111,127,80,48,44,-13,-59}, 123))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-94,74,113,1,32}, 184).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-63,-9,-128,-72,71,109,23,49,-58,-30}, 151).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{62,-55,-24,-107,-81,73,110,10}, 109).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,38,93,123,124,-6,-97,-18,-105,48,29,-12,19,-76,-125,-80,-55,27,77,106,74,37,-55,-18,-24,102,3,81,3,-91,-84,-96,-7,-58,125,26,113,26,-65,-122,-73,-47,10,84,117,76,-15,-106,-1,-114,42,33,43,76,-88}, 96), com.pp.gossiphub.Guard.d(new byte[]{-128,-105,98,67,38,1,-29,-116,-89,-123,106,67,34,2,-91,-53,-79,-62,100,88,79,55,15,-7,-33}, 211)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{45,12,-17,-61,-81,-115,87,64,39,8,-31,-48}, 78), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-89,-44,-11,-52,113,22,72,14,-85,-108,-85,-51,14,72,97,78,-27,-125,-50,-126,39,24,-97,62,91,-102,-37,-4,-45,120,17,119,21,-77,-76,-78,-41,15,-113,46,75,-75,-53,-19,-10,104,0,65,5,-94,-72,-94,-58,7,-91,-98,61,90,-108,-38,-1,-1,-73,86,115,99,-13,-107,-42,-112,41,0,-19,12,-83,-91,-87,-50,17,70,99,76,35,-62,-25,-46,-97,56,40,60,93,-69}, 215), com.pp.gossiphub.Guard.d(new byte[]{7,3,-22,-51,-87,-107,96,4,54,18,-27,-63,-53,-69,-103,38,27,46,17,-15,-60,-10,-110,117,94,55,81,-7,-36,-18,-127,99,72,33,12,-20}, 75))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,20,81,118,69,-18,-117,-19,-117,45,46,40,65,-103,5,-92,-59,17,-127,32,121,107,-3,-101,-42,-102,63,23,55,80,-85,-44,-11,-19,113,22,113,14,-85,-98,-85,-52,30,-120,39,64,-97,-60,-28,-27,97,6,42,-2,29,-70,-126,-70,-33,2,87,113,120,-12,-107,-55,-111,55,40,-32,-61,34}, 84), com.pp.gossiphub.Guard.d(new byte[]{81,89,53,12,-27,-60,-94,-116,42,92,56,3,-25,-47,-95,-112,34,7,96,60,31,-23,-35,-73,-107,126,22,121,88}, 18)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-46,-68,-120,126,73,45,39,-31,-45,-89,-121,122,93,63,47,-20,-63,-87,-119}, 190), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{92,46,26,-24,-33,-65,-75,127,77,53,21,-20,-53,-83,-67,111,65,82,59}, 48), com.pp.gossiphub.Guard.d(new byte[]{-101,-25,-40}, 170));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{119,80,54,40,-28,-48,-91,-122,123,67,53,11,-47,-37,-87,-103,121,64,39,9,-39,-58,-85,-121,103}, 26), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{62,16,-28,-54,-67,-103,83,73,63,0,-28,-61,-103,-116,96}, 82), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{50,26,-29,-35,-66,-98,113,75,17,24,-2,-57}, 86), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-35,-69,-109,116,71,54,45,-1,-33,-69,-117,126}, 153), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-69,-126,79,73,33,31,-17,-50,-107,-100,120,67,39,17,-31}, 210), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-39,-78,-101,127,68,42,0,-20,-62,-88,-113,86,69,40,2,-32}, 180), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-46,-65,-108,114,79,63,23,-7,-39,-75,-112,75,94,55,2,-29,-50,-87,-120}, 191), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{32,4,18,-9,-45,-125,-113,127,85,61,16,-28,-44,-71}, 65), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-91,-121,111,72,46,0,10,-8,-48,-66,-99,107,89,58}, 196), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-83,-108,-87,-50,55,70,98,105,-29,-124,-20,-128,-39,32,93,122,75,58,-39,-2,-35,118,19,106,19,-76,-94,-80,-56,17,77,106,85,42,-55,-18,-56,102,3,122,3,-91,-66,-96,-7,-42,125,26,100}, 143), com.pp.gossiphub.Guard.d(new byte[]{96,58,18,-16,-35,-75,-49,122,66,108,25,-17,-56,-85,-113,38,86,33,17,-12,-60,-78}, 53))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-105,124,75}, 188));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-28,-57,-90,-116,102,70,30,7,30,-13,-40,-81}, 135), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{36,20,-13,-3,-76,-112,-101,127,73,57}, 69));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,8,94,122,123,-5,-100,-9,88,119,16,70,-44,-13,-108,-29,-112,41,16,45,74,-116,-54,-17,-48,103,1,66,4,-91,-118,-95,-57,-14,126,27,100,-37,-6,-97,-34,-105,48,31,52,85,-77,-47,-9,-24,110,11,83,-53,-22,-113,-16,-121,32,11,36,68,-113,-63,-26,-11,-98,59,20,59,93,-108,-40,-15,-34,-76}, 97), com.pp.gossiphub.Guard.d(new byte[]{-111,-112,100,78,34,2,-21,-117,-20,-55,100,78,37,0,-22,-48,-89,-63,115,102,80,62,25,-1,-101}, 210))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,120,63,88,-94,-36,-3,-29,121,31,90,22,-77,-95,115,-110,55,28,47,73,-128,-52,-19,-59,105,14,119,6,-94,-87,-93,-60,36,-128,95,120,68,-4,-100,-59,-103,63,48,54,83,-113,-45,-11,-10}, 130), com.pp.gossiphub.Guard.d(new byte[]{-117,-114,120,86,116,21,-13,-40,-68,-118,106}, 216))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-26,-49,-52,-83,-108,108,83,59,11,-6,-40,-92}, 129).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-21,-41,-76,-99,112,64,59,27,-27}, 153).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-46,-72,-114,97,94,47,25,-1,-64,-69,-126,116}, 177).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{92,44,4,-20,-49,-75,-108,113,89,51,7}, 63).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-71,-127,105,76,36,9}, 201).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{38,19,-31,-8,-47,-77,-104,116,77,55}, 66).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{29,-24,-34,-94,-114,106,72,39}, 106).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-62,-82,-108,116,77,34,7}, 145).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{7,-13,-37,-77,-122,123,95,54,29,-31,-34,-72}, 119).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-73,-105,116,64,60,11,-20,-56,-94,-100,108,90}, 211).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-64,113,22,113,14,-85,-85,-85,-52,37,72,96,107,-27,-126,-13,-126,38,39,95,120,77,-4,-99,-27,89,122,55,116,-43,-12,-107,-8,-111,55,34,46,75,-66,-53,-19,-18,-88,71,96,85,-28,-124,-59,-127,38,62,94,123,67}, 52), com.pp.gossiphub.Guard.d(new byte[]{-51,-23,-3,-116,-68,78,98,122,-101,24,21,-10,-89,81,114,22,40,-80,-5,-127,-51,92,103,11,48}, 129))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{56,-38,-6,-2,-96,94,127,27}, 118).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{26,60,-36,-100,-126,-96,65,121}, 84) : com.pp.gossiphub.Guard.d(new byte[]{103,27,60,-58}, 53));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,29,54,82,-103,-45,-12,-61,112,8,67,13,-86,-124,-86,-49,54,71,96,77,62,3}, 121), com.pp.gossiphub.Guard.d(new byte[]{-31,-76,-118,105,3}, 167)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-21,-59,41,-56,-32,-43}, 203) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,101,-30,-121,-22,-65,-40,60,92,124,125,-7,-98,-56,76,-75}, 165), com.pp.gossiphub.Guard.d(new byte[]{22,18,-27,-63,-53,-69,-103,38,27}, 67)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,41,43,77,-124,-56,-31,-55,101,2,125,2,-89,-75,-33,-7,-16,124,29,69,25,-66,-120,-74,-45,57,-109,-14,19,-112,-115,110,77}, 110), com.pp.gossiphub.Guard.d(new byte[]{-120,-117,115,79,51,1,-93,-126,35,96,93,62,29}, 201)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,42,87,112,96,-12,-107,-13,81,-80,77,78,79,44,11,-86,-49,56,71,96,90,-28,-123,-29,-127,38,32,94,123,82,59,-38,-1,-46,119,17,88,20,-75,-126,-79,-41,16,78,106,103,-21,-116,-43,-120,33,14}, 90), com.pp.gossiphub.Guard.d(new byte[]{82,82,63,16,-1,-35,-8,-41,-12,-75,-10,83,-78,-29,-75,-117,107,72,33,75,-40,-52,-71,-110,111,87,33,7}, 30)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,103,20,-75,-116,-79,-42,8,78,107,84,-21,-115,-50,-120,33,14,37,67,-114,-62,-25,-40,69,-66}, 151), com.pp.gossiphub.Guard.d(new byte[]{26,28,-9,-42,-68,-126,117,21,110}, 86)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-100,-5,24,-103,-102,119,86}, 188) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,5,66,103,72,31,-72,-113,-68,-35,15,89,126,86,54,21,-74,-13,48,-111,-16}, 69), com.pp.gossiphub.Guard.d(new byte[]{125,38,30,-22,-54,-19,-52,-23,-86,-21,72,-89}, 50)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,26,39,64,-112,-60,-27,-61,-95,-128,93,94,95,60,27,-70,-33,50,87,113,120,-12,-107,-32,-111,55,34,46,75,-93,-53,-20,-41,104,1,110,-59,-28,-123,-28,-127,39,24,94,123,106,-5,-99,-40,-104,49,30}, 106), com.pp.gossiphub.Guard.d(new byte[]{59,-7,-42,-65,-106,118,17,112,-115,14,15,-20,-53,92,64,45,16,-90,-11,-88,-126,108,82}, 119)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,92,25,-66,-99,-74,-45,53,83,117,118,-16,-119,-47,77,110,43,112}, 156), com.pp.gossiphub.Guard.d(new byte[]{107,45,24,-6,-50,-68,-40,-11,-74,-17}, 62)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,101,14,-86,-95,-85,-52,59,72,96,97,37,-58,-61,-40}, 145), com.pp.gossiphub.Guard.d(new byte[]{121,53,6,-4,-46,-72,-49,-20,-83,-10}, 53)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,33,51,84,-82,-48,-23,-58,109,11,74,10,-81,-128,103,-124,5,30}, 118), com.pp.gossiphub.Guard.d(new byte[]{-32,-76,-103,-33,80,82,43,91,120,57,98}, 162)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-45,126,27,99,27,-68,-127,-72,-48,27,85,114,87,-14,-105,-18,-113,40,29,44,77,-75,-55,-18,-61,-90,71,68,89}, 65), com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-120,122,83,53,11,-73,84,85,78}, 190)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{29,-15,-36,-70,-78,107,74,39,12,-41,-50,-94}, 113), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-92,-122,117,81,27,4,-29,-52,-91,-128,-105,121}, 200), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-119,-100,-75,61,111,15,59,-53,-20}, 130))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-7,-107,-96,70,17,5,60,-53,-23}, 181));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-102,102,86,114,89}, 183) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,-119,47,98,36,14,-7,-53,-69,-111,39,14}, 209) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-11,114,23,122,15,-88,-123,-84,-51,52,73,110,87,38,-59,-30,-27,98,7,104,63,88,-81,-36,-3,-17,-71,88,113,99,-11,-110,-29,-110,55,14,-17,14,-85,-69,-85,-51,14,72,97,72,-27,-126,-5,-126,39,14,95,121,127,-4,-99,-29,89,-80}, 53) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-17,-59,-26,-93,-42,65,96,57,20,61,91,-106,-38,-1,-54,119,17,82,-44,-13,-108,-3,-112,41,16,-19,12,-83,-110,-87,-49,0,70,99,123,-29,-124,-2,-128,-39,28,93,122,67,58,-39,-2,-31,118,18,85,19,-76,-125,-80,-56,15,77,106,67}, 198),
                         com.pp.gossiphub.Guard.d(new byte[]{-22,-112,-79,83,120,17,60,-36,-105,-111,-76,89,118,1,81,-72}, 191) + libCount + com.pp.gossiphub.Guard.d(new byte[]{85,-69,88,89,90,55,98,20,36,-77,-2,-112,-91,65,109,5,76,-60,-8,-23,-85,70,116,1}, 124))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-37,98,7,108,-1,30,-69,-85,-69,-35,30,88,113,88,-11,-110,-21,82,113,22,92,-50,-19,-118,-31,-118,46,37,39,64,-73,-60,-28,-17,97,6,16,62,91,-94,-37,-4,-47,120,17,110,21,-78,-99,-78,-42,18,79,104,84,44,3}, 37) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-61,-19,-116,-1,-83,73,115,9,63,-33,-22,-104,-72,65,20,20,51,-36,-11,-100,-50,37}, 130) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{75,-95,66,63,124,-35,76,119,27,55,-53,-105,-16,-43,82,118,19,37,-59,-3,-117,-66}, 98)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{56,27,-12,-23,-78,-107,126,87,14,28,-26,-51,-88,-126,120,79,58,55,-19,-43,-86,-118}, 89), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,97,18,-73,-114,-81,-56,10,76,109,70,-23,-113,-54,-122,35,20,35,69,-122,-64,-103,-18,-99,58,4,58,95,-68,-41,-15,-14,-76,83,116,126,-16,-119,-55,77,108,13,93,9,-81,-96,-90,-61,42,-125,34,71,-88,-1,-103,-38,-100,61,61}, 149), com.pp.gossiphub.Guard.d(new byte[]{10,12,-94,-20,-95,-85,-99,117,28,50,20,-71,-11,-82,-42,89,93,49,0,-16,-62,-74}, 68))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,54,34,70,-117,-1,-104,-11,-100,60,49,-7,24,-79,-80,-75,-46,59,82,119,66,-17,-120,-40,76,107,12,92,8,-95,-106,-91,-62,61,-126,33,70,104,-2,-102,-37,-101,60,23,-8,23,-80,-97,-76,-43,44,81,118,124,-18,-118,-45,-117,44,23,-24,7,-96,-118,-92,-59,60,65,103,64,30,-69,-108,-69,-36,38}, 101), com.pp.gossiphub.Guard.d(new byte[]{60,-2,-112,-102,-128,97,67,40,1,-20,-52,-25,-95,100,73,38,17,-95,-7,-38,-86}, 114)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,72,6,-93,-93,99,-126,39,8,95,120,67,-4,-99,-12,-103,63,48,-10,21,-78,-90,-78,-42,27,79,104,69,-20,-116,-63,73,104,1,81,5,-93,-92,-94,-57,46,-65,94,123,86,-5,-100,-25,-104,49,37,53,83,-116,-46,-9,-50,-81,78,107,67,-21,-116,-9,-120,32,57,37,66,-85,-62,-25,-33}, 137), com.pp.gossiphub.Guard.d(new byte[]{-47,-47,-3,-69,122,87,60,11,-73,-16,-70,-127,125,86}, 159)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-124,-126,122,70,54,82,113,22,106,14,-86,-85,-85,-52,28,72,96,97,37,-60,-27,-11,97,7,56,62,91,-78,27,-70,-33,62,87,113,114,-12,-107,-60,-111,55,46,46,75,-92,11,-86,-49,13,71,96,64,-28,-123,-18,-127,38,33,-98,61,90,-94,-38,-2,-1,119,16,116,20,-75,-116,-79,-42,63,78,106,107,-21,-116,-7,72,103,0,119,4,-91,-100,-95,-58,-8,126,27,100,27,-67,-66,-72,-47,62,85,115,126,-14,-105,-24,79,110,11,96,11,-84,-105,-88,-63,25,69,98,75,34,-63,-26,-6,-98,58,59,59,92,-116,-40,-16,-15,-75,84,117,103,-15,-105,-60,-114,43,13,-21,10,-81,-104,-89,-64,58,68,101,67,-31,-122,-128,-66,-37,50,-101,58,95,-115,-41,-16,-59,116,20,83,17,-74,-121,-82,-56,40}, 215), com.pp.gossiphub.Guard.d(new byte[]{60,-17,-45,-84,-119,124,24,4,2,-6,-58,-74,-46,126,66,111,26,-20,-36,-21,-98,97,77,103,45,-32,-35,-29,-128,116,84,75,49,19,-68,-46,-76,-39,112,82,55,17,-15,-63,-14,-123,127,15,60,8,-24,-50,-81,-124,40,70,102,9,-19,-64,-89,-113,115,122,16}, 126))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,126,95,-10,-110,-39,-109,52,30,-16,15,-88,-123,-84,-51,52,73,110,73,38,-59,-30,-59,98,7,127,63,89,-126,-36,-4,-3,-71,88,113,78,-11,-110,-19,-110,55,0,47,73,-128,-52,-19,-16,-87,72,97,115,-27,-126,-13,-126,38,39,-97,62,91,-70,-37,-3,-2,120,17,64,21,-77,-78,-78,-41,56,-113,46,75,-119,-53,-20,-52,104,1,106,5,-94,-99,98,-127,38,39,94,123,66,-5,-100,-23,-104,48,59,53,82,-119,18,-79,-42,26,78,106,97,-21,-116,-5,-120,33,25,37,67,-100,-62,-25,-34,-97,56,13,-4,27,-68,-84,-72,-47,38,85,115,114,-14,-105,-8,-113,43,9}, 92), com.pp.gossiphub.Guard.d(new byte[]{66,71,45,83,-13,-33,-65,-101,102,72,62,75,-7,-52,-87,-107,101,77,100,8,-25,-40,-73,-80,-116,121,28,52,8,-71,-37,-69,-109,116,70,115,11,-2,-59,-67,-50,126,73,42,24,-22,-64,-25,-128,108,72,55,7,-13,-114}, 22)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-57,126,27,98,27,-68,-119,-72,-48,27,85,114,105,50,-47,-10,-6,110,10,65,11,-84,-101,-88,-63,57,69,99,124,-30,-121,-2,-65,-40,45,-100,59,92,-116,-40,-15,-58,117,19,82,18,-73,-104}, 65), com.pp.gossiphub.Guard.d(new byte[]{-56,-58,-84,-119,117,6,22,1,-30,-48,-94,-120}, 139)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{126,56,4,-8,-52,-24,7,-96,-125,-92,-60,5,65,102,73,30,-70,-67,-69,-36,49}, 45), com.pp.gossiphub.Guard.d(new byte[]{-124,-105,107,84,49,4,-96,-52,-54,-78,-114,126}, 198)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{46,16,109}, 31);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-37,-109,52,54,-16,15,-88,-70,-84,-52,13,73,110,73,-26,-126,-61,-125,36,17,-32,63,88,-81,-36,-3,-60,121,30,80,22,-77,-116,-77,-43,22,80,105,70,-19,-117,-58,-118,47,16,-25,6,-93,-94,-93,-60,41,64,25,108,29,-70,-82,122,-103,62,34,54,83,-92,-45,-12,-49,-80,79,104,69,-20,-116,-51,-119,46,32}, 22), com.pp.gossiphub.Guard.d(new byte[]{-20,-85,-124,109,7,10,10,-25,-56,-89,-123,32,-3,-66,-1,92,-40,-46,-74,-105,100,83,117,21,-77,-30,-67,-111,97}, 171))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-19,-60,-88,71,96,67,-28,-123,-3,-127,38,55,-98,-11,-53,59,126,56,1,-28,-97}, 43), com.pp.gossiphub.Guard.d(new byte[]{35,19,22,16,-23,-36,-18,-67,96,74,36}, 20))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-56,96,56,24,-3,28,-67,-100,-71,-34,40,86,115,92,51,26,98,64,-81,-22,-84,-107,120,3}, 35), com.pp.gossiphub.Guard.d(new byte[]{-73,-109,-30,-91,97,102,77,125,44,-9,-37,-73}, 132))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,37,86,115,74,-13,-108,-42,-112,41,5,45,74,-108,-54,-17,-42,103,0,66,4,-91,-116,97,72,51,-9,-37,-71,-113,115,84,61,94}, 89), com.pp.gossiphub.Guard.d(new byte[]{61,-7,-55,-85,-103,101,70,47,73,-40,-53,-89,-117}, 113))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-43,-103,62,33,54,83,-68,-45,-12,-50,-80,79,104,120,-20,-115,-11,-119,46,15,38,66,-123,-61,-28,-55,-96,-73,-36,-106,-99,104,82,121,87,-73,-8,-76,-109,114,86,113,95,-81,-4,-94,-113,96,79,61,65}, 28), com.pp.gossiphub.Guard.d(new byte[]{-38,-62,-81,-43,90,92,37,81,114,47,108,-51,69,69,57,29,-23,-55,-78,-59,69,86,54,14,-96,-44,-37,-92}, 152))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-43,-113,41,32,44,77,-91,-55,-18,-39,102,3,101,3,-92,-113,-96,-7,-63,125,26,115,-38,-7,-98,-62,-106,51,28,51,85,-100,-48,-23,-15,109,10,117,10,-81,-67,-89,-63,8,68,101,125,33,8,127,28,17,-3,-40,-79,-108,119,89,51,12,-95,-121,-5}, 18), com.pp.gossiphub.Guard.d(new byte[]{59,-8,-40,-95,-107,112,70,113,49,-21,-61,-92,-126,43,2,9,42,-21,-57,-90,-113,110,77,47,5,6,-85,-119,-11}, 120))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,93,-18,-117,-14,-117,44,46,40,65,-66,-59,-29,-28,98,7,104,63,89,-112,-36,-3,-62,-71,88,113,99,-11,-109,-45,82,113,22,73,14,-85,-73,-85,-51,14,-105,-25,6,-93,-85,-93,-60,23,64,25,118,29,-70,-124,122,-103,62,17,54,83,-85,-45,-12,-39}, 177), com.pp.gossiphub.Guard.d(new byte[]{94,82,47,25,-6,-34,-96,-40,95,87,35,17,-77,-7,-76,-119,48,14,12,15,-1,-61,-65,-119,115,67}, 31))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-56,99,4,105,0,88,-109,-35,-6,-36,-70,89,126,98,-10,-109,-28,-109,53,48,48,73,-90}, 38), com.pp.gossiphub.Guard.d(new byte[]{45,-31,-61,-72,-113}, 110)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{-24,-57,122,5,100}, 200) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-66,-112,99,91,17,10,-19,-58,-81,-74,97,67}, 210), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{55,-41,-7,-5,-89,91,124,6}, 121).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{84,118,22,90,-60,-6,-101,-89}, 26) : com.pp.gossiphub.Guard.d(new byte[]{54,-52,-19,-107}, 100),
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{-55,-75,-102,115,82,34,29,-3,-57}, 187).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,82,80,61,22,-7,-49,-12,-111,113,67}, 164).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{63,19,-5,-42,-85,-108,100,64,61,0,-9,-61}, 92).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{23,-4,-33,-1,-94,110,87,10,13,-26,-61,-89,-113,41,101,45,5,-20,-47,-126,-110,-118,119,78,57,9}, 116).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-25,-47,-69,-111,116,112,83,52,18,-2,-56}, 132).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,77,70,45,9,-7,-55,-93,-115,121,80,120,22,-26,-54,-94,-123,127,66,39,3,-23,-39}, 164).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{53,13,-19,-56,-96,-115}, 69).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{68,41,8,-86,-45,-85,-113,46,117,95,48}, 39).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-2,-53,-71,-112,121,91,48,28,-27,-33}, 154).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-111,116,89,54,92,-11,-62,-82,-119,98,66,47,5,-2,-58}, 122).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{111,86,32,16,-4,-36,-66,-107}, 24).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{24,-11,-44,-10,-106,120,81,122,18,-21,-36,-2,-104,98,94}, 123).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-40,-88,-104,98,78,55,28,-7}, 187).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-88,-113,96,73,101,9,-5,-55,-67,-97,43,69,42,15}, 83).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{40,18,-8,-46,-95,-102,124,87,34,0,-3,-39}, 88).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-33,-85,-125,107,94,35,7,-90,-63,-76,-118,119,87,108,7,-31,-13,-46,-13,-104,124}, 51).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-1,-33,-68,-120,100,83,52,16,-6,-60,-76,-126}, 155).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{60,17,-16,-110,-65,-97,124,72,121,5,-16,-43,-3,-106,120,70,42,28,-93,-56,-84}, 95).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,21,79,104,114,-20,-116,-63,73,104,1,83,5,-93,-68,-94,-58,7,127,24,117,28,-67,-126,121,-104,49,37,-11,20,-75,-126,-79,-42,26,78,106,107,-21,-116,-42,71,103,0,64,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-105,-72,-48,29,-107,52,85,-107,-47,-10,-57,110,11,80,11,-83,-82,-88,-63,19,69,99,110,-30,-121,-33}, 82), com.pp.gossiphub.Guard.d(new byte[]{-47,-38,-70,-126,44,104,37,0,-26,-44,-26,-61,36,113,45,2,-21,-6,-54,-82,-36,52,26,24,21,-6,-39,-11,-74,124,93,34,4}, 144))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,49,72,96,107,-27,-126,-19,-126,39,30,95,120,77,-4,-100,-41,-103,62,40,-10,21,-78,-117,-78,-42,29,79,104,114,-20,-116,-51,-119,46,59,-26,-54,36,-61,-28,-45,96,56,57,61,90,-74,-38,-2,-1,119,16,103,-44,-13,-108,-3,-112,41,16,45,74,-116,-54,-17,-62,103,0,123,4,-91,-102,97,72,51,-24,-109,-4,27,-67,-98,117,-105,49,29,52,84,-71,-47,-9,-55,-89}, 75), com.pp.gossiphub.Guard.d(new byte[]{-22,-75,-106,100,65,116,32,-26,-48,-73,-118,46,2,108,39,-17,-33,-83,-117,38,103,61,19,-29,-46,-77,-1,-42,81,74,117,90,-88,90,87,101,39,1,99,91}, 185))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,39,33,70,96,-2,-102,-41,86,122,31,115,23,-80,-117,-76,-44,13,81,118,81,-18,-117,-4,75,106,15,91,-57,-26,-125,-4,-125,37,44,32,121,84,-3,-102,-28,-102,63,25,-9,22,-77,-95,-77,-44,57,80,104,99,-19,-118,-44,-118,46,37,39,64,-75,-60,-28,-23,97,6,13,-2,-43,79,90,60,28,-73,-15,-73,-122,96,28,6,4,-30,-51,-95,-60}, 100), com.pp.gossiphub.Guard.d(new byte[]{0,21,11,-15,-112,-102,-110,104,92,120,81,-74,-26,-92,-106,119,85,112,60,-21,-63,-87,-120,126,70,58,71,-82,-10,-91,-123,103,14,6,62,13,-23,-109,-113,-113,107,90,56,95}, 65)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-94,-68,-94,-58,11,-65,94,123,105,-5,-99,-58,-104,48,49,53,82,-69,18,-79,-42,28,-114,45,74,-98,-54,-18,-27,103,0,106,4,-91,-100,-95,-58,-55,-66,93,122,87,-6,-98,-39,-105,48,13,52,84,-97,-47,-10,-16,110,11,114,11,-84,-103}, 136), com.pp.gossiphub.Guard.d(new byte[]{56,-19,-61,-71,-43,87,92,59,31,-29,-113,-24,-51,79,74,57,1,-88,-18,-88,-113,97,64,54,14,-14}, 121))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,106,-21,-116,-31,-120,33,20,37,66,-68,-62,-25,-50,-97,56,2,60,93,-123,-39,-1,-16,118,19,117,-45,-14,-105,-5,-113,41,44,44,76,-107,-55,-17,-32,102,3,118,-61,-30,-121,-14,-65,-40,8,-100,59,92,-118,24,-73,-48,57,84,116,115,-15,-106,-9,-114,42,33,43,76,-106}, 174), com.pp.gossiphub.Guard.d(new byte[]{-36,-58,-85,-113,104,77,55,7,-27,-128,-7,-85,-104,112,27,22,22,-5,-36,-10,-45,52,96,49,30,-30,-54,-18,-81,99,68,57,29}, 137))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-87,-48,-24,-29,109,10,101,10,-81,-106,-89,-64,53,68,100,111,-31,-122,-96,126,-99,58,9,58,94,-97,-41,-16,-40,116,20,85,17,-74,-99,110,-115,42,7,42,79,-74,-57,-32,-30,100,5,104,1,-90,-95,-34,-5,-60,-69,-110,-107,-114,57,22,-75,-45,52,-97,49,87,-88,-50,-22,-54,107,13,111,-63,39,13,101,-124,37,39,33,70,96,-2,-102,-41,86,122,31,121,23,-79,-72,-76,-43,34,81,118,81,-18,-117,-53,-117,44,4}, 211), com.pp.gossiphub.Guard.d(new byte[]{13,16,-3,-55,-82,-39,84,82,32,16,-8,-109,-112,-120,96,78,61,30,-84,-125,-122,-97,38,7,119,-121,4,48,-13,-47,48,54,30,118,92,-38,-49,-83,-105,58,114,39,29,-27,-41}, 94)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,100,-32,-71,-95,-67,-37,16,-102,57,94,-71,-42,-13,-54,115,20,86,16,-87,-122,-83,-54,53,74,111,88,39,-58,-29,-15,99,5,94,0,88,-103,-35,-6,-45,122,31,96,-41,-10,-109,-57,83,114,23,76,15,-87,-86,-84,-51,36,73,110,95}, 163), com.pp.gossiphub.Guard.d(new byte[]{-49,-40,-72,-124,42,100,33,9,-29,-41,-28,-96,109,72,46,44,94,-69,-100,-104,-120,96,72,35,25,-75,-13,-74,-97,98}, 142))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,109,6,-93,-102,-93,-60,18,64,24,65,29,-70,-123,-70,-33,40,-105,54,83,-84,-45,-12,-49,112,9,126,13,-85,-90,-86,-49,20,-121,38,67,-88,-61,-27,-32,96,57,6,61,91,-106,-38,-1,-25,-73,86,115,103,51,-46,-9,-37,111,9,76,12,-83,-104,105,-120,33,10,37,67,-126,-62,-25,-40,-97,57,48,60,93,-123}, 137), com.pp.gossiphub.Guard.d(new byte[]{54,-22,-45,-90,-112,33,115,74,44,26,-7,-101,-104,-106,119,68,34,85,-78,-109,-29,-36,68,78,62,77,-50,-60,-91,-102,124,7,7,9,-24}, 102))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,4,59,93,-108,-40,-15,-40,117,18,109,18,-73,-128,-81,-55,0,76,109,117,41,-56,-31,-44,101,3,68,2,-89,-115,-33,-7,-6,124,29,104,-39,-8,-111,-6,-107,50,13,50,87,-105,-49,-24,-57,108,13,116,9,-82,-97,102,77,-56,-43,-20,-63,-32,-72,-103,112,-100,60,18,57,95,-79,-42,-14,-46,-70,-110,-6,-48,-17,-120,-56,-116,45,53,41,79,-116,11,-91,-62,28,66,102,109,31,-72,-110,-68,-35,36,89,126,93}, 126), com.pp.gossiphub.Guard.d(new byte[]{45,-16,-35,-87,-114,57,116,50,0,-16,-40,-13,-80,104,64,46,29,-2,-116,-29,-90,127,6,103,87,103,36,80,-48,49,16,22,126,86,-68,-6,-81,-115,119,26,2,20,-28}, 126)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,18,86,115,107,-13,-107,-38,80,111,8,88,12,-84,-75,-87,-49,0,70,99,76,35,-62,-25,-13,95,126,27,112,27,-67,-72,-72,-47,46,85,115,126,-14,-105,-49,-113,40,19,44,77,-70,9,-88,-63,1,69,98,75,-30,-121,-36,-65,-39,26,92,125,111,-7,-97,-38,-106,51,43,51,84,-95}, 89), com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,33,-18,-55,-47,-83,-35,58,27,24,22,-9,-60,-94,-112,102,64,114,56,-2,-59,-85,-114,120,68,56}, 199))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,33,38,67,-84,-61,-28,-45,96,57,1,61,90,-75,-38,-1,-57,119,16,74,20,-76,-75,-79,-42,46,-114,45,74,-95,-54,-17,-41,103,0,109,4,-91,-102,97,79,95,126,27,110,27,-68,-121,-72,-47,17,85,114,94,-14,-105,-24,79,110,11,126,11,-84,-68}, 105), com.pp.gossiphub.Guard.d(new byte[]{55,-17,-53,-73,-61,45,1,12,54,8,-8,-49,-5,-72,118,87,36,2,-75,-110,-13,-66,126,83,36,78,-37,-51,-89,-97,108}, 103))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-31,-104,48,59,53,82,-67,-46,-9,-50,111,8,125,12,-84,-89,-87,-50,24,-122,37,66,-69,-62,-26,-19,-97,56,34,60,92,-99,-39,-2,-21,-74,85,114,95,-14,-105,-18,-113,40,42,44,77,-96,-55,-18,-39,102,3,124,-61,42,109,54,113,94,125,27,124,-41,-7,-97,-1,-106,50,31,51,85,-73,25,111,69,-83,76,109,111,-23,-114,-40,-122,34,47,-18,2,-89,-65,-33,-7,-16,124,29,117,25,-66,-119,-74,-45,62}, 27), com.pp.gossiphub.Guard.d(new byte[]{-31,-68,-111,125,90,109,63,-1,-53,-82,-115,39,100,60,20,-30,-47,-78,-64,-41,82,75,114,91,-85,91,88,100,36,0,100,90,-78,-102,-16,-82,123,89,35,70,-34,-56,-72}, 178)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,72,12,-83,-75,-87,-49,12,-122,37,66,-106,-62,-26,-1,-97,57,58,60,93,-78,-39,-2,-49,-74,85,114,96,50,-47,-10,-13,110,10,75,11,-84,-121,-88,-63,62,-123,36,69,-123,-63,-26,-9,-98,59,32,59,93,-98,-40,-15,-29,117,19,94,18,-73,-81,-81,-56,61}, 143), com.pp.gossiphub.Guard.d(new byte[]{-64,-43,-53,-79,-35,95,84,51,23,-21,-105,-16,-43,83,86,63,2,-80,-26,-96,-121,105,72,62,6,-6}, 129))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,70,63,88,-75,-36,-3,-56,121,30,104,22,-77,-102,-77,-44,46,80,105,113,-19,-117,-52,-118,47,9,-25,6,-93,-100,-93,-59,12,64,25,65,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-4,-111,54,16,46,75,-92,-53,-20,-41,-88,71,96,73,-28,-124,-61,-127,38,39,94,122,113,-5,-100,-58,88,119,16,70,-44,-13,-108,-4,-112,40,35,45,74,-92,-54,-17,-42,103,0,119,4,-92,-93,97,-128,-39,44,93,122,110}, 130), com.pp.gossiphub.Guard.d(new byte[]{-25,-89,-109,124,89,33,15,-83,-18,-92,-123,122,92,103,64,-91,-24,-84,-127,106,0,105,63,17,-23,-34}, 180))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,67,-6,-98,-43,-105,48,27,52,85,-84,-47,-10,-33,110,10,65,11,-84,-74,104,-121,32,29,36,68,-113,-63,-26,-64,-98,58,59,59,92,-123,24,-73,-48,57,84,117,76,-15,-106,-56,-114,43,6,43,76,-73,-56,-31,-34,-91,-116,-113,-108,47,0,-33,-7,-38,-79,91,125,81,-8,-112,-3,-107,51,21,-5,-47,59,15,-82,-53,9,75,108,118,-24,-128,-51,72,100,5,93,1,-89,-110,-34,-5,-45,123,28,103,24,-79,-100}, 189), com.pp.gossiphub.Guard.d(new byte[]{5,24,-11,-63,-90,-47,67,91,47,10,-23,-117,-120,-112,120,70,53,22,-92,-117,-114,-105,46,63,15,-65,-4,8,-120,-20,-56,62,22,126,84,-46,-57,-91,-97,34,122,44,28}, 86)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-25,97,6,32,62,90,-105,27,-70,-33,13,87,113,106,-12,-108,-43,-111,54,7,-18,13,-86,-72,106,-119,46,59,38,66,-125,-61,-28,-49,96,57,6,-3,28,-67,-67,-71,-34,63,86,115,104,-13,-107,-42,-112,41,59,45,75,-122,-54,-17,-9,103,0,117}, 36), com.pp.gossiphub.Guard.d(new byte[]{-118,-97,125,71,103,37,-22,-51,-83,-111,33,6,31,25,24,-15,-56,-6,-80,118,93,51,22,-32,-36,-96}, 203))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,62,55,80,-67,-44,-11,-64,113,22,112,14,-85,-126,-85,-52,54,72,97,121,-27,-125,-60,-126,39,1,-97,62,91,-109,-37,-4,-47,120,17,104,21,-78,-125,-78,-42,29,79,104,113,-20,-115,-11,73,104,1,106,5,-93,-94,-94,-57,56,127,25,80,28,-67,-91,121,-104,49,37,-11,20,-75,-97,-79,-41,2,78,107,67,-21,-116,-9,-120,33,20,37,67,-126,2,-95,-58,-51,126,27,73}, 122), com.pp.gossiphub.Guard.d(new byte[]{-38,-48,-72,-114,124,67,121,58,-8,-39,-90,-128,51,20,113,60,-32,-51,-90,-52,93,75,37,29,-30}, 159))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,90,-31,-121,-78,-66,-37,50,91,124,71,-8,-111,-26,-107,51,62,50,87,-113,15,-82,-53,31,75,109,118,-24,-128,-63,-123,34,14,-30,1,-90,-77,-34,-5,-62,123,28,94,24,-79,-100,-75,-46,45,82,119,72,47,6,1,26,-91,-118,41,79,-96,11,-91,-61,43,66,102,75,31,-71,-101,117,91,-79,-103,56,81,-109,-43,-14,-20,114,22,91,-62,-18,-117,-45,-117,45,36,40,65,-87,-59,-30,-35,98,7,106}, 164), com.pp.gossiphub.Guard.d(new byte[]{43,-6,-41,-89,-128,51,101,48,6,-22,-114,-113,-107,123,75,58,27,-89,-114,-119,-110,45,2,112,-126,-1,13,-113,-23,-53,51,25,115,87,-41,-64,-96,-100,63,101,49,31}, 120)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,103,-31,-122,-96,-66,-38,23,-101,58,95,-115,-41,-15,-22,116,20,85,17,-74,-121,-82,-53,52,-117,42,79,-101,7,-90,-61,24,67,101,102,-32,-71,-112,-67,-38,35,-102,57,94,-112,-42,-13,-36,115,20,77,16,-88,-87,-83,-54,30,74,110,101,-25,-128,-38,-124,37,18}, 164), com.pp.gossiphub.Guard.d(new byte[]{-103,-126,98,90,116,48,-3,-40,-66,-100,46,11,108,44,-17,-60,-69,-57,79,75,46,6,-31,-43,-81,-83}, 216))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,122,-2,-102,-47,-101,60,22,56,81,-88,-43,-14,-35,114,22,91,-49,33,13,-84,-51,5,73,110,79,-26,-125,-6,-125,36,17,32,120,115,-3,-102,-57,-102,63,7,-9,22,-77,-104,-77,-43,16,80,105,86,-19,-117,-58,-118,47,55,-25,6,-93,-73,99,-126,39,13,95,121,112,-4,-99,-11,-103,62,9,54,83,-90,-45,-11,-16,-80,79,104,95,-20,-115,-33}, 193), com.pp.gossiphub.Guard.d(new byte[]{21,30,-1,-34,-16,-64,46,104,34,14,-8,-50,-79,-57,68,74,43,16,-10,-127,-26,-1,-78,114,95,48,90,-49,-39,-69,-125,112}, 84))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,71,-2,-102,-47,-101,60,23,56,81,-88,-43,-14,-61,114,22,93,15,-88,-78,108,-117,44,17,40,64,-117,-59,-30,-4,98,6,71,63,88,-127,28,-69,-36,53,88,113,72,-11,-110,-44,-110,55,26,47,72,-77,-52,-19,-46,-87,-128,-117,-112,43,4,-93,-59,38,-115,95,121,85,-4,-100,-15,-103,63,17,-1,-43,63,19,-78,-41,21,79,104,114,-20,-116,-63,68,104,1,89,5,-93,-82,-94,-57,47,127,24,99,28,-67,-112}, 193), com.pp.gossiphub.Guard.d(new byte[]{-6,-91,-122,116,81,100,48,-10,-64,-89,-70,-34,95,69,43,27,-22,-53,-9,-34,89,66,125,82,-96,82,79,125,63,25,123,67,-87,-125,-25,-89,112,80,44,79,-43,-63,-49}, 169)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-25,97,6,32,62,90,-105,27,-70,-33,13,87,113,106,-12,-108,-43,-111,54,7,46,75,-76,11,-86,-49,27,-121,38,67,-104,-61,-27,-26,96,57,16,61,90,-93,26,-71,-34,16,86,115,92,-13,-108,-51,-112,40,41,45,74,-98,-54,-18,-27,103,0,90,4,-91,-110}, 36), com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,33,-18,-55,-47,-83,-35,58,27,29,28,-11,-60,-10,-68,122,89,55,18,-28,-64,-68}, 199))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,123,-13,-108,-7,-112,41,16,45,74,-69,-54,-18,-27,103,0,89,4,-91,-99,97,-128,-39,50,93,123,122,-6,-97,-32,-105,49,56,52,85,-115,17,-80,-55,29,-115,44,77,-89,-55,-17,-22,102,3,107,3,-92,-97,-96,-7,-52,125,27,90,-38,-7,-98,-27,-106,51,33}, 182), com.pp.gossiphub.Guard.d(new byte[]{-63,-51,-89,-109,103,102,30,31,19,-12,-55,-83,-40,49,22,25,27,-16,-39,-15,-90,110,66,56,9}, 132))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,79,-10,-110,-39,-109,52,31,48,73,-80,-51,-22,-37,106,14,69,7,-96,-70,100,-125,36,25,32,120,115,-3,-102,-60,-102,62,63,55,80,-119,20,-77,-44,61,80,105,80,-19,-118,-52,-118,47,2,39,64,-69,-60,-27,-38,-95,-120,-13,-88,-45,60,-37,-3,-34,-75,87,113,93,-12,-108,-7,-111,55,9,-25,-51,39,11,-86,-49,13,71,96,122,-28,-124,-55,76,96,57,33,61,91,-106,-38,-1,-41,119,16,107,20,-75,-104}, 185), com.pp.gossiphub.Guard.d(new byte[]{102,57,18,-32,-59,-16,-68,122,76,43,14,-86,-21,-79,-105,103,86,55,67,-86,-19,-74,-15,-34,44,-34,-37,-23,-85,-115,-25,-33,53,31,115,51,-28,-60,-96,-61,89,77,59}, 53)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,41,43,76,-106,-56,-32,-19,-91,68,101,119,-31,-121,-96,-66,-38,27,91,124,81,-8,-111,-18,85,116,21,65,-47,-16,-119,-46,-115,43,44,42,79,-90,-57,-32,-35,-92,67,100,102,-32,-71,-106,-67,-38,7,90,126,127,-9,-112,-64,-108,52,63,49,86,-112,-50,-21,-36}, 110), com.pp.gossiphub.Guard.d(new byte[]{23,0,-32,-36,-14,-78,127,70,32,30,-84,-115,-22,-82,109,74,53,69,-51,-51,-88,-124,99,107,81,47}, 86))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,16,84,117,103,-15,-105,-62,-114,43,20,43,76,-74,-56,-31,-6,101,3,68,2,-89,-120,31,113,93,124,29,85,25,-66,-97,-74,-45,42,83,116,65,-16,-120,-61,-115,42,55,42,79,-73,7,-90,-61,40,67,101,96,-32,-71,-122,-67,-37,22,90,127,103,55,-42,-13,-25,-77,82,119,93,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-42,99,5,64,-64,31,-72,-113,-68,-35,15}, 87), com.pp.gossiphub.Guard.d(new byte[]{109,57,25,24,-5,-45,-4,-44,58,124,54,18,-28,-46,-83,-45,80,94,63,28,-6,-115,-22,-53,70,70,43,12,-90,-13,-91,-113,119,68}, 34))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,70,-3,-101,-42,-102,63,22,55,80,-85,-44,-11,-62,113,23,66,14,-85,-77,107,-118,47,16,39,65,-120,-60,-27,-3,97,7,56,62,91,-128,27,-70,-33,52,87,112,75,-12,-107,-43,-111,54,5,46,75,-78,-53,-20,-47,-88,-113,-118,-109,42,3,-94,-58,39,-78,94,122,84,-5,-99,-14,-104,48,16,-4,-44,56,18,-79,-42,10,78,107,115,-21,-115,-62,69,103,0,90,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-109}, 192), com.pp.gossiphub.Guard.d(new byte[]{-34,-63,-86,-104,125,8,20,18,-28,-61,-90,-62,67,89,79,63,14,-17,-101,-14,-75,110,25,118,68,118,51,65,-61,37,31,103,77,-89,-117,-117,-100,124,72,107,49,-27,-45}, 141)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-20,98,7,104,63,88,-93,-36,-3,-54,121,31,90,22,-77,-88,-77,-44,46,-100,-17,14,-85,-71,-85,-51,22,72,96,97,-27,-126,-21,-126,39,24,-97,62,91,-113,27,-70,-33,13,87,112,75,-12,-107,-22,-111,55,34,46,75,-109,-53,-20,-57,-88,71,96,121,-28,-124,-59,-127,38,49,94,123,68,59,-38,-1,-3,119,16,74,20,-76,-71,113,-112,41,41,45,74,-93,-54,-17,-12,103,1,66,4,-91,-73,-95,-57,-14,126,27,67}, 37), com.pp.gossiphub.Guard.d(new byte[]{-43,-58,-90,-98,48,106,32,8,-2,-52,-77,-59,40,100,41,12,-22,-48,-30,-57,32,92,75,46,8,-12,-41,-7,-65,114,91,38,84,-38,-36,-69,-107,108,90,34,30}, 148))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,11,50,86,-99,-49,-24,-61,108,13,116,9,-82,-105,-90,-62,9,67,100,126,32,-1,-104,-17,-100,60,61,57,94,-70,-42,-14,-13,115,20,99,-48,-17,-120,-31,-116,45,20,41,78,-128,-58,-29,-50,99,4,127,0,89,-90,29,116,55,-20,-105,-8,23,-79,-110,121,-109,53,25,48,72,-88,-51,-21,-51,-86,73,110,73,-26,-126,-55,-125,36,14,32,121,64,-3,-102,-50,-102,62,53,55,80,-83,20,-77,-44,4,80,104,99,-19,-118,-28,-118,47,22,39,64,-81,13}, 117), com.pp.gossiphub.Guard.d(new byte[]{-117,-102,119,71,32,83,-34,-44,-90,-118,98,13,14,18,-6,-56,-69,-108,38,13,8,21,-84,-127,-15,61,126,-114,14,107,74,-71,-11,-74,-114,53,119,50,2,-72}, 216))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-20,-123,-53,75,92,60,8,-90,-11,-88,-126,123,1,-96,-7,-19,-67,92,125,66,-7,-97,-38,-106,51,30,51,84,-82,-48,-23,-49,-83,76,109,127,-23,-114,-17,-122,34,41,35,68,-98,-64,-104,-45,-99,58,11,58,94,-109,-41,-16,-57}, 173), com.pp.gossiphub.Guard.d(new byte[]{44,-59,-117,-117,-100,124,72,102,53,-24,-62,-69,-63,38,63,109,45,25,-2,-34,-7,-69,120,88,33,6,-4,-34}, 109)))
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{72,54,27,-4,-45,-95,-100,122,70}, 58).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-40,-90,-117,108,67,49,74,-21,-53,-75}, 46).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-64,-86,-128,111,108,93,47,9,-14,-55,-68,-118}, 163).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-44,-71,-104,58,97,51,8,-41,-50,-93,-124,98,76,100,42,-32,-58,-87,-106,71,81,55,8,-13,-6,-52}, 183).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{1,-13,-39,-49,-86,-110,113,82,52,28,-22}, 98).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-57,-80,-101,115,67,55,29,-9,-61,-90,-50,-100,108,68,44,15,-11,-44,-79,-103,115,71}, 46).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{23,-17,-53,-82,-126,111}, 103).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-40,-75,-108,54,71,63,27,-70,-39,-77,-100}, 187).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{92,37,23,-14,-37,-67,-106,126,71,33}, 56).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{2,-17,-14,-112,-70,-99,118,95,119,28,-27,-41,-78,-101,125,86,62,7,-31}, 97).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{61,8,-2,-62,-82,-118,104,71}, 74).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-48,-67,-100,62,78,32,9,-94,-54,-77,-124,38,80,42,22}, 179).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-24,-40,-88,-110,126,71,44,9}, 139).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{34,15,18,-80,-38,-67,-106,127,23,59,5,-9,-49,-83,-35,115,88,61}, 65).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{-19,-39,-75,-99,108,81,57,16,-25,-37,-96,-122}, 157).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{41,6,-27,-119,-74,-128,106,68,55,8,-18,-79,-40,-81,-109,104,78,119,30,-10,-38,-71,-38,119,85}, 74).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-41,-73,-108,96,92,43,12,-24,-62,-68,-116,122}, 179).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{68,41,8,-86,-57,-89,-124,112,49,77,56,29,-75,-34,-80,-114,114,68,123,16,-12}, 39).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,91,-10,-110,-39,-109,52,30,48,73,-94,-51,-22,-46,106,15,118,7,-96,-107,-92,-60,5,65,102,111,-34,-3,-102,-13,-102,63,7,55,81,-118,-44,-11,-36}, 185), com.pp.gossiphub.Guard.d(new byte[]{29,27,-28,-110,-91,-97,47,123,62,9}, 85))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,126,-42,55,17,25,21,-26,-36,-78,-104,47,124,34,15,-32,-49,-67,-56,79,79,49,68,-88,-126,-114,-112,-102,112,29,12,26,-12,-36,-76,-48,54,-43,-14,-23,114,23,110,15,-88,-121,-84,-51,56,73,111,96,38,-59,-30,-12,98,6,71,63,88,-77,-36,-4,-3,121,30,103,-42,-11,-110,-64,-110,55,26,47,72,-67,12,27,58,-87,72,97,74,-27,-126,-3,-126,39,12,95,120,79,60,-37,-4,-29,120,17,100,21,-77,-76,114,-111,54,41,46,75,-76,-53,-20,-59,104,0,65,-59,-28,-123,-47,65,96,57,59,61,90,-124,-38,-2,-13,-70,86,115,76,-13,-108,-18,-112,41,55,45,75,-122,-54,-17,-3,-89,70,99,93,-29,-124,-19,-128,-40,25,93,121,95,16}, 155) +
                        com.pp.gossiphub.Guard.d(new byte[]{-55,-17,-49,-88,-123,-121,-116,107,79,51,127,-98,59,16,59,92,-89,24,5,25,-10,-33,-74,-122,98,16,-81,-56,44,76,108,103,-23,-114,-9,-122,35,14,35,68,-96,-64,-103,-32,-99,58,50,58,95,-80,23,-74,-45,49,83,117,118,-16,-119,-37,-115,43,44,-22,9,-82,-117,-90,-62,3,67,100,122,-32,-72,-71,125,-100,61,61,57,94,-115,-42,-14,-7,115,20,74,16,-87,-112,-83,-54,37,74,111,76,-25,-127,-50,68,99,4,121,0,89,-100,-35,-6,-19,122,30,85,23,-80,-102,-76,-43,44,-111,48,73,-88,-51,-22,-44,106,14,87,7,-95,-94,100,34,-14,-47,-84,-90,-34,-3,-102,-9,-102,63,6,-9,-70,122,87,56,82,-57,-47,-93,-101,104,12,-85,-52,47,72,97,89,-27,-126,-21,-126,36,4,-75}, 41) +
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-43,56,-98,-17,-55,94,88,42,13,-20,-113,-25,6,-93,-95,-93,-60,43,64,25,104,29,-70,-109,122,-103,62,17,54,83,-85,-45,-11,-18,112,8,73,-51,-20,-115,-30,-119,46,25,-26,5,-94,-75,-94,-58,7,127,24,111,28,-68,-67,-71,-34,16,-106,53,82,-122,-46,-9,-50,111,8,84,12,-84,-89,-87,-50,18,70,98,105,-29,-124,-10,-128,-39,33,93,122,95,58,-39,-2,-49,118,18,89,19,-76,-82,-80,-56,9,77,106,119,42,1,-88,-63,40,69,99,110,-30,-121,-17,-65,-40,35,92,125,111,-7,-97,-38,-106,51,12,-13,18,-74,-104,-81,-55,38,76,108,76,32,8,-89,-64,3,68,101,74,-31,-122,-115,-66,-37,9,-101,58,95,-115,-41,-16,-59,116,20,83,17,-74,-121,111}, 83),
                        com.pp.gossiphub.Guard.d(new byte[]{105,89,-74,-31,-75,-125,50,22,28,14,-5,-61,-81,-125,42,123,39,4,-19,-64,-80,-61,74,72,52,127,85,-67,-13,-85,-97,119,24,7,23,-5,-47,-65,-43,49,-46,-49,-6,-83,-36,-86,-124,108,68,103,7,-16,-48,-84,-49,114,89,81,61,14,-68,-52,-77,-115,112,23,34,29,-15,-109,-75,-112,125,74,96,103}, 88) +
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-79,-98,-115,-107,120,81,121,59,-8,-33,-69,-121,51,93,35,80,-35,-63,-82,-121,110,94,58,72,-31,-44,-86,-119,35,70,51,15,15,-6,-46,-85,-107,54,25,61,25,-30,-48,-90,-45,100,80,60,26,-21,-115,-83,-123,110,9,60,6,-10,-123,-123,-109,114,77,57,127,17,-17,-100,-105,-107,122,83,119,32,-12,-40,-90,-105,63,58}, 128) +
                        com.pp.gossiphub.Guard.d(new byte[]{104,84,-71,-21,-78,-102,112,87,39,82,-74,-29,-69,-113,106,73,108,74,-32,-58,-25,-126,119,75,51,6,-18,-41,-47,-2,-119,115,27,56,0,-24,-42,-91,-122,52,64,38,16,-9,-54,-67,-51,111,71,47,8,-26,-53,-65,-59,44,86,50,65,-12,-16,-98,-80,-99,99,26,21,14,-71,-106,-25,-63,35,27,112}, 91)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-59,-81,-128,-104,-110,-100,105,85,57,17,-72,-12,-66,-108,123,64,114,50,-30,-38,-89,-98,105,89,106,66,-88,-24,-74,-128,106,3,18,0,-18,-6,-46,-6,-36,-5,-100,-61,-104,49,8,53,82,-71,-46,-9,-62,111,9,74,-52,-21,-116,-34,-120,32,33,37,66,-83,-62,-26,-25,-97,56,13,-4,27,-68,-86,-72,-47,60,85,114,67,50,97,0,79,110,11,96,11,-84,-105,-88,-63,42,69,98,81,34,-63,-26,-59,-98,59,14,59,93,-98,24,-73,-48,19,84,117,74,-15,-106,-29,-114,42,43,-21,10,-81,-69,103,-122,35,33,35,68,-98,-64,-104,-43,80,124,29,98,25,-66,-120,-74,-45,13,83,117,124,-16,-119,-37,77,108,13,115,9,-82,-117,-90,-62,3,67,103,69,10}, 36) +
                        com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-54,-81,-128,-4,-79,-108,114,72,122,86,-72,-15,-93,-112,120,19,125,81,-46,-64,-95,-98,120,11,-86,-49,36,71,97,98,-28,-123,-39,-127,39,24,-98,61,90,-100,-38,-1,-30,119,17,88,20,-75,-87,-79,-42,49,78,107,66,-21,-116,-19,-120,32,45,-27,4,-91,-102,-95,-58,-3,126,27,74,27,-67,-76,-72,-47,57,85,114,77,50,-47,-10,-35,110,11,115,11,-84,-65,-88,-64,1,-123,-123,-109,114,77,57,127,-98,59,57,59,92,-68,-40,-15,-38,117,18,109,-46,54,114,32,1,-2,-40,-21,-85,101,68,96,70,101,2,101,2,-89,-97,-33,-8,-43,124,30,126,-13}, 36) +
                        com.pp.gossiphub.Guard.d(new byte[]{81,119,70,32,13,107,39,-17,-33,-83,-117,33,5,-92,-59,7,65,102,117,30,-69,-118,-69,-36,49,-104,55,80,-77,-44,-11,-51,113,23,80,14,-86,-85,107,-118,47,26,39,65,-126,-60,-27,-49,97,7,56,62,91,-82,27,-70,-33,30,87,112,93,-12,-107,-32,-111,54,58,-18,13,-86,-66,-86,-49,56,71,97,100,-28,-123,-22,65,96,57,49,61,90,-73,-38,-1,-6,-73,-111,-108,-127,103,93,124,52,-3,-57,-69,-119,44,10,-87,-50,43,70,98,105,-29,-124,-18,-128,-39,50,93,122,66,-6,-97,-26,-105,48,5,-12,19,-76,-92,-80,-55,62,77,107,106,-22,-113,-32,70}, 177),
                        com.pp.gossiphub.Guard.d(new byte[]{111,83,-68,-17,-69,-119,56,16,26,20,-31,-35,-79,-103,48,108,38,12,-29,-40,-22,-86,122,82,47,22,-31,-47,-30,-54,32,80,78,56,18,-69,-22,-72,-106,114,90,114,84,113,50,69,-48,110,91,57,3,-90,-39,-80,-122,100,85,101,5,-10,-42,-82,-115,-98,106,84,63,26,-10,-43,-95,-39,28}, 94) +
                        com.pp.gossiphub.Guard.d(new byte[]{-13,-50,-33,78,84,63,16,-70,-6,-73,-98,120,70,116,92,-78,-9,-91,-118,98,13,99,75,-56,-58,-89,-108,114,5,45,13,-94,-59,-78,-80,-114,121,83,44,20,-71,-39,-71,-110,53,64,50,2,-79,-15,-65,-98,97,85,107,5,-5,-120,-123,-119,106,87,55,66,-64,-52,-45,-16,-9}, 193) +
                        com.pp.gossiphub.Guard.d(new byte[]{8,116,89,-51,-60,-77,-43,51,127,55,7,-11,-61,-23,-51,106,68,56,73,-60,-62,-80,-128,104,3,0,24,-16,-2,-51,-82,-36,51,119,56,0,-73,-6,-93,-38,51,3,97,64,-90,-114,-21,-52,127,69,46,15,-21,-61,-27,-91,118,86,46,77,59,-20,-44,-86,-98,59}, 59)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-53,-19,-50,-90,-121,-31,-87,101,86,44,2,-24,-65,-3,-81,-123,107,78,54,88,-38,-33,-69,-111,97,18,5,9,-20,-63,-94,-126,43,1,105,39,-9,-61,-85,-60,83,67,47,5,19,-71,-99,60,93,-128,-39,-2,-55,118,19,126,19,-76,-125,-80,-56,9,-115,44,77,-99,-55,-17,-32,102,3,106,3,-91,-90,-96,-7,-50,-67,92,125,105,-7,-98,-3,-106,51,4,-13,18,-73,-100,-81,-56,51,76,109,70,-23,-114,-11,70,101,2,69,2,-89,-104,-33,-8,-47,124,28,93,-39,-8,-111,-59,85,116,21,87,17,-74,-80,-82,-54,7,-122,42,79,-80,-57,-32,-38,100,5,91,1,-89,-110,-34,-5,-23,-69,90,127,65,-9,-112,-7,-108,52,53,49,85,-85,36}, 43) +
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,4,-27,-54,74,71,46,8,-10,-124,-20,-62,82,85,77,57,24,-68,-108,-6,-66,125,90,37,85,116,21,126,17,-73,-88,-82,-53,23,75,109,110,40,-57,-32,-30,100,5,88,1,-89,-110,-34,-5,-25,123,28,103,24,-79,-104,-75,-46,55,82,118,123,47,-50,-21,-44,107,12,75,8,-95,-80,-91,-61,14,66,103,79,31,-72,-125,124,-101,60,31,56,81,-87,-43,-13,-20,114,22,87,-49,79,93,60,7,-13,-119,40,65,-86,-59,-30,-35,-94,-19,-81,-68,-107,61,106,58,22,-20,-35,-9,22,-77,-110,-77,-44,46,80,105,70,-19,-119,-17,96}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-88,-64,47,-117,-28,-60,78,68,54,58,18,-70,-100,59,92,-65,-40,-15,-55,117,19,76,18,-74,-73,111,-114,43,30,43,77,-114,-56,-31,-53,101,3,68,2,-89,-110,31,-66,-37,26,91,124,81,-8,-111,-28,-107,50,38,-14,-39,-16,-119,-32,-115,43,38,42,79,-89,-57,-32,-37,100,5,87,1,-89,-110,-34,-5,-60,-69,90,126,80,-9,-111,-13,-108,52,20,-8,-48,-17,-120,-34,76,-84,-21,-68,-100,104,11,17,5,-13,-123,-31,0,89,-90,-35,-5,-10,122,31,114,23,-80,-118,-76,-43,51,-111,48,73,-101,-51,-22,-61,106,14,69,7,-96,-70,-92,-60,15,65,102,111,30,-70,-73,-69,-36,43,-104,55,80,-128,-44,-11,-62,113,23,78,14,-85,-124,106}, 72),
                        com.pp.gossiphub.Guard.d(new byte[]{-108,-22,-61,86,64,48,127,89,-47,-35,-82,-108,122,80,119,53,-25,-51,-93,-122,126,16,2,7,-29,-55,-71,-54,93,81,36,9,-22,-54,-29,-55,33,111,79,59,19,-68,-21,-69,-105,125,91,113,85,-32,-36,-14,-112,101,91,33,64,-17,-60,-92,-121,109,68,50,75,-114}, 165) +
                        com.pp.gossiphub.Guard.d(new byte[]{43,22,119,38,-4,-41,-72,-46,82,95,38,0,-2,-116,-28,-54,90,93,53,1,-32,-124,-20,-62,70,69,82,45,93,-11,-43,-6,-99,106,88,38,17,-5,-60,-68,-47,113,65,42,77,-8,-54,-70,-55,73,87,54,9,-3,-125,-83,-109,32,83,81,62,23,-69,-20,-72,-108,98,83,123,126}, 25) +
                        com.pp.gossiphub.Guard.d(new byte[]{29,99,76,-34,-39,-84,-56,32,106,32,18,-26,-50,-26,-64,-103,113,79,124,55,-1,-49,-67,-101,54,119,45,3,-13,-62,-93,-49,38,96,45,19,-86,-27,-66,-55,38,23,116,83,-85,-127,-26,-1,-83,109,89,62,30,-71,-21,-78,-102,112,87,39,29,-29,-111}, 46)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{102,2,99,-51,34,6,12,62,11,-13,-33,-77,-38,73,81,57,86,-33,-43,-66,-46,58,16,0,30,-24,-62,-21,-70,104,70,34,10,-94,-124,35,68,-101,-64,-103,-32,-99,58,17,58,95,-86,-41,-15,-14,-76,83,116,102,-16,-120,-55,-115,42,5,42,78,-113,-57,-32,-43,-92,67,100,114,-32,-71,-108,-67,-38,43,-102,57,94,-69,-42,-13,-54,115,20,125,16,-87,-100,109,-116,45,44,41,78,-65,-58,-29,-56,99,5,70,-64,31,-72,-82,124,-101,60,60,56,81,-119,-43,-13,-8,-65,81,118,87,-18,-117,-13,-117,44,48,40,64,-117,-59,-30,-10,-94,65,102,102,30,-69,-112,-69,-35,30,88,114,82,31}, 134) +
                        com.pp.gossiphub.Guard.d(new byte[]{124,28,114,-41,56,116,57,28,-6,-64,-14,-34,48,127,39,3,-1,-117,-27,-55,74,72,41,22,-16,-58,-80,-110,32,-1,-104,-15,-100,60,61,57,94,-116,-42,-14,-13,-77,82,119,119,-17,-120,-41,-116,44,39,41,78,-100,-58,-29,-38,99,4,111,0,89,-70,-35,-5,-16,-70,89,126,79,-10,-109,-42,-109,52,39,48,72,-125,-51,-22,-60,106,15,118,-57,-26,-125,-30,-125,36,30,32,120,97,-3,-101,-36,90,-40,-56,-89,-102,108,20,-77,-44,61,80,105,80,45,96,36,9,-30,-120,-111,-121,105,81,38,66,97,6,25,62,91,-93,-37,-4,-47,120,18,114,-1}, 156) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,114,93,61,18,118,35,-5,-49,-86,-119,44,10,-87,-50,33,70,99,91,-29,-123,-34,-128,-40,25,-99,60,93,-94,-39,-1,-6,118,19,75,19,-75,-74,-80,-55,18,-115,44,77,-116,-55,-18,-49,102,3,118,3,-92,-76,96,119,-98,59,18,59,93,-108,-40,-15,-39,117,18,109,18,-73,-91,-81,-55,0,76,109,82,41,-56,-32,-50,101,3,104,2,-90,-122,22,126,-99,58,40,-6,-34,89,66,34,26,-71,-25,-77,-127,55,15,-82,-53,52,75,109,100,-24,-127,-20,-123,34,28,34,71,-95,63,-34,-5,-23,123,28,113,24,-80,-69,-75,-46,12,82,118,125,-17,-120,-3,-116,44,33,41,78,-75,6,-91,-62,22,66,103,80,31,-71,-68,-68,-35,50,-104}, 182),
                        com.pp.gossiphub.Guard.d(new byte[]{41,25,118,33,-11,-61,-14,-42,92,78,59,3,-17,-61,-22,-71,97,73,102,47,-27,-50,-30,-54,32,80,78,56,18,-69,-22,-72,-106,114,90,114,84,-25,-35,-15,-111,122,90,34,65,-24,-59,-89,-122,98,69,49,74,-119}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,76,-95,-16,-42,-67,-106,60,120,53,16,-10,-60,-10,-38,52,99,59,31,-29,-113,-31,-51,78,68,37,26,-4,-62,-76,-106,36,74,44,65,-28,-19,-47,-83,-104,116,77,55,88,-10,-40,-79,-44,103,83,33,80,-50,-34,-67,-128,114,10,38,26,-89,-22,-86,-121,104,2,23,1,19,-21,-40,-14,-15}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-30,-34,47,123,62,9,-85,-115,-102,-100,102,65,32,67,-93,-60,-82,-110,-33,77,73,61,28,-1,-103,-102,-114,102,84,39,0,-78,-103,-99,-114,118,13,0,29,-92,-119,-6,-46,54,12,100,69,-94,-32,-75,-85,-111,48,104,58,10,-71,-21,-89,-109,112,80,114}, 209)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{112,8,105,-61,44,12,6,8,-3,-55,-91,-115,36,103,48,0,-25,-16,-48,-3,-72,116,77,55,88,-68,-106,-102,-124,118,92,113,32,-18,-64,-88,-128,44,10,-87,-50,29,70,99,90,-29,-124,-21,-128,-39,44,93,123,124,58,-39,-2,-32,118,18,83,19,-76,-97,-80,-56,9,77,106,91,42,-55,-18,-12,102,3,110,3,-92,-111,96,-65,-40,49,92,125,68,-7,-98,-5,-106,51,6,-13,18,-73,-74,-81,-56,53,76,109,70,-23,-113,-64,70,101,2,80,-62,-31,-122,-70,-66,-37,3,91,125,114,53,-41,-16,-51,116,21,109,17,-74,-74,-82,-54,1,75,108,124,40,-57,-32,-36,100,5,110,1,-89,-104,-34,-8,-40,-111}, 144) +
                        com.pp.gossiphub.Guard.d(new byte[]{83,117,89,62,15,13,2,-27,-59,-71,-55,39,7,21,17,-27,-50,-85,-113,97,63,17,125,59,-2,-41,-86,-40,-9,-112,-7,-108,52,53,49,86,-108,-50,-22,-21,-85,74,111,111,-25,-128,-33,-124,36,47,33,70,100,-2,-101,-30,-101,60,23,56,81,-78,-43,-13,-8,-78,81,118,87,-18,-117,-50,-117,44,63,40,64,-117,-59,-30,-52,98,7,126,-1,30,-69,-102,-69,-36,38,88,112,105,-11,-109,-44,82,-48,-64,-65,-126,116,12,-85,-52,37,72,97,88,37,104,44,1,-22,-128,-23,-65,-111,105,94,122,-103,62,17,54,83,-85,-45,-12,-39,112,10,106,-25}, 179) +
                        com.pp.gossiphub.Guard.d(new byte[]{83,117,88,62,15,105,62,-8,-54,-83,-116,47,7,-90,-61,34,67,100,94,-32,-72,-95,-67,-37,28,-102,57,94,-81,-42,-14,-7,115,20,78,16,-88,-87,-83,-54,23,-118,41,78,-127,-58,-29,-52,99,4,115,0,89,-117,29,116,-101,60,23,56,80,-101,-43,-14,-36,114,23,110,15,-88,-72,-84,-52,7,73,110,95,38,-59,-29,-53,98,6,107,63,89,-69,21,123,-102,63,43,-9,-47,84,65,39,29,-68,-28,-82,-98,42,12,-85,-52,49,72,96,107,-27,-126,-23,-126,39,31,95,120,92,60,-37,-4,-20,120,17,126,21,-77,-66,-78,-41,15,79,105,96,-20,-115,-6,-119,47,44,38,67,-74,3,-94,-57,21,127,24,109,28,-68,-69,-71,-34,63,-105}, 179),
                        com.pp.gossiphub.Guard.d(new byte[]{86,-88,-123,-112,-126,114,1,103,19,31,-24,-46,-72,-110,57,124,37,23,-14,-37,-67,-46,85,95,56,0,-83,-121,-21,-91,121,77,41,70,-43,-59,-83,-121,109,7,31,42,18,-68,-38,-81,-115,119,26,53,26,-6,-35,-73,-110,100,1,68}, 103) +
                        com.pp.gossiphub.Guard.d(new byte[]{94,-91,-118,-103,-127,100,77,101,39,-20,-53,-81,-109,-33,49,29,15,15,-5,-44,-79,-103,119,21,123,83,-43,-44,-67,-100,46,68,34,75,-18,-37,-89,-105,98,74,51,13,-94,-64,-82,-69,-34,105,93,43,90,-40,-56,-89,-102,108,20,60,0,-79,-4,-96,-115,102,12,29,11,-27,-35,-94,-56,15}, 108) +
                        com.pp.gossiphub.Guard.d(new byte[]{9,119,88,-62,-59,-80,-44,52,97,37,17,-24,-53,-22,-52,109,69,59,72,-44,-46,-92,-125,102,2,3,25,15,-1,-50,-81,-37,50,116,57,15,-74,-7,-94,-35,50,3,101,95,-89,-115,-22,-53,75,92,60,8,-85,-15,-91,-109,34,114,48,58,27,-7,-99}, 58)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-85,-51,46,-122,-25,-63,73,69,54,12,-30,-56,-97,-119,-100,106,94,50,22,-12,-45,-20,-71,117,64,38,81,-61,-37,-81,-125,104,11,97,73,-57,-41,-93,-117,36,115,35,15,-27,-13,-103,-3,28,-67,-96,-71,-34,41,86,115,94,-13,-108,-29,-112,40,41,-19,12,-83,-67,-87,-49,0,70,99,74,-29,-123,-58,-128,-39,46,-99,60,93,-119,-39,-2,-35,118,19,100,-45,-14,-105,-4,-113,40,19,44,77,-90,-55,-18,-43,-90,69,98,101,-30,-121,-8,-65,-40,49,92,124,125,57,-40,-15,-27,-75,84,117,119,-15,-106,-48,-114,42,39,-26,10,-81,-112,-89,-64,58,68,101,123,-31,-121,-78,-66,-37,9,-101,58,95,-95,-41,-16,-39,116,20,85,17,-75,-117,68}, 75) +
                        com.pp.gossiphub.Guard.d(new byte[]{-128,-40,54,-109,-4,-72,117,80,54,4,-74,-102,-12,-74,124,84,34,8,-9,-115,-29,-53,77,76,37,20,-90,69,98,79,-30,-122,-57,-65,-40,6,92,124,125,57,-40,-15,-15,117,18,73,18,-74,-67,-81,-56,22,76,109,84,-23,-114,-23,-122,35,0,35,69,-118,0,-33,-8,-59,124,29,88,25,-66,-95,-74,-46,25,83,116,94,-16,-119,-16,77,108,13,108,9,-82,-104,-90,-62,27,67,101,102,32,94,78,45,16,-30,-102,57,94,-69,-42,-13,-54,-77,-2,-66,-109,100,14,27,13,-25,-33,-84,-56,-25,-128,-29,-124,37,29,33,70,87,-2,-104,-8,113}, 96) +
                        com.pp.gossiphub.Guard.d(new byte[]{-63,-25,-10,80,-67,-101,-116,-101,111,93,112,86,117,18,117,18,-73,-113,-81,-55,18,76,108,109,41,-56,-31,-11,101,3,92,2,-90,-89,-33,-8,-48,-68,91,124,127,-8,-111,-2,-107,50,1,50,87,-123,15,102,-115,42,5,42,78,-123,-57,-32,-54,100,5,124,1,-90,-118,-34,-6,-15,123,28,97,-40,-9,-111,-3,-108,52,25,49,87,-87,7,109,-116,45,57,-23,-49,70,83,49,11,-82,-10,-96,-112,-40,62,-35,-6,-61,122,30,85,23,-80,-97,-76,-43,45,81,118,78,46,-51,-22,-2,106,15,96,7,-95,-88,-92,-59,29,65,103,82,30,-69,-116,-69,-35,18,88,113,68,53,-44,-11,-25,113,22,127,14,-86,-83,-85,-52,33,-119}, 33),
                        com.pp.gossiphub.Guard.d(new byte[]{89,-87,-122,-111,-123,115,2,102,44,30,-21,-45,-65,-109,58,110,57,1,-13,-35,-69,-97,118,11,28,14,-3,-39,-20,-72,126,72,38,3,-90,-114,-28,-84,114,68,46,127,46,-4,-46,-66,-106,62,24,35,25,-75,-43,-90,-122,126,29,44,1,-29,-62,-82,-119,125,6,77}, 104) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,76,-95,-16,-42,-67,-106,60,120,53,16,-10,-60,-10,-38,52,118,60,20,-30,-56,-73,-51,35,11,13,12,-27,-44,-26,-116,106,3,38,19,-17,-17,-38,-78,-117,117,26,56,22,-13,-106,-95,-107,99,18,16,0,-1,-62,-76,-52,100,88,105,36,-24,-59,-82,-60,85,67,45,21,26,-80,-73}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-84,-112,-3,-87,104,95,121,95,-64,-41,-93,-111,52,18,55,31,-3,-114,-102,-115,125,79,105,42,-2,-42,-92,-105,112,2,105,45,30,-26,-99,-112,-115,52,25,106,66,-90,-100,-12,-43,50,112,37,27,-31,-128,-104,-118,122,9,27,23,-29,-64,-96,-62}, 159)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{122,30,127,-39,54,18,24,18,-25,-33,-77,-121,46,110,62,10,-16,-48,-24,-90,111,72,100,72,-94,-18,-80,-70,-112,61,108,58,20,-4,-44,-16,-42,-11,-110,-55,-110,55,14,47,72,-89,-52,-19,-40,105,15,64,-58,-27,-126,-44,-126,38,39,95,120,83,-4,-100,-35,-103,62,7,-10,21,-78,-96,-78,-41,58,79,104,93,44,-53,-20,-59,104,1,120,5,-94,-113,-94,-57,50,-65,94,123,122,-5,-100,-31,-104,49,26,53,83,-108,18,-79,-42,28,-114,45,74,-114,-54,-17,-9,103,1,78,-55,-29,-124,-7,-128,-39,33,93,122,98,-6,-98,-43,-105,48,32,-12,19,-76,-120,-80,-55,34,77,107,108,-22,-116,-20,109}, 154) +
                        com.pp.gossiphub.Guard.d(new byte[]{64,24,118,-45,60,120,53,16,-10,-60,-10,-38,52,114,63,28,-1,-113,-31,-51,75,78,39,26,-88,71,96,73,-28,-124,-59,-127,38,4,94,122,123,59,-38,-1,-1,119,16,79,20,-76,-65,-79,-42,20,78,107,82,-21,-116,-25,-120,33,2,37,67,-120,2,-95,-58,-57,126,27,94,27,-68,-81,-72,-48,27,85,114,92,-14,-105,-18,79,110,11,106,11,-84,-106,-88,-64,25,69,99,100,34,96,48,47,18,-28,-100,59,92,-75,-40,-15,-56,-75,-8,-68,-111,122,16,25,15,-31,-39,-82,-54,-23,-114,-31,-122,35,27,35,68,-87,-64,-102,-6,119}, 160) +
                        com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-1,91,-76,-108,-127,-123,113,72,43,74,-84,75,108,79,-24,-127,-7,-123,35,60,34,70,-121,63,-34,-5,-60,123,29,84,24,-79,-87,-75,-45,20,82,119,108,47,-50,-21,-22,107,12,97,8,-95,-108,-91,-62,22,-126,-23,0,89,-80,-35,-5,-10,122,31,119,23,-80,-117,-76,-43,7,81,119,98,-18,-117,-12,75,106,14,96,7,-95,-114,-92,-60,36,-120,-32,63,88,-114,28,124,59,-20,-52,-72,-37,65,85,35,85,-79,80,105,86,-19,-117,-58,-118,47,2,39,64,-70,-60,-27,-61,-95,64,25,75,29,-70,-109,-70,-34,21,87,112,106,-12,-108,-33,-111,54,31,46,74,-121,-53,-20,-37,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84,58}, 24),
                        com.pp.gossiphub.Guard.d(new byte[]{-4,-62,43,126,40,24,-89,-127,-119,-123,118,76,34,8,95,-35,-49,-67,-127,99,25,25,30,-5,-107,-1,-45,93,65,53,1,-82,-3,-83,-123,111,69,111,71,-14,-54,-28,-126,119,85,47,114,29,-14,-46,-75,-97,122,76,121,124}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{-117,-10,-41,70,92,55,24,-78,-14,-65,-122,96,94,108,68,-86,-24,-91,-118,105,5,107,67,-59,-60,-83,-84,-34,116,82,123,30,-21,-41,-89,-110,122,67,61,82,-16,-34,-85,-50,121,77,59,74,-56,-40,-73,-118,124,4,44,16,-95,-20,-48,-67,-106,60,109,59,21,-19,-46,-8,-1}, 185) +
                        com.pp.gossiphub.Guard.d(new byte[]{-67,-125,-20,-66,121,76,104,64,-43,-47,-91,-124,103,6,96,57,17,-17,-100,-120,-114,120,95,50,86,-41,-51,-93,-109,98,67,111,70,-64,-51,-77,-54,69,94,105,70,-73,-111,-13,-53,33,6,31,31,8,-24,-44,-9,-83,121,71,118,38,-28,-42,-73,-107,49}, 142)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-69,-35,62,-106,-9,-47,89,85,38,28,-14,-40,-17,-66,104,66,44,31,-32,-58,-25,-96,119,75,48,22,-95,-26,-34,-78,-111,60,16,122,54,-24,-46,-72,-43,68,82,60,20,-4,-120,-18,13,-86,-79,-86,-49,54,71,96,79,-28,-123,-16,-127,39,24,-98,61,90,-116,-38,-2,-1,119,16,123,20,-76,-75,-79,-42,63,-114,45,74,-104,-54,-17,-62,103,0,117,-60,-29,-124,-19,-128,-39,32,93,122,87,-6,-97,-22,87,118,19,82,19,-76,-119,-80,-55,34,77,107,108,42,-55,-18,-12,-90,69,98,102,-30,-121,-33,-65,-39,22,-111,59,92,-95,-40,-15,-55,117,18,74,18,-74,-67,-81,-56,24,-116,43,76,-80,-56,-31,-54,101,3,68,2,-92,-124,53}, 91) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,23,103,-64,45,111,36,3,-25,-37,-25,-55,37,97,45,7,-13,-57,-58,-2,-46,60,124,63,20,-21,-105,54,83,-72,-45,-11,-10,112,9,85,13,-85,-84,106,-119,46,32,38,67,-98,-61,-27,-20,96,57,37,61,90,-91,-38,-1,-42,119,16,113,20,-76,-71,113,-112,41,22,45,74,-119,-54,-17,-2,103,1,72,4,-91,-115,-95,-58,-63,-66,93,122,93,-6,-97,-25,-105,49,42,52,84,-107,17,17,31,-2,-63,-75,-53,-22,-113,-28,-121,32,27,-28,-81,109,66,43,127,40,-4,-48,-82,-97,57,-40,-15,-48,117,18,108,18,-73,-104,-81,-53,41,-90}, 145) +
                        com.pp.gossiphub.Guard.d(new byte[]{-71,-33,62,-104,-11,-45,64,70,48,23,-22,-119,-19,12,-83,-116,-87,-50,56,70,98,123,-29,-123,-58,64,-97,56,5,60,92,-105,-39,-2,-24,118,18,83,19,-76,-83,112,-113,40,43,44,77,-94,-55,-18,-43,102,3,81,-61,42,-63,-26,-15,-98,58,49,59,92,-74,-40,-15,-56,117,18,70,18,-74,-67,-81,-56,53,-116,43,77,-95,-56,-32,-51,101,3,101,-53,33,-64,-103,-51,93,-69,-6,-81,-115,119,26,2,20,-28,-108,-14,17,-74,-105,-82,-54,1,75,108,67,-24,-127,-7,-123,34,2,-30,1,-90,-118,-34,-5,-44,123,29,84,24,-79,-87,-75,-45,30,82,119,64,-17,-119,-58,-116,45,24,-23,8,-95,-77,-91,-62,51,66,102,97,31,-72,-107,125}, 89),
                        com.pp.gossiphub.Guard.d(new byte[]{41,25,118,33,-11,-61,-14,-42,92,78,59,3,-17,-61,-22,-71,109,73,33,16,-19,-51,-30,-89,114,112,77,41,92,-35,-37,-75,-108,55,29,117,59,-29,-41,-65,-48,95,79,35,9,-25,-115,-23,-100,104,6,36,17,-9,-51,-20,-125,-112,112,83,57,24,-18,-105,-46}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{120,71,-88,-9,-81,-122,111,3,1,14,-23,-15,-51,-3,-45,59,127,55,29,-27,-47,-84,-44,60,18,22,21,-30,-35,-19,-123,101,10,45,26,-24,-42,-95,-117,116,76,97,1,17,-6,-99,-88,-102,106,25,25,7,-26,-39,-83,-45,125,67,112,35,-31,-50,-89,-53,92,72,36,18,-29,-117,-50}, 74) +
                        com.pp.gossiphub.Guard.d(new byte[]{-126,-2,-49,91,94,41,75,-83,-6,-68,-122,97,64,99,67,-28,-50,-78,-1,-83,105,93,60,31,-71,-6,-82,-122,116,71,32,82,-71,-3,-82,-106,45,96,61,68,-87,-102,-14,-42,44,4,101,66,-64,-43,-53,-79,-48,72,90,42,89,-53,-57,-77,-112,112,18}, 177)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,11,-27,-54,46,100,38,19,-21,-57,-85,-62,69,69,90,46,93,-49,-34,-69,-39,92,94,32,16,-26,-109,-7,-47,95,95,43,3,-84,-5,-85,-121,109,75,97,69,100,5,88,1,-90,-95,-34,-5,-42,123,28,107,24,-80,-79,117,-108,53,37,49,87,-120,-50,-21,-62,107,13,78,8,-95,-106,101,-124,37,49,33,70,85,-2,-101,-20,91,122,31,116,23,-80,-117,-76,-43,62,81,118,93,46,-51,-22,-19,106,15,112,7,-96,-119,-92,-60,5,-127,32,121,109,61,-36,-3,-1,121,30,72,22,-78,-65,126,-110,55,8,47,72,-78,-52,-19,-13,105,15,74,6,-93,-79,99,-126,39,25,95,120,81,-4,-100,-35,-103,61,19,-36}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-34,-6,-44,-75,-102,-102,-105,126,88,38,84,-68,-110,-98,-120,118,73,40,2,-85,-123,-23,-81,98,75,54,68,99,4,109,0,88,-103,-35,-6,-32,122,30,95,-41,-10,-109,-45,-109,52,43,48,72,-125,-51,-22,-16,106,15,118,7,-96,-117,-92,-59,38,65,103,84,-34,-3,-102,-29,-102,63,58,55,80,-125,-44,-12,-1,113,22,96,14,-85,-110,107,-118,47,14,39,64,-70,-60,-28,-3,97,7,56,-2,-68,108,75,54,0,-72,87,112,89,-12,-107,-20,81,-36,-64,-83,-122,44,125,43,5,-3,-62,-26,5,-94,-123,-94,-57,63,127,24,117,28,-66,-98,83}, 62) +
                        com.pp.gossiphub.Guard.d(new byte[]{73,111,78,40,5,99,48,-10,-64,-89,-70,-39,61,-36,-3,-36,121,30,104,22,-78,-85,-77,-43,22,-112,47,72,-75,-52,-20,-25,105,14,88,6,-94,-93,-93,-60,29,-128,95,120,123,-4,-99,-14,-103,62,5,54,83,-127,19,122,-111,54,1,46,74,-127,-53,-20,-58,104,1,120,5,-94,-74,-94,-58,13,127,24,101,-36,-5,-99,-15,-104,48,29,53,83,-75,27,113,-112,41,61,-19,-53,74,95,61,7,-86,-14,-92,-108,36,2,-95,-58,-57,126,26,81,27,-68,-109,-72,-47,41,85,114,82,50,-47,-10,-6,110,11,100,11,-83,-92,-88,-63,25,69,99,110,-30,-121,-16,-65,-39,22,92,125,72,57,-40,-15,-29,117,18,99,18,-74,-79,-81,-56,37,-115}, 169),
                        com.pp.gossiphub.Guard.d(new byte[]{8,118,87,-62,-44,-92,-45,53,125,49,26,-32,-50,-92,-53,78,76,45,23,-90,-10,-95,-126,34,101,41,41,27,-17,-100,-16,-38,86,72,50,24,-75,-28,-78,-100,116,92,104,78,-7,-61,-21,-117,124,92,40,75,-26,-53,-83,-116,100,67,75,112,119}, 57) +
                        com.pp.gossiphub.Guard.d(new byte[]{32,31,112,63,-25,-50,-89,-53,73,70,33,9,-11,-123,-21,-61,77,89,57,56,27,-13,-100,-12,-38,94,93,58,5,-75,-35,-67,-46,117,66,32,30,-23,-61,-68,-124,41,73,41,2,-91,-48,-94,-110,33,97,79,46,17,-27,-101,-75,-117,56,123,57,22,-1,-109,-124,-112,124,90,43,67,-122}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{-128,-4,-47,69,92,43,77,-85,-8,-66,-120,111,66,97,69,-30,-52,-80,-63,83,107,95,58,25,-69,-8,-96,-120,118,69,38,84,-69,-1,-80,-120,47,98,59,66,-85,-104,-4,-40,46,6,99,68,-62,-41,-75,-113,-46,74,92,44,91,-55,-55,-67,-110,114,20}, 179)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-64,-104,-7,83,-68,-100,-106,-104,109,89,53,29,-76,-12,-67,-126,99,70,62,77,-60,-54,-72,-117,103,85,102,78,-92,-20,-78,-124,110,63,110,60,18,-2,-42,-2,-40,-9,-112,-49,-108,53,12,49,86,-91,-50,-21,-34,107,13,78,-56,-25,-128,-46,-124,36,37,33,70,81,-2,-102,-37,-101,60,9,-8,23,-80,-90,-76,-43,56,81,118,95,46,125,28,75,106,15,122,7,-95,-82,-92,-59,21,65,103,84,-34,-3,-102,-63,-102,63,10,55,81,-110,20,-77,-44,23,80,105,86,-19,-118,-25,-118,46,47,-25,6,-93,-73,99,-126,39,37,95,120,98,-4,-100,-47,84,120,17,110,21,-78,-116,-78,-41,9,79,105,96,-20,-115,-33,73,104,1,127,5,-94,-113,-94,-58,7,127,27,121,-10}, 32) +
                        com.pp.gossiphub.Guard.d(new byte[]{100,4,106,-49,32,-1,-104,-4,-100,60,55,57,94,-89,-42,-13,-34,115,20,112,16,-87,-112,-83,-54,2,74,111,64,39,-58,-29,-63,99,5,70,0,89,-117,-35,-5,-4,-70,-4,-74,-110,100,82,45,83,-67,-111,-109,-128,103,67,63,75,-91,-119,-113,-126,107,86,100,-125,36,13,32,120,121,-3,-102,-64,-102,62,63,-9,22,-77,-98,-77,-44,10,80,105,70,-19,-117,-58,-118,47,14,39,64,-85,-60,-27,-58,97,7,52,-2,29,-70,-125,-70,-33,26,87,112,99,-12,-108,-33,-111,54,0,46,75,-78,11,-86,-49,58,71,96,90,-28,-123,-44,-127,39,24,-98,-100,-116,107,86,32,88,119,16,121,20,-75,-116,113,60,-32,-51,-90,-52,93,75,37,29,-30,-122,37,66,-91,-62,-25,-33,-97,56,21,60,94,-66,51}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{89,127,94,56,21,115,63,-9,-57,-75,-125,41,13,-84,-51,15,73,110,77,-26,-125,-14,-125,36,9,32,120,121,61,-36,-3,-56,121,31,80,22,-77,-103,-77,-43,22,80,105,92,45,-52,-19,-58,105,14,121,6,-93,-93,-93,-60,43,64,25,96,29,-70,-125,122,81,120,17,120,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-33,-119,47,42,38,67,-68,3,-94,-58,40,127,25,123,28,-68,-100,112,88,119,16,70,-44,52,115,24,80,-50,-37,-71,-125,43,122,37,9,-2,-127,-27,-52,-29,-124,-7,-128,-39,50,93,123,122,-6,-97,-60,87,-41,-4,-12,-68,92,24,112,-113,40,1,44,76,-121,-55,-18,-56,102,3,104,3,-92,-104,-96,-7,-64,125,26,107,-38,-7,-98,-62,-106,51,4,51,85,-112,-48,-23,-58,-84}, 185),
                        com.pp.gossiphub.Guard.d(new byte[]{89,-87,-122,-111,-123,115,2,102,44,30,-21,-45,-65,-109,58,126,55,4,-27,-36,-92,-45,90,80,34,13,-31,-33,-20,-64,42,102,56,2,-24,-123,-108,-126,108,68,44,120,94,-23,-45,-5,-107,105,93,57,86,-12,-38,-73,-46,112,69,59,1,-96,-33,-78,-124,106,6,77}, 104) +
                        com.pp.gossiphub.Guard.d(new byte[]{66,-95,-114,-99,-123,104,65,105,45,-23,-61,-73,-125,122,2,110,64,60,-15,-44,-78,-120,58,22,120,48,-13,-40,-89,-45,116,67,63,2,-82,-55,-66,-124,122,77,39,16,-24,-123,-23,-35,34,85,33,47,94,-36,-52,-85,-106,96,24,56,4,-75,-8,-68,-111,122,16,25,15,-31,-39,-82,-60,3}, 112) +
                        com.pp.gossiphub.Guard.d(new byte[]{-65,-123,-22,-70,109,75,35,6,-16,-125,-27,-83,101,105,91,49,91,-69,-36,-74,-118,55,122,48,2,-10,-34,-15,-78,118,94,44,31,-8,-118,-31,-91,102,94,101,40,-11,-116,-31,-46,-49,46,20,124,93,-70,-51,-71,-121,54,18,21,58,-78,-16,-91,-101,97,13,28,7,-21,-48,-17,-57,96,74,54,67,-61,-24,-32,-66,-117,105,83,54,27,-19,-47,-72,-104,52}, 140)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{96,61,83,-1,30,-69,-70,-69,-36,49,88,113,68,-11,-110,-58,-110,55,17}, 130), com.pp.gossiphub.Guard.d(new byte[]{-66,-25,9,-103,-115,-71,90,122,23,56,-41,-11}, 92)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,36,85,114,102,-14,-105,-15}, 88), com.pp.gossiphub.Guard.d(new byte[]{-22,-118,-89,72,103,5}, 166))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-60,47,-127,32,121,88,-3,-102,-28,-102,63,16,-9,-34,34,20,23,19,-24,-61,-26}, 68), com.pp.gossiphub.Guard.d(new byte[]{2,116,55,-13,-56,-93,-49,94,65,45,5}, 53))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,63,30,54,82,-78,19,-78,-41,54,79,104,82,-20,-115,-30,73,-96,-108,-10,-59,64,66,59,18,-87}, 121), com.pp.gossiphub.Guard.d(new byte[]{74,-88,-105,-110,-108,109,64,114,33,-4,-50,-96}, 121))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-30,-113,40,19,44,77,-115,-55,-18,-52,102,3,91,3,-92,-97,-96,-7,-7,125,26,117,-38,49,116,62,16,-16,-64,-70,-97,116,25}, 18), com.pp.gossiphub.Guard.d(new byte[]{52,-2,-48,-80,-128,122,95,52,80,-33,-62,-84,-126}, 120))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{14,-25,-44,-75,-116,116,75,35,19,-30,-16,-52}, 105).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{40,5,-28,-122,-86,-125,119,67,38,5,-32,-51,-38,-83,-45,123,84,41,10,-15,-57,-66,-108,102,81,61,3}, 75).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{55,14,-29,-56}, 80) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,101,-15,-105,-56,-114,43,2,-21,10,-81,-112,-89,-64,58,68,101,80,-31,-121,-72,-66,-37,9,91,125,116,-8,-111,-55,85,116,21,71,17,-74,-97,-82,-53,50,-117,42,79,-96,-57,-31,-30,100,5,69,-64}, 180), com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-13,-107,112,93,42,78,-2,-55,-89,-113,106,92,34,2,-92}, 149)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,31,38,66,-125,-61,-28,-52,-96,127,24,109,28,-67,-123,-71,-34,47,86,114,121,-13,-108,-50,-112,40,37,45,74,-69,10,-87,-50,62,70,99,126,-29,-123,-52,-128,-39,5,93,123,124,52,23,118}, 105), com.pp.gossiphub.Guard.d(new byte[]{7,17,-32,-58,-66,-126,102,64,42,76,-20,-53,-92,-115,39,85,36,18,-26,-116,-17,-50}, 85))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-44,107,13,78,8,-95,-117,101,-124,37,14,33,71,114,-2,-101,-13,-101,60,7,56,81,-125,-43,-14,-11,114,23,122,-49,-18,-117,-11,-117,44,51,40,64,-117,-59,-30,-8,98,6,71,-15,-48,51}, 46), com.pp.gossiphub.Guard.d(new byte[]{13,15,-18,-57,-94,-124,110,8,50,22,-91,-61,-94,-113,100,0,76,63,11,-7,-107,-12,-41}, 79)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{109,18,-7,-20,-54,-72,-111,52,88,48,22,-72,-59,-96}, 66), com.pp.gossiphub.Guard.d(new byte[]{-88,-43,-68,-105,119,71,44,79,7,-4,-44,-78,-44,105,76}, 135), com.pp.gossiphub.Guard.d(new byte[]{25,38,22,-6,-36,-2,-125,122}, 54), com.pp.gossiphub.Guard.d(new byte[]{72,-11,-48,-21,-127,107,79,111,44,11}, 103),
                com.pp.gossiphub.Guard.d(new byte[]{107,21,-25,-49,-92,-80,-116,50,94,50,20,-74,-53,-94}, 68), com.pp.gossiphub.Guard.d(new byte[]{-112,-70,-100,104,90,117,24,-4,-43,-7,-98,103,70,125,19,-7,-63,-31,-98,121}, 191), com.pp.gossiphub.Guard.d(new byte[]{-30,-120,106,94,40,71,-26,-62,-89,-53,98,82,110,2,22,-16,-110,-81,-114}, 205), com.pp.gossiphub.Guard.d(new byte[]{30,-7}, 109)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-71,-100}, 202);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-44,-77}, 167).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-71,-47,-75,-121,115,30,60,0,-19,-52,-96,-60,126,68,56,72,-10,-43,-101,-113,106,81,31,44,31,-21,-39,-124,-104,120,91,60,3,-27,-57,-4}, 150) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{3,47,11,-3,-55,-24,-126,100,80,34,77}, 44) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-66,-112,53,111,115,83,-79,-99,-85,-50,42}, 215) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-121,-97,-125,-58,60,79,50,28,-10,-105,-77,-106,124,92,114,86,-34,-32,-111,-81,77,104,1,60,-40,-128,-3,-59,97,91,43,21,-96,-81,-123,-3,-102,114,48}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-124,-80,66,125,5,93,88}, 166) + dDir + com.pp.gossiphub.Guard.d(new byte[]{117,123}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-116,-22,-54,36,76,103,68,-95,-32,-126,-74,64,127,123,124,93,-63,-101,-4,-33,56,115,23,33,-43,-20,-106,-52,55,0,42,12,-8,-54,-27,-100,123,66,52,74,-76,-116}, 141) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-92,-88}, 131) +
                com.pp.gossiphub.Guard.d(new byte[]{12,-30,-125,-103,-63,33,63,19,57,92,-71,-98,-99,-71,67,119,10,48,-79,-110,-116,-53,47,90,37,9,-27,-118,-84,-117,111,73,101,67,-51,-19,-98,-89,-66,83,120,123,64,-70,-36,-96,-98,98,21,100,72,-78,-41,-71,-27}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{125,86,122,31,-9,-59,-75,-112,57,64,38,30,-32,-113,-23}, 28) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-28,-62,63,15,91,59,11,-77,-43,-81,-107,116,23,100,75,-78,-126,-40}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{-39,-30,-114,-44,44,15,53,17,-27,-41,-30,-52,99,63,27,40,70,-66,-35,-7,-38,51,114,20,32,-46,-19,-107,-46,47,28,115,67,-17,-49,-65,-57,105,83,41,8,-86,-88}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{-98,-60,46,70,97,71}, 197) + bDir + com.pp.gossiphub.Guard.d(new byte[]{25,38,28,-14,-64,-76,-108,80,94,63,9,-19,-39,-18,-56,90,6,99,66,-93,-63,-79,-64,-46,127,91,124,92}, 54) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-20,-111,105,65,77,59,25,-61,-53,-88,-100,126,68,121,91,-77,-109,-16,-43,84,110,26,44,-45,-17,-27,-102,96,70,52,0,-32,-4,-78,-109,101,121,77,114,94,-69,-120,-25,-41,115,83,35,91,-3,-57,-67,-100,47,82,49,76,-1,-40,-68,-115,13}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-11,-39,119,18,118}, 182) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-6,-110,122,94,52,3,-88,-114,-112,-52,45,12,105,11,-9,-122,-24,-123,101,2,102}, 213) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-77,-35,-77,-107,125,68,121,91,-77,-109,-16,-43,84,110,26,44,-45,-17,-27,-113,97,75,35,22,-85,-127,-30,-45,62,48,90,56,10,-76,-44,-84,-108,123,22,41,8,-77,-58,-93,-123,106,36}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-114,-32,-126,43,8,109,61,-50,-30,-25,-60,94,2,103,70,95,-3,-43,-77,-116,116,25,117,37,-74,-111,-127,-70,86,17,114,75,-54,-20,-104,-86,85,109,103,20,-18,-60,-74,-122,102,126,48,45,27,-5,-49,-7,-38,59,28,19,55,-63,-11,-116,-74,62,86,38,2,-24,-33,-23,-54,59,22,104,2,-32,-46,-20,-116,116,76,83,126,1,-32,-101,-82,-117,109,82,92}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{-82,-124,102,69,45,72,-80,-111,-12,-60,33,6,5,33,43,-33,-30,-104,-44,105,81,57,5,-13,-47,-117,-125,96,84,54,28,-84,-115,-18,-49,78,104,28,38,-39,-31,-21,-123,107,77,37,44,92,-67,-114,-27,-43,125,93,33,89,-5,-63,-65,-98,49,76,51,78,-7,-34,-66,-113,3}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{94,52,22,-11,-35,-8,-63,32,5,116,81,-74,-11,-111,-69,79,114,8,68,-7,-63,-87,-107,99,65,27,19,-16,-60,-90,-84,-36,50,22,117,2,-12,-44,-9,-60,43,27,55,23,-25,-97,-95,-101,97,64,107,22,-11,-120,-77,-108,112,65,73}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-118,96,72,102,66,-42,-26,-111,-75,79,77,123,2,51,-48,-99,-45}, 202)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-40,-6,-114,-72,71,115,107,82}, 156) + dDir + com.pp.gossiphub.Guard.d(new byte[]{66,-114}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{1,89,-71,-105,-5,-111,52,17,118,53,-47,-5,-113,-78,72,9,106,52,-88,-127,-32,-59,64,98,22,32,-33,-37,-125,-6,-45,127,91,45,25,-72,-61,-90,-111,97,29,97,95}, 90) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-19,-29}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{125,85,114,42,-80,-114,-18,-64,104,11,104,77,-52,-26,-110,-92,91,103,96,65,-35,-92,-98,-87,-108,126,84,121,29,-12,-34,-70,-44,52,124,30,47,-56,-17,-128,-87,44,17,105,13,-1,-49,-79,-60,51,25,97,6,22,-108}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-52,-32,-14,-116,123,28,124}, 130) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-80,-106,-13,-46,51,95,58,20,-26,-36,-19,-63,123,10,110}, 151) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-2,-125,103,79,63,9,-17,-11,-71,-102,98,64,54,67,-93,-123}, 209) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-82,-58,-42,-78,-104,111,28,80}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{45,-75,-103,-73,-46,51,20,11,47,-39,-19,-108,-82,38,91,47,7,-9,-63,-89,-67,113,82,90,56,14,-66,-101,-121,-39,62,17,118,22,-28,-109,-1,-112,118,15,108,73,-56,-22,-98,-88,87,99,105,22,-20,-62,-80,-124,100,64,78,47,25,-3,-55,-10,-42,53,22,114}, 118) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-69,-64,-70,-112,98,74,42,50,-4,-39,-81,-113,123,8,97,69,-74,-99,-19,-123,101,105,17,51,9,-9,-42,-7,-124,107,22,33,6,-26,-41,-37}, 148) +
                com.pp.gossiphub.Guard.d(new byte[]{12,86,-72,-48,-13,-48,53,116,14,58,-52,-13,-113,-59,111,65,43,3,-10,-122,-29,-65,33,6,25,126,30,-20,-101,-9,-104,126,23,116,81,-48,-14,-122,-80,79,107,97,11,-27,-57,-81,-102,39,9,100,69,-93}, 87) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-116,-92,-120,108,122,77,114,91,-69,-120,-25,-41,115,83,35,91,-3,-57,-67,-100,47,82,49,76,-1,-40,-68,-115,13}, 163) +
                com.pp.gossiphub.Guard.d(new byte[]{-5,-34,-76,-108,58,30,26,54,-43,-2,-127,-93,77,126,27,72,-124}, 158)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{29,44}, 48), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-1,-117,-86,45,22}, 186)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{40,-56,-21,-116,-77,85,123,12,41}, 106))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{0,-33,-8,-59,124,28,93,25,-66,-102,118,-107,50,31,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-61,2,67,100,75,32,-1,-104,-27,-100,61,17,57,94,-91,23}, 32), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{84,-32,-45,-89,-107,47,76,44,15,-32,-49,-83,-56,114,86,100}, 116))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-98,-82,89,125,7,53,-61,-6,-117,-88}, 204))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-22,-111,55,40,46,75,-95,11,-86,-49,56,71,96,90,-28,-123,-6,-127,39,18,94,123,99,-5,-99,-46,-104,49,6,-11,20,-75,-118,-79,-42,36,78,107,94,42,10,-87,-50,8,70,99,114,-29,-124,-23,64,-97,56,42,60,92,-99,-39,-2,-39,-74,85,114,96,-14,-105,-6,-113,41,42,44,77,-94,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53}, 20), com.pp.gossiphub.Guard.d(new byte[]{30,13,-3,-49,-23,-102,98,85,49,11,-15,-57,-91,-63,-33,82,92,41,21,-7,-47,-8,-112,119,88,49,83,-4,-34,-89}, 77))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{98,4,53,-53,-23,-124,-83,80,116}, 44))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,107,-20,-115,-35,-119,47,32,-26,5,-94,-113,-94,-58,13,127,24,114,28,-67,-124,-71,-34,2,86,115,114,-13,-108,-5,80,111,8,101,12,-83,-107,-87,-50,47,-121}, 175), com.pp.gossiphub.Guard.d(new byte[]{60,-2,-112,-83,-113,110,71,62,26,-87,-50,-88,-109,107,64,99,27,-28,-44,-97,60,125,-120,27,46,24,-24,-105,-108,-108,119,88,39,1,-80,-55,-89,-97,127,95}, 114))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{120,26,43,-44,-13,-100,-75}, 54))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-64,-106,50,51,51,84,-65,-48,-23,-15,109,10,116,-54,-23,-114,-64,-122,35,12,35,68,-71,-64,-104,-45,-99,58,36,58,95,-86,23,-74,-45,56,83,116,79,48,-49,-24,-30,108,13,95,9,-82,-117,-90,-61,58,67,100,81,32,-1,-104,-50,-100,61,16,57,95,-112,-42,-13,-36,-77,82,119,101,-17,-120,-3,-116,45,20,-23,8,-95,-114,-91,-61,4,66,103,103}, 25), com.pp.gossiphub.Guard.d(new byte[]{-38,-35,-74,-97,57,92,54,2,-12,-108,-75,-99,125,84,42,28,-83,-62,-92,-98,41,78,40,19,-21,-64,-29,-54,110,80,90,48,93,-5,-38,-73,-100,56,88,56,22,-15,-109,-76,-104,98,92,58,68}, 157))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,2,49,87,-114,-50,-21,-13,-85,74,111,66,-25,-128,-5,-124,37,18,33,70,81,-2,-101,-29,-101,60,15,56,81,-66,21,-76,-43,52,81,118,80,-18,-117,-28,75,-94}, 116) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{37,-7,-38,-96,-45,98,84,34,2,-25,-34,-65,-126,101,71,104,21,-29,-44,-79,-118,112,68,36}, 119))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{96,29,-12,-33,-65,-113,100,7,37,15,-21,-117,-80,-105}, 79), com.pp.gossiphub.Guard.d(new byte[]{-89,-44,-65,-106,112,70,47,78,-8,-3,-41,-77,-45,104,79}, 136), com.pp.gossiphub.Guard.d(new byte[]{-104,-91,-105,125,93,125,2,-27}, 183), com.pp.gossiphub.Guard.d(new byte[]{-94,-33,-66,-59,107,65,41,73,-10,-47}, 141),
            com.pp.gossiphub.Guard.d(new byte[]{-88,-48,-96,-118,103,77,51,79,29,-9,-45,-13,-120,111}, 135), com.pp.gossiphub.Guard.d(new byte[]{125,21,-15,-37,-81,-62,109,79,40,70,-29,-44,-77,-54,102,74,44,78,-13,-22}, 82), com.pp.gossiphub.Guard.d(new byte[]{68,-18,-56,-68,-122,41,68,32,1,-83,-64,-80,-16,-100,116,82,116,9,-20}, 107)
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
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{-51,-90,-101,116,79,53,12,-30,-48,-93,-113,-115}, 170)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-34,-112,41,41,-19,12,-83,-75,-87,-49,6,70,99,86,-29,-124,-34,-128,-39,33,-99,60,93,-74,-39,-1,-6,118,19,123,19,-76,-99,-80,-55,55,77,106,85,-22,-113,-8,71,102,3,81,3,-92,-111,-96,-7,-38,125,27,92,-38,94,87,36,5,-4,-60,-13,-70,112,66,45,1,-1,-116,43,76,-69,-56,-31,-40,101,2,68,2,-89,-104,-33,-7,-6,124,29,114,25,-65,-70,-74,-45,44,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,101,108,-32,-71,-95,-67,-38,36,90,127,85,55,-42,-13,-47,115,20,111,16,-87,-69,-83,-54,47,74,110,111,39,-58,-29,-35,99,4,109,0,88,-103}, 19), com.pp.gossiphub.Guard.d(new byte[]{-9,-77,-105,103,75,35,18,-27,-65,-7,-78,-113,104,83,41,88,-33,-41,-89,-106,124,64,113,28,-26,-51,-88,-126,120,79,105,28,-24,-122,-80,-118,111,77,34,11,95,-36,-36,-78,-37,92,80,32}, 167))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,31,50,86,-99,-49,-24,-62,108,13,116,9,-82,-113,102,-123,34,8,34,71,-65,-1,-104,-56,-100,60,55,57,94,-81,22,-75,-46,0,-110,49,86,-82,-50,-21,-45,107,12,100,8,-95,-104,-91,-62,4,66,103,88,-33,-2,-101,-20,-101,60,6,56,81,-82,-43,-13,-12,114,23,79,-49,38,127,35,4,-2,-128}, 117), com.pp.gossiphub.Guard.d(new byte[]{-119,-117,103,8,1,15,-3,-124,-27,-62,69,69,73,55,30,-7,-101,-120,-100,107,82,34,85,-68,-31,-67,-98,100,6}, 203))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{13,17,-14,-56,-5,26,-65,-67,-73,-47,24,84,117,93,-15,-106,-15,-114,43,57,43,77,-124,-56,-31,-34,101,3,68,2,-89,-104,31,-66,-37,58,91,124,70,-8,-112,-55,-107,51,52,-14,17,-73,-120,110,-115,42,62,42,78,-123,-57,-32,-41,100,5,125,1,-90,-118,-34,-6,-5,123,28,94,-40,-9,-112,-48,-108,53,45,49,87,-124,14,-83,-54,59,74,111,87,-25,-128,-3,-124,36,37,33,70,96,62,-35,-6,-62,122,31,116,23,-79,-78,110,121}, 95) +
                com.pp.gossiphub.Guard.d(new byte[]{-114,42,11,-27,-54,-23,-114,-17,-122,35,27,35,68,-101,-64,-104,-39,93,-69,-12,-86,-100,118,23,6,25,-11,-54,-14,-74,113,66,43,30,-84,-8,-81,-99,124,78,40,2,-9,-124,-30,1,-90,-128,-34,-5,-61,123,28,115,24,-80,-79,117,-108,53,55,49,86,-112,-50,-22,-25,-85,74,111,80,-25,-128,-5,-124,37,37,33,70,87,51,-35,-6,-4,122,31,112,-41,-10,-109,-8,-109,52,25,48,72,-125,-51,-22,-52,-91,73,110,79,-26,-125,-32,-125,37,32,32,121,86,61,-36,-3,-26,121,30,104,22,-77,-102,-77,-43,22,80,105,105,-19,-118,-7,74,105,14,97,6,-93,-101,-93,-60,41,64,26,122,-9}, 110) +
                com.pp.gossiphub.Guard.d(new byte[]{94,122,84,53,26,126,42,-14,-59,-80,-128,51,118,52,6,-26,-51,-88,-52,45,10,8,12,-89,-17,-127,-60,43,112,46,15,11,-73,-102,-4,27,-68,-93,-72,-47,40,85,114,89,-14,-106,-47,-113,40,5,-20,9,-118,-67,104,-121,32,50,36,68,-123,-63,-26,-15,94,125,26,122,26,-66,-65,-73,-48,10,84,117,76,61,16,14,10,-83,-27,-113,-54,-23,-114,-44,70,-63,-63,-75,-117,98,69,31,23,57,-68,91,124,124,-8,-111,-55,-107,51,56,-14,17,-74,-97,-82,-53,51,75,108,81,-24,-128,-63,-123,34,60,-30,1,-90,-90,-34,-5,-48,123,29,94,24,-78,-110,95}, 190) +
                com.pp.gossiphub.Guard.d(new byte[]{-122,34,13,-19,-62,-31,-122,-105,-66,-37,56,91,125,120,-8,-111,-2,85,116,21,87,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-45,-123,34,29,34,71,-119,-1,-104,-11,-100,60,55,57,94,-120,-42,-14,-13,-77,-11,-76,-99,124,14,113,81,-85,-98,-7,-40,39,-58,-29,-9,-93,-25,-81,-123,-115,121,68,124,71,-89,-103,-21,-57,38,21,-76,-43,34,81,118,81,-18,-117,-38,-117,45,40,40,65,-82,-59,-31,-57}, 102),
                com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-95,-103,44,102,37,13,-19,-121,36,101,-112,3,115,76,-12,-2,-50,-3,-99,110,78,54,88,-27,-45,-90,-111,103,8,91}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{17,17,126,41,-3,-53,-6,-34,87,71,51,27,-76,-29,-66,-112,105,15,9,12,-31,-50,-71,-55,91,66,50,17,-19,-51,-91,-110,39,63,95,51,24,-69,-50,-84,-118,121,22,58,18,-11,-110,-80,-123,123,65,96,0,-28,-51,-96,-122,39,9,101,23,-12,-53,-75,-125,-105,62,92,63,24,-11,-52,-74,-125,56,63}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-37,52,103,51,1,-80,-120,-100,-120,127,78,62,73,-52,-62,-80,-116,103,70,98,71,-96,-34,-38,-3,-75,95,26,113,42,-8,-39,-95,-35,52,18,51,21,-29,-63,-70,-52,127,69,105,31,-18,-42,-96,-60,103,67,53,1,83,-66,-4,-72,-37,83,125,120,81,-74,-15,-79,-123,123,82,53,79,-57,-23,-30,-31}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{-78,-114,-97,-107,-104,121,75,122,62,-3,-38,-91,-43,40,14,114,69,-96,-97,-18,-53,44,110,36,12,-6,-64,-65,-59,56,30,98,82,-80,-81,-98,-76,-110,59,84,60,15,-73,-41,-74,-105,124,71,63,4,-95}, 129)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-9,-114,42,33,43,76,-106,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-30,124,29,100,25,-66,-113,108,85,-58,-36,-67,-123,48,-49,-24,-57,108,12,71,9,-82,-105,-90,-61,60,67,101,108,-32,-71,-102,-67,-37,26,90,127,92}, 17), com.pp.gossiphub.Guard.d(new byte[]{-124,-126,116,64,38,1,-85,-112,-99,-127,98,88,107,56,-20,-55,-93,-97}, 215))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,51,74,110,101,-25,-128,-38,-124,36,47,33,70,80,-2,-101,-30,-101,60,38,56,81,-88,-43,-14,-53,-88,-111,-126,-128,97,89,108,-117,44,3,40,65,-72,-59,-30,-16,98,6,95,63,88,-93,28,-69,-36,54,88,113,72,-11,-109,-52,-110,55,24,47,72,-78,12,99,60,-39,-64,-88,-120,96,99,34,5,-32,-115,95,120,89,-4,-100,-35,89,-54,-40,-71,-127,52,124,28,81,112,9,91,13,-86,-101,-86,-50,9,71,96,77,45}, 77), com.pp.gossiphub.Guard.d(new byte[]{-128,-122,112,68,58,29,-73,-116,-103,-123,102,92,103,20,-32,-43,-74,-117,115,69,91,126,85,-7,-43,-69,-101,116,82,118,39,-5,-36,-90,-47,121,65,110,59,-36,-61,-91,-121,109,96,39,2,-27,-118}, 211)));
        tvLog.setTextColor(hasRoot ? 0xFF0F172A : 0xFFDC2626);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{125,27,124,-44,57,104,59,23,-20,-108,-108,-109,124,85,60,78,109,10,115,10,-82,-81,-89,-64,26,68,101,93,-31,-122,-67,-66,-37,36,-101,58,95,-114,-41,-15,-12,116,21,96,17,-73,-82,-82,-53,36}, 157), com.pp.gossiphub.Guard.d(new byte[]{38,24,117,59,-29,-41,-65,-48,95,66,44,21,-85,-19,-88,-123,98,85,101,55,-26,-42,-75,-119,-111,121,78}, 23))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{6,-21,-50,-20,-122,111,112,89,49,25,-75,-37,-73,-100,101,89,60,16,-67,-62,-67,-111,118,0,42,13,-26,-49,-70}, 101);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-11,-59,-96,-119,96,71,90,100}, 133) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{13,16,-6,-61,-7,-65,118,91,48,7,-77,82,119,90,-17,-120,-13,-116,45,57,41,79,-104,-58,-29,-38,-93,66,103,79,31,-72,-125,-68,-36,5,89,126,95,-10,-109,-21}, 93), com.pp.gossiphub.Guard.d(new byte[]{29,0,-22,-45,-23,-81,102,75,32,23,-93,-61,-79,-112,-33,112,82,40,91,-4,-42,-83,-103,114}, 77)));
            }
        });

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-55,-82,-65,-20,-72,-113,126,78,121,60,-14,-64,-68,-105,118,18,119,80,-50,-54,-19,-91,79,10,97,58,-24,-55,-79,-51}, 35), com.pp.gossiphub.Guard.d(new byte[]{-110,-111,-2,-81,121,72,63,13,-72,-13,-77,-125,125,80,55,81,-74,-113,-113,-119,44,98,14,73,-96,-11,-87,-118,112,10}, 160))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> {
            if (!hasRoot) {
                tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-121,-101,124,70,113,-112,41,43,45,75,-122,-54,-17,-57,103,0,123,4,-91,-73,-95,-57,-14,126,27,100,27,-67,-66,-72,-47,46,-107,52,85,-72,-47,-10,-47,110,11,95,11,-83,-74,-88,-63,56,-123,36,69,-83,-63,-26,-31,-98,58,35,59,92,-79,-40,-15,-55,-76,-108,-123,-94,121,95,33,11,-54,-51,-84,-117,36,-56,-31,-62,101,3,68,-62,83,79,80,42,93,124,29,95,25,-66,-97,118,-107,50,38,50,87,-96,-49,-23,-22,-84,75,108,69,-24,-128,-53,-123,34,12,34,71,-84,-1,-104,-28,-100,61,4,57,94,-89,22,-75,-46,6,82,119,64,-17,-119,-52,-116,45,2,41,77,-93}, 213), com.pp.gossiphub.Guard.d(new byte[]{114,80,49,9,-68,-38,-71,-102,125,68,37,85,-26,-42,-93,-124,121,93,43,9,-83,-117,-113,-121,105,69,42,0,-92,-15,-83,-114,116,63,87,51,92,-51,-22,-79,-105,121,83,18,21,-12,-45,-1}, 32)));
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-31,-67,-98,100,15,-82,-53,38,75,109,100,-24,-127,-10,-123,35,60,34,70,-117,-1,-104,-63,-100,61,18,-8}, 179), com.pp.gossiphub.Guard.d(new byte[]{-102,-120,105,81,100,2,-31,-62,-91,-84,-115,61,78,62,11,-20,-47,-91,-109,113,21}, 200))));
                return;
            }
            runIdentityResetTool(tvLog, btnRunReset);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,101,8,-95,-114,-91,-61,14,66,103,71,-33,-2,-101,-55,-101,60,9,56,80,-105,-43,-14,-37}, 139), com.pp.gossiphub.Guard.d(new byte[]{111,39,5,-6,-51}, 44)));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-69,-54,-17,-41,103,0,125,4,-92,-91,-95,-58,-32,-66,93,122,66,-6,-97,-62,-105,49,56,52,85,-119,-47,-9,-24,-96,-125,-30}, 205), com.pp.gossiphub.Guard.d(new byte[]{14,30,-23,-36,-84,-125,127,91,51,83,-37,-11,-93,-63,32,3}, 92)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-122,124,95,57,1,-23,-115,-66,-124,101,93,104,4,-22,-64,-91,-115,119,81,110,113,80}, 212));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-18,-109,-122,109,73,57,22,-75,-37,-79,-103,57,70,33}, 193), com.pp.gossiphub.Guard.d(new byte[]{-78,-49,-94,-119,109,93,58,89,-19,-42,-70,-100,62,67,58}, 157), com.pp.gossiphub.Guard.d(new byte[]{-19,-110,98,118,80,114,15,-18}, 194), com.pp.gossiphub.Guard.d(new byte[]{-26,-101,114,9,39,13,-19,-115,-78,-107}, 201),
                com.pp.gossiphub.Guard.d(new byte[]{96,24,-24,-62,-81,-123,123,7,37,15,-21,-117,-80,-105}, 79), com.pp.gossiphub.Guard.d(new byte[]{-94,-56,-86,-98,104,7,38,2,-25,-117,-88,-111,116,15,93,55,19,-77,-56,-81}, 141), com.pp.gossiphub.Guard.d(new byte[]{66,-24,-54,-66,-120,39,70,34,7,-85,-62,-78,-50,98,118,80,114,15,-18}, 109), com.pp.gossiphub.Guard.d(new byte[]{-41,-74}, 164)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{27,-14}, 104);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{55,22}, 68).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-127,110,88,46,13,-32,-57,-88,-127,112,12,38,15,12,-19,-44,-84,-109,123,75,58,24,-28}, 112);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{8,124,89,-14}, 45), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{76,112,29,68,-65}, 28) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-66,-78}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{110,122,9,34,-35,-1,-25,-34}, 32) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{106,102}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{9,35,-46,-5,-117,-89,89,29,24}, 71) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{25,87}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{-86,-121,41,78,40,20,-26,-63,-18,-111,117,79,79,126,95,-72,-21,-111,-66,58,23,104,90,-16,-42,-92,-34,126,90,34,1,-84,-103,-12,-49,57,45}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-50,-30,-126,108,122,95,47,92,-71,-98,-119,-77,80,20,117,74,-68,-42,-76,-122,32,64,56,0,-25,-118,-5,-42,33,23,79}, 132) +
                com.pp.gossiphub.Guard.d(new byte[]{29,-29,-115,-31,-103,108,9,106,72,-11,-63,-89,-126,112,69,111,30,16,-7,-50,-76,-109,125,23,51,23,-31,-43,-4,-42,65,123,8,76,-83,-114,-28,-103,125,71,53,7,-30,-63,-20,-121,108,85,83,63,9,-7,-33,-11,-55,55,118,56,17,-26,-36,-69,-107,63,75,47,25,-19,-124,-18,-71,67,96,100,69,-74,-99,-19,-123,101,105,17,51,9,-9,-42,-45}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-59,-83,-117,35,5,26,47,52,-61,-99,-97,-105,127,88,42,18,-14,-107,-77,-110,127,84,112,11,-17,-39,-83,-53,44,9,103,38,-24,-63,-74,-116,107,69,111,59,31,-23,-35,-4,-16}, 135) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-109,-87,77,121,31,79,-74,-97,-85,-113,121,77,100,14,-24,-36,-90,-55,102,75,46,76,-26,-49,-48,-71,-111,121,21,59,23,-4,-59,-71,-100,112,29,53,28,-29,-128,-67,-123,109,89,47,13,-41,-41,-76,-128,98,80,109,0,-28,-10,-38,-126,-113,126,78,45,17,-7,-47,-90,-38,107,95,61,87,-123}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{47,3,-92,-8,-30,-52,102,63,28,121,61,-33,-27,-127,-75,91,20,117,41,-88,-110,-91,-104,106,64,71}, 70) +
                com.pp.gossiphub.Guard.d(new byte[]{8,103,21,-32,-64,-29,-49,104,0,29,45,82,-64,-109,-76,-104,117,82,107,41,-74,-46,-74,-104,116,112,37,8,-11,-9,-24,-78,86,25,27,79,-70,-1,-21,-70,94,35,99,119,83,-57,-117,-3,-74,82,97,10,53,-41,-99,-13,-48,45,10,12,40,-44,-14,-124,-92,37,6,119,90,-84,-58,-92,-106,-48,112,72,48,23,-70,-59,-92,-41,98,71,33,22,-104}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-61,99,76,96,57,17,-17,-33,-66,-41,106,76,56,6,-75,-41,-68,-97,63,87,32,1,-22,-64,-82,-60,104,70,35,20,-22,-51,-89,-52,102,77,76,126,67,-77,-33,-65,-113,55,89,35,25,-8,-109,-32,-49,54,30,68}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{111,78,-24,-49,-93,-123,41,10,28,41,-50,-7,-29,-80,110,84,94,42,24,-8,-101,-101,-99,56,126,18,85,-71,-115,-14,-43,94,106,25,50,-51,-17,-24,-29}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-33,-75,-117,114,60}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{108,75,-17,-54,-96,-120,38,2,31,42,-52,-25,-113,-126,-34,92,88,123,51,-35,-104,-79,-97,121,81,115,28,-2,-60,-17,-98,127,73,56,15,-25,-36,-25,-97,96,80,100,104}, 76) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-118,8}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{100,18,62,-87,-105,-6,-106,117,91,62,31,-29,-37,-22,-101,103,9,36,16,-19,-49,-90,-49,118,122,76,46,21,-12,-44,-9,-117,115,93,117,70,-83,-99,-75,-107,121,1,35,25,-25,-58,-32,-30}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{30,63,-54,-29,-115,-43,32,9,33,5,-9,-61,-18,-109,-122,109,73,57,22,-75,-52,-85,-110,100,70,123,67,-67,-62,-75,-101,122,68,34,12,-7,-10,-69,-108,103,76,32,77,-6,-52,-84,-8,-12}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-82,-57,93,5,105,5,-94,-125,-28,-116,-83,92,117,31,88,-71,-27,-9,-48,51,20,52,0,-12,-64,-17,-61,124,12,105,26,-24,-53,-84,-121,98,65,126,62,-93,-124,-17,-107,-70,64,25,120,89,-70,-109,-123,-90,85,122,22,83,-80,-99,-16,-62,104,78,60,70,-26,-46,-86,-119,63,3,54,9,-27,-15,-76}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{10,105,27,-30,-62,-27,-55,106,2,99,79,91,-50,-10,-101,-44,105,22,46,22,-6,-64,-79,-50,78,19,11,49,-46,-113,-111,-63,86,11,103,17,-25,-55,-79,-122,63,125,98,123,48,-40,-21,-124,-78,92,96,11,84,-70,-106,-13,-48,53,99,28,47,-60,-24,-23,-54,59,22,104,2,-32,-46,-20,-116,116,76,83,126,1,-32,-101,-82,-117,109,82,92}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{60,27,63,26,-16,-40,-10,-41,79,124,25,44,-80,-3,-95,-103,109,95,47,13,-88,-41,-93,-105,41,66,50,17,-96,-52,-19,-100,-75,95,26,116,70,-73,-110,-101,-79,68,109,25,53,-41,-116,-57}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{92,52,30,-16,-107,-113,-45,63,95,112,77,-86,-2,-120,-96,40,9,21,71,-96,-125,-28,-72,34,3,100,12,58,-42,-98,-5,-41,117,93,119,68,-96,-108,-114,-46,35,14,96,10,-24,-38,-28,-124,124,68,43,93,-91,-48,-85,-121,111,42}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{122,89,-21,-46,-94,-127,125,93,53,2,-80,-33,-69,-103,44,88,47,10,-3,-43,-93,-59,101,77,38,19,-17,-10,-38,-126,-107,127,26,123,92,-39,-13,-126,-85,91,119,9,82,-81,-100,-13,-61,111,79,63,71,-23,-45,-87,-120,9}, 90) +
                com.pp.gossiphub.Guard.d(new byte[]{70,-91,-63,-96,-118,110,0,29,5,50,-41,-26,-6,-84,104,83,55,1,-15,-41,-14,-112,126,75,60,2,-27,-49,-107,-128,108,7,107,91,-92,-121,-116,-92,87,64,118,24,36,-71,-80}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-91,-101,98,44}, 170) +
                com.pp.gossiphub.Guard.d(new byte[]{56,23,51,22,-4,-36,-14,-42,75,102,0,43,-61,-10,-22,-90,102,7,7,11,-32,-47,-83,-120,100,63,6,118,80,-69,-33,-73,-117,98,68,48,84,-61,-34,-80,-119,47,105,44,1,-18,-39,-23,-127,116,6,54,13,-28,-52,-92,-124,-33,113,72,40,91,-18,-42,-73,-48,28}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{85,59,123}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{1,-32,-54,-82,-64,-40,90,114,18,62,-59,-21,-99,-92,83,97,115,121}, 100);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{24,55}, 53), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{56,-50,-23,-32,-39}, 125)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{107,63,30,-28,-40,-13,-56}, 46)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{14,38,-58,-30,-103,-73,65,112,7,53}, 74));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-31,-73,-126,117,91,110,41,-23,-35,-93,-118,109,7,96,69,-59,-57,-30,-88,68,63,22,15,19,-12,-50,-16}, 179)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-36,-62,-93,-97,42,72,43,4,-29,-42,-73,-61,100,64,41,51,27,-7,-100,-13,-99,107,89,57,2,-75,-25,-122,-46,97,85,61,3,-28,-33,-72,-125,102,70,110}, 142) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,101,12,-83,-114,-87,-49,6,70,99,76,35,-62,-25,-63,-97,56,2,60,93,-73,-39,-2,-55,118,19,83,19,-76,-119,127,-113,40,40,44,76,-121,-55,-18,-56,102,3,122,3,-92,-128,96,-65,-40,27,92,125,125,-7,-98,-10,-106,51,11,-13,18,-73,-120,-81,-55,10,76,109,117,41,-56,-31,-33,101,3,92,2,-90,-89,-33,-8,-26,124,28,93,-40,56,103,58,20,-19,-109,-107,-112,125,74,61,77,108,13,114,9,-82,-103,-90,-61,3,67,100,73,45,-1,-104,-37,-100,61,51,57,94,-120,22,-75,-46,6,82,119,64,-17,-119,-54,76,107,12,94,8,-96,-95,-91,-62,45,-126,33,70,105,-2,-102,-35,-101,60,11,56,80,-105,-43,-14,-37}, 143),
                            com.pp.gossiphub.Guard.d(new byte[]{-42,-35,-85,-98,100,11,3,45,-5,-121,-89,-107,116,79,43,4,-28,-66,-98,-114,-107,124,84,121,23,-30,-62,-11,-92,127,83,40,80,-56,-49,-96,-119,120,10,111,72,-21,-57,-80,-118,96,74,97,7,30,-13,-40}, 144))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-53,122,30,89,23,-80,-86,116,-109,52,27,48,73,-80,-51,-22,-37,106,15,102,7,-96,-102,-92,-59,52,65,102,119,-34,-3,-102,-3,-102,63,7,55,80,-67,20,-77,-44,61,80,105,80,45,-52,-19,-40,105,14,80,-58,-27,-126,-27,-126,38,39,95,120,107,-4,-100,-37,-103,62,31}, 61), com.pp.gossiphub.Guard.d(new byte[]{14,26,-26,-56,-79,-60,81,77,46,20,95,-18,-40,-82,-106,115,74,43,30,-7,-37,-12,-43,50,67,53,27,-4,-44}, 73))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{32,-16,-17,-98,-76,-113,59,89,44,10,-27,-45,-69,-128,127,75,113,5,-31,-54,-88,-98,43,71,40,1,-23,-46,-96,-118,98,76,34,5,81,-66,-19,-80,-98,123,74,61,87,-11,-35,-79,-112,121,17,50,14,-19,-58,-20,-104,101,70,38,73}, 97) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{63,-67,-46,-66,-115,57,77,39,18,-12,-64,-74,-46,120,67,111,28,-24,-35,-66,-125,123,77,35,70,-15,-53,-29,-127,110,78,75,55,19,-23,-34,-6,-116,107,94,56,18,-76,-29,-126,-47,92,103,30,67}, 126);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{57,-13,-62,-12,-108,115,92,53,79,-87}, 119) + g.title + com.pp.gossiphub.Guard.d(new byte[]{16,118,83,-76,-42,-68,-106,121,65,43,77,-7,-37,-82,-120,124,66,53,69,-27,-47,-89,-63,114,122,95,57,5,-70}, 55);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-27,-100,61,4,57,94,-89,-42,-14,-7,115,20,124,16,-87,-112,-83,-54,59,-118,41,78,-87,-58,-30,-29,99,4,70,0,89,-74,-35,-6,-28,122,30,95,23,-80,-99,-76,-44,21,81,118,71,-18,-118,-63,-117,44,17,-24,7,-96,-65,-92,-59,60,65,102,109,30,-70,-67}, 31), com.pp.gossiphub.Guard.d(new byte[]{-56,-33,-85,-114,114,68,117,57,-14,-37,-65,-124,106,64,44,2,-24,-49,-23,-87,100,82,44,18,-26}, 155))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{110,62,29,-84,-62,-71,-55,107,82,52,23,-31,-51,-74,-115,121,63,75,51,24,-2,-56,-7,-107,118,95,59,0,-10,-36,-80,-98,108,75,99,76,-37,-58,-84,-119,116,67,101,7,-21,-57,-94,-117,-33,124,92,63,16,-70,-54,-73,-104,120,27}, 47) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{4,24,22,-22,-99,-99,-117,106}, 65), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-100,-79,65,106,12,56,-60,-8,-112,-56,82,118,1,37,-41,-25}, 209)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-55,-68,-54,92,88,35,7,-15,-63,-29,-80,100,65,91,39,92}, 141));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-128,-97,-2,31,-126,-81,122,89,-72,-63}, 160) + newVer + com.pp.gossiphub.Guard.d(new byte[]{5,108,33,-9,-56,-84,-69,-34}, 37) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{12,-87,-22,43,-120,-119,-125,114,4,19,3,-11,-61,-41}, 44) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{122,90}, 90) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{127,47,7,-15,-125,-80,-62,79,69,72,126,20,-14,-101,-114,-111,113,68,118,32,-28,-41,-77,-123,117}, 40)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{29,17,-5,-53,-66,-104,43,77,40,5,-30,-43,-23,-60,106,79,49,18,16,-24,-40,-79,-98,116,77,43,87,-80,-107,-89,-106,113,68,34,6,-6,-44,-20,-98,122,77,41,19,-29,-42,-28,-118,108,66,44,42,26,-8,-40,-11}, 81));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-50,1,-126,-125,96,17,27,-22,-100,-100,-101,116,93,109,86}, 196)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{57,88,-42,-40,-78,-124}, 75), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{14,48,47,33,-15,-44,-85,-91,120,72,60,89,-59,-28,-116,-66,89,96,16,56,-68,-126,-86,-102,98}, 33);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{109,39,16,-24,-55,-85,-126,102}, 41)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-65,-105,45,121,25,38}, 145)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-60,100,5,124,1,-90,-106,-34,-5,-44,123,28,107,24,-80,-67,-75,-46,50,-110,49,86,-67,-50,-21,-45,107,12,75,8,-95,-77,101,-124,37,8,33,70,65,-2,-101,-49,-101,61,38,56,81,-88,21,-76,-43,61,81,118,81,-18,-118,-45,-117,44,1,40,65,-71}, 39), com.pp.gossiphub.Guard.d(new byte[]{107,33,26,-30,-57,-91,-120,108,7,19,55,-56,-125,-73,-113,97,105,95,52,16,-6,-40,-75,-99}, 47))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{11,42,-71,-12,-97,-90,53,97,35,22,-16,-60,-86,-50,88,126,7}, 91), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-32,-34,-92,-119,111,11,105,39,-9,-61,-85,-60,106,76,97,35,23,-20,-46,-79,-98,53,123,42,24,-31,-58,-79,-127,50,69,63,79,-22,-62,-69,-123,102,70,41,3,-68,-81}, 112) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-128,-115,113,73,90,58,92}, 195)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{98,125,78,109,10,121,10,-81,-105,-89,-64,7,68,101,119,33,-64,-103,-53,-99,58,17,58,95,-89,23,-74,-45,45,83,117,110,-16,-120,-55,-115,42,48,42,78,-113,6,102,-123,34,15,34,70,-115,-1,-104,-19,-100,61,4,57,94,-98,-42,-13,-24,115,20,111,16,-87,-98,-83,-53,12,-118,41,78,-83,-58,-30,-29,99,4,121,0,88,-109,-35,-6,-28,-70,89,126,98,-10,-109,-28,-109,53,54,-16,15,-88,-86,-84,-51,34,73,110,95,-26,-126,-55,-125,36,62,32,121,76,61,-36,-3,-17,121,30,103,22,-78,-75,-77,-44,57}, 48), com.pp.gossiphub.Guard.d(new byte[]{120,123,72,-46,-12,-119,-60,96,77,49,9,26,-6,-100,-4,-85,123,74,44,18,-74,-36,-70,-45,112,67,63,24,-3,-56,-66,-53,126,70,104,14,-24,-42,-80,-126,110,77}, 42))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-127,-114,112,102,30,8,46,-41}, 194)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-11,-97,-66,55,123,48,26,-26}, 186) : com.pp.gossiphub.Guard.d(new byte[]{61,-7,-51,-71,-98,41,101,34,8,-16}, 110);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,66,-19,-118,-29,-118,46,37,39,64,-94,4,-93,-60,20,64,25,110,29,-70,-97,-70,-34,31,-105,54,83,-117,-45,-11,-4,112,9,97,13,-86,-107,-86,-49,34}, 176), com.pp.gossiphub.Guard.d(new byte[]{41,-3,-53,-6,-115,119,23,21,25,-5,-64,-73}, 125)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-14,-104,48,59,53,82,-95,-46,-10,-5,111,8,82,12,-83,-107,-87,-50,5,-122,37,66,-83,-62,-26,-25,-97,56,21,60,92,-101}, 27), com.pp.gossiphub.Guard.d(new byte[]{-47,-38,-70,-107,103,18,28,21,-31,-37}, 151));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-11,-99,59,54,58,95,-86,-41,-15,-2,116,21,77,17,-74,-112,-82,-53,14,-117,42,79,-90,-57,-31,-30,100,5,106,1,-89,-98,30,-67,-38,55,90,127,80,-9,-111,-40,-108,53,21,-15,16,-87,-105,-83,-53,20,74,110,111,-25,-128,-34,-124,36,37}, 32), com.pp.gossiphub.Guard.d(new byte[]{56,-15,-45,-70,-114,112,86,48,86,-40,-47,-67,-121,49,127,9,40}, 126))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{78,32,19,11,-63,-38,-67,-106,127,102,49,19}, 34), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{91,39,19,-25,-47,-83,-116,108}, 41), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-123,26,54,-28,-90,108,64,34,51,27,-7}, 103), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{119,61,18,-14,-48,-80}, 57), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-37,-33,-77,-106,127,90,60,22,-66,-127,-32}, 152), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-78,-63,-25,-34,-98,59,35,-5,26,-65,-85,119,-106,51,24,51,85,-112,-48,-23,-42,109,11,70,10,-81,-73,103,-122,35,35,35,68,-97,-64,-104,-45,-99,58,39,58,95,-89,-41,-16,-35,-76,83,116,107,-16,-120,-55,-115,42,62,-22,9,-82,-98,-90,-61,30,67,101,108,-32,-71,-91,-67,-37,28,-108,-9,-42}, 196), com.pp.gossiphub.Guard.d(new byte[]{-112,-102,116,83,36,7,-29,-53,-21,-72,102,71,51,70,-93,-124,-127,-115,110,83,75,126,60,-1,-40,-65,-118,107,25,120,91}, 211)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{71,-12,-33,-74,-112,102,79,110,2,22,-16,-110,-81,-114}, 104), com.pp.gossiphub.Guard.d(new byte[]{79,12,-25,-50,-88,-98,119,22,32,21,-1,-37,-5,-128,103}, 96), com.pp.gossiphub.Guard.d(new byte[]{84,-23,-37,-79,-103,57,70,33}, 123), com.pp.gossiphub.Guard.d(new byte[]{-26,-101,114,9,39,13,-19,-115,-78,-107}, 201),
                com.pp.gossiphub.Guard.d(new byte[]{72,-16,-64,-86,-121,109,83,111,61,23,-13,-109,-88,-113}, 103), com.pp.gossiphub.Guard.d(new byte[]{117,29,-7,-61,-73,-38,117,87,48,94,-5,-36,-69,-62,110,66,36,70,-5,-46}, 90), com.pp.gossiphub.Guard.d(new byte[]{-105,-77,-105,97,85,124,19,-11,-46,-32,-113,125,3,41,3,-25,-121,-76,-109}, 184), com.pp.gossiphub.Guard.d(new byte[]{26,-3}, 105)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-36,-69}, 175);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{65,36}, 50).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-45,-13,-111,126,72,62,29,-16,-41,-72,-111,96,28,54,31,-4,-35,-92,-100,99,75,59,10,-24,-44}, 128);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{-3,-42,-85,-124,127,69,60,18,-32,-45,-65,-99}, 154))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-52,-96,-40,34,81,41,59,17,-5,-100}, 165) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-112,-114,-119,106,67,101,24,-1,-126,-79,-119,-101,113,91,124}, 170) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{79,33,95,-93,-46,-88,-124,-112,120,29}, 38) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{48,95}, 29), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-77,-99,37,7}, 187));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{7,30,-78}, 91))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{108,18,-13,-49,-36}, 67)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{40,-9,-103}, 116))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{4,-19,-54}, 105));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{20,-5,-47,-72,-102,124,84}, 119));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{-11,-47}, 135))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-53,-44,-12,-90,-28,-89,-105,107,87,37}, 41), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{42,-24,-55,-74,-112,35,103,47,7,22,-16,-40,-4,-87,127,88,60,14,-73}, 104)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-106,15,33,-15,-94,122,64,35,5,-27,-51}, 116), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-35,-35,-65,-35,93,65,34,24,-85,-126,-97,-91,46}, 147), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-110,-128,99,90,22,4,-18,-59}, 143), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{35,27,-21,-52,-96,-97,98,118,32,14,-30,-64,-101,-127,119,67,34,51,27}, 80), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{21,21,-1,-33,-29,-40,88,120}, 93)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{118,52,24,-2}, 62)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{52,29,-30,-61,-90,-98,101,77,57,8,-26,-38}, 83).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-57,-84,-102,96,67,34,5,-18,-57,-78,-50,-104,113,78,47,18,-22,-47,-71,-123,116,90,38}, 46).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{87,32,29,-2,-59,-69,-126,104,90,37,9,-9}, 48)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{42,-50,-28,-127,-87,38,112,10,47,-51,-30,-117,-102,-70}, 107)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{5,39,-49,-24,-114}, 68)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,81,-30,-121,-41,-65,-40,26,92,125,82,57,-40,-15,-36,117,19,94,18,-73,-128,-81,-55,18,76,108,97,-23,-114,-37,-122,35,12}, 165), com.pp.gossiphub.Guard.d(new byte[]{106,42,3,-22,-52,-31,-78,-102,111,72,53,9,-1,-35}, 38)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{-62,-30,-117,-94,68}, 142)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-119,22,58,-24}, 107) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{28,28,27,-12,-35}, 60) : com.pp.gossiphub.Guard.d(new byte[]{-93,-27,-96,-115,-102,109}, 131)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-11,-75,80,102,24,38,-54}, 213)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,110,29,-70,-124,-70,-33,57,87,112,74,-12,-107,-4,81,112,9,91,13,-86,-101,-86,-50,9,71,96,77}, 160), com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-74,-108,117,66,110,38,-23,-46}, 148))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,40,87,112,74,-12,-107,-13,-111,54,16,46,75,-94}, 90), com.pp.gossiphub.Guard.d(new byte[]{17,39,-59,-27,-6,-109}, 67))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-1,103,1,66,4,-91,-116,97,-128,-39,44,93,122,69,-6,-97,-33,-105,48,13,52,84,-107,-47,-10,-57,110,10,65,11,-84,-111,104,-121,32,54,-28,3,-92,-113,-96,-8,-7,125,27,68,26,-65,-122,-73,-48,51}, 42), com.pp.gossiphub.Guard.d(new byte[]{30,8,-2,-122,-115,-120,101,66,102,41,-19,-64,-89,-113,115,122,77}, 78))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{123,59,-38,-20,-98,-96,80}, 91));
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
                com.pp.gossiphub.Guard.d(new byte[]{117,54,119,-44,82,81,50,31,-6,-64,-71,-42,43,10}, 151) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{77,78,79,44,111,47,31,-31,-60,-93,-59,77,103,120,65,-96}, 175) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-90,-115}, 134) + tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-38,59,-106,58,95,-71,-41,-16,-54,116,21,127,17,-74,-111,-82,-53,11,75,108,81,40,-57,-32,-41,100,5,87,1,-90,-66}, 94), com.pp.gossiphub.Guard.d(new byte[]{-90,-101,-111,-111,101,91,50,21,-81,-30,-94,-113,96,79,45}, 151)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,5,66,103,74,31,-72,-107,-68,-35,36,89,126,71,54,-43,-14,-10,114,22,93,15,-88,-126,-84,-51,52,73,110,114,-26,-126,-55,-125,36,62,32,121,65,-3,-102,-10,90,121,30,64,22,-78,-77,-77,-44,63,-112,47,72,-98,12,-85,-52,39,72,96,97,-27,-125,-36,-126,39,30,95,120,91,38}, 69), com.pp.gossiphub.Guard.d(new byte[]{-36,-53,-74,-112,33,97,92,42,20,-22,-34,-6,-66,121,90,51,6,-76,-107,-14,-76,104,95,39,31,-11,-111}, 133))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-12,122,31,78,23,-80,-99,-76,-44,25,-111,48,73,-101,-51,-21,-32,106,15,96,7,-95,-82,100,-125,36,54,32,120,121,-3,-102,-11,-102,62,63,55,80,-91,20,-77,-44,35,80,105,80,-19,-118,-52,-118,47,16,39,65,-126,-60,-27,-54,97,7,50,62,91,-92,27,-70,-33,29,87,113,120,-12,-107,-3,-111,54,17,46,75,-103,-53,-19,-28,104,1,89,5,-94,-100,-94,-57,45,-65,94,123,84,-5,-99,-34,-104,49,49,53,81,-73,56,-79,-42,39,78,107,83,-21,-116,-45,-120,32,33,-27,-61,-29,-124,-15,-128,-39,33,93,122,90,-6,-97,-25,-105,48,27,-12,19,-76,-92,-80,-56,5,77,106,74,45,9,-88,-63,9,-123,36,69,-104,-63,-26,-31,-98,59,22,-5,26,-65,-98,-73,-48,42,84,117,90,49,-48,-23,-21,109,10,110,10,-81,-124,-89,-64,59,-124,-124,-125,108,69,76,126,-99,58,30,58,94,-97,-41,-16,-32,116,20,85,-47,-16,-119,-39,-115,43,44,42,79,-90,7,-90,-61,34,67,101,102,-32,-71,-88,-67,-37,28,-102,57,94,-126,-42,-13,-53,115,20,121,16,-88,-81,-83,-54,35,74,108,76}, 61),
                    com.pp.gossiphub.Guard.d(new byte[]{112,50,92,-6,-39,-83,-111,97,83,117,19,-14,-33,-76,-48,99,71,46,9,-27,-39,-84,-101,39,73,43,68,-6,-51,-76,-110,-33,127,94,63,20,-17,-41,-84,-41,111,80,32,93,-104,-27,-79,-97,46,10,30,14,-18,-52,-83,-118,38,110,33,26,-91,-127,-94,-70,-110,114,75,123,21,-21,-104,-75,-124,122,67,32,23,-79,-9,-82,-125,104,95,107,30,-24,-54,-25,-110,106,4,34,1,-11,-55,-55,-65,-119,121,21}, 62))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,1,48,73,-79,-51,-22,-54,106,15,119,7,-96,-117,100,-125,36,52,32,120,117,-3,-102,-6}, 115), com.pp.gossiphub.Guard.d(new byte[]{-24,-68,-100,114,83,56,84,-40,-41,-88}, 186))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-48,-108,52,63,49,86,-96,-50,-21,-46,107,12,104,8,-95,-120,-91,-62,60,66,103,72}, 23), com.pp.gossiphub.Guard.d(new byte[]{84,80,62,27,-1}, 21))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-85,-58,-29,-52,99,5,76,0,89,-71}, 201), com.pp.gossiphub.Guard.d(new byte[]{82,92,32,29,-24}, 17)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{45,15,-25,-64,-90,-72,114,64,40,6,-27,-45,-95,-78}, 76), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{3,-30,-61,-32,-80,-100,113,94}, 98), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,79,33,59,-9,-51,-86,-123,-111}, 170), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,115,112,60,8,-22,-39,-81,-102,96,120,50,10,-17,-58,-84}, 210), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-106,-100,104,77,32,10,-36,-57,-71,-112}, 108), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{29,-8}, 102);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-124,105,70,29,8,-28}, 198), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-25,-50,-77}, 140), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{86,42,1,-7,-35,-85,-98,83,74,62}, 51), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{68,74,44,28,-24,-46,-75,-105,71,83,55,12,-25}, 32), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{62,29,-23,-43,-83,-97}, 95), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-62,-113,-118,118,93,37,25,-17,-51}, 146), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,110,7,-95,-70,-92,-59,60,-127,32,121,107,-3,-102,-21,-102,62,63,-9,22,-77,-78,-77,-44,6,80,104,105,45,-52,-19,-40,105,14,80,6,-93,-93,-93,-60,41,-128,95,120,104,-4,-99,-22,-103,63,54,54,83,-68}, 138), com.pp.gossiphub.Guard.d(new byte[]{30,1,-23,-54,-71,-116,40,75,41,2,-19,-51,-30,-121,105,109,77,41,82}, 78)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,106,25,-66,-120,-74,-45,53,83,116,78,-16,-119,-32,77,108,13,120,9,-82,-103,-90,-61,3,67,100,89,-32,-72,-71,-67,-38,51,90,126,117,-9,-112,-19,78,-77}, 156), com.pp.gossiphub.Guard.d(new byte[]{72,92,60,18,-13,-40,-12,-65,123,82,53,1,-3,-56,-10,-53}, 26)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,52,69,98,93,-30,-121,-57,-65,-40,37,92,124,125,-7,-98,-1,-106,50,57,51,84,-87,16,-81,-56,61,76,109,85,-23,-114,-26,-122,35,27,35,68,-81,0,-33,-8,-24,124,29,106,25,-65,-74,-74,-45,60}, 72), com.pp.gossiphub.Guard.d(new byte[]{103,49,23,-9,-44,-67,-49,66,68,47,14,-28,-38,-83}, 53)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-41,-105,48,32,52,85,-115,-47,-10,-48,-82,77,106,126,-22,-114,-61,-121,32,4,-28,3,-92,-121,-96,-7,-63,125,27,68,26,-66,-65,119,-106,50,19,51,84,-114,-48,-23,-47,-83,76,109,125,-23,-113,-64,-122,35,10,-29,2,-89,-90,-33,-8,-41,124,29,114,25,-66,-119,-74,-45,36,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,100,95,-32,-71,-73,-67,-38,51,90,126,117,-9,-112,-54,-108,52,53,-15,16,-87,-88,-83,-54,35,74,111,90,-25,-128,-48,68,99,4,120,0,89,-78,-35,-5,-4,122,28,124}, 26),
                com.pp.gossiphub.Guard.d(new byte[]{-6,-96,-127,99,72,33,73,-23,-121,-95,-124,105,70,98,13,-23,-4,-37,-77,-113,126,26,61,17,-27,-45,-74,-128,127,75,113,31,-31,-38,-94,-52,114,69,60,26,-89,-57,-90,-121,108,87,47,20,81}, 175)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-82,-121,-121,119,73,92,59,71,-68}, 164) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{41,-26,-40,-66}, 106));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{19,19,-29,-35,-80,-105,49,121,11}, 87), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-124,-70,-120,116,95,62,90,-48,-4,-9,-107,122,68,58,23,-11,-111}, 192)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{73,104,27,62,-59,-103,-117,-86,73,104,98,54,-43,-12,-109,-57,81,112,31,62}, 25));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,48,91,124,71,-8,-111,-14,-107,50,12,50,87,-94}, 94), com.pp.gossiphub.Guard.d(new byte[]{9,8,-26,-60,-93,-119}, 74)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,59,74,111,87,-25,-128,-28,-124,37,29,33,70,81,62,-35,-6,-55,122,31,102,23,-80,-78,-76,-43,42,81,119,104,-18,-117,-28,-117,45,36,40,65,-66}, 77), com.pp.gossiphub.Guard.d(new byte[]{110,62,30,-4,-35,-70,-42,89,93,48,23,-1,-61,-86}, 60)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,110,21,-78,-109,-78,-41,47,79,104,120,44,-53,-20,-39,104,1,121,5,-94,-126,-94,-57,63,127,24,115,-36,-5,-100,-52,-104,48,61,53,82,-78,18,-79,-42,41,78,107,83,-21,-116,-31,-120,34,2}, 152), com.pp.gossiphub.Guard.d(new byte[]{82,88,33,17,-31,-110,-80,-48,121,79,33,5,-17,-118,-69,-115,99,67,32,9,-93,-55,-92,-103,-47}, 23))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,122,9,-82,-104,-90,-61,37,67,100,94,-32,-71,-112,125,-100,61,3,57,94,-115,-42,-14,-7,115,20,74,16,-88,-87,99,66,-91}, 140), com.pp.gossiphub.Guard.d(new byte[]{42,-14,-46,-80,-111,126,91,63,23,-95,-128,-29}, 120)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-68,-53,-20,-42,104,1,103,5,-94,-100,-94,-57,46,-65,94,123,78,-5,-100,-25,-104,49,49,53,82,-85,-46,-10,-9,111,8,101,12,-84,-89,-87,-50,63}, 206), com.pp.gossiphub.Guard.d(new byte[]{120,44,12,-30,-61,-88,-60,79,75,34,5,17,-19,-40}, 42)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{119,22,55,-36,-25,-97,-92,80,106,8,58,-62,-23,-116,-73,75,105,6,47,-58,-26}, 54).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{46,-2,-34,-68,-99,122,22,51,21,-6,-34,-76,-108}, 124) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,96,17,-74,-111,-82,-53,11,75,108,81,-24,-128,-63,-123,34,11,34,70,-115,-1,-104,-27,92,123,28,113,24,-79,-119,-75,-46,55,82,118,119,47,-50,-21,-23,107,13,68,8,-95,-119,-91,-62,61,66,103,65,31,-72,-109,-68,-35,37,89,126,95,-10,-109,-63,-109,53,54,-16,15,-88,-125,-84,-52,13,73,110,95,-26,-126,-61,-125,36,61,-32,63,88,-69,-36,-3,-59,121,30,127,-42,61,96,54,30,-12,-41,-67,-113,96,5}, 148), com.pp.gossiphub.Guard.d(new byte[]{17,16,-32,-109,-103,-108,105,15,-84,-19,46,-117,-119,-122,102,83,39,6,-16,-125,-125,-123,109,118,80,125,84,-49,-33,-75,-99,112,68,52,25,-70}, 86))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-96,-111,112,92,42,54}, 211), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{102,87,50,30,-12,-23}, 21), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-32,-63,-91,68,101,68,-31,-122,-128,-66,-37,52,-101,58,95,-99,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,25,75,109,100,-24,-127,-2,-123,35,36,34,71,-72}, 40), com.pp.gossiphub.Guard.d(new byte[]{37,19,22,16,-23,-113,-113,-114,111,78,57,26}, 20)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{-30,1,-90,-71,-34,-5,-61,123,28,113,-40,-9,-112,-48,-108,52,63,49,86,-96,-50,-21,-46,107,12,92,8,-96,-85,-91,-62,59,66,102,103,31,-72,-123}, 194), com.pp.gossiphub.Guard.d(new byte[]{87,-46,-44,-83,-128,50,112,51,12,-21,-34,-65}, 119)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-66,-53,-20,-41,104,1,65,5,-94,-120,-94,-57,31,127,24,99,28,-67,-67,-71,-34,57,-106,-3,20,-75,-76,-79,-42,39,78,107,94,-21,-116,-10,-120,33,8,37,66,-68,-62,-25,-1,-97,57,58,60,93,-69,25,-72,-47,48,85,114,76,-14,-105,-8,70}, 206), com.pp.gossiphub.Guard.d(new byte[]{36,-18,-64,-96,-112,106,79,36,64,87,-53,-45,-80,-110,119,80,44,18,-14,-107,-112,-110,107,66,121}, 104))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-32,100,4,79,1,-90,-80,-34,-5,-62,123,28,76,24,-80,-69,-75,-46,12,82,119,79,-17,-120,-32,76,107,12,123,8,-95,-104,-91,-62,4,66,103,88,31,-71,-70,-68,-35,50,89,127,122,-10,-109,-20}, 39), com.pp.gossiphub.Guard.d(new byte[]{113,44,26,-28,-38,-82,-54,69,65,36,3,-21,-41,-90}, 48)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,114,27,-67,-66,-72,-48,9,85,114,77,-14,-105,-10,79,110,11,122,11,-83,-82,-88,-63,49,-97,-28}, 158), com.pp.gossiphub.Guard.d(new byte[]{58,-22,-58,-96,-116,39,83,43,16,-22,-50,-5,-64}, 108)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{73,40,75,-57,-28,-123,-57,127,92,61,26}, 45), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,12,88,112,125,-11,-110,-5,-110,54,59,-17,14,-85,-126,-85,-51,14,72,96,121,-27,-126,-3,-126,39,6,-97,62,91,-86,-37,-3,-2,120,17,97,-43,-12,-107,-21,-111,54,60,46,74,-109,-53,-20,-41,104,1,118,-59,-28,-123,-26,-127,38,33,94,123,76,-5,-100,-26,-104,49,32,-11,20,-75,-102,-79,-41,8,78,107,107}, 91), com.pp.gossiphub.Guard.d(new byte[]{120,48,2,-10,-64,-15,-107,119,94,36,30,-18,-39,-23,-121,105,6,60,11,-10,-48,-31,-126,-112,107,83,56,91,-2,-36,-82,-98,117,80}, 54));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-96,-47,-10,-47,110,11,75,11,-84,-111,-88,-64,1,69,98,75,-30,-122,-51,-65,-40,37,-100,59,92,-97,-40,-15,-34,117,18,97,18,-73,-91,111,-114,43,20,43,76,-94,-56,-31,-44,-92}, 212), com.pp.gossiphub.Guard.d(new byte[]{91,127,22,49,-35,-31,-108,-48,90,96,1,35,-56,-31,-116,-84}, 23)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-90,-1,-104,-29,-100,61,10,57,95,-106,-42,-13,-41,-78,-110,49,86,-128,-50,-21,-5,107,12,118,8,-96,-71,-91,-61,4,-126,33,70,80,-2,-101,-30,-101,60,17}, 194), com.pp.gossiphub.Guard.d(new byte[]{-50,-39,-88,-97,100,71,44,72,101,38,103,-60,64,77,47,20,22,-16,-56,-71}, 143)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-71,-101,102,93,53}, 216), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-25,-37,-89,-109,101,89,32,0,-44}, 149), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-58,-68,-122,112,68,38,1,-29,-12}, 180), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{49,2,-31,-13,-37,-123}, 66), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{65,50,17,-29,-53,-108}, 50), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{5,-7,-63,-75,-121,123,94,62,54}, 119), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-12,-59,-92,-120,102,122}, 135), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{25,-22,-55,-85,-125,92}, 106), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-10,-45,-95,-79,-115,113,93,47,19,-10,-42,-114}, 130), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-20,-103,111,88,61,14,-12,-64,-73,-61,82,113,96,19,54,-51,-100,-114,-118,125,89,35,19,-75,-100,-111,-121,120,92,43,78,-5}, 204) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{78,-83,-115}, 101), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-26,-84,-128,98,115,91,125,58,-9,-43,-72,-116,126,88,50,84,-41,-37,-94,-128,99,79,52,76,-19,-61,-69,-101,115,7}, 163));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{25,-23,-60,-83,-124,99,70,120}, 105) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,17,54,82,-117,-45,-12,-49,-80,79,104,120,-20,-115,-6,-119,47,32,-26,5,-94,-91,-94,-57,23,127,25,90,-36,-5,-100,-21,-104,49,33,53,82,-108,-46,-9,-40,-81,78,107,121,-21,-116,-7,-120,32,39,37,66,-85}, 121), com.pp.gossiphub.Guard.d(new byte[]{-36,-57,-81,-120,123,66,102,9,-21,-60,-85,-113,32,121,87,47,15,-17,-108}, 140)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,21,38,67,-70,-61,-28,-26,96,57,6,61,91,-100,-38,-1,-48,119,17,88,20,-75,-118,113,-112,41,52,45,75,-116,-54,-17,-3,-89,70,99,93,-29,-124,-37,-128,-40,19,93,122,96,-6,-98,-33,89,-72,-101}, 105), com.pp.gossiphub.Guard.d(new byte[]{-127,-109,103,93,53,11,-8,-34,-88,-50,97,69,40,15,-25,-37,-94,-56,43,10}, 215)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{3,41,-33,-11,-116,-70,85}, 77).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-108,126,80,48,44,-11,-48,-67,-118,125}, 185), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,60,50,87,-105,15,-82,-53,27,75,109,110,-24,-127,-24,-123,35,36,34,71,-80,63,-34,-5,-46,123,29,94,24,-80,-87,-75,-46,45,82,119,86,47,-50,-21,-38,107,13,78,8,-95,-111,101,-124,37,14,33,70,65,62,-35,-6,-3,122,31,112,23,-80,-121,-76,-43,7,-111,48,73,-90,-51,-21,-20,106,15,79,7,-93,-127}, 117), com.pp.gossiphub.Guard.d(new byte[]{92,91,52,29,-73,-38,-68,-105,118,92,34,21,-81,-53,-75,-100,98,88,44,12,-89,-55,-73,-60,109,77,53,64,30,-3,-55,-75,-115,127,23}, 27)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{47,29,-27,-33,-77,-99,118,86,14,23,-18,-61,-88}, 89), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{99,81,33,27,-9,-39,-86,-118,82,75,42,7,-20,-9,-77,-113,113,72,38}, 21), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{51,1,-15,-53,-89,-119,-102,122,98,59,26,-9,-36,-121,-121,125,82}, 69), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{47,6,-21,-64,-101,-118,102}, 72), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{36,3,-20,-59,-32,-86,-108,104,87,63}, 67), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-94,-123,110,71,30,16,20,-7}, 197), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-91,-54,-84,-106,33,70,80,43,19,-8,-102}, 133));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{123,48,20,-5,-51,-79,-103,113,21,25,22,-4,-60,-16,-68,122,76,62,31,-17,-51,-23}, 61)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,7,81,119,104,-18,-117,-28,-117,44,23,40,65,-74,5,-92,-59,4,65,102,72,30,-70,-69,123,-102,63,61,55,80,-67,-44,-12,-13,113,22,88,14,-86,-95,-85,-52,57,72,97,95,37,-60,-27,-9,97,6,15,62,90,-101,27,-70,-33,42,87,112,98,-12,-107,-43,-111,54,7,-18,13,-86,-66,-86,-49,56,71,97,100,-28,-123,-22}, 84), com.pp.gossiphub.Guard.d(new byte[]{31,2,-24,-51,-72,-113,41,91,46,1,-21,-124,-86,-116,33,66,90,56,18,-18,-34,-6,-119,109,69,53,29,-11,-64,-69,-97,119,15,47,77,-25,-50,-77,-57}, 79)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,21,79,104,114,-20,-116,-63,73,104,1,116,5,-94,-99,-94,-57,7,127,24,101,28,-68,-67,-71,-34,63,86,114,121,-13,-108,-23,80,111,8,88,12,-83,-107,-87,-50,47,70,98,101,-29,-124,-23,64,-99,30,31,-4}, 82), com.pp.gossiphub.Guard.d(new byte[]{-7,-95,-99,121,77,37,30,-87,-22,-78,-97,37,-58,-61,-64,-95}, 176)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-80,-57,-31,-24,100,5,93,1,-89,-104,-34,-5,-42,-69,90,126,95,56,-42,-14,-36,-87,-110,49,86,-91,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,22,66,102,103,31,-72,-95,124,-101,60,1,56,81,-87,-43,-14,-63,114,22,87,15,-88,-72,-84,-52,7,73,110,120,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46}, 202), com.pp.gossiphub.Guard.d(new byte[]{52,-14,-64,-76,-61,51,1,47,57,94,-81,-100,57,122,-69,24,4,19,-7,-47,-80,-122,49,96,35,15,-29,-116,-29,-37,41,108,34,16,-20,-57,-90,-53}, 103))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{84,-94,-27,-95,-90,-115,61,108,55,27,-9}, 99)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-92,-82,101,80,42}, 198)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{27,123,95,-68,-112,-15,-44,54,17,114,87}, 43), com.pp.gossiphub.Guard.d(new byte[]{17,113,105,74,-86,-117,-22,-56,43,8,97}, 33), com.pp.gossiphub.Guard.d(new byte[]{13,109,77,-82,-114,-17,-58,36,7,100,69}, 61)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,73,-30,-122,-51,-65,-40,47,92,124,119,-7,-98,-8,-106,51,10,51,84,-71,16,-81,-56,33,76,108,109,-23,-114,-36,-122,34,35,-29,2,-89,-120,-33,-8,-62,124,29,114,-39,48,-41,-16,-33,116,20,95,17,-74,-97,-82,-53,40,75,108,86,40,-57,-32,-16,100,4,66,-63,-32,-72,-103,-67,-38,4,90,127,71,55,-42,-13,-43,115,20,110,16,-87,-125,-83,-54,53,74,111,111,-25,-128,-3,-124,36,37,-31,0,89,-117,-35,-6,-59,122,31,68,-41,-10,-109,-63,-109,52,1,48,73,-94,-51,-21,-20,-93}, 165), com.pp.gossiphub.Guard.d(new byte[]{100,46,10,-21,-48,-89,-63,80,115,95,51,92,-77,-117,-7,-68,114,64,60,23,-10,-110,-95,-107,125,14,1,5,-24,-49,-89,-101,98,6,14,1,-6,-117}, 39)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-126,38,13,-97,62,91,-70,-37,-4,-58,120,17,126,-43,60,4,114,53,-15,-42,-67,-60}, 98), com.pp.gossiphub.Guard.d(new byte[]{-100,-22,-83,105,94,53,69,-44,-49,-93,-113}, 171)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-16,-33,117,19,117,-46,-15,-106,-23,-114,43,19,43,76,-95,8,111,85,-75,-124,-121,-125,120,83,22}, 56), com.pp.gossiphub.Guard.d(new byte[]{41,9,120,51,-9,-52,-89,-45,66,93,49,1}, 26)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-52,125,26,101,26,-65,-65,-73,-48,62,84,117,109,-15,-106,-15,-114,43,43,43,76,-89,8,111,42,-20,-62,-90,-106,104,77,90,119}, 64), com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-78,-106,102,88,61,10,-82,-3,-96,-118,100}, 150))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-35,62,-104,55,80,-76,-44,-11,-51,113,22,98,14,-85,-110,-85,-52,14,72,97,94,37,-58,-61,-64,-95,64,24,115,-35,-4,-99,-4,-103,62,8,54,83,-68,19,-78,-41,62,79,105,106,-20,-116,-43,-119,46,25,38,67,-94}, 91), com.pp.gossiphub.Guard.d(new byte[]{26,106,45,-19,-47,-81,-122,97,3,-96,-31,34,-65,-119,-3,-72,122,67,42,88,-63,-41,-71,-99,119,91,37,9}, 43)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-64,33,-123,36,69,-93,-63,-26,-32,-98,59,17,59,92,-89,-40,-15,-15,117,18,107,-46,-13,-80,-19,78,109,11,98,10,-82,-114,103,-122,35,2,35,68,-66,-64,-103,-10,93,124,29,116,25,-65,-80,-74,-46,11,83,116,79,-16,-119,-24}, 72), com.pp.gossiphub.Guard.d(new byte[]{-126,-14,-75,117,89,39,14,-23,-117,40,105,-86,7,117,85,-92,-25,-93,-104,115,63,104,60,16,-14,-34,-80,-116,110}, 179)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-115,43,12,-22,9,-82,-122,-90,-61,59,67,100,76,-32,-71,-128,-67,-38,28,90,127,64,55,-44,-43,-42,-77,82,119,118,-17,-120,-27,-116,45,24,41,78,-72,-58,-29,-54,99,4,126,0,89,-127,-35,-5,-4,122,31,121,-41,-10,-109,-6,-109,53,54,48,72,-111,-51,-22,-43,106,15,110}, 109), com.pp.gossiphub.Guard.d(new byte[]{-2,-50,73,73,61,3,-22,-51,-25,4,-123,-122,99,46,-24,-58,-38,-86,-108,113,94,122,56,-5,-44,-77,-122,103}, 207))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-4,-117,-95,73,104,30,44,-52}, 175) : com.pp.gossiphub.Guard.d(new byte[]{-102,-84,92}, 206));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-8,-33}, 216) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{-116,-6,-67,121,78,37,85,-60,-33,-77,-97}, 187) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{65,-95,-112,-117,-113,116,95,107,58,-27,-55,-87}, 114) : com.pp.gossiphub.Guard.d(new byte[]{80,82,60,28,-20,-34,-69,-112,52,99,62,16,-2}, 28));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,99,8,-96,-95,-91,-62,45,66,102,103,31,-72,-107,-68,-36,23,89,126,104,54,-43,-14,-35,114,22,87,15,-88,-120,-84,-51,43,-119,40,65,-66,-59,-30,-36,98,7,114,63,89,-102,-36,-3,-17,121,31,90,22,-77,-85,115,-110,55,37,47,72,-67,-52,-20,-21,105,14,111}, 139), com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-65,-105,114,68,111,62,-20,-43,-90,-113,103,92,103,43,-32,-48,-85,-115,101}, 149)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{45,37,-20,-33,-93}, 79), com.pp.gossiphub.Guard.d(new byte[]{0,12,-21,-54,-82}, 78), com.pp.gossiphub.Guard.d(new byte[]{12,18,-1,-48,-65,-115}, 94), com.pp.gossiphub.Guard.d(new byte[]{118,44,31,-13,-57,-12,-80,125,68,62,27,-4,-44}, 57)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{2,10,-19,-56,-84}, 76).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{37,-7,-42,-65,-106,102}, 119).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{114,34,-11,-63,-86,-51,65,68,36,12,-15,-121,-120,-112,105,65,39,19,-96,-73,-18,-72,-114,104,85,55,25,-5,-97,-17}, 82));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-2,118,19,126,19,-76,-127,-80,-56,9,77,106,91,42}, 57) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{122,-103,62,31,54,83,-70,-45,-11,-4,112,9,98,13,-86,-101,-86,-50,15,-121,38,66,-73}, 90) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-100,-120,-97,119,92,119,59,-6,-38,-74,-117,49,-48,-23,-5,109,10,123,10,-82,-81,103,-122,35,12,35,68,-66,-64,-103,-60,-99,59,60,-6,-83,106,79,31,49,-76,83,116,87,-16,-119,-15,-115,42,3,42,76,-84,7,-90,-61,46,67,101,102,-32,-71,-112,-67,-37,28,90,127,80,-9,-111,-40,-108,53,45,-15,16,-87,-125,-83,-53,12,74,111,88,-25,-128,-6,-124,37,9,33,70,65,-2,-101,-37,91,122,31,97,23,-80,-121,-76,-44,21,-111,48,73,-74,-51,-22,-43,106,15,109,7,-95,-94,100,-125,36,25,32,121,64,-3,-102,-2,-102,62,63,-9,22,-77,-95,-77,-43,17,-112,47,72,-111,-52,-20,-19,105,14,111,6,-93,-102,-93,-60,49,64,24,89,29,-70,-92,122,-103,62,14,54,83,-72,-45,-11,-10,-79}, 188),
                    com.pp.gossiphub.Guard.d(new byte[]{24,15,-25,-52,-25,-85,106,74,38,27,-95,64,24,109}, 75) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{80,-5,-63,-19,-104,99,79,105}, 112) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-14,-97,101,66,44,8,-2,-117,-85,-117,103,81,35,73,-92,-41,-86,-124,110,63,91,51,8,-2,-56,-7,-127,120,67,39,84,-57,-64,-87,-71,75,14,47,9,-25,-59,-66,-56,97,73,55,68,-22,-52,-78,-108,-98,112,73,124,26,-17,-51,-73,-41,125,80,45,83,-11,-44,-66,-118,124,76,56,2,-27,-57,-26}, 210)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-44,-39,-91,-115}, 151)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{21,5,-6,-49,-92,-114,-117,62,115,41,22,-8,-36,-86}, 69), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-30,-113,117,114,92,56,14,-69,-39,-74,-120,126,83,49,85}, 194)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-52,-110,54,61,47,72,-67,-52,-19,-44,105,14,111,6,-93,-72,-93,-59,6,64,25,75,29,-70,-115,-70,-33,48,-105,54,83,-110,-45,-12,-10,112,9,111,13,-86,-108,106,-119,46,21,38,67,-69,-61,-28,-9,96,56,63,61,90,-77,26,113,-104,49,25,53,83,-108,-46,-9,-34,111,8,101,-42,43,110,1,45,-65,-108,-4,-43,91,104,104}, 21), com.pp.gossiphub.Guard.d(new byte[]{-41,-33,-92,-118,124,13,24,25,-21,-57,-69,-122,101,81,45,12,-20,-127,-119,-101,-34,53,104,41,2,-48,-4,-2}, 146)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,85,-2,-101,-20,-101,60,21,56,81,-90,-43,-13,-2,114,23,116,15,-87,-83,108,-117,44,14,40,65,-72,-59,-30,-55,-94,-119,-114,-70,-122,105,21,123,-104,31,42}, 193), com.pp.gossiphub.Guard.d(new byte[]{-12,-68,-128,99,12,117,36,-14,-53,-68,-107,97,90,109,33,-18,-34,-95,-121,99,6,-89,-30,17}, 186))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-46,126,26,91,27,-68,-119,-72,-47,41,85,114,88,-14,-105,-18,-113,40,42,-20,11,-84,-70,104,-121,32,48,36,68,-126,1,-96,-7,-30,125,27,92,26,-65,-112,-73,-48,43,84,117,66,-15,-105,-56,-114,43,51,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105}, 65), com.pp.gossiphub.Guard.d(new byte[]{-8,-88,-98,98,76,48,72,-95,-122,-126,-127,109,71,51,1,11,-5,-99,-112,-110,121,92,54,4,-13,-107,-97,-106,107}, 174))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{41,108,-103,8,-89,-64,47,68,100,111,-31,-122,-112,-66,-37,34,91,124,108,-8,-112,-47,-107,50,47,-14,17,-74,-123,-82,-53,60,75,108,86,-24,-127,-22,-123,34,19,34,70,-115,-1,-104,-7,-100,61,18,-7,24,-79,-93,-75,-46,35,82,118,113,-17,-120,-27}, 203), com.pp.gossiphub.Guard.d(new byte[]{-113,10,59,-22,-86,96,70,40,2,-31,-125,-110,-115,97,113}, 109)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,71,-22,-113,-10,-121,32,1,36,69,-67,-63,-26,-19}, 173), com.pp.gossiphub.Guard.d(new byte[]{-42,-43,-67,-111,116,92}, 149)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-32,-105,49,56,52,85,-115,-47,-9,-24,110,11,102,-53,-22,-114,-32,72,102,2,108,-39,34,-63,-26,-11,-98,58,59,59,92,-73,-40,-16,-15,117,18,123,18,-74,-67,-81,-56,18,-116,43,76,-79,-56,-31,-56,101,3,78,2,-89,-118,-33,-8,-43,124,28,87,25,-66,-97,118,-107,50,38,50,87,-96,-49,-23,-20,108,13,98}, 26), com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-94,-106,37,22,99,13,-25,-128,-115,-2,31,-100,-103,122,58,-9,-38,-90,-103,113,71,55,81,-64,-50,-73,-128,105,69,62}, 137))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{53,-42,-45,-48,-79}, 21) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-113,44,109,-82,11,26,8,-15,-58,-92,-119,97,25,98,-127,39,44}, 175) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{118,93}, 86) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,54,77,107,102,-22,-113,-41,-121,33,34,36,69,-88,1,-96,-8,-39,-78,92,124,82,35,24,-73,-48,63,84,116,127,-15,-106,-32,-114,43,18,43,76,-100,-56,-32,-31,101,2,95,-62,-31,-122,-121,-66,-37,35,91,124,75,-8,-112,-47,-107,50,38,50,86,-99,-49,-24,-14,-84,75,108,124,-24,-127,-10,-123,35,34,34,71,-88}, 80), com.pp.gossiphub.Guard.d(new byte[]{77,73,57,11,-70,-120,-8,-104,112,21,102,83,112,49,114,-49,93,72,32,14,-23,-35,-24,-73,106,68,42,67,-86,-112,-32,-101,-101,107,85,56,31,-80}, 30))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,20,43,76,-87,-56,-31,-39,101,2,86,-62,85,82,71,23,57,-68,91,124,95,-8,-111,-23,-107,50,27,-14,-39,-16,-119,-37,-115,42,5,42,79,-94,-57,-32,-16,100,4,79,1,-90,-88,-34,-6,-5,-69,90,126,83,55,-42,-13,-15,115,20,68,16,-88,-93,-83,-54,60,74,111,88,46}, 110), com.pp.gossiphub.Guard.d(new byte[]{-11,-88,-122,99,82,37,127,27,-13,-56,-66,-120,57,89,119,0,-12,-40,-70,-106,49,100,61,15,-29,-33,-86,-119,125,65,40,8,-91,-19,-121,-62,41,116,77,38,52,-40,-110,-12}, 165))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-6,-113,41,42,44,77,-92,-55,-17,-32,102,3,108,3,-91,-84,-96,-7,-31,-67,92,125,87,-7,-97,-48,-106,51,4,51,84,-82,-48,-23,-59,109,10,117,10,-81,-81,103,-122,35,29,35,68,-101,-64,-104,-45,-99,58,32,58,94,-97,25,120,91}, 18), com.pp.gossiphub.Guard.d(new byte[]{-100,-116,122,78,32,28,-19,-51,-91,-63,80,126,71,48,25,-11,-50,-7,-85,90,101,123,90,-67}, 202)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,122,22,-78,-77,-77,-44,33,80,105,81,-19,-118,-32,-118,47,22,39,64,-126,4,-93,-60,18,-128,95,120,104,-4,-100,-38,89,120,17,74,21,-77,-76,-78,-41,56,79,104,83,-20,-115,-6,-119,47,32,38,67,-101,3,-94,-57,21,127,24,109,28,-68,-69,-71,-34,63}, 153), com.pp.gossiphub.Guard.d(new byte[]{6,10,-4,-60,-86,-110,42,15,104,32,-29,-53,-95,-111,99,85,37,127,50,-12,-33,-66,-108,106,93,119,61,-16,-51}, 80))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{112,85}, 31), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-24,-57,-72}, 131), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{16,-26,-64,-80,-124,102,65,35,51,-17,-53,-80,-101}, 116), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-15,-38,-94,-90,124,82,32,28,-9,-42,-95}, 156), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{78,56,27,-25,-43}, 43), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-86,-1,-103,-38,-100,61,20,57,95,-112,-42,-13,-36,115,21,92,16,-87,-79,109,-116,45,7,41,79,-128,-58,-29,-44,99,4,126,0,89,-75,-35,-6,-59,122,31,95,-41,-10,-109,-63,-109,52,1,48,73,-80,13,-84,-51,37,73,110,89,-26,-126,-37,-125,36,9,32,121,65,-3,-103,-1,90,121,30,66,22,-77,-117,-77,-44,10,80,104,111,-19,-118,-34,-118,46,37,39,64,-78,-60,-27,-63,-95,64,25,116,29,-70,-117,122,-103,62,49,54,83,-72,-45,-12,-49,112,9,126,-51,-20,-115,-48,-119,47,32,38,67,-77,-61,-27,-20,96,57,33,61,90,-91,26,-71,-34,2,86,115,68,-13,-107,-48,-112,41,6,45,73,-81}, 194), com.pp.gossiphub.Guard.d(new byte[]{31,15,-12,-63,-82,-124,125,8,49,3,-9,-51,-91,-117,98,65,75,55,18,-14,-101,-68,-104,113,91,51,17,-70,-109,-111,-103,117,76,37,77,-40,-39,-78,-96,76,7,96,69,-27,-50,-83,-108,110,107,16}, 79));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{93,53,28,-17,-45}, 63), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-82,-66,-103,124,88}, 192), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-10,-52,-95,-118,101,107}, 132), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-121,-93,88,110,24,39,-55,-13,-113,-86,74,98,14,65,-62,-54,-25,-104,-82,72}, 206)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-104,117,66,36,14,-88,-31,-76,-118,105,3,13,20,-12,-20,-41,-71,-103,59,120,56,22,-16,-38,-76,-112,118,65,57,79}, 206));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{83,68,36,0,-29,-52,-72,-126,105,9,42,44,-25,-42,-84,-49,34,111,33,56,31,-7,-112,-5,-101,119,92,119,36,-6,-41,-72,-105,101,16,44,6,-24,-49,-96,-123,124,92,103,15,-10,-124,-84,-116,109,89,31,63,11,-3,-46,-74,-104,122,91,51,85,-29,-38,-90,-103,121,65,110,47,-19,-59,-83,-123,105,67,35,22,-20,-115,-56,-21}, 18)
                + com.pp.gossiphub.Guard.d(new byte[]{13,5,-94,-40,-81,-86,-34,124,78,62,90,-10,-51,-93,-123,124,80,54,82,-45,-47,-95,-119,97,77,47,15,-6,-64,-21,-58,117,72,38,3,-14,-59,-97,-67,-110,114,79,59,26,-20,-105,-71,-128,102,19,61,23,-10,-58,-83,-124,109,71,106,40,-20,-54,-81,-117,36,71,43,19,-27,-4,-54,-79,-123,59,85,55,88,-61,-45,-71,-111,116,64,48,29,-81,-38,-94,-52,123,95,59,11,-17,-57,-74,-127,35,91,46,21,13,-66}, 68)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{-43,-48,-67,-118}, 146)) + com.pp.gossiphub.Guard.d(new byte[]{-108,-5}, 180) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{20,-79,-14,51,-112}, 52) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{22,126,17,-11,-40,-65,-105,107,82,118,30,-15,-54,-14,-124,99,70,32,10,-84,-23,-93,-121,105,73,37,0,-88,-125,-110,-128,121,79,95,49,80,-69,-7,-85,-127,103,66,58,88,-77,-35,-93,-48,70,64,57,9,-7,-60,-88,-100,110,73,43,5,-17,-126,-94,-127,-115,122,78,114}, 63));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-119,114,68,39,23,-94,-32,-92,-78,-105,115,28,115,58,-37,-44,-74,-107,126,89,60,28,-12,-55,-6,-38,36}, 169)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{-122,-126,97,74}, 196));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,72,-31,-121,-72,-66,-37,50,91,125,126,-8,-111,-2,-107,51,62,50,87,-113,15,-82,-53,52,75,108,66,-24,-127,-12,69,102,35,96,-63,-32,-71,-116,-67,-38,37,90,127,127,-9,-112,-19,-108,52,53,49,86,-89,-50,-22,-31,107,12,113,-56,-25,-128,-48,-124,36,34,-31,0,89,-70,-35,-5,-13,122,31,104,23,-80,-118,116,-109,52,8,48,72,-111,-51,-21,-20,106,15,83,7,-95,-94}, 164), com.pp.gossiphub.Guard.d(new byte[]{6,52,-51,-2,-105,-65,68,15,24,40,-34,-30,-116,-96,77,99,102,-121,4,1,-30,-86,69,70,30,26,57,-43,-1,-117,-71,67,115,17}, 86))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{-104,53,118,-73,20}, 184) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-32,-94,-116,108,92,46,11,-32}, 172) : (days + com.pp.gossiphub.Guard.d(new byte[]{-121,-126,-124,125,80}, 167))) + com.pp.gossiphub.Guard.d(new byte[]{61,20}, 29) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-20,-81,111,95,33,4,-29,-116}, 204) : com.pp.gossiphub.Guard.d(new byte[]{6,1,1,-11,-53,-94,-123,-116,55}, 38)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-67,-107,43,97,44,17}, 143)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{116,19,66,-51,-24,-17,-2,-79,117,88,63,23,-21,-46,-10,-66,113,74}, 36), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,29,71,97,101,36,-61,-28,-12,96,57,20,61,90,-92,26,-71,-34,46,86,114,107,-13,-107,-42,-112,41,53,45,75,-116,11}, 74), com.pp.gossiphub.Guard.d(new byte[]{58,-4,-41,-74,-100,98,85,111,5,-24,-43,-21,-119,102,88,46,3,-31,-123}, 118))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,47,95,120,122,60,-37,-4,-20,120,16,86,-43}, 98) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-76,-43,13,81,118,80,46,-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,-69,-35,30,-104,55,80,-71,-44,-12,-1,113,22,96,14,-85,-128,-85,-52,48,72,97,88,-27,-126,-13,66,97,6,42,62,91,-84,-37,-4,-57,-72,87,112,90,-12,-107,-20,-111,54,3,46,74,-117,-53,-17,-51,-88,71,96,77,-28,-123,-3,-127,38,5,94,122,123,-5,-100,-23,88,119,16,121,20,-75,-116,-79,-42,16,78,107,68,-21,-115,-50,72,103,0,95,4,-91,-100,-95,-58,-43,-66,93,122,93,-6,-97,-25,-105,49,42,52,84,-107,17,-80,-55,1,77,106,125,-22,-113,-32,-121,32,26,-28,3,-92,-92,-96,-8,-13,125,26,116,26,-65,-122,-73,-48,0,84,116,127,-15,-106,-48,-114,43,19,43,76,-92,-56,-32,-31,101,2,92,-62,-31,-122,-86,-66,-37,44,91,125,120,-8,-111,-2,84}, 84),
                com.pp.gossiphub.Guard.d(new byte[]{-45,-50,-84,-105,35,73,36,25,95,-19,-56,-84,-117,117,75,44,4,-74}, 135) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{119,18,-16,-62,-70,-111,116,30}, 87) : com.pp.gossiphub.Guard.d(new byte[]{114,21,-11,-39,-89,-114,105,88,100}, 82)) + com.pp.gossiphub.Guard.d(new byte[]{-100,-120,-101,111,93,119,31,-31,-108,-68,-128,49,68,46,30,-83,-19,-88,-98,96,94,38,18,-32,-124,-115,-115,118,0,93,59,17,-13,-52,-5}, 188)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-27,105,14,81,6,-93,-116,-93,-60,62,-128,95,120,120,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-28,112,8,67,13,-86,-76,-86,-49,55,71,96,72,-28,-124,-59,-127,38,0,-98,61,90,-114,-38,-1,-56,119,17,84,20,-75,-102,113,88,-50,-51,-71,-123,125,75,61,13,-89,-24,-86,-109,42}, 44), com.pp.gossiphub.Guard.d(new byte[]{-27,-96,-106,104,86,94,42,24,-68,-11,-75,-114}, 164))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,100,-32,-72,-77,-67,-38,52,90,127,70,-9,-112,-64,-108,52,63,49,86,-112,-50,-21,-45,107,12,100,8,-96,-95,-91,-62,28,-126,33,70,70,-2,-101,-58,-101,61,52,56,81,-115,-43,-13,-12,-68,-97,-2}, 163), com.pp.gossiphub.Guard.d(new byte[]{28,31,-17,-45,-81,-103,99,95,59,19,-77,-7,-76,-119,33,0,99}, 93)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-98,-48,-23,-8,109,10,99,10,-81,-105,103,-122,35,33,35,69,-116,-64,-103,-15,-99,58,5,58,95,-115,-41,-15,-8,116,21,77,17,-74,-112,-82,-53,33,75,109,110,-24,-127,-39,69,100,5,87,1,-90,-81,-34,-6,-3,123,28,113,-40,63,119,54,0,-6,-60,-80,-124,106,14,3,3,-4,-125}, 211), com.pp.gossiphub.Guard.d(new byte[]{-36,-33,-81,-109,111,89,35,19,-75,-6,-68,-123}, 157))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{-21,-86,-100,110,80,36,16,-22,-51,-81,-64,-103,127,84,48,30,-2,-105,-8,-89,122,80,53,0,-9,-111,-77,-128,126,84,108,0,-17,-48,-24,-122,104,65,100,2,-31,-43,-87,-87,-97,105,89,123,23,-8,-42,-94,-105,121,88,42,92}, 170));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,62,83,116,65,-16,-120,-55,77,108,13,79,9,-81,-86,-90,-61,43,67,100,95,-32,-71,-85,-67,-37,22,90,127,103,-9,-112,-22,-108,53,31,49,87,-120,-50,-21,-13,-85,74,111,125,-25,-128,-11,-124,37,14,33,71,116,62,21,31,23,-11,-54,-67,-34}, 86), com.pp.gossiphub.Guard.d(new byte[]{119,63,29,-30,-43}, 52)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-34,117,18,123,-33,-15,-106,-1,-114,42,45,43,76,-106,8,-89,-64,36,68,101,93,-31,-122,-110,-66,-37,34,91,124,126,-8,-111,-18,85,116,21,69,17,-74,-111,-82,-53,11,75,108,72}, 56), com.pp.gossiphub.Guard.d(new byte[]{24,58,-38,-98,-128,-66,95,123,110,41,-55,-3,-125,-86,77,7,11,42,-64,-26}, 86))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-94,-55,-18,-49,-85,69,98,83,-30,-122,-63,-65,-40,2,-100,59,92,-78,-40,-16,-3,117,18,123,18,-74,-73,111,-114,43,57,43,77,-119,-56,-31,-53,101,2,125,2,-89,-116,-33,-7,-6,-68,91,124,85,-8,-112,-37,-107,50,28,50,87,-68,-49,-24,-44,108,13,116,9,-82,-105,102,-123,34,54,34,71,-80,-1,-104,-15,-100,60,61,57,94,-65,9}, 204), com.pp.gossiphub.Guard.d(new byte[]{124,60,5,-79,-60,-96,-50,88,95,46,74,-26,-58,-25,-88,106,74,110,48,-18,-49,-53,-2,-83,116,84,52,28,-21}, 52)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{52,85,-99,-47,-10,-24,-82,77,106,64,-22,-114,-61,-121,32,13,36,68,-123,1,18,48,17,-23,-100,59,92,-77,-40,-15,-56,117,18,64,18,-74,-81,-81,-56,51,-116,43,76,-90,-56,-31,-40,101,3,92,2,-89,-120,-33,-8,-62,124,30,126,-39,-8,-111,-14,-107,50,31,50,86,-105,15,-82,-53,10,75,108,67,-24,-127,-18,-123,34,28,-30,1,-90,-112,-34,-5,-5,-69,90,127,125,-9,-111,-40,-108,53,29,49,86,-79,-50,-21,-58,107,13,78,-56,-25,-128,-3,-124,37,14,-31,0,89,-119,-35,-5,-4,122,31,118,-37,54,-43,-14,-39,114,22,93,15,-88,-99,-84,-51,52,73,110,96,-26,-125,-4,67,98,7,83,-1,30,-69,-85,-69,-36,39,88,113,113,-11,-110,-14,82,113,22,99,14,-86,-95,-85,-52,57,72,97,88,-27,-126,-54,-126,39,60,-97,62,91,-119,-37,-4,-55,120,17,114,21,-77,-76,114,-111,54,5,46,75,-78,-53,-20,-39,104,1,106,5,-93,-92,-94,-57,40,127,27,121,-10,17}, 212)
                        + com.pp.gossiphub.Guard.d(new byte[]{-111,54,7,46,75,-92,6,-86,-49,56,71,97,100,-28,-123,-35,65,96,57,21,61,91,-112,-38,-1,-48,119,17,82,-44,-13,-108,-58,-112,40,41,45,74,-91,10,-87,-50,62,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,53,-39,-2,-16,118,19,124,19,-76,-83,-80,-56,9,77,106,126,-22,-114,-59,-121,32,58,-28,3,-92,-69,-96,-7,-64,125,26,105,26,-66,-71,119,-106,51,33,51,84,-95,-48,-23,-54,109,11,76,-54,-23,-114,-17,-122,35,27,35,68,-101,-64,-104,-39,-99,58,11,-6,-81,72,95,57,27,-15,-12,-77,-106,113,15,-82,-53,33,75,108,87,-24,-127,-10,-123,35,46,34,71,-102,-1,-103,-36,-100,60,37,57,94,-87,-42,-13,-58,-77,82,119,117,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-50,99,5,70,-64,-83,113,82,40,91,122,31,93,23,-80,-99,116,-109,52,36,48,73,-66,-51,-21,-20,-86,-7,-104,-57,74,109,20,67,98,7,108,63,89,-112,-36,-3,-43,121,30,123,22,-77,-115,-77,-44,47,80,105,94,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41,-102}, 113),
                com.pp.gossiphub.Guard.d(new byte[]{-55,-55,-27,-128,106,80,36,3,11,-66,-17,-77,-108,110,25,60,18,-30,-48,-73,-121,119,85,112,0,-32,-115,-72,-125,99,90,104,23,-18,-54,-86,-122,44,1,25,48,11,-67,-33,-70,-108,57,94,37,19,-16,-40,-86,-46,115,66,32,25,-2,-55,-21,-117,101,68,103,1,-28,-55,-90,-111,45,0,79,44,20,-1,-46,-76,-98,52,23,55,27,-16,-109,-95,-108,100,90,62,77,-21,-34,-93,-115,109,84,102,13,-31,-47,-89,-49,10,21}, 135)
                        + com.pp.gossiphub.Guard.d(new byte[]{-44,-16,-98,-81,-119,117,26,53,17,-31,-45,-11,-109,114,95,52,80,-26,-64,-89,-119,104,94,32,7,-23,-122,-86,-118,35,67,97,46,16,-16,-112,-114,-108,117,77,120,19,-13,-61,-67,-112,119,29,112,6,-32,-34,-72,-118,102,69,104,8,-13,-41,-28,-111,103,66,47,50,19,-8,-46,-65,-97,125,24,1,38,-3,-37,-67,-105,86,81,40,15,-83,-38,-94,-104,125,93,38,10,-91,-63,-83,-108,104,82,80,48,16,-7,-43,-82,-39,111,94,34,29,-76,-31,-67,-98,100,15,43,3,-19,-55,-90,-116,108,29}, 128)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{46,-57,-34,-70,-102,118,117,48,23,-18,-114,-98,-119,127,95,57,72,-64,-45,-84,-128,102}, 120)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-27,-40,-65,-102,122,18,104,73,-15,-118,-82,-121,46,80,79,42,8,-2,-34,-75,-97,123,24,103,68}, 141));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{102,46,23,17,-14,-46,-67,-97,58,111,49,5,-30,-64,-75,-97,50,117,53,25,-25,-50,-87,-53,34,127,24,15,-23,-53,-95,-92,99,70,33,118}, 34)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{126,65,32,3,-31,-117,-1,-64,122,3,33,14,-91,-54,-25,-45,50,18,125,86,-79,-109,-13,-18,-57,50,14,111}, 22));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-50,97,6,23,62,90,-111,-37,-4,-34,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92}, 36), com.pp.gossiphub.Guard.d(new byte[]{111,39,5,-6,-51}, 44)));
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
