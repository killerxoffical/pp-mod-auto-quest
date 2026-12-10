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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-121,-31,-43,80,86,49,81,-94,-97,-4,-37}, 183));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{84,-76,-126,-123,-123,-100,62,15,108,73,-84}, 100));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{-99,-67,95,29,29,33,-62,-8}, 211).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-127,-95,67,1,25,37,-58,-4}, 207) : com.pp.gossiphub.Guard.d(new byte[]{-43,-23,-118,-80}, 135);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{105,79,-73,-14,-80,-105,51,0,97,66,-71}, 89);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{37,14,-13,-20,-41,-83,-108,122,72,59,23,-27}, 66);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{107,36,25,-6,-63,-73,-58,77,69,49,0,-18,-46}, 44);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-126,107,95,43,14,-19,-56,-91,-126,117,11,35,12,-15,-46,-87,-81,-106,124,78,57,21,-21}, 115);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-53,-22,-7,-76,95,102,117,-106,19,16,-15,-79,108,90,36,26,-18,-118,-124,-121,99,6,21,5,-19,-57,-83}, 155);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{29,33,-62,-8}, 79);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{79,-77,-116}, 126);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{21,-14,-2,-48,-82,-112,122,78,48,23,-7,-18}, 97),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{113,36,3,10,-20,-44,-88,-126,58,111,61,5,-1,-45,-67,-112,115,69,57,0,-32}, 34))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-112,-118,98,64,45,5,95,-22,-46,-4,-115,127,75,49,17,-17,-107,-75,-125,98,17,57,1,-6,-56,-85,-103,99,93,49,73,-90,-11,-88,-122,99,82,37,127,26,-14,-53,-75,-106,118,89,51,86,-12,-38,-73,-46,120,94,60,26,-20,-64,-89,-54,125,64,34,70,-22,-62,-91,-117,98,73,94,50,93,-52,-21,-6,-75,80,103,118,52,-60,-8,-4}, 197))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-49,-47,-95,-109}, 138), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{107,12,99,8,-96,-85,-91,-62,51,66,103,95,31,-72,-112,-68,-35,37,89,126,126,54,-43,-14,-35,114,22,91,15,-88,-116,108,-117,44,51,40,65,-72,-59,-30,-47,98,6,65,-1,28,-99,-88,123,-102,63,47,55,81,-110,-44,-11,-36,-79,80,105,125,45,-52,-19,-46,105,15,64,6,-93,-69,-93,-60,7,64,25,116,-35,-4,-99,-51,-103,62,9,54,83,-109,-45,-12,-48,-80,79,104,75,-20,-116,-51,-119,46,49,38,66,-123,-61,-28,-55}, 139),
                com.pp.gossiphub.Guard.d(new byte[]{-31,-94,-118,120,68,41,28,-86,-28,-89,-125,99,5,-90,-29,22,-127,-126,-83,-111,106,79,62,90,-2,-39,-70,-109,102,24,115,2,-29,-39,-84,-117,126,12,109,74,-57,-57,-87,-53,87,75,44,22,-95,-45,-38,-86,-120,108,27,61,12,-15,-45,-77,-122}, 177))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-110,-79,32,83,118,13}, 194));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{122,47}, 90) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-18,-61,-88,-52,73,69,38,27,-13,-61,-73,-60,80,87,40,20,26}, 112));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-104,-7,80,124,29,123,25,-66,-120,-74,-45,57,83,116,79,-16,-119,-55,-115,42,19,-22,9,-82,-97,-90,-62,5,67,100,81,-32,-71,-85,-67,-37,22,90,127,79,-9,-112,-22,-108,53,22}, 32), com.pp.gossiphub.Guard.d(new byte[]{-32,-35,75,107,27,37,-56,-17,-23,-69,66,101,16,54,-58,-26}, 209))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-47,-35,-75,-99,121,92,38}, 148) : com.pp.gossiphub.Guard.d(new byte[]{-122,35,8,35,68,-65,-64,-103,-36,-99,58,9,58,95,-90}, 102)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{38,12}, 67) : com.pp.gossiphub.Guard.d(new byte[]{-42,-67}, 180);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-44,-92,-125,77,93,49,1,-23}, 181), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-30,-15,-68,71,126}, 147));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{75,110}, 61));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,22,35,68,-106,-64,-103,-39,-99,58,19,-6,25,-66,-94,-74,-45,36,83,117,112,-16,-119,-26,77,108,13,79,9,-82,-126,-90,-61,40,67,100,95,32,-1,-104,-11,-100,61,30,57,95,-106,-42,-13,-36,-77,82,119,117,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-15,99,4,127,0,89,-105,-35,-6,-45,122,30,85,23,-80,-86,116,-109,52,39,48,72,-113,-51,-22,-39,106,14,73,7,-96,-115}, 102), com.pp.gossiphub.Guard.d(new byte[]{-2,-91,-116,100,9,33,9,-90,-54,-74,-61,97,83,37,62,10,-8,-100,-70,-38,119,93,32,86,-12,-41,-80,-99,100,94,59}, 173)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-32,-63,-91,68,101,67,-31,-122,-128,-66,-37,49,91,124,71,-8,-111,-47,-107,50,11}, 40), com.pp.gossiphub.Guard.d(new byte[]{-113,-3,-72,94,108,16,59,-46}, 190)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,110,27,-68,-82,-72,-47,17,85,114,91}, 158), com.pp.gossiphub.Guard.d(new byte[]{5,28,-13,-35,-14,-72,126}, 86)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,50,89,126,83,-10,-110,-43,-109,52,25,-16,15,-88,-88,-84,-52,7,73,110,72,-26,-125,-6,-125,36,52,32,121,64,-3,-102,-46,-102,63,16,55,81,-104,-44,-11,-19}, 92), com.pp.gossiphub.Guard.d(new byte[]{-37,-59,-77,-108,96,86,114,48,-13,-52,-95,-104,98,95}, 152)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,108,-23,-114,-19,-122,35,12,35,68,-65,-64,-103,-18,93,124,29,114,25,-66,-119,-74,-45,58}, 172), com.pp.gossiphub.Guard.d(new byte[]{0,10,-15,-47,-84,-66,-121,61,114,58,23,-4}, 68)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{17,-67,-43,-1,-48,78,66,40,20}, 116));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-4,122,31,118,23,-79,-78,-76,-43,21,81,118,93}, 61), com.pp.gossiphub.Guard.d(new byte[]{92,85,54,31,-7,-108,-110,-106,117,66,42,29,-2}, 25)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-31,-49,-96,-119,75,77,36,9,-18,-54,-21,-121,108,79}, 143));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,127,20,-75,-116,-79,-42,55,78,107,127,-21,-115,-42,-120,33,24,37,66,-77,-62,-26,-19,-97,56,28}, 151), com.pp.gossiphub.Guard.d(new byte[]{34,-16,-61,-68,-103,98,94,47}, 114)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{39,100,-95,-64,-63,-62,-99,30,31,62,123,-72,-37,-40,-43,116,53,118,17,-110,-109,-78,-17,44}, 197));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,63,84,117,76,-15,-106,-9,-114,43,63,43,77,-106,-56,-31,-40,101,2,115,2,-90,-83,-33,-8,-36,-68,91,124,81,-8,-111,-23,-107,50,5,50,86,-99,-49,-24,-9,108,13,117,9,-82,-125,102,-123,34,54,34,71,-80,-1,-103,-36,-100,61,18}, 87), com.pp.gossiphub.Guard.d(new byte[]{100,41,11,-30,-54,-80,-116,32,79,95,46,15,-20,-43,-85,-100}, 39)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-39,-38,-37,122,55,116,23,-108,-111,-80,-15,50,77,78,79,-18,-85,-24,-117,8,5,36,101,-90}, 59));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,101,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-63,-109,52,15,48,73,-121,-51,-22,-61,106,14,69,7,-96,-70,100,-125,36,5,32,120,118,-3,-102,-21,-102,63,7,-9,22,-77,-95,-77,-44,33,80,104,111,-19,-118,-29,74,107,46,85}, 162), com.pp.gossiphub.Guard.d(new byte[]{121,43,29,-10,-62,-80,-44,82,81,50,31,-6,-64,-71,-52,45,10,5,7,-28,-51,-27,-96,102,84,40,3,26,-66,95,90,105}, 58))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-19,-98,59,43,59,92,-98,-40,-15,-34,-75,84,117,103,-15,-106,-1,-114,42,45,43,76,-95,8,-91,-32,23}, 33), com.pp.gossiphub.Guard.d(new byte[]{-9,-86,-123,111,0,118,48,93,126,61,72}, 164))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,99,26,-65,-104,-73,-48,42,84,117,103,49,-48,-23,-23,109,10,101,10,-82,-81,-89,-64,2,68,101,80,33,-64,-103,-47,-99,58,23,58,95,-102,23,-74,-45,62,83,116,79,-16,-119,-10,-115,42,56,42,78,-105,-57,-32,-37,100,5,114,1,-89,-110,-34,-5,-35,-69,90,127,94,-9,-112,-22,-108,53,26}, 157), com.pp.gossiphub.Guard.d(new byte[]{-97,-126,104,77,56,15,-87,-51,-87,-110,96,86,99,3,-95,-42,-34,-78,-108,120,27,63,20,-7,-34,-70,-43,117,93,54,81,-32,-50,-67,-98,123,68,56,13,-90}, 207))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,36,77,106,85,-22,-113,-16,-121,32,54,36,68,-99,-63,-26,-31,-98,59,12,59,93,-108,-40,-15,-41,-75,84,117,103,-15,-106,-31,-114,43,6,43,76,-100,-56,-32,-21,101,2,116,2,-90,-89,31,-66,-38,48,-101,58,95,-99,-41,-16,-32,116,20,95,17,-74,-104,-82,-53,60,75,109,110,-24,-127,-10,69,100,5,123,1,-90,-69,-34,-6,-5,-69,90,127,65,-9,-112,-7,-108,52,53}, 80), com.pp.gossiphub.Guard.d(new byte[]{40,-10,-59,-90,-125,124,64,53,80,-30,-37,-66,-104,43,72,44,72,-26,-46,-27,-120,102,67,50,20,95,-88,-99,-65,-109,123,75,57,20,-30,-48,-90,-128,60}, 120))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,110,3,-92,-97,-96,-7,-58,125,26,72,26,-66,-89,-73,-48,43,84,117,66,-15,-105,-62,-114,43,13,-21,10,-81,-114,-89,-63,4,68,101,125,-31,-121,-76,126,-99,58,21,58,94,-97,-41,-16,-57,116,20,85,17,-74,-121,-82,-53,51}, 134), com.pp.gossiphub.Guard.d(new byte[]{122,40,27,-12,-47,-86,-106,103,81,97,4,16,-66,-45,-77,-113,58,84,57,3,-11,-35,-6}, 42))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,127,122,-10,-109,-5,-109,52,15,48,73,-101,-51,-22,-43,106,15,65,7,-96,-115,-92,-60,15,65,102,64,-34,-3,-102,-1,-102,62,48,55,80,-91,-44,-11,-51,-79,80,105,87,-19,-118,-47,-118,46,37,39,64,-98,-60,-28,-27,-81,-114,-111}, 92), com.pp.gossiphub.Guard.d(new byte[]{-51,-33,-87,-118,126,64,38,0,-90,-60,-89,-128,109,84,46,43,80,-77,-110}, 142))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,67,-16,-119,-39,-115,42,44,42,79,-96,7,-90,-61,61,67,100,123,-32,-72,-77,-67,-38,0,90,126,127,57,24,123}, 179), com.pp.gossiphub.Guard.d(new byte[]{-16,-85,-122,110,118,80,58,92,-14,-44,-9,-42,57}, 163)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-31,-54,-86,-107,121,85,46,16,-5,-42,-94,-100,123,93,114,23,-15,-58,-94,-120,104}, 160) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,66,-119,-61,-28,-50,96,57,0,61,90,-79,26,-71,-34,49,86,114,115,-13,-108,-57,-112,40,47,45,74,-93,10,102,72,103,0,111,4,-92,-81,-95,-58,-49,126,27,99,27,-68,-108,-72,-47,41,85,114,122,50,25,-80,-55,60,77,106,124,-22,-113,-49,-121,32,13,-28,3,-92,-70,-96,-7,-64,125,27,71,26,-65,-122,-73,-48,18,-99}, 105),
                com.pp.gossiphub.Guard.d(new byte[]{76,73,63,15,-15,-46,-95,-43,85,67,34,81,114,47,108,-51,78,89,37,30,-5,-62,-26,-94,101,78,39,18,-96,-71,-98,-102,-119,114,94,60,11,-73,-98,-101,-101,51,126,62,23,-26,-64,-28}, 28))));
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
                com.pp.gossiphub.Guard.d(new byte[]{80,105,70,-19,-118,-29,71,105,14,119,6,-94,-91,-93,-60,30,-128,95,120,81,-4,-99,-28,89,120,17,126,21,-78,-105,-78,-42,17,79,104,69,44,-53,-20,-18,104,1,79,5,-94,-65,-94,-57,62,127,24,109,-36,-5,-100,-32,-104,49,4,53,83,-108,18,118,32,-3,-53,-69,-123,110,93,105,41,-9,-42,-30,-60,-29,-124,-25,-128,-39,33,93,123,100,-6,-98,-33,87,118,19,67,19,-75,-74,-80,-55,32,-115,44,77,-72,-55,-18,-40,102,3,124,3,-91,-84,-96,-7,-31,-67,92,125,105,57,110,7,30,-6,-38,-74,-75,112,87,46,78,109,10,115,10,-82,-81,-89,-64,26,68,101,100,-31,-122,-107,126,-99,58,44,58,95,-90,-41,-16,-14,116,21,115,-47,-16,-119,-24,-115,43,44,42,79,-98,-57,-32,-63,100,4,69,-63,-32,-71,-108,-67,-38,37,90,127,72,-9,-112,-7,-108,52,53,49,86,-89,-50,-24,-56}, 176),
                com.pp.gossiphub.Guard.d(new byte[]{119,55,25,-69,-57,-69,-100,102,17,63,29,-82,-61,-87,-100,42,95,33,20,-17,-47,-85,-111,61,1,20,62,14,-67,-101,-117,-120,124,78,62,19,-30,-108,-110,-126,97,23,111,15,-17,-61,-67,-113,41,92,40,70,-32,-36,-77,-114,110,82,90,126,26,-3,-42,-65,-118,52,23,38,7,-3,-48,-73,-126,48,9,110,30,-23,-33,-65,-103,40,64,51,12,-32,-58,-79,-63,102,118,76,46,8,-75}, 57)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-5,-112,40,35,45,74,-69,-54,-17,-52,103,0,122,4,-91,-67,-95,-58,-64,-66,93,122,126,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-6,110,11,114,11,-84,-96,-88,-63,46,69,99,110,-30,-121,-33,127,-98,58,27,59,92,-122,-40,-15,-55,-75,84,117,83,-15,-106,-16,-114,43,1,43,76,-73,-56,-31,-31,101,2,123,2,-90,-89,31,-66,-37,46,91,124,108,56,-41,-16,-48,116,21,108,17,-74,-70,-82,-53,32,75,109,110,40,-59,-58,-15,-92,67,100,100,-32,-71,-106,-67,-37,22,90,127,87,55,-42,-13,-33,115,21,90,16,-87,-122,-83,-53,12,-118,41,78,-75,-58,-29,-13,99,4,70,0,89,-74,29,-68,-35,15,89,126,71,-10,-109,-26,-109,53,54,-16,15,-88,-127,-84,-52,7,73,110,85,-26,-125,-47,67,98,7,121,63,88,-79,-36,-4,-3,121,29,115}, 19),
                com.pp.gossiphub.Guard.d(new byte[]{121,58,25,-15,-104,-74,-107,118,91,38,28,-27,-112,-90,-99,45,95,63,24,-32,-53,-77,-118,124,4,47,13,-30,-53,-38,-70,-35,104,84,122,72,-72,-45,-77,-125,125,80,55,95,-80,-30,-69,-127,120,66,103,13,-19,-47,-81,-122,97,3,46,14,-25,-10,-48,-3,-107,104,26,59,20,-8,-43,-66,-111,119,28}, 60))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,0,49,86,-104,-50,-21,-21,107,12,97,-56,-25,-128,-3,-124,37,9,33,70,77,36,29}, 116), com.pp.gossiphub.Guard.d(new byte[]{29,4,-21,-59,-81,-115,40,78,40,95,-92}, 78)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-42,-123,-120,-85,82}, 103));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{65,-42}, 97) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-77,-100,117,15,10,12,-1,-61,-88,-122,105,85,34}, 179));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{60,-42,-8,-97,-80,83,119,31}, 127)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-107,-98,126,81,59,7,-29,-53,-21,-82,96,91,55,10,-28,-35}, 211), com.pp.gossiphub.Guard.d(new byte[]{-32,-86,-124,99,116,87,51,27,-75,-108,-9}, 163));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-124,-118,107,80,54,65,-59,-15,-39,-76,-110,126}, 198), com.pp.gossiphub.Guard.d(new byte[]{101,49,31,-82,-18,-92,-114,105,66}, 49));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,76,8,-96,-85,-91,-62,44,66,103,94,31,-72,-88,-68,-36,23,89,126,104,-10,-109,-21,-109,52,28,-16,15,-88,-70,-84,-52,13,73,110,73,-26,-125,-4}, 139), com.pp.gossiphub.Guard.d(new byte[]{-9,-82,-125,104,12,7,3,-22,-51,-87,-107,96,87}, 176)), com.pp.gossiphub.Guard.d(new byte[]{-111,-32,-98,-99,105,85,45,31}, 161));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{125,55,22,-10,-49,-9,-80,121,91,50,6,-8,-34,-88,-50,73,69,56,26,-27,-55,-66}, 60));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-13,-61,-94,-117,-98,121,88,102}, 131) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,43,90,126,121,-9,-112,-54,84,115,20,75,16,-88,-87,-83,-54,30}, 93), com.pp.gossiphub.Guard.d(new byte[]{-101,-121,104,82,101,39,-21,-57,-94,-117}, 201)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,4,39,65,-124,-60,-27,-38,97,7,50,62,91,-125,27,-70,-33,29,87,113,120,-12,-107,-3,-111,54,17,46,75,-103,-53,-19,-28,104,1,126,5,-93,-92,-94,-57,56}, 106), com.pp.gossiphub.Guard.d(new byte[]{-120,-122,103,84,50,69,-59,-64,-95,-124,115,108}, 202)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,88,-23,-114,-7,-122,35,35,35,68,-71,-64,-104,-39,-99,58,19,58,94,-107,-41,-16,-51}, 172), com.pp.gossiphub.Guard.d(new byte[]{43,-17,-58,-95,-115,113,68,51}, 103)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,106,-2,-102,-36,91,122,31,75,-41,-10,-109,-28,-109,52,14,48,73,-81,-51,-22,-44,106,15,102}, 193), com.pp.gossiphub.Guard.d(new byte[]{127,54,11,-30,-112,-23,-50,95,73,47,15,-20,-59}, 52)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-126,-112,120,86,53,3,-15,-62,-18,-59,76,105,38,8,-21,-52,-85,-118,106,70,59,84,-76,-74}, 214), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-9,113,23,66,14,-85,-125,-85,-52,55,72,97,71,-27,-126,-19,-126,39,31,95,120,85,60,-37,-4,-20,120,17,126,21,-77,-66,-78,-41,15,79,104,83,-20,-115,-33,-119,47,42,38,67,-101}, 52), com.pp.gossiphub.Guard.d(new byte[]{-111,-98,126,91,47,14,-8,-117,-117,-115,101,78,40}, 210)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-20,122,30,95,23,-80,-101,116,-109,52,9,48,73,-80,-51,-22,-37,106,14,69,7,-96,-65,100,-125,36,52,32,121,78,-3,-101,-38,-102,63,16,-7,-40,59}, 61), com.pp.gossiphub.Guard.d(new byte[]{122,45,6,-12,-58,-84,-61,101,64,45,58,13,-77,-110,-11}, 41)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-13,-55,-73,-127}, 104));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-40,-32,-109,-105,127,78,58,8,-32}, 130));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,75,13,-86,-125,-86,-49,58,71,96,91,-28,-123,-59,-127,38,55,-98,61,90,-116,-38,-2,-1,119,16,123,-44,-13,-108,-62,80,111,8,127,12,-83,-108,-87,-50,0,70,99,92,-29,-123,-58,-128,-39,54,93,123,118,-6,-97,-32,87,118,19,108,19,-76,-114,-80,-55,23,77,107,102,-22,-113,-35,71,102,3,81,3,-92,-111,-96,-8,-1,125,26,115}, 144), com.pp.gossiphub.Guard.d(new byte[]{-59,-52,-70,-112,50,126,62,3,-25,-61,-87,-53,77,72,37,2,-11,-123,-30,-61,78,72,35,58,16,-18,-39}, 150)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,75,-30,-121,-28,-65,-39,28,92,125,82,57,-40,-15,-31,117,19,84,18,-73,-98,99,78,109,10,97,10,-82,-91,-89,-64,53,68,101,92,-31,-122,-72,-66,-37,36,-101,58,95,-117,23,-74,-45,38,83,116,79,-16,-119,-55,-115,42,19,42,78,-113,-57,-32,-51,100,4,79,1,-90,-89,30,-67,-38,35,90,126,117,-9,-112,-54,-108,52,63,49,86,-96,-50,-21,-46,107,12,86,8,-95,-104,-91,-62,59,-126,33,70,79,-2,-101,-29,-101,60,18,56,80,-101,-43,-14,-61,114,22,87,15,-88,-101,108,-117,44,60,40,65,-74,-59,-30,-57,98,6,71,-1,30,-69,-93,-69,-35,20,88,113,89,-11,-110,-19,-110,55,26,-17,14,-85,-71,-85,-52,57,72,96,103,-27,-126,-21}, 165), com.pp.gossiphub.Guard.d(new byte[]{-98,-120,120,7,50,10,-92,-47,-89,-121,114,122,77,53,92,-4,-37,-76,-99,100,26,117,4,-31,-37,-78,-107,124,14,107,76,-7,-49,-88,-124,115,79,40,1,-93,-50,-88,-125,-102,112,78,57}, 202)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{116,31,43,-57}, 39));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,10,78,106,97,-21,-116,-26,-120,33,24,37,66,-87,2,-95,-58,-57,126,26,91,27,-68,-90,-72,-47,41,85,114,113,-14,-105,-24}, 81), com.pp.gossiphub.Guard.d(new byte[]{-63,-49,-18,-3,-81,94,110,13,49,-39,-15,-122}, 128)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,5,39,64,-69,-60,-27,-43,97,6,1,-2,-46,60,119,59,23,-1,-62,-73,-110,113}, 106), com.pp.gossiphub.Guard.d(new byte[]{-5,-73,-101,115,70,51,22,-11,-113,-31,-51,-20,-115,-25,-119,46,25,38,67,-77,-61,-28,-33}, 183))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{105,14,107,6,-93,-102,-93,-60,3,64,25,108,29,-70,-123,122,-101,30,37,-10,-80,122,84,62,24,-29,-57}, 137) : com.pp.gossiphub.Guard.d(new byte[]{23,31,-9,-61,-89,-98,100,11,-88,-17,26,-121,38,67,-88,-61,-28,-33,96,57,60,61,90,-87,-38,-1,-58}, 82));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-62,-88}, 167) : com.pp.gossiphub.Guard.d(new byte[]{59,22}, 89);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{88,40,7,-55,-39,-75,-99,117}, 57), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-84,-122}, 201).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{18,23,22,-22,-34,-76,-98,126,25,44,24,-74,-16,-70,-108,126,88,35,7}, 65) : com.pp.gossiphub.Guard.d(new byte[]{65,102,115,30,-69,-126,-69,-36,27,88,113,68,-11,-110,-19,82,113,22,98,14,-85,-110,-85,-52,62,72,97,88,37,-60,-27,-8,97,6,1,62,91,-82,-37,-3,-8,-72,87,112,76,-12,-108,-51,-111,55,40,46,75,-105,-53,-19,-18}, 161)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-40,115,20,111,16,-87,-84,-83,-54,57,74,111,86,39,-58,-29,-9,-93,66,103,103,31,-72,-65,-68,-35,42,89,127,112,-10,-109,-56,-109,52,14,-16,15,-88,-126,-84,-52,13,73,110,114,-26,-126,-49,-125,36,9,32,120,117,61,-36,-3,-62,121,30,121,22,-78,-85,115,-110,55,26,47,72,-67,-52,-19,-43,105,14,107,6,-93,-108,-93,-59,12,64,25,122,29,-70,-109,122,-103,62,34,54,83,-92,-45,-12,-43,112,8,73,-51,-20,-115,-32,-119,46,25,38,67,-76,-61,-28,-51,96,56,57,61,90,-77,-38,-4,-36}, 54), com.pp.gossiphub.Guard.d(new byte[]{75,64,63,1,-9,-37,-14,-109,117,91,57,8,-23,-59,-22,-84,102,64,42,12,-9,-53,-30,-57,32,93,95,51,27,-9,-37,-7,-103,121,79,33,29,-2,-41,-1}, 24)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{37,-18,-56,-84,-119,106,88,36,64,-97,56,40,60,93,-86,-39,-2,-59,118,18,83,-45,-14,-105,-30,-113,41,38,44,77,-99,-55,-17,-20,-90,69,98,90,-30,-121,-2,-65,-40,26,92,125,91,57,-40,-15,-29,117,18,99,18,-74,-79,-81,-56,37}, 104), com.pp.gossiphub.Guard.d(new byte[]{17,17,-13,-45,-11,-78,127,93,48,4,-26,-64,-86,-52,71,69,46,7,-89,-55,-85,-60,78,75,47,9,18,-9,-57,-71}, 89))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-57,-89,-105,112,92,59,6,-46,-60,-94,-114,108,119,37,19,-25,-58,-81,-121}, 180), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{17,-11,-59,-34,-78,-119,116,100,50,16,-4,-46,-119,-105,97,81,48,29,-11}, 98), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-38,-74,-108,48,96,0,76,-84,-26,-93,-121,97,74,47,31,-31,-125,34,71,-107,-1,-104,-19,-100,60,61,-7,24,-79,-124,-75,-45,24,82,119,103,-17,-119,-58,-116,45,26,-23,8,-95,-70,-91,-62,61,66,102,127,31,-72,-86,-68,-35,36,89,127,104,54,-43,-13,-39,-65,81,119,68,46,-51,-22,-57,106,15,118,7,-96,-107,100,-125,36,62,32,120,115,-3,-102,-12,-102,63,6,55,80,-65,20,-77,-44,4,80,105,94,-19,-118,-7,-118,46,47,-25,6,-93,-113,-93,-60,62,64,25,110,29,-69,-68,122,-103,62,49,54,83,-84,-45,-12,-35,112,8,73}, 148), com.pp.gossiphub.Guard.d(new byte[]{-34,-36,-80,-106,50,126,30,78,-82,-7,-83,-101,42,65,33,3,-30,-64,-86,-61,96,84,34,61,18,-8,-100,-70,-120,124,89,119,66,-72,-127,-85,-46,101,95,111,28,-24,-33,-65,-123,123,77}, 150)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{80,94,50,16,-76,-4,-108,-73,48,-51,-50,-49,-84,-26,-93,-121,97,74,47,31,-31,-125,34,71,-107,-1,-104,-19,-100,61,8,57,95,-112,22,-75,-46,56,82,118,125,-17,-120,-1,-116,44,33,41,78,-104,-58,-29,-37,99,4,67,-64,31,-72,-113,-68,-36,17,89,126,96,-10,-110,-33,83,114,23,118,15,-87,-86,-84,-51,28,73,110,89,-26,-125,-24,-125,37,38}, 24), com.pp.gossiphub.Guard.d(new byte[]{-56,-10,-38,-72,-36,84,124,31,88,117,54,119,-44,85,94,62,17,-5,-57,-93,-117,43,72,60,10,-27,-54,-96,-60,112,86,32,25,12,-66,-53,-75,-120,115,91,52,18}, 128))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-35,-1,-16,15,-88,-120,-84,-51,52,73,110,114,-26,-125,-10,-125,37,38,-32,63,88,-73,-36,-4,-9,121,30,120,22,-77,-118,-77,-44,57,80,104,105,-19,-118,-7,-118,46,47,-25,-85,108,74,42,15,-24,-38,-38,-2,29,-70,-95,-70,-33,38,87,112,95,-12,-107,-32,-111,55,40,-18,13,-86,-103,-86,-50,3,71,96,114,-28,-124,-55,65,96,57,6,61,91,-106,-38,-1,-19,119,17,88,20,-75,-126,-79,-42,48,78,107,68,43,-54,-17,-51,103,1,66,4,-91,-73,-95,-57,-8,-66,93,122,73,-6,-98,-39,-105,48,32,52,85,-83,-47,-9,-16,110,10,75,-53,-22,-113,-25,-121,32,27,36,69,-82,-63,-25,-40,94,127,60,79,-38,-7,-98,-27,-106,50,63,51,84,-122,-48,-24,-27,109,10,123,-54,-23,-114,-37,-122,35,26,35,69,-98,-64,-103,-55,-99,58,5,58,94,-121,23,-74,-45,62,83,116,65,-16,-119,-28,-115,42,27,-22,9,-81,-115,107,-123,35,8,-30,1,-90,-77,-34,-5,-62,123,28,105,-40,-9,-112,-54,-108,52,63,49,86,-96,-50,-21,-46,107,12,99,-56,-25,-128,-48,-124,37,18,33,70,77,-2,-102,-37,91,122,31,114,23,-79,-72,-76,-43,61,81,118,81,-18,-117,-28,-117,45,46,40,65,-76,5,-92,-59,4,65,102,115,30,-69,-126,-69,-36,41,-104,55,80,-125,-44,-12,-13,113,22,125,14,-86,-85,107,-118,47,7,39,64,-69,-60,-27,-50,97,7,56,-1}, 146),
                com.pp.gossiphub.Guard.d(new byte[]{-126,-100,118,92,113,63,-63,-126,-19,-95,98,68,32,5,-18,-36,-96,-60,96,77,44,16,19,-5,-55,-71,-105,99,25,48,30,-14,-48,-89,-45,102,89,53,79,-20,-40,-82,-119,102,76,104,14,-27,-54,-86,-61,-32,-95,-44,127,15,-24,-43,-72,-111,117,65,119,2,-12,-60,-13,-122,121,81,59,78,-2,-36,-92,-98,41,28,106,83,-91,-48,-86,-113,100,83,31,42,18,-68,-55,-65,-106,104,82,56,85,-32,-37,-73,-47,96,78,32,8,-32,-118}, 213)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-114,-48,-24,-17,109,10,121,10,-81,-112,103,-122,35,55,-29,2,-89,-104,-33,-8,-61,124,29,112,25,-65,-68,-74,-45,36,83,117,124,-16,-119,-47}, 211), com.pp.gossiphub.Guard.d(new byte[]{123,1,34,-64,-8,-22,-49,40,116,19,53,-44,-20,-112,-75}, 47)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-31,99,5,76,0,89,-79,-35,-6,-59,122,31,121,23,-80,-101,-76,-43,45,81,118,71,46,-51,-22,-2,106,15,96,7,-95,-88,-92,-59,29,65,102,97,30,-69,-87,-69,-35,20,88,113,105,53,28,7,23,-3,-43,-88,-100,108,65,98}, 38), com.pp.gossiphub.Guard.d(new byte[]{8,5,-25,-36,-90,-123,113,4,2,6,-20,-55,-47,-2,-43,72,94,54,28,-1,-59,-73,-104,61}, 75))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-69,-56,-31,-40,101,2,68,2,-89,-104,-33,-7,-6,124,29,114,25,-65,-70,-74,-45,44,-109,50,87,-125,15,-82,-53,27,75,109,110,-24,-127,-24,69,100,5,110,1,-90,-96,-34,-5,-60,123,29,84,24,-79,-110,-75,-46,45,82,119,64,-17,-120,-14,-116,45,14,-23,8,-95,-128,-91,-61,4,66,103,118,31,-71,-68,-68,-35,50}, 203), com.pp.gossiphub.Guard.d(new byte[]{57,-27,-47,-67,-46,93,89,44,11,-29,-33,-82,-54,77,77,51,7,-20,-56,-80,-62,39,0,120,63,16,-7,-56}, 118))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,57,59,92,-79,-40,-15,-60,117,18,109,18,-73,-73,-81,-56,37,-116,43,76,-100,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-30,124,29,100,25,-66,-123,-74,-45,3,-109,50,87,-125,15,-82,-53,10,75,108,67,-24,-127,-25,-123,35,36,34,71,-97,63,-34,-5,-60,123,28,102,24,-79,-81,-75,-45,30,82,119,101}, 126), com.pp.gossiphub.Guard.d(new byte[]{105,32,22,-12,-106,-102,-102,127,91,63,21,-81,-19,-84,-104,106,70,38,15,-89,-128,-27,-79,115,70,32,20,26,-19}, 58))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,117,29,-69,-74,-70,-33,42,87,113,126,-12,-107,-51,-111,54,16,46,75,-114,11,-86,-49,34,71,97,104,-28,-123,-19,-127,38,33,94,123,84,-5,-99,-34,-104,49,4,-11,20,-75,-98,-79,-42,39,78,106,97,-21,-116,-18,72,103,0,80,4,-91,-110,-95,-57,-2,126,27,116}, 160), com.pp.gossiphub.Guard.d(new byte[]{4,10,-22,-41,-90,-62,64,67,75,55,11,-7,-101,-100,-107,119,86,34,28,-6,-44,-14,-95,113,65,43,1}, 71))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-64,106,14,69,7,-96,-105,-92,-60,9,65,102,64,30,-69,-125,-69,-36,27,-104,55,80,-65,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,33,72,96,97,-27,-126,-15,66,97,6,19,62,91,-76,-37,-3,-12,120,17,113,-43,-12,-107,-21,-111,55,48,46,74,-117,-53,-20,-14,104,0,65}, 45), com.pp.gossiphub.Guard.d(new byte[]{-114,-117,105,68,48,10,-20,-58,-32,-81,-97,115,89,55,90,-6,-44,-72,-123,112,80}, 200)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,111,22,-78,-77,-77,-44,14,80,105,104,-19,-118,-31,74,105,14,80,6,-93,-102,-93,-60,6,64,25,127,-35,-4,-99,-55,89,120,17,67,21,-78,-99,-78,-41,47,79,104,100,-20,-115,-30,-119,46,24,38,67,-101,-61,-28,-34}, 153), com.pp.gossiphub.Guard.d(new byte[]{-24,-97,-83,77,103,118,50,-63,-6,-106,-76,67,15,104,77,-49,-28,-121,-92,93,105,15,49,-35}, 187)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{1,38,-3,-37,-67,-105,86,81,40,15,-83,76,109,82,-23,-113,-64,-122,35,59,35,68,-121,-64,-103,-12,93,124,29,77,25,-66,-119,-74,-45,19,83,116,80}, 87), com.pp.gossiphub.Guard.d(new byte[]{6,63,-26,-62,-94,-114,77,72,47,6,-90,-10,-95,-105,119,81,96,24,11,-12,-40,-66}, 80))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-67,-128,103,66,34,74,-96,-127,-71,-62,102,79,102,24,-9,-46,-80,-122,102,77,39,3,80,-81,-116}, 213)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-86,-58,-29,-38,99,4,113,0,88,-109,-35,-6,-31,122,30,89,23,-79,-86,-76,-43,44,81,118,93,46,-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,123,82,-49,-24,-65,-103,123,81,20,19,-10,-47,-26}, 201), com.pp.gossiphub.Guard.d(new byte[]{41,-9,-49,-88,-114,123,85,120,51,-13,-61,-67,-112,119,17,120,57,-34,-59,-93,-123,111,110,41,0,-25,-116}, 127))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{65,60,19,-10,-42,-2,-52,45,85,110,50,27,-78,-33,-12,-50,45,15,110,67,-90,-122,-32,-61,40,31,125,90}, 41)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-128,-60,-27,-55,97,6,0,62,91,-92,-37,-4,-58,120,16,73,21,-78,-115,-78,-41,34,-113,46,75,-103,-53,-20,-57,104,1,121,5,-94,-86,-94,-57,40,127,24,98,28,-67,-91,-71,-34,40,-106,-3,-96,118,94,52,23,-3,-49,-96,-59}, 199), com.pp.gossiphub.Guard.d(new byte[]{-15,-75,-112,118,23,21,26,-7,-34,-89,-97,121,91,55,77,-92,-1,-81,-123,109,64,52,4,-23,-118}, 187))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{64,51,18,-11,-41,-7,-51,46,84,17,51,24,-77,-36,-75,-106,127,91,51,5,-8,-46,-85,-127,127,70,32,25,-28,-54,-87,-126}, 40)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,109,-25,-128,-18,-124,37,29,33,70,71,-2,-101,-29,-101,61,38,56,81,-88,-43,-14,-63,-78,81,118,122,-18,-117,-30,-117,44,22,40,65,-113,-59,-30,-53,98,7,127,63,88,-126,-36,-3,-59,-71,88,113,97,-11,-109,-34,-110,55,0,47,73,-116,-52,-19,-64}, 170), com.pp.gossiphub.Guard.d(new byte[]{19,23,-2,-40,-11,-69,117,84,56,19,-26,-49,-95,-52,72,69,36,5,-14,-56,-84,-112,122}, 89))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{19,21,-3,-58,-96,-51,65,68,46,12,-78,-121,-109,-117,104,74,47,8,-12,-6,-38,-3,-67,120,89,60,11,-28,-106,-3,-75,127,94,113,55,-18,-61,-88,-97,43,127,39,4,-24,-59,-82,-127,103,2,-93,-32,-35,-66,-13,-77,-37,86,86,63,30,-8,-100,-34,-78,98,65,106,79,-34,-3,-20,-89,66,121,104,38,-30,-56,-83,-115,34,87}, 82) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-68,-101,56,121,-70,23,118,55,-31,-38,-66,-107,48}, 156) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{114,-45,-45,-93,-99,112,87,113,57,-53,-108,-19}, 120) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,63,57,95,-102,-42,-13,-37,115,20,111,16,-87,-69,-83,-54,53,74,111,97,-25,-128,-19,-124,36,47,33,70,96,36,29}, 124), com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-68,-111,104,82,47,64,-71}, 161)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-61,97,6,0,62,91,-79,-37,-4,-57,120,17,81,21,-78,-117,114,-111,54,29,46,75,-103,17,106,-119,46,31,38,67,-111,-61,-27,-20,96,57,14,61,90,-92,-38,-2,-25,-73,-98,53,83,-76,18,-79,-42,46,78,107,83,-21,-116,-28,-120,33,24,37,66,-124,-62,-25,-40,86,-108}, 36), com.pp.gossiphub.Guard.d(new byte[]{-40,-34,-84,-112,123,82,118,57,-5,-48,-71,-53,48,110,45,25,-27,-35,-81,-55,32,22,102,33,-31,-43,-85,-126,101,63,113,51,16,-30,-109,-45}, 156)) +
                com.pp.gossiphub.Guard.d(new byte[]{127,45,12,-95,-102,-119,-88,55,122,29,36,-77,-60}, 62) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-23,-56,-27,-90,-25,68,-93,-32,-76,-119,-109,122,29}, 201) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{101,-54,-56,-70,-126,105,76,104,46,-62,-97,-28}, 111) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,64,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-84,-72,-47,40,85,114,122,-14,-105,-8,-113,41,32,44,77,-107,9,-88,-63,52,69,98,116,-30,-121,-58,-65,-40,20,92,125,101,57,-40,-15,-29,117,18,99,18,-74,-79,-81,-56,37}, 135), com.pp.gossiphub.Guard.d(new byte[]{-128,-124,109,70,61,19,-90,-28,-89,-128,109,84,46,43}, 204))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,41,90,127,111,-9,-112,-45,-108,53,59,49,86,-112,14,-83,-54,51,74,111,70,-25,-127,-56,-124,37,8,33,70,87,-2,-102,-47,-101,60,17,-8,23,-80,-116,-76,-44,13,81,119,104,-18,-117,-41,-117,45,46}, 93), com.pp.gossiphub.Guard.d(new byte[]{96,59,22,-2,-54,-86,-51,99,94,62,73,-21,-53,-93,-124,106,79,59,79}, 51))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-63,-30,-104}, 111));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{80,116,25,50,-35,-13}, 28));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,35,71,96,90,-28,-123,-40,-127,38,33,94,123,76,-5,-100,-31,-104,49,24,53,83,-111,-46,-9,-55}, 74), com.pp.gossiphub.Guard.d(new byte[]{-117,-113,99,115,75,57,25,-1,-102,-97,-99,118,66,32,6,-10,-63}, 194))));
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
                com.pp.gossiphub.Guard.d(new byte[]{114,52,62,12,-23,-100,-106,-97,119,77}, 33), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,71,-21,-115,-60,-120,33,20,37,67,-120,-62,-25,-1,-97,56,2,60,93,-104,25,-72,-47,56,85,115,116,-14,-105,-8,-113,41,44}, 174), com.pp.gossiphub.Guard.d(new byte[]{-117,-128,100,75,61,72,-54,-61,-85,-111}, 205)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,40,66,102,109,31,-72,-113,-68,-36,17,89,126,104,-10,-109,-21,-109,52,51,-16,15,-88,-125,-84,-52,13,73,110,79,-26,-126,-59,67,98,7,108,63,88,-75,-36,-4,-9,121,30,112,-42,-11,-110,-22,-110,54,47,47,73,-118,-52,-19,-15,105,15,64}, 69), com.pp.gossiphub.Guard.d(new byte[]{-40,-47,-77,-102,110,80,54,16,-74,-8,-79,-99,103,17,31,41,-56}, 158))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{3,20,-12,-16,-98,-110,-78}, 66), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-25,-34,-77,-104,60,16,122,52,-3,-39,-93}, 160), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,18,55,81,-104,-44,-11,-62,113,22,112,14,-85,-127,-85,-52,54,72,97,111,37,-60,-27,-52,97,7,52,62,91,-67,27,-72,-7,12,-105,54,83,-101,-45,-12,-10,-80,79,104,122,-20,-116,-51,-119,46,9,38,67,-101,-61,-28,-34,-96,127,24,72,28,-68,-67,-71,-34,63,86,115,74,60,-46,-9,-10,111,8,101,12,-83,-104,-87,-50,18,-122,37,66,-106,-62,-25,-48,-97,56,3,-4,27,-68,-111,-72,-48,17,85,114,116}, 122), com.pp.gossiphub.Guard.d(new byte[]{39,-28,-48,-94,-102,119,70,112,34,-31,-55,-87,-53,-24,-87,-36,71,-63,-60,-87,-122,34,111,47,43,94,-51,-55,-87,-103,113,89,36,19,-15}, 119))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-101,60,63,56,81,-68,-43,-14,-37,114,23,111,-49,-18,-117,-28,-117,44,22,40,65,-100,-59,-29,-28,-94,65,102,103,30,-69,-112,123,-102,63,19,55,80,-86,-44,-11,-24,113,22,113,14,-85,-100,107,-118,47,59,-25,6,-93,-77,-93,-60,63,64,25,89,29,-70,-102,122,-103,62,17,54,82,-109,-45,-12,-25,112,9,106,13,-85,-84,106,-119,46,13,38,67,-70,-61,-28,-47,96,57,18,61,91,-100,-38,-1,-48,119,19,113,-44,-13,-108,-58,-112,40,41,45,74,-91,-54,-17,-9,103,0,122,-60,-29,-124,-15,-128,-39,32,93,122,83,58,-39,-2,-30,118,19,100,19,-76,-107,-80,-56,9,-115,44,77,-77,-55,-18,-43,102,2,67,-61,-30,-121,-14,-65,-40,35,92,125,125,-7,-98,-17,-106,50,51,51,84,-71,-48,-24,-29,109,10,115,-54,-23,-114,-46,-122,35,27,35,68,-87,-64,-104,-39,93,124,29,79,25,-65,-73,118,-107,50,54,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-62,9,67,100,126,-32,-71,-127,-67,-38,54,90,126,127,-9,-112,-54,84,115,20,68,16,-87,-98,-83,-53,10,74,111,64,61}, 123),
                com.pp.gossiphub.Guard.d(new byte[]{92,90,32,2,-12,-45,-69,-50,108,64,39,74,-17,-51,-90,-110,112,86,38,17,-95,-122,-97,-71,-120,117,95,63,89,-6,-46,-70,-102,99,29,114,51,-27,-42,-18,-116,44,91,38,8,-26,-121,-87,-105,36,66,33,21,-23,-23,-33,-87,-103,59,67,54,13,-27,-106,-71,-99,112,87,63,3,-22,-114,-90,-119,114,10,61,7,-89,-45,-85,-120,108,65,42,64,51,-1,-56,-78,-104,114,25,126,87,-60,-64,-70,-45,112,68,36,27,-31,-61,-65,-47}, 21)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-117,-61,-28,-9,96,57,22,61,90,-92,26,-71,-34,2,86,115,75,-13,-108,-7,-112,40,47,45,74,-93,10,97,10,-52,-57,-74,-116,35,13,97,46,30,-7,-36,-72,-37,53,25,10,24,-11,-34,-79,-121,59}, 198), com.pp.gossiphub.Guard.d(new byte[]{3,21,6,-66,-13,-77,-116,58,-37,-40,-43,-74,-4,-70,-128,102,80,62,27,-82,-20,-71,-97,101,9,3,2,-1}, 65))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,28,88,112,123,-11,-110,-4,-110,55,14,47,72,-84,-52,-19,-60,105,14,120,6,-93,-116,99,-126,39,53,95,120,85,-4,-100,-41,-103,62,40,54,83,-86,-45,-12,-28,112,8,67,13,-86,-76,106,65,-56,-27,-86,-124,103,72,47,14,-18,-6,-57,-24,-56,50}, 91), com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-93,-104,106,73,61,72,-58,-62,-88,-115,109,2,105,32,61,-14,-36,-65,-112,119,86,54,18,-17,-128,-32,-38}, 143))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,28,43,76,-74,-56,-31,-57,101,2,124,2,-89,-114,31,-66,-37,9,91,125,114,-8,-111,-9,85,-69,-109,50,87,-94,-49,-24,-45,108,13,77,9,-82,-97,-90,-62,3,67,100,73,-32,-72,-77,-67,-38,35,-102,57,94,-79,-42,-13,-53,115,20,121}, 110), com.pp.gossiphub.Guard.d(new byte[]{47,-7,-33,-65,-100,117,23,26,28,-9,-42,-68,-126,117,15,5,8,-11}, 125))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{103,28,22,-8,-35,-81,-109,119,95,119,33,-12,-58,-67,-101,127,87,104,78,-94,-116,43,76,-91,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-43,-68,91,124,82,-8,-111,-23,-107,50,38,50,86,-99,-49,-24,-43,-84,75,108,118,-24,-128,-57,-123,34,17,-30,-55,82,112,81,41,85}, 64), com.pp.gossiphub.Guard.d(new byte[]{17,31,-19,-108,-12,-79,121,85,46,26,-28,-62,-84,-54,94,73,53,8,-20,-54,-92,-59,33,15,31,31,30,-1,-44,-81,-105,108,23,20,20,-6,-109,-6,-93,127,64,58,68}, 87))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-67,-38,58,90,126,127,-9,-112,-54,-108,53,12,-15,16,-87,-69,-83,-53,6,74,111,90,-25,-128,-6,-124,36,61,33,70,65,-2,-101,-20,84,122,31,94,23,-80,-99,-76,-43,21,81,118,71,-18,-117,-12,-117,45,36,40,65,-103,-59,-30,-47,-94,65,102,74,30,-69,-116,-69,-35,30,88,113,101,53,-44,-11,-34,113,23,66,14,-85,-125,-85,-52,55,72,97,78,37,-60,-27,-60,97,7,56,62,91,-118,-37,-4,-57,120,17,100,21,-77,-76,114,33,-4,-50,-73,-51,75,74,39,12,-5,-121,38,67,-68,-61,-28,-33,96,57,57,61,90,-77,23,-71,-34,17,86,115,125,-13,-108,-50,80,111,8,94,-52,-21,-116,-24,-120,33,25,37,66,-82,-62,-25,-34,-97,56,58,60,93,-94,22,-72,-47,19,85,115,126,-14,-105,-1,-113,40,19,44,77,-85,9,-88,-63,0,69,98,100,-30,-121,-31,-65,-40,34,-100,59,92,-87,-40,-15,-55,117,18,107,18,-74,-73,-81,-56,18,-116,43,76,-100,-56,-31,-42,101,3,66,2,-89,-120,5}, 93),
                com.pp.gossiphub.Guard.d(new byte[]{2,12,-87,-54,-90,-120,37,84,38,16,-14,-55,-52,-86,-114,60,90,60,13,-3,-59,-10,-74,120,86,51,3,-80,-21,-81,-103,109,4,24,12,-31,-55,-75,-111,101,79,46,77,-96,-19,-37,-82,-103,111,26,9,20,-10,-49,-11,-77,114,95,52,3,-81,-49,-72,-104,100,7,37,7,-32,-49,-85,-60,40,2,0,4,95,-41,-7,-4,-48,58,125,61,1,-1,-42,-79,-45,91,117,112,7,-21,-33,-87,-47}, 75)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,6,44,77,-75,-55,-18,-14,102,2,73,3,-92,-103,96,-65,-40,49,92,124,119,-7,-98,-8,-106,51,10,51,84,-71,16,96,78,109,10,99,10,-81,-116,-89,-63,4,68,101,74,33,-64,-103,-1,-99,58,4,58,95,-75,-41,-16,-53,116,21,85,17,-74,-105,110,-115,42,45,42,79,-113,-57,-32,-60,100,5,125}, 111), com.pp.gossiphub.Guard.d(new byte[]{97,47,29,-92,-31,-93,-113,32,48,30,27,14,-2,-55,-79,-40,83,83,35,29,-16,-41,-15,-71,75}, 39))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,49,72,96,107,-27,-126,-19,-126,39,30,95,120,77,-4,-100,-41,-103,62,40,-10,21,-78,-117,-78,-42,23,79,104,64,44,-53,-20,-59,104,0,75,5,-94,-116,-94,-57,62,127,24,72,28,-67,-68,-71,-34,61,-106,53,82,-128,18,-79,-42,63,78,107,83,-21,-116,-15,-120,32,43,37,66,-100,-62,-26,-21,-97,56,13,-4,-45,72,86,55,3,-65}, 75), com.pp.gossiphub.Guard.d(new byte[]{18,13,30,-20,-55,-4,-88,123,79,61,87,-44,-44,-73,-104,103,65,112,73,-82,-1,-87,-104,126,70,58,2,-90,-115,-106,-116,109,85,105}, 65))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{76,109,127,-23,-113,-40,-122,34,35,35,68,-87,15,-33,-8,-49,124,28,93,25,-66,-102,-74,-46,19,83,116,67,48,-49,-24,-63,108,13,116,9,-82,-96,-90,-61,46,67,100,95,-32,-71,-122,125,-100,61,47,57,94,-89,-42,-13,-54,115,20,97,-48,-17,-120,-53,-116,45,61,41,79,-128,6,-91,-62,59,66,102,103,31,-72,-112,124,-101,60,24,56,80,-111,-43,-14,-20,114,23,110,-49,-18,-117,-32,-117,45,36,40,65,-87,-59,-30,-35,98,7,85,63,88,-101,-36,-3,-48,-71,88,113,70,-11,-110,-19,-110,55,38,47,73,-116,-52,-19,-62,-87,74,71,114,37,-60,-27,-8,97,6,1,62,91,-101,-37,-4,-53,120,16,81,-43,-12,-108,-11,81,112,9,81,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-24,-127,39,24,-98,61,90,-99,-38,-1,-17,119,17,82,20,-75,-126,113,-112,41,43,45,74,-89,-54,-17,-48,103,1,72,4,-91,-121,-95,-58,-63,126,26,67,-37,-6,-97,-13,-105,48,10,52,85,-94,-47,-9,-24,-82,77,106,68,-22,-114,-49,-121,32,1,36,68,-123,1,-96,-7,-44,125,26,101,26,-65,-120,-73,-48,57,84,116,117,-15,-106,-25,84}, 172),
                com.pp.gossiphub.Guard.d(new byte[]{11,25,-9,-59,-89,-101,125,69,112,8,-17,-64,-87,-53,121,72,62,2,-90,-61,-83,-113,103,82,96,61,27,-5,-45,-87,-97,57,116,50,0,-16,-40,-13,-80,104,64,46,29,-2,-116,-28,-54,75,71,40,21,-15,-124,33,98,-107,0,77,59,14,-24,-44,-88,-100,56,94,56,85,-91,-109,-90,-112,96,15,47,3,-11,-33,-93,-124,109,29}, 88)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,122,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-33,-119,46,33,38,67,-82,3,-94,-57,40,127,24,98,28,-67,-110}, 152), com.pp.gossiphub.Guard.d(new byte[]{-33,-35,-72,-111,108,72,119,37,-12,-62,-74}, 157))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,51,66,103,95,31,-72,-123,-68,-36,23,89,126,104,-10,-110,-33,-109,52,1,-16,15,-88,-72,-84,-51,58,73,111,102,-26,-125,-20}, 69), com.pp.gossiphub.Guard.d(new byte[]{25,15,-6,-36,-88,-108,96,4,16,3,-9,-59}, 75))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-33,114,22,93,15,-88,-126,-84,-51,38,73,110,94,-26,-125,-6,-125,36,17,32,120,121,-3,-102,-21,90,121,30,127,22,-77,-117,-77,-43,14,80,105,64}, 53), com.pp.gossiphub.Guard.d(new byte[]{-126,-122,127,7,50,10,-92,-10,-79,-124}, 202))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-110,54,23,-31,-50,42,96,42,31,-25,-53,-81,-58,66,75,48,17,-24,-48,-97,-106,-100,110,89,53,11,-72,-100,-10,-70,100,86,60,81,-64,-50,-96,-120,96,12,106,-119,46,61,38,67,-70,-61,-28,-53,96,57,12,61,91,-100,26,-71,-34,0,86,114,115,-13,-108,-1,-112,40,41,45,74,-69,10,-87,-50,20,70,99,78,-29,-124,-15,64,47,-50,-99,60,93,-88,-39,-1,-4,118,19,67,19,-75,-70,112,-113,40,55,44,77,-72,-55,-17,-32,-90,69,98,101,-30,-121,-8,-65,-40,49,92,124,125,-7,-99,-13,124}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{-66,-38,52,-107,-6,25,-66,-101,-74,-45,42,83,116,93,-16,-119,-4,77,108,13,92,9,-81,-90,-90,-61,54,67,101,102,32,56,109,36,18,-8,-102,-104,-108,123,17,117,-108,53,40,49,86,-79,-50,-21,-58,107,13,72,8,-95,-114,101,73,-67,-126,33,70,94,-2,-102,-47,-101,60,9,56,81,-68,-43,-14,-46,114,23,110,15,-88,-92,-84,-51,34,-119,40,65,-93,-59,-29,-28,98,7,85,63,89,-102,28,30,20,-4,-54,-80,-113,53,27,115,49,-2,-39,-95,-99,45,3,107,57,-20,-38,-79,-125,37,103,44,11,-17,-128,-112,-2,-70,121,86,41,89,120,17,122,21,-77,-76,-78,-41,11,79,105,106,44,-53,-20,-63,104,1,121,5,-93,-68,-94,-58,7,-65,-1,-83,-116,119,67,121,-104,49,26,53,82,-83,18,29,31,-20,-59,-19,-70,106,70,60,13,-89,70,99,66,-29,-124,-2,-128,-39,54,93,121,95,16}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{43,77,-96,6,103,65,-42,-63,-79,-108,100,0,124,49,20,-14,-100,-6,25,-66,-111,-74,-45,43,83,117,110,-16,-120,-55,77,108,13,101,9,-81,-96,-90,-61,17,67,101,106,-32,-71,-106,-67,-37,16,-102,57,94,-104,-42,-13,-38,115,20,111,16,-87,-89,-83,-54,35,74,110,101,-25,-128,-38,68,-85,66,103,79,31,-71,-70,-68,-35,52,89,126,95,54,4,100,67,-94,-127,-7,-49,-18,-117,-22,-117,44,22,40,65,-76,-59,-29,-28,-94,65,102,74,30,-69,-126,-69,-36,33,88,112,123,-11,-110,-52,-110,55,30,47,72,-77,-52,-19,-38,-87,72,97,99,-27,-126,-13,-126,38,45,95,120,92,-4,-99,-28,-103,62,7,-10,21,-78,-117,-78,-41,46,79,104,93,-20,-116,-57,-119,46,10,-26,5,-94,-74,-94,-57,48,127,24,111,28,-68,-67,-71,-34,16,-106,-2,-59,35,2,97,64,-81,78,107,121,-21,-115,-42,-120,32,33,37,66,-85,2,-95,-58,-20,-66,93,122,87,-6,-98,-45,-105,48,5,52,84,-97,-47,-10,-50,110,10,75,11,-84,-103,104,-121,32,48,36,68,-99,-63,-25,-40,-98,59,20,-5,-47,44,8,103,86,117,18,121,18,-73,-114,-81,-56,33,76,108,109,-23,-114,-17,71,-113}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-4,91,-76,-108,-109,-72,48,110,59,25,-29,-117,-102,-123,105,94,97,69,100,5,88,1,-90,-95,-34,-5,-42,123,28,107,24,-80,-79,117,92,115,20,105,16,-87,-126,-83,-53,10,74,111,116,39,103,12,68,-52,-20,-31,0,89,-89,-35,-6,-55,122,30,95,-34,54,-43,-14,-26,114,23,110,15,-88,-107,-84,-52,7,73,110,120,-26,-125,-22,-125,36,31,32,121,78,-3,-101,-36,-102,63,8,-9,22,-77,-79,-77,-44,33,80,104,99,-19,-118,-22,-118,47,22,39,64,-75,4,-93,-60,39,64,24,89,29,-70,-83,-70,-34,31,-105,54,83,-111,-45,-12,-18,112,8,69,-51,-20,-115,-52,-119,46,32,38,67,-101,-61,-27,-26,96,57,16,-3,28,-67,-106,-71,-34,41,86,115,92,-13,-108,-17,-112,41,2,45,75,-116,10,-87,-50,20,-122,37,66,-69,-62,-25,-34,-97,56,13,60,92,-105,-39,-2,-38,-74,85,114,102,-14,-105,-32,-113,40,1,44,76,-115,8}, 24),
                com.pp.gossiphub.Guard.d(new byte[]{-2,-64,45,120,42,26,-87,-113,-117,-121,112,74,32,10,-95,-25,-48,-83,-114,117,75,122,49,-7,-59,-76,-102,102,19,121,81,-33,-33,-85,-125,44,123,43,7,-19,-53,-31,-59,112,76,98,18,-24,-16,-55,-3,-120,115,95,121,23,-31,-45,-89,-104,114,75,127,122}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{127,66,-85,-27,-71,-115,105,6,39,17,-31,-64,-83,-123,-33,51,3,124,92,-55,-64,-74,-108,54,116,56,31,-75,-111,-3,-47,46,93,37,8,-31,-119,-115,-119,99,87,35,26,-94,-114,-32,-100,-111,116,82,40,90,-74,-104,-124,-109,103,66,54,82,-46,-33,-90,-128,45,3,107,45,-20,-59,-76,-58,40,26,99,35,-15,-48,-45,-89,-35,115,73,122,53,-9,-44,-67,-43,66,82,62,4,-11,-127,-60}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{-92,-104,-11,-45,64,87,35,6,-22,-114,-114,-125,98,68,110,72,-27,-55,-86,-105,119,81,97,5,9,-5,-49,-91,-37,121,76,43,3,-7,-40,-79,-127,50,94,34,11,-21,-33,-20,-101,107,80,39,18,-14,-123,-20,-122,44,70,110,127,85,-84,-116,-21,-54,41,23,4,19,-25,-62,-74,-37,49,22,111,12,-30,-61,-72,-98,122,8,37,9,-28,-42,-89,-62,98,79,86,48,93,-8,-55,-75,-119,107,23,34,26,-76,-104,-25,-63,32,14,68}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-102,-13,-90,112,64,111,73,-52,-27,-21,-85,124,92,40,70,-43,-56,-94,-101,38,0,23,42,8,-18,-43,-87,-39,127,69,51,16,-6,-109,-109,-72,48,96,0,68,-84,-33,-91,-55,107,85,39,3,-16,-125,-28,-63,115,122,76,43,25,-69,-39,-84,-117,99,89,56,17,-31,-110,-66,-126,107,75,63,31,-85,-53,-68,-100,104,75,36,16,-22,-63,-96,-116,-109,103,28}, 149)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{80,87,96,47,108,44,15,-32}, 178));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,93,-29,-123,-54,-128,-39,48}, 166), com.pp.gossiphub.Guard.d(new byte[]{-24,-48,-77,-104}, 160)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,62,40,64,-127,-59,-30,-51,98,7,120}, 107), com.pp.gossiphub.Guard.d(new byte[]{88,95,48,25,-24}, 31)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,118,13,-85,-84,-86,-49,23,71,96,90,-28,-123,-64,-127,38,39}, 144), com.pp.gossiphub.Guard.d(new byte[]{-61,-54,-70,-103,101,69,45,26}, 144)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-47,-68}, 179).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{60,12,-21,-27,-75,-103,121,81}, 93), com.pp.gossiphub.Guard.d(new byte[]{86,60}, 51)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{71,58,25,-4,-40,-16,-58,39,83,104,8,-31,-116}, 47) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-43,-47,-71,-99}, 153), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-42,-78,-104,125,93,13,5,-11,-61,-85,-118,126,74,39}, 183), com.pp.gossiphub.Guard.d(new byte[]{43,22,-11,-48,-52,-28,-46,51,79,116,20,-3,-104,-108,-103,117,80,57,28,-1,-63,-85,-108,57,31}, 67));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,112,85,90,45,9,-61,-39,-75,-115}, 195))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{87,42,9,-20,-56,-32,-42,55,67,120,24,-15,-100,-112,-99,113,76,37,0,-29,-59,-81,-112,61,19}, 63);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-30,-35,-68,-105,117,31,107,76,-10,-113,-83,-70,-47}, 138) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{50,-32,-56,-90,-123,115,65,82,126,60,-8,-42,-77,-105}, 102), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{39,2,-31,-55,-91,-69,-95,122,93,54,31,-22}, 68), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-102,123,78,54,13,-27,-47,-96,-114,114}, 171), com.pp.gossiphub.Guard.d(new byte[]{84,93,34,3,-26,-34,-19,-92,106,88,43,7,-11}, 19), com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,98,75,63,11,-18,-51,-88,-123,98,85,107,3,-20,-47,-78,-119,-113,118,92,46,25,-11,-53}, 147),
                    com.pp.gossiphub.Guard.d(new byte[]{22,1,-15,-44,-92,-64,-68,113,84,50,91,-40,-42,-73,-124,98,21,-74,-13,48,-111,-107,-127,107,95,43,18,-86,75,72,69,38,102,43,10,-20,-46,-32,61,126,-65,28,28,31,-12,-53,-9,20,-107,-106,115,62,-12,-58,-86,-126,45,-50,-53,-56,-87,-23,-114,-58,68,81,55,13,-95,-16,-45,-65,-124}, 69), com.pp.gossiphub.Guard.d(new byte[]{-1,-125,-92,94}, 173), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-29,-54,49,116,42,13,-83,-98,-5,-40,63}, 211)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-90,-100,113,90,53,27,-26,-60,-72}, 212), com.pp.gossiphub.Guard.d(new byte[]{-118,-104,117,94,49,7,-78,-7,-71,-101}, 216), com.pp.gossiphub.Guard.d(new byte[]{-18,-61,-90,-60,123,71,36,13,-32,-48,-19,-118,104,84}, 141),
                    com.pp.gossiphub.Guard.d(new byte[]{50,-1,-58,-96,-98,44,-55,-54,-53,-88,-11,-87,-122,111,70,54,18,-96,125,62,127,-36,72,78,56,31,-14,-106,-105,-115,99,83,34,3,-81,76,77,78,43,107,60,28,-24,-117,-125,-115,113,71}, 113), com.pp.gossiphub.Guard.d(new byte[]{-26,-100,-67,69}, 180), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{-14,-42,32,91,91,62,92,-87,-118,-21,-50}, 194)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-52,-90,-116,99,88,41,27,-3,-50,-75,-128,118}, 175), com.pp.gossiphub.Guard.d(new byte[]{107,47,7,-22,-41,-29,-95,115,85,86,45,24,-18}, 40), com.pp.gossiphub.Guard.d(new byte[]{-59,-86,-119,45,112,32,25,56,-1,-48,-75,-107,125,23,27,31,-9,-38,-89,-80,96,68,57,28,-21,-33}, 166),
                    com.pp.gossiphub.Guard.d(new byte[]{61,-18,-50,-74,-40,84,89,60,26,-32,-110,51,112,-83,14,11,25,-18,-58,-23,-92,104,69,46,68,97,34,99,-64,-67,113,82,47,15,-70,91,88,85,54,121,49,5,-9,-35,-16,-83,119,93,45,24,-7}, 124), com.pp.gossiphub.Guard.d(new byte[]{-3,-127,-94,88}, 175), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{110,74,-68,-1,-65,-102,56,5,102,71,-94}, 94)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-90,-106,122,82,53,15,18,-9,-45,-71,-119}, 197), com.pp.gossiphub.Guard.d(new byte[]{-23,-69,-111,119,82,42,68,-50,-53,-81,-123,-115,62,105,37,24,-11,-42,-74}, 170), com.pp.gossiphub.Guard.d(new byte[]{-39,-74,-107,57,91,44,7,-25,-41,-93,-119,123,79,42,66,-24,-40,-80,-104,115,73,40,13,-19,-57,-77}, 186),
                    com.pp.gossiphub.Guard.d(new byte[]{37,-10,-42,-82,-64,-68,113,84,50,8,-70,91,88,85,54,114,49,30,-31,-111,50,111,-84,13,31,30,-8,-50,-83,-57,-28,-91,-26,67,-50,-60,-74,-70,-110,61,126,34,10,-8,-53,-92}, 100), com.pp.gossiphub.Guard.d(new byte[]{122,8,41,-47}, 40), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{83,-75,-127,-124,-70,-99,61,14,107,72,-81}, 99)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{43,19,-9,-46,-74,-101}, 91), com.pp.gossiphub.Guard.d(new byte[]{-31,-71,-127,46,103,45,6}, 177), com.pp.gossiphub.Guard.d(new byte[]{-96,-115,108,14,79,55,19,-78,-47,-69,-108}, 195),
                    com.pp.gossiphub.Guard.d(new byte[]{-115,-98,126,70,104,36,-23,-52,-86,-112,34,-61,-64,-3,94,-33,-45,-76,-119,109,93,37,5,-75,86,83,80,49,99,59,15,-22,-55,-21,-88,112,88,38,21,-10,-124,33,98,-93,0,126,43,9,-13,-106,-114,-104,104}, 204), com.pp.gossiphub.Guard.d(new byte[]{8,54,-41,-29}, 90), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{113,89,95,-38,-40,-65,-37,40,9,106,65}, 65)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{48,1,-13,-42,-65,-127,106,66,59,5}, 84), com.pp.gossiphub.Guard.d(new byte[]{48,-31,-45,-74,-97,97,14,9,3,-4,-60}, 116), com.pp.gossiphub.Guard.d(new byte[]{119,92,63,95,-9,-50,-93,-120,34,79,56,8,-17,-56,-88,-127,107,84,44}, 20),
                    com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-127,105,85,101,-122,3,0,-31,-89,-102,115,78,124,-103,26,27,-8,-92,98,84,57,26,-4,-48,-16,13,-114,-113,108,56,-2,-56,-81,-126,38,103,61,19,-29,-46,-77,-1,28,-99,-98,123,59,-20,-52,-72,-37,65,85,35}, 170), com.pp.gossiphub.Guard.d(new byte[]{71,123,28,38}, 21), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{110,68,-68,-1,-65,-102,56,5,102,71,-94}, 94)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-34,-87,-111,99,77,43,15,-26}, 169), com.pp.gossiphub.Guard.d(new byte[]{26,13,-3,-49,-95,-121,107,66,127,40,-30,-47,-75,-64,-84,106,92,50,31}, 77), com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-116,46,126,80,57,82,-6,-61,-76,-42,96,90,38}, 163),
                    com.pp.gossiphub.Guard.d(new byte[]{8,5,-32,-58,-76,-58,-25,-92,-31,66,-58,-59,-46,-83,-35,-2,-69,-8,89,-35,-39,-77,-121,115,74,114,-109,16,13,-18,-70,109,93,47,73,-54,-34,-74,-124,119,80,98,-125,0,61,-98,-100,-119,111,85,116,44,-10,-58}, 75), com.pp.gossiphub.Guard.d(new byte[]{-11,-119,-86,80}, 167), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-94,-120,-16,-85,107,78,108,89,-70,-101,-2}, 146)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-29,-19,-33,-89,-123,122,83,52}, 128), com.pp.gossiphub.Guard.d(new byte[]{126,46,26,-32,-64,-8,-74,127,88}, 61), com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-110,117,94,55,95,-13,-35,-81,-105,117,5,43,0,-27}, 121),
                    com.pp.gossiphub.Guard.d(new byte[]{4,9,-20,-54,-80,-62,-29,-96,-99,126,60,-15,-42,-75,-39,90,88,57,6,-32,-109,48,113,-78,15,9,8,-31,-40,-22,11,-120,-123,102,54,-16,-62,-91,-124,32,93,71,45,29,-24,-55,-7,26,-105,-108,117,53,-26,-58,-66,-35,91,79,61}, 71), com.pp.gossiphub.Guard.d(new byte[]{99,31,32,-38}, 49), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{9,97,87,-46,-48,-73,-45,32,1,98,89}, 57)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{36,22,-4,-42,-91,-122,96,75,62,4,-7,-35}, 84), com.pp.gossiphub.Guard.d(new byte[]{47,-5,-45,-69,-114,115,87,120,49,-28,-38,-89,-121,50,119,49,3,-30}, 127), com.pp.gossiphub.Guard.d(new byte[]{127,84,55,87,-24,-46,-72,-110,97,90,60,95,-10,-35,-95,-98,120,5,44,8,-28,-53,-24,-127,99}, 28),
                    com.pp.gossiphub.Guard.d(new byte[]{87,92,59,31,-29,-113,44,109,-82,11,15,7,-19,-43,-95,-100,36,97,45,14,-13,-21,-98,63,124,-71,26,30,29,-6,-59,-11,22,-109,-112,113,35,-5,-49,-86,-119,43,104,48,24,-26,-43,-74,-60,-31,-94,-29,64,62,-21,-55,-77,-42,78,88,40}, 20), com.pp.gossiphub.Guard.d(new byte[]{28,34,-61,-1}, 78), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{69,-83,-109,-106,-108,115,15,124,93,-66,-99}, 117)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{3,-29,-64,-76,-112,103,64,36,54,8,-8,-50}, 103), com.pp.gossiphub.Guard.d(new byte[]{6,4,-27,-17,-98,-114,-103,122,26,29,17,-31,-45,-89}, 66), com.pp.gossiphub.Guard.d(new byte[]{125,82,49,85,-2,-36,-67,-121,56,70,49,18,-68,-43,-71,-103,107,95,98,15,-19}, 30),
                    com.pp.gossiphub.Guard.d(new byte[]{-121,-116,107,79,51,127,-100,29,30,-5,-75,97,65,48,19,-5,-108,-111,-99,126,67,59,78,111,44,105,-54,78,77,42,21,-91,70,67,64,33,115,75,63,26,-7,-101,-104,-128,104,86,37,6,-76,81,82,83,48,110,59,25,-29,-122,-98,-120,120}, 196), com.pp.gossiphub.Guard.d(new byte[]{-27,-103,-70,64}, 183), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-100,-14,-54,77,77,36,70,-73,-108,-15,-44}, 172)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{49,30,-3,-127,-93,-120,126,76,47,14,-23,-54,-93,-106,42,68,45,18,-13,-10,-50,-75,-99,105,88,54,10}, 82);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{93,33,14,-25,-50,-66,-127,97,83}, 47).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-89,-116,111,15,50,48,29,-10,-39,-81,-44,113,81,35}, 196);
        if (com.pp.gossiphub.Guard.d(new byte[]{20,-2,-44,-69,-128,113,67,37,6,-3,-56,-66}, 119).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{125,82,49,85,-56,-40,-95,-80,119,88,61,29,-11,-97,-109,-121,111,66,63,40,-8,-36,-95,-108,99,87}, 30);
        if (com.pp.gossiphub.Guard.d(new byte[]{50,2,-10,-34,-71,-125,102,67,39,13,-11}, 81).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-126,119,94,56,14,-8,-48,-68,-122,97,11,39,17,-5,-47,-76,-80,-109,116,82,62,8}, 115);
        if (com.pp.gossiphub.Guard.d(new byte[]{-56,-66,-104,127,85,62}, 184).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{60,17,-16,-110,-85,-109,119,22,61,23,-8}, 95);
        if (com.pp.gossiphub.Guard.d(new byte[]{-20,-43,-89,-126,107,77,38,14,-9,-15}, 136).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-118,109,70,47,71,-20,-43,-89,-126,107,77,38,14,-9,-15}, 113);
        if (com.pp.gossiphub.Guard.d(new byte[]{-29,-46,-92,-108,120,64,34,9}, 148).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,109,69,46,71,-23,-34,-85,-53,115,79,49}, 144);
        if (com.pp.gossiphub.Guard.d(new byte[]{95,41,27,-29,-63,-74,-97,120}, 60).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{13,-30,-63,-27,-115,104,69,34,72,-26,-42,-94,-104,120,14,94,55,16}, 110);
        if (com.pp.gossiphub.Guard.d(new byte[]{-29,-41,-65,-105,122,71,35,10,-7,-59,-70,-100}, 147).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{7,-20,-49,-17,-112,-102,112,90,41,18,-12,-105,-66,-123,121,70,32,93,-12,-48,-68,-125,32,73,43}, 100);
        if (com.pp.gossiphub.Guard.d(new byte[]{90,56,25,-21,-55,-68,-103,115,95,35,17,-31}, 62).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{59,24,-5,-101,-80,-106,119,65,126,28,-21,-52,-30,-113,99,95,45,21,-88,-63,-93}, 88);
        if (com.pp.gossiphub.Guard.d(new byte[]{-5,-44,-87,-118,113,71,62,20,-26,-47,-67,-125}, 156).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{75,40,11,-85,-55,-90,-112,102,69,88,63,16,-7,-56,-12,-98,119,68,37,28,-28,-37,-77,-125,114,64,60}, 40);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{85,62,3,-4,-57,-67,-124,106,88,43,7,-11}, 50).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{75,55,20,-3,-48,-96,-101,123,69}, 57).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{71,43,3,-18,-45,-36,-84,-120,117,72,63,11}, 36).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{34,18,6,-18,-55,-77,-106,115,87,61,5}, 65).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{-30,-40,-66,-123,111,64}, 146).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{45,26,-26,-63,-86,-118,103,77,54,14}, 73).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-9,-2,-56,-72,-108,116,86,61}, 128).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{67,77,63,7,-27,-38,-77,-108}, 32).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{-31,-43,-95,-119,120,69,37,12,-5,-57,-76,-110}, 145).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{50,16,-15,-61,-95,-108,113,75,39,27,-23,-39}, 86).equals(k)) return 9;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-27,-49}, 140))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-10,-38}, 159), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-96,-118,98,64,45,5,27}, 197), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{114,94}, 27), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-23,-21,-46,-72}, 97), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-19,-35,-72,-111,120,95,50,41,-5,-43,-66,-105}, 157), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-128,99,116,95,58,25}, 194), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-78,-124,113,77,55,14,-28}, 168), com.pp.gossiphub.Guard.d(new byte[]{88,91,55,82,-45,-33,-96,-99,121,12,-87,-22,43,-120,-122,-109,113,75,99,50,-19,-63,-58}, 21)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{67,34,3,26,-19,-50,-125,-106,117,93,61}, 34), com.pp.gossiphub.Guard.d(new byte[]{-35,-31,-126,-72}, 143)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{63,19,-30,-60,-112,-101,125,72,42,30,-20,-52}, 83), com.pp.gossiphub.Guard.d(new byte[]{-98,-6,-52,79,79,42,72,-75,-106,-9,-46}, 174)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{22,-13,-41,-121,-127,115,71,39,26,-3,-33,-113,-116,97,73,41}, 123), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-27,-58,-70,-111,120,94,40}, 149));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-41,-27,-82,101,92,42}, 179), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-92,-24,-95,127,88,47}, 192), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{48,64,-94,-18,-91,-100,106}, 84), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-81,-39,57,119,37,2,-15}, 203), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-50,-88,-122,-102,65,72,47,31}, 162), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{116,94,48,16,-53,-47,-74,-123}, 24), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{78,-92,-101,-82}, 107), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{117,87,63,24,-2,-17,-66,-99,125,94,47,26,-4,-119,-86,-118,103,66,46}, 20);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{114,81,50,47,-22,-61,-84,-123,103}, 19), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-42,-75,-106,75,84,51,28,-11,-16,-94,-124,111,78,36,26,-19,-44,-103,-113,119,76,44}, 183), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-111,109,85,39}, 167), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{89,35,10,-16,-54,-78,-123,74,85,39}, 60), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-20,-99,58,46,58,95,-71}, 32), com.pp.gossiphub.Guard.d(new byte[]{1,3,-24,-63,-84,-116}, 77));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,86,-29,-124,-1,-128,-39,25,93,122,80,-6,-97,-57,-105,48,11,52,85,-107,-47,-10,-63}, 166), com.pp.gossiphub.Guard.d(new byte[]{-63,-59,-83,-113,125,65,42,3}, 141));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{44,113,-97,11}, 206) + d + com.pp.gossiphub.Guard.d(new byte[]{84,115,20,119,16,-87,-111,-83,-54,35,-118,41,78,-85,-58,-29,-38,99,4,84,0,89,-95}, 116), com.pp.gossiphub.Guard.d(new byte[]{-92,-7,23,-125}, 70) + d + com.pp.gossiphub.Guard.d(new byte[]{33,68}, 69) + h + com.pp.gossiphub.Guard.d(new byte[]{87,126,17,-7,-35,-82}, 63));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-86,-58,84}, 23) + h + com.pp.gossiphub.Guard.d(new byte[]{77,108,13,82,9,-82,-113,-90,-62,9,67,100,126,-32,-71,-128,125,-100,61,22,57,94,-87,-42,-13,-31,115,20,110}, 109), com.pp.gossiphub.Guard.d(new byte[]{-105,8,32,-14}, 117) + h + com.pp.gossiphub.Guard.d(new byte[]{-11,-100,-73,-97,127,76}, 157));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,56,44,76,-115,-55,-18,-49,102,3,122,-52,-30,-121,-59,-65,-39,16,92,125,85,-7,-98,-23,-106,51,33,51,85,-100,-48,-23,-15,109,10,116,10,-81,-123,103,-122,35,12,35,69,-122,-64,-103,-39}, 111), com.pp.gossiphub.Guard.d(new byte[]{38,-24,-46,-27,-91,96,86,40,22,26}, 104));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,44,93,122,69,-6,-97,-33,-105,48,30,52,85,-115,-47,-10,-47,110,11,75,11,-84,-121,104,79,102,3,106,3,-91,-90,-96,-8,-31,125,26,101,26,-65,-98,119,-106,51,2,51,85,-106,-48,-23,-39,-83,76,109,66,-23,-113,-64,-122,35,35,-22}, 96), com.pp.gossiphub.Guard.d(new byte[]{40,-22,-60,-92,-108,-106,115,88,124,83,-44,-36,-82,-110,100,21,17,11,-30,-40,-94,-118,125,4}, 100));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-89,-122,33,109,114,19,93,-27,-62,-93,-128,52,23,62,29,-82,-34,-65,-47,113}, 195), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{1,104}, 33) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{19,-78,-41,54,79,104,82,-20,-115,-30,73}, 51) + h + com.pp.gossiphub.Guard.d(new byte[]{-89,70,99,124,-29,-124,-23,-128,-40,19,93,122,100,-6,-97,-26,87,118,19,120,19,-76,-113,-80,-55,27,77,106,84}, 135), d + com.pp.gossiphub.Guard.d(new byte[]{28,-73}, 120) + h + com.pp.gossiphub.Guard.d(new byte[]{30,-75,-40,-74,-108,101}, 118))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{118,-107,50,43,50,87,-72,-49,-23,-32,108,13,85,9,-82,-103,102,-123,34,15,34,71,-66,-1,-104,-56,-100,61,5}, 86), h + com.pp.gossiphub.Guard.d(new byte[]{8,95,-14,-40,-70,-113}, 96))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-82,-115,110,115,46,7,-24,-63,-85}, 207))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{124,95,56,37,-20,-47,-77}, 29))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{62,29,-2,-29,-75,-101,116,93}, 95))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-63,-98,-119,-101,65,73,51,16,-1,-41}, 100))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{112,83,44,49,-1,-55,-83,-104,108,91,47,57,-15,-53,-88,-121,111}, 17))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-69,-88,98,90,63,22,-4,-18,-75,-105,126}, 154))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-111,78,87,46,3,-24,-13,-89,-125,106,77,41,21,-32,-41,-100,-120,114,79,81}, 180))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-39,-69,-102,122,67,12,0,-12,-61,-86,-102}, 60))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-42,-117,-128,119,80,60}, 119))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-55,-83,-128,103,79,51,58,33,-10,-39,-94}, 165))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{109,95,43,17,-15,-33,-80,-112,76,83,37}, 27))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-126,-82,94,118,13,53,-44}, 204).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-46,-30,-105,-83,84,64,120,28,53,-41}, 132).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{116,3,38,-37,-27,-125,-88,76}, 39).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-72,-1,-103,-38,-100,61,12,57,94,-65,22,-75,-46,33,82,119,101,-17,-120,-20,67,107,12,70,8,-95,-77,-91,-61,14,66,103,88,31,-72,-105,-68,-35,36,89,127,104,-10,-109,-22,-109,52,1,48,72,-125,-51,-22,-54}, 194), com.pp.gossiphub.Guard.d(new byte[]{16,7,-14,-45,-42,-79,-109,60,87,53,26,-13,-46,-78,-43,123,65,114,20,-24,-33,-89,-97,105,79}, 67)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{119,82,49,25,-11,-53,-111,-118,109,70,47,26}, 20), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-54,119,16,107,20,-75,-75,-79,-42,55,78,106,107,-21,-116,-31,-120,32,43,37,66,-69,2,-95,-58,-7,126,27,118,27,-68,-104,-72,-48,17,85,114,108,50,-47,-10,-42,110,10,83,11,-83,-82,-88,-63,29,69,99,100,56,1,-96,-7,-15,125,26,92,-38,-7,-98,-64,-106,50,51,51,84,-65,16,-81,-56,2,76,109,124,-23,-114,-17,70,101,2,113,2,-89,-75,-33,-8,-36}, 58), com.pp.gossiphub.Guard.d(new byte[]{97,37,8,-17,-57,-69,-126,38,80,52,7,-29,-43,-91,-69,-60,61,72,51,19,-22,-104,-80,-105,120,81,115,27,-30,-112,-93,-127,110,71,46,14}, 45))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,84,17,-74,-123,-82,-53,45,75,109,110,-24,-127,-39,69,100,5,81,-63,-32,-71,-85,-67,-37,22,90,127,87,-9,-112,-21,-108,53,45,49,86,-79,-50,-21,-34,107,12,94,-56,-25,-128,-33,-124,36,37,33,70,106,62,-35,-6,-62,122,31,66,23,-79,-72,-76,-43,9,81,119,104,32,3,98}, 148), com.pp.gossiphub.Guard.d(new byte[]{103,43,7,-30,-53,-42,-80,-102,60,78,42,29,-7,-61,-77,-122,52,21,114,18,-15,-37,-81,-127,99,76,100,71,-90}, 36)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{65,45,31,-17,-38,-68,-72,112,64,54,16,-21,-50,-82,-128,-99,114,88,62}, 45), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-33,-77,-123,117,92,58,50,-6,-50,-72,-102,97,72,40,58,-22,-62,-81,-124}, 179), com.pp.gossiphub.Guard.d(new byte[]{14,112,77}, 63));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{1,-30,-60,-106,-102,98,87,48,13,-15,-57,-91,-65,-119,123,79,47,18,-11,-41,-121,-108,121,81,49}, 108), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-83,-127,-117,123,78,40,36,-8,-52,-79,-101,114,106,61,23}, 193), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{119,93,38,30,-29,-63,-84,-120,84,95,59,4}, 19), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-128,104,70,35,18,-27,-64,-48,-78,-120,126,73}, 198), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-45,-86,-89,113,89,39,23,-10,-19,-92,-128,107,79,57,9}, 186), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{78,35,8,-18,-21,-37,-77,-99,117,89,60,39,-6,-39,-79,-111}, 35), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-86,-116,117,69,81,63,19,-1,-34,-123,-108,125,68,37,20,-13,-42}, 133), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{80,52,2,-25,-61,-109,-97,111,69,45,0,-12,-60,-87}, 49), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{50,22,-4,-39,-95,-79,121,73,39,15,-18,-38,-90,-117}, 83), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-23,-112,41,16,45,74,-69,-54,-18,-27,103,0,104,4,-91,-100,-95,-58,-49,-66,93,122,81,-6,-97,-26,-105,48,38,52,84,-115,-47,-10,-47,-82,77,106,68,-22,-113,-10,-121,33,58,36,69,-86,-63,-26,-32}, 19), com.pp.gossiphub.Guard.d(new byte[]{108,54,22,-12,-39,-79,-45,102,94,112,29,-21,-52,-81,-125,42,90,45,21,-16,-64,-74}, 57))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-70}, 77));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{69,36,7,-21,-57,-91,-65,-104,127,80,57,8}, 38), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{64,48,47,33,-24,-52,-65,-101,109,93}, 33));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,43,59,93,-98,-40,-15,-40,-75,84,117,97,49,-48,-23,-36,109,10,117,10,-81,-81,-89,-64,61,68,100,101,-31,-122,-105,-66,-38,17,91,124,65,56,-41,-16,-13,116,21,120,17,-74,-114,-82,-54,11,75,108,118,40,-57,-32,-35,100,5,108,1,-89,-110,-34,-5,-42,123,28,113,24,-80,-69,-75,-46,59,-109}, 126), com.pp.gossiphub.Guard.d(new byte[]{-13,-82,-102,108,64,36,13,-87,-114,-25,-118,108,71,38,12,-14,-59,-97,-83,-124,114,88,63,29,-71}, 176))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,60,67,100,94,-32,-71,-89,-67,-37,22,90,127,109,55,-42,-13,-40,115,21,92,16,-87,-127,-83,-54,59,74,110,101,-25,-128,-32,68,99,4,120,0,88,-127,-35,-5,-4,122,31,67,23,-79,-78}, 70), com.pp.gossiphub.Guard.d(new byte[]{-123,-116,122,80,114,23,-15,-58,-94,-120,104}, 214))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-44,-67,-126,99,70,62,5,-19,-39,-88,-122,122}, 179).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-8,-58,-85,-116,99,81,44,10,-10}, 138).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-11,-35,-75,-100,97,82,34,26,-25,-34,-87,-103}, 150).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-82,-98,114,90,61,7,-22,-49,-85,-127,113}, 205).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{84,42,12,-21,-63,-46}, 36).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{32,17,-29,-58,-81,-79,-102,114,75,53}, 68).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-70,-116,124,80,56,26,-15}, 188).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{9,-5,-55,-67,-97,100,77,46}, 106).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-30,-44,-66,-120,123,68,34,13,-8,-58,-69,-109}, 146).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{20,-22,-53,-67,-97,110,75,45,1,-15,-61,-73}, 112).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-42,99,4,127,0,89,-103,-35,-6,-41,122,30,85,23,-80,-123,-76,-44,21,81,118,95,-18,-117,-13,75,104,41,106,-57,-26,-125,-18,-125,37,44,32,121,76,-3,-101,-36,90,121,30,103,22,-78,-77,-77,-44,48,80,105,81}, 38), com.pp.gossiphub.Guard.d(new byte[]{48,-46,-8,-117,-71,69,111,117,-106,19,16,-15,-94,74,111,9,53,-85,-2,-122,-56,87,106,4,61}, 124))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{6,40,-56,-120,-106,-84,77,117}, 72).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{82,116,20,84,-54,-8,-103,-95}, 28) : com.pp.gossiphub.Guard.d(new byte[]{-18,-108,-75,77}, 188));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,117,30,-70,-79,-69,-36,43,88,112,123,-11,-110,-4,-110,55,14,47,72,-91,22,107}, 161), com.pp.gossiphub.Guard.d(new byte[]{94,69,57,24,-76}, 24)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{121,87,-73,86,114,71}, 89) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-5,124,29,112,25,-66,-106,-74,-46,19,83,116,110,42,15}, 63), com.pp.gossiphub.Guard.d(new byte[]{-111,-109,102,64,52,58,26,-89,-100}, 196)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,87,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-45,-123,35,46,34,71,-97,-1,-104,-30,-100,61,23,-7,-40,-11,-74,-9,84,-77}, 148), com.pp.gossiphub.Guard.d(new byte[]{116,55,7,-5,-57,-75,-49,46,-49,-52,-55,-86,-119}, 53)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-16,100,5,99,-63,32,-3,-66,-1,92,-69,90,127,72,-9,-112,-22,-108,53,19,49,86,-80,-50,-21,-62,-85,74,111,66,-25,-127,-56,-124,37,18,33,71,96,-2,-102,-41,-101,60,37,56,81,-66}, 202), com.pp.gossiphub.Guard.d(new byte[]{116,56,21,-2,-47,-73,-46,49,-46,-49,-52,-83,-116,-103,-113,109,77,34,11,-91,-10,-90,-109,116,73,77,59,25}, 56)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-37,100,5,69,1,-90,-89,-34,-6,-5,123,28,113,24,-80,-69,-75,-46,43,-120,-15}, 202), com.pp.gossiphub.Guard.d(new byte[]{-47,-43,-72,-97,119,75,50,76,-75}, 157)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{75,-86,75,72,69,38,5}, 107) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,118,-17,-120,-27,-116,45,24,41,78,-110,-58,-29,-59,-93,-126,35,96,93,62,29}, 178), com.pp.gossiphub.Guard.d(new byte[]{-116,-107,111,69,91,126,93,126,59,120,-39,56}, 195)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,26,39,64,-112,-60,-27,-61,-95,-128,93,94,95,60,27,-70,-33,50,87,113,120,-12,-107,-32,-111,55,34,46,75,-93,-53,-20,-41,104,1,110,-59,-28,-123,-28,-127,39,24,94,123,106,-5,-99,-40,-104,49,30}, 106), com.pp.gossiphub.Guard.d(new byte[]{90,90,55,24,-9,-43,-16,-49,-20,-83,-18,75,-86,-1,-95,-126,113,5,20,15,-29,-49,-77}, 22)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-121,-64,-103,-12,-99,58,26,58,94,-97,-41,-16,-22,-76,81,82,75}, 195), com.pp.gossiphub.Guard.d(new byte[]{126,58,13,-23,-45,-93,-59,-26,-93,-8}, 43)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,39,76,108,103,-23,-114,-11,-122,34,35,-29,0,-127,-102}, 79), com.pp.gossiphub.Guard.d(new byte[]{104,34,23,-17,-61,-41,-2,31,-100,-127}, 36)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,36,48,73,-79,-51,-22,-61,106,14,73,7,-96,-115,100,-127,2,27}, 115), com.pp.gossiphub.Guard.d(new byte[]{19,5,-10,-114,-125,-125,124,10,-85,-24,61}, 81)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,80,-5,-100,-26,-104,49,14,53,83,-98,-46,-9,-44,111,8,115,12,-83,-102,-87,-50,56,70,99,64,35,-64,-63,-38}, 190), com.pp.gossiphub.Guard.d(new byte[]{-116,-126,114,68,45,15,-15,-127,34,95,68}, 200)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{116,86,37,1,-53,-44,-77,-100,117,112,39,9}, 24), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{84,54,5,-31,-21,-76,-109,124,85,16,7,-23}, 56), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-115,-96,73,1,19,11,63,-49,-24}, 134))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{80,122,9,45,-72,-30,-123,-80,80}, 28));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-70,-126,126,78,106,65}, 175) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{124,41,79,-62,-60,-82,-103,107,91,49,71,-82}, 49) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,47,40,65,-84,-59,-30,-53,98,7,126,63,88,-83,28,-69,-36,31,88,113,94,-11,-110,-31,-110,55,37,-17,14,-85,-71,-85,-52,57,72,97,88,37,-60,-27,-11,97,7,56,62,91,-78,-37,-4,-63,120,17,120,21,-77,-79,-78,-41,41,-113,-26}, 107) + libCount + com.pp.gossiphub.Guard.d(new byte[]{5,107,-120,9,60,-25,6,-93,-114,-93,-59,12,64,25,108,29,-69,-68,122,-103,62,27,54,83,-86,19,-78,-41,40,79,105,106,-20,-115,-43,-119,46,24,38,67,-122,-61,-28,-39,-96,127,24,75,28,-68,-69,-71,-34,37,86,114,117,-13,-108,-7}, 44),
                         com.pp.gossiphub.Guard.d(new byte[]{75,115,16,52,-39,-14,-99,-77,54,114,21,62,-41,-30,-16,-57}, 30) + libCount + com.pp.gossiphub.Guard.d(new byte[]{90,-78,83,80,77,46,121,13,59,-86,-27,-119,-78,72,102,12,67,-51,-13,-32,-100,-65,79,120}, 115))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,79,-10,-109,-8,83,114,23,71,15,-87,-86,-84,-51,36,73,110,95,38,-59,-30,-16,-94,65,102,117,30,-70,-79,-69,-36,43,88,112,123,-11,-110,-4,-110,55,14,47,72,-91,-52,-19,-46,105,14,105,6,-94,-90,-93,-60,56,-128,-105}, 185) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{6,42,-55,-124,-112,-74,78,114,122,24,47,-45,-11,-114,-39,95,118,27,48,-57,-109,-6}, 71) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-84,-124,33,98,-93,0,111,18,60,-46,-24,-6,-33,56,113,19,52,-64,-26,-128,-76,67}, 133)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-44,-119,-110,117,94,55,46,-4,-58,-83,-120,98,88,47,26,-41,-51,-75,-118,106}, 121), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-45,96,57,0,61,90,-100,-38,-1,-44,119,17,88,20,-75,-126,-79,-41,8,78,107,92,-21,-116,-10,-120,33,2,37,67,-124,2,-95,-58,-16,126,27,91,-37,-6,-97,-49,-105,49,50,52,85,-68,17,-80,-55,38,77,107,108,-22,-113,-49}, 35), com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-63,77,126,74,62,20,-69,-45,-73,-40,90,79,117,56,-6,-48,-93,-111,125,87}, 163))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-6,110,10,71,11,-84,-127,-88,-64,13,-123,36,69,-124,-63,-26,-9,-98,59,14,59,92,-116,24,-73,-48,0,84,117,66,-15,-106,-15,78,109,10,92,10,-82,-81,-89,-64,43,-124,35,68,-85,-64,-103,-32,-99,58,40,58,94,-121,-41,-16,-53,-76,83,116,94,-16,-119,-16,-115,43,52,42,79,-96,-57,-32,-38}, 49), com.pp.gossiphub.Guard.d(new byte[]{80,82,124,46,-12,-43,-73,-108,125,80,48,83,-43,-48,-67,-118,125,13,21,14,-2}, 30)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,65,13,-86,-84,106,-119,46,15,38,67,-70,-61,-28,-49,96,56,57,-3,28,-67,-81,-71,-33,28,86,115,92,-13,-107,-38,80,111,8,90,12,-84,-83,-87,-50,41,-122,37,66,-87,-62,-25,-34,-97,56,46,60,92,-123,-39,-2,-55,-74,85,114,92,-14,-105,-18,-113,41,50,44,77,-94,-55,-18,-40}, 144), com.pp.gossiphub.Guard.d(new byte[]{127,63,79,-55,-52,-95,-114,121,9,14,8,-13,-53,-96}, 49)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-97,-97,101,91,45,71,102,3,97,3,-91,-90,-96,-7,-21,125,27,92,-38,-7,-98,-64,-106,50,51,51,84,-65,16,-81,-56,43,76,108,109,-23,-114,-47,-122,34,37,35,68,-87,0,-33,-8,-8,124,29,127,25,-66,-101,-74,-45,42,-109,50,87,-87,-49,-23,-22,108,13,107,9,-82,-103,-90,-61,52,67,101,102,-32,-71,-114,125,-100,61,8,57,94,-87,-42,-13,-13,115,20,105,16,-88,-87,-83,-54,35,74,110,101,-25,-128,-3,68,99,4,109,0,89,-96,-35,-6,-28,122,31,112,-41,-10,-109,-15,-109,53,54,48,73,-101,-51,-21,-20,-86,73,110,114,-26,-126,-49,-125,36,0,-32,63,88,-83,-36,-3,-59,121,30,118,22,-77,-117,-77,-44,63,-112,47,72,-104,-52,-19,-38,105,15,70,6,-93,-116,-93,-57,37}, 204), com.pp.gossiphub.Guard.d(new byte[]{-57,-42,-84,-107,114,69,31,13,9,-13,-55,-65,-39,119,69,118,1,-11,-61,-14,-123,120,74,110,38,-23,-46,-22,-117,125,83,50,10,-22,-125,-85,-113,32,119,91,60,24,-2,-56,-7,-116,120,22,39,17,-9,-41,-76,-99,47,79,109,0,-30,-55,-84,-122,116,67,107}, 133))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,30,90,127,80,-9,-111,-40,-108,53,29,-15,16,-87,-122,-83,-54,53,74,111,70,39,-58,-29,-62,99,4,126,0,88,-127,-35,-5,-4,-70,89,126,79,-10,-109,-22,-109,52,1,48,72,-125,-51,-22,-15,-86,73,110,114,-26,-125,-12,-125,37,38,-32,63,88,-69,-36,-4,-3,121,30,65,22,-78,-75,-77,-44,57,-112,47,72,-120,-52,-19,-49,105,14,107,6,-93,-102,99,-126,39,24,95,120,67,-4,-99,-22,-103,63,58,54,83,-114,19,-78,-41,5,79,105,96,-20,-115,-8,-119,46,24,38,66,-101,-61,-28,-33,96,57,14,-3,28,-67,-81,-71,-34,39,86,114,117,-13,-108,-7,-112,42,10}, 93), com.pp.gossiphub.Guard.d(new byte[]{41,-18,-62,-6,-104,118,88,34,29,-15,-63,-14,-126,117,78,60,14,-28,-117,-95,-116,113,80,41,23,-32,-125,-83,-109,32,124,82,56,29,-23,-102,-96,-105,98,68,117,7,-10,-45,-93,-109,103,14,43,5,-25,-34,-84,-102,41}, 125)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,7,62,91,-94,-37,-4,-55,120,16,91,21,-78,-87,114,-111,54,58,46,74,-127,-53,-20,-37,104,1,121,5,-93,-68,-94,-57,62,127,24,109,-36,-5,-100,-52,-104,49,6,53,83,-110,-46,-9,-40}, 129), com.pp.gossiphub.Guard.d(new byte[]{103,47,7,-32,-46,-97,-115,-104,125,73,57,17}, 36)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-49,-75,-117,125,23,-74,-45,50,83,117,118,-16,-119,-40,-115,43,42,42,79,-96}, 156), com.pp.gossiphub.Guard.d(new byte[]{-27,-76,-118,115,80,39,65,-45,-21,-47,-81,-103}, 167)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{14,112,77}, 63);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,103,-25,-128,-62,68,99,4,86,0,88,-103,-35,-6,-43,122,30,95,23,-80,-123,116,-109,52,3,48,73,-80,-51,-22,-20,106,15,112,7,-95,-94,-92,-59,42,65,103,82,30,-69,-124,123,-102,63,62,55,80,-67,-44,-11,-64,113,22,90,-50,-19,-118,-34,-118,47,24,39,64,-69,4,-93,-60,41,64,24,89,29,-70,-68}, 170), com.pp.gossiphub.Guard.d(new byte[]{-13,-78,-97,116,16,3,1,-18,-57,-82,-114,41,-54,-57,-60,-91,-25,-85,-115,110,83,90,126,28,-68,-21,-74,-104,118}, 180))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{88,112,91,53,-44,-11,-44,113,22,112,14,-85,-124,107,66,-66,-120,-125,-121,124,87,106}, 184), com.pp.gossiphub.Guard.d(new byte[]{-30,-44,87,83,40,3,-81,-2,-95,-115,101}, 213))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{33,71,86,-2,-102,-6,91,122,31,126,23,-80,-118,-76,-43,58,-111,-8,-36,62,13,8,10,-13,-38,-31}, 193), com.pp.gossiphub.Guard.d(new byte[]{-7,-39,40,99,39,28,-9,-125,-110,-115,97,113}, 202))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,127,12,-83,-108,-87,-50,0,70,99,79,-29,-124,-34,-128,-39,32,93,122,124,-6,-97,-10,87,-66,-7,-67,-107,119,69,57,2,-21,-124}, 143), com.pp.gossiphub.Guard.d(new byte[]{25,29,-11,-41,-91,-103,98,75,109,60,-25,-53,-89}, 85))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,47,95,120,107,-4,-99,-14,-103,62,8,-10,21,-78,-90,-78,-41,47,79,104,69,-20,-116,-53,-119,46,15,-26,-51,102,104,35,18,-24,-65,-111,-3,-78,122,93,56,28,-73,-103,-11,-90,124,81,58,21,-5,-121}, 98), com.pp.gossiphub.Guard.d(new byte[]{109,59,20,-84,-27,-91,-98,40,-59,-58,-57,-92,-22,-84,-110,116,126,80,41,92,-38,-49,-83,-105,55,125,48,13}, 47))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,110,-22,-114,-59,-121,32,10,36,69,-68,-63,-26,-2,-98,59,18,59,92,-90,-40,-15,-34,-75,84,117,103,-15,-106,-25,-114,42,33,43,76,-106,-56,-31,-40,101,2,86,2,-90,-83,-33,-8,-30,-68,-109,-102,-69,116,86,53,30,-7,-36,-68,-108,105,26,122,68}, 173), com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-116,117,65,92,42,93,-35,-33,-73,-112,118,23,126,53,-42,-33,-77,-110,123,66,33,3,-23,-46,-1,-35,33}, 164))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,71,-12,-107,-20,-111,54,40,46,75,-76,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,56,-65,94,123,105,-5,-99,-39,88,119,16,83,20,-75,-87,-79,-41,8,-111,-19,12,-83,-91,-87,-50,17,70,99,76,-29,-124,-2,64,-97,56,27,60,93,-91,-39,-2,-33}, 183), com.pp.gossiphub.Guard.d(new byte[]{98,46,19,-27,-2,-38,-92,-36,83,91,47,29,-73,-3,-80,-115,44,18,16,19,-5,-57,-69,-115,127,79}, 35))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,58,85,114,91,-14,-106,-35,-113,40,10,-20,11,-84,-68,-88,-63,54,69,99,98,-30,-121,-24}, 88), com.pp.gossiphub.Guard.d(new byte[]{-111,-99,127,92,43}, 210)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{127,94,-31,-100,-5}, 95) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-42,-72,-117,99,105,50,21,-2,-41,-114,-103,107}, 186), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-22,-116,-84,44,114,112,17,41}, 164).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{6,40,-56,-120,-106,-84,77,117}, 72) : com.pp.gossiphub.Guard.d(new byte[]{64,126,31,59}, 18),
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{23,-21,-64,-87,-124,116,119,87,41}, 101).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-85,-120,107,11,54,12,-31,-54,-91,-85,-48,117,85,47}, 200).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-29,-9,-33,-78,-113,120,72,44,17,-28,-45,-89}, 128).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-26,-78,-117,86,81,34,7,-29,-53,-27,-87,97,73,40,21,-58,-42,-74,-117,114,69,77}, 56).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{30,-18,-62,-86,-115,119,90,63,27,-15,-63}, 125).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,61,22,-3,-39,-87,-103,115,93,41,0,-88,-58,-74,-102,114,85,47,50,23,-13,-39,-87}, 212).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-88,-98,120,95,53,30}, 216).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-97,103,67,98,1,-21,-60}, 115).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{41,30,-22,-51,-90,-122,99,73,50,10}, 77).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,113,84,57,22,-68,-43,-94,-114,105,66,34,15,-27,-34,-90}, 154).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{39,14,-8,-56,-92,-124,102,77}, 80).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{15,-28,-57,-25,-119,105,66,107,5,-6,-49,-17,-105,-109,109}, 108).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{117,71,53,9,-21,-48,-71,-126}, 22).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{31,-12,-41,-9,-97,118,91,48,90,-16,-64,-80,-118,118,0,44,5,-26}, 124).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{86,32,10,-28,-41,-88,-114,-103,108,82,47,15}, 38).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-83,-126,97,5,58,12,-26,-64,-77,-116,106,13,36,19,-17,-20,-54,-13,-102,122,86,53,86,-13,-47}, 206).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-53,-85,-120,124,88,47,8,-20,-50,-80,-128,118}, 175).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,88,62,31,-23,-106,-92,-109,116,26,55,27,-25,-43,-67,-64,105,75}, 192).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,67,-101,-61,-27,-22,-96,127,24,72,28,-68,-91,-71,-33,16,86,115,92,-13,-108,-23,80,111,8,94,-52,-21,-116,-7,-120,33,51,37,67,-124,-62,-25,-1,80,126,27,89,27,-67,-76,-72,-47,57,85,114,77,-14,-105,-2,-113,41,38,-20,11,-84,-82,-88,-63,46,69,98,127,-30,-122,-57,-65,-40,8,92,124,119,-7,-98,-56}, 105), com.pp.gossiphub.Guard.d(new byte[]{-43,-58,-90,-98,48,108,33,4,-30,-40,-22,-49,40,117,41,6,-17,-58,-74,-110,32,48,30,28,17,-10,-43,-7,-70,120,89,38,0}, 148))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-80,-57,-31,-24,100,5,108,1,-90,-95,-34,-5,-52,123,29,84,24,-79,-87,117,-108,53,10,49,87,-126,-50,-21,-13,107,13,78,8,-95,-70,101,75,-93,66,103,82,31,-71,-70,-68,-35,55,89,127,112,-10,-109,-26,83,114,23,124,15,-88,-109,-84,-51,13,73,110,77,-26,-125,-6,-125,36,25,-32,-9,-78,107,18,123,-102,62,31,-6,22,-78,-100,-77,-43,58,80,104,72,36}, 202), com.pp.gossiphub.Guard.d(new byte[]{23,14,-29,-45,-76,-1,-83,105,93,60,31,-71,-105,-9,-70,112,66,54,30,-79,-14,-74,-98,108,95,56,74,-95,-28,-79,-56,37,21,-95,-30,18,-110,-118,-18,-44}, 68))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,43,45,74,-108,-54,-18,-29,-86,70,99,79,-29,-124,-1,-128,-40,1,93,122,69,-6,-97,-24,87,118,19,71,-45,-14,-105,-24,-113,41,32,44,77,-96,-55,-18,-40,102,3,101,-61,-30,-121,-43,-65,-40,53,92,124,119,-7,-98,-56,-106,50,57,51,84,-95,-48,-24,-27,109,10,121,-54,33,123,38,0,-32,-117,-123,-125,114,84,16,10,8,-18,-39,-75,-48}, 112), com.pp.gossiphub.Guard.d(new byte[]{62,-21,-55,-77,-42,92,80,42,18,-74,-109,-12,-96,98,84,53,11,-82,-2,-87,-121,111,74,60,8,-12,-123,-20,-80,99,71,37,112,56,-4,-49,-81,-43,77,77,37,20,-6,-99}, 127)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-118,-50,-21,-13,107,13,66,-56,-25,-128,-48,-124,36,61,33,71,120,-2,-101,-12,91,122,31,75,-41,-10,-109,-63,-109,53,60,48,73,-95,-51,-22,-43,106,15,126,-57,-26,-125,-24,-125,37,32,32,121,70,-3,-101,-42,-102,63,39,55,80,-85,-44,-11,-62}, 209), com.pp.gossiphub.Guard.d(new byte[]{-117,-100,124,72,102,38,-21,-54,-84,-110,32,57,30,30,29,-24,-46,-7,-79,121,92,48,23,-25,-35,-93}, 202))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,35,36,69,-86,-63,-26,-19,-98,59,3,59,92,-73,-40,-15,-55,117,18,76,18,-74,-73,-81,-56,44,-116,43,76,-94,-56,-32,-25,101,3,92,2,-90,-89,-33,-8,-49,-68,91,124,75,-8,-111,-61,85,116,21,65,-47,-16,-119,-30,-115,43,42,42,79,-80,-57,-31,-24,100,5,93}, 103), com.pp.gossiphub.Guard.d(new byte[]{-27,-95,-126,100,65,34,30,-20,-52,-25,-96,112,65,47,66,-51,-49,-36,-75,-35,58,27,9,26,-9,-59,-77,-43,86,92,61,2,-28}, 176))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,28,35,69,-116,-64,-103,-16,-99,58,5,58,95,-88,-41,-15,-8,116,21,77,-47,-16,-119,-4,-115,43,44,42,79,-91,-57,-31,-30,100,5,112,-63,-32,-71,-110,-67,-38,37,90,127,127,-9,-112,-1,-108,53,12,49,86,-73,14,101,32,-3,-124,-23,8,-96,-127,104,-124,36,5,33,71,89,-2,-102,-6,82,-70,-110,-8,23,-80,-80,-76,-43,13,81,119,100,35,-51,-22,-54,106,14,69,7,-96,-107,-92,-59,60,65,102,88,30,-69,-111}, 102), com.pp.gossiphub.Guard.d(new byte[]{20,11,-28,-42,-73,-62,77,69,73,59,17,-68,-7,-93,-119,121,68,37,85,-68,-1,-92,-33,48,30,-84,-19,31,-102,-6,-39,33,7,109,69,-59,-42,-74,-114,45,91,76,52,10,-2}, 71)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-24,108,13,85,9,-81,-84,102,-123,34,13,34,71,-66,-1,-104,-38,-100,61,18,57,94,-87,-42,-13,-60,-77,82,119,101,-17,-119,-46,-116,44,45,41,78,-81,-58,-29,-36,-93,66,103,115,-33,-2,-101,-64,-101,61,62,56,81,-72,-43,-14,-53}, 47), com.pp.gossiphub.Guard.d(new byte[]{-36,-55,-81,-107,57,117,62,24,-16,-58,-13,-79,126,89,33,29,-83,-118,-21,-87,123,81,55,18,-22,-124,-124,-121,108,83}, 157))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-15,-102,63,6,55,80,-122,-44,-12,-19,113,22,113,14,-85,-100,107,-118,47,16,39,64,-69,-60,-27,-46,97,7,50,62,91,-128,27,-70,-33,52,87,113,116,-12,-107,-22,-111,55,34,46,75,-109,11,-86,-49,27,-121,38,67,-81,-61,-27,-32,96,57,12,-3,28,-67,-106,-71,-33,22,86,115,76,-13,-107,-36,-112,41,49}, 29), com.pp.gossiphub.Guard.d(new byte[]{-7,-89,-112,99,87,100,48,-9,-45,-89,-70,-34,95,83,52,9,-19,-104,-15,-42,36,25,7,19,-31,-112,-115,-127,98,95,63,74,-56,-60,-85}, 169))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,90,-31,-121,-78,-66,-37,50,91,124,71,-8,-111,-26,-107,51,62,50,87,-113,15,-82,-53,62,75,109,110,-24,-127,-21,-123,35,36,34,71,-78,63,-34,-5,-48,123,28,103,24,-79,-79,-75,-46,57,82,119,78,-17,-120,-11,76,-93,-26,-65,-58,39,-58,-30,-61,-82,66,102,72,31,-71,-101,-68,-36,60,-112,-8,-36,54,-43,-14,-10,114,23,79,15,-87,-90,97,-117,44,54,40,64,-117,-59,-30,-52,98,7,126,63,88,-73}, 164), com.pp.gossiphub.Guard.d(new byte[]{61,-32,-51,-71,-98,41,100,34,16,-32,-56,-29,-96,120,80,94,45,14,-68,-109,-106,-113,54,23,103,-105,20,32,-32,-63,32,6,110,70,-84,-22,-65,-99,103,10,18,4,-12}, 110)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,42,46,75,-109,-53,-19,-30,-88,71,96,112,-28,-124,-35,-127,39,24,94,123,84,59,-38,-1,-21,-73,86,115,88,-13,-107,-48,-112,41,22,45,75,-122,-54,-17,-9,103,0,123,4,-91,-110,97,-128,-39,25,93,122,83,-6,-97,-60,-105,49,50,52,85,-121,-47,-9,-30,110,11,83,11,-84,-103}, 113), com.pp.gossiphub.Guard.d(new byte[]{47,-8,-40,-92,-54,74,71,46,8,-10,-124,-27,-62,67,79,80,45,9,-7,-55,-87,-39,81,89,60,16,-9,-57,-67,-125}, 110))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,101,-30,-121,-24,-65,-40,47,92,125,69,-7,-98,-7,-106,51,11,51,84,-114,-48,-24,-23,109,10,106,-54,-23,-114,-19,-122,35,27,35,68,-87,-64,-103,-26,93,-77,-101,58,95,-86,-41,-16,-53,116,21,85,17,-74,-126,-82,-53,52,-117,42,79,-70,-57,-32,-16}, 165), com.pp.gossiphub.Guard.d(new byte[]{-59,-35,-67,-127,49,31,111,34,-28,-38,-82,-103,41,106,40,9,-10,-48,-29,-60,33,108,80,61,22,-68,-19,-69,-107,109,82}, 149))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-75,-52,-20,-25,105,14,105,6,-93,-102,-93,-60,49,64,24,83,29,-70,-92,122,-103,62,15,54,82,-103,-45,-12,-18,112,8,73,13,-86,-73,106,-119,46,11,38,67,-70,-61,-28,-26,96,57,20,61,90,-91,-38,-1,-64,-73,-98,-103,-126,61,18,-79,-41,40,-125,45,75,-93,-54,-18,-61,103,1,99,-51,35,9,97,-128,-39,27,93,122,100,-6,-98,-45,90,118,19,75,19,-75,-68,-80,-55,33,77,106,85,-22,-113,-30}, 207), com.pp.gossiphub.Guard.d(new byte[]{117,40,5,-15,-42,-31,-77,-117,127,90,57,91,-40,-64,-88,-106,101,70,116,91,-34,-57,-2,-49,63,-49,-52,-8,-72,-100,-8,-50,38,14,100,34,-9,-43,-81,-14,-86,124,76}, 38)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,33,35,68,-98,-64,-104,-43,93,124,29,79,25,-65,-88,-74,-46,19,83,116,89,-16,-119,-10,77,108,13,89,-55,-24,-127,-38,-123,35,36,34,71,-82,-1,-104,-27,92,123,28,94,24,-79,-98,-75,-46,15,82,118,119,-17,-120,-40,-116,44,39,41,78,-104,-58,-29,-44}, 102), com.pp.gossiphub.Guard.d(new byte[]{-54,-33,-67,-121,39,101,42,13,-19,-47,-31,-58,-33,89,88,49,8,-70,-16,-74,-99,115,86,32,28,-32}, 139))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-25,96,57,22,61,90,-87,-38,-1,-57,119,16,123,20,-75,-115,-79,-42,16,78,106,107,-21,-116,-24,72,103,0,125,4,-92,-81,-95,-58,-32,126,26,81,27,-68,-106,-72,-47,40,85,114,93,-14,-105,-17,-113,40,5,44,77,-76,9,-88,-63,42,69,99,98,-30,-121,-8,-65,-39,16,92,125,101,57,-40,-15,-27,-75,84,117,95,-15,-105,-62,-114,43,3,43,76,-73,-56,-31,-44,101,3,66,-62,-31,-122,-115,-66,-37,9}, 35), com.pp.gossiphub.Guard.d(new byte[]{1,5,-15,-62,-89,-125,109,11,8,6,-25,-44,-78,-59,34,3,14,14,-29,-12,-98,-117,-99,119,79,60}, 82))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-28,-101,61,52,56,81,-72,-43,-14,-51,114,23,96,15,-87,-96,-84,-51,21,-119,40,65,-66,-59,-29,-18,98,7,95,63,89,-102,-36,-3,-26,-71,88,113,90,-11,-110,-19,-110,55,55,47,72,-89,-52,-19,-44,105,14,127,-58,45,104,53,76,-95,64,24,121,-48,-4,-100,-14,-103,63,28,54,82,-78,26,114,90,-80,79,104,104,-20,-115,-43,-119,47,44,-21,5,-94,-68,-94,-58,13,127,24,114,28,-67,-124,-71,-34,61}, 30), com.pp.gossiphub.Guard.d(new byte[]{-125,-126,111,95,56,75,-39,-35,-87,-128,99,5,6,26,-14,-64,-77,-84,-34,53,112,45,84,-71,-119,53,118,-122,6,102,66,-72,-112,-28,-50,76,89,63,5,-92,-4,-90,-106}, 208)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,118,-14,-105,-49,-113,41,38,-20,11,-84,-68,-88,-64,25,69,99,100,-30,-121,-24,127,-98,59,47,-5,26,-65,-92,-73,-47,18,84,117,92,-15,-106,-9,78,109,10,76,10,-81,-128,-89,-64,25,68,100,101,-31,-122,-86,-66,-38,17,91,124,102,-8,-111,-26}, 181), com.pp.gossiphub.Guard.d(new byte[]{120,45,3,-7,-107,-105,-100,123,95,35,79,-88,-115,-117,-114,103,90,104,46,-24,-49,-95,-128,118,78,50}, 57))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-110,-45,-12,-39,112,9,124,13,-86,-108,-86,-49,38,71,96,90,-28,-123,-35,-127,39,24,94,123,93,59,-38,-1,-9,119,16,125,20,-75,-116,-79,-42,63,78,106,97,-21,-116,-43,-120,33,25,-27,4,-91,-114,-95,-57,-2,126,27,100,27,-67,-76,-72,-47,9,-107,52,85,-127,17,-80,-55,35,77,107,102,-22,-113,-25,-121,32,27,36,69,-80,-63,-25,-34,94,125,26,105,26,-65,-83}, 214), com.pp.gossiphub.Guard.d(new byte[]{10,0,-24,-34,-84,-109,41,106,40,9,-10,-48,-29,-60,33,108,80,61,22,-68,-19,-69,-107,109,82}, 79))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,6,61,91,-106,-38,-1,-42,119,16,107,20,-75,-126,-79,-41,2,78,107,115,43,-54,-17,-5,103,1,90,4,-92,-91,-95,-58,-46,-66,93,122,87,-6,-97,-26,-105,48,50,52,85,-72,-47,-10,-47,110,11,116,-53,34,101,62,73,-90,69,99,68,47,-63,-25,-9,-98,58,23,59,93,-65,17,119,93,-75,84,117,119,-15,-106,-48,-114,42,39,-26,10,-81,-73,-89,-63,8,68,101,77,-31,-122,-127,-66,-37,54}, 128), com.pp.gossiphub.Guard.d(new byte[]{-18,-79,-102,104,77,120,32,-9,-61,-79,-45,80,72,32,14,-3,-34,-20,-61,70,95,102,71,-73,71,68,112,48,20,112,118,94,-74,-100,-102,-113,109,87,122,34,-12,-60}, 189)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,64,4,-91,-67,-95,-57,-12,-66,93,122,110,-6,-98,-57,-105,49,50,52,85,-70,-47,-10,-41,-82,77,106,120,42,-55,-18,-5,102,2,67,3,-92,-113,-96,-7,-58,-67,92,125,125,-7,-98,-1,-106,51,40,51,85,-106,-48,-23,-5,109,11,70,10,-81,-73,-89,-64,53}, 135), com.pp.gossiphub.Guard.d(new byte[]{-108,-127,103,93,113,51,-32,-57,-93,-97,43,12,105,47,-30,-53,-74,-60,74,76,43,5,28,-22,-46,-82}, 213))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-49,96,56,53,-3,-45,59,-38,-1,-9,119,16,125,20,-75,-116,-79,-42,63,78,106,97,-21,-116,-43,-120,33,25,-27,4,-91,-114,-95,-57,-2,126,27,100,27,-67,-76,-72,-47,9,-107,52,85,-127,17,-80,-55,35,77,107,102,-22,-113,-25,-121,32,27,36,69,-80,-63,-25,-34,94,125,26,105,26,-65,-83}, 175), com.pp.gossiphub.Guard.d(new byte[]{107,36,5,-24,-122,-22,-60,70,76,36,18,24,-25,-99,-98,-108,117,74,44,87,-80,-107,-104,-100,113,90,112,57,-17,-63,-71,-114}, 42))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,38,93,123,118,-6,-97,-10,-105,48,11,52,85,-94,-47,-9,-30,110,11,83,-53,-22,-113,-16,-121,33,40,36,69,-99,-63,-25,-40,-98,59,32,-5,26,-65,-108,-73,-48,43,84,117,117,-15,-106,-27,-114,43,18,43,76,-79,8,111,42,-13,-118,-29,2,-90,-121,18,-66,-38,52,91,125,82,-8,-112,-16,92,-76,-104,-14,17,-74,-86,-82,-53,19,75,109,98,37,-57,-32,-6,100,4,79,1,-90,-80,-34,-5,-62,123,28,115}, 96), com.pp.gossiphub.Guard.d(new byte[]{-60,-37,-76,-122,103,18,2,4,-18,-55,-88,-52,73,83,57,9,-12,-43,-27,-52,79,84,111,64,78,124,61,79,-55,47,9,113,87,-67,-107,-107,-122,102,94,125,59,-17,-35}, 151)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,111,-23,-114,-40,-122,34,47,-29,2,-89,-75,-33,-7,-30,124,28,93,25,-66,-97,-74,-45,44,-109,50,87,-125,15,-82,-53,16,75,109,110,-24,-127,-24,-123,34,27,-30,1,-90,-104,-34,-5,-44,123,28,69,24,-80,-79,-75,-46,6,82,118,125,-17,-120,-46,-116,45,26}, 172), com.pp.gossiphub.Guard.d(new byte[]{-125,-108,116,112,30,30,19,-14,-44,-86,-40,49,22,18,17,-2,-63,-15,-71,97,68,40,15,-1,-59,-69}, 194))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-126,-52,-19,-62,105,14,121,6,-93,-108,-93,-59,12,64,25,66,29,-70,-124,122,-103,62,27,54,82,-107,-45,-12,-55,112,8,67,13,-86,-76,106,-119,46,52,-26,5,-94,-114,-94,-58,13,127,24,114,28,-67,-124,-71,-34,37,86,114,117,51,-46,-9,-62,111,8,88}, 207), com.pp.gossiphub.Guard.d(new byte[]{50,-8,-48,-90,-108,107,17,18,0,-31,-34,-72,-53,44,9,4,8,-27,-50,-28,-75,99,77,53,58}, 119))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-36,99,5,76,0,89,-80,-35,-6,-59,122,31,104,23,-79,-72,-76,-43,13,-111,48,73,-74,-51,-21,-26,106,15,87,7,-95,-94,-92,-59,30,-127,32,121,82,-3,-102,-27,-102,63,63,55,80,-65,-44,-11,-52,113,22,119,-50,37,96,61,68,-87,72,96,65,40,-60,-28,-54,97,7,20,62,90,-70,18,122,82,-72,87,112,112,-12,-107,-51,-111,55,36,-29,13,-86,-76,-86,-50,5,71,96,74,-28,-123,-4,-127,38,53}, 38), com.pp.gossiphub.Guard.d(new byte[]{100,59,20,-26,-57,-14,-94,100,78,41,8,-84,-23,-77,-103,105,84,53,69,-84,-17,-76,-49,32,46,-36,-35,-17,-87,-113,-23,-47,55,29,117,53,-26,-58,-66,-35,91,79,61}, 55)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-122,-62,-25,-1,-97,57,54,-4,27,-68,-84,-72,-48,9,85,115,116,-14,-105,-8,-113,40,21,-20,11,-84,-70,104,-121,32,57,36,68,-123,-63,-26,-15,-98,59,4,-5,26,-65,-65,-73,-48,61,84,117,110,-15,-105,-56,-114,43,57,43,77,-124,-56,-31,-7,101,2,115}, 197), com.pp.gossiphub.Guard.d(new byte[]{-40,-51,-93,-103,53,119,60,27,-1,-61,-17,-56,45,107,46,7,-6,-120,-114,-120,111,65,32,22,-18,-46}, 153))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-3,119,16,64,20,-76,-65,-79,-42,55,78,107,83,-21,-116,-43,-120,32,33,37,66,-85,2,110,64,-97,56,50,60,93,-78,-39,-2,-55,118,19,100,19,-75,-68,-80,-55,18,77,106,84,42,-55,-18,-53,102,2,69,3,-92,-103,-96,-8,-13,125,26,68,-38,-7,-98,-60,86,117,18,126,18,-74,-67,-81,-56,34,76,109,84,-23,-114,-11,-122,34,37,-29,2,-89,-110,-33,-8,-24}, 58), com.pp.gossiphub.Guard.d(new byte[]{-28,-78,-112,111,66,40,69,-85,-125,-121,-113,101,109,89,36,92,-39,-43,-74,-117,99,22,115,84,-33,-35,-78,-101,47,120,44,0,-2,-49}, 171))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,121,0,88,-109,-35,-6,-43,122,31,102,23,-80,-123,-76,-44,31,81,118,112,46,-51,-22,-45,106,14,69,7,-96,-70,-92,-60,5,65,102,67,-34,-3,-102,-9,-102,63,6,55,80,-110,-44,-11,-40,113,22,113,14,-85,-108,107,66,-59,-34,-23,-58,-27,-125,-28,79,97,7,23,62,90,-73,-37,-3,-33,-79,-105,-3,-43,-12,-107,-41,-111,54,48,46,74,-121,6,-86,-49,23,71,97,104,-28,-123,-19,-127,38,33,94,123,86}, 131), com.pp.gossiphub.Guard.d(new byte[]{13,16,-3,-55,-82,-39,75,67,55,18,-15,-109,-112,-120,96,78,61,30,-84,-125,-122,-97,38,7,119,-121,4,48,-16,-44,48,54,30,118,92,-38,-49,-83,-105,58,98,52,4}, 94)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-33,-113,40,5,44,77,-76,-55,-18,-41,102,2,73,3,-92,-67,-96,-7,-63,-79,-100,59,92,-116,-40,-16,-23,117,19,84,18,-73,-104,-81,-56,53,-116,43,76,-102,8,-89,-64,16,68,101,92,-31,-122,-121,-66,-38,17,91,124,102,-8,-111,-8,85,116,21,78,17,-73,-88,-82,-53,34,75,108,81,40,-57,-32,-32,100,5,93,1,-89,-108,30,-67,-38,28,90,127,80,-9,-112,-55,-108,52,53,49,86,-102,-50,-22,-31,107,12,86}, 18), com.pp.gossiphub.Guard.d(new byte[]{9,18,-14,-54,-28,-90,108,68,50,56,7,-79,-100,-104,-107,112,86,36,86,-77,-108,-112,-121,98,68,32,3,-83,-21,-82,-121,122,8,14,8,-17,-63,-96,-106,110,82}, 72))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-68,-61,-27,-20,96,57,16,61,90,-91,-38,-1,-56,119,17,88,20,-75,-83,113,-112,41,28,45,75,-116,-54,-17,-59,103,1,66,4,-91,-112,97,-128,-39,50,93,122,69,-6,-97,-33,-105,48,31,52,85,-84,-47,-10,-41,-82,-123,-128,-99,36,9,-88,-64,33,-120,36,68,-86,-63,-25,-7,-98,58,26,-5,26,-65,-106,-73,-47,24,84,117,93,-15,-106,-15,-114,43,57,43,77,-124,-56,-31,-34,-91,68,101,119,-31,-121,-78,-66,-37,51,91,124,71,-8,-111,-4,92}, 198), com.pp.gossiphub.Guard.d(new byte[]{-59,-40,-75,-127,102,17,28,10,-8,-56,-96,-53,72,80,56,6,-11,-42,-28,-53,78,87,110,127,79,127,60,72,-56,41,8,119,59,-12,-52,-13,-79,112,64,102}, 150))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-26,-92,113,87,45,65,-48,-13,-33,-92,-36,-5,-100,-54,88,119,16,109,20,-76,-65,-79,-42,37,78,107,83,-21,-116,-24,72,103,0,80,4,-91,-118,-95,-57,-14,126,27,67,27,-67,-76,-72,-47,38,85,115,120,-14,-105,-30}, 136), com.pp.gossiphub.Guard.d(new byte[]{-4,-107,-37,91,76,44,24,-74,-27,-72,-110,107,17,118,79,-35,-35,-87,-114,110,9,11,8,-24,-47,-74,-116,110}, 189)))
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{31,-29,-56,-95,-116,124,79,47,17}, 109).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,104,86,59,28,-13,-63,-6,-101,123,69}, 158).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-7,-47,-71,-104,101,86,38,6,-5,-62,-75,-99}, 154).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{33,14,-19,-79,-20,-68,-123,92,91,52,17,-7,-47,-5,-73,123,83,62,3,-52,-36,-72,-123,120,79,59}, 66).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{80,32,8,-32,-37,-95,-128,101,69,47,27}, 51).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-86,-56,104,93,48,22,-28,-46,-58,-86,-100,123,21,57,11,-31,-57,-94,-102,121,90,60,20,-30}, 137).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-2,-60,-94,-127,107,68}, 142).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-12,-39,-72,-38,99,91,63,94,-27,-49,-96}, 151).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-95,-106,98,69,46,14,27,-15,-54,-78}, 197).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-50,-87,-118,99,11,32,17,-29,-58,-81,-79,-102,114,75,53}, 45).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{-42,-95,-87,-101,117,83,55,30}, 161).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,45,5,-18,-121,-87,-98,107,11,51,15,-15}, 208).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{1,-13,-63,-59,-89,-100,117,86}, 98).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{68,41,8,-86,-60,-93,-116,101,49,93,47,29,-31,-61,-9,-103,126,91}, 39).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{-2,-56,-94,-116,127,64,38,1,-12,-54,-73,-105}, 142).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-122,36,89,45,9,-31,-48,-83,-115,44,71,50,48,13,-23,-110,-67,-101,117,84,121,18,-14}, 173).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{84,42,11,-3,-33,-82,-117,109,65,49,3,-9}, 48).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-116,46,123,91,56,12,-75,-55,-68,-103,57,82,60,2,-10,-64,-1,-108,104}, 163).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-3,-112,40,35,45,74,-92,-54,-17,-60,103,0,124,4,-91,-100,-95,-58,-49,126,26,91,27,-68,-119,120,-105,48,29,52,85,-83,-47,-9,-16,110,11,98}, 19), com.pp.gossiphub.Guard.d(new byte[]{10,14,-9,-65,-54,-78,-36,78,73,60}, 66))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-101,61,30,-10,-41,49,121,53,6,-4,-46,-72,-49,92,66,47,0,-17,-35,-24,-81,111,81,100,72,-94,-18,-80,-70,-112,61,108,58,20,-4,-44,-16,-42,-11,-110,-55,-110,55,14,47,72,-89,-52,-19,-40,105,15,64,-58,-27,-126,-44,-126,38,39,95,120,83,-4,-100,-35,-103,62,7,-10,21,-78,-96,-78,-41,58,79,104,93,44,123,26,73,104,1,106,5,-94,-99,-94,-57,44,127,24,111,-36,-5,-100,-61,-104,49,4,53,83,-108,18,-79,-42,9,78,107,84,-21,-116,-27,-120,32,33,-27,4,-91,-79,97,-128,-39,27,93,122,100,-6,-98,-45,90,118,19,108,19,-76,-114,-80,-55,23,77,107,102,-22,-113,-35,71,102,3,125,3,-92,-115,-96,-8,-7,125,25,127,-16}, 123) +
                        com.pp.gossiphub.Guard.d(new byte[]{104,0,110,-53,36,96,45,8,-18,-20,-98,61,90,-73,-38,-1,-58,-73,-28,-70,-105,120,87,37,3,-81,78,107,77,-21,-115,-60,-120,33,22,37,66,-87,-62,-25,-63,-97,56,3,60,93,-109,-39,-2,-33,-74,85,114,86,-14,-106,-41,-113,40,56,44,76,-115,9,-88,-63,42,69,99,100,-30,-121,-37,-65,-39,26,-100,59,92,-98,-40,-15,-20,117,19,94,18,-73,-85,-81,-56,51,76,109,68,-23,-114,-29,-122,34,47,-29,2,-89,-104,-33,-8,-1,124,29,76,25,-65,-70,-74,-45,59,83,116,79,48,-49,-24,-53,108,13,117,9,-81,-72,-90,-62,3,-125,-125,-111,112,115,71,125,-100,61,22,57,94,-87,22,25,27,-16,-39,-15,-90,110,66,56,9,-85,74,111,78,-25,-128,-6,-124,37,10,33,69,91,20}, 136) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,23,102,-64,45,11,24,30,-24,-49,-94,-63,37,-60,-27,-25,97,6,21,62,91,-86,-37,-4,-47,-72,87,112,83,-12,-107,-19,-111,55,48,46,74,-117,11,-86,-49,32,71,96,91,36,-61,-28,-9,96,56,57,61,90,-87,-38,-2,-1,119,16,82,-44,-13,-108,-60,-112,41,16,45,74,-110,-54,-18,-27,103,0,80,4,-92,-81,-95,-58,-56,126,27,99,27,-68,-99,120,-105,48,13,52,84,-97,-47,-10,-16,110,10,75,11,-84,-75,104,79,102,3,106,3,-91,-84,-96,-7,-47,125,26,101,26,-65,-83,-73,-47,24,84,117,74,49,-48,-24,-58,109,11,96,10,-82,-114,110,70,101,2,69,2,-89,-120,-33,-8,-49,124,29,79,-39,-8,-111,-61,-107,50,3,50,86,-111,-49,-24,-59,-83}, 145),
                        com.pp.gossiphub.Guard.d(new byte[]{-68,-126,-21,-66,104,88,103,65,-55,-59,-74,-116,98,72,31,12,18,-1,-48,-65,-115,56,127,63,1,-76,-104,-14,-66,96,74,32,77,-36,-54,-92,-116,100,0,102,-121,4,55,-30,-111,97,113,91,49,92,-6,-49,-83,-105,58,69,44,26,-16,-63,-15,-121,102,90,37,76,-1,-62,-84,-56,96,71,40,1,-83,-88}, 141) +
                        com.pp.gossiphub.Guard.d(new byte[]{84,-85,-124,-109,-117,98,75,31,29,18,-11,-43,-87,-39,119,69,118,39,-5,-48,-71,-108,100,92,110,11,-2,-60,-89,-55,108,85,41,21,-32,-52,-75,-113,44,63,91,51,8,-2,-56,-7,-114,118,90,32,17,-77,-45,-65,-108,47,90,44,28,-85,-21,-71,-104,107,95,101,11,-15,-126,-115,-113,-100,117,29,10,26,-10,-52,-67,-39,28}, 102) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,-18,-1,-83,120,80,62,25,-19,-104,-16,-91,97,85,52,23,-74,-112,-90,-128,45,72,57,5,-7,-52,-88,-111,107,4,55,13,-95,-62,-58,-82,-100,111,72,122,10,-20,-42,-79,-112,103,19,49,29,-11,-50,-96,-127,117,11,98,28,-8,-121,-78,-118,36,78,35,25,-96,-45,-56,-13,-36,41,15,105,81,-74}, 161)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{69,99,68,44,1,103,19,31,-24,-46,-72,-110,57,123,63,23,-6,-57,-13,-79,99,69,38,29,-24,-34,-21,-63,41,103,55,3,-21,-124,-109,-125,111,69,83,121,93,124,29,64,25,-66,-119,-74,-45,62,83,116,67,-16,-120,-55,77,108,13,93,9,-81,-96,-90,-61,42,67,101,102,-32,-71,-114,125,-100,61,41,57,94,-67,-42,-13,-60,-77,-30,-127,-48,-17,-120,-31,-116,45,20,41,78,-85,-58,-29,-42,-93,66,103,122,31,-72,-113,-68,-36,29,-103,56,81,-112,-43,-14,-53,114,23,124,15,-87,-86,108,-117,44,58,-24,7,-96,-96,-92,-59,29,65,103,84,-45,-3,-102,-29,-102,63,7,55,80,-116,-44,-12,-1,113,22,90,-50,-19,-118,-14,-118,47,4,39,65,-126,-60,-26,-58,-117}, 165) +
                        com.pp.gossiphub.Guard.d(new byte[]{-68,-36,50,-105,-8,-76,121,92,58,0,-78,-98,-16,-87,123,72,32,75,-91,-119,-118,-120,105,86,48,67,98,7,108,63,89,-102,-36,-3,-31,121,31,80,-42,-11,-110,-44,-110,55,42,47,73,-128,-52,-19,-15,105,14,121,6,-93,-118,-93,-60,37,64,24,85,-35,-4,-99,-30,-103,62,53,54,83,-126,-45,-11,-4,112,9,97,13,-86,-107,106,-119,46,21,38,67,-69,-61,-28,-9,96,56,57,-3,-67,107,74,53,1,-73,86,115,113,-13,-108,-12,-112,41,2,45,74,-75,10,110,42,-24,-55,-74,-112,35,99,45,12,88,-66,93,122,93,-6,-97,-25,-105,48,29,52,86,-74,59}, 92) +
                        com.pp.gossiphub.Guard.d(new byte[]{68,100,75,47,0,24,18,24,-22,-34,-74,-34,56,-41,-16,-16,116,21,120,17,-74,-103,-82,-53,36,-117,42,79,-82,-57,-32,-38,100,4,93,1,-89,-104,30,-67,-38,41,90,126,127,-9,-112,-8,-108,52,53,49,86,-67,14,-83,-54,13,74,111,64,-25,-128,-9,-124,37,55,-31,0,89,-117,-35,-6,-53,122,30,89,23,-80,-99,116,-109,52,62,48,73,-94,-51,-22,-23,-86,-114,-119,-110,114,74,105,39,-16,-56,-74,-70,-39,61,-36,-3,-42,121,31,90,22,-77,-101,-77,-44,61,80,105,87,-19,-118,-11,-118,47,24,-25,6,-93,-79,-93,-60,49,64,24,95,29,-70,-109,123}, 164),
                        com.pp.gossiphub.Guard.d(new byte[]{76,-78,-101,-114,-104,104,23,113,57,-11,-58,-68,-110,120,15,13,5,-19,-60,-71,-55,75,85,51,12,-9,-58,-80,-63,43,63,113,45,25,-11,-102,-119,-103,121,83,57,83,-77,80,81,100,47,79,56,24,-28,-121,-70,-111,105,69,54,68,-30,-41,-75,-113,-110,127,73,53,24,-5,-43,-76,-114,56,63}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{104,87,-72,-25,-65,-106,127,19,17,30,-7,-63,-67,-51,35,11,12,28,-19,-53,-26,-54,36,97,45,14,-13,-21,-98,-76,-110,59,94,43,23,-25,-46,-70,-125,125,18,48,30,-21,-114,-71,-115,123,10,8,24,-9,-54,-68,-60,108,80,97,34,16,-15,-50,-88,-37,91,85,52,89,-100}, 90) +
                        com.pp.gossiphub.Guard.d(new byte[]{-28,-40,53,97,32,23,-79,-105,-125,-117,123,73,39,77,-87,-50,-88,-108,37,104,38,20,-28,-52,-97,-100,-124,108,90,41,10,-72,-97,-101,-108,108,19,30,7,-66,-113,-1,-35,60,2,106,79,-88,-45,-87,-126,99,79,39,65,-63,-22,-54,-78,-47,95,72,48,14,-14,-105}, 215)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-68,-36,61,-105,-8,-48,90,84,33,29,-15,-39,-16,-84,124,84,60,31,-27,-119,-123,-114,104,64,54,67,-42,-40,-93,-80,-111,115,28,112,90,-42,-56,-78,-104,53,100,50,28,-12,-36,-24,-50,-19,-118,-47,-118,47,22,39,64,-81,-60,-27,-48,97,7,56,-2,29,-70,-84,-70,-34,31,87,112,91,-12,-108,-43,-111,54,31,-18,13,-86,-72,-86,-49,34,71,96,85,36,-61,-28,-51,96,57,0,61,90,-73,-38,-1,-54,-73,86,115,114,-13,-108,-23,-112,41,2,45,75,-116,10,-87,-50,20,-122,37,66,-122,-62,-25,-1,-97,57,54,-15,27,-68,-127,-72,-47,41,85,114,106,-14,-106,-35,-113,40,56,-20,11,-84,-112,-88,-63,42,69,99,100,-30,-124,-28,85}, 92) +
                        com.pp.gossiphub.Guard.d(new byte[]{64,24,118,-45,60,120,53,16,-10,-60,-10,-38,52,96,39,3,-9,-54,-18,-62,44,108,47,4,-5,-121,38,67,-88,-61,-27,-26,96,57,37,61,91,-100,26,-71,-34,16,86,115,110,-13,-107,-36,-112,41,53,45,74,-75,-54,-17,-58,103,0,97,4,-92,-87,97,-128,-39,38,93,122,121,-6,-97,-50,-105,49,56,52,85,-67,-47,-10,-47,-82,77,106,77,-22,-113,-9,-121,33,58,36,68,-123,1,1,47,14,-15,-59,-5,26,-65,-108,-73,-48,43,-108,-97,-99,114,91,111,56,-20,-64,-66,-113,41,-56,-31,-64,101,2,124,2,-89,-120,-33,-5,-39,-106}, 160) +
                        com.pp.gossiphub.Guard.d(new byte[]{-47,-9,-58,-96,-115,-21,-89,111,95,45,11,-95,-123,36,69,-92,-63,-26,-32,-98,58,35,59,93,-98,24,-73,-48,39,84,116,117,-15,-106,-30,-114,42,43,43,76,-69,8,-89,-64,3,68,101,74,-31,-122,-115,-66,-37,9,-101,-14,25,-66,-103,-74,-46,25,83,116,94,-16,-119,-16,-115,42,62,42,78,-123,-57,-32,-35,-92,67,101,73,-32,-72,-104,-67,-37,61,-109,-7,24,-79,-91,117,83,-46,-57,-91,-97,34,122,44,28,-84,-118,41,78,-65,-58,-30,-23,99,4,107,0,89,-95,-35,-6,-38,-70,89,126,98,-10,-109,-4,-109,53,60,48,73,-111,-51,-21,-26,106,15,120,7,-95,-82,-92,-59,48,-127,32,121,107,-3,-102,-21,-102,62,57,55,80,-67,21}, 49),
                        com.pp.gossiphub.Guard.d(new byte[]{100,90,-77,-26,-80,-128,47,9,1,13,-2,-60,-86,-128,39,101,55,29,-13,-42,-82,-64,-78,119,83,57,9,-70,-19,-95,-108,121,90,58,83,-71,-111,-97,-97,107,67,108,59,-21,-57,-83,-117,33,5,48,12,-94,-64,-75,-85,-111,48,95,52,20,-9,-35,-76,-126,59,62}, 85) +
                        com.pp.gossiphub.Guard.d(new byte[]{22,109,66,-47,-55,-36,-75,-35,95,84,51,23,-21,-105,-7,-43,71,70,32,22,-11,-113,-31,-51,75,78,39,26,-88,-50,-88,-59,96,81,45,17,-28,-16,-55,-77,-36,122,84,61,88,-29,-41,-91,-44,82,66,33,28,-10,-114,-94,-98,43,102,38,11,-20,-122,-109,-123,111,87,36,78,117}, 36) +
                        com.pp.gossiphub.Guard.d(new byte[]{77,-77,-100,-114,-119,124,24,112,58,-16,-62,-74,-98,54,16,41,1,-1,-116,-121,-113,127,77,43,70,-57,-35,-77,-125,114,83,31,118,48,-3,-61,-6,-75,110,25,118,71,-92,-125,-5,-47,54,15,29,29,-23,-50,-82,-55,91,66,42,0,-25,-41,-83,-109,33}, 126)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-51,-89,-120,-32,-86,100,81,45,1,-23,-128,-17,-73,-109,60,113,59,20,-72,-100,-10,-70,100,86,60,81,-64,-50,-96,-120,96,12,106,-119,46,61,38,67,-70,-61,-28,-53,96,57,12,61,91,-100,26,-71,-34,0,86,114,115,-13,-108,-1,-112,40,41,45,74,-69,10,-87,-50,20,70,99,78,-29,-124,-15,64,-97,56,17,60,93,-92,-39,-2,-37,118,19,102,-45,-14,-105,-42,-113,40,21,44,77,-90,-55,-17,-32,-90,69,98,112,34,-63,-26,-38,-98,59,35,59,93,-110,21,-73,-48,45,84,117,77,-15,-106,-42,-114,42,33,43,76,-100,8,-89,-64,60,68,101,78,-31,-121,-72,-66,-40,56,-79}, 44) +
                        com.pp.gossiphub.Guard.d(new byte[]{99,5,105,-50,-33,93,82,53,21,-23,-103,-9,-41,70,92,58,0,-78,-98,-16,-83,97,66,63,31,-17,-37,-69,-57,-26,-125,-24,-125,37,38,32,121,101,-3,-101,-36,90,121,30,80,22,-77,-82,-77,-43,28,80,105,117,-19,-118,-11,-118,47,6,39,64,-95,-60,-28,-23,-95,64,25,102,29,-70,-71,-70,-33,14,87,113,120,-12,-107,-3,-111,54,17,-18,13,-86,-115,-86,-49,55,71,97,122,-28,-124,-59,65,-63,-17,-50,-79,-123,59,-38,-1,-44,119,16,107,-44,95,93,50,27,-81,-8,-84,-128,126,79,105,-120,33,0,37,66,-68,-62,-25,-56,-97,59,25,-42}, 131) +
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-6,92,-79,-105,-100,-102,108,75,46,77,-87,72,97,64,-27,-126,-4,-126,38,63,95,121,122,60,-37,-4,-63,120,16,91,21,-78,-84,-78,-42,23,79,104,113,44,-53,-20,-17,104,1,110,5,-94,-111,-94,-57,21,-65,-106,61,90,-75,-38,-2,-11,119,16,122,20,-75,-116,-79,-42,26,78,106,97,-21,-116,-15,72,103,1,109,4,-92,-119,-95,-57,-39,-73,-99,60,93,-119,25,127,54,-29,-63,-69,-34,70,80,32,72,-82,77,106,83,-22,-114,-59,-121,32,15,36,69,-67,-63,-26,-2,94,125,26,78,26,-65,-112,-73,-47,24,84,117,109,-15,-105,-62,-114,43,28,43,77,-126,-56,-31,-44,-91,68,101,119,-31,-122,-113,-66,-38,29,91,124,81,57}, 21),
                        com.pp.gossiphub.Guard.d(new byte[]{-107,-19,-62,85,65,79,126,90,-48,-38,-81,-105,123,95,118,37,-3,-35,-14,-69,113,66,110,70,-84,-28,-70,-116,102,7,22,4,-22,-58,-82,-58,32,107,81,125,29,-18,-50,-74,-43,116,89,59,26,-10,-47,-91,-34,5}, 164) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,76,-95,-16,-42,-67,-106,60,120,53,16,-10,-60,-10,-38,52,99,59,31,-29,-113,-31,-51,78,68,37,26,-4,-62,-76,-106,36,74,44,65,-28,-19,-47,-83,-104,116,77,55,88,-10,-40,-79,-44,103,83,33,80,-50,-34,-67,-128,114,10,38,26,-89,-22,-86,-121,104,2,23,1,19,-21,-40,-14,-15}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-95,-97,-16,-70,125,72,108,76,-39,-35,-87,-128,99,2,100,5,-19,-45,-32,-116,-118,124,91,62,90,-37,-63,-89,-105,102,71,115,90,-36,-47,-73,-50,65,90,101,74,-69,-99,-9,-49,37,2,99,35,-12,-44,-48,-13,-87,125,75,122,42,-24,-46,-77,-111,53}, 146)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{51,85,-74,30,111,73,-63,-51,-66,-124,106,64,103,34,-9,-59,-92,-115,111,0,123,49,10,-14,-101,-15,-39,87,71,51,27,-76,-29,-77,-97,117,67,105,77,108,13,80,9,-82,-103,-90,-61,46,67,100,83,-32,-72,-71,125,-100,61,45,57,95,-112,-42,-13,-38,115,21,86,16,-87,-98,109,-116,45,57,41,78,-83,-58,-29,-44,-93,66,103,76,31,-72,-125,-68,-35,54,89,126,69,54,-43,-14,-11,114,23,104,15,-88,-127,-84,-52,13,-119,40,65,-107,5,-92,-59,7,65,102,64,30,-70,-73,118,-102,63,0,55,80,-86,-44,-11,-21,113,23,66,14,-85,-71,107,-118,47,17,39,64,-87,-60,-28,-27,97,5,27,-44}, 211) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,13,97,-58,39,101,42,13,-19,-47,-31,-49,-33,77,73,61,22,-13,-41,-71,-41,57,21,19,22,-1,-62,-16,15,-88,-127,-84,-52,13,73,110,124,-26,-126,-61,67,98,7,71,63,88,-121,-36,-4,-9,121,30,76,22,-77,-118,-77,-44,63,80,105,74,-19,-117,-64,74,105,14,127,6,-93,-90,-93,-60,23,64,24,83,29,-70,-108,-70,-33,38,-105,54,83,-78,-45,-12,-50,112,8,81,13,-85,-84,106,40,-8,-41,-86,-100,36,-61,-28,-51,96,57,0,-3,-80,116,89,50,88,-63,-41,-71,-127,118,18,-79,-42,41,78,107,83,-21,-116,-31,-120,34,2,-49}, 139) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,104,71,35,12,108,57,-3,-55,-96,-125,34,4,-93,-60,39,64,25,97,29,-69,-92,-70,-34,31,-105,54,83,-84,-45,-11,-4,112,9,81,13,-85,-84,-86,-49,20,-121,38,67,-126,-61,-28,-55,96,57,12,61,90,-114,26,113,-104,49,24,53,83,-98,-46,-9,-33,111,8,115,12,-83,-65,-87,-49,10,70,99,92,35,-62,-26,-56,-97,57,22,60,92,-68,16,120,-105,48,38,-12,-44,83,68,36,0,-93,-7,-83,-101,45,9,-88,-63,62,69,99,110,-30,-121,-22,-65,-40,34,92,125,91,57,-40,-15,-29,117,18,123,18,-74,-67,-81,-56,18,76,108,103,-23,-114,-9,-122,34,47,35,68,-77,0,-33,-8,-24,124,29,106,25,-65,-74,-74,-45,60,-110}, 176),
                        com.pp.gossiphub.Guard.d(new byte[]{-73,-117,-28,-73,99,81,96,120,50,-4,-55,-75,-103,113,24,19,4,-12,-45,-68,-100,49,116,32,25,-29,-116,-32,-54,70,88,34,8,-91,-12,-94,-116,100,76,24,126,9,-13,-101,-69,-116,108,88,123,22,-5,-35,-68,-108,115,91,96,103}, 134) +
                        com.pp.gossiphub.Guard.d(new byte[]{13,112,93,-52,-46,-71,-110,56,116,57,28,-6,-64,-14,-34,48,124,58,12,-31,-62,-92,-120,40,8,102,34,-31,-50,-79,-63,105,113,30,57,14,-12,-54,-67,-105,96,88,117,21,-3,-42,-15,-124,110,94,109,45,-5,-38,-91,-111,39,73,55,68,-49,-51,-94,-117,-33,72,92,48,14,-1,-105,-46}, 63) +
                        com.pp.gossiphub.Guard.d(new byte[]{-6,-58,39,115,54,1,-93,-123,-110,-108,-98,121,88,123,91,-4,-42,-86,-41,69,65,53,20,-9,-111,-110,-106,126,76,63,24,-86,-127,-123,-122,126,5,8,21,-84,-127,-14,-22,-50,52,28,125,90,-40,-51,-93,-103,56,96,50,2,-79,-29,-65,-117,104,72,106}, 201)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-57,81,-66,-102,-112,-102,111,87,59,31,-74,-30,-75,-123,119,89,63,3,-22,-105,-128,-118,121,93,104,52,-14,-60,-86,-121,34,10,96,16,14,-8,-46,-5,-86,120,86,50,26,-78,-108,51,84,-117,-48,-23,-48,109,10,97,10,-81,-102,-89,-63,2,-124,35,68,-106,-64,-104,-39,-99,58,21,58,94,-97,-41,-16,-59,-76,83,116,98,-16,-119,-28,-115,42,27,-22,9,-82,-117,-90,-61,58,67,100,77,-32,-71,-116,125,-100,61,60,57,94,-81,-42,-13,-40,115,21,86,-48,-17,-120,-34,76,107,12,76,8,-95,-71,-91,-61,8,-113,33,70,71,-2,-101,-29,-101,60,32,56,80,-101,-43,-14,-26,-78,81,118,86,-18,-117,-32,-117,45,46,40,66,-94,47}, 34) +
                        com.pp.gossiphub.Guard.d(new byte[]{106,14,96,-55,38,102,43,10,-20,-46,-32,-16,-34,88,82,62,8,-2,-63,-9,-39,53,115,54,31,-30,-112,47,72,-95,-52,-20,-19,105,14,92,6,-94,-93,99,-126,39,39,95,120,103,-4,-100,-41,-103,62,44,54,83,-86,-45,-12,-33,112,9,106,13,-85,-96,106,-119,46,31,38,67,-122,-61,-28,-9,96,56,51,61,90,-76,-38,-1,-58,-73,86,115,82,-13,-108,-18,-112,40,49,45,75,-116,10,8,24,-9,-54,-68,-60,-29,-124,-19,-128,-39,32,-99,-112,-108,121,82,120,33,-9,-39,-95,-106,50,-47,-10,-55,110,11,115,11,-84,-127,-88,-62,34,-81}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-51,-83,-126,-26,-73,-98,104,88,123,91,122,31,126,23,-80,-118,-76,-44,13,81,119,104,46,-51,-22,-8,106,14,87,7,-95,-94,-92,-59,47,-127,32,121,120,-3,-102,-13,-102,63,10,55,80,-128,20,123,-110,55,30,47,73,-128,-52,-19,-59,105,14,121,6,-93,-79,-93,-59,12,64,25,102,-35,-4,-100,-14,-103,63,28,54,82,-78,26,114,-111,54,60,-18,-54,77,94,62,6,-91,-13,-89,-107,35,3,-94,-57,56,127,25,80,28,-67,-112,-71,-34,40,86,115,85,51,-46,-9,-27,111,8,101,12,-84,-89,-87,-50,24,70,98,105,-29,-124,-15,-128,-40,21,93,122,73,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38,-116}, 38),
                        com.pp.gossiphub.Guard.d(new byte[]{64,-66,-113,-102,-116,124,11,109,37,-23,-46,-88,-122,108,3,21,0,-10,-6,-42,-78,-112,127,0,21,25,-28,-62,-11,-89,103,83,63,20,-81,-123,-19,-93,123,79,39,72,-41,-57,-85,-127,111,5,97,20,16,-66,-36,-87,-113,117,20,59,24,-8,-37,-79,-112,102,31,90}, 113) +
                        com.pp.gossiphub.Guard.d(new byte[]{-26,-35,50,97,57,12,-27,-115,-113,-124,99,71,59,71,-87,-123,-127,-115,103,83,39,38,94,-78,-100,-100,-97,116,75,119,31,-5,-108,-73,-128,126,64,43,1,-6,-62,-21,-117,103,76,103,18,-28,-44,-29,-93,113,80,83,39,93,-13,-55,-6,-75,119,84,61,85,-62,-46,-66,-124,117,1,68}, 212) +
                        com.pp.gossiphub.Guard.d(new byte[]{-104,-28,-55,93,84,35,69,-93,-12,-93,-105,101,56,30,59,19,-23,-102,-114,-103,97,83,117,54,-22,-62,-80,-125,124,14,101,33,-22,-46,-23,-92,113,8,101,86,-74,-110,-24,-64,-39,62,124,41,15,-11,-108,-116,-106,102,21,7,3,-9,-44,-76,-50}, 171)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-54,-94,-117,-19,-91,105,82,40,6,-20,-125,-127,-109,97,101,71,125,61,-14,-41,-7,-45,55,121,37,17,-3,-110,-127,-111,97,75,33,75,-85,74,111,114,-25,-128,-5,-124,37,8,33,70,77,-2,-102,-37,91,122,31,79,23,-79,-78,-76,-43,60,81,119,104,-18,-117,-4,75,106,15,91,7,-96,-113,-92,-59,50,-127,32,121,82,-3,-102,-27,-102,63,20,55,80,-89,20,-77,-44,23,80,105,86,-19,-118,-25,-118,46,47,-25,6,-93,-73,99,-126,39,37,95,120,98,-4,-100,-47,84,120,17,110,21,-78,-116,-78,-41,9,79,105,96,-20,-115,-33,73,104,1,127,5,-94,-113,-94,-58,7,127,27,121,-10}, 47) +
                        com.pp.gossiphub.Guard.d(new byte[]{-89,-63,45,-118,-29,-95,110,73,81,45,93,-77,-101,-101,-108,117,88,118,90,-76,-12,-73,-100,99,15,-82,-53,32,75,109,110,-24,-127,-35,-123,35,36,-30,1,-90,-104,-34,-5,-26,123,29,84,24,-79,-83,-75,-46,45,82,119,94,-17,-120,-23,-116,44,33,-23,8,-95,-98,-91,-62,1,66,103,118,31,-71,-80,-68,-35,53,89,126,73,54,-43,-14,-43,114,23,111,15,-87,-78,-84,-52,13,-119,-119,-105,118,73,61,67,98,7,108,63,88,-93,28,23,21,-6,-45,-9,-96,116,88,38,23,-79,80,105,72,-19,-118,-12,-118,47,0,39,67,-95,46}, 71) +
                        com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-56,-82,-65,-103,-114,-120,122,93,60,95,-73,86,115,82,-13,-108,-18,-112,40,49,45,75,-116,10,-87,-50,63,70,98,105,-29,-124,-34,-128,-40,25,93,122,103,58,-39,-2,-15,118,19,124,19,-76,-125,-80,-55,27,-115,-28,11,-84,-121,-88,-64,11,69,98,76,-30,-121,-2,-65,-40,8,92,124,119,-7,-98,-17,86,117,19,123,18,-74,-101,-81,-55,43,-123,-21,10,-81,-69,103,65,-60,-47,-73,-115,44,116,94,46,90,-68,91,124,65,-8,-112,-37,-107,50,25,50,87,-81,-49,-24,-52,-84,75,108,124,-24,-127,-18,-123,35,46,34,71,-97,-1,-103,-48,-100,61,10,57,95,-100,-42,-13,-58,-77,82,119,101,-17,-120,-3,-116,44,43,41,78,-81,7}, 35),
                        com.pp.gossiphub.Guard.d(new byte[]{15,115,92,-49,-37,-87,-40,48,122,52,1,-3,-47,-71,-48,76,92,44,22,-14,-118,-120,-127,106,6,110,68,-52,-46,-92,-114,-33,78,92,50,30,-10,-98,-8,-125,121,21,53,6,-26,-34,-3,-116,97,67,34,14,-23,-35,-26,-19}, 62) +
                        com.pp.gossiphub.Guard.d(new byte[]{89,-92,-119,-104,-114,101,78,100,32,-19,-56,-82,-84,-34,50,28,26,23,-12,-41,-9,-39,53,115,54,31,-30,-112,-90,-128,45,72,57,5,-7,-52,-88,-111,107,4,34,12,-27,-128,-53,-65,-115,60,122,42,9,-12,-50,-10,-102,102,19,30,30,-13,-60,-18,-69,109,71,63,12,-90,-83}, 107) +
                        com.pp.gossiphub.Guard.d(new byte[]{-83,-109,-4,-82,105,92,120,80,-59,-63,-75,-108,119,22,112,9,-31,-33,-20,-72,126,72,47,2,-90,-25,-67,-109,99,82,51,127,86,-48,-35,-93,-38,85,78,121,86,-89,-127,-29,-37,49,22,111,47,-8,-40,-92,-57,93,73,55,70,-42,-44,-90,-121,101,1}, 158)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-49,-87,-122,-30,-88,98,87,47,3,23,-66,-19,-71,-107,125,76,49,25,-74,-13,-90,-100,97,69,112,41,-17,-63,-96,-53,33,9,7,23,-29,-53,-28,-77,99,79,37,51,89,-67,92,125,96,-7,-98,-23,-106,51,30,51,84,-93,-48,-24,-23,-83,76,109,125,-23,-113,-64,-122,35,10,35,69,-122,-64,-103,-18,93,124,29,73,25,-66,-99,-74,-45,36,-109,50,87,-68,-49,-24,-45,108,13,102,9,-82,-107,102,-123,34,37,34,71,-72,-1,-104,-15,-100,60,61,-7,24,-79,-91,117,-108,53,55,49,86,-112,-50,-22,-25,-90,74,111,80,-25,-128,-6,-124,37,59,33,71,114,-2,-101,-55,91,122,31,97,23,-80,-103,-76,-44,21,81,117,75,4}, 42) +
                        com.pp.gossiphub.Guard.d(new byte[]{-119,47,15,-24,-59,71,76,43,15,-13,-65,-111,-3,-71,117,95,43,31,-18,-106,-6,-44,84,87,60,3,-81,78,107,64,-21,-115,-50,-120,33,61,37,67,-124,2,-95,-58,-8,126,27,70,27,-67,-76,-72,-47,13,85,114,77,-14,-105,-2,-113,40,9,44,76,-127,9,-88,-63,62,69,98,97,-30,-121,-42,-65,-39,16,92,125,85,-7,-98,-23,86,117,18,117,18,-73,-113,-81,-55,18,76,108,109,41,105,55,22,-23,-35,-29,2,-89,-116,-33,-8,-61,-68,-9,-75,-102,115,23,0,20,-8,-58,-73,-47,-16,-119,-24,-115,42,20,42,79,-96,-57,-29,-63,-114}, 105) +
                        com.pp.gossiphub.Guard.d(new byte[]{73,111,78,40,5,99,48,-10,-64,-89,-70,-39,61,-36,-3,-36,121,30,104,22,-78,-85,-77,-43,22,-112,47,72,-75,-52,-20,-25,105,14,88,6,-94,-93,-93,-60,29,-128,95,120,123,-4,-99,-14,-103,62,5,54,83,-127,19,122,-111,54,1,46,74,-127,-53,-20,-58,104,1,120,5,-94,-74,-94,-58,13,127,24,101,-36,-5,-99,-15,-104,48,29,53,83,-75,27,113,-112,41,61,-19,-53,74,95,61,7,-86,-14,-92,-108,36,2,-95,-58,-57,126,26,81,27,-68,-109,-72,-47,41,85,114,82,50,-47,-10,-6,110,11,100,11,-83,-92,-88,-63,25,69,99,110,-30,-121,-16,-65,-39,22,92,125,72,57,-40,-15,-29,117,18,99,18,-74,-79,-81,-56,37,-115}, 169),
                        com.pp.gossiphub.Guard.d(new byte[]{75,-73,-104,-125,-105,101,20,116,62,-16,-59,-95,-115,101,12,27,15,-25,-49,-78,-113,107,4,5,16,-18,-45,-53,-2,-69,125,87,54,89,-77,-105,-103,-123,113,93,114,33,-15,-63,-85,-127,43,11,62,6,-88,-58,-77,-111,107,14,33,14,-18,-15,-37,-66,-120,53,48}, 122) +
                        com.pp.gossiphub.Guard.d(new byte[]{40,23,120,39,-1,-42,-65,-45,81,94,57,1,-3,-115,-29,-53,79,71,45,21,-31,-36,-28,-52,34,102,37,50,13,-67,-43,-75,-38,125,74,56,6,-15,-37,-92,-100,49,81,33,10,-83,-40,-86,-102,41,105,55,22,-23,-35,-29,-115,115,0,115,49,30,-9,-101,-116,-104,116,66,51,91,-98}, 26) +
                        com.pp.gossiphub.Guard.d(new byte[]{-31,-33,48,122,61,8,-84,-116,-103,-99,105,64,35,66,-92,-59,-83,-109,32,76,74,60,27,-2,-102,-101,-127,103,87,38,7,-77,-102,-100,-111,119,14,1,26,-91,-118,-5,-35,55,15,101,66,-93,-29,-76,-108,-112,51,105,61,11,-70,-22,-88,-110,115,81,117}, 210)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-51,-21,-52,-92,-119,-17,-85,103,80,42,0,-22,-127,-124,-70,-101,109,28,8,31,-8,-104,-109,-97,99,81,33,82,-70,-112,-128,-98,104,66,107,58,-24,-58,-94,-118,34,4,-93,-60,27,64,25,96,29,-70,-111,-70,-33,42,87,113,114,52,-45,-12,-26,112,8,73,13,-86,-123,-86,-50,15,71,96,85,36,-61,-28,-14,96,57,20,61,90,-85,26,-71,-34,59,86,115,74,-13,-108,-3,-112,41,28,-19,12,-83,-84,-87,-50,63,70,99,72,-29,-123,-58,64,-97,56,46,-4,27,-68,-68,-72,-47,9,85,115,120,63,-47,-10,-41,110,11,115,11,-84,-80,-88,-64,11,69,98,118,34,-63,-26,-26,-98,59,16,59,93,-98,-40,-14,-46,-97}, 45) +
                        com.pp.gossiphub.Guard.d(new byte[]{-124,36,10,-17,-64,-68,113,84,50,8,-70,-106,-8,-72,110,76,51,22,-4,-111,-1,-49,73,72,33,24,-86,73,110,75,-26,-126,-61,-125,36,58,32,120,121,61,-36,-3,-3,121,30,77,22,-78,-71,-77,-44,10,80,105,80,-19,-118,-27,-118,47,12,39,65,-114,4,-93,-60,57,64,25,92,29,-70,-83,-70,-34,21,87,112,90,-12,-107,-20,81,112,9,104,13,-86,-108,-86,-50,23,71,97,98,36,98,50,17,-20,-26,-98,61,90,-73,-38,-1,-58,-73,-6,-70,-105,120,18,7,17,-29,-37,-88,-52,-21,-116,-17,-120,33,25,37,66,-85,-62,-28,-60,117}, 100) +
                        com.pp.gossiphub.Guard.d(new byte[]{124,28,115,-41,56,16,5,1,-11,-44,-73,-42,48,-49,-24,-53,108,13,117,9,-81,-72,-90,-62,3,-125,34,71,-72,-1,-103,-48,-100,61,37,57,95,-112,-42,-13,-24,-77,82,119,118,-17,-120,-27,-116,45,24,41,78,-110,6,109,-124,37,12,33,71,114,-2,-101,-13,-101,60,7,56,81,-125,-43,-13,-2,114,23,104,-49,-18,-118,-28,-117,45,2,40,64,-96,12,100,-125,36,50,-32,-8,-65,104,72,52,87,-51,-39,-89,-47,53,-44,-11,-54,113,23,66,14,-85,-122,-85,-52,54,72,97,71,37,-60,-27,-9,97,6,23,62,90,-111,-37,-4,-26,120,16,91,21,-78,-125,-78,-42,27,79,104,95,44,-53,-20,-4,104,1,118,5,-93,-94,-94,-57,40,-66}, 156),
                        com.pp.gossiphub.Guard.d(new byte[]{-102,-28,-55,92,70,54,69,-93,-17,-93,-108,110,124,86,125,56,-2,-33,-87,-40,68,83,52,84,-41,-37,-89,-107,125,14,102,76,-60,-38,-84,-122,39,118,36,10,-26,-50,-26,-64,-117,113,29,61,14,-18,-42,-11,-108,121,91,58,22,-15,-59,-2,-27}, 171) +
                        com.pp.gossiphub.Guard.d(new byte[]{113,76,-95,-16,-42,-67,-106,60,120,53,16,-10,-60,-10,-38,52,124,42,8,-9,-54,-96,-51,35,11,13,12,-27,-44,-26,-116,106,3,38,19,-17,-17,-38,-78,-117,117,26,56,22,-13,-106,-95,-107,99,18,16,0,-1,-62,-76,-52,100,88,105,36,-24,-59,-82,-60,85,67,45,21,26,-80,-73}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-91,-101,-12,-90,97,84,112,72,-35,-39,-83,-116,111,14,104,1,-23,-41,-28,-80,118,64,39,58,94,-33,-59,-85,-101,106,75,119,94,-40,-43,-85,-46,93,70,97,78,-65,-103,-5,-61,41,14,103,39,-16,-48,-84,-49,85,65,79,126,46,-20,-34,-65,-99,57}, 150)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{92,124,93,55,24,112,58,-12,-63,-67,-111,121,16,8,1,-2,-33,-94,-102,41,96,38,20,-25,-53,-79,-62,42,0,112,46,24,-14,-101,-118,-104,118,82,58,82,-76,83,116,107,-16,-119,-16,-115,42,1,42,79,-70,-57,-31,-30,-92,67,100,118,-32,-72,-71,-67,-38,53,90,126,127,-9,-112,-27,84,115,20,66,16,-87,-124,-83,-54,59,-118,-103,-72,39,-58,-29,-42,99,5,74,0,89,-119,-35,-5,-16,-70,89,126,109,-10,-109,-26,-109,53,54,-16,15,-88,-85,-84,-51,50,73,110,75,-26,-126,-61,67,98,7,83,-1,30,-69,-71,-69,-36,6,88,112,125,56,-44,-11,-54,113,22,112,14,-85,-75,-85,-51,4,72,97,115,37,-60,-27,-37,97,6,19,62,90,-101,-37,-1,-35,-110}, 188) +
                        com.pp.gossiphub.Guard.d(new byte[]{98,6,104,-15,-34,-3,-102,-6,-102,62,53,55,80,-91,-44,-11,-40,113,22,110,14,-85,-110,-85,-52,0,72,97,78,37,-60,-27,-57,97,7,56,62,91,-119,-37,-3,-2,-72,-14,-72,-112,102,84,43,81,-65,-113,-115,-126,101,69,57,73,-89,-121,-127,-128,105,80,98,-127,38,51,94,122,123,-5,-100,-62,-104,48,49,-11,20,-75,-104,-79,-42,20,78,107,68,-21,-115,-60,-120,33,0,37,66,-83,-62,-25,-60,-97,57,54,-4,27,-68,-127,-72,-47,20,85,114,101,-14,-106,-35,-113,40,2,44,77,-76,9,-88,-63,52,69,98,92,-30,-121,-42,-65,-39,26,-100,-102,-118,105,84,46,86,117,18,127,18,-73,-114,111,34,-30,-49,-96,-54,95,73,43,19,-32,-124,35,68,-89,-64,-103,-31,-99,58,19,58,92,-68,61}, 130) +
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-55,81,-66,-102,-112,-98,108,92,52,80,-74,85,114,118,-14,-105,-6,-113,40,27,44,77,-94,-55,-17,-32,-90,69,98,81,-30,-122,-57,-65,-40,48,92,124,125,-7,-98,-27,86,117,18,127,18,-73,-114,-81,-56,10,76,109,64,-23,-114,-7,-122,35,28,-29,-54,-31,-122,-111,-66,-38,17,91,124,86,-8,-111,-24,-107,50,38,50,86,-99,-49,-24,-43,-84,75,109,65,-24,-128,-32,-123,35,5,-21,-63,-32,-71,-83,125,91,-38,-13,-7,-71,98,66,58,84,-61,-34,-80,-119,40,14,101,-116,45,18,41,78,-85,-58,-30,-27,99,4,93,-64,-66,87,29,19,53,-77,-103,56,81,-70,-43,-13,-2,114,23,127,15,-88,-127,-84,-51,51,73,110,89,-26,-125,-12,67,98,7,85,63,88,-83,-36,-4,-5,121,30,127,-41}, 34),
                        com.pp.gossiphub.Guard.d(new byte[]{-82,-112,-3,-88,122,74,121,95,-37,-41,-96,-102,112,90,113,55,-32,-35,-66,-123,123,10,1,9,-11,-60,-86,-106,35,9,97,47,15,-5,-45,-4,-85,123,87,61,27,-79,-107,-96,-100,50,94,32,10,-32,-115,-83,-123,110,9,41,18,-14,-54,-23,-112,123,79,35,113,116}, 159) +
                        com.pp.gossiphub.Guard.d(new byte[]{-85,-106,-9,-90,124,87,56,82,-44,-34,-86,-100,106,85,107,69,-87,-21,-88,-113,107,87,99,77,-95,-25,-38,-77,-114,60,93,40,22,-11,-105,-78,-121,123,67,54,30,-25,-63,-18,-64,50,11,62,8,-8,-121,-121,-107,116,79,59,65,-17,-19,-98,-111,-109,120,81,121,46,-10,-38,-96,-111,61,56}, 153) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,-84,-127,-109,-70,-110,120,95,47,90,-66,-12,-78,-128,112,88,116,82,-9,-33,-67,-50,65,73,61,15,-27,-120,-123,-97,117,69,48,17,-95,-120,-14,-65,-123,60,119,44,87,-72,-123,-26,-59,61,19,116,81,-28,-50,-66,-51,43,106,3,73,-55,-46,-78,-118,36,115,46,0,-7,-72,-98,-69,-109,105,26,24,49,-73,-41,-96,-128,124,95,48,4,-26,-63,-93,-51}, 99)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-97,0,40,-6,25,-66,-79,-74,-45,60,83,116,67,-16,-119,-37,-115,42,10}, 125), com.pp.gossiphub.Guard.d(new byte[]{127,32,72,-38,76,118,27,57,-42,-1,-106,-74}, 157)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-33,108,13,95,9,-82,-122}, 47), com.pp.gossiphub.Guard.d(new byte[]{28,32,-51,-26,-119,-81}, 80))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{93,123,86,58,-39,-2,-47,118,19,107,19,-76,-103,112,71,-71,-115,-120,-118,115,90,97}, 189), com.pp.gossiphub.Guard.d(new byte[]{-128,-10,-79,117,74,33,81,-64,-61,-81,-125}, 183))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{38,66,-83,-61,-27,-57,-96,127,24,123,28,-67,-123,-71,-34,63,-106,-3,-57,35,18,21,17,-10,-35,-28}, 198), com.pp.gossiphub.Guard.d(new byte[]{-87,-119,-8,-77,119,76,39,83,-62,-35,-79,-127}, 154))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-20,-99,58,5,58,95,-97,-41,-16,-34,116,21,77,17,-74,-111,-82,-53,11,75,108,71,40,15,10,12,-30,-58,-74,-120,109,122,23}, 32), com.pp.gossiphub.Guard.d(new byte[]{46,-24,-58,-38,-86,-108,113,94,122,41,-12,-42,-72}, 98))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{37,14,-13,-20,-41,-83,-108,122,72,59,23,-27}, 66).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-12,-35,-91,-111,112,83,50,31,-12,-61,-31,-119,98,95,56,3,-7,-64,-90,-108,103,75,49}, 29).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{1,-28,-55,-90}, 102) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,11,91,125,126,-8,-111,-8,85,116,21,106,17,-74,-112,-82,-53,62,75,109,110,-24,-127,-45,-123,35,46,34,71,-97,63,-34,-5,-23,123,28,105,24,-79,-120,117,-108,53,26,49,87,-120,-50,-21,-21,-86}, 94), com.pp.gossiphub.Guard.d(new byte[]{105,41,69,-29,-62,-81,-124,32,108,91,49,25,-8,-50,-68,-100,54}, 39)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,108,19,-75,-74,-80,-55,35,-115,44,77,-70,-55,-18,-40,102,3,124,3,-91,-84,-96,-7,-31,125,27,80,26,-65,-120,119,-106,51,13,51,84,-117,-48,-24,-29,109,10,80,10,-82,-81,105,72,-85}, 150), com.pp.gossiphub.Guard.d(new byte[]{-16,-92,-109,-117,113,79,53,21,-3,-103,-65,-106,123,80,116,0,-13,-57,-75,-63,32,3}, 162))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-39,96,56,57,61,90,-74,26,-71,-34,59,86,114,121,-13,-108,-2,-112,41,16,45,74,-98,-54,-17,-18,103,0,111,-60,-29,-124,-8,-128,-39,4,93,123,118,-6,-97,-61,-105,49,50,-6,-35,60}, 35), com.pp.gossiphub.Guard.d(new byte[]{-121,-123,96,73,40,14,24,-66,-56,-84,-37,125,88,53,18,-74,-58,-75,-123,119,31,126,65}, 197)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{72,-11,-36,-73,-105,103,76,111,61,23,-13,-109,-88,-113}, 103), com.pp.gossiphub.Guard.d(new byte[]{57,70,45,0,-26,-44,-67,-64,118,79,37,5,-91,-38,-67}, 22), com.pp.gossiphub.Guard.d(new byte[]{89,-26,-42,-70,-100,62,67,58}, 118), com.pp.gossiphub.Guard.d(new byte[]{18,47,14,-75,-37,-79,-103,57,70,33}, 61),
                com.pp.gossiphub.Guard.d(new byte[]{-25,-111,99,75,32,12,-16,-114,-94,-74,-112,50,79,46}, 200), com.pp.gossiphub.Guard.d(new byte[]{16,58,28,-24,-38,-11,-104,124,85,121,30,-25,-58,-3,-109,121,65,97,30,-7}, 63), com.pp.gossiphub.Guard.d(new byte[]{102,12,-26,-46,-92,-53,98,70,35,79,30,-18,-110,-66,-110,116,22,43,2}, 73), com.pp.gossiphub.Guard.d(new byte[]{-96,-121}, 211)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{28,-5}, 111);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{96,71}, 19).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{51,95,59,13,-7,-104,-70,-102,119,82,62,94,-28,-62,-66,-62,124,91,21,5,-32,-41,-103,-106,101,85,39,62,-30,-2,-35,-74,-119,107,73,118}, 28) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-111,-71,-99,111,91,118,28,-10,-62,-76,-37}, 190) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{126,80,117,47,-77,-109,-15,-35,107,14,106}, 23) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-120,-18,-80,55,11,62,1,-19,-55,-26,-128,103,75,45,65,-89,-47,-15,-126,-66,90,121,18,45,-57,-111,-18,-44,118,74,56,4,-81,-98,-10,-52,109,67,67}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{-113,-85,93,105,24,34,-72,-125}, 203) + dDir + com.pp.gossiphub.Guard.d(new byte[]{14,66}, 41) +
                com.pp.gossiphub.Guard.d(new byte[]{99,119,87,-75,-103,-73,-46,51,20,11,47,-39,-19,-108,-82,43,8,26,70,-93,-126,-29,-90,64,116,126,1,57,-95,-100,-11,-99,121,67,55,90,-31,-64,-73,-125,63,31,97}, 56) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-27,-21}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{83,63,88,-52,-106,-12,-44,62,86,113,82,-85,-22,-116,-72,74,117,13,74,-89,-5,-2,-60,119,74,36,14,95,-5,-34,-76,-108,58,30,22,56,-55,-14,-107,-66,87,22,107,79,-21,-43,-91,-97,42,25,115,71,-32,-52,-50}, 58) +
                com.pp.gossiphub.Guard.d(new byte[]{-80,-99,47,72,34,30,-24,-49,-28,-101,115,73,53,68,-92}, 209) + pkg + com.pp.gossiphub.Guard.d(new byte[]{8,110,83,-93,-49,-81,-97,39,73,51,9,-24,-125,-16,-33,38,46,52}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{100,25,43,-77,-119,-28,-104,126,72,60,71,-85,-58,-28,-58,119,27,101,56,94,-65,-104,-97,-69,77,121,8,50,-73,-108,-31,-52,62,84,42,24,-94,-62,-66,-122,101,1,77}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{-111,-55,37,67,102,66}, 202) + bDir + com.pp.gossiphub.Guard.d(new byte[]{104,21,-19,-59,-79,-121,101,127,79,44,24,-6,-56,-3,-39,69,23,112,83,-76,-48,-94,-47,61,78,40,77,-85}, 71) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-72,-59,-67,-107,97,87,53,47,-1,-36,-88,-118,120,5,103,79,-89,-124,-31,-96,66,118,0,63,59,-79,-50,-76,-102,104,92,60,40,-26,-57,-79,-107,97,30,114,79,-68,-109,-29,-113,111,95,103,9,-13,-55,-88,-61,126,93,96,43,12,-24,-39,-47}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-116,-26,-114,41,15}, 141) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-128,-88,-124,96,78,57,78,-88,-6,-26,-61,34,3,33,17,-96,-78,-33,-69,-36,60}, 175) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-66,-42,-90,-126,104,95,100,68,-82,-120,-27,-62,65,101,23,35,-34,-28,-112,-72,-108,112,94,41,86,-70,-105,-28,-53,59,87,55,7,-65,-63,-69,-127,96,11,54,21,-88,-45,-76,-112,97,41}, 145) +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-100,-10,-108,57,26,115,35,-36,-16,-15,-46,76,16,105,72,-83,-49,-93,-123,126,70,103,75,-41,-124,-25,-73,72,100,31,124,89,-40,-6,-114,-72,71,115,121,6,-4,-46,-96,-108,116,112,62,31,-23,-51,-71,-53,40,5,98,33,-59,-9,-125,-66,68,48,88,52,16,-2,-55,-5,-40,37,8,122,16,-10,-60,-2,-98,122,66,33,76,-9,-42,-23,-100,117,83,32,110}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-45,-73,-106,124,23,97,66,-91,-109,-16,-43,84,110,26,44,-45,-17,-27,-102,96,70,52,0,-32,-4,-78,-109,101,121,77,127,92,-71,-98,-99,-71,67,119,10,48,-68,-44,-72,-100,106,93,111,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-64,-125,98,29,40,9,-17,-36,-46}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{30,-12,-42,-75,-99,56,1,96,69,-76,-111,-10,-75,81,123,15,50,-56,-124,-71,-127,105,85,35,1,-37,-45,-80,-124,102,108,28,114,86,-75,-62,-76,-108,55,4,107,91,-9,-41,-89,-33,97,91,33,0,-85,-42,-75,-56,115,84,48,1,-119}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{123,94,52,20,-70,-98,-118,-78,69,97,27,33,-41,-18,-97,-92,41,39}, 30)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-10,-112,-92,78,113,9,81,-84}, 178) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-16,-4}, 215) +
                com.pp.gossiphub.Guard.d(new byte[]{-115,-43,53,19,127,21,-80,-115,-22,-87,77,127,11,54,-52,-123,-26,-72,36,5,100,65,-60,-34,-22,-100,-93,95,7,126,87,-13,-41,-95,-107,60,71,34,21,-3,-127,-3,-61}, 214) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-85,-95}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{9,25,-66,-26,-4,-38,58,20,60,87,-76,-111,-112,-78,70,112,15,43,-84,-115,-111,-48,42,93,32,2,-24,-123,-95,-128,106,78,96,120,48,-46,-29,-100,-69,84,125,112,77,-75,-47,-85,-101,101,16,127,85,-83,-54,-94,-32}, 96) +
                com.pp.gossiphub.Guard.d(new byte[]{10,-6,-106,-8,-122,117,18,118}, 120) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-30,-60,37,4,97,13,20,-6,-44,-82,-37,55,73,120,80}, 197) + bDir + com.pp.gossiphub.Guard.d(new byte[]{14,51,55,31,-17,-39,-65,-91,105,74,50,16,-26,-109,-13,-43}, 33) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-81,-7,-41,-79,-103,104,29,83}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{73,17,125,11,-82,-113,-24,-81,75,125,9,56,-62,-118,-73,-117,99,83,37,59,33,-19,-50,-66,-100,106,26,119,43,-75,-110,-11,-46,114,64,111,67,-20,-54,-21,-56,45,108,6,50,-60,-5,-121,-51,114,72,94,44,24,-8,-28,-86,-117,125,81,37,90,-70,-111,-14,-42}, 18) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-105,-92,-98,116,70,54,22,-50,-64,-67,-117,107,95,100,77,-87,-102,-7,-55,97,65,53,77,-17,-43,-45,-78,-35,96,71,122,13,-22,-62,-77,-1}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-104,-6,-110,53,22,119,54,-48,-28,-114,-79,73,3,45,3,-27,-51,-76,-60,37,121,99,68,-89,-128,-36,-82,-35,49,90,60,89,-70,-109,-110,-76,64,114,13,53,-65,-55,-89,-127,105,88,101,71,-86,-121,-31}, 153) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-68,-44,-72,-100,106,93,98,75,-85,-104,-9,-57,99,67,51,75,-19,-41,-83,-116,-33,98,65,124,15,-24,-52,-67,-3}, 147) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-83,-123,99,11,109,43,-55,-28,-115,-80,84,124,13,42,-89,-107}, 175)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{120,23}, 85), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-23,-103,-72,51,8}, 172)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{11,41,-60,-19,-112,-76,92,109,10}, 73))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-103,56,81,-82,-43,-13,-12,114,23,125,-49,-18,-117,-32,-117,45,36,40,65,-87,-59,-30,-35,98,7,85,63,88,-101,-36,-3,-48,-71,88,113,78,-11,-110,-8,-110,55,2,-18}, 185), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{65,-13,-2,-56,-72,-36,121,91,58,19,-14,-46,-11,-127,99,19}, 97))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{15,57,-56,-18,-106,-86,82,105,26,63}, 93))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,86,-19,-117,-52,-118,47,5,-25,6,-93,-108,-93,-60,62,64,25,102,29,-69,-74,-70,-33,7,87,113,126,-12,-107,-30,81,112,9,118,13,-86,-128,-86,-49,58,-122,-26,5,-94,-84,-94,-57,22,127,24,117,-36,-5,-100,-50,-104,48,49,53,82,-67,18,-79,-42,28,78,107,70,-21,-115,-50,-120,33,14,-27,4,-91,-73,-95,-58,-49,126,26,93,27,-68,-111}, 176), com.pp.gossiphub.Guard.d(new byte[]{118,37,21,-25,-127,-78,-70,-115,105,83,41,31,-3,-103,-9,-70,116,65,61,17,-7,-112,-88,-113,96,73,107,4,-26,-33}, 37))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{4,38,-41,-27,-121,-90,79,118,18}, 74))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,63,56,81,-127,-43,-13,-12,-78,81,118,67,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-10,98,7,70,63,88,-73,28,-69,-36,49,88,113,73,-11,-110,-5,83}, 123), com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-62,99,65,92,53,8,-20,-101,-68,-106,109,89,50,85,-19,-42,-90,-47,-14,-81,-38,77,-8,-54,-70,-55,74,70,37,14,-15,-45,-30,-121,105,109,77,41}, 164))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-20,-114,-65,-72,95,112,25}, 162))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,19,67,101,102,-32,-71,-112,-67,-38,4,90,127,71,55,-42,-13,-13,115,20,121,16,-87,-106,-83,-53,6,74,111,119,-25,-128,-9,68,99,4,109,0,89,-96,29,-68,-35,21,89,126,98,-10,-109,-8,-109,52,15,48,73,-66,13,-84,-51,25,73,110,77,-26,-126,-61,-125,36,9,-32,63,88,-120,-36,-3,-54,121,30,105,-42,-11,-110,-5,-110,54,55,47,72,-118}, 70), com.pp.gossiphub.Guard.d(new byte[]{-61,-62,-81,-124,32,123,95,41,29,-69,-36,-74,-108,115,83,39,84,-3,-35,-91,-48,105,65,56,2,-17,-118,-31,-121,119,67,43,68,-28,-61,-84,-123,-33,113,83,63,30,-70,-33,-79,-123,101,65,125}, 132))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-61,114,22,81,15,-88,-78,108,-117,44,3,40,65,-72,-59,-30,-45,98,7,110,63,88,-94,-36,-3,-52,121,30,127,-42,-11,-110,-11,-110,55,15,47,72,-91,12,99}, 53) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-24,-74,-105,99,22,37,17,-31,-33,-72,-125,124,71,34,2,-85,-40,-84,-103,114,79,55,1,-25}, 186))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{95,-4,-41,-66,-104,110,71,102,10,-18,-56,-22,-105,118}, 112), com.pp.gossiphub.Guard.d(new byte[]{65,-2,-43,-72,-98,108,69,104,30,-25,-51,-83,-51,114,85}, 110), com.pp.gossiphub.Guard.d(new byte[]{-119,-74,-122,106,76,110,19,10}, 166), com.pp.gossiphub.Guard.d(new byte[]{-126,-65,-98,37,75,33,9,-87,-42,-79}, 173),
            com.pp.gossiphub.Guard.d(new byte[]{-106,-82,-110,120,81,59,1,-67,-45,-71,-127,33,94,57}, 185), com.pp.gossiphub.Guard.d(new byte[]{-116,-90,-128,116,126,17,60,24,-7,-107,-78,-117,98,25,55,29,-3,-99,-94,-123}, 163), com.pp.gossiphub.Guard.d(new byte[]{74,-32,-62,-74,-128,47,126,90,63,83,-6,-54,-10,-102,126,88,122,7,-26}, 101)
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
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{63,24,-27,-58,-67,-125,122,80,34,13,-31,-33}, 88)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,102,-24,-127,-63,69,100,5,93,1,-89,-98,-34,-5,-50,123,28,70,24,-79,-119,117,-108,53,30,49,87,-126,-50,-21,-61,107,12,101,8,-95,-97,-91,-62,61,66,103,80,-33,-2,-101,-55,-101,60,9,56,81,-78,-43,-13,-12,-78,-10,-65,-100,125,68,60,75,-62,-56,-70,-123,105,87,100,-125,36,19,32,121,64,-3,-102,-36,-102,63,0,55,81,-110,-44,-11,-38,113,23,66,14,-85,-108,107,-118,47,45,39,65,-120,-60,-27,-51,97,6,1,62,91,-119,-37,-3,-12,120,17,73,21,-78,-116,-78,-41,61,-113,46,75,-87,-53,-20,-41,104,1,83,5,-94,-121,-94,-58,7,-65,94,123,69,-5,-100,-11,-104,48,49}, 171), com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-82,-104,114,88,43,18,-74,-14,-69,-128,97,88,32,79,-58,-52,-66,-119,101,91,104,11,-17,-58,-95,-115,113,68,96,43,17,-67,-55,-75,-106,118,91,60,86,-41,-43,-67,-46,87,89,55}, 158))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,95,-14,-106,-35,-113,40,2,44,77,-76,-55,-18,-49,-90,69,98,72,-30,-121,-1,-65,-40,8,92,124,119,-7,-98,-17,86,117,18,64,-46,-15,-106,-18,-114,43,19,43,76,-92,-56,-31,-40,101,2,68,2,-89,-104,31,-66,-37,44,91,124,70,-8,-111,-18,-107,51,52,50,87,-113,15,102,63,-29,-60,-66,-64}, 181), com.pp.gossiphub.Guard.d(new byte[]{85,87,59,84,-43,-37,-87,-48,41,14,9,9,-3,-61,-86,-115,39,116,32,23,-26,-42,-31,-56,-83,113,82,40,82}, 23))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-33,-61,-92,-98,41,-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,79,25,-65,-70,-74,-45,44,83,117,118,-16,-119,-10,77,108,13,108,9,-82,-104,-90,-62,27,67,101,102,32,-1,-103,-6,92,123,28,76,24,-80,-69,-75,-46,33,82,119,79,-17,-120,-40,-116,44,45,41,78,-128,6,-91,-62,6,66,103,127,31,-71,-74,124,-101,60,9,56,81,-87,-43,-14,-53,114,22,87,15,-88,-78,108,-117,44,16,40,65,-86,-59,-29,-28,-72,-85}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{127,25,122,-46,59,-38,-1,-48,119,16,106,20,-75,-88,-79,-41,8,-114,-22,-93,123,79,39,72,-41,-54,-92,-99,35,101,32,13,26,-19,-99,-113,-98,110,77,49,25,-15,-58,-13,-45,-14,-105,-49,-113,40,18,44,77,-96,-55,-17,-32,-90,69,98,102,-30,-121,-33,-65,-39,22,-100,59,92,-95,-40,-15,-56,117,18,84,18,-73,-104,98,-114,43,43,43,76,-95,8,-89,-64,41,68,101,74,-31,-121,-78,-66,-37,59,-108,58,95,-80,-41,-16,-47,116,20,83,17,-74,-121,110,-115,42,55,42,79,-73,-57,-32,-53,100,4,69,1,-90,-104,-34,-5,-50,-69,90,127,94,-9,-112,-22,-108,53,26,49,85,-85,36}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{85,115,91,60,17,119,61,-21,-34,-87,-97,42,109,45,17,-17,-58,-95,-61,36,1,1,59,94,-44,-8,-5,-46,75,87,56,2,-68,-109,-13,18,-73,-86,-81,-56,51,76,109,64,-23,-113,-58,-122,35,12,-29,0,-127,-76,31,-66,-37,11,91,125,126,-8,-111,-8,85,116,21,115,17,-73,-88,-82,-53,19,75,108,87,36,7,7,1,-92,-22,-122,-63,-32,-71,-83,125,56,-2,-52,-80,-101,114,22,28,48,-77,82,119,117,-17,-120,-46,-116,44,33,-23,8,-95,-106,-91,-62,60,66,103,88,31,-71,-70,-68,-35,5,-103,56,81,-81,-43,-14,-33,114,22,87,15,-85,-119,70}, 181) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-58,41,-79,-98,61,90,-77,-38,-1,-36,119,17,84,20,-75,-102,113,-112,41,43,45,75,-122,-54,-17,-57,103,0,123,4,-91,-73,-95,-58,-63,126,27,85,27,-68,-111,-72,-48,27,85,114,108,-14,-106,-41,79,-55,-56,-95,-104,42,21,117,71,-78,-107,-12,-61,-30,-121,-45,127,59,-13,-39,-87,-99,96,24,107,75,-75,-121,-29,-62,49,-48,-23,-34,109,10,117,10,-81,-66,-89,-63,4,68,101,74,-31,-123,-101}, 66),
                com.pp.gossiphub.Guard.d(new byte[]{48,-18,-49,-53,-2,-80,115,95,63,89,122,55,66,-43,37,30,38,16,-32,-113,-81,-104,120,68,106,27,-19,-44,-93,-111,62,41}, 98) +
                com.pp.gossiphub.Guard.d(new byte[]{-98,-32,-51,88,74,58,73,-81,-24,-74,-128,106,3,18,13,-31,-26,-98,-102,-99,118,95,42,88,-60,-45,-95,-128,122,92,54,3,-88,-114,-84,-126,111,10,61,29,-11,-56,-27,-117,101,68,97,1,10,-22,-46,-15,-105,117,94,49,25,-74,-102,-12,-128,101,88,36,12,-26,-115,-83,-120,105,70,61,9,-14,-117,-50}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{-31,-36,49,100,46,30,-83,-117,-103,-113,122,77,51,70,-63,-63,-75,-117,98,69,31,120,93,-35,-33,-6,-80,92,23,126,39,-5,-36,-90,-40,55,15,44,8,-32,-60,-67,-55,124,72,102,18,-19,-45,-89,-63,100,126,74,60,80,-69,-5,-67,-40,94,114,117,82,-77,-10,-76,-122,102,77,40,76,-62,-18,-25,-30}, 211) +
                com.pp.gossiphub.Guard.d(new byte[]{0,124,81,-37,-54,-85,-99,44,108,47,4,-5,-121,-6,-40,36,23,114,81,-96,-71,-98,-104,-110,126,72,62,1,-73,-118,-24,-44,32,2,97,80,-26,-64,-19,-126,110,93,105,9,-28,-59,-86,-111,109,86,111}, 51)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,36,91,125,116,-8,-111,-55,-107,51,62,50,87,-65,-49,-24,-45,108,13,85,9,-82,-103,-90,-61,60,-103,-30,-77,111,112,74,125,-100,61,16,57,95,-102,-42,-13,-60,115,20,105,16,-88,-93,-83,-54,47,74,110,105,-25,-128,-31}, 94), com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-111,123,91,62,86,-85,-8,-90,-121,115,6,23,1,-30,-58,-72}, 178))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-30,-103,63,58,54,83,-117,-45,-11,-4,112,9,97,13,-86,-107,-86,-49,23,71,96,91,-28,-123,-6,91,-96,-51,-47,-78,-120,59,-38,-1,-46,119,16,107,20,-75,-95,-79,-41,16,78,107,82,43,-54,-17,-57,103,0,123,4,-92,-67,-95,-58,-41,126,27,99,-37,50,111,8,31,-7,-37,-79,-76,115,86,49,66,110,11,104,11,-83,-82,104,53,-23,-54,-80,-61,77,111,96,-65,-40,8,92,125,74,-7,-97,-42,-106,51,28,-6}, 28), com.pp.gossiphub.Guard.d(new byte[]{58,-4,-58,-78,-112,119,25,98,51,-17,-16,-54,-3,-114,126,75,44,17,-27,-45,-79,-44,59,87,63,17,-19,-62,-88,-52,89,69,38,28,-89,-49,-85,-60,85,114,41,15,17,-5,-6,-67,-100,123,16}, 105)));
        tvLog.setTextColor(hasRoot ? 0xFF0F172A : 0xFFDC2626);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{64,24,121,-45,60,107,54,24,-31,-105,-111,-108,121,86,33,81,112,9,118,13,-85,-84,-86,-49,23,71,96,90,-28,-123,-64,-127,38,39,-98,61,90,-115,-38,-2,-7,119,16,103,20,-76,-77,-79,-42,39}, 160), com.pp.gossiphub.Guard.d(new byte[]{120,70,-89,-23,-75,-127,109,2,17,12,30,-25,-99,-101,-102,119,92,43,87,-59,-48,-96,-121,123,95,55,28}, 73))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-50,-89,-120,97,73,33,77,-29,-49,-92,-83,-111,116,88,117,10,-11,-39,-82,-40,114,85,62,23,-30}, 45);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{110,92,63,16,-5,-34,-67,-51}, 30) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,-113,99,88,96,24,31,-16,-39,-88,-38,-7,-98,-3,-106,51,10,51,84,-126,-48,-24,-15,109,10,117,-54,-23,-114,-24,-122,35,26,35,69,-98,-64,-103,-10,-99,58,4}, 196), com.pp.gossiphub.Guard.d(new byte[]{-109,-114,96,89,31,25,28,-15,-34,-87,-39,121,71,38,85,-6,-36,-90,-47,118,64,59,3,-24}, 195)));
            }
        });

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-32,-50,-85,-124,-111,-121,114,69,75,126,57,-7,-51,-77,-102,125,23,112,85,-43,-41,-14,-72,84,15,102,63,-29,-60,-66,-64}, 40), com.pp.gossiphub.Guard.d(new byte[]{47,18,123,40,-4,-53,-78,-126,53,112,54,4,-8,-45,-86,-50,43,12,10,14,-87,-31,-125,-58,45,118,44,13,-11,-119}, 29))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> {
            if (!hasRoot) {
                tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,-26,-57,-77,-58,-27,-126,-58,-126,38,45,95,120,82,-4,-99,-28,-103,62,34,54,82,-103,-45,-12,-55,112,8,73,13,-86,-109,106,-119,46,13,38,67,-70,-61,-28,-14,96,56,33,61,90,-91,26,-71,-34,56,86,115,74,-13,-107,-50,-112,41,6,45,74,-76,11,105,62,-41,-50,-86,-118,102,101,32,7,30,-77,93,122,95,-6,-98,-33,87,-60,-38,-69,-121,50,-47,-10,-22,110,11,100,-53,-22,-113,-35,-121,32,21,36,68,-123,1,-96,-7,-46,125,27,86,26,-65,-105,-73,-48,57,84,117,75,-15,-106,-15,-114,43,28,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105,-66,-40,56}, 106), com.pp.gossiphub.Guard.d(new byte[]{13,17,-14,-56,-5,-101,122,91,50,5,-26,-108,-95,-105,96,69,38,28,-24,-56,-22,-54,76,70,38,4,-23,-63,-29,-80,110,79,75,126,20,-14,-101,-116,-87,112,88,56,16,-45,-46,-75,-112,62}, 95)));
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{36,-6,-37,-89,-46,-15,-106,-27,-114,42,33,43,76,-71,-56,-32,-7,101,3,72,2,-89,-68,-33,-8,-43,-67}, 118), com.pp.gossiphub.Guard.d(new byte[]{27,7,-24,-46,-27,-123,96,65,36,19,12,-66,-49,-71,-118,111,80,42,18,-14,-108}, 73))));
                return;
            }
            runIdentityResetTool(tvLog, btnRunReset);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,120,19,-76,-103,-80,-56,3,77,106,76,42,-55,-18,-14,102,3,116,3,-91,-96,-96,-7,-42}, 150), com.pp.gossiphub.Guard.d(new byte[]{-119,-123,103,84,35}, 202)));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,123,10,-81,-105,-89,-64,61,68,100,101,-31,-122,-96,126,-99,58,2,58,95,-126,-41,-15,-8,116,21,73,17,-73,-88,96,67,-94}, 141), com.pp.gossiphub.Guard.d(new byte[]{41,-1,-54,-67,-125,98,92,58,20,-78,-8,-108,-100,32,3,98}, 123)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{126,62,4,-25,-63,-87,-127,37,86,44,13,-11,-128,-36,-78,-104,125,85,47,9,-74,-103,-8}, 44));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{0,61,20,-1,-33,-81,-124,39,69,47,11,-85,-48,-73}, 47), com.pp.gossiphub.Guard.d(new byte[]{96,29,-12,-33,-65,-113,100,7,63,4,-20,-54,-20,-111,116}, 79), com.pp.gossiphub.Guard.d(new byte[]{-100,-95,-109,121,65,97,30,-7}, 179), com.pp.gossiphub.Guard.d(new byte[]{-80,-51,-88,-45,121,83,55,87,-28,-61}, 159),
                com.pp.gossiphub.Guard.d(new byte[]{2,58,14,-28,-51,-89,-107,41,71,45,13,-83,-46,-75}, 45), com.pp.gossiphub.Guard.d(new byte[]{4,46,8,-4,-58,-23,-124,96,65,109,10,-13,-22,-111,-65,-107,117,21,42,13}, 43), com.pp.gossiphub.Guard.d(new byte[]{56,82,52,0,-14,-99,-80,-108,109,1,44,28,-92,-56,-96,-122,40,85,48}, 23), com.pp.gossiphub.Guard.d(new byte[]{-18,-55}, 157)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{40,15}, 91);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{101,64}, 22).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,123,80,38,20,-9,-42,-79,-126,107,94,98,12,-27,-38,-69,-114,118,77,37,17,-32,-50,-78}, 154);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{116,64,-67,-42}, 81), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{25,35,-64,-101,-30}, 73) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{115,121}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-7,-116,-91,88,124,106,81}, 157) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{111,109}, 72) +
                com.pp.gossiphub.Guard.d(new byte[]{119,29,32,-55,-3,-111,-85,47,22}, 57) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-29,-23}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-51,106,68,56,10,-19,-118,-75,-111,107,83,98,67,-92,-49,-11,-102,-34,59,4,118,28,-14,-64,-6,-102,102,94,61,80,-67,-112,-21,-35,1}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-126,46,78,32,14,-21,-37,-24,-59,34,117,15,36,-96,-127,-2,-16,-102,120,74,116,20,-20,-44,-69,-42,39,10,117,67,-101}, 208) +
                com.pp.gossiphub.Guard.d(new byte[]{105,87,121,85,-27,-48,-11,-42,60,65,53,19,-18,-36,-87,-61,74,68,45,26,-24,-49,-95,-53,103,67,53,1,80,-70,-19,-105,-68,56,25,122,88,-27,-63,-69,-127,115,86,53,64,-21,-64,-71,-121,107,93,45,3,-87,-107,-21,-94,108,69,50,48,23,-7,-109,-65,-101,109,89,120,82,-59,-1,-108,-48,49,2,113,65,-23,-55,-67,-59,103,93,43,10,-113}, 27) +
                com.pp.gossiphub.Guard.d(new byte[]{12,-21,-49,-87,-59,35,120,13,42,-35,-65,-3,-79,-103,122,72,60,28,-73,-47,-76,-103,118,18,53,17,-5,-49,-19,-54,43,5,8,6,-29,-44,-86,-115,103,13,37,1,11,-1,-102,-42}, 105) +
                com.pp.gossiphub.Guard.d(new byte[]{-107,-73,77,105,29,35,-77,-118,-29,-113,107,93,41,72,-30,-60,-80,-126,45,66,47,50,80,-6,-45,-76,-99,117,93,121,23,-5,-48,-95,-99,120,84,97,9,-32,-33,-28,-103,97,73,53,3,-31,-5,-77,-112,100,70,76,113,28,-8,-46,-66,-90,107,82,34,1,-3,-35,-75,-126,62,87,35,1,-85,-95}, 212) +
                com.pp.gossiphub.Guard.d(new byte[]{-66,-112,53,111,115,95,-9,-112,-19,-54,76,104,20,50,-60,-28,-27,-58,88,31,99,22,-23,-59,-47,-44}, 215) +
                com.pp.gossiphub.Guard.d(new byte[]{95,-66,-50,-71,-97,58,20,49,87,-76,-58,-5,-81,58,95,49,2,-21,-112,-112,-55,107,77,33,3,-39,-50,-95,-102,94,3,27,1,64,-64,-106,-27,-90,48,99,9,74,-56,-98,-4,-82,32,20,1,43,-38,-13,-118,-82,38,10,103,68,-95,-27,-121,-67,89,109,115,124,93,-82,-123,-11,-99,125,65,121,27,-31,-33,-66,-47,108,83,110,25,-2,-34,-81,-29}, 127) +
                com.pp.gossiphub.Guard.d(new byte[]{67,-94,-64,-83,-1,-104,114,78,56,31,-76,-53,-93,-103,101,20,48,29,-4,-98,-88,-127,98,75,39,15,-89,-55,-87,-126,119,75,42,6,-81,-57,-46,-83,-35,34,20,62,28,-18,-104,-72,-128,120,95,114,67,-82,-119,-1,-25}, 99) +
                com.pp.gossiphub.Guard.d(new byte[]{82,-79,-43,-84,-122,98,12,105,49,-58,-29,-102,-58,87,75,55,3,-11,-59,-37,-2,-68,120,27,19,61,-72,-102,-24,-43,48,125,23,38,-49,-18,-118,-49,6}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{42,2,-2,-55,-63}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-121,-93,-122,108,76,98,70,-37,-42,-16,-101,-77,70,26,24,28,-73,-1,-111,-44,117,91,61,21,-81,-64,-94,-104,43,90,59,13,-12,-61,-85,-112,35,91,36,20,88,-108}, 136) +
                com.pp.gossiphub.Guard.d(new byte[]{-20,-64,-62}, 138) +
                com.pp.gossiphub.Guard.d(new byte[]{30,40,-64,-105,-19,-64,96,67,49,20,-15,-51,-79,-64,-115,113,19,62,14,-13,-43,-68,-39,96,80,38,0,-5,-34,-66,-63,125,73,39,75,-72,-105,-25,-125,99,83,107,13,-9,-51,-84,-10,-12}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{121,26,41,-50,-30,-8,-61,44,70,32,20,30,-79,-50,-91,-120,110,92,53,88,-29,-58,-79,-127,97,30,96,64,-3,-56,-72,-97,99,71,47,20,-39,-42,-73,-126,107,69,110,39,19,-15,-101,-47}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{15,-29,-124,-104,-62,44,70,31,124,89,-49,-24,-101,-80,92,21,118,40,-76,-107,-12,-47,119,93,43,29,-84,-122,-69,-55,42,87,39,6,-17,-62,-91,-124,61,67,28,121,44,-48,-3,-123,-38,53,22,119,80,-64,-31,-112,-71,75,12,109,94,-75,-123,-83,-115,113,9,43,17,-17,-50,-6,-64,-117,118,88,50,113}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-128,-52,-69,-103,60,22,51,89,-70,-104,-14,-91,95,116,125,2,-65,-39,-81,-127,121,78,119,53,-86,-4,-104,-71,38,126,104,61,-94,-80,-56,-68,-112,110,95,100,36,-75,-110,-101,-79,68,109,25,53,-41,-14,-17,-61,41,10,107,76,-44,-11,-124,-83,71,0,97,82,65,-79,-39,-71,-115,53,87,45,27,-6,-107,-88,-113,50,69,34,26,-21,-89}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{-119,-24,-126,101,77,43,67,-96,-6,-113,-108,-93,61,110,52,14,-8,-52,-78,-110,53,68,54,0,-68,-47,-65,-98,45,127,24,43,-64,-20,-25,-53,59,4,103,44,-60,-9,-32,-106,-72,68,25,80}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-66,-104,118,15,21,77,-95,-59,-22,-53,44,116,2,46,-90,-125,-97,-63,38,57,30,6,92,-71,-98,-118,-68,92,20,117,89,-1,-41,-15,-62,58,14,16,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-37,-33,106,85,57,21,-112}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{23,118,6,-15,-57,-90,-104,126,72,61,77,-4,-34,-66,-55,123,66,37,16,-10,-58,-30,-128,110,123,76,50,21,-1,-27,-80,-100,55,20,113,58,-42,-27,-114,-72,74,118,111,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-22}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{60,27,63,26,-16,-40,-10,-41,79,124,25,44,-80,-6,-66,-119,109,95,47,13,-88,-58,-88,-127,118,76,43,5,-33,-10,-38,-3,-47,37,26,125,54,-46,-31,-118,-68,86,106,115,122}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{68,44,44,27,-105}, 33) +
                com.pp.gossiphub.Guard.d(new byte[]{-124,-29,-121,98,72,80,126,90,-57,-14,-108,-65,87,106,118,58,-6,-109,-109,-97,116,93,33,4,-24,-117,-14,-62,36,7,35,11,-9,-42,-80,-124,32,79,82,60,5,-69,-3,-72,-107,114,69,117,29,-32,-110,-94,-103,104,64,40,8,-85,-59,-68,-100,39,82,42,11,-92,-88}, 164) +
                com.pp.gossiphub.Guard.d(new byte[]{52,24,-102}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-91,-68,-106,114,28,124,62,-42,-10,-110,-87,71,113,0,55,-59,-105,-59}, 192);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-80,-33}, 157), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{29,37,-60,-113,-12}, 88)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{82,68,39,27,-31,-120,-15}, 23)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{10,34,-62,-18,-107,-69,77,116,3,49}, 78));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{31,9,-8,-49,-67,-56,67,67,51,13,-32,-57,-31,-58,-33,95,89,124,50,-34,-103,-16,-91,121,90,32,90}, 77)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-125,-97,96,90,109,13,-24,-55,-84,-101,116,6,35,5,-22,-50,-92,-124,-33,54,90,46,26,-12,-51,-8,-92,67,21,36,22,-32,-36,-71,-100,125,68,35,5,-93}, 209) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-11,-100,61,30,57,95,-106,-42,-13,-36,-77,82,119,81,-17,-120,-14,-116,45,7,41,78,-71,-58,-29,-29,99,4,121,-49,31,-72,-72,-68,-36,23,89,126,88,-10,-109,-22,-109,52,16,-16,15,-88,-85,-84,-51,13,73,110,70,-26,-125,-5,67,98,7,120,63,89,-102,-36,-3,-27,-71,88,113,79,-11,-109,-52,-110,54,55,47,72,-106,-52,-20,-19,-88,-120,-105,-118,100,93,99,37,-32,-51,-38,-83,-35,-4,-99,-30,-103,62,9,54,83,-109,-45,-12,-39,-67,79,104,107,-20,-115,-61,-119,46,56,-26,5,-94,-74,-94,-57,48,127,25,90,-36,-5,-100,-50,-104,48,49,53,82,-67,18,-79,-42,25,78,106,109,-21,-116,-5,-120,32,39,37,66,-85}, 31),
                            com.pp.gossiphub.Guard.d(new byte[]{-32,-73,-127,112,74,97,41,59,-19,-99,-67,-117,106,85,49,18,-14,-108,-12,-96,123,86,62,79,-31,-40,-72,-53,90,69,41,30,-90,-30,-91,-114,103,82,96,121,94,-15,-35,-82,-108,122,80,119,17,-12,-39,-74}, 166))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,63,78,106,109,-21,-116,-42,72,103,0,111,4,-91,-100,-95,-58,-49,126,27,114,27,-68,-122,-72,-47,32,85,114,91,50,-47,-10,-55,110,11,115,11,-84,-127,104,-121,32,9,36,69,-68,1,-96,-7,-52,125,26,76,-38,-7,-98,-15,-106,50,51,51,84,-121,-48,-24,-17,109,10,99}, 81), com.pp.gossiphub.Guard.d(new byte[]{108,56,8,-26,-45,-26,-73,107,76,54,65,-16,-6,-52,-80,-107,104,73,48,23,-7,-106,-13,-44,97,87,37,2,-10}, 43))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-77,-62,104,83,31,61,8,-18,-55,-65,-105,108,91,47,85,-31,-35,-74,-108,98,15,35,12,-27,-59,-66,-116,102,70,40,6,-31,-115,-30,-79,108,122,95,46,25,-69,-39,-79,-99,116,93,117,22,-14,-47,-70,-48,124,65,34,2,-91}, 133) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-16,-16,-127,107,90,108,30,-6,-51,-87,-109,99,5,45,16,-94,-45,-91,-82,-117,116,78,62,30,-71,-52,-72,-42,118,91,61,6,-8,-34,-70,-117,45,89,56,3,-25,-49,-25,-74,85,4,15,42,-47,-114}, 177);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{-28,-84,-97,39,65,36,9,-26,-126,-26}, 170) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-112,-10,-45,52,86,60,22,-7,-63,-85,-51,121,91,46,8,-4,-62,-75,-59,101,81,39,65,-14,-6,-33,-71,-123,58}, 183);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,2,57,94,-87,-42,-13,-60,115,21,92,16,-87,-125,-83,-54,53,74,111,88,39,-58,-29,-54,99,5,70,0,89,-103,-35,-6,-45,122,31,71,23,-79,-78,-76,-43,58,81,119,104,-18,-117,-28,-117,45,36,40,65,-66,5,-92,-59,24,65,102,97,30,-69,-114,-69,-35,24}, 124), com.pp.gossiphub.Guard.d(new byte[]{-104,-113,123,94,34,20,-91,-23,-94,-117,111,84,90,48,28,-14,-40,-65,-39,89,84,34,28,-30,-42}, 203))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-103,-121,102,21,61,0,-78,-46,-91,-99,124,72,34,31,-26,-48,-24,-110,104,65,33,17,-94,-52,-95,-74,-112,105,89,53,27,-9,-37,-78,-40,53,100,63,23,-16,-61,-86,-50,110,68,46,9,-30,-120,-91,-121,102,79,99,17,-18,-49,-47,-16}, 216) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{9,19,-29,-35,-24,-90,118,85}, 76), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-29,-116,-94,79,107,29,39,-43,-1,-27,-79,83,102,0,52,58}, 174)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{27,17,-28,-110,-124,-128,107,79,57,9,-85,-8,-84,-119,99,95,100}, 85));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{68,-93,-126,35,126,107,62,29,124,13}, 100) + newVer + com.pp.gossiphub.Guard.d(new byte[]{23,126,55,-31,-38,-66,-107,48}, 55) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-11,22,-109,-112,113,62,-22,-39,-19,-68,106,94,42,0}, 213) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{109,79}, 77) + otaLatestBuildId));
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
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-123,-119,115,67,54,16,-93,-59,-96,-115,-102,109,17,124,18,-9,-55,-86,-104,96,80,57,22,-4,-59,-93,-49,40,13,63,14,-23,-36,-70,-114,114,92,100,22,-14,-59,-95,-85,-101,110,28,50,20,-6,-44,-94,-110,112,80,125}, 201));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{29,-44,-43,-42,-77,-4,-76,-121,47,105,44,1,-18,-112,-23}, 23)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{22,-79,-3,-79,-107,-99}, 100), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{107,19,-14,-2,-84,-73,-114,66,93,43,17,-74,-24,-121,-87,89,124,3,45,-57,-127,-31,-113,125,71}, 68);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{6,14,-9,-15,-46,-78,-99,127}, 66)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{43,-24,-42,-68,-60,86,112,13}, 104)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,95,-3,-102,-27,-102,63,49,55,80,-67,-44,-11,-64,113,23,68,14,-85,-115,107,-118,47,26,39,64,-70,-60,-27,-32,97,6,42,-2,29,-70,-111,-70,-33,38,87,112,102,-12,-108,-51,-111,54,17,-18,13,-86,-124,-86,-49,54,71,97,122,-28,-123,-22,-127,38,32}, 192), com.pp.gossiphub.Guard.d(new byte[]{0,12,-11,-49,-84,-80,-97,121,28,14,40,-43,-104,-94,-104,116,66,50,27,-3,-47,-83,-126,104}, 68))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{119,22,69,-56,-21,-110,-63,85,111,90,60,8,-2,-102,-116,-86,91}, 39), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-115,113,73,90,58,92,-68,-12,-86,-100,118,23,63,27,-76,-16,-70,-125,127,66,43,66,-50,-39,-91,-98,123,66,52,69,-16,-52,-30,-123,111,104,80,49,19,-6,-34,-29,-14}, 195) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-54,-57,-73,-113,96,64,98}, 137)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-100,-19,12,-83,-104,-87,-50,56,70,99,102,-29,-124,-44,64,-97,56,40,60,93,-80,-39,-2,-56,-74,85,114,74,-14,-106,-49,-113,41,42,44,77,-111,-55,-17,-32,-89,-123,36,69,-82,-63,-25,-46,-98,59,12,59,92,-89,-40,-15,-1,117,18,79,18,-73,-114,-81,-56,61,76,108,109,41,-56,-31,-52,101,3,68,2,-89,-104,-33,-7,-16,124,29,69,-39,-8,-111,-61,-107,50,3,50,86,-105,15,-82,-53,11,75,108,65,-24,-127,-2,-123,35,46,34,71,-97,-1,-104,-17,92,123,28,76,24,-79,-122,-75,-45,18,82,119,88}, 143), com.pp.gossiphub.Guard.d(new byte[]{-24,-21,-40,66,100,25,84,-16,-35,-95,-103,106,74,108,76,-37,-53,-70,-100,98,6,44,10,-93,-64,-77,-113,-120,109,88,46,91,-18,-42,-8,-98,120,70,32,18,-2,-35}, 186))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-82,-124,60,110,8,53}, 160)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{47,57,-40,-99,-111,-98,116,76}, 96) : com.pp.gossiphub.Guard.d(new byte[]{-105,-105,99,83,52,127,51,-8,-46,-82}, 196);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-70,-43,-14,-37,114,22,93,15,-88,-118,108,-117,44,60,40,65,-74,-59,-30,-57,98,6,71,-1,30,-69,-93,-69,-35,20,88,113,89,-11,-110,-19,-110,55,26}, 216), com.pp.gossiphub.Guard.d(new byte[]{-121,-109,97,16,59,1,-83,-17,-89,-123,122,77}, 211)) : tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,115,23,-79,-72,-76,-43,32,81,119,100,-18,-117,-45,-117,44,22,40,65,-124,5,-92,-59,44,65,103,88,30,-69,-108,-69,-35,24}, 154), com.pp.gossiphub.Guard.d(new byte[]{-3,-74,-106,121,67,118,56,-15,-35,-89}, 187));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-4,-106,50,57,51,84,-93,-48,-24,-27,109,10,84,10,-81,-105,-89,-64,7,-124,35,68,-81,-64,-104,-39,-99,58,19,58,94,-103,23,-74,-45,56,83,116,89,-16,-120,-61,-115,42,12,-22,9,-82,-98,-90,-62,27,67,101,102,-32,-71,-91,-67,-37,28}, 25), com.pp.gossiphub.Guard.d(new byte[]{92,85,55,22,-30,-36,-70,-108,50,124,53,1,-5,-115,-125,-83,76}, 26))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{70,40,27,-13,-7,-94,-123,110,71,30,9,27}, 42), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{84,42,16,-30,-42,-88,-113,-111}, 38), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-45,-52,-4,-82,-24,-94,-118,104,69,45,3}, 49), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-42,-46,-77,-111,113,87}, 152), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{90,80,50,21,-2,-35,-67,-107,63,30,97}, 25), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,53,68,100,99,-31,-122,-96,126,-99,58,40,-6,25,-66,-101,-74,-46,21,83,116,73,-16,-120,-61,-115,42,52,-22,9,-82,-96,-90,-61,26,67,101,108,-32,-71,-94,-67,-38,36,90,127,80,55,-42,-13,-18,115,21,86,16,-87,-69,109,-116,45,19,41,78,-99,-58,-30,-23,99,4,90,0,88,-103,19,114,85}, 71), com.pp.gossiphub.Guard.d(new byte[]{115,39,11,-18,-57,-94,-124,110,8,21,9,-22,-48,-29,-60,33,98,80,49,14,-24,-101,-101,-102,123,82,37,6,-70,-99,-4}, 48)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-9,-124,111,70,32,22,-1,-98,-78,-122,96,2,63,30}, 216), com.pp.gossiphub.Guard.d(new byte[]{29,34,9,-4,-38,-88,-127,36,82,43,1,-23,-119,-74,-111}, 50), com.pp.gossiphub.Guard.d(new byte[]{115,8,-8,-48,-74,-40,101,64}, 92), com.pp.gossiphub.Guard.d(new byte[]{18,47,14,-75,-37,-79,-103,57,70,33}, 61),
                com.pp.gossiphub.Guard.d(new byte[]{-95,-37,-87,-123,110,70,58,72,-28,-52,-86,-52,113,84}, 142), com.pp.gossiphub.Guard.d(new byte[]{117,29,-7,-61,-73,-38,117,87,48,94,-5,-36,-69,-62,110,66,36,70,-5,-46}, 90), com.pp.gossiphub.Guard.d(new byte[]{81,-7,-35,-81,-101,54,89,51,20,-70,-43,-93,-35,115,89,33,65,-2,-39}, 126), com.pp.gossiphub.Guard.d(new byte[]{10,-19}, 121)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{90,61}, 41);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{64,39}, 51).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-36,-79,-112,50,86,63,11,-1,-46,-79,-108,121,86,33,95,-9,-64,-67,-98,101,91,34,8,-6,-59,-87,-105}, 191);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{16,-7,-58,-89,-102,98,89,49,29,-20,-62,-66}, 119))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-7,-53,-11,-51,124,66,46,6,-18,-121}, 144) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{86,-52,-53,-92,-115,39,90,57,68,-13,-53,-91,-113,-103,62}, 108) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-49,-95,-33,35,82,40,4,16,-8,-99}, 166) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-109,-66}, 190), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-66,-125,109,21,119}, 203));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{26,1,-81}, 70))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{72,-10,-41,-85,-128}, 103)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{0,31,-79}, 92))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-78}, 161));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-46,-67,-117,98,68,34,14}, 177));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{96,70}, 18))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{69,90,118,36,98,33,21,-23,-23,-37}, 167), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-119,-123,102,91,51,70,-64,-54,-92,-117,111,69,31,12,24,-3,-33,-93,-40}, 203)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{78,87,121,41,122,50,8,-21,-51,-83,-123}, 172), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{81,81,51,81,-55,-43,-74,-116,55,30,3,57,-70}, 31), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{25,-8,-8,-86,-115,116,124,46,8,-29}, 105), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-78,-108,-102,127,81,40,19,-59,-47,-79,-109,115,106,54,6,-16,-45,-68,-118}, 193), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{100,34,14,-20,-110,-25,-87,75}, 44)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{-3,-67,-105,119}, 181)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{-34,-73,-124,101,92,36,27,-13,-61,-78,-128,124}, 185).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{60,17,-16,-110,-74,-97,107,95,50,17,-12,-39,-74,-127,63,87,32,29,-2,-59,-69,-126,104,90,37,9,-9}, 95).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{123,84,41,10,-15,-57,-66,-108,102,81,61,3}, 28)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-28,-128,-82,75,111,96,10,48,-47,-13,-104,-79,92,124}, 165)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-127,-94,68}, 142)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,74,-9,-112,-62,-108,53,53,49,86,-89,14,-83,-54,33,74,110,101,-25,-128,-11,-124,36,61,33,71,116,-2,-101,-64,-101,60,17}, 186), com.pp.gossiphub.Guard.d(new byte[]{-60,-56,-95,-116,106,3,16,4,-15,-22,-41,-81,-103,127}, 136)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{112,20,61,-48,-10}, 60)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{101,58,86,-60}, 135) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-82,-22,-83,-122,111}, 142) : com.pp.gossiphub.Guard.d(new byte[]{125,59,-6,-41,-68,-117}, 93)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-71,-7,-108,-94,92,98,22}, 153)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,22,37,66,-68,-62,-25,-63,-97,56,2,60,93,-76,25,-72,-47,3,85,114,67,-14,-106,-47,-113,40,5}, 104), com.pp.gossiphub.Guard.d(new byte[]{-17,-71,-97,127,92,53,87,-35,-48,-83}, 189))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,47,94,123,67,-5,-100,-8,-104,49,9,53,82,-67}, 97), com.pp.gossiphub.Guard.d(new byte[]{110,30,62,-36,-3,-102}, 60))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-60,-110,54,55,47,72,-93,12,-85,-52,59,72,97,88,-27,-126,-60,-126,39,24,95,121,122,-4,-99,-14,-103,63,58,54,83,-84,19,-78,-41,3,-113,46,75,-94,-53,-19,-18,104,0,89,5,-94,-99,-94,-57,38}, 21), com.pp.gossiphub.Guard.d(new byte[]{119,35,23,-87,-28,-93,-116,101,63,114,52,31,-2,-44,-86,-99,100}, 39))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-110,-112,-77,91,103,27,41}, 178));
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
                com.pp.gossiphub.Guard.d(new byte[]{38,99,-96,1,1,60,29,-14,-55,-75,-114,35,24,119}, 196) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-11,-74,-9,84,-41,-41,-89,-103,108,75,109,37,-49,-112,-23,-56}, 23) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-126,-23}, 162) + tr(com.pp.gossiphub.Guard.d(new byte[]{-115,43,12,-25,9,-82,-122,-90,-61,59,67,100,76,-32,-71,-128,-67,-38,28,90,127,64,55,-42,-13,-58,115,20,68,16,-87,-113}, 109), com.pp.gossiphub.Guard.d(new byte[]{0,125,43,-21,-37,-91,-120,111,9,4,8,-27,-50,-95,-121}, 49)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,42,43,76,-93,-56,-31,-50,101,2,125,2,-89,-112,31,-66,-37,25,91,125,116,-8,-111,-7,-107,50,13,50,87,-123,-49,-23,-32,108,13,85,9,-82,-104,-90,-61,41,-125,34,71,-105,-1,-103,-38,-100,61,20,-7,24,-79,-91,117,-108,53,28,49,87,-120,-50,-22,-13,107,12,119,8,-95,-128,127}, 110), com.pp.gossiphub.Guard.d(new byte[]{107,62,5,-3,-114,-116,-113,127,67,63,13,-89,-31,-92,-119,102,81,97,70,95,-37,-59,-84,-110,104,64,98}, 50))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{98,7,79,63,88,-117,-36,-3,-46,121,31,92,-42,-11,-110,-58,-110,54,59,47,72,-91,-52,-20,-31,-87,72,97,113,-27,-125,-60,-126,39,14,95,121,122,-4,-99,-22,89,120,17,100,21,-78,-115,-78,-41,23,79,104,85,-20,-116,-51,-119,46,15,38,66,-119,-61,-28,-39,-96,127,24,88,28,-68,-73,-71,-34,56,86,115,74,-13,-108,-60,-112,40,35,45,74,-108,-54,-17,-41,103,0,104,-60,-29,-124,-23,-128,-40,25,93,122,124,-6,-100,-4,125,118,19,124,19,-76,-114,-80,-55,20,77,107,108,42,14,-88,-63,54,69,98,92,-30,-121,-31,-65,-40,34,92,125,84,57,-40,-15,-29,117,19,88,18,-73,-111,104,78,109,10,68,-54,-23,-114,-35,-122,35,26,35,68,-85,0,-33,-8,-37,124,29,101,25,-66,-97,118,-107,50,54,50,87,-75,-49,-24,-63,108,13,116,-55,79,70,43,0,-9,-125,34,71,-91,-1,-103,-38,-100,61,47,57,95,-112,22,-75,-46,4,82,118,119,-17,-120,-29,76,107,12,111,8,-96,-95,-91,-62,21,66,102,103,-33,-2,-101,-55,-101,60,6,56,81,-66,-43,-13,-14,114,23,120,15,-85,-119}, 130),
                    com.pp.gossiphub.Guard.d(new byte[]{1,1,-83,-51,-88,-98,96,94,34,70,-30,-59,-82,-121,33,76,86,61,24,-14,-56,-65,-118,56,88,56,85,-19,-36,-89,-125,48,78,45,14,-29,-34,-92,-99,40,94,35,17,-86,-87,-106,-128,112,63,25,15,25,-1,-33,-68,-107,55,125,48,13,-76,-110,-77,-107,99,65,58,76,-28,-40,-23,-118,117,73,50,23,-26,-126,-122,-127,-110,123,78,124,15,-5,-37,-8,-125,121,21,53,16,-26,-40,-90,-114,122,72,98}, 79))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-79,-64,-103,-31,-99,58,26,58,95,-89,-41,-16,-37,-76,83,116,100,-16,-120,-59,-115,42,10}, 195), com.pp.gossiphub.Guard.d(new byte[]{23,1,-25,-57,-92,-115,-33,85,88,37}, 69))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,122,26,-65,-106,-73,-48,42,84,117,90}, 41), com.pp.gossiphub.Guard.d(new byte[]{-52,-56,-90,-125,103}, 141))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-56,99,4,105,0,88,-109,-35,-6,-36}, 38), com.pp.gossiphub.Guard.d(new byte[]{-49,-57,-91,-102,109}, 140)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{41,3,-21,-52,-86,-68,118,68,44,58,25,-17,-35,-74}, 72), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{16,-13,-52,-111,-125,109,70,47}, 113), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,115,112,39,9,-45,-33,-91,-126,109,73}, 210), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-57,-90,-121,92,80,36,6,13,-5,-50,-76,-92,110,86,51,18,-8}, 166), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,110,86,51,18,-8,-22,-79,-117,98}, 158), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-54,-83}, 177);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{65,36,9,-26,-3,-88,-124}, 38), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-113}, 184), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{81,43,2,-8,-62,-86,-99,82,77,63}, 52), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{75,59,31,-19,-33,-93,-122,102,120,34,4,-3,-48}, 47), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,117,73,73,59}, 195), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-85,-88,115,77,36,26,-32,-44,-76}, 185), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-39,126,26,67,27,-68,-121,120,-105,48,32,52,85,-94,-47,-9,-24,-82,77,106,109,-22,-113,-33,-121,33,34,-28,3,-92,-109,-96,-7,-23,125,26,92,26,-65,-112,119,-106,51,33,51,84,-95,-48,-24,-17,109,10,99}, 65), com.pp.gossiphub.Guard.d(new byte[]{75,86,60,25,-28,-45,-11,-104,124,85,56,30,-81,-56,-92,-98,120,94,103}, 27)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,32,79,104,82,-20,-115,-21,-119,46,24,38,67,-86,3,-94,-57,50,127,24,99,28,-67,-67,-71,-34,47,86,114,115,-13,-108,-7,-112,40,35,45,74,-77,16,105}, 82), com.pp.gossiphub.Guard.d(new byte[]{48,-28,-60,-38,-69,-112,60,119,51,26,-3,-39,-91,-112,46,19}, 98)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,106,23,-80,-117,-76,-43,21,81,118,87,-18,-118,-53,-117,44,1,40,64,-117,-59,-30,-37,-94,65,102,111,30,-69,-125,-69,-36,56,88,113,73,-11,-110,-3,82,113,22,90,14,-85,-100,-85,-51,8,72,97,78}, 154), com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-95,-127,102,79,97,44,22,-3,-40,-78,-120,127}, 135)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-27,105,14,82,6,-93,-69,-93,-60,62,-128,95,120,104,-4,-100,-47,-103,62,22,-10,21,-78,-107,-78,-41,47,79,105,114,-20,-116,-51,73,104,0,97,5,-94,-68,-94,-57,63,-65,94,123,107,-5,-99,-34,-104,49,24,-11,20,-75,-76,-79,-42,37,78,107,68,-21,-116,-9,-120,33,22,-27,4,-91,-89,-95,-57,-14,126,27,115,27,-68,-121,-72,-47,3,85,114,77,-14,-105,-39,-113,40,5,44,76,-121,-55,-18,-8,102,2,67,-61,-30,-121,-58,-65,-40,53,92,125,72,-7,-98,-62,86,117,18,106,18,-73,-100,-81,-55,10,76,110,78}, 44),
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-119,-26,-92,-106,-106,125,88,102,91}, 131) + devId);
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
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{17,17,-27,-37,-78,-107,47,103,9}, 85), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-118,-120,122,66,41,12,-88,-18,-126,-59,103,76,50,8,-27,-5,-97}, 206)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{37,-60,-1,-102,-95,61,119,22,53,-44,-122,-110,-79,80,127,107,61,-36,-5,-102}, 117));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,104,3,-92,-97,-96,-7,-38,125,26,100,26,-65,-118}, 134), com.pp.gossiphub.Guard.d(new byte[]{57,-8,-42,-76,-109,121}, 122)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-44,99,4,126,0,89,-65,-35,-6,-60,122,31,118,-41,-10,-109,-26,-109,52,15,48,73,-119,-51,-22,-45,106,14,79,7,-96,-115,-92,-60,15,65,102,103}, 38), com.pp.gossiphub.Guard.d(new byte[]{58,-30,-62,-96,-127,110,2,13,9,28,-5,-45,-81,-98}, 104)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,22,45,74,-85,-54,-17,-41,103,0,80,-60,-29,-124,-15,-128,-39,33,93,122,90,-6,-97,-25,-105,48,27,-12,19,-76,-92,-80,-56,5,77,106,74,42,-55,-18,-63,102,3,123,3,-92,-119,-96,-6,-38}, 112), com.pp.gossiphub.Guard.d(new byte[]{95,87,44,18,-28,-107,-75,-45,100,80,60,6,-22,-115,-66,-114,110,76,45,10,-90,-50,-95,-102,44}, 26))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,110,29,-70,-124,-70,-33,57,87,112,74,-12,-107,-4,81,112,9,119,13,-86,-79,-86,-50,5,71,96,126,-28,-124,-59,79,-82,-79}, 160), com.pp.gossiphub.Guard.d(new byte[]{101,51,17,-15,-42,-65,-104,126,72,96,67,-94}, 55)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-35,108,13,117,9,-82,-122,-90,-61,59,67,100,79,32,-1,-104,-17,-100,61,4,57,94,-112,-42,-13,-52,115,21,86,16,-87,-122,-83,-53,6,74,111,80}, 47), com.pp.gossiphub.Guard.d(new byte[]{52,-32,-64,-90,-121,108,0,115,55,30,-7,-43,-87,-100}, 102)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{36,-57,-32,-115,-76,78,75,97,25,57,-51,-13,-102,-67,72,122,26,55,-40,-9,-107}, 101).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-18,-66,-98,124,93,58,86,-13,-43,-70,-98,116,84}, 188) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-37,100,5,69,1,-90,-89,-34,-6,-5,123,28,113,24,-80,-69,-75,-46,43,-110,49,86,-89,-50,-21,-45,107,12,109,8,-96,-95,101,-124,37,39,33,71,114,-2,-101,-13,-101,60,7,56,81,-73,-43,-14,-35,114,23,111,15,-88,-123,-84,-51,31,73,111,96,38,-59,-30,-51,98,6,71,63,88,-91,-36,-4,-3,121,30,75,-42,-11,-110,-11,-110,55,15,47,72,-91,12,99,62,-20,-60,-94,-127,119,69,46,75}, 202), com.pp.gossiphub.Guard.d(new byte[]{115,54,6,-79,-5,-86,-105,45,-50,-53,-56,-87,-21,-88,-120,113,69,32,22,-95,-31,-37,-77,-108,114,27,114,45,-3,-37,-77,-110,102,82,63,88}, 52))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-43,-90,-123,111,71,25}, 166), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{30,-17,-54,-90,-116,81}, 109), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{68,100,69,33,-64,-103,-8,-99,58,4,58,95,-80,23,-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-31,-24,100,5,122,1,-89,-104,-34,-5,-60}, 164), com.pp.gossiphub.Guard.d(new byte[]{19,97,36,30,-25,-99,-99,-104,121,92,43,4}, 34)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{75,106,15,110,7,-96,-102,-92,-59,42,-127,32,121,123,-3,-101,-42,-102,63,23,55,80,-85,-44,-11,-25,113,23,66,14,-85,-108,-85,-51,14,72,97,94}, 107), com.pp.gossiphub.Guard.d(new byte[]{13,8,10,-13,-38,-24,-90,101,70,33,16,-15}, 45)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-19,-98,59,2,59,92,-98,-40,-15,-35,117,18,76,18,-73,-114,-81,-56,10,76,109,68,41,0,-89,-64,3,68,101,74,-31,-122,-115,-66,-37,35,91,124,87,-8,-111,-23,-107,50,44,50,86,-105,-49,-24,-52,-84,75,108,79,-24,-127,-7,-123,34,11,-21}, 33), com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-87,-117,121,69,38,15,-87,-128,-110,-120,105,77,46,11,-11,-59,-37,-2,-71,125,66,41,80}, 145))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,23,81,119,98,-18,-117,-29,-117,44,23,40,65,-109,-59,-29,-18,98,7,95,63,88,-94,-36,-3,-41,-71,88,113,68,-11,-110,-19,-110,55,55,47,72,-75,-52,-20,-19,105,14,111,6,-94,-87,-93,-60,57}, 84), com.pp.gossiphub.Guard.d(new byte[]{95,94,40,18,-20,-36,-8,-69,127,86,49,29,-31,-44}, 30)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,66,-21,-115,-50,-120,32,57,37,66,-67,-62,-25,-58,95,126,27,106,27,-67,-66,-72,-47,33,-113,-12}, 174), com.pp.gossiphub.Guard.d(new byte[]{20,0,-20,-10,-38,-3,-119,117,78,48,20,-83,-106}, 66)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{12,-29,-122,-120,-87,78,2,56,25,6,-25}, 104), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-106,-62,-26,-21,-97,56,21,60,92,-111,25,-72,-47,56,85,115,116,-14,-106,-49,-113,40,19,44,77,-84,9,-88,-63,48,69,99,100,-30,-121,-9,127,-98,59,5,59,92,-118,-40,-16,-23,117,18,109,18,-73,-128,111,-114,43,8,43,76,-73,-56,-31,-42,101,2,124,2,-89,-74,31,-66,-37,52,91,125,126,-8,-111,-47}, 197), com.pp.gossiphub.Guard.d(new byte[]{-47,-37,-85,-103,105,26,60,0,-25,-33,-89,-111,96,18,62,30,-81,-41,-94,-103,121,10,43,7,-14,-56,-95,-60,103,71,55,9,28,-5}, 159));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,67,-16,-119,-16,-115,42,44,42,79,-80,-57,-31,-30,100,5,106,1,-89,-110,-34,-5,-60,-69,90,127,126,-9,-112,-3,-108,53,0,49,86,-102,14,-83,-54,51,74,111,67,-25,-128,-9,69}, 179), com.pp.gossiphub.Guard.d(new byte[]{35,-57,-18,-119,-91,89,108,104,50,-56,-23,-117,-96,73,100,4}, 111)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,116,17,-74,-111,-82,-53,60,75,109,104,-24,-127,-27,68,-92,67,100,110,-32,-71,-87,-67,-38,36,90,126,103,-9,-111,-46,84,115,20,126,16,-87,-112,-83,-54,35}, 148), com.pp.gossiphub.Guard.d(new byte[]{44,-5,-50,-71,-122,101,66,102,-121,4,1,-30,-94,111,113,74,52,18,-18,-33}, 109)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{90,54,9,-16,-42}, 59), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{83,47,43,31,-23,-43,-76,-108,64}, 33), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{107,87,35,23,-31,-35,-68,-100,73}, 25), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{50,3,30,-14,-40,-124}, 65), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{4,-11,-44,-72,-106,75}, 119), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{9,-11,-51,-71,-125,127,90,58,42}, 123), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{51,60,31,-15,-39,-125}, 64), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{95,40,11,-27,-51,-98}, 44), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-79,-106,98,76,50,12,30,-22,-44,-77,-107,67}, 197), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-90,-41,-95,-110,119,72,50,58,13,-67,-20,-117,-38,85,112,7,86,-64,-60,-73,-109,101,85,111,70,-49,-39,-94,-122,109,8,49}, 134) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{26,121,65}, 49), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-8,-78,-102,120,85,61,87,-48,-39,-69,-110,102,88,62,8,-82,-23,-91,-104,122,69,41,30,-90,-61,-83,-111,113,85,97}, 189));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-34,-84,-113,96,75,46,13,-67}, 174) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-38,123,29,70,24,-79,-120,117,-108,53,39,49,86,-65,-50,-22,-21,-85,74,111,110,-25,-128,-46,-124,36,37,-31,0,89,-84,-35,-6,-20,122,31,95,23,-80,-99,116,-109,52,36,48,73,-66,-51,-21,-22,106,15,96}, 62), com.pp.gossiphub.Guard.d(new byte[]{-25,-70,-112,117,64,55,81,-4,-64,-87,-124,98,11,44,0,-6,-44,-78,-53}, 183)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,32,81,118,81,-18,-117,-53,-117,44,17,40,64,-127,-59,-30,-53,98,6,77,63,88,-91,28,-69,-36,3,88,112,113,-11,-110,-58,82,113,22,118,14,-85,-74,-85,-51,4,72,97,125,-27,-125,-60,76,-81,-114}, 84), com.pp.gossiphub.Guard.d(new byte[]{-51,-33,-85,-111,113,79,60,26,-12,-110,-67,-103,108,75,35,31,-18,-124,-25,-58}, 155)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{50,-34,-18,-122,-67,69,100}, 124).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-68,-106,120,88,4,29,-8,-43,-78,-123}, 161), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,33,45,74,-116,10,-87,-50,16,70,98,99,-29,-124,-17,-128,-40,25,93,122,75,58,-39,-2,-39,118,18,83,19,-75,-82,-80,-55,48,77,106,77,42,-55,-18,-47,102,2,67,3,-92,-106,96,-65,-40,49,92,125,68,57,-40,-15,-16,117,18,123,18,-73,-126,-81,-56,24,-116,43,76,-95,-56,-32,-31,101,2,68,2,-92,-124}, 112), com.pp.gossiphub.Guard.d(new byte[]{107,42,7,-20,-120,-85,-113,102,65,45,17,-28,-128,-38,-90,-115,117,73,63,29,-72,-40,-92,-43,122,92,38,81,-15,-52,-70,-124,122,78,100}, 44)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-1,-51,-75,-113,99,77,38,6,-34,-57,-34,-77,-104}, 137), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-62,-74,-128,120,86,38,11,-23,-13,-84,-117,100,77,24,18,-20,-48,-81,-121}, 180), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{31,-19,-43,-81,-125,109,70,38,62,-25,-2,-45,-72,-93,107,81,62}, 105), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{46,9,-22,-61,-102,-115,103}, 73), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{81,52,25,-10,-19,-91,-103,123,66,40}, 54), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,89,85,47,4}, 138), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-115,-94,-124,126,9,46,8,-13,-53,-96,-62}, 173));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-23,-94,-126,109,95,35,7,-17,-121,-117,-128,106,86,98,50,-12,-2,-52,-87,-103,127,27}, 175)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,75,29,-69,-68,-70,-33,48,87,112,75,-12,-107,-30,81,112,9,72,13,-86,-68,-86,-50,15,-121,38,67,-127,-61,-28,-55,96,56,63,61,90,-116,-38,-2,-11,119,16,101,20,-75,-117,113,-112,41,59,45,74,-69,-54,-18,-17,-89,70,99,86,-29,-124,-42,-128,-39,25,93,122,83,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38}, 160), com.pp.gossiphub.Guard.d(new byte[]{54,-23,-63,-94,-111,100,0,76,55,26,-14,-101,-77,-105,56,85,51,19,-5,-63,-73,-47,96,90,60,14,-28,-54,-71,-128,102,64,102,4,-92,-56,-89,-104,46}, 102)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,93,23,-80,-86,-76,-44,25,-111,48,73,-68,-51,-22,-43,106,15,79,7,-96,-99,-92,-60,5,65,102,119,30,-70,-79,-69,-36,33,-104,55,80,-128,-44,-11,-51,113,22,103,14,-86,-83,-85,-52,33,-120,37,102,-89,4}, 154), com.pp.gossiphub.Guard.d(new byte[]{35,-25,-37,-77,-121,107,80,99,32,-12,-39,-97,60,125,-66,27}, 106)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,42,81,119,98,-18,-117,-45,-117,45,46,40,65,-84,5,-92,-60,37,-114,32,120,86,39,28,-69,-36,51,88,112,123,-11,-110,-4,-110,55,14,47,72,-104,-52,-20,-19,105,14,91,-58,-27,-126,-5,-126,39,31,95,120,79,-4,-100,-35,-103,62,34,54,82,-103,-45,-12,-18,-80,79,104,120,-20,-115,-6,-119,47,38,38,67,-84}, 84), com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-126,118,5,117,67,-19,-57,-32,-19,-34,-1,-68,-7,90,-54,-35,-69,-109,118,64,115,34,-3,-47,-95,-50,37,29,107,46,-20,-34,-82,-123,96,13}, 169))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{29,105,44,-26,-33,-74,-60,83,78,32,14}, 42)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-81,-89,106,89,33}, 205)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{0,126,88,-71,-101,-4,-37,59,26,119,80}, 48), com.pp.gossiphub.Guard.d(new byte[]{119,87,-77,-112,-12,-43,48,18,13,110,75}, 71), com.pp.gossiphub.Guard.d(new byte[]{-3,-35,61,30,126,95,-74,-108,-9,-44,53}, 205)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,1,42,78,-123,-57,-32,-41,100,4,79,1,-90,-80,-34,-5,-62,123,28,113,-40,-9,-112,-7,-108,52,53,49,86,-108,-50,-22,-21,-85,74,111,64,-25,-128,-6,-124,37,10,-31,-56,31,-72,-105,-68,-36,23,89,126,71,-10,-109,-16,-109,52,14,-16,15,-88,-72,-84,-52,10,-119,40,64,-95,-59,-30,-4,98,7,127,-1,30,-69,-99,-69,-36,38,88,113,91,-11,-110,-19,-110,55,55,47,72,-75,-52,-20,-19,-87,72,97,115,-27,-126,-3,-126,39,60,-97,62,91,-119,-37,-4,-55,120,17,122,21,-77,-76,123}, 109), com.pp.gossiphub.Guard.d(new byte[]{-14,-72,-128,97,94,41,75,-38,-59,-87,-119,38,13,117,67,-58,-60,-74,-74,-99,120,28,43,31,-21,-104,-101,-97,118,81,61,1,-12,-112,-124,-117,116,5}, 177)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{46,74,-95,11,-86,-49,46,71,96,90,-28,-123,-22,65,-88,-88,-98,-103,-99,98,73,112}, 206), com.pp.gossiphub.Guard.d(new byte[]{112,70,-63,-59,-70,-111,33,112,83,63,19}, 71)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-42,126,26,122,-37,-6,-97,-2,-105,48,10,52,85,-70,17,120,92,-66,-115,-120,-118,115,90,97}, 65), com.pp.gossiphub.Guard.d(new byte[]{-107,-11,-60,71,67,56,19,95,-50,-47,-67,-107}, 166)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,17,34,71,-66,-1,-104,-38,-100,61,17,57,94,-120,-42,-13,-54,115,20,86,16,-87,-128,109,68,-57,-61,-81,-115,115,79,40,1,-86}, 101), com.pp.gossiphub.Guard.d(new byte[]{-123,-127,97,67,49,13,-18,-57,-31,-80,-109,127,83}, 201))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-60,37,-127,32,121,95,-3,-102,-28,-102,63,21,55,80,-85,-44,-11,-11,113,22,119,-50,-17,-84,-23,74,105,15,106,-58,-27,-126,-27,-126,39,31,95,120,85,60,-37,-4,-41,120,16,81,21,-77,-84,-78,-41,46,79,104,75}, 68), com.pp.gossiphub.Guard.d(new byte[]{24,104,35,-29,-45,-83,-128,103,1,-94,-33,-36,-67,-117,-5,-66,120,65,36,86,-61,-43,-65,-101,117,89,59,23}, 41)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{114,22,119,-49,-18,-117,-19,-117,44,22,40,65,-85,-59,-30,-35,98,7,71,63,88,-91,28,-71,-6,59,-104,55,81,-68,-44,-12,-44,-79,80,105,72,-19,-118,-12,-118,47,0,-25,6,-93,-118,-93,-59,6,64,24,65,29,-70,-123,-70,-33,62}, 146), com.pp.gossiphub.Guard.d(new byte[]{-93,-111,-108,-118,120,68,47,14,-86,75,72,69,38,22,116,67,-58,-64,-71,-84,-34,75,93,55,19,-3,-47,-93,-113}, 146)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-33,48,-106,53,82,-78,-46,-9,-49,111,8,96,12,-83,-108,-87,-50,0,70,99,92,35,-64,-63,-62,95,126,27,90,27,-68,-111,-72,-47,36,85,114,76,-14,-105,-2,-113,40,18,44,77,-107,-55,-17,-32,102,3,101,-61,-30,-121,-18,-65,-39,26,92,124,101,-7,-98,-23,-106,51,18}, 89), com.pp.gossiphub.Guard.d(new byte[]{-8,-56,67,67,51,13,-32,-57,-31,2,127,-68,29,16,18,-4,-36,-84,-98,123,80,116,50,-15,-46,-75,-100,125}, 201))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{110,25,55,-33,-6,-116,-78,82}, 61) : com.pp.gossiphub.Guard.d(new byte[]{-99,-87,87}, 201));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{120,95}, 88) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{12,122,61,-7,-50,-91,-43,68,95,51,31}, 59) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-98,-4,-53,78,72,49,20,-90,-11,-88,-126,108}, 173) : com.pp.gossiphub.Guard.d(new byte[]{-43,-47,-79,-109,97,93,62,23,-79,-32,-93,-113,99}, 153));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-11,-98,58,59,59,92,-73,-40,-16,-15,117,18,123,18,-74,-67,-81,-56,18,-116,43,76,-89,-56,-32,-31,101,2,102,2,-89,-127,31,-66,-37,36,91,124,70,-8,-111,-28,-107,51,52,50,87,-123,-49,-23,-32,108,13,85,-55,-24,-127,-45,-123,34,19,34,70,-127,-1,-104,-11}, 33), com.pp.gossiphub.Guard.d(new byte[]{19,58,18,-8,-33,-81,-38,73,89,46,27,-16,-38,-89,-46,92,85,59,6,-30,-56}, 64)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{0,-54,-63,-52,-74}, 98), com.pp.gossiphub.Guard.d(new byte[]{4,8,-17,-58,-94}, 74), com.pp.gossiphub.Guard.d(new byte[]{24,6,-21,-52,-93,-111}, 74), com.pp.gossiphub.Guard.d(new byte[]{-29,-65,-126,108,90,103,37,-22,-47,-83,-106,115,89}, 172)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-60,-56,-81,-122,98}, 138).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{114,80,61,22,-7,-49}, 32).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-115,-97,-114,100,77,104,42,-23,-53,-95,-102,34,111,53,50,28,-8,-50,-5,-46,73,93,37,5,-6,-38,-78,-98,56,10}, 173));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{69,98,106,-30,-121,-22,-65,-40,45,92,124,125,-7,-98,-25,86}, 165) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{17,-80,-55,38,77,106,69,-22,-114,-59,-121,32,9,36,69,-78,-63,-25,-40,94,125,27,104}, 49) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-25,-75,96,74,39,66,-52,-49,-47,-69,-124,60,-37,-4,-20,120,17,102,21,-77,-76,114,-111,54,7,46,75,-77,-53,-20,-13,104,0,65,-59,80,81,58,40,-60,-65,94,123,90,-5,-100,-26,-104,49,30,53,81,-73,18,-79,-42,37,78,106,107,-21,-116,-25,-120,32,33,37,66,-85,-62,-26,-19,-97,56,34,-4,27,-68,-108,-72,-48,17,85,114,67,-14,-105,-17,-113,40,6,44,77,-76,-55,-18,-32,-90,69,98,90,-30,-121,-14,-65,-39,26,-100,59,92,-95,-40,-15,-56,117,18,118,18,-74,-73,111,-114,43,20,43,76,-73,-56,-31,-61,101,3,68,-62,-31,-122,-86,-66,-38,28,-101,58,95,-124,-41,-15,-14,116,21,122,17,-74,-111,-82,-53,60,75,109,110,-24,-127,-39,69,100,5,123,1,-90,-77,-34,-6,-5,-70}, 199),
                    com.pp.gossiphub.Guard.d(new byte[]{-1,-82,-124,109,8,10,9,-21,-63,-70,-62,-31,-121,-116}, 172) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{10,61,7,-89,-46,-83,-127,35}, 42) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{125,18,-18,-41,-69,-99,101,22,52,22,-4,-60,-76,-36,47,90,37,9,-27,-118,-84,-122,115,67,55,68,-6,-51,-76,-110,-33,74,79,36,50,-34,-103,-70,-110,122,90,35,83,-12,-34,-94,-49,103,67,63,31,-21,-57,-68,-57,103,80,48,12,-94,-54,-91,-90,-34,122,89,53,31,-21,-39,-93,-97,122,90,125}, 93)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-2,-77,-117,99}, 189)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{46,-4,-59,-74,-97,119,76,119,56,-32,-39,-79,-105,99}, 126), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-20,-123,127,68,42,2,-12,-123,-89,-116,114,72,37,59,95}, 204)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,96,-2,-102,-47,-101,60,9,56,81,-88,-43,-14,-37,114,23,76,15,-87,-86,-84,-51,31,73,110,81,-26,-125,-20,67,98,7,70,63,88,-102,-36,-3,-37,121,30,104,-42,-11,-110,-31,-110,55,15,47,72,-101,-52,-20,-21,105,14,111,-58,45,-60,-27,-51,97,7,56,62,91,-78,-37,-4,-47,-94,-105,-110,-67,81,11,96,72,-95,-9,-124,-60}, 193), com.pp.gossiphub.Guard.d(new byte[]{102,44,21,-27,-19,-98,-119,-114,122,84,42,25,-12,-62,-68,-101,125,18,24,52,-81,-122,-103,-98,115,99,13,65}, 35)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-46,119,16,101,20,-75,-98,-79,-42,63,78,106,97,-21,-116,-19,-120,32,38,-27,4,-91,-123,-95,-58,-63,126,27,118,-37,50,119,61,15,-30,-100,-12,17,-108,-93}, 58), com.pp.gossiphub.Guard.d(new byte[]{3,9,-13,-34,-13,-56,87,71,60,9,-26,-52,-75,-64,-78,123,73,52,20,-2,-103,58,113,-124}, 77))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-68,-48,-24,-23,109,10,123,10,-81,-105,-89,-64,46,68,101,92,-31,-122,-72,126,-99,58,40,-6,25,-66,-94,-74,-46,20,-109,50,87,-116,-49,-23,-22,108,13,98,9,-82,-103,-90,-61,52,67,101,102,-32,-71,-95,125,-100,61,47,57,94,-89,-42,-14,-11,115,20,121}, 211), com.pp.gossiphub.Guard.d(new byte[]{-54,-34,-88,-112,126,78,118,83,-76,-12,-73,-97,117,93,47,25,-23,-117,-122,-128,107,66,40,22,-31,-125,-119,-124,121}, 156))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-128,7,48,-97,62,91,-74,-37,-3,-12,120,17,121,21,-78,-115,-78,-41,5,79,105,106,-20,-115,-42,73,104,1,108,5,-94,-109,-94,-57,63,127,24,113,28,-67,-118,-71,-33,26,86,115,80,-13,-108,-7,80,111,8,88,12,-83,-102,-87,-49,6,70,99,76}, 98), com.pp.gossiphub.Guard.d(new byte[]{74,65,118,37,103,43,3,-17,-57,-38,-2,-83,112,90,52}, 168)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,117,24,-79,-120,-75,-46,55,82,119,79,-17,-120,-1}, 155), com.pp.gossiphub.Guard.d(new byte[]{-42,-43,-67,-111,116,92}, 149)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-85,-46,-10,-3,111,8,82,12,-84,-83,-87,-50,45,-122,37,67,-85,13,-95,-57,-41,-92,-99,60,93,-80,-39,-1,-16,118,19,122,19,-75,-74,-80,-55,38,77,107,102,-22,-113,-41,71,102,3,124,3,-92,-113,-96,-8,-13,125,26,113,26,-65,-112,-73,-47,24,84,117,90,49,-48,-23,-5,109,10,123,10,-82,-87,-89,-64,45}, 213), com.pp.gossiphub.Guard.d(new byte[]{-17,-81,-97,105,24,101,86,-6,-46,-13,-64,49,-46,-49,-52,-83,-17,-92,-121,121,68,34,18,-32,-124,-109,-125,120,77,90,48,9}, 188))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-84,73,74,75,40}, 140) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-104,53,118,-73,20,3,19,-24,-47,-83,-126,104,22,107,-118,46,27}, 184) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{52,27}, 20) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,23,46,74,-127,-53,-20,-10,104,0,65,5,-94,-119,98,-127,39,56,-111,61,91,-77,0,121,-104,49,28,53,83,-98,-46,-9,-33,111,8,115,12,-83,-65,-87,-49,0,70,99,120,35,-62,-25,-40,-97,56,2,60,93,-88,-39,-1,-16,118,19,65,19,-75,-68,-80,-55,17,-115,44,77,-97,-55,-18,-41,102,2,69,3,-92,-119}, 113), com.pp.gossiphub.Guard.d(new byte[]{-42,-48,-90,-110,33,17,31,49,27,-68,-119,-6,27,-104,-107,118,38,-15,-33,-73,-110,100,15,30,1,-19,-59,-22,-63,57,7,2,0,-14,-54,-95,-124,41}, 133))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,88,31,-72,-99,-68,-35,37,89,126,98,54,97,38,11,-37,-11,-16,15,-88,-117,-84,-51,53,73,110,79,38,13,-92,-59,23,65,102,113,30,-69,-106,-69,-36,12,88,112,123,-11,-110,-28,-110,54,55,-17,14,-86,-121,107,-118,47,45,39,64,-112,-60,-28,-17,97,6,8,62,91,-84,18}, 162), com.pp.gossiphub.Guard.d(new byte[]{4,31,-9,-48,-93,-118,46,72,34,31,-17,-37,-24,-122,38,83,37,15,-21,-59,-32,-117,-116,124,82,40,27,-6,-52,-66,-103,123,20,26,54,-79,-104,-101,-100,117,101,15,67,-89}, 84))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-42,123,29,94,24,-79,-104,-75,-45,20,82,119,88,-17,-119,-64,-116,45,53,-23,8,-95,-117,-91,-61,4,66,103,80,31,-72,-126,-68,-35,49,89,126,73,-10,-109,-45,83,114,23,105,15,-88,-73,-84,-52,7,73,110,124,-26,-126,-61,77,-84,-113}, 62), com.pp.gossiphub.Guard.d(new byte[]{18,6,-16,-56,-90,-90,-105,115,91,123,42,-8,-63,-70,-109,123,64,115,33,-36,-29,-31,-64,35}, 68)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,106,6,-94,-93,-93,-60,49,64,25,97,29,-70,-112,-70,-33,38,87,112,114,52,-45,-12,-30,-80,79,104,120,-20,-116,-54,73,104,1,90,5,-93,-92,-94,-57,40,127,24,99,28,-67,-118,-71,-33,16,86,115,107,51,-46,-9,-27,111,8,125,12,-84,-85,-87,-50,47}, 137), com.pp.gossiphub.Guard.d(new byte[]{-123,-105,99,89,41,23,-83,-118,-21,-83,108,70,34,20,-28,-48,-90,-62,77,73,92,59,19,-17,-34,-6,-78,125,78}, 211))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-7,-34}, 150), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{38,9,-14}, 77), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{24,-18,-56,-72,-116,126,89,59,43,-9,-45,-88,-125}, 124), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{8,-27,-37,-99,-123,101,105,87,62,25,-24}, 101), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-57,-90,-100,96}, 150), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,75,-32,-72,-71,-67,-38,53,90,126,127,-9,-112,-3,-108,52,63,49,86,-112,14,-83,-54,38,74,110,111,-25,-128,-11,-124,37,29,33,70,84,-2,-101,-30,-101,60,62,-8,23,-80,-96,-76,-43,34,81,118,81,46,-51,-22,-60,106,15,118,7,-95,-70,-92,-59,42,65,102,96,30,-72,-104,123,-102,63,45,55,80,-86,-44,-11,-23,113,23,78,14,-85,-71,-85,-51,4,72,97,81,-27,-126,-32,66,97,6,21,62,91,-84,27,-70,-33,30,87,112,89,-12,-107,-20,-111,54,31,-18,13,-86,-79,-86,-50,15,71,96,82,-28,-124,-49,-127,38,0,94,123,66,59,-38,-1,-19,119,16,101,20,-76,-77,-79,-42,39,78,104,72}, 163), com.pp.gossiphub.Guard.d(new byte[]{-15,-95,-90,-109,120,82,47,90,-17,-35,-91,-97,115,93,48,19,-27,-39,-96,-128,45,74,42,3,-27,-51,-93,-56,37,103,43,7,-30,-53,-97,-118,-113,100,114,30,89,-66,-105,-73,-104,123,70,60,5,-66}, 161));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{53,29,-12,-57,-69}, 87), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{116,88,63,22,-14}, 26), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-77,-113,-100,117,88,40}, 193), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{80,118,3,51,-57,-6,-110,-90,88,127,1,47,-63,-116,-119,-65,80,109,21,53}, 25)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{14,30,-13,-64,-90,-128,38,99,54,12,-17,-127,-113,-86,-118,110,85,63,31,-71,-6,-74,-104,114,88,50,22,-12,-61,-89,-47}, 76));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-98,115,69,57,12,-82,-49,-121,-118,121,65,100,71,-56,-60,-93,-126,102,13,96,62,16,-7,-100,-119,-107,122,83,50,2,-75,-41,-69,-105,114,91,32,27,-7,-116,-94,-103,41,71,41,10,-4,-124,-94,-108,96,73,83,63,31,-16,-34,-6,-114,113,67,62,28,-6,-109,-112,-112,126,72,34,12,-24,-50,-71,-127,38,45,76}, 119)
                + com.pp.gossiphub.Guard.d(new byte[]{-61,-49,-24,-98,105,80,100,2,-16,-60,-32,-80,-117,105,79,50,30,-4,-104,-107,-105,123,83,63,19,-11,-43,-68,-122,33,12,59,6,-20,-55,-76,-125,37,71,44,12,-11,-63,-36,-86,-35,115,78,40,89,-9,-47,-80,-100,119,90,51,29,-80,-18,-86,-128,101,69,106,13,-31,-43,-93,-122,112,79,59,65,-17,-15,-98,-119,-103,119,95,62,10,-10,-37,-11,-128,124,18,33,5,-3,-51,-91,-115,120,79,105,17,-24,-45,-73,-60}, 138)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{-25,-34,-77,-104}, 160)) + com.pp.gossiphub.Guard.d(new byte[]{66,-87}, 98) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{-102,59,120,-75,22}, 186) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{16,120,27,-1,-42,-79,-99,97,84,112,4,-21,-44,-20,-98,121,64,38,0,-90,-25,-83,-115,99,79,35,58,82,-67,-20,-70,-125,73,89,59,90,-75,-9,-95,-117,97,68,32,66,-83,-61,-71,-54,64,70,51,3,-9,-54,-94,-106,104,79,81,63,17,-68,-40,-69,-117,124,68,120}, 57));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{1,14,-18,-21,-33,-66,-120,59,123,61,21,-2,-40,-11,-36,83,112,61,17,-20,-59,-96,-125,101,79,48,93,-77,-113}, 66)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{100,36,7,-24}, 38));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,116,29,-69,-68,-70,-33,54,87,113,114,-12,-107,-6,-111,55,34,46,75,-109,11,-86,-49,48,71,96,78,-28,-123,-16,65,98,31,28,-3,28,-67,-120,-71,-34,41,86,115,115,-13,-108,-23,-112,40,41,45,74,-93,-54,-18,-27,103,0,125,-60,-29,-124,-44,-128,-40,30,-99,60,93,-66,-39,-1,-1,118,19,100,19,-76,-114,112,-113,40,20,44,76,-107,-55,-17,-32,102,3,95,3,-91,-90}, 160), com.pp.gossiphub.Guard.d(new byte[]{-121,-73,76,121,22,60,-59,-112,-103,-85,95,101,13,35,-52,-20,-25,4,-123,-122,99,41,-60,-7,-97,-103,-72,82,126,8,56,-52,-14,-110}, 215))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{109,-114,11,8,-23}, 77) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{44,22,-8,-40,-88,-110,119,92}, 96) : (days + com.pp.gossiphub.Guard.d(new byte[]{86,-47,-43,-86,-127}, 118))) + com.pp.gossiphub.Guard.d(new byte[]{83,-70}, 115) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{50,117,53,25,-25,-50,-87,-62}, 18) : com.pp.gossiphub.Guard.d(new byte[]{-23,-84,98,80,44,7,-26,-47,-24}, 201)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-69,-109,41,99,34,31}, 141)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{116,19,66,-51,-24,-17,-2,-79,117,88,63,23,-21,-46,-10,-66,113,74}, 36), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-124,-48,-24,-18,-83,76,109,127,-23,-114,-19,-122,35,27,-29,2,-89,-103,-33,-7,-30,124,28,93,25,-66,-84,-74,-46,19,-110}, 211), com.pp.gossiphub.Guard.d(new byte[]{115,55,30,-7,-43,-87,-100,56,92,51,12,-76,-48,-67,-127,121,74,42,76}, 63))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-22,100,5,69,-63,-32,-71,-85,-67,-37,27,-102}, 39) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-65,-40,2,92,125,69,57,-40,-15,-41,117,18,108,18,-73,-99,-81,-56,51,76,109,109,-23,-114,-1,-122,34,35,-29,2,-89,-116,-33,-7,-16,124,29,117,25,-66,-101,-74,-45,45,83,116,79,-16,-119,-2,77,108,13,95,9,-82,-105,-90,-61,58,-125,34,71,-81,-1,-104,-29,-100,61,22,57,95,-112,-42,-16,-48,-77,82,119,88,-17,-120,-14,-116,45,48,41,79,-128,-58,-29,-44,-93,66,103,76,31,-72,-125,-68,-35,5,89,126,95,-10,-110,-45,83,114,23,74,15,-88,-109,-84,-51,32,-119,40,65,-96,-59,-30,-36,98,6,95,63,89,-102,28,-69,-36,22,88,113,96,-11,-110,-5,-110,55,15,-17,14,-85,-87,-85,-51,4,72,97,73,-27,-126,-3,-126,39,53,95,121,112,-4,-99,-59,-103,62,8,54,83,-71,-45,-11,-10,112,9,81,-51,-20,-115,-33,-119,46,23,38,66,-123,-61,-28,-55,-95}, 95),
                com.pp.gossiphub.Guard.d(new byte[]{75,86,52,15,-69,-47,-68,-127,55,69,32,4,-29,-35,-93,-124,124,14}, 31) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-78,-43,-75,-103,103,78,41,69}, 146) : com.pp.gossiphub.Guard.d(new byte[]{-127,-92,-70,-120,116,95,62,9,-73}, 161)) + com.pp.gossiphub.Guard.d(new byte[]{-116,-104,-117,127,77,103,15,-15,-124,-84,-112,33,84,94,46,93,-35,-40,-82,-112,110,86,34,16,-76,-3,-67,-122,48,77,43,1,-29,-36,-21}, 172)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-14,124,29,76,25,-66,-97,-74,-45,43,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,101,108,-32,-71,-95,-67,-38,36,90,127,85,-9,-111,-46,-108,53,45,-15,16,-87,-69,-83,-54,59,74,110,105,-25,-128,-19,68,-85,-29,-94,-108,-106,104,92,40,30,-70,-9,-73,-128,63}, 63), com.pp.gossiphub.Guard.d(new byte[]{-121,-122,112,74,52,0,-12,-6,-98,-109,-109,108}, 198))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-121,-63,-25,-46,-98,59,19,59,92,-89,-40,-15,-29,117,19,94,18,-73,-81,-81,-56,50,76,109,71,-23,-113,-64,-122,35,59,-29,2,-89,-103,-33,-8,-25,124,28,87,25,-66,-84,-74,-46,19,-99,-4,-33}, 196), com.pp.gossiphub.Guard.d(new byte[]{-105,-106,96,90,36,16,-28,-58,-96,-118,44,96,47,16,-90,-119,-24}, 214)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,61,49,86,-103,-50,-21,-60,107,12,118,-56,-25,-128,-64,-124,36,47,33,70,80,-2,-101,-30,-101,60,44,56,80,-101,-43,-14,-20,114,23,111,15,-88,-128,-84,-52,13,73,110,120,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46,-71,-112,-106,-107,97,93,37,19,-27,-43,-17,-96,98,91,98}, 116), com.pp.gossiphub.Guard.d(new byte[]{1,60,10,-12,-54,-70,-114,124,24,25,25,-30}, 64))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{87,86,32,26,-28,-48,-92,-122,97,67,108,13,-21,-64,-92,-126,98,11,100,51,-18,-60,-95,-84,-101,61,95,52,10,-32,-104,-68,-109,108,20,50,28,-11,-112,-82,-115,121,69,61,11,-3,-51,-25,-117,100,74,54,3,-19,-52,-58,-16}, 22));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,107,0,89,-82,-35,-5,-4,-70,89,126,114,-10,-110,-39,-109,52,30,48,73,-80,-51,-22,-2,106,14,69,7,-96,-70,-92,-59,61,65,102,114,30,-70,-69,-69,-36,6,-104,55,80,-128,-44,-11,-62,113,22,99,14,-86,-89,107,66,-54,-60,-88,-107,96,13}, 131), com.pp.gossiphub.Guard.d(new byte[]{7,15,-19,-46,-91}, 68)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-38,113,22,103,-61,-19,-118,-5,-118,46,41,39,64,-102,4,-93,-60,32,64,25,97,29,-70,-106,-70,-33,38,87,112,114,-12,-107,-22,81,112,9,89,13,-86,-107,-86,-49,15,71,96,68}, 52), com.pp.gossiphub.Guard.d(new byte[]{-127,-95,67,1,25,37,-58,-4,-25,-94,64,114,10,33,-60,-128,-14,-111,-71,89}, 207))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,15,38,67,-84,14,-94,-57,48,127,25,92,28,-67,-91,121,-104,49,29,53,83,-104,-46,-9,-40,111,9,74,-52,-21,-116,-36,-120,32,38,37,66,-82,-62,-25,-34,-97,56,17,60,92,-99,25,-72,-47,58,85,115,126,-14,-105,-1,-113,40,1,44,77,-77,-55,-18,-39,102,3,116,-61,-30,-121,-43,-65,-40,45,92,125,86,-7,-97,-48,-106,51,28,-20}, 105), com.pp.gossiphub.Guard.d(new byte[]{20,20,-19,-103,-84,-104,54,96,39,22,-78,-34,-66,-49,64,66,34,70,-40,-58,-89,-109,38,117,44,12,-20,-60,-77}, 92)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-32,110,11,75,-53,-22,-113,-29,-121,33,46,36,69,-86,-63,-25,-40,94,-49,-45,-76,-114,57,-40,-15,-36,117,18,109,18,-73,-93,-81,-55,18,76,109,84,41,-56,-31,-55,101,2,125,2,-90,-65,-33,-8,-43,124,29,101,25,-67,-109,118,-107,50,23,50,87,-68,-49,-23,-22,-84,75,108,111,-24,-127,-20,-123,34,11,34,71,-65,63,-34,-5,-13,123,28,94,-40,-9,-112,-48,-108,52,63,49,86,-96,-50,-21,-46,107,12,99,8,-96,-95,101,-124,37,26,33,70,83,62,-35,-6,-20,122,30,95,23,-80,-101,120,83,114,23,122,15,-87,-96,-84,-51,58,73,110,89,-26,-125,-61,-125,36,25,-32,63,88,-114,28,-69,-36,14,88,113,72,-11,-110,-44,-110,55,17,-17,14,-85,-128,-85,-51,4,72,97,86,-27,-126,-3,-126,39,41,95,120,97,60,-37,-4,-20,120,17,102,21,-78,-105,-78,-42,23,-113,46,75,-90,-53,-20,-41,104,1,118,5,-94,-113,-94,-58,7,127,24,117,28,-66,-98,83,114}, 49)
                        + com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-5,-110,55,24,-30,14,-85,-100,-85,-51,8,72,97,121,37,-60,-27,-55,97,7,52,62,91,-76,-37,-3,-2,-72,87,112,98,-12,-108,-43,-111,54,1,-18,13,-86,-110,-86,-50,5,71,96,74,-28,-123,-4,-127,38,10,-111,61,90,-100,-38,-1,-48,119,16,73,20,-76,-75,-79,-42,26,78,106,97,-21,-116,-42,72,103,0,95,4,-91,-100,-95,-58,-51,126,26,93,-37,-6,-97,-51,-105,48,5,52,85,-74,-47,-9,-24,-82,77,106,67,-22,-113,-9,-121,32,63,36,68,-123,-63,-26,-17,94,-53,-20,-77,-107,119,93,16,23,-14,-43,-13,18,-73,-99,-81,-56,51,76,109,90,-23,-113,-54,-122,35,62,35,69,-128,-64,-104,-63,-99,58,5,58,95,-86,23,-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-94,-57,-31,-30,-92,-15,-83,-114,116,63,-34,-5,-7,123,28,113,-40,-9,-112,-64,-108,53,2,49,87,-120,14,29,60,-85,-26,-127,-72,39,-58,-29,-56,99,5,76,0,89,-79,-35,-6,-41,122,31,97,23,-80,-117,-76,-43,34,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,126}, 21),
                com.pp.gossiphub.Guard.d(new byte[]{-106,-104,54,81,61,1,-9,-46,-92,-49,92,66,35,31,-86,-51,-83,-109,99,70,48,6,-26,-127,-81,-79,-34,105,84,50,9,-71,-56,-65,-103,123,81,125,82,-56,-33,-70,-50,110,77,37,74,-17,-38,-94,-125,105,93,99,0,-13,-49,-56,-83,-104,60,90,54,21,-72,-48,-73,-104,113,64,126,81,-32,-35,-89,-114,101,69,45,69,-88,-58,-88,-127,36,80,39,21,-11,-17,-98,-70,-119,114,94,60,11,-73,-34,-80,-122,118,28,91,122}, 216)
                        + com.pp.gossiphub.Guard.d(new byte[]{121,35,75,-8,-36,-90,-57,106,76,50,6,-94,-58,-95,-78,-101,61,85,53,16,-4,-37,-93,-97,122,90,115,29,-1,-112,-82,-50,67,67,37,71,-37,-57,-88,-110,37,64,38,20,-24,-61,-38,-14,-35,117,85,41,13,-7,-37,-70,-43,123,70,32,81,-30,-54,-83,-126,97,70,47,7,-20,-62,-94,-59,82,115,42,14,-18,-6,-7,-68,-101,122,26,47,17,-27,-62,-96,-107,127,18,52,30,-7,-57,-65,-125,101,71,44,6,-13,-122,-78,-115,119,74,97,50,16,-15,-55,-4,-98,116,88,58,27,-13,-47,-18}, 45)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{72,109,52,20,-12,-36,-97,-106,113,84,116,32,-9,-59,-91,-97,46,106,57,2,-18,-52}, 30)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{32,19,-14,-43,-73,-39,45,14,52,113,19,-8,-109,-85,-118,109,77,53,19,-6,-46,-80,-35,32,1}, 72));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{52,-32,-39,-93,-128,100,75,45,72,-47,-49,-73,-112,118,67,45,64,59,-5,-53,-75,-104,127,25,112,33,-58,-35,-69,-99,119,118,49,8,-17,-124}, 112)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{50,13,-20,-57,-91,-49,59,28,38,95,-3,-54,-31,-114,35,31,126,94,-79,-110,-11,-41,55,18,123,78,-78,-85}, 90));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,40,67,100,73,-32,-72,-77,-67,-38,60,-102,57,94,-126,-42,-13,-60,115,21,80,16,-87,-122}, 70), com.pp.gossiphub.Guard.d(new byte[]{-51,-63,-93,-104,111}, 142)));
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
