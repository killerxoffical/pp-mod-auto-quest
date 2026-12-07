package com.pp.gossiphub;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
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
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.AlphaAnimation;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;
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
            this(id, title, pkg, sub, accessMode, mv, en, 3, 350, 8, 950, 20, 2400, "07 Dec 2026");
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb) {
            this(id, title, pkg, sub, accessMode, mv, en, d7u, d7b, d30u, d30b, lifeu, lifeb, "07 Dec 2026");
        }
        GameEntry(String id, String title, String pkg, String sub, String accessMode, int mv, boolean en,
                double d7u, int d7b, double d30u, int d30b, double lifeu, int lifeb, String lastUpd) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.accessMode = (accessMode != null && "NON-ROOT".equalsIgnoreCase(accessMode.trim())) ? "NON-ROOT" : "ROOT";
            this.minVer = mv; this.enabled = en;
            this.d7Usd = d7u; this.d7Bdt = d7b;
            this.d30Usd = d30u; this.d30Bdt = d30b;
            this.lifeUsd = lifeu; this.lifeBdt = lifeb;
            this.lastUpdated = (lastUpd != null && !lastUpd.trim().isEmpty()) ? lastUpd.trim() : "07 Dec 2026";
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

    private static final class TelegramBadgeDrawable extends Drawable {
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint planePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint foldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        TelegramBadgeDrawable() {
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setColor(0xFFFFFFFF);
            circlePaint.setStyle(Paint.Style.FILL);
            circlePaint.setColor(0xFF229ED9);
            planePaint.setStyle(Paint.Style.FILL);
            planePaint.setColor(0xFFFFFFFF);
            foldPaint.setStyle(Paint.Style.FILL);
            foldPaint.setColor(0xFFC8E6FA);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;
            float cx = b.left + w * 0.5f;
            float cy = b.top + h * 0.5f;
            float r = Math.min(w, h) * 0.46f;

            canvas.drawCircle(cx, cy, r, circlePaint);
            ringPaint.setStrokeWidth(Math.max(1.2f, r * 0.12f));
            canvas.drawCircle(cx, cy, r, ringPaint);

            Path plane = new Path();
            plane.moveTo(cx + r * 0.44f, cy - r * 0.34f);
            plane.lineTo(cx - r * 0.54f, cy + r * 0.04f);
            plane.lineTo(cx - r * 0.16f, cy + r * 0.17f);
            plane.lineTo(cx + r * 0.30f, cy - r * 0.21f);
            plane.lineTo(cx - r * 0.04f, cy + r * 0.21f);
            plane.lineTo(cx + r * 0.23f, cy + r * 0.42f);
            plane.close();
            canvas.drawPath(plane, planePaint);

            Path fold = new Path();
            fold.moveTo(cx - r * 0.16f, cy + r * 0.17f);
            fold.lineTo(cx - r * 0.08f, cy + r * 0.41f);
            fold.lineTo(cx + r * 0.06f, cy + r * 0.27f);
            fold.lineTo(cx - r * 0.04f, cy + r * 0.21f);
            fold.close();
            canvas.drawPath(fold, foldPaint);
        }

        @Override public void setAlpha(int alpha) {
            ringPaint.setAlpha(alpha);
            circlePaint.setAlpha(alpha);
            planePaint.setAlpha(alpha);
            foldPaint.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            ringPaint.setColorFilter(cf);
            circlePaint.setColorFilter(cf);
            planePaint.setColorFilter(cf);
            foldPaint.setColorFilter(cf);
        }

        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private CharSequence tgLabel(String text) {
        TelegramBadgeDrawable d = new TelegramBadgeDrawable();
        int sz = dp(17);
        d.setBounds(0, 0, sz, sz);
        SpannableStringBuilder sb = new SpannableStringBuilder("  " + text);
        ImageSpan span = new ImageSpan(d) {
            @Override
            public void draw(Canvas canvas, CharSequence txt, int start, int end,
                             float x, int top, int y, int bottom, Paint paint) {
                Drawable dr = getDrawable();
                canvas.save();
                Paint.FontMetricsInt fm = paint.getFontMetricsInt();
                int centerY = y + (fm.ascent + fm.descent) / 2;
                int transY = centerY - dr.getBounds().height() / 2;
                canvas.translate(x, transY);
                dr.draw(canvas);
                canvas.restore();
            }
        };
        sb.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    private static final class GiftBoxDrawable extends Drawable {
        private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ribbonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GiftBoxDrawable() {
            boxPaint.setStyle(Paint.Style.FILL);
            boxPaint.setColor(0xFF6D28D9);
            shadePaint.setStyle(Paint.Style.FILL);
            shadePaint.setColor(0xFF5B21B6);
            lidPaint.setStyle(Paint.Style.FILL);
            lidPaint.setColor(0xFF8B5CF6);
            ribbonPaint.setStyle(Paint.Style.FILL);
            ribbonPaint.setColor(0xFFFBBF24);
            bowPaint.setStyle(Paint.Style.STROKE);
            bowPaint.setStrokeCap(Paint.Cap.ROUND);
            bowPaint.setStrokeJoin(Paint.Join.ROUND);
            bowPaint.setColor(0xFFF59E0B);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;
            float cx = b.left + w * 0.5f;
            float s = Math.min(w, h);
            float top = b.top + (h - s) * 0.5f;

            // Main Gift Box Body
            float bw = s * 0.68f;
            RectF body = new RectF(cx - bw * 0.5f, top + s * 0.42f, cx + bw * 0.5f, top + s * 0.90f);
            canvas.drawRoundRect(body, s * 0.08f, s * 0.08f, boxPaint);

            // Soft 3D right shadow on box
            RectF shade = new RectF(cx, top + s * 0.42f, cx + bw * 0.5f, top + s * 0.90f);
            canvas.drawRoundRect(shade, s * 0.06f, s * 0.06f, shadePaint);

            // Overhanging Lid
            float lw = s * 0.78f;
            RectF lid = new RectF(cx - lw * 0.5f, top + s * 0.27f, cx + lw * 0.5f, top + s * 0.44f);
            canvas.drawRoundRect(lid, s * 0.06f, s * 0.06f, lidPaint);

            // Vertical Golden Ribbon
            float rw = s * 0.14f;
            RectF vRib = new RectF(cx - rw * 0.5f, top + s * 0.27f, cx + rw * 0.5f, top + s * 0.90f);
            canvas.drawRect(vRib, ribbonPaint);

            // Horizontal Golden Band on Lid
            RectF hRib = new RectF(cx - lw * 0.5f, top + s * 0.33f, cx + lw * 0.5f, top + s * 0.39f);
            canvas.drawRect(hRib, ribbonPaint);

            // Twin Golden Bow Loops at top
            bowPaint.setStrokeWidth(Math.max(2f, s * 0.085f));
            Path leftBow = new Path();
            leftBow.moveTo(cx, top + s * 0.28f);
            leftBow.cubicTo(cx - s * 0.22f, top + s * 0.06f, cx - s * 0.30f, top + s * 0.27f, cx - s * 0.02f, top + s * 0.28f);
            canvas.drawPath(leftBow, bowPaint);

            Path rightBow = new Path();
            rightBow.moveTo(cx, top + s * 0.28f);
            rightBow.cubicTo(cx + s * 0.22f, top + s * 0.06f, cx + s * 0.30f, top + s * 0.27f, cx + s * 0.02f, top + s * 0.28f);
            canvas.drawPath(rightBow, bowPaint);
        }

        @Override public void setAlpha(int alpha) {
            boxPaint.setAlpha(alpha);
            shadePaint.setAlpha(alpha);
            lidPaint.setAlpha(alpha);
            ribbonPaint.setAlpha(alpha);
            bowPaint.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            boxPaint.setColorFilter(cf);
            shadePaint.setColorFilter(cf);
            lidPaint.setColorFilter(cf);
            ribbonPaint.setColorFilter(cf);
            bowPaint.setColorFilter(cf);
        }

        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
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
    private Button btnLaunchGame;
    private Button btnPerm;
    private Button btnCore;
    private Button btnLicenseMgr;
    private Button btnStealthToggle;
    private Button btnLangToggle;
    private TextView tvGuideBody, tvGuideHdr, tvDetModePill, tvDetLicPill, tvAuthErr;
    private LinearLayout detailFeaturesList, detailRunWrap, detailLockedWrap, detailPriceRows, detailBanFixWrap, detailSaveBackupWrap;
    private Button btnDetBuyTg, btnDetActivateKey, btnBanFixTool;
    private volatile boolean verifyingLicense = false;

    private final List<GameEntry> catalogGames = new ArrayList<>();
    private String selectedGameId = "gossipharbor";
    private String selectedGameTitle = "Gossip Harbor";
    private String selectedGamePkg = "com.mergegames.gossipharbor";
    private String selectedGameSub = "PP LHP • Active Mod Panel";
    private String selectedGameMode = "ROOT";
    private int selectedGameMinVer = 1;

    private int otaLatestVerCode = 1;
    private String otaLatestVerName = "1.0";
    private int otaMinReqCode = 1;
    private String otaLatestBuildId = "";
    private String otaDownloadUrl = "";
    private String otaReleaseNotes = "";
    private boolean otaForceUpdate = true;
    private boolean otaMaintMode = false;
    private String otaMaintMsg = "";
    private boolean maintDialogShown = false;
    private AlertDialog activeUpdateDlg = null;

    private LinearLayout bannerToast;
    private TextView tvBannerToast;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable hideBannerTask = () -> {
        if (bannerToast != null) bannerToast.setVisibility(View.GONE);
    };

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable cardBg(int fill, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
        d.setCornerRadius(dp(boxR));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable gradBg(int c1, int c2, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] { c1, c2 });
        int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
        d.setCornerRadius(dp(boxR));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private void clipRounded(View v, final int radiusDp) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                int boxR = radiusDp <= 0 ? 0 : Math.min(radiusDp, 3);
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(boxR));
            }
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Guard.verify(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("Security Verification")
                    .setMessage("Unable to verify app integrity. Please download and install the official PP LHP V1 APK.")
                    .setCancelable(false)
                    .setPositiveButton("Exit", (d, w) -> finish())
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
        renderGameCatalogCards();
        renderHomeLastUsedGame();
        refreshChecks();
        verifySavedLicenseRealtime(false);
        checkPendingOtaPopups();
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
        bannerToast.setPadding(dp(12), dp(9), dp(14), dp(9));
        bannerToast.setBackground(roundBox(0xFF0F172A, 6, 0xFF6366F1, 1));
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
        biLp.setMarginEnd(dp(9));
        bIcon.setLayoutParams(biLp);
        clipRounded(bIcon, 3);

        tvBannerToast = new TextView(this);
        tvBannerToast.setTextColor(0xFFFFFFFF);
        tvBannerToast.setTextSize(12.5f);
        tvBannerToast.setTypeface(Typeface.DEFAULT_BOLD);
        tvBannerToast.setMaxLines(3);

        bannerToast.addView(bIcon);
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
        spTitle.setText("PP LHP");
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView spVer = new TextView(this);
        spVer.setText(" V" + getAppVersionName());
        spVer.setTextColor(0xFF94A3B8);
        spVer.setTextSize(13f);
        spVer.setTypeface(Typeface.DEFAULT_BOLD);

        spTitleRow.addView(spTitle);
        spTitleRow.addView(spVer);

        TextView spSub = new TextView(this);
        spSub.setText("Game Booster Suite");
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
            } else {
                dashboardView.setVisibility(View.GONE);
                if (authView != null) authView.setVisibility(View.VISIBLE);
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
        pillSec.setText("🛡️ " + tr("১-ডিভাইস সুরক্ষিত", "1-DEVICE SECURED"));
        pillSec.setTextColor(0xFF34D399);
        pillSec.setTextSize(10f);
        pillSec.setTypeface(Typeface.DEFAULT_BOLD);
        pillSec.setPadding(dp(10), dp(4), dp(10), dp(4));
        pillSec.setBackground(roundBox(0x2610B981, 20, 0x5534D399, 1));

        View heroSpacer = new View(this);
        heroSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnAuthLang = new Button(this);
        btnAuthLang.setText(isBn() ? "🌐 English" : "🌐 বাংলা");
        btnAuthLang.setTextSize(11f);
        btnAuthLang.setAllCaps(false);
        btnAuthLang.setTypeface(Typeface.DEFAULT_BOLD);
        btnAuthLang.setTextColor(0xFFE0E7FF);
        btnAuthLang.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnAuthLang.setMinHeight(0);
        btnAuthLang.setMinimumHeight(dp(28));
        btnAuthLang.setBackground(roundBox(0x26FFFFFF, 20, 0x44FFFFFF, 1));
        btnAuthLang.setOnClickListener(v -> {
            String next = isBn() ? "en" : "bn";
            licPrefs().edit().putString("app_lang", next).apply();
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
        tvTitle.setText("PP LHP");
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(23f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvVerTag = new TextView(this);
        tvVerTag.setText("v2");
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
        tvSub.setText(tr("লগইন করুন অথবা নতুন অ্যাকাউন্ট খুলুন", "Sign in or create a new account"));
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
        tvDevPill.setText("📱 " + Guard.getDeviceId(this));
        tvDevPill.setTextColor(0xFF3730A3);
        tvDevPill.setTextSize(11f);
        tvDevPill.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvDevPill.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvDevLock = new TextView(this);
        tvDevLock.setText(tr("১ ডিভাইস", "1 DEVICE"));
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
        tabSignIn.setText(tr("লগইন", "Sign In"));
        tabSignIn.setGravity(Gravity.CENTER);
        tabSignIn.setTextSize(13f);
        tabSignIn.setTypeface(Typeface.DEFAULT_BOLD);
        tabSignIn.setPadding(dp(8), dp(9), dp(8), dp(9));
        tabSignIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tabSignUp = new TextView(this);
        tabSignUp.setText(tr("নতুন অ্যাকাউন্ট", "Create Account"));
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
        lblName.setText(tr("আপনার নাম", "Display Name"));
        lblName.setTextColor(0xFF1E293B);
        lblName.setTextSize(12f);
        lblName.setTypeface(Typeface.DEFAULT_BOLD);
        nameWrap.addView(lblName);
        nameWrap.addView(space(5));

        final EditText etName = new EditText(this);
        etName.setHint("e.g. Alex");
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
        lblEm.setText(tr("ইমেইল", "Email Address"));
        lblEm.setTextColor(0xFF1E293B);
        lblEm.setTextSize(12f);
        lblEm.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(lblEm);
        card.addView(space(5));

        final EditText etEmail = new EditText(this);
        etEmail.setHint("name@gmail.com");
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
        lblPw.setText(tr("পাসওয়ার্ড", "Password"));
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
        etPass.setHint("••••••••");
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
        btnTogglePw.setText("👁");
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
        lblPw2.setText(tr("পাসওয়ার্ড নিশ্চিত করুন", "Confirm Password"));
        lblPw2.setTextColor(0xFF1E293B);
        lblPw2.setTextSize(12f);
        lblPw2.setTypeface(Typeface.DEFAULT_BOLD);
        pwConfirmWrap.addView(lblPw2);
        pwConfirmWrap.addView(space(5));

        final EditText etPass2 = new EditText(this);
        etPass2.setHint("••••••••");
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
                nameWrap.setVisibility(View.VISIBLE);
                pwConfirmWrap.setVisibility(View.VISIBLE);
                btnEmailSubmit.setBackground(roundGrad(0xFF059669, 0xFF0D9488, 12));
                btnEmailSubmit.setText(tr("✨ অ্যাকাউন্ট তৈরি করুন →", "✨ Create Account & Lock Device →"));
            } else {
                tabSignUp.setBackground(null);
                tabSignUp.setTextColor(0xFF64748B);
                tabSignIn.setBackground(roundBox(0xFFFFFFFF, 9, 0xFFCBD5E1, 1));
                tabSignIn.setTextColor(0xFF4F46E5);
                nameWrap.setVisibility(View.GONE);
                pwConfirmWrap.setVisibility(View.GONE);
                btnEmailSubmit.setBackground(roundGrad(0xFF4F46E5, 0xFF7C3AED, 12));
                btnEmailSubmit.setText(tr("🔑 লগইন করুন →", "🔑 Sign In →"));
            }
        };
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
                tvAuthErr.setText(tr("⚠️ সঠিক ইমেইল এবং পাসওয়ার্ড দিন", "⚠️ Please enter a valid email and password."));
                tvAuthErr.setVisibility(View.VISIBLE);
                return;
            }
            if (isSignUpMode[0]) {
                if (pw.length() < 6) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(tr("⚠️ পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে", "⚠️ Password must be at least 6 characters."));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    return;
                }
                if (!pw.equals(pw2)) {
                    tvAuthErr.setTextColor(0xFFDC2626);
                    tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                    tvAuthErr.setText(tr("⚠️ পাসওয়ার্ড দুটো মেলেনি", "⚠️ Passwords do not match."));
                    tvAuthErr.setVisibility(View.VISIBLE);
                    return;
                }
            }
            btnEmailSubmit.setEnabled(false);
            btnEmailSubmit.setText(isSignUpMode[0]
                    ? tr("⏳ অ্যাকাউন্ট তৈরি হচ্ছে...", "⏳ Creating account...")
                    : tr("⏳ লগইন হচ্ছে...", "⏳ Signing in..."));
            tvAuthErr.setVisibility(View.GONE);
            final boolean doSignUp = isSignUpMode[0];
            new Thread(() -> {
                Guard.AccountResult res = doSignUp
                        ? Guard.registerAccountWithEmail(this, nm, em, pw)
                        : Guard.loginAccountWithEmail(this, em, pw);
                ui.post(() -> {
                    btnEmailSubmit.setEnabled(true);
                    applyAuthModeUi.run();
                    if (res.ok) {
                        onAccountLoginSuccess(res);
                    } else {
                        tvAuthErr.setTextColor(0xFFDC2626);
                        tvAuthErr.setBackground(roundBox(0xFFFEF2F2, 10, 0xFFFECACA, 1));
                        tvAuthErr.setText("⚠️ " + (res.error.isEmpty() ? "Authentication failed" : res.error));
                        tvAuthErr.setVisibility(View.VISIBLE);
                    }
                });
            }).start();
        });
        card.addView(btnEmailSubmit);
        card.addView(space(10));

        TextView tvHintFooter = new TextView(this);
        tvHintFooter.setText(tr(
                "অ্যাকাউন্ট লগইন করার পর প্রোডাক্ট কোড রিডিম করে যেকোনো গেম অ্যাক্টিভ করতে পারবেন।",
                "After signing in, redeem a product key to activate your game license."));
        tvHintFooter.setTextColor(0xFF64748B);
        tvHintFooter.setTextSize(11f);
        tvHintFooter.setGravity(Gravity.CENTER);
        card.addView(tvHintFooter);

        wrap.addView(card);
        wrap.addView(space(14));

        TextView tvWarn = new TextView(this);
        tvWarn.setText(tr(
                "⚠️ প্রতিটি অ্যাকাউন্ট ১টি ডিভাইসে লক থাকবে — অন্য ফোনে লগইন করলে ব্লক হবে।",
                "⚠️ Each account is strictly locked to 1 device. Multi-device login is blocked."));
        tvWarn.setTextColor(0xFF64748B);
        tvWarn.setTextSize(11f);
        tvWarn.setGravity(Gravity.CENTER);
        wrap.addView(tvWarn);

        sv.addView(wrap);
        return sv;
    }

    private void onAccountLoginSuccess(Guard.AccountResult res) {
        saveAccountState(res);
        if (authView != null) authView.setVisibility(View.GONE);
        if (dashboardView != null) {
            rebuildDashboardPreservingTab(0);
            dashboardView.setVisibility(View.VISIBLE);
        }
        showToastPill(tr("✅ লগইন সফল: ", "✅ Signed in: ") + getAccountEmail());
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
        header.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));
        header.setElevation(dp(3));

        ImageView ivLogo = new ImageView(this);
        ivLogo.setImageResource(R.drawable.app_icon);
        ivLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(46), dp(46));
        logoLp.setMarginEnd(dp(12));
        ivLogo.setLayoutParams(logoLp);
        clipRounded(ivLogo, 3);

        LinearLayout hTitleCol = new LinearLayout(this);
        hTitleCol.setOrientation(LinearLayout.VERTICAL);
        hTitleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout hTitleRow = new LinearLayout(this);
        hTitleRow.setOrientation(LinearLayout.HORIZONTAL);
        hTitleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("PP LHP");
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView titleVer = new TextView(this);
        titleVer.setText(" V" + getAppVersionName());
        titleVer.setTextColor(0xFF94A3B8);
        titleVer.setTextSize(11f);
        titleVer.setTypeface(Typeface.DEFAULT_BOLD);
        titleVer.setPadding(dp(2), dp(3), 0, 0);

        hTitleRow.addView(title);
        hTitleRow.addView(titleVer);

        TextView sub = new TextView(this);
        sub.setText("Game Dashboard");
        sub.setTextColor(0xFF64748B);
        sub.setTextSize(11.5f);
        sub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        hTitleCol.addView(hTitleRow);
        hTitleCol.addView(sub);

        FrameLayout btnHeaderGift = new FrameLayout(this);
        LinearLayout.LayoutParams giftBtnLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        giftBtnLp.setMarginEnd(dp(7));
        btnHeaderGift.setLayoutParams(giftBtnLp);
        btnHeaderGift.setBackground(cardBg(0xFFFFFBEB, 8, 0xFFFCD34D, 1));
        ImageView ivHeaderGift = new ImageView(this);
        ivHeaderGift.setImageDrawable(new GiftBoxDrawable());
        ivHeaderGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        btnHeaderGift.addView(ivHeaderGift);
        btnHeaderGift.setOnClickListener(v -> showLicenseDialog("", null, false, false));

        tvTopBadge = new TextView(this);
        tvTopBadge.setText("🔑 CHECKING");
        tvTopBadge.setTextColor(0xFFD97706);
        tvTopBadge.setTextSize(10.5f);
        tvTopBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvTopBadge.setPadding(dp(10), dp(6), dp(10), dp(6));
        tvTopBadge.setBackground(cardBg(0xFFFFFBEB, 3, 0xFFFDE68A, 1));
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
        lblLast.setText("LAST USED GAME");
        lblLast.setTextColor(0xFF64748B);
        lblLast.setTextSize(10.5f);
        lblLast.setTypeface(Typeface.DEFAULT_BOLD);
        lblLast.setLetterSpacing(0.08f);
        lblLast.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblViewAll = new TextView(this);
        lblViewAll.setText("All Games ›");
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
        setupCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        setupCard.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));

        tvOverlayPill = addCheckRow(setupCard, "Floating Display", "Checking...");
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, "Boost Engine", "Tap Check");
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, tr("অ্যাক্টিভ গেমস", "Game Licenses"), "0 Active");

        btnPerm = new Button(this);
        btnPerm.setText("Allow Floating Display");
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3, 0, 0));
        btnPerm.setVisibility(View.GONE);
        btnPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        });

        btnCore = new Button(this);
        btnCore.setText("🛡️ Check Boost Access");
        btnCore.setTextColor(0xFF0F766E);
        btnCore.setTextSize(12);
        btnCore.setAllCaps(false);
        btnCore.setTypeface(Typeface.DEFAULT_BOLD);
        btnCore.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnCore.setBackground(cardBg(0xFFF0FDFA, 3, 0xFF99F6E4, 1));
        btnCore.setOnClickListener(v -> testOrOpenAccess());

        btnLicenseMgr = new Button(this);
        btnLicenseMgr.setText(tr("🎟️ গেম লাইসেন্স ও রিডিম", "🎟️ Licenses & Redeem Code"));
        btnLicenseMgr.setTextColor(0xFF4F46E5);
        btnLicenseMgr.setTextSize(12);
        btnLicenseMgr.setAllCaps(false);
        btnLicenseMgr.setTypeface(Typeface.DEFAULT_BOLD);
        btnLicenseMgr.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnLicenseMgr.setBackground(cardBg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
        btnLicenseMgr.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnHomeAdminTg = new Button(this);
        btnHomeAdminTg.setText(tgLabel(tr("অ্যাডমিন কন্টাক্ট (Telegram)", "Contact Admin (Telegram)")));
        btnHomeAdminTg.setTextColor(0xFF0369A1);
        btnHomeAdminTg.setTextSize(12);
        btnHomeAdminTg.setAllCaps(false);
        btnHomeAdminTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnHomeAdminTg.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnHomeAdminTg.setBackground(cardBg(0xFFE0F2FE, 3, 0xFF7DD3FC, 1));
        btnHomeAdminTg.setOnClickListener(v -> openAdminTelegram());

        Button btnHomeCloseOv = new Button(this);
        btnHomeCloseOv.setText(tr("🛑 ফ্লোটিং প্যানেল বন্ধ করুন", "🛑 Close Floating Panel"));
        btnHomeCloseOv.setTextColor(0xFFDC2626);
        btnHomeCloseOv.setTextSize(12);
        btnHomeCloseOv.setAllCaps(false);
        btnHomeCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnHomeCloseOv.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnHomeCloseOv.setBackground(cardBg(0xFFFEF2F2, 3, 0xFFFECACA, 1));
        btnHomeCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr("ফ্লোটিং প্যানেল বন্ধ করা হয়েছে", "Floating panel closed"));
        });

        setupCard.addView(space(8));
        setupCard.addView(btnPerm);
        setupCard.addView(space(6));
        setupCard.addView(btnCore);
        setupCard.addView(space(6));
        setupCard.addView(btnLicenseMgr);
        setupCard.addView(space(6));
        setupCard.addView(btnHomeAdminTg);
        setupCard.addView(space(6));
        setupCard.addView(btnHomeCloseOv);
        hSec.addView(setupCard);

        homeSection = hSec;
        root.addView(homeSection);

        // Tab 1: GAMES LIST (Sync Card at TOP + All Games + Installed/Locked/Pricing Badges)
        LinearLayout listSec = new LinearLayout(this);
        listSec.setOrientation(LinearLayout.VERTICAL);
        listSec.setVisibility(View.GONE);

        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        hdrRow.setPadding(dp(2), 0, dp(2), dp(8));

        TextView lblGames = new TextView(this);
        lblGames.setText(tr("সব গেমস", "ALL GAMES"));
        lblGames.setTextColor(0xFF64748B);
        lblGames.setTextSize(10.5f);
        lblGames.setTypeface(Typeface.DEFAULT_BOLD);
        lblGames.setLetterSpacing(0.08f);
        lblGames.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblSync = new TextView(this);
        lblSync.setText("🌐 Live Catalog");
        lblSync.setTextColor(0xFF0284C7);
        lblSync.setTextSize(10);
        lblSync.setTypeface(Typeface.DEFAULT_BOLD);
        hdrRow.addView(lblGames);
        hdrRow.addView(lblSync);
        listSec.addView(hdrRow);

        // Sync Online Games moved to TOP above games list
        LinearLayout moreCard = new LinearLayout(this);
        moreCard.setOrientation(LinearLayout.HORIZONTAL);
        moreCard.setGravity(Gravity.CENTER_VERTICAL);
        moreCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        moreCard.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFC7D2FE, 1));

        TextView mBadge = new TextView(this);
        mBadge.setText("↻");
        mBadge.setTextColor(0xFF4F46E5);
        mBadge.setTextSize(17);
        mBadge.setTypeface(Typeface.DEFAULT_BOLD);
        mBadge.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        mbLp.setMarginEnd(dp(11));
        mBadge.setLayoutParams(mbLp);
        mBadge.setBackground(cardBg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));

        LinearLayout mCol = new LinearLayout(this);
        mCol.setOrientation(LinearLayout.VERTICAL);
        mCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView mTitle = new TextView(this);
        mTitle.setText(tr("অনলাইন গেম ও লাইসেন্স সিঙ্ক করুন", "Sync Online Games & License"));
        mTitle.setTextColor(0xFF0F172A);
        mTitle.setTextSize(13f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText(tr("নতুন গেম, প্রাইস ও লাইসেন্স স্ট্যাটাস রিফ্রেশ করতে ট্যাপ করুন", "Tap to refresh games, prices & realtime license"));
        mSub.setTextColor(0xFF64748B);
        mSub.setTextSize(10.5f);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText("SYNC");
        mSoon.setTextColor(0xFF4F46E5);
        mSoon.setTextSize(9.5f);
        mSoon.setTypeface(Typeface.DEFAULT_BOLD);
        mSoon.setPadding(dp(8), dp(4), dp(8), dp(4));
        mSoon.setBackground(cardBg(0xFFEEF2FF, 2, 0xFFC7D2FE, 1));

        moreCard.addView(mBadge);
        moreCard.addView(mCol);
        moreCard.addView(mSoon);
        moreCard.setOnClickListener(v -> {
            showToastPill(tr("🔄 অনলাইন গেম ও লাইসেন্স সিঙ্ক হচ্ছে...", "🔄 Syncing games & license..."));
            syncOnlineCatalog();
            verifySavedLicenseRealtime(true);
        });
        listSec.addView(moreCard);
        listSec.addView(space(10));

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
        lblSetHdr.setText(tr("অ্যাপ সেটিংস", "APP SETTINGS"));
        lblSetHdr.setTextColor(0xFF64748B);
        lblSetHdr.setTextSize(10.5f);
        lblSetHdr.setTypeface(Typeface.DEFAULT_BOLD);
        lblSetHdr.setLetterSpacing(0.08f);
        lblSetHdr.setPadding(dp(2), 0, dp(2), dp(8));
        sSec.addView(lblSetHdr);

        // Language Card (Bangla / English)
        LinearLayout langCard = new LinearLayout(this);
        langCard.setOrientation(LinearLayout.VERTICAL);
        langCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        langCard.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));
        LinearLayout langTop = new LinearLayout(this);
        langTop.setOrientation(LinearLayout.HORIZONTAL);
        langTop.setGravity(Gravity.CENTER_VERTICAL);

        TextView langHdr = new TextView(this);
        langHdr.setText(tr("🌐 ভাষা / Language", "🌐 Language / ভাষা"));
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
        btnLangToggle.setText(isBn() ? "বাংলা → English" : "English → বাংলা");
        btnLangToggle.setTextColor(0xFFFFFFFF);
        btnLangToggle.setBackground(cardBg(0xFFF97316, 2, 0xFFEA580C, 1));
        btnLangToggle.setOnClickListener(v -> {
            String next = isBn() ? "en" : "bn";
            licPrefs().edit().putString("app_lang", next).apply();
            rebuildDashboardPreservingTab(2);
            showToastPill("en".equals(next) ? "🌐 Switched to English" : "🌐 বাংলা ভাষা চালু হয়েছে");
        });
        langTop.addView(langHdr);
        langTop.addView(btnLangToggle);
        langCard.addView(langTop);
        TextView langHint = new TextView(this);
        langHint.setText(tr("বাংলা ও ইংরেজি যেকোনো সময় পরিবর্তন করতে পারবেন।", "Switch between English & Bangla anytime."));
        langHint.setTextColor(0xFF64748B);
        langHint.setTextSize(11f);
        langHint.setPadding(0, dp(5), 0, 0);
        langCard.addView(langHint);
        sSec.addView(langCard);
        sSec.addView(space(10));

        LinearLayout settingsCard = new LinearLayout(this);
        settingsCard.setOrientation(LinearLayout.VERTICAL);
        settingsCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        settingsCard.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));

        LinearLayout setTopRow = new LinearLayout(this);
        setTopRow.setOrientation(LinearLayout.HORIZONTAL);
        setTopRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView setHdr = new TextView(this);
        setHdr.setText(tr("⚙ Minimize করলে লোগো হাইড করুন", "⚙ Hide Floating Logo on Minimize"));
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
            boolean cur = licPrefs().getBoolean("stealth_hide_bubble", false);
            boolean next = !cur;
            licPrefs().edit().putBoolean("stealth_hide_bubble", next).apply();
            refreshStealthToggleUi();
            showToastPill(next
                    ? tr("👻 Hide ON! Minimize করে লোগোর জায়গায় ৪-৫ বার ট্যাপ করলে ফিরে আসবে", "👻 Hide ON! Tap hidden bubble area 4-5x to restore")
                    : tr("👁️ Hide OFF • Minimize করলে ফ্লোটিং লোগো দেখাবে", "👁️ Hide OFF • Floating bubble stays visible"));
        });
        refreshStealthToggleUi();

        setTopRow.addView(setHdr);
        setTopRow.addView(btnStealthToggle);
        settingsCard.addView(setTopRow);

        TextView setHint = new TextView(this);
        setHint.setText(tr(
                "ON থাকলে প্যানেলে Minimize চাপলে লোগো স্ক্রিন থেকে লুকিয়ে যাবে — লোগোর জায়গায় পরপর ৪-৫ বার ট্যাপ করলে প্যানেল আবার খুলে যাবে!",
                "When ON, Minimize completely hides the bubble icon — quickly tap that spot 4-5 times to reopen the panel!"
        ));
        setHint.setTextColor(0xFF64748B);
        setHint.setTextSize(11f);
        setHint.setPadding(0, dp(6), 0, 0);
        settingsCard.addView(setHint);
        sSec.addView(settingsCard);
        sSec.addView(space(10));

        LinearLayout setToolsCard = new LinearLayout(this);
        setToolsCard.setOrientation(LinearLayout.VERTICAL);
        setToolsCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        setToolsCard.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));

        TextView stHdr = new TextView(this);
        stHdr.setText(tr("টুলস ও সাপোর্ট", "TOOLS & SUPPORT"));
        stHdr.setTextColor(0xFF64748B);
        stHdr.setTextSize(10f);
        stHdr.setTypeface(Typeface.DEFAULT_BOLD);
        stHdr.setLetterSpacing(0.06f);
        setToolsCard.addView(stHdr);
        setToolsCard.addView(space(8));

        Button btnSetTg = new Button(this);
        btnSetTg.setText(tgLabel(tr("অ্যাডমিন কন্টাক্ট (Telegram)", "Contact Admin (Telegram)")));
        btnSetTg.setTextColor(0xFFFFFFFF);
        btnSetTg.setTextSize(12.5f);
        btnSetTg.setAllCaps(false);
        btnSetTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetTg.setPadding(dp(12), dp(10), dp(12), dp(10));
        btnSetTg.setBackground(gradBg(0xFF0284C7, 0xFF0EA5E9, 3, 0, 0));
        btnSetTg.setOnClickListener(v -> openAdminTelegram());

        Button btnSetLic = new Button(this);
        btnSetLic.setText(tr("🔑 লাইসেন্স ও গেম বিস্তারিত দেখুন", "🔑 Open License Details & Games"));
        btnSetLic.setTextColor(0xFF0F172A);
        btnSetLic.setTextSize(12.5f);
        btnSetLic.setAllCaps(false);
        btnSetLic.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetLic.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetLic.setBackground(cardBg(0xFFF8FAFC, 3, 0xFFCBD5E1, 1));
        btnSetLic.setOnClickListener(v -> showLicenseInfoPanel());

        Button btnSetSync = new Button(this);
        btnSetSync.setText(tr("↻ অনলাইন ক্যাটালগ ও আপডেট সিঙ্ক", "↻ Sync Online Catalog & Updates"));
        btnSetSync.setTextColor(0xFF4F46E5);
        btnSetSync.setTextSize(12.5f);
        btnSetSync.setAllCaps(false);
        btnSetSync.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetSync.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetSync.setBackground(cardBg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
        btnSetSync.setOnClickListener(v -> {
            showToastPill(tr("🔄 অনলাইন গেম সিঙ্ক হচ্ছে...", "🔄 Syncing online games..."));
            syncOnlineCatalog();
            verifySavedLicenseRealtime(true);
        });

        Button btnSetCloseOv = new Button(this);
        btnSetCloseOv.setText(tr("✕ ফ্লোটিং প্যানেল বন্ধ করুন", "✕ Close Active Floating Panel"));
        btnSetCloseOv.setTextColor(0xFFDC2626);
        btnSetCloseOv.setTextSize(12.5f);
        btnSetCloseOv.setAllCaps(false);
        btnSetCloseOv.setTypeface(Typeface.DEFAULT_BOLD);
        btnSetCloseOv.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnSetCloseOv.setBackground(cardBg(0xFFFEF2F2, 3, 0xFFFECACA, 1));
        btnSetCloseOv.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill(tr("ফ্লোটিং প্যানেল বন্ধ হয়েছে", "Floating panel closed"));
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

        LinearLayout infoFoot = new LinearLayout(this);
        infoFoot.setOrientation(LinearLayout.VERTICAL);
        infoFoot.setPadding(dp(14), dp(12), dp(14), dp(12));
        infoFoot.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));
        TextView tvVerInfo = new TextView(this);
        String accMail = getAccountEmail();
        tvVerInfo.setText(Guard.isAdminBuild()
                ? ("Admin Mode: Unlimited Access (All Games Unlocked • No Login)\nApp: PP LHP Admin v1  •  Build " + getAppVersionCode() + "\nDevice ID: " + Guard.getDeviceId(this))
                : (tr("অ্যাকাউন্ট: ", "Account: ") + (accMail.isEmpty() ? "-" : accMail) + "\n" +
                tr("ডিভাইস লক: সক্রিয় (১ ডিভাইস)\n", "Device Lock: Active (1 Device Only)\n") +
                "App: PP LHP v1  •  Build " + getAppVersionCode() + "\nDevice ID: " + Guard.getDeviceId(this)));
        tvVerInfo.setTextColor(0xFF64748B);
        tvVerInfo.setTextSize(11f);
        tvVerInfo.setLineSpacing(dp(3), 1.0f);
        infoFoot.addView(tvVerInfo);
        if (!Guard.isAdminBuild()) {
            infoFoot.addView(space(10));
            Button btnAccLogout = new Button(this);
            btnAccLogout.setText(tr("🚪 অ্যাকাউন্ট লগআউট করুন", "🚪 Logout Account"));
            btnAccLogout.setTextColor(0xFFDC2626);
            btnAccLogout.setTextSize(12f);
            btnAccLogout.setAllCaps(false);
            btnAccLogout.setTypeface(Typeface.DEFAULT_BOLD);
            btnAccLogout.setPadding(dp(12), dp(8), dp(12), dp(8));
            btnAccLogout.setBackground(cardBg(0xFFFEF2F2, 3, 0xFFFECACA, 1));
            btnAccLogout.setOnClickListener(v -> clearAccountSession(tr("লগআউট সম্পন্ন হয়েছে", "Signed out cleanly.")));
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
        tvDetailGamePill.setText("✓ Installed");
        tvDetailGamePill.setTextColor(0xFF059669);
        tvDetailGamePill.setTextSize(10);
        tvDetailGamePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetailGamePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetailGamePill.setBackground(cardBg(0xFFECFDF5, 2, 0xFFA7F3D0, 1));

        tvDetModePill = new TextView(this);
        tvDetModePill.setText("ROOT");
        tvDetModePill.setTextColor(0xFFB45309);
        tvDetModePill.setTextSize(10);
        tvDetModePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetModePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetModePill.setBackground(cardBg(0xFFFEF3C7, 2, 0xFFFDE68A, 1));

        tvDetLicPill = new TextView(this);
        tvDetLicPill.setText("LOCKED");
        tvDetLicPill.setTextColor(0xFFDC2626);
        tvDetLicPill.setTextSize(10);
        tvDetLicPill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetLicPill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetLicPill.setBackground(cardBg(0xFFFEF2F2, 2, 0xFFFECACA, 1));

        detBadgesRow.addView(tvDetailGamePill);
        detBadgesRow.addView(spaceW(6));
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
        tvFeatHdr.setText(tr("✨ ফিচারসমূহ", "✨ Included Features"));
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

        btnLaunchGame = makeGradBtn("🚀  Launch " + selectedGameTitle + " + Open Panel", 0xFF4F46E5, 0xFF7C3AED, v -> startPanel(true));
        Button btnOpenOnly = makeGradBtn("⚡  Open Floating Panel Now", 0xFF059669, 0xFF10B981, v -> startPanel(false));

        Button btnStop = new Button(this);
        btnStop.setText("Close Floating Panel");
        btnStop.setTextColor(0xFFDC2626);
        btnStop.setTextSize(13.5f);
        btnStop.setAllCaps(false);
        btnStop.setTypeface(Typeface.DEFAULT_BOLD);
        btnStop.setPadding(dp(16), dp(12), dp(16), dp(12));
        btnStop.setGravity(Gravity.CENTER);
        btnStop.setBackground(cardBg(0xFFFEF2F2, 12, 0xFFFECACA, 1));
        btnStop.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            showToastPill("Floating panel closed");
        });

        detailRunWrap.addView(btnLaunchGame);
        detailRunWrap.addView(space(10));
        detailRunWrap.addView(btnOpenOnly);
        detailRunWrap.addView(space(10));
        detailRunWrap.addView(btnStop);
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
        tvLockHdr.setText(tr("🔒 প্রিভিউ মোড — এই গেমটি কেনা/আনলক করা নেই", "🔒 Preview Mode — Game Not Purchased"));
        tvLockHdr.setTextColor(0xFF92400E);
        tvLockHdr.setTextSize(13f);
        tvLockHdr.setTypeface(Typeface.DEFAULT_BOLD);
        detailLockedWrap.addView(tvLockHdr);

        TextView tvLockSub = new TextView(this);
        tvLockSub.setText(tr(
                "আপনি নিচে সব ফিচার ও গাইড দেখতে পারবেন। গেমটি রান করতে হলে লাইসেন্স কিনে কী অ্যাক্টিভেট করুন:",
                "Inspect all features & guide below. Buy a plan or activate your license key to unlock Launch & Run buttons:"));
        tvLockSub.setTextColor(0xFF78350F);
        tvLockSub.setTextSize(11f);
        tvLockSub.setPadding(0, dp(3), 0, dp(10));
        detailLockedWrap.addView(tvLockSub);

        detailPriceRows = new LinearLayout(this);
        detailPriceRows.setOrientation(LinearLayout.VERTICAL);
        detailLockedWrap.addView(detailPriceRows);
        detailLockedWrap.addView(space(8));

        btnDetBuyTg = makeGradBtn(tr("কিনতে অ্যাডমিনকে মেসেজ দিন (Telegram)", "Buy / Contact Admin (Telegram)"),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnDetBuyTg.setText(tgLabel(tr("কিনতে অ্যাডমিনকে মেসেজ দিন (Telegram)", "Buy / Contact Admin (Telegram)")));
        btnDetActivateKey = new Button(this);
        btnDetActivateKey.setText(tr("🎟️ রিডিম কোড / লাইসেন্স দিন", "🎟️ Redeem Game Key"));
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
        tvBfTitle.setText(tr("🛡️ 'Cheating Warning' / ব্যান ফিক্স টুল (Root)", "🛡️ Fix 'Cheating Warning' / Account Ban (Root)"));
        tvBfTitle.setTextColor(0xFF991B1B);
        tvBfTitle.setTextSize(12.5f);
        tvBfTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailBanFixWrap.addView(tvBfTitle);

        TextView tvBfSub = new TextView(this);
        tvBfSub.setText(tr(
                "ডেটা ক্লিয়ার/আনইনস্টল করেও ব্যান দেখালে Play Games সাইন-আউট ও ডিভাইস/অ্যাড আইডি রিসেট করুন:",
                "If ban persists after Clear Data/Reinstall, reset Play Games auto-login + Ad ID + Device ID here:"));
        tvBfSub.setTextColor(0xFF7F1D1D);
        tvBfSub.setTextSize(11f);
        tvBfSub.setPadding(0, dp(3), 0, dp(9));
        detailBanFixWrap.addView(tvBfSub);

        btnBanFixTool = makeGradBtn(tr("🛡️ ফিক্স ব্যান / নতুন ডিভাইস আইডি", "🛡️ Fix Ban / Fresh Device ID"),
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
        tvSbTitle.setText(tr("💾 স্মার্ট সেভ ব্যাকআপ ও রিস্টোর (Root)", "💾 Smart Save Backup & Restore (Root)"));
        tvSbTitle.setTextColor(0xFF166534);
        tvSbTitle.setTextSize(12.5f);
        tvSbTitle.setTypeface(Typeface.DEFAULT_BOLD);
        detailSaveBackupWrap.addView(tvSbTitle);

        TextView tvSbSub = new TextView(this);
        tvSbSub.setText(tr(
                "কয়েন/লেভেল বাইপাস করার আগে সেভ ডেটা ব্যাকআপ রাখুন — চাইলে ১ ট্যাপে আগের অবস্থায় ফিরে যেতে পারবেন:",
                "Snapshot game save files before Level Bypass / Boost — restore in 1 tap anytime:"));
        tvSbSub.setTextColor(0xFF15803D);
        tvSbSub.setTextSize(11f);
        tvSbSub.setPadding(0, dp(3), 0, dp(9));
        detailSaveBackupWrap.addView(tvSbSub);

        LinearLayout sbBtnRow = new LinearLayout(this);
        sbBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSbBackup = makeGradBtn(tr("💾 ব্যাকআপ নিন", "💾 Backup Save"), 0xFF059669, 0xFF10B981,
                v -> runGameSaveAction(false));
        LinearLayout.LayoutParams sbb1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnSbBackup.setLayoutParams(sbb1);

        Button btnSbRestore = makeGradBtn(tr("♻️ রিস্টোর করুন", "♻️ Restore Save"), 0xFF0284C7, 0xFF0EA5E9,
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
        tvGuideHdr.setText(tr("📌 ব্যবহারের নিয়ম", "📌 How to Use"));
        tvGuideHdr.setTextColor(0xFF0F172A);
        tvGuideHdr.setTextSize(12.5f);
        tvGuideHdr.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(tr(
                "১. 'Launch Gossip Harbor + Open Panel' চাপলে গেমের ওপর PP লোগো চলে আসবে।\n" +
                "২. বাবল খুলে '⚡ Auto Sync All' চাপুন -> Energy / Coins / Gems ট্যাব বেছে নিয়ে Apply বা Lock ON দিন।\n" +
                "৩. '🤖 Smart AI ON' চাপলে কাস্টমারের অর্ডার দেখে অটো আইটেম বানাবে ও সার্ভ করবে!",
                "1. Tap 'Launch Gossip Harbor + Open Panel' to show the overlay.\n" +
                "2. Open bubble -> '⚡ Auto Sync All' -> select Energy / Coins / Gems -> Apply or Lock ON.\n" +
                "3. Turn ON '🤖 Smart AI' to craft and serve customer orders automatically!"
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
        btnBack.setText("← Back");
        btnBack.setTextColor(0xFF4F46E5);
        btnBack.setTextSize(13f);
        btnBack.setAllCaps(false);
        btnBack.setTypeface(Typeface.DEFAULT_BOLD);
        btnBack.setPadding(dp(14), dp(10), dp(14), dp(10));
        btnBack.setGravity(Gravity.CENTER);
        btnBack.setBackground(cardBg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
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
        navTab0 = buildNavTab(navDraw0, tr("হোম", "Home"), icoRef0, navRef0, v -> switchMainTab(0));
        navTab1 = buildNavTab(navDraw1, tr("গেমস", "Games"), icoRef1, navRef1, v -> switchMainTab(1));
        navTab2 = buildNavTab(navDraw2, tr("সেটিংস", "Settings"), icoRef2, navRef2, v -> switchMainTab(2));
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
        return "bn".equalsIgnoreCase(licPrefs().getString("app_lang", "en"));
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
        String url = licPrefs().getString("admin_telegram", "https://t.me/ppquest_bot");
        if (url == null || url.trim().isEmpty()) url = "https://t.me/ppquest_bot";
        url = url.trim();
        if (url.startsWith("@")) url = "https://t.me/" + url.substring(1);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Telegram Admin", url));
            showToastPill("📋 " + url);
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
        if (homeSection != null) homeSection.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        if (gameListSection != null) gameListSection.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        if (settingsSection != null) settingsSection.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        if (gameDetailSection != null) gameDetailSection.setVisibility(View.GONE);
        if (dashScroll != null) dashScroll.scrollTo(0, 0);
        updateNavTabStyle(navTab0, navDraw0, navLbl0, idx == 0);
        updateNavTabStyle(navTab1, navDraw1, navLbl1, idx == 1);
        updateNavTabStyle(navTab2, navDraw2, navLbl2, idx == 2);
    }

    private void updateNavTabStyle(LinearLayout tab, VectorNavDrawable drw, TextView lbl, boolean active) {
        if (tab == null || lbl == null) return;
        tab.setBackground(null);
        int col = active ? 0xFFF97316 : 0xFF64748B;
        if (drw != null) drw.setIconColor(col);
        lbl.setTextColor(col);
    }

    private void showGamePanel(boolean open) {
        if (open) {
            returnTabOnBack = activeMainTab;
            if (homeSection != null) homeSection.setVisibility(View.GONE);
            if (gameListSection != null) gameListSection.setVisibility(View.GONE);
            if (settingsSection != null) settingsSection.setVisibility(View.GONE);
            if (gameDetailSection != null) gameDetailSection.setVisibility(View.VISIBLE);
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
        String cached = licPrefs().getString("cached_games", "");
        if (cached != null && !cached.trim().isEmpty()) {
            parseCatalogGamesJson(cached);
        }
        if (catalogGames.isEmpty()) {
            catalogGames.add(new GameEntry("gossipharbor", "Gossip Harbor", "com.mergegames.gossipharbor",
                    "Energy • Coins • Gems • Level Bypass • Smart AI", "ROOT", 1, true, 3, 350, 8, 950, 20, 2400, "07 Dec 2026"));
            catalogGames.add(new GameEntry("rockethit", "Rocket Hit", "com.rocket.hit",
                    "Coins • Rockets • Stage Bypass • Auto-Fire", "ROOT", 2, true, 2, 250, 6, 700, 15, 1800, "07 Dec 2026"));
            catalogGames.add(new GameEntry("chaoscruiser", "Chaos Cruiser", "com.RayGaming.ChaosCruiser",
                    "Auto Coins • Fuel Lock • Boost • Level Bypass", "ROOT", 4, true, 3, 300, 7, 850, 18, 2100, "07 Dec 2026"));
            catalogGames.add(new GameEntry("cryptominer", "Crypto Miner Tycoon", "com.mysterytag.cryptominer",
                    "Auto Coins • Gems • Surge • Level Bypass", "ROOT", 7, true, 3, 350, 8, 950, 20, 2400, "07 Dec 2026"));
        }
    }

    private static String defaultPkgForId(String id) {
        if (id == null) return "com.mergegames.gossipharbor";
        String k = id.trim().toLowerCase(Locale.US);
        if ("rockethit".equals(k)) return "com.rocket.hit";
        if ("chaoscruiser".equals(k)) return "com.RayGaming.ChaosCruiser";
        if ("cryptominer".equals(k)) return "com.mysterytag.cryptominer";
        if ("gossipharbor".equals(k)) return "com.mergegames.gossipharbor";
        return "";
    }

    private void parseCatalogGamesJson(String rawArray) {
        try {
            JSONArray arr = new JSONArray(rawArray);
            List<GameEntry> parsed = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                boolean en = o.optBoolean("enabled", true);
                if (!en) continue;
                String id = o.optString("id", "").trim();
                String title = o.optString("title", id).trim();
                String pkg = o.optString("package_name", "").trim();
                if (pkg.isEmpty()) pkg = o.optString("package", "").trim();
                if (pkg.isEmpty()) pkg = defaultPkgForId(id);
                String sub = o.optString("subtitle", "Mod Boost • Auto Play").trim();
                String mode = o.optString("access_mode", "ROOT").trim();
                String lastUpd = o.optString("last_updated", "07 Dec 2026").trim();
                int minV = Math.max(1, o.optInt("min_version_code", 1));
                JSONObject pr = o.optJSONObject("pricing");
                double d7u = pr != null ? pr.optDouble("d7_usd", 3) : 3;
                int d7b = pr != null ? pr.optInt("d7_bdt", 350) : 350;
                double d30u = pr != null ? pr.optDouble("d30_usd", 8) : 8;
                int d30b = pr != null ? pr.optInt("d30_bdt", 950) : 950;
                double lu = pr != null ? pr.optDouble("life_usd", 20) : 20;
                int lb = pr != null ? pr.optInt("life_bdt", 2400) : 2400;
                if (!id.isEmpty()) parsed.add(new GameEntry(id, title, pkg, sub, mode, minV, true, d7u, d7b, d30u, d30b, lu, lb, lastUpd));
            }
            if (!parsed.isEmpty()) {
                catalogGames.clear();
                catalogGames.addAll(parsed);
            }
        } catch (Throwable ignored) {}
    }

    private String fmtUsd(double v) {
        if (Math.abs(v - Math.round(v)) < 0.001) return "$" + Math.round(v);
        return "$" + String.format(Locale.US, "%.2f", v);
    }

    private String getAccountEmail() {
        if (Guard.isAdminBuild()) return "admin@ppquest.local";
        String em = licPrefs().getString("acc_email", "");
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
        String raw = licPrefs().getString("acc_game_licenses_json", "");
        if (raw == null || raw.trim().isEmpty()) return -1L;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null) return -1L;
            if (!item.optBoolean("active", false)) return -1L;
            long expAt = item.optLong("expires_at", 0L);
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
        if (expSec < 0L) return tr("🔒 লকড", "🔒 Locked");
        if (expSec == 0L) return tr("✓ লাইফটাইম", "✓ Lifetime");
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        if (d > 0) return tr("✓ " + d + " দিন বাকি", "✓ " + d + "d " + h + "h left");
        return tr("✓ " + h + " ঘন্টা বাকি", "✓ " + h + "h left");
    }

    private String formatGameRemainingFull(long expSec) {
        if (expSec < 0L) return tr("🔒 কেনা/অ্যাক্টিভ নেই", "🔒 Not Active");
        if (expSec == 0L) return tr("♾️ লাইফটাইম (মেয়াদ শেষ নেই)", "♾️ Lifetime (Never Expires)");
        long nowSec = System.currentTimeMillis() / 1000L;
        long diff = Math.max(0L, expSec - nowSec);
        long d = diff / 86400L;
        long h = (diff % 86400L) / 3600L;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
        String dtStr = sdf.format(new java.util.Date(expSec * 1000L));
        return dtStr + " (" + (d > 0 ? tr(d + " দিন " + h + " ঘন্টা বাকি", d + "d " + h + "h left")
                : tr(h + " ঘন্টা বাকি", h + "h left")) + ")";
    }

    private void clearAccountSession(String msg) {
        if (Guard.isAdminBuild()) return;
        licPrefs().edit()
                .remove("acc_email")
                .remove("acc_uid")
                .remove("acc_name")
                .remove("acc_id_token")
                .remove("acc_refresh_token")
                .remove("acc_token_exp")
                .remove("acc_game_licenses_json")
                .apply();
        refreshLicenseBadge();
        renderGameCatalogCards();
        renderHomeLastUsedGame();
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
            if ("NET_ERR".equals(res.code) || "VAULT_FAIL".equals(res.code) || "SEC_FAIL".equals(res.code)) {
                return;
            }
            if (!res.ok) {
                ui.post(() -> clearAccountSession(res.error.isEmpty() ? tr("সেশন লকড/এক্সপায়ার্ড", "Session locked or expired") : res.error));
                return;
            }
            saveAccountState(res);
            if (res.gamesJson != null && !res.gamesJson.trim().isEmpty()) {
                licPrefs().edit().putString("cached_games", res.gamesJson).apply();
                parseCatalogGamesJson(res.gamesJson);
            }
            ui.post(() -> {
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
                if (gameDetailSection != null && gameDetailSection.getVisibility() == View.VISIBLE) {
                    boolean allowed = isGameAllowedByLicense(selectedGameId);
                    refreshDetailAccessState(findGameById(selectedGameId));
                    if (!allowed) {
                        showToastPill(tr("🔒 লাইসেন্স আপডেট হয়েছে: এই গেম এখন লকড", "🔒 License updated: this game is locked"));
                    }
                }
            });
        }).start();
    }

    private void syncOnlineCatalog() {
        new Thread(() -> {
            String raw = Guard.fetchGamesAndConfigFromServer(this);
            if (raw == null || raw.trim().isEmpty()) return;
            try {
                JSONObject obj = new JSONObject(raw);
                JSONArray gArr = obj.optJSONArray("games");
                if (gArr != null && gArr.length() > 0) {
                    licPrefs().edit().putString("cached_games", gArr.toString()).apply();
                    parseCatalogGamesJson(gArr.toString());
                }
                JSONObject au = obj.optJSONObject("app_update");
                if (au != null) {
                    otaLatestVerCode = au.optInt("latest_version_code", 1);
                    otaLatestVerName = au.optString("latest_version_name", "1.0");
                    otaMinReqCode = au.optInt("min_required_version_code", 1);
                    otaLatestBuildId = au.optString("latest_build_id", "").trim();
                    otaDownloadUrl = au.optString("download_url", "").trim();
                    otaReleaseNotes = au.optString("release_notes", "").trim();
                    otaForceUpdate = au.optBoolean("is_force_update", true);
                    otaMaintMode = au.optBoolean("maintenance_mode", false);
                    otaMaintMsg = au.optString("maintenance_message", "").trim();
                    String admTg = au.optString("admin_telegram", "").trim();
                    if (!admTg.isEmpty()) licPrefs().edit().putString("admin_telegram", admTg).apply();
                }
                verifySavedLicenseRealtime(true);
                ui.post(() -> {
                    renderGameCatalogCards();
                    renderHomeLastUsedGame();
                    refreshChecks();
                    checkPendingOtaPopups();
                });
            } catch (Throwable ignored) {}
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
        if ("gossipharbor".equals(id)) {
            iv.setImageResource(R.drawable.ic_g_gh);
        } else if ("rockethit".equals(id)) {
            iv.setImageResource(R.drawable.ic_g_rh);
        } else if ("chaoscruiser".equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cc);
        } else if ("cryptominer".equals(id)) {
            iv.setImageResource(R.drawable.ic_g_cmt);
        } else {
            iv.setImageResource(R.drawable.app_icon);
        }
    }

    private LinearLayout createGameCardView(final GameEntry g, final String topBadgeOverride) {
        final int myVer = getAppVersionCode();
        final boolean needsUpdate = myVer < g.minVer;
        final boolean installed = isPkgInstalled(g.pkg);
        final boolean licensed = isGameAllowedByLicense(g.id);

        LinearLayout outerCard = new LinearLayout(this);
        outerCard.setOrientation(LinearLayout.VERTICAL);
        int borderCol = !licensed ? 0xFFFCA5A5 : (needsUpdate ? 0xFFFDE68A : (installed ? 0xFF6EE7B7 : 0xFFC7D2FE));
        outerCard.setBackground(cardBg(0xFFFFFFFF, 3, borderCol, 1));
        outerCard.setElevation(dp(3));

        // Top Owned/Installed or Custom Highlight Badge Bar
        if (installed || topBadgeOverride != null) {
            LinearLayout topStrip = new LinearLayout(this);
            topStrip.setOrientation(LinearLayout.HORIZONTAL);
            topStrip.setGravity(Gravity.CENTER_VERTICAL);
            topStrip.setPadding(dp(12), dp(5), dp(12), dp(5));
            topStrip.setBackgroundColor(installed ? 0xFFECFDF5 : 0xFFEEF2FF);

            TextView tvOwn = new TextView(this);
            tvOwn.setText(topBadgeOverride != null ? topBadgeOverride : tr("📱 আপনার ডিভাইসে আছে • INSTALLED", "📱 YOUR DEVICE • INSTALLED"));
            tvOwn.setTextColor(installed ? 0xFF047857 : 0xFF4338CA);
            tvOwn.setTextSize(9.5f);
            tvOwn.setTypeface(Typeface.DEFAULT_BOLD);
            tvOwn.setLetterSpacing(0.05f);
            tvOwn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            topStrip.addView(tvOwn);

            if (installed && topBadgeOverride != null) {
                TextView tvInstMark = new TextView(this);
                tvInstMark.setText("📱 INSTALLED");
                tvInstMark.setTextColor(0xFF047857);
                tvInstMark.setTextSize(9.5f);
                tvInstMark.setTypeface(Typeface.DEFAULT_BOLD);
                topStrip.addView(tvInstMark);
            }
            outerCard.addView(topStrip);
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
        clipRounded(iv, 3);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tTitle = new TextView(this);
        tTitle.setText(g.title);
        tTitle.setTextColor(0xFF0F172A);
        tTitle.setTextSize(15.5f);
        tTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tTitle.setPadding(0, 0, 0, dp(5));

        info.addView(tTitle);

        LinearLayout pillsRow = new LinearLayout(this);
        pillsRow.setOrientation(LinearLayout.HORIZONTAL);
        pillsRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView mPill = new TextView(this);
        boolean isNonRoot = "NON-ROOT".equals(g.accessMode);
        mPill.setText(isNonRoot ? "NON-ROOT" : "ROOT");
        mPill.setTextColor(isNonRoot ? 0xFF047857 : 0xFFB45309);
        mPill.setTextSize(9.5f);
        mPill.setTypeface(Typeface.DEFAULT_BOLD);
        mPill.setPadding(dp(7), dp(2), dp(7), dp(2));
        mPill.setBackground(cardBg(isNonRoot ? 0xFFD1FAE5 : 0xFFFEF3C7, 2, isNonRoot ? 0xFFA7F3D0 : 0xFFFDE68A, 1));

        TextView tvUpd = new TextView(this);
        tvUpd.setText(tr("আপডেট: ", "Updated: ") + g.lastUpdated);
        tvUpd.setTextColor(0xFF64748B);
        tvUpd.setTextSize(10f);
        tvUpd.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        pillsRow.addView(mPill);
        pillsRow.addView(spaceW(6));
        pillsRow.addView(tvUpd);
        info.addView(pillsRow);

        long expSec = getGameExpirySec(g.id);
        TextView tSubStatus = new TextView(this);
        tSubStatus.setText((installed ? tr("✓ ইনস্টল্ড", "✓ Installed") : tr("ইনস্টল নেই", "Not Installed"))
                + "  •  " + formatGameRemainingShort(expSec));
        tSubStatus.setTextColor(licensed ? 0xFF059669 : 0xFFDC2626);
        tSubStatus.setTextSize(10f);
        tSubStatus.setTypeface(Typeface.DEFAULT_BOLD);
        tSubStatus.setPadding(0, dp(4), 0, 0);
        info.addView(tSubStatus);

        TextView btnOpen = new TextView(this);
        if (needsUpdate) {
            btnOpen.setText(tr("আপডেট ›", "Update ›"));
            btnOpen.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 3, 0, 0));
        } else if (!licensed) {
            btnOpen.setText(tr("দেখুন ›", "View ›"));
            btnOpen.setBackground(gradBg(0xFF334155, 0xFF0F172A, 3, 0, 0));
        } else {
            btnOpen.setText(tr("খুলুন ›", "Open ›"));
            btnOpen.setBackground(gradBg(0xFF4F46E5, 0xFF7C3AED, 3, 0, 0));
        }
        btnOpen.setTextColor(Color.WHITE);
        btnOpen.setTextSize(11.5f);
        btnOpen.setTypeface(Typeface.DEFAULT_BOLD);
        btnOpen.setPadding(dp(11), dp(7), dp(11), dp(7));

        card.addView(iv);
        card.addView(info);
        card.addView(btnOpen);
        outerCard.addView(card);
        outerCard.setOnClickListener(v -> onGameCardTapped(g));
        return outerCard;
    }

    private void renderHomeLastUsedGame() {
        if (homeLastGameContainer == null) return;
        homeLastGameContainer.removeAllViews();
        if (catalogGames.isEmpty()) return;

        String savedLastId = licPrefs().getString("last_game_id", "").trim();
        GameEntry picked = null;
        if (!savedLastId.isEmpty()) {
            for (GameEntry g : catalogGames) {
                if (g.id.equalsIgnoreCase(savedLastId)) { picked = g; break; }
            }
        }
        String badge = savedLastId.isEmpty() ? "⚡ QUICK START" : "⏱ LAST USED";
        if (picked == null) {
            for (GameEntry g : catalogGames) {
                if (isPkgInstalled(g.pkg)) { picked = g; break; }
            }
        }
        if (picked == null) picked = catalogGames.get(0);
        homeLastGameContainer.addView(createGameCardView(picked, badge));
    }

    private void renderGameCatalogCards() {
        if (gamesContainer == null) return;
        gamesContainer.removeAllViews();
        for (final GameEntry g : catalogGames) {
            gamesContainer.addView(createGameCardView(g, null));
            gamesContainer.addView(space(10));
        }
    }

    private boolean isUpdateRequired() {
        if (Guard.isAdminBuild()) return false;
        int myVer = getAppVersionCode();
        if (myVer < otaLatestVerCode || myVer < otaMinReqCode) return true;
        String localBid = Guard.getLocalBuildId(this);
        if (!otaLatestBuildId.isEmpty() && !localBid.isEmpty() && !otaLatestBuildId.equalsIgnoreCase(localBid)) {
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
        return "1.0";
    }

    private void showLockedGamePricingDialog(final GameEntry g) {
        if (isFinishing() || g == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFCBD5E1, 1));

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
        ts.setText(tr("🔒 এই গেমের লাইসেন্স আনলক করা নেই", "🔒 Game Locked • Choose a Plan"));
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
        prBox.setBackground(cardBg(0xFFF8FAFC, 3, 0xFFE2E8F0, 1));

        addPriceTierRow(prBox, tr("📅 ৭ দিন (7 Days)", "📅 7 Days Plan"), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
        addPriceTierRow(prBox, tr("📆 ৩০ দিন (30 Days)", "📆 30 Days Plan"), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
        addPriceTierRow(prBox, tr("♾️ লাইফটাইম (Lifetime)", "♾️ Lifetime Plan"), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);

        box.addView(prBox);
        box.addView(space(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(true).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        Button btnBuyTg = makeGradBtn(tr("কিনতে অ্যাডমিনকে মেসেজ দিন (Telegram)", "Buy Now • Contact Admin (Telegram)"),
                0xFF0284C7, 0xFF0EA5E9, v -> openAdminTelegram());
        btnBuyTg.setText(tgLabel(tr("কিনতে অ্যাডমিনকে মেসেজ দিন (Telegram)", "Buy Now • Contact Admin (Telegram)")));
        Button btnEnterKey = new Button(this);
        btnEnterKey.setText(tr("🔑 লাইসেন্স কী আছে? এখনি দিন", "🔑 Already Have Key? Activate"));
        btnEnterKey.setTextColor(0xFF4F46E5);
        btnEnterKey.setTextSize(12f);
        btnEnterKey.setAllCaps(false);
        btnEnterKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnEnterKey.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnEnterKey.setBackground(cardBg(0xFFEEF2FF, 3, 0xFFC7D2FE, 1));
        btnEnterKey.setOnClickListener(v -> {
            dlg.dismiss();
            showLicenseDialog(g.id, null, false, false);
        });

        Button btnClose = new Button(this);
        btnClose.setText(tr("বন্ধ করুন", "Close"));
        btnClose.setTextColor(0xFF64748B);
        btnClose.setTextSize(12f);
        btnClose.setAllCaps(false);
        btnClose.setBackground(cardBg(0xFFF1F5F9, 3, 0xFFE2E8F0, 1));
        btnClose.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnClose.setOnClickListener(v -> dlg.dismiss());

        box.addView(btnBuyTg);
        box.addView(space(6));
        box.addView(btnEnterKey);
        box.addView(space(6));
        box.addView(btnClose);
        dlg.show();
    }

    private void addPriceTierRow(LinearLayout parent, String label, String usdTxt, String bdtTxt, int accent) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(10), dp(8), dp(10), dp(8));
        r.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));

        TextView tl = new TextView(this);
        tl.setText(label);
        tl.setTextColor(0xFF0F172A);
        tl.setTextSize(12f);
        tl.setTypeface(Typeface.DEFAULT_BOLD);
        tl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tp = new TextView(this);
        tp.setText(usdTxt + "  |  " + bdtTxt);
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
        licPrefs().edit().putString("last_game_id", g.id).apply();
        renderHomeLastUsedGame();
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (tvDetModePill != null) {
            boolean nr = "NON-ROOT".equals(g.accessMode);
            setPill(tvDetModePill, nr ? "NON-ROOT" : "ROOT",
                    nr ? 0xFF047857 : 0xFFB45309,
                    nr ? 0xFFD1FAE5 : 0xFFFEF3C7,
                    nr ? 0xFFA7F3D0 : 0xFFFDE68A);
        }
        if (btnLaunchGame != null) btnLaunchGame.setText("🚀  Launch " + g.title + " + Open Panel");
        boolean isRh = "rockethit".equalsIgnoreCase(g.id) || "com.rocket.hit".equals(g.pkg);
        boolean isCc = "chaoscruiser".equalsIgnoreCase(g.id) || "com.RayGaming.ChaosCruiser".equals(g.pkg);
        boolean isCmt = "cryptominer".equalsIgnoreCase(g.id) || "com.mysterytag.cryptominer".equals(g.pkg);
        if (detailFeaturesList != null) {
            detailFeaturesList.removeAllViews();
            String[] lines;
            if (isRh) {
                lines = new String[] {
                    tr("• 💰 অটো কয়েনস ও রকেট/অ্যামো ইনজেক্ট", "• 💰 Auto Coins & Rockets / Ammo Boost"),
                    tr("• 🆙 স্মার্ট স্টেজ / লেভেল বাইপাস (Lv. ১-২৫০)", "• 🆙 Smart Stage / Level Bypass (Lv. 1–250)"),
                    tr("• 🚀 অটো-ফায়ার ও স্পিড কন্ট্রোল (Safe/Fast/Turbo)", "• 🚀 Auto-Fire & Speed Selector (Safe/Fast/Turbo)")
                };
            } else if (isCc) {
                lines = new String[] {
                    tr("• 💰 অটো কয়েন ও ক্যাশ বুস্টার", "• 💰 Auto Coins & Cash Injector"),
                    tr("• ⛽ আনলিমিটেড ফুয়েল লক ও বুস্ট", "• ⛽ Unlimited Fuel Lock & Score Boost"),
                    tr("• 🆙 স্মার্ট লেভেল বাইপাস (Lv. ১-১০০) + অটো-ড্রাইভ", "• 🆙 Smart Level Bypass (Lv. 1–100) + Auto-Drive")
                };
            } else if (isCmt) {
                lines = new String[] {
                    tr("• 💰 অটো মাইনার কয়েনস ও জেমস", "• 💰 Auto Miner Coins & Crypto Gems"),
                    tr("• ⚡ পাওয়ার সার্জ বুস্ট ও ফুল বুস্ট", "• ⚡ Power Surge Boost & 1-Tap Boost All"),
                    tr("• 🆙 স্মার্ট লেভেল বাইপাস (Lv. ১-২০০) + অটো-ট্যাপ", "• 🆙 Smart Level Bypass (Lv. 1–200) + Auto-Tap")
                };
            } else {
                lines = new String[] {
                    tr("• ⚡ এনার্জি, কয়েনস ও কাস্টম জেমস অটো ইনজেক্ট", "• ⚡ Auto Energy, Coins & Custom Gems Injector"),
                    tr("• 🆙 স্মার্ট লেভেল বাইপাস (Lv. ১-২০০ ম্যাক্স ক্যাপ)", "• 🆙 Smart Level Bypass (Lv. 1–200 Max Cap)"),
                    tr("• 🤖 স্মার্ট AI অটো অর্ডার ও স্পিড কন্ট্রোল", "• 🤖 Smart AI Auto-Serve & Speed Control")
                };
            }
            for (String line : lines) {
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
            tvGuideHdr.setText(tr("📌 ব্যবহারের নিয়ম", "📌 How to Use"));
        }
        if (tvGuideBody != null) {
            if (isRh) {
                tvGuideBody.setText(tr(
                        "১. 'Launch Rocket Hit + Open Panel' চাপলে গেমের ওপর PP বাবল চলে আসবে ও অটো-সিঙ্ক হবে।\n" +
                        "২. Coins বা Rockets ট্যাবে আপনার ইচ্ছামতো সংখ্যা দিয়ে Apply বা Lock ON দিন।\n" +
                        "৩. '🆙 Stage' ট্যাব দিয়ে না খেলেই কাঙ্ক্ষিত স্টেজ (ম্যাক্স ২৫০) আনলক করুন!",
                        "1. Tap 'Launch Rocket Hit + Open Panel' — panel auto-syncs with the game.\n" +
                        "2. Enter any custom Coins or Rockets amount and tap Apply or Lock ON.\n" +
                        "3. Use '🆙 Stage' tab to bypass stages cleanly (up to game max Lv. 250)!"
                ));
            } else if (isCc) {
                tvGuideBody.setText(tr(
                        "১. 'Launch Chaos Cruiser + Open Panel' চাপলে গেমের ওপর PP বাবল চলে আসবে ও অটো-সিঙ্ক হবে।\n" +
                        "২. Coins / Fuel / Boost ট্যাবে ইচ্ছামতো সংখ্যা লিখে Apply অথবা '⚡ Boost All' দিন।\n" +
                        "৩. '🆙 Level' ট্যাব দিয়ে না খেলেই লেভেল আনলক করুন এবং '🚗 Auto-Drive' ব্যবহার করুন!",
                        "1. Tap 'Launch Chaos Cruiser + Open Panel' — auto-syncs automatically.\n" +
                        "2. Enter any custom Coins / Fuel / Boost amount and tap Apply or Boost All.\n" +
                        "3. Use '🆙 Level' tab for Level Bypass (Max Lv. 100) & toggle Auto-Drive!"
                ));
            } else if (isCmt) {
                tvGuideBody.setText(tr(
                        "১. 'Launch Crypto Miner Tycoon + Open Panel' চাপলে গেমের ওপর বাবল আসবে ও অটো-সিঙ্ক হবে।\n" +
                        "২. Coins / Surge / Gems ট্যাবে আপনার ইচ্ছামতো সংখ্যা দিয়ে Apply বা Lock ON দিন।\n" +
                        "৩. '🆙 Level' ট্যাব দিয়ে লেভেল আনলক (ম্যাক্স ২০০) ও '⛏️ Auto-Tap' স্পিড কন্ট্রোল করুন!",
                        "1. Tap 'Launch Crypto Miner Tycoon + Open Panel' to auto-connect.\n" +
                        "2. Enter any custom Coins / Surge / Gems and tap Apply or Lock ON.\n" +
                        "3. Use '🆙 Level' tab for Level Bypass (Max Lv. 200) & Speed Selector!"
                ));
            } else {
                tvGuideBody.setText(tr(
                        "১. 'Launch Gossip Harbor + Open Panel' চাপলে গেমের ওপর PP লোগো চলে আসবে ও অটো-সিঙ্ক হবে।\n" +
                        "২. Energy / Coins / Gems ট্যাবে আপনার পছন্দমতো সংখ্যা লিখে Apply বা Lock ON দিন।\n" +
                        "৩. '🆙 Level' ট্যাবে লেভেল বাইপাস (ম্যাক্স ২০০) ও '🤖 Smart AI' স্পিড নিয়ন্ত্রণ করুন!",
                        "1. Tap 'Launch Gossip Harbor + Open Panel' to open and auto-sync.\n" +
                        "2. Enter custom Energy / Coins / Gems -> tap Apply or Lock ON.\n" +
                        "3. Use '🆙 Level' for Level Bypass (Max Lv. 200) & '🤖 Smart AI' Speed Control!"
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
                setPill(tvDetLicPill, tr("✓ আনলকড", "✓ UNLOCKED"), 0xFF047857, 0xFFD1FAE5, 0xFFA7F3D0);
            } else {
                setPill(tvDetLicPill, tr("🔒 লকড", "🔒 LOCKED"), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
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
            addPriceTierRow(detailPriceRows, tr("📅 ৭ দিন (7 Days)", "📅 7 Days Plan"), fmtUsd(g.d7Usd), "৳" + g.d7Bdt, 0xFF0284C7);
            addPriceTierRow(detailPriceRows, tr("📆 ৩০ দিন (30 Days)", "📆 30 Days Plan"), fmtUsd(g.d30Usd), "৳" + g.d30Bdt, 0xFF4F46E5);
            addPriceTierRow(detailPriceRows, tr("♾️ লাইফটাইম (Lifetime)", "♾️ Lifetime Plan"), fmtUsd(g.lifeUsd), "৳" + g.lifeBdt, 0xFF059669);
        }
        if (detailBanFixWrap != null) {
            boolean isGh = "gossipharbor".equalsIgnoreCase(g.id) || "com.mergegames.gossipharbor".equals(g.pkg);
            detailBanFixWrap.setVisibility((isGh && licensed) ? View.VISIBLE : View.GONE);
        }
        if (detailSaveBackupWrap != null) {
            detailSaveBackupWrap.setVisibility(licensed ? View.VISIBLE : View.GONE);
        }
    }

    private void runGameSaveAction(final boolean isRestore) {
        final String pkg = selectedGamePkg == null ? "" : selectedGamePkg.trim();
        final String gid = selectedGameId == null ? "game" : selectedGameId.trim().toLowerCase(Locale.US);
        if (pkg.isEmpty()) {
            showToastPill(tr("গেম সিলেক্ট করা নেই!", "No game selected!"));
            return;
        }
        showToastPill(isRestore ? tr("♻️ সেভ রিস্টোর হচ্ছে...", "♻️ Restoring game save...")
                : tr("💾 সেভ ব্যাকআপ হচ্ছে...", "💾 Backing up game save..."));
        new Thread(() -> {
            String[] suPaths = {
                "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/vendor/bin/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su", "su"
            };
            String suBin = "su";
            for (String sp : suPaths) {
                if (!"su".equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String bDir = "/data/local/tmp/pp_lhp_save_backups/" + gid;
            String dDir = "/data/data/" + pkg;
            String sh = isRestore ? (
                "if [ ! -d '" + bDir + "' ]; then echo 'NO_BACKUP'; exit 0; fi\n" +
                "DATA_D='" + dDir + "'\n" +
                "[ ! -d \"$DATA_D\" ] && DATA_D='/data/user/0/" + pkg + "'\n" +
                "if [ ! -d \"$DATA_D\" ]; then echo 'NO_GAME'; exit 0; fi\n" +
                "am force-stop '" + pkg + "' >/dev/null 2>&1\n" +
                "UID=$(stat -c %u:%g \"$DATA_D\" 2>/dev/null)\n" +
                "[ -d '" + bDir + "/shared_prefs' ] && cp -af '" + bDir + "/shared_prefs/.' \"$DATA_D/shared_prefs/\" 2>/dev/null || true\n" +
                "[ -d '" + bDir + "/files' ] && cp -af '" + bDir + "/files/.' \"$DATA_D/files/\" 2>/dev/null || true\n" +
                "[ -n \"$UID\" ] && chown -R $UID \"$DATA_D/shared_prefs\" \"$DATA_D/files\" 2>/dev/null || true\n" +
                "chmod 771 \"$DATA_D/shared_prefs\" \"$DATA_D/files\" 2>/dev/null || true\n" +
                "chmod 660 \"$DATA_D/shared_prefs\"/*.xml 2>/dev/null || true\n" +
                "echo 'RESTORE_OK'\n"
            ) : (
                "DATA_D='" + dDir + "'\n" +
                "[ ! -d \"$DATA_D\" ] && DATA_D='/data/user/0/" + pkg + "'\n" +
                "if [ ! -d \"$DATA_D\" ]; then echo 'NO_GAME'; exit 0; fi\n" +
                "rm -rf '" + bDir + "' && mkdir -p '" + bDir + "/shared_prefs' '" + bDir + "/files'\n" +
                "[ -d \"$DATA_D/shared_prefs\" ] && cp -af \"$DATA_D/shared_prefs/.\" '" + bDir + "/shared_prefs/' 2>/dev/null || true\n" +
                "[ -d \"$DATA_D/files\" ] && cp -af \"$DATA_D/files/.\" '" + bDir + "/files/' 2>/dev/null || true\n" +
                "echo 'BACKUP_OK'\n"
            );
            StringBuilder out = new StringBuilder();
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, "-c", sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                p.waitFor();
            } catch (Throwable e) {
                out.append("ERR: ").append(e.getMessage());
            }
            final String res = out.toString().trim();
            ui.post(() -> {
                if (res.contains("BACKUP_OK")) {
                    showToastPill(tr("✅ " + selectedGameTitle + " সেভ ব্যাকআপ সফল!", "✅ " + selectedGameTitle + " save backed up!"));
                } else if (res.contains("RESTORE_OK")) {
                    showToastPill(tr("✅ সেভ রিস্টোর সফল! এখন গেম ওপেন করুন", "✅ Save restored! Launch game now"));
                } else if (res.contains("NO_BACKUP")) {
                    showToastPill(tr("⚠️ আগে ব্যাকআপ নিন!", "⚠️ No backup found yet — tap Backup first"));
                } else if (res.contains("NO_GAME")) {
                    showToastPill(tr("⚠️ গেমটি ইনস্টল বা একবার ওপেন করা নেই", "⚠️ Game data folder not found (open game once first)"));
                } else {
                    showToastPill(tr("⚠️ রুট পারমিশন দিন (" + res + ")", "⚠️ Root permission required"));
                }
            });
        }).start();
    }

    private void showDeviceResetDialog() {
        if (isFinishing()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFCBD5E1, 1));

        TextView tt = new TextView(this);
        tt.setText(tr("🛡️ ব্যান ফিক্স ও নতুন ডিভাইস আইডি", "🛡️ Ban Fix & Fresh Device Identity"));
        tt.setTextColor(0xFF991B1B);
        tt.setTextSize(15.5f);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tt);

        TextView ts = new TextView(this);
        ts.setText(tr(
                "কেন ডেটা ক্লিয়ার/রি-ইনস্টল করেও ব্যান যায় না?\n" +
                "• Google Play Games অটো লগইন পুরানো ব্যান অ্যাকাউন্ট ধরে রাখে\n" +
                "• Google Ad ID, Device ID ও /Android/data আগের আইডি মনে রাখে\n\n" +
                "সমাধান:\n" +
                "১. নিচে 'Open Play Games' টিপে গেমের অটো সাইন-ইন বন্ধ/আলাদা অ্যাকাউন্ট দিন।\n" +
                "২. 'Reset Device & Ad ID' চাপুন (রুট)।\n" +
                "৩. জেমস ≤ 400 ও এনার্জি ≤ 300 রাখুন + Smart AI ব্যবহার করুন।",
                "Why 'Cheating Warning' persists after Clear Data / Reinstall:\n" +
                "• Google Play Games auto-sign-in re-links your banned User ID\n" +
                "• Google Ad ID, Device ID & /Android/data stay cached on device\n\n" +
                "How to fix:\n" +
                "1. Tap 'Open Play Games' and sign out / turn off auto-login for this game.\n" +
                "2. Tap 'Reset Device & Ad ID' below (Root).\n" +
                "3. Keep Gems <= 400 & Energy <= 300 in new account + use Smart AI."));
        ts.setTextColor(0xFF334155);
        ts.setTextSize(11.5f);
        ts.setLineSpacing(dp(2), 1.0f);
        ts.setPadding(0, dp(8), 0, dp(10));
        box.addView(ts);

        final TextView tvLog = new TextView(this);
        tvLog.setText(tr("স্ট্যাটাস: প্রস্তুত", "Status: Ready"));
        tvLog.setTextColor(0xFF0F172A);
        tvLog.setTextSize(11f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setPadding(dp(10), dp(8), dp(10), dp(8));
        tvLog.setBackground(cardBg(0xFFF8FAFC, 8, 0xFFE2E8F0, 1));
        box.addView(tvLog);
        box.addView(space(10));

        Button btnPg = makeGradBtn(tr("🎮 Play Games সেটিংস খুলুন", "🎮 Open Play Games Settings"),
                0xFF059669, 0xFF10B981, v -> {
            String pgPkg = "com.google.android.play.games";
            try {
                Intent pi = getPackageManager().getLaunchIntentForPackage(pgPkg);
                if (pi != null) {
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pi);
                } else {
                    Intent si = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + pgPkg));
                    startActivity(si);
                }
            } catch (Throwable e) {
                showToastPill(tr("Play Games পাওয়া যায়নি", "Play Games app not found"));
            }
        });

        final Button btnRunReset = makeGradBtn(tr("⚡ Reset Device & Ad ID (Root)", "⚡ Reset Device & Ad ID (Root)"),
                0xFFDC2626, 0xFFB91C1C, null);
        btnRunReset.setOnClickListener(v -> runIdentityResetTool(tvLog, btnRunReset));

        Button btnClose = new Button(this);
        btnClose.setText(tr("বন্ধ করুন", "Close"));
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
        btnRun.setText(tr("⏳ রিসেট হচ্ছে...", "⏳ Resetting IDs..."));
        tvLog.setText("Running root cleanup...");
        new Thread(() -> {
            String[] suPaths = {
                "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/vendor/bin/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su", "su"
            };
            String suBin = "su";
            for (String sp : suPaths) {
                if (!"su".equals(sp) && new java.io.File(sp).exists()) { suBin = sp; break; }
            }
            String targetPkg = "com.mergegames.gossipharbor";
            String newUuid = java.util.UUID.randomUUID().toString();
            java.security.SecureRandom sr = new java.security.SecureRandom();
            StringBuilder hexSb = new StringBuilder();
            for (int i = 0; i < 8; i++) hexSb.append(String.format("%02x", sr.nextInt(256)));
            String newHex16 = hexSb.toString();

            String sh =
                "PKG='" + targetPkg + "'\n" +
                "NEW_AD='" + newUuid + "'\n" +
                "NEW_HEX='" + newHex16 + "'\n" +
                "am force-stop \"$PKG\" >/dev/null 2>&1\n" +
                "pm clear \"$PKG\" >/dev/null 2>&1\n" +
                "rm -rf \"/sdcard/Android/data/$PKG\" \"/storage/emulated/0/Android/data/$PKG\" 2>/dev/null\n" +
                "echo '[OK] Cleared game data & /Android/data'\n" +
                "AD_XML='/data/data/com.google.android.gms/shared_prefs/adid_settings.xml'\n" +
                "if [ -f \"$AD_XML\" ]; then\n" +
                "  sed -i \"s/\\(name=\\\"adid_key\\\"[^>]*>\\)[^<]*/\\1$NEW_AD/\" \"$AD_XML\" 2>/dev/null || true\n" +
                "  am force-stop com.google.android.gms >/dev/null 2>&1\n" +
                "  echo \"[OK] Rotated Ad ID -> $NEW_AD\"\n" +
                "else\n" +
                "  echo '[INFO] Ad ID file not present yet'\n" +
                "fi\n" +
                "SDK=$(getprop ro.build.version.sdk 2>/dev/null)\n" +
                "SSAID='/data/system/users/0/settings_ssaid.xml'\n" +
                "if [ -f \"$SSAID\" ] && grep -q \"package=\\\"$PKG\\\"\" \"$SSAID\" 2>/dev/null; then\n" +
                "  sed -i \"/$PKG/s/value=\\\"[^\\\"]*\\\"/value=\\\"$NEW_HEX\\\"/\" \"$SSAID\" 2>/dev/null || true\n" +
                "  echo \"[OK] Rotated per-app SSAID -> $NEW_HEX\"\n" +
                "elif [ -n \"$SDK\" ] && [ \"$SDK\" -le 25 ] 2>/dev/null; then\n" +
                "  settings put secure android_id \"$NEW_HEX\" 2>/dev/null\n" +
                "  echo \"[OK] Updated android_id -> $NEW_HEX\"\n" +
                "else\n" +
                "  echo '[INFO] On Android 8+, ensure Play Games is signed out too'\n" +
                "fi\n" +
                "echo 'DONE_RESET'\n";

            StringBuilder out = new StringBuilder();
            int rc = -1;
            try {
                Process p = Runtime.getRuntime().exec(new String[] { suBin, "-c", sh });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
                String l;
                while ((l = br.readLine()) != null) out.append(l).append('\n');
                while ((l = er.readLine()) != null) out.append("ERR: ").append(l).append('\n');
                rc = p.waitFor();
            } catch (Throwable e) {
                out.append("Error: ").append(e.getMessage()).append('\n');
            }
            final String logTxt = out.toString().trim();
            final boolean ok = rc == 0 && logTxt.contains("DONE_RESET");
            ui.post(() -> {
                btnRun.setEnabled(true);
                btnRun.setText(tr("⚡ Reset Device & Ad ID (Root)", "⚡ Reset Device & Ad ID (Root)"));
                tvLog.setText(logTxt.isEmpty() ? "Root access failed (grant SU permission)" : logTxt);
                if (ok) {
                    showToastPill(tr("✅ নতুন ডিভাইস/অ্যাড আইডি সেট হয়েছে! Play Games সাইন-আউট করে গেম খুলুন",
                            "✅ Fresh IDs applied! Sign out Play Games & launch game"));
                } else {
                    showToastPill(tr("⚠️ রুট পারমিশন দিন বা লগ দেখুন", "⚠️ Grant Root permission & retry"));
                }
            });
        }).start();
    }

    private void checkPendingOtaPopups() {
        if (isFinishing() || splashView == null || splashView.getVisibility() == View.VISIBLE) return;
        if (Guard.isAdminBuild()) {
            if (dashboardView != null) dashboardView.setVisibility(View.VISIBLE);
            return;
        }
        if (otaMaintMode && !maintDialogShown) {
            maintDialogShown = true;
            if (dashboardView != null) dashboardView.setVisibility(View.INVISIBLE);
            showMaintenanceDialog();
            return;
        }
        if (isUpdateRequired()) {
            if (dashboardView != null) dashboardView.setVisibility(View.INVISIBLE);
            if (activeUpdateDlg == null || !activeUpdateDlg.isShowing()) {
                String headline = "A new update is required to continue using PP LHP V1.";
                for (GameEntry g : catalogGames) {
                    if (g.enabled && getAppVersionCode() < g.minVer) {
                        headline = "New game '" + g.title + "' & engine updates are ready!";
                        break;
                    }
                }
                showUpdateDialog(headline, true);
            }
        } else {
            if (dashboardView != null && !otaMaintMode) dashboardView.setVisibility(View.VISIBLE);
        }
    }

    private void showMaintenanceDialog() {
        if (isFinishing()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(18));
        box.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFFECACA, 1));
        TextView t = new TextView(this);
        t.setText("🛠️ Server Maintenance");
        t.setTextColor(0xFFDC2626);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView m = new TextView(this);
        m.setText(otaMaintMsg.isEmpty() ? "App is currently under maintenance. Please check back soon." : otaMaintMsg);
        m.setTextColor(0xFF475569);
        m.setTextSize(13);
        m.setPadding(0, dp(8), 0, dp(14));
        Button bExit = makeGradBtn("Exit App", 0xFFDC2626, 0xFFB91C1C, v -> finish());
        box.addView(t);
        box.addView(m);
        box.addView(bExit);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(box).setCancelable(false).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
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
        topPill.setText("✨ MANDATORY UPDATE");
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
        t.setText("New Update Ready!");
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
                ? ("v" + curVer + "   ➔   v" + newVer + " (Build " + otaLatestVerCode + ")")
                : ("v" + newVer + " • New Patch" + (otaLatestBuildId.isEmpty() ? "" : " #" + otaLatestBuildId));
        TextView tvVerStrip = new TextView(this);
        tvVerStrip.setText("🚀  " + verDiffText);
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
        nHdr.setText("📌 What's New in This Update");
        nHdr.setTextColor(0xFF334155);
        nHdr.setTextSize(12);
        nHdr.setTypeface(Typeface.DEFAULT_BOLD);
        TextView nBody = new TextView(this);
        StringBuilder nb = new StringBuilder();
        if (!otaReleaseNotes.isEmpty()) nb.append(otaReleaseNotes);
        else nb.append("Latest games, improvements & security updates included.");
        for (GameEntry g : catalogGames) {
            if (g.enabled && g.minVer > getAppVersionCode()) {
                nb.append("\n• New Game: ").append(g.title);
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

        final Button btnUpd = makeGradBtn("⬇️  Download & Install Update", 0xFF4F46E5, 0xFF7C3AED, null);
        btnUpd.setOnClickListener(v -> {
            String url = otaDownloadUrl;
            if (url == null || url.trim().isEmpty()) {
                JSONObject cfg = Guard.getVaultConfig(this);
                if (cfg != null) {
                    String r2 = cfg.optString("r2_pub", "");
                    if (!r2.isEmpty()) url = r2 + "/pp_lhp_apk/PP_LHP_V1.apk";
                }
            }
            pb.setVisibility(View.VISIBLE);
            tvProg.setVisibility(View.VISIBLE);
            ApkUpdateTask.startDownloadAndInstall(this, url, pb, tvProg, btnUpd);
        });
        box.addView(btnUpd);
        activeUpdateDlg = dlg;
        dlg.show();
    }

    private void showToastPill(String msg) {
        tvBannerToast.setText(msg);
        bannerToast.setVisibility(View.VISIBLE);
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

    private void setPill(TextView tv, String text, int textColor, int fill, int stroke) {
        tv.setText(text);
        tv.setTextColor(textColor);
        tv.setBackground(cardBg(fill, 8, stroke, 1));
    }

    private Button makeGradBtn(String txt, int c1, int c2, View.OnClickListener oc) {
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
        b.setOnClickListener(oc);
        return b;
    }

    private void refreshChecks() {
        if (tvOverlayPill == null || btnPerm == null || tvDetailGamePill == null) return;
        boolean hasOverlay = (Build.VERSION.SDK_INT < 23) || Settings.canDrawOverlays(this);
        if (hasOverlay) {
            setPill(tvOverlayPill, "✓ Enabled", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvOverlayPill, "Needed", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
        btnPerm.setVisibility(hasOverlay ? View.GONE : View.VISIBLE);
        refreshLicenseBadge();

        boolean gameInstalled = isPkgInstalled(selectedGamePkg);
        if (gameInstalled) {
            setPill(tvDetailGamePill, "✓ Installed & Ready", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            setPill(tvDetailGamePill, "Not Installed", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        }
    }

    private void testOrOpenAccess() {
        setPill(tvCorePill, "Checking...", 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        new Thread(() -> {
            boolean accessOk = false;
            boolean gameRunning = false;
            String[] suPaths = {
                "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/vendor/bin/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su", "su"
            };
            String suBin = "su";
            for (String sp : suPaths) {
                if (!"su".equals(sp) && new java.io.File(sp).exists()) {
                    suBin = sp;
                    break;
                }
            }
            String chkPkg = (selectedGamePkg != null && !selectedGamePkg.trim().isEmpty())
                    ? selectedGamePkg.trim()
                    : "com.mergegames.gossipharbor";
            String pidCmd = chkPkg.contains("gossipharbor")
                    ? ("id; pidof " + chkPkg + ":Game || pidof " + chkPkg)
                    : ("id; pidof " + chkPkg);
            try {
                Process p = Runtime.getRuntime().exec(new String[] {
                    suBin, "-c", pidCmd
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l).append('\n');
                p.waitFor();
                String out = sb.toString();
                accessOk = out.contains("uid=0");
                for (String line : out.split("\n")) {
                    if (line.trim().matches("\\d+")) gameRunning = true;
                }
            } catch (Throwable ignored) {}
            if (!accessOk) {
                try {
                    java.io.File[] entries = new java.io.File("/proc").listFiles();
                    if (entries != null) {
                        for (java.io.File e : entries) {
                            String nm = e.getName();
                            if (!nm.matches("\\d+")) continue;
                            java.io.File memF = new java.io.File(e, "mem");
                            java.io.File cmdF = new java.io.File(e, "cmdline");
                            if (!cmdF.exists()) continue;
                            byte[] b = new byte[128];
                            try (java.io.FileInputStream fis = new java.io.FileInputStream(cmdF)) {
                                int n = fis.read(b);
                                if (n > 0 && new String(b, 0, n).contains(chkPkg)) {
                                    gameRunning = true;
                                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(memF, "rw")) {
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
                    setPill(tvCorePill, "✓ Active", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                    showToastPill("✅ Boost Engine Ready!");
                    if (fRun) setPill(tvDetailGamePill, "✓ Running", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
                } else {
                    setPill(tvCorePill, "Need Root/VM", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
                    showToastPill("⚠️ Root or Virtual Master/VMOS (Root ON) needed");
                    Intent mi = getPackageManager().getLaunchIntentForPackage("com.topjohnwu.magisk");
                    if (mi != null) {
                        mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(mi);
                    }
                }
            });
        }).start();
    }

    private SharedPreferences licPrefs() {
        return getSharedPreferences("pp_lhp_lic", MODE_PRIVATE);
    }

    private void refreshStealthToggleUi() {
        if (btnStealthToggle == null) return;
        boolean on = licPrefs().getBoolean("stealth_hide_bubble", false);
        if (on) {
            btnStealthToggle.setText("👻 Hide: ON");
            btnStealthToggle.setTextColor(Color.WHITE);
            btnStealthToggle.setBackground(cardBg(0xFF4F46E5, 2, 0xFF4338CA, 1));
        } else {
            btnStealthToggle.setText("👁️ Hide: OFF");
            btnStealthToggle.setTextColor(0xFF475569);
            btnStealthToggle.setBackground(cardBg(0xFFF1F5F9, 2, 0xFFCBD5E1, 1));
        }
    }

    private void refreshLicenseBadge() {
        if (Guard.isAdminBuild()) {
            if (tvLicensePill != null) setPill(tvLicensePill, "👑 ADMIN UNLOCKED", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, "👑 ADMIN", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            return;
        }
        int activeCnt = countActiveGames();
        if (!isAccountLoggedIn()) {
            if (tvLicensePill != null) setPill(tvLicensePill, tr("লগইন প্রয়োজন", "Login Required"), 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            if (tvTopBadge != null) setPill(tvTopBadge, "🔑 LOGIN", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
        } else if (activeCnt > 0) {
            if (tvLicensePill != null) setPill(tvLicensePill, "✓ " + activeCnt + (activeCnt == 1 ? " Game" : " Games"), 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            if (tvTopBadge != null) setPill(tvTopBadge, "🔑 " + activeCnt + " ACTIVE", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvLicensePill != null) setPill(tvLicensePill, tr("🎟️ রিডিম করুন", "🎟️ Redeem Key"), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            if (tvTopBadge != null) setPill(tvTopBadge, tr("🎟️ রিডিম", "🎟️ REDEEM"), 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        }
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
        box.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFCBD5E1, 1));

        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView hdrT = new TextView(this);
        hdrT.setText(tr("🔑 গেম লাইসেন্স ও মেয়াদ", "🔑 Per-Game Licenses"));
        hdrT.setTextColor(0xFF0F172A);
        hdrT.setTextSize(16);
        hdrT.setTypeface(Typeface.DEFAULT_BOLD);
        hdrT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView stPill = new TextView(this);
        stPill.setText(activeCnt + " ACTIVE");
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
                "• Account:  " + email + "\n" +
                "• Device ID:  " + Guard.getDeviceId(this) + " (" + tr("১-ডিভাইস লকড", "1-Device Locked") + ")");
        tvDet.setTextColor(0xFF334155);
        tvDet.setTextSize(11.5f);
        tvDet.setLineSpacing(dp(3), 1.0f);
        infoBox.addView(tvDet);
        infoBox.addView(space(10));

        TextView tvGamesHdr = new TextView(this);
        tvGamesHdr.setText(tr("🎮 আপনার অ্যাক্টিভ গেম ও মেয়াদ:", "🎮 Your Active Games & Expiry:"));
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
            gRow.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFA7F3D0, 1));

            ImageView gIv = new ImageView(this);
            applyGameLogo(gIv, ge);
            gIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams gIvLp = new LinearLayout.LayoutParams(dp(32), dp(32));
            gIvLp.setMarginEnd(dp(10));
            gIv.setLayoutParams(gIvLp);
            clipRounded(gIv, 3);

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
            tvNone.setText(tr(
                    "🔑 এখনো কোনো গেমের লাইসেন্স অ্যাক্টিভ নেই।\nনিচে 'রিডিম কোড' এ চাপ দিন অথবা Games থেকে গেম দেখে কিনুন।",
                    "🔑 No active game licenses on your account yet.\nTap 'Redeem Key' below or browse Games tab to activate."));
            tvNone.setTextColor(0xFF64748B);
            tvNone.setTextSize(11.5f);
            tvNone.setPadding(dp(10), dp(10), dp(10), dp(10));
            tvNone.setBackground(cardBg(0xFFFFFFFF, 3, 0xFFE2E8F0, 1));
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
        btnChange.setText(tr("🎟️ রিডিম কোড", "🎟️ Redeem Key"));
        btnChange.setTextColor(0xFF4F46E5);
        btnChange.setTextSize(12f);
        btnChange.setAllCaps(false);
        btnChange.setTypeface(Typeface.DEFAULT_BOLD);
        btnChange.setBackground(cardBg(0xFFEEF2FF, 2, 0xFFC7D2FE, 1));
        btnChange.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnChange.setOnClickListener(v -> {
            dlg.dismiss();
            showLicenseDialog("", null, false, false);
        });

        Button btnTg = new Button(this);
        btnTg.setText(tgLabel(tr("অ্যাডমিন", "Admin")));
        btnTg.setTextColor(0xFF0369A1);
        btnTg.setTextSize(12f);
        btnTg.setAllCaps(false);
        btnTg.setTypeface(Typeface.DEFAULT_BOLD);
        btnTg.setBackground(cardBg(0xFFE0F2FE, 3, 0xFF7DD3FC, 1));
        btnTg.setPadding(dp(10), dp(8), dp(10), dp(8));
        btnTg.setOnClickListener(v -> openAdminTelegram());

        Button btnOk = makeGradBtn(tr("বন্ধ", "Close"), 0xFF0F172A, 0xFF334155, v -> dlg.dismiss());
        btns.addView(btnTg);
        btns.addView(spaceW(6));
        btns.addView(btnChange);
        btns.addView(spaceW(6));
        btns.addView(btnOk);
        box.addView(btns);
        dlg.show();

        verifySavedLicenseRealtime(true);
    }

    private void saveAccountState(Guard.AccountResult res) {
        if (res == null) return;
        SharedPreferences.Editor ed = licPrefs().edit();
        if (res.adminTelegram != null && !res.adminTelegram.trim().isEmpty()) {
            ed.putString("admin_telegram", res.adminTelegram.trim());
        }
        if (res.ok && res.email != null && !res.email.trim().isEmpty()) {
            ed.putString("acc_email", res.email.trim().toLowerCase(Locale.US));
            ed.putString("acc_uid", res.uid == null ? "" : res.uid);
            ed.putString("acc_name", res.displayName == null ? "" : res.displayName);
            if (res.idToken != null && !res.idToken.isEmpty()) ed.putString("acc_id_token", res.idToken);
            if (res.refreshToken != null && !res.refreshToken.isEmpty()) ed.putString("acc_refresh_token", res.refreshToken);
            if (res.tokenExpiresAt > 0L) ed.putLong("acc_token_exp", res.tokenExpiresAt);
            try {
                JSONObject glObj = new JSONObject();
                for (java.util.Map.Entry<String, Guard.GameLicInfo> en : res.gameLicenses.entrySet()) {
                    Guard.GameLicInfo info = en.getValue();
                    if (info == null) continue;
                    JSONObject item = new JSONObject();
                    item.put("game_id", info.gameId);
                    item.put("key", info.key);
                    item.put("expires_at", info.expiresAt);
                    item.put("duration_days", info.durationDays);
                    item.put("active", info.active);
                    item.put("is_expired", info.isExpired);
                    glObj.put(info.gameId, item);
                }
                ed.putString("acc_game_licenses_json", glObj.toString());
            } catch (Throwable ignored) {}
        }
        ed.apply();
    }

    private void showLicenseDialog(final String gameId, final String initialError,
            final boolean launchGameAfter, final boolean launchPanelOnSuccess) {
        if (isFinishing()) return;
        if (!isAccountLoggedIn()) {
            clearAccountSession(tr("দয়া করে আগে লগইন করুন", "Please login first."));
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
        ivPopGift.setImageDrawable(new GiftBoxDrawable());
        ivPopGift.setLayoutParams(new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
        giftIconBox.addView(ivPopGift);

        LinearLayout giftTitCol = new LinearLayout(this);
        giftTitCol.setOrientation(LinearLayout.VERTICAL);
        giftTitCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText(targetEntry != null && gameId != null && !gameId.trim().isEmpty()
                ? tr("রিডিম গিফট: ", "Redeem Gift: ") + targetEntry.title
                : tr("গিফট কী রিডিম করুন", "Redeem Gift Key"));
        title.setTextColor(0xFF0F172A);
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText(tr("একটি কোড দিয়ে ১টি গেম আপনার অ্যাকাউন্টে আনলক হবে।",
                "Unlock a game license directly onto your account."));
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
        tvDev.setText(email + "\nDevice: " + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(10.5f);
        tvDev.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        devRow.addView(tvDev, dLp);

        TextView btnCopy = new TextView(this);
        btnCopy.setText("Copy");
        btnCopy.setTextColor(0xFF4F46E5);
        btnCopy.setTextSize(11);
        btnCopy.setTypeface(Typeface.DEFAULT_BOLD);
        btnCopy.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnCopy.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Device ID", devId));
            showToastPill("📋 Device ID copied!");
        });
        devRow.addView(btnCopy);
        box.addView(devRow);
        box.addView(space(10));

        final EditText etKey = new EditText(this);
        etKey.setHint("PPLHP-XXXX-XXXX-XXXX");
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
            tvErr.setText("⚠️ " + initialError);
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
        btnCancel.setText(tr("বাতিল", "Cancel"));
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(tr("রিডিম গিফট", "Redeem Gift"),
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText(tr("⚠️ সঠিক রিডিম কোড দিন।", "⚠️ Enter a valid redeem key."));
                tvErr.setVisibility(View.VISIBLE);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setText(tr("⏳ রিডিম হচ্ছে...", "⏳ Redeeming..."));
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.AccountResult res = Guard.redeemGameKey(this, email, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setText(tr("রিডিম গিফট", "Redeem Gift"));
                    if (res.ok) {
                        saveAccountState(res);
                        refreshLicenseBadge();
                        renderGameCatalogCards();
                        renderHomeLastUsedGame();
                        refreshDetailAccessState(findGameById(selectedGameId));
                        dlg.dismiss();
                        showRedeemSuccess3DDialog(res, gameId, launchGameAfter, launchPanelOnSuccess);
                    } else if ("ACCOUNT_DEVICE_LOCKED".equals(res.code)) {
                        dlg.dismiss();
                        clearAccountSession(res.error);
                    } else {
                        tvErr.setText("⚠️ " + (res.error.isEmpty() ? "Redeem failed" : res.error));
                        tvErr.setVisibility(View.VISIBLE);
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
        btnBuyTgKey.setText(tgLabel(tr("লাইসেন্স নিতে অ্যাডমিনকে মেসেজ দিন (Telegram)", "Get Key • Contact Admin (Telegram)")));
        btnBuyTgKey.setTextColor(0xFF0369A1);
        btnBuyTgKey.setTextSize(11.5f);
        btnBuyTgKey.setAllCaps(false);
        btnBuyTgKey.setTypeface(Typeface.DEFAULT_BOLD);
        btnBuyTgKey.setBackground(cardBg(0xFFE0F2FE, 3, 0xFF7DD3FC, 1));
        btnBuyTgKey.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnBuyTgKey.setOnClickListener(v -> openAdminTelegram());
        box.addView(btnBuyTgKey);
        dlg.show();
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
        final String daysHeadline = daysVal > 0
                ? (daysVal == 1 ? tr("১ দিন অ্যাক্সেস", "1 Day Access") : daysVal + tr(" দিন অ্যাক্সেস", " Days Access"))
                : (expAt == 0L ? tr("♾️ লাইফটাইম (আনলিমিটেড দিন)", "♾️ Lifetime (Unlimited Days)") : tr("অ্যাক্টিভ লাইসেন্স", "Active License"));
        final String expirySub = expAt > 0L
                ? tr("মেয়াদ শেষ: ", "Valid until: ") + new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date(expAt * 1000L))
                : tr("কোনো মেয়াদ শেষ হওয়ার তারিখ নেই", "Never expires on your bound device");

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
        ivMiniGift.setImageDrawable(new GiftBoxDrawable());
        ivMiniGift.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        miniGiftCorner.addView(ivMiniGift);
        heroStage.addView(miniGiftCorner);

        card3D.addView(heroStage);
        card3D.addView(space(12));

        TextView tvBadgeTop = new TextView(this);
        tvBadgeTop.setText(tr("গিফট রিডিম সফল!", "GIFT UNLOCKED"));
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

        Button btnContinue = makeGradBtn(tr("দারুণ! এগিয়ে যান", "Awesome • Continue"),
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

        ObjectAnimator cAlpha = ObjectAnimator.ofFloat(card3D, "alpha", 0f, 1f);
        ObjectAnimator cRotY = ObjectAnimator.ofFloat(card3D, "rotationY", -70f, 10f, -4f, 0f);
        ObjectAnimator cRotX = ObjectAnimator.ofFloat(card3D, "rotationX", 18f, -3f, 0f);
        ObjectAnimator cScX = ObjectAnimator.ofFloat(card3D, "scaleX", 0.72f, 1.04f, 1f);
        ObjectAnimator cScY = ObjectAnimator.ofFloat(card3D, "scaleY", 0.72f, 1.04f, 1f);
        AnimatorSet cardAnim = new AnimatorSet();
        cardAnim.playTogether(cAlpha, cRotY, cRotX, cScX, cScY);
        cardAnim.setDuration(680L);
        cardAnim.setInterpolator(new OvershootInterpolator(1.1f));

        heroStage.setRotationY(0f);
        ObjectAnimator heroSpin = ObjectAnimator.ofFloat(heroStage, "rotationY", 0f, 360f);
        heroSpin.setDuration(820L);
        ObjectAnimator heroPopX = ObjectAnimator.ofFloat(heroStage, "scaleX", 0.6f, 1.16f, 1f);
        heroPopX.setDuration(820L);
        ObjectAnimator heroPopY = ObjectAnimator.ofFloat(heroStage, "scaleY", 0.6f, 1.16f, 1f);
        heroPopY.setDuration(820L);
        AnimatorSet heroAnim = new AnimatorSet();
        heroAnim.playTogether(heroSpin, heroPopX, heroPopY);

        AnimatorSet full3D = new AnimatorSet();
        full3D.playTogether(cardAnim, heroAnim);
        full3D.start();
    }

    private void startPanel(final boolean launchGame) {
        if (getAppVersionCode() < selectedGameMinVer) {
            showUpdateDialog(selectedGameTitle + " requires PP LHP Update (Build v" + selectedGameMinVer + "+).", false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            showToastPill("Enable Floating Display first!");
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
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
            clearAccountSession(tr("দয়া করে আগে লগইন করুন", "Please login first."));
            return;
        }
        if (!isGameAllowedByLicense(gameId)) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showToastPill(tr("⏳ লাইসেন্স চেক হচ্ছে...", "⏳ Verifying license..."));
        new Thread(() -> {
            Guard.AccountResult res = Guard.checkAccountStatus(this, email);
            ui.post(() -> {
                verifyingLicense = false;
                if (!res.ok) {
                    if ("NET_ERR".equals(res.code)) {
                        proceedStartPanel(launchGame);
                    } else {
                        clearAccountSession(res.error);
                    }
                    return;
                }
                saveAccountState(res);
                refreshLicenseBadge();
                renderGameCatalogCards();
                renderHomeLastUsedGame();
                refreshDetailAccessState(findGameById(selectedGameId));
                if (isGameAllowedByLicense(gameId)) {
                    proceedStartPanel(launchGame);
                } else {
                    showLicenseDialog(gameId, tr("এই গেমের মেয়াদ শেষ বা আনলক নেই।", "Game license expired or not active."), launchGame, true);
                }
            });
        }).start();
    }

    private void proceedStartPanel(boolean launchGame) {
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
                .putString("verified_game", selectedGameId)
                .putString("verified_game_title", selectedGameTitle)
                .putString("verified_game_pkg", usePkg)
                .apply();
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra("game_id", selectedGameId);
        svc.putExtra("game_title", selectedGameTitle);
        svc.putExtra("game_pkg", usePkg);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);

        if (launchGame) {
            Intent gi = !usePkg.isEmpty() ? getPackageManager().getLaunchIntentForPackage(usePkg) : null;
            if (gi != null) {
                gi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(gi);
            } else {
                showToastPill(selectedGameTitle + " not found!");
            }
        } else {
            showToastPill("✅ Floating Panel Opened!");
        }
    }
}
