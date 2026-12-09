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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{5,99,83,-42,-44,-77,-49,60,29,126,93}, 53));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{6,98,84,-41,-41,-78,-48,61,30,127,90}, 54));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{27,59,-35,-97,-125,-65,64,122}, 85).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-16,-110,-78,54,104,22,55,-61}, 190) : com.pp.gossiphub.Guard.d(new byte[]{72,118,23,35}, 26);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{36,4,114,53,-11,-52,-18,-33,60,25,124}, 20);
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
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{-60,-51,-78,-109,-106,110,29,20,26,-24,-37,-73,-123}, 131);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-88,-123,100,6,42,3,-9,-61,-90,-123,96,77,90,45,83,-5,-44,-87,-118,113,71,62,20,-26,-47,-67,-125}, 203);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-128,-65,46,97,4,59,-86,75,72,69,38,100,39,23,-21,-41,-91,-1,-77,114,88,123,42,-8,-42,-78,-102}, 208);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{-43,-23,-118,-80}, 135);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{39,27,100}, 22);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{31,-8,-56,-90,-108,106,68,48,10,-19,-49,-104}, 107),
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
                    .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-102,-115,100,83,55,13,-9,-37,-31,-74,-102,108,84,58,18,-7,-40,-84,-98,121,91}, 201))
                    .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-2,-92,-120,106,75,35,69,-16,-52,-30,-105,101,109,87,59,5,-69,-37,-87,-120,55,95,59,0,-10,-43,-93,-103,123,87,99,76,-37,-58,-84,-119,116,67,101,0,-20,-43,-81,-116,-112,127,89,124,26,-12,-35,-8,-98,120,70,32,18,-2,-35,-16,-101,102,72,108,4,-20,-49,-95,-124,111,68,40,67,-46,-15,-32,-109,-74,77,28,26,42,-46,-106}, 171))
                    .setCancelable(false)
                    .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{121,35,19,-19}, 60), (d, w) -> finish())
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{11,42,-71,-12,-97,-90}, 91));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-95,-10}, 129) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-71,-102,115,21,22,28,-3,-62,-92,-118,124,13,31,30,-29,-35,-83}, 185));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{91,125,94,53,-41,-16,-44,116,21,109,17,-74,-126,-82,-53,50,75,108,110,-24,-127,-2,69,100,5,122,1,-89,-98,-34,-5,-52,123,28,76,24,-80,-69,-75,-46,36,82,119,79,-17,-120,-23}, 187), com.pp.gossiphub.Guard.d(new byte[]{-118,-9,-67,93,97,31,54,-47,-109,-127,-76,83,122,28,40,-56}, 187))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-120,-126,108,70,32,27,-17}, 205) : com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-15,-100,61,4,57,94,-107,-42,-13,-58,115,20,111}, 31)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{46,4}, 75) : com.pp.gossiphub.Guard.d(new byte[]{50,1}, 80);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{65,79,46,34,-16,-38,-76,-98}, 32), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-35,-4,-21,-90,65,120}, 141));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{-8,-97}, 142));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,24,41,78,-112,-58,-29,-29,99,4,105,-64,31,-72,-88,-68,-35,42,89,127,118,-10,-109,-4,83,114,23,85,15,-88,-120,-84,-51,38,73,110,89,38,-59,-30,-53,98,7,100,63,89,-100,-36,-3,-46,-71,88,113,115,-11,-109,-34,-110,55,31,47,72,-77,-52,-19,-1,105,14,121,6,-93,-83,-93,-60,41,64,24,83,29,-70,-92,122,-103,62,33,54,82,-107,-45,-12,-61,112,8,79,13,-86,-125}, 108), com.pp.gossiphub.Guard.d(new byte[]{16,11,-26,-50,-97,-73,-109,60,84,40,89,-5,-59,-77,-108,96,86,114,16,-80,-63,-85,-102,44,74,41,10,-25,-46,-88,-111}, 67)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-4,90,121,30,118,22,-77,-117,-77,-44,60,80,105,80,-19,-118,-52,-118,47,16}, 29), com.pp.gossiphub.Guard.d(new byte[]{-94,-110,-107,-75,89,103,14,41}, 147)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,39,84,117,101,-15,-106,-56,-114,43,4}, 87), com.pp.gossiphub.Guard.d(new byte[]{100,63,18,-6,-109,-101,-97}, 55)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-60,107,12,109,8,-96,-89,-91,-62,43,-126,33,70,122,-2,-102,-47,-101,60,22,56,81,-88,-43,-14,-26,114,23,110,15,-88,-92,-84,-51,34,73,111,106,-26,-125,-37}, 46), com.pp.gossiphub.Guard.d(new byte[]{-35,-49,-71,-102,110,92,120,54,-11,-42,-69,-122,124,69}, 158)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-112,-43,-14,-39,114,23,120,15,-88,-109,-84,-51,58,-119,40,65,-82,-59,-30,-35,98,7,110}, 216), com.pp.gossiphub.Guard.d(new byte[]{87,91,34,0,-29,-49,-76,-52,69,75,36,13}, 19)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-28,-114,-40,-16,-35,93,87,63,1}, 129));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,15,71,96,75,-28,-124,-59,-127,38,24,94,123,78}, 74), com.pp.gossiphub.Guard.d(new byte[]{34,-21,-60,-83,-113,34,96,36,59,12,-8,-49,-88}, 103)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-41,-71,-102,115,117,51,30,-13,-40,-68,-63,109,66,33}, 185));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-10,-101,60,7,56,81,-82,-43,-14,-32,114,22,79,15,-88,-109,-84,-51,58,73,111,106,-26,-125,-27}, 30), com.pp.gossiphub.Guard.d(new byte[]{11,27,-22,-53,-96,-103,103,80}, 91)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{84,85,86,-15,-78,-13,-110,15,12,47,108,-87,-56,-55,-54,101,38,103,6,-125,-128,-93,-32,-35}, 182));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,101,14,-85,-110,-85,-52,49,72,97,117,-27,-125,-36,-126,39,30,95,120,77,-4,-100,-41,-103,62,22,-10,21,-78,-101,-78,-41,47,79,104,91,-20,-116,-57,-119,46,61,38,67,-69,-61,-28,-59,-96,127,24,72,28,-67,-118,-71,-33,22,86,115,92}, 145), com.pp.gossiphub.Guard.d(new byte[]{96,45,15,-26,-10,-52,-80,-36,75,91,42,11,-32,-39,-89,-112}, 35)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{49,114,-77,-46,-49,-52,111,44,105,8,-119,-118,-91,-26,39,70,67,64,-29,-96,-99,-68,-3,62}, 211));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-16,116,20,95,17,-74,-128,-82,-53,50,75,108,124,-24,-127,-8,-123,34,42,34,71,-88,-1,-103,-48,-100,61,37,-7,24,-79,-110,-75,-45,27,82,119,64,-17,-120,-14,76,107,12,92,8,-95,-106,-91,-61,2,66,103,72,-33,-4,-69,-50}, 55), com.pp.gossiphub.Guard.d(new byte[]{18,2,-22,-49,-71,-119,43,107,42,11,-24,-45,-85,-112,35,4,97,44,16,-3,-42,-4,-65,127,79,49,20,-13,-107,54,117,-128}, 81))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-69,-56,-31,-15,101,2,68,2,-89,-120,31,-66,-37,9,91,124,73,-8,-112,-41,-107,50,27,-14,19,-106,-67}, 203), com.pp.gossiphub.Guard.d(new byte[]{-47,-56,-89,-79,-34,84,82,123,-104,31,42}, 130))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,15,54,83,-76,-45,-12,-50,112,9,91,-51,-20,-115,-51,-119,46,9,38,66,-125,-61,-28,-26,96,57,12,-3,28,-67,-75,-71,-34,59,86,115,118,51,-46,-9,-38,111,8,115,12,-83,-110,-87,-50,20,70,98,123,-29,-124,-1,-128,-39,46,93,123,118,-6,-97,-7,87,118,19,114,19,-76,-114,-80,-55,38}, 121), com.pp.gossiphub.Guard.d(new byte[]{79,82,56,29,-24,-33,-7,-99,121,66,48,6,-77,-45,-15,-122,110,66,36,8,-85,-49,-92,-119,110,74,101,5,-19,-58,-31,-112,-98,109,78,43,20,-24,-35,-10}, 31))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-13,-104,49,8,53,82,-85,-46,-9,-29,111,9,82,12,-83,-108,-87,-50,55,70,98,105,-29,-124,-32,64,-97,56,40,60,93,-76,-39,-2,-35,118,19,65,19,-75,-68,-80,-55,57,77,107,108,42,-55,-17,-53,-90,69,98,102,-30,-121,-43,-65,-39,16,92,125,77,-7,-98,-25,-106,50,51,51,84,-95,16,-81,-56,52,76,109,78,-23,-113,-64,70,101,2,122,2,-89,-116,-33,-7,-6}, 27), com.pp.gossiphub.Guard.d(new byte[]{19,3,-14,-45,-56,-79,-113,120,27,55,12,-21,-61,-10,-105,113,19,51,5,-80,-61,-85,-116,127,95,106,95,-88,-60,-82,-124,118,66,33,21,-27,-19,-51,-13}, 67))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{113,22,101,14,-85,-110,-85,-52,49,72,97,117,-27,-125,-36,-126,39,30,95,120,77,-4,-100,-41,-103,62,22,-10,21,-78,-107,-78,-42,17,79,104,114,-20,-116,-63,73,104,1,104,5,-93,-92,-94,-57,50,127,25,90,28,-67,-110,-71,-34,40}, 145), com.pp.gossiphub.Guard.d(new byte[]{-4,-86,-103,122,95,40,20,-31,-41,-29,-122,110,0,81,49,9,-68,-42,-69,-115,123,95,120}, 172))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-11,111,9,64,12,-83,-123,-87,-50,57,70,99,113,-29,-124,-1,-128,-39,23,93,122,83,-6,-98,-43,-105,48,42,-12,19,-76,-107,-80,-56,6,77,106,91,-22,-113,-9,71,102,3,125,3,-92,-69,-96,-8,-13,125,26,64,26,-66,-65,121,88,-69}, 50), com.pp.gossiphub.Guard.d(new byte[]{123,37,19,-12,-64,-70,-100,118,16,46,13,-18,-61,-66,-124,125,6,105,72}, 56))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-128,-42,-13,-13,115,20,121,-48,-17,-120,-12,-116,45,48,41,79,-118,-58,-29,-1,99,5,70,-50,-47,48}, 124), com.pp.gossiphub.Guard.d(new byte[]{-36,-57,-86,-126,98,68,46,72,-18,-56,-21,-54,45}, 143)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{30,11,-23,-44,-66,-108,109,81,52,23,-31,-35,-68,-100,49,86,46,7,-31,-55,-81}, 95) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-117,44,44,40,64,-117,-59,-30,-52,98,7,126,63,88,-120,-36,-3,-60,121,30,94,22,-77,-100,-77,-43,28,80,105,113,45,-52,-19,-40,105,14,80,6,-93,-93,-93,-60,41,-128,95,120,104,-4,-99,-22,-103,62,9,54,83,-92,19,-78,-41,58,79,104,93,44,-53,-20,-61,104,0,75,5,-94,-109,-94,-58,11,127,24,124,28,-67,-124,-71,-34,2,86,114,121,-13,-108,-50,80,111,8,88,12,-84,-95,-87,-50,38,-122,37,66,-77,-62,-25,-33,-97,56,28,60,93,-91,-39,-2,-39,-74,85,114,102,-14,-105,-32,-113,41,42,-20,11,-84,-122,-88,-64,1,69,98,118,-30,-122,-53,-65,-40,53,92,124,113,57,-40,-15,-31,117,19,84,18,-73,-98,111,-114,43,41,43,77,-124,-56,-31,-55,101,2,125,2,-89,-75,-33,-7,-16,124,29,69,25,-66,-120,-74,-45,57,-109,50,87,-123,-49,-24,-35,108,13,110,9,-81,-96,102,-123,34,9,34,71,-66,-1,-104,-19,-100,61,22,57,95,-112,-42,-13,-36,115,23,117}, 107),
                com.pp.gossiphub.Guard.d(new byte[]{-44,-46,-89,-105,99,16,60,7,-22,-62,-94,-124,110,8,46,8,-87,-124,-79,-121,101,69,90,51,93,-3,-101,-86,-117,119,83,35,22,-32,-109,-71,-108,105,15,58,2,-84,-54,-87,-99,97,81,39,17,-31,-125,-69,-114,117,109,30,58,29,-10,-33,-7,-108,126,85,48,26,-32,-41,-1}, 149)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{55,80,-65,-44,-12,-1,113,22,127,14,-85,-120,-85,-52,54,72,97,121,-27,-126,-4,66,97,6,58,62,90,-111,-37,-4,-42,120,17,104,21,-78,-90,-78,-41,46,79,104,100,-20,-115,-30,-119,47,42,38,67,-101,3,-94,-58,39,127,24,66,28,-67,-123,121,-104,49,23,53,82,-84,-46,-9,-35,111,8,115,12,-83,-83,-87,-50,63,70,98,99,35,-62,-25,-46,-97,56,40,-4,27,-68,-100,-72,-47,40,85,114,102,-14,-105,-4,-113,41,42,-20,9,-118,-67,104,-121,32,32,36,69,-86,-63,-25,-46,-98,59,19,-5,26,-65,-109,-73,-47,30,84,117,90,-15,-105,-56,78,109,10,121,10,-81,-65,-89,-64,2,68,101,74,33,-64,-103,-53,-99,58,11,58,95,-86,-41,-15,-14,-76,83,116,93,-16,-120,-61,-115,42,25,42,79,-99,7,-90,-61,61,67,100,77,-32,-72,-71,-67,-39,63}, 215),
                com.pp.gossiphub.Guard.d(new byte[]{19,20,-9,-37,-14,-112,115,76,33,24,-30,-33,-22,-128,123,7,53,17,-10,-54,-95,-107,108,102,30,49,19,-8,-47,-68,-100,55,66,58,84,-94,-110,-75,-107,121,71,46,9,-91,-118,-124,-99,107,82,44,73,-25,-57,-73,-119,-100,123,29,48,20,-3,-48,-74,-41,127,70,116,17,-2,-34,-77,-124,107,73,98}, 86))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-95,-46,-9,-25,111,8,74,12,-83,-126,105,-120,33,30,37,66,-88,-62,-25,-46,69,-66}, 213), com.pp.gossiphub.Guard.d(new byte[]{98,57,8,-32,-56,-88,-53,99,71,114,71}, 49)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-17,-2,-79,84,107}, 160));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-106}, 161) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{15,6,-21,-64,-28,-89,99,82,40,61,17,-4,-50,-65}, 72));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-123,-83,65,96,9,40,-50,-40}, 198)));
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
        lblLast.setText(com.pp.gossiphub.Guard.d(new byte[]{-9,-101,-86,76,23,3,38,-47,-9,-14,-74,81,98,11}, 187));
        lblLast.setTextColor(0xFF64748B);
        lblLast.setTextSize(10.5f);
        lblLast.setTypeface(Typeface.DEFAULT_BOLD);
        lblLast.setLetterSpacing(0.08f);
        lblLast.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblViewAll = new TextView(this);
        lblViewAll.setText(com.pp.gossiphub.Guard.d(new byte[]{12,0,-25,-118,-114,-119,106,67,54,68,97,34,123}, 77));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{121,50,18,-3,-49,-77,-105,127,23,18,28,-25,-61,-66,-112,105}, 63), com.pp.gossiphub.Guard.d(new byte[]{32,-22,-60,-93,-76,-105,115,91,117,84,-73}, 99));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-49,-61,-92,-103,125,8,2,8,-30,-51,-83,-121}, 141), com.pp.gossiphub.Guard.d(new byte[]{51,-25,-43,-28,-96,106,68,35,52}, 103));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,45,39,65,-120,-60,-27,-51,97,6,1,62,91,-119,-37,-3,-12,120,17,73,21,-78,-116,-78,-41,61,-113,46,75,-101,-53,-19,-18,104,1,104,5,-94,-101}, 106), com.pp.gossiphub.Guard.d(new byte[]{27,26,-9,-36,-8,-69,127,86,49,29,-31,-44,-93}, 92)), com.pp.gossiphub.Guard.d(new byte[]{-6,-55,73,68,50,12,-14,-58}, 202));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{5,15,-18,-50,-73,-1,-72,113,83,58,14,-16,-42,-80,-42,81,93,32,2,-3,-47,-74}, 68));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-37,-85,-118,99,70,33,0,-66}, 171) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,94,-19,-117,-54,-118,47,55,-25,6,-93,-66,-93,-59,6,64,25,75}, 176), com.pp.gossiphub.Guard.d(new byte[]{-43,-55,-86,-112,35,97,41,5,28,-11}, 135)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,74,-27,-125,-62,-126,39,24,95,121,112,-4,-99,-59,89,120,17,83,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-33,-119,47,42,38,67,-68,-61,-27,-26,96,57,6}, 168), com.pp.gossiphub.Guard.d(new byte[]{44,-30,-61,-72,-98,41,105,36,5,-32,-41,-80}, 110)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,5,54,83,-86,-45,-12,-10,112,9,118,13,-85,-84,-86,-49,32,71,97,104,-28,-123,-6}, 121), com.pp.gossiphub.Guard.d(new byte[]{115,55,30,-7,-43,-87,-100,107}, 63)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,119,-31,-121,-65,126,-99,58,40,-6,25,-66,-121,-74,-45,43,83,116,80,-16,-119,-15,-115,42,5}, 164), com.pp.gossiphub.Guard.d(new byte[]{-29,-94,-97,118,4,101,66,-45,-59,-37,-69,-104,113}, 168)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-8,-82,-122,108,79,53,7,-24}, 172), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,66,-119,-61,-28,-50,96,57,0,61,90,-70,-38,-1,-42,119,16,106,20,-75,-102,113,-112,41,59,45,74,-93,-54,-18,-27,103,0,90,4,-91,-100,-95,-58,-22,126,26,81,27,-68,-90}, 105), com.pp.gossiphub.Guard.d(new byte[]{119,60,28,-27,-47,-84,-102,45,109,47,7,-32,-58}, 52)), 0xFF0284C7,
                v -> openAdminTelegram());
        homeMenuBox = makeActionBoxTile(
                0xFFECFDF5, 0xFF6EE7B7,
                0xFF059669, VectorIcons.ICON_POWER, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-39,-35,-87,-107,114,5,9,6,-20,-44}, 138), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-52,-19,-63,105,15,74,6,-93,-106,-93,-59,10,64,25,65,29,-70,-124,-70,-33,26,-105,54,83,-70,-45,-11,-10,112,9,102,13,-85,-86}, 44), com.pp.gossiphub.Guard.d(new byte[]{8,1,-29,-54,-66,-55,69,66,40,16}, 78)), 0xFF047857,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-6,-97,-49,-105,49,50,52,85,-68,17,-80,-55,54,77,106,85,-22,-113,-8,-121,33,40,36,69,-104,1,-96,-7,-21,125,26,107,26,-66,-71,-73,-48,61,-102,-3,-36}, 26), com.pp.gossiphub.Guard.d(new byte[]{72,95,56,10,-12,-34,-11,-109,114,95,52,3,-95,-128,-29}, 27)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-1,-65,-123,123,77}, 172));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{121,42,82,-35,-39,-83,-100,108,94,50}, 52));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-6,126,27,116,27,-68,-117,-72,-47,40,85,114,116,-14,-105,-8,79,110,11,91,11,-83,-82,-88,-63,40,-123,36,69,-111,1,-96,-7,-52,125,26,101,26,-65,-65,-73,-48,45,84,116,117,-15,-106,-25,-114,42,33,43,76,-79,8,-89,-64,61,68,101,93,-31,-122,-90,-66,-38,17,91,124,108,56,-41,-16,-32,116,21,98,17,-73,-82,-82,-53,36}, 65), com.pp.gossiphub.Guard.d(new byte[]{2,9,-31,-51,-19,-93,101,70,32,6,-30,-122,-126,-123,110,71,50,64,89,-66,-15,-75,-104,127,87,43,18}, 81)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{37,66,-85,-62,-25,-60,-97,57,60,60,93,-78,25,-72,-47,1,85,115,116,-14,-105,-2,67,-82,77,106,65,-22,-114,-59,-121,32,21,36,69,-68,-63,-26,-40,-98,59,4,-5,26,-65,-85,119,-106,51,6,51,84,-81,-48,-23,-23,109,10,115,10,-82,-81,-89,-64,45,68,100,111,-31,-122,-121,126,-99,58,3,58,94,-107,-41,-16,-22,116,20,95,17,-74,-128,-82,-53,50,75,108,118,-24,-127,-8,-123,34,27,-30,1,-90,-81,-34,-5,-61,123,28,114,24,-80,-69,-75,-46,35,82,118,119,-17,-120,-5,76,107,12,92,8,-95,-106,-91,-62,39,66,102,103,-33,-2,-101,-61,-101,61,52,56,81,-71,-43,-14,-51,114,23,122,-49,-18,-117,-39,-117,44,25,40,64,-121,-59,-30,-53}, 197), com.pp.gossiphub.Guard.d(new byte[]{-20,-74,-122,53,64,60,82,-29,-43,-87,-100,104,95,35,74,-18,-55,-86,-125,118,8,99,18,-13,-55,-36,-69,-114,60,29,122,11,-3,-42,-70,-127,125,94,55,81,-4,-58,-83,-120,98,88,47}, 184)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{107,14,56,-42}, 56));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,8,76,108,103,-23,-114,-24,-122,35,26,35,68,-85,0,-33,-8,-59,124,28,93,25,-66,-88,-74,-45,43,83,116,115,-16,-119,-10}, 79), com.pp.gossiphub.Guard.d(new byte[]{-115,-69,90,9,27,34,-46,-15,-115,-83,69,114}, 204)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-63,107,12,119,8,-95,-111,-91,-62,61,-126,-18,-64,-77,127,83,59,14,-5,-34,-67}, 46), com.pp.gossiphub.Guard.d(new byte[]{82,92,50,28,-17,-40,-65,-110,54,26,116,-109,52,28,48,73,-80,-51,-22,-36,106,15,118}, 30))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-76,-43,62,81,118,81,-18,-117,-50,-117,44,27,40,65,-72,5,-90,-27,16,-127,-123,-79,-103,113,85,40,18}, 84) : com.pp.gossiphub.Guard.d(new byte[]{23,31,-9,-61,-89,-98,100,11,-88,-17,26,-121,38,67,-88,-61,-28,-33,96,57,60,61,90,-87,-38,-1,-58}, 82));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{46,4}, 75) : com.pp.gossiphub.Guard.d(new byte[]{70,45}, 36);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{30,-18,-51,-125,-105,123,87,63}, 127), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{35,11}, 70).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{110,43,18,-18,-38,-80,-110,114,21,32,28,-78,-12,-66,-120,98,68,63,3}, 61) : com.pp.gossiphub.Guard.d(new byte[]{-75,-46,63,82,119,78,-17,-120,-49,-116,45,24,41,78,-71,6,-91,-62,46,66,103,94,31,-72,-118,-68,-35,36,-103,56,81,-116,-43,-14,-51,114,23,98,15,-87,-84,108,-117,44,16,40,64,-103,-59,-29,-28,98,7,91,63,89,-102}, 85)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-96,-53,-20,-41,104,1,68,5,-94,-111,-94,-57,62,-65,94,123,111,59,-38,-1,-1,119,16,87,20,-75,-126,-79,-41,8,78,107,112,-21,-116,-10,72,103,0,106,4,-92,-91,-95,-58,-22,126,26,87,27,-68,-111,-72,-48,29,-107,52,85,-86,-47,-10,-63,110,10,83,-53,-22,-113,-30,-121,32,21,36,69,-67,-63,-26,-13,-98,59,12,59,93,-108,-40,-15,-46,117,18,123,-46,-15,-106,-38,-114,43,28,43,76,-83,-56,-32,-31,-91,68,101,72,-31,-122,-127,-66,-37,44,91,124,85,-8,-112,-47,-107,50,27,50,84,-76}, 206), com.pp.gossiphub.Guard.d(new byte[]{9,14,-15,-61,-75,-99,52,81,55,5,-25,-54,-85,-125,44,110,36,14,-28,-50,-75,-115,36,5,98,35,-31,-15,-39,-79,-99,59,91,55,1,-29,-33,-72,-111,61}, 90)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{43,-20,-54,-86,-113,104,90,90,126,-99,58,46,58,95,-88,-41,-16,-57,116,20,85,-47,-16,-119,-4,-115,43,32,42,79,-97,-57,-31,-18,-92,67,100,88,-32,-71,-128,-67,-38,28,90,127,89,55,-42,-13,-31,115,20,97,16,-88,-81,-83,-54,35}, 102), com.pp.gossiphub.Guard.d(new byte[]{8,54,26,-8,-100,-99,-106,118,89,35,31,-5,-45,-13,-66,126,87,32,78,-30,-62,-21,-89,96,70,46,11,-20,-34,-90}, 64))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{59,19,-29,-60,-88,-105,106,126,40,54,26,-8,-29,-71,-113,123,90,59,19}, 72), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{22,-16,-58,-93,-115,116,119,97,53,21,-1,-33,-122,-102,98,84,55,24,-10}, 101), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{110,44,0,-26,-126,-114,-82,-34,62,112,53,21,-13,-44,-79,-115,115,21,-76,-43,7,81,118,95,-18,-118,-53,75,106,15,122,7,-95,-82,-92,-59,21,65,103,84,30,-69,-116,123,-102,63,36,55,80,-85,-44,-12,-19,113,22,88,14,-85,-110,-85,-51,22,-120,39,65,-81,9,-93,-59,42,-128,95,120,81,-4,-99,-28,-103,62,7,-10,21,-78,-84,-78,-42,29,79,104,66,-20,-115,-12,-119,46,13,-26,5,-94,-74,-94,-57,48,127,24,111,28,-68,-67,121,-104,49,29,53,82,-84,-46,-9,-64,111,9,74,-52,-21,-116,-49,-120,33,30,37,66,-81,-62,-26,-25}, 38), com.pp.gossiphub.Guard.d(new byte[]{104,86,58,24,-68,-12,-108,-40,56,99,55,5,-76,-37,-69,-107,116,74,32,77,-18,-34,-88,-117,100,66,102,4,-10,-58,-93,-63,52,50,11,37,92,-17,-43,-7,-118,114,69,33,27,-31,-41}, 32)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-68,-112,118,18,30,54,-55,-114,47,108,-87,10,4,1,-23,-49,-88,-115,121,71,97,-128,-39,11,93,122,75,-6,-97,-22,-105,49,50,-12,19,-76,-102,-80,-56,3,77,106,89,-22,-114,-61,-121,32,58,36,69,-67,-63,-26,-35,94,125,26,105,26,-66,-77,-73,-48,2,84,116,121,49,-48,-23,-56,109,11,76,10,-81,-66,-89,-64,59,68,101,78,-31,-121,-72}, 182), com.pp.gossiphub.Guard.d(new byte[]{-11,-75,-97,127,25,23,49,-48,-107,54,115,-80,17,22,3,-31,-52,-72,-126,100,78,104,5,-13,-57,-90,-113,103,1,51,43,31,-28,-49,-5,-116,112,75,62,20,-7,-47}, 189))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{54,-42,-105,54,83,-79,-45,-12,-49,112,9,91,13,-86,-103,-86,-50,15,-121,38,67,-82,-61,-27,-20,96,57,17,61,90,-91,-38,-1,-48,119,17,82,20,-75,-128,-79,-41,8,-114,-128,-123,101,67,36,1,-3,-61,-27,4,-91,-72,-95,-58,-63,126,27,118,27,-68,-117,-72,-48,17,-107,52,85,-96,-47,-9,-28,110,11,91,11,-83,-94,104,-121,32,29,36,68,-113,-63,-26,-54,-98,58,49,59,92,-87,-40,-15,-55,117,18,123,-46,-15,-106,-22,-114,42,43,43,76,-100,-56,-32,-31,-91,68,101,80,-31,-121,-66,-66,-37,9,91,124,70,-8,-112,-55,-107,51,52,-14,17,-74,-128,-82,-53,50,75,108,69,-24,-128,-63,69,102,35,86,-63,-32,-71,-116,-67,-37,16,90,127,111,-9,-111,-34,-108,53,2,-15,16,-87,-78,-83,-54,53,74,110,119,-25,-128,-46,-124,37,28,33,71,96,62,-35,-6,-47,122,31,104,23,-80,-97,-76,-43,34,-111,48,72,-92,0,-84,-52,33,-119,40,65,-86,-59,-30,-35,98,7,112,-1,30,-69,-93,-69,-35,20,88,113,89,-11,-110,-19,-110,55,26,-17,14,-85,-71,-85,-52,57,72,97,84,-27,-125,-60,66,97,6,21,62,90,-111,-37,-4,-42,120,17,104,21,-78,-101,-78,-42,23,79,104,95,44,-53,-20,-17,104,1,106,5,-94,-99,-94,-57,48,-65,94,123,106,-5,-99,-40,-104,49,4,53,83,-108,18,-79,-42,32,78,107,82,-21,-116,-27,-120,32,33,-28}, 121),
                com.pp.gossiphub.Guard.d(new byte[]{108,50,28,-10,-105,-103,-69,56,19,31,24,-2,-58,-93,-124,118,78,106,10,-25,-54,-74,-119,97,87,39,13,-7,-65,-42,-76,-104,126,73,121,12,-1,-45,-11,-106,102,80,51,28,-22,-114,-92,-113,100,68,105,-118,7,50,-27,-107,118,75,34,11,19,-25,-99,-88,-102,106,25,44,31,-9,-63,-12,-128,98,94,36,79,-70,-128,-7,-53,126,64,37,2,-11,-123,-80,-116,34,83,37,48,14,-8,-46,-5,-114,113,93,119,6,-12,-38,-74,-98,48}, 59)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,44,50,86,-111,-49,-24,-33,108,13,114,-55,-24,-127,-43,69,100,5,122,1,-90,-95,-34,-5,-42,123,29,82,24,-79,-122,-75,-45,30,82,119,111}, 117), com.pp.gossiphub.Guard.d(new byte[]{105,19,52,-42,-22,-8,-47,54,102,1,35,-62,-2,-126,-69}, 61)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,125,-9,-111,-40,-108,53,29,49,86,-79,-50,-21,-51,107,12,103,8,-95,-103,-91,-62,43,-126,33,70,106,-2,-101,-12,-101,61,52,56,81,-119,-43,-14,-51,114,23,69,15,-87,-96,-84,-51,21,-119,-32,-77,99,73,33,4,-16,-64,-83,-10}, 186), com.pp.gossiphub.Guard.d(new byte[]{-18,-93,-123,126,72,43,19,-90,-28,-96,-114,107,79,96,119,42,-8,-48,-66,-99,107,89,58,95}, 173))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-62,111,8,115,12,-83,-83,-87,-50,63,70,98,99,-29,-124,-23,-128,-40,19,93,122,67,58,-39,-2,-28,-74,85,114,100,-14,-106,-41,-113,40,3,-20,11,-84,-123,-88,-63,57,69,98,91,-30,-122,-51,-65,-40,57,92,125,68,-7,-98,-25,-106,51,11,51,84,-75,16,-81,-56,43,76,108,109,-23,-114,-47,-122,34,37,35,68,-87}, 50), com.pp.gossiphub.Guard.d(new byte[]{-31,-67,-119,101,10,5,1,-28,-61,-85,-105,102,2,5,5,11,-1,-44,-80,-120,58,31,120,48,-9,-40,-79,-128}, 174))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,71,1,-90,-73,-34,-5,-50,123,28,103,24,-79,-79,-75,-46,59,-110,49,86,-102,-50,-22,-31,107,12,102,8,-95,-104,-91,-62,28,66,103,94,31,-72,-113,-68,-35,13,-103,56,81,-123,21,-76,-43,20,81,118,69,-18,-117,-19,-117,45,46,40,65,-103,5,-92,-59,58,65,102,96,30,-69,-91,-69,-35,20,88,113,99}, 132), com.pp.gossiphub.Guard.d(new byte[]{-17,-94,-108,122,24,24,24,-7,-35,-67,-105,49,115,46,26,-20,-64,-92,-115,41,14,103,51,-11,-64,-94,-106,100,83}, 188))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,60,86,114,121,-13,-108,-29,-112,40,37,45,74,-108,-54,-17,-41,103,0,71,-60,-29,-124,-21,-128,-40,19,93,122,84,-6,-97,-26,-105,48,29,52,84,-107,-47,-10,-35,-82,77,106,71,-22,-113,-32,-121,33,40,36,69,-91,1,-96,-7,-21,125,26,107,26,-66,-71,-73,-48,61}, 89), com.pp.gossiphub.Guard.d(new byte[]{-42,-40,-68,-127,116,16,14,13,-7,-59,-67,-113,41,110,43,9,-28,-48,-86,-116,102,0,111,63,19,-7,-41}, 149))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-42,124,28,87,25,-66,-123,-74,-46,31,83,116,110,-16,-119,-15,-115,42,41,-22,9,-82,-115,-90,-62,9,67,100,78,-32,-71,-128,-67,-38,51,90,126,127,-9,-112,-25,84,115,20,125,16,-87,-122,-83,-53,6,74,111,79,39,-58,-29,-35,99,5,94,0,88,-103,-35,-6,-32,122,30,95}, 63), com.pp.gossiphub.Guard.d(new byte[]{14,11,-23,-60,-80,-118,108,70,96,47,31,-13,-39,-73,-38,122,84,56,5,-16,-48}, 72)));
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
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{71,96,73,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-15,88,119,16,126,20,-75,-115,-79,-42,26,78,106,97,-21,-116,-15,72,103,0,86,-60,-29,-124,-32,-128,-39,33,93,122,86,-6,-97,-26,-105,48,50,52,85,-86,17,-80,-55,62,77,106,84,-22,-113,-16,-121,33,34,36,69,-99}, 167), com.pp.gossiphub.Guard.d(new byte[]{-8,-72,-106,55,112,60,12,-77,-108,-15,-76,106,88,36,15,-18,-118,-101,-115,116,67,49,68,-85,-16,-82,-113,-117,62,18,124,53,-11,-41,-11,-91,121,90,32,90}, 186))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-127,38,26,94,122,113,-5,-100,-10,-104,49,8,53,82,-78,-46,-9,-34,111,8,114,12,-83,-126,105,-120,33,35,37,66,-85,-62,-26,-31,-97,56,19,60,92,-111,-39,-2,-47,118,19,107,19,-76,-107,112,-113,40,50,44,76,-117,-55,-18,-43,-90,71,68,119,34,-63,-26,-17,-98,58,61,59,92,-122,24,-73,-48,14,84,117,76,-15,-105,-45,-114,43,18,-21,-62,71,71,41,75,-41,-53,-84,-106,33,15,31,8,20,-18,-49,-81,-104,116,30,118,-107,50,31,50,87,-82,15,-82,-53,60,75,109,104,-24,-127,-39,-123,35,36,-30,1,-90,-120,-34,-6,-5,123,28,119,-40,-9,-112,-12,-108,52,53,49,86,-112,-50,-21,-46,-89,-118,-120,-116,39,111,1,68,99,4,82,-64,31,-72,-100,-68,-35,37,89,126,90,-10,-109,-22,-109,52,54,48,73,-74,13,-84,-51,12,73,110,96,-26,-125,-27,-125,36,30,-32,63,88,-83,-36,-3,-59,121,30,111,22,-78,-77,-77,-44,14,-112,47,72,-104,-52,-19,-38,105,15,70,6,-93,-116,121}, 97),
                com.pp.gossiphub.Guard.d(new byte[]{-20,-88,-122,99,71,101,18,-24,-55,-85,-128,105,68,36,127,10,-14,-45,-73,-38,-5,-72,-61,86,-25,-47,-96,-105,101,16,40,15,-32,-55,-21,-114,104,92,38,74,-91,-27,-89,-62,72,100,31,120,93,-8,-34,-84,-112,123,82,118,28,-16,-42,-68,-123,121,91,55,77,-29,-59,-22,-69,103,72,50,69,-21,-47,-30,-81,111,113,19,15,19,-12,-50,-7,-41,55,96,60,6,-25,-57,-80,-100,53}, 173)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,37,72,96,107,-27,-126,-20,-126,39,30,95,120,85,60,-37,-4,-46,120,17,105,21,-78,-90,-78,-42,29,79,104,85,44,4,106,-119,46,6,38,67,-69,-61,-28,-52,96,57,0,61,90,-100,-38,-1,-64,-73,86,115,68,-13,-108,-18,-112,41,22,45,75,-116,-54,-17,-9,-89,70,99,114,-29,-123,-64,-128,-39,44,93,123,122,-6,-97,-16}, 75), com.pp.gossiphub.Guard.d(new byte[]{-32,-66,-120,98,11,14,12,-2,-50,-91,-128,36,113,39,18,-27,-21,-98,-119,-109,116,86}, 175))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{127,57,17,-14,-44,-7,-75,120,82,48,78,-77,-25,-65,-100,102,67,36,24,-18,-50,-23,-87,100,69,32,23,-16,-126,-23,-95,-109,114,29,27,26,-9,-36,-85,-41,67,91,56,28,-15,-38,-75,-117,46,-49,-52,-55,-86,-25,-89,-57,74,74,35,10,-20,-120,-54,-98,-114,109,6,123,42,-55,-104,-101,-66,69,20,18,22,-4,-39,-95,-50,123}, 62) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-87,-120,37,102,-89,4,99,32,-12,-55,-45,-70,-35}, 137) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{72,37,-27,-23,-41,-66,-103,59,115,29,66,-73}, 66) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-32,-37,100,5,75,1,-90,-73,-34,-6,-15,123,28,70,-62,55}, 86), com.pp.gossiphub.Guard.d(new byte[]{14,13,-18,-61,-66,-124,125,18,103}, 79)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,51,81,118,80,-18,-117,-31,-117,44,23,40,65,-127,-59,-30,-37,-94,65,102,109,30,-69,-87,97,90,121,30,111,22,-77,-95,-77,-43,28,80,105,94,-19,-118,-12,-118,46,55,-25,-50,-27,-125,-28,66,97,6,30,62,91,-93,-37,-4,-44,120,17,104,21,-78,-76,-78,-41,40,-122,-60}, 84), com.pp.gossiphub.Guard.d(new byte[]{-117,-117,123,69,40,15,-87,-28,-88,-123,110,30,99,35,-30,-44,-42,-88,-104,60,19,107,89,-36,-46,-96,-100,119,86,114,62,-2,-61,-73,-60,6}, 207)) +
                com.pp.gossiphub.Guard.d(new byte[]{110,62,29,-74,-117,-102,-71,40,107,14,53,-92,-43}, 47) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{12,107,-120,9,10,-25,-58,71,81,42,14,-27,-128}, 44) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{43,4,58,8,-12,-33,-66,-38,80,124,109,86}, 33) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,48,52,84,-97,-47,-10,-64,110,11,114,11,-84,-68,-88,-63,56,69,98,106,-30,-121,-24,-65,-39,16,92,125,101,57,-40,-15,-60,117,18,68,18,-73,-74,-81,-56,4,76,109,117,41,-56,-31,-13,101,2,115,2,-90,-95,-33,-8,-43}, 119), com.pp.gossiphub.Guard.d(new byte[]{42,-22,-61,-84,-105,117,0,126,61,30,-13,-50,-76,-115}, 102))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,84,-27,-126,-44,-126,39,38,95,120,116,-4,-99,-59,89,120,17,110,21,-78,-99,-78,-42,29,79,104,71,-20,-115,-30,-119,47,42,38,67,-84,3,-94,-57,57,127,25,66,28,-68,-67,-71,-34,12,86,114,115}, 168), com.pp.gossiphub.Guard.d(new byte[]{-44,-49,-94,-118,102,70,97,15,10,-22,-99,-65,-105,127,88,54,27,-17,-101}, 135))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{47,-45,-12,-114}, 125));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{21,55,-44,-3,-112,-80}, 89));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-15,-103,62,8,54,83,-114,-45,-12,-49,112,9,126,13,-86,-109,-86,-49,38,71,97,103,-28,-123,-5}, 28), com.pp.gossiphub.Guard.d(new byte[]{-8,-66,-116,98,88,40,14,-18,-119,-114,-126,103,81,49,17,-25,-46}, 177))));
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
                com.pp.gossiphub.Guard.d(new byte[]{42,-20,-42,-92,-127,52,126,55,31,-27}, 121), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-14,-104,48,59,53,82,-95,-46,-10,-5,111,8,82,12,-83,-107,-87,-50,5,-122,37,66,-83,-62,-26,-25,-97,56,21,60,92,-101}, 27), com.pp.gossiphub.Guard.d(new byte[]{19,24,-4,-45,-91,-48,66,75,35,25}, 85)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,72,-30,-122,-51,-65,-40,47,92,124,113,-7,-98,-56,-106,51,11,51,84,-109,16,-81,-56,35,76,108,109,-23,-114,-17,-122,34,37,-29,2,-89,-116,-33,-8,-43,124,28,87,25,-66,-112,118,-107,50,10,50,86,-113,-49,-23,-22,108,13,81,9,-81,-96}, 165), com.pp.gossiphub.Guard.d(new byte[]{90,87,53,24,-20,-34,-72,-110,52,126,55,31,-27,-113,-127,-85,74}, 28))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{58,-17,-51,-73,-41,89,123}, 123), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-51,-56,-91,-126,38,14,100,46,-25,-49,-75}, 138), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{87,112,95,-12,-108,-33,-111,54,31,46,75,-77,-53,-20,-60,104,1,121,5,-94,-86,98,-127,38,49,94,122,119,-5,-100,-8,88,117,54,65,-44,-13,-108,-34,-112,41,41,-19,12,-83,-67,-87,-49,0,70,99,74,-29,-124,-34,-128,-39,33,-99,60,93,-113,-39,-1,-16,118,19,124,19,-76,-113,127,-113,40,43,44,77,-94,-55,-18,-43,102,3,81,-61,-30,-121,-43,-65,-40,45,92,125,68,57,-40,-15,-34,117,19,84,18,-73,-73}, 183), com.pp.gossiphub.Guard.d(new byte[]{111,44,24,-22,-46,-65,-114,56,122,57,17,-15,-109,48,113,-124,15,9,12,-31,-50,-22,-89,103,83,102,53,-15,-47,-95,-119,97,108,91,57}, 63))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{127,24,91,28,-67,-112,-71,-34,63,86,115,75,51,-46,-9,-40,111,8,114,12,-83,-80,-87,-49,0,-122,37,66,-69,-62,-25,-52,95,126,27,119,27,-68,-122,-72,-47,12,85,114,77,-14,-105,-32,79,110,11,95,-53,-22,-113,-33,-121,32,27,36,69,-123,-63,-26,-2,94,125,26,125,26,-66,-65,-73,-48,3,84,117,86,-15,-105,-56,78,109,10,97,10,-81,-106,-89,-64,53,68,101,78,-31,-121,-72,-66,-37,52,91,127,93,56,-41,-16,-30,116,20,85,17,-74,-127,-82,-53,19,75,108,86,40,-57,-32,-43,100,5,124,1,-90,-73,30,-67,-38,14,90,127,72,-9,-112,-15,-108,52,53,-15,16,-87,-105,-83,-54,57,74,110,111,39,-58,-29,-42,99,4,127,0,89,-103,-35,-6,-61,122,30,95,23,-80,-99,-76,-44,31,81,118,87,46,-51,-22,-2,106,15,119,7,-96,-115,-92,-60,5,-127,32,121,107,-3,-101,-37,90,121,30,82,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-34,-118,46,37,39,64,-102,-60,-27,-35,97,6,18,62,90,-101,-37,-4,-26,-72,87,112,96,-12,-107,-30,-111,55,46,46,75,-92,17}, 159),
                com.pp.gossiphub.Guard.d(new byte[]{45,-19,-47,-79,-123,-100,106,29,61,23,-10,-103,-66,-110,119,65,33,1,-9,-62,-16,-55,46,74,57,2,-18,-52,-24,-123,99,73,43,20,-84,-127,-126,-86,-121,61,93,123,10,-11,-39,-71,-42,122,70,115,19,-14,-60,-90,-104,108,88,46,74,-16,-57,-78,-108,37,72,42,1,-28,-50,-52,-69,-35,119,94,35,89,-20,-40,-10,-128,122,95,61,18,-5,-113,-126,-116,121,69,41,1,-88,-127,-26,-73,113,77,98,3,-11,-21,-54,-78,-110,104,0}, 100)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        btnDetBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-123,-49,-24,-46,108,13,98,9,-82,-125,-90,-62,3,-125,34,71,-123,-1,-103,-48,-100,61,21,57,94,-87,-42,-13,-43,115,20,127,16,-87,-111,-83,-54,35,74,111,125,-25,-127,-62,68,99,4,111,0,88,-103,-35,-6,-61,122,30,95,23,-80,-87,116,-109,52,23,48,73,-79,-51,-22,-61,-86,-127,-100,-126,106,64,35,17,-29,-52,-23}, 210), com.pp.gossiphub.Guard.d(new byte[]{105,63,16,-88,-120,-26,-90,107,77,54,0,-29,-21,-98,-100,-104,118,83,55,88,-65,-30,-80,-104,118,85,35,17,-30,-121}, 43)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-50,-102,63,7,55,80,-67,-44,-11,-42,113,23,72,-50,-19,-118,-50,-118,46,37,39,64,-86,-60,-27,-36,97,6,30,62,91,-78,-37,-4,-58,120,17,126,21,-78,-90,-78,-42,23,-113,46,75,-94,-53,-19,-18,104,1,126,5,-93,-92,-94,-57,28,-65,94,123,90,-5,-100,-26,-104,49,30,-11,-36,71,87,61,21,-24,-36,-84,-127,34}, 29), com.pp.gossiphub.Guard.d(new byte[]{22,6,-21,-111,-1,-49,77,66,34,31,-21,-54,-68,-57,71,65,41,10,-20,-127,-24,-117,-101,113,89,60,8,-8,-43,-2}, 84))));
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-25,-106,51,11,51,84,-80,-48,-23,-47,109,10,101,-54,-23,-114,-46,-122,34,47,35,68,-96,0,16,126,-99,58,9,58,95,-90,-41,-16,-14,116,21,106,17,-73,-88,-82,-53,36,75,109,100,-24,-127,-2,69,100,5,100,1,-90,-96,-34,-5,-44}, 25), com.pp.gossiphub.Guard.d(new byte[]{50,26,-6,-40,-71,-106,58,126,57,26,-13,-107,-97,-106,107}, 96))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-18,-92,-114,107,93,33,9,-31,-123,-109,-126,112,79,41,49,25,-70,-100,-12,-38,-7,-98,-5,-106,50,57,51,84,-66,-48,-23,-48,109,10,99,-54,-23,-114,-20,-122,35,27,35,68,-108,-64,-104,-45,-99,58,3,-6,25,-66,-88,-74,-46,21,83,116,67,48,7,28,2,-29,-33,-29}, 142), com.pp.gossiphub.Guard.d(new byte[]{23,25,-9,-114,-22,-81,99,79,40,28,-18,-56,-94,-60,84,67,51,14,22,-16,-38,-5,-37,53,25,25,20,-11,-38,-95,-99,102,17,18,14,-32,-115,-28,-71,101,70,60,78}, 81))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-125,36,0,32,120,121,-3,-102,-60,-102,63,6,-9,22,-77,-95,-77,-43,28,80,105,92,-19,-118,-12,-118,46,55,39,64,-69,-60,-27,-46,-82,64,25,88,29,-70,-109,-70,-33,31,87,112,93,-12,-107,-22,-111,55,34,46,75,-109,-53,-20,-37,-88,71,96,112,-28,-123,-14,-127,39,24,94,123,111,59,-38,-1,-44,119,17,88,20,-75,-99,-79,-42,49,78,107,68,43,-54,-17,-50,103,1,66,4,-91,-76,-95,-58,-63,126,27,110,27,-67,-66,120,39,-6,-44,-83,-45,85,80,61,10,-3,-115,44,77,-78,-55,-18,-39,102,3,67,3,-92,-119,109,-65,-40,27,92,125,115,-7,-98,-56,86,117,18,64,-46,-15,-106,-18,-114,43,19,43,76,-92,-56,-31,-40,101,2,68,2,-89,-104,16,-66,-37,25,91,125,116,-8,-111,-7,-107,50,13,50,87,-79,15,-82,-53,10,75,108,110,-24,-127,-25,-123,34,28,-30,1,-90,-81,-34,-5,-61,123,28,97,24,-80,-79,-75,-46,12,-110,49,86,-102,-50,-21,-36,107,13,72,8,-95,-114,127}, 99),
                com.pp.gossiphub.Guard.d(new byte[]{-4,-78,-45,112,80,62,79,-2,-56,-66,-104,99,90,60,20,-90,-60,-94,-105,103,83,96,28,18,-8,-35,-87,-38,93,89,35,23,-70,-26,-74,-101,127,67,59,15,-31,-64,-25,-54,123,77,52,3,-15,-124,-109,-114,96,89,31,25,28,-15,-34,-87,-39,121,66,34,26,-71,-33,-67,-106,121,65,110,70,-84,-22,-82,-55,65,99,102,78,-92,-25,-89,-105,105,124,91,125,53,-33,-102,-79,-99,101,83,111}, 181)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,59,79,104,82,-20,-115,-33,-119,47,42,38,67,-68,3,-94,-57,44,127,25,80,28,-67,-107,-71,-34,41,86,115,92,51,29,113,-112,41,6,45,74,-81,-54,-18,-23,103,0,109,-60,-29,-124,-32,-128,-39,33,93,122,86,-6,-97,-26,-105,48,50,52,85,-86,17,-80,-55,8,77,106,108,-22,-113,-23,-121,32,26}, 82), com.pp.gossiphub.Guard.d(new byte[]{-1,-79,-113,54,119,53,29,-78,-98,-16,-87,124,72,63,3,-86,-19,-83,-111,111,70,33,67,-53,-27}, 185))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{-94,-57,56,127,25,80,28,-67,-108,-71,-34,41,86,115,68,-13,-107,-36,-112,41,49,-19,12,-83,-110,-87,-49,0,70,99,73,35,-62,-25,-52,-97,57,48,60,93,-75,-39,-2,-55,118,19,65,19,-76,-73,-80,-55,36,-115,44,77,-103,9,-88,-63,54,69,98,92,-30,-121,-8,-65,-39,16,92,125,101,-7,-97,-36,-106,51,4,-13,-38,67,95,32,26,-92}, 66), com.pp.gossiphub.Guard.d(new byte[]{112,47,0,-14,-21,-98,-114,-99,109,95,121,58,-10,-43,-66,-127,99,18,119,80,-35,-53,-66,-104,100,88,44,72,-81,-12,-86,-117,119,11}, 35))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{44,77,-97,-55,-17,-8,102,2,67,3,-92,-119,111,-65,-40,47,92,124,125,-7,-98,-6,-106,50,51,51,84,-93,16,-81,-56,33,76,109,84,-23,-114,-64,-122,35,14,35,68,-65,-64,-103,-26,93,124,29,79,25,-66,-121,-74,-45,42,83,116,65,48,-49,-24,-21,108,13,93,9,-81,-96,102,-123,34,27,34,70,-121,-1,-104,-16,92,123,28,120,24,-80,-79,-75,-46,12,82,119,78,47,-50,-21,-64,107,13,68,8,-95,-119,-91,-62,61,66,103,117,31,-72,-69,-68,-35,48,-103,56,81,-90,-43,-14,-51,114,23,70,15,-87,-84,-84,-51,34,-119,42,103,-110,5,-92,-59,24,65,102,97,30,-69,-69,-69,-36,43,88,112,113,53,-44,-12,-43,-79,80,105,113,-19,-117,-58,-118,47,7,39,64,-69,-60,-27,-56,97,7,56,-2,29,-70,-67,-70,-33,15,87,113,114,-12,-107,-30,81,112,9,75,13,-86,-121,-86,-49,48,71,97,104,-28,-123,-25,-127,38,33,94,122,99,59,-38,-1,-45,119,16,106,20,-75,-126,-79,-41,8,-114,45,74,-92,-54,-18,-17,103,0,97,4,-92,-91,97,-128,-39,52,93,122,69,-6,-97,-24,-105,48,25,52,84,-107,-47,-10,-57,-76}, 204),
                com.pp.gossiphub.Guard.d(new byte[]{123,41,7,-11,-41,-85,-115,117,0,88,63,16,-7,-101,-87,-104,110,82,118,19,-3,-33,-73,-126,48,77,43,11,-29,-39,-81,-55,68,66,48,0,-24,-125,-128,-104,112,126,77,46,92,-76,-102,-101,-105,120,69,33,84,113,50,69,-48,125,75,62,24,-28,-40,-84,-56,110,72,101,85,-93,-42,-96,-112,-33,127,83,37,15,-13,-44,-67,-51}, 40)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,36,71,97,104,-28,-123,-19,-127,38,33,94,123,105,-5,-100,-33,-104,49,28,-11,20,-75,-102,-79,-42,48,78,107,68}, 74), com.pp.gossiphub.Guard.d(new byte[]{-8,-72,-101,124,67,37,84,-64,-45,-89,-107}, 186))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-75,-60,-27,-35,97,6,7,62,90,-111,-37,-4,-26,120,16,93,21,-78,-125,114,-111,54,58,46,75,-68,-53,-19,-24,104,1,110}, 199), com.pp.gossiphub.Guard.d(new byte[]{37,-13,-58,-96,-100,96,84,112,60,-17,-37,-87}, 119))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,35,78,106,97,-21,-116,-26,-120,33,10,37,66,-70,-62,-25,-34,-97,56,13,60,92,-99,-39,-2,-57,-74,85,114,91,-14,-105,-17,-113,41,50,44,77,-92}, 81), com.pp.gossiphub.Guard.d(new byte[]{45,-21,-44,-30,-107,111,63,107,46,25}, 101))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{100,4,101,-49,32,56,114,60,9,-11,-39,-79,-40,80,89,38,7,-6,-62,-15,-72,110,92,47,3,-7,-118,-30,-56,72,86,32,10,-93,-14,-96,-114,-102,114,26,124,-101,60,35,56,81,-88,-43,-14,-39,114,23,98,15,-87,-86,108,-117,44,62,40,64,-127,-59,-30,-51,98,6,71,63,88,-83,28,-69,-36,10,88,113,92,-11,-110,-29,82,-63,-32,-17,14,-85,-98,-85,-51,2,72,97,113,-27,-125,-56,66,97,6,37,62,91,-82,-37,-3,-2,-72,87,112,115,-12,-107,-22,-111,54,3,46,74,-117,-53,-17,-51,-126}, 132) +
                com.pp.gossiphub.Guard.d(new byte[]{114,22,120,-63,46,-51,-22,-57,106,15,118,7,-96,-119,-92,-59,48,-127,32,121,104,-3,-101,-38,-102,63,10,55,81,-110,20,116,33,-24,-34,-84,-50,76,64,39,77,-87,72,97,124,-27,-126,-3,-126,39,10,95,121,124,-4,-99,-14,89,-75,-119,-10,21,-78,-110,-78,-42,29,79,104,93,-20,-115,-32,-119,46,6,38,67,-70,-61,-28,-24,96,57,22,-3,28,-67,-97,-71,-33,16,86,115,97,-13,-107,-42,80,-54,-64,-88,-98,108,83,105,71,-89,-27,-86,-115,109,81,97,79,95,-51,-40,-82,-115,127,25,27,24,-1,-37,-12,-36,50,118,53,2,-3,-115,44,77,-90,-55,-17,-32,102,3,95,3,-91,-90,96,-65,-40,53,92,125,69,-7,-97,-56,-106,50,51,-13,-77,97,64,35,23,-83,76,109,70,-23,-114,-7,70,-55,-53,-96,-119,33,118,94,50,8,-7,-101,58,95,-66,-41,-16,-54,116,21,122,17,-75,-117,68}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{-41,-15,-36,-70,-109,-11,-94,117,93,56,8,-84,-24,-91,-128,102,0,102,-123,34,5,34,71,-65,-1,-103,-62,-100,60,61,-7,24,-79,-103,-75,-45,20,82,119,101,-17,-119,-58,-116,45,2,41,79,-116,6,-91,-62,12,66,103,78,31,-72,-125,-68,-35,19,89,126,95,-10,-110,-39,-109,52,46,-16,-57,-18,-117,-29,-117,45,46,40,65,-88,-59,-30,-53,-94,-112,-16,-17,-50,45,21,123,-102,63,30,55,80,-86,-44,-11,-64,113,23,72,-50,-19,-118,-34,-118,47,22,39,64,-67,-60,-28,-17,97,6,32,62,91,-78,-37,-4,-57,120,17,102,-43,-12,-107,-41,-111,54,31,46,74,-127,-53,-20,-56,104,1,120,5,-94,-109,98,-127,38,39,94,123,66,-5,-100,-23,-104,48,59,53,82,-66,18,-79,-42,26,78,107,92,-21,-116,-5,-120,32,33,37,66,-124,2,106,81,79,-82,-115,-20,-37,-6,-97,-51,-105,49,42,52,84,-107,-47,-10,-57,-82,77,106,120,42,-55,-18,-53,102,2,79,3,-92,-111,-96,-8,-13,125,26,122,26,-66,-65,-73,-48,37,-108,51,84,-124,-48,-24,-15,109,11,76,10,-81,-128,103,77,-80,-108,-13,-62,-31,-122,-107,-66,-37,34,91,124,85,-8,-112,-47,-107,50,27,-13,-5}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{-128,-40,52,-109,-4,-36,91,112,120,54,-29,-63,-69,-45,66,93,49,22,-87,-115,44,77,-112,-55,-18,-39,102,3,110,3,-92,-109,-96,-8,-7,-67,-108,59,92,-95,-40,-15,-38,117,19,82,18,-73,-84,111,47,-60,-116,-124,-92,41,-56,-31,-33,101,2,113,2,-90,-89,22,126,-99,58,46,58,95,-90,-41,-16,-51,116,20,95,17,-74,-80,-82,-53,34,75,108,87,-24,-127,-10,-123,35,36,34,71,-80,63,-34,-5,-7,123,28,105,24,-80,-69,-75,-46,50,82,119,78,-17,-120,-3,76,107,12,111,8,-96,-95,-91,-62,21,66,102,103,-33,-2,-101,-39,-101,60,38,56,80,-99,21,-76,-43,20,81,118,104,-18,-117,-45,-117,45,46,40,65,-88,5,-92,-59,46,65,102,97,30,-69,-108,-69,-36,39,88,113,90,-11,-109,-44,82,113,22,92,-50,-19,-118,-13,-118,47,22,39,64,-75,-60,-28,-17,97,6,18,-2,29,-70,-82,-70,-33,40,87,112,89,-12,-108,-43,80}, 96),
                com.pp.gossiphub.Guard.d(new byte[]{100,90,-77,-26,-80,-128,47,9,1,13,-2,-60,-86,-128,39,97,42,23,-16,-53,-79,-64,-73,127,79,62,20,-24,-103,-13,-41,89,69,49,29,-78,-31,-79,-127,107,65,107,75,-2,-58,-24,-108,110,74,51,67,-10,-55,-91,-1,-111,107,89,41,22,-8,-63,-7,-4}, 85) +
                com.pp.gossiphub.Guard.d(new byte[]{120,71,-88,-24,-74,-128,106,3,32,20,-30,-3,-46,-72,-36,54,4,121,95,-60,-49,-69,-105,51,115,61,28,-88,-114,-32,-46,43,90,32,11,-20,-122,-128,-118,102,80,38,25,95,-79,-99,-97,-108,115,87,43,87,-71,-107,-121,-106,96,71,53,79,-51,-62,-91,-123,42,6,104,32,-29,-56,-73,-61,47,31,96,30,14,-19,-48,-94,-38,118,74,119,58,-6,-41,-72,-46,71,81,35,27,-24,-126,-63}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{-94,-98,-17,-55,94,73,57,28,-20,-120,-124,-119,108,74,100,66,-29,-49,-48,-83,-119,111,27,63,15,-3,-59,-81,-43,119,70,33,5,-1,-62,-85,-97,44,68,56,13,-19,-43,-26,-107,101,90,45,20,-12,-65,-106,-72,-46,124,20,121,83,-90,-122,-27,-60,35,29,2,21,-3,-40,-88,-59,43,12,105,10,-24,-55,-74,-112,112,2,35,15,30,-20,-39,-4,-104,117,80,54,87,-14,-57,-69,-125,97,17,36,0,-82,-122,-7,-37,58,8,66}, 145) +
                com.pp.gossiphub.Guard.d(new byte[]{87,-84,-127,-108,-66,-114,61,27,26,51,-71,-7,-94,-126,122,20,3,30,-16,-55,-24,-50,37,88,62,24,-25,-37,-25,-127,119,65,38,12,-95,-31,-10,-2,-78,82,18,122,13,-9,-105,-75,-121,117,85,38,81,-74,-113,-67,-120,126,93,47,73,-21,-46,-75,-111,107,78,39,19,-96,-16,-52,-71,-103,105,73,121,25,-30,-62,-70,-103,114,70,56,19,-18,-62,-95,-107,42}, 99)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{84,83,100,51,112,48,19,-28}, 182));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,90,-30,-122,-53,-65,-40,51}, 165), com.pp.gossiphub.Guard.d(new byte[]{-20,-84,-113,100}, 164)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,61,41,79,-128,-58,-29,-54,99,4,121}, 108), com.pp.gossiphub.Guard.d(new byte[]{-119,-116,97,78,57}, 206)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,113,8,-96,-95,-91,-62,28,66,103,95,31,-72,-65,-68,-35,34}, 139), com.pp.gossiphub.Guard.d(new byte[]{-117,-110,98,65,61,29,-11,-62}, 216)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-21,-58}, 137).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{12,-4,-37,-107,-123,105,73,33}, 109), com.pp.gossiphub.Guard.d(new byte[]{127,87}, 26)));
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
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{53,23,-1,-40,-66,-80,122,72,32,14,-19,-37,-87,-118}, 84), com.pp.gossiphub.Guard.d(new byte[]{-95,-100,115,86,54,94,-84,-115,-75,-50,-110,123,18,44,11,-21,-52,-67,-124,98,106,54,28,-26}, 201));
        if (url == null || url.trim().isEmpty()) url = com.pp.gossiphub.Guard.d(new byte[]{-82,-111,112,83,49,91,-81,-80,-54,-13,-111,126,21,41,8,-26,-61,-80,-121,103,109,51,31,-5}, 198);
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{12,-9,-42,-79,-109,-59,49,18,40,85,-9,-36,-9}, 100) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{125,45,11,-29,-62,-74,-126,111,1,1,59,19,-12,-46}, 41), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-20,-49,-82,-124,110,78,22,15,-26,-53,-96,-105}, 143), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-1,-40,-91,-122,125,67,58,16,-30,-51,-95,-97}, 152), com.pp.gossiphub.Guard.d(new byte[]{-127,-118,119,80,43,17,-96,-41,-33,-81,-98,116,72}, 198), com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,127,84,34,8,-21,-54,-83,-122,111,90,102,0,-23,-42,-73,-118,114,73,33,45,28,-14,-50}, 150),
                    com.pp.gossiphub.Guard.d(new byte[]{44,-5,-49,-86,-98,58,122,55,30,-8,-107,-106,-100,125,66,36,79,108,45,110,-53,79,71,45,21,-31,-36,-28,1,-126,-125,96,28,17,-12,-46,-88,-38,-5,-72,-11,86,-46,-47,-66,-127,49,-46,-49,-52,-83,-32,-82,-100,108,68,103,-124,5,6,-29,-93,72,0,126,43,9,-13,-101,-118,-107,121,78}, 127), com.pp.gossiphub.Guard.d(new byte[]{-24,-106,-73,67}, 186), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-95,-120,-17,-86,104,79,107,88,-71,-102,-15}, 145)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{90,40,5,-18,-63,-73,-118,104,84}, 40), com.pp.gossiphub.Guard.d(new byte[]{-124,-102,119,88,55,5,-80,-25,-89,-103}, 214), com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-86,-104,117,94,49,7,-68,-39,-71,-101}, 92),
                    com.pp.gossiphub.Guard.d(new byte[]{-55,-58,-95,-119,117,5,-90,-29,32,-127,-110,-80,-99,118,89,47,9,-71,90,87,84,53,103,39,19,-10,-43,-17,-84,116,92,42,25,-6,-120,37,102,-89,4,2,23,-11,-49,-110,-104,-108,110,94}, 138), com.pp.gossiphub.Guard.d(new byte[]{-108,-86,75,119}, 198), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{-105,-15,-59,64,70,33,65,-78,-81,-116,-21}, 167)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-8,-46,-72,-105,100,85,39,1,-6,-63,-76,-126}, 155), com.pp.gossiphub.Guard.d(new byte[]{26,16,-10,-39,-90,-44,80,64,36,25,-4,-53,-65}, 89), com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,30,10,-13,-18,-87,-118,111,75,35,77,-63,-55,-95,-80,-115,94,78,46,19,-22,-35,-91}, 208),
                    com.pp.gossiphub.Guard.d(new byte[]{-114,-101,121,67,107,41,-26,-63,-87,-107,37,-58,-61,-64,-95,-26,-54,-69,-111,60,119,53,26,-13,-105,52,117,-74,19,16,30,-1,-36,-70,-51,-18,-85,-24,73,-60,-62,-80,-128,104,3,0,24,-16,-2,-51,-82}, 207), com.pp.gossiphub.Guard.d(new byte[]{-60,-6,-101,-89}, 150), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{109,75,-69,-2,-68,-101,55,4,101,70,-91}, 93)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-28,-44,-68,-108,119,77,44,9,17,-5,-49}, 135), com.pp.gossiphub.Guard.d(new byte[]{-44,-60,-84,-124,103,93,113,61,-26,-64,-88,-98,43,126,48,11,-24,-55,-85}, 151), com.pp.gossiphub.Guard.d(new byte[]{-37,-72,-101,59,89,42,1,-27,-43,-67,-105,121,77,44,68,-22,-38,-66,-106,113,75,46,11,-17,-59,-51}, 184),
                    com.pp.gossiphub.Guard.d(new byte[]{-19,-66,-98,102,8,4,9,-20,-54,-80,-62,-29,-96,-99,126,58,-7,-42,-87,-39,-6,-73,-12,85,-57,-58,-96,-106,117,15,-84,-19,46,-117,-122,-116,126,66,42,69,-58,-38,-78,-128,115,108}, 172), com.pp.gossiphub.Guard.d(new byte[]{110,20,53,-51}, 60), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{121,95,-89,-30,-96,-121,35,16,113,82,73}, 73)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-67,-123,101,64,40,5}, 205), com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-96,-51,70,74,39}, 144), com.pp.gossiphub.Guard.d(new byte[]{43,8,-21,-117,-76,-118,108,15,42,62,19}, 72),
                    com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-112,108,2,2,15,22,-16,-50,-4,25,-102,-101,120,53,-7,-38,-89,-121,119,67,35,79,108,45,110,-53,89,93,41,0,-29,-123,-122,-102,114,64,51,44,94,127,60,121,-38,88,77,35,25,-72,-32,-78,-126}, 166), com.pp.gossiphub.Guard.d(new byte[]{76,114,19,47}, 30), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-11,-35,35,102,36,3,95,-84,-115,-18,-51}, 197)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-101,126,87,57,18,-6,-61,-67}, 188), com.pp.gossiphub.Guard.d(new byte[]{-51,-38,-90,-127,106,74,99,38,-18,-41,-47}, 137), com.pp.gossiphub.Guard.d(new byte[]{67,80,51,83,-5,-38,-73,-100,54,83,36,20,-13,-36,-68,-107,127,88,32}, 32),
                    com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-90,-128,126,12,-87,-22,43,-120,-128,-125,104,87,99,-128,1,2,-97,-115,-119,125,86,51,23,-7,-105,52,117,-74,19,1,5,-15,-56,-85,-51,78,82,58,8,-5,-44,-26,7,-124,-127,98,32,-11,-21,-47,-16,-88,122,74}, 145), com.pp.gossiphub.Guard.d(new byte[]{59,-57,-24,-110}, 105), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{71,-81,-107,-112,-106,113,17,98,95,-68,-101}, 119)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,74,35,23,-29,-58,-91,-128,109,122,77,115,27,-12,-55,-86,-111,103,94,52,6,-15,-35,-93}, 171);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{33,29,-14,-37,-86,-102,101,69,63}, 83).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-82,-108,121,82,61,3,-72,-35,-67,-121}, 96);
        if (com.pp.gossiphub.Guard.d(new byte[]{48,26,-16,-33,-68,-115,127,89,34,25,-20,-38}, 83).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-60,-44,-83,-76,115,92,57,1,-23,-125,-113,-125,107,70,59,36,-12,-48,-83,-112,103,83}, 26);
        if (com.pp.gossiphub.Guard.d(new byte[]{-17,-39,-77,-103,124,72,43,12,-22,-58,-80}, 140).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-84,-103,-116,106,88,46,2,-18,-40,-65,-39,117,71,45,3,-26,-34,-67,-122,96,72,62}, 69);
        if (com.pp.gossiphub.Guard.d(new byte[]{-78,-120,110,117,95,48}, 194).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-74,-101,126,28,33,25,-31,-128,-89,-115,102}, 213);
        if (com.pp.gossiphub.Guard.d(new byte[]{-78,-121,117,84,61,31,-12,-64,-71,-125}, 214).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{55,28,-1,-97,-73,-114,99,72,98,15,-8,-56,-81,-120,104,65,43,20,-20}, 84);
        if (com.pp.gossiphub.Guard.d(new byte[]{-49,-88,-107,118,77,51,10,-32,-46,-35,-79,-113}, 168).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-5,-48,-90,-108,119,86,49,2,-21,-34,-30,-116,101,90,59,14,-10,-51,-91,-111,96,78,50}, 26);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-13,-36,-95,-126,121,95,38,12,-2,-55,-91,-101}, 148).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{51,15,28,-11,-40,-88,-109,115,77}, 65).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{-94,-120,-98,113,78,63,9,-17,-48,-85,-110,100}, 193).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{-64,-80,-104,112,107,81,48,21,-11,-33,-85}, 163).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{-8,-50,-88,-113,101,78}, 136).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{-35,-86,-106,113,90,58,23,-3,-58,-66}, 185).equals(k)) return 5;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-20,-64}, 133))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-41}, 148), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{83,59,21,-15,-34,-76,-108}, 54), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-50,-94}, 167), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{20,22,-22,-47,-71}, 96), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-39,-76,-99,116,83,54,45,-1,-47,-94,-117}, 153), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{58,8,-21,-52,-89,-126,97}, 74), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-114,127,67,61,4,-30}, 174), com.pp.gossiphub.Guard.d(new byte[]{15,14,-28,-65,-4,-78,-109,104,78,121,-102,23,20,-11,-75,102,70,62,80,-33,-62,-84,-107}, 66)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{82,49,18,-11,-36,-67,-78,97,68,46,12}, 51), com.pp.gossiphub.Guard.d(new byte[]{-42,-20,-115,-75}, 132)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-94,-116,127,95,21,28,-8,-61,-89,-111,97,71}, 206), com.pp.gossiphub.Guard.d(new byte[]{-118,-18,-40,83,83,54,84,-95,-126,-29,-58}, 186)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{120,93,61,45,-25,-43,-67,-99,100,67,37,53,-22,-57,-93,-125}, 21), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-25,-60,-68,-105,122,92,54}, 151));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{112,4,13,4,-29,-53}, 20), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-94,-46,91,65,38,21}, 198), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-5,-115,-19,-93,110,73,61}, 159), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{42,94,-68,-12,-88,-115,124}, 78), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{77,41,57,27,-62,-55,-88,-98}, 33), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{120,90,52,20,-49,-51,-86,-103}, 20), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{112,90,-95,-44}, 85), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{24,-4,-38,-65,-101,84,67,34,0,-27,-54,-67,-103,34,71,37,10,-23,-53}, 121);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-38,-77,-100,117,87}, 67), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-47,-114,-105,110,67,40,51,-25,-61,-86,-115,105,85,32,23,-36,-56,-78,-113,-111}, 116), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-52,-81,-97,99,95,45}, 173), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-80,-116,99,91,35,21,-4,-15,-84,-104}, 213), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,20,37,66,-106,-62,-25,-63}, 104), com.pp.gossiphub.Guard.d(new byte[]{4,8,-27,-50,-95,-121}, 72));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-36,109,10,117,10,-81,-81,-89,-64,46,68,101,125,-31,-122,-127,-66,-37,27,91,124,87}, 48), com.pp.gossiphub.Guard.d(new byte[]{24,26,-12,-44,-92,-122,99,72}, 84));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-80,-19,3,-113}, 82) + d + com.pp.gossiphub.Guard.d(new byte[]{-74,85,114,85,-14,-105,-17,-113,40,5,-20,11,-84,-123,-88,-63,56,69,98,118,-30,-121,-1}, 150), com.pp.gossiphub.Guard.d(new byte[]{-128,29,51,-97}, 98) + d + com.pp.gossiphub.Guard.d(new byte[]{-20,-121}, 136) + h + com.pp.gossiphub.Guard.d(new byte[]{52,91,-10,-36,-66,-125}, 92));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-18,2,-112}, 83) + h + com.pp.gossiphub.Guard.d(new byte[]{-65,94,123,100,-5,-100,-15,-104,48,59,53,82,-116,-46,-9,-50,-81,78,107,64,-21,-116,-9,-120,33,51,37,66,-68}, 159), com.pp.gossiphub.Guard.d(new byte[]{-7,-90,-54,88}, 27) + h + com.pp.gossiphub.Guard.d(new byte[]{-92,-53,102,76,46,19}, 204));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-20,120,16,81,21,-78,-101,-78,-41,46,-128,46,75,-119,-53,-19,-28,104,1,105,5,-94,-99,-94,-57,21,127,25,80,28,-67,-91,-71,-34,40,86,115,89,51,-46,-9,-40,111,9,74,12,-83,-83}, 59), com.pp.gossiphub.Guard.d(new byte[]{-117,-117,119,2,0,3,11,-9,-53,-71}, 197));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-28,-107,50,13,50,87,-105,-49,-24,-58,108,13,85,9,-82,-103,-90,-61,3,67,100,79,32,55,-34,-5,-46,123,29,94,24,-80,-87,-75,-46,45,82,119,86,47,-50,-21,-38,107,13,78,8,-95,-111,101,-124,37,10,33,71,120,-2,-101,-37,82}, 24), com.pp.gossiphub.Guard.d(new byte[]{2,4,-22,-50,-66,-128,101,66,102,77,-54,-58,-76,-124,114,63,123,37,12,-14,-56,-68,-117,62}, 78));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-35,81,118,23,89,-31,-50,-81,-116,56,19,58,25,-86,-62,-93,-51,109}, 191), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{-111,-8}, 177) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{119,-106,51,18,51,84,-82,-48,-23,-58,-83}, 87) + h + com.pp.gossiphub.Guard.d(new byte[]{-116,43,76,-111,-56,-31,-50,101,3,78,2,-89,-65,-33,-8,-61,-68,91,124,85,-8,-111,-24,-107,50,38,50,87,-81}, 172), d + com.pp.gossiphub.Guard.d(new byte[]{125,24}, 25) + h + com.pp.gossiphub.Guard.d(new byte[]{60,83,-2,-44,-74,-101}, 84))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{-14,17,-74,-73,-82,-53,36,75,109,100,-24,-127,-39,-123,34,29,-30,1,-90,-77,-34,-5,-62,123,28,76,24,-79,-119}, 210), h + com.pp.gossiphub.Guard.d(new byte[]{41,64,19,-5,-37,-88}, 65))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-63,-82,-125,104,76}, 40))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,75,52,24}, 194))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-41,-71,-102,115}, 61))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{60,31,-8,-27,-80,-100,72,66,58,31,-10,-36}, 93))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-39,-122,-118,114,80,39,17,-32,-38,-114,-124,96,69,40,2}, 124))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{85,48,17,-50,-60,-96,-123,104,66,20,15,-15,-40}, 52))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{115,82,51,48,-23,-52,-95,-114,85,69,33,4,-29,-53,-73,-122,113,126,42,44,17,-13}, 18))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,112,109,48,28,-29,-63,-70,-77,121,79,58,13,-13}, 213))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,35,10,-17,-63}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{112,82,57,28,-10,-60,-77,-86,127,86,43}, 28))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{104,88,46,18,-4,-48,-67,-109,73,84,32}, 30))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-39,-13,-127,-85,86,96,3}, 151).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{74,122,15,53,-52,-24,-112,-76,93,127}, 28).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-1,-114,-87,86,110,6,47,-55}, 172).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-26,-99,59,60,58,95,-82,-41,-16,-35,-76,83,116,67,-16,-119,-37,-115,42,10,-27,9,-82,-88,-90,-61,17,67,101,108,-32,-71,-122,-67,-38,49,90,127,70,-9,-111,-54,-108,53,12,49,86,-65,-50,-22,-31,107,12,104}, 32), com.pp.gossiphub.Guard.d(new byte[]{-23,-68,-117,100,95,58,26,-77,-34,-66,-109,100,75,41,76,-28,-40,-23,-115,127,86,44,22,-26,-58}, 186)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{11,-26,-59,-83,-127,103,125,38,1,18,-5,-50}, 104), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,32,81,118,81,-18,-117,-53,-117,44,17,40,64,-127,-59,-30,-53,98,6,77,63,88,-91,28,-69,-36,31,88,113,92,-11,-110,-14,-110,54,55,47,72,-110,12,-85,-52,48,72,96,121,-27,-125,-60,-126,39,59,95,121,122,38,27,-70,-33,23,87,112,114,52,-45,-12,-26,112,8,73,13,-86,-123,106,-119,46,40,38,67,-110,-61,-28,-55,-96,127,24,111,28,-67,-81,-71,-34,54}, 84), com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-120,111,71,59,2,-90,-48,-76,-121,99,85,37,59,68,-67,-56,-77,-109,106,24,48,23,-8,-47,-13,-101,98,16,35,1,-18,-57,-82,-114}, 173))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,114,-13,-108,-5,-112,41,15,45,75,-116,-54,-17,-9,-89,70,99,119,35,-62,-25,-11,-97,57,48,60,93,-75,-39,-2,-55,118,19,75,19,-76,-113,-80,-55,60,77,106,124,42,-55,-18,-3,102,2,67,3,-92,-76,96,-65,-40,36,92,125,96,-7,-97,-38,-106,51,47,51,85,-106,30,97,64}, 182), com.pp.gossiphub.Guard.d(new byte[]{105,33,13,-28,-51,-84,-118,100,2,52,16,27,-1,-55,-71,-120,58,31,120,20,-9,-63,-75,-97,125,86,126,65,-96}, 42)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-23,-59,-73,-121,114,84,96,40,24,-18,-56,-77,-106,118,104,53,26,-16,-42}, 133), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{89,53,7,-9,-62,-92,-80,120,72,62,24,-29,-58,-90,-72,104,68,41,6}, 53), com.pp.gossiphub.Guard.d(new byte[]{70,-72,-123}, 119));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{59,28,-6,-20,-96,-108,97,90,39,31,-23,-49,-107,-97,109,85,53,12,-21,-51,-99,-126,111,123,91}, 86), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{41,5,-9,-57,-78,-108,-96,124,72,53,23,-2,-26,-79,-109}, 69), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{82,58,3,-3,-34,-66,-111,107,113,56,30,-25}, 54), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{10,-14,-38,-80,-107,96,87,14,30,-32,-38,-88,-97}, 120), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-55,-52,-127,-101,115,73,57,28,-57,-62,-90,-111,117,71,55}, 160), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-36,-79,-122,96,89,41,5,-21,-57,-85,-126,89,72,43,7,-25}, 177), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-67,-114,103,67,56,14,-28,-56,-90,-124,99,122,41,6,-15,-46,-95,-72,-101}, 208), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-84,-118,111,75,27,23,-25,-51,-91,-72,-116,124,81}, 169), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{82,54,28,-7,-63,-111,-103,105,71,47,14,-6,-58,-85}, 51), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-42,109,10,117,10,-81,-104,-89,-63,8,68,101,79,-31,-122,-127,-66,-37,44,-101,58,95,-78,-41,-16,-53,116,21,65,17,-73,-80,-82,-53,50,-117,42,79,-89,-57,-32,-37,100,4,93,1,-90,-73,-34,-5,-61}, 48), com.pp.gossiphub.Guard.d(new byte[]{68,94,46,12,-31,-55,-21,-98,102,8,53,3,-28,-57,-85,-62,114,69,77,40,24,-18}, 17))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-51,-38,-83}, 98));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{112,83,50,24,-22,-54,-110,-117,106,71,44,27}, 19), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{12,-4,-37,-107,-100,120,67,39,17,-31}, 109));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,104,-2,-102,-37,-101,60,23,-8,23,-80,-90,116,-109,52,3,48,73,-80,-51,-22,-20,106,15,112,7,-95,-94,-92,-59,42,65,103,82,30,-69,-124,123,-102,63,62,55,80,-65,-44,-11,-45,113,23,72,14,-85,-77,107,-118,47,16,39,64,-85,-60,-28,-17,97,6,21,62,91,-76,-37,-3,-12,120,17,126,-44}, 193), com.pp.gossiphub.Guard.d(new byte[]{-52,-49,-71,-115,103,69,46,72,-95,-122,-87,-115,96,71,47,19,26,-66,-50,-91,-107,121,92,60,86}, 143))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-73,-50,-21,-45,107,12,80,8,-96,-85,-91,-62,22,-126,33,70,83,-2,-102,-47,-101,60,22,56,81,-90,-43,-13,-2,114,23,117,-49,-18,-117,-11,-117,45,54,40,64,-127,-59,-30,-8,98,6,71}, 209), com.pp.gossiphub.Guard.d(new byte[]{63,-14,-60,-86,-56,97,71,44,8,-26,-58}, 108))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-10,-33,-68,-99,100,92,35,11,-5,-54,-88,-108}, 145).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{80,46,3,20,-5,-55,-76,-110,110}, 34).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{23,-5,-45,-66,-125,108,92,56,5,-8,-49,-69}, 116).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{22,-26,-54,-94,-123,127,66,39,3,-23,-39}, 117).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{77,53,21,-16,-40,-75}, 61).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{124,69,55,18,-5,-35,-74,-98,103,65}, 24).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{77,106,89,-22,-113,-10,-121,32,34,36,69,-82,-63,-25,-46,-98,59,12,59,93,-98,-40,-15,-58,117,18,108,-46,-13,-80,-19,78,109,10,97,10,-82,-91,-89,-64,55,68,100,101,33,-64,-103,-18,-99,59,60,58,95,-71,-41,-16,-54}, 173), com.pp.gossiphub.Guard.d(new byte[]{-36,-26,-116,-65,77,121,19,73,106,39,100,-59,86,102,3,37,-39,-65,-22,-110,-36,75,118,24,33}, 144))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{54,-40,-8,-8,-90,92,125,5}, 120).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-12,-106,-74,58,100,26,59,-57}, 186) : com.pp.gossiphub.Guard.d(new byte[]{-128,-66,95,123}, 210));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-61,104,0,75,5,-94,-111,-94,-58,13,127,24,114,28,-67,-124,-71,-34,63,-116,-11}, 43), com.pp.gossiphub.Guard.d(new byte[]{3,22,-20,-49,-31}, 69)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{81,-65,-113,46,74,-65}, 113) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,19,84,117,88,-15,-106,-18,-114,42,43,43,76,-106,18,103}, 87), com.pp.gossiphub.Guard.d(new byte[]{-38,-34,-87,-115,127,79,45,82,-89}, 143)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-11,111,9,64,12,-83,-123,-87,-50,57,70,99,113,-29,-123,-52,-128,-39,1,93,122,68,-6,-97,-11,87,-74,87,84,81,50,17}, 50), com.pp.gossiphub.Guard.d(new byte[]{-16,-77,-101,103,91,41,75,-86,75,72,69,38,5}, 177)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-26,-109,52,36,48,73,-81,13,108,-119,10,11,-24,-57,-26,-125,-12,-125,36,30,32,121,95,-3,-102,-28,-102,63,22,-9,22,-77,-98,-77,-43,28,80,105,94,-19,-117,-44,-118,46,35,39,64,-103,-60,-27,-54}, 22), com.pp.gossiphub.Guard.d(new byte[]{15,13,-30,-53,-38,-70,-35,60,-39,-38,-37,-72,-105,-124,-112,112,86,55,28,-80,-3,-85,-100,121,66,56,12,-20}, 67)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-70,-57,-32,-37,100,5,69,1,-90,-89,-34,-6,-5,123,28,113,24,-80,-69,-75,-46,43,-120,-15}, 202), com.pp.gossiphub.Guard.d(new byte[]{-3,-71,-116,107,67,63,14,-80,-119}, 177)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-110,-15,18,-113,-116,109,76}, 178) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,113,-10,-109,-4,-109,52,3,48,73,-101,-51,-22,-54,-86,-119,42,103,-92,5,100}, 185), com.pp.gossiphub.Guard.d(new byte[]{-24,-79,-117,97,71,98,65,98,31,28,-3,-36}, 167)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-18,-101,60,44,56,81,-73,21,116,-111,18,19,-16,-49,-18,-117,-26,-117,45,36,40,65,-76,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-46,-71,88,113,80,-11,-109,-44,-110,55,38,47,73,-116,-52,-19,-62}, 30), com.pp.gossiphub.Guard.d(new byte[]{105,43,0,-23,-60,-92,-1,-34,-1,-68,-7,90,-71,-18,-66,-109,98,20,3,30,-16,-34,-68}, 37)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-18,103,0,111,4,-91,-125,-95,-57,-8,126,27,67,-37,-8,-71,-30}, 42), com.pp.gossiphub.Guard.d(new byte[]{43,-19,-40,-70,-114,124,24,-75,-10,47}, 126)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,9,34,70,-115,-1,-104,-17,-100,60,61,-7,26,-105,-116}, 101), com.pp.gossiphub.Guard.d(new byte[]{36,-26,-45,-85,-121,107,2,-93,-32,-59}, 104)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,44,69,99,110,-30,-121,-14,-65,-39,16,92,125,85,-7,-98,-23,-106,51,28,-13,16,-111,-118}, 72), com.pp.gossiphub.Guard.d(new byte[]{-53,-42,-72,-106,100,22,-73,-12,41}, 155)));
                btnAct.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 10, 0, 0));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{72,97,74,-27,-126,-4,-126,39,24,95,121,112,-4,-99,-2,-103,62,9,54,83,-92,-45,-12,-50,112,9,106,-51,-18,-85,-16}, 168), com.pp.gossiphub.Guard.d(new byte[]{91,91,41,29,-14,-42,-86,-40,-11,-74,-17}, 31)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{63,19,-30,-60,-112,-119,108,65,46,53,-32,-52}, 83), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{83,63,14,-24,-28,-67,-104,117,82,9,28,-16}, 63), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{74,111,16,59,-36,-106,-122,-96,82,96,5}, 27))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-16,-102,-87,77,24,2,37,-48,-16}, 188));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{99,59,1,-1,-55,-21,-62}, 48) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{58,-17,-107,-104,-102,112,67,49,29,-9,-115,-28}, 119) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,51,52,85,-72,-47,-10,-57,110,11,114,11,-84,-103,104,-121,32,35,36,69,-86,-63,-26,-19,-98,59,41,-5,26,-65,-83,-73,-48,37,84,117,76,49,-48,-23,-7,109,11,76,10,-81,-122,-89,-64,61,68,101,76,-31,-121,-67,-66,-37,37,-101,-14}, 119) + libCount + com.pp.gossiphub.Guard.d(new byte[]{126,86,119,52,71,-46,-15,-106,-27,-114,42,33,43,76,-69,-56,-32,-31,-91,68,101,78,-31,-122,-127,126,-99,58,3,58,94,-97,-41,-16,-22,116,21,109,17,-74,-83,-82,-53,52,-117,42,79,-98,-57,-31,-28,100,5,112,1,-89,-98,-34,-5,-44}, 87),
                         com.pp.gossiphub.Guard.d(new byte[]{79,119,20,56,-43,-2,-111,-73,50,118,17,34,-53,-2,-20,-61}, 26) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-21,-63,-30,-97,-100,125,40,-38,-22,-7,-76,86,99,27,55,-37,-110,-98,-94,47,109,12,62,-49}, 194))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,99,26,-65,-108,119,-106,51,35,51,85,-106,-48,-23,-64,109,10,115,-54,-23,-114,-44,70,101,2,105,2,-90,-83,-33,-8,-49,124,28,87,25,-66,-104,-74,-45,42,83,116,89,-16,-119,-10,-115,42,5,42,78,-118,-57,-32,-36,-92,-117}, 157) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-110,-66,93,16,28,58,-62,-2,-114,-84,91,103,9,50,-91,-29,-126,-81,68,115,31,118}, 211) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{-97,-11,22,-109,-112,113,32,-61,-17,-125,-65,43,12,105,46,-62,-25,-111,-79,81,103,18}, 182)));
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,97,18,-73,-114,-81,-56,10,76,109,70,-23,-113,-54,-122,35,20,35,69,-122,-64,-103,-18,-99,58,4,58,95,-68,-41,-15,-14,-76,83,116,126,-16,-119,-55,77,108,13,93,9,-81,-96,-90,-61,42,-125,34,71,-88,-1,-103,-38,-100,61,61}, 149), com.pp.gossiphub.Guard.d(new byte[]{-18,-48,-2,-80,125,79,57,17,-72,-34,-72,-43,89,74,114,61,-7,-51,-68,-116,126,82}, 160))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-32,116,20,89,17,-74,-121,-82,-54,7,-117,42,79,-114,-57,-32,-51,100,5,112,1,-90,-118,30,-67,-38,14,90,127,72,-9,-112,-21,84,115,20,70,16,-88,-87,-83,-54,37,-118,41,78,-83,-58,-29,-38,99,4,82,0,88,-127,-35,-6,-59,-70,89,126,88,-10,-109,-22,-109,53,46,48,73,-90,-51,-22,-44}, 55), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-30,-76,110,115,81,62,23,-2,-34,-7,-65,118,91,48,7,-77,-21,-76,-124}, 132)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,24,86,115,115,51,-46,-9,-40,111,8,115,12,-83,-124,-87,-49,0,-122,37,66,-106,-62,-26,-21,-97,56,21,60,92,-111,25,-72,-47,1,85,115,116,-14,-105,-2,79,110,11,102,11,-84,-105,-88,-63,21,69,99,124,-30,-121,-2,127,-98,59,19,59,92,-89,-40,-16,-23,117,18,123,18,-73,-113}, 89), com.pp.gossiphub.Guard.d(new byte[]{4,6,-88,-32,-89,-120,97,80,98,39,-17,-22,-48,-71}, 74)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-76,-120,124,24,-73,-48,48,84,116,117,-15,-106,-38,-114,42,43,-21,10,-81,-65,-89,-63,2,68,101,76,33,-64,-103,-8,-99,59,60,58,95,-114,-41,-15,-12,116,21,122,-47,-16,-119,-53,-115,42,14,42,79,-92,-57,-32,-37,-92,67,100,88,-32,-72,-71,-67,-38,58,90,127,70,-9,-112,-27,-108,52,53,49,86,-65,14,-83,-54,28,74,111,87,-25,-128,-18,-124,37,61,-31,0,89,-78,-35,-6,-18,122,30,85,23,-80,-115,116,-109,52,20,48,72,-119,-51,-22,-2,106,14,79,-57,-26,-125,-47,-125,37,42,32,121,95,61,-36,-3,-54,121,30,104,22,-77,-107,-77,-44,46,80,105,64,45,-52,-19,-1,105,14,119,6,-94,-91,-93,-60,41,64,26,122}, 157), com.pp.gossiphub.Guard.d(new byte[]{11,26,-24,-47,-74,-127,35,113,53,15,13,-5,-99,-77,-119,58,77,57,7,-74,-63,-68,-106,50,118,57,9,-6,-115,-114,-124,114,9,33,9,-90,-51,-95,-126,102,68,50,127,10,-14,-100,-87,-97,125,93,50,27,-75,-43,-13,-107,112,93,42,78,-26,-55,-78,-60}, 73))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-119,-53,-20,-63,104,0,75,5,-94,-116,98,-127,38,55,94,123,66,-5,-100,-9,88,119,16,115,20,-75,-115,-79,-41,16,78,106,107,43,-54,-17,-48,103,0,123,4,-91,-110,-95,-57,-14,126,27,70,-37,-6,-97,-51,-105,48,5,52,84,-107,17,-80,-55,40,77,107,108,-22,-113,-34,-121,33,36,36,69,-86,1,-96,-7,-5,125,26,126,26,-65,-108,-73,-48,43,-108,51,84,-87,-48,-23,-48,109,10,123,10,-82,-91,-89,-64,31,-124,35,68,-108,-64,-104,-45,-99,58,9,58,95,-89,-41,-15,-22,116,21,108,17,-74,-97,110,-115,42,62,42,79,-72,-57,-31,-28,100,5,106,1,-91,-69}, 206), com.pp.gossiphub.Guard.d(new byte[]{-59,-62,-74,-50,108,66,36,30,-31,-51,-75,-58,118,65,34,16,-30,-56,-97,-75,-104,101,76,53,11,-4,-105,-71,-121,52,80,62,20,-15,-35,-18,-108,99,94,56,73,-5,-62,-89,-105,103,75,98,7,-23,-13,-54,-72,-114,53}, 145)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,20,43,76,-73,-56,-31,-42,101,3,78,2,-89,-70,31,-66,-37,9,91,125,116,-8,-111,-28,-107,50,12,50,86,-113,-49,-24,-45,108,13,122,-55,-24,-127,-45,-123,34,19,34,70,-127,-1,-104,-11}, 110), com.pp.gossiphub.Guard.d(new byte[]{-38,-44,-78,-105,103,20,0,23,-16,-62,-84,-122}, 153)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-102,102,86,114,-111,54,9,46,74,-117,-53,-20,-1,104,0,71,5,-94,-117}, 183), com.pp.gossiphub.Guard.d(new byte[]{126,41,21,-18,-53,-78,-42,70,64,60,0,-12}, 60)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,99,-21,-116,-50,72,103,0,82,4,-92,-91,-95,-58,-47,126,26,91,27,-68,-119,120,-105,48,7,52,85,-84,-47,-10,-24,110,11,116,11,-83,-82,-88,-63,46,69,99,110,-30,-121,-8,127,-98,59,58,59,92,-79,-40,-15,-60,117,18,70,-46,-15,-106,-38,-114,43,28,43,76,-73,8,-89,-64,45,68,100,101,-31,-122,-72}, 174), com.pp.gossiphub.Guard.d(new byte[]{-59,-64,-83,-70,-34,81,83,56,17,-4,-36,-9,20,-107,-106,115,49,-7,-33,-96,-99,104,12,42,74,-39,-60,-90,-120}, 130))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-44,-12,-33,-79,80,105,72,-19,-118,-12,-118,47,0,-25,-50,50,4,7,3,-8,-45,-106}, 52), com.pp.gossiphub.Guard.d(new byte[]{108,90,-35,-39,-82,-123,53,100,63,19,-1}, 91))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{114,22,121,15,-87,-117,108,-117,44,15,40,65,-71,-59,-30,-53,-94,-119,-13,-17,-34,89,93,34,9,-80}, 146), com.pp.gossiphub.Guard.d(new byte[]{100,70,-75,-16,-78,-117,98,16,31,2,-20,-62}, 87))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-43,32,81,118,81,-18,-117,-53,-117,44,2,40,65,-103,-59,-30,-35,98,7,71,63,88,-77,28,115,54,-16,-34,-78,-126,124,89,54,91}, 84), com.pp.gossiphub.Guard.d(new byte[]{-44,-34,-80,-112,96,90,63,20,-80,-1,-94,-116,98}, 152))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,117,31,-72,-126,-68,-35,50,89,126,83,-10,-110,-45,83,114,23,85,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-27,-125,36,15,32,121,65,-3,-102,-13,-102,63,45,55,81,-110,20,-77,-44,63,80,104,105,-19,-118,-13,-118,46,47,39,64,-103,4,-93,-60,39,64,25,97,29,-70,-109,122,81,-52,-46,-70,-112,115,65,51,28,-71}, 162), com.pp.gossiphub.Guard.d(new byte[]{86,70,43,81,-34,-64,-71,-51,-18,-85,-24,73,-53,-56,-88,-111,101,64,54,65,-63,-5,-45,-76,-110,59,18,13,29,-5,-45,-78,-122,114,95,120}, 20)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,83,5,-94,-100,-94,-57,40,127,24,121,28,-68,-67,121,-104,49,51,53,83,-98,-46,-9,-33,111,8,115,12,-83,-117,-87,-50,41,70,99,91,-29,-124,-23,-128,-39,11,93,123,124,58,-39,-2,-39,118,18,83,19,-76,-119,-80,-56,9,77,106,119,42,-55,-18,-63,102,3,123,3,-92,-119,96,119,42,-8,-48,-66,-99,107,89,58,95}, 136), com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-76,-52,69,69,62,72,101,38,103,-60,64,77,47,20,30,-3,-55,-4,-70,126,84,49,25,-74,-99,-128,-106,126,84,55,29,-17,-64,-27}, 143))));
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-58,115,20,111,16,-87,-87,-83,-54,51,74,110,111,-25,-128,-19,-124,36,47,33,70,71,62,-35,-6,-18,122,30,88,-41,-10,-109,-46,-109,52,42,48,72,-119,18,108,-117,44,38,40,65,-112,-59,-30,-53,98,7,127,-1,30,-69,-102,-69,-36,38,88,113,94}, 54), com.pp.gossiphub.Guard.d(new byte[]{5,15,-16,-60,-95,-69,-121,61,116,58,12,-4,-104,-100,-109,108,11,115,51,-14,-60,-90,-104,108,88,46}, 68))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-46,125,26,115,26,-66,-75,-73,-48,50,-108,51,84,-124,-48,-23,-34,109,11,74,10,-81,-128}, 64), com.pp.gossiphub.Guard.d(new byte[]{94,80,52,9,-4}, 29)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{-110,-15,-116,47,14}, 178) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{92,46,29,-7,-13,-84,-117,100,77,24,15,-31}, 48), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-46,-12,-108,-44,74,120,25,33}, 156).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{115,19,53,-73,-21,-105,-72,66}, 61) : com.pp.gossiphub.Guard.d(new byte[]{98,0,33,-39}, 48),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{-94,-128,109,70,41,31,-30,-64,-68}, 208).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{69,42,9,-83,-48,-82,-125,-108,123,73,114,19,-13,-51}, 38).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{59,31,-9,-38,-89,-112,96,68,57,28,-21,-33}, 88).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{88,53,20,-74,-27,-73,-116,83,82,63,24,-2,-56,-32,-82,100,74,37,26,-53,-43,-77,-116,119,70,48}, 59).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-86,-126,101,95,34,7,-29,-55,-71}, 149).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-53,-88,-117,43,73,58,17,-11,-59,-51,-89,-119,125,92,116,26,-22,-50,-90,-127,123,94,59,31,-11,-35}, 168).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{26,-32,-58,-83,-121,104}, 106).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{58,23,-6,-104,-91,-99,125,28,59,17,-30}, 89).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{30,-21,-39,-80,-103,123,80,60,5,-1}, 122).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{55,28,-1,-97,-73,-114,99,72,98,15,-8,-56,-81,-120,104,65,43,20,-20}, 84).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-123,34,38,34,71,-97,-1,-103,-42,92,123,28,76,24,-80,-87,-75,-45,20,82,119,88,-17,-120,-11,76,107,12,90,-56,-25,-128,-11,-124,37,55,33,71,120,-2,-101,-61,84,122,31,93,23,-79,-72,-76,-43,61,81,118,81,-18,-117,-30,-117,45,34,-24,7,-96,-94,-92,-59,42,65,102,67,30,-70,-69,-69,-36,12,88,112,123,-11,-110,-52}, 101), com.pp.gossiphub.Guard.d(new byte[]{18,7,-27,-33,-17,-83,98,69,37,25,-87,-114,-25,-76,106,71,40,7,-11,-45,-97,-15,-35,93,86,55,22,-72,-11,-71,-102,103,71}, 83))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,16,39,65,-120,-60,-27,-52,97,6,1,62,91,-84,-37,-3,-12,120,17,73,-43,-12,-107,-22,-111,55,34,46,75,-109,-53,-19,-18,104,1,90,-59,43,3,-94,-57,50,127,25,90,28,-67,-105,-71,-33,16,86,115,70,51,-46,-9,-36,111,8,115,12,-83,-83,-87,-50,45,70,99,90,-29,-124,-7,64,87,-46,-53,-14,-37,-6,-98,-1,90,118,18,124,19,-75,-102,-80,-56,40,-124}, 106), com.pp.gossiphub.Guard.d(new byte[]{-27,-72,-107,97,70,113,35,-5,-49,-86,-119,43,5,105,36,-30,-48,-96,-120,35,96,56,16,30,-19,-50,-4,-45,86,79,118,87,-89,87,84,96,32,4,96,70}, 182))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,78,10,-81,-73,-89,-63,14,-119,35,68,-86,-64,-103,-32,-99,59,36,58,95,-90,-41,-16,-59,-76,83,116,98,48,-49,-24,-43,108,12,71,9,-82,-115,-90,-61,59,67,100,64,32,-1,-104,-56,-100,61,18,57,95,-102,-42,-13,-21,115,21,92,16,-87,-98,-83,-53,0,74,111,90,39,14,22,5,-27,-57,-18,-90,-98,109,73,115,47,-17,-53,-70,-104,63}, 141), com.pp.gossiphub.Guard.d(new byte[]{26,15,-19,-41,-6,-80,124,70,54,82,-73,-112,-100,-98,104,73,47,74,-38,-51,-85,-125,102,80,44,16,-95,-120,-20,-65,-101,121,20,28,24,-21,-61,-7,-95,97,65,48,30,-71}, 91)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-44,-112,41,49,45,75,-128,10,-87,-50,18,70,98,123,-29,-123,-58,-128,-39,54,-99,60,93,-119,25,-72,-47,3,85,115,126,-14,-105,-1,-113,40,19,44,77,-68,9,-88,-63,42,69,99,98,-30,-121,-8,-65,-39,16,92,125,101,-7,-98,-23,-106,51,4}, 19), com.pp.gossiphub.Guard.d(new byte[]{6,19,-15,-53,-29,-95,110,73,81,45,93,-70,-101,-103,-104,107,95,118,60,-6,-39,-73,-110,100,64,60}, 71))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,12,73,110,79,-26,-125,-10,-125,36,30,32,121,80,-3,-102,-28,-102,63,39,55,81,-110,-44,-11,-45,-79,80,105,69,-19,-117,-54,-118,46,55,39,65,-126,-60,-27,-48,-95,64,25,108,29,-70,-82,122,-103,62,36,-10,21,-78,-97,-78,-42,17,79,104,85,-20,-116,-57,-119,46,56}, 76), com.pp.gossiphub.Guard.d(new byte[]{61,-23,-54,-84,-119,106,86,36,4,95,-40,-56,-71,-105,58,117,55,20,-3,-107,-14,-45,65,82,63,29,-21,-115,-114,-124,101,90,60}, 104))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-72,-1,-103,-48,-100,61,20,57,94,-87,-42,-13,-60,115,21,92,16,-87,-79,109,-116,45,24,41,79,-128,-58,-29,-55,99,5,70,0,89,-84,29,-68,-35,54,89,126,73,-10,-109,-45,-109,52,27,48,73,-80,-51,-22,-45,-86,-127,-124,-111,40,5,-92,-60,37,-116,32,120,89,-3,-101,-3,-102,62,30,-2,-42,62,20,-77,-44,20,80,105,113,-19,-117,-64,71,105,14,102,6,-94,-87,-93,-60,49,64,25,96,29,-70,-68,-70,-33,53}, 194), com.pp.gossiphub.Guard.d(new byte[]{110,49,26,-24,-51,-8,-69,115,67,49,31,-78,-13,-87,-97,111,94,63,75,-94,-27,-66,-55,38,20,-90,-29,17,-112,-16,-17,-41,61,23,123,59,-20,-52,-72,-37,81,70,58,4,-12}, 61)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,16,84,117,109,-15,-105,-60,78,109,10,101,10,-81,-106,-89,-64,2,68,101,74,-31,-122,-127,-66,-37,44,-101,58,95,-115,-41,-15,-22,116,20,85,17,-74,-121,-82,-53,52,-117,42,79,-101,7,-90,-61,24,67,101,102,-32,-71,-112,-67,-38,35}, 87), com.pp.gossiphub.Guard.d(new byte[]{-38,-49,-83,-105,55,123,60,26,-10,-64,-15,-77,96,71,35,31,-85,-116,-23,-85,117,95,53,16,-20,-126,-122,-123,-110,109}, 155))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-101,60,19,56,81,-88,-43,-14,-32,114,22,79,15,-88,-109,-84,-51,58,-119,40,65,-66,-59,-30,-35,98,7,112,63,89,-112,-36,-3,-26,-71,88,113,90,-11,-109,-46,-110,55,8,47,73,-128,-52,-19,-11,-87,72,97,117,37,-60,-27,-55,97,7,62,62,91,-82,27,-70,-33,52,87,113,116,-12,-107,-22,-111,55,34,46,75,-109}, 123), com.pp.gossiphub.Guard.d(new byte[]{-3,-93,-100,111,91,104,52,-13,-41,-93,-122,34,99,47,48,13,-23,-100,-3,-38,40,21,3,23,-27,-108,-111,-99,126,67,59,78,-52,-64,-89}, 173))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,6,61,91,-106,-38,-1,-42,119,16,107,20,-75,-126,-79,-41,2,78,107,115,43,-54,-17,-38,103,1,66,4,-91,-113,-95,-57,-8,126,27,110,-37,-6,-97,-12,-105,48,11,52,85,-107,-47,-10,-59,110,11,114,11,-84,-111,104,79,-54,-45,-22,-61,-30,-122,-25,114,-98,58,20,59,93,-65,-40,-16,-48,-68,-108,-8,-46,-15,-106,-54,-114,43,51,43,77,-126,5,-89,-64,26,68,100,111,-31,-122,-112,-66,-37,34,91,124,83}, 128), com.pp.gossiphub.Guard.d(new byte[]{97,60,17,-3,-38,-19,-96,110,92,44,4,-89,-28,-68,-108,98,81,50,64,87,-46,-53,-14,-37,43,-37,-40,-28,-92,-123,-28,-38,50,26,112,46,-5,-39,-93,-58,94,72,56}, 50)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,3,91,3,-91,-86,96,-65,-40,8,92,124,101,-7,-97,-48,-106,51,28,-13,18,-73,-93,111,-114,43,0,43,77,-120,-56,-31,-34,101,3,78,2,-89,-65,-33,-8,-61,124,29,106,-39,-8,-111,-47,-107,50,27,50,87,-116,-49,-23,-22,108,13,95,9,-81,-86,-90,-61,27,67,100,81}, 41), com.pp.gossiphub.Guard.d(new byte[]{-122,-109,113,75,99,33,-18,-55,-47,-83,-35,58,27,24,22,-9,-60,-94,-112,102,64,114,56,-2,-59,-85,-114,120,68,56}, 199))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-118,-53,-20,-63,104,1,116,5,-94,-100,-94,-57,46,127,24,98,28,-67,-91,-71,-33,16,86,115,85,51,-46,-9,-38,111,8,114,12,-83,-126,-87,-50,63,-122,-22,-60,-29,-124,-13,-128,-39,32,93,122,124,-6,-97,-11,-105,48,13,-12,19,-76,-125,-80,-55,27}, 206), com.pp.gossiphub.Guard.d(new byte[]{73,81,57,5,-75,-101,-13,-66,120,70,42,29,-83,-18,-92,-123,122,92,103,64,-91,-24,-84,-127,106,0,105,63,17,-23,-34}, 25))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-77,-54,-18,-27,103,0,107,4,-91,-100,-95,-58,-49,126,26,81,27,-68,-90,120,-105,48,13,52,84,-97,-47,-10,-16,110,10,75,11,-84,-75,104,-121,32,9,36,69,-68,-63,-26,-40,-98,59,22,59,92,-89,-40,-15,-50,-75,-100,-97,-124,63,16,-81,-55,42,-127,43,77,-95,-56,-32,-51,101,3,101,-53,33,11,31,-66,-37,25,91,124,102,-8,-112,-35,88,116,21,77,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-20}, 205), com.pp.gossiphub.Guard.d(new byte[]{77,80,61,9,-18,-103,-117,-125,119,82,49,83,-48,-56,-96,-114,125,94,108,67,-58,-33,-26,-57,55,-57,-60,-16,-80,-108,-16,-10,-34,54,28,26,15,-19,-41,-6,-94,116,68}, 30)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-8,124,29,69,25,-65,-68,118,-107,50,38,50,86,-113,-49,-23,-22,108,13,98,9,-82,-97,102,-123,34,48,-30,1,-90,-125,-34,-6,-5,123,28,119,24,-79,-114,117,-108,53,53,49,86,-89,-50,-21,-16,107,13,78,8,-95,-77,-91,-61,14,66,103,127,31,-72,-115}, 63), com.pp.gossiphub.Guard.d(new byte[]{-20,-71,-97,101,9,11,8,-17,-53,-73,-61,36,1,7,58,19,-18,-100,-110,-108,115,93,52,2,-6,-58}, 173))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-13,116,21,122,17,-74,-99,-82,-53,51,75,108,71,-24,-127,-7,-123,34,60,34,70,-121,-1,-104,-4,92,123,28,97,24,-80,-69,-75,-46,12,82,118,125,-17,-120,-30,-116,45,20,41,78,-87,-58,-29,-37,99,4,105,0,89,-96,29,-68,-35,54,89,127,118,-10,-109,-20,-109,53,60,48,73,-111,13,-84,-51,25,-119,40,65,-85,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-56,121,31,86,-42,-11,-110,-31,-110,55,37}, 55), com.pp.gossiphub.Guard.d(new byte[]{39,-25,-45,-68,-103,97,79,109,46,-28,-59,-70,-100,39,0,101,40,-20,-63,-86,-64,-87,127,81,41,30}, 116))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,127,6,-94,-87,-93,-60,47,64,25,96,29,-70,-117,-70,-34,21,87,112,106,52,-45,-12,-55,112,8,67,13,-86,-76,-86,-50,15,71,96,121,36,-61,-28,-51,96,57,0,61,90,-100,-38,-1,-46,119,16,107,20,-75,-118,113,88,-61,-40,-29,-52,-21,-115,-18,69,103,1,109,4,-92,-119,-95,-57,-39,-73,-99,-9,-37,-6,-97,-35,-105,48,42,52,84,-103,28,-80,-55,17,77,107,102,-22,-113,-25,-121,32,27,36,69,-88}, 137), com.pp.gossiphub.Guard.d(new byte[]{-19,-80,-99,105,78,121,43,-29,-41,-78,-111,51,112,40,0,-18,-35,-66,-52,35,102,63,70,-89,-105,39,100,-112,16,116,80,86,-66,-106,-4,-70,111,77,55,90,-62,-44,-92}, 190)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-46,-100,61,18,57,94,-87,-42,-13,-60,115,21,92,16,-87,-78,-83,-54,52,-122,-23,8,-95,-77,-91,-61,28,66,102,103,31,-72,-107,-68,-35,34,-103,56,81,-123,21,-76,-43,7,81,118,81,-18,-117,-12,-117,45,36,40,65,-103,-59,-30,-51,-94,65,102,67,30,-70,-69,-69,-36,55,88,113,78,53,-44,-11,-9,113,22,80,14,-86,-89,107,-118,47,47,39,64,-83,-60,-27,-2,97,7,56,62,91,-119,-37,-3,-12,120,17,73}, 31), com.pp.gossiphub.Guard.d(new byte[]{-123,-106,118,78,96,26,16,-8,-50,-68,-125,53,24,20,25,-4,-38,-96,-46,55,16,12,27,-2,-40,-92,-121,41,111,34,11,-10,-124,-118,-116,107,69,92,42,18,-18}, 196))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-26,-99,59,54,58,95,-74,-41,-16,-53,116,21,98,17,-73,-94,-82,-53,19,-117,42,79,-70,-57,-31,-30,100,5,111,1,-89,-104,-34,-5,-50,-69,90,127,84,-9,-112,-21,-108,53,53,49,86,-91,-50,-21,-46,107,12,113,-56,47,106,51,74,-93,66,102,71,-46,-2,-102,-12,-101,61,31,56,80,-80,21,-76,-43,60,81,119,98,-18,-117,-29,-117,44,23,40,65,-109,-59,-29,-18,98,7,120,-1,30,-69,-87,-69,-35,20,88,113,89,-11,-110,-19,-110,55,26,-26}, 32), com.pp.gossiphub.Guard.d(new byte[]{27,10,-25,-41,-80,-61,78,68,54,58,18,-67,-2,-94,-118,120,75,36,86,-67,-8,-91,-36,49,1,-83,-18,30,-98,-5,-38,41,101,38,30,-91,-25,-94,-110,40}, 72))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-9,-73,96,64,60,82,-63,-36,-82,-105,45,-52,-19,-7,-87,72,97,94,-27,-125,-50,-126,39,10,95,120,66,-4,-99,-5,89,120,17,67,21,-78,-101,-78,-42,29,79,104,114,-20,-116,-57,-119,46,23,38,66,-113,-61,-28,-45}, 153), com.pp.gossiphub.Guard.d(new byte[]{-42,-1,-11,-75,102,70,62,80,-33,-62,-84,-107,43,12,105,59,-9,-61,-96,-128,35,97,46,14,11,-20,-46,-80}, 151)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-71,-44,-12,-1,113,22,96,14,-85,-128,-85,-52,48,72,97,88,-27,-126,-13,-126,38,39,95,120,77,60,-37,-4,-47,120,17,105,21,-77,-84,-78,-41,62}, 215), com.pp.gossiphub.Guard.d(new byte[]{20,20,-19,-103,-84,-104,54,96,39,22}, 92))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-4,84,-71,-97,-101,-105,96,90,48,26,-79,-30,-96,-115,102,73,63,74,-63,-63,-77,-58,46,4,12,18,-28,-50,-97,-114,-100,114,94,54,94,-72,87,112,111,-12,-107,-20,-111,54,5,46,75,-66,-53,-19,-18,-88,71,96,114,-28,-124,-59,-127,38,49,94,122,123,-5,-100,-23,88,119,16,70,20,-75,-104,-79,-42,63,-114,-99,-68,43,-54,-17,-60,103,0,123,4,-91,-114,-95,-58,-51,-66,93,122,97,-6,-97,-22,-105,49,50,-12,19,-76,-73,-80,-55,54,77,106,71,-22,-114,-49,71,102,3,87,-61,-30,-121,-59,-65,-40,2,92,124,113,52,-40,-15,-50,117,18,108,18,-73,-87,-81,-55,0,76,109,127,41,-56,-31,-33,101,2,111,2,-90,-89,-33,-5,-39,-106}, 29) +
                        com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-8,65,-82,-18,-93,-126,100,90,104,-121,32,9,36,69,-68,1,18,48,29,-10,-39,-81,-119,57,-40,-15,-41,117,19,94,18,-73,-128,-81,-56,39,76,109,75,-23,-114,-7,-122,35,45,35,68,-87,0,-33,-8,-40,124,28,93,25,-66,-94,-74,-46,19,-109,50,87,-68,-49,-23,-22,108,13,81,9,-81,-96,102,-123,34,36,34,71,-102,-1,-103,-48,-100,61,33,57,94,-87,-42,-13,-38,115,20,117,16,-88,-91,109,-116,45,18,41,78,-123,-58,-29,-14,99,5,76,0,89,-79,-35,-6,-59,-70,89,126,81,-10,-109,-21,-109,53,46,48,72,-119,13,13,27,-6,-59,-79,-57,-26,-125,-24,-125,36,31,-32,-109,-111,126,87,123,44,-8,-44,-94,-109,53,-44,-11,-44,113,22,112,14,-85,-124,-85,-49,45,-94}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{-125,37,8,-18,-1,-39,78,72,58,29,-4,-97,-9,22,-77,-79,-77,-44,59,80,105,88,-19,-118,-29,74,105,14,97,6,-93,-101,-93,-59,30,64,24,89,-35,-4,-99,-14,-103,62,9,-10,21,-78,-91,-78,-42,23,79,104,95,-20,-116,-51,-119,46,32,-26,5,-94,-74,-94,-57,62,127,24,68,28,-68,-73,-71,-34,2,86,114,121,-13,-108,-26,-112,41,17,45,74,-81,10,-87,-50,63,70,98,105,-29,-124,-34,-128,-40,25,93,122,103,58,17,-72,-47,56,85,115,126,-14,-105,-1,-113,40,19,44,77,-97,-55,-17,-22,102,3,124,-61,-30,-122,-24,-65,-39,54,92,124,92,48,24,-73,-48,19,84,117,90,-15,-106,-3,-114,43,57,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105,127}, 99),
                        com.pp.gossiphub.Guard.d(new byte[]{127,67,-84,-1,-85,-103,40,0,10,4,-15,-51,-95,-119,32,77,81,62,23,-2,-50,-7,-80,126,66,117,95,-77,-3,-95,-107,97,14,29,13,-27,-49,-91,-49,39,-60,-59,-16,-93,-46,-96,-114,-102,114,29,61,14,-18,-42,-11,-124,111,91,55,0,-78,-58,-71,-101,102,13,56,3,-17,-119,-81,-122,107,64,106,105}, 78) +
                        com.pp.gossiphub.Guard.d(new byte[]{36,27,116,35,-5,-46,-69,-49,77,66,37,5,-7,-119,-89,-107,38,119,43,0,-23,-60,-76,-84,-34,123,78,52,23,-71,-36,-91,-103,101,80,60,5,-1,-100,-17,-117,99,88,46,24,-87,-34,-90,-118,112,65,99,3,-17,-60,-97,-86,-100,108,27,27,9,-24,-37,-81,-43,123,65,114,61,-1,-52,-91,-51,90,74,38,28,-19,-119,-52}, 22) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,-86,-125,-111,-124,108,122,93,41,92,-68,-23,-83,-103,112,83,114,84,-6,-36,-15,-108,125,65,61,8,-28,-35,-89,-56,115,73,101,6,-6,-46,-96,-109,-116,62,78,40,26,-3,-36,-85,-41,117,89,49,18,-4,-35,-87,-49,38,88,60,75,-2,-58,-24,-118,103,93,100,47,-12,-113,-32,-19,-53,45,21,122}, 101)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{91,125,94,54,23,113,57,-11,-58,-68,-110,120,15,13,5,-19,-60,-71,-55,75,85,51,12,-9,-58,-80,-63,43,63,113,45,25,-11,-102,-119,-103,121,83,57,83,-77,82,119,106,-17,-120,-13,-116,45,0,41,78,-75,-58,-30,-29,-93,66,103,119,31,-71,-70,-68,-35,52,89,127,112,-10,-109,-28,83,114,23,67,15,-88,-121,-84,-51,58,-119,-104,-73,38,-59,-30,-49,98,7,126,63,88,-79,-36,-3,-56,-71,88,113,108,-11,-110,-31,-110,54,55,-17,14,-85,-86,-85,-52,49,72,97,74,-27,-125,-60,66,97,6,44,-2,29,-70,-66,-70,-33,7,87,113,126,57,-45,-12,-55,112,9,113,13,-86,-78,-86,-50,5,71,96,112,36,-61,-28,-40,96,57,18,61,91,-100,-38,-4,-36,-99}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{-78,-42,56,-127,-18,-82,99,66,36,26,-88,-120,-26,-93,113,70,46,65,-81,-65,-4,-78,-109,104,78,121,-104,49,26,53,83,-108,-46,-9,-21,111,9,74,-52,-21,-116,-50,-120,33,60,37,67,-114,-62,-25,-5,-97,56,3,60,93,-76,-39,-2,-45,118,18,95,-45,-14,-105,-24,-113,40,47,44,77,-100,-55,-17,-22,102,3,107,3,-92,-97,96,-65,-40,47,92,125,69,-7,-98,-63,-106,50,51,-13,-77,97,64,35,23,-83,76,109,111,-23,-114,-30,-122,35,8,35,68,-65,0,24,28,18,-13,-56,-82,-39,89,91,58,82,-76,83,116,87,-16,-119,-15,-115,42,3,42,76,-84,45}, 82) +
                        com.pp.gossiphub.Guard.d(new byte[]{-128,-40,55,-109,-4,-36,86,92,46,18,-6,-110,-12,19,-76,-76,-80,-55,36,77,106,93,-22,-113,-32,71,102,3,98,3,-92,-98,-96,-8,-31,125,27,92,-38,-7,-98,-27,-106,50,51,51,84,-68,-48,-24,-23,109,10,121,-54,-23,-114,-63,-122,35,12,35,68,-77,-64,-103,-53,93,124,29,79,25,-66,-121,-74,-46,21,83,116,89,48,-49,-24,-30,108,13,102,9,-82,-91,102,66,-59,-42,-74,-114,45,91,76,52,10,-2,-99,-7,24,-79,-102,-75,-45,30,82,119,95,-17,-120,-31,-116,45,19,41,78,-71,-58,-29,-44,-93,66,103,117,31,-72,-115,-68,-36,27,89,126,95,55}, 96),
                        com.pp.gossiphub.Guard.d(new byte[]{7,123,84,-57,-45,-95,-48,40,98,44,25,-27,-55,-95,-56,68,78,36,11,-16,-126,-126,-110,-118,119,78,57,9,-70,-110,-8,-72,102,80,58,83,-62,-48,-66,-118,98,10,108,-119,10,61,-24,-122,115,81,43,78,-15,-40,-82,-68,-115,61,93,46,14,-10,-43,-74,-126,124,87,50,30,-3,-55,-31,-28}, 54) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,70,-89,-10,-84,-121,104,2,2,15,22,-16,-50,-4,-44,58,127,45,18,-6,-107,-5,-45,80,94,63,28,-6,-115,-91,-123,42,77,58,8,-10,-63,-85,-108,108,1,33,49,26,-67,-56,-70,-118,57,121,39,6,-7,-51,-13,-99,99,16,13,1,-30,-33,-65,-54,72,68,43,72,-113}, 73) +
                        com.pp.gossiphub.Guard.d(new byte[]{-90,-102,-13,-89,98,85,111,73,-63,-55,-67,-113,101,15,103,0,-22,-42,-29,-82,100,86,90,50,93,-34,-62,-86,-104,107,68,118,93,-39,-46,-86,-47,92,89,96,77,-67,-101,-6,-64,40,1,102,17,-21,-60,-91,-115,101,63,127,40,8,-12,-105,-99,-118,126,64,48,85}, 149)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-90,-62,35,-115,-30,-58,76,126,75,51,31,-13,-102,-102,-118,110,70,33,27,-77,-1,-72,-98,106,92,109,56,-14,-55,-90,-121,105,6,110,68,-52,-46,-92,-114,-33,78,92,50,30,-10,-98,-8,23,-80,-81,-76,-43,44,81,118,69,-18,-117,-2,-117,45,46,-24,7,-96,-78,-92,-60,5,65,102,113,30,-70,-69,-69,-36,41,-104,55,80,-122,-44,-11,-40,113,22,127,-50,-19,-118,-25,-118,47,22,39,64,-87,-60,-27,-48,-95,64,25,88,29,-70,-125,-70,-33,52,87,113,114,52,-45,-12,-30,-80,79,104,104,-20,-115,-43,-119,47,44,-21,5,-94,-101,-94,-57,63,127,24,68,28,-68,-73,-71,-34,2,-106,53,82,-86,-46,-9,-36,111,9,74,12,-82,-114,67}, 70) +
                        com.pp.gossiphub.Guard.d(new byte[]{53,83,-69,28,113,51,-32,-57,-93,-97,43,5,105,59,-14,-44,-94,-127,35,13,97,39,26,-13,-50,-4,27,-68,-107,-72,-48,17,85,114,104,-14,-106,-41,79,110,11,75,11,-84,-77,-88,-64,11,69,98,120,-30,-121,-2,-65,-40,51,92,125,94,-7,-97,-36,86,117,18,107,18,-73,-78,-81,-56,27,76,108,103,-23,-114,-24,-122,35,26,-29,2,-89,-122,-33,-8,-62,124,28,69,25,-65,-80,118,52,-28,-61,-66,-120,48,-49,-24,-63,108,13,116,-55,68,72,37,14,-92,-11,-93,-115,117,122,30,-67,-38,61,90,127,71,-9,-112,-3,-108,54,22,-37}, 213) +
                        com.pp.gossiphub.Guard.d(new byte[]{-95,-57,-42,-80,-99,-5,-73,127,79,61,27,-79,-107,52,85,-76,-47,-10,-48,110,10,83,11,-83,-82,104,-121,32,23,36,68,-123,-63,-26,-14,-98,58,59,59,92,-85,24,-73,-48,19,84,117,90,-15,-106,-3,-114,43,57,-21,-62,-23,-114,-23,-122,34,41,35,68,-82,-64,-103,-32,-99,58,46,58,94,-107,-41,-16,-51,-76,83,117,89,-16,-120,-24,-115,43,13,-29,-55,-24,-127,-43,69,-93,-30,-73,-107,111,50,106,60,12,-68,-102,57,94,-81,-42,-14,-7,115,20,123,16,-87,-111,-83,-54,42,-118,41,78,-110,-58,-29,-52,99,5,76,0,89,-127,-35,-5,-10,122,31,104,23,-79,-66,-76,-43,32,-111,48,73,-101,-51,-22,-37,106,14,73,7,-96,-115,101}, 65),
                        com.pp.gossiphub.Guard.d(new byte[]{-2,-64,45,120,42,26,-87,-113,-117,-121,112,74,32,10,-95,-29,-51,-89,-115,104,84,122,52,-15,-39,-77,-121,52,103,43,18,-1,-64,-96,-51,39,11,5,25,-19,-55,-26,-75,101,77,39,13,-89,-65,-54,-78,-36,122,79,45,23,-70,-43,-70,-102,125,87,50,4,-95,-92}, 207) +
                        com.pp.gossiphub.Guard.d(new byte[]{15,114,91,-54,-48,-69,-100,54,118,59,26,-4,-62,-16,-64,46,126,57,25,-19,-52,-24,-56,38,98,33,14,-15,-127,-87,-79,-34,121,78,52,10,-3,-41,-96,-104,53,85,61,22,-79,-60,-82,-98,45,109,59,26,-27,-47,-25,-119,119,4,15,13,-30,-53,-97,-120,-100,112,78,63,87,-110}, 61) +
                        com.pp.gossiphub.Guard.d(new byte[]{-89,-99,-14,-92,99,74,110,74,-64,-50,-68,-116,100,0,102,3,-21,-47,-30,-83,101,105,91,49,92,-39,-61,-87,-103,100,69,117,92,-34,-45,-87,-48,67,88,99,76,-71,-102,-7,-63,39,0,101,55,-13,-57,-92,-124,-33,77,88,48,30,-7,-51,-73,-123,55}, 148)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-125,37,6,-18,-1,-39,81,93,46,20,-6,-48,-9,-90,124,90,115,56,-16,-35,-17,-59,45,99,59,15,-25,-120,-105,-121,107,65,47,69,-95,64,25,68,29,-70,-123,-70,-33,50,87,112,71,-12,-108,-43,81,112,9,89,13,-85,-84,-86,-49,38,71,97,98,-28,-123,-14,65,96,57,45,61,90,-79,-38,-1,-56,-73,86,115,88,-13,-108,-17,-112,41,2,45,74,-71,10,-87,-50,1,70,99,92,-29,-124,-19,-128,-40,25,-99,60,93,-119,25,-72,-47,19,85,114,108,-14,-106,-37,66,110,11,116,11,-84,-106,-88,-63,31,69,99,110,-30,-121,-43,127,-98,59,5,59,92,-75,-40,-16,-15,117,17,119,-8}, 99) +
                        com.pp.gossiphub.Guard.d(new byte[]{-1,-103,-11,82,-69,-7,-74,-111,121,69,117,91,-77,-30,-72,-98,124,14,98,76,-55,-59,-90,-101,115,67,55,23,-93,66,103,76,31,-71,-70,-68,-35,1,89,127,112,54,-43,-14,-12,114,23,74,15,-87,-96,-84,-51,17,73,110,89,-26,-125,-22,-125,36,5,32,120,117,61,-36,-3,-62,121,30,85,22,-77,-94,-77,-43,28,80,105,65,-19,-118,-11,74,105,14,97,6,-93,-101,-93,-59,30,64,24,89,-35,93,75,42,21,-31,-105,54,83,-72,-45,-12,-49,-80,-29,-95,-114,103,11,28,8,-28,-46,-93,-59,-28,-123,-28,-127,38,32,94,123,84,-5,-97,-3,114}, 31) +
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-55,81,-66,-102,-113,-113,123,94,61,80,-74,85,114,85,-14,-105,-17,-113,41,50,44,76,-115,9,-88,-63,62,69,99,110,-30,-121,-33,-65,-39,26,92,125,102,57,-40,-15,-16,117,18,123,18,-73,-126,-81,-56,24,-116,-29,10,-81,-122,-89,-63,8,68,101,77,-31,-122,-127,-66,-37,9,91,125,116,-8,-111,-18,85,116,20,122,17,-73,-124,-82,-54,42,-126,-22,9,-82,-76,102,66,-59,-42,-74,-114,45,75,95,45,91,-69,90,127,64,-9,-111,-40,-108,53,24,49,86,-80,-50,-21,-51,-85,74,111,125,-25,-128,-19,-124,36,47,33,70,96,-2,-102,-47,-101,60,9,56,80,-99,-43,-14,-63,-78,81,118,122,-18,-117,-4,-117,45,40,40,65,-82,4}, 34),
                        com.pp.gossiphub.Guard.d(new byte[]{13,117,90,-51,-39,-89,-42,50,120,50,7,-1,-45,-89,-50,93,69,37,74,-61,-55,-86,-58,46,4,12,18,-28,-50,-97,-114,-100,114,94,54,94,-72,-61,-71,-43,117,70,38,30,-67,-52,-95,-125,98,78,41,29,-90,-83}, 60) +
                        com.pp.gossiphub.Guard.d(new byte[]{77,-80,-99,-116,-110,121,82,120,52,-7,-36,-70,-128,50,30,112,63,-25,-61,-65,-53,37,9,10,8,-23,-42,-80,-122,112,82,96,54,16,-67,-40,-87,-107,105,92,56,1,-5,-108,-78,-100,117,16,59,15,-3,-116,-118,-102,121,68,62,70,-22,-42,-29,-82,110,67,84,126,43,-3,-41,-81,-100,54,61}, 127) +
                        com.pp.gossiphub.Guard.d(new byte[]{-4,-64,45,121,56,15,-87,-113,-108,-110,100,67,38,69,-95,-58,-48,-84,-35,79,79,59,30,-3,-105,-108,-116,100,82,33,2,-80,-121,-125,-116,116,11,6,31,-90,-121,-12,-48,52,10,98,71,-96,-34,-53,-87,-109,54,110,56,8,-73,-27,-91,-111,118,86,112}, 207)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-51,-89,-120,-32,-86,100,81,45,1,-23,-128,-5,-84,-100,123,84,52,89,-36,-40,-95,-101,52,24,114,62,-32,-54,-96,-51,92,74,36,12,-28,-128,-26,5,-94,-71,-94,-57,62,127,24,119,28,-67,-120,-71,-33,16,-106,53,82,-124,-46,-10,-9,111,8,99,12,-84,-83,-87,-50,55,-122,37,66,-112,-62,-25,-54,-97,56,13,-4,27,-68,-107,-72,-47,40,85,114,95,-14,-105,-30,79,110,11,74,11,-84,-111,-88,-63,42,69,99,100,34,-63,-26,-52,94,125,26,94,26,-65,-89,-73,-47,30,-103,51,84,-87,-48,-23,-47,109,10,82,10,-82,-91,-89,-64,16,-124,35,68,-72,-64,-103,-14,-99,59,60,58,92,-68,61}, 44) +
                        com.pp.gossiphub.Guard.d(new byte[]{-62,-26,-56,81,-66,-2,-77,-110,116,74,120,88,-74,-26,-96,-110,127,88,62,14,-82,-126,-20,-84,111,68,59,71,102,3,104,3,-91,-90,-96,-7,-27,125,27,92,-38,-7,-98,-48,-106,51,46,51,85,-100,-48,-23,-11,109,10,117,10,-81,-122,-89,-64,33,68,100,105,33,-64,-103,-26,-99,58,57,58,95,-114,-41,-15,-8,116,21,125,17,-74,-111,110,-115,42,13,42,79,-73,-57,-31,-6,100,4,69,-63,65,111,78,49,5,-69,90,127,84,-9,-112,-21,84,-33,-35,-78,-101,47,120,44,0,-2,-49,-23,8,-95,-128,-91,-62,60,66,103,72,31,-69,-103,86}, 34) +
                        com.pp.gossiphub.Guard.d(new byte[]{119,17,124,-38,51,21,2,4,-18,-55,-88,-53,43,-54,-17,-50,103,0,122,4,-92,-67,-95,-57,-8,-66,93,122,67,-6,-98,-43,-105,48,42,52,84,-107,-47,-10,-13,-82,77,106,109,-22,-113,-32,-121,32,23,36,69,-105,1,104,-65,-40,51,92,124,119,-7,-98,-8,-106,51,10,51,84,-124,-48,-24,-29,109,10,115,-54,-23,-113,-17,-122,34,15,35,69,-89,9,31,-66,-37,15,-101,-3,-72,109,67,57,88,-64,-46,-94,-42,48,-49,-24,-43,108,12,71,9,-82,-115,-90,-61,59,67,100,64,32,-1,-104,-56,-100,61,18,57,95,-102,-42,-13,-21,115,21,92,16,-87,-98,-83,-53,0,74,111,90,39,-58,-29,-15,99,4,113,0,88,-97,-35,-6,-45,-69}, 151),
                        com.pp.gossiphub.Guard.d(new byte[]{123,71,-88,-13,-89,-107,36,4,14,0,-11,-15,-35,-75,-36,95,72,56,31,-8,-40,-11,-80,124,69,63,80,-92,-114,-126,-100,110,68,105,56,-26,-56,-96,-120,36,2,53,15,95,-1,-56,-88,-108,55,90,55,25,-8,-48,-73,-121,60,59}, 74) +
                        com.pp.gossiphub.Guard.d(new byte[]{-74,-115,-30,-79,105,124,85,125,63,-12,-45,-73,-117,55,25,117,39,-25,-45,-68,-103,97,79,109,67,-85,-19,-84,-123,116,6,44,10,-93,-58,-77,-113,-113,122,82,43,21,-70,-40,-74,-109,54,65,53,3,-78,-16,-96,-97,98,84,108,4,-8,-119,-124,-120,101,78,100,53,-29,-51,-75,-70,-48,23}, 132) +
                        com.pp.gossiphub.Guard.d(new byte[]{-113,-11,-38,76,75,50,86,-78,-25,-89,-109,118,85,104,78,-21,-61,-71,-54,90,92,38,1,-32,-124,-127,-101,113,65,76,45,93,-76,-10,-69,-127,56,123,32,91,-76,-127,-25,-63,57,15,104,77,-51,-34,-66,-122,37,115,39,21,-92,-16,-78,-124,101,123,31}, 188)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-50,-22,-53,-91,-118,-18,-92,102,83,43,7,-21,-126,-122,-113,-116,109,84,44,91,-46,-40,-86,-107,121,71,116,88,-78,-2,-96,-118,96,13,28,10,-28,-52,-92,-64,38,-59,-30,-7,98,7,126,63,88,-73,-36,-3,-56,121,31,80,-42,-11,-110,-60,-110,54,55,47,72,-93,-52,-20,-19,105,14,119,-58,-27,-126,-48,-126,39,10,95,120,77,60,107,10,89,120,17,100,21,-77,-72,-78,-41,7,79,105,102,44,-53,-20,-13,104,1,116,5,-93,-92,98,-127,38,25,94,123,68,-5,-100,-11,-104,48,49,-11,20,-75,-95,113,-112,41,43,45,74,-108,-54,-18,-29,-86,70,99,92,-29,-124,-2,-128,-39,7,93,123,118,-6,-97,-51,87,118,19,109,19,-76,-99,-80,-56,9,77,105,79,0}, 46) +
                        com.pp.gossiphub.Guard.d(new byte[]{55,81,-67,26,115,-110,55,17,47,73,-128,-52,-19,-38,105,14,109,6,-93,-123,-93,-60,63,64,25,87,29,-70,-109,122,-103,62,18,54,82,-109,-45,-12,-28,112,8,73,-51,73,69,47,27,-17,-34,-26,-54,36,96,45,8,-18,-20,-98,-14,-36,92,95,52,11,-73,86,115,88,-13,-107,-42,-112,41,53,45,75,-116,10,-87,-50,45,70,99,127,-29,-124,-23,-128,-40,19,93,122,93,-6,-97,-10,-105,48,17,52,84,-103,17,-80,-55,54,77,106,105,-22,-113,-34,-121,33,40,36,69,-83,-63,-26,-31,94,125,26,105,26,-65,-121,-73,-48,3,84,116,117,49,113,63,30,-31,-43,-21,10,-81,-124,-89,-64,59,-124,-113,-115,98,75,31,8,28,-16,-50,-65,-39,-8,-111,-16,-107,50,12,50,87,-72,-49,-21,-55,-122}, 215) +
                        com.pp.gossiphub.Guard.d(new byte[]{65,103,118,-48,61,27,23,31,-17,-35,-69,-47,53,-44,-11,-9,113,22,101,14,-85,-102,-85,-52,33,72,96,97,37,-60,-27,-48,97,7,56,62,91,-79,-37,-3,-2,120,17,100,-43,-12,-107,-2,-111,54,17,46,75,-117,-53,-20,-61,104,1,120,5,-94,-101,98,73,96,57,16,61,91,-106,-38,-1,-41,119,16,107,20,-75,-89,-79,-41,2,78,107,84,43,-54,-18,-64,103,1,99,4,-92,-124,104,64,-97,56,46,-4,-36,91,112,120,54,-29,-63,-69,-45,66,93,49,22,-87,-115,-28,11,-84,-111,-88,-63,42,69,99,98,-30,-121,-36,127,63,-44,-100,-108,-76,48,24,-73,-48,57,84,116,127,-15,-106,-32,-114,43,0,43,76,-80,-56,-31,-40,101,2,115,-62,-31,-122,-86,-66,-37,44,91,125,120,-8,-111,-2,84}, 161),
                        com.pp.gossiphub.Guard.d(new byte[]{32,30,111,58,-20,-36,-21,-51,69,73,50,8,-26,-52,-29,-91,110,83,76,55,13,-68,-13,-69,-117,122,88,36,85,-65,-109,-99,-127,117,65,110,61,-19,-59,-81,-123,47,7,50,10,-92,-52,-78,-124,110,63,95,51,24,-69,-37,-84,-116,120,27,38,13,-3,-47,-1,-6}, 17) +
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-120,-27,-76,106,65,42,64,58,-16,-40,-82,-100,99,25,119,87,-43,-38,-67,-99,97,17,127,79,-55,-56,-95,-104,42,79,58,8,-21,-123,-96,-111,109,81,36,48,9,-13,-100,-10,-60,57,76,54,6,-75,-11,-93,-126,125,73,111,1,-1,-116,-121,-123,106,67,103,48,-28,-56,-74,-121,47,42}, 135) +
                        com.pp.gossiphub.Guard.d(new byte[]{-96,-100,-15,-93,106,66,40,15,-1,-118,-18,-92,98,80,32,8,-92,-126,-89,-113,-115,62,113,57,13,-1,-43,-8,-75,111,69,53,0,-31,-111,-8,-94,111,85,108,39,-4,-121,-24,-43,54,21,109,67,-92,-127,-76,-66,-114,61,27,26,51,-71,-7,-94,-126,122,20,3,30,-16,-55,-24,-50,107,67,57,74,-56,-31,-25,-121,112,80,44,15,-32,-44,-42,-79,-109,61}, 147)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{88,69,107,55,-42,-13,-14,115,20,121,16,-87,-100,-83,-54,30,74,111,73}, 186), com.pp.gossiphub.Guard.d(new byte[]{-10,-81,-63,81,-59,-31,-126,-94,79,96,15,45}, 20)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,53,70,99,113,-29,-124,-32}, 73), com.pp.gossiphub.Guard.d(new byte[]{-8,-100,-79,90,117,11}, 180))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-7,83,114,23,118,15,-88,-110,-84,-51,34,-119,-32,-48,38,97,37,26,-15,-120}, 22), com.pp.gossiphub.Guard.d(new byte[]{-4,-54,77,73,62,21,-91,-12,-81,-125,111}, 203))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{41,79,-82,-58,-30,-62,-93,66,103,70,31,-72,-126,-68,-35,50,-103,-16,-60,38,21,16,18,-21,-62,-7}, 201), com.pp.gossiphub.Guard.d(new byte[]{-81,-117,-6,-67,121,78,37,85,-60,-33,-77,-97}, 156))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,108,29,-70,-123,-70,-33,31,87,112,94,-12,-107,-51,-111,54,17,46,75,-117,-53,-20,-57,-88,-113,-118,-116,98,70,54,8,-19,-6,-105}, 160), com.pp.gossiphub.Guard.d(new byte[]{-15,-75,-99,127,77,49,26,-13,-107,-124,-97,115,95}, 189))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-86,-125,120,89,32,24,-17,-57,-73,-122,108,80}, 205).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-20,-63,-96,-62,102,79,59,15,-30,-63,-92,-119,102,81,111,7,16,-19,-50,-75,-117,114,88,42,21,-7,-57}, 143).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{-41,-82,-125,104}, 176) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,51,35,69,-122,-64,-103,-16,93,124,29,98,25,-66,-120,-74,-45,38,83,117,118,-16,-119,-37,-115,43,38,42,79,-105,7,-90,-61,17,67,100,81,-32,-71,-128,125,-100,61,18,57,95,-112,-42,-13,-13,-78}, 102), com.pp.gossiphub.Guard.d(new byte[]{-128,-126,44,76,43,4,-19,-121,-75,-128,104,70,33,21,-27,-5,-97}, 206)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,13,52,84,-107,-47,-10,-62,-82,77,106,91,-22,-113,-9,-121,32,29,36,68,-113,-63,-26,-64,-98,58,55,59,92,-87,24,-73,-48,44,84,117,104,-15,-105,-62,-114,43,55,43,77,-114,6,105,72}, 119), com.pp.gossiphub.Guard.d(new byte[]{56,-20,-37,-77,-119,119,77,45,5,-95,-57,-34,-77,-104,60,72,59,15,-3,-103,-8,-37}, 106))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,25,32,120,121,-3,-102,-10,90,121,30,123,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-34,-118,47,46,39,64,-81,4,-93,-60,56,64,25,68,29,-69,-74,-70,-33,3,87,113,114,58,29,124}, 99), com.pp.gossiphub.Guard.d(new byte[]{99,33,60,21,-12,-46,-68,-38,108,72,119,17,-12,-39,-74,-46,98,81,57,11,-93,-126,-27}, 33)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-124,-71,-112,123,83,35,8,-85,-63,-85,-113,47,108,75}, 171), com.pp.gossiphub.Guard.d(new byte[]{75,-16,-37,-78,-108,-102,115,18,36,25,-13,-41,-9,-124,99}, 100), com.pp.gossiphub.Guard.d(new byte[]{105,22,-26,-54,-84,-50,115,106}, 70), com.pp.gossiphub.Guard.d(new byte[]{111,44,11,-78,-34,-78,-108,54,75,34}, 64),
                com.pp.gossiphub.Guard.d(new byte[]{86,-18,-46,-72,-111,123,65,125,19,-7,-63,-31,-98,121}, 121), com.pp.gossiphub.Guard.d(new byte[]{-123,-83,-119,115,71,106,5,-25,-64,-18,-117,-116,107,18,62,18,-12,-106,-85,-126}, 170), com.pp.gossiphub.Guard.d(new byte[]{-3,-107,113,91,47,66,-19,-49,-88,-58,105,87,105,7,-19,-51,-19,-110,117}, 210), com.pp.gossiphub.Guard.d(new byte[]{-50,-87}, 189)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-93,-102}, 208);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{56,31}, 75).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{-127,-87,-115,127,75,102,4,-24,-59,-92,-120,44,86,44,16,80,-18,-51,-125,-105,114,73,7,4,-9,-61,-79,-84,112,80,51,4,-5,-35,-65,-60}, 174) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{7,35,7,-15,-59,-20,-122,96,84,94,113}, 40) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{31,-13,-108,-120,-46,48,16,98,10,-83,-117}, 118) + bDir + com.pp.gossiphub.Guard.d(new byte[]{63,23,11,78,-76,-57,-70,-108,126,15,43,14,-28,-60,-22,-50,70,104,25,39,-59,-32,-119,-76,80,56,5,125,25,-29,-45,-83,-40,39,13,117,18,-6,-72}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{-33,-5,-115,-71,72,114,104,83}, 155) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-20,-32}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{113,105,73,-89,-117,-95,-60,33,6,5,33,43,-33,-30,-104,-39,58,100,120,81,-80,-107,-112,-78,70,112,15,43,-77,-118,-29,-113,107,93,41,72,-13,-42,-95,-111,45,17,111}, 42) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-27,-21}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{-68,-110,51,105,113,81,-81,-125,-87,-52,41,14,13,41,-45,-25,-102,-96,33,2,28,91,95,-22,-43,-71,-107,58,92,59,31,-7,-107,-13,-67,93,110,23,46,-61,-24,-21,-48,42,76,48,14,-14,-123,-12,-40,34,71,41,85}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-96,-52,109,69,59,11,-30,-117,-74,-112,108,82,97,71}, 174) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-94,-124,-3,-51,101,69,73,113,19,-23,-41,-74,-39,42,9,112,68,-98}, 133) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-115,-89,63,5,104,44,10,-4,-56,-5,-41,122,24,114,3,-81,-111,-76,-46,51,20,11,47,-39,-19,-108,-82,43,8,117,88,-86,-64,-90,-108,46,78,74,50,17,-75,-79}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{126,100,78,-26,-127,-25}, 37) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-84,-47,-87,-127,-115,123,89,3,11,-24,-36,-66,-124,49,21,9,83,-76,-105,-16,-116,126,13,97,10,-20,-119,-17}, 131) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-105,-92,-98,116,70,54,22,-50,-64,-67,-117,107,95,100,68,-82,-120,-27,-62,65,101,23,35,-34,-28,-112,-83,-107,125,73,63,29,-57,-57,-92,-112,114,64,125,83,-80,-99,-16,-62,104,78,60,70,-26,-46,-86,-119,36,95,62,65,-12,-19,-53,-72,-10}, 184) +
                com.pp.gossiphub.Guard.d(new byte[]{15,83,-65,-43,-16,-56}, 84) + bDir + com.pp.gossiphub.Guard.d(new byte[]{84,-4,-48,-76,-110,101,18,116,46,-78,-105,-10,-49,109,93,108,70,-21,-49,-24,-64}, 123) + bDir + com.pp.gossiphub.Guard.d(new byte[]{9,35,13,-17,-57,-78,-49,-47,57,29,126,95,-34,-8,-116,-74,73,113,123,21,-5,-35,-75,-100,33,15,108,89,-76,-122,-84,-126,112,10,42,22,-18,-51,-32,-93,-126,61,72,41,15,-4,-78}, 38) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-115,-31,-123,42,11,108,50,-49,-31,-26,-61,95,1,102,121,94,-2,-44,-76,-115,119,24,122,36,-75,-112,-122,-69,85,16,109,74,-55,-19,-97,-85,86,108,104,21,-19,-59,-79,-121,101,127,79,44,24,-6,-56,-8,-39,58,19,18,52,-64,-14,-115,-75,63,73,39,1,-23,-40,-24,-55,58,25,105,1,-31,-43,-19,-113,117,115,82,125,0,-25,-102,-83,-118,98,83,95}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{-15,-39,-67,-128,106,13,123,92,-69,-119,-22,-61,66,100,16,34,-35,-27,-17,-84,-106,124,78,62,30,-58,-56,-91,-109,115,71,113,82,-77,-108,-117,-81,89,109,20,46,-90,-50,-82,-118,96,87,97,66,-77,-98,-112,-70,-104,106,20,52,12,-12,-37,-10,-119,104,19,38,3,-27,-54,-60}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-67,-103,124,86,113,70,-71,-98,-19,-50,47,110,8,60,-58,-7,-127,-53,112,74,32,18,26,-6,-30,-84,-119,127,95,43,85,-71,-97,-6,-117,127,93,112,93,-80,-126,-88,-114,124,6,38,18,-22,-55,-28,-97,126,1,52,45,11,-8,-74}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-113,99,69,105,79,-43,-29,-106,-80,76,112,4,63,48,-43,-102,-42}, 205)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{25,61,-49,-5,-122,-68,42,17}, 93) + dDir + com.pp.gossiphub.Guard.d(new byte[]{115,121}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{118,108,74,-86,-124,-84,-57,36,1,0,34,-42,-32,-97,-101,-36,61,97,123,92,-65,-104,-109,-73,65,117,12,54,-84,-105,-32,-118,108,88,42,69,-4,-37,-94,-108,42,20,108}, 45) + pkg + com.pp.gossiphub.Guard.d(new byte[]{65,-113}, 102) +
                com.pp.gossiphub.Guard.d(new byte[]{20,-6,-101,-127,-39,57,23,123,17,-76,-111,-10,-75,81,123,15,50,-56,-119,-22,-76,51,7,50,13,-31,-51,-30,-124,99,119,81,125,91,-43,-11,-122,-65,86,123,16,83,-88,-110,-76,-120,102,90,109,92,-80,-118,-81,-127,13}, 125) +
                com.pp.gossiphub.Guard.d(new byte[]{-73,-119,35,15,51,6,95,-71}, 197) + bDir + com.pp.gossiphub.Guard.d(new byte[]{116,82,-73,-106,-17,-125,102,72,34,24,-87,-123,-73,-58,34}, 83) + bDir + com.pp.gossiphub.Guard.d(new byte[]{109,18,-24,-2,-52,-72,-104,68,74,43,29,-15,-59,-14,-44,52}, 66) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-83,-57,-87,-77,-101,110,27,81}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{25,65,-83,-5,-98,-1,-40,95,123,13,57,-56,-14,-6,-121,123,83,35,21,-21,-15,-67,-98,110,76,58,74,-89,-5,-27,-62,37,2,34,16,95,-77,-36,-70,-37,56,29,28,54,-62,-12,-117,-73,61,66,56,14,-4,-56,-88,-76,122,91,45,1,-11,-118,-22,-63,34,6}, 66) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-103,-90,-100,114,64,52,20,-48,-34,-65,-119,109,89,102,79,-89,-108,-5,-53,103,71,55,79,17,-21,-47,-80,-37,102,69,120,3,-28,-64,-79,-7}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{28,70,-88,-64,-29,-64,37,100,126,10,60,-61,-1,-11,-97,113,91,51,6,-74,-109,-113,-47,54,9,110,14,-4,-117,-25,-120,110,7,100,65,-64,-30,-106,-96,95,91,17,59,21,-9,-33,-86,-41,57,20,117,83}, 71) + bDir + com.pp.gossiphub.Guard.d(new byte[]{13,39,9,19,-5,-50,-13,-36,58,11,102,88,-14,-48,-94,-36,124,68,60,3,-82,-47,-80,-53,126,91,61,2,-116}, 34) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-40,-78,-106,56,16,20,52,-41,-8,-121,-95,79,96,5,74,-122}, 156)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{106,5}, 71), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-29,-105,-74,57,2}, 166)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-28,-124,-89,72,119,17,63,48,-43}, 166))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{109,-116,45,18,41,79,-128,-58,-29,-55,-93,66,103,76,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-63,-109,52,55,48,73,-92,13,-84,-51,50,73,110,76,-26,-125,-10,66}, 77), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-96,-20,-33,-85,-103,59,88,56,27,-4,-45,-79,-44,102,66,112}, 128))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-128,-76,67,123,1,63,-55,-12,-123,-94}, 210))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,15,54,82,-109,-45,-12,-36,-80,79,104,93,-20,-115,-11,-119,46,31,38,66,-119,-61,-28,-2,96,56,53,61,90,-85,26,-71,-34,47,86,115,95,-13,-108,-29,81,-81,78,107,99,-21,-116,-33,-120,33,14,-27,4,-91,-75,-95,-57,-8,126,27,114,-37,-6,-97,-53,-105,48,31,52,84,-107,-47,-10,-57,-82,77,106,126,-22,-113,-8,-121,33,36,36,69,-86}, 121), com.pp.gossiphub.Guard.d(new byte[]{44,-1,-53,-71,-37,104,92,43,3,-7,-57,-79,-105,51,17,28,14,-5,-61,-81,-125,42,78,41,10,-29,-123,-86,-116,117}, 127))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-115,-83,94,98,126,29,54,-55,-21}, 195))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-25,96,57,41,61,91,-100,26,-71,-34,59,86,114,121,-13,-108,-2,-112,41,16,45,74,-98,-54,-17,-18,103,0,111,-60,-29,-124,-23,-128,-39,33,93,122,83,59}, 35), com.pp.gossiphub.Guard.d(new byte[]{-17,-81,-1,-100,124,95,48,15,-23,-104,-79,-103,96,90,55,82,-24,-43,-69,-50,-17,-84,-33,74,-3,-55,-73,-58,71,69,32,9,-12,-48,-97,-72,-108,110,72,46}, 161))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{49,-47,-30,-101,-70,87,124}, 127))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-11,-110,-60,-110,54,55,47,72,-93,-52,-19,-11,105,14,120,-58,-27,-126,-60,-126,39,8,95,120,69,-4,-100,-41,-103,62,40,54,83,-90,19,-78,-41,60,79,104,83,44,-53,-20,-26,104,1,83,5,-94,-113,-94,-57,62,127,24,109,-36,-5,-100,-54,-104,49,28,53,83,-108,-46,-9,-40,-81,78,107,121,-21,-116,-7,-120,33,24,-27,4,-91,-118,-95,-57,-8,126,27,91}, 21), com.pp.gossiphub.Guard.d(new byte[]{30,25,-6,-45,-11,-112,114,70,48,80,-23,-63,-95,-120,110,88,105,6,-24,-46,-27,-126,108,87,47,4,95,-74,-46,-84,-98,116,25,63,22,-5,-48,-12,-100,124,82,53,79,-24,-60,-66,-104,126,0}, 89))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-34,-5,-52,123,29,88,24,-79,-87,117,-108,53,24,49,86,-79,-50,-21,-36,107,12,103,8,-95,-103,-91,-62,53,66,103,72,-33,-2,-101,-6,-101,60,6,56,81,-66,21,124}, 62) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{59,-25,-56,-78,-59,116,70,48,12,-23,-20,-51,-76,-109,117,26,43,29,-26,-61,-68,-122,118,86}, 105))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{10,55,26,-15,-43,-91,-78,-47,127,85,53,85,-22,-51}, 37), com.pp.gossiphub.Guard.d(new byte[]{67,-8,-45,-70,-100,98,75,106,28,-31,-53,-81,-49,-116,107}, 108), com.pp.gossiphub.Guard.d(new byte[]{-9,-124,116,92,58,92,-31,-60}, 216), com.pp.gossiphub.Guard.d(new byte[]{23,36,3,-70,-42,-70,-100,62,67,58}, 56),
            com.pp.gossiphub.Guard.d(new byte[]{91,-27,-41,-65,-108,96,92,98,14,-30,-60,-26,-101,114}, 116), com.pp.gossiphub.Guard.d(new byte[]{120,18,-12,-64,-78,-35,112,84,45,65,-26,-33,-66,-59,107,65,41,73,-10,-47}, 87), com.pp.gossiphub.Guard.d(new byte[]{16,58,28,-24,-38,-11,-104,124,85,121,20,-28,-100,-80,-104,126,0,61,24}, 63)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,102,-30,-122,-51,-65,-40,50,92,125,68,-7,-98,-10,-106,51,26,51,84,-82,-48,-23,-58,-83,76,109,79,-23,-113,-64,-122,35,49,35,69,-122,0,109,59,14,-7,-49,-6,25,-66,-78,-74,-45,60,83,117,112,-16,-119,-32,-115,42,15,42,79,-73,7,-90,-61,30,67,100,95,-32,-71,-116,-67,-37,26,-102,57,94,-126,-42,-13,-60,115,20,111,-48,-17,-120,-27,-116,44,45,41,78,-128}, 165), com.pp.gossiphub.Guard.d(new byte[]{98,32,18,-22,-63,-92,-64,-83,123,78,57,15,-70,-48,-85,-41,121,91,56,10,-78,-44,-66,-114,108,65,41,15,-86,-53,-79,-57,71,65,41,10,-20}, 38))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-62,-81,-78,-48,112,89,41,29,-4,-33,-74,-101,112,71,125,21,-2,-61,-68,-121,125,68,42,24,-21,-57,-75}, 161);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{41,78,-85,-58,-30,-23,99,4,110,0,89,-96,-35,-6,-45,-70,89,126,92,-10,-109,-21,-109,52,36,48,72,-125,-51,-22,-45,-86,73,110,116,38,-59,-30,-62,98,7,127,63,88,-80,-36,-3,-60,121,30,80,22,-77,-116,115,-110,55,0,47,72,-78,-52,-19,-46,105,15,64,6,-93,-69}, 201), com.pp.gossiphub.Guard.d(new byte[]{-13,-79,-127,46,107,37,19,-86,-113,-24,-93,99,83,45,0,-25,-127,-110,-70,-115,120,72}, 177)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{54,29,6,28,-3,-59,-7}, 22) : com.pp.gossiphub.Guard.d(new byte[]{55,30,27,27,-3,-97,-125,-97,96,90,100}, 23))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{-53,-41,-72,-126,53,121,60,22,-12,-112,47,72,-75,-52,-19,-62,105,14,121,6,-93,-79,-93,-59,12,64,25,122,-35,-4,-99,-29,-103,63,40,54,82,-109,-45,-12,-22,112,8,73,-51,-18,-85,-34,73,104,0,97,-59,-28,-123,-41,-127,39,18,94,123,78,-5,-100,-26,-104,49,35,53,83,-108,-46,-9,-9,-81,78,107,105,-21,-116,-42,-120,32,45,-27,4,-91,-110,-95,-58,-64,126,27,100,27,-67,-66,-72,-47,9,-107,52,85,-85,-47,-10,-61,110,10,75,-47,0}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{33,71,88,48,29,-68,-35,50,89,126,72,-10,-109,-50,-109,53,54,-16,-56,65,93,41,5,-86,-7,-92,-122,127,5,3,2,-17,-60,-77,-1,-83,120,72,47,19,-9,-33,-92,-47,53,-44,-11,-19,113,22,112,14,-85,-122,-85,-51,14,-120,39,64,-128,-60,-27,-3,97,7,52,-2,29,-70,-125,-70,-33,38,87,112,114,-12,-107,-6,92,112,9,73,13,-86,-125,106,-119,46,11,38,67,-84,-61,-27,-20,96,57,25,-14,28,-67,-110,-71,-34,51,86,114,117,-13,-108,-7,80,111,8,81,12,-83,-107,-87,-50,41,70,98,99,-29,-124,-58,-128,-39,44,-99,60,93,-68,-39,-2,-56,118,19,124,19,-73,-107,90}, 193) +
                com.pp.gossiphub.Guard.d(new byte[]{-113,41,5,-30,-53,45,123,45,20,-29,-47,-28,-89,103,87,41,60,27,-67,-102,-5,-69,125,24,30,50,-75,-100,-127,-99,126,68,102,73,-83,76,109,112,-23,-114,-7,-122,35,14,35,69,-128,-64,-103,-10,93,126,59,78,-39,-8,-111,-63,-107,51,52,50,87,-66,15,-82,-53,45,75,109,110,-24,-127,-39,-123,34,29,-18,-63,65,123,30,20,56,-69,90,127,107,55,114,48,2,-6,-47,-76,-48,70,106,109,-116,45,47,41,78,-104,-58,-30,-17,-93,66,103,80,31,-72,-126,-68,-35,34,89,127,112,-10,-109,-53,83,114,23,105,15,-88,-127,-84,-52,13,73,109,67,12}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{-43,-13,-38,-68,-111,48,73,-90,-51,-22,-49,106,14,73,7,-96,-115,100,-125,36,36,32,120,115,-3,-102,-12,-102,63,6,55,80,-128,-44,-11,-52,113,22,70,14,-85,-124,-85,-51,4,72,97,121,-27,-125,-60,66,-58,-59,-46,-83,-35,32,6,122,77,-88,-121,-10,21,-78,-96,114,52,-2,-54,-68,-118,117,11,118,84,-88,-108,-10,-43,36,-61,-28,-47,96,57,0,61,90,-115,-38,-2,-7,119,16,125,20,-74,-106}, 53),
                com.pp.gossiphub.Guard.d(new byte[]{-105,-117,108,86,97,45,16,-6,-40,-4,-97,127,77,61,20,-30,-48,-80,-45,-16,-79,-60,79,-65,-128,-72,-118,122,9,41,18,-14,-54,-28,-111,103,82,37,43,68,-105}, 197) +
                com.pp.gossiphub.Guard.d(new byte[]{88,-90,-121,-110,-124,116,3,101,46,-16,-6,-48,-3,-84,119,91,32,88,-48,-41,-72,-111,96,18,2,21,-5,-38,-92,-126,108,89,110,72,-26,-56,-95,-60,119,87,51,14,95,-15,-37,-70,-37,123,76,44,24,-69,-39,-69,-108,123,95,112,64,-82,-34,-69,-126,126,74,32,71,-25,-58,-89,-116,119,79,52,113,116}, 105) +
                com.pp.gossiphub.Guard.d(new byte[]{-123,-8,-43,64,82,34,81,-73,-3,-85,-98,105,95,106,45,-19,-47,-81,-122,97,3,100,65,-63,-5,-98,-108,-72,59,18,11,23,-8,-62,-4,-45,51,80,52,28,-32,-39,-19,-104,100,10,62,1,-9,-61,-27,-128,98,86,32,76,95,-33,-39,-4,-78,94,25,126,87,-46,-48,-94,-102,113,84,112,38,-54,-125,-58}, 183) +
                com.pp.gossiphub.Guard.d(new byte[]{24,100,73,-61,-62,-93,-107,36,100,39,12,-13,-65,-126,-32,-36,47,10,105,88,-79,-106,-112,-102,118,64,54,9,-81,-110,-16,-52,56,26,121,72,-18,-56,-27,-118,102,85,97,1,28,-3,-46,-87,-107,110,23}, 43))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{-29,-93,-123,39,123,39,8,-14,-123,-21,-61,84,72,50,43,11,-4,-48,-5,-73,118,92,50,86,119,52,71,-46,-15,-106,-1,-114,42,45,43,76,-106,8,-89,-64,30,68,101,92,-31,-121,-93,-66,-37,34,-101,58,95,-73,-41,-15,-14,116,21,127,17,-74,-111,-82,-53,32,75,109,110,40,-57,-32,-43,100,5,125,1,-90,-89,-34,-6,-5,123,28,70,-40,-9,-112,-64,-108,53,2,49,86,-93,-50,-22,-21,107,12,97,-46,13}, 173) +
                com.pp.gossiphub.Guard.d(new byte[]{117,19,116,-36,49,23,0,30,-24,-62,-21,-70,101,73,62,70,-62,-59,-82,-121,114,0,108,59,9,-24,-46,-76,-98,107,16,118,-105,18,33,-14,17,-74,-72,-82,-54,11,75,108,71,-24,-128,-63,-123,34,19,-30,1,-90,-102,-34,-5,-29,123,29,82,-40,-9,-112,-19,-108,53,12,49,86,-120,-50,-21,-60,-90,74,111,111,-25,-128,-19,68,99,4,109,0,89,-74,-35,-5,-10,122,31,127,-41,-10,-109,-63,-109,52,1,48,72,-119,13,-84,-51,34,73,110,67,-26,-126,-59,-125,36,9,-32,63,88,-127,-36,-3,-59,121,30,121,22,-78,-77,-77,-44,22,80,105,92,45,-52,-19,-52,105,14,120,6,-93,-116,-93,-57,37,-86}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{100,4,106,-49,32,56,113,45,25,-11,-102,-98,-105,120,81,57,17,-77,-13,-75,-125,47,103,9,75,-85,72,79,122,39,116,32,23,-26,-42,-31,-127,-101,104,88,46,15,-13,-54,-79,-103,113,21,29,55,-78,81,118,117,-18,-117,-14,-117,44,3,40,64,-121,-59,-30,-53,98,4,100,-43}, 132) +
                com.pp.gossiphub.Guard.d(new byte[]{-11,-109,-6,92,-79,-105,-116,-126,104,77,57,74,-51,-55,-77,-121,37,2,99,33,-32,-61,-41,-69,-35,52,117,53,23,-75,-27,-71,-102,96,26,117,81,112,9,98,13,-86,-107,106,78,-57,-41,-93,-117,36,100,35,12,-27,-65,-1,-83,-116,59,115,55,30,-8,-111,-11,20,-75,-105,-79,-41,8,78,107,121,-21,-115,-50,72,-44,-46,-86,-106,98,69,36,64,82,-96,-99,-97,-105,127,88,42,87,-46,-44,-96,-110,50,-47,-10,-55,110,11,115,11,-84,-127,-88,-62,34,-81}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-1,90,-77,-28,-72,-126,123,91,44,0,-85,-21,-71,-104,39,14,19,41,-52,-15,-18,-74,-81,118,82,50,30,-75,-11,-83,-101,99,87,59,11,-69,-111,48,73,-73,-51,-22,-39,106,14,79,-57,-26,-125,-45,-125,37,38,32,121,80,61,-36,-3,-17,121,31,90,22,-77,-122,-77,-43,26,80,105,70,45,-52,-19,-53,105,14,120,6,-93,-106,-93,-60,62,64,25,65,-35,-4,-99,-49,-103,62,7,54,82,-109,19,-78,-41,56,79,104,73,-20,-116,-53,-119,46,15,-26,5,-94,-74,-94,-58,13,127,24,111,28,-68,-79,-71,-34,63,-106,53,82,-65,-46,-9,-50,111,8,101,12,-83,-108,-87,-50,47,-122,-19,4,-91,-118,-95,-58,-37,126,26,93,27,-68,-111,120,62,-46,-107,52,85,-72,-47,-10,-47,110,11,96,11,-83,-82,-88,-63,46,-116,36,70,-90}, 23),
                com.pp.gossiphub.Guard.d(new byte[]{-99,-99,127,29,29,1,-30,-40,-21,-59,41,126,46,20,-15,-47,-94,-114,33,109,80,58,24,-68,89,90,109,56,127,57,2,-76,-57,-67,-47,98,74,61,8,-8,-117,-67,-128,124,79,41,16,-16,-125,-112,-114,111,107,4,87}, 211) +
                com.pp.gossiphub.Guard.d(new byte[]{108,82,-69,-99,-106,-120,114,88,117,36,-1,-45,-88,-48,72,79,32,9,-8,-118,-102,-115,115,82,44,10,-28,-47,-26,-64,-46,32,29,40,14,-24,-41,-8,-104,112,83,116,18,-25,-59,-65,-62,98,66,43,2,-28,-119,-25,-57,118,76,39,8,-94,-57,-78,-70,-115,117,28,28,23,-8,-47,-69,-40,31}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-37,52,20,29,1,-11,-63,-18,-86,99,68,45,5,-19,-121,-121,-127,119,3,11,37,-89,-65,-109,-29,-36,111,91,41,88,-80,-28,-80,-121,118,70,113,17,-21,-40,-88,-98,127,67,58,1,-23,-63,-27,-83,71,5,111,106}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{-90,-102,-13,-90,112,64,111,73,-50,-64,-82,-117,123,8,6,8,-31,-42,-84,-117,101,15,91,63,9,-3,-100,-6,-101,125,91,57,2,-76,-104,-14,-42,95,95,43,3,-84,-20,-85,-124,109,7,7,21,-12,-125,-117,-113,102,112,25,125,81,-91,-102,-118,-116,120,68,52,19,-10,-110,-4,-50,47,109,33,9,-22,-40,-23,-84,102,82,36,74,-119}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{64,-67,-110,-98,-98,47,120,36,30,-1,-33,-88,-124,39,103,53,20,-16,-126,-23,-74,-78,81,110,115,45,-54,-47,-73,-103,115,26,24,6,-2,-60,-78,-128,118,4,96,75,-8,-52,-27,-124,106,74,42,10,-20,-58,-32,-72,-105,107,89,40,90,-8,-104,-79,-124,112,71,59,82,-57,-39,-67,-102,120,77,39,74,-51,-51,-79,-113,102,65,99,43,-59,-114}, 116)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,101,28,-68,-73,-71,-34,8,86,114,121,-13,-108,-2,-112,41,16,45,74,-108,-54,-17,-42,103,0,125,-34,35,112,46,15,11,-66,93,122,81,-6,-98,-43,-105,48,5,52,85,-86,-47,-9,-30,110,11,104,11,-83,-88,-88,-63,34}, 159), com.pp.gossiphub.Guard.d(new byte[]{-106,-112,98,86,52,19,69,-66,-17,-77,-108,110,25,10,18,-9,-47,-83}, 197))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-76,-53,-19,-28,104,1,89,5,-93,-82,-94,-57,47,127,24,99,28,-67,-91,-71,-34,41,86,115,76,41,18,31,31,-31,-125,-97,-125,100,94,105,-120,33,1,37,66,-67,-62,-25,-54,-97,56,42,60,92,-101,-39,-2,-59,118,18,95,-45,-14,-105,-43,-113,40,5,44,76,-117,-55,-18,-33,102,3,116,3,-92,-126,96,-65,-40,8,92,125,74,-7,-97,-42,-106,51,28}, 206), com.pp.gossiphub.Guard.d(new byte[]{75,67,55,1,-31,-64,-24,-47,86,64,34,1,-29,-36,-22,-89,103,73,107,55,-21,-52,-74,-63,115,107,91,45,15,-69,-40,-68,-108,120,65}, 24)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-46,51,-99,-14,-95,124,78,55,77,-53,-54,-89,-116,123,7,-90,-61,60,67,101,102,-32,-71,-95,-67,-38,36,90,127,122,-9,-112,-19,84,115,20,71,16,-88,-81,-83,-54,57,74,110,105,-25,-128,-19}, 86), com.pp.gossiphub.Guard.d(new byte[]{94,-96,-115,-125,-101,111,71,104,55,-22,-60,-67,-61,69,64,45,58,13,-67,-17,-66,-114,109,81,57,17,-26}, 111))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-120,97,66,43,7,-17,-121,-87,-119,98,87,43,10,-26,-113,-80,-77,-97,100,18,60,27,-12,-35,-92}, 115);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{97,81,44,5,-20,-53,-82,-48}, 17) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-26,-71,-107,106,18,22,17,-30,-53,-66,-52,-21,-116,-29,-120,33,24,37,66,-112,-62,-26,-1,-97,56,3,-4,27,-68,-106,-72,-47,40,85,115,108,-14,-105,-8,-113,40,18}, 182), com.pp.gossiphub.Guard.d(new byte[]{-124,-97,115,72,112,40,-17,-64,-87,-104,42,72,56,23,-90,-53,-85,-105,34,71,47,42,16,-7}, 212)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-76,-44,58,-97,-16,-88,97,66,43,7,-17,-119,-119,-125,38,108,0,67,98,7,112,63,88,-94,-36,-3,-62,121,31,80,22,-77,-85,115,-110,55,38,47,73,-116,-52,-19,-40,105,15,70,6,-93,-116}, 84), com.pp.gossiphub.Guard.d(new byte[]{77,-80,-99,-109,-117,127,87,120,48,-7,-38,-77,-97,119,17,17,11,-3,-115,-123,-81,42,122,45,19,-14,-52,-86,-124,113}, 127))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,91,52,21,-2,-44,-78,-40,116,90,55,0,-2,-39,-85,-64,106,65,56,68,-6,-51,-77,-110,108,74,36,17,-81,-31,-5,-115,-94,76,105,19,47,-39,-12,-113}, 192));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,86,63,0,-23,-63,-87,-59,107,71,44,21,-23,-52,-96,-51,101,76,51}, 181));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{3,16,-13,-109,-69,-108,117,94,52,18,-72,-44,-70,-105,96,94,57,11,-96,-54,-95,-104}, 96), com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,104,65,34,11,-25,-49,-25,-119,105,66,55,11,-22,-58,-17,-121,-110,109,19,61,31,-23,-105,-85,-110,98,65,61,29,-11,-62,-2,-82,106,94,31,14,-2,-35,-95,-119,97,86,5,0,-10,-56,-74,-74,-118,100}, 147));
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
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-69,-109,121,95,122,56,-4,-60,-10,-38,52,99,32,24,-26,-50,-83,-108,44,120,47,29,-4,-50,-88,-126,119,3,111,95,-96,-53,-33,-83,-36,60,104,60,11,-14,-62,-11,-107,119,68,52,2,-5,-57,-66,-123,101,77,105,33,-61,-127}, 160));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-112,-20,-63,82,122,77,56,8,-69,-2,-68,-114,126,85,48,84,-75,-110,-112,-108,47,103,9,76,-93,-8,-90,-121,115,15}, 163)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{3,3,-27,-121,-101,-121,104,82,127,68,-64,-50,-92,-127,-115,62,18,29,21,-2,-53,-73,-98,114,26,48,18,-26,-48,-16,-96,96,65,53}, 77) : tr(com.pp.gossiphub.Guard.d(new byte[]{83,117,88,62,15,15,3,-24,-39,-91,-128,108,8,34,4,-16,-62,-30,1,-90,-118,-34,-6,-15,123,28,118,24,-79,-120,-75,-46,37,-110,49,86,-102,-50,-22,-31,107,12,123,8,-95,-103,-91,-62,43,-126,-23,-82,-112,112,16,14,20,-11,-51,-15}, 179), com.pp.gossiphub.Guard.d(new byte[]{80,-84,-127,-125,-77,-101,124,78,123,85,-40,-42,-77,-124,122,93,55,93,-11,-47,-69,-113,45,111,42,9,-31,-51,-25,-50,75,75,45,79,-45,-49,-48,-86,-44}, 99))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{-53,-45,-89,-113,32,88,95,48,25,-69,-5,-87,-120,55,127,59,18,-4,-110,-7,-93,123,65,63,13,-20,-49,-32}, 132) : tr(com.pp.gossiphub.Guard.d(new byte[]{122,30,114,-39,54,-43,-14,-28,114,22,87,15,-88,-125,108,42,-6,-39,-24,-82,104,67,43,67,-81,-97,-32,-100,-110,120,93,41,90,-35,-39,-93,-105,53,-44,-11,-44,113,22,112,14,-85,-124}, 154), com.pp.gossiphub.Guard.d(new byte[]{9,114,91,-43,-55,-67,-103,54,114,53,30,-9,-111,-111,-97,126,13,5,5,-20,-58,-24,-54,56,5,7,15,-25,-64,-78,-1,-70,124,72,58}, 61))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-92,-115,100,67,38,88}, 137) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-16,-6,-48,-72,-104,59}, 97) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{61,125,43,10,-71,-15,-71,-112,122,20,126,76,-79,-28,-82,-98,45,127,63,5,-5,-55,-96,-125,37,9,125,66,-62,-52,-38,-65,-113,60,127,59,13,-7}, 29));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-63,-107,51,52,50,87,-66,15,-82,-53,11,75,108,65,-24,-127,-2,-123,35,46,34,71,-97,-1,-104,-17,92,123,28,76,24,-79,-122,-75,-46,45,-110,49,86,-89,-50,-22,-21,107,12,78}, 24), com.pp.gossiphub.Guard.d(new byte[]{-42,-64,-78,-72,-101,105,28,60,27,-12,-35,-9,-104,122,64,115,27,-1,-61,-69,-113,97,64,46,14}, 130)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,110,1,-90,-73,-34,-6,-15,123,28,126,-40,-9,-112,-64,-108,53,2,49,87,-114,-50,-21,-60}, 132), com.pp.gossiphub.Guard.d(new byte[]{-53,-53,-87,-106,97}, 136)));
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
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-26,-73,-110,124,95,57,1,-23,-115,-83,-120,105,76,59,20,-17,-57,-88,-122,34,70,33,50,27,-67,-38,-76,-106,125,93,37,5,-75,-100,-99,-99,127,29,29,1,-30,-40,-30,-60,39,6}, 181));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{104,21,-31,-57,-94,-112,101,15,126,48,25,-18,-44,-77,-99,55,83,55,1,-11,-100}, 71) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{78,-13,-21,-47,-81,-99,124,95,118,29,-6,-61,-71,-107,103,87,53,95,-65,-127,-116,-126,111,88,38,1,-29,-119,-95,-123,119,67,110}, 97) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{-30,-105,-68,75,21,16,22,-2,-44,-92,-118,106,13}, 185)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{25,62,30,-6,-48,-89,-45,123,95,112,46,-32,-55,-66,-124,99,77,103,3,-25,-47,-91,-51,8}, 57));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{22,37,-59,-20,-122,-75,39,104,42,68,-30,-63,-94,-123,-116,109,84,62,23,-1,-103,-67,-113,98,80,38,29,-13,-35,-16,-119,103,65,41,24,-86,-127,-119,-119,98,87,43,10,-26,-127,-15,-18,-43,61,83,41,90,-8,-44,-91,-109,116,80,42,82,-14,-36,-86,-113,99,5,101,96}, 77));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{43,-63,-21,-107,-72,86,10,29,9,-9,-122,-30,-85,115,71,47,64,56,-1,-48,-71,-37,91,73,40,87,-33,-37,-78,-100,50,28,110,79,-51,-63,-87,-118,120,9,12,6,-14,-60,-29,-61,36,1,103,13,27,-18,-39,-81,-38,88,92,36,86,-36,-16,-12,-36}, 112));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-116,44,114,80,49,9,-68,91,124,108,-8,-112,-37,-107,50,1,50,87,-81,-49,-24,-59,108,13,76,9,-82,-115,102,-123,34,27,34,71,-82,-1,-103,-48,-100,61,16,57,94,-65,-42,-14,-7,115,20,121,-47,47,-50,-21,-29,107,12,101,8,-95,-104,-91,-62,51,-126,-128,-112,-113,62,116,50,29,-11,-103,56,81,-77,-43,-13,-12,114,23,69,15,-87,-86,108,40,-26,-52,-87,-107,38,97,37,23,-29,-127,32,121,88,-3,-102,-28,-102,63,16}, 164), com.pp.gossiphub.Guard.d(new byte[]{1,13,-27,-2,-48,-88,-116,59,94,54,22,-14,-105,-11,-70,124,69,113,4,-18,-34,-19,-83,123,90,105,33,-23,-64,-86,-60,46,28,97,35,19,-5,-36,-82,-37,94,88,44,22}, 66))));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,21,36,69,-67,-63,-26,-25,-98,58,59,59,92,-122,24,-73,-48,44,84,117,104,-15,-105,-62,-114,43,55,43,77,-114,6,105,72}, 103), com.pp.gossiphub.Guard.d(new byte[]{125,43,30,-23,-33,-66,-128,102,64,102,44,-64,-48,-20,-49,46}, 47)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-36,-90,-119,111,75,35,67,-16,-50,-81,-85,-34,126,80,62,27,-9,-51,-89,-40,59,26}, 138));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-93,-118,108,82,59,90,-10,-38,-68,-34,99,90}, 156), com.pp.gossiphub.Guard.d(new byte[]{127,28,-9,-34,-72,-114,103,6,48,5,-17,-53,-21,-112,119}, 80), com.pp.gossiphub.Guard.d(new byte[]{74,-9,-63,-85,-113,47,108,75}, 101), com.pp.gossiphub.Guard.d(new byte[]{87,-28,-61,-6,-106,122,92,126,3,-6}, 120),
                com.pp.gossiphub.Guard.d(new byte[]{48,72,56,18,-1,-43,-85,-41,117,95,59,91,-32,-57}, 31), com.pp.gossiphub.Guard.d(new byte[]{-93,-49,-85,-99,105,8,39,1,-26,-116,-87,-110,117,48,92,52,18,-76,-55,-84}, 140), com.pp.gossiphub.Guard.d(new byte[]{-123,-83,-119,115,71,106,5,-25,-64,-18,-127,-113,49,95,53,21,-75,-54,-83}, 170), com.pp.gossiphub.Guard.d(new byte[]{-73,-106}, 196)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{60,27}, 79);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{12,-21}, 127).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{-79,-98,125,1,35,8,-2,-52,-81,-114,105,74,35,22,-86,-60,-83,-110,115,118,78,53,29,-23,-40,-74,-118}, 210);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-117,-3,-34,115}, 174), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{-29,-103,-74,45,8}, 179) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{25,87}, 62) +
                com.pp.gossiphub.Guard.d(new byte[]{-97,-75,88,113,12,40,-74,-115}, 209) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{99,105}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{100,12,63,-40,-18,-128,-68,62,5}, 42) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{-74,-70}, 145) +
                com.pp.gossiphub.Guard.d(new byte[]{42,7,-87,-50,-88,-108,102,65,110,17,-11,-49,-49,-2,-33,56,107,17,62,-70,-105,-24,-38,112,86,36,94,-2,-38,-94,-127,44,25,116,79,-71,-83}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{45,17,-69,-39,-75,-99,118,68,117,86,-73,-30,-102,-73,45,14,115,67,-17,-49,-65,-57,105,83,41,8,-93,-112,-1,-58,-50,20}, 93) +
                com.pp.gossiphub.Guard.d(new byte[]{90,42,70,-88,-42,-91,-62,35,15,76,58,30,-3,-55,-66,-42,89,89,50,7,-5,-38,-74,-34,116,78,58,12,-93,-113,-102,-94,79,5,102,71,-85,-48,-74,-114,114,126,89,56,83,-2,-41,-84,-108,118,66,48,16,-68,-126,-2,-79,97,74,63,3,-30,-50,-26,-116,102,82,36,75,-89,-14,-118,-89,-35,62,15,98,84,-2,-36,-82,-40,120,64,56,31,-104}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{10,-19,-59,-93,-53,45,114,7,44,-37,-123,-121,-113,103,64,50,58,26,-67,-37,-70,-105,124,24,51,23,-31,-43,-13,-44,49,31,14,0,-23,-34,-92,-125,109,7,35,7,-15,-59,-28,-24}, 111) +
                com.pp.gossiphub.Guard.d(new byte[]{-60,-32,-100,-70,76,108,2,121,82,-8,-38,-82,-104,55,83,55,1,-11,-100,-79,-98,125,1,41,2,-29,-52,-90,-116,38,70,40,1,-10,-52,-85,-123,46,120,83,46,83,-24,-46,-72,-118,114,82,10,4,-31,-41,-73,-125,32,79,41,5,-17,-11,-70,-115,115,82,44,10,-28,-47,-17,-104,-110,114,26,86}, 133) +
                com.pp.gossiphub.Guard.d(new byte[]{-68,-110,51,105,113,93,-23,-114,-17,-56,74,110,22,48,-54,-22,-25,-60,94,25,97,20,23,-5,-45,-42}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{-11,-44,96,87,53,80,-94,-57,-19,-50,120,5,21,64,-23,-57,-88,-127,62,126,99,1,27,-9,-39,-125,-112,127,64,4,85,-51,-21,-22,-82,56,15,12,70,-43,-13,-16,-74,32,6,20,86,-94,-21,-127,-76,93,96,4,112,92,-67,-98,-1,-69,93,103,15,59,-39,-106,-13,-64,47,31,43,11,-5,-125,-91,-97,101,68,103,26,-7,-124,-73,-112,116,69,53}, 213) +
                com.pp.gossiphub.Guard.d(new byte[]{97,64,30,-13,-99,-70,-108,104,90,61,90,-27,-63,-69,-125,50,82,63,2,-96,-54,-93,-124,109,69,45,73,-25,-53,-96,-111,109,72,36,113,25,-16,-49,-5,-60,54,92,50,0,-70,-38,-90,-98,125,16,125,80,-85,-99,-63}, 65) +
                com.pp.gossiphub.Guard.d(new byte[]{104,71,-29,-58,-84,-116,34,3,27,16,53,-64,-100,-119,-107,109,89,35,19,-15,-108,-110,-106,49,121,11,78,-96,-110,-21,-50,71,109,16,57,-60,-32,-31,-24}, 72) +
                com.pp.gossiphub.Guard.d(new byte[]{86,62,2,-11,-91}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{-32,-1,-101,126,84,52,90,-66,-29,-98,-72,83,123,14,82,-48,-44,-17,-89,73,12,45,3,-27,-51,-25,-120,106,80,99,18,-13,-59,-52,-69,-109,104,27,35,28,-20,-112,-36}, 192) +
                com.pp.gossiphub.Guard.d(new byte[]{-54,-94,-32}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{104,30,50,-91,-109,-2,-110,113,71,34,3,-1,-33,-18,-97,99,5,40,28,-31,-53,-94,-53,114,70,48,18,-23,-16,-48,-13,-113,127,81,121,74,-87,-103,-79,-111,101,29,63,5,-29,-62,-28,-26}, 59) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-101,-80,92,10,113,90,-16,-46,-90,-112,63,92,55,30,-8,-50,-89,-58,125,84,35,23,-9,-116,-14,-50,115,122,74,41,21,-11,-35,-86,-89,100,69,52,29,-9,-100,-87,-99,99,9,71}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{7,-21,-116,-112,-54,36,78,103,68,-95,-9,-112,-93,72,100,29,126,32,-68,-99,-4,-39,127,69,51,5,-76,-98,-93,-47,50,95,47,14,-25,-54,-83,-116,53,123,100,65,-44,-24,-123,-67,34,61,30,127,88,-56,-23,-104,-79,83,20,117,70,-83,-99,-75,-107,121,1,35,25,-25,-58,-14,-56,115,78,32,10,-119}, 110) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-49,125,72,40,75,-89,-64,-24,-59,41,1,20,40,-59,-114,-77,-16,-120,124,80,46,31,-92,-28,-11,-83,75,104,113,47,-69,-20,-19,-63,123,77,39,31,-20,-107,-101,-60,33,106,6,53,-34,-24,-6,-122,-95,62,20,120,89,-70,-109,-123,-90,85,122,22,83,-80,-99,-16,-62,104,78,60,70,-26,-46,-86,-119,36,95,62,65,-12,-19,-53,-72,-10}, 208) +
                com.pp.gossiphub.Guard.d(new byte[]{25,120,18,-11,-35,-69,-45,48,106,31,36,-45,-115,-98,-124,126,72,60,2,-30,-123,-76,-122,112,12,33,47,14,-67,-17,-120,-69,80,124,119,91,-85,-108,-9,-68,84,103,16,38,-56,-12,-23,-32}, 57) +
                com.pp.gossiphub.Guard.d(new byte[]{-20,-60,-82,-128,37,127,99,79,-17,-128,-99,-6,-82,88,112,120,89,-59,-105,-16,-45,52,104,114,83,-76,-4,-118,-90,46,11,103,5,-19,-121,-12,-48,36,126,98,83,-66,-80,-38,-72,-118,52,84,44,20,-5,-115,-11,-128,123,87,63,122}, 137) +
                com.pp.gossiphub.Guard.d(new byte[]{111,78,-2,-55,-65,-98,96,70,32,21,-91,-44,-74,-106,33,83,90,61,8,-18,-34,-6,-104,118,83,36,26,-3,-41,-115,-104,116,15,108,73,-62,-18,-99,-74,64,98,30,71,-92,-111,-4,-50,100,122,72,114,18,-18,-42,-75,-14}, 79) +
                com.pp.gossiphub.Guard.d(new byte[]{0,31,59,30,-12,-44,-6,-37,67,120,29,40,-76,-26,-94,-107,113,91,43,9,-84,-54,-92,-115,122,72,47,1,-37,-54,-90,-63,45,33,30,121,50,-34,-19,-122,-80,82,110,119,126}, 32) +
                com.pp.gossiphub.Guard.d(new byte[]{-40,-80,-120,127,51}, 189) +
                com.pp.gossiphub.Guard.d(new byte[]{100,67,-25,-62,-88,-80,-34,58,103,18,52,-33,-9,-118,-42,90,90,115,51,-1,-44,-67,-127,100,72,107,82,-94,-124,-25,-125,107,87,54,16,-28,-128,-17,-78,-100,101,27,29,24,-11,-46,-91,-43,125,64,114,2,-7,-56,-96,-120,104,11,37,28,-4,-121,-78,-118,107,4,72}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{-17,-63,-51}, 137) +
                com.pp.gossiphub.Guard.d(new byte[]{73,40,2,-26,-120,-32,-94,74,106,6,61,-45,-27,-20,-101,-87,59,49}, 44);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-6,-107}, 215), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{97,17,48,-69,-128}, 36)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{51,-25,-58,-68,-128,43,16}, 118)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{20,32,-64,-24,-109,-71,79,122,13,51}, 80));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-26,-74,-127,116,68,111,42,-24,-38,-94,-119,108,8,97,70,-60,-64,-29,-85,69,0,23,12,18,-13,-49,-13}, 180)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{109,49,18,-24,-101,-69,-102,123,82,37,6,-76,-43,-77,-104,124,74,42,77,-92,-52,-72,-120,102,83,102,54,-47,-125,-78,-124,114,114,87,46,15,-14,-43,-73,-47}, 63) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-53,-20,-63,104,1,98,5,-93,-94,-94,-57,40,-65,94,123,93,-5,-100,-26,-104,49,27,53,82,-83,-46,-9,-9,111,8,117,-61,-21,-116,-52,-120,32,43,37,66,-84,-62,-25,-34,-97,56,28,-4,27,-68,-65,-72,-47,17,85,114,82,-14,-105,-17,79,110,11,116,11,-83,-82,-88,-63,25,-123,36,69,-69,-63,-25,-64,-98,58,59,59,92,-126,-40,-16,-15,-76,-108,-125,-98,112,73,111,41,-20,-63,-82,-103,41,-56,-31,-34,101,2,125,2,-89,-89,-33,-8,-43,-79,91,124,127,-8,-111,-33,-107,50,44,-14,17,-74,-70,-82,-53,60,75,109,110,40,-57,-32,-14,100,4,69,1,-90,-79,30,-67,-38,13,90,126,121,-9,-112,-25,-108,52,51,49,86,-89}, 43),
                            com.pp.gossiphub.Guard.d(new byte[]{-44,-61,-75,-100,102,13,5,47,-7,-119,-87,-105,118,73,45,6,-26,-128,-32,-116,-105,122,82,123,21,-20,-52,-9,-90,121,85,42,82,-42,-47,-94,-117,126,12,109,74,-27,-55,-78,-120,102,76,99,5,-32,-51,-38}, 146))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-27,-108,52,51,49,86,-112,14,-83,-54,33,74,111,86,-25,-128,-11,-124,37,12,33,70,64,-2,-101,-22,-101,60,17,-8,23,-80,-109,-76,-43,45,81,118,71,46,-51,-22,-57,106,15,118,-57,-26,-125,-10,-125,36,54,-32,63,88,-69,-36,-4,-3,121,30,65,22,-78,-75,-77,-44,57}, 23), com.pp.gossiphub.Guard.d(new byte[]{-55,-33,-83,-123,126,9,26,8,-23,-47,-28,-109,103,83,45,54,13,-18,-43,-76,-108,57,30,119,4,-16,-64,-95,-117}, 142))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-128,-112,-113,62,84,47,91,-7,-52,-86,-123,115,91,32,31,-21,-111,-91,-127,106,72,62,75,-25,-56,-95,-119,114,64,42,2,-20,-62,-91,-15,-34,77,80,62,27,-22,-35,-9,-107,125,81,48,25,-79,-46,-82,-115,102,12,56,5,-26,-58,-23}, 193) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-30,-30,-113,101,104,30,40,12,-1,-37,-83,-99,55,95,38,84,-31,-41,-96,-123,102,92,40,8,-85,-34,-90,-56,100,73,43,16,-22,-52,-76,-123,-33,107,78,53,21,-3,-103,-120,-89,54,121,28,35,-68}, 163);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{107,33,20,-94,-58,-95,-78,-101,61,27}, 37) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-28,-62,39,0,90,48,26,-11,-43,-65,-39,109,71,50,20,-32,-42,-95,-47,113,93,43,77,-2,-50,-85,-115,113,6}, 195);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-22,-111,54,17,46,75,-68,-53,-19,-28,104,1,107,5,-94,-99,-94,-57,48,-65,94,123,82,-5,-99,-34,-104,49,49,53,82,-69,-46,-9,-17,111,9,74,12,-83,-126,-87,-49,0,70,99,76,-29,-123,-52,-128,-39,38,-99,60,93,-128,-39,-2,-55,118,19,102,19,-75,-80}, 20), com.pp.gossiphub.Guard.d(new byte[]{-31,-76,-126,121,75,63,76,-58,-53,-96,-122,115,67,43,5,-19,-63,-92,-64,-66,125,73,53,13,-1}, 178))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-38,-71,-56,110,85,101,7,-10,-48,-77,-123,-111,106,81,37,91,-17,-41,-68,-110,100,21,57,18,-5,-33,-92,-118,96,76,34,8,-17,-121,-24,-73,106,64,37,16,-25,-127,-93,-73,-101,126,87,123,24,-8,-37,-68,-42,102,91,60,28,-65}, 139) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{91,69,53,15,-70,-8,-88,-121}, 30), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{12,4,-9,-65,-21,-83,-104,122,78,60,88,-59,-45,-76,-112,106,19}, 66));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-102,-7,-40,-11,-88,-63,84,-77,-110,-89}, 186) + newVer + com.pp.gossiphub.Guard.d(new byte[]{93,-76,-7,-81,-112,116,83,118}, 125) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-116,41,106,-85,8,9,3,-14,-124,-109,-125,117,67,87}, 172) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{16,108}, 48) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-42,-56,-34,-86,-38,111,27,20,28,-17,-105,-65,-101,52,103,58,24,-29,-113,-101,-99,104,74,62,12}, 129)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{-10,-72,-116,114,69,33,84,-12,-45,-68,-107,124,2,109,5,-26,-38,-69,-121,113,67,40,1,-19,-42,-78,-64,-39,62,78,57,24,-17,-53,-79,-125,111,21,33,3,-10,-48,-92,-118,125,13,37,5,-23,-59,-67,-125,99,65,106}, 186));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{62,-79,-14,51,-112,-127,-117,122,12,12,11,-28,-51,-3,-58}, 52)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-72,118,80,38}, 169), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{-30,-100,123,117,37,0,-9,-7,-92,-108,104,13,17,48,32,-46,-11,-116,-92,76,8,118,22,-26,-34}, 205);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{82,90,35,29,-2,-34,-79,-117}, 22)), 0xFF4F46E5, 0xFF7C3AED, null);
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
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,36,68,101,92,-31,-122,-74,-66,-37,52,91,124,75,-8,-112,-35,-107,50,18,-14,17,-74,-99,-82,-53,51,75,108,107,-24,-127,-45,69,100,5,104,1,-90,-95,-34,-5,-17,123,29,70,24,-79,-120,117,-108,53,29,49,86,-79,-50,-22,-13,107,12,97,8,-95,-103}, 71), com.pp.gossiphub.Guard.d(new byte[]{-6,-78,-117,117,86,54,25,-13,-106,-128,-90,95,18,36,30,-18,-40,-84,-123,103,75,43,4,-30}, 190))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-21,-118,-39,84,127,6,85,-63,-61,-74,-112,100,74,110,56,-34,-25}, 187), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-33,-44,-86,-112,125,83,119,85,-37,-61,-73,-97,48,70,32,77,-49,-61,-72,-122,101,66,105,39,-10,-52,-75,-110,101,109,30,41,19,-69,-34,-74,-113,121,90,58,21,-9,-120,-37}, 156) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{120,53,9,-15,-46,-78,-44}, 59)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-122,-13,18,-73,-126,-81,-56,50,76,109,104,-23,-114,-46,70,101,2,86,2,-89,-118,-33,-8,-62,-68,91,124,64,-8,-112,-55,-107,51,52,50,87,-117,-49,-23,-22,-83,-117,42,79,-92,-57,-31,-24,100,5,114,1,-90,-95,-34,-5,-11,123,28,69,24,-79,-120,-75,-46,35,82,118,119,47,-50,-21,-58,107,13,78,8,-95,-98,-91,-61,14,66,103,127,-33,-2,-101,-55,-101,60,9,56,80,-111,21,-76,-43,21,81,118,71,-18,-117,-12,-117,45,36,40,65,-103,-59,-30,-47,-94,65,102,74,30,-69,-116,-69,-35,24,88,113,94}, 149), com.pp.gossiphub.Guard.d(new byte[]{-54,-123,-10,-96,70,127,114,18,-1,-33,-89,-120,104,10,106,57,-23,-44,-78,-128,36,74,44,65,-30,-19,-47,-86,-113,126,72,121,12,-8,-106,-68,-102,96,70,48,28,-29}, 152))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{50,-1,-33,-73,-51,89,121,6}, 113)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-100,-76,87,16,2,11,-29,-39}, 211) : com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-118,120,93,104,42,-29,-53,-79}, 173);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-40,115,20,121,16,-88,-93,-83,-54,44,-118,41,78,-110,-58,-29,-44,99,4,101,0,88,-103,29,-68,-35,5,89,127,122,-10,-109,-5,-109,52,15,48,73,-92}, 54), com.pp.gossiphub.Guard.d(new byte[]{32,-14,-62,-15,-124,96,14,14,0,-28,-39,-84}, 116)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-7,-98,-4,-106,50,57,51,84,-93,-48,-24,-27,109,10,84,10,-81,-105,-89,-64,7,-124,35,68,-81,-64,-104,-39,-99,58,19,58,94,-103}, 25), com.pp.gossiphub.Guard.d(new byte[]{-105,-100,96,79,57,76,-58,-49,-89,-99}, 209));
        int sCol = running ? 0xFFDC2626 : 0xFF047857;
        styleActionBoxTile(homeMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
        styleActionBoxTile(detailMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
    }

    private void toggleFloatingFromHome() {
        if (OverlayService.isRunning) {
            stopService(new Intent(this, OverlayService.class));
            OverlayService.isRunning = false;
            refreshMenuToggleTiles();
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-2,-108,52,63,49,86,-67,-50,-22,-25,107,12,86,8,-95,-103,-91,-62,1,-126,33,70,81,-2,-102,-37,-101,60,17,56,80,-105,21,-76,-43,62,81,118,71,-18,-118,-63,-117,44,14,-24,7,-96,-100,-92,-60,29,65,103,88,30,-69,-89,-69,-35,30}, 23), com.pp.gossiphub.Guard.d(new byte[]{36,-19,-49,-34,-86,-108,114,92,122,52,-3,-39,-93,-43,91,117,20}, 98))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{7,-21,-38,-68,-72,97,68,41,6,-35,-56,-92}, 107), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-54,-72,-126,116,64,58,29,-1}, 184), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-104,5,43,-9,-77,123,85,49,30,-12,-44}, 122), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{110,90,59,25,-7,-33}, 32), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{118,60,22,-15,-38,-71,-127,105,3,98,69}, 53), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-27,-108,52,51,49,86,-112,14,-83,-54,24,-118,41,78,-85,-58,-30,-27,99,4,121,0,88,-109,-35,-6,-28,-70,89,126,112,-10,-109,-54,-109,53,60,48,73,-110,-51,-22,-44,106,15,96,-57,-26,-125,-34,-125,37,38,32,121,107,61,-36,-3,-61,121,30,77,22,-78,-71,-77,-44,10,80,104,105,35,2,101}, 23), com.pp.gossiphub.Guard.d(new byte[]{-120,-126,108,75,44,15,-21,-61,-29,-80,110,79,75,126,91,-68,-7,-75,-106,107,67,118,52,-9,-48,-73,-126,99,1,96,67}, 203)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{126,3,-10,-35,-71,-119,102,5,43,1,-23,-119,-74,-111}, 81), com.pp.gossiphub.Guard.d(new byte[]{4,57,16,-5,-45,-93,-120,43,91,32,8,-18,-80,-51,-88}, 43), com.pp.gossiphub.Guard.d(new byte[]{-24,-107,103,77,45,77,-14,-43}, 199), com.pp.gossiphub.Guard.d(new byte[]{80,-19,-56,-13,-103,115,87,119,4,-29}, 127),
                com.pp.gossiphub.Guard.d(new byte[]{69,-1,-51,-87,-126,106,86,108,0,-24,-50,-112,-83,-120}, 106), com.pp.gossiphub.Guard.d(new byte[]{-76,-34,-72,-116,118,25,52,16,-15,-99,-70,-125,122,1,47,5,-27,-123,-70,-99}, 155), com.pp.gossiphub.Guard.d(new byte[]{-31,-119,109,95,43,70,-23,-61,-92,-54,101,83,109,3,-23,-15,-111,-82,-119}, 206), com.pp.gossiphub.Guard.d(new byte[]{17,-12}, 98)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{64,39}, 51);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-37,-78}, 168).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-120,42,78,39,19,-25,-6,-39,-68,-111,126,73,119,31,-8,-59,-90,-99,99,90,48,2,-19,-63,-65}, 167);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-46,-81,-120,115,73,48,22,-28,-41,-69,-127}, 158))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{61,23,-87,-111,-96,-122,106,66,42,75}, 84) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{-16,-82,105,74,35,69,-8,-33,-30,-111,105,123,81,59,92}, 202) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-95,-125,61,5,52,10,-26,-50,-90,-1}, 200) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-90,-55}, 139), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-48,-68,-54,38}, 154));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{40,-9,-103}, 116))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{-91,-39,-70,-120,101}, 138)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{45,-12,-124}, 113))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{67,40,1}, 46));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{13,-32,-56,-89,-125,103,77}, 110));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{99,71}, 17))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-41,-56,-32,-78,-16,-77,-101,103,91,41}, 53), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{126,52,21,-22,-52,-9,-77,123,83,58,28,-12,-112,-99,-117,108,72,50,75}, 60)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{-96,-3,19,-65,-20,-88,-110,117,83,55,31}, 66), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-22,-90,-121,101,0,109,49,18,-24,-108,-116,-76}, 164), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, com.pp.gossiphub.Guard.d(new byte[]{79,83,52,14,-71,-41,-91,-42,67,93,33,6,-28,-47,-93,-50,64,77,56,30,-20,-38,-24,-80,72,107,16,66,-87,-14,-48,-79,-119,60,116,20,80,-72,-39,-77,-112,112,86,54}, 29)));
                    Intent mi = getPackageManager().getLaunchIntentForPackage(com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-101,97,93,38,4,-30,-57,-65,-110,40,72,37,4,-21,-46,-85}, 115));
                    if (mi != null) {
                        mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(mi);
                    }
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-63,-96,-80,98,69,60,52,-26,-64,-85}, 177), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{55,23,-25,-64,-84,-85,-106,66,84,50,30,-4,-25,-75,-125,119,86,63,23}, 68), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-54,-56,-92,-70,-60,61,115,21}, 130)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{27,27,-11,-43}, 83)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{31,57,-47,-14,-108,-39,77,121,26,58,-41,-8,-105,-75}, 94)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{59,-35,-11,-98,-72}, 122)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,22,35,68,-106,-64,-103,-39,-99,58,19,-6,25,-66,-99,-74,-46,25,83,116,65,-16,-120,-47,-115,43,32,42,79,-108,-57,-32,-51}, 102), com.pp.gossiphub.Guard.d(new byte[]{-102,-102,115,90,60,81,-62,-54,-65,-104,101,89,47,13}, 214)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{87,117,30,49,-39}, 27)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{113,46,66,-48}, 147) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{30,26,29,-10,-33}, 62) : com.pp.gossiphub.Guard.d(new byte[]{89,-33,-42,-69,-112,103}, 121)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-89,-25,-122,-80,74,116,4}, 135)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,80,31,-72,-126,-68,-35,59,89,126,72,-10,-109,-6,83,114,23,69,15,-88,-99,-84,-52,11,73,110,79}, 162), com.pp.gossiphub.Guard.d(new byte[]{112,36,4,26,-5,-48,-4,-80,127,64}, 34))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,20,35,68,-66,-64,-103,-1,-99,58,4,58,95,-74}, 102), com.pp.gossiphub.Guard.d(new byte[]{8,60,-36,-14,-109,-72}, 90))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,106,-4,-100,-35,-103,62,25,-10,21,-78,-127,-78,-41,46,79,104,106,-20,-115,-14,-119,47,32,38,67,-84,-61,-27,-20,96,57,6,-3,28,-67,-87,121,-104,49,24,53,83,-108,-46,-10,-17,111,8,115,12,-83,-116}, 191), com.pp.gossiphub.Guard.d(new byte[]{57,-19,-43,-21,-94,101,78,39,65,-52,-10,-35,-72,-110,104,95,42}, 105))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-113,-113,-82,88,98,28,44}, 175));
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
                com.pp.gossiphub.Guard.d(new byte[]{-128,1,2,-97,-97,-98,127,84,47,23,-20,-115,-10,-43}, 98) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{118,51,112,-47,84,74,56,4,-17,-50,-22,-96,76,29,102,69}, 148) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{19,122}, 51) + tr(com.pp.gossiphub.Guard.d(new byte[]{126,26,123,-42,-6,-97,-7,-105,48,10,52,85,-65,-47,-10,-47,110,11,75,11,-84,-111,104,-121,32,23,36,69,-105,-63,-26,-2}, 158), com.pp.gossiphub.Guard.d(new byte[]{-74,-117,-127,-127,117,75,34,5,95,-46,-46,-65,-112,127,93}, 135)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,39,32,121,84,-3,-102,-13,-102,63,6,55,80,-91,20,-77,-44,20,80,104,99,-19,-118,-28,-118,47,22,39,64,-112,-60,-28,-17,97,6,32,62,91,-93,-37,-4,-44,-72,87,112,98,-12,-108,-43,-111,54,1,-18,13,-86,-72,106,-119,46,9,38,66,-125,-61,-27,-2,96,57,0,61,90,-67,0}, 99), com.pp.gossiphub.Guard.d(new byte[]{105,32,27,-1,-116,-118,-119,125,65,49,3,-91,-29,-94,-113,100,83,31,120,93,-39,-61,-86,-112,106,78,108}, 48))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{41,78,-120,-58,-29,-14,99,4,105,0,88,-107,29,-68,-35,15,89,127,124,-10,-109,-4,-109,53,58,-16,15,-88,-70,-84,-52,13,73,110,73,-26,-126,-61,-125,36,17,-32,63,88,-81,-36,-3,-60,121,30,80,22,-77,-116,-77,-43,22,80,105,70,-19,-117,-58,-118,47,16,-25,6,-93,-95,-93,-59,12,64,25,113,29,-70,-123,-70,-33,13,87,113,120,-12,-107,-51,-111,54,16,46,75,-95,11,-86,-49,32,71,97,98,-28,-123,-59,-127,37,59,-76,61,90,-77,-38,-1,-57,119,16,79,20,-76,-75,113,87,111,8,125,12,-83,-107,-87,-50,38,70,99,91,-29,-124,-17,64,-97,56,40,60,92,-111,-39,-2,-42,-79,-107,52,85,-99,17,-80,-55,20,77,106,85,-22,-113,-30,71,102,3,98,3,-92,-98,-96,-7,-42,-67,92,125,127,-7,-98,-14,-106,51,24,51,84,-81,16,8,15,-32,-55,-72,-54,-23,-114,-30,-122,34,35,35,68,-108,-64,-104,-39,93,124,29,77,25,-65,-80,-74,-45,58,-109,50,87,-74,-49,-23,-22,108,13,92,9,-81,-96,102,-123,34,54,34,71,-65,-1,-104,-11,-100,60,59,57,94,-65,-42,-16,-48}, 201),
                    com.pp.gossiphub.Guard.d(new byte[]{108,46,64,30,-3,-55,-75,-115,127,25,63,22,-5,-48,-12,-97,123,82,53,1,-3,-56,-65,-53,101,71,104,30,-23,-48,-74,-61,99,66,35,48,11,-13,-56,-5,-125,124,76,121,124,-63,-43,-93,-46,54,98,42,10,-24,-55,-90,-54,66,77,62,65,-91,-58,-90,-114,110,87,31,49,15,-68,-39,-88,-106,111,68,51,85,-45,-46,-65,-108,99,15,58,12,-18,-117,-66,-122,40,70,37,17,-19,-43,-93,-107,101,49}, 34))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,98,17,-74,-112,-82,-53,45,75,108,86,-24,-127,-24,69,100,5,87,1,-89,-108,-34,-5,-35}, 148), com.pp.gossiphub.Guard.d(new byte[]{-57,-47,-73,-105,116,93,111,37,-24,-43}, 149))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,71,1,-89,-110,-34,-5,-45,123,28,103,24,-79,-105,-75,-46,61,82,119,79,-17,-120,-27}, 132), com.pp.gossiphub.Guard.d(new byte[]{113,43,3,-28,-62}, 48))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-87,-60,-27,-54,97,7,50,62,91,-69}, 199), com.pp.gossiphub.Guard.d(new byte[]{-123,-119,107,80,39}, 198)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{36,0,-18,-53,-81,-65,-117,123,81,57,28,-24,-40,-75}, 69), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-81,-76,100,72,37,2}, 142), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-87,-74,97,67,25,17,-21,-56,-89,-113}, 140), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-101,109,65,52,0,-9,-53,-99,-107,111,116,91,51}, 109), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{122,89,58,39,-29,-39,-66,-111,125,109,52,8,-1}, 27), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-35,-72}, 166);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{36,3,-20,-59,-32,-73,-103}, 67), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{44,3,-4}, 71), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-102,113,73,77,59,14,-61,-38,-82}, 195), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{56,14,-24,-40,-84,-98,121,91,11,23,-13,-56,-93}, 92), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{53,16,-26,-40,-90,-118}, 84), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{20,-17,-28,-65,-127,104,94,36,16,-16}, 125), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-102,-3,-102,62,39,55,80,-85,20,-77,-44,4,80,105,94,-19,-117,-52,74,105,14,65,6,-93,-77,-93,-59,6,-128,95,120,79,-4,-99,-51,-103,62,48,54,83,-68,19,-78,-41,5,79,104,93,-20,-116,-53,-119,46,15}, 29), com.pp.gossiphub.Guard.d(new byte[]{12,23,-1,-40,-85,-110,54,89,59,20,-5,-33,-16,-119,103,95,63,31,-92}, 92)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,87,-26,-125,-5,-125,36,0,32,121,65,-3,-102,-11,90,121,30,64,22,-77,-117,-77,-44,58,80,105,113,55,12}, 169), com.pp.gossiphub.Guard.d(new byte[]{99,53,11,-21,-56,-95,-53,77,64,46,19,-68,-123}, 49)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-110,-60,-27,-35,97,6,20,62,91,-125,27,-70,-33,13,87,113,117,52,-45,-12,-63,112,9,113,13,-86,-118,-86,-49,55,71,96,75,36,-61,-28,-12,96,57,14,61,91,-102,-38,-1,-48}, 199), com.pp.gossiphub.Guard.d(new byte[]{70,86,54,20,-11,-62,-18,-86,101,77,62,73,-61,-62,-65}, 20)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,39,39,64,-112,-60,-27,-3,97,6,0,-2,29,-70,-82,-70,-34,19,87,112,84,52,-45,-12,-41,112,9,113,13,-85,-76,-86,-50,15,-121,38,66,-93,-61,-28,-2,96,57,1,-3,28,-67,-83,-71,-33,16,86,115,90,51,-46,-9,-10,111,8,103,12,-83,-126,-87,-50,57,70,99,84,35,-62,-25,-27,-97,57,48,60,93,-75,-39,-2,-55,118,19,65,19,-76,-113,-80,-55,7,77,106,67,-22,-114,-59,-121,32,58,36,68,-123,1,-96,-7,-8,125,26,115,26,-65,-118,-73,-48,0,-108,51,84,-88,-48,-23,-62,109,11,76,10,-84,-116}, 106),
                com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-69,-103,118,95,115,19,-79,-41,-82,-125,104,12,39,3,-22,-51,-87,-107,96,4,39,11,-13,-59,-36,-86,-111,101,27,53,23,-20,-40,-10,-116,123,70,32,81,-15,-52,-83,-126,121,69,62,71}, 153)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{104,-59,-59,-55,-73,-98,121,1,122}, 98) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{-52,-63,-67,-107}, 143));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-60,-6,-56,-76,-97,126,26,16,60}, 128), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-16,-74,-124,120,83,42,78,-60,-24,-21,-119,102,88,46,3,-31,-123}, 180)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{103,6,57,-36,-29,-1,-87,72,119,22,64,-44,-13,-110,-79,37,127,30,61,-36}, 55));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,101,8,-95,-104,-91,-62,39,66,103,95,31,-72,-113}, 139), com.pp.gossiphub.Guard.d(new byte[]{-6,-71,-103,117,80,56}, 185)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-48,-97,56,2,60,93,-69,-39,-2,-56,118,19,122,-45,-14,-105,-57,-113,40,18,44,77,-95,-55,-18,-8}, 34), com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-71,-103,126,87,121,63,-2,-48,-95}, 159)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,59,66,103,64,31,-72,-126,-68,-35,15,-103,56,81,-90,-43,-14,-52,114,23,113,15,-88,-110,-84,-51,36,-119,40,65,-109,-59,-29,-24,98,7,97,-1,30,-69,-102,-69,-36,38,88,113,94,-11,-111,-9}, 69), com.pp.gossiphub.Guard.d(new byte[]{-53,-61,-72,-114,120,9,41,71,-16,-60,-88,-118,102,1,50,58,26,-8,-39,-74,-38,114,93,46,88}, 142))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-59,116,21,109,17,-74,-114,-82,-53,51,75,108,71,40,-57,-32,-36,100,5,88,1,-89,-110,-34,-5,-25,123,29,94,-42,57,24}, 55), com.pp.gossiphub.Guard.d(new byte[]{101,51,17,-15,-42,-65,-104,126,72,96,67,-94}, 55)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,22,37,66,-68,-62,-25,-63,-97,56,2,60,93,-76,25,-72,-47,1,85,114,76,-14,-105,-5,-113,40,50}, 104), com.pp.gossiphub.Guard.d(new byte[]{-99,-117,105,73,46,7,-87,-17,-82,-128,113}, 207)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{112,19,44,-63,-8,-126,-65,85,109,13,49,-49,-26,-127,-68,78,110,3,20,59,-39}, 49).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-112,-124,100,122,91,48,92,-3,-37,-80,-108,114,82}, 194) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,6,51,84,-81,-48,-23,-23,109,10,115,10,-82,-81,-89,-64,45,68,100,111,-31,-122,-121,126,-99,58,19,58,95,-89,-41,-16,-47,116,20,85,-47,-16,-119,-53,-115,43,38,42,79,-89,-57,-32,-37,100,5,99,1,-90,-79,-34,-5,-61,123,28,113,24,-79,-93,-75,-45,20,-110,49,86,-95,-50,-22,-21,107,12,113,8,-96,-95,-91,-62,31,-126,33,70,89,-2,-101,-29,-101,60,17,-8,-33,66,80,56,22,-11,-61,-79,-126,39}, 118), com.pp.gossiphub.Guard.d(new byte[]{-44,-41,-91,-48,68,75,52,76,105,42,107,-56,68,73,43,16,-30,-63,-75,-64,-66,122,80,53,21,-70,-111,-116,-110,122,80,51,1,-13,-36,-7}, 147))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{77,62,29,-9,-33,-127}, 62), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{31,-24,-53,-91,-115,94}, 108), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{66,102,71,-33,-2,-101,-6,-101,60,6,56,81,-66,21,-76,-43,23,81,119,98,-18,-117,-29,-117,44,23,40,65,-109,-59,-29,-18,98,7,120,63,89,-102,-36,-3,-62}, 162), com.pp.gossiphub.Guard.d(new byte[]{-113,-3,-72,122,67,121,57,-12,-43,-80,-121,96}, 190)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{64,-97,56,27,60,93,-91,-39,-2,-33,-74,85,114,118,-14,-106,-35,-113,40,2,44,77,-76,-55,-18,-14,102,2,73,3,-92,-103,-96,-8,-7,125,26,99}, 96), com.pp.gossiphub.Guard.d(new byte[]{97,36,30,-25,-50,-4,-70,121,90,61,4,-27}, 65)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,0,49,86,-79,-50,-21,-21,107,12,98,8,-95,-71,-91,-62,61,66,103,103,31,-72,-109,124,83,122,31,94,23,-80,-99,-76,-43,32,81,118,80,-18,-117,-30,-117,44,22,40,65,-103,-59,-29,-28,98,7,97,-1,30,-69,-102,-69,-36,38,88,113,94,60}, 116), com.pp.gossiphub.Guard.d(new byte[]{-118,-116,98,70,54,8,-19,-6,-98,-11,-87,117,86,48,21,-2,-62,-80,-112,51,118,48,9,-4,-121}, 198))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,34,38,66,-119,-61,-28,-50,96,57,0,61,90,-114,-38,-2,-11,119,16,74,20,-75,-115,-79,-42,34,-114,45,74,-71,-54,-17,-42,103,0,66,4,-91,-102,-95,-57,-8,126,27,116,27,-67,-76,-72,-47,46}, 105), com.pp.gossiphub.Guard.d(new byte[]{-38,-39,-83,-111,97,83,117,56,-6,-47,-76,-98,124,75}, 155)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{66,103,78,31,-71,-70,-68,-36,5,89,126,73,-10,-109,-14,83,114,23,102,15,-87,-86,-84,-51,61,-109,-24}, 162), com.pp.gossiphub.Guard.d(new byte[]{-33,-55,-85,-113,97,4,54,12,-11,-55,-45,-28,-35}, 137)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-36,86,119,20,88,-18,-49,-84,-115}, 190), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,118,-30,-122,-53,-65,-40,53,92,124,113,57,-40,-15,-40,117,19,84,18,-74,-81,-81,-56,51,76,109,76,41,-56,-31,-48,101,3,68,2,-89,-105,31,-66,-37,37,91,124,106,-8,-112,-55,-107,50,13,50,87,-96,15,-82,-53,40,75,108,87,-24,-127,-10,-123,34,28,34,71,-106,63,-34,-5,-44,123,29,94,24,-79,-79}, 165), com.pp.gossiphub.Guard.d(new byte[]{121,51,3,-15,-63,-14,-108,104,95,39,31,-23,-40,-22,-122,102,7,63,10,-15,-47,-30,-125,111,106,80,57,92,-1,-33,-81,-111,116,83}, 55));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-23,125,26,100,26,-65,-109,-73,-48,10,-108,51,84,-95,-48,-23,-47,109,10,106,10,-81,-105,-89,-64,43,-124,35,68,-71,-64,-103,-11,-99,58,9,-5}, 64), com.pp.gossiphub.Guard.d(new byte[]{-63,-20,-126,-73,34,116,14,19,49,-34,-9,-98,-66}, 134)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,54,79,104,83,-20,-115,-6,-119,47,38,38,67,-89,2,98,-127,38,16,94,123,107,-5,-100,-26,-104,48,41,53,83,-108,18,-79,-42,32,78,107,82,-21,-116,-31}, 82), com.pp.gossiphub.Guard.d(new byte[]{-28,-77,-122,113,78,45,58,94,127,60,121,-38,90,87,57,2,-4,-38,-90,-105}, 165)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{94,50,13,-12,-38}, 63), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-34,-92,-98,104,92,46,9,-21,-3}, 172), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-7,-59,-67,-119,115,79,42,10,-37}, 139), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-26,-41,-78,-98,116,104}, 149), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{89,42,9,-21,-61,-100}, 42), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-53,-73,-125,119,65,61,28,-4,-24}, 185), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-120,100,66,30}, 171), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{95,40,11,-27,-51,-98}, 44), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{-33,-72,-120,102,84,42,4,-16,-54,-83,-113,89}, 171), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{125,14,-2,-53,-84,-111,101,83,38,84,-61,-30,-15,-68,71,126,109,57,-5,-50,-88,-100,98,6,109,38,-10,-53,-83,-124,-33,104}, 93) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{127,90,-68}, 84), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{43,-29,-51,-87,-122,108,8,1,10,-22,-59,-73,-117,111,71,31,26,20,-17,-53,-74,-104,97,23,48,28,-26,-64,-90,-48}, 110));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-91,-107,112,89,48,23,-22,-108}, 213) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,85,-14,-106,-49,-113,40,19,-20,11,-84,-68,-88,-63,54,69,99,100,34,-63,-26,-39,-98,59,43,59,93,-98,24,-73,-48,39,84,117,101,-15,-106,-56,-114,43,4,-21,10,-81,-67,-89,-64,53,68,100,99,-31,-122,-105}, 181), com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-66,-101,106,93,119,26,-6,-45,-70,-100,49,86,38,28,-2,-40,-27}, 157)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,20,37,66,-67,-62,-25,-25,-97,56,5,60,92,-99,-39,-2,-33,118,18,89,19,-76,-119,112,-113,40,55,44,76,-115,-55,-18,-14,-90,69,98,90,-30,-121,-38,-65,-39,16,92,125,97,-7,-97,-48,88,-69,-102}, 104), com.pp.gossiphub.Guard.d(new byte[]{-112,-128,118,74,36,24,-23,-15,-39,-3,-112,114,89,60,22,-28,-45,-5,-38,61}, 198)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{19,57,-49,-27,-100,-86,69}, 93).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{109,10,68,10,-81,-81,103,-122,35,51,35,69,-122,-64,-103,-16,-99,59,60,58,95,-88,23,-74,-45,58,83,117,118,-16,-120,-47,-115,42,21,42,79,-82,7,-90,-61,50,67,101,102,-32,-71,-119,125,-100,61,22,57,94,-87,22,-75,-46,21,82,119,88,-17,-120,-1,-116,45,63,-23,8,-95,-114,-91,-61,4,66,103,103,31,-69,-103}, 141), com.pp.gossiphub.Guard.d(new byte[]{85,80,61,10,-82,-63,-91,-120,111,71,59,2,-90,-64,-68,-109,107,83,37,59,94,-14,-50,-5,-108,118,76,119,23,-10,-64,-70,-124,116,30}, 18)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-53,-71,-119,115,95,49,18,-14,-22,-77,-110,127,84}, 189), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-48,-96,-106,106,68,40,5,27,-63,-38,-67,-106,127,102,44,30,-30,-39,-79}, 166), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-6,-50,-72,-128,110,78,35,1,-37,-60,-93,-116,101,64,78,54,27}, 140), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-89,-66,-109,120,99,50,30}, 192), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{94,57,26,-13,-22,-96,-102,102,93,53}, 57), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{59,26,-9,-36,-121,-121,125,82}, 92), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{82,-1,-33,-69,-50,107,67,62,4,-19,-119}, 114));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-24,-95,-125,106,94,32,6,-32,-122,-120,-127,109,87,97,51,11,-1,-49,-88,-98,126,24}, 174)));
        }
    }
}
