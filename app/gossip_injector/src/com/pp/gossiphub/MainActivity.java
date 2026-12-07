package com.pp.gossiphub;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Outline;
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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.AlphaAnimation;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final class GameEntry {
        final String id, title, pkg, subtitle;
        final int minVer;
        final boolean enabled;
        GameEntry(String id, String title, String pkg, String sub, int mv, boolean en) {
            this.id = id; this.title = title; this.pkg = pkg; this.subtitle = sub;
            this.minVer = mv; this.enabled = en;
        }
    }

    private FrameLayout rootHost;
    private View splashView;
    private View dashboardView;
    private View gameListSection;
    private View gameDetailSection;
    private LinearLayout gamesContainer;

    private TextView tvTopBadge;
    private TextView tvOverlayPill;
    private TextView tvCorePill;
    private TextView tvLicensePill;
    private TextView tvDetailGamePill;
    private TextView tvCardStatusPill;
    private ImageView ivDetIcon;
    private TextView tvDetName;
    private TextView tvDetSub;
    private Button btnLaunchGame;
    private Button btnPerm;
    private Button btnCore;
    private Button btnLicenseMgr;
    private TextView tvChip1, tvChip2, tvChip3, tvGuideBody;
    private volatile boolean verifyingLicense = false;

    private final List<GameEntry> catalogGames = new ArrayList<>();
    private String selectedGameId = "gossipharbor";
    private String selectedGameTitle = "Gossip Harbor";
    private String selectedGamePkg = "com.mergegames.gossipharbor";
    private String selectedGameSub = "PP LHP V1 • Active Mod Panel";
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
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable gradBg(int c1, int c2, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] { c1, c2 });
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private void clipRounded(View v, final int radiusDp) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(radiusDp));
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
        refreshChecks();
        checkPendingOtaPopups();
    }

    private void buildRootUi() {
        rootHost = new FrameLayout(this);
        rootHost.setBackgroundColor(0xFFF8FAFC);

        splashView = buildSplash();
        bannerToast = new LinearLayout(this);
        bannerToast.setOrientation(LinearLayout.HORIZONTAL);
        bannerToast.setGravity(Gravity.CENTER_VERTICAL);
        bannerToast.setPadding(dp(12), dp(8), dp(14), dp(8));
        bannerToast.setBackground(cardBg(0xFFFFFFFF, 24, 0xFFCBD5E1, 1));
        bannerToast.setElevation(dp(8));
        FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
        );
        bLp.bottomMargin = dp(24);
        bannerToast.setLayoutParams(bLp);
        bannerToast.setVisibility(View.GONE);

        ImageView bIcon = new ImageView(this);
        bIcon.setImageResource(R.drawable.app_icon);
        bIcon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams biLp = new LinearLayout.LayoutParams(dp(20), dp(20));
        biLp.setMarginEnd(dp(8));
        bIcon.setLayoutParams(biLp);
        clipRounded(bIcon, 6);

        tvBannerToast = new TextView(this);
        tvBannerToast.setTextColor(0xFF0F172A);
        tvBannerToast.setTextSize(12.5f);
        tvBannerToast.setTypeface(Typeface.DEFAULT_BOLD);

        bannerToast.addView(bIcon);
        bannerToast.addView(tvBannerToast);

        rootHost.addView(splashView);
        rootHost.addView(bannerToast);
        setContentView(rootHost);

        ui.post(() -> {
            if (isFinishing() || dashboardView != null) return;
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

        TextView spTitle = new TextView(this);
        spTitle.setText("PP LHP V1");
        spTitle.setTextColor(0xFF0F172A);
        spTitle.setTextSize(26);
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);
        spTitle.setGravity(Gravity.CENTER);
        spTitle.setPadding(0, dp(16), 0, dp(4));

        TextView spSub = new TextView(this);
        spSub.setText("PP MOD • Game Booster Suite");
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
        sp.addView(spTitle);
        sp.addView(spSub);
        sp.addView(pb);
        return sp;
    }

    private void runSplashTransition() {
        ui.postDelayed(() -> {
            if (isFinishing() || dashboardView == null) return;
            dashboardView.setVisibility(View.VISIBLE);
            AlphaAnimation fadeOut = new AlphaAnimation(1f, 0f);
            fadeOut.setDuration(350);
            splashView.startAnimation(fadeOut);
            ui.postDelayed(() -> {
                splashView.setVisibility(View.GONE);
                checkPendingOtaPopups();
            }, 350);
        }, 1600L);
    }

    private View buildDashboard() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFFF1F5F9);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(26));

        // Top Brand Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), dp(14), dp(14), dp(14));
        header.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFE2E8F0, 1));
        header.setElevation(dp(3));

        ImageView ivLogo = new ImageView(this);
        ivLogo.setImageResource(R.drawable.app_icon);
        ivLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(50), dp(50));
        logoLp.setMarginEnd(dp(12));
        ivLogo.setLayoutParams(logoLp);
        clipRounded(ivLogo, 13);

        LinearLayout hTitleCol = new LinearLayout(this);
        hTitleCol.setOrientation(LinearLayout.VERTICAL);
        hTitleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText("PP LHP V1");
        title.setTextColor(0xFF0F172A);
        title.setTextSize(19.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText("Game Dashboard • PP MOD");
        sub.setTextColor(0xFF64748B);
        sub.setTextSize(11.5f);
        sub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        hTitleCol.addView(title);
        hTitleCol.addView(sub);

        tvTopBadge = new TextView(this);
        tvTopBadge.setText("ONLINE");
        tvTopBadge.setTextColor(0xFF059669);
        tvTopBadge.setTextSize(10);
        tvTopBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvTopBadge.setPadding(dp(9), dp(4), dp(9), dp(4));
        tvTopBadge.setBackground(cardBg(0xFFECFDF5, 10, 0xFFA7F3D0, 1));

        header.addView(ivLogo);
        header.addView(hTitleCol);
        header.addView(tvTopBadge);
        root.addView(header);
        root.addView(space(14));

        // Section A: Dynamic Online Game Library Cards
        LinearLayout listSec = new LinearLayout(this);
        listSec.setOrientation(LinearLayout.VERTICAL);

        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        hdrRow.setPadding(dp(4), 0, dp(4), dp(8));

        TextView lblGames = new TextView(this);
        lblGames.setText("SELECT GAME");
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

        gamesContainer = new LinearLayout(this);
        gamesContainer.setOrientation(LinearLayout.VERTICAL);
        loadDefaultOrCachedCatalog();
        renderGameCatalogCards();
        listSec.addView(gamesContainer);

        // Card 2: Auto-Sync Notice Slot
        LinearLayout moreCard = new LinearLayout(this);
        moreCard.setOrientation(LinearLayout.HORIZONTAL);
        moreCard.setGravity(Gravity.CENTER_VERTICAL);
        moreCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        moreCard.setBackground(cardBg(0xFFF8FAFC, 16, 0xFFE2E8F0, 1));

        TextView mBadge = new TextView(this);
        mBadge.setText("↻");
        mBadge.setTextColor(0xFF4F46E5);
        mBadge.setTextSize(18);
        mBadge.setTypeface(Typeface.DEFAULT_BOLD);
        mBadge.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        mbLp.setMarginEnd(dp(12));
        mBadge.setLayoutParams(mbLp);
        mBadge.setBackground(cardBg(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));

        LinearLayout mCol = new LinearLayout(this);
        mCol.setOrientation(LinearLayout.VERTICAL);
        mCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView mTitle = new TextView(this);
        mTitle.setText("Sync Online Games");
        mTitle.setTextColor(0xFF334155);
        mTitle.setTextSize(13.5f);
        mTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView mSub = new TextView(this);
        mSub.setText("Tap to refresh new games & APK updates");
        mSub.setTextColor(0xFF94A3B8);
        mSub.setTextSize(11);

        mCol.addView(mTitle);
        mCol.addView(mSub);

        TextView mSoon = new TextView(this);
        mSoon.setText("SYNC");
        mSoon.setTextColor(0xFF4F46E5);
        mSoon.setTextSize(9.5f);
        mSoon.setTypeface(Typeface.DEFAULT_BOLD);
        mSoon.setPadding(dp(8), dp(3), dp(8), dp(3));
        mSoon.setBackground(cardBg(0xFFEEF2FF, 8, 0xFFC7D2FE, 1));

        moreCard.addView(mBadge);
        moreCard.addView(mCol);
        moreCard.addView(mSoon);
        moreCard.setOnClickListener(v -> {
            showToastPill("🔄 Syncing online games...");
            syncOnlineCatalog();
        });
        listSec.addView(moreCard);
        listSec.addView(space(14));

        // Discreet Setup Card inside Dashboard
        LinearLayout setupCard = new LinearLayout(this);
        setupCard.setOrientation(LinearLayout.VERTICAL);
        setupCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        setupCard.setBackground(cardBg(0xFFFFFFFF, 16, 0xFFE2E8F0, 1));

        tvOverlayPill = addCheckRow(setupCard, "Floating Display", "Checking...");
        setupCard.addView(divider());
        tvCorePill = addCheckRow(setupCard, "Boost Engine", "Tap Check");
        setupCard.addView(divider());
        tvLicensePill = addCheckRow(setupCard, "License Key", "Required");

        btnPerm = new Button(this);
        btnPerm.setText("Allow Floating Display");
        btnPerm.setTextColor(Color.WHITE);
        btnPerm.setTextSize(12);
        btnPerm.setAllCaps(false);
        btnPerm.setTypeface(Typeface.DEFAULT_BOLD);
        btnPerm.setPadding(dp(12), dp(9), dp(12), dp(9));
        btnPerm.setBackground(gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0));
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
        btnCore.setBackground(cardBg(0xFFF0FDFA, 10, 0xFF99F6E4, 1));
        btnCore.setOnClickListener(v -> testOrOpenAccess());

        btnLicenseMgr = new Button(this);
        btnLicenseMgr.setText("🔑 Manage License Key");
        btnLicenseMgr.setTextColor(0xFF4F46E5);
        btnLicenseMgr.setTextSize(12);
        btnLicenseMgr.setAllCaps(false);
        btnLicenseMgr.setTypeface(Typeface.DEFAULT_BOLD);
        btnLicenseMgr.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnLicenseMgr.setBackground(cardBg(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));
        btnLicenseMgr.setOnClickListener(v -> showLicenseDialog(selectedGameId, null, false, false));

        setupCard.addView(space(8));
        setupCard.addView(btnPerm);
        setupCard.addView(space(6));
        setupCard.addView(btnCore);
        setupCard.addView(space(6));
        setupCard.addView(btnLicenseMgr);
        listSec.addView(setupCard);

        gameListSection = listSec;
        root.addView(gameListSection);

        // Section B: Selected Game Panel (Shown when user taps Gossip Harbor)
        LinearLayout detSec = new LinearLayout(this);
        detSec.setOrientation(LinearLayout.VERTICAL);
        detSec.setVisibility(View.GONE);

        Button btnBack = new Button(this);
        btnBack.setText("← Back to Games");
        btnBack.setTextColor(0xFF4F46E5);
        btnBack.setTextSize(12.5f);
        btnBack.setAllCaps(false);
        btnBack.setTypeface(Typeface.DEFAULT_BOLD);
        btnBack.setPadding(dp(12), dp(6), dp(12), dp(6));
        btnBack.setBackground(cardBg(0xFFEEF2FF, 10, 0xFFC7D2FE, 1));
        btnBack.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnBack.setOnClickListener(v -> showGamePanel(false));
        detSec.addView(btnBack);
        detSec.addView(space(12));

        // Game Panel Hero Card
        LinearLayout detCard = new LinearLayout(this);
        detCard.setOrientation(LinearLayout.VERTICAL);
        detCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        detCard.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFE2E8F0, 1));
        detCard.setElevation(dp(3));

        LinearLayout detTop = new LinearLayout(this);
        detTop.setOrientation(LinearLayout.HORIZONTAL);
        detTop.setGravity(Gravity.CENTER_VERTICAL);

        Drawable ghIcon = null;
        try {
            ghIcon = getPackageManager().getApplicationIcon(selectedGamePkg);
        } catch (Throwable ignored) {}

        ivDetIcon = new ImageView(this);
        if (ghIcon != null) ivDetIcon.setImageDrawable(ghIcon);
        else ivDetIcon.setImageResource(R.drawable.app_icon);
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

        tvDetailGamePill = new TextView(this);
        tvDetailGamePill.setText("✓ Installed");
        tvDetailGamePill.setTextColor(0xFF059669);
        tvDetailGamePill.setTextSize(10);
        tvDetailGamePill.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetailGamePill.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvDetailGamePill.setBackground(cardBg(0xFFECFDF5, 6, 0xFFA7F3D0, 1));
        LinearLayout.LayoutParams dgLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dgLp.topMargin = dp(4);
        tvDetailGamePill.setLayoutParams(dgLp);

        detTxt.addView(tvDetName);
        detTxt.addView(tvDetSub);
        detTxt.addView(tvDetailGamePill);
        detTop.addView(ivDetIcon);
        detTop.addView(detTxt);
        detCard.addView(detTop);
        detCard.addView(space(12));

        // Feature Tags Row
        LinearLayout fRow = new LinearLayout(this);
        fRow.setOrientation(LinearLayout.HORIZONTAL);
        tvChip1 = featureChip("⚡ Energy", 0xFF4F46E5, 0xFFEEF2FF);
        tvChip2 = featureChip("💎 Gems & Coins", 0xFFE11D48, 0xFFFFF1F2);
        tvChip3 = featureChip("🤖 Smart AI", 0xFFD97706, 0xFFFFFBEB);
        fRow.addView(tvChip1);
        fRow.addView(spaceW(5));
        fRow.addView(tvChip2);
        fRow.addView(spaceW(5));
        fRow.addView(tvChip3);
        detCard.addView(fRow);
        detSec.addView(detCard);
        detSec.addView(space(14));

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

        detSec.addView(btnLaunchGame);
        detSec.addView(space(10));
        detSec.addView(btnOpenOnly);
        detSec.addView(space(10));
        detSec.addView(btnStop);
        detSec.addView(space(14));

        LinearLayout guide = new LinearLayout(this);
        guide.setOrientation(LinearLayout.VERTICAL);
        guide.setPadding(dp(15), dp(13), dp(15), dp(13));
        guide.setBackground(cardBg(0xFFFFFFFF, 14, 0xFFE2E8F0, 1));
        TextView gT = new TextView(this);
        gT.setText("📌 ব্যবহারের নিয়ম");
        gT.setTextColor(0xFF0F172A);
        gT.setTextSize(12.5f);
        gT.setTypeface(Typeface.DEFAULT_BOLD);
        tvGuideBody = new TextView(this);
        tvGuideBody.setText(
                "১. 'Launch Gossip Harbor + Open Panel' চাপলে গেমের ওপর PP লোগো চলে আসবে।\n" +
                "২. বাবল খুলে '⚡ Auto Sync All' চাপুন -> Energy / Coins / Gems ট্যাব বেছে নিয়ে Apply বা Lock ON দিন।\n" +
                "৩. '🤖 Smart AI ON' চাপলে কাস্টমারের অর্ডার দেখে অটো আইটেম বানাবে ও সার্ভ করবে!"
        );
        tvGuideBody.setTextColor(0xFF475569);
        tvGuideBody.setTextSize(11.5f);
        tvGuideBody.setLineSpacing(dp(3), 1.0f);
        tvGuideBody.setPadding(0, dp(5), 0, 0);
        guide.addView(gT);
        guide.addView(tvGuideBody);
        detSec.addView(guide);

        gameDetailSection = detSec;
        root.addView(gameDetailSection);

        sv.addView(root);
        return sv;
    }

    private void showGamePanel(boolean open) {
        gameListSection.setVisibility(open ? View.GONE : View.VISIBLE);
        gameDetailSection.setVisibility(open ? View.VISIBLE : View.GONE);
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
                    "Energy • Coins • Gems • Smart Order AI", 1, true));
            catalogGames.add(new GameEntry("rockethit", "Rocket Hit", "com.rocket.hit",
                    "Coins • Stage • Rockets • Safe Auto-Fire", 2, true));
        }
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
                String pkg = o.optString("package", "").trim();
                String sub = o.optString("subtitle", "Mod Boost • Auto Play").trim();
                int minV = Math.max(1, o.optInt("min_version_code", 1));
                if (!id.isEmpty()) parsed.add(new GameEntry(id, title, pkg, sub, minV, true));
            }
            if (!parsed.isEmpty()) {
                catalogGames.clear();
                catalogGames.addAll(parsed);
            }
        } catch (Throwable ignored) {}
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
                }
                ui.post(() -> {
                    renderGameCatalogCards();
                    refreshChecks();
                    checkPendingOtaPopups();
                });
            } catch (Throwable ignored) {}
        }).start();
    }

    private void renderGameCatalogCards() {
        if (gamesContainer == null) return;
        gamesContainer.removeAllViews();
        int myVer = getAppVersionCode();
        for (final GameEntry g : catalogGames) {
            final boolean needsUpdate = myVer < g.minVer;
            final boolean installed = isPkgInstalled(g.pkg);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(14), dp(14), dp(14), dp(14));
            card.setBackground(cardBg(0xFFFFFFFF, 16, needsUpdate ? 0xFFFDE68A : 0xFFC7D2FE, 1));
            card.setElevation(dp(3));

            ImageView iv = new ImageView(this);
            Drawable icon = null;
            if (!g.pkg.isEmpty()) {
                try { icon = getPackageManager().getApplicationIcon(g.pkg); } catch (Throwable ignored) {}
            }
            if (icon != null) iv.setImageDrawable(icon);
            else iv.setImageResource(R.drawable.app_icon);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(56), dp(56));
            iLp.setMarginEnd(dp(13));
            iv.setLayoutParams(iLp);
            clipRounded(iv, 14);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tTitle = new TextView(this);
            tTitle.setText(g.title);
            tTitle.setTextColor(0xFF0F172A);
            tTitle.setTextSize(16);
            tTitle.setTypeface(Typeface.DEFAULT_BOLD);

            TextView tSub = new TextView(this);
            tSub.setText(g.subtitle);
            tSub.setTextColor(0xFF64748B);
            tSub.setTextSize(11.5f);
            tSub.setPadding(0, dp(2), 0, dp(5));

            TextView tPill = new TextView(this);
            tPill.setTextSize(9.5f);
            tPill.setTypeface(Typeface.DEFAULT_BOLD);
            tPill.setPadding(dp(7), dp(2), dp(7), dp(2));
            tPill.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            if (needsUpdate) {
                setPill(tPill, "🔄 Update Needed (v" + g.minVer + ")", 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
            } else if (installed) {
                setPill(tPill, "✓ READY", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            } else {
                setPill(tPill, "NOT INSTALLED", 0xFF64748B, 0xFFF1F5F9, 0xFFCBD5E1);
            }
            if (g.id.equals(selectedGameId)) tvCardStatusPill = tPill;

            info.addView(tTitle);
            info.addView(tSub);
            info.addView(tPill);

            TextView btnOpen = new TextView(this);
            btnOpen.setText(needsUpdate ? "Update ›" : "Open ›");
            btnOpen.setTextColor(Color.WHITE);
            btnOpen.setTextSize(12);
            btnOpen.setTypeface(Typeface.DEFAULT_BOLD);
            btnOpen.setPadding(dp(12), dp(7), dp(12), dp(7));
            btnOpen.setBackground(needsUpdate ? gradBg(0xFFF59E0B, 0xFFD97706, 10, 0, 0) : gradBg(0xFF4F46E5, 0xFF7C3AED, 10, 0, 0));

            card.addView(iv);
            card.addView(info);
            card.addView(btnOpen);
            card.setOnClickListener(v -> onGameCardTapped(g));
            gamesContainer.addView(card);
            gamesContainer.addView(space(10));
        }
    }

    private boolean isUpdateRequired() {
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
        selectedGameMinVer = g.minVer;
        if (tvDetName != null) tvDetName.setText(g.title);
        if (tvDetSub != null) tvDetSub.setText(g.subtitle);
        if (btnLaunchGame != null) btnLaunchGame.setText("🚀  Launch " + g.title + " + Open Panel");
        boolean isRh = "rockethit".equalsIgnoreCase(g.id) || "com.rocket.hit".equals(g.pkg);
        if (tvChip1 != null) tvChip1.setText(isRh ? "💰 Safe Coins" : "⚡ Energy");
        if (tvChip2 != null) tvChip2.setText(isRh ? "🚀 Stage & Ammo" : "💎 Gems & Coins");
        if (tvChip3 != null) tvChip3.setText(isRh ? "🚀 Auto-Fire" : "🤖 Smart AI");
        if (tvGuideBody != null) {
            tvGuideBody.setText(isRh
                    ? "১. 'Launch Rocket Hit + Open Panel' চাপলে গেমের ওপর PP বাবল চলে আসবে।\n" +
                      "২. '🛡️ Safe Sync Game & Prefs' চেপে Safe Coins বা Stage (Lv.) সেট করুন (ID সেফ)।\n" +
                      "৩. রকেট আনলিমিটেড করতে স্ক্রিনের রকেট সংখ্যা লিখে 🔍 Scan -> ১টা ছুড়ে ⚡ Refine -> Lock ON দিন!"
                    : "১. 'Launch Gossip Harbor + Open Panel' চাপলে গেমের ওপর PP লোগো চলে আসবে।\n" +
                      "২. বাবল খুলে '⚡ Auto Sync All' চাপুন -> Energy / Coins / Gems ট্যাব বেছে নিয়ে Apply বা Lock ON দিন।\n" +
                      "৩. '🤖 Smart AI ON' চাপলে কাস্টমারের অর্ডার দেখে অটো আইটেম বানাবে ও সার্ভ করবে!"
            );
        }
        if (ivDetIcon != null) {
            Drawable icon = null;
            if (!g.pkg.isEmpty()) {
                try { icon = getPackageManager().getApplicationIcon(g.pkg); } catch (Throwable ignored) {}
            }
            if (icon != null) ivDetIcon.setImageDrawable(icon);
            else ivDetIcon.setImageResource(R.drawable.app_icon);
        }
        refreshChecks();
        showGamePanel(true);
    }

    private void checkPendingOtaPopups() {
        if (isFinishing() || splashView == null || splashView.getVisibility() == View.VISIBLE) return;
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
        ui.postDelayed(hideBannerTask, 2000L);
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
        if (tvOverlayPill == null || btnPerm == null || tvCardStatusPill == null || tvDetailGamePill == null) return;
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
            if (tvCardStatusPill != null && getAppVersionCode() >= selectedGameMinVer) {
                setPill(tvCardStatusPill, "✓ READY", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
            }
            setPill(tvDetailGamePill, "✓ Installed & Ready", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        } else {
            if (tvCardStatusPill != null && getAppVersionCode() >= selectedGameMinVer) {
                setPill(tvCardStatusPill, "NOT FOUND", 0xFFDC2626, 0xFFFEF2F2, 0xFFFECACA);
            }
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
                    setPill(tvTopBadge, "ALL READY", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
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

    private void refreshLicenseBadge() {
        if (tvLicensePill == null) return;
        SharedPreferences sp = licPrefs();
        String k = sp.getString("license_key", "");
        if (k == null || k.trim().isEmpty()) {
            setPill(tvLicensePill, "🔑 Required", 0xFFD97706, 0xFFFFFBEB, 0xFFFDE68A);
        } else {
            int used = sp.getInt("devices_used", 1);
            int max = sp.getInt("max_devices", 1);
            setPill(tvLicensePill, "✓ " + used + "/" + max + " Dev", 0xFF059669, 0xFFECFDF5, 0xFFA7F3D0);
        }
    }

    private void saveLicenseState(Guard.LicenseResult res, String gameId) {
        SharedPreferences.Editor ed = licPrefs().edit();
        if (res != null && res.ok) {
            ed.putString("license_key", res.licenseKey);
            ed.putLong("verified_at", System.currentTimeMillis());
            ed.putString("verified_game", gameId == null ? "gossipharbor" : gameId);
            ed.putInt("max_devices", res.maxDevices);
            ed.putInt("devices_used", res.devicesUsed);
            ed.putString("allowed_games", res.allowedGamesCsv == null ? "" : res.allowedGamesCsv);
            ed.putString("note", res.note == null ? "" : res.note);
        } else {
            ed.putLong("verified_at", 0L);
        }
        ed.apply();
    }

    private void showLicenseDialog(final String gameId, final String initialError,
            final boolean launchGameAfter, final boolean launchPanelOnSuccess) {
        if (isFinishing()) return;
        final String devId = Guard.getDeviceId(this);
        final String savedKey = licPrefs().getString("license_key", "");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(14));
        box.setBackground(cardBg(0xFFFFFFFF, 18, 0xFFE2E8F0, 1));

        TextView title = new TextView(this);
        title.setText("🔑 License Activation");
        title.setTextColor(0xFF0F172A);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Enter your License Key to unlock Gossip Harbor Mod Panel on this device.");
        sub.setTextColor(0xFF475569);
        sub.setTextSize(12);
        sub.setPadding(0, dp(4), 0, dp(10));
        box.addView(sub);

        LinearLayout devRow = new LinearLayout(this);
        devRow.setOrientation(LinearLayout.HORIZONTAL);
        devRow.setGravity(Gravity.CENTER_VERTICAL);
        devRow.setPadding(dp(10), dp(8), dp(10), dp(8));
        devRow.setBackground(cardBg(0xFFF8FAFC, 10, 0xFFE2E8F0, 1));

        TextView tvDev = new TextView(this);
        tvDev.setText("Device ID: " + devId);
        tvDev.setTextColor(0xFF334155);
        tvDev.setTextSize(11);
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
        etKey.setText(savedKey);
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
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(0xFF475569);
        btnCancel.setTextSize(12.5f);
        btnCancel.setAllCaps(false);
        btnCancel.setBackground(cardBg(0xFFF1F5F9, 10, 0xFFE2E8F0, 1));
        btnCancel.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnCancel.setOnClickListener(v -> dlg.dismiss());

        final Button btnVerify = makeGradBtn(launchPanelOnSuccess ? "🔓 Activate & Open" : "🔓 Verify Key",
                0xFF4F46E5, 0xFF7C3AED, null);
        btnVerify.setOnClickListener(v -> {
            final String inputKey = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase(Locale.US);
            if (inputKey.length() < 4) {
                tvErr.setText("⚠️ Enter a valid license key.");
                tvErr.setVisibility(View.VISIBLE);
                return;
            }
            btnVerify.setEnabled(false);
            btnVerify.setText("Verifying...");
            tvErr.setVisibility(View.GONE);

            new Thread(() -> {
                Guard.LicenseResult res = Guard.verifyLicenseWithServer(this, inputKey, gameId);
                ui.post(() -> {
                    btnVerify.setEnabled(true);
                    btnVerify.setText(launchPanelOnSuccess ? "🔓 Activate & Open" : "🔓 Verify Key");
                    if (res.ok) {
                        saveLicenseState(res, gameId);
                        refreshLicenseBadge();
                        dlg.dismiss();
                        showToastPill("✅ Licensed (" + res.devicesUsed + "/" + res.maxDevices + " Devices)");
                        if (launchPanelOnSuccess) {
                            proceedStartPanel(launchGameAfter);
                        }
                    } else {
                        saveLicenseState(res, gameId);
                        refreshLicenseBadge();
                        tvErr.setText("⚠️ " + (res.error.isEmpty() ? "License invalid" : res.error));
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
        dlg.show();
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
        final String gameId = selectedGameId;
        final String savedKey = licPrefs().getString("license_key", "");
        if (savedKey == null || savedKey.trim().isEmpty()) {
            showLicenseDialog(gameId, null, launchGame, true);
            return;
        }
        if (verifyingLicense) return;
        verifyingLicense = true;
        showToastPill("⏳ Verifying license...");
        new Thread(() -> {
            Guard.LicenseResult res = Guard.verifyLicenseWithServer(this, savedKey, gameId);
            ui.post(() -> {
                verifyingLicense = false;
                saveLicenseState(res, gameId);
                refreshLicenseBadge();
                if (res.ok) {
                    proceedStartPanel(launchGame);
                } else {
                    showLicenseDialog(gameId, res.error, launchGame, true);
                }
            });
        }).start();
    }

    private void proceedStartPanel(boolean launchGame) {
        Intent svc = new Intent(this, OverlayService.class);
        svc.putExtra("game_id", selectedGameId);
        svc.putExtra("game_title", selectedGameTitle);
        svc.putExtra("game_pkg", selectedGamePkg);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);

        if (launchGame) {
            Intent gi = !selectedGamePkg.isEmpty() ? getPackageManager().getLaunchIntentForPackage(selectedGamePkg) : null;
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
