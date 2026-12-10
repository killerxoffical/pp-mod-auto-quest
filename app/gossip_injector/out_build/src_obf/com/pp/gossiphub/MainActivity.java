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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-88,-128,-10,-79,113,80,114,67,-96,-99,-8}, 152));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-125,-27,-47,84,74,45,77,-66,-101,-8,-33}, 179));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{84,118,22,90,-60,-6,-101,-89}, 26).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-51,-19,-113,-51,-83,81,114,8}, 131) : com.pp.gossiphub.Guard.d(new byte[]{-102,-88,73,113}, 200);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{-31,-57,47,106,40,15,-85,-104,-7,-38,49}, 209);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{42,3,-8,-39,-96,-104,111,71,55,6,-20,-48}, 77);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{101,46,19,12,-9,-51,-4,-77,123,75,58,24,-28}, 34);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-5,-48,-90,-108,119,86,49,2,-21,-34,-30,-116,101,90,59,14,-10,-51,-91,-111,96,78,50}, 26);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-27,-124,-45,94,121,0,79,108,45,110,-53,75,74,60,14,-16,-64,-28,-82,109,69,96,15,31,-13,-39,-73}, 181);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{70,124,29,37}, 20);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-65,-125,-4}, 142);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{95,56,8,-26,-44,-86,-124,112,74,45,15,-40}, 43),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{49,-28,-61,-54,-84,-108,104,66,122,47,-3,-59,-65,-109,125,80,51,5,-7,-64,-96}, 98))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{46,-12,-40,-70,-101,115,21,32,28,-78,-57,-75,-99,103,75,53,75,-21,-39,-72,-57,111,75,48,6,-27,-45,-87,-85,-121,51,28,11,22,-4,-39,-92,-109,53,80,60,5,-1,-36,-96,-113,105,12,42,4,-19,-120,-82,-120,118,80,34,14,-19,-128,-53,-74,-104,60,84,60,31,-15,-44,-65,-108,120,19,2,33,-80,-29,-122,-67,44,106,26,34,-90}, 123))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-32,-68,-118,118}, 165), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{124,29,112,25,-65,-70,-74,-45,36,83,116,78,-16,-119,-29,-115,42,20,42,79,-127,7,-90,-61,42,67,101,106,-32,-71,-97,125,-100,61,32,57,94,-87,-42,-13,-58,115,21,80,-48,-19,-82,-39,76,107,12,94,8,-96,-95,-91,-62,45,-126,33,70,108,62,-35,-6,-61,122,30,95,23,-80,-86,-76,-43,20,81,118,69,46,-51,-22,-4,106,15,118,7,-96,-94,-92,-59,35,-127,32,121,88,-3,-101,-36,-102,63,46,55,81,-108,-44,-11,-38}, 156),
                com.pp.gossiphub.Guard.d(new byte[]{42,-21,-35,-95,-97,112,67,115,63,-2,-44,-86,-50,-17,-84,-33,74,-53,-38,-88,-111,118,65,99,5,-32,-51,-38,-83,-47,60,75,40,16,-5,-46,-91,-43,50,19,28,30,-2,-126,-100,-126,99,95,106,26,-19,-45,-77,-107,36,68,55,8,-28,-6,-51}, 122))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-102,-71,40,107,14,53}, 202));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{99,52}, 67) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{109,40,5,-30,-122,-121,-117,108,81,53,5,13,-66,-18,-87,-110,110,92}, 42));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-17,-64,-85,69,98,66,-30,-121,-1,-65,-40,48,92,125,68,-7,-98,-48,-106,51,12,-13,18,-73,-120,-81,-55,12,76,109,90,-23,-114,-46,-122,34,41,35,68,-74,-64,-103,-31,-99,58,31}, 41), com.pp.gossiphub.Guard.d(new byte[]{42,23,29,61,-63,-1,-106,-79,51,97,20,51,-38,-4,-120,-88}, 27))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-79,-103,125,64,58}, 152) : com.pp.gossiphub.Guard.d(new byte[]{-100,61,22,57,94,-87,-42,-13,-10,115,20,99,16,-87,-112}, 124)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-85,-125}, 206) : com.pp.gossiphub.Guard.d(new byte[]{69,40}, 39);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-91,-85,127,83,63,23}, 151), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{109,12,91,-42,-15,-120}, 61));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{7,-94}, 113));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-69,-56,-31,-15,101,2,68,2,-89,-120,31,-66,-37,9,91,124,73,-8,-112,-41,-107,50,27,-14,17,-74,-86,-82,-53,41,75,108,69,-24,-127,-8,69,100,5,106,1,-90,-69,-34,-6,-3,123,28,113,-40,-9,-112,-48,-108,52,63,49,86,-96,-50,-21,-46,107,12,92,8,-95,-104,-91,-62,10,66,103,72,31,-71,-80,-68,-35,5,-103,56,81,-128,-43,-13,-14,114,23,98,15,-87,-84,-84,-51,34}, 203), com.pp.gossiphub.Guard.d(new byte[]{123,46,1,-21,-124,-86,-116,33,79,77,126,30,-18,-34,-69,-115,125,23,55,85,-6,-42,-91,-47,113,76,45,2,-7,-59,-66}, 40)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{91,125,94,56,-41,-16,-44,116,21,109,17,-74,-126,-82,-53,50,75,108,110,-24,-127,-2}, 187), com.pp.gossiphub.Guard.d(new byte[]{124,76,-49,-17,-97,-95,68,99}, 77)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,79,-4,-99,-51,-103,62,48,54,83,-68}, 191), com.pp.gossiphub.Guard.d(new byte[]{-124,-97,114,90,115,59,-1}, 215)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,115,26,-65,-100,-73,-47,20,84,117,90,49,-48,-23,-21,109,11,70,10,-81,-121,-89,-64,59,68,101,119,-31,-122,-127,-66,-37,21,91,124,81,-8,-112,-37,-107,50,44}, 157), com.pp.gossiphub.Guard.d(new byte[]{63,-23,-33,-72,-116,114,22,20,23,-16,-35,-92,-98,123}, 124)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-12,113,22,101,14,-85,-124,-85,-52,55,72,97,86,37,-60,-27,-54,97,6,1,62,91,-78}, 52), com.pp.gossiphub.Guard.d(new byte[]{125,49,4,-26,-39,-75,-118,50,127,49,2,-21}, 57)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{79,103,15,-87,-122,-124,-120,102,90}, 42));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-13,115,20,127,16,-88,-87,-83,-54,12,74,111,90}, 54), com.pp.gossiphub.Guard.d(new byte[]{8,1,-22,-61,-91,-56,70,66,33,22,-26,-47,-78}, 77)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-81,-127,-110,123,125,59,22,-5,-48,-76,-39,117,90,57}, 193));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-5,-112,41,16,45,74,-77,-54,-17,-5,103,1,90,4,-91,-100,-95,-58,-49,126,26,81,27,-68,-104}, 19), com.pp.gossiphub.Guard.d(new byte[]{-30,-80,-125,124,89,34,30,-17}, 178)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-128,1,2,93,94,95,-2,-69,-8,-101,24,21,52,117,-74,-47,-46,-45,114,47,108,15,-116,-119}, 98));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,52,93,122,69,-6,-97,-32,-105,48,38,52,84,-115,-47,-10,-47,110,11,124,11,-83,-92,-88,-63,39,-123,36,69,-86,-63,-26,-32,-98,59,10,59,93,-108,-40,-15,-20,117,18,108,18,-73,-108,111,-114,43,57,43,76,-71,-56,-32,-25,101,2,107}, 96), com.pp.gossiphub.Guard.d(new byte[]{-12,-71,-101,114,90,32,28,-80,-1,-81,-98,127,92,37,27,-20}, 183)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{44,109,-82,-55,-54,-53,106,39,100,7,-124,-127,-96,-31,34,125,62,127,30,-101,-104,-69,-8,53}, 206));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-128,-60,-28,-17,97,6,16,62,91,-94,-37,-4,-20,120,17,104,21,-78,-70,-78,-41,56,79,105,96,-20,-115,-43,73,104,1,98,5,-93,-85,-94,-57,48,127,24,98,-36,-5,-100,-52,-104,49,6,53,83,-110,-46,-9,-40,-81,76,75,126}, 199), com.pp.gossiphub.Guard.d(new byte[]{6,22,-26,-61,-75,-123,-33,95,94,63,20,-17,-41,-84,-41,48,21,24,28,-15,-38,-16,-85,107,91,37,8,-17,-119,42,97,-108}, 69))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-48,97,6,40,62,91,-101,-37,-4,-47,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92,11,-88,-17,26}, 36), com.pp.gossiphub.Guard.d(new byte[]{-38,-63,-96,-120,37,109,45,66,99,38,45}, 137))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-35,100,5,98,1,-90,-96,-34,-5,-23,-69,90,127,127,-9,-112,-5,-108,52,53,49,86,-120,-50,-21,-34,-85,74,111,103,-25,-128,-23,-124,37,32,-31,0,89,-76,-35,-6,-59,122,31,96,23,-80,-90,-76,-44,13,81,118,81,-18,-117,-4,-117,45,36,40,65,-89,5,-92,-59,36,65,102,96,30,-69,-108}, 39), com.pp.gossiphub.Guard.d(new byte[]{106,53,29,-10,-59,-80,-44,118,92,37,21,-3,-114,-84,-52,125,75,37,1,-29,-122,-96,-119,98,75,45,64,30,-16,-39,-4,-117,123,74,43,0,-7,-57,-80,-35}, 58))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,99,8,-95,-104,-91,-62,59,66,103,115,31,-71,-94,-68,-35,36,89,126,71,-10,-110,-39,-109,52,16,-16,15,-88,-72,-84,-51,36,73,110,77,-26,-125,-47,-125,37,44,32,121,73,-3,-101,-36,90,121,31,123,-42,-11,-110,-42,-110,55,37,47,73,-128,-52,-19,-35,105,14,119,6,-94,-93,-93,-60,49,-128,95,120,68,-4,-99,-2,-103,63,48,-10,21,-78,-118,-78,-41,60,79,105,106}, 139), com.pp.gossiphub.Guard.d(new byte[]{107,59,10,-21,-64,-71,-121,112,19,63,4,-29,-37,-18,-113,105,11,43,29,-88,-53,-93,-124,119,87,98,87,-96,-4,-42,-68,-114,122,89,45,29,-27,-59,-5}, 59))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,49,90,127,70,-9,-112,-19,-108,53,33,49,87,-112,-50,-21,-46,107,12,121,8,-96,-85,-91,-62,34,-126,33,70,89,-2,-102,-35,-101,60,38,56,80,-99,21,-76,-43,60,81,119,104,-18,-117,-2,-117,45,46,40,65,-82,-59,-30,-36}, 93), com.pp.gossiphub.Guard.d(new byte[]{-105,-121,118,87,52,13,-13,-60,-52,-2,-103,115,27,52,22,-20,-105,-69,-108,96,80,58,95}, 199))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,79,9,-81,-86,-90,-61,43,67,100,95,-32,-71,-85,-67,-38,37,90,127,113,-9,-112,-3,-108,52,63,49,86,-112,14,-83,-54,47,74,110,96,-25,-128,-11,-124,37,29,-31,0,89,-89,-35,-6,-31,122,30,85,23,-80,-82,-76,-44,21,-97,-2,-63}, 140), com.pp.gossiphub.Guard.d(new byte[]{42,-6,-62,-89,-111,109,77,37,65,-31,-4,-35,-78,-119,117,78,119,86,-71}, 105))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,65,-14,-105,-57,-113,40,42,44,77,-94,9,-88,-63,63,69,98,121,-30,-122,-51,-65,-40,6,92,124,125,55,22,121}, 181), com.pp.gossiphub.Guard.d(new byte[]{-56,-45,-66,-106,126,88,50,84,-6,-36,-1,-34,33}, 155)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-32,-75,-85,-106,120,82,47,19,-6,-39,-93,-97,122,90,115,20,-16,-39,-93,-117,105}, 161) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-85,-52,12,72,96,107,-27,-126,-20,-126,39,30,95,120,87,60,-37,-4,-33,120,16,81,21,-78,-91,-78,-42,17,79,104,69,44,4,106,-119,46,13,38,66,-119,-61,-28,-47,96,57,1,61,90,-74,-38,-1,-57,119,16,92,-44,59,-46,-9,-62,111,8,90,12,-83,-83,-87,-50,47,-122,37,66,-104,-62,-25,-34,-97,57,33,60,93,-92,-39,-2,-16,-65}, 75),
                com.pp.gossiphub.Guard.d(new byte[]{59,-8,-52,-66,-114,99,82,100,34,-14,-47,-32,61,126,-65,28,25,8,-10,-49,-92,-109,53,115,50,31,-12,-61,-17,-56,45,107,62,3,-19,-51,-76,-58,45,106,44,66,-51,-49,-40,-73,-109,53}, 107))));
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
                com.pp.gossiphub.Guard.d(new byte[]{103,0,109,4,-91,-118,108,-128,-39,46,93,123,122,-6,-97,-57,87,118,19,120,19,-76,-113,112,-113,40,5,44,77,-82,-55,-17,-26,102,3,108,-61,-30,-121,-57,-65,-40,20,92,125,102,-7,-98,-23,-106,51,4,-13,18,-73,-119,-81,-56,63,76,108,109,41,15,23,20,-32,-46,-86,-121,118,0,126,46,13,-69,-101,58,95,-66,-41,-16,-54,116,20,77,17,-73,-88,110,-115,42,60,42,78,-113,-57,-32,-53,-92,67,100,83,-32,-71,-127,-67,-38,35,90,126,117,-9,-112,-54,84,115,20,66,-48,89,126,37,3,-27,-49,-114,-119,96,71,101,-124,37,26,33,71,120,-2,-101,-61,-101,60,63,56,81,-68,21,-76,-43,5,81,118,81,-18,-117,-53,-117,44,8,-24,7,-96,-125,-92,-60,5,65,102,73,30,-69,-104,-69,-35,30,-104,55,80,-65,-44,-11,-52,113,22,127,14,-85,-128,-85,-51,14,72,97,78,-27,-127,-25}, 135),
                com.pp.gossiphub.Guard.d(new byte[]{-45,-45,-75,-41,107,87,56,2,-75,-37,-95,-46,127,85,56,78,-5,-59,-72,-125,125,71,53,89,-91,-16,-94,-110,33,7,111,44,24,-22,-46,-65,-114,56,118,38,5,-77,-109,-77,-109,127,89,43,77,-8,-60,-22,-116,112,87,42,10,-10,-58,-30,-122,97,114,91,46,80,-69,-54,-85,-111,116,83,38,84,-75,-110,-94,-107,123,91,61,76,-20,-33,-96,-116,98,85,101,2,-22,-48,-78,-108,-47}, 157)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-88,-63,44,69,99,110,-30,-121,-16,-65,-40,57,92,125,69,-7,-98,-56,-106,51,11,-13,18,-73,-75,-81,-55,0,76,109,69,-23,-114,-7,-122,35,49,35,68,-65,-64,-103,-41,-99,58,19,58,94,-107,-41,-16,-22,-76,83,117,86,-16,-119,-47,-115,42,20,-22,9,-82,-122,-90,-61,59,67,100,76,-32,-71,-128,-67,-38,28,90,127,64,-9,-111,-46,84,115,20,99,16,-87,-69,109,-116,45,15,41,78,-71,-58,-29,-15,99,4,109,0,88,-103,29,-66,-5,14,-103,56,81,-109,-43,-14,-37,114,22,93,15,-88,-126,108,-117,44,2,40,64,-115,-59,-30,-53,98,6,71,-1,30,-69,-114,-69,-36,14,88,113,113,-11,-110,-5,82,113,22,90,14,-85,-100,-85,-52,59,72,96,97,37,-60,-27,-50,97,7,50,62,91,-82,-37,-4,-20,-72,87,112,76,-12,-107,-2,-111,55,40,46,72,-88}, 72),
                com.pp.gossiphub.Guard.d(new byte[]{-26,-93,-126,104,63,95,62,31,-12,-49,-73,-116,55,95,38,84,-32,-58,-93,-103,108,90,33,21,-85,-58,-90,-117,108,67,33,68,-9,-51,-31,-47,-33,122,88,42,18,-7,-36,-10,-41,91,64,56,7,-5,-100,-76,-118,120,68,47,14,-86,-59,-89,-128,111,75,100,10,-15,-127,-94,-77,-111,126,87,62,30,-73}, 163))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-39,106,15,95,7,-96,-94,-92,-59,42,-127,32,121,70,-3,-102,-16,-102,63,10,-19,-42}, 45), com.pp.gossiphub.Guard.d(new byte[]{17,8,-25,-15,-37,-71,-36,114,84,99,88}, 66)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-29,-14,-67,88,127}, 148));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-97,-120}, 191) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{99,34,15,-28,-128,-5,-65,-114,116,89,53,24,-22,-45}, 36));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{36,-50,-32,-121,-88,75,111,7}, 103)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{47,-28,-56,-89,-111,109,77,37,65,-60,-10,-51,-83,-112,122,67}, 105), com.pp.gossiphub.Guard.d(new byte[]{-58,-52,-90,-127,106,73,81,57,83,-78,-107}, 133));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-114,-124,101,90,60,71,-61,-53,-93,-118,108,68}, 204), com.pp.gossiphub.Guard.d(new byte[]{55,-29,-47,-32,-100,-106,120,95,48}, 99));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,62,58,94,-107,-41,-16,-38,116,21,108,17,-74,-70,-82,-54,1,75,108,118,-24,-127,-7,-123,34,14,-30,1,-90,-120,-34,-6,-5,123,28,119,24,-79,-114}, 125), com.pp.gossiphub.Guard.d(new byte[]{80,87,56,17,-77,-2,-72,-109,106,64,62,9,-8}, 23)), com.pp.gossiphub.Guard.d(new byte[]{10,121,57,-12,-62,-68,-126,118}, 58));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-128,103,69,62,72,-63,-54,-86,-123,119,75,47,7,95,-38,-44,-81,-117,118,88,33}, 205));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{109,93,56,17,-8,-33,-78,-52}, 29) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-17,-98,58,61,59,92,-122,24,-73,-48,15,84,116,117,-15,-106,-38}, 33), com.pp.gossiphub.Guard.d(new byte[]{100,58,27,-25,-110,-110,-104,106,77,38}, 54)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,114,29,-69,-70,-70,-33,32,87,113,120,-12,-107,-51,81,112,9,75,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-41,-127,39,18,94,123,68,-5,-99,-34,-104,49,14}, 160), com.pp.gossiphub.Guard.d(new byte[]{104,38,7,-12,-46,-27,-91,96,65,36,19,12}, 42)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,59,72,97,88,-27,-126,-60,-126,39,24,95,121,122,-4,-99,-14,-103,63,58,54,83,-84}, 75), com.pp.gossiphub.Guard.d(new byte[]{40,-22,-63,-92,-114,-116,123,78}, 100)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,76,24,-80,-74,117,-108,53,33,-15,16,-87,-98,-83,-54,52,74,111,73,-25,-128,-6,-124,37,12}, 155), com.pp.gossiphub.Guard.d(new byte[]{126,49,10,-31,-111,-10,-49,92,72,40,14,-17,-60}, 53)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{57,-23,-57,-81,-114,122,70,43,69,-84,-29,-128,-115,97,124,85,48,19,-11,-33,-96,-51,35,31}, 109), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,81,19,-75,-68,-80,-55,33,77,106,85,-22,-113,-23,-121,32,11,36,69,-67,-63,-26,-9,94,125,26,78,26,-65,-112,-73,-47,24,84,117,109,-15,-106,-15,-114,43,57,43,77,-124,-56,-31,-7}, 150), com.pp.gossiphub.Guard.d(new byte[]{-121,-116,108,85,33,60,10,-67,-3,-65,-105,112,86}, 196)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-19,121,31,80,22,-77,-102,115,-110,55,8,47,72,-77,-52,-19,-38,105,15,74,6,-93,-66,99,-126,39,53,95,120,77,-4,-100,-37,-103,62,31,-8,-37,58}, 60), com.pp.gossiphub.Guard.d(new byte[]{46,-7,-38,-88,-102,112,23,49,20,-7,-42,-95,-33,62,1}, 125)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{14,8,-12,-56,-68}, 93));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-37,-52,-12,-65,123,83,34,14,-4,-44}, 150));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,69,63,88,-75,-36,-3,-56,121,30,105,22,-77,-77,-77,-44,57,-112,47,72,-102,-52,-20,-19,105,14,105,-58,-27,-126,-48,66,97,6,13,62,91,-94,-37,-4,-2,120,17,110,21,-77,-76,-78,-41,56,79,105,96,-20,-115,-14,73,104,1,126,5,-94,-100,-94,-57,25,127,25,80,28,-67,-81,121,-104,49,35,53,82,-93,-46,-10,-15,111,8,101}, 130), com.pp.gossiphub.Guard.d(new byte[]{101,44,26,-16,-110,-98,-98,99,71,35,9,-85,-19,-88,-123,98,85,101,66,-93,-18,-88,-125,-102,112,78,57}, 54)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-10,-99,58,31,58,94,-103,-41,-16,-35,-76,83,116,102,-16,-120,-55,-115,42,5,-26,-55,-24,-127,-20,-123,35,46,34,71,-80,-1,-104,-29,-100,61,61,57,94,-81,22,-75,-46,0,-110,49,86,-67,-50,-21,-46,107,12,78,8,-95,-98,-91,-61,4,66,103,72,31,-71,-80,-68,-35,34,-103,56,81,-82,-43,-13,-2,114,23,79,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-37,-125,36,31,32,121,70,61,-36,-3,-54,121,30,104,22,-77,-97,-77,-43,28,80,105,94,-19,-117,-52,-118,47,30,-25,6,-93,-79,-93,-60,49,64,25,122,29,-69,-68,122,-103,62,40,54,82,-103,-45,-12,-34,112,9,112,13,-86,-127,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22}, 32), com.pp.gossiphub.Guard.d(new byte[]{-4,-90,-106,37,80,44,66,-13,-59,-39,-84,-104,111,83,122,30,-7,-38,-77,-122,56,19,34,3,-7,-52,-85,-98,44,13,106,27,-19,-58,-86,-111,109,78,39,65,-20,-10,-35,-72,-110,104,95}, 168)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{79,98,20,58}, 28));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,8,76,108,103,-23,-114,-24,-122,35,26,35,68,-85,0,-33,-8,-59,124,28,93,25,-66,-88,-74,-45,43,83,116,115,-16,-119,-10}, 79), com.pp.gossiphub.Guard.d(new byte[]{39,-43,-12,-29,-79,68,116,107,23,51,-37,-24}, 102)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,103,9,-82,-103,-90,-61,51,67,100,95,32,48,30,17,29,-11,-35,-84,-103,112,83}, 140), com.pp.gossiphub.Guard.d(new byte[]{-49,-61,-81,-121,-118,127,90,57,91,-75,-103,56,81,-69,-43,-14,-51,114,23,103,15,-88,-109}, 131))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{105,14,107,6,-93,-102,-93,-60,3,64,25,108,29,-70,-123,122,-101,30,37,-10,-80,122,84,62,24,-29,-57}, 137) : com.pp.gossiphub.Guard.d(new byte[]{-32,-86,-124,110,72,51,55,94,127,58,73,-38,-7,-98,-5,-106,51,10,51,84,-109,-48,-23,-36,109,10,117}, 165));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{79,39}, 42) : com.pp.gossiphub.Guard.d(new byte[]{37,8}, 71);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{77,59,26,-42,-60,-90,-120,98}, 44), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{29,-7}, 120).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{24,29,-32,-36,-92,-114,96,64,99,22,-18,-128,-6,-80,-102,112,82,41,17}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-117,44,5,40,65,-72,-59,-30,-31,98,7,114,63,88,-93,28,-69,-36,52,88,113,72,-11,-110,-28,-110,55,14,-17,14,-85,-74,-85,-52,55,72,97,84,-27,-125,-62,66,97,6,6,62,90,-125,-37,-3,-2,120,17,77,21,-77,-76}, 107)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,36,71,96,91,-28,-123,-64,-127,38,45,94,123,66,59,-38,-1,-21,-73,86,115,115,-13,-108,-45,-112,41,30,45,75,-116,-54,-17,-12,103,0,122,-60,-29,-124,-18,-128,-40,25,93,122,110,-6,-98,-45,-105,48,29,52,84,-103,17,-80,-55,54,77,106,69,-22,-114,-41,71,102,3,110,3,-92,-111,-96,-7,-63,125,26,119,26,-65,-120,-73,-47,24,84,117,86,-15,-106,-25,78,109,10,94,10,-81,-104,-89,-64,33,68,100,101,33,-64,-103,-12,-99,58,5,58,95,-88,-41,-16,-39,116,20,85,17,-74,-121,-82,-56,40}, 74), com.pp.gossiphub.Guard.d(new byte[]{-124,-127,124,64,48,26,-79,-46,-86,-102,122,73,46,4,-87,-19,-87,-127,105,77,48,10,-95,-122,-97,-100,-100,114,92,54,24,-72,-42,-72,-116,96,90,63,20,-66}, 215)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{98,39,3,-27,-58,-93,-109,109,7,-90,-61,17,67,100,81,-32,-71,-116,-67,-37,28,-102,57,94,-91,-42,-14,-1,115,20,70,16,-88,-91,109,-116,45,19,41,78,-71,-58,-29,-29,99,4,96,-64,31,-72,-88,-68,-35,42,89,127,118,-10,-109,-4}, 47), com.pp.gossiphub.Guard.d(new byte[]{-10,-76,-104,126,26,31,20,-8,-41,-95,-99,125,85,113,60,-32,-55,-94,-52,100,68,105,37,-18,-56,-84,-119,106,88,36}, 190))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-79,-107,101,126,82,41,20,-60,-46,-80,-100,114,105,55,1,-15,-48,-67,-107}, 194), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-19,-55,-71,-102,118,77,48,40,-2,-36,-80,-106,77,83,37,13,-20,-63,-87}, 158), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{110,44,0,-26,-126,-114,-82,-34,62,112,53,21,-13,-44,-79,-115,115,21,-76,-43,7,81,118,95,-18,-118,-53,75,106,15,122,7,-95,-82,-92,-59,21,65,103,84,30,-69,-116,123,-102,63,36,55,80,-85,-44,-12,-19,113,22,88,14,-85,-110,-85,-51,22,-120,39,65,-81,9,-93,-59,42,-128,95,120,81,-4,-99,-28,-103,62,7,-10,21,-78,-84,-78,-42,29,79,104,66,-20,-115,-12,-119,46,13,-26,5,-94,-74,-94,-57,48,127,24,111,28,-68,-67,121,-104,49,29,53,82,-84,-46,-9,-64,111,9,74,-52,-21,-116,-49,-120,33,30,37,66,-81,-62,-26,-25}, 38), com.pp.gossiphub.Guard.d(new byte[]{-125,-125,109,77,103,41,-53,-123,-29,-74,96,80,31,54,20,-8,-33,-65,-105,56,85,35,23,-10,-33,-73,-47,113,93,43,12,-84,-97,-25,-36,112,7,50,10,-92,-47,-89,-110,116,112,76,56}, 203)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{62,-4,-48,-74,-46,94,118,9,78,111,44,105,-54,68,65,41,15,-24,-51,-71,-121,33,-64,-103,-53,-99,58,11,58,95,-86,-41,-15,-14,-76,83,116,90,-16,-120,-61,-115,42,25,42,78,-125,-57,-32,-6,100,5,125,1,-90,-99,30,-67,-38,41,90,126,115,-9,-112,-62,-108,52,57,-15,16,-87,-120,-83,-53,12,74,111,126,-25,-128,-5,-124,37,14,33,71,120}, 118), com.pp.gossiphub.Guard.d(new byte[]{-21,-85,-123,101,63,113,27,58,-69,88,89,90,55,112,57,27,-14,-58,-72,-98,104,14,47,25,-23,-56,-91,-115,39,85,49,5,-6,-47,-31,-106,-106,109,84,62,23,-1}, 163))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{118,22,87,118,19,113,19,-76,-113,-80,-55,27,77,106,89,-22,-114,-49,71,102,3,110,3,-91,-84,-96,-7,-47,125,26,101,26,-65,-112,-73,-47,18,84,117,64,-15,-105,-56,78,-64,-59,-91,-125,100,65,61,3,-91,68,101,120,-31,-122,-127,-66,-37,54,91,124,75,-8,-112,-47,85,116,21,96,17,-73,-92,-82,-53,27,75,109,98,40,-57,-32,-35,100,4,79,1,-90,-118,-34,-6,-15,123,28,105,24,-79,-119,-75,-46,59,-110,49,86,-86,-50,-22,-21,107,12,92,8,-96,-95,101,-124,37,16,33,71,126,-2,-101,-55,-101,60,6,56,80,-119,-43,-13,-12,-78,81,118,64,-18,-117,-14,-117,44,5,40,64,-127,5,-90,-29,22,-127,32,121,76,-3,-101,-48,-102,63,47,55,81,-98,-44,-11,-62,-79,80,105,114,-19,-118,-11,-118,46,55,39,64,-110,-60,-27,-36,97,7,32,-2,29,-70,-111,-70,-33,40,87,112,95,-12,-107,-30,81,112,8,100,-64,-20,-116,-31,73,104,1,106,5,-94,-99,-94,-57,48,-65,94,123,99,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-38,-81,78,107,121,-21,-116,-7,-120,33,20,37,67,-124,2,-95,-58,-43,126,26,81,27,-68,-106,-72,-47,40,85,114,91,-14,-106,-41,-113,40,31,-20,11,-84,-81,-88,-63,42,69,98,93,-30,-121,-16,127,-98,59,42,59,93,-104,-40,-15,-60,117,19,84,-46,-15,-106,-32,-114,43,18,43,76,-91,-56,-32,-31,-92}, 57),
                com.pp.gossiphub.Guard.d(new byte[]{59,-29,-49,-89,-56,72,104,105,68,-50,-53,-81,-119,-110,119,71,57,91,-7,-42,-75,-121,122,80,32,22,-2,-56,-16,-121,103,73,41,24,-86,-35,-96,-126,38,71,49,1,-32,-51,-91,-1,-105,126,83,53,90,123,56,67,-42,100,65,58,17,-6,-36,-74,-50,121,77,59,74,-3,-64,-90,-110,37,87,51,13,-11,-128,-117,-13,-56,60,79,51,20,-3,-60,-10,-127,123,19,32,20,-1,-33,-85,-125,44,95,34,12,-88,-41,-89,-117,97,79,99}, 108)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-109,-53,-19,-24,104,1,116,5,-94,-101,98,-127,38,12,-98,61,90,-93,-38,-1,-58,119,16,127,20,-76,-71,-79,-42,63,78,106,97,-21,-116,-42}, 206), com.pp.gossiphub.Guard.d(new byte[]{-29,-103,-70,88,96,114,87,-80,-4,-101,-67,92,100,24,61}, 183)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-74,-42,-13,-38,115,20,110,16,-87,-122,109,-116,45,63,41,78,-81,-58,-30,-23,99,4,94,0,89,-96,-35,-6,-18,122,30,85,23,-80,-86,116,91,-58,-44,-68,-118,105,95,45,6,-93}, 101), com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-95,-102,108,79,63,74,-56,-52,-86,-113,107,4,107,54,-28,-52,-38,-71,-113,125,86,115}, 145))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-50,123,28,103,24,-79,-79,-75,-46,43,82,118,119,-17,-120,-27,-116,44,39,41,78,-65,6,-91,-62,16,-126,33,70,104,-2,-102,-37,-101,60,23,-8,23,-80,-103,-76,-43,45,81,118,87,-18,-118,-63,-117,44,13,40,65,-72,-59,-30,-45,98,7,127,63,88,-71,28,-69,-36,63,88,112,113,-11,-110,-59,-110,54,49,47,72,-91}, 62), com.pp.gossiphub.Guard.d(new byte[]{98,60,14,-28,-119,-124,-114,101,64,42,16,-25,-127,-124,-70,-118,124,85,55,9,-71,-98,-9,-79,116,89,54,1}, 45))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-94,-117,-94,-57,50,127,24,99,28,-67,-67,-71,-34,63,-106,53,82,-122,-46,-10,-3,111,8,98,12,-83,-108,-87,-50,24,70,99,90,-29,-124,-13,-128,-39,9,-99,60,93,-119,25,-72,-47,16,85,114,89,-14,-105,-15,-113,41,42,44,77,-107,9,-88,-63,62,69,98,92,-30,-121,-39,-65,-39,16,92,125,111}, 136), com.pp.gossiphub.Guard.d(new byte[]{-27,-84,-102,112,18,30,30,-29,-57,-93,-119,43,105,40,28,-26,-54,-86,-125,35,4,97,53,15,-6,-36,-88,-98,105}, 182))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-96,-54,-18,-27,103,0,119,4,-92,-87,-95,-58,-32,126,27,99,27,-68,-69,120,-105,48,31,52,84,-97,-47,-10,-64,110,11,114,11,-84,-127,-88,-64,1,69,98,81,34,-63,-26,-13,-98,59,20,59,93,-108,-40,-15,-47,-75,84,117,103,-15,-106,-1,-114,42,45,43,76,-95}, 205), com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-121,116,67,101,37,-32,-42,-88,-106,-102,62,123,48,20,-5,-51,-79,-103,113,21,4,18,-4,-44,-68}, 170))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-81,-61,-27,-20,96,57,12,61,91,-112,-38,-1,-25,119,16,106,20,-75,-80,113,-112,41,4,45,75,-122,-54,-17,-57,103,0,123,4,-91,-118,-95,-57,-8,126,27,110,-37,-6,-97,-12,-105,48,29,52,84,-97,-47,-10,-56,-82,77,106,82,-22,-114,-41,-121,33,34,36,69,-103,-63,-25,-40}, 198), com.pp.gossiphub.Guard.d(new byte[]{11,0,-28,-53,-67,-127,105,65,101,20,-30,-52,-92,-116,-33,125,81,51,8,-1,-35}, 77)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,120,63,89,-102,-36,-3,-27,121,30,81,22,-77,-98,115,-110,55,39,47,72,-77,-52,-19,-19,105,14,102,-58,-27,-126,-48,66,97,6,42,62,91,-78,-37,-4,-58,120,17,95,21,-78,-101,-78,-41,47,79,104,114,-20,-115,-11}, 130), com.pp.gossiphub.Guard.d(new byte[]{73,124,12,34,-58,-107,-109,-90,91,117,21,60,-82,-117,-20,-88,69,100,5,50,-56,-20,-112,-70}, 26)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{56,-35,-60,-92,-124,108,111,38,1,-28,-124,35,68,-71,-64,-104,-39,-99,58,36,58,95,-98,-41,-16,-33,-76,83,116,102,-16,-119,-16,-115,42,44,42,79,-87}, 110), com.pp.gossiphub.Guard.d(new byte[]{-105,-80,-105,113,83,57,60,-5,-34,-71,-41,69,80,32,6,-30,-111,-105,-102,103,73,41}, 193))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-28,-33,-66,-103,123,29,105,74,-16,-115,-81,-124,47,111,78,41,9,-7,-33,-74,-98,116,25,100,69}, 140)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-62,110,11,114,11,-84,-103,-88,-64,11,69,98,121,-30,-122,-63,-65,-39,2,92,125,68,-7,-98,-27,86,117,18,114,18,-73,-113,-81,-56,32,76,109,84,-23,-114,-64,-122,35,28,-29,-54,87,112,87,49,19,-7,-4,-69,-98,121,30}, 49), com.pp.gossiphub.Guard.d(new byte[]{-121,-103,125,90,56,13,-25,-118,-115,-115,113,79,38,1,-93,-118,-105,-80,-105,113,83,57,60,-5,-34,-71,-34}, 209))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{47,18,-15,-44,-80,-40,46,15,75,112,16,-7,-108,-71,-42,44,3,97,76,-95,-128,-32,-62,33,22,97,95,-72}, 71)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,14,74,111,67,-25,-128,-6,-124,37,26,33,70,64,-2,-102,-61,-101,60,7,56,81,-92,21,-76,-43,7,81,118,65,-18,-117,-13,-117,44,32,40,65,-82,-59,-30,-36,98,7,95,63,88,-94,28,115,46,-4,-44,-78,-111,103,85,62,91}, 77), com.pp.gossiphub.Guard.d(new byte[]{14,12,-21,-49,-32,-100,-111,112,81,46,20,-16,-52,-82,-42,61,96,54,30,-12,-41,-67,-113,96,5}, 68))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-86,-115,111,1,117,86,-20,-103,-69,-112,59,84,61,30,-9,-61,-85,-99,96,74,51,25,-25,-50,-88,-111,108,66,33,10}, 160)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,18,86,115,95,-13,-108,-18,-112,41,22,45,74,-76,-54,-18,-9,103,0,123,4,-91,-112,97,-128,-39,11,93,122,85,-6,-97,-25,-105,48,60,52,85,-70,-47,-10,-48,110,11,83,11,-84,-106,104,-121,32,50,36,68,-113,-63,-26,-17,-98,58,61,59,92,-77}, 89), com.pp.gossiphub.Guard.d(new byte[]{80,86,49,25,-74,-6,-78,-107,123,82,57,14,-30,-115,-113,-124,103,68,61,9,-17,-47,-67}, 26))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{121,51,27,-4,-38,-13,-65,126,84,42,84,-83,-7,-91,-122,96,69,46,18,-32,-64,-29,-93,98,67,90,45,14,-68,-109,-101,-107,116,23,17,20,-7,-42,-95,-47,69,65,34,2,-17,-64,-81,-115,40,-59,-58,-57,-92,-19,-83,-63,76,112,89,52,18,-78,-80,-104,-120,103,12,117,36,-61,-110,-99,-72,95,14,12,8,-26,-61,-89,-56,113}, 56) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-96,-65,92,93,94,59,26,27,13,-2,-38,-79,-44}, 128) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{114,-45,-45,-93,-99,112,87,113,57,-53,-108,-19}, 120) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,79,25,-66,-119,-74,-45,29,83,116,89,-16,-120,-61,-115,42,52,-16,-55}, 40), com.pp.gossiphub.Guard.d(new byte[]{1,60,29,-14,-55,-75,-114,35,24}, 64)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,15,45,74,-76,-54,-17,-59,103,0,123,4,-91,-91,-95,-58,-57,-66,93,122,73,-6,-97,-51,77,-74,85,114,75,-14,-105,-59,-113,41,32,44,77,-70,-55,-18,-40,102,2,91,-61,42,-63,-25,-8,94,125,26,122,26,-65,-121,-73,-48,56,84,117,76,-15,-106,-56,-114,43,20,-30,-32}, 112), com.pp.gossiphub.Guard.d(new byte[]{45,-19,-47,-81,-122,97,3,14,14,-29,-12,-124,-3,-67,120,78,48,14,-14,-106,-3,-59,51,118,52,6,-26,-51,-88,-52,68,68,37,17,-82,-84}, 105)) +
                com.pp.gossiphub.Guard.d(new byte[]{-34,-50,-83,-58,59,106,9,88,-37,-2,-123,-44,101}, 159) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-100,-5,24,-103,-102,119,86,-41,-63,-70,-98,117,16}, 188) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-76,-103,-103,109,83,58,29,-73,-1,-111,-50,51}, 190) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,54,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-61,58,67,100,104,-32,-71,-106,-67,-37,22,90,127,103,55,-42,-13,-58,115,20,70,16,-87,-88,-83,-54,2,74,111,119,39,-58,-29,-15,99,4,113,0,88,-97,-35,-6,-45}, 117), com.pp.gossiphub.Guard.d(new byte[]{17,19,-4,-43,-84,-116,55,119,54,23,-4,-57,-65,-124}, 93))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-68,-51,-22,-4,106,15,78,7,-96,-84,-92,-59,29,-127,32,121,70,-3,-102,-11,-102,62,53,55,80,-65,-44,-11,-38,113,23,66,14,-85,-124,107,-118,47,17,39,65,-102,-60,-28,-27,97,6,36,62,90,-101}, 208), com.pp.gossiphub.Guard.d(new byte[]{121,32,15,-23,-61,-95,-60,108,87,53,64,28,-14,-40,-67,-107,118,64,118}, 42))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{112,14,47,43}, 34));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-35,-14,-101,-86,74}, 115));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-64,106,15,119,7,-96,-65,-92,-59,60,65,102,111,30,-69,-124,-69,-36,55,88,112,116,-11,-110,-22}, 45), com.pp.gossiphub.Guard.d(new byte[]{60,-6,-48,-66,-124,116,74,42,77,-54,-50,-85,-99,125,85,35,22}, 117))));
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
                com.pp.gossiphub.Guard.d(new byte[]{109,41,29,-23,-50,-7,-75,114,88,32}, 62), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,10,32,120,115,-3,-102,-23,-102,62,51,55,80,-118,-44,-11,-51,113,22,77,-50,-19,-118,-27,-118,46,47,39,64,-83,-60,-28,-29}, 99), com.pp.gossiphub.Guard.d(new byte[]{-43,-34,-66,-111,123,14,0,9,-27,-33}, 147)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,109,5,-93,-82,-94,-57,50,127,25,86,28,-67,-91,-71,-34,40,86,115,118,51,-46,-9,-34,111,9,74,12,-83,-126,-87,-49,6,-122,37,66,-81,-62,-25,-56,-97,57,48,60,93,-67,25,-72,-47,47,85,115,108,-14,-106,-41,-113,40,54,44,76,-115}, 136), com.pp.gossiphub.Guard.d(new byte[]{33,-22,-54,-91,-105,107,79,39,127,51,-8,-46,-82,-38,86,126,17}, 103))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{14,27,-7,-61,-21,-91,71}, 79), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{49,-12,-39,-74,-46,58,16,2,11,-29,-39}, 118), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,118,27,-67,-76,-72,-47,38,85,114,76,-14,-105,-3,-113,40,18,44,77,-125,9,-88,-63,40,69,99,104,-30,-121,-31,127,-100,29,40,-5,26,-65,-73,-73,-48,18,-108,51,84,-122,-48,-24,-23,109,10,101,10,-81,-73,-89,-64,58,-124,35,68,-108,-64,-104,-39,-99,58,19,58,95,-90,24,-74,-45,18,83,116,89,-16,-119,-4,-115,42,62,-22,9,-82,-78,-90,-61,52,67,100,95,32,-1,-104,-11,-100,60,61,57,94,-112}, 158), com.pp.gossiphub.Guard.d(new byte[]{-106,-105,97,85,43,4,-9,-65,-13,-78,-104,126,26,-69,-8,3,-106,-110,-107,126,87,113,62,-32,-38,-19,-68,126,88,42,0,-26,-43,-96,-128}, 198))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{127,24,91,28,-67,-112,-71,-34,63,86,115,75,51,-46,-9,-40,111,8,114,12,-83,-80,-87,-49,0,-122,37,66,-69,-62,-25,-52,95,126,27,119,27,-68,-122,-72,-47,12,85,114,77,-14,-105,-32,79,110,11,95,-53,-22,-113,-33,-121,32,27,36,69,-123,-63,-26,-2,94,125,26,125,26,-66,-65,-73,-48,3,84,117,86,-15,-105,-56,78,109,10,97,10,-81,-106,-89,-64,53,68,101,78,-31,-121,-72,-66,-37,52,91,127,93,56,-41,-16,-30,116,20,85,17,-74,-127,-82,-53,19,75,108,86,40,-57,-32,-43,100,5,124,1,-90,-73,30,-67,-38,14,90,127,72,-9,-112,-15,-108,52,53,-15,16,-87,-105,-83,-54,57,74,110,111,39,-58,-29,-42,99,4,127,0,89,-103,-35,-6,-61,122,30,95,23,-80,-99,-76,-44,31,81,118,87,46,-51,-22,-2,106,15,119,7,-96,-115,-92,-60,5,-127,32,121,107,-3,-101,-37,90,121,30,82,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-34,-118,46,37,39,64,-102,-60,-27,-35,97,6,18,62,90,-101,-37,-4,-26,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92,17}, 159),
                com.pp.gossiphub.Guard.d(new byte[]{10,12,-14,-48,-38,-67,-119,60,90,54,21,-72,-47,-77,-108,96,70,32,20,-29,-113,-24,-51,107,94,35,13,-19,-121,-92,-128,104,76,53,79,-96,-35,-53,-92,-36,122,26,41,20,-10,-40,-11,-101,97,18,48,19,-5,-57,-69,-115,127,79,105,17,-24,-45,-73,-60,111,75,34,5,17,-19,-40,-4,-112,127,64,120,3,-7,-107,-95,-99,126,94,51,4,-82,-31,-83,-98,100,74,32,71,-96,-123,-106,-106,108,1,34,42,10,-23,-45,-75,-119,35}, 67)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-18,96,57,40,61,90,-77,-38,-1,-57,-73,86,115,97,-13,-108,-18,-112,41,6,45,75,-118,-54,-17,-64,-89,-114,-89,-81,98,81,41,64,80,-66,-13,-67,-100,123,93,120,88,-74,-25,-69,-112,121,84,36,70}, 35), com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-117,49,126,32,25,-83,78,75,72,41,97,41,21,-15,-59,-83,-106,33,97,74,42,18,-68,-16,-65,-128}, 180))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,5,127,25,80,28,-67,-107,-71,-34,41,86,115,85,-13,-108,-1,-112,41,17,45,74,-93,10,-87,-50,18,70,99,76,-29,-123,-52,-128,-39,1,93,122,69,-6,-97,-51,-105,49,56,52,85,-115,17,120,47,-52,-63,-83,-120,97,68,39,9,-29,-36,-15,-41,43}, 66), com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-120,113,69,32,22,-95,-31,-37,-77,-108,114,27,114,57,-38,-37,-73,-106,127,94,61,31,-11,-42,-5,-39,37}, 168))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,72,-9,-112,-22,-108,53,19,49,86,-80,-50,-21,-62,-85,74,111,125,-25,-127,-50,-124,37,3,-31,-49,-33,-2,-101,-18,-101,60,7,56,81,-111,-43,-14,-53,114,22,87,15,-88,-123,-84,-52,7,73,110,95,38,-59,-30,-59,98,7,127,63,88,-75}, 186), com.pp.gossiphub.Guard.d(new byte[]{-3,-85,-119,105,78,39,73,-60,-50,-91,-128,106,80,39,65,-53,-6,-57}, 175))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-123,-115,97,66,54,8,-18,-8,-98,-118,-99,105,84,48,22,-16,-111,-11,-37,51,-46,-9,-36,111,9,64,12,-83,-123,-87,-50,57,70,99,76,35,-62,-25,-53,-97,56,2,60,93,-113,-39,-1,-6,118,19,108,-45,-14,-105,-49,-113,41,44,44,77,-72,9,96,53,-23,-54,-80,-54}, 167), com.pp.gossiphub.Guard.d(new byte[]{95,81,47,86,-78,-9,-69,-105,112,68,38,0,-22,-116,-100,-117,123,70,46,8,-30,-125,-29,-51,33,97,92,61,18,-23,-43,-82,-39,90,86,56,85,-68,-31,-67,-98,100,6}, 25))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-75,-46,50,82,118,119,-17,-120,-46,-116,45,20,-23,8,-95,-77,-91,-61,14,66,103,82,31,-72,-126,-68,-36,5,89,126,73,-10,-109,-28,92,114,23,86,15,-88,-123,-84,-51,13,73,110,79,-26,-125,-4,-125,37,44,32,121,97,-3,-102,-23,90,121,30,66,22,-77,-124,-77,-43,22,80,105,125,45,-52,-19,-58,105,15,74,6,-93,-117,-93,-60,63,64,25,118,-35,-4,-99,-4,-103,63,48,54,83,-126,-45,-12,-49,112,9,124,13,-85,-84,106,57,-28,-58,-65,-59,67,66,47,4,-13,-65,94,123,68,-5,-100,-25,-104,49,49,53,82,-69,31,-79,-42,9,78,107,101,-21,-116,-42,72,103,0,86,-60,-29,-124,-32,-128,-39,33,93,122,86,-6,-97,-26,-105,48,50,52,85,-86,30,-80,-55,11,77,107,102,-22,-113,-25,-121,32,27,36,69,-93,1,-96,-7,-8,125,26,92,26,-65,-103,-73,-48,42,-108,51,84,-95,-48,-23,-47,109,10,115,10,-82,-81,-89,-64,26,-124,35,68,-108,-64,-103,-18,-99,59,58,58,95,-80,13}, 85),
                com.pp.gossiphub.Guard.d(new byte[]{1,1,-90,-57,-91,-115,34,81,37,45,13,-12,-49,-81,-119,57,89,49,2,-16,-58,-13,-79,125,85,46,28,-83,-24,-86,-98,104,7,21,3,-20,-54,-80,-106,96,76,83,114,93,-18,-34,-87,-100,108,23,6,25,-11,-54,-14,-74,113,66,43,30,-84,-54,-65,-99,103,10,42,10,-29,-54,-84,-63,43,63,127,57,92,-46,-2,-7,-45,55,114,48,2,-6,-47,-76,-48,70,106,109,4,-18,-40,-84,-46}, 72)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,55,91,124,70,-8,-111,-61,-107,51,62,50,87,-88,15,-82,-53,32,75,109,100,-24,-127,-23,-123,34,29,34,71,-88,63,17,125,-100,61,18,57,94,-77,-42,-14,-11,115,20,121,-48,-17,-120,-20,-116,45,21,41,78,-86,-58,-29,-38,99,4,70,0,89,-90,29,-68,-35,28,89,126,112,-10,-109,-11,-109,52,14}, 94), com.pp.gossiphub.Guard.d(new byte[]{115,61,11,-78,-13,-79,-127,46,2,108,45,-8,-52,-69,-113,38,97,33,21,-21,-62,-91,-1,-73,89}, 53))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-48,103,1,72,4,-91,-116,-95,-58,-63,126,27,108,27,-67,-76,-72,-47,9,-107,52,85,-86,-47,-9,-24,110,11,97,-53,-22,-113,-28,-121,33,40,36,69,-83,-63,-26,-31,-98,59,41,59,92,-97,-40,-15,-36,-75,84,117,97,49,-48,-23,-34,109,10,116,10,-81,-112,-89,-63,8,68,101,125,-31,-121,-76,-66,-37,44,-101,-14,-85,119,88,34,92}, 42), com.pp.gossiphub.Guard.d(new byte[]{-61,-62,-81,-97,120,11,25,8,-2,-62,-26,-89,101,64,41,20,-16,-65,-104,-3,-82,126,73,45,23,-27,-45,-11,-36,65,93,62,4,-90}, 144))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-101,60,44,56,80,-119,-43,-13,-12,114,23,120,-64,-18,-117,-2,-117,45,46,40,65,-85,-59,-29,-28,98,7,114,-1,30,-69,-112,-69,-36,39,88,113,113,-11,-110,-7,-110,55,14,47,72,-75,12,-85,-52,28,72,97,86,-27,-126,-3,-126,39,16,-97,62,91,-102,-37,-4,-18,120,16,81,-43,-12,-107,-22,-111,55,40,46,75,-95,11,-86,-49,41,71,97,98,-28,-123,-35,-127,38,33,-98,61,90,-73,-38,-2,-11,119,16,122,20,-75,-116,-79,-42,26,78,107,106,-21,-116,-29,72,103,0,117,4,-91,-100,-95,-58,-23,126,26,93,27,-68,-111,120,-107,22,33,-12,19,-76,-85,-80,-55,48,77,106,108,-22,-113,-6,-121,33,34,-28,3,-91,-122,96,-65,-40,2,92,124,119,-7,-98,-8,-106,51,10,51,84,-69,-48,-24,-23,-83,76,109,108,-23,-114,-48,-122,34,35,35,68,-79,0,-33,-8,-8,124,29,118,25,-66,-113,-74,-46,25,83,116,84,-16,-119,-16,-115,43,52,-22,9,-82,-116,-90,-61,59,67,100,81,-32,-72,-71,125,-100,61,21,57,95,-112,-42,-13,-48,115,21,86,-48,-17,-120,-25,-116,45,20,41,78,-73,-58,-29,-56,99,5,70,0,89,-74,7}, 123),
                com.pp.gossiphub.Guard.d(new byte[]{26,6,-26,-42,-74,-116,108,86,97,7,30,-13,-40,-4,-120,123,79,61,87,-16,-36,-72,-106,97,17,50,10,-24,-62,-66,-114,42,101,45,17,-29,-55,-28,-95,123,81,33,44,13,-67,-109,-5,-72,118,87,36,2,-75,86,83,102,49,66,42,29,-7,-61,-71,-113,41,65,41,70,-76,-124,-73,-125,113,0,94,48,4,-24,-46,-73,-100,34}, 73)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-5,-106,50,57,51,84,-66,-48,-23,-48,109,10,94,10,-81,-82,-89,-64,47,-124,35,68,-87,-64,-103,-31,-99,58,19}, 25), com.pp.gossiphub.Guard.d(new byte[]{-112,-112,115,68,59,29,-84,-8,-85,-97,109}, 210))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,91,-22,-113,-9,-121,32,29,36,68,-113,-63,-26,-64,-98,58,55,59,92,-87,24,-73,-48,0,84,117,66,-15,-105,-50,-114,43,4}, 173), com.pp.gossiphub.Guard.d(new byte[]{4,16,-25,-57,-67,-125,117,15,29,12,-6,-50}, 86))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,77,-32,-72,-77,-67,-38,52,90,127,84,-9,-112,-20,-108,53,12,49,86,-65,-50,-22,-21,107,12,121,-56,-25,-128,-19,-124,37,29,33,71,96,-2,-101,-14}, 163), com.pp.gossiphub.Guard.d(new byte[]{-63,-57,-80,-58,113,75,99,55,-14,-59}, 137))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-50,-22,-53,-91,-118,-18,-92,102,83,43,7,-21,-126,-122,-113,-116,109,84,44,91,-46,-40,-86,-107,121,71,116,88,-78,-2,-96,-118,96,13,28,10,-28,-52,-92,-64,38,-59,-30,-7,98,7,126,63,88,-73,-36,-3,-56,121,31,80,-42,-11,-110,-60,-110,54,55,47,72,-93,-52,-20,-19,105,14,119,-58,-27,-126,-48,-126,39,10,95,120,77,60,107,10,89,120,17,100,21,-77,-72,-78,-41,7,79,105,102,44,-53,-20,-13,104,1,116,5,-93,-92,98,-127,38,25,94,123,68,-5,-100,-11,-104,48,49,53,81,-73,56}, 46) +
                com.pp.gossiphub.Guard.d(new byte[]{-114,42,4,-27,-54,-23,-114,-21,-122,35,26,35,68,-83,-64,-103,-20,93,124,29,76,25,-65,-74,-74,-45,38,83,117,118,48,8,29,20,-30,-56,-22,-88,100,75,97,69,100,5,88,1,-90,-95,-34,-5,-42,123,29,88,24,-79,-98,117,89,-83,-110,49,86,-82,-50,-22,-31,107,12,121,8,-95,-116,-91,-62,34,66,103,94,31,-72,-76,-68,-35,50,-103,56,81,-77,-43,-13,-12,114,23,69,15,-87,-86,108,46,-28,-52,-70,-128,127,5,107,67,-63,-50,-87,-79,-115,61,19,123,41,-4,-54,-95,-109,53,119,60,27,-1,-112,-32,-50,74,73,38,25,-87,72,97,74,-27,-125,-60,-126,39,59,95,121,122,60,-37,-4,-47,120,17,105,21,-77,-84,-78,-42,23,-113,-113,-99,124,71,51,73,104,1,106,5,-94,-99,98,45,-17,-4,-43,-3,-86,122,86,44,29,-73,86,115,82,-13,-108,-18,-112,41,6,45,73,-81,32}, 110) +
                com.pp.gossiphub.Guard.d(new byte[]{108,12,99,-57,40,0,21,0,-10,-43,-89,-63,67,112,87,51,91,-69,90,127,94,-9,-112,-22,-108,52,45,49,87,-120,14,-83,-54,36,74,110,111,-25,-128,-48,-124,36,41,33,70,87,-2,-102,-41,91,122,31,87,23,-80,-101,-76,-43,44,81,118,102,-18,-117,-28,-117,45,36,40,65,-103,5,108,-125,36,14,32,120,121,-3,-102,-11,-102,63,16,-9,-57,37,4,99,66,-72,-112,47,72,-85,-52,-19,-43,105,14,117,6,-94,-93,99,-126,39,53,95,120,67,-4,-99,-30,-103,63,58,54,83,-117,-45,-12,-33,112,9,112,13,-86,-101,106,-119,46,34,38,67,-76,-61,-27,-20,96,57,31,61,90,-91,-38,-1,-56,-73,86,115,76,-13,-108,-17,-112,41,30,45,75,-122,-54,-17,-59,-89,70,99,113,-29,-124,-15,-128,-39,44,93,123,124,-6,-97,-33,87,-67,-124,-28,-61,34,1,112,-113,40,56,44,76,-107,-55,-17,-32,102,3,108,-61,-30,-121,-45,127,-98,59,16,59,93,-110,-40,-15,-58,117,19,94,18,-73,-111,-81,-55,10,76,109,90,41,-56,-31,-13,101,3,92,2,-90,-89,-33,-8,-43,-68,-112,-17,-55,40,23,-74,-45,62,83,116,79,-16,-119,-30,-115,43,44,42,79,-96,6,76}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{66,102,74,-47,62,26,29,50,-70,-8,-83,-125,121,21,4,31,-13,-56,-9,-49,-18,-117,-42,-117,44,23,40,65,-84,-59,-30,-47,98,6,71,-1,-42,-3,-102,-29,-102,63,20,55,81,-108,-44,-11,-18,-79,-15,-122,-50,66,98,107,-118,47,17,39,64,-73,-60,-28,-27,-88,-128,95,120,104,-4,-99,-28,-103,62,15,54,82,-103,-45,-12,-18,112,9,96,13,-86,-107,-86,-49,56,71,97,98,-28,-123,-14,65,96,57,59,61,90,-85,-38,-2,-11,119,16,116,20,-75,-116,-79,-42,63,-114,45,74,-83,-54,-18,-17,103,0,83,4,-92,-91,97,-128,-39,27,93,122,100,-6,-98,-45,87,118,19,82,19,-76,-74,-80,-55,17,77,107,108,-22,-113,-26,71,102,3,104,3,-92,-97,-96,-7,-42,125,26,101,26,-65,-108,-73,-47,18,-108,51,84,-126,16,-81,-56,53,76,109,84,-23,-114,-9,-122,34,41,35,68,-84,0,-33,-8,-24,124,29,106,25,-66,-101,-74,-46,19,-110}, 162),
                com.pp.gossiphub.Guard.d(new byte[]{11,119,88,-61,-41,-91,-44,52,126,48,5,-31,-51,-91,-52,76,69,58,27,-18,-42,-27,-84,98,80,35,15,13,-66,-106,-4,-76,106,92,54,87,-58,-44,-70,-106,126,22,112,27,-31,-115,-65,-125,101,94,104,19,-18,-64,-28,-116,116,68,50,51,31,-28,-110,-47}, 58) +
                com.pp.gossiphub.Guard.d(new byte[]{90,-87,-122,-118,-108,102,76,97,2,10,-4,-33,-80,-98,58,20,102,87,-79,-26,-83,-99,113,17,17,3,-30,-118,-20,-58,52,9,56,14,-27,-50,-28,-90,108,68,50,56,7,-67,-109,-5,-71,118,81,57,5,-75,-101,-13,-95,116,66,57,11,-83,-17,-92,-125,103,8,104,70,-62,-63,-82,-111,33,13,1,126,60,-20,-53,-74,-128,56,88,36,85,-40,-36,-79,-102,48,121,47,1,-7,-50,-28,-29}, 104) +
                com.pp.gossiphub.Guard.d(new byte[]{-70,-122,-25,-63,86,65,49,20,-28,-128,-4,-79,-108,114,28,122,27,-9,-40,-91,-127,103,19,55,7,-11,-35,-73,-51,111,94,57,29,-25,-54,-93,-105,36,76,48,5,-27,-19,-98,-83,-99,98,85,44,12,-73,-98,-80,-38,116,28,113,91,-66,-98,-3,-36,59,5,26,13,-11,-48,-96,-51,35,4,97,2,16,-15,-50,-88,-120,58,91,55,22,-28,-47,-12,-112,125,88,62,79,-22,-33,-93,-101,121,9,60,8,-90,-114,-15,-45,50,0,74}, 137) +
                com.pp.gossiphub.Guard.d(new byte[]{4,97,78,-39,-51,-69,-54,46,105,14,70,-60,-47,-73,-115,33,112,83,63,4,-69,-101,-14,-115,109,69,56,6,-76,-44,-96,-108,117,65,110,44,-59,-117,-123,-89,33,7,50,10,-92,-64,-80,-128,102,107,30,123,92,-24,-33,-85,-114,114,22,54,1,-32,-58,-66,-99,106,92,109,3,-7,-50,-84,-102,116,6,36,17,-9,-51,-84,-127,-117,119,94,61,23,-10,-64,-7}, 48)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{90,81,102,53,118,50,17,-6}, 184));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-68,-60,-28,-23,97,6,17}, 199), com.pp.gossiphub.Guard.d(new byte[]{-48,-40,-69,-112}, 152)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,78,24,-80,-79,-75,-46,61,82,119,72}, 155), com.pp.gossiphub.Guard.d(new byte[]{109,40,5,-30,-43}, 42)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-42,109,11,76,10,-81,-73,-89,-64,58,68,101,96,-31,-122,-121}, 48), com.pp.gossiphub.Guard.d(new byte[]{-11,-96,-112,119,75,47,7,12}, 166)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-74,-99}, 212).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{65,79,46,34,-16,-38,-76,-98}, 32), com.pp.gossiphub.Guard.d(new byte[]{119,95}, 18)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{10,-11,-44,-49,-83,-57,51,20,46,87,-11,-46,-7}, 98) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-9,-77,-105,115}, 187), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{49,11,-29,-60,-94,-76,126,76,36,2,-31,-41,-91,-114}, 80), com.pp.gossiphub.Guard.d(new byte[]{123,70,37,0,-4,-108,-30,-61,127,4,36,13,-88,-28,-87,-123,96,73,44,15,17,-5,-60,-23,-49}, 19));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{24,-9,-41,-80,-127,112,86,30,2,16,-22}, 104))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-33,-94,-127,100,64,104,94,-65,-37,-32,-128,105,4,8,5,-23,-60,-83,-120,107,77,39,24,-75,-85}, 183);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{90,37,4,-1,-35,-9,-61,36,94,103,5,-30,-119}, 50) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-18,-68,-108,114,81,39,21,-2,-110,-112,-108,98,71,35}, 186), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{9,-24,-53,-81,-125,97,123,36,3,-20,-59,-52}, 106), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-8,-47,-82,-113,114,74,49,25,-27,-44,-70,-122}, 159), com.pp.gossiphub.Guard.d(new byte[]{-16,-71,-122,103,90,34,81,-40,-50,-68,-113,99,89}, 183), com.pp.gossiphub.Guard.d(new byte[]{-62,-81,-78,-48,112,89,41,29,-4,-33,-74,-101,112,71,125,21,-2,-61,-68,-121,125,68,42,24,-21,-57,-75}, 161),
                    com.pp.gossiphub.Guard.d(new byte[]{18,5,13,-24,-40,-4,-72,117,80,54,87,-44,-38,-69,-128,102,17,-78,-17,44,-115,-119,-123,111,91,47,30,-90,71,68,65,34,98,47,54,16,-18,-100,57,122,-69,24,16,19,-8,-57,-13,16,-111,-110,111,34,-24,-38,-82,-122,41,-54,-57,-60,-91,-27,-118,-62,64,85,75,49,93,-52,-41,-69,-128}, 65), com.pp.gossiphub.Guard.d(new byte[]{-126,-96,65,121}, 208), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-69,-110,-23,-84,98,69,101,86,-77,-112,-9}, 139)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-64,-66,-109,100,75,57,4,-30,-34}, 178), com.pp.gossiphub.Guard.d(new byte[]{101,57,22,-1,-42,-90,-47,88,70,58}, 55), com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-77,-45,110,84,57,18,-3,-61,-8,-99,125,71}, 160),
                    com.pp.gossiphub.Guard.d(new byte[]{117,58,29,-3,-63,-15,18,-113,-116,109,62,-28,-55,-94,-115,115,85,101,-122,3,0,-31,-77,-117,127,90,57,91,-40,-64,-88,-106,101,70,116,-111,18,19,-16,-82,123,89,35,70,-52,-64,-70,-126}, 54), com.pp.gossiphub.Guard.d(new byte[]{-61,-1,-128,-70}, 145), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{20,116,66,-59,-59,-36,-2,-49,44,9,108}, 36)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{46,4,-22,-59,-70,-117,117,83,44,23,-26,-48}, 77), com.pp.gossiphub.Guard.d(new byte[]{98,40,62,17,-18,-100,-104,-120,108,81,36,19,-25}, 33), com.pp.gossiphub.Guard.d(new byte[]{61,18,-15,-107,-120,-104,97,112,55,24,-3,-35,-75,-33,83,71,47,2,-1,-24,-72,-100,97,84,35,23}, 94),
                    com.pp.gossiphub.Guard.d(new byte[]{36,-15,-41,-83,-63,67,112,87,51,15,-69,88,89,90,55,112,32,17,-1,-110,-99,-97,108,69,109,-114,11,8,-23,-86,104,73,54,16,-93,64,65,66,-33,82,88,42,30,-10,-103,-102,-114,102,84,39,0}, 101), com.pp.gossiphub.Guard.d(new byte[]{-127,-67,94,100}, 211), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{11,109,89,-36,-46,-75,-43,38,3,96,71}, 59)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{94,46,2,-22,-51,-73,-102,127,91,49,1}, 61), com.pp.gossiphub.Guard.d(new byte[]{-39,-53,-95,-121,98,90,116,62,-5,-33,-75,-99,46,121,53,8,-27,-58,-90}, 154), com.pp.gossiphub.Guard.d(new byte[]{-30,-49,-46,-16,-112,101,72,46,28,-22,-50,-94,-108,115,29,49,3,-23,-33,-70,-126,97,66,36,12,-6}, 129),
                    com.pp.gossiphub.Guard.d(new byte[]{-49,-40,-72,-124,42,106,39,14,-24,-42,-28,1,-126,-125,96,24,27,-16,-49,-5,24,-103,-102,119,37,-32,-58,-76,-105,49,-46,-49,-52,-83,-32,-82,-100,108,68,103,36,-4,-44,-94,-111,114}, 142), com.pp.gossiphub.Guard.d(new byte[]{7,59,-36,-26}, 85), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{1,103,79,-54,-56,-81,-53,56,25,122,81}, 49)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-75,-115,109,72,32,13}, 197), com.pp.gossiphub.Guard.d(new byte[]{-44,-54,-84,-63,74,126,83}, 132), com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-31,-39,-95,-64,103,77,38}, 21),
                    com.pp.gossiphub.Guard.d(new byte[]{104,61,19,-23,-123,-121,-116,107,79,51,127,-100,29,30,-5,-72,118,87,36,2,-16,-58,-96,-46,-13,-80,-19,78,-34,-40,-86,-115,108,8,5,31,-11,-59,-80,-111,33,-62,-65,-4,93,-35,-50,-82,-106,53,99,55,5}, 41), com.pp.gossiphub.Guard.d(new byte[]{18,16,49,-55}, 64), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-104,-2,-58,65,65,32,66,-77,-112,-115,-24}, 168)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{46,27,-23,-64,-87,-117,96,76,53,15}, 74), com.pp.gossiphub.Guard.d(new byte[]{-26,-77,-127,-104,113,83,124,63,-11,-50,-74}, 162), com.pp.gossiphub.Guard.d(new byte[]{29,-14,-47,-11,-99,120,85,50,88,-15,-58,-78,-107,126,94,43,1,-6,-62}, 126),
                    com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-113,107,87,99,-128,1,2,-97,-103,-104,113,72,122,-101,24,21,-10,-90,96,82,63,24,-2,-50,-18,15,-116,-119,106,58,-4,-58,-95,-128,36,97,59,17,-31,-20,-51,-3,30,-101,-104,121,57,-30,-62,-70,-39,71,83,33}, 168), com.pp.gossiphub.Guard.d(new byte[]{38,-36,-3,-123}, 116), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{35,11,113,52,-22,-51,-19,-34,59,24,127}, 19)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-26,-47,-71,-117,101,67,39,14}, 145), com.pp.gossiphub.Guard.d(new byte[]{-43,-64,-74,-70,-106,114,80,63,64,-43,-39,-92,-126,53,103,39,19,-1,-44}, 130), com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-8,-42,-77,-40,116,77,62,92,-26,-36,-68}, 29),
                    com.pp.gossiphub.Guard.d(new byte[]{82,95,38,0,-2,-116,41,106,-85,8,0,3,-24,-41,-29,0,-127,-126,31,27,19,-7,-55,-67,-128,56,-43,-42,-41,-76,-28,-77,-121,117,15,12,20,-4,-54,-71,-102,40,-59,-58,-57,-92,-30,-73,-107,111,50,106,60,12}, 17), com.pp.gossiphub.Guard.d(new byte[]{56,-58,-25,-109}, 106), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{109,69,-69,-2,-68,-101,55,4,101,70,-91}, 93)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{69,55,5,-7,-37,-96,-119,-110}, 38), com.pp.gossiphub.Guard.d(new byte[]{127,41,27,-29,-63,-9,-73,124,89}, 60), com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,96,71,40,1,-83,-63,-77,-127,-123,103,19,61,18,-9}, 139),
                    com.pp.gossiphub.Guard.d(new byte[]{-43,-38,-67,-99,97,17,-78,-17,44,-115,-115,-122,103,70,104,37,-23,-54,-73,-105,34,-61,-64,-3,94,-38,-39,-74,-119,57,-38,-41,-44,-75,-25,-89,-109,118,85,111,44,-12,-36,-86,-103,122,8,-91,-26,39,-124,-126,-105,117,79,18,10,28,-20}, 150), com.pp.gossiphub.Guard.d(new byte[]{-34,-28,-123,-67}, 140), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-121,-17,-43,80,86,49,81,-94,-97,-4,-37}, 183)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{86,32,10,-28,-41,-88,-114,-103,108,82,47,15}, 38), com.pp.gossiphub.Guard.d(new byte[]{-128,-118,96,74,57,2,-28,-119,-114,-107,105,86,48,67,-60,-64,-84,-77}, 208), com.pp.gossiphub.Guard.d(new byte[]{93,50,17,-75,-54,-68,-106,112,67,60,26,-67,-44,-93,-97,124,90,99,10,-22,-58,-91,-58,99,65}, 62),
                    com.pp.gossiphub.Guard.d(new byte[]{15,4,-29,-57,-69,-57,-28,-91,-26,67,-57,-49,-91,-83,-103,100,28,25,21,-10,-53,-93,-42,-9,-76,-15,82,-42,-43,-94,-99,45,-50,-53,-56,-87,-5,-77,-121,98,65,99,32,-8,-48,-34,-83,-114,60,-39,-38,-37,-72,-10,-93,-127,123,30,6,16,-32}, 76), com.pp.gossiphub.Guard.d(new byte[]{21,41,-54,-16}, 71), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{87,-65,-123,-128,-122,97,1,114,111,76,-85}, 103)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-88,-114,111,89,59,2,-25,-63,-83,-107,103,83}, 204), com.pp.gossiphub.Guard.d(new byte[]{58,-8,-39,-85,-38,74,93,54,86,-47,-35,-91,-105,99}, 126), com.pp.gossiphub.Guard.d(new byte[]{113,94,61,65,-22,-56,-87,-101,36,90,45,6,-88,-63,-83,-107,103,83,110,59,25}, 18),
                    com.pp.gossiphub.Guard.d(new byte[]{-1,-76,-109,119,75,119,-108,21,22,-13,-67,105,73,40,11,-29,-116,-119,-123,102,91,51,70,103,36,97,-62,70,69,82,45,93,126,59,120,-39,75,67,55,18,-15,-109,-112,-120,96,78,61,30,-84,73,74,75,40,102,51,17,-21,-114,-106,-128,112}, 188), com.pp.gossiphub.Guard.d(new byte[]{-49,-13,-108,-82}, 157), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{18,120,64,59,-5,-34,-4,-55,42,11,110}, 34)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{22,-5,-34,-4,-100,117,93,41,8,-21,-54,-89,-116,123,9,33,10,-9,-48,-85,-111,104,126,76,63,19,-23}, 117);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{71,59,16,-7,-44,-92,-121,103,89}, 53).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-51,-94,-127,37,88,38,11,-20,-61,-79,-54,107,75,53}, 174);
        if (com.pp.gossiphub.Guard.d(new byte[]{30,-12,-38,-75,-118,123,69,35,28,-25,-42,-96}, 125).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,93,79,52,43,-22,-57,-96,-122,96,8,6,12,-30,-51,-78,-93,-115,107,84,47,30,-24}, 147);
        if (com.pp.gossiphub.Guard.d(new byte[]{-57,-79,-101,113,84,80,51,20,-14,-34,-88}, 164).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-10,-37,-66,-36,124,73,60,26,-24,-34,-78,-98,104,79,105,5,-9,-35,-77,-106,110,77,86,48,24,-18}, 149);
        if (com.pp.gossiphub.Guard.d(new byte[]{-29,-37,-65,-102,110,67}, 147).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{75,40,11,-85,-44,-86,-116,47,74,94,51}, 40);
        if (com.pp.gossiphub.Guard.d(new byte[]{-4,-59,-73,-110,123,93,54,30,-25,-63}, 152).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-6,-41,-70,-40,114,85,62,23,-65,-44,-67,-113,106,67,37,14,-26,-33,-87}, 153);
        if (com.pp.gossiphub.Guard.d(new byte[]{-96,-105,99,81,59,29,-3,-44}, 215).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-20,-63,-96,-62,106,68,45,70,-26,-33,-88,-54,116,78,50}, 143);
        if (com.pp.gossiphub.Guard.d(new byte[]{74,58,6,-4,-36,-91,-118,111}, 41).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{2,-17,-14,-112,-70,-99,118,95,119,27,-27,-41,-81,-115,61,83,56,29}, 97);
        if (com.pp.gossiphub.Guard.d(new byte[]{-46,-92,-114,-104,107,84,50,29,-24,-42,-85,-125}, 162).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,33,21,-31,-55,-72,-123,101,4,47,26,-24,-43,-79,-54,101,67,45,12,81,-6,-38}, 213);
        if (com.pp.gossiphub.Guard.d(new byte[]{-29,-61,-96,-108,112,71,32,4,22,-24,-40,-82}, 135).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-91,-123,-102,110,19,47,30,-5,-105,-68,-98,96,80,38,93,-10,-42}, 69);
        if (com.pp.gossiphub.Guard.d(new byte[]{-44,-67,-126,99,70,62,5,-19,-39,-88,-122,122}, 179).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{52,25,-8,-102,-66,-105,99,87,42,9,-20,-63,-82,-103,39,79,40,21,-10,-51,-77,-118,96,82,93,49,15}, 87);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{125,86,43,4,-1,-59,-68,-110,96,83,63,29}, 26).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-12,-54,-89,-120,103,85,40,54,10}, 134).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{68,46,4,-21,-48,-95,-109,117,118,77,56,14}, 39).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{-86,-102,126,86,49,11,-18,-53,-81,-123,-115}, 201).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{84,42,12,-21,-63,-46}, 36).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{85,34,14,-23,-62,-94,-113,101,94,38}, 49).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-54,-67,-115,127,81,55,27,-14}, 189).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{-31,-45,-95,-91,-121,124,85,54}, 130).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{75,63,23,-1,-62,-65,-101,114,65,61,2,-28}, 59).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{-93,-125,96,84,48,7,-32,-60,-42,-88,-104,110}, 199).equals(k)) return 9;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{78,34}, 39))) item.put(com.pp.gossiphub.Guard.d(new byte[]{11,-27}, 98), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-64,-86,-126,96,77,37,59}, 165), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-20,-64}, 133), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-17,-47,-88,-122}, 103), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{69,53,16,-7,-48,-73,-118,81,67,45,6,-17}, 53), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-46,-96,-125,-108,127,90,57}, 162), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-61,-70,-116,121,69,63,6,-20}, 176), com.pp.gossiphub.Guard.d(new byte[]{-39,-36,-74,-47,82,64,33,30,-8,-117,40,105,-86,7,7,16,-16,-52,-30,-79,108,126,71}, 148)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-86,-115,116,85,26,9,-20,-58,-92}, 139), com.pp.gossiphub.Guard.d(new byte[]{-55,-11,-106,-84}, 155)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-65,-114,104,100,47,9,-4,-42,-94,-112,112}, 191), com.pp.gossiphub.Guard.d(new byte[]{72,-96,-106,-111,-111,112,18,99,64,-67,-104}, 120)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{-57,-96,-122,88,80,32,22,-16,-53,-82,-114,-96,125,82,56,30}, 170), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-45,-80,-120,99,118,80,58}, 163));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{124,0,9,0,-25,-41}, 24), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{70,118,63,29,-6,-55}, 34), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-2,-118,-24,-88,99,70,48}, 154), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-89,-47,49,127,93,58,9}, 195), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-10,-48,-66,-110,73,64,39,23}, 154), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-2,-40,-74,-118,81,79,40,31}, 146), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{123,83,-82,-35}, 94), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-43,-73,-97,120,94,15,30,-3,-35,-66,-113,122,92,105,10,-22,-57,-94,-114}, 180);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-86,-73,98,75,36,13,-17}, 139), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-77,-80,105,76,33,14,-43,-59,-95,-124,99,75,55,6,-15,-2,-86,-84,-111,115}, 146), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-109,111,83,33}, 169), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{68,56,47,23,-17,-39,-88,-91,120,76}, 33), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,34,79,104,120,-20,-115,-21}, 82), com.pp.gossiphub.Guard.d(new byte[]{16,20,-7,-46,-67,-109}, 92));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,122,7,-96,-101,-92,-59,5,65,102,116,30,-69,-93,-69,-36,39,88,113,113,-11,-110,-3}, 138), com.pp.gossiphub.Guard.d(new byte[]{-12,-66,-112,112,64,58,31,-12}, 184));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-92,-60,86}, 25) + d + com.pp.gossiphub.Guard.d(new byte[]{-21,10,-81,-114,-89,-64,58,68,101,74,33,-64,-103,-14,-99,58,5,58,95,-115,-41,-16,-54}, 203), com.pp.gossiphub.Guard.d(new byte[]{-38,-53,-27,-75}, 56) + d + com.pp.gossiphub.Guard.d(new byte[]{-58,-31}, 162) + h + com.pp.gossiphub.Guard.d(new byte[]{45,68,-17,-57,-89,-108}, 69));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-33,-15,-95}, 36) + h + com.pp.gossiphub.Guard.d(new byte[]{67,98,7,88,63,88,-75,-36,-4,-9,121,30,72,22,-77,-118,115,-110,55,28,47,72,-77,-52,-19,-1,105,14,120}, 99), com.pp.gossiphub.Guard.d(new byte[]{-55,-42,-6,-88}, 43) + h + com.pp.gossiphub.Guard.d(new byte[]{50,89,-12,-46,-80,-127}, 90));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,123,-19,-117,-52,-118,47,0,39,64,-69,11,-93,-60,4,64,24,83,29,-70,-108,-70,-33,38,87,112,96,-12,-108,-33,-111,54,48,46,75,-77,-53,-20,-60,-88,71,96,77,-28,-124,-59,-127,38,24}, 176), com.pp.gossiphub.Guard.d(new byte[]{21,21,-19,-104,-106,-107,97,93,37,23}, 91));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,89,-22,-113,-10,-121,32,34,36,69,-87,-63,-26,-64,-98,59,2,59,92,-98,-40,-15,-40,-75,-100,51,84,-65,-48,-24,-23,109,11,84,10,-81,-106,-89,-64,35,-124,35,68,-73,-64,-104,-39,-99,58,12,-6,25,-66,-97,-74,-46,19,83,116,118,57}, 173), com.pp.gossiphub.Guard.d(new byte[]{19,23,-5,-39,-81,-109,116,93,119,94,-37,-47,-91,-105,99,16,10,22,-3,-59,-71,-113,122,1}, 95));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-64,-78,83,112,124,2,-29,-64,-95,-37,54,93,60,73,-1,-36,-16,-114}, 162), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-121,-18}, 167) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{70,101,2,101,2,-89,-97,-33,-8,-43,-68}, 102) + h + com.pp.gossiphub.Guard.d(new byte[]{-19,12,-83,-78,-87,-50,47,70,98,105,-29,-124,-34,-128,-39,32,-99,60,93,-74,-39,-2,-55,118,19,65,19,-76,-114}, 205), d + com.pp.gossiphub.Guard.d(new byte[]{60,87}, 88) + h + com.pp.gossiphub.Guard.d(new byte[]{44,67,-18,-60,-90,-85}, 68))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-125,34,71,-104,-1,-104,-11,-100,60,55,57,94,-120,-42,-13,-54,-77,82,119,92,-17,-120,-13,-116,45,63,41,78,-72}, 163), h + com.pp.gossiphub.Guard.d(new byte[]{-31,-120,-85,-125,99,80}, 137))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{85,48,17,-50,-43,-94,-113,100,64}, 52))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{94,61,30,-61,-50,-77,-99}, 63))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{70,37,6,-37,-51,-93,-116,101}, 39))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,101,79,21,29,-25,-52,-93,-117}, 144))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-81,-76,120,76,46,21,-29,-42,-84,-68,118,78,43,58,16}, 142))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,36,0,-27,-56,-94,-76,111,81,56}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-40,-65,-112,121,100,54,16,-5,-46,-72,-122,113,64,13,27,-29,-64,-96}, 67))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,125,87,54,22,-17,-24,-92,-112,103,86,38}, 160))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-20,-49,-88,-75,122,77,38,10}, 141))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{118,80,59,18,-8,-58,-79,-84,121,84,41}, 26))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-24,-40,-82,-110,124,80,61,19,-55,-44,-96}, 158))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{84,124,12,40,-45,-25,-122}, 26).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-15,-121,-80,72,119,29,39,-63,-42,-14}, 167).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{65,116,19,48,-56,-20,-123,-89}, 18).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,45,84,116,117,-15,-106,-7,-114,43,4,-21,10,-81,-102,-89,-64,16,68,101,67,46,-64,-103,-47,-99,58,46,58,94,-107,-41,-16,-51,116,21,120,17,-74,-111,-82,-54,19,75,108,87,-24,-127,-10,-123,35,46,34,71,-95}, 87), com.pp.gossiphub.Guard.d(new byte[]{31,14,-7,-38,-95,-120,104,5,40,12,-31,-54,-91,-69,-34,114,78,123,31,-31,-56,-66,-124,112,80}, 76)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-80,-109,114,88,42,10,-46,-53,-86,-121,108,91}, 211), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,63,76,109,84,-23,-114,-64,-122,35,28,35,69,-122,-64,-103,-10,-99,59,54,58,95,-96,23,-74,-45,18,83,116,91,-16,-119,-17,-115,43,44,42,79,-105,7,-90,-61,61,67,101,126,-32,-72,-71,-67,-38,0,90,126,127,45,22,-75,-46,28,82,119,119,47,-50,-21,-5,107,13,78,8,-95,-120,101,-124,37,45,33,70,105,-2,-101,-12,91,122,31,106,23,-80,-96,-76,-43,51}, 79), com.pp.gossiphub.Guard.d(new byte[]{97,37,8,-17,-57,-69,-126,38,80,52,7,-29,-43,-91,-69,-60,61,72,51,19,-22,-104,-80,-105,120,81,115,27,-30,-112,-93,-127,110,71,46,14}, 45))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,78,7,-96,-113,-92,-59,35,65,103,88,30,-69,-93,123,-102,63,43,-9,22,-77,-95,-77,-43,28,80,105,65,-19,-118,-11,-118,47,55,39,64,-69,-60,-27,-48,97,6,40,-2,29,-70,-95,-70,-34,31,87,112,96,52,-45,-12,-56,112,9,84,13,-85,-90,-86,-49,19,71,97,98,42,13,108}, 138), com.pp.gossiphub.Guard.d(new byte[]{45,-27,-55,-88,-127,96,70,32,70,-16,-44,-89,-125,117,69,76,126,91,-68,-40,-69,-115,121,91,57,18,-70,-99,-4}, 110)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-35,-79,-101,107,94,56,52,-4,-52,-70,-108,111,74,42,60,-31,-50,-92,-70}, 177), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-53,-89,-111,97,80,54,62,-10,-6,-52,-82,-107,116,84,6,22,-10,-37,-80}, 167), com.pp.gossiphub.Guard.d(new byte[]{127,67,-68}, 78));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{61,6,-32,-14,-66,-114,123,92,33,21,-29,-63,-101,-107,103,83,51,54,17,-13,-29,-72,-107,125,93}, 80), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-68,-114,122,72,63,31,-43,-53,-67,-114,106,65,27,10,-26}, 208), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{74,34,27,-27,-58,-90,-119,99,121,48,22,-17}, 46), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-31,-49,-89,-128,115,122,97,51,19,-17,-33,-86}, 101), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-59,-72,-75,111,71,53,5,-32,-5,-74,-110,101,65,75,59}, 172), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{7,-24,-63,-87,-110,96,74,34,12,-30,-59,-32,-77,-110,120,94}, 106), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-19,-62,-92,-99,109,73,39,11,-25,-58,-99,-116,101,108,77,60,27,-2}, 109), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-35,-75,-98,120,106,32,22,-2,-44,-73,-99,111,64}, 154), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{6,-30,-56,-83,-115,93,85,37,51,27,-6,-50,-70,-105}, 103), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,101,28,-67,-124,-71,-34,39,86,114,121,-13,-108,-4,-112,41,16,45,74,-69,10,-87,-50,45,70,99,90,-29,-124,-46,-128,-40,1,93,122,69,58,-39,-2,-40,118,19,106,19,-75,-82,-80,-55,38,77,106,84}, 159), com.pp.gossiphub.Guard.d(new byte[]{-122,-100,112,82,35,11,-83,-40,-92,-54,123,77,38,5,-19,-124,-80,-121,115,86,90,44}, 211))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-35,-86,-99}, 114));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-5,-42,-75,-99,113,87,13,22,-15,-62,-85,-98}, 152), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{54,6,-27,-21,-90,-126,117,81,59,11}, 87));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,121,-19,-117,-52,-118,47,6,-25,6,-93,-73,99,-126,39,18,95,120,67,-4,-99,-35,-103,62,15,54,82,-109,-45,-12,-39,112,8,67,13,-86,-109,106,-119,46,33,38,67,-82,-61,-28,-64,96,56,57,61,90,-124,26,-71,-34,47,86,115,90,-13,-107,-36,-112,41,4,45,74,-93,-54,-18,-27,103,0,109,-59}, 176), com.pp.gossiphub.Guard.d(new byte[]{45,-20,-40,-86,-122,102,79,103,64,-91,-56,-86,-127,100,78,76,59,93,-17,-62,-76,-102,125,83,119}, 110))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-17,-106,51,11,51,84,-120,-48,-24,-29,109,10,94,-54,-23,-114,-21,-122,34,41,35,68,-82,-64,-103,-18,-99,59,54,58,95,-67,23,-74,-45,45,83,117,110,-16,-120,-55,-115,42,48,42,78,-113}, 25), com.pp.gossiphub.Guard.d(new byte[]{-124,-113,123,87,115,20,-16,-39,-93,-117,105}, 215))));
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
        } else if (com.pp.gossiphub.Guard.d(new byte[]{76,50,31,-16,-33,-83,-112,126,66}, 62).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{28,-10,-36,-77,-120,121,75,45,30,-27,-48,-90}, 127).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-95,-109,121,111,74,50,17,-14,-44,-68,-118}, 194).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{1,-7,-63,-92,-116,97}, 113).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{66,55,5,-28,-51,-81,-124,-112,105,83}, 38).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-40,-81,-101,105,67,37,5,-20}, 175).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-59,-73,-123,121,91,32,9,18}, 166).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-6,-52,-90,-128,115,76,42,5,-16,-50,-77,-85}, 138).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{5,-27,-6,-50,-82,-103,122,94,48,14,-14,-60}, 97).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,1,50,87,-82,-49,-24,-22,108,13,102,9,-81,-86,-90,-61,52,67,101,102,-32,-71,-114,-67,-38,36,-102,59,120,-75,22,-75,-46,57,82,118,125,-17,-120,-1,-116,44,45,-23,8,-95,-106,-91,-61,4,66,103,65,31,-72,-126}, 117), com.pp.gossiphub.Guard.d(new byte[]{-7,-99,-79,64,112,2,54,-82,79,76,73,42,123,13,38,-62,-4,-28,-73,77,1,16,19,63,-60}, 181))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{23,55,-39,-101,-121,-69,92,102}, 89).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-128,-94,66,6,24,38,-57,-13}, 206) : com.pp.gossiphub.Guard.d(new byte[]{-40,-26,-121,-77}, 138));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,20,61,91,-106,-38,-1,-54,119,17,88,20,-75,-99,-79,-42,49,78,107,68,49,10}, 128), com.pp.gossiphub.Guard.d(new byte[]{3,22,-20,-49,-31}, 69)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-122,-22,-60,-29,-123,-14}, 166) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,81,22,-77,-98,-77,-44,48,80,104,105,-19,-118,-44,80,-87}, 153), com.pp.gossiphub.Guard.d(new byte[]{32,-28,-41,-77,-123,117,75,116,77}, 117)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,88,28,-68,-73,-71,-34,56,86,115,74,-13,-108,-60,-112,40,35,45,74,-108,-54,-17,-41,103,0,104,-60,35,-64,-63,-62,95,-66}, 159), com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-77,-113,115,65,99,66,99,32,29,-2,-35}, 137)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{124,29,104,25,-66,-94,-74,-45,53,-109,-14,19,-112,-115,110,77,108,13,122,9,-82,-104,-90,-61,37,67,100,94,-32,-71,-112,125,-100,61,16,57,95,-102,-42,-13,-60,115,21,78,16,-88,-91,-83,-54,23,74,111,64}, 156), com.pp.gossiphub.Guard.d(new byte[]{27,25,-10,-33,-74,-106,49,16,-83,-18,47,-116,-21,-72,108,76,34,3,-24,-124,-111,-121,112,85,86,44,24,-8}, 87)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-34,107,12,119,8,-95,-95,-91,-62,59,66,102,103,31,-72,-107,-68,-36,23,89,126,79,44,21}, 46), com.pp.gossiphub.Guard.d(new byte[]{-48,-46,-71,-100,118,68,51,79,-76}, 156)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{107,74,107,40,101,-58,37}, 75) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,3,68,101,74,-31,-122,-115,-66,-37,9,91,124,88,56,23,-76,-11,54,-109,-14}, 71), com.pp.gossiphub.Guard.d(new byte[]{57,-30,-38,-74,-106,49,16,-83,-18,47,-116,-21}, 118)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,99,16,-87,-69,-83,-54,42,-118,-23,10,-121,-124,101,68,99,4,107,0,88,-109,-35,-6,-55,122,30,85,23,-80,-102,-76,-43,44,81,118,71,46,-51,-22,-51,106,14,79,7,-96,-77,-92,-60,3,65,102,119}, 147), com.pp.gossiphub.Guard.d(new byte[]{48,-12,-39,-78,-99,115,22,117,-106,19,16,-15,-48,89,71,40,27,-85,-6,-91,-119,105,85}, 124)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-46,-109,52,27,48,73,-81,-51,-21,-20,106,15,87,-57,-28,-91,-2}, 22), com.pp.gossiphub.Guard.d(new byte[]{56,-4,-49,-85,-99,109,7,-92,-27,62}, 109)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,4,45,75,-122,-54,-17,-38,103,1,66,-60,-31,-94,-5}, 112), com.pp.gossiphub.Guard.d(new byte[]{-23,-91,-106,108,66,40,127,-100,29,6}, 165)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,22,66,103,95,31,-72,-107,-68,-36,27,89,126,95,54,-41,-44,-55}, 69), com.pp.gossiphub.Guard.d(new byte[]{-32,-76,-103,-33,80,82,43,91,120,57,98}, 162)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-13,-98,59,3,59,92,-95,-40,-16,-5,117,18,119,18,-73,-114,-81,-56,61,76,109,85,-23,-114,-29,70,103,36,121}, 33), com.pp.gossiphub.Guard.d(new byte[]{111,47,29,-23,-50,-86,-106,36,-63,-62,-37}, 43)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-32,-54,-71,-99,87,64,39,8,-31,-4,-85,-123}, 140), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{34,12,-1,-33,-107,-114,105,74,35,58,-19,-57}, 78), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-99,-66,67,106,3,71,-43,-15,-123,-79,86}, 204))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{9,37,-48,-10,-31,-75,-84,91,121}, 69));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{55,-9,-51,-77,-123,-33,54}, 100) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-98,-111,-107,121,72,56,10,-18,-106,-3}, 128) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,42,43,76,-93,-56,-31,-50,101,2,125,2,-89,-112,31,-66,-37,26,91,124,81,-8,-111,-28,-107,50,38,-14,17,-74,-70,-82,-53,60,75,108,87,40,-57,-32,-14,100,4,69,1,-90,-79,-34,-5,-60,123,28,119,24,-80,-76,-75,-46,42,-110,-7}, 110) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-92,-116,41,106,-99,8,-89,-64,47,68,100,111,-31,-122,-115,-66,-38,27,-101,58,95,-76,-41,-16,-53,-76,83,116,73,-16,-120,-55,-115,42,52,42,79,-73,-57,-32,-25,100,5,122,-63,-32,-71,-88,-67,-37,26,90,127,74,-9,-111,-44,-108,53,26}, 141),
                         com.pp.gossiphub.Guard.d(new byte[]{45,-39,-6,-102,-73,88,119,21,80,-56,-17,-128,-87,88,10,97}, 120) + libCount + com.pp.gossiphub.Guard.d(new byte[]{113,87,116,53,118,-45,70,112,0,79,-62,-20,-103,-91,73,97,104,40,-44,-123,-121,-94,80,101}, 88))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-64,119,16,121,-44,-13,-108,-58,-112,40,41,45,74,-91,-54,-17,-48,-89,70,99,119,35,-62,-25,-54,-97,57,48,60,93,-88,-39,-1,-6,118,19,123,19,-76,-113,-80,-55,38,77,106,83,-22,-113,-26,-121,33,39,36,69,-69,1,104}, 58) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{43,-59,-28,-25,-75,81,107,17,39,-57,-14,-16,-112,-87,60,124,27,52,-35,-28,-10,-35}, 106) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-29,-55,-22,-89,-28,69,-44,-17,-125,-81,83,63,24,125,58,-34,-5,-115,-83,69,115,6}, 202)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-108,73,82,53,30,-9,-18,-68,-122,109,72,34,24,-17,-38,-105,-115,117,74,42}, 185), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,61,78,107,82,-21,-116,-50,-120,33,10,37,67,-114,-62,-25,-48,-97,57,58,60,93,-86,-39,-2,-56,118,19,112,19,-75,-74,112,-113,40,34,44,77,-115,9,-88,-63,17,69,99,100,-30,-121,-18,127,-98,59,20,59,93,-98,-40,-15,-15}, 81), com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-63,77,126,74,62,20,-69,-45,-73,-40,90,79,117,56,-6,-48,-93,-111,125,87}, 163))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,12,88,112,125,-11,-110,-5,-110,54,59,-17,14,-85,-86,-85,-52,33,72,97,84,-27,-126,-42,66,97,6,42,62,91,-84,-37,-4,-57,-72,87,112,98,-12,-108,-43,-111,54,1,-18,13,-86,-127,-86,-49,54,71,96,118,-28,-124,-35,-127,38,33,-98,61,90,-76,-38,-1,-58,119,17,74,20,-75,-102,-79,-42,48}, 91), com.pp.gossiphub.Guard.d(new byte[]{1,1,-83,-7,-91,-122,102,75,44,3,-31,-124,-124,-125,108,69,76,126,36,-7,-49}, 79)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-42,-104,49,49,-11,20,-75,-102,-79,-42,49,78,107,66,-21,-115,-50,72,103,0,80,4,-92,-87,-95,-58,-41,126,26,87,-37,-6,-97,-49,-105,49,50,52,85,-68,17,-80,-55,36,77,106,85,-22,-113,-37,-121,33,58,36,69,-68,1,-96,-7,-47,125,26,101,26,-66,-89,-73,-48,61,84,117,77}, 27), com.pp.gossiphub.Guard.d(new byte[]{-48,-46,-4,-68,123,84,61,4,-74,-13,-69,-122,124,85}, 158)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-75,-113,-115,123,29,-68,-35,63,89,127,112,-10,-109,-63,-109,53,54,-16,15,-88,-70,-84,-52,13,73,110,73,38,-59,-30,-59,98,6,71,63,88,-117,-36,-4,-5,121,30,127,-42,-11,-110,-42,-110,55,21,47,72,-95,-52,-19,-44,-87,72,97,95,-27,-125,-60,-126,39,1,95,120,67,-4,-99,-22,-103,63,48,54,83,-92,19,-78,-41,34,79,104,83,-20,-115,-51,-119,46,31,38,66,-125,-61,-28,-55,96,56,51,61,90,-93,26,-71,-34,59,86,115,74,-13,-108,-50,-112,41,6,-19,12,-83,-113,-87,-49,0,70,99,113,-29,-123,-58,64,-97,56,40,60,92,-111,-39,-2,-42,-74,85,114,67,-14,-105,-17,-113,40,12,44,77,-75,-55,-18,-55,-90,69,98,118,-30,-121,-16,-65,-39,28,92,125,82,-7,-99,-13}, 162), com.pp.gossiphub.Guard.d(new byte[]{42,-11,-55,-78,-105,102,2,18,20,16,-20,-40,-4,-108,104,25,44,22,-26,-107,-96,-101,119,17,27,10,-9,-115,-82,-98,126,93,39,9,-90,-52,-86,-61,106,68,33,59,27,-17,-100,-81,-107,57,74,50,18,-16,-47,-66,-46,112,16,35,7,-18,-55,-91,-103,108,6}, 104))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,81,19,-76,-103,-80,-56,3,77,106,68,42,-55,-18,-49,102,3,122,3,-92,-113,96,-65,-40,59,92,125,69,-7,-97,-56,-106,50,51,-13,18,-73,-120,-81,-56,51,76,109,90,-23,-113,-54,-122,35,62,-29,2,-89,-75,-33,-8,-51,124,28,93,-39,-8,-111,-16,-107,51,52,50,87,-122,-49,-23,-20,108,13,98,-55,-24,-127,-61,-123,34,6,34,71,-84,-1,-104,-29,92,123,28,97,24,-79,-120,-75,-46,35,82,118,125,-17,-120,-41,76,107,12,92,8,-96,-85,-91,-62,49,66,103,95,31,-71,-94,-68,-35,36,89,126,71,54,-43,-14,-26,114,23,96,15,-87,-84,-84,-51,34,73,109,67}, 150), com.pp.gossiphub.Guard.d(new byte[]{-56,-55,-93,-39,121,89,57,1,-4,-42,-96,-47,99,74,47,31,-17,-61,-22,-126,109,94,49,10,-10,-57,-30,-114,114,63,93,49,25,-6,-56,-7,-127,120,67,39,84,-32,-41,-80,-126,108,70,109,10,-30,-58,-67,-115,117,8}, 156)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-22,-111,54,17,46,75,-68,-53,-19,-28,104,1,92,-59,-28,-123,-41,-127,39,18,94,123,78,-5,-100,-26,-104,48,41,53,82,-83,-46,-9,-64,-81,78,107,121,-21,-116,-7,-120,32,39,37,66,-85}, 20), com.pp.gossiphub.Guard.d(new byte[]{-61,-13,-37,-68,-114,59,105,60,25,-27,-43,-67}, 128)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{64,70,62,2,-22,-114,45,74,-83,-54,-18,-17,103,0,83,4,-92,-93,-95,-58,-41}, 19), com.pp.gossiphub.Guard.d(new byte[]{31,14,-12,-51,-86,-99,55,101,33,27,-31,-41}, 93)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{90,-92,-103}, 107);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,107,-29,-124,-58,64,-97,56,42,60,92,-99,-39,-2,-39,118,18,83,19,-76,-127,112,-113,40,31,44,77,-76,-55,-18,-32,102,3,124,3,-91,-90,-96,-7,-42,125,27,86,26,-65,-128,119,-106,51,50,51,84,-71,-48,-23,-36,109,10,94,-54,-23,-114,-46,-122,35,20,35,68,-65,0,-33,-8,-43,124,28,93,25,-66,-80}, 166), com.pp.gossiphub.Guard.d(new byte[]{-4,-69,-108,125,23,26,26,-9,-40,-73,-107,48,-51,-50,-49,-84,-24,-94,-122,103,84,35,69,-27,-125,-110,-115,97,113}, 187))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-56,35,-115,44,77,-84,-55,-18,-40,102,3,108,-61,42,22,96,27,31,-28,-49,-14}, 80), com.pp.gossiphub.Guard.d(new byte[]{44,26,29,25,-18,-59,-11,-92,127,83,63}, 27))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-64,47,69,99,69,34,-63,-26,-7,-98,59,3,59,92,-79,24,127,69,-91,-108,-105,-109,104,67,102}, 72), com.pp.gossiphub.Guard.d(new byte[]{18,112,127,58,-4,-59,-88,-38,73,84,54,24}, 33))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-76,-59,-30,-35,98,7,71,63,88,-74,-36,-3,-27,121,30,105,22,-77,-77,-77,-44,63,-112,-25,-94,100,74,46,30,-32,-59,-94,-49}, 200), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-109,113,71,59,28,-11,-113,-98,-127,109,69}, 183))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,124,-14,-105,-58,-113,40,5,44,77,-75,9,-88,-63,19,69,98,92,-30,-121,-24,-65,-39,28,92,125,82,57,16,53,61,-12,-57,-69,-46,62,16,1,15,-22,-51,-81,-54,38,8,21,9,-26,-49,-90,-106,40}, 181), com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-113,53,122,60,5,-79,82,79,76,45,101,37,25,-3,-55,-87,-110,37,101,54,22,-18,-128,-12,-69,-124}, 184))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,71,1,-89,-110,-34,-5,-45,123,28,103,24,-79,-105,-75,-46,61,82,119,79,-17,-120,-27,76,107,12,92,8,-95,-114,-91,-61,14,66,103,127,31,-72,-125,-68,-35,15,89,127,122,-10,-109,-53,83,-70,-15,-110,-125,111,78,39,6,-27,-57,-83,-98,51,17,109}, 132), com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-93,-104,106,73,61,72,-58,-62,-88,-115,109,2,105,32,61,-14,-36,-65,-112,119,86,54,18,-17,-128,-32,-38}, 143))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,105,16,-88,-87,-83,-54,35,74,110,101,-25,-128,-3,68,99,4,84,0,88,-98,29,-68,-35,28,89,126,108,-10,-110,-45,76,-78,81,118,96,-18,-117,-38,-117,44,1,40,65,-71,5,-92,-59,36,65,102,96,30,-69,-108}, 124), com.pp.gossiphub.Guard.d(new byte[]{-118,-122,123,77,38,2,-4,-124,-117,-125,119,69,31,21,24,-27,-124,-6,-72,123,67,63,3,-11,-57,-73}, 203))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,51,94,123,84,-5,-99,-44,-104,49,17,-11,20,-75,-89,-79,-42,63,78,106,109,-21,-116,-31}, 97), com.pp.gossiphub.Guard.d(new byte[]{120,54,22,-21,-46}, 59)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{84,-77,-50,-15,-48}, 116) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{78,32,19,11,-63,-38,-67,-106,127,102,49,19}, 34), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-40,-6,-102,-34,64,126,31,59}, 150).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-98,-96,64,0,30,36,-59,-3}, 208) : com.pp.gossiphub.Guard.d(new byte[]{70,124,29,37}, 20),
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{37,25,-10,-33,-74,-122,121,89,59}, 87).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-97,99,72,33,12,-4,-119,-82,-116,112}, 113).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{19,-25,-49,-94,-97,104,88,60,1,-12,-61,-73}, 112).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{43,8,-21,-117,-106,-126,123,102,33,50,23,-13,-37,-11,-71,113,89,56,5,-42,-58,-90,-101,98,85,61}, 72).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{76,60,20,-4,-33,-91,-124,97,73,35,23}, 47).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{49,30,-3,-127,-93,-108,127,95,47,27,-15,-45,-89,-126,42,64,48,24,-16,-21,-47,-80,-107,117,95,43}, 82).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-45,-85,-113,106,126,83}, 163).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,60,2,-28,-121,-94,-122,107}, 208).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-2,-53,-71,-112,121,91,48,28,-27,-33}, 154).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-40,-65,-112,121,21,62,11,-7,-48,-71,-101,112,92,37,31}, 67).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{-3,-56,-66,-126,110,74,40,7}, 138).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,81,33,10,-93,-51,-78,-121,39,95,43,21}, 180).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-53,-75,-121,127,93,34,11,-20}, 168).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,38,1,18,-5,-109,-65,-119,123,67,33,89,-9,-36,-71}, 197).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{-29,-41,-65,-105,122,71,35,10,-7,-59,-70,-100}, 147).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{84,57,24,-70,-61,-73,-97,119,90,39,3,-94,-51,-72,-122,123,83,104,3,-27,-49,-82,-49,100,120}, 55).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-74,-108,117,95,61,8,-19,-49,-93,-97,109,85}, 210).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{28,-15,-48,-14,-97,127,92,40,89,-27,-48,-75,-35,118,88,38,10,-4,-125,-88,-116}, 127).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,97,-29,-124,-34,-128,-40,21,-99,60,93,-113,-39,-1,-24,118,18,83,19,-76,-103,-80,-55,54,-115,44,77,-103,9,-88,-63,54,69,98,118,-30,-122,-57,-65,-40,2,-109,59,92,-100,-40,-16,-5,117,18,124,18,-73,-114,-81,-56,35,76,108,97,41,-56,-31,-31,101,2,107,2,-89,-68,-33,-7,-6,124,29,79,25,-65,-70,-74,-45,11}, 166), com.pp.gossiphub.Guard.d(new byte[]{-26,-77,-111,107,3,1,14,-23,-15,-51,-3,-38,59,104,54,27,-4,-45,-95,-121,51,29,113,49,-30,-61,-94,-52,73,69,38,27,-13}, 167))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,108,19,-75,-68,-80,-55,32,77,106,85,-22,-113,-8,-121,33,40,36,69,-99,1,-96,-7,-58,125,27,86,26,-65,-89,-73,-47,18,84,117,110,49,31,111,-114,43,30,43,77,-114,-56,-31,-53,101,3,68,2,-89,-110,31,-66,-37,48,91,124,71,-8,-111,-47,-107,50,25,50,87,-82,-49,-24,-43,-84,-125,-122,-97,38,7,-90,-62,35,-114,34,70,-88,-1,-103,-10,-100,60,28,-16}, 150), com.pp.gossiphub.Guard.d(new byte[]{6,25,-14,-64,-91,-48,92,90,44,11,-18,-118,-26,-56,75,67,51,1,-17,-126,-125,-103,-113,127,78,47,91,-78,-11,-82,-39,54,4,-74,-13,1,-125,-27,-33,39}, 85))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,105,-21,-116,-42,-120,32,45,-24,4,-91,-119,-95,-58,-63,126,26,67,27,-68,-121,-72,-47,38,-107,52,85,-127,17,-80,-55,54,77,107,102,-22,-113,-30,-121,32,26,36,69,-93,1,-96,-7,-21,125,26,115,26,-66,-75,-73,-48,10,84,116,127,-15,-106,-1,-114,42,39,43,76,-69,8,111,53,-28,-62,-90,-51,71,65,76,42,82,-56,-50,-88,-101,119,30}, 174), com.pp.gossiphub.Guard.d(new byte[]{-126,-105,117,79,18,24,20,-18,-34,-6,-33,56,100,38,16,-15,-41,-14,-94,117,67,43,14,-8,-60,-72,-55,32,116,39,3,-31,-116,-124,-128,115,107,17,9,9,-23,-40,-74,-47}, 195)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-15,115,20,78,16,-88,-91,109,-116,45,63,41,79,-104,-58,-30,-29,99,4,105,-64,31,-72,-82,124,-101,60,44,56,80,-101,-43,-14,-36,114,23,110,15,-88,-101,108,-117,44,5,40,64,-121,-59,-30,-37,98,6,77,63,88,-126,-36,-3,-60,121,30,103}, 54), com.pp.gossiphub.Guard.d(new byte[]{47,-8,-40,-92,-54,74,71,46,8,-10,-124,-27,-62,66,65,76,54,93,-43,-43,-80,-100,123,67,57,7}, 110))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-4,121,30,127,22,-77,-122,-77,-44,46,80,105,64,-19,-118,-12,-118,47,55,39,65,-126,-60,-27,-61,-95,64,25,117,29,-69,-70,-70,-34,7,87,113,114,-12,-107,-32,81,112,9,124,13,-86,-66,106,-119,46,52,-26,5,-94,-113,-94,-58,1,127,24,101,28,-68,-73,-71,-34,8}, 60), com.pp.gossiphub.Guard.d(new byte[]{52,-18,-13,-41,-80,-107,111,95,61,88,-47,-61,-80,-104,51,126,62,19,-28,-114,-21,-52,88,73,38,26,-30,-122,-121,-117,108,81,53}, 97))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,104,15,-87,-96,-84,-51,36,73,110,89,-26,-125,-12,-125,37,44,32,121,97,61,-36,-3,-56,121,31,80,22,-77,-103,-77,-43,22,80,105,92,45,-52,-19,-58,105,14,121,6,-93,-93,-93,-60,43,64,25,96,29,-70,-125,122,81,-44,-63,-8,-43,-12,-108,-11,92,112,8,105,13,-85,-115,-86,-50,46,-114,-26,-50,36,-61,-28,-28,96,57,33,61,91,-112,23,-71,-34,54,86,114,121,-13,-108,-31,-112,41,16,45,74,-116,-54,-17,-59}, 146), com.pp.gossiphub.Guard.d(new byte[]{-46,-51,-34,-84,-119,60,119,63,15,-3,-37,-10,-73,109,67,51,2,-29,-113,-26,-95,122,5,106,88,106,39,85,-44,52,19,107,65,-85,-65,-1,-88,-120,116,23,29,10,-2,-64,-80}, 129)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-114,-54,-17,-9,103,1,78,-60,-29,-124,-17,-128,-39,32,93,122,124,-6,-97,-16,-105,48,11,52,85,-94,17,-80,-55,27,77,107,116,-22,-114,-49,-121,32,13,36,69,-70,1,-96,-7,-19,-67,92,125,102,-7,-97,-48,-106,51,26,51,84,-87}, 205), com.pp.gossiphub.Guard.d(new byte[]{-117,-100,124,72,102,40,-19,-51,-89,-109,32,92,81,52,18,-24,-102,-1,-40,84,68,44,4,-25,-35,-15,-73,106,67,62}, 202))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,71,-20,-115,-12,-119,46,52,38,66,-101,-61,-28,-33,96,57,14,-3,28,-67,-126,-71,-34,41,86,115,68,-13,-107,-36,-112,41,50,-19,12,-83,-122,-87,-49,6,70,99,92,-29,-123,-52,-128,-39,1,-99,60,93,-119,25,-72,-47,61,85,115,114,-14,-105,-30,79,110,11,96,11,-83,-88,-88,-63,62,69,99,110,-30,-121,-33}, 175), com.pp.gossiphub.Guard.d(new byte[]{26,6,-1,-62,-76,-59,87,86,48,6,-27,-65,-4,-78,-109,104,78,121,94,-73,-121,-8,-96,114,66,113,50,-32,-63,-66,-104,43,107,37,4}, 74))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-85,-91,-62,45,66,103,94,31,-72,-115,-68,-36,23,89,126,104,54,-43,-14,-63,114,22,87,15,-88,-128,-84,-52,13,73,110,85,38,-59,-30,-49,98,7,126,63,88,-102,-36,-3,-48,121,30,105,22,-77,-116,115,90,-35,-58,-31,-50,-19,-117,-20,71,105,15,111,6,-94,-126,-93,-59,39,-119,-97,-11,-35,-4,-99,-33,-103,62,40,54,82,-97,30,-78,-41,15,79,105,96,-20,-115,-27,-119,46,25,38,67,-82}, 139), com.pp.gossiphub.Guard.d(new byte[]{-99,-128,109,89,62,73,-60,-62,-80,-128,104,3,0,24,-16,-2,-51,-82,-36,51,118,47,86,-73,-121,55,116,-128,0,97,64,-90,-114,-26,-52,74,95,61,7,-86,-14,-92,-108}, 206)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,121,-5,-100,-58,-104,48,61,-11,20,-75,-89,-79,-41,16,78,106,107,-21,-116,-31,72,103,0,86,-60,-29,-124,-19,-128,-40,31,93,122,67,-6,-98,-43,-105,48,42,52,85,-84,-47,-10,-33,-82,77,106,108,-22,-113,-32,-121,32,57,36,68,-123,-63,-26,-54,-98,58,49,59,92,-122,-40,-15,-58}, 190), com.pp.gossiphub.Guard.d(new byte[]{7,16,-16,-52,-30,-94,111,118,80,46,92,-67,-102,-101,-105,120,69,33,17,-31,-63,-15,-71,97,68,40,15,-1,-59,-69}, 70))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,6,127,24,117,28,-67,-120,-71,-34,40,86,115,90,-13,-108,-18,-112,41,49,45,75,-116,-54,-17,-55,-89,70,99,78,-29,-124,-2,-128,-39,54,93,122,67,58,22,120,-105,48,7,52,85,-84,-47,-10,-24,110,11,97,11,-84,-111,104,-121,32,23,36,69,-105}, 66), com.pp.gossiphub.Guard.d(new byte[]{-112,-74,-112,110,28,116,90,-43,-47,-95,-109,102,20,17,29,-2,-61,-69,-50,43,12,7,5,-22,-61,-25,-80,100,72,54,7}, 192))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,105,16,-88,-93,-83,-54,37,74,111,86,-25,-128,-11,-124,36,47,33,70,96,62,-35,-6,-61,122,30,85,23,-80,-86,-76,-44,21,81,118,115,46,-51,-22,-57,106,15,118,7,-96,-94,-92,-59,40,65,102,97,30,-69,-124,123,82,-43,-50,-7,-42,-11,-109,-12,95,113,23,103,14,-86,-121,-85,-51,47,-127,-25,-51,37,-60,-27,-25,97,6,32,62,90,-105,22,-70,-33,7,87,113,120,-12,-107,-3,-111,54,17,46,75,-90}, 147), com.pp.gossiphub.Guard.d(new byte[]{-98,-127,106,88,61,72,-44,-46,-92,-125,102,2,3,25,15,-1,-50,-81,-37,50,117,46,89,-74,-124,54,115,-127,3,101,95,-89,-115,-25,-53,75,92,60,8,-85,-15,-91,-109}, 205)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,58,62,91,-125,-37,-3,-14,-72,87,112,96,-12,-108,-51,-111,55,40,46,75,-92,-53,-20,-47,-88,71,96,118,36,-61,-28,-3,96,56,57,61,90,-75,-38,-1,-64,-73,86,115,115,-13,-108,-7,-112,41,50,45,75,-116,-54,-17,-3,103,1,72,4,-91,-67,-95,-58,-49}, 129), com.pp.gossiphub.Guard.d(new byte[]{21,6,-26,-34,-16,-84,97,68,34,24,-86,-113,-24,-96,99,72,55,67,-53,-49,-86,-70,-99,105,83,41}, 84))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,70,63,88,-75,-36,-3,-56,121,30,104,22,-77,-102,-77,-44,46,80,105,113,-19,-117,-52,-118,47,9,-25,6,-93,-100,-93,-59,12,64,25,65,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-4,-111,54,16,46,75,-92,-53,-20,-41,-88,71,96,73,-28,-124,-61,-127,38,39,94,122,113,-5,-100,-58,88,119,16,70,-44,-13,-108,-4,-112,40,35,45,74,-92,-54,-17,-42,103,0,119,4,-92,-93,97,-128,-39,44,93,122,110}, 130), com.pp.gossiphub.Guard.d(new byte[]{-1,-65,-117,100,65,41,7,-91,-26,-84,-115,114,84,31,120,93,-48,-44,-71,-110,56,97,55,25,-31,-42}, 172))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,38,93,123,118,-6,-97,-10,-105,48,11,52,85,-94,-47,-9,-30,110,11,83,-53,-22,-113,-16,-121,33,40,36,69,-99,-63,-25,-40,-98,59,32,-5,26,-65,-108,-73,-48,43,84,117,117,-15,-106,-27,-114,43,18,43,76,-79,8,111,42,-13,-118,-29,2,-90,-121,18,-66,-38,52,91,125,82,-8,-112,-16,92,-76,-104,-14,17,-74,-86,-82,-53,19,75,109,98,37,-57,-32,-6,100,4,79,1,-90,-80,-34,-5,-62,123,28,115}, 96), com.pp.gossiphub.Guard.d(new byte[]{-128,-97,112,66,59,78,-34,-40,-86,-115,108,8,5,31,-11,-59,-80,-111,33,8,115,40,83,-68,-118,56,121,-117,5,99,69,-67,-109,-7,-47,81,90,58,2,-95,-1,-85,-103}, 211)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-40,-100,61,37,57,95,-100,22,-75,-46,6,82,118,111,-17,-119,-54,-116,45,2,-23,8,-95,-75,101,-124,37,62,33,71,120,-2,-101,-14,-101,60,1,-8,23,-80,-78,-76,-43,58,81,118,115,-18,-118,-53,-117,44,60,40,64,-117,-59,-30,-4,98,7,112}, 31), com.pp.gossiphub.Guard.d(new byte[]{-15,-70,-102,98,12,8,5,-32,-58,-76,-58,35,4,4,7,-20,-45,-97,-105,-109,118,94,57,13,-9,-59}, 176))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-110,-45,-12,-39,112,9,124,13,-86,-108,-86,-49,38,71,96,90,-28,-123,-35,-127,39,24,94,123,93,59,-38,-1,-9,119,16,125,20,-75,-116,-79,-42,63,78,106,97,-21,-116,-43,-120,33,25,-27,4,-91,-114,-95,-57,-2,126,27,100,27,-67,-76,-72,-47,9,-107,52,85,-127,17,-80,-55,35,77,107,102,-22,-113,-25,-121,32,27,36,69,-80,-63,-25,-34,94,125,26,105,26,-65,-83}, 214), com.pp.gossiphub.Guard.d(new byte[]{46,-28,-52,-70,-128,127,5,6,12,-19,-46,-76,-1,-40,61,112,52,25,-14,-104,-127,-105,121,65,54}, 107))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-27,-100,60,55,57,94,-71,-42,-13,-54,115,20,97,16,-88,-93,-83,-54,20,-118,41,78,-108,-58,-30,-5,99,5,70,0,89,-77,29,-68,-35,54,89,126,73,-10,-109,-45,-109,52,27,48,73,-80,-51,-22,-45,-86,-127,-124,-111,40,5,-92,-60,37,-116,32,120,86,-3,-101,-16,-102,62,30,-2,-42,62,20,-77,-44,20,80,105,113,-19,-117,-64,71,105,14,88,6,-94,-87,-93,-60,46,64,25,96,29,-70,-111}, 31), com.pp.gossiphub.Guard.d(new byte[]{-123,-104,117,65,38,81,-57,-50,-72,-120,44,105,51,25,-23,-44,-75,-59,44,111,52,79,-96,-82,92,93,111,41,15,105,81,-73,-99,-11,-75,102,70,62,93,-37,-49,-67}, 214)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,81,19,-76,-82,-80,-56,5,-115,44,77,-97,-55,-17,-8,102,2,67,3,-92,-119,-96,-7,-58,-67,92,125,105,57,-40,-15,-22,117,19,84,18,-73,-98,-81,-56,53,-116,43,76,-114,-56,-31,-50,101,2,95,2,-90,-89,-33,-8,-24,124,28,87,25,-66,-88,-74,-45,36}, 150), com.pp.gossiphub.Guard.d(new byte[]{125,46,14,-10,-104,-108,-103,124,90,32,82,-73,-112,-120,-117,96,95,107,35,-25,-62,-94,-123,113,75,49}, 60))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,21,79,105,96,-20,-115,-27,-119,46,25,38,67,-86,-61,-27,-22,-96,-80,-98,61,90,-108,-38,-1,-48,119,16,107,20,-75,-126,-79,-41,2,78,107,112,-21,-116,-10,72,103,0,105,4,-92,-93,-95,-58,-57,126,26,81,27,-68,-90,120,-105,48,38,-12,19,-76,-100,-80,-56,3,77,106,68,-22,-113,-10,-121,32,23,36,68,-125,1,-96,-7,-52,125,26,78}, 82), com.pp.gossiphub.Guard.d(new byte[]{82,95,60,31,-81,-127,-19,-87,101,79,59,15,-2,-122,-121,-117,108,81,53,64,89,-66,-15,-77,-104,113,25,14,22,-6,-64,-79}, 19))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,84,-21,-115,-60,-120,33,8,37,66,-67,-62,-25,-48,-97,57,48,60,93,-123,25,-72,-47,46,85,115,126,-14,-105,-49,-113,41,42,44,77,-106,9,-88,-63,42,69,98,93,-30,-121,-57,-65,-40,55,92,125,68,-7,-98,-17,86,-67,-8,-91,-36,49,-48,-24,-55,-96,76,108,66,-23,-113,-20,-122,34,2,-22,-62,42,0,-33,-8,-8,124,29,69,25,-65,-68,123,-107,50,44,50,86,-99,-49,-24,-62,108,13,116,9,-82,-115}, 174), com.pp.gossiphub.Guard.d(new byte[]{108,51,28,-18,-49,-6,-86,108,86,49,16,-76,-15,-85,-127,113,92,61,77,-92,-25,-68,-57,40,22,-92,-27,23,-111,-9,-47,41,63,21,125,61,-18,-50,-74,-43,67,87,37}, 63)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,88,28,-67,-91,-71,-33,28,-106,53,82,-122,-46,-10,-17,111,9,74,12,-83,-126,-87,-50,63,-122,37,66,-112,2,-95,-58,-29,126,26,91,27,-68,-105,-72,-47,46,-107,52,85,-107,-47,-10,-57,110,11,80,11,-83,-82,-88,-63,19,69,99,110,-30,-121,-33,-65,-40,45}, 159), com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,13,15,4,-29,-57,-69,-57,32,5,3,6,-17,-46,-32,-106,-112,119,89,56,14,-10,-54}, 177))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,97,-19,-118,-29,-118,47,22,39,64,-75,-60,-28,-17,97,6,35,62,91,-93,27,-70,-33,52,87,113,116,-12,-107,-22,-111,55,34,46,75,-109,11,-86,-49,27,-121,38,67,-87,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-54,119,17,84,-44,-13,-108,-29,-112,41,59}, 176), com.pp.gossiphub.Guard.d(new byte[]{-48,-38,-74,-128,118,73,111,44,-30,-61,-72,-98,41,14,103,42,-22,-57,-88,-62,87,65,83,43,24}, 149))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,82,-23,-113,-54,-122,35,10,35,68,-65,-64,-103,-18,-99,59,54,58,95,-121,23,-74,-45,44,83,117,124,-16,-119,-47,-115,43,44,42,79,-108,7,-90,-61,40,67,100,95,-32,-71,-71,-67,-38,49,90,127,70,-9,-112,-19,84,-69,-2,-89,-34,47,-50,-22,-53,-90,74,110,64,-25,-127,-18,-124,36,4,-24,-64,-44,62,-35,-6,-2,122,31,71,23,-79,-66,121,-109,52,46,48,72,-125,-51,-22,-60,106,15,118,7,-96,-113}, 172), com.pp.gossiphub.Guard.d(new byte[]{104,55,24,-22,-61,-10,-90,96,82,53,20,-80,-19,-73,-99,109,88,57,73,-96,-21,-80,-53,36,18,-96,-31,19,-83,-117,-19,-43,59,17,121,57,-30,-62,-70,-39,71,83,33}, 59)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-123,-1,-104,-62,-100,60,49,-7,24,-79,-93,-75,-45,12,82,118,119,-17,-120,-27,-116,45,18,-23,8,-95,-75,101,-124,37,62,33,71,120,-2,-101,-14,-101,60,1,-8,23,-80,-78,-76,-43,58,81,118,115,-18,-118,-53,-117,44,60,40,64,-117,-59,-30,-4,98,7,112}, 194), com.pp.gossiphub.Guard.d(new byte[]{-45,-60,-92,-128,46,110,35,2,-28,-38,-24,-63,38,98,33,14,-15,-127,-119,-79,-108,120,95,47,21,-21}, 146))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{88,113,115,-11,-110,-58,-110,54,61,47,72,-75,-52,-19,-43,105,14,91,6,-94,-93,-93,-60,41,-128,-112,-2,29,-70,-76,-70,-33,48,87,112,75,-12,-107,-30,-111,55,34,46,75,-112,-53,-20,-42,-88,71,96,73,-28,-124,-61,-127,38,39,94,122,113,-5,-100,-58,88,119,16,70,-44,-13,-108,-4,-112,40,35,45,74,-92,-54,-17,-42,103,0,119,4,-92,-93,97,-128,-39,44,93,122,110}, 184), com.pp.gossiphub.Guard.d(new byte[]{63,-9,-41,-86,-119,101,10,102,72,-62,-56,-96,-106,100,91,97,34,16,-15,-50,-88,-37,60,25,20,24,-11,-34,-12,-91,115,93,37,10}, 112))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,76,-13,-107,-36,-112,41,0,45,74,-75,-54,-17,-40,103,1,72,4,-91,-67,97,-128,-39,38,93,123,118,-6,-97,-57,-105,49,50,52,85,-114,17,-80,-55,34,77,106,85,-22,-113,-49,-121,32,15,36,69,-68,-63,-26,-25,94,-75,-16,-83,-44,57,-40,-16,-47,-72,84,116,90,-15,-105,-28,-114,42,10,-30,-54,34,8,-89,-64,0,68,101,125,-31,-121,-76,115,-99,58,36,58,94,-107,-41,-16,-38,116,21,108,17,-74,-123}, 182), com.pp.gossiphub.Guard.d(new byte[]{-18,-79,-102,104,77,120,36,-30,-44,-77,-106,50,115,41,31,-17,-34,-65,-53,34,101,62,73,-90,-108,38,99,-111,19,117,111,87,-67,-105,-5,-69,108,76,56,91,-63,-43,-93}, 189)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,11,67,100,73,-32,-71,-128,-67,-38,43,90,126,117,-9,-112,-55,-108,53,13,-3,-48,-17,-120,-40,-116,44,53,41,79,-128,-58,-29,-52,99,4,121,-64,31,-72,-82,124,-101,60,44,56,81,-88,-43,-14,-53,114,22,93,15,-88,-78,-84,-51,36,-119,40,65,-102,-59,-29,-28,98,7,110,63,88,-91,28,-69,-36,28,88,113,105,-11,-109,-40,82,113,22,72,14,-85,-124,-85,-52,21,72,96,97,-27,-126,-42,-126,38,45,95,120,98}, 70), com.pp.gossiphub.Guard.d(new byte[]{53,-26,-58,-66,-48,74,64,40,30,-20,-45,-27,-56,68,73,44,10,-16,-126,-25,-64,-68,107,78,40,20,-9,-103,-97,-110,123,70,116,58,-4,-37,-75,-116,122,66,62}, 116))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-63,120,16,91,21,-78,-99,-78,-41,46,79,104,93,-20,-116,-57,-119,46,56,-26,5,-94,-111,-94,-58,7,127,24,112,28,-68,-67,-71,-34,37,-106,53,82,-65,-46,-9,-50,111,8,74,12,-83,-128,-87,-50,57,70,99,92,35,10,13,22,81,-66,93,123,92,55,-39,-1,-33,118,18,114,19,-75,-105,112,-113,40,3,44,76,-121,-55,-18,-56,102,3,122,3,-92,-76,-96,-8,-13,125,26,99,-38,-7,-98,-62,-106,50,57,51,84,-66,-48,-23,-48,109,10,97,-61}, 59), com.pp.gossiphub.Guard.d(new byte[]{-97,-122,107,91,60,71,-54,-64,-78,-122,110,1,2,38,14,-4,-49,-88,-38,49,116,33,88,-75,-123,49,114,-126,2,127,94,-83,-31,-86,-110,41,107,38,22,-84}, 204))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{84,125,115,51,-28,-60,-96,-50,93,64,42,19,-87,72,97,117,37,-60,-27,-38,97,7,50,62,91,-74,-37,-4,-58,120,17,119,-43,-12,-107,-57,-111,54,7,46,74,-127,-53,-20,-10,104,0,75,5,-94,-109,-94,-58,11,127,24,111}, 21), com.pp.gossiphub.Guard.d(new byte[]{45,-62,-118,-120,-99,115,73,101,52,-17,-61,-72,-64,-39,62,110,44,30,-1,-35,-8,-76,121,91,32,1,-3,-35}, 108)))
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{79,51,24,-15,-36,-84,-97,127,65}, 61).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-39,-91,-118,99,66,50,75,-20,-54,-74}, 47).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{17,-7,-47,-96,-99,110,94,62,3,-6,-51,-75}, 114).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-85,121,78,17,20,-7,-38,-68,-106,62,108,38,12,-29,-40,-119,-101,125,78,53,0,-10}, 125).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{47,25,-13,-39,-68,-120,107,76,42,6,-16}, 76).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,33,18,-7,-35,-83,-107,127,81,37,4,-84,-62,-78,-90,-114,105,83,54,19,-9,-35,-91}, 208).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{76,50,20,-13,-39,-70}, 60).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-36,-94,-124,39,66,38,11}, 48).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-27,-46,-34,-71,-110,114,95,53,14,-10}, 129).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-50,-87,-118,99,11,32,17,-29,-58,-81,-79,-102,114,75,53}, 45).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{23,30,-24,-40,-76,-108,118,93}, 96).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-97,115,88,117,27,-32,-43,-7,-127,121,71}, 130).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-58,-74,-126,120,88,33,54,19}, 165).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-89,-66,-109,120,18,56,8,-8,-62,-82,-40,116,93,62}, 68).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{7,-13,-37,-77,-122,123,95,54,29,-31,-34,-72}, 119).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-99,105,69,45,28,-31,-55,-24,-125,118,76,49,21,-82,-7,-33,-79,-112,53,94,62}, 113).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{80,54,23,-31,-61,-86,-113,105,69,61,15,-5}, 52).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-1,-33,-68,-120,57,69,48,21,-67,-42,-72,-122,106,92,99,8,-20}, 31).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-12,-105,49,56,52,85,-67,-47,-10,-61,110,11,117,11,-84,-105,-88,-63,54,69,99,100,-30,-121,-16,127,-98,59,20,59,92,-90,-40,-16,-23,117,18,125}, 26), com.pp.gossiphub.Guard.d(new byte[]{-101,-99,102,16,59,1,-83,-7,-72,-113}, 211))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{124,28,125,-41,56,16,26,20,-31,-35,-79,-103,48,125,33,14,-25,-50,-66,-55,64,78,50,69,-81,-125,-115,-111,101,113,30,13,29,-11,-33,-75,-33,55,-42,-13,-18,115,20,111,16,-87,-124,-83,-54,57,74,110,111,39,-58,-29,-13,99,5,70,0,89,-80,-35,-5,-4,122,31,104,-41,-10,-109,-57,-109,52,27,48,73,-66,13,28,59,-86,73,110,75,-26,-125,-6,-125,36,13,32,121,76,61,-36,-3,-32,121,30,101,22,-78,-77,115,-110,55,54,47,72,-75,-52,-19,-58,105,15,64,-58,-27,-126,-48,66,97,6,58,62,91,-125,-37,-3,-14,-75,87,112,77,-12,-107,-19,-111,54,54,46,74,-127,-53,-20,-4,-88,71,96,92,-28,-123,-18,-127,39,24,94,120,88,17}, 156) +
                        com.pp.gossiphub.Guard.d(new byte[]{-108,52,26,-1,-48,76,65,36,2,-8,-118,41,78,-85,-58,-29,-38,-93,-16,-82,-125,-108,123,73,47,91,122,31,121,23,-79,-72,-76,-43,34,81,118,69,-18,-117,-19,-117,44,23,40,65,-113,-59,-30,-53,-94,65,102,122,30,-70,-69,-69,-36,12,88,112,113,53,-44,-11,-34,113,23,72,14,-85,-73,-85,-51,14,-120,39,64,-126,-60,-27,-8,97,7,50,62,91,-121,-37,-4,-57,120,17,120,21,-78,-105,-78,-42,27,-113,46,75,-76,-53,-20,-21,104,1,80,5,-93,-82,-94,-57,47,127,24,99,-36,-5,-100,-1,-104,49,9,53,83,-116,-46,-10,-9,-81,-17,-67,-100,103,83,105,-120,33,10,37,66,-67,2,13,15,28,-11,-99,-118,-102,118,76,61,87,118,19,114,19,-76,-114,-80,-55,38,77,105,79,0}, 116) +
                        com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-61,-89,-120,-32,-75,113,69,36,7,-90,-128,95,120,120,-4,-99,-16,-103,62,1,54,83,-68,19,-78,-41,54,79,104,82,-20,-116,-43,-119,47,32,-26,5,-94,-117,-94,-57,62,-65,94,123,106,-5,-99,-34,-104,49,4,53,83,-108,-46,-9,-9,-81,78,107,121,-21,-116,-9,-120,33,63,37,67,-114,-62,-25,-11,-97,57,48,60,93,-83,-39,-2,-56,118,19,112,-45,-14,-105,-24,-113,41,32,44,77,-107,-55,-17,-32,102,3,88,-61,42,-63,-26,-15,-98,58,49,59,92,-74,-40,-15,-56,117,18,70,18,-74,-67,-81,-56,53,-116,43,77,-95,-56,-32,-51,101,3,101,-53,33,-64,-103,-40,-99,58,19,58,95,-86,-41,-16,-32,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,6}, 44),
                        com.pp.gossiphub.Guard.d(new byte[]{82,-84,-127,-108,-66,-114,61,27,23,27,-20,-42,-76,-98,53,102,60,17,-6,-43,-69,-50,69,69,63,74,-94,-120,-120,-106,96,74,99,50,-32,-50,-38,-78,-38,60,-39,-38,-19,-72,-57,-73,-101,113,95,114,16,-27,-37,-95,-64,127,82,36,10,-5,-121,-79,-116,112,75,98,21,-24,-6,-98,-70,-99,118,95,119,114}, 99) +
                        com.pp.gossiphub.Guard.d(new byte[]{-97,-30,-53,90,64,43,12,-90,-26,-85,-118,108,82,96,48,12,-67,-18,-76,-103,114,93,35,5,-75,-46,-95,-99,124,16,43,28,-30,-36,-81,-123,126,70,107,70,-32,-54,-73,-121,115,0,73,63,17,-23,-34,-6,-104,118,83,118,1,-11,-61,-14,-80,96,95,34,20,-84,-60,-72,-55,68,72,37,14,-92,-11,-93,-115,117,122,16,87}, 173) +
                        com.pp.gossiphub.Guard.d(new byte[]{28,96,77,-33,-50,-90,-116,107,83,102,66,-41,-41,-93,-122,101,56,30,52,18,-69,-34,-85,-105,103,82,58,3,-3,-110,-91,-97,47,76,52,28,-22,-39,-70,-56,116,82,36,3,-26,-47,-31,-125,-109,123,92,50,23,-29,-103,-16,-126,102,21,32,28,-78,-36,-79,-105,46,97,58,69,-86,-101,-3,-41,47,4}, 47)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-101,61,30,-10,-41,49,121,53,6,-4,-46,-72,-49,77,69,45,4,-7,-119,-117,-107,115,76,55,6,-16,-127,-21,-1,-79,109,89,53,90,-55,-39,-71,-109,121,19,115,-110,55,42,47,72,-77,-52,-19,-64,105,14,117,6,-94,-93,99,-126,39,55,95,121,122,-4,-99,-12,-103,63,48,54,83,-92,19,-78,-41,3,79,104,71,-20,-115,-6,73,-40,-9,-26,5,-94,-113,-94,-57,62,127,24,113,28,-67,-120,121,-104,49,44,53,82,-95,-46,-10,-9,-81,78,107,106,-21,-116,-15,-120,33,10,37,67,-124,2,-95,-58,-20,-66,93,122,126,-6,-97,-57,-105,49,62,-7,19,-76,-119,-80,-55,49,77,106,114,-22,-114,-59,-121,32,48,-28,3,-92,-104,-96,-7,-46,125,27,92,26,-68,-100,93}, 123) +
                        com.pp.gossiphub.Guard.d(new byte[]{66,102,72,-47,62,126,51,18,-12,-54,-8,-40,54,115,33,22,-2,-111,-1,-49,76,66,35,24,-2,-119,40,65,-86,-59,-29,-28,98,7,91,63,89,-102,28,-69,-36,30,88,113,108,-11,-109,-34,-110,55,43,47,72,-77,-52,-19,-60,105,14,99,6,-94,-81,99,-126,39,24,95,120,127,-4,-99,-52,-103,63,58,54,83,-69,-45,-12,-49,-80,79,104,95,-20,-115,-11,-119,46,49,38,66,-125,3,3,17,-16,-13,-57,-3,28,-67,-65,-71,-34,50,86,115,88,-13,-108,-17,80,-88,-20,-94,-125,120,94,105,41,-21,-54,-30,-60,-29,-124,-25,-128,-39,33,93,122,83,-6,-100,-4,125}, 162) +
                        com.pp.gossiphub.Guard.d(new byte[]{76,108,67,39,8,96,42,-32,-46,-90,-114,38,0,-33,-8,-8,124,29,112,25,-66,-127,-74,-45,60,-109,50,87,-74,-49,-24,-46,108,12,85,9,-81,-96,102,-123,34,17,34,70,-121,-1,-104,-16,-100,60,61,57,94,-91,22,-75,-46,21,82,119,88,-17,-120,-1,-116,45,63,-23,8,-95,-77,-91,-62,51,66,102,97,31,-72,-107,124,-101,60,54,56,81,-70,-43,-14,-15,-78,-106,-111,-102,122,66,97,47,-8,-64,-66,-126,33,5,-92,-59,46,65,103,82,30,-69,-109,-69,-36,53,88,113,79,-11,-110,-19,-110,55,0,-17,14,-85,-71,-85,-52,57,72,96,103,-27,-126,-21,67}, 172),
                        com.pp.gossiphub.Guard.d(new byte[]{-4,-62,43,126,40,24,-89,-127,-119,-123,118,76,34,8,95,-35,-43,-67,-108,105,25,27,5,-29,-36,-89,-106,96,17,123,79,-63,-35,-87,-123,42,121,41,9,-29,-55,-29,-61,-32,-95,-44,127,31,-24,-56,-76,-41,106,65,57,21,-26,-108,-78,-121,101,95,34,15,-7,-59,-88,-117,101,68,62,72,-113}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{-1,-62,43,122,32,11,-20,-122,-122,-117,106,76,50,64,80,-66,-5,-87,-98,118,25,119,87,-44,-38,-69,-128,102,17,57,1,-82,-55,-66,-124,122,77,39,16,-24,-123,-91,-115,102,1,52,62,14,-67,-3,-85,-118,117,65,119,25,-25,-108,-111,-99,126,67,59,78,-52,-64,-89,-60,3}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{2,126,79,-37,-34,-87,-53,45,101,45,17,-29,-55,-29,-61,100,78,50,127,50,-8,-54,-66,-106,57,122,46,6,-12,-57,-96,-46,57,125,46,22,-83,-32,-67,-60,41,25,119,86,-84,-124,-27,-62,117,79,88,57,17,-7,-101,-101,-116,108,88,123,49,-26,-38,-92,-108,49}, 49)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-53,-19,-50,-90,-121,-31,-87,101,86,44,2,-24,-65,-3,-81,-123,107,78,54,88,-38,-33,-69,-111,97,18,5,9,-20,-63,-94,-126,43,1,105,39,-9,-61,-85,-60,83,67,47,5,19,-71,-99,60,93,-128,-39,-2,-55,118,19,126,19,-76,-125,-80,-56,9,-115,44,77,-99,-55,-17,-32,102,3,106,3,-91,-90,-96,-7,-50,-67,92,125,105,-7,-98,-3,-106,51,4,-13,18,-73,-100,-81,-56,51,76,109,70,-23,-114,-11,70,101,2,69,2,-89,-104,-33,-8,-47,124,28,93,-39,-8,-111,-59,85,116,21,87,17,-74,-80,-82,-54,7,-122,42,79,-80,-57,-32,-38,100,5,91,1,-89,-110,-34,-5,-23,-69,90,127,65,-9,-112,-7,-108,52,53,49,85,-85,36}, 43) +
                        com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-2,91,-76,-16,-67,-104,126,92,110,66,-84,-8,-65,-101,111,66,102,74,-92,-28,-89,-116,115,63,-34,-5,-48,123,29,94,24,-79,-83,-75,-45,20,-110,49,86,-120,-50,-21,-10,107,13,68,8,-95,-67,-91,-62,61,66,103,78,31,-72,-103,-68,-36,17,-103,56,81,-82,-43,-14,-15,114,23,70,15,-87,-96,-84,-51,37,73,110,89,38,-59,-30,-59,98,7,127,63,89,-126,-36,-4,-3,-71,-7,-89,-122,121,77,115,-110,55,28,47,72,-77,12,7,5,-22,-61,-25,-80,100,72,54,7,-95,64,25,120,29,-70,-124,-70,-33,48,87,115,81,30}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-3,93,-78,-106,-100,-118,120,72,32,76,-86,73,110,65,-26,-125,-5,-125,37,62,32,120,121,61,-36,-3,-56,121,31,80,22,-77,-103,-77,-43,22,80,105,92,45,-52,-19,-20,105,14,111,6,-93,-106,-93,-60,20,-128,-105,62,91,-78,-37,-3,-12,120,17,121,21,-78,-115,-78,-41,5,79,105,96,-20,-115,-14,73,104,0,110,5,-93,-123,-94,-58,38,-74,-98,61,90,-120,26,126,57,-30,-62,-70,-39,71,83,33,87,-81,78,107,84,-21,-115,-60,-120,33,12,37,66,-68,-62,-25,-63,95,126,27,73,27,-68,-111,-72,-48,27,85,114,108,-14,-106,-35,-113,40,29,44,76,-127,-55,-18,-43,-90,69,98,118,-30,-121,-16,-65,-39,28,92,125,82,56}, 22),
                        com.pp.gossiphub.Guard.d(new byte[]{114,76,-95,-12,-34,-82,-35,59,119,59,12,-10,-44,-66,-43,87,65,43,1,-28,-64,-18,-96,101,69,47,27,-88,-13,-65,-122,107,76,44,65,-85,-65,-15,-83,-103,117,26,9,25,-7,-45,-71,-45,51,70,62,80,-18,-37,-71,-125,38,73,38,6,-23,-61,-90,-112,45,40}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-115,-16,-35,76,82,57,18,-72,-12,-71,-100,122,64,114,94,-80,-4,-69,-97,107,78,106,70,-88,-32,-93,-120,119,3,43,15,-96,-5,-52,-78,-116,127,85,46,22,-73,-41,-69,-112,51,70,48,0,-81,-17,-67,-100,103,83,105,7,-11,-122,-119,-117,96,73,97,54,30,-14,-56,-71,-43,16}, 191) +
                        com.pp.gossiphub.Guard.d(new byte[]{-66,-126,-21,-65,122,77,103,65,-55,-63,-75,-121,109,7,31,56,18,-18,-101,-106,-100,110,82,58,85,-42,-54,-94,-112,99,92,110,69,-63,-54,-78,-55,68,81,104,69,-74,-109,-14,-56,32,57,30,14,12,-2,-33,-67,-40,68,83,57,17,-16,-58,-66,-126,46}, 141)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-4,84,-71,-97,-101,-105,96,90,48,26,-79,-32,-90,-128,45,102,42,7,-87,-125,-25,-87,117,65,45,66,-47,-63,-47,-69,-111,59,27,-70,-33,2,87,112,75,-12,-107,-8,-111,54,29,46,74,-117,11,-86,-49,31,71,97,98,-28,-123,-20,-127,39,24,94,123,76,59,-38,-1,-21,119,16,127,20,-75,-126,113,-112,41,2,45,74,-75,-54,-17,-60,103,0,119,-60,-29,-124,-57,-128,-39,38,93,122,87,-6,-98,-33,87,118,19,71,-45,-14,-105,-43,-113,40,50,44,76,-127,4,-88,-63,62,69,98,92,-30,-121,-39,-65,-39,16,92,125,111,57,-40,-15,-49,117,18,127,18,-74,-73,-81,-53,41,-90}, 29) +
                        com.pp.gossiphub.Guard.d(new byte[]{-80,-56,38,-125,-20,-88,101,64,38,20,-90,-118,-28,-77,107,79,51,127,81,-67,-2,-76,-107,106,76,50,4,-26,-108,51,84,-67,-48,-24,-23,109,10,80,10,-82,-81,103,-122,35,35,35,68,-101,-64,-104,-45,-99,58,32,58,95,-90,-41,-16,-37,116,21,118,17,-73,-92,110,-115,42,19,42,79,-118,-57,-32,-13,100,4,79,1,-90,-80,-34,-5,-62,-69,90,127,94,-9,-112,-22,-108,52,45,49,87,-120,14,12,28,-5,-58,-80,-56,-25,-128,-23,-124,37,28,-31,-84,-112,125,86,124,45,-5,-43,-83,-110,54,-43,-14,-43,114,23,111,15,-88,-123,-84,-50,46,-93}, 80) +
                        com.pp.gossiphub.Guard.d(new byte[]{47,73,-92,2,107,77,-38,-36,-90,-127,96,3,99,-126,39,6,95,120,66,-4,-100,-59,-103,63,48,-10,21,-78,-117,-78,-42,29,79,104,114,-20,-116,-51,-119,46,59,-26,5,-94,-91,-94,-57,40,127,24,111,28,-67,-81,121,80,119,16,123,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-36,-120,32,43,37,66,-69,2,-95,-57,-41,126,26,119,27,-67,-97,113,87,118,19,71,-45,53,112,37,27,-31,-128,-104,-118,122,14,104,-121,32,29,36,68,-113,-63,-26,-11,-98,59,3,59,92,-72,24,-73,-48,0,84,117,90,-15,-105,-62,-114,43,51,43,77,-124,-56,-31,-42,101,3,72,2,-89,-110,31,-66,-37,9,91,124,73,-8,-112,-41,-107,50,27,-13}, 207),
                        com.pp.gossiphub.Guard.d(new byte[]{34,28,113,36,-18,-34,-19,-53,71,75,60,6,-28,-50,-27,-76,106,76,97,42,30,-13,-99,-9,-37,85,73,61,25,-74,-27,-75,-99,119,93,119,79,-6,-62,-20,-118,127,93,39,74,-27,-54,-86,-115,103,66,52,113,116}, 19) +
                        com.pp.gossiphub.Guard.d(new byte[]{-80,-113,-32,-113,-105,126,87,123,57,-10,-47,-71,-123,53,27,115,34,-8,-34,-68,-50,34,12,9,5,-26,-37,-77,-125,119,87,99,11,-17,-128,-37,-84,-110,108,95,53,14,-10,-105,-73,-101,112,19,38,16,-32,-113,-113,-99,124,71,51,73,-25,-43,-26,-87,107,64,41,65,-42,-2,-46,-88,-103,53,48}, 130) +
                        com.pp.gossiphub.Guard.d(new byte[]{99,65,-82,-8,-65,-114,42,14,27,19,-25,-62,-95,-60,34,71,47,45,94,-50,-56,-70,-99,124,24,21,15,-27,-43,-96,-127,49,24,2,15,-11,-116,-121,-100,39,8,117,83,-75,-115,-29,-60,33,97,74,42,18,-79,-17,-69,-119,56,100,38,16,-15,-41,-13}, 80)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-63,-25,-8,80,-67,-101,-105,-101,108,86,52,30,-75,-16,-95,-109,118,95,33,78,-55,-61,-68,-124,41,3,103,41,-11,-63,-83,-62,81,65,81,59,17,-69,-101,58,95,-126,-41,-16,-53,116,21,120,17,-74,-99,-82,-54,11,-117,42,79,-97,-57,-31,-30,100,5,108,1,-89,-104,-34,-5,-52,-69,90,127,107,-9,-112,-1,-108,53,2,-15,16,-87,-126,-83,-54,53,74,111,68,-25,-128,-9,68,99,4,71,0,89,-90,-35,-6,-41,122,30,95,-41,-10,-109,-57,83,114,23,85,15,-88,-78,-84,-52,1,-124,40,65,-66,-59,-30,-36,98,7,89,63,89,-112,-36,-3,-17,-71,88,113,79,-11,-110,-1,-110,54,55,47,75,-87,38}, 33) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,54,24,-31,-50,78,67,34,4,-6,-120,-24,-58,86,80,34,15,-24,-50,-34,-2,-46,60,124,63,20,-21,-105,54,83,-72,-45,-11,-10,112,9,85,13,-85,-84,106,-119,46,32,38,67,-98,-61,-27,-20,96,57,37,61,90,-91,-38,-1,-42,119,16,113,20,-76,-71,113,-112,41,22,45,74,-119,-54,-17,-2,103,1,72,4,-91,-115,-95,-58,-63,-66,93,122,93,-6,-97,-25,-105,49,42,52,84,-107,17,17,31,-2,-63,-75,-53,-22,-113,-28,-121,32,27,-28,-81,109,66,43,127,40,-4,-48,-82,-97,57,-40,-15,-48,117,18,108,18,-73,-104,-81,-53,41,-90}, 114) +
                        com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-53,-81,-128,-104,-115,-119,125,92,63,94,-72,87,112,83,-12,-107,-19,-111,55,48,46,74,-117,11,-86,-49,48,71,97,104,-28,-123,-35,-127,39,24,94,123,96,59,-38,-1,-2,119,16,125,20,-75,-128,-79,-42,26,-114,-27,12,-83,-124,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,11,93,123,118,-6,-97,-32,87,118,18,124,19,-75,-102,-80,-56,40,-124,-20,11,-84,-70,104,64,-57,-48,-80,-116,47,117,33,47,89,-67,92,125,66,-7,-97,-38,-106,51,30,51,84,-82,-48,-23,-49,-83,76,109,127,-23,-114,-17,-122,34,41,35,68,-98,-64,-104,-45,-99,58,11,58,94,-109,-41,-16,-57,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,6}, 36),
                        com.pp.gossiphub.Guard.d(new byte[]{35,31,112,59,-17,-35,-20,-52,70,72,61,9,-27,-51,-28,-89,112,64,39,48,16,-67,-8,-76,-115,119,24,124,86,-38,-60,-74,-100,49,96,46,0,-24,-64,-20,-54,125,71,103,7,-16,-48,-84,-49,98,79,81,48,24,-1,-49,-12,-13}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{-9,-54,35,114,40,3,20,-66,-2,-77,-110,116,74,120,88,-74,-26,-96,-110,127,88,62,14,-82,-126,-20,-84,111,68,59,71,-17,-53,-28,-121,112,78,48,59,17,-22,-46,-5,-101,119,92,119,2,-12,-60,-13,-77,97,64,35,23,-83,-61,-71,-54,69,71,36,13,-91,-14,-94,-114,116,69,17,84}, 197) +
                        com.pp.gossiphub.Guard.d(new byte[]{6,122,83,-57,-62,-75,-49,41,126,56,10,-19,-52,-17,-57,96,74,54,67,-47,-43,-95,-72,-101,61,126,34,10,-8,-53,-92,-42,61,121,50,10,-79,-4,-71,-64,45,30,126,90,-96,-120,-31,-58,68,81,55,13,-84,-12,-34,-82,-35,79,75,63,28,-4,-106}, 53)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{92,124,93,55,24,112,58,-12,-63,-67,-111,121,16,24,15,-5,-55,-93,-123,101,76,125,42,-28,-41,-73,-62,82,84,94,48,25,-68,-112,-6,-74,104,82,56,85,-60,-46,-68,-108,124,8,110,-115,42,49,42,79,-74,-57,-32,-49,100,5,112,1,-89,-104,30,-67,-38,12,90,126,127,-9,-112,-5,-108,52,53,49,86,-65,14,-83,-54,24,74,111,66,-25,-128,-11,68,99,4,109,0,89,-96,-35,-6,-41,122,31,106,-41,-10,-109,-46,-109,52,9,48,73,-94,-51,-21,-20,-86,73,110,116,38,-59,-30,-26,98,7,95,63,89,-106,17,-69,-36,33,88,113,73,-11,-110,-54,-110,54,61,47,72,-104,12,-85,-52,48,72,97,74,-27,-125,-60,-126,36,4,-75}, 188) +
                        com.pp.gossiphub.Guard.d(new byte[]{76,108,66,39,8,4,9,-20,-54,-80,-62,46,0,122,48,24,-18,-36,-93,-39,55,23,17,16,-7,-64,-14,17,-74,-125,-82,-54,11,75,108,114,-24,-128,-63,69,100,5,69,1,-90,-123,-34,-6,-15,123,28,66,24,-79,-120,-75,-46,61,82,119,84,-17,-119,-58,76,107,12,113,8,-95,-92,-91,-62,21,66,102,109,31,-72,-110,-68,-35,36,-103,56,81,-80,-43,-14,-52,114,22,79,15,-87,-86,108,42,-6,-39,-92,-98,38,-59,-30,-49,98,7,126,-1,-78,114,95,48,90,-49,-39,-69,-125,112,20,-77,-44,55,80,105,81,-19,-118,-29,-118,44,12,-51}, 172) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,114,93,61,18,118,39,-18,-40,-88,-53,43,-54,-17,-50,103,0,122,4,-92,-67,-95,-57,-8,-66,93,122,104,-6,-98,-57,-105,49,50,52,85,-65,17,-80,-55,8,77,106,67,-22,-113,-6,-121,32,48,-28,-53,-30,-121,-18,-65,-39,16,92,125,85,-7,-98,-23,-106,51,33,51,85,-100,-48,-23,-42,-83,76,108,66,-23,-113,-20,-122,34,2,-22,-62,-31,-122,-84,126,90,-35,-50,-82,-106,53,99,55,5,-77,-109,50,87,-88,-49,-23,-32,108,13,96,9,-82,-104,-90,-61,37,-125,34,71,-107,-1,-104,-11,-100,60,55,57,94,-120,-42,-14,-7,115,20,97,16,-88,-91,-83,-54,57,-118,41,78,-110,-58,-29,-44,99,5,64,0,89,-74,28}, 182),
                        com.pp.gossiphub.Guard.d(new byte[]{-12,-54,35,118,32,16,95,-71,-15,-67,-114,116,90,48,87,-63,-44,-94,-106,122,94,60,11,-76,-31,-83,-104,126,9,27,19,-25,-53,-96,-61,41,1,15,47,27,-13,-100,-117,-101,119,93,59,81,-75,-64,-68,-46,112,69,59,1,-96,-49,-92,-124,103,77,36,18,-85,-82}, 197) +
                        com.pp.gossiphub.Guard.d(new byte[]{-15,-52,33,112,86,61,22,-68,-8,-75,-112,118,68,118,90,-76,-10,-68,-108,98,72,55,77,-93,-117,-115,-116,101,84,102,12,-22,-125,-90,-109,111,111,90,50,11,-11,-102,-72,-106,115,22,33,21,-29,-110,-112,-128,127,66,52,76,-28,-40,-23,-92,104,69,46,68,-43,-61,-83,-107,-102,48,55}, 195) +
                        com.pp.gossiphub.Guard.d(new byte[]{-99,-29,-52,94,89,44,72,-96,-15,-92,-110,102,5,97,6,16,-20,-99,-117,-102,108,92,120,53,-17,-59,-75,-128,97,17,120,34,-17,-43,-20,-89,124,7,104,85,-77,-107,-19,-61,36,1,1,42,10,-14,-111,-113,-101,105,24,4,6,-16,-47,-73,-45}, 174)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-13,93,-78,-106,-100,-114,123,67,47,3,-86,-22,-70,-122,124,92,100,34,-21,-52,-32,-12,-34,82,76,62,20,-71,-24,-74,-104,112,88,116,82,113,22,85,14,-85,-110,-85,-52,35,72,97,84,-27,-125,-60,66,97,6,40,62,90,-101,-37,-4,-41,120,16,81,21,-78,-125,114,-111,54,60,46,75,-90,-53,-20,-39,-88,71,96,73,-28,-123,-4,-127,38,51,94,123,78,59,-38,-1,-2,119,16,109,20,-75,-98,-79,-41,8,-114,45,74,-104,10,-87,-50,2,70,99,123,-29,-123,-54,77,-97,56,5,60,93,-91,-39,-2,-18,118,18,89,19,-76,-92,112,-113,40,20,44,77,-90,-55,-17,-32,102,0,96,-23}, 22) +
                        com.pp.gossiphub.Guard.d(new byte[]{73,111,79,40,5,7,12,-21,-49,-77,-1,-47,61,125,54,23,-10,-104,-8,-42,82,81,62,1,-79,80,105,66,-19,-117,-52,-118,47,51,39,65,-126,4,-93,-60,6,64,25,68,29,-69,-74,-70,-33,3,87,112,75,-12,-107,-4,-111,54,11,46,74,-121,11,-86,-49,48,71,96,103,-28,-123,-44,-127,39,18,94,123,83,-5,-100,-25,88,119,16,115,20,-75,-115,-79,-41,16,78,106,107,43,107,57,24,-21,-33,-27,4,-91,-114,-95,-58,-63,-66,-15,-77,-104,113,25,14,22,-6,-64,-79,-45,-14,-105,-10,-113,40,18,44,77,-94,-55,-19,-61,-116}, 169) +
                        com.pp.gossiphub.Guard.d(new byte[]{-111,55,6,-32,-51,43,120,62,8,-17,-62,-31,-59,-28,-123,-28,-127,38,32,94,122,99,-5,-99,-34,88,119,16,109,20,-76,-65,-79,-42,16,78,106,107,-21,-116,-43,72,103,0,67,4,-91,-118,-95,-58,-51,126,27,73,-37,50,-39,-2,-39,118,18,89,19,-76,-98,-80,-55,48,77,106,126,-22,-114,-59,-121,32,29,-28,3,-91,-119,-96,-8,-43,125,27,125,-45,57,-40,-15,-27,-75,-109,-110,-121,101,95,98,58,-20,-36,-20,-54,-23,-114,-1,-122,34,41,35,68,-85,-64,-103,-31,-99,58,26,-6,25,-66,-94,-74,-45,60,83,117,124,-16,-119,-47,-115,43,38,42,79,-72,-57,-31,-18,100,5,112,-63,-32,-71,-85,-67,-38,43,90,126,121,-9,-112,-3,85}, 113),
                        com.pp.gossiphub.Guard.d(new byte[]{98,92,-79,-28,-82,-98,45,11,7,11,-4,-58,-92,-114,37,103,49,3,-5,-39,-97,-97,-108,113,27,113,89,-41,-57,-77,-101,52,99,51,31,-11,-61,-23,-51,120,68,106,8,-3,-45,-87,-56,103,76,44,15,-27,-4,-54,-13,-10}, 83) +
                        com.pp.gossiphub.Guard.d(new byte[]{-99,-32,-51,92,66,41,2,-88,-28,-87,-116,106,80,98,78,-96,-34,-45,-80,-109,59,21,121,63,-14,-37,-90,-44,122,92,113,20,-3,-63,-67,-120,100,93,39,72,-26,-56,-95,-60,119,67,49,64,62,-18,-51,-80,-126,58,86,42,87,-38,-38,-73,-104,50,103,49,3,-5,-56,-30,-31}, 175) +
                        com.pp.gossiphub.Guard.d(new byte[]{118,74,-93,-9,-78,-123,-33,57,110,40,26,-3,-36,-1,-41,112,90,38,83,-63,-59,-79,-120,107,13,14,18,-6,-56,-69,-108,38,13,9,2,-6,-127,-116,-87,-48,61,14,110,74,-80,-104,-15,-42,84,65,39,29,-68,-28,-82,-98,45,127,59,15,-20,-52,-26}, 69)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-9,65,-82,-118,-128,-118,127,71,43,15,-90,-11,-95,-115,101,84,41,49,94,-37,-50,-76,-119,109,24,17,23,-7,-40,-13,-39,49,127,63,11,-29,-116,-101,-117,103,77,43,65,-91,68,101,120,-31,-122,-127,-66,-37,54,91,124,75,-8,-112,-47,85,116,21,69,17,-73,-88,-82,-53,34,75,109,110,-24,-127,-10,69,100,5,81,1,-90,-75,-34,-5,-52,-69,90,127,84,-9,-112,-21,-108,53,30,49,86,-67,14,-83,-54,13,74,111,80,-25,-128,-23,-124,36,37,-31,0,89,-115,29,-68,-35,31,89,126,104,-10,-110,-33,94,114,23,104,15,-88,-110,-84,-51,19,73,111,106,-26,-125,-47,67,98,7,121,63,88,-79,-36,-4,-3,121,29,115,-4}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{102,2,108,-51,34,98,47,54,16,-18,-100,-12,-38,92,86,50,4,-14,-51,-13,-35,49,119,42,3,-2,-116,43,76,-91,-56,-32,-31,101,2,88,2,-90,-89,31,-66,-37,27,91,124,99,-8,-112,-37,-107,50,40,50,87,-82,-49,-24,-61,108,13,110,9,-81,-84,102,-123,34,27,34,71,-126,-1,-104,-53,-100,60,55,57,94,-72,-42,-13,-54,-77,82,119,86,-17,-120,-14,-116,44,53,41,79,-128,6,4,20,-13,-50,-72,-64,31,-72,-111,-68,-35,36,-103,-108,-104,117,94,116,37,-13,-35,-91,-118,46,-51,-22,-51,106,15,119,7,-96,-115,-92,-58,38,-85}, 134) +
                        com.pp.gossiphub.Guard.d(new byte[]{-101,61,16,-10,-41,49,102,32,18,-11,-44,-9,-49,-18,-117,-22,-117,44,22,40,64,-103,-59,-29,-28,-94,65,102,103,30,-70,-79,-69,-36,6,88,112,113,-11,-110,-49,82,113,22,73,14,-85,-124,-85,-52,59,72,97,115,37,12,-93,-60,47,64,24,83,29,-70,-108,-70,-33,38,87,112,96,-12,-108,-33,-111,54,23,-18,13,-85,-125,-86,-50,35,71,97,67,45,3,-94,-57,19,-65,-103,-100,-119,111,85,116,44,-10,-58,-14,-44,-13,-108,-23,-112,40,35,45,74,-95,-54,-17,-41,103,0,100,-60,-29,-124,-44,-128,-39,54,93,123,118,-6,-97,-57,-105,49,56,52,85,-94,-47,-9,-28,110,11,126,-53,-22,-113,-35,-121,32,21,36,68,-125,-63,-26,-9,95}, 123),
                        com.pp.gossiphub.Guard.d(new byte[]{-103,-23,-58,81,69,51,66,-90,-20,-34,-85,-109,127,83,122,41,-3,-39,-79,-128,125,93,114,55,-30,-64,-67,-103,44,109,43,5,-28,-121,-19,-59,75,83,39,15,-96,-49,-33,-77,-103,119,29,121,12,-8,-106,-76,-127,103,93,124,19,-32,-64,-93,-119,104,94,103,98}, 168) +
                        com.pp.gossiphub.Guard.d(new byte[]{43,22,119,38,-4,-41,-72,-46,82,95,38,0,-2,-116,-28,-54,76,70,34,20,-30,-35,-29,-51,33,103,90,51,14,-68,-46,-76,-39,124,69,57,5,-16,-36,-91,-97,48,78,32,9,-84,-33,-85,-103,40,102,54,21,-24,-38,-30,-114,114,63,114,50,31,-16,-102,-113,-103,123,67,48,90,-103}, 25) +
                        com.pp.gossiphub.Guard.d(new byte[]{-3,-61,44,126,57,12,-88,-128,-107,-111,101,68,39,70,-96,-7,-47,-81,-36,72,78,56,31,-14,-106,-105,-115,99,83,34,3,-81,-122,-128,-115,115,10,5,30,-87,-122,-9,-47,51,11,97,70,95,-33,-56,-88,-108,55,109,57,7,-74,-26,-92,-106,119,85,113}, 206)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-57,81,-66,-102,-112,-102,111,87,59,31,-74,-15,-79,-106,98,17,3,10,-17,-115,-120,-126,124,76,58,71,-83,-123,-117,-109,103,79,96,15,31,-13,-39,-73,-35,57,-40,-15,-20,117,18,109,18,-73,-102,-81,-56,63,76,108,109,41,-56,-31,-15,101,3,68,2,-89,-114,-33,-7,-6,124,29,106,-39,-8,-111,-59,-107,50,25,50,87,-96,15,-82,-53,32,75,108,87,-24,-127,-22,-123,34,17,-30,1,-90,-103,-34,-5,-60,123,28,117,24,-80,-79,117,-108,53,33,-15,16,-87,-85,-83,-54,20,74,110,99,42,-58,-29,-36,99,4,126,0,89,-121,-35,-5,-10,122,31,77,-41,-10,-109,-19,-109,52,29,48,72,-119,-51,-23,-49,-128}, 34) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,113,-42,55,117,58,29,-3,-63,-15,-33,47,97,53,21,-20,-49,-89,-56,40,6,2,1,-18,-47,-31,0,89,-78,-35,-5,-4,122,31,67,23,-79,-78,116,-109,52,54,48,73,-108,-51,-21,-26,106,15,83,7,-96,-101,-92,-59,44,65,102,123,30,-70,-73,123,-102,63,0,55,80,-105,-44,-11,-28,113,23,66,14,-85,-125,-85,-52,55,-120,39,64,-93,-60,-27,-35,97,7,32,62,90,-101,27,27,9,-24,-37,-81,-43,-12,-107,-2,-111,54,17,-18,-95,99,72,33,73,-34,-58,-86,-112,97,3,-94,-57,38,127,24,98,28,-67,-110,-71,-35,51,-68}, 155) +
                        com.pp.gossiphub.Guard.d(new byte[]{118,18,125,-35,50,22,3,27,-17,-54,-87,-52,42,-55,-18,-63,102,3,123,3,-91,-66,-96,-8,-7,-67,92,125,66,-7,-97,-38,-106,51,43,51,85,-106,-48,-23,-14,-83,76,109,108,-23,-114,-17,-122,35,22,35,68,-108,0,23,-66,-37,50,91,125,116,-8,-111,-7,-107,50,13,50,87,-123,-49,-23,-32,108,13,114,-55,-24,-128,-18,-123,35,8,34,70,-90,54,30,-67,-38,8,-102,-2,-71,98,66,58,89,-57,-45,-95,-41,47,-50,-21,-44,107,13,68,8,-95,-116,-91,-62,60,66,103,65,-33,-2,-101,-55,-101,60,17,56,80,-101,-43,-14,-20,114,22,93,15,-88,-99,-84,-52,1,73,110,85,38,-59,-30,-10,98,7,112,63,89,-100,-36,-3,-46,-72}, 150),
                        com.pp.gossiphub.Guard.d(new byte[]{-111,-111,-2,-87,125,75,122,94,-44,-42,-93,-101,119,91,114,53,-11,-54,-66,-51,95,78,43,73,-52,-50,-80,-128,118,3,105,65,-49,-17,-37,-77,-36,75,91,55,29,-5,-111,-11,-128,124,18,48,5,-5,-63,-32,-113,100,68,39,13,-28,-46,-21,-18}, 160) +
                        com.pp.gossiphub.Guard.d(new byte[]{-104,-25,-56,87,79,38,15,-93,-31,-82,-119,-111,109,29,115,91,-43,-63,-95,-112,115,91,116,92,-78,-10,-75,-126,125,13,37,5,-86,-51,-70,-120,118,65,43,20,-20,-127,-95,-79,-102,61,72,58,10,-71,-7,-89,-122,121,77,115,29,-29,-112,-125,-127,110,71,107,60,-24,-60,-78,-125,43,46}, 170) +
                        com.pp.gossiphub.Guard.d(new byte[]{70,-70,-109,-121,-126,117,15,105,62,-8,-54,-83,-116,47,7,32,10,-10,-125,-111,-107,97,120,91,125,62,-30,-54,-72,-117,100,22,125,57,-14,-54,-15,-68,121,0,109,94,-66,-102,-32,-56,33,6,4,17,-9,-51,-20,-76,-98,110,29,15,11,-1,-36,-68,-42}, 117)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{56,80,-79,27,116,84,-34,-48,-91,-127,109,69,108,44,-27,-38,-69,-114,118,5,12,2,-16,-61,-81,-83,-34,54,28,20,10,-4,-42,-9,-90,116,90,54,30,-74,-112,47,72,-105,-52,-19,-44,105,14,109,6,-93,-106,-93,-59,6,-128,95,120,106,-4,-100,-35,-103,62,25,54,82,-109,-45,-12,-63,-80,79,104,126,-20,-115,-32,-119,46,23,-26,-75,84,3,-94,-57,50,127,25,86,28,-67,-83,-71,-33,28,-106,53,82,-119,-46,-9,-62,111,9,74,-52,-21,-116,-49,-120,33,30,37,66,-81,-62,-26,-25,95,126,27,79,-37,-6,-97,-35,-105,48,42,52,84,-103,28,-80,-55,54,77,106,84,-22,-113,-47,-121,33,40,36,69,-105,1,-96,-7,-57,125,26,119,26,-66,-65,-73,-45,49,-66}, 216) +
                        com.pp.gossiphub.Guard.d(new byte[]{91,125,81,54,23,-74,-45,53,83,117,124,-16,-119,-2,-115,42,1,42,79,-87,-57,-32,-37,100,5,75,1,-90,-73,30,-67,-38,62,90,126,127,-9,-112,-64,-108,52,53,-15,-75,97,75,63,11,-14,-118,-26,-56,68,73,44,10,-16,-126,-18,-64,-72,123,80,47,91,122,31,116,23,-79,-78,-76,-43,9,81,119,104,46,-51,-22,-63,106,15,83,7,-96,-115,-92,-60,15,65,102,121,30,-69,-110,-69,-36,61,88,112,125,53,-44,-11,-54,113,22,77,14,-85,-70,-85,-51,4,72,97,73,-27,-126,-3,66,97,6,13,62,91,-93,-37,-4,-17,120,16,81,-43,85,67,34,29,-23,-113,46,75,-96,-53,-20,-41,-88,-21,-87,-122,111,3,20,0,-20,-22,-37,-3,28,-67,-100,-71,-34,40,86,115,92,-13,-105,-11,122}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{118,18,125,-35,50,22,28,10,-8,-56,-96,-52,42,-55,-18,-30,102,3,110,3,-92,-105,-96,-7,-42,125,27,92,-38,-7,-98,-27,-106,50,51,51,84,-68,-48,-24,-23,109,10,121,-54,-23,-114,-21,-122,35,26,35,68,-122,-64,-103,-12,-99,58,5,58,95,-96,23,126,-107,50,29,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-62,9,67,100,89,32,-1,-103,-11,-100,60,28,57,95,-79,31,117,-108,53,33,-15,-41,78,103,109,45,-2,-34,-90,-56,87,74,36,29,-92,-126,-23,0,89,-90,-35,-6,-41,122,30,89,23,-80,-87,116,50,-37,-111,-97,-95,39,13,-84,-51,38,73,111,106,-26,-125,-21,-125,36,13,32,121,71,-3,-102,-27,-102,63,8,-9,22,-77,-95,-77,-44,33,80,104,111,-19,-118,-29,75}, 150),
                        com.pp.gossiphub.Guard.d(new byte[]{8,118,87,-62,-44,-92,-45,53,125,49,26,-32,-50,-92,-53,77,70,59,20,-17,-43,-28,-85,99,83,34,48,12,-67,-105,-5,-75,105,93,57,86,-59,-43,-67,-105,125,23,111,26,-30,-116,-92,-102,108,70,103,7,-21,-64,-29,-125,116,84,80,115,14,-27,-43,-71,-41,18}, 57) +
                        com.pp.gossiphub.Guard.d(new byte[]{115,78,95,-50,-44,-65,-112,58,124,54,18,-28,-46,-83,-45,61,17,19,0,-25,-61,-65,-53,37,9,15,2,-21,-42,-28,-123,112,78,45,127,26,-17,-45,-85,-98,118,79,57,86,-72,-118,-13,-122,112,64,111,47,-3,-36,-89,-109,41,71,53,70,-55,-53,-96,-119,33,118,94,50,8,-7,-107,-48}, 65) +
                        com.pp.gossiphub.Guard.d(new byte[]{15,117,90,-54,-35,-69,-109,118,64,115,85,-35,-43,-71,-117,97,11,107,12,-26,-38,-25,-86,96,82,38,14,-95,-30,-58,-82,-100,111,72,122,81,-43,-42,-82,-43,88,69,124,81,-94,-97,-2,-60,44,13,106,29,-23,-41,-26,-62,69,106,98,32,-11,-21,-47,-3,-84,119,91,32,95,-73,-48,-70,-122,51,115,24,80,-18,-37,-71,-125,102,75,61,1,-24,-56,-28}, 60)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{64,93,115,-33,-2,-101,-38,-101,60,17,56,81,-92,-43,-14,-26,114,23,113}, 162), com.pp.gossiphub.Guard.d(new byte[]{-60,-39,-9,-93,-9,-113,-84,-80,93,118,25,63}, 38)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-16,100,5,99}, 202), com.pp.gossiphub.Guard.d(new byte[]{-20,-16,-99,-74,89,127}, 160))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{73,111,74,38,-59,-30,-59,98,7,127,63,88,-75,28,115,77,-71,-4,-74,-113,102,29}, 169), com.pp.gossiphub.Guard.d(new byte[]{-125,-13,-74,112,73,60,78,-35,-64,-86,-124}, 180))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{89,127,94,-10,-110,-14,83,114,23,118,15,-88,-110,-84,-51,34,-119,-32,-44,54,5,0,2,-5,-46,-23}, 185), com.pp.gossiphub.Guard.d(new byte[]{90,-72,-121,-126,-124,125,80,98,49,-20,-2,-48}, 105))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-27,-106,51,10,51,84,-106,-48,-23,-59,109,10,84,10,-81,-106,-89,-64,2,68,101,76,33,8,115,55,27,-7,-49,-77,-108,125,30}, 25), com.pp.gossiphub.Guard.d(new byte[]{61,-7,-55,-85,-103,101,70,47,73,-40,-53,-89,-117}, 113))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{26,-13,-56,-87,-112,104,95,55,7,-10,-36,-96}, 125).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-57,-84,-102,96,67,34,5,-18,-57,-78,-50,-104,113,78,47,18,-22,-47,-71,-123,116,90,38}, 46).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{-88,-113,96,73}, 207) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-11,97,7,56,62,91,-78,27,-70,-33,32,87,112,74,-12,-107,-32,-111,55,40,46,75,-103,-53,-19,-28,104,1,89,-59,-28,-123,-41,-127,38,47,94,123,66,59,-38,-1,-48,119,17,82,20,-75,-75,112}, 36), com.pp.gossiphub.Guard.d(new byte[]{-21,-85,-61,101,64,45,58,94,-18,-39,-73,-97,122,76,50,18,-76}, 165)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-17,-106,50,51,51,84,-68,16,-81,-56,61,76,109,85,-23,-114,-1,-122,34,41,35,68,-98,-64,-104,-43,-99,58,11,-6,25,-66,-114,-74,-45,14,83,117,124,-16,-119,-43,-115,43,44,-28,-57,38}, 25), com.pp.gossiphub.Guard.d(new byte[]{-64,-44,-93,-101,97,95,37,5,-19,-119,-81,-122,107,64,100,16,-29,-41,-91,-15,-48,51}, 146))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-71,-64,-104,-39,-99,58,22,-6,25,-66,-101,-74,-46,25,83,116,94,-16,-119,-16,-115,42,62,42,79,-114,-57,-32,-49,-92,67,100,88,-32,-71,-92,-67,-37,22,90,127,99,-9,-111,-46,90,-67,-100}, 195), com.pp.gossiphub.Guard.d(new byte[]{12,12,-17,-64,-93,-121,111,7,51,21,-92,-60,-93,-116,101,63,77,60,10,-2,-108,-9,-42}, 78)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{76,-15,-40,-77,-85,-101,112,19,57,19,-9,-105,-92,-125}, 99), com.pp.gossiphub.Guard.d(new byte[]{-96,-35,-76,-97,127,79,36,71,-1,-60,-84,-118,44,81,52}, 143), com.pp.gossiphub.Guard.d(new byte[]{3,56,8,-32,-58,-24,-107,112}, 44), com.pp.gossiphub.Guard.d(new byte[]{-5,-128,103,30,50,6,-32,-126,-65,-98}, 212),
                com.pp.gossiphub.Guard.d(new byte[]{49,75,57,21,-2,-42,-86,-40,116,92,58,92,-31,-60}, 30), com.pp.gossiphub.Guard.d(new byte[]{-68,-42,-80,-124,110,1,44,8,-23,-123,-94,-101,114,9,39,13,-19,-115,-78,-107}, 147), com.pp.gossiphub.Guard.d(new byte[]{-119,-95,-123,119,67,110,1,27,-4,-110,-67,-117,53,91,49,25,-71,-58,-95}, 166), com.pp.gossiphub.Guard.d(new byte[]{-33,-66}, 172)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{102,65}, 21);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{86,49}, 37).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{111,59,31,-23,-35,-12,-106,118,91,54,26,-70,-64,-66,-126,62,64,63,49,-31,-60,-69,-75,122,73,49,3,-38,-58,-94,-127,106,85,79,45,82}, 64) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-66,-44,-82,-102,108,3,47,11,-3,-55,-24}, 145) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{59,23,-80,-12,-18,-52,44,6,46,73,-81}, 82) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-118,-20,-74,49,9,60,15,-29,-53,-28,-122,97,73,47,127,89,-45,-13,-124,-72,88,123,28,35,-59,-109,-24,-46,116,72,38,26,-83,-100,-16,-54,111,65,77}, 173) +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-32,-108,-98,-95,89,1,124}, 130) + dDir + com.pp.gossiphub.Guard.d(new byte[]{71,117}, 96) +
                com.pp.gossiphub.Guard.d(new byte[]{97,121,89,-73,-101,-79,-44,49,22,21,49,-37,-17,-110,-88,41,10,20,72,-95,-128,-27,-96,66,118,0,63,59,-93,-102,-13,-97,123,77,57,88,-29,-58,-79,-127,61,1,127}, 58) + pkg + com.pp.gossiphub.Guard.d(new byte[]{89,-105}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-38,-5,-95,57,25,119,91,-15,-108,-15,-42,85,113,27,47,-46,-24,-23,-54,84,19,103,18,-19,-63,-83,-62,100,67,87,49,93,-69,-11,-107,-90,95,118,27,48,-77,-120,-14,-108,104,70,58,77,-68,-112,-22,-113,97,45}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-55,110,72,52,6,-31,-114,-79,-107,111,111,30,122}, 171) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-89,-65,-128,-14,-104,126,76,118,22,-30,-38,-71,-44,33,12,119,65,-123}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-98,-78,40,16,123,1,-27,-47,-69,-50,32,79,107,79,-4,-110,-30,-127,37,6,103,38,-64,-12,-2,-127,-71,62,27,104,71,-73,-45,-77,-125,59,93,39,29,-4,-122,-60}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{33,-71,-107,-77,-42,50}, 122) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-70,-57,-69,-109,99,85,43,49,-3,-34,-82,-116,122,15,103,59,-91,-126,-27,-62,98,80,31,115,28,-6,-101,-3}, 149) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-118,-73,-117,99,83,37,59,33,-19,-50,-66,-100,106,23,121,81,-75,-106,-9,-74,80,100,14,49,-55,-125,-72,-126,104,90,34,2,-38,-44,-79,-121,103,83,16,124,93,-82,-123,-11,-99,125,65,121,27,-31,-33,-66,-47,108,83,110,25,-2,-34,-81,-29}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{-105,-53,39,77,104,64}, 204) + bDir + com.pp.gossiphub.Guard.d(new byte[]{58,82,58,30,-12,-61,-24,-50,80,12,109,76,-87,-53,-73,-58,40,69,37,66,-90}, 21) + bDir + com.pp.gossiphub.Guard.d(new byte[]{101,15,-31,-53,-93,-106,43,13,101,65,-94,-69,-6,-100,-88,90,101,29,87,-15,-33,-71,-111,96,29,115,80,-67,-112,-30,-120,110,92,102,6,-14,-54,-87,-60,127,94,97,20,13,-21,-40,-42}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{10,80,-94,-64,-19,-50,47,127,0,44,-91,-122,-104,-60,37,4,97,3,23,-15,-54,-78,-37,55,107,120,83,-61,-4,-112,-45,48,21,20,46,-38,-20,-109,-81,37,90,32,6,-12,-64,-96,-68,114,83,37,57,13,-65,-100,-7,-34,93,121,3,55,-54,-16,-4,-108,120,92,42,29,-81,-116,-7,-44,38,76,34,16,-86,-54,-74,-114,109,0,67,34,93,-24,-55,-81,-100,18}, 81) +
                com.pp.gossiphub.Guard.d(new byte[]{-13,-57,-93,-126,104,11,125,94,-71,-121,-28,-63,64,98,22,32,-33,-37,-111,-82,-108,122,72,60,28,-56,-58,-89,-111,117,65,115,80,-83,-118,-119,-83,95,107,22,44,-88,-64,-84,-120,102,81,99,64,77,-96,-110,-72,-98,108,22,54,2,-6,-39,-12,-113,110,17,36,29,-5,-56,-58}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-59,-95,-124,110,9,126,81,-74,-123,-26,-57,70,96,20,30,33,-39,-109,-88,-110,120,74,50,18,-54,-60,-95,-105,119,67,109,65,-89,-126,-77,-121,101,8,117,88,-86,-64,-90,-108,46,78,74,50,17,-68,-57,-90,-39,108,69,35,16,-98}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{-20,-53,-81,-119,37,3,17,39,-46,-12,-16,-116,-72,67,116,17,94,-110}, 137)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-59,-31,-21,-97,-94,88,6,125}, 129) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-13,-7}, 212) +
                com.pp.gossiphub.Guard.d(new byte[]{-61,-105,-9,-43,57,87,114,83,-76,-21,-113,-71,77,116,14,75,-88,-6,-26,-61,34,3,6,32,-44,-34,-31,-103,-63,60,21,61,25,-29,-41,-6,-127,96,87,35,95,-65,-127}, 152) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-121,-75}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{115,95,120,44,-74,-108,-12,-34,118,17,114,75,-54,-20,-104,-86,85,109,106,71,-37,-98,-28,-105,106,68,46,127,27,-2,-44,-76,-38,62,118,24,41,-46,-11,-98,-73,54,11,111,11,-11,-59,-65,-54,57,19,103,0,-20,-82}, 26) +
                com.pp.gossiphub.Guard.d(new byte[]{14,-10,-102,-12,-118,113,22,114}, 124) + bDir + com.pp.gossiphub.Guard.d(new byte[]{116,82,-73,-106,-17,-125,102,72,34,24,-87,-123,-73,-58,34}, 83) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-81,-20,-42,-68,-114,126,94,6,8,-27,-45,-77,-121,52,18,118}, 128) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-111,-69,-107,119,95,42,95,-99}, 190) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-64,-46,122,29,126,95,-34,-8,-116,-74,73,113,123,0,-6,-48,-94,-118,106,114,60,25,-17,-49,-69,-59,38,120,100,69,-92,-127,-93,-81,-34,48,93,61,90,-69,-100,-109,-73,65,117,12,54,-66,-61,-89,-113,127,73,47,53,-7,-38,-94,-128,118,11,109,64,-95,-121}, 193) + bDir + com.pp.gossiphub.Guard.d(new byte[]{59,64,58,16,-30,-54,-86,-78,124,89,47,15,-5,-120,-31,-59,54,29,109,5,-27,-23,-111,-77,-119,119,86,121,4,-21,-106,-95,-122,102,87,91}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{96,122,84,-4,-105,-12,-47,80,114,6,48,-49,-21,-31,-117,101,71,47,26,-86,-121,-101,-59,34,5,98,2,-16,-65,-109,-68,-102,59,24,125,60,-42,-30,-108,-85,87,29,55,25,-29,-53,-66,-61,37,8,105,79}, 59) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-4,-108,120,92,42,29,-94,-117,-21,-40,55,7,35,3,-13,-117,-83,-105,109,76,31,34,1,-68,-49,-88,-116,125,61}, 211) +
                com.pp.gossiphub.Guard.d(new byte[]{36,3,23,-15,-99,-5,-71,91,122,19,34,-58,-22,-101,-72,53,59}, 65)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{91,-10}, 118), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{3,55,-42,-103,-30}, 70)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{46,-54,-23,-126,-67,87,121,10,47}, 108))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{107,-118,47,16,39,65,-126,-60,-27,-49,-95,64,25,114,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-57,-111,54,41,46,75,-90,11,-86,-49,48,71,96,78,-28,-123,-16,64}, 75), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{13,63,10,-4,-52,-24,-123,103,70,47,6,-26,-127,-75,-81,-33}, 45))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{53,-61,-10,-112,-84,80,100,31,16,53}, 103))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,100,27,-67,-66,-72,-47,59,-107,52,85,-94,-47,-10,-48,110,11,116,11,-83,-92,-88,-63,25,69,99,104,-30,-121,-16,127,-98,59,4,59,92,-78,-40,-15,-60,-76,-108,51,84,-98,-48,-23,-8,109,10,99,-54,-23,-114,-48,-122,34,35,35,68,-81,0,-33,-8,-18,124,29,112,25,-65,-80,-74,-45,60,-109,50,87,-123,-49,-24,-35,108,12,75,9,-82,-113}, 158), com.pp.gossiphub.Guard.d(new byte[]{-98,-115,125,79,105,26,-30,-43,-79,-117,113,71,37,65,95,-46,-36,-87,-107,121,81,120,16,-9,-40,-79,-45,124,94,39}, 205))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{32,-62,-13,-119,-85,74,99,18,54}, 110))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-106,-49,-24,-6,108,12,77,-55,-24,-127,-22,-123,35,46,34,71,-81,-1,-104,-29,-100,61,47,57,94,-111,-42,-13,-34,-77,82,119,88,-17,-120,-14,-116,45,2,-24}, 210), com.pp.gossiphub.Guard.d(new byte[]{-42,-40,-10,-105,117,80,57,4,-32,-113,-88,-126,121,69,46,73,-15,-62,-78,-59,-26,-93,-42,65,-12,-2,-50,-3,-66,122,89,50,13,-25,-106,-77,-99,97,65,37}, 152))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{104,10,59,-60,-29,-116,-91}, 38))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,71,15,-87,-86,-84,-51,36,73,110,120,-26,-125,-5,67,98,7,71,63,88,-75,-36,-3,-62,121,31,90,22,-77,-85,-77,-44,35,-112,47,72,-95,-52,-19,-44,-87,72,97,105,-27,-126,-42,-126,39,12,95,120,67,-4,-99,-22,89,120,17,69,21,-78,-103,-78,-42,23,79,104,69,44,-53,-20,-4,104,1,118,5,-94,-99,98,-127,38,55,94,122,123,-5,-100,-34}, 146), com.pp.gossiphub.Guard.d(new byte[]{122,61,22,-1,-103,-68,-106,98,84,116,21,-3,-35,-76,-118,124,13,34,4,-2,-119,-82,-120,115,75,32,67,-86,-50,-80,-70,-112,61,91,58,23,-4,-104,-72,-104,118,81,115,20,-8,-62,-68,-102,36}, 61))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-90,-43,-13,-14,114,23,79,-49,-18,-117,-26,-117,44,23,40,65,-74,-59,-30,-51,98,7,127,63,88,-85,-36,-3,-46,-71,88,113,80,-11,-110,-20,-110,55,24,-17,-58}, 216) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{111,51,20,-18,-103,-88,-110,100,88,61,0,-31,-40,-65,-127,46,95,41,26,-1,-64,-70,-126,98}, 61))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{-25,-108,127,86,48,6,-17,-114,-94,-74,-112,50,79,46}, 200), com.pp.gossiphub.Guard.d(new byte[]{57,70,45,0,-26,-44,-67,-64,118,79,37,5,-91,-38,-67}, 22), com.pp.gossiphub.Guard.d(new byte[]{100,25,-21,-63,-87,-55,118,81}, 75), com.pp.gossiphub.Guard.d(new byte[]{58,71,38,93,-13,-39,-95,-63,126,89}, 21),
            com.pp.gossiphub.Guard.d(new byte[]{25,35,17,-3,-42,-66,-126,32,76,36,2,-92,-39,-68}, 54), com.pp.gossiphub.Guard.d(new byte[]{62,84,46,26,-20,-125,-86,-114,107,7,44,21,-16,-117,-95,-117,111,15,76,43}, 17), com.pp.gossiphub.Guard.d(new byte[]{-68,-42,-80,-124,110,1,44,8,-23,-123,-88,-104,40,68,44,10,-84,-47,-76}, 147), com.pp.gossiphub.Guard.d(new byte[]{-23,-52}, 154)
        };
        for (String sp : suPaths) {
            try {
                if (!com.pp.gossiphub.Guard.d(new byte[]{61,24}, 78).equals(sp) && !new java.io.File(sp).exists()) continue;
                Process p = Runtime.getRuntime().exec(new String[] { sp, com.pp.gossiphub.Guard.d(new byte[]{99,14}, 78), com.pp.gossiphub.Guard.d(new byte[]{-12,-40}, 157) });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                p.waitFor();
                if (sb.toString().contains(com.pp.gossiphub.Guard.d(new byte[]{57,2,-18,-108,-8}, 76))) return sp;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private volatile boolean identityResetRunning = false;

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{64,41,22,-9,-54,-78,-119,97,109,92,50,14}, 39)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,105,-27,-126,-60,66,97,6,32,62,90,-99,-37,-4,-53,120,17,73,21,-78,-116,114,-111,54,3,46,74,-127,-53,-20,-58,104,1,106,5,-94,-102,-94,-57,62,127,24,109,-36,-5,-100,-52,-104,49,6,53,82,-73,-46,-10,-9,-81,-23,-94,-97,120,67,57,72,-49,-57,-73,-122,108,80,97,-128,-39,44,93,122,69,-6,-97,-33,-105,48,13,52,84,-107,-47,-10,-57,110,10,65,11,-84,-111,104,-121,32,32,36,68,-113,-63,-26,-16,-98,59,2,59,92,-116,-40,-16,-5,117,18,76,18,-73,-113,-81,-56,32,-116,43,76,-84,-56,-31,-40,101,2,86,2,-89,-124,-33,-7,-6,-68,91,124,64,-8,-111,-6,-107,51,52}, 168), com.pp.gossiphub.Guard.d(new byte[]{30,24,-2,-56,-94,-120,123,66,102,34,-21,-48,-79,-120,112,63,118,60,14,-7,-43,-85,-40,123,95,54,17,-3,-63,-76,-48,123,65,109,25,-27,-58,-90,-117,108,6,7,5,-19,-126,-121,-119,-121}, 78))));
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,16,84,117,109,-15,-105,-60,78,109,10,103,10,-82,-91,-89,-64,42,68,101,92,-31,-122,-105,126,-99,58,16,58,95,-89,-41,-16,-32,116,20,95,17,-74,-105,110,-115,42,56,-22,9,-82,-122,-90,-61,59,67,100,76,-32,-71,-128,-67,-38,28,90,127,64,55,-42,-13,-60,115,20,110,16,-87,-106,-83,-53,12,74,111,119,39,14,23,11,-20,-42,-24}, 87), com.pp.gossiphub.Guard.d(new byte[]{-26,-37,65,85,35,82,-48,-59,-69,-127,45,110,42,4,-87,-18,-82,-98,37,12,17,13,-18,-44,-106}, 215))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-27,-71,-102,96,19,-78,-41,54,79,104,82,-20,-116,-43,-119,47,32,-26,5,-94,-90,-94,-57,31,127,25,86,28,-67,-108,-71,-33,16,86,115,107,-13,-108,-18,-112,41,59,45,74,-90,-54,-17,-42,103,0,105,4,-92,-91,97,-128,-39,38,93,122,87,-6,-97,-51,-105,48,10,52,85,-119,-47,-9,-18,-82,77,106,91,-22,-113,-9,-121,32,29,36,68,-123,-63,-26,-64,94,125,26,98,26,-65,-94,-73,-47,24,84,117,105,-15,-105,-56,84,-121}, 183) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-78,-13,80,111,8,90,12,-84,-83,-87,-50,41,-122,37,66,-94,-62,-26,-25,-97,56,34,60,93,-92,21,120,36,-59,-12,-99,-73,50,25,17,1,-22,-33,-93,-126,110,9,1,35,-81,-119,-28,-94,102,1,9,27,82,-67,-3,-85,-118,74,93,35,63,-15,-108,51,84,-126,16,31,2,-20,-43,-21,-83,104,69,34,21,-91,68,101,119,-31,-121,-78,-66,-37,51,91,124,71,-8,-111,-32,-107,49,23,-40}, 19) +
                com.pp.gossiphub.Guard.d(new byte[]{69,70,71,36,98,44,5,-14,-16,-41,-71,-36,35,17,121,-104,49,29,53,83,-104,-46,-9,-40,111,9,74,-52,-21,-116,-7,-120,33,25,37,66,-69,-62,-26,-25,-97,56,34,60,92,-99,-39,-2,-57,-74,85,114,89,-14,-105,-32,79,-87,-1,-87,-119,101,70,60,71,-42,-51,-85,-115,103,1,14,48,9,-70,-100,59,92,-65,-40,-15,-55,117,19,76,18,-74,-73,111,-114,43,35,43,76,-100,-56,-31,-54,101,2,125,2,-89,-112,31,-66,-37,44,91,124,70,-8,-111,-18,-107,51,62,50,87,-113,-49,-24,-45,108,13,122,9,-81,-86,-90,-61,27,-125,34,71,-107,-1,-104,-19,-100,60,59,57,94,-65,22,-75,-46,28,82,119,92,-17,-120,-49,76,107,12,97,8,-95,-126,-91,-61,2,66,103,72,-33,-2,-101,-39,-101,61,52,56,81,-71,-43,-14,-51,114,23,69,15,-88,-109,-84,-51,3,73,110,79,-26,-126,-55,-125,36,62,32,120,121,61,123,62,23,-22,-104,-21,-53,53,0,99,66,-79,80,105,125,45,105,37,15,-5,-49,-66,-58,57,25,99,81,-79,-112,-97,62,91,-84,-37,-4,-57,120,17,64,21,-77,-78,-78,-41,56,79,107,73}, 167),
                com.pp.gossiphub.Guard.d(new byte[]{16,2,-10,-64,-88,-124,103,71,35,11,-85,-40,-84,-101,98,82,54,68,-30,-41,-75,-113,-110,127,73,53,24,-5,-43,-76,-114,54,67,61,18,-78,-29,-65,-128,122,23,70}, 85) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-65,-4,93,-37,-38,-73,-100,56,67,36,20,-9,-42,-95,-35,48,124,29,44,-59,-17,-22,-63,73,73,34,23,-21,-54,-90,-63,73,91,23,113,92,-38,-34,-7,-79,83,26,117,53,-29,-62,-126,-107,123,103,41,76,-83,-118,-103,-124,102,95,101,35,-30,-49,-92,-109,-33,125,92,63,19,-1,-105,-46}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-60,-59,-58,-93,-19,-81,-64,-66,112,89,46,20,-13,-35,-8,-49,61,25,116,7,-13,-63,-16,-56,92,72,46,4,-27,-35,-24,-73,110,74,42,6,-94,-17,-81,-88,-39,61,93,61,14,-4,-54,-9,-124,112,71,54,6,-79,-60,-96,-50,108,79,63,3,-1,-55,-77,-125,37,80,43,7,-95,-50,-38,-87,-35,93,85,62,11,-9,-34,-78,-43,93,119,126,81,-15,-63,-86,-51,103,78,47,25,-88,-32,-93,-120,119,3,126,92,-96,-85,-114,-19,-36,61,26,28,22,-14,-60,-78,-115,51,14,108,80,-68,-98,-3,-62}, 38)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-46,-106,51,43,51,85,-102,16,-81,-56,61,76,109,85,-23,-114,-1,-122,34,35,35,68,-98,0,-33,-8,-53,124,28,91,25,-66,-121,-74,-46,21,-109,50,87,-87,-49,-24,-9,108,12,71,9,-82,-68,-90,-62,3,-115,-20,-49}, 25), com.pp.gossiphub.Guard.d(new byte[]{79,79,59,11,-20,-34,-72,-110,52,82,39,5,-1,-62,-81,-103,101,72,106,27,-25,-56,-78,-59,118,70,49,4,-12,-79,-112,-13}, 28)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        final Button btnRebootNow = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-89,-117,108,86,97,48,23,-15,-45,-71,-37,84,86,47,87,-66,85,114,91,-14,-105,-12,-113,41,44,44,77,-94,9,1,35,-90,69,98,121,-30,-121,-2,-65,-40,47,92,124,123,57,-40,-15,-29,117,18,99,18,-73,-108,-81,-55,10,-116,43,76,-71,-56,-31,-39,101,2,123,2,-90,-83,-33,-8,-30,124,29,100,25,-66,-121,-74,-46,25,83,116,110,48,-49,-24,-8,108,13,122,9,-81,-90,-90,-61,44,-118}, 135), com.pp.gossiphub.Guard.d(new byte[]{69,83,55,27,-4,-58,-15,-96,103,65,35,9,-85,-28,-90,-97,39,14,4,20,-13,-50,-72,-64,-79,123,74,124,58,-12,-35,-86,-104,127,81,116,58,-42,-104}, 23))),
                0xFF059669, 0xFF047857, v -> {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-3,-107,51,56,50,87,-72,15,-82,-53,60,75,108,86,-24,-127,-2,-123,35,46,34,71,-97,-1,-104,-29,-100,61,10,57,95,-102,-42,-13,-21,-77,82,119,73,-17,-120,-41,-116,44,39,41,78,-100,-58,-30,-29,-83,-116,-17}, 24), com.pp.gossiphub.Guard.d(new byte[]{60,-24,-50,-92,-123,125,65,41,1,-91,-64,-90,-108,104,67,90,126,9,-13,-101,-69,-119,104,91,47,85,-6,-42,-91,-47,81,65,42,31,-29,-62,-82,-55,65,99,104,75,-86}, 110)));
            new Thread(() -> {
                String suBin = findSuBinaryPath();
                if (suBin == null) suBin = com.pp.gossiphub.Guard.d(new byte[]{73,44}, 58);
                try {
                    Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-124,-85}, 169), com.pp.gossiphub.Guard.d(new byte[]{91,49,5,-91,-44,-84,-107,100,82,31,44,24,-2,-44,-75,-115,56,75,42,85,-26,-42,-80,-98,127,91}, 40) });
                } catch (Throwable ignored) {}
            }).start();
        });
        btnRebootNow.setVisibility(View.GONE);

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,57,62,91,-80,-37,-4,-57,120,17,102,-43,-12,-107,-30,-111,54,16,46,75,-76,-53,-19,-18,104,1,89,-59,-28,-123,-41,-127,38,47,94,122,125,-5,-100,-15,88,-65,-28,-70,-101,103,27}, 129), com.pp.gossiphub.Guard.d(new byte[]{-3,-85,-64,94,94,36,73,-55,-46,-78,-118,36,97,35,15,-96,-39,-41,-91,-36,51,104,54,23,-29,-97}, 175))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset, btnRebootNow));

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,56,83,116,89,-16,-120,-61,-115,42,12,-22,9,-82,-78,-90,-61,52,67,101,96,-32,-71,-106}, 86), com.pp.gossiphub.Guard.d(new byte[]{48,-2,-34,-93,-118}, 115)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(9), dp(12), dp(9));

        box.addView(btnRebootNow);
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

        // Automatically execute full root ban reset immediately on open
        runIdentityResetTool(tvLog, btnRunReset, btnRebootNow);
    }

    private void runIdentityResetTool(final TextView tvLog, final Button btnRun, final Button btnReboot) {
        if (identityResetRunning) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,105,24,-79,-119,-75,-46,43,82,118,119,-17,-120,-46,76,107,12,78,8,-95,-126,-91,-62,60,66,103,78,31,-72,-102,-68,-36,23,89,126,88,-10,-110,-45,83,114,23,74,15,-88,-97,-84,-51,17,73,111,96,42,5,-92,-59,13,65,102,74,30,-69,-93,-69,-35,24,-104,55,80,-112,-44,-11,-40,113,23,72,14,-85,-71,-85,-51,4,72,97,81,-27,-126,-3,66,97,6,42,62,91,-84,-37,-3,-8,120,17,126,-37,58,29}, 155), com.pp.gossiphub.Guard.d(new byte[]{-61,-43,-68,-117,121,12,42,6,-5,-51,-90,-126,124,4,42,12,-95,-48,-51,-79,-102,110,94,41,10,-76,-105,-90,-103,113,82,33,20,-80,-40,-81,-124,120,5,100,71}, 145)));
            return;
        }
        identityResetRunning = true;
        btnRun.setEnabled(false);
        if (btnReboot != null) btnReboot.setVisibility(View.GONE);
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,117,-17,-120,-46,-116,44,33,-23,8,-95,-106,-91,-62,60,66,103,88,31,-71,-70,-68,-35,5,-103,56,81,-81,-43,-14,-23,114,22,93,15,-88,-74,-84,-52,13,-119,-32,7,-95,-114,105,-125,37,6,32,120,88,61,-36,-3,-62,121,31,80,22,-77,-95,-77,-43,22,80,105,70,-19,-117,-58,-118,47,9,-18,-56,43,10}, 178), com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,48,-28,-45,-38,-86,-119,117,85,61,89,-39,-37,-70,-43,93,119,33,81,-72,-102,-29,-36,60,88,99,71,-90,-119}, 199)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{0,4,-2,-63,-89,-125,107,11,57,8,-18,-62,-26,-105,107,76,54,65,-29,-13,-37,-68,-110,110,74,121,80,-7,-39,-11,-107,99,66,113,5,-31,-57,-93,-97,127,75,37,4,-82,-120,-21,-54}, 82));
        tvLog.setTextColor(0xFF0F172A);
        new Thread(() -> {
            String suBin = findSuBinaryPath();
            if (suBin == null) suBin = com.pp.gossiphub.Guard.d(new byte[]{23,-10}, 100);
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,44,5,13,-7,-40,-69,-102,119,92,43,89,-15,-38,-89,-128,123,65,56,14,-4,-49,-93,-103}, 197);
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-115,-9,-44,125}, 168), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{74,114,31,74,-79}, 26) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-27,-21}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{95,117,24,49,-59,-23,-109,-41,46}, 17) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{72,-124}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-20,-128,-68,77,116,20,98,90,-75,-43,-65,-38,43,6,120,18,-16,-62,-4,-100,100,92,35,71,-121}, 134) +
                com.pp.gossiphub.Guard.d(new byte[]{118,85,32,23,-79,-110,-21,-69,68,104,20,37,-36,-4,-27,-58,108,74,99,72,-93,-43,-42,-70,-64,44,25,112,80,-72,-116,-19,-43,62,26,114,20,-13,-57,-95,-51,43,101,5,54,-38,-24,-119,-79,91,118,11,37,-80,-72,-123,-3,-103,99,83,45,88,-90,-115,-18,-44,118,65,48,19,-123}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-71,-45,116,94,34,12,-21,-128,-65,-97,101,89,104,69,-94,-11,-113,-92,32,1,126,112,26,-8,-54,-12,-108,108,84,59,86,-89,-118,-11,-61,27}, 181) +
                com.pp.gossiphub.Guard.d(new byte[]{32,2,-82,-50,-96,-114,107,91,104,69,-94,-11,-113,-92,32,1,126,112,26,-8,-54,-12,-108,108,84,59,86,-89,-118,-11,-61,27}, 80) +
                com.pp.gossiphub.Guard.d(new byte[]{47,17,-69,-105,-85,-98,55,20,122,16,-14,-58,-80,-33,122,93,40,30,-44,-50,-84,-57,55,9,97,52,-56,-27,-29,-49,-43,62,15,98,84,-2,-36,-82,-40,120,64,56,31,-78,-51,-84,-49,122,95,57,14,-128}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-52,-32,-14,-116,123,28,121,85,-22,-36,-76,-105,103,80,124,51,-1,-44,-67,-127,100,72,100,14,-24,-36,-90,-55,33,116,8,37,-93,-128,-99,-15,-114,104,84,40,24,-1,-46,-7,-112,121,70,62,16,-28,-54,-86,-62,60,4,11,7,-20,-43,-87,-116,96,12,38,0,-12,-2,-111,-7,-84,80,125,123,88,-75,-103,-90,-112,112,83,35,20,-96,-17,-93,-120,121,69,32,12,-88,-53,-96,-128,106,67,110,68,47,-43,-6,-2,-37,56,22,43,3,-7,-57,-75,-108,119,30,53,2,-5,-63,-83,-97,111,77,103,87,-87,-28,-86,-121,112,78,41,59,81,-16,-39,-65,-109,120,23,115,38,-34,-13,-15,-46,35,14,96,10,-24,-38,-28,-124,124,68,43,70,-7,-40,-29,-106,115,85,90,84}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-57,-71,-45,63,67,54,79,-95,-34,-88,-120,107,91,44,72,-88,-56,-83,-128,112,78,38,42,16,-73,-100,-12,-119,125,91,54,4,-15,-101,-3,-97,116,66,40,11,-22,-51,-90,-113,122,2,103,73,-10,-64,-96,-125,115,68,16,112,26,-13,-56,-87,-112,104,29,118,90,-25,-41,-79,-112,98,75,97,44,-30,-49,-72,-122,97,67,105,1,-27,-41,-93,-50,46,114,87,62,14,-12,-36,-84,-106,61,22,122,7,-9,-47,-80,-126,107,1,9,3,-24,-33,-92,-115,105,82,54,75,-83,-49,-88,-125,-115,113,91,41,21,-80,-103,-22,-55,57,81,49,5,-67,-33,-91,-125,98,13,48,23,-86,-35,-70,-110,99,47}, 181) +
                com.pp.gossiphub.Guard.d(new byte[]{43,14,-28,-60,-22,-50,83,104,13,56,-92,-32,-82,-124,97,109,91,57,92,-4,-37,-76,-99,55,82,52,0,-14,-110,-9,-48,106,86,57,9,-7,-60,-88,-124,39,82,55,5,-32,-57,-78,-64,-41,95,109,23,91,-68,-103,-105,-75,84,21,39,18,-12,-44,-7,-56,4}, 78) +
                com.pp.gossiphub.Guard.d(new byte[]{54,-64,-24,-1,-59,40,120,91,41,12,-23,-43,-87,-40,101,89,123,22,-26,-37,-67,-108,33,88,40,30,-8,-61,-90,-122,41,85,33,15,-93,-112,-1,-49,-101,123,75,115,21,-17,-43,-76,-34,28}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{98,3,46,-57,-23,-15,-52,37,77,41,19,-25,-118,-73,-102,113,85,37,50,81,-24,-49,-66,-120,106,23,103,89,-26,-47,-89,-122,120,94,40,29,-46,-33,-72,-117,96,76,105,30,-24,-56,-28,-24}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{15,40,-37,-16,-100,-88,82,122,26,54,-81,-127,-38}, 92) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-30,-25,-20,-91,33,31,114,26,-9,-38,-69,-108,122,87,114,92,-26,-113,-81,-113,116,25,50,4,-28,-121,-12,-37,43,71,39,23,-81,-15,-53,-79,-112,59,70,37,88,-14,-43,-67,-101,51,21,126,3,-10,-35,-71,-119,102,5,43,1,-23,-119,-92,-122,123,16,57,13,19,-71,-108,-42}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{30,87,-59,-31,-102,-36,36,55,93,50,17,-10,-37,-73,-100,55,27,35,84,-21,-33,-67,-62,110,76,53,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-64,-125,98,29,57,24,-14,-42,-8,-48,57,70,45,0,-26,-44,-67,-64,108,68,34,68,-14,-60,-92,-43,103,71,60,68,-85,-85}, 70) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-54,-21,-79,41,5,33,70,-89,-128,-112,-79,64,105,123,124,93,-63,-128,-6,-115,112,82,56,127}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{64,95,-9,-37,-4,-109,127,88,60,87,-69,-42,-12,-57,50,19,116,60,-35,-20,-123,-81,40,9,122,89,-87,-63,-95,-107,45,79,53,51,18,-67,-64,-5,-99,107,93,39,86,-72,-43,-94,-46,54,113,13,54,-86,-116,-19,-52,41,115,103,75,-3,-124,-31,-58,64,98,103,108,37,-66,-101,-121,-39,62,17,118,46,-76,-98,-86,-47,50,11,22,95,-51,-23,-110,-53,40,122,125,69,-16,-53,-89,-113,10}, 96) +
                com.pp.gossiphub.Guard.d(new byte[]{-75,-108,-13,-46,51,20,14,44,-43,-98,-109,-56,41,10,99,53,-42,-27,-118,-90,35,0,16,58,28,-24,-38,-11,-107,119,84,55,25,-69,-57,-65,-127,63,112,61,30,-19,-62,-82,-57,112,74,42,69,-74,-99,-19,-123,101,105,17,51,9,-9,-42,-45}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-63,32,63,87,59,92,-4,-56,-68,-120,55,27,36,84,-79,-106,-127,-69,72,12,109,67,-17,-53,-67,-119,40,74,42,7,-30,-50,-18,-108,-110,110,18,3,8,-23,-40,-79,-109,56,77,57,31,-78,-125,-18,-64,106,72,58,68,-28,-36,-92,-117,61,5,48,11,-25,-49,-54}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{76,-85,-118,-23,-56,39,85,32,0,-93,-113,-88,-64,-35,49,25,12,48,-35,-106,-85,-40,96,84,56,6,-9,-116,-116,-51,85,115,16,73,-41,-125,-108,-59,41,83,37,15,-9,-60,-3,-125,-36,57,114,30,45,-58,-16,-110,-82,73,22,124,21,-86,-112,-32,-54,93,103,12,69,-6,-121,-93,-125,99,69,54,14,-11,-10,-34,-78,-120,121,6,6,91,-61,-23,-118,-41,73,25,14,83,-65,-53,-85,-117,109,94,38,29,-34,-58,-86,-112,97,30,30,67,-92,-47,-5,-118,-93,83,127,1,36,-75,-103,-78,-42,51,29,53,17,-5,-49,-30,-128,100,73,40,4,-88,-46,-88,-108,44,125,50,19,30,-9,-39,-14,-125,119,85,120,69,-88,-102,-80,-106,100,30,62,26,-30,-63,-20,-105,118,9,60,21,-13,-64,-50}, 108) +
                com.pp.gossiphub.Guard.d(new byte[]{58,25,120,87,-74,-107,-10,-41,74,3,17,45,-42,-113,-20,-60,110,72,60,6,-87,-55,-85,-128,99,77,111,43,19,-19,-109,-124,-119,106,89,62,18,-69,-52,-66,-98,49,18,107,61,-34,-19,-126,-82,43,8,117,88,-86,-64,-90,-108,46,78,74,50,17,-68,-99,-4,-39,75,100,23,60,-48,-20,-106,-66,94,106,115,92,-122}, 26) +
                com.pp.gossiphub.Guard.d(new byte[]{-110,-15,-48,47,72,36,102}, 178) +
                com.pp.gossiphub.Guard.d(new byte[]{-118,-23,-56,39,84,40,68,-82,-60,-31,-49,-101,127,73,61,84,-10,-42,-69,-106,122,26,32,30,-30,-98,-113,-100,125,76,37,15,-92,-47,-91,-117,12}, 170) +
                com.pp.gossiphub.Guard.d(new byte[]{65,-96,-6,-46,-76,-102,59,93,43,29,-25,-106,-8,-123,51,16,117,32,-60,-23,-17,-52,41,14,26,59,-58,-17,-127,-58,35,16,127,79,27,-5,-53,-13,-107,111,85,52,76,-74,-63,-68,-106,124,59}, 97) +
                com.pp.gossiphub.Guard.d(new byte[]{13,108,75,-86,-38,-83,-125,38,8,45,67,-96,-114,-28,-113,-75,90,19,40,85,-17,-39,-69,-125,112,9,15,80,-54,-18,-109,-52,80,6,23,72,-90,-34,-90,-118,112,65,126,62,-93,-124,-15,-101,-86,67,115,31,33,-60,-107,-7,-110,47,19,125,85,-64,-28,-119,-62,127,4,46,12,-18,-58,-77,-119,112,117,35,13,-11,-6,-125,-127,-34,64,100,5,90,-54,-100,-119,-42,60,86,52,22,-18,-37,-95,-104,93,75,37,29,-30,-101,-103,-58,39,108,4,55,32,-42,-8,-124,-89,56,22,63,85,-74,-105,-16,-96,65,112,25,43,-84,-115,-2,-43,37,77,45,17,-87,-53,-79,-113,110,1,102,121,94,-50,-17,-102,-77,93,103,19,57,-37,-15,-18,-61,27}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{-105,-10,-109,125,57}, 183) +
                com.pp.gossiphub.Guard.d(new byte[]{-108,-13,-111,121,95,56,0,-83,-99,-5,-38,57,18,118,86,-75,-108,-29,-64,37,115,108,31,52,-40,-103,-6,-53,38,24,50,16,-30,-100,-68,-124,124,67,117,77,-17,-61,-89,-122,108,7,112,85,-76,-125,-32,-59,83,76,127,20,56,-71,-102,-21,-58,56,82,48,2,-68,-36,-92,-100,99,21,109,30,-18,-39,-67,-121,117,67,38,11,-19,-126,-29,-60,-84,77,124,21,63,-72,-103,-26,-40,114,80,34,92,-4,-60,-68,-125,46,31,114,77,-69,-119,-76,-101,38,81,54,22,-25,-85}, 180) +
                com.pp.gossiphub.Guard.d(new byte[]{74,34,96}, 44) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-24,-119,-81,85,123,13,37,-55,-22,-112,-34,50,43}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{71,43,76,-48,-118,-28,-122,39,4,97,55,-57,-23,-29,-64,-94,62,27,122,91,-63,-103,-6,-45,69,113,31,81,-78,-100,-73,-118,46,31,122,75,-41,-119,-6,-39,41,65,33,21,-83,-49,-75,-77,-110,38,28,47,18,-4,-42,-35}, 46) +
                com.pp.gossiphub.Guard.d(new byte[]{20,115,60,-44,-11,-117,-79,95,105,9,37,-58,-4,-6,-41,15}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{-107,-12,-102,116,17,11,79,-84,-119,-97,-72,75,96,12,56,-62,-22,-118,-90,32,1,125,127,89,-84,-101,-5,-89,34,24,35,30,-16,-38,-39}, 181) +
                com.pp.gossiphub.Guard.d(new byte[]{85,-76,-109,-14,-108,115,71,33,77,-82,-16,-123,-94,85,7,20,10,-16,-62,-74,-124,100,63,127,51,24,-23,-43,-80,-100,55,14,126,84,-64,-31,-112,-71,75,14,96,82,-85,-114,-121,-83,80,121,13,33,-37,-128,-53}, 117) +
                com.pp.gossiphub.Guard.d(new byte[]{30,125,25,-9,-55,-68,-14}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{125,92,-69,-102,-68,-101,127,89,117,83,-56,-5,-97,-74,64,115,109,45,-27,-50,-69,-121,110,66,101,92,-88,-126,-110,-77,-66,87,121,124,9,-1,-40,-68,-114,54,29,6,22,-16,-34,-65,-101,46,95,41,26,-1,-64,-70,-126,98,5,48,12,-94,-64,-80,-81,-110,100,21,124,112}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{22,117,18,-6,-72}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{-22,-62,-92,-118,43,113,105,69,-23,-122,-25,-64,80,102,10,66,95,-61,-99,-6,-35,58,98,120,85,-78,-26,-112,-72,48,17,125,3,-21,-115,-2,-34,42,116,104,85,-72,-118,-96,-122,116,14,46,42,18,-15,-121,-5,-114,113,93,57,124}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{53,20,32,23,-27,-60,-90,-128,106,95,107,26,-4,-36,-25,-107,96,71,54,16,-28,-128,-34,-80,-103,110,84,51,29,-57,-34,-78,-43,54,23,28,52,-57,-16,-122,-88,84,9,106,91,-74,-120,-94,-128,114,12,44,20,-20,-13,-76}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{89,-72,-46,-75,-99,123,19,112,42,-33,-28,-109,-51,89,91,46,8,-4,-62,-94,-59,101,77,38,19,-17,-10,-38,-126,-107,127,26,116,70,-73,-110,-101,-79,68,109,25,53,-41,-116,-57}, 121) +
                com.pp.gossiphub.Guard.d(new byte[]{-89,-119,-11}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{28,-15,-101,-68,-106,106,84,51,88,-25,-57,-67,-127,48,76,33,0,-94,-52,-91,-122,111,75,35,75,-27,-51,-90,-109,111,118,90,115,12,-9,-37,-96,-42,112,87,56,17,-32,-110,-17,-33,107,75,59,67,-27,-33,-91,-124,39,20,123,66,-78,-88}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{-5,-57,-23,-117,107,67,36,22,-93,-63,-82,-115,-47,121,82,51,28,-10,-36,-10,-106,120,81,38,28,-5,-43,-2,-97,98,76,53,69,-19,-56,-91,-126,117,5,122,76,-26,-60,-74,-16,-112,104,80,55,90,-85,-122,-15,-57,53,72,47,82,-27,-62,-70,-117,7}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{75,36,72,-31,-55,-73,-121,102,15,50,20,16,-18,-99,-65,-108,119,23,63,24,-7,-46,-72,-106,60,80,62,11,-4,-62,-91,-113,36,78,37,20,-90,-101,-21,-121,103,87,111,49,11,-15,-48,-5,-56,39,30,102,124}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{-51,-90,-54,111,71,53,5,-32,-119,-80,-106,110,80,31,61,18,-15,-107,-67,-106,119,80,58,16,-70,-46,-68,-107,98,64,39,9,-94,-54,-82,-102,109,85,48,12,-25,-58,-79,-49,97,111,87,125,66,-76,-34,-68,-114,56,88,32,24,-1,-110,-29,-50,41,31,71}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-46,-65,-47,118,64,60,14,-23,-122,-71,-99,103,87,102,6,-21,-50,-20,-128,110,123,76,50,21,-1,-108,-72,-100,100,83,39,2,-6,-47,-76,-125,33,79,61,5,-85,-108,-26,-116,98,80,106,10,-10,-50,-83,-64,-51,32,27,109,113}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{-40,-78,-114,59,125,20,43,-56,-14,-100,-90,51,91,63,80,-96,-54,-84,-104,106,5,45,9,-13,-57,-22,-121,108,79,111,7,16,-15,-38,-80,-98,52,88,54,19,-28,-38,-67,-105,60,86,61,28,-82,-126,-88,-118,126,72,103,18,-11,-64,-74,-52,50,14,35,48,19,-77,-37,-76,-107,126,84,50,88,-12,-38,-73,-128,126,89,43,64,-22,-63,-72,-47,41,76,40,108}, 190) +
                com.pp.gossiphub.Guard.d(new byte[]{20,115,41,-79,-99,-85,-50,47,8,12,39,-38,-9,-125,-81,87,6,99,63,-95,-36,-61,-2,-98,115,85,46,16,-10,-62,-77,-1}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{70,-91,-42,-82,-62,44,70,31,124,89,-37,-10,-119,-90,92,126,4,87,-69,-64,-70,-112,98,74,42,50,-4,-39,-81,-113,123,8,39,1,-19,-57,-99,-110,101,107,74,52,18,-4,-55,-9,-128,122,90,117,86,-73,-11,-100,-93,80,106,4,62,-87,-123,-70,-128,102,84,32,0,-36,-46,-77,-123,-103,109,18,118,26,-2,-48,-68,-35,54,23,112,52,-33,-30,-113,-85,71,127,110,68,-20,-64,-92,-126,117,10,32,2,-10,-64,-77,-85,-111,111,89,116,80,-8,-36,-66,-110,63,20,97,76,-66,-44,-86,-104,34,66,62,6,-27,-120,-69,-102,37,80,49,23,-28,-86}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-118,-69,-123,39,11,35,68,-95,-122,-122,-83,-84,65,121,21,41,-72,-106,-85,-97,119,71,49,23,-51,-63,-94,-118,104,94,99,65,-21,-39,-72,-72,117,64,48,73,-94,-125,-28,-104,-77,78,99,31,51,-53,-102,-8,-123,125,85,33,23,-11,-17,-65,-100,104,74,56,69,-22,-57,-86,-56,98,75,44,5,-19,-59,-111,-65,-109,120,73,53,16,-4,-103,-79,-104,103,29,51,1,-32,-58,-86,-61,116,70,38,73,-86,-125,-127,-88,87,124,6,40,-46,-67,-111,-82,-108,122,72,60,28,-56,-58,-89,-111,117,65,126,23,-18,-61,-88,-97,33,4,49,5,-21,-122,-25,-64,68,111,18,63,59,-41,-17,-2,-44,126,88,44,22,-12,-44,-89,-106,97,30,55,14,-29,-56,-65,-76,32,7,44,5,-84,-123,-26,-57,69,108,19,0,58,-44,-18,-7,-43,125,89,35,23,-9,-43,-96,-105,98,31,101,15,-3,-36,-72,-113,125,2,103,84,-69,-117,-89,-121,119,15,81,43,17,-16,-101,-90,-123,56,67,36,0,-15,-71}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{62,22,-10,-46,-36}, 90) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-87,-61,97,77,37,62,12,-67,-33,-76,-105,55,95,56,25,-14,-40,-74,-36,112,94,43,28,-30,-59,-81,-60,104,76,52,3,-9,-46,-86,-127,100,83,17,63,13,-11,-101,-28,-42,124,82,32,90,-6,-58,-66,-99,48,29,112,75,-67,-117,-74,-107,40,83,52,16,-31,-87}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{3,-1,-111,-77,-125,107,76,62,75,-23,-58,-91,-55,103,75,32,17,-19,-56,-92,-15,-97,121,79,62,8,-17,-47,-76,-109,102,26,50,2,-8,-112,-15,-63,105,73,61,69,-25,-35,-85,-118,37,22,125,68,-80,-128,-61,-94,-35,104,73,47,28,-110}, 115) +
                com.pp.gossiphub.Guard.d(new byte[]{15,-22,-64,-88,-58,34,127,12,41,-36,-128,-4,-78,-104,125,73,63,29,-72,-10,-78,-43,93,119,126,81,-47,-33,-66,-66,105,95,3,13,-88,-127,-26,-75,104,66,59,65,-57,-2,-45,-72,-113,59,91,44,12,-8,-101,-71,-101,116,91,63,80,-89,-56,-65,-119,120,66,105,7,-23,-122,-85,-127,123,86,97,12,30,-21,-45,-65,-109,51,30,82}, 106) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-82,-57,93,5,102,71,-52,-28,-123,-101,-95,79,121,25,53,-42,-20,-11,-42,40,20,116,67,-74,-112,-110,-43,45,88,35,15,-25,-120,-94,-123,109,75,99,69,-38,-31,-4,-118,-76,83,117,7,89,-52,-42,-90,-43,70,86,48,30,-1,-37,-18,-67,100,68,36,12,-88,-23,-87,-110,36,65,39,7,-17,-19,-37,-3,-109,107,95,55,17,-7,-47,-11,-77,124,65,34,25,-1,-114,-123,-115,121,72,38,26,-90,-127,-2,-60,101,75,75}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{-60,-93,-73,-111,61,27,31,53,-41,-3,-120,-92,80,103,22,38,-74,-70}, 161);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-30,-115}, 207), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-31,-111,-80,59,0}, 164)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-64,-42,-79,-115,115,26,31}, 133)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{99,9,43,-63,-4,-112,-92,83,90,106}, 39));
            final boolean needReboot = logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{67,87,37,84,-63,-41,-77,-97,96,90,109,60,-29,-59,-89,-115,39,104,42,19}, 23));
            ui.post(() -> {
                identityResetRunning = false;
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,58,59,92,-75,-40,-15,-56,117,18,99,-46,-15,-106,-1,-114,43,19,43,76,-79,-56,-32,-31,101,2,92,-62,-31,-122,-86,-66,-37,44,91,125,120,-8,-111,-2,85,-68,-31,-67,-98,100,6}, 126), com.pp.gossiphub.Guard.d(new byte[]{-112,-124,45,77,75,51,92,-38,-49,-83,-105,55,116,52,26,-77,-12,-72,-120,47,6,31,3,-28,-34,-32}, 194))));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{118,44,13,-11,-128,-34,-67,-98,121,72,41,89,-2,-42,-65,-103,113,87,114,89,-9,-35,-81,-125,120,11,25,60,-88,-41,-93,-105,105,74,49,18,-23,-16,-48,-3,-107,117,26,20,25,-16,-33,-90,-97,51,29,113,59,-22,-36,-93,-119,103,121,28,72,-88,-122,-124,-76,98,86,34,8,86}, 36) : logTxt);
                tvLog.setTextColor(ok ? 0xFF047857 : 0xFFDC2626);
                if (ok) {
                    if (btnReboot != null && needReboot) btnReboot.setVisibility(View.VISIBLE);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, needReboot
                            ? tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,9,56,81,-87,-43,-14,-53,114,22,87,15,-88,-78,108,-117,44,17,40,65,-88,-59,-29,-18,98,7,106,63,88,-75,-36,-4,-9,121,30,127,-41,53,-44,-11,-38,113,22,112,14,-85,-74,-85,-51,14,-120,-32,-76,96,70,44,13,-11,-128,-17,-74,-110,114,94,122,55,-9,-64,-15,-43,-12,-107,-51,-111,54,16,46,75,-90,-53,-19,-18,-88,71,96,85,-28,-123,-3,-127,38,39,94,122,113,-5,-100,-58,-104,49,8,53,82,-93,-46,-10,-3,111,8,82,-52,-21,-116,-17,-120,33,25,37,66,-85}, 123), com.pp.gossiphub.Guard.d(new byte[]{-61,-43,-68,-117,121,12,15,5,-25,-51,-26,-58,81,69,51,66,-90,-14,-38,-68,-110,115,79,122,41,-16,-40,-72,-112,52,125,61,6,-73,-113,-84,-120,96,68,61}, 145))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-70,-55,-18,-40,102,3,124,3,-91,-90,-96,-7,-31,-67,92,125,66,-7,-98,-7,-106,50,57,51,84,-69,-48,-23,-58,109,11,70,10,-81,-128,102,70,101,2,76,2,-89,-74,-33,-8,-43,-68,-4,-75,-118,107,94,38,85,-36,-46,-96,-109,127,93,110,-115,42,49,42,79,-74,-57,-32,-41,100,4,67,-63,-32,-71,-85,-67,-38,43,90,126,121,-9,-112,-3}, 204), com.pp.gossiphub.Guard.d(new byte[]{-28,-80,-121,118,70,113,52,-32,-64,-88,-51,43,102,40,29,-23,-59,-83,-60,68,77,50,19,22,-18,-99,-108,-102,104,91,55,5,-74,-37,-69,-124}, 182))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,79,-2,-102,-35,-101,60,38,-8,23,-80,-97,-76,-43,44,81,118,95,-18,-117,-30,-117,44,22,40,65,-80,-59,-30,-53,-94,65,102,121,30,-69,-125,-69,-36,49,-104,55,80,-71,-44,-11,-52,-79,80,105,92,-19,-118,-36,74,105,14,97,6,-94,-93,-93,-60,23,64,24,95,29,-70,-109}, 193), com.pp.gossiphub.Guard.d(new byte[]{110,58,6,-24,-47,-28,-79,109,78,52,127,14,-8,-50,-74,-109,106,75,62,25,-5,-108,-11,-46,114,88,42,13,-26,-116,-89,-123,110}, 41))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{104,56,23,-90,-52,-73,-61,97,84,50,45,27,-13,-56,-73,-125,57,77,57,18,-16,-58,-13,-97,112,89,33,26,-24,-62,-86,-124,106,77,105,70,-43,-56,-90,-125,114,69,31,61,21,-7,-40,-79,-39,122,86,53,30,-76,-64,-67,-98,126,1}, 41) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{91,25,54,18,-31,-107,-95,-125,118,80,36,10,-82,-60,-65,-53,120,76,57,18,-17,-41,-95,-121,34,85,47,127,29,-14,-46,-81,-109,119,77,50,86,-32,-57,-70,-100,118,16,31,62,-83,-32,-125,-70,39}, 26);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{-43,-33,-82,-40,112,87,56,17,-77,-107}, 155) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-89,-65,-104,-3,-103,117,93,48,22,-14,-106,-96,-124,119,83,37,21,-4,-114,-84,-98,110,10,59,13,-26,-62,-68,-59}, 128);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,112,7,-96,-101,-92,-59,50,65,103,82,30,-69,-111,-69,-36,39,88,113,70,53,-44,-11,-36,113,23,72,14,-85,-85,-85,-52,33,72,97,121,-27,-125,-60,-126,39,8,95,121,122,-4,-99,-14,-103,63,58,54,83,-84,19,-78,-41,10,79,104,83,-20,-115,-8,-119,47,38}, 138), com.pp.gossiphub.Guard.d(new byte[]{45,-8,-50,-83,-97,107,24,26,23,-4,-38,-89,-105,127,81,33,13,-24,-116,-118,-119,125,65,49,3}, 126))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-114,-98,125,12,34,25,-87,-53,-78,-108,119,65,45,22,-19,-39,-97,-85,-109,120,94,40,89,-11,-42,-65,-101,96,86,60,16,-2,-52,-85,-61,44,123,38,12,-23,-44,-93,-59,103,75,39,2,-21,-65,-36,-68,-97,112,26,42,23,-8,-40,-5}, 207) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{49,-21,-37,-91,-48,78,94,61}, 116), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-18,-125,-81,68,94,106,18,46,-62,-102,-116,-88,83,119,1,49}, 163)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-78,-127,53,97,35,22,-16,-60,-86,-50,95,73,42,14,-16,-119}, 184));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{4,99,66,99,62,43,-2,-35,60,77}, 36) + newVer + com.pp.gossiphub.Guard.d(new byte[]{51,26,19,5,-26,-62,-87,-52}, 19) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{24,-75,-10,55,-108,-99,-105,102,16,31,15,-7,-49,-93}, 56) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{104,68}, 72) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{55,23,-1,-55,-5,-120,58,119,61,0,-74,-36,-70,-45,70,89,57,28,-82,-8,-68,-113,107,93,45}, 96)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{23,27,-19,-35,-92,-126,53,83,50,31,-12,-61,-29,-50,100,65,59,24,-26,-34,-94,-117,96,74,55,17,-95,-122,-97,-83,-104,127,78,40,16,-20,-50,-10,-128,100,87,51,5,-11,-36,-18,-124,98,72,38,28,-20,-62,-94,-53}, 91));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-108,95,92,89,58,119,61,0,-74,-14,-75,-98,119,11,112}, 158)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-124,-118,-124,102,80}, 151), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{14,48,47,33,-15,-44,-85,-91,120,72,60,89,-59,-28,-116,-66,89,96,16,56,-68,-126,-86,-102,98}, 33);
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

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-30,-81,-81,-121,61,105,9,54}, 161)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,73,-25,-128,-5,-124,37,43,33,70,87,-2,-101,-18,-101,61,50,56,81,-73,21,-76,-43,32,81,118,80,-18,-117,-50,-117,44,60,-24,7,-96,-113,-92,-59,60,65,102,76,30,-70,-93,-69,-36,39,-104,55,80,-70,-44,-11,-52,113,23,80,14,-85,-124,-85,-52,54}, 170), com.pp.gossiphub.Guard.d(new byte[]{30,22,-17,-39,-70,-102,117,87,114,36,-62,-29,-18,-104,98,74,60,8,-31,-53,-89,-121,104,70}, 90))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{14,45,-68,-9,-110,-87,56,98,38,17,-11,-57,-73,-47,69,125,2}, 94), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-100,98,88,53,11,-81,-115,-125,-101,111,71,104,14,-24,-123,-121,-117,112,78,45,58,81,-33,-50,-76,-115,106,93,37,86,-31,-37,-13,-106,126,71,33,2,-30,-51,-81,-48,3}, 212) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{26,23,-25,-33,-80,-112,50}, 89)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-16,-63,-32,-71,-116,-67,-38,36,90,127,122,-9,-112,-64,84,115,20,68,16,-87,-124,-83,-54,52,-118,41,78,-66,-58,-30,-5,99,5,70,0,89,-123,-35,-5,-4,-69,-103,56,81,-70,-43,-13,-2,114,23,96,15,-88,-109,-84,-51,3,73,110,123,-26,-125,-6,-125,36,17,32,120,121,61,-36,-3,-48,121,31,80,22,-77,-116,-77,-43,28,80,105,113,45,-52,-19,-1,105,14,119,6,-94,-93,99,-126,39,39,95,120,85,-4,-99,-30,-103,63,58,54,83,-117,-45,-12,-61,-80,79,104,120,-20,-115,-6,-119,47,38,38,67,-84}, 163), com.pp.gossiphub.Guard.d(new byte[]{6,65,-78,-28,-126,-93,46,78,35,27,-29,-52,-84,-58,38,117,37,16,-10,-60,-32,-74,-112,61,94,41,21,-18,-53,-78,-124,53,64,60,82,-8,-34,-68,-102,108,64,39}, 84))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{1,14,-16,-26,-98,-120,-82,87}, 66)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{15,25,56,-67,-15,-66,-108,108}, 64) : com.pp.gossiphub.Guard.d(new byte[]{-110,-108,-98,108,73,124,54,-1,-41,-83}, 193);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,74,-27,-126,-21,-126,38,45,95,120,90,60,-37,-4,-20,120,17,102,21,-78,-105,-78,-42,23,-113,46,75,-109,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,42}, 168), com.pp.gossiphub.Guard.d(new byte[]{109,57,7,-74,-63,-69,-45,81,93,63,28,-21}, 57)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-43,125,27,86,26,-65,-118,-73,-47,30,84,117,109,-15,-106,-16,-114,43,46,-21,10,-81,-122,-89,-63,2,68,101,74,-31,-121,-66}, 64), com.pp.gossiphub.Guard.d(new byte[]{-62,-49,-83,-128,116,63,115,56,18,-18}, 132));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,97,9,-81,-86,-90,-61,54,67,101,106,-32,-71,-95,-67,-38,36,90,127,122,55,-42,-13,-38,115,21,86,16,-87,-122,-83,-53,10,-118,41,78,-85,-58,-29,-52,99,5,76,0,89,-71,29,-68,-35,35,89,127,104,-10,-110,-45,-109,52,42,48,72,-119}, 140), com.pp.gossiphub.Guard.d(new byte[]{-106,-125,97,76,56,2,-28,-50,-24,-86,99,75,49,67,-51,-25,-122}, 208))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{51,31,-18,-56,-124,-99,120,85,50,41,-4,-48}, 95), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-53,-73,-125,119,65,61,28,-4}, 185), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{78,87,121,41,109,41,7,-25,-56,-90,-122}, 172), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-37,-47,-74,-106,116,84}, 149), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{102,44,6,-31,-54,-87,-79,-103,51,18,117}, 37), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-18,-99,59,58,58,95,-121,23,-74,-45,7,-109,50,87,-68,-49,-23,-20,108,13,114,9,-81,-86,-90,-61,27,-125,34,71,-121,-1,-104,-61,-100,60,55,57,94,-117,-42,-13,-53,115,20,121,-48,-17,-120,-41,-116,44,45,41,78,-110,6,-91,-62,58,66,103,122,31,-71,-80,-68,-35,1,89,127,112,56,27,122}, 32), com.pp.gossiphub.Guard.d(new byte[]{-101,-97,115,86,63,26,-4,-42,-16,-67,97,66,56,75,-84,-119,-118,-120,105,86,48,67,-61,-62,-93,-70,-115,110,18,117,84}, 216)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{117,10,-31,-60,-94,-112,121,28,48,24,-2,-128,-67,-104}, 90), com.pp.gossiphub.Guard.d(new byte[]{-98,-93,-106,125,89,41,6,-91,-47,-86,-114,104,10,55,22}, 177), com.pp.gossiphub.Guard.d(new byte[]{80,-19,-33,-75,-107,53,74,45}, 127), com.pp.gossiphub.Guard.d(new byte[]{24,37,0,-69,-47,-69,-97,63,92,59}, 55),
                com.pp.gossiphub.Guard.d(new byte[]{-74,-50,-78,-104,113,91,33,93,-13,-39,-95,-63,126,89}, 153), com.pp.gossiphub.Guard.d(new byte[]{67,-17,-53,-67,-119,40,71,33,6,-84,-55,-78,-107,-48,124,84,50,84,-23,-52}, 108), com.pp.gossiphub.Guard.d(new byte[]{110,4,30,-22,-36,-13,-102,126,91,119,22,-26,-102,-74,-102,124,30,35,26}, 65), com.pp.gossiphub.Guard.d(new byte[]{-72,-97}, 203)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{100,67}, 23);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{92,59}, 47).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-81,-124,103,7,37,2,-12,-62,-95,-124,99,76,37,44,80,-6,-45,-88,-119,112,72,63,23,-25,-42,-68,-128}, 204);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{43,4,-7,-38,-95,-105,110,68,54,1,-19,-45}, 76))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{35,13,-77,-121,-74,-116,96,76,36,65}, 74) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{127,35,-30,-49,-92,-64,-125,98,29,44,18,-2,-42,-66,-41}, 69) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{12,-32,-104,-30,-111,105,123,81,59,92}, 101) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{121,16}, 84), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{87,40,4,66,-82}, 34));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-39,-64,-24}, 133))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{110,16,13,-15,-34}, 65)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-32,-65,-47}, 188))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{85,50,27}, 56));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{13,-32,-56,-89,-125,103,77}, 110));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{29,-7}, 111))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{48,109,-125,15,15,14,-8,-62,-68,-116}, 210), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-13,-65,-128,125,89,108,46,-28,-50,-95,-119,99,5,22,6,-29,-59,-71,-2}, 177)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-97,0,40,-6,-85,109,89,56,28,-6,-44}, 125), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-84,-52,82,112,81,41,92,-77,-20,-108,-47}, 132), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-42,-75,-69,111,74,49,63,19,-9,-34}, 166), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{40,14,-4,-39,-69,-126,125,107,59,27,-11,-43,-112,-116,120,78,41,6,-20}, 91), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{2,0,-20,-62,-4,-59,75,109}, 74)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{27,27,-11,-43}, 83)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{-74,-97,124,93,36,28,-29,-53,-69,-118,104,84}, 209).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{22,-5,-34,-4,-100,117,93,41,8,-21,-54,-89,-116,123,9,33,10,-9,-48,-85,-111,104,126,76,63,19,-23}, 117).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{4,-19,-46,-77,-74,-114,117,93,41,24,-10,-54}, 99)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{60,-40,-10,-109,-73,56,98,24,57,-37,-16,-103,-76,84}, 125)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-30,-122,-84,73,81}, 163)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,40,89,126,96,-10,-109,-45,-109,52,25,-16,15,-88,-121,-84,-52,7,73,110,87,-26,-126,-37,-125,37,42,32,121,98,-3,-102,-13}, 92), com.pp.gossiphub.Guard.d(new byte[]{63,-3,-42,-71,-127,46,127,41,26,-1,-64,-70,-126,98}, 115)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{113,19,60,-45,-9}, 61)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-40,-59,-21,-73}, 58) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-30,-90,97,114,91}, 194) : com.pp.gossiphub.Guard.d(new byte[]{102,34,-27,-50,-89,-110}, 70)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{98,32,-61,-53,-9,-117,-71}, 66)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-52,123,28,102,24,-79,-105,-75,-46,44,82,119,94,47,-50,-21,-7,107,12,121,8,-96,-89,-91,-62,43}, 62), com.pp.gossiphub.Guard.d(new byte[]{31,9,-17,-49,-84,-123,39,109,32,29}, 77))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-35,108,13,117,9,-82,-122,-90,-61,59,67,100,79}, 47), com.pp.gossiphub.Guard.d(new byte[]{-24,-100,-68,82,115,24}, 186))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,70,16,-88,-87,-83,-54,37,-118,41,78,-75,-58,-29,-38,99,4,70,0,89,-90,-35,-5,-4,122,31,112,23,-79,-72,-76,-43,42,-111,48,73,-99,13,-84,-51,36,73,111,96,-26,-126,-37,-125,36,31,32,121,88}, 147), com.pp.gossiphub.Guard.d(new byte[]{-10,-96,-106,46,101,32,13,26,-66,-15,-75,-104,127,87,43,18,-27}, 166))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{103,39,-58,-16,-118,-76,68}, 71));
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
                com.pp.gossiphub.Guard.d(new byte[]{-109,16,13,-18,-84,111,72,37,28,-26,-45,-4,-59,36}, 113) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-48,-51,-82,-23,-87,-99,99,74,45,71,-49,-31,-2,-61,34}, 49) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-91,-116}, 133) + tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-98,-1,90,118,19,117,19,-76,-114,-80,-55,35,77,106,85,-22,-113,-49,-121,32,29,-28,3,-92,-109,-96,-7,-21,125,26,122}, 26), com.pp.gossiphub.Guard.d(new byte[]{120,69,-61,-61,-77,-115,96,71,97,44,16,-3,-42,-71,-97}, 73)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,17,86,115,94,-13,-108,-7,-112,41,16,45,74,-69,10,-87,-50,2,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,-6,-98,-43,-105,48,42,52,85,-83,-47,-10,-62,-82,77,106,124,-22,-114,-49,-121,32,11,-28,3,-92,-78,96,-65,-40,51,92,124,125,-7,-97,-56,-106,51,10,51,84,-73,10}, 89), com.pp.gossiphub.Guard.d(new byte[]{75,94,37,29,-82,-20,-81,-97,99,95,45,71,-63,-60,-87,-122,113,1,102,127,59,-27,-52,-78,-120,96,2}, 18))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{-89,-64,10,68,101,116,-31,-122,-105,-66,-38,23,-101,58,95,-115,-41,-15,-2,116,21,122,17,-73,-92,110,-115,42,60,42,78,-113,-57,-32,-53,100,4,69,1,-90,-81,30,-67,-38,41,90,127,70,-9,-112,-46,-108,53,10,49,87,-120,-50,-21,-60,107,13,68,8,-95,-98,101,-124,37,39,33,71,114,-2,-101,-13,-101,60,7,56,81,-125,-43,-13,-2,114,23,79,15,-88,-110,-84,-51,39,-119,40,65,-82,-59,-29,-28,98,7,71,63,91,-71,54,-69,-36,49,88,113,73,-11,-110,-55,-110,54,55,-17,-55,-19,-118,-5,-118,47,23,39,64,-92,-60,-27,-35,97,6,17,-2,29,-70,-82,-70,-34,19,87,112,84,51,19,-78,-41,31,-113,46,75,-106,-53,-20,-41,104,1,108,-59,-28,-123,-28,-127,38,32,94,123,84,59,-38,-1,-3,119,16,112,20,-75,-98,-79,-42,49,-114,-118,-115,102,79,58,72,103,0,96,4,-92,-91,-95,-58,-22,126,26,91,-37,-6,-97,-49,-105,49,50,52,85,-68,17,-80,-55,40,77,107,108,-22,-113,-34,-121,33,34,-28,3,-92,-76,-96,-7,-63,125,26,115,26,-66,-71,-73,-48,61,84,118,86}, 71),
                    com.pp.gossiphub.Guard.d(new byte[]{26,28,-78,-48,-77,-101,103,91,41,75,-19,-56,-91,-126,38,73,45,0,-25,-49,-77,-70,-115,61,83,53,90,-32,-41,-94,-124,53,85,48,17,-2,-59,-95,-102,45,85,46,30,-89,-94,-109,-121,117,4,100,48,-28,-60,-38,-69,-112,60,112,63,0,-65,-105,-76,-112,120,92,37,81,-1,-35,-18,-113,126,68,61,26,-19,-121,-127,-124,105,70,49,65,-12,-2,-36,-3,-120,116,26,56,27,-29,-33,-93,-107,103,87,127}, 84))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-56,119,16,106,20,-75,-109,-79,-42,48,78,107,66,43,-54,-17,-3,103,1,78,4,-91,-125}, 58), com.pp.gossiphub.Guard.d(new byte[]{64,84,52,10,-21,-64,-20,-96,111,80}, 18))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,5,127,25,80,28,-67,-107,-71,-34,41,86,115,85,-13,-108,-1,-112,41,17,45,74,-93}, 66), com.pp.gossiphub.Guard.d(new byte[]{105,35,11,-20,-54}, 40))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,50,93,122,83,-6,-98,-43,-105,48,18}, 96), com.pp.gossiphub.Guard.d(new byte[]{-4,-78,-110,111,94}, 191)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{65,91,51,20,-14,-28,-82,-100,116,82,49,7,-11,-34}, 32), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,90,50,31,-12}, 184), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{31,-2,-33,-124,-109,125,103,35,25,-2,-47,-67}, 126), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-96,-125,-100,65,79,57,29,-24,-36,-85,-97,73,65,59,24,-9,-33}, 193), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{64,35,60,33,-23,-45,-80,-97,119,103,50,14,-27}, 33), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{4,-29}, 127);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-49,-90,-117,96,123,42,6}, 168), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-81,-122,123}, 196), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{44,16,-9,-49,-73,-127,112,125,32,20}, 73), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-127,97,83,37,25,-32,-64,-110,-120,106,83,58}, 213), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-96,-125,-117,119,75,57}, 193), info.active);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-83,-54,-18,-9,103,0,123,-60,-29,-124,-44,-128,-39,46,93,123,124,58,-39,-2,-15,118,19,67,19,-75,-74,112,-113,40,31,44,77,-99,-55,-18,-32,102,3,108,-61,-30,-121,-43,-65,-40,45,92,124,123,-7,-98,-1}, 205), com.pp.gossiphub.Guard.d(new byte[]{2,29,-11,-50,-67,-120,44,71,37,14,-31,-55,-26,-125,109,81,49,21,-82}, 82)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-90,-43,-14,-52,114,23,113,15,-88,-110,-84,-51,36,-119,40,65,-76,-59,-30,-35,98,7,71,63,88,-91,-36,-4,-3,121,30,127,22,-78,-71,-77,-44,41,-118,-17}, 216), com.pp.gossiphub.Guard.d(new byte[]{-128,-108,116,74,43,0,-84,-25,-93,-118,109,73,53,0,-66,-125}, 210)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,35,80,105,80,-19,-118,-52,-118,47,16,39,65,-126,-60,-27,-54,97,7,50,62,91,-92,27,-70,-33,40,87,112,74,-12,-107,-13,-111,54,16,46,75,-94,11,-86,-49,29,71,96,85,-28,-124,-61,-127,38,55}, 83), com.pp.gossiphub.Guard.d(new byte[]{-125,-107,107,75,40,1,-85,-26,-96,-117,98,72,54,1}, 209)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-126,-52,-19,-1,105,14,88,6,-93,-101,99,-126,39,53,95,121,118,-4,-99,-5,89,120,17,112,21,-78,-116,-78,-42,15,79,105,106,44,-53,-19,-50,104,1,89,5,-94,-100,98,-127,38,8,94,122,123,-5,-100,-9,88,119,16,83,20,-75,-104,-79,-42,39,78,107,82,-21,-116,-7,72,103,0,64,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-84,-72,-47,40,85,114,122,-14,-105,-8,-113,41,32,44,77,-107,-55,-17,-32,-90,69,98,101,-30,-121,-24,-65,-40,47,92,125,111,57,-40,-15,-49,117,18,127,18,-74,-73,-81,-53,41}, 207),
                com.pp.gossiphub.Guard.d(new byte[]{-39,-59,-90,-122,107,76,102,4,-92,-60,-93,-116,101,63,82,52,31,-2,-44,-86,-99,55,82,60,6,-10,-47,-91,-100,118,14,34,2,-1,-59,-23,-111,104,83,55,68,-30,-63,-94,-113,-118,112,73,114}, 140)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-95,-114,-116,126,78,37,0,-66,-125}, 171) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-36,-47,-83,-123}, 159));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{98,32,18,-22,-63,-92,-64,-74,90}, 38), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{61,-3,-63,-65,-106,113,19,27,53,-80,-52,-95,-99,101,78,46,72}, 121)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{116,19,46,-55,-16,-110,-122,-91,68,99,119,33,-64,-17,-114,-40,76,107,10,41}, 36));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-47,124,29,100,25,-66,-109,-74,-45,43,83,116,67}, 63), com.pp.gossiphub.Guard.d(new byte[]{-11,-76,-102,112,87,61}, 182)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,48,127,24,98,28,-67,-101,-71,-34,40,86,115,90,51,-46,-9,-62,111,8,115,12,-83,-83,-87,-50,63,70,98,99,-29,-124,-23,-128,-40,19,93,122,67}, 66), com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-71,-103,126,87,121,52,-2,-43,-80,-102,96,87}, 159)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,23,46,75,-84,-53,-20,-42,104,1,83,-59,-28,-123,-14,-127,38,32,94,123,93,-5,-100,-26,-104,49,24,-11,20,-75,-89,-79,-41,4,78,107,77,43,-54,-17,-50,103,0,122,4,-91,-118,-95,-59,-37}, 113), com.pp.gossiphub.Guard.d(new byte[]{81,93,38,20,-30,-113,-81,-51,122,74,38,0,-20,-121,-76,-128,96,70,39,12,-96,-12,-37,-92,-46}, 20))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,64,-17,-120,-14,-116,45,11,41,78,-72,-58,-29,-54,-93,66,103,89,31,-72,-89,-68,-36,23,89,126,108,-10,-110,-45,93,-68,-97}, 178), com.pp.gossiphub.Guard.d(new byte[]{55,-31,-57,-89,-124,109,118,80,58,82,-75,-108}, 101)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-37,106,15,119,7,-96,-124,-92,-59,61,65,102,113,-34,-3,-102,-23,-102,63,6,55,80,-110,-44,-11,-54,113,23,72,14,-85,-124,-85,-51,4,72,97,94}, 45), com.pp.gossiphub.Guard.d(new byte[]{106,50,18,-16,-47,-66,-46,93,89,44,11,-29,-33,-82}, 56)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{-53,-22,-117,-88,83,107,16,60,-58,-28,-106,-106,-67,88,99,23,53,-38,-13,-110,-78}, 138).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-34,-66,-100,125,90,118,19,-11,-38,-66,-108,116}, 156) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,125,14,-85,-110,-85,-52,14,72,97,94,-27,-125,-60,-126,39,8,95,121,112,-4,-99,-30,89,120,17,126,21,-78,-116,-78,-41,52,79,105,106,44,-53,-20,-20,104,0,75,5,-94,-116,-94,-57,62,127,24,124,28,-67,-108,-71,-34,40,86,115,92,-13,-108,-60,-112,40,41,-19,12,-83,-124,-87,-49,0,70,99,92,-29,-123,-58,-128,-39,2,-99,60,93,-68,-39,-2,-56,118,19,124,-45,58,101,53,3,-21,-54,-66,-118,103,0}, 145), com.pp.gossiphub.Guard.d(new byte[]{-107,-108,100,15,5,8,-11,-117,40,105,-86,7,5,10,-22,-41,-93,-126,116,63,127,57,17,-14,-44,-7,-48,67,83,57,17,-12,-64,-80,-99,38}, 210))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-77,-68,-97,113,89,3}, 192), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-60,-75,-108,120,86,11}, 183), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-35,62,-104,55,80,-77,-44,-11,-51,113,22,103,-50,-19,-118,-50,-118,46,37,39,64,-86,-60,-27,-36,97,6,42,62,90,-111,-37,-4,-63,120,16,81,21,-78,-117}, 91), com.pp.gossiphub.Guard.d(new byte[]{3,113,52,-18,-41,-19,-83,104,73,44,27,-12}, 50)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{86,117,18,117,18,-73,-113,-81,-56,37,-116,43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-24,124,28,87,25,-66,-113,-74,-46,19,83,116,73}, 118), com.pp.gossiphub.Guard.d(new byte[]{-25,-94,100,93,48,66,-64,-61,-36,-69,-114,111}, 199)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,14,59,92,-89,-40,-15,-15,117,18,120,18,-73,-81,-81,-56,51,76,109,109,-23,-114,-23,70,-83,68,101,100,-31,-122,-105,-66,-37,46,91,124,70,-8,-111,-8,-107,50,12,50,87,-113,-49,-23,-22,108,13,107,-55,-24,-127,-32,-123,34,28,34,71,-88,54}, 126), com.pp.gossiphub.Guard.d(new byte[]{-114,-120,102,122,74,52,17,-2,-102,-15,-83,121,90,60,25,-6,-58,-76,-108,47,106,44,21,-8,-125}, 194))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-66,-75,-73,-48,10,84,117,77,-15,-106,-30,78,109,10,121,10,-81,-106,-89,-64,2,68,101,90,-31,-121,-72,-66,-37,52,91,125,116,-8,-111,-18}, 41), com.pp.gossiphub.Guard.d(new byte[]{100,39,23,-21,-41,-91,-1,-78,116,95,62,20,-22,-35}, 37)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,12,33,71,120,-2,-102,-61,-101,60,7,56,81,-80,21,-76,-43,36,81,119,104,-18,-117,-5,81,-86}, 100), com.pp.gossiphub.Guard.d(new byte[]{17,7,-23,-51,-89,-62,116,78,75,55,17,-90,-101}, 71)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-7,-40,-5,-73,84,117,119,15,-20,-51,-86}, 157), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-99,-57,-31,-18,100,5,106,1,-89,-108,30,-67,-38,53,90,126,127,-9,-111,-54,-108,53,12,49,86,-87,14,-83,-54,61,74,110,111,-25,-128,-14,68,99,4,120,0,89,-115,-35,-5,-28,122,31,102,23,-80,-123,116,-109,52,21,48,73,-80,-51,-22,-37,106,15,119,7,-96,-77,100,-125,36,9,32,120,121,-3,-102,-36}, 202), com.pp.gossiphub.Guard.d(new byte[]{-114,-70,-120,120,78,123,31,-31,-56,-66,-124,112,71,115,29,-1,-112,-74,-127,120,94,107,8,-26,-35,-87,-126,37,64,38,20,-24,-61,-38}, 192));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,35,80,105,80,-19,-118,-52,-118,47,16,39,65,-126,-60,-27,-54,97,7,50,62,91,-92,27,-70,-33,30,87,112,93,-12,-107,-32,-111,54,58,-18,13,-86,-109,-86,-49,35,71,96,87,37}, 83), com.pp.gossiphub.Guard.d(new byte[]{-97,-69,82,117,1,61,-56,-116,-98,-92,69,103,4,45,-64,-32}, 211)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,123,28,-67,-124,-71,-34,39,86,114,117,-13,-108,-14,81,-81,78,107,99,-21,-116,-34,-120,33,25,37,67,-100,-62,-26,-25,95,126,27,115,27,-68,-121,-72,-47,62}, 159), com.pp.gossiphub.Guard.d(new byte[]{-114,-103,104,95,36,7,-20,-120,37,102,-89,4,0,13,-17,-44,-42,-80,-120,121}, 207)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-61,-83,-112,-105,127}, 162), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-48,-82,-108,-98,106,84,51,21,-61}, 162), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{3,-1,-37,-81,-103,101,68,36,49}, 113), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-94,-109,110,66,40,52}, 209), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-93,-116,111,65,41,50}, 208), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{8,-10,-52,-74,-126,124,91,61,43}, 122), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{24,-23,-56,-92,-126,94}, 107), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-57,-80,-109,125,85,22}, 180), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-2,-37,-87,-119,117,73,37,23,-21,-50,-82,-122}, 138), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{107,24,-20,-39,-78,-113,119,65,48,66,-47,-16,-97,-110,-75,76,27,15,9,-4,-42,-94,-112,52,27,16,4,-7,-61,-86,-51,122}, 75) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{71,-94,-124}, 108), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-115,-119,103,71,40,6,-94,-25,-84,-80,-97,105,85,53,29,-71,-4,-66,-123,101,88,50,11,-79,-42,-90,-100,126,88,106}, 200));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{49,1,28,-11,-36,-69,-98,32}, 65) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-52,105,15,88,6,-93,-102,99,-126,39,53,95,120,77,-4,-100,-35,89,120,17,80,21,-78,-92,-78,-42,23,-113,46,75,-66,-53,-20,-2,104,1,65,5,-94,-117,98,-127,38,10,94,123,76,-5,-99,-40,-104,49,30}, 44), com.pp.gossiphub.Guard.d(new byte[]{-53,-42,-68,-103,100,83,117,24,-4,-43,-72,-98,47,72,36,30,-8,-34,-25}, 155)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-78,-1,-104,-29,-100,61,61,57,94,-81,-42,-14,-13,115,20,121,16,-88,-93,-83,-54,51,-118,41,78,-99,-58,-30,-29,99,4,84,-64,31,-72,-124,-68,-35,0,89,127,122,-10,-109,-49,-109,53,54,-2,-63,32}, 194), com.pp.gossiphub.Guard.d(new byte[]{37,-9,-61,-71,-119,119,68,34,12,-86,-59,-95,-124,99,75,55,6,-84,-113,-18}, 115)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{37,-49,-3,-105,-94,84,119}, 107).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-5,-42,-75,-99,113,87,13,22,-15,-62,-85,-98}, 152), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-23,101,2,68,-62,-31,-122,-88,-66,-38,27,91,124,87,-8,-112,-47,-107,50,3,-14,17,-74,-127,-82,-54,11,75,109,118,-24,-127,-8,-123,34,5,-30,1,-90,-87,-34,-6,-5,123,28,110,-40,-9,-112,-7,-108,53,12,-15,16,-87,-88,-83,-54,35,74,111,90,-25,-128,-48,68,99,4,105,0,88,-103,-35,-6,-4,122,28,124}, 40), com.pp.gossiphub.Guard.d(new byte[]{-17,-90,-117,96,4,47,11,-30,-59,-47,-83,-104,60,94,34,9,-15,-59,-77,-111,52,92,32,81,-2,-64,-70,-51,109,72,62,0,-2,-62,-24}, 168)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{65,51,7,-3,-43,-69,-108,116,112,41,12,-31,-50}, 55), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-92,-108,98,70,40,4,-23,-49,-107,-114,105,74,35,58,-16,-54,-74,-115,101}, 210), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{106,94,40,16,-2,-34,-77,-111,75,84,51,28,-11,-16,-66,-122,107}, 28), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{87,46,3,-24,-13,-94,-114}, 48), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{16,-9,-40,-79,-84,102,88,36,3,-21}, 119), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-76,-109,124,85,16,30,-26,-53}, 211), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{26,55,23,-29,-106,-77,-101,102,92,53,81}, 58));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{14,11,-23,-60,-80,-118,108,70,96,18,27,-13,-55,-5,-87,109,89,37,2,-16,-48,-14}, 72)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,78,26,-66,-65,-73,-48,61,84,117,76,-15,-106,-1,78,109,10,77,10,-81,-65,-89,-63,2,-124,35,68,-124,-64,-103,-10,-99,59,58,58,95,-113,-41,-15,-8,116,21,98,17,-74,-106,110,-115,42,62,42,79,-72,-57,-31,-30,-92,67,100,83,-32,-71,-87,-67,-38,28,90,127,80,55,-42,-13,-31,115,20,97,16,-88,-81,-83,-54,35}, 157), com.pp.gossiphub.Guard.d(new byte[]{123,38,12,-23,-44,-93,-59,119,74,37,15,-96,-10,-48,-3,-98,126,92,54,10,-14,-106,-91,-127,97,81,57,17,-4,-57,-93,-117,43,75,105,3,-30,-33,-21}, 43)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-44,-112,41,49,45,75,-128,10,-87,-50,53,70,99,90,-29,-124,-58,-128,-39,38,93,123,124,-6,-97,-16,-105,49,56,52,85,-86,17,-80,-55,27,77,106,84,-22,-113,-32,-121,33,36,36,69,-86,1,-94,-33,-36,-67}, 19), com.pp.gossiphub.Guard.d(new byte[]{-27,-91,-103,125,73,41,18,-91,-26,-74,-101,33,-62,-65,-4,93}, 172)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,75,-14,-106,-35,-113,40,50,44,76,-115,-55,-18,-51,-90,69,99,68,45,-63,-25,-9,68,-67,92,125,80,-7,-97,-38,-106,51,27,51,84,-81,-48,-23,-5,109,11,76,10,-81,-76,103,-122,35,28,35,68,-66,-64,-103,-20,-99,59,60,58,95,-115,-41,-15,-8,116,21,77,-47,-16,-119,-37,-115,42,27,42,78,-119,-57,-32,-51}, 181), com.pp.gossiphub.Guard.d(new byte[]{9,13,-3,-57,-10,-60,52,92,52,81,-94,-113,44,109,-82,11,25,12,-28,-62,-91,-111,36,115,46,0,-18,-65,-106,-20,-36,95,95,47,17,-12,-45,-4}, 90))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{-111,-27,-96,98,91,50,64,47,-14,-36,-78}, 166)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{55,63,-14,-63,-71}, 85)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-127,-31,-39,58,26,123,90,-72,-101,-8,-47}, 177), com.pp.gossiphub.Guard.d(new byte[]{81,-79,-87,-118,-22,-53,42,8,107,72,-95}, 97), com.pp.gossiphub.Guard.d(new byte[]{-25,-57,35,0,100,69,-96,-126,-3,-34,59}, 215)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,52,93,123,118,-6,-97,-22,-105,49,56,52,85,-67,-47,-10,-47,110,11,100,-53,-22,-113,-28,-121,33,34,36,69,-103,-63,-25,-40,94,125,26,115,26,-65,-121,-73,-48,61,-108,-5,18,-73,-102,-81,-55,0,76,109,90,-23,-114,-29,-122,35,27,-29,2,-89,-75,-33,-7,-3,-68,91,125,94,-8,-111,-55,-107,50,12,-14,17,-74,-114,-82,-53,51,75,108,68,-24,-127,-8,-123,34,36,34,71,-72,-1,-103,-38,92,123,28,76,24,-79,-120,-75,-46,15,-110,49,86,-102,-50,-21,-36,107,12,101,8,-96,-95,108}, 96), com.pp.gossiphub.Guard.d(new byte[]{-4,-74,-110,115,72,63,89,-56,-37,-73,-101,52,27,99,81,-44,-54,-72,-124,111,78,106,25,-19,-43,-26,-87,109,64,39,15,-13,-6,-98,-106,-103,98,19}, 191)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-100,-9,89,120,17,112,21,-78,-116,-78,-41,56,-113,-26,-38,44,111,43,16,-5,-114}, 28), com.pp.gossiphub.Guard.d(new byte[]{-83,-103,-100,-106,111,70,116,35,-2,-48,-66}, 154)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-63,103,1,99,-60,-29,-124,-25,-128,-39,33,93,122,83,58,17,107,71,-74,-15,-75,-118,97,24}, 42), com.pp.gossiphub.Guard.d(new byte[]{-86,-120,-9,-78,116,77,32,82,-63,-36,-82,-128}, 153)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,69,-10,-109,-22,-109,52,54,48,73,-91,-51,-22,-12,106,15,118,7,-96,-94,-92,-59,44,-127,-24,-109,-105,123,89,47,19,-12,-35,-2}, 185), com.pp.gossiphub.Guard.d(new byte[]{-103,-99,117,87,37,25,-30,-53,-19,-68,103,75,39}, 213))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-125,37,6,-32,63,88,-68,-36,-3,-59,121,30,122,22,-77,-118,-77,-44,22,80,105,86,45,-50,-53,-56,-87,72,96,75,37,-60,-27,-60,97,6,0,62,91,-76,27,-70,-33,54,87,113,114,-12,-108,-51,-111,54,17,46,75,-86}, 99), com.pp.gossiphub.Guard.d(new byte[]{-83,-101,-98,-100,110,94,53,16,-76,81,82,83,48,24,110,41,-19,-46,-71,-55,94,70,42,12,-32,-54,-74,-104}, 156)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-14,84,115,20,112,16,-87,-111,-83,-54,38,74,111,86,-25,-128,-62,-124,37,26,-31,2,127,-68,29,-68,-36,51,89,127,81,54,-43,-14,-43,114,23,111,15,-88,-123,108,-117,44,7,40,64,-127,-59,-29,-4,98,7,126,63,88,-69}, 23), com.pp.gossiphub.Guard.d(new byte[]{27,105,44,-30,-48,-84,-121,102,2,-93,-32,-35,-66,-114,-20,-37,94,88,33,4,-74,-29,-75,-97,123,85,57,27,-9}, 42)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{93,123,92,58,-39,-2,-42,118,19,107,19,-76,-100,-80,-55,48,77,106,108,-22,-113,-16,71,100,37,102,-61,-30,-121,-58,-65,-40,53,92,125,72,-7,-98,-24,-106,51,26,51,84,-82,-48,-23,-15,109,11,76,10,-81,-119,103,-122,35,10,35,69,-122,-64,-104,-63,-99,58,5,58,95,-66}, 189), com.pp.gossiphub.Guard.d(new byte[]{-101,-23,-84,98,80,44,7,-26,-126,35,96,93,62,113,53,29,-1,-51,-79,-102,115,21,21,16,-15,-44,-93,-100}, 170))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-52,-5,-111,-71,88,110,28,60}, 159) : com.pp.gossiphub.Guard.d(new byte[]{42,-36,-20}, 126));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{123,82}, 91) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{5,113,52,-18,-41,-66,-52,91,70,40,6}, 50) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-21,-57,54,113,53,10,-31,-111,-128,-125,111,67}, 216) : com.pp.gossiphub.Guard.d(new byte[]{-124,-114,96,64,48,10,-17,-60,-32,-113,-110,124,82}, 200));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,113,26,-66,-65,-73,-48,59,84,116,117,-15,-106,-25,-114,42,33,43,76,-106,8,-89,-64,43,68,100,101,-31,-122,-102,-66,-37,61,-101,58,95,-96,-41,-16,-54,116,21,96,17,-73,-88,-82,-53,25,75,109,100,-24,-127,-39,69,100,5,87,1,-90,-81,-34,-6,-3,123,28,113}, 157), com.pp.gossiphub.Guard.d(new byte[]{68,83,57,17,-16,-58,-15,-96,110,87,32,9,-27,-34,-23,-91,98,82,45,11,-25}, 23)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{56,50,-7,-60,-66}, 90), com.pp.gossiphub.Guard.d(new byte[]{111,33,56,31,-7}, 33), com.pp.gossiphub.Guard.d(new byte[]{60,-30,-49,-96,-113,125}, 110), com.pp.gossiphub.Guard.d(new byte[]{-118,-112,107,71,51,64,60,-15,-56,-78,-113,104,64}, 197)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-14,-70,-99,120,92}, 188).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{124,34,15,-32,-49,-67}, 46).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{18,2,21,-31,-54,-19,-95,100,68,44,17,-89,-24,-80,-119,97,71,51,64,87,-50,-40,-82,-120,117,87,57,27,-65,-113}, 50));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-110,55,57,47,72,-89,-52,-19,-38,105,15,64,6,-93,-108,99}, 114) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{119,-106,51,28,51,84,-65,-48,-24,-29,109,10,103,10,-81,-104,-89,-63,2,-124,35,69,-78}, 87) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{49,99,42,0,-23,-116,-122,-123,103,77,62,70,101,2,86,2,-89,-112,-33,-7,-6,-68,91,124,81,-8,-111,-23,-107,50,41,50,86,-105,15,26,31,-12,-30,-114,-55,-24,-127,-32,-123,34,28,34,71,-88,-1,-101,-7,92,123,28,115,24,-80,-79,-75,-46,61,82,118,119,-17,-120,-27,-116,44,39,41,78,-104,6,-91,-62,46,66,102,103,31,-72,-115,-68,-35,37,89,126,92,-10,-109,-22,-109,52,54,-16,15,-88,-108,-84,-51,56,73,111,96,38,-59,-30,-37,98,7,126,63,88,-72,-36,-4,-3,-71,88,113,78,-11,-110,-19,-110,55,21,47,73,-118,12,-85,-52,28,72,96,102,37,-60,-27,-2,97,7,56,62,91,-76,-37,-4,-57,120,17,102,21,-77,-76,-78,-41,15,-113,46,75,-75,-53,-20,-59,104,0,65,-60}, 17),
                    com.pp.gossiphub.Guard.d(new byte[]{-48,-57,-81,-124,-33,83,82,50,30,-29,-103,56,80,-91}, 131) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-10,-127,123,19,38,25,-11,-113}, 214) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{98,15,-11,-14,-36,-72,-114,59,91,59,23,-31,-45,-7,-44,103,90,52,30,-81,-53,-93,-104,110,88,105,17,-24,-45,-73,-60,87,80,57,41,59,-66,-33,-71,-105,117,78,120,17,-7,-57,-12,-102,124,66,36,14,-32,-39,-20,-118,127,93,39,71,-19,-64,-67,-61,101,68,46,58,12,-4,-56,-78,-107,119,22}, 66)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{98,47,47,7}, 33)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{32,-18,-41,-96,-119,101,94,105,38,-14,-53,-89,-127,113}, 112), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-72,-39,-93,-104,118,86,32,81,-13,-64,-66,-124,105,79,107}, 152)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-54,-108,52,63,49,86,-65,-50,-21,-46,107,12,97,8,-95,-70,-91,-61,4,66,103,117,31,-72,-117,-68,-35,50,-103,56,81,-112,-43,-14,-12,114,23,113,15,-88,-110,108,-117,44,27,40,65,-71,-59,-30,-11,98,6,65,63,88,-75,28,115,-102,63,23,55,81,-110,-44,-11,-36,113,22,103,-44,45,104,3,47,-79,-102,-2,-41,93,110,106}, 23), com.pp.gossiphub.Guard.d(new byte[]{-115,-119,114,64,54,67,-42,-45,-95,-79,-115,124,95,47,19,-10,-42,-9,-65,81,20,123,38,-29,-56,-122,-86,36}, 200)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,36,77,106,91,-22,-113,-28,-121,32,21,36,68,-113,-63,-26,-5,-98,58,60,-5,26,-65,-97,-73,-48,43,84,117,88,49,24,1,11,-11,-40,-30,-54,-21,-82,-43}, 80), com.pp.gossiphub.Guard.d(new byte[]{100,44,16,-13,-100,-27,-76,98,91,44,5,17,-22,-99,-111,-98,110,81,55,19,-74,87,82,97}, 42))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,16,60,92,-99,-39,-2,-57,118,19,107,19,-76,-102,-80,-55,48,77,106,108,42,-55,-18,-12,-90,69,98,118,-30,-122,-64,127,-98,59,32,59,93,-98,-40,-15,-34,117,18,109,18,-73,-128,-81,-55,10,76,109,117,41,-56,-31,-13,101,2,115,2,-90,-95,-33,-8,-43}, 127), com.pp.gossiphub.Guard.d(new byte[]{33,-13,-57,-67,-107,107,17,118,79,-55,-56,-94,-114,120,72,60,2,-90,-23,-83,-128,103,79,51,58,94,-42,-39,-94}, 119))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,23,32,-17,14,-85,-122,-85,-51,4,72,97,73,-27,-126,-3,-126,39,53,95,121,122,-4,-99,-58,89,120,17,124,21,-78,-125,-78,-41,47,79,104,65,-20,-115,-6,-119,47,42,38,67,-96,-61,-28,-55,-96,127,24,72,28,-67,-118,-71,-33,22,86,115,92}, 114), com.pp.gossiphub.Guard.d(new byte[]{92,91,108,59,121,49,25,-7,-47,-80,-44,67,94,48,30}, 190)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-56,99,4,127,0,89,-70,-35,-6,-60,122,31,106}, 38), com.pp.gossiphub.Guard.d(new byte[]{106,41,9,-27,-64,-88}, 41)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-65,-58,-30,-23,99,4,94,0,88,-103,-35,-6,-47,-70,89,127,95,57,-43,-13,-37,-88,-111,48,73,-92,-51,-21,-20,106,15,102,7,-95,-94,-92,-59,42,65,103,82,30,-69,-93,123,-102,63,0,55,80,-69,-44,-12,-1,113,22,101,14,-85,-124,-85,-51,4,72,97,78,37,-60,-27,-9,97,6,15,62,90,-99,-37,-4,-47}, 201), com.pp.gossiphub.Guard.d(new byte[]{33,-27,-43,-65,-50,63,12,36,12,-87,-102,-25,4,-123,-122,99,33,-18,-51,-49,-78,-104,104,94,122,41,-7,-50,-69,-112,122,71}, 114))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{13,-82,-21,40,-119}, 45) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-25,4,-123,-122,99,50,-32,-39,-34,-68,-111,121,1,122,-103,63,4}, 199) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{56,31}, 24) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,80,-25,-127,-56,-124,37,61,33,71,120,-2,-101,-10,91,122,30,127,-40,-10,-110,-4,73,-78,81,118,69,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-10,98,6,71,63,88,-127,28,-69,-36,33,88,113,73,-11,-110,-31,-110,54,55,47,72,-104,-52,-20,-25,105,14,88,-58,-27,-126,-42,-126,39,16,95,121,124,-4,-99,-14}, 170), com.pp.gossiphub.Guard.d(new byte[]{116,50,0,-12,-125,-13,-63,111,121,30,111,92,121,58,123,-40,68,83,57,17,-16,-58,-15,-96,99,79,35,76,-93,-101,-23,-84,98,80,44,7,-26,-117}, 39))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,58,65,102,127,30,-69,-125,-69,-36,12,-104,-125,-124,109,125,23,82,113,22,105,14,-85,-109,-85,-52,33,-120,-17,6,-93,-79,-93,-60,47,64,25,116,29,-70,-82,-70,-34,21,87,112,66,-12,-108,-43,81,112,8,101,-51,-20,-115,-49,-119,46,50,38,66,-119,-61,-28,-42,96,57,14,-12}, 68), com.pp.gossiphub.Guard.d(new byte[]{43,-10,-36,-71,-124,115,21,49,29,-26,-44,-94,-49,111,13,58,10,-26,-64,-84,-57,82,87,37,13,-15,-64,-93,-85,-105,114,82,123,51,-35,-104,-1,-94,103,76,26,54,-72,-98}, 123))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,75,-32,-72,-71,-67,-38,53,90,126,127,-9,-112,-3,-108,52,63,49,86,-112,14,-83,-54,38,74,110,111,-25,-128,-11,-124,37,29,33,70,84,-2,-101,-30,-101,60,62,-8,23,-80,-116,-76,-43,8,81,119,98,-18,-117,-41,-117,45,46,-26,-55,40}, 163), com.pp.gossiphub.Guard.d(new byte[]{-46,-58,-80,-120,102,102,87,51,27,-69,-22,-72,-127,122,83,59,0,-77,-31,-100,-93,33,0,99}, 132)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,20,56,80,-111,-43,-14,-61,114,23,111,15,-88,-122,-84,-51,52,73,110,96,38,-59,-30,-16,-94,65,102,74,30,-70,-68,123,-102,63,36,55,81,-110,-44,-11,-38,113,22,113,14,-85,-100,-85,-51,14,72,97,121,37,-60,-27,-9,97,6,15,62,90,-99,-37,-4,-47}, 123), com.pp.gossiphub.Guard.d(new byte[]{-34,-62,-76,-116,98,90,98,71,-96,-40,-37,-77,-103,105,91,45,29,-73,-6,-68,-105,118,92,34,21,-81,-27,-88,-107}, 136))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-42,-77}, 185), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-86,-105}, 176), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{118,68,34,14,-6,-60,-93,-123,85,77,41,30,-11}, 18), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-67,-69,103,71,55,9,28,-5,-50}, 135), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{126,72,43,23,-27}, 27), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-43,126,26,91,27,-68,-105,-72,-48,17,85,114,91,-14,-106,-35,-113,40,50,-20,11,-84,-124,-88,-64,1,69,98,83,-30,-121,-1,-65,-40,54,92,125,68,-7,-98,-48,86,117,18,70,18,-73,-128,-81,-56,51,-116,43,76,-90,-56,-31,-40,101,3,92,2,-89,-120,-33,-8,-62,124,30,126,-39,-8,-111,-61,-107,50,12,50,87,-117,-49,-23,-20,108,13,95,9,-81,-86,-90,-61,51,67,100,66,32,-1,-104,-9,-100,61,10,-7,24,-79,-80,-75,-46,63,82,119,78,-17,-120,-3,76,107,12,83,8,-96,-95,-91,-62,52,66,102,109,31,-72,-94,-68,-35,36,-103,56,81,-125,-43,-14,-61,114,22,81,15,-88,-123,-84,-50,46}, 65), com.pp.gossiphub.Guard.d(new byte[]{-98,-116,117,70,47,7,-4,-121,-80,-128,118,74,36,8,-29,-2,-54,-76,-109,117,26,63,25,-2,-38,-80,-112,61,18,18,24,-22,-51,-90,-52,95,88,49,33,-61,-122,-29,-60,98,79,46,21,17,-22,-109}, 206));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-10,-35,-88,-110}, 126), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-7,-48,-73,-111}, 121), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{108,82,63,16,-1,-51}, 30), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-33,-5,-128,-74,64,127,17,59,-57,-30,-126,-86,70,9,10,50,-33,-32,-106,-80}, 150)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{85,67,44,29,-3,-43,-15,-74,125,65,32,76,-60,-33,-67,-101,110,66,32,68,-63,-61,-81,-121,-109,127,89,57,8,-14,-122}, 23));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{7,16,-16,-52,-81,-128,116,118,93,125,30,-48,-37,-86,-112,59,22,27,21,-12,-45,-75,-36,47,79,35,8,-85,-8,-90,-117,108,67,49,68,-32,-54,-92,-125,-108,113,72,40,91,-13,-54,-8,-104,120,89,45,83,-13,-57,-79,-122,98,76,46,7,-17,-119,-65,-114,114,77,45,13,-94,-29,-95,-79,-103,113,93,63,31,-22,-48,-7,-4,31}, 70)
                + com.pp.gossiphub.Guard.d(new byte[]{117,61,90,-32,-41,-94,-42,116,70,54,82,-2,-59,-69,-99,100,72,46,74,-53,-55,-87,-127,105,69,39,7,-14,-56,-109,-2,-115,112,94,59,10,-3,-105,-75,-102,122,71,51,18,-28,-113,-95,-104,126,11,37,15,-18,-50,-91,-116,101,79,98,32,-28,-14,-41,-77,-36,127,83,43,29,-12,-62,-71,-115,51,93,63,80,-37,-53,-95,-119,108,88,40,5,-89,-46,-86,-60,115,87,51,3,23,-1,-50,-71,-37,99,86,45,5,-74}, 60)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{58,-3,-42,-65}, 125)) + com.pp.gossiphub.Guard.d(new byte[]{-109,-6}, 179) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{1,-94,-33,-36,-67}, 33) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{97,71,-22,-52,-89,-122,108,82,37,127,21,-8,-59,-5,-113,106,81,57,17,-75,-10,-70,-100,112,94,44,11,-95,-116,-101,-117,112,120,38,10,-87,-124,-128,-112,120,80,75,49,81,-68,-44,-88,-39,81,89,34,16,-26,-35,-77,-123,121,64,32,12,-32,-117,-87,-120,122,67,53,75}, 72));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-82,-85,-97,126,72,123,59,-3,-43,-66,-104,53,28,19,48,-3,-47,-84,-123,96,67,37,15,-16,-99,-13,-49}, 130)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-40,-69,-100}, 154));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,74,31,-71,-70,-68,-35,52,89,127,112,-10,-109,-4,-109,53,60,48,73,-111,13,-84,-51,50,73,110,76,-26,-125,-10,67,96,33,98,-1,30,-69,-114,-69,-36,39,88,113,113,-11,-110,-21,-110,54,55,47,72,-91,-52,-20,-25,105,14,127,-58,-27,-126,-42,-126,38,32,-97,62,91,-72,-37,-3,-15,120,17,102,21,-78,-116,114,-111,54,22,46,74,-109,-53,-19,-18,104,1,93,5,-93,-92}, 162), com.pp.gossiphub.Guard.d(new byte[]{-107,-91,90,111,4,46,43,-66,-21,-103,-87,83,127,17,50,-46,-107,54,115,-80,17,27,42,-41,-115,-117,-82,68,108,26,38,-46,-32,-128}, 197))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{127,-100,29,30,-5}, 95) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-1,-69,-105,117,91,39,0,-23}, 179) : (days + com.pp.gossiphub.Guard.d(new byte[]{93,-40,-38,-93,-118}, 125))) + com.pp.gossiphub.Guard.d(new byte[]{103,78}, 71) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{55,114,48,2,-6,-47,-76,-39}, 23) : com.pp.gossiphub.Guard.d(new byte[]{109,40,-18,-36,-96,-117,98,85,108}, 77)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{92,81,45,5,-69,-15,-68,-127}, 31)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{12,43,-70,-11,-112,-89,54,121,61,16,-9,-33,-93,-118,46,102,41,18}, 92), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,37,47,73,-115,12,-85,-52,28,72,97,76,-27,-126,-4,66,97,6,6,62,90,-125,-37,-3,-2,120,17,77,21,-77,-76,115}, 114), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-106,113,93,33,20,-80,-60,-85,-108,44,72,37,25,-31,-62,-94,-60}, 183))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,97,-19,-118,-52,74,105,14,82,6,-94,-92,99}, 176) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-101,60,38,56,81,-87,21,-76,-43,51,81,118,80,-18,-117,-31,-117,44,23,40,65,-127,-59,-30,-37,98,6,71,-1,30,-69,-112,-69,-35,20,88,113,89,-11,-110,-1,-110,55,9,47,72,-77,-52,-19,-38,-87,72,97,115,-27,-126,-13,-126,39,30,-97,62,91,-77,-37,-4,-57,120,17,122,21,-77,-76,-78,-44,52,-113,46,75,-92,-53,-20,-42,104,1,92,5,-93,-92,-94,-57,48,-65,94,123,80,-5,-100,-25,-104,49,41,53,82,-69,-46,-10,-9,-81,78,107,118,-21,-116,-9,-120,33,12,-27,4,-91,-124,-95,-58,-64,126,26,67,27,-67,-66,120,-105,48,58,52,85,-124,-47,-10,-57,110,11,115,-53,-22,-113,-51,-121,33,40,36,69,-83,-63,-26,-31,-98,59,41,59,93,-108,-40,-15,-23,117,18,108,18,-73,-99,-81,-55,10,76,109,117,41,-56,-31,-13,101,2,115,2,-90,-95,-33,-8,-43,-67}, 123),
                com.pp.gossiphub.Guard.d(new byte[]{12,31,-1,-58,-12,-104,119,72,112,28,-5,-35,-68,-124,120,93,59,71}, 88) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{127,26,-8,-54,-78,-103,124,22}, 95) : com.pp.gossiphub.Guard.d(new byte[]{90,-3,-35,-95,-97,118,81,32,92}, 122)) + com.pp.gossiphub.Guard.d(new byte[]{55,101,52,2,-10,-110,-72,-124,47,65,63,76,-1,-53,-71,-56,70,69,49,13,-11,-61,-75,-123,-33,80,82,43,91,-8,-36,-76,-104,97,20}, 23)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-42,-104,49,32,53,82,-69,-46,-9,-49,-81,78,107,105,-21,-115,-60,-120,33,9,37,66,-67,-62,-25,-11,-97,57,48,60,93,-123,-39,-2,-56,118,19,121,19,-75,-74,-80,-55,17,-115,44,77,-97,-55,-18,-41,102,2,69,3,-92,-119,96,119,63,-2,-56,-78,-116,120,76,50,86,-37,-37,-92,-37}, 27), com.pp.gossiphub.Guard.d(new byte[]{-109,-110,100,70,56,12,-8,-50,-22,-89,103,80}, 210))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-46,-106,50,57,51,84,-66,-48,-23,-48,109,10,94,10,-82,-91,-89,-64,26,68,101,93,-31,-122,-110,-66,-38,27,91,124,102,56,-41,-16,-52,116,21,72,17,-73,-94,-82,-53,23,75,109,110,38,9,104}, 25), com.pp.gossiphub.Guard.d(new byte[]{-13,-78,-124,102,88,44,24,-30,-60,-82,-56,76,67,60,74,-83,-116}, 178)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-10,120,17,64,21,-78,-101,-78,-41,47,-113,46,75,-119,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,21,127,25,80,28,-67,-91,-71,-34,40,86,115,89,-13,-107,-42,-112,41,49,-19,12,-83,-65,-87,-50,55,70,98,101,-29,-124,-23,64,87,-33,-34,-88,-110,108,88,44,18,-74,-5,-69,-124,59}, 59), com.pp.gossiphub.Guard.d(new byte[]{-110,-111,101,89,57,15,-7,-55,-21,-92,102,95}, 211))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{16,19,-5,-57,-69,-115,127,67,38,6,-89,-64,-92,-115,111,71,37,78,95,-50,-47,-71,-102,105,92,120,20,-7,-59,-83,-45,121,84,41,79,-17,-61,-88,-53,107,74,60,14,-16,-60,-80,-122,34,76,33,49,11,-4,-48,-73,-125,55}, 81));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,105,2,-89,-112,-33,-7,-6,-68,91,124,124,-8,-112,-37,-107,50,28,50,87,-82,-49,-24,-8,108,12,71,9,-82,-72,-90,-61,59,67,100,76,-32,-72,-71,-67,-38,4,-102,57,94,-126,-42,-13,-60,115,20,125,16,-88,-91,109,68,-56,-58,-90,-101,98,15}, 133), com.pp.gossiphub.Guard.d(new byte[]{41,-27,-57,-76,-125}, 106)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,16,55,80,-67,25,-77,-44,33,80,104,111,-19,-118,-44,74,105,14,102,6,-93,-101,-93,-60,44,64,25,96,29,-70,-68,-70,-33,32,-105,54,83,-125,-45,-12,-49,112,9,73,13,-86,-118}, 122), com.pp.gossiphub.Guard.d(new byte[]{84,118,22,90,-60,-6,-101,-89,50,117,21,57,-57,-18,-119,-53,71,102,12,34}, 26))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,39,78,107,68,38,-54,-17,-40,103,1,68,4,-91,-67,97,-128,-39,53,93,123,112,-6,-97,-16,-105,49,50,-12,19,-76,-92,-80,-56,14,77,106,70,-22,-113,-10,-121,32,9,36,68,-123,1,-96,-7,-46,125,27,86,26,-65,-105,-73,-48,57,84,117,75,-15,-106,-15,-114,43,28,-21,10,-81,-67,-89,-64,53,68,101,78,-31,-121,-72,-66,-37,52,-124}, 81), com.pp.gossiphub.Guard.d(new byte[]{-31,-89,-112,38,81,43,67,-41,-46,-91,-1,-111,115,28,21,21,-9,-107,-123,-103,122,64,115,34,-7,-33,-95,-117,126}, 169)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-16,126,27,91,-37,-6,-97,-13,-105,49,62,52,85,-70,-47,-9,-24,-82,-1,-93,-124,126,9,-88,-63,44,69,98,93,-30,-121,-45,-65,-39,2,92,125,68,57,-40,-15,-39,117,18,109,18,-74,-81,-81,-56,37,76,109,85,-23,-115,-29,70,101,2,103,2,-89,-116,-33,-7,-6,-68,91,124,127,-8,-111,-4,-107,50,27,50,87,-81,15,-82,-53,3,75,108,110,40,-57,-32,-32,100,4,79,1,-90,-80,-34,-5,-62,123,28,115,24,-80,-79,117,-108,53,10,49,86,-93,14,-83,-54,28,74,110,111,-25,-128,-21,72,-93,66,103,74,31,-71,-80,-68,-35,42,89,126,73,-10,-109,-45,-109,52,9,-16,15,-88,-66,108,-117,44,62,40,65,-72,-59,-30,-28,98,7,97,-1,30,-69,-112,-69,-35,20,88,113,70,-11,-110,-19,-110,55,57,47,72,-111,12,-85,-52,28,72,97,86,-27,-126,-25,-126,38,39,-97,62,91,-74,-37,-4,-57,120,17,102,21,-78,-97,-78,-42,23,79,104,69,-20,-114,-18,99,-126}, 65)
                        + com.pp.gossiphub.Guard.d(new byte[]{67,100,73,-32,-71,-106,112,-100,61,10,57,95,-106,-42,-13,-21,-77,82,119,91,-17,-119,-58,-116,45,2,41,79,-128,6,-91,-62,20,66,102,103,31,-72,-109,124,-101,60,0,56,80,-101,-43,-14,-36,114,23,110,15,-88,-72,99,-117,44,46,40,65,-82,-59,-30,-1,98,6,71,63,88,-120,-36,-4,-9,121,30,72,-42,-11,-110,-55,-110,55,14,47,72,-65,-52,-20,-21,-87,72,97,115,-27,-126,-13,-126,39,4,95,121,122,60,-37,-4,-47,120,17,105,21,-78,-87,-78,-42,23,79,104,93,44,125,26,1,-25,-55,-93,-94,101,68,35,65,96,57,19,61,90,-91,-38,-1,-56,119,17,88,20,-75,-88,-79,-41,14,78,106,115,-21,-116,-9,-120,33,20,-27,4,-91,-89,-95,-57,-14,126,27,115,27,-68,-121,-72,-47,60,85,115,116,50,99,63,0,-6,-115,44,77,-113,-55,-18,-49,-90,69,98,118,-30,-121,-16,-65,-39,26,-100,-117,-86,57,116,31,38,-75,84,117,94,-15,-105,-62,-114,43,3,43,76,-91,-56,-31,-33,101,2,125,2,-89,-112,31,-66,-37,9,91,124,73,-8,-112,-41,-107,50,27,-24}, 163),
                com.pp.gossiphub.Guard.d(new byte[]{-34,-64,-18,-119,101,89,47,10,-4,-121,-108,-118,107,87,98,5,-27,-21,-37,-66,-120,126,94,121,23,-7,-106,-95,-100,122,65,113,0,-25,-63,-93,-119,37,10,16,7,-14,-122,-90,-123,109,2,39,18,26,-5,-47,-91,-37,120,75,55,0,-27,-48,-12,-110,126,93,112,8,-17,-64,-87,-104,38,9,56,21,-17,-58,-83,-115,101,13,96,62,16,-7,-100,-88,-97,109,77,39,86,-14,-63,-70,-106,116,67,111,6,-24,-34,-82,-60,3,34}, 144)
                        + com.pp.gossiphub.Guard.d(new byte[]{-58,-34,-16,-99,123,67,108,7,-29,-33,-83,-57,97,68,41,6,-94,-56,-82,-75,-101,126,72,50,21,-9,-104,-72,-104,53,85,115,60,-2,-34,-30,-68,98,67,63,74,-19,-51,-79,-113,102,65,111,66,-24,-50,-52,-86,-100,112,87,122,22,-19,-59,-10,-121,113,80,61,28,-3,-54,-96,-119,105,79,106,63,-40,-49,-87,-117,97,100,35,6,-31,-65,-56,-76,-114,111,79,56,20,-73,-45,-69,-126,122,64,62,30,-30,-53,-93,-104,43,93,32,28,-17,-122,-105,-117,108,86,97,5,17,-1,-33,-80,-98,126,3}, 146)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-54,-21,-78,-106,118,82,17,20,-13,-46,-14,-94,117,91,59,29,-84,-20,-65,-128,108,66}, 156)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{83,46,13,-24,-60,-20,-38,59,71,124,28,-11,-128,-66,-99,120,94,40,12,-25,-63,-91,-54,53,18}, 59));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{94,86,47,25,-6,-38,-75,-105,50,103,57,29,-6,-40,-83,-121,42,109,45,17,-17,-58,-95,-61,42,119,16,55,17,-13,-39,-100,-101,126,89,126}, 26)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{63,2,-31,-60,-96,-56,62,31,59,64,-32,-55,-28,-119,38,28,115,81,-68,-111,-16,-48,50,17,6,113,79,-88}, 87));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,25,52,85,-70,-47,-9,-30,110,11,107,-53,-22,-113,-35,-121,32,21,36,68,-125,-63,-26,-9}, 119), com.pp.gossiphub.Guard.d(new byte[]{-105,-97,125,66,53}, 212)));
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
