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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{65,-89,-113,-118,-120,111,11,120,89,-70,-111}, 113));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{15,105,93,-40,-34,-71,-39,42,7,100,67}, 63));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{115,19,53,-73,-21,-105,-72,66}, 61).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{88,122,26,94,-64,-2,-97,-69}, 22) : com.pp.gossiphub.Guard.d(new byte[]{116,10,43,-41}, 38);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{114,86,-96,-37,-37,-66,-36,41,10,107,78}, 66);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{127,88,37,6,-3,-61,-70,-112,98,77,33,31}, 24);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-32,-87,-106,119,74,50,65,-56,-2,-52,-65,-109,105}, 167);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-81,-124,103,7,37,2,-12,-62,-95,-124,99,76,37,44,80,-6,-45,-88,-119,112,72,63,23,-25,-42,-68,-128}, 204);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{103,6,85,-40,-5,-126,-47,-14,-81,-20,77,-51,-56,-66,-128,126,66,102,40,-21,-57,-30,-79,97,113,91,49}, 55);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{123,7,40,-46}, 41);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{31,99,92}, 46);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{13,-22,-42,-72,-122,120,82,38,24,-1,-63,-106}, 121),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{40,-1,-38,-83,-123,127,65,45,83,-60,-44,-94,-122,104,68,47,10,-2,-64,-89,-119}, 123))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-31,-67,-109,115,92,42,78,-7,-61,-21,-100,108,90,46,0,-4,-124,-94,-110,113,0,86,48,9,-7,-36,-88,-112,108,78,120,85,-60,-33,-73,-112,99,74,110,9,-29,-36,-92,-123,103,70,34,69,-27,-51,-90,-63,105,113,77,41,29,-9,-42,-7,-116,127,83,117,27,-11,-44,-72,-109,102,79,33,76,-37,-6,-23,-92,79,118,101,37,-45,-23,-17}, 180))
                            .setCancelable(false)
                            .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-12,-88,-122,122}, 177), (d, w) -> finish())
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
                com.pp.gossiphub.Guard.d(new byte[]{49,86,-91,-50,-22,-31,107,12,121,8,-95,-103,-91,-62,46,66,103,95,31,-72,-76,124,-101,60,23,56,80,-99,-43,-14,-46,-78,81,118,117,-18,-117,-14,-117,44,27,40,64,-121,5,-90,-29,22,-127,32,121,105,-3,-101,-36,-102,63,22,-9,22,-77,-89,115,-110,55,8,47,73,-118,-52,-19,-11,105,14,65,6,-93,-114,99,-126,39,55,95,120,67,-4,-99,-35,-103,62,22,-10,21,-78,-107,-78,-42,23,79,104,123,-20,-116,-53,-119,46,15}, 209),
                com.pp.gossiphub.Guard.d(new byte[]{7,4,-16,-62,-70,-105,102,16,2,1,-23,-55,-21,8,-119,-68,103,36,-9,-53,-76,-111,100,0,88,63,16,-7,-56,-10,-39,104,69,63,22,-15,-64,-14,-41,48,97,33,3,-95,-7,-91,-122,124,7,53,0,-16,-42,-78,-63,103,106,87,57,25,-24}, 87))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{117,20,67,-50,-23,-112}, 37));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-24,-79}, 200) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{19,18,-1,-44,-16,-83,97,66,63,31,-17,-37,-24,-76,115,76,48,6}, 84));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{80,104,73,32,-52,-19,-53,105,14,120,6,-93,-119,-93,-60,63,64,25,89,29,-70,-125,122,-103,62,15,54,82,-107,-45,-12,-63,112,9,91,13,-85,-90,-86,-49,63,71,96,90,-28,-123,-26}, 176), com.pp.gossiphub.Guard.d(new byte[]{70,-69,-15,-111,-91,91,114,21,79,-35,-24,-113,-66,88,108,12}, 119))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-11,-95,-119,97,69,56,2}, 176) : com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-4,-113,40,19,44,77,-120,-55,-18,-43,102,3,122}, 18)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{46,4}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-88,-121}, 202);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-90,-106,117,123,47,3,-17,-57}, 199), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-30,-127,-48,67,102,29}, 178));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{58,89}, 76));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,45,94,123,107,-5,-100,-34,-104,49,30,-11,20,-75,-89,-79,-42,63,78,106,109,-21,-116,-31,72,103,0,64,4,-91,-121,-95,-58,-45,126,27,98,-37,-6,-97,-16,-105,48,17,52,84,-109,-47,-10,-57,-82,77,106,110,-22,-114,-59,-121,32,10,36,69,-68,-63,-26,-54,-98,59,2,59,92,-112,-40,-15,-34,117,19,94,18,-73,-81,111,-114,43,58,43,77,-120,-56,-31,-44,101,3,66,2,-89,-120}, 97), com.pp.gossiphub.Guard.d(new byte[]{100,63,18,-6,-109,-69,-97,48,64,60,77,-17,-39,-81,-120,124,66,102,4,-92,-51,-89,-106,32,126,93,62,19,-18,-44,-83}, 55)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,6,103,-1,30,-69,-99,-69,-36,38,88,113,91,-11,-110,-19,-110,55,55,47,72,-75}, 130), com.pp.gossiphub.Guard.d(new byte[]{-76,-124,-121,-89,87,105,124,27}, 133)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-36,109,10,92,10,-81,-81,-89,-64,45}, 48), com.pp.gossiphub.Guard.d(new byte[]{102,61,20,-4,-111,-103,-127}, 53)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-36,115,20,117,16,-88,-81,-83,-54,35,-118,41,78,-126,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-18,122,31,102,23,-80,-68,-76,-43,58,81,119,98,-18,-117,-45}, 54), com.pp.gossiphub.Guard.d(new byte[]{55,-31,-41,-80,-124,106,14,12,15,-24,-59,-68,-122,115}, 116)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-35,-102,63,18,55,80,-67,-44,-11,-52,113,22,127,-50,-19,-118,-29,-118,47,22,39,64,-85}, 29), com.pp.gossiphub.Guard.d(new byte[]{107,39,30,-4,-57,-85,-112,40,105,39,8,-31}, 47)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{92,118,16,-72,-107,-107,-97,119,73}, 57));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-20,106,15,102,7,-95,-94,-92,-59,5,65,102,109}, 45), com.pp.gossiphub.Guard.d(new byte[]{14,7,-24,-63,-85,-58,68,64,39,16,-28,-45,-52}, 75)));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,76,-27,-126,-3,-126,39,24,95,120,110,-4,-100,-59,-103,62,9,54,83,-92,-45,-11,-4,112,9,111}, 168), com.pp.gossiphub.Guard.d(new byte[]{-64,-50,-67,-98,123,68,56,13}, 144)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-41,-44,-47,112,49,114,13,-114,-113,-82,-21,40,75,72,69,-28,-91,-26,-127,2,3,34,95,92}, 53));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-82,-61,-28,-33,96,57,6,61,90,-120,-38,-2,-25,119,16,107,20,-75,-126,-79,-41,2,78,107,77,43,-54,-17,-64,103,0,122,4,-91,-108,-95,-57,-14,126,27,70,27,-68,-122,-72,-47,50,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127}, 198), com.pp.gossiphub.Guard.d(new byte[]{-28,-87,-117,98,74,48,12,-96,-49,-33,-82,-113,108,85,43,28}, 167)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-75,-10,55,86,83,80,-13,-80,-19,-116,13,14,41,106,-85,-54,-57,-60,103,36,97,0,-127,-126}, 87));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-93,-82,-94,-57,47,127,24,99,28,-67,-81,-71,-34,41,86,115,125,-13,-108,-7,-112,40,35,45,74,-108,10,-87,-50,35,70,98,108,-29,-124,-15,-128,-39,33,-99,60,93,-113,-39,-2,-57,118,18,85,19,-76,-103,112,-115,8,63}, 136), com.pp.gossiphub.Guard.d(new byte[]{89,75,61,22,-30,-48,-12,-78,113,82,63,26,-32,-39,-20,-51,42,101,39,4,-19,-123,-128,-122,116,72,35,58,94,127,58,73}, 26))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,115,0,89,-119,-35,-6,-4,122,31,112,-41,-10,-109,-63,-109,52,1,48,72,-113,-51,-22,-61,-86,75,78,117}, 131), com.pp.gossiphub.Guard.d(new byte[]{2,25,-24,-64,-19,-91,101,10,-85,-18,21}, 81))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,6,61,90,-69,-38,-1,-57,119,16,64,-44,-13,-108,-42,-112,41,0,45,75,-116,-54,-17,-17,103,0,119,-60,-29,-124,-50,-128,-39,50,93,122,121,58,-39,-2,-35,118,19,106,19,-76,-119,-80,-55,29,77,107,116,-22,-113,-10,-121,32,21,36,68,-113,-63,-26,-2,94,125,26,125,26,-65,-121,-73,-48,61}, 128), com.pp.gossiphub.Guard.d(new byte[]{-124,-97,119,80,35,10,-82,-56,-94,-97,111,91,104,6,-90,-45,-91,-113,107,69,96,58,19,-4,-43,-73,-38,120,86,51,86,-27,-43,-96,-127,102,95,61,10,-93}, 212))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,24,49,86,-79,-50,-21,-44,107,12,90,8,-96,-71,-91,-62,61,66,103,80,31,-71,-80,-68,-35,59,-103,56,81,-125,-43,-14,-35,114,23,122,15,-88,-72,-84,-52,7,73,110,80,-26,-126,-61,67,98,6,108,-1,30,-69,-71,-69,-36,12,88,112,123,-11,-110,-28,-110,55,0,47,73,-118,-52,-19,-38,-87,72,97,95,-27,-126,-25,-126,38,39,-97,62,91,-91,-37,-4,-43,120,16,81}, 116), com.pp.gossiphub.Guard.d(new byte[]{5,21,-32,-63,-90,-97,125,74,109,1,-2,-39,-67,-56,101,67,101,5,-9,-126,-83,-123,-98,109,73,124,77,-70,-38,-80,-106,100,84,55,7,-9,-61,-93,-63}, 85))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,97,10,-81,-106,-89,-64,61,68,101,113,-31,-121,-96,-66,-37,34,91,124,73,-8,-112,-37,-107,50,18,-14,17,-74,-119,-82,-54,13,75,108,118,-24,-128,-51,69,100,5,108,1,-89,-104,-34,-5,-50,123,29,94,24,-79,-98,-75,-46,44}, 141), com.pp.gossiphub.Guard.d(new byte[]{-111,-127,-116,109,74,51,9,-2,-54,-8,-109,121,21,58,28,-26,-111,-67,-114,122,78,36,69}, 193))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-123,-1,-103,-48,-100,61,21,57,94,-87,-42,-13,-31,115,20,111,16,-87,-89,-83,-54,35,74,110,101,-25,-128,-38,68,99,4,101,0,88,-106,-35,-6,-53,122,31,103,-41,-10,-109,-19,-109,52,43,48,72,-125,-51,-22,-16,106,14,79,-55,40,11}, 194), com.pp.gossiphub.Guard.d(new byte[]{63,-23,-33,-72,-116,126,88,50,84,-14,-47,-78,-97,122,64,57,66,-91,-124}, 124))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-96,-47,-10,-8,110,11,75,11,-84,-127,104,-121,32,28,36,69,-104,-63,-25,-46,-98,59,39,59,93,-98,22,121,88}, 212), com.pp.gossiphub.Guard.d(new byte[]{13,20,-5,-43,-77,-105,127,23,63,27,-70,-99,-4}, 94)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{90,79,45,16,-14,-40,-95,-99,112,83,37,25,-32,-64,-19,-118,106,67,37,13,-29}, 27) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{75,108,108,-24,-128,-53,-123,34,12,34,71,-66,-1,-104,-9,92,123,28,127,24,-80,-79,-75,-46,5,82,118,113,-17,-120,-27,76,-92,-118,41,78,-83,-58,-30,-23,99,4,113,0,89,-95,-35,-6,-42,122,31,103,23,-80,-68,116,91,114,23,98,15,-88,-70,-84,-51,13,73,110,79,38,-59,-30,-8,98,7,126,63,89,-127,-36,-3,-60,121,30,80,-33}, 171),
                com.pp.gossiphub.Guard.d(new byte[]{23,20,-32,-46,-86,-121,118,0,126,46,13,-68,89,90,91,56,117,36,26,-29,-64,-73,-47,87,78,35,8,-1,-117,-20,-55,79,82,47,1,-31,-48,-30,-55,78,112,30,17,19,-4,-45,-73,-47}, 71))));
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
                com.pp.gossiphub.Guard.d(new byte[]{104,1,110,5,-94,-117,111,-127,38,47,94,122,125,-5,-100,-58,88,119,16,121,20,-75,-116,113,-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-58,-128,-39,23,93,122,103,-6,-97,-26,-105,48,5,-12,19,-76,-120,-80,-55,60,77,107,108,42,14,24,21,-29,-45,-83,-122,117,1,1,47,14,-70,-100,59,92,-65,-40,-15,-55,117,19,76,18,-74,-73,111,-114,43,59,43,77,-114,-56,-31,-56,-91,68,101,80,-31,-122,-128,-66,-37,36,91,125,116,-8,-111,-55,85,116,21,65,-47,70,127,38,2,-30,-50,-115,-120,111,70,102,-123,34,27,34,70,-121,-1,-104,-62,-100,61,60,57,94,-67,22,-75,-46,4,82,119,78,-17,-120,-54,-116,45,11,-23,8,-95,-128,-91,-61,4,66,103,118,31,-72,-103,-68,-36,29,-103,56,81,-68,-43,-14,-51,114,23,96,15,-88,-127,-84,-52,13,73,110,79,-26,-128,-32}, 136),
                com.pp.gossiphub.Guard.d(new byte[]{10,12,-20,-116,-78,-80,-111,105,28,52,8,-71,-42,-78,-127,53,66,58,1,-8,-60,-96,-100,50,12,31,11,-7,-120,-32,-74,119,65,53,11,-28,-41,-97,-97,-115,108,28,122,24,-6,-40,-96,-112,52,71,61,81,-11,-41,-66,-127,99,89,47,73,-17,-58,-85,-128,119,15,98,17,-14,-10,-35,-72,-113,59,28,121,11,-14,-62,-96,-124,51,85,36,25,-21,-53,-66,-52,109,67,59,27,-13,-120}, 68)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-52,101,3,78,2,-89,-112,-33,-8,-39,124,29,101,25,-66,-88,-74,-45,43,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,100,95,-32,-71,-73,-67,-38,51,90,126,117,-9,-112,-54,84,115,21,118,16,-87,-79,-83,-54,52,-118,41,78,-90,-58,-29,-37,99,4,108,0,89,-96,-35,-6,-4,122,31,96,23,-79,-78,116,-109,52,3,48,73,-101,13,-84,-51,47,73,110,89,-26,-125,-47,-125,36,13,32,120,121,61,-34,-37,-18,-71,88,113,115,-11,-110,-5,-110,54,61,47,72,-94,12,-85,-52,34,72,96,109,-27,-126,-21,-126,38,39,-97,62,91,-82,-37,-4,-18,120,17,81,21,-78,-101,114,-111,54,58,46,75,-68,-53,-20,-37,104,0,65,-59,-28,-123,-18,-127,39,18,94,123,78,-5,-100,-52,88,119,16,108,20,-75,-98,-79,-41,8,78,104,72}, 40),
                com.pp.gossiphub.Guard.d(new byte[]{-15,-78,-111,121,16,46,13,-18,-61,-66,-124,125,8,46,21,-91,-41,-73,-112,104,67,75,50,4,-68,-41,-75,-102,115,82,50,85,-32,-36,-14,-64,48,75,43,27,-27,-56,-81,-57,40,106,51,9,-16,-54,-17,-123,101,105,87,62,25,-69,-42,-74,-97,126,88,117,29,-32,-110,-77,-100,96,77,38,9,-17,-124}, 180))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,63,76,109,125,-23,-114,-64,-122,35,12,-29,2,-89,-104,-33,-8,-42,124,29,104,-61,56}, 79), com.pp.gossiphub.Guard.d(new byte[]{105,48,31,-7,-45,-79,-44,122,92,107,80}, 58)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-57,74,109,20}, 169));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{87,-64}, 119) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-62,-81,-124,32,91,95,46,20,-7,-43,-72,-118,115}, 132));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{17,26,-6,-43,-89,-101,127,87,111,42,-28,-33,-69,-122,104,81}, 87), com.pp.gossiphub.Guard.d(new byte[]{114,56,10,-19,-58,-91,-123,109,7,102,73}, 49));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{88,86,55,4,-30,-107,-111,-99,117,88,62,10}, 26), com.pp.gossiphub.Guard.d(new byte[]{-18,-72,-120,55,117,61,17,-16,-39}, 186));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,89,27,-67,-76,-72,-47,57,85,114,77,-14,-105,-59,-113,41,32,44,77,-107,-55,-18,-40,102,3,105,-61,-30,-121,-41,-65,-39,26,92,125,84,-7,-98,-17}, 158), com.pp.gossiphub.Guard.d(new byte[]{-8,-65,-112,121,27,22,16,-5,-46,-72,-122,113,64}, 191)), com.pp.gossiphub.Guard.d(new byte[]{4,115,51,-14,-60,-90,-104,104}, 52));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{8,4,-21,-55,-78,-60,69,78,46,1,11,-9,-45,-69,-37,94,80,43,7,-6,-44,-83}, 73));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{68,50,17,-6,-47,-88,-117,55}, 52) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-68,-53,-19,-24,104,1,89,-59,-28,-123,-40,-127,39,24,94,123,105}, 206), com.pp.gossiphub.Guard.d(new byte[]{-26,-68,-99,101,16,12,6,-24,-49,-96}, 180)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,62,81,119,110,-18,-117,-12,-117,45,36,40,65,-103,5,-92,-59,7,65,103,82,30,-69,-109,-69,-36,39,88,113,99,-11,-109,-34,-110,55,8,47,73,-118,-52,-19,-46}, 84), com.pp.gossiphub.Guard.d(new byte[]{-40,-42,-73,-124,98,21,21,16,-15,-44,-93,-100}, 154)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-66,-53,-20,-41,104,1,65,5,-94,-101,-94,-58,7,127,24,117,28,-68,-73,-71,-34,47}, 206), com.pp.gossiphub.Guard.d(new byte[]{-11,-79,-108,115,91,39,22,-31}, 185)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-100,-56,-32,-26,-91,68,101,113,33,-64,-103,-18,-99,58,4,58,95,-71,-41,-16,-54,116,21,124}, 203), com.pp.gossiphub.Guard.d(new byte[]{54,-7,-62,-87,-39,62,23,4,16,-16,-42,-73,-100}, 125)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{74,88,48,30,-3,-53,-71,-102,54,29,20,49,-2,-48,-77,-124,99,66,34,14,-13,-100,-4,-50}, 30), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,97,-29,-123,-52,-128,-39,49,93,122,69,-6,-97,-7,-105,48,27,52,85,-83,-47,-10,-57,-82,77,106,126,-22,-113,-32,-121,33,40,36,69,-99,-63,-26,-31,-98,59,41,59,93,-108,-40,-15,-23}, 166), com.pp.gossiphub.Guard.d(new byte[]{84,89,59,0,-14,-47,-91,-48,78,74,32,5,-27}, 23)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,18,68,100,101,-31,-122,-111,126,-99,58,3,58,95,-90,-41,-16,-59,116,20,95,17,-74,-75,110,-115,42,62,42,79,-72,-57,-31,-28,100,5,106,-49,46,49}, 71), com.pp.gossiphub.Guard.d(new byte[]{54,-31,-62,-80,-126,104,63,89,60,17,-2,-55,-9,-42,57}, 101)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,-126,122,70,54}, 215));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{102,51,73,-60,-50,-92,-105,101,81,59}, 43));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,67,-84,-61,-28,-45,96,57,0,61,90,-100,-38,-1,-48,-73,86,115,99,-13,-107,-42,-112,41,0,-19,12,-83,-71,105,-120,33,20,37,66,-67,-62,-25,-25,-97,56,5,60,92,-99,-39,-2,-33,118,18,89,19,-76,-119,112,-113,40,21,44,77,-75,-55,-18,-2,102,2,73,3,-92,-76,96,-65,-40,8,92,125,74,-7,-97,-42,-106,51,28}, 105), com.pp.gossiphub.Guard.d(new byte[]{45,-28,-46,-72,-38,86,86,59,31,-5,-47,-13,-75,112,93,42,29,-83,-118,-21,-90,96,75,34,8,-10,-63}, 126)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-42,-128,-40,25,93,122,85,54,25,-72,-47,60,85,115,126,-14,-105,-32,-113,40,19,44,77,-115,-55,-18,-33,-90,69,98,112,34,-63,-26,-19,-98,59,2,59,92,-98,-40,-15,-50,117,19,84,18,-73,-104,-81,-55,0,76,109,82,41,-56,-31,-34,101,3,78,2,-89,-65,-33,-7,-16,124,29,117,25,-66,-119,-74,-45,11,83,116,79,-16,-119,-10,77,108,13,122,9,-82,-104,-90,-61,47,67,101,108,-32,-71,-114,-67,-37,28,90,127,78,55,-42,-13,-31,115,20,97,16,-87,-118,-83,-53,12,-118,41,78,-104,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-47,-70,89,126,98,-10,-109,-28,-109,53,48,48,73,-90}, 112), com.pp.gossiphub.Guard.d(new byte[]{-16,-94,-110,33,84,80,126,15,-7,-35,-88,-100,107,95,118,18,-11,-34,-73,-126,60,15,62,31,-27,-56,-81,-102,40,1,102,23,-31,-62,-82,-107,105,114,91,125,16,-14,-39,-68,-106,100,83}, 164)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-17,-101,-73}, 151));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,83,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-32,73,104,1,126,5,-93,-92,-94,-57,31,127,24,98,28,-67,-72,-71,-34,47}, 152), com.pp.gossiphub.Guard.d(new byte[]{-7,-121,-90,53,103,22,38,-59,-7,-127,-87,94}, 184)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,52,88,113,72,-11,-110,-28,-110,55,14,-17,-63,45,96,42,4,-18,-35,-90,-127,96}, 91), com.pp.gossiphub.Guard.d(new byte[]{80,90,52,30,-19,-42,-79,-112,52,28,114,-111,54,2,46,75,-78,-53,-20,-34,104,1,120}, 28))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-107,50,31,50,87,-82,-49,-24,-17,108,13,120,9,-82,-103,102,-121,2,49,-30,-92,110,120,82,52,15,-13}, 117) : com.pp.gossiphub.Guard.d(new byte[]{127,55,31,-5,-33,-90,-100,51,-48,-41,-30,-81,78,107,64,-21,-116,-9,-120,33,36,37,66,-79,-62,-25,-34}, 58));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{48,26}, 85) : com.pp.gossiphub.Guard.d(new byte[]{70,45}, 36);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{57,7,-26,-22,-72,-110,124,86}, 88), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-50,-92}, 171).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{104,45,16,-20,-44,-66,-112,112,19,38,30,-80,-22,-96,-118,96,66,57,1}, 59) : com.pp.gossiphub.Guard.d(new byte[]{-116,45,6,41,78,-71,-58,-29,-26,99,4,115,0,89,-96,29,-68,-35,55,89,126,73,-10,-109,-29,-109,52,15,-16,15,-88,-73,-84,-51,52,73,110,85,-26,-126,-59,67,98,7,121,63,89,-126,-36,-4,-3,121,30,76,22,-78,-77}, 108)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,57,84,117,76,-15,-106,-51,-114,43,30,43,76,-73,8,-89,-64,22,-124,35,68,-122,-64,-103,-36,-99,58,11,58,94,-97,-41,-16,-23,116,21,109,-47,-16,-119,-31,-115,43,44,42,79,-99,-57,-31,-18,100,5,106,1,-89,-108,30,-67,-38,35,90,127,86,-9,-111,-54,84,115,20,123,16,-87,-98,-83,-54,52,74,111,68,-25,-128,-11,-124,36,47,33,70,91,-2,-101,-12,91,122,31,77,23,-80,-123,-76,-43,54,81,119,104,46,-51,-22,-63,106,15,118,7,-96,-107,-92,-59,46,65,103,88,30,-69,-108,-69,-33,61}, 87), com.pp.gossiphub.Guard.d(new byte[]{-30,-89,-122,122,78,36,75,-24,-52,-68,-112,99,64,42,67,-57,-49,-89,-77,-105,110,84,123,92,-71,-6,-74,-104,114,88,50,82,-16,-34,-74,-102,100,65,46,68}, 177)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{87,80,54,30,-5,-36,-82,-106,50,-47,-10,-6,110,11,124,11,-84,-101,-88,-64,1,-123,36,69,-80,-63,-25,-44,-98,59,43,59,93,-110,24,-73,-48,44,84,117,76,-15,-106,-56,-114,43,13,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105}, 26), com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-78,-112,52,117,62,30,-15,-37,-89,-125,107,11,6,6,-17,-56,-26,-118,106,3,15,8,-18,-10,-45,-76,-122,126}, 152))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{37,1,-15,-46,-66,-123,120,112,38,4,-24,-50,-107,-117,125,69,36,9,-31}, 86), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{32,6,-12,-47,-93,-102,101,115,35,3,-19,-51,-104,-124,112,70,33,14,-28}, 83), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{47,-17,-63,-95,-61,77,111,97,127,51,-12,-46,-78,-105,112,66,50,86,117,18,70,18,-73,-128,-81,-55,10,-116,43,76,-69,-56,-32,-19,101,2,84,2,-90,-85,-33,-8,-51,-68,91,124,101,-8,-111,-24,-107,51,44,50,87,-121,-49,-24,-45,108,12,85,-55,-24,-128,-20,72,100,4,105,-63,-32,-71,-110,-67,-38,37,90,127,72,55,-42,-13,-21,115,21,92,16,-87,-127,-83,-54,53,74,111,66,39,-58,-29,-15,99,4,113,0,89,-84,-35,-5,-4,-70,89,126,92,-10,-109,-21,-109,52,1,48,72,-119,13,-84,-51,12,73,110,95,-26,-125,-24,-125,37,38}, 103), com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-122,100,0,112,16,92,-68,-17,-69,-119,56,95,63,17,-16,-42,-68,-47,114,90,44,15,-32,-50,-22,-120,122,66,39,69,-80,-114,-9,-103,32,107,81,125,14,-2,-55,-83,-105,101,83}, 164)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-18,-84,-128,102,2,14,38,57,-66,95,92,89,58,116,49,25,-1,-40,-67,-119,119,17,-80,-55,27,77,106,91,-22,-113,-6,-121,33,34,-28,3,-92,-118,-96,-8,-13,125,26,105,26,-66,-77,-73,-48,10,84,117,77,-15,-106,-51,78,109,10,121,10,-82,-93,-89,-64,18,68,100,105,33,-64,-103,-8,-99,59,60,58,95,-114,-41,-16,-53,116,21,126,17,-73,-88}, 166), com.pp.gossiphub.Guard.d(new byte[]{10,8,-28,-6,-98,-110,-70,93,26,-69,-8,53,-106,-109,-104,124,83,37,25,-31,-55,-19,-114,126,72,43,4,-30,-122,-74,-112,98,91,50,64,9,-9,-50,-75,-103,118,92}, 66))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-102,-70,51,-46,-9,-43,111,8,115,12,-83,-65,-87,-50,53,70,98,99,35,-62,-25,-54,-97,57,48,60,93,-75,-39,-2,-55,118,19,124,19,-75,-74,-80,-55,60,77,107,108,42,100,33,9,-17,-56,-83,-103,103,1,-96,-7,-28,125,26,101,26,-65,-110,-73,-48,39,84,116,117,49,-48,-23,-36,109,11,64,10,-81,-65,-89,-63,14,-124,35,68,-71,-64,-104,-45,-99,58,46,58,94,-107,-41,-16,-59,116,21,109,17,-74,-121,110,-115,42,14,42,78,-113,-57,-32,-16,100,4,69,-63,-32,-71,-116,-67,-37,26,90,127,109,-9,-112,-22,-108,52,45,49,87,-120,14,-83,-54,36,74,111,86,-25,-128,-23,-124,36,37,-31,2,127,-118,29,-68,-35,40,89,127,124,-10,-109,-61,-109,53,58,48,73,-66,13,-84,-51,22,73,110,89,-26,-126,-37,-125,36,54,32,121,64,-3,-101,-60,90,121,30,125,22,-77,-124,-77,-44,59,80,105,94,45,-52,-20,-64,-92,72,96,77,37,-60,-27,-50,97,6,1,62,91,-84,27,-70,-33,7,87,113,120,-12,-107,-3,-111,54,17,46,75,-90,11,-86,-49,29,71,96,85,-28,-123,-16,-127,39,24,-98,61,90,-79,-38,-2,-11,119,16,122,20,-75,-116,-79,-42,39,78,106,107,-21,-116,-5,72,103,0,67,4,-91,-114,-95,-58,-63,126,27,108,-37,-6,-97,-50,-105,49,52,52,85,-96,-47,-9,-24,-82,77,106,68,-22,-113,-10,-121,32,9,36,68,-123,0}, 213),
                com.pp.gossiphub.Guard.d(new byte[]{99,59,23,-1,-112,-128,-96,33,12,6,3,-25,-63,-86,-113,127,65,99,1,-18,-51,-49,-78,-104,104,94,54,0,-72,-33,-65,-111,113,64,114,5,-8,-54,-18,-113,121,73,40,5,-19,-121,-81,-122,107,77,98,-125,0,11,-98,-84,-119,114,89,50,20,-18,-106,-95,-107,99,18,37,24,-18,-38,-19,-97,123,69,61,72,-77,-117,-16,-60,119,75,44,5,12,-66,-55,-77,-37,104,92,55,7,-13,-37,-12,-121,122,84,112,31,-17,-61,-87,-121,43}, 52)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-60,-102,62,57,55,80,-89,-44,-11,-54,-79,80,105,125,45,-52,-19,-46,105,14,121,6,-93,-114,-93,-59,10,64,25,110,29,-69,-74,-70,-33,7}, 29), com.pp.gossiphub.Guard.d(new byte[]{8,52,-43,-11,-117,-41,48,21,7,38,-62,-31,-97,-67,90}, 92)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,55,49,87,-126,-50,-21,-61,107,12,119,8,-95,-121,-91,-62,45,66,103,95,31,-72,-107,124,-101,60,44,56,81,-66,-43,-13,-2,114,23,79,15,-88,-109,-84,-51,31,73,111,106,-26,-125,-37,67,-86,-11,-91,-77,-101,122,78,58,23,-80}, 116), com.pp.gossiphub.Guard.d(new byte[]{60,-15,-45,-88,-102,121,77,120,54,-14,-40,-67,-99,50,25,4,10,-30,-56,-85,-103,107,68,97}, 127))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,71,-12,-107,-20,-111,54,40,46,75,-76,-53,-19,-18,104,1,110,5,-93,-82,-94,-57,56,-65,94,123,111,59,-38,-1,-17,119,17,82,20,-75,-100,113,-112,41,2,45,74,-76,-54,-17,-48,103,1,72,4,-91,-122,-95,-58,-63,126,27,108,27,-68,-122,-72,-47,50,-107,52,85,-76,-47,-9,-24,110,11,90,11,-83,-88,-88,-63,46}, 183), com.pp.gossiphub.Guard.d(new byte[]{-26,-72,-126,104,5,8,10,-31,-60,-82,-84,-101,61,120,62,14,-8,-47,-69,-123,53,18,115,53,-16,-35,-86,-99}, 169))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,12,72,97,78,-27,-126,-15,-126,39,30,95,120,122,-4,-99,-14,89,120,17,67,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-43,-119,46,25,38,67,-74,-61,-28,-10,-96,127,24,78,-36,-5,-100,-33,-104,49,28,53,82,-78,-46,-10,-9,111,8,82,-52,-21,-116,-15,-120,33,25,37,66,-102,-62,-26,-19,-97,56,40}, 75), com.pp.gossiphub.Guard.d(new byte[]{55,-6,-52,-94,-64,-80,112,81,53,21,-1,-103,-101,-106,98,84,56,28,-11,-111,-10,-49,91,93,40,10,-2,-52,-69}, 100))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,21,61,91,-106,-38,-1,-54,119,17,94,20,-75,-83,-79,-42,48,78,107,110,43,-54,-17,-62,103,1,72,4,-91,-115,-95,-58,-63,126,27,116,27,-67,-66,-72,-47,36,-107,52,85,-66,-47,-10,-57,110,10,65,11,-84,-114,104,-121,32,48,36,69,-78,-63,-25,-34,-98,59,20}, 128), com.pp.gossiphub.Guard.d(new byte[]{118,56,28,-31,-44,-16,-82,109,89,37,29,-17,-119,-114,-117,105,68,48,10,-20,-58,-32,-113,-97,115,89,55}, 53))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,105,1,-89,-110,-34,-5,-50,123,29,82,24,-79,-87,-75,-46,44,82,119,114,47,-50,-21,-58,107,13,68,8,-95,-119,-91,-62,61,66,103,72,31,-71,-70,-68,-35,40,-103,56,81,-70,-43,-14,-37,114,22,93,15,-88,-118,108,-117,44,16,40,64,-103,-59,-29,-28,98,7,91,63,89,-102}, 132), com.pp.gossiphub.Guard.d(new byte[]{-127,-118,106,69,55,11,-17,-57,-97,-82,-100,114,94,54,89,-5,-37,-71,-122,113,87}, 199)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-50,117,19,84,18,-73,-81,-81,-56,11,76,109,64,41,-56,-31,-15,101,2,125,2,-89,-89,-33,-8,-36,-68,91,124,106,56,-41,-16,-32,116,21,124,17,-74,-112,-82,-53,5,75,108,65,-24,-127,-7,-123,34,60,34,71,-65}, 56), com.pp.gossiphub.Guard.d(new byte[]{-2,-119,-65,95,121,104,32,-45,-20,-128,-90,81,1,102,127,61,-46,-15,-106,-81,87,113,3,47}, 173)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,39,1,-29,-55,-116,-117,110,73,103,-122,35,28,35,69,-122,-64,-103,-63,-99,58,61,58,95,-78,23,-74,-45,3,83,116,79,-16,-119,-55,-115,42,10}, 17), com.pp.gossiphub.Guard.d(new byte[]{-101,-68,99,69,39,13,-64,-57,-94,-123,35,113,36,20,10,-18,-99,-101,-114,115,93,61}, 205))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-96,-109,114,85,55,89,-83,-114,-76,-15,-109,120,19,43,10,-19,-51,-75,-109,122,82,48,93,-96,-127}, 200)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-8,-108,53,12,49,86,-65,-50,-22,-31,107,12,83,8,-96,-89,-91,-61,28,66,103,94,31,-72,-113,124,-101,60,24,56,81,-87,-43,-14,-34,114,23,110,15,-88,-86,-84,-51,50,-119,-32,-79,86,77,43,13,-25,-26,-95,-72,-97,52}, 23), com.pp.gossiphub.Guard.d(new byte[]{5,27,-29,-60,-70,-113,97,12,15,15,-1,-63,-92,-125,37,12,21,50,-23,-49,-47,-69,-70,125,92,59,80}, 83))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-125,102,70,110,92,-67,-59,-2,-126,107,2,47,68,-66,-99,-1,-34,51,22,118,80,-77,-104,-17,-19,-54}, 185)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,3,111,3,-92,-98,-96,-7,-58,125,26,100,26,-66,-89,-73,-48,43,84,117,64,49,-48,-23,-5,109,10,101,10,-81,-105,-89,-64,12,68,101,74,-31,-122,-128,-66,-37,3,91,124,70,56,31,2,16,-8,-42,-75,-125,113,66,103}, 41), com.pp.gossiphub.Guard.d(new byte[]{28,26,-3,-35,-14,-78,127,66,35,24,-30,-62,-66,-112,40,15,18,0,-24,-58,-91,-109,97,114,23}, 86))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{76,55,22,-15,-45,-123,-15,-46,104,21,55,28,-73,-48,-71,-102,115,95,55,1,-4,-50,-73,-99,99,66,36,29,-32,-58,-91,-114}, 36)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,98,-26,-125,-17,-125,36,30,32,121,70,-3,-102,-28,-102,62,39,55,80,-85,-44,-11,-64,-79,80,105,123,-19,-118,-27,-118,47,23,39,64,-116,-60,-27,-54,97,6,0,62,91,-125,-37,-4,-58,-72,87,112,98,-12,-108,-33,-111,54,31,46,74,-115,-53,-20,-61}, 169), com.pp.gossiphub.Guard.d(new byte[]{117,49,20,-14,-101,-107,-97,126,94,53,28,-11,-33,-14,-78,127,66,35,24,-30,-62,-66,-112}, 63))));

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
                ? (com.pp.gossiphub.Guard.d(new byte[]{33,27,-13,-44,-78,-37,87,86,60,18,-84,-107,-127,-99,126,88,61,6,-6,-56,-88,-53,75,74,43,2,-11,-42,-28,-53,67,77,44,127,57,-4,-47,-66,-119,57,109,57,26,-6,-41,-72,-105,117,16,-83,-18,47,-116,-123,-123,41,100,40,1,-20,-54,-22,-24,64,80,79,100,93,-52,-21,-6,-75,80,103,118,52,-16,-34,-69,-97,48,89}, 96) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{63,30,-65,-4,57,-102,-7,-70,98,95,57,16,-77}, 31) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-63,-82,108,94,46,5,-32,-124,-118,-90,59,0}, 203) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,42,46,74,-127,-53,-20,-58,104,1,120,5,-94,-74,-94,-57,62,127,24,84,28,-67,-110,-71,-33,26,86,115,107,41,18}, 113), com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-98,115,78,52,13,-94,-105}, 191)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,18,50,87,-81,-49,-24,-64,108,13,116,9,-82,-96,-90,-61,60,-125,34,71,-78,-1,-104,-56,70,-69,90,127,64,-9,-112,-64,-108,52,63,49,86,-65,-50,-21,-45,107,13,86,-56,47,-58,-30,-61,-93,66,103,65,31,-72,-126,-68,-35,55,89,126,73,-10,-109,-45,-109,52,9,-7,-27}, 117), com.pp.gossiphub.Guard.d(new byte[]{-47,-47,-91,-101,114,85,111,34,-30,-49,-96,-48,41,105,36,18,-20,-46,-90,-62,41,17,31,26,24,-22,-46,-71,-100,56,120,56,25,-19,-102,-40}, 149)) +
                com.pp.gossiphub.Guard.d(new byte[]{37,-13,-46,-5,-64,-81,78,29,16,51,-54,-103,-82}, 100) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{3,98,-125,0,61,-98,-3,-66,110,83,53,28,-73}, 35) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-127,-18,-84,-98,110,69,32,68,-54,-26,-5,-64}, 139) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,66,-119,-61,-28,-50,96,57,0,61,90,-114,-38,-1,-58,119,16,92,20,-75,-102,-79,-41,2,78,107,115,43,-54,-17,-38,103,0,82,4,-91,-92,-95,-58,-10,126,27,67,-37,-6,-97,-51,-105,48,5,52,84,-109,-47,-10,-57}, 105), com.pp.gossiphub.Guard.d(new byte[]{-10,-74,-97,120,67,33,84,-46,-47,-78,-97,122,64,57}, 186))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-62,111,8,90,12,-83,-84,-87,-50,14,70,99,123,35,-62,-25,-40,-97,56,19,60,92,-105,-39,-2,-35,118,19,124,19,-75,-68,-80,-55,38,-115,44,77,-77,-55,-17,-8,102,2,67,3,-92,-70,-96,-8,-7}, 50), com.pp.gossiphub.Guard.d(new byte[]{58,-31,-64,-88,-128,96,3,45,20,-12,-65,-35,-79,-103,122,84,53,1,-71}, 105))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{73,117,22,44}, 27));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{49,-45,-8,-111,-68,92}, 125));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,52,94,123,67,-5,-100,-61,-104,49,8,53,82,-93,-46,-9,-56,111,8,99,12,-84,-88,-87,-50,62}, 97), com.pp.gossiphub.Guard.d(new byte[]{49,-7,-43,-71,-127,119,87,53,80,-55,-53,-84,-104,126,88,44,27}, 120))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-27,-95,-107,97,70,113,61,-22,-64,-72}, 182), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-87,-63,-25,-46,-98,59,14,59,93,-110,-40,-15,-23,117,18,108,18,-73,-78,111,-114,43,2,43,77,-114,-56,-31,-50,101,3,66}, 196), com.pp.gossiphub.Guard.d(new byte[]{32,-23,-53,-94,-106,33,109,90,48,8}, 102)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,107,63,89,-112,-36,-3,-56,121,31,92,22,-77,-85,-77,-44,46,80,105,108,45,-52,-19,-60,105,15,64,6,-93,-116,-93,-59,0,-128,95,120,81,-4,-99,-14,-103,63,58,54,83,-77,19,-78,-41,41,79,105,114,-20,-116,-51,-119,46,60,38,66,-125}, 130), com.pp.gossiphub.Guard.d(new byte[]{18,31,-3,-48,-92,-122,96,74,108,38,-17,-57,-67,-57,73,99,2}, 84))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-44,-63,-89,-99,49,127,1}, 149), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{98,37,14,-25,-127,-21,-1,-77,120,82,46}, 37), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-44,125,27,86,26,-65,-120,-73,-48,42,84,117,95,-15,-106,-16,-114,43,37,-21,10,-81,-122,-89,-63,14,68,101,67,33,-62,-65,-54,93,124,29,85,25,-66,-80,118,-107,50,36,50,86,-105,-49,-24,-61,108,13,85,9,-82,-104,102,-123,34,54,34,70,-121,-1,-104,-11,-100,61,4,-10,24,-79,-80,-75,-46,59,82,119,66,-17,-120,-40,76,107,12,92,8,-95,-106,-91,-62,61,-126,33,70,87,-2,-102,-37,-101,60,62}, 64), com.pp.gossiphub.Guard.d(new byte[]{124,57,15,-1,-63,-94,-111,37,105,44,6,-28,-128,93,94,105,60,124,59,20,-3,-105,-104,-102,96,19,2,4,-30,-52,-90,-116,127,78,46}, 44))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-122,35,34,35,68,-85,-64,-103,-10,-99,58,4,-6,25,-66,-97,-74,-45,43,83,116,107,-16,-120,-55,77,108,13,114,9,-82,-117,102,-123,34,8,34,71,-65,-1,-104,-57,-100,61,4,57,94,-89,22,-75,-46,0,-110,49,86,-104,-50,-21,-46,107,12,78,8,-95,-121,101,-124,37,4,33,71,120,-2,-101,-54,-101,60,29,56,80,-111,21,-76,-43,56,81,118,81,-18,-117,-4,-117,44,5,40,64,-127,-59,-30,-53,98,4,100,-1,30,-69,-85,-69,-35,30,88,113,88,-11,-110,-52,-110,55,15,-17,14,-85,-100,-85,-52,55,72,97,78,37,-60,-27,-9,97,6,15,62,91,-72,-37,-3,-2,-72,87,112,76,-12,-107,-32,-111,55,40,-18,13,-86,-103,-86,-49,54,71,96,98,-28,-123,-6,-127,39,24,94,123,84,-5,-99,-44,-104,49,14,-11,20,-75,-89,-79,-42,48,78,107,68,-21,-115,-50,72,103,0,80,4,-92,-94,97,-128,-39,27,93,123,118,-6,-97,-9,-105,48,11,52,85,-121,-47,-9,-30,110,11,83,11,-84,-106,-88,-63,43,69,99,100,-30,-121,-33,127,-98,59,41,59,92,-87,-40,-16,-9,117,18,123,-56}, 102),
                com.pp.gossiphub.Guard.d(new byte[]{32,-26,-44,-74,-128,103,87,98,0,-20,-13,-98,-69,-103,122,78,44,10,-14,-59,-11,-46,51,85,36,25,-21,-53,-19,-114,110,70,38,31,-87,-122,-121,-111,122,2,32,64,15,-14,-36,-78,-37,117,75,120,22,-11,-63,-67,-123,115,69,53,79,-9,-62,-71,-103,42,69,33,4,-29,-53,-73,-122,34,74,37,38,94,-23,-45,-5,-113,119,84,56,21,-2,-108,-97,-109,100,94,44,6,-83,-118,-21,-72,124,70,103,4,-16,-48,-73,-115,111,83,5}, 105)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,4,74,111,126,-25,-128,-19,-124,37,29,-31,0,89,-117,-35,-6,-60,122,31,112,23,-79,-76,-76,-43,58,-111,-8,-115,69,76,63,3,-86,-122,-24,-87,103,66,37,7,-94,-114,-32,-115,-111,126,87,62,14,-80}, 77), com.pp.gossiphub.Guard.d(new byte[]{-106,-122,107,17,30,0,-7,-115,46,107,-88,9,1,9,-11,-47,-91,-115,118,1,1,42,10,-14,-100,-112,-97,96}, 212))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-22,110,10,65,11,-84,-122,-88,-63,56,69,98,66,-30,-121,-18,-65,-40,34,92,125,82,57,-40,-15,-29,117,18,123,18,-74,-67,-81,-56,18,76,109,84,-23,-114,-46,-122,34,41,35,68,-98,0,23,30,63,-16,-38,-71,-110,117,88,56,16,-19,-122,-26,-40}, 49), com.pp.gossiphub.Guard.d(new byte[]{-4,-79,-109,104,90,57,13,-72,-10,-78,-104,125,93,114,89,-48,-19,-94,-116,111,64,39,6,-26,-62,-65,-48,48,10}, 191))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-51,124,29,101,25,-66,-106,-74,-45,43,83,116,95,48,-49,-24,-8,108,12,65,9,-82,-122,102,74,-92,67,100,83,-32,-71,-128,-67,-38,28,90,127,64,-9,-111,-46,-108,53,26,49,87,-126,-50,-21,-44,-85,74,111,78,-25,-128,-6,-124,37,10}, 63), com.pp.gossiphub.Guard.d(new byte[]{70,86,54,20,-11,-62,-18,-95,101,72,47,7,-5,-62,-26,-82,97,90}, 20))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{11,8,2,-20,-55,-77,-113,107,67,99,53,-32,-46,-47,-73,-109,123,28,122,86,-72,87,112,89,-12,-108,-33,-111,54,0,46,75,-78,-53,-20,-63,-88,71,96,78,-28,-123,-3,-127,38,10,94,122,113,-5,-100,-31,88,119,16,74,20,-76,-77,-79,-42,61,-114,-27,-66,100,69,61,65}, 44), com.pp.gossiphub.Guard.d(new byte[]{-34,-34,-82,-43,51,112,58,20,-15,-37,-89,-125,107,11,29,8,-6,-55,-81,-117,99,4,98,78,-96,-34,-35,-66,-109,110,84,45,88,-43,-41,-69,-44,59,96,62,31,-5,-121}, 152))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-122,35,5,35,69,-122,-64,-103,-63,-99,58,5,-6,25,-66,-94,-74,-46,25,83,116,67,-16,-119,-15,-115,43,52,42,79,-74,-57,-32,-43,-85,67,100,103,-32,-71,-106,-67,-38,28,90,127,80,-9,-112,-19,-108,52,63,49,86,-112,-50,-21,-34,-85,74,111,125,-25,-128,-11,-124,36,37,33,70,108,62,-35,-6,-41,122,30,85,23,-80,-102,-76,-43,44,81,118,71,46,-51,-22,-51,106,14,79,7,-96,-77,-92,-59,60,65,102,109,30,-70,-69,123,42,-11,-39,-82,-42,82,85,62,23,-30,-112,47,72,-75,-52,-19,-44,105,14,64,6,-93,-116,110,-126,39,38,95,120,116,-4,-99,-59,89,120,17,69,-43,-12,-107,-13,-111,54,16,46,75,-95,-53,-20,-41,104,1,65,5,-94,-101,109,-127,38,26,94,122,113,-5,-100,-10,-104,49,8,53,82,-78,18,-79,-42,9,78,107,107,-21,-116,-24,-120,33,25,-27,4,-91,-110,-95,-58,-64,126,27,100,27,-67,-66,-72,-47,9,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127,114}, 102),
                com.pp.gossiphub.Guard.d(new byte[]{22,24,-67,-34,-70,-108,57,72,50,4,-26,-35,-96,-122,98,16,46,8,-7,-55,-71,-54,74,68,34,7,-9,-124,-121,-125,117,65,16,12,24,-11,-43,-87,-115,121,91,58,89,-76,-63,-73,-126,117,91,110,61,-32,-54,-77,-55,79,70,43,0,-9,-125,-93,-108,116,112,19,49,19,-4,-45,-73,-40,60,22,20,16,-77,-5,-107,-48,36,14,9,9,-3,-61,-86,-115,39,111,1,68,-21,-57,-77,-123,-59}, 95)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,46,68,101,93,-31,-122,-86,-66,-38,17,91,124,65,56,-41,-16,-39,116,20,95,17,-74,-128,-82,-53,50,75,108,65,40,8,102,-123,34,11,34,71,-92,-1,-103,-36,-100,61,18,-7,24,-79,-105,-75,-46,44,82,119,93,-17,-120,-13,-116,45,45,41,78,-65,6,-91,-62,5,66,103,103,31,-72,-100,-68,-35,37}, 71), com.pp.gossiphub.Guard.d(new byte[]{126,62,14,-75,-10,-78,-100,49,31,111,40,-1,-55,-72,-126,41,108,34,16,-20,-57,-90,-62,72,100}, 56))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,125,4,-92,-81,-95,-58,-47,126,27,98,27,-68,-119,-72,-48,27,85,114,108,50,-47,-10,-41,110,10,75,11,-84,-124,104,-121,32,9,36,68,-113,-63,-26,-16,-98,59,2,59,92,-116,-40,-15,-16,117,18,121,-46,-15,-106,-36,78,109,10,123,10,-81,-105,-89,-64,61,68,100,111,-31,-122,-96,-66,-38,23,91,124,73,56,31,4,26,-5,-57,-5}, 135), com.pp.gossiphub.Guard.d(new byte[]{-18,-79,-102,104,77,120,36,-9,-61,-79,-45,80,80,51,4,-5,-35,-20,-51,42,123,45,20,-14,-54,-74,-122,34,9,18,48,17,-23,-107}, 189))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{88,113,99,-11,-109,-52,-110,54,55,47,72,-91,3,-85,-52,59,72,96,97,-27,-126,-18,-126,38,39,95,120,79,60,-37,-4,-43,120,17,104,21,-78,-76,-78,-41,58,79,104,83,-20,-115,-14,73,104,1,83,5,-94,-109,-94,-57,62,127,24,109,-36,-5,-100,-33,-104,49,33,53,83,-108,18,-79,-42,55,78,106,107,-21,-116,-28,72,103,0,100,4,-92,-91,-95,-58,-32,126,27,98,-37,-6,-97,-12,-105,49,56,52,85,-67,-47,-10,-47,110,11,89,11,-84,-81,-88,-63,44,-123,36,69,-78,-63,-26,-31,-98,59,42,59,93,-104,-40,-15,-34,-75,86,83,102,49,-48,-23,-12,109,10,117,10,-81,-81,-89,-64,55,68,100,101,33,-64,-104,-7,93,124,29,69,25,-65,-70,-74,-45,59,83,116,79,-16,-119,-28,-115,43,44,-22,9,-82,-95,-90,-61,19,67,101,102,-32,-71,-114,125,-100,61,63,57,94,-69,-42,-13,-52,115,21,92,16,-87,-117,-83,-54,53,74,110,119,39,-58,-29,-49,99,4,126,0,89,-82,-35,-5,-4,-70,89,126,88,-10,-110,-45,-109,52,21,48,72,-119,13,-84,-51,32,73,110,89,-26,-125,-12,-125,36,13,32,120,121,-3,-102,-13,64}, 184),
                com.pp.gossiphub.Guard.d(new byte[]{-39,-57,-87,-105,117,77,43,23,-94,-58,-95,-78,-101,61,79,58,12,-4,-104,-79,-97,121,81,32,82,-13,-43,-87,-127,127,73,107,38,-20,-34,-94,-118,37,102,58,18,-32,-45,-52,-2,-46,60,121,53,22,-21,-61,-10,23,-108,-89,114,3,-11,-36,-70,-126,126,78,106,0,-26,-121,-9,-59,112,66,50,65,-31,-15,-57,-87,-107,118,95,99}, 138)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-2,-111,55,34,46,75,-93,-53,-20,-41,104,1,83,5,-94,-91,-94,-57,42,-65,94,123,84,-5,-100,-26,-104,49,30}, 20), com.pp.gossiphub.Guard.d(new byte[]{-53,-55,-92,-115,112,84,99,49,-32,-42,-38}, 137))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,82,-31,-122,-128,-66,-37,36,91,125,116,-8,-111,-55,-107,51,56,50,87,-96,15,-82,-53,25,75,108,89,-24,-128,-57,-123,34,11}, 164), com.pp.gossiphub.Guard.d(new byte[]{7,17,-32,-58,-66,-126,106,14,30,13,-3,-49}, 85))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-11,-104,48,59,53,82,-68,-46,-9,-36,111,8,116,12,-83,-108,-87,-50,55,70,98,99,-29,-124,-15,64,-97,56,21,60,93,-91,-39,-1,-24,118,19,122}, 27), com.pp.gossiphub.Guard.d(new byte[]{108,44,21,-95,-44,-48,-2,-88,111,94}, 36))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{42,78,-81,9,102,66,-56,-62,-73,-113,99,119,30,26,19,-24,-55,-80,-120,55,126,52,6,-15,-35,-93,-48,36,14,2,28,-18,-60,-23,-72,102,72,32,8,-92,-126,33,70,101,-2,-101,-30,-101,60,19,56,81,-92,-43,-13,-12,-78,81,118,120,-18,-118,-53,-117,44,7,40,64,-127,-59,-30,-45,-94,65,102,76,30,-69,-106,-69,-36,41,-104,-121,-90,53,-44,-11,-64,113,23,68,14,-85,-69,-85,-51,2,-120,39,64,-97,-60,-27,-48,97,7,56,-2,29,-70,-67,-70,-33,32,87,112,89,-12,-108,-43,-111,53,11,-60}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{-97,57,21,-14,-37,-6,-97,-12,-105,48,11,52,85,-66,-47,-10,-35,-82,77,106,125,-22,-114,-55,-121,32,23,36,68,-123,1,103,12,7,-13,-33,-5,-69,117,84,112,86,117,18,73,18,-73,-114,-81,-56,39,76,108,107,-23,-114,-17,70,-88,-102,-29,2,-89,-127,-33,-7,-16,124,29,106,25,-66,-99,-74,-45,53,83,116,79,-16,-119,-57,-115,42,3,-22,9,-82,-126,-90,-62,3,67,100,116,-32,-72,-71,125,57,-11,-33,-85,-97,110,22,122,84,-48,-35,-72,-98,124,14,98,76,-40,-49,-69,-98,98,6,6,11,-22,-52,-31,-49,-33,89,88,49,8,-70,89,126,91,-10,-110,-45,-109,52,42,48,72,-119,13,-84,-51,34,73,110,88,-26,-126,-37,-125,37,38,-32,-98,-114,109,80,34,90,121,30,123,22,-77,-118,115,62,-2,-45,-92,-50,91,77,39,31,-20,-120,39,64,-93,-60,-27,-35,97,6,23,62,88,-72,49}, 127) +
                com.pp.gossiphub.Guard.d(new byte[]{123,29,112,-42,55,17,6,17,-31,-60,-76,-48,76,65,36,2,-84,-118,41,78,-95,-58,-29,-37,99,5,94,0,88,-103,29,-68,-35,53,89,127,112,-10,-109,-63,-109,53,58,48,73,-90,-51,-21,-32,-86,73,110,104,-26,-125,-22,-125,36,31,32,121,119,-3,-102,-13,-102,62,53,55,80,-118,20,123,-110,55,31,47,73,-118,-52,-19,-60,105,14,111,-58,52,20,115,82,-79,-119,-97,62,91,-70,-37,-4,-58,120,17,100,21,-77,-76,114,-111,54,58,46,75,-78,-53,-20,-47,104,0,75,5,-94,-68,-94,-57,46,127,24,99,28,-67,-118,121,-104,49,51,53,82,-93,-46,-10,-3,111,8,108,12,-83,-108,-87,-50,55,-122,37,66,-69,-62,-25,-34,-97,56,13,60,92,-105,-39,-2,-38,-74,85,114,102,-14,-105,-32,-113,40,31,44,76,-115,-55,-18,-32,-90,-114,-11,-45,50,17,112,127,-98,59,41,59,93,-122,-40,-16,-15,117,18,123,-46,-15,-106,-36,78,109,10,103,10,-82,-93,-89,-64,53,68,100,111,-31,-122,-98,-66,-38,27,91,124,73,56,-41,-16,-32,116,20,77,17,-73,-88,-82,-53,36,-117,-31,-36,56,23,102,-123,34,9,34,71,-66,-1,-104,-15,-100,60,61,57,94,-65,23,95}, 155) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-64,44,-117,-28,-60,67,104,96,30,11,-23,-45,-5,-86,117,89,46,81,-75,84,117,104,-15,-106,-15,-114,43,6,43,76,-69,-56,-32,-31,-91,-116,35,68,-71,-64,-103,-14,-99,59,58,58,95,-124,23,23,60,-76,-4,-100,-47,-16,-119,-9,-115,42,25,42,78,-113,14,102,-123,34,54,34,71,-66,-1,-104,-27,-100,60,55,57,94,-120,-42,-13,-38,115,20,111,16,-87,-98,-83,-53,12,74,111,88,39,-58,-29,-31,99,4,113,0,88,-109,-35,-6,-38,122,31,102,23,-80,-123,116,-109,52,23,48,72,-119,-51,-22,-3,106,14,79,-57,-26,-125,-63,-125,36,62,32,120,117,61,-36,-3,-4,121,30,80,22,-77,-85,-77,-43,22,80,105,64,45,-52,-19,-58,105,14,121,6,-93,-116,-93,-60,63,64,25,114,29,-69,-68,122,-103,62,36,-10,21,-78,-117,-78,-41,46,79,104,93,-20,-116,-57,-119,46,10,-26,5,-94,-74,-94,-57,48,127,24,113,28,-68,-67,120}, 72),
                com.pp.gossiphub.Guard.d(new byte[]{90,-92,-119,-100,-122,118,5,99,47,-29,-44,-82,-68,-106,61,123,52,9,-22,-47,-89,-42,93,85,33,16,-2,-62,-17,-59,45,99,59,15,-25,-120,-105,-121,107,65,47,69,-95,-44,-48,-2,-114,116,84,45,89,-20,-33,-77,-43,123,69,55,3,-4,-50,-73,-61,6}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{40,23,120,56,-26,-48,-70,-45,112,68,50,13,-30,-56,-20,-58,52,9,111,52,-1,-53,-89,-61,67,77,44,120,94,-80,-126,-5,-118,112,91,60,86,-48,-38,-74,-128,118,73,111,65,-83,-17,-92,-125,103,91,103,73,-91,-9,-90,-112,119,69,31,29,18,-11,-43,-6,-42,56,112,51,24,-25,-109,-1,-49,48,110,62,29,-32,-46,-22,-122,122,7,10,10,-25,-56,-30,-73,97,115,75,56,82,-111}, 26) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-109,-4,-36,73,92,42,1,-13,-107,-105,-100,123,95,119,79,-20,-62,-93,-104,126,90,104,2,-16,-64,-74,-102,34,66,53,44,10,-14,-47,-66,-120,57,87,37,18,-16,-58,-13,-126,112,73,32,27,-7,-116,-29,-113,39,79,105,70,-82,-107,-13,-46,49,16,16,13,24,-18,-51,-65,-48,56,17,118,23,-5,-36,-95,-123,99,15,44,2,-19,-39,-82,-55,107,72,47,11,-92,-57,-80,-114,112,108,30,41,19,-69,-111,-20,-56,39,23,95}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{-70,-125,-20,-65,107,89,104,64,-57,-20,-28,-94,119,85,47,127,46,-15,-35,-94,-35,57,16,35,3,-25,-38,-96,-46,118,66,42,11,-29,-116,-118,-93,41,103,9,79,-91,-48,-84,-62,98,82,94,56,9,-68,-99,-6,-118,125,69,32,16,-76,-48,-89,-126,100,64,35,8,-2,-117,-91,-101,108,66,52,22,-92,-62,-73,-107,111,114,95,41,21,-8,-37,-75,-108,110,23}, 142)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{-88,-17,24,-121,-124,-124,103,72}, 74));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,123,1,-89,-108,-34,-5,-46}, 132), com.pp.gossiphub.Guard.d(new byte[]{127,57,24,-15}, 55)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,55,95,121,122,-4,-99,-12,-103,62,15}, 98), com.pp.gossiphub.Guard.d(new byte[]{29,24,-11,-46,-91}, 90)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,26,33,71,120,-2,-101,-61,-101,60,6,56,81,-108,-43,-14,-53}, 100), com.pp.gossiphub.Guard.d(new byte[]{26,13,-13,-46,-84,-118,100,81}, 73)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{6,-19}, 100).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{82,34,1,-49,-61,-81,-125,107}, 51), com.pp.gossiphub.Guard.d(new byte[]{47,7}, 74)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-92,-97,126,89,59,93,-87,-118,-80,-51,111,68,111}, 204) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-48,-46,-76,-110}, 156), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-22,-50,-92,-127,105,121,49,1,-17,-57,-90,-110,-98,115}, 139), com.pp.gossiphub.Guard.d(new byte[]{88,59,26,-3,-33,-15,-59,38,92,105,11,-32,-117,-127,-114,96,67,84,51,18,-14,-34,-93,-52,44}, 48));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-63,-95,-102,107,94,56,52,-24,-58,-68}, 146))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-66,-127,96,67,33,75,-65,-128,-70,-61,97,78,101,43,-28,-58,-91,-114,105,76,44,4,-7,-86,-118}, 214);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{113,76,35,6,-26,-114,-4,-35,101,30,34,11,-94}, 25) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{119,39,13,-27,-8,-52,-68,-111,59,123,61,21,-2,-40}, 35), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{124,95,62,20,-2,-34,-122,-97,118,91,48,7}, 31), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{89,50,15,-24,-45,-87,-112,118,68,55,27,-31}, 62), com.pp.gossiphub.Guard.d(new byte[]{93,86,43,4,-1,-59,-12,-69,115,67,50,0,-4}, 26), com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-127,110,88,46,13,-32,-57,-88,-127,112,12,38,15,12,-19,-44,-84,-109,123,75,58,24,-28}, 112),
                    com.pp.gossiphub.Guard.d(new byte[]{109,56,14,-19,-33,-7,-69,120,95,59,84,-47,-35,-66,-125,123,14,-81,-20,41,-118,-116,-122,98,84,34,29,-93,64,65,66,-33,93,82,53,21,-23,-103,58,119,-76,21,19,22,-1,-62,-16,13,-114,-113,108,39,-17,-33,-83,-117,38,-57,-60,-63,-94,-32,-119,-1,-65,104,72,52,90,-55,-44,-74,-113}, 62), com.pp.gossiphub.Guard.d(new byte[]{1,61,-34,-28}, 83), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{19,122,65,-60,-6,-35,-3,-50,43,8,111}, 35)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-52,-78,-97,112,95,45,16,-2,-62}, 190), com.pp.gossiphub.Guard.d(new byte[]{-118,-104,117,94,49,7,-78,-7,-71,-101}, 216), com.pp.gossiphub.Guard.d(new byte[]{49,30,-3,-127,-68,-126,111,64,47,29,-90,-49,-81,-111}, 82),
                    com.pp.gossiphub.Guard.d(new byte[]{10,7,-18,-56,-74,-60,-31,-94,-29,64,45,-15,-34,-73,-98,110,74,120,-107,22,23,-12,-96,102,80,55,10,-82,-17,-75,-101,107,90,59,71,100,37,102,-61,67,84,52,48,83,-37,-43,-87,-97}, 73), com.pp.gossiphub.Guard.d(new byte[]{116,10,43,-41}, 38), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{7,97,85,-48,-42,-79,-47,34,31,124,91}, 55)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{117,93,53,28,-31,-46,-94,-102,103,94,41,25}, 22), com.pp.gossiphub.Guard.d(new byte[]{-10,-68,-110,125,66,112,44,-4,-40,-91,-104,111,91}, 181), com.pp.gossiphub.Guard.d(new byte[]{87,60,31,-65,-30,-82,-105,74,77,38,3,-25,-49,-23,-91,109,69,44,17,-62,-46,-54,-73,-114,121,73}, 52),
                    com.pp.gossiphub.Guard.d(new byte[]{11,28,-4,-56,-26,-90,107,74,44,18,-96,125,62,127,-36,93,79,60,20,-73,-6,-70,-105,120,18,-77,-16,45,-114,-113,-125,100,89,61,72,101,38,103,-60,79,71,55,5,19,-66,-1,-91,-117,123,74,43}, 74), com.pp.gossiphub.Guard.d(new byte[]{-54,-8,-103,-95}, 152), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{77,-85,-101,-98,-100,123,23,100,69,-90,-123}, 125)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{18,-30,-42,-66,-103,99,70,35,7,-19,-43}, 113), com.pp.gossiphub.Guard.d(new byte[]{-33,-55,-93,-119,108,88,118,56,-3,-35,-73,-125,48,123,55,14,-29,-60,-92}, 156), com.pp.gossiphub.Guard.d(new byte[]{-47,-66,-99,33,67,52,31,-1,-49,-69,-111,115,71,34,74,-32,-48,-72,-112,-117,113,80,53,21,-1,-53}, 178),
                    com.pp.gossiphub.Guard.d(new byte[]{-19,-66,-98,102,8,4,9,-20,-54,-80,-62,-29,-96,-99,126,58,-7,-42,-87,-39,-6,-73,-12,85,-57,-58,-96,-106,117,15,-84,-19,46,-117,-122,-116,126,66,42,69,-58,-38,-78,-128,115,108}, 172), com.pp.gossiphub.Guard.d(new byte[]{50,48,-47,-23}, 96), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{18,118,64,59,-5,-34,-4,-55,42,11,110}, 34)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-18,-44,-78,-111,123,84}, 158), com.pp.gossiphub.Guard.d(new byte[]{-121,-97,123,20,25,19,-4}, 215), com.pp.gossiphub.Guard.d(new byte[]{0,-19,-52,-18,-81,-105,115,18,49,27,-12}, 99),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-81,-115,119,23,21,26,-3,-35,-95,-47,-14,-81,-20,77,-50,-60,-91,-102,124,66,52,22,-92,65,66,67,32,76,74,60,27,-2,-102,-101,-127,103,87,38,7,-77,80,81,82,47,111,56,24,-28,-121,-99,-119,119}, 187), com.pp.gossiphub.Guard.d(new byte[]{121,5,38,-36}, 43), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-3,-43,43,110,44,11,-89,-108,-11,-42,53}, 205)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-13,-60,-76,-109,124,92,53,31,-8,-64}, 151), com.pp.gossiphub.Guard.d(new byte[]{15,24,-24,-49,-88,-120,37,96,44,21,-17}, 75), com.pp.gossiphub.Guard.d(new byte[]{57,22,-11,-103,-79,-108,121,86,124,21,-30,-50,-87,-126,98,79,37,30,-26}, 90),
                    com.pp.gossiphub.Guard.d(new byte[]{55,-4,-37,-65,-125,47,-52,-51,-50,-85,-19,-84,-123,116,6,-89,-28,33,-126,-110,-108,-98,115,84,50,26,-70,91,88,85,54,102,32,18,-11,-44,-16,-83,119,93,45,24,-7,-119,42,103,-92,5,5,22,-10,-50,-19,-117,-97,109}, 116), com.pp.gossiphub.Guard.d(new byte[]{-53,-9,-104,-94}, 153), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-82,-124,-4,-65,127,90,120,69,-90,-121,-30}, 158)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-58,-79,-103,107,69,35,7,-18}, 177), com.pp.gossiphub.Guard.d(new byte[]{40,-1,-53,-71,-109,117,85,60,77,-38,-44,-89,-121,50,98,36,14,-32,-55}, 127), com.pp.gossiphub.Guard.d(new byte[]{81,62,29,-95,-49,-93,-120,37,75,48,5,-87,-47,-87,-105}, 50),
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-94,-124,122,8,-91,-26,39,-124,-124,-121,108,83,31,-68,-3,62,-101,-97,-105,125,69,49,12,-76,81,82,83,48,120,47,27,-23,-117,-120,-112,120,70,53,22,-92,65,66,67,32,94,75,41,19,-74,-18,-72,-120}, 141), com.pp.gossiphub.Guard.d(new byte[]{38,-36,-3,-123}, 116), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{22,124,68,-57,-57,-94,-64,-51,46,15,106}, 38)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{38,22,-30,-40,-72,-127,-106,115}, 69), com.pp.gossiphub.Guard.d(new byte[]{-113,-103,107,83,49,71,-57,-52,-87}, 204), com.pp.gossiphub.Guard.d(new byte[]{-27,-54,-87,-51,101,64,45,58,80,-2,-50,-70,-128,96,22,54,31,-8}, 134),
                    com.pp.gossiphub.Guard.d(new byte[]{87,92,59,31,-29,-113,44,109,-82,11,11,4,-27,-56,-26,-89,107,76,49,21,-96,125,62,127,-36,92,95,52,11,-73,84,85,86,51,97,37,17,-24,-53,-19,-82,114,90,40,27,-12,-122,39,100,-95,2,0,21,11,-15,-112,-120,-102,106}, 20), com.pp.gossiphub.Guard.d(new byte[]{-102,-88,73,113}, 200), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{42,0,120,51,-13,-42,-12,-63,34,3,102}, 26)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{68,54,28,-10,-59,-90,-128,107,94,36,25,-3}, 52), com.pp.gossiphub.Guard.d(new byte[]{122,44,6,-32,-45,-84,-118,35,100,51,15,12,-22,-99,-102,-102,118,85}, 42), com.pp.gossiphub.Guard.d(new byte[]{56,21,-12,-106,-89,-109,123,83,38,27,-1,-98,-87,-100,98,95,63,68,-17,-55,-85,-118,43,64,36}, 91),
                    com.pp.gossiphub.Guard.d(new byte[]{121,54,17,-7,-59,-11,22,-109,-112,113,53,-31,-53,-65,-117,114,10,11,7,-24,-43,-79,-60,-31,-94,-29,64,56,-5,-48,-81,-37,-8,-71,-6,87,-59,-63,-75,-108,119,17,18,22,-2,-52,-65,-104,42,-53,-56,-59,-90,-28,-79,-105,109,12,20,62,14}, 58), com.pp.gossiphub.Guard.d(new byte[]{5,57,-38,-32}, 87), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{26,112,72,-61,-61,-90,-60,49,18,115,86}, 42)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{69,37,58,14,-18,-39,-70,-98,112,78,50,4}, 33), com.pp.gossiphub.Guard.d(new byte[]{10,8,-23,-37,-22,-70,109,70,102,33,-19,-43,-89,-109}, 78), com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,67,35,0,-12,-115,-79,-124,97,49,90,52,10,-2,-56,-9,-100,112}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{22,27,-6,-36,-94,-48,-19,-82,-17,76,-60,-46,-80,-113,98,72,101,38,-20,-51,-78,-108,-33,-4,-67,-2,91,-35,-36,-75,-124,54,-41,-44,-47,-78,-30,-92,-114,105,72,108,41,-13,-39,-87,-108,117,5,-90,-29,32,-127,-127,-86,-118,114,17,15,27,-23}, 85), com.pp.gossiphub.Guard.d(new byte[]{16,46,-49,-53}, 66), 26, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{126,84,-84,-17,-81,-118,40,21,118,87,-78}, 78)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{92,49,16,-78,-42,-65,-117,127,82,49,20,-7,-42,-95,-33,119,64,61,30,-27,-37,-94,-120,122,69,41,23}, 63);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{61,1,-18,-57,-82,-98,97,65,51}, 79).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{118,91,62,92,-29,-33,-84,-123,104,88,101,2,-32,-36}, 21);
        if (com.pp.gossiphub.Guard.d(new byte[]{-40,-78,-104,119,68,53,7,-31,-38,-95,-108,98}, 187).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{42,7,-22,-120,-105,-123,122,101,32,13,22,-16,-38,-14,-72,114,88,55,4,-43,-57,-95,-102,97,84,34}, 73);
        if (com.pp.gossiphub.Guard.d(new byte[]{12,-4,-44,-68,-97,101,68,33,9,-29,-41}, 111).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,92,41,28,-6,-56,-66,-110,126,72,47,73,-27,-41,-67,-109,118,78,45,54,16,-8,-50}, 181);
        if (com.pp.gossiphub.Guard.d(new byte[]{80,86,48,23,-3,-42}, 32).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{120,85,52,86,-25,-33,-69,-38,121,83,60}, 27);
        if (com.pp.gossiphub.Guard.d(new byte[]{122,79,61,28,-11,-41,-68,-104,97,91}, 30).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-43,-80,-99,106,0,41,30,-22,-51,-90,-122,99,73,50,10}, 54);
        if (com.pp.gossiphub.Guard.d(new byte[]{90,45,29,-17,-63,-89,-117,98}, 45).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-59,-86,-119,45,67,47,4,81,-1,-60,-79,-43,109,85,43}, 166);
        if (com.pp.gossiphub.Guard.d(new byte[]{119,65,51,11,-23,-50,-89,-128}, 20).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{69,42,9,-83,-59,-96,-115,-102,48,94,46,26,-32,-64,-10,-106,127,88}, 38);
        if (com.pp.gossiphub.Guard.d(new byte[]{24,-30,-56,-94,-111,106,76,39,18,16,-19,-55}, 104).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-86,-121,106,8,53,1,-19,-59,-76,-119,-111,48,91,46,20,-23,-51,-10,-111,119,89,56,93,-10,-42}, 201);
        if (com.pp.gossiphub.Guard.d(new byte[]{-47,-79,-106,98,66,53,14,-22,-60,-70,-114,120}, 181).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,118,84,53,31,-96,-34,-87,-118,36,77,33,17,-29,-41,-22,-121,101}, 150);
        if (com.pp.gossiphub.Guard.d(new byte[]{-93,-116,113,82,41,47,22,-4,-50,-71,-107,107}, 196).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{73,38,5,-87,-53,-96,-106,100,71,38,1,18,-5,-50,-14,-100,117,74,43,30,-26,-35,-75,-127,112,94,34}, 42);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-60,-83,-110,115,118,78,53,29,-23,-40,-74,-118}, 163).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-20,-46,-65,-112,127,77,48,30,-30}, 158).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{-80,-102,112,95,60,13,-1,-39,-94,-103,108,90}, 211).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{66,50,38,14,-23,-45,-74,-109,119,93,37}, 33).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{-95,-103,97,68,44,1}, 209).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{51,4,-12,-45,-68,-100,117,95,56,0}, 87).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-29,-46,-92,-108,120,64,34,9}, 148).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{74,58,6,-4,-36,-91,-118,111}, 41).equals(k)) return 7;
        if (com.pp.gossiphub.Guard.d(new byte[]{-18,-40,-78,-100,111,80,54,17,-28,-38,-89,-121}, 158).equals(k)) return 8;
        if (com.pp.gossiphub.Guard.d(new byte[]{77,45,2,-10,-42,-95,-126,102,72,54,58,12}, 41).equals(k)) return 9;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{59,21}, 82))) item.put(com.pp.gossiphub.Guard.d(new byte[]{66,46}, 43), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{33,13,-29,-61,-84,-70,-102}, 68), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-50,-94}, 167), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-69,-121,121,64,46}, 207), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{102,84,55,24,-13,-42,-75,-80,96,76,33,14}, 22), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{35,19,-14,-37,-82,-119,104}, 83), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-111,97,86,40,20,19,-5}, 197), com.pp.gossiphub.Guard.d(new byte[]{-47,-44,-66,-39,90,88,57,6,-32,-109,48,113,-78,15,15,24,-8,-60,-22,-71,100,70,63}, 156)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-93,-106,119,124,47,14,-28,-6}, 105), com.pp.gossiphub.Guard.d(new byte[]{62,-60,-27,-99}, 108)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{91,55,6,-32,-20,-89,-127,116,78,58,8,-24}, 55), com.pp.gossiphub.Guard.d(new byte[]{77,-85,-101,-98,-100,123,23,100,69,-90,-123}, 125)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{126,91,63,47,-7,-53,-65,-97,98,69,39,55,-28,-55,-95,-127}, 19), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-23,-54,-66,-107,124,90,52}, 153));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{55,69,-50,-59,-68,-118}, 83), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{52,88,-47,-49,-88,-97}, 80), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{118,2,96,48,-5,-34,-88}, 18), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-17,-103,-7,-73,101,66,49}, 139), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-32,-62,-84,-116,87,82,53,1}, 140), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-33,-69,-105,117,112,44,9,-8}, 179), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{117,65,-68,-53}, 80), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-63,-37,-77,-108,114,123,42,9,-23,-62,-77,-122,96,29,62,30,-13,-50,-94}, 160);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-71,-106,123,80,52}, 96), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-48,-77,-116,81,74,45,6,-17,-10,-92,-114,101,64,42,16,-25,-46,-97,-75,-115,114,82}, 177), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,113,77,53,7}, 199), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-44,-88,-97,103,95,41,24,-43,-56,-68}, 177), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,6,51,84,-124,-48,-23,-49}, 118), com.pp.gossiphub.Guard.d(new byte[]{-117,-119,102,79,38,6}, 199));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,31,44,77,-76,-55,-18,-32,102,3,111,3,-92,-66,-96,-7,-64,125,26,92,26,-65,-106}, 111), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-94,-122,118,72,45,58}, 134));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{111,48,88,-54}, 141) + d + com.pp.gossiphub.Guard.d(new byte[]{-128,95,120,91,-4,-99,-27,-103,62,31,-10,21,-78,-97,-78,-41,46,79,104,120,-20,-115,-11}, 160), com.pp.gossiphub.Guard.d(new byte[]{-105,8,32,-14}, 117) + d + com.pp.gossiphub.Guard.d(new byte[]{-49,-22}, 171) + h + com.pp.gossiphub.Guard.d(new byte[]{24,-81,-62,-88,-118,127}, 112));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-113,16,56,-22}, 109) + h + com.pp.gossiphub.Guard.d(new byte[]{-99,60,93,-126,-39,-2,-33,118,18,89,19,-76,-82,-80,-55,48,-115,44,77,-90,-55,-18,-39,102,3,81,3,-92,-98}, 189), com.pp.gossiphub.Guard.d(new byte[]{96,61,83,-1}, 130) + h + com.pp.gossiphub.Guard.d(new byte[]{-57,-18,-127,105,77,62}, 175));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,51,37,67,-124,-62,-25,-56,-97,56,3,-13,27,-68,-68,-72,-48,27,85,114,92,-14,-105,-18,-113,40,56,44,76,-121,-55,-18,-8,102,3,123,3,-92,-116,96,-65,-40,53,92,124,125,-7,-98,-48}, 104), com.pp.gossiphub.Guard.d(new byte[]{-119,-119,113,4,2,1,-11,-55,-55,-69}, 199));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,23,36,69,-68,-63,-26,-40,-98,59,23,59,92,-122,-40,-15,-56,117,18,84,18,-73,-98,111,70,109,10,101,10,-82,-81,-89,-63,26,68,101,92,-31,-122,-103,126,-99,58,13,58,94,-97,-41,-16,-62,-76,83,116,89,-16,-120,-55,-115,42,44,-29}, 103), com.pp.gossiphub.Guard.d(new byte[]{6,0,-18,-62,-78,-116,105,70,98,73,-50,-6,-56,-72,-114,59,127,33,8,-2,-60,-80,-121,58}, 74));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{123,90,125,49,-42,-9,-7,-127,110,79,44,88,-77,-38,-71,-54,98,67,109,13}, 31), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{89,-80}, 121) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{-121,38,67,-94,-61,-28,-34,96,57,22,-3}, 167) + h + com.pp.gossiphub.Guard.d(new byte[]{-128,95,120,101,-4,-99,-14,-103,63,58,54,83,-117,-45,-12,-49,-80,79,104,65,-20,-115,-12,-119,46,50,38,67,-69}, 160), d + com.pp.gossiphub.Guard.d(new byte[]{-44,-17}, 176) + h + com.pp.gossiphub.Guard.d(new byte[]{17,-72,-37,-77,-109,96}, 121))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{20,-77,-44,9,80,105,70,-19,-117,-58,-118,47,55,39,64,-69,4,-93,-60,45,64,25,96,29,-70,-82,-70,-33,39}, 52), h + com.pp.gossiphub.Guard.d(new byte[]{119,30,49,25,-3,-50}, 31))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,67,40,5,-22,-50}, 170))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{32,3,28,-63,-56,-75,-97}, 65))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-121,105,74,35}, 109))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-77,-80,103,73,19,31,-27,-62,-83,-119}, 146))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-79,-116,109,114,62,14,-20,-37,-83,-108,110,122,48,12,-23,-60,-82}, 208))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-10,-43,-74,-85,103,93,58,21,-31,-15,-88,-108,123}, 151))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-73,-114,99,72,19,7,-29,-54,-83,-119,117,64,55,60,-24,-46,-81,-79}, 84))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-73,-103,120,92,37,46,-30,-54,-67,-120,120}, 90))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,102,123,48,7,-32,-52}, 199))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{34,4,-17,-50,-92,-102,109,120,45,0,-3}, 78))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-55,-69,-113,117,93,51,28,-4,-24,-73,-127}, 191))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-94,74,113,1,32}, 184).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{6,46,-37,-31,-104,-76,76,104,1,43}, 80).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{118,1,32,-35,-25,-127,-106,-78}, 37).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,76,-13,-107,-42,-112,41,24,45,74,-93,10,-87,-50,53,70,99,113,-29,-124,-32,79,-97,56,50,60,93,-113,-39,-1,-6,118,19,108,19,-76,-101,-80,-55,48,77,107,116,-22,-113,-10,-121,32,21,36,68,-113,-63,-26,-2}, 182), com.pp.gossiphub.Guard.d(new byte[]{113,36,19,12,-9,-46,-78,-37,118,86,59,28,-13,-47,-12,-100,96,17,53,23,-2,-60,-66,-114,110}, 34)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{94,61,24,-14,-36,-68,-88,113,84,57,22,-31}, 61), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,64,-15,-106,-15,-114,43,43,43,76,-79,-56,-32,-31,101,2,107,2,-90,-83,-33,-8,-59,-68,91,124,127,-8,-111,-4,-107,50,18,50,86,-105,-49,-24,-14,-84,75,108,80,-24,-128,-39,-123,35,36,34,71,-101,-1,-103,-38,70,-69,90,127,119,-9,-112,-46,84,115,20,70,16,-88,-87,-83,-54,37,-118,41,78,-120,-58,-29,-14,99,4,105,-64,31,-72,-113,-68,-35,15,89,126,86}, 180), com.pp.gossiphub.Guard.d(new byte[]{-8,-70,-111,116,94,60,11,-83,-39,-69,-114,104,92,34,2,-65,-124,-73,-118,104,83,31,57,28,-15,-34,-6,-112,107,23,58,26,-9,-40,-73,-107}, 180))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,122,-5,-100,-13,-104,49,23,53,83,-108,-46,-9,-17,-81,78,107,127,43,-54,-17,-3,103,1,72,4,-91,-115,-95,-58,-63,126,27,67,27,-68,-121,-72,-47,36,85,114,100,50,-47,-10,-11,110,10,75,11,-84,-68,104,-121,32,28,36,69,-104,-63,-25,-46,-98,59,39,59,93,-98,22,121,88}, 190), com.pp.gossiphub.Guard.d(new byte[]{40,-30,-52,-85,-116,111,75,35,67,-9,-47,-92,-66,-118,120,79,123,92,-71,-37,-74,-126,116,88,60,21,-65,-98,-31}, 107)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{116,86,34,16,-25,-57,-115,-121,117,93,61,4,-29,-59,-107,-118,103,67,35}, 24), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{56,18,-26,-44,-93,-101,81,91,41,25,-7,-64,-89,-119,89,75,37,14,-25}, 84), com.pp.gossiphub.Guard.d(new byte[]{-98,-32,-35}, 175));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-60,-95,-119,89,87,33,18,-9,-56,-78,-70,-102,66,74,62,8,-22,-47,-72,-104,74,87,60,22,-12}, 169), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-93,-107,101,108,74,2,30,-18,-45,-75,-100,72,95,49}, 163), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{117,95,56,0,-31,-61,-86,-114,86,93,53,10}, 17), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{94,46,6,-20,-55,-76,-125,90,74,44,22,-28,-45}, 44), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-8,-61,-112,-120,98,94,40,15,-42,-35,-73,-126,100,80,38}, 145), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-13,-36,-75,-107,110,92,54,22,-8,-42,-79,-84,127,94,52,10}, 158), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{11,-28,-51,-83,-106,100,78,94,48,30,-7,-28,-73,-100,107,68,55,18,-15}, 102), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{88,60,26,-1,-37,-117,-121,119,93,53,8,-4,-52,-95}, 57), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-82,-118,96,69,37,53,-3,-51,-85,-125,98,86,34,15}, 207), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-77,-54,-17,-42,103,0,117,4,-92,-81,-95,-58,-46,126,27,98,27,-68,-119,120,-105,48,31,52,85,-84,-47,-10,-4,110,10,83,11,-84,-105,104,-121,32,10,36,69,-68,-63,-25,-64,-98,59,20,59,92,-90}, 205), com.pp.gossiphub.Guard.d(new byte[]{121,37,11,-21,-60,-94,-58,113,75,99,16,-28,-63,-36,-74,-35,111,94,40,15,-3,-59}, 44))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-105,124,75}, 188));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{116,87,54,28,-10,-42,-114,-105,110,67,40,31}, 23), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{15,-3,-36,-108,-97,121,76,38,18,-32}, 110));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,19,67,101,102,-32,-71,-112,125,-100,61,41,-7,24,-79,-124,-75,-46,45,82,119,119,-17,-120,-11,-116,44,45,41,78,-81,-58,-30,-23,99,4,121,-64,31,-72,-69,-68,-35,48,89,126,86,-10,-110,-45,-109,52,46,-16,15,-88,-107,-84,-51,36,73,111,106,-26,-125,-18,-125,36,9,32,120,115,-3,-102,-13,91}, 70), com.pp.gossiphub.Guard.d(new byte[]{18,17,-5,-49,-95,-125,108,10,111,72,-21,-49,-90,-127,109,81,36,64,12,-25,-45,-65,-98,126,24}, 81))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-58,125,26,100,26,-65,-95,-73,-47,24,84,117,103,49,-48,-23,-62,109,11,70,10,-81,-121,-89,-64,53,68,100,111,-31,-122,-102,126,-99,58,2,58,94,-121,-41,-15,-14,116,21,73,17,-73,-88}, 64), com.pp.gossiphub.Guard.d(new byte[]{45,-28,-46,-72,-38,127,89,62,26,-16,-48}, 126))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{4,-19,-46,-77,-74,-114,117,93,41,24,-10,-54}, 99).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-95,-99,114,91,42,26,-27,-59,-65}, 211).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-26,-52,-94,-115,114,67,77,43,20,-17,-34,-88}, 133).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{77,63,21,-5,-34,-90,-123,110,72,32,22}, 46).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{59,3,-25,-62,-90,-117}, 75).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-93,-108,100,67,44,12,-27,-49,-56,-80}, 199).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-12,-61,-73,-123,-105,113,81,56}, 131).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{32,16,-32,-38,-58,-65,-108,113}, 67).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_ca);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{109,89,53,29,-20,-47,-71,-112,103,91,32,6}, 29).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pf);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-23,-55,-82,-102,122,77,38,2,-20,-46,-90,-112}, 141).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,74,-9,-112,-21,-108,53,53,49,86,-93,-50,-22,-31,107,12,121,8,-96,-95,-91,-62,51,66,103,95,-33,-4,-67,-2,91,122,31,114,23,-79,-72,-76,-43,32,81,119,104,46,-51,-22,-37,106,14,79,7,-96,-124,-92,-59,61}, 186), com.pp.gossiphub.Guard.d(new byte[]{-23,-115,-95,80,96,18,6,94,127,60,121,-38,75,125,22,50,-52,-108,-121,-67,49,96,3,47,-44}, 165))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{8,42,-54,-114,-112,-82,79,75}, 70).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{84,118,22,90,-60,-6,-101,-89}, 26) : com.pp.gossiphub.Guard.d(new byte[]{110,20,53,-51}, 60));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,40,65,103,82,30,-69,-114,-69,-35,20,88,113,89,-11,-110,-19,-110,55,24,-11,-50}, 68), com.pp.gossiphub.Guard.d(new byte[]{94,69,57,24,-76}, 24)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-101,-11,-39,-8,-112,-27}, 187) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-123,-62,-25,-54,-97,56,28,60,92,-99,-39,-2,-24,-84,-107}, 197), com.pp.gossiphub.Guard.d(new byte[]{100,32,11,-17,-39,-87,-113,48,9}, 49)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-66,-75,-73,-48,10,84,117,77,-15,-106,-30,78,-83,78,75,72,41,8}, 41), com.pp.gossiphub.Guard.d(new byte[]{59,-6,-52,-66,-128,112,20,115,-112,17,18,-17,-50}, 122)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,120,9,-82,-78,-90,-61,37,-125,-30,3,-128,-67,30,125,-100,61,10,57,94,-88,-42,-13,-43,115,20,110,16,-87,-128,109,-116,45,0,41,79,-118,-58,-29,-44,99,5,94,0,88,-107,-35,-6,-25,122,31,112}, 140), com.pp.gossiphub.Guard.d(new byte[]{91,89,54,31,-10,-42,-15,-48,-19,-82,-17,76,-85,-8,-84,-116,98,67,40,68,-47,-57,-80,-107,-106,108,88,56}, 23)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,93,-18,-117,-14,-117,44,46,40,65,-66,-59,-29,-28,98,7,104,63,89,-112,-36,-3,-62,-93,-104}, 177), com.pp.gossiphub.Guard.d(new byte[]{114,52,31,-2,-44,-86,-99,45,22}, 62)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{64,95,124,61,126,-37,58}, 96) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-1,120,17,126,21,-78,-127,-78,-41,5,79,104,76,44,11,-88,-23,42,-121,-26}, 59), com.pp.gossiphub.Guard.d(new byte[]{-24,-79,-117,97,71,98,65,98,31,28,-3,-36}, 167)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-32,-111,54,58,46,75,-83,11,106,-117,8,5,-26,-59,-28,-123,-24,-127,39,18,94,123,78,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-40,-81,78,107,74,-21,-115,-50,-120,33,48,37,67,-126,-62,-25,-56}, 20), com.pp.gossiphub.Guard.d(new byte[]{-108,-104,117,94,49,23,-78,-111,50,111,-84,13,108,61,-29,-52,-65,-57,86,73,37,13,-15}, 216)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,60,57,94,-67,-42,-13,-43,115,21,86,16,-87,-79,109,-114,11,16}, 124), com.pp.gossiphub.Guard.d(new byte[]{65,67,54,16,-28,-54,-18,15,-116,-111}, 20)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,57,82,118,125,-17,-120,-1,-116,44,45,-23,10,-121,-100}, 85), com.pp.gossiphub.Guard.d(new byte[]{36,-26,-45,-85,-121,107,2,-93,-32,-59}, 104)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,61,39,64,-70,-60,-27,-54,97,7,62,62,91,-76,27,-72,-7,34}, 106), com.pp.gossiphub.Guard.d(new byte[]{-22,-78,-97,37,106,44,21,-95,66,63,100}, 168)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,127,18,-73,-113,-81,-56,53,76,108,103,-23,-114,-29,-122,35,26,35,68,-79,-64,-103,-31,-99,58,31,-6,27,-104,-115}, 149), com.pp.gossiphub.Guard.d(new byte[]{-30,-96,-112,98,75,45,19,95,124,61,102}, 166)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{6,-24,-37,-77,-71,98,69,46,7,-34,-55,-37}, 106), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{7,-21,-38,-68,-72,97,68,41,6,-35,-56,-92}, 107), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{38,-61,-4,-105,-72,50,98,4,46,-36,-7}, 119))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{63,-45,-30,-124,-49,91,126,9,47}, 115));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-62,-60,-96,-100,104,12,99}, 145) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{14,27,-95,-20,-42,-68,-113,125,73,35,89,-80}, 67) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-19,106,15,98,7,-96,-115,-92,-59,60,65,102,111,-34,-3,-102,-35,-102,63,16,55,80,-89,-44,-11,-25,-79,80,105,123,-19,-118,-5,-118,47,22,-25,6,-93,-77,-93,-59,6,64,25,112,29,-70,-125,-70,-33,54,87,113,119,-12,-107,-21,81,-72}, 45) + libCount + com.pp.gossiphub.Guard.d(new byte[]{102,78,111,44,95,-54,-23,-114,-19,-122,34,41,35,68,-77,-64,-104,-39,93,124,29,118,25,-66,-119,118,-107,50,11,50,86,-105,-49,-24,-14,108,13,117,9,-82,-91,-90,-61,60,-125,34,71,-106,-1,-103,-36,-100,61,8,57,95,-106,-42,-13,-36}, 79),
                         com.pp.gossiphub.Guard.d(new byte[]{104,18,55,-43,-6,-109,-78,82,21,19,50,-33,-12,-125,-49,38}, 61) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-96,-120,37,102,-89,4,23,35,-47,-128,-13,-97,-88,82,120,18,89,-41,-27,-10,-74,85,97,22}, 137))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,23,46,75,-96,11,-86,-49,31,71,97,98,-28,-123,-20,-127,38,39,-98,61,90,-120,26,-71,-34,61,86,114,121,-13,-108,-29,-112,40,35,45,74,-92,-54,-17,-42,103,0,109,4,-91,-102,-95,-58,-47,126,26,94,27,-68,-128,120,95}, 113) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-29,-115,-84,-33,77,105,19,41,-33,-1,-118,-72,88,97,116,52,-45,-4,-107,-68,46,5}, 162) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-71,-113,44,109,-82,11,26,37,-55,-23,-107,-59,34,3,4,36,-63,-53,-21,-113,-71,72}, 144)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{55,22,-9,-20,-75,-112,125,74,17,1,-27,-56,-81,-121,123,66,53,58,-18,-48,-83,-113}, 86), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-94,-49,-24,-45,108,13,77,9,-82,-117,-90,-62,9,67,100,81,-32,-72,-71,-67,-38,43,90,127,71,-9,-112,-15,-108,52,53,-15,16,-87,-95,-83,-54,12,-118,41,78,-112,-58,-30,-29,99,4,111,-64,31,-72,-107,-68,-36,29,89,126,112}, 210), com.pp.gossiphub.Guard.d(new byte[]{113,49,93,-47,-38,-82,-102,112,23,63,27,-76,-2,-85,-47,92,70,44,31,-19,-39,-77}, 63))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-4,104,0,77,5,-94,-117,-94,-58,11,-65,94,123,122,-5,-100,-15,-104,49,4,53,82,-122,18,-79,-42,26,78,107,92,-21,-116,-9,72,103,0,82,4,-92,-91,-95,-58,-47,-66,93,122,81,-6,-97,-26,-105,48,38,52,84,-115,-47,-10,-47,-82,77,106,68,-22,-113,-10,-121,33,58,36,69,-86,-63,-26,-32}, 43), com.pp.gossiphub.Guard.d(new byte[]{-2,-96,-50,88,66,39,5,-22,-61,-94,-126,37,99,34,15,-28,-45,-97,-121,-104,104}, 176)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-123,-55,-18,-32,-90,69,98,75,-30,-121,-2,-65,-40,51,92,124,125,57,-40,-15,-29,117,19,88,18,-73,-104,-81,-55,6,-116,43,76,-98,-56,-32,-31,101,2,109,-62,-31,-122,-107,-66,-37,34,91,124,106,-8,-112,-55,-107,50,13,-14,17,-74,-128,-82,-53,50,75,109,118,-24,-127,-18,-123,34,28}, 204), com.pp.gossiphub.Guard.d(new byte[]{122,60,82,-42,-47,-94,-117,126,12,13,5,-4,-58,-93}, 52)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-126,-124,96,92,40,76,107,12,108,8,-96,-95,-91,-62,22,66,102,103,-33,-2,-101,-53,-101,61,62,56,81,-72,21,-76,-43,52,81,119,104,-18,-117,-38,-117,45,40,40,65,-82,5,-92,-59,7,65,102,122,30,-69,-112,-69,-36,39,-104,55,80,-84,-44,-12,-11,113,22,110,14,-85,-110,-85,-52,57,72,96,97,-27,-126,-13,66,97,6,13,62,91,-94,-37,-4,-2,120,17,110,21,-77,-76,-78,-41,56,79,105,96,-20,-115,-14,73,104,1,106,5,-94,-99,-94,-57,31,127,24,117,-36,-5,-100,-4,-104,48,49,53,82,-122,-46,-10,-9,-81,78,107,121,-21,-115,-62,-120,33,7,-27,4,-91,-110,-95,-58,-64,126,27,125,27,-68,-122,-72,-47,56,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127,-88,-62,34}, 209), com.pp.gossiphub.Guard.d(new byte[]{-114,-103,101,94,59,2,-90,-10,-80,-116,112,68,96,48,12,-67,-56,-70,-118,57,76,63,19,-75,-1,-74,-117,49,82,58,26,-7,-61,-91,-54,96,70,103,14,-32,-59,-89,-121,115,0,75,49,93,-18,-34,-66,-100,125,90,118,20,-76,-33,-69,-110,117,65,61,8,-94}, 204))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-121,-63,-26,-9,-98,58,49,59,92,-74,24,-73,-48,61,84,117,76,-15,-106,-31,78,109,10,109,10,-81,-105,-89,-63,26,68,100,101,33,-64,-103,-26,-99,58,5,58,95,-88,-41,-15,-8,116,21,72,-47,-16,-119,-37,-115,42,27,42,78,-113,7,-90,-61,34,67,101,102,-32,-71,-88,-67,-37,26,90,127,80,55,-42,-13,-15,115,20,116,16,-87,-126,-83,-54,53,-118,41,78,-65,-58,-29,-38,99,4,113,0,88,-109,-35,-6,-31,-70,89,126,98,-10,-110,-39,-109,52,3,48,73,-79,-51,-21,-12,106,15,118,7,-96,-107,100,-125,36,52,32,121,78,-3,-101,-38,-102,63,16,55,83,-79}, 196), com.pp.gossiphub.Guard.d(new byte[]{-59,-62,-74,-50,108,66,36,30,-31,-51,-75,-58,118,65,34,16,-30,-56,-97,-75,-104,101,76,53,11,-4,-105,-71,-121,52,80,62,20,-15,-35,-18,-108,99,94,56,73,-5,-62,-89,-105,103,75,98,7,-23,-13,-54,-72,-114,53}, 145)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,69,-4,-99,-28,-103,62,7,54,82,-103,-45,-12,-21,-80,79,104,120,-20,-116,-57,-119,46,21,38,67,-69,-61,-27,-2,96,57,0,61,90,-85,26,-71,-34,2,86,115,68,-13,-107,-48,-112,41,6}, 191), com.pp.gossiphub.Guard.d(new byte[]{-58,-56,-90,-125,115,0,108,59,28,-18,-40,-78}, 133)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{114,52,48,12,-8,-100,59,92,-65,-40,-16,-15,117,18,69,18,-74,-79,-81,-56,37}, 33), com.pp.gossiphub.Guard.d(new byte[]{38,-15,-51,-74,-109,-102,62,110,40,20,-24,-36}, 100)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-9,-53,52}, 198);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-37,-109,52,54,-16,15,-88,-70,-84,-52,13,73,110,73,-26,-126,-61,-125,36,17,-32,63,88,-81,-36,-3,-60,121,30,80,22,-77,-116,-77,-43,22,80,105,70,-19,-117,-58,-118,47,16,-25,6,-93,-94,-93,-60,41,64,25,108,29,-70,-82,122,-103,62,34,54,83,-92,-45,-12,-49,-80,79,104,69,-20,-116,-51,-119,46,32}, 22), com.pp.gossiphub.Guard.d(new byte[]{-5,-70,-105,124,24,27,25,-10,-33,-74,-106,49,-46,-49,-52,-83,-17,-93,-123,102,91,34,70,-28,-124,-109,-114,96,78}, 188))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-45,-67,92,125,92,-7,-98,-24,-106,51,28,-13,-38,38,16,11,15,-12,-33,-30}, 64), com.pp.gossiphub.Guard.d(new byte[]{-86,-100,-97,-101,96,75,119,38,-7,-43,-67}, 157))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-42,126,26,122,-37,-6,-97,-2,-105,48,10,52,85,-70,17,120,92,-66,-115,-120,-118,115,90,97}, 65), com.pp.gossiphub.Guard.d(new byte[]{108,78,-67,-8,-70,-125,106,24,7,26,-12,-38}, 95))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-22,-105,48,11,52,85,-107,-47,-10,-60,110,11,83,11,-84,-105,-88,-63,1,69,98,77,34,9,12,54,24,-8,-56,-78,-105,124,17}, 26), com.pp.gossiphub.Guard.d(new byte[]{-98,-104,118,74,58,4,-31,-50,-22,-71,100,70,40}, 210))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-17,-97,56,43,60,93,-78,-39,-2,-56,-74,85,114,102,-14,-105,-17,-113,40,5,44,76,-117,-55,-18,-49,-90,-115,-90,-88,99,82,40,127,81,-67,-14,-70,-99,120,92,119,89,-75,-26,-68,-111,122,85,59,71}, 34), com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-69,-63,78,112,73,125,-98,27,24,-7,-79,121,69,33,21,-3,-58,-15,-79,122,90,34,76,-64,-49,-80}, 132))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-18,106,14,69,7,-96,-118,-92,-59,60,65,102,126,30,-69,-110,-69,-36,38,88,113,94,53,-44,-11,-25,113,22,103,14,-86,-95,-85,-52,22,72,97,88,-27,-126,-42,-126,38,45,95,120,98,60,19,26,59,-12,-42,-75,-98,121,92,60,20,-23,-102,-6,-60}, 45), com.pp.gossiphub.Guard.d(new byte[]{-61,-16,-48,-87,-99,120,78,121,57,-13,-37,-68,-102,51,26,17,50,-29,-49,-82,-121,102,69,39,13,-2,-109,-15,-51}, 128))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,42,87,112,75,-12,-107,-43,-111,54,23,46,74,-117,-53,-20,-63,104,0,75,5,-94,-101,98,-127,38,10,94,122,124,59,-38,-1,-2,119,16,78,20,-76,-75,110,80,111,8,66,12,-83,-68,-87,-50,47,70,99,91,35,-62,-25,-58,-97,56,2,60,93,-78}, 90), com.pp.gossiphub.Guard.d(new byte[]{-51,-57,-72,-116,105,67,63,69,-52,-62,-76,-124,32,84,91,36,67,-69,-5,-70,-116,126,64,52,0,-10}, 140))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,52,87,112,93,-12,-108,-33,-111,54,8,-18,13,-86,-66,-86,-49,56,71,97,100,-28,-123,-22}, 90), com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-71,-122,113}, 152)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{71,-90,-39,-28,-61}, 103) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{38,8,-5,-45,-103,-126,101,78,39,62,-23,-5}, 74), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-15,-111,-77,49,105,21,54,-52}, 191).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-34,-32,-128,-64,94,100,5,61}, 144) : com.pp.gossiphub.Guard.d(new byte[]{-5,-121,-88,82}, 169),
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{32,30,-13,-60,-85,-103,100,66,62}, 82).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-25,-37,-80,-103,116,68,97,6,-28,-40}, 25).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-14,-40,-82,-127,126,79,57,31,-32,-37,-94,-108}, 145).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{45,2,-31,-123,-104,-120,113,96,39,8,-19,-51,-91,-49,67,119,95,50,15,-40,-56,-84,-111,100,83,39}, 78).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-81,-103,115,89,60,8,-21,-52,-86,-122,112}, 204).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,127,72,35,27,-21,-33,-75,-97,107,78,102,4,-12,-36,-76,-105,109,76,41,49,27,-17}, 150).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-4,-62,-92,-125,105,74}, 140).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,98,88,62,65,-28,-52,-95}, 150).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-23,-34,-86,-115,102,70,35,9,-14,-54}, 141).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{17,-2,-35,-31,-119,108,65,46,68,-19,-38,-90,-127,106,74,39,13,-10,-50}, 114).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{71,46,24,-24,-60,-92,-122,109}, 48).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-77,-45,125,85,62,87,-7,-50,-69,-37,99,95,33}, 160).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{-20,-36,-84,-106,114,75,32,5}, 143).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-102,56,82,53,30,-9,-97,-77,-99,111,87,53,69,-21,-64,-91}, 185).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{1,-11,-63,-87,-104,101,69,44,27,-25,-44,-78}, 113).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-19,-39,-75,-99,108,81,57,88,-13,-58,-68,-127,101,30,41,15,-31,-64,-27,-114,110}, 33).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-84,-104,116,67,36,0,-22,-44,-92,-110}, 139).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-1,-33,-68,-120,57,69,48,21,-67,-42,-72,-122,106,92,99,8,-20}, 31).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,126,104,-10,-110,-33,83,114,23,69,15,-87,-78,-84,-52,13,73,110,79,-26,-125,-4,67,98,7,83,-1,30,-69,-116,-69,-36,12,88,112,113,-11,-110,-52,93,113,22,74,14,-86,-95,-85,-52,38,72,97,88,-27,-126,-19,-126,38,43,-97,62,91,-101,-37,-4,-47,120,17,74,21,-77,-76,-78,-41,5,79,105,96,-20,-115,-43}, 92), com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,13,15,4,-29,-57,-69,-57,32,5,22,12,-31,-54,-91,-85,-115,61,19,123,59,-12,-43,-72,-42,87,91,60,1,-27}, 177))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-20,-109,53,60,48,73,-96,-51,-22,-43,106,15,120,7,-95,-88,-92,-59,29,-127,32,121,70,-3,-101,-42,-102,63,39,55,81,-110,-44,-11,-18,-79,-97,-17,14,-85,-98,-85,-51,14,72,97,75,-27,-125,-60,-126,39,18,-97,62,91,-80,-37,-4,-57,120,17,81,21,-78,-103,-78,-41,46,79,104,85,44,3,6,31,-90,-121,38,66,-93,14,-94,-58,40,127,25,118,28,-68,-100,112}, 22), com.pp.gossiphub.Guard.d(new byte[]{-2,-95,-118,120,93,104,52,-14,-60,-93,-122,34,14,96,19,27,-21,-39,-73,-38,91,65,39,23,-26,-57,-13,-38,93,70,97,78,-68,78,75,121,59,29,119,79}, 173))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-9,113,22,80,14,-86,-89,102,-118,47,3,39,64,-69,-60,-28,-3,97,6,1,62,91,-84,27,-70,-33,11,-105,54,83,-84,-45,-11,-4,112,9,100,13,-86,-108,-86,-49,41,-121,38,67,-111,-61,-28,-55,96,56,51,61,90,-124,-38,-2,-11,119,16,101,20,-76,-71,-79,-42,61,-114,-27,-65,106,76,44,71,-63,-57,-74,-112,44,118,52,18,29,-15,-108}, 52), com.pp.gossiphub.Guard.d(new byte[]{92,73,47,21,-76,-2,-66,-124,112,20,117,82,-62,-64,-86,-117,105,12,24,15,-27,-51,-92,-110,106,86,99,74,-46,-63,-39,-69,-46,90,90,41,13,-73,-29,-93,-121,118,92,123}, 29)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,10,78,107,115,-21,-115,-62,72,103,0,80,4,-92,-67,-95,-57,-8,126,27,116,-37,-6,-97,-53,87,118,19,65,19,-75,-68,-80,-55,33,77,106,85,-22,-113,-2,71,102,3,104,3,-91,-96,-96,-7,-58,125,27,86,26,-65,-89,-73,-48,43,84,117,66}, 81), com.pp.gossiphub.Guard.d(new byte[]{101,54,22,-18,-128,-4,-79,-108,114,72,122,95,-72,-12,-73,-122,124,19,27,31,-6,-54,-83,-103,99,89}, 36))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-128,-59,-30,-53,98,7,114,63,88,-94,-36,-3,-44,121,30,104,22,-77,-85,-77,-43,22,80,105,79,45,-52,-19,-63,105,15,70,6,-94,-69,-93,-59,6,64,25,108,-35,-4,-99,-24,-103,62,34,-10,21,-78,-96,114,-111,54,3,46,74,-115,-53,-20,-47,104,0,75,5,-94,-68}, 200), com.pp.gossiphub.Guard.d(new byte[]{3,27,-8,-38,-65,-104,100,74,42,77,-54,-34,-81,-123,40,107,41,6,-17,-125,-28,-63,83,124,81,47,25,-69,-8,-74,-105,100,66}, 86))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-85,-91,-62,45,66,103,94,31,-72,-115,-68,-36,23,89,126,104,54,-43,-14,-63,114,22,87,15,-88,-128,-84,-52,13,73,110,85,38,-59,-30,-49,98,7,126,63,88,-102,-36,-3,-48,121,30,105,22,-77,-116,115,90,-35,-58,-31,-50,-19,-117,-20,71,105,15,96,6,-94,-126,-93,-59,39,-119,-97,-11,-35,-4,-99,-33,-103,62,40,54,82,-97,30,-78,-41,49,79,105,96,-20,-115,-6,-119,46,25,38,67,-125,-61,-28,-52}, 139), com.pp.gossiphub.Guard.d(new byte[]{-98,-127,106,88,61,72,-53,-61,-77,-127,111,2,3,25,15,-1,-50,-81,-37,50,117,46,89,-74,-124,54,115,-127,0,96,95,-89,-115,-25,-53,75,92,60,8,-85,-31,-74,-118,116,68}, 205)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-43,-113,40,50,44,76,-127,9,-88,-63,40,69,98,93,-30,-121,-57,-65,-40,53,92,125,68,-7,-98,-25,86,117,18,70,18,-74,-81,-81,-55,10,76,109,66,-23,-114,-1,70,101,2,80,-62,-31,-122,-93,-66,-38,27,91,124,87,-8,-111,-18}, 18), com.pp.gossiphub.Guard.d(new byte[]{-48,-59,-69,-127,45,97,34,4,-20,-38,-25,-91,106,77,45,17,-95,-122,-97,-99,-113,101,75,46,22,-72,-16,-77,-104,103}, 145))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,106,63,88,-93,-36,-3,-23,121,31,72,22,-77,-118,-77,-44,33,-112,47,72,-75,-52,-19,-44,105,14,119,6,-94,-87,-93,-60,29,-128,95,120,81,-4,-100,-37,-103,62,15,54,82,-103,-45,-12,-18,-80,79,104,126,44,-53,-20,-62,104,0,71,5,-94,-111,98,-127,38,51,94,122,125,-5,-100,-31,-104,48,59,53,82,-116}, 130), com.pp.gossiphub.Guard.d(new byte[]{127,33,26,-23,-39,-22,-70,125,85,33,0,-92,-31,-83,-114,115,107,30,123,92,-86,-105,-115,-103,103,22,23,27,-4,-63,-91,-48,78,66,33}, 47))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-23,-112,40,35,45,74,-91,-54,-17,-42,103,0,117,4,-92,-81,-95,-58,-32,-66,93,122,73,-6,-98,-33,-105,48,24,52,84,-107,-47,-10,-35,-82,77,106,71,-22,-113,-10,-121,32,34,36,69,-88,-63,-26,-31,-98,59,4,-5,-46,85,78,121,86,117,19,116,-33,-15,-105,-25,-114,42,10,43,77,-81,1,103,77,-91,68,101,103,-31,-122,-96,-66,-38,23,-106,58,95,-121,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,38}, 19), com.pp.gossiphub.Guard.d(new byte[]{-6,-91,-122,116,81,100,47,-25,-41,-91,-77,-34,95,69,43,27,-22,-53,-9,-34,89,66,125,82,-96,82,79,125,63,28,123,67,-87,-125,-25,-89,112,80,44,79,-43,-63,-49}, 169)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,102,-30,-121,-33,-65,-39,22,-100,59,92,-116,-40,-16,-23,117,19,84,18,-73,-104,111,-114,43,63,-21,10,-81,-124,-89,-63,4,68,101,90,-31,-121,-78,-66,-37,3,91,124,71,-8,-111,-26,85,116,21,85,17,-74,-121,-82,-53,16,75,109,110,-24,-127,-45,-123,35,46,34,71,-97,-1,-104,-19}, 165), com.pp.gossiphub.Guard.d(new byte[]{107,60,28,-24,-122,-122,-117,106,76,50,64,89,-66,-1,-77,-108,105,77,61,5,-27,-107,-99,-99,120,84,51,27,-31,-33}, 42))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,11,76,109,66,-23,-114,-11,-122,35,27,35,68,-81,-64,-103,-31,-99,58,36,58,94,-97,-41,-16,-44,-76,83,116,91,-16,-119,-15,-115,42,3,42,79,-80,7,105,69,100,5,112,1,-90,-95,-34,-5,-5,123,28,116,24,-79,-114,117,-108,53,0,49,86,-102}, 79), com.pp.gossiphub.Guard.d(new byte[]{36,-6,-36,-94,-48,32,14,1,5,-3,-49,-70,-56,69,73,42,23,-9,-126,-25,-64,-77,113,94,55,91,-52,-40,-76,-126,115}, 116))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,89,-32,-72,-77,-67,-38,53,90,127,70,-9,-112,-27,-108,52,63,49,86,-112,14,-83,-54,51,74,110,101,-25,-128,-38,-124,36,37,33,70,99,62,-35,-6,-41,122,31,102,23,-80,-78,-76,-43,56,81,118,81,-18,-117,-12,75,-94,-27,-66,-55,38,-59,-29,-60,-81,65,103,119,30,-70,-105,-69,-35,63,-111,-9,-35,53,-44,-11,-9,113,22,80,14,-86,-89,102,-118,47,55,39,65,-120,-60,-27,-51,97,6,1,62,91,-74}, 163), com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-65,-113,104,27,9,13,-7,-48,-77,-43,86,74,34,16,-29,-36,-18,-59,64,93,100,73,-71,69,70,118,54,22,114,72,-96,-76,-98,-100,-119,111,85,116,44,-10,-58}, 160)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-27,-97,56,34,60,92,-111,25,-72,-47,3,85,115,108,-14,-106,-41,-113,40,5,44,77,-78,9,-88,-63,21,-123,36,69,-98,-63,-25,-40,-98,59,18,59,92,-95,24,-73,-48,18,84,117,90,-15,-106,-45,-114,42,43,43,76,-100,-56,-32,-21,101,2,92,2,-89,-112}, 34), com.pp.gossiphub.Guard.d(new byte[]{7,16,-16,-52,-30,-94,111,118,80,46,92,-67,-102,-98,-99,122,69,117,61,-3,-40,-76,-109,123,65,63}, 70))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-26,-97,56,21,60,93,-88,-39,-2,-56,118,19,122,19,-76,-114,-80,-55,17,77,107,108,-22,-113,-23,71,102,3,124,3,-91,-84,-96,-7,-31,125,27,86,26,-65,-105,-73,-48,43,84,117,92,-15,-106,-16,-114,43,4,43,76,-73,8,-89,-64,41,68,100,99,-31,-122,-121,-66,-38,17,91,124,102,56,-41,-16,-26,-76,83,116,92,-16,-120,-61,-115,42,4,42,79,-74,-57,-32,-41,100,4,67,-63,-32,-71,-116,-67,-38,14}, 34), com.pp.gossiphub.Guard.d(new byte[]{-9,-73,-125,108,73,81,63,93,-34,-44,-75,-118,108,23,112,85,-40,-36,-79,-102,48,121,47,1,-7,-50}, 164))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,80,-25,-127,-56,-124,37,12,33,70,65,-2,-101,-20,-101,61,52,56,81,-119,21,-76,-43,42,81,119,98,-18,-117,-45,-117,45,46,40,65,-102,5,-92,-59,46,65,102,97,30,-69,-69,-69,-36,51,88,113,72,-11,-110,-21,82,-71,-4,-71,-64,45,-52,-20,-51,-92,72,96,78,-27,-125,-24,-126,38,6,-106,-2,-42,60,-37,-4,-4,120,17,73,21,-77,-72,127,-111,54,48,46,74,-127,-53,-20,-58,104,1,120,5,-94,-119}, 170), com.pp.gossiphub.Guard.d(new byte[]{34,-3,-50,-68,-103,44,120,62,8,-17,-62,-26,-89,125,83,35,18,-13,-65,-106,-111,-118,53,26,104,-102,23,37,-25,-63,35,27,113,91,-81,-17,-72,-104,100,7,29,9,-9}, 113)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,22,82,119,111,-17,-119,-58,76,107,12,92,8,-96,-71,-91,-61,4,66,103,72,-33,-2,-101,-49,91,122,31,68,23,-79,-78,-76,-43,60,81,118,87,46,-51,-22,-20,106,15,96,7,-96,-71,-92,-60,5,65,102,74,30,-70,-79,-69,-36,6,88,113,70}, 85), com.pp.gossiphub.Guard.d(new byte[]{-111,-102,122,66,108,40,-27,-64,-90,-108,38,3,100,36,-25,-52,-77,-1,-73,115,86,62,25,-19,-41,-91}, 208))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-121,-64,-103,-10,-99,58,9,58,95,-89,-41,-16,-37,116,21,109,17,-74,-80,-82,-54,11,75,108,72,40,-57,-32,-22,100,5,106,1,-90,-95,-34,-5,-52,123,29,84,24,-79,-86,-75,-46,44,-110,49,86,-93,-50,-22,-19,107,12,113,8,-96,-85,-91,-62,28,-126,33,70,108,62,-35,-6,-42,122,30,85,23,-80,-102,-76,-43,44,81,118,93,-18,-118,-51,75,106,15,122,7,-96,-80}, 195), com.pp.gossiphub.Guard.d(new byte[]{-115,-119,99,87,35,26,-94,-29,-81,-80,-115,105,28,125,90,-43,-41,-76,-99,53,98,50,30,-28,-43}, 200))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,47,86,114,121,-13,-108,-1,-112,41,16,45,74,-69,-54,-18,-27,103,0,90,-60,-29,-124,-46,-128,-40,1,93,123,124,-6,-97,-11,87,118,19,120,19,-76,-113,-80,-55,9,77,106,65,-22,-113,-10,-121,32,29,-28,-53,78,87,110,127,-98,58,27,-10,26,-66,-112,-73,-47,62,84,116,84,56,16,100,78,109,10,78,10,-81,-73,-89,-63,14,-119,35,68,-98,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-33}, 89), com.pp.gossiphub.Guard.d(new byte[]{98,61,14,-4,-39,-20,-68,107,95,45,71,-60,-36,-76,-126,113,82,96,119,50,-21,-110,-5,-53,-5,-72,-60,68,-96,-124,-6,-46,58,16,14,27,-7,-61,-26,-66,104,88}, 49)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,88,28,-67,-91,-71,-33,28,-106,53,82,-122,-46,-10,-17,111,9,74,12,-83,-126,-87,-50,63,-122,37,66,-112,2,-95,-58,-29,126,26,91,27,-68,-105,-72,-47,46,-107,52,85,-107,-47,-10,-57,110,11,80,11,-83,-82,-88,-63,19,69,99,110,-30,-121,-33,-65,-40,45}, 159), com.pp.gossiphub.Guard.d(new byte[]{1,42,10,-14,-100,-104,-107,112,86,36,86,-77,-108,-108,-105,124,67,111,39,-29,-58,-82,-119,125,71,53}, 64))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,39,33,71,114,-2,-101,-13,-101,60,7,56,81,-72,-43,-13,-8,-78,-98,-16,15,-88,-94,-84,-51,34,73,110,89,-26,-125,-12,-125,37,44,32,121,98,-3,-102,-28,90,121,30,123,22,-78,-75,-77,-44,41,80,104,99,-19,-118,-44,74,105,14,84,-58,-27,-126,-18,-126,38,45,95,120,82,-4,-99,-28,-103,62,5,54,82,-107,19,-78,-41,34,79,104,120}, 100), com.pp.gossiphub.Guard.d(new byte[]{-41,-40,-71,-100,50,30,112,42,-32,-56,-66,-116,115,9,10,8,-23,-42,-80,-61,36,1,12,48,29,-10,-100,-115,-101,117,77,50}, 150))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,70,-3,-101,-42,-102,63,22,55,80,-85,-44,-11,-62,113,23,66,14,-85,-77,107,-118,47,16,39,65,-120,-60,-27,-3,97,7,56,62,91,-128,27,-70,-33,52,87,112,75,-12,-107,-43,-111,54,5,46,75,-78,-53,-20,-47,-88,-113,-118,-109,42,3,-94,-58,39,-78,94,122,84,-5,-99,-14,-104,48,16,-4,-44,56,18,-79,-42,10,78,107,115,-21,-115,-62,69,103,0,90,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-109}, 192), com.pp.gossiphub.Guard.d(new byte[]{-26,-71,-110,96,69,112,60,-6,-52,-85,-114,42,107,49,23,-25,-42,-73,-61,42,109,54,113,94,-84,94,91,105,43,13,103,95,-75,-97,-13,-77,100,68,32,67,-39,-51,-69}, 181)))
                };
            } else if (isPf) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,22,82,119,111,-17,-119,-58,76,107,12,92,8,-96,-71,-91,-61,4,66,103,72,31,-72,-123,124,-101,60,42,-8,23,-80,-87,-76,-44,21,81,118,65,-18,-117,-12,75,106,15,79,7,-96,-115,-92,-59,30,65,103,88,30,-69,-87,-69,-35,20,88,113,105,-11,-110,-29}, 85), com.pp.gossiphub.Guard.d(new byte[]{27,12,-20,-40,-10,-74,123,90,60,2,-80,-119,-18,-86,105,70,57,73,-63,-55,-84,-128,103,87,45,19}, 90))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,25,85,114,91,-14,-105,-18,-113,40,29,44,76,-121,-55,-18,-5,102,3,123,-61,-30,-121,-20,-65,-39,28,92,125,66,-7,-97,-38,-106,51,43,-13,18,-73,-93,111,-114,43,1,43,77,-124,-56,-31,-55,101,2,125,2,-89,-110,-33,-7,-4,-68,91,124,75,-8,-111,-61}, 88), com.pp.gossiphub.Guard.d(new byte[]{88,82,62,8,-2,-63,-9,-76,122,91,32,6,-79,-106,-17,-94,98,79,32,74,-33,-55,-85,-109,96}, 29))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-84,-89,-87,-50,41,70,99,90,-29,-124,-15,-128,-40,19,93,122,100,58,-39,-2,-49,118,18,89,19,-76,-82,-80,-56,9,77,106,119,42,-55,-18,-53,102,3,122,3,-92,-90,-96,-7,-44,125,26,101,26,-65,-128,119,94,-39,-62,-3,-46,-15,-105,-24,67,109,11,99,10,-82,-125,-89,-63,35,-115,-29,-55,33,-64,-103,-37,-99,58,36,58,94,-109,26,-74,-45,11,83,117,124,-16,-119,-31,-115,42,21,42,79,-94}, 143), com.pp.gossiphub.Guard.d(new byte[]{106,53,22,-28,-63,-12,-96,102,80,55,10,-82,-17,-75,-101,107,90,59,71,-82,-23,-78,-51,34,16,-94,-33,-19,-81,-119,-21,-45,57,19,119,55,-32,-64,-68,-33,69,81,63}, 57)))
                };
            } else if (isDs) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-123,-1,-104,-62,-100,60,49,-7,24,-79,-93,-75,-45,12,82,118,119,-17,-120,-27,-116,45,18,-23,8,-95,-75,101,-124,37,62,33,71,120,-2,-101,-14,-101,60,1,-8,23,-80,-78,-76,-43,58,81,118,115,-18,-118,-53,-117,44,60,40,64,-117,-59,-30,-4,98,7,112}, 194), com.pp.gossiphub.Guard.d(new byte[]{-110,-121,101,95,111,45,-30,-59,-91,-103,41,14,103,33,-32,-55,-80,-62,72,78,85,59,30,-24,-44,-88}, 211))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,30,90,127,109,-9,-111,-40,-108,53,10,49,86,-80,-50,-21,-16,107,13,78,8,-95,-114,101,75,-93,66,103,111,31,-72,-107,-68,-35,36,89,126,71,-10,-110,-39,-109,52,45,48,73,-79,13,-84,-51,38,73,111,102,-26,-125,-4,-125,37,44,32,121,97,61,-36,-3,-23,-71,88,113,91,-11,-109,-34,-110,55,31,47,72,-77,-52,-19,-40,105,15,70,-58,-27,-126,-15,-126,39,53}, 93), com.pp.gossiphub.Guard.d(new byte[]{-46,-60,-94,-99,124,86,119,89,-75,-15,-67,-105,99,87,54,78,-49,-61,-92,-103,125,8,97,70,-55,-53,-96,-119,33,118,94,50,8,-7}, 157))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,116,11,-83,-92,-88,-63,40,69,98,93,-30,-121,-16,-65,-39,16,92,125,101,57,-40,-15,-50,117,19,94,18,-73,-81,-81,-55,10,76,109,118,41,-56,-31,-54,101,2,125,2,-89,-89,-33,-8,-41,124,29,100,25,-66,-113,118,93,-40,-59,-4,-47,-16,-120,-23,64,108,12,98,9,-81,-116,-90,-62,34,-118,-30,-54,32,-1,-104,-40,-100,61,37,57,95,-100,27,-75,-46,12,82,118,125,-17,-120,-30,-116,45,20,41,78,-83}, 142), com.pp.gossiphub.Guard.d(new byte[]{-126,-99,110,92,57,76,-40,-34,-88,-113,98,6,7,29,-13,-61,-78,-109,-33,54,113,42,85,-70,-120,58,119,-123,7,97,67,-69,-111,-5,-49,79,88,56,4,-89,-3,-87,-105}, 209)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-11,121,30,127,22,-77,-118,-77,-44,33,80,104,99,-19,-118,-41,-118,47,23,-21,-58,-27,-126,-42,-126,38,63,95,121,122,-4,-99,-14,-103,62,15,-10,21,-78,-96,114,-111,54,58,46,75,-78,-53,-20,-47,104,0,75,5,-94,-68,-94,-57,46,-65,94,123,96,-5,-99,-34,-104,49,24,53,82,-85,18,-79,-42,10,78,107,115,-21,-115,-62,72,103,0,66,4,-91,-118,-95,-58,-29,126,26,91,27,-68,-84,-72,-48,27,85,114,108}, 60), com.pp.gossiphub.Guard.d(new byte[]{101,54,22,-18,-128,-6,-80,-104,110,92,35,85,-72,-12,-71,-100,122,64,114,87,-80,-20,-69,-98,120,68,39,73,-49,-62,-85,-106,36,106,44,11,-27,-4,-54,-78,-114}, 36))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,53,76,108,103,-23,-114,-23,-122,35,26,35,68,-79,-64,-104,-45,-99,58,36,-6,25,-66,-123,-74,-46,19,83,116,92,-16,-120,-55,-115,42,25,-22,9,-82,-117,-90,-61,58,67,100,102,-32,-71,-108,-67,-38,37,90,127,64,55,30,25,2,-67,-110,49,87,-88,3,-83,-53,35,74,110,78,-25,-127,-29,68,99,4,111,0,88,-109,-35,-6,-44,122,31,102,23,-80,-96,-76,-44,31,81,118,87,46,-51,-22,-2,106,14,69,7,-96,-118,-92,-59,60,65,102,117,-41}, 79), com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-67,-119,110,25,20,18,-32,-48,-72,-45,80,72,32,14,-3,-34,-20,-61,70,95,102,71,-73,71,68,112,48,17,112,127,51,-4,-60,-5,-71,120,72,126}, 158))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{41,-50,-122,-124,-111,119,77,97,48,19,-1,-60,-4,27,-68,-86,120,-105,48,13,52,84,-97,-47,-10,-59,110,11,115,11,-84,-120,104,-121,32,48,36,69,-86,-63,-25,-46,-98,59,35,59,93,-108,-40,-15,-58,117,19,88,18,-73,-126}, 104), com.pp.gossiphub.Guard.d(new byte[]{43,-64,-120,-122,-109,113,75,99,50,-19,-63,-58,-2,-37,60,104,42,28,-3,-45,-10,-74,123,93,38,3,-1,-61}, 106)))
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
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{102,92,49,26,-11,-37,-90,-124,120}, 20).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-84,-127,96,2,57,5,-22,-61,-94,-110,43,76,42,22}, 207).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-125,110,83,92,44,8,-11,-56,-65,-117}, 164).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,85,71,60,35,-30,-49,-88,-114,-104,48,126,52,26,-11,-54,-101,-123,99,92,39,22,-32}, 139).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{125,79,37,11,-18,-42,-75,-98,120,80,38}, 30).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{95,52,23,-73,-43,-82,-123,97,81,33,11,-27,-47,-88,-64,110,94,50,26,-3,-57,-86,-113,107,65,49}, 60).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{-20,-46,-76,-109,121,90}, 156).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-100,98,68,103,2,-26,-53}, 112).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-8,-55,-69,-98,119,89,50,26,-29,-35}, 156).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{57,22,-11,-103,-79,-108,121,86,124,21,-30,-50,-87,-126,98,79,37,30,-26}, 90).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{-67,-120,126,66,46,10,-24,-57}, 202).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-3,-46,-79,-43,123,87,60,89,-9,-52,-71,-35,101,93,35}, 158).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{51,29,-17,-41,-75,-118,99,68}, 80).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-52,-95,-128,34,76,43,4,-19,-119,-91,-105,101,89,59,79,-31,-10,-45}, 175).equals(g.pkg);
        boolean isPf = com.pp.gossiphub.Guard.d(new byte[]{107,95,55,31,-30,-33,-69,-110,97,93,34,4}, 27).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-33,-85,-125,107,94,35,7,-90,-63,-76,-118,119,87,108,7,-31,-13,-46,-13,-104,124}, 51).equals(g.pkg);
        boolean isDs = com.pp.gossiphub.Guard.d(new byte[]{69,37,58,14,-18,-39,-70,-98,112,78,50,4}, 33).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{117,90,57,93,-10,-44,-75,-97,32,94,41,10,-92,-51,-95,-111,99,87,106,7,-27}, 22).equals(g.pkg);
        if (tvGuideHdr != null) {
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,77,-32,-72,-77,-67,-38,52,90,127,84,-9,-112,-20,-108,53,12,49,86,-65,-50,-22,-21,107,12,121,-56,-25,-128,-19,-124,37,29,33,71,96,-2,-101,-14}, 163), com.pp.gossiphub.Guard.d(new byte[]{-118,-114,119,63,74,50,92,-50,-55,-68}, 194))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-73,-47,50,-102,-13,-43,93,81,58,0,-18,-60,-21,-72,102,75,44,3,-15,-124,-117,-117,117,0,20,126,50,-20,-34,-76,-39,72,86,56,16,-8,-108,-14,17,-74,-75,-82,-53,50,75,108,67,-24,-127,-12,-123,35,36,-30,1,-90,-120,-34,-6,-5,123,28,119,24,-80,-79,-75,-46,35,-110,49,86,-100,-50,-21,-58,107,12,121,-56,87,118,101,-124,37,14,33,70,65,-2,-101,-16,-101,60,11,-8,23,-80,-81,-76,-43,32,81,119,104,46,-51,-22,-19,106,15,112,7,-96,-119,-92,-60,5,-127,32,121,109,61,-36,-3,-1,121,30,72,22,-78,-65,126,-110,55,8,47,72,-78,-52,-19,-13,105,15,74,6,-93,-79,99,-126,39,25,95,120,81,-4,-100,-35,-103,61,19,-36}, 87) +
                        com.pp.gossiphub.Guard.d(new byte[]{-37,-3,-47,-74,-105,-107,-102,125,93,33,81,112,9,98,13,-86,-107,106,59,-25,-60,-83,-128,112,80,98,-127,38,62,94,122,113,-5,-100,-23,-104,49,28,53,82,-78,-46,-9,-50,111,8,68,12,-83,-126,105,-120,33,3,37,67,-124,-62,-25,-11,-97,57,58,-4,27,-68,-107,-72,-48,17,85,114,104,-14,-106,-41,79,110,11,75,11,-84,-77,-88,-64,11,69,98,120,-30,-121,-2,-65,-40,51,92,125,94,-7,-97,-36,86,117,18,107,18,-73,-78,-81,-56,27,76,108,103,-23,-114,-24,-122,35,26,-29,2,-89,-122,-33,-8,-62,124,28,69,25,-65,-80,118,52,-28,-61,-66,-120,48,-49,-24,-63,108,13,116,-55,68,72,37,14,-92,-11,-93,-115,117,122,30,-67,-38,61,90,127,71,-9,-112,-3,-108,54,22,-37}, 59) +
                        com.pp.gossiphub.Guard.d(new byte[]{-40,-16,-33,-69,-108,-12,-95,101,81,40,11,-86,-116,43,76,-116,-56,-31,-52,101,2,117,2,-89,-120,31,-66,-37,58,91,124,70,-8,-112,-55,-107,51,52,-14,17,-74,-121,-82,-53,50,-117,42,79,-98,-57,-31,-30,100,5,112,1,-89,-104,-34,-5,-5,-69,90,127,109,-9,-112,-21,-108,53,43,49,87,-126,-50,-21,-7,107,13,68,8,-95,-111,-91,-62,60,66,103,68,-33,-2,-101,-28,-101,61,52,56,81,-119,-43,-13,-12,114,23,76,-49,38,-51,-22,-59,106,14,69,7,-96,-118,-92,-59,60,65,102,74,30,-70,-79,-69,-36,33,-104,55,81,-67,-44,-12,-39,113,23,105,-57,45,-52,-19,-20,105,14,111,6,-93,-106,-93,-60,20,-128,95,120,104,-4,-99,-22,-103,63,54,54,83,-68,18}, 56),
                        com.pp.gossiphub.Guard.d(new byte[]{123,71,-88,-13,-89,-107,36,4,14,0,-11,-15,-35,-75,-36,73,85,58,19,-14,-62,-11,-68,122,70,113,91,-81,-31,-67,-119,101,10,25,9,-23,-61,-87,-61,35,-64,-63,-12,95,-18,-36,-78,-98,118,25,57,2,-30,-38,-7,-128,107,95,51,28,-82,-38,-91,-97,98,9,60,15,-29,-123,-93,-126,111,68,110,85}, 74) +
                        com.pp.gossiphub.Guard.d(new byte[]{19,110,127,46,-12,-33,-80,-38,90,87,62,24,-26,-108,-68,-128,49,98,32,13,-26,-55,-65,-103,41,78,53,9,-24,-124,-89,-112,110,80,91,49,10,-14,-105,-6,-100,118,67,51,7,-76,-59,-77,-99,101,74,110,12,-30,-49,-22,-99,105,87,102,36,-12,-45,-82,-104,32,112,76,125,48,-12,-39,-78,-40,65,87,57,1,-10,-100,-37}, 33) +
                        com.pp.gossiphub.Guard.d(new byte[]{90,-90,-121,-107,-128,104,70,33,21,-96,-72,-19,-87,-99,124,95,126,88,-2,-40,-11,-112,97,93,33,20,-32,-39,-93,-52,127,69,105,10,-2,-42,-92,-105,112,2,50,20,30,-7,-40,-81,-37,121,85,61,22,-8,-39,-83,-45,58,68,32,79,-6,-62,-20,-122,107,81,104,43,-16,-117,-28,-47,55,17,105,126}, 105)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-108,52,21,-1,-48,40,98,44,25,-27,-55,-95,-56,68,78,36,11,-16,-126,-126,-110,-118,119,78,57,9,-70,-110,-8,-72,102,80,58,83,-62,-48,-66,-118,98,10,108,-117,44,51,40,65,-72,-59,-30,-55,98,7,114,63,89,-102,28,-69,-36,14,88,112,113,-11,-110,-3,-110,54,55,47,72,-67,12,-85,-52,26,72,97,76,-27,-126,-13,66,-47,-16,-97,62,91,-80,-37,-4,-57,120,17,122,21,-78,-127,114,-111,54,53,46,75,-66,-53,-19,-18,-88,71,96,99,-28,-123,-6,-127,38,51,94,122,123,59,-38,-1,-21,-73,86,115,113,-13,-108,-50,-112,40,37,-32,12,-83,-110,-87,-50,56,70,99,125,-29,-123,-52,-128,-39,11,-99,60,93,-93,-39,-2,-37,118,18,83,19,-73,-107,90}, 116) +
                        com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-59,-94,-117,-119,-122,97,73,53,69,-85,-125,-124,-108,101,115,30,114,92,-39,-43,-74,-117,99,22,-75,-46,63,82,118,119,-17,-120,-42,-116,44,45,-23,8,-95,-95,-91,-62,25,66,102,109,31,-72,-90,-68,-35,36,89,126,89,-10,-109,-16,-109,53,58,-16,15,-88,-107,-84,-51,8,73,110,113,-26,-126,-55,-125,36,14,32,121,64,61,-36,-3,-56,121,30,104,22,-77,-94,-77,-43,22,-112,-114,-98,125,64,50,74,105,14,66,6,-93,-127,-93,-60,45,64,25,96,-35,59,121,53,22,-21,-61,-10,-76,120,95,117,81,112,9,104,13,-86,-108,-86,-49,32,71,99,65,14}, 47) +
                        com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-60,-94,-117,-19,-91,109,81,35,9,-93,-125,34,71,-123,-1,-104,-9,-100,61,12,57,94,-65,22,-75,-46,53,82,119,79,-17,-119,-46,-116,44,45,-23,8,-95,-108,-91,-61,4,66,103,77,31,-71,-70,-68,-35,40,-103,56,81,-112,-43,-14,-37,114,23,98,15,-88,-72,108,-117,44,60,40,65,-74,-59,-29,-30,98,7,104,-1,30,-69,-77,-69,-36,53,88,113,116,53,19,18,7,-27,-33,-30,-86,127,69,61,15,-82,-120,39,64,-87,-60,-28,-17,97,6,16,62,91,-80,-37,-4,-64,120,17,104,21,-78,-125,114,-111,54,58,46,75,-68,-53,-19,-24,104,1,110,-60}, 47),
                        com.pp.gossiphub.Guard.d(new byte[]{88,-90,-121,-110,-124,116,3,101,45,-31,-22,-48,-66,-108,59,121,49,25,-8,-59,-11,-73,97,71,56,3,-22,-36,-19,-57,43,101,57,13,-23,-122,-107,-123,109,71,45,71,95,124,61,72,-37,123,76,44,24,-69,-58,-83,-99,113,66,112,14,-5,-39,-93,-122,107,93,33,4,-25,-55,-88,-102,44,43}, 105) +
                        com.pp.gossiphub.Guard.d(new byte[]{91,-90,-121,-106,-116,103,72,98,34,-17,-10,-48,-82,-36,52,26,31,13,-14,-38,-11,-37,51,112,62,31,-4,-38,-19,-123,101,10,45,26,-24,-42,-95,-117,116,76,97,1,17,-6,-99,-88,-102,106,25,25,7,-26,-39,-83,-45,125,67,112,45,-31,-62,-65,-97,42,104,36,11,-88,-81}, 105) +
                        com.pp.gossiphub.Guard.d(new byte[]{-76,-120,-27,-79,112,71,97,71,51,-5,-53,-71,-105,61,25,62,24,-28,-107,-104,-106,100,84,60,79,-52,-44,-68,-118,121,90,104,79,-53,-60,-68,-61,78,87,110,127,79,-83,-116,-14,-38,63,24,35,25,-14,-45,-65,-105,49,113,58,26,-30,-127,-113,-104,96,94,34,71}, 135)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{98,6,103,-15,-34,58,112,58,15,-9,-37,-65,-42,86,70,42,2,-27,-33,-17,-93,100,66,46,24,-87,-4,-66,-123,106,75,45,66,-86,-128,-16,-82,-104,114,27,10,24,-10,-46,-70,-46,52,-45,-12,-21,112,9,112,13,-86,-127,-86,-49,58,71,97,98,36,-61,-28,-10,96,56,57,61,90,-75,-38,-2,-1,119,16,101,-44,-13,-108,-62,-112,41,4,45,74,-69,10,-87,-50,43,70,99,90,-29,-124,-19,-128,-39,44,-99,60,93,-100,-39,-2,-49,118,19,120,19,-75,-74,112,-113,40,62,-20,11,-84,-84,-88,-63,25,69,99,104,47,-63,-26,-25,-98,59,3,59,92,-128,-40,-16,-5,117,18,70,-46,-15,-106,-10,-114,43,0,43,77,-114,-56,-30,-62,-113}, 130) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,29,113,-42,55,117,58,29,-3,-63,-15,-33,47,125,56,30,-20,-49,-23,-57,39,97,32,9,-16,-126,33,70,83,-2,-102,-37,-101,60,34,56,80,-111,21,-76,-43,21,81,118,117,-18,-118,-63,-117,44,50,40,65,-72,-59,-30,-51,98,7,100,63,89,-106,28,-69,-36,33,88,113,116,-11,-110,-59,-110,54,61,47,72,-94,-52,-19,-44,-87,72,97,64,-27,-126,-4,-126,38,63,95,121,122,60,122,42,9,-12,-50,-10,21,-78,-97,-78,-41,46,-113,-126,-126,111,64,106,63,-23,-53,-77,-128,36,-61,-28,-57,96,57,1,61,90,-77,-38,-4,-36,-99}, 155) +
                        com.pp.gossiphub.Guard.d(new byte[]{-37,-3,-48,-74,-105,-15,-71,113,69,55,29,-73,-113,46,75,-86,-53,-20,-42,104,0,89,5,-93,-92,98,-127,38,45,94,122,123,-5,-100,-12,-104,48,49,53,82,-95,18,-79,-42,9,78,107,68,-21,-116,-5,-120,33,51,-27,-52,-29,-124,-17,-128,-40,19,93,122,84,-6,-97,-26,-105,48,32,52,84,-97,-47,-10,-41,-82,77,107,67,-22,-114,-18,-121,33,3,-19,-61,-30,-121,-45,127,89,-36,-55,-81,-107,52,108,54,6,-78,-108,51,84,-87,-48,-24,-29,109,10,97,10,-81,-105,-89,-64,36,-124,35,68,-108,-64,-103,-10,-99,59,54,58,95,-121,-41,-15,-8,116,21,98,17,-73,-92,-82,-53,62,-117,42,79,-99,-57,-32,-43,100,4,67,1,-90,-73,31}, 59),
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-116,-31,-76,-98,110,29,123,55,-5,-52,-74,-108,126,21,23,1,-21,-63,-92,-128,46,96,37,5,-17,-37,-24,-77,127,70,43,12,-20,-127,-21,-1,-79,109,89,53,90,-55,-39,-71,-109,121,19,115,6,-2,-112,-82,-101,121,67,102,9,-26,-58,-87,-125,102,80,109,104}, 131) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,-81,-128,-17,-73,-98,119,27,25,22,-15,-39,-91,-43,59,19,1,4,-30,-56,-85,-51,35,11,13,12,-27,-44,-26,-116,106,3,38,19,-17,-17,-38,-78,-117,117,26,56,22,-13,-106,-95,-107,99,18,16,0,-1,-62,-76,-52,100,88,105,36,-24,-59,-82,-60,85,67,45,21,26,-80,-73}, 98) +
                        com.pp.gossiphub.Guard.d(new byte[]{-115,-13,-36,78,73,60,88,-80,-6,-80,-126,118,94,118,80,-23,-63,-65,-52,71,79,63,13,-21,-122,-121,-99,115,67,50,19,95,-74,-16,-67,-125,58,117,46,89,-74,-121,-28,-61,59,17,118,79,-35,-35,-87,-114,110,9,27,2,-22,-64,-89,-105,109,83,97}, 190)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{126,26,123,-43,58,30,20,22,-29,-37,-73,-101,50,97,57,1,-82,-25,-83,-122,42,2,104,40,-10,-64,-86,-61,82,64,46,58,18,-70,-100,59,92,-125,-40,-15,-56,117,18,121,18,-73,-126,-81,-55,10,-116,43,76,-98,-56,-32,-31,101,2,109,2,-90,-89,-33,-8,-51,-68,91,124,106,-8,-111,-4,-107,50,3,-14,17,-74,-125,-82,-53,50,75,108,69,-24,-127,-12,69,100,5,68,1,-90,-89,-34,-5,-48,123,29,94,-40,-9,-112,-58,84,115,20,84,16,-87,-79,-83,-53,0,-121,41,78,-65,-58,-29,-37,99,4,88,0,88,-109,-35,-6,-18,-70,89,126,78,-10,-109,-8,-109,53,54,48,74,-86,39}, 158) +
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,4,-27,-54,74,71,46,8,-10,-124,-20,-62,81,73,81,45,93,-77,-101,-104,-106,119,68,34,16,-26,-64,-14,17,-74,-125,-82,-54,11,75,108,114,-24,-128,-63,69,100,5,69,1,-90,-123,-34,-6,-15,123,28,66,24,-79,-120,-75,-46,61,82,119,84,-17,-119,-58,76,107,12,113,8,-95,-92,-91,-62,21,66,102,109,31,-72,-110,-68,-35,36,-103,56,81,-80,-43,-14,-52,114,22,79,15,-87,-86,108,42,-6,-39,-92,-98,38,-59,-30,-49,98,7,126,-1,-78,114,95,48,90,-49,-39,-69,-125,112,20,-77,-44,55,80,105,81,-19,-118,-29,-118,44,12,-51}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-68,-36,51,-105,-8,-48,69,65,53,20,-9,-106,-16,15,-88,-117,-84,-51,53,73,111,120,-26,-126,-61,67,98,7,120,63,89,-112,-36,-3,-27,121,31,80,22,-77,-88,115,-110,55,54,47,72,-91,-52,-19,-40,105,14,82,-58,45,-60,-27,-52,97,7,50,62,91,-77,-37,-4,-57,120,17,67,21,-77,-66,-78,-41,40,-113,46,74,-92,-53,-19,-62,104,0,96,-52,36,-61,-28,-14,-96,-72,-1,-88,-120,116,23,13,25,-25,-111,-11,20,-75,-118,-79,-41,2,78,107,70,-21,-116,-10,-120,33,7,-27,4,-91,-73,-95,-58,-41,126,26,81,27,-68,-90,-72,-48,27,85,114,67,-14,-106,-37,-113,40,31,-20,11,-84,-68,-88,-63,54,69,99,98,-30,-121,-24,126}, 92),
                        com.pp.gossiphub.Guard.d(new byte[]{-113,-13,-36,79,91,41,88,-80,-6,-76,-127,125,81,57,80,-33,-57,-93,-52,65,75,36,72,-84,-122,-118,-108,102,76,97,48,30,-16,-40,-80,-36,58,77,55,87,-9,-64,-96,-100,63,82,63,1,-32,-56,-81,-97,36,35}, 190) +
                        com.pp.gossiphub.Guard.d(new byte[]{64,-65,-112,-97,-121,110,71,107,41,-26,-63,-87,-107,37,11,99,50,-24,-50,-52,-2,-46,60,121,53,22,-21,-61,-77,-121,103,19,59,31,-80,-53,-68,-126,124,79,37,30,-26,-121,-89,-117,96,3,54,0,-16,-65,-1,-83,-116,119,67,121,23,-27,-106,-103,-101,112,89,113,38,-18,-62,-72,-119,37,32}, 114) +
                        com.pp.gossiphub.Guard.d(new byte[]{99,65,-82,-8,-65,-114,42,14,27,19,-25,-62,-95,-60,34,71,47,45,94,-50,-56,-70,-99,124,24,21,15,-27,-43,-96,-127,49,24,2,15,-11,-116,-121,-100,39,8,117,83,-75,-115,-29,-60,33,97,74,42,18,-79,-17,-69,-119,56,100,38,16,-15,-41,-13}, 80)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-5,-99,-2,86,-73,-111,-103,-107,102,92,50,24,-81,-22,-65,-115,108,69,39,72,-61,-55,-78,-118,35,9,97,47,15,-5,-45,-4,-85,123,87,61,27,-79,-107,52,85,-120,-47,-10,-47,110,11,102,11,-84,-101,-88,-64,1,-123,36,69,-107,-63,-25,-40,-98,59,18,59,93,-98,-40,-15,-58,-75,84,117,97,-15,-106,-27,-114,43,28,-21,10,-81,-124,-89,-64,59,68,101,78,-31,-122,-115,126,-99,58,61,58,95,-96,-41,-16,-39,116,20,85,-47,-16,-119,-35,77,108,13,79,9,-82,-72,-90,-62,15,-114,34,71,-72,-1,-104,-30,-100,61,35,57,95,-102,-42,-13,-31,-77,82,119,73,-17,-120,-31,-116,44,45,41,77,-93,44}, 27) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,54,24,-31,-50,78,67,34,4,-6,-120,-24,-58,86,80,34,15,-24,-50,-34,-2,-46,60,124,63,20,-21,-105,54,83,-72,-45,-11,-10,112,9,85,13,-85,-84,106,-119,46,32,38,67,-98,-61,-27,-20,96,57,37,61,90,-91,-38,-1,-42,119,16,113,20,-76,-71,113,-112,41,22,45,74,-119,-54,-17,-2,103,1,72,4,-91,-115,-95,-58,-63,-66,93,122,93,-6,-97,-25,-105,49,42,52,84,-107,17,17,31,-2,-63,-75,-53,-22,-113,-28,-121,32,27,-28,-81,109,66,43,127,40,-4,-48,-82,-97,57,-40,-15,-48,117,18,108,18,-73,-104,-81,-53,41,-90}, 114) +
                        com.pp.gossiphub.Guard.d(new byte[]{-70,-34,49,-103,-10,-46,71,71,51,22,-11,-120,-18,13,-86,-115,-86,-49,55,71,97,122,-28,-124,-59,65,96,57,6,61,91,-106,-38,-1,-25,119,17,82,20,-75,-82,113,-112,41,40,45,74,-93,-54,-17,-38,103,0,80,-60,43,-62,-25,-50,-97,57,48,60,93,-75,-39,-2,-55,118,19,65,19,-75,-68,-80,-55,54,-115,44,76,-94,-55,-17,-52,102,2,98,-54,34,-63,-26,-52,94,-70,-3,-82,-114,118,21,3,23,-27,-109,-13,18,-73,-120,-81,-55,0,76,109,64,-23,-114,-8,-122,35,5,-29,2,-89,-75,-33,-8,-43,124,28,87,25,-66,-88,-74,-46,25,83,116,65,-16,-120,-59,-115,42,25,-22,9,-82,-78,-90,-61,52,67,101,96,-32,-71,-106,124}, 90),
                        com.pp.gossiphub.Guard.d(new byte[]{70,-72,-107,-128,-110,98,17,119,35,-17,-40,-94,-120,98,9,12,21,-25,-62,-85,-115,34,101,47,40,16,-67,-105,-5,-75,105,93,57,86,-59,-43,-67,-105,125,23,111,26,-30,-116,-86,-97,125,71,106,5,-22,-54,-83,-121,98,84,17,84}, 119) +
                        com.pp.gossiphub.Guard.d(new byte[]{-6,-55,38,117,45,0,-23,-127,-125,-80,-105,115,79,123,85,-71,-21,-93,-105,120,93,61,19,-79,-97,-17,-87,104,65,56,74,-32,-58,-25,-126,119,75,51,6,-18,-41,-47,-2,-100,114,95,122,13,-7,-57,-10,-76,100,67,62,8,-80,-64,-68,-51,64,68,41,2,-88,-15,-89,-119,113,70,108,107}, 200) +
                        com.pp.gossiphub.Guard.d(new byte[]{108,80,-67,-23,-88,-97,57,31,4,2,-12,-45,-74,-43,49,86,32,28,-83,-1,-65,-117,110,77,103,36,-4,-44,-94,-111,114,0,23,19,28,-28,-101,-106,-113,54,23,100,64,-92,-102,-14,-41,48,110,59,25,-29,-122,-98,-120,120,7,21,21,-31,-58,-90,-64}, 95)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-113,41,10,-30,-53,45,101,41,18,-24,-58,-84,-61,85,64,54,58,22,-14,-48,-65,-64,85,89,36,2,-75,-25,-89,-109,127,84,111,69,-83,-29,-69,-113,103,8,23,7,-21,-63,-81,-59,33,-64,-103,-60,-99,58,5,58,95,-78,-41,-16,-57,116,20,85,-47,-16,-119,-39,-115,43,44,42,79,-90,-57,-31,-30,100,5,114,-63,-32,-71,-83,-67,-38,49,90,127,72,55,-42,-13,-40,115,20,111,16,-87,-126,-83,-54,57,-118,41,78,-127,-58,-29,-36,99,4,109,0,88,-103,29,-68,-35,9,-103,56,81,-109,-43,-14,-20,114,22,91,-62,-18,-117,-12,-117,44,22,40,65,-97,-59,-29,-18,98,7,85,-1,30,-69,-123,-69,-36,53,88,112,113,-11,-111,-9,120}, 111) +
                        com.pp.gossiphub.Guard.d(new byte[]{-99,59,19,-12,-39,91,88,63,27,-25,-109,-3,-47,85,65,43,31,-21,-46,-22,-58,40,96,35,8,-9,-125,34,71,-84,-1,-103,-38,-100,61,33,57,95,-112,22,-75,-46,20,82,119,106,-17,-119,-64,-116,45,49,41,78,-71,-58,-29,-54,99,4,101,0,88,-107,29,-68,-35,34,89,126,117,-10,-109,-62,-109,53,60,48,73,-95,-51,-22,-43,-86,73,110,65,-26,-125,-5,-125,37,62,32,120,121,61,125,43,10,-11,-63,-9,22,-77,-104,-77,-44,47,-112,-125,-127,110,71,107,60,-24,-60,-78,-125,37,-60,-27,-60,97,6,0,62,91,-76,-37,-1,-35,-110}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{-76,-44,59,-97,-16,-56,89,76,58,14,-83,-119,40,65,-96,-59,-30,-36,98,6,95,63,89,-102,28,-69,-36,10,88,112,105,-11,-109,-44,-110,55,29,-17,14,-85,-86,-85,-52,33,72,97,84,-27,-126,-42,66,-87,64,25,112,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-57,-111,55,34,46,75,-76,11,-86,-50,32,71,97,78,-28,-124,-28,72,-96,127,24,78,-36,60,123,44,12,-8,-101,-127,-107,99,21,113,-112,41,22,45,75,-122,-54,-17,-62,103,0,122,4,-91,-125,97,-128,-39,11,93,122,83,-6,-98,-43,-105,48,42,52,84,-97,-47,-10,-33,110,10,71,11,-84,-101,104,-121,32,48,36,69,-78,-63,-25,-34,-98,59,20,-6}, 84),
                        com.pp.gossiphub.Guard.d(new byte[]{2,124,81,-60,-50,-66,-51,43,103,43,28,-26,-60,-82,-59,83,66,52,4,-24,-16,-46,-71,-58,87,91,42,12,-73,-27,-95,-107,125,86,113,91,-81,-31,-67,-119,101,10,25,9,-23,-61,-87,-61,35,86,46,64,30,-21,-55,-77,-42,121,86,54,25,-13,-42,-96,-35,24}, 51) +
                        com.pp.gossiphub.Guard.d(new byte[]{41,20,121,40,-2,-43,-66,-44,80,93,56,30,-4,-114,-30,-52,78,68,44,26,-32,-33,-27,-53,35,101,36,13,12,-66,-44,-78,-37,126,75,55,7,-14,-38,-93,-99,50,80,62,11,-82,-39,-83,-101,42,104,56,23,-22,-36,-28,-116,112,1,12,48,29,-10,-100,-115,-101,117,77,50,88,-97}, 27) +
                        com.pp.gossiphub.Guard.d(new byte[]{34,30,111,59,-2,-55,-21,-51,94,73,49,3,-94,-124,-91,-115,115,0,104,63,11,-7,-101,-104,-128,104,86,37,6,-76,-101,-97,-112,104,15,2,27,-94,-117,-8,-36,56,14,102,67,-92,-30,-73,-107,111,50,106,60,12,-69,-23,-87,-99,114,82,116}, 17)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-49,-87,-122,-30,-88,98,87,47,3,23,-66,-2,-82,-102,96,64,120,54,-1,-40,-12,-40,50,126,32,10,-32,-115,-100,-118,100,76,36,64,-90,69,98,121,-30,-121,-2,-65,-40,55,92,125,72,-7,-97,-48,86,117,18,68,18,-74,-73,-81,-56,35,76,108,109,-23,-114,-9,70,101,2,80,2,-89,-118,-33,-8,-51,-68,91,124,85,-8,-111,-24,-107,50,31,50,87,-94,15,-82,-53,10,75,108,81,-24,-127,-22,-123,35,36,-30,1,-90,-116,30,-67,-38,30,90,127,103,-9,-111,-34,89,115,20,105,16,-87,-111,-83,-54,18,74,110,101,-25,-128,-48,68,99,4,120,0,89,-78,-35,-5,-4,122,28,124,-3}, 42) +
                        com.pp.gossiphub.Guard.d(new byte[]{71,97,77,42,3,1,14,-23,-15,-51,-3,-45,59,123,52,21,-8,-106,-6,-44,84,87,60,3,-81,78,107,64,-21,-115,-50,-120,33,61,37,67,-124,2,-95,-58,-8,126,27,70,27,-67,-76,-72,-47,13,85,114,77,-14,-105,-2,-113,40,9,44,76,-127,9,-88,-63,62,69,98,97,-30,-121,-42,-65,-39,16,92,125,85,-7,-98,-23,86,117,18,117,18,-73,-113,-81,-55,18,76,108,109,41,105,55,22,-23,-35,-29,2,-89,-116,-33,-8,-61,-68,-9,-75,-102,115,23,0,20,-8,-58,-73,-47,-16,-119,-24,-115,42,20,42,79,-96,-57,-29,-63,-114}, 167) +
                        com.pp.gossiphub.Guard.d(new byte[]{-110,54,25,-31,-50,42,127,63,11,-18,-51,-32,-58,-27,-126,-27,-126,39,31,95,121,98,-4,-100,-35,89,120,17,110,21,-77,-66,-78,-41,15,79,105,106,-20,-115,-42,73,104,1,64,5,-94,-117,-94,-57,50,127,24,72,-36,51,-38,-1,-42,119,17,88,20,-75,-99,-79,-42,49,78,107,121,-21,-115,-60,-120,33,30,-27,4,-92,-118,-95,-57,-44,126,26,122,-46,58,-39,-2,-28,-74,-110,-107,-122,102,94,125,59,-17,-35,-21,-53,-22,-113,-16,-121,33,40,36,69,-88,-63,-26,-32,-98,59,29,-5,26,-65,-83,-73,-48,61,84,116,127,-15,-106,-48,-114,42,33,43,76,-71,-56,-32,-19,101,2,113,-62,-31,-122,-86,-66,-37,44,91,125,120,-8,-111,-2,84}, 114),
                        com.pp.gossiphub.Guard.d(new byte[]{-32,-34,47,122,44,28,-85,-115,-123,-119,114,72,38,12,-93,-31,-77,-127,-123,103,29,29,18,-9,-103,-13,-41,89,69,49,29,-78,-31,-79,-127,107,65,107,75,-2,-58,-24,-122,115,81,43,78,-31,-50,-82,-79,-101,126,72,117,112}, 209) +
                        com.pp.gossiphub.Guard.d(new byte[]{-119,-12,-39,72,94,53,30,-76,-16,-67,-104,126,92,110,66,-84,-22,-89,-124,103,7,105,69,-61,-58,-81,-110,32,118,80,125,24,-23,-43,-87,-100,120,65,59,84,-14,-36,-75,-48,123,79,61,76,-54,-38,-71,-124,126,6,42,22,-93,-18,-82,-125,-108,62,107,61,23,-17,-36,-10,-3}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{81,-81,-128,-22,-83,-104,60,28,9,13,-7,-48,-77,-46,52,85,61,3,-80,-4,-70,-116,107,78,106,43,-15,-41,-89,-106,119,3,106,44,-31,-25,-98,-111,-118,53,26,107,77,-89,-97,-11,-46,51,115,36,4,-32,-125,-103,-115,123,10,26,24,-30,-61,-95,-59}, 98)
                ));
            } else if (isPf) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-65,-39,58,-110,-5,-35,85,89,34,24,-10,-36,-13,-94,116,94,40,27,-28,-62,-21,-84,123,71,52,18,-91,-30,-94,-114,109,0,20,126,50,-20,-34,-76,-39,72,86,56,16,-8,-108,-14,17,-74,-75,-82,-53,50,75,108,67,-24,-127,-12,-123,35,36,-30,1,-90,-120,-34,-6,-5,123,28,119,24,-80,-79,-75,-46,35,-110,49,86,-100,-50,-21,-58,107,12,121,-56,-25,-128,-23,-124,37,28,33,70,83,-2,-101,-18,91,122,31,94,23,-80,-115,-76,-43,62,81,119,104,46,-51,-22,-8,-86,73,110,98,-26,-125,-37,-125,37,42,-19,63,88,-91,-36,-3,-59,121,30,78,22,-78,-71,-77,-44,4,-112,47,72,-76,-52,-19,-58,105,15,64,6,-96,-128,73}, 95) +
                        com.pp.gossiphub.Guard.d(new byte[]{-37,-3,-47,-74,-105,-107,-102,125,93,33,81,-65,-113,-117,-125,105,89,45,16,-88,-120,-26,-94,97,78,49,65,96,57,18,61,91,-100,-38,-1,-29,119,17,82,-44,-13,-108,-42,-112,41,52,45,75,-122,-54,-17,-13,103,0,123,4,-91,-116,-95,-58,-37,126,26,87,-37,-6,-97,-32,-105,48,55,52,85,-124,-47,-9,-30,110,11,99,11,-84,-105,104,-121,32,3,36,69,-67,-63,-25,-64,-98,58,59,-5,-69,105,72,59,15,-75,84,117,94,-15,-106,-15,78,-63,-61,-88,-127,41,126,38,10,-16,-63,-29,2,-89,-122,-33,-8,-62,124,29,114,25,-67,-109,92}, 59) +
                        com.pp.gossiphub.Guard.d(new byte[]{84,116,91,63,16,104,61,-7,-51,-84,-113,46,8,-89,-64,35,68,101,93,-31,-121,-96,-66,-38,27,-101,58,95,-96,-41,-15,-8,116,21,77,17,-73,-88,-82,-53,16,-117,42,79,-114,-57,-32,-51,100,5,112,1,-90,-118,30,117,-100,61,20,57,95,-102,-42,-13,-37,115,20,111,16,-87,-69,-83,-53,6,74,111,80,39,-58,-30,-52,99,5,106,0,88,-72,20,124,-101,60,42,-8,-48,87,64,32,28,-65,-27,-79,-97,41,13,-84,-51,50,73,111,106,-26,-125,-18,-125,36,30,32,121,95,61,-36,-3,-17,121,30,127,22,-78,-71,-77,-44,14,80,104,99,-19,-118,-5,-118,46,35,39,64,-73,4,-93,-60,20,64,25,110,29,-69,-70,-70,-33,48,-106}, 180),
                        com.pp.gossiphub.Guard.d(new byte[]{15,115,92,-49,-37,-87,-40,48,122,52,1,-3,-47,-71,-48,95,75,35,11,-2,-61,-89,-56,65,84,42,23,-9,-126,-121,-127,-109,114,29,119,91,-43,-55,-67,-103,54,101,53,29,-9,-35,-9,-49,122,66,108,10,-1,-35,-89,-54,101,74,42,13,-25,-62,-76,-15,-12}, 62) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,-83,-126,-111,-119,-100,117,29,31,20,-13,-41,-85,-41,57,21,17,29,-9,-61,-73,-106,46,2,108,44,-17,-60,-69,-57,111,75,100,7,-16,-50,-80,-69,-111,106,82,123,27,-9,-36,-9,-126,116,68,115,51,-31,-64,-93,-105,45,67,57,74,-59,-57,-92,-115,37,114,34,14,-12,-59,-111,-44}, 100) +
                        com.pp.gossiphub.Guard.d(new byte[]{-107,-21,-60,86,81,36,64,88,-51,-55,-67,-100,127,30,120,17,-7,-57,-12,-96,102,80,55,10,-82,-17,-75,-101,107,90,59,71,-82,-24,-91,-101,34,109,54,113,94,-81,-119,-21,-45,57,30,119,55,-32,-64,-68,-33,69,81,63,78,-34,-36,-82,-113,109,9}, 166)
                ));
            } else if (isDs) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-12,92,-79,-105,-125,-113,120,66,40,2,-87,-20,-94,-125,117,4,16,7,-32,-128,-5,-73,-117,121,73,122,82,-72,-8,-90,-112,122,19,2,16,-2,-54,-94,-54,44,-53,-20,-13,104,1,120,5,-94,-119,-94,-57,50,127,25,90,-36,-5,-100,-50,-104,48,49,53,82,-67,-46,-10,-9,111,8,125,-52,-21,-116,-38,-120,33,12,37,66,-77,2,-95,-58,-45,126,27,98,27,-68,-107,-72,-47,36,-107,52,85,-108,-47,-10,-41,110,11,96,11,-83,-82,104,-121,32,54,-28,3,-92,-92,-96,-7,-31,125,27,80,-41,-7,-98,-17,-106,51,11,51,84,-120,-48,-24,-29,109,10,94,-54,-23,-114,-2,-122,35,8,35,69,-122,-64,-102,-6,119}, 21) +
                        com.pp.gossiphub.Guard.d(new byte[]{106,14,96,-55,38,102,43,10,-20,-46,-32,-16,-34,82,68,34,29,-4,-42,-9,-39,53,115,54,31,-30,-112,47,72,-95,-52,-20,-19,105,14,92,6,-94,-93,99,-126,39,39,95,120,103,-4,-100,-41,-103,62,44,54,83,-86,-45,-12,-33,112,9,106,13,-85,-96,106,-119,46,31,38,67,-122,-61,-28,-9,96,56,51,61,90,-76,-38,-1,-58,-73,86,115,82,-13,-108,-18,-112,40,49,45,75,-116,10,8,24,-9,-54,-68,-60,-29,-124,-19,-128,-39,32,-99,-112,-108,121,82,120,33,-9,-39,-95,-106,50,-47,-10,-55,110,11,115,11,-84,-127,-88,-62,34,-81}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-42,-80,-99,-5,-88,110,88,63,18,-79,-107,52,85,-76,-47,-10,-48,110,10,83,11,-83,-82,104,-121,32,29,36,68,-113,-63,-26,-64,-98,58,59,59,92,-123,24,-73,-48,19,84,117,90,-15,-106,-3,-114,43,57,-21,-62,-23,-114,-23,-122,34,41,35,68,-82,-64,-103,-32,-99,58,46,58,94,-107,-41,-16,-51,-76,83,117,89,-16,-120,-27,-115,43,13,-29,-55,-24,-127,-43,69,-93,-30,-73,-107,111,50,106,60,12,-68,-102,57,94,-81,-42,-14,-7,115,20,123,16,-87,-111,-83,-54,42,-118,41,78,-110,-58,-29,-52,99,5,76,0,89,-127,-35,-5,-10,122,31,104,23,-79,-66,-76,-43,32,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,101}, 65),
                        com.pp.gossiphub.Guard.d(new byte[]{40,22,119,34,-12,-60,-13,-43,93,81,58,0,-18,-60,-21,-82,108,77,55,70,-42,-63,-94,-62,69,73,73,59,15,-68,-112,-6,-74,104,82,56,85,-60,-46,-68,-108,124,8,110,25,-29,-117,-85,-100,124,72,107,6,-21,-51,-84,-124,99,107,16,87}, 25) +
                        com.pp.gossiphub.Guard.d(new byte[]{19,110,127,46,-12,-33,-80,-38,90,87,62,24,-26,-108,-4,-46,94,72,54,9,-24,-62,-21,-59,41,111,34,11,-10,-124,-86,-116,33,68,77,49,13,-8,-44,-83,-105,56,86,56,17,-76,-57,-77,-127,48,110,62,29,-32,-46,-22,-122,122,7,10,10,-25,-56,-30,-73,97,115,75,56,82,-111}, 33) +
                        com.pp.gossiphub.Guard.d(new byte[]{14,114,91,-49,-54,-67,-41,49,102,32,18,-11,-44,-9,-49,104,66,62,75,-39,-35,-87,-128,99,5,6,26,-14,-64,-77,-84,-34,53,113,58,2,-71,-12,-95,-40,53,6,102,66,-72,-112,-23,-50,76,89,63,5,-92,-4,-90,-106,37,119,51,7,-28,-60,-98}, 61)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-125,37,6,-18,-1,-39,81,93,46,20,-6,-48,-9,-79,122,71,32,27,-31,-112,-121,-113,127,78,36,24,-87,-125,-25,-87,117,65,45,66,-47,-63,-47,-69,-111,59,27,-70,-33,2,87,112,75,-12,-107,-8,-111,54,29,46,74,-117,11,-86,-49,31,71,97,98,-28,-123,-20,-127,39,24,94,123,76,59,-38,-1,-21,119,16,127,20,-75,-126,113,32,-33,-114,45,74,-71,-54,-18,-29,103,0,82,4,-92,-87,97,-128,-39,4,93,122,73,-6,-98,-33,87,118,19,82,19,-76,-119,-80,-55,34,77,107,108,42,-55,-18,-12,-90,69,98,102,-30,-121,-33,-65,-39,22,-111,59,92,-95,-40,-15,-55,117,18,74,18,-74,-67,-81,-56,24,-116,43,76,-80,-56,-31,-54,101,3,68,2,-92,-124,53}, 99) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,13,97,-58,39,-58,-29,-59,99,5,76,0,89,-82,-35,-6,-47,122,31,121,23,-80,-117,-76,-43,27,81,118,71,46,-51,-22,-50,106,14,79,7,-96,-80,-92,-60,5,-127,-123,-79,-101,111,91,34,90,-74,-104,-108,-103,124,90,32,82,-66,-112,-120,-117,96,95,107,-118,47,4,39,65,-126,-60,-27,-7,97,7,56,-2,29,-70,-111,-70,-33,3,87,112,93,-12,-108,-33,-111,54,9,46,75,-94,-53,-20,-51,104,0,77,-59,-28,-123,-6,-127,38,29,94,123,106,-5,-99,-44,-104,49,25,53,82,-83,18,-79,-42,61,78,107,83,-21,-116,-33,-120,32,33,-27,-91,115,82,45,25,95,126,27,112,27,-68,-121,120,59,-7,-42,-65,-45,68,80,60,26,-21,-115,44,77,-84,-55,-18,-40,102,3,108,3,-89,-123,74}, 139) +
                        com.pp.gossiphub.Guard.d(new byte[]{-107,51,26,-4,-47,55,99,43,27,-23,-57,-19,-55,-24,-127,-61,-123,34,9,34,71,-74,-1,-104,-11,-100,60,61,-7,24,-79,-124,-75,-45,20,82,119,93,-17,-119,-54,-116,45,24,-23,8,-95,-118,-91,-62,61,66,103,103,31,-72,-105,-68,-35,36,89,126,79,54,29,-76,-43,60,81,119,98,-18,-117,-29,-117,44,23,40,65,-109,-59,-29,-18,98,7,120,-1,30,-70,-108,-69,-35,63,88,112,80,60,20,-77,-44,2,-112,-24,-81,68,12,10,31,-3,-57,-25,-74,105,69,58,69,-95,-120,95,120,69,-4,-99,-10,-103,63,54,54,83,-120,19,19,56,-80,-32,-128,-60,44,-53,-20,-59,104,0,75,5,-94,-116,-94,-57,44,127,24,100,28,-67,-124,-71,-34,39,-106,53,82,-122,-46,-9,-64,111,9,76,12,-83,-126,104}, 117),
                        com.pp.gossiphub.Guard.d(new byte[]{-122,-8,-43,64,82,34,81,-73,-29,-81,-104,98,72,34,73,-49,-56,-75,-106,109,83,98,41,-31,-19,-36,-78,-114,59,17,121,55,-25,-45,-69,-44,67,83,63,21,-29,-119,-19,-104,100,10,38,24,-30,-56,-27,-123,109,70,97,1,10,-22,-46,-15,-120,99,87,59,89,-100}, 183) +
                        com.pp.gossiphub.Guard.d(new byte[]{76,-77,-100,-117,-109,122,83,119,51,-5,-47,-95,-107,104,16,96,78,-50,-61,-94,-124,122,8,104,70,-62,-63,-82,-111,33,70,77,49,16,-68,-33,-88,-106,104,83,57,2,-6,-109,-1,-49,48,91,47,29,-84,-22,-70,-103,100,94,102,10,-10,-125,-114,-114,99,116,30,11,29,-9,-49,-68,-42,29}, 126) +
                        com.pp.gossiphub.Guard.d(new byte[]{90,-90,-121,-107,-128,104,70,33,21,-96,-72,-14,-72,-118,126,86,126,88,-15,-39,-89,-44,95,87,39,21,-29,-114,-113,-107,123,75,58,27,-89,-114,-120,-123,123,2,13,22,81,-66,-113,-20,-53,51,25,126,87,-30,-44,-92,-45,53,112,25,79,-49,-40,-72,-124,42,121,36,6,-1,-126,-28,-123,109,83,96,30,55,-67,-35,-82,-114,118,85,54,2,-4,-37,-67,-45}, 105)
                ));
            }
        }
    }

    private void refreshDetailAccessState(GameEntry g) {
        if (g == null) return;
        boolean licensed = isGameAllowedByLicense(g.id);
        if (tvDetLicPill != null) {
            if (licensed) {
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{116,41,71,-45,-14,-105,-42,-113,40,5,44,77,-72,-55,-18,-14,102,3,101}, 150), com.pp.gossiphub.Guard.d(new byte[]{94,71,105,57,109,25,58,-38,-9,-104,-73,85}, 188)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{123,28,107,24,-79,-93,-75,-46,50}, 155), com.pp.gossiphub.Guard.d(new byte[]{113,19,56,-47,-4,-100}, 61))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-54,33,-117,42,79,-82,-57,-32,-38,100,5,106,-63,40,40,30,25,29,-30,-55,-16}, 78), com.pp.gossiphub.Guard.d(new byte[]{-70,-116,-113,-117,112,91,103,54,-23,-59,-83}, 141))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{44,76,-93,-55,-17,-63,-90,69,98,69,-30,-121,-1,-65,-40,53,-100,-13,-55,41,24,19,23,-20,-57,-6}, 204), com.pp.gossiphub.Guard.d(new byte[]{-25,-61,50,117,49,22,-3,-115,-100,-121,107,71}, 212))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-3,-114,43,18,43,76,-114,-56,-31,-51,101,2,92,2,-89,-98,-33,-8,-6,124,29,116,-39,48,123,63,19,-15,-57,-69,-100,117,6}, 17), com.pp.gossiphub.Guard.d(new byte[]{36,-18,-64,-96,-112,106,79,36,64,47,-14,-36,-78}, 104))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{29,-10,-53,-92,-97,101,92,50,0,-13,-33,-67}, 122).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{45,2,-31,-123,-89,-116,122,64,35,2,-27,-50,-89,-110,46,120,81,46,15,-14,-54,-79,-103,101,84,58,6}, 78).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{34,5,-18,-57}, 69) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-56,-98,58,59,59,92,-73,24,-73,-48,45,84,117,77,-15,-106,-3,-114,42,43,43,76,-100,-56,-32,-21,101,2,92,-62,-31,-122,-86,-66,-37,44,91,124,71,56,-41,-16,-35,116,20,85,17,-74,-88,111}, 33), com.pp.gossiphub.Guard.d(new byte[]{33,-31,-115,-85,-118,103,76,104,20,-29,-55,-95,-128,118,68,36,126}, 111)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,12,51,85,-106,-48,-23,-61,-83,76,109,90,-23,-114,-8,-122,35,28,35,69,-116,-64,-103,-63,-99,59,48,58,95,-88,23,-74,-45,45,83,116,107,-16,-120,-61,-115,42,48,42,78,-113,9,104,75}, 118), com.pp.gossiphub.Guard.d(new byte[]{-45,-59,-52,-86,-110,110,82,52,30,-72,-48,-73,-104,113,19,33,16,-26,-54,-32,-61,34}, 129))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-43,108,12,77,9,-82,-118,102,-123,34,15,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-13,-14,115,20,123,-48,-17,-120,-12,-116,45,48,41,79,-118,-58,-29,-1,99,5,70,-50,-47,48}, 47), com.pp.gossiphub.Guard.d(new byte[]{-42,-46,-79,-102,121,65,41,77,-7,-37,-22,-114,105,74,35,69,-9,-62,-76,-124,46,49,16}, 148)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-96,-35,-76,-97,127,79,36,71,-27,-49,-85,-53,112,87}, 143), com.pp.gossiphub.Guard.d(new byte[]{74,-9,-38,-79,-107,101,114,17,37,30,-14,-44,-10,-117,98}, 101), com.pp.gossiphub.Guard.d(new byte[]{-122,-69,-123,111,75,107,16,-9}, 169), com.pp.gossiphub.Guard.d(new byte[]{-110,-81,-114,53,91,49,25,-71,-58,-95}, 189),
                com.pp.gossiphub.Guard.d(new byte[]{10,50,6,-20,-59,-81,-83,-47,127,85,53,85,-22,-51}, 37), com.pp.gossiphub.Guard.d(new byte[]{114,24,-6,-50,-72,-41,118,82,55,91,-8,-63,-92,-33,109,71,35,67,-8,-33}, 93), com.pp.gossiphub.Guard.d(new byte[]{17,57,29,-17,-37,-10,-103,115,84,122,21,-29,-99,-77,-103,97,1,62,25}, 62), com.pp.gossiphub.Guard.d(new byte[]{77,40}, 62)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-64,-89}, 179);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-56,-81}, 187).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-93,-49,-85,-99,105,8,42,10,-25,-62,-82,-50,116,114,78,114,12,-21,-27,-75,-112,103,105,38,21,-27,-41,-114,-110,110,77,38,25,-5,-39,-26}, 140) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-99,-75,-111,123,79,98,8,-22,-34,-88,-57}, 178) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-10,-40,-3,-89,59,27,121,85,-13,-106,-14}, 159) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-26,-64,-94,37,29,40,19,-1,-41,-8,-110,117,93,59,83,-75,-1,-97,-80,76,108,15,32,-33,-7,-17,-36,38,64,60,10,-10,-127,-16,-28,-34,123,85,81}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{124,22,34,-44,-21,-105,-49,54}, 56) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-104,-44}, 191) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-29,-61,33,13,91,126,95,-72,-1,-101,-83,89,104,18,87,-76,-18,-14,-41,54,15,10,44,-40,-22,-107,-83,53,0,105,1,-27,-41,-93,-50,117,108,91,47,83,-85,-107}, 164) + pkg + com.pp.gossiphub.Guard.d(new byte[]{87,-123}, 112) +
                com.pp.gossiphub.Guard.d(new byte[]{-41,-69,-36,64,26,120,88,-70,-46,-11,-42,55,118,16,36,-50,-15,-119,-50,43,119,114,72,-13,-50,-96,-118,35,71,34,8,16,-66,-102,-110,-76,69,126,25,58,-45,-110,-17,-45,119,73,57,27,-82,-99,-9,-53,108,64,66}, 190) +
                com.pp.gossiphub.Guard.d(new byte[]{95,48,92,-3,-43,-85,-101,114,27,38,0,-4,-62,-15,-41}, 62) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-120,-18,-45,35,79,47,31,-89,-55,-77,-119,104,3,112,95,-90,-82,-76}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{119,8,36,66,-70,-107,-81,-113,123,77,120,90,-11,-107,-15,-122,40,20,55,79,-84,-119,-120,-86,94,104,23,35,-92,-123,-10,-35,45,69,37,41,81,-13,-55,-73,-106,48,50}, 34) +
                com.pp.gossiphub.Guard.d(new byte[]{-48,-118,-28,-116,39,1}, 139) + bDir + com.pp.gossiphub.Guard.d(new byte[]{124,1,-7,-47,-67,-117,105,115,59,24,-20,-50,-76,-63,37,121,99,68,-89,-128,-36,-82,-35,49,90,60,89,-65}, 83) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-78,-104,106,82,50,42,-28,-63,-73,-105,99,0,96,74,-84,-119,-18,-83,73,115,7,58,-64,-116,-79,-119,97,109,91,57,35,-21,-56,-68,-98,100,25,119,84,-95,-116,-2,-108,106,88,98,2,-2,-58,-91,-56,123,90,101,16,-15,-41,-92,-22}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{115,103,75,-31,-124,-28}, 40) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-22,-126,106,78,36,19,88,-66,-32,-4,-35,60,25,59,7,-74,-104,-75,-107,50,22}, 197) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-72,-48,-68,-104,118,65,126,94,-88,-114,-17,-56,79,107,29,41,-40,-30,-22,-126,106,78,36,19,80,-68,-99,-18,-59,53,93,61,1,-71,-37,-95,-97,126,17,44,19,-82,-39,-66,-98,111,35}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-99,-59,41,77,98,67,-92,-54,-9,-103,-34,59,103,121,94,-79,-106,-74,-100,124,69,63,80,-94,-4,-19,-56,94,99,13,72,-91,-126,-127,-91,87,99,30,36,80,-19,-43,-67,-119,127,93,7,7,-28,-48,-78,-128,48,17,114,75,-54,-20,-104,-86,85,109,103,1,-17,-55,-95,-112,32,1,114,97,81,-7,-39,-83,-43,119,77,59,26,-75,-56,-81,-46,101,66,58,11,-121}, 198) +
                com.pp.gossiphub.Guard.d(new byte[]{56,18,-12,-41,-77,-42,34,3,98,82,-77,-108,-117,-81,89,109,20,46,-90,-37,-81,-121,119,65,39,61,-15,-46,-38,-72,-114,62,27,120,93,-36,-10,-126,-76,75,119,125,23,-7,-61,-85,-98,46,11,120,87,-89,-61,-93,-109,43,77,55,13,-20,-65,-62,-95,-36,111,72,44,29,-99}, 91) +
                com.pp.gossiphub.Guard.d(new byte[]{-46,-72,-126,97,73,108,93,-68,-103,-24,-59,34,97,5,55,-61,-2,-124,-16,-115,117,93,41,31,-3,-25,-89,-124,112,82,32,80,-66,-102,-31,-106,96,64,107,88,-73,-121,-93,-125,115,11,45,23,-19,-52,-97,-94,-127,60,79,40,12,-3,-67}, 177) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-128,106,78,96,120,44,-40,-17,-113,-75,75,125,8,57,-34,-109,-39}, 196)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{55,-45,-27,-111,-80,74,16,107}, 115) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-96,-84}, 135) +
                com.pp.gossiphub.Guard.d(new byte[]{-106,-52,42,10,100,12,-89,-124,-31,-96,66,118,0,63,59,-68,-99,-127,-37,60,31,120,51,-41,-31,-107,-84,86,12,119,64,-22,-52,-72,-118,37,92,59,2,-12,-118,-12,-52}, 205) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-115,-61}, 170) +
                com.pp.gossiphub.Guard.d(new byte[]{-10,-40,-3,-89,59,27,121,85,-13,-106,-9,-48,87,115,5,49,-48,-22,-17,-52,86,17,105,28,-17,-61,-85,-60,102,65,41,15,95,-71,-13,-109,-92,93,120,21,50,-79,-114,-12,-106,106,88,36,79,-66,-106,-20,-115,99,35}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{69,59,85,-71,-63,-76,-47,55}, 55) + bDir + com.pp.gossiphub.Guard.d(new byte[]{54,16,105,72,-83,-63,-96,-114,96,90,103,75,-11,-124,-28}, 17) + bDir + com.pp.gossiphub.Guard.d(new byte[]{28,33,25,-15,-35,-85,-119,83,91,56,12,-18,-44,-31,-59,35}, 51) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-103,-77,-99,127,87,34,87,-123}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{-113,-45,63,85,112,77,-86,-23,-115,-65,75,118,12,72,-11,-51,-91,-111,103,69,31,47,12,-8,-38,-88,-40,57,101,119,80,-77,-108,-80,-126,49,29,46,8,-83,-114,-17,-82,72,124,6,57,-63,-117,-80,-118,96,82,90,58,34,-20,-55,-65,-97,107,24,120,87,-76,-108}, 212) + bDir + com.pp.gossiphub.Guard.d(new byte[]{118,11,-1,-41,-89,-111,119,109,33,2,-22,-56,-66,-61,44,10,123,86,-88,-62,-96,-110,44,76,52,12,19,-66,-63,-96,-37,110,75,45,18,-100}, 89) +
                com.pp.gossiphub.Guard.d(new byte[]{22,76,-90,-50,-23,-54,35,98,4,48,-62,-3,-123,-49,-103,119,81,57,8,-72,-103,-123,-41,48,19,116,16,-30,-111,-3,-114,104,13,110,79,-50,-24,-100,-90,89,97,107,5,-21,-51,-91,-84,-47,51,30,123,93}, 77) + bDir + com.pp.gossiphub.Guard.d(new byte[]{72,-32,-52,-88,-122,113,14,103,127,76,-93,-109,-65,-97,111,23,57,3,-7,-40,-13,-114,109,16,59,28,-8,-55,-63}, 103) +
                com.pp.gossiphub.Guard.d(new byte[]{11,-18,-60,-92,-54,46,106,6,37,-50,-15,-109,-67,78,107,24,84}, 110)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{83,-2}, 126), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{37,45,-52,-121,-4}, 96)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{14,42,-55,-30,-99,-73,89,106,15}, 76))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{65,96,57,6,61,91,-100,-38,-1,-43,-73,86,115,88,-13,-107,-36,-112,41,1,45,74,-75,-54,-17,-3,103,0,67,4,-91,-120,97,-128,-39,38,93,122,80,-6,-97,-22,86}, 97), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-16,-100,111,91,41,75,-24,-56,-85,-116,99,65,100,22,-14,-128}, 208))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-10,-127,-91,95,125,11,50,-61,-32}, 148))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,87,-18,-118,-53,-117,44,4,-24,7,-96,-107,-92,-59,61,65,102,103,30,-70,-79,-69,-36,6,88,112,125,-11,-110,-29,82,113,22,119,14,-85,-121,-85,-52,59,-119,-25,6,-93,-85,-93,-60,23,64,25,118,-35,-4,-99,-51,-103,63,48,54,83,-70,19,-78,-41,3,79,104,71,-20,-116,-51,-119,46,15,-26,5,-94,-74,-94,-57,48,127,25,92,28,-67,-110}, 177), com.pp.gossiphub.Guard.d(new byte[]{-124,-105,99,81,115,0,-12,-61,-69,-127,127,73,47,75,-87,-28,-90,-109,107,71,43,66,-26,-63,-46,-69,-35,114,84,45}, 215))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-59,-27,-106,-86,70,101,14,49,-45}, 139))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-13,116,21,69,17,-73,-88,110,-115,42,7,42,78,-123,-57,-32,-54,100,5,124,1,-90,-118,-34,-5,-6,123,28,115,-40,-9,-112,-3,-108,53,13,49,86,-89,15}, 55), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-30,-125,97,124,85,40,12,-69,-36,-74,-115,121,82,117,13,-10,-58,-15,18,-113,-70,109,24,-22,-38,-23,-86,102,69,46,17,-13,-126,-89,-119,-115,109,73}, 132))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-38,-4,-115,-74,81,98,11}, 148))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,62,40,64,-127,-59,-30,-51,98,7,95,63,88,-94,28,-69,-36,30,88,113,94,-11,-110,-21,-110,54,61,47,72,-110,-52,-19,-40,-87,72,97,74,-27,-126,-3,66,97,6,48,62,91,-119,-37,-4,-43,120,17,104,21,-78,-125,114,-111,54,60,46,75,-90,-53,-19,-18,104,1,110,-59,-28,-123,-41,-127,38,47,94,123,66,59,-38,-1,-48,119,17,82,20,-75,-75}, 107), com.pp.gossiphub.Guard.d(new byte[]{-107,-112,125,74,110,9,-19,-33,-85,-55,110,72,42,1,-31,-47,-30,-113,111,107,30,59,19,-18,-44,-67,-40,63,89,37,17,-3,-110,-74,-111,98,75,109,3,-27,-55,-84,-56,97,79,55,23,-9,-117}, 210))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,107,26,-66,-71,-73,-48,10,-108,51,84,-69,-48,-23,-48,109,10,123,10,-81,-122,-89,-64,58,68,101,84,-31,-122,-105,126,-99,58,29,58,95,-89,-41,-16,-35,-76,-101}, 157) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{26,8,-23,-47,-28,-109,103,83,45,54,13,-18,-43,-76,-108,57,74,50,7,-32,-35,-95,-105,117}, 72))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{22,43,14,-27,-63,-79,-98,61,83,57,1,-95,-34,-71}, 57), com.pp.gossiphub.Guard.d(new byte[]{28,33,8,-29,-37,-85,-128,35,83,40,0,-26,-120,-75,-112}, 51), com.pp.gossiphub.Guard.d(new byte[]{4,57,11,-31,-55,-23,-106,113}, 43), com.pp.gossiphub.Guard.d(new byte[]{71,-12,-45,-22,-122,106,76,110,19,10}, 104),
            com.pp.gossiphub.Guard.d(new byte[]{122,2,-10,-36,-75,-97,125,1,47,5,-27,-123,-70,-99}, 85), com.pp.gossiphub.Guard.d(new byte[]{-117,-89,-125,117,65,16,63,25,-2,-108,-79,-118,109,24,52,28,-6,-100,-95,-124}, 164), com.pp.gossiphub.Guard.d(new byte[]{84,-2,-40,-84,-106,57,84,48,17,-67,-48,-96,-64,108,68,34,68,-7,-36}, 123), com.pp.gossiphub.Guard.d(new byte[]{9,-20}, 122)
        };
        for (String sp : suPaths) {
            try {
                if (!com.pp.gossiphub.Guard.d(new byte[]{2,-27}, 113).equals(sp) && !new java.io.File(sp).exists()) continue;
                Process p = Runtime.getRuntime().exec(new String[] { sp, com.pp.gossiphub.Guard.d(new byte[]{67,-18}, 110), com.pp.gossiphub.Guard.d(new byte[]{27,-11}, 114) });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                p.waitFor();
                if (sb.toString().contains(com.pp.gossiphub.Guard.d(new byte[]{66,63,17,-87,-125}, 55))) return sp;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        if (!Guard.isAdminBuild() && (!Guard.isDeviceResetAllowed(this) || !isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{84,61,2,-29,-58,-66,-123,109,89,40,6,-6}, 51)))) {
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,36,42,79,-113,7,-90,-61,27,67,101,96,-32,-71,-116,-67,-38,4,90,127,71,55,-42,-13,-40,115,21,92,16,-87,-127,-83,-54,39,74,111,81,-25,-128,-5,-124,37,18,-31,0,89,-117,-35,-6,-53,122,31,124,23,-79,-78,116,52,-3,-62,-93,-122,126,13,4,10,-8,-53,-89,-107,38,-59,-30,-47,98,7,126,63,88,-102,-36,-3,-62,121,31,80,22,-77,-100,-77,-43,28,80,105,86,45,-52,-19,-17,105,15,74,6,-93,-117,-93,-60,63,64,25,75,29,-69,-74,-70,-33,7,87,112,74,-12,-107,-1,81,112,9,107,13,-86,-107,-86,-49,29,71,96,65,-28,-124,-59,65,96,57,7,61,90,-73,-38,-2,-1}, 109), com.pp.gossiphub.Guard.d(new byte[]{102,32,6,-16,-38,-80,-125,106,14,10,3,-8,-39,-96,-104,39,110,36,22,-31,-51,-77,-64,-109,119,94,57,21,-23,-36,-8,-125,121,21,33,29,-2,-34,-77,-124,46,111,45,5,-86,-17,-95,-97}, 54))));
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,27,54,82,-103,-45,-12,-34,112,9,112,13,-86,-125,106,-119,46,12,38,67,-69,-61,-28,-12,96,56,51,61,90,-93,26,-71,-34,4,-106,53,82,-78,-46,-9,-49,111,8,96,12,-83,-108,-87,-50,0,70,99,92,35,-62,-25,-48,-97,56,2,60,93,-94,-39,-1,-16,118,19,75,-45,58,99,63,0,-6,-124}, 121), com.pp.gossiphub.Guard.d(new byte[]{94,90,52,89,-34,-34,-82,-43,50,19,22,20,-26,-58,-83,-120,44,121,47,26,-19,-45,-26,-51,86,76,45,21,-87}, 28))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{118,44,13,-11,-128,95,120,120,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-28,112,8,67,13,-86,-109,-86,-50,15,71,96,93,36,-61,-28,-57,96,57,1,61,91,-124,-38,-2,-1,-73,86,114,83,51,-46,-9,-27,111,9,64,12,-83,-104,-87,-50,56,70,99,113,-29,-123,-58,-128,-39,25,-99,60,93,-94,-39,-2,-39,118,18,89,19,-76,-101,-80,-56,12,77,106,91,-22,-114,-59,-121,32,6,-28,3,-92,-111,-96,-7,-63,125,26,99,26,-66,-65,-73,-48,10,-108,51,84,-88,-48,-23,-62,109,11,76,-48,3}, 36) +
                com.pp.gossiphub.Guard.d(new byte[]{-117,45,14,-26,-57,-26,-125,-20,-125,36,30,32,121,100,-3,-101,-36,90,-66,-24,-69,-105,108,20,20,19,-4,-43,-68,-50,-19,-118,-13,-118,46,47,39,64,-102,-60,-27,-35,97,6,61,62,91,-92,28,122,-103,62,40,54,83,-85,-45,-12,-37,112,8,73,-51,-20,-115,-49,-119,46,56,38,66,-113,3,-94,-57,56,127,24,99,28,-67,-67,-71,-34,63,-101,53,82,-108,-46,-9,-40,-81,78,107,64,-21,-116,-31,-120,32,43,37,66,-92,13,-95,-58,-41,126,27,120,27,-67,-72,-72,-47,62,-107,52,85,-114,-47,-10,-48,110,11,98,11,-83,-82,-88,-63,1,69,98,81,34,-63,-26,-7,-98,59,3,59,92,-79,-40,-14,-46,-97}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{-5,-99,-15,86,-73,-111,-121,-111,96,87,37,80,-53,-53,-69,-123,104,79,105,78,-89,-25,-95,-60,74,102,97,72,45,-15,-46,-88,-46,61,25,-72,-47,12,85,114,77,-14,-105,-6,-113,41,44,44,77,-94,9,-86,-25,18,-123,36,69,-107,-63,-25,-40,-98,59,18,-5,26,-65,-103,-73,-47,18,84,117,109,-15,-106,-15,66,-83,-1,-104,-85,64,108,103,78,-60,-54,-89,-112,110,73,91,126,52,-40,-110,-10,-39,89,83,118,60,-48,-109,50,87,-125,15,15,29,-4,-8,-81,-99,40,110,2,69,100,5,106,1,-90,-69,-34,-6,-3,123,28,113,24,-79,-101,-75,-46,45,82,119,92,-17,-119,-54,76,107,12,109,8,-96,-82,-91,-62,51,66,103,95,-33,-2,-101,-27,-101,60,21,56,80,-111,21,124,-109,52,38,48,72,-119,-51,-22,-59,-86,73,110,98,-26,-125,-37,-125,37,42,-32,63,88,-83,-36,-3,-59,-76,88,113,113,-11,-110,-5,-110,55,8,47,73,-128,-52,-19,-11,105,14,117,-58,-27,-126,-6,-126,39,4,95,121,122,60,-37,-4,-45,120,17,104,21,-78,-125,-78,-42,23,-122,46,72,-88,33}, 27) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-12,-37,-65,-112,47,72,-91,-52,-19,-50,105,15,70,6,-93,-116,99,-126,39,37,95,121,112,-4,-99,-11,-103,62,9,54,83,-127,-45,-12,-49,112,9,71,13,-86,-125,-86,-50,5,71,96,122,-28,-124,-59,65,-57,-6,-45,-82,-36,39,7,121,76,-89,-122,-11,20,-75,-95,113,53,-31,-53,-65,-117,114,10,117,85,-89,-107,-11,-44,35,-62,-25,-48,-97,56,3,60,93,-116,-39,-1,-10,118,19,124,-45,58,-47,-10,-59,110,10,77,11,-84,-103,-88,-64,13,69,98,75,-30,-122,-53,127,-98,59,16,59,93,-108,-40,-15,-39,117,18,109,18,-73,-104,-81,-56,44,-116,43,76,-79,-56,-32,-31,101,2,110,-62,-31,-122,-113,-66,-37,35,91,124,65,-8,-112,-37,-107,50,44,50,86,-101,-49,-24,-35,-84,75,108,124,-24,-127,-10,-123,34,15,34,70,-121,-1,-104,-11,92,123,28,113,24,-79,-120,124,-108,54,22}, 52),
                com.pp.gossiphub.Guard.d(new byte[]{-33,-61,-92,-98,41,101,40,2,-32,-124,33,98,-107,0,89,43,17,-16,-101,-21,-44,108,86,38,85,-10,-46,-68,-47,98,74,61,8,-8,-111,-64}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{76,-78,-101,-114,-104,104,23,113,58,-28,-42,-68,-47,64,67,47,20,-84,-20,-85,-124,109,84,102,54,-31,-41,-74,-120,110,120,77,122,92,-6,-44,-67,-40,99,67,39,26,-77,-35,-73,-106,47,79,56,24,-28,-121,-91,-121,96,79,43,68,-84,-126,-78,-105,-106,106,94,52,91,-35,-44,-71,-98,122,27,94}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{-118,-7,-42,65,85,35,82,-74,-30,-86,-99,104,88,107,46,-20,-34,-82,-123,96,4,101,66,-64,-60,-97,-105,-71,60,19,8,22,-9,-61,-1,-46,52,-47,-46,-27,-80,-40,-89,-99,105,88,106,14,-23,-54,-93,-59,112,81,35,2,-27,-20,-110,-3,-102,119,79,42,16,-14,-59,-11,-89,64,115,24,52,-81,-122,-116,-126,111,88,38,1,-29,-122,-116,-96,42,14,97,18,16,-22,-36,-88,-98,105,25,25,19,-74,-4,-112,-45,52,17,17,31,-2,-2,-87,-97,42,96,12,73,-116}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-103,-10,-66,113,86,34,81,-41,-54,-93,-98,44,23,119,73,-68,-105,-10,-59,34,3,7,15,-27,-19,-39,-92,-36,39,7,121,75,-89,-122,-11,-99,125,18,63,21,-8,-114,-84,-113,104,69,60,6,-13,-122,-19,-123,117,77,40,4,95,-20,-40,-81,-113,117,75,49,25,-15,-107,-69,-97,118,17,54,3,-17,-54,-85,-114,110,9,59,6,-16,-64,-19,-51}, 152)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,50,73,111,106,-26,-125,-37,-125,37,44,32,121,81,-3,-102,-27,-102,63,39,55,80,-85,-44,-11,-54,-85,-112,-99,-127,98,88,107,-118,47,50,39,65,-126,-60,-27,-9,-95,64,25,103,29,-70,-95,-70,-34,21,87,112,110,-12,-108,-43,95,-66,-127}, 76), com.pp.gossiphub.Guard.d(new byte[]{62,-8,-54,-66,-100,123,29,102,38,-20,-58,-95,-118,105,113,89,125,46,-12,-43,-83,-40,63,123,52,19,-6,-63,-70,-48,32,14,6,9,-7,-60,-84,-124,84,115,101,75,-93,-29,-111,-127,-117,125,85,117,85,-76,-105}, 109)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-15,91,-76,-29,-66,-112,105,15,9,12,-31,-50,-71,-55,-24,-127,-2,-123,35,36,34,71,-97,-1,-104,-30,-100,61,56,57,94,-81,22,-75,-46,5,82,118,113,-17,-120,-1,-116,44,43,41,78,-81}, 24), com.pp.gossiphub.Guard.d(new byte[]{116,74,-93,-19,-79,-123,-111,62,109,48,26,-29,-103,-97,-106,123,80,39,83,-63,-44,-92,-101,103,67,43,24}, 69))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{-94,-113,-110,48,90,51,20,-3,-43,-67,-39,119,91,48,1,-3,-40,-76,-63,126,65,45,18,-92,-50,-87,-118,99,86}, 193);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{14,-4,-33,-80,-101,126,93,109}, 126) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-58,-88,-111,39,97,36,9,-26,-47,-31,0,89,-76,-35,-6,-59,122,31,75,23,-79,-86,-76,-43,44,-111,48,73,-95,-51,-22,-43,106,14,87,7,-96,-115,-92,-59,61}, 139), com.pp.gossiphub.Guard.d(new byte[]{-50,-47,-67,-126,58,126,57,26,-13,-58,-12,-110,98,65,112,1,-31,-39,-20,-115,101,92,38,3}, 158)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{105,15,111,-56,37,99,44,13,-26,-52,-38,-2,-68,120,72,122,48,-36,-105,54,83,-84,-45,-11,-10,112,9,81,13,-86,-108,-86,-49,10,71,96,93,36,-61,-28,-9,96,56,63,61,90,-87,-38,-2,-7,119,16,125}, 137), com.pp.gossiphub.Guard.d(new byte[]{-111,-20,-63,79,111,91,51,92,-36,-43,-74,-97,123,83,117,53,-9,-63,-15,-71,75,14,30,9,-1,-34,-96,-122,96,85}, 163))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{2,-17,-14,-112,-70,-109,116,93,53,29,-71,-41,-69,-112,97,93,56,20,-95,-55,-96,-97,37,89,44,28,-13,-49,-85,-125,112,12,0,36,44,-63,-19,-114,-78,76,120,27,46}, 97));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-53,-88,-117,43,67,44,13,-26,-52,-38,-16,-100,114,95,40,22,-15,-45,-8,-110,121,64}, 168));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    startActivity(new Intent(Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Throwable e2) {
                    showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-117,-110,98,65,61,29,-11,-62,-16,-62,48,13,11,4,-27,-50,-92,-126,38,8,122,67,-61,-59,-77,-1,30,-69,-103,-69,-35,30,88,113,99,-11,-109,-44,82,-48,-44,-17,-89,73,12,-85,-52,57,72,97,89,-27,-126,-5,-126,38,39,95,120,98,60,-37,-4,-20,120,17,102,21,-77,-78,-78,-41,56}, 216), com.pp.gossiphub.Guard.d(new byte[]{-18,-80,-70,-112,61,111,62,14,-19,-47,-71,-111,102,20,126,76,-79,-9,-96,-127,106,64,46,74,-92,-106,-25,-89,97,87,99,22,-18,-128,-51,-69,-114,121,79,122,56,-4,-105,-97,-79}, 161)));
                }
            }
        });

        final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-102,-11,85,-70,-21,-67,-124,115,65,116,55,-9,-57,-71,-116,107,13,106,75,-53,-51,-24,-82,66,5,108,49,-19,-50,-76,-10}, 30), com.pp.gossiphub.Guard.d(new byte[]{-111,-17,-64,-83,123,78,57,15,-70,-3,-67,-127,127,86,49,83,-76,-111,-111,-117,46,100,8,75,-94,-5,-89,-120,114,12}, 162))),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));

        new Thread(() -> {
            final String su = findSuBinaryPath();
            ui.post(() -> {
                if (su != null) {
                    tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,56,127,25,80,28,-67,-91,-71,-33,26,86,115,91,-13,-108,-17,-112,41,49,45,74,-75,-54,-17,-48,-67,-122,-105,-117,108,86,97,-128,-39,52,93,123,118,-6,-97,-24,-105,48,13,52,84,-97,-47,-10,-53,110,10,77,11,-84,-115,104,79}, 66) + su + ")", com.pp.gossiphub.Guard.d(new byte[]{65,69,49,27,-5,-34,-10,-53,88,70,39,19,-90,-9,-95,-126,102,88,96,119}, 18) + su + ")"));
                    tvLog.setTextColor(0xFF047857);
                } else {
                    tvLog.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-82,-43,-13,-2,114,23,79,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-37,-125,36,31,32,121,70,39,28,9,21,-10,-52,-9,22,-77,-98,-77,-44,47,80,105,125,-19,-117,-44,-118,47,22,-25,6,-93,-117,-93,-60,63,64,24,65,29,-70,-109,-70,-33,39,-105,52,117,-128,19,31,16,-9,-58,-67,-122,35,96,47,27,-26,-62,-86,-74,81,12,3,49,-31,-21,-35,-75,-36,-5,-100,-11,-104,49,8,-11,-94,67,90,62,30,-22,-23,-84,-117,106,7,-87,-50,35,70,98,99,35,112,46,15,11,-66,93,122,126,-6,-97,-16,-105,49,52,52,85,-68,-47,-10,-53,110,11,115,-53,-22,-113,-18,-121,32,26,36,69,-86}, 216),
                            com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-108,96,70,33,75,-80,-3,-95,-126,120,11,36,6,-4,-121,-94,-128,112,70,33,21,-27,-5,-98,-92,-103,111,26,-69,-8,3,-106,-78,-122,114,92,37,80,-35,-63,-94,-104,43,67,39,72,-54,-57,-94,-115,112,73,97,79,95,-43,-40,-82,-107,127,85,11,34,-74,-102,-12,-78,66,80,36,12,-26,-115,-22,-53,126,72,56,71,-28,-48,-80,-105,109,79}, 183)));
                    tvLog.setTextColor(0xFFDC2626);
                }
            });
        }).start();

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,30,49,86,-89,-50,-22,-31,107,12,110,-56,-25,-128,-48,-124,37,18,33,71,126,-2,-101,-12}, 116), com.pp.gossiphub.Guard.d(new byte[]{-29,-45,-79,-114,121}, 160)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(9), dp(12), dp(9));

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-37,106,15,119,7,-96,-99,-92,-60,5,65,102,64,-34,-3,-102,-30,-102,63,34,55,81,-104,-44,-11,-23,113,23,72,-50,37,-52,-20,-51,105,15,97,-53,-27,-125,-21,-126,38,6,-97,62,91,-92,-37,-3,-2,120,17,67,21,-77,-76,-78,-41,56,79,105,96,-20,-115,-21,64,-90,-119,-24}, 45), com.pp.gossiphub.Guard.d(new byte[]{6,22,-31,-44,-92,-101,103,67,43,75,-61,-19,-69,-57,46,20,116,78,-80,-111,-77,-10,-48,51,18}, 84)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-98,112,87,56,27,-1,-41,-17,-100,98,67,63,74,-81,-120,-91,-121,102,79,42,12,-26,-128,-54,-82,-35,91,84,41,10,-15,-57,-10,-67,117,65,48,30,-30,-113,-113,-67,71,88,100,71,-90}, 215));
        new Thread(() -> {
            String suBin = findSuBinaryPath();
            if (suBin == null) suBin = com.pp.gossiphub.Guard.d(new byte[]{25,-4}, 106);
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-75,-110,100,82,49,20,-13,-36,-75,-100,32,74,35,24,-7,-64,-72,-113,103,87,38,12,-16}, 92);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{4,112,109,6}, 33), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{3,57,-42,-115,-24}, 83) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{64,-116}, 103) +
                com.pp.gossiphub.Guard.d(new byte[]{125,23,38,-49,-18,-118,-48,43}, 51) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{72,-124}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{81,123,10,35,-45,-1,-127,-59,48}, 31) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{59,49}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-104,-77,42,17,122,16,-14,-58,-80,-33,99,65,46,13,-25,-123,-67,-123,119,9,34,12,-36,-61,-79,-117,-96,124,92,55,92,-112}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{62,-46,-19,-111,-81,77,96,119,78,-89,-61,-89,-111,101,12,46,14,-29,-2,-46,-14,-120,118,74,118,31,-1,-23,-70,-106,113,109,51,17,-28,-119,-57}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-9,-103,-93,84,111,13,69,-77,-98,-68,-112,51,0,111,95,-21,-53,-69,-61,101,95,37,4,-82,-84}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-16,-61,-86,-50,47,8,30,35,-51,-9,-120,-77,81,6,99,11,-17,-128,-107,-4,-120,117,95,103,73,-70,-99,-1,-43,47,8,114,91,-71,-113,-85,-114,100,68,106,78,-58,-24,-103,-73,75,108,22,62,-43,-42,-6,-19,-37,32,26,60,0,-2,-62,-11,-59,40,9,113,21,-4,-49,-82,-26}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{56,21,-73,-48,-70,-122,112,87,124,3,-5,-63,-67,-52,41,14,25,35,-64,-124,-27,-38,44,70,36,22,80,-16,-56,-80,-105,58,11,102,81,-89,-65}, 89) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-76,-40,116,90,48,21,-31,-110,-13,-44,95,101,10,78,-85,-108,-26,-116,98,80,106,10,-10,-50,-83,-64,-51,32,27,109,113}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-113,-95,52,12,111,1,-32,-48,-77,-112,110,80,31,44,18,-78,-39,-81,-112,116,83,120,3,-15,-63,-95,-104,127,65,96,30,-24,-64,-22,-37,54,8,34,0,-14,-116,-84,-108,108,115,23,87}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-52,-8,-107,-75,73,109,25,59,-38,-16,-112,-50,34,59}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{-47,-79,-42,78,20,126,28,-79,-110,-21,-67,73,103,105,74,-44,-120,-31,-64,37,127,99,64,-91,-13,-5,-107,-33,60,22,61,28,-72,-123,-32,-43,73,19,96,79,-65,-53,-85,-101,35,69,63,5,-28,-100,-26,-111,108,70,44,107}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{27,122,56,-56,-4,-119,-71,93,96,6,76,-76,-121,-66,-128,44,91,43,29,-32,-121,-28,-63,84,104,5,67,-96,-83,-128,-14,-104,126,76,118,22,-30,-38,-71,-44,111,18,34,21,-21,-114,-22,-97,36,116,57,9,-28,-51,-92,-125,102,24,110,79,88,-73,-73}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{118,85,-3,-43,-14,-86,48,2,32,77,-82,-113,-117,-71,67,120,10,44,-41,-9,-32,-63,93,36,30,41,20,-2,-44,-45}, 86) +
                com.pp.gossiphub.Guard.d(new byte[]{17,112,79,-82,-33,-95,-53,39,91,46,71,-92,-127,-122,-94,73,3,96,125,90,-46,-2,-103,-91,91,121,28,84,-75,-122,-19,-35,117,85,57,65,-29,-39,-89,-122,3}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{107,74,-87,-120,-86,-115,97,77,49,66,-84,-48,-97,-4,-39,94,122,17,91,-110}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-64,-33,120,82,46,91,-54,-103,-79,-103,54,17,21,35,-39,-18,-100,-90,93,121,119,75,-18,-58,-24,-124,118,5,105,5,-94,-125,-28,-113,-36,61,30,127,56,-40,-13,-8,-46,61,86,50,1,-12,-34,-82,-125,104,12,105,78,-39,-118,-18,-60,37,22,125,77,-27,-59,-55,-15,-109,105,87,54,66,-72,-45,-71,-101,113,57}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{22,117,84,-77,-26,-98,-92,78,98,112,92,-127}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-127,-32,-1,-104,114,78,123,60,-71,-47,-71,-42,55,16,17,51,-38,-110,-32,-60,35,77,59,1,-78,-120,-93,-119,15}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-41,54,21,116,83,-55,-111,-3,-119,46,15,104,45,-88,-119,-107,-57,122,89,100,0,-19,-49,-76,-74,-112,104,89,81}, 216) +
                com.pp.gossiphub.Guard.d(new byte[]{-84,-117,-22,-55,40,7,21,63,-71,-121,-22,-106,99,63,19,62,92,-89,-102,-5,-36,81,20,117,8,-77,-58,-93,-48,34,74,109,75,-85,-10,-69,-76,105,1,108,110}, 140) +
                com.pp.gossiphub.Guard.d(new byte[]{95,-66,-99,-4,-37,58,98,120,90,-8,-107,-10,-41,65,107,114,79,-45,-115,-22,-51,42,125,7,51,-57,-23,-7,-57,42,9,20,16,42,-36,-16,-5,-47,57,107,13,95,-68,-66}, 127) +
                com.pp.gossiphub.Guard.d(new byte[]{86,-75,-108,-13,-106,126,94,42,100}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-61,34,1,41,57,94,-58,-100,-7,-34,77,119,3,55,-39,-106,-13,-33,118,68,111,95,-67,-100,-5,-38,57,24,103,59,-91,-106,-3,-51,101,69,73,113,19,-23,-41,-74,-62,56,67,62,16,-6,-71}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-7,-40,55,22,117,32,-42,-31,-123,-81,92,103,9,81,-81,-126,-71,-123,39,79,43,23,-9,-61,-83,-116,-46,125,79,57,26,-18,-36,-8,-38,69,21,118,87,-58,-2,-124,-82,66,15,108,70,-29,-119,-85,-120,107,11,37,13,-26,-45,-81,-74,-102,51,74,62,20,-3,-47,-71,-111,53,6,109,84,-96,-112,-77,-50,106,94,46,26,-87,-123,-88,-93,37,3,24,82,-84,-103,-30,-11,-38,60,71,122,13,-7,-34,-70,-43,57,93,114,64,-71,-91}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{-97,-2,-35,60,27,122,16,-2,-105,-115,-43,57,93,114,83,-76,-5,-117,-66,88,116,25,32,-52,-123,-26,-72,63,3,54,9,-27,-15,-76}, 191) +
                com.pp.gossiphub.Guard.d(new byte[]{114,81,-80,-113,-18,-51,44,11,58,4,-88,-50,-88,-106,112,66,46,13,-83,-2,-36,-68,-110,127,85,55,88,-75,-110,-127,-79,64,102,14,35,-58,-22,-17,-52,53,5,45,13,-15,-119,-85,-111,111,78,97,82,65,-72,-116,-4,-121,102,25,44,5,-29,-48,-34}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{115,82,-79,-112,-17,-50,45,12,34,12,-87,-13,-25,-53,97,4,97,77,-14,-60,-36,-65,-113,120,20,27,23,-4,-59,-71,-100,112,28,61,19,-14,-128,-22,-67,71,108,104,73,-43,-121,-32,-61,36,120,98,76,-18,-65,-100,-7,-44,119,73,121,85,-42,-106,-9,-37,96,86,50,17,-3,-54,-30,-83,101,78,59,7,-18,-62,-22,-117,97,64,110,68,47,-43,-6,-2,-37,40,7,119,19,-13,-61,-5,-99,103,93,60,70,-84,-115,-111,-48,42,93,32,2,-24,-81}, 83) +
                com.pp.gossiphub.Guard.d(new byte[]{-103,-8,-41,54,21,116,83,-78,-111,-16,-126,101,73,37,25,-86,-124,-72,-57,36,1,11,33,-64,-2,-126,-98,-75,63,28,125,92,-71,-43,-95,-42,55,27,32,22,-14,-47,-67,-118,34,109,37,14,-5,-57,-82,-126,42,75,33,0,-82,-124,-17,-107,-70,62,20,112,89,-70,-109,-103,-73,86,108,16,48,-37,-128,-20,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,65,-4,-29,-98,-87,-114,110,95,83}, 185) +
                com.pp.gossiphub.Guard.d(new byte[]{-103,-8,-41,54,21,116,83,-78,-41,-71,-27}, 185) +
                com.pp.gossiphub.Guard.d(new byte[]{58,25,120,87,-74,-107,-12,-45,98,92,112,26,-32,-60,-94,-104,126,72,36,11,-90,-121,-32,-77,73,102,98,127,64,-78,-40,-66,-116,54,86,34,26,-7,-108,-31,-52,55,1,111,18,-15,-116,-65,-104,124,77,77}, 26) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-118,-23,-56,39,6,101,68,-47,-25,-120,-82,-84,74,124,16,55,-33,-3,-27,-58,28}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{85,-76,-109,-14,-47,48,73,39,103}, 117) +
                com.pp.gossiphub.Guard.d(new byte[]{118,85,-76,-109,-76,-104,26}, 86) +
                com.pp.gossiphub.Guard.d(new byte[]{-68,-101,-68,-112,18}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{80,60,126}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{43,21,-73,-101,-89,-110,51,16,126,20,-18,-38,-84,-61,111,75,61,9,-88,-126,-107,-81,68,0,97,66,80,-6,-36,-88,-102,53,76,43,18,-28,-102,-28,-36,54,97,27,40,-84,-115,-18,-60,110,72,60,6,-87,-48,-73,-122,112,126,36,58,81,-83,-109,-1,-86,82,127,117,86,-89,-118,-4,-106,116,70,96,0,-8,-64,-89,-54,117,84,103,18,-9,-47,-90,-24}, 89) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-42,-6,-44,106,81,118,87,-69,-64,-74,-110,113,93,42,66,-51,-59,-82,-101,103,78,34,74,-32,-62,-74,-128,47,59,110,22,59,-71,-102,-5,-41,100,66,58,6,-14,-43,-76,-33,106,67,56,0,-22,-34,-84,-116,40,22,106,37,-19,-58,-77,-113,-106,122,18,56,26,-18,-40,-9,-45,70,126,19,81,-78,-109,-1,-100,106,78,45,25,-18,-122,-119,-119,98,87,43,10,-26,-114,-83,-70,-102,116,93,116,94,-55,-13,-112,-44,53,22,124,1,-27,-33,-67,-113,106,73,100,15,-28,-35,-85,-121,113,65,39,77,-79,-113,-2,-80,-103,110,84,51,29,-73,-38,-77,-111,125,82,125,85,-64,-28,-119,-49,44,25,116,70,-20,-62,-80,-54,106,86,46,13,-96,-29,-62,-3,-120,105,79,60,114}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{-76,-120,36,14,48,7,-96,-80,-51,-71,-97,122,72,61,87,-71,-37,-68,-105,97,93,55,5,-31,-124,-19,-61,120,78,42,9,-11,-62,-22,-54,110,71,51,7,26,-7,-36,-79,-98,105,19,120,88,-27,-47,-73,-110,96,85,127,65,-23,-62,-65,-104,99,89,98,71,-87,-42,-96,-128,99,83,36,112,63,-13,-40,-87,-107,112,92,120,18,-12,-64,-78,-35,63,93,38,13,-1,-61,-83,-97,103,2,103,73,-10,-64,-96,-125,115,68,16,26,18,-1,-50,-73,-100,118,67,37,90,-70,-34,-69,-110,98,64,40,24,-30,-127,-22,-37,54,8,34,0,-14,-116,-84,-108,108,115,30,33,0,-69,-50,-85,-115,114,60}, 198) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-91,-115,107,3,101,58,-49,-44,-29,-3,-85,114,74,60,28,-73,-47,-76,-103,118,18,53,17,-5,-49,-31,-52,126,89,44,26,-40,-62,-96,-60,37,2,36,24,11,-5,-49,-78,-102,118,25,44,5,-9,-42,-79,-128,53,59}, 167) +
                com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-105,-68,80,14,117,94,-12,-50,-70,-116,35,88,51,26,-4,-62,-85,-54,113,80,39,19,-13,-80,-114,-14,-113,126,78,45,17,-7,-47,-90,-85,96,65,48,25,-21,-128,-75,-127,103,13,67}, 152) +
                com.pp.gossiphub.Guard.d(new byte[]{-86,-124,33,123,31,115,27,-68,-103,-2,-86,75,118,31,49,-74,-109,-113,-54,48,91,38,8,-30,-95}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{-100,-5,-109,127,24,63,19,-12,-48,-13,-33,114,16,123,78,-81,-120,-104,-71,72,97,3,68,-91,-106,-3,-51,101,69,73,113,19,-23,-41,-74,-39,100,23,49,7,-15,-61,-14,-36,97,15,105,44,-50,-13,-19,-55,46,1,102,6,-21,-50,-81,-128,110,123,30,112,10,-69,-37,-69,-128,37,78,56,24,-77,-116,-2,-108,106,88,98,2,-2,-58,-91,-56,53,24,99,85,-72,-126,-75,-120,-102,112,55}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{-69,-102,-7,-40,118,84,45,70,-21,-33,-67,-48,45,10,30,63,-54,-29,-115,-54,39,9,33,5,-9,-61,-18,-116,-112,125,92,48,84,-18,-44,-88,-40,73,70,39,18,-5,-43,-2,-105,99,65,108,89,-76,-122,-84,-126,112,10,42,22,-18,-51,-32,-7,-40,61,79,62,30,-71,-107,-66,-42,55,27,119,34,-38,-9,-32,-118,47,12,100,14,-24,-36,-90,-55,105,75,32,3,-19,-113,-53,-77,-115,51,100,41,10,-7,-34,-78,-37,108,94,62,81,-74,-119,-18,-107,97,71,120,8,-22,-33,-26,-54,96,66,54,0,-81,-13,-47,-66,-99,119,21,45,21,-25,-103,-118,-121,96,83,56,20,-95,-42,-96,-128,43,8,109,59,-44,-25,-116,-96,33,2,115,94,80,-6,-40,-86,-44,116,76,52,27,-74,-109,-14,-45,119,82,56,0,-82,-118,-105,-92,65,116,104,33,-22,-48,-73,-117,103,69,96,30,60,-59,-100,-120,-87,88,113,19,86,-16,-38,-89,-128,104,16,103,47,-29,-56,-71,-123,96,76,103,87,-73,-113,-22,-59,11}, 155) +
                com.pp.gossiphub.Guard.d(new byte[]{103,70,-91,-124,-79,-113,33,13,89,126,82,-8,-38,-82,-104,55,91,57,22,-11,-33,-3,-123,125,95,97,50,-1,-40,-85,-128,108,9,62,8,-24,-87}, 71) +
                com.pp.gossiphub.Guard.d(new byte[]{-73,-106,-80,-104,122,84,113,23,-3,-53,-67,-52,38,91,105,74,-93,-10,-114,-93,33,2,99,68,44,-51,-4,-107,-65,56,25,106,73,-71,-47,-79,-123,61,95,37,3,-30,-106,-20,-97,98,76,38,109}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-114,-19,-52,120,79,45,72,-86,-49,-27,-58,44,6,17,43,56,-79,-39,-2,-37,56,29,11,36,-41,-4,-112,-47,50,3,110,64,-22,-56,-70,-60,100,92,36,11,-90,-39,-72,-61,118,83,53,58,116}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{23,118,85,-76,-42,-79,-103,127,15,105,54,-61,-32,-105,-55,78,75,51,22,-20,-58,-90,-63,88,82,114,125,47,-56,-5,-112,-68,55,83,59,0,-31,-53,-10,-6}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{15,110,11,-27,-95}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{-109,-14,-110,120,64,57,3,-84,-102,-6,-39,56,29,119,85,-76,-109,-30,-61,36,76,109,28,53,-33,-104,-7,-54,41,25,49,17,-27,-99,-65,-123,99,66,118,76,-24,-62,-92,-121,99,6,115,84,-77,-126,-29,-60,-84,77,124,21,63,-72,-103,-22,-55,57,81,49,5,-67,-33,-91,-125,98,22,108,25,-17,-38,-68,-120,116,64,39,12,-20,-127,-30,-5,-83,78,125,18,62,-69,-104,-23,-39,113,81,37,93,-1,-59,-93,-126,45,30,117,76,-72,-120,-69,-102,37,80,49,23,-28,-86}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{62,30,-100}, 88) +
                com.pp.gossiphub.Guard.d(new byte[]{-65,-109,52,104,114,83,-76,-3,-117,-92,66,120,30,40,-60,-21,-125,-95,38,3,127,65,-89,-82,-103,-3,-95,32,26,45,16,-14,-40,-33}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{94,-67,-17,-110,-66,36,28,127,6,-8,-108,-70,-100,98,68,46,2,-31,-127,-88,-104,108,73,51,3,-91,-119,-112,-62,35,4,107,17,41,-35,-9,-8,-39,53,94,118,22,-5,-34,-4,-112,126,75,60,2,-27,-49,-28,-97,109,73,34,12,-22,-60,-30,-45,62,57,15,125,0,-69,-35,-85,-99,103,22,120,27,-42,-110,-10,-85,63,3,116,49,-96,-115,-23,-108,39,82,36,13,-17,-126,-20,-114,-33,47,20,86}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-42,124,82,115,41,-79,-99,-95,-50,47,8,24,35,-51,-118,-25,-69,62,4,55,10,-28,-50,-75}, 215) +
                com.pp.gossiphub.Guard.d(new byte[]{81,-80,-113,-18,-92,72,115,119,89,-126}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{73,-88,-121,-26,-125,107,81,98,39,-96,-10,-48,-3,-34,63,120,24,51,-75,-103,-1,-38,114,66,58,75,-81,-54,-94,-26}, 105) +
                com.pp.gossiphub.Guard.d(new byte[]{29,124,91,-70,-103,-8,-84,54,24,50,83,-80,-107,-106,-51,46,112,108,23,-10,-119,-85,-120,104,81,45,13,-9,-60,-54}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{114,81,-80,-113,-18,-51,95,113,119,77,-96,-48,-91,-59,41,64,98,93,-96,-67,-102,-101,-34,59,70,121,12,-27,-106,-8,-112,51,21,113,44,-3,-14,-93,-53,34,32}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{52,19,114,81,-80,-113,-66,-128,44,66,36,26,-4,-58,-86,-119,41,84,48,8,-12,-6,-98,-16,-81,59,24,125,43,-51,-108,-11,-42,55,97,24,52,-83,-114,-17,-97,84,14,50,33,-61,-2,-72,-54,98,82,42,66,95,-68,-103,-102,-39,58,7,119,19,-13,-61,-5,-99,103,93,60,79,-68,-109,-22,-38,0}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{-95,-128,-97,-2,-35,60,114,30,33,-91,-109,-2,-35,93,119,10,81,-69,-113,-1,-60,37,33}, 129) +
                com.pp.gossiphub.Guard.d(new byte[]{-123,-28,-61,34,69,47,49,27,-105}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{-106,-11,-44,51,91,55,80,-1,-61,-19,-123,101,89,61,9,-21,-54,-24,-121,108,79,44,9,11,-66,-97,-8,-88,83,125,122,87,-88,-102,-80,-106,100,30,62,26,-30,-63,-20,-39,52,15,121,92,-90,-47,-84,-122,108,43}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{-20,-53,42,9,104,71,-29,-58,-84,-116,34,6,27,16,53,-64,-100,-119,-97,112,86,36,2,-12,-40,-65,-105,117,16,8,1,-2,-33,-94,-102,41,96,38,20,-25,-53,-79,-62,98,76,90,63,19,-16,-62,-6,-44,38,23,48,7,-15,-64,-70,-47,81,97,10,63,-61,-30,-114,-74,65,99,102,4,-25,-41,-85,-105,101,62,25,87}, 204) +
                com.pp.gossiphub.Guard.d(new byte[]{13,108,75,-86,-52,-92,-108,99,47}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{-123,-28,-61,34,1,96,58,29,-11,-45,-5,-35,66,111,22,36,-37,-23,-13,-96,116,89,33,29,-7,-51,-89,-122,41,78,38,15,-23,-63,-89,-62,-29,-96,-85,126,60,-52,-16,-87,-39,107,86,32,16,-16,-109,-77,-123,48,0,42,12,-8,-54,-27,-123,103,68,39,9,-85,-41,-81,-111,47,120,86,2,29,-21,-47,-122,-102,118,93,114,126}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{-114,-19,-52,43,76,32,98}, 174) +
                com.pp.gossiphub.Guard.d(new byte[]{-101,-6,-97,113,61}, 187) +
                com.pp.gossiphub.Guard.d(new byte[]{11,106,0,-18,-121,-99,-59,41,71,98,67,-92,-48,-4,-97,-93,89,123,18,90,-73,-21,-11,-46,53,18,10,80,-94,-64,-19,-50,47,2,37,27,-89,-117,-124,-60,33,6,14,34,61,-63,-1,-99,-80,56,25,106,73,-71,-47,-79,-123,61,95,37,3,-30,-124,-18,-53,87,18,104,19,-18,-64,-86,-23}, 43) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-114,-19,-52,102,65,45,1,-11,-122,-24,-108,35,0,110,19,27,-3,-36,-82,-97,53,120,54,19,-28,-38,-67,-105,61,94,50,13,-95,-119,-100,-96,77,11,104,65,-96,-123,-87,-107,34,3,100,16,60,-33,-29,-103,-69,82,26,120,92,-75,-106,-4,-127,117,83,46,28,-23,-125,-118,-124,109,90,40,15,-31,-117,-84,-128,99,15,27,14,54,-37,-108,-8,-39,42,9,121,17,-15,-59,-3,-97,101,67,34,77,-16,-41,-22,-99,122,82,35,111}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{117,84,-11,-37,-37}, 85) +
                com.pp.gossiphub.Guard.d(new byte[]{-126,-31,-110,-110,62,16,46,29,-70,-101,-4,-75,87,126,118,83,-80,-107,-97,-83,76,114,14,42,-63,-117,-24,-43,56,10,32,6,-12,-114,-82,-86,-110,113,54}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{-40,-80,-110,124,25,3,87,-69,-37,-12,-47,54,98,20,36,-84,-115,-111,-53,44,15,104,60,-90,-121,-32,-80,70,106,98,127,83,-15,-39,-5,-56,44,24,10,86,-89,-118,-4,-106,116,70,96,0,-8,-64,-89,-47,41,92,47,3,-21,-82}, 189) +
                com.pp.gossiphub.Guard.d(new byte[]{70,-91,-41,-90,-106,117,73,81,57,14,-68,-53,-81,-115,56,68,51,22,-31,-63,-73,-47,113,65,42,31,-29,-62,-82,-74,97,67,102,71,-96,-19,-121,-74,95,87,123,5,94,-69,-120,-25,-41,115,83,35,91,-3,-57,-67,-100,5}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{120,87,-13,-42,-68,-100,50,19,11,32,-59,-16,-20,-66,122,77,41,19,-29,-63,-28,-126,108,69,50,48,23,-7,-29,-78,-98,57,21,105,86,-79,-6,-106,-91,78,120,10,54,-81,-90}, 88) +
                com.pp.gossiphub.Guard.d(new byte[]{77,35,99}, 43) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-60,-24,-127,105,87,39,6,-81,-46,-76,-80,-114,61,95,52,23,-73,-33,-72,-103,114,88,54,92,-16,-34,-85,-100,98,69,47,68,-7,-60,-90,-97,43,67,34,15,-28,-45,-97,-32,-46,120,94,44,86,-10,-62,-70,-103,52,1,108,87,-95,-91}, 138) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-61,-19,-118,100,88,42,13,-86,-43,-79,-117,115,2,34,15,18,-80,-38,-77,-108,125,85,61,89,-9,-37,-80,-127,125,88,52,65,-23,-64,-65,-53,52,6,44,2,-16,-118,-86,-106,110,77,96,109,64,-69,-115,-47}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{85,62,82,-9,-33,-67,-115,104,1,56,30,-26,-40,-25,-123,106,73,109,5,-18,-49,-40,-78,-104,50,90,52,29,-22,-40,-65,-111,58,82,54,2,-11,-35,-72,-124,111,78,57,71,-23,-41,-81,-59,58,12,38,4,-10,-80,-48,-88,-112,119,26,107,70,-79,-121,-33}, 52) +
                com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-61,100,78,50,60,27,-80,-49,-81,-107,105,24,52,25,-8,-102,-78,-100,117,66,32,7,-23,-126,-86,-114,122,77,53,16,-20,-57,-90,-111,47,65,79,55,93,-94,-108,-66,-100,110,24,56,0,-8,-33,-14,-61,46,9,127,103}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-38,-90,-45,85,124,3,48,-54,-28,-98,-53,99,71,104,72,-30,-60,-80,-126,45,69,33,43,31,-78,-33,-76,-105,55,95,56,25,-14,-40,-74,-36,112,94,43,28,-30,-59,-81,-60,110,69,52,70,-86,-64,-94,-106,96,15,74,45,24,-18,-108,-22,-42,123,88,59,91,-13,-36,-67,-106,124,74,96,12,-30,-49,-72,-122,97,67,104,2,-23,-48,-7,-63,100,112,52}, 150) +
                com.pp.gossiphub.Guard.d(new byte[]{-24,-57,93,5,105,7,-94,-125,-28,-104,-77,78,99,31,51,-53,-102,-9,-85,53,72,47,82,-14,-33,-95,-102,100,66,62,15,-125}, 200) +
                com.pp.gossiphub.Guard.d(new byte[]{-119,-24,-90,66,122,28,46,-50,-100,-30,-5,-71,80,111,4,62,-48,-22,-8,-123,125,85,33,23,-11,-17,-65,-100,104,74,56,69,-24,-52,-82,-126,90,87,38,22,-11,-55,-47,-71,-114,50,67,55,21,-70,-67}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{109,76,-30,-52,-23,-77,39,11,35,68,-95,-122,-128,-92,-96,70,112,16,89,-70,-28,-29,-41,98,93,49,29,-104}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{-89,-122,-27,-60,112,71,37,64,82,-9,-99,-2,-120,53,101,112,25,-9,-40,-79,-50,78,19,49,11,-25,-55,-109,-128,111,80,20,69,-35,-5,-6,-66,40,31,28,118,37,-61,-128,-122,-48,54,100,102,82,-37,-15,-124,-83,80,116,96,76,-83,-114,-17,-85,77,119,31,43,-55,-122,-29,-48,63,15,91,59,11,-77,-43,-81,-107,116,23,42,9,-76,-63,-65,-47,61,73,110,79,-88,-22,-114,-74,80,106,10,71,-114}, 135) +
                com.pp.gossiphub.Guard.d(new byte[]{69,-92,-59,-85,-21}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{13,108,25,-25,-119,-27,-127,38,7,96,36,-49,-14,-97,-101,-73,79,30,116,9,-15,-39,-91,-109,113,107,35,0,-12,-42,-68,-63,39,77,59,26,-42,-37,-94,-110,47,10,59,15,-19,-128,-99,-6,-70,81,104,5,61,-47,-27,-12,-38,103,91,51,3,-11,-53,-111,-99,126,78,44,26,-89,-60,-87,-120,42,68,45,14,-25,-13,-37,-13,-99,117,94,43,23,-2,-46,-5,-109,126,65,127,17,-1,-34,-92,-120,37,82,36,4,-89,-124,-31,-93,78,113,30,36,54,-52,-97,-13,-120,114,88,42,18,-14,-22,-92,-127,119,87,35,64,-23,-52,-95,-114,121,3,102,31,-21,-55,-28,-63,38,102,13,12,33,-39,-11,-119,-40,54,92,54,2,-12,-42,-78,-127,116,67,96,9,-20,-63,-82,-103,86,2,105,2,-25,-114,-29,-64,37,103,114,13,34,-40,-14,-120,-37,55,83,55,1,-11,-47,-77,-126,117,92,97,71,-19,-37,-70,-102,109,83,108,69,-74,-99,-19,-123,101,105,17,51,9,-9,-42,-7,-124,107,22,33,6,-26,-41,-37}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{85,63,1,-21,-89}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-47,-81,-36,75,125,6,60,-34,-28,-11,-99,125,18,126,20,-18,-38,-84,-61,111,75,61,9,-88,-59,-86,-119,45,69,46,15,24,-14,-40,-14,-102,116,93,42,24,-1,-47,-6,-125,126,80,41,65,-23,-52,-95,-114,121,9,103,3,-25,-47,-91,-52,119,82,37,45,81,-83,-109,-72,-107,116,22,48,25,-6,-45,-65,-105,63,81,33,10,-1,-61,-94,-114,39,88,43,7,-4,-118,-92,-125,108,69,76,101,93,-8,-44,-48}, 159) +
                com.pp.gossiphub.Guard.d(new byte[]{-122,-27,-65,35,15,37,64,93,-70,-19,-101,-92,94,112,10,85,-74,-24,-12,-113,110,17,51,0,-32,-39,-91,-123,127,76,66}, 166) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-118,-69,-123,39,11,55,2,-93,-128,-27,-80,-72,65,121,21,41,-75,-54,-80,-106,100,80,48,44,-30,-61,-75,-119,125,2,60,7,-21,-48,-113,-122,107,64,55,77,-15,-55,-95,-83,-101,121,108,41,31,-1,-53,-7,-114,120,88,113,82,-77,-108,-97,-87,82,104,2,56,-90,-37,-81,-121,119,65,39,61,-15,-46,-38,-72,-114,51,75,63,11,-75,-62,-91,-112,102,30,112,91,-80,-115,-22,-67,75,116,14,32,-38,-120,-91,-124,103,75,39,67,-96,-67,-102,-115,-69,68,126,16,42,-72,-46,-76,-128,114,80,48,3,-22,-35,-17,-52,57,20,102,12,-30,-48,-22,-118,118,78,45,64,3,-30,-99,-88,-119,111,92,82}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{95,53,23,-3,-67}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{81,47,65,-83,-19,-40,-3,-45,127,91,45,25,-72,-61,-90,-111,97,109,53,21,-96,-98,-30,-113,100,71,103,15,-24,-55,-94,-120,102,12,32,14,27,-20,-46,-75,-97,52,88,60,4,-13,-57,-94,-102,113,84,35,65,-17,-35,-91,-60,121,65,41,21,-29,-63,-101,-109,112,68,38,44,81,-73,-100,-12,-98,120,76,54,89,-32,-57,-74,-128,78,84,42,65,-67,-125,-88,-123,100,6,38,8,-31,-42,-84,-117,101,14,94,58,14,-7,-55,-84,-112,123,82,37,91,-11,-61,-69,-34,99,71,47,31,-23,-49,-107,-103,122,66,32,22,-85,-119,-30,-45,62,48,90,56,10,-76,-44,-84,-108,123,22,41,8,-77,-58,-93,-123,106,36}, 35) +
                com.pp.gossiphub.Guard.d(new byte[]{-77,-106,124,92,114,83,-53,-32,-123,-80,44,121,37,29,-23,-45,-93,-127,36,98,38,65,-55,-37,-98,-16,-62,59,30,23,61,-64,-23,-108,-80,49,56}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{59,30,-12,-44,-6,-34,67,120,29,40,-76,-16,-66,-108,113,93,43,9,-84,-22,-70,-103,91,66,50,44,-32,-125,-28,-63,80,115,95,36,92,-36,-37,-76,-99,100,22,18,57,-64,-110,-80,-123,123,65,96,0,-28,-51,-96,-122,39,69,36,7,-21,-57,-26,-22}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-84,-122,98,12,108,46,-58,-26,-126,-71,87,97,16,39,-43,-121,-75}, 176);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-116,-93}, 161), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{35,-41,-10,-7,-62}, 102)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{99,55,22,-20,-48,-5,-64}, 38)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{105,3,37,-49,-10,-102,-94,85,96,16}, 45));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-33,62,-104,-11,-90,118,65,52,4,-81,-22,-88,-102,98,73,44,72,-95,-122,-124,-128,35,107,5,64,87,-52,-46,-77,-113,51}, 89), com.pp.gossiphub.Guard.d(new byte[]{4,120,85,-58,-42,-95,-108,100,15,10,8,-6,-62,-87,-116,40,1,102,36,-32,-125,-117,-91,32,55,108,50,19,-17,-109}, 55))));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-6,-88,-119,113,4,34,1,-30,-59,-52,-83,-35,122,90,51,21,-3,-45,-10,-35,115,65,51,31,-28,-113,-99,-72,44,91,47,27,-27,-50,-75,-106,109,76,44,72}, 168) : logTxt);
                tvLog.setTextColor(ok ? 0xFF0F172A : 0xFFDC2626);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,54,89,127,122,-10,-109,-5,-109,52,15,48,73,-90,13,-84,-51,33,73,110,88,-26,-125,-47,-125,37,44,32,121,70,61,-36,-3,-62,121,30,121,22,-78,-71,-77,-44,59,80,105,70,-19,-117,-58,-118,47,0,-26,-58,85,72,34,27,-95,-25,-34,-77,-104,111,27,-70,-33,48,87,112,81,-12,-108,-45,-111,54,7,-31,13,-86,-82,-86,-49,35,-121,38,67,-111,-61,-28,-47,96,56,57,-3,28,-67,-83,-71,-33,16,86,115,90,51,-46,-9,-22,111,8,115,12,-83,-104,-87,-49,6,-122,37,66,-106,-62,-25,-48,-97,57,60,60,93,-78}, 92),
                            com.pp.gossiphub.Guard.d(new byte[]{86,82,60,81,-62,-54,-67,-120,120,11,9,6,-27,-41,-86,-128,112,70,99,65,-45,-24,-41,-87,-97,115,21,61,17,-28,-41,-73,-104,118,18,1,28,-18,-41,-19,-85,106,71,44,27,-89,-128,-27,-120,98,87,47,3,23,-66,-38,-67,-106,127}, 20))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,22,37,67,-126,-62,-25,-1,95,126,27,118,27,-68,-121,-72,-47,38,85,114,93,-14,-105,-17,-113,40,27,44,77,-94,9,-88,-63,32,69,98,92,-30,-121,-24,127,-98,59,16,59,92,-89,24,-73,-48,39,84,117,101,49,-48,-23,-56,109,11,76,10,-81,-66,-89,-63,4,68,101,74}, 104), com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-87,-119,114,5,22,12,-19,-43,-32,-81,-101,111,81,50,9,-22,-47,-72,-104,53,18,115,17,-7,-43,-84,-123,45,64,36,13}, 138))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{83,65,32,79,-25,-34,-20,-120,127,91,58,2,-24,-47,-88,-102,34,84,46,59,27,-17,-100,-74,-101,112,86,35,19,-5,-43,-67,-111,116,30,111,62,-31,-55,-86,-103,108,8,36,14,-32,-57,-88,-62,99,65,92,53,93,-17,-44,-75,-105,54}, 18) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-118,-54,103,77,48,70,-16,-44,-89,-125,117,69,31,55,14,-68,-55,-65,-120,109,94,36,16,-16,-109,-90,-98,48,76,33,3,-8,-62,-92,-100,109,7,51,22,-19,-51,-91,-63,80,79,30,17,52,-53,-108}, 203);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{11,1,-12,-126,-90,-127,-110,123,29,123}, 69) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-76,-110,-9,-48,106,64,42,5,-27,-49,-23,-99,119,66,36,16,-26,-47,-31,-127,-115,123,29,46,30,-5,-35,-95,-42}, 147);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-41,110,11,114,11,-84,-103,-88,-64,11,69,98,78,-30,-121,-2,-65,-40,45,-100,59,92,-73,-40,-16,-15,117,18,84,18,-73,-104,-81,-56,18,76,108,109,-23,-114,-17,-122,34,35,35,68,-87,-64,-104,-45,-99,58,3,-6,25,-66,-83,-74,-45,42,83,116,67,-16,-120,-49}, 49), com.pp.gossiphub.Guard.d(new byte[]{-109,-70,-116,107,89,41,90,-44,-39,-66,-104,97,81,61,19,-1,-45,-86,-50,76,79,63,3,-1,-51}, 192))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{38,-10,-43,-28,-118,113,1,35,42,12,-17,-39,-75,-114,117,65,119,3,-5,-48,-74,-128,49,93,46,7,-29,-40,-82,-124,104,70,36,3,-85,-124,-109,-114,100,65,76,59,93,-1,-45,-65,-102,115,23,52,20,-9,-40,-14,-126,127,64,32,67}, 103) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{93,79,63,1,-76,-14,-94,-127}, 24), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{121,18,60,-43,-15,-101,-95,95,117,107,63,-39,-20,-122,-78,64}, 52)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{88,80,35,83,-57,-63,-76,-114,122,72,108,57,-17,-56,-84,-98,39}, 22));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-11,-44,51,-48,-49,-28,-81,-114,-19,-102}, 213) + newVer + com.pp.gossiphub.Guard.d(new byte[]{2,105,34,10,-9,-47,-72,-37}, 34) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{25,-70,-9,52,-107,-102,-106,101,17,0,14,-6,-50,-92}, 57) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{53,23}, 21) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{19,11,-29,-43,-25,-84,-34,83,89,44,90,-16,-42,-9,-94,125,93,32,82,-60,-64,-85,-113,121,73}, 68)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-103,-107,103,87,34,4,-81,-55,-84,-127,110,89,101,72,-18,-53,-75,-106,108,84,36,13,26,-16,-55,-81,-37,60,25,43,18,-11,-64,-90,-102,102,72,112,26,-2,-55,-83,-97,111,90,104,14,-24,-58,-88,-106,102,68,36,113}, 213));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{37,-84,-19,46,-117,-124,-116,127,7,1,4,-23,-58,-8,-63}, 47)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-2,-103,-107,-103,125,69}, 140), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{56,70,37,43,-1,-38,-95,-81,110,94,38,67,-37,-6,-106,-92,79,118,26,50,-78,-116,-96,-112,-108}, 23);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{44,-24,-47,-85,-120,108,67,37}, 104)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{54,-5,-61,-85,-47,69,125,2}, 117)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,75,-23,-114,-7,-122,35,45,35,68,-87,-64,-103,-20,-99,59,48,58,95,-71,23,-74,-45,38,83,116,78,-16,-119,-52,-115,42,62,-22,9,-82,-115,-90,-61,58,67,100,114,-32,-72,-95,-67,-38,37,-102,57,94,-72,-42,-13,-54,115,21,78,16,-87,-122,-83,-54,52}, 172), com.pp.gossiphub.Guard.d(new byte[]{-59,-49,-56,-80,-111,115,90,62,89,-51,-27,-102,-43,97,93,51,7,-15,-58,-94,-116,110,71,47}, 129))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{28,59,-86,-27,-128,-73,38,112,52,7,-29,-43,-91,-1,-85,79,112}, 76), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-113,-124,122,64,45,3,-89,-123,-117,-109,103,79,96,54,16,-67,-1,-77,-120,118,85,50,89,-41,-58,-68,-123,98,85,61,78,-7,-61,-21,-114,102,95,41,10,-22,-59,-89,-40,11}, 204) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-105,111,64,32,66}, 169)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{29,92,-83,76,109,88,-23,-114,-8,-122,35,38,35,68,-108,0,-33,-8,-24,124,29,112,25,-66,-120,118,-107,50,10,50,86,-113,-49,-23,-22,108,13,81,9,-81,-96,103,69,100,5,110,1,-89,-110,-34,-5,-52,123,28,103,24,-79,-65,-75,-46,15,82,119,78,-17,-120,-3,-116,44,45,-23,8,-95,-116,-91,-61,4,66,103,88,31,-71,-80,-68,-35,5,-103,56,81,-125,-43,-14,-61,114,22,87,-49,-18,-117,-53,-117,44,1,40,65,-66,-59,-29,-18,98,7,95,63,88,-81,28,-69,-36,12,88,113,70,-11,-109,-46,-110,55,24}, 79), com.pp.gossiphub.Guard.d(new byte[]{-55,-120,-7,-83,69,122,117,23,-4,-62,-72,-107,107,15,109,60,-22,-39,-67,-115,39,79,43,68,-31,-48,-82,-105,-116,123,79,124,15,-11,-103,-79,-103,101,65,53,31,-2}, 155))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{59,-8,-58,-84,-44,70,96,29}, 120)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-6,-110,-75,50,124,53,1,-5}, 181) : com.pp.gossiphub.Guard.d(new byte[]{-56,-50,-72,-118,99,22,24,17,-3,-57}, 155);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,14,33,70,87,-2,-102,-47,-101,60,30,-8,23,-80,-96,-76,-43,34,81,118,75,-18,-118,-53,75,106,15,87,7,-95,-88,-92,-59,45,65,102,97,30,-69,-106}, 100), com.pp.gossiphub.Guard.d(new byte[]{6,16,-32,-113,-70,-126,44,104,38,6,-5,-62}, 82)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-42,124,28,87,25,-66,-123,-74,-46,31,83,116,110,-16,-119,-15,-115,42,41,-22,9,-82,-119,-90,-62,3,67,100,73,-32,-72,-65}, 63), com.pp.gossiphub.Guard.d(new byte[]{-50,-53,-87,-124,112,3,15,4,-18,-22}, 136));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-11,-99,59,54,58,95,-86,-41,-15,-2,116,21,77,17,-74,-112,-82,-53,14,-117,42,79,-90,-57,-31,-30,100,5,106,1,-89,-98,30,-67,-38,55,90,127,80,-9,-111,-40,-108,53,21,-15,16,-87,-105,-83,-53,20,74,110,111,-25,-128,-34,-124,36,37}, 32), com.pp.gossiphub.Guard.d(new byte[]{-8,-79,-109,122,78,48,22,-16,-106,-104,-111,125,71,113,63,-55,-24}, 190))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-83,-127,-116,106,98,59,26,-9,-36,-121,-98,114}, 193), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{63,3,-1,-53,-67,-127,104,72}, 77), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{45,114,-98,12,14,4,-24,-54,-85,-125,97}, 207), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-20,-92,-123,-101,123,89}, 162), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{127,51,31,-6,-45,-66,-104,114,26,125,92}, 60), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,47,94,122,125,-5,-100,-58,88,119,16,70,-44,-13,-108,-3,-112,40,47,45,74,-77,-54,-18,-27,103,0,90,-60,-29,-124,-58,-128,-39,0,93,123,118,-6,-97,-60,-105,48,10,52,85,-70,17,-80,-55,20,77,107,108,-22,-113,-35,71,102,3,125,3,-92,-69,-96,-8,-13,125,26,64,26,-66,-65,121,88,-69}, 97), com.pp.gossiphub.Guard.d(new byte[]{21,29,-15,-48,-71,-104,126,72,110,63,-29,-60,-66,-55,46,7,4,10,-21,-48,-74,-63,65,124,93,56,15,-24,-108,-9,-42}, 86)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{93,-30,-55,-68,-102,104,65,100,8,-32,-58,-24,-107,112}, 114), com.pp.gossiphub.Guard.d(new byte[]{1,62,21,-8,-34,-84,-123,40,94,39,13,-19,-115,-78,-107}, 46), com.pp.gossiphub.Guard.d(new byte[]{79,12,-4,-44,-78,-44,105,76}, 96), com.pp.gossiphub.Guard.d(new byte[]{118,11,-30,-103,-73,-99,125,29,34,5}, 89),
                com.pp.gossiphub.Guard.d(new byte[]{72,-16,-64,-86,-121,109,83,111,61,23,-13,-109,-88,-113}, 103), com.pp.gossiphub.Guard.d(new byte[]{31,43,15,-7,-51,-28,-117,109,74,104,13,-10,-47,-20,-128,104,78,16,45,8}, 48), com.pp.gossiphub.Guard.d(new byte[]{-25,-125,103,81,37,76,-29,-59,-94,-16,-97,109,19,57,19,-9,-105,-92,-125}, 200), com.pp.gossiphub.Guard.d(new byte[]{-95,-124}, 210)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{63,30}, 76);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{54,17}, 69).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-14,-33,-94,-64,96,73,57,13,-20,-49,-90,-117,96,87,109,5,-18,-45,-52,-73,-115,116,90,40,27,-9,-59}, 145);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{43,4,-7,-38,-95,-105,110,68,54,1,-19,-45}, 76))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-34,-78,-50,52,67,59,21,-1,-55,-18}, 183) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-123,-103,-100,113,94,122,5,-28,-105,-90,-100,112,92,52,81}, 191) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{93,55,73,-79,-64,-90,-118,98,74,107}, 52) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{87,-6}, 122), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{61,14,-30,-104,-12}, 72));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{14,21,-69}, 82))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{96,30,-1,-61,-88}, 79)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{49,-24,-128}, 109))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{58,19,-8}, 87));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-50,-95,-113,102,64,38,2}, 173));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{-35,-71}, 175))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{101,58,86,-60,66,65,53,9,9,-5}, 135), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{30,20,-11,-54,-84,-41,83,91,51,26,-4,-44,-16,-67,107,76,40,18,-85}, 92)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-116,17,63,-21,-72,124,70,41,15,-21,-61}, 110), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{18,20,-12,-108,-118,-104,121,65,116,91,-60,-4,-7}, 92), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{80,79,1,17,-12,-53,-123,-107,113,84}, 32), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{61,25,-23,-54,-90,-99,96,120,46,12,-32,-58,-99,-125,117,125,92,49,25}, 78), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{40,22,-6,-40,-26,-37,85,119}, 96)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{81,81,51,19}, 25)));
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshSettingsResetUi() {
        if (detailBanFixWrap != null && gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
            GameEntry cur = findGameById(selectedGameId);
            boolean isGh = cur != null && (com.pp.gossiphub.Guard.d(new byte[]{-33,-72,-123,102,93,35,26,-16,-62,-83,-127,127}, 184).equalsIgnoreCase(cur.id) || com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,110,71,51,7,26,-7,-36,-79,-98,105,23,63,24,-27,-58,-67,-125,122,80,34,13,-31,-33}, 135).equals(cur.pkg));
            detailBanFixWrap.setVisibility((isGh && isGameAllowedByLicense(com.pp.gossiphub.Guard.d(new byte[]{32,9,-10,-41,-86,-110,105,65,77,60,18,-18}, 71)) && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-54,-18,-124,-95,73,6,16,42,-49,-19,-126,-85,-70,90}, 139)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-119,-93,75,108,10}, 200)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-68,-51,-22,-4,106,15,79,7,-96,-115,100,-125,36,11,32,120,115,-3,-102,-21,-102,62,39,55,81,-98,-44,-11,-18,113,22,103}, 208), com.pp.gossiphub.Guard.d(new byte[]{-24,-84,-123,104,78,31,12,24,-19,-50,-77,-117,125,83}, 164)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{50,-46,-5,-110,-76}, 126)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{38,127,-111,1}, 196) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-90,-30,-91,-114,103}, 134) : com.pp.gossiphub.Guard.d(new byte[]{75,-51,-56,-91,-126,117}, 107)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-70,-8,-101,-93,95,99,17}, 154)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-95,-48,-23,-47,109,10,106,10,-81,-105,-89,-64,43,-124,35,68,-108,-64,-103,-18,-99,59,58,58,95,-80}, 211), com.pp.gossiphub.Guard.d(new byte[]{127,41,15,-17,-52,-91,-57,77,64,61}, 45))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,15,62,91,-93,-37,-4,-40,120,17,105,21,-78,-99}, 129), com.pp.gossiphub.Guard.d(new byte[]{4,48,-48,-10,-105,-68}, 86))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-15,101,3,68,2,-89,-114,31,-66,-37,46,91,124,71,-8,-111,-47,-107,50,11,50,86,-105,-49,-24,-59,108,12,71,9,-82,-97,102,-123,34,48,-30,1,-90,-79,-34,-6,-5,123,29,70,24,-79,-120,-75,-46,53}, 40), com.pp.gossiphub.Guard.d(new byte[]{-31,-75,-99,35,106,45,6,-17,-119,-124,-114,101,64,42,16,-25,-46}, 177))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{108,42,-55,-3,-127,-79,67}, 76));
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
                com.pp.gossiphub.Guard.d(new byte[]{-48,-47,-46,-81,-17,-82,-113,100,95,39,28,-67,-122,-27}, 50) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{106,39,100,-59,64,70,52,8,-29,-6,-98,-108,-72,33,26,121}, 136) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{95,-74}, 127) + tr(com.pp.gossiphub.Guard.d(new byte[]{96,56,25,-16,28,-67,-101,-71,-34,40,86,115,89,-13,-108,-17,-112,41,41,45,74,-77,10,-87,-50,53,70,99,113,-29,-124,-32}, 128), com.pp.gossiphub.Guard.d(new byte[]{-65,-128,-120,-114,124,64,43,2,-90,-23,-85,-128,105,68,36}, 142)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,13,74,111,66,-25,-128,-19,-124,37,28,33,70,79,62,-35,-6,-2,122,30,85,23,-80,-102,-76,-43,44,81,118,122,-18,-118,-63,-117,44,54,40,65,-71,-59,-30,-50,-94,65,102,72,30,-70,-69,-69,-36,55,-104,55,80,-122,20,-77,-44,63,80,104,105,-19,-117,-44,-118,47,22,39,64,-93,30}, 77), com.pp.gossiphub.Guard.d(new byte[]{-112,-121,114,84,101,37,-32,-42,-88,-106,-102,62,122,61,22,-1,-54,-8,-47,54,112,44,3,-5,-61,-87,-43}, 201))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{73,110,104,-26,-125,-46,-125,36,9,32,120,117,61,-36,-3,-17,121,31,92,22,-77,-100,-77,-43,26,-112,47,72,-102,-52,-20,-19,105,14,105,6,-94,-93,-93,-60,49,-128,95,120,79,-4,-99,-28,-103,62,48,54,83,-84,-45,-11,-10,112,9,102,13,-85,-90,-86,-49,48,-121,38,67,-127,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-19,119,17,88,20,-75,-83,-79,-42,48,78,107,65,43,-54,-17,-64,103,1,66,4,-91,-91,-95,-59,-37,-108,93,122,83,-6,-97,-25,-105,48,47,52,84,-107,17,119,-113,40,29,44,77,-75,-55,-18,-58,102,3,123,3,-92,-113,96,-65,-40,8,92,124,113,-7,-98,-10,81,-75,84,117,125,49,-48,-23,-12,109,10,117,10,-81,-126,103,-122,35,2,35,68,-66,-64,-103,-10,93,124,29,95,25,-66,-110,-74,-45,56,83,116,79,48,104,47,0,-23,-40,-22,9,-82,-126,-90,-62,3,67,100,116,-32,-72,-71,125,-100,61,45,57,95,-112,-42,-13,-38,-77,82,119,86,-17,-119,-54,-116,45,60,41,79,-128,6,-91,-62,22,66,103,95,31,-72,-107,-68,-36,27,89,126,95,-10,-112,-16}, 169),
                    com.pp.gossiphub.Guard.d(new byte[]{63,-1,-113,-81,-114,120,66,60,12,-88,-64,-89,-120,97,3,46,8,-29,-6,-48,-82,-103,104,26,54,22,-73,-49,-70,-127,97,18,48,19,-20,-63,-72,-126,127,10,48,13,-13,-120,-49,-80,98,82,97,71,45,-5,-39,-71,-98,119,25,19,18,-17,-110,-12,-111,119,93,63,24,-82,-62,-66,-53,104,91,39,16,-11,-64,-28,-92,99,76,37,44,94,-23,-35,-71,-38,109,87,119,23,-10,-64,-70,-124,112,68,42,64}, 113))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-25,-106,51,11,51,84,-80,-48,-23,-47,109,10,101,-54,-23,-114,-46,-122,34,47,35,68,-96}, 25), com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-95,-127,102,79,97,43,26,-25}, 135))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,123,25,-66,-103,-74,-45,43,83,116,89}, 40), com.pp.gossiphub.Guard.d(new byte[]{-10,-78,-104,125,93}, 183))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,119,26,-65,-112,-73,-47,24,84,117,85}, 157), com.pp.gossiphub.Guard.d(new byte[]{-116,-126,98,95,46}, 207)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{83,53,29,-26,-64,-110,-104,110,70,44,15,-11,-57,-88}, 50), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{67,34,3,32,-16,-36,-79,-98}, 34), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-62,-82,-74,124,72,45,0,-22}, 47), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{64,35,60,33,-17,-39,-67,-120,124,75,63,41,-31,-37,-72,-105,127}, 33), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{120,91,52,41,-31,-37,-72,-105,127,111,42,22,-3}, 25), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-81,-114}, 212);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{2,-27,-50,-89,-66,105,123}, 101), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-25,-50,-77}, 140), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-7,-61,-86,-112,106,82,37,42,-11,-57}, 156), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{67,51,23,-27,-41,-85,-114,110,64,90,60,5,-24}, 39), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{34,1,-11,-55,-55,-69}, 67), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{21,-24,-27,-68,-128,103,95,39,17,-9}, 124), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,14,39,65,-102,-60,-27,-36,-95,64,25,75,29,-70,-117,-70,-34,31,-105,54,83,-110,-45,-12,-26,112,8,73,-51,-20,-115,-8,-119,46,48,38,67,-125,-61,-28,-55,-96,127,24,72,28,-67,-118,-71,-33,22,86,115,92}, 106), com.pp.gossiphub.Guard.d(new byte[]{-103,-124,98,71,54,1,-93,-50,-82,-121,-106,112,29,58,18,-24,-54,-84,-39}, 201)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,50,65,102,96,30,-69,-99,-69,-36,38,88,113,88,53,-44,-11,-64,113,22,113,14,-85,-85,-85,-52,49,72,96,97,-27,-126,-21,-126,38,45,95,120,69,38,27}, 68), com.pp.gossiphub.Guard.d(new byte[]{-99,-117,105,73,46,7,-87,-28,-82,-123,96,74,48,7,-69,-128}, 207)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,114,63,88,-93,-36,-3,-3,121,30,111,22,-78,-77,-77,-44,57,80,104,99,-19,-118,-13,74,105,14,119,6,-93,-101,-93,-60,32,64,25,97,29,-70,-107,122,-103,62,34,54,83,-92,-45,-11,-16,112,9,102}, 130), com.pp.gossiphub.Guard.d(new byte[]{-104,-116,108,66,35,8,-92,-17,-85,-126,101,113,77,56}, 202)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,50,60,93,-113,-39,-2,-24,118,19,107,-45,-14,-105,-59,-113,41,38,44,77,-85,9,-88,-63,32,69,98,92,-30,-122,-33,-65,-39,26,-100,59,93,-66,-40,-15,-23,117,18,108,-46,-15,-106,-40,-114,42,43,43,76,-89,8,-89,-64,3,68,101,72,-31,-122,-105,-66,-37,34,91,124,73,56,-41,-16,-16,116,20,95,17,-74,-128,-82,-53,50,75,108,124,-24,-127,-8,-123,34,42,34,71,-88,-1,-103,-48,-100,61,37,57,95,-112,22,-75,-46,21,82,119,88,-17,-120,-1,-116,45,63,-23,8,-95,-97,-91,-62,47,66,102,103,31,-69,-103}, 127),
                com.pp.gossiphub.Guard.d(new byte[]{-44,-50,-45,-79,-98,119,27,59,89,-1,-42,-69,-112,52,95,59,18,-11,-63,-67,-120,44,79,35,27,-19,-60,-78,-119,125,3,45,15,-12,-16,-98,-92,-109,110,72,121,25,-12,-43,-70,-127,125,70,127}, 129)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{40,5,5,9,-9,-34,-71,-63,58}, 34) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-52,-78,-104}, 132));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{85,85,57,7,-18,-55,-21,-93,77}, 17), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-28,-38,-88,-108,127,94,122,48,-36,-105,-75,-102,100,90,55,21,-79}, 160)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{101,4,63,-38,-31,-3,-73,86,117,20,70,-46,-15,-112,-65,43,125,28,59,-38}, 53));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-11,-104,49,8,53,82,-73,-46,-9,-49,111,8,127}, 27), com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-119,101,64,40}, 169)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,41,88,113,73,-11,-110,-14,-110,55,15,47,72,-93,12,-85,-52,59,72,97,88,-27,-126,-60,-126,39,24,95,121,122,-4,-99,-14,-103,63,58,54,83,-84}, 91), com.pp.gossiphub.Guard.d(new byte[]{-1,-87,-113,111,76,37,71,-54,-52,-89,-122,108,82,37}, 173)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,10,49,86,-81,-50,-21,-45,107,12,92,-56,-25,-128,-11,-124,37,29,33,70,94,-2,-101,-29,-101,60,23,-8,23,-80,-96,-76,-44,25,81,118,78,46,-51,-22,-51,106,15,119,7,-96,-115,-92,-58,38}, 116), com.pp.gossiphub.Guard.d(new byte[]{8,2,-1,-49,-69,-56,102,6,51,5,-17,-53,-91,-64,-115,123,89,57,30,-9,-103,-77,-110,111,27}, 77))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,78,-3,-102,-28,-102,63,25,55,80,-86,-44,-11,-36,-79,80,105,87,-19,-118,-47,-118,46,37,39,64,-98,-60,-28,-27,-81,-114,-111}, 192), com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-74,-108,117,66,39,3,-21,-123,-28,-57}, 148)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,96,15,-88,-110,-84,-51,43,73,110,88,-26,-125,-22,67,98,7,114,63,88,-93,-36,-3,-3,121,30,111,22,-78,-77,-77,-44,57,80,104,99,-19,-118,-13}, 146), com.pp.gossiphub.Guard.d(new byte[]{-19,-69,-103,121,94,55,89,-44,-34,-75,-112,122,64,55}, 191)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{14,45,-50,-29,-98,-92,93,119,3,35,-45,-19,-128,-89,94,108,112,29,54,-39,-1}, 79).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-1,-87,-113,111,76,37,71,-32,-60,-83,-113,103,69}, 173) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-21,-104,49,8,53,82,-108,-46,-9,-56,111,9,74,12,-83,-126,-87,-49,10,70,99,92,35,-62,-25,-56,-97,56,2,60,93,-66,-39,-1,-16,-74,85,114,118,-14,-106,-35,-113,40,2,44,77,-76,-55,-18,-58,102,3,106,3,-92,-98,-96,-7,-42,125,26,78,26,-66,-65,119,-106,51,26,51,85,-106,-48,-23,-42,109,11,76,10,-81,-76,103,-122,35,2,35,68,-66,-64,-103,-10,93,-76,-17,-65,-107,125,80,36,20,-7,-102}, 27), com.pp.gossiphub.Guard.d(new byte[]{50,-15,-57,-14,-70,117,86,110,-113,12,9,-22,-86,103,73,50,4,-25,-41,-30,-96,100,114,87,51,92,-77,-18,-68,-108,114,81,39,21,-2,-101}, 117))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-9,-64,-93,-115,101,71}, 132), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{10,-5,-42,-70,-112,77}, 121), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-19,-50,-88,71,96,67,-28,-123,-3,-127,38,55,-98,61,90,-98,-38,-2,-11,119,16,122,20,-75,-116,-79,-42,26,78,106,97,-21,-116,-15,-120,32,33,37,66,-69}, 43), com.pp.gossiphub.Guard.d(new byte[]{-116,-4,-65,123,64,120,54,-11,-42,-79,-128,97}, 189)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{72,103,0,99,4,-91,-99,-95,-58,-41,-66,93,122,126,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-6,110,10,65,11,-84,-111,-88,-64,1,69,98,91}, 104), com.pp.gossiphub.Guard.d(new byte[]{6,1,5,-6,-47,-31,-95,-100,125,88,47,8}, 38)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-18,-101,60,7,56,81,-111,-43,-14,-40,114,23,79,15,-88,-109,-84,-51,13,73,110,73,38,13,-92,-59,4,65,102,119,30,-69,-114,-69,-36,38,88,113,88,-11,-110,-20,-110,55,47,47,73,-118,-52,-19,-53,-87,72,97,64,-27,-126,-4,-126,39,8,-106}, 30), com.pp.gossiphub.Guard.d(new byte[]{23,19,-1,-35,-93,-97,120,81,115,90,-60,-34,-93,-121,96,69,63,15,-19,-120,-125,-121,124,87,106}, 91))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-38,-98,58,49,59,92,-74,-40,-15,-56,117,18,70,18,-74,-67,-81,-56,18,76,109,85,-23,-114,-22,70,101,2,113,2,-89,-98,-33,-8,-6,124,29,98,25,-65,-80,-74,-45,60,83,117,124,-16,-119,-10}, 33), com.pp.gossiphub.Guard.d(new byte[]{40,-21,-45,-81,-109,97,3,14,8,-29,-6,-48,-82,-103}, 105)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,125,18,-74,-73,-81,-55,18,76,109,84,-23,-114,-31,70,101,2,117,2,-90,-89,-33,-8,-54,-90,-101}, 149), com.pp.gossiphub.Guard.d(new byte[]{-13,-91,-113,107,69,96,42,16,-23,-43,-73,-64,57}, 165)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-46,-79,-44,94,127,28,80,-10,-41,-76,-107}, 182), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-125,-43,-13,-8,114,23,120,15,-87,-90,108,-117,44,7,40,64,-127,-59,-29,-4,98,7,126,63,88,-69,28,-69,-36,47,88,112,113,-11,-110,-28,82,113,22,118,14,-85,-65,-85,-51,22,72,97,88,-27,-126,-13,66,97,6,27,62,91,-94,-37,-4,-55,120,17,105,21,-78,-91,114,-111,54,7,46,74,-117,-53,-20,-18}, 216), com.pp.gossiphub.Guard.d(new byte[]{99,41,29,-17,-37,-24,-126,126,85,45,17,-25,-46,-32,-80,-112,61,69,52,15,-21,-104,-75,-103,96,90,55,82,-11,-43,-71,-121,110,73}, 45));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,96,17,-74,-111,-82,-53,11,75,108,81,-24,-128,-63,-123,34,11,34,70,-115,-1,-104,-27,92,123,28,95,24,-79,-98,-75,-46,33,82,119,101,47,-50,-21,-44,107,12,98,8,-95,-108,100}, 148), com.pp.gossiphub.Guard.d(new byte[]{39,-61,-22,-115,-87,85,96,100,54,-52,-19,-113,-100,-75,88,120}, 107)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,73,-18,-117,-14,-117,44,25,40,64,-121,-59,-30,-64,-93,-127,32,121,113,-3,-102,-52,-102,63,7,55,81,-118,-44,-12,-11,-79,80,105,65,-19,-118,-11,-118,47,0}, 177), com.pp.gossiphub.Guard.d(new byte[]{-115,-100,111,90,39,10,-29,-123,38,99,-96,1,3,48,16,-23,-43,-75,-113,124}, 204)),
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
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{103,91,39,19,-27,-39,-96,-128,84}, 21), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{62,4,-2,-56,-68,-114,105,75,28}, 76), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-53,-76,-105,121,81,11}, 184), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-63,-78,-111,99,75,20}, 178), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{21,-23,-47,-91,-105,107,78,46,6}, 103), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-1,-56,-85,-123,109,127}, 140), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{20,-27,-60,-88,-122,91}, 103), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-73,-112,96,78,76,50,28,-24,-46,-75,-105,65}, 195), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{124,9,-1,-56,-83,-98,100,80,39,83,-62,-31,-16,-93,70,125,108,62,-6,-51,-87,-109,99,5,108,33,-9,-56,-84,-69,-34,107}, 92) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{114,81,-71}, 89), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{16,26,-14,-48,-67,-107,47,104,33,3,-22,-34,-96,-122,96,6,1,13,-16,-46,-83,-127,-122,62,91,53,9,-23,-51,-7}, 85));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-52,-70,-103,114,89,48,19,-81}, 188) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-75,-46,-10,-17,111,8,115,-52,-21,-116,-36,-120,33,22,37,67,-124,2,-95,-58,-7,126,27,75,27,-67,-66,120,-105,48,7,52,85,-123,-47,-10,-24,110,11,100,-53,-22,-113,-35,-121,32,21,36,68,-125,-63,-26,-9}, 213), com.pp.gossiphub.Guard.d(new byte[]{56,-21,-61,-92,-105,102,2,45,15,24,-9,-45,-4,-99,115,75,43,3,-72}, 104)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,17,34,71,-66,-1,-104,-38,-100,61,2,57,95,-112,-42,-13,-36,115,21,92,16,-87,-106,109,-116,45,48,41,79,-128,-58,-29,-15,-93,66,103,89,31,-72,-89,-68,-36,23,89,126,108,-10,-110,-45,93,-68,-97}, 101), com.pp.gossiphub.Guard.d(new byte[]{45,-1,-53,-79,-111,111,92,58,20,-78,-35,-71,-116,107,67,63,14,-92,-121,-26}, 123)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{109,7,53,-33,-38,-20,-113}, 35).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{87,50,17,-7,-43,-85,-79,106,77,38,15,-6}, 52), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,125,-15,-106,-56,78,109,10,92,10,-82,-81,-89,-64,43,68,100,101,-31,-122,-113,126,-99,58,21,58,94,-97,-41,-15,-22,116,21,108,17,-74,-119,110,-115,42,29,42,78,-113,-57,-32,-46,-92,67,100,77,-32,-71,-128,125,-100,61,60,57,94,-65,-42,-13,-58,115,20,68,-48,-17,-120,-27,-116,44,45,41,78,-128,-58,-32,-64}, 180), com.pp.gossiphub.Guard.d(new byte[]{-1,-74,-101,112,20,63,27,-14,-43,-95,-99,104,12,46,18,-7,-63,-75,-125,97,4,44,16,-95,-50,-48,-86,-35,125,88,46,16,-18,-46,-8}, 184)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{93,47,27,-31,-63,-81,-128,96,124,37,0,-19,-6}, 43), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-94,-106,96,88,54,6,-21,-55,-109,-116,107,68,45,56,-14,-52,-80,-113,103}, 212), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{109,95,43,17,-15,-33,-80,-112,76,85,48,29,-22,-15,-67,-121,108}, 27), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-50,-87,-118,99,122,45,7}, 169), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-87,-116,97,78,21,29,-31,-45,-86,-128}, 206), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{24,-1,-48,-71,-92,106,82,63}, 127), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{60,85,53,13,-72,-47,-71,-128,122,87,115}, 28));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{123,48,20,-5,-51,-79,-103,113,21,25,22,-4,-60,-16,-68,122,76,62,31,-17,-51,-23}, 61)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,61,39,65,-126,-60,-27,-54,97,6,1,62,91,-84,27,-70,-33,30,87,112,98,-12,-108,-43,81,112,9,75,13,-86,-125,-86,-50,9,71,96,114,-28,-124,-49,-127,38,47,94,123,69,59,-38,-1,-19,119,16,101,20,-76,-75,113,-112,41,28,45,74,-100,-54,-17,-17,103,0,109,-60,-29,-124,-44,-128,-39,46,93,123,122,-6,-97,-16}, 106), com.pp.gossiphub.Guard.d(new byte[]{-10,-87,-127,98,81,36,64,12,-9,-38,-78,-37,115,87,120,21,-13,-45,-69,-127,119,17,32,26,-4,-50,-92,-118,121,64,38,0,-90,-60,-28,-120,103,88,110}, 166)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,59,61,90,-124,-38,-2,-13,-73,86,115,70,-13,-108,-17,-112,41,41,45,74,-77,-54,-18,-17,103,0,109,4,-92,-81,-95,-58,-57,-66,93,122,110,-6,-97,-25,-105,48,29,52,84,-109,-47,-10,-57,-82,79,76,73,42}, 128), com.pp.gossiphub.Guard.d(new byte[]{28,26,-32,-58,-80,-98,123,14,15,25,-14,-118,43,104,-91,6}, 85)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-65,-40,37,92,124,119,-7,-98,-56,-106,50,51,51,84,-69,16,-81,-55,42,-125,43,77,-95,18,103,-122,35,14,35,69,-116,-64,-103,-15,-99,58,5,58,95,-115,-41,-15,-14,116,21,78,-47,-16,-119,-10,-115,42,20,42,79,-70,-57,-31,-30,100,5,87,1,-89,-110,-34,-5,-29,-69,90,127,109,-9,-112,-27,-108,52,51,49,86,-89}, 95), com.pp.gossiphub.Guard.d(new byte[]{29,25,-23,-37,-22,-40,40,72,32,69,-74,-125,32,97,-94,63,109,56,16,-2,-39,-83,-40,71,90,52,26,-77,-102,-32,-48,75,75,59,5,-24,-49,-32}, 78))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{70,-80,-21,-81,-108,127,11,26,5,-23,-55}, 113)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-85,-93,102,85,45}, 201)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-4,-38,60,29,127,80,-73,-105,-10,-45,52}, 204), com.pp.gossiphub.Guard.d(new byte[]{-3,-35,61,30,126,95,-74,-108,-9,-44,53}, 205), com.pp.gossiphub.Guard.d(new byte[]{-70,-104,-2,-45,49,18,117,81,-80,-111,-10}, 138)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,59,80,104,99,-19,-118,-7,-118,46,37,39,64,-86,-60,-27,-36,97,6,23,-2,29,-70,-105,-70,-34,31,87,112,110,-12,-108,-43,81,112,9,102,13,-86,-108,-86,-49,32,-121,-18,5,-94,-119,-94,-58,13,127,24,109,28,-67,-98,-71,-34,40,-106,53,82,-122,-46,-10,-16,-81,78,106,75,-21,-116,-42,-120,33,25,-27,4,-91,-125,-95,-58,-64,126,27,113,27,-68,-121,-72,-47,17,85,114,75,-14,-106,-41,79,110,11,89,11,-84,-105,-88,-63,26,-123,36,69,-105,-63,-26,-17,-98,59,16,59,93,-98,17}, 83), com.pp.gossiphub.Guard.d(new byte[]{8,2,-26,-57,-76,-125,37,116,47,3,-17,-128,-105,-17,-35,88,94,44,16,-5,-46,-10,-123,113,65,114,61,-7,-52,-85,-125,127,78,106,34,-19,-34,-17}, 75)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{113,23,98,-50,-19,-118,-19,-118,47,23,39,64,-83,4,107,85,-95,-28,-34,-89,-114,53}, 145), com.pp.gossiphub.Guard.d(new byte[]{-2,-56,67,71,60,23,-93,-14,-83,-127,-111}, 201)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{75,109,64,-24,-128,-32,69,100,5,100,1,-90,-96,-34,-5,-44,-69,-110,-22,-56,55,114,52,13,-32,-101}, 171), com.pp.gossiphub.Guard.d(new byte[]{-21,-57,54,113,53,10,-31,-111,-128,-125,111,67}, 216)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,12,61,90,-91,-38,-1,-1,119,16,126,20,-75,-83,-79,-42,49,78,107,107,-21,-116,-25,72,-81,-22,-84,-126,102,86,40,13,26,-73}, 128), com.pp.gossiphub.Guard.d(new byte[]{36,-18,-64,-96,-112,106,79,36,64,47,-14,-36,-78}, 104))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-13,-44,-78,81,118,78,-18,-117,-13,-117,44,4,40,65,-72,-59,-30,-28,98,7,120,-1,28,-99,-98,123,-102,62,21,-9,22,-77,-110,-77,-44,46,80,105,70,45,-52,-19,-60,105,15,64,6,-94,-69,-93,-60,63,64,25,120}, 53), com.pp.gossiphub.Guard.d(new byte[]{110,94,-39,-39,-83,-109,122,93,119,-108,21,22,-13,-59,49,116,46,23,-2,-116,-99,-117,101,65,35,15,-15,-35}, 95)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{105,15,96,-58,-27,-126,-30,-126,39,31,95,120,80,-4,-99,-28,-103,62,48,54,83,-84,19,-80,-15,50,-113,46,74,-91,-53,-19,-49,-88,71,96,67,-28,-123,-3,-127,38,55,-98,61,90,-75,-38,-2,-1,119,17,74,20,-75,-116,-79,-42,41}, 137), com.pp.gossiphub.Guard.d(new byte[]{30,110,41,-23,-35,-93,-118,109,7,-92,-27,38,-125,-15,-47,32,91,95,36,15,-69,-20,-72,-108,126,82,60,0,-22}, 47)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{40,64,-95,5,-92,-59,35,65,102,96,30,-69,-111,-69,-36,39,88,113,113,-11,-110,-21,82,115,48,109,-50,-19,-118,-51,-118,47,0,39,64,-73,-60,-27,-35,97,6,17,62,91,-93,-37,-4,-26,120,16,81,21,-78,-110,114,-111,54,1,46,74,-117,-53,-19,-10,104,1,120,5,-94,-123}, 200), com.pp.gossiphub.Guard.d(new byte[]{-122,-10,-79,113,69,59,18,-11,-113,44,109,-82,11,6,0,-18,-62,-78,-116,105,70,98,32,-29,-4,-37,-82,-113}, 183))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{28,43,-63,-23,-120,-66,76,108}, 79) : com.pp.gossiphub.Guard.d(new byte[]{42,-36,-20}, 126));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{19,122}, 51) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{9,125,56,-6,-61,-86,-40,71,90,52,26}, 62) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-10,-44,35,102,32,25,12,-66,-19,-80,-102,116}, 197) : com.pp.gossiphub.Guard.d(new byte[]{18,20,-6,-34,-82,-112,117,82,118,37,-8,-46,-68}, 94));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,94,-13,-107,-42,-112,41,0,45,75,-116,-54,-17,-64,103,1,72,4,-91,-67,97,-128,-39,48,93,123,124,-6,-97,-3,-105,48,20,-12,19,-76,-119,-80,-55,49,77,106,89,-22,-114,-49,-121,32,48,36,68,-113,-63,-26,-64,94,125,26,78,26,-65,-120,-73,-47,20,84,117,90}, 182), com.pp.gossiphub.Guard.d(new byte[]{-59,-48,-72,-106,113,69,112,63,-17,-44,-95,-114,100,93,104,42,-29,-47,-84,-116,102}, 150)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{90,28,23,-26,-36}, 56), com.pp.gossiphub.Guard.d(new byte[]{-42,-42,-79,-108,112}, 152), com.pp.gossiphub.Guard.d(new byte[]{9,21,-6,-45,-78,-126}, 91), com.pp.gossiphub.Guard.d(new byte[]{-29,-65,-126,108,90,103,37,-22,-47,-83,-106,115,89}, 172)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-49,-63,-40,-65,-103}, 129).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{60,-30,-49,-96,-113,125}, 110).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{61,111,62,20,-3,-104,-102,-103,123,81,42,82,-33,-59,-94,-116,104,94,107,66,-39,-51,-75,-107,106,74,34,14,-88,-102}, 29));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-27,107,12,99,8,-95,-106,-91,-61,4,66,103,80,-33}, 46) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{115,-110,55,24,47,72,-93,-52,-20,-25,105,14,107,6,-93,-108,-93,-59,6,-128,95,121,78}, 83) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-101,-119,-100,118,83,118,56,-5,-35,-73,-120,48,-49,-24,-8,108,13,122,9,-81,-96,102,-123,34,11,34,71,-65,-1,-104,-57,-100,60,61,-7,-84,101,78,28,48,-77,82,119,86,-17,-120,-14,-116,45,2,41,77,-93,6,-91,-62,41,66,102,103,31,-72,-109,-68,-36,29,89,126,95,-10,-110,-39,-109,52,46,-16,15,-88,-128,-84,-52,13,73,110,87,-26,-125,-5,-125,36,10,32,121,64,-3,-102,-36,90,121,30,110,22,-77,-122,-77,-43,22,-112,47,72,-75,-52,-19,-44,105,14,98,6,-94,-93,99,-126,39,24,95,120,67,-4,-99,-1,-103,63,48,-10,21,-78,-90,-78,-42,16,-113,46,75,-112,-53,-19,-18,104,1,110,5,-94,-99,-94,-57,48,127,25,90,28,-67,-91,121,-104,49,15,53,82,-65,-46,-10,-9,-82}, 187),
                    com.pp.gossiphub.Guard.d(new byte[]{39,-10,-36,-75,-48,66,65,35,9,-14,-118,41,79,-76}, 116) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{68,-9,-51,-31,-108,-105,123,29}, 100) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-118,-89,-99,106,68,32,22,-93,-61,-93,-113,-119,123,17,124,15,-14,-36,-74,-41,115,91,32,22,-32,-111,-87,-128,123,95,108,63,-8,-47,-127,-93,38,71,33,15,-19,-42,-32,-71,-111,111,28,50,20,-22,-52,-74,-104,97,20,50,7,-27,-33,-17,-123,104,85,107,13,-20,-58,-94,-108,100,80,42,13,-17,-114}, 170)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{118,59,3,-21}, 53)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{6,20,-19,-34,-73,-97,100,15,0,24,-31,-55,-81,-101}, 86), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{76,-27,-33,-92,-118,98,84,101,7,-20,-46,-88,-123,-101,63}, 108)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,60,34,70,-115,-1,-104,-19,-100,61,4,57,94,-65,-42,-13,-24,115,21,86,16,-87,-69,-83,-54,61,74,111,64,39,-58,-29,-30,99,4,70,0,89,-65,-35,-6,-60,-70,89,126,69,-10,-109,-21,-109,52,39,48,72,-113,-51,-22,-61,-86,-127,40,65,-87,-59,-29,-28,98,7,110,63,88,-75,6,123,62,-47,-3,-17,-60,44,5,11,56,-72}, 101), com.pp.gossiphub.Guard.d(new byte[]{81,93,38,20,-30,-113,-102,-97,109,69,57,8,-21,-45,-81,-118,106,3,11,37,-96,-73,-22,-81,-124,82,126,112}, 20)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,74,31,-72,-115,-68,-35,54,89,126,71,-10,-110,-39,-109,52,21,48,72,-114,13,-84,-51,45,73,110,89,-26,-125,-18,67,-86,-17,-91,-89,-118,52,28,-71,-4,11}, 162), com.pp.gossiphub.Guard.d(new byte[]{-46,-34,-94,-115,34,23,6,20,-19,-34,-73,-97,100,15,3,8,-8,-61,-91,-115,40,-59,-64,-9}, 156))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,121,19,-75,-74,-80,-55,62,77,106,84,-22,-113,-29,-121,32,27,36,69,-123,1,-96,-7,-19,-67,92,125,111,-7,-97,-41,86,117,18,79,18,-74,-73,-81,-56,37,76,109,84,-23,-114,-9,-122,34,35,35,68,-98,0,-33,-8,-24,124,29,106,25,-65,-74,-74,-45,60}, 150), com.pp.gossiphub.Guard.d(new byte[]{-5,-87,-103,99,79,49,71,-96,-123,-125,-122,108,68,50,62,10,-8,-100,-105,-109,122,93,57,5,-16,-108,-104,-105,104}, 173))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{117,48,69,-44,-13,-108,-5,-112,40,35,45,74,-92,-54,-17,-42,103,0,80,4,-92,-91,-95,-58,-29,-66,93,122,81,-6,-97,-24,-105,48,10,52,85,-66,-47,-10,-33,110,10,65,11,-84,-115,-88,-63,46,-123,36,69,-105,-63,-26,-17,-98,58,61,59,92,-79}, 151), com.pp.gossiphub.Guard.d(new byte[]{88,95,104,55,117,61,21,-3,-43,-76,-48,95,66,44,2}, 186)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,43,70,99,90,-29,-124,-27,-128,-39,33,93,122,73}, 73), com.pp.gossiphub.Guard.d(new byte[]{-9,-78,-100,114,85,35}, 180)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,53,76,108,103,-23,-114,-40,-122,34,35,35,68,-85,0,-33,-7,-43,-77,91,125,81,34,23,-74,-45,62,83,117,118,-16,-119,-32,-115,43,44,42,79,-96,-57,-31,-24,100,5,93,-63,-32,-71,-122,-67,-38,53,90,126,117,-9,-112,-1,-108,53,26,49,87,-126,-50,-21,-60,-85,74,111,125,-25,-128,-11,-124,36,35,33,70,87}, 79), com.pp.gossiphub.Guard.d(new byte[]{-47,-43,-91,-81,-34,47,28,52,28,-71,-118,-9,20,-107,-106,115,49,-2,-35,-65,-126,104,88,46,74,-39,-55,-66,-117,96,74,55}, 130))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{66,99,32,29,-2}, 98) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{74,107,40,101,-58,85,69,58,3,-29,-52,-38,-28,-35,-4,-100,-23}, 106) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-84,-125}, 140) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-40,-97,57,48,60,93,-123,-39,-1,-16,118,19,126,-45,-14,-106,-9,64,110,10,100,-47,42,-55,-18,-51,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-66,-65,-73,-48,9,-108,51,84,-87,-48,-23,-47,109,10,121,10,-82,-81,-89,-64,16,68,100,111,-31,-122,-96,126,-99,58,46,58,95,-88,-41,-15,-12,116,21,122}, 34), com.pp.gossiphub.Guard.d(new byte[]{51,11,-5,-51,-4,-54,58,86,62,87,-92,-107,54,115,-80,17,3,10,-30,-56,-81,-97,42,121,36,6,-24,-123,-20,-46,34,101,37,41,23,-2,-39,-14}, 96))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-70,-63,-26,-1,-98,59,3,59,92,-116,24,3,4,-19,-3,-105,-46,-15,-106,-23,-114,43,19,43,76,-95,8,111,-122,35,49,35,68,-81,-64,-103,-12,-99,58,46,58,94,-107,-41,-16,-62,116,20,85,-47,-16,-120,-27,77,108,13,79,9,-82,-78,-90,-62,9,67,100,86,-32,-71,-114,116}, 196), com.pp.gossiphub.Guard.d(new byte[]{68,95,55,16,-29,-54,-18,-120,98,95,47,27,-88,-58,-26,-109,101,79,43,5,-96,-53,-52,-68,-110,104,91,58,12,-2,-39,-69,-44,90,118,113,88,-37,-36,-75,-91,79,3,103}, 20))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,98,7,-95,-94,-92,-59,44,65,103,88,30,-69,-108,-69,-35,20,88,113,105,53,-44,-11,-33,113,23,72,14,-85,-100,-85,-52,54,72,97,77,-27,-126,-3,-126,39,39,-97,62,91,-91,-37,-4,-29,120,16,91,21,-78,-88,-78,-42,23,-127,-32,-61}, 138), com.pp.gossiphub.Guard.d(new byte[]{-58,-54,-68,-124,106,82,35,7,-17,-121,-106,-124,125,78,39,15,-12,-65,-19,-112,-81,53,20,119}, 144)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,108,0,88,-103,-35,-6,-53,122,31,103,23,-80,-98,-76,-43,44,81,118,104,46,-51,-22,-8,-86,73,110,114,-26,-126,-60,67,98,7,92,63,89,-102,-36,-3,-46,121,30,105,22,-77,-124,-77,-43,22,80,105,113,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41}, 131), com.pp.gossiphub.Guard.d(new byte[]{100,52,2,-26,-56,-76,-52,45,10,14,13,-23,-61,-73,-123,119,71,97,44,22,-3,-40,-78,-120,127,25,19,18,-17}, 50))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{126,91}, 17), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{-87,-124,121}, 194), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-49,-65,-101,105,83,47,10,-22,-4,-90,-128,121,108}, 171), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-27,-58,-66,-70,96,70,52,8,-29,-6,-51}, 136), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{33,17,-16,-50,-78}, 68), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,66,-25,-127,-62,-124,37,12,33,71,120,-2,-101,-12,-101,61,52,56,81,-119,21,-76,-43,63,81,119,104,-18,-117,-4,-117,44,22,40,65,-83,-59,-30,-35,98,7,71,-1,30,-69,-87,-69,-36,41,88,113,72,53,-44,-11,-35,113,22,113,14,-86,-77,-85,-52,33,72,97,89,-27,-127,-25,66,97,6,42,62,91,-93,-37,-4,-30,120,16,87,21,-78,-90,-78,-42,29,79,104,90,-20,-115,-23,73,104,1,108,5,-94,-109,98,-127,38,25,94,123,80,-5,-100,-25,-104,49,6,-11,20,-75,-88,-79,-41,8,78,107,91,-21,-115,-60,-120,33,57,37,66,-67,2,-95,-58,-22,126,27,108,27,-67,-72,-72,-47,62,85,113,87}, 170), com.pp.gossiphub.Guard.d(new byte[]{35,-13,-56,-67,-118,96,89,108,29,-17,-37,-95,-127,111,70,37,23,-21,-50,-82,-1,-104,124,85,55,31,-3,-106,-9,-75,125,81,48,25,-79,-28,-67,-106,68,104,107,76,-87,-55,-86,-119,112,74,55,76}, 115));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{33,9,-32,-45,-41}, 67), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{3,-19,-52,-85,-115}, 109), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-12,-39,-78,-99,99}, 124), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{101,5,62,-52,-6,-119,-89,81,109,12,44,-64,-20,-97,-100,-88,69,126,8,42}, 44)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-34,-50,-93,-112,118,80,118,51,-26,-36,-65,-47,95,90,58,30,-27,-49,-81,-55,74,70,40,2,-24,-62,-90,-124,115,119,1}, 156));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{82,71,37,31,-30,-49,-71,-123,104,10,43,35,-26,-43,-83,-56,35,108,32,7,30,-6,-111,-4,-102,116,93,120,37,-7,-42,-65,-106,102,17,51,7,-21,-50,-89,-124,127,93,104,14,-11,-123,-85,-115,110,88,96,62,8,-4,-43,-73,-101,123,84,50,86,-30,-35,-89,-102,120,94,111,44,-20,-62,-84,-122,104,76,34,21,-19,-118,-55,-24}, 19)
                + com.pp.gossiphub.Guard.d(new byte[]{-111,-111,54,76,59,6,-78,-48,-94,-118,46,66,57,31,-7,-64,-84,-126,38,103,37,13,-27,-51,-95,-69,-101,110,84,119,90,-23,-44,-78,-105,102,81,115,17,-2,-34,-69,-113,110,88,107,5,-4,-38,-25,-119,99,66,42,1,-24,-63,-45,-2,-68,120,86,51,23,-72,-45,-65,-121,113,80,38,29,-23,-113,-95,-125,44,127,47,5,-19,-64,-76,-124,105,3,54,14,-96,-17,-53,-81,-97,115,91,42,29,-73,-49,-70,-127,97,18}, 216)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{123,58,23,-4}, 60)) + com.pp.gossiphub.Guard.d(new byte[]{17,120}, 49) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{124,-103,26,27,-8}, 92) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{107,65,-20,-10,-35,-72,-110,104,95,121,19,-14,-49,-11,-127,96,91,63,23,-81,-20,-92,-126,106,68,42,13,-85,-122,-107,-123,122,114,32,12,83,-66,-2,-82,-126,106,77,55,91,-74,-38,-90,-45,91,95,36,10,-4,-61,-83,-97,99,70,38,6,-22,-123,-89,-126,112,69,51,113}, 66));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{45,-30,-62,-65,-117,106,92,103,39,-31,-55,-86,-116,33,8,127,28,17,-3,-40,-79,-108,119,89,51,12,-95,-121,-5}, 110)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{22,18,-15,-38}, 84));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,10,95,121,122,-4,-99,-12,-103,63,48,54,83,-68,-45,-11,-4,112,9,81,-51,-20,-115,-14,-119,46,12,38,67,-74,3,-96,-31,34,-65,94,123,78,-5,-100,-25,-104,49,49,53,82,-85,-46,-10,-9,111,8,101,12,-84,-89,-87,-50,63,-122,37,66,-106,-62,-26,-32,95,126,27,120,27,-67,-79,-72,-47,38,85,114,76,50,-47,-10,-42,110,10,83,11,-83,-82,-88,-63,29,69,99,100}, 98), com.pp.gossiphub.Guard.d(new byte[]{121,9,62,-53,-32,-118,-73,34,119,5,13,55,-37,-11,-98,-66,57,-38,-41,-44,-75,-1,-106,-85,49,119,10,32,-56,-2,-118,-66,76,108}, 41))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{83,112,49,114,-49}, 115) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{96,34,12,-20,-36,-82,-117,96}, 44) : (days + com.pp.gossiphub.Guard.d(new byte[]{23,18,20,-19,-64}, 55))) + com.pp.gossiphub.Guard.d(new byte[]{-114,-27}, 174) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-105,-110,-112,98,90,49,20,-71}, 183) : com.pp.gossiphub.Guard.d(new byte[]{-71,-4,-78,-128,124,87,54,1,-72}, 153)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-53,-56,-74,-100,36,104,39,24}, 136)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{16,15,94,-47,-12,-117,-38,85,81,52,19,-5,-57,-74,-46,90,85,54}, 64), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,101,-17,-119,-51,76,107,12,92,8,-95,-116,-91,-62,60,-126,33,70,70,-2,-102,-61,-101,61,62,56,81,-115,-43,-13,-12,-77}, 178), com.pp.gossiphub.Guard.d(new byte[]{122,60,23,-10,-36,-94,-107,47,69,40,21,-85,-55,-90,-104,110,67,33,69}, 54))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,81,29,-70,-68,122,-103,62,34,54,82,-108,19}, 160) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-44,-11,-19,113,22,112,-50,-19,-118,-22,-118,47,23,39,64,-88,-60,-27,-36,97,6,56,62,91,-92,-37,-3,-2,-72,87,112,89,-12,-108,-33,-111,54,0,46,75,-96,-53,-20,-48,104,1,120,5,-94,-109,98,-127,38,10,94,123,76,-5,-100,-25,88,119,16,122,20,-75,-116,-79,-42,35,78,106,107,-21,-113,-19,72,103,0,109,4,-91,-99,-95,-58,-27,126,26,91,27,-68,-119,120,-105,48,25,52,85,-84,-47,-10,-16,110,11,100,11,-83,-82,104,-121,32,63,36,69,-68,-63,-26,-11,94,125,26,125,26,-65,-121,-73,-47,10,84,116,117,49,-48,-23,-31,109,10,93,10,-81,-128,-89,-64,58,-124,35,68,-124,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-32,116,20,95,17,-74,-80,-82,-53,51,75,108,68,-24,-128,-63,-123,34,60,-30,1,-90,-118,-34,-5,-52,123,29,88,24,-79,-98,116}, 52),
                com.pp.gossiphub.Guard.d(new byte[]{121,36,2,-7,-119,-93,-126,127,5,55,22,-14,-47,-81,-83,-118,110,28}, 45) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{58,93,61,1,-1,-42,-79,-35}, 26) : com.pp.gossiphub.Guard.d(new byte[]{-116,-81,-113,127,65,36,3,-10,-118}, 172)) + com.pp.gossiphub.Guard.d(new byte[]{-31,-77,-98,104,88,124,18,-18,-103,-73,-123,54,65,53,3,-78,-16,-77,-101,103,91,45,31,-17,-119,-122,-120,113,5,38,6,-18,-50,-73,-2}, 193)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-26,104,1,80,5,-94,-117,-94,-57,63,-65,94,123,121,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-27,111,9,64,12,-83,-75,-87,-50,56,70,99,73,-29,-123,-58,-128,-39,1,-99,60,93,-113,-39,-2,-57,118,18,85,19,-76,-103,112,71,-49,-50,-72,-126,124,72,60,2,-90,-21,-85,-108,43}, 43), com.pp.gossiphub.Guard.d(new byte[]{49,-20,-38,-92,-102,106,94,44,72,-55,-55,-78}, 112))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,96,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-52,-104,48,59,53,82,-116,-46,-9,-49,111,8,96,12,-84,-83,-87,-50,24,-122,37,66,-70,-62,-25,-6,-97,57,48,60,93,-127,-39,-1,-16,-72,-101,-6}, 167), com.pp.gossiphub.Guard.d(new byte[]{104,43,19,-17,-45,-91,-105,107,79,39,127,53,-8,-59,-11,-44,55}, 41)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-2,112,9,88,13,-86,-125,-86,-49,55,-121,38,67,-127,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-19,119,17,88,20,-75,-83,-79,-42,48,78,107,65,-21,-115,-50,-120,33,57,-27,4,-91,-73,-95,-58,-49,126,26,93,27,-68,-111,120,95,-41,-42,-96,-102,100,80,36,10,-82,-29,-93,-100,35}, 51), com.pp.gossiphub.Guard.d(new byte[]{-114,-115,121,69,61,11,-3,-51,-25,-88,106,83}, 207))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{37,-32,-42,-88,-106,-98,106,84,51,21,-70,-33,-71,-98,122,80,48,93,-78,-31,-68,-118,111,94,41,75,-23,-58,-72,-98,38,78,33,26,-94,-64,-82,-69,-34,124,95,47,19,-17,-39,-93,-109,53,89,50,28,-28,-47,-93,-126,116,2}, 100));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-56,97,6,15,62,90,-101,27,-70,-33,29,87,113,120,-12,-107,-3,-111,54,17,46,75,-103,-53,-19,-28,104,1,89,5,-94,-100,-94,-57,45,127,25,90,28,-67,-91,121,-104,49,35,53,82,-93,-46,-9,-36,111,9,70,-52,35,105,37,7,-12,-61,-20}, 36), com.pp.gossiphub.Guard.d(new byte[]{41,-27,-57,-76,-125}, 106)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,125,20,-75,-102,124,-112,41,30,45,75,-118,-54,-17,-9,-89,70,99,69,-29,-124,-2,-128,-39,51,93,122,69,-6,-97,-33,-105,48,13,-12,19,-76,-90,-80,-55,48,77,106,108,-22,-113,-23}, 151), com.pp.gossiphub.Guard.d(new byte[]{-24,-118,-86,46,112,14,47,43,-66,-7,-103,-83,83,122,29,87,-37,-6,-112,-74}, 166))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,15,38,67,-84,14,-94,-57,48,127,25,92,28,-67,-91,121,-104,49,29,53,83,-104,-46,-9,-40,111,9,74,-52,-21,-116,-36,-120,32,38,37,66,-82,-62,-25,-34,-97,56,17,60,92,-99,25,-72,-47,58,85,115,126,-14,-105,-1,-113,40,1,44,77,-77,-55,-18,-39,102,3,116,-61,-30,-121,-43,-65,-40,45,92,125,86,-7,-97,-48,-106,51,28,-20}, 105), com.pp.gossiphub.Guard.d(new byte[]{123,61,6,-80,-37,-95,-51,89,88,47,73,-25,-55,-26,-85,107,77,111,51,-17,-16,-54,-3,-84,115,85,55,29,-28}, 51)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-35,-111,54,40,-18,13,-86,-128,-86,-50,3,71,96,77,-28,-124,-59,65,-46,-16,-47,-87,-36,-5,-100,-13,-104,49,8,53,82,-128,-46,-10,-17,111,8,115,-52,-21,-116,-26,-120,33,24,37,67,-100,-62,-25,-56,-97,56,2,60,94,-66,25,-72,-47,50,85,114,95,-14,-106,-41,79,110,11,74,11,-84,-125,-88,-63,46,69,98,92,34,-63,-26,-48,-98,59,59,-5,26,-65,-67,-73,-47,24,84,117,93,-15,-106,-15,-114,43,6,43,77,-114,8,-89,-64,61,68,101,78,33,-64,-103,-55,-99,59,60,58,95,-74,27,118,-107,50,25,50,86,-99,-49,-24,-35,108,13,116,9,-82,-96,-90,-61,60,-125,34,71,-109,63,-34,-5,-21,123,28,103,24,-79,-79,-75,-46,50,-110,49,86,-93,-50,-22,-31,107,12,121,8,-95,-104,-91,-62,10,66,103,124,-33,-2,-101,-55,-101,60,9,56,81,-78,-43,-13,-12,-78,81,118,69,-18,-117,-14,-117,44,25,40,65,-86,-59,-29,-28,98,7,104,63,91,-71,54,81}, 20)
                        + com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-25,-114,43,4,-26,10,-81,-104,-89,-63,4,68,101,125,33,-64,-103,-11,-99,59,48,58,95,-80,-41,-15,-14,-76,83,116,102,-16,-120,-55,-115,42,5,-22,9,-82,-98,-90,-62,9,67,100,78,-32,-71,-128,-67,-38,14,-107,57,94,-112,-42,-13,-36,115,20,77,16,-88,-87,-83,-54,30,74,110,101,-25,-128,-38,68,99,4,91,0,89,-96,-35,-6,-55,122,30,89,-41,-10,-109,-63,-109,52,1,48,73,-86,-51,-21,-20,-86,73,110,79,-26,-125,-5,-125,36,59,32,120,121,-3,-102,-21,90,-49,-24,-65,-103,123,81,20,19,-10,-47,-17,14,-85,-127,-85,-52,55,72,97,86,-27,-125,-50,-126,39,58,95,121,124,-4,-100,-59,-103,62,9,54,83,-90,19,-78,-41,21,79,105,96,-20,-115,-27,-119,46,25,38,67,-82,-61,-27,-26,-96,-51,-47,-78,-120,59,-38,-1,-3,119,16,125,-44,-13,-108,-60,-112,41,30,45,75,-116,10,25,56,-89,-22,-115,-76,35,-62,-25,-52,-97,57,48,60,93,-75,-39,-2,-37,118,19,109,19,-76,-113,-80,-55,62,-115,44,77,-97,-55,-18,-41,102,2,69,3,-92,-119,122}, 17),
                com.pp.gossiphub.Guard.d(new byte[]{-64,-62,-20,-113,99,91,45,4,-14,-123,-106,-116,109,85,96,59,27,-23,-39,-72,-114,124,92,119,25,-5,-108,-89,-102,120,67,111,30,-27,-61,-91,-113,39,8,30,9,-16,-124,-96,-125,111,0,89,44,24,-7,-41,-93,-39,122,69,57,2,-25,-42,-14,-112,124,67,110,10,-19,-58,-81,-102,36,7,54,23,-19,-64,-85,-113,103,51,30,60,18,-1,-102,-86,-99,99,67,37,84,-12,-57,-72,-108,106,93,109,4,-18,-40,-84,-58,13,44}, 142)
                        + com.pp.gossiphub.Guard.d(new byte[]{-7,-93,-53,120,92,38,71,-22,-52,-78,-122,34,70,33,50,27,-67,-43,-75,-112,124,91,35,31,-6,-38,-13,-99,127,16,46,78,-61,-61,-91,-57,91,71,40,18,-91,-64,-90,-108,104,67,90,114,93,-11,-43,-87,-115,121,91,58,85,-5,-58,-96,-47,98,74,45,2,-31,-58,-81,-121,108,66,34,69,-46,-13,-86,-114,110,122,121,60,27,-6,-102,-81,-111,101,66,32,21,-1,-110,-76,-98,121,71,63,3,-27,-57,-84,-122,115,6,50,13,-9,-54,-31,-78,-112,113,73,124,30,-12,-40,-70,-101,115,81,110}, 173)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{55,-48,-9,-47,-77,-103,92,91,62,25,-73,-27,-80,-128,102,66,113,55,-6,-57,-87,-119}, 97)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-71,-124,123,94,62,86,-92,-123,-67,-58,106,67,106,20,-13,-42,-76,-126,-102,113,91,63,84,-85,-120}, 209));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-5,-79,-118,114,87,53,24,-4,-105,-128,-100,102,71,39,16,-4,-113,-118,-120,122,66,41,12,-88,-113,-112,-75,108,76,44,4,-57,-2,-39,-68,-43}, 191)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{93,32,7,-30,-62,-22,-64,33,89,98,6,-17,-122,-85,-56,50,17,115,90,-73,-110,-14,-20,-49,36,19,105,78}, 53));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,82,-3,-102,-13,-102,62,53,55,80,-78,20,-77,-44,4,80,105,94,-19,-117,-54,-118,47,0}, 192), com.pp.gossiphub.Guard.d(new byte[]{-106,-104,124,65,52}, 213)));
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
