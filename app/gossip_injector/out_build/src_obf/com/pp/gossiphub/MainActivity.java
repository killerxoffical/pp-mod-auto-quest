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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-96,-104,-18,-87,105,72,106,91,-72,-107,-16}, 144));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, com.pp.gossiphub.Guard.d(new byte[]{-96,-104,-18,-87,105,72,106,91,-72,-107,-16}, 144));
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && com.pp.gossiphub.Guard.d(new byte[]{115,19,53,-73,-21,-105,-72,66}, 61).equalsIgnoreCase(accessMode.trim())) ? com.pp.gossiphub.Guard.d(new byte[]{-12,-106,-74,58,100,26,59,-57}, 186) : com.pp.gossiphub.Guard.d(new byte[]{-46,-48,-15,-119}, 128);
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
    private String selectedGameId = com.pp.gossiphub.Guard.d(new byte[]{19,-4,-63,-94,-103,127,70,44,30,-23,-59,-69}, 116);
    private String selectedGameTitle = com.pp.gossiphub.Guard.d(new byte[]{52,-3,-62,-93,-122,126,13,4,10,-8,-53,-89,-107}, 115);
    private String selectedGamePkg = com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-62,-85,-97,107,78,45,8,-27,-62,-75,-53,99,76,49,18,-23,-17,-42,-68,-114,121,85,43}, 51);
    private String selectedGameSub = com.pp.gossiphub.Guard.d(new byte[]{22,53,-92,-17,-118,-79,32,-3,-66,-1,92,-38,-39,-83,-111,97,83,117,57,-4,-42,-15,-96,110,64,40,0}, 70);
    private String selectedGameMode = com.pp.gossiphub.Guard.d(new byte[]{112,14,47,43}, 34);
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = com.pp.gossiphub.Guard.d(new byte[]{34,28,97}, 19);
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
        ObjectAnimator shk = ObjectAnimator.ofFloat(v, com.pp.gossiphub.Guard.d(new byte[]{-80,-111,99,79,51,51,31,-23,-43,-76,-108,65}, 196),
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
                    .setTitle(com.pp.gossiphub.Guard.d(new byte[]{-111,-124,99,106,76,52,8,-30,-102,-113,-99,101,95,51,29,-16,-45,-91,-103,96,64}, 194))
                    .setMessage(com.pp.gossiphub.Guard.d(new byte[]{-14,-88,-124,102,79,39,65,-12,-16,-98,-85,-103,105,83,63,1,-73,-41,-91,-124,51,91,63,4,-22,-55,-65,-123,127,83,103,72,-41,-54,-96,-123,112,71,97,4,16,-23,-45,-80,-108,123,93,120,22,-8,-47,-12,-102,124,66,36,14,-30,-63,-20,-97,98,76,104,8,-32,-61,-83,-128,107,64,44,127,46,-51,-100,-105,-78,73,24,22,38,-34,-102}, 167))
                    .setCancelable(false)
                    .setPositiveButton(com.pp.gossiphub.Guard.d(new byte[]{38,-6,-56,-76}, 99), (d, w) -> finish())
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
        spTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{16,15,94,-47,-12,-117}, 64));
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(com.pp.gossiphub.Guard.d(new byte[]{-75,-30}, 149) + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText(com.pp.gossiphub.Guard.d(new byte[]{116,51,28,-11,-113,-116,-126,99,88,62,12,-6,-121,-107,-112,109,87,39}, 51));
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
        pillSec.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF34D399, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-48,49,-104,52,85,-77,-47,-10,-48,110,11,97,11,-84,-105,-88,-63,1,69,98,91,34,-63,-26,-25,-98,58,61,59,92,-87,-40,-15,-29,117,19,94,18,-73,-121,-81,-56,50,76,109,78}, 88), com.pp.gossiphub.Guard.d(new byte[]{99,92,-44,-22,-104,-92,79,110,106,58,-51,-28,-109,-73,65,103}, 82))));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFFE0E7FF, isBn() ? com.pp.gossiphub.Guard.d(new byte[]{28,22,-16,-38,-68,-121,123}, 89) : com.pp.gossiphub.Guard.d(new byte[]{81,118,67,-18,-117,-14,-117,44,43,40,65,-76,-59,-30,-35}, 177)));
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{25,-11}, 124) : com.pp.gossiphub.Guard.d(new byte[]{-27,-56}, 135);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{121,71,38,42,-8,-46,-68,-106}, 24), next).apply();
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
        tvTitle.setText(com.pp.gossiphub.Guard.d(new byte[]{-13,-110,-63,76,87,110}, 163));
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText(com.pp.gossiphub.Guard.d(new byte[]{77,104}, 59));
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
        tvSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-16,-57,116,21,69,17,-74,-88,-82,-53,36,-117,42,79,-99,-57,-32,-43,100,4,67,1,-90,-73,30,-67,-38,30,90,127,93,-9,-112,-7,-108,53,12,-15,16,-87,-122,-83,-54,47,74,110,105,-25,-128,-19,68,99,4,68,0,88,-109,-35,-6,-44,122,31,102,23,-80,-96,-76,-43,44,81,118,102,-18,-117,-28,-117,45,36,40,65,-103,5,-92,-59,20,65,103,94,30,-69,-114,-69,-35,24,88,113,94}, 55), com.pp.gossiphub.Guard.d(new byte[]{-8,-93,-114,102,7,47,11,-92,-52,-80,-63,99,109,91,60,8,-2,-102,-72,-40,121,83,34,84,-14,-47,-78,-97,122,64,57}, 171)));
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
        tvDevLock.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-108,-11,81,112,9,111,13,-86,-108,-86,-49,37,71,96,91,-28,-123,-59,-127,38,39}, 20), com.pp.gossiphub.Guard.d(new byte[]{88,-88,-29,-125,-77,77,96,7}, 105)));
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
        tabSignIn.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,118,3,-92,-74,-96,-7,-7,125,26,115}, 134), com.pp.gossiphub.Guard.d(new byte[]{116,47,2,-22,-125,-117,-113}, 39)));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{94,123,84,-5,-100,-3,-104,48,55,53,82,-69,18,-79,-42,10,78,106,97,-21,-116,-26,-120,33,24,37,66,-106,-62,-25,-34,-97,56,52,60,93,-78,-39,-1,-6,118,19,75}, 190), com.pp.gossiphub.Guard.d(new byte[]{-61,-19,-37,-68,-120,126,26,24,27,-12,-39,-96,-102,103}, 128)));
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
        lblName.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-38,-101,60,19,56,81,-66,-43,-14,-51,114,23,96,-49,-18,-117,-28,-117,44,23,40,65,-88}, 30), com.pp.gossiphub.Guard.d(new byte[]{-19,-95,-108,118,73,37,26,-94,-17,-95,-78,-101}, 169)));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint(com.pp.gossiphub.Guard.d(new byte[]{67,107,3,-83,-126,-128,-116,-102,102}, 38));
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
        lblEm.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-56,-114,43,2,43,77,-114,-56,-31,-31,101,2,113}, 17), com.pp.gossiphub.Guard.d(new byte[]{83,88,53,26,-2,-111,-111,-117,106,95,41,24,-7}, 22)));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint(com.pp.gossiphub.Guard.d(new byte[]{-93,-115,102,79,9,15,-22,-57,-84,-120,45,65,46,13}, 205));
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
        lblPw.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-93,-56,-31,-40,101,2,123,2,-89,-77,-33,-7,-30,124,29,100,25,-66,-121,-74,-46,25,83,116,80}, 203), com.pp.gossiphub.Guard.d(new byte[]{21,5,-16,-47,-74,-113,-115,122}, 69)));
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
        etPass.setHint(com.pp.gossiphub.Guard.d(new byte[]{-80,-15,50,77,78,79,-18,-85,-24,-117,8,5,36,101,-90,-63,-62,-61,98,31,28,63,124,-71}, 82));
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
        lblPw2.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{96,57,20,61,90,-91,-38,-1,-64,119,16,70,20,-76,-83,-79,-42,49,78,107,92,-21,-115,-60,-120,33,7,-27,4,-91,-118,-95,-58,-64,126,27,106,27,-67,-76,-72,-47,12,85,114,76,-14,-105,-12,79,110,11,89,11,-84,-103,-88,-64,7,69,98,75}, 128), com.pp.gossiphub.Guard.d(new byte[]{-120,-123,103,78,46,20,-24,-124,-109,-125,114,83,72,49,15,-8}, 203)));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint(com.pp.gossiphub.Guard.d(new byte[]{-10,-77,-16,-109,16,13,44,109,-82,-55,-54,-53,106,39,100,7,-124,-127,-96,-31,34,125,62,127}, 20));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-3,119,17,88,20,-75,-99,-79,-42,49,78,107,121,-21,-116,-9,-120,33,47,37,66,-85,-62,-26,-19,-97,56,34,-4,27,-68,-99,-72,-48,30,85,114,67,-14,-105,-17,79,110,11,89,11,-84,-103,-88,-64,7,69,98,75,34,-61,-58,-51}, 58), com.pp.gossiphub.Guard.d(new byte[]{-110,-126,106,79,57,9,-85,-21,-86,-117,104,83,43,16,-93,-124,-31,-84,-112,125,86,124,63,-1,-49,-79,-108,115,21,-74,-11,0}, 209))));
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
                btnEmailSubmit.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,31,44,77,-99,-55,-18,-32,102,3,108,-61,-30,-121,-43,-65,-40,45,92,124,123,-7,-98,-1,86,119,50,65}, 111), com.pp.gossiphub.Guard.d(new byte[]{32,-5,-42,-66,-49,71,67,108,-119,12,59}, 115))));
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
                tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-83,-118,-87,-50,56,70,99,113,35,-62,-25,-25,-97,56,19,60,92,-99,-39,-2,-16,118,19,102,-45,-14,-105,-33,-113,40,1,44,77,-120,9,-88,-63,44,69,98,93,-30,-121,-8,-65,-40,14,92,124,101,-7,-98,-23,-106,51,4,51,85,-100,-48,-23,-49,-83,76,109,76,-23,-114,-8,-122,35,12}, 143), com.pp.gossiphub.Guard.d(new byte[]{-35,-64,-82,-117,122,77,103,3,-21,-48,-90,-112,33,65,31,40,28,-16,-46,-66,-39,125,90,55,28,-8,-109,-77,-97,116,15,62,12,-1,-40,-67,-122,122,67,104}, 141))));
                tvAuthErr.setVisibility(View.VISIBLE);
                shakeView(tvAuthErr);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-93,-56,-31,-40,101,2,123,2,-89,-77,-33,-7,-30,124,29,100,25,-66,-121,-74,-46,25,83,116,80,48,-49,-24,-8,108,13,100,9,-82,-115,-90,-61,17,67,101,108,-32,-71,-119,-67,-37,28,-102,57,95,-69,22,-75,-46,22,82,119,101,-17,-119,-64,-116,45,29,41,78,-73,-58,-30,-29,99,4,113,-64,31,-72,-124,-68,-35,62,89,127,112,54,-43,-14,-54,114,23,124,15,-87,-86}, 203), com.pp.gossiphub.Guard.d(new byte[]{15,31,-18,-49,-84,-107,107,92,119,27,-32,-57,-89,-46,115,85,111,15,-7,-116,-89,-113,104,91,51,70,-77,-124,-96,-118,96,82,94,61,9,-7,-55,-87,-41}, 95))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-110,55,26,47,72,-77,-52,-19,-46,105,14,84,6,-94,-69,-93,-60,63,64,25,110,29,-69,-74,-70,-33,57,-105,54,83,-78,-45,-11,-16,112,9,81,13,-85,-96,106,-119,46,9,38,66,-125,-61,-28,-45,96,56,57,61,90,-77,-38,-1,-57}, 114), com.pp.gossiphub.Guard.d(new byte[]{1,17,-4,-35,-70,-125,121,78,58,72,-29,-55,-27,-118,108,86,97,13,30,-22,-34,-76,-43}, 81))));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    shakeView(tvAuthErr);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setAlpha(0.75f);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,58,62,90,-111,-37,-4,-42,120,17,104,21,-78,-90,-78,-41,46,79,104,100,-20,-115,-30,-119,47,42,38,67,-101,3,-94,-57,36,127,25,85,28,-67,-118,-71,-34,40,-106,53,82,-86,-46,-9,-22,111,9,64,12,-83,-79,-87,-49,0,-120,-21,-54}, 129), com.pp.gossiphub.Guard.d(new byte[]{31,9,-1,-40,-84,-98,120,82,116,18,-15,-46,-65,-102,96,89,98,69,-92}, 92))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{78,107,94,-21,-116,-34,-120,33,33,37,66,-85,2,-95,-58,-58,126,27,70,27,-67,-76,-72,-47,13,85,115,116,60,31,126}, 174), com.pp.gossiphub.Guard.d(new byte[]{109,52,27,-11,-45,-73,-97,55,95,59,90,-67,-100}, 62)));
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
                        tvAuthErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{124,41,15,-14,-36,-74,-125,127,86,53,7,-5,-34,-66,-49,104,76,37,7,-17,-51}, 61) : res.error));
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
                com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-93,-82,-94,-57,47,127,24,99,28,-67,-81,-71,-34,41,86,115,125,-13,-108,-7,-112,40,35,45,74,-108,10,-87,-50,53,70,99,115,-29,-124,-58,-128,-39,54,-99,60,93,-113,-39,-2,-57,118,19,106,19,-76,-127,112,-113,40,7,44,77,-70,9,-88,-63,44,69,99,110,-30,-121,-16,-65,-39,22,92,125,91,-7,-98,-23,-106,51,33,51,85,-100,-48,-23,-15,-83,76,109,127,-23,-113,-52,-122,35,5,-29,2,-89,-112,-33,-8,-62,124,29,123,25,-66,-120,-74,-45,58,-109,50,87,-123,-49,-24,-35,108,12,77,-55,-24,-127,-23,-123,35,36,34,71,-107,-1,-103,-42,-100,61,18,57,95,-100,22,-75,-46,4,82,118,119,-17,-120,-29,76,107,12,76,8,-96,-85,-91,-62,44,66,103,94,31,-72,-88,-68,-36,23,89,126,104,-10,-109,-21,-109,52,28,-16,15,-88,-72,-84,-51,58,73,110,67,-26,-126,-61,67,98,7,106,63,88,-93,-36,-3,-54,121,30,123,22,-78,-77,-77,-44,57,80,106,74}, 136),
                com.pp.gossiphub.Guard.d(new byte[]{-106,-112,97,81,33,82,-30,-39,-88,-128,100,66,44,74,-32,-58,-21,-58,119,65,39,7,-28,-51,-97,-65,-35,108,73,53,29,-19,-44,-94,-43,127,86,43,81,-28,-64,-18,-116,111,95,35,31,-23,-45,-93,-59,125,76,55,19,-96,-8,-33,-80,-103,59,86,48,27,-14,-40,-90,-111,61}, 215)));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF64748B, tr(
                com.pp.gossiphub.Guard.d(new byte[]{-48,-23,-60,109,11,70,10,-81,-104,-89,-64,33,68,101,93,-31,-122,-96,-66,-37,35,-101,58,95,-99,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,25,75,108,87,-24,-127,-49,-123,34,11,34,70,-115,-1,-104,-62,92,123,29,126,24,-79,-87,-75,-46,44,-110,49,86,-82,-50,-21,-45,107,12,100,8,-95,-104,-91,-62,4,66,103,88,31,-71,-70,124,-101,60,11,56,81,-125,21,-76,-43,55,81,118,81,-18,-117,-39,-117,44,5,40,64,-127,5,-90,-29,22,-127,32,121,123,-3,-102,-13,-102,62,53,55,80,-70,20,-77,-44,58,80,104,101,-19,-118,-29,-118,46,47,-25,6,-93,-106,-93,-60,22,64,25,89,29,-70,-109,122,-103,62,34,54,83,-92,-45,-12,-61,112,8,73,-51,-20,-115,-26,-119,47,42,38,67,-74,-61,-28,-12,-96,127,24,100,28,-67,-106,-71,-33,16,86,112,80}, 48),
                com.pp.gossiphub.Guard.d(new byte[]{-37,-36,-65,-109,58,88,59,20,-7,-64,-70,-121,50,88,35,79,-3,-39,-66,-126,105,93,36,30,-90,-55,-85,-128,105,68,36,127,10,-14,-100,-22,-38,125,93,33,31,-10,-47,-3,-46,92,69,35,26,-28,-127,-81,-113,127,65,36,3,-91,-56,-84,-123,104,78,31,55,14,-68,-39,-74,-106,123,92,51,17,-70}, 158))));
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
        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,8,57,94,-128,-42,-13,-13,115,20,121,-48,-17,-120,-11,-116,45,1,41,78,-75,28,101}, 124), com.pp.gossiphub.Guard.d(new byte[]{-122,-99,116,92,52,20,-81,-57,-93,-42,43}, 213)) + getAccountEmail()));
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
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{31,62,-83,-32,-125,-70}, 79));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(com.pp.gossiphub.Guard.d(new byte[]{8,17}, 40) + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText(com.pp.gossiphub.Guard.d(new byte[]{126,57,26,-13,-107,-112,-110,97,89,50,0,-17,-33,-88}, 57));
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
        tvTopBadge.setText(iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, com.pp.gossiphub.Guard.d(new byte[]{-32,-118,-92,67,84,119,19,59}, 163)));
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

        tvOverlayPill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{26,23,-11,-40,-84,-98,120,82,116,55,-5,-62,-96,-125,111,84}, 92), com.pp.gossiphub.Guard.d(new byte[]{87,91,55,18,-5,-58,-96,-118,34,5,100}, 20));
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, com.pp.gossiphub.Guard.d(new byte[]{45,-31,-62,-65,-97,42,108,38,0,-17,-53,-95}, 111), com.pp.gossiphub.Guard.d(new byte[]{48,-30,-46,-31,-93,-105,123,94,55}, 100));
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-115,-57,-31,-24,100,5,109,1,-90,-95,-34,-5,-23,123,29,84,24,-79,-87,-75,-46,44,82,119,93,47,-50,-21,-5,107,13,78,8,-95,-120,-91,-62,59}, 202), com.pp.gossiphub.Guard.d(new byte[]{-12,-77,-100,117,15,2,4,-17,-50,-92,-102,109,84}, 179)), com.pp.gossiphub.Guard.d(new byte[]{91,-86,-24,-85,-109,111,83,33}, 107));

        btnPerm = new Button(this);
        btnPerm.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-39,-72,-100,101,17,22,3,-31,-52,-72,-126,100,78,104,35,-17,-42,-76,-113,99,88}, 150));
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(roundBox(0xFFD97706, 12, 0xFFB45309, 1));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{3,-13,-46,-69,-114,105,72,118}, 115) + getPackageName())));
            }
        });

        LinearLayout homeGridRow1 = new LinearLayout(this);
        homeGridRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxRoot = makeActionBoxTile(
                0xFFF0FDFA, 0xFF99F6E4,
                0xFF0F766E, VectorIcons.ICON_SHIELD, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{110,11,124,11,-83,-88,-88,-63,25,-123,36,69,-104,-63,-25,-40,-98,59,41}, 142), com.pp.gossiphub.Guard.d(new byte[]{-104,-122,103,83,102,38,-20,-58,-95,-118}, 202)), 0xFF0F766E,
                tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,97,12,-84,-85,-87,-50,63,70,98,105,-29,-124,-34,64,-97,56,56,60,92,-105,-39,-2,-40,118,19,106,19,-76,-92,-80,-56,3,77,106,83,-22,-114,-49,-121,32,29}, 143), com.pp.gossiphub.Guard.d(new byte[]{109,33,2,-1,-33,-22,-88,107,68,35,22,-9}, 47)), 0xFF0D9488,
                v -> testOrOpenAccess());
        LinearLayout homeBoxLic = makeActionBoxTile(
                0xFFEEF2FF, 0xFFC7D2FE,
                0xFF4F46E5, VectorIcons.ICON_KEY, Color.WHITE,
                tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-89,-44,-11,-52,113,22,72,14,-85,-108,-85,-51,14,72,97,78,-27,-125,-50,-126,39,24}, 215), com.pp.gossiphub.Guard.d(new byte[]{-23,-83,-128,103,79,51,58,13}, 165)), 0xFF3730A3,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-55,-101,61,57,-8,23,-80,-90,116,-109,52,1,48,73,-79,-51,-22,-54,106,15,119,7,-96,-117}, 30), com.pp.gossiphub.Guard.d(new byte[]{-53,-6,-57,-82,-36,61,26,11,29,-13,-45,-80,-103}, 128)), 0xFF4F46E5,
                v -> showLicenseInfoPanel());
        homeGridRow1.addView(homeBoxRoot);
        homeGridRow1.addView(spaceW(10));
        homeGridRow1.addView(homeBoxLic);

        LinearLayout homeGridRow2 = new LinearLayout(this);
        homeGridRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout homeBoxTg = makeActionBoxTile(
                0xFFE0F2FE, 0xFF7DD3FC,
                0xFF0284C7, VectorIcons.ICON_TELEGRAM, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-97,-113,101,77,32,20,-28,-55,-29,-54,65,98,83,63,30,-9,-42,-75,-105,125,78,99,65,-67}, 203), 0xFF0369A1,
                tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,104,-20,-116,-57,-119,46,8,38,67,-70,-61,-28,-64,96,57,16,61,90,-92,-38,-1,-48,-73,86,115,97,-13,-108,-7,-112,40,35,45,74,-108,-54,-17,-42,103,0,80,4,-92,-81,-95,-58,-32}, 175), com.pp.gossiphub.Guard.d(new byte[]{-21,-88,-120,113,69,32,22,-95,-31,-37,-77,-108,114}, 168)), 0xFF0284C7,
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
        etGameSearch.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{-69,-36,14,88,112,113,-11,-110,-3,82,113,22,119,14,-85,-110,-85,-52,57,72,96,107,-27,-126,-39,66,97,6,42,62,91,-84,-37,-3,-8,120,17,126,-37,58,29}, 91), com.pp.gossiphub.Guard.d(new byte[]{28,11,-20,-34,-88,-126,41,79,38,11,-32,-41,-19,-52,47}, 79)));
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
        btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{0,6,-2,-62,-86}, 83));
        btnCatalogStore.setGravity(Gravity.CENTER);
        btnCatalogStore.setTextSize(12.5f);
        btnCatalogStore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCatalogStore.setPadding(0, dp(8), 0, dp(8));
        btnCatalogStore.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnCatalogStore.setOnClickListener(v -> switchCatalogFilter(false));

        btnCatalogLibrary = new TextView(this);
        btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{123,44,84,-33,-37,-77,-126,110,92,52}, 54));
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
        mTitle.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-39,-101,60,17,56,81,-92,-43,-14,-51,114,23,87,15,-88,-123,108,-117,44,62,40,64,-127,-59,-30,-51,-94,65,102,76,-34,-3,-102,-23,-102,63,6,55,80,-110,-44,-11,-54,113,23,72,14,-85,-124,-85,-51,4,72,97,94,37,-60,-27,-38,97,6,0,62,91,-123,-37,-3,-12,120,17,67,-43,-12,-107,-57,-111,54,31,46,74,-115,-53,-20,-63}, 30), com.pp.gossiphub.Guard.d(new byte[]{115,70,48,30,-68,-12,-76,-107,113,89,51,85,-45,-46,-65,-108,99,15,104,77,-64,-62,-87,-116,102,84,35}, 32)));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-9,-112,-3,-108,53,22,49,87,-114,-50,-21,-60,-85,74,111,127,-25,-127,-62,-124,37,12,-19,-64,31,-72,-105,-68,-36,23,89,126,71,-10,-109,-22,-109,52,54,48,73,-74,13,-84,-51,25,-119,40,65,-76,-59,-30,-35,98,7,71,63,88,-91,-36,-4,-3,121,30,127,22,-78,-71,-77,-44,41,-112,47,72,-75,-52,-20,-25,105,14,88,6,-94,-87,-93,-60,46,64,25,96,29,-70,-92,-70,-33,38,87,112,77,52,-45,-12,-63,112,9,113,13,-86,-128,-86,-50,5,71,96,85,-28,-124,-59,-127,38,41,-98,61,90,-114,-38,-1,-56,119,16,113,20,-76,-75,113,-112,41,49,45,75,-122,-54,-17,-57,103,0,123,4,-91,-120,97,-128,-39,11,93,122,75,-6,-98,-39,-105,48,29}, 23), com.pp.gossiphub.Guard.d(new byte[]{8,26,-22,-103,-84,-104,54,71,49,21,-32,-44,-93,-121,46,74,45,6,-17,-38,-28,-57,118,87,45,0,-25,-46,-32,-7,-34,111,89,58,22,-19,-47,-70,-109,53,88,58,17,-12,-34,-68,-117}, 92)));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText(com.pp.gossiphub.Guard.d(new byte[]{-29,-106,-96,78}, 176));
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
        lblSetHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{98,7,69,63,89,-112,-36,-3,-43,121,30,105,22,-77,-98,115,-110,55,8,47,73,-118,-52,-19,-11,105,14,120,6,-93,-90,-93,-60,57}, 130), com.pp.gossiphub.Guard.d(new byte[]{-18,-98,-67,44,120,15,61,-36,-18,-120,-94,87}, 175)));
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
        langHdr.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{36,69,-81,-63,-26,-31,-98,59,11,59,92,-89,24,120,86,-39,-43,-67,-107,100,81,40,11}, 196), com.pp.gossiphub.Guard.d(new byte[]{-34,-48,-66,-120,123,76,43,14,-86,-122,-24,7,-96,-120,-92,-59,60,65,102,104,30,-69,-126}, 146))));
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
        btnLangToggle.setText(isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-37,118,19,106,19,-76,-77,-80,-55,60,77,106,85,42,-53,-50,-11,-90,-32,-86,-124,110,72,51,55}, 57) : com.pp.gossiphub.Guard.d(new byte[]{113,61,21,-3,-39,-68,-122,45,-50,-51,-8,-87,72,97,74,-27,-126,-3,-126,39,34,95,120,79,-4,-99,-28}, 52));
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(roundBox(0xFFF97316, 10, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? com.pp.gossiphub.Guard.d(new byte[]{-39,-75}, 188) : com.pp.gossiphub.Guard.d(new byte[]{92,51}, 62);
            licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{11,-7,-40,-104,-118,100,74,36}, 106), next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill(iconTxt(VectorIcons.ICON_GLOBE, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{-46,-72}, 183).equals(next) ? com.pp.gossiphub.Guard.d(new byte[]{56,-3,-64,-68,-124,110,64,32,67,-10,-50,-32,-102,-112,122,80,50,9,-15}, 107) : com.pp.gossiphub.Guard.d(new byte[]{-120,33,10,37,66,-67,-62,-25,-30,-97,56,15,60,93,-92,25,-72,-47,59,85,114,77,-14,-105,-25,-113,40,19,-20,11,-84,-77,-88,-63,56,69,98,81,-30,-122,-63,127,-98,59,5,59,93,-122,-40,-16,-15,117,18,72,18,-74,-73}, 104)));
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-10,-109,-8,-109,52,15,48,73,-116,-51,-22,-39,106,15,118,-57,-26,-125,-41,67,98,7,71,63,88,-97,-36,-3,-54,121,31,80,22,-77,-88,-77,-44,46,-112,47,72,-94,-52,-20,-19,105,14,82,6,-94,-81,-93,-60,41,64,24,85,-35,-4,-99,-30,-103,62,25,54,82,-117,19,-78,-41,58,79,104,93,-20,-115,-11,-119,46,11,38,67,-76,-61,-27,-20,96,57,26,61,90,-77,26,-71,-34,2,86,115,68,-13,-108,-11,-112,40,41,-19,12,-83,-128,-87,-50,57,70,99,84,-29,-124,-19,-128,-40,25,93,122,83,-6,-100,-4}, 22), com.pp.gossiphub.Guard.d(new byte[]{-64,-59,-72,-124,108,70,109,14,-18,-34,-66,-115,98,72,101,33,-19,-59,-83,-119,-116,118,29,122,91,-40,-40,-74,-112,122,84,116,18,-4,-56,-92,-122,99,72,98}, 147)));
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
        setHdr.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-124,-127,105,79,40,13,-7,-57,-31,0,89,-117,-35,-6,-53,122,31,106,23,-79,-78,116,-109,52,3,48,72,-123,-51,-22,-4,106,14,67,-57,-26,-125,-3,-125,36,31,32,121,121,-3,-102,-6,90,121,30,66,22,-77,-124,-77,-43,16,80,105,70}, 201), com.pp.gossiphub.Guard.d(new byte[]{-63,-63,-93,-125,37,98,47,13,-32,-44,-42,-80,-102,60,119,53,30,-9,-105,-71,-101,52,126,59,31,-7,-62,-89,-105,105}, 137))));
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
            boolean cur = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{64,38,20,-15,-61,-70,-123,83,67,35,13,-19,-8,-92,-112,102,65,46,4}, 51), false);
            boolean next = !cur;
            licPrefs().edit().putBoolean(com.pp.gossiphub.Guard.d(new byte[]{3,-5,-53,-84,-128,127,66,22,0,-18,-62,-96,-69,97,87,35,2,19,-5}, 112), next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? iconTxt(VectorIcons.ICON_EYE, 0xFF38BDF8, tr(com.pp.gossiphub.Guard.d(new byte[]{-97,-97,113,81,115,61,-33,-111,-17,-93,100,66,34,7,-32,-46,-94,-58,-27,-126,-42,-126,39,16,95,121,122,60,-37,-4,-53,120,16,93,21,-78,-92,-78,-42,27,79,104,93,44,-53,-20,-11,104,1,120,5,-93,-68,-94,-57,23,127,24,99,28,-68,-91,121,-104,48,28,-8,20,-76,-103,113,-112,41,2,45,74,-75,-54,-17,-40,-89,70,99,123,-29,-123,-52,-128,-39,49,93,122,69,-6,-97,-14,87,118,19,65,19,-76,-127,-80,-55,60,77,107,108,42,-55,-18,-52,102,3,123,3,-92,-111,-96,-8,-7,-67,92,125,124,-7,-98,-17,-106,51,24,51,85,-106}, 215), com.pp.gossiphub.Guard.d(new byte[]{-55,-55,-37,-69,-35,83,117,123,89,-52,-42,-90,-43,124,90,54,21,-11,-63,-18,-113,121,73,40,5,-19,-121,-89,-105,97,66,98,85,-83,-86,-58,-3,-120,116,26,43,29,-28,-62,-70,-122,118}, 129)))
                    : iconTxt(VectorIcons.ICON_EYE, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{94,92,48,22,-78,-2,-106,-87,46,-49,-52,-55,-86,-28,-95,-119,111,72,45,25,-25,-127,32,121,107,-3,-102,-21,-102,63,10,55,81,-110,20,-77,-44,58,80,104,99,-19,-118,-7,-118,46,35,39,64,-102,-60,-27,-35,97,6,61,-2,29,-70,-119,-70,-34,19,87,112,98,-12,-108,-39,81,112,9,104,13,-85,-84,-86,-49,30,71,96,91,-28,-123,-18,-127,39,24}, 22), com.pp.gossiphub.Guard.d(new byte[]{40,22,-6,-40,-4,-76,92,127,120,-107,22,23,-12,-75,126,94,49,27,-25,-61,-85,-53,104,92,42,5,-22,-64,-28,-112,118,64,57,44,94,-21,-43,-88,-109,123,84,50}, 96))));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-117,-83,34,-63,-26,-6,-98,59,2,59,92,-116,-40,-15,-60,117,19,84,-46,-15,-106,-27,-114,42,33,43,76,-90,-56,-31,-40,101,2,107,2,-90,-89,-33,-8,-49,124,28,93,-39,85,94,56,28,-7,-38,-88,-108,48,-49,-24,-9,108,13,116,9,-82,-115,-90,-61,54,67,101,102,32,-1,-104,-17,-100,60,49,57,94,-128,-42,-14,-1,-77,82,119,72,-17,-119,-64,-116,45,63,41,79,-118,-58,-29,-44,99,4,126,0,89,-74,29,-68,-35,63,89,127,112,-10,-109,-63,-109,53,54,-16,15,-88,-97,-84,-52,11,73,110,114,-26,-125,-5,-125,37,62,32,120,121,61,-36,-3,-43,121,30,105,22,-77,-104,-77,-43,22,-112,45,110,-103,12,-85,-52,59,72,96,109,-27,-126,-44,-126,38,43,95,120,77,60,-37,-4,-27,120,17,104,21,-77,-84,-78,-41,7,79,104,83,-20,-116,-43,73,104,1,108,5,-94,-109,-94,-57,42,127,24,109,-36,-5,-99,-13,85,119,17,126,-44,-13,-108,-3,-112,41,16,45,74,-69,10,-87,-50,24,70,98,105,-29,-124,-18,-128,-39,32,93,122,81,58,-39,-2,-30,118,19,100,19,-76,-125,-80,-56,9,-115,44,77,-96,-55,-17,-22,102,3,107,3,-92,-97,-96,-7,-42,125,27,92,26,-65,-118,119,-106,51,50,51,84,-67,-48,-23,-48,109,10,123,-54,-23,-114,-47,-122,34,37,35,68,-77,-64,-104,-39,93,124,29,117,25,-66,-119,-74,-45,56,83,117,118,49}, 196),
                com.pp.gossiphub.Guard.d(new byte[]{46,-16,-46,-72,-43,91,125,126,81,-35,-58,-96,-124,97,66,48,12,-88,-60,-87,-120,116,79,39,21,-27,-13,-57,-3,-108,114,94,60,11,-73,-62,-67,-111,51,80,36,18,-19,-62,-88,-52,98,73,38,6,-89,68,69,112,35,83,52,9,28,-11,-47,-91,-37,110,88,40,87,-30,-35,-75,-121,50,66,32,0,-6,-115,-8,-58,63,9,60,14,-21,-64,-73,-61,118,78,96,45,27,-14,-52,-66,-108,57,76,63,19,-75,-60,-78,-100,116,92,110}, 121)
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
        stHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-64,-98,58,61,59,92,-85,-40,-15,-50,-75,84,117,97,49,-48,-23,-42,109,10,117,10,-81,-126,-89,-63,14,68,101,82,-31,-121,-78,-66,-37,3}, 33), com.pp.gossiphub.Guard.d(new byte[]{72,116,21,53,-53,-105,-16,-43,71,102,2,33,-33,-3,-102}, 28)));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-1,121,31,90,22,-77,-101,-77,-44,47,80,105,79,-19,-118,-27,-118,47,23,39,64,-83,4,-93,-60,20,64,25,118,29,-69,-74,-70,-33,7,87,112,75,-12,-107,-57,-111,55,34,46,75,-109,11,98,61,-19,-53,-93,-126,118,66,47,72}, 60), com.pp.gossiphub.Guard.d(new byte[]{19,0,-32,-39,-83,-120,126,9,9,3,-21,-52,-86,-61,42,117,37,51,27,-6,-50,-70,-105,48}, 80))));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 12, 0, 0));
        attachPressAnim(btnSetTg);
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF0F172A, tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,64,-15,-106,-15,-114,43,43,43,76,-79,-56,-32,-31,101,2,107,2,-90,-83,-33,-8,-59,-68,91,124,106,56,-41,-16,-30,116,20,85,17,-74,-127,110,-115,42,7,42,79,-73,-57,-32,-35,100,4,79,1,-90,-69,-34,-5,-62,123,28,105,24,-79,-119,-75,-46,55,-110,49,86,-87,-50,-22,-21,107,12,95,8,-96,-89,-91,-62,43}, 180), com.pp.gossiphub.Guard.d(new byte[]{84,74,60,22,-73,-6,-68,-105,118,92,34,21,-81,-22,-88,-104,106,67,37,27,-89,-128,-27,-93,98,79,36,19}, 27))));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(roundBox(0xFFF8FAFC, 12, 0xFFCBD5E1, 1));
        attachPressAnim(btnSetLic);
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(iconTxt(VectorIcons.ICON_REFRESH, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-68,-35,31,89,126,95,-10,-109,-26,-109,52,15,48,73,-119,-51,-22,-61,-86,73,110,114,-26,-126,-55,-125,36,14,32,121,64,-3,-102,-60,-102,63,6,55,80,-89,-44,-11,-27,-79,80,105,125,45,-52,-19,-20,105,14,109,6,-93,-123,-93,-59,6,64,25,65,-35,-4,-99,-30,-103,62,8,54,83,-115,-45,-11,-4,112,9,91}, 92), com.pp.gossiphub.Guard.d(new byte[]{104,35,23,-5,-105,-103,-101,120,90,60,20,-80,-20,-81,-103,109,71,37,14,-88,-127,-26,-80,116,71,35,21,-27,-20}, 59))));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(roundBox(0xFFEEF2FF, 12, 0xFFC7D2FE, 1));
        attachPressAnim(btnSetSync);
        btnSetSync.setOnClickListener(v -> syncOnlineCatalogWithUi());

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(iconTxt(VectorIcons.ICON_CLOSE, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{84,117,89,-15,-105,-62,-114,43,30,43,77,-126,-56,-31,-7,101,2,124,2,-89,-94,31,-66,-37,54,91,125,116,-8,-111,-7,-107,50,13,50,87,-72,-49,-23,-22,108,13,120,-55,-24,-127,-22,-123,34,11,34,70,-115,-1,-104,-6,92,123,28,76,24,-79,-122,-75,-45,18,82,119,88}, 180), com.pp.gossiphub.Guard.d(new byte[]{55,-1,-35,-94,-107,47,111,46,24,-30,-36,-84,-56,65,74,42,5,-9,-53,-81,-121,-33,78,92,50,30,-10}, 116))));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        attachPressAnim(btnSetCloseOv);
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-89,-53,-19,-28,104,1,116,5,-93,-88,-94,-57,31,127,24,98,28,-67,-72,121,-104,49,28,53,83,-98,-46,-9,-33,111,8,115,12,-83,-126,-87,-49,0,70,99,86,35,-62,-25,-52,-97,56,21,60,92,-105,-39,-2,-48,-74,85,114,74,-14,-106,-49,-113,41,42,44,77,-111,-55,-17,-32}, 206), com.pp.gossiphub.Guard.d(new byte[]{95,84,56,23,-31,-35,-67,-107,49,64,46,0,-24,-64,-21,-119,101,71,52,3,-31}, 25)));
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
        sgHdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,2,57,95,-112,-42,-13,-21,115,20,87,16,-87,-124,109,-116,45,61,41,78,-71,-58,-29,-29,99,4,96,-64,31,-72,-82,124,-101,60,44,56,81,-72,-43,-14,-52,114,23,89,15,-88,-123,-84,-51,53,73,110,120,-26,-125,-5}, 124), com.pp.gossiphub.Guard.d(new byte[]{-9,-122,-74,84,112,31,25,40,-43,-1,-97,-86,56,17,118,54,-37,-2,-97,-92,94,102,26,52}, 164)));
        sgHdr.setTextColor(0xFF64748B);
        sgHdr.setTextSize(10f);
        sgHdr.setTypeface(Typeface.DEFAULT_BOLD);
        sgHdr.setLetterSpacing(0.06f);
        setGuidesCard.addView(sgHdr);
        setGuidesCard.addView(space(8));

        Button btnVpSetup = makeGradBtn(iconTxt(VectorIcons.ICON_ROCKET, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-107,-78,105,79,81,59,58,-3,-36,-69,-39,-8,-111,-18,-107,51,52,50,87,-113,-49,-24,-21,108,13,96,-55,-24,-127,-47,-123,34,29,34,71,-121,-1,-104,-4}, 195), com.pp.gossiphub.Guard.d(new byte[]{99,4,27,-3,-33,-75,-88,111,74,45,75,-39,-52,-68,-110,118,5,3,22,-21,-59,-91}, 53))),
                0xFF4F46E5, 0xFF6366F1, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-23,-44,-53,-82,-114,38,20,117,13,-74,-38,-77,-38,100,67,38,4,-14,-54,-95,-117,111,4,123,88}, 129)));
        Button btnVpDevice = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-59,103,0,123,4,-91,-110,-95,-57,-14,126,27,70,27,-67,-72,-72,-48,9,85,114,77,-14,-105,-30,79,110,11,109,11,-84,-106,-88,-63,43,69,98,93,-30,-121,-57,-65,-40,37,-100,-13,-84,73,80,56,24,-16,-13,-78,-107,112,25}, 42), com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-104,125,93,38,10,-91,-32,-90,-108,104,67,90,126,85,-54,-21,-78,-106,118,82,17,20,-13,-46,-5}, 172))),
                0xFF059669, 0xFF0D9488, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-38,-67,-97,49,5,102,28,-87,-53,-96,-53,96,13,117,84,72,-89,-120,-17,-55,41,8,97,88,-92,-127}, 112)));
        Button btnCommunity = makeGradBtn(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,68,0,89,-75,-35,-6,-60,122,31,96,23,-80,-118,-76,-44,13,81,118,81,-18,-117,-2,75,106,15,93,7,-96,-117,-92,-59,61,65,102,86,30,-69,-108,-69,-36,38,88,113,105,-11,-110,-20,82,-71,-28,-86,-126,104,75,57,11,-28,-127}, 131), com.pp.gossiphub.Guard.d(new byte[]{34,-24,-49,-85,-60,64,77,44,13,10,-16,-44,-88,-126,58,17,12,18,-6,-48,-77,-127,115,92,121}, 104))),
                0xFF0284C7, 0xFF2563EB, v -> openExternalUrl(com.pp.gossiphub.Guard.d(new byte[]{-30,-35,-68,-105,117,31,107,76,-10,-113,-83,-70,-47,122,83,52,29,-11,-35,-89,-102,116,77,35,29,-8,-34,-69,-122,108,79,32}, 138)));
        btnCommunity.setText(iconTxt(VectorIcons.ICON_GLOBE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,67,5,-94,-120,-94,-57,63,127,24,101,28,-67,-123,-71,-33,8,86,115,74,-13,-108,-29,80,111,8,88,12,-83,-124,-87,-50,56,70,99,109,-29,-124,-23,-128,-39,33,93,122,100,-6,-97,-25,87,118,19,67,19,-75,-68,-80,-55,62,77,107,106,-22,-113,-30}, 136), com.pp.gossiphub.Guard.d(new byte[]{-39,-35,-72,-98,47,97,43,10,-30,-55,-96,-119,107,6,6,11,-18,-49,-76,-114,-106,106,68}, 147))));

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
        srTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{92,125,86,-7,-97,-38,-106,51,27,51,84,-81,-48,-23,-58,-83,76,109,65,-23,-114,-8,-122,35,49,35,69,-116,-64,-103,-26,93,124,29,73,-39,-8,-111,-9,-107,50,12,50,87,-67,-49,-24,-45,108,13,77,9,-82,-97,102,-123,34,19,34,71,-65,-1,-104,-27,-100,60,61,57,94,-120}, 188), com.pp.gossiphub.Guard.d(new byte[]{56,-8,-42,-9,-80,124,76,115,84,-79,-12,-86,-104,100,79,46,74,-37,-51,-76,-125,113,4,107,48,-18,-49,-53,-2,-46,60,117,53,23,-75,-27,-71,-102,96,26}, 122))));
        srTitle.setTextColor(0xFF991B1B);
        srTitle.setTextSize(13f);
        srTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView srSub = new TextView(this);
        srSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{34,71,-78,-1,-104,-29,-100,61,61,57,94,-81,-42,-14,-13,115,20,121,16,-88,-93,-83,-54,51,74,111,79,-25,-128,-5,-124,37,18,33,71,127,-2,-101,-6,-101,61,62,56,81,-90,21,-76,-43,14,81,118,71,-18,-118,-63,-117,44,6,-24,-96,105,86,55,10,-14,-127,-120,-66,-116,127,83,41,90,121,30,123,22,-78,-71,-77,-44,62,80,105,80,-19,-118,-29,74,105,14,108,6,-93,-101,-93,-60,20,64,24,83,29,-70,-125,122,-103,62,36,-10,21,-78,-110,-78,-41,47,79,104,64,-20,-115,-12,-119,46,32,38,67,-68,3,-94,-57,48,127,24,98,28,-67,-126,-71,-33,16,86,115,107,51,-46,-9,-17,111,9,76,12,-83,-104,105,64,-43,-55,-86,-112,35,13,97,46,16,-16,-112,-114,-108,117,77,113,77}, 194),
                com.pp.gossiphub.Guard.d(new byte[]{0,26,-1,-35,-78,-101,106,74,109,10,-28,-40,-23,-119,100,82,44,18,-26,-126,-83,-119,-100,123,83,47,30,-70,-47,-73,-101,114,80,38,0,-78,83,80,123,46,95,41,24,-17,-35,-24,-96,105,86,55,10,-14,-127,-120,-66,-116,127,83,41,90,-3,-39,-93,-105,57,20,18,22,-79,-7,-117,-50,43,12,47,15,-1,-63,-92,-125,37,77,39,7,-17,-44,-42,-86,-124,60,84,52,89,-54,-40,-71,-127,52,92,32,81,-34,-64,-96,-64,94,68,37,29,-78}, 85)));
        srSub.setTextColor(0xFF7F1D1D);
        srSub.setTextSize(11f);
        srSub.setPadding(0, dp(4), 0, dp(10));
        Button btnSetReset = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-71,-44,-12,-1,113,22,96,14,-85,-110,-85,-52,33,-120,39,64,-82,-60,-27,-35,97,6,42,62,90,-111,-37,-4,-63,-72,-104,-10,21,-78,-110,-78,-41,47,79,104,64,-20,-115,-12,-119,46,32,38,67,-68,3,-94,-57,48,127,24,98,28,-67,-126,-71,-33,16,86,115,107,51,-46,-9,-26,111,9,76,12,-83,-104,-87,-49,6,70,99,76}, 215), com.pp.gossiphub.Guard.d(new byte[]{-121,-105,99,75,100,39,-25,-41,-87,-68,-101,61,110,62,9,-4,-52,-9,-94,122,91,63}, 200))),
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
                ? (com.pp.gossiphub.Guard.d(new byte[]{-16,-76,-126,103,67,108,38,-27,-51,-83,-35,38,112,42,15,-21,-52,-87,-85,-101,121,28,26,25,-6,-35,-92,-123,53,28,18,30,-3,-112,-120,-113,96,73,56,74,-36,-58,-85,-119,102,79,38,6,-95,66,63,124,-35,82,84,122,53,-9,-48,-65,-101,61,57,19,1,-32,-107,-18,-67,92,11,6,33,-40,-121,-121,-127,105,74,44,65,-10}, 177) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-124,-29,0,-127,-126,31,126,63,-23,-46,-74,-99,56}, 164) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{-40,-75,117,89,39,14,-23,-117,-125,-83,50,7}, 210) + Guard.getDeviceId(this))
                : (tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,19,85,115,126,-14,-105,-1,-113,40,19,44,77,-97,-55,-18,-39,102,3,77,3,-92,-119,-96,-8,-13,125,26,68,-64,57}, 88), com.pp.gossiphub.Guard.d(new byte[]{103,38,7,-20,-41,-81,-108,-59,62}, 38)) + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-22,-54,106,15,119,7,-96,-120,-92,-59,60,65,102,88,30,-69,-124,123,-102,63,10,55,80,-128,14,115,-110,55,8,47,72,-104,-52,-20,-25,105,14,119,6,-93,-101,-93,-59,30,-128,-105,62,90,-69,27,-70,-33,57,87,112,74,-12,-107,-1,-111,54,17,46,75,-117,-53,-20,-47,-95,-83}, 45), com.pp.gossiphub.Guard.d(new byte[]{-60,-6,-56,-76,-97,126,26,21,23,-12,-35,-17,-44,82,81,37,25,-7,-53,-19,-60,58,10,13,13,-15,-49,-90,-127,35,109,47,12,6,-73,-73}, 128)) +
                com.pp.gossiphub.Guard.d(new byte[]{41,-9,-42,-1,-60,83,114,97,44,55,-50,-99,-86}, 104) + getAppVersionName() + com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-29,-96,-99,126,93,-34,-50,-77,-107,124,23}, 195) + getAppVersionCode() + com.pp.gossiphub.Guard.d(new byte[]{44,1,1,-11,-53,-94,-123,-33,87,121,102,91}, 38) + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(iconTxt(VectorIcons.ICON_LOGOUT, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,70,2,-90,-83,-33,-8,-46,124,29,100,25,-66,-94,-74,-45,42,83,116,120,-16,-119,-26,-115,43,38,42,79,-105,7,-90,-61,54,67,100,118,-32,-71,-72,-67,-38,18,90,127,103,55,-42,-13,-31,115,20,97,16,-88,-81,-83,-54,35}, 133), com.pp.gossiphub.Guard.d(new byte[]{-24,-84,-123,110,85,75,126,60,-1,-40,-75,-116,118,67}, 164))));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(roundBox(0xFFFEF2F2, 12, 0xFFFECACA, 1));
            attachPressAnim(btnAccLogout);
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,124,13,-86,-68,-86,-49,14,71,96,108,-28,-123,-35,65,96,57,6,61,90,-75,-38,-2,-11,119,16,127,20,-75,-102,-79,-41,2,78,107,68,43,-54,-17,-47,103,1,90,4,-92,-91,-95,-58,-28,126,26,91}, 144), com.pp.gossiphub.Guard.d(new byte[]{-6,-95,-128,104,64,32,67,-19,-44,-76,-1,-99,113,89,58,20,-11,-63,-7}, 169))));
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
        tvDetModePill.setText(com.pp.gossiphub.Guard.d(new byte[]{-123,-71,90,96}, 215));
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(roundBox(0xFFFEF3C7, 6, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText(com.pp.gossiphub.Guard.d(new byte[]{-31,-125,-88,65,108,12}, 173));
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
        tvFeatHdr.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-52,102,3,123,3,-92,-69,-96,-7,-64,125,26,107,26,-65,-128,-73,-48,59,84,116,112,-15,-106,-10}, 41), com.pp.gossiphub.Guard.d(new byte[]{-44,-46,-72,-106,108,92,50,18,-75,-14,-74,-109,101,69,61,11,-2}, 157))));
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
                com.pp.gossiphub.Guard.d(new byte[]{-33,-33,-85,-101,124,7,11,0,-22,-42}, 140), 0xFF065F46,
                tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,120,18,-74,-67,-81,-56,63,76,108,97,-23,-114,-40,-122,35,27,35,68,-125,0,-33,-8,-45,124,28,93,25,-66,-97,-74,-46,21}, 149), com.pp.gossiphub.Guard.d(new byte[]{-124,-115,111,126,74,125,49,-2,-44,-84}, 194)), 0xFF047857,
                v -> {
                    if (OverlayService.isRunning) {
                        stopService(new Intent(this, OverlayService.class));
                        OverlayService.isRunning = false;
                        refreshMenuToggleTiles();
                        showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-57,107,13,68,8,-95,-108,-91,-61,8,66,103,127,31,-72,-126,-68,-35,24,-103,56,81,-72,-43,-13,-12,114,23,120,15,-87,-84,108,-117,44,5,40,65,-82,-59,-29,-18,98,7,103,-1,30,-69,-123,-69,-35,6,88,112,113,-11,-110,-56,-110,54,55}, 46), com.pp.gossiphub.Guard.d(new byte[]{122,55,21,-8,-52,-66,-104,114,20,30,23,-1,-59,-17,-95,75,106}, 60))));
                    } else {
                        startPanel(false);
                    }
                });

        detailAutoBox = makeActionBoxTile(
                0xFFEEF2FF, 0xFFA5B4FC,
                0xFF4F46E5, VectorIcons.ICON_ROCKET, Color.WHITE,
                com.pp.gossiphub.Guard.d(new byte[]{-124,-111,119,77,97,47,49}, 197), 0xFF3730A3,
                com.pp.gossiphub.Guard.d(new byte[]{-29,-94,-113,100,0,20,126,48,-7,-43,-81}, 164), 0xFF4F46E5,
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
        tvLockHdr.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFF92400E, tr(com.pp.gossiphub.Guard.d(new byte[]{97,6,21,62,90,-111,-37,-4,-55,120,17,105,21,-78,-98,-78,-41,47,79,104,100,44,-53,-20,-57,104,0,77,5,-94,-126,98,-125,0,11,-98,61,90,-108,-38,-1,-1,-73,86,115,99,-13,-107,-42,-112,41,0,45,74,-108,-54,-17,-41,-89,70,99,113,-29,-123,-58,-128,-39,54,93,122,69,53,-39,-2,-15,118,19,124,19,-76,-125,-80,-55,27,-115,44,77,-97,-55,-18,-41,102,3,122,-61,-30,-121,-24,-65,-39,26,92,125,125}, 129), com.pp.gossiphub.Guard.d(new byte[]{-64,-35,-85,-101,101,78,61,73,-59,-56,-94,-128,36,-63,-62,-11,-96,-40,-33,-80,-103,59,116,54,12,-73,-26,-96,-122,112,90,48,3,-22,-54}, 144))));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{43,76,-113,-56,-31,-52,101,2,107,2,-89,-97,31,-66,-37,52,91,124,70,-8,-111,-52,-107,51,52,-14,17,-74,-105,-82,-53,32,-117,42,79,-93,-57,-32,-38,100,5,88,1,-90,-95,-34,-5,-52,-69,90,127,107,55,-42,-13,-29,115,20,111,16,-87,-87,-83,-54,42,-118,41,78,-95,-58,-30,-29,99,4,87,0,89,-70,-35,-5,-4,-70,89,126,93,-10,-109,-22,-109,52,1,48,73,-94,-51,-21,-20,106,15,96,7,-93,-127,100,-125,36,54,32,120,121,-3,-102,-11,-102,63,39,55,80,-86,20,-77,-44,33,80,105,80,-19,-118,-29,74,105,14,82,6,-93,-108,-93,-60,37,64,24,89,-35,-4,-99,-29,-103,62,5,54,82,-109,19,-78,-41,34,79,104,83,-20,-115,-51,-119,46,31,38,66,-125,-61,-28,-55,96,56,51,61,90,-93,26,-71,-34,2,86,115,75,-13,-108,-7,-112,40,41,-19,12,-83,-65,-87,-49,7,-122,37,66,-122,-62,-26,-19,-97,56,18,60,93,-92,-39,-2,-30,118,18,89,19,-76,-82,-80,-55,49,77,106,70,-22,-114,-49,-121,32,58,-28,3,-92,-76,-96,-7,-50,125,27,90,26,-65,-112,109}, 203),
                com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-94,-128,106,77,57,76,-22,-58,-91,-56,97,67,36,16,-10,-48,-92,-109,-33,56,29,59,14,-13,-35,-67,-41,116,80,56,28,-27,-97,-16,-83,123,84,108,10,-86,-39,-92,-122,104,5,43,17,-94,-64,-93,-85,-105,107,93,47,31,-71,-63,-72,-125,103,20,63,27,-14,-43,-95,-99,104,12,32,15,-16,-120,-77,-119,37,81,45,14,-18,-61,-44,-2,-79,125,78,52,26,-16,-105,-16,-43,70,70,60,81,-14,-38,-70,-103,99,69,57,83}, 147)));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        Button btnDetAutoBuy = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-50,-21,-29,107,12,95,8,-95,-114,-91,-62,60,-126,33,70,106,-2,-101,-29,-101,60,17,56,80,-105,-43,-14,-37,-78,-103,-78,-92,111,94,36,75,-91,-119,-122,-122,97,68,32,67,-83,-127,-110,-80,-99,118,89,47,83}, 46), com.pp.gossiphub.Guard.d(new byte[]{96,52,25,95,-48,-46,-85,-37,-8,-71,-6,87,-33,-37,-89,-121,115,95,36,79,-49,-40,-72,-124,42,98,45,30}, 34))),
                0xFF059669, 0xFF0D9488, v -> {
                    GameEntry ge = findGameById(selectedGameId);
                    if (ge != null) showAutoBuyDialog(ge);
                });
        btnDetBuyTg = new Button(this);
        btnDetBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-36,-104,48,59,53,82,-68,-46,-9,-50,111,8,108,12,-83,-124,-87,-50,56,70,99,76,35,-62,-25,-11,-97,56,21,60,92,-105,-39,-2,-24,118,19,106,19,-76,-92,-80,-56,3,77,106,116,42,1,8,37,-22,-60,-89,-120,111,78,46,58,7,-88,-120,-14}, 27), com.pp.gossiphub.Guard.d(new byte[]{-48,-35,-65,-124,110,77,57,76,-54,-50,-92,-127,105,6,109,36,-63,-50,-96,-125,-108,115,82,50,30,-29,-116,-20,-34}, 147))));
        btnDetBuyTg.setTextColor(0xFF0369A1);
        btnDetBuyTg.setTextSize(12f);
        btnDetBuyTg.setAllCaps(false);
        btnDetBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnDetBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnDetBuyTg.setBackground(cardBg(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnDetBuyTg.setOnClickListener(v -> openAdminTelegram());
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{86,115,68,-13,-108,-18,-112,41,15,45,74,-76,-54,-17,-58,-89,70,99,113,-29,-123,-54,-128,-39,63,-99,-13,-37,-6,-97,-22,-105,48,11,52,85,-107,-47,-10,-41,110,10,75,11,-84,-127,-88,-64,11,69,98,91,34,-63,-26,-7,-98,59,3,59,92,-79}, 182), com.pp.gossiphub.Guard.d(new byte[]{72,92,60,18,-13,-40,-12,-65,123,82,53,1,-3,-56,-20,-96,111,80}, 26))));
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
        tvBfTitle.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B, tr(com.pp.gossiphub.Guard.d(new byte[]{74,-49,-61,-81,-120,124,78,40,2,-92,-12,-93,-109,110,118,80,58,91,-69,-107,-7,24,-79,-102,-75,-45,30,82,119,95,-17,-120,-13,-116,45,2,-23,8,-95,-115,-91,-62,60,66,103,117,31,-71,-80,-68,-35,34,-103,56,81,-119,-43,-13,-14,114,23,98,-49,38,127,35,4,-2,-128}, 109), com.pp.gossiphub.Guard.d(new byte[]{122,50,2,-71,-97,-108,-98,112,85,39,27,-1,-41,-17,-71,108,94,37,3,-25,-49,-32,-58,42,4,2,1,-30,-49,-54,-80,-119,60,121,59,23,-72,-97,-124,-102,123,71,123}, 60))));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{101,2,98,2,-90,-89,-33,-8,-30,124,29,100,-39,-8,-111,-61,-107,51,62,50,87,-94,-49,-24,-46,108,12,85,9,-82,-103,-90,-61,52,-116,34,71,-122,-1,-104,-11,-100,61,61,57,94,-65,-42,-13,-52,115,21,92,16,-87,-79,-83,-54,57,-118,41,78,-110,-58,-29,-44,99,5,70,0,89,-115,29,-68,-35,54,89,127,122,-10,-109,-5,-109,52,15,48,73,-90,13,-84,-51,44,73,111,96,-26,-125,-46,-125,36,31,32,121,76,-3,-101,-36,90,-55,-44,-74,-113,53,115,50,31,-12,-61,-17,14,-85,-108,-85,-52,55,72,97,97,-27,-126,-21,79,97,6,57,62,91,-107,-37,-4,-26,-72,87,112,102,52,-45,-12,-48,112,9,113,13,-86,-122,-86,-49,54,71,96,98,-28,-123,-6,78,96,57,59,61,91,-106,-38,-1,-41,119,16,107,20,-75,-109,113,-112,41,40,45,74,-116,-54,-17,-55,103,0,122,-60,-29,-124,-15,-128,-39,33,93,122,67,-6,-98,-33,-105,48,42,-12,19,-76,-92,-80,-55,62,77,107,106,-22,-113,-32,93}, 133),
                com.pp.gossiphub.Guard.d(new byte[]{-48,-34,-9,-108,116,90,115,2,-12,-62,-68,-121,126,88,56,74,-24,-50,-77,-125,119,4,0,14,-28,-63,-51,-2,-71,125,79,59,86,-54,-46,-65,-101,103,71,51,29,-4,-125,-18,-97,105,88,47,29,-88,-9,-86,-124,125,3,5,0,-19,-6,-51,-3,-99,110,78,54,85,-5,-39,-78,-99,125,18,122,80,-50,-54,-19,-91,79,10,98,72,-61,-61,-77,-115,96,71,97,41,59,-66,-43,-71,-119,127,3}, 153)));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(iconTxt(VectorIcons.ICON_SHIELD, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,13,37,66,-68,-62,-25,-11,-97,57,48,60,93,-94,25,-72,-47,58,85,115,126,-14,-105,-1,-113,40,19,44,77,-94,9,103,71,102,3,108,3,-92,-123,-96,-8,-1,125,26,115,-38,-7,-98,-10,-106,51,11,51,84,-68,-48,-23,-48,109,10,76,10,-81,-112,103,-122,35,34,35,68,-122,-64,-103,-1,-99,58,4}, 104), com.pp.gossiphub.Guard.d(new byte[]{40,-28,-44,-21,-88,104,70,103,73,-91,-30,-79,-121,114,72,31,26,24,-22,-46,-71,-100,56,126,18}, 110))),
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
        tvSbTitle.setText(iconTxt(VectorIcons.ICON_SAVE, 0xFF166534, tr(com.pp.gossiphub.Guard.d(new byte[]{81,118,87,-18,-118,-63,-117,44,7,40,65,-72,-59,-30,-45,98,6,77,63,88,-126,28,-69,-36,33,88,112,113,-11,-110,-2,82,113,22,99,14,-86,-95,-85,-52,38,72,97,88,-27,-126,-42,-126,39,38,95,120,87,60,-37,-4,-22,-72,87,112,69,-12,-107,-19,-111,54,23,46,74,-127,-53,-20,-10,104,0,77,5,-94,-109,98,73,-46,-16,-47,-87,-43}, 177), com.pp.gossiphub.Guard.d(new byte[]{107,58,23,-25,-64,-13,-95,112,70,42,78,-49,-51,-88,-127,124,88,103,64,-91,-10,-90,-111,117,79,77,59,93,-76,-23,-75,-106,108,30}, 56))));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-88,-63,19,69,99,124,-30,-122,-57,-65,-40,53,-109,59,92,-85,-40,-16,-15,117,18,126,18,-74,-73,-81,-56,63,-116,43,76,-91,-56,-31,-40,101,2,68,2,-89,-118,-33,-8,-61,124,29,98,-39,-8,-111,-61,-107,50,3,50,87,-82,-49,-24,-35,-84,75,108,111,-24,-127,-47,-123,35,36,-30,1,-90,-89,-34,-6,-5,123,28,116,-40,-9,-112,-12,-108,52,53,49,86,-112,-50,-21,-46,-85,74,111,68,-25,-127,-56,-124,37,13,33,70,65,-2,-101,-55,-101,60,63,56,81,-68,21,-76,-43,34,81,118,81,-18,-117,-38,-117,45,40,40,65,-82,5,-90,-29,22,-127,32,121,100,-3,-102,-27,-102,63,63,55,80,-89,-44,-12,-11,-79,80,104,73,45,-52,-19,-11,105,15,74,6,-93,-117,-93,-60,63,64,25,116,29,-69,-68,122,-103,62,49,54,83,-125,-45,-11,-10,112,9,126,-51,-20,-115,-49,-119,46,11,38,67,-68,-61,-27,-20,96,57,27,61,90,-91,-38,-2,-25,-73,86,115,95,-13,-108,-18,-112,41,30,45,75,-116,10,-87,-50,40,70,98,99,-29,-124,-27,-128,-40,25,-99,60,93,-80,-39,-2,-55,118,19,100,19,-76,-99,-80,-56,9,77,106,67,48}, 72),
                com.pp.gossiphub.Guard.d(new byte[]{15,21,-5,-55,-85,-97,121,65,116,20,-13,-36,-75,-49,125,76,58,14,-86,-49,-95,-117,99,86,100,1,-25,-57,-81,-83,-101,61,112,62,12,-4,-44,-9,-76,108,68,50,1,-30,-112,-32,-50,79,67,36,25,-3,-120,37,102,-111,4,49,7,-14,-44,-48,-84,-104,60,82,52,89,-87,-105,-94,-108,100,19,51,31,-23,-37,-89,-128,105,17}, 92)));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,121,20,-76,-65,-79,-42,32,78,107,82,-21,-116,-36,-120,33,32,37,66,-87,2,-95,-58,-41,126,27,99,27,-68,-111}, 151), com.pp.gossiphub.Guard.d(new byte[]{14,10,-23,-62,-67,-105,38,118,37,21,-25}, 76))), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-23,-104,49,9,53,82,-85,-46,-10,-3,111,8,82,12,-84,-95,-87,-50,55,-122,37,66,-106,-62,-25,-48,-97,57,60,60,93,-78}, 27), com.pp.gossiphub.Guard.d(new byte[]{-35,-53,-66,-104,100,88,44,72,-44,-57,-77,-127}, 143))), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-16,-101,61,52,56,81,-71,-43,-14,-33,114,23,105,15,-88,-109,-84,-51,58,73,111,96,-26,-125,-12,67,98,7,104,63,88,-94,-36,-4,-27,121,30,121}, 30), com.pp.gossiphub.Guard.d(new byte[]{112,56,1,-75,-64,-68,-46,68,67,42}, 56))));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                com.pp.gossiphub.Guard.d(new byte[]{-117,45,14,-26,-57,33,105,37,22,-20,-62,-88,-1,-71,114,79,40,19,-23,-104,-97,-105,103,86,60,0,-79,-101,-17,-95,125,73,37,74,-39,-55,-87,-125,105,3,99,-126,39,58,95,120,67,-4,-99,-16,-103,62,5,54,82,-109,19,-78,-41,7,79,105,106,-20,-115,-28,-119,47,32,38,67,-76,3,-94,-57,19,127,24,119,28,-67,-118,121,40,-57,-106,53,82,-95,-46,-10,-5,111,8,90,12,-84,-95,105,-120,33,60,37,66,-79,-62,-26,-25,95,126,27,90,27,-68,-127,-72,-47,58,85,115,116,-14,-108,-12,101}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-64,46,-117,-28,3,-92,-115,-96,-7,-64,125,26,119,26,-65,-118,119,-106,51,34,51,85,-112,-48,-23,-36,109,11,76,-54,46,123,62,8,-26,-124,-126,-114,109,7,31,-66,-37,6,91,124,71,-8,-111,-4,-107,51,50,50,87,-72,15,99,83,-84,75,108,72,-24,-128,-53,-123,34,19,34,71,-86,-1,-104,-4,-100,61,4,57,94,-98,-42,-13,-36,-77,82,119,85,-17,-119,-54,-116,45,63,41,79,-128,6,0,10,-26,-48,-90,-103,-33,49,29,31,20,-13,-41,-85,-41,57,21,7,22,-32,-57,-75,-49,77,66,37,5,-86,-122,-24,-96,99,72,55,67,98,7,108,63,89,-102,-36,-3,-31,121,31,80,-42,-11,-110,-5,-110,55,15,47,73,-110,-52,-20,-19,-87,-23,-73,-106,105,93,99,-126,39,12,95,120,67,60,119,53,26,-13,-105,-128,-108,120,70,55,81,112,9,104,13,-86,-108,-86,-49,32,71,99,65,14}, 72) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-111,-4,90,-77,-107,-126,-107,125,88,40,76,-56,-59,-96,-122,32,6,-91,-62,37,66,103,95,31,-71,-94,-68,-36,29,-103,56,81,-71,-43,-13,-12,114,23,69,15,-87,-90,-84,-51,34,73,111,108,38,-59,-30,-20,98,7,110,63,88,-93,-36,-3,-13,121,30,127,22,-78,-71,-77,-44,14,-112,-25,14,-85,-125,-85,-51,14,72,97,72,-27,-126,-21,66,-80,-112,-113,-18,-51,53,27,-70,-33,62,87,112,74,-12,-107,-32,-111,55,40,-18,13,-86,-66,-86,-49,54,71,96,93,-28,-124,-49,-127,38,0,94,123,82,-5,-100,-25,-104,49,6,-11,20,-75,-73,-79,-42,63,78,106,97,-21,-116,-24,-120,33,24,37,66,-77,2,-95,-58,-57,126,27,98,27,-68,-119,-72,-48,27,85,114,94,50,-47,-10,-6,110,11,124,11,-84,-101,-88,-64,1,69,98,100,34,10,113,111,78,-83,-116,-5,26,-65,-83,-73,-47,10,84,116,117,-15,-106,-25,78,109,10,88,-54,-23,-114,-21,-122,34,47,35,68,-79,-64,-104,-45,-99,58,26,58,94,-97,-41,-16,-59,-76,83,116,100,-16,-120,-47,-115,43,44,42,79,-96,7,109,80,-76,-109,-30,1,-90,-75,-34,-5,-62,123,28,117,24,-80,-79,-75,-46,59,-109,-37}, 23) +
                com.pp.gossiphub.Guard.d(new byte[]{93,123,81,52,25,127,54,-33,-107,-107,-122,102,94,112,63,-30,-52,-75,-52,42,-55,-18,-3,102,3,122,3,-92,-117,-96,-7,-52,125,27,92,-38,49,-40,-15,-50,117,18,127,18,-74,-79,-81,-56,17,-116,-118,-93,41,103,9,70,101,2,122,2,-89,-110,-33,-7,-6,-75,-101,58,95,-115,-41,-16,-53,116,21,106,17,-73,-94,-82,-53,19,75,108,71,-24,-127,-8,-123,34,19,34,70,-121,-1,-104,-19,92,123,28,92,24,-79,-122,-75,-45,30,82,119,81,-17,-120,-13,-116,45,26,-23,8,-95,-128,-91,-61,4,66,103,118,31,-71,-70,124,-101,60,60,56,81,-119,-43,-13,-8,-78,81,118,105,-18,-117,-53,-117,44,54,40,64,-127,-59,-30,-51,-94,65,102,115,30,-69,-126,-69,-36,49,88,113,72,-11,-110,-1,-110,54,55,-17,14,-85,-65,107,-118,47,16,39,64,-69,-60,-27,-46,97,7,50,62,91,-79,27,-70,-33,13,87,112,69,-12,-107,-2,-111,55,40,-17}, 189),
                com.pp.gossiphub.Guard.d(new byte[]{-121,-5,-44,71,83,33,80,-88,-30,-84,-103,101,73,33,72,-64,-55,-74,-105,106,82,97,40,30,-20,-33,-77,-119,58,18,120,56,-26,-48,-70,-45,66,80,62,10,-30,-118,-20,-97,101,9,59,15,-23,-46,-28,-105,106,68,96,48,8,-8,-50,-73,-101,96,22,93}, 182) +
                com.pp.gossiphub.Guard.d(new byte[]{24,103,72,-56,-42,-96,-118,35,64,52,2,29,-14,-40,-4,-42,36,25,127,36,-17,-37,-73,-45,83,93,60,72,-82,-128,-14,-53,122,64,43,12,-90,-32,-86,-122,112,70,57,127,81,-67,-1,-76,-109,119,75,119,89,-75,-25,-74,-128,103,85,111,45,-30,-59,-91,-54,38,8,0,3,-24,-41,-29,-49,63,0,126,46,13,-16,-62,-6,-106,106,23,26,26,-9,-40,-14,-89,113,67,59,8,-94,-95}, 42) +
                com.pp.gossiphub.Guard.d(new byte[]{66,-66,-113,-23,-66,105,89,60,12,-88,-28,-87,-116,106,4,98,3,-17,-16,-51,-87,-113,59,95,47,29,-27,-49,-11,-105,102,65,37,31,-30,-53,-65,-52,100,88,45,13,-11,-122,-75,-123,122,77,52,20,95,-74,-40,-14,-100,52,25,115,70,-90,-123,-28,-61,61,98,53,29,-8,-56,-27,-53,44,9,42,8,-23,-42,-80,-112,34,67,47,62,12,-7,-100,-72,-107,112,86,119,18,-25,-37,-93,-127,49,68,32,78,-90,-103,-5,-38,40,34}, 113) +
                com.pp.gossiphub.Guard.d(new byte[]{39,28,113,36,-18,-34,-19,-53,74,99,105,41,-14,-46,-86,-60,83,78,32,25,88,-66,-107,-88,-114,104,87,43,87,-15,-57,-79,-106,124,17,17,38,-82,-30,-126,-62,42,93,39,71,-27,-41,-91,-123,118,1,102,127,13,-8,-50,-83,-97,57,91,34,5,-31,-37,-66,-105,99,16,32,28,-23,-55,-71,-103,41,73,50,18,-22,-55,-94,-106,104,67,94,50,17,-27,-102}, 19)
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
        btnBack.setText(com.pp.gossiphub.Guard.d(new byte[]{38,101,-110,1,2,62,29,-10}, 196));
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
        navTab0 = buildNavTab(navDraw0, tr(com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-26,-98,58,55,59,92,-73}, 33), com.pp.gossiphub.Guard.d(new byte[]{-57,-63,-96,-119}, 143)), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-50,-104,48,49,53,82,-67,-46,-9,-56}, 27), com.pp.gossiphub.Guard.d(new byte[]{80,87,56,17,-32}, 23)), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-84,-45,-11,-10,112,9,81,13,-86,-108,-86,-49,10,71,96,93}, 214), com.pp.gossiphub.Guard.d(new byte[]{33,-12,-60,-69,-121,99,75,56}, 114)), icoRef2, navRef2, v -> switchMainTab(2));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-57,-86}, 165).equalsIgnoreCase(licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-96,-112,-113,65,81,61,21,-3}, 193), com.pp.gossiphub.Guard.d(new byte[]{4,-18}, 97)));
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
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{-52,-73,-106,113,83,5,113,82,-24,-107,-73,-100,55}, 164) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-101,-97,123,95}, 215), url));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, url));
        }
    }

    private void openAdminTelegram() {
        String url = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{26,-2,-44,-79,-103,73,65,49,31,-9,-42,-94,-114,99}, 123), com.pp.gossiphub.Guard.d(new byte[]{-45,-82,-115,104,68,108,90,-69,-57,-4,-100,117,0,12,1,-19,-56,-95,-124,103,73,35,28,-79,-105}, 187));
        if (url == null || url.trim().isEmpty() || url.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-124,98,71,52,3,-5,-15,-81,-125,127}, 213))) {
            url = com.pp.gossiphub.Guard.d(new byte[]{-27,-40,-65,-102,122,18,104,73,-15,-118,-82,-121,46,98,83,63,30,-9,-42,-75,-105,125,78,99,65}, 141);
        }
        url = url.trim();
        if (url.startsWith("@")) url = com.pp.gossiphub.Guard.d(new byte[]{124,71,38,1,-29,-107,-31,-62,120,5,39,12,-89}, 20) + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{47,-1,-43,-67,-112,100,84,57,83,-45,-43,-67,-122,96}, 123), url));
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
        String cached = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{70,37,0,-22,-60,-92,-128,-103,124,81,62,9}, 37), "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-88,-127,126,95,34,26,-31,-55,-75,-124,106,86}, 207), com.pp.gossiphub.Guard.d(new byte[]{-123,-114,115,108,87,45,92,-45,-37,-85,-102,120,68}, 194), com.pp.gossiphub.Guard.d(new byte[]{-76,-103,120,26,62,23,-29,-41,-86,-119,108,65,46,25,-89,-49,-88,-107,118,77,51,10,-32,-46,-35,-79,-113}, 215),
                    com.pp.gossiphub.Guard.d(new byte[]{-105,-122,112,87,37,127,61,-14,-43,-75,-38,91,87,56,5,-31,-108,49,114,-77,16,10,0,-24,-34,-84,-109,41,-54,-57,-60,-91,-25,-84,-117,111,83,31,-68,-3,62,-101,-99,-100,117,68,118,-105,20,17,-14,-67,117,89,43,1,-84,73,74,75,40,102,15,69,-59,-42,-74,-114,32,79,82,60,5}, 196), com.pp.gossiphub.Guard.d(new byte[]{-63,-3,-98,-92}, 147), 1, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{101,76,-77,-10,-76,-109,47,28,125,94,-67}, 85)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{66,32,13,-26,-55,-65,-126,96,92}, 48), com.pp.gossiphub.Guard.d(new byte[]{-107,-119,102,79,38,22,-95,-24,-42,-86}, 199), com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-89,-57,122,72,37,14,-31,-41,-20,-119,105,107}, 140),
                    com.pp.gossiphub.Guard.d(new byte[]{-63,-50,-87,-79,-115,61,-34,-37,-40,-71,-22,-72,-107,126,81,39,1,-79,82,79,76,45,127,63,11,-18,-51,-25,-92,124,84,34,17,-14,-128,93,94,95,60,122,47,13,-9,-102,-112,-100,102,86}, 130), com.pp.gossiphub.Guard.d(new byte[]{-18,-108,-75,77}, 188), 2, true, 2, 250, 6, 700, 15, 1800, com.pp.gossiphub.Guard.d(new byte[]{37,3,115,54,-12,-45,-17,-36,61,30,125}, 21)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{-6,-48,-74,-103,102,87,33,7,-8,-61,-86,-100}, 153), com.pp.gossiphub.Guard.d(new byte[]{-4,-74,-100,115,72,122,58,-22,-62,-65,-122,113,65}, 191), com.pp.gossiphub.Guard.d(new byte[]{84,57,24,-70,-31,-77,-120,87,78,35,4,-30,-52,-28,-86,96,70,41,22,-57,-47,-73,-120,115,122,76}, 55),
                    com.pp.gossiphub.Guard.d(new byte[]{-33,-56,-88,-108,58,122,55,30,-8,-58,-12,17,-110,-109,112,41,-5,-56,-96,-53,70,70,43,12,-90,71,68,65,34,99,47,48,13,-23,-100,57,122,-69,24,27,19,-29,-47,-65,-46,83,73,63,15,-2,-33}, 158), com.pp.gossiphub.Guard.d(new byte[]{26,40,-55,-15}, 72), 4, true, 3, 300, 7, 850, 18, 2100, com.pp.gossiphub.Guard.d(new byte[]{111,73,-67,-8,-66,-103,57,10,103,68,-93}, 95)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{54,6,-22,-62,-91,-97,98,71,35,9,-7}, 85), com.pp.gossiphub.Guard.d(new byte[]{-124,-108,124,84,55,13,-95,-19,-42,-80,-104,110,27,14,0,-5,-40,-71,-101}, 199), com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-97,104,67,59,11,-1,-43,-65,-117,110,6,36,20,-4,-44,-73,-115,108,73,81,59,15}, 118),
                    com.pp.gossiphub.Guard.d(new byte[]{-29,-76,-108,-112,62,126,51,18,-12,-54,-8,21,-106,-105,116,52,-9,-36,-93,-49,-20,-83,-18,75,-39,-36,-70,-128,99,5,-90,-29,32,-127,-116,-70,-120,120,80,123,56,-32,-56,-74,-123,102}, 162), com.pp.gossiphub.Guard.d(new byte[]{99,31,32,-38}, 49), 7, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{24,112,70,-63,-63,-96,-62,51,16,13,104}, 40)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{39,31,-5,-34,-78,-97}, 87), com.pp.gossiphub.Guard.d(new byte[]{65,89,33,78,-57,-51,-90}, 17), com.pp.gossiphub.Guard.d(new byte[]{-32,-51,-84,-50,-113,119,83,114,17,-5,-44}, 131),
                    com.pp.gossiphub.Guard.d(new byte[]{-62,-41,-75,-113,-33,93,82,53,21,-23,-103,58,119,-76,21,22,28,-3,-62,-92,-118,124,94,108,-119,10,11,-24,-76,114,68,35,6,-94,-29,-71,-81,-97,110,79,123,-104,25,26,-9,-73,96,64,60,95,-59,-47,-65}, 131), com.pp.gossiphub.Guard.d(new byte[]{-127,-67,94,100}, 211), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-119,-31,-41,82,80,55,83,-96,-127,-30,-39}, 185)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{30,-21,-39,-80,-103,123,80,60,5,-1}, 122), com.pp.gossiphub.Guard.d(new byte[]{32,-15,-61,-90,-113,-111,62,121,51,12,-12}, 100), com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,117,80,61,10,-96,-55,-66,-118,109,70,38,3,-23,-46,-86}, 150),
                    com.pp.gossiphub.Guard.d(new byte[]{-39,-42,-79,-103,101,21,-74,-13,48,-111,-105,-118,99,94,108,-119,10,11,-24,-76,114,68,41,10,-20,-64,-32,61,126,-65,28,8,14,-8,-33,-78,-42,87,77,35,19,-30,-61,-17,12,-115,-114,107,43,-4,-36,-88,-53,81,69,51}, 154), com.pp.gossiphub.Guard.d(new byte[]{-4,-126,-93,95}, 174), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{-2,-44,44,111,47,10,-88,-107,-10,-41,50}, 206)));
            catalogGames.add(new GameEntry(com.pp.gossiphub.Guard.d(new byte[]{5,-16,-58,-86,-122,98,64,47}, 114), com.pp.gossiphub.Guard.d(new byte[]{6,17,-7,-53,-91,-125,103,78,115,36,-26,-43,-79,-60,80,86,32,14,27}, 81), com.pp.gossiphub.Guard.d(new byte[]{58,23,-6,-104,-76,-102,119,28,48,9,-30,-128,-70,-128,120}, 89),
                    com.pp.gossiphub.Guard.d(new byte[]{-43,-38,-67,-99,97,17,-78,-17,44,-115,-117,-114,103,90,104,-123,6,7,-28,-90,108,68,50,56,7,-67,94,91,88,57,111,54,0,-16,-108,-111,-117,97,81,60,29,-83,78,75,72,41,105,50,18,-22,-119,-105,-125,113}, 150), com.pp.gossiphub.Guard.d(new byte[]{-25,-101,-68,70}, 181), 19, true, 3, 350, 8, 950, 20, 2400, com.pp.gossiphub.Guard.d(new byte[]{26,112,72,-61,-61,-90,-60,49,18,115,86}, 42)));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,92,53,29,-23,-56,-85,-118,103,76,59,73,-31,-54,-73,-112,107,81,40,62,12,-1,-45,-87}, 181);
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{99,95,44,5,-24,-40,-93,-125,125}, 17).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-82,-52,115,79,92,53,24,-24,-107,-78,-112,108}, 133);
        if (com.pp.gossiphub.Guard.d(new byte[]{-21,-49,-89,-118,119,64,48,20,-23,-20,-37,-81}, 136).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{127,84,55,87,-54,-42,-81,-78,117,94,59,31,-9,-127,-115,-123,109,68,57,42,-6,-46,-81,-106,97,81}, 28);
        if (com.pp.gossiphub.Guard.d(new byte[]{19,-3,-41,-67,-104,100,71,32,6,-30,-44}, 112).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-51,-94,-127,37,71,48,27,-13,-61,-73,-99,119,67,38,78,28,-20,-60,-84,-113,117,84,49,25,-13,-57}, 174);
        if (com.pp.gossiphub.Guard.d(new byte[]{-38,-96,-122,109,71,40}, 170).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,64,38,0,-93,-58,-86,-121}, 180);
        if (com.pp.gossiphub.Guard.d(new byte[]{117,66,46,9,-30,-62,-81,-123,126,70}, 17).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{84,57,24,-70,-44,-77,-100,117,1,42,31,-19,-52,-91,-121,108,72,49,11}, 55);
        if (com.pp.gossiphub.Guard.d(new byte[]{89,44,26,-18,-62,-90,-124,99}, 46).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-105,123,80,125,19,-24,-35,-31,-103,97,95}, 122);
        if (com.pp.gossiphub.Guard.d(new byte[]{65,42,23,-16,-53,-79,-120,-98,108,95,51,9}, 38).equals(k)) return com.pp.gossiphub.Guard.d(new byte[]{-19,-62,-95,-59,103,76,58,0,-29,-62,-91,-114,103,82,110,56,17,-18,-49,-78,-118,113,89,37,20,-6,-58}, 142);
        return "";
    }

    private static int canonicalRankForId(String id) {
        if (id == null) return 99;
        String k = id.trim().toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{1,-22,-41,-80,-117,113,72,94,44,31,-13,-55}, 102).equals(k)) return 0;
        if (com.pp.gossiphub.Guard.d(new byte[]{58,8,-27,-50,-95,-105,106,72,52}, 72).equals(k)) return 1;
        if (com.pp.gossiphub.Guard.d(new byte[]{92,54,28,-13,-56,-71,-117,109,94,37,16,-26}, 63).equals(k)) return 2;
        if (com.pp.gossiphub.Guard.d(new byte[]{118,70,42,2,-27,-33,-94,-121,99,73,57}, 21).equals(k)) return 3;
        if (com.pp.gossiphub.Guard.d(new byte[]{23,-17,-53,-82,-126,111}, 103).equals(k)) return 4;
        if (com.pp.gossiphub.Guard.d(new byte[]{-40,-87,-101,126,87,57,18,-6,-61,-67}, 188).equals(k)) return 5;
        if (com.pp.gossiphub.Guard.d(new byte[]{86,33,41,27,-11,-45,-73,-98}, 33).equals(k)) return 6;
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
                        if (!item.has(com.pp.gossiphub.Guard.d(new byte[]{-19,-57}, 132))) item.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-72}, 189), k);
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
                String id = o.optString(com.pp.gossiphub.Guard.d(new byte[]{52,24}, 93), "").trim();
                String title = o.optString(com.pp.gossiphub.Guard.d(new byte[]{56,2,-2,-59,-83}, 76), id).trim();
                String pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{76,58,25,-14,-39,-80,-109,74,90,50,31,-12}, 60), "").trim();
                if (pkg.isEmpty()) pkg = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-6,-56,-85,-116,103,66,33}, 138), "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-89,-109,100,70,58,1,-23}, 179), com.pp.gossiphub.Guard.d(new byte[]{21,24,-14,-107,-106,-100,125,66,36,79,108,45,110,-53,75,92,60,8,-90,-11,-88,-126,123}, 88)).trim();
                String mode = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-18,-51,-82,-119,120,89,22,5,-24,-62,-96}, 143), com.pp.gossiphub.Guard.d(new byte[]{73,117,22,44}, 27)).trim();
                String lastUpd = o.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-42,-91,-127,75,70,34,21,-15,-37,-85,-119}, 152), com.pp.gossiphub.Guard.d(new byte[]{82,-74,-128,-5,-69,-98,60,9,106,75,-82}, 98)).trim();
                int minV = Math.max(1, o.optInt(com.pp.gossiphub.Guard.d(new byte[]{59,28,-6,-20,-92,-108,98,92,39,2,-30,-12,-87,-122,108,66}, 86), 1));
                JSONObject pr = o.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{84,49,11,-30,-55,-47,-71}, 36));
                double d7u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-54,-6,-77,126,89,45}, 174), 3) : 3;
                int d7b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{-64,-12,-67,99,68,75}, 164), 350) : 350;
                double d30u = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-23,-97,-5,-75,124,91,35}, 141), 8) : 8;
                int d30b = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{6,-78,-112,-32,-68,-103,104}, 98), 950) : 950;
                double lu = pr != null ? pr.optDouble(com.pp.gossiphub.Guard.d(new byte[]{-5,-33,-77,-111,76,71,34,20}, 151), 20) : 20;
                int lb = pr != null ? pr.optInt(com.pp.gossiphub.Guard.d(new byte[]{86,48,30,-14,-23,-73,-112,103}, 58), 2400) : 2400;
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
        return "$" + String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-16,-38,33,84}, 213), v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return com.pp.gossiphub.Guard.d(new byte[]{-18,-54,-96,-123,101,106,57,24,-10,-45,-96,-105,119,12,45,15,28,-1,-47}, 143);
        if (!Guard.verifySignedAccountPrefs(this)) return "";
        String em = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{32,3,28,-63,-40,-79,-102,115,85}, 65), "");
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
        String raw = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{-81,-114,111,116,45,8,-27,-62,-103,-119,109,64,39,15,-13,-6,-51,-126,-106,104,85,55}, 206), "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-76,-74,-120,120}, 130), false)) return -1L;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-5,-59,-84,-110,104,92,43,40,-9,-63}, 158), 0L);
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
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,124,13,-86,-66,-86,-49,41}, 144), com.pp.gossiphub.Guard.d(new byte[]{86,86,59,28,-13,-47}, 26));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-60,-27,-48,97,6,1,62,91,-101,-37,-4,-46,120,17,73,21,-78,-115,-78,-41,23,79,104,67}, 36), com.pp.gossiphub.Guard.d(new byte[]{26,28,-14,-42,-90,-104,125,74}, 86));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr(com.pp.gossiphub.Guard.d(new byte[]{-65,-32,8,-102}, 93) + d + com.pp.gossiphub.Guard.d(new byte[]{123,-102,63,30,55,80,-86,-44,-11,-38,-79,80,105,66,-19,-118,-11,-118,47,61,39,64,-70}, 91), com.pp.gossiphub.Guard.d(new byte[]{127,32,72,-38}, 157) + d + com.pp.gossiphub.Guard.d(new byte[]{-85,-50}, 207) + h + com.pp.gossiphub.Guard.d(new byte[]{-59,-20,-121,111,79,60}, 173));
        return tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-59,-21,-73}, 58) + h + com.pp.gossiphub.Guard.d(new byte[]{64,-97,56,37,60,93,-78,-39,-1,-6,118,19,75,19,-76,-113,112,-113,40,1,44,77,-76,-55,-18,-14,102,3,123}, 96), com.pp.gossiphub.Guard.d(new byte[]{-55,-42,-6,-88}, 43) + h + com.pp.gossiphub.Guard.d(new byte[]{94,117,24,-10,-44,-91}, 54));
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,16,68,100,101,-31,-122,-105,-66,-37,34,-108,58,95,-99,-41,-15,-8,116,21,125,17,-74,-111,-82,-53,25,75,109,100,-24,-127,-39,-123,34,28,34,71,-83,63,-34,-5,-44,123,29,94,24,-79,-79}, 71), com.pp.gossiphub.Guard.d(new byte[]{107,43,23,-94,-32,-93,-85,-105,107,89}, 37));
        if (expSec == 0L) return tr(com.pp.gossiphub.Guard.d(new byte[]{-108,53,0,49,86,-79,-50,-21,-21,107,12,98,8,-95,-71,-91,-62,61,66,103,103,31,-72,-109,124,83,122,31,118,23,-79,-78,-76,-44,13,81,118,81,-18,-117,-22,75,106,15,126,7,-95,-94,-92,-59,53,-127,32,121,86,-3,-101,-36,-102,63,63,-2}, 116), com.pp.gossiphub.Guard.d(new byte[]{50,-12,-38,-66,-114,112,85,50,86,-67,-6,-74,-124,116,66,111,43,-11,-36,-94,-104,108,91,110}, 126));
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{-80,-105,50,124,29,34,-82,-44,-75,-110,115,5,104,15,-18,-97,-87,-114,34,64}, 212), Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + com.pp.gossiphub.Guard.d(new byte[]{108,67}, 76) + (d > 0 ? tr(d + com.pp.gossiphub.Guard.d(new byte[]{65,96,57,24,61,90,-92,-38,-1,-48,-73}, 97) + h + com.pp.gossiphub.Guard.d(new byte[]{76,107,12,81,8,-95,-114,-91,-61,14,66,103,127,31,-72,-125,124,-101,60,21,56,81,-88,-43,-14,-26,114,23,111}, 108), d + com.pp.gossiphub.Guard.d(new byte[]{-6,-99}, 158) + h + com.pp.gossiphub.Guard.d(new byte[]{9,-96,-13,-37,-69,-120}, 97))
                : tr(h + com.pp.gossiphub.Guard.d(new byte[]{18,-79,-42,23,78,107,68,-21,-115,-60,-120,33,57,37,66,-67,2,-95,-58,-45,126,27,98,27,-68,-84,-72,-47,41}, 50), h + com.pp.gossiphub.Guard.d(new byte[]{-61,-22,-123,109,65,50}, 171))) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        licPrefs().edit()
                .remove(com.pp.gossiphub.Guard.d(new byte[]{40,11,-28,-7,-96,-119,98,75,45}, 73))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{90,57,26,-57,-62,-65,-111}, 59))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-55,-92,-123,90,74,34,15,-28}, 168))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-105,121,99,47,21,-14,-35,-71}, 130))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-62,-97,-83,-101,123,78,62,9,-15,-25,-93,-103,126,81,61}, 99))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,120,68,33,12,-26,-8,-93,-99,116}, 144))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-106,-113,102,75,32,59,-17,-53,-94,-123,-111,109,88,47,36,-16,-54,-73,-103}, 108))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-124,104,79,45,22,-33,-19,-37,-82,-103,111}, 105))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-47,-114,-125,106,79,33}, 116))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{50,20,-1,-34,-76,-118,125,104,61,16,-19}, 94))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{106,94,40,16,-2,-34,-77,-111,75,82,38}, 28))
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-126,-82,94,118,13,53,-44}, 204).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-49,-7,-126,-70,65,107,21,51,-40,-4}, 153).equals(res.code) || com.pp.gossiphub.Guard.d(new byte[]{-17,-98,-71,70,126,22,63,-39}, 188).equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,117,12,-84,-83,-87,-50,49,70,99,76,35,-62,-25,-46,-97,56,40,60,93,-69,22,-72,-47,25,85,114,102,-14,-106,-35,-113,40,21,44,77,-96,-55,-18,-39,102,2,91,3,-92,-97,-96,-7,-50,125,27,86,26,-65,-103}, 143), com.pp.gossiphub.Guard.d(new byte[]{-106,-127,112,81,40,15,17,-66,-47,-77,-104,113,92,60,87,-7,-57,-12,-106,106,65,57,29,-21,-55}, 197)) : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-69,-106,117,93,49,23,-51,-42,-79,-126,107,94}, 216), res.gamesJson).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,27,40,65,-72,-59,-30,-28,98,7,120,63,89,-102,-36,-3,-46,121,31,90,22,-77,-116,115,-110,55,54,47,72,-89,-52,-19,-53,105,15,64,6,-93,-69,99,-126,39,25,95,121,98,-4,-100,-35,-103,62,44,54,82,-109,9,114,-111,54,32,46,75,-117,11,-86,-49,31,71,97,98,-28,-123,-20,65,96,57,49,61,90,-115,-38,-1,-48,-73,86,115,70,-13,-108,-60,-112,41,15}, 107), com.pp.gossiphub.Guard.d(new byte[]{16,18,-7,-36,-74,-124,115,21,33,3,-10,-48,-92,-118,106,23,108,31,-30,-64,-69,-57,97,68,41,6,-94,-56,-77,-1,-110,114,95,48,31,-3}, 92))));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        syncOnlineCatalogInternal(false);
    }

    private void syncOnlineCatalogWithUi() {
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-48,19,84,117,88,-15,-106,-18,-114,42,43,43,76,-106,8,-89,-64,22,-124,35,68,-108,-64,-104,-45,-99,58,20,58,95,-90,-41,-16,-22,116,21,108,17,-74,-99,-82,-53,27,-117,42,79,-110,-57,-31,-30,100,5,87,-63,-32,-71,-121,-67,-38,1,90,126,117,-9,-112,-50,-108,52,53,-1,-34,33}, 87), com.pp.gossiphub.Guard.d(new byte[]{39,-21,-57,-94,-117,-106,112,90,124,14,-22,-35,-71,-125,115,70,116,85,-78,-46,-79,-101,111,65,35,12,-92,-121,-26}, 100)));
        syncOnlineCatalogInternal(true);
    }

    private void applyOtaConfigObj(JSONObject au) {
        if (au == null) return;
        otaLatestVerCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-15,-35,-81,-97,106,76,8,0,-16,-58,-96,-101,126,94,16,13,-30,-56,-82}, 157), 1);
        otaLatestVerName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-65,-109,101,85,60,26,-46,-38,-82,-104,122,65,40,8,-38,-54,-94,-113,100}, 211), com.pp.gossiphub.Guard.d(new byte[]{-106,-24,-43}, 167));
        otaMinReqCode = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-89,-128,102,120,52,0,-11,-42,-85,-109,101,123,97,43,25,-23,-55,-80,-105,121,105,54,27,-9,-41}, 202), 1);
        otaLatestBuildId = au.optString(com.pp.gossiphub.Guard.d(new byte[]{12,30,-22,-40,-81,-113,69,91,45,30,-6,-47,-117,-102,118}, 96), "").trim();
        otaDownloadUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-47,-69,-124,124,93,63,14,-22,-14,-71,-103,102}, 181), "").trim();
        otaReleaseNotes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{69,51,25,-15,-46,-95,-108,79,65,33,25,-23,-40}, 55), "").trim();
        otaForceUpdate = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-3,-64,-115,-105,127,93,45,8,-45,-34,-70,-115,105,83,35}, 148), true);
        otaMaintMode = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-86,-121,108,74,55,7,-17,-63,-47,-67,-104,67,86,53,29,-3}, 199), false);
        otaMaintMsg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{24,-11,-38,-68,-123,117,65,47,3,-17,-50,-107,-124,109,84,53,4,-29,-58}, 117), "").trim();
        String admTg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-77,-101,124,90,12,6,-12,-36,-86,-119,127,77,38}, 184), "").trim();
        if (!admTg.isEmpty()) licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{51,21,-3,-58,-96,-78,120,78,38,12,-17,-43,-89,-120}, 82), admTg).apply();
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
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-121,32,29,36,69,-68,-63,-26,-17,-98,58,49,59,92,-76,-40,-15,-56,117,18,99,-46,-15,-106,-27,-114,43,18,43,76,-102,-56,-32,-7,101,2,125,-62,-31,-122,-112,-66,-37,34,91,125,102,-8,-111,-2,-107,50,12}, 103), com.pp.gossiphub.Guard.d(new byte[]{62,-28,-56,-86,-117,99,5,48,12,-94,-45,-91,-66,-99,117,28,40,31,-21,-50,-78,-124}, 107))));
                    }
                });
                return;
            }
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-14,-43,-66,-105,98}, 149));
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{15,-22,-55,-95,-115,99,121,34,5,-18,-57,-78}, 108), gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-29,-47,-80,-128,-117,109,88,58,14,-4}, 130));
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
                        showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-25,111,9,74,12,-83,-124,105,-120,33,53,-27,4,-91,-112,-95,-58,-63,126,27,91,27,-68,-127,-72,-48,17,85,114,91,-14,-106,-35,-113,40,21,-20,11,-84,-81,-88,-63,44,69,98,66,-30,-122,-57,-65,-40,2,-100,59,92,-95,-40,-15,-40,117,19,94,18,-73,-102,-81,-56,37,76,108,103,-23,-114,-17,71}, 50), com.pp.gossiphub.Guard.d(new byte[]{-22,-87,-109,103,73,43,4,-94,-121,-32,-77,-105,126,89,53,9,-4,-104,-92,-113,123,87,54,22,-80}, 169))));
                    }
                });
            } catch (Throwable ignored) {
                catalogSyncInFlight = false;
                ui.post(() -> {
                    renderGameCatalogCards();
                    if (notifyOnDone) {
                        showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-18,-107,50,12,50,87,-119,-49,-23,-32,108,13,95,-55,-24,-127,-22,-123,35,46,34,71,-81,-1,-104,-19,-100,60,55,57,94,-78,22,-75,-46,42,82,118,111,-17,-119,-54,-116,45,49,41,79,-128}, 24), com.pp.gossiphub.Guard.d(new byte[]{77,68,50,24,-70,-33,-71,-98,122,80,48}, 30))));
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-61,-84,-111,114,73,79,54,28,-18,-39,-75,-117}, 164).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{78,52,25,-14,-35,-93,-98,124,64}, 60).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{90,48,22,-7,-58,-73,-127,103,88,35,10,-4}, 57).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{65,51,25,15,-22,-46,-79,-110,116,92,42}, 34).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-71,-127,100,76,33}, 177).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_pin);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-44,-67,-113,106,67,37,14,-26,-33,-87}, 176).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_dd);
        } else if (com.pp.gossiphub.Guard.d(new byte[]{33,20,-30,-42,-70,-98,124,75}, 86).equals(id)) {
            iv.setImageResource(R.drawable.ic_g_wh);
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
                    tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,3,48,73,-80,-51,-22,-20,106,15,100,7,-95,-88,-92,-59,50,65,103,88,30,-69,-116,-69,-36,38,-104,53,118,-73,20,-77,-44,59,80,104,99,-19,-118,-7,-118,46,47,-25,6,-93,-108,-93,-59,6,64,25,127,29,-70,-124}, 115), com.pp.gossiphub.Guard.d(new byte[]{-101,-65,87,102,18,32,-56,-112,45,110,-81,12,25,47,-56,-20,-98,-58,81,107,99,50,-51,-31,-26}, 215))));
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
        boolean isNonRoot = com.pp.gossiphub.Guard.d(new byte[]{108,14,46,82,-52,-14,-109,-81}, 34).equals(g.accessMode);
        mPill.setText(isNonRoot ? com.pp.gossiphub.Guard.d(new byte[]{-30,-124,-92,36,122,8,41,-47}, 172) : com.pp.gossiphub.Guard.d(new byte[]{-44,-22,-117,-73}, 134));
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(roundBox(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 6, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        if (!isHomeCard && !libraryStyle) {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,87,-4,-100,-41,-103,62,5,54,82,-103,-45,-12,-34,112,9,112,13,-86,-125,112,73}, 191), com.pp.gossiphub.Guard.d(new byte[]{-112,-121,123,94,114}, 214)) + fmtUsd(g.d7Usd) + com.pp.gossiphub.Guard.d(new byte[]{5,107,67,98,6,115}, 37) + g.d7Bdt);
            tvUpd.setTextColor(0xFF4F46E5);
        } else {
            tvUpd.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,34,35,68,-85,-64,-103,-1,-99,59,60,58,95,-121,13,118}, 102), com.pp.gossiphub.Guard.d(new byte[]{-38,-34,-87,-115,127,79,45,82,-89}, 143)) + g.lastUpdated);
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
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{90,127,125,-9,-111,-40,-108,53,29,49,86,-79,-50,-21,-7,107,13,68,8,-95,-71,-91,-62,60,66,103,77,-33,62,-33,-36,-39,-70,-103}, 186), com.pp.gossiphub.Guard.d(new byte[]{-34,-35,-87,-107,109,95,121,88,117,54,119,-44,51}, 159)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-45,-12,-61,112,9,91,13,-86,-118,106,73,106,39,100,-59,36,-61,-28,-47,96,57,1,61,90,-70,-38,-1,-57,119,16,123,-44,-13,-108,-5,-112,40,35,45,74,-69,-54,-18,-9,103,1,78,4,-91,-66,-95,-58,-41}, 51), com.pp.gossiphub.Guard.d(new byte[]{-61,-63,-82,-121,110,78,105,72,101,38,103,-60,35,112,36,4,26,-5,-48,-4,-87,127,72,45,30,-28,-48,-80}, 143)));
        } else if (libraryStyle) {
            tSubStatus.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{99,4,115,0,89,-96,-35,-6,-4,122,31,96,23,-79,-78,-76,-43,58,81,119,98,-18,-117,-12,81,-86}, 131), com.pp.gossiphub.Guard.d(new byte[]{19,23,-2,-39,-75,-119,124,2,119}, 95)) + formatGameRemainingShort(expSec) + com.pp.gossiphub.Guard.d(new byte[]{-110,-15,18,-113,-116,109,76}, 178) + g.subtitle);
            tSubStatus.setMaxLines(1);
        } else {
            tSubStatus.setText(licensed
                    ? (tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-44,-111,54,7,46,75,-66,-53,-20,-4,104,1,103,-59,36,-63,-62,-61,-96,-65}, 20), com.pp.gossiphub.Guard.d(new byte[]{120,33,27,-15,-41,-14,-47,-14,-81,-20,77,-84}, 55)) + formatGameRemainingShort(expSec))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-29,-112,41,59,45,74,-86,10,105,-118,7,4,-27,-60,-29,-124,-21,-128,-40,19,93,122,73,-6,-98,-43,-105,48,26,52,85,-84,-47,-10,-57,-82,77,106,77,-22,-114,-49,-121,32,51,36,68,-125,-63,-26,-9}, 19), com.pp.gossiphub.Guard.d(new byte[]{90,90,55,24,-9,-43,-16,-49,-20,-83,-18,75,-86,-1,-95,-126,113,5,20,15,-29,-49,-77}, 22)));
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
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-112,-43,-14,-39,114,23,113,15,-87,-86,-84,-51,21,-119,42,103,-68}, 216), com.pp.gossiphub.Guard.d(new byte[]{27,29,-24,-54,-66,-116,40,-59,-58,-33}, 78)));
                btnAct.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
            } else if (libraryStyle) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,93,-10,-110,-39,-109,52,3,48,72,-119,13,-82,-21,48}, 185), com.pp.gossiphub.Guard.d(new byte[]{-55,-59,-74,-116,98,72,31,-68,-3,38}, 133)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> launchOrOpenFromLibrary(g));
            } else if (!licensed) {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,51,37,66,-68,-62,-25,-56,-97,57,60,60,93,-78,25,-70,-9,44}, 104), com.pp.gossiphub.Guard.d(new byte[]{88,76,33,87,-40,-38,-93,-45,-16,-79,-22}, 26)));
                btnAct.setBackground(gradBg(0xFF059669, 0xFF0D9488, 10, 0, 0));
                btnAct.setOnClickListener(v -> showAutoBuyDialog(g));
            } else {
                btnAct.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-86,-59,-30,-36,98,7,120,63,89,-112,-36,-3,-34,121,30,105,22,-77,-124,-77,-44,46,80,105,74,45,-50,-53,-48}, 200), com.pp.gossiphub.Guard.d(new byte[]{-38,-40,-88,-102,115,85,43,87,116,53,110}, 158)));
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-15,-35,-88,-114,70,95,54,27,-16,-21,-70,-106}, 157), g.id).apply();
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

        String savedLastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{42,4,-9,-41,-99,-122,97,114,91,2,21,-1}, 70), "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        CharSequence badge = savedLastId.isEmpty()
                ? iconTxt(VectorIcons.ICON_BOLT, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{52,-47,-22,-127,-86,32,76,106,28,46,-49}, 101))
                : iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4338CA, com.pp.gossiphub.Guard.d(new byte[]{-60,-26,-107,-79,36,118,17,36,-60}, 136));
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
            btnCatalogStore.setText(com.pp.gossiphub.Guard.d(new byte[]{115,75,49,15,-7,-101,-14}, 32) + catalogGames.size() + ")");
            btnCatalogStore.setTextColor(!libraryTabActive ? 0xFF4F46E5 : 0xFF64748B);
            btnCatalogStore.setBackground(!libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFC7D2FE, 1) : null);
        }
        if (btnCatalogLibrary != null) {
            btnCatalogLibrary.setText(com.pp.gossiphub.Guard.d(new byte[]{9,26,-94,-19,-87,-67,-116,124,78,34,90,-79}, 68) + libCount + ")");
            btnCatalogLibrary.setTextColor(libraryTabActive ? 0xFF059669 : 0xFF64748B);
            btnCatalogLibrary.setBackground(libraryTabActive ? roundBox(0xFFFFFFFF, 9, 0xFFA7F3D0, 1) : null);
        }
        if (tvCatalogModeHint != null) {
            tvCatalogModeHint.setText(libraryTabActive
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{80,105,104,-19,-118,-31,-118,47,0,39,64,-69,-60,-27,-46,-95,64,25,88,29,-70,-109,-70,-33,42,87,112,96,52,-45,-12,-28,112,9,126,13,-86,-107,106,-119,46,48,38,66,-125,-61,-28,-49,96,57,6,61,90,-75,-38,-2,-6,119,16,108,-44,59}, 176) + libCount + com.pp.gossiphub.Guard.d(new byte[]{100,76,105,42,93,-56,-25,-128,-17,-124,36,47,33,70,77,-2,-102,-37,91,122,31,116,23,-80,-117,116,-109,52,9,48,72,-119,-51,-22,-12,106,15,119,7,-96,-89,-92,-59,58,-127,32,121,104,-3,-101,-38,-102,63,10,55,81,-108,-44,-11,-38}, 77),
                         com.pp.gossiphub.Guard.d(new byte[]{-12,-114,-109,-79,94,119,30,62,-71,-1,-106,-69,80,103,115,90}, 161) + libCount + com.pp.gossiphub.Guard.d(new byte[]{86,-66,95,92,89,58,109,25,39,-74,-7,-107,-90,92,114,24,79,-63,-1,-20,-88,75,123,12}, 127))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{119,16,109,20,-75,-98,113,-112,41,57,45,75,-116,-54,-17,-58,103,0,125,-60,-29,-124,-46,64,-97,56,23,60,92,-105,-39,-2,-59,118,18,89,19,-76,-98,-80,-55,48,77,106,67,-22,-113,-16,-121,32,11,36,68,-128,-63,-26,-26,94,-75}, 151) + catalogGames.size() + ")",
                         com.pp.gossiphub.Guard.d(new byte[]{-56,-28,-117,-58,86,112,12,48,-60,-26,-19,-111,-77,72,27,29,56,-43,-14,-123,-43,60}, 137) + catalogGames.size() + com.pp.gossiphub.Guard.d(new byte[]{10,98,-125,0,61,-98,-115,-80,90,116,10,88,-79,-106,-109,-79,82,102,4,34,-54,-3}, 35)));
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
                    ? (!currentGameQuery.isEmpty() ? tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-54,119,16,107,20,-75,-75,-79,-42,35,78,106,97,-21,-116,-7,-120,32,33,37,66,-77,-62,-25,-33,-97,56,25,60,92,-99,25,-72,-47,25,85,114,116,50,-47,-10,-8,110,10,75,11,-84,-121,104,-121,32,13,36,68,-123,-63,-26,-40}, 58), com.pp.gossiphub.Guard.d(new byte[]{-100,-98,48,98,47,25,-17,-61,-22,-128,102,7,11,28,-92,-17,-85,-125,114,126,76,36}, 210))
                            : tr(com.pp.gossiphub.Guard.d(new byte[]{76,109,127,-23,-113,-52,-122,35,12,35,69,-118,0,-33,-8,-5,124,29,114,25,-66,-123,-74,-45,1,-109,50,87,-123,-49,-24,-35,108,13,116,-55,-24,-127,-47,-123,35,36,34,71,-82,63,-34,-5,-42,123,28,103,24,-79,-91,-75,-45,12,82,119,78,47,-50,-21,-61,107,12,119,8,-96,-71,-91,-62,43,66,103,95}, 172), com.pp.gossiphub.Guard.d(new byte[]{-2,-96,-50,88,66,39,5,-22,-61,-94,-126,37,99,34,15,-28,-45,-97,-121,-104,104}, 176)))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-75,-46,28,82,119,119,47,-50,-21,-60,107,12,119,8,-95,-120,-91,-61,4,-126,33,70,106,-2,-102,-41,-101,60,17,56,80,-99,21,-76,-43,5,81,119,104,-18,-117,-30,75,106,15,98,7,-96,-101,-92,-59,17,65,103,64,30,-69,-126,123,-102,63,23,55,80,-85,-44,-12,-19,113,22,103,14,-85,-109}, 85), com.pp.gossiphub.Guard.d(new byte[]{26,28,-78,-10,-79,-126,107,94,108,45,-27,-36,-90,-125}, 84)));
            et.setTextColor(0xFF0F172A);
            et.setTextSize(14f);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(libraryTabActive && currentGameQuery.isEmpty()
                    ? tr(com.pp.gossiphub.Guard.d(new byte[]{-13,-53,-79,-113,121,27,-70,-33,61,87,113,114,-12,-107,-57,-111,55,40,-18,13,-86,-68,-86,-50,15,71,96,75,36,-61,-28,-57,96,56,57,61,90,-115,-38,-2,-7,119,16,125,-44,-13,-108,-44,-112,41,11,45,74,-89,-54,-17,-42,-89,70,99,93,-29,-123,-58,-128,-39,63,93,122,69,-6,-97,-24,-105,49,50,52,85,-94,17,-80,-55,60,77,106,85,-22,-113,-49,-121,32,29,36,68,-123,-63,-26,-9,-98,58,49,59,92,-95,24,-73,-48,57,84,117,76,-15,-106,-48,-114,43,4,-21,10,-81,-115,-89,-63,2,68,101,119,-31,-121,-72,126,-99,58,46,58,94,-109,-41,-16,-44,-76,83,116,65,-16,-119,-15,-115,42,10,42,79,-73,-57,-32,-53,-92,67,100,116,-32,-71,-114,-67,-37,26,90,127,80,-9,-109,-15}, 160), com.pp.gossiphub.Guard.d(new byte[]{-102,-123,121,66,39,22,-78,-30,-92,-128,124,72,108,4,-8,-119,-68,-122,118,5,48,11,-25,-127,-117,-70,-121,61,94,46,14,-19,-41,-71,-42,124,90,115,26,-12,-47,-85,-117,127,12,63,5,-87,-38,-94,-126,96,65,46,66,-32,-128,-45,-73,-98,121,85,41,28,-74}, 216))
                    : tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,33,35,68,-87,-64,-104,-45,-99,58,20,-6,25,-66,-97,-74,-45,42,83,116,95,48,-49,-24,-53,108,13,117,9,-81,-72,-90,-62,3,-125,34,71,-72,-1,-104,-29,-100,61,10,57,95,-102,-42,-13,-18,-77,82,119,101,-17,-120,-3,-116,44,45,-23,8,-95,-128,-91,-61,4,66,103,118,31,-71,-68,-68,-35,50,-103,56,81,-109,-43,-14,-42,114,23,124,15,-88,-109,108,-117,44,17,40,65,-72,-59,-30,-45,98,6,77,63,88,-121,28,-69,-36,12,88,112,123,-11,-110,-31,-110,55,15,47,73,-110,-52,-19,-44,105,14,119,-58,-27,-126,-42,-126,39,16,95,121,124,-4,-99,-14,-103,61,19}, 102), com.pp.gossiphub.Guard.d(new byte[]{75,76,36,92,-6,-44,-74,-116,127,83,39,84,-32,-41,-80,-126,108,70,109,7,-18,-45,-66,-121,117,66,101,11,-15,-126,-94,-116,-102,127,79,124,2,-11,-52,-86,-41,101,80,53,1,-15,-39,-16,-119,103,65,56,14,-8,-121}, 31)));
            es.setTextColor(0xFF64748B);
            es.setTextSize(11.5f);
            es.setGravity(Gravity.CENTER);
            es.setPadding(0, dp(4), 0, dp(12));
            empty.addView(es);

            if (!currentGameQuery.isEmpty()) {
                Button bClr = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{95,120,69,-4,-99,-28,-103,62,7,54,82,-103,-45,-12,-21,-80,79,104,120,-20,-116,-57,-119,46,21,38,67,-69,-61,-27,-2,96,57,0,61,90,-85,26,-71,-34,2,86,115,68,-13,-107,-48,-112,41,6}, 191), com.pp.gossiphub.Guard.d(new byte[]{38,-24,-58,-93,-109,32,76,91,60,14,-8,-46}, 101)), 0xFF475569, 0xFF1E293B, v -> {
                    if (etGameSearch != null) etGameSearch.setText("");
                });
                empty.addView(bClr);
                if (libraryTabActive) empty.addView(space(8));
            }
            if (libraryTabActive) {
                Button bBrowse = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{11,3,-7,-57,-79,-45,-14,-105,-10,-113,41,42,44,77,-100,-55,-17,-26,102,3,108}, 88), com.pp.gossiphub.Guard.d(new byte[]{-7,-88,-106,111,68,51,85,-57,-57,-67,-125,117}, 187)), 0xFF4F46E5, 0xFF7C3AED, v -> switchCatalogFilter(false));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-114,-16,-51}, 191);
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
        ts.setText(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-104,-46,-100,61,61,-7,24,-79,-95,-75,-45,20,82,119,94,-17,-119,-54,-116,45,26,-23,8,-95,-108,-91,-62,61,66,103,103,31,-72,-123,-68,-36,29,89,126,95,-10,-110,-39,-109,52,9,-16,15,-88,-85,-84,-51,34,73,110,85,-26,-125,-47,67,98,7,85,63,88,-83,-36,-3,-60,-71,88,113,94,-11,-109,-44,-110,55,55}, 31), com.pp.gossiphub.Guard.d(new byte[]{16,23,-8,-47,-13,-66,126,83,36,11,-23,-116,41,106,-85,8,4,14,-22,-53,-80,-121,33,65,31,14,17,-3,-43}, 87))));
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

        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-51,-21,-58,-86,73,110,65,-26,-125,-5,-125,36,9,-32,-9,-55,61,120,58,3,-22,-111}, 45), com.pp.gossiphub.Guard.d(new byte[]{-5,-53,78,72,49,20,-90,-11,-88,-126,108}, 204))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-1,-103,-12,-100,60,28,-7,24,-79,-112,-75,-46,44,82,119,88,47,6,126,92,-85,-18,-88,-111,116,15}, 31), com.pp.gossiphub.Guard.d(new byte[]{-103,-7,-56,67,71,60,23,-93,-14,-83,-127,-111}, 170))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,120,9,-82,-103,-90,-61,3,67,100,74,-32,-71,-95,-67,-38,37,90,127,127,-9,-112,-5,84,-69,-2,-72,-106,106,90,36,1,-18,-125}, 140), com.pp.gossiphub.Guard.d(new byte[]{84,94,48,16,-32,-38,-65,-108,48,127,34,12,-30}, 24))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyAuto = makeGradBtn(iconTxt(VectorIcons.ICON_COIN, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-4,114,23,70,15,-88,-123,-84,-51,53,-119,40,65,-109,-59,-30,-36,98,7,104,63,89,-100,-36,-3,-46,-71,-112,-75,-67,116,71,59,82,-66,-112,-127,-113,106,77,47,74,-90,-120,-107,-119,102,79,38,22,-88}, 53), com.pp.gossiphub.Guard.d(new byte[]{-16,-92,-119,47,96,34,27,-85,72,73,74,39,111,43,23,-9,-61,-81,-108,-33,95,72,40,20,-70,-14,-67,-114}, 178))),
                0xFF059669, 0xFF0D9488, v -> {
                    dlg.dismiss();
                    showAutoBuyDialog(g);
                });
        Button btnBuyTg = new Button(this);
        btnBuyTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{91,124,124,-8,-112,-37,-107,50,28,50,87,-82,-49,-24,-52,108,13,100,9,-82,-104,-90,-61,44,-125,34,71,-107,-1,-104,-11,-100,60,55,57,94,-120,-42,-13,-54,115,20,68,16,-88,-93,-83,-54,20,-118,-31,-88,69,74,36,7,-24,-49,-82,-114,-102,103,8,104,82}, 187), com.pp.gossiphub.Guard.d(new byte[]{103,44,12,-11,-63,-36,-86,-35,93,95,55,16,-10,-105,-2,-75,86,95,51,18,-5,-62,-95,-125,105,82,127,93,-95}, 36))));
        btnBuyTg.setTextColor(0xFF0369A1);
        btnBuyTg.setTextSize(12f);
        btnBuyTg.setAllCaps(false);
        btnBuyTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTg.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnBuyTg.setBackground(roundBox(0xFFE0F2FE, 11, 0xFF7DD3FC, 1));
        attachPressAnim(btnBuyTg);
        btnBuyTg.setOnClickListener(v -> openAdminTelegram());
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,49,66,103,94,31,-72,-70,-68,-35,34,89,127,112,-10,-109,-4,-109,53,60,48,73,-74,13,-84,-51,31,73,111,103,38,-59,-30,-27,98,7,91,63,89,-102,3,123,-102,63,55,55,80,-125,-44,-11,-38,113,22,112,-50,-19,-118,-19,-118,47,23,39,64,-83}, 69), com.pp.gossiphub.Guard.d(new byte[]{8,4,-11,-61,-92,-128,122,2,9,1,9,-5,-99,-105,-98,99,6,120,54,-11,-63,-67,-123,115,69,53}, 73))));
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
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-12,-107,-2,-111,54,7,46,74,-127,-53,-20,-50,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84}, 20), com.pp.gossiphub.Guard.d(new byte[]{56,-10,-42,-85,-110}, 123)));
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
        tp.setText(usdTxt + com.pp.gossiphub.Guard.d(new byte[]{-92,-125,-66,-63,32}, 132) + bdtTxt);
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
        licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{14,-32,-45,-53,-127,-102,125,86,63,38,-15,-45}, 98), g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = com.pp.gossiphub.Guard.d(new byte[]{34,-60,-28,-28,-70,72,105,17}, 108).equals(g.accessMode);
            setPill(tvDetModePill, nr ? com.pp.gossiphub.Guard.d(new byte[]{36,-58,-26,-22,-76,74,107,23}, 106) : com.pp.gossiphub.Guard.d(new byte[]{43,-41,-8,-126}, 121),
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        refreshMenuToggleTiles();
        boolean isRh = com.pp.gossiphub.Guard.d(new byte[]{109,81,62,23,-2,-50,-79,-111,99}, 31).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-35,-95,-114,103,78,62,71,-32,-50,-78}, 51).equals(g.pkg);
        boolean isCc = com.pp.gossiphub.Guard.d(new byte[]{-73,-101,115,94,35,12,-4,-40,-91,-104,111,91}, 212).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{23,-4,-33,-1,-94,110,87,10,13,-26,-61,-89,-113,41,101,45,5,-20,-47,-126,-110,-118,119,78,57,9}, 116).equals(g.pkg);
        boolean isCmt = com.pp.gossiphub.Guard.d(new byte[]{-27,-41,-67,-109,118,78,45,54,16,-8,-50}, 134).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,99,84,63,31,-17,-37,-79,-109,103,66,106,0,-16,-40,-80,-85,-111,112,85,53,31,-21}, 146).equals(g.pkg);
        boolean isPj = com.pp.gossiphub.Guard.d(new byte[]{65,57,1,-28,-52,-95}, 49).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,49,9,17,-80,-41,-67,-106}, 197).equals(g.pkg);
        boolean isDd = com.pp.gossiphub.Guard.d(new byte[]{-30,-41,-91,-124,109,79,36,48,9,-13}, 134).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{61,18,-15,-107,-67,-104,117,82,120,17,-26,-46,-75,-98,126,75,33,26,-30}, 94).equals(g.pkg);
        boolean isWh = com.pp.gossiphub.Guard.d(new byte[]{43,26,-20,-36,-80,-104,122,81}, 92).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{53,26,-7,-99,-77,-97,116,1,47,20,-31,-123,-67,-123,123}, 86).equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            CharSequence[] lines;
            if (isRh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-3,119,16,74,20,-76,-71,113,-112,41,59,45,75,-108,-54,-18,-17,103,0,109,4,-91,-102,97,-128,-39,13,-99,60,93,-86,-39,-2,-30,118,18,83,19,-76,-82,127,-113,40,40,44,76,-121,-55,-18,-56,102,3,122,3,-92,-113,-96,-8,-11,-67,92,125,125,-7,-98,-1,-106,51,40,51,85,-106,-48,-23,-5,109,11,70,10,-81,-73}, 58), com.pp.gossiphub.Guard.d(new byte[]{-107,-122,102,94,112,44,-31,-60,-94,-104,42,15,104,53,-23,-58,-81,-122,118,82,96,112,94,-36,-47,-74,-107,57,122,56,25,-26,-64}, 212))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,80,-25,-127,-56,-124,37,12,33,70,65,-2,-101,-20,-101,61,52,56,81,-119,21,-76,-43,42,81,119,98,-18,-117,-45,-117,45,46,40,65,-102,5,107,67,98,7,114,63,89,-102,-36,-3,-41,121,31,80,22,-77,-122,115,-110,55,28,47,72,-77,-52,-19,-19,105,14,109,6,-93,-102,-93,-60,57,-128,-105,-110,-117,50,27,-70,-34,63,-102,54,82,-68,-45,-11,-38,112,8,104,-60}, 170), com.pp.gossiphub.Guard.d(new byte[]{-2,-95,-118,120,93,104,52,-14,-60,-93,-122,34,14,96,19,27,-21,-39,-73,-38,91,65,39,23,-26,-57,-13,-38,93,70,97,78,-68,78,75,121,59,29,119,79}, 173))),
                    iconTxt(VectorIcons.ICON_ROCKET, 0xFFE11D48, tr(com.pp.gossiphub.Guard.d(new byte[]{-70,-33,29,87,112,106,-12,-108,-39,92,112,9,101,13,-86,-107,-86,-50,23,71,96,91,-28,-123,-14,65,96,57,45,-3,28,-67,-126,-71,-33,26,86,115,94,-13,-108,-18,-112,41,15,-19,12,-83,-65,-87,-50,47,70,98,105,-29,-124,-34,-128,-40,19,93,122,75,-6,-98,-45,-105,48,7,-12,-37,65,80,54,10,-95,-21,-83,-104,126,6,28,18,-12,-57,-85,-54}, 90), com.pp.gossiphub.Guard.d(new byte[]{-32,-75,-85,-111,48,122,50,8,-4,-104,-15,-42,70,68,54,23,-11,-112,-100,-117,97,73,40,30,-26,-38,-25,-50,86,69,37,7,-82,-26,-34,-83,-119,51,111,47,11,-6,-40,-1}, 161)))
                };
            } else if (isCc) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-125,36,36,32,121,97,-3,-101,-48,90,121,30,66,22,-78,-85,-77,-43,22,80,105,70,45,-52,-19,-7,-87,72,97,115,-27,-125,-50,-126,39,15,95,120,67,-4,-99,-20,89,120,17,122,21,-77,-78,-78,-41,40,79,105,96,-20,-115,-43,-119,46,25,38,67,-76}, 99), com.pp.gossiphub.Guard.d(new byte[]{1,42,10,-14,-100,-104,-107,112,86,36,86,-77,-108,-112,-109,98,88,111,39,-29,-58,-82,-119,125,71,53}, 64))),
                    iconTxt(VectorIcons.ICON_FUEL, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-10,111,8,101,12,-83,-104,-87,-50,56,70,99,74,-29,-124,-2,-128,-39,1,93,123,124,-6,-97,-7,87,118,19,127,19,-75,-80,-80,-56,17,77,107,108,-22,-113,-6,71,102,3,118,3,-92,-76,96,-65,-40,14,-100,59,92,-75,-40,-16,-9,117,18,107,18,-74,-67,-81,-56,18}, 50), com.pp.gossiphub.Guard.d(new byte[]{28,6,-21,-49,-88,-115,119,71,37,64,57,-21,-40,-80,-37,86,86,59,28,-74,-109,-12,-96,113,94,34,10,-82,-17,-93,-124,121,93}, 73))),
                    iconTxt(VectorIcons.ICON_CAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,2,57,95,-102,-42,-13,-38,115,20,111,16,-87,-98,-83,-53,6,74,111,119,39,-58,-29,-42,99,5,70,0,89,-77,-35,-5,-4,122,31,106,-41,-10,-109,-8,-109,52,15,48,73,-119,-51,-22,-63,106,15,118,7,-96,-99,100,75,-50,-41,-18,-1,30,-70,-101,118,-102,62,31,55,81,-77,-44,-12,-44,-72,-112,-28,-50,-19,-118,-50,-118,47,55,39,65,-114,9,-93,-60,32,64,24,83,29,-70,-117,-70,-33,38,87,112,114,-12,-107,-1}, 124), com.pp.gossiphub.Guard.d(new byte[]{56,-25,-56,-70,-109,38,105,33,21,-25,-51,-32,-99,-121,109,93,40,9,-71,-112,-101,-128,59,20,98,-112,17,35,-2,-34,61,5,107,65,-87,-23,-78,-110,106,9,7,16,-24,-42,-38}, 107)))
                };
            } else if (isCmt) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{44,77,-113,-55,-18,-8,102,2,79,-61,-30,-121,-18,-65,-40,35,92,125,125,-7,-98,-1,-106,51,10,51,84,-95,16,-81,-56,24,76,108,117,-23,-113,-64,-122,35,12,35,68,-71,0,-33,-8,-18,-68,91,124,101,-8,-112,-47,-107,50,29,50,87,-88}, 204), com.pp.gossiphub.Guard.d(new byte[]{19,4,-28,-64,-18,-96,101,69,47,27,-88,-28,-87,-116,106,80,98,71,-96,-36,-52,-92,-116,111,85,121,63,-14,-37,-90}, 82))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{46,75,-90,-53,-20,-41,104,1,85,5,-93,-68,-94,-57,62,127,24,109,-36,-5,-100,-31,-104,49,8,53,82,-93,-46,-10,-3,111,8,81,-52,-21,-116,-27,-120,32,39,37,66,-69,-62,-26,-19,-97,56,34,-4,27,-68,-86,120,-105,48,30,52,84,-109,-47,-10,-35,-82,77,106,71,-22,-114,-55,-121,32,29,36,68,-113,-63,-26,-64}, 206), com.pp.gossiphub.Guard.d(new byte[]{-4,-92,-99,108,90,103,53,-16,-42,-92,-121,33,98,80,49,14,-24,-101,-4,-39,41,26,2,20,-28,-109,-112,-98,127,92,58,77,-51,-57,-90}, 172))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-73,-50,-22,-31,107,12,103,8,-95,-104,-91,-62,51,66,102,109,31,-72,-94,124,-101,60,11,56,80,-111,-43,-14,-34,114,22,87,15,-88,-97,108,-117,44,5,40,65,-72,-59,-30,-28,98,7,106,63,88,-93,-36,-3,-62,-71,-112,-101,-128,59,20,-77,-43,54,-99,47,73,-91,-52,-20,-52,105,15,97,-49,37,15,99,-126,39,37,95,120,98,-4,-100,-47,84,120,17,73,21,-77,-66,-78,-41,63,79,104,83,-20,-115,-32}, 209), com.pp.gossiphub.Guard.d(new byte[]{106,53,22,-28,-63,-12,-65,119,71,53,3,-82,-17,-75,-101,107,90,59,71,-82,-23,-78,-51,34,16,-94,-33,-19,-81,-116,-21,-45,57,19,119,55,-32,-64,-68,-33,69,81,63}, 57)))
                };
            } else if (isPj) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{49,86,-118,-50,-21,-13,107,13,66,-56,-25,-128,-48,-124,36,61,33,71,120,-2,-101,-12,91,122,31,75,-41,-10,-109,-8,-109,53,48,48,73,-74,-51,-21,-26,106,15,87,7,-96,-101,-92,-59,50,-127,32,121,121,-3,-102,-13,-102,63,36,55,81,-110,-44,-11,-25,113,23,66,14,-85,-77,-85,-52,57}, 209), com.pp.gossiphub.Guard.d(new byte[]{44,-7,-33,-91,-55,75,72,47,11,-9,-125,-28,-63,66,112,81,46,8,-2,-56,-86,-40,94,88,63,17,-16,-58,-66,-126}, 109))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-122,35,34,35,68,-87,-64,-103,-20,-99,58,4,58,95,-74,-41,-16,-54,116,21,77,17,-73,-88,-82,-53,45,-117,42,79,-94,-57,-32,-38,100,5,106,1,-90,-89,30,114,92,123,28,107,24,-79,-120,-75,-46,20,82,119,93,-17,-120,-11,76,107,12,123,8,-95,-77}, 102), com.pp.gossiphub.Guard.d(new byte[]{-44,-54,-84,-110,32,48,30,17,21,-19,-33,-86,-40,85,89,58,7,-25,-110,-9,-48,67,65,46,7,-85,-4,-88,-124,114,67}, 132))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{122,31,96,23,-79,-72,-76,-43,60,81,118,81,-18,-117,-4,-117,45,36,40,65,-103,5,-92,-59,58,65,103,82,30,-69,-93,-69,-35,30,88,113,106,53,-44,-11,-34,113,22,113,14,-85,-85,-85,-52,35,72,97,88,-27,-126,-5,66,-87,-20,-55,-16,-35,-4,-100,-3,84,120,16,126,21,-77,-104,-78,-42,54,-122,-18,-58,44,-53,-20,-20,104,1,89,5,-93,-88,111,-127,38,0,94,122,113,-5,-100,-10,-104,49,8,53,82,-71}, 154), com.pp.gossiphub.Guard.d(new byte[]{-121,-98,115,67,36,79,-35,-39,-83,-116,111,9,10,30,-10,-60,-73,-112,34,9,12,41,80,-67,-115,57,122,-118,10,98,70,-68,-108,-8,-46,80,69,59,1,-96,-8,-86,-102}, 212)))
                };
            } else if (isDd) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,79,9,-82,-72,-90,-62,15,-125,34,71,-107,-1,-103,-62,-100,60,61,57,94,-65,-42,-13,-52,-77,82,119,99,47,-50,-21,-16,107,13,78,8,-95,-120,-91,-62,59,-126,33,70,120,-2,-101,-12,-101,60,37,56,80,-111,-43,-14,-26,114,22,93,15,-88,-78,-84,-51,58}, 140), com.pp.gossiphub.Guard.d(new byte[]{-48,-59,-69,-127,45,111,36,3,-25,-37,-25,-64,37,99,38,15,-14,-128,-10,-80,-105,121,88,46,22,-22}, 145))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-109,52,55,48,73,-90,-51,-22,-39,106,15,119,7,-96,-117,-92,-59,61,65,102,64,30,-70,-69,-69,-36,56,-104,55,80,-83,-44,-12,-1,113,22,80,14,-86,-95,-85,-52,38,72,97,88,-27,-126,-19,-126,39,31,95,120,85,-4,-99,-28,89,120,17,122,21,-77,-78,-78,-41,40,79,105,96,-20,-115,-43,73,104,1,85,-59,-28,-123,-17,-127,39,18,94,123,83,-5,-100,-25,-104,49,4,53,83,-110,18,-79,-42,61,78,107,121}, 115), com.pp.gossiphub.Guard.d(new byte[]{-126,-124,110,67,36,2,-22,-118,-117,-121,104,85,49,68,-91,-126,-115,-113,-100,117,29,10,26,-10,-52,-67}, 209))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-55,-18,-33,102,2,73,3,-92,-113,-96,-7,-64,125,26,107,26,-66,-75,-73,-48,10,-108,51,84,-87,-48,-24,-29,109,10,84,10,-82,-81,-89,-64,25,-124,35,68,-83,-64,-103,-32,-99,58,60,58,95,-78,-41,-16,-53,116,21,106,-47,56,99,56,67,-84,75,109,78,37,-57,-31,-51,100,4,105,1,-89,-71,23,125,87,-69,90,127,125,-9,-112,-54,-108,52,57,-4,16,-87,-79,-83,-53,6,74,111,71,-25,-128,-5,-124,37,8}, 41), com.pp.gossiphub.Guard.d(new byte[]{-60,-37,-76,-122,103,18,2,4,-18,-55,-88,-52,73,83,57,9,-12,-43,-27,-52,79,84,111,64,78,124,61,79,-55,47,9,113,87,-67,-107,-107,-122,102,94,125,59,-17,-35}, 151)))
                };
            } else if (isWh) {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_COIN, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-113,40,40,44,77,-107,-55,-17,-20,-90,69,98,118,-30,-122,-33,-65,-39,26,92,125,82,57,-40,-15,-27,-75,84,117,110,-15,-105,-56,-114,43,2,43,76,-79,8,-89,-64,2,68,101,74,-31,-122,-93,-66,-38,27,91,124,108,-8,-112,-37,-107,50,44,50,87,-96}, 111), com.pp.gossiphub.Guard.d(new byte[]{41,-14,-46,-86,-60,64,77,40,14,12,-66,-101,-4,-68,127,84,43,87,-33,-37,-66,-106,113,69,63,29}, 104))),
                    iconTxt(VectorIcons.ICON_BOLT, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-54,-17,-18,103,0,109,4,-91,-112,-95,-58,-64,126,27,114,27,-68,-122,-72,-47,9,85,115,116,-14,-105,-15,79,110,11,67,11,-84,-127,-88,-63,56,69,98,83,-30,-122,-51,-65,-40,1,92,125,69,57,-40,-15,-38,117,19,82,18,-73,-120,-81,-55,0,76,109,117,41,-56,-31,-11,-91,68,101,79,-31,-121,-78,-66,-37,51,91,124,71,-8,-111,-28,-107,51,50,-14,17,-74,-99,-82,-53,25}, 42), com.pp.gossiphub.Guard.d(new byte[]{-120,-126,110,88,46,17,-89,-28,-86,-117,112,86,97,70,95,-46,-46,-65,-112,58,111,57,27,-29,-48}, 205))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,61,2,57,95,-102,-42,-13,-38,115,20,111,16,-87,-98,-83,-53,6,74,111,119,39,-58,-29,-9,99,5,94,0,88,-103,-35,-6,-42,-70,89,126,91,-10,-109,-22,-109,52,54,48,73,-92,-51,-22,-43,106,15,112,-57,46,105,50,77,-94,65,103,120,-45,-3,-101,-13,-102,62,19,55,81,-77,29,115,89,-79,80,105,107,-19,-118,-44,-118,46,35,-22,6,-93,-69,-93,-59,12,64,25,113,29,-70,-123,-70,-33,50}, 124), com.pp.gossiphub.Guard.d(new byte[]{119,46,3,-13,-44,-97,-119,-100,106,94,122,59,-31,-57,-73,-122,103,19,122,61,-26,-127,-18,-36,-18,-85,-39,91,-67,-105,-17,-59,47,3,3,20,-12,-16,-109,-119,-99,107}, 36)))
                };
            } else {
                lines = new CharSequence[] {
                    iconTxt(VectorIcons.ICON_BOLT, 0xFFEA580C, tr(com.pp.gossiphub.Guard.d(new byte[]{-79,-42,0,78,107,68,-21,-116,-9,-120,33,22,37,67,-114,-62,-25,-4,-97,56,2,-16,-37,-6,-97,-51,-105,49,42,52,84,-107,-47,-10,-57,110,11,116,-53,-22,-113,-37,71,102,3,81,3,-92,-97,-96,-7,-58,125,27,86,26,-65,-89,-73,-48,59,-108,51,84,-115,-48,-24,-23,109,10,101,10,-81,-112,103,-122,35,33,35,68,-98,-64,-104,-43,93,124,29,93,25,-66,-97,-74,-45,8,83,117,118,-16,-119,-37,-115,43,38,42,79,-105}, 81), com.pp.gossiphub.Guard.d(new byte[]{-36,-55,-81,-107,57,125,57,19,-25,-45,-86,-34,49,115,32,7,-29,-33,-21,-52,41,107,50,21,-15,-53,-82,-62,70,69,82,45,93,-43,-43,-80,-100,123,67,57,7}, 157))),
                    iconTxt(VectorIcons.ICON_LEVEL, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{-59,-30,-37,98,6,77,63,88,-77,-36,-3,-60,121,30,103,22,-78,-71,-77,-44,14,-112,47,72,-65,-52,-20,-19,105,14,106,6,-94,-93,-93,-60,51,-128,95,120,81,-4,-99,-28,-103,62,48,54,83,-66,-45,-12,-49,112,9,118,-51,36,103,60,71,-88,71,97,66,41,-61,-27,-55,96,56,24,61,91,-67,26,-71,-34,57,86,114,121,-13,-108,-2,-112,41,16,45,74,-98,-54,-18,-27,103,0,125,-60,-29,-124,-44,-128,-40,19,93,122,84,-6,-97,-26,-105,48,31,-3}, 37), com.pp.gossiphub.Guard.d(new byte[]{50,-19,-2,-52,-87,-36,87,95,47,29,-5,-106,-105,-115,99,83,34,3,-81,-122,-127,-102,37,10,120,-118,7,53,-9,-44,51,2,12,1,7,-66,-2,-67,-117,51}, 97))),
                    iconTxt(VectorIcons.ICON_AI_PLAY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-127,-106,-34,92,73,47,21,-71,-24,-69,-105,108,20,-77,-44,2,-112,47,72,-75,-52,-20,-25,105,14,109,6,-93,-101,-93,-60,32,-128,95,120,104,-4,-99,-14,-103,63,58,54,83,-117,-45,-11,-4,112,9,126,13,-85,-96,-86,-49,58}, 192), com.pp.gossiphub.Guard.d(new byte[]{-116,-91,43,107,60,28,-24,-122,-107,-120,98,91,97,70,95,-51,-51,-71,-98,126,25,27,24,-8,-63,-90,-100,126}, 205)))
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
            tvGuideHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{54,83,-72,-45,-11,-4,112,9,97,13,-86,-121,-86,-49,49,71,96,91,-28,-123,-14,-127,39,24,94,123,76,59,-38,-1,-48,119,16,106,20,-76,-83,-79,-42,33}, 214), com.pp.gossiphub.Guard.d(new byte[]{-53,-51,-74,-64,-117,113,29,9,8,-1}, 131))));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-48,-24,-55,-93,-116,-20,-90,104,93,41,5,-19,-124,-111,-115,98,75,90,42,93,-44,-46,-82,-39,51,23,25,5,-15,-35,-14,-95,113,65,43,1,-85,-117,42,79,-110,-57,-32,-37,100,5,104,1,-90,-83,-34,-6,-5,-69,90,127,111,-9,-111,-46,-108,53,28,49,87,-120,-50,-21,-36,-85,74,111,123,-25,-128,-17,-124,37,18,-31,-80,-81,62,-35,-6,-41,122,31,102,23,-80,-103,-76,-43,32,-111,48,73,-108,-51,-22,-39,106,14,79,-57,-26,-125,-62,-125,36,25,32,121,82,-3,-101,-36,90,121,30,68,-42,-11,-110,-42,-110,55,47,47,73,-122,1,-85,-52,49,72,97,89,-27,-126,-38,-126,38,45,95,120,104,60,-37,-4,-64,120,17,122,21,-77,-76,-78,-44,52,-91}, 48) +
                        com.pp.gossiphub.Guard.d(new byte[]{-83,-53,35,-124,-23,-85,104,79,43,23,-93,66,103,76,31,-72,-125,124,41,-11,-38,-77,-110,98,70,116,-109,52,16,48,72,-125,-51,-22,-37,106,15,98,7,-96,-124,-92,-59,60,65,102,86,30,-69,-108,123,-102,63,29,55,81,-110,-44,-11,-25,113,23,72,-50,-19,-118,-25,-118,46,47,39,64,-98,-60,-28,-27,-95,64,25,89,29,-70,-95,-70,-34,21,87,112,110,-12,-107,-20,-111,54,1,46,75,-88,-53,-19,-30,-88,71,96,93,-28,-123,-64,-127,38,9,94,122,113,-5,-100,-10,-104,49,8,-11,20,-75,-108,-79,-42,48,78,106,115,-21,-115,-50,72,-58,-42,-75,-120,122,2,-95,-58,-45,126,27,98,-37,86,86,59,28,-74,-29,-75,-97,103,84,112,-113,40,11,44,77,-75,-55,-18,-49,102,0,96,-23}, 77) +
                        com.pp.gossiphub.Guard.d(new byte[]{82,118,89,33,14,106,63,-1,-53,-82,-115,32,6,-91,-62,6,66,103,74,31,-72,-117,-68,-35,50,-103,56,81,-80,-43,-14,-52,114,22,79,15,-87,-86,108,-117,44,1,40,65,-72,5,-92,-59,20,65,103,88,30,-69,-114,-69,-35,30,88,113,113,53,-44,-11,-25,113,22,113,14,-85,-75,-85,-51,4,72,97,115,-27,-125,-50,-126,39,23,95,120,66,-4,-99,-2,89,120,17,110,21,-77,-66,-78,-41,15,79,105,106,-20,-115,-42,73,-96,71,96,75,-28,-124,-49,-127,38,48,94,123,66,-5,-100,-52,-104,48,59,53,82,-85,18,-79,-41,39,78,106,71,-21,-115,-17,65,-89,70,99,98,-29,-124,-23,-128,-39,44,93,122,110,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38,-116}, 178),
                        com.pp.gossiphub.Guard.d(new byte[]{109,85,-70,-19,-71,-121,54,18,24,18,-25,-33,-77,-121,46,127,35,8,-31,-52,-68,-57,78,76,48,67,-87,-127,-113,-81,-101,115,28,11,27,-9,-35,-69,-47,53,-42,-45,-26,-79,-64,-82,-128,104,64,107,11,-4,-36,-88,-53,118,93,45,1,-14,-128,-56,-73,-119,116,27,46,17,-3,-105,-79,-108,121,86,124,123}, 92) +
                        com.pp.gossiphub.Guard.d(new byte[]{-70,-119,-26,-75,109,64,41,65,-61,-16,-41,-77,-113,59,85,43,88,-59,-39,-74,-97,118,70,34,80,-23,-36,-94,-127,43,78,59,7,-9,-62,-86,-109,109,14,97,5,17,-22,-40,-82,-37,108,88,52,2,-13,-107,-75,-99,118,17,36,14,-2,-115,-115,-101,122,69,49,71,-23,-41,-28,-81,109,66,43,127,40,-4,-48,-82,-97,55,50}, 136) +
                        com.pp.gossiphub.Guard.d(new byte[]{-67,-125,-20,-72,111,69,45,4,-14,-123,-29,-80,118,64,39,58,89,-67,-43,-75,-38,125,74,56,6,-15,-37,-92,-100,49,68,32,78,-17,-43,-69,-117,122,91,103,21,-15,-59,-92,-121,114,0,92,50,24,-3,-43,-74,-128,56,31,35,5,-76,-57,-67,-47,125,78,54,77,-64,-35,-28,-55,58,18,118,76,-91}, 142)
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{82,118,87,33,14,106,32,-22,-33,-89,-117,111,6,6,12,-30,-51,-78,-64,-68,108,72,53,8,-1,-53,-8,-36,54,122,36,22,-4,-111,-128,-114,96,72,32,76,-86,73,110,125,-26,-125,-6,-125,36,11,32,121,76,-3,-101,-36,90,121,30,64,22,-78,-77,-77,-44,63,80,104,105,-19,-118,-5,74,105,14,84,6,-93,-114,-93,-60,49,-128,-17,-114,-35,-4,-99,-10,-103,62,9,54,83,-72,-45,-12,-61,-80,79,104,119,-20,-115,-8,-119,47,32,-26,5,-94,-91,-94,-57,56,127,24,113,28,-68,-67,121,-104,49,37,-11,20,-75,-73,-79,-42,16,78,106,103,38,-54,-17,-48,103,0,122,4,-91,-69,-95,-57,-14,126,27,73,-37,-6,-97,-31,-105,48,25,52,84,-107,-47,-11,-53,-124}, 178) +
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-52,-83,-126,-126,-113,-106,112,78,124,84,-70,-1,-83,-110,122,21,123,83,-48,-34,-65,-100,122,13,-84,-51,38,73,111,96,-26,-125,-33,-125,37,38,-32,63,88,-102,-36,-3,-32,121,31,90,22,-77,-81,-77,-44,47,80,105,64,-19,-118,-17,-118,46,35,-25,6,-93,-100,-93,-60,3,64,25,72,29,-69,-74,-70,-33,55,87,112,75,52,-45,-12,-61,112,9,113,13,-86,-67,-86,-50,15,-121,-121,-107,116,79,59,65,96,57,59,61,90,-66,-38,-1,-44,119,16,107,-44,52,112,62,31,-4,-38,-19,-83,103,70,110,72,103,0,99,4,-91,-99,-95,-58,-41,126,24,120,-15}, 38) +
                        com.pp.gossiphub.Guard.d(new byte[]{93,123,82,52,25,127,59,-13,-61,-79,-97,53,17,-80,-55,11,77,106,65,-22,-113,-2,-121,32,13,-28,3,-92,-121,-96,-7,-63,125,27,68,26,-66,-65,119,-106,51,6,51,85,-106,-48,-23,-61,109,11,76,10,-81,-102,103,-122,35,34,35,68,-87,-64,-103,-20,-99,58,46,-6,25,-66,-94,-74,-45,36,83,117,112,-16,-119,-26,77,108,13,69,9,-82,-117,-90,-61,6,-125,-27,-96,117,107,81,112,56,-23,-45,-81,-99,48,22,-75,-46,63,82,118,125,-17,-120,-30,-116,45,6,41,78,-66,-58,-29,-38,99,4,113,-64,31,-72,-88,-68,-35,42,89,127,118,-10,-109,-4,82}, 189),
                        com.pp.gossiphub.Guard.d(new byte[]{-69,-121,-24,-77,103,85,100,68,-50,-64,-75,-79,-99,117,28,24,18,-8,-41,-92,-42,86,70,38,27,-30,-43,-67,-50,38,12,4,26,-20,-58,-25,-74,100,74,38,14,-90,-128,93,94,105,60,90,47,13,-9,-102,-91,-116,122,80,33,81,-15,-38,-70,-126,97,74,62,0,-21,-58,-86,-119,125,13,72}, 138) +
                        com.pp.gossiphub.Guard.d(new byte[]{-3,-64,45,124,34,9,-30,-120,-124,-119,108,74,48,66,-82,-128,-7,-85,-104,112,27,117,89,-38,-40,-71,-122,96,19,59,31,-80,-53,-68,-126,124,79,37,30,-26,-121,-89,-117,96,3,54,0,-16,-65,-1,-83,-116,119,67,121,23,-27,-106,-105,-101,124,65,37,80,-50,-62,-95,-62,1}, 207) +
                        com.pp.gossiphub.Guard.d(new byte[]{79,-75,-102,-116,-117,114,22,114,56,-10,-60,-76,-100,40,14,43,3,-7,-118,-123,-115,113,67,41,68,-63,-37,-79,-127,-116,109,29,116,54,-5,-63,-8,-69,96,27,116,66,-94,-127,-7,-49,40,13,56,4,-19,-50,-92,-126,38,100,49,23,-19,-116,-124,-83,-105,107,89,122}, 124)
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-34,-6,-37,-75,-102,-2,-76,118,67,59,23,-5,-110,-110,-126,118,94,57,3,-85,-25,-96,-122,98,84,101,48,-6,-63,-82,-113,-111,62,22,124,52,-22,-36,-74,-41,70,84,58,22,-2,-106,-16,15,-88,-73,-84,-51,52,73,110,77,-26,-125,-10,-125,37,38,-32,63,88,-118,-36,-4,-3,121,30,121,22,-78,-77,-77,-44,33,-112,47,72,-98,-52,-19,-64,105,14,119,-58,-27,-126,-17,-126,39,30,95,120,81,-4,-99,-24,89,120,17,80,21,-78,-117,-78,-41,60,79,105,106,44,-53,-20,-6,-88,71,96,96,-28,-123,-35,-127,39,20,-109,61,90,-93,-38,-1,-57,119,16,76,20,-76,-65,-79,-42,26,-114,45,74,-78,-54,-17,-60,103,1,66,4,-90,-122,75}, 62) +
                        com.pp.gossiphub.Guard.d(new byte[]{-105,49,29,-6,-45,81,94,57,1,-3,-115,-29,-53,89,92,58,0,-29,-123,-21,-61,69,68,45,44,94,125,26,119,26,-66,-65,-73,-48,14,84,116,117,49,-48,-23,-23,109,10,81,10,-82,-91,-89,-64,30,68,101,92,-31,-122,-111,-66,-37,56,91,125,114,56,-41,-16,-51,116,21,80,17,-74,-71,-82,-54,1,75,108,70,-24,-127,-8,69,100,5,100,1,-90,-96,-34,-6,-29,123,29,94,-40,86,70,37,24,-22,-110,49,86,-93,-50,-21,-46,-85,-26,-90,-117,108,6,19,5,-17,-41,-92,-64,31,-72,-101,-68,-35,37,89,126,95,-10,-112,-16,121}, 119) +
                        com.pp.gossiphub.Guard.d(new byte[]{-44,-12,-37,-65,-112,-24,-94,104,90,46,6,-82,-120,39,64,-93,-60,-27,-35,97,7,32,62,90,-101,27,-70,-33,42,87,113,114,-12,-107,-1,-111,55,40,46,75,-66,11,-86,-49,14,71,96,77,-28,-123,-16,-127,38,10,-98,-11,28,-67,-108,-71,-33,26,86,115,91,-13,-108,-17,-112,41,59,45,75,-122,-54,-17,-48,-89,70,98,76,-29,-123,-25,-128,-40,56,-108,-4,27,-68,-86,120,80,-41,-64,-96,-100,63,101,49,31,-87,-115,44,77,-78,-55,-17,-22,102,3,110,3,-92,-98,-96,-7,-33,-67,92,125,111,-7,-98,-1,-106,50,57,51,84,-114,-48,-24,-29,109,10,123,10,-82,-93,-89,-64,55,-124,35,68,-108,-64,-103,-18,-99,59,58,58,95,-80,22}, 52),
                        com.pp.gossiphub.Guard.d(new byte[]{25,105,70,-47,-59,-77,-62,38,108,94,43,19,-1,-45,-6,-70,106,78,38,1,-5,-109,-97,-104,126,74,60,77,-40,-46,-87,-122,103,73,102,78,-92,-20,-78,-124,110,63,110,60,18,-2,-42,-2,-40,99,89,117,21,-26,-58,-66,-35,108,65,35,2,-18,-55,-67,-58,13}, 40) +
                        com.pp.gossiphub.Guard.d(new byte[]{14,117,90,-55,-47,-76,-99,53,119,60,27,-1,-61,-17,-63,45,127,62,24,-18,-51,-25,-55,37,99,38,15,-14,-128,-42,-80,-35,120,73,53,9,-4,-40,-95,-101,52,82,60,21,-80,-37,-81,-99,44,106,58,25,-28,-34,-26,-118,118,3,14,14,-29,-12,-98,-117,-99,119,79,60,86,-99}, 60) +
                        com.pp.gossiphub.Guard.d(new byte[]{-116,-16,-35,73,72,63,89,-65,-5,-77,-125,113,95,117,81,-10,-64,-68,-51,64,78,60,12,-28,-121,-124,-100,116,66,49,18,-96,-73,-13,-68,-124,59,118,47,86,-73,-124,-27,-60,58,18,119,80,-36,-34,-88,-119,111,10,26,13,-21,-61,-90,-112,108,80,96}, 191)
                ));
            } else if (isPj) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{77,107,76,36,9,111,43,-25,-48,-86,-128,106,1,16,54,16,-67,-10,-70,-105,57,19,119,57,-27,-47,-67,-46,65,81,33,11,-31,-117,-21,10,-81,-78,-89,-64,59,68,101,72,-31,-122,-115,-66,-38,27,-101,58,95,-113,-41,-15,-14,116,21,124,17,-73,-88,-82,-53,60,-117,42,79,-101,-57,-32,-49,100,5,114,-63,-32,-71,-110,-67,-38,37,90,127,84,-9,-112,-25,84,115,20,87,16,-87,-106,-83,-54,39,74,110,111,39,-58,-29,-9,-93,66,103,101,31,-72,-94,-68,-36,17,-108,56,81,-82,-43,-14,-52,114,23,73,15,-87,-96,-84,-51,31,-119,40,65,-65,-59,-30,-49,98,6,71,63,91,-71,54}, 173) +
                        com.pp.gossiphub.Guard.d(new byte[]{70,98,76,45,2,2,15,22,-16,-50,-4,-44,58,105,49,25,-27,-107,-5,-45,80,94,63,28,-6,-56,-66,-104,42,-55,-18,-53,102,2,67,3,-92,-70,-96,-8,-7,-67,92,125,125,-7,-98,-51,-106,50,57,51,84,-118,-48,-23,-48,109,10,101,10,-81,-116,-89,-63,14,-124,35,68,-71,-64,-103,-36,-99,58,45,58,94,-107,-41,-16,-38,116,21,108,-47,-16,-119,-24,-115,42,20,42,78,-105,-57,-31,-30,-92,-30,-78,-111,108,102,30,-67,-38,55,90,127,70,55,122,58,23,-8,-110,-121,-111,99,91,40,76,107,12,111,8,-95,-103,-91,-62,43,66,100,68,-11}, 166) +
                        com.pp.gossiphub.Guard.d(new byte[]{-113,41,4,-30,-53,45,122,60,6,-31,-64,-29,-61,-30,-121,-26,-65,-40,34,92,124,101,-7,-97,-48,86,117,18,107,18,-74,-67,-81,-56,18,76,108,109,-23,-114,-37,70,101,2,69,2,-89,-120,-33,-8,-49,124,29,79,-39,48,-41,-16,-37,116,20,95,17,-74,-128,-82,-53,50,75,108,124,-24,-128,-53,-123,34,27,-30,1,-89,-73,-34,-6,-41,123,29,127,-47,55,-42,-13,-25,-77,-107,-112,-123,123,65,96,56,-22,-38,-18,-56,-25,-128,-3,-124,36,47,33,70,85,-2,-101,-29,-101,60,24,-8,23,-80,-96,-76,-43,58,81,119,98,-18,-117,-45,-117,45,36,40,65,-74,-59,-29,-24,98,7,114,-1,30,-69,-87,-69,-36,41,88,112,119,-11,-110,-5,83}, 111),
                        com.pp.gossiphub.Guard.d(new byte[]{43,23,120,35,-9,-59,-12,-44,94,80,37,1,-19,-59,-20,-69,99,71,104,45,-25,-56,-28,-56,34,110,48,58,16,-67,-20,-70,-108,124,84,112,86,-31,-37,-13,-109,100,68,32,67,-18,-61,-91,-124,108,75,51,72,-113}, 26) +
                        com.pp.gossiphub.Guard.d(new byte[]{109,80,-67,-20,-78,-103,114,24,20,25,-4,-38,-96,-46,62,16,31,7,-29,-33,-21,-59,41,106,40,9,-10,-48,-90,-112,114,0,86,48,93,-8,-55,-75,-119,124,88,33,27,-76,-46,-68,-107,48,91,47,29,-84,-22,-70,-103,100,94,102,10,-10,-125,-114,-114,99,116,30,11,29,-9,-49,-68,-42,29}, 95) +
                        com.pp.gossiphub.Guard.d(new byte[]{70,-70,-109,-121,-126,117,15,105,62,-8,-54,-83,-116,47,7,32,10,-10,-125,-111,-107,97,120,91,125,62,-30,-54,-72,-117,100,22,125,57,-14,-54,-15,-68,121,0,109,94,-66,-102,-32,-56,33,6,4,17,-9,-51,-20,-76,-98,110,29,15,11,-1,-36,-68,-42}, 117)
                ));
            } else if (isDd) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{121,31,112,-40,53,19,31,19,-28,-34,-84,-122,45,104,57,11,-18,-57,-87,-58,65,75,52,12,-95,-117,-97,-111,-115,121,85,122,41,-7,-39,-77,-103,51,19,-78,-41,10,79,104,83,-20,-115,-32,-119,46,21,38,66,-125,3,-94,-57,23,127,25,90,28,-67,-108,-71,-33,16,86,115,68,51,-46,-9,-29,111,8,103,12,-83,-102,105,-120,33,10,37,66,-67,-62,-25,-52,-97,56,15,-4,27,-68,-65,-72,-47,46,85,114,95,-14,-106,-41,79,110,11,95,-53,-22,-113,-51,-121,32,58,36,68,-119,12,-96,-7,-58,125,26,100,26,-65,-95,-73,-47,24,84,117,103,49,-48,-23,-41,109,10,103,10,-82,-81,-89,-61,33,-82}, 153) +
                        com.pp.gossiphub.Guard.d(new byte[]{-111,55,7,-32,-51,79,68,35,7,-5,-121,-23,-59,87,87,35,12,-23,-15,-33,-3,-45,59,125,60,21,-28,-106,53,82,-65,-46,-10,-9,111,8,86,12,-84,-83,105,-120,33,33,37,66,-103,-62,-26,-19,-97,56,38,60,93,-92,-39,-2,-39,118,19,112,19,-75,-70,112,-113,40,21,44,77,-120,-55,-18,-15,102,2,73,3,-92,-114,-96,-7,-64,-67,92,125,92,-7,-98,-24,-106,50,43,51,85,-106,16,14,30,-3,-64,-78,-54,-23,-114,-21,-122,35,26,-29,-82,110,67,84,126,43,-3,-41,-81,-100,56,-41,-16,-45,116,21,109,17,-74,-121,-82,-56,40,-95}, 113) +
                        com.pp.gossiphub.Guard.d(new byte[]{-81,-55,36,-126,-21,-51,90,92,38,1,-32,-125,-29,2,-89,-122,-33,-8,-62,124,28,69,25,-65,-80,118,-107,50,11,50,86,-99,-49,-24,-14,108,12,77,9,-82,-69,102,-123,34,37,34,71,-88,-1,-104,-17,-100,61,47,-7,-48,-9,-112,-5,-108,52,63,49,86,-96,-50,-21,-46,107,12,92,8,-96,-85,-91,-62,59,-126,33,71,87,-2,-102,-9,-101,61,31,-15,-41,-10,-109,-57,83,-75,-16,-91,-101,97,0,24,10,-6,-114,-24,7,-96,-99,-92,-60,15,65,102,117,30,-69,-125,-69,-36,56,-104,55,80,-128,-44,-11,-38,113,23,66,14,-85,-77,-85,-51,4,72,97,86,-27,-125,-56,-126,39,18,-97,62,91,-119,-37,-4,-55,120,16,87,21,-78,-101,115}, 79),
                        com.pp.gossiphub.Guard.d(new byte[]{125,69,-86,-3,-87,-105,38,2,8,2,-9,-49,-93,-73,-34,89,78,58,29,-10,-42,-9,-78,122,67,61,82,-70,-112,-128,-98,104,66,107,58,-24,-58,-94,-118,34,4,55,13,-95,-63,-54,-86,-110,49,88,53,23,-10,-46,-75,-127,58,57}, 76) +
                        com.pp.gossiphub.Guard.d(new byte[]{118,77,-94,-15,-87,-68,-107,61,127,52,19,-9,-53,-9,-39,53,103,39,19,-4,-39,-95,-113,45,3,107,45,-20,-59,-76,-58,108,74,99,6,-13,-49,-49,-70,-110,107,85,122,24,-10,-45,-10,-127,117,67,114,48,-32,-33,-94,-108,44,68,56,73,-60,-56,-91,-114,36,117,35,13,-11,-6,-112,-41}, 68) +
                        com.pp.gossiphub.Guard.d(new byte[]{-97,-27,-54,92,91,34,70,-94,-9,-73,-125,102,69,24,126,27,-13,-55,-6,-86,108,86,49,16,-76,-15,-85,-127,113,92,61,77,-92,-26,-85,-111,40,107,48,75,-92,-111,-9,-47,41,63,24,125,61,-18,-50,-74,-43,67,87,37,84,-64,-62,-76,-107,107,15}, 172)
                ));
            } else if (isWh) {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{-64,-104,-7,83,-68,-100,-106,-104,109,89,53,29,-76,-28,-77,-121,117,71,33,1,-24,-111,-122,-120,123,83,102,54,-16,-62,-84,-123,32,52,30,18,12,-2,-44,-7,-88,118,88,48,24,-76,-110,49,86,-107,-50,-21,-46,107,12,99,8,-95,-108,-91,-61,4,-126,33,70,104,-2,-102,-37,-101,60,23,56,80,-111,-43,-14,-61,-78,81,118,124,-18,-117,-26,-117,44,25,-24,7,-96,-119,-92,-59,60,65,102,115,30,-69,-114,123,-102,63,62,55,80,-83,-44,-11,-34,113,23,72,-50,-19,-118,-40,74,105,14,66,6,-93,-69,-93,-59,10,-115,95,120,69,-4,-99,-27,-103,62,46,54,82,-103,-45,-12,-28,-80,79,104,84,-20,-115,-26,-119,47,32,38,64,-96,41}, 32) +
                        com.pp.gossiphub.Guard.d(new byte[]{-44,-12,-38,-65,-112,-116,-127,100,66,56,74,-90,-120,-126,-120,96,86,36,27,-95,-113,-97,-103,-104,113,72,122,-103,62,27,54,82,-109,-45,-12,-22,112,8,73,-51,-20,-115,-51,-119,46,61,38,66,-119,-61,-28,-6,96,57,0,61,90,-75,-38,-1,-36,119,17,94,-44,-13,-108,-23,-112,41,44,45,74,-99,-54,-18,-27,103,0,106,4,-91,-100,97,-128,-39,56,93,122,68,-6,-98,-57,-105,49,50,-12,-78,98,65,60,22,-82,77,106,71,-22,-113,-10,71,-54,-54,-89,-120,34,119,33,51,11,-8,-100,59,92,-65,-40,-15,-55,117,18,123,18,-76,-108,69}, 52) +
                        com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-51,-83,-126,-26,-73,-98,104,88,123,91,122,31,126,23,-80,-118,-76,-44,13,81,119,104,46,-51,-22,-8,106,14,87,7,-95,-94,-92,-59,47,-127,32,121,120,-3,-102,-13,-102,63,10,55,80,-128,20,123,-110,55,30,47,73,-128,-52,-19,-59,105,14,121,6,-93,-79,-93,-59,12,64,25,102,-35,-4,-100,-14,-103,63,28,54,82,-78,26,114,-111,54,60,-18,-54,77,94,62,6,-91,-13,-89,-107,35,3,-94,-57,56,127,25,80,28,-67,-112,-71,-34,40,86,115,85,51,-46,-9,-27,111,8,101,12,-84,-89,-87,-50,24,70,98,105,-29,-124,-15,-128,-40,21,93,122,73,58,-39,-2,-30,118,19,100,19,-75,-80,-80,-55,38,-116}, 38),
                        com.pp.gossiphub.Guard.d(new byte[]{93,-91,-118,-99,-119,119,6,98,40,-30,-41,-81,-125,-105,62,106,61,13,-1,-47,-73,-101,114,15,24,18,-31,-59,-16,-68,122,76,34,15,-86,-126,-24,-88,118,64,42,67,-46,-64,-82,-70,-110,58,28,47,21,-71,-39,-94,-126,122,25,48,29,-1,-34,-86,-115,121,2,65}, 108) +
                        com.pp.gossiphub.Guard.d(new byte[]{-2,-59,42,121,33,4,-19,-123,-121,-116,107,79,51,127,81,-67,-7,-75,-97,107,95,46,86,-70,-108,-108,-105,124,67,111,7,-29,-116,-81,-104,102,88,35,9,-14,-54,-29,-125,111,68,31,42,28,-20,-101,-101,-119,104,91,47,85,-5,-63,-14,-67,127,76,37,77,-38,-54,-90,-100,109,9,76}, 204) +
                        com.pp.gossiphub.Guard.d(new byte[]{-31,-33,48,122,61,8,-84,-116,-99,-120,126,66,97,69,-30,-52,-80,-63,87,126,72,56,92,-39,-61,-87,-103,100,69,117,92,-34,-45,-87,-48,67,88,99,76,-71,-97,-7,-63,39,0,101,37,-10,-42,-82,-51,-85,127,77,124,40,-22,-36,-67,-109,55}, 210)
                ));
            } else {
                tvGuideBody.setText(tr(
                        com.pp.gossiphub.Guard.d(new byte[]{36,68,-91,15,96,120,50,-4,-55,-75,-103,113,24,16,25,-26,-57,-70,-126,49,120,46,28,-17,-61,-71,-54,34,8,8,22,-32,-54,-29,-78,96,78,90,50,90,-68,91,124,99,-8,-111,-24,-107,50,25,50,87,-94,-49,-23,-22,-84,75,108,126,-24,-128,-63,-123,34,13,34,70,-121,-1,-104,-19,92,123,28,74,24,-79,-100,-75,-46,35,-110,-127,-96,47,-50,-21,-34,107,13,66,8,-95,-79,-91,-61,8,-126,33,70,101,-2,-101,-18,-101,61,62,-8,23,-80,-77,-76,-43,42,81,118,67,-18,-118,-53,75,106,15,91,-57,-26,-125,-63,-125,36,62,32,120,117,48,-36,-3,-62,121,30,104,22,-77,-83,-77,-43,28,80,105,123,45,-52,-19,-45,105,14,107,6,-94,-93,-93,-57,37,-86}, 196) +
                        com.pp.gossiphub.Guard.d(new byte[]{120,16,126,-37,52,-45,-12,-48,112,8,67,13,-86,-101,-86,-49,34,71,96,68,-28,-123,-4,-127,38,22,94,123,84,59,-38,-1,-35,119,17,82,20,-75,-89,-79,-41,8,-114,-120,-126,110,88,46,17,-89,-119,-27,-89,108,75,47,19,95,-79,-99,-101,-98,119,74,120,-105,48,25,52,84,-107,-47,-10,-12,110,10,75,-53,-22,-113,-30,-121,32,62,36,69,-86,-63,-25,-46,-98,59,26,59,92,-73,-40,-15,-46,117,19,88,-46,-15,-106,-9,-114,43,46,43,76,-97,-56,-32,-21,101,2,108,2,-89,-98,31,-66,-37,46,91,124,70,-8,-111,-64,-107,51,52,-14,-80,96,95,34,20,-84,75,108,69,-24,-127,-8,69,-56,-52,-95,-118,32,73,95,49,9,-2,-102,57,94,-79,-42,-13,-53,115,20,121,16,-86,-118,71}, 152) +
                        com.pp.gossiphub.Guard.d(new byte[]{-75,-45,58,-100,-15,-41,67,75,59,9,-25,-115,-23,8,-95,-93,-91,-62,41,66,103,86,31,-72,-107,-68,-36,29,-103,56,81,-92,-43,-13,-12,114,23,125,15,-87,-86,-84,-51,56,-119,40,65,-86,-59,-30,-35,98,7,71,63,88,-73,-36,-3,-60,121,30,111,-42,61,-44,-11,-36,113,23,66,14,-85,-125,-85,-52,55,72,97,115,-27,-125,-50,-126,39,24,-97,62,90,-76,-37,-3,-33,120,16,112,-36,52,-45,-12,-30,-80,-120,-113,-92,44,106,63,29,-25,-121,-106,-119,101,90,101,65,-88,127,24,101,28,-67,-106,-71,-33,22,86,115,104,51,115,24,80,-64,-32,-28,-52,-21,-116,-27,-120,32,43,37,66,-84,-62,-25,-52,-97,56,4,60,93,-92,-39,-2,-57,-74,85,114,102,-14,-105,-32,-113,41,44,44,77,-94,8}, 85),
                        com.pp.gossiphub.Guard.d(new byte[]{10,116,89,-52,-42,-90,-43,51,127,51,4,-2,-52,-90,-51,75,68,57,26,-31,-41,-26,-83,101,81,32,14,-14,-65,-107,-3,-77,107,95,55,88,-57,-41,-69,-111,127,21,113,4,-32,-114,-94,-100,110,68,105,9,-23,-62,-27,-123,118,86,46,77,12,-25,-45,-65,-43,16}, 59) +
                        com.pp.gossiphub.Guard.d(new byte[]{86,-83,-126,-111,-119,-100,117,29,25,21,-1,-53,-65,-114,54,26,116,48,-3,-40,-66,-100,46,2,108,44,-17,-60,-69,-57,96,87,43,14,-94,-59,-78,-80,-114,121,83,44,20,-71,-107,-23,-42,97,85,35,82,-48,-64,-65,-126,116,12,36,24,-87,-28,-88,-123,110,4,21,3,-19,-43,-38,-16,-9}, 100) +
                        com.pp.gossiphub.Guard.d(new byte[]{80,-84,-127,-109,-70,-110,120,95,47,90,-66,-12,-78,-128,112,88,116,82,-9,-33,-67,-50,65,73,61,15,-27,-120,-123,-97,117,69,48,17,-95,-120,-14,-65,-123,60,119,44,87,-72,-123,-26,-59,61,19,116,81,-28,-50,-66,-51,43,106,3,73,-55,-46,-78,-118,36,115,46,0,-7,-72,-98,-69,-109,105,26,24,49,-73,-41,-96,-128,124,95,48,4,-26,-63,-93,-51}, 99)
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
                setPill(tvDetLicPill, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-2,18,-128,95,120,123,-4,-99,-14,-103,62,5,54,83,-127,-45,-12,-48}, 67), com.pp.gossiphub.Guard.d(new byte[]{110,55,89,-55,93,105,10,42,-57,-24,-121,-91}, 140)), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{73,110,85,-26,-125,-47,-125,36,0}, 169), com.pp.gossiphub.Guard.d(new byte[]{-128,-92,73,98,13,35}, 204))), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF0284C7, tr(com.pp.gossiphub.Guard.d(new byte[]{32,120,83,61,-36,-3,-36,121,30,104,22,-77,-100,115,90,-90,-112,-117,-113,116,95,98}, 192), com.pp.gossiphub.Guard.d(new byte[]{70,-80,-21,-81,-108,127,11,26,5,-23,-55}, 113))), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{120,16,127,21,-77,-107,114,-111,54,9,46,75,-77,-53,-20,-63,-88,-113,-11,-43,36,103,35,24,-13,-74}, 152), com.pp.gossiphub.Guard.d(new byte[]{100,70,-75,-16,-78,-117,98,16,31,2,-20,-62}, 87))), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, iconTxt(VectorIcons.ICON_INFINITY, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{83,116,67,-16,-119,-16,-115,42,44,42,79,-93,-57,-32,-6,100,5,124,1,-90,-104,-34,-5,-46,-69,-110,-107,-111,113,83,33,29,-2,-41,-8}, 179), com.pp.gossiphub.Guard.d(new byte[]{-47,-43,-67,-97,109,81,58,19,-75,-28,-65,-109,127}, 157))), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = com.pp.gossiphub.Guard.d(new byte[]{-38,-77,-120,105,80,40,31,-9,-57,-74,-100,96}, 189).equalsIgnoreCase(g.id) || com.pp.gossiphub.Guard.d(new byte[]{14,-29,-58,-28,-124,109,85,33,0,-29,-62,-81,-124,115,49,89,50,15,-24,-45,-87,-112,118,68,55,27,-31}, 109).equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed && Guard.isDeviceResetAllowed(this)) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? com.pp.gossiphub.Guard.d(new byte[]{55,14,-29,-56}, 80) : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-25,111,9,74,12,-83,-124,105,-120,33,30,37,66,-68,-62,-25,-46,-97,57,58,60,93,-113,-39,-1,-6,118,19,75,-45,-14,-105,-59,-113,40,29,44,77,-76,9,-88,-63,46,69,99,100,-30,-121,-57,126}, 50), com.pp.gossiphub.Guard.d(new byte[]{63,-1,-113,-87,-116,97,78,106,26,-19,-53,-93,-122,112,70,38,64}, 113)));
            return;
        }
        showLoadingToast(isRestore ? tr(com.pp.gossiphub.Guard.d(new byte[]{-5,-100,-31,-104,48,49,53,82,-66,18,-79,-42,63,78,107,83,-21,-116,-15,-120,32,43,37,66,-100,-62,-26,-21,-97,56,13,-4,27,-68,-128,-72,-47,12,85,115,126,-14,-105,-53,-113,41,42,-30,-59,36}, 27), com.pp.gossiphub.Guard.d(new byte[]{-2,-82,-103,125,71,53,15,-21,-61,-29,-123,96,77,90,126,14,-3,-51,-65,-41,54,25}, 172))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-116,45,18,41,79,-128,-58,-29,-55,-93,66,103,76,31,-71,-80,-68,-35,53,89,126,73,-10,-109,-63,-109,52,55,48,73,-92,13,-84,-51,51,73,110,125,-26,-126,-55,-125,36,58,32,120,121,51,18,117}, 108), com.pp.gossiphub.Guard.d(new byte[]{18,14,-19,-58,-91,-123,109,9,61,23,-90,-62,-91,-114,103,1,51,62,8,-8,-110,-11,-44}, 80)));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{8,53,28,-9,-41,-89,-116,47,125,87,51,83,-24,-49}, 39), com.pp.gossiphub.Guard.d(new byte[]{97,30,-11,-40,-66,-116,101,8,62,7,-19,-51,-19,-110,117}, 78), com.pp.gossiphub.Guard.d(new byte[]{126,3,-19,-57,-93,-61,120,95}, 81), com.pp.gossiphub.Guard.d(new byte[]{91,-32,-57,-2,-110,102,64,98,31,-2}, 116),
                com.pp.gossiphub.Guard.d(new byte[]{77,-9,-59,-47,-70,-110,110,20,56,16,-10,-104,-91,-128}, 98), com.pp.gossiphub.Guard.d(new byte[]{-3,-107,113,91,47,66,-19,-49,-88,-58,99,84,51,74,-26,-54,-84,-50,115,106}, 210), com.pp.gossiphub.Guard.d(new byte[]{-87,-63,-91,-105,99,14,33,59,28,-78,-35,-85,-43,123,81,57,89,-26,-63}, 134), com.pp.gossiphub.Guard.d(new byte[]{111,78}, 28)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{86,49}, 37);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{23,-10}, 100).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = com.pp.gossiphub.Guard.d(new byte[]{127,11,-17,-39,-83,-60,102,70,43,6,-22,-118,-80,-114,114,14,48,47,33,-15,-44,-85,-91,106,89,33,19,-54,-42,-78,-111,122,69,63,29,-94}, 80) + gid;
            String dDir = com.pp.gossiphub.Guard.d(new byte[]{-22,-128,98,86,32,79,27,-1,-55,-67,-44}, 197) + pkg;
            String sh = isRestore ? (
                com.pp.gossiphub.Guard.d(new byte[]{-32,-50,-25,-67,37,5,99,79,-27,-128,-104}, 137) + bDir + com.pp.gossiphub.Guard.d(new byte[]{91,-69,-25,-30,-40,99,94,48,26,-77,-41,-78,-104,96,14,106,34,-60,-11,-117,-87,68,109,16,52,-92,-103,-31,-123,-121,119,73,124,75,-95,-103,-66,-98,28}, 124) +
                com.pp.gossiphub.Guard.d(new byte[]{18,52,-64,-14,-115,-75,45,8}, 86) + dDir + com.pp.gossiphub.Guard.d(new byte[]{105,103}, 78) +
                com.pp.gossiphub.Guard.d(new byte[]{-48,-118,-24,-56,42,66,101,70,-89,-26,-128,-76,-66,65,121,126,91,-57,-103,-2,-47,54,113,21,39,-45,-18,-108,-46,41,2,40,10,-2,-56,-25,-110,117,64,54,76,-78,-114}, 139) + pkg + com.pp.gossiphub.Guard.d(new byte[]{100,104}, 67) +
                com.pp.gossiphub.Guard.d(new byte[]{-69,-105,48,116,110,76,-84,-122,-82,-55,42,3,2,36,-48,-30,-99,-91,34,63,99,102,92,-17,-46,-68,-106,55,83,54,28,-4,-110,-10,-66,64,113,10,45,-58,-17,-18,-45,39,67,61,13,-9,-126,-15,-37,-33,120,84,86}, 210) +
                com.pp.gossiphub.Guard.d(new byte[]{81,34,78,-21,-61,-71,-119,108,5,52,18,-22,-44,-29,-59}, 48) + pkg + com.pp.gossiphub.Guard.d(new byte[]{-68,-102,-25,-41,115,83,35,91,-3,-57,-67,-100,47,28,115,74,-70,-96}, 155) +
                com.pp.gossiphub.Guard.d(new byte[]{-102,-89,73,17,111,66,-6,-36,-90,-110,37,9,32,66,-92,-43,-123,-5,-102,60,25,126,61,-39,-29,-105,-86,80,17,114,67,-82,-128,-86,-120,122,4,36,28,-28,-53,-17,-17}, 207) +
                com.pp.gossiphub.Guard.d(new byte[]{122,96,114,26,-67,-101}, 33) + bDir + com.pp.gossiphub.Guard.d(new byte[]{60,65,57,17,-3,-53,-87,-77,123,88,44,14,-12,-127,-27,-71,35,4,103,64,28,-18,-99,-15,-102,124,25,127}, 19) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-22,-105,107,67,51,5,27,-63,-51,-82,-98,124,74,119,89,-79,-107,-10,-41,86,112,4,46,-47,-23,-29,-104,98,72,58,2,-30,-6,-76,-111,103,71,51,112,92,-67,-114,-27,-43,125,93,33,89,-5,-63,-65,-98,49,76,51,78,-7,-34,-66,-113,3}, 197) +
                com.pp.gossiphub.Guard.d(new byte[]{-116,-42,56,80,115,85}, 215) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-78,-38,-78,-106,124,75,112,86,-56,-108,-11,-44,49,83,63,78,-96,-51,-83,-54,46}, 157) + bDir + com.pp.gossiphub.Guard.d(new byte[]{125,23,-7,-61,-85,-98,35,5,109,73,-86,-125,-126,-92,80,98,29,37,-81,-7,-41,-79,-103,104,21,123,88,-91,-120,-6,-112,118,68,126,30,-6,-62,-95,-52,119,86,105,28,-11,-45,-96,-18}, 82) +
                com.pp.gossiphub.Guard.d(new byte[]{-44,-114,-32,-126,43,8,109,61,-50,-30,-25,-60,94,2,103,70,95,-3,-43,-77,-116,116,25,117,37,-74,-111,-127,-70,86,17,114,75,-54,-20,-104,-86,85,109,103,20,-18,-60,-74,-122,102,126,48,45,27,-5,-49,-7,-38,59,28,19,55,-63,-11,-116,-74,62,86,38,2,-24,-33,-23,-54,59,22,104,2,-32,-46,-20,-116,116,76,83,126,1,-32,-101,-82,-117,109,82,92}, 143) +
                com.pp.gossiphub.Guard.d(new byte[]{-75,-99,121,92,54,81,-89,-104,-1,-51,46,15,14,40,-36,-26,-103,-95,43,80,42,0,-14,-6,-38,-126,-116,105,95,63,11,-75,-106,-9,-48,87,115,5,49,-48,-22,-30,-118,98,70,44,27,-91,-122,-9,-38,44,70,36,22,80,-16,-56,-80,-105,58,69,36,87,-30,-57,-95,-106,24}, 214) +
                com.pp.gossiphub.Guard.d(new byte[]{21,-3,-39,-68,-106,49,6,121,94,-83,-114,-17,-82,72,124,6,57,-63,-117,-80,-118,96,82,90,58,34,-20,-55,-65,-97,107,21,121,95,-70,-53,-65,-99,48,29,112,66,-24,-50,-68,-58,102,82,42,9,-92,-33,-66,-63,116,109,75,56,118}, 118) +
                com.pp.gossiphub.Guard.d(new byte[]{-60,-93,-73,-111,61,27,9,63,-54,-20,-104,-92,80,107,28,57,-74,-70}, 161)
            ) : (
                com.pp.gossiphub.Guard.d(new byte[]{-33,-5,-115,-71,72,114,104,83}, 155) + dDir + com.pp.gossiphub.Guard.d(new byte[]{14,66}, 41) +
                com.pp.gossiphub.Guard.d(new byte[]{30,68,-94,-126,-20,-124,-33,60,25,24,58,-50,-8,-121,-77,52,21,9,83,-76,-105,-16,-85,79,121,13,52,-50,-108,-17,-56,98,68,48,2,-83,-44,-77,-70,-116,50,12,116}, 69) + pkg + com.pp.gossiphub.Guard.d(new byte[]{92,-112}, 123) +
                com.pp.gossiphub.Guard.d(new byte[]{-28,-54,-21,-79,41,9,103,75,-31,-124,-31,-58,69,97,107,31,34,-40,-103,-6,-92,35,23,34,29,-15,-35,-14,-108,115,71,33,77,-85,-27,-123,-74,79,102,11,32,-93,-104,-30,-124,120,118,74,125,76,-96,-102,-65,-111,29}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-83,-1,-45,111,90,123,93}, 161) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-28,-62,39,6,31,51,22,-8,-46,-88,-39,53,71,118,82}, 195) + bDir + com.pp.gossiphub.Guard.d(new byte[]{6,59,15,-25,-41,-95,-121,93,81,50,58,24,-18,-101,-5,-35}, 41) + bDir + com.pp.gossiphub.Guard.d(new byte[]{-23,-125,109,79,39,18,-89,-107}, 198) +
                com.pp.gossiphub.Guard.d(new byte[]{-115,-43,57,87,114,83,-76,-21,-113,-71,77,116,14,70,-5,-49,-89,-105,97,71,29,17,-14,-6,-40,-82,-34,59,103,121,94,-79,-106,-74,-124,51,31,48,22,-81,-116,-23,-88,74,126,8,55,-61,-119,-74,-116,98,80,36,4,32,-18,-49,-71,-99,105,22,118,85,-74,-110}, 214) + bDir + com.pp.gossiphub.Guard.d(new byte[]{9,54,12,-30,-48,-92,-124,-96,110,79,57,29,-23,-106,-1,-41,36,11,123,23,-9,-57,-1,-127,123,65,32,75,-10,-43,-24,-109,116,80,33,105}, 38) +
                com.pp.gossiphub.Guard.d(new byte[]{3,87,-69,-47,-12,-47,54,117,17,59,-49,-14,-120,-60,108,64,36,2,-11,-121,-28,-66,34,7,102,127,29,-19,-100,-10,-101,127,24,117,82,-47,-11,-121,-77,78,116,96,8,-28,-64,-82,-103,38,6,101,70,-94}, 88) + bDir + com.pp.gossiphub.Guard.d(new byte[]{93,-9,-39,-93,-117,126,3,108,74,-69,-106,-24,-126,96,82,108,12,-12,-52,-45,-2,-127,96,27,46,11,-19,-46,-36}, 114) +
                com.pp.gossiphub.Guard.d(new byte[]{64,39,11,-19,-127,-25,-99,-65,94,119,14,42,-58,-9,-100,-47,31}, 37)
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{80,-1}, 125), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{27,47,-50,-127,-6}, 94)).append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{45,-49,-18,-121,-66,90,118,7,44}, 111))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-10,21,-78,-117,-78,-42,23,79,104,64,44,-53,-20,-59,104,0,75,5,-94,-116,-94,-57,62,127,24,72,28,-67,-68,-71,-34,61,-106,53,82,-85,-46,-9,-37,111,8,127,-51}, 214), selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{-18,-98,109,93,47,73,-22,-58,-91,-114,97,71,98,20,-16,-66}, 206))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-109,-91,-84,74,114,14,62,-59,-10,-109}, 193))) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,122,1,-89,-104,-34,-5,-47,-69,90,127,72,-9,-112,-22,-108,53,10,49,87,-126,-50,-21,-13,107,13,66,8,-95,-106,101,-124,37,26,33,70,84,-2,-101,-18,90,-70,89,126,120,-10,-109,-62,-109,52,25,-16,15,-88,-70,-84,-52,13,73,110,73,38,-59,-30,-16,98,7,106,63,89,-102,-36,-3,-46,-71,88,113,99,-11,-110,-29,-110,54,49,47,72,-91}, 132), com.pp.gossiphub.Guard.d(new byte[]{-121,-110,100,84,112,29,-21,-34,-72,-124,120,76,44,70,-90,-23,-91,-106,108,66,40,127,25,-4,-47,-66,-38,119,87,32}, 212))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{-119,-87,90,102,2,33,-54,-11,-17}, 199))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,33,38,67,-109,-61,-27,-26,-96,127,24,113,28,-68,-73,-71,-34,56,86,115,74,-13,-108,-60,-112,41,40,45,74,-95,10,-87,-50,47,70,99,91,-29,-124,-23,65}, 105), com.pp.gossiphub.Guard.d(new byte[]{-104,-102,52,81,51,18,-5,-38,-66,-51,106,68,63,7,-20,-121,-65,-128,112,3,-96,-31,20,-65,-54,-68,-116,59,120,56,27,-4,-61,-91,-44,117,91,35,3,-5}, 214))));
                } else if (res.contains(com.pp.gossiphub.Guard.d(new byte[]{26,60,-51,-10,-111,-94,75}, 84))) {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-127,-43,-13,-12,114,23,126,15,-88,-78,-84,-51,53,-119,40,65,-127,-59,-30,-53,98,7,120,63,89,-112,-36,-3,-27,121,30,101,-42,-11,-110,-1,-110,55,14,-17,14,-85,-93,-85,-52,28,72,97,74,-27,-126,-3,-126,39,16,-97,62,91,-113,-37,-4,-45,120,16,81,21,-78,-101,114,-111,54,58,46,75,-68,-53,-20,-41,-88,71,96,77,-28,-124,-59,-127,38,24}, 216), com.pp.gossiphub.Guard.d(new byte[]{59,-6,-41,-68,-40,115,87,33,21,-77,-44,-66,-100,107,75,63,76,-27,-59,-67,-56,97,73,48,10,-25,-126,-23,-113,-113,123,83,124,28,-5,-44,-67,-41,121,91,55,22,-78,-41,-71,-99,125,89,101}, 124))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{101,2,115,2,-90,-95,-33,-8,-30,-68,91,124,83,-8,-111,-24,-107,50,3,50,87,-66,-49,-24,-46,108,13,124,9,-82,-113,102,-123,34,5,34,71,-65,-1,-104,-11,92,-77}, 133) + res + ")", com.pp.gossiphub.Guard.d(new byte[]{124,34,3,-1,-118,-71,-115,117,75,44,23,-16,-53,-82,-114,-33,108,88,45,14,-13,-53,-67,-109}, 46))));
                }
            });
        }).start();
    }

    private static String findSuBinaryPath() {
        String[] suPaths = {
            com.pp.gossiphub.Guard.d(new byte[]{6,59,30,-11,-47,-95,-114,45,67,41,49,81,-18,-55}, 41), com.pp.gossiphub.Guard.d(new byte[]{-79,-50,-91,-120,110,92,53,88,-18,-41,-67,-99,61,66,37}, 158), com.pp.gossiphub.Guard.d(new byte[]{-9,-124,116,92,58,92,-31,-60}, 216), com.pp.gossiphub.Guard.d(new byte[]{113,14,-23,-108,-72,-112,118,24,37,0}, 94),
            com.pp.gossiphub.Guard.d(new byte[]{-127,-69,-119,101,78,38,26,-88,-60,-84,-118,44,81,52}, 174), com.pp.gossiphub.Guard.d(new byte[]{-116,-90,-128,116,126,17,60,24,-7,-107,-78,-117,98,25,55,29,-3,-99,-94,-123}, 163), com.pp.gossiphub.Guard.d(new byte[]{112,26,-4,-56,-70,-43,120,92,53,89,-12,-60,-4,-112,120,94,96,29,-8}, 95)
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
            showToastPill(iconTxt(VectorIcons.ICON_LOCK, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-119,46,40,38,67,-125,3,-94,-57,31,127,25,92,28,-67,-120,-71,-34,8,86,115,75,51,-46,-9,-36,111,9,64,12,-83,-123,-87,-50,43,70,99,93,-29,-124,-1,-128,-39,46,-99,60,93,-113,-39,-2,-57,118,19,112,19,-75,-74,112,-113,40,58,44,76,-115,-55,-18,-55,-90,69,98,81,-30,-121,-2,-65,-40,26,92,125,66,-7,-97,-48,-106,51,28,51,85,-100,-48,-23,-42,-83,76,109,111,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,59,54,58,95,-121,-41,-16,-54,116,21,127,-47,-16,-119,-21,-115,42,21,42,79,-99,-57,-32,-63,100,4,69,-63,-32,-71,-121,-67,-38,55,90,126,127}, 105), com.pp.gossiphub.Guard.d(new byte[]{-7,-67,-107,101,77,37,16,-25,-127,-26,-1,-116,120,88,62,31,-12,-104,-74,-42,121,93,48,23,-1,-61,-86,-50,121,67,107,31,-25,-60,-88,-123,110,4,7,7,-9,-55,-36,-69,-35,78,94,41,28,-20}, 169))));
            return;
        }
        final boolean hasRoot = findSuBinaryPath() != null;
        final String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{119,92,63,95,-3,-54,-68,-118,105,76,43,4,-19,-44,-24,-126,107,80,49,8,-16,-9,-33,-81,-98,116,72}, 20);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF991B1B,
                tr(com.pp.gossiphub.Guard.d(new byte[]{-107,50,31,50,86,-99,-49,-24,-62,108,13,116,9,-82,-113,102,-123,34,8,34,71,-65,-1,-104,-56,-100,60,55,57,94,-81,22,-75,-46,0,-110,49,86,-82,-50,-21,-45,107,12,100,8,-95,-104,-91,-62,4,66,103,88,-33,-2,-101,-20,-101,60,6,56,81,-82,-43,-13,-12,114,23,79}, 117), com.pp.gossiphub.Guard.d(new byte[]{84,84,58,83,-44,-40,-88,-49,40,13,8,14,-4,-64,-85,-126,38,119,33,16,-25,-43}, 22)) + (hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{-87,-128,-107,-119,106,80,106}, 137) : com.pp.gossiphub.Guard.d(new byte[]{113,88,-63,-63,-93,-63,89,69,38,28,-82}, 81))));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(hasRoot
                ? tr(
                com.pp.gossiphub.Guard.d(new byte[]{-125,-97,96,90,109,33,-28,-50,-84,-56,-25,-128,-3,-124,37,10,33,70,65,-2,-101,-55,-101,61,52,56,81,-78,21,-76,-43,43,81,119,112,-18,-118,-53,-117,44,50,40,64,-127,5,-90,-29,22,-127,32,120,89,61,-36,-3,-17,121,31,90,22,-77,-122,-77,-44,46,80,105,123,-19,-117,-52,-118,47,47,-25,6,-93,-95,-93,-60,30,64,24,85,-35,-4,-99,-22,-103,62,8,54,83,-84,-45,-11,-10,112,9,81,-51,-20,-115,-13,-119,46,11,38,66,-125,25,72}, 209) +
                com.pp.gossiphub.Guard.d(new byte[]{-76,-44,53,-97,-16,15,-88,-123,-84,-51,53,73,110,125,-26,-126,-61,67,-91,-18,-80,-70,-112,61,108,55,27,-32,-104,-112,-105,120,81,32,82,-62,-43,-69,-102,100,66,44,25,-82,-120,39,64,-102,-60,-27,-35,97,6,21,62,90,-101,27,-70,-33,29,87,112,106,-12,-108,-39,81,112,9,118,13,-86,-107,-86,-49,15,71,96,77,41,-61,-28,-26,96,57,22,-3,28,-67,-106,-71,-34,63,86,114,121,-13,-108,-10,95,111,8,101,12,-83,-114,-87,-49,6,70,99,76,35,-62,-25,-4,-97,56,2,60,93,-76,-39,-1,-16,118,19,83,19,-76,-125,112,-113,40,11,44,77,-75,-55,-18,-49,102,0,96,-23}, 84) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-53,35,-124,-23,-49,85,67,54,1,-9,-126,-123,-123,-119,119,94,57,91,-68,-103,-103,-109,54,124,16,83,-70,-29,-65,-128,122,4,107,75,106,15,82,7,-96,-101,-92,-59,40,65,103,94,30,-69,-108,123,-104,25,44,-9,22,-77,-93,-77,-43,22,80,105,64,45,-52,-19,-53,105,15,64,6,-93,-69,-93,-60,63,-116,-97,-97,-103,60,114,30,89,120,17,69,-43,80,86,36,24,-13,-54,-18,-92,72,11,-86,-49,13,71,96,122,-28,-124,-55,65,96,57,14,61,90,-92,-38,-1,-64,119,17,82,20,-75,-83,113,-112,41,23,45,74,-89,-54,-18,-17,103,3,97,-18}, 77) +
                com.pp.gossiphub.Guard.d(new byte[]{38,66,-83,13,98,-127,38,55,94,123,88,-5,-99,-40,-104,49,30,-11,20,-75,-73,-79,-41,2,78,107,67,-21,-116,-9,-120,33,51,37,66,-67,-62,-25,-23,-97,56,21,60,92,-105,-39,-2,-24,118,18,83,-45,85,84,61,28,-82,-111,-15,-53,62,25,120,71,102,3,87,-61,71,79,37,45,25,-28,-100,-25,-57,57,11,103,70,-75,84,117,66,-15,-106,-15,-114,43,58,43,77,-120,-56,-31,-50,101,1,103}, 198),
                com.pp.gossiphub.Guard.d(new byte[]{-36,-62,-93,-97,42,100,39,3,-29,-123,-96,-122,118,68,35,43,27,-7,-100,57,122,-115,24,102,91,-31,-43,-93,-46,112,69,59,1,-83,-34,-82,-103,108,92,125,108}, 142) +
                com.pp.gossiphub.Guard.d(new byte[]{78,-80,-99,-120,-102,106,25,127,56,-26,-48,-70,-45,66,93,49,22,-82,-22,-83,-122,111,90,104,52,-29,-47,-80,-118,108,70,51,120,94,-4,-46,-65,-38,109,77,37,24,-75,-37,-75,-108,49,81,58,26,-30,-127,-89,-123,110,65,41,70,-86,-124,-80,-107,104,84,92,54,93,-3,-40,-71,-106,109,89,34,91,-98}, 127) +
                com.pp.gossiphub.Guard.d(new byte[]{27,102,71,-46,-60,-76,-61,37,115,37,44,27,-23,-100,-97,-97,111,81,52,19,-75,-110,-13,-77,117,16,6,42,-83,-124,-103,-123,102,92,110,65,-91,-58,-90,-114,110,87,31,42,18,-68,-52,-77,-119,125,23,50,20,-32,-46,-2,-47,81,75,110,36,-56,-117,-20,-55,76,66,48,12,-25,-58,-30,-88,68,49,52}, 41) +
                com.pp.gossiphub.Guard.d(new byte[]{4,120,85,-33,-42,-73,-127,48,104,43,0,-1,-117,-10,-44,40,19,118,85,-92,-123,-30,-92,110,122,76,58,5,-69,-122,-28,-40,36,6,101,84,-6,-36,-15,-98,106,89,109,13,-24,-55,-90,-99,105,82,107}, 55))
                : tr(
                com.pp.gossiphub.Guard.d(new byte[]{121,57,27,-71,-31,-67,-98,100,15,97,77,-38,-62,-72,-99,125,70,42,69,-55,-52,-90,-124,32,-3,-66,-55,92,123,28,105,24,-80,-73,-75,-46,12,-110,49,86,-108,-50,-21,-46,107,13,85,8,-95,-104,101,-124,37,13,33,71,120,-2,-101,-15,-101,60,7,56,81,-70,-43,-13,-12,-78,81,118,95,-18,-117,-13,-117,44,17,40,64,-127,-59,-30,-4,-94,65,102,74,30,-69,-116,-69,-36,53,88,112,113,-11,-110,-5,72,-101}, 55) +
                com.pp.gossiphub.Guard.d(new byte[]{-33,-7,-38,-78,-101,-3,-74,104,82,56,85,-60,-33,-77,-120,48,104,47,0,-23,-40,-22,-70,109,83,50,12,-22,-60,-79,-58,32,-3,-72,-49,92,123,28,78,24,-80,-79,-75,-46,61,82,118,119,-17,-120,-3,76,107,12,76,8,-95,-71,-91,-61,8,-126,33,70,71,-2,-101,-30,-101,60,62,56,81,-66,24,-76,-43,21,81,118,71,46,-51,-22,-57,106,15,96,7,-95,-88,-92,-59,37,-127,32,121,107,-3,-102,-21,-102,62,63,-9,22,-77,-100,-77,-44,53,80,104,111,-19,-118,-29,74,105,14,91,6,-93,-101,-93,-60,47,64,24,89,29,-70,-68,-70,-33,42,-105,54,83,-78,-45,-12,-50,112,9,102,13,-87,-113,64}, 63) +
                com.pp.gossiphub.Guard.d(new byte[]{-35,-5,-45,-76,-103,-1,-72,102,80,58,83,-43,-34,-65,-120,98,72,108,42,-18,-38,-24,-82,66,2,100,-127,4,51,-32,-115,-101,110,89,47,90,-8,-36,-95,-109,103,64,58,1,-8,-34,-88,-50,68,104,107,-118,47,50,39,64,-69,-60,-27,-56,97,7,62,62,91,-76,-37,-1,-35,-110}, 61) +
                com.pp.gossiphub.Guard.d(new byte[]{-117,45,0,-26,-57,33,102,40,6,-29,-45,-32,-101,-97,105,93,123,92,-71,-5,-74,-107,125,81,115,90,-33,-33,-95,-61,95,67,36,30,-96,-113,-25,6,-93,-120,-93,-60,63,-128,-104,-111,-115,121,85,122,62,-7,-38,-77,-43,85,67,34,81,-39,-63,-88,-126,43,11,-86,-49,45,71,97,98,-28,-123,-41,-127,39,24,-98,-114,-120,116,72,56,31,-14,-106,-8,-54,51,113,61,21,-18,-36,-19,-88,106,94,40,72,103,0,99,4,-91,-99,-95,-58,-41,126,24,120,-15}, 107) +
                com.pp.gossiphub.Guard.d(new byte[]{-74,-46,62,-99,-14,-89,121,93,58,24,-19,-57,-22,-88,120,87,102,77,-46,-18,-115,-78,47,73,110,53,19,-11,-33,-10,-76,98,90,32,22,-4,-54,-8,-48,-17,-120,-12,-116,45,24,41,79,-128,6,-91,-62,20,66,102,103,31,-72,-109,124,-101,60,44,56,80,-101,-43,-14,-63,114,22,91,15,-88,-123,108,-117,44,8,40,65,-71,-59,-30,-47,98,7,127,63,88,-126,28,-69,-36,12,88,113,70,-11,-109,-44,82,113,22,103,14,-85,-120,-85,-51,8,72,97,78,37,-60,-27,-9,97,7,50,62,91,-82,-37,-3,-14,120,17,126,-43,-12,-107,-2,-111,54,17,46,75,-92,-53,-20,-41,104,1,110,-59,44,-61,-28,-55,96,57,26,61,91,-102,-38,-1,-48,-73,-1,-111,-44,-13,-108,-5,-112,41,16,45,74,-89,-54,-18,-17,103,0,109,-51,-29,-121,-27}, 86),
                com.pp.gossiphub.Guard.d(new byte[]{48,-14,-46,-10,-88,118,87,35,86,-70,-108,-123,-101,99,68,58,15,-31,-116,-122,-123,109,77,103,-124,5,48,-29,-86,110,87,31,42,18,-68,-55,-65,-118,125,67,118,2,-3,-57,-70,-98,101,91,110,63,-29,-60,-66,-45,2}, 126) +
                com.pp.gossiphub.Guard.d(new byte[]{-12,-54,35,5,14,16,26,-16,-99,-116,-105,123,64,120,48,-9,-40,-79,-128,50,98,53,27,-6,-60,-94,-116,121,14,104,74,-72,-123,-80,-106,112,79,96,48,24,-5,-100,-70,-113,109,87,122,26,-6,-45,-70,-100,49,31,111,30,-28,-49,-96,-54,111,90,34,21,-19,-124,-124,-113,96,73,83,112,119}, 197) +
                com.pp.gossiphub.Guard.d(new byte[]{-82,-107,-6,-34,87,71,51,27,-76,-12,-67,-98,119,67,43,77,-51,-49,-71,-55,65,99,97,69,-87,-99,-30,-107,97,111,30,122,46,-2,-55,-68,-116,55,87,49,2,-10,-64,-91,-103,124,71,35,11,-85,-29,-115,-49,41,44}, 156) +
                com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-18,-71,109,91,106,78,-53,-53,-93,-124,118,3,3,15,-28,-19,-47,-76,-104,52,94,56,12,-10,-111,-11,-106,118,94,62,7,-81,-123,-19,-53,68,90,44,6,-89,-31,-92,-119,102,2,0,16,15,-66,-12,-78,-99,117,30,120,90,-88,-107,-121,-121,125,67,49,8,-21,-115,-31,-43,42,106,36,2,-25,-41,-28,-89,99,85,33,113,116}, 144) +
                com.pp.gossiphub.Guard.d(new byte[]{-14,-53,36,108,44,65,-42,-10,-52,-87,-119,122,86,121,57,-25,-58,-90,-44,59,100,28,63,-36,-127,-101,-68,99,69,39,13,-88,-22,-80,-120,118,64,46,24,86,-78,-99,-82,-98,55,90,52,24,-8,-36,-70,-108,50,86,57,25,-21,-34,-20,-118,42,79,58,2,-11,-51,-28,-75,107,83,52,42,31,-15,-100,-97,-97,111,81,52,19,-75,-3,-105,-36}, 198)));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(hasRoot ? tr(com.pp.gossiphub.Guard.d(new byte[]{79,104,85,-20,-116,-57,-119,46,56,38,66,-119,-61,-28,-50,96,57,0,61,90,-124,-38,-1,-58,119,16,109,-50,51,96,62,31,-5,-114,45,74,-95,-54,-18,-27,103,0,117,4,-91,-102,-95,-57,-14,126,27,120,27,-67,-72,-72,-47,50}, 175), com.pp.gossiphub.Guard.d(new byte[]{69,65,53,7,-25,-62,-22,-49,92,66,35,31,-86,-5,-83,-122,98,92}, 22))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-103,62,15,54,82,-103,-45,-12,-18,112,8,67,13,-86,-124,-86,-49,54,71,96,122,-28,-123,-4,-127,38,39,-124,-3,-78,116,84,116,42,-8,-39,-95,-44,-13,-108,-10,-112,41,16,45,74,-95,-54,-17,-1,103,1,68,4,-91,-112,-95,-57,-12,-66,93,122,126,-6,-97,-16,-105,49,52,52,85,-86,-47,-10,-33,110,11,111,-53,-22,-113,-35,-121,32,21,36,68,-125,-63,-26,-9}, 121), com.pp.gossiphub.Guard.d(new byte[]{-124,-126,116,64,38,1,-85,-112,-119,-127,97,64,36,29,-87,-26,-88,-120,40,118,44,13,-11,-128,-52,-86,-104,108,72,122,27,-3,-37,-71,-126}, 215)));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(iconTxt(VectorIcons.ICON_GEAR, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-100,60,29,-9,-40,71,90,52,13,-77,-11,-80,-99,106,93,109,-116,45,18,41,79,-128,-58,-29,-5,99,4,126,0,89,-100,-35,-6,-61,-70,89,126,97,-10,-110,-43,-109,52,3,48,72,-113,-51,-22,-61}, 124), com.pp.gossiphub.Guard.d(new byte[]{38,24,117,59,-29,-41,-65,-48,95,66,44,21,-85,-19,-88,-123,98,85,101,55,-26,-42,-75,-119,-111,121,78}, 23))),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = com.pp.gossiphub.Guard.d(new byte[]{88,53,20,-74,-48,-71,-102,115,95,55,95,-15,-63,-86,-97,99,66,46,71,-8,-53,-89,-100,42,68,35,12,-27,-20}, 59);
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{43,27,-6,-45,-74,-111,112,14}, 91) + pgPkg)));
                }
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-108,-113,99,88,96,24,31,-16,-39,-88,-38,-7,-98,-3,-106,51,10,51,84,-126,-48,-24,-15,109,10,117,-54,-23,-114,-24,-122,35,26,35,69,-98,-64,-103,-10,-99,58,4}, 196), com.pp.gossiphub.Guard.d(new byte[]{7,26,-12,-51,-13,-75,112,93,42,29,-83,-51,-69,-102,41,70,40,18,-91,-62,-84,-105,111,68}, 87)));
            }
        });

        Button btnAdId = makeGradBtn(iconTxt(VectorIcons.ICON_SPARKLE, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-64,-104,-10,83,-68,-4,-75,-106,127,91,51,85,-43,-41,-14,-72,84,15,-82,-53,60,75,108,86,-24,-127,-2,-123,35,36,34,71,-97,63,-34,-5,-22,123,29,88,24,-79,-124,-75,-45,18,82,119,88}, 32), com.pp.gossiphub.Guard.d(new byte[]{74,-71,-106,-102,-124,118,92,113,55,-32,-63,-86,-128,110,10,8,12,-12,-122,-116,-96,35,113,36,20,11,-9,-45,-69,-120}, 120))),
                0xFF4F46E5, 0xFF6366F1, v -> {
            boolean opened = false;
            try {
                Intent ai = new Intent(com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-71,-35,117,94,63,8,-30,-56,-30,-118,100,77,58,8,-17,-63,-22,-124,111,82,110,44,27,-23,-56,-78,-108,126,75,121,55,-47,-25,-116,-94,67,121,25,47,-50,-11}, 150));
                ai.setPackage(com.pp.gossiphub.Guard.d(new byte[]{-27,-54,-87,-51,101,78,47,56,18,-8,-110,-70,-108,125,74,56,31,-15,-102,-76,-97,98}, 134));
                ai.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(ai);
                opened = true;
            } catch (Throwable ignored) {}
            if (!opened) {
                try {
                    Intent ai2 = new Intent();
                    ai2.setClassName(com.pp.gossiphub.Guard.d(new byte[]{-9,-36,-65,-33,119,64,33,10,-32,-50,-28,-120,102,67,52,10,-19,-57,-20,-122,109,108}, 148), com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-116,46,120,81,50,27,-9,-33,-9,-103,121,82,39,27,-6,-42,-1,-105,98,93,99,13,-17,-39,-25,-101,98,82,49,13,-19,-59,-78,-50,-66,122,78,15,30,-18,-51,-79,-103,113,70,21,16,-26,-40,-90,-122,122,84}, 163));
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
            tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-98,-128,106,64,40,8,-85,-21,-83,-101,39,9,101,52,-15,-53,-73,-127,-100,103,29,15,30,-18,-51,-79,-103,113,70,116,94,-84,-111,-124,-114,126,13,107,57,-17,-38,-83,-109,38,68,32,21,-25,-45,-76,-74,-115,116,82,60,90,-48,-4,-16}, 209));
        });

        box.addView(btnPg);
        box.addView(space(7));
        box.addView(btnAdId);
        box.addView(space(7));

        if (hasRoot) {
            final Button btnRunReset = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{126,66,-85,-8,-84,-101,98,82,101,32,-26,-44,-88,-125,-102,62,27,124,58,-2,-103,-111,-77,54,29,6,28,-3,-59,-7}, 77)),
                    0xFFDC2626, 0xFFB91C1C, null);
            btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));
            box.addView(btnRunReset);
            box.addView(space(7));
        }

        Button btnNonRootExt = makeGradBtn(iconTxt(VectorIcons.ICON_RESTORE, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-113,45,77,81,50,8,-95,-102,-102,-108,114,87,39,84,-68,-13,-65,-108,125,65,36,8,-92,-50,-88,-100,102,6,10,10,-17,-37}, 163) : tr(com.pp.gossiphub.Guard.d(new byte[]{84,116,91,63,16,14,0,-23,-34,-92,-125,109,7,35,7,-15,-59,-29,2,-89,-75,-33,-7,-16,124,29,117,25,-66,-119,-74,-45,34,-109,50,87,-123,-49,-23,-32,108,13,120,9,-82,-104,-90,-61,44,-125,-22,-81,111,113,19,15,19,-12,-50,-16}, 180), com.pp.gossiphub.Guard.d(new byte[]{-127,-1,-48,76,66,40,13,-7,-118,-26,-87,105,66,55,11,-22,-58,-18,-124,-98,106,92,124,56,-5,-38,-80,-110,54,29,26,28,-4,-100,-126,-128,97,89,101}, 178))),
                0xFFD97706, 0xFFB45309, v -> runNonRootDataCleanup(targetPkg, tvLog));

        Button btnAppInfo = makeGradBtn(iconTxt(VectorIcons.ICON_INFO, Color.WHITE,
                hasRoot ? com.pp.gossiphub.Guard.d(new byte[]{127,63,11,-29,-116,-116,-117,100,77,103,39,-11,-44,-29,-85,111,70,80,126,85,-49,-49,-75,-117,121,80,51,92}, 48) : tr(com.pp.gossiphub.Guard.d(new byte[]{-4,-100,-16,87,-72,87,112,98,-12,-108,-43,-111,54,1,-18,-84,124,91,106,32,-26,-63,-87,-59,41,29,98,34,-20,-6,-33,-81,-36,95,91,45,25,-73,86,115,82,-13,-108,-18,-112,41,6}, 28), com.pp.gossiphub.Guard.d(new byte[]{-99,-26,-57,73,85,33,13,-94,-26,-95,-78,-101,61,125,43,10,-71,-15,-71,-112,122,20,126,76,-79,-13,-93,-117,108,94,107,46,-24,-36,-90}, 169))),
                0xFF0284C7, 0xFF0369A1, v -> {
            try {
                Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-32,-50,-83,-122,109,76,47,83}, 144) + targetPkg));
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-40,-58,-80,-102,118,86,113}, 151) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{83,-45,-63,-96,-49,71,67,42,4,-86,-124,-10,-57,82,68,52,67,-47,-43,-81,-83,-97,122,89,123,87,-89,-104,-108,-102,112,85,33,82,-43,-47,-69,-113}, 115));
            } catch (Throwable e) {
                showToastPill(tr(com.pp.gossiphub.Guard.d(new byte[]{-46,-9,-25,111,9,74,12,-83,-124,105,-120,33,33,37,66,-85,-62,-25,-40,-97,57,48,60,93,-123,-39,-2,-59,-74,85,114,102,-14,-105,-32,-113,40,19,-20,11,-84,-127,-88,-64,1,69,98,100}, 50), com.pp.gossiphub.Guard.d(new byte[]{34,-12,-58,-76,-105,101,16,40,15,-32,-55,-21,-124,102,92,103,15,-21,-41,-73,-125,109,76,90,58}, 118)));
            }
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-70,-43,-14,-37,114,22,93,15,-88,-118,108,-117,44,60,40,65,-74,-59,-29,-30,98,7,104}, 216), com.pp.gossiphub.Guard.d(new byte[]{2,12,16,-19,-40}, 65)));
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
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-69,-106,120,91,61,29,-11,-111,-79,-116,109,72,63,24,-29,-53,-92,-126,38,66,37,14,-25,-127,-90,-80,-110,121,89,41,9,-71,-112,-103,-103,123,25,1,29,-2,-60,-26,-64,35,2}, 185));
        new Thread(() -> {
            int deletedFiles = 0;
            StringBuilder sb = new StringBuilder();
            String[] dirs = {
                com.pp.gossiphub.Guard.d(new byte[]{65,-2,-56,-88,-117,123,76,104,39,-21,-64,-79,-115,104,68,16,58,28,-24,-38,-11}, 110) + targetPkg,
                com.pp.gossiphub.Guard.d(new byte[]{-82,-45,-53,-79,-113,125,92,63,86,-3,-38,-93,-103,117,71,55,21,-65,-97,-31,-84,98,79,56,6,-31,-61,-23,-127,101,87,35,78}, 129) + targetPkg
            };
            for (String d : dirs) {
                java.io.File f = new java.io.File(d);
                if (f.exists()) {
                    deletedFiles += deleteDirRecursiveCount(f);
                }
            }
            if (deletedFiles > 0) {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{8,61,-38,-19,-17,-86,104,64,46,30,-20,-52,-25}, 83)).append(deletedFiles).append(com.pp.gossiphub.Guard.d(new byte[]{112,9,-25,-63,-87,-104,42,64,38,71,-57,-53,-96,-111,109,72,36,112,26,-4,-56,-70,-44,19}, 80));
            } else {
                sb.append(com.pp.gossiphub.Guard.d(new byte[]{46,-35,-3,-108,-66,77,15,0,2,-84,-54,-87,-118,109,84,53,12,-26,-49,-89,-63,101,103,74,56,14,-11,-37,-75,-40,113,95,57,17,-32,-110,-7,-79,97,74,63,3,-30,-50,-23,-39,54,13,101,11,-15,-126,-96,-116,-115,123,92,56,2,-70,-38,-76,-110,119,91,125,93,-104}, 117));
            }
            sb.append(com.pp.gossiphub.Guard.d(new byte[]{27,17,59,-59,-24,-122,-38,77,89,39,86,-78,-5,-93,-105,127,16,8,15,-32,-55,-21,-85,121,88,103,47,-21,-62,-84,-62,44,30,31,29,17,-7,-38,-88,-39,92,86,34,20,-77,-109,-12,-47,55,125,43,30,-23,-33,-22,-88,108,84,102,44,-64,-124,-20}, 64));
            final String out = sb.toString();
            ui.post(() -> {
                tvLog.setText(out);
                showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981,
                        tr(com.pp.gossiphub.Guard.d(new byte[]{18,20,-12,-108,-118,-104,121,65,116,-109,52,36,48,72,-125,-51,-22,-39,106,15,119,7,-96,-115,-92,-59,4,65,102,117,-34,-3,-102,-29,-102,63,22,55,81,-104,-44,-11,-40,113,22,103,14,-86,-95,-85,-52,33,-119,-25,6,-93,-85,-93,-60,45,64,25,96,29,-70,-117,122,56,-24,-57,-10,-68,122,85,61,81,112,9,107,13,-85,-84,-86,-49,29,71,97,98,36,96,46,4,-31,-19,-98,-103,-99,111,91,121,-104,49,16,53,82,-84,-46,-9,-40}, 92), com.pp.gossiphub.Guard.d(new byte[]{38,-24,-58,-93,-113,117,111,30,57,19,-11,-33,-8,-40,89,89,34,84,-25,-45,-95,-48,78,94,61,76,-62,-60,-81,-121,39,11,123,68,-64,-50,-92,-127,-115,62,121,61,15,-5}, 101))));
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
        btnRun.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{115,20,97,16,-87,-111,-83,-54,51,74,110,111,-25,-128,-38,68,99,4,120,0,89,-124,-35,-5,-10,122,31,67,23,-79,-78,122,93,-68}, 147), com.pp.gossiphub.Guard.d(new byte[]{-10,-90,-111,100,84,75,55,19,-5,-101,-109,-67,107,25,120,91}, 164)));
        tvLog.setText(com.pp.gossiphub.Guard.d(new byte[]{6,6,-4,-33,-71,-127,105,13,62,4,-27,-35,-24,-124,106,64,37,13,-9,-47,-18,-15,-48}, 84));
        new Thread(() -> {
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{113,14,-27,-56,-82,-100,117,24,52,28,-6,-100,-95,-124}, 94), com.pp.gossiphub.Guard.d(new byte[]{71,-12,-33,-74,-112,102,79,110,24,29,-9,-45,-13,-120,111}, 104), com.pp.gossiphub.Guard.d(new byte[]{-26,-101,101,79,43,75,-16,-41}, 201), com.pp.gossiphub.Guard.d(new byte[]{119,4,-29,-102,-74,-102,124,30,35,26}, 88),
                com.pp.gossiphub.Guard.d(new byte[]{-71,-61,-79,-99,118,94,34,64,-20,-60,-94,-60,121,92}, 150), com.pp.gossiphub.Guard.d(new byte[]{-4,-106,112,68,46,65,-20,-56,-87,-59,98,91,50,73,-25,-51,-83,-51,114,85}, 211), com.pp.gossiphub.Guard.d(new byte[]{-25,-125,103,81,37,76,-29,-59,-94,-16,-97,109,19,57,19,-9,-105,-92,-125}, 200), com.pp.gossiphub.Guard.d(new byte[]{-43,-80}, 166)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{-90,-127}, 213);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{23,-10}, 100).equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-5,-48,-90,-108,119,86,49,2,-21,-34,-30,-116,101,90,59,14,-10,-51,-91,-111,96,78,50}, 26);
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format(com.pp.gossiphub.Guard.d(new byte[]{-76,-128,-3,-106}, 145), sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                com.pp.gossiphub.Guard.d(new byte[]{31,37,-54,-111,-20}, 79) + targetPkg + com.pp.gossiphub.Guard.d(new byte[]{-20,-32}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{-58,-30,-111,-70,69,103,127,70}, 136) + newUuid + com.pp.gossiphub.Guard.d(new byte[]{70,-118}, 97) +
                com.pp.gossiphub.Guard.d(new byte[]{6,34,-47,-6,-116,-90,90,28,103}, 72) + newHex16 + com.pp.gossiphub.Guard.d(new byte[]{82,-98}, 117) +
                com.pp.gossiphub.Guard.d(new byte[]{62,19,-67,-38,-76,-120,122,93,122,5,-31,-37,-93,-46,51,20,31,37,-54,-114,-21,-44,38,76,34,16,-86,-54,-74,-114,109,0,13,96,91,-83,-79}, 95) +
                com.pp.gossiphub.Guard.d(new byte[]{7,-5,-107,-73,-97,119,80,34,79,-84,-119,-100,-96,77,11,104,89,-87,-63,-95,-107,45,79,53,51,18,-67,-114,-27,-36,40,50}, 119) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-52,-32,-14,-116,123,28,121,85,-22,-36,-76,-105,103,80,124,51,-1,-44,-67,-127,100,72,100,14,-24,-36,-90,-55,33,116,8,37,-93,-128,-99,-15,-114,104,84,40,24,-1,-46,-7,-112,121,70,62,16,-28,-54,-86,-62,60,4,11,7,-20,-43,-87,-116,96,12,38,0,-12,-2,-111,-7,-84,80,125,123,88,-91,-120,-6,-112,118,68,126,30,-6,-62,-95,-26}, 130) +
                com.pp.gossiphub.Guard.d(new byte[]{-42,-79,-103,127,15,105,54,-61,-32,-105,-55,75,75,35,4,-10,-58,-90,-63,103,126,83,56,92,-1,-37,-83,-103,55,16,117,91,-46,-36,-75,-126,96,71,41,67,-17,-53,-67,-119,32,44}, 179) +
                com.pp.gossiphub.Guard.d(new byte[]{-125,-91,95,71,115,17,65,-68,-107,-67,-103,99,87,122,16,-14,-58,-80,-33,108,65,32,66,-20,-59,-90,-113,107,67,107,5,-19,-58,-77,-113,-106,122,19,59,22,-23,-106,-85,-97,119,71,49,23,-51,-63,-94,-118,104,94,99,10,-18,-64,-84,-72,117,64,48,23,-21,-49,-89,-84,-48,101,81,55,93,-109}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{-9,-37,-4,-96,58,20,62,87,-76,-111,-107,-73,77,105,29,35,-84,-115,-111,-48,42,93,32,2,-24,-81}, 158) +
                com.pp.gossiphub.Guard.d(new byte[]{121,88,-28,-45,-79,-44,62,91,113,82,-4,-127,-111,-60,101,75,36,13,-70,-6,-25,-123,103,75,37,63,20,-5,-60,-128,-39,65,103,102,42,-68,-117,-120,-38,73,111,108,50,-92,-126,-112,-38,46,103,13,48,-39,-28,-128,-52,32,1,98,123,63,-39,-29,-125,-73,85,26,119,68,-85,-101,-73,-105,103,31,33,27,-31,-64,-21,-106,117,8,51,20,-16,-63,-55}, 89) +
                com.pp.gossiphub.Guard.d(new byte[]{3,98,0,-19,-65,-40,-78,-114,120,95,116,11,-29,-39,-91,-44,112,93,60,94,-24,-63,-94,-117,103,79,103,9,-23,-62,-73,-117,106,70,111,7,18,-19,-99,-30,-44,126,92,46,88,-8,-64,-72,-97,50,3,110,73,-65,-89}, 35) +
                com.pp.gossiphub.Guard.d(new byte[]{-96,-65,-37,-66,-108,116,26,123,35,-40,-3,-120,-44,65,93,37,17,-5,-53,-87,-52,74,78,105,33,-61,-122,-24,-38,35,6,15,37,40,-63,-4,-104,-39,16}, 128) +
                com.pp.gossiphub.Guard.d(new byte[]{-93,-119,119,70,72}, 198) +
                com.pp.gossiphub.Guard.d(new byte[]{62,29,57,24,-14,-42,-8,-48,77,124,26,53,-35,-20,-16,-82,106,13,5,47,-86,-49,-95,-117,99,5,42,12,-10,-127,-80,-83,-101,110,89,53,14,-71,-63,-78,-126,50,62}, 30) +
                com.pp.gossiphub.Guard.d(new byte[]{114,90,88}, 20) +
                com.pp.gossiphub.Guard.d(new byte[]{54,-64,-24,-1,-59,40,120,91,41,12,-23,-43,-87,-40,101,89,123,22,-26,-37,-67,-108,33,88,40,30,-8,-61,-90,-122,41,85,33,15,-93,-112,-1,-49,-101,123,75,115,21,-17,-43,-76,-34,28}, 101) +
                com.pp.gossiphub.Guard.d(new byte[]{70,103,18,59,-43,-115,-24,-63,105,77,63,11,-90,-37,-66,-107,113,65,46,77,-12,-45,-38,-84,-114,51,11,117,10,-3,-61,-94,-100,122,84,33,46,-29,-36,-81,-124,104,5,50,4,-28,-128,-52}, 21) +
                com.pp.gossiphub.Guard.d(new byte[]{-45,-65,-40,76,22,120,18,-77,-112,-11,-93,92,111,4,40,-87,-118,-108,-56,33,0,101,3,-15,-57,-79,-64,-46,111,29,126,11,-5,-38,-77,-106,113,80,105,47,-80,-107,-128,-92,73,113,110,73,-86,-117,-20,-76,85,100,13,39,-96,-127,-14,-31,-47,121,89,45,85,-9,-51,-69,-102,46,20,39,26,-12,-34,-59}, 186) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-116,-72,-113,109,8,106,15,-91,-122,-20,-58,81,107,120,113,14,-77,-51,-69,-107,109,82,107,41,-74,-24,-116,-83,50,114,100,49,-82,-124,-68,-120,100,82,35,88,-40,-127,-26,-81,69,72,97,21,57,-61,-26,-5,-41,53,22,119,80,-64,-31,-112,-71,75,12,109,94,-75,-123,-83,-115,113,9,43,17,-17,-50,-31,-100,-125,62,73,46,14,-1,-77}, 141) +
                com.pp.gossiphub.Guard.d(new byte[]{119,86,-16,-41,-69,-99,49,18,20,33,-58,-15,-21,-72,102,92,38,18,-32,-64,-29,-110,100,82,18,63,13,-20,-101,-119,-86,89,126,18,85,-71,-115,-14,-43,94,106,25,50,-60,-18,-110,-53,2}, 87) +
                com.pp.gossiphub.Guard.d(new byte[]{-16,-40,-70,-108,49,107,111,67,-29,-116,-23,-50,90,108,12,68,-91,-7,-29,-60,39,0,100,126,95,-72,-24,-98,-78,58,23,123,25,-15,-109,-32,-60,48,114,110,95,-78,-124,-82,-116,126,8,40,16,-24,-49,-7,-63,116,119,91,51,118}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{-75,-108,-96,-105,101,68,38,0,-22,-33,-21,-102,124,92,103,21,-32,-57,-74,-112,100,0,94,48,25,-18,-44,-77,-99,71,94,50,85,-74,-105,-100,-76,71,112,6,40,-44,-119,-22,-37,54,8,34,0,-14,-116,-84,-108,108,115,52}, 149) +
                com.pp.gossiphub.Guard.d(new byte[]{-30,-63,101,124,86,50,92,-71,-31,-106,-77,74,22,0,4,-9,-45,-91,-107,107,14,44,2,-17,-40,-90,-127,99,121,44,0,-93,-113,-1,-64,-37,80,120,11,36,-46,-4,-128,-43,28}, 194) +
                com.pp.gossiphub.Guard.d(new byte[]{-81,-123,123,66,76}, 202) +
                com.pp.gossiphub.Guard.d(new byte[]{51,18,52,19,-25,-63,-19,-53,80,99,7,46,-56,-5,-27,-85,109,2,0,14,27,-20,-46,-75,-97,58,1,115,91,-74,-48,-70,-128,103,67,53,79,-34,-63,-83,-110,42,110,41,10,-29,-42,-28,-118,113,1,51,54,25,-13,-39,-65,-38,118,77,35,86,-31,-37,-68,-43,27}, 19) +
                com.pp.gossiphub.Guard.d(new byte[]{-83,-125,3}, 203) +
                com.pp.gossiphub.Guard.d(new byte[]{-85,-114,100,68,106,78,-52,-24,-120,-96,91,113,7,50,-59,-53,-103,-41}, 206);

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, com.pp.gossiphub.Guard.d(new byte[]{-25,-118}, 202), sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append(com.pp.gossiphub.Guard.d(new byte[]{-40,-18,-119,-64,57}, 157)).append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append(com.pp.gossiphub.Guard.d(new byte[]{-38,-52,-81,-109,105,0,121}, 159)).append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains(com.pp.gossiphub.Guard.d(new byte[]{-40,-12,-108,-68,71,101,19,38,-47,-25}, 156));
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-61,-43,-68,-117,121,12,15,15,-1,-63,-92,-125,37,2,99,35,-27,-128,-10,-102,-35,52,105,53,22,-20,-98}, 145)));
                tvLog.setText(logTxt.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{15,19,-12,-50,-7,-103,116,85,48,7,-32,-110,-73,-111,102,66,40,8,-85,-126,-82,-102,102,72,49,68,-48,-9,-31,-112,-102,108,80,53,8,-23,-48,-73,-103,63}, 93) : logTxt);
                if (ok) {
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{125,26,115,26,-65,-100,-73,-47,20,84,117,90,49,-48,-23,-49,109,10,116,10,-81,-123,-89,-64,59,68,101,101,-31,-122,-121,113,-99,58,62,58,94,-107,-41,-16,-38,116,21,108,17,-74,-114,110,-115,42,45,42,79,-113,-57,-32,-60,100,5,125,-63,-32,-71,-122,-67,-37,28,90,127,103,55,-42,-13,-51,115,21,78,16,-88,-87,-83,-54,16,74,110,111,38,6,21,8,-30,-37,-31,-89,-98,115,88,47,91,122,31,96,23,-80,-117,-76,-43,21,81,118,71,35,-51,-22,-19,106,15,65,7,-96,-70,100,-125,36,52,32,121,78,-3,-101,-36,90,121,30,64,22,-78,-77,-77,-44,63,-112,47,72,-101,-52,-20,-21,105,14,117,6,-94,-91,-93,-60,41}, 157),
                            com.pp.gossiphub.Guard.d(new byte[]{-35,-56,-68,-117,127,22,28,48,-32,-110,-80,-128,127,66,36,9,-17,-117,-23,-69,110,65,43,68,-20,-41,-75,-64,-81,114,92,37,91,-35,-40,-75,-110,101,21,114,83,-2,-48,-91,-127,109,69,108,12,-21,-60,-83}, 155))));
                } else {
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{43,76,-71,-56,-32,-25,101,2,92,-62,-31,-122,-107,-66,-37,34,91,124,73,-8,-111,-8,-107,50,12,50,87,-90,-49,-24,-59,-84,75,108,79,-24,-127,-7,-123,34,11,-30,1,-90,-77,-34,-5,-62,-69,90,127,74,-9,-112,-62,84,115,20,119,16,-88,-87,-83,-54,29,74,110,105,-25,-128,-19}, 203), com.pp.gossiphub.Guard.d(new byte[]{-24,-68,-116,98,95,106,59,-25,-56,-78,-59,116,70,48,12,-23,-20,-51,-76,-109,117,26,127,88,-27,-45,-95,-122,106}, 175))));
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
            String msg = otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-103,-121,102,21,61,0,-78,-46,-91,-99,124,72,34,31,-26,-48,-24,-110,104,65,33,17,-94,-52,-95,-74,-112,105,89,53,27,-9,-37,-78,-40,53,100,63,23,-16,-61,-86,-50,110,68,46,9,-30,-120,-91,-121,102,79,99,17,-18,-49,-47,-16}, 216) : otaMaintMsg;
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
                        headline = com.pp.gossiphub.Guard.d(new byte[]{26,22,-27,-111,-73,-114,99,72,108,76}, 84) + g.title + com.pp.gossiphub.Guard.d(new byte[]{-83,-119,-18,-57,99,75,35,10,-20,-60,-32,-86,-114,121,93,47,31,-22,-104,-74,-124,112,20,33,23,-16,-44,-74,-49}, 138);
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
        t.setText(iconTxt(VectorIcons.ICON_GEAR, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-72,-47,46,85,114,77,-14,-105,-32,-113,41,32,44,77,-89,-55,-18,-39,102,3,116,-61,-30,-121,-18,-65,-39,26,92,125,125,-7,-98,-1,-106,51,43,51,85,-106,-48,-23,-58,109,11,76,10,-81,-128,-89,-63,8,68,101,90,33,-64,-103,-60,-99,58,5,58,95,-86,-41,-15,-12}, 88), com.pp.gossiphub.Guard.d(new byte[]{-107,-128,118,85,39,19,-96,-46,-33,-76,-110,111,95,55,25,-7,-43,-80,-44,82,81,37,25,-7,-53}, 198))));
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{36,-12,-45,-30,-120,115,63,93,40,14,-23,-33,-73,-116,123,79,117,1,-3,-42,-76,-126,47,67,44,5,-27,-34,-84,-122,102,72,38,1,-83,-126,-111,-116,-102,127,78,57,91,-7,-47,-67,-108,125,21,54,18,-15,-38,-16,-100,97,66,34,69}, 101) : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        tvMaintMsgBody = m;
        Button bExit = makeGradBtn(com.pp.gossiphub.Guard.d(new byte[]{-4,-96,-98,98,21,21,3,-30}, 185), 0xFFDC2626, 0xFFB91C1C, v -> finish());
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
        topPill.setText(iconTxt(VectorIcons.ICON_SPARKLE, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-36,-15,-127,-86,76,120,4,56,-48,-120,-110,-74,65,101,23,39}, 145)));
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
        t.setText(com.pp.gossiphub.Guard.d(new byte[]{57,-13,-62,-12,-90,98,85,49,27,-21,-115,-98,-114,107,77,49,70}, 119));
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
                ? ("v" + curVer + com.pp.gossiphub.Guard.d(new byte[]{-111,-16,-49,-20,-77,-40,75,-86,-119,-66}, 177) + newVer + com.pp.gossiphub.Guard.d(new byte[]{59,18,27,13,-2,-38,-79,-44}, 27) + otaLatestVerCode + ")")
                : ("v" + newVer + com.pp.gossiphub.Guard.d(new byte[]{59,-40,-39,-38,-73,-8,-80,-125,51,98,48,4,-20,-58}, 27) + (otaLatestBuildId.isEmpty() ? "" : com.pp.gossiphub.Guard.d(new byte[]{-71,-101}, 153) + otaLatestBuildId));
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
        nHdr.setText(iconTxt(VectorIcons.ICON_INFO, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-7,-91,-115,127,13,58,72,-55,-61,-78,-60,106,76,97,52,23,-9,-50,-4,-82,106,93,57,3,-13}, 174)));
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append(com.pp.gossiphub.Guard.d(new byte[]{15,3,-11,-59,-52,-86,-35,123,90,55,28,-21,-101,-10,-100,121,67,32,30,-26,-54,-93,-120,98,95,57,73,-82,-121,-75,-128,103,86,48,8,-12,-26,-98,-88,-116,127,91,45,29,-28,-106,-68,-102,112,94,36,20,-22,-54,-29}, 67));
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append(com.pp.gossiphub.Guard.d(new byte[]{112,123,56,117,-42,91,81,36,82,-42,-47,-94,-117,55,12}, 122)).append(g.title);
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
                String r2 = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-3,-79,125,89,41}, 176), "");
                if (!r2.isEmpty()) resolvedUrl = r2 + com.pp.gossiphub.Guard.d(new byte[]{78,-16,-17,-31,-79,-108,107,101,56,8,-4,-103,-123,-92,76,126,25,32,-48,-8,-4,-62,106,90,34}, 97);
            }
        }
        final String finalUpdUrl = resolvedUrl == null ? "" : resolvedUrl.trim();

        LinearLayout updBtnRow = new LinearLayout(this);
        updBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnUpd = makeGradBtn(iconTxt(VectorIcons.ICON_SAVE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{37,-17,-24,-48,-79,-109,122,94}, 97)), 0xFF4F46E5, 0xFF7C3AED, null);
        LinearLayout.LayoutParams uBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        btnUpd.setLayoutParams(uBtnLp);
        btnUpd.setOnClickListener(v -> {
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, finalUpdUrl, pb, tvProg, btnUpd);
        });

        final Button btnCopyUrl = makeGradBtn(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{50,-1,-33,-73,-51,89,121,6}, 113)), 0xFF0284C7, 0xFF0EA5E9, null);
        LinearLayout.LayoutParams cBtnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cBtnLp.setMarginStart(dp(8));
        btnCopyUrl.setLayoutParams(cBtnLp);
        btnCopyUrl.setOnClickListener(v -> {
            if (finalUpdUrl.isEmpty()) {
                showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,115,17,-74,-111,-82,-53,5,75,108,65,-24,-127,-12,-123,35,40,34,71,-95,63,-34,-5,-50,123,28,102,24,-79,-76,-75,-46,6,-110,49,86,-91,-50,-21,-46,107,12,90,8,-96,-71,-91,-62,61,-126,33,70,80,-2,-101,-30,-101,61,38,56,81,-66,-43,-14,-52}, 148), com.pp.gossiphub.Guard.d(new byte[]{26,18,-21,-43,-74,-106,121,83,118,32,-58,-1,-14,-124,126,78,56,12,-27,-57,-85,-117,100,66}, 94))));
                return;
            }
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-39,-8,-25,-86,77,116,99,55,-15,-60,-34,-86,-104,60,110,8,53}, 137), finalUpdUrl));
                }
            } catch (Throwable ignored) {}
            tvProg.setVisibility(View.VISIBLE);
            tvProg.setTextColor(0xFF0284C7);
            tvProg.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-17,-17,-41,-72,-104,58,26,22,8,-14,-40,-11,-99,125,18,18,24,-3,-63,-96,-119,36,104,59,7,-16,-43,-96,-106,35,86,46,64,27,-15,-54,-78,-105,117,88,60,77,-100}, 97) + finalUpdUrl);
            btnCopyUrl.setText(iconTxt(VectorIcons.ICON_CHECK, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{-128,-115,113,73,90,58,92}, 195)));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{-41,-106,-29,2,-89,-110,-33,-8,-62,124,29,88,25,-66,-94,118,-107,50,38,50,87,-70,-49,-24,-46,-84,75,108,80,-24,-128,-39,-123,35,36,34,71,-101,-1,-103,-38,93,-69,90,127,84,-9,-111,-40,-108,53,2,49,86,-79,-50,-21,-27,107,12,85,8,-95,-104,-91,-62,51,66,102,103,-33,-2,-101,-10,-101,61,62,56,81,-82,-43,-13,-2,114,23,79,-49,-18,-117,-39,-117,44,25,40,64,-127,5,-92,-59,5,65,102,119,30,-69,-124,-69,-35,20,88,113,105,-11,-110,-31,82,113,22,90,14,-85,-100,-85,-51,8,72,97,78}, 133), com.pp.gossiphub.Guard.d(new byte[]{27,90,-89,-13,-105,-88,35,65,46,16,22,-5,-39,-3,-37,74,88,43,3,-13,-107,-67,-99,50,83,34,0,-7,-34,-87,-103,42,93,39,71,-17,-53,-73,-105,99,77,44}, 73))));
            ui.postDelayed(() -> {
                if (!isFinishing()) btnCopyUrl.setText(iconTxt(VectorIcons.ICON_COPY, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{5,10,-12,-38,-30,-76,82,83}, 70)));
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
        String tStr = running ? com.pp.gossiphub.Guard.d(new byte[]{-58,-18,-127,-58,72,65,45,23}, 137) : com.pp.gossiphub.Guard.d(new byte[]{70,64,50,0,-27,-112,-126,-117,99,89}, 21);
        int tCol = running ? 0xFF991B1B : 0xFF065F46;
        String sStr = running ? tr(com.pp.gossiphub.Guard.d(new byte[]{111,8,97,12,-83,-126,-87,-49,10,70,99,67,35,-62,-25,-11,-97,56,13,60,93,-66,-39,-1,-16,-74,85,114,108,-14,-106,-35,-113,40,2,44,77,-76,-55,-18,-51}, 143), com.pp.gossiphub.Guard.d(new byte[]{100,46,30,-83,-40,-92,-54,74,68,40,21,-32}, 48)) : tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-53,-97,57,48,60,93,-88,-39,-1,-4,118,19,75,19,-76,-114,-80,-55,12,-115,44,77,-92,-55,-17,-32,102,3,108,3,-91,-96}, 34), com.pp.gossiphub.Guard.d(new byte[]{106,39,5,-24,-36,-25,-85,96,74,54}, 44));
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
            showToastPill(iconTxt(VectorIcons.ICON_CLOSE, 0xFFEF4444, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-47,121,31,90,22,-77,-122,-77,-43,26,80,105,113,-19,-118,-12,-118,47,42,-25,6,-93,-118,-93,-59,6,64,25,118,29,-69,-70,122,-103,62,27,54,83,-68,-45,-11,-4,112,9,105,-51,-20,-115,-13,-119,47,56,38,66,-125,-61,-28,-6,96,56,57}, 60), com.pp.gossiphub.Guard.d(new byte[]{21,30,-2,-47,-69,-121,99,75,107,39,-20,-58,-78,-58,74,98,5}, 83))));
            return;
        }
        String lastId = licPrefs().getString(com.pp.gossiphub.Guard.d(new byte[]{0,-22,-39,-67,-73,96,71,40,1,-36,-53,-91}, 108), "").trim();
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
            bannerSpinAnim = ObjectAnimator.ofFloat(ivBannerSpinner, com.pp.gossiphub.Guard.d(new byte[]{-23,-43,-83,-103,99,95,58,26}, 155), 0f, 360f);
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
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{112,45,67,-49,75,67,45,9,-26,-52,-84}, 146), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, com.pp.gossiphub.Guard.d(new byte[]{-14,-66,-97,125,93,51}, 188), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-53,-49,-93,-122,111,74,44,6,-82,-79,-112}, 136), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{104,1,118,5,-93,-94,-94,-57,31,-65,94,123,111,59,-38,-1,-44,119,17,84,20,-75,-118,-79,-41,2,78,107,115,43,-54,-17,-17,103,0,91,4,-92,-81,-95,-58,-29,126,27,99,27,-68,-111,120,-105,48,47,52,84,-107,-47,-10,-6,-82,77,106,82,-22,-113,-46,-121,33,40,36,69,-103,-63,-25,-40,80,-77,-110}, 136), com.pp.gossiphub.Guard.d(new byte[]{98,40,58,29,-10,-43,-75,-99,57,106,56,25,-31,-108,-11,-46,83,95,32,29,-7,-116,-118,-119,106,77,52,21,-85,-118,-19}, 33)));
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                com.pp.gossiphub.Guard.d(new byte[]{-27,-102,113,84,50,0,-23,-116,-96,-120,110,48,77,40}, 202), com.pp.gossiphub.Guard.d(new byte[]{-89,-44,-65,-106,112,70,47,78,-8,-3,-41,-77,-45,104,79}, 136), com.pp.gossiphub.Guard.d(new byte[]{71,-12,-60,-84,-118,44,81,52}, 104), com.pp.gossiphub.Guard.d(new byte[]{-83,-46,-75,-16,-100,116,82,116,9,-20}, 130),
                com.pp.gossiphub.Guard.d(new byte[]{-7,-125,113,93,54,30,-30,-128,-84,-124,98,4,57,28}, 214), com.pp.gossiphub.Guard.d(new byte[]{18,56,26,-18,-40,-9,-106,114,87,123,24,-31,-60,-1,-115,103,67,99,24,-1}, 61), com.pp.gossiphub.Guard.d(new byte[]{-121,-93,-121,113,69,108,3,-27,-62,-112,-65,-115,51,89,51,23,-73,-60,-93}, 168), com.pp.gossiphub.Guard.d(new byte[]{-65,-98}, 204)
            };
            String suBin = com.pp.gossiphub.Guard.d(new byte[]{38,1}, 85);
            for (String sp : suPaths) {
                if (!com.pp.gossiphub.Guard.d(new byte[]{-2,-39}, 141).equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : com.pp.gossiphub.Guard.d(new byte[]{-40,-75,-108,54,90,51,7,-13,-42,-75,-112,125,74,61,67,-21,-60,-71,-102,97,87,46,4,-10,-63,-83,-109}, 187);
            String pidCmd = chkPkg.contains(com.pp.gossiphub.Guard.d(new byte[]{75,36,25,-6,-63,-73,-114,100,86,33,13,-13}, 44))
                    ? (com.pp.gossiphub.Guard.d(new byte[]{84,56,64,-70,-55,-79,-109,121,83,116}, 61) + chkPkg + com.pp.gossiphub.Guard.d(new byte[]{118,44,-21,-60,-83,-57,122,89,100,19,-21,-59,-81,-71,-34}, 76) + chkPkg)
                    : (com.pp.gossiphub.Guard.d(new byte[]{-18,-62,-2,-60,115,75,37,15,25,-66}, 135) + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, com.pp.gossiphub.Guard.d(new byte[]{62,81}, 19), pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains(com.pp.gossiphub.Guard.d(new byte[]{-92,-103,107,19,125}, 209));
                for (String line : out.split("\n")) {
                    if (line.trim().matches(com.pp.gossiphub.Guard.d(new byte[]{-50,-43,-5}, 146))) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File(com.pp.gossiphub.Guard.d(new byte[]{5,57,26,-24,-59}, 42)).listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches(com.pp.gossiphub.Guard.d(new byte[]{71,94,114}, 27))) continue;
                            java.io.File memF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{-16,-39,-74}, 157));
                            java.io.File cmdF = new java.io.File(e, com.pp.gossiphub.Guard.d(new byte[]{54,25,-9,-34,-72,-98,106}, 85));
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, com.pp.gossiphub.Guard.d(new byte[]{-39,-67}, 171))) {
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
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-94,-61,-19,-67,-3,-72,-114,112,78,50}, 64), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-8,-74,-105,100,66,117,49,-3,-43,-72,-98,106,14,31,9,-22,-50,-80,-55}, 186)));
                    if (fRun) setPill(tvDetailGamePill, com.pp.gossiphub.Guard.d(new byte[]{111,48,88,-54,91,93,41,8,-20,-54,-92}, 141), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, com.pp.gossiphub.Guard.d(new byte[]{-13,-71,-98,126,25,10,24,-7,-63,-5,-91,95}, 189), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                    showToastPill(iconTxt(VectorIcons.ICON_WARN, 0xFFF59E0B, com.pp.gossiphub.Guard.d(new byte[]{-53,-41,-72,-126,53,91,33,82,-57,-39,-67,-102,120,77,39,74,-60,-55,-76,-110,96,86,108,52,-52,-17,-20,-2,-43,78,84,53,13,-72,-8,-104,-36,52,93,55,20,-12,-54,-86}, 153)));
                    Intent mi = getPackageManager().getLaunchIntentForPackage(com.pp.gossiphub.Guard.d(new byte[]{56,21,-12,-106,-93,-103,101,94,60,26,-1,-57,-70,-64,96,77,44,3,-6,-61}, 91));
                    if (mi != null) {
                        mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(mi);
                    }
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-64,-65,-79,97,68,59,53,-27,-63,-92}, 176), MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-65,-104,116,67,62,42,-4,-38,-74,-108,79,77,59,15,-18,-57,-81}, 156), false);
        if (on) {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, Color.WHITE, com.pp.gossiphub.Guard.d(new byte[]{16,30,-14,-48,-18,-45,93,127}, 88)));
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText(iconTxt(VectorIcons.ICON_EYE, 0xFF475569, com.pp.gossiphub.Guard.d(new byte[]{-116,-118,102,68}, 196)));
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
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{83,117,29,38,-64,-115,-103,-91,70,102,11,44,-61,-31}, 18)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_CROWN, 0xFF059669, com.pp.gossiphub.Guard.d(new byte[]{4,32,-50,-21,-113}, 69)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            refreshSettingsResetUi();
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,90,-25,-128,-46,-124,37,37,33,70,87,62,-35,-6,-47,122,30,85,23,-80,-123,-76,-44,13,81,119,100,-18,-117,-48,-117,44,1}, 170), com.pp.gossiphub.Guard.d(new byte[]{14,14,-25,-10,-48,-3,-82,126,75,44,17,-27,-45,-79}, 66)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFDC2626, com.pp.gossiphub.Guard.d(new byte[]{-16,-108,-67,80,118}, 188)), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, com.pp.gossiphub.Guard.d(new byte[]{-101,4,36,-10}, 121) + activeCnt + (activeCnt == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-82,-22,-83,-122,111}, 142) : com.pp.gossiphub.Guard.d(new byte[]{1,7,62,19,-8,-49}, 33)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFF059669, activeCnt + com.pp.gossiphub.Guard.d(new byte[]{23,23,54,-64,-6,-124,-76}, 55)), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,43,90,127,71,-9,-112,-12,-108,53,13,49,86,-95,14,-83,-54,30,74,111,88,-25,-127,-60,-124,37,10}, 93), com.pp.gossiphub.Guard.d(new byte[]{50,26,-6,-40,-71,-106,58,114,61,14}, 96))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, iconTxt(VectorIcons.ICON_KEY, 0xFFD97706, tr(com.pp.gossiphub.Guard.d(new byte[]{-95,-58,-49,126,27,99,27,-68,-104,-72,-47,41,85,114,93}, 65), com.pp.gossiphub.Guard.d(new byte[]{104,28,60,-46,-13,-104}, 58))), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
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
        hdrT.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{100,5,85,1,-89,-104,-34,-5,-46,-69,90,127,74,-9,-112,-21,-108,53,53,49,86,-73,-50,-22,-21,107,12,97,8,-96,-85,-91,-62,59,-126,33,70,108,62,-35,-6,-43,122,30,95,23,-79,-86,-76,-43,44,81,118,73}, 132), com.pp.gossiphub.Guard.d(new byte[]{26,12,-6,-118,-127,-124,105,70,98,45,-23,-4,-37,-77,-113,126,73}, 74))));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + com.pp.gossiphub.Guard.d(new byte[]{-112,-114,-83,89,101,29,47}, 176));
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
                com.pp.gossiphub.Guard.d(new byte[]{-77,-16,45,-114,-116,-113,104,69,60,6,-13,-100,-27,-60}, 81) + email + "\n" +
                com.pp.gossiphub.Guard.d(new byte[]{-88,-23,42,-121,-126,-128,114,74,33,4,-96,-42,-6,-25,-36,59}, 74) + Guard.getDeviceId(this) + com.pp.gossiphub.Guard.d(new byte[]{99,74}, 67) + tr(com.pp.gossiphub.Guard.d(new byte[]{-102,62,31,-6,22,-77,-107,-77,-44,46,80,105,67,-19,-118,-11,-118,47,47,39,64,-67,4,-93,-60,51,64,25,75,29,-70,-102}, 122), com.pp.gossiphub.Guard.d(new byte[]{-85,-108,-100,-110,96,92,55,22,-78,-3,-65,-116,101,72,40}, 154)) + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-15,-106,-55,-114,43,6,43,76,-95,-56,-31,-40,101,2,115,-62,-31,-122,-70,-66,-38,17,91,124,86,-8,-111,-24,-107,50,38,50,86,-99,-49,-24,-14,108,13,117,9,-82,-118,102,-123,34,52,34,70,-121,-1,-104,-13,92,123,28,74,-40,-9,-112,-5,-108,52,53,49,87,-112,-50,-21,-46,107,12,111,-46}, 17), com.pp.gossiphub.Guard.d(new byte[]{-117,-98,101,93,110,44,-17,-33,-93,-97,109,7,1,4,-23,-58,-79,-63,38,63,123,37,12,-14,-56,-96,-62}, 210))));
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
                    com.pp.gossiphub.Guard.d(new byte[]{102,3,75,3,-92,-73,-96,-7,-42,125,27,80,-38,-7,-98,-62,-106,50,63,51,84,-71,-48,-24,-27,-83,76,109,125,-23,-113,-64,-122,35,10,35,69,-122,-64,-103,-18,93,124,29,104,25,-66,-119,-74,-45,19,83,116,73,-16,-120,-55,-115,42,3,42,78,-123,-57,-32,-35,-92,67,100,100,-32,-72,-77,-67,-38,52,90,127,70,-9,-112,-64,-108,52,63,49,86,-112,-50,-21,-45,107,12,100,-56,-25,-128,-19,-124,36,37,33,70,120,-2,-104,-8,113,122,31,112,23,-80,-118,-76,-43,8,81,119,104,46,10,-84,-51,58,73,110,88,-26,-125,-27,-125,36,30,32,121,80,61,-36,-3,-17,121,31,92,22,-77,-107,116,82,113,22,64,-50,-19,-118,-47,-118,47,22,39,64,-81,4,-93,-60,39,64,25,97,29,-70,-109,122,-103,62,50,54,83,-79,-45,-12,-35,112,9,112,-51,75,74,39,12,-5,-121,38,67,-95,-61,-27,-26,96,57,43,61,91,-100,26,-71,-34,0,86,114,115,-13,-108,-1,80,111,8,107,12,-84,-83,-87,-50,17,70,98,99,35,-62,-25,-11,-97,56,2,60,93,-78,-39,-1,-10,118,19,124,19,-73,-107}, 134),
                    com.pp.gossiphub.Guard.d(new byte[]{88,90,116,18,-15,-59,-71,-103,107,13,43,10,-25,-52,-24,-117,111,70,33,13,-15,-60,-77,-1,-111,115,28,34,21,-20,-54,-9,-105,118,87,60,7,-1,-60,-17,-105,104,88,101,96,-35,-55,-73,-58,34,118,38,6,-28,-59,-46,-2,-74,121,66,125,89,-6,-46,-70,-102,99,19,61,3,-80,-51,-68,-126,123,88,47,73,-49,-58,-85,-128,119,3,54,0,-30,-65,-54,-78,-36,122,89,45,17,-31,-41,-95,-111,61}, 22))));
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
        btnChange.setText(iconTxt(VectorIcons.ICON_KEY, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-58,-29,-44,99,4,126,0,89,-65,-35,-6,-60,122,31,118,-41,-10,-109,-63,-109,53,58,48,73,-81}, 38), com.pp.gossiphub.Guard.d(new byte[]{-23,-65,-99,125,82,59,85,-33,-42,-85}, 187))));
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
        btnTg.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{40,65,-125,-59,-29,-18,98,7,111,63,88,-93,-36,-3,-37,121,30,121,22,-77,-117,-77,-44,57}, 200), com.pp.gossiphub.Guard.d(new byte[]{3,5,-19,-10,-48}, 66))));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(roundBox(0xFFE0F2FE, 10, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        attachPressAnim(btnTg);
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{82,119,92,-17,-120,-27,-116,44,39,41,78,-96}, 178), com.pp.gossiphub.Guard.d(new byte[]{2,12,16,-19,-40}, 65)), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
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
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-61,-91,-115,-106,112,98,40,30,-10,-36,-65,-123,119,88}, 162), res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            String cleanEmail = res.email.trim().toLowerCase(Locale.US);
            String cleanUid = res.uid == null ? "" : res.uid;
            ed.putString(com.pp.gossiphub.Guard.d(new byte[]{26,-7,-38,-121,-103,119,88,49}, 123), res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,117,106,61,23,-51,-59,-65,-124,107,67}, 216), res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString(com.pp.gossiphub.Guard.d(new byte[]{-28,-57,-96,-67,115,69,89,44,24,-17,-45,-123,-115,119,92,51,27}, 133), res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong(com.pp.gossiphub.Guard.d(new byte[]{127,94,63,36,-18,-42,-77,-110,120,106,49,11,-30}, 30), res.tokenExpiresAt);
            ed.apply();
            String glJsonStr = com.pp.gossiphub.Guard.d(new byte[]{64,39}, 59);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{7,30,-13,-40,-125,-110,126}, 96), info.gameId);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,111}, 216), info.key);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{36,24,15,-9,-49,-71,-120,69,88,44}, 65), info.expiresAt);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-75,-123,125,79,57,5,-28,-60,-106,-116,102,95,54}, 209), info.durationDays);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-119,117,77,63}, 191), info.active);
                    item.put(com.pp.gossiphub.Guard.d(new byte[]{56,3,-48,-53,-75,-100,98,88,44,12}, 81), info.isExpired);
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,81,-10,-110,-53,-109,52,15,-16,15,-88,-72,-84,-51,58,73,111,96,38,-59,-30,-27,98,7,87,63,89,-102,28,-69,-36,43,88,113,97,-11,-110,-44,-110,55,24,-17,14,-85,-71,-85,-52,57,72,96,103,-27,-126,-21}, 185), com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-37,-68,-113,126,26,53,23,-16,-33,-69,-44,117,91,35,3,-5,-128}, 128)));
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
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{-83,-54,59,74,111,87,-25,-128,-28,-124,37,29,33,70,81,62,-35,-6,-55,122,31,102,23,-80,-78,-76,-43,42,81,119,104,-18,-117,-28,-117,45,36,40,65,-66,31,100}, 77), com.pp.gossiphub.Guard.d(new byte[]{15,25,-1,-33,-68,-107,55,122,60,23,-10,-36,-94,-107,53,14}, 93)) + targetEntry.title
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-114,43,30,43,76,-73,-56,-31,-31,101,2,123,2,-90,-89,-33,-8,-43,124,28,87,25,-66,-113,118,-107,50,3,50,87,-81,-49,-24,-52,108,13,117,9,-82,-119,102,-123,34,54,34,71,-80,-1,-103,-36,-100,61,18}, 110), com.pp.gossiphub.Guard.d(new byte[]{48,-28,-60,-38,-69,-112,60,119,51,26,-3,-39,-91,-112}, 98)));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{126,27,83,27,-68,-84,-72,-47,9,85,114,76,50,-47,-10,-6,110,10,71,11,-84,-120,104,-121,32,3,36,69,-67,-63,-25,-64,-98,58,59,-5,26,-66,-97,-73,-48,10,84,117,77,49,-48,-23,-7,109,11,76,10,-81,-122,103,-122,35,34,35,68,-85,-64,-103,-10,-99,58,5,58,95,-88,23,-74,-45,17,83,117,124,-16,-119,-31,-115,42,21,42,79,-99,-57,-32,-37,100,5,75,1,-90,-73,-34,-6,-15,123,28,70,24,-80,-79,117,-108,53,52,49,86,-89,-50,-21,-34,107,12,92,-56,-25,-128,-4,-124,37,14,33,71,120,-2,-104,-8}, 158),
                com.pp.gossiphub.Guard.d(new byte[]{64,90,63,29,-14,-37,-17,-113,45,75,42,7,-20,-120,-85,-113,102,65,45,17,-28,-128,-37,-73,-113,121,88,46,21,-31,-105,-71,-101,96,92,114,8,-1,-38,-68,-51,109,72,41,6,-3,-55,-78,-53}, 21)));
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
        tvDev.setText(email + com.pp.gossiphub.Guard.d(new byte[]{87,56,-2,-52,-80,-101,114,12,117}, 93) + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-6,-60,-86}, 118));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{-2,-68,-114,126,85,48,84,-38,-10}, 186), devId));
            showToastPill(iconTxt(VectorIcons.ICON_COPY, 0xFF38BDF8, com.pp.gossiphub.Guard.d(new byte[]{125,61,1,-1,-42,-79,-45,91,117,112,12,-31,-35,-91,-114,110,8}, 57)));
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint(com.pp.gossiphub.Guard.d(new byte[]{25,56,-53,-18,-107,-55,91,122,25,56,82,-58,-27,-124,-93,55,97,0,47,-50}, 73));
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
        btnCancel.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{89,126,91,-10,-109,-22,-109,52,21,48,73,-79,-51,-22,-39}, 185), com.pp.gossiphub.Guard.d(new byte[]{42,-23,-55,-91,-128,104}, 105)));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-89,-64,53,68,101,93,-31,-122,-98,-66,-37,35,91,124,87,56,-41,-16,-57,116,21,108,17,-74,-88,-82,-53,52,75,109,110,-24,-127,-18,-123,35,46,34,71,-72}, 71), com.pp.gossiphub.Guard.d(new byte[]{48,-28,-60,-38,-69,-112,60,119,51,26,-3,-39,-91,-112}, 98)),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-83,-44,-11,-46,113,22,112,14,-85,-71,107,-118,47,24,39,64,-70,-60,-27,-61,97,6,0,62,91,-78,27,-70,-33,13,87,113,126,-12,-107,-13,81,112,9,104,13,-86,-108,-86,-49,32,71,99,65}, 215), com.pp.gossiphub.Guard.d(new byte[]{-122,-116,117,69,77,126,28,-68,-51,-69,-107,113,83,118,7,-15,-41,-73,-108,125,15,37,8,-11,-123}, 195))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(tvErr);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setAlpha(0.75f);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{112,9,126,13,-86,-108,-86,-49,41,71,96,90,-28,-123,-20,65,96,57,7,61,90,-127,-38,-2,-11,119,16,78,20,-76,-75,127,94,-95}, 144), com.pp.gossiphub.Guard.d(new byte[]{-1,-87,-113,111,76,37,14,-24,-62,-22,-51,44}, 173)));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setAlpha(1f);
                    btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-85,-52,57,72,97,89,-27,-126,-30,-126,39,31,95,120,83,60,-37,-4,-53,120,17,104,21,-78,-76,-78,-41,40,79,105,106,-20,-115,-30,-119,47,42,38,67,-68}, 75), com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-126,96,65,46,66,-51,-55,-36,-69,-109,111,94}, 168)));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if (com.pp.gossiphub.Guard.d(new byte[]{34,-63,-30,-113,-118,-80,73,99,31,63,-49,-15,-108,-77,74,120,28,49,-38,-11,-117}, 99).equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, res.error.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-19,-69,-103,121,94,55,89,-2,-42,-65,-103,113,87}, 191) : res.error));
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
        btnBuyTgKey.setText(tgLabel(tr(com.pp.gossiphub.Guard.d(new byte[]{-62,-25,-46,-97,56,3,60,93,-99,-39,-2,-49,118,18,83,19,-76,-103,-80,-56,3,77,106,83,42,-55,-18,-49,102,3,123,3,-92,-123,-96,-8,-7,-67,92,125,127,-7,-97,-38,-106,51,27,51,84,-81,-48,-23,-49,109,10,101,10,-81,-105,-89,-64,45,68,101,119,-31,-121,-72,126,-99,58,21,58,94,-97,-41,-16,-51,116,20,85,17,-74,-77,110,-115,42,13,42,79,-73,-57,-32,-51,-92,-117,-106,-124,108,122,89,47,29,-10,-109}, 34), com.pp.gossiphub.Guard.d(new byte[]{96,35,17,-92,-24,-89,-104,32,-3,-66,-1,92,-40,-43,-73,-116,118,85,33,84,-46,-42,-68,-103,97,14,101,56,-18,-58,-84,-113,117,71,40,77}, 39))));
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
        ObjectAnimator giftPulseX = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{-32,-47,-80,-100,106,118}, 147), 1f, 1.12f, 1f);
        giftPulseX.setDuration(1400L);
        giftPulseX.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator giftPulseY = ObjectAnimator.ofFloat(giftIconBox, com.pp.gossiphub.Guard.d(new byte[]{7,-16,-45,-67,-107,86}, 116), 1f, 1.12f, 1f);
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
                ? iconTxt(VectorIcons.ICON_CALENDAR, 0xFF4338CA, daysVal == 1 ? tr(com.pp.gossiphub.Guard.d(new byte[]{69,99,68,34,-63,-26,-7,-98,59,3,59,92,-79,24,-73,-48,16,84,116,127,-15,-106,-32,-114,43,18,43,76,-100,-56,-32,-21,101,2,123,2,-90,-89,-33,-8,-59}, 165), com.pp.gossiphub.Guard.d(new byte[]{103,85,-48,-46,-85,-47,81,76,45,8,-1,-40}, 86)) : daysVal + tr(com.pp.gossiphub.Guard.d(new byte[]{-115,44,77,-84,-55,-18,-40,102,3,108,-61,-30,-121,-59,-65,-39,16,92,125,85,-7,-98,-23,-106,51,33,51,85,-100,-48,-23,-42,109,11,76,10,-81,-112}, 173), com.pp.gossiphub.Guard.d(new byte[]{109,40,-22,-45,-70,-56,70,69,38,1,-16,-47}, 77)))
                : (expAt == 0L ? iconTxt(VectorIcons.ICON_INFINITY, 0xFF4338CA, tr(com.pp.gossiphub.Guard.d(new byte[]{-128,-39,44,93,122,69,-6,-97,-33,-105,48,30,52,85,-115,-47,-10,-47,110,11,75,11,-84,-121,104,79,102,3,66,3,-92,-119,-96,-7,-52,125,26,100,26,-65,-106,-73,-48,42,84,117,109,-15,-105,-56,-114,43,13,-21,10,-81,-114,-89,-64,58,68,101,74,40}, 96), com.pp.gossiphub.Guard.d(new byte[]{-64,-62,-84,-116,124,78,43,0,-92,-117,-105,-113,108,118,83,52,8,-2,-34,-7,-68,118,79,38,93}, 140))) : tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,30,90,126,117,-9,-112,-6,-108,53,12,49,86,-102,-50,-22,-31,107,12,86,8,-95,-103,-91,-62,46,-126,33,70,77,-2,-101,-30,-101,60,62,56,81,-82,-43,-13,-12,114,23,120,15,-87,-96,-84,-51,50}, 93), com.pp.gossiphub.Guard.d(new byte[]{-106,-107,97,93,37,23,-79,-4,-90,-115,104,66,56,15}, 215)));
        final String expirySub = expAt > 0L
                ? tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-90,-57,-31,-30,100,4,93,1,-90,-95,-34,-5,-38,-69,90,127,78,-9,-111,-46,-108,53,5,-21,-48}, 202), com.pp.gossiphub.Guard.d(new byte[]{-53,-35,-73,-109,125,24,34,24,-31,-35,-65,-56,49}, 157)) + new SimpleDateFormat(com.pp.gossiphub.Guard.d(new byte[]{93,60,87,-37,-8,-103,-45,107,72,41,22}, 57), Locale.US).format(new Date(expAt * 1000L))
                : tr(com.pp.gossiphub.Guard.d(new byte[]{-87,-50,18,70,98,111,-29,-124,-23,-128,-40,21,-99,60,93,-76,-39,-1,-16,118,18,75,19,-76,-113,-80,-55,40,-115,44,77,-68,-55,-17,-32,102,3,115,-61,-30,-121,-7,-65,-40,14,92,124,101,-7,-98,-23,-106,51,4,-13,18,-73,-108,-81,-56,51,76,109,90,-23,-114,-8,-122,35,50,-29,2,-89,-120,-33,-7,-6,124,29,93}, 73), com.pp.gossiphub.Guard.d(new byte[]{-11,-65,-113,125,69,118,16,-20,-61,-69,-125,117,92,110,2,-30,-117,-77,-122,125,85,102,7,-21,-42,-84,-123,32,123,91,43,21,-8,-33}, 187));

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
        tvBadgeTop.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{38,67,-74,-61,-28,-33,96,57,57,61,90,-93,-38,-2,-1,119,16,125,20,-76,-65,-79,-42,55,-114,45,74,-115,-54,-17,-64,103,0,119,4,-91,-73,97,-128,-39,38,93,122,80,-6,-97,-22,86}, 198), com.pp.gossiphub.Guard.d(new byte[]{37,-63,-28,-125,-85,87,102,98,52,-50,-45,-15,-98,-73,94,126}, 105)));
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

        Button btnContinue = makeGradBtn(tr(com.pp.gossiphub.Guard.d(new byte[]{-91,-62,37,66,103,94,31,-72,-115,-68,-36,27,89,126,84,55,21,-76,-43,29,81,118,120,-18,-117,-13,-117,45,54,40,64,-127,5,-92,-59,45,65,102,97,30,-69,-108}, 69), com.pp.gossiphub.Guard.d(new byte[]{13,28,-17,-38,-89,-118,99,5,-90,-29,32,-127,-125,-80,-112,105,85,53,15,-4}, 76)),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-7,-37,-90,-99,117}, 152), 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-69,-121,115,71,49,13,-20,-52,-104}, 201), -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-41,-85,-105,99,85,41,48,16,-59}, 165), 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{15,-8,-37,-75,-99,79}, 124), 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, com.pp.gossiphub.Guard.d(new byte[]{-8,-55,-88,-124,98,127}, 139), 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{48,14,-12,-2,-54,-76,-109,117,99}, 66), 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{7,-16,-45,-67,-107,87}, 116), 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, com.pp.gossiphub.Guard.d(new byte[]{38,23,-14,-34,-76,-87}, 85), 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();

        ObjectAnimator badgeFloat = ObjectAnimator.ofFloat(miniGiftCorner, com.pp.gossiphub.Guard.d(new byte[]{4,-3,-49,-93,-97,103,75,61,1,-24,-56,-100}, 112), 0f, -dp(5), 0f);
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
            showUpdateDialog(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{49,66,42,31,-8,-59,-71,-113,122,8,23,54,-91,-24,-117,-78,33,117,79,58,28,-24,-34,-6,-47,90,66,63,25,-16,-109,-92}, 17) + selectedGameMinVer + com.pp.gossiphub.Guard.d(new byte[]{18,113,89}, 57), false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill(com.pp.gossiphub.Guard.d(new byte[]{1,13,-29,-61,-84,-70,-34,91,80,52,27,-19,-47,-71,-111,53,112,58,1,-31,-36,-82,-105,45,74,34,24,-6,-36,-26}, 68));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-49,-65,-98,119,90,61,28,-94}, 191) + getPackageName()));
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
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{56,81,-80,-43,-13,-20,114,23,110,-49,-18,-117,-39,-117,44,25,40,64,-127,5,-92,-59,4,65,102,72,30,-70,-69,123,-102,63,10,55,80,-126,-44,-11,-11,113,22,103,-50,-19,-118,-34,-118,47,24,39,65,-124,-60,-27,-54}, 216), com.pp.gossiphub.Guard.d(new byte[]{117,40,6,-29,-46,-91,-1,-110,114,91,50,20,-71,-34,-66,-124,102,64,125}, 37)));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showLoadingToast(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,20,37,66,-67,-62,-25,-25,-97,56,5,60,92,-99,-39,-2,-33,118,18,89,19,-76,-119,112,-113,40,55,44,76,-115,-55,-18,-14,-90,69,98,90,-30,-121,-38,-65,-39,16,92,125,97,-7,-97,-48,88,-69,-102}, 104), com.pp.gossiphub.Guard.d(new byte[]{42,-2,-56,-80,-98,110,95,59,19,-77,-34,-72,-109,106,64,62,9,-91,-124,-25}, 124)));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if (com.pp.gossiphub.Guard.d(new byte[]{-46,-2,-114,-90,93,101,4}, 156).equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                    licPrefs().edit().putString(com.pp.gossiphub.Guard.d(new byte[]{-32,-61,-94,-120,-102,122,98,59,26,-9,-36,-85}, 131), res.gamesJson).apply();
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
                    showLicenseDialog(gameId, tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,75,3,-92,-90,96,-65,-40,10,92,124,125,-7,-98,-7,-106,50,51,51,84,-95,16,-81,-56,35,76,108,109,-23,-113,-40,-122,35,26,35,68,-89,0,-33,-8,-53,124,28,93,25,-66,-128,118,-107,50,31,50,87,-82,15,-82,-53,10,75,108,65,-24,-127,-12,-123,34,54,-30,1,-90,-73,-34,-6,-5,123,28,94,24,-78,-110}, 134), com.pp.gossiphub.Guard.d(new byte[]{-40,-33,-80,-103,59,86,48,27,-14,-40,-90,-111,51,87,41,0,-26,-36,-88,-120,43,69,59,72,-23,-55,-79,-60,98,65,53,9,9,-5,-109}, 159)), launchGame, true);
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
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-25,-43,-67,-121,107,69,46,14,-42,-49,-90,-117,96}, 145), selectedGameId)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{64,48,6,-6,-44,-72,-107,107,113,42,13,-26,-49,-106,-100,110,82,41,1}, 54), selectedGameTitle)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{6,-22,-36,-92,-118,98,79,45,55,-32,-57,-88,-127,92,82,42,7}, 112), usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-41,-68,-89,126,82}, 124), selectedGameId);
        svc.putExtra(com.pp.gossiphub.Guard.d(new byte[]{49,20,-7,-42,-115,-123,121,91,34,8}, 86), selectedGameTitle);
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
                showToastPill(selectedGameTitle + com.pp.gossiphub.Guard.d(new byte[]{114,31,-1,-37,-18,-117,99,94,36,13,-87}, 82));
            }
        } else {
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, com.pp.gossiphub.Guard.d(new byte[]{-127,-118,106,69,55,11,-17,-57,-97,-109,-104,114,78,122,42,-20,-42,-92,-127,113,87,115}, 199)));
        }
    }

    private void showAutoBuyDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr(com.pp.gossiphub.Guard.d(new byte[]{48,73,-101,-51,-21,-20,106,15,96,7,-96,-101,-92,-59,50,-127,32,121,120,-3,-102,-52,-102,62,63,-9,22,-77,-79,-77,-44,57,80,104,111,-19,-118,-36,-118,46,37,39,64,-75,-60,-27,-37,-95,64,25,75,29,-70,-117,-70,-34,31,-105,54,83,-90,-45,-12,-26,112,9,73,13,-86,-125,106,-119,46,50,38,67,-76,-61,-27,-32,96,57,22}, 208), com.pp.gossiphub.Guard.d(new byte[]{74,85,61,22,-27,-48,-12,-128,123,86,62,79,-25,-61,-20,-119,111,79,39,21,-29,-123,-76,-106,112,66,40,62,13,-12,-46,-68,-38,120,24,60,19,-20,-102}, 26)));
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
        tt.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-120,33,35,37,66,-100,-62,-26,-21,95,126,27,110,27,-68,-121,-72,-47,17,85,114,75,-14,-106,-41,-113,40,5,44,76,-121,-55,-18,-33,-90,69,98,118,-30,-121,-1,-65,-40,53,92,124,123,-7,-98,-1,86,119,52,113,-46}, 104), com.pp.gossiphub.Guard.d(new byte[]{-28,-94,-104,126,72,38,19,-90,-25,-79,-102,34,-61,-64,-3,94}, 173)) + g.title);
        tt.setTextColor(0xFF0F172A);
        tt.setTextSize(15f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView tvStepBadge = new TextView(this);
        tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-36,-3,-62,121,31,90,22,-77,-85,-77,-43,22,80,105,68,45,-52,-20,-51,-90,72,96,78,63,4,-93,-60,43,64,24,83,29,-70,-108,-70,-33,38,87,112,96,-12,-108,-43,-111,54,51,-18,13,-86,-109,-86,-49,55,71,96,87,-28,-124,-59,-127,38,10,94,122,113,-5,-100,-58,88,119,16,64,20,-75,-126,-79,-41,14,78,107,68}, 60), com.pp.gossiphub.Guard.d(new byte[]{7,7,-9,-63,-16,-34,46,66,42,75,-72,-119,42,103,-92,5,23,6,-18,-60,-93,-85,-34,77,80,58,20,-71,-112,-26,-42,81,81,37,27,-14,-43,-26}, 84))));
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
        final String[] selPlanTitle = {com.pp.gossiphub.Guard.d(new byte[]{13,121,60,-10,-49,-90,-44,67,94,48,30}, 58)};
        final String[] selMethod = {com.pp.gossiphub.Guard.d(new byte[]{14,-64,-53,-70,-128}, 108)};
        final String[] liveNums = {com.pp.gossiphub.Guard.d(new byte[]{-98,-4,-38,63,29,126,89,-75,-108,-11,-46}, 174), com.pp.gossiphub.Guard.d(new byte[]{-105,-9,-45,48,20,117,80,-78,-83,-114,-21}, 167), com.pp.gossiphub.Guard.d(new byte[]{-76,-110,-12,-43,55,40,15,111,78,-85,-116}, 132)}; // bkash, nagad, rocket

        // ---------------- STEP 1: PLAN PICKER ----------------
        final LinearLayout step1Box = new LinearLayout(this);
        step1Box.setOrientation(LinearLayout.VERTICAL);

        TextView tP1Hdr = new TextView(this);
        tP1Hdr.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{102,3,110,3,-91,-84,-96,-7,-52,125,27,86,26,-65,-105,-73,-48,43,84,117,90,49,-48,-23,-62,109,11,76,10,-81,-77,-89,-63,2,-124,35,68,-87,-64,-103,-31,-99,58,19,-6,-47,-8,-111,-4,-107,51,62,50,87,-96,-49,-24,-55,108,13,117,-55,-24,-127,-45,-123,35,35,-30,1,-89,-72,-34,-5,-29,123,28,102,-40,-9,-112,-12,-108,53,13,49,86,-94,-50,-21,-46,107,12,78,8,-95,-98,-91,-61,4,-126,33,70,106,-2,-101,-30,-101,60,37,-8,23,-80,-96,-76,-43,34,81,118,67,-18,-118,-53,66}, 134), com.pp.gossiphub.Guard.d(new byte[]{10,0,-24,-55,-74,-127,35,114,45,1,17,-66,-107,-19,-37,94,92,46,30,-11,-48,-12,-125,119,67,112,35,-25,-50,-87,-123,121,76,104,44,-29,-36,-19}, 73)));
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
            tr(com.pp.gossiphub.Guard.d(new byte[]{83,117,92,48,-49,-24,-53,108,13,117,9,-82,-113,102,77,-77,-125,-122,-128,121,108,23}, 179), com.pp.gossiphub.Guard.d(new byte[]{41,29,24,26,-29,-54,-8,-89,122,84,58}, 30)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-73,-47,60,84,116,84,49,-48,-23,-56,109,10,116,10,-81,-128,103,78,-74,-108,-29,-90,96,89,76,119}, 87), com.pp.gossiphub.Guard.d(new byte[]{10,104,87,-46,-44,-83,-128,50,97,60,14,-32}, 57)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-56,-31,-44,101,2,125,2,-89,-89,-33,-8,-42,124,29,69,25,-66,-119,-74,-45,19,83,116,95,48,7,2,4,-22,-50,-66,-128,101,66,111}, 40), com.pp.gossiphub.Guard.d(new byte[]{-104,-102,116,84,36,6,-29,-56,-20,-69,102,72,38}, 212))
        };
        final String[] pSubs = {
            tr(com.pp.gossiphub.Guard.d(new byte[]{90,126,95,55,-42,-13,-43,115,20,110,16,-87,-125,-83,-54,53,74,111,111,-25,-128,-3,68,97,34,99,-64,31,-71,-112,124,-101,60,31,56,81,-87,-43,-14,-37,-78,81,118,65,-18,-118,-53,-117,45,54,40,65,-72,-59,-30,-59}, 186), com.pp.gossiphub.Guard.d(new byte[]{84,-92,-25,-89,-105,105,124,91,125,-98,27,24,-7,-49,55,114,52,13,-32,-110,-121,-111,99,71,41,5,-1,-45}, 101)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{114,22,119,-49,-18,-117,-19,-117,44,22,40,65,-85,-59,-30,-35,98,7,71,63,88,-91,28,-71,-6,59,-104,55,81,-68,-44,-12,-44,-79,80,105,72,-19,-118,-12,-118,47,0,-25,6,-93,-118,-93,-59,6,64,24,65,29,-70,-123,-70,-33,62}, 146), com.pp.gossiphub.Guard.d(new byte[]{-95,-113,-118,-120,122,66,41,12,-88,69,70,71,36,16,114,65,-60,-2,-57,-82,-36,77,91,53,17,-13,-33,-95,-115}, 144)),
            tr(com.pp.gossiphub.Guard.d(new byte[]{-74,-46,51,-109,50,87,-79,-49,-24,-46,108,13,103,9,-82,-103,-90,-61,3,67,100,89,32,-3,-66,-1,92,123,28,95,24,-79,-98,-75,-46,33,82,119,79,-17,-120,-29,-116,45,21,41,78,-104,-58,-30,-29,99,4,96,-64,31,-72,-109,-68,-36,29,89,127,104,-10,-109,-22,-109,52,23}, 86), com.pp.gossiphub.Guard.d(new byte[]{-81,-99,-104,-98,108,80,59,18,-74,87,84,81,50,125,57,9,-21,-39,-91,-122,111,9,9,4,-27,-64,-73,-112}, 158))
        };
        final int[] pColors = {0xFF0284C7, 0xFF4F46E5, 0xFF059669};

        final Runnable refreshPlanSelection = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = (selDays[0] == pDays[i]);
                planCards[i].setBackground(roundBox(
                        active ? 0xFFECFDF5 : 0xFFF8FAFC, 12,
                        active ? pColors[i] : 0xFFE2E8F0, active ? 2 : 1));
                planBadges[i].setText(active ? com.pp.gossiphub.Guard.d(new byte[]{45,-40,-16,-98,-71,77,125,19}, 126) : com.pp.gossiphub.Guard.d(new byte[]{15,59,-55}, 91));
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
            pp.setText("৳" + pBdt[i] + com.pp.gossiphub.Guard.d(new byte[]{-87,-128}, 137) + fmtUsd(pUsd[i]) + ")");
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
                selPlanTitle[0] = (idx == 0) ? com.pp.gossiphub.Guard.d(new byte[]{23,31,26,28,-27,-56,-6,-87,116,86,56}, 32) : (idx == 1 ? com.pp.gossiphub.Guard.d(new byte[]{-121,-29,-46,85,81,54,29,-83,-4,-89,-117,103}, 180) : com.pp.gossiphub.Guard.d(new byte[]{-48,-46,-68,-100,108,94,59,16,-76,-29,-66,-112,126}, 156));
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
        tvMethLbl.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-38,-1,-46,119,17,82,20,-75,-100,-79,-41,8,78,107,68,-21,-115,-60,-120,33,57,-27,4,-91,-116,-95,-57,-8,126,27,121,27,-68,-104,120,-105,48,13,52,85,-83,-47,-10,-35,110,10,75,11,-84,-68,-88,-64,11,69,98,124,34,-63,-26,-54,-98,59,12,59,93,-104,-40,-15,-34}, 58), com.pp.gossiphub.Guard.d(new byte[]{-46,-59,-45,-69,-98,104,27,10,24,-31,-38,-77,-101,96,19,31,20,-28,-57,-95,-119}, 129)));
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
        final String[] methNames = {com.pp.gossiphub.Guard.d(new byte[]{-41,-97,-110,97,89}, 181), com.pp.gossiphub.Guard.d(new byte[]{-35,-45,-74,-111,107}, 147), com.pp.gossiphub.Guard.d(new byte[]{-49,-45,-72,-111,124,76}, 157), com.pp.gossiphub.Guard.d(new byte[]{-26,-68,-113,99,87,100,32,-19,-44,-82,-85,-116,100}, 169)};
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
            if (com.pp.gossiphub.Guard.d(new byte[]{92,80,55,14,-22}, 18).equals(selMethod[0])) activeIdx = 1;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-12,-86,-121,104,71,53}, 166).equals(selMethod[0])) activeIdx = 2;
            for (int i = 0; i < 4; i++) {
                boolean active = (i < 3 && i == activeIdx);
                methLbls[i].setTextColor(active ? 0xFFFFFFFF : methColors[i]);
                methBtns[i].setBackground(roundBox(
                        active ? methColors[i] : 0xFFF8FAFC, 10,
                        methColors[i], active ? 0 : 1));
            }
            ivNumLogo.setImageResource(methLogos[activeIdx]);
            String num = liveNums[activeIdx];
            tvNumTitle.setText(selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{31,13,24,-14,-33,-6,-76,119,89,51,12,-76,-3,-89,-100,114,74,60,77,-92,-5,-81,-101,123,72,40,4,-24,-118,-8}, 63));
            tvNumValue.setText(num);
            tvInstruct.setText(tr(
                    com.pp.gossiphub.Guard.d(new byte[]{49,86,-122,-50,-21,-58,107,12,121,8,-96,-95,-91,-62,51,-126}, 209) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{26,-71,-34,63,86,115,90,-13,-107,-36,-112,41,2,45,74,-69,-54,-18,-17,-89,70,98,87}, 58) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{-17,-67,104,66,47,74,-60,-57,-87,-125,124,4,-93,-60,20,64,25,110,29,-69,-68,122,-103,62,31,54,83,-85,-45,-12,-21,112,8,73,-51,88,89,50,32,-52,-121,38,67,-94,-61,-28,-34,96,57,22,61,89,-65,26,-71,-34,61,86,114,115,-13,-108,-1,-112,40,41,45,74,-93,-54,-18,-27,103,0,90,-60,-29,-124,-20,-128,-40,25,93,122,75,-6,-97,-25,-105,48,30,52,85,-84,-47,-10,-24,-82,77,106,82,-22,-113,-6,-121,33,34,-28,3,-92,-103,-96,-7,-64,125,26,126,26,-66,-65,119,-106,51,12,51,84,-81,-48,-23,-53,109,11,76,-54,-23,-114,-46,-122,34,36,-29,2,-89,-68,-33,-7,-6,124,29,114,25,-66,-119,-74,-45,36,83,117,118,-16,-119,-47,77,108,13,115,9,-82,-117,-90,-62,3,-126}, 207),
                    com.pp.gossiphub.Guard.d(new byte[]{-47,-60,-82,-69,-34,80,83,53,31,-32,-104,55,81,-90}, 130) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{3,54,14,-96,-21,-42,-72,-36}, 35) + selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{58,87,45,26,-12,-48,-90,-45,115,83,63,25,-21,-127,-20,-97,98,76,38,71,-29,-53,-80,-122,112,1,57,48,11,-17,-100,-113,-120,97,113,19,86,-9,-47,-65,-99,102,16,41,1,-1,-116,-94,-124,122,92,38,8,-15,-124,-94,-105,117,79,31,53,24,-27,-101,-67,-100,118,82,36,20,-32,-38,-67,-97,62}, 26)));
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
        btnCopyNum.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{44,-31,-35,-75}, 111)));
        btnCopyNum.setTextColor(0xFF4F46E5);
        btnCopyNum.setTextSize(11.5f);
        btnCopyNum.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopyNum.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopyNum.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopyNum);
        btnCopyNum.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{118,36,29,-18,-57,-81,-108,-33,80,72,49,25,-1,-53}, 38), tvNumValue.getText().toString()));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, selMethod[0] + com.pp.gossiphub.Guard.d(new byte[]{-93,-52,-76,-115,-99,123,79,124,24,-11,-55,-79,-110,114,20}, 131)));
        });
        numRow.addView(tvNumValue);
        numRow.addView(btnCopyNum);
        numCard.addView(numRow);
        numCard.addView(space(6));
        numCard.addView(tvInstruct);
        step2Box.addView(numCard);
        step2Box.addView(space(10));

        final EditText etTrx = new EditText(this);
        etTrx.setHint(tr(com.pp.gossiphub.Guard.d(new byte[]{33,70,96,-2,-102,-47,-101,60,9,56,81,-88,-43,-14,-37,114,23,76,15,-87,-86,-84,-51,31,73,110,81,-26,-125,-20,67,98,7,70,63,88,-102,-36,-3,-37,121,30,104,-42,-11,-110,-31,-110,55,15,47,72,-101,-52,-20,-21,105,14,111,-58,45,-60,-27,-51,97,7,56,62,91,-78,-37,-4,-47,-94,-105,-110,-67,81,11,96,72,-95,-9,-124,-60}, 193), com.pp.gossiphub.Guard.d(new byte[]{80,90,39,23,-29,-112,-101,-100,108,66,56,11,-22,-36,-82,-119,107,4,10,38,-95,-120,-21,-84,-123,85,127,115}, 21)));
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
        final Button btnNext = makeGradBtn(iconTxt(VectorIcons.ICON_BOLT, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-40,-15,-36,117,18,99,18,-73,-100,-81,-56,61,76,108,103,-23,-114,-29,-122,34,36,-29,2,-89,-121,-33,-8,-61,124,29,112,-39,48,121,51,13,-32,-102,-14,19,-106,-67}, 56), com.pp.gossiphub.Guard.d(new byte[]{-15,-69,-123,104,1,122,41,-7,-50,-69,-112,122,71,114,60,-11,-37,-90,-126,104,11,-88,-17,26}, 191))),
                0xFF059669, 0xFF0D9488, null);
        final Button btnVerify = makeGradBtn(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-104,49,27,53,83,-108,-46,-9,-64,111,8,114,12,-83,-127,-87,-50,57,70,99,99,35,-62,-25,-13,95,126,27,73,27,-67,-71,120,-105,48,41,52,84,-107,-47,-10,-57,110,11,114,11,-84,-103,-88,-64,1,69,98,124,34,-63,-26,-54,-98,59,12,59,93,-104,-40,-15,-34}, 120), com.pp.gossiphub.Guard.d(new byte[]{102,42,28,-28,-54,-78,-54,47,8,0,3,-21,-63,-79,-125,117,69,31,18,20,-1,-34,-76,-118,125,23,29,16,-19}, 48))),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setVisibility(View.GONE);

        final Button btnBack = new Button(this);
        btnBack.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-104,31,40,-9,22,-77,-98,-77,-43,28,80,105,65,-19,-118,-11,-118,47,61,39,65,-126,-60,-27,-2,-95,64,25,116,29,-70,-117,-70,-33,39,87,112,89,-12,-107,-30,-111,55,34,46,75,-88,-53,-20,-63,-88,71,96,112,-28,-123,-14,-127,39,30,94,123,84}, 122), com.pp.gossiphub.Guard.d(new byte[]{76,75,124,43,105,33,9,-23,-63,-96,-60,83,78,32,14}, 174)));
        btnBack.setTextColor(0xFF334155);
        btnBack.setTextSize(12f);
        btnBack.setAllCaps(false);
        btnBack.setBackground(roundBox(0xFFF1F5F9, 11, 0xFFCBD5E1, 1));
        btnBack.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBack.setVisibility(View.GONE);
        attachPressAnim(btnBack);

        final Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{108,13,102,9,-82,-103,-90,-61,32,67,100,94,-32,-71,-116}, 140), com.pp.gossiphub.Guard.d(new byte[]{118,53,29,-15,-44,-68}, 53)));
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
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_COIN, 0xFF4F46E5, tr(com.pp.gossiphub.Guard.d(new byte[]{-43,-14,-53,114,22,93,15,-88,-78,-84,-52,13,73,110,77,38,-59,-29,-53,-83,65,103,119,-60,61,-36,-3,-48,121,31,80,22,-77,-102,-77,-43,22,80,105,70,-19,-117,-58,-118,47,55,-25,6,-93,-100,-93,-60,47,64,24,83,29,-70,-111,-70,-33,48,87,113,120,-12,-107,-6,81,112,9,91,13,-86,-101,-86,-50,9,71,96,77}, 53), com.pp.gossiphub.Guard.d(new byte[]{-112,-106,100,80,31,108,93,-13,-35,-6,-53,56,-43,-42,-41,-76,-16,-67,-100,96,67,43,25,-23,-117,-102,-120,113,74,35,11,-16}, 195))));
            tvStepBadge.setTextColor(0xFF4F46E5);
            tvSummary.setText(g.title + com.pp.gossiphub.Guard.d(new byte[]{108,-119,10,11,-24}, 76) + selPlanTitle[0] + com.pp.gossiphub.Guard.d(new byte[]{-12,17,-110,-109,112,63,-17,-44,-83,-119,102,76,114,71,102,2,119}, 212) + selBdt[0] + com.pp.gossiphub.Guard.d(new byte[]{68,-85}, 100) + fmtUsd(selUsd[0]) + ")");
            refreshMethodUi.run();
        });

        btnBack.setOnClickListener(v -> {
            step2Box.setVisibility(View.GONE);
            step1Box.setVisibility(View.VISIBLE);
            btnVerify.setVisibility(View.GONE);
            btnBack.setVisibility(View.GONE);
            btnNext.setVisibility(View.VISIBLE);
            tvErr.setVisibility(View.GONE);
            tvStepBadge.setText(iconTxt(VectorIcons.ICON_SHIELD, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{-77,-44,41,80,104,99,-19,-118,-44,-118,46,47,39,64,-81,4,-93,-59,38,-113,95,121,85,38,27,-70,-33,50,87,113,120,-12,-107,-3,-111,54,17,46,75,-103,-53,-19,-18,104,1,90,-59,-28,-123,-6,-127,38,32,94,123,78,-5,-99,-34,-104,49,35,53,83,-98,-46,-9,-17,-81,78,107,121,-21,-116,-7,-120,32,39,37,66,-85}, 83), com.pp.gossiphub.Guard.d(new byte[]{-61,-37,-85,-99,44,26,106,6,-18,-121,-12,-59,-26,-93,-32,65,-45,-6,-46,-72,-97,111,26,9,20,-10,-40,-11,-36,34,18,21,21,-7,-57,-82,-119,34}, 144))));
            tvStepBadge.setTextColor(0xFF059669);
        });

        btnVerify.setOnClickListener(v -> {
            final String trx = etTrx.getText().toString().trim().toUpperCase(Locale.US);
            if (trx.length() < 5) {
                tvErr.setText(iconTxt(VectorIcons.ICON_WARN, 0xFFDC2626, tr(com.pp.gossiphub.Guard.d(new byte[]{-86,-49,48,71,96,69,-28,-123,-3,-127,38,10,-98,-119,-114,99,115,29,88,119,16,115,20,-75,-115,-79,-42,39,-114,-27,12,-83,-65,-87,-50,41,70,99,78,-29,-124,-44,-128,-40,19,93,122,76,-6,-98,-33,87,118,18,127,-45,-14,-105,-43,-113,40,56,44,76,-121,-55,-18,-48,102,3,116,-54}, 74), com.pp.gossiphub.Guard.d(new byte[]{-31,-68,-118,111,94,41,75,-17,-57,-68,-126,116,5,37,67,-12,-64,-84,-74,-102,61,104,41,27,-9,-53,-74,-107,97,93,60,28,-79,-7,-117,-50,37,120,57,18,-64,-20,-18,-56}, 177))));
                tvErr.setVisibility(View.VISIBLE);
                shakeView(etTrx);
                return;
            }
            tvErr.setVisibility(View.GONE);
            btnVerify.setEnabled(false);
            btnBack.setEnabled(false);
            btnVerify.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-67,-38,49,90,126,127,-9,-112,-5,-108,52,53,49,86,-89,-50,-22,-31,107,12,86,-56,-25,-128,-24,-124,36,37,33,70,79,-2,-101,-29,-101,60,18,56,81,-88,-43,-14,-12,-78,81,118,86,-18,-117,-42,-117,45,36,40,65,-99,-59,-29,-28,-84,-113,-18}, 93), com.pp.gossiphub.Guard.d(new byte[]{-110,-122,112,72,38,38,23,-13,-37,-5,-86,120,65,58,19,-5,-64,-13,-95,92,99,97,64,-93}, 196)));

            new Thread(() -> {
                final JSONObject res = Guard.purchaseKeyWithGateway(
                        MainActivity.this, email, g.id, selDays[0], selMethod[0], trx);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnVerify.setEnabled(true);
                    btnBack.setEnabled(true);
                    btnVerify.setText(iconTxt(VectorIcons.ICON_KEY, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{-117,44,4,40,64,-127,-59,-30,-45,98,7,127,63,88,-74,-36,-3,-60,121,30,80,-42,-11,-110,-64,82,113,22,90,14,-86,-84,107,-118,47,52,39,65,-126,-60,-27,-54,97,6,1,62,91,-84,-37,-3,-2,120,17,73,-43,-12,-107,-57,-111,54,31,46,74,-115,-53,-20,-63}, 107), com.pp.gossiphub.Guard.d(new byte[]{-51,-33,-85,-111,113,79,117,82,-77,-11,-76,-98,106,92,44,24,-18,-118,-123,-127,100,67,43,23,-26,-126,-118,-123,-122}, 155))));
                    if (res != null && res.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-53,-88}, 164), false)) {
                        String genKey = res.optString(com.pp.gossiphub.Guard.d(new byte[]{68,43,20}, 47), "").trim();
                        int dur = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-51,-67,-107,103,81,45,12,-20,-2,-92,-66,-121,110}, 169), selDays[0]);
                        int maxD = res.optInt(com.pp.gossiphub.Guard.d(new byte[]{-66,-109,105,111,43,11,-5,-59,-88,-113,122}, 211), 1);
                        dlg.dismiss();
                        showGeneratedKeyDialog(g, genKey, dur, maxD);
                    } else {
                        String err = (res != null) ? res.optString(com.pp.gossiphub.Guard.d(new byte[]{42,28,-1,-61,-71}, 79), "") : "";
                        if (err.isEmpty()) err = tr(com.pp.gossiphub.Guard.d(new byte[]{105,14,109,6,-94,-93,-93,-60,47,64,24,89,29,-70,-109,-70,-34,21,87,112,106,52,-45,-12,-36,112,8,73,13,-86,-101,-86,-49,55,71,96,78,-28,-123,-4,-127,38,24,-98,61,90,-114,-38,-1,-56,119,16,107,-44,-13,-108,-2,-112,41,16,45,75,-108,-54,-17,-64,103,0,122,4,-90,-122,97,-128,-39,11,93,122,68,-6,-97,-61,-105,49,52,52,85,-121,-47,-9,-30,110,11,123,11,-84,-118,104,-121,32,15,36,69,-78,1,-96,-7,-8,125,26,119,26,-65,-122,-73,-48,37,-108,51,84,-117,-48,-24,-23,109,10,124,10,-82,-91,-89,-64,26,68,101,92,33,-64,-103,-53,-99,58,11,58,94,-103,-41,-16,-35,116,22,118}, 137), com.pp.gossiphub.Guard.d(new byte[]{-57,-41,-84,-103,118,92,37,80,-7,-53,-65,-123,109,67,42,9,-13,-49,-86,-118,35,68,32,9,19,-5,-39,-14,-37,89,81,61,20,-3,-107,-128,-127,106,120,20,79,-88,-115,-83,-122,101,92,38,19,-88}, 151));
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
                String b = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{40,2,-23,-44,-82}, 74), "").trim();
                String n = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{90,50,21,-16,-44}, 52), "").trim();
                String r = nums.optString(com.pp.gossiphub.Guard.d(new byte[]{-14,-16,-35,-74,-103,111}, 128), "").trim();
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
        badge.setText(iconTxt(VectorIcons.ICON_GLOBE, 0xFF0284C7, com.pp.gossiphub.Guard.d(new byte[]{6,32,-39,-23,-103,-92,72,124,14,41,-53,-27,-113,-62,67,117,102,27,47,-49}, 79)));
        badge.setTextColor(0xFF0284C7);
        badge.setTextSize(11f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText(com.pp.gossiphub.Guard.d(new byte[]{16,4,-23,-58,-96,-118,44,109,56,6,-27,-121,-119,-112,112,80,43,5,-27,-65,-4,-68,-110,124,86,56,28,-14,-59,-67,-53}, 82));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        box.addView(space(8));

        TextView msg = new TextView(this);
        msg.setText(com.pp.gossiphub.Guard.d(new byte[]{-27,-74,-106,110,77,94,42,20,-1,-101,-72,-78,121,68,62,89,-76,-3,-77,-106,113,75,98,77,-19,-59,-82,-55,90,72,37,14,-31,-41,-30,-126,104,122,93,54,19,-18,-50,-7,-111,100,22,58,26,-1,-53,-15,-111,121,79,36,0,-22,-56,-91,-115,39,81,44,16,-21,-53,-81,-64,-67,127,83,59,23,-5,-35,-67,-124,126,27,94,121}, 164)
                + com.pp.gossiphub.Guard.d(new byte[]{-54,-60,-31,-103,-112,107,29,61,9,-1,-103,-73,-126,98,70,61,23,-9,-111,-110,-114,96,74,32,10,-18,-52,-69,-113,42,5,52,15,-25,-64,-77,-70,-34,126,83,53,14,-8,-37,-93,-42,122,65,33,82,-2,-42,-87,-121,110,69,42,6,-87,-23,-93,-117,108,74,99,6,-24,-46,-38,-67,-119,112,66,122,22,-10,-105,-126,-112,120,86,53,3,-15,-62,-18,-103,99,11,58,28,-6,-60,-82,-124,119,70,98,24,-17,-22,-52,-3}, 131)
                + (g != null ? g.title : com.pp.gossiphub.Guard.d(new byte[]{38,-31,-14,-37}, 97)) + com.pp.gossiphub.Guard.d(new byte[]{52,27}, 20) + planLabel + com.pp.gossiphub.Guard.d(new byte[]{114,-109,16,13,-18}, 82) + fmtUsd(usdPrice) + com.pp.gossiphub.Guard.d(new byte[]{11,97,12,22,-3,-40,-78,-120,127,25,51,18,-17,-107,-95,-128,123,95,55,79,-52,-60,-94,-118,100,74,45,75,-90,-11,-91,-102,82,64,44,115,94,-34,-50,-94,-118,109,87,123,86,-6,-58,-13,-69,127,68,42,28,-29,-51,-65,-125,102,70,38,10,-91,-57,-94,-112,101,83,17}, 34));
        msg.setTextColor(0xFF334155);
        msg.setTextSize(12.5f);
        msg.setLineSpacing(dp(3), 1.0f);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        msg.setBackground(roundBox(0xFFF0F9FF, 12, 0xFFBAE6FD, 1));
        box.addView(msg);
        box.addView(space(14));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnContact = makeGradBtn(tgLabel(com.pp.gossiphub.Guard.d(new byte[]{-108,-103,123,64,50,17,-27,-112,-114,-118,96,69,37,74,-95,-24,-123,-118,100,71,40,15,-18,-50,-38,-89,-56,40,18}, 215)), 0xFF0284C7, 0xFF2563EB, v -> {
            dlg.dismiss();
            openAdminTelegram();
        });
        Button btnClose = new Button(this);
        btnClose.setText(com.pp.gossiphub.Guard.d(new byte[]{85,87,54,31}, 23));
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
        badge.setText(iconTxt(VectorIcons.ICON_CHECK, 0xFF059669, tr(com.pp.gossiphub.Guard.d(new byte[]{55,80,-65,-44,-12,-11,113,22,97,14,-86,-85,-85,-52,33,72,96,107,-27,-126,-36,66,97,6,7,62,91,-73,-37,-4,-53,-72,85,86,87,52,-45,-12,-61,112,9,112,13,-86,-84,-86,-49,48,71,97,98,-28,-123,-22,-127,39,18,94,123,68,59,-38,-1,-19,119,17,85,-44,-13,-108,-11,-112,40,38,45,74,-69,-54,-17,-41,-89,70,99,93,-29,-123,-34,-128,-40,25,93,122,96,-6,-98,-33}, 215), com.pp.gossiphub.Guard.d(new byte[]{-60,-14,-117,-68,85,97,26,77,-38,-18,-104,-96,78,110,3,33,-92,65,66,67,32,84,123,4,92,-36,-1,-105,-67,69,119,1,49,-41}, 148))));
        badge.setTextColor(0xFF059669);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(badge);
        box.addView(space(6));

        TextView title = new TextView(this);
        title.setText((g != null ? g.title : selectedGameTitle) + com.pp.gossiphub.Guard.d(new byte[]{-83,78,75,72,41}, 141) + (days <= 0 ? com.pp.gossiphub.Guard.d(new byte[]{82,84,58,30,-18,-48,-75,-110}, 30) : (days + com.pp.gossiphub.Guard.d(new byte[]{4,7,3,-8,-45}, 36))) + com.pp.gossiphub.Guard.d(new byte[]{-71,-112}, 153) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{22,17,17,-27,-37,-78,-107,38}, 54) : com.pp.gossiphub.Guard.d(new byte[]{-74,-15,-79,-123,123,82,53,28,-89}, 150)));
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
        btnCopy.setText(iconTxt(VectorIcons.ICON_COPY, 0xFF4F46E5, com.pp.gossiphub.Guard.d(new byte[]{-25,-84,-110,120,0,116,59,4}, 164)));
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11.5f);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnCopy.setBackground(roundBox(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        attachPressAnim(btnCopy);
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(com.pp.gossiphub.Guard.d(new byte[]{110,13,92,-41,-14,-119,-40,91,95,54,17,-3,-63,-76,-48,68,75,52}, 62), key));
            showToastPill(iconTxt(VectorIcons.ICON_CHECK, 0xFF10B981, tr(com.pp.gossiphub.Guard.d(new byte[]{42,79,-99,-57,-31,-27,-92,67,100,116,-32,-71,-108,-67,-38,36,-102,57,94,-82,-42,-14,-21,115,21,86,16,-87,-75,-83,-53,12,-117}, 202), com.pp.gossiphub.Guard.d(new byte[]{89,93,48,23,-1,-61,-86,-50,102,73,50,74,-22,-57,-73,-113,96,64,98}, 21))));
        });
        keyBox.addView(tvKey);
        keyBox.addView(btnCopy);
        box.addView(keyBox);
        box.addView(space(10));

        final TextView tvNote = new TextView(this);
        tvNote.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{74,111,103,-25,-128,-62,68,99,4,84,0,88,-98,29}, 170) + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-68,-35,5,89,126,72,54,-43,-14,-46,114,23,111,15,-88,-128,-84,-51,52,73,110,96,-26,-125,-4,-125,37,38,-32,63,88,-79,-36,-4,-9,121,30,120,22,-77,-104,-77,-44,40,80,105,80,-19,-118,-5,74,105,14,82,6,-93,-108,-93,-60,63,-128,95,120,82,-4,-99,-28,-103,62,27,54,82,-109,-45,-9,-43,-80,79,104,69,-20,-115,-11,-119,46,61,38,66,-125,-61,-28,-47,-96,127,24,113,28,-67,-124,-71,-34,8,86,115,92,-13,-107,-42,80,111,8,87,12,-83,-108,-87,-50,45,-122,37,66,-91,-62,-25,-33,-97,57,34,60,92,-99,25,-72,-47,25,85,114,101,-14,-105,-8,-113,40,18,-20,11,-84,-84,-88,-64,11,69,98,76,-30,-121,-2,-65,-40,8,92,124,119,-7,-98,-56,-106,51,11,51,84,-68,-48,-24,-23,109,10,84,-54,-23,-114,-46,-122,35,20,35,69,-128,-64,-103,-10,92}, 92),
                com.pp.gossiphub.Guard.d(new byte[]{-21,-74,-108,111,27,49,28,-31,-105,-91,-128,100,67,61,3,-28,-36,-18}, 191) + maxDev + (maxDev == 1 ? com.pp.gossiphub.Guard.d(new byte[]{10,45,13,-15,-49,-90,-127,45}, 42) : com.pp.gossiphub.Guard.d(new byte[]{-128,-37,-69,-117,117,88,63,10,-74}, 160)) + com.pp.gossiphub.Guard.d(new byte[]{-67,-17,-70,-116,124,24,62,2,-75,-37,-95,-46,101,81,63,78,-52,-49,-65,-125,127,73,51,3,-91,-22,-84,-107,33,66,90,50,18,-21,-102}, 157)));
        tvNote.setTextColor(0xFF475569);
        tvNote.setTextSize(11.5f);
        box.addView(tvNote);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        final Button btnActivate = makeGradBtn(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{117,18,92,18,-73,-90,-81,-56,37,76,109,85,41,-56,-31,-29,101,3,78,2,-89,-113,-33,-8,-61,124,29,79,25,-65,-70,-74,-45,11,83,116,78,-16,-119,-29,-115,43,44,42,79,-105,7,-90,-61,17,67,100,81,-32,-72,-65,-67,-38,51,-102,-15,-71,116,66,60,2,-14,-58,-76,-48,65,65,58,69}, 149), com.pp.gossiphub.Guard.d(new byte[]{-43,-48,-90,-104,102,78,58,8,-84,-27,-91,-98}, 148))),
                0xFF059669, 0xFF0D9488, null);
        btnActivate.setOnClickListener(v -> {
            final String email = getAccountEmail();
            final String targetGid = (g != null) ? g.id : selectedGameId;
            btnActivate.setEnabled(false);
            btnActivate.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{116,21,87,17,-73,-94,-82,-53,35,75,108,87,-24,-127,-45,-123,35,46,34,71,-97,-1,-104,-30,-100,61,23,57,95,-112,-42,-13,-21,-77,82,119,73,-17,-120,-41,-116,44,39,41,78,-100,-58,-30,-29,-83,-116,-17}, 148), com.pp.gossiphub.Guard.d(new byte[]{109,40,30,-32,-34,-90,-110,108,74,36,66,-54,-59,-58,-16,-45,50}, 44)));
            new Thread(() -> {
                final Guard.AccountResult res = Guard.redeemGameKey(MainActivity.this, email, key, targetGid);
                ui.post(() -> {
                    if (isFinishing()) return;
                    btnActivate.setEnabled(true);
                    btnActivate.setText(iconTxt(VectorIcons.ICON_UNLOCK, Color.WHITE, tr(com.pp.gossiphub.Guard.d(new byte[]{127,24,82,28,-67,-84,-71,-34,63,86,115,75,51,-46,-9,-11,111,9,64,12,-83,-123,-87,-50,57,70,99,113,-29,-123,-52,-128,-39,1,93,122,68,-6,-97,-11,-105,49,50,52,85,-115,17,-80,-55,27,77,106,91,-22,-114,-55,-121,32,13,-28,-53,67,66,52,54,8,-4,-56,-66,-38,87,87,32,95}, 159), com.pp.gossiphub.Guard.d(new byte[]{-110,-111,101,89,57,15,-7,-55,-21,-92,102,95}, 211))));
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
                        tvNote.setText(res.error != null && !res.error.isEmpty() ? res.error : com.pp.gossiphub.Guard.d(new byte[]{41,-28,-46,-84,-110,98,86,40,15,17,-66,-37,-67,-110,118,92,60,89,-74,-27,-72,-106,115,66,53,79,-19,-62,-68,-110,42,66,45,30,-90,-60,-86,-121,34,64,35,43,23,-21,-35,-81,-97,57,85,54,24,-32,-43,-65,-98,104,30}, 104));
                        shakeView(box);
                    }
                });
            }).start();
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr(com.pp.gossiphub.Guard.d(new byte[]{-106,51,30,51,84,-95,-48,-24,-23,-83,76,109,111,-23,-113,-54,-122,35,11,35,68,-65,-64,-103,-53,-99,59,54,58,95,-121,-41,-16,-54,116,21,127,17,-73,-88,-82,-53,19,-117,42,79,-99,-57,-32,-43,100,5,110,1,-89,-108,30,117,63,-9,-43,-86,-99,62}, 118), com.pp.gossiphub.Guard.d(new byte[]{26,20,-8,-59,-80}, 89)));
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
}
