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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{27,125,73,-52,-62,-91,-59,54,19,112,87}, 43));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-96,-104,-18,-87,105,72,106,91,-72,-107,-16}, 144));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{-9,-105,-71,59,103,27,60,-58}, 185).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{123,27,61,-65,-29,-97,-96,90}, 53) : com.pp.gossiphub.Guard.d(new byte[]{-36,-30,-125,-65}, 142);
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : com.pp.gossiphub.Guard.d(new byte[]{76,-84,-102,-99,-99,116,22,103,68,-95,-124}, 124);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{-75,-98,99,92,39,29,-28,-54,-72,-117,103,85}, 210);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{127,56,5,-26,-35,-93,-46,89,81,61,12,-30,-34}, 56);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-89,-116,111,15,45,58,12,-6,-39,-68,-101,116,93,36,88,-14,-37,-96,-127,120,64,39,15,-1,-50,-92,-104}, 196);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{-44,-13,-30,-83,72,79,30,-65,-4,57,-102,-104,-101,99,95,35,17,-77,-1,-66,-108,47,126,44,2,-18,-58}, 132);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{122,8,41,-47}, 40);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{90,-92,-103}, 107);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{-13,-44,-92,-118,112,78,32,20,22,-15,-45,-124}, 135),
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
                    .setTitle(com.pp.gossiphub.Guard.d(new byte[]{10,29,-12,-61,-89,-99,103,75,113,38,-22,-36,-92,-118,98,73,40,28,-18,-55,-85}, 89))
                    .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-28,-66,-114,108,65,41,75,-2,-58,-24,-111,99,87,45,5,-5,-127,-95,-81,-114,61,85,53,14,-4,-33,-91,-97,97,77,125,82,-63,-36,-86,-113,126,73,107,14,-26,-33,-87,-118,106,69,39,66,-32,-50,-37,-2,-108,114,72,46,24,-12,-37,-10,-127,124,86,114,30,-10,-55,-89,-114,101,74,38,73,-40,-9,-26,-87,76,115,98,32,-48,-44,-112}, 177))
                    .setCancelable(false)
                    .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{-40,-60,-78,-114}, 157), (d, w) -> finish())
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{7,38,-75,-8,-101,-94}, 87));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{19,4}, 51) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,-116,97,78,106,43,-25,-56,-75,-111,97,81,98,50,-11,-10,-54,-72}, 206));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{96,56,25,-16,28,-67,-101,-71,-34,40,86,115,89,-13,-108,-17,-112,41,41,45,74,-77,10,-87,-50,63,70,98,101,-29,-124,-15,-128,-39,11,93,123,118,-6,-97,-17,-105,48,10,52,85,-74}, 128), com.pp.gossiphub.Guard.d(new byte[]{-31,-62,74,104,26,34,-55,-20,-24,-76,67,102,17,49,-57,-27}, 208))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-114,-124,110,68,46,21,-19}, 203) : com.pp.gossiphub.Guard.d(new byte[]{-114,43,0,43,76,-73,-56,-31,-28,101,2,113,2,-89,-98}, 110)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{49,29}, 84) : com.pp.gossiphub.Guard.d(new byte[]{5,-24}, 103);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{41,23,-10,-6,-88,-126,108,70}, 72), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{102,5,84,-33,-6,-127}, 54));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-105}, 134));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,103,20,-75,-91,-79,-42,8,78,107,68,43,-54,-17,-3,103,0,117,4,-92,-93,-95,-58,-41,-66,93,122,126,-6,-97,-3,-105,48,25,52,85,-84,17,-80,-55,38,77,106,79,-22,-114,-55,-121,32,13,-28,3,-92,-92,-96,-8,-13,125,26,116,26,-65,-122,-73,-48,0,84,117,76,-15,-106,-58,-114,43,4,43,77,-124,-56,-31,-7,-91,68,101,116,-31,-121,-66,-66,-37,46,91,125,120,-8,-111,-2}, 151), com.pp.gossiphub.Guard.d(new byte[]{64,91,54,30,-81,-57,-93,-52,100,88,105,11,-11,-61,-92,-112,102,2,32,64,17,-5,-54,-4,-102,121,90,55,2,-8,-63}, 19)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{80,104,73,45,-52,-19,-53,105,14,120,6,-93,-119,-93,-60,63,64,25,89,29,-70,-125}, 176), com.pp.gossiphub.Guard.d(new byte[]{-96,-112,-117,-85,91,101,8,47}, 145)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,122,7,-96,-78,-92,-59,5,65,102,119}, 138), com.pp.gossiphub.Guard.d(new byte[]{-101,-114,97,75,100,42,-20}, 200)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,105,0,89,-70,-35,-5,-6,122,31,112,-41,-10,-109,-47,-109,53,60,48,73,-95,-51,-22,-43,106,15,93,7,-96,-101,-92,-59,11,65,102,119,30,-70,-79,-69,-36,6}, 131), com.pp.gossiphub.Guard.d(new byte[]{50,-30,-54,-81,-103,105,11,11,10,-21,-56,-77,-117,112}, 113)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{120,17,80,21,-78,-103,-78,-41,56,79,104,83,-20,-115,-6,73,104,1,110,5,-94,-99,-94,-57,46}, 152), com.pp.gossiphub.Guard.d(new byte[]{33,-19,-48,-78,-115,97,102,30,19,29,-10,-33}, 101)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{-95,-51,101,15,96,30,18,-8,-60}, 196));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,82,20,-75,-100,-79,-41,8,78,107,107,-21,-116,-5}, 151), com.pp.gossiphub.Guard.d(new byte[]{-113,-124,105,78,42,69,-59,-57,-90,-109,101,108,77}, 202)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{66,42,7,-20,-24,-96,-117,100,77,47,76,-30,-49,-46}, 44));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-94,-57,-32,-37,100,5,122,1,-90,-116,-34,-6,-29,123,28,103,24,-79,-122,-75,-45,30,82,119,81}, 202), com.pp.gossiphub.Guard.d(new byte[]{-122,-108,103,64,37,30,-30,-53}, 214)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-63,-62,-61,98,31,28,63,124,-71,-40,-39,-38,117,54,119,22,-109,-112,-77,-16,45,76,77,78}, 35));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,41,66,103,94,31,-72,-123,-68,-35,9,89,127,104,-10,-109,-22,-109,52,1,48,72,-125,-51,-22,-54,-86,73,110,79,-26,-125,-5,-125,36,23,32,120,115,-3,-102,-63,-102,63,7,55,80,-79,20,-77,-44,4,80,105,94,-19,-117,-54,-118,47,0}, 69), com.pp.gossiphub.Guard.d(new byte[]{-124,-119,107,66,42,16,-20,-128,-17,-65,-114,111,76,53,11,-4}, 199)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{77,78,79,-18,-85,-24,-117,8,5,36,101,-90,-63,-62,-61,98,31,28,63,124,-71,-40,-39,-38}, 175));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,103,-31,-121,-78,-66,-37,51,91,124,71,-8,-111,-61,-107,50,13,50,87,-103,-49,-24,-59,108,12,71,9,-82,-72,102,-123,34,7,34,70,-120,-1,-104,-19,-100,61,5,-7,24,-79,-93,-75,-46,35,82,118,113,-17,-120,-27,76,105,44,91}, 164), com.pp.gossiphub.Guard.d(new byte[]{-58,-42,-90,-125,117,69,31,31,30,-1,-44,-81,-105,108,23,112,85,-40,-36,-79,-102,48,107,43,27,-27,-56,-81,-55,-22,-95,-44}, 133))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,43,88,113,97,-11,-110,-44,-110,55,24,-17,14,-85,-71,-85,-52,57,72,96,103,-27,-126,-21,66,99,38,45}, 91), com.pp.gossiphub.Guard.d(new byte[]{21,12,-29,-51,-30,-88,110,63,-36,-37,-18}, 70))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-63,120,17,118,21,-78,-116,-78,-41,5,-113,46,75,-117,-53,-20,-57,104,0,65,5,-94,-92,-94,-57,50,-65,94,123,115,-5,-100,-11,-104,49,52,-11,20,-75,-104,-79,-42,49,78,107,84,-21,-116,-38,-120,32,57,37,66,-67,-62,-25,-48,-97,57,48,60,93,-69,25,-72,-47,48,85,114,76,-14,-105,-8}, 59), com.pp.gossiphub.Guard.d(new byte[]{14,17,-7,-38,-87,-100,56,82,56,1,-15,-63,-14,-112,48,89,47,1,-27,-49,-22,-116,101,70,47,9,-92,-62,-84,-123,32,111,95,46,15,-20,-43,-85,-100,57}, 94))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{106,15,98,7,-96,-101,-92,-59,58,65,102,76,30,-70,-93,-69,-36,39,88,113,70,-11,-109,-34,-110,55,17,-17,14,-85,-71,-85,-52,39,72,97,76,-27,-126,-42,-126,38,45,95,120,74,-4,-100,-35,89,120,16,122,-43,-12,-107,-41,-111,54,58,46,74,-127,-53,-20,-34,104,1,118,5,-93,-92,-94,-57,48,-65,94,123,69,-5,-100,-3,-104,48,49,-11,20,-75,-117,-79,-42,35,78,106,107}, 138), com.pp.gossiphub.Guard.d(new byte[]{-10,-92,-105,112,85,46,18,27,-66,-48,-87,-120,110,25,58,18,-74,-44,-96,-45,126,84,49,28,-6,-115,-6,-53,105,65,41,21,-25,-58,-80,-122,112,82,110}, 166))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-96,-7,-44,125,26,101,26,-65,-128,-73,-48,6,84,116,109,-15,-106,-15,-114,43,28,43,77,-124,-56,-31,-57,-91,68,101,68,-31,-121,-66,-66,-37,3,91,125,114,56,-41,-16,-37,116,20,85,17,-74,-99,-82,-54,11,75,108,65,-24,-127,-7}, 64), com.pp.gossiphub.Guard.d(new byte[]{-3,-83,-104,121,94,39,21,-30,-42,-28,-121,109,1,46,48,10,-67,-47,-70,-114,122,80,121}, 173))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,53,47,73,-128,-52,-19,-59,105,14,121,6,-93,-79,-93,-60,63,64,25,87,29,-70,-109,-70,-34,21,87,112,106,52,-45,-12,-43,112,8,70,13,-86,-101,-86,-49,55,-121,38,67,-67,-61,-28,-5,96,56,51,61,90,-128,-38,-2,-1,-71,-104,-5}, 114), com.pp.gossiphub.Guard.d(new byte[]{121,43,29,-10,-62,-68,-102,116,18,48,19,-20,-63,-72,-126,127,4,103,70}, 58))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-46,-97,56,42,60,93,-99,-39,-2,-33,-74,85,114,74,-14,-105,-54,-113,41,32,44,77,-111,-55,-17,-32,-88,-117,-22}, 34), com.pp.gossiphub.Guard.d(new byte[]{-61,-58,-87,-125,101,69,45,73,-31,-55,-24,-53,42}, 144)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{63,-24,-56,-77,-97,119,76,62,21,-12,-64,-70,-99,127,16,41,15,-28,-64,-82,-114}, 126) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-65,-122,-73,-48,28,84,117,90,-15,-105,-62,-114,43,51,-21,10,-81,-102,-89,-64,18,68,101,101,-31,-122,-105,126,-99,58,46,58,95,-88,-41,-16,-53,116,21,98,-47,-16,-119,-28,-115,42,27,-22,9,-82,-115,-90,-62,9,67,100,81,-32,-72,-75,-67,-38,58,90,127,70,-9,-112,-64,-108,52,63,49,86,-112,14,-83,-54,30,74,110,99,-25,-128,-28,68,99,4,113,0,89,-95,-35,-6,-38,122,31,103,23,-80,-101,116,-109,52,36,48,73,-66,-51,-21,-20,-86,73,110,72,-26,-126,-61,-125,36,52,32,120,117,-3,-102,-13,-102,62,51,-9,22,-77,-93,-77,-43,22,80,105,64,45,-52,-19,-17,105,15,74,6,-93,-117,-93,-60,63,64,25,75,29,-69,-74,-70,-33,7,87,112,74,-12,-107,-1,81,112,9,91,13,-86,-101,-86,-49,44,71,97,98,36,-61,-28,-53,96,57,0,61,90,-85,-38,-1,-44,119,17,82,20,-75,-102,-79,-43,43}, 41),
                com.pp.gossiphub.Guard.d(new byte[]{24,30,-29,-45,-89,-44,96,91,54,30,-26,-64,-86,-52,98,68,101,72,-11,-61,-95,-127,102,79,97,1,95,-18,-49,-77,-97,111,90,44,87,-3,-48,-83,-45,102,94,112,14,-19,-39,-91,-99,107,93,45,71,-1,-54,-79,-111,34,70,33,50,27,-67,-48,-78,-103,124,86,36,19,-69}, 89)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-69,-36,51,88,112,123,-11,-110,-29,-110,55,20,47,72,-78,-52,-19,-11,105,14,120,-58,-27,-126,-58,-126,38,45,95,120,82,-4,-99,-28,-103,62,34,54,83,-86,-45,-12,-8,112,9,102,13,-85,-90,-86,-49,23,-121,38,66,-93,-61,-28,-2,96,57,1,-3,28,-67,-101,-71,-34,40,86,115,89,-13,-108,-17,-112,41,41,45,74,-77,-54,-18,-17,-89,70,99,86,-29,-124,-44,64,-97,56,24,60,93,-92,-39,-2,-30,118,19,120,19,-75,-74,112,-115,14,57,-20,11,-84,-84,-88,-63,46,69,99,110,-30,-121,-17,127,-98,59,23,59,93,-110,-40,-15,-34,117,19,84,-46,-15,-106,-3,-114,43,59,43,76,-114,-56,-31,-50,-91,68,101,119,-31,-122,-113,-66,-37,46,91,125,126,56,-41,-16,-39,116,20,95,17,-74,-99,-82,-53,25,-117,42,79,-79,-57,-32,-55,100,4,69,1,-91,-69}, 91),
                com.pp.gossiphub.Guard.d(new byte[]{-106,-109,114,88,111,15,-18,-49,-92,-97,103,92,103,15,-10,-124,-80,-106,115,73,92,42,17,-27,-101,-74,-106,123,92,51,17,-76,-57,-67,-47,33,15,42,8,-6,-62,-87,-116,38,7,11,16,-24,-41,-85,-52,100,122,72,52,31,-2,-102,-75,-105,112,95,59,84,-6,-63,-15,-110,99,65,46,7,-18,-50,-25}, 211))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{93,122,73,-6,-97,-49,-105,48,50,52,85,-70,17,-80,-55,54,77,106,64,-22,-113,-6,93,-90}, 189), com.pp.gossiphub.Guard.d(new byte[]{108,55,26,-14,-34,-66,-39,113,89,108,85}, 63)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{16,15,94,-47,-12,-117}, 64));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{122,47}, 90) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{59,-6,-41,-68,-40,83,87,38,28,-15,-35,-80,-126,107}, 124));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{117,29,49,-48,-7,-104,-66,72}, 54)));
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
        lblLast.setText(com.pp.gossiphub.Guard.d(new byte[]{121,21,32,-58,-111,-123,-68,75,105,108,44,-53,-28,-115}, 53));
        lblLast.setTextColor(0xFF64748B);
        lblLast.setTextSize(10.5f);
        lblLast.setTypeface(Typeface.DEFAULT_BOLD);
        lblLast.setLetterSpacing(0.08f);
        lblLast.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblViewAll = new TextView(this);
        lblViewAll.setText(com.pp.gossiphub.Guard.d(new byte[]{18,30,-3,-112,-120,-113,96,73,56,74,107,40,125}, 83));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{32,-23,-53,-94,-106,104,78,88,126,57,-11,-56,-86,-107,121,78}, 102), com.pp.gossiphub.Guard.d(new byte[]{99,87,59,30,-9,-46,-76,-98,54,25,120}, 32));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{-110,-128,97,94,56,75,-49,-57,-81,-114,104,64}, 208), com.pp.gossiphub.Guard.d(new byte[]{-13,-89,-107,36,96,42,4,-29,-12}, 167));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,121,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-27,111,9,64,12,-83,-75,-87,-50,56,70,99,73,35,-62,-25,-9,-97,57,58,60,93,-76,-39,-2,-49}, 190), com.pp.gossiphub.Guard.d(new byte[]{-29,-94,-113,100,0,115,55,30,-7,-43,-87,-100,107}, 164)), com.pp.gossiphub.Guard.d(new byte[]{-10,-59,69,64,54,8,-10,-6}, 198));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{32,-20,-13,-47,-86,-36,93,86,54,25,-29,-33,-69,-109,51,118,56,3,-1,-62,-84,-107}, 97));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{47,31,-2,-41,-70,-99,124,2}, 95) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-49,126,26,93,27,-68,-90,120,-105,48,47,52,84,-107,-47,-10,-6}, 65), com.pp.gossiphub.Guard.d(new byte[]{-100,-126,99,95,106,42,-32,-62,-91,-114}, 206)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,111,2,-90,-95,-33,-8,-59,124,28,87,25,-66,-88,118,-107,50,54,50,86,-99,-49,-24,-62,108,13,116,9,-82,-78,-90,-62,9,67,100,89,-32,-72,-71,-67,-38,35}, 133), com.pp.gossiphub.Guard.d(new byte[]{-46,-64,-95,-98,120,11,11,10,-21,-62,-75,-106}, 144)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-118,47,26,39,64,-69,-60,-27,-27,97,6,7,62,90,-101,-37,-4,-47,120,16,91,21,-78,-117}, 106), com.pp.gossiphub.Guard.d(new byte[]{93,89,44,11,-29,-33,-82,-103}, 17)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,97,-13,-107,-47,80,111,8,94,-52,-21,-116,-7,-120,33,25,37,66,-94,-62,-25,-33,-97,56,19}, 182), com.pp.gossiphub.Guard.d(new byte[]{-34,-47,-86,-127,49,22,111,60,-24,-56,-82,-113,100}, 149)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-16,-90,-114,100,71,77,63,16}, 164), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-92,-59,7,65,103,82,30,-69,-109,-69,-36,39,88,113,87,-11,-110,-3,-110,55,15,47,72,-91,12,-85,-52,28,72,97,78,-27,-125,-50,-126,39,63,95,120,67,-4,-99,-49,-103,63,58,54,83,-117}, 68), com.pp.gossiphub.Guard.d(new byte[]{122,55,25,-30,-44,-73,-121,50,112,52,2,-25,-61}, 57)), 0xFF0284C7,
                v -> openAdminTelegram());
        homeMenuBox = makeActionBoxTile(
                0xFFECFDF5, 0xFF6EE7B7,
                0xFF059669, VectorIcons.ICON_POWER, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-114,124,89,108,38,-17,-57,-67}, 177), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-45,119,17,88,20,-75,-128,-79,-41,4,78,107,115,-21,-116,-10,-120,33,36,-27,4,-91,-116,-95,-57,-8,126,27,116,27,-67,-72}, 58), com.pp.gossiphub.Guard.d(new byte[]{127,52,24,-9,-63,-12,-66,119,95,37}, 57)), 0xFF047857,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,44,58,94,-97,-41,-16,-37,-76,83,116,73,-16,-119,-16,-115,42,27,42,78,-123,-57,-32,-1,-92,67,100,116,-32,-71,-114,-67,-37,26,90,127,80,57,24,123}, 125), com.pp.gossiphub.Guard.d(new byte[]{41,-4,-39,-91,-107,125,20,52,19,-4,-43,-68,-64,35,2}, 122)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{66,68,32,28,-24}, 17));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{-59,-34,-26,-87,109,65,48,0,-14,-26}, 136));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{121,30,82,22,-77,-100,-77,-44,35,80,105,80,-19,-118,-52,-118,47,0,-25,6,-93,-77,-93,-59,6,64,25,112,-35,-4,-99,-55,89,120,17,100,21,-78,-115,-78,-41,23,79,104,85,-20,-116,-51,-119,46,15,38,66,-119,-61,-28,-39,-96,127,24,101,28,-67,-123,-71,-34,14,86,114,121,-13,-108,-60,80,111,8,88,12,-83,-102,-87,-49,6,70,99,76}, 153), com.pp.gossiphub.Guard.d(new byte[]{116,63,11,-25,-125,-115,-113,108,118,80,56,92,-36,-37,-76,-99,100,22,115,84,-33,-37,-78,-107,97,93,40}, 39)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-10,-99,58,31,58,94,-103,-41,-16,-35,-76,83,116,102,-16,-120,-55,-115,42,5,-26,-55,-24,-127,-20,-123,35,46,34,71,-80,-1,-104,-29,-100,61,61,57,94,-81,22,-75,-46,0,-110,49,86,-67,-50,-21,-46,107,12,78,8,-95,-98,-91,-61,4,66,103,72,31,-71,-80,-68,-35,34,-103,56,81,-82,-43,-13,-2,114,23,79,15,-87,-96,-84,-51,37,73,110,89,-26,-125,-37,-125,36,31,32,121,70,61,-36,-3,-54,121,30,104,22,-77,-97,-77,-43,28,80,105,94,-19,-117,-52,-118,47,30,-25,6,-93,-79,-93,-60,49,64,25,122,29,-69,-68,122,-103,62,40,54,82,-103,-45,-12,-34,112,9,112,13,-86,-127,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22}, 32), com.pp.gossiphub.Guard.d(new byte[]{126,40,24,-89,-46,-86,-60,113,71,39,18,26,-19,-43,-4,-100,123,84,61,4,-70,-107,-92,-127,123,82,53,28,-82,-117,-20,-103,111,72,36,19,-17,-56,-95,-61,110,72,35,58,16,-18,-39}, 42)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{112,27,47,-61}, 35));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{45,74,-114,-54,-18,-27,103,0,106,4,-91,-100,-95,-58,-43,-66,93,122,67,-6,-98,-33,-105,48,42,52,85,-83,-47,-10,-19,110,11,116}, 205), com.pp.gossiphub.Guard.d(new byte[]{-108,-92,67,18,2,53,-37,-6,-124,-94,76,121}, 213)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{88,113,91,-11,-110,-19,-110,55,7,47,72,-77,12,100,74,-59,-55,-87,-127,112,69,36,7}, 184), com.pp.gossiphub.Guard.d(new byte[]{-36,-50,-96,-118,121,74,45,12,-88,-120,-26,5,-94,-114,-94,-57,62,127,24,106,28,-67,-124}, 144))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{96,57,18,61,90,-91,-38,-1,-6,119,16,103,20,-75,-116,113,-110,9,60,-19,-87,101,77,37,1,-12,-50}, 128) : com.pp.gossiphub.Guard.d(new byte[]{17,29,-11,-35,-71,-100,102,13,-82,-19,24,-119,40,65,-86,-59,-30,-35,98,7,66,63,88,-81,-36,-3,-60}, 84));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{25,-11}, 124) : com.pp.gossiphub.Guard.d(new byte[]{89,52}, 59);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-47,-65,-98,82,64,42,4,-18}, 176), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{63,23}, 90).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{21,18,-19,-41,-95,-119,101,123,30,41,19,-69,-1,-73,-97,123,95,38,28}, 70) : com.pp.gossiphub.Guard.d(new byte[]{79,104,65,-20,-115,-12,-119,46,37,38,67,-74,-61,-28,-33,-96,127,24,112,28,-67,-124,-71,-34,32,86,115,74,51,-46,-9,-22,111,8,115,12,-83,-104,-87,-49,6,-122,37,66,-70,-62,-26,-1,-97,57,58,60,93,-127,-39,-1,-16}, 175)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-44,119,16,107,20,-75,-80,-79,-42,61,78,107,82,43,-54,-17,-5,-89,70,99,99,-29,-124,-61,-128,-39,46,93,123,124,-6,-97,-60,-105,48,10,-12,19,-76,-98,-80,-56,9,77,106,126,-22,-114,-61,-121,32,13,36,68,-119,1,-96,-7,-58,125,26,117,26,-66,-89,119,-106,51,30,51,84,-95,-48,-23,-47,109,10,103,10,-81,-104,-89,-63,8,68,101,70,-31,-122,-105,126,-99,58,46,58,95,-88,-41,-16,-47,116,20,85,-47,-16,-119,-28,-115,42,21,42,79,-72,-57,-32,-55,100,4,69,1,-90,-73,-34,-8,-40}, 58), com.pp.gossiphub.Guard.d(new byte[]{14,11,-14,-50,-70,-112,55,84,48,0,-28,-41,-76,-98,47,107,35,11,-25,-61,-70,-128,39,0,101,38,-30,-52,-90,-116,-98,62,92,50,2,-18,-48,-75,-110,56}, 93)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-63,-87,-113,104,77,57,7,-95,64,25,75,29,-70,-117,-70,-33,42,87,113,114,52,-45,-12,-61,112,8,69,13,-86,-68,-86,-50,3,-121,38,67,-67,-61,-28,-33,96,57,57,61,90,-70,26,-71,-34,2,86,115,68,-13,-107,-48,-112,41,6}, 137), com.pp.gossiphub.Guard.d(new byte[]{-116,-118,102,68,96,25,18,-14,-35,-81,-109,119,95,119,58,-6,-45,-68,-46,126,94,111,35,-28,-62,-94,-121,96,82,34}, 196))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{26,-4,-62,-89,-119,112,75,29,9,-23,-5,-37,-126,-98,110,88,59,20,-14}, 105), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-96,-122,116,81,35,26,-27,-13,-93,-125,109,77,24,4,-16,-58,-95,-114,100}, 211), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-61,-83,-115,39,105,11,69,-93,-17,-88,-114,-106,115,84,38,30,-70,89,126,98,-10,-109,-28,-109,53,54,-16,15,-88,-97,-84,-52,1,73,110,112,-26,-126,-49,-125,36,17,-32,63,88,-127,-36,-3,-60,121,31,72,22,-77,-93,-77,-44,47,80,104,113,45,-52,-20,-64,-92,72,96,77,37,-60,-27,-50,97,6,1,62,91,-84,27,-70,-33,7,87,113,120,-12,-107,-3,-111,54,17,46,75,-90,11,-86,-49,29,71,96,85,-28,-123,-16,-127,39,24,-98,61,90,-80,-38,-1,-57,119,16,101,20,-76,-75,113,-112,41,40,45,74,-77,-54,-17,-60,103,1,66}, 139), com.pp.gossiphub.Guard.d(new byte[]{107,43,5,-27,-65,-15,-109,-35,59,110,56,8,-73,-34,-68,-112,119,87,63,80,-19,-37,-81,-114,103,79,105,9,-11,-61,-92,-60,55,15,116,24,95,-22,-46,-4,-119,127,74,44,24,-28,-48}, 35)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{2,0,-20,-62,-26,-86,66,101,98,-125,0,61,-98,-112,-107,117,83,52,17,-19,-45,-11,20,-75,-89,-79,-42,63,78,107,94,-21,-115,-50,72,103,0,110,4,-92,-81,-95,-58,-51,126,26,87,27,-68,-90,-72,-47,41,85,114,113,50,-47,-10,-35,110,10,71,11,-84,-66,-88,-64,13,-123,36,69,-92,-63,-25,-40,-98,59,42,59,92,-89,-40,-15,-38,117,19,84}, 74), com.pp.gossiphub.Guard.d(new byte[]{80,94,50,16,-76,-4,-108,-73,48,-51,-50,-49,-84,-19,-90,-122,105,83,47,11,-29,-125,-96,-108,98,125,82,56,92,-24,-50,-72,-127,100,22,35,29,-32,-37,-77,-100,106}, 24))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-123,-89,40,-57,-32,-64,100,5,124,1,-90,-118,-34,-5,-50,123,29,94,-40,-9,-112,-1,-108,52,63,49,86,-96,-50,-21,-46,107,12,97,8,-96,-95,-91,-62,49,66,102,103,-33,83,84,50,18,-9,-48,-94,-110,54,-43,-14,-23,114,23,110,15,-88,-121,-84,-51,56,73,111,96,38,-59,-30,-47,98,6,75,63,88,-118,-36,-4,-15,-71,88,113,78,-11,-109,-34,-110,55,37,47,73,-128,-52,-19,-38,105,14,120,6,-93,-116,99,-126,39,5,95,121,122,-4,-99,-49,-103,63,48,-10,21,-78,-127,-78,-42,17,79,104,120,-20,-115,-11,-119,47,56,38,66,-125,3,-94,-57,47,127,24,99,28,-67,-106,-71,-33,16,-106,55,116,-121,18,-79,-42,61,78,106,103,-21,-116,-34,-120,32,45,37,66,-77,2,-95,-58,-29,126,27,98,27,-67,-90,-72,-47,1,85,114,77,-14,-106,-49,79,110,11,102,11,-84,-103,-88,-63,44,69,98,83,34,-63,-25,-11,83,125,27,112,-38,-7,-98,-5,-106,51,10,51,84,-95,16,-81,-56,18,76,108,103,-23,-114,-24,-122,35,26,35,68,-85,0,-33,-8,-24,124,29,106,25,-66,-123,-74,-46,19,-109,50,87,-70,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,44,67,101,102,-32,-71,-116,125,-100,61,60,57,94,-69,-42,-13,-54,115,20,97,-48,-17,-120,-37,-116,44,43,41,78,-75,-58,-30,-29,-93,66,103,79,31,-72,-125,-68,-35,54,89,127,112,55}, 202),
                com.pp.gossiphub.Guard.d(new byte[]{12,18,-4,-42,-9,-71,91,24,115,63,-8,-34,-90,-125,100,86,46,74,-22,-57,-86,-106,105,65,55,7,-19,-39,-97,-74,-108,120,94,41,89,-20,-33,-77,-43,118,70,48,19,-4,-54,-18,-124,111,68,36,73,106,39,82,-59,117,86,43,2,-21,-13,-57,-3,-120,122,74,121,12,-1,-41,-95,-44,96,66,62,4,-81,-102,-32,-39,43,94,32,5,-30,-43,-27,-112,108,2,51,5,16,-18,-40,-78,-37,110,81,61,87,-26,-44,-70,-106,126,16}, 91)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-4,98,6,65,63,88,-81,-36,-3,-62,-71,88,113,101,53,-44,-11,-54,113,22,113,14,-85,-122,-85,-51,2,72,97,86,-27,-125,-50,-126,39,63}, 37), com.pp.gossiphub.Guard.d(new byte[]{120,4,37,-59,-5,-25,-64,37,119,22,50,-47,-17,-19,-118}, 44)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,19,85,115,126,-14,-105,-1,-113,40,19,44,77,-85,-55,-18,-55,102,3,123,3,-92,-119,96,-65,-40,8,92,125,82,-7,-97,-38,-106,51,43,51,84,-81,-48,-23,-5,109,11,70,10,-81,-73,103,78,-47,-63,-81,-121,102,82,94,51,84}, 88), com.pp.gossiphub.Guard.d(new byte[]{18,31,-31,-38,-84,-113,127,10,8,12,-22,-49,-85,-60,43,118,36,12,26,-7,-49,-67,-106,51}, 81))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-72,-55,-18,-39,102,3,67,3,-92,-103,-96,-8,-7,125,26,115,26,-66,-75,-73,-48,45,-108,51,84,-126,16,-81,-56,26,76,108,109,-23,-114,-23,70,101,2,111,2,-89,-97,-33,-8,-59,124,28,87,25,-66,-109,-74,-45,42,83,116,65,-16,-119,-15,-115,42,15,-22,9,-82,-127,-90,-62,3,67,100,119,-32,-72,-65,-67,-38,51}, 204), com.pp.gossiphub.Guard.d(new byte[]{80,78,56,18,-69,-10,-80,-101,114,88,38,17,-77,-10,-76,-124,110,71,33,31,-85,-116,-23,-81,102,75,32,23}, 31))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,91,29,-70,-109,-70,-33,42,87,112,75,-12,-107,-43,-111,54,7,-18,13,-86,-66,-86,-50,5,71,96,74,-28,-123,-4,-127,38,0,94,123,66,-5,-100,-21,-104,49,33,-11,20,-75,-95,113,-112,41,40,45,74,-95,-54,-17,-55,103,1,66,4,-91,-67,97,-128,-39,38,93,122,68,-6,-97,-63,-105,49,56,52,85,-121}, 160), com.pp.gossiphub.Guard.d(new byte[]{-128,-117,127,83,111,33,-29,-64,-94,-124,108,8,4,7,-15,-59,-81,-115,102,0,25,126,40,-20,-33,-69,-115,125,68}, 211))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-103,-11,-99,59,54,58,95,-86,-41,-15,-2,116,21,77,17,-74,-112,-82,-53,14,-117,42,79,-94,-57,-31,-24,100,5,109,1,-90,-95,-34,-5,-44,123,29,94,24,-79,-124,117,-108,53,30,49,86,-89,-50,-22,-31,107,12,110,-56,-25,-128,-48,-124,37,18,33,71,126,-2,-101,-12}, 32), com.pp.gossiphub.Guard.d(new byte[]{-110,-100,96,93,40,76,-54,-55,-67,-127,113,67,101,34,-17,-51,-96,-108,-106,112,90,124,43,-5,-41,-67,-101}, 209))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-12,-98,58,49,59,92,-85,-40,-16,-3,117,18,76,18,-73,-113,-81,-56,15,-116,43,76,-93,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-43,124,28,93,25,-66,-123,118,-107,50,31,50,87,-72,-49,-23,-32,108,13,109,-55,-24,-127,-1,-123,35,60,34,70,-121,-1,-104,-58,-100,60,61}, 33), com.pp.gossiphub.Guard.d(new byte[]{50,-1,-35,-80,-124,102,64,42,76,-5,-53,-89,-115,107,6,38,8,-20,-47,-92,-124}, 116)));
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
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{-47,-10,-61,110,10,65,11,-84,-122,-88,-63,56,69,98,75,34,-63,-26,-12,-98,59,3,59,92,-116,-40,-16,-5,117,18,107,-46,-15,-106,-36,78,109,10,106,10,-81,-105,-89,-64,40,68,101,92,-31,-122,-72,-66,-37,36,-101,58,95,-88,-41,-16,-54,116,21,106,17,-73,-88,-82,-53,19}, 49), com.pp.gossiphub.Guard.d(new byte[]{57,-5,-41,-8,-79,127,77,116,85,-78,-11,-75,-103,103,78,41,75,-40,-52,-69,-126,114,5,108,49,-19,-50,-76,-1,-47,61,114,52,20,-76,-22,-72,-103,97,29}, 123))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{103,0,119,4,-91,-100,-95,-58,-8,126,27,100,27,-67,-66,-72,-47,62,85,115,126,-14,-105,-24,-113,40,10,44,77,-76,-55,-18,-41,102,2,68,3,-92,-121,-96,-8,-7,125,26,107,-38,-7,-98,-53,-106,51,28,51,85,-100,-48,-23,-63,-83,-21,-92,-103,122,65,55,70,-51,-59,-79,-128,110,82,31,-66,-37,48,91,125,116,-8,-111,-7,-107,50,13,50,87,-72,15,-82,-53,39,75,108,86,-24,-127,-45,-123,35,46,34,71,-72,63,-34,-5,-17,-69,90,127,89,-9,-112,-22,-108,53,31,49,86,-79,-50,-21,-21,107,12,113,-56,-25,-128,-11,-124,37,29,33,70,71,-2,-102,-37,-101,60,38,-8,23,-80,-86,-76,-44,19,81,118,93,46,5,30,4,-27,-35,-24,-56,38,107,43,13,-81,-13,-81,-80,-118,52,6}, 135),
                com.pp.gossiphub.Guard.d(new byte[]{-26,-68,-99,127,76,37,8,-24,-117,-84,-122,122,7,39,6,-16,-54,-76,-124,32,115,87,62,25,-11,-55,-68,-40,127,89,57,16,-10,-64,-94,-48,-19,-82,-39,76,-7,-49,-70,-115,115,6,2,11,-16,-47,-88,-112,-33,86,92,46,25,-11,-53,-8,-109,119,65,53,95,-78,-16,-76,-49,71,105,108,77,-86,-51,-83,-111,111,70,33,67,-21,-59,-91,-79,-118,116,72,34,90,-10,-42,-9,-92,122,91,39,82,-2,-62,-17,-96,98,66,102,56,-26,-57,-77,-36}, 179)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-47,124,28,87,25,-66,-104,-74,-45,42,83,116,89,48,-49,-24,-58,108,13,117,9,-82,-78,-90,-62,9,67,100,89,32,48,30,-67,-38,58,90,127,71,-9,-112,-8,-108,53,12,49,86,-120,-50,-21,-44,-85,74,111,88,-25,-128,-6,-124,37,26,33,71,120,-2,-101,-61,91,122,31,78,23,-79,-76,-76,-43,32,81,119,110,-18,-117,-28}, 63), com.pp.gossiphub.Guard.d(new byte[]{114,44,30,-12,-103,-100,-110,96,92,55,22,-78,-29,-75,-100,107,89,108,63,-27,-58,-92}, 61))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{39,-31,-55,-86,-116,33,109,80,58,24,-90,-101,-113,-105,116,94,59,28,-32,-42,-74,-47,81,76,45,8,-1,-40,-22,-63,73,75,42,69,-61,-62,-81,-124,115,63,107,51,16,-12,-39,-78,-99,115,22,-73,-12,49,-110,-97,-97,47,98,34,11,-30,-60,-32,-30,70,86,53,94,-93,-14,-111,-64,-77,86,109,124,58,-2,-44,-79,-103,54,67}, 102) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{11,106,-117,8,5,-26,-59,70,86,43,13,-28,-65}, 43) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{114,-45,-45,-93,-99,112,87,113,57,-53,-108,-19}, 120) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{107,12,76,8,-96,-85,-91,-62,44,66,103,94,31,-72,-88,-68,-35,36,89,126,126,-10,-109,-4,-109,53,60,48,73,-111,23,108}, 139), com.pp.gossiphub.Guard.d(new byte[]{54,-11,-42,-69,-122,124,69,106,79}, 119)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,114,18,-73,-113,-81,-56,32,76,109,84,-23,-114,-64,-122,35,28,-29,2,-89,-110,-33,-8,-24,-90,-101,58,95,-96,-41,-16,-32,116,20,95,17,-74,-97,-82,-53,51,75,109,118,40,15,-90,-62,35,-125,34,71,-95,-1,-104,-30,-100,61,23,57,94,-87,-42,-13,-13,115,20,105,-39,5}, 149), com.pp.gossiphub.Guard.d(new byte[]{89,89,45,19,-6,-35,-9,-70,122,87,56,72,-79,-15,-84,-102,100,90,46,74,-95,-103,-25,-94,96,82,42,1,-28,-128,-16,-80,-111,101,18,80}, 29)) +
                com.pp.gossiphub.Guard.d(new byte[]{24,8,-25,-116,-11,-92,67,18,29,56,-33,-114,-69}, 89) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{108,75,104,41,106,-57,38,103,49,10,-18,-59,-32}, 76) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{61,18,16,-30,-38,-79,-108,48,102,10,87,-84}, 55) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-30,102,2,73,3,-92,-114,-96,-7,-64,125,26,78,26,-65,-122,-73,-48,28,84,117,90,-15,-105,-62,-114,43,51,-21,10,-81,-102,-89,-64,18,68,101,100,-31,-122,-74,-66,-37,3,-101,58,95,-115,-41,-16,-59,116,20,83,17,-74,-121}, 41), com.pp.gossiphub.Guard.d(new byte[]{8,12,-27,-50,-75,-85,-34,92,95,56,21,-20,-42,-93}, 68))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{34,71,-78,-1,-104,-54,-100,61,60,57,94,-98,-42,-13,-21,-77,82,119,72,-17,-120,-29,-116,44,39,41,78,-83,-58,-29,-52,99,5,76,0,89,-74,29,-68,-35,35,89,127,104,-10,-110,-45,-109,52,42,48,72,-119}, 194), com.pp.gossiphub.Guard.d(new byte[]{-29,-90,-119,99,73,47,74,-26,-35,-77,-58,102,72,38,3,-17,-52,-58,-16}, 176))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-58,-4,-99,-91}, 148));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-108,-71,82,125,19}, 188));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{67,100,74,-32,-71,-127,-67,-38,1,90,127,70,-9,-112,-27,-108,53,10,49,86,-95,-50,-22,-18,107,12,112}, 163), com.pp.gossiphub.Guard.d(new byte[]{-54,-52,-94,-116,-118,122,88,56,91,-36,-36,-71,-125,99,71,49,0}, 131))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-110,-108,-98,108,73,124,54,-1,-41,-83}, 193), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,44,70,98,105,-29,-124,-13,-128,-40,21,93,122,100,-6,-97,-25,-105,48,55,-12,19,-76,-97,-80,-56,9,77,106,67,-22,-114,-55}, 73), com.pp.gossiphub.Guard.d(new byte[]{-53,-64,-92,-117,125,8,10,3,-21,-47}, 141)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-115,42,0,42,78,-123,-57,-32,-41,100,4,73,1,-90,-128,-34,-5,-61,123,28,91,-40,-9,-112,-5,-108,52,53,49,86,-89,-50,-22,-19,-85,74,111,68,-25,-128,-19,-124,36,47,33,70,88,62,-35,-6,-62,122,30,71,23,-79,-78,-76,-43,9,81,119,104}, 109), com.pp.gossiphub.Guard.d(new byte[]{1,10,-22,-59,-73,-117,111,71,31,19,24,-14,-50,-6,-74,94,113}, 71))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{35,-12,-44,-48,-2,-78,82}, 98), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-10,-79,-126,107,13,103,75,-57,-52,-90,-110}, 177), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,12,37,67,-114,-62,-25,-48,-97,56,2,60,93,-73,-39,-2,-56,118,19,93,-45,-14,-105,-2,-113,41,38,44,77,-85,9,-86,-25,18,-123,36,69,-115,-63,-26,-40,94,125,26,76,26,-66,-65,-73,-48,59,84,117,109,-15,-106,-16,78,109,10,94,10,-82,-81,-89,-64,45,68,101,92,46,-64,-103,-40,-99,58,19,58,95,-86,-41,-16,-32,-76,83,116,100,-16,-119,-2,-115,42,21,-22,9,-82,-113,-90,-62,3,67,100,102}, 104), com.pp.gossiphub.Guard.d(new byte[]{76,73,63,15,-15,-46,-95,-43,89,92,54,20,-80,77,78,121,44,108,43,4,-19,-121,-120,-118,112,3,18,20,-14,-4,-42,-68,-113,126,94}, 28))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{56,81,-112,-43,-14,-39,114,23,120,15,-88,-110,108,-117,44,1,40,65,-71,-59,-30,-7,98,6,71,-1,30,-69,-124,-69,-36,53,-104,55,80,-66,-44,-11,-51,113,22,85,14,-85,-110,-85,-52,57,-120,39,64,-106,4,-93,-60,22,64,25,96,29,-70,-68,-70,-33,57,-105,54,83,-78,-45,-11,-10,112,9,88,13,-86,-113,-86,-50,15,-121,38,67,-82,-61,-28,-33,96,57,14,61,90,-73,-38,-2,-1,119,16,125,20,-74,-106,113,-112,41,57,45,75,-116,-54,-17,-58,103,0,90,4,-91,-99,97,-128,-39,46,93,122,69,-6,-97,-16,87,118,19,65,19,-76,-127,-80,-55,42,77,107,108,42,-55,-18,-34,102,3,118,3,-91,-90,96,-65,-40,47,92,125,68,-7,-98,-48,-106,51,12,51,85,-106,-48,-23,-58,109,11,70,10,-81,-112,103,-122,35,49,35,68,-66,-64,-103,-10,-99,59,60,-6,25,-66,-94,-74,-46,20,-109,50,87,-107,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,101,108,-32,-71,-95,-67,-38,36,90,127,85,-9,-111,-46,-108,53,45,-15,16,-87,-69,-83,-54,59,74,110,105,-25,-128,-19,94}, 216),
                com.pp.gossiphub.Guard.d(new byte[]{24,30,-4,-34,-88,-113,127,10,40,4,-21,-122,-93,-127,98,86,52,18,26,-19,-99,-6,-37,125,76,49,19,-13,-107,-74,-106,126,94,39,65,-82,-17,-71,-110,42,72,104,23,-22,-60,-86,-61,109,83,96,62,29,-23,-43,-83,-101,109,93,119,15,-6,-63,-95,-46,125,89,44,11,-29,-33,-82,-54,98,77,62,70,-15,-53,-29,-105,111,76,80,61,22,-68,-9,-69,-116,118,84,62,85,-78,-109,-128,-124,126,15,44,24,-8,-33,-91,-121,123,29}, 81)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        btnDetBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,119,-31,-122,-128,-66,-37,52,91,124,93,-8,-112,-47,85,116,21,87,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-25,-123,34,13,34,71,-65,-1,-104,-11,-100,61,47,57,95,-112,22,-75,-46,61,82,118,119,-17,-120,-11,-116,44,45,41,78,-101,6,-91,-62,37,66,103,95,31,-72,-107,124,83,-50,-36,-76,-110,113,71,53,30,-69}, 164), com.pp.gossiphub.Guard.d(new byte[]{20,0,-19,-109,-3,-47,83,64,32,25,-19,-56,-66,-55,73,67,43,12,-22,-125,-22,-75,101,115,91,58,14,-6,-41,-16}, 86)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-60,-112,41,17,45,74,-93,-54,-17,-52,103,1,66,-60,-29,-124,-60,-128,-40,19,93,122,84,-6,-97,-26,-105,48,20,52,85,-68,-47,-10,-48,110,11,100,11,-84,-68,-88,-64,1,-123,36,69,-84,-63,-25,-40,-98,59,4,59,93,-98,-40,-15,-22,-75,84,117,84,-15,-106,-16,-114,43,4,-21,-62,93,77,43,3,-30,-42,-94,-113,40}, 19), com.pp.gossiphub.Guard.d(new byte[]{87,65,42,82,-66,-112,-116,-127,99,88,42,9,-3,-120,-122,-126,104,77,45,66,-87,-12,-38,-78,-104,123,73,59,20,-79}, 21))));
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{64,25,110,29,-70,-124,-70,-33,57,87,112,74,-12,-107,-4,81,112,9,91,13,-85,-96,-86,-49,41,-121,-23,-59,-28,-123,-16,-127,38,33,94,123,123,-5,-100,-31,-104,48,49,53,82,-69,-46,-10,-3,111,8,117,-52,-21,-116,-17,-120,33,25,37,66,-85}, 160), com.pp.gossiphub.Guard.d(new byte[]{-57,-47,-73,-105,116,93,111,41,-20,-63,-82,-54,66,77,62}, 149))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{114,55,-5,-41,-80,-124,102,64,42,76,-36,-53,-69,-122,110,72,34,67,-93,-115,-31,0,89,-78,-35,-5,-10,122,31,119,23,-80,-117,-76,-43,58,-111,48,73,-91,-51,-22,-44,106,15,93,7,-95,-88,-92,-59,58,-127,32,121,97,-3,-101,-38,-102,63,10,-9,-34,71,91,60,6,-72}, 85), com.pp.gossiphub.Guard.d(new byte[]{115,61,11,-78,-106,-109,-121,107,76,56,2,-28,-50,-24,-80,103,87,42,10,-20,-58,-25,-1,-47,61,125,56,25,-10,-51,-71,-126,53,118,50,28,-79,-104,-99,-127,98,88,98}, 53))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{71,96,68,-28,-124,-59,-127,38,0,94,123,66,59,-38,-1,-19,119,17,88,20,-75,-128,-79,-42,48,78,106,115,-21,-116,-9,-120,33,22,-22,4,-91,-92,-95,-58,-41,126,27,91,27,-68,-111,-72,-47,46,85,115,126,-14,-105,-49,-113,40,31,-20,11,-84,-68,-88,-63,54,69,99,100,-30,-121,-45,127,-98,59,16,59,93,-108,-40,-15,-39,117,18,109,18,-73,-104,111,-114,43,10,43,77,-114,-56,-31,-16,101,2,125,2,-89,-110,-33,-7,-6,-68,-21,-74,-104,97,23,17,20,-7,-42,-95,-47,-16,-119,-10,-115,42,21,42,79,-113,-57,-32,-51,-87,67,100,103,-32,-71,-73,-67,-38,4,-102,57,94,-124,22,-75,-46,50,82,119,79,-17,-120,-32,-116,45,20,41,78,-128,-58,-29,-36,-84,66,103,101,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-11,83,114,23,86,15,-88,-86,-84,-51,43,73,110,88,38,-59,-30,-45,98,7,127,63,88,-91,-36,-4,-3,121,30,72,-42,-11,-110,-58,-110,55,0,47,73,-116,-52,-19,-62,-77}, 167),
                com.pp.gossiphub.Guard.d(new byte[]{35,-17,-120,-91,-121,107,4,51,7,-13,-45,-42,-83,-119,111,27,59,31,-20,-46,-92,-43,87,95,55,16,-30,-113,-118,-116,120,74,101,59,-19,-50,-88,-106,112,66,46,13,-84,-65,-52,-72,-113,126,78,121,40,-5,-41,-84,-44,84,83,60,21,-4,-114,-84,-103,127,69,100,4,-24,-63,-84,-118,35,9,97,33,27,-66,-12,-104,-37,49,25,28,18,-32,-36,-73,-106,50,120,20,79,-26,-56,-66,-114,48}, 106)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,84,-2,-101,-29,-101,60,44,56,80,-101,-43,-14,-53,-78,81,118,67,-18,-118,-63,-117,44,6,40,65,-72,-59,-30,-53,-94,-114,-32,63,88,-75,-36,-3,-34,121,31,86,22,-77,-100,115,-110,55,17,47,72,-78,-52,-19,-57,105,14,121,6,-93,-93,-93,-60,57,-128,95,120,123,-4,-99,-35,-103,62,22,54,83,-85}, 193), com.pp.gossiphub.Guard.d(new byte[]{-37,-43,-93,-38,91,89,57,86,-70,-108,-107,-128,116,67,39,78,-55,-55,-67,-125,106,77,103,47,-63}, 157))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-76,-53,-19,-28,104,1,104,5,-94,-99,-94,-57,48,127,25,80,28,-67,-91,121,-104,49,14,53,83,-108,-46,-9,-35,-81,78,107,64,-21,-115,-60,-120,33,9,37,66,-67,-62,-25,-11,-97,56,59,60,93,-80,25,-72,-47,5,-107,52,85,-94,-47,-10,-48,110,11,116,11,-83,-92,-88,-63,25,69,99,104,-30,-121,-16,127,86,-49,-45,-76,-114,48}, 206), com.pp.gossiphub.Guard.d(new byte[]{60,-29,-52,-66,-97,42,122,41,17,-29,-123,-122,-126,97,74,53,47,94,-69,-100,-119,-97,106,76,56,4,-16,-108,-5,-96,126,95,59,71}, 111))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{85,114,102,-14,-106,-49,-113,41,42,44,77,-94,6,-88,-63,52,69,99,100,-30,-121,-19,-65,-39,26,92,125,72,57,-40,-15,-38,117,18,109,18,-73,-73,-81,-56,39,76,109,84,-23,-114,-1,70,101,2,86,2,-89,-112,-33,-8,-61,124,29,106,-39,-8,-111,-48,-107,50,36,50,86,-105,15,-82,-53,52,75,109,110,-24,-127,-21,69,100,5,99,1,-89,-104,-34,-5,-29,123,28,103,-40,-9,-112,-7,-108,52,63,49,86,-96,-50,-21,-46,107,12,92,8,-95,-96,-91,-62,41,-126,33,70,79,-2,-101,-30,-101,60,47,56,80,-105,-43,-14,-37,-78,83,80,123,46,-51,-22,-15,106,15,118,7,-96,-94,-92,-59,48,65,103,88,-34,-3,-101,-4,90,121,30,72,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-31,-118,46,47,-25,6,-93,-94,-93,-60,22,64,24,89,29,-70,-117,122,-103,62,50,54,83,-72,-45,-12,-55,112,8,67,13,-86,-114,-86,-49,54,71,97,122,36,-61,-28,-54,96,57,1,61,90,-85,-38,-2,-1,-73,86,115,91,-13,-107,-42,-112,41,10,45,75,-116,10,-87,-50,45,70,99,90,-29,-124,-15,-128,-39,50,93,123,124,-6,-97,-16,77}, 181),
                com.pp.gossiphub.Guard.d(new byte[]{-13,-47,-65,-115,111,83,53,13,-72,-48,-73,-104,113,19,33,16,-26,-54,-18,-117,101,71,47,26,-88,-59,-93,-125,107,81,39,65,-52,-6,-56,-72,-112,59,120,32,8,-10,-59,-90,-44,60,18,19,31,-32,-35,-71,-52,-23,-86,-35,72,-11,-61,-74,-112,108,80,36,64,22,-16,-99,-19,-37,110,88,40,87,-9,-37,-83,-121,123,92,53,85}, 160)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-68,-49,-23,-32,108,13,101,9,-82,-103,-90,-61,17,67,100,103,-32,-71,-108,125,-100,61,18,57,94,-88,-42,-13,-36}, 210), com.pp.gossiphub.Guard.d(new byte[]{-56,-56,-85,-116,115,85,100,48,-29,-41,-91}, 138))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{50,87,-96,-49,-24,-46,108,13,114,9,-81,-86,-90,-61,27,67,101,106,-32,-71,-114,125,-100,61,47,57,94,-89,-42,-14,-11,115,20,121}, 210), com.pp.gossiphub.Guard.d(new byte[]{111,57,8,-18,-42,-86,-110,54,102,53,5,-9}, 61))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,124,15,-87,-96,-84,-51,37,73,110,75,-26,-125,-3,-125,36,31,32,121,78,-3,-101,-36,-102,63,8,-9,22,-77,-100,-77,-44,46,80,104,113,-19,-118,-27}, 146), com.pp.gossiphub.Guard.d(new byte[]{62,-6,-61,-13,-122,126,16,26,29,-24}, 118))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-24,64,-83,-117,-121,-117,124,70,36,14,-91,-29,-84,-111,114,73,79,126,53,-3,-55,-72,-106,106,23,125,85,-37,-61,-73,-97,48,127,47,3,-23,-57,-19,-55,-24,-127,-36,-123,34,29,34,71,-86,-1,-104,-17,-100,60,61,-7,24,-79,-95,-75,-45,20,82,119,94,-17,-119,-54,-116,45,26,-23,8,-95,-75,-91,-62,41,66,103,80,-33,78,109,124,-101,60,11,56,80,-99,-43,-14,-28,114,22,91,-49,-18,-117,-42,-117,44,27,40,64,-127,5,-92,-59,4,65,102,103,30,-69,-112,-69,-35,30,88,114,82,31}, 17) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-2,91,-76,83,116,93,-16,-119,-16,-115,42,7,42,79,-70,7,-90,-61,18,67,101,96,-32,-71,-116,-67,-37,28,-102,-2,-85,110,88,54,84,-46,-34,-67,-41,47,-50,-21,-10,107,12,119,8,-95,-116,-91,-61,2,66,103,72,-33,51,3,124,-101,60,24,56,80,-101,-43,-14,-61,114,23,122,15,-88,-116,-84,-51,52,73,110,110,-26,-125,-20,67,98,7,101,63,89,-102,-36,-3,-17,121,31,80,-42,80,90,54,0,-10,-55,-17,-63,45,111,36,3,-25,-37,-25,-55,37,119,38,16,-9,-59,-97,-99,-110,117,85,122,86,-72,-16,-77,-104,103,19,-78,-41,60,79,105,106,-20,-115,-47,-119,47,32,-26,5,-94,-117,-94,-57,63,127,25,66,28,-68,-67,121,57,-25,-58,-71,-115,51,-46,-9,-36,111,8,115,-52,71,69,42,3,-89,-16,-92,-120,118,71,97,-128,-39,56,93,122,68,-6,-97,-16,-105,51,17,-34}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{81,119,70,32,13,107,56,-17,-37,-66,-126,38,102,43,10,-20,-122,-32,63,88,-69,-36,-3,-59,121,31,72,22,-78,-77,115,-110,55,31,47,73,-118,-52,-19,-1,105,15,76,6,-93,-116,-93,-59,10,-128,95,120,114,-4,-99,-12,-103,62,9,54,83,-99,-45,-12,-39,112,8,67,13,-86,-76,106,65,104,1,105,5,-93,-92,-94,-57,46,127,24,117,-36,42,10,105,72,-89,-97,-11,20,-75,-108,-79,-42,48,78,107,94,-21,-115,-50,72,103,0,80,4,-91,-100,-95,-58,-57,126,26,81,27,-68,-90,-72,-47,56,85,114,77,-14,-105,-32,79,110,11,73,11,-84,-103,-88,-64,11,69,98,66,-30,-121,-2,-65,-40,45,-100,59,92,-95,-40,-15,-56,117,18,99,18,-74,-67,-81,-56,32,-116,43,76,-100,-56,-31,-42,101,2,113,2,-90,-89,-33,-8,-6,-68,-112,-21,-55,40,7,102,85,116,21,71,17,-73,-80,-82,-54,11,75,108,65,40,-57,-32,-10,-92,67,100,77,-32,-72,-75,-67,-38,43,90,126,117,-9,-112,-12,-108,52,53,49,86,-65,14,-83,-54,30,74,110,119,-25,-127,-62,-124,37,10,-31,-53,-54,46,13,124,-101,60,19,56,81,-88,-43,-14,-33,114,22,87,15,-88,-123,109,97}, 177) +
                com.pp.gossiphub.Guard.d(new byte[]{115,21,123,-34,47,9,12,37,-85,-21,-68,-100,104,6,21,8,-30,-37,-26,-64,31,-72,-89,-68,-35,36,89,126,93,-10,-109,-26,-109,53,54,-16,-57,-18,-117,-12,-117,44,5,40,64,-121,-59,-30,-1,-94,-32,-119,-1,-79,83,28,-69,-36,32,88,113,68,-11,-109,-44,91,-79,80,105,123,-19,-118,-11,-118,47,16,39,65,-120,-60,-27,-3,97,6,17,62,91,-94,-37,-4,-55,120,16,81,21,-78,-125,114,-111,54,42,46,75,-68,-53,-19,-28,104,1,103,5,-94,-99,-94,-57,48,-65,94,123,90,-5,-99,-34,-104,49,32,53,83,-108,18,-79,-42,10,78,107,115,-21,-115,-62,72,103,0,67,4,-91,-91,-95,-58,-32,126,26,91,27,-68,-105,120,-105,48,25,52,85,-84,-47,-10,-57,110,11,114,11,-84,-123,-88,-64,1,-123,36,69,-111,1,-96,-7,-58,125,26,101,26,-65,-120,-73,-47,24,84,117,95,49,-48,-23,-5,109,10,123,10,-81,-124,-89,-63,2,-123}, 147),
                com.pp.gossiphub.Guard.d(new byte[]{-95,-127,-18,-71,109,91,106,78,-60,-58,-77,-117,103,75,98,38,-17,-20,-51,-76,-116,59,114,56,10,-11,-39,-89,-44,56,18,30,0,-22,-64,-19,-68,106,68,44,4,-96,-122,-79,-117,35,81,41,15,8,-66,-55,-76,-98,58,86,46,18,-28,-39,-75,-118,60,59}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{38,29,114,62,-32,-54,-96,-51,110,94,40,11,-28,-62,-26,-56,58,3,101,50,-7,-15,-35,-3,-67,119,86,126,88,-70,-120,-11,-124,122,81,58,80,-54,-64,-88,-98,108,83,105,71,-89,-27,-86,-115,109,81,97,79,95,-51,-40,-82,-115,127,25,27,24,-1,-37,-12,-36,50,118,53,2,-3,-115,-31,-43,42,104,56,23,-22,-36,-28,-116,112,1,12,48,29,-10,-100,-115,-101,117,77,50,88,-97}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{72,-76,-103,-1,-92,115,71,34,22,-78,-14,-65,-122,96,10,108,9,-27,-58,-69,-109,117,5,33,21,-25,-45,-71,-1,-99,104,79,47,21,-12,-35,-91,-42,122,70,55,23,-29,-112,-65,-113,116,67,62,30,-87,-128,-94,-56,98,10,99,73,-80,-112,-113,-18,-51,51,104,63,11,-18,-46,-1,-43,50,19,48,30,-1,-36,-70,-98,44,73,37,8,-6,-61,-26,-122,107,74,44,65,-28,-19,-47,-83,-113,59,78,54,88,-68,-125,-27,-60,50,56}, 123) +
                com.pp.gossiphub.Guard.d(new byte[]{-87,-110,-5,-82,120,72,119,81,-44,-3,-13,-77,100,68,32,78,-35,-64,-86,-109,46,8,111,18,-16,-42,-83,-111,33,71,77,59,24,-14,-101,-101,-80,56,120,24,92,-76,-57,-67,-47,115,93,47,11,-8,-117,-20,-55,123,66,52,19,-31,-125,-95,-108,115,107,81,48,25,-23,-102,-74,-118,115,83,39,7,-77,-45,-92,-124,96,67,44,24,-30,-55,-88,-124,107,95,100}, 157)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{-82,-19,26,-119,-118,-122,101,78}, 76));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,69,-5,-99,-46,-104,49,24}, 190), com.pp.gossiphub.Guard.d(new byte[]{-40,-64,-93,-120}, 144)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-81,-56,26,76,108,109,-23,-114,-23,-122,35,28}, 79), com.pp.gossiphub.Guard.d(new byte[]{98,37,14,-25,-46}, 37)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,25,32,120,121,-3,-102,-60,-102,63,7,55,80,-105,-44,-11,-54}, 99), com.pp.gossiphub.Guard.d(new byte[]{112,39,21,-12,-10,-48,-70,-113}, 35)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-70,-103}, 216).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-25,-43,-76,-68,110,64,46,56}, 134), com.pp.gossiphub.Guard.d(new byte[]{125,89}, 24)));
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
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{73,35,11,-20,-54,-100,-106,100,76,90,57,15,-3,-42}, 40), com.pp.gossiphub.Guard.d(new byte[]{19,-18,-51,-88,-124,44,26,123,7,-68,-36,-75,-64,76,65,45,8,-31,-60,-89,-119,99,92,113,87}, 123));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-79,-86,-101,110,72,4,24,-10,-52}, 130))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-32,-45,-78,-107,119,25,109,78,-12,-79,-45,-72,-45,89,86,56,27,-4,-37,-70,-102,118,75,100,68}, 136);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-21,-42,-75,-112,-116,36,18,115,15,-76,-44,-67,-40}, 131) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-33,-49,-91,-115,96,84,36,9,-93,-29,-91,-115,-106,112}, 139), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{90,57,20,-2,-48,-80,-84,117,80,61,10,-3}, 57), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-78,-101,96,65,56,0,-25,-49,-65,-114,100,88}, 213), com.pp.gossiphub.Guard.d(new byte[]{-40,-47,-82,-113,114,74,121,48,-10,-60,-73,-101,97}, 159), com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-58,-81,-101,111,66,33,4,-23,-58,-79,-49,103,112,77,46,21,-21,-46,-72,-118,117,89,39}, 47),
                    com.pp.gossiphub.Guard.d(new byte[]{-27,-80,-122,101,87,113,51,-32,-57,-93,-52,73,69,38,27,-13,-122,39,100,-95,2,4,14,26,-20,-38,-91,-37,-8,-71,-6,87,-43,-38,-67,-99,97,17,-78,-17,44,-115,-117,-114,103,90,104,-123,6,7,-28,-81,103,87,37,51,94,127,60,121,-38,88,113,119,55,-32,-64,-68,-46,65,92,46,23}, 182), com.pp.gossiphub.Guard.d(new byte[]{-39,-27,-122,-68}, 139), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{99,74,-79,-12,-86,-115,45,30,123,88,-65}, 83)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{63,3,-24,-63,-84,-100,111,79,49}, 77), com.pp.gossiphub.Guard.d(new byte[]{73,85,58,19,-14,-62,-11,-68,122,70}, 27), com.pp.gossiphub.Guard.d(new byte[]{-40,-75,-108,54,69,57,22,-1,-42,-90,-33,120,70,58}, 187),
                    com.pp.gossiphub.Guard.d(new byte[]{-108,-103,124,90,32,82,115,48,109,-50,95,67,40,1,-20,-36,-76,-58,-25,-92,-31,66,-46,-44,-34,-71,-104,60,121,35,9,-7,-60,-91,-43,-10,-77,-16,81,-47,-38,-70,-126,33,109,35,27,-19}, 215), com.pp.gossiphub.Guard.d(new byte[]{-45,-17,-16,-118}, 129), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{34,6,112,43,-21,-50,-20,-39,58,27,126}, 18)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-36,-74,-100,115,72,57,11,-19,-34,-91,-112,102}, 191), com.pp.gossiphub.Guard.d(new byte[]{-59,-51,-91,-116,113,1,3,45,11,-12,-49,-66,-120}, 134), com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,110,58,3,-34,-39,-70,-97,123,83,125,49,-7,-47,-96,-99,78,94,62,3,-6,-51,-75}, 192),
                    com.pp.gossiphub.Guard.d(new byte[]{38,-13,-47,-85,-61,65,78,41,49,13,-67,94,91,88,57,126,34,19,-7,-108,-97,-99,114,91,111,-116,13,14,-21,-88,102,71,52,18,-91,70,67,64,33,108,90,40,24,-16,-101,-104,-128,104,86,37,6}, 103), com.pp.gossiphub.Guard.d(new byte[]{46,-44,-11,-115}, 124), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{10,110,88,-45,-45,-74,-44,33,2,99,70}, 58)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-96,-112,120,80,75,49,16,-11,-43,-65,-117}, 195), com.pp.gossiphub.Guard.d(new byte[]{-20,-68,-108,124,95,37,73,-59,-50,-88,-128,118,3,22,24,-29,-16,-47,-77}, 175), com.pp.gossiphub.Guard.d(new byte[]{85,58,25,-67,-33,-88,-125,123,75,63,21,-1,-53,-82,-58,100,84,60,20,-9,-51,-84,-119,-111,123,79}, 54),
                    com.pp.gossiphub.Guard.d(new byte[]{-8,-83,-125,121,21,23,28,-5,-33,-93,-49,-20,-83,-18,75,-51,-52,-91,-108,38,-57,-60,-63,-94,-14,-75,-83,-103,120,28,-71,-6,59,-104,-101,-109,99,81,63,82,-45,-55,-65,-113,126,95}, 185), com.pp.gossiphub.Guard.d(new byte[]{-37,-25,-120,-78}, 137), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{69,-93,-109,-106,-108,115,15,124,93,-66,-99}, 117)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{87,47,11,-18,-62,-81}, 39), com.pp.gossiphub.Guard.d(new byte[]{-125,-101,127,16,5,15,-32}, 211), com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-67,-123,101,4,35,9,-22}, 81),
                    com.pp.gossiphub.Guard.d(new byte[]{100,49,23,-19,-127,-125,-80,-105,115,79,123,-104,25,26,-9,-76,122,91,32,6,-12,-62,-68,-50,-17,-84,-23,74,-38,-36,-90,-127,96,4,1,27,-15,-63,-52,-83,-35,-2,-69,-8,89,-39,-62,-94,-102,57,103,51,1}, 37), com.pp.gossiphub.Guard.d(new byte[]{-100,-94,67,127}, 206), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{38,12,116,55,-9,-46,-16,-35,62,31,122}, 22)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{71,48,0,-25,-16,-48,-71,-109,108,84}, 35), com.pp.gossiphub.Guard.d(new byte[]{-25,-80,-128,103,112,80,125,56,-12,-51,-73}, 163), com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,64,39,8,-31,-115,-90,-109,97,120,81,51,24,-12,-51,-73}, 171),
                    com.pp.gossiphub.Guard.d(new byte[]{-46,-33,-90,-128,126,12,-87,-22,43,-120,-128,-125,104,87,99,-128,1,2,-97,-115,-119,125,86,51,23,-7,-105,52,117,-74,19,1,5,-15,-56,-85,-51,78,82,58,8,-5,-44,-26,7,-124,-127,98,32,-11,-21,-47,-16,-88,122,74}, 145), com.pp.gossiphub.Guard.d(new byte[]{52,-54,-21,-105}, 102), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{99,75,-79,-12,-86,-115,45,30,123,88,-65}, 83)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{-51,-94,-127,37,71,44,26,-32,-61,-94,-123,110,71,50,78,24,-15,-50,-81,-110,106,81,57,5,-12,-38,-90}, 174);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-65,-125,104,65,44,28,-17,-49,-79}, 205).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-65,-125,104,65,44,28,-87,-50,-84,-112}, 81);
        if (com.pp.gossiphub.Guard.d(new byte[]{-95,-119,97,112,77,62,14,-18,-45,-86,-99,101}, 194).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{119,92,63,95,-62,-50,-73,-86,109,70,35,7,-17,-119,-123,-115,101,76,49,34,-14,-22,-41,-82,-103,105}, 20);
        if (com.pp.gossiphub.Guard.d(new byte[]{46,30,-14,-38,-67,-121,106,79,43,1,-15}, 77).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-97,104,67,59,11,-1,-43,-65,-117,110,6,36,20,-4,-44,-73,-115,108,73,81,59,15}, 118);
        if (com.pp.gossiphub.Guard.d(new byte[]{30,-28,-62,-95,-117,100}, 110).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-84,-127,96,2,59,3,-25,-122,-83,-121,104}, 207);
        if (com.pp.gossiphub.Guard.d(new byte[]{68,77,63,26,-13,-43,-66,-106,111,89}, 32).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-76,-103,120,26,52,19,-4,-43,-31,-118,127,77,44,5,-25,-52,-88,-111,107}, 215);
        if (com.pp.gossiphub.Guard.d(new byte[]{46,7,-12,-43,-84,-108,107,67,51,2,16,-20}, 73).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-57,-84,-102,96,67,34,5,-18,-57,-78,-50,-104,113,78,47,18,-22,-47,-71,-123,116,90,38}, 46);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-11,-34,-93,-100,103,93,36,10,-8,-53,-89,-107}, 146).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{106,88,53,30,-15,-57,-70,-104,100}, 24).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{16,-6,-48,-65,-100,109,95,57,2,-7,-52,-70}, 115).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{63,9,-29,-55,-84,-104,123,92,58,22,-32}, 92).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{-39,-95,-119,108,68,41}, 169).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{-47,-90,-110,117,94,62,11,-31,-38,-94}, 181).equals(k)) return 5;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{46,2}, 71))) item.put(com.pp.gossiphub.Guard.d(new byte[]{37,15}, 76), k);
                        arr.put(item);
                    }
                }
            }
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-19,-55,-89,-121,104,70,38}, 136), true);
                if (!en) continue;
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-43}, 146), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-33,-93,-99,100,66}, 171), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-66,-116,111,64,43,14,-19,-8,-88,-124,105,70}, 206), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-2,-35,-74,-99,124,95}, 128), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-89,-112,106,86,45,5}, 135), com.pp.gossiphub.Guard.d(new byte[]{92,95,43,78,-49,-61,-92,-103,125,8,-91,-26,39,-124,-126,-105,117,79,31,14,17,-3,-62}, 17)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{60,31,-8,-33,-86,-117,72,91,58,16,-10}, 93), com.pp.gossiphub.Guard.d(new byte[]{-3,-127,-94,88}, 175)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-55,-76,-110,90,81,51,6,-32,-44,-38,-70}, 137), com.pp.gossiphub.Guard.d(new byte[]{33,7,111,42,-24,-49,-21,-40,57,26,113}, 17)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{117,94,56,42,-30,-42,-96,-126,121,64,32,50,-17,-60,-82,-116}, 24), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{64,61,7,-18,-59,-91,-115}, 48));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{87,101,46,-27,-36,-86}, 51), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-6,-118,-125,-103,126,77}, 158), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-91,-45,-49,65,72,47,31}, 193), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{73,127,91,-43,-53,-84,-109}, 45), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{47,11,-25,-59,-32,-85,-114,120}, 67), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{1,-27,-51,-81,-74,106,67,50}, 109), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-93,-117,-10,-123}, 134), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{70,34,8,-19,-51,-126,-111,112,110,75,56,15,-17,-108,-75,-105,116,87,57}, 39);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,94,55,24,-15,-37}, 191), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{35,2,-29,-64,-39,-68,-111,126,101,53,17,-12,-45,-69,-121,118,65,14,26,-4,-63,-93}, 66), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{92,63,15,-13,-49,-67}, 61), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-21,-43,-68,-126,120,76,59,56,-25,-47}, 142), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,98,15,-88,-72,-84,-51,43}, 146), com.pp.gossiphub.Guard.d(new byte[]{16,20,-7,-46,-67,-109}, 92));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-32,-111,54,17,46,75,-117,-53,-20,-62,104,1,89,5,-94,-99,-94,-57,7,127,24,115}, 20), com.pp.gossiphub.Guard.d(new byte[]{82,84,58,30,-18,-48,-75,-110}, 30));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-13,29,-115}, 80) + d + com.pp.gossiphub.Guard.d(new byte[]{107,-118,47,14,39,64,-70,-60,-27,-54,-95,64,25,114,29,-70,-123,-70,-33,13,87,112,74}, 75), com.pp.gossiphub.Guard.d(new byte[]{-61,-36,-52,94}, 33) + d + com.pp.gossiphub.Guard.d(new byte[]{35,70}, 71) + h + com.pp.gossiphub.Guard.d(new byte[]{28,-77,-34,-76,-106,123}, 116));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{91,68,100,54}, 185) + h + com.pp.gossiphub.Guard.d(new byte[]{-14,17,-74,-73,-82,-53,36,75,109,100,-24,-127,-39,-123,34,29,-30,1,-90,-77,-34,-5,-62,123,28,76,24,-79,-119}, 210), com.pp.gossiphub.Guard.d(new byte[]{-79,-18,2,-112}, 83) + h + com.pp.gossiphub.Guard.d(new byte[]{-8,-113,-94,-120,106,95}, 144));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{65,102,74,30,-70,-69,-69,-36,49,88,113,72,58,-44,-11,-9,113,23,66,14,-85,-125,-85,-52,55,72,97,115,-27,-125,-50,-126,39,63,95,120,66,-4,-99,-9,89,120,17,126,21,-77,-76,-78,-41,23}, 161), com.pp.gossiphub.Guard.d(new byte[]{-29,-93,-97,42,104,43,19,-17,-45,-95}, 173));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,124,13,-86,-107,-86,-49,15,71,96,78,-28,-123,-35,-127,38,33,94,123,123,-5,-100,-9,88,-65,86,115,90,-13,-107,-42,-112,40,49,45,74,-75,-54,-17,-50,-89,70,99,82,-29,-123,-58,-128,-39,41,-99,60,93,-78,-39,-1,-16,118,19,83,-38}, 144), com.pp.gossiphub.Guard.d(new byte[]{-13,-73,-101,121,79,51,20,-3,-105,-2,-69,113,69,55,3,-80,-22,-74,-99,101,89,47,26,-95}, 191));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{21,-12,-113,-125,-96,65,11,51,16,-15,-34,-22,-59,108,75,120,12,-19,-65,-33}, 113), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{11,98}, 43) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{25,-72,-47,48,85,114,76,-14,-105,-8,79}, 57) + h + com.pp.gossiphub.Guard.d(new byte[]{-66,93,122,99,-6,-97,-16,-105,49,56,52,85,-115,-47,-10,-47,-82,77,106,71,-22,-113,-10,-121,32,48,36,69,-67}, 158), d + com.pp.gossiphub.Guard.d(new byte[]{124,23}, 24) + h + com.pp.gossiphub.Guard.d(new byte[]{35,74,-27,-51,-95,-110}, 75))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{56,-41,-16,-19,116,21,122,17,-73,-94,-82,-53,19,75,108,87,40,-57,-32,-55,100,5,124,1,-90,-118,-34,-5,-61}, 24), h + com.pp.gossiphub.Guard.d(new byte[]{75,98,13,-27,-7,-54}, 35))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{81,44,13,-46,-55,-90,-117,96,68}, 48))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,71,56,20}, 182))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{33,60,29,-62,-46,-70,-105,124}, 64))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-8,-44,-112,-102,98,71,46,4}, 21))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{120,91,52,41,-25,-47,-75,-128,116,67,39,49,-7,-61,-96,-113,103}, 25))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,84,80,53,24,-14,-28,-65,-127,104}, 164))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,85,48,29,-22,-15,-95,-123,104,79,39,27,-30,-43,-102,-114,112,77,47}, 182))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,101,79,46,14,-9,-64,-52,-72,-113,126,78}, 136))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-115,-126,117,78,34}, 117))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{35,7,-18,-55,-91,-103,108,119,44,3,-4}, 79))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{75,57,9,-13,-33,-79,-110,114,106,53,7}, 61))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{0,40,-40,-12,-113,-69,90}, 78).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{101,19,36,-36,-5,-111,-85,77,98,6}, 51).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{101,16,55,-52,-12,-112,-71,67}, 54).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,65,-8,-112,-47,-107,50,5,50,87,-72,15,-82,-53,62,75,108,124,-24,-127,-25,74,100,5,77,1,-90,-118,-34,-6,-15,123,28,97,24,-79,-100,-75,-46,45,82,118,111,-17,-120,-13,-116,45,26,41,79,-118,-58,-29,-59}, 187), com.pp.gossiphub.Guard.d(new byte[]{-31,-76,-125,124,71,34,2,-85,-58,-90,-117,108,67,33,68,-20,-48,-31,-123,-121,110,84,46,30,-2}, 178)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{53,20,-9,-37,-73,-107,79,72,47,0,-23,-40}, 86), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,72,-7,-98,-23,-106,51,51,51,84,-87,-48,-24,-23,109,10,99,10,-82,-91,-89,-64,61,-124,35,68,-121,-64,-103,-12,-99,58,26,58,94,-97,-41,-16,-22,-76,83,116,72,-16,-120,-47,-115,43,44,42,79,-109,-57,-31,-30,-66,-125,34,71,-113,-1,-104,-38,92,123,28,78,24,-80,-79,-75,-46,61,-110,49,86,-128,-50,-21,-6,107,12,97,-56,-25,-128,-9,-124,37,55,33,70,94}, 188), com.pp.gossiphub.Guard.d(new byte[]{-34,-40,-77,-118,96,94,41,75,-1,-39,-84,-122,114,64,32,89,-94,-43,-88,-74,-115,61,91,58,23,-4,-104,-66,-123,53,88,60,17,-6,-43,-85}, 146))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-78,-41,22,79,104,71,-20,-115,-21,-119,47,32,38,67,-101,3,-94,-57,19,-65,94,123,105,-5,-99,-44,-104,49,25,53,82,-83,-46,-9,-17,111,8,115,12,-83,-104,-87,-50,16,-122,37,66,-103,-62,-26,-25,-97,56,40,-4,27,-68,-128,-72,-47,12,85,115,126,-14,-105,-53,-113,41,42,-30,-59,36}, 82), com.pp.gossiphub.Guard.d(new byte[]{51,-25,-53,-82,-121,98,68,46,72,-14,-42,-95,-123,119,71,50,64,89,-66,-34,-67,-113,123,85,55,16,-72,-101,-6}, 112)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{59,23,-31,-47,-96,-122,78,70,42,28,-2,-59,-92,-124,86,75,40,2,-32}, 87), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-1,-55,-71,-120,110,102,46,18,-28,-58,-67,-100,124,110,62,14,-29,-56}, 127), com.pp.gossiphub.Guard.d(new byte[]{9,121,70}, 56));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{7,-32,-58,-104,-108,96,85,54,11,-13,-59,-37,-127,-117,121,73,41,16,-9,-39,-119,-106,123,87,55}, 106), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{80,58,14,-4,-53,-93,-87,119,65,58,30,-11,-17,-90,-118}, 60), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-26,-33,-87,-118,106,69,39,61,-12,-46,-45}, 106), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-15,-57,-83,-123,-98,109,88,3,21,-11,-51,-67,-124}, 131), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{49,4,-55,-45,-69,-127,113,84,15,26,-2,-55,-83,-97,111}, 88), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{65,42,3,-25,-36,-94,-120,100,74,32,7,-34,-51,-48,-70,-104}, 44), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-83,-66,-105,115,72,62,20,-8,-42,-76,-109,74,89,54,1,-30,-47,-88,-117}, 192), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-41,-79,-103,122,92,14,4,-22,-62,-88,-117,121,75,36}, 182), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-94,-122,108,73,81,1,9,-7,-41,-65,-98,106,86,59}, 195), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-40,-97,56,3,60,93,-86,-39,-1,-6,118,19,121,19,-76,-113,-80,-55,62,-115,44,77,-96,-55,-18,-39,102,3,87,3,-91,-66,-96,-7,-64,-67,92,125,85,-7,-98,-23,-106,50,43,51,84,-71,-48,-23,-47}, 34), com.pp.gossiphub.Guard.d(new byte[]{-110,-120,100,70,47,7,-95,-44,-48,-2,-113,121,90,57,17,-72,-60,-77,-121,98,86,32}, 199))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,117}, 138));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{25,-8,-37,-65,-109,113,107,52,19,-4,-43,-68}, 122), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{24,-24,-57,-119,-128,100,87,51,5,-11}, 121));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,96,-10,-110,-45,-109,52,31,-16,15,-88,-66,108,-117,44,27,40,65,-72,-59,-30,-28,98,7,120,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,54,47,72,-89,-52,-19,-53,105,15,64,6,-93,-69,99,-126,39,24,95,120,83,-4,-100,-41,-103,62,29,54,83,-68,-45,-11,-4,112,9,102,-52}, 185), com.pp.gossiphub.Guard.d(new byte[]{-106,-107,103,83,61,31,-24,-114,-21,-52,103,67,42,13,-23,-43,-96,-60,112,91,47,3,26,-6,-100}, 213))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,12,51,84,-82,-48,-23,-9,109,11,70,10,-81,-67,103,-122,35,8,35,69,-116,-64,-103,-15,-99,58,11,58,94,-107,-41,-16,-48,-76,83,116,72,-16,-120,-47,-115,43,44,42,79,-109,-57,-31,-30}, 118), com.pp.gossiphub.Guard.d(new byte[]{77,68,50,24,-70,-33,-71,-98,122,80,48}, 30))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{87,32,29,-2,-59,-69,-126,104,90,37,9,-9}, 48).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-32,-34,-77,-124,107,89,36,2,-2}, 146).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-51,-91,-115,100,89,42,26,-14,-49,-74,-127,113}, 174).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{20,-28,-52,-92,-121,125,92,57,1,-21,-33}, 119).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-59,-67,-99,120,80,61}, 181).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{50,7,-11,-44,-67,-97,116,64,57,3}, 86).equals(id)) {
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,103,20,-75,-116,-79,-42,8,78,107,64,-21,-115,-60,-120,33,22,37,67,-124,-62,-25,-48,-97,56,2,-4,25,-102,-101,120,-105,48,31,52,84,-97,-47,-10,-35,110,10,75,-53,-22,-113,-8,-121,33,34,36,69,-93,-63,-26,-32}, 151), com.pp.gossiphub.Guard.d(new byte[]{103,3,43,-38,-26,-108,-68,36,-63,-62,-61,-96,-51,-5,-100,-72,66,26,13,55,-73,-26,-103,-75,74}, 43))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{9,41,-53,-119,-111,-83,78,116}, 71).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-99,-67,95,29,29,33,-62,-8}, 211) : com.pp.gossiphub.Guard.d(new byte[]{-31,-99,-66,68}, 179));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,103,12,-84,-89,-87,-50,53,70,98,105,-29,-124,-18,-128,-39,32,93,122,83,32,25}, 143), com.pp.gossiphub.Guard.d(new byte[]{-118,-103,101,68,104}, 204)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{-125,-19,-63,-32,-72,-115}, 163) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,34,35,68,-85,-64,-103,-1,-99,59,60,58,95,-121,13,118}, 102), com.pp.gossiphub.Guard.d(new byte[]{-21,-83,-104,122,78,60,28,-83,-106}, 190)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,53,47,73,-128,-52,-19,-59,105,14,121,6,-93,-79,-93,-59,12,64,25,65,29,-70,-124,-70,-33,53,-105,-10,23,-108,-111,114,81}, 114), com.pp.gossiphub.Guard.d(new byte[]{98,33,21,-23,-23,-37,-3,-36,-7,-70,-5,88,-73}, 35)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-54,119,16,64,20,-75,-109,113,80,109,46,111,-52,43,-54,-17,-40,103,0,122,4,-91,-125,-95,-58,-64,126,27,114,-37,-6,-97,-14,-105,49,56,52,85,-94,-47,-9,-16,110,10,71,11,-84,-75,-88,-63,46}, 58), com.pp.gossiphub.Guard.d(new byte[]{116,56,21,-2,-47,-73,-46,49,-46,-49,-52,-83,-116,-103,-113,109,77,34,11,-91,-10,-90,-109,116,73,77,59,25}, 56)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,43,88,113,72,-11,-110,-44,-110,55,8,47,73,-118,-52,-19,-62,105,15,74,6,-93,-100,121,66}, 91), com.pp.gossiphub.Guard.d(new byte[]{19,23,-2,-39,-75,-119,124,2,119}, 95)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{63,30,-65,-4,57,-102,-7}, 31) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,85,18,-73,-104,-81,-56,63,76,109,127,-23,-114,-26,70,-91,70,67,64,33,0}, 149), com.pp.gossiphub.Guard.d(new byte[]{120,33,27,-15,-41,-14,-47,-14,-81,-20,77,-84}, 55)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,49,66,103,117,31,-72,-100,124,91,120,57,122,-41,54,-43,-14,-39,114,22,93,15,-88,-97,-84,-52,7,73,110,72,-26,-125,-6,-125,36,9,-32,63,88,-69,-36,-4,-3,121,30,65,22,-78,-75,-77,-44,57}, 69), com.pp.gossiphub.Guard.d(new byte[]{101,39,4,-19,-64,-96,-61,34,-61,-64,-3,94,-67,-22,-78,-97,110,24,7,26,-12,-38,-96}, 41)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,124,-7,-98,-3,-106,51,21,51,85,-106,-48,-23,-15,-83,78,75,80}, 188), com.pp.gossiphub.Guard.d(new byte[]{-24,-84,-97,123,77,61,87,116,53,110}, 189)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,83,-8,-112,-37,-107,50,1,50,86,-105,15,-84,-19,54}, 187), com.pp.gossiphub.Guard.d(new byte[]{-13,-65,-120,114,88,50,89,122,55,108}, 191)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,59,80,104,99,-19,-118,-7,-118,46,37,39,64,-86,-60,-27,-36,97,6,23,-2,31,-100,-127}, 83), com.pp.gossiphub.Guard.d(new byte[]{1,28,-18,-64,-66,-52,-23,-86,-13}, 81)));
                btnAct.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 10, 0, 0));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{68,101,78,-31,-122,-128,-66,-37,36,91,125,116,-8,-111,-14,-107,50,13,50,87,-96,-49,-24,-46,108,13,110,-55,-22,-89,-4}, 164), com.pp.gossiphub.Guard.d(new byte[]{-33,-33,-83,-103,126,90,38,84,113,50,107}, 155)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{38,8,-5,-45,-103,-126,101,78,39,62,-23,-5}, 74), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{91,55,6,-32,-20,-75,-112,125,74,17,4,-24}, 55), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-27,-122,-69,82,123,111,61,-39,-19,-103,-66}, 180))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-38,-12,-121,-89,50,100,3,42,-54}, 150));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{-101,-109,105,87,33,67,-86}, 200) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{10,31,-91,-24,-86,-128,115,65,77,39,93,-76}, 71) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,123,-4,-99,-16,-103,62,31,54,83,-86,-45,-12,-63,-80,79,104,107,-20,-115,-30,-119,46,21,38,67,-111,3,-94,-57,21,127,24,109,28,-67,-124,121,-104,49,33,53,83,-108,-46,-9,-34,111,8,117,12,-83,-124,-87,-49,5,70,99,93,35,10}, 191) + libCount + com.pp.gossiphub.Guard.d(new byte[]{55,29,-66,-5,14,-103,56,81,-68,-43,-13,-2,114,23,98,15,-87,-86,108,-117,44,5,40,65,-72,5,-92,-59,58,65,103,88,30,-69,-93,-69,-36,38,88,113,116,-11,-110,-21,82,113,22,89,14,-86,-83,-85,-52,59,72,96,103,-27,-126,-21}, 30),
                         com.pp.gossiphub.Guard.d(new byte[]{116,14,19,49,-34,-9,-98,-66,57,127,22,59,-48,-25,-13,-38}, 33) + libCount + com.pp.gossiphub.Guard.d(new byte[]{-27,-53,-24,-87,-22,71,-46,-28,-108,-61,78,96,21,17,61,-43,-100,-108,-88,57,123,22,36,-47}, 204))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-76,-53,-20,-59,-88,71,96,114,-28,-124,-59,-127,38,49,94,123,68,59,-38,-1,-21,-73,86,115,94,-13,-107,-36,-112,41,28,45,75,-122,-54,-17,-57,103,0,123,4,-91,-118,-95,-58,-57,126,27,114,27,-67,-69,-72,-47,47,-107,-4}, 206) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-6,-106,-75,56,100,2,58,-58,-10,-108,-93,95,97,26,77,-53,-22,-121,-84,91,7,110}, 187) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{11,97,-126,-1,60,-99,-116,-73,91,119,11,87,-80,-107,-110,-74,83,101,5,61,-53,-2}, 34)));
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-42,99,4,127,0,89,-103,-35,-6,-41,122,30,85,23,-80,-123,-76,-44,21,81,118,95,-18,-117,-13,-117,44,13,40,64,-127,5,-92,-59,13,65,102,88,-34,-3,-102,-52,-102,62,63,55,80,-69,20,-77,-44,57,80,104,105,-19,-118,-52}, 38), com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-63,77,126,74,62,20,-69,-45,-73,-40,90,79,117,56,-6,-48,-93,-111,125,87}, 163))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{-65,-40,8,92,124,113,-7,-98,-1,-106,50,63,-13,18,-73,-74,-81,-56,37,76,109,88,-23,-114,-46,70,101,2,86,2,-89,-112,-33,-8,-61,-68,91,124,110,-8,-112,-47,-107,50,29,-14,17,-74,-123,-82,-53,50,75,108,122,-24,-128,-39,-123,34,29,-30,1,-90,-80,-34,-5,-62,123,29,70,24,-79,-98,-75,-46,44}, 95), com.pp.gossiphub.Guard.d(new byte[]{43,-21,-125,-105,-113,108,112,93,54,25,-1,-102,-98,-103,122,83,38,84,-54,-41,-91}, 101)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,34,44,77,-115,9,-88,-63,46,69,98,93,-30,-121,-18,-65,-39,26,-100,59,92,-116,-40,-16,-3,117,18,123,18,-74,-69,111,-114,43,59,43,77,-114,-56,-31,-56,-91,68,101,72,-31,-122,-127,-66,-37,15,91,125,102,-8,-111,-24,85,116,21,125,17,-74,-111,-82,-54,19,75,108,65,-24,-127,-7}, 111), com.pp.gossiphub.Guard.d(new byte[]{-121,-121,39,97,36,9,-26,-47,-31,-90,-112,107,83,56}, 201)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{13,9,-13,-55,-65,-39,-8,-111,-13,-107,51,52,50,87,-123,-49,-23,-22,-84,75,108,126,-24,-128,-63,-123,34,13,-30,1,-90,-71,-34,-6,-5,123,28,79,24,-80,-73,-75,-46,59,-110,49,86,-118,-50,-21,-55,107,12,101,8,-95,-104,101,-124,37,27,33,71,120,-2,-101,-3,-101,60,7,56,81,-90,-43,-13,-12,114,23,96,-49,-18,-117,-2,-117,44,23,40,65,-127,-59,-30,-37,98,6,71,63,88,-75,-36,-4,-9,121,30,111,-42,-11,-110,-1,-110,55,14,47,72,-110,-52,-19,-62,-87,72,97,67,-27,-125,-60,-126,39,53,95,121,122,60,-37,-4,-20,120,16,93,21,-78,-110,114,-111,54,31,46,75,-77,-53,-20,-56,104,1,121,5,-94,-115,98,-127,38,10,94,123,76,-5,-99,-40,-104,49,30,53,81,-73}, 94), com.pp.gossiphub.Guard.d(new byte[]{-109,-126,96,89,62,9,-85,-7,-67,-121,117,67,101,11,-15,-126,-75,-127,-113,62,73,52,30,-70,-14,-67,-114,54,87,33,7,-26,-34,-66,-49,103,67,108,3,-17,-56,-84,-126,116,5,48,12,-94,-45,-91,-69,-101,120,81,123,27,-71,-44,-66,-107,112,90,32,23,-65}, 209))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-112,-44,-11,-38,113,23,66,14,-85,-125,107,-118,47,0,39,64,-69,-60,-27,-52,-95,64,25,120,29,-70,-124,-70,-34,7,87,113,114,52,-45,-12,-55,112,9,112,13,-86,-101,-86,-50,5,71,96,127,36,-61,-28,-12,96,57,14,61,91,-100,26,-71,-34,49,86,114,115,-13,-108,-57,-112,40,47,45,74,-93,10,-87,-50,2,70,99,65,-29,-124,-19,-128,-39,32,-99,60,93,-94,-39,-2,-55,118,19,100,19,-75,-68,-80,-55,20,-115,44,77,-97,-55,-17,-22,102,3,118,3,-92,-98,-96,-8,-31,125,26,101,26,-65,-120,119,-106,51,33,51,84,-95,-48,-24,-17,109,10,99,10,-84,-116}, 215), com.pp.gossiphub.Guard.d(new byte[]{51,-12,-36,-28,-126,108,78,52,55,27,-17,-100,-88,-97,120,74,52,30,-75,-33,-74,-117,102,95,61,10,-83,-61,-71,-54,106,68,34,7,-9,-124,-70,-115,116,82,31,45,24,-3,-55,-71,-111,56,81,63,25,-32,-42,-96,-33}, 103)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-31,-104,49,8,53,82,-93,-46,-10,-3,111,8,87,-52,-21,-116,-36,-120,32,43,37,66,-79,-62,-25,-33,-97,57,34,60,93,-92,-39,-2,-57,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94}, 27), com.pp.gossiphub.Guard.d(new byte[]{-57,-49,-89,-128,114,63,109,56,29,-23,-39,-79}, 132)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{124,58,2,-2,-50,-22,9,-82,-127,-90,-62,3,67,100,119,-32,-72,-65,-67,-38,51}, 47), com.pp.gossiphub.Guard.d(new byte[]{-116,-97,99,92,57,12,-88,-12,-78,-118,118,70}, 206)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-1,-61,60}, 206);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-101,-45,-12,-10,-80,79,104,122,-20,-116,-51,-119,46,9,38,66,-125,-61,-28,-47,-96,127,24,111,28,-67,-124,-71,-34,16,86,115,76,-13,-107,-42,-112,41,6,45,75,-122,-54,-17,-48,-89,70,99,98,-29,-124,-23,-128,-39,44,93,122,110,58,-39,-2,-30,118,19,100,19,-76,-113,112,-113,40,5,44,76,-115,-55,-18,-32}, 214), com.pp.gossiphub.Guard.d(new byte[]{-53,-54,-89,-116,40,107,41,6,-17,-58,-90,-63,-30,-97,-100,125,63,-13,-43,-74,-117,114,22,52,84,-61,-34,-80,-98}, 140))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-10,90,121,30,113,22,-77,-117,-77,-44,57,-112,-25,-39,45,104,42,19,-6,-127}, 29), com.pp.gossiphub.Guard.d(new byte[]{-72,-114,-119,-115,114,89,105,56,-21,-57,-85}, 143))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{107,13,96,8,-96,-128,101,-124,37,4,33,70,64,-2,-101,-12,91,-78,-118,-24,-41,82,84,45,0,-69}, 139), com.pp.gossiphub.Guard.d(new byte[]{-104,-6,-55,76,70,63,22,-92,-13,-82,-128,110}, 171))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,110,27,-68,-121,-72,-47,17,85,114,88,-14,-105,-49,-113,40,19,44,77,-115,-55,-18,-55,-90,-115,-120,-118,100,68,52,54,19,-8,-107}, 158), com.pp.gossiphub.Guard.d(new byte[]{93,89,41,11,-7,-59,-90,-113,41,120,43,7,-21}, 17))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyTg = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,29,71,96,90,-28,-123,-22,-127,38,59,94,122,123,59,-38,-1,-3,119,17,88,20,-75,-99,-79,-42,49,78,107,77,-21,-116,-25,-120,33,25,37,66,-85,-62,-25,-11,-97,57,58,-4,27,-68,-105,-72,-48,17,85,114,75,-14,-106,-41,-113,40,49,-20,11,-84,-113,-88,-63,57,69,98,75,34,9,20,58,18,-8,-37,-87,-101,116,17}, 74), com.pp.gossiphub.Guard.d(new byte[]{107,61,30,-90,-21,-85,-108,34,-61,-64,-3,94,-34,-45,-75,-114,120,91,35,86,-44,-48,-66,-101,127,16,103,58,-24,-64,-82,-115,123,73,42,79}, 41)),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-112,-60,-27,-35,97,6,23,62,91,-72,-37,-3,-2,-72,87,112,112,-12,-108,-33,-111,54,0,46,75,-78,-53,-20,-56,104,1,104,5,-94,-100,-94,-57,40,127,24,72,28,-68,-67,121,-104,49,24,53,83,-108,-46,-9,-56,111,9,74,12,-83,-74,105,-120,33,0,37,66,-68,-62,-25,-56,95,-74,-23,-71,-105,127,94,42,22,-5,-100}, 199), com.pp.gossiphub.Guard.d(new byte[]{104,60,17,-89,-24,-86,-109,35,-64,-63,-62,95,-35,-46,-78,-113,123,90,44,87,-41,-47,-71,-102,124,17,120,59,-21,-63,-87,-116,120,72,37,78}, 42))));
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,61,78,107,82,-21,-116,-50,-120,33,30,37,67,-124,-62,-25,-56,-97,57,48,60,93,-94,25,-72,-47,3,85,115,115,50,-47,-10,-23,110,11,87,11,-83,-82,119,71,102,3,75,3,-92,-73,-96,-7,-42,125,26,100,-38,-7,-98,-15,-106,51,11,51,84,-71}, 81), com.pp.gossiphub.Guard.d(new byte[]{95,81,46,30,-5,-35,-95,-41,94,84,34,22,-78,-6,-75,-106,49,13,13,8,-2,-64,-66,-122,114,64}, 30))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,1,44,77,-94,-55,-17,-22,102,3,99,-61,-30,-121,-43,-65,-40,45,92,124,123,-7,-98,-1}, 111), com.pp.gossiphub.Guard.d(new byte[]{122,52,24,-27,-48}, 57)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{106,73,-12,-121,-26}, 74) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{73,37,16,-10,-2,-89,-66,-109,120,99,50,30}, 37), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{-63,-31,-125,-63,89,101,6,60}, 143).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{-43,-11,-105,-43,69,121,26,32}, 155) : com.pp.gossiphub.Guard.d(new byte[]{32,-34,-1,-101}, 114),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{11,-9,-44,-67,-112,96,91,59,5}, 121).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-40,-75,-108,54,69,57,22,-1,-42,-90,-33,120,70,58}, 187).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-84,-122,108,67,56,9,-5,-35,-82,-107,96,86}, 207).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-5,-40,-69,-37,70,82,43,54,-15,-62,-89,-125,107,5,9,1,-23,-56,-75,-90,118,86,43,18,-27,-19}, 152).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{59,5,-17,-59,-96,-100,127,88,62,10,-4}, 88).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-126,119,94,56,14,-8,-48,-68,-122,97,11,39,17,-5,-47,-76,-80,-109,116,82,62,8}, 115).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{99,91,63,26,-18,-61}, 19).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-45,-96,-125,35,92,34,4,-89,-62,-90,-117}, 176).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{82,39,21,-12,-35,-65,-108,96,89,35}, 54).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,53,16,-3,-54,-32,-119,126,74,45,6,-26,-61,-87,-110,106}, 214).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,79,9,-82,-72,-90,-62,15,-125,34,71,-107,-1,-103,-62,-100,60,61,57,94,-65,-42,-13,-52,-77,82,119,99,47,-50,-21,-36,107,12,92,8,-96,-95,-91,-62,28,-115,33,70,122,-2,-102,-47,-101,60,22,56,81,-88,-43,-14,-35,114,22,91,-49,-18,-117,-53,-117,44,1,40,65,-102,-59,-29,-28,98,7,85,63,89,-112,-36,-3,-27}, 140), com.pp.gossiphub.Guard.d(new byte[]{54,-29,-63,-69,-45,81,94,57,1,-3,-115,-22,-53,88,70,43,12,-29,-47,-73,-61,45,1,1,50,19,-14,-100,-103,-107,118,75,35}, 119))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-84,-89,-87,-50,41,70,99,90,-29,-124,-15,-128,-40,19,93,122,100,58,-39,-2,-49,118,18,89,19,-76,-82,-80,-56,9,77,106,119,42,6,104,-121,32,23,36,68,-123,-63,-26,-14,-98,58,59,59,92,-85,24,-73,-48,57,84,117,76,-15,-106,-56,-114,43,6,43,76,-73,-56,-31,-34,-91,-116,-113,-108,47,0,-33,-7,-38,-79,91,125,81,-8,-112,-3,-107,51,21,-5}, 143), com.pp.gossiphub.Guard.d(new byte[]{21,8,-27,-47,-74,-63,83,107,95,58,25,-69,-107,-7,-76,114,64,48,24,-77,-16,-88,-128,110,93,62,76,-93,-26,-65,-58,39,23,-89,-28,16,-112,-12,-48,-42}, 70))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{85,114,118,-14,-105,-49,-113,41,38,-31,11,-84,-126,-88,-63,56,69,99,124,-30,-121,-2,-65,-40,45,-100,59,92,-118,24,-73,-48,45,84,116,127,-15,-106,-27,-114,43,19,43,76,-88,8,-89,-64,16,68,101,74,-31,-121,-78,-66,-37,3,91,125,116,-8,-111,-26,-107,51,56,50,87,-94,15,102,62,-19,-51,-81,-58,78,70,53,17,-85,-9,-73,-109,98,112,23}, 181), com.pp.gossiphub.Guard.d(new byte[]{115,36,4,-32,-125,-117,-123,121,79,105,78,-89,-11,-75,-127,102,70,97,51,26,-14,-40,-65,-113,117,75,120,95,-59,-44,-78,-106,61,119,49,28,-6,-126,-104,-98,120,75,39,78}, 50)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,123,-3,-102,-60,-102,62,51,-9,22,-77,-95,-77,-43,14,80,104,105,-19,-118,-29,74,105,14,84,-58,-27,-126,-42,-126,38,45,95,120,82,-4,-99,-28,-103,62,1,-10,21,-78,-97,-78,-42,17,79,104,85,-20,-116,-57,-119,46,56,38,67,-70,-61,-28,-47}, 192), com.pp.gossiphub.Guard.d(new byte[]{112,37,27,-31,-115,-113,-124,99,71,59,71,-96,-123,-121,-126,113,73,96,22,16,-9,-39,-72,-114,118,74}, 49))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,64,5,-94,-117,-94,-57,50,127,24,98,28,-67,-108,-71,-34,40,86,115,107,-13,-107,-42,-112,41,15,-19,12,-83,-127,-87,-49,6,70,98,123,-29,-123,-58,-128,-39,44,-99,60,93,-88,-39,-2,-30,-74,85,114,96,50,-47,-10,-61,110,10,77,11,-84,-111,-88,-64,11,69,98,124}, 136), com.pp.gossiphub.Guard.d(new byte[]{-46,-56,-87,-115,110,75,53,5,27,-66,-5,-87,-98,118,25,20,24,-11,-34,-12,-43,50,98,51,0,-4,-56,-20,-87,101,70,59,19}, 135))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-71,-34,47,86,114,121,-13,-108,-1,-112,41,16,45,74,-69,-54,-18,-27,103,0,90,-60,-29,-124,-13,-128,-40,25,93,122,86,-6,-98,-33,-105,48,7,-12,19,-76,-99,-80,-55,48,77,106,108,-22,-113,-30,-121,32,27,36,69,-70,1,104,19,8,-77,-100,59,93,-66,21,-73,-47,50,84,116,84,-15,-105,-23,71,-83,-121,-21,10,-81,-83,-89,-64,26,68,100,105,44,-64,-103,-1,-99,59,54,58,95,-88,-41,-16,-53,116,21,85,17,-74,-126}, 89), com.pp.gossiphub.Guard.d(new byte[]{-29,-94,-113,127,88,107,38,-20,-34,-94,-118,37,102,58,18,-32,-45,-52,-2,-43,80,77,116,89,-87,85,86,102,37,3,98,88,-80,-124,-18,-84,121,95,37,68,-52,-43,-81,-109,97}, 176)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,38,26,94,123,99,-5,-99,-46,88,119,16,123,20,-75,-116,-79,-42,8,78,107,68,-21,-116,-9,-120,33,22,-27,4,-91,-73,-95,-57,-32,126,26,91,27,-68,-111,-72,-47,46,-107,52,85,-127,17,-80,-55,18,77,107,108,-22,-113,-26,-121,32,29}, 97), com.pp.gossiphub.Guard.d(new byte[]{10,31,-3,-57,-25,-85,108,74,38,16,-95,-29,-48,-73,-109,111,27,124,89,-37,-59,-81,-123,96,92,114,54,-11,-62,-67}, 75))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,60,85,114,77,-14,-105,-61,-113,41,50,44,77,-76,-55,-18,-41,-90,69,98,91,-30,-121,-2,-65,-40,45,92,124,119,-7,-98,-53,86,117,18,127,18,-74,-79,-81,-56,53,76,108,103,-23,-114,-40,70,101,2,80,-62,-31,-122,-108,-66,-38,29,91,124,75,56,-41,-16,-39,116,20,83,17,-74,-105,-82,-54,1,75,108,118}, 88), com.pp.gossiphub.Guard.d(new byte[]{76,84,45,28,-22,-105,-123,-128,102,84,55,81,-46,-64,-95,-98,120,11,108,73,-71,-118,-110,-124,116,3,0,14,-17,-20,-54,-3,-67,119,86}, 28))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,100,27,-67,-76,-72,-47,56,85,114,77,-14,-105,-32,-113,41,32,44,77,-107,9,-88,-63,52,69,99,100,-30,-121,-19,-65,-39,26,92,125,72,57,-40,-15,-38,117,18,109,18,-73,-73,-81,-56,39,76,109,84,-23,-114,-1,70,-83,-24,-75,-52,33,-64,-104,-7,80,124,28,114,25,-65,-111,-74,-46,50,-102,-14,-38,48,-49,-24,-24,108,13,85,9,-81,-84,107,-123,34,60,34,70,-115,-1,-104,-14,-100,61,4,57,94,-67}, 158), com.pp.gossiphub.Guard.d(new byte[]{-12,-85,-124,118,87,98,45,-27,-23,-37,-79,-36,89,67,41,25,-28,-59,-11,-36,95,68,127,80,-66,76,77,127,57,26,121,65,-89,-115,-27,-91,118,86,46,77,43,-1,-51}, 167)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-94,-68,-94,-58,11,-65,94,123,105,-5,-99,-58,-104,48,49,53,82,-69,18,-79,-42,28,-114,45,74,-89,-54,-18,-23,103,0,125,4,-92,-81,-95,-58,-32,126,27,98,27,-68,-119,120,-105,48,50,52,85,-70,-47,-10,-13,110,10,75,11,-84,-68,-88,-64,11,69,98,124,-30,-121,-16}, 136), com.pp.gossiphub.Guard.d(new byte[]{-45,-60,-92,-128,46,110,35,2,-28,-38,-24,-63,38,103,43,12,-15,-43,-91,-83,-115,61,117,53,16,-4,-37,-93,-103,103}, 146))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,13,74,111,64,-25,-128,-9,-124,37,29,33,70,81,-2,-101,-29,-101,60,38,56,80,-111,-43,-14,-46,-78,81,118,69,-18,-117,-13,-117,44,1,40,65,-66,5,107,67,98,7,114,63,88,-93,-36,-3,-3,121,30,122,22,-77,-116,115,-110,55,2,47,72,-104}, 77), com.pp.gossiphub.Guard.d(new byte[]{34,-8,-34,-68,-50,34,12,7,3,-1,-51,-76,-58,71,75,44,17,-11,-128,-103,-2,-79,115,88,49,89,-50,-42,-70,-128,113}, 114))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,9,48,72,-125,-51,-22,-59,106,15,118,7,-96,-107,-92,-60,15,65,102,64,-34,-3,-102,-29,-102,62,53,55,80,-118,-44,-12,-11,113,22,83,-50,-19,-118,-25,-118,47,22,39,64,-126,-60,-27,-56,97,6,1,62,91,-92,27,114,53,-18,-103,-10,21,-77,-108,127,-111,55,7,46,74,-89,-53,-19,-49,-95,-121,-19,-59,-28,-123,-57,-127,38,0,94,122,119,54,-38,-1,-25,119,17,88,20,-75,-99,-79,-42,49,78,107,70}, 115), com.pp.gossiphub.Guard.d(new byte[]{123,42,7,-9,-48,-29,-79,117,65,88,59,93,-34,-62,-86,-104,107,68,118,93,-40,-59,-4,-47,33,-51,-50,-2,-66,-98,-6,-64,40,12,102,36,-15,-41,-83,-52,84,126,78}, 40)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-19,103,0,90,4,-92,-87,97,-128,-39,11,93,123,100,-6,-98,-33,-105,48,29,52,85,-86,17,-80,-55,29,-115,44,77,-106,-55,-17,-32,102,3,106,3,-92,-103,96,-65,-40,26,92,125,82,-7,-98,-53,-106,50,51,51,84,-124,-48,-24,-29,109,10,84,10,-81,-104}, 42), com.pp.gossiphub.Guard.d(new byte[]{46,-5,-39,-93,-53,73,70,33,9,-11,-123,-30,-61,69,68,45,44,94,-44,-46,-79,-97,122,76,56,4}, 111))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-10,111,8,101,12,-83,-104,-87,-50,56,70,99,74,-29,-124,-2,-128,-39,1,93,123,124,-6,-97,-7,87,118,19,108,19,-75,-68,-80,-55,17,77,107,102,-22,-113,-25,-121,32,27,36,69,-84,-63,-26,-32,-98,59,20,59,92,-89,24,-73,-48,57,84,116,115,-15,-106,-9,-114,42,33,43,76,-106,8,-89,-64,22,-124,35,68,-84,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-57,116,20,83,-47,-16,-119,-4,-115,42,62}, 50), com.pp.gossiphub.Guard.d(new byte[]{56,-2,-56,-91,-114,104,68,100,33,-19,-50,-77,-85,-34,59,28,23,21,-6,-45,-9,-96,116,88,38,23}, 107))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-82,-53,52,75,109,100,-24,-127,-24,-123,34,29,34,71,-80,-1,-103,-48,-100,61,37,-7,24,-79,-114,-75,-45,30,82,119,111,-17,-119,-54,-116,45,54,-23,8,-95,-118,-91,-62,61,66,103,103,31,-72,-105,-68,-35,36,89,126,79,54,29,24,5,-68,-111,48,72,-87,0,-84,-52,34,73,111,76,-26,-126,-30,74,-94,-118,-32,63,88,-104,-36,-3,-27,121,31,92,-37,-11,-110,-52,-110,54,61,47,72,-94,-52,-19,-44,105,14,109}, 78), com.pp.gossiphub.Guard.d(new byte[]{12,19,-4,-50,-81,-38,74,76,54,17,-16,-108,-111,-117,97,81,60,29,-83,-124,-121,-100,39,8,118,-124,5,55,-15,-41,49,9,31,117,93,-35,-50,-82,-106,53,99,55,5}, 95)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-28,106,15,96,7,-96,-101,-92,-59,50,65,103,82,30,-69,-96,-69,-36,38,-108,-9,22,-77,-95,-77,-43,14,80,104,105,-19,-118,-29,-118,47,16,-25,6,-93,-73,99,-126,39,53,95,120,67,-4,-99,-30,-103,63,58,54,83,-117,-45,-12,-33,-80,79,104,113,-20,-116,-51,-119,46,9,38,67,-68,3,-94,-57,5,127,24,66,28,-68,-79,121,-104,49,49,53,82,-69,-46,-9,-20,111,9,74,12,-83,-65,-87,-49,10,70,99,123}, 45), com.pp.gossiphub.Guard.d(new byte[]{43,-4,-36,-88,-58,64,74,38,16,-26,-39,-109,-2,-66,115,82,52,10,-72,-111,-10,-74,97,64,38,30,-3,-113,-119,-120,97,88,106,32,-26,-51,-93,-122,112,76,48}, 106))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,29,36,68,-113,-63,-26,-15,-98,59,2,59,92,-87,-40,-16,-5,117,18,76,-46,-15,-106,-3,-114,42,43,43,76,-92,-56,-32,-31,101,2,113,-62,-31,-122,-109,-66,-37,34,91,124,126,-8,-111,-4,-107,50,13,50,87,-88,15,102,33,-6,-123,-22,9,-81,-128,107,-123,35,11,34,70,-90,-1,-103,-5,92,123,28,119,24,-80,-69,-75,-46,60,82,119,78,-17,-120,-40,-116,44,39,41,78,-65,6,-91,-62,22,66,102,109,31,-72,-110,-68,-35,36,89,126,93,63}, 103), com.pp.gossiphub.Guard.d(new byte[]{114,45,62,12,-23,-100,-105,-97,111,93,59,86,-41,-51,-93,-109,98,67,111,70,-63,-38,-27,-54,56,-54,-57,-11,-73,-108,-13,-62,76,65,71,126,62,-3,-53,-13}, 33))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-112,-71,47,111,56,24,-28,-118,-103,-124,102,95,101,-124,37,49,-31,0,89,-90,-35,-5,-10,122,31,114,23,-80,-118,-76,-43,51,-111,48,73,-101,-51,-22,-61,106,14,69,7,-96,-70,-92,-60,15,65,102,111,30,-70,-73,-69,-36,43}, 209), com.pp.gossiphub.Guard.d(new byte[]{-45,-8,-16,-82,123,89,35,75,-38,-59,-87,-98,38,3,100,48,-14,-60,-91,-69,-34,94,83,53,14,-21,-41,-69}, 146)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,41,68,100,111,-31,-122,-112,-66,-37,48,91,124,64,-8,-111,-24,-107,50,3,50,86,-105,-49,-24,-35,-84,75,108,65,-24,-127,-7,-123,35,60,34,71,-82}, 71), com.pp.gossiphub.Guard.d(new byte[]{-59,-61,-68,-54,125,71,103,51,-10,-63}, 141))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{90,126,95,57,22,114,56,-14,-57,-65,-109,103,14,31,3,-24,-63,-84,-100,39,110,44,16,-93,-119,-31,-81,-113,123,83,124,43,-5,-41,-67,-101,49,21,-76,-43,8,81,118,81,-18,-117,-26,-117,44,27,40,64,-127,5,-92,-59,21,65,103,88,30,-69,-110,-69,-35,30,88,113,70,53,-44,-11,-31,113,22,101,14,-85,-100,107,58,-39,-120,39,64,-87,-60,-27,-36,97,6,19,62,91,-82,27,-70,-33,2,87,112,71,-12,-108,-43,81,112,9,72,13,-86,-109,-86,-49,36,71,97,98,36,-61,-28,-14,-96,127,24,88,28,-67,-91,-71,-33,28,-101,53,82,-85,-46,-9,-49,111,8,84,12,-84,-89,-87,-50,18,-122,37,66,-70,-62,-25,-52,-97,57,58,60,94,-66,51}, 186) +
                        com.pp.gossiphub.Guard.d(new byte[]{93,123,83,52,25,27,24,-1,-37,-89,-45,-14,-105,-4,-113,40,19,-20,-71,101,74,35,2,-14,-42,-28,3,-92,-128,-96,-8,-13,125,26,107,26,-65,-110,-73,-48,52,84,117,76,-15,-106,-58,-114,43,4,-21,10,-81,-115,-89,-63,2,68,101,119,-31,-121,-72,126,-99,58,23,58,94,-97,-41,-16,-18,116,20,85,-47,-16,-119,-55,-115,42,49,42,78,-123,-57,-32,-2,100,5,124,1,-90,-79,-34,-5,-40,123,29,82,-40,-9,-112,-19,-108,53,48,49,86,-103,-50,-22,-31,107,12,102,8,-95,-104,101,-124,37,4,33,70,64,-2,-102,-61,-101,61,62,-8,-74,102,69,56,10,-78,81,118,67,-18,-117,-14,75,-58,-58,-85,-116,38,115,37,15,-9,-60,-32,63,88,-69,-36,-3,-59,121,30,127,22,-80,-112,89}, 189) +
                        com.pp.gossiphub.Guard.d(new byte[]{-51,-21,-62,-92,-119,-17,-76,114,68,35,6,-91,-127,32,121,123,-3,-102,-15,-102,63,14,55,80,-67,20,-77,-44,55,80,105,81,-19,-117,-44,-118,46,47,-25,6,-93,-116,-93,-60,63,-128,95,120,107,-4,-100,-35,-103,62,5,54,82,-109,-45,-12,-10,-80,79,104,120,-20,-115,-12,-119,46,62,38,66,-119,-61,-28,-12,96,56,51,61,90,-84,-38,-1,-57,119,16,113,-44,-13,-108,-23,-112,40,35,45,74,-108,-54,-18,-17,103,0,89,-60,43,-62,-25,-50,-97,57,48,60,93,-75,-39,-2,-55,118,19,65,19,-75,-68,-80,-55,54,-115,44,76,-94,-55,-17,-52,102,2,98,-54,34,-63,-26,-39,-98,59,20,59,92,-85,-40,-15,-29,-75,84,117,103,-15,-106,-1,-114,42,45,43,76,-95,9}, 45),
                        com.pp.gossiphub.Guard.d(new byte[]{-109,-17,-64,-85,127,77,124,92,-42,-40,-83,-103,117,93,116,33,-3,-46,-69,-118,122,13,4,2,-2,-119,-29,-57,73,85,33,13,-94,-15,-95,-79,-101,113,27,123,-104,25,44,-9,-122,116,90,54,30,-79,-47,-70,-102,98,1,56,19,-25,-53,-76,-58,114,77,55,10,-95,-44,-41,-69,-35,123,90,55,28,-74,-67}, 162) +
                        com.pp.gossiphub.Guard.d(new byte[]{-92,-101,-12,-93,123,82,59,79,-51,-62,-91,-123,121,9,39,21,-90,-9,-85,-128,105,68,52,44,94,-5,-50,-76,-105,57,92,37,25,-27,-48,-68,-123,127,28,111,11,-29,-40,-82,-104,41,94,38,10,-16,-63,-29,-125,111,68,31,42,28,-20,-101,-101,-119,104,91,47,85,-5,-63,-14,-67,127,76,37,77,-38,-54,-90,-100,109,9,76}, 150) +
                        com.pp.gossiphub.Guard.d(new byte[]{123,73,-90,-10,-95,-113,103,66,52,127,89,-50,-56,-70,-99,124,31,119,31,-5,-108,-73,-128,126,64,43,1,-6,-62,-21,-98,102,8,37,31,-11,-59,-80,-111,33,83,75,63,26,-7,-56,-6,-102,116,82,55,27,-8,-54,-14,-39,101,95,110,25,-29,-117,-89,-120,112,7,10,19,-86,-125,-16,-44,48,54,31}, 72)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{47,73,-86,2,107,77,-59,-55,-78,-120,102,76,99,33,-23,-63,-48,-83,-35,95,73,47,16,-21,-46,-92,-43,63,19,29,1,-11,-63,-18,-67,109,69,47,5,-81,-121,38,67,-98,-61,-28,-33,96,57,20,61,90,-87,-38,-2,-1,-73,86,115,99,-13,-107,-42,-112,41,0,45,75,-116,-54,-17,-40,-89,70,99,119,-29,-124,-21,-128,-39,46,-99,-116,-85,58,-39,-2,-37,118,19,106,19,-76,-99,-80,-55,60,-115,44,77,-112,-55,-18,-43,102,2,67,-61,-30,-121,-58,-65,-40,37,92,125,86,-7,-97,-48,86,117,18,64,-46,-15,-106,-54,-114,43,51,43,77,-126,5,-89,-64,61,68,101,93,-31,-122,-90,-66,-38,17,91,124,108,56,-41,-16,-52,116,21,126,17,-73,-88,-82,-56,40,-95}, 207) +
                        com.pp.gossiphub.Guard.d(new byte[]{-87,-49,47,-120,-27,-89,108,75,47,19,95,-79,-99,-102,-114,127,85,120,88,-74,-9,-69,-100,97,69,112,-113,40,1,44,76,-115,-55,-18,-4,102,2,67,-61,-30,-121,-57,-65,-40,7,92,124,119,-7,-98,-52,-106,51,10,51,84,-65,-48,-23,-54,109,11,64,-54,-23,-114,-1,-122,35,38,35,68,-105,-64,-104,-45,-99,58,20,58,95,-90,23,-74,-45,38,83,116,78,-16,-119,-40,-115,43,44,-22,-88,120,87,42,28,-92,67,100,100,-32,-71,-101,-67,-38,55,90,127,70,55,17,23,27,-4,-63,-91,-48,78,66,33,75,-85,74,111,78,-25,-128,-6,-124,37,10,33,69,91,20}, 73) +
                        com.pp.gossiphub.Guard.d(new byte[]{-120,32,15,-21,-60,36,110,36,22,26,-14,-102,-4,27,-68,-68,-72,-47,60,85,114,69,-14,-105,-8,79,110,11,106,11,-84,-106,-88,-64,25,69,99,100,34,-63,-26,-19,-98,58,59,59,92,-76,-40,-16,-15,117,18,97,-46,-15,-106,-55,-114,43,4,43,76,-69,-56,-31,-13,-91,68,101,119,-31,-122,-113,-66,-38,29,91,124,81,56,-41,-16,-6,116,21,126,17,-74,-83,110,74,-51,-34,-66,-122,37,99,52,12,-14,-58,-27,-63,-32,-71,-110,-67,-37,22,90,127,87,-9,-112,-7,-108,53,11,49,86,-79,-50,-21,-36,-85,74,111,125,-25,-128,-11,-124,36,35,33,70,87,63}, 104),
                        com.pp.gossiphub.Guard.d(new byte[]{-117,-9,-40,67,87,37,84,-76,-2,-80,-123,97,77,37,76,-56,-62,-88,-121,116,6,6,22,-10,-53,-78,-123,-115,62,22,124,52,-22,-36,-74,-41,70,84,58,22,-2,-106,-16,13,-114,-71,108,10,-1,-35,-89,-54,117,92,42,0,-15,-127,-95,-86,-118,114,81,58,14,-16,-37,-74,-102,121,77,125,120}, 186) +
                        com.pp.gossiphub.Guard.d(new byte[]{-28,-37,52,99,59,18,-5,-113,-115,-126,101,69,57,73,-89,-121,-128,-112,97,79,98,78,-96,-35,-47,-78,-113,111,26,48,22,-73,-46,-89,-101,99,86,62,7,-31,-114,-84,-126,111,10,61,9,-9,-122,-124,-108,115,78,56,64,16,-20,-99,-98,-108,117,74,44,87,-41,-39,-72,-35,24}, 214) +
                        com.pp.gossiphub.Guard.d(new byte[]{-83,-109,-4,-82,105,92,120,80,-38,-48,-94,-106,126,22,112,9,-31,-33,-20,-89,111,95,45,11,-90,-25,-67,-109,99,82,51,127,86,-48,-35,-93,-38,85,78,121,86,-92,-124,-29,-37,49,22,111,26,-30,-53,-84,-122,108,8,6,19,-15,-53,-18,-90,115,73,73,59,92}, 158)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-13,93,-78,-106,-100,-114,123,67,47,3,-86,-22,-70,-98,118,81,43,67,-49,-56,-82,-70,-116,61,104,34,25,-10,-41,-71,-42,62,20,28,2,-12,-34,-17,-66,108,66,46,6,-82,-120,39,64,-97,-60,-27,-36,97,6,21,62,91,-82,-37,-3,-2,-72,87,112,98,-12,-108,-43,-111,54,1,46,74,-117,-53,-20,-39,-88,71,96,118,-28,-123,-24,-127,38,47,-98,61,90,-73,-38,-1,-58,119,16,121,20,-75,-128,113,-112,41,40,45,74,-77,-54,-17,-60,103,1,66,-60,-29,-124,-46,64,-97,56,56,60,93,-123,-39,-1,-4,-69,85,114,75,-14,-105,-17,-113,40,52,44,76,-121,-55,-18,-14,-90,69,98,90,-30,-121,-20,-65,-39,26,92,126,94,19}, 22) +
                        com.pp.gossiphub.Guard.d(new byte[]{-121,33,13,-22,-61,65,78,41,49,13,-67,-109,-5,-87,108,74,48,19,-75,-101,-13,-75,116,93,60,78,109,10,103,10,-82,-81,-89,-64,30,68,100,101,33,-64,-103,-39,-99,58,33,58,94,-107,-41,-16,-18,116,21,108,17,-74,-127,-82,-53,40,75,109,98,40,-57,-32,-35,100,5,64,1,-90,-119,-34,-6,-15,123,28,118,24,-79,-120,117,-108,53,20,49,86,-80,-50,-22,-13,107,13,78,-56,70,86,53,8,-6,-126,33,70,83,-2,-101,-30,91,-42,-42,-69,-100,54,99,53,31,-25,-44,-16,15,-88,-117,-84,-51,53,73,110,79,-26,-128,-32,105}, 103) +
                        com.pp.gossiphub.Guard.d(new byte[]{122,30,113,-39,54,18,24,22,-28,-44,-68,-56,46,-51,-22,-51,106,15,119,7,-95,-70,-92,-60,5,-127,32,121,76,-3,-101,-36,-102,63,21,55,81,-110,-44,-11,-64,-79,80,105,104,-19,-118,-29,-118,47,26,39,64,-112,4,107,-126,39,14,95,121,112,-4,-99,-11,-103,62,9,54,83,-127,-45,-11,-4,112,9,118,-51,-20,-116,-30,-119,47,1,38,66,-94,10,98,-127,38,12,-98,-6,-67,110,78,54,85,-61,-41,-91,-45,51,-46,-9,-56,111,9,64,12,-83,-128,-87,-50,56,70,99,69,35,-62,-25,-11,-97,56,21,60,92,-105,-39,-2,-24,118,18,89,19,-76,-127,-80,-56,5,77,106,89,42,-55,-18,-14,102,3,116,3,-91,-96,-96,-7,-42,-68}, 154),
                        com.pp.gossiphub.Guard.d(new byte[]{-69,-121,-24,-77,103,85,100,68,-50,-64,-75,-79,-99,117,28,24,8,-32,-56,-93,-103,53,121,58,28,-12,-62,-17,-70,116,79,36,5,-25,-120,-20,-58,74,84,38,12,-95,-16,-34,-80,-104,112,28,122,13,-9,-105,-73,-128,96,92,127,18,-1,-63,-96,-120,111,95,100,99}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{78,-75,-102,-119,-111,116,93,117,55,-4,-37,-65,-125,47,1,109,63,-2,-40,-82,-115,39,9,101,35,-26,-49,-78,-64,-106,112,29,56,9,-11,-55,-68,-104,97,91,116,18,-4,-43,-16,-101,111,93,108,42,-6,-39,-92,-98,38,74,54,67,-50,-50,-93,-76,-34,75,93,55,15,-4,-106,-35}, 124) +
                        com.pp.gossiphub.Guard.d(new byte[]{-92,-104,-11,-95,96,87,113,87,-61,-53,-69,-119,103,13,105,14,-24,-44,-27,-88,102,84,36,12,95,-36,-60,-84,-102,105,74,120,95,-37,-44,-84,-45,94,71,126,79,-68,-99,-4,-62,42,15,104,52,-10,-64,-95,-121,34,114,37,51,27,-2,-56,-76,-120,56}, 151)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-114,42,11,-27,-54,46,100,38,19,-21,-57,-85,-62,81,73,81,126,55,-3,-42,-6,-46,56,120,38,16,-6,-109,-126,-112,126,74,34,74,-84,75,108,115,-24,-127,-8,-123,34,9,34,71,-78,-1,-103,-38,92,123,28,78,24,-80,-79,-75,-46,61,82,118,119,-17,-120,-3,76,107,12,90,8,-95,-116,-91,-62,51,-126,33,70,83,-2,-101,-30,-101,60,21,56,81,-92,21,-76,-43,20,81,118,87,-18,-117,-32,-117,45,46,-24,7,-96,-74,100,-125,36,36,32,121,97,-3,-101,-48,87,121,30,111,22,-77,-117,-77,-44,8,80,104,99,-19,-118,-34,74,105,14,126,6,-93,-120,-93,-59,6,64,26,122,-9}, 110) +
                        com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-36,-67,-110,-110,-97,102,64,62,76,-92,-118,-103,-127,105,85,101,75,-93,-32,-82,-113,-116,106,88,46,8,-70,89,126,91,-10,-110,-45,-109,52,42,48,72,-119,13,-84,-51,13,73,110,125,-26,-126,-55,-125,36,58,32,121,64,-3,-102,-11,-102,63,28,55,81,-98,20,-77,-44,41,80,105,108,-19,-118,-35,-118,46,37,39,64,-86,-60,-27,-36,-95,64,25,120,29,-70,-124,-70,-34,7,87,113,114,52,114,34,1,-4,-42,-18,13,-86,-121,-86,-49,54,-121,-118,-118,103,72,98,55,-31,-13,-53,-72,-36,-5,-100,-1,-104,49,9,53,82,-69,-46,-12,-44,-123}, 54) +
                        com.pp.gossiphub.Guard.d(new byte[]{37,67,-86,12,97,71,44,-22,-36,-69,-98,61,25,-72,-47,48,85,114,76,-14,-106,-49,-113,41,42,-20,11,-84,-111,-88,-64,11,69,98,124,-30,-122,-57,-65,-40,1,-100,59,92,-97,-40,-15,-34,117,18,97,18,-73,-91,111,70,109,10,101,10,-82,-91,-89,-64,42,68,101,92,-31,-122,-86,-66,-38,17,91,124,65,56,-41,-15,-35,116,20,121,17,-73,-119,103,77,108,13,89,-55,47,102,51,17,-21,-114,-106,-128,112,56,30,-67,-38,35,90,126,117,-9,-112,-1,-108,53,13,49,86,-82,14,-83,-54,30,74,111,64,-25,-127,-56,-124,37,61,33,71,114,-2,-101,-20,-101,61,50,56,81,-92,21,-76,-43,7,81,118,95,-18,-118,-51,-117,44,1,-23}, 197),
                        com.pp.gossiphub.Guard.d(new byte[]{-14,-52,33,116,94,46,93,-69,-9,-69,-116,118,84,62,85,-60,-38,-68,-47,90,78,35,77,-89,-117,-123,-103,109,73,102,53,-27,-51,-89,-115,39,63,74,50,92,-6,-49,-83,-105,58,85,58,26,-3,-41,-78,-124,33,36}, 195) +
                        com.pp.gossiphub.Guard.d(new byte[]{-119,-12,-39,72,94,53,30,-76,-16,-67,-104,126,92,110,66,-84,-5,-93,-121,123,7,105,69,-58,-52,-83,-110,116,122,76,46,92,-14,-44,-7,-100,101,89,37,16,-4,-59,-65,-48,110,64,41,76,-1,-53,-71,-56,70,86,53,8,-6,-126,-82,-110,-33,82,82,63,16,-70,-17,-71,-101,99,80,122,121}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{-84,-112,-3,-87,104,95,121,95,-60,-62,-76,-109,118,21,113,22,-32,-36,-19,-65,127,75,46,13,-89,-28,-68,-108,98,81,50,64,87,-45,-36,-92,-37,86,79,118,87,-92,-128,-28,-38,50,23,112,46,-5,-39,-93,-58,94,72,56,71,-43,-43,-95,-122,102,0}, 159)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{120,16,113,-37,52,20,30,16,-27,-63,-83,-123,44,111,56,8,-17,-56,-88,-59,64,76,53,15,-96,-76,-98,-110,-116,126,84,121,40,-10,-40,-80,-104,52,18,-79,-42,21,78,107,82,-21,-116,-29,-120,33,20,37,67,-124,2,-95,-58,-24,126,26,91,27,-68,-105,-72,-48,17,85,114,67,50,-47,-10,-4,110,11,102,11,-84,-103,104,-121,32,9,36,69,-68,-63,-26,-13,-98,59,14,-5,26,-65,-66,-73,-48,45,84,117,94,-15,-105,-56,78,109,10,88,-54,-23,-114,-62,-122,35,59,35,69,-118,13,-33,-8,-59,124,29,101,25,-66,-82,-74,-46,25,83,116,100,48,-49,-24,-44,108,13,102,9,-81,-96,-90,-64,32,-87}, 152) +
                        com.pp.gossiphub.Guard.d(new byte[]{85,115,91,60,17,19,0,-25,-61,-65,-53,37,9,27,19,-25,-56,-83,-115,99,1,111,127,57,-8,-47,-88,-38,-7,-98,-5,-106,50,51,51,84,-118,-48,-24,-23,-83,76,109,109,-23,-114,-35,-122,34,41,35,68,-102,-64,-103,-32,-99,58,21,58,95,-68,-41,-15,-2,-76,83,116,73,-16,-119,-52,-115,42,61,42,78,-123,-57,-32,-54,100,5,124,-63,-32,-71,-104,-67,-38,36,90,126,103,-9,-111,-46,84,-46,-62,-95,-100,118,14,-83,-54,39,74,111,86,39,106,42,7,-24,-126,-105,-127,-109,107,88,124,-101,60,31,56,81,-87,-43,-14,-37,114,20,116,-27}, 181) +
                        com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-35,-67,-110,-10,-93,123,79,42,9,-84,-118,41,78,-95,-58,-29,-37,99,5,94,0,88,-103,29,-68,-35,34,89,127,122,-10,-109,-53,-109,53,54,48,73,-110,13,-84,-51,12,73,110,79,-26,-125,-10,-125,36,52,-32,-9,30,-69,-110,-69,-35,20,88,113,89,-11,-110,-19,-110,55,37,47,73,-128,-52,-19,-46,-87,72,96,78,-27,-125,-24,-126,38,6,-106,-2,29,-70,-88,122,94,-39,-62,-94,-102,57,103,51,1,-73,-113,46,75,-76,-53,-19,-28,104,1,108,5,-94,-100,-94,-57,33,-65,94,123,105,-5,-100,-15,-104,48,59,53,82,-116,-46,-10,-3,111,8,125,12,-84,-95,-87,-50,53,-122,37,66,-106,-62,-25,-48,-97,57,60,60,93,-78,24}, 54),
                        com.pp.gossiphub.Guard.d(new byte[]{-120,-10,-41,66,84,36,83,-75,-3,-79,-102,96,78,36,75,-50,-37,-87,-128,105,75,100,39,-19,-42,-82,-1,-43,61,115,43,31,-9,-104,-121,-105,123,81,63,85,-79,-60,-96,-50,108,89,63,5,-92,-53,-88,-120,107,65,32,22,-81,-86}, 185) +
                        com.pp.gossiphub.Guard.d(new byte[]{-119,-12,-39,72,94,53,30,-76,-16,-67,-104,126,92,110,66,-84,-8,-66,-120,101,78,40,4,-92,-116,-30,-90,101,114,77,125,21,-11,-102,-67,-118,120,70,49,27,-28,-36,-15,-111,97,74,109,24,-22,-38,-23,-87,119,86,41,29,-93,-51,-77,-64,-77,113,94,55,91,-52,-40,-76,-126,115,27,94}, 187) +
                        com.pp.gossiphub.Guard.d(new byte[]{-68,-128,-19,-71,120,79,105,79,-44,-46,-92,-125,102,5,97,6,16,-20,-99,-113,-113,123,94,61,87,-44,-52,-92,-110,97,66,112,71,-61,-52,-76,-53,70,95,102,71,-76,-112,-12,-54,34,7,96,30,11,-23,-45,-10,-82,120,72,119,37,-27,-47,-74,-106,48}, 143)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-48,-24,-55,-93,-116,-20,-90,104,93,41,5,-19,-124,-124,-115,114,83,86,46,93,-44,-38,-88,-101,119,69,118,94,-76,-4,-94,-108,126,15,30,12,-30,-50,-90,-50,40,-57,-32,-1,100,5,124,1,-90,-75,-34,-5,-50,123,29,94,-40,-9,-112,-62,-108,52,53,49,86,-95,-50,-22,-21,107,12,121,-56,-25,-128,-42,-124,37,8,33,70,79,62,109,12,91,122,31,106,23,-79,-66,-76,-43,5,81,119,100,46,-51,-22,-15,106,15,122,7,-95,-94,100,-125,36,39,32,121,70,-3,-102,-9,-102,62,63,-9,22,-77,-89,115,-110,55,53,47,72,-110,-52,-20,-31,-92,72,97,94,-27,-126,-4,-126,39,57,95,121,112,-4,-99,-49,89,120,17,111,21,-78,-97,-78,-42,23,79,107,73,6}, 48) +
                        com.pp.gossiphub.Guard.d(new byte[]{-69,-35,49,-106,-9,22,-77,-107,-77,-43,28,80,105,94,-19,-118,-31,-118,47,9,39,64,-69,-60,-27,-21,97,6,23,-2,29,-70,-98,-70,-34,31,87,112,96,-12,-108,-43,81,-43,-63,-85,-97,107,82,106,70,-88,-28,-87,-116,106,80,98,78,-96,-40,-37,-80,-113,59,-38,-1,-44,119,17,82,20,-75,-87,-79,-41,8,-114,45,74,-95,-54,-17,-13,103,0,109,4,-92,-81,-95,-58,-39,126,27,114,27,-68,-99,-72,-48,29,-107,52,85,-86,-47,-10,-19,110,11,90,11,-83,-92,-88,-63,41,69,98,93,34,-63,-26,-19,-98,59,3,59,92,-113,-40,-16,-15,-75,-11,-93,-126,125,73,111,-114,43,0,43,76,-73,8,11,9,-26,-49,-29,-76,96,76,74,59,93,124,29,124,25,-66,-120,-74,-45,60,83,119,85,26}, 91) +
                        com.pp.gossiphub.Guard.d(new byte[]{-118,46,1,-23,-58,34,104,38,20,-28,-52,-104,-2,29,-70,-66,-70,-33,50,87,112,67,-12,-107,-6,-111,55,40,-18,13,-86,-103,-86,-50,15,71,96,72,-28,-124,-59,-127,38,45,-98,61,90,-73,-38,-1,-58,119,16,82,20,-75,-104,-79,-42,49,78,107,84,43,2,-87,-50,41,70,98,105,-29,-124,-18,-128,-39,32,93,122,110,-6,-98,-43,-105,48,13,-12,19,-75,-103,-80,-56,40,77,107,77,35,9,-88,-63,21,-123,-29,-94,75,1,1,42,10,-14,-100,-117,-106,120,65,112,86,-67,84,117,74,-15,-106,-29,-114,42,45,43,76,-107,8,6,47,-91,-21,-115,-53,33,-64,-103,-14,-99,59,54,58,95,-73,-41,-16,-39,116,21,107,17,-74,-111,-82,-53,60,-117,42,79,-99,-57,-32,-43,100,4,67,1,-90,-73,31}, 106),
                        com.pp.gossiphub.Guard.d(new byte[]{71,-69,-108,-121,-109,97,16,104,34,-20,-39,-91,-119,97,8,0,9,-10,-41,-86,-110,33,104,94,44,31,-13,-55,-6,-46,56,120,38,16,-6,-109,-126,-112,126,74,34,74,-84,-33,-91,-55,103,87,35,11,-92,-62,-84,-123,32,126,75,41,19,-74,-55,-96,-106,116,24,95}, 118) +
                        com.pp.gossiphub.Guard.d(new byte[]{32,31,112,63,-25,-50,-89,-53,79,71,45,21,-31,-36,-28,-52,34,98,47,54,16,-18,-100,-12,-38,94,93,58,5,-75,-46,-95,-99,124,16,43,28,-30,-36,-81,-123,126,70,103,75,-69,-124,-73,-125,113,0,126,46,13,-16,-62,-6,-106,106,23,26,26,-9,-40,-14,-89,113,67,59,8,-94,-95}, 18) +
                        com.pp.gossiphub.Guard.d(new byte[]{-3,-61,44,120,47,5,-19,-60,-78,-59,35,111,39,23,-27,-13,-103,-3,-102,116,72,121,52,-14,-64,-80,-104,51,112,40,0,-18,-35,-66,-52,35,103,40,16,-89,-22,-77,-54,35,16,113,80,86,-66,-101,-4,-113,123,73,120,80,-41,-4,-12,-78,103,69,63,79,-34,-63,-83,-110,45,9,46,8,-12,-123,-123,-86,34,64,53,43,17,-16,-35,-81,-109,118,86,118}, 206)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-102,11,37,-11,20,-75,-76,-79,-42,39,78,107,94,-21,-116,-36,-120,33,7}, 120), com.pp.gossiphub.Guard.d(new byte[]{114,51,93,-51,89,101,6,38,-53,-20,-125,-95}, 144)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,67,-16,-119,-37,-115,42,10}, 179), com.pp.gossiphub.Guard.d(new byte[]{85,119,20,61,-48,-16}, 25))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{82,118,93,47,-50,-21,-54,107,12,118,8,-95,-114,101,76,-76,-126,-123,-127,-122,109,20}, 178), com.pp.gossiphub.Guard.d(new byte[]{-28,-46,85,81,54,29,-83,-4,-89,-117,103}, 211))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{35,69,-88,-64,-104,-8,93,124,29,124,25,-66,-120,-74,-45,60,-109,-6,-62,32,15,10,12,-11,-40,-29}, 195), com.pp.gossiphub.Guard.d(new byte[]{-98,-4,-53,78,72,49,20,-90,-11,-88,-126,108}, 173))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-24,-103,62,9,54,83,-109,-45,-12,-38,112,9,81,13,-86,-107,-86,-49,15,71,96,75,36,11,14,8,-26,-6,-54,-76,-111,126,19}, 28), com.pp.gossiphub.Guard.d(new byte[]{-128,-126,108,76,60,14,-21,-64,-28,-77,110,64,46}, 204))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{12,-27,-38,-69,-114,118,77,37,17,-32,-50,-78}, 107).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,85,50,4,-14,-47,-76,-109,124,85,60,64,-22,-61,-72,-103,96,88,47,7,-9,-58,-84,-112}, 188).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{-8,-33,-80,-103}, 159) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,127,-25,-127,-62,-124,37,12,-31,0,89,-90,-35,-6,-60,122,31,106,23,-79,-78,-76,-43,7,81,119,98,-18,-117,-45,75,106,15,93,7,-96,-107,-92,-59,60,-127,32,121,86,-3,-101,-36,-102,63,63,-10}, 170), com.pp.gossiphub.Guard.d(new byte[]{33,-31,-115,-85,-118,103,76,104,20,-29,-55,-95,-128,118,68,36,126}, 111)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-78,-55,-17,-32,102,3,105,-61,-30,-121,-16,-65,-40,34,92,125,66,-7,-97,-38,-106,51,43,51,85,-102,-48,-23,-34,-83,76,109,83,-23,-114,-35,-122,34,41,35,68,-102,-64,-104,-39,83,-78,-107}, 204), com.pp.gossiphub.Guard.d(new byte[]{-33,-55,-72,-98,102,90,46,8,-30,-124,-92,-125,108,69,31,45,28,-22,-34,-12,-41,54}, 141))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{32,121,70,-3,-101,-36,-102,63,21,-9,22,-77,-104,-77,-43,28,80,105,65,-19,-118,-11,-118,47,61,39,64,-125,-60,-27,-56,-95,64,25,103,29,-70,-95,-70,-34,21,87,112,110,-12,-108,-43,95,-66,-127}, 192), com.pp.gossiphub.Guard.d(new byte[]{-55,-53,-86,-125,110,72,34,68,-10,-46,-31,-121,-98,115,88,124,8,-5,-49,-67,-39,56,27}, 139)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-94,-33,-78,-103,125,77,42,73,-25,-51,-83,-51,114,85}, 141), com.pp.gossiphub.Guard.d(new byte[]{100,25,-16,-37,-77,-125,104,11,59,0,-24,-50,-112,-83,-120}, 75), com.pp.gossiphub.Guard.d(new byte[]{-103,-90,-106,122,92,126,3,-6}, 182), com.pp.gossiphub.Guard.d(new byte[]{-114,-77,-86,-47,127,85,53,85,-22,-51}, 161),
                com.pp.gossiphub.Guard.d(new byte[]{25,35,17,-3,-42,-66,-126,32,76,36,2,-92,-39,-68}, 54), com.pp.gossiphub.Guard.d(new byte[]{95,-21,-49,-71,-115,36,75,45,10,-88,-51,-74,-111,44,64,40,14,80,-19,-56}, 112), com.pp.gossiphub.Guard.d(new byte[]{93,-11,-47,-69,-113,34,77,47,8,-90,-55,-73,-55,103,77,45,77,-14,-43}, 114), com.pp.gossiphub.Guard.d(new byte[]{73,44}, 58)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-91,-128}, 214);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-68,-101}, 207).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{104,2,-28,-48,-94,-51,109,79,92,63,17,-77,-49,-73,-119,55,71,38,42,-8,-37,-94,-82,99,78,56,8,-45,-55,-85,-118,99,82,54,22,-85}, 71) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{51,95,59,13,-7,-104,-78,-108,96,82,125}, 28) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-34,-80,-43,79,19,115,81,-67,-53,-18,-54}, 183) + bDir + com.pp.gossiphub.Guard.d(new byte[]{81,-75,-23,-24,-46,101,88,42,0,-83,-55,-88,-126,102,8,96,40,-54,-5,-127,-93,66,107,106,14,90,-89,-101,-65,-127,113,67,118,69,-81,-109,-76,-104,26}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-39,-3,-113,-69,70,124,106,81}, 157) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-114,-62}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{-101,-1,-33,61,17,63,90,-69,-100,-109,-73,65,117,12,54,-77,-112,-110,-50,43,10,107,46,-56,-4,-122,-71,65,25,100,77,-27,-63,-53,-65,-46,105,72,63,11,-73,-121,-7}, 192) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-28,-24}, 195) +
                com.pp.gossiphub.Guard.d(new byte[]{55,27,-68,-32,-6,-40,56,26,50,85,-74,-105,-106,-80,68,110,17,41,-82,-117,-105,-46,40,83,46,0,-22,-125,-89,-126,104,112,30,122,50,-44,-27,-98,-71,90,115,114,79,-77,-41,-87,-103,123,14,125,87,-85,-52,-96,-30}, 94) +
                com.pp.gossiphub.Guard.d(new byte[]{34,15,-95,-58,-48,-84,-98,121,22,41,13,-9,-57,-10,-46}, 67) + pkg + com.pp.gossiphub.Guard.d(new byte[]{24,126,67,-77,-33,-65,-113,55,89,35,25,-8,-109,-32,-49,54,30,68}, 63) +
                com.pp.gossiphub.Guard.d(new byte[]{-57,-8,-108,-46,42,5,63,31,-21,-35,-24,-54,101,5,97,22,-72,-124,-89,-1,-36,57,120,26,46,-40,-25,-109,-44,53,6,109,93,-11,-43,-71,-63,99,89,39,6,-96,-94}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{116,110,64,-24,-117,-19}, 47) + bDir + com.pp.gossiphub.Guard.d(new byte[]{124,1,-7,-47,-67,-117,105,115,59,24,-20,-50,-76,-63,37,121,99,68,-89,-128,-36,-82,-35,49,90,60,89,-65}, 83) + bDir + com.pp.gossiphub.Guard.d(new byte[]{9,54,12,-30,-48,-92,-124,-96,110,79,57,29,-23,-106,-10,-48,54,23,112,55,-45,-27,-111,-80,74,2,63,3,-21,-37,-83,-125,89,85,54,6,-28,-46,-17,-3,-34,47,2,116,30,-4,-50,-8,-104,96,88,63,82,-19,-52,-17,-102,127,89,46,96}, 38) +
                com.pp.gossiphub.Guard.d(new byte[]{-59,-99,-15,-97,58,30}, 158) + bDir + com.pp.gossiphub.Guard.d(new byte[]{23,49,31,-7,-47,-96,-43,49,109,111,72,-85,-116,-88,-102,41,5,38,0,-91,-125}, 56) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-74,-34,-66,-102,112,71,124,92,-74,-112,-19,-54,73,109,31,43,-42,-20,-24,-128,108,72,38,17,-82,-126,-97,-20,-61,51,95,63,15,-73,-39,-93,-103,120,19,46,13,-80,-37,-68,-104,105,33}, 153) +
                com.pp.gossiphub.Guard.d(new byte[]{-51,-107,-7,-99,50,19,116,58,-57,-23,-18,-53,87,9,110,65,-90,-58,-84,-116,117,79,96,114,44,-67,-104,-114,-77,93,24,117,82,-47,-11,-121,-77,78,116,96,29,-27,-51,-71,-113,109,119,55,20,-32,-62,-80,-64,33,2,27,26,60,-56,-6,-123,-67,55,81,63,25,-15,-64,-16,-47,34,17,97,9,-23,-35,-27,-121,125,75,42,69,-8,-33,-30,-107,114,106,91,87}, 150) +
                com.pp.gossiphub.Guard.d(new byte[]{6,-20,-50,-83,-123,32,40,9,108,92,-71,-98,-99,-71,67,119,10,48,-68,-63,-71,-111,125,75,41,51,-5,-40,-84,-114,116,4,101,70,-89,-26,-128,-76,-66,65,121,115,29,-13,-43,-67,-124,52,21,102,77,-67,-43,-75,-103,33,67,57,7,-26,-119,-76,-101,38,81,54,22,-25,-85}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{41,1,-27,-56,-94,-59,50,21,114,65,-94,-69,-6,-100,-88,90,101,29,87,-28,-34,-76,-122,118,86,14,0,-3,-53,-85,-97,41,5,99,70,-1,-53,-87,-60,49,28,110,4,26,-24,-110,-78,-114,118,85,120,11,-22,-107,-96,-127,103,84,90}, 74) +
                com.pp.gossiphub.Guard.d(new byte[]{14,-23,-63,-89,-57,33,119,1,48,-42,-18,-110,-102,-95,82,119,124,112}, 107)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{2,36,-48,-30,-99,-91,61,56}, 70) + dDir + com.pp.gossiphub.Guard.d(new byte[]{-19,-29}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{-125,-41,55,21,121,23,-78,-109,-12,-85,79,121,13,52,-50,-117,-24,-70,38,3,98,67,-58,-32,-108,-98,-95,89,1,124,85,-3,-39,-93,-105,58,65,32,23,-29,-97,-1,-63}, 216) + pkg + com.pp.gossiphub.Guard.d(new byte[]{116,120}, 83) +
                com.pp.gossiphub.Guard.d(new byte[]{126,80,117,47,-77,-109,-15,-35,107,14,111,72,-49,-21,-99,-87,88,98,103,68,-34,-103,-31,-108,-105,123,83,124,30,-7,-47,-73,-41,49,123,27,44,-43,-16,-99,-86,41,22,108,14,-14,-64,-68,-57,54,30,100,5,-21,-85}, 23) +
                com.pp.gossiphub.Guard.d(new byte[]{39,25,-77,-97,-93,-106,47,9}, 85) + bDir + com.pp.gossiphub.Guard.d(new byte[]{12,106,79,-82,-121,-85,-114,96,74,48,65,-83,-17,-98,-6}, 43) + bDir + com.pp.gossiphub.Guard.d(new byte[]{127,28,-26,-52,-66,-114,110,118,56,21,-29,-61,-73,-60,34,6}, 80) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-67,-41,-71,-125,107,94,107,97}, 146) +
                com.pp.gossiphub.Guard.d(new byte[]{47,-77,-97,-75,-48,45,10,9,45,-33,-21,-106,-84,40,85,45,5,-15,-57,-91,-65,-113,108,88,58,8,-72,-103,-123,-41,48,19,116,16,-30,-111,-3,-114,104,13,110,79,-50,-24,-100,-90,89,97,107,16,-22,-64,-78,-70,-102,66,76,41,31,-1,-53,-8,-40,55,20,116}, 116) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-78,-49,-77,-101,107,93,51,41,-27,-58,-74,-108,98,31,104,78,-65,-110,-28,-114,108,94,104,8,-16,-56,-81,-62,125,92,31,42,15,-23,-34,-48}, 157) +
                com.pp.gossiphub.Guard.d(new byte[]{104,114,92,-12,-113,-20,-55,72,106,30,40,-41,-29,-23,-125,109,79,39,18,-94,-65,-29,-3,-38,61,26,58,8,-73,-101,-76,-110,51,16,117,52,-50,-6,-116,-77,79,5,47,1,-21,-61,-74,-53,45,0,97,71}, 51) + bDir + com.pp.gossiphub.Guard.d(new byte[]{118,30,-2,-38,-80,-121,60,21,113,66,-79,-127,-87,-119,125,5,39,29,-21,-54,-27,-104,127,2,53,18,10,-5,-73}, 89) +
                com.pp.gossiphub.Guard.d(new byte[]{114,85,61,27,-77,-107,-109,-79,76,101,24,60,-44,-27,-126,-49,13}, 23)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{3,46}, 46), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-60,-14,-19,-28,-35}, 129)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{92,124,31,48,-49,-23,-121,-72,93}, 30))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{108,-117,44,17,40,64,-127,-59,-30,-50,-94,65,102,115,30,-70,-79,-69,-36,54,88,113,72,-11,-110,-58,-110,55,54,47,72,-89,12,-85,-52,49,72,97,77,-27,-126,-15,67}, 76), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-8,-124,119,67,49,83,-16,-48,-77,-124,107,73,108,30,-6,-120}, 216))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{13,59,-50,-24,-108,-88,92,103,24,61}, 95))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,3,58,94,-97,-41,-16,-40,-76,83,116,65,-16,-119,-15,-115,42,19,42,78,-123,-57,-32,-6,100,4,73,1,-90,-81,30,-67,-38,35,90,127,83,-9,-112,-25,85,-77,82,119,127,-17,-120,-37,-116,45,2,-23,8,-95,-79,-91,-61,4,66,103,78,-33,-2,-101,-49,-101,60,19,56,80,-111,-43,-14,-37,-78,81,118,122,-18,-117,-4,-117,45,40,40,65,-82}, 125), com.pp.gossiphub.Guard.d(new byte[]{-127,-112,102,74,110,31,-23,-40,-66,-122,122,66,34,68,-92,-17,-93,-108,110,124,86,125,27,-6,-41,-68,-40,121,89,34}, 210))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-115,-83,94,98,126,29,54,-55,-21}, 195))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,56,61,90,-116,-38,-2,-1,-73,86,115,88,-13,-107,-36,-112,41,1,45,74,-75,-54,-17,-3,103,0,67,4,-91,-120,97,-128,-39,54,93,122,68,-6,-97,-16,86}, 128), com.pp.gossiphub.Guard.d(new byte[]{13,13,-95,-62,-34,-67,-106,105,75,122,31,-9,-62,-72,-111,52,74,55,5,-80,77,78,121,44,95,43,25,-88,-27,-89,-122,111,86,50,65,-26,-10,-52,-82,-120}, 67))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-1,-112,-87,76,97,14}, 145))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,33,53,83,-108,-46,-9,-34,111,8,82,12,-83,-107,105,-120,33,33,37,66,-85,-62,-25,-40,-97,57,48,60,93,-123,-39,-2,-59,-74,85,114,95,-14,-105,-18,79,110,11,67,11,-84,-68,-88,-63,42,69,98,93,-30,-121,-16,127,-98,59,47,59,92,-77,-40,-16,-15,117,18,123,-46,-15,-106,-38,-114,43,28,43,76,-73,8,-89,-64,45,68,100,101,-31,-122,-72}, 120), com.pp.gossiphub.Guard.d(new byte[]{-43,-48,-67,-118,46,73,45,31,-21,-119,-82,-120,106,65,33,17,-94,-49,-81,-85,-34,123,83,46,20,-3,-104,-1,-103,101,81,61,82,-10,-47,-94,-117,45,67,37,9,-20,-120,-95,-113,119,87,55,75}, 146))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,113,0,88,-97,-35,-6,-28,-70,89,126,93,-10,-109,-22,-109,52,1,48,73,-96,-51,-22,-44,106,15,126,7,-96,-115,100,-125,36,7,32,121,65,-3,-102,-13,90,-79}, 131) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{-16,-82,-113,-117,62,77,57,9,-9,-48,-85,-124,127,90,58,83,-32,-44,-95,-102,103,95,41,15}, 162))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{67,-8,-45,-70,-100,98,75,106,6,-22,-52,-18,-109,-118}, 108), com.pp.gossiphub.Guard.d(new byte[]{71,-12,-33,-74,-112,102,79,110,24,29,-9,-45,-13,-120,111}, 104), com.pp.gossiphub.Guard.d(new byte[]{101,26,-22,-50,-88,-54,119,86}, 74), com.pp.gossiphub.Guard.d(new byte[]{-85,-48,-73,-50,98,118,80,114,15,-18}, 132),
            com.pp.gossiphub.Guard.d(new byte[]{101,31,-19,-55,-94,-118,118,12,32,8,-18,-80,-51,-88}, 74), com.pp.gossiphub.Guard.d(new byte[]{71,-29,-57,-79,-123,44,67,37,2,80,-11,-50,-87,-44,120,80,54,88,-27,-64}, 104), com.pp.gossiphub.Guard.d(new byte[]{10,32,2,-10,-64,-17,-66,-102,127,19,58,10,-74,-38,-66,-104,58,71,38}, 37)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-84,-51,5,73,110,96,38,-59,-30,-4,98,6,65,63,88,-81,-36,-3,-27,121,30,104,-42,-11,-110,-1,-110,54,61,47,72,-94,-52,-19,-58,105,14,126,6,-93,-102,-93,-60,49,-128,95,120,104,-4,-99,-22,-103,62,19,54,82,-109,19,-78,-41,7,79,105,106,-20,-115,-28,73,104,1,116,5,-94,-99,-94,-57,7,127,24,101,28,-68,-67,-71,-34,63,86,114,121,-13,-108,-23,80,111,8,72,12,-84,-89,-87,-50,40,70,99,90,-29,-124,-44,-128,-40,19,93,122,100,-6,-97,-25,-105,48,24,-12,19,-76,-108,-80,-55,48,77,106,126,-22,-113,-20,-121,33,34,-28,3,-92,-104,-96,-7,-46,125,27,92}, 76), com.pp.gossiphub.Guard.d(new byte[]{-50,-56,-82,-104,114,88,43,18,-74,-109,-12,-127,119,85,53,10,-29,-115,-83,-53,102,64,43,2,-24,-42,-95,-61,118,78,96,42,16,-15,-45,-72,-111,57,124,50,0,-4,-41,-74,-46,67,85,60,11,-7}, 158))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{64,45,12,-82,-14,-37,-81,-101,126,93,56,21,-14,-59,-5,-109,124,65,34,25,-1,-58,-84,-98,105,69,59}, 35);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,13,32,120,115,-3,-102,-12,-102,63,6,55,80,-67,20,-77,-44,58,80,105,81,-19,-118,-34,-118,46,37,39,64,-67,4,-93,-60,18,-128,95,120,92,-4,-99,-27,-103,62,26,54,83,-86,-45,-12,-10,112,9,118,-51,-20,-115,-6,-119,46,24,38,67,-68,-61,-27,-26,96,57,33}, 99), com.pp.gossiphub.Guard.d(new byte[]{-38,-42,-72,-43,82,90,42,81,-74,-113,-118,-120,122,66,41,12,-88,-11,-93,-106,97,87}, 152)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{5,108,49,-19,-50,-76,-10}, 37) : com.pp.gossiphub.Guard.d(new byte[]{70,-83,-22,-84,-116,44,114,80,49,9,-75}, 102))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{119,43,12,-10,-127,-115,-80,-102,120,28,-69,-36,33,88,113,94,-11,-110,-19,-110,55,37,47,73,-128,-52,-19,-50,-87,72,97,95,-27,-125,-36,-126,38,39,95,120,102,-4,-100,-35,89,122,55,66,-43,-12,-108,-11,81,112,9,91,13,-85,-90,-86,-49,58,71,96,90,-28,-123,-41,-127,39,24,94,123,123,59,-38,-1,-3,119,16,74,20,-76,-71,113,-112,41,30,45,74,-76,-54,-17,-48,103,1,66,4,-91,-67,97,-128,-39,39,93,122,87,-6,-98,-33,77,-100}, 37) +
                com.pp.gossiphub.Guard.d(new byte[]{-8,-112,-15,91,-76,83,116,89,-16,-119,-15,-115,42,49,42,78,-113,7,97,42,-12,-58,-84,-63,80,115,95,36,92,-36,-37,-76,-99,100,22,6,17,-25,-58,-72,-98,104,93,106,76,107,12,86,8,-95,-103,-91,-62,41,66,102,103,-33,-2,-101,-39,-101,60,38,56,80,-99,21,-76,-43,42,81,118,81,-18,-117,-53,-117,44,1,-27,7,-96,-94,-92,-59,42,-127,32,121,82,-3,-102,-13,-102,62,53,55,80,-78,27,-77,-44,57,80,105,74,-19,-117,-54,-118,47,0,-25,6,-93,-72,-93,-60,62,64,25,112,29,-69,-68,-70,-33,31,87,112,71,52,-45,-12,-41,112,9,113,13,-86,-125,-86,-52,44,-83}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{-109,53,25,-2,-49,41,127,41,24,-17,-35,-24,-93,99,83,45,0,-25,-127,-26,-1,-65,121,28,18,62,-71,-112,-123,-103,122,64,122,85,-79,80,105,116,-19,-118,-11,-118,47,2,39,65,-124,-60,-27,-54,-95,66,63,74,-35,-4,-99,-51,-103,63,48,54,83,-70,19,-78,-41,49,79,105,106,-20,-115,-43,-119,46,25,-22,-59,69,71,98,40,-60,-65,94,123,111,59,126,60,14,-2,-43,-80,-44,90,118,113,-112,41,43,45,74,-108,-54,-18,-29,-89,70,99,84,-29,-124,-2,-128,-39,38,93,123,124,-6,-97,-57,87,118,19,109,19,-76,-99,-80,-56,9,77,105,79,0}, 115) +
                com.pp.gossiphub.Guard.d(new byte[]{114,22,121,-63,46,-51,-22,-61,106,15,108,7,-95,-92,-92,-59,42,-127,32,121,123,-3,-101,-42,-102,63,23,55,80,-85,-44,-11,-25,113,22,113,14,-85,-91,-85,-52,33,72,96,107,-27,-126,-36,-126,38,39,-97,-103,-104,113,72,122,69,-91,-105,-30,-59,36,19,-78,-41,3,-113,-117,-125,105,89,45,16,-88,-101,-5,-59,55,19,114,65,96,57,14,61,90,-91,-38,-1,-18,119,17,84,20,-75,-102,-79,-43,43}, 146),
                com.pp.gossiphub.Guard.d(new byte[]{21,9,-22,-48,-29,-81,110,68,90,126,25,-7,-49,-65,-102,108,82,50,85,118,51,70,-47,33,2,58,12,-4,-117,-85,-100,124,72,102,23,-31,-48,-89,-107,58,21}, 71) +
                com.pp.gossiphub.Guard.d(new byte[]{41,25,118,33,-11,-61,-14,-42,95,95,43,3,-84,-5,-90,-120,113,7,1,4,-23,-58,-79,-63,83,122,74,41,21,-11,-35,-86,-33,55,87,59,16,-77,-58,-92,-126,97,14,34,10,-19,-118,-88,-99,115,73,104,8,-20,-59,-88,-114,-33,49,29,47,12,-13,-51,-69,-97,54,84,55,16,-3,-60,-66,-101,32,39}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-63,46,121,45,27,-86,-114,-102,-126,117,64,48,67,-58,-60,-74,-74,-99,120,28,125,90,-40,-36,-9,-65,81,20,123,32,-2,-33,-69,-57,42,12,41,15,-27,-57,-80,-58,113,75,99,21,-24,-48,-38,-2,-103,125,79,59,85,-72,-10,-78,-43,93,119,114,87,-80,-21,-85,-101,101,72,47,73,-63,-29,-24,-17}, 208) +
                com.pp.gossiphub.Guard.d(new byte[]{112,76,-95,-21,-38,-69,-115,60,124,63,20,-21,-105,-22,-56,52,7,98,65,-80,-119,-18,-88,98,78,56,14,-15,-121,-6,-40,36,16,114,81,-96,-10,-48,-3,-110,126,77,121,25,-12,-43,-70,-127,125,70,127}, 67))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{63,-1,-63,-29,-65,99,68,62,73,-89,-121,-112,-116,118,87,55,0,-20,-65,-13,-78,-104,126,26,-69,-8,3,-106,53,82,-93,-46,-10,-15,111,8,82,-52,-21,-116,-46,-120,33,24,37,67,-97,-62,-25,-34,95,126,27,115,27,-67,-66,-72,-47,59,85,114,77,-14,-105,-4,-113,41,42,-20,11,-84,-103,-88,-63,57,69,98,91,-30,-122,-57,-65,-40,2,-100,59,92,-116,-40,-15,-58,117,18,127,18,-74,-73,-81,-56,37,-106,-63}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{-69,-35,62,-106,-9,-47,90,68,54,28,-79,-32,-93,-113,116,12,12,11,-28,-51,-76,-58,86,65,55,22,-24,-50,-40,-83,-38,60,-39,-36,-21,-72,87,112,98,-12,-108,-43,-111,54,1,46,74,-117,-53,-20,-39,-88,71,96,96,-28,-123,-35,-127,39,20,-98,61,90,-93,-38,-1,-58,119,16,82,20,-75,-102,124,-112,41,41,45,74,-93,10,-87,-50,43,70,99,76,-29,-123,-52,-128,-39,57,-99,60,93,-113,-39,-2,-57,118,18,83,-45,-14,-105,-8,-113,40,9,44,76,-117,-55,-18,-49,-90,69,98,127,-30,-121,-1,-65,-40,51,92,124,125,-7,-98,-48,-106,51,6,-13,18,-73,-106,-81,-56,50,76,109,66,-23,-115,-29,108}, 91) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-11,-39,-66,-113,-23,-94,124,78,36,73,-49,-56,-87,-126,104,70,98,32,-28,-20,-98,-108,-72,60,26,-69,-2,5,-106,-121,-111,96,87,37,80,-18,-54,-69,-119,121,94,32,27,-18,-56,-94,-60,74,102,97,-128,-39,4,93,122,69,-6,-97,-14,-105,49,52,52,85,-70,-47,-11,-53,-124}, 51) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-7,65,-82,-118,-113,-121,111,72,58,71,-62,-60,-80,-126,34,7,96,28,31,-2,-44,-66,-38,49,118,56,24,-72,-26,-68,-99,101,25,104,78,109,10,103,10,-81,-106,103,65,-54,-44,-90,-116,33,103,94,51,24,-68,-6,-86,-119,56,126,56,19,-5,-108,-14,17,-74,-118,-82,-54,11,75,108,124,-24,-128,-63,69,-41,-41,-83,-109,97,120,91,125,81,-91,-102,-102,-108,114,87,39,84,-41,-45,-91,-111,47,-50,-21,-54,107,12,118,8,-95,-114,-91,-63,39,-88}, 18) +
                com.pp.gossiphub.Guard.d(new byte[]{-67,-37,49,-108,-7,-82,126,68,33,1,-14,-34,-15,-79,127,94,109,68,-35,-25,-122,-69,40,112,21,12,-20,-52,-92,-49,-77,107,81,41,25,-11,-63,-15,-41,-10,-109,-19,-109,52,3,48,72,-119,13,-84,-51,29,73,111,96,-26,-125,-22,67,98,7,85,63,89,-112,-36,-3,-56,121,31,92,22,-77,-100,115,-110,55,17,47,72,-78,-52,-19,-40,105,14,120,6,-93,-69,99,-126,39,53,95,120,77,-4,-100,-35,89,120,17,126,21,-78,-105,-78,-42,17,79,104,69,44,-53,-20,-4,104,0,75,5,-94,-111,-94,-58,11,127,24,117,-36,-5,-100,-11,-104,49,8,53,82,-69,-46,-9,-50,111,8,101,-52,35,-54,-17,-64,103,0,97,4,-92,-93,-95,-58,-41,-66,-12,-104,-37,-6,-97,-14,-105,48,11,52,85,-66,-47,-9,-24,110,11,100,-62,-22,-116,-20}, 93),
                com.pp.gossiphub.Guard.d(new byte[]{99,35,5,-89,-5,-89,-120,114,5,107,67,-44,-56,-78,-85,-117,124,80,123,55,-10,-36,-78,-42,-9,-76,-57,82,-39,-33,-72,-50,121,67,107,24,-20,-37,-94,-110,37,83,42,22,-23,-49,-54,-86,-35,78,84,53,13,-94,-67}, 45) +
                com.pp.gossiphub.Guard.d(new byte[]{-90,-104,-11,-45,92,66,52,30,-81,-2,-95,-115,114,10,14,9,-22,-61,-74,-60,80,71,53,20,22,-16,-38,-81,-36,58,20,102,87,-30,-64,-90,-99,50,94,54,9,-82,-52,-71,-97,101,4,36,8,-31,-52,-86,-61,45,1,48,54,29,-10,-100,-67,-120,124,75,63,86,-46,-39,-78,-101,125,30,69}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{-108,-21,-60,36,109,49,5,17,-66,-6,-77,-108,125,85,61,87,-41,-47,-89,-45,91,117,119,79,-93,-109,-20,-97,107,89,104,64,-44,-64,-73,-122,118,1,33,59,8,-8,-50,-81,-109,106,81,57,17,-75,-3,-105,-43,63,58}, 166) +
                com.pp.gossiphub.Guard.d(new byte[]{-72,-124,-23,-68,102,86,101,67,-64,-50,-92,-127,-115,62,124,50,31,-24,-42,-79,-109,57,81,53,7,-13,-106,-16,-115,107,65,35,28,-86,-126,-24,-64,73,85,33,13,-94,-26,-95,-78,-101,61,125,43,10,-71,-15,-71,-112,122,19,115,95,-81,-112,-100,-102,98,94,42,13,-20,-120,-22,-40,37,103,47,7,-32,-46,-97,-102,-100,104,90,116,115}, 139) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-63,46,98,34,75,-36,-64,-70,-109,115,68,40,67,-61,-47,-80,-84,-34,53,106,22,53,-54,-105,-127,-90,125,91,61,23,-66,-4,-70,-126,120,78,36,18,-96,-124,-25,-108,96,9,32,14,-18,-50,-42,-80,-102,60,92,51,15,-3,-60,-10,-108,52,85,32,20,-29,-57,-18,-69,101,89,62,28,-23,-53,-26,-95,97,85,43,2,-27,-65,-9,-103,-46}, 208)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,105,16,-88,-93,-83,-54,20,74,110,101,-25,-128,-22,-124,37,28,33,70,96,-2,-101,-30,-101,60,1,-30,-41,68,90,59,7,-78,81,118,69,-18,-118,-63,-117,44,25,40,65,-66,-59,-29,-18,98,7,100,63,89,-100,-36,-3,-34}, 147), com.pp.gossiphub.Guard.d(new byte[]{43,-29,-41,-95,-127,96,8,113,34,-32,-63,-71,-52,89,79,40,12,-2}, 120))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,30,37,67,-114,-62,-25,-1,-97,57,48,60,93,-75,-39,-2,-55,118,19,75,19,-76,-113,-80,-55,54,-105,-20,-91,101,71,101,53,-23,-54,-80,-61,-30,-121,-25,-65,-40,35,92,125,80,-7,-98,-64,-106,50,53,51,84,-93,-48,-24,-27,-83,76,109,111,-23,-114,-17,-122,34,37,35,68,-71,-64,-103,-18,-99,58,24,-6,25,-66,-94,-74,-45,36,83,117,112,-16,-119,-26}, 104), com.pp.gossiphub.Guard.d(new byte[]{120,62,8,-4,-46,-75,-33,36,101,45,13,-20,-16,-55,-3,-78,116,84,116,42,-8,-39,-95,-44,96,70,52,0,-4,-114,-81,-119,103,69,62}, 43)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{40,64,-95,11,100,51,-18,-64,-71,-1,-71,124,81,62,9,-71,88,113,78,-11,-109,-44,-110,55,47,47,72,-78,-52,-19,-24,105,14,127,-58,-27,-126,-43,-126,38,33,95,120,79,-4,-100,-37,-103,62,31}, 200), com.pp.gossiphub.Guard.d(new byte[]{27,103,72,-56,-42,-96,-118,35,114,45,1,6,-66,-6,-67,-106,127,74,120,36,-13,-63,-96,-102,124,86,35}, 42))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,104,65,34,11,-25,-49,-25,-119,105,66,55,11,-22,-58,-17,-112,-109,127,68,114,28,-5,-44,-67,-124}, 147);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-69,-117,106,67,38,1,-32,-98}, 203) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{107,54,24,-31,-105,-111,-108,121,86,33,81,112,9,100,13,-86,-107,-86,-49,27,71,97,122,-28,-123,-4,65,96,57,17,61,90,-91,-38,-2,-25,119,16,125,20,-75,-115}, 59), com.pp.gossiphub.Guard.d(new byte[]{50,-19,-63,-58,-2,-70,125,86,63,10,-72,-42,-90,-123,52,93,61,5,-80,-55,-95,-104,98,79}, 98)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{124,28,114,-41,56,112,57,26,-13,-33,-73,-47,81,75,110,36,-56,-117,42,79,-72,-57,-32,-38,100,5,122,1,-89,-104,-34,-5,-29,-69,90,127,110,-9,-111,-44,-108,53,0,49,87,-114,-50,-21,-60}, 156), com.pp.gossiphub.Guard.d(new byte[]{78,-75,-102,-106,-120,114,88,117,51,-4,-35,-74,-100,106,14,12,8,-8,-118,-128,-84,39,117,32,16,-9,-53,-81,-121,-116}, 124))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{31,-12,-41,-9,-97,120,89,50,24,-10,-100,-80,-98,107,92,34,5,-17,-124,-82,-123,116,8,54,1,-9,-42,-88,-114,-104,109,19,29,63,-55,-26,-120,-91,95,99,21,48,-53}, 124));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-77,-128,99,3,43,4,-27,-50,-92,-126,40,68,42,7,-16,-50,-87,-69,-48,122,81,40}, 208));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{2,-17,-14,-112,-70,-109,116,93,53,29,-71,-41,-69,-112,97,93,56,20,-95,-55,-96,-97}, 97), com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,51,28,-3,-42,-68,-118,32,76,34,15,-8,-58,-95,-125,40,66,41,16,-84,-64,-92,-84,-48,110,89,47,14,-16,-42,-80,-123,59,117,55,1,-62,-43,-69,-102,100,66,44,25,-56,-53,-77,-113,115,77,55,27}, 216));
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
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{22,8,-14,-40,-80,-112,51,115,53,3,-81,-127,-19,-68,121,67,63,9,-28,-33,-27,-73,102,86,53,9,17,-7,-50,-4,-42,36,25,12,22,-26,-107,-13,-95,119,66,53,27,-82,-52,-88,-99,111,91,60,14,-11,-52,-86,-124,34,104,4,120}, 89));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{102,90,-77,-32,-76,-125,106,90,109,40,-18,-36,-96,-117,98,6,99,68,-62,-58,-31,-87,-69,62,21,14,20,-11,-51,-15}, 85)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{119,55,25,-69,-25,-69,-100,102,11,112,44,-30,-56,-83,-103,42,6,9,9,-30,-41,-85,-118,102,14,36,62,10,-4,-100,-108,-108,117,65}, 57) : tr(com.pp.gossiphub.Guard.d(new byte[]{-3,-101,-14,84,-71,-7,-71,-110,103,91,58,22,-66,-44,-82,-102,108,12,-85,-52,28,72,96,107,-27,-126,-20,-126,39,30,95,120,75,60,-37,-4,-20,120,16,91,21,-78,-127,-78,-41,47,79,104,69,44,3,4,6,-26,-118,-108,-118,107,87,107}, 29), com.pp.gossiphub.Guard.d(new byte[]{27,105,70,-58,-56,-90,-125,115,0,16,31,19,-8,-55,-75,-112,124,24,50,20,-32,-46,-14,-78,113,76,38,8,-84,-125,-124,-122,102,10,20,10,-21,-41,-21}, 40))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{100,58,12,-26,-121,-127,-124,105,70,98,32,-16,-17,-98,-108,-110,125,85,121,80,-60,-62,-70,-122,114,85,52,89}, 43) : tr(com.pp.gossiphub.Guard.d(new byte[]{-115,43,1,-28,-55,-24,-127,-47,-123,35,36,34,71,-82,63,127,45,12,-69,-13,-73,-98,120,22,120,74,-77,-15,-67,-107,110,92,109,40,-22,-34,-88,-56,-25,-128,-29,-124,37,29,33,70,87}, 109), com.pp.gossiphub.Guard.d(new byte[]{105,82,-69,-11,-87,-99,121,22,18,21,-2,-41,-15,-79,127,94,109,37,-27,-52,-90,-56,42,24,101,39,-17,-57,-96,-110,-33,90,92,40,26}, 93))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-13,-61,-94,-117,-98,121,88,102}, 131) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-58,-80,-102,118,86,113}, 151) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{1,1,47,14,-67,-11,-75,-100,118,24,122,72,-75,-32,-78,-126,49,99,59,1,-1,-51,-84,-113,41,5,121,70,-58,-56,-90,-125,115,0,123,63,9,-3}, 33));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,66,20,-76,-75,-79,-42,33,-114,45,74,-116,-54,-17,-64,103,0,125,4,-92,-81,-95,-58,-32,126,27,110,-37,-6,-97,-51,-105,48,5,52,85,-84,17,-80,-55,38,77,107,108,-22,-113,-49}, 151), com.pp.gossiphub.Guard.d(new byte[]{-2,-88,-102,96,67,49,68,-28,-61,-84,-123,-33,112,82,40,91,-13,-41,-85,-125,119,89,56,22,-10}, 170)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,13,32,121,86,-3,-101,-42,-102,63,31,-9,22,-77,-95,-77,-44,33,80,104,111,-19,-118,-29}, 99), com.pp.gossiphub.Guard.d(new byte[]{-37,-37,-71,-122,113}, 152)));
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
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{29,14,-19,-59,-92,-128,102,64,102,4,-25,-64,-89,-110,115,118,92,49,25,-69,-35,-72,-107,114,22,51,27,-1,-42,-76,-126,124,14,101,34,-28,-60,-28,-70,104,73,49,77,-83,-116,-17}, 78));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{-32,-99,105,79,42,24,-19,-121,-122,-120,97,86,44,11,-27,-113,-37,-65,-119,125,20}, 207) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{81,-18,-56,-76,-120,120,95,50,89,-16,-39,-90,-98,112,68,42,10,-94,-100,-28,-85,103,76,53,9,-20,-64,-20,-122,96,84,94,113}, 126) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{-102,-81,-76,67,29,24,30,-10,-36,-84,-110,114,21}, 193)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,-73,-111,121,72,122,16,-10,-105,-105,-101,112,65,61,24,-12,-128,-86,-116,120,74,100,99}, 160));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{41,-40,-2,-119,-95,80,12,5,5,-87,-55,-92,-123,96,87,48,11,-29,-52,-38,-2,-104,100,79,63,11,-10,-42,-70,-43,114,90,62,20,-29,-113,-26,-84,98,79,56,6,-31,-61,-26,-44,53,8,98,14,-14,-65,-33,-79,-114,126,91,61,1,-73,-43,-71,-111,114,92,120,94,-123}, 114));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{-37,-47,-5,-123,-88,70,26,13,25,-25,-106,-14,-69,99,87,63,80,-56,-49,-96,-119,43,107,57,24,-89,-17,-85,-126,108,2,108,94,95,-35,-47,-71,-102,104,25,28,22,-30,-44,-13,-45,52,17,119,61,-21,-34,-87,-97,42,104,44,20,-90,-20,-128,-60,44}, 128));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{47,-17,-15,-109,-113,-109,116,78,121,-104,49,35,53,83,-98,-46,-9,-62,111,8,114,12,-83,-126,-87,-50,1,70,99,78,35,-62,-25,-40,-97,56,19,60,92,-105,-39,-2,-35,118,19,124,19,-75,-68,-80,-55,38,-116,-20,11,-84,-90,-88,-63,42,69,98,93,-30,-121,-16,127,63,-19,-52,-5,-77,119,94,56,86,117,18,118,18,-74,-73,-81,-56,24,76,108,109,41,107,43,3,-28,-42,-29,-90,96,84,94,126,-99,58,29,58,95,-89,-41,-16,-35}, 97), com.pp.gossiphub.Guard.d(new byte[]{2,12,26,-1,-45,-87,-117,58,93,55,25,-13,-108,-12,-67,125,70,112,27,-17,-35,-20,-86,122,89,104,46,-24,-61,-85,-61,47,31,96,28,18,-8,-35,-87,-38,93,89,35,23}, 65))));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,114,1,-90,-96,-34,-5,-60,123,29,94,24,-79,-87,117,-108,53,11,49,86,-107,-50,-22,-31,107,12,82,8,-96,-95,107,74,-83}, 132), com.pp.gossiphub.Guard.d(new byte[]{6,22,-31,-44,-92,-101,103,67,43,75,-61,-19,-69,-55,40,11}, 84)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-14,-54,-80,-109,117,85,61,89,-22,-40,-71,-127,52,80,62,20,-15,-63,-69,-99,34,5,100}, 160));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{105,22,-3,-48,-74,-124,109,48,92,52,18,-76,-55,-84}, 70), com.pp.gossiphub.Guard.d(new byte[]{-83,-46,-71,-84,-118,120,81,116,2,-5,-47,-71,-39,102,65}, 130), com.pp.gossiphub.Guard.d(new byte[]{-113,-52,-68,-108,114,20,41,12}, 160), com.pp.gossiphub.Guard.d(new byte[]{57,70,33,92,-16,-40,-66,-64,125,88}, 22),
                com.pp.gossiphub.Guard.d(new byte[]{1,59,9,-27,-50,-90,-102,40,68,44,10,-84,-47,-76}, 46), com.pp.gossiphub.Guard.d(new byte[]{102,12,-26,-46,-92,-53,98,70,35,79,20,-19,-56,-13,-103,115,87,119,4,-29}, 73), com.pp.gossiphub.Guard.d(new byte[]{60,86,48,4,-18,-127,-84,-120,105,5,40,24,-88,-60,-84,-118,44,81,52}, 19), com.pp.gossiphub.Guard.d(new byte[]{-41,-74}, 164)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-94,-123}, 209);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-14,-43}, 129).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-108,125,69,49,16,-13,-46,-65,-108,99,1,41,2,-1,-40,-93,-103,96,70,52,7,-21,-47}, 125);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{29,103,68,-19}, 56), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{7,61,-46,-119,-12}, 87) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-117,-63}, 172) +
                com.pp.gossiphub.Guard.d(new byte[]{-17,-123,-120,-95,92,120,102,93}, 161) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{-88,-92}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{-6,-106,-91,78,120,10,54,-80,-117}, 180) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{124,112}, 91) +
                com.pp.gossiphub.Guard.d(new byte[]{73,42,70,-29,-53,-79,-127,100,13,76,42,18,-20,-101,-8,-35,72,124,17,87,-76,-115,-3,-107,117,89,97,3,-7,-57,-90,-55,58,25,96,84,-114}, 40) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-102,54,86,56,22,-13,-61,-16,-51,42,125,7,44,-88,-119,-10,-56,98,64,50,76,-20,-44,-84,-77,-34,47,2,125,75,-109}, 216) +
                com.pp.gossiphub.Guard.d(new byte[]{-62,-94,-50,32,94,45,74,-85,-121,-76,-126,102,69,49,6,-82,-31,-47,-70,-113,115,82,62,86,-4,-42,-94,-108,59,23,2,58,-41,-115,-18,-49,35,88,62,6,-6,-58,-95,-128,43,70,47,20,-20,-2,-54,-72,-104,52,10,118,57,-7,-46,-89,-101,122,86,126,20,-18,-38,-84,-61,47,122,2,47,-91,-122,-9,-38,44,70,36,22,80,-16,-56,-80,-105,16}, 176) +
                com.pp.gossiphub.Guard.d(new byte[]{17,-16,-38,-66,-48,40,117,2,39,-42,-118,-118,-124,98,71,55,1,-25,-126,-90,-127,-110,123,29,56,26,-18,-40,-8,-47,54,26,21,29,-10,-61,-65,-122,106,2,40,10,-2,-56,-17,-19}, 116) +
                com.pp.gossiphub.Guard.d(new byte[]{9,35,-39,-3,-119,-81,63,6,111,59,31,-23,-35,-12,-98,120,76,54,89,-10,-37,-66,-36,118,95,32,9,-31,-55,-27,-117,103,76,53,9,-20,-64,-19,-123,108,83,16,45,21,-3,-55,-65,-99,71,71,36,16,-14,-64,-3,-112,116,70,42,50,-1,-50,-66,-99,97,73,33,22,-86,-37,-81,-115,39,21}, 72) +
                com.pp.gossiphub.Guard.d(new byte[]{113,81,118,46,-76,-98,-76,-47,50,11,15,41,-45,-13,-121,-91,42,7,27,94,-92,-41,-86,-124,110,21}, 24) +
                com.pp.gossiphub.Guard.d(new byte[]{90,-71,-53,-78,-110,53,25,58,82,-77,-61,-32,-78,37,66,42,7,-20,-107,-101,-60,100,64,42,6,-34,-53,-38,-89,-95,62,96,4,71,-59,-99,-24,-87,61,104,12,77,-51,-123,-31,-79,61,15,4,44,-33,-8,-121,-95,43,1,98,67,-92,-34,-6,-126,-92,86,118,123,88,-91,-120,-6,-112,118,68,126,30,-6,-62,-95,-52,119,86,105,28,-11,-45,-96,-18}, 122) +
                com.pp.gossiphub.Guard.d(new byte[]{-128,-97,-65,-112,60,93,53,11,-5,-46,-5,-122,96,92,34,81,-13,-64,-93,-61,107,68,37,14,-28,-62,-24,-124,106,71,48,14,-23,-5,-112,-70,-111,104,26,103,87,-13,-45,-93,-37,125,71,61,28,-81,-100,-13,-54,58,32}, 160) +
                com.pp.gossiphub.Guard.d(new byte[]{92,-69,-33,-70,-112,120,22,119,47,-36,-7,-116,-48,93,65,57,13,-1,-49,-83,-56,70,66,101,45,-57,-126,-20,-34,-33,58,115,25,44,-59,-8,-100,-43,28}, 124) +
                com.pp.gossiphub.Guard.d(new byte[]{-64,-88,-112,103,43}, 165) +
                com.pp.gossiphub.Guard.d(new byte[]{107,74,-20,-53,-81,-119,37,3,24,43,-49,-26,-16,-125,-35,93,95,122,48,-36,-105,-80,-100,120,86,114,31,-1,-37,-18,-99,126,78,57,12,-26,-45,-26,-100,97,87,101,107}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{-49,-95,-19}, 169) +
                com.pp.gossiphub.Guard.d(new byte[]{40,-34,-14,-27,-45,62,82,49,7,-30,-61,-65,-97,46,95,35,69,-24,-36,-95,-117,98,11,50,6,-16,-46,-87,-80,-112,51,79,63,17,-71,-118,-23,-39,113,81,37,93,-1,-59,-93,-126,36,38}, 123) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-111,-96,73,91,3,122,83,-1,-37,-83,-103,56,69,44,7,-25,-41,-68,-33,122,93,40,30,-8,-123,-7,-57,116,67,49,16,-22,-52,-90,-109,-96,109,78,61,18,-2,-105,-96,-102,122,18,94}, 163) +
                com.pp.gossiphub.Guard.d(new byte[]{34,12,-87,-13,-25,-53,99,4,97,70,-46,-13,-2,-105,-71,62,27,7,89,-66,-111,-10,-110,102,86,34,81,-67,-34,-18,-49,124,74,41,2,-23,-64,-93,-40,88,1,102,49,-53,-40,-30,-1,-34,59,24,125,43,-60,-9,-100,-80,49,18,99,78,-96,-54,-88,-102,36,68,60,4,-21,-99,-27,-112,107,71,47,106}, 75) +
                com.pp.gossiphub.Guard.d(new byte[]{-73,-106,-90,-111,119,18,124,25,-81,-116,-30,-56,91,97,14,71,-12,-119,-77,-123,111,87,36,93,35,-68,-26,-126,-89,56,100,114,43,-76,-102,-94,-110,126,68,53,82,-46,-113,-24,-91,79,126,23,47,-61,-3,-104,-63,45,3,96,125,90,-50,-17,-102,-77,93,26,119,68,-85,-101,-73,-105,103,31,33,27,-31,-64,-21,-106,117,8,51,20,-16,-63,-55}, 151) +
                com.pp.gossiphub.Guard.d(new byte[]{122,89,-3,-44,-66,-102,52,17,9,62,-37,-14,-18,-65,99,95,43,29,-19,-61,-26,-107,97,81,111,0,-16,-17,-98,-114,-81,90,115,29,88,-70,-120,-11,-48,93,119,6,47,-57,-21,-107,-50,1}, 90) +
                com.pp.gossiphub.Guard.d(new byte[]{-7,-41,-77,-97,56,108,118,88,-6,-109,-16,-43,67,107,5,79,-84,-10,-22,-49,46,7,29,69,-90,-121,-111,-91,75,61,30,112,16,-2,-102,-21,-51,55,107,117,70,-83,-99,-75,-107,121,1,35,25,-25,-58,-14,-56,115,78,32,10,-119}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{-27,-60,112,71,53,20,22,-16,-38,-81,-37,106,76,44,87,-27,-48,-73,-122,96,84,112,14,-32,-55,-66,-124,99,77,23,14,-30,-123,-26,-57,76,100,23,0,54,-40,-28,-7,-38,43,6,120,18,-16,-62,-4,-100,100,92,35,100}, 197) +
                com.pp.gossiphub.Guard.d(new byte[]{83,-78,-44,-77,-121,97,13,110,48,-59,-30,-107,-57,83,85,32,2,-10,-60,-92,-1,-97,115,88,41,21,-16,-36,-120,-97,113,20,126,76,-79,-108,-127,-85,90,115,3,47,-47,-118,-51}, 115) +
                com.pp.gossiphub.Guard.d(new byte[]{4,-20,-20,-37,-41}, 97) +
                com.pp.gossiphub.Guard.d(new byte[]{-23,-56,98,69,45,11,-93,-123,-102,-87,-79,88,114,1,91,-43,-41,-8,-74,120,81,38,28,-5,-43,-16,-41,37,1,108,14,-28,-38,-67,-107,99,5,20,15,-29,-40,-32,-104,-97,112,89,40,90,-16,-53,-9,-123,124,83,61,23,-11,-112,-96,-101,121,12,63,5,-26,-113,-51}, 201) +
                com.pp.gossiphub.Guard.d(new byte[]{34,10,-120}, 68) +
                com.pp.gossiphub.Guard.d(new byte[]{56,31,-13,-43,-7,-33,83,121,27,49,-52,-32,-108,-93,74,122,106,102}, 93);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-81,-62}, 130), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-49,-5,-102,-35,38}, 138)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{105,57,24,-26,-38,-3,-58}, 44)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{27,49,-45,-7,-124,-88,92,107,18,34}, 95));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{18,58,13,-8,-56,-5,-66,124,78,62,21,-16,-108,-11,-46,80,84,111,39,-55,-116,-29,-72,102,71,51,79}, 64)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-122,-100,125,69,112,14,-19,-50,-87,-104,121,9,46,6,-17,-55,-95,-121,34,9,39,45,31,-13,-56,-5,-87,76,24,39,19,-25,-39,-70,-127,98,89,32,0,-92}, 212) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{114,23,120,15,-88,-119,-84,-52,11,73,110,79,38,-59,-30,-62,98,7,127,63,88,-80,-36,-3,-60,121,30,80,22,-77,-116,124,-110,55,53,47,73,-128,-52,-19,-59,105,14,121,6,-93,-123,99,-126,39,38,95,120,122,-4,-99,-5,-103,62,8,-10,21,-78,-117,-78,-42,23,79,104,114,44,-53,-20,-48,104,0,89,5,-93,-92,-94,-57,27,127,25,90,-35,59,106,53,25,-18,-106,-110,-107,126,87,34,80,111,8,117,12,-83,-108,-87,-50,0,70,99,76,46,-62,-25,-26,-97,56,52,60,93,-123,25,-72,-47,3,85,114,67,-14,-106,-41,79,110,11,91,11,-83,-82,-88,-63,40,-123,36,69,-108,-63,-25,-34,-98,59,14,59,93,-104,-40,-15,-34}, 146),
                            com.pp.gossiphub.Guard.d(new byte[]{6,45,27,-18,-44,-5,-77,93,75,119,23,-27,-60,-65,-101,116,84,110,78,-34,-59,-84,-124,41,71,50,18,-91,-12,-81,-125,120,0,120,63,16,-7,-56,-6,-33,56,91,55,0,-6,-48,-70,-47,119,78,35,8}, 64))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,11,58,94,-103,-41,-16,-22,-76,83,116,91,-16,-119,-16,-115,42,27,42,79,-90,-57,-32,-38,100,5,116,1,-90,-73,30,-67,-38,61,90,127,71,-9,-112,-3,84,115,20,125,16,-87,-112,109,-116,45,24,41,78,-112,6,-91,-62,37,66,102,103,31,-72,-85,-68,-36,27,89,126,95}, 125), com.pp.gossiphub.Guard.d(new byte[]{-7,-81,-99,117,78,121,42,-8,-39,-95,-44,99,87,35,29,-26,-35,-66,-123,100,68,105,78,-89,-44,-96,-112,113,91}, 190))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{9,23,-10,-123,-83,-112,34,66,53,45,12,-8,-46,-81,-106,96,24,34,24,-15,-47,-95,-46,124,81,38,0,-7,-55,-91,-117,103,75,34,72,-91,-12,-81,-121,96,83,90,126,30,-12,-34,-71,-110,56,85,55,22,-1,-109,-95,-98,127,65,96}, 72) : otaMaintMsg;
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
                String headline = com.pp.gossiphub.Guard.d(new byte[]{-113,-51,98,78,61,73,-3,-41,-94,-124,112,70,98,8,-13,-65,-52,-72,-115,110,83,43,29,-13,-106,-95,-101,51,81,62,30,-5,-57,-93,-103,110,10,60,27,-18,-56,-94,-60,83,114,97,44,55,-50,-109}, 206);
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = com.pp.gossiphub.Guard.d(new byte[]{85,95,46,88,-16,-41,-72,-111,51,21}, 27) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-106,-16,-55,46,72,34,12,-29,-57,-83,-57,115,85,32,2,-10,-60,-77,-1,-97,111,89,123,8,-4,-39,-77,-113,52}, 177);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,30,37,66,-67,-62,-25,-48,-97,57,48,60,93,-73,-39,-2,-55,118,19,100,-45,-14,-105,-2,-113,41,42,44,77,-115,-55,-18,-49,102,3,91,3,-91,-90,-96,-7,-42,125,27,92,26,-65,-112,-73,-47,24,84,117,74,49,-48,-23,-12,109,10,117,10,-81,-102,-89,-63,4}, 104), com.pp.gossiphub.Guard.d(new byte[]{-57,-42,-96,-121,117,93,110,32,-19,-62,-92,-99,109,73,39,11,-25,-58,-30,-96,99,107,87,43,25}, 148))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{44,-4,-37,-22,-128,123,7,37,16,-10,-47,-89,-113,116,115,71,125,9,-11,-34,-68,-118,55,91,52,29,-3,-58,-76,-98,110,64,46,9,-91,-118,-103,-124,98,71,54,1,-93,-63,-87,-123,-100,117,29,62,26,-7,-46,-8,-124,121,90,58,93}, 109) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{26,6,-12,-56,-5,-69,105,72}, 95), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{109,126,16,57,-35,-17,-107,-85,65,23,3,37,-48,-14,-122,-76}, 32)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{51,-7,-52,-6,-84,104,83,55,1,-15,-109,-128,-108,113,75,55,76}, 125));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{51,18,113,-110,17,58,-19,-52,43,92}, 19) + newVer + com.pp.gossiphub.Guard.d(new byte[]{110,69,-50,-34,-93,-123,108,7}, 78) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{-109,48,113,-78,15,0,8,-5,-117,-102,-120,124,68,46}, 179) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{74,-86}, 106) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{119,87,63,9,-69,-56,-6,-73,125,64,118,28,-6,-109,-122,-103,121,92,110,56,-4,-49,-85,-99,109}, 32)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{61,-15,-37,-85,-98,120,11,45,8,-27,-62,-75,-55,36,74,47,17,-14,-16,-56,-72,-111,126,84,45,11,-73,-112,-11,-121,118,81,36,2,-26,-38,-76,-52,126,90,45,9,-13,-61,-74,-60,106,76,34,12,10,-6,-40,-72,-43}, 113));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{-85,34,95,92,61,114,62,13,-71,-1,-74,-101,112,14,115}, 161)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-127,-115,-127,101,77}, 148), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{-96,-34,-67,-77,103,66,57,55,-26,-42,-82,-53,83,114,30,44,55,-50,-30,-118,-54,52,88,40,28}, 143);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{126,54,15,-7,-38,-70,-107,119}, 58)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{58,-9,-57,-81,-43,65,97,30}, 121)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,39,69,98,93,-30,-121,-55,-65,-40,53,92,125,72,-7,-97,-36,-106,51,21,-13,18,-73,-126,-81,-56,50,76,109,104,-23,-114,-46,70,101,2,105,2,-89,-98,-33,-8,-18,124,28,69,25,-66,-119,118,-107,50,28,50,87,-82,-49,-23,-14,108,13,98,9,-82,-104}, 72), com.pp.gossiphub.Guard.d(new byte[]{0,12,-11,-49,-84,-80,-97,121,28,14,40,-43,-104,-94,-104,116,66,50,27,-3,-47,-83,-126,104}, 68))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{19,50,-95,-20,-9,-114,-35,73,75,62,24,-20,-46,-10,-96,70,127}, 67), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{-27,-86,-108,106,71,37,65,95,-47,-51,-71,-107,58,80,54,87,-43,-35,-90,-100,127,84,127,45,-4,-62,-69,-104,111,91,104,19,-23,-123,-96,-116,117,79,44,48,31,-7,-122,-47}, 166) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{25,22,-24,-34,-77,-111,53}, 90)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-29,-30,-49,-18,-117,-2,-117,44,22,40,65,-124,-59,-30,-10,-94,65,102,74,30,-69,-106,-69,-36,38,-104,55,80,-84,-44,-12,-19,113,23,72,14,-85,-73,-85,-51,14,-119,-25,6,-93,-120,-93,-59,12,64,25,110,29,-70,-123,-70,-33,17,87,112,105,-12,-107,-20,-111,54,31,46,74,-117,11,-86,-49,34,71,97,98,-28,-123,-6,-127,39,18,94,123,99,59,-38,-1,-19,119,16,101,20,-76,-75,113,-112,41,41,45,74,-93,-54,-17,-48,103,1,72,4,-91,-67,-95,-58,-51,-66,93,122,110,-6,-97,-24,-105,49,52,52,85,-70}, 177), com.pp.gossiphub.Guard.d(new byte[]{11,74,-73,-29,-121,-72,51,81,62,0,-26,-53,-87,-51,43,122,40,27,-13,-61,-27,-115,109,2,35,18,16,-23,-50,-71,-119,58,77,55,87,-1,-37,-89,-121,115,93,60}, 89))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-53,-56,-74,-100,36,118,16,45}, 136)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{30,54,-55,-114,-128,-119,101,95}, 81) : com.pp.gossiphub.Guard.d(new byte[]{99,59,15,-1,-40,-21,-89,108,70,50}, 48);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-49,98,7,104,63,89,-112,-36,-3,-35,-71,88,113,99,-11,-110,-29,-110,55,20,47,73,-118,12,-85,-52,22,72,96,107,-27,-126,-20,-126,39,30,95,120,87}, 37), com.pp.gossiphub.Guard.d(new byte[]{-19,-71,-121,54,65,59,83,-47,-35,-65,-100,107}, 185)) : tr(com.pp.gossiphub.Guard.d(new byte[]{53,82,-72,-46,-10,-3,111,8,127,12,-84,-95,-87,-50,24,70,99,91,-29,-124,-61,64,-97,56,19,60,92,-99,-39,-2,-33,118,18,85}, 213), com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-80,-97,105,28,22,31,-9,-51}, 161));
        int sCol = running ? 0xFFDC2626 : 0xFF047857;
        styleActionBoxTile(homeMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
        styleActionBoxTile(detailMenuBox, fill, stroke, icoBg, icoKind, Color.WHITE, tStr, tCol, sStr, sCol);
    }

    private void toggleFloatingFromHome() {
        if (OverlayService.isRunning) {
            stopService(new Intent(this, OverlayService.class));
            OverlayService.isRunning = false;
            refreshMenuToggleTiles();
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-47,121,31,90,22,-77,-122,-77,-43,26,80,105,113,-19,-118,-12,-118,47,42,-25,6,-93,-118,-93,-59,6,64,25,118,29,-69,-70,122,-103,62,27,54,83,-68,-45,-11,-4,112,9,105,-51,-20,-115,-13,-119,47,56,38,66,-125,-61,-28,-6,96,56,57}, 60), com.pp.gossiphub.Guard.d(new byte[]{12,5,-25,-58,-78,-116,106,68,98,44,-27,-15,-53,-3,-77,93,124}, 74))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-44,-74,-123,97,107,52,19,-4,-43,-112,-121,105}, 184), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-96,-98,100,78,58,4,-29,-59}, 210), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{54,111,-127,17,21,1,-17,-49,-96,-114,110}, 212), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{34,-18,-49,-83,-115,99}, 108), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-58,-52,-90,-127,106,73,81,57,83,-78,-107}, 133), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,21,36,68,-125,-63,-26,-64,94,125,26,72,-38,-7,-98,-5,-106,50,53,51,84,-87,-48,-24,-29,109,10,84,-54,-23,-114,-64,-122,35,58,35,69,-116,-64,-103,-62,-99,58,4,58,95,-80,23,-74,-45,14,83,117,118,-16,-119,-37,77,108,13,115,9,-82,-67,-90,-62,9,67,100,122,-32,-72,-71,115,82,-75}, 103), com.pp.gossiphub.Guard.d(new byte[]{-21,-81,-125,102,79,42,12,-26,-128,-19,-79,-110,104,27,124,89,-38,-40,-71,-122,96,19,19,18,-13,-54,-67,-98,34,5,100}, 168)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{88,-27,-52,-89,-121,119,92,127,13,-25,-61,-29,-104,127}, 119), com.pp.gossiphub.Guard.d(new byte[]{-72,-59,-84,-121,103,87,60,95,-9,-52,-92,-126,36,89,60}, 151), com.pp.gossiphub.Guard.d(new byte[]{-118,-73,-127,107,79,111,44,11}, 165), com.pp.gossiphub.Guard.d(new byte[]{70,-5,-46,-23,-121,109,77,109,18,-11}, 105),
                com.pp.gossiphub.Guard.d(new byte[]{-3,-121,117,65,42,2,-2,-124,-88,-128,102,8,53,16}, 210), com.pp.gossiphub.Guard.d(new byte[]{-73,-45,-73,-127,117,28,51,21,-14,-128,-91,-98,121,4,40,0,-26,-120,-75,-112}, 152), com.pp.gossiphub.Guard.d(new byte[]{93,-11,-47,-69,-113,34,77,47,8,-90,-55,-73,-55,103,77,45,77,-14,-43}, 114), com.pp.gossiphub.Guard.d(new byte[]{103,70}, 20)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{106,77}, 25);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{20,-13}, 103).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{13,-30,-63,-27,-121,108,90,32,3,-30,-59,-82,-121,114,14,88,49,14,-17,-46,-86,-111,121,69,52,26,-26}, 110);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-11,-54,-85,-98,102,93,53,1,-16,-34,-94}, 123))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{-24,-60,-124,-2,-115,117,95,53,31,-72}, 129) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{91,-57,-2,-45,-72,-36,103,70,121,8,-2,-46,-70,-110,51}, 97) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{112,92,108,86,-27,-35,-73,-99,119,16}, 25) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{-19,-68}, 192), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{35,28,-16,-114,-30}, 86));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{3,26,-74}, 95))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{103,23,-12,-54,-89}, 72)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{-46,-55,-25}, 142))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-25,-52,-91}, 138));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{124,83,57,16,-14,-44,-68}, 31));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{24,-2}, 106))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{111,48,88,-54,72,75,51,15,-13,-63}, 141), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-29,-81,-80,-115,105,28,30,20,-2,-47,-71,-109,53,102,54,19,-11,-55,-18}, 161)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{112,45,67,-49,92,88,34,5,-29,-57,-81}, 146), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-115,-121,100,68,31,12,18,-13,-49,-11,-81,85}, 195), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, com.pp.gossiphub.Guard.d(new byte[]{120,38,7,-13,-122,-86,-106,35,116,40,18,11,-21,-36,-80,-37,87,88,43,3,-13,-57,-5,-91,95,126,3,79,-90,-1,-93,-124,126,9,7,41,-81,-123,-86,-122,103,69,37,59}, 42)));
                    Intent mi = getPackageManager().getLaunchIntentForPackage(com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,57,3,-5,-64,-90,-128,105,81,48,74,-18,-61,-90,-119,-116,117}, 209));
                    if (mi != null) {
                        mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(mi);
                    }
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{41,8,-56,-38,-67,-124,76,94,56,19}, 89), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{109,73,57,26,-10,-51,-80,-88,126,92,48,22,-51,-45,-91,-115,108,65,41}, 30), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{19,19,-3,-35,-19,-42,90,122}, 91)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{41,-61,-21,-116,-86,35,119,15,44,48,-35,-10,-103,-65}, 104)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{92,120,22,51,-41}, 29)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-26,-109,52,38,48,73,-119,-51,-22,-61,-86,73,110,77,-26,-126,-55,-125,36,17,32,120,97,-3,-101,-48,-102,63,36,55,80,-67}, 22), com.pp.gossiphub.Guard.d(new byte[]{86,86,63,30,-8,-107,-122,-106,99,68,57,29,-21,-55}, 26)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{56,-36,-11,-104,-66}, 116)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-47,-50,-30,-80}, 51) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{56,112,55,24,-15}, 24) : com.pp.gossiphub.Guard.d(new byte[]{93,-37,-38,-73,-100,107}, 125)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{30,28,63,-49,-13,-113,-67}, 62)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-36,107,12,118,8,-95,-121,-91,-62,60,66,103,78,-33,-2,-101,-55,-101,60,9,56,80,-105,-43,-14,-37}, 46), com.pp.gossiphub.Guard.d(new byte[]{-106,-122,102,68,37,50,94,-42,-39,-94}, 196))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-42,-13,-60,115,20,110,16,-87,-113,-83,-54,52,74,111,70}, 54), com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-76,74,107,0}, 178))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-63,-107,51,52,50,87,-66,15,-82,-53,62,75,108,87,-24,-127,-63,-123,34,27,34,70,-121,-1,-104,-11,-100,60,55,57,94,-81,22,-75,-46,0,-110,49,86,-95,-50,-22,-21,107,13,86,8,-95,-104,-91,-62,37}, 24), com.pp.gossiphub.Guard.d(new byte[]{45,-7,-55,-9,-66,121,90,51,85,-40,-38,-79,-108,126,92,43,30}, 125))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-117,-117,-86,92,110,16,32}, 171));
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
                com.pp.gossiphub.Guard.d(new byte[]{96,33,98,-1,-65,126,95,52,15,-9,-52,-19,-42,53}, 130) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{33,98,-93,0,123,59,11,-11,-40,-65,-39,81,115,108,85,-76}, 195) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{109,68}, 77) + tr(com.pp.gossiphub.Guard.d(new byte[]{56,80,-79,24,-76,-43,51,81,118,80,-18,-117,-31,-117,44,23,40,65,-127,-59,-30,-37,-94,65,102,109,30,-69,-87,-69,-36,56}, 216), com.pp.gossiphub.Guard.d(new byte[]{19,108,36,26,-24,-44,-65,-98,58,117,55,20,-3,-48,-80}, 34)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{69,98,101,-30,-121,-22,-65,-40,53,92,125,68,-7,-98,-25,86,117,18,86,18,-74,-67,-81,-56,34,76,109,84,-23,-114,-46,-122,34,41,35,68,-98,-64,-103,-31,-99,58,22,-6,25,-66,-96,-74,-46,19,83,116,95,48,-49,-24,-2,-84,75,108,71,-24,-128,-63,-123,35,60,34,71,-66,-1,-104,-5,70}, 165), com.pp.gossiphub.Guard.d(new byte[]{59,-18,-43,-51,-2,-68,127,79,51,15,-3,-105,-111,-108,121,86,33,81,-74,-113,-117,-107,124,66,56,16,-78}, 98))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{118,19,91,19,-76,-89,-80,-55,38,77,107,96,42,-55,-18,-14,102,2,79,3,-92,-119,-96,-8,-11,-67,92,125,109,-7,-97,-48,-106,51,26,51,85,-106,-48,-23,-34,-83,76,109,88,-23,-114,-7,-122,35,35,35,68,-71,-64,-104,-39,-99,58,19,58,94,-107,-41,-16,-51,-76,83,116,116,-16,-120,-61,-115,42,4,42,79,-74,-57,-32,-16,100,4,79,1,-90,-128,-34,-5,-61,123,28,116,-40,-9,-112,-3,-108,52,53,49,86,-120,-50,-24,-56,-127,74,111,64,-25,-128,-6,-124,37,56,33,71,120,62,26,-68,-35,42,89,126,72,-10,-109,-11,-109,52,14,48,73,-96,13,-84,-51,31,73,111,108,-26,-125,-27,68,-94,65,102,80,-34,-3,-102,-63,-102,63,6,55,80,-65,20,-77,-44,55,80,105,81,-19,-118,-29,74,105,14,66,6,-93,-127,-93,-60,45,64,25,96,-35,91,90,55,28,-21,-105,54,83,-79,-45,-11,-10,112,9,91,13,-85,-84,106,-119,46,48,38,66,-125,-61,-28,-49,-96,127,24,123,28,-68,-67,-71,-34,1,86,114,115,51,-46,-9,-27,111,8,114,12,-83,-126,-87,-49,6,70,99,76,-29,-121,-27}, 150),
                    com.pp.gossiphub.Guard.d(new byte[]{85,85,121,25,-12,-62,-68,-126,118,18,54,17,-30,-53,-19,-128,98,73,44,6,-12,-61,-74,-60,108,76,97,25,16,-21,-49,-4,-102,121,90,55,2,-8,-63,-12,-118,119,69,126,101,-38,-52,-68,-53,45,123,45,3,-29,-64,-87,-61,73,68,57,120,94,-1,-39,-73,-107,110,24,56,4,-75,-42,-95,-99,102,67,42,78,-54,-51,-90,-113,122,8,51,7,-25,-124,-73,-115,33,65,92,42,20,-22,-38,-82,-100,54}, 27))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,41,88,113,73,-11,-110,-14,-110,55,15,47,72,-93,12,-85,-52,28,72,96,109,-27,-126,-30}, 91), com.pp.gossiphub.Guard.d(new byte[]{56,-20,-52,-94,-125,104,4,8,7,-8}, 106))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-99,-33,-103,63,58,54,83,-69,-45,-12,-49,112,9,111,13,-86,-123,-86,-49,55,71,96,77}, 28), com.pp.gossiphub.Guard.d(new byte[]{35,-27,-51,-42,-80}, 98))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{70,99,72,-29,-124,-23,-128,-40,19,93,122,92}, 166), com.pp.gossiphub.Guard.d(new byte[]{-45,-61,-95,-98,105}, 144)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-54,-94,-113,100}, 40), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-102,71,94,50,42,-32,-36,-71,-108,126}, 187), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,105,118,58,2,-32,-41,-95,-112,106,126,52,48,21,-8,-46}, 204), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-39,-122,-116,120,93,48,26,-52,-41,-87,-128}, 124), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{-44,-77}, 175);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-18,-55,-86,-125,90,77,39}, 137), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{89,52,9}, 50), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{70,58,17,-23,-19,-37,-82,-93,122,78}, 35), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{71,55,19,-31,-21,-41,-78,-110,68,94,56,1,-28}, 35), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{92,63,15,-13,-49,-67}, 61), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-65,-122,75,86,42,1,-7,-35,-85,-119}, 214), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-88,-63,32,69,99,124,-30,-121,-2,127,-98,59,41,59,92,-87,-40,-16,-15,-75,84,117,116,-15,-106,-40,-114,42,43,-21,10,-81,-102,-89,-64,18,68,101,101,-31,-122,-105,126,-99,58,46,58,95,-88,-41,-15,-12,116,21,122}, 72), com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-117,108,95,46,74,-27,-57,-96,-113,107,4,37,11,-13,-45,-53,-16}, 176)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,64,-17,-120,-14,-116,45,11,41,78,-72,-58,-29,-54,-93,66,103,82,31,-72,-125,-68,-35,29,89,126,79,-10,-110,-45,-109,52,25,48,72,-125,-51,-22,-45,-80,-119}, 178), com.pp.gossiphub.Guard.d(new byte[]{25,15,-19,-51,-94,-117,37,104,42,1,-28,-50,-52,-69,-57,60}, 75)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-90,-61,54,67,100,95,-32,-71,-71,-67,-38,35,90,126,127,-9,-112,-3,-108,52,63,49,86,-73,14,-83,-54,59,74,111,87,-25,-128,-28,-124,37,29,33,70,81,62,-35,-6,-18,122,31,104,23,-79,-76,-76,-43,58}, 70), com.pp.gossiphub.Guard.d(new byte[]{-22,-78,-110,112,81,62,82,-35,-39,-84,-117,99,95,46}, 184)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,43,35,68,-108,-64,-103,-63,-99,58,4,-6,25,-66,-94,-74,-46,31,83,116,80,48,-49,-24,-53,108,13,117,9,-81,-72,-90,-62,3,-125,34,70,-89,-1,-104,-62,-100,61,5,-7,24,-79,-95,-75,-45,20,82,119,94,47,-50,-21,-22,107,12,99,8,-95,-114,-91,-62,61,66,103,80,-33,-2,-101,-39,-101,61,52,56,81,-71,-43,-14,-51,114,23,69,15,-88,-109,-84,-51,3,73,110,79,-26,-126,-55,-125,36,62,32,120,121,61,-36,-3,-4,121,30,127,22,-77,-122,-77,-44,4,-112,47,72,-76,-52,-19,-58,105,15,64,6,-96,-128}, 102),
                com.pp.gossiphub.Guard.d(new byte[]{-112,-118,111,77,34,11,95,-1,-99,-69,-102,119,92,120,27,-1,-42,-79,-99,97,84,112,11,-25,-33,-87,-120,126,69,49,71,-23,-53,-80,-116,34,88,47,42,12,-67,-35,-72,-103,118,77,57,2,-69}, 197)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{-116,-31,-95,-107,107,66,37,101,94}, 134) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{2,15,15,-25}, 65));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-13,-77,-125,125,80,55,81,-39,-21}, 183), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-13,-77,-125,125,80,55,81,-39,-21,-18,-114,99,91,35,12,-20,-122}, 183)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{49,-48,-45,-10,-115,-47,67,98,1,32,-70,-18,-115,-84,75,31,9,40,-41,-10}, 97));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-55,100,5,124,1,-90,-69,-34,-5,-61,123,28,107}, 39), com.pp.gossiphub.Guard.d(new byte[]{-1,-70,-108,122,93,59}, 188)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-124,37,18,33,70,64,-2,-101,-3,-101,60,6,56,81,-72,21,-76,-43,32,81,118,81,-18,-117,-53,-117,44,17,40,64,-127,-59,-30,-53,98,6,77,63,88,-91}, 100), com.pp.gossiphub.Guard.d(new byte[]{-52,-40,-72,-98,127,84,120,59,-1,-42,-79,-99,97,84}, 158)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{39,64,-67,-60,-27,-62,97,6,0,62,91,-119,27,-70,-33,40,87,112,74,-12,-107,-13,-111,54,16,46,75,-94,11,-86,-49,29,71,97,110,-28,-123,-29,65,96,57,24,61,90,-92,-38,-1,-48,119,19,113}, 199), com.pp.gossiphub.Guard.d(new byte[]{-40,-46,-81,-97,107,24,54,86,-29,-43,-65,-101,117,16,61,11,-23,-55,-82,-121,41,67,34,31,-85}, 157))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{35,68,-79,-64,-103,-31,-99,58,26,58,95,-89,-41,-16,-37,-76,83,116,72,-16,-119,-44,-115,43,38,42,79,-109,-57,-31,-30,-86,-115,-20}, 195), com.pp.gossiphub.Guard.d(new byte[]{-17,-71,-97,127,92,53,30,-8,-46,-6,-35,60}, 189)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-61,-28,-47,96,57,1,61,90,-70,-38,-1,-57,119,16,123,-44,-13,-108,-29,-112,41,16,45,74,-116,-54,-17,-48,103,1,66,4,-91,-118,-95,-57,-14,126,27,100}, 35), com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-126,96,65,46,66,-51,-55,-36,-69,-109,111,94}, 168)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{41,-60,-27,-118,-79,77,118,30,36,58,-56,-12,-97,-66,69,117,23,52,-35,-16,-112}, 104).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{8,28,-4,-46,-77,-104,52,85,51,24,-4,-54,-86}, 90) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,90,-25,-128,-5,-124,37,37,33,70,71,-2,-102,-37,-101,60,17,56,80,-101,-43,-14,-53,-78,81,118,71,-18,-117,-13,-117,44,13,40,64,-127,5,-92,-59,7,65,103,82,30,-69,-109,-69,-36,39,88,113,87,-11,-110,-3,-110,55,15,47,72,-91,-52,-19,-1,105,15,64,-58,-27,-126,-19,-126,38,39,95,120,69,-4,-100,-35,-103,62,43,-10,21,-78,-107,-78,-41,47,79,104,69,44,3,30,12,-28,-62,-95,-105,101,78,107}, 170), com.pp.gossiphub.Guard.d(new byte[]{-35,-36,-84,-41,93,80,45,83,112,49,114,-49,77,66,34,31,-21,-54,-68,-57,71,65,41,10,-20,-127,-24,-117,-101,113,89,60,8,-8,-43,-2}, 154))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{31,-24,-53,-91,-115,95}, 108), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-51,-66,-99,119,95,0}, 190), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{34,70,-89,63,-34,-5,-38,123,28,102,24,-79,-98,117,-108,53,55,49,87,-126,-50,-21,-61,107,12,119,8,-95,-77,-91,-61,14,66,103,88,31,-71,-70,-68,-35,34}, 194), com.pp.gossiphub.Guard.d(new byte[]{122,74,-51,-55,-66,-58,68,71,32,7,-14,-45}, 75)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{86,117,18,117,18,-73,-113,-81,-56,37,-116,43,76,-116,-56,-32,-21,101,2,108,2,-89,-98,-33,-8,-24,124,28,87,25,-66,-113,-74,-46,19,83,116,73}, 118), com.pp.gossiphub.Guard.d(new byte[]{105,44,-26,-33,-74,-60,66,65,34,5,12,-19}, 73)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-45,38,83,116,79,-16,-119,-55,-115,42,0,42,79,-105,-57,-32,-37,100,5,69,1,-90,-79,30,117,-100,61,60,57,94,-65,-42,-13,-58,115,20,110,16,-87,-128,-83,-54,52,74,111,119,-25,-127,-62,-124,37,3,-31,0,89,-72,-35,-6,-60,122,31,112,-34}, 86), com.pp.gossiphub.Guard.d(new byte[]{124,38,8,-24,-40,-94,-121,108,8,111,51,-21,-56,-86,-113,104,84,90,58,93,-40,-38,-93,-118,49}, 48))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-35,-6,-2,122,30,85,23,-80,-102,-76,-43,44,81,118,122,-18,-118,-63,-117,44,54,40,65,-71,-59,-30,-50,-94,65,102,109,30,-69,-126,-69,-36,30,88,113,78,-11,-109,-44,-110,55,24,47,73,-128,-52,-19,-46}, 61), com.pp.gossiphub.Guard.d(new byte[]{92,95,47,19,-17,-35,-9,-70,124,87,54,28,-30,-43}, 29)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-6,-109,53,54,48,72,-111,-51,-22,-43,106,15,110,-57,-26,-125,-14,-125,37,38,32,121,73,39,28}, 22), com.pp.gossiphub.Guard.d(new byte[]{-35,-53,-91,-127,99,6,48,10,-9,-53,-83,-38,-33}, 139)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-75,-108,47,99,0,33,-85,-45,-80,-111,126}, 209), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,89,11,-83,-94,-88,-63,46,69,99,104,34,-63,-26,-15,-98,58,59,59,93,-122,-40,-15,-56,117,18,117,-46,-15,-106,-7,-114,42,43,43,76,-66,8,-89,-64,60,68,101,113,-31,-121,-96,-66,-37,34,91,124,73,56,-41,-16,-47,116,21,108,17,-74,-97,-82,-53,51,75,108,127,40,-57,-32,-51,100,4,69,1,-90,-104}, 142), com.pp.gossiphub.Guard.d(new byte[]{30,10,-8,-56,-66,-53,111,81,56,14,-12,-64,-73,-61,109,79,96,38,17,-24,-50,-5,-104,118,77,57,18,-75,-48,-74,-124,120,83,42}, 80));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,95,-20,-115,-12,-119,46,32,38,67,-68,-61,-27,-26,96,57,22,61,91,-106,-38,-1,-64,-73,86,115,114,-13,-108,-7,-112,41,28,45,74,-98,10,-87,-50,63,70,99,79,-29,-124,-13,65}, 175), com.pp.gossiphub.Guard.d(new byte[]{119,19,58,-35,-7,-123,-80,52,102,28,61,-33,-20,-123,-88,72}, 59)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,73,-18,-117,-14,-117,44,25,40,64,-121,-59,-30,-64,-93,-127,32,121,113,-3,-102,-52,-102,63,7,55,81,-118,-44,-12,-11,-79,80,105,65,-19,-118,-11,-118,47,0}, 177), com.pp.gossiphub.Guard.d(new byte[]{19,6,-11,-36,-95,-128,105,11,-88,-23,42,-121,-123,-118,106,87,43,15,-11,-6}, 82)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-45,-67,-128,103,79}, 178), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-17,-45,-81,-101,109,81,56,24,-52}, 157), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{81,45,21,-31,-21,-41,-78,-110,67}, 35), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{2,-13,-50,-94,-120,84}, 113), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-17,-40,-69,-107,125,110}, 156), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{70,60,6,-16,-60,-90,-127,99,117}, 52), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{-54,-69,-106,122,80,12}, 185), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{48,1,-32,-52,-38,-121}, 67), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{19,-12,-60,-86,-112,110,64,52,54,17,-13,-27}, 103), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{110,31,-23,-38,-65,-128,122,66,53,69,-44,-13,-30,-83,72,79,30,8,12,-1,-37,-83,-99,55,30,23,1,-6,-34,-75,-48,121}, 78) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{-24,-53,47}, 195), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{-15,-67,-109,115,92,42,78,-53,-64,-92,-117,125,65,41,1,-91,-32,-86,-111,113,76,94,39,93,-6,-46,-88,-118,108,22}, 180));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-92,-115,100,67,38,88}, 137) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{-99,58,29,58,94,-121,-41,-16,-53,-76,83,116,100,-16,-119,-2,-115,43,44,-22,9,-82,-95,-90,-61,19,67,101,102,32,-1,-104,-17,-100,61,45,57,94,-112,-42,-13,-36,-77,82,119,101,-17,-120,-3,-116,44,43,41,78,-81}, 125), com.pp.gossiphub.Guard.d(new byte[]{14,17,-7,-38,-87,-100,56,91,57,18,-3,-35,-14,-105,121,93,61,25,-94}, 94)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-105,48,7,52,85,-84,-47,-10,-24,110,11,116,11,-83,-82,-88,-63,46,69,99,110,-30,-121,-8,127,-98,59,38,59,93,-98,-40,-15,-29,-75,84,117,75,-15,-106,-43,-114,42,33,43,76,-110,-56,-32,-31,-85,-118,-19}, 119), com.pp.gossiphub.Guard.d(new byte[]{-12,-92,-110,-106,120,68,53,21,-3,-103,-76,-98,117,80,58,0,-9,-97,-2,-63}, 162)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{54,-46,-30,-118,-79,65,96}, 120).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{117,84,55,27,-9,-43,-113,-120,111,64,41,24}, 22), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,63,47,72,-118,12,-85,-52,30,72,96,97,-27,-126,-19,-126,38,39,95,120,77,60,-37,-4,-41,120,16,81,21,-77,-84,-78,-41,46,79,104,75,44,-53,-20,-33,104,0,65,5,-94,-108,98,-127,38,51,94,123,66,59,-38,-1,-2,119,16,125,20,-75,-128,-79,-42,26,-114,45,74,-93,-54,-18,-17,103,0,66,4,-90,-122}, 114), com.pp.gossiphub.Guard.d(new byte[]{-120,-113,96,73,107,6,-32,-53,-94,-120,118,65,99,7,-7,-48,-42,-84,-104,120,27,53,11,-72,-39,-71,-127,52,82,49,5,-7,-39,-85,-61}, 207)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{63,13,-11,-49,-93,-115,102,70,30,7,30,-13,-40}, 73), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-36,-84,-102,110,64,44,1,-25,-3,-90,-127,-110,123,98,40,18,-18,-43,-67}, 170), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{65,51,7,-3,-43,-69,-108,116,112,41,12,-31,-50,-107,-103,99,64}, 55), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-127,99}, 77), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,101,66,25,17,-19,-41,-82,-124}, 202), selectedGameTitle);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{123,90,55,28,-57,-57,-67,-110}, 28), usePkg);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{28,53,21,-19,-104,-79,-103,96,90,55,83}, 60));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{27,16,-12,-37,-83,-111,121,81,117,57,-10,-36,-92,-48,92,90,44,30,-1,-49,-83,-55}, 93)));
        }
    }
}
