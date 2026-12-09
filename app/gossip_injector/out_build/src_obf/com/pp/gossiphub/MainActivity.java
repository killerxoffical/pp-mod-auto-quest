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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-6,-34,40,99,35,6,-92,-111,-14,-45,54}, 202));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{88,-80,-122,-127,-127,96,2,115,80,77,-88}, 104));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{52,-42,-10,-6,-92,90,123,7}, 122).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-99,-67,95,29,29,33,-62,-8}, 211) : com.pp.gossiphub.Guard.d(new byte[]{112,14,47,43}, 34);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{37,3,115,54,-12,-45,-17,-36,61,30,125}, 21);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{83,60,1,-30,-39,-65,-122,108,94,41,5,-5}, 52);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{46,-25,-44,-75,-116,116,3,10,0,-14,-3,-47,-81}, 105);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-12,-35,-91,-111,112,83,50,31,-12,-61,-31,-119,98,95,56,3,-7,-64,-90,-108,103,75,49}, 29);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-111,-80,-33,82,117,12,91,120,57,122,-41,87,86,32,26,-28,-44,-16,-94,97,73,108,59,-21,-57,-83,-117}, 193);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{2,32,-63,-7}, 80);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{-115,-11,-54}, 188);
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
    private final Runnable realtimePollTask = new Runnable() {
        @Override
        public void run() {
            if (!realtimeWatcherActive || isFinishing()) return;
            if (!catalogSyncInFlight) {
                syncOnlineCatalogInternal(false);
            }
            ui.postDelayed(this, 12000L);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{28,-11,-57,-85,-105,111,67,53,9,16,-16,-27}, 104),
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
        if (!Guard.verify(this)) {
            new AlertDialog.Builder(this)
                    .setTitle(com.pp.gossiphub.Guard.d(new byte[]{51,26,-3,-56,-82,-110,110,64,120,33,-13,-57,-67,-107,123,82,49,27,-25,-62,-94}, 96))
                    .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-61,-37,-75,-111,126,84,112,27,-31,-115,-70,-114,120,64,46,30,-90,-60,-76,-109,34,72,46,43,27,-6,-50,-78,-114,96,22,119,38,-7,-47,-78,-127,116,16,43,1,-6,-62,-89,-123,104,76,103,7,-21,-64,-29,-117,111,83,75,63,17,-16,-101,-82,-111,125,23,57,19,-14,-38,-79,-104,113,67,110,61,-36,-117,-122,-95,88,7,7,53,-49,-115}, 150))
                    .setCancelable(false)
                    .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-57,-39,-87,-85}, 130), (d, w) -> finish())
                    .show();
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                getWindow().setStatusBarColor(0xFFF1F5F9);
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }
        } catch (Throwable ignored) {}
        buildRootUi();
        runSplashTransition();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Guard.verify(this)) {
            finish();
            return;
        }
        renderGameCatalogCards();
        renderHomeLastUsedGame();
        refreshChecks();
        refreshMenuToggleTiles();
        verifySavedLicenseRealtime(false);
        checkPendingOtaPopups();
        if (!Guard.isAdminBuild()) {
            realtimeWatcherActive = true;
            ui.removeCallbacks(realtimePollTask);
            if (dashboardView != null && !catalogSyncInFlight) syncOnlineCatalogInternal(false);
            ui.postDelayed(realtimePollTask, 12000L);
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
            if (isFinishing() || dashboardView != null) return;
            authView = buildAuthScreen();
            authView.setVisibility(View.GONE);
            rootHost.addView(authView, 0);
            dashboardView = buildDashboard();
            dashboardView.setVisibility(View.GONE);
            rootHost.addView(dashboardView, 0);
            refreshChecks();
            syncOnlineCatalog();
        });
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{99,2,81,-36,-25,-98}, 51));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-121,-112}, 167) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-5,-44,-67,-41,84,90,59,0,-26,-44,-94,-49,93,88,37,31,-17}, 123));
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
            if (isFinishing() || dashboardView == null) return;
            if (isAccountLoggedIn()) {
                if (authView != null) authView.setVisibility(View.GONE);
                dashboardView.setVisibility(View.VISIBLE);
                animateViewFadeSlideIn(dashboardView, 8, 280L, 0L);
            } else {
                dashboardView.setVisibility(View.GONE);
                if (authView != null) {
                    authView.setVisibility(View.VISIBLE);
                    animateViewFadeSlideIn(authView, 12, 320L, 0L);
                }
            }
            AlphaAnimation fadeOut = new AlphaAnimation(1f, 0f);
            fadeOut.setDuration(350);
            splashView.startAnimation(fadeOut);
            ui.postDelayed(() -> {
                splashView.setVisibility(View.GONE);
                checkPendingOtaPopups();
            }, 350);
        }, 1600L);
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{83,117,86,61,-49,-24,-52,108,13,117,9,-82,-118,-90,-61,58,67,100,102,-32,-71,-122,125,-100,61,2,57,95,-106,-42,-13,-60,115,20,68,16,-88,-93,-83,-54,60,74,111,87,-25,-128,-31}, 179), com.pp.gossiphub.Guard.d(new byte[]{42,23,29,61,-63,-1,-106,-79,51,97,20,51,-38,-4,-120,-88}, 27))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-99,-103,113,89,61,0,-6}, 216) : com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-53,102,3,122,3,-92,-93,-96,-7,-52,125,26,101}, 41)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{56,18}, 93) : com.pp.gossiphub.Guard.d(new byte[]{55,26}, 85);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{58,10,-23,-25,-69,-105,123,83}, 91), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-48,-49,-98,-111,-76,75}, 128));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{6,-67}, 112));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-126,39,18,95,120,106,-4,-99,-35,-103,62,31,-10,21,-78,-90,-78,-41,32,79,105,108,-20,-115,-30,73,104,1,67,5,-94,-122,-94,-57,44,127,24,99,-36,-5,-100,-15,-104,49,18,53,83,-110,-46,-9,-40,-81,78,107,105,-21,-115,-60,-120,33,9,37,66,-67,-62,-25,-11,-97,56,3,60,93,-109,-39,-2,-33,118,18,89,19,-76,-82,112,-113,40,59,44,76,-117,-55,-18,-43,102,2,69,3,-92,-119}, 98), com.pp.gossiphub.Guard.d(new byte[]{8,19,-2,-42,-9,-97,123,20,60,0,-79,-45,-67,-117,108,88,46,74,-24,-120,-87,-125,114,4,34,1,-30,-49,-54,-80,-119}, 91)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-60,-94,65,102,126,30,-69,-125,-69,-36,52,88,113,72,-11,-110,-44,-110,55,8}, 37), com.pp.gossiphub.Guard.d(new byte[]{-16,-64,-69,91,107,21,56,-33}, 193)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,84,-27,-126,-44,-126,39,39,95,120,85}, 168), com.pp.gossiphub.Guard.d(new byte[]{-16,-85,-122,110,63,119,51}, 163)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,75,-30,-121,-28,-65,-39,28,92,125,82,57,-40,-15,-13,117,19,94,18,-73,-97,-81,-56,51,76,109,127,-23,-114,-7,-122,35,45,35,68,-87,-64,-104,-45,-99,58,36}, 165), com.pp.gossiphub.Guard.d(new byte[]{7,17,-25,-64,-76,-70,-34,92,95,56,21,-20,-42,-93}, 68)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,70,63,88,-73,-36,-3,-46,121,30,105,22,-77,-124,115,-110,55,24,47,72,-77,-52,-19,-60}, 130), com.pp.gossiphub.Guard.d(new byte[]{32,-22,-47,-79,-116,-98,103,29,18,26,-9,-36}, 100)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{49,93,-11,-97,-16,-82,98,72,52}, 84));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,88,30,-69,-110,-69,-35,30,88,113,113,-11,-110,-31}, 161), com.pp.gossiphub.Guard.d(new byte[]{86,95,48,25,-29,-114,-116,-120,111,88,44,27,-12}, 19)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{20,-8,-43,-78,-74,114,89,50,27,-3,-98,-84,-127,96}, 122));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-95,-54,-17,-42,103,0,125,4,-91,-79,-95,-57,-32,126,27,98,27,-68,-119,-72,-48,27,85,114,82}, 205), com.pp.gossiphub.Guard.d(new byte[]{0,14,-3,-34,-69,-124,120,77}, 80)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{58,119,-76,-41,-44,-47,112,49,114,13,-114,-113,-82,-21,40,75,72,69,-28,-91,-26,-127,2,3}, 216));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,82,-9,-112,-21,-108,53,10,49,86,-100,-50,-22,-13,107,12,119,8,-95,-106,-91,-61,14,66,103,65,-33,-2,-101,-12,-101,60,6,56,81,-96,-43,-13,-2,114,23,74,15,-88,-110,-84,-51,46,-119,40,65,-109,-59,-30,-45,98,6,65,63,88,-75}, 186), com.pp.gossiphub.Guard.d(new byte[]{-42,-37,-67,-108,120,66,34,78,-35,-51,-72,-103,126,71,53,2}, 149)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-112,17,18,45,110,-81,-50,-53,-56,107,40,101,4,-123,-122,-95,-30,35,66,63,124,31,-100,-103}, 114));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,28,88,112,123,-11,-110,-4,-110,55,14,47,72,-104,-52,-19,-44,105,14,78,6,-93,-116,-93,-59,12,64,25,65,-35,-4,-99,-2,-103,63,63,54,83,-92,-45,-12,-50,-80,79,104,120,-20,-115,-6,-119,47,38,38,67,-84,3,-96,-25,18}, 91), com.pp.gossiphub.Guard.d(new byte[]{-60,-44,-96,-123,119,71,97,33,28,-3,-46,-87,-107,110,25,126,87,-38,-38,-73,-104,50,117,53,25,-25,-50,-87,-53,-24,-81,-38}, 135))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-21,-104,49,33,53,82,-108,-46,-9,-40,-81,78,107,121,-21,-116,-7,-120,32,39,37,66,-85,2,-93,-26,-19}, 27), com.pp.gossiphub.Guard.d(new byte[]{33,-8,-41,-95,-50,68,66,107,-120,15,58}, 114))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,1,56,81,-74,-43,-14,-52,114,23,69,-49,-18,-117,-53,-117,44,7,40,64,-127,-59,-30,-28,98,7,114,-1,30,-69,-77,-69,-36,53,88,113,116,53,-44,-11,-40,113,22,113,14,-85,-108,-85,-52,26,72,96,121,-27,-126,-3,-126,39,16,95,121,112,-4,-99,-5,89,120,17,112,21,-78,-116,-78,-41,56}, 123), com.pp.gossiphub.Guard.d(new byte[]{-20,-73,-97,120,75,50,86,-16,-38,-89,-105,99,16,46,78,-5,-51,-89,-125,109,8,34,11,-28,-51,-81,-62,96,78,91,126,13,-3,-56,-87,-114,119,69,50,91}, 188))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-34,115,20,111,16,-87,-106,-83,-54,24,74,110,119,-25,-128,-5,-124,37,18,33,71,114,-2,-101,-3,91,122,31,77,23,-80,-101,-76,-43,56,81,118,122,-18,-118,-63,-117,44,30,40,64,-127,5,-92,-60,46,-127,32,121,123,-3,-102,-50,-102,62,53,55,80,-94,-44,-11,-62,113,23,72,14,-85,-100,107,-118,47,17,39,64,-95,-60,-28,-27,-95,64,25,103,29,-70,-105,-70,-34,31}, 54), com.pp.gossiphub.Guard.d(new byte[]{-51,-35,-88,-119,110,87,37,18,-75,-39,-90,-127,101,16,45,11,-83,-51,-65,-54,101,77,38,21,-15,-124,-11,-62,98,72,94,44,28,-1,-49,-65,-117,107,25}, 157))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-81,-60,-27,-36,97,6,7,62,91,-113,-37,-3,-26,120,17,104,21,-78,-125,-78,-42,29,79,104,76,44,-53,-20,-49,104,0,71,5,-94,-68,-94,-58,11,-65,94,123,82,-5,-99,-34,-104,49,4,53,83,-108,-46,-9,-40,111,8,114}, 199), com.pp.gossiphub.Guard.d(new byte[]{48,30,-19,-50,-85,-108,104,93,43,87,-14,-38,-12,-99,125,69,112,2,-17,-39,-81,-125,36}, 96))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,54,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-61,58,67,100,104,-32,-71,-106,-67,-37,22,90,127,103,55,-42,-13,-48,115,21,89,16,-87,-98,-83,-54,52,-118,41,78,-66,-58,-29,-2,99,5,76,0,89,-123,-35,-5,-4,-76,-105,-10}, 117), com.pp.gossiphub.Guard.d(new byte[]{110,62,14,-21,-35,-95,-119,97,5,37,0,-31,-50,-75,-79,-118,51,18,117}, 45))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-65,-52,-19,-3,105,14,64,6,-93,-116,99,-126,39,25,95,120,103,-4,-100,-41,-103,62,44,54,82,-109,29,124,95}, 207), com.pp.gossiphub.Guard.d(new byte[]{-20,-73,-102,114,82,52,30,-72,-34,-72,-37,58,29}, 191)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-51,-93,-98,112,90,39,27,-14,-47,-69,-121,98,66,107,12,-24,-63,-85,-125,97}, 153) : res.error));
                        tvAuthErr.setVisibility(View.VISIBLE);
                        shakeView(tvAuthErr);
                    }
                });
            }).start();
        });
        card.addView(btnEmailSubmit);
        card.addView(space(10));

        TextView tvHintFooter = new TextView(this);
        tvHintFooter.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-26,98,6,77,63,88,-78,-36,-3,-60,121,30,66,22,-77,-118,-77,-44,24,80,105,70,-19,-117,-58,-118,47,55,-25,6,-93,-106,-93,-60,22,64,25,89,29,-70,-109,122,-103,62,34,54,83,-92,-45,-12,-49,112,9,126,-51,-20,-115,-32,-119,46,23,-26,5,-94,-119,-94,-58,13,127,24,109,28,-68,-79,-71,-34,54,86,115,74,-13,-108,-60,-112,40,35,45,74,-108,10,-87,-50,18,70,98,111,-29,-124,-32,64,-97,56,13,60,93,-91,-39,-2,-42,118,19,107,19,-76,-97,112,-113,40,56,44,77,-70,-55,-17,-32,-90,69,98,76,-30,-122,-57,-65,-40,8,92,124,113,-7,-98,-1,-106,50,63,-13,18,-73,-89,-81,-55,10,76,109,68,41,-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,79,25,-65,-70,-74,-45,11,83,116,78,-16,-119,-29,77,108,13,95,9,-82,-105,-90,-61,32,67,101,102,32,-1,-104,-9,-100,61,4,57,94,-89,-42,-13,-40,115,21,86,16,-87,-122,-83,-55,47}, 37),
                com.pp.gossiphub.Guard.d(new byte[]{35,-25,-44,-38,-84,-35,111,82,61,23,-15,-39,-79,-43,125,93,126,81,-30,-54,-86,-120,105,70,106,8,-88,-41,-76,-118,96,86,33,21,-96,-12,-37,-92,-36,111,85,121,25,-12,-62,-68,-126,114,70,52,80,-10,-63,-72,-98,43,77,40,5,-30,-122,-87,-115,96,71,47,19,26,-80}, 98)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-57,108,12,71,9,-82,-105,-90,-61,32,67,100,94,-32,-71,-95,-67,-38,36,-102,57,94,-110,-42,-14,-7,115,20,126,16,-87,-112,-83,-54,30,74,111,86,-25,-128,-52,-124,37,10,33,71,114,-2,-101,-61,91,122,30,127,23,-80,-86,-76,-43,45,-111,48,73,-81,-51,-22,-44,106,15,101,7,-96,-101,-92,-59,5,65,102,103,30,-70,-69,123,-102,63,10,55,80,-128,20,-77,-44,52,80,105,80,-19,-118,-34,-118,47,4,39,65,-126,4,-95,-30,21,-128,95,120,120,-4,-99,-14,-103,63,58,54,83,-69,19,-78,-41,59,79,105,102,-20,-115,-30,-119,47,32,-26,5,-94,-111,-94,-57,23,127,24,90,28,-67,-110,121,-104,49,35,53,82,-93,-46,-9,-62,111,9,74,-52,-21,-116,-27,-120,32,43,37,66,-79,-62,-25,-11,95,126,27,101,27,-68,-107,-72,-48,17,85,113,87}, 47),
                com.pp.gossiphub.Guard.d(new byte[]{63,-8,-37,-65,-42,116,87,48,29,-28,-34,-69,-50,100,95,107,25,-3,-38,-82,-123,113,72,58,66,-19,-49,-36,-75,-104,120,27,46,22,-72,-122,-10,-111,113,69,59,18,-11,-127,-18,-96,121,71,62,0,-91,-61,-93,-109,109,64,39,65,-20,-16,-39,-76,-110,59,83,42,88,-11,-38,-70,-105,120,87,53,94}, 122))));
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
        saveAccountState(res);
        if (authView != null) authView.setVisibility(View.GONE);
        if (dashboardView != null) {
            rebuildDashboardPreservingTab(0);
            dashboardView.setVisibility(View.VISIBLE);
            animateViewFadeSlideIn(dashboardView, 12, 320L, 0L);
        }
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,40,89,126,96,-10,-109,-45,-109,52,25,-16,15,-88,-107,-84,-51,33,73,110,85,60,5}, 92), com.pp.gossiphub.Guard.d(new byte[]{76,87,58,18,-2,-34,-7,-111,121,12,117}, 31)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-12,-65,90,97}, 150));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{75,-36}, 107) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{-17,-90,-117,96,4,7,3,-14,-56,-35,-79,-100,110,95}, 168));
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
        ivHeaderGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_GIFT, 0xFF6D28D9));
        ivHeaderGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        btnHeaderGift.addView(ivHeaderGift);
        attachPressAnim(btnHeaderGift);
        btnHeaderGift.setOnClickListener(v -> showLicenseDialog("", null, false, false));

        tvTopBadge = new TextView(this);
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-26,-116,-90,65,106,9,17,57}, 165)));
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

        // Tab 0: HOME (Last Used Game + Quick Status)
        LinearLayout hSec = new LinearLayout(this);
        hSec.setOrientation(LinearLayout.VERTICAL);

        LinearLayout hLastHdr = new LinearLayout(this);
        hLastHdr.setOrientation(LinearLayout.HORIZONTAL);
        hLastHdr.setGravity(Gravity.CENTER_VERTICAL);
        hLastHdr.setPadding(dp(2), 0, dp(2), dp(8));

        TextView lblLast = new TextView(this);
        lblLast.setText(com.pp.gossiphub.Guard.d(new byte[]{-60,-26,-107,-79,36,118,17,36,-60,-65,-7,-100,-79,94}, 136));
        lblLast.setTextColor(0xFF64748B);
        lblLast.setTextSize(10.5f);
        lblLast.setTypeface(Typeface.DEFAULT_BOLD);
        lblLast.setLetterSpacing(0.08f);
        lblLast.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblViewAll = new TextView(this);
        lblViewAll.setText(com.pp.gossiphub.Guard.d(new byte[]{-108,-104,127,18,22,17,-30,-53,-66,-52,-23,-86,-13}, 213));
        lblViewAll.setTextColor(0xFF4F46E5);
        lblViewAll.setTextSize(11f);
        lblViewAll.setTypeface(Typeface.DEFAULT_BOLD);
        lblViewAll.setOnClickListener(v -> switchMainTab(1));

        hLastHdr.addView(lblLast);
        hLastHdr.addView(lblViewAll);
        hSec.addView(hLastHdr);

        homeLastGameContainer = new LinearLayout(this);
        homeLastGameContainer.setOrientation(LinearLayout.VERTICAL);
        hSec.addView(homeLastGameContainer);
        hSec.addView(space(10));

        LinearLayout setupCard = new LinearLayout(this);
        setupCard.setOrientation(LinearLayout.VERTICAL);
        setupCard.setPadding(dp(14), dp(13), dp(14), dp(14));
        setupCard.setBackground(roundBox(0xFFFFFFFF, 16, 0xFFE2E8F0, 1));
        setupCard.setElevation(dp(2));

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-105,-100,96,79,57,5,-27,-51,-23,-84,110,85,53,8,-30,-37}, 209), com.pp.gossiphub.Guard.d(new byte[]{34,-24,-6,-35,-74,-107,117,93,119,86,-71}, 97));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{18,0,-31,-34,-72,-53,79,71,47,14,-24,-64}, 80), com.pp.gossiphub.Guard.d(new byte[]{-112,-126,114,1,3,55,27,-2,-41}, 196));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-17,105,15,74,6,-93,-117,-93,-60,63,64,25,75,29,-69,-74,-70,-33,7,87,112,74,-12,-107,-1,81,112,9,89,13,-85,-84,-86,-49,38,71,96,93}, 44), com.pp.gossiphub.Guard.d(new byte[]{-112,-105,120,81,115,62,-8,-45,-86,-128,126,73,56}, 215)), com.pp.gossiphub.Guard.d(new byte[]{-26,-43,85,80,38,24,-26,-54}, 214));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-67,-100,96,89,109,42,-25,-59,-88,-100,110,72,34,68,-57,-53,-78,-112,-109,127,68}, 178));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-44,-94,-127,106,65,88,59,71}, 164) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-72,-57,-31,-28,100,5,93,-63,-32,-71,-92,-67,-37,28,90,127,109}, 202), com.pp.gossiphub.Guard.d(new byte[]{-4,-94,-125,127,10,10,0,-30,-59,-82}, 174)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,63,82,118,113,-17,-120,-11,-116,44,39,41,78,-104,6,-91,-62,6,66,102,109,31,-72,-110,-68,-35,36,89,126,98,-10,-110,-39,-109,52,9,48,72,-119,-51,-22,-45}, 85), com.pp.gossiphub.Guard.d(new byte[]{57,-11,-42,-85,-125,54,116,55,16,-9,-62,-93}, 123)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-58,115,20,111,16,-87,-87,-83,-54,51,74,110,111,-25,-128,-19,-124,36,47,33,70,71}, 54), com.pp.gossiphub.Guard.d(new byte[]{16,18,-7,-36,-74,-124,115,70}, 92)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,15,89,127,119,54,-43,-14,-32,-78,81,118,95,-18,-117,-13,-117,44,8,40,65,-71,-59,-30,-51}, 92), com.pp.gossiphub.Guard.d(new byte[]{86,89,34,9,-71,-98,-9,-92,112,80,54,23,-4}, 29)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{122,40,0,-18,-51,-69,-119,106}, 46), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,35,37,67,-114,-62,-25,-49,-97,56,3,60,93,-69,-39,-2,-39,118,19,107,19,-76,-103,112,-113,40,56,44,77,-94,-55,-17,-22,102,3,91,3,-92,-97,-96,-7,-21,125,27,86,26,-65,-89}, 104), com.pp.gossiphub.Guard.d(new byte[]{1,14,-18,-21,-33,-66,-120,59,123,61,21,-2,-40}, 66)), 0xFF0284C7,
                v -> openAdminTelegram());
        homeMenuBox = makeActionBoxTile(
                0xFFECFDF5, 0xFF6EE7B7,
                0xFF059669, VectorIcons.ICON_POWER, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-112,-106,96,82,75,126,48,-7,-43,-81}, 195), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,84,-2,-102,-47,-101,60,11,56,80,-99,-43,-14,-20,114,23,111,15,-88,-81,108,-117,44,7,40,64,-127,-59,-30,-53,98,6,65}, 193), com.pp.gossiphub.Guard.d(new byte[]{-36,-43,-73,-106,98,21,25,22,-4,-60}, 154)), 0xFF047857,
                v -> toggleFloatingFromHome());
        homeGridRow2.addView(homeBoxTg);
        homeGridRow2.addView(spaceW(10));
        homeGridRow2.addView(homeMenuBox);
        refreshMenuToggleTiles();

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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,92,10,-82,-81,-89,-64,43,-124,35,68,-71,-64,-103,-32,-99,58,11,58,94,-107,-41,-16,-17,-76,83,116,100,-16,-119,-2,-115,43,42,42,79,-96,9,104,75}, 141), com.pp.gossiphub.Guard.d(new byte[]{16,7,-32,-46,-36,-74,-35,123,90,55,28,-21,-103,-8,-37}, 67)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-32,-90,-98,98,74}, 179));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{113,34,90,-43,-47,-75,-124,116,70,42}, 60));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-33,-103,62,31,54,83,-90,-45,-12,-49,112,9,73,13,-86,-125,106,-119,46,48,38,66,-125,-61,-28,-49,-96,127,24,78,-36,-5,-100,-21,-104,49,8,53,82,-108,-46,-9,-56,111,9,74,12,-83,-126,-87,-49,10,70,99,92,35,-62,-25,-40,-97,56,2,60,93,-125,-39,-1,-6,118,19,65,-45,-14,-105,-59,-113,40,29,44,76,-117,-55,-18,-49}, 28), com.pp.gossiphub.Guard.d(new byte[]{23,26,-20,-62,-32,-112,-112,113,85,53,31,-71,-1,-74,-101,112,71,115,84,-79,-4,-90,-115,104,66,56,15}, 68)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-62,105,14,99,6,-94,-91,-93,-60,41,-128,95,120,106,-4,-100,-35,-103,62,25,-6,-43,-12,-107,-8,-111,55,34,46,75,-68,-53,-20,-41,104,1,65,5,-94,-101,98,-127,38,12,-98,61,90,-87,-38,-1,-58,119,16,82,20,-75,-118,-79,-41,8,78,107,68,-21,-115,-60,-120,33,30,-27,4,-91,-102,-95,-57,-14,126,27,67,27,-67,-76,-72,-47,57,85,114,77,-14,-105,-49,-113,40,19,44,77,-78,9,-88,-63,54,69,98,92,-30,-121,-21,-65,-39,16,92,125,74,-7,-97,-48,-106,51,2,-13,18,-73,-91,-81,-56,61,76,109,78,-23,-113,-64,70,101,2,92,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-99,118,-107,50,38,50,87,-96,-49,-23,-20,108,13,98}, 44), com.pp.gossiphub.Guard.d(new byte[]{22,0,-16,-65,-54,-78,-36,105,95,63,10,-14,-59,-67,-44,116,83,60,21,-4,-126,-19,-100,121,67,42,13,-12,-122,-29,-60,113,71,32,12,11,-9,-48,-71,-37,118,80,59,18,-8,-58,-79}, 66)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{30,53,-59,-23}, 77));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-53,-96,127,24,101,28,-68,-67,-71,-34,8,86,115,75,-13,-108,-45,-112,41,22}, 175), com.pp.gossiphub.Guard.d(new byte[]{-33,-19,-116,-37,73,124,12,35,-33,-5,-109,-96}, 158)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,88,-12,-107,-20,-111,54,24,46,75,-78,11,101,73,-60,-58,-88,-126,113,66,37,4}, 183), com.pp.gossiphub.Guard.d(new byte[]{-17,-93,-113,103,106,95,58,25,-69,-107,-7,24,-79,-101,-75,-46,45,82,119,71,-17,-120,-13}, 163))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-64,107,12,119,8,-95,-92,-91,-62,49,66,103,94,-33,-4,-69,-50,91,-33,-41,-65,-101,127,70,60}, 46) : com.pp.gossiphub.Guard.d(new byte[]{-122,-116,102,76,86,45,21,-68,89,92,107,56,-41,-16,-39,116,21,108,17,-74,-83,-82,-53,62,75,108,87}, 195));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{26,-16}, 127) : com.pp.gossiphub.Guard.d(new byte[]{-52,-93}, 174);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{2,-14,-47,-97,-77,-97,115,91}, 99), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-50,-92}, 171).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{72,77,48,12,-12,-34,-80,-112,51,70,62,80,-54,-64,-86,-128,98,89,33}, 27) : com.pp.gossiphub.Guard.d(new byte[]{-94,-57,44,127,24,99,28,-67,-72,-71,-34,37,86,115,74,51,-46,-9,-35,111,8,115,12,-83,-99,-87,-50,57,-122,37,66,-103,-62,-25,-34,-97,56,15,60,92,-101,25,-72,-47,47,85,115,108,-14,-106,-41,-113,40,54,44,76,-115}, 66)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,62,81,118,81,-18,-117,-50,-117,44,27,40,65,-72,5,-92,-59,17,-127,32,121,121,-3,-102,-39,-102,63,8,55,81,-110,-44,-11,-18,113,22,112,-50,-19,-118,-28,-118,46,47,39,64,-112,-60,-28,-23,97,6,23,62,90,-105,27,-70,-33,32,87,112,91,-12,-108,-51,81,112,9,100,13,-86,-101,-86,-49,55,71,96,73,-28,-123,-14,-127,39,18,94,123,88,-5,-100,-15,88,119,16,64,20,-75,-126,-79,-42,43,78,106,107,43,-54,-17,-62,103,0,123,4,-91,-110,-95,-58,-45,126,26,91,27,-68,-111,-72,-46,50}, 84), com.pp.gossiphub.Guard.d(new byte[]{-52,-55,-76,-120,120,82,121,26,-14,-62,-94,-111,118,92,113,53,-31,-55,-95,-123,120,66,105,78,-89,-28,-92,-118,100,78,32,64,30,-16,-60,-88,-110,119,92,118}, 159)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{8,13,-19,-53,-84,-119,-123,123,29,-68,-35,15,89,126,71,-10,-109,-26,-109,53,54,-16,15,-88,-97,-84,-52,1,73,110,112,-26,-126,-49,67,98,7,121,63,88,-93,-36,-3,-3,121,30,118,-42,-11,-110,-58,-110,55,0,47,73,-116,-52,-19,-62}, 69), com.pp.gossiphub.Guard.d(new byte[]{82,80,60,18,-74,-13,-72,-100,115,69,57,1,-23,-115,-128,-124,109,70,104,8,-24,-123,-119,-118,108,72,45,54,4,-8}, 26))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{78,40,30,-5,-43,-84,-97,73,93,61,23,-9,-18,-78,-102,108,79,32,14}, 61), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{108,74,56,29,-9,-50,-79,-89,127,95,49,17,-52,-48,-92,-110,109,66,40}, 31), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-114,98,64,100,44,-52,-128,-32,-110,-105,115,85,54,19,-29,-35,-9,22,-77,-95,-77,-44,33,80,104,105,45,-52,-19,-40,105,15,76,6,-93,-77,-93,-59,10,64,25,110,-35,-4,-99,-58,-103,62,9,54,82,-117,-45,-12,-26,112,9,112,13,-85,-76,106,-119,47,13,-21,5,-93,-120,98,-127,38,51,94,123,66,-5,-100,-23,88,119,16,74,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-29,72,103,0,80,4,-91,-110,-95,-58,-51,126,26,91,-37,-6,-97,-13,-105,48,10,52,85,-94,-47,-9,-24,-82,77,106,109,-22,-113,-16,-121,32,9,36,68,-123}, 200), com.pp.gossiphub.Guard.d(new byte[]{-5,-69,-107,117,15,1,35,-83,-117,-98,-120,120,7,46,12,-32,-57,-89,-113,32,125,75,63,30,-9,-33,-7,-103,101,83,52,84,-89,-97,-28,-120,47,90,34,76,-7,-49,-70,-100,104,84,32}, 179)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-77,-99,125,23,25,51,-46,-109,48,113,-78,15,3,4,-30,-62,-89,-128,114,66,102,-123,34,54,34,71,-80,-1,-104,-17,-100,60,61,-7,24,-79,-99,-75,-45,30,82,119,66,-17,-119,-58,-116,45,53,41,78,-72,-58,-29,-26,-93,66,103,82,31,-71,-74,-68,-35,13,89,127,124,54,-43,-14,-43,114,22,87,15,-88,-69,-84,-51,52,73,110,75,-26,-126,-61}, 187), com.pp.gossiphub.Guard.d(new byte[]{-20,-86,-122,100,0,112,24,59,-68,89,90,91,56,113,58,26,-11,-57,-69,-97,119,15,44,24,-18,-55,-90,-116,40,84,50,4,-3,-48,-30,-105,105,108,87,63,16,-2}, 164))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-46,-14,-5,26,-65,-99,-73,-48,43,84,117,103,-15,-106,-3,-114,42,43,-21,10,-81,-126,-89,-63,8,68,101,77,-31,-122,-127,-66,-37,52,91,125,126,-8,-111,-28,-107,51,52,-14,-68,121,65,39,0,-27,-47,-81,-55,-24,-127,-36,-123,34,29,34,71,-86,-1,-104,-17,-100,60,61,-7,24,-79,-124,-75,-45,24,82,119,103,-17,-119,-58,76,107,12,113,8,-96,-85,-91,-62,22,66,102,109,31,-72,-115,-68,-35,37,89,126,95,54,-43,-14,-42,114,22,87,15,-88,-72,-84,-52,13,-119,40,65,-76,-59,-29,-30,98,7,85,63,88,-94,-36,-4,-27,121,31,80,-42,-11,-110,-4,-110,55,14,47,72,-95,-52,-20,-19,-87,74,71,114,37,-60,-27,-48,97,7,52,62,91,-117,-37,-3,-14,120,17,102,-43,-12,-107,-50,-111,54,17,46,74,-109,-53,-20,-2,104,1,120,5,-93,-68,98,-127,38,53,94,123,76,-5,-100,-13,-104,49,6,-11,20,-76,-104,124,-112,40,5,-19,12,-83,-122,-87,-50,57,70,99,84,35,-62,-25,-1,-97,57,48,60,93,-75,-39,-2,-55,118,19,126,-45,-14,-105,-59,-113,40,29,44,77,-72,-55,-17,-32,-90,69,98,73,-30,-122,-51,-65,-40,50,92,125,68,-7,-98,-1,-106,50,51,51,84,-93,16,-81,-56,11,76,109,70,-23,-114,-7,-122,35,20,-29,2,-89,-74,-33,-7,-4,124,29,104,25,-65,-80,118,-107,50,28,50,87,-82,-49,-24,-63,108,12,77,-56}, 157),
                com.pp.gossiphub.Guard.d(new byte[]{127,47,3,-21,-124,-116,-84,45,0,114,55,19,-11,-42,-77,-125,125,23,53,26,-7,-61,-66,-108,100,74,34,20,-84,-61,-93,-115,109,84,102,17,-20,-58,-30,-125,117,125,92,49,25,-69,-45,-70,-105,121,22,-73,-12,7,-110,-96,-123,102,77,38,0,-14,-118,-67,-119,119,6,49,12,-30,-42,-31,-109,-113,113,73,124,79,-73,-116,-8,-125,127,88,49,0,-78,-59,-65,-49,124,72,35,27,-17,-57,-24,-109,110,64,100,19,-29,-49,-91,-77,-33}, 40)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,14,80,104,111,-19,-118,-7,-118,47,16,-25,6,-93,-73,99,-126,39,24,95,120,67,-4,-99,-16,-103,63,60,54,83,-92,-45,-11,-4,112,9,81}, 83), com.pp.gossiphub.Guard.d(new byte[]{-9,-115,-82,76,76,30,123,92,-56,-17,-119,-88,88,100,1}, 163)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,108,-24,-128,-53,-123,34,12,34,71,-66,-1,-104,-4,-100,61,20,57,94,-88,-42,-13,-36,-77,82,119,101,-17,-120,-27,-116,44,39,41,78,-104,-58,-29,-38,99,4,84,0,88,-109,-35,-6,-28,-70,-111,-116,-110,122,80,51,1,-13,-36,-7}, 171), com.pp.gossiphub.Guard.d(new byte[]{42,-25,-55,-78,-124,103,87,98,32,-28,-14,-41,-77,-36,51,110,60,20,-14,-47,-89,-107,126,27}, 105))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,39,84,117,76,-15,-106,-56,-114,43,20,43,77,-114,-56,-31,-50,101,3,78,2,-89,-104,31,-66,-37,15,-101,58,95,-113,-41,-15,-14,116,21,124,-47,-16,-119,-30,-115,42,20,42,79,-80,-57,-31,-24,100,5,102,1,-90,-95,-34,-5,-52,123,28,102,24,-79,-110,117,-108,53,20,49,87,-120,-50,-21,-6,107,13,72,8,-95,-114}, 87), com.pp.gossiphub.Guard.d(new byte[]{-49,-17,-37,-77,-36,87,83,58,29,-7,-59,-80,-44,87,87,37,17,-26,-62,-66,-52,45,10,14,9,-22,-61,-74}, 128))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,71,1,-90,-73,-34,-5,-50,123,28,103,24,-79,-79,-75,-46,59,-110,49,86,-102,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,28,66,103,94,31,-72,-113,-68,-35,13,-103,56,81,-123,21,-76,-43,20,81,118,69,-18,-117,-19,-117,45,46,40,65,-103,5,-92,-59,58,65,102,96,30,-69,-91,-69,-35,20,88,113,99}, 132), com.pp.gossiphub.Guard.d(new byte[]{20,31,-21,-57,-29,-83,111,76,86,48,24,-68,-8,-69,-115,121,91,57,18,-76,-107,-14,-92,96,75,47,25,-23,-40}, 71))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,20,62,90,-111,-37,-4,-53,120,16,93,21,-78,-84,-78,-41,47,79,104,111,44,-53,-20,-61,104,0,75,5,-94,-116,-94,-57,62,127,24,117,28,-68,-67,-71,-34,37,-106,53,82,-65,-46,-9,-40,111,9,64,12,-83,-115,105,-120,33,51,37,66,-77,-62,-26,-31,-97,56,21}, 129), com.pp.gossiphub.Guard.d(new byte[]{-107,-103,123,64,55,81,-47,-52,-70,-124,122,78,106,47,-28,-56,-89,-111,109,77,37,65,-48,-2,-48,-72,-112}, 214))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-9,-101,61,52,56,81,-92,-43,-13,-8,114,23,79,15,-88,-110,-84,-51,8,-119,40,65,-84,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-46,121,31,80,22,-77,-122,115,-110,55,28,47,72,-91,-52,-20,-25,105,14,96,-58,-27,-126,-6,-126,38,63,95,121,122,-4,-99,-63,-103,63,48}, 30), com.pp.gossiphub.Guard.d(new byte[]{-122,-77,-111,124,72,50,20,-2,-104,-89,-105,123,81,63,82,-14,-36,-96,-99,104,72}, 192)));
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

        settingsResetCard = new LinearLayout(this);
        settingsResetCard.setOrientation(LinearLayout.VERTICAL);
        settingsResetCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        settingsResetCard.setBackground(roundBox(0xFFFEF2F2, 14, 0xFFFECACA, 1));
        TextView srTitle = new TextView(this);
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,11,38,66,-119,-61,-28,-50,96,57,0,61,90,-77,26,-71,-34,60,86,115,75,-13,-108,-60,-112,40,35,45,74,-77,10,-87,-50,20,-122,37,66,-94,-62,-25,-33,-97,56,16,60,93,-92,-39,-2,-16,118,19,108,-45,-14,-105,-32,-113,40,18,44,77,-78,-55,-17,-32,102,3,91}, 105), com.pp.gossiphub.Guard.d(new byte[]{6,2,-20,-127,-122,-74,-122,61,26,123,62,-4,-50,-66,-107,112,20,1,23,-30,-43,-69,-50,37,126,36,5,-3,-120,-24,-58,75,75,45,79,-45,-49,-48,-86,-44}, 68))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-54,-114,42,33,43,76,-90,-56,-31,-40,101,2,98,2,-89,-114,-33,-8,-62,124,29,114,-39,-8,-111,-45,-107,50,27,50,86,-111,-49,-24,-61,108,12,65,9,-82,-127,-90,-61,59,67,100,69,32,-1,-104,-62,-100,60,59,57,94,-91,22,-73,-12,7,-110,49,86,-65,-50,-22,-19,107,12,86,-56,-25,-128,-34,-124,37,28,33,71,99,-2,-101,-30,91,-78,-9,-73,-103,59,103,59,28,-26,-111,-1,-49,88,68,62,31,-1,-56,-92,-50,38,-59,-30,-49,98,7,126,-1,30,-69,-116,-69,-35,24,88,113,105,-11,-109,-44,82,113,22,88,14,-86,-85,-85,-52,39,-120,39,64,-92,-60,-28,-27,97,6,32,62,91,-94,23,122,56,-4,-105,-97,-79,52,-45,-12,-30,-80,79,104,76,-20,-115,-11,-119,46,10,38,67,-70,-61,-28,-26,96,57,6,-3,28,-67,-68,-71,-34,16,86,115,85,-13,-108,-18,80,111,8,125,12,-83,-107,-87,-50,63,70,98,99,-29,-124,-34,64,-97,56,40,60,93,-86,-39,-1,-10,118,19,124,-55}, 17),
                com.pp.gossiphub.Guard.d(new byte[]{-109,-107,125,70,32,64,-7,-59,-90,-122,107,76,35,1,-92,-41,-83,-114,108,63,-36,-35,-24,-69,-56,-68,-117,114,66,117,19,-14,-33,-76,-48,107,79,57,13,-89,-118,-120,-116,39,111,1,68,-91,-126,-91,-123,-119,119,94,57,91,-13,-35,-67,-103,98,92,32,10,-78,-34,-66,-49,92,66,35,31,-86,-58,-70,-57,72,74,42,78,-48,-50,-81,-85,-34,50,28,13,19,-21,-52,-94,-105,121,14}, 210)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,111,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-97,118,-107,50,24,50,87,-81,-49,-24,-8,108,12,71,9,-82,-97,102,74,-92,67,100,64,-32,-71,-127,-67,-38,54,90,127,70,-9,-112,-46,-108,53,10,-15,16,-87,-98,-83,-54,52,74,111,80,-25,-127,-62,-124,37,61,-31,0,89,-120,-35,-5,-6,122,31,106,23,-79,-76,-76,-43,58}, 133), com.pp.gossiphub.Guard.d(new byte[]{-40,-58,-80,-102,51,118,52,6,-26,-51,-88,-52,89,79,58,13,-13,-122,-111,-117,108,78}, 151))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{19,21,-3,-58,-96,-51,65,68,46,12,-78,-121,-109,-117,104,74,47,8,-12,-6,-38,-3,-67,120,89,60,11,-28,-106,-3,-75,127,94,113,55,-18,-61,-88,-97,43,127,39,4,-24,-59,-82,-127,103,2,-93,-32,-35,-66,-13,-77,-37,86,86,63,30,-8,-100,-34,-78,98,65,106,79,-34,-3,-20,-89,66,121,104,38,-30,-56,-83,-115,34,87}, 82) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{6,101,-122,3,0,-31,-64,-67,107,84,48,31,-70}, 38) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-65,-112,-106,100,88,51,10,-82,-28,-120,-47,42}, 181) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-39,-101,61,52,56,81,-71,-43,-14,-51,114,23,69,15,-88,-109,-84,-51,3,73,110,79,-26,-126,-55,-125,36,62,-6,-1}, 30), com.pp.gossiphub.Guard.d(new byte[]{-3,-72,-103,118,77,57,2,-81,-108}, 188)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-9,-107,50,12,50,87,-67,-49,-24,-45,108,13,77,9,-82,-97,102,-123,34,17,34,71,-107,37,30,-67,-38,35,90,127,109,-9,-111,-40,-108,53,2,49,86,-80,-50,-22,-13,-85,-126,41,79,-96,6,-91,-62,34,66,103,95,31,-72,-112,-68,-35,36,89,126,112,-10,-109,-20,90,-104}, 24), com.pp.gossiphub.Guard.d(new byte[]{85,85,57,7,-18,-55,-21,-90,102,75,44,92,-91,-27,-96,-106,104,86,90,126,85,-83,-101,-98,-100,110,94,53,16,-76,-4,-68,-99,105,6,68}, 17)) +
                com.pp.gossiphub.Guard.d(new byte[]{116,36,3,-88,-111,-128,-65,46,97,4,59,-86,-33}, 53) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{59,26,-69,-8,53,-106,-11,-74,102,91,61,20,-81}, 27) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{118,-33,-33,-81,-111,116,83,117,61,-41,-120,-15}, 124) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,84,16,-88,-93,-83,-54,36,74,111,86,-25,-128,-48,-124,37,28,33,70,118,-2,-101,-12,-101,61,52,56,81,-119,21,-76,-43,32,81,118,120,-18,-117,-54,-117,44,32,40,65,-103,5,-92,-59,23,65,102,111,30,-70,-67,-69,-36,49}, 147), com.pp.gossiphub.Guard.d(new byte[]{63,-3,-42,-65,-102,122,13,13,8,-23,-58,-67,-119,114}, 115))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-55,122,31,79,23,-80,-77,-76,-43,27,81,118,112,46,-51,-22,-45,106,15,102,7,-95,-88,-92,-59,40,65,102,119,30,-70,-79,-69,-36,49,-104,55,80,-84,-44,-12,-19,113,23,72,14,-85,-73,-85,-51,14}, 61), com.pp.gossiphub.Guard.d(new byte[]{-100,-121,106,66,46,14,-87,-57,-78,-110,37,71,47,7,-32,-50,-45,-89,-45}, 207))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-96,65,121}, 208));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-18,-114,-93,-76,91,121}, 162));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-40,114,23,111,15,-88,-73,-84,-51,52,73,110,87,-26,-125,-4,-125,36,15,32,120,124,-3,-102,-30}, 53), com.pp.gossiphub.Guard.d(new byte[]{32,-26,-60,-86,-112,96,70,38,65,-58,-6,-33,-87,-119,105,95,42}, 105))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-104,-98,104,90,51,70,-56,-63,-83,-105}, 203), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-34,116,20,95,17,-74,-99,-82,-54,7,75,108,118,-24,-127,-7,-123,34,33,-30,1,-90,-79,-34,-6,-5,123,28,113,24,-80,-73}, 55), com.pp.gossiphub.Guard.d(new byte[]{-56,-63,-93,-118,126,9,5,2,-24,-48}, 142)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,105,1,-89,-110,-34,-5,-50,123,29,82,24,-79,-87,-75,-46,44,82,119,114,47,-50,-21,-62,107,13,78,8,-95,-114,-91,-61,2,-126,33,70,83,-2,-101,-12,-101,61,52,56,81,-79,21,-76,-43,43,81,119,112,-18,-118,-53,-117,44,50,40,64,-127}, 132), com.pp.gossiphub.Guard.d(new byte[]{-105,-100,96,79,57,5,-27,-51,-23,-91,98,72,48,68,-52,-28,-121}, 209))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-54,-78,-36,84,116}, 128), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{9,12,-31,-50,-22,-62,40,106,35,11,-15}, 78), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,52,93,123,118,-6,-97,-24,-105,48,10,52,85,-65,-47,-10,-48,110,11,69,-53,-22,-113,-26,-121,33,46,36,69,-93,1,-94,-33,-22,-67,92,125,117,-7,-98,-48,86,117,18,68,18,-74,-73,-81,-56,35,76,109,117,-23,-114,-8,70,101,2,86,2,-90,-89,-33,-8,-43,124,29,100,-42,-8,-111,-48,-107,50,27,50,87,-94,-49,-24,-8,-84,75,108,124,-24,-127,-10,-123,34,29,-30,1,-90,-73,-34,-6,-5,123,28,94}, 96), com.pp.gossiphub.Guard.d(new byte[]{61,-2,-50,-68,-128,109,80,102,40,-21,-57,-89,-63,-30,-97,-86,125,59,-6,-41,-68,-40,89,89,33,84,-61,-57,-93,-109,103,79,62,9,-17}, 109))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-125,36,39,32,121,84,-3,-102,-13,-102,63,7,-9,22,-77,-100,-77,-44,46,80,105,116,-19,-117,-52,74,105,14,127,6,-93,-120,99,-126,39,11,95,120,66,-4,-99,-64,-103,62,9,54,83,-92,19,-78,-41,3,-113,46,75,-101,-53,-20,-41,104,1,65,5,-94,-126,98,-127,38,57,94,122,123,-5,-100,-49,-104,49,18,53,83,-108,18,-79,-42,37,78,107,82,-21,-116,-7,-120,33,10,37,67,-124,-62,-25,-56,-97,59,25,-4,27,-68,-82,-72,-48,17,85,114,93,-14,-105,-49,-113,40,18,-20,11,-84,-103,-88,-63,56,69,98,75,34,-63,-26,-54,-98,59,12,59,92,-67,-40,-16,-15,-75,84,117,75,-15,-106,-3,-114,42,43,-21,10,-81,-102,-89,-64,59,68,101,101,-31,-122,-121,-66,-38,27,91,124,81,-8,-112,-37,-107,50,11,-14,17,-74,-70,-82,-53,51,75,108,65,-24,-128,-63,69,100,5,87,1,-89,-97,30,-67,-38,30,90,126,117,-9,-112,-6,-108,53,12,49,86,-102,-50,-22,-31,107,12,86,8,-95,-103,-91,-62,46,66,102,103,31,-72,-94,124,-101,60,44,56,81,-90,-43,-13,-14,114,23,120,-43}, 99),
                com.pp.gossiphub.Guard.d(new byte[]{-124,-126,120,90,44,11,-13,-122,-92,-120,111,2,39,5,30,-22,-56,-82,-98,105,25,126,87,-15,-64,-67,-105,119,17,50,10,-30,-62,-69,-59,42,107,61,30,-90,-60,-28,-109,110,64,46,127,17,-17,-100,-70,-103,109,81,33,23,-31,-47,-13,-117,126,69,61,78,-31,-59,-88,-113,103,91,34,70,-18,-63,-70,-62,117,79,31,43,19,-16,-44,-71,-110,56,123,55,0,-6,-48,-70,-47,54,15,28,24,-30,-117,-88,-100,124,83,41,11,-9,-103}, 205)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        btnDetBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,104,-4,-99,-27,-103,62,31,54,83,-80,-45,-11,-10,-80,79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-64,96,57,16,61,90,-92,-38,-1,-48,119,16,64,20,-76,-75,113,-112,41,0,45,75,-116,-54,-17,-48,103,1,66,4,-91,-66,97,-128,-39,56,93,122,68,-6,-97,-16,87,-66,-31,-79,-97,119,86,34,14,-29,-124}, 191), com.pp.gossiphub.Guard.d(new byte[]{20,0,-19,-109,-3,-47,83,64,32,25,-19,-56,-66,-55,73,67,43,12,-22,-125,-22,-75,101,115,91,58,14,-6,-41,-16}, 86)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,93,7,-96,-102,-92,-59,42,65,102,123,30,-70,-69,123,-102,63,61,55,81,-104,-44,-11,-35,113,22,113,14,-85,-115,-85,-52,39,72,97,89,-27,-126,-21,-126,39,53,95,121,122,60,-37,-4,-41,120,16,81,21,-78,-117,-78,-42,23,79,104,113,44,-53,-20,-49,104,1,121,5,-94,-117,98,73,-44,-6,-46,-72,-101,105,91,52,81}, 138), com.pp.gossiphub.Guard.d(new byte[]{-36,-56,-91,-37,53,25,27,24,-8,-63,-75,-112,102,17,17,11,-29,-60,-94,-53,34,125,45,11,-29,-62,-74,-126,111,8}, 158))));
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-43,100,5,125,1,-90,-66,-34,-5,-61,123,28,119,-40,-9,-112,-64,-108,52,57,49,86,-82,14,98,76,107,12,123,8,-95,-104,-91,-62,4,66,103,88,31,-71,-70,-68,-35,50,89,127,122,-10,-109,-20,83,114,23,118,15,-88,-110,-84,-51,34}, 39), com.pp.gossiphub.Guard.d(new byte[]{-123,-109,113,81,54,31,-79,-9,-82,-125,104,12,0,15,-16}, 215))));
        btnDetActivateKey.setTextColor(0xFF4F46E5);
        btnDetActivateKey.setTextSize(12.5f);
        btnDetActivateKey.setAllCaps(false);
        btnDetActivateKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetActivateKey.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnDetActivateKey.setBackground(cardBg(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));
        btnDetActivateKey.setOnClickListener(v -> showLicenseDialog(selectedGameId, null, false, false));

        detailLockedWrap.addView(btnDetBuyTg);
        detailLockedWrap.addView(space(7));
        detailLockedWrap.addView(btnDetActivateKey);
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{117,50,-8,-54,-81,-103,101,69,45,73,-33,-58,-76,-117,109,77,37,70,-96,-80,-98,61,90,-73,-38,-2,-11,119,16,122,20,-75,-116,-79,-42,39,-114,45,74,-96,-54,-17,-41,103,0,80,4,-92,-81,-95,-58,-57,-66,93,122,100,-6,-98,-39,-105,48,7,-12,-37,64,94,63,27,-89}, 82), com.pp.gossiphub.Guard.d(new byte[]{23,25,-9,-114,-22,-81,99,79,40,28,-18,-56,-94,-60,84,67,51,14,22,-16,-38,-5,-37,53,25,25,20,-11,-38,-95,-99,102,17,18,14,-32,-115,-28,-71,101,70,60,78}, 81))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{49,86,-82,-50,-22,-21,107,12,86,8,-95,-104,101,-124,37,55,33,71,114,-2,-101,-18,-101,60,6,56,80,-119,-43,-14,-51,114,23,96,-64,-18,-117,-54,-117,44,1,40,65,-127,-59,-30,-53,98,7,120,63,89,-112,-36,-3,-27,121,30,101,-42,-11,-110,-58,-110,55,0,47,73,-118,-52,-19,-7,-87,72,97,74,-27,-125,-50,-126,39,15,95,120,67,-4,-99,-14,89,120,17,112,21,-77,-76,-78,-41,6,79,104,83,-20,-115,-8,-119,47,32,-26,-75,104,66,59,65,-57,-2,-45,-72,-113,59,-38,-1,-64,119,16,107,20,-75,-75,-79,-42,39,-125,45,74,-115,-54,-17,-31,103,0,90,-60,-29,-124,-46,64,-97,56,28,60,93,-91,-39,-2,-38,118,19,106,19,-76,-74,-80,-55,54,-126,44,77,-113,-55,-17,-22,102,3,107,3,-92,-97,-96,-7,-33,-67,92,125,124,-7,-98,-48,-106,51,21,51,84,-82,16,-81,-56,61,76,109,85,-23,-114,-1,-122,34,35,35,68,-98,0,-33,-8,-24,124,29,106,25,-65,-74,-74,-45,60,-119}, 209),
                com.pp.gossiphub.Guard.d(new byte[]{-119,-71,-34,127,93,53,90,-23,-35,-91,-123,124,71,39,1,-79,-47,-87,-102,104,94,107,41,-27,-51,-90,-108,37,96,34,22,-32,-113,-19,-69,-108,114,72,46,24,-12,-37,-6,-43,102,86,33,20,-28,-113,-98,-127,109,82,106,46,-23,-54,-93,-106,36,66,55,21,-17,-78,-46,-78,-101,114,84,121,83,-73,-9,-79,-44,90,118,113,91,-81,-22,-88,-102,98,73,44,72,-50,-30,-27,-116,102,80,36,90}, 192)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,76,-26,-125,-5,-125,36,52,32,120,115,-3,-102,-29,90,121,30,123,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-29,74,-90,-120,39,64,-83,-60,-27,-58,97,7,62,62,91,-76,27,-70,-33,57,87,112,74,-12,-107,-1,-111,54,17,46,75,-117,-53,-20,-47,-88,71,96,99,-28,-123,-59,-127,38,62,94,123,67}, 169), com.pp.gossiphub.Guard.d(new byte[]{-114,-114,126,5,6,2,-20,-127,-17,-1,-72,111,89,40,18,-71,-4,-78,-128,124,87,54,82,-40,-12}, 200))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-78,-55,-17,-22,102,3,106,3,-92,-97,-96,-7,-50,125,27,86,26,-65,-89,119,-106,51,12,51,85,-106,-48,-23,-61,-83,76,109,70,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,58,61,58,95,-78,23,-74,-45,7,-109,50,87,-96,-49,-24,-46,108,13,114,9,-81,-86,-90,-61,27,67,101,106,-32,-71,-114,125,84,-55,-43,-74,-116,62}, 204), com.pp.gossiphub.Guard.d(new byte[]{108,51,28,-18,-49,-6,-86,121,65,51,85,-42,-46,-79,-102,101,95,110,75,-84,-7,-81,-102,124,72,52,0,-92,-117,-112,-114,111,107,23}, 63))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-66,-37,9,91,125,102,-8,-112,-47,-107,50,27,-3,17,-74,-99,-82,-54,11,75,108,68,-24,-128,-63,-123,34,17,-30,1,-90,-77,-34,-5,-62,123,28,94,24,-79,-100,-75,-46,45,82,119,72,47,-50,-21,-7,107,12,121,8,-95,-104,-91,-62,51,-126,33,70,121,-2,-101,-53,-101,61,62,-8,23,-80,-115,-76,-44,21,81,118,66,46,-51,-22,-54,106,14,79,7,-96,-70,-92,-59,60,-127,32,121,82,-3,-101,-42,-102,63,23,55,80,-85,-44,-11,-25,113,22,73,14,-85,-122,107,-118,47,24,39,64,-69,-60,-27,-12,97,7,62,62,91,-76,27,-72,-7,12,-105,54,83,-114,-45,-12,-49,112,9,73,13,-86,-103,-86,-50,15,-121,38,66,-93,3,-94,-57,31,127,25,80,28,-67,-107,-71,-34,41,86,115,94,-13,-107,-42,80,111,8,75,12,-83,-67,-87,-49,0,70,99,84,35,-62,-25,-27,-97,56,17,60,93,-94,-39,-1,-6,118,19,113,19,-76,-113,-80,-56,17,-115,44,77,-95,-55,-18,-40,102,3,116,3,-91,-90,96,-65,-40,50,92,124,125,-7,-98,-13,-106,50,51,-13,18,-73,-102,-81,-56,51,76,109,90,-23,-114,-21,-122,34,35,35,68,-87,26}, 94),
                com.pp.gossiphub.Guard.d(new byte[]{-55,-41,-71,-121,101,93,59,7,-78,-42,-79,-126,107,13,63,10,-4,-52,-24,-127,111,73,33,16,-94,-61,-91,-71,-111,111,89,123,54,-4,-50,-78,-102,53,118,42,2,-16,-61,-68,-50,34,12,9,5,-26,-37,-77,-58,-25,-92,-41,66,-13,-59,-52,-86,-110,110,94,122,16,-10,-105,-25,-43,96,82,34,81,-15,-63,-73,-103,101,70,47,83}, 154)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-48,123,29,84,24,-79,-103,-75,-46,45,82,119,101,-17,-120,-53,-116,45,0,-23,8,-95,-114,-91,-62,60,66,103,72}, 62), com.pp.gossiphub.Guard.d(new byte[]{102,34,1,-22,-43,-49,-2,-82,125,77,63}, 36))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-29,-110,55,15,47,72,-75,-52,-20,-25,105,14,88,6,-94,-81,-93,-60,49,-128,95,120,104,-4,-99,-22,-103,63,54,54,83,-68}, 21), com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-74,-112,108,80,36,64,44,-1,-53,-71}, 135))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,61,80,104,99,-19,-118,-28,-118,47,4,39,64,-68,-60,-27,-36,97,6,15,62,90,-101,-37,-4,-55,-72,87,112,93,-12,-107,-19,-111,55,48,46,75,-94}, 83), com.pp.gossiphub.Guard.d(new byte[]{-112,-104,97,21,32,28,-78,-28,-93,-118}, 216))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{33,71,88,48,29,123,55,-5,-52,-74,-108,126,21,19,28,-31,-62,-71,-97,46,101,45,25,-24,-58,-70,-57,45,5,11,19,-25,-49,-32,-113,-97,115,89,55,93,-71,88,113,108,-11,-110,-19,-110,55,26,47,72,-65,-52,-20,-19,-87,72,97,113,-27,-125,-60,-126,39,14,95,121,122,-4,-99,-22,89,120,17,69,21,-78,-103,-78,-41,32,-113,-98,-67,44,-53,-20,-37,104,0,77,5,-94,-76,-94,-58,11,-65,94,123,102,-5,-100,-21,-104,48,49,-11,20,-75,-76,-79,-42,55,78,107,64,-21,-115,-50,-120,34,2,-49}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{56,80,-66,27,116,-109,52,29,48,73,-80,-51,-22,-57,106,15,122,-57,-26,-125,-46,-125,37,32,32,121,76,-3,-101,-36,90,-66,-21,-82,-104,118,20,18,30,-3,-105,-17,14,-85,-74,-85,-52,55,72,97,76,-27,-125,-62,-126,39,8,-97,-13,-61,60,-37,-4,-40,120,16,91,21,-78,-125,-78,-41,58,79,104,76,-20,-115,-12,-119,46,46,38,67,-84,3,-94,-57,37,127,25,90,28,-67,-81,-71,-33,16,-106,-112,-102,118,64,54,9,-81,-127,-19,-81,100,67,39,27,-89,-119,-27,-73,102,80,55,5,95,-35,-46,-75,-107,58,22,120,48,-13,-40,-89,-45,-14,-105,-4,-113,41,42,44,77,-111,-55,-17,-32,-90,69,98,75,-30,-121,-1,-65,-39,2,92,124,125,57,121,39,6,-7,-51,-13,18,-73,-100,-81,-56,51,-116,-121,-123,106,67,103,48,-28,-56,-74,-121,33,-64,-103,-8,-99,58,4,58,95,-80,-41,-13,-47,-98}, 216) +
                com.pp.gossiphub.Guard.d(new byte[]{49,87,-90,0,109,75,-40,-49,-69,-98,98,6,6,11,-22,-52,-26,-64,31,-72,-101,-68,-35,37,89,127,104,-10,-110,-45,83,114,23,127,15,-87,-86,-84,-51,31,73,111,108,-26,-125,-20,-125,37,42,-32,63,88,-110,-36,-3,-44,121,30,105,22,-77,-67,-77,-44,57,80,104,99,-19,-118,-44,74,-95,72,97,73,-27,-125,-60,-126,39,14,95,120,85,60,10,106,73,-88,-121,-1,-43,-12,-107,-12,-111,54,16,46,75,-66,-53,-19,-18,-88,71,96,112,-28,-123,-4,-127,38,39,94,122,113,-5,-100,-58,-104,49,24,53,82,-83,-46,-9,-64,-81,78,107,105,-21,-116,-7,-120,32,43,37,66,-94,-62,-25,-34,-97,56,13,-4,27,-68,-127,-72,-47,40,85,114,67,-14,-106,-35,-113,40,0,-20,11,-84,-68,-88,-63,54,69,98,81,-30,-122,-57,-65,-40,26,-100,-16,-53,41,8,103,70,-75,84,117,103,-15,-105,-48,-114,42,43,43,76,-95,8,-89,-64,22,-124,35,68,-83,-64,-104,-43,-99,58,11,58,94,-107,-41,-16,-44,116,20,85,17,-74,-97,110,-115,42,62,42,78,-105,-57,-31,-30,100,5,106,-63,43,42,14,109,92,123,28,115,24,-79,-120,-75,-46,63,82,118,119,-17,-120,-27,77,-127}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{-84,-52,32,-121,-24,-64,71,108,100,34,-9,-43,-81,-1,-82,113,93,34,93,-71,88,113,108,-11,-110,-19,-110,55,26,47,72,-65,-52,-20,-19,-87,-128,39,64,-67,-60,-27,-50,97,7,62,62,91,-128,27,27,48,-72,-8,-104,-43,-12,-107,-21,-111,54,29,46,74,-117,2,106,-119,46,50,38,67,-70,-61,-28,-39,96,56,51,61,90,-124,-38,-1,-42,119,16,107,20,-75,-126,-79,-41,8,78,107,92,43,-54,-17,-19,103,0,117,4,-92,-81,-95,-58,-34,126,27,98,27,-68,-119,120,-105,48,19,52,84,-107,-47,-10,-7,110,10,75,-53,-22,-113,-51,-121,32,58,36,68,-119,1,-96,-7,-8,125,26,92,26,-65,-89,-73,-47,18,84,117,92,49,-48,-23,-62,109,10,117,10,-81,-128,-89,-64,59,68,101,78,-31,-121,-72,126,-99,58,40,-6,25,-66,-113,-74,-45,42,83,116,65,-16,-120,-61,-115,42,6,-22,9,-82,-78,-90,-61,52,67,100,77,-32,-72,-71,124}, 76),
                com.pp.gossiphub.Guard.d(new byte[]{0,126,79,-38,-52,-68,-53,45,101,41,18,-24,-58,-84,-61,69,78,51,44,23,-19,-100,-109,-101,107,90,56,4,-75,-97,-13,-67,97,85,33,78,-35,-51,-91,-113,101,15,103,18,-22,-124,-80,-118,110,87,31,42,21,-7,-101,-75,-113,125,69,58,20,-19,-99,-40}, 49) +
                com.pp.gossiphub.Guard.d(new byte[]{32,31,112,32,-2,-56,-94,-53,104,92,42,5,-22,-64,-28,-50,60,1,103,12,7,-13,-33,-5,-69,117,84,112,86,-72,-118,-13,-126,120,83,36,78,-56,-62,-82,-104,110,81,103,73,-91,-25,-84,-117,111,83,31,113,93,-49,-34,-88,-113,125,23,21,26,-3,-35,-14,-34,48,104,43,0,-1,-117,-25,-41,40,102,54,21,-24,-38,-30,-114,114,63,114,50,31,-16,-102,-113,-103,123,67,48,90,-103}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{-124,-8,-43,51,96,55,3,-26,-54,-18,-82,99,66,36,78,-88,-59,-87,-118,119,87,49,65,-27,-23,-37,-81,-123,59,89,44,11,-29,-39,-72,-111,97,18,62,2,-21,-53,-65,-52,123,75,48,7,-14,-46,-27,-52,102,12,38,78,95,-75,-116,-20,-53,42,9,119,36,-13,-57,-94,-106,59,17,118,79,-20,-62,-93,-104,126,90,104,5,-23,-60,-74,-121,34,66,47,54,16,-67,-40,-87,-107,105,75,119,2,-6,-108,-8,-57,33,0,110,100}, 183) +
                com.pp.gossiphub.Guard.d(new byte[]{45,22,119,34,-12,-60,-13,-43,80,121,111,47,-8,-40,-92,-54,89,68,38,31,-94,-124,-21,-106,116,82,81,45,93,-5,-55,-65,-100,118,23,23,60,-76,-4,-100,-40,48,91,33,77,-17,-39,-85,-113,124,7,96,69,-9,-58,-80,-105,101,63,93,40,15,-17,-43,-76,-99,101,22,58,6,-9,-41,-93,-125,47,79,56,24,-28,-57,-88,-100,110,69,36,8,-17,-37,-32}, 25)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{-12,-77,-60,83,-48,-48,-77,-124}, 22));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,123,1,-89,-108,-34,-5,-46}, 132), com.pp.gossiphub.Guard.d(new byte[]{100,36,7,-20}, 44)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,102,-16,-120,-55,-115,42,5,42,79,-80}, 179), com.pp.gossiphub.Guard.d(new byte[]{105,44,1,-18,-39}, 46)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,52,75,109,110,-24,-127,-39,-123,34,28,34,71,-126,-1,-104,-27}, 78), com.pp.gossiphub.Guard.d(new byte[]{-4,-85,-103,120,66,36,14,-5}, 175)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{33,12}, 67).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-35,-109,-121,107,71,47}, 111), com.pp.gossiphub.Guard.d(new byte[]{-14,-40}, 151)));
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

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{72,44,10,-17,-53,-101,-105,103,77,37,56,12,-4,-47}, 41), com.pp.gossiphub.Guard.d(new byte[]{74,53,20,15,-19,-121,-13,-44,110,23,53,18,-71,-59,-92,-126,103,84,35,27,-47,-49,-93,-97}, 34));
        if (url == null || url.trim().isEmpty()) url = com.pp.gossiphub.Guard.d(new byte[]{-88,-85,-118,109,79,97,85,-74,-52,-7,-101,112,27,35,2,-32,-59,-86,-99,121,115,41,5,-3}, 192);
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{30,-31,-64,-93,-127,43,31,96,26,-93,-63,-82,-59}, 118) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{42,-8,-48,-66,-99,107,89,58,86,-44,-48,-66,-101,127}, 126), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-78,-104,106,74,18,11,-22,-57,-84,-101}, 147), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-77,-100,97,66,57,31,-26,-52,-66,-119,101,91}, 212), com.pp.gossiphub.Guard.d(new byte[]{-38,-45,-88,-119,112,72,119,62,-12,-58,-79,-99,99}, 157), com.pp.gossiphub.Guard.d(new byte[]{88,53,20,-74,-38,-77,-121,115,86,53,16,-3,-54,-67,-61,107,68,57,26,-31,-41,-82,-124,118,65,45,19}, 59),
                    com.pp.gossiphub.Guard.d(new byte[]{52,-29,-41,-78,-122,34,98,47,54,16,-67,-2,-76,-107,106,76,119,-108,21,22,-13,-73,127,85,61,9,-12,-116,41,106,-85,8,4,9,-20,-54,-80,-62,-29,-96,-99,126,58,-7,-42,-87,-39,-6,-73,-12,85,-40,-42,-92,-108,124,15,-84,-19,46,-117,-117,-96,40,102,51,17,-21,-125,-110,-115,97,102}, 103), com.pp.gossiphub.Guard.d(new byte[]{-13,-113,-112,-86}, 161), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{17,120,127,58,-8,-33,-5,-56,41,10,97}, 33)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{28,-30,-49,-96,-113,125,64,46,18}, 110), com.pp.gossiphub.Guard.d(new byte[]{-14,-48,-67,-106,121,79,122,49,-15,-61}, 160), com.pp.gossiphub.Guard.d(new byte[]{-19,-62,-95,-59,120,70,43,12,-29,-47,-22,-117,107,85}, 142),
                    com.pp.gossiphub.Guard.d(new byte[]{-111,-98,121,65,61,77,110,43,104,-55,90,72,37,14,-31,-41,-79,-63,-30,-97,-100,125,47,-17,-37,-66,-99,55,116,44,4,-14,-63,-94,-48,-19,-82,-17,76,-54,-33,-67,-121,42,96,44,22,-26}, 210), com.pp.gossiphub.Guard.d(new byte[]{33,-35,-2,-124}, 115), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{73,-81,-105,-110,-112,119,19,96,65,-94,-103}, 121)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-8,-46,-72,-105,100,85,39,1,-6,-63,-76,-126}, 155), com.pp.gossiphub.Guard.d(new byte[]{-21,-81,-121,106,87,99,33,-13,-43,-42,-83,-104,110}, 168), com.pp.gossiphub.Guard.d(new byte[]{68,41,8,-86,-15,-93,-104,71,126,83,52,18,-4,-108,-102,-112,118,89,38,55,-31,-57,-72,-125,106,92}, 39),
                    com.pp.gossiphub.Guard.d(new byte[]{30,11,-23,-45,-5,-71,118,81,57,5,-75,86,83,80,49,118,58,11,-31,-116,-121,-123,106,67,103,-124,5,6,-29,-96,110,79,76,42,93,126,59,120,-39,84,82,32,16,-8,-109,-112,-120,96,78,61,30}, 95), com.pp.gossiphub.Guard.d(new byte[]{-28,-102,-69,71}, 182), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{-8,-48,38,97,33,0,-94,-109,-16,-19,-56}, 200)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{43,21,-1,-43,-80,-116,111,72,46,58,12}, 72), com.pp.gossiphub.Guard.d(new byte[]{0,16,-8,-48,-53,-79,-35,81,82,52,28,-22,-105,-126,-116,119,92,61,31}, 67), com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-16,-59,-88,-114,124,74,46,2,-12,-45,-3,-111,99,73,63,26,-30,-63,-94,-124,108,90}, 33),
                    com.pp.gossiphub.Guard.d(new byte[]{-6,-81,-115,119,23,21,26,-3,-35,-95,-47,-14,-81,-20,77,-53,-50,-89,-102,40,-59,-58,-57,-92,-16,-73,-109,103,122,30,-65,-4,57,-102,-107,-99,97,83,57,84,-47,-53,-95,-111,124,93}, 187), com.pp.gossiphub.Guard.d(new byte[]{124,2,35,-33}, 46), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{9,111,87,-46,-48,-73,-45,32,1,98,89}, 57)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{111,87,51,22,-6,-41}, 31), com.pp.gossiphub.Guard.d(new byte[]{13,21,-11,-102,-109,-103,122}, 93), com.pp.gossiphub.Guard.d(new byte[]{87,60,31,-65,-64,-90,-128,35,70,42,7}, 52),
                    com.pp.gossiphub.Guard.d(new byte[]{31,8,-24,-44,-6,-70,119,94,56,6,-76,81,82,83,48,109,33,2,-1,-33,-81,-101,123,7,-92,-27,38,-125,-111,-107,97,120,91,125,62,-30,-54,-72,-117,100,22,-73,-12,49,-110,-112,-123,123,65,96,56,-22,-38}, 94), com.pp.gossiphub.Guard.d(new byte[]{103,27,60,-58}, 53), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-30,-56,48,107,43,14,-84,-103,-6,-37,62}, 210)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{124,81,48,82,-10,-33,-85,-97,114,81,52,25,-10,-63,-1,-105,96,93,62,5,-5,-62,-88,-102,101,73,55}, 31);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{70,60,17,-6,-43,-69,-122,100,88}, 52).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{81,62,29,-95,-36,-94,-113,96,79,61,70,-17,-49,-79}, 50);
        if (com.pp.gossiphub.Guard.d(new byte[]{57,17,-7,-40,-91,-106,102,70,59,2,-11,-35}, 90).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{114,95,34,64,-33,-51,-78,-83,104,69,46,8,-30,-118,-128,-118,96,79,76,29,15,-23,-46,-87,-100,106}, 17);
        if (com.pp.gossiphub.Guard.d(new byte[]{-95,-109,121,111,74,50,17,-14,-44,-68,-118}, 194).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{78,35,6,-92,-60,-79,-108,114,64,54,26,-10,-64,-89,-15,-99,111,69,43,14,-10,-43,-66,-104,112,70}, 45);
        if (com.pp.gossiphub.Guard.d(new byte[]{-59,-67,-99,120,80,61}, 181).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{31,-12,-41,-9,-120,126,88,123,30,-14,-33}, 124);
        if (com.pp.gossiphub.Guard.d(new byte[]{-83,-122,123,84,47,21,-20,-62,-80,-125,111,109}, 202).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-52,-95,-128,34,70,47,27,-17,-62,-95,-124,105,70,49,79,-25,-16,-51,-82,-107,107,82,56,10,-11,-39,-89}, 175);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{54,31,-4,-35,-92,-100,99,75,59,10,-24,-44}, 81).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{-7,-59,-86,-125,98,82,45,13,-9}, 139).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{11,-17,-57,-86,-105,96,80,52,9,12,-5,-49}, 104).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{31,-23,-61,-87,-116,120,91,60,26,-10,-64}, 124).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{56,14,-24,-49,-91,-114}, 72).equals(k)) return 4;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-39,-85}, 176))) item.put(com.pp.gossiphub.Guard.d(new byte[]{27,-11}, 114), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-57,-81,-127,-99,114,88,56}, 162), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{83,61}, 58), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{38,24,-28,-61,-85}, 82), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-128,99,116,95,58,25,-60,-44,-72,-107,114}, 194), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-19,-56,-95,-120,111,66}, 109), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-93,-102,108,89,37,31,-26,-52}, 208), com.pp.gossiphub.Guard.d(new byte[]{16,19,-1,-102,-101,-105,120,69,33,84,113,50,115,-48,78,91,57,3,-85,-6,-91,-119,126}, 93)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-1,-54,-85,-88,123,90,48,22}, 61), com.pp.gossiphub.Guard.d(new byte[]{-16,-114,-81,-85}, 162)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{36,6,-11,-47,-101,-106,114,69,33,43,27,-7}, 72), com.pp.gossiphub.Guard.d(new byte[]{-124,-28,-46,85,85,44,78,-65,-100,-7,-36}, 180)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{-67,-122,96,114,58,14,-8,-38,-95,-120,104,122,39,12,-26,-60}, 208), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-2,-33,-91,-120,99,71,47}, 142));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{93,111,40,-29,-58,-80}, 57), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{93,111,40,-12,-47,-96}, 57), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-92,-20,-50,66,73,40,30}, 192), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-54,-2,-36,84,72,45,28}, 174), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{64,34,12,-20,-9,-78,-107,97}, 44), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{59,31,-13,-47,-116,-112,117,68}, 87), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-15,-35,32,87}, 212), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-43,-73,-97,120,94,15,30,-3,-35,-66,-113,122,92,105,10,-22,-57,-94,-114}, 180);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-51,-86,-121,108,72}, 44), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-33,-74,-101,112,107,63,27,-14,-43,-95,-99,104,95,20,0,-6,-57,-87}, 60), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{118,85,33,29,-27,-41}, 23), false)) return -1L;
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,5,54,83,-127,-45,-12,-48}, 121), com.pp.gossiphub.Guard.d(new byte[]{-118,-118,103,72,39,5}, 198));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,33,82,119,78,-17,-120,-54,-116,45,1,41,78,-104,-58,-29,-38,99,4,70,0,89,-80}, 85), com.pp.gossiphub.Guard.d(new byte[]{49,-11,-35,-65,-115,113,90,51}, 125));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{120,37,75,-41}, 154) + d + com.pp.gossiphub.Guard.d(new byte[]{-121,38,67,-94,-61,-28,-34,96,57,22,-3,28,-67,-106,-71,-34,41,86,115,97,-13,-108,-18}, 167), com.pp.gossiphub.Guard.d(new byte[]{-13,-84,-36,78}, 17) + d + com.pp.gossiphub.Guard.d(new byte[]{-73,-46}, 211) + h + com.pp.gossiphub.Guard.d(new byte[]{-36,-13,-98,116,86,59}, 180));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{38,127,-111,1}, 196) + h + com.pp.gossiphub.Guard.d(new byte[]{103,-122,35,60,35,68,-87,-64,-104,-45,-99,58,36,58,95,-90,23,-74,-45,56,83,116,79,-16,-119,-37,-115,42,20}, 71), com.pp.gossiphub.Guard.d(new byte[]{-52,-47,-1,-85}, 46) + h + com.pp.gossiphub.Guard.d(new byte[]{3,-86,-59,-83,-127,114}, 107));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,96,-12,-108,-43,-111,54,7,46,75,-78,4,-86,-49,13,71,97,104,-28,-123,-19,-127,38,33,94,123,105,-5,-99,-44,-104,49,41,53,82,-84,-46,-9,-35,-81,78,107,68,-21,-115,-50,-120,33,33}, 183), com.pp.gossiphub.Guard.d(new byte[]{13,13,-11,-128,-2,-67,-119,117,77,63}, 67));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-40,105,14,121,6,-93,-93,-93,-60,42,64,25,65,29,-70,-123,-70,-33,31,87,112,91,52,27,-78,-41,62,79,105,106,-20,-116,-43,-119,46,25,38,67,-94,3,-94,-57,54,127,25,90,28,-67,-115,121,-104,49,30,53,83,-108,-46,-9,-9,-90}, 44), com.pp.gossiphub.Guard.d(new byte[]{-47,-43,-67,-97,109,81,58,19,-75,-100,-99,-105,103,85,61,78,-56,-44,-69,-125,123,77,52,79}, 157));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{113,80,115,63,-36,-3,-17,-105,116,85,50,70,-87,-64,-81,-36,104,73,99,3}, 21), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{71,-82}, 103) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{118,-107,50,21,50,87,-81,-49,-24,-59,-84}, 86) + h + com.pp.gossiphub.Guard.d(new byte[]{-29,2,-89,-72,-33,-8,-43,124,28,87,25,-66,-88,-74,-45,42,-109,50,87,-68,-49,-24,-45,108,13,95,9,-82,-104}, 195), d + com.pp.gossiphub.Guard.d(new byte[]{-91,-64}, 193) + h + com.pp.gossiphub.Guard.d(new byte[]{59,82,-3,-43,-87,-102}, 83))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-82,77,106,115,-22,-113,-32,-121,33,40,36,69,-99,-63,-26,-31,94,125,26,119,26,-65,-122,-73,-48,0,84,117,77}, 142), h + com.pp.gossiphub.Guard.d(new byte[]{78,101,8,-26,-60,-75}, 38))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,104,117,44,5,-26,-49,-87}, 205))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-115,-124,121,75}, 117))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-115,82,66,42,7,-20}, 176))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{63,30,-1,-28,-77,-99,71,67,57,30,-15,-35}, 94))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{112,83,44,49,-1,-55,-83,-104,108,91,47,57,-15,-53,-88,-121,111}, 17))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-6,-39,-70,-89,99,89,62,17,-3,-19,-76,-120,127}, 155))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{43,10,-21,-8,-95,-124,105,70,29,13,-23,-4,-37,-77,-113,126,73,6,18,-28,-39,-69}, 74))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{70,37,6,-37,-62,-82,-115,111,104,97,47,25,-24,-33,-83}, 39))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-46,-79,-110,79,92,43,12,-32}, 179))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-75,-112,122,64,55,46,-5,-54,-73}, 152))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-28,-44,-94,-122,104,68,41,15,-43,-56,-68}, 146))
                .apply();
        refreshLicenseBadge();
        renderGameCatalogCards();
        renderHomeLastUsedGame();
        try { stopService(new Intent(this, OverlayService.class)); } catch (Throwable ignored) {}
        if (dashboardView != null) dashboardView.setVisibility(View.GONE);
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
            if (com.pp.gossiphub.Guard.d(new byte[]{3,41,-33,-11,-116,-70,85}, 77).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{7,49,-38,-30,-103,-77,77,107,0,36}, 81).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-34,-23,-120,-75,79,105,14,42}, 141).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{118,19,108,19,-75,-74,-80,-55,56,77,106,67,42,-55,-18,-43,102,3,81,3,-92,-128,111,-65,-40,18,92,125,111,-7,-97,-38,-106,51,12,51,84,-69,-48,-23,-48,109,11,84,10,-81,-106,-89,-64,53,68,100,111,-31,-122,-98}, 150), com.pp.gossiphub.Guard.d(new byte[]{10,29,-28,-59,-68,-101,125,18,61,31,-20,-59,-88,-120,43,69,59,72,-30,-34,-75,-115,113,71,37}, 89)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{42,9,-28,-50,-96,-128,92,69,32,13,26,-19}, 73), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,22,35,68,-65,-64,-103,-39,-99,58,3,58,94,-97,-41,-16,-35,116,20,95,17,-74,-105,110,-115,42,45,42,79,-94,-57,-32,-60,100,4,69,1,-90,-128,30,-67,-38,34,90,126,103,-9,-111,-46,-108,53,41,49,87,-120,20,109,-116,45,37,41,78,-128,6,-91,-62,20,66,102,103,31,-72,-109,124,-101,60,54,56,81,-128,-43,-14,-37,-78,81,118,93,-18,-117,-39,-117,44,8}, 102), com.pp.gossiphub.Guard.d(new byte[]{111,43,2,-27,-15,-51,-72,-36,110,74,61,25,-29,-45,-79,-50,51,70,57,25,-4,-114,-86,-115,102,79,105,1,-12,-122,-87,-117,96,73,36,4}, 35))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,4,65,102,117,30,-69,-99,-69,-35,30,88,113,105,53,-44,-11,-31,-79,80,105,123,-19,-117,-58,-118,47,7,39,64,-69,-60,-27,-3,97,6,1,62,91,-82,-37,-4,-18,-72,87,112,111,-12,-108,-43,-111,54,58,-18,13,-86,-110,-86,-49,18,71,97,104,-28,-123,-39,-127,39,24,-112,-13,-46}, 68), com.pp.gossiphub.Guard.d(new byte[]{-36,-42,-72,-97,112,83,55,31,-73,-61,-91,-112,114,70,52,3,-81,-120,-19,-113,106,94,40,4,-24,-63,-21,-54,45}, 159)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-99,109,84,50,58,-14,-58,-80,-110,105,112,80,2,31,-12,-34,-68}, 171), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-30,-42,-92,-109,-117,65,75,57,9,-23,-48,-73,-103,73,91,53,30,-9}, 100), com.pp.gossiphub.Guard.d(new byte[]{-103,-23,-42}, 168));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{90,63,27,-53,-63,-73,-128,101,70,60,8,-24,-12,-68,-116,122,84,47,10,-22,-4,-95,-114,100,122}, 55), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-59,-73,-121,114,84,96,60,8,-11,-41,-66,-90,113,83}, 133), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-73,-99,102,94,35,1,-20,-56,-108,-97,123,68}, 211), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-18,-58,-84,-119,116,67,26,10,-20,-42,-92,-109}, 108), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{62,5,-54,-46,-68,-128,114,85,16,27,-3,-56,-86,-98,108}, 87), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{1,-22,-61,-89,-100,98,72,36,10,-32,-57,-98,-115,-112,122,88}, 108), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-26,-49,-85,-112,102,76,32,14,28,-5,-30,-79,-98,105,74,57,16,-13}, 104), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-77,-101,124,90,12,6,-12,-36,-86,-119,127,77,38}, 184), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{123,93,53,30,-8,-22,-96,-106,126,84,55,29,-17,-64}, 26), admTg).apply();
    }

    private void syncOnlineCatalogInternal(final boolean notifyOnDone) {
        if (catalogSyncInFlight && !notifyOnDone) return;
        catalogSyncInFlight = true;
        if (notifyOnDone || (activeMainTab == 1 && gamesContainer != null)) {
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-73,-50,-21,-46,107,12,121,8,-96,-85,-91,-62,46,66,103,94,31,-72,-115,124,-101,60,19,56,81,-88,-43,-14,-32,114,22,79,15,-88,-109,108,-117,44,6,40,65,-72,-59,-29,-4,98,7,104,63,88,-94}, 209), com.pp.gossiphub.Guard.d(new byte[]{-21,-77,-99,121,86,60,88,-29,-39,-11,-122,118,83,50,24,-81,-35,-88,-98,125,79,59}, 190))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{79,38,11,-32,-41}, 40));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-89,-126,97,73,37,59,33,-6,-35,-74,-97,106}, 196), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-89,-107,116,124,55,17,-28,-2,-54,-72}, 198));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,91,11,-83,-82,-88,-63,40,-123,36,69,-111,1,-96,-7,-52,125,26,101,26,-65,-65,-73,-48,45,84,116,117,-15,-106,-25,-114,42,33,43,76,-79,8,-89,-64,3,68,101,72,-31,-122,-98,-66,-38,27,91,124,102,56,-41,-16,-51,116,21,124,17,-73,-94,-82,-53,38,75,108,65,-24,-128,-53,-123,34,11,-29}, 142), com.pp.gossiphub.Guard.d(new byte[]{-37,-42,-94,-108,120,92,53,81,-74,-113,-94,-124,111,78,36,26,-19,-121,-75,-100,106,64,39,5,-95}, 152))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,109,20,-75,-115,-79,-42,22,78,106,97,-21,-116,-36,72,103,0,105,4,-92,-81,-95,-58,-48,126,27,108,27,-67,-76,-72,-47,51,-107,52,85,-85,-47,-9,-16,110,10,75,11,-84,-78,-88,-64,1}, 151), com.pp.gossiphub.Guard.d(new byte[]{59,-2,-56,-90,-60,101,67,40,12,26,-6}, 104))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-1,-40,-91,-122,125,67,58,16,-30,-51,-95,-97}, 152).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{19,-17,-4,-43,-72,-120,115,83,45}, 97).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-60,-82,-124,107,80,33,19,-11,-10,-51,-72,-114}, 167).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{119,65,43,1,-28,-64,-93,-124,98,78,56}, 20).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-71,-127,100,76,33}, 177).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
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
        outerCard.setElevation(dp(2));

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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,1,50,87,-82,-49,-24,-22,108,13,102,9,-81,-86,-90,-61,52,67,101,102,-32,-71,-114,-67,-38,36,-102,59,120,-75,22,-75,-46,57,82,118,125,-17,-120,-1,-116,44,45,-23,8,-95,-106,-91,-61,4,66,103,65,31,-72,-126}, 117), com.pp.gossiphub.Guard.d(new byte[]{120,26,48,-61,-15,-99,-73,45,-50,-53,-56,-87,-6,-126,-89,65,125,99,54,-50,-128,-17,-110,-68,69}, 52))));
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
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{8,42,-54,-114,-112,-82,79,75}, 70) : com.pp.gossiphub.Guard.d(new byte[]{54,-52,-19,-107}, 100));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,100,13,-85,-90,-86,-49,58,71,97,104,-28,-123,-19,-127,38,33,94,123,84,33,26}, 144), com.pp.gossiphub.Guard.d(new byte[]{56,-17,-45,-74,-38}, 126)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-95,-113,-97,62,90,-81}, 129) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,7,64,25,116,29,-70,-102,-70,-34,31,87,112,106,46,19}, 67), com.pp.gossiphub.Guard.d(new byte[]{127,57,12,-26,-46,-96,-128,57,2}, 42)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,108,-24,-128,-53,-123,34,12,34,71,-66,-1,-104,-56,-100,60,55,57,94,-120,-42,-13,-53,115,20,124,-48,47,-52,-51,-50,-85,-118}, 171), com.pp.gossiphub.Guard.d(new byte[]{94,93,41,21,-19,-33,-7,-40,-11,-74,-9,84,-77}, 31)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,17,34,71,-107,-1,-104,-4,92,-69,88,89,90,55,22,-75,-46,35,82,119,79,-17,-120,-20,-116,45,21,41,78,-87,6,-91,-62,41,66,102,109,31,-72,-115,-68,-36,5,89,127,124,-10,-109,-56,-109,52,25}, 101), com.pp.gossiphub.Guard.d(new byte[]{63,-3,-46,-69,-118,106,13,108,-119,10,11,-24,-57,84,64,32,6,-25,-52,-32,-115,-101,108,73,50,8,-4,-36}, 115)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-63,114,23,110,15,-88,-86,-84,-51,50,73,111,96,-26,-125,-20,-125,37,44,32,121,70,39,28}, 53), com.pp.gossiphub.Guard.d(new byte[]{118,48,27,-14,-40,-90,-111,41,18}, 58)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-65,-98,63,124,-71,26,121}, 159) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,29,90,127,80,-9,-112,-25,-108,53,39,49,86,-82,14,109,-114,11,8,-23,-56}, 93), com.pp.gossiphub.Guard.d(new byte[]{29,6,-2,-54,-86,-51,44,-55,-54,-53,-88,-121}, 82)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-79,-62,-25,-11,-97,56,28,-4,-37,-8,-71,-6,87,-74,85,114,89,-14,-106,-35,-113,40,31,44,76,-121,-55,-18,-56,102,3,122,3,-92,-119,96,-65,-40,59,92,124,125,-7,-98,-63,-106,50,53,51,84,-71}, 197), com.pp.gossiphub.Guard.d(new byte[]{-119,-117,96,73,36,4,95,-66,95,92,89,58,25,14,30,-13,-62,-12,-93,126,80,62,28}, 197)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-22,107,12,99,8,-95,-121,-91,-61,4,66,103,127,-33,-4,-67,-26}, 46), com.pp.gossiphub.Guard.d(new byte[]{123,61,8,-22,-34,-84,-56,-27,-90,-1}, 46)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,4,45,75,-122,-54,-17,-38,103,1,66,-60,-31,-94,-5}, 112), com.pp.gossiphub.Guard.d(new byte[]{-101,-105,96,90,48,26,-79,82,79,84}, 215)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-97,56,23,60,92,-105,-39,-2,-59,118,18,89,19,-76,-98,-80,-55,48,77,106,67,42,-53,-56,-35}, 127), com.pp.gossiphub.Guard.d(new byte[]{47,-14,-36,-78,-120,58,-37,-40,-51}, 127)));
                btnAct.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 10, 0, 0));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-2,-111,54,16,46,75,-76,-53,-19,-28,104,1,98,5,-94,-99,-94,-57,48,127,24,98,28,-67,-98,121,-102,23,12}, 20), com.pp.gossiphub.Guard.d(new byte[]{-126,-128,112,66,43,13,-13,-65,92,93,70}, 198)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{68,38,21,-15,-5,-92,-125,108,69,96,55,25}, 40), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-4,-50,-67,-103,83,76,43,4,-19,-8,-81,-127}, 144), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{74,111,16,59,-36,-106,-122,-96,82,96,5}, 27))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-39,-11,-128,-90,49,101,28,43,-55}, 149));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-4,-56,-76,-128,36,11}, 105) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-22,-110,-99,-103,109,92,44,30,-14,-118,-31}, 116) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,56,61,90,-79,-38,-1,-48,119,16,107,20,-75,-126,113,-112,41,40,45,74,-93,-54,-17,-38,103,0,80,-60,-29,-124,-44,-128,-39,46,93,122,69,58,-39,-2,-32,118,18,83,19,-76,-97,-80,-55,54,77,106,69,-22,-114,-54,-121,32,28,-28,-53}, 128) + libCount + com.pp.gossiphub.Guard.d(new byte[]{14,102,-121,4,55,-30,1,-90,-75,-34,-6,-15,123,28,107,24,-80,-79,117,-108,53,30,49,86,-79,14,-83,-54,51,74,110,111,-25,-128,-38,-124,37,29,33,70,125,-2,-101,-28,91,122,31,78,23,-79,-76,-76,-43,32,81,119,110,-18,-117,-28}, 39),
                         com.pp.gossiphub.Guard.d(new byte[]{-24,-110,-73,85,122,19,50,-46,-107,-109,-78,95,116,3,79,-90}, 189) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-4,-44,-15,-78,-13,80,-37,-17,-99,-52,71,107,28,38,-60,-18,-27,-85,81,2,2,33,45,-38}, 213))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-19,-108,53,30,-15,16,-87,-71,-83,-53,12,74,111,70,-25,-128,-3,68,99,4,82,-64,31,-72,-105,-68,-36,23,89,126,69,-10,-110,-39,-109,52,30,48,73,-80,-51,-22,-61,106,15,112,7,-96,-117,-92,-60,0,65,102,102,-34,53}, 23) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{50,-34,-3,-16,-68,90,98,30,46,-52,-5,-121,-87,82,5,3,34,-49,-28,-109,-1,-42}, 115) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{110,70,103,36,97,-62,81,108,126,16,46,-68,-99,-6,-65,93,118,2,32,-58,-10,-127}, 71)));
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-3,-114,43,18,43,76,-114,-56,-31,-54,101,3,78,2,-89,-112,-33,-7,-6,124,29,106,25,-66,-120,-74,-45,48,83,117,118,48,-49,-24,-30,108,13,77,-55,-24,-127,-47,-123,35,36,34,71,-82,63,-34,-5,-44,123,29,94,24,-79,-79}, 17), com.pp.gossiphub.Guard.d(new byte[]{-14,-76,-38,84,89,35,21,-3,-108,-70,-100,49,125,54,78,-63,-59,-87,-104,104,90,62}, 188))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,59,45,75,-128,-54,-17,-64,103,1,78,-60,-29,-124,-57,-128,-39,54,93,122,73,-6,-97,-51,87,118,19,65,19,-76,-127,-80,-55,48,-115,44,77,-99,-55,-17,-32,102,3,106,-61,-30,-121,-22,-65,-40,35,92,125,105,-7,-97,-56,-106,51,10,-13,18,-73,-97,-81,-56,51,76,108,117,-23,-114,-17,-122,35,27}, 112), com.pp.gossiphub.Guard.d(new byte[]{12,14,-96,-54,-48,-79,-109,120,81,60,28,-73,-15,-76,-103,118,65,113,41,-22,-38}, 66)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{52,85,-99,-47,-10,-24,-82,77,106,67,-22,-113,-10,-121,32,11,36,68,-123,1,-96,-7,-21,125,27,80,26,-65,-112,-73,-47,30,-108,51,84,-122,-48,-24,-23,109,10,101,-54,-23,-114,-19,-122,35,26,35,68,-110,-64,-104,-63,-99,58,5,-6,25,-66,-104,-74,-45,42,83,117,110,-16,-119,-26,-115,42,20}, 212), com.pp.gossiphub.Guard.d(new byte[]{-104,-102,52,116,51,28,-11,-36,-18,-85,99,94,36,13}, 214)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-104,100,80,116,-109,52,20,48,72,-119,-51,-22,-2,106,14,79,-57,-26,-125,-45,-125,37,38,32,121,80,61,-36,-3,-36,121,31,80,22,-77,-94,-77,-43,16,80,105,70,45,-52,-19,-17,105,14,98,6,-93,-120,-93,-60,63,-128,95,120,68,-4,-100,-35,-103,62,22,54,83,-86,-45,-12,-63,112,8,73,13,-86,-101,106,-119,46,48,38,67,-69,-61,-28,-54,96,57,33,-3,28,-67,-106,-71,-34,2,86,114,121,-13,-108,-23,80,111,8,104,12,-84,-83,-87,-50,18,70,98,99,35,-62,-25,-11,-97,57,54,60,93,-69,25,-72,-47,38,85,114,76,-14,-105,-15,-113,40,18,44,77,-92,9,-88,-63,19,69,98,83,-30,-122,-63,-65,-40,53,92,126,94}, 185), com.pp.gossiphub.Guard.d(new byte[]{-127,-112,110,87,76,59,93,-49,-49,-75,-117,125,23,57,7,-76,-57,-77,-127,48,91,38,8,-84,-20,-93,-113,124,7,4,10,-4,-125,-85,-113,32,119,91,60,24,-2,-56,-7,-116,120,22,39,17,-9,-41,-76,-99,47,79,109,11,-22,-57,-84,-56,108,67,60,74}, 195))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-26,98,7,104,63,89,-112,-36,-3,-43,-71,88,113,94,-11,-110,-19,-110,55,30,-17,14,-85,-118,-85,-52,54,72,96,121,-27,-125,-60,66,97,6,7,62,91,-94,-37,-4,-55,120,16,91,21,-78,-87,114,-111,54,58,46,75,-68,-53,-19,-18,-88,71,96,67,-28,-124,-59,-127,38,9,94,122,125,-5,-100,-15,88,119,16,80,20,-75,-105,-79,-42,35,78,107,82,43,-54,-17,-48,103,0,123,4,-91,-110,-95,-57,-14,126,27,70,-37,-6,-97,-51,-105,49,56,52,85,-96,-47,-10,-48,110,10,83,11,-84,-105,-88,-63,54,-123,36,69,-105,-63,-26,-17,-98,58,61,59,92,-79,-40,-14,-46}, 37), com.pp.gossiphub.Guard.d(new byte[]{43,-20,-60,-4,-102,116,86,44,31,-13,-57,-12,-128,119,80,34,12,-26,-115,-89,-114,115,94,39,21,-30,-123,-85,-111,34,66,44,58,31,-17,-100,-94,-107,108,74,119,5,-16,-43,-95,-111,121,16,41,7,-31,-40,-82,-104,39}, 127)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,89,-32,-71,-128,-67,-38,43,90,126,117,-9,-112,-49,84,115,20,68,16,-88,-93,-83,-54,57,74,111,87,-25,-127,-38,-124,37,28,33,70,79,62,-35,-6,-18,122,31,104,23,-79,-76,-76,-43,58}, 163), com.pp.gossiphub.Guard.d(new byte[]{48,-2,-44,-79,-99,46,126,41,10,-8,-54,-96}, 115)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{21,17,-21,-47,-89,-63,-32,-71,-104,-67,-37,28,90,127,110,-9,-111,-44,-108,53,26}, 70), com.pp.gossiphub.Guard.d(new byte[]{46,-7,-59,-66,-101,98,6,22,16,-20,-48,-92}, 108)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-86,-108,-23}, 155);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-31,109,10,76,-54,-23,-114,-48,-122,34,35,35,68,-81,-64,-104,-39,-99,58,11,-6,25,-66,-123,-74,-45,42,83,116,118,-16,-119,-10,-115,43,44,42,79,-96,-57,-31,-24,100,5,122,-63,-32,-71,-72,-67,-38,51,90,127,74,-9,-112,-64,84,115,20,68,16,-87,-98,-83,-54,53,-118,41,78,-81,-58,-30,-29,99,4,70}, 48), com.pp.gossiphub.Guard.d(new byte[]{-48,-41,-72,-111,51,126,62,19,-28,-53,-87,-52,-23,-86,-21,72,-60,-50,-86,-117,112,71,97,1,95,-50,-47,-67,-107}, 151))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{35,69,-84,0,-33,-8,-37,124,29,101,25,-66,-97,118,93,-93,-109,-106,-112,105,92,103}, 195), com.pp.gossiphub.Guard.d(new byte[]{-28,-46,85,81,54,29,-83,-4,-89,-117,103}, 211))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-33,62,86,114,82,51,-46,-9,-42,111,8,114,12,-83,-126,105,64,-76,-106,-27,-96,98,91,50,73}, 89), com.pp.gossiphub.Guard.d(new byte[]{-86,-120,-9,-78,116,77,32,82,-63,-36,-82,-128}, 153))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{51,84,-93,-48,-23,-48,109,10,76,10,-81,-125,-89,-64,26,68,101,92,-31,-122,-72,-66,-37,50,-101,-14,-75,113,81,51,1,-3,-34,-73,-40}, 211), com.pp.gossiphub.Guard.d(new byte[]{9,13,-27,-57,-75,-119,-110,123,29,12,23,-5,-41}, 69))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-27,111,8,114,12,-83,-126,-87,-50,35,70,98,99,35,-62,-25,-27,-97,57,48,60,93,-75,-39,-2,-55,118,19,117,19,-76,-97,-80,-55,49,77,106,67,-22,-113,-35,-121,33,34,-28,3,-92,-113,-96,-8,-7,125,26,99,26,-66,-65,-73,-48,9,-108,51,84,-73,-48,-23,-47,109,10,99,-54,33,124,34,10,-32,-61,-79,-125,108,9}, 50), com.pp.gossiphub.Guard.d(new byte[]{-39,-49,-96,-40,89,89,34,84,113,50,115,-48,76,65,35,24,-22,-55,-67,-56,70,66,40,13,-19,-126,-23,-76,-102,114,88,59,9,-5,-44,-15}, 155)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-4,104,1,121,5,-94,-117,-94,-57,36,127,25,90,-36,-5,-100,-36,-104,48,59,53,82,-68,-46,-9,-50,111,8,108,12,-83,-124,-87,-50,56,70,99,76,-29,-124,-44,-128,-40,25,-99,60,93,-76,-39,-1,-16,118,19,108,19,-75,-74,-80,-55,18,-115,44,77,-84,-55,-18,-40,102,3,108,-61,42,117,37,51,27,-6,-50,-70,-105,48}, 43), com.pp.gossiphub.Guard.d(new byte[]{6,22,-5,-127,-114,-80,-119,61,-34,-37,-40,-71,-5,-72,-104,97,85,48,6,-79,-15,-85,-125,100,66,107,66,-35,-51,-85,-125,98,86,34,15,-88}, 68))));
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,22,35,68,-65,-64,-103,-39,-99,58,3,58,94,-97,-41,-16,-35,116,20,95,17,-74,-105,110,-115,42,62,42,78,-120,7,-90,-61,2,67,100,122,-32,-72,-71,98,92,123,28,86,24,-79,-96,-75,-46,59,82,119,79,47,-50,-21,-54,107,12,118,8,-95,-114}, 102), com.pp.gossiphub.Guard.d(new byte[]{107,37,26,-30,-57,-95,-99,35,106,32,22,26,-66,-10,-71,-126,37,25,25,20,-30,-36,-94,-110,102,84}, 42))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-81,-62,-25,-56,-97,57,48,60,93,-67,25,-72,-47,3,85,114,67,-14,-106,-47,-113,40,5}, 197), com.pp.gossiphub.Guard.d(new byte[]{30,16,-12,-55,-68}, 93)));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressAnim(btnClose);
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnBuyTg);
        box.addView(space(6));
        box.addView(btnEnterKey);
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{-111,-16,-109,46,13}, 177) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-36,-82,-99,121,115,44,11,-28,-51,-104,-113,97}, 176), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-24,-118,-86,46,112,14,47,43}, 166).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-48,-14,-110,-42,72,118,23,35}, 158) : com.pp.gossiphub.Guard.d(new byte[]{79,115,20,46}, 29),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{79,51,24,-15,-36,-84,-97,127,65}, 61).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{40,5,-28,-122,-75,-119,102,79,38,22,-81,-56,-42,-86}, 75).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{47,3,-21,-58,-69,-124,116,80,45,16,-25,-45}, 76).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-63,-82,-115,-47,76,92,37,60,-5,-44,-79,-103,113,27,23,27,-13,-34,-93,-84,124,88,37,24,-17,-37}, 162).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-9,-63,-85,-127,100,64,35,4,-30,-50,-72}, 148).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{7,-20,-49,-17,-115,-122,109,73,57,9,-29,-51,-71,-112,56,86,38,10,-30,-59,-65,-126,103,67,41,25}, 100).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{90,32,6,-19,-57,-88}, 42).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{60,17,-16,-110,-85,-109,119,22,61,23,-8}, 95).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,35,37,66,-100,-62,-26,-21,95,126,27,73,27,-67,-90,-72,-48,17,85,114,91,-14,-105,-24,79,110,11,95,-53,-22,-113,-8,-121,32,48,36,68,-123,-63,-26,-64,81,125,26,94,26,-66,-75,-73,-48,58,84,117,76,-15,-106,-31,-114,42,39,-21,10,-81,-81,-89,-64,45,68,101,126,-31,-121,-72,-66,-37,9,91,125,116,-8,-111,-55}, 104), com.pp.gossiphub.Guard.d(new byte[]{-44,-63,-89,-99,49,115,32,7,-29,-33,-21,-52,41,122,40,5,-18,-63,-73,-111,33,15,31,31,16,-15,-44,-6,-69,119,88,37,1}, 149))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-23,-112,40,35,45,74,-91,-54,-17,-42,103,0,117,4,-92,-81,-95,-58,-32,-66,93,122,67,-6,-98,-43,-105,48,42,52,84,-107,-47,-10,-13,-82,-126,-20,11,-84,-101,-88,-64,1,69,98,78,-30,-122,-57,-65,-40,47,-100,59,92,-75,-40,-15,-56,117,18,84,18,-73,-102,-81,-56,51,76,109,82,41,0,11,16,-85,-124,35,69,-90,13,-33,-7,-43,124,28,113,25,-65,-111,127}, 19), com.pp.gossiphub.Guard.d(new byte[]{-4,-93,-116,126,95,106,58,-4,-58,-95,-128,36,12,98,45,-27,-23,-37,-79,-36,89,67,41,25,-28,-59,-11,-36,95,68,127,80,-66,76,77,127,57,31,121,65}, 175))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,23,81,118,112,-18,-118,-57,70,106,15,99,7,-96,-101,-92,-60,29,65,102,97,30,-69,-116,123,-102,63,43,-9,22,-77,-116,-77,-43,28,80,105,68,-19,-118,-12,-118,47,9,-25,6,-93,-79,-93,-60,41,64,24,83,29,-70,-92,-70,-34,21,87,112,69,-12,-108,-39,-111,54,29,-18,-59,95,74,44,12,-89,-31,-89,-106,112,12,22,20,-14,-3,-47,-12}, 84), com.pp.gossiphub.Guard.d(new byte[]{27,12,-20,-40,-5,-77,125,65,55,81,-74,-113,-99,-99,105,78,46,73,-37,-62,-86,-128,103,87,45,19,-96,-73,-19,-68,-102,126,21,31,25,-28,-62,-6,-96,102,64,51,31,-90}, 90)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-8,124,29,69,25,-65,-68,118,-107,50,38,50,86,-113,-49,-23,-22,108,13,98,-55,-24,-127,-43,69,100,5,87,1,-89,-110,-34,-5,-45,123,28,103,24,-79,-128,117,-108,53,30,49,87,-114,-50,-21,-44,107,13,68,8,-95,-71,-91,-62,61,66,103,80}, 63), com.pp.gossiphub.Guard.d(new byte[]{87,64,32,28,-78,-14,-65,-122,96,94,108,77,-86,-22,-87,-108,110,5,13,13,-24,-60,-93,-85,-111,111}, 22))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-118,-53,-20,-63,104,1,116,5,-94,-100,-94,-57,46,127,24,98,28,-67,-91,-71,-33,16,86,115,85,51,-46,-9,-37,111,9,76,12,-84,-75,-87,-49,0,70,99,86,35,-62,-25,-46,-97,56,40,-4,27,-68,-86,120,-105,48,25,52,84,-109,-47,-10,-41,110,10,65,11,-84,-74}, 206), com.pp.gossiphub.Guard.d(new byte[]{-111,-115,110,72,45,54,10,-8,-40,-5,-68,108,93,59,86,-39,-37,-80,-103,49,22,111,61,-18,-61,-71,-113,41,106,40,9,-10,-48}, 196))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-98,59,4,59,93,-108,-40,-15,-40,117,18,109,18,-73,-128,-81,-55,0,76,109,117,41,-56,-31,-44,101,3,68,2,-89,-115,-33,-7,-6,124,29,104,-39,-8,-111,-6,-107,50,13,50,87,-105,-49,-24,-57,108,13,116,9,-82,-97,102,77,-56,-43,-20,-63,-32,-72,-103,112,-100,60,29,57,95,-79,-42,-14,-46,-70,-110,-6,-48,-17,-120,-56,-116,45,53,41,79,-116,11,-91,-62,34,66,102,109,31,-72,-115,-68,-35,36,89,126,112,-10,-109,-7}, 126), com.pp.gossiphub.Guard.d(new byte[]{76,83,60,14,-17,-102,-107,-99,97,83,57,84,-47,-53,-95,-111,124,93,109,68,-57,-36,-25,-56,54,-60,-59,-9,-78,-110,-15,-55,-33,53,29,29,14,-18,-42,-11,-77,100,92,34,22}, 31)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-41,-111,54,48,46,74,-121,11,-86,-49,38,71,96,91,-28,-123,-59,-127,38,55,94,123,66,-5,-100,-23,88,119,16,64,20,-76,-83,-79,-41,8,78,107,68,-21,-116,-15,72,103,0,86,-60,-29,-124,-35,-128,-40,25,93,122,85,-6,-97,-32}, 20), com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-112,108,2,12,9,17,-5,-49,-4,-72,117,80,54,4,-74,-109,-12,-80,96,72,32,27,-31,-115,-117,-114,103,90}, 166))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-81,-60,-27,-36,97,6,44,62,90,-125,-37,-4,-57,120,17,102,-43,-12,-107,-22,-111,54,17,46,75,-68,-53,-19,-28,104,1,90,-59,-28,-123,-18,-127,39,30,94,123,68,-5,-99,-44,-104,49,41,-11,20,-75,-95,113,-112,41,5,45,75,-118,-54,-17,-38,-89,70,99,72,-29,-123,-64,-128,-39,38,93,123,118,-6,-97,-57}, 199), com.pp.gossiphub.Guard.d(new byte[]{43,-11,-50,-67,-123,54,102,33,1,-11,-44,-16,-83,97,66,63,31,-86,-113,-24,-42,43,113,37,19,-94,-29,-81,-80,-115,105,28,26,22,-11}, 123))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,122,1,-89,-110,-34,-5,-46,123,28,103,24,-79,-122,-75,-45,30,82,119,111,47,-50,-21,-34,107,13,78,8,-95,-117,-91,-61,4,66,103,82,-33,-2,-101,-16,-101,60,7,56,81,-111,-43,-14,-39,114,23,110,15,-88,-107,108,67,-58,-33,-26,-57,-26,-126,-29,78,98,6,104,63,89,-69,-36,-4,-36,-80,-104,-4,-42,-11,-110,-42,-110,55,47,47,73,-122,1,-85,-52,22,72,96,107,-27,-126,-20,-126,39,30,95,120,87}, 132), com.pp.gossiphub.Guard.d(new byte[]{-41,-50,-93,-109,116,63,114,56,10,-2,-42,-7,-70,110,70,52,7,-32,-110,-7,-68,121,0,109,93,105,42,90,-38,55,22,108,68,-88,-126,-128,-107,-117,113,16,8,26,-22}, 132)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-128,-60,-27,-3,97,7,52,-2,29,-70,-82,-70,-34,7,87,113,114,-12,-107,-6,81,112,9,93,-51,-20,-115,-26,-119,47,38,38,67,-68,-61,-27,-20,96,57,33,61,90,-91,-38,-1,-56,-73,86,115,115,-13,-108,-7,-112,41,50,45,75,-116,-54,-17,-3,103,1,72,4,-91,-67,-95,-58,-49}, 199), com.pp.gossiphub.Guard.d(new byte[]{-16,-91,-101,97,13,15,4,-29,-57,-69,-57,32,5,6,12,-19,-46,-76,-70,-116,110,28,18,20,-13,-35,-76,-126,122,70}, 177))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,17,86,115,92,-13,-108,-29,-112,41,17,45,74,-91,-54,-17,-41,103,0,90,4,-92,-91,-95,-58,-34,-66,93,122,81,-6,-97,-25,-105,48,29,52,85,-86,17,127,79,110,11,126,11,-84,-105,-88,-63,1,69,98,78,-30,-121,-8,127,-98,59,14,59,92,-116}, 89), com.pp.gossiphub.Guard.d(new byte[]{79,87,51,15,-69,-107,-7,-76,126,64,48,7,-77,-16,-66,-97,124,90,109,74,-85,-26,-90,-117,108,6,19,5,-17,-41,-92}, 31))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,14,53,83,-98,-46,-9,-34,111,8,115,12,-83,-102,-87,-49,10,70,99,123,35,-62,-25,-40,-97,57,48,60,93,-123,-39,-1,-16,118,19,72,-45,-14,-105,-4,-113,40,19,44,77,-115,-55,-18,-51,102,3,122,3,-92,-103,96,119,50,-21,-110,-5,26,-66,-97,122,-106,50,28,51,85,-70,-48,-24,-56,-92,-116,-32,-54,-23,-114,-62,-122,35,59,35,69,-118,13,-33,-8,-30,124,28,87,25,-66,-104,-74,-45,42,83,116,91}, 120), com.pp.gossiphub.Guard.d(new byte[]{-111,-116,97,109,74,125,47,-17,-37,-66,-99,55,116,44,4,-14,-63,-94,-48,39,98,59,66,-85,-101,43,104,-108,20,112,84,-86,-126,-22,-64,-66,107,73,51,86,-50,-40,-88}, 194)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,27,83,116,89,-16,-119,-16,-115,42,27,42,78,-123,-57,-32,-7,100,5,125,-51,32,-1,-104,-56,-100,60,37,57,95,-112,-42,-13,-36,115,20,105,-48,-17,-120,-34,76,107,12,92,8,-95,-104,-91,-62,59,66,102,109,31,-72,-94,-68,-35,52,-103,56,81,-118,-43,-13,-12,114,23,126,15,-88,-107,108,-117,44,44,40,65,-103,-59,-29,-24,-94,65,102,88,30,-69,-108,-69,-36,5,88,112,113,-11,-110,-58,-110,54,61,47,72,-110}, 86), com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-45,87,95,53,29,-23,-44,-32,-53,73,70,33,9,-11,-123,-30,-61,65,84,51,43,17,-16,-100,-100,-97,116,75,119,63,-5,-34,-74,-111,101,95,61}, 119))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{75,108,81,-24,-128,-53,-123,34,13,34,71,-66,-1,-104,-19,-100,60,55,57,94,-120,22,-75,-46,33,82,118,119,-17,-120,-32,-116,44,45,41,78,-75,6,-91,-62,47,66,103,94,31,-72,-70,-68,-35,48,89,126,73,-10,-109,-20,83,-70,-3,-90,-63,46,-51,-21,-52,-89,73,111,79,-26,-126,-30,-125,37,7,-32,63,88,-77,-36,-4,-9,121,30,120,22,-77,-118,-77,-44,4,80,104,99,-19,-118,-13,74,105,14,82,6,-94,-87,-93,-60,46,64,25,96,29,-70,-111,115}, 171), com.pp.gossiphub.Guard.d(new byte[]{77,80,61,9,-18,-103,-108,-110,96,80,56,83,-48,-56,-96,-114,125,94,108,67,-58,-33,-26,-57,55,-57,-60,-16,-80,-111,-16,-1,-77,124,68,123,57,-8,-56,-2}, 30))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{124,21,91,-37,-52,-84,-104,54,101,56,18,-21,-111,48,73,-99,13,-84,-51,50,73,111,106,-26,-125,-18,-125,36,30,32,121,95,61,-36,-3,-17,121,30,127,22,-78,-71,-77,-44,14,80,104,99,-19,-118,-5,-118,46,35,39,64,-73}, 61), com.pp.gossiphub.Guard.d(new byte[]{-27,-118,-62,64,85,75,49,93,-52,-41,-69,-128,56,17,118,38,-28,-42,-73,-107,48,108,33,3,-8,-39,-91,-123}, 164)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,95,-14,-106,-35,-113,40,2,44,77,-90,-55,-18,-34,102,3,122,3,-92,-111,-96,-8,-7,125,26,107,-38,-7,-98,-1,-106,51,11,51,85,-114,-48,-23,-64}, 181), com.pp.gossiphub.Guard.d(new byte[]{-1,-71,-126,52,71,61,81,-59,-36,-85}, 183))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{35,69,-90,14,31,121,49,-3,-50,-76,-102,112,23,4,26,-9,-40,-73,-123,48,103,39,25,-84,-128,-22,-90,120,66,40,69,-44,-62,-84,-124,108,56,30,-67,-38,1,90,127,70,-9,-112,-1,-108,53,0,49,87,-120,14,-83,-54,28,74,110,111,-25,-128,-21,-124,36,37,33,70,79,62,-35,-6,-24,122,31,114,23,-80,-123,116,35,-62,-111,48,73,-94,-51,-22,-43,106,15,100,7,-96,-105,100,-125,36,59,32,121,76,-3,-101,-36,90,121,30,81,22,-77,-116,-77,-44,61,80,104,105,45,-52,-19,-7,-87,72,97,99,-27,-126,-36,-126,38,43,-110,62,91,-92,-37,-4,-58,120,17,79,21,-77,-66,-78,-41,5,-113,46,75,-75,-53,-20,-59,104,0,65,5,-95,-121,72}, 195) +
                        com.pp.gossiphub.Guard.d(new byte[]{79,105,69,34,11,9,6,-31,-55,-75,-59,-28,-123,-18,-127,38,33,-98,-113,-109,120,81,60,12,-28,-106,53,82,-78,-46,-10,-3,111,8,125,12,-83,-128,-87,-50,38,70,99,90,-29,-124,-56,-128,-39,54,-99,60,93,-65,-39,-1,-16,118,19,65,19,-75,-74,112,-113,40,1,44,76,-115,-55,-18,-4,102,2,67,-61,-30,-121,-57,-65,-40,7,92,124,119,-7,-98,-52,-106,51,10,51,84,-65,-48,-23,-54,109,11,64,-54,-23,-114,-1,-122,35,38,35,68,-105,-64,-104,-45,-99,58,20,58,95,-90,23,-74,-45,50,83,116,78,-16,-120,-47,-115,43,44,-22,-88,120,87,42,28,-92,67,100,77,-32,-71,-128,125,48,-12,-39,-78,-40,65,87,57,1,-10,-110,49,86,-87,-50,-21,-45,107,12,97,8,-94,-126,79}, 175) +
                        com.pp.gossiphub.Guard.d(new byte[]{108,12,99,-57,40,0,21,17,-27,-60,-89,-58,32,-1,-104,-40,-100,61,16,57,94,-95,-42,-13,-36,-77,82,119,86,-17,-120,-14,-116,44,53,41,79,-128,6,-91,-62,43,66,103,94,-33,-2,-101,-54,-101,61,62,56,81,-92,-43,-13,-12,114,23,87,-49,-18,-117,-39,-117,44,23,40,65,-97,-59,-29,-18,98,7,85,63,89,-112,-36,-3,-51,121,30,104,22,-77,-112,115,-110,55,8,47,73,-128,-52,-19,-11,105,15,64,6,-93,-72,99,74,97,6,17,62,90,-111,-37,-4,-42,120,17,104,21,-78,-90,-78,-42,29,79,104,85,44,-53,-19,-63,104,0,109,5,-93,-123,107,65,96,57,56,61,90,-77,-38,-1,-54,119,16,64,-44,-13,-108,-60,-112,41,30,45,75,-118,-54,-17,-64,-90}, 140),
                        com.pp.gossiphub.Guard.d(new byte[]{92,-94,-117,-98,-120,120,7,97,41,-27,-42,-84,-126,104,63,108,50,31,-16,-33,-83,-40,95,95,33,84,-72,-110,-98,-128,106,64,109,60,-22,-60,-84,-124,32,6,-89,-28,23,-126,-79,-127,-111,123,81,124,26,-17,-51,-73,-38,101,76,58,16,-31,-111,-89,-122,122,69,108,31,-30,-52,-24,-128,103,72,33,77,-120}, 109) +
                        com.pp.gossiphub.Guard.d(new byte[]{-101,-26,-57,86,76,39,8,-94,-30,-81,-74,-112,110,28,52,8,-71,-22,-72,-107,126,81,39,1,-79,-42,-67,-127,96,12,47,24,-26,-40,-93,-119,114,74,111,66,-28,-50,-53,-69,-113,60,77,59,21,-19,-46,-10,-108,122,87,114,5,-15,-33,-18,-84,124,91,38,16,-88,-56,-76,-59,72,76,33,10,-96,-55,-33,-79,-119,126,20,83}, 169) +
                        com.pp.gossiphub.Guard.d(new byte[]{-65,-123,-22,-70,109,75,35,6,-16,-125,-27,-78,116,126,89,56,91,-69,-45,-73,-40,115,68,58,4,-9,-35,-90,-98,47,90,34,76,-23,-45,-71,-119,116,85,101,23,-9,-61,-90,-123,-116,62,94,48,30,-5,-41,-76,-114,54,29,33,3,-78,-59,-65,-49,99,76,52,75,-58,-33,-26,-57,52,16,116,74,-93}, 140)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-122,34,3,-19,-62,38,108,94,43,19,-1,-45,-6,-70,112,86,57,6,-76,-16,-96,-124,121,92,43,31,-84,-128,-22,-90,120,66,40,69,-44,-62,-84,-124,108,56,30,-67,-38,1,90,127,70,-9,-112,-1,-108,53,0,49,87,-120,14,-83,-54,28,74,110,111,-25,-128,-21,-124,36,37,33,70,79,62,-35,-6,-24,122,31,114,23,-80,-123,116,35,-62,-111,48,73,-94,-51,-22,-43,106,15,100,7,-96,-105,100,-125,36,59,32,121,76,-3,-101,-36,90,121,30,81,22,-77,-116,-77,-44,61,80,104,105,45,-52,-19,-7,-87,72,97,99,-27,-126,-36,-126,38,43,-110,62,91,-92,-37,-4,-58,120,17,79,21,-77,-66,-78,-41,5,-113,46,75,-75,-53,-20,-59,104,0,65,5,-95,-121,72}, 102) +
                        com.pp.gossiphub.Guard.d(new byte[]{-107,51,27,-4,-47,83,64,39,3,-1,-117,-27,-55,78,82,35,9,-92,-116,-30,-93,111,112,77,41,92,123,28,117,24,-80,-79,-75,-46,8,82,118,119,47,-50,-21,-21,107,12,83,8,-96,-85,-91,-62,24,66,103,94,31,-72,-109,-68,-35,62,89,127,124,54,-43,-14,-53,114,23,82,15,-88,-69,-84,-52,7,73,110,72,-26,-125,-6,67,98,7,114,63,88,-94,-36,-3,-20,121,31,80,-42,84,68,35,30,-24,-112,47,72,-120,-52,-19,-49,105,14,107,6,-93,-102,99,69,-61,-49,-48,-83,-119,60,122,54,21,-65,-105,54,83,-78,-45,-12,-50,112,9,102,13,-87,-113,64}, 117) +
                        com.pp.gossiphub.Guard.d(new byte[]{73,111,78,40,5,99,47,-25,-41,-91,-77,-39,61,-36,-3,-1,121,30,125,22,-77,-126,-77,-44,57,-112,47,72,-85,-52,-19,-43,105,15,88,6,-94,-93,99,-126,39,18,95,121,122,-4,-99,-9,-103,63,48,54,83,-90,19,-78,-41,22,79,104,69,-20,-115,-8,-119,46,50,-26,5,-94,-74,-94,-57,48,127,25,92,28,-67,-110,121,-104,49,57,53,82,-65,-46,-9,-14,-81,-119,-116,-103,127,69,100,44,-11,-49,-77,-127,36,2,-95,-58,-45,126,26,81,27,-68,-106,-72,-47,58,85,114,74,-14,-105,-18,-113,40,29,-20,11,-84,-68,-88,-63,54,69,99,98,-30,-121,-24,126}, 169),
                        com.pp.gossiphub.Guard.d(new byte[]{28,98,75,-34,-56,-72,-57,33,105,37,22,-20,-62,-88,-1,-67,117,93,52,9,-71,-5,-91,-125,124,71,54,0,-79,-101,-17,-95,125,73,37,74,-39,-55,-87,-125,105,3,99,-128,1,52,-97,-65,-120,104,84,119,10,-31,-39,-75,-122,52,82,39,5,-1,-62,-81,-103,101,72,43,5,-28,-34,-24,-17}, 45) +
                        com.pp.gossiphub.Guard.d(new byte[]{-76,-117,-28,-77,107,66,43,127,61,-14,-43,-75,-119,57,23,119,48,-32,-47,-65,-46,62,16,13,1,-30,-33,-65,-54,96,70,103,2,-9,-53,-77,-122,110,87,81,126,28,-14,-33,-6,-115,121,71,118,52,-28,-61,-66,-120,48,64,60,77,-50,-60,-91,-102,124,7,7,9,-24,-115,-56}, 134) +
                        com.pp.gossiphub.Guard.d(new byte[]{-92,-104,-11,-95,96,87,113,87,-61,-53,-69,-119,103,13,105,14,-24,-44,-27,-88,102,84,36,12,95,-36,-60,-84,-102,105,74,120,95,-37,-44,-84,-45,94,71,126,79,-65,-99,-4,-62,42,15,104,19,-23,-62,-93,-113,103,1,1,42,10,-14,-111,-97,-120,112,78,50,87}, 151)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-99,59,28,-12,-39,63,123,55,0,-6,-48,-70,-47,83,93,55,29,-8,-60,-22,-92,97,73,35,23,-92,-9,-69,-126,111,112,80,125,87,-69,-11,-87,-99,121,22,5,21,-3,-41,-67,-41,47,-50,-21,-10,107,12,119,8,-95,-116,-91,-62,49,66,102,103,-33,-2,-101,-53,-101,61,62,56,81,-72,-43,-13,-12,114,23,96,-49,-18,-117,-33,-117,44,3,40,65,-74,5,-92,-59,46,65,102,97,30,-69,-112,-69,-36,43,-104,55,80,-109,-44,-11,-54,113,22,99,14,-86,-85,107,-118,47,59,-25,6,-93,-95,-93,-60,30,64,24,85,-48,-4,-99,-30,-103,62,8,54,83,-115,-45,-11,-4,112,9,91,-51,-20,-115,-13,-119,46,11,38,66,-125,-61,-25,-59,-118}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{111,9,101,-62,43,105,38,1,-23,-43,-27,-53,35,113,52,18,24,-5,-99,-13,-37,93,92,53,4,-74,85,114,95,-14,-106,-41,-113,40,54,44,76,-115,9,-88,-63,1,69,98,121,-30,-122,-51,-65,-40,6,92,125,68,-7,-98,-7,-106,51,16,51,85,-102,16,-81,-56,53,76,109,104,-23,-114,-47,-122,34,41,35,68,-82,-64,-103,-32,93,124,29,124,25,-66,-120,-74,-46,11,83,117,118,48,110,62,29,-32,-46,-22,9,-82,-117,-90,-61,58,-125,-114,-114,99,116,30,11,29,-9,-49,-68,-40,-9,-112,-13,-108,53,13,49,86,-89,-50,-24,-56,-127}, 143) +
                        com.pp.gossiphub.Guard.d(new byte[]{-80,-56,39,-125,-20,-52,70,76,62,2,-22,-126,-28,3,-92,-121,-96,-7,-63,125,27,68,26,-66,-65,119,-106,51,6,51,85,-106,-48,-23,-61,109,11,76,10,-81,-102,103,-122,35,34,35,68,-87,-64,-103,-20,-99,58,46,-6,-47,-8,-111,-8,-107,51,62,50,87,-65,-49,-24,-45,108,13,95,9,-81,-86,-90,-61,60,-125,34,70,-88,-1,-103,-5,-100,60,28,-16,-40,-9,-112,-58,84,-76,-13,-92,-124,96,3,25,13,-5,-115,-23,8,-95,-98,-91,-61,14,66,103,74,31,-72,-126,-68,-35,59,-103,56,81,-125,-43,-14,-37,114,22,93,15,-88,-78,-84,-52,7,73,110,87,-26,-126,-49,-125,36,19,-32,63,88,-120,-36,-3,-54,121,31,86,22,-77,-100,114}, 80),
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-115,-30,-75,97,111,30,122,48,-6,-49,-73,-101,127,22,22,6,-22,-62,-91,-97,47,99,36,2,-18,-40,-23,-68,126,69,42,11,-19,-126,-22,-64,-80,110,88,50,91,-54,-40,-74,-110,122,18,116,7,-3,-111,-79,-102,122,66,97,8,-27,-57,-90,-126,101,81,106,105}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{65,-68,-111,-128,-122,109,70,108,40,-27,-64,-90,-108,38,10,100,48,-9,-45,-89,-70,-34,50,28,28,31,-12,-53,-9,-97,123,20,55,0,-2,-64,-85,-127,122,66,107,11,-25,-52,-25,-110,100,84,99,35,-15,-48,-45,-89,-35,115,73,122,53,-9,-44,-67,-43,66,82,62,4,-11,-127,-60}, 115) +
                        com.pp.gossiphub.Guard.d(new byte[]{87,-83,-126,-108,-109,-102,62,26,16,30,-20,-36,-76,-48,54,83,59,1,-78,-3,-75,-103,107,65,108,41,-13,-39,-87,-108,117,5,108,46,-29,-39,-32,-109,-120,51,28,105,74,-87,-111,-9,-48,53,103,35,23,-12,-44,-17,-67,104,64,46,9,-3,-57,-75,-57}, 100)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{76,108,77,39,8,96,42,-28,-47,-83,-127,105,0,120,49,14,-17,-46,-86,-39,80,86,36,23,-5,-63,-14,-38,48,96,62,8,-30,-117,-102,-120,102,66,42,66,-92,67,100,123,-32,-71,-128,-67,-38,49,90,127,74,-9,-111,-46,84,115,20,70,16,-88,-87,-83,-54,37,74,110,111,-25,-128,-11,68,99,4,82,0,89,-76,-35,-6,-53,-70,-23,-120,-41,-10,-109,-26,-109,53,58,48,73,-103,-51,-21,-32,-86,73,110,125,-26,-125,-10,-125,37,38,-32,63,88,-101,-36,-3,-62,121,30,123,22,-78,-77,115,-110,55,35,-17,14,-85,-87,-85,-52,22,72,96,109,40,-60,-27,-38,97,6,0,62,91,-123,-37,-3,-12,120,17,67,-43,-12,-107,-21,-111,54,3,46,74,-117,-53,-17,-51,-126}, 172) +
                        com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-25,64,-83,76,109,75,-23,-113,-54,-122,35,20,35,68,-85,-64,-103,-1,-99,58,5,58,95,-111,-41,-16,-35,-76,83,116,84,-16,-120,-55,-115,42,62,42,78,-113,7,3,11,-31,-47,-91,-104,32,48,30,30,19,-14,-44,-86,-40,56,22,18,17,-2,-63,-15,16,-87,-126,-83,-53,12,74,111,115,-25,-127,-62,68,99,4,107,0,89,-123,-35,-6,-45,122,30,85,23,-80,-109,-76,-43,60,81,118,75,-18,-118,-57,75,106,15,112,7,-96,-89,-92,-59,20,65,103,82,30,-69,-109,-69,-36,39,-104,55,80,-89,-44,-11,-51,113,22,89,14,-86,-85,107,43,-7,-40,-85,-97,37,-60,-27,-50,97,6,1,-2,-79,115,88,49,89,-50,-42,-70,-128,113,19,-78,-41,54,79,104,82,-20,-115,-30,-119,45,3,-52}, 17) +
                        com.pp.gossiphub.Guard.d(new byte[]{-127,39,54,-112,-3,-37,87,95,47,29,-5,-111,-11,20,-75,-73,-79,-42,37,78,107,90,-21,-116,-31,-120,32,33,-27,4,-91,-112,-95,-57,-8,126,27,113,27,-67,-66,-72,-47,36,-107,52,85,-66,-47,-10,-47,110,11,75,11,-84,-125,-88,-63,56,69,98,91,34,9,-96,-7,-48,125,27,86,26,-65,-105,-73,-48,43,84,117,103,-15,-105,-62,-114,43,20,-21,10,-82,-128,-89,-63,35,68,100,68,40,0,-33,-8,-18,-68,-100,-101,-80,56,118,35,1,-5,-109,-126,-99,113,86,105,77,-92,75,108,81,-24,-127,-22,-123,35,34,34,71,-100,63,127,20,92,-44,-12,-16,-40,-9,-112,-7,-108,52,63,49,86,-96,-50,-21,-64,107,12,112,8,-95,-104,-91,-62,51,-126,33,70,106,-2,-101,-20,-101,61,56,56,81,-66,20}, 97),
                        com.pp.gossiphub.Guard.d(new byte[]{117,77,-94,-11,-95,-81,-34,58,112,58,15,-9,-37,-65,-42,82,91,32,1,-8,-64,-17,-90,108,94,41,5,-5,-120,-20,-58,74,84,38,12,-95,-16,-34,-80,-104,112,28,122,13,-9,-105,-71,-123,113,93,114,16,-2,-53,-18,-116,121,95,37,68,-5,-34,-88,-122,42,41}, 68) +
                        com.pp.gossiphub.Guard.d(new byte[]{79,-78,-101,-118,-112,123,92,118,48,-6,-42,-96,-106,105,15,97,77,-49,-60,-93,-121,123,7,105,69,-61,-58,-81,-110,32,121,76,50,17,-69,-34,-85,-105,103,82,58,3,-3,-110,-4,-50,47,90,44,28,-85,-21,-71,-104,107,95,101,11,-15,-126,-115,-113,-100,117,29,10,26,-10,-52,-67,-39,28}, 125) +
                        com.pp.gossiphub.Guard.d(new byte[]{82,-82,-65,-19,-72,-112,126,89,45,88,-80,-6,-80,-126,118,94,118,80,-23,-63,-65,-52,71,79,63,13,-21,-122,-121,-99,115,67,50,19,95,-74,-16,-67,-125,58,117,46,89,-74,-121,-28,-61,59,17,118,79,-6,-52,-68,-53,45,104,1,71,-57,-48,-80,-116,34,113,44,62,7,-70,-100,-67,-107,107,24,22,63,-75,-43,-90,-122,126,93,46,26,-28,-61,-91,-53}, 97)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{123,36,68,-42,-11,-110,-43,-110,55,24,47,72,-65,-52,-19,-1,105,14,102}, 153), com.pp.gossiphub.Guard.d(new byte[]{-36,-63,-17,-69,-17,-105,-76,88,117,30,49,-41}, 62)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,35,80,105,123,-19,-118,-22}, 83), com.pp.gossiphub.Guard.d(new byte[]{-123,-89,68,109,0,32}, 201))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,46,5,-25,6,-93,-126,-93,-60,62,64,25,118,-35,52,12,122,61,-7,-50,-91,-36}, 106), com.pp.gossiphub.Guard.d(new byte[]{36,18,21,17,-10,-35,-19,-68,103,75,39}, 19))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,46,1,39,65,-93,4,-93,-60,39,64,25,97,29,-70,-109,122,81,-85,-121,-10,-79,117,74,33,88}, 106), com.pp.gossiphub.Guard.d(new byte[]{21,117,68,-57,-61,-72,-109,-33,78,81,61,21}, 38))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,26,39,64,-69,-60,-27,-27,97,6,20,62,91,-125,-37,-4,-57,120,17,81,21,-78,-99,114,89,-36,-58,-88,-120,120,66,39,12,-95}, 106), com.pp.gossiphub.Guard.d(new byte[]{28,6,-24,-56,-72,-126,103,76,104,55,-22,-60,-86}, 80))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{7,16,-19,-50,-75,-117,114,88,42,21,-7,-57}, 96).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{93,50,17,-75,-41,-68,-118,112,83,50,21,-2,-41,-94,-34,104,65,62,31,-30,-38,-95,-119,117,68,42,22}, 62).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{41,12,-31,-50}, 78) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-112,41,57,45,75,-116,-54,-17,-58,-89,70,99,92,-29,-124,-2,-128,-39,44,93,123,124,-6,-97,-51,-105,49,56,52,85,-115,17,-80,-55,27,77,106,91,-22,-113,-10,71,102,3,108,3,-91,-90,-96,-7,-7,-68}, 112), com.pp.gossiphub.Guard.d(new byte[]{-113,-113,-33,121,92,49,30,-70,-54,-67,-101,115,86,32,22,-10,-112}, 193)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,76,-13,-107,-42,-112,41,3,-19,12,-83,-102,-87,-50,56,70,99,92,-29,-123,-52,-128,-39,1,93,123,112,-6,-97,-24,87,118,19,109,19,-76,-85,-80,-56,3,77,106,112,-22,-114,-49,73,-88,-117}, 182), com.pp.gossiphub.Guard.d(new byte[]{68,80,39,7,-3,-61,-71,-127,105,13,43,10,-25,-52,-24,-108,103,83,33,77,-84,-113}, 22))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-53,114,22,87,15,-88,-128,108,-117,44,5,40,64,-117,-59,-30,-52,98,7,126,63,88,-120,-36,-3,-4,121,30,125,-42,-11,-110,-22,-110,55,42,47,73,-128,-52,-19,-15,105,15,64,-56,43,10}, 53), com.pp.gossiphub.Guard.d(new byte[]{-49,-51,-88,-127,96,70,32,70,-16,-44,-29,-123,96,77,90,126,14,-3,-51,-65,-41,54,25}, 141)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-19,-110,121,108,74,56,17,-76,-40,-80,-106,56,69,32}, 194), com.pp.gossiphub.Guard.d(new byte[]{122,7,-22,-63,-91,-107,98,1,53,14,-30,-60,-26,-101,114}, 85), com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-72,-112,118,24,37,0}, 156), com.pp.gossiphub.Guard.d(new byte[]{116,9,-20,-105,-75,-97,123,27,32,7}, 91),
                com.pp.gossiphub.Guard.d(new byte[]{-107,-81,-99,121,82,58,6,-68,-48,-72,-98,32,93,56}, 186), com.pp.gossiphub.Guard.d(new byte[]{55,83,55,1,-11,-100,-77,-107,114,0,37,30,-7,-124,-88,-128,102,8,53,16}, 24), com.pp.gossiphub.Guard.d(new byte[]{-74,-36,-74,-126,116,27,50,22,-13,-97,-82,-98,34,78,34,4,-90,-37,-78}, 153), com.pp.gossiphub.Guard.d(new byte[]{-36,-69}, 175)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{78,41}, 61);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-16,-41}, 131).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-19,-123,97,107,95,114,16,-12,-39,-72,-108,56,66,56,4,-68,-62,-95,-81,99,70,61,51,-8,-53,-65,-115,88,68,36,7,-24,-41,-79,-109,-48}, 194) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{107,7,-29,-43,-95,-16,-102,124,72,58,85}, 68) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-89,-117,44,112,106,72,-88,-118,-94,-59,35}, 206) + bDir + com.pp.gossiphub.Guard.d(new byte[]{74,-84,-10,-15,-55,124,79,35,11,-92,-58,-95,-119,111,63,25,19,51,-60,-8,-104,-69,92,99,5,83,-88,-110,-76,-120,102,90,109,92,-80,-118,-81,-127,13}, 109) +
                com.pp.gossiphub.Guard.d(new byte[]{21,49,-37,-17,-110,-88,54,13}, 81) + dDir + com.pp.gossiphub.Guard.d(new byte[]{7,53}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{60,-90,-124,-28,-50,102,1,98,123,58,-36,-24,-102,-91,93,26,119,43,-75,-110,-11,-46,85,113,27,47,-46,-24,-10,-51,38,76,38,18,-28,-117,-74,-111,100,82,16,110,82}, 103) + pkg + com.pp.gossiphub.Guard.d(new byte[]{66,-114}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{31,-13,-108,-120,-46,48,16,98,10,-83,-114,-17,-82,72,124,6,57,-63,-122,-29,-65,58,0,75,54,24,-14,-101,-65,-102,112,88,118,82,-38,-4,-115,-74,81,98,11,74,-73,-117,-81,-111,97,83,102,85,-65,-125,-92,-120,10}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-35,-74,-38,127,87,37,21,-16,-103,-96,-122,126,64,111,73}, 188) + pkg + com.pp.gossiphub.Guard.d(new byte[]{8,110,83,-93,-49,-81,-97,39,73,51,9,-24,-125,-16,-33,38,46,52}, 47) +
                com.pp.gossiphub.Guard.d(new byte[]{11,52,-40,-122,-2,-47,107,67,55,1,-76,-98,-79,-47,53,90,116,72,-21,-117,-24,-51,76,102,18,36,-37,-25,-32,-63,50,33,17,57,25,-19,-107,-73,-115,123,90,124,126}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{63,-93,-113,-91,-64,-40}, 100) + bDir + com.pp.gossiphub.Guard.d(new byte[]{74,-9,-53,-93,-109,101,123,97,45,14,-2,-36,-86,-33,55,107,117,82,-75,-110,-78,-128,47,3,44,10,-85,-115}, 101) + bDir + com.pp.gossiphub.Guard.d(new byte[]{107,16,-22,-64,-78,-70,-102,66,76,41,31,-1,-53,-8,-40,50,20,113,86,-43,-15,-101,-81,82,104,100,25,-31,-55,-75,-125,97,123,51,16,-28,-58,-52,-15,-33,60,9,100,86,-4,-46,-96,-38,122,70,62,29,-80,-45,-78,-51,120,89,63,12,-126}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-29,-49,101,0,24}, 164) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-121,-95,-113,105,65,48,69,-95,-3,-97,-8,-37,60,88,42,89,-75,-42,-80,-43,51}, 168) + bDir + com.pp.gossiphub.Guard.d(new byte[]{84,-4,-48,-76,-110,101,26,122,84,-78,-109,-12,-85,79,121,13,52,-50,-122,-82,-114,106,64,55,76,-96,-127,-14,-31,-47,121,89,45,85,-9,-51,-69,-102,53,72,47,82,-27,-62,-70,-117,7}, 123) +
                com.pp.gossiphub.Guard.d(new byte[]{56,-94,-116,-82,-1,-36,57,105,18,62,-69,-104,-118,-42,51,18,115,17,-7,-33,-72,-128,45,1,25,74,-83,-3,-114,-94,37,6,103,38,-64,-12,-2,-127,-71,51,72,50,24,-22,-46,-78,-86,100,65,55,23,-29,-115,-18,-49,40,111,11,61,-55,-8,-126,-54,98,74,46,4,-13,-67,-98,-17,-62,52,94,60,14,-72,-40,-96,-104,127,18,45,12,-81,-38,-65,-103,110,32}, 99) +
                com.pp.gossiphub.Guard.d(new byte[]{34,8,18,-15,-39,-4,-52,45,8,120,85,-78,-15,-107,-89,83,110,20,64,-3,-59,-83,-103,111,77,23,23,-12,-64,-94,-112,32,1,98,123,58,-36,-24,-102,-91,93,23,49,31,-7,-47,-96,-48,49,2,113,65,-23,-55,-67,-59,103,93,43,10,-91,-40,-65,-62,117,82,74,59,119}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{32,10,-20,-49,-37,-2,-53,42,11,122,91,-68,-13,-105,-95,85,108,22,94,-29,-57,-81,-97,105,79,21,25,-6,-62,-96,-106,38,12,104,79,-8,-14,-46,-3,-50,37,21,61,29,-31,-103,-69,-127,127,94,113,12,-13,-114,-71,-98,126,79,67}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{13,-28,-50,-86,-60,36,112,4,51,43,-47,-17,-103,-92,85,114,127,125}, 104)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{58,-36,-24,-102,-91,93,5,112}, 126) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-25,-43}, 192) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-23,-55,39,11,33,68,-95,-122,-123,-95,-85,95,98,24,89,-70,-28,-8,-47,48,21,16,50,-58,-16,-113,-85,51,10,99,15,-21,-35,-87,-56,115,86,33,17,-83,-111,-17}, 170) + pkg + com.pp.gossiphub.Guard.d(new byte[]{123,113}, 92) +
                com.pp.gossiphub.Guard.d(new byte[]{45,5,-94,-6,-32,-2,-34,48,88,123,88,-67,-4,-106,-94,84,107,23,80,-79,-19,-12,-50,121,68,46,4,-87,-51,-92,-114,106,4,100,44,-50,-1,-8,-97,-80,89,28,97,89,-3,-49,-65,-127,52,3,105,81,-10,-58,-60}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{-18,-42,-6,-44,106,81,118,82}, 156) + bDir + com.pp.gossiphub.Guard.d(new byte[]{60,26,127,94,-73,-37,-66,-112,122,64,113,93,-1,-114,-22}, 27) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-20,-111,105,65,77,59,25,-61,-53,-88,-100,126,68,113,85,-77}, 195) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-97,-87,-121,97,73,56,77,-125}, 176) +
                com.pp.gossiphub.Guard.d(new byte[]{-1,-29,-49,101,0,29,122,57,-35,-17,-101,-90,92,24,37,29,-11,-63,-73,-107,79,95,60,8,-22,-40,-24,-55,85,7,96,67,-92,-64,-78,-63,45,126,88,125,94,-65,-2,-104,-84,86,105,17,91,-32,-38,-80,-126,106,74,18,28,-7,-49,-81,-101,40,8,103,68,-92}, 164) + bDir + com.pp.gossiphub.Guard.d(new byte[]{87,-28,-34,-76,-122,118,86,14,0,-3,-53,-85,-97,36,13,105,90,-71,-119,-95,-127,117,13,47,21,19,-14,-99,-96,-121,58,77,42,2,-13,-65}, 120) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-112,-30,-118,45,14,111,46,-56,-4,-122,-71,65,11,37,11,-19,-59,-52,-4,-35,65,27,124,95,-72,-44,-90,-43,57,82,52,81,-78,-117,-118,-84,88,106,21,45,-89,-63,-81,-119,97,80,109,79,-94,-65,-103}, 145) + bDir + com.pp.gossiphub.Guard.d(new byte[]{77,-25,-55,-45,-69,-114,51,28,122,75,-90,-104,-78,-112,98,28,60,4,-4,-61,-18,-111,112,11,62,27,-3,-62,-52}, 98) +
                com.pp.gossiphub.Guard.d(new byte[]{76,43,15,-23,-123,-29,-95,67,98,11,10,46,-62,-13,-112,-35,19}, 41)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-101,-74}, 182), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{9,57,-40,-109,-24}, 76)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-125,-94,75,74,110,2,51,-48}, 163))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-69,90,127,64,-9,-111,-46,-108,53,31,-15,16,-87,-126,-83,-53,6,74,111,71,-25,-128,-5,-124,37,55,33,70,121,-2,-101,-10,91,122,31,96,23,-80,-98,-76,-43,32,-112}, 155), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{27,41,24,-18,-46,-10,-105,117,80,57,20,-12,-113,-69,-99,45}, 59))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-112,-92,83,75,113,15,57,-60,-11,-110}, 194))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{103,0,125,4,-92,-91,-95,-58,-46,-66,93,122,75,-6,-97,-25,-105,48,13,52,84,-97,-47,-10,-16,110,10,71,11,-84,-103,104,-121,32,29,36,69,-87,-63,-26,-19,95,-67,92,125,117,-7,-98,-63,-106,51,28,-13,18,-73,-89,-81,-55,10,76,109,68,41,-56,-31,-11,101,2,105,2,-90,-89,-33,-8,-43,-68,91,124,108,-8,-111,-26,-107,51,50,50,87,-72}, 135), com.pp.gossiphub.Guard.d(new byte[]{68,87,35,17,-77,-64,-76,-125,123,65,63,9,-17,-117,-23,-92,102,83,43,7,-21,-126,-90,-127,-110,123,29,50,20,-19}, 23))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-123,-74,74,102,5,46,-47,-13}, 171))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,55,48,73,-103,-51,-21,-20,-86,73,110,75,-26,-126,-55,-125,36,14,32,121,64,-3,-102,-50,-102,63,62,55,80,-65,20,-77,-44,57,80,105,81,-19,-118,-29,75}, 115), com.pp.gossiphub.Guard.d(new byte[]{32,-30,-116,-87,-117,106,67,50,22,-91,-62,-84,-105,111,68,31,39,24,-24,-101,56,121,-116,23,34,20,-28,-109,-112,-112,115,68,59,29,-84,-51,-93,-101,123,83}, 110))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-120,-86,91,100,3,44,-59}, 198))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,74,28,-68,-67,-71,-34,57,86,115,107,-13,-108,-18,80,111,8,74,12,-83,-126,-87,-50,63,70,98,105,-29,-124,-34,-128,-39,44,-99,60,93,-74,-39,-2,-55,-74,85,114,124,-14,-105,-59,-113,40,1,44,77,-76,-55,-18,-41,-90,69,98,112,-30,-121,-22,-65,-39,26,92,125,82,57,-40,-15,-29,117,18,99,18,-73,-114,111,-114,43,4,43,77,-114,-56,-31,-31}, 159), com.pp.gossiphub.Guard.d(new byte[]{-124,-125,108,69,31,58,28,-24,-38,-6,-97,119,91,50,16,-26,-109,-68,-98,100,15,40,2,-7,-59,-82,-55,32,72,54,0,-22,-125,-91,-128,109,122,30,50,18,-8,-33,-7,-98,126,68,38,0,-70}, 195))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,26,41,79,-122,-58,-29,-5,-93,66,103,74,31,-72,-125,-68,-35,42,89,126,89,-10,-109,-21,-109,52,7,48,73,-90,13,-84,-51,44,73,110,88,-26,-125,-20,67,-86}, 108) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{32,-2,-33,-69,-50,125,73,57,7,-32,-37,-76,-113,106,74,99,16,-28,-47,-54,-73,-113,121,95}, 114))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{-125,-72,-109,122,92,34,11,-86,-58,-86,-116,46,83,74}, 172), com.pp.gossiphub.Guard.d(new byte[]{-103,-90,-115,96,70,52,29,-96,-42,-81,-123,101,5,58,29}, 182), com.pp.gossiphub.Guard.d(new byte[]{-111,-82,-98,114,84,118,11,-30}, 190), com.pp.gossiphub.Guard.d(new byte[]{127,28,-5,-126,-82,-126,100,6,59,18}, 80),
            com.pp.gossiphub.Guard.d(new byte[]{-114,-74,-70,-112,121,83,41,85,-5,-47,-71,-39,102,65}, 161), com.pp.gossiphub.Guard.d(new byte[]{-26,-116,102,82,36,75,-30,-58,-93,-49,-108,109,72,115,25,-13,-41,-9,-124,99}, 201), com.pp.gossiphub.Guard.d(new byte[]{73,-31,-59,-73,-125,46,65,91,60,82,-3,-53,-11,-101,113,89,121,6,-31}, 102)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-36,124,29,116,25,-66,-120,-74,-45,60,-109,50,87,-75,-49,-23,-22,108,13,95,9,-81,-96,102,55,-31,-48,-89,-107,32,-1,-104,-40,-100,61,18,57,95,-106,-42,-13,-38,115,20,117,16,-87,-111,109,-116,45,48,41,78,-71,-58,-29,-42,99,5,64,-64,31,-72,-88,-68,-35,42,89,126,73,54,-43,-14,-37,114,22,87,15,-88,-86}, 203), com.pp.gossiphub.Guard.d(new byte[]{34,-32,-46,-86,-127,100,0,109,59,14,-7,-49,-6,-112,107,23,57,27,-8,-54,-14,-108,126,78,44,1,-23,-49,-22,-117,113,7,7,1,-23,-54,-84}, 102))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{59,24,-5,-101,-71,-106,96,86,53,8,-17,-64,-87,-104,36,78,39,20,-11,-52,-76,-117,99,83,34,48,12}, 88);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,102,9,-81,-86,-90,-61,43,67,100,95,-32,-71,-106,125,-100,61,17,57,94,-88,-42,-13,-31,115,21,92,16,-87,-106,109,-116,45,57,-23,8,-95,-121,-91,-62,60,66,103,77,31,-72,-125,-68,-35,29,89,126,79,54,-43,-14,-61,114,23,111,15,-88,-107,-84,-52,13,73,110,120}, 140), com.pp.gossiphub.Guard.d(new byte[]{-15,-77,-97,48,105,39,21,-84,-115,-22,-83,109,81,47,6,-31,-125,-112,-124,115,122,74}, 179)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{69,-84,-15,-83,-114,116,54}, 101) : com.pp.gossiphub.Guard.d(new byte[]{82,-71,-2,-96,-128,32,126,36,5,-3,-127}, 114))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{-18,-76,-107,109,24,26,25,-15,-47,-13,18,-73,-120,-81,-56,37,76,109,84,-23,-114,-46,-122,34,41,35,68,-91,0,-33,-8,-60,124,28,69,25,-65,-80,-74,-45,15,83,117,118,48,-51,-50,-7,-84,75,109,78,40,-57,-32,-16,100,4,79,1,-90,-83,-34,-5,-61,123,28,76,24,-80,-79,-75,-46,20,-110,49,86,-118,-50,-21,-13,107,13,66,-56,-25,-128,-11,-124,37,29,33,70,71,-2,-102,-37,-101,60,38,-8,23,-80,-116,-76,-43,62,81,119,104,52,39}, 188) +
                com.pp.gossiphub.Guard.d(new byte[]{83,117,86,62,15,-82,-53,36,75,108,86,-24,-127,-36,-123,35,36,-30,-58,79,111,91,51,92,-53,-42,-72,-127,55,113,52,25,-10,-63,-15,-93,106,90,57,5,-27,-51,-70,-49,39,-58,-29,-5,99,4,126,0,89,-76,-35,-5,-4,-70,89,126,114,-10,-109,-53,-109,53,58,-16,15,-88,-107,-84,-51,52,73,110,96,-26,-125,-20,78,98,7,71,63,88,-75,28,-69,-36,53,88,113,94,-11,-109,-34,-110,55,23,-32,14,-85,-124,-85,-52,45,72,96,103,-27,-126,-21,66,97,6,35,62,91,-93,-37,-4,-41,120,16,81,21,-78,-76,-78,-41,34,-113,46,75,-86,-53,-20,-42,104,1,110,5,-95,-121,72}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{126,26,116,-43,58,30,10,18,-27,-48,-96,-45,86,84,38,6,-19,-56,-20,-51,42,104,44,71,-49,-31,-28,-53,80,78,47,43,87,-70,-100,59,92,-125,-40,-15,-56,117,18,121,18,-74,-79,-81,-56,37,-116,41,106,-99,8,-89,-64,18,68,100,101,-31,-122,-111,126,-99,58,26,58,94,-97,-41,-16,-22,116,21,108,-35,48,110,42,77,-59,-17,-22,9,-82,-76,102,33,-31,-43,-85,-126,101,63,119,25,92,123,28,92,24,-79,-87,-75,-45,24,-110,49,86,-65,-50,-21,-45,107,12,113,8,-96,-95,-91,-62,28,-126,33,70,70,-2,-101,-16,-101,61,62,56,82,-78,63}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{109,11,98,-60,41,-56,-31,-50,101,2,103,2,-90,-95,-33,-8,-43,-68,91,124,124,-8,-112,-37,-107,50,28,50,87,-82,-49,-24,-8,108,13,116,9,-82,-82,-90,-61,44,67,101,108,-32,-71,-95,-67,-37,28,-102,-98,-99,122,69,117,72,-82,-110,-27,-64,63,14,-83,-54,24,-118,-116,-122,98,84,34,29,-93,-98,-4,-64,-52,46,13,124,-101,60,9,56,81,-88,-43,-14,-27,114,22,81,15,-88,-123,-84,-50,46}, 141),
                com.pp.gossiphub.Guard.d(new byte[]{55,-21,-52,-74,-63,77,112,90,56,92,-1,-33,-83,-99,116,66,48,16,-77,80,81,100,47,31,96,24,-22,-38,-23,-119,114,82,42,68,-15,-57,-78,-123,-117,36,55}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{2,124,81,-60,-50,-66,-51,43,100,58,12,-26,-121,-106,-119,101,90,98,38,-31,-14,-37,-82,-36,72,95,45,12,-2,-40,-78,-121,52,18,48,30,-21,-114,-71,-103,121,68,105,7,-31,-64,-27,-123,118,86,46,77,19,-15,-38,-75,-107,58,22,120,4,-31,-36,-96,-112,122,17,49,12,-19,-62,-71,-123,126,7,66}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{-98,-27,-54,93,73,55,70,-94,-10,-90,-111,100,84,31,26,24,-22,-46,-71,-100,56,17,118,52,-16,-109,-101,-75,48,7,28,2,-29,-33,-29,-50,40,69,35,9,-21,-44,-30,-107,111,63,73,52,12,-2,-102,-67,-103,99,87,121,84,-46,-42,-15,-71,75,14,107,76,-49,-49,-65,-127,100,67,101,45,-57,-116,-53}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{41,23,120,60,-13,-48,-92,-45,85,84,61,28,-82,-111,-15,-53,62,25,120,71,-96,-123,-127,-115,103,83,39,38,94,-95,-127,-5,-55,41,8,119,31,-5,-108,-67,-105,102,16,46,13,-18,-61,-66,-124,125,6}, 26))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{120,58,26,-66,-32,-66,-97,123,14,98,76,-35,-61,-69,-100,114,71,41,68,-50,-51,-91,-123,-33,-4,-67,-56,91,122,31,104,23,-79,-76,-76,-43,13,-111,48,73,-107,-51,-22,-43,106,14,84,7,-96,-101,100,-125,36,14,32,120,121,-3,-102,-10,-102,63,6,55,80,-71,-44,-12,-11,-79,80,105,94,-19,-118,-12,-118,47,16,39,65,-126,-60,-27,-3,-95,64,25,75,29,-70,-117,-70,-33,52,87,113,114,-12,-107,-6,75,-102}, 54) +
                com.pp.gossiphub.Guard.d(new byte[]{-39,-1,-48,-72,-107,-13,-68,98,84,62,79,-34,-63,-83,-110,42,110,41,10,-29,-42,-28,-80,103,85,52,54,16,-6,-49,-4,-38,-5,-66,-59,86,117,18,68,18,-74,-73,-81,-56,35,76,108,109,-23,-114,-9,70,101,2,70,2,-89,-65,-33,-7,-10,-68,91,124,65,-8,-111,-24,-107,50,52,50,87,-72,2,-82,-53,11,75,108,65,40,-57,-32,-55,100,5,106,1,-89,-110,-34,-5,-37,-69,90,127,109,-9,-112,-27,-108,52,53,-15,16,-87,-122,-83,-54,47,74,110,105,-25,-128,-19,68,99,4,93,0,89,-95,-35,-6,-43,122,30,95,23,-80,-78,-76,-43,32,-111,48,73,-88,-51,-22,-44,106,15,96,7,-93,-127,78}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{-107,51,27,-4,-47,55,96,62,8,-30,-117,-115,-122,103,64,42,0,-92,-30,-90,-110,32,86,122,122,92,121,60,75,-40,69,83,38,17,-25,-110,-80,-108,121,75,63,24,-30,-39,-96,-122,96,6,12,32,-93,66,103,122,31,-72,-125,-68,-35,48,89,127,118,-10,-109,-4,-109,55,21,-38}, 117) +
                com.pp.gossiphub.Guard.d(new byte[]{118,18,125,-35,50,22,19,3,-21,-52,-66,-53,78,72,60,6,-90,-125,-28,-96,99,66,40,58,94,-75,-14,-76,-108,52,106,56,25,-31,-99,-12,-46,-15,-106,-29,-114,43,18,-21,-51,70,88,34,8,-91,-29,-94,-113,100,0,126,46,13,-68,-14,-76,-97,119,16,118,-107,50,22,50,86,-105,-49,-24,-8,108,12,77,-55,91,83,41,23,-27,-60,-89,-63,45,33,30,30,16,-2,-37,-85,-40,83,87,33,21,-77,82,119,86,-17,-120,-14,-116,45,2,41,77,-93,44}, 150) +
                com.pp.gossiphub.Guard.d(new byte[]{-69,-35,51,-106,-9,-96,124,70,39,7,-16,-36,-17,-81,125,92,107,66,-33,-27,-120,-75,42,114,19,10,-18,-50,-38,-15,-79,105,87,47,27,-9,-49,-1,-43,-12,-107,-21,-111,54,29,46,74,-117,11,-86,-49,31,71,97,98,-28,-123,-20,65,96,57,43,61,91,-106,-38,-1,-54,119,17,94,20,-75,-102,113,-112,41,15,45,74,-76,-54,-17,-38,103,0,122,4,-91,-67,97,-128,-39,11,93,122,75,-6,-98,-33,87,118,19,124,19,-76,-107,-80,-56,15,77,106,67,42,-55,-18,-14,102,2,73,3,-92,-109,-96,-8,-11,125,26,115,-38,-7,-98,-5,-106,51,10,51,84,-71,-48,-23,-48,109,10,99,-54,33,-56,-31,-50,101,2,103,2,-90,-95,-33,-8,-43,-68,-14,-98,-39,-8,-111,-4,-107,50,13,50,87,-68,-49,-23,-22,108,13,98,-64,-24,-126,-30}, 91),
                com.pp.gossiphub.Guard.d(new byte[]{102,40,8,-88,-10,-84,-115,117,0,16,126,43,-11,-55,-82,-116,121,91,118,56,-5,-41,-73,-47,-14,-81,-38,77,-60,-60,-67,-55,124,72,102,23,-31,-48,-89,-107,32,104,87,41,20,-12,-49,-83,-40,69,89,58,0,-87,-72}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{119,75,-92,-124,-115,-111,101,113,30,13,16,-6,-61,-7,-65,118,91,48,7,-77,-31,-76,-124,123,71,35,11,-8,-115,-23,-59,57,6,49,17,-15,-52,-31,-113,-103,120,29,61,14,-18,-42,-11,-101,121,82,61,29,-78,-98,-16,-97,103,78,39,75,-20,-37,-83,-108,110,5,3,14,-29,-56,-84,-15,-12}, 70) +
                com.pp.gossiphub.Guard.d(new byte[]{-2,-59,42,14,7,23,-29,-53,-28,-92,109,78,39,51,27,-67,-3,-65,-119,57,113,19,81,-75,-103,-19,-46,101,81,63,78,-86,-2,-82,-103,108,92,103,7,-31,-46,-90,-112,117,73,76,55,19,-5,-101,-109,-67,63,25,92}, 204) +
                com.pp.gossiphub.Guard.d(new byte[]{-67,-125,-20,-65,107,89,104,64,-59,-55,-95,-126,112,1,1,49,26,-17,-45,-78,-98,54,92,54,2,-12,-109,-13,-112,116,92,32,25,-83,-121,-21,-51,70,88,34,8,-91,-29,-94,-113,100,0,126,46,13,-68,-14,-76,-97,119,16,118,88,-86,-109,-127,-123,127,93,47,10,-23,-117,-25,-41,40,100,42,0,-27,-47,-30,-91,97,107,95,115,118}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{6,127,80,-64,-64,-19,-70,98,88,61,29,-26,-54,-27,-91,115,82,50,64,87,-56,-16,-109,-88,53,111,8,31,-7,-37,-79,-36,94,68,60,26,-20,-62,-76,-62,38,9,58,2,-85,-58,-88,-116,108,72,46,56,94,-6,-43,-83,-97,106,24,54,86,-13,-58,-74,-127,121,16,25,7,-1,-40,-66,-117,101,8,3,3,-13,-51,-96,-121,33,105,123,112}, 50)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-36,99,5,76,0,89,-127,-35,-5,-10,122,31,119,23,-80,-117,-76,-43,13,81,118,81,-18,-117,-12,81,-86,-5,-89,-120,114,5,-92,-59,40,65,103,82,30,-69,-116,-69,-36,33,88,112,123,-11,-110,-9,-110,54,49,47,72,-87}, 38), com.pp.gossiphub.Guard.d(new byte[]{-109,-85,-97,105,73,40,64,-71,-22,-72,-103,97,20,1,23,-16,-44,-74}, 192))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-26,-99,59,54,58,95,-121,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,19,75,108,87,-24,-127,-2,95,-92,-19,-83,-113,45,77,81,50,8,-69,90,127,95,-9,-112,-21,-108,53,24,49,86,-104,-50,-22,-19,107,12,123,8,-96,-83,101,-124,37,39,33,70,87,-2,-102,-35,-101,60,1,56,81,-90,-43,-14,-48,-78,81,118,122,-18,-117,-4,-117,45,40,40,65,-82}, 32), com.pp.gossiphub.Guard.d(new byte[]{-126,-124,110,90,56,31,-79,-118,-113,-121,107,74,42,19,-93,-20,-82,-114,-46,76,82,51,15,-70,-54,-84,-110,102,70,116,17,-9,-35,-65,-104}, 209)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-45,-67,-110,-127,-100,110,87,109,43,-22,-57,-84,-101,39,-58,-29,-36,99,5,70,0,89,-127,-35,-6,-60,122,31,90,23,-80,-115,116,-109,52,39,48,72,-113,-51,-22,-39,106,14,73,7,-96,-115}, 54), com.pp.gossiphub.Guard.d(new byte[]{-92,-102,-13,-67,97,85,33,78,-35,-64,-86,-109,41,111,38,11,-32,-41,-29,-79,100,84,75,55,19,-5,-56}, 149))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{42,7,-22,-120,-94,-117,108,69,45,5,81,-1,-45,-72,-119,117,80,60,89,-26,-39,-75,-118,60,86,49,2,-21,-34}, 73);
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
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{115,46,0,-7,-65,-7,-68,-111,126,73,121,-104,49,28,53,82,-83,-46,-9,-29,111,9,82,12,-83,-108,105,-120,33,9,37,66,-67,-62,-26,-1,-97,56,21,60,93,-91}, 35), com.pp.gossiphub.Guard.d(new byte[]{120,43,7,-4,-124,-124,-125,108,69,76,126,28,-20,-53,-6,-105,119,67,118,19,-5,-58,-68,-107}, 40)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,60,18,-9,-40,80,89,58,19,-1,-41,-15,-79,107,14,4,40,-85,74,111,88,-25,-128,-6,-124,37,26,33,71,120,-2,-101,-61,91,122,31,78,23,-79,-76,-76,-43,32,81,119,110,-18,-117,-28}, 124), com.pp.gossiphub.Guard.d(new byte[]{-121,-6,-45,93,65,53,1,-82,-22,-93,-124,109,69,45,71,-57,-63,-73,-61,75,101,96,12,27,-23,-56,-78,-108,126,75}, 181))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{127,84,55,87,-1,-40,-71,-110,120,86,124,16,-2,-53,-68,-126,101,79,100,14,-27,-44,-24,-106,97,87,54,8,-18,-8,-51,-13,-67,95,105,6,40,-59,-1,-125,-75,80,107}, 28));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{5,-22,-55,-19,-123,110,79,88,50,24,-78,-38,-76,-99,106,88,63,17,-70,-44,-65,-126}, 102));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{54,27,-2,-100,-74,-97,96,73,33,9,-91,-53,-89,-116,117,73,44,0,-83,-59,-84,-109}, 85), com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,53,30,-1,-56,-94,-120,34,74,36,13,-6,-56,-81,-127,42,68,47,18,-82,-2,-38,-82,-46,104,95,45,12,-2,-40,-78,-121,61,115,53,3,-36,-53,-71,-104,98,68,46,27,-58,-59,-79,-115,117,75,53,25}, 214));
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
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{37,-7,-51,-87,-125,97,4,2,6,-14,-128,-112,-2,-83,110,82,44,24,-5,-50,-10,-90,113,71,38,24,-2,-56,-67,-51,33,21,106,61,-23,-41,-26,-62,86,70,49,4,-12,-65,-33,-71,-118,126,72,45,17,-28,-33,-69,-109,51,123,21,87}, 106));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{6,122,83,-64,-44,-93,-118,122,13,8,14,-4,-64,-85,-126,38,3,100,34,-26,-127,-119,-101,-34,53,110,52,21,-19,-111}, 53)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{7,7,-23,-117,-105,-117,108,86,123,64,60,-14,-40,-67,-119,58,22,25,25,-14,-57,-69,-102,118,30,52,14,-6,-52,-20,-92,100,69,49}, 73) : tr(com.pp.gossiphub.Guard.d(new byte[]{100,4,107,-49,32,94,80,57,14,-12,-45,-67,-41,115,87,33,21,-77,82,119,101,-17,-119,-64,-116,45,5,41,78,-71,-58,-29,-46,-93,66,103,117,31,-71,-80,-68,-35,40,89,126,72,-10,-109,-4,83,-70,-1,-65,-127,35,127,35,4,-2,-128}, 132), com.pp.gossiphub.Guard.d(new byte[]{9,119,88,-44,-38,-80,-107,97,18,126,49,-31,-54,-65,-125,98,78,102,12,-26,-46,-92,-60,64,67,34,8,26,-66,-107,-110,-108,116,20,10,24,-7,-63,-3}, 58))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{38,-8,-62,-88,-59,67,66,47,4,-96,-34,-50,-83,-36,82,84,63,23,-73,-98,-122,-128,124,64,48,23,-22,-121}, 105) : tr(com.pp.gossiphub.Guard.d(new byte[]{74,110,66,41,6,-91,-62,20,66,102,103,31,-72,-109,124,58,-22,-55,-8,-66,120,83,59,83,-65,-113,-16,-84,98,72,45,25,-86,-19,-87,-109,103,5,-92,-59,36,65,102,96,30,-69,-108}, 170), com.pp.gossiphub.Guard.d(new byte[]{-1,-60,41,103,55,3,-21,-124,-124,-125,108,69,31,31,13,-20,-101,-109,-105,126,88,118,88,-86,-109,-111,-99,117,78,60,77,-56,-54,-66,-120}, 203))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-19,-35,-72,-111,120,95,50,76}, 157) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-100,110,68,44,12,-89}, 205) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-75,-11,-93,-126,49,121,33,8,-30,-116,-26,-44,41,124,38,22,-91,-9,-73,-115,115,65,88,59,93,-79,-123,-6,-70,116,82,55,7,-76,-9,-77,-123,113}, 149));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,85,1,-89,-104,-34,-5,-46,-69,90,127,127,-9,-112,-3,-108,53,10,49,87,-126,-50,-21,-13,107,12,123,-56,-25,-128,-48,-124,37,18,33,70,65,62,-35,-6,-45,122,30,95,23,-80,-78}, 132), com.pp.gossiphub.Guard.d(new byte[]{-124,-114,124,74,41,31,-86,-50,-87,-118,99,5,42,12,-10,-127,-87,-79,-115,105,93,55,22,-4,-36}, 208)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-66,-37,48,91,124,81,-8,-112,-37,-107,50,20,-14,17,-74,-70,-82,-53,60,75,109,104,-24,-127,-18}, 94), com.pp.gossiphub.Guard.d(new byte[]{52,-6,-38,-89,-106}, 119)));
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
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{51,28,-1,-45,-78,-110,116,94,120,22,-11,-42,-79,-128,97,88,50,3,-21,-115,-85,-118,103,76,104,1,-23,-55,-96,-122,112,82,96,119,48,-14,-46,-10,-88,118,87,35,95,-69,-102,-3}, 96));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{-1,-100,106,78,45,25,-18,-122,-119,-119,98,87,43,10,-26,-114,-92,-66,-118,124,19}, 208) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{-8,-123,97,91,33,19,-10,-43,-32,-117,96,89,39,11,-3,-51,-93,-55,53,11,2,12,-27,-46,-48,-73,-103,51,95,59,13,-7,-104}, 215) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{-11,-126,-89,86,10,13,13,-21,-61,-79,-127,103,2}, 174)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{63,88,52,16,-2,-55,-7,-111,121,22,20,26,-9,-64,-66,-103,107,1,41,13,-1,-53,-25,-30}, 31));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{-59,-12,-110,-67,85,100,120,57,-7,-107,-75,-112,113,84,35,28,-25,-49,-96,-114,42,76,48,19,-29,-41,-86,-126,110,1,38,54,18,-8,-49,-5,-46,88,86,51,4,-6,-35,-73,-46,32,1,100,78,-30,-34,-21,-117,101,90,34,7,-31,-35,-29,-127,109,69,94,48,84,-78,-79}, 158));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{-56,-4,-108,-88,91,115,109,56,-22,-38,-23,-49,72,86,32,10,-93,-27,-96,-115,-102,62,124,44,11,-70,-16,-74,-111,121,21,121,77,-78,-14,-68,-118,111,95,108,47,-21,-35,-87,-64,38,3,100,68,-48,-60,-77,-70,-118,61,125,63,9,-71,-15,-109,-47,59}, 147));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{-20,-82,-114,-46,76,82,51,15,-70,89,126,98,-10,-110,-39,-109,52,3,48,73,-79,-51,-22,-61,106,15,78,7,-96,-113,100,-125,36,25,32,121,80,-3,-101,-42,-102,63,18,55,80,-67,-44,-12,-1,113,22,103,-49,45,-52,-19,-27,105,14,107,6,-93,-102,-93,-60,49,-128,-2,-82,-115,60,114,52,31,-9,-105,54,83,-79,-45,-11,-10,112,9,91,13,-85,-84,106,42,-28,-62,-89,-105,36,103,35,21,-31,-65,94,123,90,-5,-100,-26,-104,49,30}, 162), com.pp.gossiphub.Guard.d(new byte[]{1,13,-27,-2,-48,-88,-116,59,94,54,22,-14,-105,-11,-70,124,69,113,4,-18,-34,-19,-83,123,90,105,33,-23,-64,-86,-60,46,28,97,35,19,-5,-36,-82,-37,94,88,44,22}, 66))));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-14,-105,-32,-113,40,18,44,77,-78,-55,-17,-32,102,3,91,-61,-30,-121,-7,-65,-40,7,92,124,119,-7,-98,-52,-106,50,51,-3,-36,63}, 18), com.pp.gossiphub.Guard.d(new byte[]{-26,-74,-127,116,68,59,7,-29,-53,-21,-93,77,91,105,72,-85}, 180)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-112,-108,110,113,87,51,27,-69,-56,-74,-105,99,22,54,24,-10,-45,-65,-123,127,0,99,66}, 194));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{83,-24,-61,-86,-116,114,91,122,22,-6,-36,-2,-125,122}, 124), com.pp.gossiphub.Guard.d(new byte[]{-78,-49,-94,-119,109,93,58,89,-19,-42,-70,-100,62,67,58}, 157), com.pp.gossiphub.Guard.d(new byte[]{12,49,3,-23,-15,-111,-82,-119}, 35), com.pp.gossiphub.Guard.d(new byte[]{-32,-99,120,3,41,3,-25,-121,-76,-109}, 207),
                com.pp.gossiphub.Guard.d(new byte[]{113,11,-7,-43,-66,-106,106,24,52,28,-6,-100,-95,-124}, 94), com.pp.gossiphub.Guard.d(new byte[]{122,16,-14,-58,-80,-33,110,74,47,67,-32,-39,-68,-57,101,79,43,75,-16,-41}, 85), com.pp.gossiphub.Guard.d(new byte[]{-23,-127,101,87,35,78,-31,-5,-36,-14,-99,107,21,59,17,-7,-103,-90,-127}, 198), com.pp.gossiphub.Guard.d(new byte[]{98,69}, 17)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{60,27}, 79);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{74,45}, 57).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{26,-9,-38,-8,-104,113,65,53,20,-9,-50,-93,-120,127,5,45,6,-5,-44,-81,-107,108,66,48,3,-17,-19}, 121);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-19,-41,52,93}, 200), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{4,56,-43,-116,-9}, 84) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-24,-28}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{118,18,33,-54,-11,-105,-49,54}, 56) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-76,-72}, 147) +
                com.pp.gossiphub.Guard.d(new byte[]{119,29,32,-55,-3,-111,-85,47,22}, 57) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-14,-2}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-68,-48,105,65,63,15,-18,-121,-70,-100,104,86,101,70,-89,-14,-118,-89,-35,62,3,115,31,-1,-49,-9,-103,99,89,56,83,-96,-113,-10,-34,4}, 178) +
                com.pp.gossiphub.Guard.d(new byte[]{77,49,91,-7,-43,-67,-106,100,21,118,87,-62,-6,-105,-51,46,19,99,15,-17,-33,-25,-119,115,73,40,67,-80,-97,-26,-18,-12}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{63,1,-85,-121,-69,-114,39,4,106,23,-25,-63,-96,-110,-101,49,124,50,31,-24,-42,-79,-109,57,81,53,7,-13,-98,-12,-65,69,106,110,75,-88,-122,-69,-109,105,87,37,4,-25,-114,-91,-78,-117,113,93,47,31,-3,-105,-25,-39,84,90,55,0,-2,-39,-85,-63,105,77,63,11,-90,-116,-105,-83,66,6,99,80,-65,-113,-37,-69,-117,51,85,47,21,-12,-67}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{69,92,54,18,-68,-100,-127,-74,83,106,118,54,-8,-42,-77,-125,117,75,110,10,-19,-58,-81,-55,108,70,50,4,-92,-123,-30,-50,65,113,90,47,19,-14,-34,-10,-100,118,66,52,83,-103}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-29,-123,-65,-89,83,113,97,92,-75,-35,-71,-125,119,26,48,18,-26,-48,-1,-116,97,64,98,12,-27,-58,-81,-117,99,11,37,13,-26,-45,-81,-74,-102,51,91,54,9,-74,-53,-65,-105,103,81,55,45,-31,-62,-86,-120,126,3,42,14,-32,-52,-104,-107,96,80,55,11,-17,-57,-52,-16,-123,113,87,125,115}, 162) +
                com.pp.gossiphub.Guard.d(new byte[]{-6,-44,-15,-85,47,3,43,76,-87,-114,-120,-84,88,126,8,40,-95,-126,-100,-37,-33,106,85,57,21,-112}, 147) +
                com.pp.gossiphub.Guard.d(new byte[]{3,98,18,-27,-5,-98,-16,-107,59,24,42,87,-53,-98,-69,-107,126,87,108,44,-83,-49,-87,-123,111,117,34,13,-2,-6,-25,-65,93,28,28,74,65,-62,-108,-121,-91,38,100,114,88,-54,-124,-16,-67,87,102,15,46,-54,-126,-18,-53,40,13,9,35,-39,-3,-119,-81,32,1,114,97,81,-7,-39,-83,-43,119,77,59,26,-75,-56,-81,-46,101,66,58,11,-121}, 35) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-127,-95,-78,-34,123,83,41,25,-4,-107,-92,-126,122,68,115,17,-2,-35,-31,-119,98,67,44,6,-20,-122,-90,-120,97,86,44,11,-27,-114,-40,-77,-114,60,5,117,29,-3,-63,-7,-101,97,95,62,81,-94,-111,-24,-36,6}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-82,-115,-87,-120,98,70,104,69,-35,-22,-113,-66,34,115,47,43,31,-23,-39,-65,-38,88,92,119,63,-47,-108,-2,-52,49,20,1,43,-38,-13,-118,-82,43,34}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{16,-8,-64,-73,-5}, 117) +
                com.pp.gossiphub.Guard.d(new byte[]{-82,-115,-87,-120,98,70,104,64,-35,-20,-118,-91,77,124,96,30,26,-67,-11,-97,-38,127,81,59,19,-75,-38,-68,-122,49,64,61,11,-2,-55,-91,-98,41,81,34,18,-94,-82}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{57,23,-105}, 95) +
                com.pp.gossiphub.Guard.d(new byte[]{-6,-116,-84,59,1,108,4,-25,-43,-80,-83,-111,109,28,41,21,-73,-38,-94,-97,121,80,125,4,-12,-62,-68,-121,98,66,101,25,-19,-61,-25,-44,59,11,39,7,-9,-113,-47,-85,-111,112,18,80}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-73,92,112,110,85,-66,-44,-82,-102,108,3,56,19,-6,-36,-94,-117,42,81,48,7,-13,-45,-112,-18,-46,111,94,46,13,-15,-39,-79,-122,75,64,33,16,-7,-53,-32,-107,97,71,109,99}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{-4,-46,-13,-87,49,29,41,78,-81,-120,-104,-71,72,97,3,68,-91,-7,-29,-60,39,0,88,44,24,-20,-101,-9,-120,56,21,38,20,-9,-40,-77,-106,117,18,18,79,-88,-5,-127,-82,84,5,100,69,-90,-121,-111,-78,65,86,122,127,92,-87,-124,-10,-100,114,64,122,26,-26,-34,-67,-53,47,90,37,9,-27,-96}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{111,78,-2,-55,-81,-54,36,65,103,68,-86,-128,-109,-87,70,15,76,113,11,-3,-41,-81,-100,37,107,116,46,-54,-17,-16,-84,58,115,108,66,-6,-54,-90,-100,109,26,26,71,-96,-19,-121,-74,95,87,123,5,32,-71,-107,-5,-40,53,18,6,39,-46,-5,-107,-46,47,28,115,67,-17,-49,-65,-57,105,83,41,8,-93,-34,-67,-64,-117,108,72,57,113}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-7,-99,116,94,58,84,-79,-23,-98,-69,82,14,31,3,-1,-53,-67,-115,99,6,53,1,-15,-113,-96,-112,-113,62,110,15,58,-45,-3,-8,-38,40,21,112,61,-41,-26,-113,-89,75,117,110,97}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{59,17,-11,-35,-6,-94,56,26,56,85,-74,-105,-127,-75,91,13,110,48,-84,-115,-20,-55,83,7,100,65,-41,-25,-119,-61,32,50,82,56,92,-87,-113,-7,-91,55,4,107,91,-9,-41,-89,-33,97,91,33,0,-80,-118,-67,-128,98,72,79}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{-92,-125,-79,-124,116,107,87,51,27,-24,-102,-87,-115,99,22,38,17,-16,-57,-93,-107,47,79,35,8,-7,-59,-96,-116,88,79,33,68,-95,-122,-113,-91,-88,65,117,25,35,-72,-103,-22,-55,57,81,49,5,-67,-33,-91,-125,98,39}, 132) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-47,117,76,38,2,-84,-119,-111,-90,67,122,102,48,-12,-57,-93,-107,101,123,30,60,18,-1,-56,-74,-111,115,105,60,16,-77,-97,-17,-48,43,96,8,59,-44,-30,-116,-80,37,44}, 210) +
                com.pp.gossiphub.Guard.d(new byte[]{-59,-45,-83,-104,22}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{10,105,13,-28,-50,-86,-60,36,121,8,46,57,-47,-32,-4,-76,116,25,25,25,-14,-57,-69,-102,118,17,104,68,-94,-115,-87,-123,121,92,58,2,-90,-11,-88,-126,123,1,7,62,19,-8,-49,-5,-109,106,24,36,31,-14,-38,-74,-106,49,95,58,26,-83,-40,-92,-123,46,34}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{76,32,98}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{-47,-80,-102,126,16,104,42,-62,-30,-114,-75,91,109,20,35,-47,-125,-55}, 180);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{71,-22}, 106), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-43,-3,-100,-41,44}, 144)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{92,74,37,25,-25,-114,-13}, 25)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-4,-104,-72,80,107,1,55,-62,-11,-101}, 184));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-111,-121,114,69,75,126,57,-7,-51,-77,-102,125,23,112,85,-43,-41,-14,-72,84,15,102,63,-29,-60,-66,-64}, 195)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-100,-126,99,95,106,8,-21,-60,-93,-106,119,3,36,0,-23,-13,-37,-71,-36,51,93,43,25,-7,-62,-11,-89,70,18,33,21,-3,-61,-92,-97,120,67,38,6,-82}, 206) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,75,-30,-121,-28,-65,-39,28,92,125,82,57,-40,-15,-41,117,18,108,18,-73,-99,-81,-56,51,76,109,109,-23,-114,-1,73,101,2,70,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-106,118,-107,50,53,50,87,-105,-49,-24,-52,108,13,117,-55,-24,-127,-2,-123,35,36,34,71,-97,63,-34,-5,-59,123,29,70,24,-80,-79,-75,-46,8,82,118,119,46,14,29,0,-22,-45,-23,-81,102,75,32,23,-93,66,103,88,31,-72,-125,-68,-35,29,89,126,95,59,-43,-14,-11,114,23,89,15,-88,-78,108,-117,44,60,40,65,-74,-59,-29,-28,-94,65,102,72,30,-70,-69,-69,-36,55,-104,55,80,-125,-44,-12,-13,113,22,125,14,-86,-83,-85,-52,33}, 165),
                            com.pp.gossiphub.Guard.d(new byte[]{-15,-92,-112,103,91,114,56,-44,-36,-18,-116,124,91,38,0,-19,-61,-25,-59,87,74,37,15,-96,-16,-53,-87,-36,75,86,56,1,-73,-15,-76,-103,118,65,113,86,-81,-62,-84,-103,101,73,33,72,-32,-57,-88,-127}, 183))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-59,116,20,83,17,-74,-80,110,-115,42,1,42,79,-74,-57,-32,-43,100,5,108,1,-90,-96,-34,-5,-54,123,28,113,-40,-9,-112,-13,-108,53,13,49,86,-89,14,-83,-54,39,74,111,86,39,-58,-29,-42,99,4,86,-64,31,-72,-101,-68,-36,29,89,126,97,-10,-110,-43,-109,52,25}, 55), com.pp.gossiphub.Guard.d(new byte[]{89,79,61,21,-18,-103,-118,-104,121,65,116,3,-9,-61,-67,-122,125,94,37,4,-28,-119,-18,-57,116,64,48,17,-5}, 30))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{5,19,-14,-127,-87,-84,-34,126,73,41,8,-4,-42,-93,-102,108,20,38,28,-11,-43,-67,-50,96,77,34,4,-3,-51,-87,-121,107,71,38,76,-95,-16,-45,-69,-100,111,94,122,26,-16,-46,-75,-98,52,81,51,18,-5,-113,-67,-126,99,69,100}, 68) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{6,70,-21,-63,-76,-62,116,80,91,63,9,-7,-101,-77,-118,56,69,51,4,-31,-38,-96,-108,116,15,58,2,-84,-56,-91,-121,124,78,40,16,-31,-125,-73,-110,105,113,89,125,44,-53,-102,-107,-80,71,24}, 71);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{-21,-95,-108,34,70,33,50,27,-67,-101}, 165) + g.title + com.pp.gossiphub.Guard.d(new byte[]{102,64,89,-66,-40,-78,-100,115,87,61,87,-29,-59,-80,-110,102,84,35,79,-17,-33,-87,-53,120,76,41,3,-1,-124}, 65);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{47,72,-75,-52,-19,-44,105,14,119,6,-94,-87,-93,-60,44,64,25,96,29,-70,-117,122,-103,62,25,54,82,-109,-45,-12,-10,112,9,102,13,-86,-76,-86,-50,15,71,96,77,-28,-124,-59,-127,38,55,94,122,113,-5,-100,-31,88,119,16,79,20,-75,-116,-79,-42,61,78,106,109}, 207), com.pp.gossiphub.Guard.d(new byte[]{120,47,27,-2,-62,-76,-59,73,66,43,15,-12,-6,-48,-68,-110,120,95,121,57,-12,-62,-68,-126,118}, 43))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{52,-28,-61,-14,-104,99,15,45,24,-2,-39,-81,-121,124,75,63,69,-15,-51,-90,-124,114,63,83,60,21,-11,-50,-68,-106,118,88,54,17,-67,-110,-127,-100,106,79,62,9,-85,-55,-95,-115,100,77,101,6,-30,-63,-86,-64,-116,113,82,50,85}, 117) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{-117,-107,101,95,106,40,-8,-41}, 206), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{-128,-120,123,11,31,25,-20,-58,-78,-128,36,113,39,0,-28,-26,-97}, 206));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{10,105,72,101,56,81,-60,35,2,55}, 42) + newVer + com.pp.gossiphub.Guard.d(new byte[]{120,95,-44,-64,-67,-97,118,17}, 88) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{56,-43,-42,-41,-76,-3,-73,-122,48,127,47,25,-17,-61}, 24) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{-29,-63}, 195) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{99,59,19,-27,-105,-68,-50,67,73,60,74,-32,-58,-25,-78,109,77,48,66,-44,-48,-37,-65,-119,121}, 52)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-30,-84,-104,110,89,61,72,-32,-57,-88,-127,112,14,97,9,18,-18,-49,-77,-115,127,84,61,25,-30,-58,-12,-43,50,66,53,12,-5,-33,-91,-97,115,9,61,23,-30,-60,-80,-122,113,1,41,49,29,-15,-55,-65,-97,125,22}, 174));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-66,49,114,-77,16,1,11,-6,-116,-116,-117,100,77,125,70}, 180)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{39,70,-52,-62,-92,-110}, 85), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{51,75,42,38,-12,-33,-90,-86,117,67,57,94,-64,-1,-111,-95,68,123,21,63,-71,-119,-89,-107,111}, 28);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-22,-94,-101,101,70,38,9,-29}, 174)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{114,63,31,-9,-115,-103,-71,70}, 49)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,88,-8,-111,-24,-107,50,58,50,87,-72,-49,-24,-33,108,12,65,9,-82,-122,102,-123,34,17,34,71,-65,-1,-104,-33,-100,61,47,-7,24,-79,-100,-75,-46,45,82,119,99,-17,-119,-46,-116,45,20,-23,8,-95,-119,-91,-62,61,66,102,127,31,-72,-107,-68,-35,37}, 187), com.pp.gossiphub.Guard.d(new byte[]{-23,-93,-100,100,69,39,6,-30,-123,-111,-79,78,1,53,49,31,-21,-35,-78,-106,120,90,59,19}, 173))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{33,-64,-113,-126,-91,92,11,31,25,-20,-58,-78,-128,36,118,16,45}, 113), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{119,60,2,-8,-43,-85,-49,45,99,59,15,-25,-120,-82,-120,37,103,43,16,-18,-51,-38,-15,-65,110,84,45,10,-3,-59,-10,-127,123,19,54,30,-25,-63,-94,-126,109,79,112,99}, 52) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-23,-90,-104,110,67,33,69}, 170)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{47,-82,-101,58,95,-86,-41,-16,-54,116,21,80,17,-74,-70,110,-115,42,62,42,79,-94,-57,-32,-38,-92,67,100,88,-32,-72,-95,-67,-37,28,90,127,99,-9,-111,-46,85,-77,82,119,92,-17,-119,-64,-116,45,26,41,78,-71,-58,-29,-19,99,4,93,0,89,-96,-35,-6,-53,122,30,95,-41,-10,-109,-2,-109,53,54,48,73,-74,-51,-21,-26,106,15,87,-57,-26,-125,-47,-125,36,17,32,120,121,61,-36,-3,-3,121,30,127,22,-77,-116,-77,-43,28,80,105,113,-19,-118,-7,74,105,14,82,6,-93,-108,-93,-59,0,64,25,118}, 125), com.pp.gossiphub.Guard.d(new byte[]{30,89,-86,-4,-102,-85,38,70,43,19,-21,-60,-92,-2,-34,77,93,40,14,-4,-104,-66,-104,53,86,33,29,-26,-61,-86,-100,45,88,36,74,-32,-58,-76,-110,100,72,47}, 76))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-59,-54,-76,-102,34,116,18,19}, 134)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{96,8,43,-84,-26,-81,-121,125}, 47) : com.pp.gossiphub.Guard.d(new byte[]{-112,-106,96,82,75,126,48,-7,-43,-81}, 195);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-55,100,5,106,1,-89,-110,-34,-5,-37,-69,90,127,109,-9,-112,-27,-108,53,22,49,87,-120,14,-83,-54,20,74,110,101,-25,-128,-22,-124,37,28,33,70,85}, 39), com.pp.gossiphub.Guard.d(new byte[]{52,30,-18,-99,-88,-108,58,122,52,24,-27,-48}, 96)) : tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,94,-12,-108,-33,-111,54,29,46,74,-121,-53,-20,-10,104,1,121,5,-94,-95,98,-127,38,49,94,122,123,-5,-100,-15,-104,48,55}, 183), com.pp.gossiphub.Guard.d(new byte[]{50,-1,-35,-80,-124,47,99,40,2,-2}, 116));
        int sCol = running ? 0xFFDC2626 : 0xFF047857;
        styleActionBoxTile(homeMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
        styleActionBoxTile(detailMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
    }

    private void toggleFloatingFromHome() {
        if (OverlayService.isRunning) {
            stopService(new Intent(this, OverlayService.class));
            OverlayService.isRunning = false;
            refreshMenuToggleTiles();
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,67,-25,-127,-56,-124,37,16,33,71,116,-2,-101,-61,-101,60,6,56,81,-108,21,-76,-43,60,81,119,104,-18,-117,-28,-117,45,40,-24,7,-96,-119,-92,-59,42,65,103,82,30,-69,-101,123,-102,63,1,55,81,-118,-44,-12,-11,113,22,84,14,-86,-85}, 170), com.pp.gossiphub.Guard.d(new byte[]{1,10,-22,-59,-73,-117,111,71,31,19,24,-14,-50,-6,-74,94,113}, 71))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{25,-11,-64,-90,-82,119,78,35,8,-45,-62,-82}, 117), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{34,0,-6,-52,-72,-126,101,71}, 80), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-1,-75,-118,106,72,40}, 177), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{103,43,7,-30,-53,-42,-80,-102,50,21,116}, 36), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-93,-60,49,64,24,95,29,-70,-92,122,-103,62,36,-10,21,-78,-97,-78,-42,17,79,104,85,-20,-116,-57,-119,46,56,-26,5,-94,-92,-94,-57,30,127,25,80,28,-67,-90,-71,-34,40,86,115,92,51,-46,-9,-22,111,9,74,12,-83,-65,105,-120,33,31,37,66,-103,-62,-26,-19,-97,56,38,60,92,-99,23,118,89}, 67), com.pp.gossiphub.Guard.d(new byte[]{-36,-42,-72,-97,112,83,55,31,-73,-28,-70,-101,103,18,119,80,-51,-63,-94,-97,127,10,8,11,-28,-61,-74,-105,45,12,111}, 159)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{4,57,16,-5,-45,-93,-120,43,65,43,15,-81,-20,-53}, 43), com.pp.gossiphub.Guard.d(new byte[]{-128,-67,-108,127,95,47,4,-89,-33,-92,-116,106,12,49,20}, 175), com.pp.gossiphub.Guard.d(new byte[]{-72,-59,-73,-99,125,29,34,5}, 151), com.pp.gossiphub.Guard.d(new byte[]{56,69,32,91,-15,-37,-65,-33,124,91}, 23),
                com.pp.gossiphub.Guard.d(new byte[]{106,18,-26,-52,-91,-113,-115,49,95,53,21,-75,-54,-83}, 69), com.pp.gossiphub.Guard.d(new byte[]{-93,-49,-85,-99,105,8,39,1,-26,-116,-87,-110,117,48,92,52,18,-76,-55,-84}, 140), com.pp.gossiphub.Guard.d(new byte[]{-90,-52,-90,-110,100,11,34,6,-29,-113,-34,-82,-46,126,82,52,86,-21,-62}, 137), com.pp.gossiphub.Guard.d(new byte[]{85,48}, 38)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{71,38}, 52);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-76,-109}, 199).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-59,-86,-119,45,79,36,18,24,-5,-38,-67,-106,127,74,118,16,-7,-58,-89,-102,98,89,49,29,-20,-62,-66}, 166);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-37,-96,-127,120,64,39,15,-1,-50,-92,-104}, 149))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-87,-69,-59,61,76,50,30,-10,-34,-9}, 192) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{2,16,23,-8,-47,-13,-114,109,16,63,7,-23,-61,-83,-54}, 56) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{40,4,68,-66,-51,-75,-97,117,95,120}, 65) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-118,-91}, 167), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{52,9,27,-93,-115}, 65));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-31,-72,-48}, 189))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{-87,-43,-74,-116,97}, 134)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-33,-58,-22}, 131))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{7,-20,-59}, 106));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{23,-2,-42,-67,-103,97,75}, 116));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{-91,-127}, 215))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{72,85,123,39,103,38,16,-22,-44,-92}, 170), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{22,28,-3,-62,-92,-49,75,67,43,2,-28,-52,-24,-75,99,68,32,26,-93}, 84)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{100,57,87,-61,80,84,46,49,23,-13,-37}, 134), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-122,-126,99,65,100,49,-19,-50,-76,-16,-88,80}, 200), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, com.pp.gossiphub.Guard.d(new byte[]{9,21,-10,-52,-9,-103,103,20,5,27,-29,-60,-70,-113,97,12,6,11,-6,-36,-94,-108,42,114,14,45,-46,-128,-105,-116,-110,115,79,122,54,-42,-98,-10,-101,113,86,54,20,-12}, 91)));
                    Intent mi = getPackageManager().getLaunchIntentForPackage(com.pp.gossiphub.Guard.d(new byte[]{-91,-118,105,13,54,14,-16,-11,-47,-75,-110,108,79,119,21,-10,-47,-68,-121,120}, 198));
                    if (mi != null) {
                        mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(mi);
                    }
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{65,32,48,-30,-59,-68,-76,102,64,43}, 49), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-37,-77,-125,100,72,55,10,-34,-56,-42,-70,-104,67,89,47,27,-6,-37,-77}, 168), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{83,83,61,29,-83,-106,-102,-70}, 27)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{57,-7,-53,-85}, 113)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{122,30,52,-47,-7,-10,-96,90,127,29,50,-37,-22,-118}, 59)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{26,62,-44,-15,-103}, 91)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-38,103,0,82,4,-91,-91,-95,-58,-41,-66,93,122,81,-6,-98,-43,-105,48,5,52,84,-115,-47,-9,-28,110,11,80,11,-84,-127}, 42), com.pp.gossiphub.Guard.d(new byte[]{42,-22,-61,-86,-116,33,114,90,47,8,-11,-55,-65,-99}, 102)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{-63,-29,-116,-93,71}, 141)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-58,-33,-15,-95}, 36) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-90,-30,-91,-114,103}, 134) : com.pp.gossiphub.Guard.d(new byte[]{-99,-101,-102,119,92,43}, 189)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-67,-3,-104,-82,80,110,18}, 157)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-66,-51,-22,-44,106,15,105,7,-96,-102,-92,-59,44,-127,32,121,107,-3,-102,-21,-102,62,57,55,80,-67}, 208), com.pp.gossiphub.Guard.d(new byte[]{44,-8,-40,-66,-97,116,24,28,19,-20}, 126))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-51,124,29,101,25,-66,-106,-74,-45,43,83,116,95}, 63), com.pp.gossiphub.Guard.d(new byte[]{-99,-85,73,105,14,39}, 207))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,17,69,99,100,-30,-121,-18,127,-98,59,14,59,92,-89,-40,-15,-15,117,18,107,18,-74,-73,-81,-56,37,76,108,103,-23,-114,-1,70,101,2,80,-62,-31,-122,-111,-66,-38,27,91,125,102,-8,-111,-24,-107,50,21}, 72), com.pp.gossiphub.Guard.d(new byte[]{-120,-110,100,24,19,18,-1,-44,-16,-93,103,78,41,5,-7,-52,-69}, 216))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{50,112,19,59,-57,-5,-119}, 18));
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
                com.pp.gossiphub.Guard.d(new byte[]{-89,-28,33,-126,-128,-125,-100,113,72,50,15,-96,-103,-8}, 69) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-61,-64,-3,94,-39,-39,-83,-109,122,93,119,63,-47,-114,-13,-46}, 33) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{-94,-119}, 130) + tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-34,63,-102,54,83,-75,-45,-12,-50,112,9,99,13,-86,-107,-86,-49,15,71,96,93,36,-61,-28,-45,96,57,43,61,90,-70}, 90), com.pp.gossiphub.Guard.d(new byte[]{-7,-54,66,64,50,10,-31,-60,-32,-109,-111,126,87,62,30}, 200)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-19,106,15,98,7,-96,-115,-92,-59,60,65,102,111,-34,-3,-102,-34,-102,62,53,55,80,-70,-44,-11,-52,113,22,90,14,-86,-95,-85,-52,22,72,97,89,-27,-126,-18,66,97,6,40,62,90,-101,-37,-4,-41,-72,87,112,102,52,-45,-12,-33,112,8,73,13,-85,-76,-86,-49,54,71,96,67,62}, 45), com.pp.gossiphub.Guard.d(new byte[]{5,20,-17,-53,-8,-74,117,65,61,5,-9,-111,-105,-114,99,72,63,75,-84,-119,-115,-97,118,76,54,26,-72}, 92))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-64,-114,43,58,43,76,-95,-56,-32,-19,-91,68,101,119,-31,-121,-76,-66,-37,52,91,125,114,56,-41,-16,-30,116,20,85,17,-74,-127,-82,-54,11,75,108,89,40,-57,-32,-41,100,5,124,1,-90,-104,-34,-5,-60,123,29,94,24,-79,-98,-75,-45,30,82,119,72,47,-50,-21,-23,107,13,68,8,-95,-119,-91,-62,61,66,103,117,31,-71,-80,-68,-35,5,89,126,72,-10,-109,-7,83,114,23,120,15,-87,-86,-84,-51,13,73,109,67,12,-59,-30,-53,98,7,127,63,88,-121,-36,-4,-3,-71,-97,55,80,-91,-44,-11,-51,113,22,110,14,-85,-109,-85,-52,39,-120,39,64,-112,-60,-28,-23,97,6,30,-7,-35,-4,-99,-43,89,120,17,76,21,-78,-115,-78,-41,58,-113,46,75,-86,-53,-20,-42,104,1,110,-59,-28,-123,-57,-127,38,58,94,123,80,-5,-100,-25,88,-48,-41,-72,-111,96,18,-79,-42,42,78,106,107,-21,-116,-36,-120,32,33,-27,4,-91,-75,-95,-57,-8,126,27,114,-37,-6,-97,-2,-105,49,50,52,85,-124,-47,-9,-24,-82,77,106,126,-22,-113,-9,-121,32,13,36,68,-125,-63,-26,-9,-98,56,24}, 17),
                    com.pp.gossiphub.Guard.d(new byte[]{103,39,71,-25,-58,-80,-118,116,68,96,56,31,-16,-39,-5,-106,112,91,50,24,-26,-47,-96,-46,126,94,111,23,-30,-39,-71,-54,104,75,36,9,-16,-54,-73,-62,120,69,75,112,119,-56,-38,-86,-39,63,101,51,17,-15,-42,-65,-47,91,74,55,74,-84,-55,-81,-123,103,80,102,10,-10,-125,-96,-109,111,104,77,56,92,-36,-37,-76,-99,100,22,33,21,-15,-110,-91,-97,47,79,46,24,-30,-36,-88,-100,98,8}, 41))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-24,-105,48,10,52,85,-77,-47,-10,-48,110,11,98,-53,-22,-113,-35,-121,33,46,36,69,-93}, 26), com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-70,-104,121,86,122,50,-3,-50}, 160))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,47,41,79,-118,-58,-29,-53,99,4,127,0,89,-65,-35,-6,-43,122,31,103,23,-80,-99}, 108), com.pp.gossiphub.Guard.d(new byte[]{-54,-50,-92,-127,105}, 139))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,101,8,-95,-114,-91,-61,14,66,103,71}, 139), com.pp.gossiphub.Guard.d(new byte[]{116,58,26,-25,-42}, 55)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{90,62,20,-15,-39,-119,-127,113,95,55,22,-30,-50,-93}, 59), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-30,-63,-94,-65,-111,127,80,57}, 131), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-50,-94,-70,112,76,41,4,-18}, 43), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-57,-90,-121,92,80,36,6,13,-5,-50,-76,-92,110,86,51,18,-8}, 166), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{16,-13,-52,-111,-103,99,64,47,7,-41,-62,-66,-107}, 113), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-88,-113}, 211);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{122,93,54,31,-58,-47,-77}, 29), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-65,-106,107}, 212), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-27,-25,-50,-76,-114,126,73,6,25,-29}, 128), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{28,-30,-60,-76,-128,122,93,63,47,-21,-49,-76,-97}, 120), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-46,-84,-110,102}, 104), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{83,42,39,-14,-50,-91,-99,97,87,53}, 58), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-96,-59,-29,-4,98,7,126,-1,30,-69,-87,-69,-36,41,88,112,113,53,-44,-11,-12,113,22,88,14,-86,-85,107,-118,47,26,39,64,-110,-60,-27,-27,97,6,23,-2,29,-70,-82,-70,-33,40,87,113,116,-12,-107,-6}, 200), com.pp.gossiphub.Guard.d(new byte[]{78,81,57,26,-23,-36,-8,-101,121,82,61,29,-78,-41,-71,-99,125,89,98}, 30)));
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
        ivPopGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_GIFT, 0xFF6D28D9));
        ivPopGift.setLayoutParams(new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
        giftIconBox.addView(ivPopGift);

        LinearLayout giftTitCol = new LinearLayout(this);
        giftTitCol.setOrientation(LinearLayout.VERTICAL);
        giftTitCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText(targetEntry != null && gameId != null && !gameId.trim().isEmpty()
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,107,26,-65,-121,-73,-48,52,84,117,77,-15,-106,-31,78,109,10,92,10,-81,-105,-89,-64,46,68,101,125,59,0}, 157), com.pp.gossiphub.Guard.d(new byte[]{117,35,1,-31,-58,-81,-63,71,118,88,41,70,-69}, 39)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-100,-54,-17,-41,103,0,110,4,-91,-67,97,-128,-39,11,93,123,123,58,-39,-2,-57,118,19,107,19,-76,-112,-80,-55,49,77,106,69,42,-55,-18,-14,102,3,116,3,-91,-96,-96,-7,-42}, 205), com.pp.gossiphub.Guard.d(new byte[]{39,-15,-41,-73,-108,125,15,9,4,-22,-33,-22,-94,109,94}, 117)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,106,-28,-123,-41,-127,38,0,94,123,67,59,-38,-1,-19,119,17,94,20,-75,-109,113,-112,41,8,45,74,-76,-54,-18,-9,103,1,66,-60,-29,-123,-26,-128,-39,1,93,122,68,58,-39,-2,-32,118,18,83,19,-76,-97,112,-113,40,43,44,77,-96,-55,-18,-49,102,3,122,3,-92,-111,96,-65,-40,24,92,124,119,-7,-98,-8,-106,51,10,51,84,-124,-48,-23,-48,109,10,66,10,-81,-128,-89,-63,8,68,101,125,-31,-121,-72,126,-99,58,61,58,95,-80,-41,-16,-57,116,21,71,-47,-16,-119,-9,-115,42,7,42,78,-113,-57,-29,-63}, 167),
                com.pp.gossiphub.Guard.d(new byte[]{99,59,24,-4,-47,-70,-48,110,14,42,13,-26,-49,-23,-124,110,69,32,10,-16,-57,-31,-124,-106,108,88,63,15,-10,-64,-8,-104,120,65,59,83,-21,-34,-91,-99,46,76,47,8,-27,-36,-90,-109,40}, 54)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{29,114,48,2,-6,-47,-76,-54,47}, 23) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{105,38,24,-2}, 42));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-106,-108,102,70,45,8,-84,-30,-114}, 210), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-47,-47,-91,-101,114,85,111,39,-55,-116,-88,-123,121,65,34,2,-92}, 149)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{124,27,38,-63,-8,-22,-66,93,124,27,79,-39,-8,-25,-122,-48,68,99,2,33}, 44));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,68,-25,-128,-5,-124,37,6,33,70,64,-2,-101,-18}, 170), com.pp.gossiphub.Guard.d(new byte[]{-27,-92,-118,96,71,45}, 166)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,18,33,70,64,-2,-101,-3,-101,60,6,56,81,-72,21,-76,-43,5,81,118,80,-18,-117,-25,-117,44,54}, 100), com.pp.gossiphub.Guard.d(new byte[]{-29,-75,-117,107,72,33,75,-51,-64,-82,-109}, 177)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-53,114,23,112,15,-88,-110,-84,-51,31,-119,40,65,-74,-59,-30,-36,98,7,97,63,88,-94,-36,-3,-44,-71,88,113,99,-11,-109,-40,-110,55,17,-17,14,-85,-118,-85,-52,54,72,97,78,-27,-127,-25}, 53), com.pp.gossiphub.Guard.d(new byte[]{-39,-43,-82,-100,106,23,55,85,-30,-46,-66,-104,116,15,60,8,-24,-50,-81,-124,40,76,35,28,-86}, 156))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,28,43,76,-74,-56,-31,-57,101,2,124,2,-89,-114,31,-66,-37,37,91,124,99,-8,-112,-37,-107,50,40,50,86,-105,1,96,67}, 110), com.pp.gossiphub.Guard.d(new byte[]{113,39,5,-27,-6,-45,-76,-110,124,20,119,86}, 35)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-1,-114,43,19,43,76,-88,-56,-31,-39,101,2,109,-62,-31,-122,-88,-66,-37,35,91,124,82,-8,-111,-55}, 17), com.pp.gossiphub.Guard.d(new byte[]{65,87,53,21,-22,-61,-19,-85,98,76,61}, 19)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{-46,-15,-110,-65,90,96,25,51,-49,-17,-97,-95,68,99,26,40,-52,-31,-118,-91,-69}, 147).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-124,-112,112,86,55,28,-80,-55,-81,-124,96,78,46}, 214) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,99,16,-87,-112,-83,-54,12,74,111,80,-25,-127,-62,-124,37,10,33,71,114,-2,-101,-28,91,122,31,112,23,-80,-118,-76,-43,54,81,119,104,46,-51,-22,-18,106,14,69,7,-96,-118,-92,-59,60,65,102,126,30,-69,-110,-69,-36,38,88,113,94,-11,-110,-58,-110,54,55,-17,14,-85,-126,-85,-51,14,72,97,94,-27,-125,-60,-126,39,60,-97,62,91,-70,-37,-4,-58,120,17,126,-43,60,103,55,29,-11,-56,-68,-116,97,2}, 147), com.pp.gossiphub.Guard.d(new byte[]{125,60,12,-73,-3,-80,-115,51,-48,-47,-46,-81,-19,-94,-126,127,75,42,28,-89,-25,-95,-119,106,76,97,72,43,-5,-47,-71,-100,104,88,53,94}, 58))));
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
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{67,44,15,-31,-55,-110}, 48), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-27,-58,-96,127,24,123,28,-67,-123,-71,-34,63,-106,53,82,-106,-46,-10,-3,111,8,98,12,-83,-108,-87,-50,18,70,98,105,-29,-124,-7,-128,-40,25,93,122,67}, 35), com.pp.gossiphub.Guard.d(new byte[]{-7,-57,66,68,61,67,-61,-62,-93,-70,-115,110}, 200)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{-97,62,91,-70,-37,-4,-58,120,17,126,-43,-12,-107,-41,-111,55,34,46,75,-93,-53,-20,-41,104,1,83,5,-93,-82,-94,-57,56,127,25,90,28,-67,-126}, 191), com.pp.gossiphub.Guard.d(new byte[]{28,31,27,-32,-53,-9,-73,118,87,54,1,-30}, 60)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-22,-105,48,11,52,85,-107,-47,-10,-60,110,11,83,11,-84,-105,-88,-63,1,69,98,77,34,9,-96,-7,-8,125,26,115,26,-65,-118,-73,-48,42,84,117,92,-15,-106,-16,-114,43,51,43,77,-114,-56,-31,-57,-91,68,101,68,-31,-122,-128,-66,-37,52,-110}, 26), com.pp.gossiphub.Guard.d(new byte[]{44,22,-8,-40,-88,-110,119,92,120,95,-61,-37,-72,-102,127,88,36,10,-22,-115,-120,-118,115,90,97}, 96))) : tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-125,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-17,121,31,90,22,-77,-85,-77,-44,46,80,105,67,45,-52,-19,-40,105,14,121,6,-93,-93,-93,-60,57,64,24,89,29,-70,-109,-70,-34,21,87,112,77}, 200), com.pp.gossiphub.Guard.d(new byte[]{-115,-120,126,64,62,2,-90,-23,-83,-128,103,79,51,58}, 204)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-55,102,2,67,3,-91,-66,-96,-7,-64,125,26,125,-38,-7,-98,-31,-106,50,51,51,84,-90,10,111}, 41), com.pp.gossiphub.Guard.d(new byte[]{-54,-38,-74,-112,124,23,35,27,-32,-38,-66,-53,48}, 156)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-40,-65,-38,84,117,26,86,-20,-51,-86,-117}, 188), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,22,66,102,107,31,-72,-107,-68,-36,17,-103,56,81,-72,-43,-13,-12,114,22,79,15,-88,-109,-84,-51,44,-119,40,65,-80,-59,-29,-28,98,7,119,-1,30,-69,-123,-69,-36,10,88,112,105,-11,-110,-19,-110,55,0,-17,14,-85,-120,-85,-52,55,72,97,86,-27,-126,-4,-126,39,54,-97,62,91,-76,-37,-3,-2,120,17,81}, 69), com.pp.gossiphub.Guard.d(new byte[]{-120,-128,114,70,48,65,-27,-25,-50,-76,-114,126,73,121,23,-7,-106,-84,-101,102,64,113,18,-32,-37,-93,-120,43,78,44,30,-18,-59,-96}, 198));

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
        ivMiniGift.setImageDrawable(VectorIcons.make(VectorIcons.ICON_GIFT, 0xFF6D28D9));
        ivMiniGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        miniGiftCorner.addView(ivMiniGift);
        heroStage.addView(miniGiftCorner);

        card3D.addView(heroStage);
        card3D.addView(space(12));

        TextView tvBadgeTop = new TextView(this);
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,86,0,89,-95,-35,-6,-48,122,31,71,-41,-10,-109,-28,-109,52,14,48,73,-81,-51,-22,-44,106,15,102,-57,-26,-125,-4,-125,36,10,32,121,76,60}, 131), com.pp.gossiphub.Guard.d(new byte[]{-117,-94,76,125,104,50,-56,-23,-117,-96,73,100,4}, 204)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-80,-43,-14,-51,114,23,96,15,-87,-84,-84,-51,41,-120,-24,7,-96,-86,-92,-59,21,65,102,96,30,-70,-93,-69,-35,30,-104,55,80,-70,-44,-11,-52,113,22,103}, 216), com.pp.gossiphub.Guard.d(new byte[]{-25,-78,-127,112,77,44,5,95,124,61,126,-37,89,86,54,3,-1,-37,-95,-106}, 166)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-77,-99,96,71,47}, 210), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-8,-58,-68,-122,114,76,43,13,-37}, 138), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-53,-73,-125,119,65,61,28,-4,-23}, 185), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-53,-76,-105,121,81,11}, 184), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{71,48,19,-3,-43,-106}, 52), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{29,-31,-39,-83,-97,99,70,38,62}, 111), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{100,85,52,24,-10,-22}, 23), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{72,57,24,-12,-46,-113}, 59), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-13,-44,-92,-118,112,78,32,20,22,-15,-45,-123}, 135), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{77,-2,-50,-69,-100,97,85,35,22,-92,-13,-110,-63,76,87,110,125,41,-21,-34,-72,-116,114,22,125,54,-26,-37,-67,-108,47,88}, 109) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{104,75,-81}, 67), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-1,-73,-103,117,90,48,84,-43,-34,-66,-111,123,71,35,11,-85,-18,-96,-101,119,74,36,29,-93,-60,-88,-110,-116,106,28}, 186));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-11,-59,-96,-119,96,71,90,100}, 133) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,66,-29,-123,-34,-128,-39,32,-99,60,93,-113,-39,-2,-57,118,18,83,-45,-14,-105,-42,-113,40,58,44,76,-115,9,-88,-63,52,69,98,116,-30,-121,-57,-65,-40,53,-100,59,92,-116,-40,-15,-58,117,19,82,18,-73,-104}, 166), com.pp.gossiphub.Guard.d(new byte[]{-128,-125,107,76,63,14,-86,-59,-89,-128,111,75,100,5,-21,-45,-77,-85,-48}, 208)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,37,86,115,74,-13,-108,-42,-112,41,22,45,75,-116,-54,-17,-64,103,1,72,4,-91,-102,97,-128,-39,4,93,123,124,-6,-97,-51,87,118,19,109,19,-76,-85,-80,-56,3,77,106,112,-22,-114,-49,73,-88,-117}, 89), com.pp.gossiphub.Guard.d(new byte[]{-12,-92,-110,-106,120,68,53,21,-3,-103,-76,-98,117,80,58,0,-9,-97,-2,-63}, 162)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{81,123,9,35,-34,-24,-117}, 31).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{73,40,11,-17,-61,-95,-69,100,67,44,5,12}, 42), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,90,20,-75,-75,113,-112,41,57,45,75,-116,-54,-17,-58,103,1,66,4,-91,-110,97,-128,-39,48,93,123,124,-6,-98,-57,-105,48,11,52,85,-76,17,-80,-55,56,77,107,108,-22,-113,-1,71,102,3,104,3,-92,-97,96,-65,-40,27,92,125,82,-7,-98,-27,-106,51,33,-13,18,-73,-104,-81,-55,10,76,109,109,-23,-115,-29}, 151), com.pp.gossiphub.Guard.d(new byte[]{108,43,4,-19,-121,-86,-116,103,70,44,18,-27,-65,-37,-91,-116,114,72,60,28,-73,-39,-89,-44,125,93,37,80,-18,-51,-71,-123,125,79,103}, 43)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{40,24,-18,-46,-68,-112,125,83,9,18,-11,-34,-73}, 94), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-59,-73,-125,121,73,39,8,-24,-12,-83,-120,101,66,25,17,-19,-41,-82,-124}, 179), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{64,48,6,-6,-44,-72,-107,107,113,42,13,-26,-49,-106,-104,108,65}, 54), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{16,-9,-40,-79,-84,123,85}, 119), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{52,19,-4,-43,-112,-102,100,88,39,15}, 83), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{31,-10,-37,-80,-85,99,89,54}, 120), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-77,-36,-66,-124,47,72,34,25,-27,-50,-24}, 147));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-114,-117,105,68,48,10,-20,-58,-32,-110,-101,115,73,123,41,-19,-39,-91,-126,112,80,114}, 200)));
        }
    }
}
