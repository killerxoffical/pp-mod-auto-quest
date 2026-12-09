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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-117,-19,-39,92,82,53,85,-90,-125,-32,-57}, 187));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-112,-120,-2,-71,121,88,122,75,-88,-123,-32}, 160));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{90,124,28,92,-62,-32,-127,-71}, 20).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-18,-16,-112,-48,78,116,21,45}, 160) : com.pp.gossiphub.Guard.d(new byte[]{-15,-115,-82,84}, 163);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{66,-90,-112,-117,-117,110,12,121,90,-69,-98}, 114);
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
    private LinearLayout detailFeaturesList, detailRunWrap, detailLockedWrap, detailPriceRows, detailBanFixWrap, detailSaveBackupWrap, settingsResetCard;
    private Button btnDetBuyTg, btnDetActivateKey, btnBanFixTool;
    private volatile boolean verifyingLicense = false;

    private final List<GameEntry> catalogGames = new java.util.concurrent.CopyOnWriteArrayList<>();
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{-7,-46,-81,-120,115,73,48,22,-28,-41,-69,-127}, 158);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-60,-51,-78,-109,-106,110,29,20,26,-24,-37,-73,-123}, 131);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-45,-13,-111,126,72,62,29,-16,-41,-72,-111,96,28,54,31,-4,-35,-92,-100,99,75,59,10,-24,-44}, 128);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-12,-65,90,97,112,-115,14,15,-20,-86,105,93,33,17,-29,-123,-119,-116,102,1,16,62,16,-8,-48}, 150);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{69,121,26,32}, 23);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-94,-100,-31}, 147);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{-30,-57,-75,-99,97,93,49,27,-25,-62,-94,-77}, 150),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{114,37,60,11,-17,-43,-81,-125,57,110,50,4,-4,-46,-70,-111,112,68,38,1,-29}, 33))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{72,82,58,24,-11,-35,-9,-126,122,20,37,23,-29,-39,-87,-105,45,77,59,26,-87,-63,-87,-110,96,67,49,11,-11,-39,-111,-2,-83,112,94,59,10,-3,-105,-78,-102,99,93,62,30,-15,-53,-18,-116,98,79,106,0,-26,-44,-78,-124,104,79,98,21,-24,-6,-98,-78,-102,125,83,58,17,-10,-38,-11,-92,67,18,29,56,-33,-114,-116,-68,64,4}, 29))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-34,-62,-80,-116}, 155), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{41,78,-83,-58,-30,-23,99,4,113,0,89,-95,-35,-6,-42,122,31,103,23,-80,-68,116,-109,52,31,48,72,-123,-51,-22,-54,-86,73,110,125,-26,-125,-6,-125,36,19,32,120,127,61,-34,-37,-18,-71,88,113,97,-11,-109,-44,-110,55,30,-17,14,-85,-65,107,-118,47,16,39,65,-126,-60,-27,-3,97,6,57,62,91,-74,27,-70,-33,15,87,112,75,-12,-107,-43,-111,54,14,-18,13,-86,-115,-86,-50,15,71,96,115,-28,-124,-61,-127,38,55}, 201),
                com.pp.gossiphub.Guard.d(new byte[]{38,-25,-47,-91,-101,116,71,111,35,-30,-56,-82,-54,-21,-88,-45,70,-57,-42,-84,-107,114,69,31,57,28,-15,-34,-87,-43,56,71,36,28,-9,-42,-95,-47,54,15,0,2,-30,-122,-104,-122,103,83,102,22,-31,-41,-73,-111,32,120,75,52,24,-2,-55}, 118))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-23,-92,79,118}, 139));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{96,9}, 64) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-117,100,77,103,36,-22,-53,-80,-106,100,82,31,13,8,-11,-49,-65}, 203));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-62,35,-114,34,71,-95,-1,-104,-30,-100,61,23,57,94,-87,-42,-13,-13,115,20,105,-48,-17,-120,-11,-116,44,43,41,78,-73,-58,-29,-15,99,5,76,0,89,-87,-35,-6,-60,122,31,124}, 70), com.pp.gossiphub.Guard.d(new byte[]{119,72,-64,-26,-108,-88,67,90,30,14,57,-40,-17,-117,-67,83}, 70))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{97,45,5,-19,-55,-52,-74}, 36) : com.pp.gossiphub.Guard.d(new byte[]{47,72,-95,-52,-19,-44,105,14,69,6,-93,-106,-93,-60,63}, 207)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-35,-71}, 184) : com.pp.gossiphub.Guard.d(new byte[]{52,27}, 86);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{124,76,43,37,-11,-39,-71,-111}, 29), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{112,111,126,49,-44,-21}, 32));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{32,71}, 86));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,73,-6,-97,-49,-105,48,50,52,85,-70,17,-80,-55,27,77,106,91,-22,-114,-55,-121,32,13,-28,3,-92,-92,-96,-7,-37,125,26,119,26,-65,-122,119,-106,51,28,51,84,-75,-48,-24,-17,109,10,99,-54,-23,-114,-62,-122,34,41,35,68,-82,-64,-103,-32,-99,58,46,58,95,-90,-41,-16,-4,116,21,122,17,-73,-94,-82,-53,19,-117,42,79,-98,-57,-31,-28,100,5,112,1,-89,-98,-34,-5,-44}, 189), com.pp.gossiphub.Guard.d(new byte[]{-117,-98,113,91,116,26,-4,-111,-65,-99,46,78,62,14,-21,-35,-83,-57,103,5,42,6,-11,-127,-95,-68,-99,114,73,53,14}, 216)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-39,-67,92,125,91,-7,-98,-24,-106,51,25,51,84,-81,-48,-23,-23,109,10,115}, 64), com.pp.gossiphub.Guard.d(new byte[]{18,98,37,-59,-55,-9,-98,-71}, 35)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,112,1,-90,-120,-34,-5,-5,123,28,113}, 132), com.pp.gossiphub.Guard.d(new byte[]{110,53,28,-12,-103,-111,-103}, 61)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,104,63,88,-71,-36,-4,-5,121,30,127,-42,-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,82,6,-93,-102,-93,-60,8,64,25,118,29,-69,-74,-70,-33,7}, 130), com.pp.gossiphub.Guard.d(new byte[]{31,9,-1,-40,-84,-110,54,116,55,16,-3,-60,-66,-101}, 92)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-124,-63,-26,-11,-98,59,20,59,92,-89,-40,-15,-58,-75,84,117,90,-15,-106,-15,-114,43,2}, 196), com.pp.gossiphub.Guard.d(new byte[]{-2,-80,-117,103,90,52,13,-77,-4,-80,-99,106}, 186)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-14,-104,-78,-38,51,115,61,21,-9}, 151));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,105,-19,-118,-27,-118,46,47,39,64,-126,-60,-27,-48}, 176), com.pp.gossiphub.Guard.d(new byte[]{97,46,3,-24,-52,-97,-97,-103,120,73,63,10,-21}, 36)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{23,-7,-38,-77,-75,115,94,51,24,-4,-127,-83,-126,97}, 121));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,114,23,-80,-117,-76,-43,42,81,118,124,-18,-118,-45,-117,44,23,40,65,-74,-59,-29,-18,98,7,97}, 154), com.pp.gossiphub.Guard.d(new byte[]{-105,-121,118,87,52,13,-13,-60}, 199)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-62,-65,-4,-97,28,25,56,121,-70,-43,-42,-41,118,51,112,19,-112,-115,-84,-19,46,73,74,75}, 32));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,119,28,-67,-124,-71,-34,47,86,115,103,-13,-107,-50,-112,41,16,45,74,-69,-54,-18,-27,103,0,100,-60,-29,-124,-23,-128,-39,33,93,122,77,-6,-98,-43,-105,48,47,52,85,-83,-47,-10,-53,-82,77,106,126,-22,-113,-8,-121,33,36,36,69,-86}, 159), com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-90,-127,111,87,41,67,-46,-64,-77,-84,-119,114,78,63}, 138)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-8,-71,-6,-107,22,23,54,115,-80,-45,-48,-51,108,45,110,9,-118,-117,-86,-25,36,71,68,65}, 26));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,82,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-34,-118,47,22,39,64,-116,-60,-27,-54,97,7,50,62,91,-125,27,-70,-33,60,87,113,125,-12,-107,-30,-111,54,16,-18,13,-86,-66,-86,-49,56,71,97,100,-28,-123,-22,65,98,25,44}, 153), com.pp.gossiphub.Guard.d(new byte[]{89,75,61,22,-30,-48,-12,-78,113,82,63,26,-32,-39,-20,-51,42,101,39,4,-19,-123,-128,-122,116,72,35,58,94,127,58,73}, 26))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,26,39,64,-110,-60,-27,-27,97,6,23,-2,29,-70,-82,-70,-33,40,87,113,116,-12,-107,-6,81,114,41,92}, 106), com.pp.gossiphub.Guard.d(new byte[]{77,84,59,21,-70,-16,-74,-41,-12,-77,-58}, 30))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,64,-9,-112,-11,-108,53,13,49,86,-102,14,-83,-54,12,74,111,70,-25,-127,-62,-124,37,37,33,70,77,62,-35,-6,-12,122,31,116,23,-80,-73,116,-109,52,27,48,73,-80,-51,-22,-45,106,15,91,7,-95,-70,-92,-59,60,65,102,111,30,-70,-79,-69,-36,56,-104,55,80,-77,-44,-11,-51,113,22,103}, 186), com.pp.gossiphub.Guard.d(new byte[]{18,13,-27,-2,-51,-72,-36,126,84,45,29,-27,-106,-76,-44,101,83,61,25,-21,-114,-88,-127,106,67,37,72,-26,-56,-95,-60,115,67,50,19,8,-15,-49,-72,-43}, 66))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,79,-28,-123,-4,-127,38,39,94,123,111,-5,-99,-58,-104,49,8,53,82,-93,-46,-10,-3,111,8,108,-52,-21,-116,-36,-120,33,8,37,66,-87,-62,-25,-11,-97,57,48,60,93,-83,-39,-1,-16,-74,85,115,95,50,-47,-10,-22,110,11,89,11,-83,-92,-88,-63,49,69,98,83,-30,-122,-57,-65,-40,45,-100,59,92,-96,-40,-15,-46,117,19,84,-46,-15,-106,-10,-114,43,0,43,77,-114}, 167), com.pp.gossiphub.Guard.d(new byte[]{29,13,-8,-39,-66,-121,117,66,101,9,-10,-47,-75,-64,-99,123,29,61,15,-70,-43,-67,-106,101,65,116,69,-78,-46,-72,-114,124,76,47,31,-17,-37,-69,-55}, 77))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,17,58,95,-90,-41,-16,-51,116,21,65,17,-73,-80,-82,-53,50,75,108,89,-24,-128,-53,-123,34,2,-30,1,-90,-71,-34,-6,-3,123,28,70,24,-80,-67,117,-108,53,28,49,87,-120,-50,-21,-34,107,13,78,8,-95,-114,-91,-62,60}, 125), com.pp.gossiphub.Guard.d(new byte[]{-111,-127,-116,109,74,51,9,-2,-54,-8,-109,121,21,58,28,-26,-111,-67,-114,122,78,36,69}, 193))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,1,67,101,108,-32,-71,-111,-67,-38,37,90,127,109,-9,-112,-21,-108,53,59,49,86,-89,-50,-22,-31,107,12,86,-56,-25,-128,-31,-124,36,42,33,70,79,-2,-101,-29,91,122,31,97,23,-80,-81,-76,-44,31,81,118,116,-18,-118,-53,69,-92,-121}, 70), com.pp.gossiphub.Guard.d(new byte[]{-9,-95,-105,112,68,38,0,-22,-116,-86,-119,106,71,50,8,-15,-118,-19,-52}, 180))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,57,74,111,127,-25,-128,-62,-124,37,10,-31,0,89,-89,-35,-6,-31,122,30,85,23,-80,-82,-76,-44,21,-97,-2,-63}, 77), com.pp.gossiphub.Guard.d(new byte[]{-123,-100,115,93,59,31,-9,-113,-89,-125,34,5,100}, 214)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{121,34,2,-3,-47,-67,-122,120,83,46,26,-28,-61,-91,-54,111,73,46,10,-32,-64}, 56) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,127,122,-10,-109,-5,-109,52,15,48,73,-92,13,-84,-51,44,73,111,96,-26,-125,-46,-125,37,32,32,121,86,61,19,123,-102,63,18,55,81,-104,-44,-11,-62,113,22,112,14,-85,-127,-85,-52,54,72,97,111,37,12,-93,-60,51,64,25,73,29,-70,-68,-70,-33,48,-105,54,83,-113,-45,-12,-49,112,8,82,13,-86,-107,-86,-49,15,-114}, 92),
                com.pp.gossiphub.Guard.d(new byte[]{36,-31,-41,-89,-103,106,89,109,45,-5,-38,-23,10,-121,-124,101,38,-15,-51,-74,-109,-102,62,122,61,22,-1,-54,-8,-47,54,114,33,26,-10,-44,-93,-49,38,99,35,75,-58,-58,-81,-114,104,12}, 116))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-43,124,29,114,-44,-8,-111,-26,-107,51,50,50,87,-113,15,-82,-53,32,75,108,87,40,-57,-32,-51,100,5,102,1,-89,-98,-34,-5,-44,-69,90,127,127,-9,-112,-36,-108,53,46,49,86,-79,-50,-21,-36,-85,74,111,81,-25,-128,-9,-124,36,37,-31,-57,-81,108,88,42,18,-1,-50,-8,-74,102,69,115,83,114,23,118,15,-88,-110,-84,-52,21,73,111,96,38,-59,-30,-12,98,6,71,63,88,-77,28,-69,-36,43,88,113,73,-11,-110,-21,-110,54,61,47,72,-110,12,-85,-52,26,-120,-111,-74,109,75,45,7,-58,-63,-40,-65,-35,-4,-99,-30,-103,63,48,54,83,-117,-45,-12,-9,112,9,100,-51,-20,-115,-35,-119,46,25,38,67,-125,-61,-28,-64,-96,127,24,123,28,-68,-67,-71,-34,1,86,115,80,-13,-107,-42,80,111,8,103,12,-83,-108,-87,-50,55,70,99,72,-29,-123,-58,-128,-39,54,93,121,95}, 63),
                com.pp.gossiphub.Guard.d(new byte[]{-24,-86,-118,46,80,46,15,11,-66,-46,-82,-37,116,92,47,87,-32,-36,-89,-102,102,94,34,80,-82,-7,-83,-101,42,14,24,21,-29,-45,-83,-122,117,1,1,47,14,-70,-100,-70,-104,118,78,50,86,-31,-37,-13,-105,105,64,35,1,-1,-55,-21,-115,104,69,34,21,-87,-124,-77,-112,104,67,90,45,93,-70,-101,-87,-100,108,66,38,85,-13,-58,-69,-107,117,92,110,11,-27,-39,-71,-99,38}, 166)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-52,101,3,78,2,-89,-112,-33,-8,-39,124,29,101,25,-66,-88,-74,-45,43,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,100,95,-32,-71,-73,-67,-38,51,90,126,117,-9,-112,-54,84,115,21,118,16,-87,-79,-83,-54,52,-118,41,78,-90,-58,-29,-37,99,4,108,0,89,-96,-35,-6,-4,122,31,96,23,-79,-78,116,-109,52,3,48,73,-101,13,-84,-51,47,73,110,89,-26,-125,-47,-125,36,13,32,120,121,61,-34,-37,-18,-71,88,113,115,-11,-110,-5,-110,54,61,47,72,-94,12,-85,-52,34,72,96,109,-27,-126,-21,-126,38,39,-97,62,91,-82,-37,-4,-18,120,17,81,21,-78,-101,114,-111,54,58,46,75,-68,-53,-20,-37,104,0,65,-59,-28,-123,-18,-127,39,18,94,123,78,-5,-100,-52,88,119,16,108,20,-75,-98,-79,-41,8,78,104,72}, 40),
                com.pp.gossiphub.Guard.d(new byte[]{80,85,48,26,-79,-47,-84,-115,98,89,37,30,-87,-63,-76,-58,118,80,49,11,-30,-44,-45,-89,-35,112,84,57,18,-3,-45,-10,-127,123,19,99,81,-12,-54,-72,-124,111,78,100,73,-59,-46,-86,-111,109,14,38,4,-10,-10,-35,-72,-36,119,85,62,17,-7,-106,-68,-121,51,80,61,31,-20,-59,-88,-120,37}, 21))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,25,42,79,-97,-57,-32,-30,100,5,106,-63,-32,-71,-122,-67,-38,48,90,127,74,45,22}, 109), com.pp.gossiphub.Guard.d(new byte[]{-112,-117,102,78,90,58,93,-11,-43,-32,-39}, 195)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{66,97,112,35,-58,-3}, 18));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-96,-55}, 128) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{109,40,5,-30,-122,-127,-123,112,74,35,15,30,-20,-39}, 42));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{119,27,55,-46,-5,-122,-96,74}, 52)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-32,-87,-117,98,86,40,14,24,-66,-7,-75,-120,106,85,57,14}, 166), com.pp.gossiphub.Guard.d(new byte[]{61,-11,-39,-72,-111,112,86,48,88,-69,-102}, 126));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-8,-74,-105,100,66,117,49,-3,-43,-72,-98,106}, 186), com.pp.gossiphub.Guard.d(new byte[]{75,95,45,92,-40,-46,-68,-101,124}, 31));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,14,74,110,101,-25,-128,-22,-124,37,28,33,70,106,-2,-102,-47,-101,60,38,56,81,-87,-43,-14,-34,-78,81,118,120,-18,-118,-53,-117,44,7,40,65,-66}, 77), com.pp.gossiphub.Guard.d(new byte[]{-6,-67,-106,127,25,20,30,-11,-48,-70,-128,119,66}, 189)), com.pp.gossiphub.Guard.d(new byte[]{70,-75,-11,-80,-122,120,70,42}, 118));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-120,111,77,54,64,57,-14,-46,-67,-113,115,87,63,87,-46,-36,-89,-125,126,80,41}, 197));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{106,88,59,28,-9,-46,-79,-55}, 26) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,53,68,100,99,-31,-122,-96,126,-99,58,33,58,94,-97,-41,-16,-32}, 71), com.pp.gossiphub.Guard.d(new byte[]{49,-19,-50,-76,-1,-67,117,89,56,17}, 99)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,87,-6,-98,-39,-105,48,13,52,84,-97,-47,-10,-16,-82,77,106,110,-22,-114,-59,-121,32,10,36,69,-68,-63,-26,-54,-98,58,49,59,92,-95,-40,-16,-15,117,18,107}, 189), com.pp.gossiphub.Guard.d(new byte[]{51,-1,-64,-67,-103,44,106,41,10,-19,-44,-75}, 113)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,29,46,75,-78,-53,-20,-18,104,1,126,5,-93,-92,-94,-57,40,127,25,80,28,-67,-126}, 113), com.pp.gossiphub.Guard.d(new byte[]{-114,-120,99,122,80,46,25,-24}, 194)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-2,106,14,72,-57,-26,-125,-41,67,98,7,112,63,88,-94,-36,-3,-37,121,30,104,22,-77,-102}, 45), com.pp.gossiphub.Guard.d(new byte[]{109,32,29,-16,-126,-25,-64,-83,123,89,57,30,-9}, 38)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{97,49,31,-9,-42,-94,-114,99,13,100,43,-56,-59,-87,-124,109,72,43,13,-25,-40,-11,-21,-41}, 53), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,121,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-47,111,8,99,12,-83,-107,-87,-50,47,-122,37,66,-106,-62,-25,-56,-97,57,48,60,93,-123,-39,-2,-55,118,19,65,19,-75,-68,-80,-55,17}, 190), com.pp.gossiphub.Guard.d(new byte[]{93,82,50,15,-5,-38,-84,-41,87,81,57,26,-4}, 30)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,120,-18,-118,-53,-117,44,7,-24,7,-96,-99,-92,-59,60,65,102,111,30,-70,-79,-69,-36,3,-104,55,80,-128,-44,-11,-62,113,23,78,14,-85,-124,101,68,-89}, 177), com.pp.gossiphub.Guard.d(new byte[]{63,-18,-53,-69,-117,111,6,34,5,-18,-57,-78,-50,-47,48}, 108)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-5,-77,-119,119,65}, 168));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-25,-99,-112,-110,120,75,57,5,-17}, 127));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,45,39,64,-83,-60,-27,-48,97,6,1,62,91,-101,-37,-4,-47,-72,87,112,98,-12,-108,-43,-111,54,1,-18,13,-86,-72,106,-119,46,21,38,67,-70,-61,-28,-26,96,57,6,61,91,-100,-38,-1,-48,119,17,88,20,-75,-118,113,-112,41,22,45,74,-76,-54,-17,-15,103,1,72,4,-91,-73,97,-128,-39,11,93,122,75,-6,-98,-39,-105,48,29}, 106), com.pp.gossiphub.Guard.d(new byte[]{-14,-71,-79,-99,61,115,53,22,-16,-42,-78,-42,82,85,62,23,-30,-112,-23,-50,65,69,40,15,-25,-37,-94}, 161)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-42,-128,-40,25,93,122,85,54,25,-72,-47,60,85,115,126,-14,-105,-32,-113,40,19,44,77,-115,-55,-18,-33,-90,69,98,112,34,-63,-26,-19,-98,59,2,59,92,-98,-40,-15,-50,117,19,84,18,-73,-104,-81,-55,0,76,109,82,41,-56,-31,-34,101,3,78,2,-89,-65,-33,-7,-16,124,29,117,25,-66,-119,-74,-45,11,83,116,79,-16,-119,-10,77,108,13,122,9,-82,-104,-90,-61,47,67,101,108,-32,-71,-114,-67,-37,28,90,127,78,55,-42,-13,-31,115,20,97,16,-87,-118,-83,-53,12,-118,41,78,-104,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-47,-70,89,126,98,-10,-109,-28,-109,53,48,48,73,-90}, 112), com.pp.gossiphub.Guard.d(new byte[]{-59,-47,-65,-50,121,67,107,24,-20,-50,-75,-125,118,76,99,5,-32,-51,-38,-83,-47,60,75,40,16,-5,-46,-91,-43,50,19,32,20,-15,-61,-70,-124,97,78,106,5,-31,-60,-93,-117,119,70}, 145)));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-31,99,5,76,0,89,-79,-35,-6,-59,122,31,114,-41,-10,-109,-20,-109,53,54,48,73,-111,-51,-22,-44,106,15,74,7,-96,-99}, 38), com.pp.gossiphub.Guard.d(new byte[]{13,59,-38,-119,-101,-94,82,113,13,45,-59,-14}, 76)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,24,52,85,-84,-47,-10,-40,110,11,114,-53,37,9,4,6,-24,-62,-79,-126,101,68}, 119), com.pp.gossiphub.Guard.d(new byte[]{124,46,0,-22,-39,-86,-115,108,8,104,70,101,2,110,2,-89,-98,-33,-8,-54,124,29,100}, 48))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-81,-56,33,76,109,84,-23,-114,-59,-122,35,22,35,68,-65,0,-35,-40,-17,-68,-2,-76,-98,116,94,37,29}, 79) : com.pp.gossiphub.Guard.d(new byte[]{88,82,60,22,-16,-53,-65,-42,-9,-78,-63,82,113,22,99,14,-85,-110,-85,-52,11,72,97,84,-27,-126,-3}, 29));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-55,-91}, 172) : com.pp.gossiphub.Guard.d(new byte[]{-46,-95}, 176);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{38,22,-11,-5,-81,-125,111,71}, 71), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{33,13}, 68).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{-64,-59,-72,-124,108,70,40,8,-85,-34,-90,-56,66,72,34,8,-22,-47,-87}, 147) : com.pp.gossiphub.Guard.d(new byte[]{83,116,93,-16,-119,-16,-115,42,41,42,79,-70,-57,-32,-37,-92,67,100,76,-32,-71,-128,-67,-38,44,90,127,70,55,-42,-13,-18,115,20,111,16,-87,-100,-83,-53,10,-118,41,78,-66,-58,-30,-5,99,5,70,0,89,-123,-35,-5,-4}, 179)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-40,115,20,111,16,-87,-84,-83,-54,57,74,111,86,39,-58,-29,-9,-93,66,103,103,31,-72,-65,-68,-35,42,89,127,112,-10,-109,-56,-109,52,14,-16,15,-88,-126,-84,-52,13,73,110,114,-26,-126,-49,-125,36,9,32,120,117,61,-36,-3,-62,121,30,121,22,-78,-85,115,-110,55,26,47,72,-67,-52,-19,-43,105,14,107,6,-93,-108,-93,-59,12,64,25,122,29,-70,-109,122,-103,62,34,54,83,-92,-45,-12,-43,112,8,73,-51,-20,-115,-32,-119,46,25,38,67,-76,-61,-28,-51,96,56,57,61,90,-77,-38,-4,-36}, 54), com.pp.gossiphub.Guard.d(new byte[]{35,-8,-57,-71,-113,99,10,43,13,-13,-47,-96,-127,109,2,4,14,24,-14,-44,-81,-109,58,31,120,53,-9,-37,-77,-97,115,17,49,1,-9,-39,-91,-122,111,7}, 112)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{24,29,-3,-37,-68,-103,117,75,109,-116,45,63,41,78,-73,-58,-29,-42,99,5,70,-64,31,-72,-113,-68,-36,17,89,126,96,-10,-110,-33,83,114,23,105,15,-88,-109,-84,-51,13,73,110,70,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46}, 85), com.pp.gossiphub.Guard.d(new byte[]{29,29,-9,-41,-15,-74,99,65,44,24,-30,-60,-82,-56,75,73,34,11,-93,-51,-81,-64,-78,119,83,53,22,-13,-61,-67}, 85))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{15,-17,-33,-72,-108,99,94,10,28,-6,-42,-76,-81,109,91,47,14,-25,-49}, 124), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-59,-95,-111,114,94,37,24,-48,-58,-92,-120,110,117,43,29,-27,-60,-87,-127}, 182), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,-121,105,73,107,37,-57,-119,-25,-85,108,74,42,15,-24,-38,-38,-2,29,-70,-82,-70,-33,40,87,113,114,52,-45,-12,-61,112,8,69,13,-86,-68,-86,-50,3,71,96,85,36,-61,-28,-3,96,57,0,61,91,-124,-38,-1,-17,119,16,107,20,-76,-83,113,-112,40,4,-32,12,-84,-127,105,-120,33,10,37,66,-67,-62,-25,-48,95,126,27,67,27,-67,-76,-72,-47,57,85,114,77,-14,-105,-6,79,110,11,89,11,-84,-103,-88,-63,52,69,99,100,34,-63,-26,-12,-98,59,3,59,92,-87,-40,-16,-15,-75,84,117,116,-15,-106,-9,-114,43,0,43,77,-114}, 207), com.pp.gossiphub.Guard.d(new byte[]{-42,-44,-72,-98,58,118,22,86,-74,-31,-75,-125,50,89,57,11,-22,-56,-94,-53,104,92,42,5,-22,-64,-28,-126,112,68,33,127,74,-80,-119,-93,-38,109,87,119,4,-16,-57,-89,-99,99,85}, 158)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-123,-123,111,79,105,39,-63,-32,-27,6,-125,-128,97,45,22,-16,-44,-79,-110,96,92,120,-105,48,32,52,85,-94,-47,-10,-35,110,10,75,-53,-22,-113,-29,-121,33,40,36,69,-80,-63,-25,-44,-98,59,35,59,92,-90,-40,-15,-12,-75,84,117,64,-15,-105,-60,-114,43,59,43,77,-126,8,-89,-64,35,68,100,101,-31,-122,-87,-66,-37,34,91,124,85,-8,-112,-47}, 205), com.pp.gossiphub.Guard.d(new byte[]{7,7,-23,-55,-21,-91,79,110,103,-124,5,6,-29,-92,109,79,94,42,20,-14,-36,-6,-101,109,85,52,25,-15,-109,-95,-123,113,86,61,77,-6,-62,-71,-128,106,75,35}, 79))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{100,4,73,104,1,99,5,-94,-99,-94,-57,21,127,24,111,28,-68,-67,121,-104,49,28,53,83,-98,-46,-9,-33,111,8,115,12,-83,-126,-87,-49,0,70,99,86,-29,-123,-58,64,50,-9,-45,-75,-106,115,67,61,87,118,19,78,19,-76,-113,-80,-55,36,77,106,89,-22,-114,-49,71,102,3,118,3,-91,-86,-96,-7,-23,125,27,80,-38,-7,-98,-17,-106,50,57,51,84,-124,-48,-24,-29,109,10,123,10,-81,-105,-89,-64,45,-124,35,68,-92,-64,-104,-39,-99,58,46,58,94,-97,23,-74,-45,38,83,117,112,-16,-119,-37,-115,42,20,42,78,-105,-57,-31,-30,-92,67,100,78,-32,-71,-128,-67,-38,55,90,126,127,55,-44,-43,-32,-77,82,119,66,-17,-119,-58,-116,45,61,41,79,-116,-58,-29,-44,-93,66,103,124,31,-72,-125,-68,-36,5,89,126,96,-10,-109,-22,-109,53,46,-16,15,-88,-121,-84,-51,58,73,110,77,-26,-125,-12,67,98,6,106,-14,30,-70,-105,123,-102,63,20,55,80,-85,-44,-11,-62,-79,80,105,113,-19,-117,-58,-118,47,7,39,64,-69,-60,-27,-56,-95,64,25,75,29,-70,-117,-70,-33,42,87,113,114,52,-45,-12,-37,112,8,67,13,-86,-124,-86,-49,54,71,96,77,-28,-124,-59,-127,38,45,-98,61,90,-99,-38,-1,-44,119,16,107,20,-75,-126,113,-112,41,56,45,75,-118,-54,-17,-38,103,1,66,-60,-29,-124,-18,-128,-39,32,93,122,87,-6,-98,-33,86}, 43),
                com.pp.gossiphub.Guard.d(new byte[]{113,45,1,-19,-126,-114,-82,-45,62,112,53,21,-13,-44,-79,-115,115,21,55,28,-1,-63,-68,-118,122,72,32,18,-86,-63,-95,-125,99,86,100,23,-22,-60,-32,-67,-117,127,94,55,31,-71,-47,-76,-103,123,20,-79,-14,5,-112,-66,-101,100,79,32,6,-16,-120,-77,-121,117,4,55,10,-32,-44,-97,-83,-115,115,79,122,77,-75,-126,-10,-127,125,94,55,2,-80,-37,-95,-51,126,78,37,25,-19,-55,-26,-111,108,70,98,17,-31,-15,-37,-79,-35}, 38)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,66,28,-68,-69,-71,-34,37,86,115,76,51,-46,-9,-29,-81,78,107,84,-21,-116,-9,-120,33,12,37,67,-120,-62,-25,-48,-97,57,48,60,93,-123}, 159), com.pp.gossiphub.Guard.d(new byte[]{14,54,-41,-5,-123,-43,50,19,1,36,-64,-1,-127,-65,88}, 90)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-64,96,57,16,61,90,-92,-38,-1,-48,-73,86,115,97,-13,-108,-7,-112,40,35,45,74,-108,-54,-17,-42,103,0,80,4,-92,-81,-95,-58,-32,-66,-107,-120,-98,118,92,63,5,-9,-40,-3}, 175), com.pp.gossiphub.Guard.d(new byte[]{-61,-16,-48,-87,-99,120,78,121,57,-13,-37,-68,-102,51,26,5,21,-29,-53,-86,-98,106,71,96}, 128))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-93,-48,-23,-48,109,10,76,10,-81,-112,-89,-63,2,68,101,74,-31,-121,-78,-66,-37,36,-101,58,95,-117,23,-74,-45,3,83,117,118,-16,-119,-32,77,108,13,102,9,-82,-104,-90,-61,60,67,101,108,-32,-71,-102,-67,-38,37,90,127,72,-9,-112,-22,-108,53,22,-15,16,-87,-120,-83,-53,12,74,111,126,-25,-127,-60,-124,37,10}, 211), com.pp.gossiphub.Guard.d(new byte[]{11,19,-25,-49,-32,-109,-105,126,89,53,9,-4,-104,-109,-109,97,85,58,30,-30,-112,-23,-50,74,77,38,15,-6}, 68))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,113,-13,-108,-7,-112,41,28,45,74,-75,-54,-17,-17,103,0,109,-60,-29,-124,-44,-128,-40,19,93,122,84,-6,-97,-26,-105,48,42,52,85,-84,-47,-10,-35,110,11,91,-53,-22,-113,-37,71,102,3,66,3,-92,-117,-96,-7,-33,125,27,92,26,-65,-89,119,-106,51,12,51,84,-82,-48,-23,-9,109,11,70,10,-81,-67}, 182), com.pp.gossiphub.Guard.d(new byte[]{-2,-75,-123,105,9,7,9,-22,-52,-86,-122,34,98,33,43,31,-15,-45,-68,-38,63,24,2,6,-15,-43,-89,-105,98}, 173))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,107,63,89,-112,-36,-3,-56,121,31,92,22,-77,-85,-77,-44,46,80,105,108,45,-52,-19,-64,105,15,74,6,-93,-117,-93,-60,63,64,25,118,29,-69,-68,-70,-33,42,-105,54,83,-72,-45,-12,-39,112,8,67,13,-86,-116,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22}, 130), com.pp.gossiphub.Guard.d(new byte[]{22,24,-4,-63,-76,-48,78,77,57,5,-3,-49,-23,-82,107,73,36,16,-22,-52,-90,-64,-81,127,83,57,23}, 85))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,25,49,87,-126,-50,-21,-34,107,13,66,8,-95,-71,-91,-62,60,66,103,98,-33,-2,-101,-10,-101,61,52,56,81,-71,-43,-14,-51,114,23,120,15,-87,-86,-84,-51,56,-119,40,65,-86,-59,-30,-53,98,6,77,63,88,-70,28,-69,-36,32,88,112,105,-11,-109,-44,-110,55,43,47,73,-118}, 116), com.pp.gossiphub.Guard.d(new byte[]{-41,-36,-96,-113,121,69,37,13,-87,-40,-90,-120,96,72,99,1,-19,-49,-52,-69,-103}, 145)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,94,-27,-125,-60,-126,39,63,95,120,123,-4,-99,-16,89,120,17,65,21,-78,-115,-78,-41,23,79,104,76,44,-53,-20,-6,-88,71,96,112,-28,-123,-20,-127,38,32,94,123,117,-5,-100,-15,-104,49,9,53,82,-116,-46,-9,-49}, 168), com.pp.gossiphub.Guard.d(new byte[]{75,114,2,32,-60,-109,-107,-92,89,107,11,62,-84,-115,-22,-86,71,106,11,48,-54,-22,-106,-72}, 24)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-81,-119,107,65,4,3,-26,-63,-97,62,91,-92,-37,-3,-2,120,17,73,21,-78,-75,-78,-41,58,-113,46,75,-101,-53,-20,-41,104,1,65,5,-94,-126}, 137), com.pp.gossiphub.Guard.d(new byte[]{11,44,-13,-43,-73,-99,80,87,50,21,-77,-31,-76,-124,122,94,109,43,-2,-61,-83,-115}, 93))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{43,22,-11,-48,-52,-28,-46,51,79,116,20,-3,-104,-90,-123,96,70,48,20,-1,-55,-83,-62,61,26}, 67)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,57,83,116,79,-16,-119,-2,-115,43,38,42,79,-110,-57,-31,-28,100,4,93,1,-90,-95,-34,-5,-50,-69,90,127,89,-9,-112,-22,-108,53,31,49,86,-79,-50,-21,-21,107,12,113,-56,47,112,21,12,-20,-52,-92,-89,-98,121,92,117}, 86), com.pp.gossiphub.Guard.d(new byte[]{53,-21,-45,-76,-86,-97,113,28,31,31,-17,-47,-76,-109,53,28,5,34,-7,-33,-95,-117,74,77,44,11,-96}, 99))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-95,-100,115,86,54,94,-84,-115,-75,-50,-110,123,18,63,84,-82,-115,-17,-50,35,6,102,64,-93,-120,-1,-35,58}, 201)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-6,126,27,119,27,-68,-122,-72,-47,46,85,114,76,-14,-106,-49,-113,40,19,44,77,-72,9,-88,-63,19,69,98,77,-30,-121,-1,-65,-40,20,92,125,82,-7,-98,-24,-106,51,43,51,84,-82,16,103,58,-24,-64,-82,-115,123,73,42,79}, 65), com.pp.gossiphub.Guard.d(new byte[]{-102,-128,103,67,108,40,-27,-60,-91,-110,104,76,48,26,-94,-119,-108,-70,-110,120,91,41,27,-12,-111}, 208))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{63,2,-31,-60,-96,-56,62,31,59,64,-32,-55,-28,-115,102,71,32,10,-32,-44,-81,-125,120,80,80,55,19,-24,-45,-69,-102,115}, 87)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,87,17,-74,-124,-82,-53,51,75,108,81,-24,-127,-7,-123,35,60,34,71,-66,-1,-104,-17,92,123,28,76,24,-79,-104,-75,-46,44,82,119,121,-17,-120,-27,-116,45,21,41,78,-104,-58,-29,-37,-93,66,103,119,31,-71,-80,-68,-35,42,89,127,118,-10,-109,-2}, 148), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-122,96,13,3,13,-20,-64,-85,-114,103,73,100,32,-19,-52,-83,-86,-112,116,72,34}, 177))));

        setGuidesCard.addView(btnVpSetup);
        setGuidesCard.addView(space(6));
        setGuidesCard.addView(btnVpDevice);
        setGuidesCard.addView(space(6));
        setGuidesCard.addView(btnCommunity);
        sSec.addView(setGuidesCard);
        sSec.addView(space(10));

        settingsResetCard = new LinearLayout(this);
        settingsResetCard.setOrientation(LinearLayout.VERTICAL);
        settingsResetCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        settingsResetCard.setBackground(roundBox(0xFFFEF2F2, 14, 0xFFFECACA, 1));
        TextView srTitle = new TextView(this);
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-48,123,29,84,24,-79,-103,-75,-46,45,82,119,88,47,-50,-21,-57,107,12,118,8,-95,-77,-91,-61,14,66,103,88,-33,-2,-101,-49,91,122,31,121,23,-80,-118,-76,-43,63,81,118,81,-18,-117,-53,-117,44,17,-24,7,-96,-107,-92,-59,61,65,102,103,30,-70,-69,-69,-36,6,-104,-1,-92,122,91,39,91}, 62), com.pp.gossiphub.Guard.d(new byte[]{-57,-59,-83,-62,71,73,71,126,91,-68,-1,-65,-113,113,84,51,85,-58,-42,-95,-108,100,15,102,63,-29,-60,-66,-64}, 133))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{93,122,73,-6,-97,-26,-105,48,50,52,85,-86,-47,-9,-24,110,11,100,11,-83,-92,-88,-63,62,69,98,68,-30,-121,-2,-65,-40,45,92,124,122,-7,-98,-15,-106,50,51,51,84,-95,16,-81,-56,17,76,109,66,-23,-113,-54,-122,35,11,-29,-91,110,83,76,55,13,-68,-13,-69,-117,122,88,36,85,116,21,126,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-18,69,100,5,105,1,-90,-96,-34,-5,-23,123,29,84,24,-79,-114,117,-108,53,33,-15,16,-87,-113,-83,-54,52,74,111,69,-25,-128,-5,-124,37,37,33,70,71,62,-35,-6,-53,122,31,103,23,-80,-115,-76,-44,21,81,118,112,46,-51,-22,-12,106,14,73,7,-96,-105,100,75,-48,-50,-81,-85,-41,39}, 189),
                com.pp.gossiphub.Guard.d(new byte[]{39,-1,-36,-96,-115,102,73,47,74,-17,-57,-75,-58,100,71,55,11,-9,-59,-97,-78,-108,127,94,52,10,-3,-105,-66,-102,120,87,55,3,-29,-113,44,109,-104,11,56,12,-5,-62,-78,-59,67,76,49,18,-23,-17,-98,-107,-99,105,88,54,10,-73,-46,-76,-128,114,30,113,49,-21,-114,-124,-88,43,12,105,12,-30,-48,-84,-121,102,2,40,4,26,-16,-55,-75,-113,99,25,112,37,-7,-38,-96,-38,40}, 114)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-10,-103,63,58,54,83,-69,-45,-12,-49,112,9,102,-51,-20,-115,-31,-119,46,24,38,67,-111,-61,-27,-20,96,57,6,-3,-45,59,-38,-1,-39,119,16,106,20,-75,-97,-79,-42,49,78,107,107,-21,-116,-15,72,103,0,117,4,-91,-99,-95,-58,-57,126,26,91,27,-68,-90,120,-105,48,35,52,84,-109,-47,-10,-35,110,10,77,11,-84,-127}, 28), com.pp.gossiphub.Guard.d(new byte[]{29,1,-11,-63,-18,-87,105,93,35,10,-19,-121,-108,-128,119,70,54,65,-44,-16,-47,-79}, 82))),
                0xFFDC2626, 0xFFB91C1C, v -> showDeviceResetDialog());
        settingsResetCard.addView(srTitle);
        settingsResetCard.addView(srSub);
        settingsResetCard.addView(btnSetReset);
        settingsResetCard.setVisibility(Guard.isDeviceResetAllowed(this) ? View.VISIBLE : View.GONE);
        sSec.addView(settingsResetCard);
        sSec.addView(space(10));

        LinearLayout infoFoot = new LinearLayout(this);
        infoFoot.setOrientation(LinearLayout.VERTICAL);
        infoFoot.setPadding(dp(14), dp(12), dp(14), dp(12));
        infoFoot.setBackground(roundBox(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
        TextView tvVerInfo = new TextView(this);
        String accMail = getAccountEmail();
        tvVerInfo.setText(Guard.isAdminBuild()
                ? (com.pp.gossiphub.Guard.d(new byte[]{51,-11,-35,-90,-128,45,97,36,14,-20,-110,-25,-77,107,72,42,15,-24,-44,-38,-70,-35,93,88,57,28,-21,-60,-10,-35,85,95,62,81,-41,-50,-93,-120,127,11,31,7,-28,-56,-91,-114,97,71,98,-125,0,61,-98,-109,-109,59,118,54,31,-2,-40,-4,-2,82,66,33,74,-81,-2,-99,-52,71,98,25,72,-58,-62,-88,-115,109,2,55}, 114) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{28,123,-104,25,26,-9,-42,87,65,58,30,-11,-112}, 60) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{38,15,15,-1,-63,-92,-125,37,109,7,88,-95}, 44) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-11,111,9,64,12,-83,-123,-87,-50,57,70,99,113,-29,-124,-1,-128,-39,23,93,122,83,-6,-98,-43,-105,48,42,-18,-45}, 50), com.pp.gossiphub.Guard.d(new byte[]{-106,-107,118,91,38,28,-27,-118,-17}, 215)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,45,75,108,86,-24,-127,-21,-123,34,29,34,71,-121,-1,-104,-27,92,123,28,107,24,-79,-93,111,84,115,20,105,16,-87,-69,-83,-53,6,74,111,88,-25,-128,-6,-124,36,61,-31,-56,31,-71,-102,124,-101,60,24,56,81,-87,-43,-14,-34,114,23,110,15,-88,-86,-84,-51,50,-128,-62}, 78), com.pp.gossiphub.Guard.d(new byte[]{-113,-113,127,65,36,3,-91,-24,-84,-127,106,26,31,31,30,-24,-46,-84,-100,56,31,103,85,-48,-42,-92,-104,115,74,110,34,-30,-57,-77,-64,2}, 203)) +
                com.pp.gossiphub.Guard.d(new byte[]{18,2,-31,-118,-17,-66,93,12,7,34,-39,-120,-79}, 83) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{25,120,-107,22,23,-12,-45,80,68,57,3,-22,-115}, 57) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-73,-104,-98,108,80,59,18,-74,-4,-112,-55,50}, 189) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,1,72,4,-91,-115,-95,-58,-63,126,27,73,27,-68,-121,-72,-47,31,85,114,91,-14,-106,-35,-113,40,50,-20,11,-84,-101,-88,-63,17,69,98,101,-30,-121,-55,-65,-40,2,-100,59,92,-116,-40,-15,-58,117,19,82,18,-73,-104}, 42), com.pp.gossiphub.Guard.d(new byte[]{34,-30,-53,-92,-97,125,8,6,5,-26,-53,-74,-116,117}, 110))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-28,-107,50,36,50,87,-106,-49,-24,-28,108,13,85,-55,-24,-127,-2,-123,34,13,34,70,-115,-1,-104,-9,-100,61,18,57,95,-102,-42,-13,-36,-77,82,119,73,-17,-119,-46,-116,44,45,41,78,-100,-58,-30,-29}, 24), com.pp.gossiphub.Guard.d(new byte[]{46,-11,-36,-76,-100,124,23,57,0,-32,-109,-79,-99,117,78,32,1,-11,-123}, 125))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{11,55,-40,-30}, 89));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,-96,77,102,9,47}, 208));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,41,65,102,96,30,-69,-90,-69,-36,39,88,113,70,-11,-110,-21,-110,55,30,47,73,-113,-52,-19,-45}, 68), com.pp.gossiphub.Guard.d(new byte[]{-63,-55,-91,-119,113,71,39,5,-96,-39,-37,-68,-120,110,72,60,11}, 136))));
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
                com.pp.gossiphub.Guard.d(new byte[]{116,50,4,-10,-41,-30,-84,101,113,75}, 39), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-94,-56,-32,-21,101,2,113,2,-90,-85,-33,-8,-30,124,29,101,25,-66,-75,118,-107,50,29,50,86,-105,-49,-24,-59,108,12,75}, 203), com.pp.gossiphub.Guard.d(new byte[]{100,45,15,30,-22,-99,-111,-98,116,76}, 34)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-16,-102,62,53,55,80,-89,-44,-12,-7,113,22,80,14,-85,-109,-85,-52,11,-120,39,64,-85,-60,-28,-27,97,6,23,62,90,-99,27,-70,-33,52,87,112,93,-12,-108,-33,-111,54,8,-18,13,-86,-110,-86,-50,23,71,97,98,-28,-123,-39,-127,39,24}, 29), com.pp.gossiphub.Guard.d(new byte[]{41,-30,-62,-83,-97,99,71,47,71,-53,-64,-86,-106,34,110,6,25}, 111))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-5,-84,-116,120,22,26,58}, 186), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-64,-57,-88,-127,35,9,97,45,26,-16,-56}, 135), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-52,101,3,78,2,-89,-112,-33,-8,-62,124,29,119,25,-66,-120,-74,-45,29,-109,50,87,-66,-49,-23,-26,108,13,107,-55,-22,-89,-46,69,100,5,77,1,-90,-104,30,-67,-38,12,90,126,127,-9,-112,-5,-108,53,45,49,86,-80,14,-83,-54,30,74,110,111,-25,-128,-19,-124,37,28,-18,0,89,-104,-35,-6,-45,122,31,106,23,-80,-96,116,-109,52,36,48,73,-66,-51,-22,-43,-86,73,110,79,-26,-126,-61,-125,36,38}, 40), com.pp.gossiphub.Guard.d(new byte[]{17,18,26,-24,-44,-71,-116,58,116,55,19,-13,-107,54,115,-122,17,23,14,-29,-56,-20,-91,101,93,104,55,-13,-41,-89,-117,99,82,37,59}, 65))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-46,-109,52,27,48,73,-90,-51,-22,-44,-86,73,110,79,-26,-125,-5,-125,36,59,32,120,121,61,-36,-3,-62,121,30,123,-42,-11,-110,-8,-110,55,15,47,72,-105,-52,-19,-44,105,14,119,-58,-27,-126,-48,66,97,6,40,62,91,-94,-37,-4,-2,120,17,119,-43,-12,-107,-12,-111,55,40,46,75,-102,-53,-20,-51,104,0,65,-59,-28,-123,-24,-127,38,33,94,123,76,-5,-100,-11,-104,48,49,53,82,-69,-46,-12,-44,-81,78,107,123,-21,-115,-50,-120,33,8,37,66,-100,-62,-25,-33,95,126,27,108,27,-68,-121,-72,-47,62,-107,52,85,-121,-47,-10,-33,110,11,104,11,-83,-82,104,-121,32,28,36,69,-80,-63,-25,-40,94,125,26,105,26,-65,-122,-73,-48,18,84,117,74,-15,-105,-56,-114,43,4,43,77,-124,-56,-31,-34,-91,68,101,119,-31,-122,-128,-66,-37,52,91,125,126,56,-41,-16,-32,116,20,82,-47,-16,-119,-53,-115,43,38,42,79,-89,-57,-32,-37,100,5,87,1,-89,-110,-34,-5,-29,123,28,102,24,-79,-101,-75,-45,20,82,119,111,47,-50,-21,-7,107,12,121,8,-96,-89,-91,-62,43,-104}, 22),
                com.pp.gossiphub.Guard.d(new byte[]{-126,-124,122,88,34,5,-15,-124,-94,-114,109,0,89,59,28,-24,-50,-88,-100,107,23,112,85,-13,-58,-69,-107,117,15,44,8,-32,-60,-67,-57,40,101,51,28,-92,-62,-30,-111,108,126,80,125,19,-23,-102,-72,-101,99,95,35,21,-25,-41,-15,-119,96,91,63,76,-25,-61,-86,-115,105,85,32,68,-24,-57,-72,-64,-117,113,29,41,21,-10,-42,-69,-100,54,121,53,6,-4,-46,-72,-49,40,13,30,30,-28,-119,-86,-110,114,81,43,13,-15,-101}, 203)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,74,4,-91,-76,-95,-58,-41,126,27,99,-37,-6,-97,-51,-105,48,10,52,85,-70,-47,-9,-18,110,11,100,-53,34,75,3,6,-11,-51,-28,-52,34,111,33,56,31,-7,-100,-12,-38,75,87,52,29,-16,-64,-6}, 135), com.pp.gossiphub.Guard.d(new byte[]{0,20,-7,-65,-16,-78,-117,59,-40,-39,-38,-73,-1,-69,-121,103,83,63,4,-81,-17,-72,-104,100,10,2,13,-2}, 66))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-6,126,26,81,27,-68,-106,-72,-47,40,85,114,82,-14,-105,-2,-113,40,18,44,77,-94,9,-88,-63,19,69,98,75,-30,-122,-51,-65,-40,2,92,125,68,-7,-98,-62,-106,50,57,51,84,-114,16,103,46,-49,-64,-86,-119,98,69,40,8,-32,-35,-10,-42,40}, 65), com.pp.gossiphub.Guard.d(new byte[]{-38,-41,-71,-126,116,87,39,82,-48,-44,-94,-121,99,12,99,42,-53,-60,-90,-123,110,73,44,12,-28,-39,-118,-22,-44}, 153))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-28,-109,52,14,48,73,-81,-51,-22,-44,106,15,102,-57,-26,-125,-47,-125,37,42,32,121,95,61,19,123,-102,63,10,55,80,-85,-44,-11,-11,113,22,119,14,-86,-85,-85,-52,33,72,96,107,-27,-126,-5,66,97,6,25,62,91,-93,-37,-4,-47}, 22), com.pp.gossiphub.Guard.d(new byte[]{-7,-81,-115,109,66,43,69,-56,-54,-95,-124,110,108,91,125,55,-2,-61}, 171))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-24,-94,-116,105,83,47,11,-29,-125,-107,-128,114,113,87,51,27,-68,-102,-10,-40,-9,-112,-7,-108,52,63,49,86,-96,-50,-21,-46,107,12,97,-56,-25,-128,-18,-124,37,29,33,70,106,-2,-102,-47,-101,60,1,-8,23,-80,-86,-76,-44,19,81,118,93,46,5,30,4,-27,-35,-31}, 140), com.pp.gossiphub.Guard.d(new byte[]{-30,-86,-102,33,7,124,54,24,-3,-49,-77,-105,127,23,1,20,-26,-35,-69,-97,119,8,110,66,-84,-22,-87,-118,103,82,40,17,-92,-31,-93,-113,32,55,108,50,19,-17,-109}, 164))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-80,-55,47,77,107,108,-22,-113,-41,-121,32,27,-28,3,-92,-76,-96,-8,-13,125,26,105,26,-65,-121,-73,-47,10,84,117,76,-15,-106,-1,65,109,10,77,10,-81,-128,-89,-64,2,68,101,74,-31,-122,-121,-66,-38,17,91,124,102,-8,-111,-28,85,116,21,71,17,-74,-97,-82,-54,11,75,108,122,40,-57,-32,-55,100,4,79,1,-90,-80,-34,-5,-62,123,28,113,-40,-9,-112,-13,-108,52,53,49,86,-103,-50,-21,-46,107,12,123,8,-96,-95,101,52,-17,-61,-72,-64,-72,127,80,57,8,-70,89,126,79,-10,-109,-22,-109,52,54,48,73,-90,0,-84,-51,12,73,110,110,-26,-125,-37,67,98,7,83,-1,30,-69,-99,-69,-36,38,88,113,91,-11,-110,-19,-110,55,55,47,72,-75,3,-85,-52,12,72,96,107,-27,-126,-20,-126,39,30,95,120,92,60,-37,-4,-1,120,17,81,21,-78,-110,-78,-41,47,-113,46,75,-68,-53,-20,-42,104,1,126,5,-93,-92,-94,-57,31,-65,94,123,105,-5,-100,-23,-104,48,55,53,82,-69,8}, 80),
                com.pp.gossiphub.Guard.d(new byte[]{48,-2,-105,-76,-108,122,19,34,20,-30,-36,-89,-98,120,88,106,8,-18,-45,-93,-105,36,96,46,4,-31,-19,-98,-103,-99,111,91,118,42,-14,-33,-69,-121,103,83,61,28,-93,-114,-65,-119,120,79,61,72,-41,-54,-92,-99,35,101,32,13,26,-19,-99,-67,-114,110,86,117,27,-7,-46,-67,-99,50,26,112,46,-22,-115,-123,-81,42,2,104,35,-29,-45,-83,-128,103,1,9,27,94,-11,-39,-87,-97,35}, 121)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,35,71,96,90,-28,-123,-41,-127,39,18,94,123,68,59,-38,-1,-44,119,17,88,20,-75,-99,-79,-42,49,78,107,68,43,5,105,-120,33,14,37,66,-89,-62,-26,-31,-97,56,21,-4,27,-68,-104,-72,-47,41,85,114,94,-14,-105,-18,-113,40,42,44,77,-78,9,-88,-63,0,69,98,100,-30,-121,-31,-65,-40,34}, 74), com.pp.gossiphub.Guard.d(new byte[]{-54,-62,-78,-55,74,70,40,69,-85,-125,-124,-109,101,108,86,125,56,-2,-52,-80,-101,114,22,28,48}, 140))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,110,21,-77,-66,-78,-41,62,79,104,83,-20,-115,-6,-119,47,42,38,67,-101,3,-94,-57,56,127,25,90,28,-67,-105,121,-104,49,26,53,83,-98,-46,-9,-33,111,8,115,12,-83,-65,-87,-50,1,70,99,78,35,-62,-25,-13,95,126,27,108,27,-68,-122,-72,-47,46,85,115,126,-14,-105,-49,-113,41,38,44,77,-70,9,96,53,-23,-54,-80,-54}, 152), com.pp.gossiphub.Guard.d(new byte[]{-27,-72,-107,97,70,113,35,-18,-40,-88,-52,73,75,42,3,-14,-42,-27,-62,35,112,36,19,11,-15,-49,-71,-37,50,107,55,24,-30,-100}, 182))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{99,4,84,0,88,-127,-35,-5,-4,122,31,112,-40,-10,-109,-26,-109,53,54,48,73,-93,-51,-21,-20,106,15,122,-57,-26,-125,-24,-125,36,31,32,121,121,-3,-102,-15,-102,63,6,55,80,-83,20,-77,-44,4,80,105,94,-19,-118,-11,-118,47,24,-25,6,-93,-94,-93,-60,22,64,24,89,-35,-4,-99,-30,-103,63,48,54,83,-71,19,-78,-41,49,79,105,106,-20,-115,-43,-119,46,25,-26,5,-94,-113,-94,-58,13,127,24,114,28,-67,-124,-71,-34,2,86,115,114,-13,-108,-5,80,111,8,125,12,-83,-108,-87,-50,17,70,98,101,-29,-124,-23,64,-99,30,41,-4,27,-68,-93,-72,-47,40,85,114,116,-14,-105,-30,-113,41,42,-20,11,-83,-114,104,-121,32,58,36,68,-113,-63,-26,-16,-98,59,2,59,92,-77,-40,-16,-15,-75,84,117,116,-15,-106,-40,-114,42,43,43,76,-71,8,-89,-64,0,68,101,78,-31,-122,-121,-66,-38,17,91,124,92,-8,-111,-24,-107,51,44,-14,17,-74,-124,-82,-53,51,75,108,89,-24,-128,-63,69,100,5,109,1,-89,-104,-34,-5,-40,123,29,94,-40,-9,-112,-1,-108,53,12,49,86,-65,-50,-21,-64,107,13,78,8,-95,-114,127}, 131),
                com.pp.gossiphub.Guard.d(new byte[]{-23,-73,-103,103,69,61,27,-25,-110,-74,-111,98,75,109,31,-22,-36,-84,-56,97,79,41,1,-16,-126,-93,-123,-103,113,79,57,91,-42,-36,-82,-110,122,21,22,10,-30,-48,-93,-100,46,2,108,41,-27,-58,-69,-109,38,-57,-60,-9,-94,-45,-91,-84,-118,114,78,62,90,-16,-42,-9,-57,53,64,50,2,-79,-47,-95,-105,121,69,38,15,-77}, 186)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,43,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,-6,-97,-34,-105,48,31,-12,19,-76,-103,-80,-55,49,77,106,67}, 73), com.pp.gossiphub.Guard.d(new byte[]{81,83,50,27,-6,-34,-19,-65,106,92,44}, 19))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,78,-3,-102,-28,-102,63,0,55,81,-104,-44,-11,-19,113,23,68,14,-85,-100,107,-118,47,61,39,64,-75,-60,-28,-29,97,6,23}, 192), com.pp.gossiphub.Guard.d(new byte[]{-44,-64,-73,-105,109,83,37,127,45,-4,-54,-66}, 134))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-82,-63,-25,-46,-98,59,19,59,92,-75,-40,-15,-49,117,18,109,18,-73,-128,-81,-55,10,76,109,90,41,-56,-31,-50,101,2,124,2,-90,-65,-33,-8,-45}, 196), com.pp.gossiphub.Guard.d(new byte[]{125,59,4,-78,-59,-65,-49,91,94,41}, 53))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-9,65,-82,-118,-128,-118,127,71,43,15,-90,-30,-85,-112,113,72,48,127,54,-4,-50,-71,-107,107,24,124,86,-38,-60,-74,-100,49,96,46,0,-24,-64,-20,-54,-23,-114,-35,-122,35,26,35,68,-85,-64,-103,-20,-99,59,60,-6,25,-66,-96,-74,-46,19,83,116,95,-16,-120,-55,-115,42,27,-22,9,-82,-76,-90,-61,46,67,100,81,32,79,110,125,-100,61,8,57,95,-100,-42,-13,-29,115,21,90,-48,-17,-120,-41,-116,45,24,41,79,-128,6,-91,-62,5,66,103,88,31,-72,-111,-68,-36,29,89,125,83,28}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{98,6,104,-15,-34,-3,-102,-9,-102,63,6,55,80,-71,-44,-11,-64,-79,80,105,120,-19,-117,-54,-118,47,26,39,65,-126,4,100,49,-8,-50,-36,-2,-68,112,87,125,89,120,17,76,21,-78,-115,-78,-41,58,79,105,108,-20,-115,-30,73,-91,-103,-26,5,-94,-126,-94,-58,13,127,24,109,28,-67,-112,-71,-34,54,86,115,74,-13,-108,-40,-112,41,6,-19,12,-83,-113,-87,-49,0,70,99,113,-29,-123,-58,64,58,-16,-40,-82,-100,99,25,119,87,-43,-38,-67,-99,97,17,127,79,-35,-56,-66,-99,111,9,11,8,-17,-53,-28,-52,34,102,37,50,13,-67,92,125,86,-7,-97,-48,-106,51,47,51,85,-106,16,-81,-56,37,76,109,85,-23,-113,-40,-122,34,35,-29,-93,113,80,83,39,93,124,29,118,25,-66,-119,118,57,-5,-48,-71,-47,70,78,34,24,-23,-117,42,79,-82,-57,-32,-38,100,5,106,1,-91,-69,52}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-4,90,-77,-107,-126,-107,125,88,40,76,-56,-59,-96,-122,32,6,-91,-62,37,66,103,95,31,-71,-94,-68,-36,29,-103,56,81,-71,-43,-13,-12,114,23,69,15,-87,-90,-84,-51,34,73,111,108,38,-59,-30,-20,98,7,110,63,88,-93,-36,-3,-13,121,30,127,22,-78,-71,-77,-44,14,-112,-25,14,-85,-125,-85,-51,14,72,97,72,-27,-126,-21,66,-80,-112,-113,-18,-51,53,27,-70,-33,62,87,112,74,-12,-107,-32,-111,55,40,-18,13,-86,-66,-86,-49,54,71,96,93,-28,-124,-49,-127,38,0,94,123,82,-5,-100,-25,-104,49,6,-11,20,-75,-73,-79,-42,63,78,106,97,-21,-116,-24,-120,33,24,37,66,-77,2,-95,-58,-57,126,27,98,27,-68,-119,-72,-48,27,85,114,94,50,-47,-10,-6,110,11,124,11,-84,-101,-88,-64,1,69,98,100,34,10,113,111,78,-83,-116,-5,26,-65,-83,-73,-47,10,84,116,117,-15,-106,-25,78,109,10,88,-54,-23,-114,-21,-122,34,47,35,68,-79,-64,-104,-45,-99,58,26,58,94,-97,-41,-16,-59,-76,83,116,100,-16,-120,-47,-115,43,44,42,79,-96,7,109,80,-76,-109,-30,1,-90,-75,-34,-5,-62,123,28,117,24,-80,-79,-75,-46,59,-109,-37}, 23) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-43,-80,-99,-5,-70,83,25,25,2,-30,-38,-12,-93,126,80,41,72,-82,77,106,113,-22,-113,-10,-121,32,15,36,69,-80,-63,-25,-40,94,-75,92,125,66,-7,-98,-5,-106,50,53,51,84,-115,16,14,39,-83,-29,-123,-54,-23,-114,-2,-122,35,22,35,69,-122,9,31,-66,-37,9,91,124,71,-8,-111,-18,-107,51,62,50,87,-113,-49,-24,-61,108,13,116,9,-82,-105,-90,-62,3,67,100,81,32,-1,-104,-40,-100,61,10,57,95,-102,-42,-13,-43,115,20,111,16,-87,-98,109,-116,45,12,41,79,-128,-58,-29,-14,99,5,70,-64,31,-72,-72,-68,-35,5,89,127,124,54,-43,-14,-11,114,23,87,15,-88,-78,-84,-52,13,73,110,73,38,-59,-30,-49,98,7,126,63,88,-75,-36,-3,-60,121,30,123,22,-78,-77,115,-110,55,35,-17,14,-85,-108,-85,-52,55,72,97,86,-27,-125,-50,-126,39,13,-97,62,91,-119,-37,-4,-55,120,17,122,21,-77,-76,115}, 65),
                com.pp.gossiphub.Guard.d(new byte[]{120,70,-89,-14,-92,-108,35,5,13,1,10,-16,-34,-76,-37,93,86,43,4,-1,-59,-12,-69,115,67,50,0,-4,-115,-25,-53,69,89,45,9,-90,-11,-91,-115,103,77,103,127,10,-14,-100,-88,-110,118,79,119,2,-3,-47,-13,-99,103,85,61,2,-20,-43,-27,-32}, 73) +
                com.pp.gossiphub.Guard.d(new byte[]{82,81,-66,-14,-84,-98,116,25,58,2,-12,-41,-72,-106,50,28,110,79,-87,-2,-75,-123,105,9,9,11,-22,-126,-28,-50,60,1,48,54,29,-10,-100,-98,-108,124,74,48,15,-75,-101,-13,-79,126,89,33,29,-83,-125,-21,-71,108,90,49,3,-91,-25,-84,-117,111,0,16,126,58,-7,-42,-87,-39,53,9,118,52,-28,-61,-66,-120,48,64,60,77,-64,-60,-87,-126,40,113,39,9,-15,-58,-20,-21}, 96) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-50,-33,57,110,57,9,-20,-36,-8,-76,121,92,58,84,-78,-45,-65,-128,125,89,63,75,-17,-33,-83,-107,127,5,39,22,-15,-43,-81,-78,-101,111,28,52,8,-3,-35,-91,-42,101,85,42,29,-28,-60,-17,-58,104,2,44,68,-87,-125,-10,-42,53,20,115,77,-46,-59,-51,-88,-104,53,27,124,89,-6,-40,-71,-122,96,64,114,19,-1,-50,-68,-119,44,72,37,0,-26,-121,-94,-105,107,83,49,65,-12,-16,-98,-10,-55,43,10,120,114}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{88,-91,-118,-99,-119,119,6,98,37,-54,-126,-128,-107,-117,113,29,12,23,-5,-64,-1,-41,62,65,33,1,-4,-62,-16,-120,124,72,41,5,-86,-24,-127,-57,73,107,109,67,-10,-50,-32,-68,-116,124,90,47,90,-65,-104,-92,-109,103,66,54,82,-14,-59,-68,-102,98,65,46,24,-87,-57,-75,-126,96,86,48,66,-32,-43,-53,-79,-112,125,79,51,26,-7,-37,-70,-116,53}, 108)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{-79,-12,1,-112,-115,-113,110,71}, 83));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-35,99,5,74,0,89,-80}, 38), com.pp.gossiphub.Guard.d(new byte[]{16,24,-5,-48}, 88)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-100,-54,-18,-17,103,0,107,4,-91,-102}, 205), com.pp.gossiphub.Guard.d(new byte[]{-15,-76,-103,118,65}, 182)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-21,-110,54,55,47,72,-110,-52,-19,-43,105,14,69,6,-93,-100}, 21), com.pp.gossiphub.Guard.d(new byte[]{-35,-56,-72,-97,99,71,47,20}, 142)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-6,-39}, 152).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{2,-14,-47,-97,-77,-97,115,91}, 99), com.pp.gossiphub.Guard.d(new byte[]{35,11}, 70)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{49,12,-29,-58,-90,-50,60,29,37,94,-30,-53,-30}, 89) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{59,-1,-37,-65}, 119), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{57,19,-5,-36,-70,-84,102,84,60,10,-23,-33,-83,-122}, 88), com.pp.gossiphub.Guard.d(new byte[]{117,72,47,10,-22,-126,-8,-39,97,26,62,23,-66,-14,-93,-113,110,71,38,5,-25,-51,-66,-45,49}, 29));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{31,-2,-36,-71,-114,121,93,23,5,-23,-47}, 111))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{55,10,-23,-52,-88,-64,54,23,35,88,-8,-47,-4,-80,125,81,44,5,-32,-61,-91,-113,112,29,115}, 95);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{44,23,-10,-47,-77,-27,-47,50,72,117,23,-4,-105}, 68) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{35,-13,-39,-79,-108,96,80,61,79,-49,-55,-95,-126,100}, 119), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{84,55,22,-4,-42,-74,-82,119,78,35,8,-1}, 55), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{23,-32,-35,-66,-123,123,66,40,26,-27,-55,-73}, 112), com.pp.gossiphub.Guard.d(new byte[]{118,63,28,-3,-60,-68,-53,66,72,58,5,-23,-41}, 49), com.pp.gossiphub.Guard.d(new byte[]{-9,-36,-65,-33,125,74,60,10,-23,-52,-85,-124,109,84,104,2,-21,-48,-79,-120,112,119,95,47,30,-12,-56}, 148),
                    com.pp.gossiphub.Guard.d(new byte[]{-127,-108,98,89,43,77,-49,-60,-93,-121,40,101,41,10,-9,-41,-30,3,-128,-67,30,24,18,-2,-56,-66,-127,55,-44,-43,-42,-77,-15,-66,-103,97,93,109,-114,11,8,-23,-81,98,75,54,68,97,34,99,-64,-77,123,75,57,23,-70,91,88,85,54,116,29,83,-45,-60,-92,-128,46,125,32,10,-13}, 210), com.pp.gossiphub.Guard.d(new byte[]{29,33,-62,-8}, 79), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-99,-12,-53,78,76,43,71,-76,-107,-10,-43}, 173)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{45,17,-2,-41,-66,-114,113,81,35}, 95), com.pp.gossiphub.Guard.d(new byte[]{50,16,-3,-42,-71,-113,58,113,49,3}, 96), com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,78,52,25,-14,-35,-93,-40,125,93,39}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117,5,-90,-29,32,-127,-110,-80,-99,118,89,47,9,-71,90,87,84,53,103,39,19,-10,-43,-17,-84,116,92,42,25,-6,-120,37,102,-89,4,2,23,-11,-49,-110,-104,-108,110,94}, 138), com.pp.gossiphub.Guard.d(new byte[]{62,-60,-27,-99}, 108), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{39,1,117,48,-10,-47,-15,-62,63,28,123}, 23)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-83,-123,109,68,57,10,-6,-46,-81,-106,97,81}, 206), com.pp.gossiphub.Guard.d(new byte[]{14,4,-22,-59,-70,-56,68,84,48,13,-16,-57,-77}, 77), com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-92,116,77,20,19,-4,-39,-95,-119,35,111,35,11,-26,-37,-124,-108,112,77,48,7,-13}, 122),
                    com.pp.gossiphub.Guard.d(new byte[]{84,65,39,29,-79,-13,-96,-121,99,95,107,-120,9,10,-25,-96,112,65,47,66,-51,-49,-36,-75,-35,-2,-69,-8,89,-38,-40,-71,-122,96,19,-80,-15,50,-113,-126,-120,122,78,38,73,-54,-34,-74,-124,119,80}, 21), com.pp.gossiphub.Guard.d(new byte[]{-5,-121,-88,82}, 169), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{-69,-99,-23,-84,98,69,101,86,-77,-112,-9}, 139)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{59,5,-17,-59,-96,-100,127,88,62,10,-4}, 88), com.pp.gossiphub.Guard.d(new byte[]{-19,-65,-107,123,94,38,72,-54,-49,-85,-127,113,2,21,25,28,-15,-46,-78}, 174), com.pp.gossiphub.Guard.d(new byte[]{92,49,16,-78,-42,-93,-118,108,82,36,12,-32,-46,-75,-33,115,93,55,29,-8,-60,-89,-128,102,66,52}, 63),
                    com.pp.gossiphub.Guard.d(new byte[]{97,74,42,18,-68,-8,-75,-112,118,68,118,-105,20,17,-14,-74,117,66,61,77,110,43,104,-55,91,82,52,2,-31,-125,32,97,-94,63,114,56,10,-2,-42,-7,-70,110,70,52,7,-32}, 32), com.pp.gossiphub.Guard.d(new byte[]{29,33,-62,-8}, 79), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{91,-67,-119,-116,-126,101,5,118,83,-80,-105}, 107)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-75,-115,109,72,32,13}, 197), com.pp.gossiphub.Guard.d(new byte[]{27,3,-25,-120,-115,-121,104}, 75), com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,94,36,2,-91,-64,-88,-123}, 178),
                    com.pp.gossiphub.Guard.d(new byte[]{44,-7,-33,-91,-55,75,72,47,11,-9,-125,32,97,-94,63,124,50,19,-24,-50,-68,-118,100,22,-73,-12,49,-110,-126,-124,110,73,40,76,-55,-45,-71,-119,116,85,101,-122,3,0,-31,-95,-118,106,82,113,47,-5,-55}, 109), com.pp.gossiphub.Guard.d(new byte[]{5,57,-38,-32}, 87), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{102,76,-76,-9,-73,-110,48,29,126,95,-70}, 86)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{93,42,22,-15,-38,-70,-105,125,70,62}, 57), com.pp.gossiphub.Guard.d(new byte[]{-51,-38,-90,-127,106,74,99,38,-18,-41,-47}, 137), com.pp.gossiphub.Guard.d(new byte[]{-34,-77,-106,52,94,57,26,-13,-101,-80,-127,115,86,63,1,-22,-62,-69,-123}, 189),
                    com.pp.gossiphub.Guard.d(new byte[]{88,85,48,22,-28,-106,55,116,-79,18,22,21,-30,-35,-19,14,-117,-120,105,59,-13,-57,-88,-115,109,67,97,-126,-1,60,-99,-113,-113,123,94,61,87,-44,-52,-92,-110,97,66,112,-115,14,15,-20,-86,127,93,39,74,-46,-60,-76}, 27), com.pp.gossiphub.Guard.d(new byte[]{61,-63,-30,-104}, 111), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{66,-88,-112,-117,-117,110,12,121,90,-69,-98}, 114)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{73,60,10,-2,-46,-74,-108,115}, 62), com.pp.gossiphub.Guard.d(new byte[]{78,89,33,19,-3,-37,-65,-106,43,124,46,29,-7,-116,-104,-98,104,70,35}, 25), com.pp.gossiphub.Guard.d(new byte[]{35,48,19,-77,-35,-75,-98,55,89,46,27,-69,-61,-65,-127}, 64),
                    com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-92,-126,120,10,-85,-24,37,-122,-126,-127,110,81,97,-126,-1,60,-99,-103,-107,127,75,63,14,-74,87,84,81,50,102,49,25,-21,-115,-114,-110,122,72,59,20,-90,71,68,65,34,96,53,43,17,-80,-24,-70,-118}, 143), com.pp.gossiphub.Guard.d(new byte[]{12,50,-45,-17}, 94), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{38,12,116,55,-9,-46,-16,-35,62,31,122}, 22)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{88,40,24,-30,-50,-73,-100,121}, 59), com.pp.gossiphub.Guard.d(new byte[]{-55,-37,-87,-99,127,5,5,10,-17}, 138), com.pp.gossiphub.Guard.d(new byte[]{56,21,-12,-106,-80,-105,120,81,125,17,-29,-47,-75,-105,35,77,34,7}, 91),
                    com.pp.gossiphub.Guard.d(new byte[]{0,13,-24,-50,-52,-2,31,-100,-103,122,56,-11,-38,-71,-43,86,92,61,2,-28,-113,44,109,-82,11,13,12,-27,-44,-26,7,-124,-127,98,50,-12,-2,-39,-72,-36,89,67,41,25,-28,-59,-11,22,-109,-112,113,49,-6,-38,-94,-63,95,75,57}, 67), com.pp.gossiphub.Guard.d(new byte[]{62,-60,-27,-99}, 108), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-67,-107,-21,-82,108,75,103,84,-75,-106,-11}, 141)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,81,62,8,-2,-35,-80,-105,120,81,32,92,-10,-33,-68,-99,100,92,35,11,-5,-54,-88,-108}, 192);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-90,-100,113,90,53,27,-26,-60,-72}, 212).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-1,-44,-73,-41,106,88,53,30,-15,-57,-4,-103,121,91}, 156);
        if (com.pp.gossiphub.Guard.d(new byte[]{119,91,51,30,-29,-52,-68,-104,101,88,47,27}, 20).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-49,-35,-94,-67,120,85,62,24,-14,-102,-112,-102,112,95,60,45,-1,-39,-94,-103,108,90}, 33);
        if (com.pp.gossiphub.Guard.d(new byte[]{117,71,45,3,-26,-34,-67,-122,96,72,62}, 22).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{71,44,15,-81,-51,-58,-83,-119,121,73,35,13,-7,-48,-8,-106,102,74,34,5,-1,-62,-89,-125,105,89}, 36);
        if (com.pp.gossiphub.Guard.d(new byte[]{-57,-65,-101,126,82,63}, 183).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{94,51,22,-76,-55,-79,-103,56,95,53,30}, 61);
        if (com.pp.gossiphub.Guard.d(new byte[]{-63,-74,-126,101,78,46,59,17,-22,-46}, 165).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-83,-126,97,5,45,8,-27,-62,-24,-127,118,66,37,14,-18,-5,-47,-86,-110}, 206);
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-48,-90,-118,102,66,32,15}, 146).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-43,-67,-106,63,81,54,3,-93,-37,-89,-103}, 56);
        if (com.pp.gossiphub.Guard.d(new byte[]{20,-28,-44,-82,-118,115,88,61}, 119).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-63,-82,-115,-47,121,92,49,30,-76,-38,-86,-106,108,76,122,18,-5,-36}, 162);
        if (com.pp.gossiphub.Guard.d(new byte[]{94,55,4,-27,-36,-92,-101,115,67,50,0,-4}, 57).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{9,-26,-59,-23,-117,96,86,36,7,-26,-63,-46,-69,-114,50,92,53,10,-21,-34,-90,-99,117,65,48,30,-30}, 106);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-30,-53,-80,-111,104,80,87,63,15,-2,-44,-88}, 133).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-36,-94,-113,96,79,61,0,-18,-46}, 174).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{92,54,28,-13,-56,-71,-117,109,94,37,16,-26}, 63).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{21,-25,-51,-93,-122,126,93,38,0,-24,-34}, 118).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{109,85,53,16,-8,-43}, 29).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{26,-17,-35,-68,-107,119,92,56,1,-5}, 126).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-2,-55,-79,-125,109,75,47,6}, 137).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{-31,-45,-95,-91,-121,124,85,54}, 130).equals(k)) return 7;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-41,-71}, 190))) item.put(com.pp.gossiphub.Guard.d(new byte[]{47,1}, 70), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-32,-54,-94,-128,109,69,91}, 133), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{49,19}, 88), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{70,56,4,-29,-53}, 50), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{88,38,5,-18,-59,-92,-121,94,78,94,51,24}, 40), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{68,50,17,-6,-47,-88,-117}, 52), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-54,-83,-107,98,92,32,31,-9}, 185), com.pp.gossiphub.Guard.d(new byte[]{13,48,26,-67,-2,-76,-107,106,76,119,-108,21,22,-13,-77,100,68,32,78,-35,-64,-86,-109}, 64)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-2,-55,-86,-89,122,89,49,17}, 62), com.pp.gossiphub.Guard.d(new byte[]{42,-40,-7,-127}, 120)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-81,-125,114,84,96,43,13,-8,-38,-82,-100,124}, 195), com.pp.gossiphub.Guard.d(new byte[]{-103,-1,-57,66,64,39,67,-80,-111,-14,-23}, 169)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{71,32,6,-40,-48,-96,-106,112,75,46,14,32,-3,-46,-72,-98}, 42), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{25,-6,-50,-91,-116,106,68}, 105));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{85,103,48,-5,-34,-88}, 49), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-17,-99,-106,-118,99,82}, 139), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-78,-58,36,108,39,2,-12}, 214), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-92,-20,-50,66,94,63,14}, 192), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-5,-33,-77,-111,76,71,34,20}, 151), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-58,-96,-114,98,121,39,0,-9}, 170), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{62,20,107,30}, 27), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{17,-21,-61,-92,-126,75,90,57,25,-14,-61,-74,-112,45,78,46,3,30,-14}, 112);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,69,82,63,20,-16}, 164), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-34,-125,-100,123,84,61,40,-6,-36,-73,-106,124,66,53,28,-47,-57,-65,-124,100}, 127), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-121,123,71,53}, 181), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{125,79,38,28,-26,-42,-95,-82,113,91}, 24), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-55,122,31,77,23,-80,-108}, 61), com.pp.gossiphub.Guard.d(new byte[]{19,17,-2,-41,-66,-98}, 95));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,94,-21,-116,-9,-120,33,33,37,66,-88,-62,-25,-1,-97,56,3,60,93,-99,-39,-2,-39}, 174), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-109,113,71,59,28,-11}, 183));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-52,-4,-82}, 49) + d + com.pp.gossiphub.Guard.d(new byte[]{102,-123,34,5,34,71,-65,-1,-104,-11,92,123,28,117,24,-79,-120,-75,-46,6,82,119,79}, 70), com.pp.gossiphub.Guard.d(new byte[]{-46,-45,-3,-83}, 48) + d + com.pp.gossiphub.Guard.d(new byte[]{88,123}, 60) + h + com.pp.gossiphub.Guard.d(new byte[]{-47,-8,-101,115,83,32}, 185));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{80,77,99,47}, 178) + h + com.pp.gossiphub.Guard.d(new byte[]{-65,94,123,100,-5,-100,-15,-104,48,59,53,82,-116,-46,-9,-50,-81,78,107,64,-21,-116,-9,-120,33,51,37,66,-68}, 159), com.pp.gossiphub.Guard.d(new byte[]{71,88,112,34}, 165) + h + com.pp.gossiphub.Guard.d(new byte[]{67,106,5,-19,-63,-78}, 43));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,27,77,107,108,-22,-113,-32,-121,32,27,-21,3,-92,-92,-96,-8,-13,125,26,116,26,-65,-122,-73,-48,0,84,116,127,-15,-106,-48,-114,43,19,43,76,-92,8,-89,-64,45,68,100,101,-31,-122,-72}, 80), com.pp.gossiphub.Guard.d(new byte[]{-113,-113,-117,62,124,63,15,-13,-49,-67}, 193));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,122,16,-87,-79,-83,-54,53,74,111,111,-25,-128,-21,68,-85,66,103,78,31,-71,-70,-68,-36,5,89,126,73,-10,-109,-14,83,114,23,102,15,-87,-86,-84,-51,61,-119,40,65,-82,-59,-29,-28,98,7,71,-10}, 124), com.pp.gossiphub.Guard.d(new byte[]{114,52,26,-2,-50,-80,-107,114,22,125,58,-10,-60,-76,-126,47,107,53,28,-30,-40,-84,-101,46}, 62));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{120,95,122,52,-43,-6,-10,-116,109,74,43,93,-80,-57,-90,-41,97,70,106,8}, 28), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{92,-77}, 124) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{-76,83,116,87,-16,-119,-15,-115,42,3,-22}, 148) + h + com.pp.gossiphub.Guard.d(new byte[]{-103,56,81,-114,-43,-14,-37,114,22,93,15,-88,-78,-84,-51,52,-119,40,65,-86,-59,-30,-35,98,7,85,63,88,-94}, 185), d + com.pp.gossiphub.Guard.d(new byte[]{20,-81}, 112) + h + com.pp.gossiphub.Guard.d(new byte[]{80,119,26,-16,-46,-89}, 56))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-112,47,72,-107,-52,-19,-62,105,15,74,6,-93,-69,-93,-60,63,-128,95,120,81,-4,-99,-28,-103,62,34,54,83,-85}, 176), h + com.pp.gossiphub.Guard.d(new byte[]{75,98,13,-27,-7,-54}, 35))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,121,86,59,16,-12}, 160))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{46,13,-18,-13,-66,-125,109}, 79))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-91,-128,97,126,46,62,19,-8}, 196))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-108,73,92,48,44,-26,-34,-69,-118,96}, 185))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{39,6,-25,-4,-80,-124,102,109,91,46,20,-60,-50,-74,-109,114,88}, 70))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{25,-12,-43,-118,-128,124,89,52,30,-48,-53,-75,-100}, 120))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,55,14,-29,-56,-109,-121,99,74,45,9,-11,-64,-73,-68,104,82,47,49}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-125,-96,127,81,48,20,-19,-26,-86,-110,101,80,32}, 162))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-37,-94,-121,105}, 44))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-19,-55,-36,-69,-109,111,94,5,18,-3,-50}, 129))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{78,50,4,-4,-46,-70,-105,117,111,46,26}, 56))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-27,-113,-67,87,98,20,55}, 171).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{101,19,36,-36,-5,-111,-85,77,98,6}, 51).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-17,-98,-71,70,126,22,63,-39}, 188).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,92,-29,-123,-58,-128,-39,40,93,122,83,58,-39,-2,-59,118,19,65,19,-76,-112,127,-113,40,34,44,77,-97,-55,-17,-22,102,3,124,3,-92,-117,-96,-7,-64,125,27,68,26,-65,-122,-73,-48,37,84,116,127,-15,-106,-18}, 166), com.pp.gossiphub.Guard.d(new byte[]{46,-7,-56,-87,-112,119,89,118,25,-5,-48,-71,-108,116,15,33,31,-84,-50,-78,-103,97,85,35,1}, 125)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{63,26,-7,-47,-67,-109,73,82,53,30,-9,-62}, 92), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,25,42,79,-74,-57,-32,-30,100,5,122,1,-89,-104,-34,-5,-44,123,29,84,24,-79,-114,117,-108,53,52,49,86,-91,-50,-21,-51,107,13,78,8,-95,-71,101,-124,37,27,33,71,96,-2,-102,-37,-101,60,34,56,80,-111,15,116,-109,52,62,48,73,-119,13,-84,-51,29,73,111,96,-26,-125,-22,67,98,7,79,63,88,-117,-36,-3,-46,-71,88,113,68,-11,-110,-58,-110,55,17}, 109), com.pp.gossiphub.Guard.d(new byte[]{20,30,-11,-48,-70,-128,119,17,37,31,-22,-52,-72,-114,110,19,104,19,-18,-52,-73,-61,101,64,45,58,94,-12,-49,-5,-106,118,91,60,19,-15}, 88))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,106,-21,-116,-29,-120,33,7,37,67,-124,-62,-25,-1,95,126,27,79,-37,-6,-97,-51,-105,49,56,52,85,-67,-47,-10,-47,110,11,83,11,-84,-105,-88,-63,52,69,98,116,34,-63,-26,-59,-98,58,59,59,92,-116,24,-73,-48,44,84,117,104,-15,-105,-62,-114,43,55,43,77,-114,6,105,72}, 174), com.pp.gossiphub.Guard.d(new byte[]{58,-16,-46,-75,-98,125,93,53,81,-27,-33,-86,-116,120,78,57,73,-82,-121,-91,-124,112,66,46,14,-25,-79,-112,-13}, 121)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{74,36,16,-26,-47,-75,-65,-119,123,79,47,18,-11,-41,-121,-108,121,81,49}, 38), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-65,-119,121,72,46,38,-18,-46,-92,-122,125,92,60,46,-2,-50,-93,-120}, 191), com.pp.gossiphub.Guard.d(new byte[]{105,89,-90}, 88));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{12,-23,-15,-31,-81,-103,106,79,48,10,-14,-46,-118,-126,118,64,34,25,-32,-64,-110,-113,100,78,44}, 97), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{24,-14,-58,-76,-125,123,113,47,25,-30,-58,-83,-73,110,66}, 116), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{46,6,-1,-55,-86,-118,101,71,29,20,-14,-13}, 74), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{85,35,9,-31,-62,-79,-124,95,113,81,41,25,-24}, 39), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-3,-64,-115,-105,127,93,45,8,-45,-34,-70,-115,105,83,35}, 148), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{40,5,-22,-52,-75,-123,-111,127,83,63,30,-59,-44,-73,-109,115}, 69), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{56,21,-6,-36,-91,-107,97,79,35,15,-18,-11,-92,-115,116,85,36,3,-26}, 85), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{4,-32,-50,-85,-113,95,107,91,49,25,-4,-56,-72,-107}, 101), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{32,4,18,-9,-45,-125,-113,127,85,61,16,-28,-44,-71}, 65), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-77,-54,-17,-42,103,0,117,4,-92,-81,-95,-58,-46,126,27,98,27,-68,-119,120,-105,48,31,52,85,-84,-47,-10,-4,110,10,83,11,-84,-105,104,-121,32,10,36,69,-68,-63,-25,-64,-98,59,20,59,92,-90}, 205), com.pp.gossiphub.Guard.d(new byte[]{-3,-87,-121,103,72,38,66,-11,-49,-97,-84,-104,125,88,50,89,-21,-46,-92,-125,113,65}, 168))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-22,-51,-90,-113,122}, 141));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{3,30,-3,-43,-71,-97,69,94,57,26,-13,-58}, 96), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-35,-109,-98,122,77,41,19,-29}, 111));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,114,-28,-124,-59,-127,38,49,-98,61,90,-120,26,-71,-34,37,86,115,74,-13,-108,-42,-112,41,22,45,75,-116,-54,-17,-64,103,1,72,4,-91,-102,97,-128,-39,24,93,122,81,-6,-97,-7,-105,49,50,52,85,-115,17,-80,-55,54,77,106,69,-22,-114,-59,-121,32,15,36,69,-86,-63,-25,-46,-98,59,20,-6}, 167), com.pp.gossiphub.Guard.d(new byte[]{-38,-39,-93,-105,121,91,52,82,-73,-112,-93,-121,110,73,37,25,-20,-120,-76,-97,107,71,38,6,-96}, 153))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-41,110,11,115,11,-84,-80,-88,-64,11,69,98,118,34,-63,-26,-13,-98,58,49,59,92,-74,-40,-15,-58,117,19,94,18,-73,-107,111,-114,43,21,43,77,-106,-56,-32,-31,101,2,88,2,-90,-89}, 49), com.pp.gossiphub.Guard.d(new byte[]{104,35,23,-5,-105,-80,-108,125,95,55,21}, 59))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{50,27,-32,-63,-72,-128,103,79,63,14,-28,-40}, 85).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{85,41,6,-17,-58,-74,-119,105,107}, 39).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{15,-29,-53,-90,-101,100,84,48,13,-16,-57,-77}, 108).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-96,-112,120,80,75,49,16,-11,-43,-65,-117}, 195).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{100,90,60,27,-15,-62}, 20).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-36,-91,-105,114,91,61,22,-2,-57,-95}, 184).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{86,33,41,27,-11,-45,-73,-98}, 33).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-115,113,83,40,1,-22}, 174).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,49,66,103,94,31,-72,-70,-68,-35,54,89,127,122,-10,-109,-28,-109,53,54,48,73,-66,-51,-22,-44,-86,75,72,69,38,-59,-30,-55,98,6,77,63,88,-81,-36,-4,-3,-71,88,113,70,-11,-109,-44,-110,55,17,47,72,-78}, 69), com.pp.gossiphub.Guard.d(new byte[]{95,123,19,34,-50,-4,-108,-52,-23,-86,-21,72,-43,-29,-124,-96,90,2,21,47,95,-50,-15,-99,-94}, 19))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{-19,-115,-81,45,77,113,18,40}, 163).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{16,50,-46,-106,-120,-74,87,99}, 94) : com.pp.gossiphub.Guard.d(new byte[]{-48,-18,-113,-117}, 130));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-95,-54,-18,-27,103,0,119,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-111,98,87}, 205), com.pp.gossiphub.Guard.d(new byte[]{115,38,28,-1,-111}, 53)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{89,-73,-105,54,82,-89}, 121) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-1,120,17,124,21,-78,-110,-78,-42,23,79,104,114,54,11}, 59), com.pp.gossiphub.Guard.d(new byte[]{46,-22,-35,-71,-125,115,81,110,83}, 123)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,6,66,102,109,31,-72,-110,-68,-35,36,89,126,98,-10,-110,-39,-109,52,46,48,73,-79,-51,-22,-58,-86,-119,42,103,-92,5,100}, 69), com.pp.gossiphub.Guard.d(new byte[]{106,41,29,-31,-47,-93,-59,36,-63,-62,-61,-96,-65}, 43)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,112,1,-90,-118,-34,-5,-35,-69,-102,59,120,-75,22,117,-108,53,2,49,86,-80,-50,-21,-51,107,12,118,8,-95,-120,101,-124,37,8,33,71,114,-2,-101,-20,-101,61,38,56,80,-99,-43,-14,-17,114,23,120}, 132), com.pp.gossiphub.Guard.d(new byte[]{-47,-45,-72,-111,124,92,119,86,119,52,113,-46,49,98,42,10,-24,-55,-90,-54,91,77,54,19,-20,-42,-90,-122}, 157)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,65,-14,-105,-18,-113,40,42,44,77,-78,-55,-17,-32,102,3,108,3,-91,-84,-96,-7,-58,-89,-100}, 181), com.pp.gossiphub.Guard.d(new byte[]{127,59,18,-11,-63,-67,-120,54,11}, 51)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{74,-87,74,71,68,37,4}, 106) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,123,-4,-99,-14,-103,62,5,54,83,-127,-45,-12,-48,-80,-113,44,109,-82,11,106}, 191), com.pp.gossiphub.Guard.d(new byte[]{6,31,-23,-61,-95,-60,35,-64,-63,-62,95,-66}, 73)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-74,-61,-28,-12,96,57,31,-3,-36,-7,-70,-5,88,-73,86,115,94,-13,-107,-36,-112,41,28,45,75,-122,-54,-17,-57,103,0,123,4,-91,-118,97,-128,-39,56,93,123,124,-6,-97,-50,-105,49,52,52,85,-70}, 198), com.pp.gossiphub.Guard.d(new byte[]{89,91,48,25,-12,-44,-17,-50,-17,-84,-23,74,-87,-2,-82,-125,114,4,19,14,-32,-50,-52}, 21)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,49,54,83,-66,-45,-12,-48,112,8,73,13,-86,-76,106,-117,8,29}, 121), com.pp.gossiphub.Guard.d(new byte[]{78,74,61,25,-29,-45,-11,22,-109,-120}, 27)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,6,43,77,-124,-56,-31,-44,101,3,68,-62,-29,-96,-123}, 110), com.pp.gossiphub.Guard.d(new byte[]{-128,-118,127,71,43,15,-90,71,68,89}, 204)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-28,112,9,113,13,-86,-125,-86,-50,9,71,96,77,36,-63,-62,-37}, 51), com.pp.gossiphub.Guard.d(new byte[]{93,75,36,92,-43,-43,-82,-40,-11,-74,-17}, 31)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-9,-102,63,7,55,80,-83,-44,-12,-1,113,22,107,14,-85,-110,-85,-52,57,72,97,89,-27,-126,-25,66,99,32,5}, 29), com.pp.gossiphub.Guard.d(new byte[]{123,59,9,-3,-46,-74,-118,56,-43,-42,-49}, 63)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{60,14,-3,-39,-109,-116,107,68,45,56,-17,-63}, 80), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{46,0,-13,-21,-31,-70,-99,118,95,6,17,-13}, 66), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{47,-56,-11,-104,-79,57,107,3,55,-57,-32}, 126))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{14,32,-45,-53,-98,-120,-81,94,126}, 66));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-87,-109,105,95,121,80}, 190) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-56,75,79,39,22,-30,-48,-72,-64,-41}, 170) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-120,-51,-22,-63,106,15,96,7,-96,-101,-92,-59,50,-127,32,121,120,-3,-102,-13,-102,63,10,55,80,-128,20,-77,-44,4,80,105,94,-19,-118,-11,74,105,14,80,6,-94,-93,-93,-60,47,64,25,102,29,-70,-107,-70,-34,26,87,112,76,52,27}, 208) + libCount + com.pp.gossiphub.Guard.d(new byte[]{14,102,-121,4,55,-30,1,-90,-75,-34,-6,-15,123,28,107,24,-80,-79,117,-108,53,30,49,86,-79,14,-83,-54,51,74,110,111,-25,-128,-38,-124,37,29,33,70,125,-2,-101,-28,91,122,31,78,23,-79,-76,-76,-43,32,81,119,110,-18,-117,-28}, 39),
                         com.pp.gossiphub.Guard.d(new byte[]{-104,-94,71,101,10,35,-62,-30,-27,-93,66,111,4,51,95,-74}, 205) + libCount + com.pp.gossiphub.Guard.d(new byte[]{82,-70,91,88,85,54,97,21,35,-78,-3,-111,-70,64,110,4,75,-59,-5,-24,-92,71,119,0}, 123))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,77,-12,-107,-2,81,112,9,89,13,-85,-84,-86,-49,38,71,96,93,36,-61,-28,-14,-96,127,24,119,28,-68,-73,-71,-34,37,86,114,121,-13,-108,-2,-112,41,16,45,74,-93,-54,-17,-48,103,0,107,4,-92,-96,-95,-58,-58,-66,-107}, 183) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-19,-121,-90,41,123,19,41,-41,-31,-123,-80,78,110,107,126,58,-35,-10,-97,-86,56,31}, 172) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-93,-119,42,103,-92,5,20,47,-61,-17,-109,-1,-40,61,122,30,59,-51,-19,-123,-77,70}, 138)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{70,37,6,-37,-60,-93,-116,101,64,82,52,31,-2,-44,-86,-99,100,105,63,7,-4,-36}, 39), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-94,-49,-24,-45,108,13,77,9,-82,-117,-90,-62,9,67,100,81,-32,-72,-71,-67,-38,43,90,127,71,-9,-112,-15,-108,52,53,-15,16,-87,-95,-83,-54,12,-118,41,78,-112,-58,-30,-29,99,4,111,-64,31,-72,-107,-68,-36,29,89,126,112}, 210), com.pp.gossiphub.Guard.d(new byte[]{-39,-39,-11,-71,114,70,50,24,-81,-57,-93,-52,70,83,105,36,-18,-60,-73,-123,113,91}, 151))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,13,87,113,126,-12,-107,-6,-111,55,36,-18,13,-86,-83,-86,-49,32,71,96,87,-28,-123,-41,65,96,57,43,61,90,-85,-38,-1,-58,-73,86,115,99,-13,-107,-42,-112,41,0,-19,12,-83,-128,-87,-50,57,70,99,119,-29,-123,-34,-128,-39,32,-99,60,93,-75,-39,-2,-55,118,18,75,19,-76,-103,-80,-55,49}, 90), com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-6,-84,118,91,57,22,-1,-42,-74,-47,87,78,35,8,-1,-117,-109,-116,124}, 156)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,51,59,92,-98,24,-73,-48,61,84,117,76,-15,-106,-31,-114,42,43,-21,10,-81,-67,-89,-63,14,68,101,74,-31,-121,-76,126,-99,58,44,58,94,-97,-41,-16,-37,-76,83,116,91,-16,-119,-16,-115,42,56,42,78,-105,-57,-32,-37,-92,67,100,78,-32,-71,-128,-67,-37,4,90,127,80,-9,-112,-22}, 126), com.pp.gossiphub.Guard.d(new byte[]{87,87,119,49,-12,-39,-74,-127,49,118,32,27,-29,-56}, 25)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{24,30,-26,-38,-94,-58,-27,-126,-26,-126,38,39,95,120,104,-4,-100,-35,89,120,17,65,21,-77,-76,-78,-41,62,-113,46,75,-86,-53,-19,-18,104,1,80,5,-93,-94,-94,-57,40,-65,94,123,121,-5,-100,-4,-104,49,26,53,82,-83,18,-79,-42,54,78,106,107,-21,-116,-24,-120,33,24,37,66,-77,-62,-26,-25,-97,56,13,-4,27,-68,-117,-72,-47,40,85,114,116,-14,-105,-24,-113,41,42,44,77,-94,-55,-17,-22,102,3,124,-61,-30,-121,-20,-65,-40,35,92,125,101,-7,-98,-1,86,117,18,118,18,-74,-73,-81,-56,24,76,108,109,41,-56,-31,-13,101,3,72,2,-89,-127,31,-66,-37,44,91,124,70,-8,-111,-9,-107,50,12,50,87,-66,15,-82,-53,25,75,108,89,-24,-128,-57,-123,34,11,34,68,-92}, 75), com.pp.gossiphub.Guard.d(new byte[]{111,62,4,-3,-38,-83,-57,85,81,43,17,-25,-127,-81,-83,-34,105,93,43,90,-19,-48,-78,-42,94,81,42,82,-13,-59,-69,-102,98,66,107,3,-25,-120,-81,-125,100,64,38,16,-95,-44,-48,-2,-113,121,95,63,28,-11,-105,-73,-43,120,90,49,20,-2,-36,-85,-61}, 45))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-32,100,5,106,1,-89,-110,-34,-5,-45,-69,90,127,80,-9,-112,-21,-108,53,28,-15,16,-87,-120,-83,-54,52,74,110,119,-25,-127,-62,68,99,4,121,0,89,-96,-35,-6,-53,122,30,85,23,-80,-81,116,-109,52,36,48,73,-66,-51,-21,-20,-86,73,110,65,-26,-126,-61,-125,36,55,32,120,127,-3,-102,-13,90,121,30,82,22,-77,-111,-77,-44,61,80,105,80,45,-52,-19,-46,105,14,121,6,-93,-108,-93,-59,12,64,25,68,-35,-4,-99,-49,-103,63,58,54,83,-90,-45,-12,-50,112,8,81,13,-86,-107,-86,-49,56,-121,38,67,-111,-61,-28,-47,96,56,63,61,90,-77,-38,-4,-36}, 39), com.pp.gossiphub.Guard.d(new byte[]{102,35,9,-81,-49,-93,-125,127,66,44,26,-89,-43,-96,-123,113,65,41,64,20,-5,-60,-85,-108,104,93,120,24,-28,-107,-73,-97,119,80,34,79,-9,-62,-71,-103,42,90,45,6,-12,-58,-84,-61,100,72,44,43,27,-17,-110}, 50)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-24,-113,40,19,44,77,-70,-55,-17,-22,102,3,94,-61,-30,-121,-43,-65,-39,16,92,125,72,-7,-98,-24,-106,50,43,51,84,-81,-48,-23,-34,-83,76,109,127,-23,-114,-9,-122,34,37,35,68,-87}, 18), com.pp.gossiphub.Guard.d(new byte[]{10,4,-30,-57,-73,-60,80,71,32,18,28,-10}, 73)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{110,40,20,-24,-36,-8,23,-80,-109,-76,-44,21,81,118,121,-18,-118,-51,-117,44,1}, 61), com.pp.gossiphub.Guard.d(new byte[]{-25,-74,-116,117,82,37,127,45,-23,-45,-87,-97}, 165)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-121,-5,-60}, 182);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-115,-63,-26,-40,94,125,26,76,26,-66,-65,-73,-48,59,84,116,117,-15,-106,-1,78,109,10,121,10,-81,-106,-89,-64,2,68,101,90,-31,-121,-72,-66,-37,52,91,125,116,-8,-111,-18,85,116,21,84,17,-74,-121,-82,-53,62,75,108,124,40,-57,-32,-16,100,5,114,1,-90,-95,30,-67,-38,51,90,126,127,-9,-112,-46}, 196), com.pp.gossiphub.Guard.d(new byte[]{96,39,8,-31,-125,-114,-114,99,116,91,57,92,121,58,123,-40,84,94,58,27,-32,-41,-15,-111,47,126,33,13,-27}, 39))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{99,5,108,-64,31,-72,-101,-68,-35,37,89,126,95,54,29,99,83,-42,-48,-87,-100,39}, 131), com.pp.gossiphub.Guard.d(new byte[]{117,65,-60,-2,-57,-82,-36,75,86,56,22}, 66))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,61,16,56,80,-80,21,-76,-43,52,81,118,80,-18,-117,-28,75,-94,-102,-8,-57,66,68,61,16,-85}, 123), com.pp.gossiphub.Guard.d(new byte[]{-87,-119,-8,-77,119,76,39,83,-62,-35,-79,-127}, 154))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,69,-10,-109,-22,-109,52,54,48,73,-91,-51,-22,-12,106,15,118,7,-96,-94,-92,-59,44,-127,-24,-109,-105,123,89,47,19,-12,-35,-2}, 185), com.pp.gossiphub.Guard.d(new byte[]{98,36,10,-18,-34,-96,-123,98,6,21,8,-30,-52}, 46))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-23,101,2,85,2,-89,-120,-33,-8,-62,-68,91,124,108,-8,-111,-23,-107,50,27,50,86,-111,-49,-24,-59,-84,-125,-88,-94,105,84,46,69,-85,-125,-116,-128,103,126,90,125,83,-69,-24,-74,-101,124,83,33,93}, 40), com.pp.gossiphub.Guard.d(new byte[]{121,47,0,-72,-7,-71,-126,52,-47,-46,-45,-80,-26,-96,-98,120,74,36,29,-88,-26,-77,-111,107,3,9,4,-7}, 59))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,109,-25,-127,-56,-124,37,13,33,70,65,-2,-101,-3,-101,60,23,56,81,-87,-43,-14,-37,-78,81,118,122,-18,-117,-28,-117,45,36,40,65,-103,-59,-30,-35,98,7,85,63,89,-112,-36,-3,-27,-71,-112,-105,-76,121,85,48,25,-4,-33,-95,-117,116,25,127,67}, 170), com.pp.gossiphub.Guard.d(new byte[]{47,-28,-60,-67,-119,100,82,101,37,-25,-49,-88,-114,-33,54,125,30,23,-5,-38,-77,-102,121,91,49,10,-89,-123,-7}, 108))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,29,46,75,-78,-53,-20,-18,104,1,126,5,-93,-92,-94,-57,40,127,25,80,28,-67,-126,121,-104,49,35,53,83,-109,18,-79,-42,9,78,107,119,-21,-115,-50,87,-89,70,99,107,-29,-124,-41,-128,-39,54,93,122,68,58,-39,-2,-47,118,19,107,19,-76,-103}, 113), com.pp.gossiphub.Guard.d(new byte[]{-59,-49,-80,-124,97,123,71,125,52,-6,-52,-68,-40,92,83,44,75,-77,-13,-78,-124,102,88,44,24,-18}, 132))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,18,61,90,-77,-38,-2,-11,119,16,114,-44,-13,-108,-60,-112,41,30,45,75,-118,-54,-17,-64}, 128), com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-71,-122,113}, 152)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{-71,-104,-85,-42,53}, 153) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{8,-30,-47,-75,-65,-104,127,80,57,36,-13,-35}, 100), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{36,-58,-26,-22,-76,74,107,23}, 106).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-52,-18,-114,-14,-84,82,115,15}, 130) : com.pp.gossiphub.Guard.d(new byte[]{-57,-5,-100,-90}, 149),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{30,-28,-55,-94,-115,115,78,44,16}, 108).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-121,123,80,57,20,-28,-127,-90,-124,120}, 121).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{32,10,-32,-49,-52,-67,-113,105,82,41,28,-22}, 67).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{116,89,56,90,-63,-45,-88,-73,110,67,36,2,-20,-124,-118,-128,102,73,54,39,-15,-41,-88,-109,-102,108}, 23).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{65,51,25,15,-22,-46,-79,-110,116,92,42}, 34).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-79,-126,105,77,61,5,-17,-63,-75,-108,60,82,34,22,-2,-39,-93,-122,99,71,45,21}, 96).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-47,-87,-79,-108,124,81}, 161).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{0,-19,-52,-18,-81,-105,115,18,49,27,-12}, 99).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{67,52,4,-29,-52,-84,-123,111,104,80}, 39).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-86,-115,102,79,103,12,-11,-57,-94,-117,109,70,46,23,17}, 81).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{-54,-67,-115,127,81,55,27,-14}, 189).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{123,88,59,91,-11,-35,-74,-33,113,86,35,67,-5,-57,-71}, 24).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{94,46,26,-32,-64,-71,-98,123}, 61).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{40,5,-28,-122,-96,-121,104,65,109,1,-13,-63,-59,-89,-45,125,82,55}, 75).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-46,-106,51,43,51,85,-102,16,-81,-56,24,76,108,117,-23,-113,-64,-122,35,12,35,68,-71,0,-33,-8,-18,-68,91,124,73,-8,-111,-61,-107,51,52,50,87,-113,0,-82,-53,9,75,109,100,-24,-127,-23,-123,34,29,34,71,-82,-1,-103,-42,92,123,28,94,24,-79,-98,-75,-46,15,82,118,119,-17,-120,-40,-116,44,39,41,78,-104}, 25), com.pp.gossiphub.Guard.d(new byte[]{-120,-99,115,73,101,39,-20,-53,-81,-109,-33,56,29,14,20,-7,-46,-67,-125,101,21,123,83,-45,-36,-67,-128,46,111,35,4,-7,-35}, 201))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,52,75,109,100,-24,-127,-24,-123,34,29,34,71,-80,-1,-103,-48,-100,61,37,-7,24,-79,-114,-75,-45,30,82,119,111,-17,-119,-54,-116,45,54,-23,-57,39,-58,-29,-42,99,5,70,0,89,-77,-35,-5,-4,122,31,106,-41,-10,-109,-8,-109,52,15,48,73,-119,-51,-22,-63,106,15,118,7,-96,-99,100,75,-50,-41,-18,-1,30,-70,-101,118,-102,62,16,55,81,-66,-44,-12,-44,-72}, 78), com.pp.gossiphub.Guard.d(new byte[]{-34,-63,-86,-104,125,8,20,18,-28,-61,-90,-62,46,0,115,59,11,-7,-41,-6,-69,97,71,55,6,-25,-109,-6,-67,102,1,110,92,110,43,89,-37,61,23,111}, 141))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,20,80,105,113,-19,-117,-64,71,105,14,108,6,-93,-102,-93,-59,30,64,25,96,29,-70,-117,122,-103,62,36,-10,21,-78,-117,-78,-42,29,79,104,71,-20,-115,-11,-119,46,6,-26,5,-94,-74,-94,-57,40,127,25,80,28,-67,-91,-71,-33,26,86,115,68,-13,-107,-38,-112,41,28,-19,-60,88,75,47,13,-88,-32,-92,-105,119,13,21,21,13,-4,-46,-11}, 83), com.pp.gossiphub.Guard.d(new byte[]{-35,-50,-82,-106,53,113,63,7,-15,-109,-12,-47,67,95,43,8,-24,-117,-103,-116,100,66,37,17,-21,-47,-30,-55,83,126,88,56,83,-35,-37,-86,-116,56,98,32,6,-15,-35,-8}, 156)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-45,-107,50,44,50,86,-101,15,-82,-53,25,75,109,118,-24,-128,-63,-123,34,11,-30,1,-90,-116,30,-67,-38,14,90,126,117,-9,-112,-6,-108,53,12,49,86,-71,14,-83,-54,39,74,110,105,-25,-128,-3,-124,36,47,33,70,96,-2,-101,-30,-101,60,9}, 24), com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-6,-70,119,94,56,6,-76,-107,-14,-78,113,92,38,77,-59,-59,-96,-116,107,83,41,23}, 94))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,67,4,-91,-118,-95,-58,-51,126,27,99,27,-68,-105,-72,-47,41,85,114,108,-14,-106,-41,-113,40,12,-20,11,-84,-126,-88,-64,7,69,99,124,-30,-122,-57,-65,-40,47,-100,59,92,-85,-40,-15,-29,-75,84,117,97,49,-48,-23,-62,109,11,74,10,-81,-112,-89,-63,8,68,101,125}, 135), com.pp.gossiphub.Guard.d(new byte[]{-60,-34,-93,-121,96,69,63,15,-19,-120,-127,-109,96,72,99,46,-18,-61,-44,-2,-37,60,104,57,22,-22,-46,-10,-73,123,92,33,5}, 145))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,90,-31,-121,-78,-66,-37,50,91,124,71,-8,-111,-26,-107,51,62,50,87,-113,15,-82,-53,62,75,109,110,-24,-127,-21,-123,35,36,34,71,-78,63,-34,-5,-48,123,28,103,24,-79,-79,-75,-46,57,82,119,78,-17,-120,-11,76,-93,-26,-65,-58,39,-58,-30,-61,-82,66,102,71,31,-71,-101,-68,-36,60,-112,-8,-36,54,-43,-14,-10,114,23,79,15,-87,-90,97,-117,44,8,40,64,-117,-59,-30,-45,98,7,126,63,88,-102,-36,-3,-41}, 164), com.pp.gossiphub.Guard.d(new byte[]{45,-16,-35,-87,-114,57,116,50,0,-16,-40,-13,-80,104,64,46,29,-2,-116,-29,-90,127,6,103,87,103,36,80,-45,49,16,22,126,86,-68,-6,-81,-115,119,26,18,7,-3,-59,-73}, 126)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,109,-25,-128,-38,-124,36,41,-31,0,89,-80,-35,-6,-59,122,31,95,23,-80,-99,-76,-43,44,81,118,95,46,-51,-22,-2,106,14,87,7,-95,-94,-92,-59,42,65,102,103,-34,-3,-102,-56,90,121,30,75,22,-78,-77,-77,-44,63,80,105,86}, 170), com.pp.gossiphub.Guard.d(new byte[]{-50,-37,-71,-125,43,103,32,6,-30,-44,-27,-89,108,75,47,19,95,-72,-99,-97,-119,99,73,44,24,-74,-14,-79,-98,97}, 143))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,3,40,65,-72,-59,-30,-16,98,6,95,63,88,-93,-36,-3,-54,-71,88,113,78,-11,-110,-19,-110,55,0,47,73,-128,-52,-19,-10,-87,72,97,74,-27,-125,-62,-126,39,24,95,121,112,-4,-99,-59,89,120,17,69,-43,-12,-107,-7,-111,55,46,46,75,-66,11,-86,-49,36,71,97,100,-28,-123,-6,-127,39,18,94,123,99}, 107), com.pp.gossiphub.Guard.d(new byte[]{-127,-97,120,75,63,76,-40,-33,-69,-113,98,6,7,11,-20,-47,-75,-64,-39,62,12,113,47,-5,-55,-8,-75,121,90,39,7,-78,-16,-68,-125}, 209))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-58,125,27,86,26,-65,-106,-73,-48,43,84,117,66,-15,-105,-62,-114,43,51,-21,10,-81,-102,-89,-63,2,68,101,79,-31,-121,-72,-66,-37,46,-101,58,95,-76,-41,-16,-53,116,21,85,17,-74,-123,-82,-53,50,75,108,81,40,15,10,19,-86,-125,34,70,-89,50,-34,-6,-44,123,29,127,24,-80,-112,124,84,-72,-110,49,86,-118,-50,-21,-13,107,13,66,-59,-25,-128,-38,-124,36,47,33,70,80,-2,-101,-30,-101,60,19}, 64), com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-67,-119,110,25,20,18,-32,-48,-72,-45,80,72,32,14,-3,-34,-20,-61,70,95,102,71,-73,71,68,112,48,17,112,118,94,-74,-100,-102,-113,109,87,122,34,-12,-60}, 158)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-125,-59,-30,-4,98,6,75,-1,30,-69,-87,-69,-35,6,88,112,113,-11,-110,-5,82,113,22,92,-50,-19,-118,-25,-118,46,41,39,64,-67,-60,-28,-17,97,6,32,62,91,-94,-37,-4,-55,-72,87,112,114,-12,-107,-6,-111,54,51,46,74,-117,-53,-20,-4,104,0,75,5,-94,-68,-94,-57,48}, 200), com.pp.gossiphub.Guard.d(new byte[]{5,22,-10,-50,-32,-100,-111,116,82,40,90,-65,-104,-107,-103,122,71,39,23,-29,-61,-17,-89,99,70,46,9,-3,-57,-75}, 68))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,30,87,112,93,-12,-107,-32,-111,54,16,46,75,-94,-53,-20,-42,104,1,89,5,-93,-92,-94,-57,33,-65,94,123,86,-5,-100,-26,-104,49,30,53,82,-85,18,126,80,111,8,127,12,-83,-108,-87,-50,0,70,99,73,-29,-124,-7,64,-97,56,15,60,93,-113}, 90), com.pp.gossiphub.Guard.d(new byte[]{106,48,22,-28,-106,-6,-44,95,91,39,21,-4,-114,-113,-125,100,89,61,72,-95,-122,-119,-117,96,73,97,54,30,-14,-56,-71}, 58))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,55,78,106,97,-21,-116,-25,-120,33,24,37,66,-77,-62,-26,-19,-97,56,34,-4,27,-68,-127,-72,-48,27,85,114,108,-14,-106,-41,-113,40,49,-20,11,-84,-123,-88,-63,56,69,98,100,-30,-121,-22,-65,-40,35,92,125,66,57,16,27,0,-69,-108,51,85,-74,29,-81,-55,37,76,108,65,-23,-113,-31,79,-91,-113,-29,2,-89,-91,-33,-8,-30,124,28,81,-44,-8,-111,-55,-107,51,62,50,87,-65,-49,-24,-45,108,13,96}, 81), com.pp.gossiphub.Guard.d(new byte[]{-53,-38,-73,-121,96,19,1,5,-15,-56,-85,-51,78,82,58,8,-5,-44,-26,-51,72,85,108,65,-79,125,62,78,-50,46,10,112,88,-68,-106,-108,-127,103,93,124,36,-18,-34}, 152)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,26,94,123,99,-5,-99,-46,88,119,16,64,20,-76,-83,-79,-41,8,78,107,68,-21,-116,-15,72,103,0,86,-60,-29,-124,-35,-128,-40,25,93,122,85,-6,-97,-32,87,118,19,83,19,-76,-103,-80,-55,18,77,107,108,-22,-113,-35,-121,33,40,36,69,-99,-63,-26,-17}, 97), com.pp.gossiphub.Guard.d(new byte[]{82,71,37,31,-81,-19,-94,-123,101,89,105,78,-89,-31,-96,-119,112,2,8,14,21,-5,-34,-88,-108,104}, 19))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,70,63,88,-75,-36,-3,-56,121,30,104,22,-77,-102,-77,-44,46,80,105,113,-19,-117,-52,-118,47,9,-25,6,-93,-100,-93,-59,12,64,25,65,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-4,-111,54,16,46,75,-92,-53,-20,-41,-88,71,96,73,-28,-124,-61,-127,38,39,94,122,113,-5,-100,-58,88,119,16,70,-44,-13,-108,-4,-112,40,35,45,74,-92,-54,-17,-42,103,0,119,4,-92,-93,97,-128,-39,44,93,122,110}, 130), com.pp.gossiphub.Guard.d(new byte[]{124,58,12,-31,-62,-92,-120,40,101,41,10,-9,-41,-30,-57,32,83,81,62,23,-69,-20,-72,-108,98,83}, 47))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-74,-51,-21,-26,106,15,102,7,-96,-101,-92,-59,50,65,103,82,30,-69,-93,123,-102,63,0,55,81,-104,-44,-11,-19,113,23,72,14,-85,-80,107,-118,47,4,39,64,-69,-60,-27,-27,97,6,21,62,91,-94,-37,-4,-63,-72,-97,-102,-125,58,19,-78,-42,55,-126,46,74,-92,-53,-19,-62,104,0,96,-52,36,8,98,-127,38,26,94,123,99,-5,-99,-46,85,119,16,74,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-29}, 208), com.pp.gossiphub.Guard.d(new byte[]{97,60,17,-3,-38,-19,-65,127,75,46,13,-89,-28,-68,-108,98,81,50,64,87,-46,-53,-14,-37,43,-37,-40,-28,-92,-128,-28,-38,50,26,112,46,-5,-39,-93,-58,94,72,56}, 50)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-13,117,18,76,18,-74,-69,111,-114,43,57,43,77,-106,-56,-32,-31,101,2,107,-62,-31,-122,-84,126,-99,58,39,58,94,-97,-41,-16,-37,116,21,106,-47,-16,-119,-55,-115,42,3,42,79,-108,-57,-31,-30,100,5,87,1,-89,-110,-34,-5,-29,123,28,105}, 56), com.pp.gossiphub.Guard.d(new byte[]{-47,-38,-70,-126,44,104,37,0,-26,-44,-26,-61,36,100,39,12,-13,-65,-9,-77,-106,126,89,45,23,-27}, 144))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-113,-56,-31,-50,101,2,113,2,-89,-97,-33,-8,-45,124,29,101,25,-66,-88,-74,-46,19,83,116,80,48,-49,-24,-30,108,13,98,9,-82,-103,-90,-61,52,67,101,108,-32,-71,-94,-67,-38,36,-102,57,94,-69,-42,-14,-11,115,20,105,16,-88,-93,-83,-54,20,-118,41,78,-108,6,-91,-62,46,66,102,109,31,-72,-110,-68,-35,36,89,126,69,-10,-110,-43,83,114,23,98,15,-88,-72}, 203), com.pp.gossiphub.Guard.d(new byte[]{5,49,27,-17,-37,-94,-38,91,87,56,5,-31,-108,-11,-46,93,95,44,5,-83,-6,-86,-122,124,77}, 64))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,10,49,87,-126,-50,-21,-62,107,12,119,8,-95,-106,-91,-61,14,66,103,127,-33,-2,-101,-49,-101,61,38,56,80,-111,-43,-14,-34,-78,81,118,67,-18,-117,-14,-117,44,46,40,65,-84,-59,-30,-35,98,7,120,-1,-42,81,74,117,90,121,31,112,-37,-11,-109,-5,-110,54,27,47,73,-85,5,107,65,-87,72,97,99,-27,-126,-36,-126,38,43,-110,62,91,-125,-37,-3,-12,120,17,121,21,-78,-115,-78,-41,58}, 116), com.pp.gossiphub.Guard.d(new byte[]{3,2,-17,-33,-72,-53,93,72,62,2,-90,-25,-67,-109,99,82,51,127,86,-47,-54,-11,-38,40,-38,-41,-27,-89,-127,-29,-37,49,27,111,47,-8,-40,-92,-57,93,73,55}, 80)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-115,-57,-32,-6,100,4,73,-63,-32,-71,-85,-67,-37,4,90,126,127,-9,-112,-3,-108,53,10,-15,16,-87,-67,109,-116,45,54,41,79,-128,-58,-29,-54,99,4,121,-64,31,-72,-70,-68,-35,50,89,126,107,-10,-110,-45,-109,52,36,48,72,-125,-51,-22,-12,106,15,120}, 202), com.pp.gossiphub.Guard.d(new byte[]{-118,-97,125,71,103,37,-22,-51,-83,-111,33,6,31,25,24,-15,-56,-6,-80,118,93,51,22,-32,-36,-96}, 203))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,90,30,-70,-79,-69,-36,54,88,113,72,-11,-110,-3,-110,54,59,-17,-63,45,-52,-19,-27,105,14,111,6,-93,-102,-93,-60,49,64,24,83,29,-70,-89,-70,-33,39,-105,54,83,-72,-45,-11,-16,112,9,118,13,-85,-90,-86,-49,23,-121,38,67,-105,3,-94,-57,45,127,25,80,28,-67,-107,-71,-34,41,86,115,70,-13,-107,-48,80,111,8,127,12,-83,-65}, 161), com.pp.gossiphub.Guard.d(new byte[]{122,55,20,-9,-105,-7,-43,81,93,55,3,-9,-42,-18,-81,99,68,57,29,-88,-127,-26,-87,107,64,41,65,-42,-2,-46,-88,-103}, 59))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,101,28,-68,-73,-71,-34,57,86,115,74,-13,-108,-31,-112,40,35,45,74,-108,10,-87,-50,63,70,98,105,-29,-124,-34,-128,-40,25,93,122,103,58,-39,-2,-37,118,19,106,19,-76,-74,-80,-55,36,77,106,85,-22,-113,-16,71,-82,-23,-78,-51,34,-63,-25,-8,83,125,27,115,26,-66,-109,-73,-47,51,-99,-13,-39,49,-48,-23,-21,109,10,84,10,-82,-93,106,-122,35,59,35,69,-116,-64,-103,-15,-99,58,5,58,95,-78}, 159), com.pp.gossiphub.Guard.d(new byte[]{69,88,53,1,-26,-111,-125,-101,111,74,41,75,-56,-48,-72,-122,117,86,100,75,-50,-41,-18,-1,-49,-1,-68,-56,72,-84,-120,-2,-42,62,20,18,7,-27,-33,-30,-70,108,92}, 22)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-45,-101,60,17,56,81,-88,-43,-14,-61,114,22,93,15,-88,-79,-84,-51,53,-123,-24,7,-96,-80,-92,-60,29,65,103,88,30,-69,-108,-69,-36,33,-104,55,80,-122,20,-77,-44,4,80,105,80,-19,-118,-13,-118,46,37,39,64,-102,-60,-27,-52,-95,64,25,66,29,-69,-68,-70,-33,54,87,112,77,52,-45,-12,-12,112,9,81,13,-85,-96,106,-119,46,32,38,67,-84,-61,-28,-3,96,56,57,61,90,-114,-38,-2,-11,119,16,74}, 30), com.pp.gossiphub.Guard.d(new byte[]{-53,-36,-68,-120,38,96,42,6,-16,-58,-71,-13,-34,94,83,50,20,-22,-104,-15,-42,86,65,32,6,-2,-35,-17,-87,104,65,56,74,-64,-58,-83,-125,102,80,44,16}, 138))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-84,-89,-87,-50,41,70,99,90,-29,-124,-15,-128,-40,19,93,122,100,58,-39,-2,-59,118,18,83,19,-76,-100,-80,-56,9,77,106,89,42,-55,-18,-53,102,3,122,3,-92,-90,-96,-7,-44,125,26,101,26,-65,-128,119,94,-39,-62,-3,-46,-15,-105,-24,67,109,11,99,10,-82,-114,-89,-63,35,-124,35,68,-81,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-32,116,20,95,17,-74,-105,110,-115,42,62,42,78,-123,-57,-32,-54,100,5,124,1,-90,-75,23}, 143), com.pp.gossiphub.Guard.d(new byte[]{16,15,-32,-46,-53,-2,-79,121,77,63,21,-72,-11,-81,-123,117,64,33,81,-72,-29,-72,-61,44,26,-88,-23,27,-107,-10,-43,36,110,35,25,-96,-36,-33,-83,-43}, 67))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{5,42,-94,-32,-75,-85,-111,61,108,55,27,-32,-104,55,80,-122,20,-77,-44,41,80,104,99,-19,-118,-31,-118,47,23,39,64,-92,4,-93,-60,20,64,25,118,29,-69,-74,-70,-33,7,87,113,120,-12,-107,-30,-111,55,36,46,75,-66}, 68), com.pp.gossiphub.Guard.d(new byte[]{12,37,-85,-21,-68,-100,104,6,21,8,-30,-37,-31,-58,-33,77,77,57,30,-2,-103,-101,-104,120,65,38,28,-2}, 77)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,122,21,-77,-66,-78,-41,63,79,104,65,-20,-115,-13,-119,46,25,38,67,-76,-61,-27,-26,96,57,14,-3,28,-67,-110,-71,-34,40,86,114,107,-13,-108,-1}, 152), com.pp.gossiphub.Guard.d(new byte[]{93,91,36,82,-27,-33,-17,-69,126,73}, 21))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-124,36,5,-17,-64,-40,82,92,41,21,-7,-47,-8,-91,121,86,63,22,-26,-111,-104,-122,122,13,103,75,-59,-39,-83,-119,38,117,37,13,-25,-51,-25,-1,30,-69,-90,-69,-36,39,88,113,92,-11,-110,-31,-110,54,55,-17,14,-85,-69,-85,-51,14,72,97,72,-27,-125,-60,-126,39,16,-97,62,91,-113,-37,-4,-45,120,17,102,-43,68,99,114,-111,54,3,46,75,-78,-53,-20,-59,104,1,116,-59,-28,-123,-40,-127,38,45,94,122,123,59,-38,-1,-2,119,16,109,20,-75,-98,-79,-41,8,-114,45,74,-104,10,-87,-50,2,70,99,123,-29,-123,-54,77,-97,56,5,60,93,-91,-39,-2,-18,118,18,89,19,-76,-92,112,-113,40,20,44,77,-90,-55,-17,-32,102,0,96,-23}, 100) +
                        com.pp.gossiphub.Guard.d(new byte[]{-57,-31,-51,-86,-125,-127,-114,105,113,77,125,-100,61,22,57,94,-87,22,7,27,-16,-39,-76,-124,124,14,-83,-54,42,74,110,101,-25,-128,-11,-124,37,8,33,70,94,-2,-101,-30,-101,60,48,56,81,-66,21,-76,-43,55,81,119,104,-18,-117,-39,-117,45,46,-24,7,-96,-119,-92,-60,5,65,102,68,30,-70,-69,123,-102,63,63,55,80,-113,-44,-12,-1,113,22,84,14,-85,-110,-85,-52,39,72,97,66,-27,-125,-56,66,97,6,7,62,91,-98,-37,-4,-17,120,16,91,21,-78,-100,-78,-41,46,-113,46,75,-86,-53,-20,-42,104,0,89,5,-93,-92,98,32,-16,-17,-46,-92,-36,-5,-100,-11,-104,49,8,-11,-72,124,81,58,80,-39,-49,-95,-103,110,10,-87,-50,33,70,99,91,-29,-124,-23,-128,-38,58,-73}, 39) +
                        com.pp.gossiphub.Guard.d(new byte[]{36,68,-85,15,96,120,45,-23,-35,-68,-97,62,24,-73,-48,16,84,117,88,-15,-106,-7,-114,43,4,-21,10,-81,-114,-89,-64,58,68,100,125,-31,-121,-72,126,-99,58,19,58,95,-90,23,-74,-45,2,83,117,118,-16,-119,-4,-115,43,44,42,79,-113,7,-90,-61,17,67,100,95,-32,-71,-89,-67,-37,22,90,127,109,-9,-111,-40,-108,53,5,49,86,-80,-50,-21,-56,-85,74,111,80,-25,-127,-56,-124,37,61,33,71,120,-2,-101,-64,91,-78,89,126,89,-10,-110,-39,-109,52,30,48,73,-80,-51,-22,-2,106,14,69,7,-96,-99,100,-125,37,9,32,120,85,-3,-101,-3,83,-71,88,113,112,-11,-110,-5,-110,55,2,47,72,-104,12,-85,-52,28,72,97,86,-27,-125,-62,-126,39,8,-98}, 196),
                        com.pp.gossiphub.Guard.d(new byte[]{95,-93,-116,-97,-117,121,8,96,42,-28,-47,-83,-127,105,0,109,49,30,-9,-34,-82,-39,80,94,34,85,-65,-109,-99,-127,117,65,110,61,-19,-59,-81,-123,47,7,-92,-27,16,-125,-78,-128,110,122,82,125,29,-18,-50,-74,-43,100,79,59,23,-32,-110,-90,-103,123,70,109,24,-29,-49,-23,-113,102,75,32,74,-119}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{91,-90,-121,-106,-116,103,72,98,34,-17,-10,-48,-82,-36,116,72,121,42,-8,-43,-66,-111,103,65,113,22,-3,-63,-96,-52,111,88,38,24,-29,-55,-78,-118,47,2,36,14,11,-5,-49,-4,-115,123,85,45,18,-74,-44,-70,-105,50,69,49,31,-82,-20,-68,-101,102,80,104,8,-12,-123,-120,-116,97,74,96,9,31,-15,-55,-66,-44,19}, 105) +
                        com.pp.gossiphub.Guard.d(new byte[]{38,26,115,33,-12,-36,-86,-115,121,12,108,57,-3,-55,-96,-125,34,4,42,12,-95,-60,-51,-79,-115,120,84,45,23,-72,-61,-71,-43,118,74,34,16,-29,-36,-18,-98,120,74,45,12,-5,-121,-91,-119,97,66,44,13,-7,-65,-106,-88,-116,59,78,54,88,-6,-41,-83,-44,95,68,127,80,-67,-101,-3,-59,42}, 21)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-50,-22,-53,-91,-118,-18,-92,102,83,43,7,-21,-126,-126,-120,-98,113,78,124,56,-24,-52,-79,-124,115,71,116,88,-78,-2,-96,-118,96,13,28,10,-28,-52,-92,-64,38,-59,-30,-7,98,7,126,63,88,-73,-36,-3,-56,121,31,80,-42,-11,-110,-60,-110,54,55,47,72,-93,-52,-20,-19,105,14,119,-58,-27,-126,-48,-126,39,10,95,120,77,60,107,10,89,120,17,122,21,-78,-115,-78,-41,60,79,104,95,44,-53,-20,-13,104,1,116,5,-93,-92,98,-127,38,25,94,123,68,-5,-100,-11,-104,48,49,-11,20,-75,-95,113,-112,41,43,45,74,-108,-54,-18,-29,-86,70,99,92,-29,-124,-2,-128,-39,7,93,123,118,-6,-97,-51,87,118,19,109,19,-76,-99,-80,-56,9,77,105,79,0}, 46) +
                        com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-55,-82,-65,-3,-78,-107,117,73,121,87,-73,-16,-96,-111,127,18,126,80,-51,-63,-94,-97,127,10,-87,-50,43,70,98,99,-29,-124,-38,-128,-40,25,-99,60,93,-99,-39,-2,-19,118,18,89,19,-76,-86,-80,-55,48,77,106,69,-22,-113,-20,-121,33,46,-28,3,-92,-103,-96,-7,-4,125,26,77,26,-66,-75,-73,-48,58,84,117,76,49,-48,-23,-36,109,10,116,10,-81,-66,-89,-63,2,-124,-126,-110,113,76,70,126,-99,58,62,58,95,-67,-41,-16,-39,116,21,108,-47,55,109,33,2,-1,-33,-22,-88,100,75,97,69,100,5,100,1,-90,-96,-34,-5,-44,123,31,125,-14}, 35) +
                        com.pp.gossiphub.Guard.d(new byte[]{-88,-64,47,-117,-28,-60,78,68,54,58,18,-70,-100,59,92,-100,-40,-15,-36,117,18,101,18,-73,-104,111,-114,43,10,43,76,-74,-56,-32,-7,101,3,68,-62,-31,-122,-115,-66,-38,27,91,124,84,-8,-112,-47,-107,50,1,-14,17,-74,-87,-82,-53,36,75,108,91,-24,-127,-45,69,100,5,87,1,-90,-81,-34,-6,-3,123,28,113,-40,-9,-112,-38,-108,53,30,49,86,-115,14,106,45,-2,-34,-90,-59,67,84,44,18,-26,-123,-31,0,89,-78,-35,-5,-10,122,31,119,23,-80,-103,-76,-43,43,81,118,81,-18,-117,-4,75,106,15,93,7,-96,-107,-92,-60,3,65,102,119,-33}, 72),
                        com.pp.gossiphub.Guard.d(new byte[]{36,26,115,38,-16,-64,-17,-55,65,77,62,4,-22,-64,-25,-91,109,69,44,17,-95,-29,-51,-85,-108,111,94,40,89,-77,-105,-103,-123,113,93,114,33,-15,-63,-85,-127,43,11,-88,-23,28,-121,-89,-112,112,76,111,18,-7,-15,-35,-82,-36,122,79,45,23,-6,-41,-95,-99,112,83,61,28,-10,-128,-57}, 21) +
                        com.pp.gossiphub.Guard.d(new byte[]{1,124,81,-64,-58,-83,-122,44,104,37,0,-26,-44,-26,-54,36,101,55,4,-20,-65,-111,-3,-66,116,85,42,12,-73,-33,-69,-44,119,64,62,0,-21,-63,-70,-126,43,75,39,12,-89,-46,-92,-108,35,99,49,16,19,-25,-99,-77,-119,58,123,55,24,-27,-63,-12,-78,126,93,126,101}, 51) +
                        com.pp.gossiphub.Guard.d(new byte[]{-30,-34,47,123,62,9,-85,-115,-123,-115,113,67,41,67,-93,-60,-82,-110,-33,82,88,42,30,-10,-103,-102,-114,102,84,39,0,-78,-103,-99,-114,118,13,0,29,-92,-119,-7,-41,54,12,100,69,-94,-43,-81,-72,-103,113,89,123,59,-20,-52,-72,-37,81,70,58,4,-12,-111}, 209)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{67,101,70,46,63,25,17,29,-18,-44,-70,-112,55,117,39,13,-29,-58,-66,-48,66,71,35,9,-7,-118,-99,-111,100,73,42,10,-93,-119,-31,-81,-113,123,83,124,43,-5,-41,-67,-101,49,21,-76,-43,8,81,118,81,-18,-117,-26,-117,44,27,40,64,-127,5,-92,-59,21,65,103,88,30,-69,-110,-69,-35,30,88,113,70,53,-44,-11,-31,113,22,101,14,-85,-100,107,-118,47,4,39,64,-69,-60,-27,-50,97,6,13,-2,29,-70,-67,-70,-33,32,87,112,89,-12,-108,-43,81,112,9,93,-51,-20,-115,-49,-119,46,56,38,66,-113,14,-94,-57,56,127,24,98,28,-67,-93,-71,-33,26,86,115,97,51,-46,-9,-55,111,8,97,12,-84,-83,-87,-51,35,-84}, 163) +
                        com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-53,-84,-127,-125,-80,-105,115,79,123,85,-71,-21,-94,-124,114,81,115,93,-79,-9,-86,-125,126,12,-85,-52,37,72,96,97,-27,-126,-40,-126,38,39,-97,62,91,-101,-37,-4,-29,120,16,91,21,-78,-88,-78,-41,46,79,104,67,-20,-115,-18,-119,47,44,-26,5,-94,-101,-94,-57,2,127,24,75,28,-68,-73,-71,-34,56,86,115,74,51,-46,-9,-42,111,8,114,12,-84,-75,-87,-49,0,-122,-124,-108,115,78,56,64,-97,56,17,60,93,-92,25,20,24,-11,-34,-12,-91,115,93,37,10,-82,77,106,77,-22,-113,-9,-121,32,13,36,70,-90,43}, 37) +
                        com.pp.gossiphub.Guard.d(new byte[]{-47,-9,-58,-96,-115,-21,-89,111,95,45,11,-95,-123,36,69,-92,-63,-26,-32,-98,58,35,59,93,-98,24,-73,-48,39,84,116,117,-15,-106,-30,-114,42,43,43,76,-69,8,-89,-64,3,68,101,74,-31,-122,-115,-66,-37,9,-101,-14,25,-66,-103,-74,-46,25,83,116,94,-16,-119,-16,-115,42,62,42,78,-123,-57,-32,-35,-92,67,101,73,-32,-72,-104,-67,-37,61,-109,-7,24,-79,-91,117,83,-46,-57,-91,-97,34,122,44,28,-84,-118,41,78,-65,-58,-30,-23,99,4,107,0,89,-95,-35,-6,-38,-70,89,126,98,-10,-109,-4,-109,53,60,48,73,-111,-51,-21,-26,106,15,120,7,-95,-82,-92,-59,48,-127,32,121,107,-3,-102,-21,-102,62,57,55,80,-67,21}, 49),
                        com.pp.gossiphub.Guard.d(new byte[]{-25,-37,52,103,51,1,-80,-120,-126,-116,121,69,41,1,-88,-28,-76,-100,116,87,45,65,-51,-10,-48,-72,-114,59,110,32,27,-8,-39,-69,-44,56,18,30,0,-22,-64,-19,-68,106,68,44,4,-96,-122,-79,-117,35,67,52,20,16,-77,-34,-77,-107,116,92,59,3,-72,-65}, 214) +
                        com.pp.gossiphub.Guard.d(new byte[]{100,91,-76,-29,-69,-110,123,15,13,2,-27,-59,-71,-55,39,7,21,16,-10,-60,-89,-63,47,63,121,56,17,-24,-102,-80,-106,55,82,39,27,-29,-42,-66,-121,97,14,44,2,-17,-118,-67,-119,119,6,4,20,-13,-50,-72,-64,-112,108,29,16,20,-7,-46,-8,-95,119,89,33,22,-68,-69}, 86) +
                        com.pp.gossiphub.Guard.d(new byte[]{7,125,82,-60,-61,-86,-50,42,96,46,28,-20,-60,-32,-58,99,75,49,66,-51,-59,-55,-69,-111,60,121,35,9,-7,-60,-91,-43,60,126,51,9,-80,-29,-72,-61,44,25,122,89,-95,-121,-32,-59,87,83,39,4,-28,-65,-19,-72,-112,126,89,45,23,-27,-105}, 52)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-81,-55,42,-126,-21,-51,69,73,50,8,-26,-52,-29,-78,104,78,31,20,28,-15,-101,-15,-39,87,71,51,27,-76,-29,-77,-97,117,67,105,77,108,13,80,9,-82,-103,-90,-61,46,67,100,83,-32,-72,-71,125,-100,61,45,57,95,-112,-42,-13,-38,115,21,86,16,-87,-98,109,-116,45,57,41,78,-83,-58,-29,-44,-93,66,103,76,31,-72,-125,-68,-35,54,89,126,69,54,-43,-14,-11,114,23,104,15,-88,-127,-84,-52,13,-119,40,65,-107,5,-92,-59,7,65,102,64,30,-70,-73,118,-102,63,0,55,80,-86,-44,-11,-21,113,23,66,14,-85,-71,107,-118,47,17,39,64,-87,-60,-28,-27,97,5,27,-44}, 79) +
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-52,-83,-126,-126,-113,-106,112,78,124,84,-70,-23,-79,-103,101,21,123,83,-48,-34,-65,-100,122,72,62,24,-86,73,110,75,-26,-126,-61,-125,36,58,32,120,121,61,-36,-3,-3,121,30,77,22,-78,-71,-77,-44,10,80,105,80,-19,-118,-27,-118,47,12,39,65,-114,4,-93,-60,57,64,25,92,29,-70,-83,-70,-34,21,87,112,90,-12,-107,-20,81,112,9,104,13,-86,-108,-86,-50,23,71,97,98,36,98,50,17,-20,-26,-98,61,90,-73,-38,-1,-58,-73,-6,-70,-105,120,18,7,17,-29,-37,-88,-52,-21,-116,-17,-120,33,25,37,66,-85,-62,-28,-60,117}, 38) +
                        com.pp.gossiphub.Guard.d(new byte[]{-107,51,26,-4,-47,55,124,58,12,-21,-50,-19,-55,-24,-127,-32,-123,34,28,34,70,-97,-1,-103,-38,92,123,28,97,24,-80,-69,-75,-46,12,82,118,119,-17,-120,-47,76,107,12,79,8,-95,-114,-91,-62,49,66,103,117,-33,54,-35,-6,-43,122,30,85,23,-80,-102,-76,-43,44,81,118,122,-18,-118,-63,-117,44,17,-24,7,-95,-115,-92,-60,41,65,103,121,-41,61,-36,-3,-23,-71,-97,-106,-125,97,91,126,38,-16,-64,-24,-50,-19,-118,-13,-118,46,37,39,64,-81,-60,-27,-35,97,6,30,-2,29,-70,-82,-70,-33,48,87,113,120,-12,-107,-51,-111,55,34,46,75,-68,-53,-19,-30,104,1,116,-59,-28,-123,-41,-127,38,47,94,122,125,-5,-100,-15,89}, 117),
                        com.pp.gossiphub.Guard.d(new byte[]{35,31,112,59,-17,-35,-20,-52,70,72,61,9,-27,-51,-28,-77,107,79,96,21,31,-16,-100,-16,-38,86,72,50,24,-75,-28,-78,-100,116,92,104,78,-7,-61,-21,-117,124,92,40,75,-26,-53,-83,-116,100,67,75,112,119}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{3,126,79,-34,-60,-81,-128,42,106,39,14,-24,-42,-28,-52,34,113,41,49,13,-67,-109,-5,-72,118,87,36,2,-16,-58,-96,-46,120,94,111,10,-1,-61,-69,-114,102,95,41,70,-28,-54,-89,-62,117,65,79,126,60,-20,-53,-74,-128,56,88,36,85,-40,-36,-79,-102,48,121,47,1,-7,-50,-28,-29}, 49) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,89,-74,-32,-89,-106,50,22,3,27,-17,-54,-87,-52,42,79,39,21,-90,-10,-80,-126,101,68,96,29,7,-19,-35,-88,-119,57,16,26,23,-19,-108,-97,-124,63,16,125,91,-67,-123,-21,-52,41,105,50,18,-22,-119,-105,-125,113,0,108,46,24,-7,-33,-5}, 88)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-37,-3,-34,-74,-105,-15,-71,117,70,60,18,-8,-113,-118,-97,109,76,37,7,-88,-29,-87,-110,106,3,105,65,-49,-17,-37,-77,-36,75,91,55,29,-5,-111,-11,20,-75,-88,-79,-42,49,78,107,70,-21,-116,-5,-120,32,33,-27,4,-91,-75,-95,-57,-8,126,27,114,27,-67,-66,-72,-47,38,-107,52,85,-127,-47,-10,-59,110,11,124,-53,-22,-113,-28,-121,32,27,36,69,-82,-63,-26,-19,94,125,26,93,26,-65,-128,-73,-48,57,84,116,117,49,-48,-23,-3,-83,76,109,111,-23,-114,-40,-122,34,47,-18,2,-89,-104,-33,-8,-62,124,29,67,25,-65,-70,-74,-45,1,-109,50,87,-87,-49,-24,-63,108,12,77,9,-83,-125,76}, 59) +
                        com.pp.gossiphub.Guard.d(new byte[]{-125,37,9,-18,-1,-67,114,85,53,9,-71,-105,-9,-91,97,85,62,27,-1,-47,-17,-63,45,107,46,7,-6,-120,39,64,-87,-60,-28,-27,97,6,36,62,90,-101,27,-70,-33,31,87,112,111,-12,-108,-33,-111,54,52,46,75,-78,-53,-20,-57,104,1,98,5,-93,-88,98,-127,38,39,94,123,126,-5,-100,-49,-104,48,59,53,82,-68,-46,-9,-50,-81,78,107,74,-21,-116,-10,-120,32,57,37,67,-124,2,0,16,15,-14,-60,-4,27,-68,-107,-72,-47,40,-107,-104,-100,113,90,112,57,-17,-63,-71,-114,42,-55,-18,-63,102,3,123,3,-92,-119,-96,-6,-38,-105}, 99) +
                        com.pp.gossiphub.Guard.d(new byte[]{-70,-34,49,-103,-10,-46,71,71,51,22,-11,-120,-18,13,-86,-115,-86,-49,55,71,97,122,-28,-124,-59,65,96,57,6,61,91,-106,-38,-1,-25,119,17,82,20,-75,-82,113,-112,41,40,45,74,-93,-54,-17,-38,103,0,80,-60,43,-62,-25,-50,-97,57,48,60,93,-75,-39,-2,-55,118,19,65,19,-75,-68,-80,-55,54,-115,44,76,-94,-55,-17,-52,102,2,98,-54,34,-63,-26,-52,94,-70,-3,-82,-114,118,21,3,23,-27,-109,-13,18,-73,-120,-81,-55,0,76,109,64,-23,-114,-8,-122,35,5,-29,2,-89,-75,-33,-8,-43,124,28,87,25,-66,-88,-74,-46,25,83,116,65,-16,-120,-59,-115,42,25,-22,9,-82,-78,-90,-61,52,67,101,96,-32,-71,-106,124}, 90),
                        com.pp.gossiphub.Guard.d(new byte[]{14,112,93,-56,-38,-86,-39,63,123,55,0,-6,-48,-70,-47,84,93,47,10,-29,-59,-22,-83,103,80,40,69,-81,-125,-115,-111,101,113,30,13,29,-11,-33,-75,-33,55,66,58,84,-14,-57,-91,-97,34,77,34,2,-27,-49,-86,-100,41,44}, 63) +
                        com.pp.gossiphub.Guard.d(new byte[]{100,91,-76,-29,-69,-110,123,15,13,2,-27,-59,-71,-55,39,7,21,17,-27,-50,-85,-113,97,63,17,125,59,-2,-41,-86,-40,126,88,117,16,-31,-35,-95,-108,96,89,35,76,-22,-60,-83,-56,115,71,53,68,-62,-46,-79,-116,-122,62,82,46,91,-42,-42,-69,-100,54,99,53,31,-25,-44,-2,-27}, 86) +
                        com.pp.gossiphub.Guard.d(new byte[]{-94,-98,-17,-69,126,73,107,77,-38,-36,-90,-127,96,3,99,4,-18,-46,-97,-115,-119,125,92,63,89,-38,-50,-90,-108,103,64,114,89,-35,-50,-74,-51,64,93,100,73,-70,-110,-10,-52,36,5,98,32,-11,-21,-47,-16,-88,122,74,121,43,-25,-45,-80,-112,50}, 145)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-104,48,17,-5,-44,52,126,48,5,-31,-51,-91,-52,92,75,63,13,-17,-55,-87,-128,57,110,32,19,11,-66,-18,-88,-102,116,93,120,92,-74,-6,-92,-106,124,17,0,14,-32,-56,-96,-52,42,-55,-18,-3,102,3,122,3,-92,-117,-96,-7,-52,125,27,92,-38,-7,-98,-64,-106,50,51,51,84,-65,-48,-24,-23,109,10,123,-54,-23,-114,-44,-122,35,14,35,68,-79,0,-33,-8,-47,124,29,100,25,-66,-101,-74,-45,38,-109,50,87,-106,-49,-24,-43,108,13,102,9,-81,-96,102,-123,34,48,-30,1,-90,-102,-34,-5,-29,123,29,82,-43,-9,-112,-19,-108,53,13,49,86,-106,-50,-22,-31,107,12,92,-56,-25,-128,-4,-124,37,14,33,71,120,-2,-104,-8,113}, 120) +
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-45,59,-100,-15,-77,96,71,35,31,-85,-123,-23,-83,105,67,55,3,-6,-126,-18,-64,-72,123,80,47,91,122,31,116,23,-79,-78,-76,-43,9,81,119,104,46,-51,-22,-20,106,15,82,7,-95,-88,-92,-59,25,65,102,97,30,-69,-110,-69,-36,61,88,112,125,53,-44,-11,-54,113,22,77,14,-85,-70,-85,-51,4,72,97,73,-27,-126,-3,66,97,6,25,62,91,-93,-37,-3,-26,120,16,81,-43,85,67,34,29,-23,-113,46,75,-96,-53,-20,-41,-88,-21,-87,-122,111,3,20,0,-20,-22,-37,-3,28,-67,-100,-71,-34,40,86,115,92,-13,-105,-11,122}, 85) +
                        com.pp.gossiphub.Guard.d(new byte[]{55,81,-68,26,115,85,-58,-47,-71,-117,42,12,-85,-52,47,72,97,89,-27,-125,-36,-126,38,39,-97,62,91,-113,-37,-3,-26,120,16,81,21,-78,-98,114,-111,54,41,46,75,-92,-53,-20,-37,104,1,83,-59,44,-61,-28,-49,96,56,51,61,90,-76,-38,-1,-58,119,16,64,20,-76,-65,-79,-42,55,-114,45,75,-93,-54,-18,-61,103,1,99,-51,35,-62,-25,-13,95,-71,-4,-87,-113,117,20,12,22,-26,-110,-12,19,-76,-119,-80,-56,3,77,106,65,-22,-113,-9,-121,32,4,-28,3,-92,-76,-96,-7,-42,125,27,86,26,-65,-89,-73,-47,24,84,117,66,-15,-105,-60,-114,43,30,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105,127}, 215),
                        com.pp.gossiphub.Guard.d(new byte[]{107,87,-72,-29,-73,-123,52,20,30,16,-27,-63,-83,-123,44,124,43,31,-19,-49,-87,-119,96,25,14,0,-13,-21,-98,-114,-120,122,84,61,88,-68,-106,-102,-124,118,92,113,32,-18,-64,-88,-128,44,10,61,7,-89,-57,-80,-112,108,15,34,15,17,-16,-40,-65,-113,52,51}, 90) +
                        com.pp.gossiphub.Guard.d(new byte[]{95,-94,-117,-102,-128,107,76,102,38,-21,-54,-84,-110,32,48,30,24,18,-2,-56,-66,-127,55,25,117,51,-10,-33,-94,-48,102,64,109,8,-7,-59,-71,-116,104,81,43,68,-30,-52,-91,-64,-117,127,77,124,58,-22,-55,-76,-114,54,90,38,83,-34,-34,-77,-124,46,123,45,7,-1,-52,-26,-19}, 109) +
                        com.pp.gossiphub.Guard.d(new byte[]{-83,-109,-4,-82,105,92,120,80,-63,-44,-94,-106,53,17,54,0,-4,-115,-101,-118,124,76,104,37,-1,-43,-91,-112,113,1,104,18,31,-27,-100,-105,-116,55,24,101,67,-91,-99,-13,-44,49,113,58,26,-30,-127,-97,-117,121,8,20,22,-32,-63,-89,-61}, 158)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{109,11,108,-60,41,15,11,7,-16,-54,-96,-118,33,99,77,63,7,-27,-101,-101,-112,117,23,125,85,-37,-61,-73,-97,48,127,47,3,-23,-57,-19,-55,-24,-127,-36,-123,34,29,34,71,-86,-1,-104,-17,-100,60,61,-7,24,-79,-95,-75,-45,20,82,119,94,-17,-119,-54,-116,45,26,-23,8,-95,-75,-91,-62,41,66,103,80,-33,-2,-101,-16,-101,60,7,56,81,-70,-43,-14,-63,-78,81,118,105,-18,-117,-12,-117,44,5,40,64,-127,5,-92,-59,17,-127,32,121,123,-3,-102,-60,-102,62,51,-6,22,-77,-116,-77,-44,46,80,105,119,-19,-117,-58,-118,47,61,-25,6,-93,-99,-93,-60,45,64,24,89,29,-71,-97,80}, 141) +
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-43,57,-98,-17,-83,98,69,37,25,-87,-121,-25,-89,104,73,44,66,-82,-128,-8,-69,-112,111,27,-70,-33,52,87,113,114,-12,-107,-55,-111,55,40,-18,13,-86,-84,-86,-49,18,71,97,104,-28,-123,-39,-127,38,33,94,123,82,-5,-100,-3,-104,48,61,-11,20,-75,-118,-79,-42,13,78,107,122,-21,-115,-60,-120,33,9,37,66,-67,2,-95,-58,-39,126,27,99,27,-67,-90,-72,-48,17,-107,-107,-125,98,93,41,79,110,11,96,11,-84,-105,104,43,-23,-58,-81,-61,84,64,44,42,27,-67,92,125,92,-7,-98,-24,-106,51,28,51,87,-75,58}, 83) +
                        com.pp.gossiphub.Guard.d(new byte[]{76,108,67,39,8,96,53,-15,-59,-92,-121,38,0,-33,-8,-37,124,29,101,25,-65,-88,-74,-46,19,-109,50,87,-88,-49,-23,-32,108,13,85,9,-81,-96,-90,-61,24,-125,34,71,-122,-1,-104,-11,-100,61,8,57,94,-126,22,125,-108,53,28,49,87,-126,-50,-21,-61,107,12,119,8,-95,-77,-91,-61,14,66,103,88,-33,-2,-102,-12,-101,61,18,56,80,-80,28,116,-109,52,34,-16,-56,79,88,56,4,-89,-3,-87,-105,33,5,-92,-59,58,65,103,82,30,-69,-106,-69,-36,38,88,113,87,53,-44,-11,-25,113,22,103,14,-86,-95,-85,-52,22,72,96,107,-27,-126,-13,-126,38,43,95,120,79,60,-37,-4,-20,120,17,102,21,-77,-78,-78,-41,56,-114}, 172),
                        com.pp.gossiphub.Guard.d(new byte[]{19,111,64,43,-1,-51,-4,-36,86,88,45,25,-11,-35,-12,-80,96,80,42,22,-82,-20,-91,-122,42,2,104,40,-10,-64,-86,-61,82,64,46,58,18,-70,-100,-81,-107,57,89,34,2,-6,-103,-80,-99,127,94,42,13,-7,-126,-63}, 34) +
                        com.pp.gossiphub.Guard.d(new byte[]{42,25,118,37,-3,-48,-71,-47,83,64,39,3,-1,-117,-27,-55,73,74,43,10,-92,-116,-30,-90,101,114,77,125,21,-11,-102,-67,-118,120,70,49,27,-28,-36,-15,-111,97,74,109,24,-22,-38,-23,-87,119,86,41,29,-93,-51,-77,-64,-77,113,94,55,91,-52,-40,-76,-126,115,27,94}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{-118,-10,-41,67,70,49,83,-75,-30,-92,-114,105,72,107,75,-20,-58,-70,-57,85,81,37,4,-25,-127,-126,-90,-114,124,79,40,90,-79,-11,-74,-114,53,120,37,92,-79,-126,-6,-34,36,12,109,74,-56,-35,-77,-119,40,112,34,18,-95,-13,-49,-69,-104,120,26}, 185)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{99,5,102,-50,-33,57,113,61,14,-12,-38,-80,-41,81,90,39,0,-5,-63,-16,-89,111,95,46,4,-8,-119,-29,-57,73,85,33,13,-94,-15,-95,-79,-101,113,27,123,-102,63,34,55,80,-85,-44,-11,-40,113,22,125,14,-86,-85,107,-118,47,63,39,65,-126,-60,-27,-52,97,7,56,62,91,-84,27,-70,-33,11,87,112,95,-12,-107,-30,81,-64,-1,-18,13,-86,-103,-86,-50,3,71,96,114,-28,-124,-55,65,96,57,36,61,90,-87,-38,-2,-1,-73,86,115,114,-13,-108,-23,-112,41,2,45,75,-116,10,-87,-50,20,-122,37,66,-122,-62,-25,-1,-97,57,54,-15,27,-68,-127,-72,-47,41,85,114,106,-14,-106,-35,-113,40,56,-20,11,-84,-112,-88,-63,42,69,99,100,-30,-124,-28,85}, 131) +
                        com.pp.gossiphub.Guard.d(new byte[]{-109,53,25,-2,-49,-18,-117,-19,-117,45,36,40,65,-74,-59,-30,-55,98,7,97,63,88,-93,-36,-3,-13,121,30,127,-42,-11,-110,-10,-110,54,55,47,72,-104,-52,-20,-19,-87,-19,-87,-125,119,67,58,66,-82,-128,-4,-79,-108,114,72,122,86,-72,-16,-77,-104,103,19,-78,-41,60,79,105,106,-20,-115,-47,-119,47,32,-26,5,-94,-119,-94,-57,27,127,24,117,28,-68,-73,-71,-34,49,86,115,90,-13,-108,-11,-112,40,37,-19,12,-83,-110,-87,-50,5,70,99,114,-29,-123,-52,-128,-39,49,93,122,69,58,-39,-2,-59,118,19,107,19,-76,-89,-80,-56,9,-115,-115,-101,122,69,49,71,102,3,104,3,-92,-97,96,19,17,-2,-41,-5,-84,120,84,34,19,-75,84,117,84,-15,-106,-16,-114,43,4,43,79,-83,34}, 115) +
                        com.pp.gossiphub.Guard.d(new byte[]{-67,-37,50,-108,-7,-33,91,83,35,17,-1,-107,-15,16,-87,-85,-83,-54,33,74,111,94,-25,-128,-19,-124,36,37,-31,0,89,-84,-35,-5,-4,122,31,117,23,-79,-78,-76,-43,32,-111,48,73,-94,-51,-22,-43,106,15,79,7,-96,-113,-92,-59,60,65,102,103,-34,53,-36,-3,-44,121,31,90,22,-77,-101,-77,-44,47,80,105,123,-19,-117,-58,-118,47,16,-25,6,-94,-116,-93,-59,39,64,24,120,-44,60,-37,-4,-22,-72,-112,-105,-68,52,114,39,5,-1,-113,-98,-127,109,82,109,73,-96,71,96,93,-28,-123,-18,-127,39,30,94,123,96,59,123,16,88,-40,-8,-4,-44,-13,-108,-3,-112,40,35,45,74,-92,-54,-17,-60,103,0,124,4,-91,-100,-95,-58,-49,-66,93,122,110,-6,-97,-24,-105,49,52,52,85,-70,16}, 93),
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-56,37,112,34,18,-95,-121,-13,-65,-120,114,88,50,89,-33,-40,-91,-122,125,67,114,57,-15,-35,-84,-126,126,11,97,73,-57,-41,-93,-117,36,115,35,15,-27,-13,-103,-3,-120,116,26,54,8,-14,-40,-11,-107,125,86,113,17,-6,-38,-94,-63,120,83,39,11,-87,-84}, 199) +
                        com.pp.gossiphub.Guard.d(new byte[]{-101,-26,-57,86,76,39,8,-94,-28,-82,-70,-116,122,69,123,85,-71,-5,-72,-97,123,71,115,93,-79,-9,-86,-125,126,12,45,24,-26,-59,-25,-126,119,75,51,6,-18,-41,-47,-2,-48,34,27,46,24,-24,-105,-105,-123,100,95,43,81,-1,-35,-18,-95,99,72,33,73,-34,-58,-86,-112,97,13,72}, 169) +
                        com.pp.gossiphub.Guard.d(new byte[]{-106,-22,-61,81,68,44,58,29,-23,-100,-4,-74,124,78,50,26,-78,-108,-75,-99,99,16,3,11,-5,-55,-89,-54,75,81,55,7,-10,-41,-29,-54,76,65,71,126,49,-22,-107,-6,-53,40,7,127,85,-78,-109,-90,-112,96,15,105,44,-59,-117,-117,-100,124,72,102,53,-24,-62,-69,-58,32,121,81,47,92,-38,-13,-7,-103,98,66,58,25,-14,-58,-72,-97,97,15}, 165)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{96,61,83,-1,30,-69,-70,-69,-36,49,88,113,68,-11,-110,-58,-110,55,17}, 130), com.pp.gossiphub.Guard.d(new byte[]{-107,10,38,-12,-90,92,125,31,44,-59,-24,-120}, 119)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,11,56,81,-125,-43,-14,-46}, 123), com.pp.gossiphub.Guard.d(new byte[]{-46,-14,-97,-80,95,125}, 158))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{107,13,100,-56,-25,-128,-29,-124,37,29,33,70,87,62,21,107,91,-34,-40,-95,-124,63}, 139), com.pp.gossiphub.Guard.d(new byte[]{81,-91,-32,-94,-101,114,0,111,50,28,-14}, 102))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{114,22,121,15,-87,-117,108,-117,44,15,40,65,-71,-59,-30,-53,-94,-119,-13,-17,-34,89,93,34,9,-80}, 146), com.pp.gossiphub.Guard.d(new byte[]{-117,-25,-42,81,85,42,1,-79,-32,-93,-113,99}, 184))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,122,16,-87,-79,-83,-54,53,74,111,111,-25,-128,-21,68,-85,-18,-88,-122,-102,106,84,49,30,-77}, 124), com.pp.gossiphub.Guard.d(new byte[]{114,52,26,-2,-50,-80,-107,114,22,5,24,-14,-36}, 62))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-44,-67,-126,99,70,62,5,-19,-39,-88,-122,122}, 179).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,44,5,13,-7,-40,-69,-102,119,92,43,89,-15,-38,-89,-128,123,65,56,14,-4,-49,-93,-103}, 197).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{84,51,28,-11}, 51) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,22,64,24,89,29,-70,-107,122,-103,62,15,54,83,-85,-45,-12,-61,112,8,73,13,-86,-66,-86,-50,5,71,96,122,36,-61,-28,-12,96,57,14,61,90,-91,26,-71,-34,63,86,114,115,-13,-108,-42,81}, 67), com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-54,110,73,42,3,-91,-41,-90,-114,100,67,75,59,25,-67}, 172)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,51,74,110,111,-25,-128,-24,68,99,4,113,0,89,-95,-35,-6,-61,122,30,85,23,-80,-86,-76,-44,25,81,118,95,46,-51,-22,-46,106,15,82,7,-95,-88,-92,-59,25,65,103,88,-48,51,18}, 77), com.pp.gossiphub.Guard.d(new byte[]{65,87,34,4,-32,-36,-92,-126,108,10,46,9,-22,-61,-27,-105,98,84,36,78,81,-80}, 19))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,84,-21,-115,-50,-120,33,11,-27,4,-91,-114,-95,-57,-14,126,27,115,27,-68,-121,-72,-47,3,85,114,117,-14,-105,-6,79,110,11,117,11,-84,-77,-88,-64,11,69,98,120,-30,-122,-57,113,80,-77}, 174), com.pp.gossiphub.Guard.d(new byte[]{3,1,28,-11,-44,-78,-100,58,76,40,87,-15,-44,-71,-106,50,66,49,25,-21,-125,-30,-59}, 65)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-66,-61,-74,-99,121,73,38,69,-21,-63,-87,-55,118,81}, 145), com.pp.gossiphub.Guard.d(new byte[]{121,6,-19,-64,-90,-108,125,0,54,15,-27,-59,-27,-102,125}, 86), com.pp.gossiphub.Guard.d(new byte[]{118,11,-11,-33,-69,-37,96,71}, 89), com.pp.gossiphub.Guard.d(new byte[]{-85,-48,-73,-50,98,118,80,114,15,-18}, 132),
                com.pp.gossiphub.Guard.d(new byte[]{25,35,17,-3,-42,-66,-126,32,76,36,2,-92,-39,-68}, 54), com.pp.gossiphub.Guard.d(new byte[]{-6,-112,114,70,48,95,-18,-54,-81,-61,96,89,60,71,-27,-49,-85,-53,112,87}, 213), com.pp.gossiphub.Guard.d(new byte[]{77,-27,-63,-53,-65,-46,125,95,56,86,-7,-57,-7,-105,125,93,125,2,-27}, 98), com.pp.gossiphub.Guard.d(new byte[]{104,79}, 27)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{10,-19}, 121);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-40,-65}, 171).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{58,80,50,6,-16,-97,-93,-127,110,77,39,69,-3,-59,-73,-55,117,84,28,14,-23,-48,-32,-83,-100,106,94,5,27,-7,-44,-67,-128,100,64,125}, 21) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-111,-71,-99,111,91,118,28,-10,-62,-76,-37}, 190) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{46,0,-91,-1,-29,-61,33,13,91,126,90}, 71) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-89,-65,-29,-26,-36,111,82,60,22,-73,-45,-74,-100,124,18,118,62,-64,-15,-113,-83,72,97,28,56,-96,-99,-27,-127,123,75,53,64,79,-91,-99,-70,-110,16}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{117,17,59,-49,-14,-120,-42,45}, 49) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-99,-45}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{-13,-25,-57,37,9,39,66,-93,-124,-5,-97,-87,93,100,30,91,-72,-22,-10,-45,50,19,22,48,-60,-18,-111,-87,49,12,101,13,-23,-45,-89,-54,113,80,39,19,-81,-81,-111}, 168) + pkg + com.pp.gossiphub.Guard.d(new byte[]{10,70}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-123,34,122,96,126,94,-80,-40,-5,-40,61,124,22,34,-44,-21,-105,-48,49,109,116,78,-7,-60,-82,-124,41,77,36,14,-22,-124,-28,-84,78,127,120,31,48,-39,-100,-31,-39,125,79,63,1,-76,-125,-23,-47,118,70,68}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-30,-114,-85,-125,121,73,44,69,-12,-46,-86,-108,35,5}, 112) + pkg + com.pp.gossiphub.Guard.d(new byte[]{117,81,-82,-128,-86,-120,122,4,36,28,-28,-53,-26,-41,58,5,115,107}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-6,-121,-87,49,15,98,26,-4,-58,-78,-59,41,64,98,68,-11,-91,-101,-70,-36,57,30,29,57,-61,-9,-118,-80,49,18,99,78,-96,-54,-88,-102,36,68,60,4,-21,-113,-49}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{47,-77,-97,-75,-48,40}, 116) + bDir + com.pp.gossiphub.Guard.d(new byte[]{125,2,-8,-50,-68,-120,104,116,58,27,-19,-63,-75,-62,36,126,98,71,-90,-65,-35,-83,-36,54,91,63,88,-80}, 82) + bDir + com.pp.gossiphub.Guard.d(new byte[]{29,34,24,-18,-36,-88,-120,84,90,59,13,-31,-43,-22,-54,36,2,99,68,59,-33,-23,-99,-92,94,22,43,31,-9,-57,-79,-105,77,65,34,10,-24,-34,-29,-55,42,27,118,72,-30,-64,-78,-52,108,84,44,51,94,-31,-64,-5,-114,107,77,50,124}, 50) +
                com.pp.gossiphub.Guard.d(new byte[]{68,30,112,24,-69,-99}, 31) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-107,-65,-111,123,83,38,83,-77,-17,-15,-42,41,14,46,28,-85,-121,-88,-114,39,1}, 186) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-78,-38,-78,-106,124,75,120,88,-78,-108,-15,-42,85,113,27,47,-46,-24,-28,-116,96,68,34,21,-86,-122,-29,-48,63,15,91,59,11,-77,-43,-81,-107,116,23,42,9,-76,-57,-96,-124,117,37}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-100,-10,-108,57,26,115,35,-36,-16,-15,-46,76,16,105,72,-83,-49,-93,-123,126,70,103,75,-41,-124,-25,-73,72,100,31,124,89,-40,-6,-114,-72,71,115,121,6,-4,-46,-96,-108,116,112,62,31,-23,-51,-71,-53,40,5,98,33,-59,-9,-125,-66,68,48,88,52,16,-2,-55,-5,-40,37,8,122,16,-10,-60,-2,-98,122,66,33,76,-9,-42,-23,-100,117,83,32,110}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{126,84,54,21,-3,-104,-32,-63,36,20,113,86,-43,-15,-101,-81,82,104,100,25,-31,-55,-75,-125,97,123,51,16,-28,-58,-52,-4,-35,62,31,30,56,-52,-10,-119,-79,59,85,59,29,-11,-36,-20,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,65,-4,-29,-98,-87,-114,110,95,83}, 29) +
                com.pp.gossiphub.Guard.d(new byte[]{-53,-81,-117,106,64,99,84,-73,-112,-97,-4,-39,88,122,14,56,-57,-13,-7,-122,124,82,32,20,-12,-16,-66,-97,105,77,57,75,-89,-115,-24,-99,105,79,98,83,-66,-80,-38,-72,-118,52,84,44,20,-5,-106,-87,-120,51,70,35,5,-22,-92}, 168) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-61,-41,-79,-35,59,105,31,42,-52,-8,-124,-80,75,124,25,86,-102}, 129)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-23,-115,-65,75,118,12,90,-95}, 173) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-13,-7}, 212) +
                com.pp.gossiphub.Guard.d(new byte[]{-51,-107,-11,-45,63,85,112,77,-86,-23,-115,-65,75,118,12,69,-90,-8,-28,-59,36,1,4,30,42,-36,-29,-97,-57,62,23,51,23,-31,-43,-4,-121,98,85,61,65,-67,-125}, 150) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-10,-6}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{60,18,-77,-23,-15,-47,47,3,41,76,-87,-114,-115,-87,83,103,26,32,-95,-126,-100,-37,-33,106,85,57,21,-70,-36,-69,-97,121,21,115,61,-35,-18,-105,-82,67,104,107,80,-86,-52,-80,-114,114,5,116,88,-94,-57,-87,-43}, 85) +
                com.pp.gossiphub.Guard.d(new byte[]{38,30,-78,-100,-94,-119,46,10}, 84) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-83,-119,-18,-63,38,72,47,7,-21,-45,-32,-14,-114,61,27}, 138) + bDir + com.pp.gossiphub.Guard.d(new byte[]{61,66,56,14,-4,-56,-88,-76,122,91,45,1,-11,-126,-28,-60}, 18) + bDir + com.pp.gossiphub.Guard.d(new byte[]{93,-9,-39,-93,-117,126,11,65}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{52,-82,-128,-88,-53,40,13,12,38,-46,-28,-101,-89,45,82,40,62,12,-8,-40,-124,-118,107,93,49,5,-73,-108,-114,-46,55,22,111,13,-3,-116,-26,-117,111,8,101,66,-63,-27,-105,-93,94,100,16,45,21,-3,-55,-65,-99,71,71,36,16,-14,-64,-3,-33,50,15,105}, 111) + bDir + com.pp.gossiphub.Guard.d(new byte[]{5,58,0,-26,-44,-96,-128,92,82,51,5,25,-19,-110,-5,-37,40,7,119,19,-13,-61,-5,-99,103,93,60,79,-14,-47,-20,-97,120,92,45,109}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{27,127,83,-7,-100,-7,-34,93,121,3,55,-54,-16,-4,-108,120,92,42,29,-81,-116,-106,-54,47,14,103,5,-11,-124,-18,-125,103,0,29,122,57,-35,-17,-101,-90,92,24,48,28,-8,-42,-95,-34,62,13,110,74}, 64) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-30,-118,98,70,44,27,-88,-127,-27,-42,61,13,37,5,9,-79,-45,-87,-105,118,25,36,11,-74,-63,-90,-122,119,59}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{26,-3,-43,-77,-37,61,123,25,52,-35,-32,-124,-84,93,122,119,101}, 127)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{72,-25}, 101), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{24,46,-55,-128,-7}, 93)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-124,-92,71,104,23,49,-33,-48,-11}, 198))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-112,47,72,-75,-52,-20,-19,105,14,106,-58,-27,-126,-17,-126,38,45,95,120,82,-4,-99,-28,-103,62,34,54,83,-110,-45,-12,-37,-80,79,104,85,-20,-115,-31,-119,46,21,-25}, 176), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{92,-24,-37,-81,-99,55,84,52,23,-8,-41,-75,-48,122,94,108}, 124))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{23,33,-48,-10,-114,-78,-70,65,114,23}, 69))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,112,7,-95,-94,-92,-59,47,-127,32,121,78,-3,-102,-28,-102,63,0,55,81,-104,-44,-11,-19,113,23,68,14,-85,-100,107,-118,47,16,39,64,-82,-60,-27,-48,-96,-128,95,120,114,-4,-99,-52,-103,62,31,-10,21,-78,-92,-78,-42,23,79,104,67,44,-53,-20,-6,104,1,108,5,-93,-92,-94,-57,40,-65,94,123,105,-5,-100,-23,-104,48,55,53,82,-69}, 138), com.pp.gossiphub.Guard.d(new byte[]{-28,-73,-125,113,19,32,20,-29,-37,-95,-97,105,79,107,73,-60,-58,-77,-117,103,75,98,6,-31,-14,-37,-3,-110,116,77}, 183))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-1,-97,-80,76,108,15,32,-33,-7}, 177))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-11,114,23,71,15,-87,-86,108,-117,44,5,40,64,-117,-59,-30,-52,98,7,126,63,88,-120,-36,-3,-4,121,30,125,-42,-11,-110,-5,-110,55,15,47,72,-91,13}, 53), com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-13,-112,112,83,36,27,-3,-116,-83,-123,124,70,35,70,-4,-63,-73,-62,-29,-96,-85,126,9,-3,-53,-6,-69,121,84,61,0,-28,-109,-76,-104,98,92,58}, 149))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{118,24,41,-46,-11,-98,-73}, 56))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,60,42,78,-113,-57,-32,-53,100,5,93,1,-90,-96,30,-67,-38,28,90,127,80,-9,-112,-19,-108,52,63,49,86,-112,-50,-21,-34,-85,74,111,68,-25,-128,-5,68,99,4,78,0,89,-117,-35,-6,-41,122,31,102,23,-80,-123,116,-109,52,34,48,73,-92,-51,-21,-20,106,15,96,-57,-26,-125,-47,-125,36,17,32,121,64,61,-36,-3,-46,121,31,80,22,-77,-77}, 109), com.pp.gossiphub.Guard.d(new byte[]{28,27,-12,-35,-9,-110,116,64,50,82,-9,-33,-93,-118,104,94,107,4,-26,-36,-25,-128,106,81,45,6,-95,-120,-48,-82,-104,114,27,61,24,-11,-46,-10,-102,122,80,55,81,-10,-58,-68,-98,120,2}, 91))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,0,47,73,-116,-52,-19,-11,-87,72,97,76,-27,-126,-3,-126,39,16,95,120,83,-4,-99,-27,-103,62,1,54,83,-68,19,-78,-41,54,79,104,82,-20,-115,-30,73,-96}, 114) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{48,-18,-49,-53,-2,-115,121,73,55,16,-21,-60,-65,-102,122,19,32,20,-31,-38,-89,-97,105,79}, 98))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{60,65,40,3,-5,-53,-96,-61,105,67,39,71,-12,-45}, 19), com.pp.gossiphub.Guard.d(new byte[]{16,45,4,-17,-49,-65,-108,55,79,52,28,-6,-100,-95,-124}, 63), com.pp.gossiphub.Guard.d(new byte[]{-4,-127,115,89,33,65,-2,-39}, 211), com.pp.gossiphub.Guard.d(new byte[]{115,8,-17,-106,-70,-98,120,26,39,6}, 92),
            com.pp.gossiphub.Guard.d(new byte[]{-96,-40,-88,-126,111,69,59,71,-27,-49,-85,-53,112,87}, 143), com.pp.gossiphub.Guard.d(new byte[]{-71,-47,-75,-121,115,30,49,11,-20,-126,-89,-104,127,6,42,14,-24,-118,-73,-106}, 150), com.pp.gossiphub.Guard.d(new byte[]{-84,-58,-96,-108,-98,49,92,56,25,-75,-40,-88,-40,116,92,58,92,-31,-60}, 131)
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
        if (!Guard.isDeviceResetAllowed(this)) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,54,56,81,-111,21,-76,-43,13,81,119,110,-18,-117,-2,-117,44,54,40,65,-71,5,-92,-59,46,65,103,82,30,-69,-109,-69,-36,53,88,113,79,-11,-110,-19,-110,55,0,-17,14,-85,-71,-85,-52,57,72,97,66,-27,-125,-60,66,97,6,40,62,90,-101,-37,-4,-41,-72,87,112,71,-12,-107,-20,-111,54,40,46,75,-76,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,56,-65,94,123,121,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-27,111,9,64,12,-83,-75,-87,-50,56,70,99,73,35,-62,-25,-59,-97,56,3,60,93,-113,-39,-2,-45,118,18,83,-45,-14,-105,-23,-113,40,1,44,76,-115}, 123), com.pp.gossiphub.Guard.d(new byte[]{43,-17,-53,-69,-97,119,70,49,83,-76,-111,-94,-118,106,72,41,6,-86,-56,-24,-117,111,70,33,13,-15,-60,-32,-85,-111,61,73,53,22,-10,-37,-68,-42,81,81,37,27,-14,-43,-17,-68,104,95,46,30}, 123))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,100,7,-95,-88,-92,-59,45,65,102,97,30,-69,-108,123,-102,63,19,55,80,-86,-44,-11,-25,113,23,66,14,-85,-108,107,-118,47,59,-25,6,-93,-123,-93,-60,62,64,25,115,29,-70,-123,-70,-33,31,87,112,77,52,-45,-12,-63,112,9,113,13,-86,-109,-86,-50,15,71,96,122,36,11,16,14,-17,-21,-105}, 138), com.pp.gossiphub.Guard.d(new byte[]{-52,-52,-94,-53,76,64,48,71,-96,-123,-128,-122,116,72,35,58,94,-49,-39,-88,-97,109,24,127,36,-6,-37,-89,-37}, 142))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-123,125,8,-89,-64,0,68,100,111,-31,-122,-112,-66,-37,34,91,124,108,-8,-112,-37,-107,50,11,50,86,-105,-49,-24,-43,-84,75,108,79,-24,-127,-7,-123,35,60,34,70,-121,63,-34,-6,-37,-69,90,127,109,-9,-111,-40,-108,53,0,49,86,-80,-50,-21,-7,107,13,78,8,-95,-95,101,-124,37,39,33,70,96,-2,-102,-41,91,122,31,104,23,-80,-118,-76,-43,42,81,119,104,-18,-117,-45,75,106,15,113,7,-96,-119,-92,-60,5,-101,-54}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{119,17,114,-38,51,-46,-9,-40,111,8,114,12,-83,-80,-87,-49,0,-122,-30,-85,115,71,47,64,47,-14,-36,-91,-37,93,88,53,18,-27,-107,-121,-106,102,69,57,1,-23,-34,-21,-53,-22,-113,-41,-121,32,26,36,69,-88,-63,-25,-40,94,125,26,94,26,-65,-89,-73,-47,30,-108,51,84,-87,-48,-23,-48,109,10,76,10,-81,-128,106,-122,35,35,35,68,-87,0,-33,-8,-47,124,29,114,25,-65,-70,-74,-45,51,-100,50,87,-72,-49,-24,-55,108,12,75,9,-82,-113,102,-123,34,63,34,71,-65,-1,-104,-13,-100,60,61,57,94,-112,-42,-13,-58,-77,82,119,86,-17,-120,-14,-116,45,2,41,77,-93,44}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-78,-42,56,-127,-18,-54,94,78,57,12,-4,-121,-126,-128,114,74,33,4,-96,-71,-98,-100,-104,59,115,29,88,-65,-28,-70,-101,103,27,118,80,111,8,87,12,-83,-108,-87,-50,45,70,98,101,-29,-124,-23,64,-99,30,41,-4,27,-68,-82,-72,-48,17,85,114,93,50,-47,-10,-50,110,10,75,11,-84,-74,-88,-63,56,-119,-28,-94,102,1,9,27,94,125,26,72,-38,93,93,33,31,-10,-47,-13,-69,85,16,-81,-56,8,76,109,117,-23,-113,-52,70,101,2,115,2,-89,-97,-33,-8,-59,124,28,93,25,-66,-88,118,-107,50,10,50,87,-68,-49,-23,-22,108,14,110,-29}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-53,34,-124,-23,8,-95,-114,-91,-62,39,66,102,97,31,-72,-107,124,-101,60,60,56,80,-101,-43,-14,-36,114,23,110,15,-88,-72,-84,-51,52,73,110,110,-26,-125,-20,-125,37,44,32,121,97,-3,-101,-36,90,-34,-35,-70,-123,53,8,110,82,-91,-128,-1,-50,-19,-118,-40,74,-52,-58,-94,-108,98,93,99,94,-68,-128,-116,-18,-51,60,-37,-4,-55,120,17,104,21,-78,-91,-78,-42,17,79,104,69,-20,-114,-18}, 77),
                com.pp.gossiphub.Guard.d(new byte[]{-12,-86,-117,119,2,12,15,27,-5,-99,62,123,-114,25,105,90,-30,-44,-92,-45,115,68,36,0,-82,-33,-87,-104,111,93,114,109}, 166) +
                com.pp.gossiphub.Guard.d(new byte[]{118,72,-91,-16,-94,-110,33,7,112,46,24,-14,-101,-118,-107,121,78,118,50,-11,-34,-73,-126,48,124,43,25,-8,-62,-92,-114,123,0,102,4,-22,-57,-30,-107,117,109,80,125,19,-3,-36,-7,-103,98,66,58,89,-1,-35,-74,-103,97,14,98,76,-8,-35,-96,-100,100,78,101,5,-32,-63,-82,-107,-111,106,19,86}, 71) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-54,35,118,32,16,95,-71,-17,-71,-120,127,77,120,51,-13,-61,-67,-112,119,17,118,79,-49,-55,-20,-94,78,9,96,53,-23,-54,-80,-54,37,1,34,58,18,-14,-53,-5,-114,118,24,32,31,-27,-47,-13,-106,112,68,46,66,-83,-19,-81,-54,64,108,103,64,-91,-32,-90,-108,104,67,90,126,52,-40,-107,-48}, 197) +
                com.pp.gossiphub.Guard.d(new byte[]{-98,-30,-53,65,76,45,23,-90,-30,-95,-114,113,1,124,98,94,-87,-116,-21,-38,63,24,18,24,-16,-58,-76,-117,49,12,114,78,-66,-100,-5,-54,96,70,103,8,-32,-45,-29,-125,98,67,80,43,19,-24,-107}, 173)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-85,-46,-10,-3,111,8,82,12,-84,-89,-87,-50,40,70,99,90,-29,-124,-34,-128,-39,32,93,122,67,32,25,10,24,-7,-63,-12,19,-76,-101,-80,-56,3,77,106,91,-22,-113,-16,-121,33,40,36,69,-90,-63,-25,-34,-98,59,24}, 213), com.pp.gossiphub.Guard.d(new byte[]{-34,-40,-86,-98,124,91,125,70,-41,-53,-84,-106,33,114,90,63,25,-27}, 141))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,8,47,73,-128,-52,-19,-11,105,15,74,6,-93,-117,-93,-60,63,64,25,65,29,-70,-123,-70,-33,32,-115,-10,-89,123,92,38,81,112,9,100,13,-86,-107,-86,-49,27,71,97,122,-28,-123,-4,65,96,57,17,61,90,-91,-38,-2,-25,119,16,125,20,-75,-115,113,88,-39,-2,-91,-125,101,79,14,9,-32,-57,-24,4,-91,-122,-95,-57,-8,-66,-17,-77,-108,110,25,23,57,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94,0}, 114), com.pp.gossiphub.Guard.d(new byte[]{106,44,22,-30,-64,-89,-55,50,99,63,0,-6,-115,-66,-114,123,92,33,21,-29,-63,-28,-53,103,79,33,61,18,-8,-100,-119,-107,118,76,119,31,-5,-108,-123,-94,121,95,33,11,-54,-51,-84,-117,32}, 57)));
        tvLog.setTextColor(hasRoot ? 0xFF0F172A : 0xFFDC2626);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{85,115,84,60,17,0,3,-17,-44,-20,-84,107,68,45,20,-90,69,98,91,-30,-122,-57,-65,-40,2,92,125,69,-7,-98,-43,-106,51,12,-13,18,-73,-90,-81,-55,12,76,109,88,-23,-113,-58,-122,35,12}, 181), com.pp.gossiphub.Guard.d(new byte[]{84,-86,-125,-115,-111,101,113,30,13,16,-6,-61,-7,-65,118,91,48,7,-77,-31,-76,-124,123,71,35,11,-8}, 101))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-107,126,95,40,2,-24,-126,-86,-124,109,90,40,15,-31,-118,-77,-114,96,89,17,57,28,-15,-34,-87}, 118);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-5,-53,-86,-125,102,65,32,94}, 139) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{13,16,-6,-61,-7,-65,118,91,48,7,-77,82,119,90,-17,-120,-13,-116,45,57,41,79,-104,-58,-29,-38,-93,66,103,79,31,-72,-125,-68,-36,5,89,126,95,-10,-109,-21}, 93), com.pp.gossiphub.Guard.d(new byte[]{7,26,-12,-51,-13,-75,112,93,42,29,-83,-51,-69,-102,41,70,40,18,-91,-62,-84,-105,111,68}, 87)));
            }
        });

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-55,37,-126,-21,-72,108,91,34,18,-91,-32,-90,-108,104,67,90,126,91,-68,-6,-66,-39,81,115,118,93,-58,-36,-67,-123,57}, 79), com.pp.gossiphub.Guard.d(new byte[]{2,97,78,-33,-55,-72,-113,125,8,3,3,-13,-51,-96,-121,33,6,31,31,25,-68,-14,-98,-39,48,101,57,26,-32,-102}, 48))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> {
            if (!hasRoot) {
                tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{127,35,4,-2,-119,40,65,-125,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-17,121,31,90,22,-77,-116,-77,-43,22,80,105,86,45,-52,-19,-64,105,14,121,6,-93,-73,-93,-59,30,64,25,96,-35,-4,-99,-11,-103,62,9,54,82,-117,-45,-12,-39,112,9,113,-52,44,125,26,1,-25,-55,-93,-94,101,68,35,76,96,57,26,61,91,-100,26,11,23,-8,-62,-11,20,-75,-73,-79,-42,39,-114,45,74,-98,-54,-17,-40,103,1,66,-60,-29,-124,-19,-128,-40,19,93,122,84,-6,-97,-12,-105,48,12,52,85,-84,-47,-10,-33,-82,77,106,126,-22,-113,-8,-121,33,36,36,69,-86,-63,-27,-5}, 45), com.pp.gossiphub.Guard.d(new byte[]{126,36,5,-3,-120,-90,-123,102,65,48,17,-95,-46,-38,-81,-120,117,73,63,29,-71,-105,-109,-101,117,81,62,20,-80,-3,-95,-126,120,11,35,7,-88,-15,-106,-115,107,77,39,38,-31,-8,-33,-13}, 44)));
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{46,-12,-43,-83,-40,-9,-112,-1,-108,52,63,49,86,-65,-50,-22,-13,107,13,66,8,-95,-70,-91,-62,43,-125}, 124), com.pp.gossiphub.Guard.d(new byte[]{-63,-35,-66,-124,47,79,46,15,-18,-39,-70,-56,117,67,52,17,-22,-48,-92,-124,-34}, 147))));
                return;
            }
            runIdentityResetTool(tvLog, btnRunReset);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,11,38,67,-84,-61,-27,-20,96,57,25,-3,28,-67,-81,-71,-34,39,86,114,117,-13,-108,-7}, 105), com.pp.gossiphub.Guard.d(new byte[]{7,15,-19,-46,-91}, 68)));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,82,-31,-122,-128,-66,-37,36,91,125,126,-8,-111,-55,85,116,21,107,17,-74,-75,-82,-54,1,75,108,114,-24,-128,-63,75,-86,-115}, 164), com.pp.gossiphub.Guard.d(new byte[]{-5,-83,-108,99,81,48,10,-20,-58,-32,-106,-70,110,18,117,84}, 169)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{121,63,7,-26,-50,-88,-126,36,81,45,14,-12,-65,-35,-79,-103,122,84,44,8,-71,-104,-5}, 43));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{95,-4,-41,-66,-104,110,71,102,10,-18,-56,-22,-105,118}, 112), com.pp.gossiphub.Guard.d(new byte[]{112,13,-28,-49,-81,-97,116,23,47,20,-4,-38,-4,-127,100}, 95), com.pp.gossiphub.Guard.d(new byte[]{94,-29,-51,-89,-125,35,88,63}, 113), com.pp.gossiphub.Guard.d(new byte[]{121,6,-31,-100,-80,-104,126,0,61,24}, 86),
                com.pp.gossiphub.Guard.d(new byte[]{-29,-99,111,71,44,8,-12,-118,-90,-118,108,14,51,42}, 204), com.pp.gossiphub.Guard.d(new byte[]{-25,-125,103,81,37,76,-29,-59,-94,-16,-107,110,73,116,24,-16,-42,-8,-123,96}, 200), com.pp.gossiphub.Guard.d(new byte[]{86,-4,-42,-94,-108,59,82,54,19,-65,-50,-66,-62,110,66,36,70,-5,-46}, 121), com.pp.gossiphub.Guard.d(new byte[]{-95,-124}, 210)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{10,-19}, 121);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{55,22}, 68).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{20,-7,-40,-6,-98,119,67,55,10,-23,-52,-95,-114,121,7,47,8,-11,-42,-83,-109,106,64,50,61,17,-17}, 119);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{28,104,69,-18}, 57), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{126,6,43,-74,-115}, 46) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-95,-81}, 134) +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-111,-70,69,103,127,70}, 136) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{16,92}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-27,-24,-127,-75,89,99,103,94}, 129) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-74,-70}, 145) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-124,40,65,41,23,-25,-58,-17,-110,116,112,78,125,94,-65,-22,-110,-65,53,22,107,91,-9,-41,-89,-33,97,91,33,0,-85,-104,-9,-50,54,44}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{86,40,68,-32,-50,-92,-127,-115,62,31,120,43,-47,-2,-6,-41,40,26,48,22,-28,-98,-66,-102,98,65,108,89,-76,-113,-7,-19}, 38) +
                com.pp.gossiphub.Guard.d(new byte[]{14,-10,-102,-12,-118,113,22,119,91,-32,-42,-78,-111,125,74,98,45,-27,-50,-69,-121,110,66,106,0,-30,-42,-96,-49,-37,78,118,27,89,-70,-101,-9,-124,98,90,38,18,-11,-44,-1,-118,99,88,32,10,-2,-52,-84,-56,54,10,5,13,-26,-45,-81,-74,-102,50,88,58,14,-8,-105,-13,-90,94,115,113,82,-93,-114,-32,-118,104,90,100,4,-4,-60,-85,-20}, 124) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-43,-67,-101,51,21,10,63,-60,-13,-19,-81,103,79,40,26,-30,-62,-27,-125,98,79,36,64,27,-1,-55,-67,-37,60,25,119,54,-8,-47,-90,-100,123,85,127,11,-17,-39,-83,-52,0}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-108,-80,86,96,0,86,-83,-122,-84,-122,114,68,107,7,-29,-43,-95,-16,-99,114,81,117,29,-10,-41,-80,-102,112,26,50,28,-11,-62,-96,-121,105,2,44,7,-6,-121,-76,-114,100,86,38,6,-34,-48,-51,-69,-101,111,20,59,29,-15,-45,-119,-122,113,71,38,24,-2,-56,-67,-61,116,70,38,78,-126}, 177) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-18,-74,44,6,44,73,-86,-125,-121,-95,91,123,15,45,-94,-65,-29,-26,-36,111,82,60,22,-99}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{20,115,1,-12,-44,-17,-61,100,12,105,25,-90,-12,-17,-120,100,73,38,95,-35,-126,-34,-70,-108,120,100,49,28,-31,-21,-12,-82,74,13,15,91,-82,-13,-25,-74,82,23,23,67,-89,-5,-9,-63,74,102,21,62,-63,-37,-111,-1,-36,57,30,24,60,-56,-18,-104,-72,49,18,99,78,-96,-54,-88,-102,36,68,60,4,-21,-122,-71,-104,35,86,51,21,26,-108}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-21,-117,100,8,33,9,-9,-57,-90,-49,114,84,80,46,93,-1,-44,-73,-41,127,88,57,18,-8,-42,-4,-112,126,75,60,2,-27,-49,-28,-114,101,84,102,91,-85,-57,-89,-105,47,113,75,49,16,-69,-120,-25,-34,38,60}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-84,-117,-81,-118,96,72,102,71,-33,-20,-119,-68,32,77,81,41,29,-17,-33,-67,-40,86,82,117,61,-41,-110,-4,-50,47,10,3,41,-36,-11,-120,-84,37,44}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{92,52,4,-13,-65}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{49,16,42,13,-27,-61,-21,-51,82,97,9,32,-54,-7,-29,-93,101,0,118,26,93,-6,-46,-74,-100,56,89,57,1,-76,-61,-96,-108,99,74,32,25,-84,-46,-81,-99,47,45}, 17) +
                com.pp.gossiphub.Guard.d(new byte[]{73,39,103}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{-3,-119,-89,54,14,97,15,-30,-46,-75,-106,108,82,97,18,16,-80,-33,-87,-110,118,93,118,1,-13,-57,-89,-102,125,95,126,28,-22,-58,-20,-39,52,6,44,2,-16,-118,-86,-106,110,77,105,85}, 174) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-124,-83,71,31,102,79,27,-1,-55,-67,-44,105,64,43,3,-13,-40,-5,-122,97,84,34,28,-95,-99,-29,-104,111,93,60,14,-24,-62,-73,-68,113,82,33,54,26,-77,-60,-74,-106,62,50}, 135) +
                com.pp.gossiphub.Guard.d(new byte[]{22,-8,-99,-121,-37,55,95,120,85,-78,-26,-121,-78,91,117,114,79,-45,-115,-22,-51,42,78,58,2,-10,-123,-23,-110,34,3,48,62,29,-10,-35,-68,-97,36,100,117,82,-59,-1,-108,-82,51,18,111,76,-87,-1,-104,-85,64,108,101,70,-73,-102,-20,-122,100,86,16,48,8,-16,-41,-31,-39,108,95,51,27,-98}, 127) +
                com.pp.gossiphub.Guard.d(new byte[]{27,122,10,-3,-45,-10,-40,125,19,112,94,-76,-1,-123,-86,35,88,101,31,-23,-53,-77,-128,57,127,96,58,-34,-61,-100,-128,-42,71,24,118,14,-10,-38,-96,-111,46,110,115,84,-63,-21,-102,-77,67,111,17,52,-91,-119,-25,-60,33,6,18,51,62,-41,-7,-2,-37,40,7,119,19,-13,-61,-5,-99,103,93,60,79,-14,-47,-20,-97,120,92,45,109}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{31,126,24,-1,-45,-75,-39,58,108,25,62,-55,-109,-128,-98,100,78,58,8,-24,-117,-70,-116,122,10,39,21,-12,-125,-111,-78,65,86,122,125,81,-91,-102,-3,-74,82,97,10,60,-42,-22,-13,-6}, 63) +
                com.pp.gossiphub.Guard.d(new byte[]{41,7,-29,-49,-24,-68,38,8,42,67,-96,-123,-109,-101,-75,63,28,6,90,-65,-98,-9,-83,53,22,119,33,-43,-5,-19,-50,32,64,46,74,-69,-99,-25,-69,37,22,125,77,-27,-59,-55,-15,-109,105,87,54,66,-72,-61,-66,-112,122,57}, 76) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-54,122,77,51,18,-20,-54,-92,-111,33,80,74,42,93,-17,-34,-71,-116,106,82,118,20,-6,-41,-96,-98,121,75,17,4,-24,-117,-24,-51,70,98,17,58,-52,-26,-102,-61,32,45,0,114,24,-2,-52,-10,-106,98,90,57,126}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{-123,-28,-122,97,73,47,127,92,-58,-13,-112,-89,57,109,39,18,-12,-64,-74,-106,49,81,33,10,-1,-61,-94,-114,86,65,35,70,-88,-102,-29,-58,79,101,104,1,53,-39,-29,-8,-13}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{71,45,19,26,-108}, 34) +
                com.pp.gossiphub.Guard.d(new byte[]{-10,-43,113,80,58,30,-80,-120,-107,-92,66,109,5,52,-88,-24,-88,-59,69,77,38,19,-17,-10,-38,-3,-60,48,22,121,29,-7,-59,-96,-122,118,18,1,28,-18,-41,-19,-85,106,71,44,27,-89,-49,-74,-60,112,75,38,14,26,-6,-99,-77,-114,110,25,44,24,-7,-110,-34}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-40,-38}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{7,-30,-56,-48,-2,-38,88,116,20,60,-57,-27,-109,-90,81,103,117,123}, 98);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{18,61}, 63), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{100,18,13,68,-67}, 33)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{101,77,44,18,-18,-127,-6}, 32)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-23,-117,-95,92,112,4,51,58,-54}, 135));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-61,-43,-68,-117,121,12,15,15,-1,-63,-92,-125,37,2,99,35,-27,-128,-10,-102,-35,52,105,53,22,-20,-98}, 145)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{64,94,63,27,-82,-52,-81,-120,111,90,59,71,-32,-60,-83,-113,103,69,96,119,25,-17,-35,-75,-114,57,107,2,86,-27,-47,-95,-97,120,67,60,7,-30,-62,-30}, 18) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,110,5,-94,-121,-94,-58,1,127,24,117,-36,-5,-100,-8,-104,49,9,53,82,-66,-46,-9,-50,111,8,74,12,-83,-110,102,-120,33,35,37,67,-114,-62,-25,-49,-97,56,3,60,93,-69,25,-72,-47,16,85,114,116,-14,-105,-15,-113,40,18,-20,11,-84,-111,-88,-64,1,69,98,124,34,-63,-26,-26,-98,58,35,59,93,-98,-40,-15,-19,117,19,84,-45,49,96,35,15,-12,-116,-116,-117,100,77,52,70,101,2,123,2,-89,-98,-33,-8,-6,124,29,114,-44,-8,-111,-48,-107,50,58,50,87,-113,15,-82,-53,25,75,108,89,-24,-128,-63,69,100,5,85,1,-89,-104,-34,-5,-46,-69,90,127,110,-9,-111,-44,-108,53,0,49,87,-114,-50,-21,-60}, 136),
                            com.pp.gossiphub.Guard.d(new byte[]{-5,-82,-98,105,81,120,62,-46,-58,-12,-110,98,65,60,6,-21,-55,-19,-53,89,64,47,9,-90,-54,-79,-105,34,113,44,62,7,-67,-5,-70,-105,124,75,119,80,-75,-40,-78,-121,127,83,39,78,-22,-51,-90,-113}, 189))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,63,78,106,109,-21,-116,-42,72,103,0,111,4,-91,-100,-95,-58,-49,126,27,114,27,-68,-122,-72,-47,32,85,114,91,50,-47,-10,-55,110,11,115,11,-84,-127,104,-121,32,9,36,69,-68,1,-96,-7,-52,125,26,76,-38,-7,-98,-15,-106,50,51,51,84,-121,-48,-24,-17,109,10,99}, 81), com.pp.gossiphub.Guard.d(new byte[]{-41,-35,-81,-125,120,11,24,6,-25,-45,-26,-107,97,81,47,8,-13,-20,-41,-78,-110,59,28,121,10,-14,-62,-89,-115}, 144))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{107,57,24,-89,-49,-74,-60,96,87,51,18,26,-16,-55,-80,-126,58,76,54,19,-13,-57,-12,-98,115,88,62,27,-21,-61,-83,-123,105,76,102,71,-42,-55,-95,-126,113,68,96,60,22,-8,-33,-80,-38,123,89,52,29,-75,-57,-68,-99,127,30}, 42) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{112,112,1,-21,-38,-20,-98,122,77,41,19,-29,-123,-83,-112,34,83,37,46,11,-12,-50,-66,-98,57,76,56,86,-10,-37,-67,-122,120,94,58,11,-83,-39,-72,-125,103,79,103,54,-43,-124,-113,-86,81,14}, 49);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{-47,-37,-86,-36,124,91,52,29,-73,-111}, 159) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-77,-109,-12,-47,117,65,41,4,-30,-50,-22,-100,120,67,39,17,-31,-48,-30,-128,114,122,30,47,25,-6,-34,-96,-39}, 148);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,80,-25,-128,-5,-124,37,18,33,71,114,-2,-101,-15,-101,60,7,56,81,-90,21,-76,-43,60,81,119,104,-18,-117,-53,-117,44,1,40,65,-103,-59,-29,-28,98,7,104,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,42,47,72,-77,-52,-19,-40,105,15,70}, 170), com.pp.gossiphub.Guard.d(new byte[]{126,41,25,-4,-52,-70,-57,75,68,45,13,-10,-60,-82,-66,-112,126,89,123,59,-6,-52,-66,-128,112}, 45))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{17,31,-2,-115,-91,-104,42,74,61,21,-12,-64,-86,-105,110,88,96,42,16,-7,-39,-87,-38,116,89,62,24,-31,-47,-67,-109,127,83,42,64,-83,-4,-89,-113,104,91,34,70,-26,-52,-90,-127,106,0,93,63,30,-9,-101,-87,-106,119,89,120}, 80) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{-6,-90,-108,104,27,27,9,-24}, 191), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-99,-82,64,105,13,63,-59,-5,-111,-57,83,117,0,34,-42,-28}, 208)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-124,119,63,107,45,24,-6,-50,-68,-40,69,83,52,16,-22,-109}, 194));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-119,-24,-57,-28,-69,-48,67,-94,-127,-74}, 169) + newVer + com.pp.gossiphub.Guard.d(new byte[]{-104,-1,-76,96,93,63,22,-79}, 184) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{116,-111,18,19,-16,-95,107,90,108,59,-21,-35,-85,-113}, 84) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{50,18}, 18) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{104,54,28,-24,-100,-87,-39,86,82,33,85,-3,-35,-14,-91,120,70,61,77,-39,-37,-82,-120,124,66}, 63)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-122,-120,124,66,53,17,-92,-60,-93,-116,101,108,18,125,21,-10,-54,-85,-105,97,83,56,17,-3,-58,-94,-48,41,14,62,9,-24,-33,-69,-127,115,95,101,17,-13,-58,-96,-108,-102,109,29,53,21,-7,-43,-83,-109,115,81,122}, 202));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-102,77,78,79,44,101,47,30,-88,-32,-89,-120,97,25,98}, 144)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{10,-91,-23,-91,-127,113}, 120), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{-110,-84,-117,69,85,48,7,-55,-44,-92,-104,61,97,0,48,-62,-27,-100,-76,92,24,102,6,-10,-50}, 189);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{92,88,33,27,-8,-36,-77,-107}, 24)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{51,-32,-34,-76,-52,94,120,5}, 112)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,55,85,114,77,-14,-105,-39,-113,40,5,44,77,-72,-55,-17,-20,102,3,101,-61,-30,-121,-14,-65,-40,34,92,125,120,-7,-98,-62,86,117,18,121,18,-73,-114,-81,-56,30,76,108,117,-23,-114,-7,70,101,2,108,2,-89,-98,-33,-7,-30,124,29,114,25,-66,-120}, 88), com.pp.gossiphub.Guard.d(new byte[]{-60,-16,-55,-77,-112,116,91,61,88,-62,-28,-103,-44,102,92,48,6,-18,-57,-95,-115,105,70,44}, 128))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{4,35,-78,-3,-104,-65,46,120,60,15,-21,-35,-83,-57,83,119,8}, 84), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-68,-126,120,85,43,79,-83,-29,-69,-113,103,8,46,8,-91,-25,-85,-112,110,77,90,113,63,-18,-44,-83,-118,125,69,118,1,-5,-109,-74,-98,103,65,34,2,-19,-49,-16,-29}, 180) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-29,-48,-82,-108,121,95,123}, 160)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,-62,47,-50,-21,-34,107,12,118,8,-95,-92,-91,-62,22,-126,33,70,106,-2,-101,-10,-101,60,6,-8,23,-80,-116,-76,-44,13,81,119,104,-18,-117,-41,-117,45,46,-23,-57,-26,-125,-24,-125,37,44,32,121,78,-3,-102,-27,-102,63,49,55,80,-119,-44,-11,-52,113,22,127,14,-86,-85,107,-118,47,2,39,65,-126,-60,-27,-38,97,7,50,62,91,-125,27,-70,-33,13,87,112,69,-12,-108,-43,81,112,9,73,13,-86,-125,-86,-49,48,71,97,104,-28,-123,-35,-127,38,45,-98,61,90,-114,-38,-1,-56,119,17,84,20,-75,-102}, 209), com.pp.gossiphub.Guard.d(new byte[]{96,99,80,-38,-4,-127,-52,104,69,57,1,-30,-62,-28,-60,83,67,50,20,26,-66,-44,-78,-37,120,75,55,0,-27,-48,-90,-45,102,94,112,6,-32,-34,-72,-118,102,69}, 50))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{121,54,8,-18,-106,-128,-90,95}, 58)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{7,33,-64,-123,-119,-122,108,84}, 72) : com.pp.gossiphub.Guard.d(new byte[]{38,-32,-46,-96,-123,48,98,43,3,-7}, 117);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,34,77,106,67,-22,-114,-59,-121,32,2,-28,3,-92,-76,-96,-7,-50,125,26,127,26,-66,-65,119,-106,51,43,51,85,-100,-48,-23,-63,109,10,117,10,-81,-126}, 80), com.pp.gossiphub.Guard.d(new byte[]{37,-15,-33,-18,-103,99,11,9,5,-25,-44,-93}, 113)) : tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,72,-30,-122,-51,-65,-40,47,92,124,113,-7,-98,-56,-106,51,11,51,84,-109,16,-81,-56,35,76,108,109,-23,-114,-17,-122,34,37}, 165), com.pp.gossiphub.Guard.d(new byte[]{-120,-127,99,74,62,73,-59,-62,-88,-112}, 206));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,59,79,105,96,-20,-115,-8,-119,47,44,38,67,-101,-61,-28,-34,96,57,60,-3,28,-67,-108,-71,-33,16,86,115,92,-13,-107,-48,80,111,8,97,12,-83,-126,-87,-49,10,70,99,67,35,-62,-25,-39,-97,57,34,60,92,-99,-39,-2,-20,118,18,83}, 82), com.pp.gossiphub.Guard.d(new byte[]{-17,-92,-120,103,81,45,13,-27,-127,-115,-70,-112,104,28,20,60,-33}, 169))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{125,81,60,26,-46,-53,-86,-121,108,119,46,2}, 17), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{101,89,33,21,-25,-37,-66,-98}, 23), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{47,112,-104,10,12,6,-26,-60,-87,-127,103}, 205), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{123,49,22,-10,-44,-76}, 53), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{119,59,23,-14,-37,-90,-128,106,2,101,68}, 52), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,97,16,-88,-81,-83,-54,20,-118,41,78,-108,6,-91,-62,47,66,102,97,31,-72,-123,-68,-36,23,89,126,104,54,-43,-14,-12,114,23,78,15,-87,-96,-84,-51,22,73,110,88,-26,-125,-20,67,98,7,90,63,89,-102,-36,-3,-17,-71,88,113,79,-11,-110,-55,-110,54,61,47,72,-106,-52,-20,-19,-89,-122,-23}, 147), com.pp.gossiphub.Guard.d(new byte[]{86,92,54,17,-6,-39,-95,-119,45,126,36,5,-3,-120,-31,-58,71,75,44,17,-11,-128,-2,-67,-98,121,72,41,87,-74,-103}, 21)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-4,-127,104,67,59,11,-32,-125,-87,-125,103,7,52,19}, 211), com.pp.gossiphub.Guard.d(new byte[]{109,18,-7,-20,-54,-72,-111,52,66,59,17,-7,-103,-90,-127}, 66), com.pp.gossiphub.Guard.d(new byte[]{-85,-48,-96,-120,110,48,77,40}, 132), com.pp.gossiphub.Guard.d(new byte[]{81,-18,-55,-12,-104,112,86,120,5,-32}, 126),
                com.pp.gossiphub.Guard.d(new byte[]{4,60,12,-26,-61,-87,-105,43,65,43,15,-81,-20,-53}, 43), com.pp.gossiphub.Guard.d(new byte[]{118,28,-10,-62,-76,-37,114,86,51,95,-28,-35,-72,-61,105,67,39,71,-12,-45}, 89), com.pp.gossiphub.Guard.d(new byte[]{-103,-79,-107,103,83,126,17,-21,-52,-30,-115,123,5,43,1,-23,-119,-74,-111}, 182), com.pp.gossiphub.Guard.d(new byte[]{49,20}, 66)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{23,-10}, 100);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{61,24}, 78).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{47,4,-25,-121,-91,-126,116,66,33,4,-29,-52,-91,-84,-48,122,83,40,9,-16,-56,-65,-105,103,86,60,0}, 76);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{-73,-128,125,94,37,27,-30,-56,-70,-123,105,87}, 208))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-8,-44,-12,-50,125,69,47,5,-17,-120}, 145) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-102,-8,-65,-112,121,27,38,5,-72,-57,-65,-111,123,85,114}, 160) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-95,-125,61,5,52,10,-26,-50,-90,-1}, 200) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-96,-49}, 141), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-95,-125,59,21}, 169));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{108,43,69}, 48))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{-9,-121,100,90,55}, 216)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-124,-109,61}, 216))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-72,-111,126}, 213));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-6,-43,-77,-102,124,90,54}, 153));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{-89,-125}, 213))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-74,-17,1,-111,-111,-116,122,68,58,14}, 84), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{4,10,-21,-48,-74,-63,69,113,89,52,18,-2,-102,-117,-99,118,82,44,85}, 70)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{70,95,113,33,114,74,48,19,-11,-43,-67}, 164), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-121,-121,105,11,23,11,-20,-42,-31,-56,-87,83,20}, 201), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-68,-102,104,77,39,30,-31,-9,-81,-113,97,65,28,0,-12,-62,-35,-78,-104}, 207), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-15,-79,-109,115,15,116,60,-36}, 185)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{-10,-76,-104,126}, 190)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (settingsResetCard != null) {
            settingsResetCard.setVisibility(Guard.isDeviceResetAllowed(this) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-115,-106,-80,61,105,21,54,-42,-5,-100,-77,81}, 130)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{34,-58,-20,-119,-111}, 99)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-67,-50,-21,-5,107,12,78,8,-95,-114,101,-124,37,8,33,71,114,-2,-101,-20,-101,61,38,56,80,-99,-43,-14,-17,114,23,120}, 209), com.pp.gossiphub.Guard.d(new byte[]{8,12,-27,-56,-82,-1,-84,120,77,46,19,-21,-35,-77}, 68)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{24,60,-43,-8,-98}, 84)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-52,-47,-1,-85}, 46) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-117,-115,-120,101,66}, 171) : com.pp.gossiphub.Guard.d(new byte[]{-96,-40,-33,-80,-103,104}, 128)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{90,-40,-5,-125,-65,67,113}, 122)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-20,-101,60,6,56,81,-73,-43,-14,-52,114,23,126,-49,-18,-117,-39,-117,44,25,40,64,-121,-59,-30,-53}, 30), com.pp.gossiphub.Guard.d(new byte[]{40,-4,-36,-78,-109,120,20,24,23,-24}, 122))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,89,-24,-127,-7,-123,34,2,34,71,-65,-1,-104,-13}, 171), com.pp.gossiphub.Guard.d(new byte[]{68,112,16,54,-41,-4}, 22))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,81,5,-93,-92,-94,-57,46,-65,94,123,78,-5,-100,-25,-104,49,49,53,82,-85,-46,-10,-9,111,8,101,12,-84,-89,-87,-50,63,-122,37,66,-112,2,-95,-58,-47,126,26,91,27,-67,-90,-72,-47,40,85,114,85}, 136), com.pp.gossiphub.Guard.d(new byte[]{3,23,-29,-99,-120,-113,96,73,107,38,-32,-53,-94,-120,118,65,48}, 83))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-73,-9,-106,-96,90,100,20}, 151));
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
                com.pp.gossiphub.Guard.d(new byte[]{88,89,90,55,119,54,23,-4,-57,-65,-124,53,14,109}, 186) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-61,-64,-95,-28,-38,-88,-108,127,94,122,48,-36,-115,-10,-43}, 36) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{122,81}, 90) + tr(com.pp.gossiphub.Guard.d(new byte[]{68,100,69,44,-64,-103,-1,-99,58,4,58,95,-75,-41,-16,-53,116,21,85,17,-74,-105,110,-115,42,25,42,79,-99,-57,-32,-60}, 164), com.pp.gossiphub.Guard.d(new byte[]{88,-91,-29,-93,-109,109,64,39,65,-52,-16,-35,-74,-103,127}, 105)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-15,118,19,126,19,-76,-103,-80,-55,48,77,106,91,42,-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-66,-75,-73,-48,10,84,117,77,-15,-106,-30,78,109,10,92,10,-82,-81,-89,-64,43,-124,35,68,-110,0,-33,-8,-45,124,28,93,25,-65,-88,-74,-45,42,83,116,87,42}, 57), com.pp.gossiphub.Guard.d(new byte[]{7,18,-23,-55,-6,-72,123,67,63,3,-15,-109,-107,-112,125,74,61,77,-86,-117,-113,-111,120,78,52,28,-66}, 94))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{80,105,97,-19,-118,-35,-118,47,0,39,65,-114,4,-93,-60,20,64,24,85,29,-70,-109,-70,-34,19,-105,54,83,-125,-45,-11,-10,112,9,96,13,-85,-84,-86,-49,56,-121,38,67,-74,-61,-28,-33,96,57,57,61,90,-93,-38,-2,-1,119,16,125,20,-76,-65,-79,-42,55,-114,45,74,-114,-54,-18,-27,103,0,106,4,-91,-100,-95,-58,-22,126,26,81,27,-68,-90,-72,-47,41,85,114,94,50,-47,-10,-57,110,10,75,11,-84,-82,-88,-62,34,-81,36,69,-86,-63,-26,-32,-98,59,38,59,93,-98,24,112,-106,51,4,51,84,-82,-48,-23,-49,109,10,116,10,-81,-122,103,-122,35,49,35,69,-118,-64,-103,-1,90,-68,91,124,118,56,-41,-16,-17,116,21,108,17,-74,-123,110,-115,42,13,42,79,-73,-57,-32,-51,-92,67,100,100,-32,-71,-101,-67,-38,55,90,127,70,55,113,52,25,-10,-63,-15,16,-87,-117,-83,-53,12,74,111,125,-25,-127,-62,68,99,4,86,0,88,-103,-35,-6,-43,-70,89,126,81,-10,-110,-45,-109,52,39,48,72,-119,13,-84,-51,31,73,110,88,-26,-125,-20,-125,37,32,32,121,86,-3,-103,-1}, 176),
                    com.pp.gossiphub.Guard.d(new byte[]{127,63,79,-17,-50,-72,-126,124,76,104,0,-25,-56,-95,-61,110,72,35,58,16,-18,-39,-88,-38,118,86,119,15,-6,-63,-95,-46,112,83,44,1,-8,-62,-65,-54,112,77,51,72,-113,-16,-94,-110,33,7,109,59,25,-7,-34,-73,-39,83,82,47,82,-76,-47,-73,-99,127,88,110,2,-2,-117,-88,-101,103,80,53,0,-92,-28,-93,-116,101,108,30,41,29,-7,-102,-83,-105,55,87,54,0,-6,-60,-80,-124,106,0}, 49))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,105,24,-79,-119,-75,-46,50,82,119,79,-17,-120,-29,76,107,12,92,8,-96,-83,-91,-62,34}, 155), com.pp.gossiphub.Guard.d(new byte[]{45,-5,-39,-71,-98,119,25,19,18,-17}, 127))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,46,42,78,-123,-57,-32,-54,100,5,124,1,-90,-66,-34,-5,-46,123,28,102,24,-79,-98}, 109), com.pp.gossiphub.Guard.d(new byte[]{-117,-115,101,78,40}, 202))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,111,2,-89,-120,-33,-7,-16,124,29,125}, 133), com.pp.gossiphub.Guard.d(new byte[]{0,14,-18,-45,-38}, 67)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-1,-39,-79,-110,116,102,44,18,-6,-48,-77,-127,115,92}, 158), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-112,124,81,62}, 130), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-51,-89,-67,117,79,84,59,19}, 40), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,92,40,10,-7,-49,-70,-128,88,82,42,15,-26,-52}, 178), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,70,62,27,-22,-64,-110,-119,115,90}, 182), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-64,-89}, 187);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{116,83,60,21,-48,-57,-87}, 19), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{12,-29,-36}, 103), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{29,-17,-58,-68,-122,118,65,14,17,-5}, 120), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-35,-75,-121,113,77,44,12,-34,-60,-34,-89,-114}, 137), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-108,-106,104,88}, 162), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{59,2,-49,-54,-74,-99,101,89,47,13}, 82), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,6,95,121,98,-4,-99,-28,89,120,17,67,21,-78,-125,-78,-42,23,-113,46,75,-118,-53,-20,-2,104,0,65,-59,-28,-123,-16,-127,38,8,94,123,123,-5,-100,-15,88,119,16,64,20,-75,-126,-79,-41,14,78,107,68}, 98), com.pp.gossiphub.Guard.d(new byte[]{11,22,-4,-39,-92,-109,53,88,60,21,-8,-34,-17,-120,100,94,56,30,-89}, 91)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,110,29,-70,-124,-70,-33,57,87,112,74,-12,-107,-4,81,112,9,124,13,-86,-107,-86,-49,15,71,96,93,-28,-124,-59,-127,38,55,94,122,113,-5,-100,-31,66,-73}, 160), com.pp.gossiphub.Guard.d(new byte[]{53,-29,-63,-95,-122,111,1,12,54,29,-8,-46,-88,-97,35,24}, 103)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,76,-3,-102,-27,-102,63,63,55,80,-83,-44,-12,-11,113,22,103,14,-86,-95,-85,-52,49,-120,39,64,-75,-60,-27,-35,97,6,30,62,91,-93,-37,-4,-41,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92}, 192), com.pp.gossiphub.Guard.d(new byte[]{40,-4,-36,-78,-109,120,20,31,27,-14,-43,-95,-99,104}, 122)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-116,-62,-25,-11,-97,56,34,60,93,-91,25,-72,-47,3,85,115,120,-14,-105,-15,79,110,11,106,11,-84,-106,-88,-64,25,69,99,100,34,-63,-25,-8,-98,59,35,59,92,-90,24,-73,-48,2,84,116,117,-15,-106,-31,78,109,10,77,10,-81,-126,-89,-64,45,68,101,92,-31,-122,-113,126,-99,58,62,58,94,-107,-41,-16,-38,116,21,108,17,-74,-70,-82,-53,50,75,108,96,-24,-127,-18,-123,35,46,34,71,-97,-1,-103,-38,92,123,28,95,24,-79,-98,-75,-46,33,82,119,101,47,-50,-21,-43,107,12,101,8,-96,-95,-91,-63,39}, 197),
                com.pp.gossiphub.Guard.d(new byte[]{-60,-34,-93,-127,110,71,107,11,-87,-49,-90,-117,96,4,47,11,-30,-59,-47,-83,-104,60,95,51,11,-3,-44,-94,-103,109,19,61,31,-28,-64,-18,-108,99,94,56,73,-23,-60,-91,-118,113,77,54,79}, 145)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-69,-108,-118,120,68,47,14,-80,-119}, 177) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-67,-127,105}, 179));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{103,39,23,-23,-4,-37,-3,-75,95}, 35), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-89,-103,108,75,109,37,-49,-118,-86,-121,119,79,32,0,-94}, 147)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{-16,-17,-110,-75,76,22,2,33,-64,-17,-5,-83,76,107,10,92,-56,-9,-106,-75}, 160));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,103,10,-81,-106,-89,-64,33,68,101,93,-31,-122,-115}, 141), com.pp.gossiphub.Guard.d(new byte[]{82,81,33,13,-24,-64}, 17)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,30,45,74,-76,-54,-17,-55,103,0,122,4,-91,-116,97,-128,-39,44,93,122,69,-6,-97,-33,-105,48,13,52,84,-107,-47,-10,-57,110,10,65,11,-84,-111}, 112), com.pp.gossiphub.Guard.d(new byte[]{16,4,-28,-6,-37,-80,-36,87,83,58,29,-7,-59,-80}, 66)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,98,25,-66,-105,-74,-45,43,83,116,100,48,-49,-24,-35,108,13,117,9,-82,-122,-90,-61,59,67,100,79,32,-1,-104,-56,-100,60,49,57,94,-74,22,-75,-46,53,82,119,79,-17,-120,-27,-116,46,14}, 156), com.pp.gossiphub.Guard.d(new byte[]{10,0,-7,-55,-71,-54,104,8,49,7,-23,-51,-89,-62,115,69,91,59,24,-15,-101,-79,-100,97,25}, 79))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,113,0,89,-95,-35,-6,-38,122,31,103,23,-80,-101,116,-109,52,8,48,73,-108,-51,-21,-26,106,15,83,7,-95,-94,106,77,-84}, 131), com.pp.gossiphub.Guard.d(new byte[]{103,49,23,-9,-44,-67,-122,96,74,98,69,-92}, 53)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,27,42,79,-73,-57,-32,-60,100,5,125,1,-90,-79,30,-67,-38,41,90,127,70,-9,-112,-46,-108,53,10,49,87,-120,-50,-21,-60,107,13,68,8,-95,-98}, 109), com.pp.gossiphub.Guard.d(new byte[]{96,52,20,-22,-53,-96,-52,71,67,42,13,-23,-43,-96}, 50)));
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
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{109,59,25,-7,-34,-73,-39,126,86,63,25,-15,-41}, 63) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,53,70,99,90,-29,-124,-58,-128,-39,38,93,123,124,-6,-97,-16,-105,49,56,52,85,-86,17,-80,-55,38,77,106,84,-22,-113,-20,-121,33,34,-28,3,-92,-92,-96,-8,-13,125,26,116,26,-65,-122,-73,-48,52,84,117,92,-15,-106,-16,-114,43,4,43,76,-100,-56,-32,-31,-91,68,101,76,-31,-121,-72,-66,-37,36,91,125,126,-8,-111,-54,85,116,21,116,17,-74,-112,-82,-53,36,-117,-30,-67,109,75,35,2,-10,-62,-81,-56}, 73), com.pp.gossiphub.Guard.d(new byte[]{117,52,4,-81,-27,-88,-107,43,-56,-55,-54,-89,-27,-86,-118,119,67,34,20,95,-33,-39,-79,-110,116,25,112,35,-13,-39,-79,-108,96,80,61,70}, 50))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-33,-88,-117,101,77,31}, 172), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-63,-78,-111,99,75,20}, 178), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-60,-94,65,102,121,30,-69,-125,-69,-36,49,-104,55,80,-112,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,28,72,96,107,-27,-126,-5,-126,38,39,95,120,69}, 37), com.pp.gossiphub.Guard.d(new byte[]{11,121,60,-10,-49,-11,-75,112,81,52,3,-4}, 58)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{30,-67,-38,61,90,127,71,-9,-112,-3,84,115,20,84,16,-88,-93,-83,-54,36,74,111,86,-25,-128,-48,-124,36,47,33,70,71,-2,-102,-37,-101,60,1}, 62), com.pp.gossiphub.Guard.d(new byte[]{70,-63,-59,-70,-111,33,97,92,61,24,-17,-56}, 102)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,78,-5,-100,-25,-104,49,49,53,82,-72,-46,-9,-17,111,8,115,12,-83,-83,-87,-50,41,-122,-19,4,-91,-92,-95,-58,-41,126,27,110,27,-68,-122,-72,-47,56,85,114,76,-14,-105,-49,-113,41,42,44,77,-85,9,-88,-63,32,69,98,92,-30,-121,-24,118}, 190), com.pp.gossiphub.Guard.d(new byte[]{91,95,51,17,-25,-37,-68,-107,47,6,24,2,-25,-61,-92,-127,115,67,33,68,-57,-61,-72,-109,-42}, 23))) : tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,93,23,-79,-72,-76,-43,61,81,118,81,-18,-117,-39,-117,45,36,40,65,-103,-59,-30,-36,98,7,109,-1,30,-69,-114,-69,-36,39,88,113,113,-11,-110,-21,-110,54,55,47,72,-91,-52,-20,-25,105,14,127}, 154), com.pp.gossiphub.Guard.d(new byte[]{27,26,-20,-34,-96,-112,52,127,59,18,-11,-63,-67,-120}, 90)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,29,50,86,-105,-49,-23,-14,108,13,116,9,-82,-127,102,-123,34,21,34,70,-121,-1,-104,-22,70,-69}, 117), com.pp.gossiphub.Guard.d(new byte[]{126,38,10,-20,-64,-29,-105,111,84,86,50,71,-68}, 40)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{83,50,85,-39,-2,-97,-47,105,86,55,20}, 55), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,29,71,97,110,-28,-123,-22,-127,39,20,-98,61,90,-75,-38,-2,-1,119,17,74,20,-75,-116,-79,-42,41,-114,45,74,-67,-54,-18,-17,103,0,114,-60,-29,-124,-8,-128,-39,13,93,123,100,-6,-97,-26,-105,48,5,-12,19,-76,-107,-80,-55,48,77,106,91,-22,-113,-9,-121,32,51,-28,3,-92,-119,-96,-8,-7,125,26,92}, 74), com.pp.gossiphub.Guard.d(new byte[]{23,29,-31,-45,-89,-44,118,74,33,25,-3,-53,-66,-52,100,68,105,17,-24,-45,-73,-60,97,77,52,14,27,-66,-39,-71,-115,115,90,61}, 89));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,81,-30,-121,-2,-65,-40,26,92,125,66,-7,-97,-48,-106,51,28,51,85,-100,-48,-23,-42,-83,76,109,108,-23,-114,-17,-122,35,22,35,68,-108,0,-33,-8,-59,124,29,113,25,-66,-123,119}, 165), com.pp.gossiphub.Guard.d(new byte[]{-49,-21,-126,-91,-79,77,120,124,46,-44,-11,-105,-76,93,112,16}, 131)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-16,-107,50,13,50,87,-96,-49,-23,-20,108,13,105,-56,40,-57,-32,-22,100,5,85,1,-90,-96,-34,-6,-29,123,29,94,-40,-9,-112,-6,-108,53,12,49,86,-89}, 24), com.pp.gossiphub.Guard.d(new byte[]{63,-22,-39,-88,-107,116,93,119,-108,21,22,-13,-79,126,94,59,7,-29,-39,-82}, 126)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{71,41,20,-21,-61}, 38), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-2,-60,-66,-120,124,78,41,11,-35}, 140), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{87,43,23,-29,-43,-87,-80,-112,69}, 37), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-2,-49,-86,-122,108,112}, 141), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-77,-68,-97,113,89,2}, 192), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-78,-80,-118,124,72,50,21,-9,-31}, 192), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{25,-22,-55,-85,-125,93}, 106), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-42,-89,-126,110,68,25}, 165), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-69,-100,108,66,56,6,-24,-36,-82,-119,107,125}, 207), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{100,17,-25,-48,-75,-74,-116,120,79,123,42,-55,-104,-101,-66,69,20,6,2,-11,-47,-69,-117,45,4,9,31,-32,-60,-93,-58,115}, 68) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{62,29,125}, 21), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-3,-71,-105,119,88,54,82,-41,-36,-96,-113,121,69,37,13,-87,-20,-82,-107,117,72,34,27,-95,-58,-42,-84,-114,104,26}, 184));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{40,22,-11,-34,-75,-108,119,11}, 88) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,13,42,78,-105,-57,-32,-37,-92,67,100,116,-32,-71,-114,-67,-37,28,-102,57,94,-111,-42,-13,-29,115,21,86,-48,-17,-120,-1,-116,45,61,41,78,-128,-58,-29,-52,-93,66,103,117,31,-72,-115,-68,-36,27,89,126,95}, 109), com.pp.gossiphub.Guard.d(new byte[]{-35,-64,-82,-117,122,77,103,10,-22,-61,-86,-116,33,70,86,44,14,-24,-107}, 141)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,91,-24,-127,-8,-123,34,36,34,71,-72,-1,-103,-38,-100,61,18,57,95,-102,-42,-13,-52,-77,82,119,106,-17,-119,-54,-116,45,63,-23,8,-95,-97,-91,-62,25,66,102,109,31,-72,-90,-68,-36,29,-105,-10,-39}, 171), com.pp.gossiphub.Guard.d(new byte[]{111,61,5,-1,-45,-83,-102,124,86,112,3,-25,-50,-87,-123,121,76,102,73,-88}, 57)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{-124,-84,92,120,3,55,-42}, 202).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{36,7,-26,-52,-90,-122,94,71,94,51,24,-17}, 71), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-102,-44,-11,-11,-79,80,105,121,-19,-117,-52,-118,47,6,39,65,-126,-60,-27,-46,-95,64,25,112,29,-69,-68,-70,-34,7,87,112,75,-12,-107,-12,81,112,9,120,13,-85,-84,-86,-49,63,-121,38,67,-88,-61,-28,-33,-96,127,24,91,28,-67,-110,-71,-34,37,86,115,97,51,-46,-9,-40,111,9,74,12,-83,-83,-87,-51,35}, 215), com.pp.gossiphub.Guard.d(new byte[]{89,92,49,30,-70,-43,-79,-108,115,91,39,22,-78,-44,-88,-97,103,95,41,15,-86,-58,-70,-57,104,74,48,67,-29,-62,-76,-74,-120,120,18}, 30)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{81,35,23,-19,-59,-85,-124,100,64,89,60,17,-2}, 39), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{49,3,-9,-51,-91,-117,100,68,96,57,28,-15,-34,-123,-115,113,67,58,16}, 71), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-39,-85,-97,101,77,35,12,-20,-8,-95,-124,105,70,29,17,-21,-8}, 175), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-76,-109,124,85,16,7,-23}, 211), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-80,-105,120,81,12,6,-8,-60,-93,-117}, 215), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-29,-85,-111,126}, 64), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{88,-7,-39,-95,-44,117,93,36,30,-21,-113}, 120));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{26,23,-11,-40,-84,-98,120,82,116,62,-9,-33,-91,-49,93,89,45,25,-2,-52,-84,-58}, 92)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,20,64,24,89,29,-70,-109,-70,-33,38,87,112,69,52,-45,-12,-9,112,9,89,13,-85,-84,106,-119,46,34,38,67,-84,-61,-27,-32,96,57,41,61,91,-106,-38,-1,-56,119,16,108,-44,-13,-108,-60,-112,41,30,45,75,-116,10,-87,-50,53,70,99,115,-29,-124,-58,-128,-39,54,-99,60,93,-113,-39,-2,-57,118,18,85,19,-76,-103}, 67), com.pp.gossiphub.Guard.d(new byte[]{49,-20,-6,-33,-82,-103,59,73,48,31,-7,-106,-68,-102,51,80,52,22,-32,-36,-88,-52,123,95,59,11,-17,-57,-74,-115,109,69,97,1,95,-11,-40,-91,-43}, 97)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,113,-13,-108,-50,-112,40,37,-19,12,-83,-104,-87,-50,57,70,99,99,-29,-124,-7,-128,-40,25,93,122,83,-6,-98,-43,-105,48,13,-12,19,-76,-92,-80,-55,49,77,106,67,-22,-114,-55,-121,32,13,-28,1,-126,-125,96}, 182), com.pp.gossiphub.Guard.d(new byte[]{-37,-33,-93,-101,111,67,56,75,-56,-36,-79,-57,-28,-91,-26,67}, 146)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-62,121,31,90,22,-77,-85,-77,-43,22,80,105,68,45,-52,-20,-51,-90,72,96,78,63,4,-93,-60,43,64,24,83,29,-70,-108,-70,-33,38,87,112,96,-12,-108,-43,-111,54,51,-18,13,-86,-109,-86,-49,55,71,96,87,-28,-124,-59,-127,38,10,94,122,113,-5,-100,-58,88,119,16,64,20,-75,-126,-79,-41,14,78,107,68}, 60), com.pp.gossiphub.Guard.d(new byte[]{62,-8,-50,-70,-55,57,7,41,3,-92,-111,-30,3,-128,-67,30,14,25,-9,-33,-70,-116,55,102,57,21,-3,-110,-7,-63,47,106,40,26,-30,-55,-84,-63}, 109))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{-87,-99,-104,-102,99,74,120,39,-6,-44,-70}, 158)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{121,113,56,11,-1}, 27)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-120,-26,-64,33,3,100,67,-93,-126,-1,-40}, 184), com.pp.gossiphub.Guard.d(new byte[]{111,79,-85,-120,-20,-51,40,10,101,70,-93}, 95), com.pp.gossiphub.Guard.d(new byte[]{106,72,-82,-125,-31,-62,37,1,96,65,-90}, 90)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,87,-4,-100,-41,-103,62,5,54,82,-103,-45,-12,-34,112,9,112,13,-86,-125,106,-119,46,11,38,66,-125,-61,-28,-6,96,56,57,-3,28,-67,-110,-71,-34,40,86,115,92,51,26,-79,-42,37,78,106,97,-21,-116,-7,-120,33,2,37,66,-68,2,-95,-58,-22,126,26,92,-37,-6,-98,-1,-105,48,42,52,85,-83,17,-80,-55,47,77,106,84,-22,-113,-27,-121,32,27,36,69,-123,-63,-26,-25,-98,58,59,-5,26,-65,-83,-73,-48,43,84,117,110,49,-48,-23,-5,109,10,123,10,-81,-124,-89,-63,2,-115}, 191), com.pp.gossiphub.Guard.d(new byte[]{106,32,8,-23,-42,-95,-61,82,77,33,49,94,-75,-115,-5,-66,124,78,62,21,-16,-108,-93,-105,99,16,3,7,-18,-55,-91,-103,108,8,12,3,-4,-115}, 41)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-40,51,-99,60,93,-68,-39,-2,-56,118,19,124,-45,58,6,112,43,-17,-44,-65,-62}, 96), com.pp.gossiphub.Guard.d(new byte[]{-103,-19,-88,106,83,58,72,-41,-54,-92,-118}, 174)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-102,62,17,55,81,-77,20,-77,-44,55,80,105,81,-19,-118,-29,74,-95,-101,-9,-58,65,69,58,17,-88}, 122), com.pp.gossiphub.Guard.d(new byte[]{-127,-31,-48,75,79,52,31,-85,-6,-91,-119,105}, 178)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,63,76,109,84,-23,-114,-64,-122,35,15,35,68,-98,-64,-103,-32,-99,58,60,58,95,-74,23,126,57,-3,-43,-73,-123,121,66,43,68}, 79), com.pp.gossiphub.Guard.d(new byte[]{29,25,-23,-53,-71,-123,102,79,105,56,-21,-57,-85}, 81))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{85,115,84,50,-47,-10,-50,110,11,115,11,-84,-124,-88,-63,56,69,98,100,-30,-121,-8,127,-100,29,30,-5,26,-66,-107,119,-106,51,18,51,84,-82,-48,-23,-58,-83,76,109,68,-23,-113,-64,-122,34,59,35,68,-65,-64,-103,-8}, 181), com.pp.gossiphub.Guard.d(new byte[]{-114,-2,-71,121,77,51,26,-3,-105,52,117,-74,19,101,81,-44,-50,-73,-98,44,125,43,5,-31,-61,-81,-111,125}, 191)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{71,97,66,36,-61,-28,-64,96,57,1,61,90,-74,-38,-1,-58,119,16,82,20,-75,-118,113,-110,15,12,-19,12,-84,-125,-87,-49,33,-122,37,66,-91,-62,-25,-33,-97,56,21,-4,27,-68,-105,-72,-48,17,85,115,108,-14,-105,-18,-113,40,11}, 167), com.pp.gossiphub.Guard.d(new byte[]{-85,-103,-100,-110,96,92,55,22,-78,83,80,77,46,30,124,75,-50,-56,-79,-108,38,115,37,15,-21,-59,-87,-85,-121}, 154)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-24,-55,-83,76,109,75,-23,-114,-8,-122,35,9,35,68,-65,-64,-103,-39,-99,58,3,-6,27,-104,-107,118,-107,50,53,50,87,-72,-49,-24,-33,108,13,117,9,-82,-119,-90,-61,59,67,100,126,-32,-72,-71,-67,-38,58,-102,57,94,-71,-42,-14,-13,115,21,78,16,-87,-112,-83,-54,45}, 48), com.pp.gossiphub.Guard.d(new byte[]{-103,-25,-94,96,82,42,1,-28,-128,93,94,95,60,119,51,31,-3,-61,-65,-104,113,19,19,18,-13,-54,-67,-98}, 168))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-2,-119,-89,79,106,28,34,-62}, 173) : com.pp.gossiphub.Guard.d(new byte[]{-44,-34,-18}, 128));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-23,-64}, 201) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{-115,-7,-68,118,79,38,84,-61,-34,-80,-98}, 186) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{101,69,-76,-9,-77,-120,99,15,30,1,-19,-59}, 86) : com.pp.gossiphub.Guard.d(new byte[]{17,21,-3,-33,-83,-111,122,83,117,36,-1,-45,-65}, 93));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-55,98,6,71,63,88,-77,-36,-4,-3,121,30,127,22,-78,-71,-77,-44,14,-112,47,72,-93,-52,-20,-19,105,14,98,6,-93,-123,99,-126,39,24,95,120,66,-4,-99,-24,-103,63,48,54,83,-127,-45,-11,-4,112,9,81,-51,-20,-115,-33,-119,46,23,38,66,-123,-61,-28,-55}, 37), com.pp.gossiphub.Guard.d(new byte[]{-104,-113,101,77,36,18,-91,-12,-94,-101,108,69,81,42,93,-47,-34,-82,-111,119,83}, 203)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{59,51,-10,-59,-67}, 89), com.pp.gossiphub.Guard.d(new byte[]{37,-21,-50,-87,-125}, 107), com.pp.gossiphub.Guard.d(new byte[]{1,29,-14,-37,-86,-102}, 83), com.pp.gossiphub.Guard.d(new byte[]{40,-14,-51,-95,-111,34,98,47,42,16,-23,-50,-94}, 103)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-127,-113,106,77,47}, 207).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{36,-6,-41,-72,-105,101}, 118).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{29,15,30,-12,-35,-8,-70,121,91,49,10,-78,-1,-91,-126,108,72,62,75,-94,-7,-83,-107,117,74,42,2,-18,-120,-6}, 61));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{97,6,54,62,91,-74,-37,-4,-55,120,16,81,21,-78,-125,114}, 129) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-77,82,119,88,-17,-120,-29,-116,44,39,41,78,-85,-58,-29,-44,99,5,70,-64,31,-71,-114}, 147) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-71,-21,-78,-104,113,20,30,29,-1,-43,-74,-50,-19,-118,-34,-118,47,24,39,65,-126,4,-93,-60,41,64,25,97,29,-70,-95,-70,-34,31,-105,-126,-121,108,122,22,81,112,9,104,13,-86,-108,-86,-49,32,71,99,65,36,-61,-28,-53,96,56,57,61,90,-75,-38,-2,-1,119,16,125,20,-76,-65,-79,-42,16,-114,45,74,-90,-54,-18,-17,103,0,117,4,-91,-99,-95,-58,-44,126,27,98,27,-68,-66,120,-105,48,12,52,85,-96,-47,-9,-24,-82,77,106,83,-22,-113,-10,-121,32,0,36,68,-123,1,-96,-7,-58,125,26,101,26,-65,-99,-73,-47,18,-108,51,84,-124,-48,-24,-18,-83,76,109,118,-23,-113,-64,-122,35,12,35,68,-65,-64,-103,-18,-99,59,60,58,95,-121,23,-74,-45,45,83,116,93,-16,-120,-55,76}, 153),
                    com.pp.gossiphub.Guard.d(new byte[]{100,51,27,-16,-109,-97,-98,126,74,55,77,108,12,121}, 55) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-108,-89,-99,49,68,39,11,-83}, 180) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{69,-22,-42,-81,-125,101,109,30,60,30,-12,-52,-68,-44,55,66,61,17,-3,-110,-76,-98,123,75,63,76,-14,-59,-68,-102,39,114,55,28,-54,-26,-31,-126,-102,114,82,43,91,-4,-42,-86,-41,127,91,39,7,-13,-33,-92,-49,111,88,56,4,-86,-62,-83,-98,38,66,33,13,-25,-45,-95,-85,-105,114,82,117}, 101)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-68,-110}, 142)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-34,-52,-75,-122,111,71,60,71,-56,-48,-87,-127,103,83}, 142), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{83,-4,-60,-67,-115,107,95,108,8,-27,-39,-95,-126,98,4}, 115)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,51,43,77,-124,-56,-31,-42,101,2,125,2,-89,-120,-33,-8,-31,124,28,93,25,-66,-94,-74,-45,34,83,116,89,48,-49,-24,-21,108,13,77,9,-82,-122,-90,-61,59,-125,34,71,-78,-1,-104,-30,-100,61,44,57,95,-106,-42,-13,-36,-77,-102,49,86,-96,-50,-22,-21,107,12,103,8,-95,-114,127,68,-57,-22,-124,-40,-51,39,12,4,49,-77}, 110), com.pp.gossiphub.Guard.d(new byte[]{55,-1,-60,-86,-100,45,120,57,11,-25,-37,-90,-123,113,77,44,12,-95,-23,-5,-2,-43,72,73,34,48,-36,-98}, 114)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,39,76,109,90,-23,-114,-21,-122,35,20,35,69,-116,-64,-103,-6,-99,59,59,-6,25,-66,-112,-74,-45,42,83,116,91,48,7,0,8,-12,-33,-29,-55,-22,-95,-44}, 79), com.pp.gossiphub.Guard.d(new byte[]{-8,-80,-116,103,8,113,32,-18,-41,-96,-119,101,94,105,37,-30,-46,-83,-117,103,2,-93,-26,-19}, 182))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-67,-49,-23,-22,108,13,122,9,-82,-104,-90,-61,47,67,100,95,-32,-71,-71,125,-100,61,41,-7,24,-79,-93,-75,-45,19,-110,49,86,-109,-50,-22,-21,107,12,97,8,-95,-104,-91,-62,51,66,102,103,31,-72,-94,124,-101,60,44,56,81,-90,-43,-13,-14,114,23,120}, 210), com.pp.gossiphub.Guard.d(new byte[]{-112,-128,118,74,36,24,-96,-71,-98,-102,-103,117,95,43,25,-29,-45,-11,-72,122,81,52,30,-4,-53,-19,-89,110,83}, 198))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-47,-26,-75,84,117,88,-15,-105,-62,-114,43,3,43,76,-73,-56,-31,-13,101,3,68,2,-89,-68,31,-66,-37,54,91,124,73,-8,-111,-23,-107,50,31,50,87,-96,-49,-23,-32,108,13,110,9,-82,-113,102,-123,34,54,34,71,-80,-1,-103,-36,-100,61,18}, 56), com.pp.gossiphub.Guard.d(new byte[]{66,57,78,-35,95,83,59,23,-1,-46,-10,-91,120,82,60}, 160)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,119,26,-65,-122,-73,-48,49,84,117,77,-15,-106,-3}, 157), com.pp.gossiphub.Guard.d(new byte[]{81,80,62,12,-21,-63}, 18)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-48,103,1,72,4,-91,-67,-95,-57,-8,126,27,118,-37,-6,-98,-16,88,118,18,124,-55,50,-47,-10,-59,110,10,75,11,-84,-121,-88,-64,1,69,98,75,-30,-122,-51,-65,-40,2,-100,59,92,-95,-40,-15,-40,117,19,94,18,-73,-102,-81,-56,37,76,108,103,-23,-114,-17,70,101,2,86,2,-89,-112,-33,-7,-4,124,29,114}, 42), com.pp.gossiphub.Guard.d(new byte[]{18,20,26,-18,-99,-18,-37,117,95,120,69,-74,87,84,81,50,114,63,2,-2,-63,-87,-97,111,9,24,6,-1,-56,-95,-115,118}, 65))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-111,50,111,-84,13}, 177) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{54,-41,-44,-47,-78,-31,-79,-106,111,79,32,14,-80,-119,40,64,-75}, 22) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{56,31}, 24) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-80,-57,-31,-24,100,5,93,1,-89,-104,-34,-5,-42,-69,90,126,95,56,-42,-14,-36,-87,-110,49,86,-91,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,22,66,102,103,31,-72,-95,124,-101,60,1,56,81,-87,-43,-14,-63,114,22,87,15,-88,-72,-84,-52,7,73,110,120,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46}, 202), com.pp.gossiphub.Guard.d(new byte[]{10,12,-14,-58,-11,-59,51,93,55,80,-67,-114,47,108,-87,10,26,13,-21,-61,-90,-112,35,114,45,1,17,-66,-107,-19,-37,94,92,46,30,-11,-48,-3}, 89))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,90,-31,-122,-97,-66,-37,35,91,124,108,56,99,36,13,-35,-9,-14,17,-74,-119,-82,-53,51,75,108,65,40,15,-90,-61,17,67,100,79,-32,-71,-108,-67,-38,14,90,126,117,-9,-112,-30,-108,52,53,-15,16,-88,-123,109,-116,45,47,41,78,-110,-58,-30,-23,99,4,118,0,89,-82,20}, 164), com.pp.gossiphub.Guard.d(new byte[]{-105,-118,96,69,48,7,-95,-59,-47,-86,-104,110,27,59,89,-18,-42,-70,-100,112,19,6,3,-15,-63,-67,-116,111,95,35,6,-26,-121,-113,-95,36,11,22,19,-8,-42,-6,-12,-46}, 199))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,58,79,105,106,-20,-115,-28,-119,47,32,38,67,-84,-61,-27,-20,96,57,33,-3,28,-67,-105,-71,-33,16,86,115,68,-13,-108,-18,-112,41,5,45,74,-75,-54,-17,-17,-89,70,99,93,-29,-124,-37,-128,-40,19,93,122,96,-6,-98,-33,89,-72,-101}, 82), com.pp.gossiphub.Guard.d(new byte[]{-29,-79,-127,123,87,41,6,-32,-54,-20,-69,107,80,37,2,-24,-47,-28,-80,79,114,110,113,80}, 181)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,26,54,82,-109,-45,-12,-63,112,9,113,13,-86,-128,-86,-49,54,71,96,98,36,-61,-28,-14,-96,127,24,72,28,-68,-70,121,-104,49,42,53,83,-108,-46,-9,-40,111,8,115,12,-83,-102,-87,-49,0,70,99,123,35,-62,-25,-11,-97,56,13,60,92,-101,-39,-2,-33}, 121), com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-87,-109,127,65,119,80,-75,-13,-74,-100,116,66,46,26,-24,-116,-121,-125,106,77,41,21,-32,-124,-120,-121,120}, 157))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-9,-36}, 152), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-97}, 168), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-87,-101,109,81,56,24,-54,-48,-78,-117,98}, 157), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-67,-69,103,71,55,9,28,-5,-50}, 135), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{55,3,-30,-64,-68}, 82), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,121,18,-74,-73,-81,-56,35,76,108,109,-23,-114,-17,-122,34,41,35,68,-98,0,-33,-8,-48,124,28,93,25,-66,-121,-74,-45,43,83,116,90,-16,-119,-16,-115,42,44,-22,9,-82,-78,-90,-61,52,67,100,95,32,-1,-104,-14,-100,61,4,57,95,-120,-42,-13,-36,115,20,110,16,-86,-118,109,-116,45,63,41,78,-72,-58,-29,-1,99,5,64,0,89,-117,-35,-5,-10,122,31,111,23,-80,-106,116,-109,52,27,48,73,-66,13,-84,-51,12,73,110,75,-26,-125,-6,-125,36,17,-32,63,88,-121,-36,-4,-3,121,30,96,22,-78,-71,-77,-44,14,80,105,80,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41,64,26,122}, 149), com.pp.gossiphub.Guard.d(new byte[]{-51,-35,-94,-105,124,86,35,86,-29,-47,-95,-101,119,89,44,15,-7,-59,-92,-124,41,78,38,15,-23,-63,-89,-52,33,99,87,59,30,-9,-101,-114,-117,96,126,18,85,-78,-109,-77,-100,127,90,32,25,-94}, 157));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-95,-119,96,83,87}, 195), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{35,13,-20,-53,-83}, 77), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-10,-37,-68,-109,97}, 122), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{38,-64,-7,-119,-71,68,104,28,46,-55,-21,-123,-81,34,99,21,6,59,-49,-17}, 111)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-126,111,92,58,20,-78,-9,-94,-128,99,13,3,30,-2,-38,-95,-125,99,5,6,2,-20,-58,-84,-66,-102,120,79,51,69}, 216));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-85,-119,115,86,59,13,-15,-44,-10,-105,95,82,33,25,-68,-113,-128,-116,107,74,46,69,-88,-58,-88,-127,36,113,45,2,-21,-6,-54,-3,-97,115,95,58,19,-8,-61,-95,-44,122,65,113,31,-31,-62,-76,-52,106,92,40,1,-21,-57,-89,-120,102,2,54,9,11,-10,-44,-78,-37,88,88,54,16,-6,-44,-80,-106,97,89,126,101,-124}, 191)
                + com.pp.gossiphub.Guard.d(new byte[]{87,91,124,2,-11,-52,-8,-106,100,80,116,28,-25,-59,-93,-122,106,72,108,41,-21,-57,-81,-117,103,65,33,16,-22,-115,-32,-81,-110,120,93,40,31,-71,-37,-72,-104,97,85,48,6,-79,-33,-70,-100,45,67,45,12,-32,-53,-82,-121,105,4,2,6,-20,-55,-47,-2,-103,117,73,63,26,-20,-37,-81,-43,123,93,114,37,-11,-61,-85,-118,126,74,39,73,-4,-56,-26,-107,113,81,33,9,-31,-20,-37,-3,-123,116,79,43,88}, 30)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{111,38,11,-32}, 40)) + com.pp.gossiphub.Guard.d(new byte[]{64,87}, 96) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{71,100,37,102,-61}, 103) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{26,114,29,-7,-52,-85,-125,127,78,106,2,-19,-34,-26,-112,119,74,44,6,-96,-35,-41,-77,-99,117,89,60,84,-73,-26,-76,-115,67,83,61,92,-81,-19,-65,-107,123,94,38,68,-89,-55,-73,-60,74,76,53,5,13,-16,-36,-88,-110,117,87,57,27,-74,-42,-75,-127,118,66,126}, 51));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-20,-95,-125,120,74,41,29,-88,-26,-94,-120,109,77,98,73,-64,-35,-46,-68,-97,112,87,54,22,-14,-49,-32,-64,58}, 175)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{126,58,25,-14}, 60));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,87,-4,-100,-35,-103,62,25,54,82,-109,-45,-12,-39,112,8,67,13,-86,-76,106,-119,46,31,38,67,-81,-61,-28,-45,-96,125,62,127,-36,-5,-100,-21,-104,49,8,53,82,-108,-46,-9,-56,111,9,74,12,-83,-126,-87,-49,10,70,99,92,35,-62,-25,-11,-97,57,61,-4,27,-68,-99,-72,-48,30,85,114,67,-14,-105,-17,79,110,11,117,11,-83,-74,-88,-64,1,69,98,120,-30,-122,-57}, 191), com.pp.gossiphub.Guard.d(new byte[]{-13,-125,-72,77,90,112,9,92,-51,-1,-117,-79,81,127,16,48,-77,80,81,82,47,101,8,53,-85,-19,-116,-90,66,116,4,48,-58,-26}, 163))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{115,-112,17,18,-17}, 83) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-10,-80,-98,114,66,60,25,-10}, 186) : (days + com.pp.gossiphub.Guard.d(new byte[]{124,63,-5,-64,-85}, 92))) + com.pp.gossiphub.Guard.d(new byte[]{65,-88}, 97) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{96,27,27,-21,-43,-72,-97,48}, 64) : com.pp.gossiphub.Guard.d(new byte[]{20,23,23,-25,-39,-84,-117,126,5}, 52)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{14,3,-5,-45,-23,-93,98,95}, 77)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-124,-93,50,125,24,63,-82,-31,-91,-120,111,71,59,2,-90,-18,-95,-102}, 212), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-127,-45,-11,-15,-80,79,104,120,-20,-115,-32,-119,46,24,-26,5,-94,-102,-94,-58,31,127,25,90,28,-67,-95,-71,-33,16,-105}, 214), com.pp.gossiphub.Guard.d(new byte[]{-45,-41,-66,-103,117,73,60,88,-4,-45,-84,-44,112,93,33,25,-22,-54,-20}, 159))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,70,8,-95,-95,101,-124,37,55,33,71,127,62}, 139) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-75,-46,12,82,119,79,47,-50,-21,-51,107,12,118,8,-95,-117,-91,-62,61,66,103,103,31,-72,-123,-68,-36,29,-103,56,81,-70,-43,-13,-2,114,23,127,15,-88,-127,-84,-51,51,73,110,89,-26,-125,-12,67,98,7,85,63,88,-83,-36,-3,-60,-71,88,113,89,-11,-110,-19,-110,55,28,47,73,-118,-52,-18,-50,-87,72,97,78,-27,-126,-4,-126,39,58,95,121,122,-4,-99,-22,89,120,17,122,21,-78,-115,-78,-41,15,79,104,69,-20,-116,-51,73,104,1,92,5,-94,-99,-94,-57,42,-65,94,123,90,-5,-100,-26,-104,48,41,53,83,-108,18,-79,-42,0,78,107,122,-21,-116,-31,-120,33,25,-27,4,-91,-89,-95,-57,-14,126,27,115,27,-68,-121,-72,-47,3,85,115,126,-14,-105,-49,-113,40,18,44,77,-89,-55,-17,-32,102,3,91,-61,-30,-121,-43,-65,-40,45,92,124,123,-7,-98,-1,87}, 85),
                com.pp.gossiphub.Guard.d(new byte[]{-43,-56,-42,-83,-35,119,94,35,89,-21,-62,-90,-123,123,65,38,2,-80}, 129) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{110,9,-23,-35,-93,-118,109,9}, 78) : com.pp.gossiphub.Guard.d(new byte[]{117,16,-10,-60,-72,-109,106,93,99}, 85)) + com.pp.gossiphub.Guard.d(new byte[]{0,108,63,11,-7,-101,-77,-115,56,88,36,85,-32,-46,-94,-47,81,76,58,4,-6,-54,-66,-116,40,105,41,18,-92,-63,-89,-115,111,104,31}, 32)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,98,-20,-115,-36,-119,46,15,38,67,-69,3,-94,-57,5,127,25,80,28,-67,-107,-71,-34,41,86,115,97,-13,-107,-36,-112,41,49,45,74,-76,-54,-17,-59,103,1,66,4,-91,-67,97,-128,-39,11,93,122,75,-6,-98,-39,-105,48,29,-12,-37,83,82,36,6,-8,-52,-72,-114,42,103,39,16,-81}, 175), com.pp.gossiphub.Guard.d(new byte[]{-21,-86,-100,110,80,36,16,-26,-126,-113,-113,-120}, 170))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-24,124,28,87,25,-66,-88,-74,-45,43,83,116,92,-16,-120,-55,-115,42,52,-22,9,-82,-98,-90,-61,30,67,101,108,-32,-71,-91,-67,-37,28,-108,-9,-42}, 203), com.pp.gossiphub.Guard.d(new byte[]{-15,-84,-102,100,90,42,30,-32,-58,-96,-58,78,65,58,76,-81,-114}, 176)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,85,25,-66,-95,-74,-45,60,83,116,78,48,-49,-24,-24,108,12,71,9,-82,-120,-90,-61,58,67,100,116,-32,-72,-77,-67,-38,4,90,127,71,-9,-112,-8,-108,52,53,49,86,-112,14,-83,-54,30,74,111,88,-25,-127,-60,-124,37,10,-31,-56,-66,125,73,53,13,-5,-51,-67,-41,88,90,35,90}, 156), com.pp.gossiphub.Guard.d(new byte[]{35,-30,-44,-42,-88,-100,104,94,122,55,-9,-64}, 98))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{7,6,-16,-54,-76,-128,116,118,81,51,92,-3,-37,-80,-108,114,82,123,84,-61,-34,-76,-111,124,75,109,15,-28,-38,-80,-56,108,67,60,68,-30,-52,-91,-64,-98,125,73,53,13,-5,-51,-67,-41,123,84,58,6,-13,-35,-68,-106,32}, 70));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,121,18,-73,-128,-81,-55,10,-116,43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-24,124,28,87,25,-66,-88,-74,-45,43,83,116,92,-16,-120,-55,-115,42,52,-22,9,-82,-78,-90,-61,52,67,100,77,-32,-72,-75,125,84,-40,-42,-74,-117,114,31}, 149), com.pp.gossiphub.Guard.d(new byte[]{108,34,2,-1,-50}, 47)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,109,4,-91,-118,108,-128,-39,46,93,123,122,-6,-97,-57,87,118,19,117,19,-76,-114,-80,-55,35,77,106,85,-22,-113,-49,-121,32,29,-28,3,-92,-74,-96,-7,-64,125,26,92,26,-65,-103}, 135), com.pp.gossiphub.Guard.d(new byte[]{84,118,22,90,-60,-6,-101,-89,50,117,21,57,-57,-18,-119,-53,71,102,12,34}, 26))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,124,19,-76,-103,125,-113,40,29,44,76,-117,-55,-18,-8,-90,69,98,72,-30,-122,-53,-65,-40,53,92,124,125,57,-40,-15,-29,117,19,83,18,-73,-99,-81,-56,51,76,109,70,-23,-113,-64,70,101,2,111,2,-90,-83,-33,-8,-46,124,29,118,25,-66,-114,-74,-45,42,83,116,65,48,-49,-24,-8,108,13,122,9,-82,-117,-90,-62,3,67,100,73,63}, 150), com.pp.gossiphub.Guard.d(new byte[]{56,-32,-39,-19,-104,100,10,28,27,-30,-122,-86,-118,35,108,46,14,82,-52,-46,-77,-113,58,105,48,24,-8,-48,-89}, 112)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{97,6,48,62,91,-101,27,-70,-33,51,87,113,126,-12,-107,-6,-111,55,40,-18,-65,99,68,62,73,104,1,108,5,-94,-99,-94,-57,19,127,25,66,28,-67,-124,121,-104,49,25,53,82,-83,-46,-10,-17,111,8,101,12,-83,-107,-87,-51,35,-122,37,66,-89,-62,-25,-52,-97,57,58,-4,27,-68,-65,-72,-47,60,85,114,91,-14,-105,-17,79,110,11,67,11,-84,-82,104,-121,32,32,36,68,-113,-63,-26,-16,-98,59,2,59,92,-77,-40,-16,-15,-75,84,117,74,-15,-106,-29,78,109,10,92,10,-82,-81,-89,-64,43,-120,-29,2,-89,-118,-33,-7,-16,124,29,106,25,-66,-119,-74,-45,19,83,116,73,48,-49,-24,-2,-84,75,108,126,-24,-127,-8,-123,34,36,34,71,-95,63,-34,-5,-48,123,29,84,24,-79,-122,-75,-46,45,82,119,121,-17,-120,-47,76,107,12,92,8,-95,-106,-91,-62,39,66,102,103,-33,-2,-101,-10,-101,60,7,56,81,-90,-43,-14,-33,114,22,87,15,-88,-123,-84,-50,46,-93,-62}, 129)
                        + com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-63,104,1,110,-56,-28,-123,-14,-127,39,30,94,123,99,59,-38,-1,-45,119,17,94,20,-75,-102,-79,-41,8,-114,45,74,-100,-54,-18,-17,103,0,107,-60,-29,-124,-8,-128,-40,19,93,122,84,-6,-97,-26,-105,48,32,-5,19,-76,-74,-80,-55,38,77,106,119,-22,-114,-49,-121,32,48,36,68,-113,-63,-26,-64,94,125,26,65,26,-65,-122,-73,-48,39,84,116,115,49,-48,-23,-5,109,10,123,10,-81,-116,-89,-63,2,-124,35,68,-87,-64,-103,-31,-99,58,33,58,94,-97,-41,-16,-59,-76,-27,-126,-103,127,65,43,42,-19,-52,-85,-55,-24,-127,-21,-123,34,29,34,71,-80,-1,-103,-48,-100,61,32,57,95,-106,-42,-14,-21,115,20,111,16,-87,-100,109,-116,45,47,41,79,-118,-58,-29,-53,99,4,127,0,89,-76,-35,-5,-4,-70,-21,-73,-104,98,21,-76,-43,23,81,118,71,46,-51,-22,-2,106,15,120,7,-95,-94,100,51,-46,-127,-116,-105,-82,61,-36,-3,-42,121,31,90,22,-77,-101,-77,-44,61,80,105,87,-19,-118,-11,-118,47,24,-25,6,-93,-79,-93,-60,49,64,24,95,29,-70,-109,96}, 43),
                com.pp.gossiphub.Guard.d(new byte[]{-120,-118,36,71,43,19,-27,-4,-54,-3,-82,116,85,45,88,-13,-45,-95,-111,112,70,52,20,-81,-63,-93,-52,127,66,32,27,-89,-42,-83,-117,109,71,111,64,38,-15,-56,-4,-104,123,87,120,17,-28,-48,-79,-97,107,17,50,29,-31,-38,-65,-114,42,72,36,11,-90,-62,-91,-114,103,82,108,127,14,-17,-43,-72,-109,119,95,123,86,-12,-38,-73,-46,98,85,59,27,-3,-116,-84,-97,96,76,34,21,-91,-52,-90,-112,100,14,53,84}, 198)
                        + com.pp.gossiphub.Guard.d(new byte[]{73,83,123,8,-20,-42,-9,-102,124,66,54,82,-10,-47,-94,-117,45,69,37,0,-20,-53,-77,-113,106,74,99,13,-17,-128,-34,-2,-77,115,85,119,43,-9,-40,-94,-43,112,86,36,24,-13,-54,-30,-51,101,69,57,29,-23,-53,-86,-59,107,86,48,65,-14,-6,-35,-78,-111,118,95,55,28,-14,-46,-11,-94,67,90,62,30,-22,-23,-84,-117,106,10,63,1,-11,-46,-80,-123,111,2,36,14,9,-9,-49,-77,-107,119,92,54,3,-74,-62,-67,-121,122,17,2,0,-31,-39,-20,-114,100,72,42,11,-29,-63,-2}, 29)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-104,-67,100,68,36,12,-49,-58,-95,-124,36,112,39,21,-11,-17,-98,-102,-119,114,94,60}, 206)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-63,-68,-109,118,86,126,76,-83,-43,-18,-78,-101,50,76,43,14,-20,-38,-78,-103,115,87,124,67,-96}, 169));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-26,-82,-105,-111,114,82,61,31,-70,-17,-79,-123,98,64,53,31,-78,-11,-75,-103,103,78,41,75,-94,-1,-104,-113,105,75,33,36,-29,-58,-95,-10}, 162)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-42,-87,-120,107,73,99,87,-72,-62,-5,-103,118,29,50,95,-69,-102,-6,-43,62,25,123,91,-74,-97,-22,-42,55}, 190));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,74,-27,-126,-21,-126,38,45,95,120,90,60,-37,-4,-20,120,17,102,21,-77,-78,-78,-41,56}, 168), com.pp.gossiphub.Guard.d(new byte[]{-35,-47,-77,-120,127}, 158)));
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
