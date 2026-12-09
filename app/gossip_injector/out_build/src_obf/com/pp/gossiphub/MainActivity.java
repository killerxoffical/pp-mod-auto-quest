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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{9,111,87,-46,-48,-73,-45,32,1,98,89}, 57));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{92,-68,-118,-115,-115,100,6,119,84,-79,-108}, 108));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{57,-39,-5,-7,-95,93,126,4}, 119).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{113,17,51,-79,-23,-107,-74,76}, 63) : com.pp.gossiphub.Guard.d(new byte[]{104,22,55,-61}, 58);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{110,74,-68,-1,-65,-102,56,5,102,71,-94}, 94);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{-47,-70,-121,96,91,33,24,-18,-36,-81,-125,121}, 182);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{90,83,40,9,-16,-56,-9,-66,116,70,49,29,-29}, 29);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-58,-81,-101,111,66,33,4,-23,-58,-79,-49,103,112,77,46,21,-21,-46,-72,-118,117,89,39}, 47);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-17,-94,69,124,107,-120,9,10,-25,-89,102,80,42,20,-28,-128,-14,-79,-103,60,107,59,23,-3,-37}, 145);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{-30,-128,-95,89}, 176);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{112,78,79}, 65);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{87,48,0,-18,-20,-46,-68,-120,114,85,55,32}, 35),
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
                            .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-127,-108,115,90,60,4,-8,-46,-22,-65,109,85,47,3,-19,-64,-93,-107,105,112,80}, 210))
                            .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-40,-62,-86,-120,101,77,103,18,-22,-124,-75,-121,115,73,89,39,93,-3,-53,-86,-39,113,89,34,16,-13,-63,-69,-123,105,1,110,61,-32,-50,-85,-102,109,7,34,10,-13,-51,-82,-114,97,123,30,60,18,-1,-102,-80,-106,100,66,52,24,-1,-110,-91,-104,106,14,34,10,-19,-61,-86,-127,102,74,101,52,-45,-126,-115,-88,-81,62,124,12,48,-76}, 141))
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
                com.pp.gossiphub.Guard.d(new byte[]{72,97,76,-27,-125,-50,-126,39,16,95,120,66,-4,-99,-9,-103,62,8,54,83,-99,19,-78,-41,62,79,105,102,-20,-115,-21,73,104,1,92,5,-94,-99,-94,-57,50,127,25,92,-36,-7,-70,-51,88,119,16,66,20,-76,-75,-79,-42,33,-114,45,74,-104,10,-87,-50,63,70,98,99,-29,-124,-34,-128,-39,24,93,122,81,58,-39,-2,-32,118,19,106,19,-76,-74,-80,-55,47,-115,44,77,-84,-55,-17,-32,102,3,82,3,-91,-96,-96,-7,-42}, 168),
                com.pp.gossiphub.Guard.d(new byte[]{-16,-51,-69,-117,117,94,45,89,-43,-40,-78,-112,52,-47,-46,-27,-80,-19,-68,-126,123,88,47,73,-17,-58,-85,-128,119,15,98,17,-14,-10,-35,-72,-113,59,28,121,54,-8,-40,-8,-90,124,93,37,80,-4,-53,-71,-103,123,10,46,29,-18,-62,-96,-105}, 160))));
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-25,-122,-43,88,123,2}, 183));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{0,105}, 32) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-15,-76,-103,118,18,19,31,-32,-35,-71,-119,121,10,26,29,-18,-46,-96}, 182));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-39,-1,-48,-69,85,114,82,-14,-105,-17,-113,40,0,44,77,-76,-55,-18,-32,102,3,124,-61,-30,-121,-8,-65,-39,28,92,125,74,-7,-98,-62,-106,50,57,51,84,-90,-48,-23,-47,109,10,111}, 57), com.pp.gossiphub.Guard.d(new byte[]{67,-68,-12,-118,-72,68,111,14,74,-38,-19,-124,-77,87,97,7}, 114))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-46,-68,-106,112,75,63}, 157) : com.pp.gossiphub.Guard.d(new byte[]{-117,44,5,40,65,-72,-59,-30,-31,98,7,114,63,88,-93}, 107)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{46,4}, 75) : com.pp.gossiphub.Guard.d(new byte[]{-48,-65}, 178);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{23,-27,-60,-116,-98,112,94,40}, 118), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{54,-43,-124,-113,-86,81}, 102));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{-70,-39}, 204));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,116,5,-94,-76,-94,-57,7,127,24,117,-36,-5,-100,-52,-104,49,6,53,83,-110,-46,-9,-40,-81,78,107,105,-21,-116,-20,-120,33,10,37,66,-67,2,-95,-58,-41,126,27,120,27,-67,-72,-72,-47,62,-107,52,85,-105,-47,-9,-30,110,11,99,11,-84,-105,-88,-63,19,69,98,93,-30,-121,-55,-65,-40,53,92,124,119,-7,-98,-56,86,117,18,69,18,-74,-79,-81,-56,63,76,108,107,-23,-114,-17}, 136), com.pp.gossiphub.Guard.d(new byte[]{112,43,6,-18,-65,-41,-77,-36,116,72,121,27,-27,-45,-76,-128,118,18,48,80,-31,-53,-70,-52,106,73,42,7,-14,-56,-79}, 35)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-13,-44,-78,81,118,78,-18,-117,-13,-117,44,4,40,65,-72,-59,-30,-28,98,7,120}, 53), com.pp.gossiphub.Guard.d(new byte[]{-120,-8,-77,83,99,29,48,-41}, 185)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,22,35,68,-106,-64,-103,-39,-99,58,19}, 102), com.pp.gossiphub.Guard.d(new byte[]{-59,-36,-77,-99,50,120,62}, 150)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-11,-100,61,30,57,95,-106,-42,-13,-36,-77,82,119,117,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-15,99,4,127,0,89,-105,-35,-6,-45,122,30,85,23,-80,-86}, 31), com.pp.gossiphub.Guard.d(new byte[]{-39,-53,-67,-106,98,80,116,50,-15,-46,-65,-102,96,89}, 154)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-112,-43,-14,-39,114,23,120,15,-88,-109,-84,-51,58,-119,40,65,-82,-59,-30,-35,98,7,110}, 216), com.pp.gossiphub.Guard.d(new byte[]{0,10,-15,-47,-84,-66,-121,61,114,58,23,-4}, 68)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{28,-74,-48,-8,-43,85,95,55,9}, 121));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-4,122,31,118,23,-79,-78,-76,-43,21,81,118,93}, 61), com.pp.gossiphub.Guard.d(new byte[]{100,45,62,23,-15,-100,-102,-98,125,74,50,5,-26}, 33)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-28,-56,-91,-126,70,66,41,2,-21,-51,-18,-68,-111,112}, 138));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,13,38,67,-70,-61,-28,-39,96,57,45,61,91,-124,-38,-1,-58,119,16,101,20,-76,-65,-79,-42,46}, 105), com.pp.gossiphub.Guard.d(new byte[]{36,-14,-63,-94,-121,96,92,41}, 116)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-117,8,5,36,101,-90,-63,-62,-61,98,31,28,63,124,-71,-40,-39,-38,117,54,119,22,-109,-112}, 105));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,97,10,-81,-106,-89,-64,61,68,101,113,-31,-121,-96,-66,-37,34,91,124,73,-8,-112,-37,-107,50,18,-14,17,-74,-121,-82,-53,51,75,108,95,-24,-128,-53,-123,34,57,34,71,-65,-1,-104,-7,92,123,28,76,24,-79,-122,-75,-45,18,82,119,88}, 141), com.pp.gossiphub.Guard.d(new byte[]{105,38,6,-31,-49,-73,-119,35,114,32,19,12,-23,-46,-82,-97}, 42)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-88,-23,42,69,70,71,-26,-93,-32,-125,0,61,92,93,94,-7,-70,-5,-102,23,20,55,116,-79}, 74));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-42,-110,54,61,47,72,-94,-52,-19,-44,105,14,82,6,-93,-102,-93,-60,8,64,25,118,29,-69,-74,-70,-33,7,-105,54,83,-80,-45,-11,-7,112,9,126,13,-86,-108,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22,-3,30,-99,-88}, 21), com.pp.gossiphub.Guard.d(new byte[]{-61,-19,-37,-68,-120,126,26,24,27,-12,-39,-96,-102,103,18,119,80,-61,-63,-82,-121,43,110,44,30,-18,-59,-96,-60,-31,-92,-45}, 128))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,79,-4,-99,-51,-103,62,48,54,83,-68,19,-78,-41,5,79,104,93,-20,-116,-53,-119,46,15,-26,7,-126,-79}, 191), com.pp.gossiphub.Guard.d(new byte[]{-50,-43,-68,-108,57,113,57,86,119,50,65}, 157))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-67,-60,-27,-62,97,6,0,62,91,-119,27,-70,-33,31,87,112,91,-12,-108,-43,-111,54,40,46,75,-66,11,-86,-49,7,71,96,73,-28,-123,-64,65,96,57,20,61,90,-91,-38,-1,-64,119,16,70,20,-76,-83,-79,-42,49,78,107,92,-21,-115,-60,-120,33,7,-27,4,-91,-124,-95,-58,-64,126,27,116}, 199), com.pp.gossiphub.Guard.d(new byte[]{57,-28,-62,-89,-106,97,3,39,15,-12,-6,-52,-3,-99,59,76,56,20,-2,-46,-11,-111,126,83,56,28,-81,-49,-93,-120,43,90,40,27,-12,-47,-86,-106,103,12}, 105))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,35,72,97,88,-27,-126,-5,-126,39,51,95,121,98,-4,-99,-28,-103,62,7,54,82,-103,-45,-12,-48,-80,79,104,120,-20,-115,-28,-119,46,13,38,67,-111,-61,-27,-20,96,57,9,61,91,-100,26,-71,-33,59,-106,53,82,-106,-46,-9,-27,111,9,64,12,-83,-99,-87,-50,55,70,98,99,-29,-124,-15,64,-97,56,4,60,93,-66,-39,-1,-16,-74,85,114,74,-14,-105,-4,-113,41,42}, 75), com.pp.gossiphub.Guard.d(new byte[]{0,14,-3,-34,-69,-124,120,77,104,10,-13,-42,-80,-61,96,68,96,62,10,-67,-48,-66,-101,106,76,119,64,-75,-41,-69,-109,99,81,44,26,-24,-34,-72,-60}, 80))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,118,27,-68,-121,-72,-47,46,85,114,96,-14,-106,-49,-113,40,19,44,77,-70,-55,-17,-22,102,3,101,-61,-30,-121,-26,-65,-39,28,92,125,101,-7,-97,-36,86,117,18,125,18,-74,-73,-81,-56,63,76,108,109,-23,-114,-17,-122,35,27}, 158), com.pp.gossiphub.Guard.d(new byte[]{104,54,5,-26,-61,-68,-128,117,67,111,10,-30,-116,-91,-123,125,8,42,7,-15,-57,-85,-52}, 56))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,59,61,91,-106,-38,-1,-41,119,16,107,20,-75,-89,-79,-42,49,78,107,101,-21,-116,-31,-120,32,43,37,66,-100,2,-95,-58,-37,126,26,84,27,-68,-119,-72,-47,41,-107,52,85,-85,-47,-10,-11,110,10,65,11,-84,-78,-88,-64,1,-117,-22,-51}, 128), com.pp.gossiphub.Guard.d(new byte[]{-113,-103,111,72,60,14,-24,-62,-28,-126,97,66,47,42,16,-23,-110,-11,-44}, 204))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-19,-98,59,43,59,92,-98,-40,-15,-34,-75,84,117,75,-15,-106,-43,-114,42,33,43,76,-110,-56,-32,-31,-85,-118,-19}, 33), com.pp.gossiphub.Guard.d(new byte[]{-61,-58,-87,-125,101,69,45,73,-31,-55,-24,-53,42}, 144)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{37,-10,-42,-87,-123,-111,106,84,63,26,-18,-48,-73,-103,54,83,53,26,-2,-44,-76}, 100) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-71,-34,18,86,114,121,-13,-108,-2,-112,41,16,45,74,-95,10,-87,-50,33,70,98,99,-29,-124,-41,-128,-40,31,93,122,83,58,22,120,-105,48,31,52,84,-97,-47,-10,-33,110,11,115,11,-84,-124,-88,-63,57,69,98,106,34,9,-96,-7,-52,125,26,76,26,-65,-65,-73,-48,61,-108,51,84,-118,-48,-23,-48,109,11,87,10,-81,-106,-89,-64,2,-115}, 89),
                com.pp.gossiphub.Guard.d(new byte[]{6,7,-15,-59,-69,-108,103,15,15,29,-4,-117,40,105,-86,7,4,23,-21,-44,-79,-124,32,88,95,48,25,-24,-102,-1,-40,80,67,60,16,-10,-63,-15,-40,65,65,109,32,-28,-51,-96,-122,46}, 86))));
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
                com.pp.gossiphub.Guard.d(new byte[]{35,-29,-59,-25,-101,103,72,50,69,-21,-47,-30,-113,101,104,30,43,21,-24,-45,-83,-105,101,9,117,32,-14,-62,-15,-41,95,92,40,26,-30,-49,-66,-56,70,86,53,67,-93,-61,-93,-113,-119,123,29,40,20,-70,-36,-96,-121,122,90,38,22,-78,-42,-79,-126,107,94,96,75,-6,-37,-95,-124,99,86,100,69,-94,-46,-91,-85,-117,109,28,60,15,-16,-36,-78,-123,53,82,58,0,-30,-60,-31}, 109)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{91,124,83,-8,-112,-37,-107,50,3,50,87,-76,-49,-24,-46,108,13,85,9,-82,-104,102,-123,34,38,34,70,-115,-1,-104,-14,-100,61,4,57,94,-126,-42,-13,-54,115,20,88,16,-87,-122,-83,-53,6,74,111,119,39,-58,-30,-61,99,4,94,0,89,-95,29,-68,-35,59,89,126,72,-10,-109,-7,-109,52,15,48,73,-119,-51,-22,-45,106,14,79,-57,-26,-125,-10,-125,36,52,-32,63,88,-72,-36,-3,-60,121,30,66,22,-77,-104,-77,-43,22,-112,45,110,-103,12,-85,-52,12,72,97,78,-27,-125,-50,-126,39,15,-97,62,91,-73,-37,-3,-14,120,17,126,21,-77,-76,114,-111,54,29,46,75,-101,-53,-20,-18,104,1,110,-59,-28,-123,-41,-127,38,47,94,123,78,-5,-99,-34,88,119,16,121,20,-76,-65,-79,-42,61,78,107,121,43,-54,-17,-47,103,0,105,4,-92,-91,-95,-59,-37}, 187),
                com.pp.gossiphub.Guard.d(new byte[]{-116,-119,100,78,101,5,-32,-63,-82,-107,-111,106,29,53,8,-70,-54,-84,-123,127,86,32,31,-21,-111,-68,-128,109,70,41,15,-86,-35,-89,-57,55,5,32,6,-12,-56,-93,-70,-48,61,113,46,22,-19,-47,-6,-110,112,66,58,17,-12,-112,-93,-127,106,69,37,74,-32,-37,-25,-124,105,75,32,9,-28,-60,-111}, 201))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-26,-109,52,38,48,73,-119,-51,-22,-61,-86,73,110,95,-26,-125,-17,-125,36,19,-6,-1}, 22), com.pp.gossiphub.Guard.d(new byte[]{-32,-69,-106,126,74,42,77,-27,-59,-16,-55}, 179)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{10,41,-72,-5,-98,-91}, 90));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-23,-66}, 201) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-41,-72,-111,51,118,48,3,-25,-52,-94,-115,121,78}, 151));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{29,53,-39,-8,-111,-80,86,112}, 94)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{20,29,-1,-50,-70,-124,98,76,106,45,-31,-44,-74,-119,101,90}, 82), com.pp.gossiphub.Guard.d(new byte[]{-39,-47,-67,-108,125,92,58,20,-68,-97,-2}, 154));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{30,20,-11,-54,-84,-41,83,91,51,26,-4,-44}, 92), com.pp.gossiphub.Guard.d(new byte[]{-59,-47,-65,-50,78,68,46,9,-30}, 145));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-113,-55,-17,-22,102,3,107,3,-92,-97,-96,-7,-21,125,27,86,26,-65,-89,-73,-48,42,84,117,95,49,-48,-23,-7,109,11,76,10,-81,-122,-89,-64,61}, 204), com.pp.gossiphub.Guard.d(new byte[]{-55,-52,-95,-114,42,101,33,4,-29,-53,-73,-122,113}, 142)), com.pp.gossiphub.Guard.d(new byte[]{-31,-48,78,77,57,5,-3,-49}, 209));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{119,57,24,-4,-59,-15,-74,99,65,44,24,-30,-60,-82,-56,67,79,54,20,-17,-61,-72}, 54));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-72,-122,101,78,37,4,-25,-101}, 200) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,43,90,126,121,-9,-112,-54,84,115,20,75,16,-88,-87,-83,-54,30}, 93), com.pp.gossiphub.Guard.d(new byte[]{5,25,-6,-64,-13,-79,121,85,44,5}, 87)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-111,54,3,46,74,-115,-53,-20,-47,104,0,75,5,-94,-68,98,-127,38,26,94,122,113,-5,-100,-10,-104,49,8,53,82,-122,-46,-10,-3,111,8,117,12,-84,-83,-87,-50,63}, 113), com.pp.gossiphub.Guard.d(new byte[]{-108,-102,123,64,38,81,-47,-52,-83,-120,127,88}, 214)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,46,91,124,71,-8,-111,-47,-107,50,11,50,86,-105,-49,-24,-59,108,12,71,9,-82,-97}, 94), com.pp.gossiphub.Guard.d(new byte[]{-60,-50,-91,-128,106,80,39,18}, 136)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-14,102,2,68,-61,-30,-121,-45,127,-98,59,12,59,92,-90,-40,-15,-41,117,18,108,18,-73,-98}, 41), com.pp.gossiphub.Guard.d(new byte[]{-23,-92,-103,-116,62,27,124,41,-1,-35,-67,-110,123}, 162)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{124,34,10,-32,-61,-79,-125,108,0,23,30,63,-16,-38,-71,-110,117,88,56,16,-19,-122,-26,-40}, 40), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,40,44,76,-121,-55,-18,-56,102,3,122,3,-92,-128,-96,-7,-48,125,26,100,26,-65,-112,119,-106,51,33,51,84,-71,-48,-24,-29,109,10,84,10,-81,-106,-89,-64,16,68,100,111,-31,-122,-96}, 111), com.pp.gossiphub.Guard.d(new byte[]{-50,-61,-91,-98,104,75,51,70,-60,-64,-82,-117,111}, 141)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,110,-8,-112,-47,-107,50,29,-14,17,-74,-105,-82,-53,50,75,108,89,-24,-128,-53,-123,34,57,-30,1,-90,-118,-34,-5,-52,123,29,88,24,-79,-98,123,90,-67}, 187), com.pp.gossiphub.Guard.d(new byte[]{-47,-60,-95,-83,-99,117,28,60,27,-12,-35,-92,-40,59,26}, 130)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{32,-26,-34,-94,-118}, 115));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-10,-93,-39,84,94,52,7,-11,-63,-85}, 187));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-94,-117,-94,-57,50,127,24,99,28,-67,-67,-71,-34,63,-106,53,82,-124,-46,-10,-9,111,8,99,-52,-21,-116,-38,72,103,0,119,4,-91,-100,-95,-58,-8,126,27,100,27,-67,-66,-72,-47,62,85,115,126,-14,-105,-24,79,110,11,116,11,-84,-106,-88,-63,31,69,99,110,-30,-121,-43,127,-98,59,41,59,92,-87,-40,-16,-9,117,18,123}, 136), com.pp.gossiphub.Guard.d(new byte[]{-11,-68,-118,96,2,14,14,19,-9,-45,-71,-37,93,88,53,18,-27,-107,-14,-45,94,88,51,10,-32,-34,-87}, 166)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-42,-128,-40,25,93,122,85,54,25,-72,-47,60,85,115,126,-14,-105,-32,-113,40,19,44,77,-115,-55,-18,-33,-90,69,98,112,34,-63,-26,-19,-98,59,2,59,92,-98,-40,-15,-50,117,19,84,18,-73,-104,-81,-55,0,76,109,82,41,-56,-31,-34,101,3,78,2,-89,-65,-33,-7,-16,124,29,117,25,-66,-119,-74,-45,11,83,116,79,-16,-119,-10,77,108,13,122,9,-82,-104,-90,-61,47,67,101,108,-32,-71,-114,-67,-37,28,90,127,78,55,-42,-13,-31,115,20,97,16,-87,-118,-83,-53,12,-118,41,78,-104,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-47,-70,89,126,98,-10,-109,-28,-109,53,48,48,73,-90}, 112), com.pp.gossiphub.Guard.d(new byte[]{-26,-80,-128,47,90,34,76,-7,-49,-81,-102,98,85,45,68,-28,-61,-84,-123,-116,50,29,44,9,-13,-38,-67,-124,54,19,116,1,-9,-48,-68,-101,103,64,41,75,-26,-64,-85,-126,104,86,33}, 178)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-57,-22,-100,-78}, 148));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,53,47,73,-128,-52,-19,-59,105,14,121,6,-93,-114,99,-126,39,24,95,121,122,-4,-99,-59,-103,62,8,54,83,-106,-45,-12,-55}, 114), com.pp.gossiphub.Guard.d(new byte[]{107,25,56,-89,-11,-128,-80,87,107,15,39,44}, 42)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-41,121,30,105,22,-77,-125,-77,-44,47,-112,-32,-50,65,77,37,13,-4,-55,-96,-125}, 60), com.pp.gossiphub.Guard.d(new byte[]{-52,-2,-48,-70,-119,122,93,60,88,-72,-106,53,82,-66,-46,-9,-50,111,8,122,12,-83,-108}, 128))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-65,-40,49,92,125,68,-7,-98,-43,-106,51,6,51,84,-81,16,-83,-24,31,-116,-114,-124,110,68,46,21,-19}, 95) : com.pp.gossiphub.Guard.d(new byte[]{116,62,8,-30,-60,-65,-125,42,-53,-50,-11,-90,69,98,79,-30,-121,-2,-65,-40,31,92,125,72,-7,-98,-23}, 49));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-90,-116}, 195) : com.pp.gossiphub.Guard.d(new byte[]{-55,-92}, 171);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-11,-61,-94,-82,124,78,32,10}, 148), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{56,18}, 93).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{35,-8,-57,-71,-113,99,79,45,72,-13,-55,-27,-95,109,69,45,9,12,-10}, 112) : com.pp.gossiphub.Guard.d(new byte[]{-67,-38,55,90,127,70,-9,-112,-41,-108,53,0,49,86,-79,14,-83,-54,38,74,111,86,-25,-128,-14,-124,37,28,-31,0,89,-124,-35,-6,-59,122,31,106,23,-79,-76,116,-109,52,8,48,72,-111,-51,-21,-20,106,15,83,7,-95,-94}, 93)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,34,77,106,85,-22,-113,-54,-121,32,23,36,69,-68,1,-96,-7,-19,-67,92,125,125,-7,-98,-43,-106,51,4,51,85,-106,-48,-23,-14,109,10,116,-54,-23,-114,-24,-122,34,35,35,68,-108,-64,-104,-43,-99,58,19,58,94,-109,23,-74,-45,44,83,116,95,-16,-120,-47,77,108,13,96,9,-82,-105,-90,-61,59,67,100,77,-32,-71,-114,-67,-37,22,90,127,92,-9,-112,-3,84,115,20,68,16,-87,-98,-83,-54,47,74,110,111,39,-58,-29,-50,99,4,127,0,89,-82,-35,-6,-41,122,30,95,23,-80,-99,-76,-42,54}, 80), com.pp.gossiphub.Guard.d(new byte[]{24,29,-32,-36,-92,-114,37,70,38,22,-10,-59,-38,-80,-35,89,85,61,21,-15,-60,-66,-43,50,19,16,16,-2,-56,-94,-116,44,74,36,16,-4,-50,-85,-128,42}, 75)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{27,28,-6,-38,-65,-104,106,74,110,-115,42,62,42,79,-72,-57,-32,-41,100,4,69,-63,-32,-71,-116,-67,-37,16,90,127,111,-9,-111,-34,84,115,20,104,16,-87,-112,-83,-54,12,74,111,73,39,-58,-29,-15,99,4,113,0,88,-97,-35,-6,-45}, 86), com.pp.gossiphub.Guard.d(new byte[]{-121,-121,105,73,107,44,-27,-57,-90,-110,108,74,36,66,-51,-49,-40,-79,-35,115,85,122,52,-15,-39,-65,-104,125,73,55}, 207))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{97,69,53,14,-30,-39,-92,-76,98,64,44,2,-39,-57,-79,-127,96,77,37}, 18), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{46,8,-2,-37,-75,-116,127,105,61,29,-9,-41,-114,-110,122,76,47,0,-18}, 93), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-26,-92,-120,110,10,6,38,-90,-122,-120,-115,109,75,44,9,5,-5,-99,60,93,-113,-39,-2,-57,118,18,83,-45,-14,-105,-30,-113,41,38,44,77,-99,-55,-17,-20,102,3,116,-61,-30,-121,-36,-65,-40,35,92,124,101,-7,-98,-64,-106,51,10,51,85,-114,16,-81,-55,39,-127,43,77,-94,8,-89,-64,41,68,101,92,-31,-122,-113,126,-99,58,36,58,94,-107,-41,-16,-38,116,21,108,17,-74,-123,110,-115,42,62,42,79,-72,-57,-32,-41,100,4,69,-63,-32,-71,-107,-67,-38,36,90,127,72,-9,-111,-46,84,115,20,87,16,-87,-106,-83,-54,39,74,110,111}, 174), com.pp.gossiphub.Guard.d(new byte[]{-63,-63,-93,-125,37,107,13,67,-95,-12,-34,-82,-35,116,82,62,29,-3,-39,-10,-105,97,81,48,29,-11,-113,-81,-97,105,74,106,93,-91,-110,-66,-59,112,76,98,19,-27,-20,-54,-78,-114,126}, 137)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-121,103,1,15,25,56,-67,94,91,88,57,117,62,24,-4,-39,-70,-120,116,16,-81,-56,24,76,109,90,-23,-114,-11,-122,34,35,-29,2,-89,-117,-33,-7,-16,124,29,104,25,-65,-68,-74,-45,11,83,116,78,-16,-119,-52,77,108,13,120,9,-81,-84,-90,-61,19,67,101,106,32,-1,-104,-5,-100,60,61,57,94,-127,-42,-13,-54,115,20,125,16,-88,-87}, 165), com.pp.gossiphub.Guard.d(new byte[]{85,85,63,31,-71,-9,-111,-80,53,-42,-45,-48,-79,-10,-93,-127,108,88,34,4,-18,-120,-91,-109,103,70,47,7,-95,-45,-53,-65,-124,111,27,44,16,-21,-34,-76,-103,113}, 29))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{39,-55,-122,37,66,-90,-62,-25,-34,-97,56,40,60,93,-88,-39,-1,-16,-74,85,114,89,-14,-106,-35,-113,40,2,44,77,-76,-55,-18,-49,102,2,67,3,-92,-109,-96,-8,-7,-67,-15,-78,-108,112,85,62,12,-16,-108,51,84,-117,-48,-23,-48,109,10,97,10,-81,-102,-89,-63,2,-124,35,68,-77,-64,-104,-43,-99,58,44,58,94,-109,23,-74,-45,44,83,117,124,-16,-119,-37,-115,43,38,42,79,-72,-57,-32,-38,100,5,106,-63,-32,-71,-101,-67,-37,28,90,127,109,-9,-111,-46,84,115,20,99,16,-88,-81,-83,-54,30,74,111,87,-25,-127,-38,-124,36,37,-31,0,89,-79,-35,-6,-59,122,31,116,23,-79,-78,116,-111,18,37,-16,15,-88,-97,-84,-52,1,73,110,112,-26,-126,-49,-125,36,17,-32,63,88,-127,-36,-3,-60,121,31,72,22,-77,-93,-77,-44,47,80,104,113,45,-52,-19,-64,105,14,119,6,-93,-114,-93,-60,49,-128,95,121,87,49,-37,-3,-46,-72,87,112,89,-12,-107,-20,-111,54,31,-18,13,-86,-76,-86,-50,5,71,96,74,-28,-123,-4,-127,38,53,-98,61,90,-114,-38,-1,-56,119,16,103,20,-76,-75,113,-112,41,4,45,75,-122,-54,-17,-57,103,0,123,4,-91,-118,-95,-57,-8,126,27,110,-37,-6,-97,-34,-105,48,25,52,85,-84,-47,-10,-33,-82,77,106,125,-22,-114,-55,-121,32,23,36,68,-123,1,-96,-7,-47,125,26,101,26,-65,-108,-73,-47,18,-107}, 104),
                com.pp.gossiphub.Guard.d(new byte[]{-124,-102,116,94,111,33,-61,-128,-21,-89,96,70,46,11,-20,-34,-90,-62,98,79,82,46,17,-7,-49,-65,-107,97,23,62,28,-16,-42,-95,-47,100,71,43,77,-18,-34,-88,-117,100,66,102,12,-25,-52,-84,-63,-30,-97,-86,125,13,-18,-45,-70,-109,123,79,117,0,-14,-62,-15,-124,103,79,57,76,-8,-38,-90,-100,39,18,104,81,-93,-42,-88,-115,-102,109,29,40,20,-70,-53,-67,-104,102,80,58,83,-26,-39,-75,-49,126,76,34,14,-26,-120}, 211)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-110,-52,-20,-21,105,14,117,6,-93,-100,99,-126,39,51,-97,62,91,-92,-37,-4,-57,120,17,124,21,-77,-72,-78,-41,32,79,105,96,-20,-115,-43}, 207), com.pp.gossiphub.Guard.d(new byte[]{-53,-15,-110,-80,72,26,127,88,-60,-29,-123,-92,92,96,5}, 159)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,25,91,125,116,-8,-111,-7,-107,50,13,50,87,-79,-49,-24,-61,108,13,117,9,-82,-113,102,-123,34,54,34,71,-88,-1,-103,-48,-100,61,37,57,94,-87,-42,-13,-31,115,21,92,16,-87,-79,109,68,-33,-49,-91,-115,96,84,36,9,-86}, 94), com.pp.gossiphub.Guard.d(new byte[]{103,44,12,-11,-63,-36,-86,-35,93,95,55,16,-10,-105,-2,-95,113,95,55,22,-30,-50,-93,-60}, 36))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-79,-62,-25,-34,-97,56,58,60,93,-94,-39,-1,-16,118,19,124,19,-75,-68,-80,-55,54,-115,44,77,-103,9,-88,-63,17,69,99,100,-30,-121,-18,127,-98,59,16,59,92,-90,-40,-15,-50,117,19,94,18,-73,-108,-81,-56,51,76,109,90,-23,-114,-8,-122,35,0,-29,2,-89,-122,-33,-7,-6,124,29,76,25,-65,-74,-74,-45,60}, 197), com.pp.gossiphub.Guard.d(new byte[]{-7,-91,-111,125,18,29,25,-20,-53,-93,-97,110,10,13,13,-13,-57,-84,-120,112,2,103,64,56,-1,-48,-71,-120}, 182))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,59,61,90,-77,-38,-1,-54,119,16,107,20,-75,-75,-79,-42,39,-114,45,74,-98,-54,-18,-27,103,0,106,4,-91,-100,-95,-58,-32,126,27,98,27,-68,-117,-72,-47,1,-107,52,85,-127,17,-80,-55,8,77,106,65,-22,-113,-23,-121,33,34,36,69,-99,1,-96,-7,-58,125,26,100,26,-65,-95,-73,-47,24,84,117,103}, 128), com.pp.gossiphub.Guard.d(new byte[]{23,26,-20,-62,-32,-112,-112,113,85,53,31,-71,-5,-74,-126,116,88,60,21,-79,-106,-17,-69,125,72,42,30,-20,-37}, 68))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,110,4,-92,-81,-95,-58,-51,126,26,87,27,-68,-90,-72,-47,41,85,114,113,50,-47,-10,-59,110,10,65,11,-84,-122,-88,-63,56,69,98,75,-30,-122,-57,-65,-40,47,-100,59,92,-75,-40,-15,-34,117,19,94,18,-73,-105,111,-114,43,57,43,76,-71,-56,-32,-25,101,2,107}, 135), com.pp.gossiphub.Guard.d(new byte[]{-25,-81,-115,114,69,31,31,30,-24,-46,-84,-100,56,113,58,26,-11,-57,-69,-97,119,15,30,12,-30,-50,-90}, 164))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-83,-59,-29,-18,98,7,114,63,89,-106,-36,-3,-27,121,30,104,22,-77,-74,115,-110,55,26,47,73,-128,-52,-19,-59,105,14,121,6,-93,-116,-93,-59,6,64,25,108,-35,-4,-99,-10,-103,62,31,54,82,-103,-45,-12,-42,-80,79,104,84,-20,-116,-43,-119,47,32,38,67,-97,-61,-27,-26}, 200), com.pp.gossiphub.Guard.d(new byte[]{5,14,-18,-63,-53,-73,-109,123,27,42,24,-10,-46,-70,-43,119,95,61,2,-11,-53}, 67)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,101,28,-68,-67,-71,-34,8,86,115,114,-13,-108,-5,80,111,8,90,12,-83,-108,-87,-50,0,70,99,69,35,-62,-25,-13,95,126,27,73,27,-68,-105,-72,-47,41,85,114,122,-14,-105,-8,-113,40,18,44,77,-107,-55,-18,-40}, 159), com.pp.gossiphub.Guard.d(new byte[]{23,38,-42,-12,-112,-1,-71,72,117,31,63,-54,-104,-15,-42,86,123,30,63,-60,-2,-122,-70,84}, 68)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,57,31,-31,-53,-118,-115,108,75,105,-120,33,30,37,67,-124,-62,-25,-1,-97,56,59,60,93,-80,25,-72,-47,1,85,114,77,-14,-105,-41,-113,40,12}, 19), com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-65,-103,123,81,20,19,-10,-47,-17,-67,104,88,62,26,-87,-17,-78,-113,97,65}, 153))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{30,-31,-64,-93,-127,43,31,96,26,-93,-63,-82,-59,121,88,51,19,-25,-63,-84,-124,98,15,14,111}, 118)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,23,57,94,-87,-42,-13,-60,115,21,92,16,-87,-76,-83,-53,10,74,110,119,-25,-128,-5,-124,37,16,-31,0,89,-65,-35,-6,-60,122,31,117,23,-80,-117,-76,-43,21,81,118,87,46,5,26,59,-30,-58,-90,-126,65,68,35,2,-85}, 124), com.pp.gossiphub.Guard.d(new byte[]{-28,-72,-126,123,91,44,0,-85,-18,-84,-98,110,69,32,68,-85,-12,-111,-120,-112,112,88,27,26,-3,-40,-15}, 178))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{69,56,31,-6,-38,-14,-56,41,81,106,14,-25,-114,-93,-16,-54,41,11,98,79,-86,-118,-28,-57,44,27,97,70}, 45)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-44,-112,41,5,45,74,-76,-54,-17,-48,103,0,122,4,-92,-67,-95,-58,-63,126,27,110,-37,-6,-97,-51,-105,48,27,52,85,-83,-47,-10,-26,110,11,100,11,-84,-106,-88,-63,25,69,98,92,34,9,20,58,18,-8,-37,-87,-101,116,17}, 19), com.pp.gossiphub.Guard.d(new byte[]{5,1,-28,-62,-21,-87,102,69,42,19,-21,-51,-73,-101,33,8,107,59,17,-7,-36,-88,-104,117,30}, 79))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-36,-89,-122,97,67,117,65,-94,-40,-27,-121,108,7,32,9,-22,-61,-81,-121,113,76,94,39,13,-13,-46,-76,-115,112,86,53,30}, 180)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,68,0,89,-75,-35,-6,-60,122,31,96,23,-80,-118,-76,-44,13,81,118,81,-18,-117,-2,75,106,15,93,7,-96,-117,-92,-59,61,65,102,86,30,-69,-108,-69,-36,38,88,113,105,-11,-110,-20,82,113,22,88,14,-86,-95,-85,-52,57,72,96,103,-27,-126,-23}, 131), com.pp.gossiphub.Guard.d(new byte[]{-46,-40,-65,-101,52,124,52,23,-7,-52,-89,-116,96,11,9,6,-27,-54,-77,-117,109,87,59}, 152))));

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
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,50,93,123,118,-6,-97,-9,-105,48,11,52,85,-70,17,-80,-55,37,77,106,84,-22,-113,-35,-121,33,40,36,69,-70,1,-96,-7,-19,-67,92,125,91,-7,-98,-24,-106,51,25,51,84,-81,-48,-23,-23,109,10,115,-54,-23,-114,-9,-122,35,27,35,68,-71,-64,-104,-39,-99,58,36}, 96), com.pp.gossiphub.Guard.d(new byte[]{-11,-73,-101,52,117,59,9,-80,-119,-18,-87,105,93,35,10,-19,-121,-108,-128,119,70,54,65,-88,-51,-47,-78,-120,59,21,121,54,-8,-40,-8,-90,124,93,37,89}, 183))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-28,-107,50,13,50,87,-105,-49,-24,-43,108,12,77,9,-82,-113,-90,-62,9,67,100,89,-32,-71,-103,-67,-38,37,90,127,72,-9,-111,-43,-108,53,20,49,87,-120,-50,-21,-36,-85,74,111,116,-25,-128,-19,-124,36,47,33,70,80,62,122,51,8,-23,-48,-88,-41,94,84,38,17,-3,-61,-16,15,-88,-127,-84,-52,7,73,110,72,-26,-125,-6,-125,36,9,-32,63,88,-74,-36,-3,-59,121,30,66,22,-78,-71,-77,-44,41,-112,47,72,-98,12,-85,-52,40,72,97,89,-27,-126,-18,-126,39,30,95,120,122,-4,-99,-30,89,120,17,102,21,-78,-116,-78,-41,40,79,105,106,-20,-115,-43,73,104,1,89,5,-93,-94,-94,-57,50,-65,-106,-113,-109,116,78,121,87,-73,-8,-70,-102,62,96,62,31,-5,-121,-9}, 24),
                com.pp.gossiphub.Guard.d(new byte[]{37,-31,-62,-94,-113,96,79,45,72,-31,-55,-73,-60,98,65,53,9,9,-5,-99,-80,-110,121,92,54,4,-13,-107,-68,-100,126,85,53,29,-3,-115,46,107,-98,9,58,2,-11,-64,-80,-61,69,78,51,44,23,-19,-100,-109,-101,107,90,56,4,-75,-48,-78,-122,112,28,111,47,-23,-116,-126,-82,41,14,103,2,-32,-46,-86,-127,100,0,86,58,24,-14,-49,-77,-115,97,23,57,27,-76,-31,-67,-98,100,15,33,31,-84,-27,-91,-121,37,117,41,10,-16,-103}, 112)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-68,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,44,-125,34,71,-85,-1,-104,-30,-100,61,47,57,95,-102,-42,-13,-52,-77,-99,-15,16,-87,-113,-83,-54,52,74,111,69,-25,-128,-5,-124,37,37,33,70,71,62,-35,-6,-53,122,31,103,23,-80,-115,-76,-44,21,81,118,112,46,-51,-22,-3,106,14,73,7,-96,-105,-92,-60,3,65,102,119}, 210), com.pp.gossiphub.Guard.d(new byte[]{56,-26,-48,-70,-45,86,84,38,6,-19,-56,-20,-71,111,90,45,19,-90,-15,-85,-116,110}, 119))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{121,51,27,-4,-38,-13,-65,126,84,42,84,-83,-7,-91,-122,96,69,46,18,-32,-64,-29,-93,98,67,90,45,14,-68,-109,-101,-107,116,23,17,20,-7,-42,-95,-47,69,65,34,2,-17,-64,-81,-115,40,-59,-58,-57,-92,-19,-83,-63,76,112,89,52,18,-78,-80,-104,-120,103,12,117,36,-61,-110,-99,-72,95,14,12,8,-26,-61,-89,-56,113}, 56) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-84,-117,40,105,-86,7,102,39,-15,-54,-82,-123,32}, 140) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{66,35,-29,-45,-83,-128,103,1,9,27,68,-67}, 72) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-48,-108,52,63,49,86,-96,-50,-21,-46,107,12,92,8,-95,-104,-91,-62,10,66,103,72,31,-71,-80,-68,-35,5,-125,-8}, 23), com.pp.gossiphub.Guard.d(new byte[]{48,-13,-52,-95,-104,98,95,112,73}, 113)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-3,-101,60,6,56,81,-69,-43,-14,-51,114,23,87,15,-88,-107,108,-117,44,27,40,65,-109,31,100,-125,36,25,32,121,107,-3,-101,-42,-102,63,8,55,80,-86,-44,-12,-19,-79,-104,47,73,-86,12,-85,-52,40,72,97,89,-27,-126,-18,-126,39,30,95,120,122,-4,-99,-30,80,-110}, 30), com.pp.gossiphub.Guard.d(new byte[]{-124,-70,-120,116,95,62,90,-43,-41,-76,-99,47,20,18,17,-27,-39,-71,-117,45,4,122,74,-51,-51,-79,-113,102,65,99,45,-17,-52,-58,-9,-9}, 192)) +
                com.pp.gossiphub.Guard.d(new byte[]{-106,-122,101,14,115,34,-63,-112,-125,-90,93,12,61}, 215) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{125,92,121,58,123,-40,55,116,32,29,-1,-42,-15}, 93) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{28,113,49,5,-5,-46,-75,-49,71,105,118,75}, 22) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-32,-37,100,5,75,1,-90,-73,-34,-6,-15,123,28,70,-40,-9,-112,-25,-108,53,37,49,86,-119,-50,-21,-27,107,12,86,-56,-25,-128,-48,-124,37,18,33,71,126,-2,-101,-12}, 86), com.pp.gossiphub.Guard.d(new byte[]{27,25,-14,-37,-90,-122,49,113,44,13,-30,-39,-91,-98}, 87))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,1,50,87,-121,-49,-24,-21,108,13,67,9,-82,-72,102,-123,34,27,34,71,-82,-1,-103,-48,-100,61,16,57,94,-65,-42,-14,-7,115,20,121,-48,-17,-120,-12,-116,44,53,41,79,-128,-58,-29,-1,99,5,70}, 117), com.pp.gossiphub.Guard.d(new byte[]{103,58,21,-1,-43,-85,-50,98,89,63,74,-22,-60,-94,-121,107,72,58,76}, 52))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{27,39,-56,-14}, 73));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-104,-68,81,122,21,43}, 212));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,26,48,73,-79,-51,-22,-15,106,15,118,7,-96,-107,-92,-59,58,65,102,113,30,-70,-66,-69,-36,32}, 115), com.pp.gossiphub.Guard.d(new byte[]{-111,-103,117,89,33,23,-9,-43,-16,-87,107,76,56,30,-8,-52,-69}, 216))));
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
                com.pp.gossiphub.Guard.d(new byte[]{115,75,63,15,-24,-101,-105,-100,118,66}, 32), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,25,49,87,-126,-50,-21,-34,107,13,66,8,-95,-71,-91,-62,60,66,103,98,-33,-2,-101,-14,-101,61,62,56,81,-66,-43,-13,-14}, 116), com.pp.gossiphub.Guard.d(new byte[]{-13,-72,-100,115,69,112,34,-21,-61,-71}, 181)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,11,95,121,112,-4,-99,-24,-103,63,60,54,83,-117,-45,-12,-50,112,9,76,-51,-20,-115,-28,-119,47,32,38,67,-84,-61,-27,-32,-96,127,24,113,28,-67,-110,-71,-33,26,86,115,83,51,-46,-9,-55,111,9,82,12,-84,-83,-87,-50,28,70,98,99}, 98), com.pp.gossiphub.Guard.d(new byte[]{-112,-103,123,82,38,24,-2,-56,-18,-96,105,69,63,73,-57,-31,-128}, 214))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-116,-103,127,69,105,39,-55}, 205), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-111,-108,121,86,114,90,-80,-30,-85,-125,121}, 214), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,113,26,-66,-75,-73,-48,37,84,117,77,-15,-106,-30,-114,43,19,43,76,-128,8,-89,-64,43,68,100,105,-31,-122,-98,126,-97,28,47,-6,25,-66,-72,-74,-45,19,-109,50,87,-121,-49,-23,-22,108,13,100,9,-82,-72,-90,-61,59,-125,34,71,-107,-1,-103,-38,-100,61,18,57,94,-87,25,-75,-46,21,82,119,88,-17,-120,-1,-116,45,63,-23,8,-95,-77,-91,-62,51,66,103,94,-33,-2,-101,-12,-101,61,62,56,81,-111}, 157), com.pp.gossiphub.Guard.d(new byte[]{-3,-66,-114,124,64,45,16,-90,-24,-85,-121,103,1,-94,-33,-22,-67,-5,-70,-105,124,24,25,25,-31,-108,-125,-121,99,83,39,15,-2,-55,-81}, 173))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-44,-111,54,5,46,75,-92,-53,-20,-42,-88,71,96,77,-28,-123,-3,-127,38,5,94,122,123,59,-38,-1,-64,119,16,121,-44,-13,-108,-6,-112,41,17,45,74,-111,-54,-17,-42,103,0,117,-60,-29,-124,-46,64,-97,56,42,60,93,-92,-39,-2,-16,118,19,117,-45,-14,-105,-10,-113,41,42,44,77,-100,-55,-18,-61,102,2,67,-61,-30,-121,-22,-65,-40,35,92,125,74,-7,-98,-5,-106,50,51,51,84,-71,-48,-22,-54,-83,76,109,125,-23,-113,-64,-122,35,10,35,68,-98,-64,-103,-31,93,124,29,106,25,-66,-119,-74,-45,60,-109,50,87,-123,-49,-24,-35,108,13,110,9,-81,-96,102,-123,34,26,34,71,-78,-1,-103,-38,92,123,28,107,24,-79,-120,-75,-46,20,82,119,72,-17,-119,-54,-116,45,2,41,79,-118,-58,-29,-36,-93,66,103,117,31,-72,-126,-68,-35,50,89,127,112,54,-43,-14,-26,114,22,80,-49,-18,-117,-55,-117,45,36,40,65,-87,-59,-30,-35,98,7,85,63,89,-112,-36,-3,-27,121,30,104,22,-77,-103,-77,-43,22,80,105,113,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41,-102}, 20),
                com.pp.gossiphub.Guard.d(new byte[]{125,61,1,-31,-43,-84,-102,45,77,39,6,-87,-50,-94,-121,113,81,49,7,-14,-128,-103,-2,-102,105,82,62,28,-72,-43,-77,-103,123,68,124,81,-46,-38,-73,-51,109,11,58,5,-23,-55,-26,-118,118,3,35,2,-12,-10,-56,-68,-120,126,26,32,23,-30,-60,-11,-104,122,81,52,30,-4,-53,-19,-121,110,83,105,28,-24,-122,-80,-118,111,77,34,11,95,-46,-36,-87,-107,121,81,120,81,-74,-25,-95,-99,50,83,37,27,-6,-62,-94,-104,48}, 52)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,73,5,-94,-75,-94,-57,40,127,24,98,-36,-5,-100,-52,-104,49,9,53,82,-69,-46,-10,-15,111,8,101,-52,35,72,2,9,-12,-50,-27,-53,35,108,32,7,30,-6,-99,-13,-37,72,86,59,28,-13,-63,-3}, 136), com.pp.gossiphub.Guard.d(new byte[]{28,8,-27,-101,-108,-106,111,23,-76,-11,54,-109,-101,-97,99,91,47,3,-8,-117,-117,-100,124,72,102,46,-31,-38}, 94))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-21,109,11,70,10,-81,-121,-89,-64,59,68,101,67,-31,-122,-111,-66,-37,35,91,124,81,56,-41,-16,-32,116,21,122,17,-73,-94,-82,-53,19,75,108,87,-24,-127,-45,-123,35,46,34,71,-97,63,22,29,62,-9,-37,-70,-109,122,89,59,17,-22,-121,-27,-39}, 48), com.pp.gossiphub.Guard.d(new byte[]{81,94,62,27,-17,-50,-72,-53,75,77,37,14,-24,-123,-20,-93,64,77,33,60,21,-16,-45,-75,-97,96,13,99,95}, 18))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,69,-12,-107,-19,-111,54,14,46,75,-77,-53,-20,-57,-88,71,96,112,-28,-124,-55,-127,38,62,-98,-14,-36,-5,-100,-21,-104,49,8,53,82,-108,-46,-9,-56,111,9,74,12,-83,-126,-87,-49,10,70,99,92,35,-62,-25,-58,-97,56,2,60,93,-78}, 183), com.pp.gossiphub.Guard.d(new byte[]{-102,-126,98,64,33,14,-94,-19,-87,-68,-101,115,79,62,90,-46,-35,-82}, 200))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{50,119,59,23,-16,-60,-90,-128,106,12,28,11,-5,-58,-82,-120,98,3,99,77,-95,64,25,114,29,-69,-74,-70,-33,55,87,112,75,-12,-107,-6,81,112,9,101,13,-86,-108,-86,-49,29,71,97,104,-28,-123,-6,65,96,57,33,61,91,-102,-38,-1,-54,-73,-98,-121,-101,124,70,120}, 21), com.pp.gossiphub.Guard.d(new byte[]{-119,-121,117,12,108,41,-31,-51,-90,-110,108,74,36,66,-42,-63,-51,-80,-108,114,92,125,89,-73,-105,-105,-106,119,92,39,31,-28,-113,-116,-116,98,11,98,59,-25,-56,-78,-52}, 207))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-101,60,24,56,80,-111,-43,-14,-20,114,23,110,-49,-18,-117,-39,-117,45,36,40,65,-76,-59,-30,-36,98,6,95,63,88,-93,-36,-3,-54,-74,88,113,112,-11,-110,-5,-110,55,55,47,72,-91,-52,-19,-46,105,15,74,6,-93,-69,-93,-60,51,-128,95,120,104,-4,-99,-22,-103,63,48,54,83,-121,19,-78,-41,60,79,105,96,-20,-115,-27,-119,46,25,38,67,-84,3,-94,-57,38,127,25,90,28,-67,-84,-71,-34,41,86,115,70,-13,-107,-42,80,-33,-62,-84,-107,43,109,40,5,-30,-43,-27,4,-91,-102,-95,-58,-63,126,27,91,27,-68,-111,117,-105,48,51,52,85,-101,-47,-10,-16,-82,77,106,120,42,-55,-18,-58,102,3,123,3,-92,-116,-96,-7,-64,125,26,92,26,-65,-128,120,-106,51,49,51,85,-100,-48,-23,-63,109,10,117,10,-81,-119,103,-122,35,34,35,68,-122,-64,-103,-1,-99,58,4,-6,25,-66,-121,-74,-45,43,83,116,73,-16,-120,-55,-115,42,52,-22,9,-82,-78,-90,-61,52,67,101,96,-32,-71,-106,103}, 123),
                com.pp.gossiphub.Guard.d(new byte[]{15,3,-92,-63,-93,-113,32,111,91,47,15,-14,-55,-83,-117,55,87,51,0,-10,-64,-15,-77,99,75,44,30,-85,-18,-88,-100,102,9,23,1,-22,-52,-78,-108,-98,114,81,112,91,-24,-36,-85,-110,98,21,4,31,-13,-56,-16,-88,111,64,41,24,-86,-56,-67,-109,105,8,40,12,-27,-56,-82,-1,-43,61,125,63,90,-48,-4,-9,-35,53,112,54,4,-8,-45,-86,-50,68,104,107,2,-20,-38,-94,-36}, 70)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,59,79,104,82,-20,-115,-33,-119,47,42,38,67,-68,3,-94,-57,44,127,25,80,28,-67,-107,-71,-34,41,86,115,92,51,29,113,-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-32,-128,-39,33,93,122,86,-6,-97,-26,-105,48,50,52,85,-86,17,-80,-55,8,77,106,108,-22,-113,-23,-121,32,26}, 82), com.pp.gossiphub.Guard.d(new byte[]{51,-3,-53,-14,-77,113,65,110,66,-84,-19,-72,-116,123,79,102,33,-31,-43,-85,-126,101,63,119,25}, 117))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,49,72,96,107,-27,-126,-19,-126,39,30,95,120,77,-4,-100,-41,-103,62,40,-10,21,-78,-117,-78,-42,23,79,104,64,44,-53,-20,-59,104,0,75,5,-94,-116,-94,-57,62,127,24,72,28,-67,-68,-71,-34,61,-106,53,82,-128,18,-79,-42,63,78,107,83,-21,-116,-15,-120,32,43,37,66,-100,-62,-26,-21,-97,56,13,-4,-45,72,86,55,3,-65}, 75), com.pp.gossiphub.Guard.d(new byte[]{62,-31,-54,-72,-99,40,116,39,19,-31,-125,-128,-128,99,116,75,45,92,-67,-102,-117,-99,100,66,58,6,-10,-110,-7,-94,96,65,57,69}, 109))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{35,68,-108,-64,-104,-63,-99,59,60,58,95,-80,24,-74,-45,38,83,117,118,-16,-119,-29,-115,43,44,42,79,-70,7,-90,-61,40,67,100,95,-32,-71,-71,-67,-38,49,90,127,70,-9,-112,-19,84,115,20,68,16,-87,-98,-83,-54,53,74,111,88,39,-58,-29,-30,99,4,86,0,88,-103,29,-68,-35,34,89,127,112,-10,-109,-7,83,114,23,113,15,-87,-86,-84,-51,21,73,110,89,38,-59,-30,-49,98,6,77,63,88,-78,-36,-3,-60,121,30,66,22,-77,-78,-77,-44,59,-112,47,72,-67,-52,-19,-44,105,14,81,6,-94,-91,-93,-60,41,-128,93,94,105,60,-37,-4,-29,120,17,104,21,-78,-76,-78,-41,34,79,105,106,44,-53,-19,-50,-88,71,96,122,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-13,-104,48,49,-11,20,-75,-76,-79,-42,24,78,106,107,-21,-116,-7,72,103,0,64,4,-91,-114,-95,-58,-57,126,26,81,27,-68,-100,-72,-47,40,85,115,108,50,-47,-10,-60,110,11,115,11,-84,-103,-88,-64,1,-123,36,69,-83,-63,-25,-40,-98,59,24,59,93,-98,24,-73,-48,63,84,117,76,-15,-106,-1,-114,43,0,43,77,-114,-56,-31,-50,-65}, 195),
                com.pp.gossiphub.Guard.d(new byte[]{97,63,17,-1,-35,-91,-125,127,10,46,9,-22,-61,-27,-105,98,84,36,64,25,-9,-47,-71,-120,58,91,61,17,-7,-57,-79,-45,94,84,38,10,-30,-115,-114,-110,122,72,59,20,-90,-118,-28,-95,109,78,51,43,94,127,60,79,-38,107,93,36,2,-6,-58,-74,-46,120,94,111,95,-83,-40,-86,-102,41,73,41,31,-15,-51,-82,-121,59}, 50)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-96,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,21,127,24,91,28,-67,-112,121,-104,49,30,53,82,-84,-46,-9,-40}, 206), com.pp.gossiphub.Guard.d(new byte[]{80,80,51,4,-5,-35,-20,-72,107,95,45}, 18))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,14,61,90,-92,-38,-1,-64,119,17,88,20,-75,-83,-79,-41,4,78,107,92,43,-54,-17,-3,103,0,117,4,-92,-93,-95,-58,-41}, 128), com.pp.gossiphub.Guard.d(new byte[]{-23,-65,-118,108,88,36,16,-76,-32,-77,-121,117}, 187))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,19,62,90,-111,-37,-4,-42,120,17,122,21,-78,-118,-78,-41,46,79,104,93,-20,-116,-51,-119,46,23,-26,5,-94,-117,-94,-57,63,127,25,66,28,-67,-108}, 129), com.pp.gossiphub.Guard.d(new byte[]{110,42,19,-93,-42,-82,-64,-86,109,88}, 38))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{102,2,99,-51,34,6,12,62,11,-13,-33,-77,-38,94,87,36,5,-4,-60,-13,-70,112,66,45,1,-1,-116,-32,-54,70,88,34,8,-91,-12,-94,-116,100,76,24,126,-99,58,33,58,95,-90,-41,-16,-33,116,21,96,17,-73,-88,110,-115,42,60,42,78,-113,-57,-32,-53,100,4,69,1,-90,-81,30,-67,-38,8,90,127,82,-9,-112,-27,84,-61,-30,-15,16,-87,-100,-83,-53,0,74,111,127,-25,-127,-50,68,99,4,91,0,89,-84,-35,-5,-4,-70,89,126,113,-10,-109,-20,-109,52,29,48,72,-119,-51,-23,-49,-128}, 134) +
                com.pp.gossiphub.Guard.d(new byte[]{-33,-7,-43,-78,-101,58,95,-76,-41,-16,-53,116,21,126,17,-74,-99,110,-115,42,61,42,78,-119,-57,-32,-41,100,4,69,-63,39,76,71,51,31,-69,-5,-75,-108,48,22,-75,-46,9,82,119,78,-17,-120,-25,-116,44,43,41,78,-81,6,104,90,-93,66,103,65,31,-71,-80,-68,-35,42,89,126,93,-10,-109,-11,-109,52,15,48,73,-121,-51,-22,-61,-86,73,110,66,-26,-126,-61,-125,36,52,32,120,121,61,121,53,31,-21,-33,-82,-42,58,20,16,29,-8,-34,-68,-50,34,12,24,15,-5,-34,-94,-58,70,75,42,12,-95,-113,-97,-103,-104,113,72,122,-103,62,27,54,82,-109,-45,-12,-22,112,8,73,-51,-20,-115,-30,-119,46,24,38,66,-101,-61,-27,-26,-96,-34,-50,-83,-112,98,26,-71,-34,59,86,115,74,51,126,62,19,-28,-114,-101,-115,103,95,44,72,103,0,99,4,-91,-99,-95,-58,-41,126,24,120,-15}, 63) +
                com.pp.gossiphub.Guard.d(new byte[]{-99,59,18,-12,-39,63,100,51,7,-30,-42,-14,-78,127,70,32,74,-84,75,108,79,-24,-127,-7,-123,35,60,34,70,-121,63,-34,-5,-45,123,29,94,24,-79,-93,-75,-45,24,82,119,88,-17,-119,-58,76,107,12,70,8,-95,-120,-91,-62,61,66,103,105,31,-72,-107,-68,-36,23,89,126,104,54,29,-76,-43,61,81,119,104,-18,-117,-30,-117,44,1,-24,-42,54,21,116,83,-85,-127,32,121,88,-3,-102,-28,-102,63,10,55,81,-110,20,-77,-44,4,80,105,80,-19,-118,-13,-118,46,37,39,64,-102,-60,-27,-52,97,6,1,62,91,-84,27,-70,-33,29,87,112,69,-12,-108,-33,-111,54,14,46,75,-78,-53,-20,-39,-88,71,96,93,-28,-123,-4,-127,38,47,94,122,113,-5,-100,-12,88,119,16,64,20,-75,-126,-79,-42,61,78,106,107,-21,-116,-50,72,-84,-105,-11,-44,51,18,97,-128,-39,11,93,123,100,-6,-98,-33,-105,48,29,-12,19,-76,-94,112,-113,40,1,44,76,-127,-55,-18,-41,102,2,73,3,-92,-128,-96,-8,-7,125,26,107,-38,-7,-98,-62,-106,50,43,51,85,-106,-48,-23,-58,-83,-121,-2,-38,57,8,-89,-64,47,68,101,92,-31,-122,-109,-66,-38,27,91,124,81,57,61}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-11,-37,-66,-113,-23,-84,69,11,11,28,-4,-56,-26,-75,104,66,59,70,-96,127,24,71,28,-67,-124,-71,-34,61,86,115,70,-13,-107,-42,80,-89,78,107,84,-21,-116,-27,-120,32,39,37,66,-97,2,0,41,95,-47,-13,-4,27,-68,-128,-72,-47,36,85,115,116,59,17,-80,-55,27,77,106,85,-22,-113,-16,-121,33,40,36,69,-99,-63,-26,-15,-98,59,2,59,92,-87,-40,-16,-15,117,18,99,-46,-15,-106,-54,-114,43,28,43,77,-124,-56,-31,-57,101,2,125,2,-89,-112,31,-66,-37,58,91,125,126,-8,-111,-64,-107,51,52,-14,17,-74,-86,-82,-53,19,75,109,98,40,-57,-32,-29,100,5,69,1,-90,-128,-34,-6,-5,123,28,119,-40,-9,-112,-7,-108,53,12,49,86,-89,-50,-21,-46,107,12,101,8,-96,-95,101,-124,37,49,-31,0,89,-90,-35,-6,-59,122,31,104,23,-79,-72,-76,-43,63,-111,48,73,-101,-51,-22,-37,106,15,100,7,-95,-94,101}, 51),
                com.pp.gossiphub.Guard.d(new byte[]{25,105,70,-47,-59,-77,-62,38,108,94,43,19,-1,-45,-6,-66,119,68,37,28,-28,-109,-102,-112,98,77,33,31,-84,-128,-22,-90,120,66,40,69,-44,-62,-84,-124,108,56,30,41,19,-69,-55,-79,-105,96,22,33,28,-10,-110,-66,-122,106,92,33,13,-14,-124,-61}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{121,68,-87,-25,-73,-125,107,4,33,23,-29,-62,-45,-69,-35,49,5,122,94,-53,-50,-72,-106,52,114,62,29,-73,-113,-29,-45,44,91,35,10,-29,-121,-125,-117,97,81,37,24,-96,-80,-98,-98,-109,114,84,42,88,-72,-106,-122,-111,97,68,52,80,-52,-63,-92,-126,43,5,105,47,-30,-53,-74,-60,46,28,97,33,15,-18,-47,-91,-37,117,75,120,59,-7,-42,-65,-45,68,80,60,26,-21,-125,-58}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{-72,-124,-23,-49,84,67,55,18,-26,-126,-126,-113,-106,112,26,124,25,-11,-42,-85,-125,101,21,49,5,-9,-61,-87,-49,109,88,63,31,-27,-60,-83,-107,38,74,54,7,-25,-45,-32,-81,-97,100,83,46,14,-71,-112,-78,-40,114,26,115,89,-96,-128,-1,-34,61,3,24,15,-5,-34,-94,-49,37,2,99,0,-18,-49,-52,-86,-114,60,89,53,24,-22,-45,-10,-106,123,90,60,81,-12,-35,-95,-99,127,11,62,6,-88,-116,-13,-43,52,2,72}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-106,-9,-94,116,68,115,85,-48,-7,-17,-81,120,88,36,74,-39,-60,-90,-97,34,4,107,22,-12,-46,-47,-83,-35,123,73,63,28,-10,-105,-105,-68,52,124,28,88,-80,-37,-95,-51,111,89,43,15,-4,-121,-32,-59,119,70,48,23,-27,-65,-35,-88,-113,111,85,52,29,-27,-106,-70,-122,119,87,35,3,-81,-49,-72,-104,100,71,40,28,-18,-59,-92,-120,111,91,96}, 153)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{105,44,89,-56,69,71,38,15}, 139));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,37,91,125,114,-8,-111,-8}, 94), com.pp.gossiphub.Guard.d(new byte[]{-23,-81,-78,-101}, 161)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,36,50,86,-105,-49,-24,-61,108,13,114}, 117), com.pp.gossiphub.Guard.d(new byte[]{1,4,-23,-58,-79}, 70)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-74,-51,-21,-20,106,15,87,7,-96,-102,-92,-59,0,65,102,103}, 208), com.pp.gossiphub.Guard.d(new byte[]{-109,-70,-118,105,85,53,29,-22}, 192)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{72,39}, 42).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{69,51,18,-34,-52,-34,-80,-102}, 36), com.pp.gossiphub.Guard.d(new byte[]{74,32}, 47)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-62,-67,-100,119,85,127,75,-84,-42,-17,-115,-102,49}, 170) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{119,51,23,-13}, 59), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-95,-69,-109,116,82,4,14,-4,-44,-78,-111,103,85,62}, 192), com.pp.gossiphub.Guard.d(new byte[]{30,-31,-64,-93,-127,43,31,96,26,-93,-63,-82,-59,75,68,38,5,-18,-55,-84,-116,100,89,10,106}, 118));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-115,110,95,42,12,-56,-44,-70,-128}, 190))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{25,-28,-37,-66,-98,54,4,101,29,-90,-54,-93,-54,70,79,35,2,-21,-14,-47,-77,-103,98,15,109}, 113);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{116,79,46,9,-21,-115,-7,-38,96,29,63,20,-65}, 28) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-12,-38,-78,-104,123,73,59,20,-72,-10,-78,-104,125,93}, 160), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{48,19,-14,-40,-86,-118,82,75,42,7,-20,-37}, 83), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{83,60,1,-30,-39,-65,-122,108,94,41,5,-5}, 52), com.pp.gossiphub.Guard.d(new byte[]{23,0,-3,-34,-91,-101,42,97,41,21,-28,-54,-74}, 80), com.pp.gossiphub.Guard.d(new byte[]{-44,-71,-104,58,94,55,3,-9,-54,-87,-116,97,78,57,71,-17,-56,-75,-106,109,83,42,0,-14,-3,-47,-81}, 183),
                    com.pp.gossiphub.Guard.d(new byte[]{79,94,40,15,-3,-105,-107,-102,125,93,114,51,-1,-64,-67,-103,44,-55,-54,-53,-88,-30,-88,-128,118,68,59,65,98,31,28,-3,-65,116,83,55,11,-73,84,85,86,51,117,52,29,-4,-114,47,108,-87,10,5,13,-15,-61,-87,-60,-31,-94,-29,64,62,-41,-99,-99,-114,110,86,120,39,-6,-44,-83}, 28), com.pp.gossiphub.Guard.d(new byte[]{-3,-127,-94,88}, 175), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{45,4,123,62,-4,-37,-9,-60,37,6,101}, 29)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-75,-119,102,79,38,22,-23,-55,-53}, 199), com.pp.gossiphub.Guard.d(new byte[]{-58,-36,-79,-102,117,91,110,37,-27,-33}, 148), com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-128,126,83,36,11,-7,-126,-93,-125,125}, 118),
                    com.pp.gossiphub.Guard.d(new byte[]{46,-29,-62,-92,-102,40,-59,-58,-57,-92,-15,-83,-126,107,122,74,46,92,121,58,123,-40,68,66,52,19,-10,-110,-109,-119,127,79,62,31,-85,72,73,74,39,103,48,16,-20,-113,-121,-119,-115,123}, 109), com.pp.gossiphub.Guard.d(new byte[]{-35,-31,-126,-72}, 143), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{98,70,-80,-21,-85,-114,44,25,122,91,-66}, 82)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{30,-12,-38,-75,-118,123,69,35,28,-25,-42,-96}, 125), com.pp.gossiphub.Guard.d(new byte[]{-59,-51,-91,-116,113,1,3,45,11,-12,-49,-66,-120}, 134), com.pp.gossiphub.Guard.d(new byte[]{-79,-98,125,1,28,12,-11,-20,-85,-124,97,73,33,75,-57,-53,-93,-114,115,92,76,40,21,-24,-33,-85}, 210),
                    com.pp.gossiphub.Guard.d(new byte[]{-40,-51,-93,-103,53,119,60,27,-1,-61,-17,12,-115,-114,107,44,-4,-51,-85,-58,73,75,32,9,-95,66,63,124,-35,94,84,53,10,-20,-105,52,117,-74,19,30,20,-26,-54,-94,-51,78,82,58,8,-5,-44}, 153), com.pp.gossiphub.Guard.d(new byte[]{1,61,-34,-28}, 83), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{80,72,-66,-7,-71,-104,58,11,104,69,-96}, 96)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{51,29,-9,-35,-72,-124,103,64,38,2,-12}, 80), com.pp.gossiphub.Guard.d(new byte[]{62,-18,-62,-86,-115,119,23,27,28,-6,-42,-96,-47,68,86,45,2,-29,-59}, 125), com.pp.gossiphub.Guard.d(new byte[]{8,-27,-60,-26,-118,127,86,48,6,-16,-40,-76,-66,-103,51,95,41,3,-23,-52,-72,-101,124,90,54,0}, 107),
                    com.pp.gossiphub.Guard.d(new byte[]{-4,-87,-113,117,25,27,24,-1,-37,-89,-45,-16,-79,-14,79,-55,-56,-95,-104,42,-53,-56,-59,-90,-10,-79,-111,101,68,96,-67,-2,63,-100,-105,-97,111,93,59,86,-41,-51,-93,-109,98,67}, 189), com.pp.gossiphub.Guard.d(new byte[]{-107,-87,74,112}, 199), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{39,1,117,48,-10,-47,-15,-62,63,28,123}, 23)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-21,-45,-73,-110,118,91}, 155), com.pp.gossiphub.Guard.d(new byte[]{105,49,25,-74,-1,-75,-98}, 57), com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,61,5,-27,-124,-93,-119,106}, 209),
                    com.pp.gossiphub.Guard.d(new byte[]{2,23,-11,-49,-97,-99,-110,117,85,41,89,122,55,116,-43,86,92,61,2,-28,-54,-68,-98,44,-55,-54,-53,-88,-12,-78,-124,99,70,98,35,-7,-17,-33,-82,-113,59,-40,-39,-38,-73,-9,-96,-128,124,31,5,17,-1}, 67), com.pp.gossiphub.Guard.d(new byte[]{112,14,47,43}, 34), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-117,-29,-39,92,82,53,85,-90,-125,-32,-57}, 187)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{15,-8,-56,-81,-120,104,65,43,20,-20}, 107), com.pp.gossiphub.Guard.d(new byte[]{22,3,-15,-56,-95,-125,44,111,37,30,-26}, 82), com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-88,-113,96,73,101,14,-5,-55,-96,-119,107,64,44,21,-17}, 83),
                    com.pp.gossiphub.Guard.d(new byte[]{39,-20,-53,-81,-109,-33,-4,-67,-2,91,-35,-36,-75,-124,54,-41,-44,-47,-78,-30,-92,-114,99,68,34,10,-86,75,72,69,38,118,48,2,-27,-60,-32,-99,-121,109,93,40,9,-71,90,87,84,53,117,38,6,-2,-99,-101,-113,125}, 100), com.pp.gossiphub.Guard.d(new byte[]{-15,-115,-82,84}, 163), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{13,101,91,-34,-36,-69,-41,36,5,102,69}, 61)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-4,-53,-65,-115,111,73,41,0}, 139), com.pp.gossiphub.Guard.d(new byte[]{-51,-40,-82,-110,126,90,56,23,-88,-3,-79,-100,122,13,31,31,-21,-57,-84}, 154), com.pp.gossiphub.Guard.d(new byte[]{33,14,-19,-79,-33,-77,-104,53,91,32,21,-71,-63,-71,-121}, 66),
                    com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-114,104,86,100,-127,2,3,-32,-104,-101,112,79,123,-104,25,26,-9,-77,123,81,33,21,-24,-112,45,110,-81,12,28,11,-1,-51,-25,-92,124,84,34,17,-14,-128,93,94,95,60,122,47,13,-9,-102,-126,-108,100}, 169), com.pp.gossiphub.Guard.d(new byte[]{-62,-32,-127,-71}, 144), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-6,-48,40,99,35,6,-92,-111,-14,-45,54}, 202)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-35,-81,-99,97,67,56,17,-6}, 190), com.pp.gossiphub.Guard.d(new byte[]{56,-24,-40,-94,-114,54,116,61,30}, 123), com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,100,67,44,5,81,-3,-49,-67,-127,99,23,57,30,-5}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{-116,-127,100,66,56,74,107,40,101,-58,68,73,46,13,-95,-30,-48,-79,-114,104,27,-72,-7,58,-105,-111,-112,121,64,114,-109,16,13,-18,-66,120,74,45,12,-88,-27,-65,-107,101,80,49,65,98,31,28,-3,-67,110,78,54,85,-61,-41,-91}, 207), com.pp.gossiphub.Guard.d(new byte[]{3,63,-64,-6}, 81), 22, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{23,127,69,-64,-58,-95,-63,50,47,12,107}, 39)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-15,-34,-88,-98,125,80,55,24,-15,-64,-4,-106,127,92,61,4,-4,-61,-85,-101,106,72,52}, 32);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-59,-71,-106,127,86,38,25,-7,-37}, 183).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-117,119,84,61,16,-32,-99,-70,-104,100}, 125);
        if (com.pp.gossiphub.Guard.d(new byte[]{-34,-76,-102,117,74,59,5,-29,-36,-89,-106,96}, 189).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-109,-127,-122,89,92,49,18,-12,-34,-10,-76,126,84,59,0,-47,-61,-91,-122,125,72,62}, 69);
        if (com.pp.gossiphub.Guard.d(new byte[]{6,-10,-38,-78,-107,111,114,87,51,25,-23}, 101).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-8,-43,-76,-42,122,79,38,0,-10,-64,-88,-124,110,73,99,15,-7,-45,-71,-100,104,75,44,10,-26,-48}, 155);
        if (com.pp.gossiphub.Guard.d(new byte[]{71,63,27,-2,-46,-65}, 55).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{114,95,34,64,-3,-59,-91,-60,99,73,42}, 17);
        if (com.pp.gossiphub.Guard.d(new byte[]{-54,-65,-115,108,69,39,12,-24,-47,-85}, 174).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{72,37,4,-90,-64,-89,-120,97,13,38,19,-31,-8,-47,-77,-104,116,77,55}, 43);
        if (com.pp.gossiphub.Guard.d(new byte[]{10,-3,-51,-65,-111,119,91,50}, 125).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-56,-90,-125,40,68,61,14,-84,-42,-84,-84}, 45);
        if (com.pp.gossiphub.Guard.d(new byte[]{38,22,-30,-40,-72,-127,-106,115}, 69).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-110,117,94,55,95,-13,-35,-81,-105,117,5,43,0,-27}, 121);
        if (com.pp.gossiphub.Guard.d(new byte[]{67,44,17,-14,-55,-49,-74,-100,110,89,53,11}, 36).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{57,22,-11,-103,-69,-112,102,84,55,22,-15,-62,-85,-98,34,76,37,26,-5,-50,-74,-115,101,81,32,14,-14}, 90);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{85,62,3,-4,-57,-67,-124,106,88,43,7,-11}, 50).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-32,-34,-77,-124,107,89,36,2,-2}, 146).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{-44,-66,-108,123,64,49,3,-27,-58,-67,-120,126}, 183).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{-81,-103,115,89,60,8,-21,-52,-86,-122,112}, 204).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{18,-24,-50,-43,-65,-112}, 98).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{-18,-37,-87,-128,105,75,32,12,-11,-49}, 138).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{-15,-60,-78,-122,106,78,44,59}, 134).equals(k)) return 6;
        if (com.pp.gossiphub.Guard.d(new byte[]{-9,-63,-77,-117,105,78,39,0}, 148).equals(k)) return 7;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-15,-45}, 152))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-86,-122}, 195), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-61,-85,-123,97,78,36,4}, 166), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{117,95}, 28), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-25,-37,-91,-100,106}, 147), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-80,-66,-99,118,93,60,31,-58,-42,-74,-101,112}, 192), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-96,-114,109,70,45,12,-17}, 208), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{70,33,17,-26,-40,-92,-125,107}, 53), com.pp.gossiphub.Guard.d(new byte[]{-26,-91,-115,40,101,41,10,-9,-41,-30,3,-128,-67,30,28,9,-17,-43,-7,-88,123,87,44}, 171)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-113,110,89,58,55,-22,-55,-95,-127}, 174), com.pp.gossiphub.Guard.d(new byte[]{51,-49,-48,-22}, 97)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{74,36,23,-9,-3,-76,-112,-101,127,73,57,31}, 38), com.pp.gossiphub.Guard.d(new byte[]{-115,-21,-37,94,92,59,87,-92,-123,-26,-59}, 189)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{-59,-82,-120,90,82,38,16,-14,-55,-48,-80,-94,127,84,62,28}, 168), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-31,-62,-90,-115,100,66,44}, 145));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-40,-20,-91,108,75,51}, 188), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{87,101,46,-14,-53,-70}, 51), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-77,-59,37,107,38,1,-11}, 215), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{85,99,95,-47,-49,-88,-97}, 49), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-22,-52,-94,-122,93,84,51,59}, 134), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-63,-91,-115,111,118,42,3,-14}, 173), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-126,-24,-41,98}, 167), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-79,-117,99,68,34,43,-6,-39,-71,-110,99,86,48,77,-18,-50,-93,-66,-110}, 208);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-77,-104,117,90,62}, 90), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{124,95,56,37,-2,-39,-70,-109,74,88,58,17,-12,-34,-68,-117,126,115,33,25,-26,-58}, 29), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-28,-57,-73,-117,119,69}, 133), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-18,-46,-71,-127,117,67,54,59,-30,-42}, 139), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,50,127,24,72,28,-67,-101}, 66), com.pp.gossiphub.Guard.d(new byte[]{91,89,54,31,-10,-42}, 23));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,42,87,112,75,-12,-107,-43,-111,54,4,46,75,-109,-53,-20,-41,104,1,65,5,-94,-115}, 90), com.pp.gossiphub.Guard.d(new byte[]{93,89,41,11,-7,-59,-90,-113}, 17));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-1,17,-127}, 68) + d + com.pp.gossiphub.Guard.d(new byte[]{97,-128,-39,56,93,122,68,-6,-97,-16,87,118,19,120,19,-76,-113,-80,-55,27,77,106,84}, 65), com.pp.gossiphub.Guard.d(new byte[]{-62,-93,-51,93}, 32) + d + com.pp.gossiphub.Guard.d(new byte[]{2,-91}, 102) + h + com.pp.gossiphub.Guard.d(new byte[]{47,70,-23,-63,-91,-106}, 71));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-82,-62,80}, 19) + h + com.pp.gossiphub.Guard.d(new byte[]{-111,48,73,-106,-51,-22,-61,106,14,69,7,-96,-70,-92,-59,60,-127,32,121,82,-3,-102,-27,-102,63,45,55,80,-86}, 177), com.pp.gossiphub.Guard.d(new byte[]{80,77,99,47}, 178) + h + com.pp.gossiphub.Guard.d(new byte[]{88,111,2,-24,-54,-65}, 48));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,66,22,-78,-77,-77,-44,57,80,105,80,34,-52,-19,-17,105,15,74,6,-93,-117,-93,-60,63,64,25,75,29,-69,-74,-70,-33,7,87,112,74,-12,-107,-1,81,112,9,102,13,-85,-84,-86,-49,15}, 153), com.pp.gossiphub.Guard.d(new byte[]{87,87,35,86,-44,-41,-89,-101,103,85}, 25));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,89,-22,-113,-10,-121,32,34,36,69,-87,-63,-26,-64,-98,59,2,59,92,-98,-40,-15,-40,-75,-100,51,84,-65,-48,-24,-23,109,11,84,10,-81,-106,-89,-64,35,-124,35,68,-73,-64,-104,-39,-99,58,12,-6,25,-66,-97,-74,-46,19,83,116,118,57}, 173), com.pp.gossiphub.Guard.d(new byte[]{17,21,-3,-33,-83,-111,122,83,117,92,-35,-41,-89,-107,125,14,8,20,-5,-61,-69,-115,116,15}, 93));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-31,-64,-29,-81,76,109,31,39,4,-27,-62,-10,-39,112,95,108,24,-7,-109,-77}, 133), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-16,-57}, 208) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{69,100,5,100,1,-90,-96,-34,-5,-44,-69}, 101) + h + com.pp.gossiphub.Guard.d(new byte[]{112,-113,40,53,44,77,-94,-55,-17,-22,102,3,91,3,-92,-97,96,-65,-40,49,92,125,68,-7,-98,-62,-106,51,11}, 80), d + com.pp.gossiphub.Guard.d(new byte[]{-3,-104}, 153) + h + com.pp.gossiphub.Guard.d(new byte[]{24,-81,-62,-88,-118,127}, 112))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-10,21,-78,-85,-78,-41,56,79,105,96,-20,-115,-43,-119,46,25,-26,5,-94,-113,-94,-57,62,127,24,72,28,-67,-123}, 214), h + com.pp.gossiphub.Guard.d(new byte[]{-45,-6,-107,125,81,34}, 187))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        guestPreviewMode = false;
        lastCatalogRenderSig = "";
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-60,-89,-128,93,68,45,62,23,-15}, 165))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-73,-106,119,108,39,24,-12}, 214))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{0,-29,-4,-31,-77,-99,118,95}, 97))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{35,2,-29,-64,-41,-71,-93,111,85,50,29,-7}, 66))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{87,54,23,-52,-64,-76,-106,125,75,62,4,-44,-34,-90,-125,98,72}, 54))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-73,-84,102,94,59,10,-32,-14,-87,-109,122}, 150))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{119,86,55,44,-11,-48,-67,-118,81,65,37,8,-17,-57,-69,-126,117,122,46,16,-19,-49}, 22))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{23,-10,-41,-116,-109,125,92,32,25,-46,-34,-82,-103,108,92}, 118))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{86,53,22,-53,-64,-73,-112,124}, 55))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-34,-72,-109,106,64,62,9,-44,-63,-84,-111}, 178))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-62,-74,-128,120,86,38,11,-23,-13,-86,-98}, 180))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{52,-36,-20,-120,-77,71,102}, 122).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{38,-50,-5,-127,-72,84,108,8,33,-53}, 112).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-127,-76,83,112,8,44,-59,-25}, 210).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,1,56,80,-111,-43,-14,-59,114,23,120,-49,-18,-117,-2,-117,44,60,40,65,-89,10,-92,-59,13,65,102,74,30,-70,-79,-69,-36,33,88,113,92,-11,-110,-19,-110,54,47,47,72,-77,-52,-19,-38,105,15,74,6,-93,-123}, 123), com.pp.gossiphub.Guard.d(new byte[]{115,90,45,14,-11,-44,-76,-39,116,88,53,30,-15,-41,-14,-98,98,15,43,21,-4,-62,-72,-116,108}, 32)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{85,52,23,-5,-41,-75,-81,104,79,32,9,-8}, 54), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-77,-64,-103,-32,-99,58,60,58,95,-96,-41,-15,-14,116,21,122,17,-73,-94,-82,-53,52,-117,42,79,-114,-57,-32,-49,100,5,99,1,-89,-104,-34,-5,-29,-69,90,127,65,-9,-111,-54,-108,52,53,49,86,-108,-50,-22,-21,-79,-118,41,78,-120,-58,-29,-29,-93,66,103,119,31,-71,-70,-68,-35,52,-103,56,81,-103,-43,-14,-27,114,23,120,-49,-18,-117,-2,-117,44,60,40,65,-89}, 195), com.pp.gossiphub.Guard.d(new byte[]{103,35,10,-19,-55,-75,-128,36,86,50,5,-31,-21,-37,-71,-58,59,78,49,17,-28,-106,-78,-107,126,87,113,25,-4,-114,-95,-125,104,65,44,12}, 43))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,83,20,-75,-104,-79,-42,46,78,106,107,-21,-116,-42,72,103,0,86,-60,-29,-124,-44,-128,-40,19,93,122,84,-6,-97,-26,-105,48,42,52,85,-84,-47,-10,-35,110,11,91,-53,-22,-113,-46,-121,33,34,36,69,-105,1,-96,-7,-57,125,26,65,26,-66,-75,-73,-48,14,84,116,117,63,30,97}, 151), com.pp.gossiphub.Guard.d(new byte[]{-13,-89,-117,110,71,34,4,-18,-120,-78,-106,97,69,55,7,-14,-128,-103,-2,-98,125,79,59,21,-9,-48,-8,-37,58}, 176)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-24,-62,-74,-124,115,107,97,43,25,-23,-55,-80,-105,121,105,54,27,-9,-41}, 132), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{66,44,24,-18,-39,-67,-73,113,67,55,23,-22,-51,-81,-65,-111,127,80,57}, 46), com.pp.gossiphub.Guard.d(new byte[]{-29,-33,32}, 210));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{64,37,5,-43,-37,-83,-106,115,76,54,6,-26,-2,-74,-70,-116,110,85,52,20,-58,-37,-72,-110,112}, 45), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{81,61,15,-1,-54,-84,-88,116,64,61,31,-10,-18,-71,-117}, 61), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-79,-118,114,87,53,24,-4,-24,-93,-121,120}, 191), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{1,-9,-35,-75,-114,125,72,19,5,-27,-35,-83,-108}, 115), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{59,2,-49,-55,-95,-97,111,78,21,28,-8,-61,-89,-111,97}, 82), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{124,81,38,0,-7,-55,-91,-117,103,75,34,57,-24,-53,-89,-121}, 17), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-47,-70,-109,119,76,50,24,-12,-38,-80,-105,78,93,42,29,-2,-51,-84,-113}, 188), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-20,-56,-90,-125,103,119,51,3,-23,-63,-92,-112,96,77}, 141), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{78,42,0,-27,-59,-107,-99,109,75,35,2,-10,-62,-81}, 47), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,57,64,25,96,29,-70,-117,-70,-34,21,87,112,88,-12,-107,-20,-111,54,31,-18,13,-86,-127,-86,-49,54,71,96,118,-28,-124,-35,-127,38,33,-98,61,90,-76,-38,-1,-58,119,17,74,20,-75,-102,-79,-42,48}, 67), com.pp.gossiphub.Guard.d(new byte[]{-9,-81,-127,-99,114,88,124,15,-11,-103,-86,-110,119,86,60,83,-31,-44,-94,-103,107,95}, 162))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{116,83,60,21,-4}, 19));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-128,106,68,36,0,25,-4,-47,-66,-119}, 165), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{94,46,13,-61,-50,-86,-99,121,67,51}, 63));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,67,19,-75,-74,-80,-55,32,-115,44,77,-103,9,-88,-63,52,69,98,93,-30,-121,-57,-65,-40,37,92,124,125,-7,-98,-1,-106,50,57,51,84,-87,16,-81,-56,11,76,109,64,-23,-114,-26,-122,34,35,35,68,-98,0,-33,-8,-59,124,29,116,25,-65,-70,-74,-45,62,83,116,89,-16,-120,-61,-115,42,3,-21}, 150), com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-109,103,73,43,4,-94,-121,-32,-77,-105,126,89,53,9,-4,-104,-92,-113,123,87,54,22,-80}, 169))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,32,87,112,74,-12,-107,-53,-111,55,34,46,75,-103,11,-86,-49,36,71,97,104,-28,-123,-19,-127,38,47,94,122,113,-5,-100,-4,88,119,16,108,20,-76,-83,-79,-41,8,78,107,119,-21,-115,-50}, 90), com.pp.gossiphub.Guard.d(new byte[]{-26,-83,-99,113,17,54,14,-25,-63,-87,-113}, 181))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-33,-72,-123,102,93,35,26,-16,-62,-83,-127,127}, 184).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{4,-6,-41,-72,-105,101,88,38,26}, 118).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-4,-42,-68,-109,104,89,43,13,-2,-59,-80,-122}, 159).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-50,-66,-110,122,93,39,10,-17,-53,-95,-111}, 173).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{86,44,10,-23,-61,-84}, 38).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-53,-71,-112,121,91,48,28,-27,-33}, 154).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{16,-25,-45,-95,-117,109,77,36}, 103).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{50,2,-18,-44,-76,-115,98,71}, 81).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,4,53,82,-83,-46,-9,-9,111,8,97,12,-84,-89,-87,-50,55,70,98,99,-29,-124,-15,-128,-39,33,-99,62,123,-72,25,-72,-47,60,85,115,126,-14,-105,-30,-113,41,42,-20,11,-84,-103,-88,-64,1,69,98,66,-30,-121,-1}, 120), com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-4,-113,-67,73,99,121,-102,23,20,-11,-90,86,115,21,41,-81,-6,-126,-52,91,102,8,49}, 128))));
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
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{0,34,-62,-122,-104,-90,71,115}, 78) : com.pp.gossiphub.Guard.d(new byte[]{-49,-13,-108,-82}, 157));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-15,-102,62,53,55,80,-89,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,33,-110,-25}, 29), com.pp.gossiphub.Guard.d(new byte[]{-122,-83,-111,112,28}, 192)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{3,109,65,96,56,13}, 35) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,3,68,101,72,-31,-122,-98,-66,-38,27,91,124,102,34,23}, 71), com.pp.gossiphub.Guard.d(new byte[]{103,33,20,-18,-38,-88,-120,49,10}, 50)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-126,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-18,122,30,85,23,-80,-86,-76,-43,45,81,118,66,46,13,-82,-21,40,-119,-24}, 201), com.pp.gossiphub.Guard.d(new byte[]{55,-10,-64,-70,-124,116,16,111,-116,13,14,-21,-54}, 118)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,106,23,-80,-96,-76,-43,51,-111,-16,13,-114,-113,108,75,106,15,120,7,-96,-102,-92,-59,35,65,102,96,30,-69,-110,123,-102,63,18,55,81,-104,-44,-11,-62,113,23,80,14,-86,-89,-85,-52,21,72,97,78}, 154), com.pp.gossiphub.Guard.d(new byte[]{53,-9,-44,-67,-112,112,19,114,-109,16,13,-18,-51,94,78,46,12,-19,-54,-26,-73,97,82,55,8,-14,-6,-38}, 121)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,60,77,106,85,-22,-113,-49,-121,32,29,36,68,-123,-63,-26,-9,-98,58,49,59,92,-95,2,119}, 80), com.pp.gossiphub.Guard.d(new byte[]{0,2,-23,-52,-90,-108,99,31,100}, 76)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{70,-91,70,67,64,33,0}, 102) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,44,41,78,-81,-58,-29,-42,99,4,84,0,89,-65,29,124,-103,26,27,-8,-41}, 108), com.pp.gossiphub.Guard.d(new byte[]{15,40,16,-8,-40,-5,-38,-5,-72,-11,86,-75}, 64)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-44,101,2,86,2,-89,-127,31,126,-97,28,25,-6,-39,-8,-111,-4,-107,51,62,50,87,-94,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,44,-125,34,71,-90,-1,-103,-38,-100,61,44,57,95,-106,-42,-13,-36}, 40), com.pp.gossiphub.Guard.d(new byte[]{2,2,-17,-64,-81,-115,40,7,-92,-27,38,-125,-30,-73,105,122,73,125,44,-9,-37,-73,-117}, 78)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-14,115,20,123,16,-87,-113,-83,-53,12,74,111,119,39,-60,-59,-34}, 54), com.pp.gossiphub.Guard.d(new byte[]{-20,-88,-109,119,65,49,83,112,49,106}, 185)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,108,5,-93,-82,-94,-57,50,127,25,90,-36,-7,-70,-29}, 136), com.pp.gossiphub.Guard.d(new byte[]{-45,-33,-88,-110,120,82,121,-102,23,12}, 159)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,126,-22,-113,-9,-121,32,13,36,68,-125,-63,-26,-9,94,127,60,97}, 173), com.pp.gossiphub.Guard.d(new byte[]{111,57,18,-86,-25,-89,-112,38,-57,-60,-39}, 45)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,8,35,68,-66,-64,-103,-26,-99,59,54,58,95,-68,-41,-16,-53,116,21,98,17,-74,-112,-82,-53,40,-117,40,105,-78}, 102), com.pp.gossiphub.Guard.d(new byte[]{6,4,-12,-2,-41,-79,-113,59,-40,-39,-62}, 66)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{40,2,-15,-43,-97,-72,-97,112,89,4,19,-3}, 68), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-77,-85,-95,122,93,54,31,-58,-47,-77}, 130), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{57,-46,-17,-122,-81,35,113,21,33,45,-54}, 104))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{47,-61,-14,-108,-1,-85,78,121,31}, 99));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-33,-33,-91,-101,109,7,110}, 140) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-82,-42,89,93,49,0,-16,-62,-74,-50,37}, 184) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,93,26,-65,-110,-73,-48,61,84,117,76,-15,-106,-1,78,109,10,77,10,-81,-128,-89,-64,55,68,101,119,33,-64,-103,-53,-99,58,11,58,95,-90,23,-74,-45,3,83,117,118,-16,-119,-32,-115,42,19,42,79,-90,-57,-31,-25,100,5,123,-63,40}, 157) + libCount + com.pp.gossiphub.Guard.d(new byte[]{116,92,121,58,77,-40,-9,-112,-1,-108,52,63,49,86,-67,-50,-22,-21,-85,74,111,68,-25,-128,-5,68,99,4,121,0,88,-103,-35,-6,-28,122,31,103,23,-80,-73,-76,-43,42,-111,48,73,-104,-51,-21,-22,106,15,122,7,-95,-92,-92,-59,42}, 93),
                         com.pp.gossiphub.Guard.d(new byte[]{105,21,54,-42,-5,-100,-77,81,20,20,51,-36,-11,-100,-50,37}, 60) + libCount + com.pp.gossiphub.Guard.d(new byte[]{63,21,-74,-13,48,-111,-124,-82,94,13,0,42,-33,-25,-117,-81,38,106,22,67,-63,-32,-110,-101}, 22))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,94,-27,-126,-17,66,97,6,40,62,90,-101,-37,-4,-41,120,17,110,-43,-12,-107,-63,81,112,9,100,13,-85,-90,-86,-49,58,71,97,104,-28,-123,-19,-127,38,33,94,123,84,-5,-100,-31,-104,49,24,53,83,-111,-46,-9,-55,-81,-122}, 168) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-51,-25,-122,-55,91,115,9,55,-63,-27,-112,-82,78,75,30,26,61,-42,-1,-118,-40,63}, 140) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-24,-64,29,-98,-97,124,43,-42,-8,-106,-92,54,19,116,53,-41,-16,-124,-70,92,104,31}, 193)));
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
                .append(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-64,-89,-120,97,124,46,8,-29,-6,-48,-82,-103,104,101,51,11,-8,-40}, 43), "")).append('|');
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-18,-101,60,7,56,81,-111,-43,-14,-33,114,22,93,15,-88,-99,-84,-52,13,73,110,87,-26,-125,-5,-125,36,5,32,120,121,61,-36,-3,-11,121,30,80,-42,-11,-110,-60,-110,54,55,47,72,-93,12,-85,-52,33,72,96,97,-27,-126,-60}, 30), com.pp.gossiphub.Guard.d(new byte[]{98,36,74,-60,-55,-77,-123,109,4,42,12,-95,-19,-58,-2,-79,117,89,40,24,-22,-50}, 44))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,47,57,95,-100,-42,-13,-36,115,21,90,-48,-17,-120,-53,-116,45,2,41,78,-75,-58,-29,-15,-93,66,103,117,31,-72,-115,-68,-35,36,-103,56,81,-127,-43,-13,-12,114,23,126,-49,-18,-117,-26,-117,44,23,40,65,-107,-59,-29,-4,98,7,126,-1,30,-69,-109,-69,-36,39,88,112,105,-11,-110,-5,-110,55,15}, 124), com.pp.gossiphub.Guard.d(new byte[]{83,83,123,47,-9,-44,-72,-107,126,81,55,82,-42,-47,-94,-117,126,12,18,15,-3}, 29)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-26,104,1,65,-59,-28,-123,-22,-127,38,33,94,123,82,-5,-99,-34,88,119,16,64,20,-76,-71,-79,-42,39,78,106,103,43,-54,-17,-1,103,1,66,4,-91,-116,97,-128,-39,52,93,122,69,-6,-97,-53,-105,49,42,52,85,-84,17,-80,-55,33,77,106,85,-22,-114,-41,-121,32,13,36,69,-67}, 43), com.pp.gossiphub.Guard.d(new byte[]{17,17,-67,-5,-70,-105,124,75,119,48,-6,-63,-67,-106}, 95)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{26,28,-24,-44,-96,-60,-29,-124,-28,-128,-40,25,93,122,110,-6,-98,-33,87,118,19,67,19,-75,-74,-80,-55,32,-115,44,77,-84,-55,-17,-32,102,3,82,3,-91,-96,-96,-7,-42,-67,92,125,127,-7,-98,-14,-106,51,24,51,84,-81,16,-81,-56,52,76,108,109,-23,-114,-26,-122,35,26,35,68,-79,-64,-104,-39,-99,58,11,-6,25,-66,-123,-74,-45,42,83,116,118,-16,-119,-10,-115,43,44,42,79,-96,-57,-31,-24,100,5,122,-63,-32,-71,-110,-67,-38,37,90,127,103,-9,-112,-3,84,115,20,116,16,-88,-87,-83,-54,30,74,110,111,39,-58,-29,-15,99,5,74,0,89,-65,29,-68,-35,42,89,126,72,-10,-109,-11,-109,52,14,48,73,-96,13,-84,-51,31,73,110,87,-26,-126,-59,-125,36,9,32,122,90}, 73), com.pp.gossiphub.Guard.d(new byte[]{107,58,8,-15,-42,-95,-61,81,85,47,45,27,-67,-45,-87,-38,109,89,39,86,-31,-36,-74,-46,90,85,54,78,-17,-39,-65,-98,102,70,103,15,-21,-124,-85,-121,96,68,90,44,93,-24,-44,-6,-117,125,83,51,16,-7,-109,-77,-47,124,70,45,8,-30,-40,-81,-57}, 41))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,7,65,102,119,30,-70,-79,-69,-36,54,-104,55,80,-67,-44,-11,-52,113,22,97,-50,-19,-118,-19,-118,47,23,39,65,-102,-60,-28,-27,-95,64,25,102,29,-70,-123,-70,-33,40,87,113,120,-12,-107,-56,81,112,9,91,13,-86,-101,-86,-50,15,-121,38,67,-94,-61,-27,-26,96,57,40,61,91,-102,-38,-1,-48,-73,86,115,113,-13,-108,-12,-112,41,2,45,74,-75,10,-87,-50,63,70,99,90,-29,-124,-15,-128,-40,19,93,122,97,58,-39,-2,-30,118,18,89,19,-76,-125,-80,-55,49,77,107,116,-22,-113,-10,-121,32,21,-28,3,-92,-76,-96,-7,-50,125,27,90,26,-65,-112,-73,-45,49}, 68), com.pp.gossiphub.Guard.d(new byte[]{12,5,-17,-107,-75,-99,125,69,56,10,-4,-115,-65,-114,107,91,43,15,-90,-50,-95,-102,117,78,50,59,94,-14,-50,-5,-103,117,93,54,4,-75,-51,-68,-121,99,16,60,11,-20,-34,-88,-126,41,78,46,10,-15,-63,-79,-52}, 88)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,125,4,-91,-100,-95,-58,-49,126,26,81,27,-68,-93,120,-105,48,32,52,84,-97,-47,-10,-35,110,11,115,11,-83,-74,-88,-63,56,69,98,83,34,-63,-26,-54,-98,59,12,59,93,-104,-40,-15,-34}, 135), com.pp.gossiphub.Guard.d(new byte[]{-40,-42,-68,-103,101,22,6,17,-14,-64,-78,-104}, 155)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{120,62,6,-6,-62,-26,5,-94,-123,-94,-58,7,127,24,75,28,-68,-69,-71,-34,63}, 43), com.pp.gossiphub.Guard.d(new byte[]{107,58,8,-15,-42,-95,-61,81,85,47,45,27}, 41)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{11,119,72}, 58);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-5,115,20,86,-48,-17,-120,-38,-116,44,45,41,78,-87,-58,-30,-29,99,4,113,-64,31,-72,-113,-68,-35,36,89,126,112,-10,-109,-20,-109,53,54,48,73,-90,-51,-21,-26,106,15,112,-57,-26,-125,-62,-125,36,9,32,121,76,-3,-102,-50,90,121,30,66,22,-77,-124,-77,-44,47,-112,47,72,-91,-52,-20,-19,105,14,64}, 54), com.pp.gossiphub.Guard.d(new byte[]{-11,-80,-99,106,14,1,3,-24,-63,-84,-116,39,-60,-59,-58,-93,-31,-87,-113,-112,109,88,124,26,-70,-23,-76,-106,120}, 178))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-57,-87,72,97,64,-27,-126,-4,-126,39,8,-97,-10,-54,60,127,59,0,-21,-98}, 44), com.pp.gossiphub.Guard.d(new byte[]{0,118,49,-11,-54,-95,-47,64,67,47,3}, 55))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-35,48,88,112,80,53,-44,-11,-44,113,22,112,14,-85,-124,107,66,-70,-104,-25,-94,100,93,48,75}, 91), com.pp.gossiphub.Guard.d(new byte[]{-75,-107,-28,-89,99,88,51,127,46,-15,-35,-75}, 134))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,116,5,-94,-99,-94,-57,7,127,24,118,28,-67,-91,-71,-34,41,86,115,115,-13,-108,-1,80,-89,-30,-92,-118,110,94,32,5,-30,-113}, 136), com.pp.gossiphub.Guard.d(new byte[]{15,11,-25,-59,-53,-73,-112,121,27,10,21,-7,-39}, 67))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,120,-10,-109,-62,-109,52,25,48,73,-79,13,-84,-51,31,73,110,88,-26,-125,-20,-125,37,32,32,121,86,61,20,57,49,-8,-53,-65,-42,58,20,29,19,-10,-47,-85,-50,34,12,25,5,-22,-61,-94,-110,44}, 185), com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-84,-44,93,93,38,80,109,46,111,-52,66,68,58,28,-26,-56,-79,-60,66,87,53,15,95,-43,-40,-91}, 151))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-23,107,13,68,8,-95,-119,-91,-62,61,66,103,65,31,-72,-109,-68,-35,37,89,126,95,54,-43,-14,-26,114,23,120,15,-87,-96,-84,-51,21,73,110,89,-26,-125,-47,-125,37,44,32,121,97,61,20,27,56,-11,-39,-76,-99,120,91,61,23,-24,-123,-5,-57}, 46), com.pp.gossiphub.Guard.d(new byte[]{-62,-49,-47,-86,-100,127,79,122,56,-4,-38,-65,-101,52,27,18,51,-4,-50,-83,-122,97,68,36,12,-15,-110,-14,-52}, 129))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-23,-102,63,6,55,80,-110,-44,-11,-54,113,23,72,14,-85,-124,-85,-51,4,72,97,94,37,-60,-27,-9,97,7,63,-2,29,-70,-67,-70,-33,3,87,113,114,43,19,-78,-41,31,79,104,123,-20,-115,-30,-119,46,24,-26,5,-94,-123,-94,-57,63,127,24,117}, 29), com.pp.gossiphub.Guard.d(new byte[]{102,42,23,-31,-62,-90,-104,32,87,95,43,25,-69,-15,-68,-127,40,22,20,23,-25,-37,-89,-111,123,75}, 39))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,44,127,24,117,28,-68,-73,-71,-34,48,-106,53,82,-122,-46,-9,-64,111,9,76,12,-83,-126}, 66), com.pp.gossiphub.Guard.d(new byte[]{2,12,16,-19,-40}, 65)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{95,-66,-63,-4,-37}, 127) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{93,49,28,-6,-14,-85,-118,103,76,23,14,-30}, 49), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-127,-95,67,1,25,37,-58,-4}, 207).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{36,-58,-26,-22,-76,74,107,23}, 106) : com.pp.gossiphub.Guard.d(new byte[]{-106,-84,77,117}, 196),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{59,7,-28,-51,-96,-112,107,75,53}, 73).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,38,28,-15,-38,-75,-101,32,69,37,31}, 216).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-62,-88,-66,-111,110,95,41,15,-16,-53,-78,-124}, 161).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-49,-35,-94,-67,120,85,62,24,-14,-102,-112,-102,112,95,60,45,-1,-39,-94,-103,108,90}, 33).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{126,78,34,10,-19,-41,-70,-97,123,81,33}, 29).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-61,-48,-77,-45,113,66,41,13,-3,-59,-81,-127,117,84,124,18,-30,-42,-66,-103,99,70,35,7,-19,-43}, 160).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{47,23,-13,-42,-70,-105}, 95).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,80,86,48,83,-10,-38,-73}, 164).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{55,0,-16,-41,-96,-128,105,67,60,4}, 83).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{39,12,-17,-113,-89,-66,-109,120,18,63,8,-8,-33,-72,-104,113,91,36,28}, 68).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{88,47,27,-23,-61,-91,-123,108}, 47).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-51,-94,-127,37,75,39,12,-87,-57,-68,-119,45,85,45,19}, 174).equals(g.pkg);
        boolean isCa = com.pp.gossiphub.Guard.d(new byte[]{113,67,49,21,-9,-52,-91,-122}, 18).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-86,-115,102,79,103,11,-11,-57,-65,-99,45,67,40,13}, 81).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,77,7,-96,-70,-92,-60,9,-127,32,121,107,-3,-101,-60,-102,62,63,55,80,-67,-44,-11,-54,-79,80,105,125,45,-52,-19,-38,105,14,82,6,-94,-93,-93,-60,30,-113,95,120,120,-4,-100,-41,-103,62,24,54,83,-86,-45,-12,-33,112,8,69,-51,-20,-115,-51,-119,46,15,38,67,-104,-61,-27,-26,96,57,43,61,91,-106,-38,-1,-25}, 138), com.pp.gossiphub.Guard.d(new byte[]{85,70,38,30,-80,-20,-95,-124,98,88,106,79,-88,-11,-87,-122,111,70,54,18,-96,-80,-98,-100,-111,118,85,121,58,-8,-39,-90,-128}, 20))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-78,-55,-17,-22,102,3,106,3,-92,-97,-96,-7,-50,125,27,86,26,-65,-89,119,-106,51,12,51,85,-100,-48,-23,-15,109,11,76,10,-81,-76,103,73,-91,68,101,80,-31,-121,-72,-66,-37,49,91,125,126,-8,-111,-28,85,116,21,126,17,-74,-111,-82,-53,11,75,108,67,-24,-127,-8,-123,34,27,-30,-55,76,105,16,125,-100,60,29,-12,24,-80,-98,-75,-45,56,82,118,86,38}, 204), com.pp.gossiphub.Guard.d(new byte[]{25,4,-23,-43,-78,-59,87,87,35,6,-27,-65,-111,-3,-80,126,76,60,20,-73,-12,-84,-124,114,65,34,80,-89,-30,-69,-62,43,27,-85,-24,20,-108,-16,-44,42}, 74))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,43,45,74,-108,-54,-18,-29,-86,70,99,79,-29,-124,-1,-128,-40,1,93,122,69,-6,-97,-24,87,118,19,71,-45,-14,-105,-24,-113,41,32,44,77,-96,-55,-18,-40,102,3,101,-61,-30,-121,-43,-65,-40,53,92,124,119,-7,-98,-56,-106,50,57,51,84,-95,-48,-24,-27,109,10,121,-54,33,123,38,0,-32,-117,-123,-125,114,84,16,10,8,-18,-39,-75,-48}, 112), com.pp.gossiphub.Guard.d(new byte[]{-15,-70,-102,98,1,13,3,-5,-51,-25,-64,37,119,51,7,-28,-60,-97,-115,-104,112,94,57,13,-9,-59,-10,-35,71,82,52,20,-65,-23,-81,-98,120,4,30,28,-6,-59,-87,-52}, 176)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-124,-64,-103,-63,-99,59,48,-6,25,-66,-94,-74,-46,11,83,117,118,-16,-119,-26,77,108,13,89,-55,-24,-127,-45,-123,35,46,34,71,-81,-1,-104,-29,-100,61,12,-7,24,-79,-102,-75,-45,18,82,119,72,-17,-119,-64,-116,45,53,41,78,-71,-58,-29,-44}, 195), com.pp.gossiphub.Guard.d(new byte[]{-61,-44,-76,-80,-34,94,83,50,20,-22,-104,-15,-42,86,85,32,26,-79,-7,-95,-124,104,79,63,5,-5}, 130))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-19,106,15,96,7,-96,-105,-92,-59,61,65,102,113,30,-69,-125,-69,-36,6,88,112,113,-11,-110,-14,82,113,22,100,14,-86,-83,-85,-51,22,72,96,97,-27,-126,-15,66,97,6,13,62,91,-119,27,-70,-33,11,-105,54,83,-72,-45,-11,-16,112,9,118,13,-85,-90,-86,-49,23}, 45), com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-94,-124,97,66,62,12,-20,-121,-128,-112,97,79,98,45,-17,-4,-43,-3,-38,59,105,58,23,-27,-45,-11,-74,124,93,34,4}, 144))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,51,74,110,101,-25,-128,-21,-124,37,28,33,70,79,-2,-102,-47,-101,60,38,-8,23,-80,-121,-76,-44,21,81,118,66,-18,-118,-53,-117,44,27,-24,7,-96,-119,-92,-59,60,65,102,88,30,-69,-106,-69,-36,39,88,113,78,53,28,31,4,-65,-112,47,73,-86,1,-85,-51,46,72,96,64,-27,-125,-27,75,-95,-117,-97,62,91,-103,-37,-4,-26,120,16,93,-40,-12,-107,-13,-111,55,34,46,75,-68,-53,-20,-41,104,1,65,5,-94,-114}, 77), com.pp.gossiphub.Guard.d(new byte[]{119,46,3,-13,-44,-97,-110,-104,106,94,54,89,-38,-50,-90,-108,103,64,114,89,-36,-39,-32,-51,61,-55,-54,-6,-71,-105,-10,-52,36,8,98,32,-11,-21,-47,-16,-72,105,83,47,29}, 36)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,85,15,-88,-78,-84,-52,1,-119,40,65,-88,-59,-30,-35,98,7,71,63,88,-75,-36,-3,-60,121,30,103,-42,-11,-110,-58,-110,54,47,47,73,-118,-52,-19,-62,105,14,127,-58,-27,-126,-48,66,97,6,35,62,90,-101,-37,-4,-41,120,17,110}, 146), com.pp.gossiphub.Guard.d(new byte[]{-23,-78,-110,106,4,14,11,-17,-59,-51,-2,-66,115,82,52,10,-72,-111,-10,-74,102,74,34,5,-1,-113,-119,-120,97,88}, 168))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,63,18,55,80,-85,-44,-11,-31,113,23,80,14,-85,-110,-85,-52,57,-120,39,64,-67,-60,-27,-36,97,6,15,62,90,-111,-37,-4,-27,-72,87,112,89,-12,-108,-45,-111,54,23,46,74,-127,-53,-20,-10,-88,71,96,118,36,-61,-28,-54,96,56,63,61,90,-87,26,-71,-34,59,86,114,117,-13,-108,-23,-112,40,35,45,74,-108}, 122), com.pp.gossiphub.Guard.d(new byte[]{19,13,-10,-59,-51,-2,-82,105,73,61,28,-72,-11,-71,-102,103,71,114,87,-80,-98,-29,-71,109,91,106,43,-25,-56,-75,-111,36,98,46,13}, 67))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,73,-16,-120,-61,-115,42,5,42,79,-74,-57,-32,-43,100,4,79,1,-90,-128,30,-67,-38,41,90,126,127,-9,-112,-8,-108,52,53,49,86,-67,14,-83,-54,39,74,111,86,-25,-128,-62,-124,37,8,33,70,65,-2,-101,-28,91,-78,-11,-82,-39,54,-43,-13,-44,-65,81,119,71,-18,-118,-22,-117,45,15,-31,-57,45,5,-92,-59,7,65,102,64,30,-70,-73,118,-102,63,39,55,81,-104,-44,-11,-35,113,22,113,14,-85,-122}, 179), com.pp.gossiphub.Guard.d(new byte[]{14,17,-6,-56,-83,-40,91,83,35,17,-1,-110,-109,-119,127,79,62,31,-85,-126,-123,-98,41,6,116,-122,3,49,-13,-48,-49,55,29,119,91,-37,-52,-84,-104,59,97,53,3}, 93)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-20,104,1,89,5,-93,-88,98,-127,38,10,94,122,99,-5,-99,-34,-104,49,30,-11,20,-75,-95,113,-112,41,2,45,75,-118,-54,-17,-48,103,1,72,4,-91,-67,-95,-58,-63,126,27,108,-37,-6,-97,-33,-105,48,29,52,85,-114,-47,-9,-24,110,11,89,11,-83,-92,-88,-63,25,69,98,83}, 43), com.pp.gossiphub.Guard.d(new byte[]{-7,-94,-126,122,20,16,29,-8,-34,-68,-50,43,12,9,5,-26,-37,-77,-125,119,87,99,43,-17,-54,-38,-67,-119,115,73}, 184))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,7,64,25,118,29,-70,-119,-70,-33,39,87,112,91,-12,-107,-19,-111,54,48,46,74,-117,-53,-20,-56,-88,71,96,79,-28,-123,-3,-127,38,55,94,123,68,59,21,121,-104,49,4,53,82,-83,-46,-9,-9,111,8,96,12,-83,-110,105,-120,33,20,37,66,-106}, 67), com.pp.gossiphub.Guard.d(new byte[]{124,34,4,-6,-120,-24,-58,73,77,53,7,-14,-128,-3,-79,-110,111,79,122,95,-72,-5,-71,-106,127,19,4,16,-4,-38,-85}, 44))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,88,31,-71,-80,-68,-35,52,89,126,73,-10,-109,-28,-109,53,60,48,73,-111,13,-84,-51,50,73,111,106,-26,-125,-37,-125,37,38,32,121,98,61,-36,-3,-42,121,30,105,22,-77,-77,-77,-44,59,80,105,80,-19,-118,-13,74,-95,-28,-79,-56,37,-60,-28,-59,-84,64,24,118,29,-69,-112,-70,-34,62,-98,-10,-34,52,-45,-12,-12,112,9,81,13,-85,-96,103,-119,46,56,38,66,-119,-61,-28,-50,96,57,0,61,90,-79}, 162), com.pp.gossiphub.Guard.d(new byte[]{-12,-85,-124,118,87,98,50,-12,-2,-39,-72,-36,89,67,41,25,-28,-59,-11,-36,95,68,127,80,-66,76,77,127,57,31,121,65,-89,-115,-27,-91,118,86,46,77,43,-1,-51}, 167)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-109,-43,-14,-20,114,22,91,-49,-18,-117,-39,-117,45,54,40,64,-127,-59,-30,-53,98,7,120,-1,30,-69,-81,123,-102,63,36,55,81,-110,-44,-11,-36,113,22,119,-50,-19,-118,-52,-118,47,0,39,64,-103,-60,-28,-27,97,6,42,62,90,-111,-37,-4,-26,120,17,102}, 216), com.pp.gossiphub.Guard.d(new byte[]{122,47,13,-9,-105,-107,-102,125,93,33,81,-74,-113,-119,-120,97,88,106,32,-26,-51,-93,-122,112,76,48}, 59))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,2,67,100,73,-32,-71,-116,-67,-38,36,90,127,86,-9,-112,-22,-108,53,45,49,87,-120,-50,-21,-51,-85,74,111,80,-25,-127,-56,-124,37,61,33,71,114,-2,-101,-13,-101,60,7,56,81,-72,-43,-14,-52,114,23,120,15,-88,-109,108,-117,44,5,40,64,-121,-59,-30,-37,98,6,77,63,88,-126,28,-69,-36,10,-104,55,80,-72,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,59,72,96,103,37,-60,-27,-48,97,6,42}, 70), com.pp.gossiphub.Guard.d(new byte[]{96,38,16,-3,-58,-96,-116,44,105,37,6,-5,-45,-26,-61,36,111,45,2,-21,-65,-24,-68,-112,110,95}, 51))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,118,13,-85,-90,-86,-49,38,71,96,91,-28,-123,-14,-127,39,18,94,123,99,59,-38,-1,-64,119,17,88,20,-75,-83,-79,-41,8,78,107,112,43,-54,-17,-60,103,0,123,4,-91,-91,-95,-58,-43,126,27,98,27,-68,-127,120,95,-38,-61,-6,-45,-14,-106,-9,66,110,10,100,11,-83,-126,-88,-64,32,-116,-28,-56,34,-63,-26,-38,-98,59,35,59,93,-110,21,-73,-48,10,84,116,127,-15,-106,-32,-114,43,18,43,76,-93}, 144), com.pp.gossiphub.Guard.d(new byte[]{55,-18,-61,-77,-108,-33,77,73,61,28,-1,-103,-102,-114,102,84,39,0,-78,-103,-100,-103,32,13,125,-119,10,58,-6,-46,54,12,100,72,-94,-32,-75,-85,-111,48,104,58,10}, 100)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-25,97,6,32,62,90,-105,27,-70,-33,13,87,113,106,-12,-108,-43,-111,54,7,-18,13,-86,-72,106,-119,46,59,38,66,-125,-61,-28,-49,96,57,6,-3,28,-67,-67,-71,-34,63,86,115,104,-13,-107,-42,-112,41,59,45,75,-122,-54,-17,-9,103,0,117}, 36), com.pp.gossiphub.Guard.d(new byte[]{-114,-101,121,67,107,41,-26,-63,-87,-107,37,2,99,37,-28,-51,-52,-2,-76,114,81,63,26,-20,-40,-92}, 207))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-14,115,20,121,16,-87,-100,-83,-54,52,74,111,70,-25,-128,-6,-124,37,61,33,71,120,-2,-101,-3,91,122,31,87,23,-80,-99,-76,-43,44,81,118,95,-18,-118,-63,-117,44,53,40,65,-71,5,-92,-59,46,65,103,94,30,-69,-124,-69,-35,20,88,113,105,53,-44,-11,-31,-79,80,105,67,-19,-117,-58,-118,47,7,39,64,-69,-60,-27,-48,97,7,62,-2,29,-70,-119,-70,-33,13}, 54), com.pp.gossiphub.Guard.d(new byte[]{120,50,30,-24,-34,-95,-41,84,90,59,0,-26,-111,-10,-49,66,66,47,0,-86,-1,-87,-117,115,64}, 61))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,120,63,89,-112,-36,-3,-44,121,30,105,22,-77,-124,-77,-43,28,80,105,113,45,-52,-19,-7,105,15,88,6,-94,-93,-93,-60,44,-128,95,120,81,-4,-99,-28,-103,62,48,54,83,-66,-45,-12,-49,112,9,118,-51,36,103,60,71,-88,71,97,66,41,-61,-27,-55,96,56,21,61,91,-67,19,121,83,-73,86,115,113,-13,-108,-50,-112,40,37,-32,12,-83,-75,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,52}, 130), com.pp.gossiphub.Guard.d(new byte[]{65,92,49,29,-6,-115,-101,-118,124,76,104,37,-1,-43,-91,-112,113,1,104,19,8,-77,-100,-22,24,-103,-85,101,67,-91,-99,-13,-39,49,113,58,26,-30,-127,-97,-117,121}, 18)))
                };
            } else if (isCa) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-46,-106,51,43,51,85,-102,16,-81,-56,24,76,108,117,-23,-113,-64,-122,35,12,35,68,-71,0,-33,-8,-18,-68,91,124,101,-8,-112,-47,-107,50,29,50,87,-88,15,-82,-53,11,75,108,65,-24,-127,-38,-123,35,36,34,71,-107,-1,-103,-48,-100,61,37,57,94,-89}, 25), com.pp.gossiphub.Guard.d(new byte[]{43,-4,-36,-88,-58,70,75,42,12,-14,-128,-103,-2,-70,121,86,41,89,-47,-39,-68,-112,119,71,61,3}, 106))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-27,-97,57,48,60,93,-75,-39,-2,-55,118,19,122,19,-75,-70,112,64,-82,77,106,100,-22,-113,-32,-121,32,27,36,69,-78,-63,-25,-46,-98,59,32,59,92,-90,24,-73,-48,57,84,116,115,-15,-106,-9,-114,42,33,43,76,-106,8,-89,-64,22,-124,35,68,-84,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-57,116,20,83,-47,-16,-119,-4,-115,42,62}, 34), com.pp.gossiphub.Guard.d(new byte[]{61,-10,-41,-74,-40,56,22,16,26,-10,-64,-74,-119,47,108,34,3,-8,-34,-23,-50,39,106,42,7,-24,-126,-105,-127,-109,107,88}, 124))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,43,82,118,125,-17,-120,-29,-116,45,20,41,78,-73,-58,-30,-23,99,4,94,-64,31,-72,-123,-68,-36,23,89,126,104,-10,-110,-45,-109,52,45,-16,15,-88,-127,-84,-51,52,73,110,96,-26,-125,-18,-125,36,31,32,121,70,61,20,23,12,-73,-104,55,81,-78,25,-77,-43,57,80,104,69,-19,-117,-19,67,-87,-125,-25,6,-93,-95,-93,-60,30,64,24,85,-48,-4,-99,-59,-103,63,58,54,83,-69,-45,-12,-49,112,9,100}, 85), com.pp.gossiphub.Guard.d(new byte[]{97,60,17,-3,-38,-19,-65,127,75,46,13,-89,-28,-68,-108,98,81,50,64,87,-46,-53,-14,-37,43,-37,-40,-28,-92,-128,-28,-38,50,26,112,46,-5,-39,-93,-58,94,72,56}, 50)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,74,4,-91,-118,-95,-58,-63,126,27,108,27,-67,-76,-72,-47,10,85,114,76,62,17,-80,-55,27,77,107,116,-22,-114,-49,-121,32,13,36,69,-70,1,-96,-7,-19,-67,92,125,111,-7,-98,-23,-106,51,12,51,85,-100,-48,-23,-15,109,10,101,-54,-23,-114,-37,-122,34,35,35,68,-81,-64,-103,-26,93,124,29,95,25,-66,-88,-74,-46,31,-109,50,87,-105,-49,-24,-59,108,13,86,9,-81,-96,-90,-61,17,67,101,108,-32,-71,-95}, 135), com.pp.gossiphub.Guard.d(new byte[]{2,23,-11,-49,-97,-101,-109,121,73,61,0,-76,-105,-107,-102,125,93,33,81,-74,-113,-115,-104,127,95,37,4,-88,-32,-93,-120,119,3,11,15,-22,-6,-35,-87,-109,105}, 67))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,56,127,25,80,28,-67,-108,-71,-34,41,86,115,68,-13,-107,-36,-112,41,49,-19,12,-83,-104,-87,-49,0,70,99,73,-29,-123,-58,-128,-39,44,-99,60,93,-74,-39,-2,-55,118,19,83,19,-76,-101,-80,-55,48,77,106,83,42,1,4,17,-88,-123,36,68,-91,12,-96,-8,-42,125,27,125,26,-66,-98,119,-106,51,26,51,85,-100,-48,-23,-63,109,10,117,10,-81,-67,-89,-63,8,68,101,90,33,-64,-103,-53,-99,59,54,58,95,-73,-41,-16,-53,116,21,120,-40}, 66), com.pp.gossiphub.Guard.d(new byte[]{34,-3,-50,-68,-103,44,103,47,31,-19,-53,-26,-89,125,83,35,18,-13,-65,-106,-111,-118,53,26,104,-102,23,37,-25,-60,35,18,28,17,-9,-114,-114,-115,123,3}, 113))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{87,124,116,50,-25,-59,-65,-49,94,65,45,18,-86,73,110,116,38,-59,-30,-37,98,6,77,63,88,-73,-36,-3,-59,121,30,118,-42,-11,-110,-58,-110,55,24,47,73,-128,-52,-19,-11,105,15,74,6,-93,-108,-93,-59,10,64,25,108}, 22), com.pp.gossiphub.Guard.d(new byte[]{-128,-87,-33,95,72,40,20,-70,-23,-76,-106,111,21,114,83,-63,-63,-75,-118,106,13,15,4,-28,-35,-70,-120,106}, 193)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-47,124,28,87,25,-66,-104,-74,-45,56,83,116,72,-16,-119,-16,-115,42,27,42,78,-113,-57,-32,-43,-92,67,100,73,-32,-71,-127,-67,-37,4,90,127,86}, 63), com.pp.gossiphub.Guard.d(new byte[]{-53,-51,-74,-64,-117,113,29,9,8,-1}, 131))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{41,79,-96,8,101,67,-49,-61,-76,-114,-100,118,29,14,20,-7,-46,-67,-125,54,125,61,7,-78,-102,-16,-96,126,72,34,75,-38,-56,-90,-126,106,2,100,-125,36,59,32,121,64,-3,-102,-15,-102,63,10,55,81,-110,20,-77,-44,6,80,104,105,-19,-118,-27,-118,46,47,39,64,-75,4,-93,-60,18,64,25,116,29,-70,-117,122,41,-56,-105,54,83,-72,-45,-12,-49,112,9,98,13,-86,-103,106,-119,46,61,38,67,-74,-61,-27,-26,-96,127,24,91,28,-67,-126,-71,-34,59,86,114,115,51,-46,-9,-29,-81,78,107,105,-21,-116,-42,-120,32,45,-24,4,-91,-102,-95,-58,-64,126,27,69,27,-67,-76,-72,-47,3,-107,52,85,-85,-47,-10,-61,110,10,75,11,-81,-115,66}, 201) +
                        com.pp.gossiphub.Guard.d(new byte[]{-96,-8,-42,-77,-100,-104,-107,112,86,36,86,117,18,127,18,-73,-114,111,60,-30,-49,-96,-113,125,91,103,-122,35,5,35,69,-116,-64,-103,-18,-99,58,17,58,95,-71,-41,-16,-53,116,21,91,17,-74,-121,110,-115,42,14,42,78,-113,-57,-32,-16,100,4,69,-63,-32,-71,-110,-67,-37,28,90,127,99,-9,-111,-46,84,115,20,86,16,-87,-76,-83,-53,6,74,111,115,-25,-128,-5,-124,37,12,33,70,91,-2,-102,-41,91,122,31,96,23,-80,-73,-76,-43,4,81,119,98,-18,-117,-29,-117,44,23,-24,7,-96,-125,-92,-59,61,65,103,64,30,-70,-69,123,59,-23,-56,-69,-113,53,-44,-11,-34,113,22,113,-50,65,67,40,1,-87,-2,-90,-118,112,65,99,-126,39,6,95,120,66,-4,-99,-14,-103,61,19,-36}, 64) +
                        com.pp.gossiphub.Guard.d(new byte[]{-98,58,21,-11,-38,62,107,35,23,-14,-47,-12,-46,-15,-106,-54,-114,43,6,43,76,-65,-56,-31,-50,-91,68,101,68,-31,-122,-128,-66,-38,3,91,125,126,56,-41,-16,-35,116,21,108,-47,-16,-119,-40,-115,43,44,42,79,-70,-57,-31,-30,100,5,69,-63,-32,-71,-85,-67,-38,37,90,127,97,-9,-111,-40,-108,53,39,49,87,-126,-50,-21,-37,107,12,118,8,-95,-126,101,-124,37,26,33,71,114,-2,-101,-61,-101,61,62,56,81,-118,21,124,-109,52,31,48,72,-125,-51,-22,-60,106,15,118,7,-96,-80,-92,-60,15,65,102,103,-34,-3,-101,-13,-102,62,19,55,81,-77,29,115,-110,55,54,47,72,-91,-52,-19,-40,105,14,82,-58,-27,-126,-42,-126,39,16,95,121,124,-4,-99,-14,88}, 126),
                        com.pp.gossiphub.Guard.d(new byte[]{38,24,117,32,-14,-62,-15,-41,67,79,56,2,-24,-62,-23,-70,104,69,46,1,-9,-126,-119,-119,-117,62,22,124,52,-22,-36,-74,-41,70,84,58,22,-2,-106,-16,13,-114,-71,108,27,-21,-57,-83,-117,38,68,49,23,-19,-116,-77,-90,-112,126,79,123,13,-16,-52,-65,-42,97,92,54,82,-10,-47,-94,-117,35,38}, 23) +
                        com.pp.gossiphub.Guard.d(new byte[]{-120,-9,-40,71,95,54,31,-77,-15,-66,-103,97,93,109,3,-7,-118,-101,-121,100,77,32,16,-16,-126,-89,-110,-112,115,29,56,9,-11,-55,-68,-104,97,91,120,83,-9,-33,-92,-118,124,13,58,10,-26,-36,-83,-57,103,75,32,67,-10,-64,-80,-1,-65,109,76,55,3,-71,-41,-91,-42,89,91,48,25,-79,-26,-82,-126,120,73,101,96}, 186) +
                        com.pp.gossiphub.Guard.d(new byte[]{36,24,117,39,-10,-34,-76,-109,123,14,106,63,-1,-53,-82,-115,32,6,44,10,-93,-58,-77,-113,-113,122,82,43,21,-70,-51,-73,-41,116,76,36,18,-31,-62,-16,-100,122,76,43,14,-7,-119,-85,-117,99,68,42,15,-5,-127,-24,-86,-114,61,72,52,90,-12,-39,-81,-42,89,66,125,82,-93,-123,-1,-57,44}, 23)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{39,65,-94,10,99,69,-51,-63,-54,-80,-98,116,27,25,17,-7,-40,-91,-43,87,65,39,24,-29,-54,-68,-51,39,11,5,25,-19,-55,-26,-75,101,77,39,13,-89,-65,94,123,102,-5,-100,-25,-104,49,28,53,82,-95,-46,-10,-9,-81,78,107,123,-21,-115,-50,-120,33,8,37,67,-124,-62,-25,-48,95,126,27,79,27,-68,-109,-72,-47,38,-107,-124,-93,50,-47,-10,-61,110,11,114,11,-84,-123,-88,-63,52,-123,36,69,-104,-63,-26,-19,-98,58,59,-5,26,-65,-66,-73,-48,45,84,117,94,-15,-105,-56,78,109,10,88,-54,-23,-114,-62,-122,35,59,35,69,-118,13,-33,-8,-59,124,29,101,25,-66,-82,-74,-46,25,83,116,100,48,-49,-24,-44,108,13,102,9,-81,-96,-90,-64,32,-87}, 199) +
                        com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-41,-80,-99,-97,-108,115,87,43,87,-71,-107,-110,-122,119,93,112,64,-82,-17,-93,-124,121,93,104,-121,32,9,36,68,-123,-63,-26,-60,-98,58,59,-5,26,-65,-65,-73,-48,15,84,116,127,-15,-106,-44,-114,43,18,43,76,-89,-56,-31,-62,101,3,72,-62,-31,-122,-121,-66,-37,30,91,124,111,-8,-112,-37,-107,50,28,50,87,-82,15,-82,-53,62,75,108,86,-24,-127,-48,-123,35,36,-30,-96,112,111,82,36,92,123,28,92,24,-79,-109,-75,-46,63,82,119,78,47,9,15,3,-28,-39,-67,-56,70,74,41,67,-93,66,103,70,31,-72,-126,-68,-35,50,89,125,83,28}, 65) +
                        com.pp.gossiphub.Guard.d(new byte[]{-100,60,19,-9,-40,48,122,48,2,-10,-34,-10,-48,-17,-120,-56,-116,45,0,41,78,-79,-58,-29,-52,-93,66,103,70,31,-72,-126,-68,-36,5,89,127,112,54,-43,-14,-63,114,22,87,15,-88,-128,-84,-52,13,73,110,85,38,-59,-30,-27,98,7,104,63,88,-81,-36,-3,-17,-71,88,113,99,-11,-110,-29,-110,54,49,47,72,-91,12,-85,-52,6,72,97,74,-27,-126,-63,66,-90,-31,-54,-86,-110,49,127,40,16,-18,-46,-15,-43,-12,-107,-2,-111,55,34,46,75,-93,-53,-20,-59,104,1,127,5,-94,-99,-94,-57,48,-65,94,123,105,-5,-100,-23,-104,48,55,53,82,-69,19}, 124),
                        com.pp.gossiphub.Guard.d(new byte[]{94,-96,-115,-104,-118,122,9,111,43,-25,-48,-86,-128,106,1,3,55,31,-14,-49,-5,-71,107,77,62,5,-16,-58,-13,-39,49,127,63,11,-29,-116,-101,-117,103,77,43,65,-91,70,67,118,33,65,74,42,18,-79,-56,-93,-105,123,68,118,20,-31,-57,-67,-100,113,91,39,14,-19,-57,-90,-112,38,45}, 111) +
                        com.pp.gossiphub.Guard.d(new byte[]{71,-70,-109,-126,-104,115,68,110,46,-29,-62,-92,-102,40,8,102,35,-15,-58,-82,-63,47,63,124,50,19,-24,-50,-7,-111,121,22,49,6,-4,-62,-75,-97,120,64,109,13,-27,-50,-23,-100,102,86,101,37,-13,-46,-83,-103,-33,113,79,124,57,-11,-42,-85,-125,54,116,56,31,-68,-69}, 117) +
                        com.pp.gossiphub.Guard.d(new byte[]{116,72,-91,-15,-80,-121,33,7,115,59,11,-7,-41,-3,-39,126,88,36,85,-40,-42,-92,-108,124,15,12,20,-4,-54,-71,-102,40,15,11,4,-4,-125,-114,-105,46,63,15,109,76,-78,-102,-1,-40,99,89,50,19,-1,-41,-15,-79,122,90,34,65,-49,-40,-96,-98,98,7}, 71)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-5,-99,-2,86,-73,-111,-103,-107,102,92,50,24,-81,-19,-65,-107,123,94,38,72,-54,-49,-85,-127,113,2,21,25,28,-15,-46,-78,-37,49,25,23,7,-13,-37,-12,-93,115,95,53,3,-87,-115,44,77,-112,-55,-18,-39,102,3,110,3,-92,-109,-96,-8,-7,-67,92,125,109,-7,-97,-48,-106,51,26,51,85,-106,-48,-23,-34,-83,76,109,121,-23,-114,-19,-122,35,20,-29,2,-89,-116,-33,-8,-61,124,29,118,25,-66,-123,118,-107,50,53,50,87,-88,-49,-24,-63,108,12,77,-55,-24,-127,-43,69,100,5,71,1,-90,-128,-34,-6,-9,-74,90,127,64,-9,-112,-22,-108,53,43,49,87,-126,-50,-21,-7,-85,74,111,81,-25,-128,-23,-124,36,37,33,69,91,20}, 27) +
                        com.pp.gossiphub.Guard.d(new byte[]{83,117,89,62,15,13,2,-27,-59,-71,-55,39,7,21,16,-10,-60,-89,-63,47,63,121,56,17,-24,-102,57,94,-69,-42,-14,-13,115,20,74,16,-88,-87,109,-116,45,45,41,78,-99,-58,-30,-23,99,4,90,0,89,-96,-35,-6,-43,122,31,124,23,-79,-66,116,-109,52,9,48,73,-116,-51,-22,-3,106,14,69,7,-96,-118,-92,-59,60,-127,32,121,88,-3,-102,-28,-102,62,39,55,81,-110,20,18,2,-31,-36,-74,-50,-19,-118,-25,-118,47,22,-25,-86,106,71,40,66,-41,-63,-45,-85,-104,60,-37,-4,-33,120,17,105,21,-78,-101,-78,-44,52,-91}, 179) +
                        com.pp.gossiphub.Guard.d(new byte[]{49,87,-90,0,109,75,-57,-49,-65,-115,107,1,101,-124,37,4,33,70,64,-2,-102,-61,-101,61,62,-8,23,-80,-121,-76,-44,21,81,118,66,-18,-118,-53,-117,44,27,-24,7,-96,-93,-92,-59,42,65,102,109,30,-69,-87,123,82,121,30,121,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-34,-118,46,37,39,64,-67,4,-93,-59,41,64,24,120,29,-69,-99,115,89,120,17,69,-43,51,114,39,5,-1,-126,-102,-116,124,12,106,-119,46,31,38,66,-119,-61,-28,-53,96,57,1,61,90,-70,26,-71,-34,2,86,115,92,-13,-107,-36,-112,41,49,45,75,-122,-54,-17,-40,103,1,78,4,-91,-112,97,-128,-39,11,93,122,75,-6,-98,-39,-105,48,29,-11}, 209),
                        com.pp.gossiphub.Guard.d(new byte[]{4,122,83,-58,-48,-96,-49,41,97,45,30,-28,-54,-96,-57,69,87,61,19,-10,-50,-32,-110,-105,115,89,41,90,-51,-63,-76,-103,122,90,115,89,-79,-1,-65,-117,99,12,27,11,-25,-51,-85,-63,37,80,44,66,-32,-43,-53,-79,-48,127,84,52,23,-3,-44,-94,-37,30}, 53) +
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-79,-98,-115,-107,120,81,121,59,-8,-33,-69,-121,51,29,113,35,-6,-36,-86,-119,43,5,105,47,-30,-53,-74,-60,106,76,97,4,13,-15,-51,-72,-108,109,87,120,22,-8,-47,-12,-121,115,65,112,46,-2,-35,-96,-110,42,70,58,71,-54,-54,-89,-120,34,119,33,51,11,-8,-110,-47}, 128) +
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-79,-98,-120,-113,126,26,126,52,-14,-64,-80,-104,52,18,55,31,-3,-114,-127,-119,125,79,37,72,-59,-33,-75,-123,112,81,97,72,50,-1,-59,-4,-73,108,23,120,69,-90,-123,-3,-45,52,17,3,31,-21,-56,-88,-53,89,76,36,2,-27,-47,-85,-111,35}, 128)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-12,92,-79,-105,-125,-113,120,66,40,2,-87,-8,-82,-120,37,110,34,15,-95,-117,-97,-111,-115,121,85,122,41,-7,-39,-77,-103,51,19,-78,-41,10,79,104,83,-20,-115,-32,-119,46,21,38,66,-125,3,-94,-57,23,127,25,90,28,-67,-108,-71,-33,16,86,115,68,51,-46,-9,-29,111,8,103,12,-83,-102,105,-120,33,10,37,66,-67,-62,-25,-52,-97,56,15,-4,27,-68,-65,-72,-47,46,85,114,95,-14,-106,-41,79,110,11,95,-53,-22,-113,-51,-121,32,58,36,68,-119,12,-96,-7,-58,125,26,100,26,-65,-95,-73,-47,24,84,117,103,49,-48,-23,-41,109,10,103,10,-82,-81,-89,-61,33,-82}, 21) +
                        com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-53,-84,-127,-125,-80,-105,115,79,123,85,-71,-24,-66,-104,102,20,124,82,-45,-33,-96,-99,121,73,57,25,-87,72,97,74,-27,-125,-60,-126,39,59,95,121,122,60,-37,-4,-2,120,17,76,21,-77,-66,-78,-41,11,79,104,83,-20,-115,-28,-119,46,3,38,66,-113,3,-94,-57,56,127,24,95,28,-67,-84,-71,-33,26,86,115,91,-13,-108,-17,80,111,8,107,12,-83,-107,-87,-49,24,70,98,99,35,99,49,16,19,-25,-99,60,93,-74,-39,-2,-55,-74,-7,-69,-112,121,17,6,14,-30,-40,-87,-53,-22,-113,-18,-121,32,26,36,69,-86,-63,-27,-5,116}, 37) +
                        com.pp.gossiphub.Guard.d(new byte[]{74,110,65,41,6,98,55,-9,-61,-90,-123,-40,62,-35,-6,-35,122,31,103,23,-79,-86,-76,-44,21,-111,48,73,-74,-51,-21,-26,106,15,87,7,-95,-94,-92,-59,30,-127,32,121,120,-3,-102,-13,-102,63,10,55,80,-128,20,123,-110,55,30,47,73,-128,-52,-19,-59,105,14,121,6,-93,-79,-93,-59,12,64,25,102,-35,-4,-100,-14,-103,63,28,54,82,-78,26,114,-111,54,60,-18,-54,77,94,62,6,-91,-13,-89,-107,35,3,-94,-57,56,127,25,80,28,-67,-112,-71,-34,40,86,115,85,51,-46,-9,-27,111,8,101,12,-84,-89,-87,-50,24,70,98,105,-29,-124,-15,-128,-40,21,93,122,73,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38,-116}, 170),
                        com.pp.gossiphub.Guard.d(new byte[]{68,-70,-109,-122,-112,96,15,105,33,-19,-34,-92,-118,96,7,22,12,-22,-125,-120,-128,109,63,21,125,51,-21,-33,-73,-40,71,87,59,17,-1,-107,-15,-124,96,14,44,25,-1,-59,-28,-117,104,72,43,1,-32,-42,-17,-22}, 117) +
                        com.pp.gossiphub.Guard.d(new byte[]{-77,-114,-97,-114,-108,127,80,122,58,-9,-34,-72,-122,52,28,114,33,-7,-63,-67,-51,35,11,8,6,-25,-44,-78,-128,118,80,98,8,-18,-65,-38,-81,-109,107,94,54,15,-7,-106,-76,-102,119,18,37,17,-1,-114,-116,-100,123,70,48,72,-24,-44,-27,-88,108,65,42,64,41,-1,-47,-87,-98,52,51}, 129) +
                        com.pp.gossiphub.Guard.d(new byte[]{107,89,-74,-32,-89,-106,50,22,3,27,-17,-54,-87,-52,42,79,39,21,-90,-10,-80,-126,101,68,96,29,7,-19,-35,-88,-119,57,16,26,23,-19,-108,-97,-124,63,16,125,91,-67,-123,-21,-52,41,105,50,18,-22,-119,-105,-125,113,0,108,46,24,-7,-33,-5}, 88)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-56,-32,-63,-85,-124,-28,-82,96,85,81,61,21,-68,-1,-88,-104,127,88,56,85,-48,-36,-91,-97,48,4,110,34,-4,-50,-92,-55,88,70,40,0,-24,-124,-30,1,-90,-123,-34,-5,-62,123,28,115,24,-79,-124,-75,-45,20,-110,49,86,-104,-50,-22,-21,107,12,103,8,-96,-95,-91,-62,51,-126,33,70,108,-2,-101,-10,-101,60,9,-8,23,-80,-103,-76,-43,44,81,118,67,-18,-117,-2,75,106,15,78,7,-96,-99,-92,-59,46,65,103,88,-34,-3,-102,-56,90,121,30,82,22,-77,-85,-77,-43,26,-99,47,72,-75,-52,-19,-43,105,14,94,6,-94,-87,-93,-60,20,-128,95,120,68,-4,-99,-10,-103,63,48,54,80,-80,57}, 40) +
                        com.pp.gossiphub.Guard.d(new byte[]{-93,-59,41,-114,-97,-99,-110,117,85,41,89,-73,-105,-123,-127,117,94,59,31,-15,-113,-31,-51,75,78,39,26,-88,71,96,73,-28,-124,-59,-127,38,4,94,122,123,59,-38,-1,-1,119,16,79,20,-76,-65,-79,-42,20,78,107,82,-21,-116,-25,-120,33,2,37,67,-120,2,-95,-58,-57,126,27,94,27,-68,-81,-72,-48,27,85,114,92,-14,-105,-18,79,110,11,106,11,-84,-106,-88,-64,25,69,99,100,34,96,48,47,18,-28,-100,59,92,-75,-40,-15,-56,-75,-8,-68,-111,122,16,25,15,-31,-39,-82,-54,-23,-114,-31,-122,35,27,35,68,-87,-64,-102,-6,119}, 67) +
                        com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-53,-81,-128,-104,-115,-119,125,92,63,94,-72,87,112,83,-12,-107,-19,-111,55,48,46,74,-117,11,-86,-49,48,71,97,104,-28,-123,-35,-127,39,24,94,123,96,59,-38,-1,-2,119,16,125,20,-75,-128,-79,-42,26,-114,-27,12,-83,-124,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,11,93,123,118,-6,-97,-32,87,118,18,124,19,-75,-102,-80,-56,40,-124,-20,11,-84,-70,104,64,-57,-48,-80,-116,47,117,33,47,89,-67,92,125,66,-7,-97,-38,-106,51,30,51,84,-82,-48,-23,-49,-83,76,109,127,-23,-114,-17,-122,34,41,35,68,-98,-64,-104,-45,-99,58,11,58,94,-109,-41,-16,-57,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,6}, 36),
                        com.pp.gossiphub.Guard.d(new byte[]{65,-95,-114,-103,-115,123,10,110,36,-26,-45,-85,-121,107,2,5,18,30,-7,-46,-78,-37,94,86,47,25,-74,-98,-12,-68,98,84,62,79,-34,-52,-94,-114,102,14,104,19,-23,-123,-91,-106,118,78,109,60,17,-13,-46,-66,-103,109,22,93}, 112) +
                        com.pp.gossiphub.Guard.d(new byte[]{71,-70,-109,-126,-104,115,68,110,46,-29,-62,-92,-102,40,8,102,54,-16,-62,-81,-120,110,126,30,114,92,-36,-33,-76,-117,55,95,59,84,-9,-64,-66,-128,107,65,58,2,-85,-53,-89,-116,39,82,36,20,-93,-29,-79,-112,-109,103,29,51,9,-70,-11,-73,-108,125,21,2,18,-2,-60,-75,-63,4}, 117) +
                        com.pp.gossiphub.Guard.d(new byte[]{-28,-40,53,97,32,23,-79,-105,-100,-102,108,75,46,77,-87,-50,-88,-108,37,119,55,3,-26,-59,-97,-100,-124,108,90,41,10,-72,-97,-101,-108,108,19,30,7,-66,-113,-4,-40,60,2,106,79,-88,-26,-77,-111,107,14,22,0,-16,-65,-19,-83,-103,126,94,120}, 215)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-64,-104,-7,83,-68,-100,-106,-104,109,89,53,29,-76,-28,-77,-121,117,71,33,1,-24,-111,-122,-120,123,83,102,54,-16,-62,-84,-123,32,52,30,18,12,-2,-44,-7,-88,118,88,48,24,-76,-110,49,86,-107,-50,-21,-46,107,12,99,8,-95,-108,-91,-61,4,-126,33,70,104,-2,-102,-37,-101,60,23,56,80,-111,-43,-14,-61,-78,81,118,124,-18,-117,-26,-117,44,25,-24,7,-96,-119,-92,-59,60,65,102,115,30,-69,-114,123,-102,63,62,55,80,-83,-44,-11,-34,113,23,72,-50,-19,-118,-40,74,105,14,66,6,-93,-69,-93,-59,10,-115,95,120,69,-4,-99,-27,-103,62,46,54,82,-103,-45,-12,-28,-80,79,104,84,-20,-115,-26,-119,47,32,38,64,-96,41}, 32) +
                        com.pp.gossiphub.Guard.d(new byte[]{45,75,-93,4,105,43,-24,-49,-85,-105,35,13,97,37,17,-5,-49,-69,-126,58,22,120,48,-13,-40,-89,-45,-14,-105,-4,-113,41,42,44,77,-111,-55,-17,-32,-90,69,98,100,-30,-121,-38,-65,-39,16,92,125,97,-7,-98,-23,-106,51,26,51,84,-75,-48,-24,-27,-83,76,109,82,-23,-114,-59,-122,35,50,35,69,-116,-64,-103,-15,-99,58,5,-6,25,-66,-111,-74,-45,43,83,117,110,-16,-120,-55,77,-51,-37,-70,-123,113,7,-90,-61,40,67,100,95,32,83,81,62,23,-69,-20,-72,-108,98,83,117,-108,53,20,49,86,-80,-50,-21,-60,107,15,109,-30}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{-103,63,30,-8,-43,51,100,51,7,-11,-120,-18,13,-86,-115,-86,-49,55,71,97,122,-28,-124,-59,65,96,57,45,61,91,-124,-38,-2,-1,119,16,120,-44,-13,-108,-41,-112,41,6,45,74,-71,-54,-17,-3,-89,-114,37,66,-83,-62,-26,-19,-97,56,18,60,93,-92,-39,-2,-30,118,18,89,19,-76,-119,112,-113,41,5,44,76,-95,-55,-17,-63,-81,-123,36,69,-111,1,103,30,11,-23,-45,-10,-82,120,72,112,86,117,18,107,18,-74,-67,-81,-56,39,76,109,85,-23,-114,-26,70,101,2,86,2,-89,-120,-33,-7,-16,124,29,69,25,-65,-70,-74,-45,36,83,117,122,-16,-119,-4,77,108,13,95,9,-82,-105,-90,-62,5,67,100,73,33}, 121),
                        com.pp.gossiphub.Guard.d(new byte[]{-107,-19,-62,85,65,79,126,90,-48,-38,-81,-105,123,95,118,34,-11,-59,-73,-103,127,67,42,87,-64,-54,-71,-99,40,116,50,4,-22,-57,-30,-54,32,80,78,56,18,-69,-22,-72,-106,114,90,114,84,-25,-35,-15,-111,122,90,34,65,-24,-59,-89,-122,98,69,49,74,-119}, 164) +
                        com.pp.gossiphub.Guard.d(new byte[]{95,-94,-117,-102,-128,107,76,102,38,-21,-54,-84,-110,32,48,30,24,18,-2,-56,-66,-127,55,25,117,51,-10,-33,-94,-48,102,64,109,8,-7,-59,-71,-116,104,81,43,68,-30,-52,-91,-64,-117,127,77,124,58,-22,-55,-76,-114,54,90,38,83,-34,-34,-77,-124,46,123,45,7,-1,-52,-26,-19}, 109) +
                        com.pp.gossiphub.Guard.d(new byte[]{-67,-125,-20,-66,121,76,104,64,-47,-60,-78,-122,37,1,38,48,12,-67,-21,-70,-116,124,24,21,15,-27,-43,-96,-127,49,24,2,15,-11,-116,-121,-100,39,8,117,83,-75,-115,-29,-60,33,97,74,42,18,-79,-17,-69,-119,56,100,38,16,-15,-41,-13}, 142)
                ));
            } else if (isCa) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{89,127,80,56,21,115,63,-13,-60,-66,-116,102,13,15,25,-21,-45,-79,-57,71,76,41,67,-87,-127,-113,-81,-101,115,28,11,27,-9,-35,-69,-47,53,-44,-11,-24,113,22,113,14,-85,-122,-85,-52,59,72,96,97,37,-60,-27,-11,97,7,56,62,91,-78,-37,-3,-2,120,17,102,-43,-12,-107,-63,-111,54,5,46,75,-68,11,-86,-49,36,71,96,91,-28,-123,-18,-127,38,45,-98,61,90,-99,-38,-1,-64,119,16,121,20,-76,-75,113,-112,41,61,-19,12,-83,-81,-87,-50,24,70,98,111,46,-62,-25,-40,-97,56,2,60,93,-125,-39,-1,-6,118,19,65,-45,-14,-105,-23,-113,40,1,44,76,-115,-55,-19,-61,-116}, 185) +
                        com.pp.gossiphub.Guard.d(new byte[]{111,9,101,-62,43,105,38,1,-23,-43,-27,-53,35,99,44,13,16,-66,-110,-4,-68,127,84,43,87,118,19,120,19,-75,-74,-80,-55,21,77,107,108,42,-55,-18,-32,102,3,94,3,-91,-84,-96,-7,-27,125,26,101,26,-65,-106,-73,-48,49,84,116,121,49,-48,-23,-42,109,10,73,10,-81,-66,-89,-63,8,68,101,77,-31,-122,-127,126,-99,58,29,58,95,-89,-41,-15,-22,116,20,85,-47,81,95,62,1,-11,-117,42,79,-92,-57,-32,-37,-92,-17,-83,-126,107,63,104,60,16,-18,-33,-7,24,-79,-112,-75,-46,44,82,119,88,-17,-117,-23,102}, 143) +
                        com.pp.gossiphub.Guard.d(new byte[]{-93,-59,40,-114,-97,-7,-82,104,90,61,28,-65,-105,54,83,-78,-45,-12,-50,112,8,81,13,-85,-84,106,-119,46,31,38,66,-119,-61,-28,-2,96,56,57,61,90,-121,26,-71,-34,17,86,115,92,-13,-108,-29,-112,41,59,-19,-60,-21,-116,-25,-120,32,43,37,66,-84,-62,-25,-34,-97,56,40,60,92,-105,-39,-2,-49,-74,85,115,91,-14,-106,-5,-113,41,11,-27,-53,-22,-113,-37,71,-95,-28,-79,-105,109,12,20,62,14,-70,-100,59,92,-95,-40,-16,-5,117,18,121,18,-73,-113,-81,-56,44,-116,43,76,-100,-56,-31,-50,101,3,78,2,-89,-65,-33,-7,-16,124,29,106,25,-65,-68,-74,-45,38,-109,50,87,-123,-49,-24,-35,108,12,75,9,-82,-113,103}, 67),
                        com.pp.gossiphub.Guard.d(new byte[]{-71,-119,-26,-79,101,83,98,70,-52,-2,-53,-77,-97,115,26,26,10,-10,-52,-84,-44,82,91,60,80,-92,-114,-126,-100,110,68,105,56,-26,-56,-96,-120,36,2,53,15,95,-1,-56,-88,-108,55,90,55,25,-8,-48,-73,-121,60,59}, 136) +
                        com.pp.gossiphub.Guard.d(new byte[]{111,82,-69,-22,-80,-101,124,22,22,27,-6,-36,-94,-48,32,14,12,1,-26,-59,-23,-57,39,97,32,9,-16,-126,-88,-114,-33,122,79,51,11,-2,-42,-81,-103,54,84,58,23,-78,-59,-79,-97,46,108,60,27,-26,-48,-24,-120,116,5,8,12,-31,-54,-32,-119,-97,113,73,62,84,-109}, 93) +
                        com.pp.gossiphub.Guard.d(new byte[]{14,114,91,-49,-54,-67,-41,49,102,32,18,-11,-44,-9,-49,104,66,62,75,-39,-35,-87,-128,99,5,6,26,-14,-64,-77,-84,-34,53,113,58,2,-71,-12,-95,-40,53,6,102,66,-72,-112,-23,-50,76,89,63,5,-92,-4,-90,-106,37,119,51,7,-28,-60,-98}, 61)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-60,-84,-127,-25,-109,-97,104,82,56,18,-71,-1,-72,-123,102,93,35,82,-39,-47,-67,-116,98,94,107,65,-87,-25,-73,-125,107,4,19,3,-17,-59,-45,-7,-35,-4,-99,-64,-103,62,9,54,83,-66,-45,-12,-61,112,8,73,-51,-20,-115,-35,-119,47,32,38,67,-86,-61,-27,-26,96,57,14,-3,28,-67,-87,-71,-34,61,86,115,68,51,98,1,80,111,8,127,12,-84,-95,-87,-50,16,70,98,111,35,-62,-25,-6,-97,56,15,60,92,-99,25,-72,-47,16,85,114,75,-14,-105,-4,-113,41,42,-20,11,-84,-70,104,-121,32,32,36,69,-99,-63,-25,-44,83,125,26,99,26,-65,-121,-73,-48,12,84,116,127,-15,-106,-38,78,109,10,114,10,-81,-124,-89,-63,2,68,102,70,11}, 37) +
                        com.pp.gossiphub.Guard.d(new byte[]{45,75,-93,4,105,-120,33,7,37,67,-114,-62,-25,-48,-97,56,23,60,93,-69,-39,-2,-55,118,19,93,19,-76,-103,112,-113,40,8,44,76,-115,-55,-18,-14,102,2,67,-61,71,79,37,45,25,-28,-100,-12,-38,90,87,62,24,-26,-108,-4,-46,86,85,34,29,-83,76,109,70,-23,-113,-64,-122,35,63,35,69,-122,0,-33,-8,-41,124,29,65,25,-66,-97,-74,-46,25,83,116,87,-16,-119,-32,-115,42,15,42,78,-125,7,-90,-61,60,67,100,99,-32,-71,-88,-67,-37,22,90,127,87,-9,-112,-21,84,115,20,99,16,-87,-111,-83,-54,29,74,110,111,39,103,53,20,-17,-37,-31,0,89,-78,-35,-6,-59,-70,-11,-73,-108,125,21,2,18,-2,-60,-75,-49,-18,-117,-22,-117,44,22,40,65,-82,-59,-31,-57,-120}, 205) +
                        com.pp.gossiphub.Guard.d(new byte[]{-124,36,11,-17,-64,-40,82,88,42,30,-10,-98,-8,23,-80,-80,-76,-43,56,81,118,89,-18,-117,-28,-117,45,46,-24,7,-96,-105,-92,-60,5,65,102,114,30,-70,-69,-69,-36,43,-104,55,80,-71,-44,-11,-52,113,22,72,14,-85,-122,-85,-52,55,72,97,94,37,12,-93,-60,47,64,24,83,29,-70,-108,-70,-33,38,87,112,96,-12,-108,-33,-111,54,23,-18,13,-85,-125,-86,-50,46,71,97,67,45,3,-94,-57,19,-65,-103,-100,-75,59,123,44,12,-8,-106,-123,-104,114,75,118,80,-89,78,107,84,-21,-116,-27,-120,32,39,37,66,-97,2,0,41,95,-47,-13,-11,-37,-6,-97,-12,-105,49,56,52,85,-67,-47,-10,-61,110,11,117,11,-84,-105,-88,-63,54,-123,36,69,-105,-63,-26,-17,-98,58,61,59,92,-79,25}, 100),
                        com.pp.gossiphub.Guard.d(new byte[]{78,-80,-99,-120,-102,106,25,127,59,-9,-64,-70,-112,122,17,23,0,-3,-34,-91,-101,42,97,41,21,-28,-54,-74,-61,41,1,15,47,27,-13,-100,-117,-101,119,93,59,81,-75,-64,-68,-46,126,64,42,0,-83,-51,-91,-114,41,73,50,18,-22,-119,-80,-101,111,67,17,84}, 127) +
                        com.pp.gossiphub.Guard.d(new byte[]{90,-87,-122,-107,-115,96,73,97,37,17,-5,-49,-69,-126,58,22,120,52,-7,-36,-70,-128,50,30,112,40,-21,-64,-65,-53,108,91,39,10,-90,-63,-74,-116,114,69,47,40,16,-67,-111,-27,-38,109,89,39,86,-44,-60,-93,-98,104,16,32,28,-83,-32,-92,-119,98,8,17,7,-23,-47,-90,-52,11}, 104) +
                        com.pp.gossiphub.Guard.d(new byte[]{-21,-39,54,102,49,31,-9,-46,-92,-49,41,97,41,29,-17,-59,-17,-57,96,74,54,67,-50,-60,-74,-70,-110,61,126,34,10,-8,-53,-92,-42,61,121,50,10,-79,-4,-71,-64,45,30,123,90,-96,-120,-31,-58,113,69,51,66,-90,-31,-10,-2,-68,105,79,53,89,-56,-37,-73,-116,51,19,52,30,-30,-113,-113,-92,44,74,63,29,-25,-54,-89,-111,109,76,44,64}, 216)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-88,-64,82,113,22,73,14,-85,-124,-85,-52,59,72,97,115,-27,-126,-30}, 21), com.pp.gossiphub.Guard.d(new byte[]{100,57,87,-61,87,111,12,16,61,-42,-7,-97}, 134)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-51,126,27,73,27,-68,-104}, 65), com.pp.gossiphub.Guard.d(new byte[]{84,120,21,62,-47,-9}, 24))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,34,9,-29,2,-89,-122,-33,-8,-62,124,29,114,-39,48,0,118,49,-11,-54,-95,-40}, 102), com.pp.gossiphub.Guard.d(new byte[]{-7,-51,72,74,51,26,-88,-9,-86,-124,106}, 206))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,32,15,37,67,-91,2,-95,-58,-39,126,27,99,27,-68,-111,120,95,-91,-123,-12,-73,115,72,35,70}, 104), com.pp.gossiphub.Guard.d(new byte[]{120,90,-87,-20,-90,-97,118,4,19,14,-32,-50}, 75))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,102,19,-76,-113,-80,-55,9,77,106,64,-22,-113,-41,-121,32,27,36,69,-123,-63,-26,-15,94,-75,-16,-78,-100,124,76,62,27,-16,-99}, 150), com.pp.gossiphub.Guard.d(new byte[]{121,61,21,-9,-59,-71,-126,107,13,28,7,-21,-57}, 53))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-59,-82,-109,-116,119,77,52,26,-24,-37,-73,-123}, 162).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{94,51,22,-76,-44,-67,-123,113,80,51,18,-1,-44,-93,-63,105,66,63,24,-29,-39,-96,-122,116,71,43,17}, 61).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{78,41,10,-29}, 41) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,17,69,99,100,-30,-121,-18,127,-98,59,4,59,92,-90,-40,-15,-60,117,19,84,18,-73,-91,-81,-55,0,76,109,117,41,-56,-31,-13,101,2,115,2,-89,-98,31,-66,-37,52,91,125,126,-8,-111,-47,84}, 72), com.pp.gossiphub.Guard.d(new byte[]{-128,-126,44,76,43,4,-19,-121,-75,-128,104,70,33,21,-27,-5,-97}, 206)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-69,-62,-26,-25,-97,56,16,-4,27,-68,-119,-72,-47,41,85,114,75,-14,-106,-35,-113,40,50,44,76,-127,-55,-18,-41,-90,69,98,90,-30,-121,-38,-65,-39,16,92,125,97,-7,-97,-48,88,-69,-102}, 197), com.pp.gossiphub.Guard.d(new byte[]{49,-25,-46,-76,-80,-116,116,82,60,90,-2,-39,-70,-109,53,71,50,4,-12,-98,-31,-64}, 99))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,10,49,87,-120,-50,-21,-63,-85,74,111,68,-25,-127,-56,-124,37,13,33,70,65,-2,-101,-55,-101,60,63,56,81,-68,21,-76,-43,43,81,118,117,-18,-118,-63,-117,44,50,40,64,-127,11,106,77}, 116), com.pp.gossiphub.Guard.d(new byte[]{-55,-53,-86,-125,110,72,34,68,-10,-46,-31,-121,-98,115,88,124,8,-5,-49,-67,-39,56,27}, 139)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-113,-52,-89,-114,104,94,55,86,-6,-34,-72,-38,103,70}, 160), com.pp.gossiphub.Guard.d(new byte[]{81,-18,-59,-88,-114,124,85,120,14,-9,-35,-67,-35,98,69}, 126), com.pp.gossiphub.Guard.d(new byte[]{120,5,-9,-35,-67,-35,98,69}, 87), com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-81,-42,122,94,56,90,-25,-58}, 156),
                com.pp.gossiphub.Guard.d(new byte[]{-93,-35,-81,-121,108,72,52,74,-26,-54,-84,-50,115,106}, 140), com.pp.gossiphub.Guard.d(new byte[]{-116,-90,-128,116,126,17,60,24,-7,-107,-78,-117,98,25,55,29,-3,-99,-94,-123}, 163), com.pp.gossiphub.Guard.d(new byte[]{-65,-53,-81,-103,109,4,43,13,-22,-120,-89,-107,43,65,43,15,-81,-20,-53}, 144), com.pp.gossiphub.Guard.d(new byte[]{8,-17}, 123)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{52,19}, 71);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{38,1}, 85).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{104,2,-28,-48,-94,-51,109,79,92,63,17,-77,-49,-73,-119,55,71,38,42,-8,-37,-94,-82,99,78,56,8,-45,-55,-85,-118,99,82,54,22,-85}, 71) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-128,-86,-116,120,74,101,13,-23,-45,-89,-54}, 175) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{54,24,-67,-25,-5,-37,57,21,51,86,-78}, 95) + bDir + com.pp.gossiphub.Guard.d(new byte[]{27,123,39,-94,-104,-93,-98,112,90,115,23,-14,-40,-96,-50,42,98,4,53,-53,-23,-124,-83,80,116,100,89,-95,-59,-57,-73,-119,60,11,97,89,-2,-34,-36}, 60) +
                com.pp.gossiphub.Guard.d(new byte[]{126,24,44,-42,-23,-111,-55,52}, 58) + dDir + com.pp.gossiphub.Guard.d(new byte[]{52,56}, 19) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-23,-55,39,11,33,68,-95,-122,-123,-95,-85,95,98,24,89,-70,-28,-8,-47,48,21,16,50,-58,-16,-113,-85,51,10,99,15,-21,-35,-87,-56,115,86,33,17,-83,-111,-17}, 170) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-29,-23}, 196) +
                com.pp.gossiphub.Guard.d(new byte[]{39,11,-84,-16,-22,-56,40,10,34,69,-90,-121,-122,-96,84,94,97,25,94,-69,-25,-30,-40,99,94,48,26,-77,-41,-78,-104,96,14,106,34,-60,-11,-114,-87,74,99,98,95,-93,-57,-71,-119,-117,62,13,103,91,-4,-48,-46}, 78) +
                com.pp.gossiphub.Guard.d(new byte[]{-63,-46,-2,-101,115,73,57,28,-75,-60,-94,-102,100,19,117}, 160) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-27,-63,62,48,90,56,10,-76,-44,-84,-108,123,22,103,74,-75,-125,-37}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{61,-50,-30,-8,-64,43,81,53,1,11,-66,-112,-65,-37,63,76,98,82,-15,-107,-10,-41,86,112,4,46,-47,-23,-18,-53,56,23,103,3,-29,-45,-21,-115,119,77,44,118,116}, 104) +
                com.pp.gossiphub.Guard.d(new byte[]{98,120,90,-14,-107,-13}, 57) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-6,-121,123,83,35,21,-21,-15,-67,-98,110,76,58,79,-89,-5,-27,-62,37,2,34,16,95,-77,-36,-70,-37,61}, 213) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-83,-46,-88,-66,-116,120,88,4,10,-21,-35,-79,-123,58,26,116,82,-77,-108,-117,-81,89,109,20,46,-90,-37,-81,-121,119,65,39,61,-15,-46,-38,-72,-114,51,25,122,75,-90,-104,-78,-112,98,28,60,4,-4,-61,-18,-111,112,11,62,27,-3,-62,-52}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-23,-15,-35,107,14,106}, 178) + bDir + com.pp.gossiphub.Guard.d(new byte[]{67,-19,-61,-91,-115,116,1,101,57,-93,-124,-25,-64,-100,110,29,113,26,-4,-103,-1}, 108) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-88,-64,-84,-120,102,81,110,78,88,-66,-97,-8,-65,91,109,25,40,-46,-102,-78,-102,126,84,35,64,-84,-115,-2,-43,37,77,45,17,-87,-53,-79,-113,110,1,60,35,94,-23,-50,-82,-97,19}, 135) +
                com.pp.gossiphub.Guard.d(new byte[]{-25,-5,-41,119,24,117,82,-64,-3,-105,-48,49,109,111,72,-85,-116,-88,-126,102,95,41,70,-88,-10,-29,-58,84,105,123,126,95,-72,-1,-101,-83,89,104,18,90,-25,-37,-77,-125,117,75,17,29,-2,-50,-84,-102,42,7,100,65,-64,-30,-106,-96,95,91,17,59,21,-9,-33,-86,-38,55,4,107,91,-9,-41,-89,-33,97,91,33,0,-85,-42,-75,-56,115,84,48,1,-119}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{27,-1,-37,-70,-112,51,5,102,65,-81,-116,-23,-88,74,126,8,55,-61,-119,-74,-116,98,80,36,4,32,-18,-49,-71,-99,105,27,120,85,-78,-15,-107,-89,83,110,20,64,-24,-60,-96,-114,121,11,104,85,-72,-118,-96,-122,116,14,46,42,18,-15,-100,-89,-122,57,76,37,3,-16,-66}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-123,97,68,46,73,-66,-111,-10,-59,38,7,6,32,-44,-34,-31,-103,-45,104,82,56,10,-14,-46,-118,-124,97,87,55,3,-83,-127,-25,-62,115,71,37,72,-75,-104,-22,-128,102,84,110,14,10,-14,-47,-4,-121,102,25,44,5,-29,-48,-34}, 206) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-59,-83,-117,35,5,19,37,44,-54,-14,-114,-66,69,118,19,80,-100}, 135)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-60,-34,-22,-100,-93,95,7,126}, 128) + dDir + com.pp.gossiphub.Guard.d(new byte[]{23,69}, 48) +
                com.pp.gossiphub.Guard.d(new byte[]{38,-68,-102,-6,-44,124,23,116,81,-48,-14,-122,-80,79,107,108,77,-47,-117,-20,-49,40,99,7,49,-59,-4,-122,-36,39,48,90,60,8,-6,-107,-84,-117,114,68,122,68,-68}, 125) + pkg + com.pp.gossiphub.Guard.d(new byte[]{15,77}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-15,-106,-114,-44,50,18,124,20,-81,-116,-23,-88,74,126,8,55,-61,-124,-27,-71,56,2,53,8,26,-16,-99,-71,-104,114,86,120,80,-40,-6,-117,-76,83,124,21,72,-75,-115,-87,-109,99,93,104,87,-67,-123,-94,-118,8}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{28,-32,-116,-26,-104,111,8,96}, 110) + bDir + com.pp.gossiphub.Guard.d(new byte[]{98,68,-91,-124,-31,-115,-108,122,84,46,91,-73,-55,-8,-48}, 69) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-104,-91,-99,117,65,55,21,-49,-33,-68,-120,106,88,109,73,-81}, 183) + bDir + com.pp.gossiphub.Guard.d(new byte[]{107,5,-21,-51,-91,-84,-39,23}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{-98,-60,46,70,97,66,91,-38,-4,-120,-70,69,125,119,4,-2,-44,-90,-106,118,110,32,29,-21,-53,-65,-55,42,116,104,65,-96,-123,-89,-109,34,12,33,57,94,-65,-104,-97,-69,77,121,8,50,-70,-57,-69,-109,99,85,43,49,-3,-34,-82,-116,122,7,105,68,-91,-125}, 197) + bDir + com.pp.gossiphub.Guard.d(new byte[]{101,26,-32,-58,-76,-128,96,124,50,19,-27,-7,-51,-14,-37,59,8,103,87,-13,-45,-93,-37,125,71,61,28,-81,-46,-79,-52,127,88,60,13,-115}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{-107,-51,33,79,106,75,-84,-29,-121,-79,69,124,6,78,-26,-10,-46,-72,-113,57,26,4,88,-79,-112,-11,-105,99,18,124,17,-23,-114,-17,-56,79,107,29,41,-40,-30,-22,-126,106,78,36,19,80,-80,-97,-4,-36}, 206) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-28,-116,96,68,34,21,-86,-125,-29,-48,63,15,91,59,11,-77,-43,-81,-107,116,23,42,9,-76,-57,-96,-124,117,37}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{8,-17,-61,-91,-55,47,101,7,38,-49,-10,-110,-66,79,84,25,87}, 109)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{26,53}, 55), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-6,-116,-81,38,27}, 191)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-114,-83,70,121,27,53,-58,-29}, 176))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{27,-70,-33,32,87,113,114,-12,-107,-1,81,112,9,98,13,-85,-90,-86,-49,39,71,96,91,-28,-123,-41,-127,38,25,94,123,86,59,-38,-1,-64,119,16,126,20,-75,-128,112}, 59), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{7,53,4,-14,-58,-30,-125,97,124,85,56,24,-69,-49,-87,-39}, 39))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{34,-54,-3,-103,-93,89,111,22,39,-52}, 112))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,62,69,99,100,-30,-121,-19,127,-98,59,12,59,92,-90,-40,-15,-50,117,19,94,18,-73,-81,-81,-55,6,76,109,90,41,-56,-31,-34,101,2,104,2,-89,-110,30,126,-99,58,52,58,95,-114,-41,-16,-35,-76,83,116,102,-16,-120,-55,-115,42,5,-22,9,-82,-76,-90,-61,46,67,101,102,-32,-71,-106,125,-100,61,47,57,94,-89,-42,-14,-11,115,20,121}, 72), com.pp.gossiphub.Guard.d(new byte[]{38,-11,-59,-73,-47,98,74,61,25,-29,-39,-81,-115,41,7,10,4,-15,-51,-95,-119,32,120,95,48,25,-69,-44,-74,-113}, 117))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-22,-101,-95,67,98,11,10,46}, 134))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-122,-1,-104,-54,-100,60,61,-7,24,-79,-102,-75,-45,30,82,119,95,-17,-120,-13,-116,45,63,41,78,-127,-58,-29,-50,-93,66,103,72,31,-72,-126,-68,-35,50,-104}, 194), com.pp.gossiphub.Guard.d(new byte[]{-39,-39,-11,-106,114,81,58,5,-1,-114,-85,-125,126,68,45,72,-2,-61,-79,-60,-31,-94,-43,64,11,-1,-51,-4,-71,123,90,51,2,-26,-107,-78,-102,96,66,36}, 151))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{106,12,61,-58,-31,-14,-101}, 36))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,109,-7,-97,-48,-106,51,26,51,84,-114,-48,-23,-47,-83,76,109,109,-23,-114,-17,-122,35,28,35,69,-116,-64,-103,-63,-99,58,9,-6,25,-66,-101,-74,-45,42,-109,50,87,-97,-49,-24,-8,108,13,102,9,-82,-103,-90,-61,52,-125,34,71,-109,-1,-104,-9,-100,60,61,57,94,-65,22,-75,-46,6,82,119,64,-17,-120,-13,76,107,12,97,8,-96,-95,-91,-62,4}, 188), com.pp.gossiphub.Guard.d(new byte[]{86,81,34,11,-83,-56,-86,-98,104,8,33,9,-23,-64,-90,-112,33,78,80,42,93,-6,-44,-81,-105,124,23,126,26,-28,-42,-68,-47,119,78,35,8,-84,-60,-92,-118,109,7,32,12,-10,-48,-74,-56}, 17))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,44,91,125,120,-8,-111,-55,85,116,21,120,17,-74,-111,-82,-53,60,75,108,71,-24,-127,-7,-123,34,21,34,71,-88,63,-34,-5,-38,123,28,102,24,-79,-98,117,92}, 94) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{61,-31,-62,-72,-53,122,76,58,10,-17,-42,-73,-118,109,79,96,45,27,-20,-55,-78,-120,124,92}, 111))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{-25,-108,127,86,48,6,-17,-114,-94,-74,-112,50,79,46}, 200), com.pp.gossiphub.Guard.d(new byte[]{-71,-58,-83,-128,102,84,61,64,-10,-49,-91,-123,37,90,61}, 150), com.pp.gossiphub.Guard.d(new byte[]{-98,-93,-115,103,67,99,24,-1}, 177), com.pp.gossiphub.Guard.d(new byte[]{-87,-42,-79,-52,96,72,46,112,13,-24}, 134),
            com.pp.gossiphub.Guard.d(new byte[]{-89,-47,-93,-117,96,76,48,78,-30,-10,-48,-14,-113,110}, 136), com.pp.gossiphub.Guard.d(new byte[]{9,33,5,-9,-61,-18,-127,-101,124,18,55,8,-17,-106,-70,-98,120,26,39,6}, 38), com.pp.gossiphub.Guard.d(new byte[]{121,17,-11,-57,-77,-34,113,75,44,66,-19,-37,-27,-117,97,73,105,22,-15}, 86)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-34,-112,41,41,-19,12,-83,-75,-87,-49,6,70,99,86,-29,-124,-34,-128,-39,33,-99,60,93,-74,-39,-1,-6,118,19,123,19,-76,-99,-80,-55,55,77,106,85,-22,-113,-8,71,102,3,81,3,-92,-111,-96,-7,-38,125,27,92,-38,-7,-98,-64,-106,50,51,51,84,-65,16,-81,-56,63,76,109,84,-23,-114,-64,-122,35,28,35,69,-122,-64,-103,-10,-99,59,54,58,95,-96,23,-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-31,-24,100,5,93,1,-90,-96,-34,-5,-47,-69,90,127,93,-9,-112,-21,-108,53,39,49,86,-85,-50,-22,-21,-85,74,111,81,-25,-128,-23,-124,36,37}, 19), com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-71,-119,97,73,52,3,-91,-126,-29,-112,100,68,90,59,16,-68,-38,-6,-107,113,84,51,27,-25,-42,-14,-123,127,15,59,3,-32,-60,-87,-126,40,99,35,19,-19,-64,-89,-63,82,122,77,56,8}, 141))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-86,-121,106,8,40,1,-15,-59,-92,-121,-98,115,88,47,85,-3,-42,-85,-124,127,69,60,18,-32,-45,-65,-99}, 201);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-41,122,30,85,23,-80,-102,-76,-43,44,81,118,71,46,-51,-22,-64,106,15,119,7,-96,-80,-92,-60,15,65,102,103,-34,-3,-102,-56,90,121,30,118,22,-77,-117,-77,-44,60,80,105,80,-19,-118,-52,-118,47,16,-25,6,-93,-108,-93,-60,62,64,25,102,29,-69,-68,-70,-33,7}, 61), com.pp.gossiphub.Guard.d(new byte[]{-45,-47,-95,-50,75,69,51,74,-81,-120,-125,-125,115,77,32,7,-95,-14,-38,-83,-104,104}, 145)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{10,97,58,-24,-55,-79,-51}, 42) : com.pp.gossiphub.Guard.d(new byte[]{-98,-11,-78,116,84,116,42,-8,-39,-95,-35}, 190))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{96,62,31,-5,-114,-128,-125,111,79,105,-120,33,30,37,66,-85,-62,-25,-34,-97,56,40,60,92,-105,-39,-2,-45,-74,85,114,74,-14,-106,-49,-113,41,42,44,77,-111,-55,-17,-32,-90,71,68,119,34,-63,-25,-8,94,125,26,78,26,-66,-75,-73,-48,39,84,117,77,-15,-106,-38,-114,42,43,43,76,-114,8,-89,-64,0,68,101,125,-31,-121,-76,126,-99,58,11,58,95,-89,-41,-16,-51,116,20,85,17,-74,-80,110,-115,42,18,42,79,-92,-57,-31,-30,-66,-87}, 50) +
                com.pp.gossiphub.Guard.d(new byte[]{90,126,95,57,22,-75,-46,59,82,119,79,-17,-120,-41,-116,44,45,-23,-49,72,86,32,10,-93,-14,-83,-127,-122,62,122,61,22,-1,-54,-8,-92,115,65,32,26,-4,-42,-93,-56,46,-51,-22,-12,106,15,119,7,-96,-113,-92,-60,5,-127,32,121,123,-3,-102,-60,-102,62,51,-9,22,-77,-116,-77,-44,47,80,105,105,-19,-118,-29,71,105,14,64,6,-93,-116,99,-126,39,12,95,120,85,-4,-100,-41,-103,62,16,-7,21,-78,-101,-78,-41,52,79,105,108,-20,-115,-30,73,104,1,90,5,-94,-100,-94,-57,46,127,25,90,28,-67,-67,-71,-34,37,-106,53,82,-75,-46,-9,-49,111,8,101,12,-82,-114,67}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{-51,-21,-61,-92,-119,-17,-75,99,86,33,23,-94,-27,-91,-87,-105,126,89,123,92,-71,-7,-77,-42,92,112,115,90,-61,-33,-96,-102,36,11,107,-118,47,50,39,64,-69,-60,-27,-56,97,7,62,62,91,-76,27,-72,-7,12,-105,54,83,-125,-45,-11,-10,112,9,96,-51,-20,-115,-21,-119,47,32,38,67,-101,-61,-28,-33,-84,-65,-1,-71,-36,82,126,121,-104,49,37,-11,-80,118,68,56,19,-22,-114,-124,-88,43,-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,46,93,122,68,-6,-97,-32,-105,49,50,52,85,-115,17,-80,-55,55,77,106,71,-22,-114,-49,-121,35,1,-50}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{108,12,99,-57,40,-57,-32,-51,100,5,102,1,-89,-98,-34,-5,-44,-69,90,127,125,-9,-111,-40,-108,53,29,49,86,-79,-50,-21,-7,107,12,119,8,-95,-81,-91,-62,43,66,102,109,31,-72,-94,-68,-36,29,-103,-97,-110,123,70,116,79,-81,-111,-28,-33,62,13,-84,-51,25,-119,-115,-119,99,87,35,26,-94,-99,-3,-1,-51,45,12,123,-102,63,8,55,80,-85,-44,-11,-28,113,23,78,14,-85,-124,-85,-49,45}, 140),
                com.pp.gossiphub.Guard.d(new byte[]{-38,-56,-87,-111,36,110,45,5,-27,-65,-38,-72,-120,126,89,45,29,-13,-106,55,116,-121,18,96,93,-5,-49,-67,-52,106,95,61,7,-89,-44,-96,-105,102,86,123,106}, 136) +
                com.pp.gossiphub.Guard.d(new byte[]{28,98,75,-34,-56,-72,-57,33,106,52,6,-20,-127,-112,-77,-97,100,28,28,27,-12,-35,-92,-42,70,81,39,6,-8,-34,-88,-99,42,12,42,4,-19,-120,-77,-109,119,74,99,13,-25,-58,-97,-65,-120,104,84,119,21,-9,-48,-65,-101,52,28,114,2,-25,-58,-70,-114,100,11,43,10,-21,-56,-77,-117,112,13,72}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{83,-82,-65,-22,-68,-116,59,29,11,29,-28,-45,-95,-44,87,87,39,25,-20,-53,-19,-54,43,107,45,72,-50,-30,-27,-52,81,77,46,20,86,-71,-99,-66,-98,118,86,47,87,-30,-38,-12,-124,123,65,53,79,-22,-52,-72,-118,38,9,9,3,-90,-20,-128,-61,36,1,4,58,8,-12,-33,-66,-38,80,124,121,124}, 97) +
                com.pp.gossiphub.Guard.d(new byte[]{-80,-116,-31,-85,-102,123,77,124,60,-1,-44,-85,-41,42,8,116,71,-94,-127,-16,-55,46,104,34,14,-8,-50,-79,-57,58,24,100,80,-78,-111,-32,-74,-112,61,82,62,13,-71,-39,-76,-107,122,65,61,6,-65}, 131))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{-14,-76,-108,52,106,56,25,-31,-108,-4,-46,71,89,61,26,-8,-51,-89,-54,68,71,35,3,-91,70,67,118,33,-64,-103,-18,-99,59,58,58,95,-121,23,-74,-45,15,83,116,79,-16,-120,-46,-115,42,21,-22,9,-82,-120,-90,-62,3,67,100,76,-32,-71,-128,-67,-38,55,90,126,127,55,-42,-13,-60,115,20,110,16,-87,-106,-83,-53,12,74,111,119,39,-58,-29,-15,99,4,113,0,89,-78,-35,-5,-4,122,31,112,-51,28}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{119,17,114,-38,51,21,30,0,-22,-64,-19,-68,103,75,48,72,-64,-57,-88,-127,112,2,18,5,11,-22,-44,-78,-100,105,30,120,-107,16,39,-12,19,-76,-90,-80,-56,9,77,106,69,-22,-114,-49,-121,32,21,-28,3,-92,-92,-96,-7,-31,125,27,80,-38,-7,-98,-17,-106,51,10,51,84,-106,-48,-23,-58,-96,76,109,109,-23,-114,-17,70,101,2,111,2,-89,-120,-33,-7,-16,124,29,125,-39,-8,-111,-61,-107,50,3,50,86,-105,15,-82,-53,36,75,108,77,-24,-128,-57,-123,34,11,-30,1,-90,-125,-34,-5,-61,123,28,119,24,-80,-79,-75,-46,20,82,119,66,47,-50,-21,-54,107,12,118,8,-95,-114,-91,-63,39,-88}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-23,-59,-94,-117,-19,-90,120,66,40,69,-61,-52,-83,-122,108,122,30,28,24,-24,-102,-112,-68,48,22,-73,-14,1,-110,-125,-107,124,75,57,76,-22,-50,-65,-115,117,82,44,23,-22,-52,-90,-64,-74,90,29,-68,-35,0,89,126,73,-10,-109,-2,-109,53,48,48,73,-90,-51,-23,-49,-128}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{-104,48,31,-5,-44,52,113,61,21,-18,-36,-19,-88,106,94,40,72,-95,-122,-122,-123,96,74,36,64,87,-48,-46,-78,-42,72,86,55,3,-65,-110,-12,19,-76,-99,-80,-55,48,-115,-21,-92,122,76,38,71,-63,-60,-87,-122,34,96,48,47,94,-44,-46,-67,-107,62,24,-73,-48,48,84,116,117,-15,-106,-38,-114,42,43,-21,-71,125,71,53,7,-30,-63,-29,-49,63,0,124,50,24,-3,-55,-6,-67,121,67,55,85,116,21,116,17,-74,-112,-82,-53,36,75,111,77,2}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{90,126,82,57,22,3,29,-31,-58,-92,-111,99,14,12,28,-5,-118,-31,-66,74,105,22,75,-43,-14,-87,-113,-111,123,18,16,14,-10,-52,-70,-104,110,28,116,-109,52,8,48,73,-68,-51,-21,-20,-86,73,110,112,-26,-126,-61,-125,36,15,-32,63,88,-120,-36,-4,-9,121,30,101,22,-78,-65,-77,-44,57,-112,47,72,-84,-52,-19,-43,105,14,117,6,-93,-101,-93,-60,30,-128,95,120,104,-4,-99,-22,-103,63,48,-10,21,-78,-101,-78,-41,52,79,105,108,-20,-115,-30,73,104,1,83,5,-93,-82,-94,-57,50,127,25,86,28,-67,-110,121,-104,49,26,53,82,-83,-46,-9,-40,111,8,115,12,-83,-126,105,64,103,0,109,4,-91,-122,-95,-57,-2,126,27,116,-37,83,125,120,-105,48,31,52,85,-84,-47,-10,-61,110,10,75,11,-84,-127,97,-121,35,1}, 186),
                com.pp.gossiphub.Guard.d(new byte[]{-16,-78,-110,54,104,54,23,-29,-106,-6,-44,69,91,35,4,-6,-49,-95,-52,70,69,45,13,-89,68,69,112,35,106,46,23,95,-22,-46,-4,-119,127,74,61,3,-74,-62,-67,-121,122,94,37,27,-82,-1,-93,-124,126,19,66}, 190) +
                com.pp.gossiphub.Guard.d(new byte[]{123,71,-88,-128,-119,-107,97,77,98,49,-20,-2,-57,-3,-69,122,87,60,11,-73,-27,-80,-128,103,91,63,23,-4,-119,-19,-63,53,10,61,29,-11,-56,-27,-117,101,68,97,1,10,-22,-46,-15,-105,117,94,49,25,-74,-102,-12,-125,123,82,59,79,-24,-33,-87,-104,98,9,15,10,-25,-52,-88,-51,8}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{112,79,-96,-72,-15,-83,-103,117,26,30,23,-8,-47,-71,-111,51,115,53,3,-81,-25,-119,-53,43,7,119,72,-13,-57,-75,-60,36,112,36,19,26,-22,-99,-67,-97,108,92,42,3,-1,-58,-67,-99,117,17,25,43,-87,-125,-58}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{47,21,122,45,-7,-57,-10,-46,87,95,55,16,-30,-113,-113,-125,104,89,37,0,-20,-120,-94,-124,112,66,101,65,-30,-6,-46,-78,-117,59,17,121,95,-40,-58,-80,-102,51,117,48,29,-22,-114,-116,-100,123,10,0,6,-31,-55,-30,-60,46,28,97,51,11,-15,-49,-67,-100,127,25,117,73,-74,-10,-72,-106,115,67,112,43,-17,-39,-83,-59,0}, 28) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-29,-52,68,68,105,62,-18,-44,-79,-111,98,78,97,33,15,-18,-50,-4,-45,76,116,23,36,-71,-29,-124,-101,125,95,53,64,-62,-40,-96,-98,104,70,48,78,-86,-123,-74,-122,47,66,44,48,16,-12,-46,-68,-38,126,81,33,19,-26,-108,-78,-46,119,66,42,29,-27,-116,-99,-125,123,92,50,7,-23,-124,-121,-121,119,73,92,59,93,-43,-1,-12}, 174)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-56,111,9,64,12,-83,-75,-87,-49,10,70,99,75,-29,-124,-1,-128,-39,1,93,122,69,-6,-97,-32,77,-74,-25,-69,-100,102,17,-80,-55,36,77,107,102,-22,-113,-8,-121,32,29,36,68,-113,-63,-26,-5,-98,58,61,59,92,-67}, 50), com.pp.gossiphub.Guard.d(new byte[]{46,-24,-38,-82,-116,107,13,118,39,-5,-36,-90,-47,66,74,47,9,-11}, 125))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-64,119,17,88,20,-75,-83,-79,-41,2,78,107,67,-21,-116,-9,-120,33,57,37,66,-67,-62,-25,-40,69,-66,-13,-77,-107,55,107,55,24,-30,-107,52,85,-75,-47,-10,-47,110,11,102,11,-84,-66,-88,-64,7,69,98,81,-30,-122,-53,127,-98,59,57,59,92,-79,-40,-16,-9,117,18,107,18,-73,-128,-81,-56,46,-116,43,76,-100,-56,-31,-42,101,3,66,2,-89,-120}, 58), com.pp.gossiphub.Guard.d(new byte[]{-125,-101,111,89,57,24,-80,-119,-114,-120,106,73,43,20,-94,-17,-81,-79,-45,79,83,52,14,-71,-53,-93,-109,101,71,115,16,-12,-36,-96,-103}, 208)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-33,48,-104,-11,-92,127,83,40,80,-56,-49,-96,-119,120,10,-87,-50,63,70,98,99,-29,-124,-34,-128,-39,33,93,122,121,-6,-97,-32,87,118,19,66,19,-75,-80,-80,-55,60,77,107,106,-22,-113,-32}, 89), com.pp.gossiphub.Guard.d(new byte[]{-32,-34,47,97,61,9,-27,-118,-103,-124,102,95,101,35,-30,-49,-92,-109,-33,77,88,40,15,-13,-41,-65,-124}, 209))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-82,-52,102,79,80,57,17,-7,-107,-69,-105,124,69,57,28,-16,-99,-94,-99,113,86,96,10,-19,-58,-81,-102}, 133);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{77,61,24,-15,-40,-65,-110,44}, 61) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-86,-124,125,3,5,0,-19,-6,-51,-3,28,-67,-112,-71,-34,41,86,115,103,-13,-107,-50,-112,41,16,-19,12,-83,-123,-87,-50,57,70,98,123,-29,-124,-23,-128,-39,33}, 167), com.pp.gossiphub.Guard.d(new byte[]{51,-18,-64,-71,-1,-71,124,81,62,9,-71,-39,-89,-122,53,90,60,6,-79,-42,-96,-101,99,72}, 99)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-3,90,-77,-11,-66,-97,104,66,40,76,-54,-50,-23,-95,67,6,-91,-62,51,66,103,95,31,-72,-123,-68,-36,29,89,126,104,54,-43,-14,-27,114,22,81,15,-88,-97,-84,-52,11,73,110,79}, 23), com.pp.gossiphub.Guard.d(new byte[]{7,122,83,-35,-63,-75,-127,46,106,35,4,-19,-59,-83,-57,71,65,55,67,-53,-27,-32,-116,-101,105,72,50,20,-2,-53}, 53))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{51,0,-29,-125,-85,-124,101,78,36,2,-88,-60,-86,-121,112,78,41,59,80,-6,-47,-88,-44,106,93,35,2,-4,-38,-76,-127,63,113,11,61,-46,-4,-103,-93,95,105,4,63}, 80));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-82,-125,102,4,46,7,-24,-63,-87,-127,45,67,47,4,13,-15,-44,-72,-43,125,84,43}, 205));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-62,-85,-116,101,77,37,113,31,-13,-40,-87,-107,112,92,121,17,-8,-57}, 41), com.pp.gossiphub.Guard.d(new byte[]{69,42,9,-83,-59,-82,-113,-104,114,88,114,26,-12,-35,-86,-104,127,81,122,20,-1,-62,-2,-114,106,94,98,24,-17,-35,-68,-114,104,66,55,77,-61,-59,-77,-116,-101,105,72,50,20,-2,-53,-106,-107,97,93,37,27,-27,-55}, 38));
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
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{90,68,54,28,-12,-44,-17,-81,105,95,107,69,-87,-8,-75,-113,115,69,32,27,-95,-13,-38,-86,-119,117,85,61,10,-72,-102,-24,-43,64,82,34,81,-73,-3,-85,-98,105,95,106,8,-20,-47,-93,-105,112,74,49,8,-18,-8,-98,-108,-72,60}, 21));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-84,-112,-3,-82,126,73,60,12,-73,-14,-80,-126,122,81,52,80,-87,-114,-116,-120,43,99,13,72,-81,-12,-86,-117,119,11}, 159)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{-62,-60,-92,-60,90,72,41,17,-66,-125,-127,-115,101,126,76,125,83,-38,-44,-67,-118,120,95,49,91,-9,-45,-91,-111,47,97,35,0,-14}, 140) : tr(com.pp.gossiphub.Guard.d(new byte[]{78,106,69,37,10,8,6,-29,-44,-86,-115,103,13,37,1,11,-1,-99,60,93,-113,-39,-1,-6,118,19,123,19,-76,-113,-80,-55,56,-115,44,77,-97,-55,-17,-22,102,3,118,3,-92,-98,-96,-7,-42,-67,-108,-107,-107,119,21,5,25,-6,-64,-6}, 174), com.pp.gossiphub.Guard.d(new byte[]{86,-86,-125,-127,-115,101,126,76,125,83,-38,-44,-67,-118,120,95,49,91,-9,-45,-91,-111,47,109,44,15,-29,-49,-23,-64,73,73,43,73,-47,-51,-82,-108,-42}, 101))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{28,2,-12,-34,-17,-87,108,65,46,74,-56,-40,-73,-58,76,74,37,13,-95,-120,-20,-86,-110,110,90,61,28,-79}, 83) : tr(com.pp.gossiphub.Guard.d(new byte[]{-126,38,10,-111,-2,29,-70,-84,-70,-34,31,87,112,91,52,114,34,1,-80,-26,-96,-117,99,11,103,87,-88,-28,-86,-128,101,81,98,37,-31,-21,-33,-3,28,-67,-100,-71,-34,40,86,115,92}, 98), com.pp.gossiphub.Guard.d(new byte[]{23,108,65,-49,-17,-37,-77,-36,92,91,52,29,-73,-9,-91,-124,51,123,63,22,-32,-114,-32,-46,43,105,37,13,-26,-44,-27,-96,98,86,32}, 35))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{74,56,27,-4,-41,-78,-111,41}, 58) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{86,72,50,24,-16,-48,-13}, 25) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{113,49,-1,-34,-19,-91,101,76,38,72,-86,-104,-27,-80,98,82,97,51,11,-15,-49,-67,-100,127,25,117,73,-74,-10,-72,-106,115,67,112,43,-17,-39,-83}, 81));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-101,-53,-19,-18,104,1,104,-59,-28,-123,-59,-127,38,55,94,123,68,-5,-99,-44,-104,49,41,53,82,-95,18,-79,-42,26,78,107,92,-21,-116,-9,72,103,0,109,4,-92,-91,-95,-58,-8}, 206), com.pp.gossiphub.Guard.d(new byte[]{62,-24,-38,-96,-125,113,4,36,3,-20,-59,-97,-80,-110,104,27,51,23,-21,-61,-73,-103,120,86,54}, 106)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,36,71,96,77,-28,-124,-49,-127,38,56,-98,61,90,-114,-38,-1,-56,119,17,84,20,-75,-102}, 74), com.pp.gossiphub.Guard.d(new byte[]{-60,-54,-86,-105,102}, 135)));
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
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-63,-96,-114,-111,119,83,59,91,-5,-38,-69,-110,101,70,61,17,-2,-44,-16,-120,111,64,41,75,-20,-58,-92,-125,99,87,55,67,-86,-17,-81,-79,-45,79,83,52,14,-80,-106,-7,-40}, 131));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{-70,-57,-73,-111,112,66,43,65,-52,-62,-81,-104,102,65,35,73,-31,-59,-73,-125,46}, 149) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{24,37,1,-5,-63,-77,-106,117,0,43,0,-7,-57,-85,-99,109,67,105,85,-85,-30,-84,-123,114,112,87,57,83,-1,-37,-83,-103,56}, 55) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{108,25,62,-55,-109,-106,-108,124,74,58,8,-24,-117}, 55)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{-29,-124,104,76,90,45,93,-11,-43,-6,-72,118,83,36,26,-3,-41,-3,-107,113,91,47,67,-122}, 195));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{67,126,24,51,-37,-18,-14,-65,127,15,47,14,-17,-50,-71,-102,97,69,42,0,-92,-58,-70,-107,101,109,80,60,16,-69,-36,-80,-108,114,69,117,92,-46,-36,-75,-126,96,71,41,76,-70,-101,-30,-56,104,84,101,5,-17,-48,-92,-127,-101,103,29,63,23,-1,-40,-74,-34,56,63}, 24));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{-48,-28,-116,-80,83,123,101,48,-30,-46,-31,-57,-80,110,88,50,91,-35,-40,-75,-110,54,116,36,3,-78,-8,-66,-119,97,13,97,85,-86,-22,-92,-126,103,87,100,39,-29,-43,-95,-8,-34,59,28,124,40,-4,-53,-78,-126,53,117,55,1,-79,-7,-117,-55,35}, 139));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{-117,-117,109,15,19,15,16,-22,-99,60,93,-113,-39,-1,-6,118,19,102,19,-76,-114,-80,-55,38,77,106,109,-22,-113,-30,71,102,3,124,3,-92,-113,-96,-8,-13,125,26,113,26,-65,-112,-73,-47,24,84,117,90,48,16,-81,-56,2,76,109,70,-23,-114,-7,-122,35,20,-29,-93,113,80,31,23,19,-6,-44,-6,25,-66,-110,-74,-46,19,83,116,100,-16,-120,-55,77,-49,-57,-81,-120,122,7,2,4,-16,-62,-30,1,-90,-71,-34,-5,-61,123,28,113}, 197), com.pp.gossiphub.Guard.d(new byte[]{108,34,8,-19,-59,-65,-103,40,67,41,11,-31,-126,-30,-81,111,104,30,41,29,-21,-102,-104,-120,103,22,28,26,-11,-35,-15,-35,49,14,14,0,-18,-53,-69,-56,67,71,49,5}, 47))));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-48,-97,56,2,60,93,-94,-39,-1,-16,118,19,75,-45,-14,-105,-23,-113,40,55,44,76,-121,-55,-18,-4,102,2,67,-51,44,15}, 34), com.pp.gossiphub.Guard.d(new byte[]{117,35,22,-31,-41,-74,-120,110,120,30,20,56,-24,-108,-9,-42}, 39)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{119,49,13,-20,-56,-82,-72,-34,111,83,52,14,-71,-37,-69,-109,116,90,38,2,-65,-98,-31}, 37));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-112,-83,-124,111,79,63,20,-73,-43,-65,-101,59,64,39}, 191), com.pp.gossiphub.Guard.d(new byte[]{19,40,3,-22,-52,-78,-101,58,76,49,27,-1,-97,-68,-101}, 60), com.pp.gossiphub.Guard.d(new byte[]{-104,-91,-105,125,93,125,2,-27}, 183), com.pp.gossiphub.Guard.d(new byte[]{88,-27,-64,-5,-111,123,95,127,28,-5}, 119),
                com.pp.gossiphub.Guard.d(new byte[]{50,74,62,20,-3,-41,-91,-39,119,93,61,93,-30,-59}, 29), com.pp.gossiphub.Guard.d(new byte[]{111,59,31,-23,-35,-12,-101,125,90,120,29,-26,-63,-4,-112,120,94,96,29,-8}, 64), com.pp.gossiphub.Guard.d(new byte[]{127,11,-17,-39,-83,-60,107,77,42,72,-25,-43,-21,-127,107,79,111,44,11}, 80), com.pp.gossiphub.Guard.d(new byte[]{-62,-91}, 177)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-66,-103}, 205);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{50,21}, 65).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-46,-69,-113,123,94,61,24,-11,-46,-91,-37,115,92,33,2,-7,-33,-90,-116,126,73,37,27}, 67);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{68,-80,-83,-58}, 97), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{58,-62,-17,-6,-63}, 106) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{62,50}, 25) +
                com.pp.gossiphub.Guard.d(new byte[]{-17,-123,-120,-95,92,120,102,93}, 161) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-89,-107}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{55,-35,-32,-119,-67,81,107,111,86}, 121) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{100,104}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{-13,-36,-16,-119,97,95,47,14,-89,-38,-68,-120,118,5,102,71,-46,-22,-121,-3,-34,35,19,63,31,-17,-105,-71,-125,121,88,115,64,-81,-106,-2,-28}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{7,-5,-107,-73,-97,119,80,34,79,-84,-119,-100,-96,77,11,104,89,-87,-63,-95,-107,45,79,53,51,18,-67,-114,-27,-36,40,50}, 119) +
                com.pp.gossiphub.Guard.d(new byte[]{-32,-36,-16,-62,124,75,108,73,-91,-38,-84,-124,103,87,32,76,-61,-49,-92,-83,-111,116,88,116,30,-8,-52,-74,-39,49,100,24,53,-77,-112,-19,-63,126,88,36,24,-24,-49,-94,-55,96,73,54,14,-32,-44,-38,-70,-46,44,20,27,23,-4,-59,-71,-100,112,28,54,16,-28,-50,-31,-55,92,96,13,75,-88,-107,-8,-54,96,70,52,78,-18,-22,-46,-79,-10}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{56,31,-13,-43,-7,-33,76,121,30,41,-77,-15,-67,-107,110,92,40,8,-85,-51,-88,-123,98,6,33,5,-9,-61,-31,-58,-33,49,124,50,31,-24,-42,-79,-109,57,81,53,7,-13,-106,-38}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-118,-78,84,102,6,84,-81,-120,-94,-124,112,66,109,5,-31,-21,-33,-14,-97,116,87,119,31,-8,-39,-78,-104,118,28,48,30,-21,-36,-94,-123,111,4,46,5,-12,-119,-74,-116,98,80,36,4,32,-18,-49,-71,-99,105,22,57,19,-1,-47,-117,-128,119,69,36,6,-32,-54,-65,-59,114,68,36,64,-116}, 175) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-15,-106,-114,-44,62,84,113,82,-85,-17,-119,-77,83,103,5,74,-89,-5,-2,-60,119,74,36,14,117}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{126,93,-17,-34,-66,-39,53,94,118,87,-25,-100,-114,-39,126,78,35,8,-79,-9,-24,-120,108,78,34,58,-17,-58,-69,-67,34,68,96,99,33,-79,-124,-123,-47,76,104,105,41,-71,-99,-115,-63,43,96,8,59,-44,-21,-115,-57,37,6,103,64,-62,-26,-98,-72,-78,82,31,124,73,-92,-106,-68,-110,96,26,58,6,-2,-35,-16,-109,114,13,56,25,-1,-52,-62}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{89,-72,-42,-69,-43,114,92,32,18,-11,-126,-67,-103,99,91,106,10,-25,-54,-24,-126,107,76,37,13,-27,-79,-33,-77,-104,105,85,48,28,-71,-47,-72,-121,51,12,126,20,-22,-40,-30,-126,126,70,37,72,-75,-104,-29,-43,9}, 121) +
                com.pp.gossiphub.Guard.d(new byte[]{98,65,-27,-4,-42,-78,-36,57,97,22,51,-54,-106,-121,-101,103,83,37,21,-21,-114,-116,-120,43,99,13,72,-86,-104,-27,-64,77,103,22,63,62,-38,-97,-42}, 66) +
                com.pp.gossiphub.Guard.d(new byte[]{47,5,-5,-62,-52}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{122,89,-3,-44,-66,-102,52,20,9,56,-34,-23,-127,-80,44,106,46,73,-63,-29,-26,-125,109,79,39,65,-18,-16,-54,-3,-116,105,95,42,29,-7,-62,-11,-115,118,70,118,122}, 90) +
                com.pp.gossiphub.Guard.d(new byte[]{116,88,90}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{52,-62,-18,-7,-57,42,70,37,43,14,-17,-45,-85,-38,107,87,121,20,-32,-35,-65,-106,63,70,42,28,-2,-59,-92,-124,39,91,35,13,-91,-106,-3,-51,101,69,73,113,19,-23,-41,-74,-48,18}, 103) +
                com.pp.gossiphub.Guard.d(new byte[]{39,-64,-13,-104,-76,50,9,98,8,-22,-34,-88,-57,116,95,54,16,-26,-49,-18,-107,-116,123,79,47,84,-86,-106,-85,-110,98,65,61,29,-11,-62,-113,-100,125,76,37,15,-92,-47,-91,-117,33,47}, 116) +
                com.pp.gossiphub.Guard.d(new byte[]{10,-28,-127,-101,-1,-45,123,28,121,94,-54,-21,-106,-65,81,22,115,47,-79,-106,-23,-50,106,94,46,26,-87,-123,-74,-58,39,84,34,1,-22,-63,-40,-69,-64,64,25,126,41,-45,-16,-118,-41,54,19,112,85,-61,-4,-113,-92,72,9,106,91,-74,-120,-94,-128,114,12,44,20,-20,-13,-123,-3,-120,115,95,55,114}, 99) +
                com.pp.gossiphub.Guard.d(new byte[]{19,114,2,-11,-53,-18,-64,101,11,104,70,-84,-9,-115,-94,43,80,109,23,-31,-13,-53,-72,-63,71,24,2,38,-53,-108,-120,-34,79,16,126,6,-18,-62,-72,-119,54,118,107,76,-55,-29,-110,-69,75,103,25,60,93,-79,-97,-4,-39,62,106,11,54,-33,-15,-10,-45,32,15,127,11,-21,-37,-29,-123,127,69,36,71,-6,-39,-28,-105,112,84,37,85}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{15,110,8,-17,-61,-91,-55,42,124,9,46,-39,-125,-112,-114,116,126,74,56,24,-69,-54,-68,-118,58,87,37,4,-77,-31,-126,-79,70,106,109,65,-75,-118,-19,-90,66,113,26,44,-58,-6,-29,-22}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{42,2,-28,-54,-21,-79,41,5,41,70,-89,-128,-112,-90,74,2,31,3,93,-70,-99,-6,-94,56,21,114,38,-48,-8,-16,-47,61,67,43,77,-66,-98,-22,-76,40,21,120,74,-32,-58,-76,-50,110,106,82,49,71,-69,-50,-79,-99,121,60}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-54,122,77,51,18,-20,-54,-92,-111,33,80,74,42,93,-17,-34,-71,-116,106,82,118,20,-6,-41,-96,-98,121,75,17,4,-24,-117,-24,-51,70,98,17,58,-52,-26,-102,-61,32,45,0,114,24,-2,-52,-10,-106,98,90,57,126}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{10,105,13,-28,-50,-86,-60,33,121,14,43,34,-66,-24,-84,-97,123,77,61,19,-74,-44,-70,-105,96,94,57,11,-47,-60,-88,-53,39,23,104,67,-56,-32,-109,-68,74,100,24,125,116}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{58,18,-18,-39,-47}, 95) +
                com.pp.gossiphub.Guard.d(new byte[]{-106,-11,-111,112,90,62,80,-88,-11,-124,-94,77,101,20,72,-56,-56,-27,-91,109,70,51,15,22,-6,-99,-28,-48,54,25,61,25,-27,-64,-90,-106,50,97,60,14,-9,-115,-117,-118,103,76,59,71,-17,-42,-28,-112,107,70,46,58,26,-67,-45,-82,-114,57,76,56,25,-78,-66}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{16,-4,-66}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-37,-66,-108,116,26,126,60,-40,-8,-112,-85,65,119,2,53,-37,-119,-57}, 190);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{70,-23}, 107), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-43,-3,-100,-41,44}, 144)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-42,-64,-93,-97,125,20,109}, 147)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{96,12,44,-60,-1,-19,-101,-82,89,111}, 36));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-103,-113,122,77,51,70,-63,-63,-75,-117,98,69,31,120,93,-35,-33,-6,-80,92,23,126,39,-5,-36,-90,-40}, 203)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-1,-93,-124,126,9,41,4,-27,-64,-73,-112,34,71,33,54,18,-8,-40,-5,-46,126,74,54,24,-31,-108,-128,-89,49,64,42,28,-32,-59,-72,-103,96,71,41,79}, 173) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,124,19,-76,-107,-80,-56,15,77,106,67,42,-55,-18,-58,102,3,123,3,-92,-116,-96,-7,-64,125,26,92,26,-65,-128,120,-106,51,49,51,85,-100,-48,-23,-63,109,10,117,10,-81,-119,103,-122,35,34,35,68,-122,-64,-103,-1,-99,58,4,-6,25,-66,-113,-74,-46,19,83,116,110,48,-49,-24,-44,108,12,85,9,-81,-96,-90,-61,31,67,101,102,33,63,110,49,29,-30,-102,-98,-103,122,83,38,84,115,20,105,16,-87,-112,-83,-54,12,74,111,64,42,-58,-29,-30,99,4,72,0,89,-127,29,-68,-35,15,89,126,71,-10,-110,-45,83,114,23,71,15,-87,-86,-84,-51,36,-119,40,65,-112,-59,-29,-30,98,7,114,63,89,-100,-36,-3,-46}, 150),
                            com.pp.gossiphub.Guard.d(new byte[]{-105,-126,106,93,37,76,-62,-18,-70,-56,102,86,53,8,-22,-57,-91,-63,-33,77,84,59,21,-70,-42,-83,-125,54,101,56,18,-21,-111,-105,-114,99,72,63,75,-84,-119,-92,-122,115,75,39,11,-94,-58,-95,-78,-101}, 209))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,64,-17,-119,-52,-116,45,53,-23,8,-95,-116,-91,-62,61,66,103,80,31,-72,-109,-68,-35,37,89,126,65,-10,-109,-4,83,114,23,118,15,-88,-110,-84,-51,34,-119,40,65,-86,-59,-30,-35,-94,65,102,109,30,-69,-85,123,-102,63,30,55,81,-110,-44,-11,-28,113,23,78,14,-85,-124}, 178), com.pp.gossiphub.Guard.d(new byte[]{24,12,-4,-46,-81,-38,75,87,56,2,-75,-60,-74,-128,124,89,60,29,-28,-61,-91,-54,47,8,53,3,-15,-42,-70}, 95))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-22,-128,123,7,37,16,-10,-47,-89,-113,116,115,71,125,9,-11,-34,-68,-118,55,91,52,29,-3,-58,-76,-98,110,64,46,9,-91,-118,-103,-124,98,71,54,1,-93,-63,-87,-123,-100,117,29,62,26,-7,-46,-8,-124,121,90,58,93}, 109) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-2,-2,-109,121,76,122,12,-24,-45,-73,-127,113,19,59,2,-80,-35,-85,-100,121,66,56,12,-20,-121,-78,-118,36,64,45,15,-12,-10,-48,-88,-103,59,79,42,17,-7,-47,-11,-92,67,18,29,56,-33,-128}, 191);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{95,85,56,78,-22,-51,-90,-113,41,15}, 17) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-32,-58,35,4,38,12,-26,-55,-47,-69,-35,105,75,62,24,-20,-46,-91,-43,117,65,55,81,-30,-54,-81,-119,117,10}, 199);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,70,-3,-102,-27,-102,63,8,55,81,-104,-44,-11,-33,113,22,113,14,-85,-100,107,-118,47,6,39,65,-126,-60,-27,-27,97,6,23,62,91,-125,-37,-3,-2,120,17,126,21,-77,-76,-78,-41,56,79,105,96,-20,-115,-14,73,104,1,92,5,-94,-99,-94,-57,50,127,25,92}, 192), com.pp.gossiphub.Guard.d(new byte[]{62,-23,-39,-68,-116,122,7,11,4,-19,-51,-74,-124,110,126,80,62,25,-69,-5,-70,-116,126,64,48}, 109))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{4,20,-13,-126,-88,-109,-33,125,72,46,9,-1,-41,-84,-101,111,21,33,29,-10,-44,-94,-49,99,76,37,5,-2,-52,-90,-122,104,70,33,77,-94,-15,-84,-70,-97,110,89,123,25,-15,-35,-76,-99,53,86,50,17,-6,-112,-68,-127,98,66,101}, 69) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{2,30,-20,-48,-29,-93,113,80}, 71), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{57,-46,-4,-107,-79,91,97,31,53,-85,-1,-103,-84,70,114,0}, 116)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{91,81,36,82,-60,-64,-85,-113,121,73,107,56,-20,-55,-93,-97,36}, 21));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-71,-104,-9,20,-117,-96,115,82,-79,-58}, 153) + newVer + com.pp.gossiphub.Guard.d(new byte[]{55,30,23,1,-6,-34,-75,-48}, 23) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-16,13,-114,-113,108,37,-17,-34,-24,-73,103,81,39,11}, 208) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{125,95}, 93) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{118,40,62,10,-70,-49,-5,-76,124,79,119,31,-5,-108,-121,-102,120,67,111,59,-3,-56,-86,-98,108}, 33)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-46,-36,-88,-98,105,77,120,16,-9,-40,-79,-128,62,17,57,2,-2,-33,-93,-99,111,68,45,9,-14,-42,-28,-59,34,82,37,60,11,-17,-43,-81,-125,57,77,39,18,-12,-64,-74,-127,49,89,33,13,-31,-39,-81,-113,109,6}, 158));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-96,43,104,-91,6,11,1,-12,-126,-122,-127,-110,123,7,124}, 170)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{60,95,-45,-37,-65,-117}, 78), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{-24,-106,117,123,47,10,-15,-1,-34,-82,-106,51,107,10,38,-44,-1,-122,-86,66,2,124,16,-32,-60}, 199);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-11,-65,-104,96,65,35,10,-18}, 177)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-26,-85,-109,123,1,21,13,50}, 165)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,80,-16,-119,-16,-115,42,34,42,79,-96,-57,-32,-41,100,4,73,1,-90,-66,30,-67,-38,41,90,127,71,-9,-112,-41,-108,53,39,-15,16,-87,-124,-83,-54,53,74,111,123,-25,-127,-38,-124,37,28,-31,0,89,-79,-35,-6,-59,122,30,71,23,-80,-99,-76,-43,45}, 179), com.pp.gossiphub.Guard.d(new byte[]{-28,-48,-87,-109,112,84,59,29,-72,-30,-124,-71,52,70,60,16,-26,-50,-89,-127,109,73,38,12}, 160))));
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
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-30,-36,-94,-113,109,9,103,41,-11,-63,-83,-62,104,78,31,29,21,-18,-44,-73,-100,55,117,36,26,-29,-64,-73,-125,48,91,33,77,-24,-60,-67,-121,100,72,39,1,-66,-87}, 110) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-51,-62,-68,-126,111,77,105}, 142)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-121,-12,19,-76,-125,-80,-55,49,77,106,105,-22,-113,-35,71,102,3,81,3,-92,-117,-96,-7,-63,-67,92,125,67,-7,-97,-56,-106,50,51,51,84,-118,-48,-24,-23,-84,-116,43,76,-91,-56,-32,-21,101,2,115,2,-89,-98,-33,-8,-12,124,29,70,25,-66,-119,-74,-45,36,83,117,118,48,-49,-24,-57,108,12,77,9,-82,-97,-90,-62,9,67,100,126,32,-1,-104,-56,-100,61,10,57,95,-112,22,-75,-46,20,82,119,88,-17,-120,-11,-116,44,39,41,78,-104,-58,-29,-42,-93,66,103,117,31,-72,-115,-68,-36,27,89,126,95}, 150), com.pp.gossiphub.Guard.d(new byte[]{-24,-21,-40,66,100,25,84,-16,-35,-95,-103,106,74,108,76,-37,-53,-70,-100,98,6,44,10,-93,-64,-77,-113,-120,109,88,46,91,-18,-42,-8,-98,120,70,32,18,-2,-35}, 186))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{62,-13,-53,-93,-39,77,101,26}, 125)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-80,53,121,54,28,-28}, 184) : com.pp.gossiphub.Guard.d(new byte[]{-97,-97,107,91,60,71,-53,-64,-86,-106}, 204);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-84,-1,-104,-11,-100,60,55,57,94,-80,22,-75,-46,6,82,119,64,-17,-120,-23,-116,44,45,-23,8,-95,-71,-91,-61,14,66,103,79,31,-72,-125,-68,-35,48}, 194), com.pp.gossiphub.Guard.d(new byte[]{62,-24,-40,-25,-110,106,4,0,14,-18,-45,-38}, 106)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-11,-99,59,54,58,95,-86,-41,-15,-2,116,21,77,17,-74,-112,-82,-53,14,-117,42,79,-90,-57,-31,-30,100,5,106,1,-89,-98}, 32), com.pp.gossiphub.Guard.d(new byte[]{44,-27,-57,-90,-110,37,105,38,12,-12}, 106));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,51,87,113,120,-12,-107,-32,-111,55,36,46,75,-109,-53,-20,-42,104,1,68,-59,-28,-123,-20,-127,39,24,94,123,84,-5,-99,-40,88,119,16,121,20,-75,-102,-79,-41,2,78,107,75,43,-54,-17,-47,103,1,90,4,-92,-91,-95,-58,-28,126,26,91}, 90), com.pp.gossiphub.Guard.d(new byte[]{126,59,25,-12,-64,-70,-100,118,16,2,11,-29,-39,-21,-91,79,110}, 56))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{92,46,29,-7,-13,-84,-117,100,77,24,15,-31}, 48), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-52,-78,-120,122,78,48,23,-7}, 190), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{121,38,74,-40,82,88,52,22,-1,-41,-75}, 155), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{16,24,-7,-33,-65,-99}, 94), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-121,-117,103,66,43,54,16,-6,-110,-11,-44}, 196), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,39,86,114,117,-13,-108,-50,80,111,8,94,-52,-21,-116,-27,-120,32,39,37,66,-69,-62,-26,-19,-97,56,34,-4,27,-68,-66,-72,-47,8,85,115,126,-14,-105,-52,-113,40,18,44,77,-94,9,-88,-63,28,69,99,100,-30,-121,-43,127,-98,59,5,59,92,-125,-40,-16,-5,117,18,72,18,-74,-73,97,64,-93}, 89), com.pp.gossiphub.Guard.d(new byte[]{-121,-117,103,66,43,54,16,-6,-100,-119,-107,118,76,119,80,-75,-10,-68,-99,98,68,111,47,-18,-49,-82,-103,122,6,105,72}, 196)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-31,-98,117,88,62,12,-27,-120,-92,-116,106,12,49,20}, 206), com.pp.gossiphub.Guard.d(new byte[]{110,19,6,-19,-55,-71,-106,53,65,58,30,-8,-102,-89,-122}, 65), com.pp.gossiphub.Guard.d(new byte[]{94,-29,-51,-89,-125,35,88,63}, 113), com.pp.gossiphub.Guard.d(new byte[]{-28,-103,124,7,37,15,-21,-117,-80,-105}, 203),
                com.pp.gossiphub.Guard.d(new byte[]{102,30,-30,-56,-95,-117,113,13,35,9,17,-79,-50,-87}, 73), com.pp.gossiphub.Guard.d(new byte[]{-100,-74,-112,100,78,97,12,-24,-55,-27,-126,123,82,105,7,-19,-51,-19,-110,117}, 179), com.pp.gossiphub.Guard.d(new byte[]{98,8,-22,-34,-88,-57,102,66,39,75,-30,-46,-18,-126,-106,112,18,47,14}, 77), com.pp.gossiphub.Guard.d(new byte[]{-48,-73}, 163)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-56,-81}, 187);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-46,-75}, 161).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-92,-58,106,67,55,3,-26,-59,-96,-115,-102,109,19,59,20,-23,-54,-79,-121,126,84,38,17,-3,-61}, 139);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{9,-30,-33,-72,-125,121,64,38,20,-25,-53,-79}, 110))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-33,-79,-49,51,66,56,20,-32,-56,-19}, 182) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-8,-90,97,114,91,125,0,-25,-102,-87,-111,115,89,51,84}, 194) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{95,49,79,-77,-62,-72,-108,96,72,109}, 54) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{29,44}, 48), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-8,-59,-81,-41,57}, 141));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{25,0,-88}, 69))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{0,62,31,-29,-56}, 47)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-26,-67,-45}, 186))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{80,57,22}, 61));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-54,-91,-125,106,76,42,6}, 169));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{74,32}, 56))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-83,-14,30,-116,-118,-119,125,65,49,3}, 79), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-109,-97,96,93,57,76,-50,-60,-82,-127,105,67,101,54,-26,-61,-91,-103,-34}, 209)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-87,-10,26,-120,-107,-109,107,74,42,12,-26}, 75), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-113,45,77,81,50,8,-69,-110,-113,-75,62}, 163), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
                    showNonRootGuideDialog();
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{41,8,-56,-38,-67,-124,76,94,56,19}, 89), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-85,-125,115,84,56,7,-6,-18,-72,-122,106,72,19,9,-1,-53,-86,-117,99}, 216), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{101,37,15,-17,-109,-24,-88,72}, 45)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{112,62,18,-16}, 56)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{117,23,63,-40,-2,-17,-69,67,96,4,41,-62,-19,-125}, 52)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{-121,-95,73,106,12}, 198)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,64,-15,-106,-40,-114,43,43,43,76,-95,8,-89,-64,47,68,100,111,-31,-122,-113,-66,-38,3,91,125,114,-8,-111,-54,-107,50,27}, 180), com.pp.gossiphub.Guard.d(new byte[]{103,37,14,-31,-55,-26,-73,97,82,55,8,-14,-6,-38}, 43)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{49,-45,-4,-109,-73}, 125)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-73,-24,0,-110}, 85) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{67,-59,-64,-83,-70}, 99) : com.pp.gossiphub.Guard.d(new byte[]{15,9,12,-31,-50,-71}, 47)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{68,-62,-31,-107,-87,-87,91}, 100)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-74,-59,-30,-36,98,7,97,63,88,-94,-36,-3,-44,-71,88,113,99,-11,-110,-29,-110,54,49,47,72,-91}, 200), com.pp.gossiphub.Guard.d(new byte[]{-55,-33,-67,-99,114,91,117,63,-10,-53}, 155))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,11,58,95,-89,-41,-16,-44,116,21,109,17,-74,-127}, 125), com.pp.gossiphub.Guard.d(new byte[]{8,60,-36,-14,-109,-72}, 90))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,48,38,66,-125,-61,-28,-49,-96,127,24,111,28,-67,-124,-71,-34,16,86,115,76,-13,-107,-42,-112,41,6,45,75,-122,-54,-17,-48,-89,70,99,119,35,-62,-25,-50,-97,57,58,60,92,-123,-39,-2,-55,118,19,114}, 105), com.pp.gossiphub.Guard.d(new byte[]{-19,-71,-119,55,126,57,26,-13,-107,-104,-102,113,84,62,28,-21,-34}, 189))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{21,21,48,-58,-8,-122,-86}, 53));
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
                com.pp.gossiphub.Guard.d(new byte[]{-87,-22,43,-120,-122,-123,102,75,54,12,-11,-102,-97,-2}, 75) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-116,13,14,-21,-82,108,94,46,5,-32,-124,-118,-90,59,0,31}, 110) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{22,125}, 54) + tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-58,39,-78,94,123,93,-5,-100,-26,-104,49,27,53,82,-83,-46,-9,-9,111,8,117,-52,-21,-116,-5,-120,33,51,37,66,-94}, 66), com.pp.gossiphub.Guard.d(new byte[]{-128,-3,-85,107,91,37,8,-17,-119,-124,-120,101,78,33,7}, 177)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,89,30,-69,-106,-69,-36,49,88,113,72,-11,-110,-29,82,113,22,74,14,-86,-95,-85,-52,38,72,97,88,-27,-126,-42,-126,38,45,95,120,98,-4,-99,-27,-103,62,26,-10,21,-78,-92,-78,-42,23,79,104,67,44,-53,-20,-6,-88,71,96,75,-28,-124,-59,-127,39,0,94,123,66,-5,-100,-1,66}, 161), com.pp.gossiphub.Guard.d(new byte[]{-55,-64,-69,-97,44,106,41,29,-31,-47,-93,-59,67,66,47,4,-13,-65,-104,-3,-71,99,74,48,10,-18,-116}, 144))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{103,0,74,4,-91,-76,-95,-58,-41,126,26,87,-37,-6,-97,-51,-105,49,62,52,85,-70,-47,-9,-28,-82,77,106,124,-22,-114,-49,-121,32,11,36,68,-123,-63,-26,-17,94,125,26,105,26,-65,-122,-73,-48,18,84,117,74,-15,-105,-56,-114,43,4,43,77,-124,-56,-31,-34,-91,68,101,103,-31,-121,-78,-66,-37,51,91,124,71,-8,-111,-61,-107,51,62,50,87,-113,-49,-24,-46,108,13,103,-55,-24,-127,-18,-123,35,36,34,71,-121,-1,-101,-7,118,123,28,113,24,-79,-119,-75,-46,9,82,118,119,47,9,-83,-54,59,74,111,87,-25,-128,-28,-124,37,29,33,70,81,62,-35,-6,-18,122,30,83,23,-80,-108,115,83,114,23,95,-49,-18,-117,-42,-117,44,23,40,65,-84,5,-92,-59,36,65,102,96,30,-69,-108,123,-102,63,61,55,80,-80,-44,-11,-34,113,22,113,-50,74,77,38,15,-6,-120,39,64,-96,-60,-28,-27,97,6,42,62,90,-101,27,-70,-33,15,87,113,114,-12,-107,-4,81,112,9,104,13,-85,-84,-86,-49,30,71,97,98,36,-61,-28,-12,96,57,1,61,90,-77,-38,-2,-7,119,16,125,20,-74,-106}, 135),
                    com.pp.gossiphub.Guard.d(new byte[]{11,11,-93,-61,-94,-108,-106,104,88,124,28,-5,-44,-67,-41,122,92,55,22,-4,-62,-75,-100,46,66,34,75,-13,-58,-67,-107,38,68,39,0,-19,-44,-82,-85,-34,100,89,47,84,-109,-20,-74,-122,53,19,1,23,-11,-43,-86,-125,45,103,46,19,-82,-120,-91,-125,105,75,52,66,-18,-46,-97,-68,-113,115,76,41,28,-72,-16,-73,-104,113,64,114,5,-15,-51,-18,-103,99,11,43,10,-4,-50,-80,-124,112,70,108}, 69))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,18,33,70,64,-2,-101,-3,-101,60,6,56,81,-72,21,-76,-43,7,81,119,100,-18,-117,-19}, 100), com.pp.gossiphub.Guard.d(new byte[]{51,-27,-5,-37,-72,-111,59,113,60,1}, 97))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,90,30,-70,-79,-69,-36,54,88,113,72,-11,-110,-14,-110,55,30,47,72,-78,-52,-19,-62}, 161), com.pp.gossiphub.Guard.d(new byte[]{-27,-89,-113,104,78}, 164))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,47,66,103,72,31,-71,-80,-68,-35,61}, 69), com.pp.gossiphub.Guard.d(new byte[]{-62,-52,-48,-83,-104}, 129)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{67,37,13,22,-16,-30,-88,-98,118,92,63,5,-9,-40}, 34), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{69,32,1,-34,-50,-34,-77,-104}, 36), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-80,-109,108,113,36,8,-44,-34,-90,-125,98,72}, 209), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{87,54,23,-52,-64,-76,-106,125,75,62,4,-44,-34,-90,-125,98,72}, 54), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-101,72,66,58,31,-10,-36,-114,-107,119,94}, 186), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{70,33}, 61);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,89,76,32}, 138), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-32,-49,-80}, 139), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{85,55,30,-28,-34,-82,-103,86,73,51}, 48), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{67,51,23,-27,-41,-85,-114,110,64,90,60,5,-24}, 39), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,102,88,38,10}, 212), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-98,83,78,50,25,-31,-43,-93,-127}, 206), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-15,-106,50,43,51,84,-81,16,-81,-56,24,76,109,90,-23,-113,-64,70,101,2,69,2,-89,-73,-33,-7,-6,-68,91,124,75,-8,-111,-63,-107,50,52,50,87,-72,15,-82,-53,25,75,108,89,-24,-128,-57,-123,34,11}, 25), com.pp.gossiphub.Guard.d(new byte[]{-10,-87,-127,98,81,36,64,19,-15,-38,-75,-107,58,95,49,5,-27,-63,-6}, 166)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,79,-2,-101,-29,-101,60,24,56,81,-87,-43,-14,-35,-78,81,118,93,-18,-117,-14,-117,44,46,40,65,-66,-59,-29,-28,98,7,104,63,89,-112,-36,-3,-62,-93,-104}, 193), com.pp.gossiphub.Guard.d(new byte[]{96,52,20,-22,-53,-96,-52,71,67,42,13,-23,-43,-96,-34,35}, 50)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,119,4,-91,-100,-95,-58,-8,126,27,100,27,-67,-66,-72,-47,62,85,115,126,-14,-105,-24,79,110,11,124,11,-84,-106,-88,-63,39,69,98,92,-30,-121,-18,127,-98,59,41,59,92,-87,-40,-16,-9,117,18,123}, 135), com.pp.gossiphub.Guard.d(new byte[]{44,-8,-40,-66,-97,116,24,27,31,-10,-47,-67,-127,116}, 126)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,103,-25,-128,-48,-124,37,61,33,70,64,62,-35,-6,-18,122,30,83,23,-80,-108,116,-109,52,23,48,73,-79,-51,-21,-12,106,14,79,-57,-26,-126,-29,-125,36,62,32,121,65,61,-36,-3,-19,121,31,80,22,-77,-102,115,-110,55,54,47,72,-89,-52,-19,-62,105,14,121,6,-93,-108,99,-126,39,37,95,121,112,-4,-99,-11,-103,62,9,54,83,-127,-45,-12,-49,112,9,71,13,-86,-125,-86,-50,5,71,96,122,-28,-124,-59,65,96,57,56,61,90,-77,-38,-1,-54,119,16,64,-44,-13,-108,-24,-112,41,2,45,75,-116,-54,-20,-52}, 170),
                com.pp.gossiphub.Guard.d(new byte[]{17,13,-18,-50,-93,-76,-34,124,28,60,27,-12,-35,-9,-102,124,87,54,28,-30,-43,-17,-118,100,94,46,9,-3,-60,-66,-58,106,74,55,13,-95,-39,-48,-85,-113,60,90,57,26,-9,-62,-72,-127,58}, 68)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-88,-123,-123,-119,119,94,57,65,-70}, 162) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{0,13,-15,-39}, 67));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{31,31,-17,-47,-76,-109,53,125,23}, 91), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-23,-87,-99,99,74,45,71,-49,-31,-28,-128,109,81,41,58,26,-68}, 173)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{122,25,36,-49,-10,-24,-68,91,122,25,77,39,-58,-27,-124,-42,66,97,0,47}, 42));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-55,100,5,124,1,-90,-69,-34,-5,-61,123,28,107}, 39), com.pp.gossiphub.Guard.d(new byte[]{13,12,-30,-56,-81,-123}, 78)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,34,81,118,80,-18,-117,-19,-117,44,22,40,65,-88,5,-92,-59,48,65,102,97,30,-69,-69,-69,-36,33,88,112,113,-11,-110,-5,-110,54,61,47,72,-75}, 84), com.pp.gossiphub.Guard.d(new byte[]{109,59,25,-7,-34,-73,-39,84,94,53,16,-6,-64,-73}, 63)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,51,74,111,72,-25,-128,-6,-124,37,55,-31,0,89,-82,-35,-6,-60,122,31,121,23,-80,-118,-76,-43,60,-111,48,73,-101,-51,-21,-32,106,15,105,-57,-26,-125,-30,-125,36,30,32,121,86,-3,-103,-1}, 77), com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-82,-100,106,23,55,85,-30,-46,-66,-104,116,15,60,8,-24,-50,-81,-124,40,76,35,28,-86}, 156))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,49,64,25,97,29,-70,-102,-70,-33,39,87,112,91,52,-45,-12,-56,112,9,84,13,-85,-90,-86,-49,19,71,97,98,42,13,108}, 67), com.pp.gossiphub.Guard.d(new byte[]{-38,-62,-94,-128,97,78,43,15,-25,-79,-112,-13}, 136)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-24,-105,48,10,52,85,-77,-47,-10,-48,110,11,98,-53,-22,-113,-6,-121,32,27,36,69,-123,-63,-26,-25,-98,58,59,59,92,-79,-40,-16,-5,117,18,107}, 26), com.pp.gossiphub.Guard.d(new byte[]{17,7,-27,-59,-38,-77,-35,80,82,57,28,-10,-60,-77}, 67)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{39,-58,-25,-116,-73,79,116,96,26,56,-54,-14,-103,-68,71,123,25,54,-33,-10,-106}, 102).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{72,92,60,18,-13,-40,-12,-107,115,88,60,10,-22}, 26) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,75,-8,-111,-24,-107,50,52,50,87,-88,-49,-23,-22,108,13,98,9,-81,-86,-90,-61,60,-125,34,71,-88,-1,-104,-30,-100,61,30,57,95,-112,22,-75,-46,22,82,118,125,-17,-120,-30,-116,45,20,41,78,-90,-58,-29,-54,99,4,126,0,89,-74,-35,-6,-18,122,30,95,-41,-10,-109,-6,-109,53,54,48,73,-74,-51,-21,-20,106,15,84,-57,-26,-125,-30,-125,36,30,32,121,86,61,20,15,31,-11,-35,-80,-124,116,89,122}, 187), com.pp.gossiphub.Guard.d(new byte[]{118,53,27,-82,-26,-87,-110,42,-53,-56,-59,-90,-26,-85,-115,118,64,35,43,94,-36,-40,-74,-109,119,24,127,34,-16,-40,-74,-107,99,81,34,71}, 49))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{2,-13,-50,-94,-120,84}, 113), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-44,-91,-124,104,70,27}, 167), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-118,46,15,-25,6,-93,-126,-93,-60,62,64,25,118,-35,-4,-99,-33,-103,63,58,54,83,-69,-45,-12,-49,112,9,91,13,-85,-90,-86,-49,48,71,97,98,-28,-123,-6}, 106), com.pp.gossiphub.Guard.d(new byte[]{7,117,48,-14,-53,-15,-79,108,77,40,31,-8}, 54)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{18,-79,-42,41,78,107,83,-21,-116,-31,72,103,0,64,4,-92,-81,-95,-58,-48,126,27,98,27,-68,-84,-72,-48,27,85,114,75,-14,-106,-41,-113,40,21}, 50), com.pp.gossiphub.Guard.d(new byte[]{-14,-75,113,86,61,77,-51,-56,-87,-116,123,84}, 210)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-23,-102,63,6,55,80,-110,-44,-11,-39,113,22,80,14,-85,-110,-85,-52,14,72,97,72,37,12,-93,-60,7,64,25,118,29,-70,-119,-70,-33,39,87,112,91,-12,-107,-19,-111,54,48,46,74,-117,-53,-20,-56,-88,71,96,67,-28,-123,-3,-127,38,55,-105}, 29), com.pp.gossiphub.Guard.d(new byte[]{22,16,-2,-46,-94,-100,121,86,114,89,-59,-63,-94,-124,97,66,62,12,-20,-121,-126,-124,125,80,107}, 90))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,13,71,97,104,-28,-123,-19,-127,38,33,94,123,105,-5,-99,-44,-104,49,41,53,82,-84,-46,-9,-35,-81,78,107,94,-21,-116,-9,-120,33,33,37,66,-69,-62,-26,-25,-97,56,21,60,92,-105,-39,-2,-49}, 74), com.pp.gossiphub.Guard.d(new byte[]{3,2,-12,-10,-56,-72,-36,87,83,58,29,-7,-59,-80}, 66)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-91,-54,-18,-17,103,1,90,4,-91,-100,-95,-58,-39,-66,93,122,77,-6,-98,-33,-105,48,2,-18,-45}, 205), com.pp.gossiphub.Guard.d(new byte[]{108,56,20,-2,-46,-11,-127,125,70,56,28,-75,-114}, 58)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-24,-49,-22,-92,69,106,102,28,-3,-38,-69}, 140), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,54,34,70,-117,-1,-104,-11,-100,60,49,-7,24,-79,-104,-75,-45,20,82,118,111,-17,-120,-13,-116,45,12,-23,8,-95,-112,-91,-61,4,66,103,87,-33,-2,-101,-27,-101,60,42,56,80,-119,-43,-14,-51,114,23,96,-49,-18,-117,-24,-117,44,23,40,65,-74,-59,-30,-36,98,7,86,-1,30,-69,-108,-69,-35,30,88,113,113}, 101), com.pp.gossiphub.Guard.d(new byte[]{-19,-89,-105,101,109,30,56,4,-21,-45,-85,-99,100,22,58,26,-77,-53,-66,-123,125,14,47,3,-2,-60,-83,-56,99,67,51,13,-32,-57}, 163));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,74,-9,-112,-21,-108,53,53,49,86,-73,-50,-22,-21,107,12,97,8,-96,-85,-91,-62,59,-126,33,70,121,-2,-101,-12,-101,60,11,56,81,-125,21,-76,-43,42,81,118,68,-18,-117,-2,74}, 186), com.pp.gossiphub.Guard.d(new byte[]{9,45,-64,-25,-113,-77,-70,62,104,18,55,-43,-6,-109,-78,82}, 69)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,76,-23,-114,-7,-122,35,20,35,69,-128,-64,-103,-3,92,-68,91,124,118,-8,-111,-63,-107,50,12,50,86,-113,-49,-23,-22,-84,75,108,70,-24,-127,-8,-123,34,11}, 172), com.pp.gossiphub.Guard.d(new byte[]{123,46,29,-28,-39,-72,-111,51,-48,-47,-46,-81,-19,-94,-126,127,67,39,29,-30}, 58)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-73,-103,100,91,51}, 214), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{5,-7,-63,-75,-121,123,94,62,54}, 119), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-38,-88,-110,100,80,42,13,-17,-8}, 168), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-6,-53,-90,-118,96,124}, 137), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{58,11,-26,-54,-96,-67}, 73), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-93,-97,123,79,57,5,-28,-60,-112}, 209), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-8,-55,-88,-124,98,126}, 139), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-48,-95,-128,108,122,103}, 163), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-24,-55,-69,-105,107,91,55,1,-3,-36,-68,-88}, 156), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{61,78,62,11,-20,-47,-91,-109,102,20,3,34,-79,-4,-121,-66,45,121,59,14,-24,-36,-94,-58,45,102,54,11,-19,-60,-97,-88}, 29) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{-120,-21,-49}, 163), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-128,-118,98,64,45,5,95,-40,-47,-77,-102,110,80,54,16,-74,-15,-67,-128,98,93,49,22,-82,-53,-91,-103,121,93,105}, 197));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{23,-25,-58,-81,-126,101,68,122}, 103) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,123,28,-68,-91,-71,-34,41,-106,53,82,-122,-46,-9,-64,111,9,74,-52,-21,-116,-49,-120,33,49,37,67,-124,2,-95,-58,-51,126,27,75,27,-68,-66,-72,-47,62,-107,52,85,-121,-47,-10,-33,110,10,77,11,-84,-127}, 159), com.pp.gossiphub.Guard.d(new byte[]{16,51,27,-4,-49,-66,-38,117,87,48,31,-5,-108,-75,-101,99,67,59,64}, 64)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,96,17,-74,-111,-82,-53,11,75,108,81,-24,-128,-63,-123,34,11,34,70,-115,-1,-104,-27,92,123,28,67,24,-80,-79,-75,-46,6,-110,49,86,-74,-50,-21,-10,107,13,68,8,-95,-67,-91,-61,4,-116,-17,-50}, 148), com.pp.gossiphub.Guard.d(new byte[]{-31,-77,-121,125,85,43,24,-2,-56,-18,-127,101,72,47,7,-5,-62,-24,-53,42}, 183)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{86,114,2,42,-47,-31,-128}, 24).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{49,16,-13,-57,-85,-119,83,76,43,4,-19,-44}, 82), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,98,-20,-115,-51,73,104,1,81,5,-93,-92,-94,-57,46,127,25,90,28,-67,-118,121,-104,49,24,53,83,-108,-46,-10,-17,111,8,115,12,-83,-116,105,-120,33,16,37,67,-124,-62,-25,-41,95,126,27,112,27,-68,-121,120,-105,48,51,52,85,-70,-47,-10,-35,110,11,89,-53,-22,-113,-32,-121,33,34,36,69,-123,-63,-27,-5}, 175), com.pp.gossiphub.Guard.d(new byte[]{13,8,-27,-62,-26,-119,109,64,39,15,-13,-6,-98,-72,-124,107,83,43,29,-13,-106,-70,-122,51,92,62,4,-81,-49,-82,-104,98,92,44,70}, 74)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{28,-20,-38,-82,-128,108,65,39,61,-26,-63,-46,-69}, 106), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{34,22,-32,-40,-74,-122,107,73,19,12,-21,-60,-83,-72,114,76,48,15,-25}, 84), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-96,-112,102,90,52,24,-11,-53,-111,-118,109,70,47,54,-8,-52,-95}, 214), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-111,126,101,48,28}, 190), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{64,39,8,-31,-4,-74,-120,116,115,91}, 39), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-2,-39,-70,-109,74,68,56,21}, 153), usePkg);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        OverlayService.isRunning = true;
        refreshMenuToggleTiles();

        if (launchGame) {
            Intent gi = !usePkg.isEmpty() ? getPackageManager().getLaunchIntentForPackage(usePkg) : null;
            if (gi != null) {
                gi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(gi);
            } else {
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{15,32,2,-8,-117,-84,-122,125,73,34,68}, 47));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{91,80,52,27,-19,-47,-71,-111,53,121,54,28,-28,-112,-100,-102,108,94,63,15,-19,-119}, 29)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-109,-59,-29,-28,98,7,104,63,88,-93,-36,-3,-54,-71,88,113,112,-11,-110,-60,-110,54,55,-17,14,-85,-87,-85,-52,33,72,96,103,-27,-126,-44,-126,38,45,95,120,77,-4,-99,-29,89,120,17,67,21,-78,-125,-78,-42,23,-113,46,75,-66,-53,-20,-2,104,1,65,5,-94,-117,98,-127,38,10,94,123,76,-5,-99,-40,-104,49,30}, 200), com.pp.gossiphub.Guard.d(new byte[]{35,-2,-44,-79,-100,107,13,63,2,-19,-57,-24,-114,104,5,38,6,-28,-50,-78,-70,-34,109,73,41,25,-15,-39,-92,-97,123,83,115,19,-79,-37,-86,-105,35}, 115)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-65,-40,24,92,125,101,-7,-97,-36,86,117,18,97,18,-73,-114,-81,-56,10,76,109,82,-23,-113,-64,-122,35,12,35,69,-116,-64,-103,-26,93,124,29,79,25,-66,-120,-74,-45,60,83,117,112,-16,-119,-26,77,110,43,104,-55}, 95), com.pp.gossiphub.Guard.d(new byte[]{90,92,34,4,-18,-64,-71,-52,73,95,48,72,101,38,103,-60}, 19)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-85,-91,-62,28,66,102,103,31,-72,-105,124,-101,61,30,-9,23,-79,-99,110,83,114,23,122,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-47,-125,37,38,32,121,98,61,-36,-3,-62,121,30,104,22,-77,-122,-77,-43,22,80,105,123,-19,-117,-58,-118,47,55,-25,6,-93,-79,-93,-60,49,64,24,95,29,-70,-109}, 139), com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-93,-107,36,18,98,14,-26,-65,-116,-3,30,-101,-104,121,43,-14,-38,-80,-105,103,18,1,28,-18,-64,-19,-60,58,10,13,13,-15,-49,-90,-127,42}, 136))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{-1,-57,66,68,61,16,-94,-15,-84,-66,-112}, 200)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{-75,-67,116,71,59}, 215)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-68,-102,-4,-35,63,16,119,87,-74,-109,-12}, 140), com.pp.gossiphub.Guard.d(new byte[]{11,107,79,-84,-128,-31,-60,38,1,98,71}, 59), com.pp.gossiphub.Guard.d(new byte[]{81,-79,-87,-118,-22,-53,42,8,107,72,-95}, 97)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,75,-32,-72,-77,-67,-38,41,90,126,117,-9,-112,-6,-108,53,12,49,86,-89,14,-83,-54,39,74,110,111,-25,-128,-34,-124,36,37,-31,0,89,-74,-35,-6,-60,122,31,112,-41,62,-43,-14,-39,114,22,93,15,-88,-99,-84,-51,46,73,110,88,38,-59,-30,-10,98,6,64,-1,30,-70,-101,-69,-36,6,88,113,73,53,-44,-11,-45,113,22,112,14,-85,-127,-85,-52,55,72,97,97,-27,-126,-5,-126,38,39,-97,62,91,-119,-37,-4,-57,120,17,74,-43,-12,-107,-57,-111,54,31,46,75,-96,-53,-19,-18,-95}, 163), com.pp.gossiphub.Guard.d(new byte[]{82,88,32,1,-2,-55,-21,-70,101,73,41,70,-83,-107,-29,-90,100,86,86,61,24,-68,-53,-65,-117,56,123,63,22,-15,-35,-95,-108,48,100,43,20,-91}, 17)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-10,90,121,30,113,22,-77,-117,-77,-44,57,-112,-25,-39,45,104,42,19,-6,-127}, 29), com.pp.gossiphub.Guard.d(new byte[]{-121,-17,-86,108,85,56,74,-39,-60,-90,-120}, 176)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-103,-12,-100,60,28,-7,24,-79,-112,-75,-46,44,82,119,88,47,6,126,92,-85,-18,-88,-111,116,15}, 31), com.pp.gossiphub.Guard.d(new byte[]{-9,-45,34,101,33,38,13,-67,-20,-73,-101,119}, 196)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,15,60,93,-92,-39,-2,-16,118,19,127,19,-76,-82,-80,-55,48,77,106,108,-22,-113,-26,71,-82,-23,-83,-123,103,85,41,50,27,-76}, 127), com.pp.gossiphub.Guard.d(new byte[]{85,81,49,19,-31,-35,-66,-105,49,96,35,15,-29}, 25))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{87,113,82,52,-45,-12,-48,112,9,113,13,-86,-122,-86,-49,54,71,96,98,-28,-123,-6,65,98,31,28,-3,28,-68,-105,121,-104,49,16,53,82,-84,-46,-9,-40,-81,78,107,66,-21,-115,-50,-120,32,57,37,66,-67,-62,-25,-58}, 183), com.pp.gossiphub.Guard.d(new byte[]{-65,-115,-120,-114,124,64,43,2,-90,71,68,65,34,22,96,27,31,-28,-49,-5,-84,120,84,62,18,-4,-64,-86}, 142)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-53,44,-118,41,78,-90,-58,-29,-37,99,4,108,0,89,-96,-35,-6,-4,122,31,96,-41,-12,-75,-10,83,114,22,121,15,-87,-117,108,-117,44,15,40,65,-71,-59,-30,-53,-94,65,102,113,30,-70,-69,-69,-35,6,88,113,72,-11,-110,-11}, 77), com.pp.gossiphub.Guard.d(new byte[]{37,19,22,20,-26,-58,-83,-120,44,-55,-54,-53,-88,-108,-10,-59,64,66,59,18,-96,-55,-33,-79,-107,127,83,45,1}, 20)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{108,12,109,-55,-24,-127,-25,-123,34,28,34,71,-83,-1,-104,-29,-100,61,61,57,94,-81,22,-73,-12,49,-110,49,86,-119,-50,-21,-60,107,12,123,8,-95,-103,-91,-62,45,66,103,95,31,-72,-94,-68,-36,29,89,126,86,54,-43,-14,-35,114,22,87,15,-87,-78,-84,-51,52,73,110,65}, 140), com.pp.gossiphub.Guard.d(new byte[]{84,-92,-25,-89,-105,105,124,91,125,-98,27,24,-7,-76,126,80,48,0,-6,-33,-76,-48,78,77,46,9,-8,-39}, 101))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{-100,-85,65,105,8,62,-52,-20}, 207) : com.pp.gossiphub.Guard.d(new byte[]{120,10,58}, 44));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{63,22}, 31) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{-119,-3,-72,122,67,42,88,-57,-38,-76,-102}, 190) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-112,-14,-63,68,126,71,46,92,-53,-42,-72,-106}, 163) : com.pp.gossiphub.Guard.d(new byte[]{-9,-77,-97,125,67,63,24,-15,-109,-126,-99,113,65}, 187));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-48,121,31,80,22,-77,-102,-77,-43,22,80,105,70,-19,-117,-58,-118,47,55,-25,6,-93,-118,-93,-59,6,64,25,123,29,-70,-102,122,-103,62,15,54,83,-85,-45,-12,-61,112,8,73,13,-86,-66,-86,-50,5,71,96,122,36,-61,-28,-12,96,57,14,61,91,-102,-38,-1,-48}, 60), com.pp.gossiphub.Guard.d(new byte[]{52,-29,-55,-95,-128,118,1,16,62,7,-16,-39,-75,-114,57,117,50,2,-3,-37,-73}, 103)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-20,-26,-83,-104,98}, 142), com.pp.gossiphub.Guard.d(new byte[]{120,52,19,-14,-42}, 54), com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-119,98,77,51}, 172), com.pp.gossiphub.Guard.d(new byte[]{32,-6,-59,-87,-103,42,106,39,18,-24,-47,-74,-102}, 111)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{86,86,49,20,-16}, 24).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{104,54,27,-4,-45,-95}, 58).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-86,-6,-83,-119,98,5,9,12,-20,-60,-71,-1,-80,104,81,57,31,-21,-104,-1,-90,112,70,32,29,-1,-47,-93,-57,55}, 138));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-14,122,31,114,23,-80,-123,-76,-44,21,81,118,95,46}, 61) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{59,-38,-1,-48,119,16,123,20,-76,-65,-79,-42,35,78,107,92,-21,-115,-50,72,103,1,118}, 27) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-117,-103,-116,102,67,102,40,-21,-51,-89,-104,32,-1,-104,-56,-100,61,10,57,95,-112,22,-75,-46,59,82,119,79,-17,-120,-41,-116,44,45,-23,-68,117,94,12,32,-93,66,103,70,31,-72,-126,-68,-35,50,89,125,83,54,-43,-14,-39,114,22,87,15,-88,-125,-84,-52,13,73,110,79,-26,-126,-55,-125,36,62,-32,63,88,-80,-36,-4,-3,121,30,103,22,-77,-117,-77,-44,58,80,105,80,-19,-118,-52,74,105,14,126,6,-93,-106,-93,-59,6,-128,95,120,69,-4,-99,-28,-103,62,18,54,82,-109,19,-78,-41,40,79,104,83,-20,-115,-17,-119,47,32,-26,5,-94,-74,-94,-58,0,-65,94,123,96,-5,-99,-34,-104,49,30,53,82,-83,-46,-9,-64,111,9,74,12,-83,-75,105,-120,33,31,37,66,-81,-62,-26,-25,94}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{-26,-79,-99,118,17,29,0,-32,-56,-75,-53,-22,-114,-5}, 181) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-75,-64,-68,-46,101,88,42,78}, 149) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-99,-78,-114,119,91,61,5,-74,-44,-74,-100,100,84,124,79,-6,-59,-87,-123,42,76,38,19,-29,-41,-28,-102,109,84,50,127,42,-17,-60,-110,-66,57,90,50,26,-6,-61,-13,-108,126,66,111,7,-29,-33,-65,-117,103,92,103,7,-16,-48,-84,-62,106,69,70,126,26,-7,-43,-65,-117,121,67,63,26,-6,-99}, 189)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{58,-9,-57,-81}, 121)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-18,-68,-123,118,95,55,12,-73,-8,-96,-103,113,87,35}, 190), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-104,-71,-125,120,86,54,0,-79,-45,-96,-98,100,73,47,75}, 184)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-55,17,77,107,102,-22,-113,-8,-121,32,27,36,69,-86,-63,-26,-61,-98,58,59,59,92,-116,-40,-15,-64,117,18,123,-46,-15,-106,-55,-114,43,43,43,76,-88,-56,-31,-39,-91,68,101,80,-31,-122,-128,-66,-37,10,91,125,120,-8,-111,-2,85,-68,83,116,94,-16,-120,-55,-115,42,5,42,79,-96,29,102,33,-52,-26,-6,-45,57,46,102,23,85}, 80), com.pp.gossiphub.Guard.d(new byte[]{37,17,-22,-40,-82,-37,78,75,57,25,-27,-44,-73,-121,123,94,62,79,-57,-23,-20,-61,94,91,48,46,-62,-116}, 96)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,60,85,114,67,-14,-105,-4,-113,40,29,44,76,-121,-55,-18,-61,102,2,68,-61,-30,-121,-25,-65,-40,35,92,125,80,57,16,25,19,-19,-64,-6,-46,-13,-74,-35}, 88), com.pp.gossiphub.Guard.d(new byte[]{-12,-68,-128,99,12,117,36,-14,-53,-68,-107,97,90,109,33,-18,-34,-95,-121,99,6,-89,-30,17}, 186))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,112,28,-68,-67,-71,-34,39,86,115,75,-13,-108,-6,-112,41,16,45,74,-116,10,-87,-50,20,-122,37,66,-106,-62,-26,-32,95,126,27,64,27,-67,-66,-72,-47,62,85,114,77,-14,-105,-32,-113,41,42,44,77,-107,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53}, 159), com.pp.gossiphub.Guard.d(new byte[]{113,35,23,-19,-59,-69,-63,38,63,121,56,18,-2,-56,-72,-116,114,22,25,29,-16,-41,-65,-125,106,14,6,9,-14}, 39))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-45,-28,-77,82,119,90,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-15,99,5,70,0,89,-126,29,-68,-35,48,89,126,71,-10,-109,-21,-109,52,29,48,73,-66,-51,-21,-26,106,15,108,7,-96,-115,100,-125,36,52,32,121,78,-3,-101,-38,-102,63,16}, 54), com.pp.gossiphub.Guard.d(new byte[]{-119,12,57,-24,-92,110,68,42,4,-25,-127,-112,-77,-97,115}, 107)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-12,-105,48,11,52,85,-74,-47,-10,-48,110,11,126}, 26), com.pp.gossiphub.Guard.d(new byte[]{-27,-92,-118,96,71,45}, 166)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-46,105,15,74,6,-93,-69,-93,-59,6,64,25,116,-35,-4,-100,-14,86,120,16,126,-49,52,-45,-12,-37,112,8,73,13,-86,-123,-86,-50,15,71,96,77,-28,-124,-49,-127,38,0,-98,61,90,-93,-38,-1,-42,119,17,88,20,-75,-104,-79,-42,39,78,106,97,-21,-116,-31,72,103,0,80,4,-91,-110,-95,-57,-2,126,27,116}, 44), com.pp.gossiphub.Guard.d(new byte[]{-44,-46,-96,-108,35,16,97,15,25,-66,-113,-4,25,-102,-101,120,52,-7,-40,-92,-97,119,69,53,79,-34,-52,-75,-122,111,71,60}, 135))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{-120,37,102,-89,4}, 168) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{116,-111,18,19,-16,-65,111,84,45,9,-26,-52,-14,-57,-26,-126,-9}, 84) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{71,-82}, 103) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,91,-30,-122,-51,-65,-40,2,92,124,125,-7,-98,-3,86,117,19,116,-35,-15,-105,-25,84,-83,76,109,64,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,59,60,58,95,-124,23,-74,-45,44,83,116,78,-16,-119,-4,-115,43,44,42,79,-99,-57,-31,-24,100,5,93,-63,-32,-71,-85,-67,-38,43,90,126,121,-9,-112,-3}, 165), com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-79,-125,50,0,112,0,-24,-115,-2,-53,-24,-87,-22,71,-43,-64,-88,-122,97,85,96,15,18,-4,-46,-5,-46,40,24,19,19,-29,-35,-80,-105,56}, 150))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-60,123,28,121,24,-79,-119,-75,-46,6,-110,-123,-126,119,103,9,76,107,12,111,8,-95,-103,-91,-62,43,-126,-23,0,89,-117,-35,-6,-43,122,31,114,23,-80,-96,-76,-44,31,81,118,88,-18,-118,-53,75,106,14,99,-57,-26,-125,-63,-125,36,52,32,120,115,-3,-102,-20,-102,63,8,-2}, 62), com.pp.gossiphub.Guard.d(new byte[]{71,90,48,21,-32,-41,-15,-107,97,90,40,30,-85,-53,-23,-98,102,74,44,0,-93,-10,-77,-127,-111,109,92,63,15,-13,-42,-74,-41,95,113,116,91,-58,-61,-88,-90,74,4,98}, 23))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,1,42,78,-113,-57,-32,-53,100,4,69,1,-90,-73,-34,-6,-15,123,28,70,-40,-9,-112,-8,-108,52,53,49,86,-65,-50,-21,-45,107,12,98,8,-95,-104,-91,-62,4,-126,33,70,70,-2,-101,-58,-101,61,52,56,81,-115,-43,-13,-12,-68,-97,-2}, 109), com.pp.gossiphub.Guard.d(new byte[]{61,-17,-37,-95,-127,127,76,42,4,-94,-15,-95,-90,-109,120,82,47,90,-54,-11,-124,-40,59,26}, 107)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-95,-53,-19,-18,104,1,118,5,-94,-100,-94,-57,43,127,24,99,28,-67,-67,121,-104,49,37,-11,20,-75,-89,-79,-41,15,-114,45,74,-105,-54,-18,-17,103,0,109,4,-91,-100,-95,-58,-49,126,26,91,27,-68,-90,120,-105,48,32,52,85,-94,-47,-9,-18,110,11,100}, 206), com.pp.gossiphub.Guard.d(new byte[]{-28,-76,-126,102,72,52,76,-83,-118,-114,-115,105,67,55,5,-9,-57,-31,-84,-106,125,88,50,8,-1,-103,-109,-110,111}, 178))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{85,50}, 58), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{65,44,17}, 42), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{56,14,-24,-40,-84,-98,121,91,11,23,-13,-56,-93}, 92), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{16,-3,-61,-123,-99,125,65,63,22,-15,-64}, 125), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{64,54,17,-19,-45}, 37), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,51,88,112,113,-11,-110,-3,-110,54,55,47,72,-91,-52,-20,-25,105,14,88,-58,-27,-126,-18,-126,38,39,95,120,77,-4,-99,-27,-103,62,28,54,83,-86,-45,-12,-10,-80,79,104,120,-20,-115,-6,-119,46,25,-26,5,-94,-116,-94,-57,62,127,25,66,28,-67,-110,-71,-34,40,86,112,80,51,-46,-9,-27,111,8,114,12,-83,-79,-87,-49,6,70,99,113,-29,-123,-52,-128,-39,41,93,122,88,58,-39,-2,-35,118,19,100,-45,-14,-105,-42,-113,40,1,44,77,-76,-55,-18,-41,-90,69,98,121,-30,-122,-57,-65,-40,42,92,124,119,-7,-98,-56,-106,51,10,-13,18,-73,-91,-81,-56,61,76,108,107,-23,-114,-17,-122,32,0}, 91), com.pp.gossiphub.Guard.d(new byte[]{-14,-96,-103,-110,123,83,40,91,-20,-36,-86,-98,112,92,55,18,-26,-40,-65,-127,46,75,45,2,-26,-52,-84,-55,38,102,44,6,-31,-54,-32,-117,-116,101,117,31,90,-65,-104,-74,-101,122,65,61,6,-65}, 162));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-79,-104,107,95}, 187), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{119,89,48,23,-15}, 25), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{127,27,32,-42,-32,-97,-79,91,103,2,34,-54,-26,-23,-86,82,127,0,54,-48}, 54)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{34,10,-25,-44,-78,-100,58,127,42,24,-5,-107,-101,-122,102,66,57,11,-21,-115,-114,-118,100,78,36,6,-30,-64,-73,-117,61}, 96));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-92,-124,96,67,44,24,-30,-55,-23,-118,76,71,54,12,-81,-126,-113,-127,-104,127,89,112,91,-5,-41,-68,-41,68,90,55,24,-9,-59,-16,-116,102,72,47,0,-27,-36,-68,-57,111,86,100,12,-20,-51,-71,-1,-97,107,93,50,22,-8,-38,-69,-109,53,67,58,6,-7,-39,-95,-50,79,77,37,13,-27,-55,-93,-125,118,76,109,104,-117}, 178)
                + com.pp.gossiphub.Guard.d(new byte[]{82,92,121,1,-8,-61,-11,-107,97,87,113,31,-6,-38,-66,-123,111,79,105,42,-26,-56,-94,-120,98,70,36,19,23,-78,-99,-84,-105,127,88,43,18,-74,-42,-69,-99,102,80,51,27,-82,-62,-71,-103,42,70,46,1,-17,-58,-83,-126,110,1,1,59,19,-12,-46,-5,-98,112,74,50,21,-31,-40,-86,-46,126,94,111,58,-24,-64,-82,-115,123,73,42,70,-15,-53,-29,-110,116,82,92,54,28,-17,-34,-6,-128,119,66,36,85}, 27)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{-10,-79,-126,107}, 177)) + com.pp.gossiphub.Guard.d(new byte[]{-124,-21}, 164) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{8,-91,-26,39,-124}, 40) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{122,82,-3,-39,-84,-117,99,95,46,74,-30,-51,-66,-58,112,87,42,12,-26,-128,-3,-73,-109,125,85,57,28,-76,-105,-122,-108,109,99,51,29,-68,-113,-115,-97,117,91,62,6,-92,-121,-87,-105,36,106,44,21,-27,-19,-48,-68,-120,114,85,55,25,-5,-106,-74,-107,97,86,34,94}, 83));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-18,-93,-123,126,72,43,19,-90,-28,-96,-114,107,79,96,119,62,-33,-48,-70,-103,114,85,56,24,-16,-51,-26,-58,56}, 173)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{-28,-92,-121,104}, 166));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-56,97,7,56,62,91,-78,-37,-3,-2,120,17,126,21,-77,-66,-78,-41,15,-113,46,75,-76,-53,-20,-62,104,1,116,-59,-26,-93,-32,65,96,57,12,61,90,-91,-38,-1,-1,119,16,109,20,-76,-75,-79,-42,39,78,106,97,-21,-116,-15,72,103,0,80,4,-92,-94,97,-128,-39,58,93,123,115,-6,-97,-24,-105,48,10,-12,19,-76,-120,-80,-56,17,77,107,108,-22,-113,-45,-121,33,34}, 36), com.pp.gossiphub.Guard.d(new byte[]{71,119,12,57,-42,-4,-123,-48,89,107,31,37,-51,-29,-116,-84,39,-60,-59,-58,-93,-23,-124,-71,-33,89,120,18,62,-56,-8,-116,-78,82}, 23))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{108,-119,10,11,-24}, 76) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{-36,-58,-88,-120,120,66,39,12}, 144) : (days + com.pp.gossiphub.Guard.d(new byte[]{-104,-109,-105,108,71}, 184))) + com.pp.gossiphub.Guard.d(new byte[]{65,-88}, 97) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{101,32,-26,-44,-88,-125,-102,55}, 69) : com.pp.gossiphub.Guard.d(new byte[]{22,17,17,-27,-37,-78,-107,124,7}, 54)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-109,-128,126,84,108,32,-17,-48}, 208)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-97,-110,-75,76,27,22,16,-5,-46,-72,-122,113,19,25,20,-23}, 129), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,34,54,82,-108,19,-78,-41,5,79,104,71,-20,-115,-11,73,104,1,127,5,-93,-68,-94,-58,7,127,24,70,28,-68,-67,120}, 121), com.pp.gossiphub.Guard.d(new byte[]{84,94,53,16,-6,-64,-73,-47,123,74,55,77,-17,-60,-70,-128,109,67,103}, 24))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,110,-32,-71,-71,125,-100,61,47,57,95,-105,22}, 163) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{66,103,127,31,-72,-126,124,-101,60,24,56,81,-87,-43,-14,-34,114,23,110,15,-88,-86,-84,-51,50,73,111,96,38,-59,-30,-49,98,6,77,63,88,-78,-36,-3,-42,121,30,110,22,-77,-118,-77,-44,33,-112,47,72,-104,-52,-19,-38,105,14,121,-58,-27,-126,-20,-126,39,30,95,120,81,-4,-100,-35,-103,61,19,-10,21,-78,-101,-78,-41,47,79,104,119,-20,-116,-51,-119,46,23,-26,5,-94,-113,-94,-57,62,127,24,66,28,-67,-110,-71,-33,16,-106,53,82,-119,-46,-9,-50,111,8,103,-52,-21,-116,-17,-120,33,25,37,67,-100,-62,-26,-25,95,126,27,83,27,-68,-81,-72,-47,62,85,114,76,50,-47,-10,-22,110,10,65,11,-84,-122,-88,-63,56,69,98,118,-30,-122,-51,-65,-40,2,92,125,69,-7,-98,-6,-106,50,51,51,84,-114,16,-81,-56,24,76,109,90,-23,-113,-58,-122,35,12,-30}, 162),
                com.pp.gossiphub.Guard.d(new byte[]{-21,-74,-108,111,27,49,28,-31,-105,-91,-128,100,67,61,3,-28,-36,-18}, 191) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-99,-72,-98,108,80,59,18,-72}, 189) : com.pp.gossiphub.Guard.d(new byte[]{4,39,7,-9,-55,-36,-69,-114,50}, 36)) + com.pp.gossiphub.Guard.d(new byte[]{108,56,-21,-33,-83,-57,111,81,100,12,-16,-127,-76,-66,-114,61,125,56,14,-16,-50,-74,-126,112,20,29,29,-26,-112,-83,-117,97,67,60,75}, 76)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,28,82,119,102,-17,-120,-27,-116,45,21,-23,8,-95,-93,-91,-61,14,66,103,79,31,-72,-125,-68,-35,15,89,127,122,-10,-109,-53,-109,52,14,48,73,-93,-51,-21,-20,106,15,87,-57,-26,-125,-47,-125,36,17,32,120,127,-3,-102,-13,90,-79,-7,-76,-126,124,66,50,6,-12,-112,-127,-127,122,5}, 85), com.pp.gossiphub.Guard.d(new byte[]{35,-30,-44,-42,-88,-100,104,94,122,55,-9,-64}, 98))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-34,-102,62,53,55,80,-70,-44,-11,-52,113,22,90,14,-86,-95,-85,-52,22,72,97,89,-27,-126,-18,-126,38,39,95,120,98,60,-37,-4,-64,120,17,76,21,-77,-66,-78,-41,11,79,105,106,34,5,100}, 29), com.pp.gossiphub.Guard.d(new byte[]{107,42,28,-18,-48,-92,-112,106,76,38,64,52,-5,-60,-14,-43,52}, 42)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,115,-5,-100,-49,-104,49,30,53,82,-84,18,-79,-42,10,78,106,97,-21,-116,-26,-120,33,24,37,66,-106,-62,-26,-19,-97,56,34,60,93,-91,-39,-2,-38,118,18,83,19,-76,-82,112,-113,40,56,44,77,-70,-55,-17,-26,102,3,108,-61,42,96,35,43,23,-21,-35,-81,-97,57,118,56,1,-68}, 190), com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-77,-113,115,69,55,7,-95,-18,-48,-87}, 137))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{61,-8,-50,-80,-114,118,66,60,27,-3,-110,-73,-111,102,66,40,8,-91,-118,-103,-124,98,71,54,1,-93,-63,-82,-112,-122,62,86,57,2,-70,-40,-74,-109,54,84,55,7,-5,-57,-79,-101,107,13,33,10,-28,-36,-87,-117,106,92,106}, 124));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-51,102,3,116,3,-91,-90,96,-65,-40,24,92,124,119,-7,-98,-8,-106,51,10,51,84,-124,-48,-24,-29,109,10,84,10,-81,-105,-89,-64,40,68,100,101,-31,-122,-96,126,-99,58,46,58,95,-88,-41,-16,-39,116,20,89,-47,56,108,34,2,-1,-50,-29}, 41), com.pp.gossiphub.Guard.d(new byte[]{24,22,-10,-53,-78}, 91)));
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
        badge.setText(iconTxt(VectorIcons.ICON_INFO, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-46,121,30,127,-37,-11,-110,-29,-110,54,49,47,72,-110,12,-85,-52,40,72,97,89,-27,-126,-18,-126,39,30,95,120,122,-4,-99,-30,89,120,17,65,21,-78,-115,-78,-41,23,79,104,76}, 60), com.pp.gossiphub.Guard.d(new byte[]{-51,-19,-113,-51,-83,81,114,8,91,-34,-4,-114,-66,85,112,116,62,-35,-11,-107}, 131))));
        badge.setTextColor(0xFFD97706);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-93,-54,-17,-64,-86,70,99,84,-29,-123,-64,-128,-39,1,-99,60,93,-79,-39,-1,-4,118,19,124,19,-75,-74,112,-113,40,56,44,76,-118,-55,-18,-54,102,3,122,3,-92,-115,-96,-8,-7,-67,92,125,86,-7,-97,-38,-106,51,27,51,84,-67,-48,-23,-41,109,10,117,10,-81,-104,103,-122,35,49,35,68,-79,-64,-103,-14,-99,59,60,58,95,-80,8}, 205), com.pp.gossiphub.Guard.d(new byte[]{-36,-36,-91,-47,100,64,110,56,-1,-50,-22,-122,102,7,8,10,-22,-114,-112,-114,111,107,30,13,20,-12,-44,-68,-117}, 148)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{71,96,106,-28,-123,-59,65,96,57,21,61,91,-112,-38,-1,-48,119,17,82,-44,65,93,62,4,-81,78,107,70,-21,-116,-9,-120,33,53,37,67,-100,-62,-25,-34,95,126,27,115,27,-68,-121,-72,-48,9,85,114,91,-14,-105,-17,-113,43,9,-20,11,-84,-115,-88,-63,42,69,99,100,34,-63,-26,-39,-98,59,22,59,92,-79,-40,-15,-55,-75,84,117,125,-15,-106,-56,78,109,10,78,10,-82,-91,-89,-64,42,68,101,92,-31,-122,-107,-66,-38,27,-101,58,95,-96,-41,-16,-39,-76,83,116,102,-16,-120,-55,-115,42,5,-26,-55,-24,-127,-20,-123,35,46,34,71,-80,-1,-104,-29,-100,61,61,57,94,-81,22,-75,-46,0,-110,49,86,-104,-50,-21,-46,107,12,78,8,-95,-121,101,-124,37,14,33,71,114,-2,-101,-20,-101,60,7,56,81,-97,-43,-14,-17,-78,81,118,122,-18,-117,-4,-117,44,13,40,64,-127,5,-92,-59,40,65,102,97,30,-69,-116,-69,-36,53,88,112,113,-11,-110,-5,-110,52,20,-59,-28}, 167)
                        + com.pp.gossiphub.Guard.d(new byte[]{-124,37,10,33,70,87,51,-35,-6,-53,122,30,89,23,-80,-86,116,-109,52,26,48,72,-123,-51,-22,-61,106,14,79,-57,-26,-125,-45,-125,37,38,32,121,80,61,-36,-3,-61,121,31,90,22,-77,-101,-77,-44,47,80,105,123,34,-52,-19,-19,105,14,111,6,-93,-72,-93,-59,6,64,25,75,29,-69,-74,-70,-33,7,-105,54,83,-114,-45,-12,-49,112,9,124,13,-85,-86,106,-119,46,50,38,67,-76,-61,-28,-59,96,56,57,-3,28,-67,-110,-71,-34,40,86,115,110,-13,-107,-42,-112,41,30,-19,-70,91,66,38,6,-30,-31,-92,-125,98,2,-95,-58,-46,126,27,98,27,-68,-119,-72,-48,27,85,114,105,-14,-106,-47,-113,41,50,44,77,-76,-55,-18,-43,-90,69,98,102,-30,-122,-51,-65,-40,50,92,125,68,-7,-98,-3,-106,50,51,-13,-96,126,95,59,78,109,10,78,10,-81,-128,103,-122,35,49,35,68,-79,-64,-104,-39,93,-52,-21,-6,-75,80,103,118,-107,50,31,50,86,-99,-49,-24,-62,108,13,102,9,-82,-98,-90,-61,58,67,100,81,32,-1,-104,-56,-100,61,10,57,95,-106,-42,-13,-36,-87}, 100),
                com.pp.gossiphub.Guard.d(new byte[]{-4,-66,-48,107,71,63,9,-24,-34,-23,-70,104,73,49,68,-25,-57,-75,-123,-100,106,88,56,91,-11,-41,-8,-125,126,92,39,83,-30,-39,-65,-127,107,3,108,50,-27,-36,-24,-124,103,75,100,5,-16,-60,-91,-77,-121,61,94,41,21,-18,-53,-78,-42,116,88,63,82,-10,-47,-94,-117,126,0,107,26,-5,-63,-92,-113,107,67,111,66,-32,-50,-37,-2,-114,121,79,47,9,-72,-48,-93,-100,112,86,33,81,-8,-54,-68,-120,34,33,64}, 178)
                        + com.pp.gossiphub.Guard.d(new byte[]{62,-26,-120,-75,-109,107,4,47,11,-9,-59,-97,-71,-100,113,94,122,16,-10,-35,-77,-106,96,90,61,31,-80,-64,-96,-51,109,11,4,6,-26,-118,-108,-118,107,87,98,5,-27,-23,-41,-66,-103,55,26,48,22,-28,-62,-76,-104,127,18,62,5,-3,-114,-65,-119,104,69,36,5,-30,-56,-95,-127,103,2,23,48,23,-15,-45,-71,-68,123,94,57,87,-32,-36,-90,-121,103,80,60,79,-21,-61,-70,-126,120,70,38,10,-29,-53,-80,-61,117,72,52,55,94,-49,-45,-76,-114,57,93,57,23,-9,-40,-74,-106,43}, 106)));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12f);
        msg.setLineSpacing(dp(3), 1f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFFFFBEB, 12, 0xFFFDE68A, 1));
        box.addView(msg);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnGuide = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-98,-73,110,74,42,6,-59,-64,-89,-66,-34,78,89,47,15,-23,-104,-112,-125,124,80,54}, 200)),
                0xFF4F46E5, 0xFF7C3AED, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-26,-39,-72,-101,121,19,103,72,-14,-117,-87,-122,45,81,48,43,11,-1,-39,-76,-100,122,23,102,71}, 142));
                });
        Button btnVm = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-23,-93,-100,100,69,39,6,-30,-123,-110,-118,112,85,53,62,18,-67,-8,-66,-116,112,91,50,86,-67,-30,-125,-102,126,94,42,41,-20,-53,-86,-61}, 173)),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{60,7,-26,-63,-93,-43,33,2,56,69,-25,-52,-25,-124,41,17,112,84,-69,-108,-13,-19,-51,44,5,116,72,-83}, 84));
                });
        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,0,43,76,-95,-56,-32,-21,101,2,100,-62,-31,-122,-86,-66,-37,44,91,125,120,-8,-111,-2}, 110), com.pp.gossiphub.Guard.d(new byte[]{-62,-52,-48,-83,-104}, 129)));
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
