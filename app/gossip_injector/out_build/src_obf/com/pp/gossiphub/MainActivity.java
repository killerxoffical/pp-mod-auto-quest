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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-51,72,78,41,73,-70,-105,-12,-45}, 175));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-67,-101,-21,-82,108,75,103,84,-75,-106,-11}, 141));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{-25,-121,-87,43,119,11,44,-42}, 169).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{5,37,-57,-123,-107,-87,74,112}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-109,-81,-80,74}, 193);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{97,71,-81,-22,-88,-113,43,24,121,90,-79}, 81);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{11,-28,-39,-70,-127,119,78,36,22,-31,-51,-77}, 108);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{30,23,-28,-59,-68,-124,51,122,48,2,-19,-63,-65}, 89);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-81,-124,103,7,37,2,-12,-62,-95,-124,99,76,37,44,80,-6,-45,-88,-119,112,72,63,23,-25,-42,-68,-128}, 204);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{96,31,78,-63,-28,-101,-54,-21,-88,-27,70,-60,-57,-73,-117,119,69,31,19,18,-8,-101,-118,-104,118,82,58}, 48);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{105,21,54,-52}, 59);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-13,-49,48}, 194);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{-49,-88,-104,118,68,58,20,-32,-38,-67,-97,72}, 187),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-59,-48,-73,-122,96,88,36,22,-82,-5,-87,-103,99,79,33,4,-25,-47,-83,-116,108}, 150))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{115,43,5,-31,-50,-92,-64,-117,113,29,42,30,-24,-48,-66,-114,54,84,36,3,-78,-40,-66,-101,107,74,62,2,-2,-48,-26,-57,86,73,33,2,-15,-60,-32,-69,-111,106,82,55,21,-8,-36,-9,-105,123,80,115,27,-1,-61,-69,-113,97,64,107,30,-31,-51,-25,-119,99,66,42,1,-24,-63,-45,-2,-83,76,27,22,49,-56,-105,-105,-91,95,29}, 38))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-122,-102,104,84}, 195), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{-97,56,23,60,92,-105,-39,-2,-57,118,19,107,19,-76,-100,-80,-55,49,77,106,98,42,-55,-18,-55,102,2,79,3,-92,-128,96,-65,-40,7,92,125,68,-7,-98,-27,-106,50,53,-13,16,-111,-92,111,-114,43,59,43,77,-114,-56,-31,-56,-91,68,101,113,33,-64,-103,-26,-99,59,60,58,95,-121,-41,-16,-13,116,21,120,-47,-16,-119,-39,-115,42,21,42,79,-113,-57,-32,-60,-92,67,100,71,-32,-72,-71,-67,-38,13,90,126,121,-9,-112,-3}, 127),
                com.pp.gossiphub.Guard.d(new byte[]{-42,-41,-95,-107,107,68,55,127,51,-14,-40,-66,-38,-5,-72,-61,86,-41,-58,-68,-123,98,85,111,9,-20,-63,-82,-103,37,8,55,20,-20,-57,-90,-111,33,6,31,16,18,-14,-106,-120,-106,119,67,118,6,-15,-57,-89,-127,48,72,59,4,-24,-50,-71}, 134))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{114,17,64,51,-42,-19}, 34));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{63,104}, 31) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{26,29,-10,-33,-7,-70,120,89,38,0,-10,-64,-15,-93,122,71,57,9}, 93));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-59,-84,64,25,127,29,-70,-124,-70,-33,53,87,112,75,-12,-107,-43,-111,54,23,-18,13,-86,-109,-86,-50,9,71,96,85,-28,-123,-41,-127,39,18,94,123,75,-5,-100,-26,-104,49,18}, 36), com.pp.gossiphub.Guard.d(new byte[]{-101,-28,-84,66,112,12,39,-58,-126,-110,-91,-68,75,111,25,63}, 170))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-79,-103,125,64,58}, 152) : com.pp.gossiphub.Guard.d(new byte[]{-105,48,25,52,85,-84,-47,-10,-19,110,11,126,11,-84,-105}, 119)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{124,86}, 25) : com.pp.gossiphub.Guard.d(new byte[]{-1,-46}, 157);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-18,-34,-67,-77,103,75,39,15}, 143), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-28,-81,74,113}, 134));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{2,-95}, 116));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-55,122,31,79,23,-80,-78,-76,-43,58,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,100,-125,36,36,32,121,91,-3,-102,-9,-102,63,6,-9,22,-77,-100,-77,-44,53,80,104,111,-19,-118,-29,74,105,14,66,6,-94,-87,-93,-60,46,64,25,96,29,-70,-82,-70,-33,38,87,112,124,-12,-107,-6,-111,55,34,46,75,-109,11,-86,-49,30,71,97,100,-28,-123,-16,-127,39,30,94,123,84}, 61), com.pp.gossiphub.Guard.d(new byte[]{68,95,50,26,-77,-37,-65,-48,96,92,109,15,-7,-49,-88,-100,98,6,36,68,-19,-57,-74,-64,-98,125,94,51,14,-12,-51}, 23)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{121,31,112,-42,-11,-110,-14,-110,55,15,47,72,-96,-52,-19,-44,105,14,64,6,-93,-100}, 153), com.pp.gossiphub.Guard.d(new byte[]{75,-71,-4,-110,-96,92,119,22}, 122)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-65,-52,-19,-3,105,14,64,6,-93,-116}, 207), com.pp.gossiphub.Guard.d(new byte[]{-121,-102,117,95,112,38,-32}, 212)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-43,124,29,126,25,-65,-74,-74,-45,60,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,100,95,-32,-71,-73,-67,-38,51,90,126,117,-9,-112,-54}, 63), com.pp.gossiphub.Guard.d(new byte[]{112,32,20,-15,-37,-85,-51,77,72,41,6,-3,-55,-78}, 51)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-12,113,22,101,14,-85,-124,-85,-52,55,72,97,86,37,-60,-27,-54,97,6,1,62,91,-78}, 52), com.pp.gossiphub.Guard.d(new byte[]{99,47,22,-12,-49,-93,-104,32,81,95,48,25}, 39)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-64,-22,-124,44,1,1,51,27,-27}, 165));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-11,113,22,97,14,-86,-85,-85,-52,14,72,97,84}, 52), com.pp.gossiphub.Guard.d(new byte[]{81,94,51,24,-4,-113,-113,-119,104,89,47,26,-5}, 20)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{114,90,55,28,-40,-48,-69,-108,125,95,124,18,-1,-62}, 28));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-87,-62,-25,-34,-97,56,5,60,93,-119,-39,-1,-24,118,19,106,19,-76,-127,-80,-56,3,77,106,74}, 197), com.pp.gossiphub.Guard.d(new byte[]{72,86,37,6,-29,-36,-96,-107}, 24)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{119,52,113,16,-111,-110,-83,-18,47,78,75,72,-21,-88,-27,-124,5,6,33,98,-93,-62,-65,-4}, 149));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,79,-28,-123,-4,-127,38,39,94,123,111,-5,-99,-58,-104,49,8,53,82,-93,-46,-10,-3,111,8,108,-52,-21,-116,-31,-120,33,25,37,66,-75,-62,-26,-19,-97,56,39,60,93,-91,-39,-2,-45,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94}, 167), com.pp.gossiphub.Guard.d(new byte[]{38,-21,-51,-92,-120,114,114,30,13,29,-24,-55,-82,-105,101,82}, 101)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{104,41,106,5,-122,-121,-90,-29,32,67,64,125,28,-99,-98,-71,-6,59,90,87,84,-9,-76,-15}, 138));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-112,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,28,72,97,88,-27,-126,-54,-126,39,8,95,121,112,-4,-99,-59,89,120,17,114,21,-77,-69,-78,-41,32,79,104,82,44,-53,-20,-4,104,1,118,5,-93,-94,-94,-57,40,-65,92,91,110}, 215), com.pp.gossiphub.Guard.d(new byte[]{57,-21,-35,-74,-126,112,20,18,17,-14,-33,-70,-128,121,12,109,74,-59,-57,-92,-115,37,96,38,20,-24,-61,-38,-2,31,-102,-87}, 122))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,12,61,90,-116,-38,-1,-1,119,16,125,-44,-13,-108,-60,-112,41,30,45,75,-118,-54,-17,-64,-89,68,67,118}, 128), com.pp.gossiphub.Guard.d(new byte[]{-38,-63,-96,-120,37,109,45,66,99,38,45}, 137))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-19,-108,53,18,49,86,-80,-50,-21,-7,-85,74,111,111,-25,-128,-21,-124,36,37,33,70,120,-2,-101,-18,91,122,31,87,23,-80,-103,-76,-43,16,-111,48,73,-92,-51,-22,-43,106,15,112,7,-96,-74,-92,-60,29,65,102,97,30,-69,-116,-69,-35,20,88,113,87,53,-44,-11,-44,113,22,112,14,-85,-124}, 23), com.pp.gossiphub.Guard.d(new byte[]{-120,-101,115,84,39,22,-78,-44,-66,-101,107,95,108,10,-86,-33,-87,-117,111,65,100,6,-17,-64,-87,-77,-34,124,82,63,90,-23,-39,-92,-123,98,91,33,22,-65}, 216))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,45,70,99,90,-29,-124,-7,-128,-39,13,93,123,100,-6,-97,-26,-105,48,5,52,84,-97,-47,-10,-50,-82,77,106,126,-22,-113,-26,-121,32,15,36,69,-105,-63,-25,-46,-98,59,11,59,93,-98,24,-73,-47,57,-108,51,84,-108,-48,-23,-5,109,11,70,10,-81,-97,-89,-64,53,68,100,101,-31,-122,-113,126,-99,58,2,58,95,-68,-41,-15,-14,-76,83,116,72,-16,-119,-30,-115,43,44}, 73), com.pp.gossiphub.Guard.d(new byte[]{115,35,18,-13,-24,-47,-81,-104,59,87,44,11,-29,-106,-73,-111,51,83,37,80,-29,-53,-84,-97,127,10,127,72,-28,-50,-92,-106,98,65,53,5,13,-19,-109}, 35))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,22,59,92,-89,-40,-15,-50,117,18,64,18,-74,-81,-81,-56,51,76,109,90,-23,-113,-54,-122,35,5,-29,2,-89,-122,-33,-7,-4,124,29,69,25,-65,-68,118,-107,50,29,50,86,-105,-49,-24,-33,108,12,77,9,-82,-113,-90,-61,59}, 126), com.pp.gossiphub.Guard.d(new byte[]{51,-29,-46,-77,-88,-111,111,88,40,90,-3,-41,-9,-104,122,64,115,31,-16,-60,-84,-122,35}, 99))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,42,46,74,-127,-53,-20,-58,104,1,120,5,-94,-74,-94,-57,62,127,24,84,28,-67,-110,-71,-33,26,86,115,107,51,-46,-9,-44,111,9,69,12,-83,-102,-87,-50,56,-122,37,66,-70,-62,-25,-6,-97,57,48,60,93,-127,-39,-1,-16,-72,-101,-6}, 113), com.pp.gossiphub.Guard.d(new byte[]{-29,-51,-69,-100,104,82,52,30,-72,-42,-75,-106,123,70,60,5,-66,-127,-32}, 160))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,121,10,-81,-65,-89,-64,2,68,101,74,33,-64,-103,-25,-99,58,33,58,94,-107,-41,-16,-18,116,20,85,-33,62,1}, 141), com.pp.gossiphub.Guard.d(new byte[]{28,7,-22,-62,-94,-124,110,8,46,8,-85,-118,-19}, 79)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{80,69,59,6,-24,-62,-65,-125,106,73,51,15,-22,-54,-29,-124,96,73,83,59,25}, 17) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-27,-97,57,48,60,93,-75,-39,-2,-55,118,19,126,-45,-14,-105,-10,-113,41,42,44,77,-100,-55,-17,-26,102,3,108,-61,45,1,-96,-7,-44,125,27,86,26,-65,-120,-73,-48,42,84,117,95,-15,-106,-16,-114,43,37,-21,-62,-23,-114,-11,-122,35,51,35,68,-122,-64,-103,-10,93,124,29,65,25,-66,-119,-74,-46,8,83,116,79,-16,-119,-55,68}, 34),
                com.pp.gossiphub.Guard.d(new byte[]{40,-27,-45,-93,-99,118,69,113,49,-1,-34,-19,14,-117,-120,105,42,-11,-55,-78,-105,102,2,6,1,18,-5,-50,-4,-35,58,126,45,30,-14,-48,-89,-45,58,127,63,79,-62,-62,-85,-126,100,0}, 120))));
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
                com.pp.gossiphub.Guard.d(new byte[]{98,7,104,63,88,-75,17,-69,-36,41,88,112,119,-11,-110,-52,82,113,22,99,14,-85,-110,107,-118,47,0,39,64,-95,-60,-28,-29,97,6,23,-2,29,-70,-68,-70,-33,17,87,112,105,-12,-107,-20,-111,54,31,-18,13,-86,-110,-86,-49,58,71,97,98,36,4,18,19,-27,-23,-41,-72,-117,59,123,41,8,-80,-106,53,82,-75,-46,-9,-49,111,9,82,12,-84,-83,105,-120,33,49,37,67,-124,-62,-25,-50,95,126,27,110,27,-68,-122,-72,-47,46,85,115,126,-14,-105,-49,79,110,11,95,-53,92,121,32,8,-24,-64,-125,-126,101,64,96,-65,-40,37,92,124,125,-7,-98,-56,-106,51,50,51,84,-69,16,-81,-56,26,76,109,84,-23,-114,-64,-122,35,5,-29,2,-89,-122,-33,-7,-6,124,29,76,25,-66,-109,-74,-46,19,-109,50,87,-70,-49,-24,-45,108,13,122,9,-82,-117,-90,-62,3,67,100,73,-32,-70,-102}, 130),
                com.pp.gossiphub.Guard.d(new byte[]{-41,-41,-71,-37,103,91,60,6,-79,-33,-67,-50,99,73,60,74,-1,-63,-76,-113,113,75,49,93,-95,-12,-34,-82,-35,59,107,40,28,-18,-34,-77,-126,52,114,34,1,-73,-113,-81,-113,99,93,47,73,-4,-56,-26,-128,124,83,46,14,-14,-6,-98,-70,-99,118,95,42,84,-73,-58,-89,-99,112,87,34,80,-87,-114,-66,-119,127,95,57,72,-32,-45,-84,-128,102,81,97,6,22,-20,-50,-88,-43}, 153)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{118,19,126,19,-75,-68,-80,-55,62,77,106,79,-22,-113,-9,-121,32,58,36,69,-67,1,-96,-7,-5,125,27,86,26,-65,-105,-73,-48,43,84,117,103,-15,-106,-15,-114,43,37,43,76,-95,-56,-32,-21,101,2,92,-62,-31,-121,-104,-66,-37,3,91,124,70,56,-41,-16,-44,116,21,109,17,-74,-126,-82,-53,50,75,108,110,-24,-127,-2,-123,35,36,-30,1,-90,-83,-34,-5,-23,-69,90,127,93,-9,-112,-21,-108,53,39,49,86,-93,-50,-22,-21,-85,72,73,124,39,-58,-29,-31,99,4,105,0,88,-109,-35,-6,-44,-70,89,126,92,-10,-110,-33,-109,52,25,48,72,-119,13,-84,-51,56,73,110,112,-26,-125,-61,-125,36,9,-32,63,88,-120,-36,-3,-54,121,30,101,22,-78,-77,115,-110,55,28,47,73,-128,-52,-19,-40,105,14,82,-58,-27,-126,-6,-126,39,12,95,121,122,-4,-98,-2}, 150),
                com.pp.gossiphub.Guard.d(new byte[]{6,3,-30,-56,-97,-65,-98,127,84,47,23,-20,-105,-65,-122,52,64,38,3,-7,-52,-70,-127,117,11,38,6,-21,-52,-93,-127,36,87,45,65,-79,-65,-38,-72,-118,114,89,60,86,-73,-5,-96,-104,103,91,124,20,-22,-40,-92,-113,110,10,37,7,-32,-49,-85,-60,106,81,97,2,19,-15,-34,-73,-98,126,23}, 67))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-53,120,17,65,21,-78,-76,-78,-41,56,-113,46,75,-76,-53,-20,-62,104,1,116,-33,36}, 59), com.pp.gossiphub.Guard.d(new byte[]{36,-1,-46,-70,-106,118,17,57,1,-76,-115}, 119)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-51,-20,-5,-74,81,104}, 157));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-94,-9}, 130) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{29,24,-11,-46,-10,-79,117,64,58,19,-1,-50,-68,-119}, 90));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{37,-51,-31,-128,-87,72,110,120}, 102)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-13,-72,-100,115,69,57,1,-23,-115,-120,-126,121,89,36,6,-1}, 181), com.pp.gossiphub.Guard.d(new byte[]{-48,-38,-76,-109,100,71,35,11,-91,-124,-25}, 147));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-33,-45,-76,-119,109,24,18,24,-14,-35,-67,-105}, 157), com.pp.gossiphub.Guard.d(new byte[]{122,44,28,-85,-23,-95,-115,100,77}, 46));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,111,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,59,54,58,95,-121,-41,-16,-54,116,21,127,-47,-16,-119,-39,-115,43,44,42,79,-90,-57,-32,-35}, 172), com.pp.gossiphub.Guard.d(new byte[]{-105,-114,99,72,108,39,-29,-54,-83,-119,117,64,55}, 208)), com.pp.gossiphub.Guard.d(new byte[]{-102,-23,-87,100,82,44,18,-26}, 170));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-16,-41,-75,-114,56,113,58,26,-11,-57,-69,-97,119,15,10,4,-1,-37,-90,-120,113}, 125));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{25,-23,-60,-83,-124,99,70,120}, 105) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-55,120,16,87,21,-78,-84,114,-111,54,53,46,74,-117,-53,-20,-4}, 59), com.pp.gossiphub.Guard.d(new byte[]{-9,-85,-116,118,1,3,55,27,-2,-41}, 165)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-82,-63,-25,-34,-98,59,4,59,93,-108,-40,-15,-23,-75,84,117,119,-15,-105,-62,-114,43,3,43,76,-73,-56,-31,-13,101,3,78,2,-89,-104,-33,-7,-6,124,29,98}, 196), com.pp.gossiphub.Guard.d(new byte[]{91,87,56,5,-31,-108,-110,-111,114,85,60,29}, 25)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,105,16,-88,-87,-83,-54,35,74,110,101,-25,-128,-3}, 124), com.pp.gossiphub.Guard.d(new byte[]{6,0,-21,-62,-88,-106,97,80}, 74)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,96,-12,-108,-46,81,112,9,93,-51,-20,-115,-6,-119,46,24,38,67,-91,-61,-28,-34,96,57,16}, 183), com.pp.gossiphub.Guard.d(new byte[]{23,30,-29,-54,-8,-47,54,103,49,23,-9,-44,-67}, 92)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-106,-124,108,122,89,47,29,-10,-102,-15,-72,85,90,52,23,-8,-33,-66,-98,106,87,120,88,-94}, 194), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,37,95,121,112,-4,-99,-11,-103,62,9,54,83,-75,-45,-12,-33,112,9,113,13,-86,-125,106,-119,46,50,38,67,-84,-61,-27,-20,96,57,33,61,90,-91,-38,-1,-19,119,17,88,20,-75,-83}, 98), com.pp.gossiphub.Guard.d(new byte[]{115,32,0,-7,-51,-88,-98,41,105,35,11,-20,-54}, 48)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,40,62,90,-101,-37,-4,-41,-72,87,112,77,-12,-107,-20,-111,54,31,46,74,-127,-53,-20,-13,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84,53,20,119}, 129), com.pp.gossiphub.Guard.d(new byte[]{12,27,-4,-50,-72,-110,57,95,54,27,-16,-57,-3,-36,63}, 95)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{98,36,0,-4,-56}, 49));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-52,71,67,43,26,-26,-44,-68}, 174));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-106,-46,-9,-40,111,8,127,12,-83,-108,-87,-50,0,70,99,76,35,-62,-25,-9,-97,57,58,60,93,-76,25,-72,-47,5,-107,52,85,-96,-47,-10,-47,110,11,75,11,-84,-111,-88,-64,1,69,98,75,-30,-122,-51,-65,-40,37,-100,59,92,-95,-40,-15,-55,117,18,74,18,-74,-67,-81,-56,24,-116,43,76,-100,-56,-31,-42,101,3,66,2,-89,-120}, 213), com.pp.gossiphub.Guard.d(new byte[]{73,64,54,20,-74,-6,-70,-97,123,95,53,79,-55,-52,-95,-114,121,9,110,71,-54,-52,-89,-122,108,82,37}, 26)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-87,-64,-103,-6,-99,59,58,58,95,-80,23,-74,-45,3,83,117,118,-16,-119,-32,65,-84,75,108,67,-24,-128,-53,-123,34,19,34,71,-66,-1,-104,-38,-100,61,2,-7,24,-79,-91,117,-108,53,0,49,86,-79,-50,-21,-21,107,12,113,8,-96,-95,-91,-62,43,66,102,109,31,-72,-123,124,-101,60,1,56,80,-101,-43,-14,-20,114,22,93,15,-88,-126,-84,-51,52,73,110,120,-26,-125,-6,-125,36,25,-32,63,88,-83,-36,-3,-59,121,30,124,22,-78,-71,-77,-44,33,80,104,105,-19,-118,-3,74,105,14,82,6,-93,-108,-93,-60,37,64,24,89,-35,-4,-99,-59,-103,63,58,54,83,-69,-45,-12,-49,112,9,100,-51,-20,-115,-33,-119,46,23,38,66,-123,-61,-28,-55}, 195), com.pp.gossiphub.Guard.d(new byte[]{-7,-83,-101,42,93,39,71,-12,-64,-94,-111,103,82,40,127,25,-4,-47,-66,-119,53,24,39,4,-4,-41,-74,-127,49,22,111,28,-24,-51,-89,-98,96,69,34,70,-23,-51,-96,-121,111,83,90}, 173)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-49,-30,-108,-70}, 156));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-4,120,16,91,21,-78,-100,-78,-41,46,79,104,71,44,-53,-20,-47,104,0,65,5,-94,-68,-94,-57,63,127,24,95,28,-67,-126}, 59), com.pp.gossiphub.Guard.d(new byte[]{20,36,-61,-110,-126,-75,91,122,4,34,-52,-7}, 85)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,67,-19,-118,-11,-118,47,31,39,64,-69,4,108,66,-51,-63,-47,-71,-120,125,92,63}, 176), com.pp.gossiphub.Guard.d(new byte[]{5,9,-23,-63,-80,-123,100,71,97,79,95,126,27,113,27,-68,-121,-72,-47,33,85,114,77}, 73))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{83,116,93,-16,-119,-16,-115,42,41,42,79,-70,-57,-32,-37,-92,65,68,115,32,90,80,58,16,-14,-55,-79}, 179) : com.pp.gossiphub.Guard.d(new byte[]{-62,-56,-94,-120,106,81,41,64,-99,24,47,-4,27,-68,-107,-72,-47,40,85,114,113,-14,-105,-30,-113,40,19}, 135));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{36,14}, 65) : com.pp.gossiphub.Guard.d(new byte[]{-46,-95}, 176);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{124,76,43,37,-11,-39,-71,-111}, 29), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{17,-3}, 116).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{69,66,61,7,-15,-39,-75,-117,46,89,35,75,-49,-57,-81,-117,111,86,44}, 22) : com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-45,126,27,98,27,-68,-69,-72,-47,36,85,114,77,50,-47,-10,-62,110,11,114,11,-84,-98,-88,-63,56,-123,36,69,-104,-63,-26,-31,-98,59,14,59,93,-104,24,-73,-48,44,84,116,109,-15,-105,-56,-114,43,55,43,77,-114}, 65)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,92,-17,-120,-13,-116,45,40,41,78,-75,-58,-29,-38,-93,66,103,115,-33,-2,-101,-37,-101,60,59,56,81,-90,-43,-13,-12,114,23,76,15,-88,-110,108,-117,44,6,40,64,-127,-59,-30,-10,98,6,75,63,88,-75,-36,-4,-15,-71,88,113,78,-11,-110,-3,-110,54,47,-17,14,-85,-122,-85,-52,57,72,97,89,-27,-126,-17,-126,39,16,95,121,112,-4,-99,-2,-103,62,31,-10,21,-78,-90,-78,-41,32,79,104,73,-20,-116,-51,73,104,1,108,5,-94,-99,-94,-57,48,127,24,113,28,-68,-67,-71,-34,63,86,112,80}, 178), com.pp.gossiphub.Guard.d(new byte[]{-109,-88,-105,105,95,51,90,-5,-35,-93,-127,112,81,61,82,-44,-34,-88,-126,100,95,35,74,-81,-120,-123,-121,107,67,47,3,-95,-63,-47,-89,-119,117,86,63,87}, 192)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{125,38,0,-28,-63,-94,-112,108,8,-89,-64,16,68,101,82,-31,-122,-115,-66,-38,27,-101,58,95,-86,-41,-15,-2,116,21,69,17,-73,-92,110,-115,42,18,42,79,-74,-57,-32,-30,100,5,99,-63,-32,-71,-85,-67,-38,43,90,126,121,-9,-112,-3}, 48), com.pp.gossiphub.Guard.d(new byte[]{-63,-63,-93,-125,37,98,47,13,-32,-44,-42,-80,-102,60,119,53,30,-9,-105,-71,-101,52,126,59,31,-7,-62,-89,-105,105}, 137))));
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
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,39,23,-16,-36,-69,-122,82,68,34,14,-20,-9,-91,-109,103,70,47,7}, 52), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{29,29,-9,-41,-15,-65,65,15,109,33,-30,-60,-96,-123,110,92,32,68,99,4,84,0,89,-82,-35,-5,-4,-70,89,126,69,-10,-110,-33,-109,52,38,48,72,-123,-51,-22,-37,-86,73,110,123,-26,-125,-6,-125,37,62,32,121,105,-3,-102,-27,-102,62,39,-9,22,-78,-98,126,-110,54,27,-17,14,-85,-128,-85,-52,55,72,97,86,37,-60,-27,-3,97,7,50,62,91,-77,-37,-4,-57,120,17,124,-43,-12,-107,-57,-111,54,31,46,75,-66,-53,-19,-18,-88,71,96,78,-28,-123,-3,-127,38,47,94,122,123,59,-38,-1,-2,119,16,109,20,-75,-98,-79,-41,8}, 85), com.pp.gossiphub.Guard.d(new byte[]{37,-27,-49,-81,-55,71,105,103,69,-48,-62,-78,-63,104,118,90,57,25,-11,-102,-69,-115,117,84,57,17,-77,-45,-93,-107,110,14,121,65,-66,-46,-23,-100,104,6,55,1,-16,-42,-82,-110,-102}, 109)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{13,13,-25,-57,-31,-81,-71,88,29,-66,-5,56,-103,-107,-98,120,92,57,26,-24,-44,-16,15,-88,-72,-84,-51,58,73,110,85,-26,-126,-61,67,98,7,107,63,89,-112,-36,-3,-56,121,31,92,22,-77,-85,-77,-44,46,80,105,108,45,-52,-19,-40,105,15,76,6,-93,-77,-93,-59,10,-128,95,120,91,-4,-100,-35,-103,62,33,54,83,-86,-45,-12,-35,112,8,73}, 69), com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-122,100,0,112,24,59,-68,89,90,91,56,113,58,26,-11,-57,-69,-97,119,15,44,24,-18,-55,-90,-116,40,84,50,4,-3,-48,-30,-105,105,108,87,63,16,-2}, 164))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-99,-65,48,-49,-24,-56,108,13,116,9,-82,-78,-90,-61,54,67,101,102,32,-1,-104,-9,-100,60,55,57,94,-72,-42,-13,-54,115,20,121,16,-88,-87,-83,-54,57,74,110,111,39,107,44,10,-22,-49,-88,-102,-102,62,-35,-6,-31,122,31,102,23,-80,-97,-76,-43,32,81,119,104,46,-51,-22,-39,106,14,67,7,-96,-78,-92,-60,9,-127,32,121,70,-3,-101,-42,-102,63,45,55,81,-104,-44,-11,-62,113,22,112,14,-85,-124,107,-118,47,13,39,65,-126,-60,-27,-9,97,7,56,-2,29,-70,-119,-70,-34,25,87,112,96,-12,-107,-19,-111,55,48,46,74,-117,11,-86,-49,39,71,96,91,-28,-123,-18,-127,39,24,-98,63,124,-113,26,-71,-34,37,86,114,127,-13,-108,-58,-112,40,37,45,74,-69,10,-87,-50,27,70,99,90,-29,-123,-34,-128,-39,9,93,122,69,-6,-98,-57,87,118,19,126,19,-76,-127,-80,-55,36,77,106,91,42,-55,-17,-51,-85,69,99,72,34,-63,-26,-13,-98,59,2,59,92,-87,24,-73,-48,10,84,116,127,-15,-106,-32,-114,43,18,43,76,-93,8,-89,-64,16,68,101,82,-31,-122,-115,-66,-38,27,-101,58,95,-78,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,36,75,109,110,-24,-127,-12,69,100,5,68,1,-90,-77,-34,-5,-62,123,28,105,-40,-9,-112,-61,-108,52,51,49,86,-67,-50,-22,-21,-85,74,111,71,-25,-128,-5,-124,37,14,33,71,120,63}, 210),
                com.pp.gossiphub.Guard.d(new byte[]{0,30,-16,-38,-13,-67,95,28,111,35,-28,-62,-94,-121,96,82,34,70,-26,-53,-82,-110,109,69,75,59,17,-27,-101,-78,-112,124,82,37,85,-32,-37,-73,-47,114,90,44,15,-32,-50,-22,-128,107,72,40,69,102,35,86,-63,113,106,87,62,23,-9,-61,-7,-116,118,70,117,0,-5,-45,-91,-48,124,94,34,24,-85,-98,-28,-35,39,82,44,9,-26,-47,-31,-108,-112,62,79,57,20,-22,-36,-74,-41,98,93,49,83,-30,-48,-66,-118,98,12}, 87)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,112,-18,-118,-51,-117,44,27,40,65,-66,5,-92,-59,17,-127,32,121,70,-3,-102,-27,-102,63,18,55,81,-98,-44,-11,-62,113,23,66,14,-85,-77}, 177), com.pp.gossiphub.Guard.d(new byte[]{1,59,-36,-2,-126,-48,41,14,30,57,-37,-6,-122,-70,83}, 85)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,75,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-29,-127,38,49,94,123,67,-5,-100,-15,88,119,16,64,20,-75,-102,-79,-41,2,78,107,115,-21,-116,-9,-120,33,51,37,67,-114,-62,-25,-1,95,-74,-23,-71,-105,127,94,42,22,-5,-100}, 144), com.pp.gossiphub.Guard.d(new byte[]{118,59,29,-26,-48,-77,-101,46,108,40,6,-29,-57,-24,-49,82,64,40,6,-27,-45,-95,-78,-41}, 53))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,94,-21,-116,-9,-120,33,33,37,66,-69,-62,-26,-25,-97,56,21,60,92,-105,-39,-2,-49,-74,85,114,96,50,-47,-10,-8,110,10,75,11,-84,-121,104,-121,32,9,36,69,-67,-63,-26,-25,-98,58,49,59,92,-67,-40,-15,-56,117,18,99,18,-73,-113,-81,-56,41,-116,43,76,-81,-56,-32,-31,101,2,85,2,-90,-95,-33,-8,-43}, 174), com.pp.gossiphub.Guard.d(new byte[]{-64,-34,-88,-126,43,102,32,11,-30,-56,-74,-127,35,102,36,20,30,-9,-47,-81,-37,60,25,31,22,-5,-48,-89}, 143))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-121,-63,-26,-9,-98,59,14,59,92,-89,-40,-15,-15,117,18,123,-46,-15,-106,-38,-114,42,33,43,76,-90,-56,-31,-40,101,2,92,2,-89,-98,-33,-8,-49,124,29,77,-39,-8,-111,-59,85,116,21,84,17,-74,-123,-82,-53,45,75,109,110,-24,-127,-39,69,100,5,122,1,-90,-96,-34,-5,-27,123,29,84,24,-79,-93}, 196), com.pp.gossiphub.Guard.d(new byte[]{65,72,62,12,-82,-30,-94,-121,99,71,45,71,-59,-60,-80,-126,110,78,39,127,88,-67,-23,-85,-98,120,76,50,5}, 18))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-49,99,5,76,0,89,-84,-35,-5,-16,122,31,71,23,-80,-118,-76,-43,16,-111,48,73,-92,-51,-21,-26,106,15,103,7,-96,-101,-92,-59,42,65,103,88,30,-69,-114,123,-102,63,20,55,80,-67,-44,-12,-1,113,22,104,-50,-19,-118,-34,-118,47,24,39,65,-124,-60,-27,-54}, 38), com.pp.gossiphub.Guard.d(new byte[]{-114,-128,100,89,44,72,-58,-59,-79,-115,117,71,97,38,19,-15,-36,-88,-110,116,94,120,39,-9,-37,-79,-97}, 205))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,67,-25,-127,-56,-124,37,16,33,71,116,-2,-101,-61,-101,60,6,56,81,-108,21,-76,-43,56,81,119,98,-18,-117,-29,-117,44,23,40,65,-82,-59,-29,-28,98,7,114,-1,30,-69,-112,-69,-36,49,88,112,123,-11,-110,-12,82,113,22,118,14,-86,-77,-85,-51,14,72,97,125,-27,-125,-60}, 170), com.pp.gossiphub.Guard.d(new byte[]{97,42,10,-27,-41,-85,-113,103,63,78,60,18,-2,-42,-7,-101,123,89,38,17,-9}, 39)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,50,73,111,96,-26,-125,-37,-125,36,39,32,121,84,61,-36,-3,-19,121,30,105,22,-77,-77,-77,-44,48,-112,47,72,-98,12,-85,-52,28,72,97,72,-27,-126,-4,-126,39,41,95,120,85,-4,-99,-27,-103,62,40,54,83,-85}, 76), com.pp.gossiphub.Guard.d(new byte[]{116,3,49,-47,-13,-30,-90,85,86,122,24,47,-69,-100,-7,-69,88,123,24,33,-35,-5,-123,-87}, 39)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,15,-23,-53,-95,-92,99,70,33,127,-98,59,4,59,93,-98,-40,-15,-23,117,18,85,18,-73,-102,111,-114,43,59,43,76,-73,-56,-31,-31,101,2,98}, 41), com.pp.gossiphub.Guard.d(new byte[]{-36,-7,-96,-120,104,64,3,2,-27,-64,-32,-116,-101,105,73,43,90,-34,-51,-66,-110,112}, 138))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{22,-23,-56,-85,-119,35,23,120,2,-69,-39,-74,-35,97,64,59,27,-17,-55,-92,-116,106,7,118,87}, 126)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,43,69,98,93,-30,-121,-16,-65,-39,16,92,125,96,-7,-97,-42,-106,50,43,51,84,-81,-48,-23,-36,-83,76,109,75,-23,-114,-8,-122,35,9,35,68,-65,-64,-103,-39,-99,58,3,-6,-47,78,103,62,26,-6,-42,-107,-112,119,78,103}, 72), com.pp.gossiphub.Guard.d(new byte[]{-39,-57,-65,-104,126,75,37,72,-61,-61,-77,-115,96,71,97,72,41,-50,-43,-77,-107,127,126,57,16,-9,-100}, 143))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-39,-92,-101,126,94,118,68,-91,-35,-26,-118,99,10,39,76,-74,-107,-9,-26,-53,46,14,104,75,-96,-105,-27,-62}, 177)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-3,119,16,126,20,-75,-115,-79,-42,55,78,107,83,-21,-115,-42,-120,33,24,37,66,-79,2,-95,-58,-22,126,27,114,27,-68,-122,-72,-47,31,85,114,91,-14,-105,-17,-113,40,50,44,77,-75,9,96,51,-29,-55,-95,-124,112,64,45,118}, 58), com.pp.gossiphub.Guard.d(new byte[]{85,81,52,18,-69,-7,-74,-107,122,67,59,29,-25,-53,-15,-40,91,75,33,9,-20,-40,-88,-123,46}, 31))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-39,-92,-101,126,94,118,68,-91,-35,-26,-118,99,10,35,12,-19,-58,-84,-70,-114,113,93,34,10,-10,-47,-71,-126,125,85,48,25}, 177)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,73,11,-84,-126,-88,-63,57,69,98,91,-30,-121,-1,-65,-39,2,92,125,68,-7,-98,-27,86,117,18,70,18,-73,-98,-81,-56,50,76,109,99,-23,-114,-17,-122,35,27,35,68,-98,-64,-103,-31,93,124,29,77,25,-65,-70,-74,-45,36,83,117,112,-16,-119,-28}, 142), com.pp.gossiphub.Guard.d(new byte[]{-53,-49,-42,-80,-35,83,93,60,16,-5,-34,-73,-103,52,112,61,28,-3,-38,-96,-124,120,82}, 129))));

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
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-64,107,13,68,8,-95,-119,-91,-62,61,66,103,72,-33,-2,-101,-9,-101,60,6,56,81,-125,-43,-13,-2,114,23,104,-49,-18,-117,-33,75,106,15,105,7,-96,-102,-92,-59,47,65,102,97,30,-69,-69,-69,-36,33,-104,55,80,-91,-44,-11,-51,113,22,119,14,-86,-85,-85,-52,22}, 46), com.pp.gossiphub.Guard.d(new byte[]{127,61,21,-70,-1,-79,-113,54,19,116,55,-9,-57,-71,-116,107,13,30,14,-7,-52,-68,-57,46,119,43,12,-10,-127,-17,-1,-80,114,82,118,40,-10,-41,-93,-33}, 61))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-33,108,13,116,9,-82,-96,-90,-61,60,67,101,102,-32,-71,-106,-67,-37,22,90,127,64,-9,-112,-14,-108,53,12,49,86,-65,-50,-22,-20,107,12,111,8,-96,-95,-91,-62,51,-126,33,70,99,-2,-101,-12,-101,61,52,56,81,-71,21,19,28,-31,-62,-71,-97,46,101,45,25,-24,-58,-70,-57,-26,-125,-24,-125,37,44,32,121,81,-3,-102,-27,-102,63,16,-9,22,-77,-97,-77,-44,46,80,105,123,-19,-117,-58,-118,47,16,-25,6,-93,-73,99,-126,39,1,95,120,66,-4,-99,-9,-103,62,9,54,83,-109,-45,-12,-55,-80,79,104,93,-20,-115,-11,-119,46,31,38,66,-125,-61,-28,-2,-96,127,24,66,28,-68,-69,-71,-34,37,-106,-3,-90,124,93,37,80,-96,-114,-125,-125,101,7,27,7,-24,-46,-20,-34}, 47),
                com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-69,-103,118,95,54,22,-79,-42,-96,-100,45,77,40,30,-32,-34,-94,-58,105,77,32,7,-17,-45,-38,-2,-107,115,87,62,28,-22,-60,-10,23,-108,-89,114,3,-11,-36,-85,-103,44,108,37,26,-5,-50,-74,-59,76,66,48,3,-17,-19,-98,-71,-99,111,91,117,88,-42,-46,-11,-67,87,18,119,80,-21,-53,-69,-123,104,79,105,1,-29,-61,-85,-112,106,86,56,64,16,-16,-99,-114,-108,117,77,120,24,-28,-107,-102,-100,124,28,2,0,-31,-39,-10}, 153)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-37,118,18,89,19,-76,-98,-80,-55,48,77,106,67,42,-55,-18,-52,102,3,123,3,-92,-76,-96,-8,-13,125,26,99,-38,54,24,-73,-48,52,84,117,77,-15,-106,-30,-114,43,18,43,76,-114,-56,-31,-34,-91,68,101,82,-31,-122,-128,-66,-37,36,91,125,126,-8,-111,-55,85,116,21,68,17,-73,-82,-82,-53,62,75,109,104,-24,-127,-18}, 57), com.pp.gossiphub.Guard.d(new byte[]{-115,-111,101,113,30,25,25,-19,-45,-70,-99,55,100,48,7,-10,-58,-15,-92,96,65,33}, 194))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{-33,-39,-79,-110,116,25,21,24,-14,-48,-18,-45,71,95,60,6,-29,-60,-72,-114,110,9,9,4,-27,-64,-73,-112,34,9,1,51,18,-67,-5,-70,-105,124,75,119,35,-5,-40,-68,-111,122,85,43,78,111,44,105,-54,71,71,103,42,-22,-61,-86,-116,40,42,126,46,13,-90,-101,-118,-87,56,123,30,37,-76,-14,-74,-100,121,65,110,27}, 158) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{2,97,-126,-1,60,-99,-4,-71,111,80,52,19,-74}, 34) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{46,7,7,-9,-55,-36,-69,-35,85,127,96,89}, 36) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,94,26,-66,-75,-73,-48,58,84,117,76,-15,-106,-38,-114,43,18,43,76,-128,-56,-31,-50,101,3,78,2,-89,-65,5,126}, 157), com.pp.gossiphub.Guard.d(new byte[]{-116,-113,104,69,60,6,-13,-100,-27}, 205)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,36,68,101,93,-31,-122,-110,-66,-37,34,91,124,126,-8,-111,-18,85,116,21,96,17,-74,-70,116,77,108,13,114,9,-82,-78,-90,-62,9,67,100,81,-32,-71,-127,-67,-37,4,-102,-15,24,-80,-111,117,-108,53,19,49,86,-80,-50,-21,-63,107,12,119,8,-95,-95,-91,-62,59,-117,-53}, 71), com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-118,114,89,60,88,-37,-39,-74,-97,41,18,16,19,-5,-57,-69,-119,43,2,120,72,-61,-61,-77,-115,96,71,97,47,17,-14,-60,-11,-15}, 190)) +
                com.pp.gossiphub.Guard.d(new byte[]{10,26,-7,-110,-25,-74,85,4,15,42,-47,-128,-55}, 75) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{104,71,100,37,102,-61,34,99,53,54,18,-7,-100}, 72) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{71,40,-18,-36,-96,-117,98,6,12,32,-71,-126}, 77) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,77,7,-95,-88,-92,-59,45,65,102,97,30,-69,-87,-69,-36,39,88,113,127,-11,-110,-5,-110,54,61,47,72,-110,12,-85,-52,59,72,97,113,-27,-126,-59,-126,39,41,95,120,98,60,-37,-4,-20,120,17,102,21,-77,-78,-78,-41,56}, 138), com.pp.gossiphub.Guard.d(new byte[]{30,30,-9,-64,-69,-103,44,106,41,10,-25,-46,-88,-111}, 82))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,95,-20,-115,-35,-119,46,33,38,67,-115,-61,-28,-2,-96,127,24,101,28,-67,-108,-71,-33,26,86,115,94,-13,-108,-7,-112,40,35,45,74,-93,10,-87,-50,62,70,98,123,-29,-123,-58,-128,-39,5,93,123,124}, 175), com.pp.gossiphub.Guard.d(new byte[]{-101,-114,97,75,33,7,-94,-50,-75,-85,-34,126,80,62,27,-9,-44,-82,-40}, 200))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-43,-23,-118,-80}, 135));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{8,44,-63,-22,-123,-101}, 68));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,86,-4,-99,-27,-103,62,45,54,83,-86,-45,-12,-63,112,9,118,13,-86,-123,-86,-50,10,71,96,92}, 191), com.pp.gossiphub.Guard.d(new byte[]{100,34,8,-26,-36,-84,-126,98,5,2,6,-29,-43,-75,-83,-101,110}, 45))));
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
                com.pp.gossiphub.Guard.d(new byte[]{65,69,49,29,-6,-115,-127,-114,100,92}, 18), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,44,70,98,105,-29,-124,-13,-128,-40,21,93,122,100,-6,-97,-25,-105,48,55,-12,19,-76,-97,-80,-56,9,77,106,67,-22,-114,-55}, 73), com.pp.gossiphub.Guard.d(new byte[]{-108,-99,127,78,58,77,-63,-50,-92,-100}, 210)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-11,-99,59,54,58,95,-86,-41,-15,-2,116,21,77,17,-74,-112,-82,-53,14,-117,42,79,-90,-57,-31,-30,100,5,106,1,-89,-98,30,-67,-38,55,90,127,80,-9,-111,-40,-108,53,21,-15,16,-87,-105,-83,-53,20,74,110,111,-25,-128,-34,-124,36,37}, 32), com.pp.gossiphub.Guard.d(new byte[]{26,23,-11,-40,-84,-98,120,82,116,62,-9,-33,-91,-49,65,107,10}, 92))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-120,-99,115,73,101,43,-51}, 201), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{116,51,28,-11,-113,-27,-51,65,78,36,28}, 51), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,54,91,125,116,-8,-111,-26,-107,50,12,50,87,-67,-49,-24,-46,108,13,67,-55,-24,-127,-24,-123,35,40,34,71,-95,63,-36,-35,-24,-69,90,127,119,-9,-112,-46,84,115,20,70,16,-88,-87,-83,-54,37,74,111,119,-25,-128,-6,68,99,4,84,0,88,-103,-35,-6,-45,122,31,102,-40,-10,-109,-46,-109,52,25,48,73,-68,-51,-22,-2,-86,73,110,114,-26,-125,-12,-125,36,31,-32,63,88,-75,-36,-4,-3,121,30,80}, 94), com.pp.gossiphub.Guard.d(new byte[]{4,1,-9,-57,-71,-118,121,13,1,4,-18,-52,-24,5,-122,-79,100,36,-29,-52,-91,-1,-80,114,72,123,42,-20,-54,-76,-98,116,71,54,22}, 84))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{123,28,95,24,-79,-100,-75,-46,59,82,119,79,47,-50,-21,-60,107,12,118,8,-95,-68,-91,-61,4,-126,33,70,71,-2,-101,-16,91,122,31,115,23,-80,-118,-76,-43,8,81,118,81,-18,-117,-4,75,106,15,91,-57,-26,-125,-45,-125,36,31,32,121,121,-3,-102,-6,90,121,30,113,22,-78,-77,-77,-44,7,80,105,74,-19,-117,-52,74,105,14,109,6,-93,-102,-93,-60,49,64,25,114,29,-69,-68,-70,-33,48,87,115,81,52,-45,-12,-26,112,8,73,13,-86,-123,-86,-49,23,71,96,90,36,-61,-28,-47,96,57,0,61,90,-77,26,-71,-34,2,86,115,68,-13,-108,-11,-112,40,41,-19,12,-83,-109,-87,-50,53,70,98,99,35,-62,-25,-46,-97,56,3,60,93,-99,-39,-2,-49,118,18,83,19,-76,-103,-80,-56,3,77,106,83,42,-55,-18,-14,102,3,123,3,-92,-119,-96,-8,-7,-67,92,125,111,-7,-97,-41,86,117,18,86,18,-74,-67,-81,-56,34,76,109,84,-23,-114,-46,-122,34,41,35,68,-98,-64,-103,-31,-99,58,22,58,94,-97,-41,-16,-22,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,29}, 155),
                com.pp.gossiphub.Guard.d(new byte[]{18,20,-22,-56,-78,-107,97,20,50,30,-3,-112,-87,-117,108,88,62,24,-20,-37,-25,-64,37,67,54,11,-27,-59,-97,-68,-104,112,84,45,87,-72,-11,-93,-116,52,82,114,1,-4,-50,-96,-51,99,89,106,8,-21,-45,-81,-109,101,87,39,65,-7,-16,-53,-81,-36,119,83,58,29,-7,-59,-80,-44,120,87,40,80,-5,-63,-19,-103,101,70,38,11,-20,-122,-119,-123,118,76,34,8,95,-72,-99,-114,-114,116,25,58,2,-30,-63,-69,-99,97,11}, 91)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,124,-14,-105,-58,-113,40,5,44,77,-75,9,-88,-63,19,69,98,92,-30,-121,-24,-65,-39,28,92,125,82,57,16,53,61,-12,-57,-69,-46,62,16,1,15,-22,-51,-81,-54,38,8,21,9,-26,-49,-90,-106,40}, 181), com.pp.gossiphub.Guard.d(new byte[]{85,67,44,84,-35,-35,-90,-48,-19,-82,-17,76,-62,-60,-70,-100,102,72,49,68,-62,-41,-75,-113,-33,85,88,37}, 23))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,96,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-8,-104,49,24,53,82,-84,-46,-9,-40,-81,78,107,121,-21,-116,-31,-120,32,43,37,66,-100,-62,-25,-34,-97,56,40,60,92,-105,-39,-2,-24,-74,-99,-108,-79,126,80,51,4,-29,-62,-94,-114,115,28,124,78}, 167), com.pp.gossiphub.Guard.d(new byte[]{-40,-43,-73,-116,118,85,33,84,-46,-42,-68,-103,97,14,101,44,-55,-58,-88,-117,108,75,42,10,-26,-37,-12,-44,-42}, 155))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,6,53,82,-84,-46,-9,-47,111,8,114,12,-83,-124,105,-120,33,51,37,67,-120,-62,-25,-63,95,-79,-99,60,93,-88,-39,-2,-55,118,19,83,19,-76,-119,-80,-56,9,77,106,67,-22,-114,-59,-121,32,29,-28,3,-92,-121,-96,-7,-63,125,26,115}, 120), com.pp.gossiphub.Guard.d(new byte[]{49,-25,-59,-91,-70,-109,61,112,50,25,-4,-42,-92,-109,53,127,54,11}, 99))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-30,-89,107,71,32,20,22,-16,-38,-4,-84,123,75,54,30,-8,-46,-13,-45,61,17,-80,-55,34,77,107,102,-22,-113,-25,-121,32,27,36,69,-86,1,-96,-7,-43,125,26,100,26,-65,-83,-73,-47,24,84,117,74,49,-48,-23,-15,109,11,74,10,-81,-102,103,78,-41,-53,-84,-106,40}, 197), com.pp.gossiphub.Guard.d(new byte[]{-126,-118,122,1,103,28,22,-8,-35,-81,-109,119,95,119,33,-12,-58,-67,-101,127,87,104,78,-94,-116,-118,-119,106,71,50,8,-15,-124,-127,-125,111,0,23,12,18,-13,-49,-13}, 196))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{70,99,69,-29,-123,-58,-128,-39,1,93,122,69,58,-39,-2,-30,118,18,89,19,-76,-125,-80,-55,49,77,107,116,-22,-113,-10,-121,32,21,-21,3,-92,-89,-96,-7,-42,125,26,92,26,-65,-112,-73,-48,45,84,116,127,-15,-106,-48,-114,43,30,-21,10,-81,-67,-89,-64,53,68,100,101,-31,-122,-84,126,-99,58,23,58,94,-107,-41,-16,-38,116,21,108,17,-74,-121,110,-115,42,13,42,78,-113,-57,-32,-13,100,5,124,1,-90,-83,-34,-6,-5,-69,-22,-75,-103,110,22,18,21,-2,-41,-94,-48,-17,-120,-11,-116,45,20,41,78,-128,-58,-29,-52,-82,66,103,102,31,-72,-76,-68,-35,5,-103,56,81,-123,21,-76,-43,51,81,118,80,-18,-117,-31,-117,44,23,40,65,-127,-59,-30,-37,-83,65,102,90,30,-70,-79,-69,-36,54,88,113,72,-11,-110,-14,82,113,22,73,14,-85,-85,-85,-52,40,72,97,89,37,-60,-27,-46,97,6,0,62,91,-92,-37,-3,-2,120,17,73,-43,-12,-107,-57,-111,54,31,46,74,-115,-53,-20,-63,-78}, 166),
                com.pp.gossiphub.Guard.d(new byte[]{101,45,74,-21,-55,-87,-58,117,65,49,17,-24,-45,-53,-83,-35,125,93,46,28,-22,-105,-107,-103,113,82,32,81,-44,-50,-70,-116,35,121,47,0,-26,-44,-78,-124,104,79,110,65,-14,-6,-51,-72,-120,59,106,53,25,-18,-106,-110,-107,126,87,34,80,-18,-37,-71,-125,38,70,38,15,-18,-56,-27,-49,35,99,37,64,54,-38,-99,-9,-37,94,92,46,30,-11,-48,-12,-70,86,17,56,10,-4,-56,-10}, 44)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-54,96,57,1,61,90,-114,-38,-2,-11,119,16,109,-44,-13,-108,-3,-112,40,35,45,74,-92,-54,-17,-42,103,0,109,-60,44,2,-95,-58,-41,126,27,120,27,-67,-72,-72,-47,62,-107,52,85,-77,-47,-10,-48,110,11,97,11,-84,-105,-88,-63,1,69,98,91,34,-63,-26,-39,-98,59,59,59,92,-72,-40,-15,-55}, 35), com.pp.gossiphub.Guard.d(new byte[]{-122,-74,-122,61,126,58,20,-71,-105,-9,-80,103,81,32,26,-79,-12,-86,-104,100,79,46,74,-64,-20}, 192))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,15,54,82,-103,-45,-12,-33,112,9,112,13,-86,-101,-86,-50,5,71,96,122,36,-61,-28,-39,96,56,57,61,90,-74,26,-71,-34,59,86,114,121,-13,-108,-2,-112,41,16,45,74,-98,-54,-17,-18,103,0,111,-60,-29,-124,-46,64,-97,56,13,60,93,-91,-39,-2,-49,118,18,89,19,-76,-82,-80,-56,5,77,106,91,42,1,26,8,-23,-47,-19}, 121), com.pp.gossiphub.Guard.d(new byte[]{43,-6,-41,-89,-128,51,97,48,6,-22,-114,-113,-115,104,65,60,24,-89,-128,-27,-74,102,81,53,15,13,-5,-99,-12,-87,117,86,44,94}, 120))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-125,36,52,32,120,97,-3,-101,-36,-102,63,16,-8,22,-77,-122,-77,-43,22,80,105,67,-19,-117,-52,-118,47,26,-25,6,-93,-120,-93,-60,63,64,25,89,29,-70,-111,-70,-33,38,87,112,77,52,-45,-12,-28,112,9,126,13,-86,-107,-86,-49,56,-121,38,67,-126,-61,-28,-10,96,56,57,-3,28,-67,-126,-71,-33,16,86,115,89,51,-46,-9,-47,111,9,74,12,-83,-75,-87,-50,57,-122,37,66,-81,-62,-26,-19,-97,56,18,60,93,-92,-39,-2,-30,118,19,82,19,-76,-101,112,-113,40,29,44,77,-76,-55,-18,-15,102,2,69,3,-92,-119,96,-67,-2,9,-100,59,92,-125,-40,-15,-56,117,18,84,18,-73,-126,-81,-55,10,-116,43,77,-82,8,-89,-64,26,68,100,111,-31,-122,-112,-66,-37,34,91,124,83,-8,-112,-47,85,116,21,84,17,-74,-72,-82,-54,11,75,108,89,40,-57,-32,-32,100,5,110,1,-90,-89,-34,-6,-15,123,28,124,24,-79,-120,-75,-45,12,-110,49,86,-92,-50,-21,-45,107,12,121,8,-96,-95,101,-124,37,13,33,71,120,-2,-101,-8,-101,61,62,-8,23,-80,-97,-76,-43,44,81,118,95,-18,-117,-32,-117,45,46,40,65,-82,31}, 99),
                com.pp.gossiphub.Guard.d(new byte[]{22,10,-30,-46,-78,-120,-112,106,29,59,26,-9,-36,-8,-124,119,67,49,83,-12,-40,-68,-118,125,13,46,14,-20,-58,-70,-126,38,105,33,21,-25,-51,-32,-99,-121,109,93,40,9,-71,-105,-9,-76,122,91,32,6,-79,82,79,122,45,94,46,25,-3,-57,-75,-125,37,77,45,66,-80,-128,-53,-65,-115,60,90,52,0,-20,-34,-69,-112,46}, 69)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-65,-46,-10,-3,111,8,98,12,-83,-108,-87,-50,18,70,99,98,-29,-124,-21,64,-97,56,21,60,93,-91,-39,-2,-33}, 213), com.pp.gossiphub.Guard.d(new byte[]{-50,-54,-87,-126,125,87,102,54,-27,-43,-89}, 140))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-23,-104,49,9,53,82,-85,-46,-10,-3,111,8,82,12,-84,-95,-87,-50,55,-122,37,66,-106,-62,-25,-48,-97,57,60,60,93,-78}, 27), com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-82,-120,116,72,60,88,-60,-41,-93,-111}, 159))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-12,-105,49,56,52,85,-67,-47,-10,-61,110,11,117,11,-84,-105,-88,-63,54,69,99,100,-30,-121,-16,127,-98,59,20,59,92,-90,-40,-16,-23,117,18,125}, 26), com.pp.gossiphub.Guard.d(new byte[]{121,63,24,-82,-39,-93,-53,95,90,45}, 49))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{82,118,87,33,14,106,32,-22,-33,-89,-117,111,6,2,11,-16,-47,-88,-112,-33,86,92,46,25,-11,-53,-8,-36,54,122,36,22,-4,-111,-128,-114,96,72,32,76,-86,73,110,125,-26,-125,-6,-125,36,11,32,121,76,-3,-101,-36,90,121,30,64,22,-78,-77,-77,-44,63,80,104,105,-19,-118,-5,74,105,14,84,6,-93,-114,-93,-60,49,-128,-17,-114,-35,-4,-99,-24,-103,63,60,54,83,-125,-45,-11,-6,-80,79,104,119,-20,-115,-8,-119,47,32,-26,5,-94,-91,-94,-57,56,127,24,113,28,-68,-67,-71,-35,51,-68}, 178) +
                com.pp.gossiphub.Guard.d(new byte[]{-56,-32,-50,-85,-124,35,68,-83,-64,-103,-32,-99,58,23,58,95,-86,23,-74,-45,2,83,117,112,-16,-119,-4,-115,43,44,-22,-50,91,94,40,6,-92,-30,-82,-115,39,63,-34,-5,-26,123,28,103,24,-79,-100,-75,-45,18,82,119,88,47,3,115,76,107,12,104,8,-96,-85,-91,-62,51,66,103,74,31,-72,-100,-68,-35,36,89,126,126,-10,-109,-4,83,114,23,117,15,-87,-86,-84,-51,31,73,111,96,38,96,42,6,-16,-58,-71,-1,-47,61,127,52,19,-9,-53,-9,-39,53,103,54,0,-25,-43,-17,-83,98,69,37,74,-90,-120,-128,-125,104,87,99,-126,39,12,95,121,122,-4,-99,-63,-103,63,48,-10,21,-78,-101,-78,-41,47,79,105,114,-20,-116,-51,73,-55,-41,-74,-119,125,3,-94,-57,44,127,24,99,-36,87,85,58,19,-73,-32,-76,-104,102,87,113,-112,41,8,45,74,-76,-54,-17,-64,103,3,97,-18}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{-48,-24,-57,-93,-116,-20,-71,108,90,49,3,-91,-25,-84,-117,111,7,31,-66,-37,58,91,124,70,-8,-112,-55,-107,51,52,-14,17,-74,-128,-82,-54,11,75,108,124,-24,-128,-51,-123,34,11,34,70,-117,63,-34,-5,-13,123,28,119,24,-79,-120,-75,-46,26,82,119,88,-17,-119,-64,-116,45,53,-23,-64,-25,-128,-22,-124,36,37,33,70,81,-2,-101,-12,91,-85,-119,-24,-57,38,28,116,-109,52,23,48,73,-79,-51,-22,-39,106,14,79,-57,-26,-125,-47,-125,36,31,32,121,70,-3,-101,-42,-102,63,39,55,80,-69,-44,-11,-52,113,22,127,-50,-19,-118,-50,-118,47,24,39,65,-120,-60,-27,-61,97,6,1,62,91,-84,27,-70,-33,32,87,112,75,-12,-107,-30,-111,55,34,46,75,-95,11,-86,-49,29,71,96,85,-28,-123,-16,-127,39,24,94,123,123,59,17,104,72,-89,-122,-27,-44,-13,-108,-60,-112,40,49,45,75,-116,-54,-17,-64,-89,70,99,119,35,-62,-25,-52,-97,57,54,60,93,-86,-39,-1,-6,118,19,117,19,-75,-74,-80,-55,62,-115,44,77,-97,-55,-17,-8,102,2,67,3,-92,-119,96,116,75,-83,-116,-5,26,-65,-110,-73,-48,43,84,117,94,-15,-105,-56,-114,43,4,-22,-32}, 48) +
                com.pp.gossiphub.Guard.d(new byte[]{98,6,106,-15,-34,58,125,18,90,-40,-51,-93,-103,53,100,63,19,-24,-105,-17,14,-85,-74,-85,-52,55,72,97,76,-27,-126,-15,-126,38,39,-97,-10,29,-70,-125,-70,-33,52,87,113,116,-12,-107,-50,81,-47,-26,-18,-94,66,11,-86,-49,49,71,96,87,-28,-124,-59,72,-96,127,24,72,28,-67,-124,-71,-34,47,86,114,121,-13,-108,-50,-112,41,0,45,74,-75,-54,-17,-40,103,1,66,4,-91,-110,97,-128,-39,27,93,122,75,-6,-98,-43,-105,48,20,52,85,-84,-47,-10,-33,-82,77,106,77,-22,-114,-49,-121,32,51,36,68,-123,1,-96,-7,-5,125,26,68,26,-66,-77,119,-106,51,50,51,84,-106,-48,-23,-15,109,11,76,10,-81,-122,103,-122,35,8,35,68,-65,-64,-103,-10,-99,58,5,58,95,-76,-41,-15,-14,-76,83,116,98,48,-49,-24,-43,108,13,116,9,-82,-105,-90,-62,9,67,100,76,32,-1,-104,-56,-100,61,10,57,94,-69,-42,-14,-13,-78}, 130),
                com.pp.gossiphub.Guard.d(new byte[]{-2,-64,45,120,42,26,-87,-113,-117,-121,112,74,32,10,-95,-25,-48,-83,-114,117,75,122,49,-7,-59,-76,-102,102,19,121,81,-33,-33,-85,-125,44,123,43,7,-19,-53,-31,-59,112,76,98,18,-24,-16,-55,-3,-120,115,95,121,23,-31,-45,-89,-104,114,75,127,122}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{97,92,-79,-1,-65,-117,99,12,41,31,-21,-54,-85,-125,37,9,125,66,-90,-13,-58,-80,-98,60,122,54,21,-65,-105,-5,-53,52,67,59,18,-5,-113,-117,-125,105,89,45,16,-88,-120,-26,-90,107,74,44,18,-96,-80,-98,-114,-103,105,76,60,88,-44,-39,-68,-102,51,29,113,55,-22,-61,-66,-52,38,20,105,41,-9,-42,-87,-99,35,77,51,64,51,-15,-34,-73,-37,76,88,52,2,-13,-101,-34}, 83) +
                com.pp.gossiphub.Guard.d(new byte[]{-4,-64,45,11,24,15,-5,-34,-94,-58,70,75,42,12,-90,-128,-35,-79,-110,111,79,41,89,-3,-63,-77,-121,109,19,49,4,-29,-37,-95,-128,105,89,106,6,-6,-61,-93,-105,36,83,35,24,-17,-22,-54,-3,-44,126,20,62,86,-73,-99,-28,-60,35,2,97,95,-36,-53,-65,-102,110,3,105,78,-89,-60,-86,-117,112,86,50,64,29,-15,-36,-82,-97,58,90,55,30,-8,-107,-80,-127,125,65,35,79,-6,-62,-20,-64,63,25,120,70,-116}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{84,81,-66,-23,-67,-117,58,30,25,62,-74,-12,-95,-121,125,17,0,3,-17,-44,-21,-53,34,93,61,21,-24,-42,-28,-124,112,68,37,49,94,-36,-11,-5,-75,87,17,119,2,-6,-108,-80,-128,112,86,59,78,-85,-116,-72,-113,123,94,34,70,-26,-47,-80,-106,110,77,90,44,93,-13,-55,-66,-100,106,68,118,20,-31,-57,-67,-100,113,91,39,14,-19,-57,-90,-112,41}, 96)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{123,62,71,-42,87,85,48,25}, 153));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-38,98,6,75,63,88,-77}, 37), com.pp.gossiphub.Guard.d(new byte[]{-56,-16,-45,-72}, 128)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,82,4,-92,-91,-95,-58,-47,126,27,100}, 135), com.pp.gossiphub.Guard.d(new byte[]{-55,-52,-95,-114,121}, 142)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,47,86,114,115,-13,-108,-50,-112,41,17,45,74,-119,-54,-17,-48}, 89), com.pp.gossiphub.Guard.d(new byte[]{18,5,11,-22,-44,-78,-100,105}, 65)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{93,48}, 63).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{58,10,-23,-25,-69,-105,123,83}, 91), com.pp.gossiphub.Guard.d(new byte[]{-36,-74}, 185)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{39,26,-7,-36,-72,-48,38,7,51,72,-24,-63,-20}, 79) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{24,26,-4,-38}, 84), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-42,-78,-104,125,93,13,5,-11,-61,-85,-118,126,74,39}, 183), com.pp.gossiphub.Guard.d(new byte[]{19,-18,-51,-88,-124,44,26,123,7,-68,-36,-75,-64,76,65,45,8,-31,-60,-89,-119,99,92,113,87}, 123));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{68,35,3,-28,-43,-68,-102,82,78,36,30}, 52))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{74,53,20,15,-19,-121,-13,-44,110,23,53,18,-71,-9,-72,-110,113,90,61,0,-32,-56,-75,-34,62}, 34);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{75,54,21,-16,-20,-124,-14,-45,111,20,52,29,-72}, 35) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-10,-92,-116,-102,121,79,61,22,-70,-8,-68,-102,127,91}, 162), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{50,17,-20,-58,-88,-120,84,77,40,5,-30,-43}, 81), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{71,80,45,14,-11,-53,-78,-104,106,85,57,7}, 32), com.pp.gossiphub.Guard.d(new byte[]{97,42,23,-16,-53,-79,-64,-73,127,79,62,20,-24}, 38), com.pp.gossiphub.Guard.d(new byte[]{75,40,11,-85,-55,-90,-112,102,69,88,63,16,-7,-56,-12,-98,119,68,37,28,-28,-37,-77,-125,114,64,60}, 40),
                    com.pp.gossiphub.Guard.d(new byte[]{124,43,31,-6,-50,-22,-86,103,78,40,69,-58,-52,-83,-110,116,63,-36,-35,-34,-69,-1,-73,-99,101,81,44,84,113,50,115,-48,76,65,36,2,-8,-118,43,104,-91,6,2,1,-18,-47,-31,2,127,-68,29,16,30,-20,-36,-76,-41,-12,-75,-10,83,-45,-8,-16,-82,123,89,35,75,-38,-59,-87,-98}, 47), com.pp.gossiphub.Guard.d(new byte[]{73,117,22,44}, 27), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-126,-23,-48,75,75,46,76,-71,-102,-5,-34}, 178)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{53,9,-26,-49,-90,-106,105,73,75}, 71), com.pp.gossiphub.Guard.d(new byte[]{-23,-75,-102,115,82,34,85,-36,-38,-90}, 187), com.pp.gossiphub.Guard.d(new byte[]{-88,-123,100,6,53,9,-26,-49,-90,-106,47,72,86,42}, 203),
                    com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-113,107,87,99,-128,1,2,-97,-116,-110,127,80,63,13,-21,-105,52,117,-74,19,1,5,-15,-56,-85,-51,78,82,58,8,-5,-44,-26,7,-124,-127,98,32,-11,-21,-47,-16,-70,114,72,60}, 168), com.pp.gossiphub.Guard.d(new byte[]{-27,-103,-70,64}, 183), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{98,70,-80,-21,-85,-114,44,25,122,91,-66}, 82)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-25,-53,-93,-114,115,124,76,40,21,-24,-33,-85}, 132), com.pp.gossiphub.Guard.d(new byte[]{-31,-87,-127,-112,109,29,31,9,-17,-48,-85,-110,100}, 162), com.pp.gossiphub.Guard.d(new byte[]{-58,-85,-114,44,115,33,38,57,-4,-47,-78,-108,126,22,20,30,-12,-37,-96,-79,99,69,38,29,-24,-34}, 165),
                    com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,33,-18,-55,-47,-83,-35,-2,-69,-8,89,-34,-62,-77,-103,52,127,61,18,-5,-113,44,109,-82,11,8,6,-25,-44,-78,-59,-26,-93,-32,65,-52,-6,-56,-72,-112,59,120,32,8,-10,-59,-90}, 199), com.pp.gossiphub.Guard.d(new byte[]{21,41,-54,-16}, 71), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{65,-89,-113,-118,-120,111,11,120,89,-70,-111}, 113)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{74,58,30,-10,-47,-85,-114,107,79,37,45}, 41), com.pp.gossiphub.Guard.d(new byte[]{1,19,-7,-17,-54,-78,-36,86,83,55,29,-27,-106,-127,-115,112,93,62,30}, 66), com.pp.gossiphub.Guard.d(new byte[]{86,59,30,-68,-36,-87,-100,122,72,62,18,-2,-56,-81,-55,101,87,61,19,-10,-50,-83,-74,-112,120,78}, 53),
                    com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-112,108,2,2,15,22,-16,-50,-4,25,-102,-101,120,48,-13,-40,-89,-45,-16,-79,-14,79,-35,-40,-66,-116,111,9,-86,-25,36,-123,-120,-122,116,68,44,127,60,-28,-52,-70,-119,106}, 166), com.pp.gossiphub.Guard.d(new byte[]{-18,-108,-75,77}, 188), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-26,-62,52,119,55,18,-80,-99,-2,-33,58}, 214)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{98,88,62,5,-17,-64}, 18), com.pp.gossiphub.Guard.d(new byte[]{-14,-88,-114,-33,84,92,49}, 162), com.pp.gossiphub.Guard.d(new byte[]{27,-8,-37,-5,-124,122,92,127,26,-18,-61}, 120),
                    com.pp.gossiphub.Guard.d(new byte[]{-12,-95,-121,125,17,19,0,-25,-61,-65,-53,-24,-87,-22,71,-60,-54,-85,-112,118,68,50,44,94,127,60,121,-38,74,76,54,17,-16,-108,-111,-117,97,81,60,29,-83,78,75,72,41,105,50,18,-22,-119,-105,-125,113}, 181), com.pp.gossiphub.Guard.d(new byte[]{98,0,33,-39}, 48), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-12,-38,34,101,37,60,94,-81,-116,-23,-52}, 196)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{47,24,-24,-49,-88,-120,97,75,52,12}, 75), com.pp.gossiphub.Guard.d(new byte[]{-28,-51,-65,-102,115,85,122,61,-9,-64,-72}, 160), com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-62,-91,-114,103,15,36,45,31,-6,-45,-75,-98,118,79,57}, 41),
                    com.pp.gossiphub.Guard.d(new byte[]{13,2,-27,-59,-71,-55,-22,-89,-28,69,-61,-58,-81,-110,32,-3,-66,-1,92,-56,-50,-72,-107,126,88,52,84,113,50,115,-48,92,90,44,11,-18,-118,-117,-111,119,71,54,23,-93,64,65,66,-33,95,72,40,20,-73,-19,-71,-121}, 78), com.pp.gossiphub.Guard.d(new byte[]{-105,-85,76,118}, 197), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{19,123,65,-60,-6,-35,-3,-50,43,8,111}, 35)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{52,3,-9,-59,-41,-79,-111,120}, 67), com.pp.gossiphub.Guard.d(new byte[]{39,-18,-40,-88,-124,100,70,45,82,-53,-57,-74,-112,35,113,53,1,17,-6}, 112), com.pp.gossiphub.Guard.d(new byte[]{1,-18,-51,-111,-65,-109,120,21,59,0,-11,-103,-95,-103,103}, 98),
                    com.pp.gossiphub.Guard.d(new byte[]{-5,-72,-97,123,71,115,-112,17,18,-17,-87,104,65,56,74,107,40,101,-58,64,74,38,16,-26,-39,-97,60,125,-66,27,13,24,-18,-46,-10,-73,109,67,51,2,-29,-113,44,109,-82,11,11,28,-4,-56,-21,-79,101,83}, 184), com.pp.gossiphub.Guard.d(new byte[]{113,13,46,-44}, 35), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-15,-39,-33,90,88,63,91,-88,-119,-22,-63}, 193)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-86,-102,102,92,60,5,-22,-49}, 201), com.pp.gossiphub.Guard.d(new byte[]{116,36,20,-18,-54,-14,-80,121,66}, 55), com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,54,17,-30,-53,-29,-113,121,75,51,17,-87,-57,-84,-119}, 213),
                    com.pp.gossiphub.Guard.d(new byte[]{35,16,-9,-45,-81,-37,-8,-71,-6,87,-41,-40,-71,-100,50,115,63,0,-3,-39,-20,9,-118,-117,104,32,-29,-56,-73,-61,-32,-95,-30,127,45,-23,-35,-68,-97,57,122,46,6,-12,-57,-96,-46,-13,-80,-19,78,-52,-39,-65,-123,36,124,38,22}, 96), com.pp.gossiphub.Guard.d(new byte[]{45,-47,-14,-120}, 127), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{89,-79,-121,-126,-128,103,3,112,81,-78,-87}, 105)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{33,14,-19,-79,-45,-72,-114,124,95,62,25,-6,-45,-90,-38,116,93,34,3,-26,-34,-91,-115,121,72,38,26}, 66);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{28,-30,-49,-96,-113,125,64,46,18}, 110).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-46,-65,-126,32,95,35,8,-31,-52,-68,-55,110,76,48}, 177);
        if (com.pp.gossiphub.Guard.d(new byte[]{-22,-64,-90,-119,118,71,49,23,-24,-45,-38,-84}, 137).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-97,-115,114,109,40,5,-18,-56,-94,-54,64,74,32,15,12,-35,-49,-87,-110,105,92,42}, 81);
        if (com.pp.gossiphub.Guard.d(new byte[]{-24,-40,-80,-104,115,73,40,13,-19,-57,-77}, 139).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,67,52,31,-1,-49,-69,-111,115,71,34,74,-32,-48,-72,-112,-117,113,80,53,21,-1,-53}, 178);
        if (com.pp.gossiphub.Guard.d(new byte[]{-59,-67,-99,120,80,61}, 181).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,87,47,11,-86,-55,-93,-116}, 171);
        if (com.pp.gossiphub.Guard.d(new byte[]{48,1,-13,-42,-65,-127,106,66,59,5}, 84).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-62,-91,-114,103,15,36,45,31,-6,-45,-75,-98,118,79,57}, 41);
        if (com.pp.gossiphub.Guard.d(new byte[]{0,-9,-61,-79,-101,125,93,52}, 119).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-83,-15,-97,115,88,117,27,-32,-43,-7,-127,121,71}, 130);
        if (com.pp.gossiphub.Guard.d(new byte[]{126,78,58,0,-32,-39,-66,-101}, 29).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-45,-78,-97,116,30,44,28,-20,-42,-78,-60,104,65,42}, 56);
        if (com.pp.gossiphub.Guard.d(new byte[]{-4,-43,-86,-117,126,70,61,21,-31,-48,-66,-126}, 155).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{112,93,60,94,-30,-53,-65,-117,110,77,40,5,-30,-43,-21,-125,108,81,50,9,15,-10,-36,-82,-103,117,75}, 19);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-95,-118,119,80,43,17,-24,-2,-52,-65,-109,105}, 198).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{65,61,18,-5,-54,-70,-123,101,95}, 51).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{57,17,-7,-40,-91,-106,102,70,59,2,-11,-35}, 90).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{-87,-101,113,87,50,10,-23,-54,-84,-124,114}, 202).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{-88,-98,120,95,53,30}, 216).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{127,72,56,31,-8,-40,-79,-101,100,92}, 27).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-55,-68,-118,126,82,54,20,-13}, 190).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{75,53,7,-1,-35,-94,-117,108}, 40).equals(k)) return 7;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-8,-44}, 145))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-109}, 216), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-11,-63,-81,-113,96,78,46}, 144), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-95}, 166), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-31,-45,-86,-128}, 105), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{64,46,13,-26,-51,-84,-113,86,70,38,11,-32}, 48), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{65,49,12,-27,-52,-85,-114}, 49), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{44,11,-1,-56,-78,-114,117,93}, 95), com.pp.gossiphub.Guard.d(new byte[]{-11,-72,-110,53,118,60,29,-30,-60,-17,12,-115,-114,107,43,-4,-36,-88,-58,85,72,34,27}, 184)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-84,-101,116,121,40,11,-25,-57}, 108), com.pp.gossiphub.Guard.d(new byte[]{-33,-29,-124,-66}, 141)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-50,-96,-109,-117,65,72,44,31,-5,-51,-67,-109}, 162), com.pp.gossiphub.Guard.d(new byte[]{29,123,75,-50,-52,-85,-57,52,21,118,85}, 45)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{23,-16,-42,-120,-128,112,70,32,27,-2,-34,-112,-115,98,72,46}, 122), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-55,-86,-98,117,92,58,20}, 185));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-9,-123,-114,-123,124,74}, 147), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-92,-24,-95,127,88,47}, 192), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-91,-45,-49,65,72,47,31}, 193), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{125,11,103,41,-9,-48,-89}, 25), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{23,-13,-33,-67,-88,99,70,48}, 123), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{35,7,-21,-55,-108,-120,109,92}, 79), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-118,-32,-33,106}, 175), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{121,83,59,28,-6,-13,-94,-127,97,90,43,30,-8,-123,-90,-122,107,70,42}, 24);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{10,-23,-54,-105,-126,107,68,45,15}, 107), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,120,95,48,25,-60,-42,-80,-101,114,88,38,17,-32,-19,-69,-125,96,64}, 163), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-84,-98,96,80}, 154), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{114,78,37,29,-31,-41,-94,-81,110,90}, 23), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-31,-110,55,37,47,72,-84}, 21), com.pp.gossiphub.Guard.d(new byte[]{-28,-88,-123,110,65,39}, 168));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-24,-103,62,9,54,83,-109,-45,-12,-38,112,9,81,13,-86,-107,-86,-49,15,71,96,75}, 28), com.pp.gossiphub.Guard.d(new byte[]{-28,-82,-128,96,80,42,15,-28}, 168));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-125,28,12,-98}, 97) + d + com.pp.gossiphub.Guard.d(new byte[]{49,-48,-23,-56,109,10,116,10,-81,-128,103,-122,35,8,35,68,-65,-64,-103,-53,-99,58,4}, 17), com.pp.gossiphub.Guard.d(new byte[]{48,109,-125,15}, 210) + d + com.pp.gossiphub.Guard.d(new byte[]{-88,-53}, 204) + h + com.pp.gossiphub.Guard.d(new byte[]{-40,-17,-126,104,74,63}, 176));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-30,14,-100}, 95) + h + com.pp.gossiphub.Guard.d(new byte[]{-18,13,-86,-77,-86,-49,32,71,97,104,-28,-123,-35,-127,38,33,-98,61,90,-73,-38,-1,-58,119,16,64,20,-75,-115}, 206), com.pp.gossiphub.Guard.d(new byte[]{58,107,-123,21}, 216) + h + com.pp.gossiphub.Guard.d(new byte[]{65,104,11,-29,-61,-80}, 41));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,62,42,78,-113,-57,-32,-51,100,5,124,-50,-32,-71,-69,-67,-37,22,90,127,87,-9,-112,-21,-108,53,39,49,87,-126,-50,-21,-13,107,12,118,8,-95,-117,101,-124,37,10,33,71,120,-2,-101,-37}, 109), com.pp.gossiphub.Guard.d(new byte[]{62,-32,-38,-19,-83,104,94,32,30,-30}, 112));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-42,99,4,127,0,89,-103,-35,-6,-48,122,31,71,23,-80,-117,-76,-43,21,81,118,65,46,5,-84,-51,36,73,111,96,-26,-126,-37,-125,36,31,32,121,88,61,-36,-3,-52,121,31,80,22,-77,-125,115,-110,55,24,47,73,-118,-52,-19,-19,-96}, 38), com.pp.gossiphub.Guard.d(new byte[]{-25,-93,-113,109,83,47,8,-31,-125,-22,-81,101,105,91,47,92,-34,-62,-87,-111,101,83,38,93}, 171));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-56,-81,-54,68,101,10,70,-4,-35,-70,-101,45,0,87,54,71,-15,-42,-6,-104}, 172), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-82,-123}, 142) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{14,-83,-54,45,74,111,87,-25,-128,-19,68}, 46) + h + com.pp.gossiphub.Guard.d(new byte[]{19,-78,-41,8,79,104,69,-20,-116,-57,-119,46,56,38,67,-70,3,-94,-57,44,127,24,99,28,-67,-81,-71,-34,40}, 51), d + com.pp.gossiphub.Guard.d(new byte[]{22,-79}, 114) + h + com.pp.gossiphub.Guard.d(new byte[]{-95,-56,107,67,35,16}, 201))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{81,112,9,86,13,-86,-125,-86,-50,5,71,96,122,-28,-123,-4,65,96,57,18,61,90,-91,-38,-1,-19,119,16,106}, 113), h + com.pp.gossiphub.Guard.d(new byte[]{13,-92,-49,-89,-121,116}, 101))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-81,-76,111,68,41,14,-22}, 142))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{0,-29,-4,-31,-88,-107,127}, 97))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-69,-88,120,84,57,22}, 154))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-128,108,120,50,10,-17,-58,-84}, 109))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{44,15,-24,-11,-69,-115,97,84,32,23,-21,-3,-75,-113,-108,123,83}, 77))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-104,100,65,44,6,-40,-61,-67,-108}, 112))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-82,-115,110,115,44,11,-28,-51,-104,-118,108,71,38,12,-14,-59,-52,-127,-105,111,84,52}, 207))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,107,120,39,9,-24,-52,-75,-66,114,122,77,56,8}, 202))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-53,-78,-105,121}, 60))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-88,-118,97,68,46,44,27,-62,-41,-66,-125}, 196))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-79,-125,119,77,37,11,-28,-60,-32,-65,-119}, 199))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{3,41,-33,-11,-116,-70,85}, 77).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-16,-124,-79,79,118,30,38,62,-41,-15}, 166).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-117,-78,85,106,18,50,-37,-3}, 216).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,29,36,68,-123,-63,-26,-23,-98,59,20,-5,26,-65,-118,-73,-48,0,84,117,83,62,-48,-23,-31,109,10,94,10,-82,-91,-89,-64,61,68,101,72,-31,-122,-127,-66,-38,3,91,124,71,-8,-111,-26,-107,51,62,50,87,-79}, 103), com.pp.gossiphub.Guard.d(new byte[]{-123,-112,103,64,59,30,-2,-113,-94,-126,111,64,47,13,-88,-56,-76,-59,97,91,50,8,-14,-6,-38}, 214)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-81,-118,105,65,45,3,-39,-62,-91,-114,103,82}, 204), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,9,58,95,-90,-41,-16,-14,116,21,106,17,-73,-88,-82,-53,36,75,109,100,-24,-127,-2,69,100,5,68,1,-90,-75,-34,-5,-35,123,29,94,24,-79,-87,117,-108,53,11,49,87,-112,-50,-22,-21,107,12,82,8,-96,-95,127,68,99,4,78,0,89,-103,29,-68,-35,13,89,127,112,-10,-109,-6,83,114,23,95,15,-88,-69,-84,-51,34,-119,40,65,-76,-59,-30,-10,98,7,97}, 125), com.pp.gossiphub.Guard.d(new byte[]{87,83,58,29,-7,-59,-80,-44,102,66,53,17,-5,-53,-87,-42,43,94,33,1,-12,-122,-94,-123,110,71,97,9,12,-66,-47,-77,-104,113,92,60}, 27))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,31,88,113,92,-11,-110,-14,-110,54,55,47,72,-110,12,-85,-52,26,-120,39,64,-112,-60,-28,-17,97,6,16,62,91,-94,-37,-4,-26,120,17,104,21,-78,-127,-78,-41,7,-113,46,75,-106,-53,-19,-18,104,1,83,-59,-28,-123,-5,-127,38,5,94,122,113,-5,-100,-62,-104,48,49,-5,-38,61}, 91), com.pp.gossiphub.Guard.d(new byte[]{-44,-34,-80,-105,120,91,63,23,-81,-37,-67,-120,106,94,44,27,-89,-128,-27,-121,98,86,32,12,16,-7,-109,-14,-43}, 151)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-21,-57,-79,-127,112,86,30,22,26,-20,-50,-75,-108,116,102,59,24,-14,-48}, 135), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-93,-107,101,108,74,2,10,-2,-56,-86,-111,120,88,10,26,-14,-33,-76}, 163), com.pp.gossiphub.Guard.d(new byte[]{10,116,73}, 59));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{87,48,22,-56,-60,-80,-123,102,91,35,21,-21,-15,-69,-119,121,89,32,7,-23,-7,-90,-117,103,71}, 58), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-71,-107,103,87,34,4,-48,-52,-72,-123,103,78,22,1,-29}, 213), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{70,46,23,17,-14,-46,-67,-97,69,76,42,27}, 34), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{92,40,0,-18,-53,-70,-115,88,72,42,16,-26,-47}, 46), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{75,50,63,25,-15,-49,-65,-98,69,76,40,19,-9,-63,-79}, 34), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,40,1,-23,-46,-96,-118,98,76,34,5,32,-13,-46,-72,-98}, 42), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{83,60,21,-11,-50,-68,-106,118,88,54,17,-52,-33,-76,-125,124,79,42,9}, 62), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{119,81,57,26,-4,-18,-92,-118,98,72,43,25,-21,-60}, 22), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{73,35,11,-20,-54,-100,-106,100,76,90,57,15,-3,-42}, 40), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,17,40,65,-72,-59,-30,-45,98,6,77,63,88,-80,-36,-3,-60,121,30,103,-42,-11,-110,-7,-110,55,14,47,72,-98,-52,-20,-11,105,14,121,-58,-27,-126,-20,-126,39,30,95,121,98,-4,-99,-14,-103,62,8}, 107), com.pp.gossiphub.Guard.d(new byte[]{59,-29,-51,-87,-122,108,8,51,9,-91,-42,-90,-125,98,72,31,45,24,-18,-51,-65,-117}, 110))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-73,-114,99,72,63}, 208));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-70,-112,114,82,10,19,-14,-33,-76,-125}, 155), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{0,-16,-17,-31,-88,-116,127,91,45,29}, 97));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,84,2,-90,-89,-33,-8,-45,-68,91,124,106,56,-41,-16,-57,116,21,108,17,-74,-88,-82,-53,52,75,109,110,-24,-127,-18,-123,35,46,34,71,-72,63,-34,-5,-6,123,28,115,24,-79,-105,-75,-45,20,82,119,111,47,-50,-21,-44,107,12,103,8,-96,-85,-91,-62,41,66,103,72,31,-71,-80,-68,-35,50,-104}, 133), com.pp.gossiphub.Guard.d(new byte[]{-101,-106,98,84,56,28,-11,-111,-10,-49,98,68,47,14,-28,-38,-83,-57,117,92,42,0,-25,-59,-31}, 216))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,57,64,25,97,29,-70,-94,-70,-34,21,87,112,96,52,-45,-12,-35,112,8,67,13,-86,-124,-86,-49,56,71,97,104,-28,-123,-25,65,96,57,7,61,91,-124,-38,-2,-1,119,16,78,20,-76,-75}, 67), com.pp.gossiphub.Guard.d(new byte[]{-3,-76,-126,104,10,47,9,-18,-54,-96,-128}, 174))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-87,-126,127,88,35,25,-32,-58,-76,-121,107,81}, 206).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-53,-96,-119,100,84,87,55,9}, 133).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-125,110,83,92,44,8,-11,-56,-65,-117}, 164).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{78,62,18,-6,-35,-89,-118,111,75,33,17}, 45).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{11,-13,-41,-78,-106,123}, 123).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{4,13,-1,-38,-77,-107,126,86,47,25}, 96).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-86,-100,108,64,40,10,-31}, 172).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{60,12,-4,-58,-94,-101,112,85}, 95).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,123,8,-95,-104,-91,-62,4,66,103,76,31,-71,-80,-68,-35,42,89,127,112,-10,-109,-28,-109,52,14,-16,13,-114,-113,108,-117,44,3,40,64,-117,-59,-30,-47,98,6,71,-1,30,-69,-116,-69,-35,30,88,113,87,-11,-110,-20}, 139), com.pp.gossiphub.Guard.d(new byte[]{-40,-6,-112,-93,81,125,23,77,110,43,104,-55,90,98,7,33,-35,-125,-106,-82,32,79,114,28,37}, 148))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{-120,-86,74,14,16,46,-49,-53}, 198).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-47,-15,-109,-47,73,117,22,44}, 159) : com.pp.gossiphub.Guard.d(new byte[]{126,4,37,-35}, 44));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,1,42,78,-123,-57,-32,-41,100,4,79,1,-90,-80,-34,-5,-62,123,28,113,-62,55}, 109), com.pp.gossiphub.Guard.d(new byte[]{-22,-71,-123,100,8}, 172)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{6,106,68,99,5,114}, 38) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,90,27,-68,-109,-72,-47,55,85,115,116,-14,-105,-49,85,-82}, 158), com.pp.gossiphub.Guard.d(new byte[]{97,35,22,-16,-60,-86,-118,55,12}, 52)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,116,-16,-120,-61,-115,42,4,42,79,-74,-57,-32,-16,100,4,79,1,-90,-128,-34,-5,-61,123,28,116,-40,55,-44,-43,-42,-77,-110}, 179), com.pp.gossiphub.Guard.d(new byte[]{103,38,16,-22,-44,-92,-64,-33,-4,-67,-2,91,-70}, 38)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,17,34,71,-107,-1,-104,-4,92,-69,88,89,90,55,22,-75,-46,35,82,119,79,-17,-120,-20,-116,45,21,41,78,-87,6,-91,-62,41,66,102,109,31,-72,-115,-68,-36,5,89,127,124,-10,-109,-56,-109,52,25}, 101), com.pp.gossiphub.Guard.d(new byte[]{29,31,-20,-59,-88,-120,43,10,-85,-24,37,-122,-27,-74,102,70,36,5,18,-66,-17,-71,-118,111,80,42,18,-14}, 81)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,105,16,-88,-87,-83,-54,35,74,110,101,-25,-128,-3,94,-93}, 124), com.pp.gossiphub.Guard.d(new byte[]{-19,-87,-68,-101,115,79,62,64,-71}, 161)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-103,-8,21,-106,-105,116,83}, 185) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,103,-32,-71,-106,-67,-38,41,90,127,109,-9,-112,-12,84,-77,80,81,82,47,14}, 163), com.pp.gossiphub.Guard.d(new byte[]{0,25,-29,-55,-81,-54,41,-54,-57,-60,-91,-124}, 79)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,80,-31,-122,-86,-66,-37,61,-101,-6,27,-104,-107,118,85,116,21,120,17,-73,-94,-82,-53,62,75,109,100,-24,-127,-23,-123,34,29,34,71,-88,63,-34,-5,-38,123,29,94,24,-79,-96,-75,-45,18,82,119,88}, 164), com.pp.gossiphub.Guard.d(new byte[]{19,17,-2,-41,-66,-98,57,24,-75,-10,55,-108,-13,-92,120,85,56,78,-35,-64,-86,-124,122}, 95)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,28,89,126,93,-10,-109,-11,-109,53,54,48,73,-111,13,-82,-21,48}, 92), com.pp.gossiphub.Guard.d(new byte[]{-21,-83,-104,122,78,60,88,117,54,111}, 190)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-62,103,1,72,4,-91,-112,-95,-57,-8,-66,95,92,65}, 42), com.pp.gossiphub.Guard.d(new byte[]{-16,-70,-113,119,91,63,86,119,52,105}, 188)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-63,-109,52,14,48,73,-90,-51,-21,-22,106,15,96,-57,-28,-91,-2}, 22), com.pp.gossiphub.Guard.d(new byte[]{-121,-111,122,2,15,15,8,-66,95,92,65}, 197)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-93,-50,-21,-45,107,12,113,8,-96,-85,-91,-62,39,66,103,94,31,-72,-115,-68,-35,37,89,126,83,54,-41,-44,-55}, 209), com.pp.gossiphub.Guard.d(new byte[]{-16,-74,-122,112,89,35,29,-83,78,75,80}, 180)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-88,-126,113,85,31,56,31,-16,-39,-124,-109,125}, 196), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{113,93,40,14,-58,-33,-74,-101,112,107,58,22}, 29), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-121,-96,93,112,25,81,-61,-5,-113,-65,88}, 214))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-31,-115,-72,94,9,29,52,-61,-31}, 173));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{96,38,30,-30,-54,-18,-59}, 51) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,-90,-34,81,85,57,8,-8,-54,-82,-42,61}, 192) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-36,-103,62,29,54,83,-68,-45,-12,-49,112,9,126,-51,-20,-115,-52,-119,46,15,38,67,-74,-61,-28,-12,-96,127,24,72,28,-67,-118,-71,-34,41,-106,53,82,-124,-46,-10,-9,111,8,99,12,-83,-110,-87,-50,41,70,98,102,-29,-124,-8,64,87}, 28) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-75,-101,56,121,-116,23,-74,-45,62,83,117,124,-16,-119,-4,-115,43,44,-22,9,-82,-117,-90,-61,58,-125,34,71,-72,-1,-103,-38,-100,61,37,57,94,-88,-42,-13,-10,115,20,105,-48,-17,-120,-37,-116,44,43,41,78,-75,-58,-30,-27,99,4,105}, 156),
                         com.pp.gossiphub.Guard.d(new byte[]{46,-44,-11,-105,-76,93,112,16,83,-43,-16,-99,-86,93,13,100}, 123) + libCount + com.pp.gossiphub.Guard.d(new byte[]{1,103,-124,5,6,-29,-74,64,112,31,18,60,-55,-11,-103,-79,56,120,4,85,-41,-14,-128,-75}, 40))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,52,75,108,69,40,-57,-32,-14,100,4,69,1,-90,-79,-34,-5,-60,-69,90,127,107,55,-42,-13,-34,115,21,92,16,-87,-100,-83,-53,6,74,111,71,-25,-128,-5,-124,37,10,33,70,71,-2,-101,-14,-101,61,59,56,81,-81,21,124}, 78) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-105,-71,88,19,1,37,-33,-3,-117,-85,94,100,4,61,-88,-32,-121,-88,65,112,98,73}, 214) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-125,-23,10,-121,-124,101,52,-49,-29,-113,-77,-33,56,29,26,62,-37,-19,-115,-91,83,102}, 170)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{43,10,-21,-8,-95,-124,105,70,29,13,-23,-4,-37,-77,-113,126,73,6,18,-28,-39,-69}, 74), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,38,83,116,79,-16,-119,-55,-115,42,7,42,78,-123,-57,-32,-43,100,4,69,1,-90,-81,-34,-5,-61,123,28,125,24,-80,-79,117,-108,53,61,49,86,-120,14,-83,-54,28,74,110,111,-25,-128,-21,68,99,4,105,0,88,-103,-35,-6,-4}, 86), com.pp.gossiphub.Guard.d(new byte[]{-31,-95,-51,65,74,62,10,-32,-121,-81,-117,36,110,59,65,-52,-10,-36,-81,-99,105,67}, 175))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,117,31,-71,-74,-68,-35,50,89,127,124,54,-43,-14,-11,114,23,120,15,-88,-97,-84,-51,31,-119,40,65,-109,-59,-30,-45,98,7,126,-1,30,-69,-85,-69,-35,30,88,113,88,53,-44,-11,-40,113,22,113,14,-85,-65,-85,-51,22,72,97,88,37,-60,-27,-51,97,6,1,62,90,-125,-37,-4,-47,120,17,105}, 162), com.pp.gossiphub.Guard.d(new byte[]{11,11,-93,-9,-81,-116,-112,125,86,57,31,-70,-2,-71,-102,115,70,116,42,-9,-59}, 69)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,66,12,-83,-83,105,-120,33,14,37,66,-67,-62,-25,-50,-97,57,58,-4,27,-68,-84,-72,-48,29,85,114,91,-14,-106,-37,79,110,11,91,11,-83,-82,-88,-63,40,-123,36,69,-88,-63,-26,-31,-98,59,47,59,93,-122,-40,-15,-56,-75,84,117,93,-15,-106,-15,-114,42,51,43,76,-95,-56,-31,-39}, 143), com.pp.gossiphub.Guard.d(new byte[]{24,26,-76,-12,-77,-100,117,92,110,43,-29,-34,-92,-115}, 86)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{96,38,30,-30,-54,-18,13,-86,-114,-86,-50,15,71,96,112,-28,-124,-59,65,96,57,41,61,91,-100,-38,-1,-42,-73,86,115,82,-13,-107,-42,-112,41,56,45,75,-118,-54,-17,-64,-89,70,99,97,-29,-124,-28,-128,-39,50,93,122,69,58,-39,-2,-50,118,18,83,19,-76,-112,-80,-55,48,77,106,91,-22,-114,-49,-121,32,21,-28,3,-92,-109,-96,-7,-64,125,26,92,26,-65,-128,-73,-47,18,84,117,90,-15,-105,-62,-114,43,20,-21,10,-81,-124,-89,-64,59,68,101,125,-31,-122,-105,126,-99,58,30,58,94,-97,-41,-16,-32,116,20,85,-47,-16,-119,-37,-115,43,32,42,79,-87,7,-90,-61,52,67,100,94,-32,-71,-97,-67,-38,36,90,127,86,55,-42,-13,-31,115,20,97,16,-88,-81,-83,-54,35,74,108,76}, 51), com.pp.gossiphub.Guard.d(new byte[]{-110,-99,97,90,63,14,-86,-6,-68,-120,116,64,100,12,-16,-127,-76,-66,-114,61,72,51,31,-71,-13,-78,-113,53,86,38,6,-27,-33,-95,-50,100,66,107,2,-20,-55,-93,-125,119,4,55,13,-95,-46,-38,-70,-104,121,86,122,24,-72,-37,-65,-106,113,93,33,20,-66}, 208))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,10,78,107,68,-21,-115,-60,-120,33,9,-27,4,-91,-118,-95,-58,-63,126,27,114,-37,-6,-97,-2,-105,48,10,52,84,-115,-47,-9,-24,-82,77,106,83,-22,-113,-10,-121,32,21,36,68,-113,-63,-26,-59,94,125,26,78,26,-65,-120,-73,-47,18,-108,51,84,-73,-48,-24,-23,109,10,93,10,-82,-87,-89,-64,45,-124,35,68,-124,-64,-103,-5,-99,58,23,58,95,-90,23,-74,-45,44,83,116,79,-16,-119,-2,-115,43,38,42,79,-110,7,-90,-61,17,67,101,108,-32,-71,-116,-67,-38,36,90,126,103,-9,-112,-21,-108,53,2,-15,16,-87,-69,-83,-54,59,74,110,105,-25,-128,-19,-124,38,6}, 81), com.pp.gossiphub.Guard.d(new byte[]{-49,-56,-96,-40,118,88,58,0,-5,-41,-93,-48,124,75,44,30,-24,-62,-23,-125,98,95,50,11,-15,-58,-31,-113,-115,62,94,48,30,-5,-53,-8,-114,121,64,38,83,-31,-44,-79,-99,109,69,108,13,-29,-59,-68,-126,116,11}, 155)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,1,56,81,-88,-43,-14,-61,114,22,93,15,-88,-73,108,-117,44,60,40,64,-117,-59,-30,-47,98,7,127,63,89,-126,-36,-3,-60,121,30,103,-42,-11,-110,-58,-110,55,0,47,73,-116,-52,-19,-62}, 123), com.pp.gossiphub.Guard.d(new byte[]{9,5,-19,-58,-76,-59,87,70,35,19,-29,-9}, 74)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-48,-84,-104,60,-37,-4,-33,120,16,81,21,-78,-91,-78,-42,17,79,104,69}, 129), com.pp.gossiphub.Guard.d(new byte[]{44,-1,-61,-68,-103,108,8,20,18,-22,-42,-90}, 110)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{4,122,67}, 53);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-128,-50,-21,-21,-85,74,111,127,-25,-127,-62,-124,37,12,33,71,120,-2,-101,-20,91,122,31,106,23,-80,-117,-76,-43,21,81,118,87,-18,-118,-53,-117,44,1,40,64,-117,-59,-30,-37,-94,65,102,89,30,-69,-108,-69,-36,43,88,113,99,53,-44,-11,-25,113,22,127,14,-85,-110,107,-118,47,0,39,65,-126,-60,-27,-27}, 209), com.pp.gossiphub.Guard.d(new byte[]{-55,-52,-95,-114,42,101,39,4,-19,-64,-96,-61,-32,-95,-30,127,61,-11,-45,-76,-119,124,24,54,86,-59,-40,-78,-100}, 142))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-8,84,115,20,119,16,-87,-111,-83,-54,35,-118,-31,-33,39,98,36,29,-16,-117}, 23), com.pp.gossiphub.Guard.d(new byte[]{120,78,-55,-51,-78,-103,41,120,43,7,-21}, 79))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,45,0,40,64,-96,5,-92,-59,36,65,102,96,30,-69,-108,123,82,-86,-120,-9,-78,116,77,32,91}, 107), com.pp.gossiphub.Guard.d(new byte[]{-7,-39,40,99,39,28,-9,-125,-110,-115,97,113}, 202))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-55,122,31,102,23,-80,-78,-76,-43,57,81,118,112,-18,-117,-14,-117,44,46,40,65,-88,5,108,47,-21,-57,-91,-85,-105,112,89,114}, 61), com.pp.gossiphub.Guard.d(new byte[]{54,-16,-34,-78,-126,124,89,54,82,-63,-36,-82,-128}, 122))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,25,85,114,101,-14,-105,-8,-113,40,18,-20,11,-84,-68,-88,-63,57,69,98,75,-30,-122,-63,-65,-40,53,-100,-13,-104,82,89,36,30,-75,-101,-13,-68,112,87,46,10,-83,-125,-21,-72,102,75,44,3,-15,-115}, 88), com.pp.gossiphub.Guard.d(new byte[]{-17,-71,-110,42,103,39,16,-90,71,68,65,34,104,46,44,10,-4,-46,-81,-38,88,77,35,25,-75,-1,-74,-117}, 173))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,63,57,95,-102,-42,-13,-37,115,20,111,16,-87,-113,-83,-54,37,74,111,87,-25,-128,-19,68,99,4,84,0,89,-74,-35,-5,-10,122,31,71,23,-80,-117,-76,-43,7,81,119,98,-18,-117,-45,75,-94,-23,-118,-117,103,70,47,14,-19,-49,-91,-90,-53,41,21}, 124), com.pp.gossiphub.Guard.d(new byte[]{18,31,-31,-38,-84,-113,127,10,8,12,-22,-49,-85,-60,43,98,3,12,30,-3,-42,-79,-108,116,92,33,66,-94,-100}, 81))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-66,-53,-20,-41,104,1,65,5,-94,-101,-94,-58,7,127,24,117,28,-68,-73,-71,-34,47,-106,53,82,-122,-46,-10,-16,-81,78,107,106,-21,-116,-46,-120,32,33,-6,-60,-29,-124,-50,-128,-39,8,93,122,83,-6,-97,-25,87,118,19,114,19,-76,-114,-80,-55,38}, 206), com.pp.gossiphub.Guard.d(new byte[]{-32,-84,-83,-101,124,88,34,90,-47,-39,-95,-109,53,127,54,11,-82,-112,-114,-115,121,69,61,11,-3,-51}, 161))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-13,-98,59,20,59,93,-108,-40,-15,-47,-75,84,117,103,-15,-106,-1,-114,42,45,43,76,-95}, 33), com.pp.gossiphub.Guard.d(new byte[]{98,44,48,13,-8}, 33)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{72,-89,-38,-27,-60}, 104) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-38,-76,-121,103,109,54,17,-30,-53,-110,-123,111}, 182), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{47,-49,-47,-109,-113,-77,84,110}, 97).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-2,-128,-96,32,126,4,37,-35}, 176) : com.pp.gossiphub.Guard.d(new byte[]{34,-64,-31,-103}, 112),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{-69,-121,100,77,32,16,-21,-53,-75}, 201).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-64,-66,-109,100,75,57,66,-29,-61,-67}, 54).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-24,-62,-88,-121,116,69,55,17,-22,-47,-92,-110}, 139).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-89,-57,90,70,63,34,-27,-50,-85,-113,103,49,125,53,29,-12,-55,-102,-118,98,95,38,17,-31}, 140).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-57,-79,-101,113,84,80,51,20,-14,-34,-88}, 164).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{13,-30,-63,-27,-121,112,91,51,3,-9,-35,-73,-125,102,14,92,44,4,-20,-49,-75,-108,113,89,51,7}, 110).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-41,-81,-117,110,66,47}, 167).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-121,39,88,46,8,-85,-50,-94,-113}, 172).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-68,-123,119,82,59,29,-10,-34,-89,-127}, 216).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,42,13,-26,-49,-25,-116,117,71,34,11,-19,-58,-82,-105,-111}, 209).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{-45,-94,-108,100,72,80,50,25}, 164).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-51,-91,-114,39,73,62,11,-85,-45,-81,-111}, 48).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-23,-37,-87,-99,127,68,45,14}, 138).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{116,89,56,90,-12,-45,-68,-107,33,77,63,13,-15,-45,-25,-119,110,75}, 23).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-24,108,13,85,9,-81,-84,102,-123,34,54,34,70,-97,-1,-103,-38,-100,61,18,57,94,-81,22,-75,-46,0,-110,49,86,-65,-50,-21,-7,107,13,78,8,-95,-71,106,-124,37,39,33,71,114,-2,-101,-13,-101,60,7,56,81,-72,-43,-13,-8,-78,81,118,104,-18,-117,-28,-117,44,53,40,64,-127,-59,-30,-10,98,6,77,63,88,-126}, 47), com.pp.gossiphub.Guard.d(new byte[]{55,-32,-64,-68,-46,82,95,38,0,-2,-116,-19,-54,91,71,36,13,-32,-48,-80,-62,46,0,126,51,16,-13,-101,-104,-106,119,68,34}, 118))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-18,-107,51,62,50,87,-66,-49,-24,-45,108,13,122,9,-81,-86,-90,-61,27,-125,34,71,-72,-1,-103,-48,-100,61,37,57,95,-112,-42,-13,-24,-77,-99,-15,16,-87,-100,-83,-53,12,74,111,69,-25,-127,-62,-124,37,16,-31,0,89,-78,-35,-6,-59,122,31,95,23,-80,-97,-76,-43,44,81,118,87,46,5,0,29,-92,-119,40,64,-95,8,-92,-60,42,65,103,116,30,-70,-102,114}, 24), com.pp.gossiphub.Guard.d(new byte[]{-25,-66,-109,99,68,111,61,-7,-51,-84,-113,41,7,103,42,-32,-46,-90,-114,33,98,70,46,28,-17,-56,-6,-47,84,65,120,85,-91,81,82,98,34,26,126,68}, 180))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,55,49,86,-112,-50,-22,-25,-90,74,111,67,-25,-128,-5,-124,36,61,33,70,65,-2,-101,-20,91,122,31,75,-41,-10,-109,-20,-109,53,60,48,73,-92,-51,-22,-44,106,15,105,-57,-26,-125,-47,-125,36,9,32,120,115,-3,-102,-60,-102,62,53,55,80,-91,-44,-12,-7,113,22,125,-50,37,127,42,12,-20,-121,-127,-121,118,80,108,54,-12,-46,-35,-79,-44}, 116), com.pp.gossiphub.Guard.d(new byte[]{2,23,-11,-49,-110,-104,-108,110,94,122,95,-72,-28,-90,-112,113,87,114,34,-11,-61,-85,-114,120,68,56,73,-96,-12,-89,-125,97,12,4,0,-13,-21,-111,-119,-119,105,88,54,81}, 67)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,109,-25,-128,-38,-124,36,41,-31,0,89,-117,-35,-5,-28,122,30,95,23,-80,-99,116,-109,52,34,-16,15,-88,-72,-84,-52,7,73,110,72,-26,-125,-6,-125,36,23,-32,63,88,-79,-36,-4,-5,121,30,111,22,-78,-71,-77,-44,14,80,105,80,-19,-118,-5}, 170), com.pp.gossiphub.Guard.d(new byte[]{-55,-46,-78,-118,36,96,45,8,-18,-20,-98,-5,-36,88,91,42,16,-73,-1,-69,-98,118,81,37,31,-3}, 136))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,49,54,83,-68,-45,-12,-61,112,9,113,13,-86,-123,-86,-49,55,71,96,122,-28,-124,-59,-127,38,62,-98,61,90,-80,-38,-2,-7,119,17,74,20,-76,-75,-79,-42,61,-114,45,74,-71,-54,-17,-3,-89,70,99,119,35,-62,-25,-52,-97,57,60,60,93,-94,-39,-1,-6,118,19,75}, 121), com.pp.gossiphub.Guard.d(new byte[]{49,-19,-50,-88,-115,-106,106,88,56,91,-36,-52,-67,-101,54,121,59,16,-7,-111,-10,-49,93,78,35,25,-17,-119,-118,-120,105,86,48}, 100))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,36,91,125,116,-8,-111,-8,-107,50,13,50,87,-96,-49,-23,-32,108,13,85,-55,-24,-127,-12,-123,35,36,34,71,-83,-1,-103,-38,-100,61,8,-7,24,-79,-102,-75,-46,45,82,119,119,-17,-120,-25,-116,45,20,41,78,-65,6,109,40,-11,-116,-31,0,88,-71,16,-68,-36,61,89,127,81,-10,-110,-14,90,-78,-102,-16,15,-88,-88,-84,-51,21,73,111,108,43,-59,-30,-62,98,6,77,63,88,-83,-36,-3,-60,121,30,80,22,-77,-103}, 94), com.pp.gossiphub.Guard.d(new byte[]{127,38,11,-5,-36,-25,-86,96,82,38,14,-95,-30,-58,-82,-100,111,72,122,81,-44,-63,-8,-43,37,-47,-46,-30,-95,-97,-2,-60,44,0,106,40,-3,-45,-87,-56,64,81,43,23,-27}, 44)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,81,19,-76,-82,-80,-56,5,-115,44,77,-92,-55,-18,-39,102,3,67,3,-92,-119,-96,-7,-64,125,26,107,-38,-7,-98,-62,-106,50,43,51,85,-106,-48,-23,-58,109,10,115,-54,-23,-114,-44,70,101,2,95,2,-90,-89,-33,-8,-45,124,29,98}, 150), com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-9,-69,124,90,54,0,-79,-13,-96,-121,99,95,107,76,-87,-21,-75,-97,117,80,44,66,-58,-59,-46,-83}, 91))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,16,57,94,-87,-42,-13,-25,115,21,78,16,-87,-112,-83,-54,59,-118,41,78,-65,-58,-29,-38,99,4,113,0,88,-109,-35,-6,-25,-70,89,126,91,-10,-110,-43,-109,52,9,48,72,-125,-51,-22,-12,-86,73,110,116,38,-59,-30,-56,98,6,65,63,88,-81,28,-69,-36,53,88,112,119,-11,-110,-21,-110,54,61,47,72,-110}, 124), com.pp.gossiphub.Guard.d(new byte[]{-15,-81,-88,-101,111,28,8,15,-21,-33,-78,-42,87,91,60,1,-27,-112,-23,-50,60,1,31,11,-7,-120,-123,-119,106,87,55,66,-64,-52,-45}, 161))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,95,-26,-126,-55,-125,36,15,32,121,64,-3,-102,-21,-102,62,53,55,80,-118,20,-77,-44,35,80,104,105,-19,-118,-26,-118,46,47,39,64,-73,4,-93,-60,45,64,25,96,29,-70,-68,-70,-33,50,87,112,75,-12,-107,-22,81,-72,-29,-72,-61,44,-53,-19,-50,-91,71,97,77,-28,-124,-28,-127,39,57,-105,-3,-41,59,-38,-1,-3,119,16,74,20,-76,-71,124,-112,41,49,45,75,-122,-54,-17,-57,103,0,123,4,-91,-120}, 169), com.pp.gossiphub.Guard.d(new byte[]{-39,-60,-87,-107,114,5,8,6,-12,-60,-84,-1,-68,100,76,58,9,-22,-104,-1,-70,99,26,115,67,115,48,92,-36,61,28,98,74,-94,-120,-122,-109,113,75,110,54,-32,-48}, 138)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-34,-102,63,39,55,81,-98,20,-77,-44,4,80,104,113,-19,-117,-52,-118,47,0,-25,6,-93,-73,99,-126,39,12,95,121,124,-4,-99,-30,-103,63,58,54,83,-117,-45,-12,-49,112,9,126,-51,-20,-115,-51,-119,46,15,38,67,-104,-61,-27,-26,96,57,43,61,91,-106,-38,-1,-25,119,16,101}, 29), com.pp.gossiphub.Guard.d(new byte[]{-111,-102,122,66,108,40,-27,-64,-90,-108,38,3,100,33,-19,-50,-77,-85,-101,111,79,123,51,-9,-46,-78,-107,97,91,33}, 208))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,80,21,-78,-101,-78,-41,34,79,104,82,-20,-115,-28,-119,46,24,38,67,-101,-61,-27,-26,96,57,31,-3,28,-67,-112,-71,-34,40,86,115,92,-13,-108,-23,80,-96,-114,45,74,-71,-54,-17,-42,103,0,66,4,-91,-113,-95,-58,-57,-66,93,122,73,-6,-97,-51}, 152), com.pp.gossiphub.Guard.d(new byte[]{-109,-117,111,83,31,113,93,-48,-46,-84,-100,107,23,20,26,-5,-64,-90,-47,54,15,2,2,-17,-64,-22,-65,105,75,51,0}, 195))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-70,-63,-25,-46,-98,59,18,59,92,-89,-40,-15,-58,117,19,94,18,-73,-81,111,-114,43,20,43,77,-124,-56,-31,-7,101,3,68,2,-89,-68,31,-66,-37,48,91,124,71,-8,-111,-47,-107,50,25,50,87,-82,-49,-24,-43,-84,-125,-122,-97,38,7,-90,-62,35,-114,34,70,-88,-1,-103,-10,-100,60,28,-16,-40,60,22,-75,-46,22,82,119,111,-17,-119,-58,65,107,12,86,8,-96,-85,-91,-62,44,66,103,94,31,-72,-105}, 196), com.pp.gossiphub.Guard.d(new byte[]{47,-10,-37,-85,-116,55,101,33,21,-12,-41,-15,-78,118,94,44,31,-8,-118,-31,-92,113,8,101,85,97,34,82,-46,-54,46,20,124,80,-70,-8,-83,-125,121,24,0,18,-30}, 124)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,121,-5,-100,-58,-104,48,61,-11,20,-75,-89,-79,-41,16,78,106,107,-21,-116,-31,-120,33,30,-27,4,-91,-79,97,-128,-39,2,93,123,124,-6,-97,-10,-105,48,13,-12,19,-76,-74,-80,-55,38,77,106,119,-22,-114,-49,-121,32,48,36,68,-113,-63,-26,-64,-98,59,12}, 190), com.pp.gossiphub.Guard.d(new byte[]{35,-12,-44,-48,-2,-66,115,82,52,10,-72,-111,-10,-78,113,94,33,81,-39,-63,-92,-120,111,95,37,27}, 98))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,82,19,-76,-103,-80,-55,60,77,106,84,-22,-113,-26,-121,32,26,36,69,-99,-63,-25,-40,-98,59,29,-5,26,-65,-128,-73,-47,24,84,117,109,-15,-105,-62,-114,43,3,43,76,-73,-56,-31,-56,101,2,124,2,-89,-120,-33,-8,-61,-68,91,124,85,-8,-112,-41,-107,50,11,50,86,-99,-49,-24,-14,-84,75,108,122,40,-57,-32,-56,100,4,79,1,-90,-80,-34,-5,-62,123,28,107,24,-80,-73,117,-108,53,0,49,86,-102}, 150), com.pp.gossiphub.Guard.d(new byte[]{-53,-61,-73,-104,125,93,51,81,-46,-64,-95,-98,120,11,108,73,-60,-56,-91,-114,36,117,35,13,-11,-6}, 152))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,24,95,121,112,-4,-99,-12,-103,62,9,54,83,-92,-45,-11,-4,112,9,81,-51,-20,-115,-14,-119,47,42,38,67,-101,-61,-27,-26,96,57,34,-3,28,-67,-106,-71,-34,41,86,115,115,-13,-108,-5,-112,41,16,45,74,-77,10,97,36,-15,-120,-27,4,-92,-123,108,-128,-40,54,93,123,80,-6,-98,-2,94,-74,-98,-12,19,-76,-76,-80,-55,17,77,107,96,39,-55,-18,-8,102,2,73,3,-92,-114,-96,-7,-64,125,26,113}, 98), com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-67,-119,110,25,11,3,-9,-46,-79,-45,80,72,32,14,-3,-34,-20,-61,70,95,102,71,-73,71,68,112,48,20,112,118,94,-74,-100,-102,-113,109,87,122,34,-12,-60}, 158)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-126,-58,-29,-5,99,5,74,-64,31,-72,-88,-68,-36,5,89,127,112,-10,-109,-4,83,114,23,67,-49,-18,-117,-48,-117,45,46,40,65,-88,-59,-30,-37,-94,65,102,88,30,-69,-108,-69,-36,5,88,112,113,-11,-110,-58,-110,54,61,47,72,-110,-52,-19,-38}, 201), com.pp.gossiphub.Guard.d(new byte[]{103,48,16,-20,-126,-126,-113,-106,112,78,124,93,-70,-2,-67,-102,101,21,29,29,-8,-44,-77,-101,97,95}, 38))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-112,-43,-14,-37,114,23,98,15,-88,-110,-84,-51,36,73,110,88,-26,-125,-37,-125,37,38,32,121,95,61,-36,-3,-11,121,30,127,22,-77,-118,-77,-44,33,80,104,99,-19,-118,-41,-118,47,23,-25,6,-93,-120,-93,-59,0,64,25,102,29,-69,-74,-70,-33,7,-105,54,83,-121,19,-78,-41,61,79,105,96,-20,-115,-27,-119,46,25,38,67,-74,-61,-27,-32,-96,127,24,111,28,-67,-81}, 216), com.pp.gossiphub.Guard.d(new byte[]{-22,-96,-120,126,76,51,73,-54,-56,-87,-106,112,3,100,65,-52,-16,-35,-74,-36,77,91,53,13,-14}, 175))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,106,17,-73,-94,-82,-53,34,75,108,87,-24,-127,-10,-123,35,46,34,71,-97,63,-34,-5,-17,123,29,70,24,-80,-79,-75,-46,62,-110,49,86,-93,-50,-21,-46,107,12,78,8,-95,-116,-91,-62,61,66,103,88,-33,54,113,42,85,-70,89,127,80,59,-43,-13,-37,114,22,123,15,-87,-117,101,75,-95,-119,40,65,-125,-59,-30,-4,98,6,75,-14,30,-69,-93,-69,-35,20,88,113,89,-11,-110,-19,-110,55,26}, 148), com.pp.gossiphub.Guard.d(new byte[]{100,59,20,-26,-57,-14,-90,113,89,43,77,-50,-46,-70,-120,123,84,102,77,-56,-43,-20,-63,49,-3,-66,-50,78,-82,-118,-16,-40,60,22,20,1,-25,-35,-4,-92,110,94}, 55)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-117,-51,-22,-12,106,14,67,-57,-26,-125,-47,-125,37,62,32,120,121,-3,-102,-13,-102,63,0,-9,22,-77,-89,115,-110,55,44,47,73,-118,-52,-19,-60,105,14,127,-58,-27,-126,-60,-126,39,8,95,120,97,-4,-100,-35,-103,62,34,54,82,-103,-45,-12,-18,112,9,126}, 208), com.pp.gossiphub.Guard.d(new byte[]{-18,-69,-103,99,11,9,6,-31,-55,-75,-59,34,3,5,4,-19,-20,-98,-108,-110,113,95,58,12,-8,-60}, 175))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-37,-99,59,54,58,95,-73,-41,-16,-53,116,21,124,17,-73,-92,110,66,-84,75,108,102,-24,-127,-18,-123,34,29,34,71,-80,-1,-103,-48,-100,61,38,57,94,-88,22,-75,-46,63,82,118,113,-17,-120,-11,-116,44,39,41,78,-104,6,-91,-62,16,-126,33,70,82,-2,-102,-47,-101,60,22,56,81,-88,-43,-14,-63,114,22,81,-49,-18,-117,-2,-117,44,60}, 32), com.pp.gossiphub.Guard.d(new byte[]{23,24,-7,-36,-14,-34,48,106,32,8,-2,-52,-77,-55,74,72,41,22,-16,-125,-28,-63,76,112,93,54,92,-51,-37,-75,-115,114}, 86))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-74,-51,-21,-26,106,15,102,7,-96,-101,-92,-59,50,65,103,82,30,-69,-93,123,-102,63,0,55,81,-104,-44,-11,-19,113,23,72,14,-85,-80,107,-118,47,4,39,64,-69,-60,-27,-27,97,6,21,62,91,-94,-37,-4,-63,-72,-97,-102,-125,58,19,-78,-42,55,-126,46,74,-92,-53,-19,-62,104,0,96,-52,36,8,98,-127,38,26,94,123,99,-5,-99,-46,85,119,16,74,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-29}, 208), com.pp.gossiphub.Guard.d(new byte[]{35,-30,-49,-65,-104,43,121,61,9,-32,-61,-27,-90,122,82,32,19,12,-66,-107,-112,-115,52,25,105,-107,22,38,-26,-58,34,24,112,68,-82,-20,-71,-97,101,4,28,6,-10}, 112)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,114,-4,-99,-14,-103,62,9,54,83,-92,-45,-11,-4,112,9,82,13,-86,-108,102,73,104,1,83,5,-93,-68,-94,-58,7,127,24,117,28,-67,-126,121,-104,49,37,-11,20,-75,-89,-79,-42,49,78,107,84,-21,-115,-60,-120,33,57,37,66,-83,2,-95,-58,-29,126,26,91,27,-68,-105,-72,-47,46,-107,52,85,-105,-47,-10,-16,110,10,71,-53,-22,-113,-49,-121,32,13,36,69,-98,-63,-25,-40,-98,59,41,59,93,-108,-40,-15,-23}, 191), com.pp.gossiphub.Guard.d(new byte[]{111,56,24,-28,-118,-116,-122,98,84,34,29,-81,-126,-126,-113,-106,112,78,124,93,-70,-6,-83,-124,98,90,57,83,-43,-44,-67,-100,46,100,34,1,-17,-54,-68,-120,116}, 46))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,29,36,68,-113,-63,-26,-15,-98,59,2,59,92,-87,-40,-16,-5,117,18,76,-46,-15,-106,-3,-114,42,43,43,76,-92,-56,-32,-31,101,2,113,-62,-31,-122,-109,-66,-37,34,91,124,126,-8,-111,-4,-107,50,13,50,87,-88,15,102,33,-6,-123,-22,9,-81,-128,107,-123,35,11,34,70,-90,-1,-103,-5,92,123,28,119,24,-80,-69,-75,-46,60,82,119,78,-17,-120,-40,-116,44,39,41,78,-65,6,-91,-62,22,66,102,109,31,-72,-110,-68,-35,36,89,126,93,63}, 103), com.pp.gossiphub.Guard.d(new byte[]{-121,-98,115,67,36,79,-62,-56,-70,-114,102,9,10,30,-10,-60,-73,-112,34,9,12,41,80,-67,-115,57,122,-118,10,103,70,-75,-7,-78,-118,49,115,46,30,-92}, 212))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{19,56,-80,-18,-69,-103,99,11,26,5,-23,-34,-26,5,-94,-80,98,-127,38,39,94,122,113,-5,-100,-13,-104,49,9,53,82,-78,18,-79,-42,26,78,107,68,-21,-115,-60,-120,33,57,37,67,-114,-62,-25,-48,-97,57,54,60,93,-88}, 82), com.pp.gossiphub.Guard.d(new byte[]{119,28,84,-46,-57,-91,-97,47,126,33,13,-14,-118,-17,-56,84,86,32,1,-25,-126,-126,-113,-111,106,79,51,23}, 54)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-55,100,4,79,1,-90,-80,-34,-5,-48,123,28,96,24,-79,-120,-75,-46,35,82,118,119,-17,-120,-3,76,107,12,97,8,-95,-103,-91,-61,28,66,103,78}, 39), com.pp.gossiphub.Guard.d(new byte[]{-62,-58,-65,-57,114,74,100,54,-15,-60}, 138))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{41,79,-96,8,101,67,-49,-61,-76,-114,-100,118,29,14,20,-7,-46,-67,-125,54,125,61,7,-78,-102,-16,-96,126,72,34,75,-38,-56,-90,-126,106,2,100,-125,36,59,32,121,64,-3,-102,-15,-102,63,10,55,81,-110,20,-77,-44,6,80,104,105,-19,-118,-27,-118,46,47,39,64,-75,4,-93,-60,18,64,25,116,29,-70,-117,122,41,-56,-105,54,83,-72,-45,-12,-49,112,9,98,13,-86,-103,106,-119,46,61,38,67,-74,-61,-27,-26,-96,127,24,91,28,-67,-126,-71,-34,59,86,114,115,51,-46,-9,-29,-81,78,107,105,-21,-116,-42,-120,32,45,-24,4,-91,-102,-95,-58,-64,126,27,69,27,-67,-76,-72,-47,3,-107,52,85,-85,-47,-10,-61,110,10,75,11,-81,-115,66}, 201) +
                        com.pp.gossiphub.Guard.d(new byte[]{-86,-50,32,-119,-26,-90,107,74,44,18,-96,127,24,113,28,-67,-124,121,42,-8,-43,-66,-111,103,65,113,-112,41,15,45,75,-122,-54,-17,-40,103,0,111,4,-91,-125,-95,-58,-63,126,27,85,27,-68,-111,120,-105,48,16,52,84,-107,-47,-10,-6,110,10,75,-53,-22,-113,-28,-121,33,34,36,69,-103,-63,-25,-40,94,125,26,92,26,-65,-94,-73,-47,24,84,117,105,-15,-106,-15,-114,43,2,43,76,-83,-56,-32,-19,-91,68,101,90,-31,-122,-67,-66,-37,10,91,125,116,-8,-111,-7,-107,50,13,-14,17,-74,-119,-82,-53,51,75,109,118,-24,-128,-63,69,-59,-45,-78,-115,121,63,-34,-5,-48,123,28,103,-40,91,89,54,31,-77,-28,-80,-100,122,75,109,-116,45,12,41,78,-72,-58,-29,-52,99,7,101,-22}, 74) +
                        com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-7,65,-82,-118,-97,-97,107,78,45,64,-90,69,98,102,-30,-121,-22,-65,-40,43,92,125,82,57,-40,-15,-48,117,18,108,18,-74,-81,-81,-55,10,-116,43,76,-95,-56,-31,-40,-91,68,101,116,-31,-121,-72,-66,-37,46,91,125,126,-8,-111,-47,85,116,21,71,17,-74,-111,-82,-53,21,75,109,100,-24,-127,-45,-123,35,46,34,71,-73,-1,-104,-30,-100,61,30,-7,24,-79,-114,-75,-45,30,82,119,111,-17,-119,-54,-116,45,54,-23,-64,-25,-128,-21,-124,36,47,33,70,80,-2,-101,-30,-101,60,44,56,80,-101,-43,-14,-53,-78,81,119,71,-18,-118,-25,-117,45,15,-31,-57,-26,-125,-62,-125,36,9,32,121,76,-3,-102,-50,90,121,30,66,22,-77,-124,-77,-43,16,80,105,70,44}, 18),
                        com.pp.gossiphub.Guard.d(new byte[]{41,25,118,33,-11,-61,-14,-42,92,78,59,3,-17,-61,-22,-69,103,68,45,0,-16,-125,-118,-120,116,63,21,125,51,-21,-33,-73,-40,71,87,59,17,-1,-107,-15,18,-113,-70,109,28,-22,-60,-84,-124,39,71,48,16,-20,-113,-78,-103,-111,125,78,124,12,-13,-51,-80,-41,98,93,49,83,-11,-48,-67,-118,32,39}, 24) +
                        com.pp.gossiphub.Guard.d(new byte[]{33,28,113,32,-26,-51,-90,-52,72,69,32,6,-12,-122,-86,-106,35,112,46,3,20,-5,-55,-81,-37,124,75,55,26,-74,-47,-90,-100,98,85,63,24,-32,-127,-20,-114,100,93,45,21,-90,-45,-91,-113,119,68,96,62,16,-7,-100,-81,-101,105,24,22,6,-27,-40,-86,-46,126,66,111,34,-30,-49,-96,-54,95,73,43,19,-32,-118,-55}, 19) +
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-53,36,112,39,13,-27,-4,-54,-3,-37,72,78,56,31,-14,-111,-11,-99,125,18,53,2,-32,-34,-87,-125,124,68,105,28,-24,-122,-89,-99,115,67,50,19,95,-19,-55,-67,-100,127,74,120,20,-6,-48,-75,-99,126,72,112,71,-5,-35,-20,-97,101,9,37,6,-2,-123,-120,-107,44,1,114,106,78,-76,-99}, 198)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-46,-10,-41,-95,-114,-22,-96,106,95,39,11,-17,-122,-122,-116,98,77,50,64,60,-20,-56,-75,-120,127,75,120,92,-74,-6,-92,-106,124,17,0,14,-32,-56,-96,-52,42,-55,-18,-3,102,3,122,3,-92,-117,-96,-7,-52,125,27,92,-38,-7,-98,-64,-106,50,51,51,84,-65,-48,-24,-23,109,10,123,-54,-23,-114,-44,-122,35,14,35,68,-79,0,111,14,93,124,29,118,25,-66,-119,-74,-45,56,83,116,67,48,-49,-24,-9,108,13,120,9,-81,-96,102,-123,34,37,34,71,-72,-1,-104,-15,-100,60,61,-7,24,-79,-91,117,-108,53,55,49,86,-112,-50,-22,-25,-90,74,111,80,-25,-128,-6,-124,37,59,33,71,114,-2,-101,-55,91,122,31,97,23,-80,-103,-76,-44,21,81,117,75,4}, 50) +
                        com.pp.gossiphub.Guard.d(new byte[]{-99,59,19,-12,-39,91,88,63,27,-25,-109,-3,-47,86,90,43,1,-84,-124,-22,-85,103,72,53,17,-92,67,100,77,-32,-72,-71,-67,-38,0,90,126,127,55,-42,-13,-13,115,20,75,16,-88,-93,-83,-54,16,74,111,86,-25,-128,-21,-124,37,6,33,71,116,62,-35,-6,-61,122,31,90,23,-80,-93,-76,-44,31,81,118,64,-18,-117,-14,75,106,15,122,7,-96,-102,-92,-59,20,65,103,88,-34,92,76,43,22,-32,-104,55,80,-112,-44,-11,-41,113,22,99,14,-85,-110,107,77,-53,-57,-88,-107,113,4,2,14,-19,-121,-97,62,91,-70,-37,-4,-58,120,17,126,21,-79,-105,88}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{48,72,-89,3,108,76,-58,-52,-66,-126,106,2,100,-125,36,36,32,121,84,-3,-102,-19,-102,63,16,-9,22,-77,-110,-77,-44,46,80,104,113,-19,-117,-52,74,105,14,117,6,-94,-93,-93,-60,44,64,24,89,29,-70,-119,122,-103,62,49,54,83,-68,-45,-12,-61,112,9,91,-51,-20,-115,-33,-119,46,23,38,66,-123,-61,-28,-55,-96,127,24,82,28,-67,-106,-71,-34,21,-106,-14,-75,102,70,62,93,-53,-36,-92,-102,110,13,105,-120,33,10,37,67,-114,-62,-25,-49,-97,56,17,60,93,-93,-39,-2,-55,118,19,100,-45,-14,-105,-59,-113,40,29,44,76,-117,-55,-18,-49,-89}, 208),
                        com.pp.gossiphub.Guard.d(new byte[]{64,-66,-113,-102,-116,124,11,109,37,-23,-46,-88,-122,108,3,1,9,-31,-16,-51,-3,-65,105,79,48,11,-14,-60,-11,-33,51,125,33,21,-31,-114,-99,-115,101,79,37,79,-89,68,69,112,35,67,52,20,16,-77,-50,-91,-107,121,74,120,22,-29,-63,-69,-98,115,69,57,12,-17,-63,-96,-110,36,35}, 113) +
                        com.pp.gossiphub.Guard.d(new byte[]{38,29,114,33,-7,-52,-91,-51,79,68,35,7,-5,-121,-23,-59,66,86,39,13,-96,-80,-98,-97,-109,116,73,45,88,-2,-40,-11,-112,97,93,33,20,-32,-39,-93,-52,106,68,45,72,-13,-57,-75,-60,66,82,49,12,6,-66,-46,-82,-37,88,86,55,4,-30,-107,-107,-97,126,31,90}, 20) +
                        com.pp.gossiphub.Guard.d(new byte[]{99,65,-82,-8,-65,-114,42,14,4,2,-16,-64,-88,-60,34,71,47,45,94,-47,-39,-83,-97,117,24,21,15,-27,-43,-96,-127,49,24,2,15,-11,-116,-121,-100,39,8,118,86,-75,-115,-29,-60,33,84,80,57,26,-16,-34,-6,-72,109,67,57,88,-48,-63,-69,-121,117,14}, 80)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{98,6,103,-15,-34,58,112,58,15,-9,-37,-65,-42,86,70,42,2,-27,-33,-17,-93,100,66,46,24,-87,-4,-66,-123,106,75,45,66,-86,-128,-16,-82,-104,114,27,10,24,-10,-46,-70,-46,52,-45,-12,-21,112,9,112,13,-86,-127,-86,-49,58,71,97,98,36,-61,-28,-10,96,56,57,61,90,-75,-38,-2,-1,119,16,101,-44,-13,-108,-62,-112,41,4,45,74,-69,10,-87,-50,43,70,99,90,-29,-124,-19,-128,-39,44,-99,60,93,-100,-39,-2,-49,118,19,120,19,-75,-74,112,-113,40,62,-20,11,-84,-84,-88,-63,25,69,99,104,47,-63,-26,-25,-98,59,3,59,92,-128,-40,-16,-5,117,18,70,-46,-15,-106,-10,-114,43,0,43,77,-114,-56,-30,-62,-113}, 130) +
                        com.pp.gossiphub.Guard.d(new byte[]{-118,46,0,-23,-58,70,75,42,12,-14,-128,-112,-2,-82,105,73,61,28,-72,-104,-10,-78,113,94,33,81,112,9,98,13,-85,-84,-86,-49,19,71,97,98,36,-61,-28,-26,96,57,36,61,91,-106,-38,-1,-29,119,16,107,20,-75,-100,-79,-42,43,78,106,103,43,-54,-17,-48,103,0,71,4,-91,-76,-95,-57,-14,126,27,115,27,-68,-121,120,-105,48,19,52,85,-83,-47,-9,-16,110,10,75,-53,75,89,56,11,-1,-123,36,69,-82,-63,-26,-31,94,-47,-45,-72,-111,57,110,54,26,-32,-47,-13,18,-73,-106,-81,-56,50,76,109,66,-23,-115,-29,108}, 106) +
                        com.pp.gossiphub.Guard.d(new byte[]{-55,-17,-50,-88,-123,-29,-81,103,87,37,51,89,-67,92,125,92,-7,-98,-24,-106,50,43,51,85,-106,16,-81,-56,63,76,108,109,-23,-114,-22,-122,34,35,35,68,-77,0,-33,-8,-5,124,29,114,25,-66,-123,-74,-45,1,-109,-6,17,-74,-127,-82,-54,1,75,108,70,-24,-127,-8,-123,34,54,34,70,-115,-1,-104,-27,92,123,29,113,24,-80,-112,-75,-45,53,-101,-15,16,-87,-67,109,75,-54,-33,-67,-121,42,114,36,20,-92,-126,33,70,71,-2,-102,-47,-101,60,19,56,81,-87,-43,-14,-46,-78,81,118,122,-18,-117,-28,-117,45,36,40,65,-103,-59,-29,-18,98,7,112,63,89,-106,-36,-3,-56,-71,88,113,99,-11,-110,-29,-110,54,49,47,72,-91,13}, 41),
                        com.pp.gossiphub.Guard.d(new byte[]{40,22,119,34,-12,-60,-13,-43,93,81,58,0,-18,-60,-21,-87,123,81,55,18,-22,-124,-114,-117,111,69,77,126,41,-27,-40,-75,-106,118,23,125,85,-37,-61,-73,-97,48,127,47,3,-23,-57,-19,-55,124,72,102,4,-15,-41,-83,-52,99,112,80,51,25,-8,-50,-9,-14}, 25) +
                        com.pp.gossiphub.Guard.d(new byte[]{-66,-123,-22,-71,97,68,45,69,-57,-52,-85,-113,115,63,17,125,47,-18,-56,-66,-99,55,25,117,51,-10,-33,-94,-48,102,64,109,8,-7,-59,-71,-116,104,81,43,68,-30,-52,-91,-64,-117,127,77,124,58,-22,-55,-76,-114,54,90,38,83,-34,-34,-77,-124,46,123,45,7,-1,-52,-26,-19}, 140) +
                        com.pp.gossiphub.Guard.d(new byte[]{83,81,-66,-24,-81,-98,58,30,20,18,-32,-48,-72,-44,50,87,63,29,-82,-31,-87,-99,111,69,104,37,-1,-43,-91,-112,113,1,104,18,31,-27,-100,-105,-116,55,24,101,70,-91,-99,-13,-44,49,99,63,11,-24,-56,-21,-71,108,68,34,5,-15,-53,-79,-61}, 96)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-71,-33,48,-104,-11,-45,95,83,36,30,-20,-58,-19,-68,98,68,105,34,-26,-53,-27,-49,35,109,49,5,17,-66,-19,-67,-107,127,85,127,87,118,19,78,19,-76,-113,-80,-55,36,77,106,89,-22,-114,-49,71,102,3,83,3,-91,-90,-96,-7,-48,125,27,92,26,-65,-120,119,-106,51,39,51,84,-69,-48,-23,-34,-83,76,109,70,-23,-114,-7,-122,35,8,35,68,-77,0,-33,-8,-5,124,29,98,25,-66,-101,-74,-46,19,-109,50,87,-125,15,-82,-53,9,75,108,118,-24,-128,-51,72,100,5,122,1,-90,-96,-34,-5,-27,123,29,84,24,-79,-93,117,-108,53,11,49,86,-93,-50,-22,-21,107,15,109,-30}, 89) +
                        com.pp.gossiphub.Guard.d(new byte[]{-99,59,19,-12,-39,91,88,63,27,-25,-109,-3,-47,64,70,32,30,-84,-124,-22,-85,103,72,53,17,-31,-47,-79,-63,-32,-71,-110,-67,-37,28,90,127,99,-9,-111,-46,84,115,20,86,16,-87,-76,-83,-53,6,74,111,115,-25,-128,-5,-124,37,12,33,70,91,-2,-102,-41,91,122,31,96,23,-80,-73,-76,-43,4,81,119,98,-18,-117,-29,-117,44,23,-24,7,-96,-125,-92,-59,61,65,103,64,30,-70,-69,123,59,-23,-56,-69,-113,53,-44,-11,-34,113,22,113,-50,65,67,40,1,-87,-2,-90,-118,112,65,99,-126,39,6,95,120,66,-4,-99,-14,-103,61,19,-36}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{-73,-47,60,-102,-13,-43,66,68,46,9,-24,-117,-21,10,-81,-114,-89,-64,58,68,100,125,-31,-121,-72,126,-99,58,3,58,94,-107,-41,-16,-22,116,20,85,17,-74,-77,110,-115,42,45,42,79,-96,-57,-32,-41,100,5,87,-63,40,-1,-104,-13,-100,60,55,57,94,-72,-42,-13,-54,115,20,68,16,-88,-93,-83,-54,51,-118,41,79,-81,-58,-30,-49,99,5,103,-55,-33,-2,-101,-49,91,-67,-8,-83,-125,121,24,0,18,-30,-106,-16,15,-88,-107,-84,-52,7,73,110,77,-26,-125,-5,-125,36,0,-32,63,88,-120,-36,-3,-46,121,31,90,22,-77,-85,-77,-43,28,80,105,94,-19,-117,-64,-118,47,26,-25,6,-93,-79,-93,-60,49,64,24,95,29,-70,-109,123}, 87),
                        com.pp.gossiphub.Guard.d(new byte[]{75,-73,-104,-125,-105,101,20,116,62,-16,-59,-95,-115,101,12,27,3,-25,-120,-115,-121,104,4,104,66,-50,-48,-38,-80,-35,76,90,52,28,-12,-112,-10,-127,123,19,51,4,-28,-64,-29,-114,99,69,36,12,-21,-45,-24,-17}, 122) +
                        com.pp.gossiphub.Guard.d(new byte[]{-85,-106,-9,-90,124,87,56,82,-46,-33,-90,-128,126,12,100,74,-39,-63,-87,-107,37,11,99,32,-18,-49,-52,-86,-104,110,72,122,16,-10,-105,-78,-121,123,67,54,30,-25,-63,-18,-116,98,79,106,29,-23,-41,-26,-92,116,83,46,24,-96,-16,-52,-3,-80,116,89,50,88,-63,-41,-71,-127,118,28,91}, 153) +
                        com.pp.gossiphub.Guard.d(new byte[]{32,28,113,37,-4,-53,-19,-53,88,94,40,15,-30,-127,-27,-126,108,80,97,51,11,-1,-38,-71,-37,88,64,40,22,-27,-58,-12,-37,95,80,40,79,-62,-37,-30,-53,56,28,120,78,-90,-125,-28,-94,119,85,47,114,42,-4,-52,-5,-87,105,93,50,18,-76}, 19)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-45,-67,-110,-10,-68,110,91,35,15,-29,-118,-115,-102,102,65,42,10,-93,-26,-82,-105,-111,62,22,124,52,-22,-36,-74,-41,70,84,58,22,-2,-106,-16,15,-88,-73,-84,-51,52,73,110,77,-26,-125,-10,-125,37,38,-32,63,88,-118,-36,-4,-3,121,30,121,22,-78,-77,-77,-44,33,-112,47,72,-98,-52,-19,-64,105,14,119,-58,-27,-126,-17,-126,39,30,95,120,81,-4,-99,-24,89,120,17,80,21,-78,-117,-78,-41,60,79,105,106,44,-53,-20,-6,-88,71,96,96,-28,-123,-35,-127,39,20,-109,61,90,-93,-38,-1,-57,119,16,76,20,-76,-65,-79,-42,26,-114,45,74,-78,-54,-17,-60,103,1,66,4,-90,-122,75}, 54) +
                        com.pp.gossiphub.Guard.d(new byte[]{50,86,-72,1,110,46,-29,-62,-92,-102,40,8,102,54,-16,-62,-81,-120,110,126,30,114,92,-36,-33,-76,-117,55,-42,-13,-40,115,21,86,16,-87,-75,-83,-53,12,-118,41,78,-128,-58,-29,-2,99,5,76,0,89,-123,-35,-6,-59,122,31,118,23,-80,-111,-76,-44,25,-111,48,73,-74,-51,-22,-23,106,15,94,7,-95,-88,-92,-59,45,65,102,97,-34,-3,-102,-3,-102,63,7,55,81,-118,-44,-12,-11,-79,-15,-65,-98,97,85,107,-118,47,4,39,64,-69,4,15,13,-30,-53,-97,-120,-100,112,78,63,89,120,17,112,21,-78,-116,-78,-41,56,79,107,73,6}, 210) +
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-43,56,-98,-17,-55,94,88,42,13,-20,-113,-25,6,-93,-126,-93,-60,62,64,24,65,29,-69,-68,122,-103,62,15,54,82,-103,-45,-12,-18,112,8,73,13,-86,-73,106,-119,46,33,38,67,-84,-61,-28,-45,96,57,43,-3,-44,-5,-100,-9,-104,48,59,53,82,-68,-46,-9,-50,111,8,88,12,-84,-89,-87,-50,63,-122,37,67,-85,-62,-26,-53,-97,57,27,-11,-37,-6,-97,-53,87,-79,-12,-95,-121,125,28,4,14,-2,-118,-20,11,-84,-111,-88,-64,11,69,98,73,-30,-121,-1,-65,-40,60,-100,59,92,-116,-40,-15,-34,117,19,94,18,-73,-81,-81,-55,0,76,109,90,-23,-113,-52,-122,35,22,-29,2,-89,-75,-33,-8,-51,124,28,91,25,-66,-97,119}, 83),
                        com.pp.gossiphub.Guard.d(new byte[]{69,-67,-110,-123,-111,127,14,106,32,-22,-33,-89,-117,111,6,1,22,-30,-59,-82,-114,-33,90,82,43,21,-70,-110,-8,-72,102,80,58,83,-62,-48,-66,-118,98,10,108,31,-27,-119,-87,-110,114,74,105,0,-19,-49,-82,-70,-99,105,18,81}, 116) +
                        com.pp.gossiphub.Guard.d(new byte[]{46,21,122,41,-15,-44,-67,-43,87,92,59,31,-29,-113,-31,-51,95,95,43,4,-31,-55,-89,-59,43,3,5,4,-19,-20,-98,-76,-110,59,94,43,23,-25,-46,-70,-125,125,18,48,30,-21,-114,-71,-115,123,10,8,24,-9,-54,-68,-60,108,80,97,44,16,-3,-42,-4,-83,123,85,45,18,-72,-65}, 28) +
                        com.pp.gossiphub.Guard.d(new byte[]{-73,-115,-30,-76,115,122,30,122,47,-17,-37,-66,-99,48,22,51,27,-31,-110,-126,-124,110,73,40,76,-55,-45,-71,-119,116,85,101,76,-50,-61,-71,-64,-77,104,19,124,73,-81,-119,-15,-41,48,21,21,6,-26,-34,-3,-69,111,93,108,56,-6,-52,-83,-125,39}, 132)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{110,10,107,-59,42,14,4,6,-13,-53,-89,-117,34,118,33,41,27,-11,-45,-73,-98,35,116,54,5,-31,-108,-128,-122,112,94,43,78,-90,-116,-124,-102,108,70,103,54,-28,-54,-90,-114,38,0,-33,-8,-25,124,29,100,25,-66,-99,-74,-45,38,83,117,118,48,-49,-24,-6,108,12,77,9,-82,-119,-90,-62,3,67,100,81,32,-1,-104,-50,-100,61,16,57,94,-89,22,-75,-46,63,82,119,78,-17,-120,-31,-116,45,24,-23,8,-95,-96,-91,-62,59,66,103,76,31,-71,-70,124,-101,60,42,-8,23,-80,-80,-76,-43,13,81,119,100,35,-51,-22,-45,106,15,119,7,-96,-68,-92,-60,15,65,102,74,-34,-3,-102,-30,-102,63,20,55,81,-110,-44,-10,-42,-101}, 142) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,13,97,-58,39,101,42,13,-19,-47,-31,-49,-33,91,83,57,9,-3,-64,-8,-40,54,114,49,30,-31,-111,48,73,-94,-51,-21,-20,106,15,83,7,-95,-94,100,-125,36,38,32,121,100,-3,-101,-42,-102,63,35,55,80,-85,-44,-11,-36,113,22,107,14,-86,-89,107,-118,47,16,39,64,-121,-60,-27,-12,97,7,50,62,91,-77,-37,-4,-57,-72,87,112,83,-12,-107,-19,-111,55,48,46,74,-117,11,11,25,-8,-53,-65,-59,-28,-123,-18,-127,38,33,-98,-111,-109,120,81,121,46,-10,-38,-96,-111,51,-46,-9,-42,111,8,114,12,-83,-126,-87,-51,35,-84}, 139) +
                        com.pp.gossiphub.Guard.d(new byte[]{-38,-2,-47,-71,-106,-14,-93,114,68,52,87,-81,78,107,74,-21,-116,-10,-120,32,57,37,67,-124,2,-95,-58,-20,126,26,67,27,-67,-66,-72,-47,59,-107,52,85,-108,-47,-10,-57,110,11,126,11,-84,-68,104,79,102,3,106,3,-91,-84,-96,-7,-47,125,26,101,26,-65,-83,-73,-47,24,84,117,74,49,-48,-24,-58,109,11,96,10,-82,-114,110,70,101,2,80,-62,38,97,74,42,18,-79,-17,-69,-119,63,23,-74,-45,44,83,117,124,-16,-119,-28,-115,42,20,42,79,-87,7,-90,-61,17,67,100,73,-32,-72,-77,-67,-38,4,90,126,117,-9,-112,-27,-108,52,57,49,86,-67,14,-83,-54,30,74,111,88,-25,-127,-60,-124,37,10,-32}, 58),
                        com.pp.gossiphub.Guard.d(new byte[]{17,17,126,41,-3,-53,-6,-34,84,86,35,27,-9,-37,-14,-90,113,89,43,5,-29,-57,-82,-45,68,70,53,17,-92,-16,-74,-128,110,123,30,118,92,-44,-54,-68,-106,55,102,52,26,-10,-34,-10,-48,123,65,109,13,-2,-34,-90,-59,100,73,43,10,-26,-63,-75,-50,-11}, 32) +
                        com.pp.gossiphub.Guard.d(new byte[]{122,73,-90,-11,-83,-128,105,1,3,48,23,-13,-49,-5,-43,57,125,57,19,-25,-45,-86,-46,62,16,8,11,-32,-33,-21,-125,103,8,35,20,-22,-44,-89,-115,118,78,31,63,19,-8,-101,-82,-104,104,23,23,5,-28,-33,-85,-47,127,93,110,33,-29,-56,-95,-55,94,70,42,16,-31,-115,-56}, 72) +
                        com.pp.gossiphub.Guard.d(new byte[]{-1,-59,42,124,59,2,-90,-126,-109,-126,116,68,103,127,24,-14,-50,-5,-83,120,78,50,86,-41,-51,-93,-109,98,67,111,70,-64,-51,-77,-54,69,94,105,70,-73,-111,-13,-53,33,6,31,31,8,-24,-44,-9,-83,121,71,118,38,-28,-42,-73,-107,49}, 204)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{114,22,119,-63,46,10,0,10,-1,-57,-85,-113,38,102,54,2,-8,-40,-32,-98,-105,112,28,112,90,-42,-56,-78,-104,53,100,50,28,-12,-36,-24,-50,-19,-118,-47,-118,47,22,39,64,-81,-60,-27,-48,97,7,56,-2,29,-70,-84,-70,-34,31,87,112,91,-12,-108,-43,-111,54,31,-18,13,-86,-72,-86,-49,34,71,96,85,36,-61,-28,-51,96,57,0,61,90,-73,-38,-1,-54,-73,86,115,114,-13,-108,-23,-112,41,2,45,75,-116,10,-87,-50,20,-122,37,66,-122,-62,-25,-1,-97,57,54,-15,27,-68,-127,-72,-47,41,85,114,106,-14,-106,-35,-113,40,56,-20,11,-84,-112,-88,-63,42,69,99,100,-30,-124,-28,85}, 146) +
                        com.pp.gossiphub.Guard.d(new byte[]{116,20,122,-33,48,108,33,4,-30,-40,-22,-58,40,102,43,8,-21,-125,-19,-63,71,122,83,46,92,123,28,117,24,-80,-79,-75,-46,8,82,118,119,47,-50,-21,-21,107,12,83,8,-96,-85,-91,-62,24,66,103,94,31,-72,-109,-68,-35,62,89,127,124,54,-43,-14,-53,114,23,82,15,-88,-69,-84,-52,7,73,110,72,-26,-125,-6,67,98,7,102,63,88,-94,-36,-4,-27,121,31,80,-42,84,68,35,30,-24,-112,47,72,-95,-52,-19,-44,-87,-28,-88,-123,110,4,21,3,-19,-43,-38,-2,29,-70,-99,-70,-33,39,87,112,93,-12,-106,-10,123}, 148) +
                        com.pp.gossiphub.Guard.d(new byte[]{-87,-49,46,-120,-27,-61,80,86,32,7,26,-71,-99,60,93,-68,-39,-2,-56,118,18,75,19,-75,-74,112,-113,40,21,44,76,-121,-55,-18,-8,102,2,67,3,-92,-67,96,-65,-40,27,92,125,82,-7,-98,-27,-106,51,33,-13,-38,-15,-106,-31,-114,42,33,43,76,-90,-56,-31,-40,101,2,86,2,-90,-83,-33,-8,-59,-68,91,125,81,-8,-112,-3,-107,51,21,-5,-47,-16,-119,-35,77,-85,-22,-65,-99,103,10,18,4,-12,-124,-30,1,-90,-89,-34,-6,-15,123,28,115,24,-79,-119,-75,-46,50,-110,49,86,-102,-50,-21,-60,107,13,68,8,-95,-71,-91,-61,14,66,103,80,31,-71,-74,-68,-35,40,-103,56,81,-125,-43,-14,-61,114,22,81,15,-88,-123,109}, 73),
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-116,-31,-76,-98,110,29,123,55,-5,-52,-74,-108,126,21,23,1,-13,-53,-87,-49,79,68,33,75,-95,-119,-121,-105,99,75,100,51,-29,-49,-91,-77,-39,61,72,52,90,-8,-51,-93,-103,56,87,60,28,-1,-43,-84,-102,35,38}, 131) +
                        com.pp.gossiphub.Guard.d(new byte[]{-104,-25,-56,87,79,38,15,-93,-31,-82,-119,-111,109,29,115,91,-37,-44,-75,-104,54,26,116,52,-9,-36,-93,-49,103,67,108,15,-8,-58,-72,-125,105,82,42,67,-29,-49,-92,-1,-118,124,76,123,59,-23,-56,-69,-113,53,91,33,82,-35,-33,-84,-123,45,122,42,6,-4,-51,-23,-20}, 170) +
                        com.pp.gossiphub.Guard.d(new byte[]{65,-65,-112,-102,-99,104,12,108,57,-3,-55,-96,-125,34,4,37,13,-13,-128,-20,-86,-100,123,94,122,59,-31,-57,-73,-122,103,19,122,60,-15,-41,-18,-95,122,5,106,91,-67,-105,-17,-59,34,3,3,20,-12,-16,-109,-119,-99,107,26,10,8,-14,-45,-79,-43}, 114)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-61,-83,-126,-26,-84,-98,107,83,63,19,-70,-2,-73,-124,101,92,36,83,-38,-48,-94,-115,97,95,108,64,-86,-26,-72,-126,104,5,20,2,-20,-60,-84,-8,-34,-3,-102,-63,-102,63,6,55,80,-65,-44,-11,-64,113,23,72,-50,-19,-118,-36,-118,46,47,39,64,-85,-60,-28,-27,97,6,15,-2,29,-70,-88,-70,-33,50,87,112,69,52,99,2,81,112,9,124,13,-85,-96,-86,-49,31,71,97,110,36,-61,-28,-5,96,57,12,61,91,-100,26,-71,-34,17,86,115,76,-13,-108,-3,-112,40,41,-19,12,-83,-71,105,-120,33,35,37,66,-100,-62,-26,-21,82,126,27,100,27,-68,-122,-72,-47,15,85,115,126,-14,-105,-59,79,110,11,117,11,-84,-123,-88,-64,1,69,97,71,8}, 38) +
                        com.pp.gossiphub.Guard.d(new byte[]{-84,-52,34,-121,-24,7,-96,-124,-92,-60,15,65,102,111,30,-69,-106,-69,-36,56,88,113,72,-11,-110,-38,-110,55,24,-17,14,-85,-119,-85,-51,14,72,97,115,-27,-125,-60,66,-60,-50,-38,-84,-102,101,27,117,89,-37,-40,-65,-101,103,19,125,81,-41,-54,-93,-98,44,-53,-20,-59,104,0,65,5,-94,-72,-94,-58,7,-65,94,123,86,-5,-100,-62,-104,49,30,53,83,-98,-46,-9,-42,111,8,99,12,-83,-114,-87,-49,12,-122,37,66,-69,-62,-25,-30,-97,56,43,60,92,-105,-39,-2,-40,118,19,106,-45,-14,-105,-30,-113,40,18,44,77,-100,-55,-17,-32,-90,-28,-76,-109,110,88,96,-65,-40,49,92,125,68,57,116,56,21,-2,-108,-123,-109,125,69,42,78,109,10,109,10,-81,-105,-89,-64,45,68,102,70,11}, 76) +
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-3,93,-78,-106,-100,-118,120,72,32,76,-86,73,110,98,-26,-125,-18,-125,36,23,32,121,86,-3,-101,-36,90,121,30,101,22,-78,-77,-77,-44,60,80,104,105,-19,-118,-7,74,105,14,107,6,-93,-102,-93,-60,6,64,25,116,29,-70,-123,-70,-33,32,-105,-2,21,-78,-99,-78,-42,29,79,104,66,-20,-115,-12,-119,46,50,38,66,-119,-61,-28,-39,-96,127,25,117,28,-68,-100,-71,-33,49,-97,-11,20,-75,-95,113,87,-50,-25,-19,-83,126,94,38,72,-41,-54,-92,-99,36,2,105,-128,-39,38,93,122,87,-6,-98,-39,-105,48,41,-12,-78,91,17,31,33,-89,-115,44,77,-90,-55,-17,-22,102,3,107,3,-92,-115,-96,-7,-57,125,26,101,26,-65,-120,119,-106,51,33,51,84,-95,-48,-24,-17,109,10,99,-53}, 22),
                        com.pp.gossiphub.Guard.d(new byte[]{124,66,-85,-2,-88,-104,39,1,9,5,-10,-52,-94,-120,-33,89,82,47,8,-13,-55,-8,-65,119,71,54,28,-32,-111,-5,-49,65,93,41,5,-86,-7,-87,-119,99,73,99,67,-10,-50,-32,-80,-114,120,82,123,27,-9,-36,-9,-105,96,64,60,95,-30,-55,-95,-115,35,38}, 77) +
                        com.pp.gossiphub.Guard.d(new byte[]{-115,-16,-35,76,82,57,18,-72,-14,-72,-112,102,84,43,81,-65,-113,-115,-126,101,69,57,73,-89,-121,-127,-128,105,80,98,7,-14,-16,-45,-3,-104,105,85,41,28,-8,-63,-69,-44,62,12,113,4,-18,-34,-19,-83,123,90,37,17,-89,-55,-73,-60,79,77,34,11,95,-56,-36,-80,-114,127,23,82}, 191) +
                        com.pp.gossiphub.Guard.d(new byte[]{9,119,88,-60,-45,-71,-111,112,70,113,87,-61,-53,-69,-119,103,13,105,14,-24,-44,-27,-88,102,84,36,12,95,-36,-60,-84,-102,105,74,120,95,-37,-44,-84,-45,94,71,126,79,-68,-99,-4,-62,42,15,104,19,-25,-43,-28,-60,67,104,96,30,11,-23,-45,-5,-86,117,89,46,81,-75,-46,-68,-128,49,113,6,78,-20,-39,-65,-123,100,73,51,15,-22,-54,-30}, 58)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-17,1,-111,48,73,-120,-51,-22,-61,106,15,122,7,-96,-80,-92,-59,35}, 84), com.pp.gossiphub.Guard.d(new byte[]{91,68,100,54,96,26,63,-35,-14,-101,-86,74}, 185)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-21,-104,49,35,53,82,-78}, 27), com.pp.gossiphub.Guard.d(new byte[]{-11,-105,-76,93,112,16}, 185))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{42,78,-91,7,-90,-61,34,67,100,94,-32,-71,-106,125,84,-84,-102,-99,-103,110,69,124}, 202), com.pp.gossiphub.Guard.d(new byte[]{-110,-28,-89,99,88,51,127,46,-15,-35,-75}, 165))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,39,54,94,122,90,59,-38,-1,-34,119,16,106,20,-75,-102,113,88,-68,-98,-19,-88,106,83,58,65}, 97), com.pp.gossiphub.Guard.d(new byte[]{-110,-16,-1,-70,124,69,40,90,-55,-44,-74,-104}, 161))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-87,-42,-13,-13,115,20,122,16,-87,-79,-83,-54,53,74,111,111,-25,-128,-21,68,-85,-18,-88,-122,-102,106,84,49,30,-77}, 124), com.pp.gossiphub.Guard.d(new byte[]{-25,-93,-113,109,83,47,8,-31,-125,-110,-115,97,113}, 171))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-14,-37,-96,-127,120,64,39,15,-1,-50,-92,-104}, 149).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-35,-78,-111,53,87,60,10,-16,-45,-78,-107,126,87,34,94,-24,-63,-66,-97,98,90,33,9,-11,-60,-86,-106}, 190).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{77,40,5,-30}, 42) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,126,-24,-128,-63,-123,34,13,-30,1,-90,-89,-34,-5,-61,123,28,107,24,-80,-79,-75,-46,6,82,118,125,-17,-120,-46,76,107,12,92,8,-95,-106,-91,-62,61,-126,33,70,87,-2,-102,-37,-101,60,62,-7}, 171), com.pp.gossiphub.Guard.d(new byte[]{127,63,79,-23,-52,-95,-114,42,90,45,11,-29,-58,-80,-122,102,0}, 49)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,34,89,127,112,-10,-109,-7,83,114,23,96,15,-88,-110,-84,-51,50,73,111,106,-26,-125,-37,-125,37,42,32,121,78,61,-36,-3,-61,121,30,77,22,-78,-71,-77,-44,10,80,104,105,35,2,101}, 92), com.pp.gossiphub.Guard.d(new byte[]{-50,-34,-87,-115,119,69,63,27,-13,-109,-75,-112,125,74,110,30,-19,-35,-81,-57,38,9}, 156))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,42,81,119,104,-18,-117,-31,75,106,15,100,7,-95,-88,-92,-59,45,65,102,97,30,-69,-87,-69,-36,31,88,113,92,53,-44,-11,-53,113,22,85,14,-86,-95,-85,-52,18,72,96,97,43,10,109}, 84), com.pp.gossiphub.Guard.d(new byte[]{-119,-117,106,67,46,8,-30,-124,-74,-110,33,71,94,51,24,-68,-56,-69,-113,125,25,120,91}, 203)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-80,-51,-92,-113,111,95,52,87,-11,-33,-69,-37,96,71}, 159), com.pp.gossiphub.Guard.d(new byte[]{108,17,-8,-45,-53,-69,-112,51,67,56,16,-10,-104,-91,-128}, 67), com.pp.gossiphub.Guard.d(new byte[]{56,69,55,29,-3,-99,-94,-123}, 23), com.pp.gossiphub.Guard.d(new byte[]{-121,-76,-109,42,70,42,12,-82,-45,-54}, 168),
                com.pp.gossiphub.Guard.d(new byte[]{117,15,-3,-39,-78,-102,102,28,48,24,-2,-128,-67,-104}, 90), com.pp.gossiphub.Guard.d(new byte[]{-98,-76,-114,122,76,99,10,-18,-53,-25,-116,117,80,107,1,-21,-49,-17,-84,-117}, 177), com.pp.gossiphub.Guard.d(new byte[]{74,-32,-62,-74,-128,47,126,90,63,83,-6,-54,-10,-102,126,88,122,7,-26}, 101), com.pp.gossiphub.Guard.d(new byte[]{8,-17}, 123)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{30,-7}, 109);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{107,66}, 24).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{104,2,-28,-48,-94,-51,109,79,92,63,17,-77,-49,-73,-119,55,71,38,42,-8,-37,-94,-82,99,78,56,8,-45,-55,-85,-118,99,82,54,22,-85}, 71) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{113,25,-3,-49,-69,-42,124,86,34,20,-69}, 94) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-3,-43,-14,-86,48,14,110,64,-24,-117,-19}, 148) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-94,-124,-98,-39,33,84,87,59,19,-68,-34,-71,-111,119,23,113,59,-37,-20,-112,-80,83,100,27,61,-85,-112,-22,-116,112,78,50,69,-76,-104,-30,-121,105,21}, 133) +
                com.pp.gossiphub.Guard.d(new byte[]{-123,-95,-85,95,98,24,70,-67}, 193) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-22,-26}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-42,52,20,126,22,-79,-110,-21,-86,76,120,10,53,-51,-118,-25,-69,37,2,101,66,-59,-31,-21,-97,-94,88,6,125,86,-4,-42,-94,-108,59,70,33,20,-30,-128,-2,-62}, 215) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-72,-76}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{69,45,74,-46,-120,-26,-58,40,64,99,64,-91,-28,-2,-118,-68,67,127,120,89,-59,-116,-10,-127,124,86,60,81,-11,-52,-90,-126,44,12,4,38,-41,-32,-121,-88,65,4,121,65,-27,-25,-41,-87,-36,43,1,121,30,-2,-68}, 44) +
                com.pp.gossiphub.Guard.d(new byte[]{114,95,113,22,-32,-36,-82,-119,38,89,61,7,-9,-122,-30}, 19) + pkg + com.pp.gossiphub.Guard.d(new byte[]{19,115,76,-66,-44,-86,-104,34,66,62,6,-27,-120,-11,-40,35,21,73}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{105,18,62,-92,-100,-1,-123,97,85,39,82,-68,-45,-17,-53,120,22,110,13,-87,-118,-29,-94,68,112,2,61,-59,-126,-97,-20,-61,51,95,63,15,-73,-39,-93,-103,120,26,88}, 60) +
                com.pp.gossiphub.Guard.d(new byte[]{-27,-3,-47,127,26,126}, 190) + bDir + com.pp.gossiphub.Guard.d(new byte[]{10,55,11,-29,-45,-91,-69,-95,109,78,62,28,-22,-97,-9,-85,53,18,117,82,-14,-64,-17,-61,108,74,107,77}, 37) + bDir + com.pp.gossiphub.Guard.d(new byte[]{81,-18,-44,-70,-120,124,92,8,6,-25,-47,-75,-127,62,30,104,78,-81,-120,-113,-85,93,105,24,34,-86,-41,-85,-125,115,69,91,1,13,-18,-34,-68,-118,55,21,118,71,-86,-100,-74,-108,102,0,32,24,-32,-57,-22,-107,116,7,50,23,-15,-58,-56}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{60,-90,-120,-96,-61,37}, 103) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-128,-88,-124,96,78,57,78,-88,-6,-26,-61,34,3,33,17,-96,-78,-33,-69,-36,60}, 175) + bDir + com.pp.gossiphub.Guard.d(new byte[]{29,55,25,-29,-53,-66,-61,37,13,105,74,-93,-30,-124,-80,66,125,5,79,25,-9,-47,-71,-120,53,27,120,69,-88,-102,-80,-106,100,30,62,26,-30,-63,-20,-105,118,9,60,21,-13,-64,-50}, 50) +
                com.pp.gossiphub.Guard.d(new byte[]{48,-86,-124,-90,-57,36,1,17,42,-58,-125,-32,-126,-34,59,26,123,25,-15,-41,-96,-104,53,25,1,82,-75,-27,-122,-86,45,14,111,46,-56,-4,-122,-71,65,11,48,10,-32,-46,-38,-70,-94,108,73,63,31,-21,-107,-10,-41,48,119,19,37,-47,-16,-118,-62,106,66,38,12,-5,-123,-26,-41,58,12,38,4,-10,-80,-48,-88,-112,119,26,37,4,-73,-62,-89,-127,118,56}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{-19,-59,-95,-124,110,9,127,80,-73,-123,-26,-57,70,96,20,30,33,-39,-109,-88,-110,120,74,50,18,-54,-60,-95,-105,119,67,109,78,-81,-120,-113,-85,93,105,24,34,-86,-62,-86,-114,100,83,29,126,79,-94,-108,-66,-100,110,24,56,0,-8,-33,-14,-115,108,15,58,31,-7,-50,-64}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{-75,-99,121,92,54,81,-90,-103,-2,-51,46,15,14,40,-36,-26,-103,-95,43,80,42,0,-14,-6,-38,-126,-116,105,95,63,11,-75,-103,-1,-38,107,95,61,80,-67,-112,-30,-120,110,92,102,6,-14,-54,-87,-60,127,94,97,20,13,-21,-40,-42}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{88,63,19,-11,-103,-1,-91,83,102,0,60,-64,-12,-113,-96,69,10,70}, 61)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-3,-103,-93,87,106,16,78,-75}, 185) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-28,-24}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{122,96,126,94,-80,-40,-5,-40,61,124,22,34,-44,-21,-105,-48,49,109,111,72,-85,-116,-113,-85,93,105,24,34,-72,-125,-20,-122,96,84,94,113,8,-17,-34,-88,-42,40,24}, 33) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-102,-42}, 189) +
                com.pp.gossiphub.Guard.d(new byte[]{52,26,-69,-31,-7,-39,55,27,49,84,-79,-106,-107,-79,91,111,18,40,-87,-118,-108,-45,39,82,45,1,-19,-126,-92,-125,-105,113,29,123,53,-43,-26,-97,-74,91,112,115,72,-78,-44,-88,-122,122,13,124,80,-86,-49,-95,-19}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{-79,-113,33,13,77,56,93,-69}, 195) + bDir + com.pp.gossiphub.Guard.d(new byte[]{53,17,118,73,-82,-64,-89,-113,99,91,104,74,-10,-123,-29}, 18) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-2,-125,103,79,63,9,-17,-11,-71,-102,98,64,54,67,-93,-123}, 209) + bDir + com.pp.gossiphub.Guard.d(new byte[]{83,-3,-45,-75,-99,100,17,95}, 124) +
                com.pp.gossiphub.Guard.d(new byte[]{10,80,-94,-54,-19,-50,47,110,8,60,-58,-7,-127,-53,112,74,32,18,26,-6,-30,-84,-119,127,95,43,85,-74,-24,-12,-43,52,17,51,31,-82,-128,-83,-115,42,11,108,35,-57,-15,-123,-68,70,14,51,55,31,-17,-39,-65,-91,105,74,50,16,-26,-101,-3,-48,49,23}, 81) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-72,-59,-67,-107,97,87,53,47,-1,-36,-88,-118,120,5,110,72,-75,-104,-22,-128,102,84,110,14,10,-14,-47,-4,-121,102,25,44,5,-29,-48,-34}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{116,110,64,-24,-117,-24,-51,76,102,18,36,-37,-25,-19,-121,105,115,91,46,94,-69,-25,-7,-34,49,22,54,4,-77,-97,-80,-106,47,12,105,40,-54,-2,-120,-73,67,9,35,13,-17,-57,-78,-49,-47,60,29,123}, 47) + bDir + com.pp.gossiphub.Guard.d(new byte[]{17,59,21,-9,-33,-86,-41,48,22,103,74,-68,-42,-76,-122,32,64,56,0,-25,-118,-75,-108,39,82,55,17,-26,-88}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{7,-30,-56,-48,-2,-38,94,122,25,50,-51,-25,-119,-70,95,20,88}, 98)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-91,-60}, 136), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-28,-110,-115,-60,61}, 161)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{8,40,-53,-20,-109,-75,91,108,9}, 74))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-121,38,67,-68,-61,-27,-26,96,57,19,-3,28,-67,-106,-71,-33,26,86,115,91,-13,-108,-17,-112,41,59,45,74,-115,-54,-17,-62,-89,70,99,92,-29,-124,-22,-128,-39,44,-100}, 167), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-98,-82,-99,109,95,121,26,-10,-43,-66,-111,119,18,36,0,-82}, 190))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-109,-90,64,124,0,52,-49,-32,-123}, 183))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,104,15,-87,-86,-84,-51,39,-119,40,65,-74,-59,-30,-36,98,7,120,63,89,-112,-36,-3,-27,121,31,92,22,-77,-124,115,-110,55,8,47,72,-90,-52,-19,-40,-88,-120,39,64,-118,-60,-27,-12,97,6,23,-2,29,-70,-84,-70,-34,31,87,112,91,52,-45,-12,-30,112,9,100,13,-85,-84,-86,-49,32,-121,38,67,-111,-61,-28,-47,96,56,63,61,90,-77}, 146), com.pp.gossiphub.Guard.d(new byte[]{-40,-53,-65,-115,39,84,32,23,-9,-51,-77,-123,-101,63,29,16,26,-17,-41,-69,-97,54,82,53,30,-9,-111,-66,-128,121}, 139))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-104,-70,75,113,19,50,-37,-6,-98}, 214))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-120,-51,-22,-4,106,14,79,-57,-26,-125,-24,-125,37,44,32,121,81,-3,-102,-27,-102,63,45,55,80,-109,-44,-11,-40,-79,80,105,70,-19,-118,-12,-118,47,0,-26}, 208), com.pp.gossiphub.Guard.d(new byte[]{52,-10,-104,-75,-105,118,95,38,2,-79,-42,-96,-101,99,72,107,19,-20,-36,-25,4,-123,-80,99,22,-32,-48,-97,-100,-100,127,80,47,9,-72,-47,-65,-121,103,71}, 122))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{41,-55,-6,-125,-94,79,100}, 103))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,112,-26,-126,-61,-125,36,15,32,121,97,-3,-102,-28,90,121,30,80,22,-77,-100,-77,-44,41,80,104,99,-19,-118,-44,-118,47,26,-25,6,-93,-120,-93,-60,63,-128,95,120,114,-4,-99,-49,-103,62,27,54,83,-86,-45,-12,-63,-80,79,104,126,-20,-115,-32,-119,47,32,38,67,-84,3,-94,-57,21,127,24,109,28,-67,-124,121,-104,49,30,53,83,-108,-46,-9,-9}, 169), com.pp.gossiphub.Guard.d(new byte[]{-24,-81,-128,105,11,46,8,-4,-58,-26,-125,107,79,38,4,-14,-65,-48,-78,-120,59,92,54,13,-7,-46,-11,-36,124,66,52,30,-81,-55,-84,-127,110,10,38,6,-28,-61,-27,-126,106,80,50,20,86}, 175))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,10,57,95,-106,-42,-13,-21,-77,82,119,90,-17,-120,-13,-116,45,26,41,78,-87,-58,-29,-37,99,4,119,0,89,-74,29,-68,-35,60,89,126,72,-10,-109,-4,83,-70}, 124) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-6,-88,-119,113,4,51,7,-13,-51,-42,-83,-114,117,84,52,89,-22,-46,-89,-128,125,65,55,21}, 168))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{-110,-81,-126,105,77,61,26,-71,-41,-67,-99,61,66,37}, 189), com.pp.gossiphub.Guard.d(new byte[]{83,-24,-61,-86,-116,114,91,122,12,-15,-37,-65,-33,124,91}, 124), com.pp.gossiphub.Guard.d(new byte[]{-80,-51,-65,-107,117,21,42,13}, 159), com.pp.gossiphub.Guard.d(new byte[]{73,-10,-47,-20,-128,104,78,16,45,8}, 102),
            com.pp.gossiphub.Guard.d(new byte[]{2,58,14,-28,-51,-89,-107,41,71,45,13,-83,-46,-75}, 45), com.pp.gossiphub.Guard.d(new byte[]{-83,-59,-95,-85,-97,50,93,63,24,-74,-45,-92,-125,58,86,58,28,-66,-61,-70}, 130), com.pp.gossiphub.Guard.d(new byte[]{108,6,-32,-44,-34,-15,-100,120,89,117,24,-24,-104,-76,-100,122,28,33,4}, 67)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,84,26,-65,-65,119,-106,51,43,51,85,-112,-48,-23,-36,109,10,84,10,-81,-105,103,-122,35,8,35,69,-116,-64,-103,-15,-99,58,23,58,95,-95,-41,-16,-53,116,21,98,-47,-16,-119,-37,-115,42,27,42,79,-84,-57,-31,-30,-92,67,100,118,-32,-72,-71,-67,-38,53,-102,57,94,-91,-42,-13,-54,115,20,86,16,-87,-106,-83,-53,12,74,111,64,-25,-127,-56,-124,37,26,-31,0,89,-101,-35,-5,-10,122,31,119,23,-80,-117,-76,-43,7,81,119,98,-18,-117,-45,-117,44,22,40,65,-85,5,-92,-59,39,65,102,97,30,-69,-87,-69,-36,61,88,112,113,53,-44,-11,-53,113,22,99,14,-86,-85}, 157), com.pp.gossiphub.Guard.d(new byte[]{-120,-126,100,86,60,18,-31,-44,-16,-55,46,95,41,15,-17,-52,-91,-57,103,5,40,10,-31,-60,-82,-84,-101,61,72,52,90,-20,-42,-69,-103,118,95,115,54,-12,-58,-90,-115,104,12,25,15,-6,-51,-77}, 216))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-10,-37,-66,-36,124,85,61,9,-24,-53,-86,-121,108,91,105,1,-22,-41,-80,-117,113,72,94,44,31,-13,-55}, 149);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,41,68,100,111,-31,-122,-112,-66,-37,34,91,124,81,56,-41,-16,-34,116,21,109,17,-74,-70,-82,-54,1,75,108,81,40,-57,-32,-10,-92,67,100,64,-32,-71,-127,-67,-38,54,90,127,70,-9,-112,-46,-108,53,10,-15,16,-87,-98,-83,-54,52,74,111,80,-25,-127,-62,-124,37,61}, 71), com.pp.gossiphub.Guard.d(new byte[]{12,12,-30,-117,-116,-128,112,7,96,69,-64,-58,-76,-120,99,122,30,15,25,-24,-33,-83}, 78)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{87,-66,-25,-69,-100,102,24}, 119) : com.pp.gossiphub.Guard.d(new byte[]{-86,-127,-122,-120,104,8,22,12,-19,-43,-23}, 138))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{-109,-113,-112,106,29,17,20,-2,-36,-8,23,-80,-115,-76,-43,58,81,118,81,-18,-117,-39,-117,45,36,40,65,-94,5,-92,-59,59,65,103,64,30,-70,-69,-69,-36,2,88,112,113,53,-42,-45,-26,-79,80,104,73,45,-52,-19,-1,105,15,74,6,-93,-106,-93,-60,62,64,25,75,29,-69,-68,-70,-33,31,-105,54,83,-111,-45,-12,-18,112,8,69,-51,-20,-115,-6,-119,46,24,38,67,-68,-61,-27,-26,96,57,33,-3,28,-67,-125,-71,-34,59,86,114,115,41,56}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{-41,-15,-46,-70,-109,50,87,-72,-49,-24,-46,108,13,80,9,-81,-96,102,66,-53,-45,-89,-113,32,79,82,60,5,-69,-3,-72,-107,114,69,117,39,-10,-58,-91,-103,97,73,62,75,-85,74,111,119,-25,-128,-6,-124,37,8,33,71,120,62,-35,-6,-2,122,31,71,23,-79,-66,116,-109,52,9,48,73,-80,-51,-22,-20,106,15,96,-54,-26,-125,-61,-125,36,9,-32,63,88,-79,-36,-3,-46,121,31,90,22,-77,-109,124,-110,55,24,47,72,-87,-52,-20,-21,105,14,111,-58,-27,-126,-33,-126,39,31,95,120,83,-4,-100,-35,-103,62,48,54,83,-90,19,-78,-41,54,79,104,82,-20,-115,-30,-119,45,3,-52}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{72,96,78,43,4,100,48,-28,-45,-38,-86,-35,88,94,44,16,-5,-46,-10,-45,52,114,54,81,-39,-21,-18,-59,94,68,37,29,-95,-128,-26,5,-94,-71,-94,-57,62,127,24,119,28,-68,-69,-71,-34,63,-106,55,116,-121,18,-79,-42,24,78,106,107,-21,-116,-25,72,103,0,100,4,-92,-91,-95,-58,-32,126,27,98,-41,58,120,60,87,-33,-15,-12,19,-76,-94,112,43,-21,-37,-91,-120,111,9,1,35,-90,69,98,102,-30,-121,-33,-65,-39,22,-100,59,92,-87,-40,-15,-55,117,18,107,18,-74,-73,-81,-56,18,-116,43,76,-80,-56,-31,-54,101,3,68,2,-92,-124,53}, 168) +
                com.pp.gossiphub.Guard.d(new byte[]{109,11,98,-60,41,-56,-31,-50,101,2,103,2,-90,-95,-33,-8,-43,-68,91,124,124,-8,-112,-37,-107,50,28,50,87,-82,-49,-24,-8,108,13,116,9,-82,-82,-90,-61,44,67,101,108,-32,-71,-95,-67,-37,28,-102,-98,-99,122,69,117,72,-82,-110,-27,-64,63,14,-83,-54,24,-118,-116,-122,98,84,34,29,-93,-98,-4,-64,-52,46,13,124,-101,60,9,56,81,-88,-43,-14,-27,114,22,81,15,-88,-123,-84,-50,46}, 141),
                com.pp.gossiphub.Guard.d(new byte[]{104,54,23,-29,-106,-104,-101,119,87,113,20,-22,-38,-88,-113,127,79,45,72,101,38,81,-60,50,15,53,1,15,-66,-36,-87,-113,117,25,42,18,-27,-48,-96,-55,24}, 58) +
                com.pp.gossiphub.Guard.d(new byte[]{-121,-5,-44,71,83,33,80,-88,-31,-67,-119,101,10,25,4,-26,-33,-27,-93,98,79,36,19,95,-51,-40,-88,-113,115,87,63,4,-79,-107,-75,-99,118,17,36,26,-4,-61,-20,-124,108,79,104,6,-13,-47,-85,-50,110,78,39,54,16,-67,-109,-5,-119,110,81,35,21,-3,-108,-78,-111,114,95,58,0,-7,-126,-63}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{8,119,88,-61,-41,-91,-44,52,96,52,3,-22,-38,-19,-88,110,92,32,11,-30,-122,-29,-60,66,70,97,41,59,-66,-107,-114,-108,117,77,113,80,-74,-41,-79,-97,125,70,112,27,-31,-115,-69,-126,122,76,104,3,-25,-47,-91,-49,34,96,36,127,55,-39,-100,-3,-38,93,93,33,31,-10,-47,-13,-69,85,30,69}, 58) +
                com.pp.gossiphub.Guard.d(new byte[]{9,119,88,-36,-45,-80,-124,51,117,52,29,-4,-114,-15,-47,43,30,121,88,-89,-128,-27,-95,109,71,51,7,6,-66,-127,-31,-37,41,9,104,87,-1,-37,-12,-99,119,70,112,14,-19,-50,-93,-98,100,93,102}, 58))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{122,60,28,-68,-30,-96,-127,121,12,100,74,-33,-63,-75,-110,112,69,47,66,-52,-49,-37,-69,-35,-2,-69,-50,89,120,17,102,21,-77,-78,-78,-41,15,-113,46,75,-105,-53,-20,-41,104,0,90,5,-94,-99,98,-127,38,48,94,122,123,-5,-100,-12,-104,49,8,53,82,-65,-46,-10,-9,-81,78,107,92,-21,-116,-10,-120,33,30,37,67,-124,-62,-25,-1,95,126,27,73,27,-68,-119,-72,-47,58,85,115,116,-14,-105,-8,85,-124}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{49,87,-88,0,109,75,-60,-38,-84,-122,39,118,41,5,-6,-126,-122,-127,-110,123,78,124,40,-1,-51,-84,-98,120,82,39,84,-78,83,86,125,46,-51,-22,-4,106,14,79,7,-96,-117,-92,-60,5,65,102,111,-34,-3,-102,-34,-102,63,39,55,81,-98,20,-77,-44,41,80,105,80,-19,-118,-52,-118,47,0,-22,6,-93,-93,-93,-60,41,-128,95,120,81,-4,-99,-14,-103,63,58,54,83,-77,19,-78,-41,5,79,104,93,-20,-116,-51,73,104,1,110,5,-94,-121,-94,-58,1,127,24,117,-36,-5,-100,-59,-104,49,9,53,82,-67,-46,-10,-9,111,8,74,12,-83,-104,105,-120,33,0,37,66,-68,-62,-25,-56,-97,59,25,-42}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-42,-77,-100,-4,-75,105,93,57,86,-46,-37,-68,-107,125,85,111,47,-23,-33,-21,-93,77,15,103,-124,3,54,-29,-80,100,83,90,42,93,-3,-33,-84,-100,106,67,63,6,-3,-35,-75,-47,89,107,110,-115,42,49,42,79,-74,-57,-32,-49,100,4,67,1,-90,-73,-34,-8,-40,-111}, 64) +
                com.pp.gossiphub.Guard.d(new byte[]{65,103,118,-48,61,27,24,22,-4,-39,-91,-42,81,85,39,19,-79,-106,-17,-83,108,79,35,15,-87,-128,-119,-119,107,9,17,13,-18,-44,-106,-7,-35,-4,-99,-10,-103,62,9,-10,-46,91,67,55,31,-80,-24,-81,-128,105,11,11,25,-8,-121,-113,-117,98,76,101,65,96,57,27,61,91,-100,-38,-1,-19,119,17,82,-44,64,70,62,2,-18,-55,-88,-52,38,20,105,43,-21,-61,-92,-106,35,102,32,20,30,-66,93,122,93,-6,-97,-25,-105,48,29,52,86,-74,59}, 161) +
                com.pp.gossiphub.Guard.d(new byte[]{-113,41,7,-30,-53,92,64,58,19,-13,-60,-88,-61,67,81,48,127,86,-53,-15,-108,-87,54,110,7,30,-6,-38,-74,-35,93,69,35,27,-17,-61,-77,-61,41,-56,-31,-33,101,2,113,2,-90,-89,31,-66,-37,11,91,125,126,-8,-111,-8,85,116,21,71,17,-73,-94,-82,-53,62,75,109,98,-24,-127,-18,69,100,5,99,1,-90,-96,-34,-5,-50,123,28,102,24,-79,-87,117,-108,53,39,49,86,-65,-50,-22,-21,-85,74,111,64,-25,-128,-31,-124,36,35,33,70,87,62,-35,-6,-18,122,30,85,23,-80,-121,-76,-44,25,81,118,71,46,-51,-22,-57,106,15,118,7,-96,-115,-92,-59,60,65,102,119,-34,53,-36,-3,-46,121,30,115,22,-78,-75,-77,-44,57,-112,-122,-86,45,-52,-19,-64,105,14,121,6,-93,-120,-93,-59,6,64,25,118,-44,-4,-98,-2}, 111),
                com.pp.gossiphub.Guard.d(new byte[]{44,-18,-50,-110,-116,-110,115,79,122,86,-72,-31,-65,-121,96,70,51,29,-80,-30,-95,-119,105,11,-88,-23,28,-121,-114,-118,115,3,54,14,-96,-19,-37,-82,-103,111,26,46,17,-29,-34,-70,-127,103,18,3,31,-32,-38,-9,-26}, 98) +
                com.pp.gossiphub.Guard.d(new byte[]{-11,-51,34,6,15,47,27,-13,-100,-117,-106,120,65,119,49,-12,-39,-74,-127,49,99,42,26,-7,-59,-91,-115,122,15,103,75,-69,-124,-73,-105,115,78,31,49,27,-6,-101,-69,-116,108,88,123,25,-5,-44,-69,-97,48,0,110,29,-27,-56,-95,-55,110,85,35,22,-20,-125,-123,-116,97,118,82,115,118}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-62,43,13,6,24,-30,-56,-27,-93,108,77,38,12,26,-66,-4,-72,-120,58,112,28,80,-74,-104,-22,-45,102,80,32,79,-87,-1,-87,-104,111,93,104,6,-30,-45,-95,-111,118,72,51,54,16,-6,-100,-110,-66,62,22,93}, 205) +
                com.pp.gossiphub.Guard.d(new byte[]{127,69,-86,-3,-87,-105,38,2,7,15,-25,-64,-78,-1,-65,115,88,41,21,-16,-36,-8,-110,116,64,50,85,-79,-46,-86,-126,98,91,107,65,-87,-113,-120,-106,96,74,99,37,-32,-51,-38,-2,-68,108,75,122,48,-10,-47,-71,-46,52,30,108,81,-61,-37,-95,-97,109,76,47,73,-91,-103,-26,-90,104,70,35,19,-96,-37,-33,-87,-99,53,48}, 76) +
                com.pp.gossiphub.Guard.d(new byte[]{-29,-40,53,123,61,82,-57,-39,-67,-102,120,77,39,74,-56,-40,-73,-107,37,12,21,47,-50,-13,-112,-120,-83,116,84,52,28,-73,-5,-93,-103,97,81,61,9,-71,-125,-18,-97,105,6,41,5,-25,-55,-81,-117,99,3,37,8,-10,-6,-51,-3,-99,59,92,43,29,-28,-34,-11,-94,122,64,37,5,-18,-62,-19,-88,110,92,32,11,-30,-122,-116,-96,45}, 215)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,45,84,116,127,-15,-106,-48,-114,42,33,43,76,-90,-56,-31,-40,101,2,92,2,-89,-98,-33,-8,-59,-90,-101,-120,-106,119,67,118,-107,50,25,50,86,-99,-49,-24,-35,108,13,114,9,-81,-86,-90,-61,32,67,101,96,-32,-71,-102}, 87), com.pp.gossiphub.Guard.d(new byte[]{-106,-112,98,86,52,19,69,-66,-17,-77,-108,110,25,10,18,-9,-47,-83}, 197))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,42,81,119,98,-18,-117,-45,-117,45,36,40,65,-87,-59,-30,-35,98,7,95,63,88,-93,-36,-3,-62,-93,-104,-103,-103,123,25,1,29,-2,-60,-17,14,-85,-117,-85,-52,55,72,97,76,-27,-126,-44,-126,38,33,95,120,79,-4,-100,-47,89,120,17,83,21,-78,-101,-78,-42,17,79,104,85,-20,-115,-6,-119,46,4,-26,5,-94,-74,-94,-57,48,127,25,92,28,-67,-110}, 84), com.pp.gossiphub.Guard.d(new byte[]{-99,-103,109,95,63,26,-78,-121,-128,-118,104,79,45,22,-96,-47,-47,-77,-47,73,85,54,12,-73,-59,-95,-111,99,65,113,18,-22,-62,-94,-101}, 206)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{126,26,123,-43,58,105,52,22,-17,-107,-109,-110,127,84,35,79,110,11,116,11,-83,-82,-88,-63,25,69,98,92,-30,-121,-62,-65,-40,37,-100,59,92,-113,-40,-16,-9,117,18,97,18,-74,-79,-81,-56,37}, 158), com.pp.gossiphub.Guard.d(new byte[]{-94,-100,-15,-65,127,75,35,76,-37,-58,-88,-111,39,97,36,9,-26,-47,-31,-77,-102,106,73,53,21,-3,-54}, 147))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,125,86,55,16,-6,-48,-6,-110,124,85,34,0,-25,-55,-30,-101,102,72,49,73,-31,-60,-87,-122,113}, 158);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-40,-90,-123,110,69,36,7,-69}, 168) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-41,-69,-128,56,112,55,24,-15,-64,-14,17,-74,-123,-82,-53,50,75,108,122,-24,-128,-39,-123,34,29,-30,1,-90,-80,-34,-5,-62,123,29,70,24,-79,-98,-75,-46,44}, 156), com.pp.gossiphub.Guard.d(new byte[]{9,20,-10,-49,-11,-77,114,95,52,3,-81,-49,-67,-100,43,68,38,28,-89,-64,-86,-111,109,70}, 89)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-34,48,-103,-10,-78,123,92,53,29,-11,-113,-113,-119,44,98,14,73,104,1,118,5,-94,-100,-94,-57,56,127,25,90,28,-67,-91,121,-104,49,32,53,83,-110,-46,-9,-62,111,9,76,12,-83,-126}, 90), com.pp.gossiphub.Guard.d(new byte[]{19,110,127,49,-19,-39,-75,-38,94,87,56,17,-7,-47,-13,-77,117,67,111,39,-55,-116,-104,-113,125,92,46,8,-30,-41}, 33))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-82,-52,102,79,80,57,17,-7,-107,-69,-105,124,69,57,28,-16,-99,-75,-100,99,1,61,8,-8,-33,-93,-121,111,84,104,36,-64,-16,-99,-79,82,86,104,28,63,-62}, 133));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-39,-74,-107,57,81,58,27,-12,-34,-76,-34,110,64,41,30,-28,-61,-83,-58,96,75,54}, 186));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-88,-127,98,75,39,15,-89,-55,-87,-126,119,75,42,6,-81,-57,-46,-83}, 83), com.pp.gossiphub.Guard.d(new byte[]{-82,-125,102,4,46,7,-24,-63,-87,-127,45,67,47,4,13,-15,-44,-72,-43,125,84,43,89,-9,-47,-89,-35,97,84,36,27,-25,-61,-85,-104,36,104,44,20,-43,-64,-80,-105,107,79,39,44,63,-2,-56,-78,-116,112,76,46}, 205));
                    ai2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(ai2);
                    opened = true;
                } catch (Throwable ignored) {}
            }
            if (!opened) {
                try {
                    startActivity(new Intent(Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    opened = true;
                } catch (Throwable ignored) {}
            }
            if (!opened) {
                try {
                    startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Throwable ignored) {}
            }
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{122,36,22,-4,-44,-76,-49,79,73,63,75,-91,-119,-104,-107,111,83,37,0,-5,-127,-109,-70,-118,105,85,53,29,-22,-104,-6,-56,53,96,50,2,-79,-105,-99,-117,126,73,63,74,-24,-52,-79,-125,119,80,42,17,-24,-50,-40,-2,-76,88,28}, 53));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{46,18,123,40,-4,-53,-78,-126,53,112,54,4,-8,-45,-86,-50,43,12,10,14,-87,-31,-125,-58,45,118,44,13,-11,-119}, 29)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{114,52,20,-76,-22,-72,-103,97,14,115,49,-3,-43,-82,-100,45,3,10,4,-19,-38,-88,-113,97,11,39,3,-11,-63,-97,-111,-109,112,66}, 60) : tr(com.pp.gossiphub.Guard.d(new byte[]{46,74,-91,5,106,40,-26,-61,-76,-118,109,71,109,5,-31,-21,-33,-3,28,-67,-81,-71,-33,26,86,115,91,-13,-108,-17,-112,41,24,-19,12,-83,-65,-87,-49,10,70,99,86,-29,-124,-2,-128,-39,54,-99,-12,-75,117,87,117,37,-7,-38,-96,-38}, 206), com.pp.gossiphub.Guard.d(new byte[]{-103,-25,-56,68,74,32,5,-15,-126,-18,-95,-111,122,79,51,18,-2,-106,-68,-106,98,84,116,48,-13,-46,-72,-118,46,5,2,4,-28,-124,-102,-120,105,81,109}, 170))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{9,21,-31,-51,-30,-90,97,114,91,125,61,-21,-54,-7,-79,121,80,58,84,-69,-31,-91,-97,125,79,42,9,-94}, 70) : tr(com.pp.gossiphub.Guard.d(new byte[]{32,120,84,51,28,-69,-36,14,88,112,113,-11,-110,-3,82,-48,-64,-65,-50,68,66,45,5,-87,-123,-7,-58,70,72,38,3,-13,-128,-5,-65,-119,125,27,-70,-33,62,87,112,74,-12,-107,-6}, 192), com.pp.gossiphub.Guard.d(new byte[]{-66,-121,-24,-88,118,64,42,67,-59,-64,-83,-70,-34,92,76,43,90,-48,-42,-79,-103,53,25,109,82,-46,-36,-86,-113,127,12,15,11,-3,-55}, 138))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-61,-77,-110,123,78,41,8,-74}, 179) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-101,-125,119,95,53,11,-82}, 212) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{15,15,29,-4,-117,-125,-121,110,72,102,72,-70,-125,-106,-128,112,63,109,41,19,-23,-37,-66,-99,55,27,107,84,-48,-34,-76,-111,125,14,9,13,-1,-53}, 47));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,32,54,82,-109,-45,-12,-33,-80,79,104,106,-20,-115,-30,-119,46,31,38,66,-119,-61,-28,-2,96,57,12,-3,28,-67,-81,-71,-34,39,86,115,74,51,-46,-9,-40,111,9,74,12,-83,-83}, 121), com.pp.gossiphub.Guard.d(new byte[]{64,82,32,22,-11,-37,-18,-118,109,70,47,73,-26,-56,-78,-59,109,77,49,21,-31,-13,-46,-72,-104}, 20)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-55,100,5,106,1,-89,-110,-34,-5,-37,-69,90,127,109,-9,-112,-27,-108,52,51,49,86,-89}, 39), com.pp.gossiphub.Guard.d(new byte[]{98,44,48,13,-8}, 33)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(9), dp(12), dp(9));

        box.addView(btnNonRootExt);
        box.addView(space(7));
        box.addView(btnAppInfo);
        box.addView(space(7));
        box.addView(btnClose);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        btnClose.setOnClickListener(v -> dlg.dismiss());
        dlg.show();
    }

    private void runNonRootDataCleanup(final String targetPkg, final TextView tvLog) {
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{101,54,21,-3,-36,-72,-98,104,14,44,15,-24,-49,-70,-101,110,68,41,1,-93,-59,-96,-115,-102,62,91,51,23,-2,-36,-86,-124,54,29,26,28,-4,-100,-126,-128,97,89,101,69,-92,-121}, 54));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{25,38,16,-16,-45,-93,-108,32,111,35,8,-7,-59,-96,-116,40,66,36,16,-30,-115}, 54) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{93,-30,-60,-96,-100,108,75,46,69,-20,-59,-78,-118,100,80,38,6,-82,-112,-112,-97,-109,120,73,53,16,-4,-104,-78,-108,96,82,125}, 114) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{66,119,28,43,-75,-16,-74,-98,116,68,42,10,-83}, 25)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{7,32,12,-24,-58,-79,-63,105,113,30,28,18,-1,-56,-74,-111,115,25,49,21,-25,-45,-1,-6}, 39));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{54,-59,-27,-116,-90,85,7,8,10,-92,-62,-95,-126,101,108,77,52,30,-9,-33,-7,-99,111,66,48,6,-3,-45,-67,-48,105,71,33,9,-8,-118,-31,-87,105,66,55,11,-22,-58,-31,-47,-50,53,29,51,9,-70,-40,-76,-123,115,84,48,10,-78,-46,-68,-118,111,67,101,69,-128}, 109));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{21,35,-55,-13,-98,-76,40,115,39,21,-92,-124,-115,-111,101,113,30,26,29,-10,-33,-7,-71,103,70,117,61,-3,-44,-66,-48,34,16,109,47,-25,-49,-88,-102,39,98,36,16,-30,-123,-31,-58,-33,57,111,57,8,-1,-51,-8,-74,114,70,116,58,-42,-106,-2}, 78));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{20,22,-10,-102,-124,-102,123,71,114,-111,54,58,46,74,-127,-53,-20,-37,104,1,121,5,-94,-117,-94,-57,6,127,24,119,-36,-5,-100,-31,-104,49,24,53,83,-98,-46,-9,-38,111,8,101,12,-84,-89,-87,-50,47,-121,-27,4,-91,-83,-95,-58,-45,126,27,98,27,-68,-119,120,54,-26,-59,-12,-70,124,87,63,79,110,11,105,11,-83,-82,-88,-63,19,69,99,100,34,98,44,58,31,-17,-100,-97,-101,109,89,119,-106,51,18,51,84,-82,-48,-23,-58}, 90), com.pp.gossiphub.Guard.d(new byte[]{24,22,-4,-39,-71,-125,101,20,55,29,-1,-43,-18,-50,67,67,60,74,-3,-55,-73,-58,68,84,51,66,-56,-50,-39,-79,-35,49,5,122,58,-12,-46,-73,-121,52,119,51,5,-15}, 91))));
            });
        }).start();
    }

    private int deleteDirRecursiveCount(java.io.File f) {
        if (f == null || !f.exists()) return 0;
        int cnt = 0;
        if (f.isDirectory()) {
            java.io.File[] children = f.listFiles();
            if (children != null) {
                for (java.io.File c : children) cnt += deleteDirRecursiveCount(c);
            }
        }
        if (f.delete()) cnt++;
        return cnt;
    }

    private void runIdentityResetTool(final TextView tvLog, final Button btnRun) {
        btnRun.setEnabled(false);
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,40,87,112,74,-12,-107,-22,-111,55,40,46,75,-109,11,-86,-49,49,71,96,127,-28,-124,-49,-127,38,4,94,122,123,53,20,119}, 90), com.pp.gossiphub.Guard.d(new byte[]{123,45,20,-29,-47,-80,-118,108,70,96,22,58,-18,-110,-11,-44}, 41)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{5,3,-5,-38,-70,-100,118,16,61,1,-30,-40,-21,-119,101,77,38,8,-16,-44,-19,-52,47}, 87));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{6,59,30,-11,-47,-95,-114,45,67,41,49,81,-18,-55}, 41), com.pp.gossiphub.Guard.d(new byte[]{-100,-95,-120,99,91,43,0,-93,-45,-88,-128,102,8,53,16}, 179), com.pp.gossiphub.Guard.d(new byte[]{14,51,61,23,-13,-109,-88,-113}, 33), com.pp.gossiphub.Guard.d(new byte[]{-123,-70,-99,40,68,44,10,-84,-47,-76}, 170),
                com.pp.gossiphub.Guard.d(new byte[]{-21,-107,103,79,36,48,12,-78,-34,-78,-108,54,75,34}, 196), com.pp.gossiphub.Guard.d(new byte[]{-69,-41,-77,-123,113,0,47,9,-18,-124,-95,-102,125,8,36,12,-22,-116,-79,-108}, 148), com.pp.gossiphub.Guard.d(new byte[]{-95,-55,-83,-97,107,6,41,3,-28,-118,-91,-109,45,67,41,49,81,-18,-55}, 142), com.pp.gossiphub.Guard.d(new byte[]{24,-1}, 107)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-35,-72}, 174);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{34,5}, 81).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{59,24,-5,-101,-71,-106,96,86,53,8,-17,-64,-87,-104,36,78,39,20,-11,-52,-76,-117,99,83,34,48,12}, 88);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{17,99,64,-23}, 52), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{47,-43,-6,-31,-36}, 127) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-28,-24}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{44,-60,-9,-32,-97,-71,33,28}, 98) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-111,-33}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{7,45,-48,-7,-115,-95,91,31,102}, 73) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-88,-92}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{112,93,111,8,-30,-34,-88,-113,36,91,51,9,-11,-124,-31,-58,81,107,120,124,93,-94,-108,-66,-100,110,24,56,0,-8,-33,-14,-61,46,9,127,103}, 17) +
                com.pp.gossiphub.Guard.d(new byte[]{14,-16,-100,-72,-106,124,89,37,86,-73,-112,-125,-71,86,18,111,80,-94,-56,-82,-100,38,70,50,10,-23,-124,-15,-36,39,17,53}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-43,-9,-37,103,82,115,80,-66,-61,-85,-115,108,94,47,69,-56,-58,-93,-108,106,77,39,77,-27,-63,-53,-65,-46,56,107,17,62,-70,-105,-12,-38,103,71,61,3,-15,-56,-85,-62,105,70,63,5,-23,-45,-93,-127,43,19,109,32,-18,-5,-52,-78,-107,127,21,61,25,-29,-41,-6,-48,67,121,22,82,-81,-100,-13,-61,111,79,63,71,-23,-45,-87,-120,9}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-113,105,5,99,56,-51,-22,-99,-1,-67,113,89,58,8,-4,-36,-9,-111,116,89,54,82,-11,-47,-69,-113,45,10,107,69,-56,-58,-93,-108,106,77,39,77,-27,-63,-53,-65,-38,22}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{106,14,54,-48,-22,-118,-40,35,12,38,0,-12,-2,-111,-71,-99,111,91,118,27,-8,-37,-5,-109,124,93,54,28,-22,-128,-84,-126,111,88,38,1,-29,-120,-94,-119,112,13,50,8,30,-20,-40,-72,-92,106,75,61,17,-27,-102,-75,-105,123,85,15,28,-21,-39,-72,-126,100,78,59,73,-2,-56,-88,-60,8}, 43) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-67,-38,66,24,122,16,-75,-106,-9,-77,85,111,23,35,-63,-114,-21,-73,50,8,51,14,-32,-54,-55}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-127,-77,-70,-102,61,17,50,90,-69,-53,-8,-86,61,90,50,31,-12,-115,-109,-52,108,72,34,14,-42,-61,-94,-97,89,6,24,60,-65,-3,-107,-32,-95,53,96,4,69,-59,-99,-7,-87,37,23,28,52,-57,-16,-113,-87,35,9,106,75,-84,-26,-126,-70,92,110,14,67,-96,-83,-128,-14,-104,126,76,118,22,-30,-38,-71,-44,111,78,113,4,-3,-37,-88,-26}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{98,65,-31,-14,-98,-69,-109,105,89,60,85,-28,-62,-70,-124,51,81,62,29,-95,-55,-94,-125,108,70,44,70,-26,-56,-95,-106,108,75,37,78,24,-13,-50,-4,-59,53,93,61,1,-71,-37,-95,-97,126,17,98,81,-88,-100,-58}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{74,-87,-51,-92,-114,106,4,97,57,-50,-21,-30,-2,-81,115,79,59,13,-3,-45,-10,-76,112,19,27,53,-80,-126,-16,-51,40,101,15,62,-41,-26,-126,-57,14}, 106) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-66,-126,117,37}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{100,67,-25,-62,-88,-80,-34,58,103,18,52,-33,-9,-118,-42,84,80,115,59,-43,-112,-87,-121,97,73,107,4,-26,-36,-25,-106,119,65,48,7,-17,-44,-97,-89,-104,104,28,80}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{93,51,115}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{28,42,-58,-111,-17,-62,110,77,51,22,-9,-53,-77,-62,115,79,17,60,8,-11,-41,-66,-41,110,82,36,6,-3,-36,-68,-33,99,75,37,77,-66,-107,-27,-115,109,81,105,11,-15,-49,-82,-56,10}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{107,4,55,-36,-16,-18,-43,62,84,46,26,-20,-125,-72,-109,122,92,34,11,-86,-47,-80,-121,115,83,16,110,82,-17,-34,-82,-115,113,89,49,6,-53,-64,-95,-112,121,75,96,21,-31,-57,-19,-29}, 56) +
                com.pp.gossiphub.Guard.d(new byte[]{57,9,-82,-10,-20,-58,108,9,106,67,-43,-10,-123,-86,70,3,96,2,94,-69,-102,-5,-99,107,93,39,86,-72,-59,-13,-48,97,81,44,5,-20,-53,-82,-41,85,10,99,54,-50,-29,-97,-64,35,0,29,122,46,-49,-6,-109,-67,58,23,100,75,-69,-41,-73,-121,63,65,59,1,-32,-112,-22,-99,96,66,40,111}, 80) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-21,-103,108,76,103,75,-20,-124,-31,-51,37,112,116,25,82,-17,-108,-84,-104,116,66,51,72,-56,-111,-119,-81,76,13,19,71,-48,-119,-27,-97,105,75,51,0,-71,-1,-32,-59,78,90,105,2,52,-34,-30,-123,-38,56,20,117,86,-73,-31,-126,-79,70,106,111,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-64,-125,98,29,40,9,-17,-36,-46}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-123,-100,118,82,124,89,-63,-10,-109,-86,54,103,59,7,-13,-59,-75,-117,46,93,41,25,-89,-56,-72,-105,38,118,23,34,-53,-27,-32,-14,-64,61,24,21,63,-50,-25,-97,-77,77,22,89}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-66,-104,118,15,21,77,-95,-59,-22,-53,44,116,2,46,-90,-125,-97,-63,38,57,30,6,92,-71,-98,-118,-68,92,20,117,89,-1,-41,-15,-62,58,14,16,76,-71,-108,-26,-116,98,80,106,10,-10,-50,-83,-37,-33,106,85,57,21,-112}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{54,21,39,22,-26,-59,-71,-127,105,94,108,27,-1,-35,-24,-108,99,70,49,17,-25,-127,-95,-79,-102,111,83,50,30,-58,-47,-77,-42,55,16,29,55,-58,-17,-121,-85,85,14,107,88,-73,-121,-93,-125,115,11,45,23,-19,-52,-75}, 22) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-128,-38,-67,-107,115,27,120,34,-41,-4,-117,-43,65,67,54,16,-28,-54,-86,-51,109,69,46,27,-25,-50,-94,-70,109,71,98,76,-66,-65,-102,-109,-71,76,101,17,61,-49,-108,-33}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-94,-98,105,33}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{-100,-5,-97,122,80,56,86,-78,-17,-102,-68,87,127,18,78,-62,-62,-21,-85,103,76,53,9,-20,-64,-29,-38,42,12,31,59,19,-17,-50,-88,-100,56,103,58,20,-19,-109,-107,-112,125,74,61,77,-27,-40,-22,-102,97,64,40,0,-32,-125,-83,-108,116,63,74,50,19,-68,-80}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{49,31,-97}, 87) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-113,99,69,105,79,-61,-23,-117,-95,92,112,4,51,58,-54,-102,-42}, 205);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{56,87}, 21), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{90,108,15,70,-69}, 31)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{41,-7,-40,-90,-102,61,6}, 108)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-100,-72,88,112,11,33,-41,-30,-107,-69}, 216));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{107,61,4,-13,-63,-12,-73,119,71,57,12,-21,-115,-22,-53,75,77,104,46,-62,-123,-20,-79,109,78,52,118}, 57)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{126,36,5,-3,-120,-90,-123,102,65,48,17,-95,-58,-34,-73,-111,121,95,122,81,-1,-59,-73,-101,96,19,1,36,-80,-33,-85,-97,97,66,57,26,-31,-56,-88,-52}, 44) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-2,-107,50,23,50,86,-111,-49,-24,-59,-84,75,108,72,-24,-127,-7,-123,34,14,34,71,-66,-1,-104,-38,-100,61,2,-10,24,-79,-77,-75,-45,30,82,119,95,-17,-120,-13,-116,45,11,-23,8,-95,-96,-91,-62,4,66,103,65,31,-72,-126,124,-101,60,1,56,80,-111,-43,-14,-20,-78,81,118,86,-18,-118,-45,-117,45,46,40,65,-99,-59,-29,-28,-93,-127,-112,-77,-97,100,28,28,27,-12,-35,-92,-42,-11,-110,-21,-110,55,14,47,72,-118,-52,-19,-62,-92,72,97,96,-27,-126,-54,-126,39,63,-97,62,91,-119,-37,-4,-55,120,16,81,-43,-12,-107,-59,-111,55,40,46,75,-94,11,-86,-49,30,71,97,100,-28,-123,-16,-127,39,30,94,123,84}, 24),
                            com.pp.gossiphub.Guard.d(new byte[]{96,55,1,-16,-54,-31,-87,-69,109,29,61,11,-22,-43,-79,-110,114,20,116,32,-5,-42,-66,-49,97,88,56,75,-38,-59,-87,-98,38,98,37,14,-25,-46,-32,-7,-34,113,93,46,20,-6,-48,-9,-111,116,89,54}, 38))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-63,112,8,79,13,-86,-76,106,-119,46,13,38,67,-70,-61,-28,-47,96,57,16,61,90,-92,-38,-1,-50,119,16,125,-44,-13,-108,-9,-112,41,17,45,74,-93,10,-87,-50,43,70,99,90,35,-62,-25,-46,-97,56,42,-4,27,-68,-97,-72,-48,17,85,114,101,-14,-106,-47,-113,40,5}, 51), com.pp.gossiphub.Guard.d(new byte[]{95,69,55,27,-32,-109,-128,-98,127,91,110,29,-23,-39,-89,-128,123,84,47,10,-22,-125,-28,-63,114,122,74,47,5}, 24))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-56,-89,-42,124,71,115,17,-28,-62,-67,-117,99,88,39,19,-87,-35,-87,-126,96,86,99,15,-32,-55,-47,-86,-104,114,90,52,26,-3,-103,-10,-91,120,86,51,2,-11,-113,-83,-123,105,72,33,73,-22,-58,-91,-114,36,80,45,14,-18,-79}, 153) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-41,-107,-70,-106,101,17,37,31,-22,-52,-72,-114,42,64,59,71,-12,-64,-75,-106,107,83,37,59,94,-23,-45,-5,-103,118,86,35,31,-5,-63,-74,-46,100,67,38,0,-22,-116,-101,-70,41,100,15,54,-85}, 150);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{105,35,18,-92,-60,-93,-116,101,63,25}, 39) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-10,-48,41,14,40,2,-20,-61,-89,-115,39,83,53,0,-30,-42,-92,-109,-33,127,79,57,91,-24,-36,-71,-109,111,20}, 209);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-24,-113,40,19,44,77,-70,-55,-17,-22,102,3,105,3,-92,-97,-96,-7,-50,-67,92,125,84,-7,-97,-48,-106,51,51,51,84,-71,-48,-23,-15,109,11,76,10,-81,-128,-89,-63,2,68,101,74,-31,-121,-78,-66,-37,36,-101,58,95,-126,-41,-16,-53,116,21,96,17,-73,-82}, 18), com.pp.gossiphub.Guard.d(new byte[]{-56,-33,-85,-114,114,68,117,57,-14,-37,-65,-124,106,64,44,2,-24,-49,-23,-87,100,82,44,18,-26}, 155))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-101,42,64,59,71,-27,-48,-74,-111,103,79,52,51,7,-67,-55,-75,-98,124,74,119,27,-12,-35,-67,-122,116,94,46,0,-18,-55,-27,-54,89,68,34,7,-10,-63,-29,-127,105,69,92,53,93,-2,-38,-71,-110,56,68,57,26,-6,-99}, 173) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{115,45,29,-25,-110,-112,-128,127}, 54), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{26,55,-37,-16,-110,-90,94,98,22,78,-40,-4,-113,-85,93,109}, 87)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{8,0,-13,-125,-105,-111,100,126,74,56,92,-55,-33,-72,-100,110,23}, 70));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-78,-111,-16,13,-112,-71,108,75,-86,-33}, 146) + newVer + com.pp.gossiphub.Guard.d(new byte[]{-80,-121,-116,-104,101,71,46,73}, 144) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-74,87,84,81,50,127,53,24,-82,-3,-83,-97,105,65}, 150) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{52,16}, 20) + otaLatestBuildId));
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
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{114,60,8,-2,-55,-83,-40,112,87,56,17,-32,-98,-15,-103,98,94,63,3,-3,-49,-92,-115,105,82,54,68,-91,-126,-78,-123,-100,107,79,53,15,-29,-103,-83,-121,114,84,32,22,-31,-111,-71,-127,109,65,57,15,-17,-51,-26}, 62));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-40,19,-112,-115,110,35,-23,-36,-22,-82,105,74,35,95,-92}, 210)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-36,-1,-77,123,95,43}, 174), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{0,62,29,-45,-57,-94,-103,87,70,54,14,-85,-13,-110,-66,76,87,110,2,42,-86,-108,-72,-120,124}, 47);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-106,-98,103,65,34,2,-19,-49}, 210)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{111,36,26,-16,-120,-110,-76,73}, 44)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-33,125,26,101,26,-65,-79,-73,-48,61,84,117,64,-15,-105,-60,-114,43,13,-21,10,-81,-102,-89,-64,58,68,101,96,-31,-122,-86,126,-99,58,17,58,95,-90,-41,-16,-26,116,20,77,17,-74,-111,110,-115,42,4,42,79,-74,-57,-31,-6,100,5,106,1,-90,-96}, 64), com.pp.gossiphub.Guard.d(new byte[]{-107,-97,120,64,33,3,-22,-50,-23,-67,85,106,101,17,-19,-61,-73,-127,-106,114,92,62,23,-1}, 209))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{105,8,87,-38,-3,-124,-45,71,65,52,14,-6,-56,-20,-66,88,101}, 57), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-4,-79,-115,117,94,62,88,-72,-8,-90,-112,122,19,59,31,-80,-20,-90,-97,99,70,47,70,-54,-43,-87,-110,119,70,48,65,-12,-16,-98,-71,-109,108,84,53,23,-10,-46,-17,-2}, 191) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{7,12,-14,-56,-91,-69,-33}, 68)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{123,122,71,102,3,118,3,-92,-98,-96,-7,-4,125,26,78,-38,-7,-98,-62,-106,51,30,51,84,-82,16,-81,-56,52,76,108,117,-23,-113,-64,-122,35,63,35,69,-122,1,31,-66,-37,48,91,125,116,-8,-111,-26,-107,50,13,50,87,-103,-49,-24,-15,108,13,116,9,-82,-105,-90,-62,3,-125,34,71,-86,-1,-103,-38,-100,61,2,57,95,-102,-42,-13,-21,-77,82,119,101,-17,-120,-3,-116,44,45,-23,8,-95,-95,-91,-62,43,66,103,88,31,-71,-80,-68,-35,5,89,126,69,54,-43,-14,-26,114,23,96,15,-87,-84,-84,-51,34}, 41), com.pp.gossiphub.Guard.d(new byte[]{8,75,-72,-30,-124,-71,52,80,61,1,-7,-54,-86,-52,44,123,43,26,-4,-62,-26,-116,106,3,32,19,-17,-24,-51,-72,-114,59,78,54,88,-2,-40,-90,-128,114,94,61}, 90))));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{38,-50,-31,-26,-88,97,77,55}, 105) : com.pp.gossiphub.Guard.d(new byte[]{72,78,56,10,-29,-106,-104,-111,125,71}, 27);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,107,6,-93,-116,-93,-59,12,64,25,121,-35,-4,-99,-49,-103,62,7,54,83,-80,-45,-11,-10,-80,79,104,114,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-53}, 137), com.pp.gossiphub.Guard.d(new byte[]{-51,-39,-89,-42,97,91,115,49,-3,-33,-68,-117}, 153)) : tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,100,14,-86,-95,-85,-52,59,72,96,109,-27,-126,-36,-126,39,31,95,120,127,60,-37,-4,-41,120,16,81,21,-78,-101,-78,-42,17}, 145), com.pp.gossiphub.Guard.d(new byte[]{-120,-127,99,74,62,73,-59,-62,-88,-112}, 206));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,42,64,24,83,29,-70,-119,-70,-34,19,87,112,106,-12,-107,-19,-111,54,45,-18,13,-86,-123,-86,-50,15,71,96,77,-28,-124,-61,65,96,57,18,61,90,-77,-38,-2,-11,119,16,114,-44,-13,-108,-24,-112,40,49,45,75,-116,-54,-17,-13,103,1,66}, 67), com.pp.gossiphub.Guard.d(new byte[]{50,-1,-35,-80,-124,102,64,42,76,-58,-49,-89,-99,39,105,3,34}, 116))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{26,-12,-57,-89,-83,118,81,34,11,-46,-59,-81}, 118), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{89,37,29,-23,-45,-81,-118,106}, 43), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-92,-7,23,-125,-121,-113,97,125,82,56,24}, 70), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{100,44,13,-29,-61,-95}, 42), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-51,-59,-87,-120,97,64,38,0,-88,-117,-22}, 142), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,127,14,-86,-83,-85,-52,22,-120,39,64,-106,4,-93,-60,45,64,24,95,29,-70,-125,-70,-34,21,87,112,106,52,-45,-12,-10,112,9,80,13,-85,-90,-86,-49,20,71,96,90,-28,-123,-22,65,96,57,36,61,91,-100,-38,-1,-19,-73,86,115,77,-13,-108,-53,-112,40,35,45,74,-112,-54,-18,-17,-87,-120,-21}, 145), com.pp.gossiphub.Guard.d(new byte[]{-1,-77,-97,122,83,62,24,-14,-108,-127,-99,126,68,111,72,-83,-18,-92,-123,122,92,103,39,-26,-57,-90,-111,114,14,17,112}, 188)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{120,5,-20,-57,-89,-105,124,31,45,7,-29,-125,-72,-97}, 87), com.pp.gossiphub.Guard.d(new byte[]{114,15,-30,-55,-83,-99,122,25,45,22,-6,-36,-2,-125,122}, 93), com.pp.gossiphub.Guard.d(new byte[]{14,51,61,23,-13,-109,-88,-113}, 33), com.pp.gossiphub.Guard.d(new byte[]{-71,-58,-95,-36,112,88,62,64,-3,-40}, 150),
                com.pp.gossiphub.Guard.d(new byte[]{-120,-80,-128,106,71,45,19,-81,-3,-41,-77,-45,104,79}, 167), com.pp.gossiphub.Guard.d(new byte[]{-73,-45,-73,-127,117,28,51,21,-14,-128,-91,-98,121,4,40,0,-26,-120,-75,-112}, 152), com.pp.gossiphub.Guard.d(new byte[]{10,32,2,-10,-64,-17,-66,-102,127,19,58,10,-74,-38,-66,-104,58,71,38}, 37), com.pp.gossiphub.Guard.d(new byte[]{103,70}, 20)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-55,-84}, 186);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-91,-128}, 214).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-10,-33,-85,-97,114,81,52,25,-10,-63,-1,-105,96,93,62,5,-5,-62,-88,-102,101,73,55}, 31);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-28,-39,-70,-127,119,78,36,22,-31,-51,-77}, 108))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-12,-40,-32,-38,105,81,51,25,-13,-108}, 157) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-98,-124,-125,108,69,31,34,1,-68,-53,-77,-99,119,81,118}, 164) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-96,-116,60,6,53,13,-25,-51,-89,-64}, 201) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{14,33}, 35), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{60,1,-29,-101,-11}, 73));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-9,-82,-62}, 171))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{-74,-56,-91,-103,118}, 153)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{123,34,78}, 39))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{19,-8,-47}, 126));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-16,-33,-75,-100,102,64,40}, 147));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{21,-15}, 103))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-76,-23,7,-109,-109,-110,100,70,56,8}, 86), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{89,85,54,11,-29,-106,-112,-102,116,91,63,21,-81,-4,-88,-115,111,83,104}, 27)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{95,64,104,58,107,45,25,-8,-36,-70,-108}, 189), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{107,43,13,-81,-13,-81,-80,-118,61,20,13,55,-80}, 37), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,75,95,58,1,-49,-61,-89,-114}, 214), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{1,-27,-43,-82,-126,121,68,20,2,-32,-52,-94,-71,103,81,33,0,-19,-59}, 114), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{43,-21,-59,-91,-27,-34,82,114}, 99)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{44,-22,-58,-92}, 100)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{116,16,62,-37,-1,-16,-70,64,97,3,40,-63,-20,-116}, 53)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-127,-101,-77,84,114}, 192)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-25,-108,53,37,49,86,-120,-50,-21,-60,-85,74,111,66,-25,-127,-56,-124,37,18,33,71,96,-2,-102,-41,-101,60,37,56,81,-66}, 23), com.pp.gossiphub.Guard.d(new byte[]{59,-7,-46,-67,-99,50,99,53,30,-5,-60,-66,-114,110}, 119)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{23,53,-34,-15,-103}, 91)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-120,21,59,-25}, 106) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-76,-12,-77,-100,117}, 148) : com.pp.gossiphub.Guard.d(new byte[]{-31,-89,-98,115,88,47}, 193)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-26,-92,71,119,11,55,-59}, 198)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-69,-54,-17,-41,103,0,100,4,-91,-99,-95,-58,-47,-66,93,122,110,-6,-97,-24,-105,49,52,52,85,-70}, 205), com.pp.gossiphub.Guard.d(new byte[]{126,46,14,-20,-51,-86,-58,78,65,58}, 44))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-79,-64,-103,-31,-99,58,26,58,95,-89,-41,-16,-37}, 195), com.pp.gossiphub.Guard.d(new byte[]{-21,-99,-77,83,112,25}, 185))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-15,101,3,68,2,-89,-114,31,-66,-37,46,91,124,71,-8,-111,-47,-107,50,11,50,86,-105,-49,-24,-59,108,12,71,9,-82,-97,102,-123,34,48,-30,1,-90,-79,-34,-6,-5,123,29,70,24,-79,-120,-75,-46,53}, 40), com.pp.gossiphub.Guard.d(new byte[]{-127,-107,125,3,10,13,-26,-49,-23,-92,110,69,32,10,-16,-57,-78}, 209))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-81,-17,-114,-72,66,124,12}, 143));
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
                com.pp.gossiphub.Guard.d(new byte[]{-84,-19,46,-117,-117,-118,107,72,51,11,-16,-103,-30,-63}, 78) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-24,37,-122,-127,-127,117,75,34,5,95,-41,-7,-26,-37,58}, 73) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-128,-105}, 160) + tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-45,52,-97,49,86,-82,-50,-21,-45,107,12,100,8,-95,-104,-91,-62,4,66,103,88,-33,-2,-101,-18,-101,60,44,56,81,-73}, 85), com.pp.gossiphub.Guard.d(new byte[]{-9,-56,64,70,52,8,-29,-6,-98,-111,-109,120,81,60,28}, 198)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-115,-54,-17,-62,103,0,109,4,-91,-100,-95,-58,-49,-66,93,122,126,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-6,110,10,65,11,-84,-74,-88,-63,57,69,98,78,34,-63,-26,-56,-98,58,59,59,92,-73,24,-73,-48,6,-108,51,84,-65,-48,-24,-23,109,11,84,10,-81,-106,-89,-64,35,-98}, 205), com.pp.gossiphub.Guard.d(new byte[]{-105,-126,121,89,106,40,-21,-45,-81,-109,97,3,5,0,-19,-6,-51,-3,-38,59,127,33,8,-2,-60,-84,-50}, 206))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-8,118,19,66,19,-76,-103,-80,-56,5,-115,44,77,-97,-55,-17,-20,102,3,108,3,-91,-86,96,-65,-40,10,92,124,125,-7,-98,-7,-106,50,51,51,84,-95,16,-81,-56,63,76,109,84,-23,-114,-64,-122,35,28,35,69,-122,-64,-103,-10,-99,59,54,58,95,-96,23,-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-31,-24,100,5,93,1,-90,-96,-34,-5,-47,-69,90,127,80,-9,-111,-46,-108,53,53,49,85,-85,36,-83,-54,35,74,111,87,-25,-128,-33,-124,36,37,-31,-57,31,-72,-115,-68,-35,37,89,126,86,-10,-109,-21,-109,52,31,-16,15,-88,-72,-84,-52,1,73,110,70,33,5,-92,-59,13,-127,32,121,100,-3,-102,-27,-102,63,18,-9,22,-77,-110,-77,-44,46,80,105,70,45,-52,-19,-17,105,14,98,6,-93,-120,-93,-60,63,-128,-8,-65,-112,121,72,122,-103,62,18,54,82,-109,-45,-12,-28,112,8,73,-51,-20,-115,-35,-119,47,32,38,67,-86,3,-94,-57,38,127,25,90,28,-67,-84,-71,-33,16,-106,53,82,-122,-46,-9,-49,111,8,101,12,-84,-85,-87,-50,47,70,96,64}, 57),
                    com.pp.gossiphub.Guard.d(new byte[]{-99,-99,49,81,44,26,-28,-38,-82,-54,110,73,42,3,-91,-56,-86,-127,100,78,76,59,14,-68,-44,-76,-39,97,88,35,7,-76,-46,-79,-110,127,90,32,25,-84,-46,-81,-99,38,45,18,4,-12,-125,-27,-77,101,123,91,56,17,-69,-15,-68,-127,48,22,55,17,-1,-35,-90,-48,96,92,109,14,-7,-59,-66,-101,98,6,2,5,-18,-57,-78,-64,-117,127,95,124,15,-11,-103,-71,-108,98,92,34,18,-26,-44,-2}, 211))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-25,-106,51,11,51,84,-80,-48,-23,-47,109,10,101,-54,-23,-114,-46,-122,34,47,35,68,-96}, 25), com.pp.gossiphub.Guard.d(new byte[]{-20,-72,-104,126,95,52,88,-36,-45,-84}, 190))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,122,26,-65,-106,-73,-48,42,84,117,90}, 41), com.pp.gossiphub.Guard.d(new byte[]{-17,-87,-127,98,68}, 174))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,68,-25,-128,-19,-124,36,47,33,70,88}, 170), com.pp.gossiphub.Guard.d(new byte[]{95,87,53,10,-3}, 28)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-9,-47,-71,-102,124,110,36,10,-30,-56,-85,-103,107,68}, 150), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{48,19,-20,-15,-93,-115,102,79}, 81), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-48,-68,-88,98,90,63,22,-4}, 61), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{123,90,59,40,-28,-48,-78,-127,119,66,56,48,-6,-62,-89,-114,100}, 26), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{123,90,59,40,-30,-38,-65,-106,124,110,53,23,-2}, 26), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-84,-117}, 215);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,103,76,23,14,-30}, 204), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{60,19,-20}, 87), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-75,-105,126,68,62,14,-7,-10,-87,-109}, 208), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-61,-89,-107,103,91,62,30,-48,-54,-84,-107,120}, 151), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{47,14,-8,-62,-68,-116}, 78), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{86,45,34,-7,-61,-86,-112,106,82,50}, 63), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-81,-56,-32,-7,101,2,125,-62,-31,-122,-86,-66,-37,44,91,125,126,56,-41,-16,-13,116,21,69,17,-73,-88,110,-115,42,25,42,79,-97,-57,-32,-30,100,5,106,-63,-32,-71,-85,-67,-38,43,90,126,121,-9,-112,-3}, 203), com.pp.gossiphub.Guard.d(new byte[]{124,39,15,-24,-37,-94,-58,105,75,36,11,-17,-128,-39,-73,-113,111,79,116}, 44)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,98,17,-74,-112,-82,-53,45,75,108,86,-24,-127,-24,69,100,5,112,1,-90,-95,-34,-5,-5,123,28,97,24,-80,-79,-75,-46,59,82,118,125,-17,-120,-11,86,-85}, 148), com.pp.gossiphub.Guard.d(new byte[]{29,11,-23,-55,-82,-121,41,100,46,5,-32,-54,-80,-121,59,0}, 79)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,127,12,-83,-108,-87,-50,0,70,99,92,-29,-123,-58,-128,-39,54,93,123,118,-6,-97,-32,87,118,19,100,19,-76,-114,-80,-55,47,77,106,84,-22,-113,-26,71,102,3,81,3,-92,-111,-96,-8,-1,125,26,115}, 143), com.pp.gossiphub.Guard.d(new byte[]{24,12,-20,-62,-93,-120,36,111,43,2,-27,-15,-51,-72}, 74)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,109,-31,-122,-86,-66,-37,3,91,124,70,56,-41,-16,-32,116,20,89,17,-74,-114,110,-115,42,13,42,79,-73,-57,-31,-6,100,4,69,-63,-32,-72,-103,-67,-38,4,90,127,71,55,-42,-13,-29,115,21,86,16,-87,-128,109,-116,45,44,41,78,-83,-58,-29,-52,99,4,127,0,89,-82,29,-68,-35,31,89,127,122,-10,-109,-5,-109,52,15,48,73,-101,-51,-22,-43,106,15,65,7,-96,-115,-92,-60,15,65,102,64,30,-70,-69,123,-102,63,62,55,80,-67,-44,-11,-64,113,22,90,-50,-19,-118,-14,-118,47,4,39,65,-126,-60,-26,-58}, 164),
                com.pp.gossiphub.Guard.d(new byte[]{73,85,54,22,-5,-36,-10,-108,52,84,51,28,-11,-113,-94,-124,111,78,36,26,-19,-121,-94,-116,118,70,33,21,-20,-26,-98,-78,-110,111,85,121,1,-8,-61,-89,-44,114,81,50,31,-6,-64,-71,-62}, 28)));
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
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-114,112,102}, 194));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{100,90,40,20,-1,-34,-6,-80,92}, 32), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-117,-117,123,69,40,15,-87,-31,-125,-58,102,75,51,11,-28,-60,-98}, 207)));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,120,19,-76,-113,-80,-55,42,77,106,84,-22,-113,-6}, 150), com.pp.gossiphub.Guard.d(new byte[]{40,-21,-57,-85,-126,106}, 107)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,6,53,82,-84,-46,-9,-47,111,8,114,12,-83,-124,105,-120,33,20,37,66,-67,-62,-25,-25,-97,56,5,60,92,-99,-39,-2,-33,118,18,89,19,-76,-119}, 120), com.pp.gossiphub.Guard.d(new byte[]{3,21,-21,-53,-88,-127,43,102,32,11,-30,-56,-74,-127}, 81)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-67,-60,-27,-62,97,6,0,62,91,-119,27,-70,-33,40,87,112,74,-12,-107,-13,-111,54,16,46,75,-94,11,-86,-49,29,71,97,110,-28,-123,-29,65,96,57,24,61,90,-92,-38,-1,-48,119,19,113}, 199), com.pp.gossiphub.Guard.d(new byte[]{-51,-55,-78,-128,118,3,35,65,-10,-2,-46,-76,-104,59,72,60,28,-14,-45,-72,-44,120,87,40,94}, 136))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-94,-47,-10,-48,110,11,109,11,-84,-106,-88,-63,40,-123,36,69,-69,-63,-26,-59,-98,58,49,59,92,-126,-40,-16,-15,-69,-102,-3}, 212), com.pp.gossiphub.Guard.d(new byte[]{-122,-106,118,84,53,2,-25,-61,-85,-59,36,7}, 212)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,28,43,76,-74,-56,-31,-57,101,2,124,2,-89,-114,31,-66,-37,46,91,124,71,-8,-111,-47,-107,50,11,50,86,-105,-49,-24,-59,108,12,71,9,-82,-97}, 110), com.pp.gossiphub.Guard.d(new byte[]{127,41,15,-17,-52,-91,-57,74,76,39,6,-20,-46,-91}, 45)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{98,1,34,-49,-54,-16,-119,-93,95,127,15,49,-44,-13,-118,-72,92,113,26,53,-53}, 35).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{116,32,0,-26,-57,-84,-64,-103,127,84,48,30,-2}, 38) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-22,-105,48,11,52,85,-107,-47,-10,-41,110,10,75,11,-84,-127,-88,-64,11,69,98,91,34,-63,-26,-9,-98,59,3,59,92,-67,-40,-16,-15,-75,84,117,119,-15,-105,-62,-114,43,3,43,76,-73,-56,-31,-57,101,2,109,2,-89,-97,-33,-8,-43,124,29,79,25,-65,-80,118,-107,50,29,50,86,-105,-49,-24,-43,108,12,77,9,-82,-69,102,-123,34,5,34,71,-65,-1,-104,-11,92,-77,-18,-68,-108,114,81,39,21,-2,-101}, 26), com.pp.gossiphub.Guard.d(new byte[]{-110,-111,103,18,26,21,-10,-114,47,108,-87,10,10,7,-23,-46,-92,-121,119,2,0,4,18,-9,-45,-4,-45,78,92,52,18,-15,-57,-75,-98,59}, 213))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{25,-22,-55,-85,-125,93}, 106), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{8,-7,-40,-76,-110,79}, 123), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{124,28,125,-39,-8,-111,-16,-107,50,12,50,87,-72,15,-82,-53,9,75,109,100,-24,-127,-23,-123,34,29,34,71,-107,-1,-103,-48,-100,61,2,57,95,-112,-42,-13,-52}, 156), com.pp.gossiphub.Guard.d(new byte[]{28,108,47,-21,-48,-24,-90,101,70,33,16,-15}, 45)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{110,-115,42,13,42,79,-73,-57,-32,-51,-92,67,100,100,-32,-72,-77,-67,-38,52,90,127,70,-9,-112,-64,-108,52,63,49,86,-73,-50,-22,-21,107,12,113}, 78), com.pp.gossiphub.Guard.d(new byte[]{76,-49,-53,-80,-101,39,103,38,7,-26,-47,-78}, 108)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-38,103,0,123,4,-91,-91,-95,-58,-44,126,27,67,27,-68,-121,-72,-47,17,85,114,93,50,25,-80,-55,8,77,106,67,-22,-113,-6,-121,32,26,36,69,-84,-63,-26,-32,-98,59,35,59,93,-98,-40,-15,-41,-75,84,117,84,-15,-106,-16,-114,43,4,-30}, 42), com.pp.gossiphub.Guard.d(new byte[]{33,-27,-51,-81,-99,97,74,35,69,-84,-10,-84,-115,105,114,87,41,25,-1,-102,-99,-103,110,69,124}, 109))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,6,66,102,109,31,-72,-110,-68,-35,36,89,126,98,-10,-110,-39,-109,52,46,48,73,-79,-51,-22,-58,-86,73,110,85,-26,-125,-6,-125,36,38,32,121,70,-3,-101,-36,-102,63,16,55,81,-104,-44,-11,-54}, 69), com.pp.gossiphub.Guard.d(new byte[]{96,35,43,23,-21,-39,-5,-74,112,91,50,24,-26,-47}, 33)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,30,47,73,-118,-52,-20,-11,105,14,121,6,-93,-126,99,-126,39,22,95,121,122,-4,-99,-19,67,-72}, 114), com.pp.gossiphub.Guard.d(new byte[]{122,42,6,-32,-52,-25,-109,107,80,42,14,-69,-128}, 44)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-86,-119,44,102,7,36,-88,-34,-65,-100,125}, 206), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-62,-106,50,63,51,84,-71,-48,-24,-27,-83,76,109,68,-23,-113,-64,-122,34,59,35,68,-65,-64,-103,-8,93,124,29,108,25,-65,-80,-74,-45,35,-109,50,87,-87,-49,-24,-2,108,12,85,9,-82,-103,-90,-61,52,-125,34,71,-92,-1,-104,-29,-100,61,10,57,94,-88,-42,-13,-30,-77,82,119,88,-17,-119,-54,-116,45,45}, 25), com.pp.gossiphub.Guard.d(new byte[]{-43,-33,-81,-99,101,22,48,12,-29,-37,-93,-107,124,14,34,2,-85,-45,-90,-99,117,6,39,11,-10,-52,-91,-64,-101,123,75,53,24,-1}, 155));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,120,9,-82,-103,-90,-61,3,67,100,89,-32,-72,-71,-67,-38,51,90,126,117,-9,-112,-19,84,115,20,87,16,-87,-122,-83,-54,57,74,111,125,39,-58,-29,-36,99,4,106,0,89,-84,28}, 140), com.pp.gossiphub.Guard.d(new byte[]{-37,-1,-106,-79,93,97,20,80,-38,-32,-127,-93,72,97,12,44}, 151)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,52,81,118,81,-18,-117,-4,-117,45,40,40,65,-91,4,100,-125,36,46,32,121,105,-3,-102,-28,-102,62,39,55,81,-110,20,-77,-44,62,80,105,80,-19,-118,-29}, 84), com.pp.gossiphub.Guard.d(new byte[]{-5,-82,-99,100,89,56,17,-77,80,81,82,47,109,34,2,-1,-61,-89,-99,98}, 186)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{53,31,-30,-39,-79}, 84), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-39,-91,-99,105,83,47,10,-22,-6}, 171), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-7,-59,-67,-119,115,79,42,10,-37}, 139), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-76,-123,100,72,38,58}, 199), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{31,-24,-53,-91,-115,94}, 108), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{110,84,46,24,-20,-34,-71,-101,77}, 28), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{35,12,-17,-63,-87,-77}, 80), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{100,85,52,24,-10,-21}, 23), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{44,5,-9,-37,-89,-97,115,69,57,0,-32,-12}, 88), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-121,-76,-128,117,86,43,19,-27,-20,-98,-115,-84,59,118,17,40,-73,-29,-91,-112,114,70,52,80,-89,-20,-72,-123,103,78,105,30}, 167) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{112,83,-73}, 91), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-85,-117,100,66,102,35,-24,-52,-93,-107,105,113,89,125,56,-14,-55,-87,-108,118,79,117,18,-6,-64,-94,-124,46}, 140));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{1,-15,-52,-91,-116,107,78,112}, 113) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,112,21,-77,-84,-78,-41,46,-113,46,75,-103,-53,-20,-39,104,0,65,-59,-28,-123,-60,-127,38,8,94,122,123,59,-38,-1,-54,119,16,66,20,-75,-75,-79,-42,39,-114,45,74,-98,-54,-17,-40,103,1,68,4,-91,-118}, 152), com.pp.gossiphub.Guard.d(new byte[]{15,18,-8,-35,-88,-97,57,84,56,17,-4,-38,-13,-108,120,66,60,26,-93}, 95)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,19,32,121,64,-3,-102,-36,-102,63,0,55,81,-110,-44,-11,-38,113,23,66,14,-85,-108,107,-118,47,50,39,65,-126,-60,-27,-9,-95,64,25,103,29,-70,-95,-70,-34,21,87,112,110,-12,-108,-43,95,-66,-127}, 99), com.pp.gossiphub.Guard.d(new byte[]{-30,-74,-128,120,86,54,7,-29,-53,-21,-122,96,75,34,8,-10,-63,-19,-52,47}, 180)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{47,-59,-53,-31,-104,-82,73}, 97).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-106,124,86,54,46,-9,-50,-93,-120,127}, 183), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,30,80,105,105,45,-52,-19,-3,105,15,64,6,-93,-118,-93,-59,6,64,25,110,-35,-4,-99,-12,-103,63,48,54,82,-117,-45,-12,-49,112,9,104,-51,-20,-115,-4,-119,47,32,38,67,-77,3,-94,-57,44,127,24,99,-36,-5,-100,-33,-104,49,30,53,82,-95,-46,-9,-27,-81,78,107,68,-21,-115,-50,-120,33,33,37,65,-89}, 83), com.pp.gossiphub.Guard.d(new byte[]{-45,-46,-65,-108,48,67,39,14,-23,-59,-71,-116,40,66,62,21,-19,-47,-89,-123,32,112,76,125,18,-12,-50,-7,-103,116,66,60,2,-10,-100}, 148)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{94,34,20,-20,-62,-86,-121,101,127,88,63,16,-7}, 40), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-15,-61,-73,-115,101,75,36,4,32,-7,-36,-79,-98,69,77,49,3,-6,-48}, 135), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{103,85,61,7,-21,-59,-82,-114,86,79,38,11,-32,-5,-77,-119,102}, 17), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{67,34,15,-28,-1,-42,-70}, 36), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{81,52,25,-10,-19,-91,-103,123,66,40}, 54), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{20,-13,-36,-75,-80,126,70,43}, 115), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-18,-125,99,95,106,15,-25,-46,-88,-127,37}, 206));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{42,-25,-59,-88,-100,110,72,34,68,-50,-57,-81,-107,-33,77,73,61,9,-18,-36,-68,-42}, 108)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-23,123,29,94,24,-79,-98,-75,-46,45,82,119,64,47,-50,-21,-22,107,12,94,8,-96,-95,101,-124,37,39,33,70,87,-2,-102,-35,-101,60,46,56,80,-101,-43,-14,-61,114,23,105,-49,-18,-117,-39,-117,44,25,40,64,-127,5,-92,-59,48,65,102,72,30,-69,-69,-69,-36,49,-104,55,80,-128,-44,-11,-62,113,23,78,14,-85,-124}, 62), com.pp.gossiphub.Guard.d(new byte[]{-50,-47,-71,-102,105,92,120,4,-1,-46,-70,-45,123,95,112,13,-21,-53,-93,-103,111,9,56,18,-12,-58,-84,-126,113,72,46,56,94,-4,-100,-80,-97,96,22}, 158)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,116,-16,-119,-47,-115,43,32,-22,9,-82,-107,-90,-61,58,67,100,102,-32,-71,-122,-67,-37,28,90,127,80,-9,-111,-40,-108,53,10,-15,16,-87,-69,-83,-54,52,74,111,64,-25,-127,-60,-124,37,10,-31,2,127,-68,29}, 179), com.pp.gossiphub.Guard.d(new byte[]{88,94,60,26,-20,-62,-65,-54,75,93,62,70,103,36,97,-62}, 17)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,123,2,-90,-83,-33,-8,-30,124,28,93,25,-66,-99,118,-107,51,20,-3,17,-73,-121,116,77,108,13,96,9,-81,-86,-90,-61,43,67,100,95,-32,-71,-85,-67,-37,28,90,127,100,55,-42,-13,-52,115,20,110,16,-87,-100,-83,-53,12,74,111,125,-25,-127,-56,-124,37,61,-31,0,89,-117,-35,-6,-53,122,30,89,23,-80,-99}, 133), com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-66,-118,57,9,119,25,-13,-108,-31,-46,-13,-80,-19,78,-34,-55,-89,-113,106,92,103,54,-23,-59,-83,-62,41,17,31,26,24,-22,-46,-71,-100,49}, 157))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{-83,-103,-100,-106,111,70,116,35,-2,-48,-66}, 154)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-82,-96,107,90,32}, 204)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{85,-75,-107,-10,-42,55,46,12,111,76,-83}, 101), com.pp.gossiphub.Guard.d(new byte[]{-68,-102,-4,-35,63,16,119,87,-74,-109,-12}, 140), com.pp.gossiphub.Guard.d(new byte[]{18,112,86,75,-87,-118,-19,-55,40,9,110}, 34)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-65,-44,-12,-1,113,22,125,14,-86,-95,-85,-52,38,72,97,88,-27,-126,-21,66,97,6,19,62,90,-101,-37,-4,-30,120,16,81,-43,-12,-107,-6,-111,54,16,46,75,-92,11,98,-119,46,13,38,66,-119,-61,-28,-47,96,57,26,61,90,-92,26,-71,-34,2,86,114,116,51,-46,-10,-41,111,8,82,12,-83,-107,105,-120,33,7,37,66,-68,-62,-25,-51,-97,56,3,60,93,-99,-39,-2,-49,118,18,83,-45,-14,-105,-59,-113,40,19,44,77,-106,9,-88,-63,19,69,98,83,-30,-121,-20,-65,-39,26,-107}, 215), com.pp.gossiphub.Guard.d(new byte[]{-106,-100,124,93,34,21,-81,-2,-95,-115,101,10,97,89,-89,-30,-96,-110,106,65,36,64,15,-5,-49,-4,-73,115,90,61,25,-27,-48,-12,-72,119,72,121}, 213)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-2,82,113,22,105,14,-85,-109,-85,-52,33,-120,-17,-47,37,96,34,27,-14,-119}, 21), com.pp.gossiphub.Guard.d(new byte[]{65,-75,-16,-78,-117,98,16,31,2,-20,-62}, 118)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-125,37,8,32,120,88,61,-36,-3,-36,121,30,104,22,-77,-100,115,90,-94,-128,-17,-86,108,85,56,67}, 99), com.pp.gossiphub.Guard.d(new byte[]{105,73,-72,-13,-73,-116,103,19,2,29,-15,-63}, 90)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-27,-106,51,10,51,84,-106,-48,-23,-59,109,10,84,10,-81,-106,-89,-64,2,68,101,76,33,8,115,55,27,-7,-49,-77,-108,125,30}, 25), com.pp.gossiphub.Guard.d(new byte[]{-55,-51,-91,-121,117,73,82,59,93,-52,-41,-69,-105}, 133))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{86,114,83,51,-46,-9,-47,111,8,114,12,-83,-121,-87,-50,57,70,99,99,-29,-124,-7,64,-99,30,31,-4,27,-67,-108,120,-105,48,19,52,85,-83,-47,-10,-57,-82,77,106,69,-22,-114,-49,-121,33,58,36,69,-68,-63,-26,-7}, 182), com.pp.gossiphub.Guard.d(new byte[]{73,-73,-14,-80,-126,122,81,52,80,109,46,111,-52,60,10,13,9,-2,-43,-27,-78,98,78,40,4,22,-22,-60}, 120)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{64,24,121,-35,-4,-99,-5,-103,62,8,54,83,-71,-45,-12,-49,112,9,73,13,-86,-109,106,-117,8,5,-26,5,-93,-118,-94,-58,38,-65,94,123,90,-5,-100,-26,-104,49,30,-11,20,-75,-100,-79,-41,8,78,106,115,-21,-116,-9,-120,33,0}, 160), com.pp.gossiphub.Guard.d(new byte[]{-79,-65,-6,-72,-118,114,89,60,88,117,54,119,-44,32,2,113,52,-18,-41,-66,-52,93,75,37,1,-29,-49,-79,-99}, 128)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-2,-33,-73,86,115,85,-13,-108,-18,-112,41,3,45,74,-75,-54,-17,-17,103,0,125,-60,-31,-94,-29,64,-97,56,59,60,93,-78,-39,-2,-59,118,19,107,19,-76,-97,-80,-55,49,77,106,116,-22,-114,-49,-121,32,4,-28,3,-92,-113,-96,-8,-7,125,27,68,26,-65,-122,-73,-48,51}, 58), com.pp.gossiphub.Guard.d(new byte[]{-7,-57,66,64,50,10,-31,-60,-32,61,126,-65,28,23,19,-1,-35,-93,-97,120,81,115,51,-14,-45,-86,-99,126}, 200))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-66,84,115,27,43,-55}, 180) : com.pp.gossiphub.Guard.d(new byte[]{-51,-7,-121}, 153));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-78,-103}, 146) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{-75,-127,-124,-66,-121,110,28,11,22,-8,-42}, 130) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-26,-60,51,118,48,9,-4,-114,-99,-128,106,68}, 213) : com.pp.gossiphub.Guard.d(new byte[]{-52,-10,-40,-72,-120,114,87,60,88,-57,-38,-76,-102}, 128));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,108,5,-93,-92,-94,-57,46,127,25,90,28,-67,-110,-71,-33,26,86,115,107,51,-46,-9,-34,111,9,74,12,-83,-113,-87,-50,38,-122,37,66,-69,-62,-25,-33,-97,56,15,60,92,-99,-39,-2,-30,118,18,89,19,-76,-82,112,-113,40,56,44,77,-70,-55,-17,-26,102,3,108}, 136), com.pp.gossiphub.Guard.d(new byte[]{-34,-55,-89,-113,106,92,103,54,-28,-35,-82,-121,111,84,31,19,24,-24,-45,-75,-99}, 141)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-16,-6,-79,-100,102}, 146), com.pp.gossiphub.Guard.d(new byte[]{28,16,-9,-50,-86}, 82), com.pp.gossiphub.Guard.d(new byte[]{115,47,60,21,-8,-56}, 33), com.pp.gossiphub.Guard.d(new byte[]{-49,-21,-42,-72,-114,59,121,54,13,-7,-62,-89,-115}, 128)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{24,20,-13,-46,-74}, 86).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{6,28,-15,-38,-75,-101}, 84).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{70,-42,-63,-83,-122,33,109,80,48,24,-27,-101,-108,-116,117,85,51,7,-76,-101,-126,-108,98,92,33,3,-19,-57,-29,-45}, 102));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{110,11,69,11,-84,-125,-88,-63,54,69,99,100,-30,-121,-16,127}, 142) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{108,-117,44,1,40,65,-88,-59,-29,-18,98,7,108,63,88,-83,-36,-4,-3,-71,88,112,69}, 76) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{87,-59,-48,-70,-105,50,124,63,1,-21,-44,-20,11,-84,-68,-88,-63,54,69,99,100,34,-63,-26,-9,-98,59,3,59,92,-125,-40,-16,-15,-75,-32,-95,-118,88,116,111,-114,43,10,43,76,-74,-56,-31,-50,101,1,103,-62,-31,-122,-107,-66,-38,27,91,124,87,-8,-112,-47,-107,50,27,50,86,-99,-49,-24,-14,-84,75,108,68,-24,-128,-63,-123,34,19,34,71,-65,-1,-104,-10,-100,61,4,57,94,-112,22,-75,-46,42,82,119,66,-17,-119,-54,76,107,12,113,8,-95,-104,-91,-62,38,66,102,103,-33,-2,-101,-28,-101,60,7,56,81,-77,-43,-13,-12,-78,81,118,122,-18,-118,-52,75,106,15,84,7,-95,-94,-92,-59,42,65,102,97,30,-69,-116,-69,-35,30,88,113,105,53,-44,-11,-53,113,22,99,14,-86,-85,106}, 119),
                    com.pp.gossiphub.Guard.d(new byte[]{-124,-109,123,80,115,63,-2,-34,-86,-105,45,-52,-20,-39}, 215) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-27,-112,108,2,53,8,26,-66}, 197) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-73,-40,-96,-103,113,87,35,80,-18,-52,-94,-102,110,6,105,28,-17,-61,-85,-60,102,76,53,5,13,-66,-60,-77,-114,104,25,12,5,-18,-4,-112,-45,112,84,60,0,-7,-115,-86,-124,120,9,33,9,-11,-47,-91,-115,118,1,33,42,10,-14,-100,-80,-97,96,24,48,19,-5,-47,-95,-109,101,89,32,0,-93}, 151)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-78,-104}, 132)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-64,-50,-73,-128,105,69,62,73,-58,-46,-85,-121,97,81}, 144), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{19,60,4,-3,-51,-85,-97,44,72,37,25,-31,-62,-94,-60}, 51)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,4,90,126,117,-9,-112,-27,-108,53,12,49,86,-89,-50,-21,-16,107,13,78,8,-95,-77,-91,-62,53,66,103,72,-33,-2,-101,-38,-101,60,62,56,81,-73,-43,-14,-52,-78,81,118,93,-18,-117,-13,-117,44,63,40,64,-121,-59,-30,-53,-94,-119,32,121,81,-3,-101,-36,-102,63,22,55,80,-67,14,115,54,-39,-11,-9,-36,52,29,19,32,-96}, 93), com.pp.gossiphub.Guard.d(new byte[]{-115,-119,114,64,54,67,-42,-45,-95,-79,-115,124,95,47,19,-10,-42,-9,-65,81,20,123,38,-29,-56,-122,-86,36}, 200)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,75,-32,-71,-114,-67,-38,55,90,127,72,-9,-111,-40,-108,53,22,49,87,-113,14,-83,-54,44,74,111,86,-25,-128,-17,68,-85,-20,-92,-104,-117,55,29,-66,-3,8}, 163), com.pp.gossiphub.Guard.d(new byte[]{-118,-122,122,85,122,127,46,-4,-59,-74,-97,119,76,119,59,-16,-64,-69,-99,117,16,-83,-24,31}, 196))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-60,104,0,65,5,-94,-109,-94,-57,63,127,24,118,28,-67,-124,-71,-34,16,-106,53,82,-128,18,-79,-42,26,78,106,108,43,-54,-17,-12,103,1,66,4,-91,-118,-95,-58,-63,126,27,108,27,-67,-66,-72,-47,9,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127}, 43), com.pp.gossiphub.Guard.d(new byte[]{-36,-52,-70,-114,96,92,100,69,-94,-26,-91,-79,-101,111,93,47,31,-71,-12,-66,-107,112,90,32,23,-79,-5,-86,-105}, 138))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{39,98,-109,2,-95,-58,-43,126,26,81,27,-68,-106,-72,-47,40,85,114,102,-14,-106,-41,-113,40,49,-20,11,-84,-125,-88,-63,54,69,98,92,-30,-121,-20,-65,-40,45,92,124,119,-7,-98,-13,-106,51,28,-13,18,-73,-91,-81,-56,61,76,108,107,-23,-114,-17}, 197), com.pp.gossiphub.Guard.d(new byte[]{-6,-79,-58,85,-41,-37,-77,-97,119,74,110,61,-32,-54,-92}, 24)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-49,98,7,126,63,88,-71,-36,-3,-59,121,30,101}, 37), com.pp.gossiphub.Guard.d(new byte[]{82,81,33,13,-24,-64}, 17)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,121,0,88,-109,-35,-6,-28,122,30,95,23,-80,-97,116,-109,53,25,-1,15,-87,-123,118,75,106,15,98,7,-95,-94,-92,-59,44,65,103,88,30,-69,-108,-69,-35,20,88,113,105,53,-44,-11,-54,113,22,97,14,-86,-95,-85,-52,35,72,97,78,-27,-125,-50,-126,39,8,-97,62,91,-119,-37,-4,-55,120,16,87,21,-78,-101}, 131), com.pp.gossiphub.Guard.d(new byte[]{26,28,-30,-42,-27,-42,35,77,39,64,77,-66,95,92,89,58,122,55,26,-26,-39,-79,-121,119,17,0,14,-9,-64,-87,-123,126}, 73))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-86,75,72,69,38}, 138) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{28,-71,-6,59,-104,-121,-105,108,85,49,30,-12,-118,-17,14,-86,-97}, 60) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{51,26}, 19) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,59,66,102,109,31,-72,-94,-68,-36,29,89,126,93,54,-43,-13,-44,-67,81,119,71,52,13,-84,-51,32,73,111,106,-26,-125,-21,-125,36,31,32,121,107,-3,-101,-36,-102,63,36,-9,22,-77,-116,-77,-44,46,80,105,92,-19,-117,-52,-118,47,61,39,65,-120,-60,-27,-3,-95,64,25,75,29,-70,-117,-70,-34,25,87,112,93}, 69), com.pp.gossiphub.Guard.d(new byte[]{-32,-90,-108,96,15,127,77,-29,-51,-22,-37,40,-59,-58,-57,-92,-16,-89,-115,101,124,74,125,44,-9,-37,-73,-40,63,7,117,48,-10,-60,-72,-109,106,7}, 179))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,42,81,118,79,-18,-117,-13,-117,44,60,-24,-77,116,93,13,39,-94,65,102,121,30,-69,-125,-69,-36,49,-104,-1,22,-77,-95,-77,-44,63,80,105,68,-19,-118,-34,-118,46,37,39,64,-78,-60,-28,-27,-95,64,24,117,-35,-4,-99,-33,-103,62,34,54,82,-103,-45,-12,-58,112,9,126,-60}, 84), com.pp.gossiphub.Guard.d(new byte[]{-28,-65,-105,112,67,42,78,-24,-62,-65,-113,123,8,38,70,-13,-59,-81,-117,101,0,107,44,28,-14,-56,-69,-102,108,94,57,27,-76,-6,-106,-47,56,123,60,21,-59,-17,-29,-57}, 180))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,41,66,102,103,31,-72,-109,-68,-36,29,89,126,95,-10,-110,-39,-109,52,46,-16,15,-88,-128,-84,-52,13,73,110,87,-26,-125,-5,-125,36,10,32,121,64,-3,-102,-36,90,121,30,110,22,-77,-82,-77,-43,28,80,105,117,-19,-117,-52,68,-89,-122}, 69), com.pp.gossiphub.Guard.d(new byte[]{59,-23,-39,-93,-113,113,78,40,2,-92,-13,-93,-104,109,122,80,41,92,-56,-9,-118,-42,57,24}, 109)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-13,-99,59,60,58,95,-88,-41,-16,-54,116,21,121,17,-74,-111,-82,-53,11,-117,42,79,-101,7,-90,-61,17,67,101,97,32,-1,-104,-63,-100,60,61,57,94,-65,-42,-13,-54,115,20,97,16,-88,-87,-83,-54,20,-118,41,78,-110,-58,-29,-44,99,5,64,0,89,-74}, 32), com.pp.gossiphub.Guard.d(new byte[]{-2,-94,-108,108,66,58,66,-89,-128,-8,-69,-109,121,73,59,13,-3,-105,-102,-100,119,86,60,2,-11,-113,-123,-120,117}, 168))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-14,-41}, 157), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{57,20,-23}, 82), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{2,-16,-42,-94,-106,104,79,81,1,25,-3,-62,-87}, 102), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{86,59,1,-57,-45,-77,-125,125,80,55,2}, 59), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-88,-106,106}, 156), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,126,19,-75,-74,-80,-55,32,77,107,108,-22,-113,-32,-121,33,40,36,69,-99,1,-96,-7,-45,125,27,92,26,-65,-120,-73,-48,42,84,117,89,-15,-106,-15,-114,43,43,-21,10,-81,-67,-89,-64,53,68,101,92,33,-64,-103,-15,-99,58,5,58,94,-121,-41,-16,-35,116,21,109,17,-75,-117,110,-115,42,62,42,79,-73,-57,-32,-2,100,4,67,1,-90,-118,-34,-6,-15,123,28,110,24,-79,-107,117,-108,53,24,49,86,-65,14,-83,-54,13,74,111,68,-25,-128,-5,-124,37,18,-31,0,89,-124,-35,-5,-4,122,31,111,23,-79,-72,-76,-43,13,81,118,81,46,-51,-22,-2,106,15,120,7,-95,-92,-92,-59,42,65,101,123}, 150), com.pp.gossiphub.Guard.d(new byte[]{-21,-69,-128,117,82,56,1,-76,-59,-73,-125,121,73,39,14,-19,-33,-93,-122,102,7,32,4,-19,-49,-89,-123,46,63,125,53,25,-8,-47,-7,-84,101,78,28,48,-77,-108,-15,-111,98,65,56,2,-1,-124}, 187));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-85,-102,96}, 140), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-1,-47,-88,-113,105}, 145), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-42,-84,-127,106,69,75}, 164), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{-32,-122,-77,67,119,10,34,-42,-24,-113,-111,-65,81,28,25,47,-64,-3,-123,-91}, 169)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{61,-21,-60,-75,-107,125,25,30,5,-7,-40,-12,-68,103,69,35,6,-22,-56,-20,-87,107,71,47,11,-25,-63,-95,-112,106,30}, 127));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{-116,-103,127,69,36,9,-13,-49,-90,-60,97,105,32,19,23,-78,-99,-110,-102,125,88,60,91,-74,-44,-70,-105,50,99,63,12,-27,-56,-72,-53,105,65,45,4,-19,-54,-79,-105,34,72,51,127,17,-13,-48,-94,-38,120,78,54,31,-7,-43,-79,-98,116,16,56,7,-7,-60,-94,-124,41,106,38,8,-30,-56,-94,-122,100,83,87,112,119,-106}, 205)
                + com.pp.gossiphub.Guard.d(new byte[]{-30,-84,-55,113,72,51,69,-27,-47,-89,-63,111,106,74,46,21,-1,-33,-7,-70,118,88,50,24,-14,-42,-76,-125,103,2,109,28,-25,-49,-88,-101,98,6,38,11,-19,-42,-96,-125,-117,62,82,41,9,-70,-42,-66,-111,127,86,61,18,-2,-111,-111,-117,99,68,34,75,-18,-64,-70,-126,101,81,40,26,-94,-50,-82,-1,-86,120,80,62,29,-21,-39,-70,-42,97,91,115,2,-28,-62,-84,-122,108,95,46,74,-16,-57,-78,-108,37}, 171)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{35,-30,-49,-92}, 100)) + com.pp.gossiphub.Guard.d(new byte[]{64,87}, 96) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{22,-73,-12,49,-110}, 54) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{123,81,-4,-58,-83,-120,98,88,47,73,-29,-62,-65,-59,113,80,43,15,-25,-65,-4,-76,-110,122,84,58,29,-69,-106,-123,-107,106,98,48,28,-93,-114,-114,-98,114,90,61,7,-85,-122,-86,-106,35,107,47,20,26,-20,-45,-67,-113,115,86,54,22,-6,-107,-73,-110,96,85,35,65}, 82));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-1,-76,-108,109,89,52,2,-75,-11,-73,-97,120,94,111,70,-51,-18,-89,-117,106,67,42,9,-21,-63,-70,-41,53,9}, 188)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{-19,-81,-114,103}, 175));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,6,43,77,-114,-56,-31,-56,101,3,68,2,-89,-120,-33,-7,-16,124,29,69,-39,-8,-111,-18,-107,50,24,50,87,-94,15,-84,-19,46,-117,42,79,-70,-57,-32,-37,100,5,69,1,-90,-89,-34,-6,-5,123,28,113,24,-80,-69,-75,-46,43,-110,49,86,-102,-50,-22,-20,-85,74,111,76,-25,-127,-51,-124,37,18,33,70,64,62,-35,-6,-62,122,30,71,23,-79,-78,-76,-43,9,81,119,104}, 110), com.pp.gossiphub.Guard.d(new byte[]{-32,-114,-73,64,105,5,62,-87,-2,-126,-76,76,98,10,39,-59,-128,93,94,95,60,112,31,32,-72,-16,-109,-69,81,97,19,37,-43,-21}, 176))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{-65,92,93,94,59}, 159) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{21,17,-15,-45,-95,-99,126,87}, 89) : (days + com.pp.gossiphub.Guard.d(new byte[]{15,10,12,-11,-40}, 47))) + com.pp.gossiphub.Guard.d(new byte[]{103,78}, 71) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-127,-124,-70,-120,116,95,62,83}, 161) : com.pp.gossiphub.Guard.d(new byte[]{120,51,-13,-61,-67,-112,119,66,121}, 88)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-34,-45,-85,-125,57,115,50,15}, 157)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-102,-71,40,107,14,53,-92,-17,-85,-126,101,113,77,56,92,-48,-33,-96}, 202), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-25,113,23,79,-50,-19,-118,-34,-118,47,2,39,64,-70,4,-93,-60,56,64,24,65,29,-69,-68,-70,-33,3,87,113,114,53}, 52), com.pp.gossiphub.Guard.d(new byte[]{-49,-53,-94,-123,-111,109,88,124,16,-1,-64,-8,-108,121,69,61,22,-10,-112}, 131))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,119,-9,-112,-46,84,115,20,68,16,-88,-82,109}, 186) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{69,98,124,-30,-121,-1,127,-98,59,29,59,92,-90,-40,-15,-37,117,18,109,18,-73,-73,-81,-56,53,76,108,109,41,-56,-31,-54,101,3,78,2,-89,-113,-33,-8,-47,124,29,99,25,-66,-119,-74,-45,36,-109,50,87,-123,-49,-24,-35,108,13,116,-55,-24,-127,-23,-123,34,29,34,71,-84,-1,-103,-38,-100,62,30,-7,24,-79,-98,-75,-46,44,82,119,106,-17,-119,-54,-116,45,26,-23,8,-95,-118,-91,-62,61,66,103,127,31,-72,-107,-68,-36,29,-103,56,81,-116,-43,-14,-51,114,23,122,-49,-18,-117,-22,-117,44,22,40,64,-103,-59,-29,-28,-94,65,102,80,30,-69,-86,-69,-36,49,88,113,73,53,-44,-11,-9,113,23,66,14,-85,-125,-85,-52,55,72,97,115,-27,-125,-50,-126,39,63,95,120,66,-4,-99,-9,-103,63,48,54,83,-117,19,-78,-41,5,79,104,93,-20,-116,-53,-119,46,15,-25}, 165),
                com.pp.gossiphub.Guard.d(new byte[]{21,8,22,-19,-99,-73,-98,99,25,43,2,-26,-59,-69,-127,102,66,112}, 65) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{107,14,-20,-34,-82,-123,96,10}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-100,-65,-97,111,81,52,19,-26,-102}, 188)) + com.pp.gossiphub.Guard.d(new byte[]{22,6,21,-27,-41,-15,-103,123,14,34,30,-85,-34,-88,-104,39,103,38,16,-22,-44,-96,-108,-102,62,115,51,12,-70,-37,-67,-101,121,66,117}, 54)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,79,63,88,-117,-36,-3,-46,121,30,104,-42,-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,82,6,-94,-87,-93,-60,30,64,25,97,29,-70,-106,-70,-34,31,87,112,106,52,-45,-12,-28,112,9,126,13,-85,-86,-86,-49,32,-121,-18,-92,103,87,43,23,-31,-21,-37,-3,-78,116,77,112}, 130), com.pp.gossiphub.Guard.d(new byte[]{112,51,27,-25,-37,-83,-97,111,9,6,8,-15}, 49))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,50,54,82,-103,-45,-12,-34,112,9,112,13,-86,-66,-86,-50,5,71,96,122,-28,-123,-3,-127,38,50,94,122,123,-5,-100,-58,88,119,16,108,20,-75,-88,-79,-41,2,78,107,119,-21,-115,-50,70,-87,-120}, 121), com.pp.gossiphub.Guard.d(new byte[]{38,-27,-47,-83,-107,99,85,41,49,25,-67,-9,-66,-125,55,22,121}, 103)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,99,-21,-116,-33,-120,33,14,37,66,-68,2,-95,-58,-6,126,26,81,27,-68,-106,-72,-47,40,85,114,102,-14,-106,-35,-113,40,50,44,77,-75,-55,-18,-54,102,2,67,3,-92,-66,96,-65,-40,8,92,125,74,-7,-97,-42,-106,51,28,-13,-38,80,83,59,7,-5,-51,-65,-113,41,102,40,17,-84}, 174), com.pp.gossiphub.Guard.d(new byte[]{-117,-118,124,78,48,4,-16,-58,-30,-81,111,104}, 202))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{-53,-54,-68,-114,112,68,48,10,-19,-49,-32,-71,-97,116,80,62,30,-73,-104,-121,-102,112,85,32,23,-79,-45,-96,-98,116,12,32,15,-16,-120,-90,-120,97,4,34,1,-11,-55,-55,-65,-119,121,27,55,24,-10,-62,-73,-103,120,74,124}, 138));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{88,113,92,-11,-110,-29,-110,54,55,-17,14,-85,-87,-85,-51,4,72,97,73,-27,-126,-3,-126,39,53,95,121,112,-4,-99,-59,-103,62,8,54,83,-71,-45,-11,-10,112,9,81,-51,-20,-115,-33,-119,46,23,38,67,-88,-61,-27,-22,-96,-73,-3,-79,-109,104,95,112}, 184), com.pp.gossiphub.Guard.d(new byte[]{-63,-51,-81,-84,-101}, 130)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-33,118,19,124,-34,-14,-105,-32,-113,41,44,44,77,-107,9,-88,-63,39,69,98,92,-30,-121,-19,-65,-40,35,92,125,125,-7,-98,-17,86,117,18,68,18,-73,-114,-81,-56,10,76,109,75}, 57), com.pp.gossiphub.Guard.d(new byte[]{-27,-123,-89,37,117,9,42,-48,-125,-122,-92,86,86,125,24,92,-42,-11,-99,-67}, 171))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-81,-58,-29,-52,-82,66,103,80,31,-71,-68,-68,-35,5,-103,56,81,-67,-43,-13,-8,114,23,120,15,-87,-86,108,-117,44,60,40,64,-122,-59,-30,-50,98,7,126,63,88,-79,-36,-4,-3,-71,88,113,90,-11,-109,-34,-110,55,31,47,72,-95,-52,-19,-45,105,14,121,6,-93,-108,99,-126,39,53,95,120,77,-4,-99,-10,-103,63,48,54,83,-68,12}, 201), com.pp.gossiphub.Guard.d(new byte[]{30,26,-29,-109,-90,-98,48,122,61,8,-84,-60,-92,-55,70,72,40,72,-42,-52,-83,-107,32,79,86,50,18,-2,-55}, 86)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-47,-99,58,60,-6,25,-66,-100,-74,-46,31,83,116,89,-16,-120,-55,77,-34,-60,-91,-99,40,-57,-32,-49,100,5,124,1,-90,-116,-34,-6,-29,123,28,103,-40,-9,-112,-6,-108,53,12,49,87,-112,-50,-21,-60,107,12,118,8,-94,-126,101,-124,37,6,33,70,83,-2,-102,-37,91,122,31,94,23,-80,-97,-76,-43,58,81,118,80,46,-51,-22,-28,106,15,79,-57,-26,-125,-63,-125,37,44,32,121,81,-3,-102,-27,-102,63,18,55,81,-110,20,-77,-44,41,80,105,66,45,-52,-19,-3,105,15,64,6,-93,-118,111,66,97,6,21,62,90,-111,-37,-4,-55,120,17,104,21,-78,-76,-78,-41,40,-113,46,75,-97,11,-86,-49,31,71,96,91,-28,-123,-59,-127,38,62,-98,61,90,-73,-38,-2,-11,119,16,101,20,-75,-116,-79,-42,6,78,107,112,43,-54,-17,-3,103,0,117,4,-91,-122,-95,-57,-8,-66,93,122,81,-6,-97,-26,-105,48,5,52,85,-66,-47,-9,-24,110,11,100,11,-81,-115,66,109}, 32)
                        + com.pp.gossiphub.Guard.d(new byte[]{75,108,65,-24,-127,-18,72,100,5,114,1,-89,-98,-34,-5,-29,-69,90,127,83,-9,-111,-34,-108,53,26,49,87,-120,14,-83,-54,28,74,110,111,-25,-128,-21,68,99,4,120,0,88,-109,-35,-6,-44,122,31,102,23,-80,-96,123,-109,52,54,48,73,-90,-51,-22,-9,106,14,79,7,-96,-80,-92,-60,15,65,102,64,-34,-3,-102,-63,-102,63,6,55,80,-89,-44,-12,-13,-79,80,105,123,-19,-118,-5,-118,47,12,39,65,-126,4,-93,-60,41,64,25,97,29,-70,-95,-70,-34,31,87,112,69,52,101,2,25,-1,-63,-85,-86,109,76,43,73,104,1,107,5,-94,-99,-94,-57,48,127,25,80,28,-67,-96,-71,-33,22,86,114,107,-13,-108,-17,-112,41,28,-19,12,-83,-81,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,52,93,123,124,58,107,55,24,-30,-107,52,85,-105,-47,-10,-57,-82,77,106,126,-22,-113,-8,-121,33,34,-28,-77,82,1,12,23,46,-67,92,125,86,-7,-97,-38,-106,51,27,51,84,-67,-48,-23,-41,109,10,117,10,-81,-104,103,-122,35,49,35,68,-79,-64,-104,-33,-99,58,19,-32}, 171),
                com.pp.gossiphub.Guard.d(new byte[]{13,13,-95,-60,-42,-84,-104,127,79,122,43,-9,-40,-94,-43,112,86,38,20,-13,-37,-85,-119,44,68,36,73,-4,-49,-81,-106,36,83,42,14,-18,-6,-112,-3,-91,116,79,121,27,-10,-40,-11,-110,97,87,52,28,-10,-114,-81,-98,100,93,58,13,-89,-57,-87,-120,35,69,32,13,26,-19,-111,-4,-117,104,80,59,30,-8,-46,-8,-45,115,95,52,79,-3,-56,-72,-98,122,9,47,18,-17,-63,-95,-112,34,73,37,45,27,-77,-74,-47}, 67)
                        + com.pp.gossiphub.Guard.d(new byte[]{66,90,116,1,-25,-33,-16,-125,103,91,41,75,-19,-56,-91,-126,38,76,42,9,-25,-62,-76,-74,-111,115,28,52,20,-71,-39,-9,-72,122,90,126,32,-2,-33,-69,-50,105,73,61,3,-22,-51,-21,-58,108,74,48,22,-32,-52,-45,-2,-110,105,73,122,11,-3,-44,-71,-104,121,86,60,21,-11,-53,-18,-69,92,67,37,7,-19,-32,-89,-126,101,3,52,8,-14,-21,-53,-68,-112,59,95,55,14,-2,-60,-70,-102,126,87,63,4,-81,-39,-92,-104,99,10,27,7,-24,-46,-27,-127,109,67,35,12,26,-6,-121}, 22)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-20,-119,-112,120,88,48,51,-14,-43,-80,-48,92,75,57,25,-5,-118,-114,-99,110,66,32}, 186)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-48,-93,-126,101,71,105,93,-66,-60,-31,-125,104,3,59,26,-3,-35,-91,-125,106,66,32,77,-80,-111}, 184));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{99,41,18,-22,-49,-83,-128,100,63,104,52,14,-17,-49,-72,-108,55,114,48,2,-6,-47,-76,-48,39,120,29,4,-28,-60,-84,-81,102,65,36,77}, 39)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{121,68,59,30,-2,-106,-28,-59,125,6,42,3,-86,-57,-20,-42,53,23,6,107,78,-82,-120,-21,-64,55,5,98}, 17));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,112,27,-68,-111,-72,-48,27,85,114,84,50,-47,-10,-6,110,11,124,11,-83,-88,-88,-63,46}, 158), com.pp.gossiphub.Guard.d(new byte[]{43,-21,-55,-74,-127}, 104)));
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
