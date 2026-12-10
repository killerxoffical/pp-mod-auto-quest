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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{71,-95,-107,-112,-106,113,17,98,95,-68,-101}, 119));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-77,-107,-31,-92,-102,125,29,110,75,-88,-113}, 131));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{27,59,-35,-97,-125,-65,64,122}, 85).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-8,-102,-70,62,96,30,63,-37}, 182) : com.pp.gossiphub.Guard.d(new byte[]{-54,-8,-103,-95}, 152);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{-89,-127,-11,-80,118,81,113,66,-65,-100,-5}, 151);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{8,-31,-34,-65,-126,122,65,41,21,-28,-54,-74}, 111);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{109,38,27,-12,-49,-75,-60,75,67,51,2,16,-20}, 42);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-48,-67,-100,62,66,43,31,-21,-50,-83,-120,101,66,53,75,-29,-52,-79,-110,105,111,86,60,14,-7,-43,-85}, 179);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{23,54,-91,-24,-117,-78,33,-62,-65,-4,93,-35,-40,-82,-112,110,82,118,56,-5,-41,-14,-95,113,65,43,1}, 71);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{72,118,23,35}, 26);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{2,124,65}, 51);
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{27,2,-27,-48,-74,-118,118,88,96,9,27,-17,-43,-67,-109,122,89,35,31,-6,-38}, 72))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-125,-101,117,81,62,20,-80,-37,-95,-51,122,78,56,0,-18,-34,-26,-124,116,83,98,8,-18,-21,-37,-70,-114,114,78,32,86,-73,-26,-71,-111,114,65,52,80,-21,-63,-70,-126,103,69,40,12,-89,-57,-85,-128,35,75,47,19,11,-1,-47,-80,-37,110,81,61,87,-7,-45,-78,-102,113,88,49,3,-82,-3,-100,-53,70,97,24,71,-57,-11,-113,-51}, 214))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{4,24,22,-22}, 65), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-40,113,23,66,14,-85,-100,-85,-52,54,72,97,75,-27,-126,-4,-126,39,41,-97,62,91,-78,-37,-3,-14,120,17,119,-43,-12,-107,-56,-111,54,17,46,75,-66,-53,-19,-24,-88,69,70,113,36,-61,-28,-10,96,56,57,61,90,-75,26,-71,-34,4,-106,53,82,-85,-46,-10,-9,111,8,82,12,-83,-84,-87,-50,45,-122,37,66,-108,-62,-25,-34,-97,56,58,60,93,-69,25,-72,-47,48,85,115,116,-14,-105,-58,-113,41,44,44,77,-94}, 52),
                com.pp.gossiphub.Guard.d(new byte[]{22,23,-31,-43,-85,-124,119,63,115,50,24,-2,-102,59,120,-125,22,23,6,-4,-59,-94,-107,47,73,44,1,-18,-39,-27,-56,119,84,44,7,-26,-47,-31,-58,-33,80,82,50,86,-56,-42,-73,-125,54,70,49,7,-25,-63,-16,-120,123,68,40,14,-7}, 70))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-111,-80,-33,82,117,12}, 193));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-66,-21}, 158) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-120,-113,96,73,107,40,-26,-57,-76,-110,96,86,99,49,-12,-55,-53,-69}, 207));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-108,-11,92,112,9,111,13,-86,-108,-86,-49,37,71,96,91,-28,-123,-59,-127,38,39,-98,61,90,-93,-38,-2,-7,119,16,101,20,-75,-89,-79,-41,2,78,107,91,-21,-116,-10,-120,33,2}, 20), com.pp.gossiphub.Guard.d(new byte[]{20,105,39,-57,-9,-119,-100,-69,61,111,30,57,-52,-22,-110,-78}, 37))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-116,-122,96,74,44,23,-21}, 201) : com.pp.gossiphub.Guard.d(new byte[]{127,24,113,28,-67,-124,-71,-34,21,86,115,70,-13,-108,-17}, 159)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{77,41}, 40) : com.pp.gossiphub.Guard.d(new byte[]{82,33}, 48);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{82,34,1,-49,-61,-81,-125,107}, 51), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-125,-46,93,120,31}, 180));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{43,78}, 93));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,23,36,69,-107,-63,-26,-40,-98,59,20,-5,26,-65,-83,-73,-48,37,84,116,115,-15,-106,-25,78,109,10,78,10,-81,-115,-89,-64,41,68,101,92,33,-64,-103,-10,-99,58,31,58,94,-103,-41,-16,-35,-76,83,116,116,-16,-120,-61,-115,42,4,42,79,-74,-57,-32,-16,100,5,124,1,-90,-106,-34,-5,-44,123,29,84,24,-79,-87,117,-108,53,36,49,87,-114,-50,-21,-34,107,13,72,8,-95,-114}, 103), com.pp.gossiphub.Guard.d(new byte[]{109,52,27,-11,-102,-80,-106,55,89,39,84,-16,-64,-76,-111,123,75,109,13,-85,-60,-84,-97,39,71,38,7,-20,-41,-81,-108}, 62)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{115,21,118,-48,-17,-120,-20,-116,45,21,41,78,-86,-58,-29,-38,99,4,70,0,89,-90}, 147), com.pp.gossiphub.Guard.d(new byte[]{39,21,16,54,-60,-8,-109,-86}, 22)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,19,32,121,105,-3,-102,-36,-102,63,16}, 99), com.pp.gossiphub.Guard.d(new byte[]{-47,-56,-89,-79,-34,84,82}, 130)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,99,10,-81,-116,-89,-63,4,68,101,74,33,-64,-103,-37,-99,59,54,58,95,-73,-41,-16,-53,116,21,71,17,-74,-111,-82,-53,5,75,108,65,-24,-128,-53,-123,34,60}, 141), com.pp.gossiphub.Guard.d(new byte[]{53,-25,-47,-78,-122,116,16,14,13,-18,-61,-66,-124,125}, 118)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-55,-114,43,6,43,76,-95,-56,-31,-40,101,2,115,-62,-31,-122,-105,-66,-37,34,91,124,87}, 17), com.pp.gossiphub.Guard.d(new byte[]{-112,-102,97,65,60,14,-9,-115,-126,-118,103,76}, 212)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{44,70,-32,-120,-27,-91,111,71,57}, 73));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,60,58,95,-74,-41,-15,-14,116,21,85,17,-74,-99}, 125), com.pp.gossiphub.Guard.d(new byte[]{-14,-69,-108,125,95,114,48,-12,-53,-68,-120,127,88}, 183)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{87,57,26,-13,-11,-77,-98,115,88,60,65,-19,-62,-95}, 57));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-62,103,0,123,4,-91,-102,-95,-58,-20,126,26,67,27,-68,-121,-72,-47,38,85,115,126,-14,-105,-15}, 42), com.pp.gossiphub.Guard.d(new byte[]{-47,-63,-52,-83,-118,115,73,62}, 129)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-46,-49,-52,111,44,105,8,-119,-118,-91,-26,39,70,67,64,-29,-96,-99,-68,-3,62,89,90,91}, 48));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,124,21,-78,-115,-78,-41,40,79,104,126,-20,-116,-43,-119,46,25,38,67,-76,-61,-27,-20,96,57,31,-3,28,-67,-110,-71,-34,40,86,115,66,-13,-107,-36,-112,41,52,45,74,-76,-54,-17,-52,-89,70,99,113,-29,-124,-15,-128,-40,31,93,122,83}, 152), com.pp.gossiphub.Guard.d(new byte[]{-64,-51,-81,-122,-106,108,80,124,43,-5,-54,-85,-128,121,71,48}, 131)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{70,67,64,-29,-96,-99,-68,-3,62,89,90,91,-6,-73,-12,-105,20,17,48,113,-78,-51,-50,-49}, 164));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,26,94,122,113,-5,-100,-10,-104,49,8,53,82,-122,-46,-9,-50,111,8,68,12,-83,-126,-87,-49,10,70,99,123,35,-62,-25,-60,-97,57,53,60,93,-86,-39,-2,-56,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94,9,-86,-31,20}, 97), com.pp.gossiphub.Guard.d(new byte[]{103,49,7,-32,-44,-38,-2,-68,127,88,53,12,-10,-61,-10,-45,52,127,61,18,-5,-113,-118,-120,122,66,41,12,-88,69,64,119}, 36))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-96,-47,-10,-8,110,11,75,11,-84,-127,104,-121,32,48,36,69,-78,-63,-25,-34,-98,59,20,-5,24,-97,-86}, 212), com.pp.gossiphub.Guard.d(new byte[]{-99,-124,107,69,106,32,-26,-121,36,99,-106}, 206))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,30,37,66,-93,-62,-25,-33,-97,56,40,-4,27,-68,-66,-72,-47,56,85,115,116,-14,-105,-41,-113,40,31,-20,11,-84,-90,-88,-63,42,69,98,97,34,-63,-26,-11,-98,59,2,59,92,-95,-40,-15,-27,117,19,76,18,-73,-114,-81,-56,61,76,108,103,-23,-114,-26,70,101,2,101,2,-89,-97,-33,-8,-43}, 104), com.pp.gossiphub.Guard.d(new byte[]{-127,-100,106,79,62,9,-85,-49,-89,-100,98,84,101,5,-93,-44,-96,-116,-106,122,29,57,22,-5,-48,-76,-41,119,91,48,83,-30,-48,-93,-100,121,66,62,15,-92}, 209))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-88,-63,-26,-31,-98,59,4,59,92,-118,-40,-16,-23,117,18,109,18,-73,-128,-81,-55,0,76,109,75,41,-56,-31,-13,101,2,109,2,-89,-118,-33,-8,-24,124,28,87,25,-66,-128,-74,-46,19,-109,50,86,-68,15,-82,-53,9,75,108,124,-24,-128,-53,-123,34,20,34,71,-80,-1,-103,-38,-100,61,10,-7,24,-79,-113,-75,-46,55,82,118,119,47,-50,-21,-43,107,12,101,8,-96,-95}, 196), com.pp.gossiphub.Guard.d(new byte[]{16,62,13,-18,-53,-76,-120,125,24,58,3,-26,-64,-13,-112,116,16,46,26,-83,-64,-82,-117,122,92,103,80,-91,-57,-85,-125,115,65,92,42,24,-18,-56,-12}, 64))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-86,-1,-104,-29,-100,61,2,57,94,-124,-42,-14,-21,115,20,111,16,-87,-98,-83,-53,6,74,111,73,39,-58,-29,-62,99,5,64,0,89,-127,-35,-5,-16,-70,89,126,89,-10,-110,-45,-109,52,3,48,72,-119,-51,-22,-61,106,15,119}, 194), com.pp.gossiphub.Guard.d(new byte[]{45,-3,-56,-87,-114,119,69,50,6,-76,-41,-67,-47,126,64,58,77,-31,-54,-66,-118,96,9}, 125))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,26,94,122,113,-5,-100,-10,-104,49,8,53,82,-122,-46,-9,-50,111,8,68,12,-83,-126,-87,-49,10,70,99,123,35,-62,-25,-60,-97,57,53,60,93,-86,-39,-2,-56,-74,85,114,74,-14,-105,-54,-113,41,32,44,77,-111,-55,-17,-32,-88,-117,-22}, 97), com.pp.gossiphub.Guard.d(new byte[]{93,79,57,26,-18,-48,-74,-112,54,84,55,16,-3,-60,-66,-101,32,3,98}, 30))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-17,-100,61,45,57,94,-112,-42,-13,-36,-77,82,119,73,-17,-120,-41,-116,44,39,41,78,-100,-58,-30,-29,-83,-116,-17}, 31), com.pp.gossiphub.Guard.d(new byte[]{63,-30,-51,-89,-127,105,65,101,13,-19,-116,-17,-50}, 108)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-76,-98,116,77,49,20,-9,-63,-67,-100,124,17,54,14,-25,-63,-87,-113}, 127) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{56,81,-109,-43,-13,-2,114,23,127,15,-88,-109,-84,-51,32,-119,40,65,-96,-59,-29,-28,98,7,86,63,89,-100,-36,-3,-46,-71,-105,-9,22,-77,-98,-77,-43,28,80,105,94,-19,-118,-12,-118,47,5,39,64,-70,-60,-27,-21,-95,-120,95,120,79,-4,-99,-51,-103,62,48,54,83,-68,19,-78,-41,11,79,104,83,-20,-116,-42,-119,46,25,38,67,-125,10}, 216),
                com.pp.gossiphub.Guard.d(new byte[]{-120,-123,115,67,61,22,-27,-111,-111,-97,126,13,-82,-21,40,-119,-118,-107,105,82,55,6,-94,-26,-95,-78,-101,110,28,125,90,-34,-51,-66,-110,112,71,115,90,-33,-33,-17,-94,98,75,34,4,-96}, 216))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-110,55,24,47,72,-91,1,-85,-52,57,72,96,103,-27,-126,-36,66,97,6,19,62,91,-94,27,-70,-33,48,87,112,81,-12,-108,-45,-111,54,7,-18,13,-86,-84,-86,-49,1,71,96,121,-28,-123,-4,-127,38,47,-98,61,90,-94,-38,-1,-54,119,17,82,-44,52,98,35,21,-7,-57,-88,-101,43,107,57,24,-96,-122,37,66,-91,-62,-25,-33,-97,57,34,60,92,-99,25,-72,-47,1,85,115,116,-14,-105,-2,79,110,11,126,11,-84,-106,-88,-63,62,69,99,110,-30,-121,-33,127,-98,59,47,-5,-84,73,80,56,24,-16,-13,-78,-107,112,16,-81,-56,53,76,108,109,-23,-114,-40,-122,35,34,35,68,-85,0,-33,-8,-22,124,29,100,25,-66,-80,-74,-45,53,-109,50,87,-74,-49,-23,-22,108,13,92,9,-82,-125,-90,-62,3,-125,34,71,-86,-1,-104,-29,-100,61,10,57,94,-69,-42,-14,-13,115,20,121,16,-86,-118}, 114),
                com.pp.gossiphub.Guard.d(new byte[]{13,13,-17,-115,-51,-79,-110,104,27,53,11,-72,-39,-77,-126,52,69,59,2,-7,-37,-95,-97,51,11,30,8,-8,-121,-31,-75,118,70,52,8,-27,-24,-98,-100,-116,107,29,121,25,-11,-39,-93,-111,51,70,62,80,-22,-42,-67,-128,100,88,44,72,-32,-57,-88,-127,112,14,97,16,13,-9,-34,-71,-120,58,31,120,4,-13,-63,-95,-125,50,86,37,6,-22,-56,-65,-53,108,64,58,20,-14,-117}, 67)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{100,5,104,1,-89,-110,-34,-5,-52,123,28,125,24,-79,-119,-75,-46,12,82,119,79,47,-50,-21,-23,107,13,68,8,-95,-119,-91,-62,61,66,103,117,31,-72,-125,-68,-35,19,89,126,95,-10,-110,-39,-109,52,46,-16,15,-87,-118,-84,-51,21,73,110,88,38,-59,-30,-62,98,7,127,63,88,-80,-36,-3,-60,121,30,80,22,-77,-116,-77,-43,22,-112,47,72,-65,-52,-19,-1,-87,72,97,67,-27,-126,-3,-126,39,53,95,120,81,-4,-100,-35,89,122,55,66,-43,-12,-107,-41,-111,54,7,46,74,-127,-53,-20,-58,-88,71,96,78,-28,-124,-55,-127,38,55,94,122,123,59,-38,-1,-54,119,16,66,20,-75,-75,-79,-42,39,-114,45,74,-98,-54,-17,-40,103,0,119,4,-92,-91,97,-128,-39,50,93,123,118,-6,-97,-22,-105,48,32,-12,19,-76,-120,-80,-55,34,77,107,108,-22,-116,-20}, 132),
                com.pp.gossiphub.Guard.d(new byte[]{86,83,50,24,-81,-49,-82,-113,100,95,39,28,-89,-49,-74,-60,112,86,51,9,28,-22,-47,-91,-37,118,86,59,28,-13,-47,-12,-121,125,17,97,79,-22,-56,-70,-126,105,76,102,71,-53,-48,-88,-105,107,12,36,58,8,-12,-33,-66,-38,117,87,48,31,-5,-108,-70,-127,49,82,35,1,-18,-57,-82,-114,39}, 19))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,107,24,-79,-95,-75,-46,20,82,119,88,47,-50,-21,-44,107,12,98,8,-95,-108,127,68}, 155), com.pp.gossiphub.Guard.d(new byte[]{-21,-66,-111,123,81,55,82,-8,-34,-11,-50}, 184)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{112,111,126,49,-44,-21}, 32));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{54,99}, 22) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{95,86,59,16,-76,-9,-77,-126,120,77,33,12,-2,-49}, 24));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-101,-65,83,118,31,58,-36,-10}, 216)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-3,-74,-106,121,67,63,27,-13,-109,-106,-104,99,95,34,12,-11}, 187), com.pp.gossiphub.Guard.d(new byte[]{126,52,30,-7,-46,-79,-103,113,27,122,93}, 61));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-103,102,64,115,55,-1,-41,-90,-128,104}, 184), com.pp.gossiphub.Guard.d(new byte[]{-23,-67,-117,58,122,48,18,-11,-34}, 189));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,7,65,103,82,30,-69,-109,-69,-36,39,88,113,99,-11,-109,-34,-110,55,47,47,72,-78,-52,-19,-57,-87,72,97,113,-27,-125,-60,-126,39,14,95,120,69}, 68), com.pp.gossiphub.Guard.d(new byte[]{-107,-112,125,74,110,33,-27,-56,-81,-121,123,66,53}, 210)), com.pp.gossiphub.Guard.d(new byte[]{-101,-22,-88,107,83,47,19,-31}, 171));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-38,-71,-101,100,18,23,28,-32,-49,-71,-123,101,77,105,44,-18,-43,-75,-120,98,91}, 151));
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
                tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,76,-5,-99,-40,-104,49,41,-11,20,-75,-88,-79,-41,8,78,107,121}, 190), com.pp.gossiphub.Guard.d(new byte[]{111,51,20,-18,-103,-101,-97,115,86,63}, 61)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-41,122,30,89,23,-80,-115,-76,-44,31,81,118,112,46,-51,-22,-18,106,14,69,7,-96,-118,-92,-59,60,65,102,74,30,-70,-79,-69,-36,33,88,112,113,-11,-110,-21}, 61), com.pp.gossiphub.Guard.d(new byte[]{6,12,-19,-46,-76,-1,-65,126,95,62,9,-22}, 68)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,74,-9,-112,-21,-108,53,53,49,86,-73,-50,-22,-21,107,12,97,8,-96,-85,-91,-62,59}, 186), com.pp.gossiphub.Guard.d(new byte[]{20,30,-11,-48,-70,-128,119,66}, 88)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-23,123,29,89,-40,-9,-112,-58,84,115,20,97,16,-87,-111,-83,-54,42,74,111,87,-25,-128,-21}, 62), com.pp.gossiphub.Guard.d(new byte[]{-41,-34,-93,-118,56,17,118,39,-15,-41,-73,-108,125}, 156)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{63,-17,-59,-83,-128,116,68,41,67,-86,-31,-126,-77,-97,126,87,54,21,-9,-35,-82,-61,33,29}, 107), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,102,6,-93,-118,-93,-60,62,64,25,118,-35,-4,-99,-49,-103,62,31,54,82,-103,-45,-12,-18,112,9,112,13,-86,-66,-86,-50,5,71,96,122}, 21), com.pp.gossiphub.Guard.d(new byte[]{18,31,-31,-38,-84,-113,127,10,8,12,-22,-49,-85}, 81)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,127,-25,-127,-62,-124,37,12,-31,0,89,-90,-35,-6,-59,122,31,104,23,-79,-72,-76,-43,8,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,106,77,-84}, 170), com.pp.gossiphub.Guard.d(new byte[]{-16,-89,-128,114,124,86,125,27,-6,-41,-68,-117,57,24,123}, 163)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-7,-61,-71,-113}, 110));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{38,-13,-119,-124,-114,100,87,37,17,-5}, 107));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,33,35,68,-87,-64,-103,-20,-99,58,5,58,95,-97,-41,-16,-35,-76,83,116,102,-16,-120,-55,-115,42,5,-22,9,-82,-76,102,-123,34,17,34,71,-66,-1,-104,-38,-100,61,2,57,95,-112,-42,-13,-36,115,21,92,16,-87,-106,109,-116,45,18,41,78,-72,-58,-29,-3,99,5,76,0,89,-117,29,-68,-35,15,89,126,71,-10,-110,-43,-109,52,25}, 102), com.pp.gossiphub.Guard.d(new byte[]{-28,-81,-101,119,19,29,31,-4,-58,-96,-120,44,108,43,4,-19,-44,-26,-61,36,111,43,2,-27,-15,-51,-72}, 183)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,52,91,124,93,-8,-112,-41,-107,50,27,-14,17,-74,-72,-82,-54,11,75,108,71,36,7,-90,-61,46,67,101,108,-32,-71,-114,-67,-38,37,90,127,127,-9,-112,-19,84,115,20,66,-48,-17,-120,-1,-116,45,20,41,78,-128,-58,-29,-36,99,5,70,0,89,-74,-35,-5,-10,122,31,96,-41,-10,-109,-20,-109,53,60,48,73,-111,-51,-21,-26,106,15,103,7,-96,-101,-92,-59,29,65,102,97,30,-69,-124,123,-102,63,8,55,80,-86,-44,-11,-39,113,23,66,14,-85,-100,-85,-51,14,72,97,80,37,-60,-27,-9,97,6,15,62,91,-72,-37,-3,-2,-72,87,112,106,-12,-108,-33,-111,54,0,46,75,-78,-53,-20,-61,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84}, 94), com.pp.gossiphub.Guard.d(new byte[]{-116,-106,102,21,32,28,-78,-61,-75,-119,124,72,63,3,-86,-50,-87,-118,99,86,104,67,-14,-45,-87,-68,-101,110,28,125,90,-21,-35,-74,-102,97,93,62,23,-79,-36,-90,-115,104,66,56,15}, 216)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{29,52,-62,-24}, 78));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,21,79,105,96,-20,-115,-27,-119,46,25,38,67,-82,3,-94,-57,56,127,25,90,28,-67,-91,-71,-34,40,86,115,118,-13,-108,-23}, 82), com.pp.gossiphub.Guard.d(new byte[]{-51,-5,-102,-55,91,98,18,49,-51,-19,-123,-78}, 140)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-12,-104,49,8,53,82,-92,-46,-9,-50,-81,-127,-19,-96,106,68,46,29,-26,-63,-96}, 27), com.pp.gossiphub.Guard.d(new byte[]{-61,-49,-93,-117,126,75,46,13,-89,-119,-27,4,-91,-113,-95,-58,-63,126,27,107,27,-68,-121}, 143))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{106,15,100,7,-96,-101,-92,-59,0,65,102,109,30,-69,-126,123,-104,31,42,-9,-77,123,83,63,27,-30,-40}, 138) : com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-83,-123,97,84,46,69,102,37,80,-63,-32,-71,-110,-67,-38,37,90,127,122,-9,-112,-25,-108,53,12}, 140));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{0,-22}, 101) : com.pp.gossiphub.Guard.d(new byte[]{34,49}, 64);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{76,60,27,-43,-59,-87,-119,97}, 45), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-59,-47}, 160).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{-103,-98,97,83,37,13,-31,-57,-30,-107,111,63,123,51,27,-9,-45,-86,-112}, 202) : com.pp.gossiphub.Guard.d(new byte[]{67,100,77,-32,-71,-128,-67,-38,25,90,127,74,-9,-112,-21,84,115,20,124,16,-87,-112,-83,-54,60,74,111,86,39,-58,-29,-2,99,4,127,0,89,-84,-35,-5,-6,-70,89,126,78,-10,-110,-53,-109,53,54,48,73,-107,-51,-21,-20}, 163)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-95,-52,-19,-44,105,14,69,6,-93,-106,-93,-60,63,-128,95,120,110,60,-37,-4,-2,120,17,84,21,-78,-125,-78,-42,23,79,104,113,-20,-115,-11,73,104,1,105,5,-93,-92,-94,-57,21,127,25,86,28,-67,-110,-71,-33,28,-106,53,82,-85,-46,-9,-34,111,9,82,-52,-21,-116,-29,-120,33,22,37,66,-68,-62,-25,-52,-97,56,13,60,92,-105,-39,-2,-45,118,19,124,-45,-14,-105,-59,-113,40,29,44,77,-82,-55,-17,-32,-90,69,98,73,-30,-121,-2,-65,-40,45,92,125,86,-7,-97,-48,-106,51,28,51,87,-75}, 207), com.pp.gossiphub.Guard.d(new byte[]{32,-27,-40,-92,-116,102,13,46,14,-2,-34,-83,-126,104,5,1,13,-27,-51,-87,-84,-106,61,26,123,56,-8,-42,-80,-102,116,20,50,28,-24,-60,-90,-125,104,2}, 115)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{24,29,-3,-37,-68,-103,117,75,109,-116,45,63,41,78,-73,-58,-29,-42,99,5,70,-64,31,-72,-113,-68,-36,17,89,126,96,-10,-110,-33,83,114,23,105,15,-88,-109,-84,-51,13,73,110,70,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46}, 85), com.pp.gossiphub.Guard.d(new byte[]{8,54,26,-8,-100,-99,-106,118,89,35,31,-5,-45,-13,-66,126,87,32,78,-30,-62,-21,-89,96,70,46,11,-20,-34,-90}, 64))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{89,61,13,-26,-54,-79,-116,92,74,40,4,26,-63,-33,-87,-103,120,85,61}, 42), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{55,23,-25,-64,-84,-85,-106,66,84,50,30,-4,-25,-75,-125,119,86,63,23}, 68), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{80,94,50,16,-76,-4,-100,-48,48,98,39,3,-27,-58,-93,-109,109,7,-90,-61,17,67,100,81,-32,-72,-71,125,-100,61,8,57,95,-100,-42,-13,-29,115,21,90,16,-87,-98,109,-116,45,54,41,78,-71,-58,-30,-5,99,4,86,0,89,-96,-35,-5,-28,-70,89,127,93,59,-43,-13,-40,-78,81,118,67,-18,-117,-14,-117,44,25,-24,7,-96,-70,-92,-60,15,65,102,112,30,-69,-126,-69,-36,51,-104,55,80,-128,-44,-11,-62,113,22,125,14,-86,-85,107,-118,47,3,39,64,-70,-60,-27,-46,97,7,56,-2,29,-70,-67,-70,-33,32,87,112,89,-12,-108,-43}, 24), com.pp.gossiphub.Guard.d(new byte[]{-100,-102,118,84,112,32,-64,-116,-20,-65,107,89,104,15,-17,-63,-96,-122,108,1,34,42,28,-1,-48,-66,-38,120,74,50,23,-75,-128,-2,-57,105,16,59,1,-83,-34,-82,-103,125,71,53,3}, 212)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,-98,114,80,116,60,-44,-9,-16,13,-114,-113,108,38,-29,-57,-95,-118,111,95,33,67,98,7,85,63,88,-83,-36,-3,-56,121,31,80,-42,-11,-110,-8,-110,54,61,47,72,-65,-52,-20,-31,105,14,88,6,-93,-101,-93,-60,3,-128,95,120,79,-4,-100,-47,-103,62,32,54,82,-97,19,-78,-41,54,79,105,106,-20,-115,-36,-119,46,25,38,67,-88,-61,-27,-26}, 216), com.pp.gossiphub.Guard.d(new byte[]{-39,-39,-85,-117,45,99,13,44,-87,74,71,68,37,98,47,13,-32,-44,-42,-80,-102,60,89,47,27,-6,-37,-77,-43,103,71,51,8,-29,-113,-72,-124,127,66,40,5,-19}, 145))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{119,25,86,117,18,118,18,-73,-114,-81,-56,24,76,109,88,-23,-113,-64,70,101,2,105,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-97,-74,-46,19,83,116,67,-16,-120,-55,77,-63,-62,-92,-128,101,78,60,0,-92,67,100,123,-32,-71,-128,-67,-38,49,90,127,74,-9,-111,-46,84,115,20,99,16,-88,-91,-83,-54,28,74,110,99,39,-58,-29,-36,99,5,76,0,89,-117,-35,-5,-10,122,31,104,23,-80,-118,-76,-43,58,-111,48,73,-85,-51,-21,-20,106,15,93,7,-95,-94,100,-125,36,19,32,120,127,-3,-102,-50,-102,63,7,55,81,-118,-44,-12,-11,-79,80,105,65,-19,-118,-11,-118,47,4,39,65,-126,4,-95,-30,21,-128,95,120,79,-4,-100,-47,-103,62,32,54,82,-97,-45,-12,-63,-80,79,104,113,-20,-115,-12,-119,47,56,38,67,-109,-61,-28,-33,96,56,33,-3,28,-67,-112,-71,-34,39,86,115,94,-13,-108,-31,80,111,9,103,-63,-21,-115,-30,72,103,0,105,4,-91,-100,-95,-58,-49,-66,93,122,100,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-59,-82,77,106,126,-22,-113,-8,-121,32,23,36,68,-123,1,-96,-7,-44,125,27,86,26,-65,-105,-73,-48,43,84,117,90,-15,-105,-56,-114,43,30,-21,10,-81,-82,-89,-64,41,68,101,92,-31,-122,-113,126,-99,58,45,58,94,-103,-41,-16,-57,116,20,85,-47,-16,-119,-31,-115,42,21,42,79,-92,-57,-31,-30,-91}, 56),
                com.pp.gossiphub.Guard.d(new byte[]{-125,-101,119,95,112,32,-64,-127,-20,-90,99,71,33,10,-17,-33,-95,-61,97,78,45,47,18,-8,-56,-66,-106,96,24,63,31,-15,-47,-96,-46,101,88,42,78,-17,-39,-87,-120,101,77,103,15,-26,-53,-83,-62,-29,-96,-85,126,12,-23,-46,-71,-110,116,78,118,1,-11,-61,-14,-123,120,78,58,77,-1,-37,-91,-99,40,19,107,80,-92,-41,-85,-116,101,108,30,41,19,-69,-56,-68,-105,103,83,59,84,-25,-38,-76,-48,127,79,35,9,-25,-117}, 212)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,11,83,117,112,-16,-119,-4,-115,42,19,-22,9,-82,-76,102,-123,34,27,34,71,-66,-1,-104,-9,-100,60,49,57,94,-89,-42,-14,-7,115,20,78}, 86), com.pp.gossiphub.Guard.d(new byte[]{-32,-100,-67,93,99,111,72,-83,-1,-98,-70,89,103,21,50}, 180)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,68,0,88,-109,-35,-6,-44,122,31,102,23,-80,-108,-76,-43,60,81,118,80,-18,-117,-28,75,106,15,93,7,-96,-115,-92,-60,15,65,102,64,30,-69,-126,-69,-36,12,88,112,123,-11,-110,-52,82,-71,-28,-86,-126,104,75,57,11,-28,-127}, 131), com.pp.gossiphub.Guard.d(new byte[]{49,-2,-34,-69,-113,110,88,107,43,-19,-59,-82,-120,37,12,23,7,-19,-59,-40,-84,-100,113,18}, 114))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-59,118,19,106,19,-76,-74,-80,-55,54,77,107,108,-22,-113,-32,-121,33,40,36,69,-70,1,-96,-7,-19,-67,92,125,109,-7,-97,-48,-106,51,26,-13,18,-73,-100,-81,-56,50,76,109,82,-23,-113,-54,-122,35,0,35,68,-65,-64,-103,-18,-99,58,4,58,95,-68,23,-74,-45,50,83,117,118,-16,-119,-40,-115,43,42,42,79,-96}, 57), com.pp.gossiphub.Guard.d(new byte[]{-116,-110,100,78,31,18,20,-1,-34,-76,-118,125,23,18,16,-32,-46,-69,-99,99,15,104,77,-53,-54,-89,-116,123}, 195))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,103,-31,-122,-105,-66,-37,46,91,124,71,-8,-111,-47,-107,50,27,-14,17,-74,-70,-82,-54,1,75,108,70,-24,-127,-8,-123,34,60,34,71,-66,-1,-104,-17,-100,61,45,-7,24,-79,-91,117,-108,53,52,49,86,-91,-50,-21,-51,107,13,78,8,-95,-71,101,-124,37,26,33,70,64,-2,-101,-59,-101,61,52,56,81,-125}, 164), com.pp.gossiphub.Guard.d(new byte[]{-60,-49,-69,-105,51,125,63,28,-26,-64,-88,-52,72,75,61,9,-21,-55,-94,-60,37,2,20,16,27,-1,-55,-71,-120}, 151))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-59,109,11,70,10,-81,-102,-89,-63,14,68,101,125,-31,-122,-128,-66,-37,30,-101,58,95,-78,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,36,75,109,110,-24,-127,-12,69,100,5,110,1,-90,-73,-34,-6,-15,123,28,126,-40,-9,-112,-64,-108,53,2,49,87,-114,-50,-21,-60}, 48), com.pp.gossiphub.Guard.d(new byte[]{-22,-92,-120,117,64,100,34,-31,-43,-87,-87,-101,61,122,55,21,-8,-52,-66,-104,114,20,3,19,-1,-43,-93}, 169))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-64,106,14,69,7,-96,-105,-92,-60,9,65,102,64,30,-69,-125,-69,-36,27,-104,55,80,-65,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,33,72,96,97,-27,-126,-15,66,97,6,19,62,91,-76,-37,-3,-12,120,17,113,-43,-12,-107,-21,-111,55,48,46,74,-117,-53,-20,-14,104,0,65}, 45), com.pp.gossiphub.Guard.d(new byte[]{-110,-97,125,80,36,6,-32,-54,-20,-101,107,71,45,11,-90,-58,-88,-116,113,68,36}, 212)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,104,15,-87,-86,-84,-51,21,73,110,97,-26,-125,-18,67,98,7,87,63,88,-93,-36,-3,-3,121,30,118,-42,-11,-110,-64,82,113,22,90,14,-85,-126,-85,-52,54,72,97,111,-27,-126,-21,-126,39,31,95,120,98,-4,-99,-27}, 146), com.pp.gossiphub.Guard.d(new byte[]{-44,-29,-111,-79,83,2,6,53,54,-38,-8,-113,-37,60,25,27,56,-37,-8,-127,-67,91,101,9}, 135)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,-77,106,78,46,58,57,-4,-37,-70,-38,-7,-98,-17,-106,50,51,51,84,-114,-48,-23,-24,109,10,97,-54,-23,-114,-48,-122,35,26,35,68,-122,-64,-103,-1}, 196), com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-117,109,79,37,24,31,-6,-35,-5,-87,124,76,34,6,-75,-13,-90,-101,117,85}, 165))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{74,53,20,15,-19,-121,-13,-44,110,23,53,18,-71,-59,-92,-121,103,83,53,0,-24,-50,-29,-38,59}, 34)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-65,-40,48,92,125,68,-7,-98,-25,-106,50,57,51,84,-117,-48,-24,-17,109,11,84,10,-81,-106,-89,-64,55,-124,35,68,-96,-64,-103,-31,-99,58,22,58,95,-90,-41,-16,-14,116,21,106,-47,56,121,30,5,-29,-59,-81,-82,105,64,39,76}, 95), com.pp.gossiphub.Guard.d(new byte[]{-58,-58,-68,-103,121,74,38,73,-52,-62,-80,-116,103,70,98,73,-42,-49,-42,-78,-110,126,125,56,31,-10,-97}, 144))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-7,-60,-69,-98,126,22,100,69,-3,-122,-86,-125,42,71,108,86,-75,-105,-122,-21,-50,46,8,107,64,-73,-123,-30}, 145)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-17,105,14,108,6,-93,-101,-93,-60,57,64,25,97,29,-69,-92,-70,-33,38,87,112,71,52,-45,-12,-28,112,9,96,13,-86,-108,-86,-49,1,71,96,77,-28,-123,-3,-127,38,0,94,123,67,59,18,13,29,-5,-45,-78,-122,114,95,120}, 44), com.pp.gossiphub.Guard.d(new byte[]{103,35,2,-28,-119,-117,-120,107,72,49,13,-21,-43,-71,-1,-42,73,89,55,31,-2,-54,-74,-101,60}, 45))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-86,-115,111,1,117,86,-20,-103,-69,-112,59,84,61,30,-9,-61,-85,-99,96,74,51,25,-25,-50,-88,-111,108,66,33,10}, 160)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,99,-27,-126,-24,-126,39,31,95,120,69,-4,-99,-27,-103,63,40,54,83,-86,-45,-12,-61,-80,79,104,120,-20,-115,-28,-119,46,24,38,67,-115,-61,-28,-55,96,57,1,61,90,-124,-38,-1,-57,-73,86,115,99,-13,-107,-36,-112,41,30,45,75,-118,-54,-17,-62}, 168), com.pp.gossiphub.Guard.d(new byte[]{-11,-79,-108,114,27,21,31,-2,-34,-75,-100,117,95,114,50,-1,-62,-93,-104,98,66,62,16}, 191))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{-120,-116,106,79,43,68,-50,-51,-91,-123,-59,62,104,50,23,-13,-44,-79,-125,115,81,116,50,-15,-46,-75,-100,125,13,100,42,-26,-59,-24,-96,103,72,33,16,-94,-12,-82,-77,-111,126,87,62,30,-71,90,87,84,53,122,60,82,-35,-33,-88,-121,99,5,65,43,-7,-40,-3,-58,85,116,99,46,-55,-16,-97,-97,-103,113,82,52,89,-18}, 201) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{83,-78,83,80,77,46,13,14,30,-29,-59,-84,-57}, 115) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{101,-54,-56,-70,-126,105,76,104,46,-62,-97,-28}, 111) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-93,-82,-94,-57,47,127,24,99,28,-67,-81,-71,-34,41,86,115,125,-13,-108,-7,-112,40,35,45,74,-108,16,105}, 136), com.pp.gossiphub.Guard.d(new byte[]{-125,-126,99,112,75,51,8,-95,-102}, 194)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,123,-102,63,10,55,80,-128,14,115,-110,55,8,47,72,-104,-52,-20,-25,105,14,119,6,-93,-101,-93,-59,30,-128,-105,62,90,-69,27,-70,-33,57,87,112,74,-12,-107,-1,-111,54,17,46,75,-117,-53,-20,-47,-95,-83}, 45), com.pp.gossiphub.Guard.d(new byte[]{97,33,21,-21,-62,-91,-1,-78,114,95,48,64,-71,-7,-76,-126,124,66,54,82,-71,-127,-17,-86,104,90,34,9,-20,-120,-120,-120,105,93,106,104}, 37)) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-100,123,16,105,56,-41,-122,-119,-84,83,2,55}, 205) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{13,108,-119,10,11,-24,-57,68,80,45,15,-26,-127}, 45) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-67,-110,-112,98,90,49,20,-80,-26,-118,-41,44}, 183) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-24,124,29,100,25,-66,-66,-74,-45,60,83,117,124,-16,-119,-47,77,108,13,120,9,-82,-80,-90,-61,2,67,100,104,-32,-71,-95,125,-100,61,47,57,94,-89,-42,-14,-11,115,20,121}, 203), com.pp.gossiphub.Guard.d(new byte[]{-27,-89,-128,105,80,48,67,-61,-62,-93,-80,-117,115,72}, 169))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,89,-22,-113,-33,-121,32,35,36,69,-117,-63,-26,-64,94,125,26,99,26,-65,-106,-73,-47,24,84,117,88,-15,-106,-25,-114,42,33,43,76,-95,8,-89,-64,60,68,100,125,-31,-121,-72,-66,-37,7,91,125,126}, 173), com.pp.gossiphub.Guard.d(new byte[]{127,34,13,-25,-51,-93,-58,106,81,55,66,-30,-52,-38,-65,-109,112,66,116}, 44))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-36,-30,-125,-65}, 142));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-51,-30,-117,-102,-70}, 99));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-10,-100,61,5,57,94,-115,-42,-13,-54,115,20,97,16,-87,-106,-83,-54,37,74,110,106,-25,-128,-4}, 31), com.pp.gossiphub.Guard.d(new byte[]{-103,-127,109,65,57,15,-17,-51,-24,-95,99,68,48,22,-16,-60,-77}, 208))));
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
                com.pp.gossiphub.Guard.d(new byte[]{107,35,23,-25,-64,-13,-65,116,94,58}, 56), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-10,-100,60,55,57,94,-91,-42,-14,-1,115,20,78,16,-87,-111,-83,-54,9,-118,41,78,-87,-58,-30,-29,99,4,105,0,88,-97}, 31), com.pp.gossiphub.Guard.d(new byte[]{56,-15,-45,-70,-114,57,117,50,24,-32}, 126)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,35,71,97,104,-28,-123,-16,-127,39,20,94,123,99,-5,-100,-26,-104,49,52,-11,20,-75,-100,-79,-41,8,78,107,68,-21,-115,-56,72,103,0,105,4,-91,-118,-95,-57,-14,126,27,123,-37,-6,-97,-31,-105,49,42,52,84,-107,-47,-10,-12,110,10,75}, 74), com.pp.gossiphub.Guard.d(new byte[]{26,23,-11,-40,-84,-98,120,82,116,62,-9,-33,-91,-49,65,107,10}, 92))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,45,-49}, 199), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-109,-110,127,84,112,68,-82,-32,-87,-123,127}, 212), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-44,125,27,86,26,-65,-120,-73,-48,42,84,117,95,-15,-106,-16,-114,43,37,-21,10,-81,-122,-89,-63,14,68,101,67,33,-62,-65,-54,93,124,29,85,25,-66,-80,118,-107,50,36,50,86,-105,-49,-24,-61,108,13,85,9,-82,-104,102,-123,34,54,34,70,-121,-1,-104,-11,-100,61,4,-10,24,-79,-80,-75,-46,59,82,119,66,-17,-120,-40,76,107,12,92,8,-95,-106,-91,-62,61,-126,33,70,87,-2,-102,-37,-101,60,62}, 64), com.pp.gossiphub.Guard.d(new byte[]{67,64,52,6,-26,-53,-70,-52,70,69,45,13,-89,68,69,112,35,101,32,13,26,-66,-13,-77,-113,58,105,45,5,-11,-35,-75,-128,119,85}, 19))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{78,107,106,-21,-116,-29,-120,33,14,37,66,-68,2,-95,-58,-41,126,27,99,27,-68,-93,-72,-48,17,-107,52,85,-86,-47,-10,-61,-82,77,106,64,-22,-113,-9,-121,32,63,36,69,-68,-63,-26,-17,94,125,26,72,-38,-7,-98,-64,-106,51,10,51,84,-106,-48,-23,-49,-83,76,109,76,-23,-113,-64,-122,35,50,35,68,-91,-64,-104,-39,93,124,29,112,25,-66,-119,-74,-45,36,83,116,93,-16,-120,-55,-115,42,3,42,76,-84,7,-90,-61,19,67,101,102,-32,-71,-112,-67,-38,4,90,127,71,55,-42,-13,-60,115,20,111,16,-87,-122,109,-116,45,63,41,78,-73,-58,-29,-64,99,5,70,-64,31,-72,-124,-68,-35,40,89,127,112,54,-43,-14,-63,114,23,110,15,-88,-86,-84,-51,50,73,111,96,-26,-125,-20,-125,37,44,32,121,70,61,-36,-3,-17,121,30,104,22,-77,-100,-77,-43,22,-112,47,72,-104,-52,-20,-22,-87,72,97,99,-27,-125,-50,-126,39,15,95,120,67,-4,-99,-49,-103,63,58,54,83,-117,-45,-12,-50,112,9,99,13,-85,-84,-86,-49,23,-121,38,67,-111,-61,-28,-47,96,56,63,61,90,-77,0}, 174),
                com.pp.gossiphub.Guard.d(new byte[]{111,43,23,-13,-57,-94,-108,-33,127,81,48,91,-4,-36,-71,-125,99,71,49,0,-78,-105,-16,-120,123,68,40,14,-86,-53,-83,-117,105,82,106,67,-64,-44,-71,-1,-97,61,76,55,27,-9,-104,-72,-124,53,85,48,6,-8,-58,-82,-102,104,12,50,5,-4,-38,-25,-118,108,71,38,12,-14,-59,-97,-75,-104,101,27,46,22,-72,-62,-72,-103,123,80,57,81,-36,-50,-69,-125,111,67,106,79,-88,-11,-77,-117,36,65,55,21,-12,-16,-48,-82,-58}, 38)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-40,-106,51,34,51,84,-71,-48,-23,-47,-83,76,109,127,-23,-114,-8,-122,35,12,35,69,-128,-64,-103,-10,93,-76,-39,-111,-104,107,95,118,90,-76,-3,-77,-106,113,75,110,66,-84,-7,-91,-118,99,66,50,76}, 25), com.pp.gossiphub.Guard.d(new byte[]{2,42,7,-67,-14,-76,-115,57,-38,-41,-44,-75,-3,-67,-127,101,81,33,26,-83,-19,-66,-98,102,8,12,3,-4}, 64))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-45,-107,51,62,50,87,-65,-49,-24,-45,108,13,107,9,-82,-119,-90,-61,59,67,100,73,32,-1,-104,-56,-100,61,18,57,95,-102,-42,-13,-21,115,20,111,16,-87,-69,-83,-53,6,74,111,119,39,14,5,38,-17,-61,-94,-117,-110,113,83,57,2,-81,-115,-15}, 24), com.pp.gossiphub.Guard.d(new byte[]{123,56,24,-31,-43,-80,-122,49,113,43,3,-28,-62,-21,-62,73,106,43,7,-26,-49,-82,-115,111,69,70,107,73,-75}, 56))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-34,109,10,116,10,-81,-119,-89,-64,58,68,101,76,33,-64,-103,-53,-99,59,48,58,95,-71,23,121,85,116,21,96,17,-74,-111,-82,-53,11,75,108,81,-24,-128,-63,-123,34,11,34,70,-115,-1,-104,-27,92,123,28,127,24,-79,-119,-75,-46,59}, 48), com.pp.gossiphub.Guard.d(new byte[]{-25,-79,-105,119,84,61,79,-62,-60,-81,-114,100,90,45,71,-51,-64,-67}, 181))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-18,-92,-114,107,93,33,9,-31,-123,-109,-126,112,79,41,49,25,-70,-100,-12,-38,-7,-98,-5,-106,50,57,51,84,-66,-48,-23,-48,109,10,99,-54,-23,-114,-20,-122,35,27,35,68,-108,-64,-104,-45,-99,58,3,-6,25,-66,-88,-74,-46,21,83,116,67,48,7,28,2,-29,-33,-29}, 142), com.pp.gossiphub.Guard.d(new byte[]{-42,-58,-74,-51,43,104,34,12,-23,-45,-81,-117,99,3,21,0,-14,-15,-41,-77,-101,60,26,118,88,-42,-43,-74,-101,102,92,37,80,-51,-49,-93,-52,35,120,38,7,-13,-113}, 144))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-102,63,25,55,81,-110,-44,-11,-19,113,22,113,-50,-19,-118,-34,-118,46,37,39,64,-73,-60,-27,-35,97,7,32,62,91,-94,-37,-4,-55,-73,87,112,115,-12,-107,-6,-111,54,40,46,75,-92,-53,-20,-47,104,0,75,5,-94,-68,-94,-57,50,-65,94,123,105,-5,-100,-23,-104,48,49,53,82,-128,18,-79,-42,35,78,106,97,-21,-116,-26,-120,33,24,37,66,-85,2,-95,-58,-39,126,26,91,27,-68,-81,-72,-47,40,85,114,65,-14,-106,-41,79,-34,-63,-83,-110,42,110,41,10,-29,-42,-28,3,-92,-103,-96,-7,-64,125,26,92,26,-65,-112,122,-106,51,50,51,84,-104,-48,-23,-15,-83,76,109,121,41,-56,-31,-57,101,2,124,2,-89,-115,-33,-8,-61,124,29,93,25,-66,-113,121,-107,50,54,50,86,-99,-49,-24,-62,108,13,116,9,-82,-122,102,-123,34,37,34,71,-121,-1,-104,-4,-100,61,5,-7,24,-79,-122,-75,-46,44,82,119,72,-17,-119,-54,-116,45,53,-23,8,-95,-77,-91,-62,51,66,102,97,31,-72,-107,102}, 122),
                com.pp.gossiphub.Guard.d(new byte[]{-64,-50,-25,-124,100,74,99,18,-28,-46,-52,-73,-114,104,72,122,24,-2,-61,-77,-121,52,112,62,20,-15,-35,-18,-87,109,95,43,70,-38,-62,-81,-117,119,87,35,13,-20,-77,-98,-81,-103,104,95,45,88,-57,-38,-76,-115,51,117,48,29,-22,-35,-19,-115,126,94,38,69,-21,-55,-94,-115,109,2,106,64,62,-6,-99,-107,-65,58,18,120,51,-13,-61,-67,-112,119,17,25,43,-82,-59,-87,-103,111,19}, 137)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-55,97,6,0,62,91,-119,-37,-3,-12,120,17,110,-43,-12,-107,-2,-111,55,34,46,75,-93,-53,-20,-41,104,1,110,-59,43,3,-94,-57,40,127,24,121,28,-68,-69,-71,-34,63,-106,53,82,-78,-46,-9,-49,111,8,96,12,-83,-108,-87,-50,0,70,99,92,35,-62,-25,-26,-97,56,58,60,93,-69,-39,-2,-56}, 36), com.pp.gossiphub.Guard.d(new byte[]{-16,-68,-116,51,112,48,30,-81,-127,-19,-86,121,79,58,0,-89,-30,-96,-110,106,65,36,64,54,-38}, 182))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-41,110,10,65,11,-84,-121,-88,-63,56,69,98,83,-30,-122,-51,-65,-40,2,-100,59,92,-95,-40,-16,-15,117,18,126,-46,-15,-106,-29,-114,42,33,43,76,-90,-56,-31,-40,101,2,86,2,-89,-90,-33,-8,-41,-68,91,124,106,56,-41,-16,-59,116,21,109,17,-74,-105,-82,-54,1,75,108,118,-24,-128,-51,-123,34,19,-30,-55,82,112,81,41,85}, 49), com.pp.gossiphub.Guard.d(new byte[]{5,24,-11,-63,-90,-47,67,78,56,8,-84,-23,-85,-118,99,82,54,69,-94,-125,-112,-124,115,107,81,47,25,-69,-110,-117,-105,120,66,124}, 86))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{87,112,96,-12,-108,-51,-111,55,40,46,75,-92,4,-86,-49,58,71,97,98,-28,-123,-17,-127,39,24,94,123,78,59,-38,-1,-44,119,16,107,20,-75,-75,-79,-42,37,78,107,82,-21,-116,-15,72,103,0,80,4,-91,-110,-95,-58,-63,126,27,108,-37,-6,-97,-34,-105,48,34,52,84,-107,17,-80,-55,54,77,107,108,-22,-113,-27,71,102,3,101,3,-91,-90,-96,-7,-31,125,26,101,-38,-7,-98,-5,-106,50,57,51,84,-66,-48,-23,-48,109,10,94,10,-81,-82,-89,-64,47,-124,35,68,-79,-64,-103,-32,-99,58,45,58,94,-103,-41,-16,-35,-76,81,82,101,48,-49,-24,-9,108,13,116,9,-82,-96,-90,-61,54,67,101,102,32,-1,-103,-6,92,123,28,70,24,-80,-69,-75,-46,60,82,119,78,-17,-120,-25,-116,44,45,-23,8,-95,-96,-91,-62,20,66,102,103,31,-72,-115,124,-101,60,60,56,81,-70,-43,-14,-53,114,22,93,15,-88,-120,-84,-51,52,73,111,120,38,-59,-30,-56,98,7,127,63,88,-83,-36,-4,-3,-71,88,113,89,-11,-109,-44,-110,55,20,47,73,-118,12,-85,-52,35,72,97,88,-27,-126,-13,-126,39,12,95,121,122,-4,-99,-14,67}, 183),
                com.pp.gossiphub.Guard.d(new byte[]{-35,-61,-83,-101,121,65,39,19,-90,-62,-91,-114,103,1,51,62,8,-8,-100,-67,-109,117,93,36,86,-9,-47,-75,-99,99,85,111,34,-24,-38,-82,-122,41,106,62,22,-28,-41,-80,-62,46,0,125,49,18,-17,-49,-6,27,-104,-93,118,7,-15,-64,-90,-98,98,74,110,4,-30,-117,-5,-55,124,70,54,69,-27,-51,-69,-107,105,114,91,103}, 142)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,104,3,-91,-84,-96,-7,-47,125,26,101,26,-65,-83,-73,-48,19,84,117,88,49,-48,-23,-58,109,10,116,10,-81,-128}, 134), com.pp.gossiphub.Guard.d(new byte[]{-102,-106,117,94,33,3,-78,-30,-79,-103,107}, 216))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,84,-29,-124,-2,-128,-39,38,93,123,118,-6,-97,-57,-105,49,62,52,85,-94,17,-80,-55,27,77,106,91,-22,-114,-55,-121,32,13}, 166), com.pp.gossiphub.Guard.d(new byte[]{116,32,23,-9,-51,-77,-123,-33,77,92,42,30}, 38))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-71,-44,-12,-1,113,22,96,14,-85,-128,-85,-52,48,72,97,88,-27,-126,-13,-126,38,39,95,120,77,60,-37,-4,-47,120,17,105,21,-77,-84,-78,-41,62}, 215), com.pp.gossiphub.Guard.d(new byte[]{-22,-82,-105,-33,106,82,124,46,-23,-36}, 162))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{65,103,120,-48,61,27,23,27,-20,-42,-76,-98,53,115,60,1,-30,-39,-65,-50,69,77,57,8,-26,-38,-25,-51,37,107,51,7,-17,-128,-17,-65,-109,121,87,125,89,120,17,76,21,-78,-115,-78,-41,58,79,104,95,-20,-116,-51,73,104,1,81,5,-93,-92,-94,-57,46,127,25,90,28,-67,-118,121,-104,49,37,53,82,-71,-46,-9,-64,-81,-2,-99,-52,-21,-116,-5,-120,32,45,37,66,-108,-62,-26,-21,95,126,27,70,27,-68,-117,-72,-48,17,-107,52,85,-108,-47,-10,-41,110,11,96,11,-83,-82,-88,-62,34,-81}, 161) +
                com.pp.gossiphub.Guard.d(new byte[]{39,65,-83,10,99,-126,39,12,95,120,67,-4,-99,-10,-103,62,5,-10,21,-78,-91,-78,-42,17,79,104,95,-20,-116,-51,73,-81,-12,-65,-117,103,3,3,13,-20,-72,-98,61,90,-127,-38,-1,-58,119,16,127,20,-76,-77,-79,-42,39,-114,-32,-46,43,-54,-17,-55,103,1,72,4,-91,-110,-95,-58,-43,126,27,125,27,-68,-121,-72,-47,31,85,114,91,50,-47,-10,-54,110,10,75,11,-84,-68,-88,-64,1,-123,-127,-115,103,83,39,38,94,-78,-100,-104,-107,112,86,36,86,-70,-108,-128,-105,99,70,42,78,-50,-61,-94,-124,41,7,103,33,-32,-55,-80,-62,-31,-122,-109,-66,-38,27,91,124,98,-8,-112,-47,85,116,21,122,17,-74,-112,-82,-54,19,75,109,110,40,102,54,21,-24,-38,-30,1,-90,-77,-34,-5,-62,-69,-10,-74,-101,124,22,3,21,-1,-57,-76,-48,-17,-120,-21,-116,45,21,41,78,-81,-58,-32,-64,-119}, 199) +
                com.pp.gossiphub.Guard.d(new byte[]{42,78,-95,9,102,66,-41,-58,-80,-105,101,63,125,50,21,-11,-99,-7,24,-79,-112,-75,-46,44,82,118,111,-17,-119,-54,76,107,12,102,8,-96,-95,-91,-62,22,66,102,107,31,-72,-107,-68,-36,17,-103,56,81,-103,-43,-14,-35,114,23,110,15,-88,-92,-84,-51,34,73,111,106,-26,-125,-37,67,-86,65,102,112,30,-70,-69,-69,-36,55,88,113,94,53,5,99,66,-95,-128,-26,-50,-19,-118,-19,-118,47,23,39,64,-73,-60,-28,-27,-95,64,25,75,29,-70,-123,-70,-33,32,87,113,120,-12,-107,-51,-111,54,1,46,75,-78,-53,-20,-39,-88,71,96,96,-28,-123,-14,-127,39,18,94,123,93,-5,-100,-25,-104,49,6,-11,20,-75,-118,-79,-42,49,78,107,92,-21,-115,-60,-120,33,11,-27,4,-91,-73,-95,-58,-49,126,27,110,27,-67,-66,-72,-47,17,-107,-1,-62,34,1,96,95,-82,77,106,126,-22,-114,-41,-121,33,34,36,69,-86,1,-96,-7,-19,-67,92,125,86,-7,-97,-36,-106,51,4,51,85,-100,-48,-23,-49,109,11,76,10,-81,-104,103,-122,35,49,35,69,-98,-64,-104,-39,-99,58,19,-6,-46,45,7,102,85,116,21,120,17,-74,-111,-82,-53,32,75,109,110,-24,-127,-18,68,-114}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{74,110,66,41,6,98,37,-54,-126,-128,-107,-117,113,29,12,23,-5,-64,-1,-41,-10,-109,-50,-109,52,15,48,73,-92,-51,-22,-39,106,14,79,-57,46,-59,-30,-37,98,7,108,63,89,-100,-36,-3,-26,-71,-7,-98,-42,90,122,115,-110,55,9,47,72,-65,-52,-20,-19,-96,-120,39,64,-112,-60,-27,-36,97,6,7,62,90,-111,-37,-4,-26,120,17,120,21,-78,-115,-78,-41,32,79,105,106,-20,-115,-6,73,104,1,67,5,-94,-109,-94,-58,13,127,24,124,28,-67,-124,-71,-34,39,-106,53,82,-75,-46,-10,-9,111,8,91,12,-84,-83,105,-120,33,35,37,66,-100,-62,-26,-21,95,126,27,90,27,-68,-66,-72,-47,9,85,115,116,-14,-105,-2,79,110,11,96,11,-84,-105,-88,-63,46,69,98,93,-30,-121,-20,-65,-39,26,-100,59,92,-118,24,-73,-48,45,84,117,76,-15,-106,-1,-114,42,33,43,76,-92,8,-89,-64,16,68,101,82,-31,-122,-109,-66,-38,27,-102}, 170),
                com.pp.gossiphub.Guard.d(new byte[]{112,78,95,-54,-36,-84,-37,61,117,57,2,-8,-42,-68,-45,85,94,35,28,-25,-35,-20,-93,107,91,42,8,-12,-123,-17,-61,77,81,37,49,94,-51,-35,-75,-97,117,31,119,2,-6,-108,-96,-102,126,71,111,26,-27,-55,-21,-123,127,77,53,10,-28,-35,-19,-24}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{40,23,120,56,-26,-48,-70,-45,112,68,50,13,-30,-56,-20,-58,52,9,111,52,-1,-53,-89,-61,67,77,44,120,94,-80,-126,-5,-118,112,91,60,86,-48,-38,-74,-128,118,73,111,65,-83,-17,-92,-125,103,91,103,73,-91,-9,-90,-112,119,69,31,29,18,-11,-43,-6,-42,56,112,51,24,-25,-109,-1,-49,48,110,62,29,-32,-46,-22,-122,122,7,10,10,-25,-56,-30,-73,97,115,75,56,82,-111}, 26) +
                com.pp.gossiphub.Guard.d(new byte[]{75,-71,-106,-14,-89,118,64,39,21,-81,-19,-94,-123,101,13,105,10,-24,-55,-74,-112,112,2,36,22,26,-20,-60,-4,-104,111,74,44,24,-5,-48,-90,-45,125,67,52,10,-4,-115,-68,-118,115,70,61,19,-90,-115,-95,-51,101,15,96,116,79,-83,-116,-21,-54,54,107,50,4,-29,-47,-6,-46,55,16,45,1,-30,-33,-65,-103,41,74,40,7,-9,-64,-29,-127,110,73,81,126,25,-18,-44,-86,-118,56,67,57,85,-65,-122,-30,-63,49,37}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{67,-72,-107,-128,-110,98,17,119,46,-57,-115,-115,-98,126,70,104,55,-22,-60,-67,-60,34,9,52,42,12,-13,-49,-5,-99,107,93,50,24,-75,-11,-102,-46,94,126,102,78,-7,-61,-21,-119,123,73,33,18,-91,-126,-29,-111,100,82,73,59,93,-1,-50,-87,-115,119,90,51,7,-76,-36,-96,-107,117,93,61,77,-19,-34,-66,-122,101,70,50,12,-25,-62,-82,-115,121,62}, 119)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{114,41,94,-51,78,74,41,2}, 144));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-66,-58,-30,-17,99,4,111}, 201), com.pp.gossiphub.Guard.d(new byte[]{-56,-16,-45,-72}, 128)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-123,-47,-9,-24,110,11,98,11,-84,-111}, 212), com.pp.gossiphub.Guard.d(new byte[]{81,84,57,22,-31}, 22)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,53,76,108,109,-23,-114,-40,-122,35,27,35,68,-125,-64,-103,-26}, 79), com.pp.gossiphub.Guard.d(new byte[]{8,31,-19,-52,-66,-104,114,71}, 91)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-64,-81}, 162).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{78,62,29,-45,-57,-85,-121,111}, 47), com.pp.gossiphub.Guard.d(new byte[]{-89,-113}, 194)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{72,75,42,13,-17,-127,-11,-42,108,25,59,16,-69}, 32) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-24,-86,-116,106}, 164), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{3,-27,-51,-42,-80,-94,104,94,54,28,-1,-59,-73,-104}, 98), com.pp.gossiphub.Guard.d(new byte[]{70,57,24,-5,-39,-13,-57,40,82,107,9,-26,-115,-125,-116,-98,125,86,49,20,-12,-36,-95,-62,34}, 46));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{71,38,4,-31,-42,-95,-123,79,77,33,25}, 55))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{28,-25,-58,-95,-125,53,1,98,24,-91,-57,-84,-57,69,74,36,7,-24,-49,-82,-114,-102,103,8,104}, 116);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-28,-33,-66,-103,123,29,105,74,-16,-115,-81,-124,47}, 140) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{105,57,23,-1,-34,-86,-106,123,21,21,23,-1,-40,-66}, 61), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{65,32,3,23,-5,-39,-125,-100,123,84,61,4}, 34), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-36,-75,-118,107,94,38,29,-11,-63,-80,-98,98}, 187), com.pp.gossiphub.Guard.d(new byte[]{-40,-47,-82,-113,114,74,121,48,-10,-60,-73,-101,97}, 159), com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-94,-117,127,75,46,13,-24,-59,-94,-107,43,67,44,17,-14,-55,-49,-74,-100,110,89,53,11}, 83),
                    com.pp.gossiphub.Guard.d(new byte[]{69,80,38,5,-9,-111,-109,-128,103,67,108,41,-27,-58,-69,-109,38,-57,-60,-63,-94,-28,-82,-70,-116,122,69,123,-104,25,26,-9,-75,122,93,61,1,-79,82,79,76,45,107,46,7,-6,-120,37,102,-89,4,15,7,-9,-59,-45,-2,31,-100,-103,122,56,-47,-105,-105,-128,96,92,114,33,-4,-50,-73}, 22), com.pp.gossiphub.Guard.d(new byte[]{123,7,40,-46}, 41), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{18,121,64,59,-5,-34,-4,-55,42,11,110}, 34)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{87,43,0,-23,-60,-76,-73,-105,105}, 37), com.pp.gossiphub.Guard.d(new byte[]{59,-25,-60,-83,-128,112,3,10,8,-12}, 105), com.pp.gossiphub.Guard.d(new byte[]{33,14,-19,-79,-52,-78,-97,112,95,45,86,-1,-33,-95}, 66),
                    com.pp.gossiphub.Guard.d(new byte[]{6,11,-22,-52,-78,-64,29,-98,-97,124,41,-11,-38,-77,-110,98,70,116,-111,18,19,-16,-68,122,76,43,14,-86,-21,-79,-105,103,86,55,67,96,33,98,-1,-65,104,72,52,87,-33,-47,-91,-109}, 69), com.pp.gossiphub.Guard.d(new byte[]{69,121,26,32}, 23), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{73,-81,-105,-110,-112,119,19,96,65,-94,-103}, 121)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{4,-18,-60,-85,-112,97,83,53,54,13,-8,-50}, 103), com.pp.gossiphub.Guard.d(new byte[]{-44,-34,-76,-101,96,18,18,2,-6,-57,-66,-119,121}, 151), com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-5,-87,-98,65,68,41,10,-20,-58,-18,-100,-106,124,83,40,57,-21,-51,-66,-123,112,70}, 45),
                    com.pp.gossiphub.Guard.d(new byte[]{-57,-48,-80,-116,34,98,47,54,16,-18,-100,57,122,-69,24,17,3,-16,-40,-13,-66,126,83,36,78,111,44,105,-54,75,71,40,21,-15,-124,33,98,-93,0,115,59,11,-7,-41,-6,-69,97,71,55,6,-25}, 134), com.pp.gossiphub.Guard.d(new byte[]{-21,-105,-72,66}, 185), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{35,5,113,52,-22,-51,-19,-34,59,24,127}, 19)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-19,-33,-75,-101,126,70,37,14,-24,-64,-74}, 142), com.pp.gossiphub.Guard.d(new byte[]{104,56,16,-8,-45,-87,-59,73,74,44,4,-14,-65,-22,-92,-97,116,85,55}, 43), com.pp.gossiphub.Guard.d(new byte[]{55,28,-1,-97,-67,-106,125,89,41,25,-13,-35,-87,-128,40,70,54,26,-14,-43,-81,-78,-105,115,89,41}, 84),
                    com.pp.gossiphub.Guard.d(new byte[]{-112,-123,123,65,109,47,-28,-61,-89,-101,39,-60,-59,-58,-93,-27,-92,-115,-116,62,-33,-36,-39,-70,-22,-83,-123,113,80,116,-111,18,19,-16,-93,107,91,41,7,-86,-21,-79,-105,103,86,55}, 209), com.pp.gossiphub.Guard.d(new byte[]{109,17,50,-56}, 63), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{89,-65,-121,-126,-128,103,3,112,81,-78,-87}, 105)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-59,-67,-99,120,80,61}, 181), com.pp.gossiphub.Guard.d(new byte[]{-10,-84,-118,35,104,32,13}, 166), com.pp.gossiphub.Guard.d(new byte[]{-8,-43,-76,-42,103,95,59,90,-7,-45,-68}, 155),
                    com.pp.gossiphub.Guard.d(new byte[]{85,70,38,30,-80,-20,-95,-124,98,88,106,-117,8,5,-26,-89,107,76,49,21,-27,-19,-51,-3,30,-101,-104,121,43,-29,-41,-78,-111,51,112,40,0,-18,-35,-66,-52,-23,-86,-21,72,-58,-45,-79,-117,46,118,32,16}, 20), com.pp.gossiphub.Guard.d(new byte[]{-24,-106,-73,67}, 186), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-2,-44,44,111,47,10,-88,-107,-10,-41,50}, 206)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{12,-11,-57,-94,-117,109,70,46,23,17}, 104), com.pp.gossiphub.Guard.d(new byte[]{-8,-87,-101,126,87,57,86,-47,-37,-92,-100}, 188), com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-69,-102,119,92,118,19,-28,-44,-77,-100,124,85,63,24,-32}, 96),
                    com.pp.gossiphub.Guard.d(new byte[]{34,-17,-10,-48,-82,-36,-7,-70,-5,88,-48,-45,-72,-121,51,-48,-47,-46,-81,-3,-71,-115,102,67,39,9,-89,68,69,70,35,113,53,1,24,-5,-99,-98,-126,106,88,43,4,-74,87,84,81,50,112,37,27,-31,-128,-104,-118,122}, 97), com.pp.gossiphub.Guard.d(new byte[]{3,63,-64,-6}, 81), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{119,95,-91,-32,-90,-127,33,18,15,108,75}, 71)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{77,56,14,-14,-34,-70,-104,119}, 58), com.pp.gossiphub.Guard.d(new byte[]{117,32,22,26,-10,-46,-80,-97,32,117,57,4,-30,-107,-121,-121,115,95,52}, 34), com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,89,57,18,-69,-43,-86,-97,63,71,35,29}, 188),
                    com.pp.gossiphub.Guard.d(new byte[]{121,54,17,-7,-59,-11,22,-109,-112,113,55,-22,-61,-66,-52,-23,-86,-21,72,-62,-56,-96,-106,100,91,97,-126,-1,60,-99,-117,-102,108,92,120,53,-17,-59,-75,-128,97,17,-78,-17,44,-115,-115,-98,126,70,101,51,-25,-43}, 58), com.pp.gossiphub.Guard.d(new byte[]{42,-40,-7,-127}, 120), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{10,96,88,-45,-45,-74,-44,33,2,99,70}, 58)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{10,-6,-58,-68,-100,101,74,47}, 105), com.pp.gossiphub.Guard.d(new byte[]{45,-1,-51,-79,-109,41,105,46,11}, 110), com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-56,-81,-128,105,5,41,27,-23,-35,-65,-53,101,74,47}, 51),
                    com.pp.gossiphub.Guard.d(new byte[]{93,82,53,21,-23,-103,58,119,-76,21,21,30,-1,-34,-16,-83,97,66,63,31,-86,75,72,69,38,98,33,14,-15,-127,34,95,92,61,111,47,27,-2,-35,-9,-76,108,68,50,1,-30,-112,45,110,-81,12,10,31,-3,-57,-22,-78,100,84}, 30), com.pp.gossiphub.Guard.d(new byte[]{-106,-84,77,117}, 196), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-5,-45,41,108,34,5,-91,-106,-13,-48,55}, 203)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{107,95,55,31,-30,-33,-69,-110,97,93,34,4}, 27), com.pp.gossiphub.Guard.d(new byte[]{59,-17,-57,-81,-110,111,75,100,37,-16,-50,-77,-85,-34,91,93,55,22}, 107), com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-97,107,67,43,30,-29,-57,-26,-127,116,74,55,23,-84,-57,-95,-77,-110,51,88,60}, 115),
                    com.pp.gossiphub.Guard.d(new byte[]{45,-30,-59,-91,-103,41,-54,-57,-60,-91,-31,-83,-121,115,71,70,126,63,-13,-44,-87,-115,56,-43,-42,-41,-76,-12,-73,-100,99,15,-84,-19,46,-117,-103,-99,105,64,35,69,-58,-38,-78,-128,115,108,30,-65,-4,57,-102,-104,-115,99,89,120,32,-14,-62}, 110), com.pp.gossiphub.Guard.d(new byte[]{24,38,-57,-13}, 74), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-123,-19,-45,86,84,51,79,-68,-99,-2,-35}, 181)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-51,-83,-126,118,86,33,2,-26,-56,-74,-70,-116}, 169), com.pp.gossiphub.Guard.d(new byte[]{-121,-121,100,80,31,13,24,-3,-101,-98,-112,110,82,36}, 195), com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-102,120,89,43,84,-22,-35,-74,-40,113,93,37,23,-29,-98,-85,-119}, 130),
                    com.pp.gossiphub.Guard.d(new byte[]{12,1,-28,-62,-72,-54,-21,-88,-27,70,-54,-36,-70,-123,100,78,31,28,18,-13,-56,-82,-39,-6,-73,-12,85,-45,-42,-65,-126,48,-51,-50,-49,-84,-8,-66,-120,111,66,102,39,-3,-45,-93,-110,115,63,-36,-35,-34,-69,-5,-84,-116,120,27,1,21,-29}, 79), com.pp.gossiphub.Guard.d(new byte[]{5,57,-38,-32}, 87), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-103,-15,-57,66,64,39,67,-80,-111,-14,-23}, 169)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{123,88,59,91,-7,-42,-96,-106,117,72,47,0,-23,-40,-28,-114,103,84,53,12,-12,-53,-93,-109,98,112,76}, 24);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{64,62,19,-28,-53,-71,-124,98,94}, 50).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{71,44,15,-81,-46,-48,-67,-106,121,79,116,17,-15,-61}, 36);
        if (com.pp.gossiphub.Guard.d(new byte[]{11,-17,-57,-86,-105,96,80,52,9,12,-5,-49}, 104).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-50,-38,-93,-66,121,90,63,27,-13,-99,-111,-103,113,64,61,46,-2,-34,-93,-102,109,85}, 32);
        if (com.pp.gossiphub.Guard.d(new byte[]{127,73,35,9,-20,-40,-69,-100,122,86,32}, 28).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-83,-90,-115,105,89,41,3,-19,-39,-80,-40,118,70,42,2,-27,-33,-94,-121,99,73,57}, 68);
        if (com.pp.gossiphub.Guard.d(new byte[]{77,53,21,-16,-40,-75}, 61).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{119,92,63,95,-32,-58,-96,-61,102,74,39}, 20);
        if (com.pp.gossiphub.Guard.d(new byte[]{-62,-73,-123,100,77,47,4,16,-23,-45}, 166).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-6,-35,-74,-97,55,92,37,23,-14,-37,-67,-106,126,71,33}, 33);
        if (com.pp.gossiphub.Guard.d(new byte[]{0,-9,-61,-79,-101,125,93,52}, 119).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,102,72,33,74,-30,-37,-84,-50,-120,114,78}, 139);
        if (com.pp.gossiphub.Guard.d(new byte[]{94,46,26,-32,-64,-71,-98,123}, 61).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-5,-38,-73,-100,54,84,36,20,-18,-54,-4,-112,121,66}, 32);
        if (com.pp.gossiphub.Guard.d(new byte[]{97,85,33,9,-8,-59,-91,-116,123,71,52,18}, 17).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,64,42,0,-22,-39,-94,-124,39,78,53,9,-10,-48,-19,-124,96,76,83,112,25,-5}, 180);
        if (com.pp.gossiphub.Guard.d(new byte[]{119,87,52,0,-4,-53,-84,-120,98,92,44,26}, 19).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,126,92,61,7,-72,-58,-79,-110,60,85,57,25,-21,-33,-30,-113,109}, 158);
        if (com.pp.gossiphub.Guard.d(new byte[]{114,91,32,1,-8,-64,-89,-113,127,78,36,24}, 21).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,119,92,42,16,-13,-46,-75,-98,119,66,126,8,-31,-34,-65,-126,122,65,41,21,-28,-54,-74}, 158);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{59,20,-23,-54,-79,-121,126,84,38,17,-3,-61}, 92).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{92,34,15,-32,-49,-67,-128,110,82}, 46).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{43,15,-25,-54,-73,-128,112,84,41,44,27,-17}, 72).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{-16,-64,-88,-128,123,65,32,5,-27,-49,-69}, 147).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{37,29,-3,-40,-80,-99}, 85).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{123,76,60,27,-12,-44,-67,-105,96,88}, 31).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{79,54,0,-16,-36,-68,-98,117}, 56).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{63,9,-5,-61,-95,-106,127,88}, 92).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{-16,-6,-48,-70,-119,114,84,63,10,-8,-59,-95}, 128).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{-77,-109,112,68,32,23,-16,-44,-90,-104,104,94}, 215).equals(k)) return 9;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-10,-38}, 159))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-53,-91}, 162), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-6,-48,-68,-98,119,95,61}, 159), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-36}, 153), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-7,-59,-65,-122,108}, 141), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{59,11,-22,-61,-90,-127,96,123,45,3,-20,-59}, 75), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-124,103,72,35,6,-27}, 198), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{108,75,63,8,-14,-50,-75,-99}, 31), com.pp.gossiphub.Guard.d(new byte[]{117,56,18,-75,-10,-68,-99,98,68,111,-116,13,14,-21,-85,124,92,40,70,-43,-56,-94,-101}, 56)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-46,-75,-100,125,114,33,4,-18,-52}, 115), com.pp.gossiphub.Guard.d(new byte[]{4,58,-37,-25}, 86)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{42,4,-9,-41,-99,-108,112,123,95,41,25,-1}, 70), com.pp.gossiphub.Guard.d(new byte[]{-96,-104,-18,-87,105,72,106,91,-72,-107,-16}, 144)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{0,-27,-59,-107,-97,109,85,53,12,-21,-51,-99,-126,111,123,91}, 109), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{70,39,29,-16,-37,-65,-105}, 54));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{119,5,14,5,-4,-54}, 19), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-13,-127,-118,-106,119,70}, 151), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{69,115,111,33,-24,-49,-65}, 33), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{31,-87,-119,-121,-107,114,65}, 123), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{113,85,61,31,-58,-51,-92,-110}, 29), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{84,62,16,-16,-21,-79,-106,101}, 56), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-30,-56,55,66}, 199), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{74,46,4,-31,-55,-122,-107,116,82,55,4,-13,-21,-112,-79,-109,120,91,53}, 43);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{16,-13,-52,-111,-120,97,74,35,5}, 113), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-34,-71,-102,115,106,56,26,-15,-44,-66,-100,107,94,19,1,-7,-58,-90}, 61), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-114,112,78,50}, 188), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-79,-117,98,88,34,10,-3,-14,-83,-97}, 212), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,65,-14,-105,-59,-113,40,12}, 181), com.pp.gossiphub.Guard.d(new byte[]{116,56,21,-2,-47,-73}, 56));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,49,66,103,94,31,-72,-70,-68,-35,49,89,126,104,-10,-109,-22,-109,52,54,48,73,-96}, 69), com.pp.gossiphub.Guard.d(new byte[]{-62,-60,-86,-114,126,64,37,2}, 142));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{76,81,127,43}, 174) + d + com.pp.gossiphub.Guard.d(new byte[]{-97,62,91,-70,-37,-4,-58,120,17,126,-43,-12,-107,-2,-111,54,17,46,75,-103,-53,-20,-42}, 191), com.pp.gossiphub.Guard.d(new byte[]{54,111,-127,17}, 212) + d + com.pp.gossiphub.Guard.d(new byte[]{-94,-59}, 198) + h + com.pp.gossiphub.Guard.d(new byte[]{125,20,63,23,-9,-60}, 21));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-125,28,12,-98}, 97) + h + com.pp.gossiphub.Guard.d(new byte[]{19,-78,-41,8,79,104,69,-20,-116,-57,-119,46,56,38,67,-70,3,-94,-57,44,127,24,99,28,-67,-81,-71,-34,40}, 51), com.pp.gossiphub.Guard.d(new byte[]{-6,-85,-59,85}, 24) + h + com.pp.gossiphub.Guard.d(new byte[]{-18,-123,-88,-122,100,85}, 134));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-121,-47,-9,-24,110,11,100,11,-84,-105,103,-121,32,32,36,68,-113,-63,-26,-16,-98,59,2,59,92,-116,-40,-16,-5,117,18,76,18,-73,-113,-81,-56,32,-116,43,76,-95,-56,-32,-31,101,2,68}, 212), com.pp.gossiphub.Guard.d(new byte[]{-124,-122,124,7,7,6,-16,-54,-76,-124}, 202));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,4,53,82,-83,-46,-9,-9,111,8,102,12,-83,-75,-87,-50,57,70,99,99,-29,-124,-17,64,87,126,27,114,27,-67,-66,-72,-48,9,85,114,77,-14,-105,-10,79,110,11,122,11,-83,-82,-88,-63,49,-123,36,69,-86,-63,-25,-40,-98,59,59,-14}, 120), com.pp.gossiphub.Guard.d(new byte[]{-29,-89,-117,105,95,35,4,-19,-121,-18,-85,97,85,39,19,-96,-38,-58,-83,-107,105,95,42,81}, 175));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-55,69,106,11,69,-3,-38,-69,-104,44,63,86,53,70,-10,-41,-7,-103}, 171), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-94,-119}, 130) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{-101,58,95,-66,-41,-16,-54,116,21,122,-47}, 187) + h + com.pp.gossiphub.Guard.d(new byte[]{-83,76,109,114,-23,-114,-17,-122,34,41,35,68,-98,-64,-103,-32,93,124,29,118,25,-66,-119,-74,-45,1,83,116,78}, 141), d + com.pp.gossiphub.Guard.d(new byte[]{9,-84}, 109) + h + com.pp.gossiphub.Guard.d(new byte[]{30,-75,-40,-74,-108,101}, 118))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{90,121,30,79,22,-77,-100,-77,-43,28,80,105,113,-19,-118,-11,74,105,14,107,6,-93,-102,-93,-60,20,64,25,97}, 122), h + com.pp.gossiphub.Guard.d(new byte[]{-44,-5,-106,124,94,35}, 188))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,104,117,44,5,-26,-49,-87}, 205))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{52,23,-16,-19,-92,-103,107}, 85))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,104,117,39,9,-22,-61}, 205))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,82,62,38,-20,-40,-67,-112,122}, 191))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,102,123,49,7,-25,-46,-38,-83,-107,67,79,53,18,-3,-39}, 199))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-12,-41,-80,-83,101,95,36,11,-29,-13,-82,-110,121}, 149))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{71,38,7,-36,-59,-96,-115,-102,65,81,53,24,-1,-41,-85,-110,101,106,62,0,-3,-33}, 38))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-44,-119,-108,120,95,61,6,-49,-35,-85,-98,105,95}, 121))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{51,18,-13,-16,-67,-120,109,71}, 82))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{87,51,26,-3,-39,-91,-112,75,88,55,8}, 59))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{42,30,-24,-48,-66,-98,115,81,11,18,-26}, 92))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{58,-42,-26,-114,-75,93,124}, 116).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{50,-62,-9,-115,-76,-96,88,124,21,55}, 100).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{38,-47,-16,-115,-73,81,102,2}, 117).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-42,109,11,76,10,-81,-98,-89,-64,45,-124,35,68,-77,-64,-103,-53,-99,58,26,-11,25,-66,-72,-74,-45,1,83,117,124,-16,-119,-10,-115,42,1,42,79,-74,-57,-31,-6,100,5,124,1,-90,-81,-34,-6,-15,123,28,120}, 48), com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-119,106,81,56,24,-75,-40,-68,-111,122,85,43,78,-30,-34,-21,-113,113,88,46,20,-32,-64}, 188)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{78,45,8,-30,-52,-84,-72,97,68,41,6,-15}, 45), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,62,75,108,87,-24,-127,-63,-123,34,27,34,70,-121,-1,-104,-11,-100,60,55,57,94,-81,22,-75,-46,21,82,119,90,-17,-120,-20,-116,44,45,41,78,-104,6,-91,-62,58,66,102,127,31,-71,-70,-68,-35,1,89,127,112,44,21,-76,-43,29,81,118,104,46,-51,-22,-4,106,14,79,7,-96,-117,100,-125,36,46,32,121,104,-3,-102,-13,90,121,30,101,22,-77,-95,-77,-44,48}, 78), com.pp.gossiphub.Guard.d(new byte[]{15,11,-30,-59,-47,-83,-104,60,78,42,29,-7,-61,-77,-111,46,19,38,25,-7,-36,-18,-118,109,70,47,73,-31,-44,-26,-119,107,64,41,4,-28}, 67))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,75,12,-83,-128,-87,-50,38,70,98,99,-29,-124,-34,64,-97,56,46,-4,27,-68,-84,-72,-48,27,85,114,92,-14,-105,-18,-113,40,50,44,77,-76,-55,-18,-43,102,3,83,-61,-30,-121,-38,-65,-39,26,92,125,111,57,-40,-15,-49,117,18,73,18,-74,-67,-81,-56,22,76,108,109,39,6,105}, 143), com.pp.gossiphub.Guard.d(new byte[]{-25,-85,-121,98,75,86,48,26,-68,-50,-86,-99,121,67,51,6,-76,-107,-14,-110,113,91,47,1,-29,-52,-28,-57,38}, 164)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-69,-105,97,81,32,6,-50,-58,-86,-100,126,69,36,4,-42,-53,-88,-126,96}, 215), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-76,-70,-115,105,99,45,31,-21,-53,-66,-103,123,107,61,19,-4,-43}, 130), com.pp.gossiphub.Guard.d(new byte[]{-93,-97,-32}, 146));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{64,37,5,-43,-37,-83,-106,115,76,54,6,-26,-2,-74,-70,-116,110,85,52,20,-58,-37,-72,-110,112}, 45), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{64,42,30,-20,-37,-77,-71,103,81,42,14,-27,-1,-42,-70}, 44), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{4,16,-23,-45,-80,-108,123,93,7,2,-28,-39}, 96), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{40,28,-12,-46,-73,-122,113,108,60,30,-28,-54,-67}, 90), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{43,18,-33,-7,-47,-81,-97,126,101,44,8,-13,-41,-95,-111}, 66), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{83,60,21,-11,-50,-68,-106,118,88,54,17,-52,-33,-66,-108,106}, 62), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-75,-106,127,91,32,22,-4,-48,-66,-116,107,114,33,14,-7,-38,-87,-128,99}, 216), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{50,22,-4,-39,-95,-79,121,73,39,15,-18,-38,-90,-117}, 83), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{9,-29,-53,-84,-118,92,86,36,12,26,-7,-49,-67,-106}, 104), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-54,113,22,113,14,-85,-100,-85,-51,4,72,97,75,-27,-126,-3,-126,39,16,-97,62,91,-74,-37,-4,-57,120,17,69,21,-77,-84,-78,-41,46,-113,46,75,-93,-53,-20,-41,104,0,89,5,-94,-117,-94,-57,63}, 52), com.pp.gossiphub.Guard.d(new byte[]{-104,-126,106,72,37,13,-89,-46,-86,-60,113,71,32,3,23,-66,-50,-71,-119,108,92,42}, 205))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-95,-124,105,70,49}, 198));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{46,13,-24,-62,-84,-116,88,65,36,9,-26,-47}, 77), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{86,38,5,-53,-58,-94,-107,113,91,43}, 55));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,21,65,103,88,30,-69,-110,123,-102,63,43,-9,22,-77,-122,-77,-44,47,80,105,105,-19,-118,-13,-118,46,47,39,64,-83,-60,-28,-17,97,6,7,-2,29,-70,-67,-70,-33,50,87,112,84,-12,-108,-43,-111,54,48,-18,13,-86,-109,-86,-49,38,71,97,104,-28,-123,-24,-127,38,55,94,122,113,-5,-100,-15,89}, 68), com.pp.gossiphub.Guard.d(new byte[]{12,15,-7,-51,-89,-123,110,8,97,70,-23,-51,-96,-121,111,83,90,126,14,-27,-43,-71,-100,124,22}, 79))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,121,0,89,-95,-35,-6,-30,122,30,85,23,-80,-96,116,-109,52,29,48,72,-125,-51,-22,-60,106,15,120,7,-95,-88,-92,-59,39,-127,32,121,71,-3,-101,-60,-102,62,63,55,80,-114,-44,-12,-11}, 131), com.pp.gossiphub.Guard.d(new byte[]{111,34,20,-6,-104,-79,-105,124,88,54,22}, 60))));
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
        } else if (com.pp.gossiphub.Guard.d(new byte[]{42,24,-11,-34,-79,-121,122,88,36}, 88).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-78,-104,119,68,53,7,-31,-38,-95,-108,98}, 187).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{57,11,-31,-57,-94,-102,121,90,60,20,-30}, 90).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-44,-86,-116,107,65,82}, 164).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{4,13,-1,-38,-77,-107,126,86,47,25}, 96).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{96,87,35,17,-5,-35,-67,-108}, 23).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{38,22,-30,-40,-72,-127,-106,115}, 69).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-30,-44,-66,-120,123,68,34,13,-8,-58,-69,-109}, 146).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-66,-97,105,75,50,23,-15,-35,-91,-105,99}, 188).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-80,-63,-26,-31,-98,59,59,59,92,-75,-40,-16,-5,117,18,99,18,-74,-73,-81,-56,61,76,109,85,41,-54,-57,-60,-91,68,101,72,-31,-121,-78,-66,-37,46,91,125,126,56,-41,-16,-59,116,20,85,17,-74,-114,-82,-53,51}, 196), com.pp.gossiphub.Guard.d(new byte[]{-46,-12,-98,-87,91,107,1,87,116,53,118,-45,64,116,17,43,-41,-115,-104,-92,42,121,4,38,-33}, 158))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{35,-61,-27,-25,-69,71,104,18}, 109).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{27,59,-35,-97,-125,-65,64,122}, 85) : com.pp.gossiphub.Guard.d(new byte[]{38,-36,-3,-123}, 116));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-83,-58,-30,-23,99,4,115,0,88,-109,-35,-6,-44,122,31,102,23,-80,-99,110,83}, 201), com.pp.gossiphub.Guard.d(new byte[]{83,70,60,31,-79}, 21)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-92,-116,-30,1,-89,-84}, 132) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,104,-19,-118,-31,-118,47,9,39,65,-126,-60,-27,-3,-69,-128}, 176), com.pp.gossiphub.Guard.d(new byte[]{-59,-33,-86,-116,120,78,46,83,-88}, 144)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-20,104,0,75,5,-94,-116,-94,-57,62,127,24,72,28,-68,-73,-71,-34,8,86,115,75,-13,-108,-4,80,-81,76,77,78,43,10}, 43), com.pp.gossiphub.Guard.d(new byte[]{-27,-96,-106,104,86,90,126,93,126,59,120,-39,56}, 164)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,55,68,101,119,-31,-122,-98,126,93,126,59,120,-39,56,-41,-16,-59,116,21,109,17,-74,-114,-82,-53,51,75,108,71,40,-57,-32,-49,100,4,79,1,-90,-81,-34,-6,-29,123,29,82,24,-79,-86,-75,-46,59}, 71), com.pp.gossiphub.Guard.d(new byte[]{-63,-61,-88,-127,108,76,103,70,103,36,97,-62,33,114,90,58,24,-7,-42,-6,-85,125,70,35,28,-26,-42,-74}, 141)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,60,77,106,85,-22,-113,-49,-121,32,29,36,68,-123,-63,-26,-9,-98,58,49,59,92,-95,2,119}, 80), com.pp.gossiphub.Guard.d(new byte[]{53,-15,-44,-77,-101,103,86,104,81}, 121)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{59,26,-69,-8,53,-106,-11}, 27) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,65,6,-93,-116,-93,-60,51,64,25,75,29,-70,-102,122,89,122,55,116,-43,52}, 137), com.pp.gossiphub.Guard.d(new byte[]{48,-23,-45,-71,-97,58,25,-70,-9,52,-107,-12}, 127)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,24,41,78,-110,-58,-29,-59,-93,-126,35,96,93,62,29,-68,-35,48,89,127,122,-10,-109,-26,-109,53,60,48,73,-95,-51,-22,-43,106,15,96,-57,-26,-125,-30,-125,37,38,32,121,104,-3,-101,-38,-102,63,16}, 108), com.pp.gossiphub.Guard.d(new byte[]{0,4,-23,-62,-83,-125,38,5,-90,-29,32,-127,-32,-119,-105,120,75,123,42,-11,-39,-71,-123}, 76)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,124,-7,-98,-3,-106,51,21,51,85,-106,-48,-23,-15,-83,78,75,80}, 188), com.pp.gossiphub.Guard.d(new byte[]{42,-18,-39,-67,-113,127,25,-70,-9,44}, 127)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-4,-107,51,62,50,87,-94,-49,-23,-22,-84,73,74,83}, 24), com.pp.gossiphub.Guard.d(new byte[]{36,-26,-45,-85,-121,107,2,-93,-32,-59}, 104)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,104,-4,-99,-27,-103,62,31,54,82,-107,-45,-12,-39,-80,77,78,87}, 191), com.pp.gossiphub.Guard.d(new byte[]{-110,-102,119,13,2,4,-3,-119,42,103,-68}, 208)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-8,-109,52,14,48,73,-74,-51,-21,-26,106,15,108,7,-96,-101,-92,-59,50,65,102,96,30,-69,-104,123,-104,25,2}, 22), com.pp.gossiphub.Guard.d(new byte[]{46,-20,-36,-90,-113,105,87,99,-128,1,26}, 106)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-84,-66,-115,105,99,60,27,-12,-35,-120,-97,113}, 192), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{90,52,7,-25,-19,-74,-111,98,75,18,5,-17}, 54), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-110,-73,72,99,116,126,46,-56,-6,-120,-83}, 195))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-114,-96,83,75,30,8,47,-34,-2}, 194));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-99,-103,99,89,47,73,-96}, 206) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{22,3,-71,-12,-66,-108,103,85,33,11,-79,-104}, 91) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-121,-64,-103,-12,-99,58,19,58,95,-90,-41,-16,-59,-76,83,116,119,-16,-119,-26,-115,42,25,42,79,-99,7,-90,-61,17,67,100,81,-32,-71,-128,125,-100,61,45,57,95,-112,-42,-13,-38,115,20,105,16,-87,-128,-83,-53,9,74,111,81,39,14}, 195) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-28,-52,-23,-86,-35,72,103,0,111,4,-92,-81,-95,-58,-51,126,26,91,-37,-6,-97,-12,-105,48,11,-12,19,-76,-119,-80,-56,9,77,106,116,-22,-113,-9,-121,32,39,36,69,-70,1,-96,-7,-24,125,27,90,26,-65,-118,-73,-47,20,84,117,90}, 205),
                         com.pp.gossiphub.Guard.d(new byte[]{-12,-114,-109,-79,94,119,30,62,-71,-1,-106,-69,80,103,115,90}, 161) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-31,-57,-28,-91,-26,67,-42,-32,-112,-1,-78,92,105,21,57,-47,-104,-104,-92,53,119,18,32,-43}, 200))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-83,-122,105,-120,33,49,37,67,-124,-62,-25,-50,-97,56,5,-4,27,-68,-86,120,-105,48,31,52,84,-97,-47,-10,-35,110,10,65,11,-84,-122,-88,-63,56,69,98,75,-30,-121,-8,-65,-40,51,92,124,120,-7,-98,-18,86,-67}, 143) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{108,0,39,-86,-6,-100,-88,84,96,2,49,-51,-17,-108,-1,-71,92,113,30,41,-71,-112}, 45) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{99,73,106,39,100,-59,84,111,3,47,-45,-65,-104,-3,-70,94,123,13,45,-59,-13,-122}, 74)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{41,4,-27,-6,-93,-126,111,68,31,51,23,-2,-39,-75,-119,124,75,8,28,-26,-37,-67}, 72), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,78,-5,-100,-25,-104,49,49,53,82,-65,-46,-10,-3,111,8,125,12,-84,-83,-87,-50,55,70,99,91,-29,-124,-27,-128,-40,25,-99,60,93,-107,-39,-2,-16,-74,85,114,100,-14,-106,-41,-113,40,3,-20,11,-84,-127,-88,-64,1,69,98,100}, 190), com.pp.gossiphub.Guard.d(new byte[]{116,54,88,-38,-41,-95,-105,123,18,56,30,-81,-29,-76,-52,71,67,43,26,-26,-44,-68}, 58))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,107,-3,-101,-48,-102,63,16,55,81,-98,20,-77,-44,23,80,105,70,-19,-118,-7,-118,47,61,-25,6,-93,-79,-93,-60,49,64,25,96,-35,-4,-99,-51,-103,63,48,54,83,-70,19,-78,-41,58,79,104,83,-20,-115,-39,-119,47,56,38,67,-70,3,-94,-57,47,127,24,99,28,-68,-91,-71,-34,63,86,115,75}, 192), com.pp.gossiphub.Guard.d(new byte[]{-27,-91,-55,93,73,42,10,-25,-56,-89,-123,32,88,95,48,25,-24,-102,-128,-99,99}, 171)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-97,-49,-24,-22,-84,75,108,65,-24,-127,-8,-123,34,13,34,70,-121,63,-34,-5,-23,123,29,82,24,-79,-98,-75,-45,24,-110,49,86,-104,-50,-22,-21,107,12,103,-56,-25,-128,-17,-124,37,28,33,70,108,-2,-102,-61,-101,60,7,-8,23,-80,-102,-76,-43,44,81,119,112,-18,-117,-28,-117,44,22}, 210), com.pp.gossiphub.Guard.d(new byte[]{-113,-113,-33,89,92,49,30,-23,-103,-98,-104,99,91,48}, 193)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-76,-120,124,24,-73,-48,48,84,116,117,-15,-106,-38,-114,42,43,-21,10,-81,-65,-89,-63,2,68,101,76,33,-64,-103,-8,-99,59,60,58,95,-114,-41,-15,-12,116,21,122,-47,-16,-119,-53,-115,42,14,42,79,-92,-57,-32,-37,-92,67,100,88,-32,-72,-71,-67,-38,58,90,127,70,-9,-112,-27,-108,52,53,49,86,-65,14,-83,-54,57,74,111,86,-25,-128,-62,-124,37,26,33,71,120,-2,-101,-12,-101,61,52,56,81,-82,21,-76,-43,62,81,118,81,-18,-117,-45,-117,44,1,-24,7,-96,-128,-92,-60,5,65,102,74,30,-70,-69,123,-102,63,45,55,81,-98,-44,-11,-45,-79,80,105,94,-19,-118,-12,-118,47,9,39,64,-70,-60,-27,-52,-95,64,25,75,29,-70,-117,-70,-34,25,87,112,93,-12,-106,-10}, 157), com.pp.gossiphub.Guard.d(new byte[]{-51,-36,-94,-101,120,79,105,59,-13,-55,-73,-127,35,77,51,64,11,-1,-51,-4,-113,114,92,120,60,-13,-52,-12,-111,103,69,36,0,-32,-115,-91,-123,42,65,45,6,-30,-64,-74,-61,118,78,96,45,27,-7,-39,-66,-105,57,89,119,26,-4,-41,-74,-100,98,85,97}, 143))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,57,59,92,-79,-40,-16,-5,117,18,124,-46,-15,-106,-25,-114,43,18,43,76,-89,8,-89,-64,35,68,101,93,-31,-121,-96,-66,-38,27,-101,58,95,-96,-41,-16,-53,116,21,98,17,-73,-94,-82,-53,22,-117,42,79,-99,-57,-32,-43,100,4,69,-63,-32,-71,-104,-67,-37,28,90,127,110,-9,-111,-44,-108,53,26,-15,16,-87,-85,-83,-54,46,74,111,68,-25,-128,-5,68,99,4,121,0,89,-96,-35,-6,-53,122,30,85,23,-80,-81,116,-109,52,36,48,72,-125,-51,-22,-39,106,15,119,7,-95,-70,-92,-59,60,65,102,111,-34,-3,-102,-50,-102,63,8,55,81,-108,-44,-11,-38,113,21,107}, 126), com.pp.gossiphub.Guard.d(new byte[]{-31,-90,-118,50,80,62,0,-6,-59,-87,-103,42,90,45,6,-12,-58,-84,-61,105,68,57,40,17,-17,-40,-5,-107,107,24,52,26,-16,-43,-95,-46,104,95,58,28,-83,-33,-82,-117,123,75,47,70,-29,-51,-81,-106,100,82,17}, 181)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-55,112,9,112,13,-86,-101,-86,-50,5,71,96,127,36,-61,-28,-12,96,56,51,61,90,-87,-38,-1,-57,119,17,74,20,-75,-116,-79,-42,63,-114,45,74,-98,-54,-17,-40,103,1,68,4,-91,-118}, 51), com.pp.gossiphub.Guard.d(new byte[]{102,40,6,-29,-45,-32,-116,-101,124,78,56,18}, 37)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{105,45,23,-27,-45,-11,20,-75,-108,-79,-41,8,78,107,122,-21,-115,-56,-120,33,14}, 58), com.pp.gossiphub.Guard.d(new byte[]{-105,-122,124,69,34,21,-81,-3,-71,-125,121,79}, 213)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-95,-127,-2}, 144);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,92,18,-73,-73,111,-114,43,59,43,77,-114,-56,-31,-56,101,3,68,2,-89,-112,31,-66,-37,46,91,124,71,-8,-111,-47,-107,50,11,50,86,-105,-49,-24,-59,108,12,71,9,-82,-97,102,-123,34,37,34,71,-88,-1,-104,-17,-100,61,47,-7,24,-79,-93,-75,-46,35,82,119,78,47,-50,-21,-60,107,13,78,8,-95,-95}, 149), com.pp.gossiphub.Guard.d(new byte[]{57,-4,-47,-66,-38,85,87,52,29,-16,-48,-13,16,-111,-110,111,45,-27,-61,-92,-103,108,8,38,70,-43,-56,-94,-116}, 126))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,43,6,-22,9,-82,-127,-90,-61,59,67,100,73,32,55,9,125,56,-6,-61,-86,-47}, 109), com.pp.gossiphub.Guard.d(new byte[]{-89,-113,-118,-116,117,88,106,57,-28,-58,-88}, 144))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,37,8,32,120,88,61,-36,-3,-36,121,30,104,22,-77,-100,115,90,-94,-128,-17,-86,108,85,56,67}, 99), com.pp.gossiphub.Guard.d(new byte[]{124,94,-83,-24,-86,-109,122,8,23,10,-28,-54}, 79))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-72,-55,-18,-39,102,3,67,3,-92,-118,-96,-7,-31,125,26,101,26,-65,-65,-73,-48,59,-108,-5,-66,120,86,42,26,-28,-63,-82,-61}, 204), com.pp.gossiphub.Guard.d(new byte[]{103,35,15,-19,-45,-81,-120,97,3,18,13,-31,-15}, 43))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-19,97,6,41,62,91,-76,-37,-4,-58,-72,87,112,96,-12,-107,-19,-111,54,7,46,74,-115,-53,-20,-63,-88,-113,-92,-82,101,80,42,65,-81,-65,-16,-68,-101,122,94,121,87,-73,-28,-70,-105,120,87,37,89}, 36), com.pp.gossiphub.Guard.d(new byte[]{29,11,-28,-100,-107,-107,110,24,-75,-10,55,-108,-102,-100,98,68,46,0,-7,-116,-118,-97,125,71,103,45,-32,-35}, 95))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,86,18,-74,-67,-81,-56,34,76,109,84,-23,-114,-26,-122,35,10,35,68,-66,-64,-103,-10,93,124,29,79,25,-66,-97,-74,-46,25,83,116,110,-16,-119,-16,-115,42,62,42,78,-123,-57,-32,-6,-92,-117,-126,-93,108,126,93,54,17,-12,-44,-68,-127,34,2,124}, 149), com.pp.gossiphub.Guard.d(new byte[]{0,13,-17,-44,-34,-67,-119,60,122,62,20,-15,-39,-10,-35,84,113,62,16,-13,-60,-93,-126,98,78,51,92,-68,-114}, 67))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,25,42,79,-74,-57,-32,-30,100,5,122,1,-89,-104,-34,-5,-44,123,29,84,24,-79,-114,117,-108,53,39,49,87,-113,14,-83,-54,13,74,111,115,-25,-127,-62,91,-93,66,103,111,31,-72,-85,-68,-35,50,89,126,72,54,-43,-14,-43,114,23,111,15,-88,-123}, 109), com.pp.gossiphub.Guard.d(new byte[]{-21,-91,-102,98,71,33,29,-93,-22,-96,-106,-102,62,118,57,2,-91,-103,-103,-108,98,92,34,18,-26,-44}, 170))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,107,6,-93,-116,-93,-59,12,64,25,121,-35,-4,-99,-49,-103,62,7,54,82,-107,-45,-12,-39}, 137), com.pp.gossiphub.Guard.d(new byte[]{17,29,-1,-36,-85}, 82)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{112,79,-14,-115,-20}, 80) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{75,39,22,-16,-4,-91,-128,109,122,97,52,24}, 39), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{118,24,56,-72,-26,-100,-67,69}, 56).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{110,112,16,80,-50,-12,-107,-83}, 32) : com.pp.gossiphub.Guard.d(new byte[]{12,50,-45,-17}, 94),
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{36,26,-9,-40,-73,-123,120,70,58}, 86).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,85,41,6,-17,-58,-74,-49,104,118,74}, 171).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{3,23,-1,-46,-81,-104,104,76,49,4,-13,-57}, 96).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{44,1,-32,-126,-103,-117,112,111,38,11,-20,-54,-92,-52,66,72,94,49,14,-33,-55,-81,-112,107,82,36}, 79).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-42,-90,-118,98,69,63,2,-25,-61,-87,-103}, 181).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{4,-23,-56,-22,-114,123,82,52,58,12,-28,-56,-70,-99,55,91,37,15,-27,-64,-68,-97,120,94,42,28}, 103).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{37,29,-3,-40,-80,-99}, 85).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-119,113,89,120,31,-11,-34}, 125).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-57,-80,-128,103,112,80,57,19,-20,-44}, 163).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,87,46,3,-24,-126,-81,-104,104,79,40,8,-31,-53,-76,-116}, 180).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{40,31,-21,-39,-77,-107,117,92}, 95).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,65,81,58,83,-3,-62,-73,-41,111,91,37}, 164).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-26,-42,-94,-104,120,65,86,51}, 133).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{84,57,24,-70,-44,-77,-100,117,1,45,31,-19,-47,-77,-57,105,78,43}, 55).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{5,-15,-35,-75,-124,121,65,40,31,-29,-40,-66}, 117).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{45,2,-31,-123,-70,-116,102,64,51,12,-22,-115,-92,-109,111,108,74,115,26,-6,-42,-75,-42,115,81}, 78).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-42,-76,-107,127,93,40,13,-17,-61,-65,-115,117}, 178).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,54,20,-11,-33,-32,-98,105,74,100,13,-31,-47,-93,-105,42,71,37}, 214).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-18,106,15,87,7,-95,-82,100,-125,36,52,32,120,97,-3,-101,-36,-102,63,16,55,80,-83,20,-77,-44,2,-112,47,72,-67,-52,-19,-1,105,15,64,6,-93,-69,108,-126,39,37,95,121,112,-4,-99,-11,-103,62,9,54,83,-70,-45,-11,-6,-80,79,104,106,-20,-115,-30,-119,46,59,38,66,-125,-61,-28,-12,96,56,51,61,90,-124}, 45), com.pp.gossiphub.Guard.d(new byte[]{-5,-84,-116,120,22,22,27,-6,-36,-94,-48,41,14,31,3,-24,-63,-84,-100,116,6,106,68,-62,-49,-84,-113,-33,92,82,51,8,-18}, 186))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,87,-18,-118,-63,-117,44,7,40,65,-72,-59,-30,-45,98,6,77,63,88,-126,28,-69,-36,33,88,112,123,-11,-110,-52,-110,54,55,47,72,-111,12,100,74,105,14,117,6,-94,-93,-93,-60,44,64,24,89,29,-70,-119,122,-103,62,27,54,83,-86,-45,-12,-10,112,9,100,13,-86,-107,-86,-49,48,-121,-18,-87,114,13,98,-127,39,56,-109,61,91,-77,-38,-2,-45,119,17,115,-35}, 177), com.pp.gossiphub.Guard.d(new byte[]{-24,-73,-104,106,67,118,38,-32,-46,-75,-108,48,0,110,33,-23,-35,-81,-123,40,101,63,21,-27,-48,-79,-63,40,83,72,115,92,-86,88,89,107,37,3,101,93}, 187))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,30,90,127,103,-9,-111,-34,89,115,20,122,16,-87,-112,-83,-53,20,74,111,86,-25,-128,-11,68,99,4,82,-64,31,-72,-123,-68,-36,23,89,126,93,-10,-109,-21,-109,52,16,-16,15,-88,-72,-84,-51,34,73,111,106,-26,-125,-37,-125,37,44,32,121,78,-3,-101,-48,-102,63,10,-9,-34,70,85,53,23,-66,-10,-82,-99,121,3,31,31,-5,-54,-88,-49}, 93), com.pp.gossiphub.Guard.d(new byte[]{107,60,28,-24,-117,-125,-115,113,71,97,70,95,-51,-51,-71,-98,126,25,11,18,-6,-48,-73,-121,125,67,112,71,-35,-52,-86,-114,37,111,41,20,-14,-118,-112,-106,112,67,47,118}, 42)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,126,-6,-97,-57,-105,49,62,-12,19,-76,-92,-80,-56,17,77,107,108,-22,-113,-32,71,102,3,87,-61,-30,-121,-43,-65,-39,16,92,125,85,-7,-98,-23,-106,51,2,-13,18,-73,-100,-81,-55,12,76,109,82,-23,-113,-54,-122,35,59,35,68,-65,-64,-103,-18}, 189), com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,97,35,16,-9,-45,-81,-37,60,25,27,22,-27,-35,-12,-70,124,91,53,12,-6,-62,-66}, 197))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,97,-26,-125,-20,-125,36,19,32,121,65,-3,-102,-11,-102,63,7,55,80,-118,-44,-12,-11,113,22,110,-50,-19,-118,-32,-118,46,41,39,65,-102,-60,-28,-27,97,6,13,-2,29,-70,-119,-70,-33,13,-105,54,83,-121,19,-78,-41,60,79,105,108,-20,-115,-14,-119,47,42,38,67,-101}, 169), com.pp.gossiphub.Guard.d(new byte[]{-115,-103,122,92,57,26,-26,-44,-76,-49,72,88,41,7,-86,-27,-89,-124,109,5,98,67,-47,-62,-81,-83,-101,61,126,52,21,-22,-52}, 216))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,21,44,76,-121,-55,-18,-55,102,3,122,3,-92,-111,-96,-8,-13,125,26,68,-38,-7,-98,-27,-106,50,51,51,84,-68,-48,-24,-23,109,10,121,-54,-23,-114,-21,-122,35,26,35,68,-122,-64,-103,-12,-99,58,5,58,95,-96,23,126,57,-30,-99,-14,17,-73,-120,99,-115,43,12,42,78,-82,-57,-31,-61,-83,-125,-23,-63,-32,-71,-69,-67,-38,4,90,126,115,58,-42,-13,-43,115,21,92,16,-87,-98,-83,-54,53,74,111,111,-25,-128,-24}, 111), com.pp.gossiphub.Guard.d(new byte[]{-9,-82,-125,115,84,31,18,24,-22,-34,-74,-39,90,78,38,20,-25,-64,-14,-39,92,89,96,77,-67,73,74,122,57,23,118,76,-92,-120,-30,-96,117,107,81,112,56,-23,-45,-81,-99}, 164)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,48,93,122,69,-6,-97,-33,-105,48,29,52,85,-84,-47,-10,-33,-82,77,106,126,-22,-114,-41,-121,33,34,36,69,-86,-63,-26,-25,94,125,26,72,-38,-7,-98,-53,-106,50,51,51,84,-65,-48,-23,-42}, 42), com.pp.gossiphub.Guard.d(new byte[]{13,30,-2,-58,-24,-86,111,75,33,17,-94,-30,-81,-74,-112,110,28,125,90,-38,-54,-82,-122,97,91,115,53,-12,-35,-68}, 76))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-13,-104,49,8,53,82,-128,-46,-10,-17,111,8,115,12,-83,-102,105,-120,33,30,37,66,-67,-62,-25,-48,-97,57,48,60,93,-122,25,-72,-47,58,85,115,114,-14,-105,-24,-113,41,32,44,77,-107,9,-88,-63,21,-123,36,69,-87,-63,-25,-34,-98,59,14,-5,26,-65,-108,-73,-47,20,84,117,74,-15,-105,-62,-114,43,51}, 27), com.pp.gossiphub.Guard.d(new byte[]{-97,-127,122,73,57,74,-38,-35,-75,-127,96,4,1,13,-18,-45,-53,-2,-37,60,10,119,45,-7,-57,-10,-73,123,92,33,5,-80,-18,-94,-127}, 207))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-79,-56,-32,-21,101,2,109,2,-89,-98,-33,-8,-51,124,28,87,25,-66,-88,118,-107,50,1,50,86,-105,-49,-24,-64,108,12,77,9,-82,-107,102,-123,34,15,34,71,-66,-1,-104,-38,-100,61,16,57,94,-87,-42,-13,-52,-77,-102,-99,-122,33,14,-83,-53,44,-121,41,79,-81,-58,-30,-62,99,5,103,-55,-33,53,29,-68,-35,31,89,126,104,-10,-110,-33,94,114,23,79,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-18}, 203), com.pp.gossiphub.Guard.d(new byte[]{-22,-75,-106,100,65,116,63,-9,-57,-75,-125,46,111,53,27,-21,-38,-69,-57,46,105,50,77,-94,-112,34,95,109,47,12,107,83,-71,-109,-9,-73,96,64,60,95,-59,-47,-65}, 185)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-12,112,9,81,13,-85,-96,106,-119,46,50,38,66,-101,-61,-27,-26,96,57,22,-3,28,-67,-87,121,-104,49,26,53,83,-110,-46,-9,-56,111,9,64,12,-83,-75,-87,-50,57,70,99,84,35,-62,-25,-25,-97,56,21,60,93,-122,-39,-1,-16,118,19,65,19,-75,-68,-80,-55,17,77,106,91}, 51), com.pp.gossiphub.Guard.d(new byte[]{63,-24,-56,-76,-38,90,87,62,24,-26,-108,-11,-46,83,95,32,29,-7,-55,-71,-103,41,97,41,12,-32,-57,-73,-115,115}, 126))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,78,7,-96,-115,-92,-59,48,65,102,96,30,-69,-110,-69,-36,38,88,113,105,-11,-109,-44,-110,55,17,-17,14,-85,-122,-85,-52,54,72,97,78,-27,-126,-5,66,-82,-128,95,120,79,-4,-99,-28,-103,62,48,54,83,-71,-45,-12,-55,-80,79,104,95,-20,-115,-33}, 138), com.pp.gossiphub.Guard.d(new byte[]{-8,-82,-120,118,4,108,66,-51,-55,-55,-69,-114,60,121,53,22,-21,-61,-10,-45,52,127,61,18,-5,-113,-104,-116,96,94,47}, 168))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,23,46,74,-127,-53,-20,-57,104,1,120,5,-94,-109,-94,-58,13,127,24,66,-36,-5,-100,-31,-104,48,59,53,82,-116,-46,-10,-9,111,8,81,-52,-21,-116,-27,-120,33,24,37,66,-124,-62,-25,-54,-97,56,3,60,93,-94,25,112,59,-32,-101,-12,19,-75,-106,125,-113,41,5,44,76,-95,-55,-17,-63,-81,-123,-17,-61,-30,-121,-59,-65,-40,2,92,124,113,52,-40,-15,-23,117,19,94,18,-73,-97,-81,-56,51,76,109,64}, 113), com.pp.gossiphub.Guard.d(new byte[]{-62,-35,-82,-100,121,12,24,30,-24,-49,-94,-58,71,93,51,3,-14,-45,-97,-10,-79,106,21,122,72,122,55,69,-57,33,3,123,81,-69,-113,-113,-104,120,68,103,61,-23,-41}, 145)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,107,-19,-118,-44,-118,46,35,-25,6,-93,-79,-93,-59,30,64,24,89,29,-70,-109,-70,-33,32,-105,54,83,-121,19,-78,-41,12,79,105,106,-20,-115,-28,-119,46,31,-26,5,-94,-92,-94,-57,40,127,24,65,28,-68,-67,-71,-34,2,86,114,121,-13,-108,-50,-112,41,30}, 176), com.pp.gossiphub.Guard.d(new byte[]{110,59,25,-29,-117,-119,-122,97,73,53,69,-94,-125,-123,-124,109,108,30,20,18,-15,-33,-70,-116,120,68}, 47))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,53,50,87,-72,-49,-24,-33,108,13,117,9,-82,-119,-90,-61,59,67,100,126,-32,-72,-71,-67,-38,58,-102,57,94,-81,-42,-14,-7,115,20,78,16,-88,-93,-83,-54,36,74,111,86,-25,-128,-21,-124,37,29,33,70,87,-2,-101,-30,91,122,31,116,23,-79,-76,-76,-43,42,81,119,98,-18,-117,-45,75,106,15,91,-57,-26,-125,-23,-125,37,44,32,121,81,-3,-102,-27,-102,63,10,55,81,-108,20,-77,-44,35,80,105,123}, 117), com.pp.gossiphub.Guard.d(new byte[]{10,12,-10,-37,-68,-102,114,18,19,31,-32,-35,-71,-52,45,10,5,7,-28,-51,-27,-78,98,78,52,5}, 89))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,75,-14,-106,-35,-113,40,3,44,77,-76,-55,-18,-41,102,2,73,3,-92,-66,96,-65,-40,37,92,124,119,-7,-98,-56,-106,50,51,51,84,-115,16,-81,-56,33,76,109,84,-23,-114,-64,-122,35,14,35,68,-65,-64,-103,-26,93,-76,-9,-84,-41,56,-41,-15,-46,-71,83,117,89,-16,-120,-27,-115,43,13,-29,-55,35,7,-90,-61,1,67,100,126,-32,-72,-75,112,-100,61,37,57,95,-102,-42,-13,-37,115,20,111,16,-87,-124}, 181), com.pp.gossiphub.Guard.d(new byte[]{61,-32,-51,-71,-98,41,123,51,7,-30,-63,-29,-96,120,80,94,45,14,-68,-109,-106,-113,54,23,103,-105,20,32,-32,-60,32,6,110,70,-84,-22,-65,-99,103,10,18,4,-12}, 110)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,18,86,115,107,-13,-107,-38,80,111,8,88,12,-84,-75,-87,-49,0,70,99,76,35,-62,-25,-13,95,126,27,64,27,-67,-66,-72,-47,56,85,114,75,50,-47,-10,-24,110,11,100,11,-84,-75,-88,-64,1,69,98,118,-30,-122,-51,-65,-40,2,92,125,74}, 89), com.pp.gossiphub.Guard.d(new byte[]{-118,-97,125,71,103,37,-22,-51,-83,-111,33,6,31,25,24,-15,-56,-6,-80,118,93,51,22,-32,-36,-96}, 203))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,123,-4,-99,-14,-103,62,5,54,83,-85,-45,-12,-33,112,9,113,13,-86,-76,-86,-50,15,71,96,68,36,-61,-28,-18,96,57,22,61,90,-91,-38,-1,-56,119,17,88,20,-75,-82,-79,-42,48,-114,45,74,-89,-54,-18,-23,103,0,125,4,-92,-81,-95,-58,-32,-66,93,122,104,58,-39,-2,-38,118,18,89,19,-76,-98,-80,-55,48,77,106,89,-22,-114,-55,71,102,3,118,3,-92,-76}, 191), com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-65,-117,127,78,118,55,-5,-36,-95,-123,48,9,110,33,-29,-56,-95,-55,94,70,42,16,-31}, 156))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,36,91,125,116,-8,-111,-8,-107,50,13,50,87,-96,-49,-23,-32,108,13,85,-55,-24,-127,-43,-123,35,60,34,70,-121,-1,-104,-16,92,123,28,117,24,-79,-120,-75,-46,20,82,119,90,-17,-120,-13,-116,45,18,-23,-64,75,80,107,68,99,5,102,-51,31,-71,-107,-68,-36,49,89,127,81,63,21,127,83,114,23,85,15,-88,-78,-84,-52,1,-124,40,65,-103,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-48}, 94), com.pp.gossiphub.Guard.d(new byte[]{46,-15,-38,-88,-115,56,96,55,3,-15,-109,-112,-120,96,78,61,30,-84,-125,-122,-97,38,7,119,-121,4,48,-16,-44,48,54,30,118,92,-38,-49,-83,-105,58,98,52,4}, 125)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-46,-106,51,43,51,85,-102,16,-81,-56,24,76,108,117,-23,-113,-64,-122,35,12,35,68,-71,0,-33,-8,-18,-68,91,124,101,-8,-112,-47,-107,50,29,50,87,-88,15,-82,-53,11,75,108,65,-24,-127,-38,-123,35,36,34,71,-107,-1,-103,-48,-100,61,37,57,94,-89}, 25), com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-9,-75,122,93,61,1,-79,-106,-17,-87,104,65,56,74,-64,-58,-83,-125,102,80,44,16}, 91))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,120,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-33,112,8,69,-51,35,11,-86,-49,7,71,96,77,-28,-123,-4,-127,38,47,94,122,113,-5,-100,-59,-104,49,9,-11,20,-75,-98,-79,-41,14,78,107,84,-21,-115,-60,-120,33,57,-27,4,-91,-79,97,-128,-39,51,93,123,118,-6,-97,-9,-105,48,11,52,85,-96,-47,-9,-18,-82,77,106,89,-22,-113,-35}, 191), com.pp.gossiphub.Guard.d(new byte[]{35,-20,-51,-48,-2,-46,60,126,52,28,-22,-48,-81,-43,86,92,61,2,-28,-113,-24,-51,64,68,41,2,-88,-15,-89,-119,113,70}, 98))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,103,30,-70,-79,-69,-36,55,88,113,72,-11,-110,-29,-110,54,61,47,72,-110,12,-85,-52,49,72,96,107,-27,-126,-36,-126,38,39,95,120,97,60,-37,-4,-43,120,17,104,21,-78,-76,-78,-41,58,79,104,83,-20,-115,-14,73,-96,-21,-80,-53,36,-61,-27,-58,-83,127,25,117,28,-68,-111,-71,-33,49,-97,-11,-33,51,-46,-9,-11,111,8,82,12,-84,-95,100,-120,33,57,37,67,-114,-62,-25,-49,-97,56,3,60,93,-80}, 161), com.pp.gossiphub.Guard.d(new byte[]{-38,-59,-90,-108,113,4,16,22,-32,-57,-38,-2,-65,101,75,59,10,-21,-105,-2,-71,98,29,114,64,114,47,93,-33,57,27,99,73,-93,-121,-121,-112,112,76,111,53,-31,-17}, 137)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-36,-104,49,41,53,83,-104,18,-79,-42,26,78,106,115,-21,-115,-50,-120,33,14,37,66,-69,2,-95,-58,-20,-66,93,122,103,-6,-98,-33,-105,48,27,52,85,-86,17,-80,-55,9,77,106,67,-22,-113,-44,-121,33,34,36,69,-105,-63,-25,-46,-98,59,35,59,92,-87}, 27), com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-9,-75,122,93,61,1,-79,-106,-17,-87,104,65,56,74,-64,-58,-83,-125,102,80,44,16}, 91))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,53,57,94,-65,-42,-13,-54,115,20,97,16,-88,-93,-83,-54,23,74,111,87,39,-58,-29,-56,99,5,64,0,89,-90,-35,-5,-10,122,31,71,-41,-10,-109,-57,83,114,23,125,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-10,-125,37,32,-32,63,88,-81,-36,-3,-17}, 124), com.pp.gossiphub.Guard.d(new byte[]{63,-9,-35,-91,-111,108,20,17,29,-2,-61,-69,-50,43,12,7,5,-22,-61,-25,-80,100,72,54,7}, 122))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,31,38,66,-119,-61,-28,-49,96,57,0,61,90,-85,-38,-2,-11,119,16,74,-44,-13,-108,-23,-112,40,35,45,74,-108,-54,-18,-17,103,0,89,-60,-29,-124,-19,-128,-39,32,93,122,124,-6,-97,-14,-105,48,11,52,85,-86,17,120,35,-8,-125,-20,11,-83,-114,101,-121,33,13,36,68,-87,-63,-25,-7,87,-67,-105,-5,26,-65,-67,-73,-48,10,84,116,121,60,-48,-23,-15,109,11,70,10,-81,-121,-89,-64,59,68,101,72}, 105), com.pp.gossiphub.Guard.d(new byte[]{-19,-80,-99,105,78,121,43,-29,-41,-78,-111,51,112,40,0,-18,-35,-66,-52,35,102,63,70,-89,-105,39,100,-112,16,116,80,86,-66,-106,-4,-70,111,77,55,90,-62,-44,-92}, 190)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,114,-10,-109,-53,-109,53,58,-16,15,-88,-72,-84,-52,21,73,111,96,-26,-125,-20,-125,36,25,-32,63,88,-114,28,-69,-36,5,88,112,113,-11,-110,-3,-110,55,8,-17,14,-85,-85,-85,-52,33,72,97,122,-27,-125,-60,-126,39,53,95,121,112,-4,-99,-59,-103,62,7}, 185), com.pp.gossiphub.Guard.d(new byte[]{2,23,-11,-49,-97,-99,-110,117,85,41,89,-66,-105,-111,-112,121,64,114,56,-2,-59,-85,-114,120,68,56}, 67))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,106,-18,-117,-39,-117,45,36,40,65,-66,-59,-30,-36,98,7,92,63,89,-102,-36,-3,-46,-71,-105,-9,22,-77,-69,-77,-44,57,80,105,80,-19,-118,-5,-118,46,37,39,64,-103,-60,-27,-35,-95,64,25,114,29,-69,-70,-70,-33,32,87,113,120,-12,-107,-51,81,112,9,93,-51,-20,-115,-25,-119,47,42,38,67,-85,-61,-28,-33,96,57,12,61,91,-102,26,-71,-34,37,86,115,97}, 177), com.pp.gossiphub.Guard.d(new byte[]{-26,-80,-98,97,64,42,67,-83,-127,-123,-79,-101,111,91,34,90,-37,-41,-72,-123,97,20,117,82,-35,-33,-84,-123,45,122,42,6,-4,-51}, 169))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-17,-106,50,57,51,84,-65,-48,-23,-48,109,10,123,10,-82,-91,-89,-64,26,-124,35,68,-71,-64,-104,-45,-99,58,36,58,94,-97,-41,-16,-23,-76,83,116,93,-16,-119,-16,-115,42,44,42,79,-94,-57,-32,-37,100,5,122,-63,40,83,72,115,92,123,29,126,-43,-9,-111,-3,-108,52,25,49,87,-87,7,109,71,-85,74,111,109,-25,-128,-38,-124,36,41,-20,0,89,-127,-35,-5,-10,122,31,119,23,-80,-117,-76,-43,56}, 25), com.pp.gossiphub.Guard.d(new byte[]{15,22,-5,-53,-84,-41,69,65,53,20,-9,-111,-110,-106,126,76,63,24,-86,-127,-124,-111,40,5,117,-127,2,50,-14,-22,-50,52,28,112,90,-40,-51,-93,-103,56,96,50,2}, 92)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-6,116,21,122,17,-74,-111,-82,-53,60,75,109,100,-24,-127,-38,-123,34,28,-18,-63,-32,-71,-85,-67,-37,4,90,126,127,-9,-112,-3,-108,53,10,-15,16,-87,-67,109,-116,45,63,41,78,-71,-58,-29,-36,99,5,76,0,89,-127,-35,-6,-43,-70,89,126,107,-10,-110,-45,-109,52,31,48,73,-74,13,-84,-51,15,73,110,120,-26,-126,-49,67,98,7,71,63,88,-75,-36,-3,-26,121,31,80,22,-77,-95,-77,-43,28,80,105,113}, 55), com.pp.gossiphub.Guard.d(new byte[]{37,-10,-42,-82,-64,-70,112,88,46,28,-29,-107,-8,-76,121,92,58,0,-78,-105,-16,-84,123,94,56,4,-25,-119,-113,-126,107,86,100,42,-20,-53,-91,-68,-118,114,78}, 100))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-73,-50,-22,-31,107,12,103,8,-95,-104,-91,-62,51,66,102,109,31,-72,-94,124,-101,60,11,56,80,-111,-43,-14,-34,114,22,87,15,-88,-97,108,-117,44,5,40,65,-72,-59,-30,-28,98,7,106,63,88,-93,-36,-3,-62,-71,-112,-101,-128,59,20,-77,-43,54,-99,47,73,-91,-52,-20,-52,105,15,97,-58,-27,-126,-19,-126,38,45,95,120,82,-4,-99,-28,-103,62,34,54,82,-103,-45,-12,-55,-80,79,104,120,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-53,-87}, 209), com.pp.gossiphub.Guard.d(new byte[]{21,8,-27,-47,-74,-63,76,122,72,56,16,-69,-8,-96,-120,118,69,38,84,-69,-2,-89,-34,47,31,-81,-20,24,-104,-7,-40,39,107,36,28,-93,-31,-96,-112,-42}, 70))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{29,50,-70,-8,-83,-125,121,21,4,31,-13,-56,-16,15,-88,-66,108,-117,44,17,40,64,-117,-59,-30,-55,98,7,127,63,88,-68,28,-69,-36,12,88,113,94,-11,-109,-34,-110,55,47,47,73,-128,-52,-19,-38,105,15,76,6,-93,-106}, 92), com.pp.gossiphub.Guard.d(new byte[]{97,118,126,60,-23,-49,-75,-39,72,91,55,12,-76,-107,-14,-94,96,74,43,9,-84,-24,-91,-121,124,85,41,9}, 32)))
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{-22,-40,-75,-98,113,71,58,24,-28}, 152).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{4,-23,-56,-22,-111,109,66,43,58,10,-77,-44,-78,-114}, 103).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{85,61,21,-4,-63,-78,-126,122,71,62,9,-7}, 54).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{55,28,-1,-97,-126,-114,119,106,45,6,-29,-57,-81,-55,69,77,37,12,-15,-30,-78,-86,-105,110,89,41}, 84).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{123,69,47,5,-32,-36,-65,-104,126,74,60}, 24).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{94,51,22,-76,-44,-95,-124,98,80,38,10,-26,-48,-73,-63,109,95,53,27,-2,-58,-91,-114,104,64,54}, 61).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{68,58,28,-5,-47,-94}, 52).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{34,15,18,-80,-51,-75,-107,52,83,57,26}, 65).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-77,-124,116,83,60,28,-11,-33,-72,-128}, 215).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-89,-57,111,70,43,0,-86,-57,-80,-128,103,112,80,57,19,-20,-44}, 140).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{9,-4,-54,-66,-110,118,84,51}, 126).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-14,-33,-94,-64,108,66,47,68,-24,-47,-86,-56,114,72,48}, 145).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{34,18,30,-28,-60,-67,-110,119}, 65).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-48,-67,-100,62,72,47,0,-23,-123,-87,-101,105,93,63,75,-27,-54,-81}, 179).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{85,33,13,-27,-44,-87,-79,-104,111,83,40,14}, 37).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-62,-76,-98,104,91,36,2,-91,-52,-69,-121,116,82,107,2,-30,-50,-83,-50,-101,121}, 54).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-5,-37,-72,-116,104,95,56,28,-2,-64,-80,-122}, 159).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-36,-78,-109,101,26,32,23,-16,-98,-85,-121,123,73,57,68,-19,-49}, 60).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,4,39,65,-120,-60,-27,-51,97,6,19,62,91,-91,-37,-4,-57,120,17,102,21,-77,-76,-78,-41,32,-113,46,75,-92,-53,-20,-42,104,0,89,5,-94,-115}, 106), com.pp.gossiphub.Guard.d(new byte[]{56,-32,-39,-19,-104,100,10,28,27,-30}, 112))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{33,71,88,48,29,123,55,-5,-52,-74,-108,126,21,6,28,-15,-38,-75,-101,46,101,37,31,-86,-126,-24,-88,118,64,42,67,-46,-64,-82,-70,-110,58,28,-69,-36,3,88,113,72,-11,-110,-7,-110,55,2,47,73,-118,12,-85,-52,30,72,96,97,-27,-126,-19,-126,38,39,95,120,77,60,-37,-4,-22,120,17,124,21,-78,-125,114,33,-64,-113,46,75,-96,-53,-20,-41,104,1,106,5,-94,-111,98,-127,38,5,94,123,78,-5,-99,-34,88,119,16,83,20,-75,-118,-79,-42,35,78,106,107,43,-54,-17,-5,-89,70,99,97,-29,-124,-34,-128,-40,21,-112,60,93,-94,-39,-2,-56,118,19,77,19,-75,-68,-80,-55,27,-115,44,77,-77,-55,-18,-53,102,2,67,3,-89,-123,74}, 193) +
                        com.pp.gossiphub.Guard.d(new byte[]{77,107,67,36,9,11,8,-17,-53,-73,-61,-30,-121,-20,-65,-40,35,-100,-119,-107,122,83,50,2,-26,-108,51,84,-80,-48,-24,-29,109,10,123,10,-81,-126,-89,-64,36,68,101,92,-31,-122,-74,-66,-37,52,-101,58,95,-67,-41,-15,-14,116,21,71,17,-73,-88,110,-115,42,7,42,78,-113,-57,-32,-2,100,4,69,-63,-32,-71,-71,-67,-38,1,90,126,117,-9,-112,-50,-108,53,12,49,86,-95,-50,-21,-56,107,13,66,-56,-25,-128,-3,-124,37,32,33,70,105,-2,-102,-47,-101,60,22,56,81,-88,21,-76,-43,52,81,118,80,-18,-118,-45,-117,45,46,-24,-90,118,85,40,26,-94,65,102,115,30,-69,-126,123,54,-10,-37,-68,-42,67,85,63,7,-12,-112,47,72,-85,-52,-19,-43,105,14,111,6,-96,-128,73}, 173) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,104,71,35,12,108,57,-3,-55,-96,-125,34,4,-93,-60,4,64,25,116,29,-70,-115,-70,-33,48,-105,54,83,-78,-45,-12,-50,112,8,81,13,-85,-84,106,-119,46,15,38,67,-70,3,-94,-57,22,127,25,90,28,-67,-120,-71,-33,16,86,115,115,51,-46,-9,-27,111,8,115,12,-83,-77,-87,-49,10,70,99,113,-29,-123,-52,-128,-39,41,93,122,68,-6,-97,-4,87,118,19,108,19,-75,-68,-80,-55,17,77,107,108,-22,-113,-44,71,-82,69,98,77,-30,-122,-51,-65,-40,50,92,125,68,-7,-98,-62,-106,50,57,51,84,-87,16,-81,-55,37,76,108,65,-23,-113,-31,79,-91,68,101,100,-31,-122,-105,-66,-37,46,91,124,108,56,-41,-16,-32,116,21,98,17,-73,-82,-82,-53,36,-118}, 176),
                        com.pp.gossiphub.Guard.d(new byte[]{73,-71,-106,-127,-107,99,18,118,60,-18,-37,-93,-113,99,10,27,7,-28,-51,-96,-112,35,106,40,20,95,-75,-99,-109,-117,127,87,120,39,-9,-37,-79,-97,53,17,-78,-17,26,-115,-68,-118,100,76,36,71,-25,-48,-80,-116,47,82,57,49,29,-18,-100,-84,-109,109,80,119,2,-3,-47,-13,-107,112,93,42,64,-121}, 120) +
                        com.pp.gossiphub.Guard.d(new byte[]{33,28,113,32,-26,-51,-90,-52,72,69,32,6,-12,-122,-86,-106,35,112,46,3,20,-5,-55,-81,-37,124,75,55,26,-74,-47,-90,-100,98,85,63,24,-32,-127,-20,-114,100,93,45,21,-90,-45,-91,-113,119,68,96,62,16,-7,-100,-81,-101,105,24,22,6,-27,-40,-86,-46,126,66,111,34,-30,-49,-96,-54,95,73,43,19,-32,-118,-55}, 19) +
                        com.pp.gossiphub.Guard.d(new byte[]{-73,-115,-30,-78,101,115,91,62,8,-69,-99,-118,-116,118,81,48,83,-77,-37,-65,-48,107,92,34,28,-17,-59,-66,-122,39,82,42,68,-31,-37,-79,-127,-116,109,29,47,15,-5,-34,-67,-124,54,86,56,22,-13,-33,-68,-106,46,5,57,27,-86,-35,-89,-57,107,68,60,67,-50,-41,-18,-1,-52,40,12,114,91}, 132)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-24,64,-83,-117,-121,-117,124,70,36,14,-91,-25,-85,-125,110,83,31,29,15,-23,-46,-87,-100,106,23,125,85,-37,-61,-73,-97,48,127,47,3,-23,-57,-19,-55,-24,-127,-36,-123,34,29,34,71,-86,-1,-104,-17,-100,60,61,-7,24,-79,-95,-75,-45,20,82,119,94,-17,-119,-54,-116,45,26,-23,8,-95,-75,-91,-62,41,66,103,80,-33,78,109,124,-101,60,21,56,81,-88,-43,-14,-33,114,23,98,-49,-18,-117,-42,-117,44,27,40,64,-127,5,-92,-59,4,65,102,103,30,-69,-112,-69,-35,30,-104,55,80,-122,20,-77,-44,20,80,105,113,-19,-117,-64,71,105,14,127,6,-93,-101,-93,-60,24,64,24,83,29,-70,-82,122,-103,62,14,54,83,-72,-45,-11,-10,112,10,106,-25}, 17) +
                        com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-64,-87,-122,-122,-117,106,76,50,64,80,-66,-5,-87,-98,118,25,119,87,-44,-38,-69,-128,102,17,-80,-55,34,77,107,108,-22,-113,-45,-121,33,34,-28,3,-92,-90,-96,-7,-28,125,27,86,26,-65,-93,-73,-48,43,84,117,92,-15,-106,-21,-114,42,39,-21,10,-81,-112,-89,-64,7,68,101,116,-31,-121,-78,-66,-37,51,91,124,71,56,-41,-16,-57,116,21,109,17,-74,-71,-82,-54,11,-117,-117,-103,120,75,63,69,100,5,71,1,-90,-70,-34,-5,-48,123,28,103,-40,48,116,58,27,-32,-58,-15,-79,99,66,106,76,107,12,111,8,-95,-103,-91,-62,43,66,100,68,-11}, 42) +
                        com.pp.gossiphub.Guard.d(new byte[]{47,73,-92,2,107,77,-59,-51,-79,-125,105,3,99,-126,39,37,95,120,87,-4,-99,-20,-103,62,31,-10,21,-78,-107,-78,-41,47,79,105,114,-20,-116,-51,73,104,1,116,5,-93,-92,-94,-57,45,127,25,90,28,-67,-120,121,-104,49,48,53,82,-69,-46,-9,-62,111,8,88,-52,-21,-116,-36,-120,33,22,37,67,-126,-62,-25,-56,95,126,27,83,27,-68,-107,-72,-47,20,-107,-13,-78,103,69,63,66,-54,-33,-91,-99,111,14,104,-121,32,9,36,68,-113,-63,-26,-16,-98,59,16,59,92,-96,-40,-15,-56,117,18,99,-46,-15,-106,-38,-114,43,28,43,77,-120,-56,-31,-50,-92}, 207),
                        com.pp.gossiphub.Guard.d(new byte[]{-66,-128,-19,-72,106,90,105,79,-53,-57,-80,-118,96,74,97,35,23,-1,-46,-81,-37,89,75,45,30,-27,-48,-90,-45,57,17,31,31,-21,-61,-20,-69,107,71,45,11,-95,-123,38,99,-106,1,33,42,10,-14,-111,-88,-125,119,91,36,86,-12,-63,-89,-99,124,81,59,7,-18,-51,-89,-122,112,6,77}, 143) +
                        com.pp.gossiphub.Guard.d(new byte[]{15,114,91,-54,-48,-69,-100,54,118,59,26,-4,-62,-16,-64,46,107,57,14,-26,-119,-25,-57,68,74,43,16,-10,-127,-87,-79,-34,121,78,52,10,-3,-41,-96,-104,53,85,61,22,-79,-60,-82,-98,45,109,59,26,-27,-47,-25,-119,119,4,1,13,-18,-45,-53,-2,-68,112,87,116,115}, 61) +
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-53,36,118,49,4,-96,-72,-14,-72,-118,126,86,126,88,-15,-39,-89,-44,95,87,39,21,-29,-114,-113,-107,123,75,58,27,-89,-114,-120,-123,123,2,13,22,81,-66,-116,-20,-53,51,25,126,87,-30,-38,-77,-108,126,84,112,46,-5,-39,-93,-58,78,91,33,17,-29,-124}, 198)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-81,-55,42,-126,-21,-51,69,73,50,8,-26,-52,-29,-95,115,89,79,42,18,-68,-10,-77,-105,125,69,118,33,-19,-48,-67,-98,126,15,101,77,-61,-37,-81,-121,40,119,39,11,-31,-49,-27,-63,-32,-71,-92,-67,-38,37,90,127,82,-9,-112,-25,-108,52,53,-15,16,-87,-71,-83,-53,12,74,111,70,-25,-127,-62,-124,37,18,-31,0,89,-115,-35,-6,-47,122,31,104,-41,-10,-109,-8,-109,52,15,48,73,-94,-51,-22,-39,-86,73,110,97,-26,-125,-4,-125,36,13,32,120,121,61,-36,-3,-23,-71,88,113,115,-11,-110,-52,-110,54,59,-30,14,-85,-108,-85,-52,54,72,97,127,-27,-125,-50,-126,39,53,-97,62,91,-91,-37,-4,-43,120,16,81,21,-79,-105,88}, 79) +
                        com.pp.gossiphub.Guard.d(new byte[]{-101,61,17,-10,-41,85,90,61,29,-31,-111,-1,-49,93,88,62,12,-17,-119,-25,-57,65,64,41,16,-94,65,102,115,30,-70,-69,-69,-36,2,88,112,113,53,-44,-11,-11,113,22,85,14,-86,-95,-85,-52,18,72,97,88,-27,-126,-19,-126,39,4,95,121,118,60,-37,-4,-63,120,17,84,21,-78,-91,-78,-42,29,79,104,66,-20,-115,-12,73,104,1,96,5,-94,-100,-94,-58,31,127,25,90,-36,90,74,41,20,-18,-106,53,82,-65,-46,-9,-50,-81,-30,-94,-113,96,10,31,9,-21,-45,-96,-60,-29,-124,-25,-128,-39,33,93,122,83,-6,-100,-4,125}, 123) +
                        com.pp.gossiphub.Guard.d(new byte[]{54,82,-67,29,114,86,-36,-54,-72,-120,96,12,106,-119,46,1,38,67,-69,-61,-27,-2,96,56,57,-3,28,-67,-120,-71,-33,16,86,115,89,-13,-107,-42,-112,41,28,-19,12,-83,-84,-87,-50,47,70,99,86,-29,-124,-44,64,87,126,27,114,27,-67,-76,-72,-47,57,85,114,77,-14,-105,-59,-113,41,32,44,77,-78,9,-88,-64,46,69,99,69,-30,-122,-26,118,94,125,26,72,-38,62,121,34,2,-6,-103,-121,-109,97,23,111,-114,43,20,43,77,-124,-56,-31,-52,101,2,124,2,-89,-127,31,-66,-37,9,91,124,81,-8,-112,-37,-107,50,44,50,86,-99,-49,-24,-35,108,12,65,9,-82,-107,102,-123,34,54,34,71,-80,-1,-103,-36,-100,61,18,-8}, 214),
                        com.pp.gossiphub.Guard.d(new byte[]{0,126,79,-38,-52,-68,-53,45,101,41,18,-24,-58,-84,-61,65,83,57,47,10,-14,-100,-106,-109,119,93,37,86,-63,-51,-80,-99,126,94,111,69,-83,-29,-69,-113,103,8,23,7,-21,-63,-81,-59,33,84,80,126,28,-23,-49,-75,-44,123,88,56,27,-15,-48,-90,-33,26}, 49) +
                        com.pp.gossiphub.Guard.d(new byte[]{-94,-127,-18,-67,101,72,33,73,-53,-56,-81,-117,119,3,109,65,-45,-22,-52,-70,-103,59,21,121,63,-14,-37,-90,-44,122,92,113,20,-3,-63,-67,-120,100,93,39,72,-26,-56,-95,-60,119,67,49,64,62,-18,-51,-80,-126,58,86,42,87,-38,-38,-73,-104,50,103,49,3,-5,-56,-30,-31}, 144) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,-86,-125,-105,-110,101,63,25,17,25,-19,-33,-75,-33,55,80,58,6,-77,-2,-76,-122,106,66,109,46,-14,-38,-88,-101,116,6,109,41,-30,-38,-31,-84,-119,48,29,110,75,-86,-112,-8,-47,54,102,36,22,-9,-43,-16,-68,107,65,41,8,-2,-58,-70,-58}, 101)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-40,-80,-99,-5,-73,123,76,54,20,-2,-107,-124,-102,124,17,26,14,-29,-115,-25,-53,69,89,45,9,-90,-11,-91,-115,103,77,103,127,-98,59,38,59,92,-89,-40,-15,-36,117,18,97,18,-74,-73,111,-114,43,59,43,77,-114,-56,-31,-56,101,3,68,2,-89,-112,31,-66,-37,15,91,124,83,-8,-111,-26,85,116,21,126,17,-74,-111,-82,-53,32,75,108,91,40,-57,-32,-29,100,5,122,1,-90,-77,-34,-6,-5,-69,90,127,107,55,-42,-13,-15,115,20,78,16,-88,-91,96,-116,45,18,41,78,-72,-58,-29,-3,99,5,76,0,89,-117,29,-68,-35,35,89,126,91,-10,-110,-45,-109,55,21,-38}, 65) +
                        com.pp.gossiphub.Guard.d(new byte[]{-86,-50,32,-119,-26,-90,107,74,44,18,-96,-80,-98,-115,-107,117,73,121,87,-73,-12,-70,-101,96,70,52,2,-4,-114,45,74,-89,-54,-18,-17,103,0,94,4,-92,-91,97,-128,-39,25,93,122,97,-6,-98,-43,-105,48,46,52,85,-84,-47,-10,-63,110,11,104,11,-83,-94,104,-121,32,29,36,69,-128,-63,-26,-55,-98,58,49,59,92,-74,-40,-15,-56,-75,84,117,84,-15,-106,-16,-114,42,51,43,77,-114,8,6,22,-11,-56,-70,-62,-31,-122,-109,-66,-37,34,-101,-106,-106,123,92,118,35,-11,-33,-89,-108,48,-49,-24,-53,108,13,117,9,-82,-113,-90,-64,32,-87}, 74) +
                        com.pp.gossiphub.Guard.d(new byte[]{-1,-103,-12,82,-69,-99,-118,-116,118,81,48,83,-77,82,119,86,-17,-120,-14,-116,44,53,41,79,-128,6,-91,-62,59,66,102,109,31,-72,-94,-68,-36,29,89,126,107,54,-43,-14,-11,114,23,120,15,-88,-97,-84,-51,31,-119,-32,7,-96,-117,-92,-60,15,65,102,112,30,-69,-126,-69,-36,12,88,112,123,-11,-110,-21,82,113,23,103,14,-86,-121,-85,-51,47,-127,-25,6,-93,-73,99,69,-64,-43,-53,-79,-48,72,90,42,94,-72,87,112,77,-12,-108,-33,-111,54,5,46,75,-77,-53,-20,-56,-88,71,96,112,-28,-123,-22,-127,39,18,94,123,99,-5,-99,-44,-104,49,6,53,83,-104,-46,-9,-62,-81,78,107,121,-21,-116,-7,-120,32,39,37,66,-85,3}, 31),
                        com.pp.gossiphub.Guard.d(new byte[]{91,-89,-120,-109,-121,117,4,100,46,-32,-43,-47,-67,-107,60,107,51,23,-72,-3,-73,-104,52,24,114,62,-32,-54,-96,-51,92,74,36,12,-28,-128,-26,-111,107,3,35,20,-12,-16,-109,-66,-109,117,84,60,27,-29,-104,-33}, 106) +
                        com.pp.gossiphub.Guard.d(new byte[]{72,-73,-104,-121,-97,118,95,115,49,-2,-39,-95,-99,45,3,107,58,-32,-58,-76,-58,42,4,1,13,-18,-45,-53,-69,-113,111,27,51,23,-72,-45,-92,-102,100,87,61,6,-2,-113,-81,-125,104,11,62,8,-8,-121,-121,-107,116,79,59,65,-17,-19,-98,-111,-109,120,81,121,46,-10,-38,-96,-111,61,56}, 122) +
                        com.pp.gossiphub.Guard.d(new byte[]{85,-85,-124,-106,-111,100,0,24,13,9,-3,-36,-65,-34,56,81,57,7,-76,-32,-90,-112,119,74,110,47,-11,-37,-85,-102,123,7,110,40,-27,-37,-30,-83,118,49,30,111,73,-85,-109,-7,-34,55,119,32,0,-4,-97,-123,-111,127,14,30,28,-18,-49,-83,-55}, 102)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{93,123,92,52,25,127,59,-9,-64,-70,-112,122,17,20,29,-17,-54,-93,-123,42,109,39,16,-24,-123,-17,-61,77,81,37,49,94,-51,-35,-75,-97,117,31,119,-106,51,46,51,84,-81,-48,-23,-60,109,10,121,10,-82,-81,103,-122,35,51,35,69,-122,-64,-103,-16,-99,59,60,58,95,-88,23,-74,-45,7,83,116,91,-16,-119,-2,77,108,13,102,9,-82,-103,-90,-61,40,67,100,83,32,-1,-104,-37,-100,61,2,57,94,-69,-42,-14,-13,-77,82,119,99,47,-50,-21,-23,107,12,86,8,-96,-83,104,-124,37,26,33,70,64,-2,-101,-59,-101,61,52,56,81,-125,21,-76,-43,43,81,118,67,-18,-118,-53,-117,47,13,-62}, 189) +
                        com.pp.gossiphub.Guard.d(new byte[]{-83,-53,35,-124,-23,-85,104,79,43,23,-93,-115,-31,-77,-117,127,80,53,21,-5,-103,-9,-41,81,80,57,0,-78,81,118,67,-18,-118,-53,-117,44,50,40,64,-127,5,-92,-59,5,65,102,69,30,-70,-79,-69,-36,2,88,113,72,-11,-110,-3,-110,55,20,47,73,-122,12,-85,-52,49,72,97,100,-27,-126,-43,-126,38,45,95,120,82,-4,-99,-28,89,120,17,112,21,-78,-116,-78,-42,15,79,105,106,44,106,58,25,-28,-34,-26,5,-94,-113,-94,-57,62,-65,-14,-78,-97,112,26,15,25,-5,-61,-80,-44,-13,-108,-9,-112,41,17,45,74,-93,-54,-20,-52,-115}, 77) +
                        com.pp.gossiphub.Guard.d(new byte[]{-113,41,4,-30,-53,45,122,60,6,-31,-64,-29,-61,-30,-121,-26,-65,-40,34,92,124,101,-7,-97,-48,86,117,18,107,18,-74,-67,-81,-56,18,76,108,109,-23,-114,-37,70,101,2,69,2,-89,-120,-33,-8,-49,124,29,79,-39,48,-41,-16,-37,116,20,95,17,-74,-128,-82,-53,50,75,108,124,-24,-128,-53,-123,34,27,-30,1,-89,-73,-34,-6,-41,123,29,127,-47,55,-42,-13,-25,-77,-107,-112,-123,123,65,96,56,-22,-38,-18,-56,-25,-128,-3,-124,36,47,33,70,85,-2,-101,-29,-101,60,24,-8,23,-80,-96,-76,-43,58,81,119,98,-18,-117,-45,-117,45,36,40,65,-74,-59,-29,-24,98,7,114,-1,30,-69,-87,-69,-36,41,88,112,119,-11,-110,-5,83}, 111),
                        com.pp.gossiphub.Guard.d(new byte[]{-120,-10,-41,66,84,36,83,-75,-3,-79,-102,96,78,36,75,-50,-37,-87,-128,105,75,100,39,-19,-42,-82,-1,-43,61,115,43,31,-9,-104,-121,-105,123,81,63,85,-79,-60,-96,-50,108,89,63,5,-92,-53,-88,-120,107,65,32,22,-81,-86}, 185) +
                        com.pp.gossiphub.Guard.d(new byte[]{9,116,89,-56,-34,-75,-98,52,112,61,24,-2,-36,-18,-62,44,120,62,8,-27,-50,-88,-124,36,12,98,38,-27,-14,-51,-3,-107,117,26,61,10,-8,-58,-79,-101,100,92,113,17,-31,-54,-19,-104,106,90,105,41,-9,-42,-87,-99,35,77,51,64,51,-15,-34,-73,-37,76,88,52,2,-13,-101,-34}, 59) +
                        com.pp.gossiphub.Guard.d(new byte[]{-108,-24,-59,81,80,39,65,-89,-52,-54,-68,-101,126,29,121,30,-8,-60,-11,-89,103,83,54,21,-81,-20,-76,-100,106,89,58,72,-81,-21,-92,-100,35,110,55,78,95,-84,-120,-20,-46,58,31,120,54,-29,-63,-69,-34,70,80,32,79,-35,-35,-87,-114,110,8}, 167)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{45,75,-84,4,105,79,-53,-57,-80,-118,96,74,97,55,30,-24,-40,-76,-108,118,93,98,59,-9,-58,-96,-45,65,69,49,1,-22,-115,-25,-53,69,89,45,9,-90,-11,-91,-115,103,77,103,127,-98,59,38,59,92,-89,-40,-15,-36,117,18,97,18,-74,-73,111,-114,43,59,43,77,-114,-56,-31,-56,101,3,68,2,-89,-112,31,-66,-37,15,91,124,83,-8,-111,-26,85,116,21,126,17,-74,-111,-82,-53,32,75,108,91,40,-57,-32,-29,100,5,122,1,-90,-77,-34,-6,-5,-69,90,127,107,55,-42,-13,-15,115,20,78,16,-88,-91,96,-116,45,18,41,78,-72,-58,-29,-3,99,5,76,0,89,-117,29,-68,-35,35,89,126,91,-10,-110,-45,-109,55,21,-38}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{-70,-34,48,-103,-10,-74,123,90,60,2,-80,-128,-18,-88,98,78,56,14,-15,-121,-23,-59,67,70,47,18,-96,127,24,113,28,-68,-67,-71,-34,12,86,114,115,51,-46,-9,-9,111,8,87,12,-84,-89,-87,-50,28,70,99,90,-29,-124,-17,-128,-39,58,93,123,112,58,-39,-2,-49,118,19,86,19,-76,-89,-80,-56,3,77,106,68,-22,-113,-10,71,102,3,98,3,-92,-98,-96,-8,-31,125,27,92,-38,88,72,39,26,-20,-108,51,84,-67,-48,-23,-48,-83,-32,-92,-119,98,8,17,7,-23,-47,-90,-62,-31,-122,-103,-66,-37,35,91,124,81,-8,-110,-14,127}, 90) +
                        com.pp.gossiphub.Guard.d(new byte[]{-34,-6,-43,-75,-102,-2,-81,118,64,48,83,-77,82,119,86,-17,-120,-14,-116,44,53,41,79,-128,6,-91,-62,16,66,102,127,31,-71,-70,-68,-35,55,-103,56,81,-112,-43,-14,-37,114,23,98,15,-88,-72,108,67,106,15,102,7,-95,-88,-92,-59,45,65,102,97,30,-69,-87,-69,-35,20,88,113,78,53,-44,-12,-38,113,23,100,14,-86,-118,98,74,105,14,84,-58,34,101,54,22,-18,-115,-21,-65,-115,59,27,-70,-33,32,87,113,120,-12,-107,-8,-111,54,16,46,75,-83,11,-86,-49,29,71,96,77,-28,-124,-49,-127,38,0,94,122,113,-5,-100,-23,-104,48,61,53,82,-95,18,-79,-42,26,78,107,92,-21,-115,-56,-120,33,14,-28}, 62),
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-51,34,117,33,47,94,-70,-16,-70,-113,119,91,63,86,-62,-43,-91,-105,121,95,35,10,-73,-32,-86,-103,125,8,20,18,-28,-54,-89,-62,42,0,112,46,24,-14,-101,-118,-104,118,82,58,82,-76,-57,-67,-47,113,90,58,2,-95,-56,-91,-121,102,66,37,17,-86,-87}, 196) +
                        com.pp.gossiphub.Guard.d(new byte[]{114,113,94,-51,-43,-72,-111,57,123,56,31,-5,-57,-13,-35,49,117,33,11,-1,-53,-78,-54,38,8,0,3,-24,-41,-29,-117,111,0,91,44,18,-20,-33,-75,-114,118,23,55,27,-16,-109,-90,-112,96,15,15,29,-4,-57,-77,-55,103,85,102,41,-21,-64,-87,-63,86,126,82,40,25,-75,-80}, 64) +
                        com.pp.gossiphub.Guard.d(new byte[]{-1,-59,42,124,59,2,-90,-126,-109,-126,116,68,103,127,24,-14,-50,-5,-83,120,78,50,86,-41,-51,-93,-109,98,67,111,70,-64,-51,-77,-54,69,94,105,70,-73,-111,-13,-53,33,6,31,31,8,-24,-44,-9,-83,121,71,118,38,-28,-42,-73,-107,49}, 204)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-43,54,-98,-17,-55,65,77,62,4,-22,-64,-25,-91,119,69,57,27,-95,-31,-42,-77,-35,55,27,21,9,-3,-39,-10,-91,117,93,55,29,-73,-113,46,75,-106,-53,-20,-41,104,1,108,5,-94,-111,-94,-58,7,-65,94,123,107,-5,-99,-34,-104,49,24,53,83,-108,-46,-9,-64,-81,78,107,127,-21,-116,-29,-120,33,22,-27,4,-91,-114,-95,-58,-63,126,27,112,27,-68,-117,120,-105,48,51,52,85,-86,-47,-10,-61,110,10,75,-53,-22,-113,-37,71,102,3,65,3,-92,-66,-96,-8,-11,-80,92,125,66,-7,-98,-24,-106,51,45,51,85,-100,-48,-23,-5,-83,76,109,83,-23,-114,-21,-122,34,35,35,71,-91,42}, 83) +
                        com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-42,-77,-100,-104,-107,112,86,36,86,-70,-108,-110,-97,124,95,111,65,-83,-21,-82,-121,122,8,-89,-64,41,68,100,101,-31,-122,-92,-66,-38,27,-101,58,95,-97,-41,-16,-17,116,20,95,17,-74,-76,-82,-53,50,75,108,71,-24,-127,-30,-123,35,40,-30,1,-90,-89,-34,-5,-2,123,28,79,24,-80,-69,-75,-46,60,82,119,78,47,-50,-21,-54,107,12,118,8,-96,-71,-91,-61,4,-126,-128,-112,-113,114,68,124,-101,60,21,56,81,-88,21,24,28,-15,-38,-16,-71,111,65,57,14,-86,73,110,65,-26,-125,-5,-125,36,9,32,122,90,23}, 64) +
                        com.pp.gossiphub.Guard.d(new byte[]{97,7,22,-16,-35,59,104,46,24,-1,-46,-15,-43,-12,-107,-12,-111,54,16,46,74,-109,-53,-19,-18,-88,71,96,93,-28,-124,-49,-127,38,0,94,122,123,-5,-100,-59,88,119,16,83,20,-75,-102,-79,-42,61,78,107,121,43,2,-87,-50,41,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,-6,-98,-43,-105,48,13,-12,19,-75,-103,-80,-56,37,77,107,77,35,9,-88,-63,21,-123,-29,-94,119,85,47,114,42,-4,-52,-4,-38,-7,-98,-17,-106,50,57,51,84,-69,-48,-23,-47,109,10,106,-54,-23,-114,-46,-122,35,12,35,69,-116,-64,-103,-63,-99,59,54,58,95,-88,-41,-15,-2,116,21,96,-47,-16,-119,-37,-115,42,27,42,78,-119,-57,-32,-51,-91}, 129),
                        com.pp.gossiphub.Guard.d(new byte[]{-94,-100,-15,-92,110,94,109,75,-57,-53,-68,-122,100,78,101,39,-15,-61,-69,-103,-33,95,84,49,91,-79,-103,-105,-121,115,91,116,35,-13,-33,-75,-125,41,13,56,4,-86,-56,-67,-109,105,8,39,12,-20,-49,-91,-68,-118,51,54}, 147) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,86,-73,-26,-68,-105,120,18,18,31,-26,-64,-66,-52,36,10,8,5,-22,-55,-27,-53,35,101,36,13,12,-66,-44,-78,-37,126,75,55,7,-14,-38,-93,-99,50,80,62,11,-82,-39,-83,-101,42,104,56,23,-22,-36,-28,-116,112,1,12,48,29,-10,-100,-115,-101,117,77,50,88,-97}, 89) +
                        com.pp.gossiphub.Guard.d(new byte[]{125,67,-84,-2,-71,-116,40,0,21,17,-27,-60,-89,-58,32,121,81,47,92,-56,-50,-72,-97,114,22,23,13,-29,-45,-94,-125,47,6,0,13,-13,-118,-123,-98,41,6,119,81,-77,-117,-31,-58,-33,95,72,40,20,-73,-19,-71,-121,54,102,36,22,-9,-43,-15}, 78)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{83,117,86,62,15,105,33,-19,-34,-92,-118,96,7,22,0,-22,-60,-73,-120,110,63,120,47,19,-24,-50,-7,-66,118,90,57,84,-72,-110,-98,-128,106,64,109,60,-22,-60,-84,-124,32,6,-91,-62,25,66,103,94,31,-72,-105,-68,-35,40,89,127,112,54,-43,-14,-28,114,22,87,15,-88,-125,-84,-52,13,73,110,87,38,-59,-30,-16,98,7,106,63,88,-83,28,-69,-36,53,88,113,72,-11,-110,-1,-110,55,2,-17,14,-85,-86,-85,-52,49,72,97,74,-27,-125,-60,66,97,6,44,-2,29,-70,-66,-70,-33,7,87,113,126,57,-45,-12,-55,112,9,113,13,-86,-78,-86,-50,5,71,96,112,36,-61,-28,-40,96,57,18,61,91,-100,-38,-4,-36,-99}, 179) +
                        com.pp.gossiphub.Guard.d(new byte[]{-47,-9,-57,-96,-115,-113,-124,99,71,59,71,-87,-123,-127,-115,103,83,39,38,94,-78,-100,-100,-97,116,75,119,-106,51,24,51,85,-106,-48,-23,-11,109,11,76,-54,-23,-114,-64,-122,35,62,35,69,-116,-64,-103,-59,-99,58,5,58,95,-74,-41,-16,-47,116,20,89,-47,-16,-119,-10,-115,42,41,42,79,-98,-57,-31,-24,100,5,109,1,-90,-95,30,-67,-38,61,90,127,71,-9,-111,-54,-108,52,53,-15,-79,127,94,33,21,-85,74,111,68,-25,-128,-5,68,-49,-51,-94,-117,-33,72,92,48,14,-1,-103,56,81,-80,-43,-14,-52,114,23,120,15,-85,-119,70}, 49) +
                        com.pp.gossiphub.Guard.d(new byte[]{-120,32,15,-21,-60,36,113,53,1,24,-5,-102,-4,27,-68,-97,-72,-47,41,85,115,108,-14,-106,-41,79,110,11,116,11,-83,-92,-88,-63,25,69,99,100,-30,-121,-36,127,-98,59,58,59,92,-79,-40,-15,-60,117,18,70,-46,57,-48,-23,-64,109,11,70,10,-81,-121,-89,-64,59,68,101,119,-31,-121,-78,-66,-37,36,-101,58,94,-80,-41,-15,-34,116,20,116,-40,48,-49,-24,-2,-84,-116,-117,-100,124,72,107,49,-27,-45,-27,-63,-32,-71,-122,-67,-37,22,90,127,82,-9,-112,-22,-108,53,19,-15,16,-87,-69,-83,-54,35,74,110,101,-25,-128,-38,-124,36,47,33,70,79,-2,-102,-41,-101,60,11,-8,23,-80,-96,-76,-43,34,81,119,110,-18,-117,-28,74}, 104),
                        com.pp.gossiphub.Guard.d(new byte[]{-67,-123,-22,-67,105,87,102,66,-56,-62,-73,-113,99,119,30,13,25,-11,-35,-84,-111,121,22,19,6,-4,-63,-91,-48,73,79,33,0,-85,-127,-23,-89,119,67,43,68,-45,-61,-81,-123,-109,57,29,40,20,-70,-40,-83,-125,121,24,55,28,-4,-33,-75,-116,122,3,70}, 140) +
                        com.pp.gossiphub.Guard.d(new byte[]{-91,-104,-11,-92,122,81,58,80,-52,-63,-92,-126,120,10,102,72,-62,-56,-96,-106,100,91,97,79,95,-39,-40,-79,-120,58,80,54,87,-14,-57,-69,-125,118,94,39,1,-82,-52,-94,-113,42,93,41,23,-90,-28,-76,-109,110,88,96,48,12,-67,-16,-76,-103,114,24,1,23,-7,-63,-74,-36,27}, 151) +
                        com.pp.gossiphub.Guard.d(new byte[]{-97,-27,-54,92,91,34,70,-94,-9,-73,-125,102,69,24,126,27,-13,-55,-6,-86,108,86,49,16,-76,-15,-85,-127,113,92,61,77,-92,-26,-85,-111,40,107,48,75,-92,-111,-9,-47,41,63,24,125,61,-18,-50,-74,-43,67,87,37,84,-64,-62,-76,-107,107,15}, 172)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{100,4,101,-49,32,56,114,60,9,-11,-39,-79,-40,83,83,48,4,-77,-31,-76,-111,47,106,36,26,-18,-40,-23,-61,39,105,53,1,-19,-126,-111,-127,-111,123,81,123,91,122,31,66,23,-80,-117,-76,-43,56,81,118,93,-18,-118,-53,75,106,15,95,7,-95,-94,-92,-59,44,65,103,88,30,-69,-116,123,-102,63,43,55,80,-65,-44,-11,-62,-79,80,105,66,-19,-118,-11,-118,47,4,39,64,-73,4,-93,-60,7,64,25,102,29,-70,-105,-70,-34,31,-105,54,83,-121,19,-78,-41,21,79,104,114,-20,-116,-63,68,104,1,126,5,-94,-100,-94,-57,25,127,25,80,28,-67,-81,121,-104,49,15,53,82,-65,-46,-10,-9,111,11,105,-26}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{90,126,80,57,22,22,27,-6,-36,-94,-48,32,14,2,20,-14,-51,-84,-122,39,9,101,35,-26,-49,-78,-64,31,-72,-111,-68,-36,29,89,126,108,-10,-110,-45,83,114,23,87,15,-88,-73,-84,-52,7,73,110,124,-26,-125,-6,-125,36,15,32,121,90,-3,-101,-48,90,121,30,111,22,-77,-74,-77,-44,7,80,104,99,-19,-118,-28,-118,47,22,-25,6,-93,-126,-93,-60,62,64,24,65,29,-69,-68,122,56,-24,-57,-70,-116,52,-45,-12,-35,112,9,112,-51,64,68,41,2,-88,-15,-89,-119,113,70,98,-127,38,57,94,123,67,-5,-100,-15,-104,50,18,-33}, 186) +
                        com.pp.gossiphub.Guard.d(new byte[]{104,0,111,-53,36,4,17,21,-31,-8,-37,-6,-36,-5,-100,-1,-104,49,9,53,83,-116,-46,-10,-9,-81,78,107,84,-21,-115,-60,-120,33,57,37,67,-124,-62,-25,-4,95,126,27,90,27,-68,-111,-72,-47,36,85,114,102,50,25,-80,-55,32,77,107,102,-22,-113,-25,-121,32,27,36,69,-105,-63,-25,-46,-98,59,4,-5,26,-66,-112,-73,-47,62,84,116,84,56,16,-81,-56,30,-116,-20,-85,124,92,40,75,-47,-59,-77,-59,33,-64,-103,-26,-99,59,54,58,95,-78,-41,-16,-54,116,21,115,-47,-16,-119,-37,-115,42,3,42,78,-123,-57,-32,-6,100,4,79,1,-90,-81,-34,-6,-9,123,28,107,-40,-9,-112,-64,-108,53,2,49,87,-114,-50,-21,-60,-86}, 136),
                        com.pp.gossiphub.Guard.d(new byte[]{-103,-23,-58,81,69,51,66,-90,-20,-34,-85,-109,127,83,122,61,-3,-46,-90,-43,71,86,51,81,-44,-58,-72,-120,126,11,97,73,-57,-41,-93,-117,36,115,35,15,-27,-13,-103,-3,-120,116,26,56,13,-29,-39,-8,-105,124,92,63,21,-20,-38,-29,-26}, 168) +
                        com.pp.gossiphub.Guard.d(new byte[]{-72,-121,-24,-73,111,70,47,67,-63,-50,-87,-79,-115,61,19,123,53,-31,-63,-80,-109,123,20,124,82,-42,-43,-94,-99,45,69,37,74,-19,-38,-88,-106,97,75,52,12,-95,-63,-47,-70,-35,104,90,42,89,-39,-57,-90,-103,109,19,61,3,-80,-29,-95,-114,103,11,28,8,-28,-46,-93,-53,14}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{105,87,-72,-30,-91,-112,52,20,1,5,-15,-56,-85,-54,44,77,37,27,-88,-12,-78,-124,99,70,98,35,-7,-17,-33,-82,-113,59,18,20,25,-17,-106,-103,-126,61,18,99,69,-65,-121,-19,-54,43,107,60,28,-24,-117,-111,-123,115,2,18,16,26,-5,-39,-3}, 90)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-57,81,-66,-102,-112,-102,111,87,59,31,-74,-14,-69,-128,97,88,32,79,-58,-52,-66,-119,101,91,104,76,-90,-22,-76,-122,108,1,16,62,16,-8,-48,-4,-38,-7,-98,-51,-106,51,10,51,84,-69,-48,-23,-36,109,11,76,-54,-23,-114,-48,-122,34,35,35,68,-81,-64,-104,-39,-99,58,11,-6,25,-66,-92,-74,-45,62,83,116,65,48,127,30,77,108,13,120,9,-81,-84,-90,-61,19,67,101,106,32,-1,-104,-57,-100,61,8,57,95,-112,22,-75,-46,21,82,119,72,-17,-120,-31,-116,44,45,-23,8,-95,-75,101,-124,37,39,33,70,96,-2,-102,-41,86,122,31,96,23,-80,-118,-76,-43,11,81,119,98,-18,-117,-39,75,106,15,113,7,-96,-119,-92,-60,5,65,101,123,-12}, 34) +
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,4,-27,-54,-23,-114,-26,-122,34,41,35,68,-79,-64,-103,-12,-99,58,26,58,95,-90,-41,-16,-4,116,21,122,-47,-16,-119,-21,-115,43,44,42,79,-99,-57,-31,-30,-92,-26,-84,-124,114,120,71,125,83,-69,-7,-74,-111,121,69,117,91,-77,-11,-76,-99,124,14,-83,-54,39,74,110,111,-25,-128,-34,-124,36,37,-31,0,89,-76,-35,-6,-32,122,31,112,23,-79,-72,-76,-43,52,81,118,65,-18,-117,-24,-117,45,34,-24,7,-96,-99,-92,-59,0,65,102,73,30,-70,-79,-69,-36,54,88,113,72,53,-44,-11,-64,113,22,112,14,-85,-70,-85,-51,14,-120,-122,-106,117,72,58,66,97,6,19,62,91,-94,27,22,22,-5,-36,-10,-93,117,95,39,20,-80,79,104,75,-20,-115,-11,-119,46,15,38,64,-96,41}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,54,25,-31,-50,42,96,46,28,-20,-60,-32,-58,-27,-126,-58,-126,39,10,95,120,75,-4,-99,-14,-103,63,48,-10,21,-78,-127,-78,-42,23,79,104,64,-20,-116,-51,-119,46,21,-26,5,-94,-113,-94,-57,62,127,24,90,28,-67,-112,-71,-34,41,86,115,76,51,26,-79,-42,33,78,106,97,-21,-116,-26,-120,33,24,37,66,-106,-62,-26,-19,-97,56,5,-4,27,-67,-111,-72,-48,48,85,115,85,59,17,-80,-55,29,-115,-21,-86,67,9,9,18,-14,-54,-28,-77,110,64,57,120,94,-75,92,125,66,-7,-98,-5,-106,50,53,51,84,-115,16,14,39,-83,-29,-123,-61,41,-56,-31,-54,101,3,78,2,-89,-113,-33,-8,-47,124,29,99,25,-66,-119,-74,-45,36,-109,50,87,-123,-49,-24,-35,108,12,75,9,-82,-113,103}, 114),
                        com.pp.gossiphub.Guard.d(new byte[]{-127,-31,-50,89,77,59,74,-82,-28,-90,-109,107,71,43,66,-58,-49,-52,-83,-108,108,27,18,24,-22,-43,-71,-121,52,24,114,62,-32,-54,-96,-51,92,74,36,12,-28,-128,-26,-111,107,3,45,17,-27,-15,-98,-68,-110,127,26,56,13,-29,-39,-8,-121,106,92,50,94,-123}, 176) +
                        com.pp.gossiphub.Guard.d(new byte[]{-25,-38,51,98,56,19,-28,-114,-120,-126,110,88,46,17,-89,-119,-27,-89,108,75,47,19,95,-79,-99,-101,-98,119,74,120,17,-28,-38,-71,-45,118,67,63,31,-22,-62,-69,-123,42,4,118,71,-14,-60,-76,-61,67,81,48,51,7,-67,-45,-87,-38,85,87,52,29,-75,-30,-78,-98,100,85,97,100}, 213) +
                        com.pp.gossiphub.Guard.d(new byte[]{124,64,-83,-1,-82,-122,108,75,51,70,-94,-24,-90,-108,100,76,24,126,27,-13,-55,-6,-75,125,65,51,25,-76,-15,-85,-127,113,92,61,77,-92,-26,-85,-111,40,107,48,75,-92,-111,-14,-47,41,63,24,125,8,-6,-54,-7,-33,86,127,117,53,-26,-58,-66,-48,95,66,44,21,-84,-118,-81,-121,117,6,4,45,-93,-61,-76,-108,-112,115,92,40,18,-11,-41,-7}, 79)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-82,-62,80,111,8,75,12,-83,-126,-87,-50,53,70,99,113,-29,-124,-32}, 19), com.pp.gossiphub.Guard.d(new byte[]{74,91,117,37,113,13,46,-50,-29,-12,-101,-71}, 168)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,25,42,79,-99,-57,-32,-60}, 109), com.pp.gossiphub.Guard.d(new byte[]{-13,-111,-66,87,126,30}, 191))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{101,3,110,-62,-31,-122,-103,-66,-37,35,91,124,81,56,31,97,85,-48,-46,-85,-126,57}, 133), com.pp.gossiphub.Guard.d(new byte[]{-111,-27,-96,98,91,50,64,47,-14,-36,-78}, 166))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-6,-110,54,22,-17,14,-85,-118,-85,-52,54,72,97,78,37,12,112,82,-95,-28,-34,-89,-114,53}, 21), com.pp.gossiphub.Guard.d(new byte[]{-69,-105,-26,-95,101,90,49,65,-48,-13,-33,-77}, 136))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-36,109,10,117,10,-81,-81,-89,-64,46,68,101,125,-31,-122,-127,-66,-37,27,91,124,87,56,31,26,28,-14,-42,-90,-104,125,74,103}, 48), com.pp.gossiphub.Guard.d(new byte[]{-15,-75,-99,127,77,49,26,-13,-107,-124,-97,115,95}, 189))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{42,3,-8,-39,-96,-104,111,71,55,6,-20,-48}, 77).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,67,40,30,-20,-49,-82,-119,106,67,54,74,-28,-51,-78,-109,-106,110,85,61,9,-8,-42,-86}, 178).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{40,15,-32,-55}, 79) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-112,-58,-30,-29,99,4,111,-64,31,-72,-123,-68,-35,37,89,126,69,-10,-110,-45,-109,52,36,48,72,-125,-51,-22,-12,-86,73,110,114,-26,-125,-12,-125,36,31,-32,63,88,-75,-36,-4,-3,121,30,80,-41}, 201), com.pp.gossiphub.Guard.d(new byte[]{-3,-67,-47,119,78,35,8,-84,-40,-81,-123,109,68,50,0,-32,-126}, 179)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,38,93,123,124,-6,-97,-11,87,118,19,100,19,-76,-114,-80,-55,54,77,107,102,-22,-113,-41,-121,33,46,36,69,-78,1,-96,-7,-57,125,26,65,26,-66,-75,-73,-48,14,84,116,117,63,30,97}, 96), com.pp.gossiphub.Guard.d(new byte[]{-122,-106,97,69,63,29,-25,-61,-85,-53,109,72,37,2,-90,-42,-91,-107,103,15,110,113}, 212))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-60,123,29,94,24,-79,-101,117,-108,53,30,49,87,-126,-50,-21,-61,107,12,119,8,-95,-77,-91,-62,5,66,103,74,-33,-2,-101,-27,-101,60,35,56,80,-101,-43,-14,-24,114,22,87,-63,32,3}, 62), com.pp.gossiphub.Guard.d(new byte[]{31,29,-8,-47,-80,-106,112,22,32,4,-77,-43,-80,-99,106,14,62,13,-3,-49,-25,-58,41}, 93)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-99,-94,-119,124,90,40,1,-92,-56,-96,-122,40,85,48}, 178), com.pp.gossiphub.Guard.d(new byte[]{70,-5,-34,-75,-111,97,78,109,25,-30,-10,-48,-14,-113,110}, 105), com.pp.gossiphub.Guard.d(new byte[]{-1,-100,108,68,34,68,-7,-36}, 208), com.pp.gossiphub.Guard.d(new byte[]{0,61,24,-93,-55,-93,-121,39,84,51}, 47),
                com.pp.gossiphub.Guard.d(new byte[]{10,50,6,-20,-59,-81,-83,-47,127,85,53,85,-22,-51}, 37), com.pp.gossiphub.Guard.d(new byte[]{-95,-55,-83,-97,107,6,41,3,-28,-118,-81,-112,119,14,34,54,16,-78,-49,-82}, 142), com.pp.gossiphub.Guard.d(new byte[]{57,81,53,7,-13,-98,-79,-117,108,2,45,27,-91,-53,-95,-119,41,86,49}, 22), com.pp.gossiphub.Guard.d(new byte[]{19,10}, 96)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-35,-72}, 174);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{23,-10}, 100).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-105,-77,-105,97,85,124,30,-2,-45,-82,-126,34,88,38,26,-90,-40,-73,-71,105,76,51,61,-14,-63,-55,-69,-94,126,90,57,18,-19,-57,-91,-38}, 184) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{77,-27,-63,-53,-65,-46,120,90,46,24,-73}, 98) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{82,60,89,-61,-105,-9,-43,57,87,114,86}, 59) + bDir + com.pp.gossiphub.Guard.d(new byte[]{24,126,32,-89,-101,-82,-111,125,89,118,16,-9,-37,-67,-47,55,97,1,50,-50,-22,-119,-94,93,119,97,94,-92,-58,-70,-120,116,63,14,102,92,-3,-45,-45}, 63) +
                com.pp.gossiphub.Guard.d(new byte[]{11,47,-39,-19,-108,-82,52,15}, 79) + dDir + com.pp.gossiphub.Guard.d(new byte[]{8,68}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{28,70,-92,-124,-18,-122,33,2,27,26,60,-56,-6,-123,-67,58,23,11,85,-78,-107,-14,-75,81,123,15,50,-56,-106,-19,-58,108,70,50,4,-85,-42,-79,-124,114,48,14,114}, 71) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-91,-85}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{47,3,-92,-8,-30,-64,32,50,90,125,94,-65,-2,-104,-84,86,105,17,86,-77,-17,-22,-48,123,70,40,2,-85,-49,-86,-128,104,6,98,42,-52,-3,-122,-95,-78,91,26,103,91,-1,-63,-79,-125,54,5,111,83,-12,-40,-38}, 70) +
                com.pp.gossiphub.Guard.d(new byte[]{-47,-94,-50,107,67,57,9,-20,-123,-76,-110,106,84,99,69}, 176) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-125,-29,-36,46,68,90,40,82,-14,-50,-74,-107,56,5,104,83,-91,-71}, 164) +
                com.pp.gossiphub.Guard.d(new byte[]{21,22,58,-96,-104,-13,-119,109,89,35,86,-72,-41,-13,-41,100,10,106,9,-83,-114,-17,-82,72,124,6,57,-63,-122,-29,-48,63,15,91,59,11,-77,-43,-81,-107,116,30,92}, 64) +
                com.pp.gossiphub.Guard.d(new byte[]{108,118,88,-16,-109,-11}, 55) + bDir + com.pp.gossiphub.Guard.d(new byte[]{48,77,53,29,-23,-33,-67,-89,103,68,48,18,-32,-107,-15,-83,47,8,107,76,-24,-38,-23,-59,102,64,101,67}, 31) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-103,-90,-100,114,64,52,20,-48,-34,-65,-119,109,89,102,70,-96,-122,-25,-64,71,99,21,33,32,-38,-110,-81,-109,123,75,61,19,-55,-59,-90,-106,116,66,127,77,-82,-97,-14,-60,110,76,62,72,-24,-48,-88,-113,34,93,60,127,10,-17,-55,-66,-16}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{79,19,127,21,-80,-120}, 20) + bDir + com.pp.gossiphub.Guard.d(new byte[]{106,2,-22,-50,-92,-109,-40,62,96,124,93,-68,-103,-69,-121,54,24,53,21,-78,-106}, 69) + bDir + com.pp.gossiphub.Guard.d(new byte[]{61,87,57,3,-21,-34,-29,-59,45,9,106,67,-62,-28,-112,-94,93,101,111,57,23,-15,-39,-88,-43,59,24,101,72,-70,-48,-74,-124,62,94,58,2,-31,-116,-73,-106,41,92,53,19,-32,-82}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{111,115,95,-1,-112,-19,-54,88,101,15,72,-87,-11,-25,-64,35,4,32,10,-18,-41,-47,-2,-48,78,27,126,44,-47,-13,-10,-41,48,119,19,37,-47,-16,-118,-62,127,67,43,27,-19,-61,-103,-107,118,70,36,18,-94,-65,-100,-7,-72,90,110,24,39,-45,-103,-77,-99,127,87,34,82,-81,-100,-13,-61,111,79,63,71,-23,-45,-87,-120,35,94,61,64,11,-20,-56,-71,-15}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{-86,-128,106,73,33,68,-76,-107,-16,-64,-35,58,121,29,47,-37,-26,-100,-40,101,93,53,1,-9,-43,-113,-97,124,72,42,24,-88,-119,-22,-61,66,100,16,34,-35,-27,-17,-71,-105,113,89,40,88,-71,-118,-23,-39,113,81,37,93,-1,-59,-93,-126,45,80,55,74,-3,-38,-78,-125,15}, 201) +
                com.pp.gossiphub.Guard.d(new byte[]{-4,-42,-80,-109,127,26,111,78,-89,-106,-9,-48,87,115,5,49,-48,-22,-30,-97,99,75,59,13,-29,-7,-75,-106,102,68,50,66,80,-76,-109,-92,-106,118,25,106,73,-71,-47,-79,-123,61,95,37,3,-30,-115,-80,-105,42,93,58,18,-29,-81}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-46,-72,-128,46,10,30,46,-39,-3,-121,-75,67,122,11,40,-91,-85}, 146)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-47,-11,-121,-77,78,116,114,73}, 149) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-72,-76}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{13,85,-75,-109,-1,-107,48,13,106,41,-51,-1,-117,-74,76,5,102,56,-92,-123,-28,-63,68,94,106,28,35,-33,-121,-2,-41,115,87,33,21,-68,-57,-94,-107,125,1,125,67}, 86) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-66,-78}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{23,-5,-100,-128,-38,56,24,122,18,-75,-106,-9,-74,80,100,14,49,-55,-114,-21,-73,50,8,51,14,-32,-54,-29,-121,98,72,80,126,90,-46,-12,-123,-66,89,122,19,82,-81,-109,-73,-119,121,91,110,93,-73,-117,-84,-128,2}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{79,49,91,-73,-53,-66,-41,49}, 61) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-23,-51,42,13,106,4,-29,-61,-81,-105,36,14,50,65,-89}, 206) + bDir + com.pp.gossiphub.Guard.d(new byte[]{48,77,53,29,-23,-33,-67,-89,103,68,48,18,-32,-107,-15,-41}, 31) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-8,-112,124,88,54,1,-74,-70}, 215) +
                com.pp.gossiphub.Guard.d(new byte[]{34,-72,-102,-78,-43,54,23,22,48,-60,-18,-111,-87,35,88,34,8,-6,-62,-94,-70,116,81,39,7,-13,-67,-98,-128,-36,61,28,121,27,-25,-106,-8,-107,117,18,115,84,-53,-17,-103,-83,84,110,102,27,-17,-57,-73,-127,103,125,49,18,26,-8,-50,-13,-43,56,25,127}, 121) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-24,-107,109,69,49,7,-27,-1,-49,-84,-104,122,72,117,94,-72,-123,-24,-38,112,86,36,94,-2,-38,-94,-127,44,87,54,73,-4,-43,-77,-128,14}, 199) +
                com.pp.gossiphub.Guard.d(new byte[]{125,101,73,-25,-126,-29,-60,-69,95,105,29,36,-34,-106,-66,-98,122,80,39,81,-78,-20,-16,-55,40,13,47,27,-86,-124,-87,-127,38,7,96,39,-61,-11,-127,-128,-70,50,90,50,22,-4,-53,-8,-40,55,20,116}, 38) + bDir + com.pp.gossiphub.Guard.d(new byte[]{10,34,10,-18,-60,-77,-16,-39,61,14,101,85,-3,-35,-95,-39,123,65,63,30,-79,-52,-77,-50,121,94,62,15,-125}, 37) +
                com.pp.gossiphub.Guard.d(new byte[]{120,95,51,21,-71,-97,-107,-73,86,127,6,34,-50,-1,-124,-55,7}, 29)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-31,-120}, 204), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{120,14,41,-96,-103}, 61)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{112,16,51,-60,-5,-99,-77,68,97}, 50))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{22,-75,-46,43,82,118,119,-17,-120,-32,76,107,12,101,8,-96,-85,-91,-62,44,66,103,94,31,-72,-88,-68,-35,28,89,126,93,54,-43,-14,-53,114,23,123,15,-88,-97,109}, 54), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{88,-28,-41,-93,-111,51,80,48,19,-28,-53,-87,-52,126,90,104}, 120))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{65,119,2,36,-64,-4,-120,-77,68,97}, 19))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-95,-91,-62,46,-126,33,70,79,-2,-101,-29,-101,60,1,56,80,-101,-43,-14,-20,114,22,91,15,-88,-99,108,-117,44,17,40,65,-83,-59,-30,-47,-93,-127,32,121,113,-3,-102,-51,-102,63,16,-9,22,-77,-93,-77,-43,22,80,105,64,45,-52,-19,-7,105,14,109,6,-94,-93,-93,-60,41,-128,95,120,104,-4,-99,-22,-103,63,54,54,83,-68}, 139), com.pp.gossiphub.Guard.d(new byte[]{-60,-41,-93,-111,51,64,52,3,-5,-63,-65,-119,111,11,105,36,-26,-45,-85,-121,107,2,38,1,18,-5,-99,-78,-108,109}, 151))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{1,33,-46,-18,-118,-87,66,125,23}, 79))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,105,-18,-117,-37,-117,45,46,-24,7,-96,-119,-92,-60,15,65,102,112,30,-69,-126,-69,-36,12,88,113,112,-11,-110,-7,82,113,22,103,14,-85,-109,-85,-52,33,-119}, 177), com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-9,-108,116,87,56,7,-31,-112,-87,-127,120,66,47,74,-16,-51,-77,-58,-25,-92,-41,66,-11,-63,-49,-2,-65,125,88,49,12,-24,-105,-80,-100,102,64,38}, 153))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{122,28,45,-42,-15,-126,-85}, 52))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,33,53,83,-108,-46,-9,-34,111,8,82,12,-83,-107,105,-120,33,33,37,66,-85,-62,-25,-40,-97,57,48,60,93,-123,-39,-2,-59,-74,85,114,95,-14,-105,-18,79,110,11,67,11,-84,-68,-88,-63,42,69,98,93,-30,-121,-16,127,-98,59,47,59,92,-77,-40,-16,-15,117,18,123,-46,-15,-106,-38,-114,43,28,43,76,-73,8,-89,-64,45,68,100,101,-31,-122,-72}, 120), com.pp.gossiphub.Guard.d(new byte[]{0,7,-24,-63,-29,-122,96,84,94,126,27,-13,-41,-66,-100,106,23,56,26,-32,-109,-76,-98,101,65,42,77,-92,-60,-70,-116,102,7,33,4,-23,-58,-30,-114,110,124,91,125,26,-14,-56,-86,-116,62}, 71))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,4,51,85,-112,-48,-23,-15,-83,76,109,64,-23,-114,-7,-122,35,20,35,68,-81,-64,-103,-31,-99,58,13,58,95,-80,23,-74,-45,50,83,116,78,-16,-119,-26,77,-92}, 118) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-109,-113,-112,106,29,44,30,-24,-44,-79,-124,101,92,59,29,-78,-61,-75,-98,123,68,62,14,-18}, 193))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{95,-4,-41,-66,-104,110,71,102,10,-18,-56,-22,-105,118}, 112), com.pp.gossiphub.Guard.d(new byte[]{116,9,-32,-53,-93,-109,120,27,43,16,-8,-34,-32,-99,120}, 91), com.pp.gossiphub.Guard.d(new byte[]{49,78,62,18,-12,-106,-85,-126}, 30), com.pp.gossiphub.Guard.d(new byte[]{61,66,37,64,-20,-60,-94,-60,121,92}, 18),
            com.pp.gossiphub.Guard.d(new byte[]{28,36,20,-2,-53,-95,-97,35,73,35,7,-89,-44,-77}, 51), com.pp.gossiphub.Guard.d(new byte[]{-98,-76,-114,122,76,99,10,-18,-53,-25,-116,117,80,107,1,-21,-49,-17,-84,-117}, 177), com.pp.gossiphub.Guard.d(new byte[]{29,53,17,-5,-49,-30,-115,111,72,102,9,-9,-119,-89,-115,109,13,50,21}, 50), com.pp.gossiphub.Guard.d(new byte[]{-23,-52}, 154)
        };
        for (String sp : suPaths) {
            try {
                if (!com.pp.gossiphub.Guard.d(new byte[]{64,39}, 51).equals(sp) && !new java.io.File(sp).exists()) continue;
                Process p = Runtime.getRuntime().exec(new String[] { sp, com.pp.gossiphub.Guard.d(new byte[]{-85,-58}, 134), com.pp.gossiphub.Guard.d(new byte[]{79,33}, 38) });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                p.waitFor();
                if (sb.toString().contains(com.pp.gossiphub.Guard.d(new byte[]{26,-25,-55,-15,-37}, 111))) return sp;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private volatile boolean identityResetRunning = false;

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{50,27,-32,-63,-72,-128,103,79,63,14,-28,-40}, 85)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,82,28,-67,-67,121,-104,49,41,53,83,-110,-46,-9,-62,111,8,82,12,-83,-107,105,-120,33,10,37,67,-114,-62,-25,-49,-97,56,17,60,93,-93,-39,-2,-55,118,19,100,-45,-14,-105,-59,-113,40,29,44,77,-82,-55,-17,-32,-90,-30,-85,-112,113,72,48,127,54,-4,-50,-71,-107,107,24,-73,-48,39,84,117,76,-15,-106,-56,-114,43,20,43,77,-114,-56,-31,-50,101,3,78,2,-89,-104,31,-66,-37,25,91,125,116,-8,-111,-7,-107,50,13,50,87,-123,-49,-23,-32,108,13,85,9,-82,-104,-90,-61,41,-125,34,71,-91,-1,-104,-29,-100,61,47,57,94,-77,-42,-14,-13,-77,82,119,73,-17,-120,-31,-116,44,45}, 159), com.pp.gossiphub.Guard.d(new byte[]{50,-12,-46,-36,-74,-100,111,94,122,62,-9,-60,-91,-100,100,19,26,16,-30,-51,-95,-97,44,71,35,10,-19,-55,-75,-128,36,87,45,65,-11,-15,-46,-78,-97,112,26,27,25,-7,-106,-109,-99,107}, 98))));
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-127,-61,-28,-2,96,56,53,-3,28,-67,-106,-71,-33,26,86,115,91,-13,-108,-17,-112,41,6,-19,12,-83,-127,-87,-50,56,70,99,113,-29,-123,-52,-128,-39,38,-99,60,93,-119,25,-72,-47,55,85,114,76,-14,-105,-3,-113,40,19,44,77,-115,-55,-18,-33,-90,69,98,83,-30,-121,-1,-65,-40,37,92,124,125,-7,-98,-56,86,-67,-26,-68,-99,101,25}, 198), com.pp.gossiphub.Guard.d(new byte[]{100,89,-57,-45,-95,-48,78,91,57,3,-85,-24,-88,-122,39,96,44,28,-93,-118,-109,-113,-112,106,20}, 85))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{107,55,24,-30,-107,52,85,-76,-47,-10,-48,110,10,83,11,-83,-82,104,-121,32,32,36,69,-99,-63,-25,-44,-98,59,18,59,93,-98,-40,-15,-23,117,18,108,18,-73,-91,-81,-56,32,76,109,84,-23,-114,-21,-122,34,35,-29,2,-89,-104,-33,-8,-47,124,29,79,25,-66,-120,-74,-45,15,83,117,112,48,-49,-24,-35,108,13,117,9,-82,-97,-90,-62,3,67,100,126,32,-1,-104,-28,-100,61,32,57,95,-102,-42,-13,-17,115,21,86,-54,5}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-70,-5,88,119,16,66,20,-76,-75,-79,-42,33,-114,45,74,-86,-54,-18,-17,103,0,90,4,-91,-100,109,64,44,-51,-4,-107,-65,58,17,25,25,-14,-57,-69,-102,118,17,25,43,-89,-127,-20,-86,110,9,1,35,-86,-123,-123,-109,114,114,37,43,55,-7,-100,59,92,-118,24,7,26,-12,-51,-13,-75,112,93,42,29,-83,76,109,127,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-24,-99,57,31,-48}, 27) +
                com.pp.gossiphub.Guard.d(new byte[]{-114,11,8,-23,8,-95,-114,-91,-62,39,66,102,97,31,-72,-107,124,-101,60,60,56,80,-101,-43,-14,-36,114,23,110,15,-88,-72,-84,-51,52,73,110,110,-26,-125,-20,-125,37,44,32,121,97,-3,-101,-36,90,-34,-35,-70,-123,53,8,110,82,-91,-128,-1,-50,-19,-118,-40,74,-52,-58,-94,-108,98,93,99,94,-68,-128,-116,-18,-51,60,-37,-4,-55,120,17,104,21,-78,-91,-78,-42,17,79,104,69,44,3,-86,-49,34,71,97,100,-28,-123,-14,-127,39,20,94,123,84,-5,-99,-46,88,119,16,121,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-31,-120,33,7,-27,4,-91,-102,-95,-57,-8,126,27,113,-37,-6,-97,-24,-105,48,10,52,85,-86,-47,-9,-30,110,11,83,11,-83,-94,-88,-63,54,-123,36,69,-105,-63,-26,-17,-98,59,16,59,93,-98,-40,-15,-34,-75,84,117,90,-15,-106,-15,71,109,9,111}, 108),
                com.pp.gossiphub.Guard.d(new byte[]{20,6,-22,-36,-76,-104,99,67,39,15,-89,-44,-96,-105,102,86,50,64,30,-21,-55,-77,-106,123,77,49,20,-9,-39,-72,-118,50,71,57,14,-82,-1,-93,-124,126,19,66}, 81) +
                com.pp.gossiphub.Guard.d(new byte[]{97,34,99,-64,-72,127,80,57,91,-18,-53,-71,-108,115,70,120,83,-63,-30,-111,-90,74,13,100,42,-28,-51,-70,-120,111,65,100,42,-58,-120,-20,-1,-65,121,28,18,62,-75,-104,-106,-122,101,103,54,6,-40,-44,-17,-56,45,124,39,11,-16,-120,-128,-121,104,65,48,66,-32,-43,-53,-79,-48,112,84,61,16,-10,-103,-36}, 131) +
                com.pp.gossiphub.Guard.d(new byte[]{-97,28,25,-6,-78,125,82,38,85,-45,-42,-65,-126,48,19,115,77,-72,-101,-6,-55,46,7,3,11,-31,-47,-91,-104,32,35,3,125,79,-85,-118,-7,-111,121,22,59,17,-28,-110,-80,-109,108,65,56,2,-1,-118,-31,-116,104,6,43,11,-9,-126,-77,-123,-116,106,82,46,30,-70,-42,-76,-109,54,83,56,18,-11,-42,-75,-117,46,94,45,29,-17,-128,-26}, 125)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-15,115,20,78,16,-88,-91,109,-116,45,26,41,78,-72,-58,-29,-36,99,5,70,0,89,-127,29,-68,-35,44,89,127,118,-10,-109,-28,-109,53,48,-16,15,-88,-108,-84,-51,16,73,111,106,-26,-125,-33,-125,37,38,-18,-15,-48}, 54), com.pp.gossiphub.Guard.d(new byte[]{12,10,-4,-50,-81,-109,119,95,119,23,-32,-64,-68,-97,112,68,38,13,-83,-34,-92,-123,125,8,53,3,-10,-63,-73,-52,47,14}, 95)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-108,-47,-10,-61,110,11,114,11,-84,-103,104,-121,32,21,36,69,-67,-63,-26,-25,-98,58,59,59,92,-122,24,-73,-48,0,84,117,66,-15,-105,-50,-114,43,4,-21,-62,91,71,40,18,-84}, 212), com.pp.gossiphub.Guard.d(new byte[]{117,35,72,-42,-42,-84,-63,65,106,74,50,92,-39,-37,-73,-40,81,95,45,84,-69,-32,-66,-97,123,7}, 39))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,114,29,-70,-109,-70,-34,21,87,112,82,52,-45,-12,-28,112,9,126,13,-85,-86,-86,-49,32}, 160), com.pp.gossiphub.Guard.d(new byte[]{103,47,13,-14,-59}, 36)));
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
        if (identityResetRunning) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,126,13,-86,-108,-86,-49,48,71,97,98,-28,-123,-35,65,96,57,57,61,90,-65,-38,-1,-57,119,16,123,20,-75,-107,-79,-41,2,78,107,67,-21,-115,-50,72,103,0,95,4,-91,-112,-95,-58,-28,126,26,91,-41,58,-39,-2,-8,118,19,65,19,-76,-82,-80,-56,15,-115,44,77,-113,-55,-18,-51,102,2,67,3,-92,-76,-96,-8,-13,125,26,108,26,-65,-122,119,-106,51,33,51,84,-95,-48,-24,-17,109,10,99,-60,39,6}, 144), com.pp.gossiphub.Guard.d(new byte[]{69,83,38,17,-25,-110,-80,-100,125,75,44,8,-14,-118,-96,-122,39,86,55,11,-28,-48,-92,-109,-116,50,29,44,23,-1,-40,-85,-110,54,66,53,26,-26,-97,-2,-63}, 23)));
            return;
        }
        identityResetRunning = true;
        btnRun.setEnabled(false);
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,76,8,-95,-71,-91,-61,8,-126,33,70,79,-2,-101,-29,-101,60,1,56,80,-111,-43,-14,-20,-78,81,118,86,-18,-117,-42,-117,45,36,40,65,-99,-59,-29,-28,-94,-119,32,120,85,48,-36,-4,-35,121,31,113,-42,-11,-110,-21,-110,54,55,47,72,-104,-52,-20,-19,105,14,111,6,-94,-87,-93,-60,32,-119,-111,-16,-45}, 139), com.pp.gossiphub.Guard.d(new byte[]{7,16,-16,-52,-30,-77,101,108,91,41,8,-14,-44,-66,-40,86,90,57,84,-38,-10,-94,-48,39,27,96,93,-69,-39,-32,-58,41,8}, 70)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{104,44,22,-7,-33,-69,-109,51,65,48,22,-22,-114,-65,-125,100,94,105,11,-21,-61,-92,-118,118,82,97,72,17,-15,-99,-67,-117,106,25,45,25,-1,-37,-89,-121,115,93,60,70,-96,-125,-30}, 58));
        tvLog.setTextColor(0xFF0F172A);
        new Thread(() -> {
            String suBin = findSuBinaryPath();
            if (suBin == null) suBin = com.pp.gossiphub.Guard.d(new byte[]{-62,-91}, 177);
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,60,21,-3,-55,-88,-117,106,71,44,27,-87,-63,-86,-105,112,75,49,8,30,-20,-33,-77,-119}, 213);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-83,-105,-12,-99}, 136), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{-123,-65,84,15,118}, 213) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{26,86}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-4,-113,-88,87,113,105,84}, 154) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-108,-40}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-27,-24,-127,-75,89,99,103,94}, 129) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{122,118}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{43,-44,-8,-124,-75,76,108,106,82,-67,-35,-73,-46,35,14,96,10,-24,-38,-28,-124,124,68,43,79,-113}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{127,90,41,28,-72,-107,-14,-96,93,119,13,62,-59,-5,-20,-51,101,69,106,67,-86,-46,-81,-127,57,19,96,75,-87,-65,-123,-26,-36,49,19,121,29,-12,-34,-70,-44,52,124,30,47,-35,-31,-126,-72,84,127,0,44,-73,-127,-2,-60,102,90,40,20,95,-81,-122,-25,-37,127,74,57,20,-100}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{71,40,68,-27,-51,-77,-125,-102,51,78,40,20,-22,-103,-6,-45,70,126,19,81,-78,-113,-1,-117,107,91,99,5,-1,-59,-92,-57,52,27,98,82,-120}, 38) +
                com.pp.gossiphub.Guard.d(new byte[]{24,-22,-122,-90,-120,102,67,51,64,93,-70,-19,-105,-68,56,25,102,88,-14,-48,-94,-36,124,68,60,3,-82,-97,-14,-51,59,35}, 104) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-118,118,3,6,37,-55,-51,-98,-76,-110,59,24,118,28,-10,-62,-76,-37,119,83,37,17,-96,-118,-99,-89,76,8,105,74,-88,-62,-92,-112,98,13,52,19,26,-20,-110,-20,-44,62,105,19,48,-76,-107,-10,-36,118,80,36,14,-95,-40,-65,-114,120,118,44,2,-87,-107,-21,-57,82,106,7,125,69,-67,-40,-76,-16}, 198) +
                com.pp.gossiphub.Guard.d(new byte[]{103,70,-34,-124,-18,-122,33,2,27,26,57,-43,-23,-8,-39,69,23,42,9,-76,-48,-67,-97,100,70,32,24,-23,-95}, 71) +
                com.pp.gossiphub.Guard.d(new byte[]{-76,-109,-96,-100,48,2,60,11,-84,-119,-18,-83,76,110,20,74,-9,-53,-93,-109,101,123,97,45,14,-2,-36,-86,-38,55,20,113,48,-41,-5,-125,-33,105,71,33,9,-8,-120,-23,-54,35,98,1,45,-47,-115,-91,-127,-117,127,95,61,8,-1,-54,-6,-41,52,17,16,55,-37,-29,-1,-116,111,78,36,14,-88,-119,-22,-61,66,97,13,49,-83,-62,-81,-69,-101,66,95,58,25,-15,-35,-11,-42,55,16,23,54,-40,-30,-32,-128,98,115,41,11,-22,-61,-78,-106,39,4,97,70,-59,-28,-10,-116,-33,51,90,42,9,-57,-99,-10,-57,42,28,54,20,-26,-128,-96,-104,96,71,106,21,-12,-121,-78,-105,113,70,72}, 148) +
                com.pp.gossiphub.Guard.d(new byte[]{-59,-81,-79,-101,23}, 161) +
                com.pp.gossiphub.Guard.d(new byte[]{-74,-114,34,12,50,57,94,-65,-109,-88,-98,122,89,37,18,-70,-11,-67,-106,99,95,38,10,-94,-56,-86,-98,104,7,99,54,-50,-29,-31,-62,35,15,76,42,18,-18,-38,-67,-100,55,82,59,0,-8,-46,-90,-108,116,0,126,66,-51,-59,-82,-101,103,78,34,74,-32,-62,-74,-128,47,59,110,22,59,-71,-102,-5,-41,100,82,54,21,-31,-42,-2,-79,97,74,63,3,-30,-50,-26,-123,98,66,44,5,-84,-122,-111,-85,-72,60,29,126,84,-23,-51,-73,-123,119,82,49,92,-9,-36,-91,-125,111,89,41,15,-91,-103,-25,-90,104,65,54,12,-21,-59,-17,-78,-101,121,85,58,85,-67,-24,-100,-79,55,20,97,76,-66,-44,-86,-104,34,66,62,6,-27,-120,-69,-102,37,80,49,23,-28,-86}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{4,-8,-108,-2,-128,119,16,96,29,-23,-49,-86,-104,109,7,105,11,-20,-57,-79,-115,103,85,81,116,93,-77,-56,-66,-102,121,69,50,90,-70,-34,-73,-125,119,74,41,12,-31,-50,-71,-61,40,8,53,1,-25,-62,-80,-123,47,49,89,50,15,-24,-45,-87,-46,55,25,38,16,-16,-45,-93,-108,32,111,35,8,-7,-59,-96,-116,40,66,36,16,-30,-115,-17,-115,-106,125,79,51,29,-17,-41,-14,-41,57,70,48,16,-13,-61,-76,-64,74,66,47,30,-25,-52,-90,-109,117,10,106,14,-21,-62,-78,-80,-104,104,82,113,90,-85,-122,-8,-110,112,66,124,28,-28,-36,-93,-50,113,80,107,30,-5,-35,-94,-20}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-91,-68,-106,114,28,124,33,-42,-13,-118,-42,66,93,35,23,-11,-112,-88,-113,96,73,107,14,-24,-36,-90,-54,37,81,48,7,-13,-1,-37,-69,-35,58,27,63,1,-20,-46,-92,-101,117,95,114,5,-30,-50,-83,-120,127,11,98,40,-40,-20,-26,-61,36,108,0,35,-96,-12,-37,-83,-120,59,73,56,30,-14,-97,-14,-2}, 192) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-114,-94,53,3,110,2,-31,-41,-78,-109,111,111,30,47,19,-75,-40,-84,-111,123,82,123,2,-10,-64,-94,-103,96,64,99,31,-17,-63,-23,-38,57,9,33,1,-11,-115,-81,-107,-109,114,20,86}, 171) +
                com.pp.gossiphub.Guard.d(new byte[]{63,-40,-21,-128,-84,58,1,106,0,-30,-42,-96,-49,-116,103,78,40,30,-9,-106,-83,-124,115,71,39,92,-94,-98,-93,-118,122,89,37,5,-19,-38,-105,-108,117,68,45,7,-84,-39,-83,-77,-39,23}, 108) +
                com.pp.gossiphub.Guard.d(new byte[]{-110,-77,-66,87,121,3,63,-43,-9,-99,-54,38,63}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{75,39,64,36,-66,-112,-70,-37,56,29,11,36,-41,-4,-112,-47,50,108,107,79,-6,-59,-87,-123,0}, 34) +
                com.pp.gossiphub.Guard.d(new byte[]{-24,-57,111,67,100,11,-25,-64,-92,-1,-45,126,28,111,90,-69,-100,-124,-91,84,125,23,80,-79,-126,-15,-63,105,73,61,69,-25,-35,-85,-118,37,88,99,5,-13,-59,-49,-2,-48,109,27,125,56,-38,-17,-15,-43,50,21,114,18,-1,-62,-93,-116,98,79,106,68,-2,-121,-89,-121,124,17,58,12,-20,-65,-128,-14,-104,126,76,118,22,-30,-38,-71,-44,33,12,119,65,-76,-114,-71,-124,110,68,67}, 200) +
                com.pp.gossiphub.Guard.d(new byte[]{23,118,85,-76,-46,-80,-119,34,87,35,1,-84,-119,-18,-70,91,102,15,33,-90,-125,-19,-123,97,107,95,114,16,-12,-39,-72,-108,56,66,56,4,-68,-19,-94,-125,110,71,41,66,-13,-57,-91,-56,53,24,106,0,-26,-44,-18,-114,-118,114,81,86}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-47,48,15,39,11,-84,-52,-72,-116,120,7,107,20,-92,-127,-26,-79,75,88,28,125,83,-1,-37,-83,-103,56,90,58,23,-14,-34,-2,-124,98,94,98,51,-8,-39,-88,-127,99,8,61,9,-17,-126,-13,-34,-48,122,88,42,84,-12,-52,-76,-101,45,21,32,27,-9,-33,-38}, 210) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-41,54,21,116,83,-31,-44,-76,-49,35,68,108,73,-91,-115,-104,-84,65,10,55,76,-12,-64,-84,-86,-101,32,96,121,33,-57,-28,-11,-85,63,104,113,93,-25,-47,-93,-101,104,17,23,72,-83,-26,-126,-79,90,108,6,58,-35,-126,-112,-71,-58,60,20,126,41,-45,-16,-7,-122,59,87,55,23,-15,-38,-94,-103,90,74,38,28,-19,-102,-102,-57,95,125,30,67,-35,-75,-30,-1,-45,127,95,63,25,-30,-38,-95,-94,114,94,36,21,-78,-14,-17,-56,69,111,30,55,-49,-29,-99,-72,33,13,38,66,95,-79,-39,-67,-113,123,22,52,24,-11,-44,-72,-36,102,92,32,64,-47,-34,-65,-118,99,77,102,31,-21,-55,-28,-47,60,14,36,58,8,-78,-46,-82,-106,117,24,43,10,-75,-64,-95,-121,116,58}, 216) +
                com.pp.gossiphub.Guard.d(new byte[]{80,-81,-114,-19,-52,43,82,36,4,-75,-57,-89,-100,35,13,37,1,11,-1,-110,-80,-108,121,88,52,88,-30,-40,-92,-36,77,66,35,14,-25,-55,-30,-109,103,69,104,69,-94,-10,-105,-94,75,101,98,127,76,-93,-109,-65,-97,111,23,57,3,-7,-40,-13,-44,55,16,28,61,-52,-27,-113,-75,77,103,9,35,-72,-107,-55}, 112) +
                com.pp.gossiphub.Guard.d(new byte[]{122,89,-72,-105,-80,-100,30}, 90) +
                com.pp.gossiphub.Guard.d(new byte[]{19,114,81,-80,-35,-93,-51,33,77,106,70,-20,-58,-78,-124,43,79,45,2,-31,-13,-111,-87,-111,107,21,6,11,-28,-41,-68,-112,61,74,60,28,-123}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{80,-81,-53,-95,-123,109,10,46,26,-30,-42,-27,-55,114,2,99,68,47,-43,-6,-2,-37,56,29,11,36,-41,-4,-112,-47,50,3,110,64,-22,-56,-70,-60,100,92,36,11,-67,-123,-80,-117,103,79,74}, 112) +
                com.pp.gossiphub.Guard.d(new byte[]{-75,-108,-13,-46,98,85,43,78,-96,-59,-21,-56,38,12,23,45,-62,-117,-80,-51,119,65,83,43,24,-95,-25,-8,-94,70,107,116,40,-66,-17,-16,-34,102,78,34,24,-23,-106,-106,-53,44,105,3,50,-37,-21,-121,-71,92,61,17,58,71,-69,-107,-3,-88,92,113,122,7,-68,-42,-76,-106,110,91,33,24,-35,-53,-91,-99,98,27,25,70,-40,-4,-99,-62,-94,52,97,126,84,-2,-36,-66,-106,99,89,32,37,-13,-35,-91,-118,51,113,110,79,-60,-20,-97,-72,78,96,28,63,-96,-114,-89,-3,-34,63,24,8,41,-40,-15,-109,-44,53,6,109,93,-11,-43,-71,-63,99,89,39,6,-87,-114,-31,-58,86,119,2,43,-59,-1,-5,-111,-77,89,6,107,115}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{-32,-1,-104,116,54}, 192) +
                com.pp.gossiphub.Guard.d(new byte[]{105,72,-28,-50,-86,-109,109,2,112,80,79,-82,-121,-19,-53,42,9,120,85,-78,-26,-121,-78,91,117,114,79,-68,-109,-29,-113,111,95,103,9,-13,-55,-88,-40,34,66,40,50,17,-7,-100,-19,-54,41,24,117,82,-58,-25,-110,-69,85,18,111,92,-77,-125,-81,-113,127,7,41,19,-23,-56,-8,-62,115,69,76,42,18,-18,-34,-71,-106,118,23,116,81,-57,-32,-109,-72,84,13,110,83,-93,-49,-81,-97,39,73,51,9,-24,-125,-16,-33,38,46,30,33,0,-69,-50,-85,-115,114,60}, 73) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-123,1}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{-72,-106,47,117,109,78,-81,-7,-102,-87,78,98,26,32,-52,-20,-124,-62,-33,35,29,123,74,-67,-103,-123,-52,54,65,60,22,-4,-69}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{60,27,63,26,-16,-40,-10,-41,79,124,25,44,-80,-3,-95,-103,109,95,47,13,-88,-26,-88,-127,118,76,43,5,-96,-89,-107,-3,-81,72,123,16,60,-73,-101,-21,-44,55,124,20,39,-48,-26,-120,-76,43,2,59,13,-27,-55,-86,-112,35,77,47,3,26,-66,-44,-70,-37,120,88,54,87,-27,-63,-75,-118,97,24,114,101}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{81,63,27,-9,-112,-108,-50,32,66,107,72,-83,-5,-125,-83,39,4,30,66,-89,-122,-97,-123,-35,62,31,9,61,-45,-107,-10,-40,120,86,114,67,-91,-113,-109,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,90,-96,-21,-42,-72,-110,17}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-116,-72,-113,125,92,46,8,-30,-41,-29,-110,116,84,31,45,24,-1,-50,-88,-100,56,86,56,17,-26,-36,-69,-107,79,70,42,77,-82,-113,-124,-84,95,120,14,32,-36,-127,-30,-45,62,48,90,56,10,-76,-44,-84,-108,123,60}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{120,87,-13,-42,-68,-100,50,19,11,32,-59,-16,-20,-66,122,77,41,19,-29,-63,-28,-126,108,69,50,48,23,-7,-29,-78,-98,57,21,105,86,-79,-6,-106,-91,78,120,10,54,-81,-90}, 88) +
                com.pp.gossiphub.Guard.d(new byte[]{-32,-52,-50}, 134) +
                com.pp.gossiphub.Guard.d(new byte[]{85,62,82,-9,-33,-67,-115,104,1,56,30,-26,-40,-25,-123,106,73,109,5,-18,-49,-40,-78,-104,50,90,52,29,-22,-40,-65,-111,58,67,62,16,-23,-127,-87,-116,97,78,57,73,-74,-120,-94,-128,114,12,44,20,-20,-13,-98,-17,-62,61,11,83}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{34,28,-80,-52,-94,-120,109,89,106,10,-25,-54,-24,-126,107,76,37,13,-27,-79,-33,-77,-104,105,85,48,28,-71,-58,-71,-107,106,28,54,17,-30,-53,-66,-52,53,5,45,13,-15,-119,-85,-111,111,78,97,82,65,-72,-116,-4,-121,102,25,44,5,-29,-48,-34}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-81,-63,102,112,76,62,25,-74,-55,-83,-105,103,22,54,27,-2,-100,-74,-97,96,73,33,9,-91,-53,-89,-116,117,73,44,0,-83,-59,-84,-109,-33,32,18,56,30,-20,-106,-74,-126,122,89,116,65,-84,-105,-31,-27}, 163) +
                com.pp.gossiphub.Guard.d(new byte[]{12,-31,-117,-84,-122,122,68,35,72,-9,-41,-83,-111,32,124,81,48,82,-4,-43,-74,-97,123,83,123,21,-3,-42,-93,-97,102,74,99,13,-17,-39,-84,-102,113,79,38,1,-16,-116,-96,-112,-106,62,3,115,31,-1,-49,-9,-103,99,89,56,83,-96,-113,-10,-34,4}, 109) +
                com.pp.gossiphub.Guard.d(new byte[]{95,48,92,-3,-43,-85,-101,114,27,38,0,-4,-62,-15,-109,96,67,99,13,-27,-50,-69,-121,110,66,107,5,-25,-47,-92,-110,-119,119,94,57,8,-76,-40,-88,-98,54,11,123,23,-9,-57,-1,-127,123,65,32,75,-72,-105,-18,-42,12}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{37,13,-13,-128,-8,-109,-82,67,127,19,43,-72,-34,-72,-43,59,87,51,5,-15,-128,-86,-116,120,74,101,10,-25,-54,-24,-126,107,76,37,13,-27,-79,-33,-77,-104,105,85,48,28,-71,-47,-72,-121,51,29,53,17,-5,-49,-30,-103,120,79,59,71,-73,-119,-90,-117,110,12,38,15,16,-7,-47,-71,-43,123,87,60,5,-7,-36,-80,-35,117,92,35,84,-82,-55,-93,-31}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{-72,-105,-115,-43,57,87,114,83,-76,-24,-125,-66,83,111,3,59,-86,-121,-101,-59,120,95,98,2,-17,-15,-54,-76,-110,110,95,83}, 152) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-48,78,106,18,52,-58,-26,-12,-54,35,97,8,55,-36,-26,-120,-78,-48,109,85,61,9,-1,-35,-121,-121,100,80,50,0,-67,-48,-76,-122,106,114,63,14,-2,-35,-95,-119,97,86,106,27,-17,-51,-30,-43}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{-76,-109,-69,-105,48,116,110,64,-22,-117,-24,-51,73,99,25,61,-55,-17,-32,-63,93,36,30,41,20,-2,-44,-45}, 148) +
                com.pp.gossiphub.Guard.d(new byte[]{-128,-97,-2,-35,111,94,62,89,-75,-34,-10,-41,103,28,14,89,-2,-50,-93,-120,49,119,104,8,-20,-50,-94,-70,111,70,59,61,-94,-60,-32,-29,-95,49,4,5,81,-52,-24,-23,-87,57,29,13,65,-85,-32,-120,-69,84,107,13,71,-91,-122,-25,-64,66,102,30,56,50,-46,-97,-4,-55,36,22,60,18,-32,-102,-70,-122,126,93,112,19,-14,-115,-66,-122,42,4,46,71,-92,-127,-123,-89,93,121,13,19,92,-105}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{-108,-13,-108,120,58}, 180) +
                com.pp.gossiphub.Guard.d(new byte[]{81,-80,-35,-93,-51,33,77,106,75,-84,-32,-117,-74,91,103,11,51,-94,-80,-51,-75,-99,105,95,61,39,-25,-60,-80,-110,96,29,123,17,-1,-34,-110,-97,110,94,99,70,-1,-53,-87,-60,33,6,6,45,44,-63,-7,-107,-87,56,22,43,31,-9,-57,-79,-105,77,65,34,10,-24,-34,-29,-120,101,68,102,0,-23,-54,-93,-113,103,15,33,49,26,-17,-45,-78,-98,55,95,58,5,-69,-43,-93,-126,120,84,97,22,-32,-64,-21,-56,45,111,10,53,-38,-32,-118,-80,35,15,76,54,28,-18,-34,-66,-90,104,69,51,19,-25,-100,-75,-112,125,74,61,71,-94,-45,-89,-123,40,5,98,34,-55,-16,-99,-91,73,77,28,114,24,-6,-50,-72,-102,118,69,48,7,-68,-43,-80,-99,106,93,18,70,-91,-50,-85,-62,39,4,97,35,-50,-15,-98,-92,-74,76,31,115,31,-5,-51,-71,-107,119,70,49,0,-67,-101,-79,-97,126,94,41,31,-96,-119,-6,-39,41,65,33,21,-83,-49,-75,-77,-110,61,64,39,90,-19,-54,-94,-109,31}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{38,14,-18,-6,-76}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{76,48,92,-74,-56,-65,-40,56,82,52,0,-14,-99,-92,-125,106,92,18,8,-18,-123,-7,-57,100,73,40,74,-28,-51,-82,-121,-109,123,19,61,21,-2,-53,-73,-98,114,27,53,23,-31,-44,-94,-103,103,78,41,24,-92,-56,-72,-114,41,86,44,2,-16,-60,-92,-128,-114,111,89,61,9,-74,-110,-9,-39,113,85,39,19,-66,-59,-68,-117,127,115,47,15,-90,-104,-24,-123,106,73,109,3,-17,-60,-51,-79,-108,120,21,59,29,-21,-46,-92,-125,125,80,55,2,-66,-50,-66,-124,35,88,34,8,-6,-62,-94,-70,116,81,39,7,-13,-80,-108,-3,-50,37,21,61,29,-31,-103,-69,-127,127,94,113,12,-13,-114,-71,-98,126,79,67}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-55,-95,-121,39,4,30,43,-56,-1,-31,-95,-118,106,82,113,9,-11,-51,-71,-125,115,81,116,50,-10,-111,-103,-85,46,0,114,75,-82,-25,-115,-80,89,100,0,65,-120}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{64,39,11,-19,-127,-25,-124,-79,86,97,123,57,-11,-35,-74,-124,112,80,115,51,-31,-64,-100,-117,121,101,47,74,-81,-120,-105,-118,100,93,99,37,-32,-51,-38,-83,-35,125,78,46,22,-75,-37,-71,-110,125,93,114,18,-4,-54,-81,-125,96,82,109,99}, 37) +
                com.pp.gossiphub.Guard.d(new byte[]{40,15,-29,-59,-23,-49,67,105,11,33,-36,-16,-124,-77,-70,74,26,86}, 77);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-7,-112}, 212), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-110,-92,71,14,115}, 215)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{18,4,-25,-37,-95,-56,49}, 87)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-125,-87,75,97,28,48,-60,-13,-6,-118}, 199));
            ui.post(() -> {
                identityResetRunning = false;
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-113,-56,-31,-54,101,2,125,2,-89,-112,31,-66,-37,44,91,124,70,-8,-111,-18,-107,51,52,50,87,-113,15,-82,-53,25,75,108,89,-24,-128,-57,-123,34,11,-30,-55,82,112,81,41,85}, 203), com.pp.gossiphub.Guard.d(new byte[]{76,88,113,41,-17,-41,-8,-74,99,65,59,83,-48,-48,-66,-49,72,68,52,75,-94,-5,-89,-120,114,12}, 30))));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-123,125,8,38,5,-26,-63,-80,-111,33,70,94,55,17,-7,-33,-6,-47,127,69,55,27,-32,-109,-127,-92,48,95,43,31,-31,-62,-71,-102,97,72,40,69,-19,-51,-30,-84,97,120,87,46,23,-69,-107,-7,-77,114,68,59,17,-1,-31,-124,-48,32,14,12,60,-22,-34,-86,-128,46}, 172) : logTxt);
                tvLog.setTextColor(ok ? 0xFF047857 : 0xFFDC2626);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,109,20,-75,-98,113,-112,41,30,45,74,-76,-54,-17,-48,103,1,66,4,-91,-67,97,-128,-39,38,93,122,85,-6,-98,-43,-105,48,31,52,85,-70,-47,-9,-30,110,11,100,-54,42,-55,-18,-61,102,3,122,3,-92,-111,-96,-7,-44,125,26,107,26,-65,-85,119,-106,51,24,51,85,-100,-48,-23,-63,109,10,117,10,-81,-128,103,-122,35,2,35,69,-122,-64,-103,-56,-99,58,5,58,95,-86,-41,-15,-14,-76,83,116,90,-16,-120,-59,-115,42,3,-22,9,-82,-88,-90,-61,17,67,100,77,-32,-71,-128,-67,-38,43,-102,57,94,-89,-42,-13,-53,115,20,105,16,-88,-93,-83,-54,20,74,111,86,-25,-128,-11,-124,36,47,33,70,96,62,-35,-6,-18,122,31,104,23,-79,-78,116,-109,52,38,48,72,-119,-51,-22,-59,-86,73,110,113,-26,-126,-59,-125,36,19,32,120,127,-3,-102,-13}, 151),
                            com.pp.gossiphub.Guard.d(new byte[]{-44,-64,-73,-122,118,1,4,48,16,-8,-99,-5,-77,127,24,53,23,-5,-108,-93,-105,99,67,38,29,-7,-33,-21,-123,103,8,6,8,-31,-42,-84,-117,101,0,7,117,81,-68,-55,-65,-101,119,88,34,85,-5,-35,-79,-108,48,9,110,1,-19,-34,-92,-118,96,7,33,4,-23,-58}, 134))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,7,54,82,-107,-45,-12,-18,-80,79,104,71,-20,-115,-12,-119,46,23,38,67,-86,-61,-28,-34,96,57,8,61,90,-77,26,-71,-34,49,86,115,75,-13,-108,-7,80,111,8,97,12,-83,-108,105,-120,33,20,37,66,-108,2,-95,-58,-39,126,26,91,27,-68,-81,-72,-48,23,85,114,91}, 121), com.pp.gossiphub.Guard.d(new byte[]{105,63,13,-27,-34,-23,-70,104,73,49,68,-13,-57,-77,-115,-106,109,78,53,20,-12,-103,-2,-41,117,93,49,16,-7,-111,-68,-128,105}, 46))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-25,-75,-108,35,75,50,64,28,-21,-49,-82,-98,116,77,52,14,-74,-64,-70,-105,119,67,112,2,-17,-60,-94,-97,111,71,41,9,-27,-64,-22,-61,82,77,37,62,13,-8,-100,-72,-110,124,91,60,86,-9,-43,-80,-103,49,67,32,1,-29,-126}, 166) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{104,104,9,-29,-46,-28,-106,114,69,33,43,27,-67,-43,-88,-38,107,93,38,3,-4,-58,-74,-106,49,68,32,78,-18,-61,-91,-98,96,70,50,3,-91,-47,-80,-117,111,71,31,14,45,-68,-9,-110,-87,54}, 41);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{-12,-68,-113,55,81,52,25,-10,-110,-10}, 186) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-31,-59,34,3,39,15,-25,-10,-48,-72,-36,110,74,61,25,-29,-45,-90,-44,114,64,52,80,-3,-53,-84,-120,114,11}, 198);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,45,84,117,76,-15,-106,-1,-114,42,33,43,76,-92,-56,-31,-40,101,2,115,-62,-31,-122,-111,-66,-38,27,91,124,126,-8,-111,-2,-107,50,44,50,86,-105,-49,-24,-59,108,12,77,9,-82,-113,-90,-62,9,67,100,89,32,-1,-104,-57,-100,61,4,57,94,-91,-42,-14,-11}, 87), com.pp.gossiphub.Guard.d(new byte[]{-109,-70,-116,107,89,41,90,-44,-39,-66,-104,97,81,61,19,-1,-45,-86,-50,76,79,63,3,-1,-51}, 192))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{114,34,1,-80,-58,-67,-51,111,94,56,27,-19,-55,-78,-119,125,3,55,15,-28,-6,-52,-3,-111,122,83,55,12,-14,-40,-76,-102,112,87,127,80,-33,-62,-88,-115,120,79,105,11,-17,-61,-90,-113,35,64,32,3,20,-66,-50,-77,-108,116,23}, 51) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{-60,-40,-42,-86,-35,93,75,42}, 129), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{113,59,10,-68,-18,-86,-99,121,67,51,85,-58,-42,-77,-107,105,14}, 63));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{68,-93,-126,35,126,107,62,29,124,13}, 100) + newVer + com.pp.gossiphub.Guard.d(new byte[]{57,16,21,3,-4,-40,-73,-46}, 25) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-84,73,74,75,40,105,35,18,-92,-13,-93,-107,99,119}, 140) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{-127,-29}, 161) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{41,-11,-35,-81,-35,106,24,25,19,-30,-108,-70,-100,49,100,39,7,-2,-116,-98,-102,109,73,51,3}, 126)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{101,41,19,-29,-42,-80,-61,101,64,45,58,13,-79,-100,-78,-105,105,74,56,0,-16,-39,-74,-100,101,67,111,72,-83,-33,-82,-119,124,90,46,18,-4,-124,-74,-110,101,65,75,59,14,-68,-46,-76,-102,116,66,50,16,-16,-99}, 41));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-62,5,-122,-121,100,45,-25,-42,-32,-104,-97,112,89,97,90}, 200)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-82,96,90,44}, 179), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{5,57,24,-40,-54,-83,-108,92,67,49,11,80,-50,-19,-125,-73,82,105,7,33,-89,-101,-75,-125,121}, 42);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-19,-89,-112,104,73,43,2,-26}, 169)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-124,-119,117,93,99,55,-45,-20}, 199)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-43,115,20,111,16,-87,-89,-83,-54,35,74,111,90,-25,-127,-50,-124,37,3,-31,0,89,-84,-35,-6,-60,122,31,90,23,-80,-96,116,-109,52,27,48,73,-80,-51,-22,-8,106,14,87,7,-96,-101,100,-125,36,14,32,121,64,-3,-101,-60,-102,63,16,55,80,-86}, 54), com.pp.gossiphub.Guard.d(new byte[]{54,-2,-57,-95,-126,98,77,47,74,-36,-6,-117,-58,112,74,34,20,-32,-55,-45,-65,-97,112,94}, 114))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-121,-90,53,120,27,34,-79,-27,-65,-118,108,88,46,74,-36,-6,-117}, 215), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-25,-41,-81,-128,96,2,98,46,-16,-6,-48,-3,-107,117,26,26,16,-27,-39,-72,-111,60,112,35,31,-8,-35,-88,-98,43,94,38,72,-29,-55,-78,-118,111,77,32,4,69,-108}, 105) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{41,-26,-40,-82,-125,97,5}, 106)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,-63,50,-47,-10,-35,110,11,115,11,-84,-85,-88,-63,19,-123,36,69,-105,-63,-26,-11,-98,59,3,-5,26,-65,-127,-73,-47,10,84,116,117,-15,-106,-44,-114,42,43,-22,-54,-23,-114,-21,-122,34,41,35,68,-79,-64,-103,-32,-99,58,50,58,95,-124,-41,-16,-53,116,21,98,17,-73,-88,110,-115,42,1,42,78,-113,-57,-32,-35,100,4,79,1,-90,-128,30,-67,-38,14,90,127,72,-9,-111,-46,84,115,20,86,16,-87,-122,-83,-54,51,74,110,101,-25,-128,-38,-124,37,16,-31,0,89,-117,-35,-6,-53,122,30,89,23,-80,-99}, 212), com.pp.gossiphub.Guard.d(new byte[]{28,95,-84,-2,-104,-91,40,68,41,21,-19,-58,-90,-64,32,79,95,46,8,-2,-102,-80,-106,55,84,39,27,-28,-63,-76,-126,47,90,34,76,-30,-60,-70,-100,102,74,41}, 78))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{21,26,-28,-54,-14,-92,66,99}, 86)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-39,-13,-110,-45,95,84,62,26}, 150) : com.pp.gossiphub.Guard.d(new byte[]{117,49,5,-15,-42,-31,-83,-102,112,72}, 38);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,68,-25,-128,-19,-124,36,47,33,70,88,62,-35,-6,-18,122,31,104,23,-80,-111,-76,-44,21,-111,48,73,-111,-51,-21,-26,106,15,103,7,-96,-101,-92,-59,40}, 170), com.pp.gossiphub.Guard.d(new byte[]{69,81,63,78,-7,-61,-21,-87,101,71,52,3}, 17)) : tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-96,-54,-18,-27,103,0,119,4,-92,-87,-95,-58,-32,126,27,99,27,-68,-69,120,-105,48,27,52,84,-107,-47,-10,-57,110,10,77}, 205), com.pp.gossiphub.Guard.d(new byte[]{-13,-72,-100,115,69,112,34,-21,-61,-71}, 181));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-45,119,17,88,20,-75,-128,-79,-41,4,78,107,115,-21,-116,-10,-120,33,36,-27,4,-91,-116,-95,-57,-8,126,27,116,27,-67,-72,120,-105,48,25,52,85,-70,-47,-9,-30,110,11,107,-53,-22,-113,-15,-121,33,58,36,68,-123,-63,-26,-60,-98,58,59}, 58), com.pp.gossiphub.Guard.d(new byte[]{-11,-66,-98,113,91,39,3,-21,-117,-121,-116,102,82,102,42,-62,-27}, 179))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{118,88,43,3,-55,-46,-75,-98,119,110,57,11}, 26), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-95,-99,101,81,59,7,-30,-62}, 211), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-70,-21,5,-107,-111,-99,115,83,60,10,-22}, 88), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-60,-52,-83,-125,99,65}, 138), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{36,-18,-64,-89,-120,107,79,39,113,80,-77}, 103), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,28,43,77,-120,-56,-31,-7,-91,68,101,113,33,-64,-103,-14,-99,59,58,58,95,-96,-41,-15,-8,116,21,77,-47,-16,-119,-55,-115,42,53,42,78,-123,-57,-32,-7,100,5,125,1,-90,-73,30,-67,-38,1,90,126,127,-9,-112,-64,84,115,20,104,16,-87,-76,-83,-53,6,74,111,115,-25,-127,-62,74,-83,-116}, 110), com.pp.gossiphub.Guard.d(new byte[]{-7,-79,-99,116,93,60,26,-12,-110,-125,-97,96,90,109,74,-85,-24,-90,-121,116,82,101,37,-32,-63,-92,-109,-116,48,19,114}, 186)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{2,63,18,-7,-35,-83,-118,41,71,45,13,-83,-46,-75}, 45), com.pp.gossiphub.Guard.d(new byte[]{87,-28,-49,-90,-128,118,95,126,8,-19,-57,-93,-61,120,95}, 120), com.pp.gossiphub.Guard.d(new byte[]{55,68,52,28,-6,-100,-95,-124}, 24), com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-81,-42,122,94,56,90,-25,-58}, 156),
                com.pp.gossiphub.Guard.d(new byte[]{88,-32,-48,-70,-105,125,67,127,13,-25,-61,-29,-104,127}, 119), com.pp.gossiphub.Guard.d(new byte[]{68,-18,-56,-68,-122,41,68,32,1,-83,-54,-77,-86,-47,127,85,53,85,-22,-51}, 107), com.pp.gossiphub.Guard.d(new byte[]{-82,-60,-34,-86,-100,51,90,62,27,-73,-42,-90,-38,118,90,60,94,-29,-38}, 129), com.pp.gossiphub.Guard.d(new byte[]{-57,-90}, 180)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-8,-33}, 139);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-35,-72}, 174).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-58,-85,-114,44,76,37,45,25,-8,-37,-70,-105,124,75,121,17,-6,-57,-96,-101,97,88,46,28,-17,-61,-71}, 165);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{-35,-74,-117,100,95,37,28,-14,-64,-77,-97,125}, 186))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-38,-74,-54,48,95,39,9,-29,-51,-22}, 179) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-69,-25,-34,-77,-104,60,71,38,89,-24,-34,-78,-102,114,19}, 129) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{120,84,116,78,-3,-59,-81,-123,111,8}, 17) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-120,-89}, 165), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{47,16,-4,-118,-26}, 90));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{25,0,-88}, 69))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{-6,-124,97,93,50}, 213)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-100,-69,-43}, 192))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-94,-117,96}, 207));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-54,-91,-125,106,76,42,6}, 169));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{73,45}, 59))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-52,-47,-1,-85,-21,-86,-100,110,80,32}, 46), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{16,30,-1,-36,-70,-51,73,69,45,0,-26,-62,-26,-73,97,66,38,24,-95}, 82)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{123,36,68,-42,71,65,61,28,-8,-34,-88}, 153), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-128,-126,98,6,24,6,-25,-45,-26,-51,82,110,107}, 206), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-4,-37,-107,-123,96,87,25,9,-19,-64}, 140), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{92,58,8,-19,-57,-66,-127,87,79,47,1,-31,-4,-96,-108,98,125,82,56}, 47), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{97,33,3,-29,-97,-28,-84,76}, 41)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{29,29,-9,-41}, 85)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{-23,-62,-65,-104,99,89,32,6,-12,-57,-85,-111}, 142).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,106,67,55,3,-26,-59,-96,-115,-102,109,19,59,20,-23,-54,-79,-121,126,84,38,17,-3,-61}, 139).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{-87,-126,127,88,35,25,-32,-58,-76,-121,107,81}, 206)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-104,-67,93,18,4,62,-61,-31,-114,-89,78,110}, 151)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{106,14,36,-63,-23}, 43)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,4,53,82,-124,-46,-9,-9,111,8,101,-52,-21,-116,-29,-120,32,43,37,66,-77,-62,-26,-1,-97,57,54,60,93,-122,-39,-2,-33}, 120), com.pp.gossiphub.Guard.d(new byte[]{90,90,51,26,-4,-111,-126,-118,127,88,37,25,-17,-51}, 22)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{81,115,28,51,-41}, 29)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-118,27,53,-27}, 104) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{2,6,1,18,-5}, 34) : com.pp.gossiphub.Guard.d(new byte[]{25,31,22,-5,-48,-89}, 57)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{113,49,-52,-6,-124,-70,78}, 81)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,34,81,118,80,-18,-117,-19,-117,44,22,40,65,-88,5,-92,-59,23,65,102,111,30,-70,-67,-69,-36,49}, 84), com.pp.gossiphub.Guard.d(new byte[]{100,48,16,-10,-41,-68,-48,68,75,52}, 54))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,83,-30,-121,-1,-65,-40,60,92,125,69,-7,-98,-7}, 165), com.pp.gossiphub.Guard.d(new byte[]{67,117,11,43,-56,-31}, 17))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,14,88,112,113,-11,-110,-3,82,113,22,125,14,-85,-110,-85,-52,14,72,97,94,-27,-125,-60,-126,39,8,95,121,112,-4,-99,-30,89,120,17,69,-43,-12,-107,-4,-111,55,40,46,74,-109,-53,-20,-41,104,1,96}, 91), com.pp.gossiphub.Guard.d(new byte[]{97,53,29,-93,-22,-83,-122,111,9,4,14,-27,-64,-86,-112,103,82}, 49))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-9,-73,86,96,26,36,-44}, 215));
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
                com.pp.gossiphub.Guard.d(new byte[]{45,110,-81,12,10,9,-22,-57,-78,-120,113,30,99,66}, 207) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{58,119,-76,21,16,22,-28,-40,-77,-118,46,100,8,81,-86,-119}, 216) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{30,117}, 62) + tr(com.pp.gossiphub.Guard.d(new byte[]{-112,40,9,-32,12,-83,-117,-87,-50,56,70,99,73,-29,-124,-1,-128,-39,25,93,122,67,58,-39,-2,-59,118,19,65,19,-76,-112}, 112), com.pp.gossiphub.Guard.d(new byte[]{15,112,56,-2,-52,-80,-101,114,22,25,27,-16,-39,-76,-108}, 62)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-110,-45,-12,-37,112,9,102,13,-86,-107,-86,-49,56,-121,38,67,-127,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-19,119,17,88,20,-75,-83,-79,-42,48,78,107,65,43,-54,-17,-1,103,1,66,4,-91,-116,97,-128,-39,13,-99,60,93,-76,-39,-1,-16,118,18,75,19,-76,-113,-80,-55,40,-105}, 214), com.pp.gossiphub.Guard.d(new byte[]{23,2,-7,-39,-22,-88,107,83,47,19,-31,-125,-123,-128,109,122,77,125,90,-69,-1,-95,-120,126,68,44,78}, 78))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{76,109,101,-23,-114,-47,-122,35,12,35,69,-118,0,-33,-8,-24,124,28,81,25,-66,-97,-74,-46,31,-109,50,87,-121,-49,-23,-22,108,13,100,9,-81,-96,-90,-61,52,-125,34,71,-78,-1,-104,-29,-100,61,61,57,94,-81,-42,-14,-13,115,20,121,16,-88,-93,-83,-54,51,-118,41,78,-126,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-18,122,30,85,23,-80,-86,-76,-43,45,81,118,66,46,-51,-22,-61,106,14,79,7,-96,-94,-92,-58,38,-85,32,121,86,-3,-102,-28,-102,63,34,55,81,-110,20,116,-110,55,0,47,72,-78,-52,-19,-53,105,14,120,6,-93,-118,99,-126,39,53,95,121,118,-4,-99,-5,94,-72,87,112,122,52,-45,-12,-21,112,9,112,13,-86,-127,106,-119,46,1,38,67,-69,-61,-28,-55,-96,127,24,88,28,-67,-97,-71,-34,59,86,115,74,51,117,48,29,-22,-35,-19,12,-83,-113,-87,-49,0,70,99,113,-29,-123,-58,64,-97,56,42,60,92,-99,-39,-2,-39,-74,85,114,85,-14,-106,-41,-113,40,59,44,76,-115,9,-88,-63,19,69,98,92,-30,-121,-24,-65,-39,28,92,125,82,-7,-99,-13}, 172),
                    com.pp.gossiphub.Guard.d(new byte[]{-7,-71,-43,117,80,38,24,-26,-54,-18,-118,109,70,47,73,-28,-50,-91,-128,106,80,39,18,-96,-16,-48,-3,-123,116,79,43,88,-10,-43,-74,-101,102,92,37,80,-10,-53,-71,-62,1,126,40,24,-89,-127,-105,-127,103,71,36,13,95,-43,-40,-91,-36,58,91,61,27,-7,-62,-12,-100,96,17,50,29,-31,-38,-65,-114,42,110,41,10,-29,-42,-28,-105,99,67,96,43,17,-67,-35,-72,-114,112,78,54,2,-16,-102}, 183))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-72,-57,-32,-38,100,5,99,1,-90,-96,-34,-5,-46,-69,90,127,109,-9,-111,-34,-108,53,19}, 202), com.pp.gossiphub.Guard.d(new byte[]{55,-31,-57,-89,-124,109,63,117,56,5}, 101))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,101,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-11,-109,52,31,48,73,-79,-51,-22,-61}, 162), com.pp.gossiphub.Guard.d(new byte[]{33,27,-13,-44,-78}, 96))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,16,59,92,-79,-40,-16,-5,117,18,116}, 126), com.pp.gossiphub.Guard.d(new byte[]{-119,-123,103,84,35}, 202)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{89,51,27,-4,-38,-116,-122,116,92,42,9,-1,-51,-90}, 56), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{86,53,22,-53,-35,-77,-100,117}, 55), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-63,-98,-119,-101,65,73,51,16,-1,-41}, 100), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-42,-75,-106,75,65,55,23,-30,-54,-67,-123,83,95,37,2,-19,-55}, 183), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-88,-108,113,92,54,40,-13,-51,-92}, 96), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-83,-120}, 214);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-124,109,120,47,1}, 171), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-64,-67}, 134), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{22,-22,-63,-71,-99,107,94,19,10,-2}, 115), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-86,-104,126,74,62,0,-25,-55,-103,-127,101,90,49}, 206), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{0,-29,-21,-41,-85,-103}, 97), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{45,16,-35,-60,-72,-81,-105,111,89,63}, 68), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-35,122,30,71,23,-80,-117,116,-109,52,36,48,73,-66,-51,-21,-20,-86,73,110,97,-26,-125,-45,-125,37,38,-32,63,88,-81,-36,-3,-19,121,30,80,22,-77,-100,115,-110,55,37,47,72,-67,-52,-20,-21,105,14,111}, 61), com.pp.gossiphub.Guard.d(new byte[]{107,54,28,-7,-60,-77,-43,120,92,53,24,-2,-113,-88,-124,126,88,62,71}, 59)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,125,12,-83,-107,-87,-50,38,70,99,91,-29,-124,-17,64,-97,56,15,60,93,-92,-39,-2,-16,118,19,108,19,-75,-74,-80,-55,38,77,107,102,-22,-113,-16,93,-90}, 143), com.pp.gossiphub.Guard.d(new byte[]{114,90,58,24,-7,-42,-6,-75,113,84,51,27,-25,-42,-24,-47}, 32)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,2,47,72,-77,-52,-19,-19,105,14,127,6,-94,-93,-93,-60,41,64,24,83,29,-70,-125,122,-103,62,7,54,83,-85,-45,-12,-48,112,9,113,13,-86,-123,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22}, 114), com.pp.gossiphub.Guard.d(new byte[]{-55,-33,-67,-99,114,91,117,56,-6,-47,-76,-98,124,75}, 155)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,56,54,83,-127,-45,-12,-18,112,9,113,-51,-20,-115,-33,-119,47,44,38,67,-91,3,-94,-57,38,127,24,98,28,-68,-91,-71,-33,16,-106,53,83,-76,-46,-9,-17,111,8,114,-52,-21,-116,-34,-120,32,33,37,66,-83,2,-95,-58,-7,126,27,118,27,-68,-111,-72,-47,40,85,114,67,50,-47,-10,-22,110,10,65,11,-84,-122,-88,-63,56,69,98,118,-30,-121,-2,-65,-40,20,92,125,82,-7,-97,-38,-106,51,43,51,85,-106,16,-81,-56,11,76,109,66,-23,-114,-11,-122,35,49,-29,2,-89,-103,-33,-8,-47,124,28,93,25,-67,-109}, 121),
                com.pp.gossiphub.Guard.d(new byte[]{45,-7,-38,-70,-105,120,18,48,80,-24,-49,-96,-119,43,70,32,11,-30,-56,-74,-127,35,70,40,18,26,-3,-55,-80,-126,58,86,54,3,-7,-107,-83,-100,103,67,112,14,-19,-50,-93,-98,100,93,102}, 120)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{32,13,13,-15,-49,-90,-127,57,2}, 42) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{19,0,-2,-44}, 80));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-35,-35,-95,-97,118,81,115,59,-43}, 153), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{38,-28,-42,-42,-67,-104,60,114,30,89,-5,-40,-90,-100,113,87,115}, 98)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-84,-73,78,16,4,35,-62,-31,-11,-81,78,109,12,94,-54,-23,-120,-73}, 162));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-81,-62,-25,-34,-97,56,25,60,93,-91,-39,-2,-59}, 197), com.pp.gossiphub.Guard.d(new byte[]{18,17,-31,-51,-88,-128}, 81)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-57,118,19,107,19,-76,-112,-80,-55,49,77,106,69,42,-55,-18,-43,102,3,122,3,-92,-90,-96,-7,-58,125,27,92,26,-65,-112,-73,-47,24,84,117,74}, 57), com.pp.gossiphub.Guard.d(new byte[]{23,1,-25,-57,-92,-115,-33,82,84,63,30,-12,-54,-67}, 69)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,56,127,24,125,28,-67,-123,-71,-34,2,-106,53,82,-93,-46,-9,-49,111,8,108,12,-83,-107,-87,-50,41,-122,37,66,-106,-62,-26,-21,-97,56,28,-4,27,-68,-97,-72,-47,41,85,114,91,-14,-108,-12}, 66), com.pp.gossiphub.Guard.d(new byte[]{2,8,-15,-63,-79,-62,96,0,73,63,17,-11,-33,-6,-117,125,83,51,16,-7,-109,-71,-108,105,1}, 71))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,126,13,-86,-108,-86,-49,41,71,96,90,-28,-123,-20,65,96,57,7,61,90,-127,-38,-2,-11,119,16,78,20,-76,-75,127,94,-95}, 144), com.pp.gossiphub.Guard.d(new byte[]{29,11,-23,-55,-82,-121,96,70,32,72,-85,-118}, 79)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,37,84,117,77,-15,-106,-18,-114,43,19,43,76,-89,8,-89,-64,55,68,101,92,-31,-122,-72,-66,-37,36,91,125,126,-8,-111,-2,-107,51,62,50,87,-88}, 87), com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-122,100,69,82,126,49,-11,-40,-65,-105,107,82}, 164)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{51,-46,-13,-128,-69,67,120,20,46,-52,-2,-114,-91,64,123,15,45,-62,-21,-6,-102}, 114).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-16,-92,-124,-102,123,80,124,29,-5,-48,-76,-110,114}, 162) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,43,88,113,72,-11,-110,-44,-110,55,8,47,73,-118,-52,-19,-62,105,15,74,6,-93,-100,99,-126,39,8,95,120,66,-4,-99,-2,-103,63,48,-10,21,-78,-74,-78,-42,29,79,104,66,-20,-115,-12,-119,46,6,38,67,-86,-61,-28,-34,96,57,22,61,90,-114,-38,-2,-1,-73,86,115,90,-13,-107,-42,-112,41,22,45,75,-116,-54,-17,-12,-89,70,99,66,-29,-124,-2,-128,-39,54,-99,-12,-81,127,85,61,16,-28,-44,-71,-38}, 91), com.pp.gossiphub.Guard.d(new byte[]{16,19,-31,-108,-104,-105,104,16,-83,-18,47,-116,-120,-123,103,92,38,5,-15,-124,-126,-122,108,73,81,126,85,-56,-34,-74,-100,127,69,55,24,-67}, 87))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{40,25,-8,-44,-78,-82}, 91), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{100,85,52,24,-10,-21}, 23), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{96,56,25,-3,28,-67,-100,-71,-34,40,86,115,92,51,-46,-9,-11,111,9,64,12,-83,-123,-87,-50,57,70,99,113,-29,-123,-52,-128,-39,38,93,123,124,-6,-97,-32}, 128), com.pp.gossiphub.Guard.d(new byte[]{-68,-116,-113,-117,112,8,6,5,-26,-63,-80,-111}, 141)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{19,-78,-41,54,79,104,82,-20,-115,-30,73,104,1,67,5,-93,-82,-94,-57,47,127,24,99,28,-67,-81,-71,-33,26,86,115,76,-13,-107,-42,-112,41,22}, 51), com.pp.gossiphub.Guard.d(new byte[]{-28,-89,99,88,51,127,63,-2,-33,-66,-119,106}, 196)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-54,119,16,107,20,-75,-75,-79,-42,36,78,107,115,-21,-116,-9,-120,33,33,37,66,-83,2,105,-128,-39,24,93,122,83,-6,-97,-22,-105,48,10,52,85,-68,-47,-10,-48,110,11,83,11,-83,-82,-88,-63,39,-123,36,69,-92,-63,-26,-32,-98,59,20,-14}, 58), com.pp.gossiphub.Guard.d(new byte[]{40,-22,-60,-92,-108,-106,115,88,124,83,-49,-41,-76,-98,123,92,32,22,-10,-111,-108,-114,119,94,101}, 100))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-14,-7,115,20,78,16,-87,-111,-83,-54,38,-118,41,78,-75,-58,-29,-38,99,4,70,0,89,-90,-35,-5,-4,122,31,112,23,-79,-72,-76,-43,42}, 101), com.pp.gossiphub.Guard.d(new byte[]{109,40,30,-32,-34,-94,-58,73,77,32,7,-17,-45,-38}, 44)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-86,-61,-27,-26,96,56,33,61,90,-91,-38,-1,-34,-73,86,115,66,-13,-107,-42,-112,41,25,-9,-52}, 198), com.pp.gossiphub.Guard.d(new byte[]{104,60,16,-14,-34,-7,-115,121,66,60,24,-87,-110}, 62)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{10,-23,-116,-122,-89,68,8,62,31,-4,-35}, 110), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,91,13,-85,-96,-86,-49,32,71,97,110,36,-61,-28,-49,96,56,57,61,91,-124,-38,-1,-58,119,16,115,-44,-13,-108,-25,-112,40,41,45,74,-68,10,-87,-50,62,70,99,119,-29,-123,-34,-128,-39,32,93,122,75,58,-39,-2,-45,118,19,106,19,-76,-127,-80,-55,49,77,106,125,42,-55,-18,-49,102,2,67,3,-92,-90}, 144), com.pp.gossiphub.Guard.d(new byte[]{-3,-73,-121,117,93,110,8,-12,-37,-93,-101,109,84,102,10,-22,-125,-69,-114,117,109,30,63,19,-18,-44,-67,-40,115,83,35,29,-16,-41}, 179));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,70,-13,-108,-17,-112,41,41,45,74,-77,-54,-18,-17,103,0,109,4,-92,-81,-95,-58,-57,-66,93,122,125,-6,-97,-16,-105,48,7,52,85,-121,17,-80,-55,54,77,106,64,-22,-113,-6,70}, 182), com.pp.gossiphub.Guard.d(new byte[]{6,32,-53,-30,-120,-74,65,3,23,47,-52,-48,-3,-106,-71,95}, 74)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,40,77,106,85,-22,-113,-8,-121,33,36,36,69,-95,0,96,-65,-40,18,92,125,109,-7,-98,-24,-106,50,43,51,85,-106,16,-81,-56,34,76,109,84,-23,-114,-17}, 80), com.pp.gossiphub.Guard.d(new byte[]{95,74,57,8,-11,-44,-67,-41,-12,-75,-10,83,-47,-34,-66,-101,103,67,57,14}, 30)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-46,-66,-127,120,78}, 179), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-26,-36,-90,-112,100,70,33,3,-43}, 148), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-11,-55,-79,-123,119,75,46,14,39}, 135), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-76,-123,100,72,38,58}, 199), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{105,90,57,27,-13,-20}, 26), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-16,-50,-76,-66,-118,116,83,53,35}, 130), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-14,-61,-34,-78,-104,68}, 129), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{109,94,61,23,-1,-32}, 30), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-43,-78,-66,-112,110,80,58,14,-16,-41,-71,-81}, 161), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-89,-44,-96,-107,118,75,51,5,12,-66,-19,-116,-37,86,113,8,87,-61,-59,-80,-110,102,84,112,71,-52,-40,-91,-121,110,9,62}, 135) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{-128,-29,-57}, 171), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-9,-65,-111,109,66,40,76,-51,-58,-90,-119,115,79,43,3,-93,-26,-88,-109,-113,114,92,37,91,-4,-48,-86,-124,98,20}, 178));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{73,57,20,-3,-44,-77,-106,40}, 57) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-64,101,3,92,2,-89,-98,31,-66,-37,9,91,124,73,-8,-112,-47,85,116,21,84,17,-74,-72,-82,-54,11,-117,42,79,-70,-57,-32,-14,100,5,69,1,-90,-73,30,-67,-38,14,90,127,72,-9,-111,-44,-108,53,26}, 40), com.pp.gossiphub.Guard.d(new byte[]{61,-32,-50,-85,-102,109,7,42,10,-29,-54,-84,-63,102,118,76,46,8,-75}, 109)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,88,-23,-114,-7,-122,35,35,35,68,-71,-64,-104,-39,-99,58,19,58,94,-107,-41,-16,-51,-76,83,116,107,-16,-120,-55,-115,42,62,-22,9,-82,-98,-90,-61,30,67,101,108,-32,-71,-91,-67,-37,28,-108,-9,-42}, 172), com.pp.gossiphub.Guard.d(new byte[]{-35,-49,-69,-127,97,95,44,10,-28,-126,-83,-119,-100,123,83,47,30,-76,-105,-10}, 139)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{17,59,-55,-29,-98,-88,75}, 95).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-92,-121,102,76,38,6,-34,-57,-34,-77,-104,111}, 199), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,17,93,122,124,58,-39,-2,-32,118,18,83,19,-76,-97,-80,-56,9,77,106,91,42,-55,-18,-55,102,2,67,3,-91,-66,-96,-7,-64,125,26,125,-38,-7,-98,-31,-106,50,51,51,84,-90,16,-81,-56,33,76,109,84,41,-56,-31,-32,101,2,107,2,-89,-110,-33,-8,-24,-68,91,124,81,-8,-112,-47,-107,50,52,50,84,-76}, 96), com.pp.gossiphub.Guard.d(new byte[]{-14,-75,-98,119,17,60,6,-19,-56,-94,-104,111,9,45,31,-10,-52,-74,-122,102,1,47,45,94,-13,-45,-81,-38,120,91,35,31,-29,-47,-3}, 181)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-9,-59,-51,-73,-101,117,94,62,38,-1,-42,-69,-112}, 129), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{106,94,40,16,-2,-34,-77,-111,75,84,51,28,-11,-16,-70,-124,120,71,47}, 28), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{58,14,-8,-64,-82,-114,99,65,27,4,-29,-52,-91,-128,-114,118,91}, 76), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-87,-116,97,78,21,0,-20}, 206), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-25,-2,-45,-72,-93,111,83,45,20,-14}, 128), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-7,-36,-79,-98,69,73,51,16}, 158), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{106,7,-25,-45,-26,-125,107,86,44,5,-95}, 74));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{95,84,56,23,-31,-35,-67,-107,49,125,42,0,-8,-116,-104,-98,104,90,51,3,-31,-123}, 25)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,70,18,-74,-73,-81,-56,37,76,109,84,-23,-114,-9,70,101,2,69,2,-89,-73,-33,-7,-6,-68,91,124,124,-8,-111,-2,-107,51,50,50,87,-121,-49,-23,-32,108,13,122,9,-82,-98,102,-123,34,54,34,71,-80,-1,-103,-38,92,123,28,107,24,-79,-95,-75,-46,20,82,119,88,47,-50,-21,-7,107,12,121,8,-96,-89,-91,-62,43}, 149), com.pp.gossiphub.Guard.d(new byte[]{36,-1,-41,-80,-125,106,14,62,5,-20,-60,-23,-127,105,6,39,1,-27,-51,-77,-123,-33,110,72,46,24,-14,-40,-85,-98,120,82,116,18,-78,-38,-75,-106,32}, 116)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-109,-43,-14,-20,114,22,91,-49,-18,-117,-2,-117,44,23,40,65,-127,-59,-30,-37,98,6,71,63,88,-75,-36,-4,-9,121,30,111,-42,-11,-110,-58,-110,55,15,47,72,-91,-52,-20,-21,105,14,111,-58,-25,-92,-31,66}, 216), com.pp.gossiphub.Guard.d(new byte[]{93,93,33,5,-15,-63,-70,-51,78,94,51,73,106,39,100,-59}, 20)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,60,67,101,108,-32,-71,-95,-67,-37,28,90,127,82,55,-42,-14,-45,-68,82,118,88,53,14,-83,-54,33,74,110,101,-25,-128,-22,-124,37,28,33,70,106,-2,-102,-37,-101,60,37,-8,23,-80,-115,-76,-43,45,81,118,93,-18,-118,-53,-117,44,60,40,64,-117,-59,-30,-4,-94,65,102,74,30,-69,-116,-69,-35,24,88,113,94}, 70), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-78,-122,53,5,115,29,-9,-112,-3,-50,-17,-84,-23,74,-38,-51,-85,-125,102,80,99,50,-19,-63,-47,-2,-43,45,27,30,28,-18,-34,-75,-112,61}, 153))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{-3,-55,76,70,63,22,-92,-13,-82,-128,110}, 202)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{37,45,-28,-41,-85}, 71)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-30,-64,38,27,121,90,-67,-103,-8,-39,62}, 210), com.pp.gossiphub.Guard.d(new byte[]{108,74,-84,-115,-17,-64,39,7,102,67,-92}, 92), com.pp.gossiphub.Guard.d(new byte[]{85,-75,-107,-10,-42,55,46,12,111,76,-83}, 101)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-49,100,4,79,1,-90,-83,-34,-6,-15,123,28,118,24,-79,-120,-75,-46,59,-110,49,86,-93,-50,-22,-21,107,12,82,8,-96,-95,101,-124,37,10,33,70,64,-2,-101,-12,91,-78,89,126,93,-10,-110,-39,-109,52,1,48,73,-86,-51,-22,-44,-86,73,110,114,-26,-126,-60,67,98,6,103,63,88,-126,-36,-3,-59,-71,88,113,87,-11,-110,-20,-110,55,29,47,72,-77,-52,-19,-19,105,14,127,6,-94,-93,99,-126,39,53,95,120,67,-4,-99,-58,89,120,17,67,21,-78,-125,-78,-41,60,79,105,106,37}, 39), com.pp.gossiphub.Guard.d(new byte[]{6,12,-20,-51,-78,-123,-33,78,81,61,21,-70,-111,-23,-41,82,80,34,26,-15,-44,-16,-97,107,95,108,39,-29,-54,-83,-119,117,64,100,40,-25,-40,-23}, 69)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-108,52,31,-15,16,-87,-120,-83,-54,52,74,111,64,39,14,114,68,-57,-61,-72,-109,-42}, 116), com.pp.gossiphub.Guard.d(new byte[]{7,111,42,-20,-43,-72,-54,89,68,38,8}, 48)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-52,35,73,111,65,38,-59,-30,-59,98,7,127,63,88,-75,28,115,73,-87,-104,-109,-105,108,71,122}, 76), com.pp.gossiphub.Guard.d(new byte[]{-103,-7,-56,67,71,60,23,-93,-14,-83,-127,-111}, 170)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,106,23,-80,-117,-76,-43,21,81,118,68,-18,-117,-45,-117,44,23,40,65,-127,-59,-30,-51,-94,-119,-116,-74,-104,120,72,50,23,-4,-111}, 154), com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-106,106,90,36,1,-18,-118,-103,-124,102,72}, 178))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-56,41,-115,44,77,-85,-55,-18,-40,102,3,105,3,-92,-97,-96,-7,-7,125,26,99,-38,-5,-72,-11,86,117,19,126,-46,-15,-106,-23,-114,43,19,43,76,-95,8,-89,-64,43,68,100,101,-31,-121,-96,-66,-37,34,91,124,95}, 80), com.pp.gossiphub.Guard.d(new byte[]{-77,-127,-124,-70,-120,116,95,62,90,123,56,117,-42,34,20,23,19,-24,-61,-17,-72,108,64,34,14,-32,-36,-66}, 130)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-61,36,-126,33,70,94,-2,-101,-29,-101,60,20,56,81,-88,-43,-14,-12,114,23,104,-49,-20,-83,-18,75,106,14,97,7,-95,-125,100,-125,36,7,32,121,65,-3,-102,-13,90,121,30,121,22,-78,-77,-77,-43,14,80,105,80,-19,-118,-19}, 69), com.pp.gossiphub.Guard.d(new byte[]{38,22,17,17,-27,-37,-78,-107,47,-52,-51,-50,-85,-103,-7,-56,67,71,60,23,-93,-12,-96,-116,-106,122,84,40,2}, 23)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{121,31,112,-42,-11,-110,-14,-110,55,15,47,72,-96,-52,-19,-44,105,14,64,6,-93,-100,99,-128,1,2,-97,62,91,-102,-37,-4,-47,120,17,100,21,-78,-116,-78,-41,62,79,104,82,-20,-115,-43,-119,47,32,38,67,-91,3,-94,-57,46,127,25,90,28,-68,-91,-71,-34,41,86,115,82}, 153), com.pp.gossiphub.Guard.d(new byte[]{-96,-112,-117,-117,123,69,40,15,-87,74,71,68,37,104,42,4,-28,-44,-42,-77,-104,60,122,57,26,-3,-60,-91}, 145))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-105,-90,78,100,3,11,59,-39}, 196) : com.pp.gossiphub.Guard.d(new byte[]{74,124,12}, 30));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-79,-104}, 145) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{-89,-113,-118,-116,117,88,106,57,-28,-58,-88}, 144) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-81,-117,-6,-67,121,78,37,85,-60,-33,-77,-97}, 156) : com.pp.gossiphub.Guard.d(new byte[]{-26,-96,-114,98,82,44,9,-26,-126,-111,-116,-98,112}, 170));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-71,-46,-10,-9,111,8,99,12,-84,-83,-87,-50,47,70,98,105,-29,-124,-34,64,-97,56,19,60,92,-99,-39,-2,-46,118,19,117,-45,-14,-105,-24,-113,40,18,44,77,-72,-55,-17,-32,102,3,81,3,-91,-84,-96,-7,-31,-67,92,125,111,-7,-98,-25,-106,50,53,51,84,-71}, 213), com.pp.gossiphub.Guard.d(new byte[]{57,-20,-60,-94,-123,113,4,19,3,-8,-51,-38,-80,-119,60,118,63,13,-16,-40,-78}, 106)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-78,-92,111,94,36}, 208), com.pp.gossiphub.Guard.d(new byte[]{42,-30,-59,-96,-124}, 100), com.pp.gossiphub.Guard.d(new byte[]{44,-14,-33,-80,-97,109}, 126), com.pp.gossiphub.Guard.d(new byte[]{-99,-123,120,74,60,77,-49,-60,-65,-121,124,85,63}, 210)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{8,4,-29,-62,-90}, 70).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{111,51,24,-15,-36,-84}, 61).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-24,-76,99,75,32,67,-49,-50,-82,-70,-121,61,114,46,23,-5,-35,-91,-42,61,100,54,0,-30,-33,-95,-113,97,5,113}, 200));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-8,112,9,100,13,-86,-101,-86,-50,15,71,96,85,36}, 51) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-78,81,118,71,-18,-117,-30,-117,45,36,40,65,-86,-59,-30,-45,98,6,71,-1,30,-70,-113}, 146) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-23,-69,98,72,33,68,-50,-51,-81,-123,-122,62,-35,-6,-18,122,31,104,23,-79,-78,116,-109,52,25,48,73,-79,-51,-22,-15,106,14,79,-57,82,87,60,42,-58,-127,32,121,88,-3,-102,-28,-102,63,16,55,83,-79,20,-77,-44,59,80,104,105,-19,-118,-27,-118,46,47,39,64,-83,-60,-28,-17,97,6,32,-2,29,-70,-106,-70,-34,31,87,112,69,-12,-107,-19,-111,54,4,46,75,-78,-53,-20,-18,-88,71,96,92,-28,-123,-16,-127,39,24,-98,61,90,-93,-38,-1,-58,119,16,112,20,-76,-75,113,-112,41,22,45,74,-75,-54,-17,-51,103,1,66,-60,-29,-124,-44,-128,-40,30,-99,60,93,-122,-39,-1,-16,118,19,124,19,-76,-113,-80,-55,62,77,107,108,-22,-113,-41,71,102,3,125,3,-92,-115,-96,-8,-7,-68}, 201),
                    com.pp.gossiphub.Guard.d(new byte[]{-4,-85,-125,104,11,7,6,-26,-62,-65,-59,-28,-124,-15}, 175) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{126,9,-13,-101,-82,-111,125,23}, 94) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{64,17,-21,-48,-66,-98,104,25,57,21,-7,-61,-79,-33,50,69,56,10,-32,-115,-87,-123,126,76,58,71,-1,-54,-79,-111,34,117,50,39,55,-39,-100,-71,-97,117,87,32,86,-13,-37,-95,-46,120,94,60,26,-20,-62,-65,-54,104,93,51,9,-91,-49,-90,-101,33,71,90,48,24,-18,-38,-82,-112,119,89,120}, 96)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{23,28,-30,-56}, 84)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-4,-86,-109,100,77,41,18,-91,-22,-74,-113,99,69,77}, 172), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-113,-96,-104,97,73,47,27,-88,-60,-87,-107,109,70,38,64}, 175)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,83,11,-83,-92,-88,-63,54,69,98,93,-30,-121,-24,-65,-40,1,92,124,125,-7,-98,-62,-106,51,2,51,84,-71,16,-81,-56,11,76,109,109,-23,-114,-26,-122,35,27,-29,2,-89,-110,-33,-8,-62,124,29,76,25,-65,-74,-74,-45,60,-109,-6,17,-74,-128,-82,-54,11,75,108,71,-24,-127,-18,95,-92,-25,-118,-92,56,45,7,108,36,-47,-109}, 142), com.pp.gossiphub.Guard.d(new byte[]{-29,-85,-112,102,80,97,52,13,-1,-45,-81,-102,121,77,49,24,-8,-107,-99,-73,50,25,4,29,-10,-28,-120,-62}, 166)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,20,61,90,-85,-38,-1,-44,119,16,101,20,-76,-65,-79,-42,43,78,106,108,43,-54,-17,-49,103,0,123,4,-91,-120,97,72,49,-5,-59,-88,-46,58,-37,-34,-27}, 128), com.pp.gossiphub.Guard.d(new byte[]{-62,-50,-78,-99,50,7,22,4,-3,-50,-89,-113,116,63,115,56,8,-13,-43,-67,-40,-11,-80,-57}, 140))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,71,-23,-113,-64,-122,35,20,35,68,-66,-64,-103,-11,-99,58,5,58,95,-97,23,-74,-45,7,-109,50,87,-123,-49,-23,-19,-84,75,108,117,-24,-128,-63,-123,34,11,34,71,-66,-1,-104,-19,-100,60,61,57,94,-120,22,-75,-46,6,82,119,64,-17,-119,-52,-116,45,2}, 172), com.pp.gossiphub.Guard.d(new byte[]{-6,-82,-104,96,78,62,70,-93,-124,-124,-121,111,69,77,63,9,-7,-101,-106,-112,123,82,56,6,-15,-109,-103,-108,105}, 172))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{64,71,112,-33,-2,-101,-10,-101,61,52,56,81,-71,-43,-14,-51,114,23,69,15,-87,-86,-84,-51,22,-119,40,65,-84,-59,-30,-45,98,7,127,63,88,-79,-36,-3,-54,121,31,90,22,-77,-112,-77,-44,57,-112,47,72,-104,-52,-19,-38,105,15,70,6,-93,-116}, 162), com.pp.gossiphub.Guard.d(new byte[]{-44,-45,-28,-77,-15,-71,-111,97,73,40,76,-37,-58,-88,-122}, 54)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,41,68,101,92,-31,-122,-101,-66,-37,35,91,124,75}, 71), com.pp.gossiphub.Guard.d(new byte[]{55,-14,-36,-78,-107,99}, 116)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,30,37,67,-114,-62,-25,-1,-97,57,58,60,93,-80,25,-72,-48,62,-102,52,84,-70,11,112,-113,40,7,44,76,-115,-55,-18,-55,102,2,67,3,-92,-119,-96,-8,-13,125,26,68,-38,-7,-98,-17,-106,51,26,51,85,-100,-48,-23,-60,109,10,99,10,-82,-91,-89,-64,45,-124,35,68,-108,-64,-103,-18,-99,59,58,58,95,-80}, 104), com.pp.gossiphub.Guard.d(new byte[]{-110,-108,-102,110,29,110,91,-11,-33,-8,-59,54,-41,-44,-47,-78,-14,-65,-126,126,65,41,31,-17,-119,-104,-122,127,72,33,13,-10}, 193))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-125,32,97,-94,63}, 163) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-104,53,118,-73,20,3,19,-24,-47,-83,-126,104,22,107,-118,46,27}, 184) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-79,-104}, 145) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-88,-49,-23,-32,108,13,85,9,-81,-96,-90,-61,46,-125,34,70,-89,48,-34,-6,-44,-95,-102,57,94,-67,-42,-14,-7,115,20,126,16,-87,-112,-83,-54,30,74,110,111,-25,-128,-39,68,99,4,121,0,89,-95,-35,-6,-55,122,30,95,23,-80,-96,-76,-44,31,81,118,112,46,-51,-22,-2,106,15,120,7,-95,-92,-92,-59,42}, 210), com.pp.gossiphub.Guard.d(new byte[]{-126,-124,106,94,109,93,-85,-59,-81,-56,53,6,-89,-28,33,-126,-110,-123,-109,123,94,40,91,-54,-43,-71,-103,54,29,101,83,-42,-44,-90,-122,109,72,101}, 209))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-86,-47,-10,-49,110,11,115,11,-84,-68,104,51,-12,-35,-115,-89,34,-63,-26,-7,-98,59,3,59,92,-79,24,127,-106,51,33,51,84,-65,-48,-23,-60,109,10,94,10,-82,-91,-89,-64,50,68,100,101,33,-64,-104,-11,93,124,29,95,25,-66,-94,-74,-46,25,83,116,70,-16,-119,-2,68}, 212), com.pp.gossiphub.Guard.d(new byte[]{-58,-39,-79,-110,97,84,112,10,-32,-39,-87,-103,42,72,104,17,-25,-55,-83,-121,34,117,50,62,16,-18,-35,-72,-114,112,87,57,86,-36,-16,-13,-38,69,66,55,39,-55,-123,-27}, 150))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,31,52,84,-107,-47,-10,-63,110,10,75,11,-84,-127,-88,-64,11,69,98,124,34,-63,-26,-14,-98,58,59,59,92,-87,-40,-15,-55,117,18,120,18,-73,-114,-81,-56,10,-116,43,76,-80,-56,-31,-4,101,3,78,2,-89,-69,-33,-7,-6,-78,-107,-12}, 119), com.pp.gossiphub.Guard.d(new byte[]{-64,-48,-90,-102,116,72,57,1,-23,-115,-100,-118,115,68,45,9,-14,-123,-105,-82,81,15,110,113}, 150)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,111,1,-89,-104,-34,-5,-52,123,28,102,24,-79,-99,-75,-46,45,82,119,119,47,-50,-21,-1,-85,74,111,125,-25,-127,-59,68,99,4,93,0,88,-103,-35,-6,-45,122,31,102,23,-80,-123,-76,-44,21,81,118,112,46,-51,-22,-2,106,15,120,7,-95,-92,-92,-59,42}, 132), com.pp.gossiphub.Guard.d(new byte[]{112,32,22,-22,-60,-72,-64,-39,62,122,57,21,-1,-53,-71,-125,115,21,24,26,-15,-44,-66,-100,107,13,7,14,-13}, 38))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-6,-33}, 149), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-97}, 168), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{31,-17,-53,-71,-125,127,90,58,44,-10,-48,-87,-100}, 123), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-31,-54,-78,-74,108,66,48,12,-25,-58,-79}, 140), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{70,48,19,-17,-19}, 35), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-66,-45,-11,-10,112,9,96,13,-85,-84,-86,-49,32,71,97,104,-28,-123,-35,65,96,57,19,61,91,-100,-38,-1,-56,119,16,106,20,-75,-103,-79,-42,49,78,107,107,43,-54,-17,-3,103,0,117,4,-91,-100,97,-128,-39,49,93,122,69,-6,-98,-57,-105,48,29,52,85,-83,-47,-11,-53,-82,77,106,126,-22,-113,-9,-121,32,62,36,68,-125,-63,-26,-54,-98,58,49,59,92,-82,-40,-15,-43,-75,84,117,88,-15,-106,-1,78,109,10,77,10,-81,-124,-89,-64,59,68,101,82,33,-64,-103,-60,-99,59,60,58,95,-81,-41,-15,-8,116,21,77,17,-74,-111,110,-115,42,62,42,79,-72,-57,-31,-28,100,5,106,1,-91,-69}, 214), com.pp.gossiphub.Guard.d(new byte[]{19,3,-8,-51,-38,-80,-119,60,77,63,11,-15,-47,-65,-106,117,71,59,30,-2,-113,-88,-116,101,71,47,13,-90,-121,-123,-115,97,64,41,65,-44,-19,-58,-108,-72,59,28,121,25,-6,-39,-96,-102,103,28}, 67));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-82,-128,107,90,32}, 204), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-24,-60,-93,-126,102}, 134), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{86,44,1,-22,-59,-53}, 36), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{29,61,-58,-12,-126,-95,79,121,5,36,-60,-24,-124,-57,68,112,29,38,-48,-14}, 84)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{56,-20,-63,-66,-104,114,20,21,0,-2,-35,-17,-95,120,88,56,3,-19,-51,-25,-92,100,74,36,14,-32,-60,-38,-83,-107,35}, 122));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{123,44,12,-8,-37,-76,-128,122,81,113,18,-60,-49,-66,-124,39,10,7,9,-32,-57,-95,-56,35,67,47,4,95,-52,-46,-65,-112,127,77,120,20,-2,-48,-73,-104,125,68,36,79,-25,-34,-20,-124,100,69,49,71,-25,-45,-91,-118,110,64,34,51,27,-67,-53,-78,-114,113,81,57,86,-41,-43,-67,-107,125,81,43,11,-2,-60,-27,-32,3}, 58)
                + com.pp.gossiphub.Guard.d(new byte[]{21,29,-70,-64,-73,-126,54,84,38,22,-78,-34,-91,-101,125,68,40,14,-86,-21,-87,-119,97,73,37,7,-25,-46,-88,-13,-34,109,80,62,27,-22,-35,-9,-107,122,90,39,19,-14,-60,-17,-127,120,94,107,5,-17,-50,-82,-123,108,69,47,66,-64,-60,-46,-73,-109,60,95,51,11,-3,-44,-94,-103,109,19,61,31,-80,-5,-85,-127,105,76,56,8,-27,-121,-78,-118,36,83,55,19,-29,-9,-33,-82,-103,59,67,54,13,-27,-106}, 92)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{123,58,23,-4}, 60)) + com.pp.gossiphub.Guard.d(new byte[]{95,-74}, 127) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{119,-108,21,22,-13}, 87) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{72,-96,-13,-41,-66,-103,117,73,60,88,-4,-45,-84,-44,102,65,56,30,-24,-114,-113,-123,101,75,39,11,-30,-118,-27,-76,98,91,17,1,19,-78,-99,-97,-119,99,73,44,24,-70,-107,-69,-127,50,120,62,27,-21,-33,-94,-118,126,64,39,9,-25,-55,-28,-128,99,83,36,44,80}, 97));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{125,50,18,-17,-37,-70,-116,55,119,49,25,-6,-36,-15,-40,79,108,33,13,-24,-63,-92,-121,105,67,60,81,-73,-117}, 62)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{19,17,-20,-59}, 81));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,116,29,-69,-68,-70,-33,54,87,113,114,-12,-107,-6,-111,55,34,46,75,-109,11,-86,-49,48,71,96,78,-28,-123,-16,65,98,31,28,-3,28,-67,-120,-71,-34,41,86,115,115,-13,-108,-23,-112,40,41,45,74,-93,-54,-18,-27,103,0,125,-60,-29,-124,-44,-128,-40,30,-99,60,93,-66,-39,-1,-1,118,19,100,19,-76,-114,112,-113,40,20,44,76,-107,-55,-17,-32,102,3,95,3,-91,-90}, 160), com.pp.gossiphub.Guard.d(new byte[]{-23,-103,-82,91,112,26,39,-78,-25,-107,-67,71,107,5,46,-50,-119,42,103,-92,5,15,38,-37,-127,-121,-102,-80,88,110,26,46,-36,-4}, 185))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{-116,41,106,-85,8}, 172) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{14,8,-26,-6,-54,-76,-111,126}, 66) : (days + com.pp.gossiphub.Guard.d(new byte[]{-18,-87,109,82,57}, 206))) + com.pp.gossiphub.Guard.d(new byte[]{60,19}, 28) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-18,-87,105,93,35,10,-19,-114}, 206) : com.pp.gossiphub.Guard.d(new byte[]{-88,-29,-93,-109,109,64,39,18,-87}, 136)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{111,36,26,-16,-120,-116,-125,124}, 44)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{127,30,77,-64,-29,-102,-55,68,78,37,0,-22,-48,-89,-63,75,122,71}, 47), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,95,9,-81,-89,102,-123,34,54,34,71,-86,-1,-104,-30,92,123,28,96,24,-80,-87,-75,-45,20,82,119,107,-17,-119,-54,77}, 140), com.pp.gossiphub.Guard.d(new byte[]{110,40,3,26,-16,-50,-71,-37,113,92,33,87,-11,-38,-92,-102,119,85,113}, 34))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,22,88,113,113,53,-44,-11,-25,113,23,79,-50}, 91) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{123,28,70,24,-79,-119,117,-108,53,19,49,86,-80,-50,-21,-63,107,12,119,8,-95,-95,-91,-62,59,66,102,103,-33,-2,-101,-16,-101,61,52,56,81,-71,-43,-14,-33,114,23,105,15,-88,-109,-84,-51,58,-119,40,65,-109,-59,-30,-45,98,7,126,-1,30,-69,-109,-69,-36,39,88,113,90,-11,-109,-44,-110,52,20,-17,14,-85,-124,-85,-52,54,72,97,124,-27,-125,-60,-126,39,16,-97,62,91,-80,-37,-4,-57,120,17,73,21,-78,-101,-78,-42,23,-113,46,75,-106,-53,-20,-41,104,1,108,-59,-28,-123,-28,-127,38,32,94,122,99,-5,-99,-34,88,119,16,90,20,-75,-92,-79,-42,39,78,107,83,43,-54,-17,-19,103,1,72,4,-91,-115,-95,-58,-63,126,27,73,27,-67,-76,-72,-47,9,85,114,76,-14,-105,-3,-113,41,42,44,77,-107,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53,-99}, 155),
                com.pp.gossiphub.Guard.d(new byte[]{117,40,54,13,-67,-41,-66,-125,57,75,34,6,-27,-37,-95,-122,98,16}, 33) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-124,-89,-121,119,73,92,59,83}, 164) : com.pp.gossiphub.Guard.d(new byte[]{-100,-65,-97,111,81,52,19,-26,-102}, 188)) + com.pp.gossiphub.Guard.d(new byte[]{-102,-118,-103,97,83,117,29,-25,-110,-66,-126,47,90,44,28,-85,-21,-86,-100,110,80,36,16,-26,-126,-113,-113,-120,62,95,57,23,-11,-50,-7}, 186)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-15,125,26,77,26,-65,-112,-73,-48,42,-108,51,84,-108,-48,-24,-29,109,10,100,10,-81,-106,-89,-64,16,68,100,111,-31,-122,-96,-66,-37,35,91,124,84,-8,-112,-47,-107,50,44,-14,17,-74,-70,-82,-53,60,75,109,104,-24,-127,-18,69,-84,-30,-95,-107,105,105,95,41,25,-69,-12,-74,-113,62}, 64), com.pp.gossiphub.Guard.d(new byte[]{34,-31,-43,-87,-87,-97,105,89,123,52,-10,-49}, 99))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,3,69,99,110,-30,-121,-17,-65,-40,35,92,125,111,-7,-97,-38,-106,51,43,51,84,-82,-48,-23,-61,109,11,76,10,-81,-73,103,-122,35,29,35,68,-101,-64,-104,-45,-99,58,32,58,94,-97,25,120,91}, 72), com.pp.gossiphub.Guard.d(new byte[]{91,90,44,30,-32,-44,-96,-102,124,86,112,36,-21,-44,-30,-59,36}, 26)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-40,-106,51,34,51,84,-71,-48,-23,-47,-83,76,109,111,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,59,54,58,95,-121,-41,-16,-54,116,21,127,17,-73,-88,-82,-53,19,-117,42,79,-99,-57,-32,-43,100,4,67,1,-90,-73,30,117,61,-8,-50,-80,-114,118,66,48,84,-35,-35,-90,-39}, 25), com.pp.gossiphub.Guard.d(new byte[]{-7,-76,-126,124,66,50,6,-12,-112,-127,-127,122}, 184))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{-5,-70,-116,126,64,52,0,-6,-35,-65,-48,105,79,36,0,-18,-50,-25,-56,87,74,32,5,-16,-57,-31,-125,-112,110,68,124,16,-1,-64,-8,-106,120,81,116,18,-15,-59,-71,-103,111,89,41,75,-25,-56,-90,-110,103,73,40,26,-84}, 186));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,118,27,-68,-119,-72,-48,17,-107,52,85,-105,-47,-9,-30,110,11,99,11,-84,-105,-88,-63,19,69,99,110,-30,-121,-33,-65,-40,34,92,125,87,-7,-97,-48,-106,51,43,-13,18,-73,-91,-81,-56,61,76,109,70,-23,-113,-52,70,-83,-25,-81,-115,114,69,22}, 158), com.pp.gossiphub.Guard.d(new byte[]{108,34,2,-1,-50}, 47)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,92,-13,-108,-7,93,111,8,125,12,-84,-85,-87,-50,24,-122,37,66,-94,-62,-25,-33,-97,56,16,60,93,-92,-39,-2,-16,118,19,108,-45,-14,-105,-57,-113,40,19,44,77,-115,-55,-18,-58}, 182), com.pp.gossiphub.Guard.d(new byte[]{-119,-87,75,9,17,45,-50,-12,-97,-102,-72,74,114,25,60,-72,-6,-103,-79,81}, 199))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,45,68,101,74,44,-64,-103,-18,-99,59,58,58,95,-121,23,-74,-45,63,83,117,122,-16,-119,-26,-115,43,44,-22,9,-82,-78,-90,-62,4,67,100,76,-32,-71,-128,-67,-38,55,90,126,127,55,-42,-13,-40,115,21,92,16,-87,-127,-83,-54,39,74,111,81,-25,-128,-5,-124,37,18,-31,0,89,-117,-35,-6,-53,122,31,116,23,-79,-78,-76,-43,58,-114}, 71), com.pp.gossiphub.Guard.d(new byte[]{110,42,19,-93,-42,-82,-64,-86,109,88,124,20,-12,-103,-106,-104,120,24,6,28,-3,-59,-16,-65,102,66,34,14,-7}, 38)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-80,-55,1,77,106,108,42,-55,-18,-52,102,2,79,3,-92,-119,-96,-8,-7,-67,-18,-76,-107,109,24,-73,-48,63,84,117,76,-15,-106,-36,-114,42,51,43,76,-73,8,-89,-64,42,68,101,92,-31,-121,-96,-66,-37,52,91,124,70,-8,-110,-14,85,116,21,118,17,-74,-125,-82,-54,11,-117,42,79,-114,-57,-32,-49,100,5,106,1,-90,-96,30,-67,-38,20,90,127,127,55,-42,-13,-15,115,21,92,16,-87,-127,-83,-54,53,74,111,66,-25,-127,-62,68,99,4,121,0,89,-78,29,-68,-35,13,89,127,112,-10,-109,-6,95,-78,81,118,69,-18,-118,-63,-117,44,25,40,65,-72,-59,-30,-28,98,7,120,-1,30,-69,-81,123,-102,63,47,55,80,-85,-44,-11,-11,113,22,110,-50,-19,-118,-25,-118,46,37,39,64,-75,-60,-27,-36,97,6,54,62,91,-128,27,-70,-33,13,87,112,69,-12,-107,-10,-111,55,40,-18,13,-86,-127,-86,-49,54,71,96,85,-28,-123,-18,-127,39,24,94,123,84,-5,-97,-3,114,-99}, 80)
                        + com.pp.gossiphub.Guard.d(new byte[]{102,3,108,3,-92,-119,109,-65,-40,45,92,124,123,-7,-98,-56,86,117,18,120,18,-74,-69,-81,-56,37,76,108,109,41,-56,-31,-15,101,3,68,2,-89,-114,31,-66,-37,37,91,125,116,-8,-111,-7,-107,50,13,50,87,-123,0,-82,-53,11,75,108,65,-24,-127,-38,-123,35,36,34,71,-107,-1,-103,-48,-100,61,37,-7,24,-79,-84,-75,-46,45,82,119,66,-17,-119,-52,76,107,12,92,8,-95,-106,-91,-62,39,66,102,103,-33,-2,-101,-12,-101,60,6,56,81,-116,-43,-13,-12,114,23,96,-49,88,125,36,4,-28,-52,-113,-122,97,68,100,-125,36,12,32,121,64,-3,-102,-21,-102,62,53,55,80,-113,-44,-12,-13,113,23,80,14,-85,-110,-85,-52,59,-120,39,64,-128,-60,-28,-17,97,6,16,62,91,-94,-37,-4,-45,120,16,81,-43,70,92,61,5,-80,79,104,104,-20,-115,-30,73,104,1,83,5,-94,-109,-94,-58,7,-65,-18,-115,-36,87,114,9,88,119,16,121,20,-76,-65,-79,-42,32,78,107,64,-21,-116,-16,-120,33,24,37,66,-77,2,-95,-58,-22,126,27,108,27,-67,-72,-72,-47,62,-113}, 134),
                com.pp.gossiphub.Guard.d(new byte[]{85,85,121,28,-2,-60,-80,-105,103,18,3,31,-32,-38,-19,-120,110,94,44,11,-13,-61,-95,-60,108,76,97,20,23,-9,-50,-4,-117,114,86,54,18,-72,-107,-115,-100,103,17,51,14,-32,-115,-86,-103,111,76,36,30,-90,-57,-74,-116,117,82,37,127,31,-15,-48,-5,-99,120,85,50,5,-71,-108,-93,-128,120,83,38,0,-22,-128,-21,-117,103,76,103,21,-32,-48,-74,-110,33,71,74,55,25,-7,-56,-6,-111,125,69,51,91,-98,-71}, 27)
                        + com.pp.gossiphub.Guard.d(new byte[]{58,-30,-116,-71,-97,103,8,43,15,-13,-63,-29,-123,96,77,90,126,20,-14,-47,-65,-102,108,94,57,27,-76,-36,-68,-47,113,15,0,2,-30,-122,-104,-122,103,83,102,1,-31,-43,-85,-126,101,51,30,52,18,-24,-50,-72,-108,123,22,58,1,-31,-110,-93,-107,108,65,32,1,-18,-60,-83,-115,99,6,19,52,-21,-51,-81,-123,-72,127,90,61,91,-20,-48,-86,-125,99,84,56,83,-9,-33,-90,-122,124,66,34,6,-17,-57,-68,-57,113,76,48,11,-94,-13,-81,-80,-118,61,89,53,27,-5,-44,-78,-110,47}, 110)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{64,101,60,28,-4,-44,-105,-114,105,76,108,56,-17,-35,-67,-105,38,98,49,10,-26,-60}, 22)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-49,-78,-111,116,80,120,78,-81,-21,-112,-80,-103,52,74,41,12,-30,-44,-80,-101,117,81,126,65,-66}, 167));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-38,-46,-85,-107,118,86,57,19,-74,-29,-67,-127,102,68,49,3,-82,-23,-87,-99,99,74,45,71,-82,-13,-108,-117,109,79,37,24,31,-6,-35,-14}, 158)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-61,-90,-122,46,28,125,5,-66,-62,-85,-62,111,4,126,93,-65,-98,-13,-42,54,16,115,88,-81,-83,-118}, 121));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,51,94,123,84,-5,-99,-44,-104,49,17,-11,20,-75,-89,-79,-42,63,78,106,109,-21,-116,-31}, 97), com.pp.gossiphub.Guard.d(new byte[]{-9,-65,-99,98,85}, 180)));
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
